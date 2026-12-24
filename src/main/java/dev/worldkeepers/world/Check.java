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
import net.minecraft.world.level.levelgen.structure.BoundingBox;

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

    /** The grid of a real world without a game: how far it is to the next of each kind, that no two touch, and that the answer is always the same. */
    public static List<String> spread(int seeds, StringBuilder says) {
        List<String> wrong = new ArrayList<>();
        for (String ns : Content.namespaces()) {
            List<String> names = Spread.names(ns);
            JsonObject world = Content.world(ns);
            if (names.isEmpty() || Content.obj(world, "gen").size() == 0) continue;
            for (int seed = 0; seed < seeds; seed++) {
                Plan[] plans = new Plan[2];
                for (int i = 0; i < 2; i++) {
                    Plan p = plans[i] = new Plan();
                    Terrain t = new Terrain(ns, world, seed, 0, 0);
                    p.ns = ns;
                    p.land = t;
                    List<Plan.Place> places = new ArrayList<>();
                    for (Site s : Layout.lay(Layout.entries(ns), t, BlockPos.ZERO, Map.of()).values()) places.add(new Plan.Place(s, Build.get(Content.str(s.json(), "build", "")), null, Layout.pad(s, t)));
                    p.places = places;
                    t.plan(p);
                    p.spread = new Spread(p, t);
                }
                double reach = Math.min(900, plans[0].land.limit() - 300);
                SplittableRandom r = new SplittableRandom(seed);
                Map<String, Spread.Spot> all = new HashMap<>();
                long start = System.nanoTime();
                for (String name : names) {
                    List<Double> far = new ArrayList<>();
                    for (int i = 0; i < 40; i++) {
                        double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * reach;
                        BlockPos from = new BlockPos((int) (Math.cos(a) * d), 70, (int) (Math.sin(a) * d));
                        Spread.Spot s = plans[0].spread.nearest(ns + "/" + name, from, x -> true);
                        if (s == null) {
                            wrong.add(ns + "/" + name + ": none near " + from + " with seed " + seed);
                            continue;
                        }
                        far.add(Math.hypot(s.at().getX() - from.getX(), s.at().getZ() - from.getZ()));
                        if (!plans[0].places.contains(s.places().getFirst())) all.put(s.key(), s);
                    }
                    Collections.sort(far);
                    if (far.isEmpty()) continue;
                    if (far.getLast() > 520) wrong.add(ns + "/" + name + ": " + far.getLast().intValue() + " blocks away with seed " + seed);
                    if (seed == 0) says.append(ns).append('/').append(name).append(" usual ").append(far.get(far.size() / 2).intValue()).append(" most ").append(far.getLast().intValue()).append("; ");
                }
                if (seed == 0) says.append((System.nanoTime() - start) / 1000000).append(" ms. ");
                Spread.Spot[] list = all.values().toArray(Spread.Spot[]::new);
                for (int i = 0; i < list.length; i++) {
                    // Two small places may share a hedge, rooms may not grow into anything.
                    for (int k = 0; k < i; k++) if ((list[i].dungeon() || list[k].dungeon()) && list[i].box().intersects(list[k].box())) wrong.add(list[i].key() + " touches " + list[k].key() + " with seed " + seed);
                    for (Plan.Place p : plans[0].places) if (p.pad() != null && Layout.gap(p.site().box(), list[i].box()) < (Layout.arrival(p.site()) ? 60 : 1)) wrong.add(list[i].key() + " is " + Layout.gap(p.site().box(), list[i].box()) + " blocks from " + p.site().id() + " with seed " + seed);
                }
                int own = 0, land = 0;
                for (Spread.Spot s : list) {
                    String id = s.place().substring(ns.length() + 1);
                    List<String> zones = Content.objects(world, "zones").stream().filter(z -> !Content.flag(z, "mirror", false) && Content.strings(Content.obj(z, "where"), "places").contains(id)).map(z -> Content.str(z, "id", "")).toList();
                    if (zones.isEmpty()) continue;
                    land++;
                    if (zones.contains(Content.str(plans[0].land.zone(s.at().getX(), s.at().getY(), s.at().getZ()), "id", ""))) own++;
                }
                if (own < land * .8) wrong.add(ns + ": only " + own + " of " + land + " places stand in their own land with seed " + seed);
                if (seed == 0 && land > 0) says.append(own).append(" of ").append(land).append(" in their own land. ");
                for (Spread.Spot s : list) {
                    Spread.Spot again = plans[1].spread.nearest(s.place(), s.at(), x -> true);
                    if (again == null || !again.key().equals(s.key()) || !again.at().equals(s.at()) || !again.marks().equals(s.marks())) wrong.add(s.key() + " differs the second time with seed " + seed);
                }
            }
        }
        return wrong;
    }

    /** Puts a building into the world block by block. */
    public static BoundingBox stand(ServerLevel level, String id, BlockPos at) {
        Build b = Build.get(id);
        BoundingBox box = b.box(at, Rotation.NONE);
        b.stamp(at, Rotation.NONE, box.minX(), box.minZ(), box.maxX(), box.maxZ(), (x, y, z, s) -> level.setBlock(new BlockPos(x, y, z), s, 2 | 16));
        return box;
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

    // ------------------------------------------------------------ repairs

    private static java.io.InputStream zipped(String head, short[][] places, char[][] picks) throws java.io.IOException {
        var out = new java.io.ByteArrayOutputStream();
        try (var data = new java.io.DataOutputStream(new java.util.zip.GZIPOutputStream(out))) {
            byte[] text = json(head).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            data.writeInt(text.length);
            data.write(text);
            for (short[] a : places) for (short v : a) data.writeShort(Short.reverseBytes(v));
            for (char[] a : picks) for (char v : a) data.writeShort(Short.reverseBytes((short) v));
        }
        return new java.io.ByteArrayInputStream(out.toByteArray());
    }

    private static void work(Plan plan) {
        for (Plan.Place p : plan.places) Changes.begin(plan, p, plan.logs.getOrDefault(p.site().id(), List.of()));
        while (Mend.busy(plan)) Mend.tick(plan);
    }

    /** Every rule for what a repair may touch, one cell for each. at is the middle of a chunk. */
    public static List<String> mend(ServerLevel level, BlockPos at, net.minecraft.server.level.ServerPlayer player) throws java.io.IOException {
        List<String> wrong = new ArrayList<>();
        String planks = "minecraft:oak_planks", door = "minecraft:oak_door[facing=south,half=";
        String[] names = {"minecraft:stone", planks, "minecraft:bricks", "minecraft:air", "minecraft:chest", "minecraft:barrel", door + "lower]", door + "upper]", "minecraft:grass_block", "minecraft:oak_stairs[facing=east]", "minecraft:spruce_slab[type=top]", "firstmark:table", "museum:gallery_lamp", "minecraft:gone_block"};
        // x y z, before, after, done to it in the world meanwhile, what has to stand there in the end. 0 is nothing.
        Object[][] cells = {
                {-3, 1, -3, 2, 3, "", "minecraft:bricks"}, {-2, 1, -3, 2, 3, "+minecraft:diamond_block", "minecraft:diamond_block"}, {-1, 1, -3, 2, 3, "minecraft:air", "minecraft:air"},
                {0, 1, -3, 7, 3, "", "minecraft:bricks"}, {0, 2, -3, 8, 3, "", "minecraft:bricks"}, {2, 1, -3, 7, 3, "", "minecraft:oak_door"}, {2, 2, -3, 8, 3, "+minecraft:glass", "minecraft:glass"},
                {-3, 1, 0, 5, 4, "full", "minecraft:chest"}, {-1, 1, 0, 6, 4, "", "minecraft:air"}, {1, 1, 0, 1, 4, "beside", "minecraft:stone"}, {3, 1, 0, 1, 2, "", "minecraft:birch_planks"},
                {-3, 1, 3, 1, 3, "over", "minecraft:gold_block"}, {-1, 1, 3, 0, 3, "", "minecraft:bricks"}, {1, 1, 3, 0, 3, "minecraft:cobweb", "minecraft:cobweb"}, {3, 0, 3, 9, 1, "minecraft:dirt", "minecraft:stone"},
                {0, 1, 3, 10, 1, "", "minecraft:stone"}, {3, 3, 3, 14, 1, "", "minecraft:air"}, {3, 1, -3, 11, 12, "", "firstmark:table"}, {3, 3, 0, 4, 13, "", "museum:gallery_lamp"}, {-3, 3, 3, 1, 0, "", "minecraft:air"}, {-3, -1, 3, 1, 0, "", "minecraft:stone"}};
        int n = cells.length, size = 9;
        short[][] where = new short[3][n];
        char[][] picks = new char[2][n];
        char[] before = new char[size * 9 * size], after = new char[size * 9 * size], over = new char[size * 9 * size];
        StringBuilder sets = new StringBuilder();
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < 3; k++) where[k][i] = (short) (int) cells[i][k];
            picks[0][i] = (char) i;
            picks[1][i] = (char) (int) cells[i][4];
            sets.append(i == 0 ? "" : ",").append('[').append(cells[i][3]).append(']');
            int cell = (((int) cells[i][1] + 4) * size + (int) cells[i][2] + 4) * size + (int) cells[i][0] + 4;
            before[cell] = (char) ((int) cells[i][3] == 14 ? 0 : (int) cells[i][3]);
            after[cell] = picks[1][i];
            if (cells[i][5].equals("over")) over[cell] = 1;
        }
        String head = "{size:[9,9,9],base:[4,4,4],front:'south',marks:[]}", quoted = String.join("','", names);
        Build was = Build.of("check:was", json(head), before, Arrays.copyOf(names, 13)), now = Build.of("check:now", json(head), after, Arrays.copyOf(names, 13));
        Build.of("check:over", json(head), over, "minecraft:gold_block");
        Mend.put("check:now", zipped("{palette:['" + quoted + "'],sets:[" + sets + "],moved:[['sign:x',[0,1,0],[1,1,1]]],n:" + n + "}", where, picks));
        Content.all("builds").put("check:now", json("{id:'check:now',mend:'one'}"));
        try {
            for (Rotation r : new Rotation[]{Rotation.NONE, Rotation.CLOCKWISE_90}) {
                for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -4, -4), at.offset(4, 4, 4))) level.setBlock(p, Blocks.AIR.defaultBlockState(), Changes.QUIET);
                Site site = new Site("check:site", "check", json("{}"), at, r, now.box(at, r));
                Plan.Place place = new Plan.Place(site, now, null, null);
                Plan plan = new Plan();
                plan.level = level;
                plan.ns = "check";
                plan.places = List.of(place);
                was.stamp(at, r, at.getX() - 8, at.getZ() - 8, at.getX() + 8, at.getZ() + 8, (x, y, z, s) -> level.setBlock(new BlockPos(x, y, z), s, Changes.QUIET));
                plan.add("check:site", "put", "check:over");
                plan.add("check:site", "swap", "{'" + planks + "':'minecraft:birch_planks'}");
                for (Plan.Step s : plan.logs.get("check:site")) for (int x = -8; x < 8; x++) for (int z = -8; z < 8; z++) Changes.column(plan, place, s, at.getX() + x, at.getZ() + z);
                long chunk = ChunkPos.asLong(at);
                plan.applied("check:site", chunk, 2);
                for (Object[] c : cells) {
                    BlockPos p = at.offset(Build.turn((int) c[0], (int) c[1], (int) c[2], r));
                    String done = (String) c[5];
                    if (done.contains(":")) level.setBlock(p, Build.state(done.replace("+", "")), Changes.QUIET);
                    if (done.startsWith("+")) plan.placed.add(p.asLong());
                    if (done.equals("full") && level.getBlockEntity(p) instanceof net.minecraft.world.Container box) box.setItem(3, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                    if (done.equals("beside")) {
                        level.setBlock(p.above(), Blocks.TORCH.defaultBlockState(), Changes.QUIET);
                        plan.placed.add(p.above().asLong());
                    }
                }
                BlockPos sign = at.offset(Build.turn(0, 1, 0, r));
                plan.done.add("sign:x@" + sign.asLong());
                plan.repairs(Set.of("check:site"));
                plan.repairs(Set.of("check:site"));
                List<Plan.Step> log = plan.logs.get("check:site");
                if (log.size() != 3 || !log.getLast().arg().equals("check:now#one")) wrong.add("the log says " + log);
                if (!plan.done.contains("sign:x@" + at.offset(Build.turn(1, 1, 1, r)).asLong())) wrong.add("a sign would be put up again");
                BlockPos first = at.offset(Build.turn(-3, 1, -3, r));
                player.moveTo(first.getX() + .5, first.getY(), first.getZ() + 1.5);
                work(plan);
                if (level.getBlockState(first).is(Blocks.BRICKS) || plan.applied("check:site", chunk) > 2) wrong.add("it was repaired around somebody's ears");
                player.moveTo(at.getX(), at.getY() + 40, at.getZ());
                plan = Plan.read(plan.save(new net.minecraft.nbt.CompoundTag(), level.registryAccess()), level.registryAccess());
                plan.level = level;
                plan.ns = "check";
                plan.places = List.of(place);
                if (!plan.logs.get("check:site").equals(log) || !plan.mended.equals(Set.of("check:site|check:now#one"))) wrong.add("saved and read: " + plan.logs + plan.mended);
                work(plan);
                for (int round = 0; round < 2; round++) {
                    for (Object[] c : cells) {
                        BlockState is = level.getBlockState(at.offset(Build.turn((int) c[0], (int) c[1], (int) c[2], r)));
                        if (!is.is(Build.state((String) c[6]).getBlock())) wrong.add(r + " round " + round + ": " + c[0] + " " + c[1] + " " + c[2] + " is " + is + ", not " + c[6]);
                    }
                    plan.applied("check:site", chunk, 2); // a second time nothing more may happen
                    work(plan);
                }
                if (plan.applied("check:site", chunk) != 3) wrong.add("the chunk does not know that it was repaired");
                Content.all("builds").put("check:now", json("{id:'check:now',mend:'two'}"));
                plan.repairs(Set.of("check:site"));
                if (plan.logs.get("check:site").size() != 3 || !plan.logs.get("check:site").getLast().equals(new Plan.Step(3, "mend", "check:now#two")) && !plan.logs.get("check:site").getLast().equals(new Plan.Step(4, "mend", "check:now#two"))) wrong.add("the second repair: " + plan.logs);
                Plan young = new Plan();
                young.places = List.of(place);
                young.repairs(Set.of());
                if (!young.logs.isEmpty() || !young.mended.contains("check:site|check:now#two")) wrong.add("a new world is repaired: " + young.logs + young.mended);
                Content.all("builds").put("check:now", json("{id:'check:now',mend:'one'}"));
            }
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -4, -4), at.offset(4, 4, 4))) level.setBlock(p, Blocks.AIR.defaultBlockState(), Changes.QUIET);
        } finally {
            Content.all("builds").remove("check:now");
            for (String id : List.of("check:was", "check:now", "check:over")) Build.forget(id);
            Mend.forget("check:now");
        }
        return wrong;
    }

    /** Four feet of arches that stand elsewhere now, and who was in their places: a tamed horse, a grave, somebody with a dropped thing, a player who left the game there. */
    public static List<String> stuck(ServerLevel level, BlockPos at, net.minecraft.server.level.ServerPlayer player) throws java.io.IOException {
        List<String> wrong = new ArrayList<>();
        int size = 13, n = 8;
        BlockPos[] feet = {at.offset(-5, 1, -5), at.offset(5, 1, -5), at.offset(-5, 1, 5), at.offset(5, 1, 5)};
        short[][] where = new short[3][n];
        char[] cells = new char[size * 4 * size], to = new char[n];
        for (int z = 0; z < size; z++) for (int x = 0; x < size; x++) cells[z * size + x] = 1;
        for (int i = 0; i < n; i++) {
            BlockPos rel = feet[i / 2].above(i % 2).subtract(at);
            for (int k = 0; k < 3; k++) where[k][i] = (short) (k == 0 ? rel.getX() : k == 1 ? rel.getY() : rel.getZ());
            to[i] = 2;
            cells[(rel.getY() * size + rel.getZ() + 6) * size + rel.getX() + 6] = 2;
        }
        Build now = Build.of("check:arch", json("{size:[13,4,13],base:[6,0,6],front:'south',marks:[]}"), cells, "minecraft:stone", "minecraft:bricks");
        Mend.put("check:arch", zipped("{palette:['minecraft:stone','minecraft:bricks'],sets:[[0]],moved:[],n:" + n + "}", where, new char[][]{new char[n], to}));
        Content.all("builds").put("check:arch", json("{id:'check:arch',mend:'one'}"));
        List<net.minecraft.world.entity.Entity> all = new ArrayList<>();
        try {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, 0, -8), at.offset(7, 8, 7))) level.setBlock(p, (p.getY() == at.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Changes.QUIET);
            Plan plan = new Plan();
            plan.level = level;
            plan.ns = "check";
            plan.places = List.of(new Plan.Place(new Site("check:arch", "check", json("{}"), at, Rotation.NONE, now.box(at, Rotation.NONE)), now, null, null));
            plan.repairs(Set.of("check:arch"));
            var horse = net.minecraft.world.entity.EntityType.HORSE.create(level);
            horse.setTamed(true);
            horse.setOwnerUUID(player.getUUID());
            var smith = net.minecraft.world.entity.EntityType.VILLAGER.create(level);
            smith.setCustomName(net.minecraft.network.chat.Component.literal("Smith"));
            var cake = new net.minecraft.world.entity.item.ItemEntity(level, 0, 0, 0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
            all.addAll(List.of(horse, smith, cake));
            for (var e : all) {
                BlockPos p = feet[e == horse ? 0 : 2];
                e.moveTo(p.getX() + .5, p.getY(), p.getZ() + .5);
                level.addFreshEntity(e);
            }
            net.minecraft.world.level.block.Block grave = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(net.minecraft.resources.ResourceLocation.parse("yigd:grave")).orElse(Blocks.PLAYER_HEAD);
            level.setBlock(feet[1], grave.defaultBlockState(), Changes.QUIET);
            float health = player.getHealth();
            player.moveTo(at.getX(), at.getY() + 60, at.getZ());
            work(plan);
            for (int y = 0; y < 2; y++) {
                if (!level.getBlockState(feet[0].above(y)).isAir()) wrong.add("the horse is walled in");
                for (int i = 2; i < 4; i++) if (!level.getBlockState(feet[i].above(y)).is(Blocks.BRICKS)) wrong.add("foot " + i + " does not stand");
            }
            if (!horse.position().equals(feet[0].getBottomCenter())) wrong.add("the horse was moved to " + horse.position());
            if (!level.getBlockState(feet[1]).is(grave)) wrong.add("the grave is " + level.getBlockState(feet[1]));
            if (plan.applied("check:arch", ChunkPos.asLong(at)) > 0) wrong.add("the foot under the horse is forgotten");
            player.moveTo(feet[3].getX() + .5, feet[3].getY(), feet[3].getZ() + .5);
            player.tickCount = 0;
            Mend.tick(plan);
            all.add(player);
            for (var e : all) if (!level.noCollision(e, e.getBoundingBox().deflate(.05)) || e.distanceToSqr(feet[e == horse ? 0 : e == player ? 3 : 2].getBottomCenter()) > 9 || e.getY() != at.getY() + 1) wrong.add(e.getType() + " is stuck or far away at " + e.position());
            // The story goes on: nobody in the way holds it up any more.
            for (int y = 0; y < 2; y++) level.setBlock(feet[3].above(y), Blocks.AIR.defaultBlockState(), Changes.QUIET);
            player.moveTo(feet[3].getX() + .5, feet[3].getY(), feet[3].getZ() + .5);
            player.tickCount = 100;
            plan.add("check:arch", "swap", "{'minecraft:oak_planks':'minecraft:birch_planks'}");
            work(plan);
            for (int i = 0; i < 4; i += 3) if (!level.getBlockState(feet[i]).is(Blocks.BRICKS)) wrong.add("the story waits for foot " + i);
            for (var e : all) if (!level.noCollision(e, e.getBoundingBox().deflate(.05))) wrong.add(e.getType() + " is stuck at " + e.position() + " when the story goes on");
            if (player.getHealth() < health || smith.getHealth() < smith.getMaxHealth()) wrong.add("somebody was hurt");
            all.remove(player);
        } finally {
            all.forEach(net.minecraft.world.entity.Entity::discard);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, 0, -8), at.offset(7, 8, 7))) level.setBlock(p, Blocks.AIR.defaultBlockState(), Changes.QUIET);
            Content.all("builds").remove("check:arch");
            Build.forget("check:arch");
            Mend.forget("check:arch");
        }
        return wrong;
    }

    /** A small place of the wild next to the player, found and repaired without a log. The answer comes after some ticks: null until then. */
    public static java.util.function.Supplier<List<String>> wild(ServerLevel level, BlockPos at) throws java.io.IOException {
        String head = "{size:[1,1,1],base:[0,0,0],front:'south',marks:[]}";
        Build now = Build.of("check:hut", json(head), new char[]{1}, "minecraft:bricks");
        Mend.put("check:hut", zipped("{palette:['minecraft:stone','minecraft:bricks'],sets:[[1]],moved:[],n:1}", new short[3][1], new char[][]{{0}, {2}}));
        Content.all("builds").put("check:hut", json("{id:'check:hut',mend:'one'}"));
        Plan plan = new Plan();
        plan.level = level;
        plan.ns = "check";
        plan.worn = true;
        plan.flat = true;
        plan.byChunk.put(ChunkPos.asLong(at), List.of(new Plan.Place(new Site("check:hut", "check", json("{}"), at, Rotation.NONE, now.box(at, Rotation.NONE)), now, null, null)));
        level.setBlock(at, Blocks.STONE.defaultBlockState(), Changes.QUIET);
        int[] turns = {0};
        return () -> {
            Mend.wild(plan);
            Mend.tick(plan);
            if (++turns[0] < 200 && plan.applied.isEmpty()) return null;
            BlockState is = level.getBlockState(at);
            boolean right = level.getBlockState(at).is(Blocks.BRICKS) && plan.applied("check:hut#one@" + at.getX() + "," + at.getZ(), ChunkPos.asLong(at)) == 1;
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Changes.QUIET);
            Content.all("builds").remove("check:hut");
            Build.forget("check:hut");
            Mend.forget("check:hut");
            return right ? List.of() : List.of("the hut was not repaired: " + is + plan.applied + " after " + turns[0]);
        };
    }

    /** An old plan of a building, 80 by 112 blocks around its base cell, with a player's things in it, becomes that of today. seen[0]: blocks that differed. */
    public static List<String> repaired(ServerLevel level, BlockPos at, String id, java.io.InputStream old, StringBuilder says, int[] seen) throws java.io.IOException {
        List<String> wrong = new ArrayList<>();
        String hash = Mend.hash(id);
        if (hash.isEmpty()) return new ArrayList<>(List.of(id + " has no repairs"));
        Build was = Build.of("check:city", old), now = Build.get(id);
        Site site = new Site("check:city", "check", json("{}"), at, Rotation.NONE, now.box(at, Rotation.NONE));
        Plan plan = new Plan();
        plan.level = level;
        plan.ns = "check";
        plan.places = List.of(new Plan.Place(site, now, null, null));
        int x0 = at.getX() - 56, x1 = at.getX() + 23, z0 = at.getZ() - 56, z1 = at.getZ() + 55; // whole chunks
        was.stamp(at, Rotation.NONE, x0, z0, x1, z1, (x, y, z, s) -> level.setBlock(new BlockPos(x, y, z), s, Changes.QUIET));
        Map<BlockPos, BlockState> own = new LinkedHashMap<>();
        Set<BlockPos> beside = new HashSet<>();
        now.stamp(at, Rotation.NONE, x0, z0, x1, z1, (x, y, z, s) -> {
            BlockPos p = new BlockPos(x, y, z);
            BlockState is = level.getBlockState(p);
            if (is == s) return;
            int k = seen[0]++;
            if (k % 500 == 7) {
                own.put(p, Blocks.DIAMOND_BLOCK.defaultBlockState());
                plan.placed.add(p.asLong());
                for (Direction d : Direction.values()) beside.add(p.relative(d));
            } else if (k % 500 == 9 && is.canOcclude()) own.put(p, Blocks.AIR.defaultBlockState());
        });
        own.forEach((p, s) -> level.setBlock(p, s, Changes.QUIET));
        plan.add("check:city", "mend", id + "#" + hash);
        Changes.begin(plan, plan.places.getFirst(), plan.logs.get("check:city"));
        int ticks = 0;
        long worst = 0, all = System.nanoTime();
        for (; Mend.busy(plan); ticks++) {
            long t = System.nanoTime();
            Mend.tick(plan);
            worst = Math.max(worst, System.nanoTime() - t);
        }
        says.append(seen[0]).append(" blocks differed, ").append(own.size()).append(" of a player; ").append(ticks).append(" ticks, ").append((System.nanoTime() - all) / 1000000).append(" ms, the longest ").append(worst / 1000000).append(" ms");
        now.stamp(at, Rotation.NONE, x0, z0, x1, z1, (x, y, z, s) -> {
            BlockPos p = new BlockPos(x, y, z);
            BlockState is = level.getBlockState(p), want = own.getOrDefault(p, s);
            // Blocks that no version before had.
            if (is == s && s != was.at(p.subtract(at), Rotation.NONE)) for (int i = 1; i < 3; i++) if (is.is(Build.state(i == 1 ? "firstmark:table" : "museum:gallery_lamp").getBlock())) seen[i]++;
            if (is != want && !beside.contains(p)) wrong.add(p.subtract(at).toShortString() + " is " + is + ", not " + want);
        });
        Build.forget("check:city");
        return wrong;
    }
}
