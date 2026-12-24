package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Pictures;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

/** The Giant's Bones: the Bone Grower and the gap it is for, the bad air of the Compost Pit, Pea Soup, and what the creatures do that no other creature does. */
public final class BoneOrchard {
    private static final String NS = "bone_orchard", SKULL = NS + "/skull", PIT = NS + "/compost_pit";
    private static final int BONE = 0xE6DCC3, EARTH = 0x7A5230;
    /** A grown bone stands for one minute. One bridge is that long, a wall that wide and high. */
    static final int STANDS = 1200, LONG = 6, WALL = 3;
    /** The gap around the skull, from its middle: rock ends at the first, the other side begins at the second. */
    static final double INNER = 21, OUTER = 36;
    /** Seconds in bad air before it hurts. */
    private static final int BREATH = 5, SOUP = 5 * 60 * 20;
    private static final DustParticleOptions YELLOW = new DustParticleOptions(new Vector3f(.82f, .76f, .2f), 3);

    private static final Map<UUID, Object> PLAN = new HashMap<>();
    private static final Map<UUID, Integer> AIR = new HashMap<>();
    private static final Set<UUID> COPIES = new HashSet<>();

    private BoneOrchard() {}

    static String id(String name) {
        return NS + ":" + name;
    }

    // --- bones that go away by themselves -----------------------------------------------------------------------------

    private record Temp(ResourceKey<Level> dim, BlockPos pos, BlockState old, long due) {}

    /** Whatever stood there comes back, also after a crash. */
    static final class Grown extends SavedData {
        private static final Factory<Grown> FACTORY = new Factory<>(Grown::new, Grown::read, null);
        private final Map<String, Temp> temps = new LinkedHashMap<>();

        static Grown of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_bone_orchard");
        }

        private static Grown read(CompoundTag tag, HolderLookup.Provider lookup) {
            Grown g = new Grown();
            for (Tag t : tag.getList("temps", 10)) {
                CompoundTag c = (CompoundTag) t;
                Temp x = new Temp(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(c.getString("dim"))), BlockPos.of(c.getLong("pos")), NbtUtils.readBlockState(lookup.lookupOrThrow(Registries.BLOCK), c.getCompound("old")), 0);
                g.temps.put(key(x.dim, x.pos), x);
            }
            return g;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            ListTag list = new ListTag();
            temps.values().forEach(x -> {
                CompoundTag t = new CompoundTag();
                t.putString("dim", x.dim.location().toString());
                t.putLong("pos", x.pos.asLong());
                t.put("old", NbtUtils.writeBlockState(x.old));
                list.add(t);
            });
            tag.put("temps", list);
            return tag;
        }

        private static String key(ResourceKey<Level> dim, BlockPos pos) {
            return dim.location() + "|" + pos.toShortString();
        }

        /** False where something stands already. A bone that stands there gets its minute again. */
        boolean put(ServerPlayer p, BlockPos pos) {
            ServerLevel level = p.serverLevel();
            BlockState now = level.getBlockState(pos), bone = block("quickbone");
            Temp was = temps.get(key(level.dimension(), pos));
            boolean mine = was != null && now.is(bone.getBlock());
            if (!mine && (!now.canBeReplaced() || now.is(Blocks.LAVA) || !level.mayInteract(p, pos))) return false;
            temps.put(key(level.dimension(), pos), new Temp(level.dimension(), pos.immutable(), mine ? was.old : now, level.getServer().getTickCount() + STANDS));
            level.setBlock(pos, bone, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 2, .3, .2, .3, 0);
            setDirty();
            return true;
        }

        void restore(MinecraftServer server, boolean all) {
            if (temps.isEmpty() || !temps.values().removeIf(t -> {
                if (!all && t.due > server.getTickCount()) return false;
                ServerLevel level = server.getLevel(t.dim);
                BlockState bone = block("quickbone");
                if (level != null && level.getBlockState(t.pos).is(bone.getBlock())) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bone), t.pos.getX() + .5, t.pos.getY() + .5, t.pos.getZ() + .5, 6, .3, .3, .3, .02);
                    level.setBlock(t.pos, t.old, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                return true;
            })) return;
            setDirty();
        }
    }

    /** The Bone Grower: a bridge forward from where one stands, or a wall in front of a player who crouches. */
    private static boolean grow(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
        Direction d = p.getDirection(), side = d.getClockWise();
        BlockPos feet = p.blockPosition();
        boolean wall = p.isCrouching(), any = false;
        for (int x = -1; x <= 1; x++) for (int i = 0; i < (wall ? WALL : LONG); i++) any |= Grown.of(p.server).put(p, wall ? feet.relative(d, 2).relative(side, x).above(i) : feet.below().relative(d, i + 1).relative(side, x));
        p.getCooldowns().addCooldown(stack.getItem(), any ? 12 : 6);
        sound(level, p.position(), any ? "sfx.hit_bone" : "sfx.deny", 1, .7f);
        if (!any) tell(p, "No room for a bone here. Stand at the edge of a gap and look across.");
        else Hooks.signal(p, "used:" + id("bone_grower"));
        return true;
    }

    // --- the gap in front of the skull --------------------------------------------------------------------------------

    /** The middle of the skull whose gap is right here, or null. */
    private static BlockPos island(ServerLevel level, BlockPos at) {
        if (!Worldkeepers.ns(level).equals(NS)) return null;
        Spread.Spot s = Dungeons.at(level, at);
        List<BlockPos> mid = s == null || !s.place().equals(SKULL) ? List.of() : Dungeons.marks(level, at, "own:island");
        return mid.isEmpty() ? null : mid.getFirst();
    }

    public static boolean overGap(BlockPos island, Vec3 at) {
        double r = Math.hypot(at.x - island.getX() - .5, at.z - island.getZ() - .5);
        return r > INNER && r < OUTER && at.y < island.getY() + 24;
    }

    /** Only grown bone carries over the gap: no glider, no blocks, no pearl. */
    private static void gap(ServerPlayer p) {
        if (p.onGround() || p.tickCount % 4 != 0 || p.isCreative() || p.isSpectator()) return;
        BlockPos mid = island(p.serverLevel(), p.blockPosition());
        // The stair up the outer wall is not meant.
        if (mid == null || !overGap(mid, p.position()) || Math.hypot(p.getX() - mid.getX() - .5, p.getZ() - mid.getZ() - .5) > OUTER - 5) return;
        for (int i = 1; i < 5; i++) if (!p.level().getBlockState(p.blockPosition().below(i)).getCollisionShape(p.level(), p.blockPosition().below(i)).isEmpty()) return;
        if (p.getDeltaMovement().y > -1) Fx.push(p, new Vec3(0, -.8, 0));
        tell(p, "The cold air pulls you down. Only a bone bridge holds here.");
    }

    private static void noShortcut() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || p.isCreative() || !(p.getItemInHand(hand).getItem() instanceof BlockItem)) return InteractionResult.PASS;
            BlockPos to = hit.getBlockPos().relative(hit.getDirection()), mid = island(p.serverLevel(), to);
            if (mid == null || !overGap(mid, to.getCenter())) return InteractionResult.PASS;
            tell(p, "It falls down. Only a bone bridge holds here.");
            p.inventoryMenu.sendAllDataToRemote();
            return InteractionResult.FAIL;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack s = player.getItemInHand(hand);
            if (!(player instanceof ServerPlayer p) || p.isCreative() || !s.is(Items.ENDER_PEARL) && !s.is(Items.CHORUS_FRUIT) || island(p.serverLevel(), p.blockPosition()) == null) return InteractionResultHolder.pass(s);
            tell(p, "That doesn't work here. Plant a bone bridge.");
            return InteractionResultHolder.fail(s);
        });
    }

    // --- once a second ------------------------------------------------------------------------------------------------

    private static void second(ServerPlayer p) {
        soup(p);
        ServerLevel level = p.serverLevel();
        if (!Worldkeepers.ns(level).equals(NS)) return;
        breathe(p, level);
        for (Spread.Spot s : Spread.around(level, p.blockPosition(), 48)) for (Spread.Mark m : s.marks()) {
            if (m.key().equals("own:bridge")) Pictures.show(level, "gap:" + s.key(), m.at().getCenter().add(0, 3, 0), StorySystem.stack(id("bone_grower")));
            if (m.key().equals("own:smoke")) level.sendParticles(p, YELLOW, true, m.at().getX() + .5, m.at().getY() + 9, m.at().getZ() + .5, 70, 9, 5, 9, 0);
        }
    }

    /** The air under the Compost Pit. Whoever has the Herb Mask puts it on by itself. */
    private static void breathe(ServerPlayer p, ServerLevel level) {
        Spread.Spot s = Dungeons.at(level, p.blockPosition());
        boolean bad = s != null && s.place().equals(PIT) && s.rooms().stream().anyMatch(r -> r.box().isInside(p.blockPosition()));
        Integer was = AIR.get(p.getUUID());
        if (!bad) {
            if (AIR.remove(p.getUUID()) != null) Fx.tint(p, 0);
            return;
        }
        boolean mask = StorySystem.count(p, id("herb_mask")) > 0;
        int n = mask ? 0 : was == null ? 1 : was + 1;
        AIR.put(p.getUUID(), n);
        if (was == null || (was == 0) != mask) {
            Fx.tint(p, mask ? 0x12A8A030 : 0x40A8A030);
            tell(p, mask ? "You put on the Herb Mask. The air smells of rosemary." : "Bad air! You need the Herb Mask.");
        }
        level.sendParticles(p, YELLOW, false, p.getX(), p.getY() + 1.4, p.getZ(), 5, 4, 1, 4, 0);
        if (n <= BREATH || n % 2 != 0 || p.isCreative() || p.isSpectator()) return;
        p.hurt(p.damageSources().magic(), 2);
        tell(p, "Bad air! You need the Herb Mask.");
    }

    /** Pea Soup: nothing knocks one back for five minutes. The healing is an effect of the food. */
    public static void soup(ServerPlayer p) {
        int eaten = p.getStats().getValue(Stats.ITEM_USED.get(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id("pea_soup")))));
        CompoundTag mine = Keeper.of(p).sub(NS);
        if (mine.contains("soup") && eaten > mine.getInt("soup")) mine.putInt("firm", SOUP / 20);
        mine.putInt("soup", eaten);
        int left = mine.getInt("firm");
        var resist = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        ResourceLocation key = ResourceLocation.parse(id("pea_soup"));
        if (left > 0) resist.addOrUpdateTransientModifier(new AttributeModifier(key, 1, AttributeModifier.Operation.ADD_VALUE));
        else resist.removeModifier(key);
        if (left > 0) mine.putInt("firm", left - 1);
    }

    // --- small helpers ------------------------------------------------------------------------------------------------

    static BlockState block(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id(name))).defaultBlockState();
    }

    private static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    private static void sound(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        Fx.sound(level, at, Sounds.get(name), volume, pitch);
    }

    private static float yaw(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90;
    }

    private static List<LivingEntity> near(WkMob mob, Vec3 at, double r) {
        return mob.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, 5, r), e -> mob.mayHit(e) && e.position().subtract(at).horizontalDistance() <= r);
    }

    private static boolean onBone(LivingEntity e) {
        return e.level().getBlockState(e.blockPosition().below()).is(block("quickbone").getBlock());
    }

    private static BlockParticleOption dust(ServerLevel level, Vec3 at) {
        BlockState s = level.getBlockState(BlockPos.containing(at).below());
        return new BlockParticleOption(ParticleTypes.BLOCK, s.isAir() ? block("marl") : s);
    }

    private static int color(JsonObject a) {
        return Content.color(Content.str(a, "color", ""), 0xFF4030);
    }

    private static double power(JsonObject a) {
        return Content.num(a, "power", 1);
    }

    /** What the attack remembers since its first tick, or null. */
    private static <T> T plan(WkMob mob, Class<T> type) {
        return type.isInstance(PLAN.get(mob.getUUID())) ? type.cast(PLAN.get(mob.getUUID())) : null;
    }

    // --- running along a line -----------------------------------------------------------------------------------------

    private record Run(Vec3 from, Vec3 to, double width) {}

    /** The whole line is hit where the dust is, whoever stands in it once. k from 0 to 1. */
    private static void trample(WkMob mob, Run r, JsonObject a, double k) {
        ServerLevel level = (ServerLevel) mob.level();
        Vec3 v = r.from.lerp(r.to, k), way = r.to.subtract(r.from).normalize(), side = way.yRot(Mth.HALF_PI);
        for (int i = -2; i < 3; i++) {
            Vec3 c = v.add(side.scale(i * r.width / 5));
            level.sendParticles(dust(level, c), c.x, c.y + .3, c.z, 8, .3, .5, .3, .05);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + .8, c.z, 1, .2, .4, .2, .02);
        }
        if (mob.tickCount % 4 == 0) sound(level, v, "sfx.slam", .8f, 1.4f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(v, v).inflate(r.width), mob::mayHit)) {
            Vec3 d = e.position().subtract(v);
            if (Math.abs(d.dot(side)) > r.width / 2 || d.horizontalDistance() > 3 || onBone(e) || e.invulnerableTime > 0) continue;
            mob.strike(e, power(a), a);
            if (e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) Fx.push(e, way.scale(.7).add(0, .35, 0));
        }
    }

    private static void warn(ServerLevel level, Run r, int ticks, int color) {
        Danger.line(level, r.from, yaw(r.from, r.to), r.from.distanceTo(r.to), r.width, ticks, color);
        sound(level, r.from, "sfx.warn_low", 2, 1);
    }

    private static void put(WkMob mob, Vec3 at, Vec3 to) {
        float yaw = yaw(at, to);
        mob.setPos(at.x, at.y, at.z);
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
    }

    /** The five lanes on the floor of the Giant's Hand, or five like them around a boss who is somewhere else. */
    static List<Vec3[]> lanes(WkMob mob) {
        MinecraftServer server = mob.level().getServer();
        List<Vec3[]> out = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            BlockPos p = WorldSystem.find(server, id("lane" + i + "_0")), q = WorldSystem.find(server, id("lane" + i + "_1"));
            double x = (i - 2) * 8, z = Math.sqrt(27 * 27 - x * x);
            out.add(p != null && q != null && p.closerThan(mob.blockPosition(), 90) ? new Vec3[]{Vec3.atBottomCenterOf(p), Vec3.atBottomCenterOf(q)} : new Vec3[]{mob.position().add(x, 0, -z), mob.position().add(x, 0, z)});
        }
        return out;
    }

    /** He runs along n of the lanes, one after the other, back and forth. All of them show dust from the start. */
    private static boolean lanes(WkMob mob, JsonObject a, int tick, int n) {
        ServerLevel level = (ServerLevel) mob.level();
        int wait = 38, run = 22, turn = 8;
        if (tick == 0) {
            List<Integer> pick = new ArrayList<>(List.of(0, 1, 2, 3, 4));
            Collections.shuffle(pick);
            pick = new ArrayList<>(pick.subList(0, n));
            Collections.sort(pick);
            if (mob.getRandom().nextBoolean()) Collections.reverse(pick);
            List<Vec3[]> all = lanes(mob);
            boolean back = mob.getRandom().nextBoolean();
            List<Run> runs = new ArrayList<>();
            for (int i = 0; i < n; i++, back = !back) {
                Vec3[] l = all.get(pick.get(i));
                runs.add(new Run(l[back ? 1 : 0], l[back ? 0 : 1], 5.5));
                warn(level, runs.getLast(), wait + i * (run + turn) + run, color(a));
            }
            PLAN.put(mob.getUUID(), runs);
        }
        List<?> runs = plan(mob, List.class);
        if (runs == null) return true;
        // Between two lanes he walks over to the next one.
        int t = tick - wait + turn, i = Math.floorDiv(t, run + turn), in = Math.floorMod(t, run + turn);
        if (i >= n) return true;
        if (t < 0) return false;
        Run r = (Run) runs.get(i);
        if (in < turn) put(mob, mob.position().lerp(r.from, 1. / (turn - in)), r.to);
        else {
            double k = (in - turn + 1.) / run;
            trample(mob, r, a, k);
            put(mob, r.from.lerp(r.to, k), r.to.add(r.to.subtract(r.from)));
        }
        return false;
    }

    // --- attacks ------------------------------------------------------------------------------------------------------

    /** The middle of the hall of the miniboss who is fighting here. */
    private static Vec3 hall(WkMob mob) {
        List<BlockPos> at = Dungeons.marks((ServerLevel) mob.level(), mob.blockPosition(), "miniboss");
        return at.isEmpty() ? mob.position() : Vec3.atBottomCenterOf(at.getFirst());
    }

    private static void buried(WkMob mob, LivingEntity e, JsonObject a, int slow) {
        mob.strike(e, power(a), a);
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, 4));
    }

    private static void attacks() {
        Hooks.attack(id("tie"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (target == null || !target.isAlive()) return true;
            if (tick == 0) {
                if (target.distanceTo(mob) > 11) return true;
                PLAN.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 6, 100, color(a));
                sound(level, target.position(), "sfx.creak", 1, 1.4f);
            }
            Vec3 knot = plan(mob, Vec3.class);
            if (knot == null) return true;
            if (tick % 4 == 0) Fx.line(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.VINE.defaultBlockState()), knot.add(0, .3, 0), target.position().add(0, .8, 0), .5);
            Vec3 d = knot.subtract(target.position());
            if (d.horizontalDistance() > 6) {
                Fx.launch(target, d.normalize().scale(.75).add(0, .15, 0));
                if (tick % 10 == 0) mob.strike(target, .5, a);
            }
            return tick >= dev.worldkeepers.combat.Sets.held(target, 100);
        });
        Hooks.attack(id("echo"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                PLAN.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 2.8, 60, color(a));
            }
            Vec3 v = plan(mob, Vec3.class);
            if (v == null) return true;
            if (tick % 20 == 0 && tick < 60) Fx.popup(level, v.add(0, 1.5, 0), String.valueOf(3 - tick / 20), 0x8A98A0, 1);
            if (tick < 60) return false;
            near(mob, v, 2.8).forEach(e -> mob.strike(e, power(a), a));
            if (mob.position().subtract(v).horizontalDistance() < 3.2) {
                mob.stagger(50);
                Fx.popup(level, mob.getEyePosition(), "OW", 0xFFFFFF, 1.2f);
            }
            Danger.wave(level, v, 3, .5, color(a));
            sound(level, v, "sfx.slam", 1, 1.2f);
            return true;
        });
        Hooks.attack(id("bones_up"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                List<Vec3> spots = new ArrayList<>(List.of(target.position()));
                for (int i = 0; i < 11; i++) spots.add(target.position().add(new Vec3(3.5 + mob.getRandom().nextInt(9), 0, 0).yRot(i * .57f)));
                PLAN.put(mob.getUUID(), spots);
                Danger.spots(level, spots, 2, 34, color(a));
            }
            List<?> spots = plan(mob, List.class);
            if (spots == null) return true;
            if (tick < 34) return false;
            Set<LivingEntity> hit = new HashSet<>();
            for (Object o : spots) {
                Vec3 v = (Vec3) o;
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block("quickbone")), v.x, v.y + 1.5, v.z, 40, .5, 1.4, .5, .05);
                near(mob, v, 2).stream().filter(hit::add).forEach(e -> mob.strike(e, power(a), a));
            }
            sound(level, mob.position(), "sfx.hit_bone", 2, .6f);
            return true;
        });
        // The Giant Beetle: a dark circle that sinks, several of them, two lines, and everything but the middle.
        Hooks.attack(id("sink"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                PLAN.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 4.2, 32, EARTH);
                sound(level, target.position(), "sfx.rumble", 1, 1.2f);
            }
            Vec3 v = plan(mob, Vec3.class);
            if (v == null) return true;
            if (tick % 3 == 0) level.sendParticles(dust(level, v), v.x, v.y + .1, v.z, 16, 2, .1, 2, .05);
            if (tick < 32) return false;
            near(mob, v, 4.2).stream().filter(e -> !onBone(e)).forEach(e -> buried(mob, e, a, 45));
            sound(level, v, "sfx.collapse", 1, 1.2f);
            Fx.shake(level, v, 24, 1.2f, 10);
            return true;
        });
        Hooks.attack(id("holes"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                List<Vec3> spots = new ArrayList<>();
                for (LivingEntity e : near(mob, mob.position(), 34)) {
                    spots.add(e.position());
                    for (int i = 0; i < 4; i++) spots.add(e.position().add(new Vec3(5.2, 0, 0).yRot(i * Mth.HALF_PI + mob.getRandom().nextFloat() * .5f)));
                }
                if (spots.isEmpty()) return true;
                PLAN.put(mob.getUUID(), spots);
                Danger.spots(level, spots, 2.3, 34, color(a));
            }
            List<?> spots = plan(mob, List.class);
            if (spots == null) return true;
            if (tick < 34) return false;
            Set<LivingEntity> hit = new HashSet<>();
            for (Object o : spots) near(mob, (Vec3) o, 2.3).stream().filter(e -> !onBone(e) && hit.add(e)).forEach(e -> buried(mob, e, a, 40));
            sound(level, mob.position(), "sfx.collapse", 2, .9f);
            return true;
        });
        Hooks.attack(id("cross"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                Vec3 d = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(20), t = target.position();
                List<Run> both = List.of(new Run(t.subtract(d), t.add(d), 5), new Run(t.subtract(d.yRot(Mth.HALF_PI)), t.add(d.yRot(Mth.HALF_PI)), 5));
                warn(level, both.get(0), 36, color(a));
                warn(level, both.get(1), 56, color(a));
                PLAN.put(mob.getUUID(), both);
            }
            List<?> both = plan(mob, List.class);
            if (both == null) return true;
            for (int i = 0; i < 2; i++) if (tick >= 36 + i * 20 && tick <= 60 + i * 20) trample(mob, (Run) both.get(i), a, (tick - 36 - i * 20) / 24.);
            return tick >= 82;
        });
        Hooks.attack(id("drum"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            Vec3 mid = hall(mob);
            if (tick == 0) {
                List<Vec3> rim = new ArrayList<>();
                for (int i = 0; i < 16; i++) rim.add(mid.add(Math.cos(i * Math.PI / 8) * 17.5, 0, Math.sin(i * Math.PI / 8) * 17.5));
                Danger.spots(level, rim, 5, 50, EARTH);
            }
            if (tick % 10 == 0) sound(level, mid, "sfx.thud", 2, .5f + tick * .008f);
            if (tick < 50) return false;
            near(mob, mid, 32).stream().filter(e -> e.position().subtract(mid).horizontalDistance() > 12.5 && !onBone(e)).forEach(e -> buried(mob, e, a, 70));
            Fx.shake(level, mid, 50, 2, 20);
            sound(level, mid, "sfx.collapse", 2, .7f);
            return true;
        });
        Hooks.attack(id("lanes"), (mob, target, a, tick) -> lanes(mob, a, tick, 3));
        Hooks.attack(id("all_lanes"), (mob, target, a, tick) -> lanes(mob, a, tick, 5));
        Hooks.attack(id("dash"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                Vec3 d = target.position().subtract(mob.position()).multiply(1, 0, 1), way = d.lengthSqr() < .01 ? new Vec3(1, 0, 0) : d.normalize();
                List<Vec3[]> lanes = lanes(mob);
                Vec3 mid = lanes.get(2)[0].lerp(lanes.get(2)[1], .5), to = mob.position();
                while (to.subtract(mid).horizontalDistance() < 27 || to.distanceTo(mob.position()) < 10) to = to.add(way);
                Run r = new Run(mob.position(), to, 7);
                PLAN.put(mob.getUUID(), r);
                warn(level, r, 62, color(a));
            }
            Run r = plan(mob, Run.class);
            if (r == null) return true;
            if (tick >= 40) {
                double k = (tick - 39) / 22.;
                trample(mob, r, a, k);
                put(mob, r.from.lerp(r.to, k), r.to.add(r.to.subtract(r.from)));
            }
            return tick >= 61;
        });
        Hooks.attack(id("copies"), (mob, target, a, tick) -> {
            if (tick == 0) copies(mob);
            return tick >= 20;
        });
    }

    /** Six giants around the floor. Five are not there. */
    private static void copies(WkMob mob) {
        ServerLevel level = (ServerLevel) mob.level();
        List<Vec3[]> lanes = lanes(mob);
        Vec3 mid = lanes.get(2)[0].lerp(lanes.get(2)[1], .5);
        int real = mob.getRandom().nextInt(6);
        List<WkMob> crowd = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Vec3 v = mid.add(new Vec3(17, 0, 0).yRot(i * Mth.TWO_PI / 6 + .3f));
            level.sendParticles(ParticleTypes.POOF, v.x, v.y + 4, v.z, 40, 1.5, 3, 1.5, .02);
            if (i == real) {
                put(mob, v, mid);
                continue;
            }
            WkMob m = MobSystem.spawn(level, id("bone_copy"), BlockPos.containing(v));
            if (m == null) continue;
            COPIES.add(m.getUUID());
            m.setNoAi(true);
            m.setInvulnerable(true);
            put(m, v, mid);
            crowd.add(m);
        }
        Sched.in(130, () -> crowd.forEach(m -> {
            COPIES.remove(m.getUUID());
            level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 4, m.getZ(), 30, 1.5, 3, 1.5, .02);
            m.discard();
        }));
        level.getPlayers(p -> p.distanceToSqr(mid) < 1600).forEach(p -> tell(p, "Only the one with a dark ring is real."));
        sound(level, mid, "sfx.blink", 2, .6f);
        Sched.repeat(26, 5, i -> {
            if (!mob.isAlive()) return;
            Fx.ring(level, ParticleTypes.SQUID_INK, mob.position().add(0, .15, 0), 3, 34);
            Fx.ring(level, ParticleTypes.SQUID_INK, mob.position().add(0, .15, 0), 2.6, 28);
        });
    }

    // --- start --------------------------------------------------------------------------------------------------------

    static void init() {
        Hooks.use(id("grow"), BoneOrchard::grow);
        Hooks.use(id("pick"), (p, level, pos, stack) -> pos != null && level.destroyBlock(pos, true, p));
        noShortcut();
        attacks();
        BoneOrchardRelics.init();
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                gap(p);
            }

            @Override
            public void second(ServerPlayer p) {
                BoneOrchard.second(p);
            }

            @Override
            public void leave(ServerPlayer p) {
                if (AIR.remove(p.getUUID()) != null) Fx.tint(p, 0);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 5 == 0) Grown.of(server).restore(server, false);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> Grown.of(server).restore(server, true));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Grown.of(server).restore(server, true);
            PLAN.clear();
            AIR.clear();
            COPIES.clear();
        });
        // A game that ended in the middle of the fight leaves no copies behind.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof WkMob m && m.contentId().equals(id("bone_copy"))) Sched.in(1, () -> {
                if (!COPIES.contains(m.getUUID())) m.discard();
            });
        });
        // What dies beside a Puffcap gets up again, once.
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            PLAN.remove(e.getUUID());
            if (!(e instanceof WkMob m) || !m.kind().equals("mob") || !(m.level() instanceof ServerLevel level) || m.getTags().contains("capped") || !m.contentId().startsWith(NS + ":") || m.contentId().equals(id("puffcap"))) return;
            if (level.getEntitiesOfClass(WkMob.class, m.getBoundingBox().inflate(9), o -> o.isAlive() && o.contentId().equals(id("puffcap"))).isEmpty()) return;
            BlockPos at = m.blockPosition();
            Fx.ring(level, ParticleTypes.SPORE_BLOSSOM_AIR, m.position(), 1.5, 20);
            Sched.in(45, () -> {
                WkMob again = MobSystem.spawn(level, m.contentId(), at);
                if (again == null) return;
                again.addTag("capped");
                again.setHealth(again.getMaxHealth() / 2);
                Fx.popup(level, again.getEyePosition().add(0, .5, 0), "UP AGAIN", 0xE8894A, 1.3f);
            });
        });
    }
}
