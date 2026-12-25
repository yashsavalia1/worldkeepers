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
            t.assertTrue(Sets.level(p, ns, track) == 0, key + " is there before the first piece");
            List<Item> pieces = track.equals("weapon") ? List.of(item(ns + ":set_weapon")) : List.of(item(ns + ":set_helmet"), item(ns + ":set_chest"), item(ns + ":set_legs"), item(ns + ":set_boots"));
            pieces.forEach(i -> p.getInventory().add(new ItemStack(i)));
            Probe.look(p);
            t.assertTrue(Sets.level(p, ns, track) == 1 && heard.equals(List.of(key + ":1")), key + " did not begin: " + heard);
            float first = CombatSystem.damage(p.getInventory().getItem(0));
            for (int level = 2; level <= 5; level++) {
                // The later ones first: they must be refused.
                for (int wrong = 5; wrong > level; wrong--) {
                    p.getInventory().setItem(20, new ItemStack(item(Sets.needs(ns, track, wrong)), 4));
                    t.assertTrue(Probe.make(p, Sets.needs(ns, track, wrong)) == 0, key + " skips to a later level than " + level);
                }
                Item up = item(Sets.needs(ns, track, level));
                t.assertTrue(Forge.batch(new ItemStack(up)) == pieces.size(), "one craft makes " + Forge.batch(new ItemStack(up)) + " " + up);
                // All but one: the armor as a whole is not there yet, and the piece that was left out stays as it is.
                p.getInventory().setItem(20, new ItemStack(up, pieces.size()));
                ItemStack out = p.getInventory().removeItemNoUpdate(0);
                t.assertTrue(Probe.make(p, Sets.needs(ns, track, level)) == pieces.size() - 1 && Sets.level(p, ns, track) == level - 1 && Sets.level(out) == level - 1, key + " level " + Sets.level(p, ns, track) + " without the first piece");
                p.getInventory().setItem(0, out);
                Probe.look(p);
                t.assertTrue(Sets.level(p.getInventory().getItem(0)) == level - 1, "a piece got better in the bag by itself");
                t.assertTrue(Probe.make(p, Sets.needs(ns, track, level)) == 1 && Sets.level(p, ns, track) == level && p.getInventory().countItem(up) == 0, key + " level " + Sets.level(p, ns, track) + ", left " + p.getInventory().countItem(up));
                t.assertTrue(p.getInventory().getItem(0).getHoverName().getString().endsWith("Level " + level) && heard.contains(key + ":" + level), "the name is " + p.getInventory().getItem(0).getHoverName().getString());
            }
            p.getInventory().setItem(20, new ItemStack(item(Sets.needs(ns, track, 5))));
            t.assertTrue(Probe.make(p, Sets.needs(ns, track, 5)) == 0, key + " goes over 5");
            t.assertTrue(!track.equals("weapon") || Math.abs(CombatSystem.damage(p.getInventory().getItem(0)) / first - 1.6) < .01, key + " is " + CombatSystem.damage(p.getInventory().getItem(0)) / first + " times as strong");
        }
        // What somebody else made keeps its level in any hand.
        p.getInventory().clearContent();
        ItemStack theirs = new ItemStack(item("museum:set_bow"));
        theirs.set(CombatSystem.LEVEL, 3);
        p.getInventory().setItem(3, theirs);
        Probe.look(p);
        t.assertTrue(Sets.level(p.getInventory().getItem(3)) == 3, "a shared bow is level " + Sets.level(p.getInventory().getItem(3)));
        CombatTests.leave(p);
        t.succeed();
    }

    /** Every upgrade of every world, taken out in every way a player can, reaches the quests that ask for it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "forge", timeoutTicks = 400)
    public void everyWayOutCounts(GameTestHelper t) {
        var at = t.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("worldkeepers:forge")).defaultBlockState());
        List<String> wrong = new ArrayList<>();
        int[] n = {0, 0};
        Object[][] ways = {{"click", 0, net.minecraft.world.inventory.ClickType.PICKUP}, {"right-click", 1, net.minecraft.world.inventory.ClickType.PICKUP}, {"Shift-click", 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE},
                {"number key", 4, net.minecraft.world.inventory.ClickType.SWAP}, {"offhand key", 40, net.minecraft.world.inventory.ClickType.SWAP}, {"Q", 0, net.minecraft.world.inventory.ClickType.THROW}};
        for (int w = 0; w < ways.length; w++) {
            Object[] way = ways[w];
            t.runAfterDelay(1 + w * 5L, () -> {
                ServerPlayer p = CombatTests.player(t);
                p.getAbilities().instabuild = false;
                p.moveTo(at.getX() + .5, at.getY(), at.getZ() + 1.8);
                java.util.function.BiFunction<ItemStack, String, ItemStack> forge = (thing, up) -> {
                    p.getInventory().clearContent();
                    p.gameMode.useItemOn(p, t.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.UP, at, false));
                    var menu = p.containerMenu;
                    menu.getSlot(0).set(thing);
                    menu.getSlot(1).set(new ItemStack(item(up)));
                    ItemStack out = menu.getSlot(2).getItem().copy();
                    if (out.isEmpty()) wrong.add(up + " makes nothing of " + thing);
                    menu.clicked(2, (int) way[1], (net.minecraft.world.inventory.ClickType) way[2], p);
                    if (menu.getSlot(2).hasItem()) wrong.add(up + " is still there after " + way[0]);
                    p.closeContainer();
                    n[0]++;
                    return out;
                };
                ItemStack pick = new ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE);
                for (String ns : Design.section("worlds").keySet()) {
                    for (String track : List.of("weapon", "armor")) {
                        List<ItemStack> have = new ArrayList<>();
                        for (String piece : track.equals("weapon") ? List.of("weapon") : List.of("helmet", "chest", "legs", "boots")) have.add(new ItemStack(item(ns + ":set_" + piece)));
                        p.getInventory().clearContent();
                        have.forEach(s -> p.getInventory().add(s.copy()));
                        Probe.look(p);
                        for (int level = 2; level <= 5; level++) {
                            String up = Sets.needs(ns, track, level);
                            have.replaceAll(s -> forge.apply(s, up));
                            check(p, track + ":" + ns, level, (String) way[0], wrong, n);
                        }
                    }
                    for (int step = 1; step <= 3; step++) {
                        String kit = ns + ":tools_kit_" + step;
                        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(kit))) wrong.add("no " + kit);
                        pick = forge.apply(pick, kit);
                        check(p, "tools:" + ns, step, (String) way[0], wrong, n);
                    }
                }
                CombatTests.leave(p);
            });
        }
        t.runAfterDelay(60, () -> {
            System.out.println("FORGE " + n[0] + " taken out, " + n[1] + " counts looked at, wrong " + wrong.size() + " " + wrong.stream().limit(40).toList());
            t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(12)).forEach(net.minecraft.world.entity.Entity::discard);
            t.assertTrue(wrong.isEmpty() && n[0] > 1000, wrong.size() + " wrong: " + wrong.stream().limit(12).toList());
            t.succeed();
        });
    }

    /** A quest that asks for less than this level has it now, and one that asks for more does not. */
    private static void check(ServerPlayer p, String key, int level, String way, List<String> wrong, int[] n) {
        n[1]++;
        int seen = dev.worldkeepers.story.Talker.seen(p, key);
        if (seen != level) wrong.add(key + " is " + level + " but counts as " + seen + " after " + way);
    }

    /** The way a player takes it: a click on the block, both things in by Shift-click, the result out by Shift-click. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "forge")
    public void aClickOnTheForge(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = false;
        p.getInventory().clearContent();
        var at = t.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
        t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("worldkeepers:forge")).defaultBlockState());
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + 1.8);
        for (String[] pair : new String[][]{{"firstmark:set_staff", "firstmark:weapon_up_2"}, {"firstmark:set_chest", "firstmark:armor_up_2"}, {"minecraft:stone_pickaxe", "firstmark:tools_kit_1"}}) {
            p.getInventory().clearContent();
            p.getInventory().setItem(9, new ItemStack(item(pair[0])));
            p.getInventory().setItem(10, new ItemStack(item(pair[1]), 2));
            p.gameMode.useItemOn(p, t.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.UP, at, false));
            t.assertTrue(p.containerMenu instanceof ForgeMenu, "the forge does not open: " + p.containerMenu);
            var menu = p.containerMenu;
            t.assertTrue(menu.stillValid(p), "the menu closes at once");
            for (int slot : new int[]{ForgeMenu.BAG, ForgeMenu.BAG + 1}) menu.clicked(slot, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, p);
            t.assertTrue(menu.getSlot(0).hasItem() && menu.getSlot(1).getItem().getCount() == 2 && menu.getSlot(2).hasItem(), pair[0] + ": " + menu.getSlot(0).getItem() + " " + menu.getSlot(1).getItem() + " " + menu.getSlot(2).getItem());
            ItemStack better = menu.getSlot(2).getItem().copy();
            menu.clicked(2, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, p);
            t.assertTrue(!menu.getSlot(0).hasItem() && !menu.getSlot(2).hasItem() && menu.getSlot(1).getItem().getCount() == 1 && p.getInventory().items.stream().anyMatch(s -> ItemStack.isSameItemSameComponents(s, better)), pair[0] + " did not come out");
            p.closeContainer();
            t.assertTrue(p.getInventory().countItem(item(pair[1])) == 1, "closing does not give back what lies in it");
        }
        var sets = Keeper.of(p).tag().getCompound("sets");
        t.assertTrue(sets.getInt("firstmark:weapon") == 2 && sets.getInt("firstmark:chest") == 2 && Keeper.of(p).tag().getCompound("tools").getBoolean("firstmark:1"), "a Shift-click does not count: " + sets);
        // The first 0.4.3 did not count them, so what is carried at the next login does.
        p.getInventory().clearContent();
        String[] four = {"boots", "legs", "chest", "helmet"};
        for (int i = 0; i < 4; i++) {
            ItemStack piece = new ItemStack(item("firstmark:set_" + four[i]));
            piece.set(dev.worldkeepers.combat.CombatSystem.LEVEL, 3);
            p.getInventory().armor.set(i, piece);
        }
        t.assertTrue(Sets.level(p, "firstmark", "armor") < 2, "armor counts too early");
        Keeper.of(p).flag("forge:counted", false);
        Probe.counted(p);
        t.assertTrue(Sets.level(p, "firstmark", "armor") == 3, "the armor somebody wears does not count at login: " + Keeper.of(p).tag().getCompound("sets"));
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
