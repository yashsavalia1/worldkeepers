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
    private static BlockPos middle;

    private Probes() {}

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** A town without houses around this place, or Firstmark again. */
    public static void flat(ServerPlayer p, BlockPos mid) {
        middle = mid;
        Vec3 m = mid == null ? null : Vec3.atBottomCenterOf(mid);
        Raid.where = mid == null ? Raid::firstmark : s -> new Raid.Town(p.serverLevel(), m, List.of(m.add(13, 0, 0), m.add(-13, 0, 0), m.add(0, 0, 13)), List.of(m.add(3, 0, 3), m.add(-3, 0, 3), m.add(0, 0, -4)), 60);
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
        return EventsSystem.RAID.left(Raid.where.apply(s).level());
    }

    /** Why a hunt does not end. */
    public static String huntLeft(MinecraftServer s, ServerPlayer p) {
        WkMob m = EventsSystem.HUNT.beast();
        if (m == null) return ", no beast, the player at " + p.position() + " on " + (p.onGround() ? "ground" : "nothing");
        return ", beast " + m.tickCount + " ticks old at " + m.position() + (p.serverLevel().isPositionEntityTicking(m.blockPosition()) ? "" : " on ground that stands still") + ", health " + m.getHealth() + ", the player at " + p.position();
    }

    /** A trail as a hunt in this world would lay it, empty if there is no dry place for a den. */
    public static List<Vec3> trail(MinecraftServer s, String ns) {
        return Hunt.path(s, dev.worldkeepers.Worldkeepers.level(s, ns), ns);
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

    /** Fair on real Firstmark ground, or a camp laid outside a gate when that search cannot run. */
    public static boolean fair(MinecraftServer s, ServerPlayer p) {
        end(s);
        Fair.lay(null);
        Facts.set(s, EventsSystem.SWITCH, null);
        if (EventsSystem.force(s, "fair")) return true;
        ServerLevel over = s.overworld();
        BlockPos stone = WorldSystem.find(s, "firstmark:first_stone");
        BlockPos gate = WorldSystem.find(s, "firstmark:outside_marker");
        BlockPos mid;
        if (stone != null && gate != null) {
            Vec3 out = new Vec3(gate.getX() - stone.getX(), 0, gate.getZ() - stone.getZ());
            out = out.lengthSqr() < 1 ? new Vec3(0, 0, -1) : out.normalize();
            mid = Fair.ground(over, (int) Math.round(gate.getX() + out.x * 32), (int) Math.round(gate.getZ() + out.z * 32));
        } else {
            BlockPos at = p.level() == over ? p.blockPosition() : over.getSharedSpawnPos();
            mid = Fair.ground(over, at.getX(), at.getZ() - 32);
        }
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
        if (!ns.equals("firstmark")) Facts.set(s, ns + ":resolution", "keep");
        if (!Weather.force(s, ns)) return false;
        Weather.hurry(s, false);
        return true;
    }

    public static boolean raid(MinecraftServer s, ServerPlayer p) {
        end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
        if (WorldSystem.find(s, "firstmark:first_stone") == null) flat(p, p.blockPosition());
        if (!EventsSystem.force(s, "raid")) return false;
        Hooks.signal(p, "events:raid_yes");
        Hooks.signal(p, "events:raid_ready");
        return true;
    }

    public static Vec3 raidAt(MinecraftServer s) {
        Raid.Town town = Raid.where.apply(s);
        return town == null ? null : town.middle();
    }

    /** The Marker Gate, where the first wave comes in. */
    public static Vec3 raidGate(MinecraftServer s) {
        Raid.Town town = Raid.where.apply(s);
        return town == null || town.gates().isEmpty() ? raidAt(s) : town.gates().getFirst();
    }

    /** Where most of the wave is now, or null. */
    public static Vec3 raidFocus(MinecraftServer s) {
        return EventsSystem.RAID.focus();
    }

    /** Old Jingle, with the prints of the first stretch to see. */
    public static List<Vec3> huntTrail(MinecraftServer s, ServerPlayer p) {
        if (!huntDen(s, p)) return List.of();
        EventsSystem.tag(s, EventsSystem.HUNT).putInt("trail", 1);
        Facts.set(s, "events:trail", "1");
        EventsSystem.HUNT.show(s);
        return EventsSystem.HUNT.tracks(s).path();
    }

    /** Old Jingle, trail already at the den. */
    public static boolean huntDen(MinecraftServer s, ServerPlayer p) {
        end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
        Facts.set(s, "events:wanted", "old_jingle");
        if (!EventsSystem.force(s, "hunt")) return false;
        CompoundTag t = EventsSystem.tag(s, EventsSystem.HUNT);
        t.putInt("trail", 4);
        t.putLong("since", EventsSystem.clock(s));
        Facts.set(s, "events:trail", "4");
        BlockPos at = den(s);
        if (at != null) s.overworld().getChunk(at);
        return at != null;
    }

    public static BlockPos den(MinecraftServer s) {
        var nodes = EventsSystem.peek(s).getCompound("hunt").getList("nodes", Tag.TAG_LONG);
        return nodes.isEmpty() ? null : BlockPos.of(((net.minecraft.nbt.LongTag) nodes.get(nodes.size() - 1)).getAsLong());
    }
}
