package dev.worldkeepers.pantry;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

import static dev.worldkeepers.pantry.PantrySystem.*;

/** What is put down, and what is kept. */
final class Gadgets {
    private record Camp(ServerLevel level, Vec3 at, long until) {}

    private static final List<Camp> CAMPS = new ArrayList<>();
    private static final Map<CompoundTag, Entity> ROPES = new IdentityHashMap<>();
    private static final Map<Entity, Long> BOUNCED = new WeakHashMap<>();
    /** Game time until Pell leaves. A later ring moves this on. */
    private static long pellUntil;
    private static final Set<String> SHAPE = Set.of("facing", "axis", "half", "shape", "type", "hinge", "part", "north", "south", "east", "west", "up", "face", "rotation", "attachment", "hanging");

    private Gadgets() {}

    static void init() {
        // Pell leaves by a delayed task, which a stop would drop.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> MobSystem.remove(server, "pantry:pell"));
        // His two minutes are not written down. Whoever stopped the server meanwhile does not keep him for good.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            if (Content.get("npcs", "pantry:pell") != null) MobSystem.remove(server, "pantry:pell");
        });
        once("pepper_mill", 300, (p, s, at) -> mill(p));
        once("scarecrow", 240, (p, s, at) -> scarecrow(p));
        once("merchant_bell", 1200, (p, s, at) -> merchant(p));
        once("camp_kettle", 200, (p, s, at) -> camp(p));
        once("rally_banner", 600, (p, s, at) -> banner(p));
        once("trampoline", 100, (p, s, at) -> trampoline(p));
        once("pond_bottle", 200, (p, s, at) -> pond(p));
        add("zipline_kit", 10, false, Gadgets::rope);
        Hooks.use(NS + "ride_rope", (p, level, pos, s) -> ride(p, pos));
        tool("ore_whistle", 160, (p, s, at) -> ore(p));
        tool("tidy_bag", 20, (p, s, at) -> tidy(p));
        tool("music_box", 800, (p, s, at) -> calm(p));
        tool("weather_vane", 400, (p, s, at) -> weather(p));
        tool("camera", 40, (p, s, at) -> Quick.snap(p));
        tool("copy_stamp", 10, Gadgets::stamp);
        add("recall_chalk", 20, false, (p, s, at) -> chalk(p, s));
        once("block_paint", 4, Gadgets::paint);
        ServerTickEvents.END_SERVER_TICK.register(Gadgets::tick);
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator()) continue;
            if (p.tickCount % 2 == 0) for (LivingEntity e : p.tickCount % 4 == 0 ? p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10)) : List.<LivingEntity>of(p)) {
                if (!e.onGround() || e != p && e instanceof ServerPlayer || !e.getBlockStateOn().is(Drinks.block("bounce_shroom").getBlock()) || e.isSuppressingBounce()) continue;
                if (BOUNCED.getOrDefault(e, -1L) == now(p)) continue;
                BOUNCED.put(e, now(p));
                Vec3 v = e.getDeltaMovement(), at = e.position();
                Fx.launch(e, new Vec3(v.x * 1.6, 1.45, v.z * 1.6));
                if (e instanceof ServerPlayer o) Blows.later(o, 2, x -> x.fallDistance = -40);
                else e.fallDistance = -10;
                sound(p.serverLevel(), at, "sfx.boing", 1.1f, .9f + p.getRandom().nextFloat() * .2f);
                puff(p.serverLevel(), at, ParticleTypes.SPORE_BLOSSOM_AIR, 12, .4, 0);
                word(p.serverLevel(), at.add(0, 1.2, 0), "BOING!", 0xEC6A55, 1.2f);
            }
        }
        if (server.getTickCount() % 20 == 0) ropes(server);
    }

    /** Ahead and to the side, out of the way of the eyes. */
    private static Vec3 beside(ServerPlayer p, double far, double right) {
        return Blows.ground(p, p.position().add(flat(p.getLookAngle()).scale(far)).add(Vec3.directionFromRotation(0, p.getYRot() + 90).scale(right)).add(0, .8, 0));
    }

    private static Vec3 ahead(ServerPlayer p, double far) {
        return Blows.ground(p, p.position().add(flat(p.getLookAngle()).scale(far)).add(0, .8, 0));
    }

    // ---- put down

    private static boolean mill(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 at = beside(p, 2, -1.5), nose = at.add(0, .7, 0);
        Entity body = show(level, at, Drinks.block("mill_prop"), 1.15f, 610, -1);
        sound(level, at, "sfx.gear", 1, 1);
        word(level, at.add(0, 1.8, 0), "PEPPER?", 0xD9DDE2, 1.3f);
        float power = power(p);
        Blows.repeat(p, 75, 8, (o, i) -> {
            if (body == null || body.isRemoved()) return;
            LivingEntity e = Blows.around(o, nose, 15).stream().filter(x -> x.hasLineOfSight(body) || i % 3 == 0).findFirst().orElse(null);
            if (e == null) return;
            Vec3 to = mid(e).subtract(nose);
            body.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)) + 180);
            Shot b = new Shot(o, Shot.ORB, 0x3A3230, .3f);
            b.setPos(nose.add(to.normalize().scale(.6)));
            b.damage = power * .45f;
            b.real = false;
            b.life = 30;
            b.onHit = (x, t) -> {
                puff(level, mid(t), ParticleTypes.SQUID_INK, 6, .2, .04);
                if (o.getRandom().nextInt(4) != 0) return;
                word(level, top(t), "ACHOO!", 0xD9DDE2, 1);
                if (!big(t, "Not on my food.")) Blows.stun(t, 14);
            };
            b.shoot(to, 1.4f);
            level.addFreshEntity(b);
            sound(level, nose, "sfx.crunch", .6f, 1.7f);
            puff(level, nose, ParticleTypes.SMOKE, 4, .15, .02);
        });
        return true;
    }

    private static boolean scarecrow(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 at = ahead(p, 2);
        Helper h = helper(p, at, "mob:pantry:straw_man", 440, power(p) * 25, 1);
        h.still = true;
        h.passive = true;
        h.taunt = 16;
        String[] lines = {"YOUR MOTHER WAS A FENCE!", "I'VE SEEN SCARIER HAY!", "IS THAT YOUR FACE?", "YOU HIT LIKE A BREEZE!", "NICE HAT. OH, NO HAT.", "I HAVE STRAW. WHAT'S YOUR EXCUSE?"};
        h.onTick = x -> {
            ServerPlayer o = x.owner();
            if (o == null || x.tickCount % 10 != 1) return;
            for (LivingEntity e : Blows.around(o, x.position(), 16)) if (e instanceof Mob m && !big(e, "I don't take the word of a vegetable.")) m.setTarget(x);
            if (x.tickCount % 70 == 1) {
                word(level, top(x).add(0, .4, 0), lines[o.getRandom().nextInt(lines.length)], GOLD, 1.2f);
                sound(level, x.position(), "voice.talk_3", 1, .8f);
            }
        };
        h.onEnd = x -> {
            ServerPlayer o = x.owner();
            puff(level, mid(x), new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), 120, .7, .35);
            Vis.ring(level, x.position().add(0, .1, 0), 5, GOLD, 12);
            sound(level, x.position(), "sfx.explode", 1, 1.4f);
            word(level, mid(x).add(0, 1.2, 0), "WORTH IT!", GOLD, 1.8f);
            if (o != null) for (LivingEntity e : Blows.around(o, x.position(), 5)) {
                Blows.hurt(o, e, power(o) * 2.6f);
                Blows.push(e, flat(e.position().subtract(x.position())).scale(.8).add(0, .4, 0));
            }
        };
        sound(level, at, "voice.wood.idle", 1.2f, 1);
        return true;
    }

    private static boolean merchant(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 at = ahead(p, 3);
        sound(p, "sfx.bell_small", 1.5f, 1);
        Blows.later(p, 24, o -> {
            puff(level, at.add(0, 1, 0), ParticleTypes.POOF, 14, .4, .05);
            sound(level, at, "sfx.poof", 1.2f, 1);
            WkMob pell = MobSystem.spawn(level, "pantry:pell", BlockPos.containing(at));
            if (pell == null) return;
            word(level, top(pell), "YOU RANG?", GOLD, 1.5f);
            long until = pellUntil = now(o) + 2400;
            Sched.in(2400, () -> {
                if (pellUntil != until) return;
                WkMob now = MobSystem.find(level, "pantry:pell");
                if (now == null) return;
                now.say("Must dash. Somebody else is ringing.");
                Sched.in(60, () -> {
                    if (pellUntil != until) return;
                    if (now.isAlive()) puff(level, mid(now), ParticleTypes.POOF, 40, .6, .06);
                    MobSystem.remove(level.getServer(), "pantry:pell");
                });
            });
        });
        return true;
    }

    /** Stands the player at a fire of ours? */
    static boolean fireside(ServerPlayer p) {
        CAMPS.removeIf(c -> c.until < now(p));
        return CAMPS.stream().anyMatch(c -> c.level == p.level() && c.at.distanceTo(p.position()) < 6);
    }

    private static boolean camp(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 at = ahead(p, 2);
        show(level, at, Blocks.CAMPFIRE.defaultBlockState(), 1, 1200, -1);
        CAMPS.add(new Camp(level, at, now(p) + 1200));
        sound(level, at, "sfx.fire", 1, 1);
        sound(level, at, "sfx.sizzle", .8f, 1);
        word(level, at.add(0, 1.6, 0), "SIT DOWN.", 0xFFB060, 1.5f);
        Blows.repeat(p, 120, 10, (o, i) -> {
            puff(level, at.add(0, .5, 0), ParticleTypes.CAMPFIRE_COSY_SMOKE, 1, .1, .01);
            puff(level, at.add(0, .4, 0), ParticleTypes.FLAME, 3, .2, .01);
            if (i % 4 != 0) return;
            Vis.disc(level, at.add(0, .05, 0), 5.5f, 0xFFA040, 44);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(5.5), e -> e instanceof ServerPlayer || e instanceof OwnableEntity w && w.getOwnerUUID() != null)) {
                e.heal(1);
                e.setTicksFrozen(0);
                if (e instanceof ServerPlayer f && i % 16 == 0) f.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0, false, false));
            }
        });
        return true;
    }

    private static boolean banner(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 at = beside(p, 1.6, 1.7);
        show(level, at, Drinks.block("banner_prop"), 1.6f, 820, GOLD);
        sound(level, at, "sfx.horn", 2, 1);
        word(level, at.add(0, 3.6, 0), "TO ME!", GOLD, 2.2f);
        Vis.pillar(level, at, .8f, 26, GOLD, 60);
        for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60), m -> m instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()) && !(m instanceof TamableAnimal t && t.isOrderedToSit()))) m.teleportTo(at.x, at.y, at.z);
        for (ServerPlayer f : level.players()) if (f != p) f.sendSystemMessage(Component.literal(p.getGameProfile().getName() + " has raised a banner. Sneak for two seconds and you stand beside it.").withColor(GOLD));
        Map<UUID, Integer> kneel = new HashMap<>();
        Blows.repeat(p, 160, 5, (o, i) -> {
            for (ServerPlayer f : level.players()) if (f != o && f.isAlive() && f.position().distanceTo(at) > 12) {
                int n = f.isShiftKeyDown() ? kneel.merge(f.getUUID(), 1, Integer::sum) : 0;
                if (n == 0) kneel.remove(f.getUUID());
                if (n != 8) continue;
                f.teleportTo(at.x, at.y + .1, at.z);
                f.resetFallDistance();
                word(level, top(f), "HERE!", GOLD, 1.6f);
            }
            if (i % 8 != 0) return;
            Vis.ring(level, at.add(0, .1, 0), 10, GOLD, 20);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(10), e -> e instanceof ServerPlayer || e instanceof OwnableEntity w && w.getOwnerUUID() != null)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, false, false));
                puff(level, top(e), ParticleTypes.WAX_ON, 2, .2, 1);
            }
        });
        return true;
    }

    /** Also in the middle of a fall: it is there before you are. */
    private static boolean trampoline(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos c = p.blockPosition();
        for (int i = 0; i < 90 && level.getBlockState(c.below()).canBeReplaced() && !level.isOutsideBuildHeight(c.below()); i++) c = c.below();
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-2, 0, -2), c.offset(2, 0, 2))) if (Temp.put(p, q.immutable(), Drinks.block("trampoline_cloth"), 600)) n++;
        if (n < 5) return no(p, "No room to unroll it.");
        // The player's own feet are in the way of the middle piece.
        BlockPos mid = c;
        Blows.later(p, 1, o -> Temp.put(o, mid, Drinks.block("trampoline_cloth"), 600));
        if (p.onGround()) Fx.launch(p, new Vec3(0, 1.1, 0));
        Blows.later(p, 2, o -> o.fallDistance = Math.min(o.fallDistance, 0) - 60);
        word(level, Vec3.atCenterOf(c).add(0, 1.4, 0), "SPROING!", BLUE, 1.6f);
        sound(level, Vec3.atCenterOf(c), "sfx.boing", 1.4f, .8f);
        return true;
    }

    private static boolean pond(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos c = BlockPos.containing(ahead(p, 4).add(0, .1, 0));
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-2, 0, -2), c.offset(2, 0, 2)))
            if (!level.getBlockState(q).canBeReplaced() || !level.getFluidState(q).isEmpty() || level.getBlockState(q.below()).canBeReplaced() || !level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(q)).isEmpty()) return no(p, "A pond needs five by five flat steps, four in front of you.");
        for (int pass = 0; pass < 2; pass++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean rim = Math.max(Math.abs(x), Math.abs(z)) == 2;
            if (rim == (pass == 0)) Temp.put(p, c.offset(x, 0, z), rim ? Drinks.block("pond_rim") : Blocks.WATER.defaultBlockState(), 2400);
        }
        Vec3 at = Vec3.atBottomCenterOf(c).add(0, 1, 0);
        puff(level, at, ParticleTypes.SPLASH, 90, 1.2, .3);
        sound(level, at, "sfx.splat", 1.2f, .7f);
        word(level, at.add(0, 1, 0), "PLOP!", BLUE, 1.6f);
        Item[] fish = {Items.COD, Items.COD, Items.SALMON, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH, Items.NAUTILUS_SHELL, Items.LILY_PAD};
        Blows.repeat(p, 12, 190, (o, i) -> {
            if (i == 0 || !level.getBlockState(c).is(Blocks.WATER)) return;
            var e = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y + .2, at.z, new ItemStack(fish[o.getRandom().nextInt(fish.length)]));
            double a = o.getRandom().nextDouble() * 6.28;
            e.setDeltaMovement(Math.cos(a) * .22, .42, Math.sin(a) * .22);
            level.addFreshEntity(e);
            puff(level, at, ParticleTypes.FISHING, 20, .3, .1);
            sound(level, at, "sfx.pop", .9f, 1.3f);
            if (i % 4 == 1) word(level, at.add(0, 1.4, 0), "FISH!", BLUE, 1);
        });
        return true;
    }

    // ---- the rope

    private static boolean rope(ServerPlayer p, ItemStack s, BlockPos at) {
        ServerLevel level = p.serverLevel();
        BlockPos post = at != null ? at.above() : BlockPos.containing(ahead(p, 1.2));
        CompoundTag t = mine(p, "zip");
        String dim = level.dimension().location().toString();
        BlockPos a = NbtUtils.readBlockPos(t, "a").orElse(null);
        if (a == null || !t.getString("dim").equals(dim) || a.distSqr(post) > 80 * 80 || a.distSqr(post) < 25) {
            if (!level.getBlockState(post).canBeReplaced()) return no(p, "The post needs a free spot.");
            removePreview(p.server, t);
            t.putString("dim", dim);
            t.put("a", NbtUtils.writeBlockPos(post));
            Entity preview = show(level, Vec3.atBottomCenterOf(post), Drinks.block("rope_post"), 1, 1200, GOLD);
            if (preview != null) t.putUUID("preview", preview.getUUID());
            tell(p, "First end. Now the other one, five to eighty steps away.");
            sound(p, "sfx.creak", 1, 1.4f);
            return true;
        }
        Vec3 from = eye(a), to = eye(post);
        if (!level.getBlockState(post).canBeReplaced() || !level.getBlockState(a).canBeReplaced() || !level.mayInteract(p, a) || !level.mayInteract(p, post)) return no(p, "The post needs a free spot.");
        if (level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) return no(p, "Something is in the way of the rope.");
        level.setBlockAndUpdate(a, Drinks.block("rope_post"));
        level.setBlockAndUpdate(post, Drinks.block("rope_post"));
        CompoundTag r = new CompoundTag();
        r.putString("dim", dim);
        r.put("a", NbtUtils.writeBlockPos(a));
        r.put("b", NbtUtils.writeBlockPos(post));
        // A finished kit stays in the pack, so breaking the rope must not hand out another.
        r.putBoolean("kept", finished(s));
        Temp all = Temp.of(p.server);
        all.ropes.add(r);
        all.setDirty();
        removePreview(p.server, t);
        t.remove("a");
        spend(p, s);
        ropes(p.server);
        sound(p, "sfx.string", 1.3f, 1);
        word(level, to.add(0, .8, 0), "TWANG!", GOLD, 1.6f);
        tell(p, "Use a post to ride. Break one to get the rope back.");
        return true;
    }

    private static void removePreview(MinecraftServer server, CompoundTag t) {
        if (!t.hasUUID("preview")) return;
        ServerLevel level = server.getLevel(Temp.dim(t.getString("dim")));
        if (level != null) leave(level.getEntity(t.getUUID("preview")));
        t.remove("preview");
    }

    private static Vec3 eye(BlockPos post) {
        return Vec3.atBottomCenterOf(post).add(0, 1.9, 0);
    }

    /** Draws the ropes near players, and takes down the ones with a missing post. */
    private static void ropes(MinecraftServer server) {
        Temp t = Temp.of(server);
        ROPES.entrySet().removeIf(e -> e.getValue().isRemoved());
        for (CompoundTag r : List.copyOf(t.ropes)) {
            ServerLevel level = server.getLevel(Temp.dim(r.getString("dim")));
            BlockPos a = NbtUtils.readBlockPos(r, "a").orElse(null), b = NbtUtils.readBlockPos(r, "b").orElse(null);
            if (level == null || a == null || b == null || !level.isLoaded(a) || !level.isLoaded(b)) continue;
            Block post = Drinks.block("rope_post").getBlock();
            boolean one = level.getBlockState(a).is(post), two = level.getBlockState(b).is(post);
            if (one && two) {
                if (!ROPES.containsKey(r)) ROPES.put(r, line(level, eye(a), eye(b)));
                continue;
            }
            t.ropes.remove(r);
            t.setDirty();
            Entity e = ROPES.remove(r);
            leave(e);
            if (one) level.removeBlock(a, false);
            if (two) level.removeBlock(b, false);
            if (!r.getBoolean("kept")) Block.popResource(level, one ? b : a, stack("zipline_kit", 1));
        }
    }

    private static Entity line(ServerLevel level, Vec3 a, Vec3 b) {
        Vector3f d = b.subtract(a).toVector3f();
        float len = d.length();
        Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), d.normalize());
        Vector3f shift = q.transform(new Vector3f(-.035f, 0, -.035f));
        CompoundTag t = new CompoundTag(), move = new CompoundTag();
        t.putString("id", "minecraft:block_display");
        t.put("block_state", NbtUtils.writeBlockState(Blocks.STRIPPED_OAK_LOG.defaultBlockState()));
        move.put("translation", floats(shift.x, shift.y, shift.z));
        move.put("scale", floats(.07f, len, .07f));
        move.put("left_rotation", floats(q.x, q.y, q.z, q.w));
        move.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", move);
        t.putFloat("view_range", 3);
        Entity e = EntityType.loadEntityRecursive(t, level, x -> {
            x.moveTo(a.x, a.y, a.z, 0, 0);
            return x;
        });
        return guest(level, e, Integer.MAX_VALUE);
    }

    private static boolean ride(ServerPlayer p, BlockPos pos) {
        CompoundTag r = Temp.of(p.server).ropes.stream().filter(x -> x.getString("dim").equals(p.level().dimension().location().toString()) && (NbtUtils.readBlockPos(x, "a").filter(pos::equals).isPresent() || NbtUtils.readBlockPos(x, "b").filter(pos::equals).isPresent())).findFirst().orElse(null);
        if (r == null || p.isPassenger()) return true;
        BlockPos other = NbtUtils.readBlockPos(r, "a").filter(x -> !x.equals(pos)).or(() -> NbtUtils.readBlockPos(r, "b")).orElseThrow();
        ServerLevel level = p.serverLevel();
        Vec3 from = eye(pos), to = eye(other), dir = to.subtract(from).normalize();
        // Hangs below the rope.
        Entity seat = show(level, from.add(0, -1.9, 0), Blocks.AIR.defaultBlockState(), 1, 600, -1);
        if (seat == null || !p.startRiding(seat, true)) return true;
        double all = from.distanceTo(to);
        double[] at = {0, .35};
        word(level, top(p), "WHEEEE!", GOLD, 1.6f);
        sound(p, "sfx.slide_up", 1, 1.2f);
        Blows.repeat(p, 400, 1, (o, i) -> {
            if (at[0] < 0) return;
            boolean there = at[0] >= all - .6;
            if (there || o.getVehicle() != seat) {
                at[0] = -1;
                o.stopRiding();
                leave(seat);
                Vec3 end = there ? Vec3.atBottomCenterOf(other).add(dir.x * -.9, .05, dir.z * -.9) : o.position();
                if (there) o.teleportTo(end.x, end.y, end.z);
                o.resetFallDistance();
                Blows.later(o, 1, x -> x.fallDistance = -30);
                return;
            }
            at[1] = Math.min(1.15 - dir.y * .5, at[1] + .04);
            at[0] += at[1];
            Vec3 n = from.add(dir.scale(Math.min(at[0], all)));
            seat.setPos(n.x, n.y - 1.9, n.z);
            if (i % 2 == 0) puff(level, n, ParticleTypes.CRIT, 2, .05, .1);
            if (i % 8 == 0) sound(level, n, "sfx.whoosh", .6f, 1 + (float) at[1] * .4f);
        });
        return true;
    }

    // ---- kept

    private static boolean ore(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        BlockPos me = p.blockPosition();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos c : BlockPos.betweenClosed(me.offset(-14, -14, -14), me.offset(14, 14, 14))) if (isOre(level.getBlockState(c))) found.add(c.immutable());
        found.sort(Comparator.comparingDouble(c -> c.distSqr(me)));
        sound(p, "sfx.whistle", 1.2f, 1.2f);
        Vis.ring(level, p.position().add(0, .5, 0), 14, 0x5AD1C8, 24);
        if (found.isEmpty()) {
            tell(p, "Nothing answers. Somewhere a pebble clears its throat.");
            return true;
        }
        Map<Block, Integer> kinds = new LinkedHashMap<>();
        int n = 0;
        for (BlockPos c : found) {
            if (n >= 18) break;
            BlockState s = level.getBlockState(c);
            int note = kinds.computeIfAbsent(s.getBlock(), k -> kinds.size());
            if (note > 6) continue;
            int color = new int[]{0xFFD24A, 0x5AD1C8, 0xFF7A4A, 0xB98CFF, 0x7BD65A, 0xF7B8D8, 0xFFFFFF}[note];
            Blows.later(p, 4 + n++ * 3, o -> {
                show(level, Vec3.atBottomCenterOf(c), s, 1.002f, 200, color);
                sound(level, o.position(), "sfx.hum_bell_" + (note + 1), .7f, 1);
            });
        }
        tell(p, kinds.keySet().stream().limit(4).map(b -> b.getName().getString()).collect(java.util.stream.Collectors.joining(", ")));
        return true;
    }

    private static boolean isOre(BlockState s) {
        if (s.isAir() || s.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) return false;
        JsonObject d = BlockSystem.DEFS.get(s.getBlock());
        if (d != null) return !Content.list(d, "ore").isEmpty();
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        return id.endsWith("_ore") || id.equals("ancient_debris");
    }

    private static boolean tidy(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        var inv = p.getInventory();
        int put = 0, chests = 0;
        if (p.isShiftKeyDown()) tell(p, "Only the pack this time.");
        else for (BlockPos c : BlockPos.betweenClosed(p.blockPosition().offset(-8, -4, -8), p.blockPosition().offset(8, 4, 8))) {
            if (!(level.getBlockEntity(c) instanceof BaseContainerBlockEntity box) || !box.canOpen(p) || !level.mayInteract(p, c)) continue;
            // Chests that belong to a place stay as they are.
            if (box.hasAttached(LOOT)) continue;
            int before = put;
            for (int i = 9; i < 36; i++) {
                ItemStack s = inv.items.get(i);
                if (s.isEmpty() || !holds(box, s)) continue;
                int had = s.getCount();
                fill(box, s);
                put += had - s.getCount();
                if (s.isEmpty()) inv.items.set(i, ItemStack.EMPTY);
            }
            if (put == before) continue;
            chests++;
            box.setChanged();
            Vis.beam(level, mid(p), Vec3.atCenterOf(c), .2f, 0x3F9A66, 14);
            puff(level, Vec3.atCenterOf(c).add(0, .7, 0), ParticleTypes.HAPPY_VILLAGER, 8, .3, 0);
        }
        List<ItemStack> all = new ArrayList<>();
        for (int i = 9; i < 36; i++) {
            ItemStack s = inv.items.get(i);
            for (ItemStack a : all) if (!s.isEmpty() && ItemStack.isSameItemSameComponents(a, s)) {
                int n = Math.min(s.getCount(), a.getMaxStackSize() - a.getCount());
                a.grow(n);
                s.shrink(n);
            }
            if (!s.isEmpty()) all.add(s);
        }
        all.sort(Comparator.comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).thenComparing(s -> -s.getCount()));
        for (int i = 9; i < 36; i++) inv.items.set(i, i - 9 < all.size() ? all.get(i - 9) : ItemStack.EMPTY);
        inv.setChanged();
        p.inventoryMenu.broadcastChanges();
        sound(p, "sfx.paper", 1, 1.4f);
        word(level, top(p), put > 0 ? "TIDY!" : "hm.", 0x7BD6A0, 1.3f);
        if (put > 0) tell(p, put + " things put away in " + chests + (chests == 1 ? " chest." : " chests."));
        return true;
    }

    @SuppressWarnings("unchecked")
    private static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<String> LOOT = (net.fabricmc.fabric.api.attachment.v1.AttachmentType<String>) (Object) net.fabricmc.fabric.impl.attachment.AttachmentRegistryImpl.get(Worldkeepers.id("loot"));

    private static boolean holds(Container box, ItemStack s) {
        for (int i = 0; i < box.getContainerSize(); i++) if (ItemStack.isSameItemSameComponents(box.getItem(i), s)) return true;
        return false;
    }

    private static void fill(Container box, ItemStack s) {
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < box.getContainerSize() && !s.isEmpty(); i++) {
            ItemStack t = box.getItem(i);
            if (!box.canPlaceItem(i, s)) continue;
            if (pass == 0 && ItemStack.isSameItemSameComponents(t, s)) {
                int n = Math.min(s.getCount(), Math.min(t.getMaxStackSize(), box.getMaxStackSize()) - t.getCount());
                if (n <= 0) continue;
                t.grow(n);
                s.shrink(n);
            } else if (pass == 1 && t.isEmpty()) box.setItem(i, s.split(s.getCount()));
        }
    }

    private static boolean calm(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<LivingEntity> all = new ArrayList<>();
        for (LivingEntity e : Blows.around(p, p.position(), 11)) if (!big(e, "My mother had one of those. ...Where were we?") && e instanceof Mob m) {
            all.add(e);
            m.setTarget(null);
            hold(m, 200, 0, false);
        }
        word(level, top(p), "\u266a", 0xE8C8FF, 2);
        Blows.repeat(p, 40, 5, (o, i) -> {
            if (i < 28 && i % 2 == 0) sound(level, o.position(), "sfx.hum_bell_" + (i / 2 % 7 + 1), 1, 1);
            if (i % 4 == 0) Vis.ring(level, o.position().add(0, .3, 0), 3 + i % 12, 0xE8C8FF, 16);
            for (LivingEntity e : List.copyOf(all)) {
                // Whoever is hit wakes up. So does everybody at the end, and has forgotten what it was about.
                if (e.hurtTime > 0 || !e.isAlive()) {
                    all.remove(e);
                    if (e instanceof Mob m) release(m);
                    continue;
                }
                e.setYHeadRot(e.yBodyRot + (float) Math.sin((i + e.getId()) * .8) * 22);
                if (i % 5 == 0) puff(level, top(e), ParticleTypes.NOTE, 1, .3, .6);
                if (i % 9 == 0) puff(level, top(e), ParticleTypes.HEART, 1, .2, 0);
            }
        });
        return true;
    }

    private static boolean weather(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 up = top(p);
        Vis.pillar(level, p.position(), .7f, 40, 0xCFE6F0, 30);
        if (level.dimensionType().natural() && level.dimensionType().hasSkyLight()) {
            ServerLevel sky = p.server.overworld();
            boolean rain = sky.getLevelData().isRaining(), thunder = sky.getLevelData().isThundering();
            if (thunder) sky.setWeatherParameters(12000, 0, false, false);
            else sky.setWeatherParameters(0, 6000, true, rain);
            word(level, up, thunder ? "SUN!" : rain ? "THUNDER!" : "RAIN!", thunder ? GOLD : BLUE, 2);
            sound(p, thunder ? "sfx.color" : "sfx.rumble", 1.2f, 1);
            return true;
        }
        // No weather here, so it makes some wind of its own.
        word(level, up, "UPDRAUGHT!", 0xCFE6F0, 1.8f);
        sound(p, "sfx.push", 1.4f, .8f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5))) {
            if (e instanceof ServerPlayer f) {
                Fx.launch(f, new Vec3(0, 1.7, 0));
                f.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false));
            } else if (Hooks.mayHurt(p, e)) Blows.push(e, flat(e.position().subtract(p.position())).scale(1.2).add(0, .7, 0));
        }
        halo(p, ParticleTypes.CLOUD, 28);
        return true;
    }

    private static boolean chalk(ServerPlayer p, ItemStack s) {
        CompoundTag t = mine(p, "chalk");
        ServerLevel level = p.serverLevel();
        String dim = level.dimension().location().toString();
        BlockPos at = NbtUtils.readBlockPos(t, "at").orElse(null);
        if (at == null || p.isShiftKeyDown() || !t.getString("dim").equals(dim)) {
            if (!p.onGround()) return no(p, "Chalk needs a floor.");
            t.put("at", NbtUtils.writeBlockPos(p.blockPosition()));
            t.putString("dim", dim);
            Vis.disc(level, p.position().add(0, .06, 0), 1.3f, WHITE, 100);
            sound(p, "sfx.chalk", 1.2f, 1);
            word(level, top(p), "HERE.", WHITE, 1.4f);
            tell(p, "Use the chalk again, from anywhere in this world, and you stand here. Sneak and use: a new circle.");
            return true;
        }
        Vec3 to = Vec3.atBottomCenterOf(at);
        if (to.distanceTo(p.position()) < 4) return no(p, "You are standing in it.");
        level.getChunk(at);
        if (!level.noCollision(p, p.getDimensions(Pose.STANDING).makeBoundingBox(to.add(0, .05, 0)))) return no(p, "Somebody has built on your circle.");
        puff(level, mid(p), ParticleTypes.WHITE_ASH, 30, .4, .1);
        p.teleportTo(to.x, to.y + .05, to.z);
        p.resetFallDistance();
        t.remove("at");
        spend(p, s);
        Vis.pillar(level, to, 1.3f, 5, WHITE, 24);
        Vis.disc(level, to.add(0, .06, 0), 1.3f, WHITE, 40);
        sound(p, "sfx.gate_pass", .8f, 1.5f);
        word(level, top(p), "AS I SAID: HERE.", WHITE, 1.4f);
        return true;
    }

    // ---- for builders

    private static boolean paint(ServerPlayer p, ItemStack s, BlockPos at) {
        CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        DyeColor color = DyeColor.byName(t.getString("color"), DyeColor.RED);
        if (p.isShiftKeyDown()) {
            DyeColor next = DyeColor.byId((color.getId() + 1) % 16);
            t.putString("color", next.getName());
            s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            String name = next.getName().replace('_', ' ');
            s.set(DataComponents.CUSTOM_NAME, Component.empty().append(s.getItem().getDescription()).append(", " + name).withStyle(st -> st.withItalic(false).withColor(next.getTextColor())));
            tell(p, "Now " + name + ".");
            sound(p, "sfx.click", 1, 1.2f);
            return false;
        }
        if (at == null) return no(p, "Use it on wool, glass, concrete, terracotta or carpet. Sneak and use for another colour.");
        ServerLevel level = p.serverLevel();
        Block from = level.getBlockState(at).getBlock(), to = dyed(from, color);
        if (to == null || to == from) return no(p, to == from ? "It is that colour already. It is proud of it." : "The paint doesn't want to stick to this.");
        Deque<BlockPos> next = new ArrayDeque<>(List.of(at));
        Set<BlockPos> done = new LinkedHashSet<>();
        while (!next.isEmpty() && done.size() < 32) {
            BlockPos c = next.poll();
            if (done.contains(c) || !level.getBlockState(c).is(from) || !level.mayInteract(p, c)) continue;
            done.add(c);
            for (Direction d : Direction.values()) next.add(c.relative(d));
        }
        int i = 0;
        for (BlockPos c : done) Sched.in(1 + i++ / 2, () -> {
            BlockState old = level.getBlockState(c);
            if (!level.isLoaded(c) || !old.is(from)) return;
            level.setBlockAndUpdate(c, to.withPropertiesOf(old));
            puff(level, Vec3.atCenterOf(c), Blows.dust(color.getTextureDiffuseColor() & 0xFFFFFF, 1.4f), 8, .4, 0);
        });
        sound(level, Vec3.atCenterOf(at), "sfx.splat", 1, 1.3f);
        word(level, Vec3.atCenterOf(at).add(0, 1, 0), "SPLAT!", color.getTextureDiffuseColor() & 0xFFFFFF, 1.4f);
        return true;
    }

    /** The same block in another colour, or null. Nothing with contents, nothing of two halves. */
    static Block dyed(Block b, DyeColor to) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
        if (!id.getNamespace().equals("minecraft") || b instanceof EntityBlock || b instanceof BedBlock) return null;
        String path = id.getPath(), rest = null;
        for (DyeColor c : DyeColor.values()) if (path.startsWith(c.getName() + "_") && (rest == null || path.length() - c.getName().length() - 1 < rest.length())) rest = path.substring(c.getName().length() + 1);
        if (rest == null) rest = switch (path) {
            case "terracotta" -> "terracotta";
            case "glass" -> "stained_glass";
            case "glass_pane" -> "stained_glass_pane";
            case "candle" -> "candle";
            default -> null;
        };
        if (rest == null) return null;
        ResourceLocation next = ResourceLocation.withDefaultNamespace(to.getName() + "_" + rest);
        return BuiltInRegistries.BLOCK.containsKey(next) ? BuiltInRegistries.BLOCK.get(next) : null;
    }

    /** Sneak and use on two corners, then use it to print. Every block comes out of the player's own pack. */
    private static boolean stamp(ServerPlayer p, ItemStack s, BlockPos at) {
        CompoundTag t = mine(p, "stamp");
        ServerLevel level = p.serverLevel();
        String dim = level.dimension().location().toString();
        if (p.isShiftKeyDown()) {
            if (at == null) return no(p, "Sneak and use it on a corner of what you want to copy.");
            BlockPos a = NbtUtils.readBlockPos(t, "a").orElse(null);
            boolean second = a != null && !t.contains("b") && t.getString("dim").equals(dim) && Math.abs(a.getX() - at.getX()) < 9 && Math.abs(a.getY() - at.getY()) < 9 && Math.abs(a.getZ() - at.getZ()) < 9;
            t.put(second ? "b" : "a", NbtUtils.writeBlockPos(at));
            show(level, Vec3.atBottomCenterOf(at), level.getBlockState(at), 1.003f, 100, second ? GREEN : GOLD);
            sound(p, "sfx.click", 1, second ? 1.5f : 1);
            if (!second) {
                t.remove("b");
                t.putString("dim", dim);
                tell(p, "First corner. Sneak and use the opposite one, up to nine steps away.");
                return true;
            }
            read(level, t, a, at, p.getDirection());
            tell(p, t.getList("cells", 10).size() + " blocks remembered. Use it on the ground to print them.");
            return true;
        }
        ListTag cells = t.getList("cells", 10);
        if (cells.isEmpty()) return no(p, "Nothing on the stamp yet. Sneak and use it on two corners.");
        if (at == null) return no(p, "Use it on the ground.");
        Rotation turn = Rotation.NONE;
        for (Rotation r : Rotation.values()) if (r.rotate(Direction.byName(t.getString("face"))) == p.getDirection()) turn = r;
        int laid = 0, missing = 0;
        BlockPos o = at.above();
        for (int i = 0; i < cells.size(); i++) {
            CompoundTag c = cells.getCompound(i);
            BlockPos q = o.offset(new BlockPos(c.getInt("x"), c.getInt("y"), c.getInt("z")).rotate(turn));
            BlockState st = NbtUtils.readBlockState(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK), c.getCompound("s")).rotate(turn);
            if (!level.getBlockState(q).canBeReplaced() || !level.mayInteract(p, q) || !level.isUnobstructed(st, q, net.minecraft.world.phys.shapes.CollisionContext.empty())) continue;
            int cost = cost(st);
            Item item = st.getBlock().asItem();
            if (!p.hasInfiniteMaterials() && cost > 0) {
                if (p.getInventory().countItem(item) < cost) {
                    missing++;
                    continue;
                }
                p.getInventory().clearOrCountMatchingItems(x -> x.is(item), cost, p.inventoryMenu.getCraftSlots());
            }
            laid++;
            level.setBlock(q, st, 3);
            if (laid % 4 == 0) puff(level, Vec3.atCenterOf(q), ParticleTypes.END_ROD, 1, .4, .02);
        }
        if (laid == 0) return no(p, missing > 0 ? "You don't carry the blocks for this." : "No room for the print.");
        sound(level, Vec3.atCenterOf(o), "sfx.stamp", 1.5f, .7f);
        word(level, Vec3.atCenterOf(o).add(0, 2, 0), "STAMP!", 0x4A78C8, 2);
        Fx.shake(level, Vec3.atCenterOf(o), 10, .4f, 5);
        if (missing > 0) tell(p, missing + " blocks were missing in your pack.");
        return true;
    }

    private static void read(ServerLevel level, CompoundTag t, BlockPos a, BlockPos b, Direction face) {
        ListTag cells = new ListTag();
        BlockPos lo = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ())), hi = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        int cx = (hi.getX() - lo.getX()) / 2, cz = (hi.getZ() - lo.getZ()) / 2;
        for (int y = lo.getY(); y <= hi.getY(); y++) for (int x = lo.getX(); x <= hi.getX(); x++) for (int z = lo.getZ(); z <= hi.getZ(); z++) {
            BlockState s = plain(level.getBlockState(new BlockPos(x, y, z)));
            if (s == null) continue;
            CompoundTag c = new CompoundTag();
            c.putInt("x", x - lo.getX() - cx);
            c.putInt("y", y - lo.getY());
            c.putInt("z", z - lo.getZ() - cz);
            c.put("s", NbtUtils.writeBlockState(s));
            cells.add(c);
        }
        t.put("cells", cells);
        t.putString("face", face.getName());
    }

    /** Only how it stands is copied, never what it holds or how ripe it is. Null: cannot be copied. */
    private static BlockState plain(BlockState s) {
        Block b = s.getBlock();
        if (s.isAir() || !(b.asItem() instanceof BlockItem i) || i.getBlock() != b || b instanceof BonemealableBlock || b instanceof MultifaceBlock || b instanceof VineBlock || b.defaultDestroyTime() < 0) return null;
        BlockState out = b.defaultBlockState();
        for (Property<?> q : s.getProperties()) if (SHAPE.contains(q.getName())) out = copy(out, s, q);
        return out;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState to, BlockState from, Property<T> q) {
        return to.setValue(q, from.getValue(q));
    }

    private static int cost(BlockState s) {
        if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) return 0;
        if (s.hasProperty(BlockStateProperties.BED_PART) && s.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT) return 0;
        return s.hasProperty(BlockStateProperties.SLAB_TYPE) && s.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1;
    }
}
