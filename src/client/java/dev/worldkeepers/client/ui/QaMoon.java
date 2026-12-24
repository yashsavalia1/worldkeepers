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

/** Pictures of world 8: Yellow Town, the Tall Office, what repeats over the land, and rooms of the three dungeons. */
public final class QaMoon {
    private QaMoon() {}

    public static void init() {
        Scenes.add("moon_arrival", mc -> server(mc, p -> WorldSystem.warp(p, "borrowed_moon")), 400);
        site("town", 0, 1, 14, 0, 14, -60);
        site("town", 0, 34, 52, 0, 4, -6);
        site("town", 12, 2, 4, 28, 3, -9);
        site("town", -12, 2, -2, -30, 2, -10);
        site("tall_office", 0, 20, 70, 0, 50, 0);
        site("tall_office", 0, 2, 14, 0, 2, -10);
        site("tall_office", 0, 67, 22, 0, 66, -18);
        site("standing_sea", 0, 6, 28, 0, 14, -20);
        site("ship_graveyard", -40, 14, 48, 0, 2, 0);
        for (String id : new String[]{"farm", "tunnels", "harbour", "lamp_street", "crack", "grey_fields"}) outside(id);
        for (String r : new String[]{"wheat_field", "windmill", "cow_shed", "big_barn"}) inside("farm", r);
        for (String r : new String[]{"girder_hall", "staple_rows", "lift_shaft", "stapler_hall"}) inside("tunnels", r);
        for (String r : new String[]{"ship_deck", "wet_street", "light_tower", "whale_basin"}) inside("harbour", r);
    }

    /** From one place of a building to another, both counted from its base as it was drawn. */
    private static void site(String id, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("moon_" + id + "_" + Scenes.ALL.keySet().stream().filter(n -> n.startsWith("moon_" + id)).count(), mc -> server(mc, p -> {
            WorldSystem.Site s = WorldSystem.site(p.server, "borrowed_moon:" + id);
            System.out.println("QA " + id + " " + (s == null ? "nowhere" : s.center().toShortString()));
            if (s != null) look(p, spot(s, x, y, z), spot(s, tx, ty, tz));
        }), 260);
    }

    /** From in front of it and a little above. */
    private static void outside(String id) {
        Scenes.add("moon_" + id, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "borrowed_moon");
            BlockPos at = Dungeons.nearest(level, "borrowed_moon/" + id, BlockPos.ZERO);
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
        Scenes.add("moon_" + id + "_" + room, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "borrowed_moon");
            for (int i = 0; i < 40; i++) {
                BlockPos at = Dungeons.nearest(level, "borrowed_moon/" + id, new BlockPos((int) (Math.cos(i) * i * 60), 80, (int) (Math.sin(i) * i * 60)));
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
        p.teleportTo(Worldkeepers.level(p.server, "borrowed_moon"), from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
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
