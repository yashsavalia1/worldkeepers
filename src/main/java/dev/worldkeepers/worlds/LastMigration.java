package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.world.WorldSystem.Site;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * The town walks. It is one building that stands at one of three sites; when a dungeon is beaten it is built at the next one, everybody and everything
 * on its deck is carried over, and the old place keeps six footprints. The facts "town" (where it stands) and "goes" (where it wants to be) are all that is saved.
 */
public final class LastMigration {
    private static final String NS = "last_migration", P = NS + ":";
    private static final List<String> STOPS = List.of("yonder", "yonder_shelf", "yonder_lake");
    /** The dungeon after which it walks to the stop with that number. */
    private static final List<String> AFTER = List.of("", NS + "/sheepfold", NS + "/quarry");
    /** The base of the big beast inside the building, and the height of the deck one stands on. */
    private static final int BX = 88, BY = 2, BZ = 38, DECK = 68;
    private static final Vec3 SQUARE = new Vec3(101, DECK, 43);
    private static final TicketType<ChunkPos> TICKET = TicketType.create("last_migration_town", Comparator.comparingLong(ChunkPos::toLong), 200);

    private static final Set<UUID> ABOARD = new HashSet<>();
    private static final List<WkMob> PARADE = new ArrayList<>();
    private static Vec3 paradeTo;
    private static int paradeAge, waited;

    private LastMigration() {}

    static void init() {
        Bosses.WON.add((server, who, place, at) -> {
            int i = AFTER.indexOf(place);
            if (i > number(server, "goes")) set(server, "goes", String.valueOf(i));
        });
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void enter(ServerPlayer p) {
                Sched.in(4, () -> look(p));
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(LastMigration::tick);
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> catchUp(h.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            ABOARD.clear();
            PARADE.clear();
            LastMigrationExtra.LIVE.clear();
            waited = 0;
        });
        // Whoever plays a part belongs to the running show. Any that come back from disk are leftovers.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains("lm_line") && !LastMigrationExtra.LIVE.contains(e.getUUID())) Sched.in(1, e::discard);
        });
        LastMigrationRelics.init();
        LastMigrationExtra.init();
    }

    // --- where the town is --------------------------------------------------------------------------------------------

    static int number(MinecraftServer s, String fact) {
        try {
            return Integer.parseInt(Facts.get(s, P + fact));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void set(MinecraftServer s, String fact, String value) {
        Facts.set(s, P + fact, value);
    }

    private static Site stop(MinecraftServer s, int i) {
        return WorldSystem.site(s, P + STOPS.get(Mth.clamp(i, 0, STOPS.size() - 1)));
    }

    /** The site where the town stands now. Null before the world exists. */
    public static Site here(MinecraftServer s) {
        return stop(s, number(s, "town"));
    }

    private static Vec3 turn(Vec3 v, Rotation r) {
        return switch (r) {
            case NONE -> v;
            case CLOCKWISE_90 -> new Vec3(-v.z, v.y, v.x);
            case CLOCKWISE_180 -> new Vec3(-v.x, v.y, -v.z);
            case COUNTERCLOCKWISE_90 -> new Vec3(v.z, v.y, -v.x);
        };
    }

    private static Rotation back(Rotation r) {
        return r == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : r == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : r;
    }

    /** From the world into the numbers of the drawing, and the other way. */
    public static Vec3 local(BlockPos center, Rotation r, Vec3 world) {
        Vec3 v = turn(world.subtract(center.getX() + .5, center.getY(), center.getZ() + .5), back(r));
        return new Vec3(v.x + BX, v.y + BY, v.z + BZ);
    }

    public static Vec3 world(BlockPos center, Rotation r, Vec3 local) {
        Vec3 v = turn(new Vec3(local.x - BX, local.y - BY, local.z - BZ), r);
        return new Vec3(center.getX() + .5 + v.x, center.getY() + v.y, center.getZ() + .5 + v.z);
    }

    private static Vec3 local(Site s, Vec3 world) {
        return local(s.center(), s.rotation(), world);
    }

    private static Vec3 world(Site s, Vec3 local) {
        return world(s.center(), s.rotation(), local);
    }

    private static Vec3 carry(Site from, Site to, Vec3 at) {
        return world(to, local(from, at));
    }

    private static boolean aboard(Site s, ServerPlayer p) {
        Vec3 q = local(s, p.position());
        return NS.equals(Worldkeepers.ns(p.level())) && q.x > 18 && q.x < 166 && Math.abs(q.z - BZ) < 34 && q.y > 56 && q.y < 130;
    }

    /** Who has just arrived looks at the whole beast, not at the empty plain behind them. */
    private static void look(ServerPlayer p) {
        Site at = here(p.server);
        BlockPos spawn = at == null || p.hasDisconnected() || !NS.equals(Worldkeepers.ns(p.level())) ? null : WorldSystem.firstSpawn(p.serverLevel());
        if (spawn == null || !spawn.closerThan(p.blockPosition(), 9)) return;
        Vec3 to = world(at, new Vec3(88, 44, 50)).subtract(p.getEyePosition());
        p.connection.teleport(p.getX(), p.getY(), p.getZ(), (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    private static void tick(MinecraftServer s) {
        ServerLevel level = Worldkeepers.level(s, NS);
        if (level == null || level.players().isEmpty()) return;
        if (!PARADE.isEmpty()) parade(level);
        LastMigrationExtra.tick(level);
        if (level.getGameTime() % 10 != 0) return;
        Site here = here(s);
        if (here == null) return;
        for (ServerPlayer p : level.players()) {
            boolean on = aboard(here, p);
            if (!on) ABOARD.remove(p.getUUID());
            else if (ABOARD.add(p.getUUID())) Hooks.signal(p, P + "town");
            // Somebody was up on the deck when the town left.
            if (p.fallDistance > 2 && !on) for (int i = 0; i < STOPS.size(); i++) if (i != number(s, "town") && aboard(stop(s, i), p)) {
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60));
                board(p, here, SQUARE);
            }
        }
        if (level.getGameTime() % 20 == 0 && number(s, "goes") > number(s, "town")) walk(s, level, here, stop(s, number(s, "town") + 1));
    }

    /** One step of the move, once a second: first the town is built at the next stop, then everything goes over at once. */
    private static void walk(MinecraftServer s, ServerLevel level, Site old, Site next) {
        if (next == null) return;
        if (waited++ == 0) {
            WorldSystem.put(s, next.id(), P + "yonder");
            for (ServerPlayer p : level.players()) {
                Fx.title(p, Component.literal("The town walks on"), Component.literal("Next stop: " + Content.str(next.json(), "name", "")), 10, 70, 20);
                Fx.sound(level, p.position(), Sounds.get("sfx.roar"), aboard(old, p) ? 1.6f : .7f, .5f);
            }
        }
        for (Site at : List.of(old, next)) for (int x = at.box().minX() >> 4; x <= at.box().maxX() >> 4; x += 4) for (int z = at.box().minZ() >> 4; z <= at.box().maxZ() >> 4; z += 4) level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(x, z), 4, new ChunkPos(x, z));
        // The forge stands on one of the last pieces. A few more seconds for the rest.
        if (waited < 20 || !whole(level, old) || !whole(level, next) || !level.getBlockState(BlockPos.containing(world(next, new Vec3(104, DECK, 59)))).is(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("worldkeepers:forge")))) return;
        waited = 0;
        List<ServerPlayer> on = level.players().stream().filter(p -> aboard(old, p)).toList();
        List<BlockPos> people = new ArrayList<>();
        float yaw = Mth.wrapDegrees((next.rotation().ordinal() - old.rotation().ordinal()) * 90);
        for (ServerPlayer p : on) {
            Vec3 to = carry(old, next, p.position());
            Fx.flash(p, 0xFFFFE9C0, 26);
            p.stopRiding();
            p.teleportTo(level, to.x, to.y + .1, to.z, p.getYRot() + yaw, p.getXRot());
            p.resetFallDistance();
        }
        chests(level, old, next);
        set(s, "town", String.valueOf(number(s, "town") + 1));
        settle(s, level, next);
        WorldSystem.put(s, old.id(), P + "yonder_rest");
        start(level, old, next);
        for (ServerPlayer p : level.players()) p.sendSystemMessage(Component.literal("The town stands at " + Content.str(next.json(), "name", "its next stop") + " now. Every lit Coach Stop takes you to it.").withColor(0xF2C14E));
    }

    private static boolean whole(ServerLevel level, Site at) {
        for (int x = at.box().minX() >> 4; x <= at.box().maxX() >> 4; x++) for (int z = at.box().minZ() >> 4; z <= at.box().maxZ() >> 4; z++) if (level.getChunkSource().getChunkNow(x, z) == null) return false;
        return true;
    }

    /** Everybody who lives there and the big lamp go along. Their places are the marks of the drawing. */
    private static void settle(MinecraftServer s, ServerLevel level, Site now) {
        Site first = stop(s, 0);
        for (String who : List.of("gerda", "ottoline", "dob", "wen", "rolf")) for (BlockPos at : Dungeons.marks(level, first.center().above(), who.equals("rolf") ? "own:rolf" : "npc:" + P + who))
            MobSystem.place(level, P + who, BlockPos.containing(carry(first, now, Vec3.atBottomCenterOf(at))));
        for (BlockPos at : Dungeons.marks(level, first.center().above(), "waystation:big")) WorldSystem.MARKS.get("waystation").place(level, "big", BlockPos.containing(carry(first, now, Vec3.atBottomCenterOf(at))), now);
        // The way back stands beside the arrival, so it moves too. Without one nobody has come through a portal yet.
        if (Facts.get(s, P + "way_back").equals(Facts.UNKNOWN)) return;
        Portals.FRAMES.stream().filter(f -> f.keys().stream().anyMatch(k -> k.to().equals(NS))).findFirst().ifPresent(f -> {
            for (BlockPos at : Dungeons.marks(level, first.center().above(), "portal_back"))
                Portals.raise(level, Portals.facing(f, BlockPos.containing(carry(first, now, Vec3.atBottomCenterOf(at))), now.rotation().rotate(Direction.EAST), now.center()));
        });
    }

    /** What players have put into chests on the deck stays in them. */
    private static void chests(ServerLevel level, Site old, Site next) {
        var b = old.box();
        for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) {
            for (BlockEntity e : List.copyOf(level.getChunk(x, z).getBlockEntities().values())) {
                BlockPos from = e.getBlockPos();
                if (!(e instanceof Container) || !b.isInside(from) || local(old, Vec3.atBottomCenterOf(from)).y < 8) continue;
                BlockPos to = BlockPos.containing(carry(old, next, Vec3.atBottomCenterOf(from)).add(0, .2, 0));
                if (level.getBlockEntity(to) instanceof Container c && !c.isEmpty()) Containers.dropContents(level, to, c);
                CompoundTag tag = e.saveWithoutMetadata(level.registryAccess());
                level.setBlock(to, e.getBlockState().rotate(Rotation.values()[Math.floorMod(next.rotation().ordinal() - old.rotation().ordinal(), 4)]), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                BlockEntity now = level.getBlockEntity(to);
                if (now == null) continue;
                now.loadWithComponents(tag, level.registryAccess());
                now.setChanged();
                Clearable.tryClear(e);
                level.setBlock(from, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static void board(ServerPlayer p, Site s, Vec3 local) {
        ServerLevel level = Worldkeepers.level(p.server, NS);
        if (level != null) WorldSystem.warp(p, level, BlockPos.containing(world(s, local.add(0, .05, 0))));
        p.displayClientMessage(Component.literal("The town has walked on. It took you along."), true);
    }

    /** Whoever logged out on the deck and comes back after the town has left. */
    private static void catchUp(ServerPlayer p) {
        int now = number(p.server, "town");
        for (int i = 0; i < STOPS.size(); i++) if (i != now && stop(p.server, i) != null && here(p.server) != null && aboard(stop(p.server, i), p)) board(p, here(p.server), local(stop(p.server, i), p.position()));
    }

    // --- what one sees of it from the plain ---------------------------------------------------------------------------

    private static void start(ServerLevel level, Site old, Site next) {
        Vec3 from = Vec3.atBottomCenterOf(old.center()), dir = Vec3.atBottomCenterOf(next.center()).subtract(from).multiply(1, 0, 1).normalize();
        PARADE.forEach(LastMigrationExtra::vanish);
        PARADE.clear();
        paradeTo = Vec3.atBottomCenterOf(next.center());
        paradeAge = 0;
        for (int i = 0; i < 3; i++) {
            Vec3 at = from.subtract(dir.scale(i * 34)).add(new Vec3(-dir.z, 0, dir.x).scale(i == 1 ? 12 : i == 2 ? -12 : 0));
            WkMob m = LastMigrationExtra.puppet(level, P + (i == 0 ? "walking_town" : "walking_house"), at, dir);
            if (m != null) PARADE.add(m);
        }
    }

    private static void parade(ServerLevel level) {
        paradeAge++;
        for (WkMob m : PARADE) {
            Vec3 dir = paradeTo.subtract(m.position()).multiply(1, 0, 1), to = m.position().add(dir.normalize().scale(.34));
            Vec3 at = LastMigrationExtra.surface(level, to.x, to.z);
            if (at == null || dir.length() < 60 || paradeAge > 1600) LastMigrationExtra.vanish(m);
            else LastMigrationExtra.move(m, new Vec3(to.x, Mth.lerp(.1, m.getY(), at.y), to.z), dir);
        }
        PARADE.removeIf(WkMob::isRemoved);
        if (paradeAge % 16 == 0 && !PARADE.isEmpty()) {
            Vec3 at = PARADE.getFirst().position();
            Fx.sound(level, at, Sounds.get("sfx.step_beast"), 4, .55f);
            Fx.shake(level, at, 70, .35f, 7);
        }
    }
}
