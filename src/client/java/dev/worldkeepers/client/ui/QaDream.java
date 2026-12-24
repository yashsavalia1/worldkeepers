package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Pictures of world 6, each awake and in the dream (name ends in _d): the town, the castle, what repeats over the land, rooms, and both bosses as the dream shows them. */
public final class QaDream {
    private static final String NS = "sleeping_kingdom";

    private QaDream() {}

    public static void init() {
        Scenes.add("dream_arrival", mc -> QaSun.server(mc, p -> WorldSystem.warp(p, NS)), 400);
        site("town", "lull", 0, 34, 92, 0, 6, 10);
        site("square", "lull", 0, 5, 56, 0, 6, 20);
        site("shops", "lull", 22, 6, 46, 42, 2, 26);
        site("kitchen", "lull", 20, 4, 36, 32, 2, 48);
        site("beds", "lull", -30, 14, -38, 20, 10, -38);
        site("castle", "kings_house", 0, 40, 125, 0, 34, 0);
        site("hall", "kings_house", 0, 30, -3, 0, 25, -26);
        for (String id : new String[]{"mill", "belfry", "shut_gate", "pine", "maze", "lavender_fields"}) outside(id);
        for (String r : new String[]{"loom_hall", "dye_works", "wheel_pool", "cog_room"}) inside("mill", r);
        for (String r : new String[]{"half_stairs", "gear_room", "dial_floor", "bell_chamber"}) inside("belfry", r);
        for (String r : new String[]{"both_walls", "long_table", "cells", "waiting_yard"}) inside("shut_gate", r);
        // Both as they stand there while the dream is open.
        Scenes.add("dream_king", mc -> QaSun.server(mc, p -> stage(p, "osbert", "king_asleep", false)), 260);
        Scenes.add("dream_king_d", mc -> QaSun.server(mc, p -> stage(p, "osbert", "king_asleep", true)), 260);
        Scenes.add("dream_crowd", mc -> QaSun.server(mc, p -> stage(p, "long_queue", "crowd_apart", false)), 260);
        Scenes.add("dream_crowd_d", mc -> QaSun.server(mc, p -> stage(p, "long_queue", "crowd_apart", true)), 260);
    }

    private static void both(String name, java.util.function.BiConsumer<ServerPlayer, Integer> scene) {
        Scenes.add("dream_" + name, mc -> QaSun.server(mc, p -> scene.accept(p, 0)), 300);
        Scenes.add("dream_" + name + "_d", mc -> QaSun.server(mc, p -> scene.accept(p, WorldSystem.mirror(NS))), 300);
    }

    /** From one place of a building to another, both counted from its base as it was drawn. */
    private static void site(String name, String id, double x, double y, double z, double tx, double ty, double tz) {
        both(name, (p, off) -> {
            WorldSystem.Site s = WorldSystem.site(p.server, NS + ":" + id);
            look(p, spot(s, x, y, z).add(off, 0, 0), spot(s, tx, ty, tz).add(off, 0, 0));
        });
    }

    private static void outside(String id) {
        both(id, (p, off) -> {
            ServerLevel level = Worldkeepers.level(p.server, NS);
            BlockPos at = Dungeons.nearest(level, NS + "/" + id, BlockPos.ZERO);
            System.out.println("QA " + id + " " + at);
            if (at == null) return;
            Spread.Spot s = Dungeons.at(level, at);
            // In front of a dungeon is where its rooms are not.
            Direction out = Direction.SOUTH;
            double far = -1;
            if (s != null) for (Direction d : Direction.Plane.HORIZONTAL) {
                double q = Math.sqrt(s.box().getCenter().distSqr(at.relative(d, 50)));
                if (q > far) {
                    far = q;
                    out = d;
                }
            }
            look(p, Vec3.atBottomCenterOf(at).add(off + out.getStepX() * 62 + out.getStepZ() * 14, 22, out.getStepZ() * 62 - out.getStepX() * 14), Vec3.atBottomCenterOf(at).add(off, 14, 0));
        });
    }

    /** The room out of the nearest dungeon that has it, or null. */
    private static Spread.Room room(ServerLevel level, String id, String room) {
        for (int i = 0; i < 40; i++) {
            BlockPos at = Dungeons.nearest(level, NS + "/" + id, new BlockPos((int) (Math.cos(i) * i * 30), 80, (int) (Math.sin(i) * i * 30)));
            Spread.Spot s = at == null ? null : Dungeons.at(level, at);
            if (s != null) for (Spread.Room r : s.rooms()) if (r.id().endsWith(id + "_" + room)) return r;
        }
        return null;
    }

    private static void inside(String id, String room) {
        both(id + "_" + room, (p, off) -> {
            Spread.Room r = room(Worldkeepers.level(p.server, NS), id, room);
            System.out.println("QA " + room + " " + (r == null ? "nowhere" : r.box()));
            if (r == null) return;
            var b = r.box();
            p.setGameMode(GameType.SPECTATOR);
            look(p, new Vec3(b.minX() + 2.5 + off, b.minY() + (b.getYSpan() > 10 ? 10 : 3), b.minZ() + 2.5), new Vec3(b.maxX() - 1 + off, b.minY() + 1, b.maxZ() - 1));
        });
    }

    private static void stage(ServerPlayer p, String boss, String twin, boolean dream) {
        ServerLevel level = Worldkeepers.level(p.server, NS);
        BlockPos hall = WorldSystem.find(p.server, NS + ":hall");
        int off = dream ? WorldSystem.mirror(NS) : 0;
        Vec3 at = hall.getCenter().add(off, 0, 0);
        look(p, at.add(5, 2, 5), at.add(-1, 1, -1));
        level.getChunkAt(BlockPos.containing(at));
        MobSystem.spawn(level, NS + ":" + (dream ? twin : boss), BlockPos.containing(at));
    }

    private static Vec3 spot(WorldSystem.Site s, double x, double y, double z) {
        Vec3 v = switch (s.rotation()) {
            case NONE -> new Vec3(x, y, z);
            case CLOCKWISE_90 -> new Vec3(-z, y, x);
            case CLOCKWISE_180 -> new Vec3(-x, y, -z);
            default -> new Vec3(z, y, -x);
        };
        return Vec3.atBottomCenterOf(s.center()).add(v);
    }

    private static void look(ServerPlayer p, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from.add(0, 1.6, 0));
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(Worldkeepers.level(p.server, NS), from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }
}
