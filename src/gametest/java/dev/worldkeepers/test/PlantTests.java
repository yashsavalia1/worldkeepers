package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** Counts what of Regions Unexplored grows in every zone, four spots of nine chunks each. Needs real land: run plants=Plant="WK_LAND=1". */
public class PlantTests implements FabricGameTest {
    private static final String RU = "regions_unexplored";

    /** Our buildings only stand in Minecraft's biomes. With those of the other mod the town of world 1 is missing. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void noForeignBiomes(GameTestHelper t) {
        var on = net.regions_unexplored.config.RUConfigHandler.COMMON.biomePlacements.placements.entrySet().stream().filter(e -> e.getValue().canGenerate()).map(e -> e.getKey().location()).toList();
        t.assertTrue(on.isEmpty(), "Regions Unexplored may put its own biomes into the land: " + on);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 24000, batch = "plants")
    public void everyZoneGrows(GameTestHelper t) {
        if (System.getenv("WK_LAND") == null) {
            t.succeed();
            return;
        }
        List<String> bad = new ArrayList<>();
        var server = t.getLevel().getServer();
        for (String ns : Content.namespaces()) {
            List<JsonObject> zones = Content.objects(Content.world(ns), "zones");
            if (zones.stream().noneMatch(z -> Content.objects(z, "scatter").stream().anyMatch(PlantTests::ours))) continue;
            ServerLevel level = Worldkeepers.level(server, ns) != null ? Worldkeepers.level(server, ns) : EmptyThroneTests.open(server, ns);
            for (JsonObject z : zones) if (!(z.has("mirror") && z.get("mirror").getAsBoolean())) zone(level, ns, z, bad);
        }
        var home = server.overworld();
        for (int i = 0; i < 400; i++) {
            var key = home.getBiome(new BlockPos(i % 20 * 300 - 3000, 70, i / 20 * 300 - 3000)).unwrapKey().orElseThrow().location();
            if (key.getNamespace().equals(RU)) bad.add("the Overworld has the biome " + key);
        }
        bad.forEach(b -> Worldkeepers.LOG.error("failed: {}", b));
        t.assertTrue(bad.isEmpty(), bad.size() + " problems, first: " + (bad.isEmpty() ? "" : bad.getFirst()));
        t.succeed();
    }

    private static boolean ours(JsonObject s) {
        return Content.str(s, "block", "").startsWith(RU);
    }

    private static void zone(ServerLevel level, String ns, JsonObject zone, List<String> bad) {
        String id = Content.str(zone, "id", "");
        Map<String, Integer> all = new TreeMap<>();
        int spots = 0;
        double last = -9;
        for (int r = 40; r < 3000 && spots < 4; r += 30) for (int k = 0; k < Math.max(8, r / 25) && spots < 4; k++) {
            double a = k * Math.PI * 2 / Math.max(8, r / 25);
            BlockPos at = new BlockPos((int) (Math.cos(a) * r), 80, (int) (Math.sin(a) * r));
            if (Math.abs(a - last) < .5 || !in(level, at, id) || !in(level, at.east(20), id) || !in(level, at.south(20), id)) continue;
            if (WorldSystem.sites(level.getServer(), ns).stream().anyMatch(s -> s.box().inflatedBy(8).isInside(at.atY(s.center().getY())))) continue;
            last = a;
            spots++;
            for (int dx = -1; dx < 2; dx++) for (int dz = -1; dz < 2; dz++) for (LevelChunkSection s : level.getChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz).getSections()) {
                if (!s.hasOnlyAir()) s.getStates().count((b, n) -> {
                    ResourceLocation key = BuiltInRegistries.BLOCK.getKey(b.getBlock());
                    if (key.getNamespace().equals(RU)) all.merge(key.getPath(), n, Integer::sum);
                });
            }
        }
        TreeSet<String> never = new TreeSet<>();
        for (JsonObject s : Content.objects(zone, "scatter")) if (ours(s)) {
            String b = Content.str(s, "block", "").substring(RU.length() + 1);
            if (b.indexOf('/') < 0 && !all.containsKey(b)) never.add(b);
        }
        long trees = all.entrySet().stream().filter(e -> e.getKey().endsWith("_log")).mapToInt(Map.Entry::getValue).sum(), leaves = all.entrySet().stream().filter(e -> e.getKey().endsWith("_leaves")).mapToInt(Map.Entry::getValue).sum();
        long small = all.entrySet().stream().filter(e -> !e.getKey().matches(".*(_log|_leaves|_branch|_dirt|_podzol|_mud|_grass_block)")).mapToInt(Map.Entry::getValue).sum();
        Worldkeepers.LOG.info("GAME TESTS PLANTS {} spots {} kinds {} logs {} leaves {} small {} never {}", id, spots, all.size(), trees, leaves, small, never);
        if (spots == 0) Worldkeepers.LOG.info("GAME TESTS PLANTS {} was not found within 3000 blocks", id);
        else {
            if (all.size() < 2) bad.add(id + " grows only " + all);
            boolean woods = Content.objects(zone, "scatter").stream().filter(s -> Content.str(s, "block", "").startsWith(RU + ":tree/") && !Content.str(s, "block", "").matches(".*(oak|spruce_tundra)")).mapToDouble(s -> Content.num(s, "chance", 0)).sum() >= .15;
            if (woods && spots == 4 && trees == 0) bad.add(id + " has no tree in 36 chunks");
        }
    }

    private static boolean in(ServerLevel level, BlockPos at, String id) {
        JsonObject z = WorldSystem.zone(level, at);
        return z != null && Content.str(z, "id", "").equals(id);
    }
}
