package dev.worldkeepers.skills;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.skills.SkillNet.Shape;
import dev.worldkeepers.skills.State.Zone;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.skills.Fight.*;

/** One thing learned in each world that works everywhere. A world that registers {@code <world>:<ability>} with Hooks.use does it itself. */
final class Abilities {
    private record Death(ServerLevel level, List<Vec3> steps, String who, String by) {}

    private static final Map<LivingEntity, Deque<Vec3>> TRACKS = new HashMap<>();
    private static final Deque<Death> DEATHS = new ArrayDeque<>();
    /** Which Shift is still on this entity, so an older timeout cannot wipe a newer one. */
    private static final Map<UUID, Integer> SHIFT = new HashMap<>();
    private static final String[] WINDS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};

    private Abilities() {}

    static void clear() {
        TRACKS.clear();
        DEATHS.clear();
        SHIFT.clear();
    }

    /** The key was tapped. The world the player stands in comes first, then the chosen entry. */
    static void use(ServerPlayer p) {
        State s = state(p);
        if (s.on("nap")) {
            wake(p);
            return;
        }
        ServerLevel level = p.serverLevel();
        String ns = Worldkeepers.ns(level), id = Keeper.of(p).tag().getString("ability");
        if (id.startsWith("extra:") && SkillSystem.EXTRAS.containsKey(ns)) {
            int i = Integer.parseInt(id.substring(6));
            if (i < SkillSystem.EXTRAS.get(ns).names(p).size()) {
                SkillSystem.EXTRAS.get(ns).press(p, i);
                return;
            }
        }
        Hooks.Use own = Hooks.USES.get(ns + ":ability");
        if (own != null && own.use(p, level, null, p.getMainHandItem())) return;
        Tree.Ability a = Tree.ABILITIES.get(id);
        if (a == null || !Keeper.of(p).flag("ability_" + id)) {
            say(p, "Hold the key to choose an ability. Every world teaches one.");
            return;
        }
        Hooks.Use theirs = Hooks.USES.get(a.world() + ":" + id);
        // One that says no leaves it to the form that works everywhere.
        if (theirs != null && theirs.use(p, level, null, ItemStack.EMPTY)) {
            Hooks.signal(p, "ability:" + id);
            return;
        }
        CompoundTag rest = Keeper.of(p).sub("rest");
        long time = p.server.overworld().getGameTime(), left = rest.getLong(id) - time;
        if (left > 0 && left <= a.cd()) {
            say(p, a.name() + ": " + (left > 2400 ? left / 1200 + " minutes" : left / 20 + 1 + " seconds") + ".");
            return;
        }
        if (!run(p, s, id)) return;
        rest.putLong(id, time + a.cd());
        Fx.send(p, new SkillNet.Bar("cool", id, a.cd()));
        Hooks.signal(p, "ability:" + id);
    }

    /** False when nothing happened, so that it costs nothing. */
    static boolean run(ServerPlayer p, State s, String id) {
        return switch (id) {
            case "ask_the_way" -> ask(p);
            case "finish" -> finish(p);
            case "vent" -> vent(p, s);
            case "roadmaking" -> road(p, s);
            case "nap" -> nap(p, s);
            case "ear_to_the_ground" -> listen(p);
            case "shift" -> shift(p, s);
            case "size_up" -> {
                LivingEntity t = aim(p, 32);
                if (t != null) sizeUp(p, s, t);
                else say(p, "Look at an enemy.");
                yield t != null;
            }
            case "ring_out" -> ring(p);
            case "go_halves" -> halves(p, s);
            default -> false;
        };
    }

    private static boolean ask(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        LivingEntity who = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), e -> e instanceof WkNpc || e instanceof AbstractVillager).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
        if (who == null) {
            say(p, "There is nobody here to ask.");
            return false;
        }
        CompoundTag seen = Keeper.of(p).sub("seen");
        String ns = Worldkeepers.ns(level);
        WorldSystem.Site site = WorldSystem.sites(p.server, ns).stream().filter(x -> !seen.getBoolean("site:" + x.id())).min(Comparator.comparingDouble(x -> x.center().distSqr(p.blockPosition()))).orElse(null);
        String name = who.getDisplayName().getString();
        if (site == null) {
            p.sendSystemMessage(Component.literal(name + ": \"You have seen everything I know of. You could tell me something.\""));
            return false;
        }
        Vec3 to = Vec3.atCenterOf(site.center()).subtract(p.position());
        int far = (int) to.horizontalDistance();
        String wind = WINDS[Math.floorMod(Math.round((float) Math.toDegrees(Math.atan2(-to.x, to.z)) / 45), 8)], hint = Content.str(site.json(), "hint", "");
        p.sendSystemMessage(Component.literal(name + ": \"Go " + wind + (far < 120 ? ", not far. " : far < 400 ? ", a good walk. " : ", and take something to eat. ") + (hint.isEmpty() ? "There is " + Content.str(site.json(), "name", "something") + ". You can't miss it." : hint) + "\""));
        CompoundTag search = Keeper.of(p).sub("search");
        search.putString("id", site.id());
        search.putInt("x", site.center().getX() + p.getRandom().nextInt(60) - 30);
        search.putInt("z", site.center().getZ() + p.getRandom().nextInt(60) - 30);
        search.putInt("r", 60);
        Keeper.of(p).sync();
        Fx.line(level, ParticleTypes.END_ROD, mid(p), mid(p).add(flat(to).scale(14)), .5);
        sound(level, who.position(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1, 1);
        return true;
    }

    private static boolean finish(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Hooks.Use here = Hooks.USES.get(Worldkeepers.ns(level) + ":finish");
        BlockPos at = p.pick(6, 0, false) instanceof BlockHitResult b && b.getType() != HitResult.Type.MISS ? b.getBlockPos() : p.blockPosition();
        BlockState was = level.getBlockState(at);
        // Without the missing part it only says so, and that does not cost the day.
        if (here != null && here.use(p, level, at, ItemStack.EMPTY)) return level.getBlockState(at) != was && done(p, at, "DONE!");
        if (level.getBlockEntity(at) instanceof AbstractFurnaceBlockEntity oven) {
            for (int i = 0; i < 1600; i++) AbstractFurnaceBlockEntity.serverTick(level, at, level.getBlockState(at), oven);
            return done(p, at, "DING!");
        }
        int grown = 0;
        for (BlockPos c : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, 1, 4))) {
            BlockState st = level.getBlockState(c);
            if (!(st.getBlock() instanceof CropBlock crop) || crop.isMaxAge(st) || !level.mayInteract(p, c)) continue;
            level.setBlockAndUpdate(c, crop.getStateForAge(crop.getMaxAge()));
            grown++;
        }
        if (grown > 0) return done(p, at, "HARVEST!");
        Direction dir = p.getDirection();
        BlockPos foot = p.getOnPos();
        BlockState under = level.getBlockState(foot);
        BlockState plank = under.is(BlockTags.PLANKS) || under.is(BlockTags.STONE_BRICKS) || under.is(BlockTags.WOODEN_SLABS) ? under : Blocks.OAK_PLANKS.defaultBlockState();
        List<BlockPos> gap = new ArrayList<>();
        for (int i = 1; i <= 26; i++) {
            BlockPos c = foot.relative(dir, i);
            if (level.getBlockState(c).canBeReplaced()) gap.add(c);
            else if (!gap.isEmpty()) break;
            if (i == 26) gap.clear();
        }
        if (gap.isEmpty() || gap.stream().anyMatch(c -> !level.mayInteract(p, c))) {
            say(p, "Nothing here is half done. Try the edge of a gap, a field or an oven.");
            return false;
        }
        for (int i = 0; i < gap.size(); i++) {
            BlockPos c = gap.get(i);
            Sched.in(2 + i * 2, () -> {
                if (!level.isLoaded(c) || !level.getBlockState(c).canBeReplaced()) return;
                level.setBlockAndUpdate(c, plank);
                level.levelEvent(2001, c, Block.getId(plank));
            });
        }
        return done(p, foot, "BRIDGE!");
    }

    private static boolean done(ServerPlayer p, BlockPos at, String word) {
        Fx.popup(p.serverLevel(), Vec3.atCenterOf(at).add(0, 1.4, 0), word, GOLD, 1.4f);
        sound(p.level(), Vec3.atCenterOf(at), SoundEvents.ANVIL_USE, .8f, 1.3f);
        return true;
    }

    private static boolean vent(ServerPlayer p, State s) {
        int heat = s.n("heat");
        if (heat < 25) {
            say(p, "Too cold. Stand near a fire, lava or in the noon sun.");
            return false;
        }
        s.count.put("heat", 0);
        ServerLevel level = p.serverLevel();
        double r = 4 + heat / 25.0;
        Vec3 me = p.position();
        for (int i = 1; i <= 3; i++) {
            int n = i;
            later(p, i * 2, () -> Fx.ring(level, ParticleTypes.FLAME, me.add(0, .4, 0), r * n / 3, 30));
        }
        sound(level, me, SoundEvents.FIRE_EXTINGUISH, 1, .5f);
        sound(level, me, SoundEvents.BLAZE_SHOOT, 1, .6f);
        Fx.shake(level, me, 12, 1.4f, 8);
        word(p, p, "FWOOOSH!", FIRE, 1.5f);
        for (LivingEntity e : foes(p, me, r)) {
            away(e, me, 1);
            e.igniteForTicks(60);
        }
        int hurried = 0;
        for (BlockPos c : BlockPos.betweenClosed(BlockPos.containing(me.add(-r, -3, -r)), BlockPos.containing(me.add(r, 3, r)))) {
            BlockState st = level.getBlockState(c);
            if (st.isAir() || !level.mayInteract(p, c)) continue;
            if (level.getBlockEntity(c) instanceof AbstractFurnaceBlockEntity oven && !st.getValue(BlockStateProperties.LIT)) {
                CompoundTag tag = oven.saveWithoutMetadata(level.registryAccess());
                tag.putShort("BurnTime", (short) 1600);
                oven.loadWithComponents(tag, level.registryAccess());
                level.setBlockAndUpdate(c, st.setValue(BlockStateProperties.LIT, true));
                oven.setChanged();
            } else if (st.getBlock() instanceof CampfireBlock && !st.getValue(BlockStateProperties.LIT) && !st.getValue(BlockStateProperties.WATERLOGGED)) level.setBlockAndUpdate(c, st.setValue(BlockStateProperties.LIT, true));
            else if (st.is(Blocks.ICE) || st.is(Blocks.FROSTED_ICE)) level.setBlockAndUpdate(c, Blocks.WATER.defaultBlockState());
            else if (st.is(Blocks.SNOW)) level.removeBlock(c, false);
            else if (st.getBlock() instanceof CropBlock crop && !crop.isMaxAge(st) && hurried++ < 24) level.setBlockAndUpdate(c, crop.getStateForAge(Math.min(crop.getMaxAge(), crop.getAge(st) + 1)));
            else if (BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().contains("heat_socket")) {
                Hooks.Use wake = Hooks.USES.get(BuiltInRegistries.BLOCK.getKey(st.getBlock()).toString());
                if (wake != null) wake.use(p, level, c.immutable(), ItemStack.EMPTY);
                Hooks.signal(p, "heat_socket:" + BuiltInRegistries.BLOCK.getKey(st.getBlock()));
            }
        }
        return true;
    }

    private static boolean road(ServerPlayer p, State s) {
        boolean off = s.count.remove("noroad") == null;
        if (off) s.count.put("noroad", 1);
        say(p, off ? "You walk like everybody else." : "Walk for ten seconds, and a road will form.");
        return true;
    }

    private static boolean nap(ServerPlayer p, State s) {
        if (s.on("fight") || !p.onGround() || p.isPassenger() || !foes(p, p.position(), 10).isEmpty()) {
            say(p, "Not here. Somebody is still after you.");
            return false;
        }
        s.home = p.position();
        Helper body = Helper.spawn(p, s, "sleeper", s.home, 0);
        body.setCustomName(p.getName());
        running(p, "nap", 600);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 620, 0, false, false));
        Fx.tint(p, 0x3A5A6FC0);
        forget(p);
        sound(p.level(), p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .6f);
        say(p, "You are asleep. Look around. Tap again to wake up.");
        return true;
    }

    static void wake(ServerPlayer p) {
        State s = state(p);
        if (!s.on("nap") && s.helpers.stream().noneMatch(h -> h.kind().equals("sleeper"))) return;
        running(p, "nap", 0);
        s.helpers.stream().filter(h -> h.kind().equals("sleeper")).toList().forEach(Entity::discard);
        p.removeEffect(MobEffects.INVISIBILITY);
        Fx.tint(p, 0);
        Fx.flash(p, 0x55FFFFFF, 8);
        if (s.home != null) p.teleportTo(s.home.x, s.home.y, s.home.z);
        p.resetFallDistance();
    }

    private static boolean listen(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos me = p.blockPosition();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos c : BlockPos.betweenClosed(me.offset(-24, -24, -24), me.offset(24, 24, 24))) {
            if (level.isOutsideBuildHeight(c)) continue;
            BlockState st = level.getBlockState(c);
            if (!st.isAir() && buried(st)) found.add(c.immutable());
        }
        found.sort(Comparator.comparingDouble(c -> c.distSqr(me)));
        int id = 1_000_000 + p.getId() * 100;
        for (BlockPos c : found.subList(0, Math.min(60, found.size()))) {
            Fx.send(p, new Shape(id++, "box", 0, Vec3.atLowerCornerOf(c), Vec3.ZERO, 1, level.getBlockState(c).is(Blocks.BONE_BLOCK) ? WHITE : GOLD, 140, ""));
        }
        Death d = DEATHS.stream().filter(x -> x.level == level && x.steps.getLast().distanceTo(p.position()) < 24).min(Comparator.comparingDouble(x -> x.steps.getLast().distanceTo(p.position()))).orElse(null);
        if (d != null) {
            for (Vec3 v : d.steps) Fx.send(p, new Shape(id++, "box", 0, v.subtract(.12, 0, .12), Vec3.ZERO, .24f, 0x9BC4E8, 200, ""));
            Fx.send(p, new Shape(id, "text", 0, d.steps.getLast().add(0, 1.4, 0), Vec3.ZERO, 1, 0x9BC4E8, 200, d.who + (d.by.isEmpty() ? " lay down here." : " ran. Behind it: " + d.by + ".")));
        }
        sound(level, p.position(), SoundEvents.WARDEN_HEARTBEAT, 1.5f, .8f);
        Fx.ring(level, ParticleTypes.SCULK_CHARGE_POP, p.position().add(0, .1, 0), 2, 30);
        say(p, found.isEmpty() && d == null ? "The ground is quiet." : "You feel " + found.size() + " buried things.");
        return true;
    }

    private static boolean buried(BlockState st) {
        if (st.is(Blocks.BONE_BLOCK) || st.is(Blocks.CHEST) || st.is(Blocks.BARREL) || st.is(Blocks.SPAWNER) || st.is(Blocks.SUSPICIOUS_SAND) || st.is(Blocks.SUSPICIOUS_GRAVEL)) return true;
        String path = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
        return !BuiltInRegistries.BLOCK.getKey(st.getBlock()).getNamespace().equals("minecraft") && (path.contains("bone") || path.contains("fossil") || path.contains("buried"));
    }

    private static boolean shift(ServerPlayer p, State s) {
        LivingEntity t = p.isShiftKeyDown() ? p : aim(p, 20);
        if (t == null) t = friends(p, p.getEyePosition().add(p.getLookAngle().scale(5)), 5).stream().filter(e -> !(e instanceof WkNpc) && !(e instanceof ServerPlayer)).findFirst().orElse(null);
        if (t == null) {
            say(p, "Look at a creature, or sneak to choose yourself.");
            return false;
        }
        boolean take = s.count.remove("stone") == null;
        if (take) s.count.put("stone", 1);
        LivingEntity e = t;
        int time = tough(e) ? 120 : 400;
        int gen = SHIFT.merge(e.getUUID(), 1, Integer::sum);
        attribute(e, Attributes.GRAVITY, "shift", take ? -.7 : 1.4, Operation.ADD_MULTIPLIED_TOTAL);
        attribute(e, Attributes.MOVEMENT_SPEED, "shift", take ? .15 : -.45, Operation.ADD_MULTIPLIED_TOTAL);
        attribute(e, Attributes.KNOCKBACK_RESISTANCE, "shift", take ? -1 : 1, Operation.ADD_VALUE);
        if (e != p) shove(e, new Vec3(0, take ? .7 : -1.2, 0));
        word(p, e, take ? "LIGHT!" : "HEAVY!", take ? 0xD9E4F5 : 0x6B6F7A, 1.3f);
        p.serverLevel().sendParticles(take ? ParticleTypes.CLOUD : ParticleTypes.ASH, e.getX(), mid(e).y, e.getZ(), 24, .4, .5, .4, .04);
        sound(p.level(), e.position(), take ? SoundEvents.PUFFER_FISH_BLOW_UP : SoundEvents.ANVIL_LAND, .7f, take ? 1.4f : .5f);
        say(p, take ? "You hold one stone. Tap again to give it away." : "You gave the stone away.");
        Sched.in(time, () -> {
            if (SHIFT.getOrDefault(e.getUUID(), 0) != gen) return;
            SHIFT.remove(e.getUUID());
            if (e.isRemoved()) return;
            for (var a : List.of(Attributes.GRAVITY, Attributes.MOVEMENT_SPEED, Attributes.KNOCKBACK_RESISTANCE)) attribute(e, a, "shift", 0, Operation.ADD_VALUE);
        });
        return true;
    }

    private static void sizeUp(ServerPlayer p, State s, LivingEntity t) {
        String next = "", open = "";
        if (t instanceof WkMob w) {
            next = w.nextAttack();
            JsonObject json = w.json();
            for (String trait : Content.strings(json, "traits")) {
                open = switch (trait.split(":")[0]) {
                    case "back_weak", "front_armour" -> "hit it from behind";
                    case "stuck_after_charge" -> "let it run into a wall";
                    case "weak" -> trait.substring(5).equals("fire") ? "fire" : "wait for its " + trait.substring(5);
                    case "flees_light" -> "light";
                    case "only_moves_unseen" -> "keep looking at it";
                    case "only_moves_seen" -> "look away";
                    case "guards" -> "wait until its guard drops";
                    default -> open;
                };
            }
        } else if (t instanceof Mob m) next = m instanceof net.minecraft.world.entity.monster.RangedAttackMob ? "shoot" : m instanceof net.minecraft.world.entity.monster.Creeper ? "explode" : "melee";
        if (open.isEmpty()) open = switch (next) {
            case "shoot", "rain", "beam" -> "get close";
            case "charge", "leap" -> "step aside, then hit";
            case "explode", "slam", "zone" -> "keep away until it is over";
            default -> "parry, or hit first";
        };
        String text = (next.isEmpty() ? "" : "Next: " + next.toLowerCase(Locale.ROOT) + ". ") + "Open to: " + open + ".";
        Fx.send(p, new Shape(-p.getId() * 2 - 900_000, "text", t.getId(), new Vec3(0, t.getBbHeight() + .8, 0), Vec3.ZERO, 1, WHITE, 160, text));
        sound(p.level(), p.position(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, .8f, 1.5f);
        s.set("sized", 160);
        s.count.put("sizedwho", t.getId());
    }

    private static boolean ring(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 me = p.position();
        sound(level, me, SoundEvents.BELL_BLOCK, 3, .9f);
        sound(level, me, SoundEvents.BELL_RESONATE, 1.5f, 1);
        word(p, p, "DONG!", GOLD, 1.8f);
        for (int i = 1; i <= 8; i++) {
            int r = i;
            later(p, i, () -> Fx.ring(level, ParticleTypes.END_ROD, me.add(0, .8, 0), r, 10 + r * 6));
        }
        for (Entity e : level.getEntities((Entity) null, p.getBoundingBox().inflate(8), e -> e.distanceTo(p) <= 8.5)) {
            if (e instanceof AreaEffectCloud) e.discard();
            e.clearFire();
            if (!(e instanceof LivingEntity l)) continue;
            l.removeAllEffects();
            l.setAbsorptionAmount(0);
            if (l instanceof WkMob && foe(p, l)) daze(l, 20);
        }
        for (BlockPos c : BlockPos.betweenClosed(p.blockPosition().offset(-8, -4, -8), p.blockPosition().offset(8, 4, 8))) if (level.getBlockState(c).getBlock() instanceof BaseFireBlock) level.removeBlock(c, false);
        return true;
    }

    private static boolean halves(ServerPlayer p, State s) {
        s.partner = friends(p, p.position(), 16).stream().filter(e -> e instanceof ServerPlayer || e instanceof Helper h && !h.kind().equals("sleeper")).max(Comparator.comparingDouble(e -> mid(e).subtract(p.getEyePosition()).normalize().dot(p.getLookAngle()))).orElse(null);
        running(p, "halves", 200);
        Fx.send(p, new SkillNet.Bar("run", "go_halves", 200));
        if (s.partner != null) Fx.line(p.serverLevel(), ParticleTypes.END_ROD, mid(p), mid(s.partner), .3);
        sound(p.level(), p.position(), SoundEvents.SHEEP_SHEAR, 1, .8f);
        say(p, "Halves with " + (s.partner == null ? "Jot" : s.partner.getDisplayName().getString()) + ".");
        word(p, p, "HALVES!", GOLD, 1.2f);
        return true;
    }

    static void tick(ServerPlayer p, State s) {
        Keeper k = Keeper.of(p);
        ServerLevel level = p.serverLevel();
        String chosen = k.tag().getString("ability");
        if (s.helpers.stream().anyMatch(h -> h.kind().equals("sleeper"))) {
            if (!s.on("nap") || s.home == null || p.position().distanceTo(s.home) > 80) wake(p);
            else dream(p, s, level);
        }
        if (chosen.equals("vent") && p.tickCount % 10 == 0 && s.n("heat") < 100) warm(p, s, level);
        if (chosen.equals("roadmaking") && k.flag("ability_roadmaking") && !s.count.containsKey("noroad") && s.walked > 200 && p.onGround()) pave(p, s, level);
        if (chosen.equals("size_up") && k.flag("ability_size_up") && p.tickCount % 5 == 0) {
            LivingEntity t = aim(p, 32);
            if (t == null || t.getId() != s.n("gaze")) {
                s.count.put("gaze", t == null ? 0 : t.getId());
                s.count.put("gazed", 0);
            } else if (s.add("gazed", 1) == 8 && !(s.on("sized") && s.n("sizedwho") == t.getId())) sizeUp(p, s, t);
        }
        if (p.tickCount % 10 == 0 && k.flag("ability_ear_to_the_ground")) for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(28), e -> !(e instanceof Helper))) {
            Deque<Vec3> steps = TRACKS.computeIfAbsent(m, x -> new ArrayDeque<>());
            if (steps.isEmpty() || steps.getLast().distanceTo(m.position()) > .3) steps.add(m.position());
            if (steps.size() > 20) steps.removeFirst();
        }
        if (p.tickCount % 200 == 0) TRACKS.keySet().removeIf(Entity::isRemoved);
    }

    static void died(LivingEntity e, LivingEntity by) {
        Deque<Vec3> steps = TRACKS.remove(e);
        if (steps == null || !(e.level() instanceof ServerLevel level)) return;
        steps.add(e.position());
        DEATHS.addFirst(new Death(level, List.copyOf(steps), e.getDisplayName().getString(), by == null ? "" : by.getDisplayName().getString()));
        if (DEATHS.size() > 60) DEATHS.removeLast();
    }

    /** Through closed wooden doors, and never further than sixty blocks. */
    private static void dream(ServerPlayer p, State s, ServerLevel level) {
        if (p.position().distanceTo(s.home) > 60) {
            Fx.launch(p, flat(s.home.subtract(p.position())).scale(.8));
            say(p, "That is as far as the dream goes.");
        }
        Vec3 dir = flat(p.getLookAngle());
        BlockPos ahead = BlockPos.containing(p.position().add(dir.scale(.8)));
        BlockState st = level.getBlockState(ahead);
        if (st.is(BlockTags.WOODEN_DOORS) && !st.getValue(DoorBlock.OPEN) && p.tickCount % 10 == 0) {
            Vec3 to = safe(level, p, Vec3.atBottomCenterOf(ahead).add(dir.scale(1.1)));
            if (to != null) p.teleportTo(to.x, to.y, to.z);
        }
    }

    private static void warm(ServerPlayer p, State s, ServerLevel level) {
        int gain = p.isOnFire() || p.isInLava() ? 10 : level.isDay() && level.dimensionType().hasSkyLight() && level.getBrightness(LightLayer.SKY, p.blockPosition()) > 14 && Math.abs(level.getDayTime() % 24000 - 6000) < 2000 && !level.isRaining() ? 2 : 0;
        for (BlockPos c : BlockPos.betweenClosed(p.blockPosition().offset(-3, -1, -3), p.blockPosition().offset(3, 2, 3))) {
            BlockState st = level.getBlockState(c);
            if (st.is(Blocks.LAVA) || st.is(Blocks.MAGMA_BLOCK) || st.getBlock() instanceof BaseFireBlock || st.getBlock() instanceof CampfireBlock && st.getValue(BlockStateProperties.LIT)) gain = Math.max(gain, 6);
        }
        if (gain == 0) return;
        int heat = Math.min(100, s.add("heat", gain));
        s.count.put("heat", heat);
        Fx.send(p, new SkillNet.Bar("fill", "vent", heat));
        if (p.tickCount % 20 == 0) level.sendParticles(ParticleTypes.SMALL_FLAME, p.getX(), p.getY() + 1, p.getZ(), 3, .3, .5, .3, .01);
    }

    private static void pave(ServerPlayer p, State s, ServerLevel level) {
        Zone last = s.zones("road").isEmpty() ? null : s.zones("road").getLast();
        if (last != null && last.at.distanceTo(p.position()) < 1.4) return;
        Vec3 at = p.position(), dir = flat(last == null ? p.getLookAngle() : at.subtract(last.at));
        if (last == null) word(p, p, "ROAD!", GOLD, 1.1f);
        Zone z = lay(s, new Zone("road", "road", level, at, dir, 1.3, 240, 0xB79A5B));
        sound(level, at, SoundEvents.GRAVEL_STEP, .6f, .8f);
        z.tick = q -> {
            if (q.age() % 5 == 0) for (ServerPlayer o : level.players()) if (o.position().distanceTo(q.at) < 2.2) {
                o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, false, false));
                attribute(o, Attributes.STEP_HEIGHT, "road", .5, Operation.ADD_VALUE);
                state(o).set("road", 25);
            }
        };
    }

    static void leave(ServerPlayer p, State s) {
        Helper body = s.helpers.stream().filter(h -> h.kind().equals("sleeper")).findFirst().orElse(null);
        if (body == null) return;
        if (s.home != null && p.isAlive() && body.level() == p.level()) p.setPos(s.home);
        p.removeEffect(MobEffects.INVISIBILITY);
        Fx.tint(p, 0);
    }
}
