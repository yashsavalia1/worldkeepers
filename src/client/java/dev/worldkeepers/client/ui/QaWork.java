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

/** Pictures of world 3: the town and its first islands, the three entrances and rooms behind them. */
public final class QaWork {
    private QaWork() {}

    public static void init() {
        Scenes.add("work_arrival", mc -> server(mc, p -> {
            WorldSystem.warp(p, "workshop");
            ServerLevel level = Worldkeepers.level(p.server, "workshop");
            java.util.Map<String, Integer> land = new java.util.TreeMap<>();
            for (int x = -1200; x <= 1200; x += 40) for (int z = -1200; z <= 1200; z += 40) if (x * x + z * z > 160 * 160) land.merge(level.getUncachedNoiseBiome(x >> 2, 25, z >> 2).unwrapKey().map(k -> k.location().getPath()).orElse("?"), 1, Integer::sum);
            System.out.println("QA land " + land);
        }), 360);
        site("home", 150, 90, 150, 0, 0, 0);
        site("home", -10, 4, -8, 12, 2, -40);
        site("home", -34, 6, 34, -46, 3, 14);
        site("home", 38, 5, -9, 38, 2, -34);
        site("first_pines", 20, 14, 50, 0, 6, 0);
        site("first_ropes", 50, 14, 18, 0, 4, 0);
        site("first_paper", 10, 14, -50, 0, 4, 0);
        site("yard", 0, 8, 44, 0, 14, 0);
        for (String id : new String[]{"kiln", "shelf", "painting"}) {
            boolean kiln = id.equals("kiln");
            outside(id, id, kiln ? 46 : 70, 24, kiln ? 20 : 14);
            outside(id, id + "_near", 34, 5, 6);
        }
        for (String r : new String[]{"glue_vats", "fire_channel", "fire_chamber"}) inside("kiln", r);
        for (String r : new String[]{"train_set", "hook_shaft", "top_shelf"}) inside("shelf", r);
        for (String r : new String[]{"yellow_field", "portraits", "wet_corner"}) inside("painting", r);
    }

    /** From one place of a building to another, both counted from its base as it was drawn. */
    private static void site(String id, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("work_" + id + "_" + Scenes.ALL.keySet().stream().filter(n -> n.startsWith("work_" + id)).count(), mc -> server(mc, p -> {
            WorldSystem.Site s = WorldSystem.site(p.server, "workshop:" + switch (id) { case "first_pines" -> "pine_islands"; case "first_ropes" -> "rope_islands"; case "first_paper" -> "paper_islands"; default -> id; });
            System.out.println("QA " + id + " " + (s == null ? "nowhere" : s.center().toShortString()));
            if (s != null) look(p, spot(s, x, y, z), spot(s, tx, ty, tz));
        }), 260);
    }

    /** From in front of its door: far away and a little above, or close by. */
    private static void outside(String id, String name, int far, int high, int look) {
        Scenes.add("work_" + name, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "workshop");
            BlockPos at = Dungeons.nearest(level, "workshop/" + id, BlockPos.ZERO);
            System.out.println("QA " + name + " " + at);
            if (at == null) return;
            Spread.Spot s = Dungeons.at(level, at);
            if (s == null) return;
            // at is the middle of the entrance room, the Waystation stands before the front and less far to the side.
            Vec3 base = Vec3.atBottomCenterOf(at), d = s.marks().stream().filter(m -> m.key().contains("waystation")).findFirst().map(m -> Vec3.atBottomCenterOf(m.at()).subtract(base)).orElseThrow();
            Vec3 way = Math.abs(d.x) > Math.abs(d.z) ? new Vec3(Math.signum(d.x), 0, 0) : new Vec3(0, 0, Math.signum(d.z));
            System.out.println("QA " + name + " way " + way + " marks " + s.marks().stream().filter(m -> m.key().contains("waystation") || m.key().startsWith("foe:") && m.at().distSqr(at) < 1600).map(m -> m.key() + " " + m.at().subtract(at).toShortString()).toList());
            look(p, base.add(way.scale(far)).add(way.z * far * .2, high, -way.x * far * .2), base.add(0, look, 0));
        }), 300);
    }

    /** From a corner of the room to the opposite one, in the next dungeon that has it. */
    private static void inside(String id, String room) {
        Scenes.add("work_" + id + "_" + room, mc -> server(mc, p -> {
            ServerLevel level = Worldkeepers.level(p.server, "workshop");
            for (int i = 0; i < 40; i++) {
                BlockPos at = Dungeons.nearest(level, "workshop/" + id, new BlockPos((int) (Math.cos(i) * i * 60), 64, (int) (Math.sin(i) * i * 60)));
                Spread.Spot s = at == null ? null : Dungeons.at(level, at);
                if (s == null) continue;
                for (Spread.Room r : s.rooms()) if (r.id().endsWith(id + "_" + room)) {
                    var b = r.box();
                    p.setGameMode(GameType.SPECTATOR);
                    look(p, new Vec3(b.minX() + 2.5, b.minY() + (b.getYSpan() > 10 ? 9 : 3), b.minZ() + 2.5), new Vec3(b.maxX() - 1, b.minY() + 1, b.maxZ() - 1));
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
        p.teleportTo(Worldkeepers.level(p.server, "workshop"), from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> run) {
        mc.options.hideGui = true;
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            Difficulty.set(server, Difficulty.FAIR);
            run.accept(server.getPlayerList().getPlayers().getFirst());
        });
    }
}
