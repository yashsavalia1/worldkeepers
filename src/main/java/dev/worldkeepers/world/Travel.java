package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.world.Plan.Place;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Finding places and getting people there in one piece. */
final class Travel {
    private static final Map<UUID, Long> INSIDE = new HashMap<>();
    private record Journey(ServerPlayer player, ServerLevel from) {}
    private static final Map<UUID, Journey> MOVING = new HashMap<>();
    private static Map<String, GlobalPos> index = Map.of();

    private Travel() {}

    static void forget() {
        INSIDE.clear();
        MOVING.clear();
        index = Map.of();
    }

    // ------------------------------------------------------------ where things are

    /** Every named mark of every site, whether or not it has ever been loaded. */
    static void add(Map<String, GlobalPos> out, ResourceKey<Level> dimension, WorldSystem.Site site, Build build) {
        for (Build.Mark m : build.marks) {
            int colon = m.key().indexOf(':');
            if (colon < 0) continue;
            String kind = m.key().substring(0, colon), arg = m.key().substring(colon + 1);
            if (kind.equals("sign") || kind.equals("chest") || kind.equals("gate")) continue;
            if (kind.equals("mob")) arg = arg.replaceAll(":\\d+$", "");
            GlobalPos at = GlobalPos.of(dimension, Plan.at(site, m));
            out.putIfAbsent(kind + ":" + arg, at);
            if (kind.equals("point")) out.put(arg, at);
            else out.putIfAbsent(arg, at);
        }
    }

    static GlobalPos locate(MinecraftServer server, String id) {
        if (index.isEmpty() && !Plan.all().isEmpty()) {
            Map<String, GlobalPos> all = new HashMap<>();
            for (Plan plan : Plan.all()) for (Place p : plan.places) add(all, plan.level.dimension(), p.site(), p.build());
            Content.each("changes", (ns, c) -> Content.objects(c, "ops").forEach(op -> {
                Build b = Build.get(Content.str(op, "build", ""));
                if (b == null) return;
                for (Plan plan : Plan.all()) {
                    Place p = plan.place(Content.str(op, "site", ""));
                    if (p != null) add(all, plan.level.dimension(), p.site(), b);
                }
            }));
            for (Plan plan : Plan.all()) for (Place p : plan.places) all.putIfAbsent(p.site().id(), GlobalPos.of(plan.level.dimension(), p.site().center()));
            index = all;
        }
        return index.get(id);
    }

    // ------------------------------------------------------------ safe ground

    private static boolean stands(ServerLevel level, Entity e, BlockPos p) {
        BlockState under = level.getBlockState(p.below()), at = level.getBlockState(p);
        if (under.getCollisionShape(level, p.below()).isEmpty() || !under.getFluidState().isEmpty() || !at.getFluidState().isEmpty() || !level.getFluidState(p.above()).isEmpty()) return false;
        if (at.is(WorldSystem.GATE) || at.is(BlockTags.FIRE) || under.is(Blocks.MAGMA_BLOCK) || under.is(BlockTags.CAMPFIRES) || under.is(Blocks.CACTUS)) return false;
        double top = under.getCollisionShape(level, p.below()).max(Direction.Axis.Y);
        return top > .4 && top <= 1 && level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(p.getX() + .5, p.getY(), p.getZ() + .5));
    }

    /** The nearest place where e can stand. Where there is no floor within reach, a small one is laid. */
    static BlockPos safe(ServerLevel level, Entity e, BlockPos want) {
        BlockPos at = want.atY(Math.max(level.getMinBuildHeight() + 2, Math.min(level.getMaxBuildHeight() - 3, want.getY())));
        for (int r = 0; r <= 8; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !level.hasChunkAt(at.offset(dx, 0, dz))) continue;
            for (int i = 0; i < (r == 0 ? 24 : 16); i++) {
                BlockPos p = at.offset(dx, i % 2 == 0 ? i / 2 : -(i + 1) / 2, dz);
                if (stands(level, e, p)) return p;
            }
        }
        for (int y = at.getY(); y > Math.max(level.getMinBuildHeight(), at.getY() - 60); y--) if (stands(level, e, at.atY(y))) return at.atY(y);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos p = at.offset(dx, -1, dz);
            if (level.getBlockState(p).canBeReplaced()) level.setBlockAndUpdate(p, Build.state("minecraft:smooth_stone"));
        }
        return at;
    }

    /** The free ground next to somebody in a wall, rather than the top of that wall. */
    static BlockPos beside(ServerLevel level, Entity e) {
        BlockPos at = e.blockPosition();
        return BlockPos.betweenClosedStream(at.offset(-3, -1, -3), at.offset(3, 2, 3)).map(BlockPos::immutable).sorted(java.util.Comparator.comparingDouble(at::distSqr))
                .filter(p -> level.hasChunkAt(p) && stands(level, e, p)).findFirst().orElseGet(() -> safe(level, e, at));
    }

    /** Out of a wall that has just grown around somebody. */
    static void free(ServerPlayer p) {
        BlockPos to = beside(p.serverLevel(), p);
        p.teleportTo(to.getX() + .5, to.getY(), to.getZ() + .5);
        p.resetFallDistance();
    }

    // ------------------------------------------------------------ going there

    static void warp(ServerPlayer player, String target) {
        MinecraftServer server = player.server;
        ServerLevel level = target.isEmpty() || target.contains(":") ? null : Worldkeepers.level(server, target);
        if (level != null) {
            arrive(player, level);
            return;
        }
        GlobalPos at = locate(server, target);
        if (at == null) {
            Worldkeepers.LOG.error("No place called {}", target);
            return;
        }
        level = server.getLevel(at.dimension());
        Plan plan = Plan.of(level);
        Place site = plan == null ? null : plan.place(target);
        if (site == null) {
            go(player, level, at.pos(), player.getYRot());
            return;
        }
        // To a site: its own spawn mark, else a few steps before the front door.
        for (Build.Mark m : site.build().marks) if (m.key().equals("spawn")) {
            go(player, level, Plan.at(site.site(), m), yaw(site));
            return;
        }
        Direction front = site.site().rotation().rotate(site.build().front);
        var box = site.site().box();
        int reach = front.getAxis() == Direction.Axis.X ? (front.getStepX() > 0 ? box.maxX() - at.pos().getX() : at.pos().getX() - box.minX()) : front.getStepZ() > 0 ? box.maxZ() - at.pos().getZ() : at.pos().getZ() - box.minZ();
        go(player, level, site.pad() == null ? at.pos().above() : at.pos().relative(front, Math.max(0, reach) + 2).above(), front.getOpposite().toYRot());
    }

    private static float yaw(Place p) {
        return p.site().rotation().rotate(p.build().front).toYRot();
    }

    private static void arrive(ServerPlayer player, ServerLevel level) {
        Plan plan = Plan.of(level);
        BlockPos at = plan == null || plan.flat ? null : plan.spawn();
        if (at != null) {
            go(player, level, at, yaw(plan.places.stream().filter(p -> Layout.arrival(p.site())).findFirst().orElse(plan.places.getFirst())));
        } else if (plan == null || plan.wild) {
            go(player, level, level.getSharedSpawnPos(), level.getSharedSpawnAngle());
        } else {
            int y = plan.land.ground(0, 0);
            go(player, level, new BlockPos(0, y == Land.NONE ? plan.land.level() + 1 : y + 1, 0), 0);
        }
    }

    /** Loads the target first, then moves the player with mount and followers. */
    static void go(ServerPlayer player, ServerLevel level, BlockPos at, float yaw) {
        Journey pending = MOVING.get(player.getUUID());
        if (pending != null && pending.player() == player && pending.from() == player.serverLevel()) return;
        Journey journey = new Journey(player, player.serverLevel());
        MOVING.put(player.getUUID(), journey);
        ChunkPos chunk = new ChunkPos(at);
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 3, at);
        wait(journey, level, at, yaw, 0, System.nanoTime());
    }

    private static void wait(Journey journey, ServerLevel level, BlockPos at, float yaw, int tries, long since) {
        Sched.in(tries == 0 ? 1 : 2, () -> {
            ServerPlayer player = journey.player();
            if (MOVING.get(player.getUUID()) != journey) return;
            ServerPlayer p = player;
            if (p.serverLevel() != journey.from() || p.isRemoved() || p.hasDisconnected() || !p.isAlive()) {
                MOVING.remove(player.getUUID());
                return;
            }
            boolean ready = true;
            for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) ready &= level.getChunkSource().getChunkNow((at.getX() >> 4) + i, (at.getZ() >> 4) + k) != null;
            if (ready) land(p, level, at, yaw);
            else if (tries < 280 || System.nanoTime() - since < 120_000_000_000L) {
                // The ticket ends after 300 ticks, and a slow computer needs longer for a new world.
                if (tries % 50 == 49) level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(at), 3, at);
                if (tries % 20 == 0 && System.nanoTime() - since > 5_000_000_000L) p.displayClientMessage(Component.literal("The other side is still being drawn."), true);
                wait(journey, level, at, yaw, tries + 1, since);
            } else {
                MOVING.remove(player.getUUID());
                p.displayClientMessage(Component.literal("The other side did not get finished. Try once more."), true);
                Worldkeepers.LOG.error("{} in {} did not load", at, level.dimension().location());
            }
        });
    }

    private static void land(ServerPlayer player, ServerLevel level, BlockPos at, float yaw) {
        MOVING.remove(player.getUUID());
        INSIDE.put(player.getUUID(), (long) player.server.getTickCount() + 20);
        // Whoever only sits behind gets off and travels alone, the driver stays where they are.
        if (player.getRootVehicle().getControllingPassenger() instanceof net.minecraft.world.entity.player.Player driver && driver != player) player.stopRiding();
        Entity root = player.getRootVehicle();
        BlockPos to = safe(level, root, at);
        Vec3 pos = Vec3.atBottomCenterOf(to);
        List<TamableAnimal> pets = player.serverLevel().getEntitiesOfClass(TamableAnimal.class, player.getBoundingBox().inflate(12), t -> player.getUUID().equals(t.getOwnerUUID()) && !t.isOrderedToSit() && !t.isPassenger() && t != root);
        String from = Worldkeepers.ns(player.level());
        DimensionTransition go = new DimensionTransition(level, pos, Vec3.ZERO, yaw, 0, DimensionTransition.DO_NOTHING);
        root.changeDimension(go);
        pets.forEach(t -> t.changeDimension(go));
        player.resetFallDistance();
        player.invulnerableTime = 60;
        level.playSound(null, to, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .5f, .6f);
        String ns = Worldkeepers.ns(level);
        JsonObject world = Content.world(ns);
        if (!ns.equals(from) && world.has("name")) {
            Fx.title(player, Component.literal(Content.str(world, "name", "")).withColor(Content.color(Content.str(world, "tint", null), 0xFFFFFF)), Component.literal(Content.str(world, "subtitle", "")), 15, 60, 25);
        }
    }

    // ------------------------------------------------------------ gateways

    private static CompoundTag note(ServerPlayer p, Vec3 at) {
        CompoundTag t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putInt("x", (int) Math.floor(at.x));
        t.putInt("y", (int) Math.floor(at.y));
        t.putInt("z", (int) Math.floor(at.z));
        t.putFloat("yaw", p.getYRot() + 180);
        return t;
    }

    private static boolean follow(ServerPlayer p, CompoundTag t) {
        if (!t.contains("dim")) return false;
        ServerLevel level = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
        if (level == null) return false;
        go(p, level, new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z")), t.getFloat("yaw"));
        return true;
    }

    /** Called every tick while somebody stands in the shimmer. Acts on the first one only. */
    static void enter(ServerPlayer p, String to) {
        long now = p.server.getTickCount();
        Long last = INSIDE.get(p.getUUID());
        if (last == null || now > last) INSIDE.put(p.getUUID(), now + 10);
        else {
            if (last < now + 10) INSIDE.put(p.getUUID(), now + 10);
            return;
        }
        String here = Worldkeepers.ns(p.level());
        if (to.equals(here) || to.equals("back")) {
            if (!follow(p, Keeper.of(p).sub("came").getCompound(here))) warp(p, "firstmark");
            return;
        }
        Vec3 look = p.getDeltaMovement().horizontalDistanceSqr() > 1e-4 ? p.getDeltaMovement().multiply(1, 0, 1).normalize() : Vec3.directionFromRotation(0, p.getYRot());
        if (!to.equals("firstmark") && !Facts.get(p.server, to + ":gate").equals("open")) {
            JsonObject world = Content.world(to);
            int act = Content.integer(world, "act", 0);
            p.displayClientMessage(Component.literal(Content.str(world, "name", to) + " is still wet paint. " + (act > 1 ? "This gateway opens in Act " + act + " of the story." : "Somebody has to open this gateway first.")), true);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, .5f);
            Fx.launch(p, look.scale(-.55).add(0, .15, 0));
            return;
        }
        Vec3 back = p.position().subtract(look.scale(2));
        Keeper.of(p).sub("came").put(to, note(p, back));
        warp(p, to);
    }

    static void bind(ServerPlayer p, BlockPos at) {
        Keeper.of(p).tag().put("home", note(p, Vec3.atBottomCenterOf(at)));
    }

    static void home(ServerPlayer p) {
        if (!follow(p, Keeper.of(p).sub("home"))) warp(p, "firstmark");
    }

    /** Two seconds of standing still, then home. */
    static boolean stone(ServerPlayer p, ItemStack stack) {
        if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
        p.getCooldowns().addCooldown(stack.getItem(), 60);
        Vec3 from = p.position();
        float health = p.getHealth();
        p.displayClientMessage(Component.literal("The stone grows warm. Hold still."), true);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, .7f, 1.4f);
        boolean[] broken = {false};
        Sched.repeat(20, 2, i -> {
            if (broken[0] || p.isRemoved()) return;
            if (p.position().distanceToSqr(from) > 1 || p.getHealth() < health) {
                broken[0] = true;
                p.displayClientMessage(Component.literal("The stone cools. You moved, or something moved you."), true);
                p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, .7f, 1.4f);
                return;
            }
            Fx.ring(p.serverLevel(), ParticleTypes.END_ROD, p.position().add(0, .1 + i * .1, 0), 1.2 - i * .05, 6);
            if (i < 19) return;
            p.getCooldowns().addCooldown(stack.getItem(), 1200);
            home(p);
        });
        return true;
    }

    /** A gateway pane outside of any arch we filled: ask the nearest gate mark where it leads. */
    static boolean touch(ServerPlayer p, ServerLevel level, BlockPos pos) {
        Plan plan = Plan.of(level);
        String to = null;
        double least = 144;
        if (plan != null) for (Place place : plan.places) for (Build.Mark m : place.build().marks) {
            double d = m.key().startsWith("gate:") ? Plan.at(place.site(), m).distSqr(pos) : least;
            if (d >= least) continue;
            least = d;
            to = m.key().substring(5);
        }
        if (to != null) enter(p, to);
        else p.displayClientMessage(Component.literal("Cold glass. Nobody has drawn the other side yet."), true);
        return true;
    }
}
