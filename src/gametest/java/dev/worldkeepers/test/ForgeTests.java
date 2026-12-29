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

    /** The worlds in order and their group. */
    private static final Map<String, Integer> GROUP = new LinkedHashMap<>();
    /** What 0.4.4 gave at level 1, by group: a good hit away and at home, all four pieces of armor away and at home. */
    private static final double[][] BEFORE = {{6, 7.8, 10, 13}, {9, 11.7, 15, 19.5}, {14, 18.2, 23, 29.9}, {21, 27.3, 35, 45.5}, {32, 41.6, 53, 68.9}, {49, 63.7, 82, 106.6}, {74, 96.2, 124, 161.2}};

    static {
        String[] all = "firstmark museum workshop buried_sun last_migration sleeping_kingdom bone_orchard borrowed_moon seventh_expedition false_heaven empty_throne".split(" ");
        for (int i = 0; i < all.length; i++) GROUP.put(all[i], new int[]{1, 2, 3, 4, 4, 4, 5, 5, 5, 6, 7}[i]);
    }

    /** What 0.4.4 gave, away or at home, and half of home in every later world and in the others of the group. */
    private static double due(String ns, String here, double away, double home) {
        return ns.equals(here) ? home : GROUP.getOrDefault(here, 0) >= GROUP.get(ns) ? home / 2 : away;
    }

    private static String tip(GameTestHelper t, ItemStack s) {
        return String.join(" | ", s.getTooltipLines(Item.TooltipContext.of(t.getLevel()), null, net.minecraft.world.item.TooltipFlag.NORMAL).stream().map(net.minecraft.network.chat.Component::getString).toList());
    }

    /** Every weapon, piece of armor and special weapon in every world, and in the Nether and the Night Shift. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "forge", timeoutTicks = 200)
    public void oldGearIsHalfAsStrong(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        List<String> wrong = new ArrayList<>();
        int n = 0;
        List<String> places = new ArrayList<>(GROUP.keySet());
        places.add("");
        places.add("night_shift");
        var foe = dev.worldkeepers.mob.MobSystem.spawn(t.getLevel(), "firstmark:candlesnipe", t.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2)));
        String[] parts = {"helmet", "chest", "legs", "boots"};
        double[] share = {.15, .4, .3, .15};
        for (String ns : GROUP.keySet()) for (String here : places) for (int level : new int[]{1, 5}) {
            double grown = level == 1 ? 1 : 1.6;
            double[] was = BEFORE[GROUP.get(ns) - 1];
            String at = ns + " " + level + " in " + here + ": ";
            boolean home = ns.equals(here), old = !home && GROUP.getOrDefault(here, 0) >= GROUP.get(ns);
            p.getInventory().clearContent();
            ItemStack weapon = new ItemStack(item(ns + ":set_weapon"));
            weapon.set(CombatSystem.LEVEL, level);
            p.getInventory().setItem(0, weapon);
            for (int i = 0; i < 4; i++) {
                ItemStack piece = new ItemStack(item(ns + ":set_" + parts[i]));
                piece.set(CombatSystem.LEVEL, level);
                p.getInventory().armor.set(3 - i, piece);
            }
            Probe.look(p, here);
            double hit = CombatSystem.damage(weapon), want = due(ns, here, was[0], was[1]) * grown;
            if (Math.abs(hit - want) > .01) wrong.add(at + "weapon " + hit + ", not " + want);
            double armor = due(ns, here, was[2], was[3]) * grown, left = Armour.left(p, t.getLevel().damageSources().mobAttack(foe), 40), through = 40 * Math.min(1, 7.44 / armor);
            if (Math.abs(left - through) > .01) wrong.add(at + "armor lets " + left + " of 40 through, not " + through);
            double[] worth = Armour.worth(p);
            if (Math.abs(worth[0] - armor) > .01 || Math.abs(worth[1] - (old ? 2 : 1) * armor) > .01) wrong.add(at + "the bar gets " + Arrays.toString(worth) + ", not " + armor);
            String line = home ? "Full strength in this world" : old ? "Half damage here. Craft the weapon of this world." : "", other = home ? line : old ? "Half protection here. Craft the armor of this world." : "";
            for (ItemStack s : List.of(weapon, p.getInventory().armor.get(2))) {
                String shown = tip(t, s), says = s == weapon ? line : other;
                if (!shown.contains(says) || says.isEmpty() && shown.matches(".*(Half (damage|protection) here|Full strength).*")) wrong.add(at + shown);
            }
            for (int i = 0; i < 4; i++) {
                List<ItemStack> all = new ArrayList<>(p.getInventory().armor);
                for (int k = 0; k < 4; k++) if (k != 3 - i) p.getInventory().armor.set(k, ItemStack.EMPTY);
                double one = Armour.worth(p)[0];
                if (Math.abs(one - share[i] * armor) > .01) wrong.add(at + parts[i] + " " + one + ", not " + share[i] * armor);
                for (int k = 0; k < 4; k++) p.getInventory().armor.set(k, all.get(k));
            }
            n += 7;
        }
        // Special weapons have no bonus at home. A stronger one counts for the world that made it so.
        for (Extras.Extra x : Extras.ALL.values()) for (String here : places) {
            ItemStack s = new ItemStack(item(x.id()));
            float before = CombatSystem.damage(s);
            p.getInventory().setItem(0, s);
            Probe.look(p, here);
            if (Math.abs(CombatSystem.damage(s) - due(x.world(), here, before, before)) > .01) wrong.add(x.id() + " in " + here + ": " + CombatSystem.damage(s) + " of " + before);
            n++;
        }
        String drill = "firstmark:right_of_way", door = "buried_sun:last_door";
        ItemStack made = Relic.forge(new ItemStack(item(drill)), "last_migration"), won = Relic.forge(new ItemStack(item(door)), "last_migration"), before = new ItemStack(item(drill));
        before.set(CombatSystem.FORGED, 4);
        Object[][] forged = {{made, "last_migration", 1d}, {made, "buried_sun", .5}, {made, "false_heaven", .5}, {made, "firstmark", 1d}, {made, "", 1d}, {won, "last_migration", 1d}, {won, "buried_sun", 1d}, {won, "sleeping_kingdom", .5},
                {before, "buried_sun", 1d}, {before, "last_migration", 1d}, {before, "bone_orchard", .5}};
        for (Object[] row : forged) {
            ItemStack s = (ItemStack) row[0];
            p.getInventory().setItem(0, s);
            Probe.look(p, "firstmark");
            float whole = CombatSystem.damage(s);
            Probe.look(p, (String) row[1]);
            if (Math.abs(CombatSystem.damage(s) - whole * (double) row[2]) > .01) wrong.add(s + " made stronger, in " + row[1] + ": " + CombatSystem.damage(s) + " of " + whole);
            if (tip(t, s).contains("Half damage here") != ((double) row[2] < 1)) wrong.add(s + " in " + row[1] + " says " + tip(t, s));
            n++;
        }
        // What one begins with is from the Overworld.
        ItemStack first = new ItemStack(item("worldkeepers:keeper_sword"));
        p.getInventory().setItem(0, first);
        for (String here : places) {
            Probe.look(p, here);
            if (CombatSystem.damage(first) != (GROUP.getOrDefault(here, 0) > 1 ? 2.5f : 5)) wrong.add("the first sword in " + here + ": " + CombatSystem.damage(first));
        }
        foe.discard();
        CombatTests.leave(p);
        System.out.println("OLD GEAR " + n + " looked at, wrong " + wrong.size());
        t.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream().limit(10).toList());
        t.succeed();
    }

    /** What really lands on somebody: at home, in a later world, in one of the same group, in an earlier one, in the Night Shift. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "forge", timeoutTicks = 200)
    public void everythingFromAnOldWeaponIsHalved(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        List<String> wrong = new ArrayList<>();
        // 0.4.4 at level 5, one good hit 43.68 at home and 33.6 away: a sword does .95 of it, a full bow 2.9, a pet and a totem half, the door 2.8 times its own 10.5, the slam of a Guardian 1.4.
        double[] home = {41.5, 126.67, 21.84, 21.84, 29.4, 61.15}, away = {31.92, 97.44, 16.8, 16.8, 29.4, 47.04};
        String[] names = {"swing", "bow", "pet", "totem", "special weapon", "skill"};
        for (String here : List.of("buried_sun", "false_heaven", "last_migration", "museum", "night_shift")) {
            double[] got = Arrays.copyOf(Probe.lands(t, p, "buried_sun", 5, "buried_sun:last_door", here), 6);
            dev.worldkeepers.skills.SkillProbe.choose(p, "guardian");
            dev.worldkeepers.skills.SkillProbe.give(p, "basic", "stagger");
            ItemStack s = new ItemStack(item("buried_sun:set_hammer"));
            s.set(CombatSystem.LEVEL, 5);
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            Probe.look(p, here);
            var z = Probe.zombie(t, p, 1.8);
            z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
            if (!dev.worldkeepers.skills.SkillProbe.cast(p, "stagger", true)) wrong.add("no slam in " + here);
            got[5] = 1000 - z.getHealth();
            z.discard();
            Keeper.of(p).tag().remove("class");
            Keeper.of(p).tag().remove("tree");
            dev.worldkeepers.skills.SkillProbe.refresh(p);
            System.out.println("OLD GEAR lands in " + here + " " + Arrays.toString(got));
            for (int i = 0; i < 6; i++) {
                double want = due("buried_sun", here, away[i], home[i]);
                if (Math.abs(got[i] - want) > want * .02) wrong.add(names[i] + " in " + here + ": " + got[i] + ", not " + want);
            }
        }
        CombatTests.leave(p);
        t.assertTrue(wrong.isEmpty(), wrong.toString());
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
