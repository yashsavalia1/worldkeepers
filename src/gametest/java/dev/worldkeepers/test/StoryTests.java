package dev.worldkeepers.test;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.story.Play;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;

/** The quests of the plan. The bodies stand in the package of what they test. */
public final class StoryTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "story1")
    public void beginning(GameTestHelper t) {
        Play.beginning(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story2")
    public void counting(GameTestHelper t) {
        Play.counting(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story6")
    public void apart(GameTestHelper t) {
        Play.apart(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story7")
    public void carried(GameTestHelper t) {
        Play.carried(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story8")
    public void real(GameTestHelper t) {
        Play.real(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story3")
    public void whole(GameTestHelper t) {
        Play.whole(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story4")
    public void things(GameTestHelper t) {
        Play.things(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story5")
    public void ways(GameTestHelper t) {
        // Many steps lead into other worlds, so all of them have to be there.
        var s = t.getLevel().getServer();
        for (String ns : dev.worldkeepers.core.Design.section("worlds").keySet()) if (dev.worldkeepers.Worldkeepers.level(s, ns) == null) EmptyThroneTests.open(s, ns);
        Play.ways(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story9")
    public void maps(GameTestHelper t) {
        ServerPlayer p = Play.fresh(t);
        var maps = Keeper.of(p).sub("ui_maps");
        int tested = 0;
        for (String ns : Design.section("worlds").keySet()) {
            String item = ns + ":world_map";
            Hooks.signal(p, "made:" + item);
            var stack = StorySystem.stack(item);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            dev.worldkeepers.ui.UiSystem.world(p);
            t.assertFalse(maps.getBoolean(ns) || Quests.recorded(p, "mapped:" + ns), "crafting opened " + ns);
            for (int i = 0; i < 2; i++) {
                p.setItemInHand(InteractionHand.MAIN_HAND, StorySystem.stack(item));
                t.assertFalse(p.getMainHandItem().isEmpty(), "no " + item);
                UseItemCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND);
                t.assertTrue(p.getMainHandItem().isEmpty() && maps.getBoolean(ns) && Quests.recorded(p, "mapped:" + ns), ns + " use " + i);
            }
            tested++;
        }
        t.assertTrue(tested == 11, "only " + tested + " maps");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story10")
    public void callers(GameTestHelper t) {
        Play.callers(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story13")
    public void unfollowed(GameTestHelper t) {
        Play.unfollowed(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story11")
    public void storage(GameTestHelper t) {
        Play.storage(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story12", timeoutTicks = 6000)
    public void shafts(GameTestHelper t) {
        ServerPlayer p = Play.fresh(t);
        ServerLevel hall = EmptyThroneTests.open(p.server, "museum");
        BlockPos press = WorldSystem.find(p.server, "museum:fit_mechanical_press");
        BlockPos fan = WorldSystem.find(p.server, "museum:fit_encased_fan");
        BlockPos below = WorldSystem.find(p.server, "museum:fit_depot_press");
        BlockPos own = WorldSystem.find(p.server, "museum:fit_depot_fan");
        Direction along = Direction.getNearest(fan.getX() - press.getX(), 0, fan.getZ() - press.getZ());
        var machine = block("mechanical_press").setValue(BlockStateProperties.HORIZONTAL_FACING, along);
        var blower = block("encased_fan").setValue(BlockStateProperties.FACING, along);
        for (BlockPos pos : List.of(press, fan, below, own)) {
            hall.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
            hall.getChunk(pos);
            t.assertTrue(hall.getBlockState(pos).isAir(), "machine already there " + hall.getBlockState(pos));
        }
        hall.setBlockAndUpdate(press, machine);
        hall.setBlockAndUpdate(fan, blower);
        hall.setBlockAndUpdate(below, Blocks.GOLD_BLOCK.defaultBlockState());
        hall.setBlockAndUpdate(own, block("depot"));
        WorldSystem.placed(hall, own);
        BlockPos me = below.relative(along.getClockWise(), 2);
        p.teleportTo(hall, me.getX() + .5, me.getY(), me.getZ() + .5, 0, 0);
        t.startSequence().thenWaitUntil(() -> t.assertTrue(hall.getBlockState(press).isAir() && hall.getBlockState(fan).isAir(), "old machines stayed"))
            .thenExecute(() -> {
                t.assertTrue(hall.getBlockState(below).is(Blocks.GOLD_BLOCK) && hall.getBlockState(own).is(block("depot").getBlock()), "player blocks lost");
                hall.setBlockAndUpdate(below, block("depot"));
                hall.setBlockAndUpdate(press, machine);
                hall.setBlockAndUpdate(fan, blower);
            }).thenIdle(80).thenWaitUntil(() -> {
                for (BlockPos pos : List.of(press, fan)) {
                    t.assertTrue(hall.getBlockEntity(pos) instanceof KineticBlockEntity k && k.getSpeed() != 0, "not turning at " + pos + " " + hall.getBlockState(pos));
                }
            }).thenExecute(() -> {
                for (BlockPos pos : List.of(press, fan, below, own)) hall.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, false);
                p.server.getPlayerList().remove(p);
            }).thenSucceed();
    }

    private static BlockState block(String name) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("create", name)).orElseThrow().defaultBlockState();
    }
}
