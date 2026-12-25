package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.dungeon.Finds;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Check;
import dev.worldkeepers.world.Spread;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.phys.AABB;

import java.util.*;

public final class DungeonTests implements FabricGameTest {
    /** Distances and overlaps of all worlds that have dungeons already. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 24000)
    public void grid(GameTestHelper t) {
        StringBuilder says = new StringBuilder();
        List<String> wrong = Check.spread(6, says);
        Worldkeepers.LOG.info("GAME TESTS grid: {}", says);
        if (!wrong.isEmpty()) t.fail(wrong.size() + " wrong: " + wrong.subList(0, Math.min(8, wrong.size())));
        t.succeed();
    }

    /** One Root Cellar from the door to the miniboss: key, chests, heaps, enemies. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 24000)
    public void cellar(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(3000, 90, 3000));
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
        Spread.Spot s = Spread.test(level, "firstmark/cellar", 5, at);
        t.assertTrue(s.rooms().size() >= 10 && s.door() != null && s.lock(), "rooms " + s.rooms().size() + " door " + s.door() + " lock " + s.lock());
        long steps = BlockPos.betweenClosedStream(at.offset(-2, s.rooms().getFirst().box().minY() - at.getY() + 1, -2), at.offset(2, 0, 2)).filter(q -> level.getBlockState(q).getBlock() instanceof SlabBlock).count();
        t.assertTrue(steps > 2L * (at.getY() - s.rooms().getFirst().box().minY()), "only " + steps + " steps in the stair");
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.setInvulnerable(true);
        List<String> heard = new ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p) heard.add(id);
        });
        p.teleportTo(s.at().getX() + 3.5, s.rooms().getFirst().box().minY() + 1, s.at().getZ() + 3.5);
        t.runAfterDelay(25, () -> {
            t.assertTrue(heard.contains("place:firstmark/cellar"), "no place: signal, heard " + heard);
            t.assertTrue(Dungeons.closed(level, s), "the door is open, there stands " + level.getBlockState(s.door()));
            Hooks.USES.get("worldkeepers:dungeon_door").use(p, level, s.door(), ItemStack.EMPTY);
            t.assertTrue(Dungeons.closed(level, s), "it opened without a key");
            StorySystem.give(p, StorySystem.stack("firstmark:cellar_key"));
            Hooks.USES.get("worldkeepers:dungeon_door").use(p, level, s.door(), ItemStack.EMPTY);
            t.assertTrue(!Dungeons.closed(level, s) && StorySystem.count(p, "firstmark:cellar_key") == 1, "the key did not open it, or is gone: closed " + Dungeons.closed(level, s) + ", bag " + p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
            Map<String, Integer> found = new HashMap<>();
            for (Spread.Mark m : s.marks()) {
                if (!m.key().equals("chest") && !m.key().startsWith("extra:")) continue;
                p.teleportTo(m.at().getX() + .5, m.at().getY() + 1, m.at().getZ() + .5);
                t.assertTrue(Finds.use(p, m.at()), "no chest at " + m.at() + " but " + level.getBlockState(m.at()));
                if (p.containerMenu instanceof ChestMenu c) for (int i = 0; i < c.getContainer().getContainerSize(); i++) {
                    ItemStack i1 = c.getContainer().getItem(i);
                    if (!i1.isEmpty()) found.merge(BuiltInRegistries.ITEM.getKey(i1.getItem()).toString(), i1.getCount(), Integer::sum);
                }
                p.closeContainer();
            }
            Map<String, Integer> want = Finds.goods("firstmark/cellar", false, s.marks().stream().noneMatch(m -> m.key().equals("search")));
            want.forEach((id, n) -> t.assertTrue(found.getOrDefault(id, 0) >= n, id + ": " + found.get(id) + " in the chests, " + n + " belong there"));
            t.assertTrue(found.containsKey("minecraft:enchanted_book"), "no enchanted book, only " + found);
            t.assertTrue(heard.contains("chest:firstmark/cellar"), "no chest: signal");
            Worldkeepers.LOG.info("GAME TESTS cellar holds {}", found);
            foes(t, level, p, s, 0, heard);
        });
    }

    /** Walks through all rooms, so that everybody in them comes. */
    private static void foes(GameTestHelper t, ServerLevel level, ServerPlayer p, Spread.Spot s, int room, List<String> heard) {
        if (room < s.rooms().size()) {
            var b = s.rooms().get(room).inside();
            p.teleportTo(b.minX() + 1.5, b.minY(), b.minZ() + 1.5);
            t.runAfterDelay(12, () -> foes(t, level, p, s, room + 1, heard));
            return;
        }
        var b = s.box();
        List<WkMob> there = level.getEntitiesOfClass(WkMob.class, AABB.of(b));
        long marks = s.marks().stream().filter(m -> m.key().startsWith("foe:")).count();
        t.assertTrue(marks > 4 && there.stream().filter(m -> !m.kind().equals("miniboss")).count() >= marks * .8, there.size() + " enemies for " + marks + " marks");
        t.assertTrue(there.stream().anyMatch(m -> m.kind().equals("miniboss")), "no miniboss");
        Spread.Mark heap = s.marks().stream().filter(m -> m.key().equals("search")).findFirst().orElse(null);
        if (heap == null) finish(t, level, p, s, there);
        else hold(t, p, heap, 0, () -> {
            t.assertTrue(heard.contains("search:firstmark/cellar"), "holding the button found nothing");
            finish(t, level, p, s, there);
        });
    }

    private static void hold(GameTestHelper t, ServerPlayer p, Spread.Mark heap, int n, Runnable then) {
        Finds.use(p, heap.at());
        if (n > 12) then.run();
        else t.runAfterDelay(4, () -> hold(t, p, heap, n + 1, then));
    }

    private static void finish(GameTestHelper t, ServerLevel level, ServerPlayer p, Spread.Spot s, List<WkMob> there) {
        there.forEach(WkMob::discard);
        BlockPos at = s.at();
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, false);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }
}
