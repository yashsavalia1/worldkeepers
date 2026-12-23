package dev.worldkeepers.test;

import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.worlds.FalseHeavenExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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
            t.assertTrue(!p.getInventory().contains(clapper), "a clapper before the Bellkeeper was beaten");
            Facts.set(level.getServer(), NS + "bell", "fetched");
            for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            touch.run();
            t.assertTrue(level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8), i -> i.getItem().is(clapper.getItem())).isEmpty(), "a clapper fell on the floor");
            p.getInventory().clearContent();
            touch.run();
            t.assertTrue(p.getInventory().countItem(clapper.getItem()) == 1, "whoever comes later gets no clapper");
        });
        t.runAfterDelay(130, () -> t.assertTrue(p.getInventory().contains(clapper), "the clapper went before the bell was hung"));
        t.runAfterDelay(240, () -> {
            t.assertTrue(Facts.get(level.getServer(), NS + "bell").equals("hung"), "the bell is not hung");
            t.assertTrue(!p.getInventory().contains(clapper), "the clapper is still in the pocket");
            t.assertTrue(!friend.getInventory().contains(clapper), "the friend still carries a clapper");
        });
        t.runAfterDelay(460, () -> {
            Facts.set(level.getServer(), NS + "bell", before);
            CombatTests.leave(friend);
            CombatTests.leave(p);
            t.succeed();
        });
    }
}
