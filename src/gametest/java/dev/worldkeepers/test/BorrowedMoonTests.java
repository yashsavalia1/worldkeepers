package dev.worldkeepers.test;

import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.worlds.BorrowedMoonExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
        for (String kind : new String[]{"items", "blocks"}) for (var o : Content.objects(Content.world("borrowed_moon"), kind)) {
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
}
