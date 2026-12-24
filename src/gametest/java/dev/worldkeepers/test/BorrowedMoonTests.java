package dev.worldkeepers.test;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.BorrowedMoonExtra;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.GZIPInputStream;

/** What the moon takes it has to give back: the sea, the torn piece, and no prize twice. */
public final class BorrowedMoonTests implements FabricGameTest {
    private static final String NS = "borrowed_moon:";

    private static ServerLevel moon(GameTestHelper t, BlockPos at) {
        ServerLevel level = t.getLevel();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
        return level;
    }

    private static Map<BlockPos, BlockState> look(ServerLevel level, BlockPos a, BlockPos b) {
        Map<BlockPos, BlockState> m = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(a, b)) m.put(p.immutable(), level.getBlockState(p));
        return m;
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_sea")
    public void theSeaComesBack(GameTestHelper t) {
        BlockPos lo = new BlockPos(7000, 220, 0), hi = lo.offset(11, 0, 6);
        ServerLevel level = moon(t, lo);
        for (BlockPos b : BlockPos.betweenClosed(lo.offset(-1, -12, -1), hi.offset(1, 0, 1))) {
            boolean in = b.getX() >= lo.getX() && b.getX() <= hi.getX() && b.getZ() >= lo.getZ() && b.getZ() <= hi.getZ() && b.getY() > lo.getY() - 12;
            level.setBlock(b, (in ? Blocks.WATER : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.setBlock(lo.offset(3, -4, 3), Blocks.OAK_PLANKS.defaultBlockState(), 18);
        Map<BlockPos, BlockState> before = look(level, lo.below(12), hi);
        for (int ebb = 0; ebb < BorrowedMoonExtra.EBB; ebb++) while (!BorrowedMoonExtra.move(level, lo, hi, ebb, true)) {}
        t.assertTrue(level.getBlockState(lo.below(BorrowedMoonExtra.EBB - 1)).isAir(), "the sea did not go out");
        t.assertTrue(level.getBlockState(lo.below(BorrowedMoonExtra.EBB)).is(Blocks.WATER), "too much sea went out");
        t.assertTrue(level.getBlockState(lo.offset(3, -4, 3)).is(Blocks.OAK_PLANKS), "the sea took a plank with it");
        for (int ebb = BorrowedMoonExtra.EBB; ebb > 0; ebb--) while (!BorrowedMoonExtra.move(level, lo, hi, ebb, false)) {}
        t.assertTrue(before.equals(look(level, lo.below(12), hi)), "the sea came back different");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_piece")
    public void thePieceGoesHome(GameTestHelper t) {
        BlockPos home = new BlockPos(7400, 200, 0), a = home.offset(-9, -12, -9), b = home.offset(9, 14, 9);
        ServerLevel level = moon(t, home);
        BorrowedMoonExtra.mend(level, home, 0);
        Map<BlockPos, BlockState> before = look(level, a, b);
        for (int i = 0; i < 9; i++) BorrowedMoonExtra.shift(level, home.above(i), true);
        t.assertTrue(level.getBlockState(home.below(3)).isAir(), "the piece is still down there");
        for (int i = 9; i > 0; i--) BorrowedMoonExtra.shift(level, home.above(i), false);
        BorrowedMoonExtra.mend(level, home, 0);
        t.assertTrue(before.equals(look(level, a, b)), "it did not come back whole");
        for (int i = 0; i < 9; i++) BorrowedMoonExtra.shift(level, home.above(i), true);
        BorrowedMoonExtra.mend(level, home, 9);
        t.assertTrue(before.equals(look(level, a, b)), "a crash in the air left something behind");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_race")
    public void aPrizeIsPaidOnce(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.getInventory().clearContent();
        Keeper.of(p).sub("moon_races").remove("drop");
        var chit = BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "stone_chit"));
        String[] says = {"a", "b", "c"};
        BorrowedMoonExtra.finish(p, "drop", 15, new double[]{20, 13, 10}, "Tam", says);
        t.assertTrue(p.getInventory().countItem(chit) == 6, "the first step pays six");
        BorrowedMoonExtra.finish(p, "drop", 9, new double[]{20, 13, 10}, "Tam", says);
        BorrowedMoonExtra.finish(p, "drop", 9, new double[]{20, 13, 10}, "Tam", says);
        t.assertTrue(p.getInventory().countItem(chit) == 36, "three steps pay 36 once, not " + p.getInventory().countItem(chit));
        CombatTests.leave(p);
        t.succeed();
    }

    /** A new world: no fact was ever set, no site is planned, and the first visitor touches everything. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_new", timeoutTicks = 200)
    public void aNewMoonKnowsNothing(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        BlockPos at = p.blockPosition();
        for (String fact : new String[]{null, "", "unknown", "swimming", "99999999999"}) {
            if (fact != null) for (String key : new String[]{"sea", "torn", "fathom"}) Facts.set(level.getServer(), NS + key, fact);
            BorrowedMoonExtra.step(level.getServer(), level);
            // The rule of the moon, for somebody who has just come.
            for (int i = 0; i < 40; i++) {
                p.tickCount++;
                Hooks.RULES.get("borrowed_moon").tick(p);
            }
        }
        for (String kind : new String[]{"items", "blocks"}) for (var o : Content.objects(Content.file("borrowed_moon"), kind)) {
            Hooks.Use use = Hooks.USES.get(Content.str(o, "use", ""));
            if (use == null) continue;
            use.use(p, level, kind.equals("items") ? null : at, ItemStack.EMPTY);
            use.use(p, level, at, ItemStack.EMPTY);
        }
        for (String key : new String[]{"sea", "torn", "fathom"}) Facts.set(level.getServer(), NS + key, "");
        // What was started just now, a ride or a thrown house, goes on for a while without its world.
        t.onEachTick(() -> BorrowedMoonExtra.step(level.getServer(), level));
        t.runAfterDelay(100, () -> {
            Hooks.RULES.get("borrowed_moon").leave(p);
            CombatTests.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_whale")
    public void thereIsOneFathom(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(BlockPos.ZERO).above(30);
        level.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
        // A save from before may hold several.
        for (int i = 0; i < 3; i++) MobSystem.spawn(level, NS + "fathom_free", at.above(8 * i));
        t.runAfterDelay(5, () -> {
            List<WkMob> all = new ArrayList<>();
            level.getEntities(EntityTypeTest.forClass(WkMob.class), m -> m.contentId().equals(NS + "fathom_free") && m.isAlive(), all, 9);
            t.assertTrue(all.size() == 1, all.size() + " Fathoms");
            all.getFirst().discard();
            t.succeed();
        });
    }

    // --- what a stranger ran into -------------------------------------------------------------------------------------

    private static final BlockPos STAGE = new BlockPos(700, 220, 700);

    /** The moon itself, with a bare floor high above it. */
    private static ServerLevel stage(GameTestHelper t) {
        ServerLevel level = EmptyThroneTests.open(t.getLevel().getServer(), "borrowed_moon");
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            level.setBlock(STAGE.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
            for (int y = 0; y < 30; y++) level.setBlock(STAGE.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        return level;
    }

    private static ServerPlayer visitor(GameTestHelper t, ServerLevel level, BlockPos at) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(GameType.SURVIVAL);
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        level.getChunkSource().move(p);
        return p;
    }

    private static void home(ServerPlayer... all) {
        for (ServerPlayer p : all) {
            Hooks.RULES.get("borrowed_moon").leave(p);
            CombatTests.leave(p);
        }
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(NS + id)).defaultBlockState();
    }

    private static boolean fallHurts(ServerPlayer p) {
        return ServerLivingEntityEvents.ALLOW_DAMAGE.invoker().allowDamage(p, p.damageSources().fall(), 30);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_lift")
    public void aLiftForgivesTheFall(GameTestHelper t) {
        ServerLevel level = stage(t);
        level.setBlock(STAGE.below(), block("down_up"), 2);
        ServerPlayer p = visitor(t, level, STAGE.offset(3, 0, 0));
        var moon = Hooks.RULES.get("borrowed_moon");
        p.setOnGround(true);
        moon.tick(p);
        t.assertTrue(fallHurts(p), "a fall from solid ground has to hurt");
        p.moveTo(STAGE.getX() + .5, STAGE.getY() + 20, STAGE.getZ() + .5);
        p.setOnGround(false);
        moon.tick(p);
        t.assertTrue(p.hasEffect(MobEffects.LEVITATION), "the plate does not lift");
        p.moveTo(STAGE.getX() + 4.5, STAGE.getY() + 20, STAGE.getZ() + .5);
        moon.tick(p);
        t.assertTrue(!fallHurts(p), "whoever drifts off the lift dies of it");
        p.setOnGround(true);
        moon.tick(p);
        t.assertTrue(fallHurts(p), "only one landing is forgiven");
        home(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_crate", timeoutTicks = 100)
    public void aCrateNeedsRoomAndHasACeiling(GameTestHelper t) {
        ServerLevel level = stage(t);
        level.setBlock(STAGE, block("drift_crate"), 2);
        level.setBlock(STAGE.above(3), Blocks.STONE.defaultBlockState(), 2);
        ServerPlayer p = visitor(t, level, STAGE.offset(2, 0, 0));
        Hooks.Use crate = Hooks.USES.get(NS + "crate");
        crate.use(p, level, STAGE, ItemStack.EMPTY);
        t.assertTrue(!p.isPassenger(), "it seats people in the ceiling");
        level.setBlock(STAGE.above(3), Blocks.AIR.defaultBlockState(), 2);
        crate.use(p, level, STAGE, ItemStack.EMPTY);
        t.assertTrue(p.isPassenger(), "nobody can ride it");
        int top = level.getMaxBuildHeight();
        p.getVehicle().setPos(STAGE.getX() + .5, top - 6, STAGE.getZ() + .5);
        p.setXRot(-90);
        t.runAfterDelay(40, () -> {
            t.assertTrue(p.isPassenger(), "the ride ended by itself");
            t.assertTrue(p.getVehicle().getY() > top - 5 && p.getVehicle().getY() < top, "the crate went to " + p.getVehicle().getY() + " of " + top);
            p.stopRiding();
            t.runAfterDelay(3, () -> {
                t.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "whoever lets go drops like a stone");
                home(p);
                t.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_scenery")
    public void savedSceneryDoesNotComeBack(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(BlockPos.ZERO).above(8);
        level.setChunkForced(at.getX() >> 4, at.getZ() >> 4, true);
        Entity e = BorrowedMoonExtra.display(level, at.getCenter(), Blocks.STONE.defaultBlockState(), new Vector3f(), new Quaternionf(), new Vector3f(1), 1);
        t.runAfterDelay(4, () -> {
            t.assertTrue(!e.isRemoved(), "scenery vanishes at once");
            // What happens when its chunk comes back from the disk.
            ServerEntityEvents.ENTITY_LOAD.invoker().onLoad(e, level);
            t.runAfterDelay(4, () -> {
                t.assertTrue(e.isRemoved(), "a second ship stands beside the first");
                t.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_gate")
    public void aGateSomebodyElseEmptiedStillCounts(GameTestHelper t) {
        ServerLevel level = stage(t);
        level.setBlock(STAGE, block("garden_gate"), 2);
        List<ServerPlayer> lifted = new ArrayList<>();
        Hooks.onSignal((p, what, count) -> {
            if (what.equals(NS + "gate_lifted")) lifted.add(p);
        });
        ServerPlayer a = visitor(t, level, STAGE.offset(2, 0, 0)), b = visitor(t, level, STAGE.offset(-2, 0, 0)), c = visitor(t, level, STAGE.offset(0, 0, 2));
        Hooks.Use gate = Hooks.USES.get(NS + "gate");
        for (int i = 0; i < 3; i++) gate.use(a, level, STAGE, ItemStack.EMPTY);
        gate.use(b, level, STAGE, ItemStack.EMPTY);
        gate.use(c, level, STAGE, ItemStack.EMPTY);
        t.assertTrue(lifted.contains(a) && lifted.contains(b) && lifted.contains(c), lifted.size() + " signals, not from everybody");
        home(a, b, c);
        t.succeed();
    }

    /** A building as it lies in the jar. */
    private record Built(JsonObject head, List<String> palette, ShortBuffer cells, int sx, int sy, int sz, int ground) {
        static Built of(String id) {
            try (var in = new DataInputStream(new GZIPInputStream(Content.build(NS + id)))) {
                JsonObject head = JsonParser.parseString(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
                int[] s = new Gson().fromJson(head.get("size"), int[].class), base = new Gson().fromJson(head.get("base"), int[].class);
                return new Built(head, Content.strings(head, "palette"), ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer(), s[0], s[1], s[2], base[1]);
            } catch (IOException e) {
                throw new IllegalStateException(id, e);
            }
        }

        /** Without its states. Empty where the landscape stays as it is. */
        String at(BlockPos p) {
            if (p.getX() < 0 || p.getY() < 0 || p.getZ() < 0 || p.getX() >= sx || p.getY() >= sy || p.getZ() >= sz) return "";
            int i = cells.get((p.getY() * sz + p.getZ()) * sx + p.getX());
            return i == 0 ? p.getY() > ground ? "minecraft:air" : "" : palette.get(i - 1).replaceFirst("\\[.*", "");
        }

        boolean full(BlockPos p) {
            String id = at(p);
            return id.isEmpty() || BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        }

        boolean free(BlockPos p) {
            String id = at(p);
            return id.equals("minecraft:ladder") || !id.isEmpty() && BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState().getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
        }
    }

    /** Whoever falls into one of the big holes can walk to a ladder or to a down that points up. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_builds")
    public void everyHoleHasAWayOut(GameTestHelper t) {
        Map<String, int[][]> holes = Map.of("district_one", new int[][]{{151, 18}, {151, 100}, {151, 130}, {151, 141}, {151, 178}, {151, 252}}, "cutting_yard", new int[][]{{80, 126}, {96, 126}, {88, 134}}, "harbour", new int[][]{{60, 120}, {150, 140}, {10, 130}},
                "farm", new int[][]{{60, 24}, {100, 126}}, "staple_arch", new int[][]{{53, 6}, {53, 52}});
        holes.forEach((id, all) -> {
            Built b = Built.of(id);
            for (int[] at : all) {
                BlockPos start = new BlockPos(at[0], b.ground, at[1]);
                while (b.free(start.below())) start = start.below();
                t.assertTrue(b.ground - start.getY() > 5, id + " has no hole at " + start);
                Set<BlockPos> been = new HashSet<>(Set.of(start));
                Deque<BlockPos> open = new ArrayDeque<>(been);
                boolean out = false;
                while (!open.isEmpty() && !out) {
                    BlockPos p = open.poll();
                    out = b.at(p).equals("minecraft:ladder") || b.at(p.below()).equals(NS + "down_up");
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        BlockPos q = p.relative(d);
                        if (!b.free(q) && b.free(p.above(2))) q = q.above();
                        while (b.free(q) && b.free(q.below())) q = q.below();
                        if (b.free(q) && b.free(q.above()) && been.add(q)) open.add(q);
                    }
                }
                t.assertTrue(out, id + ": no way out of the hole at " + start);
            }
        });
        t.succeed();
    }

    /** People, things and the lights of quests stand in the open, and a ladder hangs on something. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_marks")
    public void nothingStandsInAWall(GameTestHelper t) {
        List<String> wrong = new ArrayList<>();
        int seen = 0;
        for (JsonObject o : Content.objects(Content.file("borrowed_moon"), "builds")) {
            String id = Content.str(o, "id", "").replace(NS, "");
            Built b = Built.of(id);
            for (JsonObject m : Content.objects(b.head, "marks")) {
                String k = Content.str(m, "k", "");
                int[] p = new Gson().fromJson(m.get("p"), int[].class);
                if (k.matches("(npc|point|boss|item|mob|rematch|spawn).*")) seen++;
                else continue;
                BlockPos at = new BlockPos(p[0], p[1], p[2]);
                // This mark is the staple itself, tear() takes it out there and mend() puts it back.
                if (k.equals("point:" + NS + "loose") ? !b.at(at).equals(NS + "loose_staple") : b.full(at)) wrong.add(id + " " + k);
            }
            boolean[] ladder = new boolean[b.palette.size() + 1];
            for (int i = 1; i < ladder.length; i++) ladder[i] = b.palette.get(i - 1).startsWith("minecraft:ladder");
            for (int i = 0; i < b.cells.limit(); i++) {
                int c = b.cells.get(i);
                if (!ladder[c]) continue;
                BlockPos p = new BlockPos(i % b.sx, i / b.sx / b.sz, i / b.sx % b.sz);
                Direction front = Direction.byName(b.palette.get(c - 1).replaceFirst(".*facing=(\\w+).*", "$1"));
                if (b.free(p.relative(front.getOpposite()))) wrong.add(id + " ladder " + p);
            }
        }
        t.assertTrue(seen > 100, "only " + seen + " marks were looked at");
        t.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream().limit(6).toList());
        t.succeed();
    }

    /** "paper" once meant a building block of ours, and no paper a player had would do. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_names")
    public void questsMeanTheThingPeopleKnow(GameTestHelper t) {
        int seen = 0;
        for (JsonObject q : Content.objects(Content.file("borrowed_moon"), "quests")) for (JsonObject s : Content.objects(q, "steps")) {
            String[] goal = Content.str(s, "goal", "").split("[:*>]");
            if (goal[0].matches("have|bring")) seen++;
            boolean twin = goal[0].matches("have|bring") && goal[1].equals("worldkeepers") && BuiltInRegistries.ITEM.containsKey(ResourceLocation.withDefaultNamespace(goal[2]));
            t.assertTrue(!twin, Content.str(q, "id", "") + " wants " + String.join(":", goal));
        }
        t.assertTrue(seen > 5, "only " + seen + " goals were looked at");
        t.succeed();
    }

    /** Before the first boss of the moon the story itself hands out one weapon of its act, no more and no less. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_arms")
    public void inesPacksExactlyOneWeapon(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(GameType.SURVIVAL);
        for (String id : new String[]{"whose_gate", "two_more"}) for (String r : Content.strings(Content.get("quests", NS + id), "reward")) Hooks.run(p, List.of(Hooks.DOERS.containsKey(r.split(":", 2)[0]) ? r : "give:" + r));
        Hooks.USES.get("worldkeepers:forge").use(p, t.getLevel(), p.blockPosition(), ItemStack.EMPTY);
        // Two worlds of the first act are settled before the gate to the moon opens.
        var made = Forge.options(p, Keeper.of(p).tag(), k -> k.equals("worldkeepers:resolved_act1") ? "2" : Facts.UNKNOWN).stream().filter(o -> o.key().startsWith("w:" + NS + "lunaris")).toList();
        t.assertTrue(made.size() >= 8, "the forge knows " + made.size() + " moon weapons");
        for (var o : made) {
            t.assertTrue(o.lock() == null, o.key() + " is locked: " + o.lock());
            for (var c : o.cost()) t.assertTrue(Forge.carried(p, c.item()) == c.need(), o.key() + " costs " + c + ", packed are " + Forge.carried(p, c.item()));
        }
        CombatTests.leave(p);
        t.succeed();
    }

    /** Whoever knows nothing is led: every step has a place, every boss says how to beat it, every story quest pays something to craft with. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_led")
    public void aStrangerIsLed(GameTestHelper t) {
        List<String> wrong = new ArrayList<>();
        var server = EmptyThroneTests.open(t.getLevel().getServer(), "borrowed_moon").getServer();
        for (JsonObject q : Content.objects(Content.file("borrowed_moon"), "quests")) {
            String id = Content.str(q, "id", "");
            for (JsonObject s : Content.objects(q, "steps")) {
                String pin = Content.str(s, "pin", "");
                if (pin.isEmpty()) wrong.add(id + " " + Content.str(s, "id", "") + " has no marker");
                else if (WorldSystem.locate(server, pin) == null) wrong.add(id + " leads to " + pin + ", which is nowhere");
            }
            if (Content.str(q, "cat", "").equals("main") && Content.strings(q, "reward").stream().noneMatch(r -> r.matches("borrowed_moon:(staple_iron|lunar_fragment|true_weight|bag_silk).*"))) wrong.add(id + " pays nothing to craft with");
        }
        for (JsonObject m : Content.objects(Content.file("borrowed_moon"), "mobs")) if (!Content.str(m, "kind", "mob").equals("mob") && Content.str(m, "tip", "").isEmpty()) wrong.add(Content.str(m, "id", "") + " has no tip");
        t.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong);
        t.succeed();
    }

    /** The first lesson, from the first stone to the window: light, then heavy, then three again. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "borrowed_moon_lesson")
    public void theFirstLesson(GameTestHelper t) {
        ServerLevel level = stage(t);
        level.setBlock(STAGE, block("anchor_post"), 2);
        level.setBlock(STAGE.offset(4, 0, 0), block("garden_gate"), 2);
        List<String> heard = new ArrayList<>();
        ServerPlayer p = visitor(t, level, STAGE.offset(2, 0, 0));
        Hooks.onSignal((who, what, count) -> {
            if (who == p) heard.add(what);
        });
        Hooks.Use post = Hooks.USES.get(NS + "post"), gate = Hooks.USES.get(NS + "gate");
        p.setShiftKeyDown(true);
        for (int i = 0; i < 2; i++) post.use(p, level, STAGE, ItemStack.EMPTY);
        t.assertTrue(heard.stream().filter((NS + "lent")::equals).count() == 2, "two stones lent: " + heard);
        t.assertTrue(Keeper.of(p).flag(NS + "told_lent"), "nobody says how to get them back");
        p.setShiftKeyDown(false);
        for (int i = 0; i < 3; i++) gate.use(p, level, STAGE.offset(4, 0, 0), ItemStack.EMPTY);
        t.assertTrue(heard.contains(NS + "gate_lifted"), "three clicks do not lift the gate: " + heard);
        home(p);
        t.succeed();
    }
}
