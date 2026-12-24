package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Pictures of world 4: the city, the temple, what repeats over the land, and rooms of the three dungeons. */
public final class QaSun {
    private QaSun() {}

    public static void init() {
        Scenes.add("sun_arrival", mc -> server(mc, p -> WorldSystem.warp(p, "buried_sun")), 400);
        site("city", 0, 1, 20, 0, 14, -26);
        site("city", 0, 40, 56, 0, 30, 0);
        site("city", -20, 1, 14, -36, 2, 11);
        site("city", 22, 1, -13, 38, 2, -13);
        site("city", -21, 1, -14, -38, 2, -13);
        site("city", 26, 2, 13, 38, 2, 13);
        site("city", -20, 6, -20, -34, 0, -33);
        site("city", -31, 1, 16, -36, 1, 11);
        site("city", 6, 60, 60, 0, 104, 160);
        site("temple", 0, 6, -70, 0, 50, 0);
        site("temple", 0, 44, -26, 0, 46, 10);
        for (String id : new String[]{"mines", "library", "kings_stair", "winter_garden", "light_river", "slag_fields", "pale_forest", "ice_edge"}) outside(id);
        for (String r : new String[]{"cart_tunnel", "guard_bunks", "pump_hall", "rail_end"}) inside("mines", r);
        for (String r : new String[]{"reading_hall", "moth_nest", "well_of_books", "last_shelf"}) inside("library", r);
        for (String r : new String[]{"great_flight", "dance_floor", "blue_chapel", "shut_hall"}) inside("kings_stair", r);
    }

    /** From one place of a building to another, both counted from its base as it was drawn. */
    private static void site(String id, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("sun_" + id + "_" + Scenes.ALL.keySet().stream().filter(n -> n.startsWith("sun_" + id)).count(), mc -> server(mc, p -> {
            WorldSystem.Site s = WorldSystem.site(p.server, "buried_sun:" + id);
            System.out.println("QA " + id + " " + (s == null ? "nowhere" : s.center().toShortString()));
            if (s != null) look(p, spot(s, x, y, z), spot(s, tx, ty, tz));
        }), 260);
    }

    /** From in front of it and a little above. */
    private static void outside(String id) {
        Scenes.add("sun_" + id, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "buried_sun");
            BlockPos at = Dungeons.nearest(level, "buried_sun/" + id, BlockPos.ZERO);
            System.out.println("QA " + id + " " + at);
            if (at == null) return;
            Spread.Spot s = Dungeons.at(level, at);
            // The waystation always stands on the side one comes from.
            Vec3 mid = Vec3.atBottomCenterOf(at), way = s == null ? Vec3.ZERO : s.marks().stream().filter(m -> m.key().contains("waystation")).findFirst().map(m -> m.at().getCenter().subtract(mid).multiply(1, 0, 1)).orElse(new Vec3(0, 0, 1));
            look(p, mid.add(way.normalize().scale(62)).add(0, 20, 0), mid.add(0, 14, 0));
        }), 300);
    }

    /** From a corner of the room to the opposite one, in the next dungeon that has it. */
    private static void inside(String id, String room) {
        Scenes.add("sun_" + id + "_" + room, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "buried_sun");
            for (int i = 0; i < 40; i++) {
                BlockPos at = Dungeons.nearest(level, "buried_sun/" + id, new BlockPos((int) (Math.cos(i) * i * 60), 112, (int) (Math.sin(i) * i * 60)));
                Spread.Spot s = at == null ? null : Dungeons.at(level, at);
                if (s == null) continue;
                for (Spread.Room r : s.rooms()) if (r.id().endsWith(id + "_" + room)) {
                    var b = r.box();
                    p.setGameMode(GameType.SPECTATOR);
                    look(p, new Vec3(b.minX() + (b.getXSpan() > 20 && b.getZSpan() > 20 ? 14.5 : 2.5), b.minY() + (b.getYSpan() > 10 ? 9 : 3), b.minZ() + 2.5), new Vec3(b.maxX() - 1, b.minY() + 1, b.maxZ() - 1));
                    System.out.println("QA " + room + " " + b);
                    return;
                }
            }
            System.out.println("QA nowhere: " + room);
        }), 260);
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
        p.teleportTo(Worldkeepers.level(p.server, "buried_sun"), from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** For the scenes of other worlds: both places count from the middle of the site. */
    static void look(ServerPlayer p, String ns, String site, Vec3 from, Vec3 to) {
        Vec3 c = Vec3.atBottomCenterOf(WorldSystem.site(p.server, ns + ":" + site).center()), at = c.add(from), d = to.subtract(from);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(Worldkeepers.level(p.server, ns), at.x, at.y - 1.6, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> run) {
        mc.options.hideGui = true;
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            Difficulty.set(server, Difficulty.FAIR);
            run.accept(server.getPlayerList().getPlayers().getFirst());
        });
    }
}
