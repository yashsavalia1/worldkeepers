package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

/** Pictures of world 1: the arrival, the ways and every place that is there once. */
public final class QaFirst {
    private QaFirst() {}

    public static void init() {
        QaWild.init();
        site("town", 0, 1, 13, 0, 4, -20);
        site("town", 0, 1, 60, 0, 6, 0);
        site("town", -10, 26, 40, 10, 0, -10);
        site("town", -21, 3, 38, -25, 2, 30);
        site("town", 15, 1, 12, 26, 2, 10);
        site("town", 0, 1, 58, 0, 40, 240);
        site("town", 5, 1, -30, 0, 2, -32);
        site("giants_rest", 0, 2, -62, 0, 18, 0);
        site("giants_rest", 0, 16, -24, 0, 22, 34);
        site("barley_farm", 0, 2, 32, 0, 5, -10);
        cover();
        for (String id : new String[]{"fort", "cellar", "watchtower", "pond"}) outside(id);
        for (String r : new String[]{"gatehouse", "first_yard", "second_yard", "mess_hall", "stable", "lookout", "snare_yard", "last_yard"}) inside("fort", r);
        for (String r : new String[]{"way_in", "strangled_hall", "mushroom_hall", "wine_cellar", "guest_rooms", "glow_vein", "root_stair", "heart_chamber"}) inside("cellar", r);
    }

    /** From one place of a building to another, both counted from its base as it was drawn. */
    private static void site(String id, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("first_" + id + "_" + Scenes.ALL.keySet().stream().filter(n -> n.startsWith("first_" + id)).count(), mc -> server(mc, p -> {
            WorldSystem.Site s = WorldSystem.site(p.server, "firstmark:" + id);
            if (s != null) look(p, spot(s, x, y, z), spot(s, tx, ty, tz));
        }), 200);
    }

    /** Writes down how much ground lies over every room of the cellars around the town. */
    private static void cover() {
        Scenes.add("first_cellar_cover", mc -> server(mc, p -> {
            ServerLevel level = p.server.overworld();
            Set<BlockPos> seen = new HashSet<>();
            for (int i = 0; i < 12; i++) {
                BlockPos at = Dungeons.nearest(level, "firstmark/cellar", new BlockPos((int) (Math.cos(i) * i * 130), 64, (int) (Math.sin(i) * i * 130)));
                if (at == null || !seen.add(at)) continue;
                StringBuilder out = new StringBuilder("QA cover of the cellar at " + at.toShortString() + ":");
                for (Spread.Room r : Dungeons.at(level, at).rooms()) {
                    var b = r.box();
                    int least = 99, open = 0;
                    for (int x = b.minX(); x <= b.maxX(); x += 7) for (int z = b.minZ(); z <= b.maxZ(); z += 7) {
                        level.getChunk(x >> 4, z >> 4);
                        least = Math.min(least, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1 - b.maxY());
                        if (level.getBrightness(LightLayer.SKY, new BlockPos(x, b.minY() + 2, z)) > 0) open++;
                    }
                    out.append(' ').append(r.id().substring(r.id().indexOf('_') + 1)).append(' ').append(least).append(open > 0 ? " SKY " + open : "").append(',');
                }
                System.out.println(out);
            }
        }), 400);
    }

    /** From in front of it and a little above. */
    private static void outside(String id) {
        Scenes.add("first_" + id, mc -> server(mc, p -> {
            BlockPos at = Dungeons.nearest(p.server.overworld(), "firstmark/" + id, BlockPos.ZERO);
            System.out.println("QA " + id + " " + at);
            if (at == null) return;
            Spread.Spot s = Dungeons.at(p.server.overworld(), at);
            Direction out = s == null || s.out() == null ? Direction.SOUTH : s.out();
            int k = s == null || s.out() == null ? 34 : -34;
            look(p, Vec3.atBottomCenterOf(at).add(out.getStepX() * k, 7, out.getStepZ() * k), Vec3.atBottomCenterOf(at).add(0, 8, 0));
        }), 260);
    }

    /** From a corner of the room to the opposite one. The game looks for a dungeon near the town that has the room. */
    private static void inside(String id, String room) {
        Scenes.add("first_" + id + "_" + room, mc -> server(mc, p -> {
            for (int i = 0; i < 40; i++) {
                BlockPos at = Dungeons.nearest(p.server.overworld(), "firstmark/" + id, new BlockPos((int) (Math.cos(i) * i * 60), 64, (int) (Math.sin(i) * i * 60)));
                Spread.Spot s = at == null ? null : Dungeons.at(p.server.overworld(), at);
                if (s == null) continue;
                for (Spread.Room r : s.rooms()) if (r.id().endsWith(id + "_" + room)) {
                    var b = r.box();
                    ServerLevel level = p.server.overworld();
                    p.setGameMode(GameType.SPECTATOR);
                    Vec3 middle = new Vec3((b.minX() + b.maxX() + 1) / 2., b.minY() + 1.5, (b.minZ() + b.maxZ() + 1) / 2.);
                    // The free spot furthest from the middle, or the picture shows the inside of a wall.
                    BlockPos eye = BlockPos.betweenClosedStream(b.minX() + 1, b.minY() + 1, b.minZ() + 1, b.maxX() - 1, b.minY() + 1, b.maxZ() - 1).map(BlockPos::immutable)
                        .filter(q -> BlockPos.betweenClosedStream(q.offset(-1, 0, -1), q.offset(1, 2, 1)).allMatch(c -> level.getBlockState(c).getCollisionShape(level, c).isEmpty())).max(Comparator.comparingDouble(q -> middle.distanceToSqr(Vec3.atCenterOf(q)))).orElse(BlockPos.containing(middle));
                    look(p, Vec3.atBottomCenterOf(eye), middle);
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
        p.teleportTo(p.server.overworld(), from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private static void server(Minecraft mc, java.util.function.Consumer<ServerPlayer> run) {
        mc.options.hideGui = true;
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            Difficulty.set(server, Difficulty.FAIR);
            for (String f : new String[]{"faced", "welcomed", "woke"}) Keeper.of(p).flag("firstmark:" + f, true);
            run.accept(p);
        });
    }
}
