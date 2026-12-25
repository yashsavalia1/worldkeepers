package dev.worldkeepers.test;

import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.gacha.Gacha;
import dev.worldkeepers.economy.gacha.GachaNet;
import dev.worldkeepers.economy.gacha.Pools;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** The capsule machine: fair, never twice the same gear, and it takes exactly what it says. */
public final class GachaTests implements FabricGameTest {
    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        Keeper.of(p).tag().putString("class", "guardian");
        return p;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theChancesAreThoseOfThePlan(GameTestHelper t) {
        int[] n = new int[Gacha.PERCENT.length];
        for (int roll = 0; roll < 100; roll++) n[Gacha.rarity(roll, new int[4])]++;
        t.assertTrue(Arrays.equals(n, Gacha.PERCENT) && Arrays.stream(n).sum() == 100, Arrays.toString(n));
        t.assertTrue(Gacha.rarity(0, new int[]{0, 0, 8, 8}) == 0 && Gacha.rarity(0, new int[]{0, 0, 9, 9}) == 2, "the tenth is not rare");
        t.assertTrue(Gacha.rarity(99, new int[]{0, 0, 9, 9}) == 3 && Gacha.rarity(0, new int[]{0, 0, 3, 39}) == 3, "the fortieth is not legendary");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyBannerOfEveryWorldGivesSomething(GameTestHelper t) {
        ServerPlayer p = player(t);
        List<String> bad = new ArrayList<>();
        Set<String> worlds = Design.section("worlds").keySet();
        for (String ns : worlds) {
            if (!Design.section("gacha").has(ns)) bad.add(ns + " has no machine in the plan");
            else for (int b = 0; b < 3; b++) {
                if (Gacha.price(ns, b) <= 0) bad.add(ns + " " + b + " costs nothing");
                Pools pools = new Pools(p, ns);
                for (int r = 0; r < 3; r++) for (int i = 0; i < 10; i++) {
                    List<ItemStack> out = pools.prize(b, r);
                    if (out.isEmpty() || out.stream().anyMatch(ItemStack::isEmpty)) bad.add(ns + " " + b + " " + r + " is empty");
                }
                List<GachaNet.Big> big = pools.big(b);
                if (big.stream().anyMatch(x -> x.items().isEmpty()) || big.size() < (b == Pools.MATERIAL ? 1 : 3) || b > 0 && big.getFirst().key().equals("crate")) bad.add(ns + " " + b + " big prizes: " + big);
            }
            String lucky = "worldkeepers:" + Content.list(Content.obj(Design.section("coins"), "lucky"), ns).get(0).getAsString().toLowerCase(Locale.ROOT).replace(' ', '_');
            var tent = Content.get("builds", "worldkeepers:gacha_" + ns);
            if (tent == null || Content.objects(tent, "marks").stream().noneMatch(m -> Content.str(m, "k", "").equals("npc:" + lucky)) || Content.get("npcs", lucky) == null) bad.add(ns + " has no tent with " + lucky);
        }
        List<String> missing = Pools.LASTING.values().stream().distinct().filter(i -> !Pools.exists(i)).sorted().toList();
        System.out.println("GACHA things of the plan that are not in the game: " + missing.size() + " " + missing);
        CombatTests.leave(p);
        t.assertTrue(bad.isEmpty(), new LinkedHashSet<>(bad).toString());
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void nothingForGoodComesTwice(GameTestHelper t) {
        ServerPlayer p = player(t);
        Map<String, Integer> times = new TreeMap<>();
        int rare = 0, legendary = 0, other = 0;
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < 1500; i++) {
            List<GachaNet.Big> before = new Pools(p, "firstmark").big(Pools.GEAR);
            GachaNet.Capsule c = Gacha.draw(p, "firstmark", Pools.GEAR);
            rare = c.rarity() >= 2 ? 0 : rare + 1;
            legendary = c.rarity() == 3 ? 0 : legendary + 1;
            if (rare > 9 || legendary > 39) bad.add("too long without: " + rare + " " + legendary);
            if (c.items().isEmpty()) bad.add("a blank");
            if (c.rarity() == 3 && before.size() > 1) {
                // Never picked, so the first one is the big prize.
                boolean hit = ItemStack.isSameItem(c.items().getFirst(), before.getFirst().items().getFirst());
                other = hit ? 0 : other + 1;
                if (other > 1) bad.add("twice not the picked one");
            }
            for (ItemStack s : c.items()) {
                String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
                if (Pools.LASTING.containsValue(id)) times.merge(id, s.getCount() / dev.worldkeepers.combat.Forge.batch(s), Integer::sum);
            }
            // What lies in the bag counts as owned, too, so the list alone has to know it.
            p.getInventory().clearContent();
        }
        times.forEach((id, n) -> {
            if (n > 1) bad.add(id + " came " + n + " times");
        });
        System.out.println("GACHA gear out of 1500 pulls: " + times.keySet());
        t.assertTrue(times.size() > 15 && new Pools(p, "firstmark").big(Pools.GEAR).getFirst().key().equals("crate"), "not everything came: " + times.keySet());
        // The next world goes on with the same count.
        int since = Keeper.of(p).sub(Gacha.KEY).getInt("since23");
        GachaNet.Capsule c = Gacha.draw(p, "museum", Pools.GEAR);
        t.assertTrue(Keeper.of(p).sub(Gacha.KEY).getInt("since23") == (c.rarity() == 3 ? 0 : since + 1), "the count does not go on");
        t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(8)).forEach(net.minecraft.world.entity.Entity::discard);
        CombatTests.leave(p);
        t.assertTrue(bad.isEmpty(), new LinkedHashSet<>(bad).toString());
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void itTakesWhatItSays(GameTestHelper t) {
        ServerPlayer p = player(t);
        long price = Gacha.price("firstmark", 0);
        Gacha.pull(p, 0, 1, "");
        t.assertTrue(!Keeper.of(p).sub(Gacha.KEY).contains("since00") && p.getInventory().isEmpty(), "a pull without a machine");
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 4));
        t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(dev.worldkeepers.Worldkeepers.id("capsule_machine")).defaultBlockState());
        t.assertTrue(Hooks.USES.get("worldkeepers:gacha").use(p, t.getLevel(), at, ItemStack.EMPTY), "the machine does not open");
        var lou = dev.worldkeepers.mob.MobSystem.spawn(t.getLevel(), "worldkeepers:lucky_lou", at.east(2));
        t.assertTrue(lou != null && UseEntityCallback.EVENT.invoker().interact(p, t.getLevel(), InteractionHand.MAIN_HAND, lou, null) == InteractionResult.SUCCESS, "Lucky Lou does not open it");
        lou.discard();
        Marks.give(p, price * 11);
        t.assertTrue(Marks.has(p) == price * 11, "marks: " + Marks.has(p));
        Gacha.pull(p, 0, 10, "");
        t.assertTrue(Marks.has(p) == price, "ten pulls leave " + Marks.has(p));
        Gacha.pull(p, 0, 10, "");
        t.assertTrue(Marks.has(p) == price, "ten pulls without the marks for it");
        Gacha.pull(p, 0, 7, "");
        t.assertTrue(Marks.has(p) == price, "seven pulls");
        Gacha.pull(p, 0, 1, "");
        t.assertTrue(Marks.has(p) == 0 && !p.getInventory().isEmpty(), "one pull leaves " + Marks.has(p));
        CombatTests.leave(p);
        t.succeed();
    }
}
