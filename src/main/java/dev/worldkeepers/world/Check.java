package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.WorldSystem.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;

import java.util.*;

/** What the game tests ask about the inside of this package. Every method returns what is wrong, empty when nothing is. */
public final class Check {
    private Check() {}

    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    private static Build box(String id, int x, int y, int z) {
        return Build.of(id, json("{size:[" + x + "," + y + "," + z + "],base:[" + x / 2 + ",0," + z / 2 + "],front:'south',marks:[]}"), new char[x * y * z]);
    }

    private static Terrain terrain(String kind, long seed, String more) {
        return new Terrain("check", json("{gen:{kind:'" + kind + "',base:64,amp:16,rough:.6,scale:90,roof:140,roof_amp:20,fluid:'minecraft:water',level:56" + more + "},zones:["
                + "{id:'check:a',where:{type:'ring',r0:0,r1:150},top:'minecraft:grass_block',under:'minecraft:dirt'},{id:'check:b',where:{type:'sector',deg0:0,deg1:120},top:'minecraft:sand',under:'minecraft:sandstone',base:90},"
                + "{id:'check:d',mirror:true,base:30,top:'minecraft:dirt',under:'minecraft:dirt'},{id:'check:c',top:'minecraft:podzol',under:'minecraft:dirt'}]}"), seed, 0, 0);
    }

    /** Thousands of seeds: every site once, inside the circle, none touching another, and the same answer twice. */
    public static List<String> plans(int seeds) {
        List<String> wrong = new ArrayList<>();
        List<JsonObject> entries = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            int size = 30 + i * 6;
            box("check:b" + i, size, 10, size);
            entries.add(json("{id:'check:b" + i + "',build:'check:b" + i + "',dist:" + i * 80 + (i % 2 == 0 ? ",bearing:" + i * 30 : "") + ",pad:10,y:'surface'}"));
        }
        for (int s = 0; s < seeds; s++) judge("seed " + s, entries, terrain("hills", s, ""), s, wrong, s % 100 == 0);
        for (String ns : Content.namespaces()) {
            List<JsonObject> real = Layout.entries(ns);
            JsonObject world = Content.world(ns);
            if (real.isEmpty() || Content.obj(world, "gen").size() == 0) continue;
            for (int s = 0; s < 40; s++) judge(ns + " seed " + s, real, new Terrain(ns, world, s, 0, 0), s, wrong, s % 20 == 0);
        }
        return wrong;
    }

    private static void judge(String name, List<JsonObject> entries, Terrain land, long seed, List<String> wrong, boolean again) {
        Map<String, Site> plan = Layout.lay(entries, land, BlockPos.ZERO, Map.of());
        if (plan.size() != entries.size()) wrong.add(name + ": " + plan.size() + " sites");
        if (again && !plan.equals(Layout.lay(entries, land, BlockPos.ZERO, Map.of()))) wrong.add(name + ": differs the second time");
        Site[] all = plan.values().toArray(Site[]::new);
        for (int i = 0; i < all.length; i++) {
            BlockPos c = all[i].center();
            if (Math.hypot(c.getX(), c.getZ()) > 1001) wrong.add(name + ": " + all[i].id() + " is too far away");
            for (int k = 0; k < i; k++) if (!all[i].json().has("at") && !all[k].json().has("at") && Layout.gap(all[i].box(), all[k].box()) < 1 && all[i].box().minY() <= all[k].box().maxY() && all[i].box().maxY() >= all[k].box().minY()) wrong.add(name + ": " + all[i].id() + " touches " + all[k].id());
        }
    }

    /** One chunk of every kind, and the time it takes. */
    public static List<String> kinds(ServerLevel level, StringBuilder times) {
        List<String> wrong = new ArrayList<>();
        for (String kind : List.of("hills", "cavern", "islands", "quilt", "plateau", "sea", "void")) {
            Terrain t = terrain(kind, 7, "");
            long blocks = 0, start = 0;
            for (int i = 0; i < 40; i++) {
                if (i == 20) start = System.nanoTime();
                ProtoChunk chunk = new ProtoChunk(new ChunkPos(i * 3, -i), UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
                t.fill(chunk, Roads.Near.NONE);
                for (var s : chunk.getSections()) if (!s.hasOnlyAir()) blocks++;
            }
            times.append(kind).append(' ').append((System.nanoTime() - start) / 20000).append(" us  ");
            if (blocks == 0 != kind.equals("void")) wrong.add(kind + ": " + blocks + " filled sections");
        }
        Terrain twin = terrain("hills", 3, ",mirror:8192");
        for (int i = 0; i < 300; i++) if (twin.ground(i * 5 - 700, i) != twin.ground(i * 5 - 700 + 8192, i)) wrong.add("mirrored half differs at " + i);
        Terrain torn = terrain("hills", 3, ",edge:300");
        if (torn.ground(0, 0) == Land.NONE || torn.ground(700, 0) != Land.NONE) wrong.add("the edge is in the wrong place");
        return wrong;
    }

    /** The largest building there may be, 400 wide and 250 high, handed out chunk by chunk like in a new world. */
    public static List<String> giant(StringBuilder times) {
        List<String> wrong = new ArrayList<>();
        int w = 400, h = 250;
        char[] cells = new char[w * h * w];
        for (int y = 0, i = 0; y < h; y++) for (int z = 0; z < w; z++) for (int x = 0; x < w; x++, i++) if (Math.hypot(x - 200, z - 200) < 199 - y * .6 && (x % 16 == 0 || z % 16 == 0 || y % 12 == 0)) cells[i] = (char) (1 + (x + y + z) % 3);
        Build b = Build.of("check:giant", json("{size:[400,250,400],base:[200,0,200],front:'south'}"), cells, "minecraft:stone", "minecraft:oak_planks", "minecraft:sea_lantern");
        long start = System.nanoTime(), worst = 0;
        b.foot();
        long foot = System.nanoTime() - start;
        long[] count = {0};
        BlockPos at = new BlockPos(7, 64, 7);
        for (int cx = -13; cx <= 13; cx++) for (int cz = -13; cz <= 13; cz++) {
            long t = System.nanoTime();
            b.stamp(at, Rotation.CLOCKWISE_90, cx * 16, cz * 16, cx * 16 + 15, cz * 16 + 15, (x, y, z, s) -> count[0]++);
            worst = Math.max(worst, System.nanoTime() - t);
        }
        long all = 0;
        for (char c : cells) if (c > 0) all++;
        long before = System.nanoTime();
        int faces = b.shape(List.of(), (s, d) -> 0x808080).colors().length;
        times.append("outline ").append(foot / 1000000).append(" ms  worst chunk ").append(worst / 1000000).append(" ms  far shape ").append((System.nanoTime() - before) / 1000000).append(" ms, ").append(faces).append(" faces");
        if (count[0] < all) wrong.add("only " + count[0] + " of " + all + " blocks came");
        if (worst > 400000000L) wrong.add("a chunk took " + worst / 1000000 + " ms");
        if (faces == 0 || faces > 60000) wrong.add(faces + " faces");
        Build.forget("check:giant");
        // A piece that hangs 41 above its base point hangs there from far away too.
        char[] small = new char[30 * 30 * 30];
        Arrays.fill(small, (char) 1);
        float[] hung = Build.of("check:hung", json("{size:[30,30,30],base:[15,-41,16],front:'south'}"), small, "minecraft:stone").shape(List.of(), (s, d) -> 0x808080).corners();
        float low = 999, high = -999;
        for (int i = 1; i < hung.length; i += 3) {
            low = Math.min(low, hung[i]);
            high = Math.max(high, hung[i]);
        }
        if (Math.abs(low - 41) > 2 || Math.abs(high - 71) > 2) wrong.add("the hanging piece reaches from " + low + " to " + high);
        Build.forget("check:hung");
        return wrong;
    }

    /** A building with a gold front, in all four rotations, then with its layers exchanged around a player's block. */
    public static List<String> building(ServerLevel level, BlockPos at) {
        List<String> wrong = new ArrayList<>();
        char[] cells = new char[3 * 2 * 5];
        Arrays.fill(cells, (char) 1);
        cells[(4) * 3 + 1] = 2;
        Build b = Build.of("check:front", json("{size:[3,2,5],base:[1,0,2],front:'south',marks:[{k:'spawn',p:[1,1,4]}]}"), cells, "minecraft:stone", "minecraft:gold_block");
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Rotation r = b.facing(d.getStepX(), d.getStepZ());
            b.stamp(at, r, at.getX() - 8, at.getZ() - 8, at.getX() + 8, at.getZ() + 8, (x, y, z, s) -> level.setBlock(new BlockPos(x, y, z), s, 2));
            if (!level.getBlockState(at.relative(d, 2)).is(Blocks.GOLD_BLOCK)) wrong.add("front does not face " + d);
            Site site = new Site("check:front", "check", json("{}"), at, r, b.box(at, r));
            if (!site.box().isInside(at.relative(d, 2)) || !Plan.at(site, b.marks.getFirst()).equals(at.relative(d, 2).above())) wrong.add("box or mark is off towards " + d);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 1, 2))) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        Plan plan = new Plan();
        plan.level = level;
        Site site = new Site("check:front", "check", json("{}"), at, Rotation.NONE, b.box(at, Rotation.NONE));
        Plan.Place place = new Plan.Place(site, b, null, null);
        BlockState stone = Blocks.STONE.defaultBlockState(), stairs = Blocks.OAK_STAIRS.defaultBlockState().rotate(Rotation.CLOCKWISE_90);
        level.setBlock(at, stone, 2);
        level.setBlock(at.above(), stone, 2);
        level.setBlock(at.north(), stairs, 2);
        level.setBlock(at.south(), Blocks.CHEST.defaultBlockState(), 2);
        plan.placed.add(at.above().asLong());
        Plan.Step step = new Plan.Step(1, "swap", "{'minecraft:stone':'minecraft:dirt','minecraft:oak_stairs':'minecraft:birch_stairs','minecraft:chest':'minecraft:air'}");
        for (int x = -1; x <= 1; x++) for (int z = -2; z <= 2; z++) Changes.column(plan, place, step, at.getX() + x, at.getZ() + z);
        if (!level.getBlockState(at).is(Blocks.DIRT)) wrong.add("nothing was exchanged");
        if (!level.getBlockState(at.above()).is(Blocks.STONE)) wrong.add("a player's block was exchanged");
        if (level.getBlockState(at.north()) != Blocks.BIRCH_STAIRS.defaultBlockState().rotate(Rotation.CLOCKWISE_90)) wrong.add("stairs lost their direction");
        if (!level.getBlockState(at.south()).is(Blocks.CHEST)) wrong.add("a chest was removed");
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, 0, -2), at.offset(2, 1, 2))) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        return wrong;
    }
}
