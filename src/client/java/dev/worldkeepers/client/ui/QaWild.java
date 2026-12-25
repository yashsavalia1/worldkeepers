package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Pictures of the open land: every zone of every world, and what one sees outside the first town's gates. */
public final class QaWild {
    private QaWild() {}

    public static void init() {
        for (int i = 0; i < 4; i++) {
            int side = i;
            Scenes.add("gate_" + i, mc -> QaSun.server(mc, p -> {
                BoundingBox b = WorldSystem.site(p.server, "firstmark:town").box();
                BlockPos c = b.getCenter();
                int x = side == 0 ? b.maxX() + 4 : side == 1 ? b.minX() - 4 : c.getX(), z = side == 2 ? b.maxZ() + 4 : side == 3 ? b.minZ() - 4 : c.getZ();
                stand(p, p.server.overworld(), x, z, new float[]{-90, 90, 0, 180}[side], 2);
            }), 500);
        }
        for (String ns : Content.namespaces()) for (var z : Content.objects(Content.world(ns), "zones")) {
            if (z.has("mirror") && z.get("mirror").getAsBoolean()) continue;
            String id = Content.str(z, "id", "");
            Scenes.add("land_" + ns + "_" + id.substring(id.indexOf(':') + 1), mc -> QaSun.server(mc, p -> land(p, ns, id)), 420);
        }
    }

    private static void land(ServerPlayer p, String ns, String id) {
        ServerLevel level = Worldkeepers.level(p.server, ns);
        List<WorldSystem.Site> sites = WorldSystem.sites(p.server, ns);
        for (int r = 60; r < 2600; r += 20) for (int k = 0; k < r / 12; k++) {
            double a = k * Math.PI * 24 / r;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            BlockPos at = new BlockPos(x, 80, z);
            if (!in(level, at, id) || !in(level, at.south(30), id) || !in(level, at.south(60), id) || sites.stream().anyMatch(s -> s.box().inflatedBy(ns.equals("firstmark") ? 40 : 12).isInside(at.atY(s.center().getY())))) continue;
            if (ns.equals("firstmark") && (level.getBiome(at).value().getBaseTemperature() < .3 || level.getChunk(x >> 4, z >> 4) == null || level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, at).getY() < 65)) continue;
            // Islands: only where the ground goes on in front of the camera.
            if (ns.equals("workshop") && (floor(level, x, z) < 20 || floor(level, x, z + 12) < 20 || floor(level, x, z + 24) < 20 || floor(level, x, z + 12) > floor(level, x, z) + 5)) continue;
            if (!clear(level, x, z)) continue;
            stand(p, level, x, z, 0, 7);
            return;
        }
        Worldkeepers.LOG.info("WILD {} not found", id);
    }

    private static int floor(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        // World 4 lies under a roof.
        if (!level.dimension().location().getNamespace().equals("buried_sun")) return top;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, top - 1, z);
        while (at.getY() > level.getMinBuildHeight() && !level.getBlockState(at).isAir()) at.move(0, -1, 0);
        while (at.getY() > level.getMinBuildHeight() && level.getBlockState(at).isAir()) at.move(0, -1, 0);
        return at.getY() + 1;
    }

    /** Nothing in front of the camera. */
    private static boolean clear(ServerLevel level, int x, int z) {
        int y = floor(level, x, z) + 8;
        for (int dz = 0; dz < 14; dz++) for (int dx = -2; dx < 3; dx++) for (int dy = -1; dy < 2; dy++) if (!level.getBlockState(new BlockPos(x + dx, y + dy, z + dz)).isAir()) return false;
        return true;
    }

    private static boolean in(ServerLevel level, BlockPos at, String id) {
        var z = WorldSystem.zone(level, at);
        return z != null && Content.str(z, "id", "").equals(id);
    }

    private static void stand(ServerPlayer p, ServerLevel level, int x, int z, float yaw, int up) {
        level.getChunk(x >> 4, z >> 4);
        int y = floor(level, x, z);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(level, x + .5, y + up, z + .5, yaw, up > 3 ? 18 : 6);
        Sched.in(380, () -> census(level, x, z));
    }

    /** What grows within 40 blocks, for the log. */
    private static void census(ServerLevel level, int x0, int z0) {
        Map<String, Integer> all = new TreeMap<>();
        for (int x = x0 - 40; x <= x0 + 40; x++) for (int z = z0 - 40; z <= z0 + 40; z++) {
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            for (int y = top; y > top - 24; y--) {
                var id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(x, y, z)).getBlock());
                if (id.getNamespace().equals("regions_unexplored")) all.merge(id.getPath(), 1, Integer::sum);
            }
        }
        Worldkeepers.LOG.info("WILD {} {} {}: {} kinds {}", level.dimension().location(), x0, z0, all.size(), all);
    }
}
