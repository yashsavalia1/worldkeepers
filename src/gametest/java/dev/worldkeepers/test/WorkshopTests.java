package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** World 3: what stands in the town, and the machines of the Iron Giant. */
public final class WorkshopTests implements FabricGameTest {
    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("workshop", path);
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    private static List<String> marks(String build) {
        for (JsonObject b : Content.objects(Content.file("workshop"), "builds"))
            if (Content.str(b, "id", "").equals("workshop:" + build)) return Content.objects(b, "marks").stream().map(m -> Content.str(m, "k", "")).toList();
        return List.of();
    }

    private static long count(String build, String mark) {
        return marks(build).stream().filter(mark::equals).count();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void everyClickAnswers(GameTestHelper t) {
        List<String> missing = new ArrayList<>();
        for (String section : List.of("blocks", "items")) for (var o : Content.objects(Content.file("workshop"), section)) {
            String use = Content.str(o, "use", "");
            if (!use.isEmpty() && !Hooks.USES.containsKey(use)) missing.add(Content.str(o, "id", "") + " wants " + use);
        }
        t.assertTrue(missing.isEmpty(), missing.toString());
        t.succeed();
    }

    /** The plan: a safe town with everything in it, three portals, twelve heaps on the Toy Dump, an altar in the yard. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop")
    public void theTownHasWhatThePlanNames(GameTestHelper t) {
        List<String> missing = Stream.of("spawn", "enchanting", "anvil", "waystation", "npc:worldkeepers:lucky_leo", "portal_place", "portal_place:gate4", "portal_place:gate5", "npc:workshop:spare", "npc:workshop:huff", "npc:workshop:last_but_one", "npc:workshop:halyard", "npc:workshop:margie")
                .filter(m -> count("home", m) != 1).toList();
        t.assertTrue(missing.isEmpty(), "not exactly once in the town: " + missing + ", there are " + marks("home"));
        t.assertTrue(count("toy_dump", "search") == 12, "the Toy Dump has " + count("toy_dump", "search") + " heaps");
        t.assertTrue(count("yard", "altar") == 1 && count("yard", "waystation") == 1, "altar and waystation in the yard");
        t.succeed();
    }

    /** A machine works only in the fight, takes its part, and hits him hard. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "workshop", timeoutTicks = 400)
    public void aMachineKnocksTheGiantDown(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        ServerLevel level = p.serverLevel();
        BlockPos at = t.absolutePos(new BlockPos(1, 2, 1));
        Item hook = BuiltInRegistries.ITEM.get(id("crane_hook"));
        level.setBlock(at, block("gap_hook").defaultBlockState(), 3);
        p.getInventory().add(new ItemStack(hook));
        Hooks.USES.get("workshop:finish").use(p, level, at, ItemStack.EMPTY);
        t.assertTrue(level.getBlockState(at).is(block("gap_hook")) && p.getInventory().countItem(hook) == 1, "nothing happens before the fight");

        WkMob giant = MobSystem.spawn(level, "workshop:nearly", t.absolutePos(new BlockPos(5, 2, 5)));
        t.assertTrue(giant != null, "the giant is there");
        giant.begin(p);
        giant.setTarget(p);
        float before = giant.getHealth();
        Hooks.USES.get("workshop:finish").use(p, level, at, ItemStack.EMPTY);
        t.assertTrue(level.getBlockState(at).is(block("crane_done")) && p.getInventory().countItem(hook) == 0, "the part is in the machine");
        t.succeedWhen(() -> {
            t.assertTrue(giant.getHealth() < before, "he takes damage, he has " + giant.getHealth() + " of " + before);
            giant.discard();
            level.removeBlock(at, false);
            CombatTests.leave(p);
        });
    }
}
