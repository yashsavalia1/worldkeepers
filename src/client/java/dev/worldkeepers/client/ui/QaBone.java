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

/** Pictures of world 7: arrival, village, gardens, the Giant's Hand, what repeats over the land, and three rooms of each dungeon. */
public final class QaBone {
    private static final String NS = "bone_orchard";

    private QaBone() {}

    public static void init() {
        Scenes.add("bones_arrival", mc -> QaSun.server(mc, p -> WorldSystem.warp(p, NS)), 400);
        site("street", "village", -34, 5, 0, 20, 5, 0);
        site("forge", "village", 16, 4, 4, 14, 2, -12);
        site("village", "village", -90, 46, 90, 10, 6, 0);
        site("gardens", "gardens", -34, 20, 34, 0, 0, 0);
        site("hand", "giants_hand", 34, 24, 62, 0, 32, -20);
        site("table", "giants_hand", 10, 12, 4, 0, 6, -30);
        for (String id : new String[]{"boar_farm", "skull", "compost_pit", "giants_coat", "rib_hills", "orchard", "footprint_pond"}) outside(id);
        for (String r : new String[]{"hollow_pumpkin", "boar_barn", "queens_yard"}) inside("boar_farm", r);
        for (String r : new String[]{"brain_hall", "eye_room", "molar_ring"}) inside("skull", r);
        for (String r : new String[]{"mushroom_hall", "moss_garden", "drum_floor"}) inside("compost_pit", r);
    }

    private static void site(String name, String id, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("bones_" + name, mc -> QaSun.server(mc, p -> {
            WorldSystem.Site s = WorldSystem.site(p.server, NS + ":" + id);
            look(p, spot(s, x, y, z), spot(s, tx, ty, tz));
        }), 300);
    }

    private static void outside(String id) {
        Scenes.add("bones_" + id, mc -> QaSun.server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, NS);
            BlockPos at = Dungeons.nearest(level, NS + "/" + id, BlockPos.ZERO);
            System.out.println("QA " + id + " " + at);
            if (at == null) return;
            Spread.Spot s = Dungeons.at(level, at);
            Direction out = s == null || !s.dungeon() ? Direction.SOUTH : s.out();
            look(p, Vec3.atBottomCenterOf(at).add(out.getStepX() * 58 + out.getStepZ() * 14, 24, out.getStepZ() * 58 - out.getStepX() * 14), Vec3.atBottomCenterOf(at).add(0, 8, 0));
        }), 300);
    }

    private static void inside(String id, String room) {
        Scenes.add("bones_" + id + "_" + room, mc -> QaSun.server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, NS);
            for (int i = 0; i < 40; i++) {
                BlockPos at = Dungeons.nearest(level, NS + "/" + id, new BlockPos((int) (Math.cos(i) * i * 30), 80, (int) (Math.sin(i) * i * 30)));
                Spread.Spot s = at == null ? null : Dungeons.at(level, at);
                if (s != null) for (Spread.Room r : s.rooms()) if (r.id().endsWith(id + "_" + room)) {
                    var b = r.box();
                    p.setGameMode(GameType.SPECTATOR);
                    look(p, new Vec3(b.minX() + 4.5, b.minY() + (b.getYSpan() > 10 ? 12 : 3), b.minZ() + 4.5), new Vec3(b.maxX() - 1, b.minY() + 1, b.maxZ() - 1));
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
