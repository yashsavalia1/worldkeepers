package dev.worldkeepers.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** The sets from the first piece to level 5. */
public final class ForgeTests implements FabricGameTest {
    /** The plan and the game name the same things, and every recipe of a weapon is a recipe of the game. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyPieceOfThePlan(GameTestHelper t) {
        List<String> wrong = new ArrayList<>();
        int weapons = 0;
        for (String ns : Design.section("worlds").keySet()) {
            for (JsonElement row : Content.list(Design.section("weapons"), ns)) {
                String kind = row.getAsJsonArray().get(0).getAsString(), id = Content.str(row.getAsJsonArray().get(2).getAsJsonObject(), "out", "");
                Weapon w = CombatSystem.WEAPONS.get(id);
                if (w == null || !w.type.id().equals(kind)) wrong.add(id + " is no " + kind);
                else weapons++;
                if (Forge.parts(id).isEmpty()) wrong.add(id + " is made of nothing");
                if (t.getLevel().getRecipeManager().getRecipes().stream().noneMatch(r -> r.value().getResultItem(t.getLevel().registryAccess()).is(item(id)))) wrong.add(id + " has no recipe");
            }
            for (String part : List.of("helmet", "chest", "legs", "boots")) if (!Armour.ALL.containsKey(ns + ":set_" + part)) wrong.add(ns + " has no " + part);
            for (String track : List.of("weapon", "armor")) for (int level = 1; level <= 5; level++) {
                if (Sets.gives(ns, track, level).isEmpty()) wrong.add(ns + " " + track + " " + level + " gives nothing");
                if (level > 1 && !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(Sets.needs(ns, track, level)))) wrong.add("no item " + Sets.needs(ns, track, level));
            }
        }
        System.out.println("SETS " + weapons + " weapons, wrong " + wrong);
        t.assertTrue(wrong.isEmpty() && weapons == 165, weapons + " weapons, " + wrong);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "forge")
    public void fromTheFirstPieceToLevelFive(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        List<String> heard = new ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p && id.startsWith("set:")) heard.add(id);
        });
        for (String ns : Design.section("worlds").keySet()) for (String track : List.of("weapon", "armor")) {
            String key = "set:" + ns + ":" + track;
            p.getInventory().clearContent();
            heard.clear();
            t.assertTrue(Sets.level(p, ns, track) == 0 && Probe.job(p, key) == null, key + " is there before the first piece");
            Item piece = item(ns + (track.equals("weapon") ? ":set_weapon" : ":set_chest"));
            p.getInventory().add(new ItemStack(piece));
            Probe.look(p);
            t.assertTrue(Sets.level(p, ns, track) == 1 && heard.equals(List.of(key + ":1")), key + " did not begin: " + heard);
            ItemStack mine = p.getInventory().items.stream().filter(x -> x.is(piece)).findFirst().orElseThrow();
            float first = CombatSystem.damage(mine);
            for (int level = 2; level <= 5; level++) {
                // The later ones first: they must be refused.
                for (int wrong = 5; wrong > level; wrong--) p.getInventory().add(new ItemStack(item(Sets.needs(ns, track, wrong))));
                t.assertFalse(Probe.make(p, key), key + " skips to a later level than " + level);
                Item up = item(Sets.needs(ns, track, level));
                p.getInventory().add(new ItemStack(up, 2));
                t.assertTrue(Probe.make(p, key), key + " does not take " + up);
                t.assertTrue(Sets.level(p, ns, track) == level && p.getInventory().countItem(up) == 1, key + " level " + Sets.level(p, ns, track) + ", left " + p.getInventory().countItem(up));
                t.assertTrue(mine.getHoverName().getString().endsWith("Level " + level) && heard.contains(key + ":" + level), "the name is " + mine.getHoverName().getString());
                p.getInventory().clearOrCountMatchingItems(x -> !x.is(piece), -1, p.inventoryMenu.getCraftSlots());
            }
            t.assertFalse(Probe.make(p, key), key + " goes over 5");
            t.assertTrue(!track.equals("weapon") || Math.abs(CombatSystem.damage(mine) / first - 1.6) < .01, key + " is " + CombatSystem.damage(mine) / first + " times as strong");
            // Another piece of the same set is as good at once.
            Item other = item(ns + (track.equals("weapon") ? ":set_bow" : ":set_boots"));
            p.getInventory().add(new ItemStack(other));
            Probe.look(p);
            t.assertTrue(p.getInventory().items.stream().anyMatch(x -> x.is(other) && Sets.level(x) == 5), "a second piece of " + key + " starts anew");
        }
        CombatTests.leave(p);
        t.succeed();
    }

    /** Home is a third more, and only home. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "forge")
    public void strongerAtHome(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        t.assertTrue(Worldkeepers.ns(p.level()).equals("firstmark"), "the test stands in " + Worldkeepers.ns(p.level()));
        ItemStack here = new ItemStack(item("firstmark:set_weapon")), away = new ItemStack(item("museum:set_weapon"));
        p.getInventory().setItem(0, here);
        p.getInventory().setItem(1, away);
        Probe.look(p);
        t.assertTrue(Math.abs(CombatSystem.damage(p.getInventory().getItem(0)) - 6 * 1.3) < .01 && CombatSystem.damage(p.getInventory().getItem(1)) == 9, "home " + CombatSystem.damage(p.getInventory().getItem(0)) + ", away " + CombatSystem.damage(p.getInventory().getItem(1)));
        CombatTests.leave(p);
        t.succeed();
    }

    /** Steel: every fifth hit is a strong one, from level 4 on every fourth. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "forge")
    public void steelStrikes(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        for (int level : new int[]{1, 4}) {
            ItemStack s = new ItemStack(item("firstmark:set_weapon"));
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            Probe.level(p, "firstmark", "weapon", level);
            var z = Probe.zombie(t, p, 1.8);
            StringBuilder hits = new StringBuilder();
            for (int i = 0; i < 20; i++) hits.append(Probe.blow(p, s, z, false) > 12 ? 'X' : '.');
            z.discard();
            int every = level == 1 ? 5 : 4;
            t.assertTrue(hits.chars().filter(c -> c == 'X').count() == 20 / every && hits.indexOf("X") >= 0 && hits.indexOf("X", hits.indexOf("X") + 1) - hits.indexOf("X") == every, "level " + level + ": " + hits);
        }
        CombatTests.leave(p);
        t.succeed();
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }
}
