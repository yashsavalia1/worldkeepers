package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.FalseHeavenExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/** The city that cannot end: arrows wait, the ball game can be won, and the bell is hung without losing anything. */
public final class FalseHeavenTests implements FabricGameTest {
    private static final String NS = "false_heaven:";

    /** The test world has no city, so a floor high above everything plays it. */
    private static BlockPos floor(GameTestHelper t, int half) {
        ServerLevel level = t.getLevel();
        BlockPos mid = t.absolutePos(new BlockPos(0, 60, 0));
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) level.setChunkForced((mid.getX() >> 4) + cx, (mid.getZ() >> 4) + cz, true);
        for (BlockPos b : BlockPos.betweenClosed(mid.offset(-half, -1, -16), mid.offset(half, 12, 16))) {
            boolean end = Math.abs(b.getX() - mid.getX()) == half, side = Math.abs(b.getZ() - mid.getZ()) == 16, goal = end && Math.abs(b.getZ() - mid.getZ()) < 5;
            if (b.getY() < mid.getY() || (end || side) && !goal) level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        }
        return mid;
    }

    private static ServerPlayer at(GameTestHelper t, ServerLevel level, BlockPos b) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.teleportTo(level, b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
        p.getInventory().clearContent();
        return p;
    }

    /** A building as it was drawn. */
    private record Drawn(JsonObject head, List<BlockState> palette, ByteBuffer cells, int x, int y, int z) {
        static Drawn of(String id) {
            try (var in = new DataInputStream(new GZIPInputStream(Drawn.class.getResourceAsStream("/wk/builds/false_heaven/" + id + ".wkb")))) {
                JsonObject head = JsonParser.parseString(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
                var size = head.getAsJsonArray("size");
                List<BlockState> palette = head.getAsJsonArray("palette").asList().stream().map(s -> WorldSystem.state(s.getAsString())).toList();
                return new Drawn(head, palette, ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN), size.get(0).getAsInt(), size.get(1).getAsInt(), size.get(2).getAsInt());
            } catch (IOException e) {
                throw new IllegalStateException(id, e);
            }
        }

        BlockState at(int i, int j, int k) {
            BlockState s = drawn(i, j, k);
            return s == null ? Blocks.AIR.defaultBlockState() : s;
        }

        /** Null where nothing was drawn, so that what lay there before stays. */
        BlockState drawn(int i, int j, int k) {
            int n = i < 0 || j < 0 || k < 0 || i >= x || j >= y || k >= z ? 0 : cells.getChar(2 * ((j * z + k) * x + i));
            return n == 0 ? null : palette.get(n - 1);
        }

        int base(int axis) {
            return head.getAsJsonArray("base").get(axis).getAsInt();
        }

        /** Marks of one kind, as they were drawn. */
        List<BlockPos> marks(String kind) {
            return head.getAsJsonArray("marks").asList().stream().map(m -> m.getAsJsonObject()).filter(m -> m.get("k").getAsString().startsWith(kind)).map(m -> m.getAsJsonArray("p")).map(p -> new BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt())).toList();
        }
    }

    /** A building with what an ending laid over it, and somebody who walks, jumps one block and climbs ladders. */
    private record Walk(Drawn town, Drawn over) {
        BlockState at(BlockPos p) {
            BlockState s = over == null ? null : over.drawn(p.getX() - town.base(0) + over.base(0), p.getY() - town.base(1) + over.base(1), p.getZ() - town.base(2) + over.base(2));
            if (s == null) s = town.drawn(p.getX(), p.getY(), p.getZ());
            // Where nothing was drawn, the land goes on up to the base. Air that was drawn is a hole.
            return s != null ? s : p.getY() <= town.base(1) ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }

        double top(BlockPos p) {
            BlockState s = at(p);
            return s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock || s.is(BlockTags.CLIMBABLE) ? 0 : s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y);
        }

        boolean room(BlockPos feet) {
            return top(feet) <= .5 && top(feet.above()) <= 0;
        }

        boolean stands(BlockPos feet) {
            double floor = top(feet.below());
            return room(feet) && (top(feet) > 0 || floor > .5 && floor <= 1 || at(feet).is(BlockTags.CLIMBABLE));
        }

        Set<BlockPos> from(List<BlockPos> start) {
            Set<BlockPos> seen = new HashSet<>(start);
            ArrayDeque<BlockPos> next = new ArrayDeque<>(start);
            while (!next.isEmpty()) {
                BlockPos p = next.poll();
                List<BlockPos> to = new ArrayList<>();
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos q = p.relative(d);
                    if (top(p.above(2)) <= 0 && stands(q.above())) to.add(q.above());
                    for (int down = 0; down < 4 && room(q.below(down)); down++) if (stands(q.below(down))) {
                        to.add(q.below(down));
                        break;
                    }
                }
                for (BlockPos q : List.of(p.above(), p.below())) if ((at(p).is(BlockTags.CLIMBABLE) || at(q).is(BlockTags.CLIMBABLE)) && room(q)) to.add(q);
                for (BlockPos q : to) if (q.getX() >= 0 && q.getZ() >= 0 && q.getX() < town.x && q.getZ() < town.z && seen.add(q)) next.add(q);
            }
            return seen;
        }
    }

    /** Every ending keeps all rematches: ground under the stone and under the boss, and a way there on foot. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyEndingKeepsTheRematches(GameTestHelper t) {
        int stones = 0;
        for (String id : List.of("everwell", "house_of_audit", "garden_fives", "stopped_banquet", "gilded_house")) {
            Drawn town = Drawn.of(id);
            for (String end : id.equals("everwell") ? List.of("", "fall_kept", "fall_freed", "fall_shared") : List.of("")) {
                Walk w = new Walk(town, end.isEmpty() ? null : Drawn.of(end));
                List<BlockPos> start = new ArrayList<>(town.marks("spawn"));
                if (start.isEmpty()) for (int x = 0; x < town.x; x++) start.add(new BlockPos(x, town.base(1) + 1, town.z - 1));
                Set<BlockPos> seen = w.from(start);
                for (String kind : List.of("rematch:", "boss:")) for (BlockPos p : town.marks(kind)) {
                    stones++;
                    String what = kind + " at " + p.toShortString() + " in " + id + " " + end;
                    t.assertTrue(w.top(p.below()) > 0, "nothing under " + what);
                    t.assertTrue(Direction.Plane.HORIZONTAL.stream().anyMatch(d -> seen.contains(p.relative(d))), "no way to " + what);
                }
            }
        }
        t.assertTrue(stones > 30, "only " + stones + " places looked at");
        t.succeed();
    }

    /** The floor of the House of Audit once was a block too high, and washing hung across the only way to the tower. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void nothingStandsInTheWay(GameTestHelper t) {
        for (String id : List.of("everwell", "house_of_audit", "quiet_quarter", "garden_fives", "the_view")) {
            Drawn d = Drawn.of(id);
            d.head.getAsJsonArray("marks").forEach(m -> {
                String key = m.getAsJsonObject().get("k").getAsString();
                var p = m.getAsJsonObject().getAsJsonArray("p");
                if (!key.matches("(npc|boss|rematch|spawn|mob|point:false_heaven:(crane|bell_street|hopestill|clement)).*")) return;
                for (int up = 0; up < 2; up++) t.assertTrue(!d.at(p.get(0).getAsInt(), p.get(1).getAsInt() + up, p.get(2).getAsInt()).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) || key.contains("chorister"), key + " stands in a wall in " + id);
            });
        }
        Drawn city = Drawn.of("everwell");
        int planks = 0;
        for (int x = 28; x < 64; x++) for (int y = 114; y < 132; y++) for (int z = 18; z < 64; z++) {
            if (!city.at(x, y, z).is(Blocks.BIRCH_PLANKS) && !city.at(x, y, z).is(Blocks.BIRCH_SLAB)) continue;
            planks++;
            for (int up = 1; up < 4; up++) t.assertTrue(!BuiltInRegistries.BLOCK.getKey(city.at(x, y + up, z).getBlock()).getPath().endsWith("glass_pane"), "washing over the planks at " + x + " " + y + " " + z);
        }
        t.assertTrue(planks > 40, "the planks to the tower are gone");
        t.succeed();
    }

    /** Nothing dies here without a bell, and one ring lands only as far as the next phase. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "false_heaven_late")
    public void everybodyHasABellThatCanWin(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos floor = floor(t, 16);
        // Mock players are always creative, and nothing waits on those. Below y 24 the world throws people back up.
        ServerPlayer p = Dummy.join(level, "late_keeper");
        p.teleportTo(level, floor.getX() + .5, Math.max(floor.getY(), 60), floor.getZ() + .5, 0, 0);
        p.getInventory().clearContent();
        var bell = BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "handbell"));
        var state = Facts.questState;
        String[] step = {"step:gardener"};
        Facts.questState = (q, id) -> id.equals(NS + "ever_well") ? step[0] : state.apply(q, id);
        try {
            Runnable second = () -> {
                p.tickCount = 40;
                Hooks.RULES.get("false_heaven").tick(p);
            };
            second.run();
            t.assertTrue(p.getInventory().countItem(bell) == 0, "a bell before Patience");
            step[0] = "step:ringer";
            second.run();
            second.run();
            t.assertTrue(p.getInventory().countItem(bell) == 1, "whoever comes later has " + p.getInventory().countItem(bell) + " bells");
            p.getInventory().clearContent();
            Hooks.signal(p, NS + "bell");
            Hooks.signal(p, NS + "bell");
            t.assertTrue(p.getInventory().countItem(bell) == 1, "a lost bell stays lost");
        } finally {
            Facts.questState = state;
        }
        for (String id : List.of("bellkeeper", "hand_of_renewal", "iron_frame")) {
            WkMob m = MobSystem.spawn(level, NS + id, floor);
            float enough = FalseHeavenExtra.enough(m), full = m.getMaxHealth();
            m.discard();
            t.assertTrue(enough > 0 && enough < full * .8f, id + " calls ENOUGH at " + enough + " of " + full);
        }
        for (String b : List.of("bell_stand", "street_bell", "great_bell")) t.assertTrue(CombatSystem.ANSWERS.contains(NS + b), "a weapon does not reach " + b);
        Keeper.of(p).sub("waiting").putFloat("harm", p.getHealth());
        t.assertTrue(FalseHeavenExtra.warned(level, p), "a deadly ring without a warning");
        t.runAfterDelay(4, () -> t.assertTrue(FalseHeavenExtra.warned(level, p), "a key held down counts as a second ring"));
        t.runAfterDelay(20, () -> {
            t.assertTrue(!FalseHeavenExtra.warned(level, p), "the second ring is refused too");
            Keeper.of(p).sub("waiting").putFloat("harm", 0);
            CombatTests.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400, batch = "false_heaven_fives")
    public void aMatchCanBeWon(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos mid = floor(t, 32), goal = mid.offset(32, 0, 0);
        ServerPlayer p = at(t, level, mid);
        t.runAfterDelay(40, () -> FalseHeavenExtra.match(level, goal, mid.offset(-32, 0, 0), mid));
        t.onEachTick(() -> {
            FalseHeavenExtra.turn(level);
            // An honest striker: always at the ball, always facing the goal.
            for (WkMob b : level.getEntitiesOfClass(WkMob.class, AABB.ofSize(mid.getCenter(), 90, 60, 90), m -> m.contentId().equals(NS + "fives_ball"))) {
                Vec3 to = goal.getCenter().subtract(b.position());
                p.teleportTo(level, b.getX() - to.normalize().x * 2, mid.getY(), b.getZ() - to.normalize().z * 2, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), -4);
                if (level.getGameTime() % 8 == 0) b.hurt(level.damageSources().playerAttack(p), 1);
            }
            if (!Feats.has(p, NS + "after_four_all")) return;
            t.assertTrue(p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "bell_metal"))) >= 3, "no prize");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    private static int clappers(ServerPlayer p) {
        return StorySystem.count(p, NS + "great_clapper");
    }

    /** The light goes from place to place where the way is not a straight one, and every one of those places can be walked to. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600, batch = "false_heaven_way")
    public void theLightLeadsTheWholeWay(GameTestHelper t) {
        Drawn city = Drawn.of("everwell");
        Walk walk = new Walk(city, null);
        Set<BlockPos> seen = walk.from(city.marks("spawn"));
        for (String n : List.of("fall_edge", "cafe", "fall_room", "fall_hook", "falling_tower", "screw_gallery", "bell_stone")) {
            BlockPos at = city.marks("point:" + NS + n).getFirst();
            t.assertTrue(BlockPos.betweenClosedStream(at.offset(-3, -3, -3), at.offset(3, 3, 3)).anyMatch(seen::contains), "nobody can walk to " + n + " at " + at.toShortString());
        }
        for (String n : List.of("rising_1", "rising_2")) t.assertTrue(BuiltInRegistries.BLOCK.getKey(city.at(city.marks("point:" + NS + n).getFirst().getX(), city.marks("point:" + NS + n).getFirst().getY(), city.marks("point:" + NS + n).getFirst().getZ()).getBlock()).getPath().equals("rising_water"), "no water at " + n);
        BlockPos shaft = city.marks("point:" + NS + "water_shaft").getFirst(), rim = city.marks("point:" + NS + "wishing").getFirst().below();
        t.assertTrue(city.at(shaft.getX() - 1, shaft.getY(), shaft.getZ()).is(Blocks.WATER), "no water in the glass shaft");
        t.assertTrue(BuiltInRegistries.BLOCK.getKey(city.at(rim.getX(), rim.getY(), rim.getZ()).getBlock()).getPath().equals("wishing_rim"), "no wishing rim under its light");

        ServerLevel level = EmptyThroneTests.open(t.getLevel().getServer(), "false_heaven");
        ServerPlayer p = Dummy.join(level, "way_finder");
        // Whoever joins for the first time stands in the first valley.
        ServerLevel home = p.serverLevel();
        p.setServerLevel(level);
        try {
            String[][] ways = {{"ever_well clapper", "south_gate", "fall_edge"}, {"ever_well clapper", "fall_edge", "cafe"}, {"ever_well clapper", "cafe", "fall_room"}, {"ever_well clapper", "fall_room", "fall_hook"},
                    {"ever_well clapper", "fall_hook", "falling_tower"}, {"ever_well clapper", "bell_floor", "falling_tower"}, {"ever_well clapper", "the_palm", "fall_edge"}, {"two_columns under", "screw_gallery", "well"},
                    {"two_columns under", "water_shaft", "the_palm"}, {"whose_account hang", "south_gate", "rising_"}, {"gap_in_the_tune tune", "south_gate", "bell_2"}};
            for (String[] w : ways) {
                BlockPos from = WorldSystem.find(p.server, NS + w[1]);
                p.setPos(from.getX() + .5, from.getY(), from.getZ() + .5);
                var at = Quests.MOVES.get(NS + w[0]).apply(p);
                t.assertTrue(at != null, w[0] + " from " + w[1] + " has no light at all");
                BlockPos to = at.pos();
                t.assertTrue(java.util.stream.Stream.of(w[2], w[2] + "1", w[2] + "2").anyMatch(n -> to.equals(WorldSystem.find(p.server, NS + n))), w[0] + " from " + w[1] + " leads to " + to.toShortString() + " instead of " + w[2]);
            }
        } finally {
            p.setServerLevel(home);
            CombatTests.leave(p);
            EmptyThroneTests.close(level);
        }
        t.succeed();
    }

    /** One ring breaks a cherub, and a second one, while it lies in pieces, ends it. Nobody has to wait eight seconds in between. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "false_heaven_pieces")
    public void aSecondRingEndsWhatIsInPieces(GameTestHelper t) {
        ServerLevel level = EmptyThroneTests.open(t.getLevel().getServer(), "false_heaven");
        BlockPos at = new BlockPos(3000, 200, 3000);
        level.getChunkAt(at);
        ServerPlayer p = Dummy.join(level, "bell_ringer");
        ItemStack bell = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "handbell")));
        try {
            p.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
            WkMob m = MobSystem.spawn(level, NS + "chipped_cherub", at.offset(2, 0, 0));
            m.hurt(level.damageSources().playerAttack(p), 1000);
            t.assertTrue(m.getHealth() == m.getMaxHealth(), "the hit did not wait");
            t.assertTrue(Keeper.of(p).sub("heaven").getBoolean("knows_hits"), "nobody explained why the hit did nothing");
            Hooks.USES.get(NS + "handbell").use(p, level, at, bell);
            t.assertTrue(m.isAlive() && m.state() == WkMob.State.DOWN, "after one ring the cherub is " + m.state());
            t.assertTrue(p.getCooldowns().isOnCooldown(bell.getItem()), "the bell does not hum at all");
            p.getCooldowns().removeCooldown(bell.getItem());
            Hooks.USES.get(NS + "handbell").use(p, level, at, bell);
            t.assertTrue(!m.isAlive(), "the second ring left it in pieces");
        } finally {
            CombatTests.leave(p);
            EmptyThroneTests.close(level);
        }
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "false_heaven_bell")
    public void theStrokeHangsTheClapper(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos floor = floor(t, 16);
        ServerPlayer p = at(t, level, floor);
        String before = Facts.get(level.getServer(), NS + "bell");
        ItemStack clapper = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "great_clapper")));
        ServerPlayer friend = at(t, level, floor);
        friend.getInventory().add(clapper.copy());
        Arrow a = new Arrow(level, p, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
        a.setPos(p.getX(), p.getY() + 20, p.getZ());
        a.shoot(1, .3, 0, 1.4f, 0);
        level.addFreshEntity(a);
        t.onEachTick(() -> FalseHeavenExtra.turn(level));
        t.runAfterDelay(40, () -> {
            t.assertTrue(a.getTags().contains("waits"), "the arrow did not wait");
            // Somebody who was not there when the Bellkeeper knelt: nothing before that, nothing on the floor with a full bag, else a clapper from the bell.
            Runnable touch = () -> Hooks.USES.get(NS + "great_bell").use(p, level, floor, ItemStack.EMPTY);
            Facts.set(level.getServer(), NS + "bell", Facts.UNKNOWN);
            touch.run();
            t.assertTrue(clappers(p) == 0, "a clapper before the Bellkeeper was beaten");
            Facts.set(level.getServer(), NS + "bell", "fetched");
            for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            touch.run();
            t.assertTrue(level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8), i -> i.getItem().is(clapper.getItem())).isEmpty(), "a clapper fell on the floor");
            t.assertTrue(clappers(p) == 1, "a full bag gets no clapper");
            StorySystem.take(p, NS + "great_clapper", 1);
            p.getInventory().clearContent();
            touch.run();
            t.assertTrue(clappers(p) == 1, "whoever comes later gets no clapper");
        });
        t.runAfterDelay(130, () -> t.assertTrue(clappers(p) == 1, "the clapper went before the bell was hung"));
        t.runAfterDelay(240, () -> {
            t.assertTrue(Facts.get(level.getServer(), NS + "bell").equals("hung"), "the bell is not hung");
            t.assertTrue(clappers(p) == 0, "the clapper is still in the pocket");
            t.assertTrue(clappers(friend) == 0, "the friend still carries a clapper");
        });
        t.runAfterDelay(460, () -> {
            Facts.set(level.getServer(), NS + "bell", before);
            CombatTests.leave(friend);
            CombatTests.leave(p);
            t.succeed();
        });
    }
}
