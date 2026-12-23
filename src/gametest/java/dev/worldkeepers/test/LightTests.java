package dev.worldkeepers.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.world.RoadLamps;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** What tools/light.py calculates with has to be what the game does. */
public final class LightTests implements FabricGameTest {
    private static byte[] file(String path) throws Exception {
        try (InputStream in = LightTests.class.getResourceAsStream(path)) { return in == null ? null : in.readAllBytes(); }
    }

    /** Lamps, windows and lit things shine as content/*.py says, and stop light as light.py takes it. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void blocks(GameTestHelper t) throws Exception {
        List<String> wrong = new ArrayList<>();
        int n = 0;
        for (var ns : JsonParser.parseString(new String(file("/wk/index.json"))).getAsJsonArray()) {
            for (var e : JsonParser.parseString(new String(file("/wk/" + ns.getAsString() + ".json"))).getAsJsonObject().getAsJsonArray("blocks")) {
                JsonObject b = e.getAsJsonObject();
                String id = b.get("id").getAsString(), shape = b.get("shape").getAsString();
                Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
                boolean full = b.get("solid").getAsBoolean() && b.get("layer").getAsString().equals("solid") && List.of("cube", "pillar", "set", "falling").contains(shape);
                n++;
                for (BlockState s : block.getStateDefinition().getPossibleStates()) {
                    int light = s.getLightEmission(), dim = s.getLightBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                    if (light != b.get("light").getAsInt() || dim >= 15 != full || !full && dim > 1) { wrong.add(id + " gives " + light + ", dims " + dim + " (" + shape + ")"); break; }
                }
            }
        }
        Worldkeepers.LOG.info("GAME TESTS light: {} own blocks, {} wrong {}", n, wrong.size(), wrong);
        if (!wrong.isEmpty()) t.fail(wrong.size() + " blocks: " + wrong);
        t.succeed();
    }

    /** Four posts, 12 blocks apart and in turn left and right as Roads sets them: nowhere on the road less than 4. */
    /** Rails, legs and lamps of today arrive in a Stoke that was built by 0.2.1. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000)
    public void oldStoke(GameTestHelper t) { old(t, "buried_sun:stoke", 4800, 100); }

    /** The upper end of the ladder arrives at the houses under the roof, too. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000)
    public void oldHangingHouse(GameTestHelper t) { old(t, "buried_sun:hanging_house", 5600, 30); }

    /** The lanterns of the stokehole get their chains. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000)
    public void oldStokehole(GameTestHelper t) { old(t, "night_shift:room_stokehole", 6400, 20); }

    private static void old(GameTestHelper t, String build, int x0, int least) {
        BlockPos o = t.absolutePos(BlockPos.ZERO), at = new BlockPos((o.getX() + x0 >> 4) * 16 + 8, 100, (o.getZ() >> 4) * 16 + 8);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) t.getLevel().setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
        t.runAfterDelay(100, () -> old(t, at, build, least));
    }

    private static void old(GameTestHelper t, BlockPos at, String build, int least) {
        StringBuilder says = new StringBuilder();
        int[] seen = {0, 0, 0};
        List<String> wrong;
        try {
            wrong = dev.worldkeepers.world.Check.repaired(t.getLevel(), at, build, LightTests.class.getResourceAsStream("/former/" + build.split(":")[1] + ".wkb"), says, seen);
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        Worldkeepers.LOG.info("GAME TESTS old {} repaired: {}", build, says);
        t.assertTrue(seen[0] >= least && wrong.isEmpty(), wrong.size() + " wrong in an old " + build + ", " + says + ": " + wrong.stream().limit(5).toList());
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void road(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        BlockPos o = new BlockPos(1500, 200, 1500);
        for (int cx = 0; cx < 5; cx++) for (int cz = -1; cz < 2; cz++) l.setChunkForced((o.getX() >> 4) + cx, (o.getZ() >> 4) + cz, true);
        for (int x = 0; x < 50; x++) for (int z = -8; z < 9; z++) l.setBlock(o.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
        for (int k = 0; k < 4; k++) t.assertTrue(RoadLamps.raise(l, o.offset(6 + 12 * k, 1, k % 2 == 0 ? 4 : -4), k % 2 == 0 ? Direction.NORTH : Direction.SOUTH), "no lamp " + k);
        BlockPos house = o.offset(6, 1, -4);
        l.setBlock(house.above(2), Blocks.BRICKS.defaultBlockState(), 2);
        t.assertTrue(!RoadLamps.raise(l, house, Direction.SOUTH) && l.getBlockState(house).isAir(), "built into somebody's wall");
        l.setBlock(house.above(2), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 2);
        t.assertTrue(!RoadLamps.raise(l, house, Direction.SOUTH) && l.getBlockState(house.above(2)).is(Blocks.OAK_LEAVES), "built into somebody's hedge");
        t.runAfterDelay(100, () -> {
            int low = 15;
            for (int x = 6; x <= 42; x++) for (int z = -2; z < 3; z++) low = Math.min(low, l.getBrightness(LightLayer.BLOCK, o.offset(x, 1, z)));
            Worldkeepers.LOG.info("GAME TESTS road: darkest spot {}", low);
            t.assertTrue(low >= 4, "too dark: " + low);
            t.succeed();
        });
    }

    /** With WK_LIGHT=ns:build+ns:build the finished light goes to the log, to compare it with tools/light.py. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4000)
    public void builds(GameTestHelper t) throws Exception {
        String want = System.getenv("WK_LIGHT");
        if (want == null) { t.succeed(); return; }
        ServerLevel l = t.getLevel();
        List<Runnable> done = new ArrayList<>();
        int at = 0;
        for (String id : want.split("\\+")) {
            byte[] raw = new GZIPInputStream(LightTests.class.getResourceAsStream("/wk/builds/" + id.replace(':', '/') + ".wkb")).readAllBytes();
            ByteBuffer d = ByteBuffer.wrap(raw);
            int head = d.getInt();
            JsonObject h = JsonParser.parseString(new String(raw, 4, head)).getAsJsonObject();
            JsonArray size = h.getAsJsonArray("size"), palette = h.getAsJsonArray("palette");
            int nx = size.get(0).getAsInt(), ny = size.get(1).getAsInt(), nz = size.get(2).getAsInt(), gy = h.getAsJsonArray("base").get(1).getAsInt();
            BlockState[] states = new BlockState[palette.size() + 1];
            for (int i = 1; i < states.length; i++) states[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), palette.get(i - 1).getAsString(), false).blockState();
            BlockPos o = new BlockPos(2000 + at, 60, 2000);
            at += nx + 40;
            for (int cx = o.getX() - 16 >> 4; cx <= o.getX() + nx + 16 >> 4; cx++) for (int cz = o.getZ() - 16 >> 4; cz <= o.getZ() + nz + 16 >> 4; cz++) l.setChunkForced(cx, cz, true);
            var cells = ByteBuffer.wrap(raw, 4 + head, raw.length - 4 - head).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
            for (int y = 0; y < ny; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++) {
                int v = cells.get() & 0xffff;
                l.setBlock(o.offset(x, y, z), v > 0 ? states[v] : y <= gy ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2 | 16);
            }
            done.add(() -> {
                try {
                    var out = new ByteArrayOutputStream();
                    try (var zip = new GZIPOutputStream(out)) {
                        for (int y = 0; y < ny; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++) zip.write(l.getBrightness(LightLayer.BLOCK, o.offset(x, y, z)));
                    }
                    String s = Base64.getEncoder().encodeToString(out.toByteArray());
                    for (int i = 0; i < s.length(); i += 8000) Worldkeepers.LOG.info("LIGHT {} {}", id, s.substring(i, Math.min(s.length(), i + 8000)));
                } catch (java.io.IOException e) { throw new RuntimeException(e); }
            });
        }
        t.runAfterDelay(600, () -> {
            t.assertTrue(!l.getLightEngine().hasLightWork(), "light still moves");
            done.forEach(Runnable::run);
            t.succeed();
        });
    }
}
