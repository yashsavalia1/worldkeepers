package dev.worldkeepers.mob;

import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.worlds.FirstmarkExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What happens on the way to the first boss and in front of it. */
public final class Road {
    private Road() {}

    /** Creatures of the open country leave a running boss fight alone. Its own helpers stay. */
    public static void wild(GameTestHelper t, ServerPlayer p) {
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        WkMob boss = MobSystem.create(t.getLevel(), "firstmark:lost_mile", at), wild = MobSystem.create(t.getLevel(), "firstmark:candlesnipe", at.offset(4, 0, 4)), helper = MobSystem.create(t.getLevel(), "firstmark:candlesnipe", at.offset(-4, 0, 4));
        boss.guest = true;
        boss.home = at;
        wild.natural = helper.natural = helper.minion = true; // as a boss calls them
        for (WkMob m : new WkMob[]{boss, wild, helper}) t.getLevel().addFreshEntity(m);
        t.assertTrue(!Fight.near(p), "a sleeping boss counts as a fight");
        boss.fight.rematch(p);
        t.assertTrue(Fight.near(p), "the fight is not seen");
        t.startSequence().thenIdle(30).thenExecute(() -> {
            t.assertTrue(wild.isRemoved(), "a wild one fights along");
            t.assertTrue(helper.isAlive(), "the helper of the boss is gone");
            boss.discard();
            helper.discard();
        }).thenSucceed();
    }

    /** After the second defeat on a hard level one line says that it can be changed. Not on Fair, and not twice for one boss. */
    public static void kinder(GameTestHelper t, ServerPlayer p) {
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        Difficulty before = Difficulty.of(p.server);
        WkMob boss = MobSystem.create(t.getLevel(), "firstmark:lost_mile", at);
        boss.guest = true;
        boss.home = at;
        t.getLevel().addFreshEntity(boss);
        var fell = Keeper.of(p).sub("fell");
        MobSystem.fell(p);
        t.assertTrue(fell.isEmpty(), "a sleeping boss has beaten somebody");
        boss.fight.rematch(p);
        Difficulty.set(p.server, Difficulty.FAIR);
        for (int i = 0; i < 3; i++) MobSystem.fell(p);
        t.assertTrue(!fell.getBoolean("say"), "said on Fair");
        fell.putInt("firstmark:lost_mile", 0);
        Difficulty.set(p.server, Difficulty.MERCILESS);
        MobSystem.fell(p);
        t.assertTrue(!fell.getBoolean("say"), "said after the first time");
        MobSystem.fell(p);
        t.assertTrue(fell.getBoolean("say"), "not said after the second time");
        t.assertTrue(MobSystem.kinder(p).getString().contains("Merciless") && MobSystem.kinder(p).getString().contains("press J"), MobSystem.kinder(p).getString());
        fell.remove("say");
        for (int i = 0; i < 5; i++) MobSystem.fell(p);
        t.assertTrue(!fell.getBoolean("say"), "said twice for one boss");
        Difficulty.set(p.server, before);
        boss.discard();
        t.succeed();
    }

    /** People climb stairs and grass, not anvils and tables. */
    public static void tidy(GameTestHelper t) {
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        var level = t.getLevel();
        for (var e : java.util.Map.of(Blocks.ANVIL, false, Blocks.CRAFTING_TABLE, false, Blocks.BARREL, false, Blocks.OAK_STAIRS, true, Blocks.OAK_SLAB, true, Blocks.GRASS_BLOCK, true).entrySet()) {
            level.setBlockAndUpdate(at.east(), e.getKey().defaultBlockState());
            var way = new net.minecraft.world.level.pathfinder.Path(java.util.List.of(new net.minecraft.world.level.pathfinder.Node(at.getX(), at.getY(), at.getZ()), new net.minecraft.world.level.pathfinder.Node(at.getX() + 1, at.getY() + 1, at.getZ())), at.east().above(), true);
            t.assertTrue(WkNpc.tidy(level, at, way) == e.getValue(), e.getKey() + (e.getValue() ? " is refused" : " is climbed"));
        }
        t.succeed();
    }

    /** Nobody is put down on a player. They wait until there is room, whether they come new or from somewhere else. */
    public static void arrive(GameTestHelper t, ServerPlayer p) {
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        var level = t.getLevel();
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, -1, -9), at.offset(9, -1, 9))) level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        MobSystem.place(level, "links:hugh", at);
        t.assertTrue(MobSystem.find(level, "links:hugh") == null, "he came into the player");
        t.runAfterDelay(60, () -> {
            t.assertTrue(MobSystem.find(level, "links:hugh") == null, "he did not wait");
            p.teleportTo(level, at.getX() + 6.5, at.getY(), at.getZ() + .5, 0, 0);
        });
        t.runAfterDelay(90, () -> {
            WkMob hugh = MobSystem.find(level, "links:hugh");
            t.assertTrue(hugh != null && hugh.blockPosition().closerThan(at, 5), "there was room, and he did not come");
            MobSystem.place(level, "links:hugh", p.blockPosition());
            t.assertTrue(hugh.distanceTo(p) > 1.9, "he jumped into the player, " + hugh.distanceTo(p));
            p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + 6.5, 0, 0);
        });
        t.runAfterDelay(120, () -> {
            t.assertTrue(MobSystem.find(level, "links:hugh").blockPosition().closerThan(at.east(6), 3), "he did not come after all");
            MobSystem.remove(level.getServer(), "links:hugh");
            t.succeed();
        });
    }

    /** Whoever has got onto a barrel comes down again. */
    public static void barrel(GameTestHelper t, ServerPlayer p) {
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        var level = t.getLevel();
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-5, -1, -5), at.offset(5, -1, 5))) level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-5, 0, -5), at.offset(5, 3, 5))) level.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(at.east(), Blocks.BARREL.defaultBlockState(), 2);
        MobSystem.place(level, "links:stan", at);
        WkNpc stan = (WkNpc) MobSystem.find(level, "links:stan");
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + 5.5, 0, 0);
        stan.setPos(at.getX() + 1.5, at.getY() + 1, at.getZ() + .5);
        t.runAfterDelay(120, () -> {
            t.assertTrue(stan.getY() < at.getY() + .6, "still on the barrel, " + (stan.getY() - at.getY()) + " above the floor");
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** Nobody who walks about comes closer than two blocks, they make room, and whoever is talked to stays. */
    public static void room(GameTestHelper t, ServerPlayer p) {
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        var level = t.getLevel();
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, -1, -9), at.offset(9, -1, 9))) level.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, 0, -9), at.offset(9, 3, 9))) level.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        MobSystem.place(level, "links:stan", at);
        WkNpc stan = (WkNpc) MobSystem.find(level, "links:stan");
        MobSystem.place(level, "links:olive", at.south(2));
        WkNpc olive = (WkNpc) MobSystem.find(level, "links:olive");
        double[] least = {99};
        int[] inside = {0};
        int[] walked = {0};
        p.teleportTo(level, at.getX() + 3.5, at.getY(), at.getZ() + .5, 0, 0);
        t.onEachTick(() -> {
            if (t.getTick() > 1 && t.getTick() < 3600) least[0] = Math.min(least[0], stan.position().subtract(p.position()).horizontalDistance());
            if (!stan.getNavigation().isDone()) walked[0]++;
            if (t.getTick() < 3600 && stan.getNavigation().isDone() && olive.getNavigation().isDone() && stan.distanceTo(olive) < .8) inside[0]++;
        });
        t.runAfterDelay(3600, () -> {
            t.assertTrue(walked[0] > 20, "he walked for " + walked[0] + " ticks only");
            t.assertTrue(least[0] > 1.8, "he came as close as " + least[0]);
            t.assertTrue(inside[0] < 10, "two people stood in each other for " + inside[0] + " ticks");
            // Off the middle of his block, on the side away from the player: the way out begins with a step towards them.
            stan.getNavigation().stop();
            stan.setPos(stan.blockPosition().getX() + .02, stan.getY(), stan.blockPosition().getZ() + .5);
            p.teleportTo(level, stan.getX() + .6, stan.getY(), stan.getZ(), 0, 0);
        });
        t.runAfterDelay(3700, () -> {
            double far = stan.position().subtract(p.position()).horizontalDistance();
            t.assertTrue(far > 1.8, "he makes no room, " + far);
            p.teleportTo(level, stan.getX() + .8, stan.getY(), stan.getZ(), 0, 0);
            stan.mobInteract(p, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        t.runAfterDelay(4000, () -> {
            double far = stan.position().subtract(p.position()).horizontalDistance();
            t.assertTrue(far < 1.2, "he walks away from a talk, " + far);
            BlockPos start = new BlockPos(0, 64, 0);
            t.assertTrue(WkNpc.view(start, new Vec3(.5, 64, .5)) < 2 && WkNpc.view(start, new Vec3(.5, 64, 6.5)) < 2 && WkNpc.view(start, new Vec3(2.5, 64, -.8)) > 2, "the first view");
            MobSystem.remove(level.getServer(), "links:stan");
            MobSystem.remove(level.getServer(), "links:olive");
            t.succeed();
        });
    }

    /** The traveller sits on the back, turns with the pony, and stands when it is over. */
    public static void pony(GameTestHelper t, ServerPlayer p) {
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-12, -1, -12), at.offset(12, -1, 12))) t.getLevel().setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        WkMob pony = MobSystem.create(t.getLevel(), "firstmark:post_pony", at), rider = MobSystem.create(t.getLevel(), "firstmark:traveller", at);
        t.getLevel().addFreshEntity(pony);
        t.getLevel().addFreshEntity(rider);
        pony.seat(FirstmarkExtra.PONY);
        t.assertTrue(rider.startRiding(pony, true) && rider.rides(), "does not sit");
        float[] turned = {pony.yBodyRot, 0, 0};
        t.onEachTick(() -> {
            if (!pony.isAlive() || rider.getVehicle() != pony) return;
            if (pony.tickCount % 40 == 1) pony.getNavigation().moveTo(at.getX() + (pony.tickCount % 80 == 1 ? 9 : -9), at.getY(), at.getZ() + (pony.tickCount % 80 == 1 ? 6 : -8), 1);
            turned[1] = Math.max(turned[1], Mth.degreesDifferenceAbs(turned[0], pony.yBodyRot));
            Vec3 seat = rider.position().subtract(pony.position()).yRot(pony.yBodyRot * Mth.DEG_TO_RAD);
            // Its back is 1.31 high and the legs of the rider are .75 long.
            if (pony.tickCount > 5) t.assertTrue(Math.abs(seat.y + .75 - 1.31) < .1 && seat.horizontalDistance() < .2, "sits at " + seat);
            if (pony.tickCount > 5) t.assertTrue(Mth.degreesDifferenceAbs(rider.yBodyRot, pony.yBodyRot) < 25, "looks " + rider.yBodyRot + " on a pony that looks " + pony.yBodyRot);
        });
        t.startSequence().thenIdle(120).thenExecute(() -> {
            t.assertTrue(turned[1] > 60, "the pony never turned, " + turned[1]);
            pony.kill();
            t.assertTrue(!rider.isPassenger() && !rider.rides(), "still sits on a dead pony");
        }).thenIdle(40).thenExecute(() -> {
            t.assertTrue(rider.isAlive() && rider.onGround(), "never came down");
            // Held in front, not on a back.
            WkMob amble = MobSystem.create(t.getLevel(), "last_migration:amble", at);
            t.getLevel().addFreshEntity(amble);
            t.assertTrue(rider.startRiding(amble, true) && !rider.rides() && rider.position().subtract(amble.position()).horizontalDistance() > amble.getBbWidth() / 2, "whoever is held sits");
            amble.discard();
            rider.discard();
        }).thenSucceed();
    }
}
