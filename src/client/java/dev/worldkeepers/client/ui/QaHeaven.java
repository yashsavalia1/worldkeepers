package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Pictures of world 10: arrival, town, White Dome, what repeats over the land, and four rooms of each dungeon. */
public final class QaHeaven {
    private static final String NS = "false_heaven";

    private QaHeaven() {}

    public static void init() {
        Scenes.add("sky_arrival", mc -> QaSun.server(mc, p -> WorldSystem.warp(p, NS)), 500);
        site("town", "town", 60, 70, 110, 0, 5, 0);
        site("square", "town", 0, 9, 20, 0, 6, -4);
        site("forge", "town", 6, 8, 6, 20, 5, -3);
        site("bakery", "town", -6, 7, 4, -22, 5, -4);
        site("yellow_door", "town", 0, 7, 14, -14, 6, 13);
        site("machine", "town", -4, 8, -6, -16, 6, -17);
        site("practice", "town", 24, 9, 4, 34, 5, -3);
        site("veins", "town", -12, 4, 94, -26, 3, 84);
        site("dome", "white_dome", 30, 20, 120, 0, 45, 0);
        site("dome_inside", "white_dome", 0, 10, 24, 0, 16, 0);
        site("dome_from_town", "town", 0, 8, 10, 0, 30, -200);
        site("fountain", "fountain", 26, 18, 52, 0, 4, 0);
        for (String id : new String[]{"banquet", "vault", "bell_tower", "gardens", "sewing_house", "broken_stairs"}) outside(id);
        for (String r : new String[]{"long_table", "dance_floor", "gift_room", "head_table"}) inside("banquet", r);
        for (String r : new String[]{"coin_hall", "ring_hall", "big_drawers", "great_safe"}) inside("vault", r);
        for (String r : new String[]{"wind_hall", "loose_gallery", "bell_store", "bell_chamber"}) inside("bell_tower", r);
        floating();
        down();
        attic();
    }

    /** The whole Bell Tower on its cloud, and the ribbons in its wind hall seen from inside. */
    private static void floating() {
        Scenes.add("sky_tower_far", mc -> QaSun.server(mc, p -> {
            BlockPos at = Dungeons.nearest(Worldkeepers.level(p.server, NS), NS + "/bell_tower", BlockPos.ZERO);
            Direction out = Dungeons.at(Worldkeepers.level(p.server, NS), at).out();
            p.setGameMode(GameType.SPECTATOR);
            look(p, Vec3.atBottomCenterOf(at).add(out.getStepX() * 105 + out.getStepZ() * 45, 45, out.getStepZ() * 105 - out.getStepX() * 45), Vec3.atBottomCenterOf(at).add(0, 45, 0));
        }), 600);
    }

    /** From the rim of the Broken Stairs: does one see the Sky Gold? */
    private static void down() {
        Scenes.add("sky_stairs_down", mc -> QaSun.server(mc, p -> {
            BlockPos at = Dungeons.nearest(Worldkeepers.level(p.server, NS), NS + "/broken_stairs", BlockPos.ZERO);
            look(p, Vec3.atBottomCenterOf(at).add(14, 6, 12), Vec3.atBottomCenterOf(at).add(-8, -48, -6));
        }), 300);
    }

    private static void attic() {
        Scenes.add("sky_attic", mc -> QaSun.server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, NS);
            BlockPos at = Dungeons.nearest(level, NS + "/sewing_house", BlockPos.ZERO), chest = Dungeons.marks(level, at, "find:attic_chest").getFirst();
            look(p, Vec3.atBottomCenterOf(chest).add(Vec3.atBottomCenterOf(at).subtract(Vec3.atBottomCenterOf(chest)).multiply(.9, 0, .9)).add(0, 1, 0), Vec3.atBottomCenterOf(chest).add(0, 1, 0));
        }), 300);
    }

    private static void site(String name, String id, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("sky_" + name, mc -> QaSun.server(mc, p -> {
            WorldSystem.Site s = WorldSystem.site(p.server, NS + ":" + id);
            look(p, spot(s, x, y, z), spot(s, tx, ty, tz));
        }), 300);
    }

    private static void outside(String id) {
        Scenes.add("sky_" + id, mc -> QaSun.server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, NS);
            BlockPos at = Dungeons.nearest(level, NS + "/" + id, BlockPos.ZERO);
            System.out.println("QA " + id + " " + at);
            if (at == null) return;
            Spread.Spot s = Dungeons.at(level, at);
            Direction out = s == null || !s.dungeon() ? Direction.SOUTH : s.out();
            double up = id.equals("bell_tower") ? 60 : 24;
            look(p, Vec3.atBottomCenterOf(at).add(out.getStepX() * 58 + out.getStepZ() * 14, up, out.getStepZ() * 58 - out.getStepX() * 14), Vec3.atBottomCenterOf(at).add(0, up - 16, 0));
        }), 300);
    }

    private static void inside(String id, String room) {
        Scenes.add("sky_" + id + "_" + room, mc -> QaSun.server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, NS);
            for (int i = 0; i < 40; i++) {
                BlockPos at = Dungeons.nearest(level, NS + "/" + id, new BlockPos((int) (Math.cos(i) * i * 30), 80, (int) (Math.sin(i) * i * 30)));
                Spread.Spot s = at == null ? null : Dungeons.at(level, at);
                if (s != null) for (Spread.Room r : s.rooms()) if (r.id().endsWith(id + "_" + room)) {
                    var b = r.box();
                    p.setGameMode(GameType.SPECTATOR);
                    look(p, new Vec3(b.minX() + 2.5, b.minY() + (b.getYSpan() > 10 ? 10 : 3), b.minZ() + 2.5), new Vec3(b.maxX() - 1, b.minY() + 1, b.maxZ() - 1));
                    return;
                }
            }
            System.out.println("QA " + room + " nowhere");
        }), 300);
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
