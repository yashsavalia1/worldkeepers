package dev.worldkeepers.events;

import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** What the tests and the cameras need from the inside. */
public final class Probes {
    private Probes() {}

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** Raids come to this place, three ways of 13 blocks lead to it, or to where people are again. */
    public static void flat(ServerPlayer p, BlockPos mid) {
        Raid.where = mid == null ? Raid::find : s -> new Raid.Camp(p.serverLevel(), mid, List.of(mid.east(13), mid.west(13), mid.south(13)));
    }

    public static void end(MinecraftServer s) {
        EventsSystem.stop(s);
    }

    public static long wait(MinecraftServer s, String id) {
        return EventsSystem.data(s).getLong("next_" + id) - EventsSystem.clock(s);
    }

    public static void hurry(MinecraftServer s) {
        EventsSystem.RAID.hurry();
    }

    /** Why a wave does not end. */
    public static String raidLeft(MinecraftServer s) {
        return EventsSystem.RAID.state();
    }

    /** Why a hunt does not end. */
    public static String huntLeft(MinecraftServer s, ServerPlayer p) {
        WkMob m = EventsSystem.HUNT.beast();
        if (m == null) return ", no beast, the player at " + p.position() + " on " + (p.onGround() ? "ground" : "nothing");
        return ", beast " + m.tickCount + " ticks old at " + m.position() + (p.serverLevel().isPositionEntityTicking(m.blockPosition()) ? "" : " on ground that stands still") + ", health " + m.getHealth() + ", the player at " + p.position();
    }

    /** A trail as a hunt in this world would lay it, empty if there is no dry place for a den. */
    public static List<Vec3> trail(MinecraftServer s, String ns) {
        ServerLevel level = dev.worldkeepers.Worldkeepers.level(s, ns);
        var sites = WorldSystem.sites(s, ns);
        return Hunt.path(s, level, ns, sites.isEmpty() ? level.getSharedSpawnPos() : sites.getFirst().center().offset(sites.getFirst().box().getXSpan(), 0, 0));
    }

    /** Everybody of this wave falls over. Returns how many there were. */
    public static int fell(MinecraftServer s, ServerPlayer by) {
        List<WkMob> all = List.copyOf(EventsSystem.RAID.crew());
        for (WkMob m : all) if (m.tickCount > 30) {
            m.invulnerableTime = 0;
            m.hurt(m.damageSources().playerAttack(by), m.getMaxHealth() * 40);
        }
        return all.size();
    }

    public static int staged(MinecraftServer s) {
        int n = 0;
        for (ServerLevel l : s.getAllLevels()) for (Entity e : l.getAllEntities()) if (e != null && !e.isRemoved() && e.isAlive() && e.getTags().contains("wk_event")) n++;
        return n;
    }

    /** Walks to the open mark and touches it, or finishes the beast. */
    public static void follow(MinecraftServer s, ServerPlayer p) {
        Hunt h = EventsSystem.HUNT;
        if (h.beast() != null) {
            if (h.beast().tickCount > 20) {
                h.beast().invulnerableTime = 0;
                h.beast().hurt(p.damageSources().playerAttack(p), h.beast().getMaxHealth() * 40);
            }
            return;
        }
        Tracks t = h.tracks(s);
        if (t.path().isEmpty()) return;
        Vec3 to = t.path().getLast();
        p.serverLevel().getChunk(new ChunkPos(BlockPos.containing(to)).x, new ChunkPos(BlockPos.containing(to)).z);
        p.teleportTo(to.x + 1, Hunt.floor(p.serverLevel(), BlockPos.containing(to)).getY(), to.z);
        // Nobody sends movement for a made-up player, so its chunks would stay where it was born.
        p.serverLevel().getChunkSource().move(p);
        for (Entity e : p.serverLevel().getEntitiesOfClass(Interaction.class, new AABB(BlockPos.containing(to)).inflate(6, 16, 6))) Stage.press(e, p);
    }

    /** The fair where it looks for a place itself, or beside this player when that search finds none. */
    public static boolean fair(MinecraftServer s, ServerPlayer p) {
        end(s);
        Fair.lay(null);
        Facts.set(s, EventsSystem.SWITCH, null);
        if (EventsSystem.force(s, "fair")) return true;
        ServerLevel over = s.overworld();
        BlockPos at = p.level() == over ? p.blockPosition() : over.getSharedSpawnPos(), mid = Fair.ground(over, at.getX(), at.getZ() - 32);
        Fair.lay(mid);
        return EventsSystem.force(s, "fair");
    }

    public static BlockPos camp(MinecraftServer s) {
        CompoundTag t = EventsSystem.peek(s).getCompound("fair");
        return t.contains("at") ? BlockPos.of(t.getLong("at")) : null;
    }

    public static Direction campFace(MinecraftServer s) {
        return Direction.from2DDataValue(EventsSystem.peek(s).getCompound("fair").getInt("face"));
    }

    public static BlockPos ground(ServerLevel level, double x, double z) {
        return Fair.ground(level, (int) Math.floor(x), (int) Math.floor(z));
    }

    public static BlockPos floor(ServerLevel level, BlockPos p) {
        return Hunt.floor(level, p);
    }

    public static boolean weather(MinecraftServer s, String ns) {
        end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
        if (!Weather.force(s, ns)) return false;
        Weather.hurry(s, false);
        return true;
    }

    /** Around this player, wherever that is. */
    public static boolean raid(MinecraftServer s, ServerPlayer p) {
        end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
        flat(p, p.blockPosition());
        boolean on = EventsSystem.force(s, "raid");
        flat(null, null);
        return on;
    }

    /** Where a raid would come to somebody by itself, or null. */
    public static BlockPos raidPlace(MinecraftServer s) {
        Raid.Camp c = Raid.where.apply(s);
        return c == null ? null : c.at();
    }

    /** Where most of the wave is now, or null. */
    public static Vec3 raidFocus(MinecraftServer s) {
        return EventsSystem.RAID.focus();
    }

    /** The hunt in the world of this player, with the footprints of the first stretch to see. */
    public static List<Vec3> huntTrail(MinecraftServer s, ServerPlayer p) {
        end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
        return EventsSystem.force(s, "hunt") ? EventsSystem.HUNT.tracks(s).path() : List.of();
    }

    /** The same, already at the den. */
    public static boolean huntDen(MinecraftServer s, ServerPlayer p) {
        if (huntTrail(s, p).isEmpty()) return false;
        EventsSystem.tag(s, EventsSystem.HUNT).putInt("trail", 4);
        p.serverLevel().getChunk(den(s));
        return true;
    }

    /** Every creature a raid or a hunt brings, with whether it is the last one of a raid. */
    public static java.util.Map<String, Boolean> creatures() {
        java.util.Map<String, Boolean> all = new java.util.LinkedHashMap<>();
        for (Raid.Party x : Raid.PARTIES) {
            for (String id : x.crew()) all.put(id, false);
            all.put(x.leader(), true);
        }
        for (Hunt.Beast b : Hunt.BEASTS) all.put(b.id(), false);
        return all;
    }

    public static WkMob guest(ServerLevel level, String id, BlockPos at) {
        return Raid.guest(level, id, at);
    }

    /** Names the events use without their world in front: what a raid or a hunt pays, trophies, what the weather brings. */
    public static List<String> things() {
        List<String> all = new java.util.ArrayList<>();
        for (Raid.Party x : Raid.PARTIES) all.addAll(Goods.spoils(x.ns()).keySet());
        for (Hunt.Beast b : Hunt.BEASTS) {
            all.addAll(Goods.spoils(b.ns()).keySet());
            all.add("events:trophy_" + b.mob());
            for (String scene : b.mark()) for (String x : scene.split(",")) all.add(x.contains(":") ? x : "minecraft:" + x);
            for (String x : b.den().split(",")) all.add(x.contains(":") ? x : "minecraft:" + x);
        }
        for (Weather.Kind k : Weather.KINDS) all.add("events:" + k.thing());
        return all;
    }

    public static BlockPos den(MinecraftServer s) {
        var nodes = EventsSystem.peek(s).getCompound("hunt").getList("nodes", Tag.TAG_LONG);
        return nodes.isEmpty() ? null : BlockPos.of(((net.minecraft.nbt.LongTag) nodes.get(nodes.size() - 1)).getAsLong());
    }
}
