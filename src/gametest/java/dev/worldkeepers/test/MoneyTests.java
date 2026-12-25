package dev.worldkeepers.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.Shops;
import dev.worldkeepers.story.StorySystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.*;

/** Marks, the Purse, what death costs, and all shops of the plan. */
public final class MoneyTests implements FabricGameTest {
    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(GameType.SURVIVAL);
        Keeper.of(p).tag().remove("money");
        return p;
    }

    private static int bag(ServerPlayer p, String id) {
        return p.getInventory().countItem(Marks.item(id));
    }

    private static int slot(ServerPlayer p, String id) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Marks.item(id))) return i;
        return -1;
    }

    private static void is(GameTestHelper t, Object is, Object should, String what) {
        t.assertTrue(is.equals(should), what + ": " + is + ", not " + should);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "money_purse")   // beside the others, its player would pick up what they drop
    public void purse(GameTestHelper t) {
        ServerPlayer p = player(t);
        Marks.give(p, 10240);
        is(t, List.of(bag(p, Marks.GOLD), bag(p, Marks.SILVER), bag(p, Marks.COPPER)), List.of(1, 2, 40), "without a Purse in the bag");
        t.assertTrue(!Marks.pay(p, 10241) && Marks.has(p) == 10240, "too few, and nothing is taken");
        t.assertTrue(Marks.pay(p, 41) && Marks.has(p) == 10199, "change comes back: " + Marks.has(p));
        p.getInventory().setItem(8, StorySystem.stack(Marks.PURSE));
        t.assertTrue(Accessories.wear(p, "purse", 8) && Accessories.tool(p, "purse").is(Marks.item(Marks.PURSE)), "the Purse has its place");
        t.runAfterDelay(10, () -> {
            is(t, Marks.inPurse(p), 10199L, "all marks go in by themselves");
            is(t, bag(p, Marks.COPPER) + bag(p, Marks.SILVER) + bag(p, Marks.GOLD), 0, "and none stay in the bag");
            Marks.give(p, 1);
            t.assertTrue(Marks.pay(p, 200) && Marks.inPurse(p) == 10000, "paid from the Purse: " + Marks.inPurse(p));
            t.assertTrue(!Marks.takeOut(p, 0, 2) && Marks.takeOut(p, 1, 3), "three silver come out, two gold are not there");
            t.runAfterDelay(10, () -> {
                is(t, List.of(bag(p, Marks.SILVER), Marks.inPurse(p), Marks.has(p)), List.of(3, 9700L, 10000L), "what was taken out stays in the bag");
                ServerPlayer friend = player(t);
                friend.getInventory().add(StorySystem.stack(Marks.PURSE));
                friend.getInventory().add(p.getInventory().removeItem(slot(p, Marks.SILVER), 1));
                Marks.collect(friend, false);
                is(t, Marks.inPurse(friend), 100L, "the Purse of a friend takes it");
                CombatTests.leave(friend);
                Marks.give(p, 100);
                Marks.collect(p, true);
                is(t, Marks.inPurse(p), 10000L, "all back in");
                Accessories.tool(p, "purse", ItemStack.EMPTY);
                is(t, Marks.purse(p), false, "no Purse");
                is(t, Marks.has(p), 10000L, "the marks belong to the player");
                Hooks.signal(p, "won:firstmark/giants_rest");
                Hooks.signal(p, "won:firstmark/giants_rest");
                is(t, Marks.has(p), 10000 + Income.of("firstmark", "boss") + Income.of("firstmark", "boss_again"), "a boss pays, the second time half");
                CombatTests.leave(p);
                t.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "money")
    public void death(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.getInventory().add(StorySystem.stack(Marks.PURSE));
        Marks.give(p, 1001);
        String key = Design.section("worlds").entrySet().stream().flatMap(w -> Content.list(w.getValue().getAsJsonObject(), "items").asList().stream()).map(i -> i.getAsJsonObject())
                .filter(i -> i.get("type").getAsString().equals("key")).map(i -> i.get("id").getAsString()).findFirst().orElseThrow();
        p.getInventory().add(StorySystem.stack(key));
        p.getInventory().add(StorySystem.stack(Marks.COPPER + "*20"));
        p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
        t.assertTrue(p.isDeadOrDying(), "dead");
        is(t, Marks.has(p), 511L, "half of everything, Purse and bag together");
        is(t, bag(p, Marks.PURSE) + bag(p, Marks.COPPER), 0, "nothing for the grave");
        t.assertTrue(Keeper.of(p).tag().getList("kept", 10).toString().contains(Marks.PURSE), "the Purse waits for the player");
        // A grave mod empties the bag before dropAll, so the key has to be gone by now.
        t.assertTrue(Keeper.of(p).tag().getList("kept", 10).toString().contains(key), key + " stays with the player");
        CombatTests.leave(p);

        ServerPlayer q = player(t);
        q.getInventory().setItem(0, StorySystem.stack(Marks.AMULET));
        t.assertTrue(Accessories.wear(q, "amulet", 0), "the amulet has its place");
        Marks.give(q, 500);
        q.hurt(q.damageSources().genericKill(), Float.MAX_VALUE);
        t.assertTrue(q.isDeadOrDying() && Accessories.tool(q, "amulet").is(Marks.item(Marks.AMULET)), "the amulet stays on");
        is(t, bag(q, Marks.SILVER), 0, "nothing for the grave");
        t.assertTrue(Keeper.of(q).tag().getList("kept", 10).toString().contains("count:5"), "with the amulet all is kept: " + Keeper.of(q).tag().getList("kept", 10));
        CombatTests.leave(q);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "money")
    public void shops(GameTestHelper t) {
        is(t, Shops.people().size(), 36, "people");
        Set<String> bad = new TreeSet<>();
        Map<String, String> kinds = new HashMap<>();
        Design.section("worlds").keySet().forEach(ns -> Content.objects(Design.world(ns), "raws").forEach(r -> kinds.put(Content.str(r, "id", ""), Content.str(r, "kind", ""))));
        Map<String, Double> asks = new HashMap<>(), pays = new HashMap<>();
        for (String who : Shops.people()) for (Shops.Offer o : Shops.offers(who)) {
            ResourceLocation item = ResourceLocation.parse(o.item());
            if (!BuiltInRegistries.ITEM.containsKey(item) && FabricLoader.getInstance().isModLoaded(item.getNamespace()) | Design.layer(item.getNamespace()) > 0) bad.add(o.item() + " is no item");
            for (JsonElement no : Content.list(Design.section("coins"), "not_sold")) if (no.getAsString().equals(kinds.get(o.item()))) bad.add(o.item() + " must not be sold");
            asks.merge(o.item(), (double) o.price() / o.n(), Math::min);
            pays.merge(o.item(), (double) o.back() / o.n(), Math::max);
        }
        asks.forEach((i, price) -> {
            if (pays.get(i) >= price) bad.add(i + " is bought for " + price + " and sold for " + pays.get(i));
        });
        for (String who : List.of("firstmark/joan", "last_migration/dob", "sleeping_kingdom/barnaby", "bone_orchard/teasel", "borrowed_moon/corr", "seventh_expedition/olga", "false_heaven/tuck", "empty_throne/bess"))
            if (Shops.offers(who).stream().noneMatch(o -> o.item().equals("minecraft:sugar_cane"))) bad.add(who + " has no Sugar Cane");
        t.assertTrue(bad.isEmpty(), "shops: " + bad);

        ServerPlayer p = player(t);
        Shops.Offer coal = Shops.offers("firstmark/marta").get(2);
        is(t, coal.item(), "minecraft:coal", "the third thing of Marta");
        is(t, Shops.buy(p, 2, 1), 0, "no shop is open");
        t.assertTrue(Shops.open(p, "firstmark/marta") && !Shops.open(p, "firstmark/nobody"), "Marta sells, nobody does not");
        is(t, Shops.buy(p, 2, 1), 0, "without marks");
        Marks.give(p, 1000);
        is(t, List.of(Shops.buy(p, 2, 1), Shops.buy(p, 2, 64), Shops.buy(p, 2, 1)), List.of(1, 32, 1), "a portion, a stack, and no limit a day");
        is(t, p.getInventory().countItem(Marks.item("minecraft:coal")), 34 * coal.n(), "coal in the bag");
        is(t, Marks.has(p), 1000 - 34 * coal.price(), "paid");
        is(t, (long) Shops.buy(p, 2, 64) + Shops.buy(p, 2, 64) + Shops.buy(p, 2, 64) + Shops.buy(p, 2, 64), 1000 / coal.price() - 34, "as many as one can pay for");
        Marks.give(p, 1000);
        long before = Marks.has(p), spends = Shops.purse(p, "firstmark/marta");
                int sold = Shops.sell(p, 2, 1000);
        is(t, (long) sold, spends / coal.back(), "Marta spends a fixed sum");
        is(t, Marks.has(p), before + sold * coal.back(), "and pays it");
        is(t, Shops.sell(p, 2, 1), 0, "no more today");
        t.assertTrue(Shops.open(p, "events:nutt"), "sellers outside the plan stay");
        before = Marks.has(p);
        is(t, List.of(Shops.trade(p, 0, 1), before - Marks.has(p)), List.of(1, 2L), "and take marks");
        t.assertTrue(Shops.open(p, "firstmark/tolly") && Shops.trade(p, 0, 1) == 0, "Tolly trades, but not for nothing");
        p.getInventory().add(StorySystem.stack("firstmark:black_feather*3"));
        p.getInventory().add(StorySystem.stack("firstmark:tallow*2"));
        is(t, List.of(Shops.trade(p, 0, 1), Shops.trade(p, 0, 1), Shops.open(p, "firstmark/tolly")), List.of(1, 0, false), "and only once");
        Shops.open(p, "firstmark/marta");
        CompoundTag money = Keeper.of(p).sub("money");
        money.putLong("day", money.getLong("day") - 1);
        is(t, List.of(Shops.buy(p, 2, 1), Shops.sell(p, 2, 1)), List.of(1, 1), "a new day");
        CombatTests.leave(p);
        List<Long> foe = List.of(3L, 6L, 12L, 24L, 48L, 96L, 192L), pull = List.of(10L, 20L, 40L, 80L, 160L, 320L, 640L);
        for (String ns : Design.section("worlds").keySet()) is(t, List.of(Income.of(ns, "enemy"), dev.worldkeepers.economy.gacha.Gacha.price(ns, 0)), List.of(foe.get((int) Design.layer(ns) - 1), pull.get((int) Design.layer(ns) - 1)), ns + ": an enemy and a pull");
        t.succeed();
    }
}
