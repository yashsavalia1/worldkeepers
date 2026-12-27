package dev.worldkeepers.test;

import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.gacha.Gacha;
import dev.worldkeepers.economy.gacha.GachaNet;
import dev.worldkeepers.economy.gacha.Pools;
import dev.worldkeepers.economy.gacha.Reveal;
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
        for (int b = 0; b < Gacha.PERCENT.length; b++) {
            int[] n = new int[4];
            for (int roll = 0; roll < 100; roll++) n[Gacha.rarity(b, roll, new int[4], i -> true)]++;
            t.assertTrue(Arrays.equals(n, Gacha.PERCENT[b]) && Arrays.stream(n).sum() == 100, b + ": " + Arrays.toString(n));
        }
        t.assertTrue(Gacha.rarity(0, 0, new int[]{0, 0, 8, 8}, i -> true) == 0 && Gacha.rarity(0, 0, new int[]{0, 0, 9, 9}, i -> true) == 2, "the tenth is not rare");
        t.assertTrue(Gacha.rarity(0, 99, new int[]{0, 0, 9, 9}, i -> true) == 3 && Gacha.rarity(0, 0, new int[]{0, 0, 3, 39}, i -> true) == 3, "the fortieth is not legendary");
        int w = Pools.WEAPON, rare = Gacha.SURE[w][1], epic = Gacha.SURE[w][2];
        t.assertTrue(Gacha.rarity(w, 0, new int[]{0, rare - 1, 0, 0}, i -> true) == 1 && Gacha.rarity(w, 0, new int[]{0, rare - 1, epic - 1, 99}, i -> true) == 2, "no weapon for sure");
        t.assertTrue(Gacha.rarity(w, 99, new int[4], i -> i < 3) == 2 && Gacha.rarity(w, 99, new int[4], i -> i == 0) == 0 && Gacha.rarity(w, 0, new int[]{0, 99, 99, 99}, i -> i == 0) == 0, "a rarity with nothing left");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyBannerOfEveryWorldGivesSomething(GameTestHelper t) {
        ServerPlayer p = player(t);
        List<String> bad = new ArrayList<>();
        Set<String> worlds = Design.section("worlds").keySet();
        for (String ns : worlds) {
            if (!Design.section("gacha").has(ns)) bad.add(ns + " has no machine in the plan");
            else for (int b = 0; b < 4; b++) {
                if (Gacha.price(ns, b) <= 0) bad.add(ns + " " + b + " costs nothing");
                Pools pools = new Pools(p, ns);
                for (int r = 0; r < 3; r++) for (int i = 0; i < 10; i++) {
                    List<ItemStack> out = pools.prize(b, r);
                    if (out.isEmpty() || out.stream().anyMatch(ItemStack::isEmpty)) bad.add(ns + " " + b + " " + r + " is empty");
                }
                List<GachaNet.Big> big = pools.big(b);
                if (big.stream().anyMatch(x -> x.items().isEmpty()) || big.size() < (b == Pools.MATERIAL || b == Pools.WEAPON ? 1 : b == Pools.GEAR ? 2 : 3) || b > 0 && big.getFirst().key().equals("crate")) bad.add(ns + " " + b + " big prizes: " + big);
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
        t.assertTrue(times.size() > 10 && new Pools(p, "firstmark").big(Pools.GEAR).getFirst().key().equals("crate"), "not everything came: " + times.keySet());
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

    /** Special weapons: only those of the own class, never one twice in a world, and an old one gets stronger where it lies. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void theWeaponBannerIsForOnesOwnClass(GameTestHelper t) {
        ServerPlayer p = player(t);
        List<String> bad = new ArrayList<>();
        Map<String, Integer> times = new TreeMap<>();
        for (String ns : List.of("firstmark", "museum")) {
            times.clear();
            for (int i = 0; i < 250; i++) {
                GachaNet.Capsule c = Gacha.draw(p, ns, Pools.WEAPON);
                if (c.items().isEmpty()) bad.add("a blank");
                if (c.rarity() == 0) continue;
                String id = BuiltInRegistries.ITEM.getKey(c.items().getFirst().getItem()).toString();
                Extras.Extra x = Extras.ALL.get(id);
                if (x == null || !x.clazz().equalsIgnoreCase("guardian") || Design.layer(x.world()) > Design.layer(ns) || x.rank() + 1 != c.rarity()) bad.add(ns + " gave " + id + " as " + c.rarity());
                times.merge(id, 1, Integer::sum);
            }
            long all = Extras.ALL.values().stream().filter(x -> x.clazz().equalsIgnoreCase("guardian") && Design.layer(x.world()) <= Design.layer(ns)).count();
            if (times.size() != all || times.values().stream().anyMatch(n -> n > 1)) bad.add(ns + " has " + all + ": " + times);
            if (!new Pools(p, ns).big(Pools.WEAPON).isEmpty()) bad.add(ns + " still has something");
            p.getInventory().clearContent();
        }
        // Whoever has one in the ender chest or the backpack finds it there, stronger. No second one.
        ServerPlayer q = player(t);
        Extras.Extra old = Extras.ALL.values().stream().filter(x -> x.clazz().equalsIgnoreCase("guardian") && x.world().equals("firstmark")).findFirst().orElseThrow();
        ItemStack mine = new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(old.id())));
        q.getEnderChestInventory().setItem(5, mine);
        Keeper.of(q).sub(Gacha.KEY).putString("pick_museum3", old.id());
        for (int i = 0; i < 400 && !new Pools(q, "museum").big(Pools.WEAPON).isEmpty(); i++) Gacha.draw(q, "museum", Pools.WEAPON);
        int now = q.getEnderChestInventory().getItem(5).getOrDefault(CombatSystem.FORGED, 0);
        if (now != Design.layer("museum")) bad.add("the one in the ender chest is as strong as " + now);
        if (q.getInventory().hasAnyMatching(s -> s.is(mine.getItem()))) bad.add("a second one");
        boolean packs = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("travelersbackpack");
        System.out.println("GACHA backpack looked at: " + packs);
        if (packs) bad.addAll(Packed.look(player(t), old));
        // Free pulls go first, one by one and as a part of ten.
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 4));
        t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(dev.worldkeepers.Worldkeepers.id("capsule_machine")).defaultBlockState());
        Gacha.open(q, at);
        long price = Gacha.price("firstmark", Pools.WEAPON), before = Marks.has(q);
        Marks.give(q, price * 8);
        Gacha.free(q, 3, "");
        Gacha.pull(q, Pools.MATERIAL, 1, "");
        if (Marks.has(q) != before + price * 7) bad.add("a free pull on another banner");
        Gacha.pull(q, Pools.WEAPON, 1, "");
        if (Marks.has(q) != before + price * 7 || Keeper.of(q).sub(Gacha.KEY).getInt("free") != 2) bad.add("the free pull costs something");
        Gacha.pull(q, Pools.WEAPON, 10, "");
        if (Keeper.of(q).sub(Gacha.KEY).getInt("free") != 2) bad.add("ten without the marks for eight");
        Marks.give(q, price);
        Gacha.pull(q, Pools.WEAPON, 10, "");
        if (Marks.has(q) != before || Keeper.of(q).sub(Gacha.KEY).getInt("free") != 0) bad.add("ten with two free ones leave " + (Marks.has(q) - before));
        t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, q.getBoundingBox().inflate(8)).forEach(net.minecraft.world.entity.Entity::discard);
        CombatTests.leave(p);
        CombatTests.leave(q);
        t.assertTrue(bad.isEmpty(), new LinkedHashSet<>(bad).toString());
        t.succeed();
    }

    /** What the client shows and the server announces run by the same clock. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theShowIsNeitherShortNorLong(GameTestHelper t) {
        for (int l = 0; l <= 4; l++) {
            int one = Reveal.end(List.of(l)), ten = Reveal.end(List.of(0, 0, 0, 0, 0, 1, 1, 1, Math.min(l, 2), l));
            t.assertTrue(one >= 50 && one <= 120 && ten > one && ten <= 220, l + ": " + one + " and " + ten + " ticks");
        }
        t.succeed();
    }

    /** Apart, because its classes are only there with the mod. */
    private static final class Packed {
        /** One in a backpack gets stronger in its place, and everything around it stays as it was. */
        static List<String> look(ServerPlayer p, Extras.Extra old) {
            List<String> bad = new ArrayList<>();
            var part = com.tiviacz.travelersbackpack.init.ModDataComponents.BACKPACK_CONTAINER;
            ItemStack pack = new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("travelersbackpack:standard")));
            List<ItemStack> in = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
            in.set(0, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 33));
            in.set(4, new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(old.id()))));
            in.set(26, new ItemStack(net.minecraft.world.item.Items.BREAD, 7));
            pack.set(part, com.tiviacz.travelersbackpack.components.BackpackContainerContents.fromItems(27, in));
            p.getInventory().setItem(9, pack);
            Keeper.of(p).sub(Gacha.KEY).putString("pick_museum3", old.id());
            for (int i = 0; i < 400 && !new Pools(p, "museum").big(Pools.WEAPON).isEmpty(); i++) Gacha.draw(p, "museum", Pools.WEAPON);
            var now = p.getInventory().getItem(9).get(part);
            if (now == null || now.getItems().size() != 27) bad.add("the backpack changed its size");
            else for (int i = 0; i < 27; i++) {
                ItemStack s = now.getItems().get(i);
                if (i == 4 ? !s.is(in.get(4).getItem()) || s.getOrDefault(CombatSystem.FORGED, 0) != Design.layer("museum") : !ItemStack.matches(s, in.get(i))) bad.add("slot " + i + " of the backpack holds " + s);
            }
            CombatTests.leave(p);
            return bad;
        }
    }
}
