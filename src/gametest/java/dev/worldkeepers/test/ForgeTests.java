package dev.worldkeepers.test;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.mob.Human;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

/** Beat a boss for the first or the tenth time, take what it drops, make any weapon of its family. */
public final class ForgeTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "forgeall", timeoutTicks = 200)
    public void oneWinPaysForAnyWeapon(GameTestHelper t) {
        var server = t.getLevel().getServer();
        for (String ns : Content.namespaces()) if (Content.world(ns).size() > 0) Facts.set(server, ns + ":resolution", "keep");
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        List<String> bad = new ArrayList<>();
        int bosses = 0, made = 0;
        for (String ns : Content.namespaces()) {
            // Firstmark's family is the plain one.
            Family fam = ns.equals("firstmark") ? CombatSystem.FAMILIES.get("worldkeepers:keeper") : CombatSystem.FAMILIES.values().stream().filter(f -> f.id.startsWith(ns + ":") && !(f instanceof Relic) && f.json.has("boss") && !f.json.get("boss").isJsonNull()).findFirst().orElse(null);
            if (fam == null) continue;
            for (Type type : new Type[]{Type.SCYTHE, Type.GAUNTLETS, Type.FLAIL, Type.CANNON}) if (CombatSystem.WEAPONS.values().stream().noneMatch(w -> w.family == fam && w.type == type)) bad.add(fam.id + " has no " + type.id());
            for (var m : Content.objects(Content.file(ns), "mobs")) {
                if (!Content.str(m, "kind", "").equals("boss")) continue;
                bosses++;
                String id = Content.str(m, "id", "");
                for (Weapon w : CombatSystem.WEAPONS.values()) {
                    if (w.family != fam) continue;
                    // The first win, and the poorest later one: what is sure to drop, and as little of it as there can be.
                    for (String win : new String[]{"first", "drops"}) {
                        p.getInventory().clearContent();
                        for (var e : Content.list(m, win)) if (win.equals("first") || e.getAsJsonArray().get(3).getAsDouble() >= 1) p.getInventory().add(new ItemStack(item(e.getAsJsonArray().get(0).getAsString()), e.getAsJsonArray().get(1).getAsInt()));
                        Probe.learn(p);
                        if (Probe.make(p, "w:" + BuiltInRegistries.ITEM.getKey(w)) && p.getInventory().countItem(w) == 1) made++;
                        else bad.add(id + " (" + win + ") does not pay for " + w.name);
                    }
                }
            }
        }
        for (String ns : Content.namespaces()) if (Content.world(ns).size() > 0) Facts.set(server, ns + ":resolution", Facts.UNKNOWN);
        CombatTests.leave(p);
        System.out.println("FORGE " + bosses + " bosses, " + made + " weapons made, bad " + bad);
        t.assertTrue(bad.isEmpty() && bosses > 25, bad.toString());
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theOffHandCounts(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_INGOT, 3));
        p.getInventory().add(new ItemStack(Items.IRON_INGOT, 2));
        p.getInventory().add(new ItemStack(Items.STICK, 2));
        t.assertTrue(Probe.make(p, "w:worldkeepers:keeper_sword"), "metal in the off hand does not count");
        t.assertTrue(p.getInventory().countItem(Items.IRON_INGOT) == 1 && p.getInventory().countItem(Items.STICK) == 0, "paid wrongly");
        // A relic one still holds is not lost.
        String id = "worldkeepers:makers_mark";
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(item(id)));
        Probe.look(p);
        t.assertTrue(Probe.option(p, "w:" + id) == null, "made a second time");
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        t.assertTrue(Probe.option(p, "w:" + id) != null, "a lost one cannot be made again");
        CombatTests.leave(p);
        t.succeed();
    }

    /** Until the second boss of an act is beaten nobody has its armour. Bosses hit as for the old one then, and keep their health. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void bossesWaitForTheArmourOfTheirAct(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        String[] first = {"buried_sun:molten_behemoth", "bone_orchard:sexton", "false_heaven:bellkeeper", "empty_throne:first_draft"};
        for (int act = 1; act <= 4; act++) {
            String id = first[act - 1];
            double[] none = Human.strength(p, id, act, 0), one = Human.strength(p, id, act, 1), two = Human.strength(p, id, act, 2);
            int tier = Balance.tier(act);
            t.assertTrue(none[0] == two[0] && one[0] == two[0], id + " has " + none[0] + " health and " + two[0] + " later");
            double hurt = none[1] * Armour.taken(Armour.Weight.MEDIUM, tier - 1, true), later = two[1] * Armour.taken(Armour.Weight.MEDIUM, tier, true);
            t.assertTrue(Math.abs(hurt - later) < .01 * later && one[1] == none[1], id + " hurts " + hurt + " and " + later + " later");
        }
        CombatTests.leave(p);
        t.succeed();
    }

    /** Nobody meets the first boss of a world with the weapon of the act before: until then the main quests have paid for one of its own. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void aWeaponBeforeTheFirstBoss(GameTestHelper t) {
        StringBuilder poor = new StringBuilder();
        int worlds = 0;
        for (String ns : Content.namespaces()) {
            int act = Content.integer(Content.world(ns), "act", -1);
            if (act < 1 || act > 4) continue;
            Map<String, Integer> paid = new HashMap<>();
            boolean met = false;
            for (var q : Content.objects(Content.file(ns), "quests")) {
                if (met || !Content.str(q, "cat", "").equals("main")) continue;
                for (var step : Content.objects(q, "steps")) {
                    met |= Content.str(step, "goal", "").startsWith("boss:");
                    if (met) break;
                    Content.strings(step, "done").forEach(x -> count(paid, x.startsWith("give:") ? x.substring(5) : ""));
                }
                if (!met) Content.strings(q, "reward").forEach(x -> count(paid, x));
            }
            Family f = CombatSystem.FAMILIES.values().stream().filter(x -> !(x instanceof Relic) && x.id.startsWith(ns + ":")).findFirst().orElse(null);
            if (f == null || !met) continue;
            worlds++;
            Map.of("boss", 2, "puzzle", 1, "metal", 8).forEach((key, need) -> {
                int has = paid.getOrDefault(Content.str(f.json, key, ""), 0);
                if (has < need) poor.append(ns).append(": ").append(has).append(" of ").append(need).append(' ').append(Content.str(f.json, key, "")).append(", ");
            });
        }
        t.assertTrue(poor.isEmpty() && worlds == 8, worlds + " worlds, " + poor);
        t.succeed();
    }

    private static void count(Map<String, Integer> paid, String gift) {
        String[] of = gift.split("\\*(?=\\d+$)");
        paid.merge(of[0], of.length < 2 ? 1 : Integer.parseInt(of[1]), Integer::sum);
    }

    /** No weapon useless, none twice as good as the rest. Takes minutes, so only when asked for: WK_BENCH=1 python3 check test Forge */
    @GameTest(template = EMPTY_STRUCTURE, batch = "balance", timeoutTicks = 400000)
    public void balance(GameTestHelper t) {
        if (System.getenv("WK_BENCH") == null) {
            t.succeed();
            return;
        }
        ServerPlayer p = CombatTests.player(t);
        Bench.start(t, p, Bench.all(), all -> {
            CombatTests.leave(p);
            // The better way to play it, on one and on a crowd.
            Map<String, Double> best = new TreeMap<>();
            for (Bench.Result r : all) if (r.run().quirks().isEmpty()) best.merge(r.run().id(), r.one() + r.all() / 3, Math::max);
            double usual = best.values().stream().sorted().skip(best.size() / 2).findFirst().orElse(1d);
            StringBuilder bad = new StringBuilder();
            best.forEach((id, v) -> {
                if (v < usual / 2 || v > usual * 2) bad.append(id).append(' ').append(Math.round(v / usual * 100)).append(" %, ");
            });
            System.out.println("BALANCE usual " + usual + ", outside: " + bad);
            t.runAfterDelay(1, () -> {
                t.assertTrue(bad.isEmpty(), bad.toString());
                t.succeed();
            });
        });
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }
}
