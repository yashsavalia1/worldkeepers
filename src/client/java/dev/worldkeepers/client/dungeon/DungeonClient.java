package dev.worldkeepers.client.dungeon;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.Spread;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiConsumer;

/** Pictures of every dungeon for ./check shots NAMES real: dungeon_firstmark_cellar_out, _door, _chest, _boss. */
public final class DungeonClient {
    private DungeonClient() {}

    public static void init() {
        Scenes.add("dungeon_grid", mc -> mc.getSingleplayerServer().execute(() -> {
            var server = mc.getSingleplayerServer();
            BlockPos hub = server.getPlayerList().getPlayers().getFirst().blockPosition();
            for (String ns : Content.namespaces()) for (String s : new String[]{"dungeons", "spread"}) Content.objects(Content.file(ns), s).forEach(d -> {
                ServerLevel level = Worldkeepers.level(server, ns);
                java.util.List<Integer> far = new java.util.ArrayList<>();
                long start = System.nanoTime();
                for (int x = -600; x <= 600; x += 200) for (int z = -600; z <= 600; z += 200) {
                    BlockPos from = (ns.equals("firstmark") ? hub : BlockPos.ZERO).offset(x, 0, z);
                    Spread.Spot o = Spread.nearest(level, ns + "/" + Content.str(d, "id", ""), from, q -> true);
                    far.add(o == null ? 9999 : (int) Math.hypot(o.at().getX() - from.getX(), o.at().getZ() - from.getZ()));
                }
                far.sort(null);
                Worldkeepers.LOG.info("HARNESS grid {}/{}: usual {}, 9 of 10 {}, most {}, {} ms", ns, Content.str(d, "id", ""), far.get(far.size() / 2), far.get(far.size() * 9 / 10), far.getLast(), (System.nanoTime() - start) / 1000000);
            });
        }), 100);
        for (String ns : Content.namespaces()) for (String s : new String[]{"dungeons", "spread"}) Content.objects(Content.file(ns), s).forEach(d -> {
            String id = Content.str(d, "id", ""), name = "dungeon_" + ns + "_" + id;
            add(name + "_out", ns, id, 240, (p, o) -> {
                Vec3 c = o.at().getCenter();
                look(p, c.add(26, 16, 26), c.add(0, 4, 0));
            });
            if (s.equals("spread")) return;
            add(name + "_door", ns, id, 160, (p, o) -> {
                Vec3 door = o.door().getCenter();
                look(p, door.subtract(new Vec3(o.out().step()).scale(9)).add(o.out().getStepZ() * 3, 1, o.out().getStepX() * 3), door);
            });
            for (String kind : new String[]{"treasure", "miniboss"}) add(name + (kind.equals("miniboss") ? "_boss" : "_chest"), ns, id, 160, (p, o) -> o.rooms().stream().filter(r -> r.kind().equals(kind)).findFirst().ifPresent(r -> {
                BoundingBox b = r.inside();
                look(p, new Vec3(b.minX() + 1.5, b.minY() + 4.5, b.minZ() + 1.5), new Vec3(b.maxX(), b.minY(), b.maxZ()));
            }));
        });
    }

    private static void add(String name, String ns, String id, int ticks, BiConsumer<Eye, Spread.Spot> run) {
        Scenes.add(name, mc -> mc.getSingleplayerServer().execute(() -> {
            ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            ServerLevel level = Worldkeepers.level(p.server, ns);
            long start = System.nanoTime();
            Spread.Spot s = Spread.nearest(level, ns + "/" + id, p.level() == level ? p.blockPosition() : BlockPos.ZERO, x -> true);
            Worldkeepers.LOG.info("HARNESS {}: {} in {} ms", name, s == null ? "none" : s.key() + " at " + s.at().toShortString() + ", " + s.rooms().size() + " rooms", (System.nanoTime() - start) / 1000000);
            if (s != null) run.accept(new Eye(p, level), s);
        }), ticks);
    }

    private record Eye(ServerPlayer p, ServerLevel level) {}

    private static void look(Eye who, Vec3 eye, Vec3 to) {
        ServerPlayer p = who.p;
        Vec3 d = to.subtract(eye);
        p.stopRiding();
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(who.level, eye.x, eye.y - 1.6, eye.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }
}
