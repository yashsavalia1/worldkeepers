package dev.worldkeepers.worlds;

import com.mojang.math.Transformation;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/** The sea that goes up and down, the chain that goes to the planet, and the races. */
public final class BorrowedMoonExtra {
    private static final String NS = "borrowed_moon";
    /** How far the harbour sinks at low tide, and how many rows of it change in a tick. */
    public static final int EBB = 9, ROWS = 1;
    private static final Set<UUID> SCENERY = new HashSet<>();
    private static final List<Entity> CHAIN = new ArrayList<>();
    private static int row;
    private static boolean out;
    private static long lastLow = -1;

    private BorrowedMoonExtra() {}

    static void init() {
        Hooks.use(NS + ":tear", (p, level, pos, stack) -> tear(p, level));
        Hooks.use(NS + ":copier", (p, level, pos, stack) -> copy(p, level));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel level = Worldkeepers.level(server, NS);
            if (level != null && !level.players().isEmpty()) step(server, level);
        });
        // Displays are made anew every time. One that loads a second time comes from the disk, and its scene has been built again or is over.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains("wk_moon_scenery") && !SCENERY.remove(e.getUUID())) Sched.in(1, e::discard);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SCENERY.clear();
            CHAIN.clear();
            DROPS.clear();
            COPIED.clear();
            piece = null;
            ship = null;
            PROPS.clear();
            PARCELS.clear();
            row = 0;
        });
    }

    /** One tick of the world. Any fact, site or player may be missing. */
    public static void step(MinecraftServer server, ServerLevel level) {
        sea(server, level);
        torn(server, level);
        ship(server, level);
        PROPS.removeIf(Prop::tick);
        if (server.getTickCount() % 60 == 0) chain(server, level);
    }

    // --- displays -----------------------------------------------------------------------------------------------------

    /** A block without substance. It stands at "at" and is drawn moved, turned and scaled from there. */
    public static Entity display(ServerLevel level, Vec3 at, BlockState state, Vector3f move, Quaternionf turn, Vector3f scale, float range) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(state));
        tag.put("transformation", Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, new Transformation(move, turn, scale, null)).getOrThrow());
        tag.putFloat("view_range", range);
        tag.putInt("teleport_duration", 2);
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 9);
        tag.put("brightness", light);
        Entity e = EntityType.loadEntityRecursive(tag, level, x -> {
            x.moveTo(at.x, at.y, at.z, 0, 0);
            return x;
        });
        if (e == null) return null;
        e.addTag("wk_moon_scenery");
        SCENERY.add(e.getUUID());
        level.addFreshEntity(e);
        return e;
    }

    static void drop(Entity e) {
        SCENERY.remove(e.getUUID());
        e.discard();
    }

    /** Lifts a picture of the ground, for as long as it takes to be sorry. */
    static void square(ServerLevel level, Vec3 at, int r, int ticks) {
        List<Entity> all = new ArrayList<>();
        BlockPos c = BlockPos.containing(at.x, at.y - .5, at.z);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            BlockState s = level.getBlockState(c.offset(x, 0, z));
            if (s.isAir() || !s.getFluidState().isEmpty()) continue;
            Entity e = display(level, Vec3.atLowerCornerOf(c.offset(x, 0, z)), s, new Vector3f(), new Quaternionf(), new Vector3f(1.001f), 1);
            if (e != null) all.add(e);
        }
        Sched.repeat(ticks, 1, i -> {
            double y = Math.sin(Math.PI * Math.min(1, i / (ticks - 4.0)));
            for (Entity e : all) e.setPos(e.getX(), c.getY() + .02 + y * 4, e.getZ());
            if (i == ticks - 1) all.forEach(BorrowedMoonExtra::drop);
        });
    }

    // --- the chain ----------------------------------------------------------------------------------------------------

    private static final Vec3 PLANET = new Vec3(.5, .485, -.716).normalize();

    private static void chain(MinecraftServer server, ServerLevel level) {
        BlockPos end = WorldSystem.find(server, NS + ":chain_end");
        if (end == null) return;
        // It stands where whoever arrives is still near enough to be told about it.
        Vec3 stand = Vec3.atCenterOf(end).add(0, 0, 90);
        boolean near = level.players().stream().anyMatch(p -> p.position().subtract(stand).horizontalDistance() < 200);
        if (!near || !level.isLoaded(BlockPos.containing(stand)) || CHAIN.size() > 0 && CHAIN.stream().noneMatch(Entity::isRemoved)) return;
        CHAIN.forEach(BorrowedMoonExtra::drop);
        CHAIN.clear();
        level.getEntities((Entity) null, new AABB(stand, stand).inflate(1), e -> e.getTags().contains("wk_moon_scenery")).forEach(Entity::discard);
        BlockState[] iron = {block("staple_dark"), block("staple_iron_plate"), block("staple_bright")};
        Vec3 p = Vec3.atLowerCornerOf(end).add(12.9, 41.3, -23.2), d = new Vec3(.331, .761, -.536).normalize();
        for (int i = 0; i < 30; i++) {
            Vec3 u = d, side = u.cross(new Vec3(0, 1, .3)).normalize(), n = u.cross(side).normalize(), v = i % 2 == 0 ? side : n, w = i % 2 == 0 ? n : side;
            Vec3 c = p.add(u.scale(7.5));
            Quaternionf q = new Quaternionf().setFromNormalized(new Matrix3f(v.toVector3f(), u.toVector3f(), v.cross(u).toVector3f()));
            BlockState s = iron[i % 5 == 0 ? 2 : i % 2];
            for (int k = -1; k <= 1; k += 2) {
                bar(level, stand, c.add(v.scale(5 * k)), q, new Vector3f(3.2f, 13, 3.2f), s);
                bar(level, stand, c.add(u.scale(8.2 * k)), q, new Vector3f(9, 3.2f, 3.2f), s);
            }
            p = p.add(u.scale(13.4));
            d = d.scale(.86).add(PLANET.scale(.14)).normalize();
        }
    }

    private static void bar(ServerLevel level, Vec3 stand, Vec3 middle, Quaternionf q, Vector3f size, BlockState s) {
        Vector3f move = middle.subtract(stand).toVector3f().sub(q.transform(new Vector3f(size).mul(.5f)));
        Entity e = display(level, stand, s, move, q, size, 16);
        if (e != null) CHAIN.add(e);
    }

    static BlockState block(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(NS, id)).defaultBlockState();
    }

    // --- the sea ------------------------------------------------------------------------------------------------------

    /** How far below its brim the harbour stands, 0 to EBB. */
    static int ebb(MinecraftServer server) {
        return Math.clamp(Facts.number(server, NS + ":sea"), 0, EBB);
    }

    static int wanted(int tide) {
        return tide > 0 ? EBB : 0;
    }

    private static void sea(MinecraftServer server, ServerLevel level) {
        int now = ebb(server), want = wanted(BorrowedMoon.tide(level));
        BlockPos a = WorldSystem.find(server, NS + ":sea_a"), b = WorldSystem.find(server, NS + ":sea_b");
        if (a == null || b == null) return;
        // A layer that has begun is finished, even if the tide has changed its mind.
        if (row == 0) out = want > now;
        if (row == 0 && now == want) return;
        BlockPos lo = new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ())), hi = new BlockPos(Math.max(a.getX(), b.getX()), a.getY(), Math.max(a.getZ(), b.getZ()));
        Vec3 mid = Vec3.atCenterOf(lo).add(Vec3.atCenterOf(hi)).scale(.5);
        if (level.players().stream().noneMatch(p -> p.position().distanceTo(mid) < 150) || !level.hasChunksAt(lo, hi)) return;
        for (int i = 0; i < ROWS; i++) if (move(level, lo, hi, now, out)) {
            now += out ? 1 : -1;
            Facts.set(server, NS + ":sea", String.valueOf(now));
            Fx.sound(level, mid, SoundEvents.GENERIC_SPLASH, 3, .5f);
            if (now == want) turned(server, level, mid, lo, hi, now == EBB);
            return;
        }
    }

    /** One row of one layer, and of the one before it, in case a crash left that half done. True when the layer is done. */
    public static boolean move(ServerLevel level, BlockPos lo, BlockPos hi, int ebb, boolean out) {
        int first = lo.getY() - ebb, z = lo.getZ() + row;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = first; y <= Math.min(first + 1, lo.getY()); y++) for (int x = lo.getX(); x <= hi.getX(); x++) {
            BlockState s = level.getBlockState(pos.set(x, y, z));
            if (out ? s.is(Blocks.WATER) : s.isAir() || s.is(Blocks.WATER) && !s.getFluidState().isSource())
                level.setBlock(pos, out ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (++row <= hi.getZ() - lo.getZ()) return false;
        row = 0;
        return true;
    }

    private static void turned(MinecraftServer server, ServerLevel level, Vec3 mid, BlockPos lo, BlockPos hi, boolean low) {
        long tide = level.getGameTime() / 12000;
        for (ServerPlayer p : level.players()) if (p.position().distanceTo(mid) < 120) p.displayClientMessage(Component.literal(low ? "The sea has gone down. There is a door under the quay." : "The sea is back. It does not say where it was.").withColor(0x8FD0DC), true);
        if (!low || lastLow == tide) return;
        lastLow = tide;
        for (int i = 0; i < 4; i++) {
            BlockPos at = new BlockPos(lo.getX() + 14 + level.random.nextInt(Math.max(1, hi.getX() - lo.getX() - 28)), lo.getY() - EBB, lo.getZ() + 10 + level.random.nextInt(Math.max(1, hi.getZ() - lo.getZ() - 20)));
            if (level.getBlockState(at.above()).isAir()) MobSystem.spawn(level, NS + ":" + (i == 0 ? "slosh" : "staple_beetle"), at.above());
        }
    }

    // --- things made of pictures: a house to throw, a ship on the tide ---------------------------------------------------

    /** Many displays that ride on one. */
    private static final class Prop {
        final Entity root;
        final List<Entity> parts = new ArrayList<>();
        java.util.function.BooleanSupplier step = () -> true;

        Prop(ServerLevel level, Vec3 at) {
            root = display(level, at, Blocks.AIR.defaultBlockState(), new Vector3f(), new Quaternionf(), new Vector3f(1), 6);
        }

        Prop box(String id, double x, double y, double z, double w, double h, double d) {
            BlockState s = id.contains(":") ? net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(id)).defaultBlockState() : block(id);
            Entity e = display((ServerLevel) root.level(), root.position(), s, new Vector3f((float) x, (float) y, (float) z), new Quaternionf(), new Vector3f((float) w, (float) h, (float) d), 6);
            if (e != null) {
                e.startRiding(root, true);
                parts.add(e);
            }
            return this;
        }

        void gone() {
            parts.forEach(BorrowedMoonExtra::drop);
            drop(root);
        }

        /** True when it is over. */
        boolean tick() {
            if (!root.isRemoved() && !step.getAsBoolean()) return false;
            gone();
            return true;
        }
    }

    private static final List<Prop> PROPS = new ArrayList<>();
    private static final Map<UUID, Long> COPIED = new HashMap<>();

    /** One house, in triplicate. The copy is for throwing. */
    private static boolean copy(ServerPlayer p, ServerLevel level) {
        long now = level.getGameTime();
        if (now < COPIED.getOrDefault(p.getUUID(), 0L)) {
            p.displayClientMessage(Component.literal("Warming up."), true);
            return true;
        }
        COPIED.put(p.getUUID(), now + 240);
        Prop h = new Prop(level, p.position().add(0, 2.6, 0));
        h.box("filing_drawer", -2.5, 0, -2.5, 5, 3, 5).box("staple_iron_plate", -2.6, -.1, -2.6, 5.2, .4, 5.2).box("staple_iron_plate", -2.6, 2.8, -2.6, 5.2, .3, 5.2)
                .box("district_roof", -3, 3.1, -3, 6, .9, 6).box("district_roof", -2, 4, -2, 4, .9, 4).box("district_roof", -1, 4.9, -1, 2, .8, 2).box("minecraft:bricks", 1.2, 4, 1.2, .9, 2.2, .9)
                .box("minecraft:yellow_stained_glass", -1.8, 1, -2.55, 1.2, 1.2, .2).box("minecraft:yellow_stained_glass", .7, 1, -2.55, 1.2, 1.2, .2).box("minecraft:yellow_stained_glass", -1.8, 1, 2.35, 1.2, 1.2, .2).box("minecraft:spruce_planks", -.5, 0, 2.4, 1, 2, .2);
        Fx.popup(level, p.position().add(0, 3, 0), "IN TRIPLICATE", 0xE8C33B, 1.4f);
        Fx.sound(level, p.position(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 1.4f, .7f);
        p.displayClientMessage(Component.literal("Sneak to throw it."), true);
        Vec3[] fly = {null};
        int[] age = {0};
        h.step = () -> {
            age[0]++;
            if (fly[0] == null) {
                if (!p.isAlive() || p.level() != level) return true;
                h.root.setPos(p.getX(), p.getY() + 2.6, p.getZ());
                if (age[0] < 8 || !p.isShiftKeyDown() && age[0] < 300) return false;
                fly[0] = p.getLookAngle().scale(1.15).add(0, .28, 0);
                age[0] = 0;
                Fx.sound(level, p.position(), Sounds.get("sfx.boing"), 1.4f, .5f);
                Fx.push(p, p.getLookAngle().scale(-.5));
                return false;
            }
            Vec3 at = h.root.position().add(fly[0]);
            fly[0] = fly[0].scale(.99).add(0, -.035, 0);
            h.root.setPos(at.x, at.y, at.z);
            Vec3 middle = at.add(0, 1.5, 0);
            boolean hit = age[0] > 120 || age[0] > 2 && !level.getBlockState(BlockPos.containing(at)).getCollisionShape(level, BlockPos.containing(at)).isEmpty()
                    || !level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(middle, middle).inflate(2.4), e -> Hooks.mayHurt(p, e)).isEmpty();
            if (!hit) return false;
            for (var e : dev.worldkeepers.combat.Blows.around(p, middle, 5.5)) {
                dev.worldkeepers.combat.Blows.hurt(p, e, Math.max(8, dev.worldkeepers.combat.Blows.power(p.getMainHandItem()) * 4));
                dev.worldkeepers.combat.Blows.push(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.7).add(0, .5, 0));
            }
            Fx.popup(level, middle.add(0, 1.5, 0), "DELIVERED", 0xE8C33B, 2);
            Fx.ring(level, ParticleTypes.CLOUD, at, 5, 40);
            Fx.sphere(level, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, block("filing_drawer")), middle, 2, 70);
            Fx.shake(level, at, 18, 1.6f, 12);
            Fx.sound(level, at, SoundEvents.WOODEN_DOOR_CLOSE, 2, .4f);
            Fx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.4f);
            Feats.count(p, NS + ":delivered", 1);
            return true;
        };
        PROPS.add(h);
        return true;
    }

    private static Prop ship;
    private static final Set<UUID> PARCELS = new HashSet<>();

    /** High tide brings a ship down from the planet. It leaves with the tide, and leaves something behind. */
    private static void ship(MinecraftServer server, ServerLevel level) {
        long t = level.getGameTime() % 12000;
        if (t > 2300) {
            if (ship != null) ship.gone();
            ship = null;
            PARCELS.clear();
            return;
        }
        BlockPos end = WorldSystem.find(server, NS + ":sea_end"), ring = WorldSystem.find(server, NS + ":ring_1");
        if (end == null || ring == null) return;
        Vec3 dock = Vec3.atBottomCenterOf(end).add(Vec3.atBottomCenterOf(ring).subtract(Vec3.atBottomCenterOf(end)).multiply(1, 0, 1).normalize().scale(17)).add(0, -3, 0);
        if (level.players().stream().noneMatch(p -> p.position().distanceTo(dock) < 150) || !level.isLoaded(BlockPos.containing(dock))) return;
        double in = Math.clamp(t / 420.0, 0, 1), out = Math.clamp((t - 1880) / 420.0, 0, 1), k = Math.max(1 - in, out);
        Vec3 at = dock.add(PLANET.scale(130 * k * k)).add(0, Math.sin(t * .05) * .25, 0);
        if (ship == null || ship.root.isRemoved()) {
            if (ship != null) ship.gone();
            ship = new Prop(level, at);
            ship.box("minecraft:spruce_planks", -3, 0, -9, 6, 2.4f, 17).box("minecraft:dark_oak_planks", -2.2, -1.2, -7.5, 4.4, 1.3, 14).box("minecraft:spruce_planks", -2, .6, -12, 4, 2.2, 3.2).box("minecraft:spruce_planks", -1, 1.4, -14, 2, 1.8, 2.2)
                    .box("minecraft:yellow_wool", -3.2, 2.3, -9.2, .5, .8, 17.4).box("minecraft:yellow_wool", 2.7, 2.3, -9.2, .5, .8, 17.4).box("minecraft:dark_oak_planks", -3, 2.4, 4, 6, 3, 4).box("minecraft:yellow_stained_glass", -2, 3.4, 7.9, 4, 1.2, .2).box("district_roof", -3.4, 5.4, 3.6, 6.8, .7, 4.8)
                    .box("minecraft:stripped_spruce_log", -.35, 2, -4, .7, 17, .7).box("minecraft:stripped_spruce_log", -6, 14.6, -3.9, 12, .5, .5).box("minecraft:stripped_spruce_log", -5, 7, -3.9, 10, .5, .5)
                    .box("minecraft:white_wool", -5.4, 7.6, -4.6, 10.8, 7, .3).box("minecraft:light_blue_wool", -5.4, 10, -4.7, 10.8, 1.6, .5).box("minecraft:red_wool", -.2, 18.6, -3.8, .3, 1.4, 3.4).box("moon_lamp", -.6, 4, -14.4, 1.2, 1.2, 1.2).box("moon_lamp", -.5, 6.2, 7.4, 1, 1, 1);
            Fx.sound(level, dock, SoundEvents.BELL_BLOCK, 3, .5f);
        }
        ship.root.setPos(at.x, at.y, at.z);
        if (t % 4 == 0) Fx.ring(level, ParticleTypes.CLOUD, at.add(0, -.5, 0), 3, 5);
        if (k > .02 || t % 10 != 0) return;
        for (ServerPlayer p : level.players()) {
            long tide = level.getGameTime() / 12000 + 1;
            if (p.position().distanceTo(dock) > 18 || !PARCELS.add(p.getUUID()) || Keeper.of(p).tag().getLong("moon_parcel") == tide) continue;
            Keeper.of(p).tag().putLong("moon_parcel", tide);
            give(p, "stone_chit", 3);
            give(p, "carp_pie", 1);
            give(p, level.random.nextInt(5) == 0 ? "loan_slips" : "fish_oil", 1);
            p.sendSystemMessage(Component.literal("Deckhand: Parcel for you! No name on it, so it must be you.").withColor(0x8FD0DC));
            Fx.sound(level, p.position(), SoundEvents.ITEM_PICKUP, 1, .7f);
        }
    }

    // --- the piece that tears off ---------------------------------------------------------------------------------------

    static final int HIGH = 72;
    private static final double WIDE = 7.5;

    /** A round piece of the yard on its way up or down. Its height is kept in a fact, so that it can always be put back. */
    private static final class Piece {
        final BlockPos home;
        final Set<UUID> on = new HashSet<>();
        final List<Entity> guests = new ArrayList<>();
        final Set<BlockPos> posts = new HashSet<>();
        int up, wait, stay;
        boolean down;

        Piece(BlockPos home, int up) {
            this.home = home;
            this.up = up;
        }
    }

    private static Piece piece;

    public static int depth(double d) {
        return Math.max(1, (int) Math.rint(1 + (WIDE - d) * 1.1));
    }

    private static int height(MinecraftServer server) {
        return Math.clamp(Facts.number(server, NS + ":torn"), 0, HIGH);
    }

    private static boolean tear(ServerPlayer p, ServerLevel level) {
        BlockPos home = WorldSystem.find(p.server, NS + ":loose");
        if (home == null || piece != null || !Worldkeepers.ns(level).equals(NS)) return true;
        piece = new Piece(home.below(), 0);
        level.setBlock(home, Blocks.AIR.defaultBlockState(), 3);
        Vec3 at = Vec3.atCenterOf(home);
        Fx.sound(level, at, Sounds.get("sfx.crack"), 2, .5f);
        Fx.popup(level, at.add(0, 2, 0), "KA-CHUNK?", 0xC3CCD6, 2);
        Fx.shake(level, at, 40, 2, 30);
        Fx.ring(level, ParticleTypes.CLOUD, at, 8, 60);
        for (ServerPlayer o : level.players()) if (o.position().distanceTo(at) < 30) Fx.title(o, Component.literal("It has come loose"), Component.literal("Stay on it. Somebody has to bring it back."), 5, 50, 20);
        piece.wait = 45;
        return true;
    }

    /** Moves every column one block. Only the skin changes, so a layer costs four blocks a column. */
    public static void shift(ServerLevel level, BlockPos top, boolean up) {
        BlockState air = Blocks.AIR.defaultBlockState(), dust = block("moon_dust"), core = block("moon_core"), glow = block("crack");
        int r = (int) WIDE + 1;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d >= WIDE) continue;
            int n = depth(d);
            BlockPos t = top.offset(x, 0, z);
            if (up) {
                put(level, t.above(), dust);
                put(level, t, n > 1 ? core : glow);
                put(level, t.below(n - 1), glow);
                put(level, t.below(n), air);
            } else {
                put(level, t.below(n + 1), glow);
                put(level, t.below(n), n > 1 ? core : dust);
                put(level, t.below(1), dust);
                put(level, t, air);
            }
        }
    }

    private static void put(ServerLevel level, BlockPos at, BlockState s) {
        level.setBlock(at, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** The piece at home and nothing above it, whatever happened before. */
    public static void mend(ServerLevel level, BlockPos home, int from) {
        int r = (int) WIDE + 1;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d >= WIDE) continue;
            int n = depth(d);
            BlockPos t = home.offset(x, 0, z);
            for (int y = Math.max(1, from - n - 2); y <= from + 3; y++) if (!level.getBlockState(t.above(y)).isAir()) put(level, t.above(y), Blocks.AIR.defaultBlockState());
            for (int y = 0; y <= n; y++) put(level, t.below(y), block(y == 0 ? "moon_dust" : y == n ? "crack" : "moon_core"));
        }
        level.setBlock(home.above(), block("loose_staple"), 3);
    }

    private static boolean riding(Entity e, BlockPos top) {
        return e.position().subtract(Vec3.atBottomCenterOf(top)).horizontalDistance() < WIDE + .6 && e.getY() > top.getY() - 2 && e.getY() < top.getY() + 14;
    }

    private static void torn(MinecraftServer server, ServerLevel level) {
        if (piece == null) {
            int h = height(server);
            BlockPos mark = h > 0 ? WorldSystem.find(server, NS + ":loose") : null;
            boolean stranded = mark != null && level.players().stream().anyMatch(p -> p.position().subtract(Vec3.atBottomCenterOf(mark)).horizontalDistance() <= WIDE + 2 && p.getY() >= mark.getY() + 4 && p.getY() <= mark.getY() + HIGH + 8);
            int left = (level.getGameTime() % 40 == 0 || stranded) ? h : 0;
            BlockPos home = left > 0 ? mark : null;
            if (home == null || !level.isLoaded(home) || !level.hasChunksAt(home.offset(-9, 0, -9), home.offset(9, 0, 9))) return;
            mend(level, home.below(), left);
            Facts.set(server, NS + ":torn", "");
            // The piece is home again; whoever was saved on it is still in the air.
            for (ServerPlayer p : level.players()) {
                if (p.position().subtract(Vec3.atBottomCenterOf(home)).horizontalDistance() > WIDE + 2) continue;
                if (p.getY() < home.getY() + 4 || p.getY() > home.getY() + HIGH + 8) continue;
                WorldSystem.warp(p, level, home);
            }
            return;
        }
        Piece q = piece;
        BlockPos top = q.home.above(q.up);
        List<ServerPlayer> riders = level.players().stream().filter(p -> riding(p, top)).toList();
        riders.forEach(BorrowedMoon::soften);
        boolean lost = level.players().stream().noneMatch(p -> p.position().subtract(Vec3.atCenterOf(q.home)).horizontalDistance() < 90);
        if (lost) {
            end(server, level, q, List.of());
            return;
        }
        if (q.wait-- > 0) return;
        if (!q.down && q.up < HIGH) {
            // They are carried by a wind of their own; the ground follows once their feet are clear.
            for (ServerPlayer p : riders) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LEVITATION, 6, 4, true, false, false));
            boolean clear = riders.stream().allMatch(p -> p.getY() >= top.getY() + 1.95);
            if (!clear && q.stay++ < 12) return;
            if (!clear) riders.stream().filter(p -> p.getY() < top.getY() + 1.95).forEach(p -> p.teleportTo(p.getX(), top.getY() + 2.02, p.getZ()));
            q.stay = 0;
            q.wait = 2;
            shift(level, top, true);
            q.up++;
            Facts.set(server, NS + ":torn", String.valueOf(q.up));
            riders.forEach(p -> q.on.add(p.getUUID()));
            if (q.up % 9 == 0) {
                Fx.sound(level, Vec3.atCenterOf(top), Sounds.get("sfx.crack"), 1.2f, .6f + q.up * .005f);
                Fx.shake(level, Vec3.atCenterOf(top), 14, .8f, 8);
            }
            if (q.up == HIGH) arrived(level, q, riders);
            return;
        }
        if (!q.down) {
            q.stay++;
            BlockPos deck = q.home.above(HIGH + 1);
            int given = q.posts.stream().mapToInt(BorrowedMoon::lent).sum();
            q.guests.removeIf(e -> !e.isAlive());
            if (q.stay % 40 == 0) riders.forEach(p -> p.displayClientMessage(Component.literal("Stones on it: " + given + " of 3. Sneak and use the plumb on a post." + (q.guests.isEmpty() ? "" : " Somebody has come along.")), true));
            if (given < 3 && q.stay < 1800 && !riders.isEmpty()) return;
            for (BlockPos b : q.posts) {
                BorrowedMoon.takeBack(b);
                put(level, b, Blocks.AIR.defaultBlockState());
            }
            q.down = true;
            q.wait = 20;
            Fx.popup(level, Vec3.atCenterOf(deck).add(0, 2, 0), given >= 3 ? "HEAVY ENOUGH" : "IT GETS TIRED", 0xC89B3C, 1.8f);
            Fx.sound(level, Vec3.atCenterOf(deck), Sounds.get("sfx.clank"), 2, .5f);
            return;
        }
        if (q.up > 0) {
            q.wait = 1;
            shift(level, top, false);
            q.up--;
            Facts.set(server, NS + ":torn", String.valueOf(q.up));
            for (ServerPlayer p : riders) {
                p.fallDistance = 0;
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 10, 1, true, false, false));
                Fx.launch(p, new Vec3(p.getKnownMovement().x, -.5, p.getKnownMovement().z));
            }
            return;
        }
        end(server, level, q, riders);
    }

    private static void arrived(ServerLevel level, Piece q, List<ServerPlayer> riders) {
        BlockPos deck = q.home.above(HIGH + 1);
        for (BlockPos b : List.of(deck.offset(4, 0, 0), deck.offset(-4, 0, 0), deck.offset(0, 0, 4))) {
            put(level, b, block("anchor_post"));
            q.posts.add(b.immutable());
        }
        q.stay = 0;
        riders.forEach(p -> {
            p.removeEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
            Fx.title(p, Component.literal("Three stones too light"), Component.literal("Lend them to the posts, and it will sink"), 5, 60, 20);
        });
        for (int i = 0; i < Math.min(4, 1 + riders.size()); i++) {
            Entity e = MobSystem.spawn(level, NS + ":" + (i % 2 == 0 ? "cutout" : "drifter"), deck.offset(i % 2 == 0 ? 3 : -3, 1, i < 2 ? -4 : 4));
            if (e == null) continue;
            e.addTag("wk_moon_scenery");
            q.guests.add(e);
        }
    }

    private static void end(MinecraftServer server, ServerLevel level, Piece q, List<ServerPlayer> riders) {
        q.guests.forEach(Entity::discard);
        for (BlockPos b : q.posts) BorrowedMoon.takeBack(b);
        mend(level, q.home, q.up);
        Facts.set(server, NS + ":torn", "");
        piece = null;
        Vec3 at = Vec3.atCenterOf(q.home.above());
        if (riders.isEmpty()) return;
        Fx.popup(level, at.add(0, 2, 0), "KA-CHUNK", 0xC3CCD6, 2.4f);
        Fx.sound(level, at, SoundEvents.ANVIL_LAND, 2, .5f);
        Fx.shake(level, at, 40, 2.4f, 24);
        Fx.ring(level, ParticleTypes.CLOUD, at, 10, 70);
        for (ServerPlayer p : riders) {
            if (!q.on.contains(p.getUUID())) continue;
            Hooks.signal(p, NS + ":pulled_back");
            Feats.earn(p, NS + ":torn");
        }
    }

    // --- places and races ---------------------------------------------------------------------------------------------

    private static final Map<UUID, long[]> DROPS = new HashMap<>();
    static final int RINGS = 12;

    static void tick(ServerPlayer p) {
        long[] d = DROPS.get(p.getUUID());
        if (d != null) falling(p, d);
        else if (p.tickCount % 5 == 0 && at(p, "drop_start", 14) && !p.onGround()) {
            BlockPos start = WorldSystem.find(p.server, NS + ":drop_start");
            if (p.getY() < start.getY() - 1.5) {
                DROPS.put(p.getUUID(), new long[]{1, p.level().getGameTime()});
                Fx.popup(p.serverLevel(), p.position().add(0, 2, 0), "DROP", 0xF0CF7A, 1.6f);
            }
        }
        if (p.tickCount % 20 != 0) return;
        if (at(p, "crown", 40) && p.onGround()) Feats.earn(p, NS + ":staple_top");
        if (at(p, "chain_top", 4)) Feats.earn(p, NS + ":chain_top");
        if (at(p, "low_room", 6)) Feats.earn(p, NS + ":low_room");
    }

    private static boolean at(ServerPlayer p, String point, double r) {
        BlockPos b = WorldSystem.find(p.server, NS + ":" + point);
        return b != null && Math.abs(p.getY() - b.getY()) < Math.max(4, r / 2) && p.position().subtract(Vec3.atBottomCenterOf(b)).horizontalDistance() < r;
    }

    static void forget(ServerPlayer p) {
        DROPS.remove(p.getUUID());
    }

    /** Twelve lights on the way down. Sneak to fall faster. */
    private static void falling(ServerPlayer p, long[] d) {
        BlockPos next = WorldSystem.find(p.server, NS + ":drop_" + d[0]);
        p.fallDistance = 0;
        if (next == null || p.getAbilities().flying) {
            DROPS.remove(p.getUUID());
            return;
        }
        if (!p.isShiftKeyDown()) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 5, 0, true, false, false));
        else p.removeEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING);
        Vec3 c = Vec3.atCenterOf(next);
        if (p.tickCount % 6 == 0) Fx.line(p.serverLevel(), ParticleTypes.END_ROD, p.position().add(0, -1, 0), p.position().add(c.subtract(p.position()).normalize().scale(5)), .7);
        if (p.getY() > c.y + .5 && !p.onGround()) return;
        if (p.position().subtract(c).horizontalDistance() > 5.2 || p.onGround()) {
            DROPS.remove(p.getUUID());
            Fx.popup(p.serverLevel(), p.position().add(0, 2, 0), "MISSED NUMBER " + d[0], 0xB0463C, 1.3f);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 300, 0, true, false, false));
            return;
        }
        Fx.sound(p.level(), p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, .7f + d[0] * .08f);
        Fx.ring(p.serverLevel(), ParticleTypes.END_ROD, c, 4, 16);
        if (d[0]++ < RINGS) return;
        DROPS.remove(p.getUUID());
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 300, 0, true, false, false));
        double s = (p.level().getGameTime() - d[1]) / 20.0;
        finish(p, "drop", s, new double[]{20, 13, 10}, "Tam", new String[]{"You fell. Everybody falls.", "That was falling on purpose. I can tell.", "I looked away. When I looked back you were down."});
        if (s <= 10) Feats.earn(p, NS + ":drop_gold");
    }

    /** Three steps, each paid once, and somebody who has an opinion. */
    public static void finish(ServerPlayer p, String race, double seconds, double[] steps, String who, String[] says) {
        Fx.popup(p.serverLevel(), p.position().add(0, 2.4, 0), String.format(Locale.ROOT, "%.1f SECONDS", seconds), 0xF0CF7A, 2);
        boolean best = Feats.record(p, NS + ":" + race, seconds);
        int step = 0;
        while (step < 3 && seconds <= steps[step]) step++;
        CompoundTag won = Keeper.of(p).sub("moon_races");
        for (int i = won.getInt(race); i < step; i++) {
            give(p, "stone_chit", 6 + 6 * i);
            if (i == 1) give(p, "bag_silk", 2);
            if (i == 2) give(p, "lunar_fragment", 1);
        }
        won.putInt(race, Math.max(won.getInt(race), step));
        p.sendSystemMessage(Component.literal(who + ": " + (step == 0 ? "You arrived. That is also a result." : says[step - 1]) + (best ? " And it is your best." : "")).withColor(0xE8C33B));
    }

    private static void give(ServerPlayer p, String id, int n) {
        dev.worldkeepers.story.StorySystem.give(p, new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(NS, id)), n));
    }
}
