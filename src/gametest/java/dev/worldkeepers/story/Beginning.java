package dev.worldkeepers.story;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.skills.SkillSystem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.skills.Tree;
import dev.worldkeepers.worlds.Firstmark;
import net.minecraft.server.level.ServerLevel;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** The way from the first door to the road, as "What now?" tells it. Here because the save and the journal are nobody else's business. */
public final class Beginning {
    private static final String QUEST = "firstmark:second_map", SIDE = "firstmark:six_targets";

    private Beginning() {}

    private static ServerPlayer join(GameTestHelper t, String name) {
        ServerPlayer p = Dummy.join(t.getLevel(), name);
        p.getInventory().clearContent();
        return p;
    }

    /** Other tests write into the same save. */
    private static Save fresh(ServerPlayer p) {
        Save save = Save.of(p.server);
        save.quests.clear();
        save.pending.clear();
        save.seen.keySet().removeIf(k -> k.startsWith("firstmark:") || k.contains("class") || k.equals("boss:firstmark:lost_mile"));
        Facts.set(p.server, "overworld:road_open", null);
        return save;
    }

    /** The open steps in the journal of this player, the one with the light first. */
    private static List<String> now(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : Quests.journal(p)) {
            JsonObject q = e.getAsJsonObject();
            if (Content.str(q, "id", "").equals(QUEST)) for (JsonObject s : Content.objects(q, "steps")) if (Content.flag(s, "open", false)) out.add(Content.str(s, "id", ""));
        }
        return out;
    }

    private static void is(GameTestHelper t, ServerPlayer p, String when, String... steps) {
        t.assertTrue(now(p).equals(List.of(steps)), when + ": " + p.getGameProfile().getName() + " is told " + now(p) + " and not " + List.of(steps));
    }

    private static void talk(ServerPlayer p, String npc) {
        Talks.open(p, "firstmark:" + npc, -1);
        Talks.answer(p, 0);
        // Tolly has two things to give, one page each.
        if (npc.equals("tolly")) Talks.answer(p, 0);
        Talks.close(p);
    }

    /** Level 1 is enough for Basic Training and a first technique, bought the way the page of the techniques does it. */
    private static void learn(GameTestHelper t, ServerPlayer p) {
        Keeper k = Keeper.of(p);
        // Quests that other tests have finished in this save pay a point or two on top.
        int before = Tree.free(k.tag());
        t.assertTrue(k.level() == 1 && before >= 4 && Tree.canBuy(k.tag()), "level " + k.level() + " with " + before + " points");
        // Weapon Mastery in between would eat the points for the technique.
        for (String id : List.of("basic", "mastery1", Tree.of(k.tag()).branches().getFirst().techs().getFirst().id())) call(SkillSystem.class, "buy", new Class<?>[]{ServerPlayer.class, String.class}, p, id);
        t.assertTrue(k.flag("firstmark:first_spell") && Tree.free(k.tag()) == before - 4 && !Tree.owns(k.tag(), "mastery1"), "no first technique, " + Tree.free(k.tag()) + " points left");
    }

    /** The three Scribbles are beaten, the steel is paid, and Marta's forge takes it. */
    private static void fightAndForge(GameTestHelper t, ServerPlayer p) {
        call(Firstmark.class, "won", new Class<?>[]{ServerPlayer.class}, p);
        t.assertTrue(count(p, "firstmark:firstmark_steel") == 3, "the fight paid " + count(p, "firstmark:firstmark_steel") + " steel");
        forge(t, p);
    }

    private static void forge(GameTestHelper t, ServerPlayer p) {
        String key = "u:" + p.getInventory().selected + ":first";
        p.serverLevel().setBlockAndUpdate(p.blockPosition().offset(2, 1, 0), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("worldkeepers:forge")).defaultBlockState());
        t.assertTrue(CombatSystem.tier(p.getMainHandItem()) == 0 && (boolean) call(Forge.class, "make", new Class<?>[]{ServerPlayer.class, String.class}, p, key), "the forge refuses " + hand(p));
        t.assertTrue(CombatSystem.tier(p.getMainHandItem()) == 1 && count(p, "firstmark:firstmark_steel") == 0, "tier " + CombatSystem.tier(p.getMainHandItem()) + ", steel left " + count(p, "firstmark:firstmark_steel"));
    }

    private static Object call(Class<?> in, String name, Class<?>[] kinds, Object... with) {
        try {
            Method m = in.getDeclaredMethod(name, kinds);
            m.setAccessible(true);
            return m.invoke(null, with);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String tracked(ServerPlayer p) {
        return Keeper.of(p).tag().getString("tracked");
    }

    private static String hand(ServerPlayer p) {
        return BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString();
    }

    private static void choose(ServerPlayer p, String id) {
        call(SkillSystem.class, "choose", new Class<?>[]{ServerPlayer.class, String.class}, p, id);
    }

    private static int count(ServerPlayer p, String id) {
        return p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    private static int worn(ServerPlayer p) {
        int n = 0;
        for (EquipmentSlot s : EquipmentSlot.values()) if (s.isArmor() && BuiltInRegistries.ITEM.getKey(p.getItemBySlot(s).getItem()).getPath().startsWith("keeper_medium_")) n++;
        return n;
    }

    /** What the server does once a second in the valley. */
    private static void wages(ServerPlayer p) {
        call(Firstmark.class, "signed", new Class<?>[]{ServerPlayer.class, Keeper.class}, p, Keeper.of(p));
    }

    private static void leave(ServerPlayer... all) {
        fresh(all[0]);
        for (ServerPlayer p : all) p.server.getPlayerList().remove(p);
    }

    /** One after the other: food, tools and armour, a class with its weapon, a technique, a fight, a better weapon, the gifts, the map, and only then the road. */
    public static void order(GameTestHelper t) {
        ServerPlayer p = join(t, "first");
        fresh(p);
        Quests.start(p, QUEST);
        is(t, p, "at the start", "inn");
        t.assertTrue(Quests.mark(p, "firstmark:bram").equals("?") && !Quests.mark(p, "firstmark:tolly").equals("?"), "only the one who is next has the sign");
        talk(p, "bram");
        is(t, p, "after Bram", "smithy");
        talk(p, "marta");
        t.assertTrue(worn(p) == 4 && count(p, "minecraft:stone_axe") == 1, "Marta put on " + worn(p) + " pieces");
        is(t, p, "after Marta", "sign");
        t.assertTrue(Quests.mark(p, "firstmark:marta").equals("?"), "Marta has no sign above her head although her book is next");
        // Something else in the hand: it goes into the bag, the weapon into the hand.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CLOCK));
        int coins = count(p, "worldkeepers:coin");
        choose(p, "mage");
        t.assertTrue(hand(p).equals("worldkeepers:keeper_staff") && count(p, "minecraft:clock") == 1, "a mage holds " + hand(p) + " and has " + count(p, "minecraft:clock") + " clocks");
        is(t, p, "with a class", "spell");
        t.assertTrue(tracked(p).equals(QUEST), "the light is on " + tracked(p));
        wages(p);
        wages(p);
        t.assertTrue(count(p, "worldkeepers:coin") == coins + 6 && count(p, "minecraft:cooked_beef") == 4, "the wages of the old side quest came " + (count(p, "worldkeepers:coin") - coins) / 6 + " times");
        t.assertTrue(count(p, "worldkeepers:keeper_staff") == 1 && worn(p) == 4, "a second set");
        t.assertTrue(Content.get("quests", SIDE) == null, "the side quest is still there as well");
        learn(t, p);
        is(t, p, "with a technique", "fight");
        fightAndForge(t, p);
        is(t, p, "with a better weapon", "bag");
        talk(p, "marta");
        is(t, p, "with a backpack", "glider");
        t.assertTrue(p.getInventory().contains(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().matches("bundle|standard")), "Marta gave no backpack");
        talk(p, "tolly");
        is(t, p, "after Tolly", "marker");
        t.assertTrue(count(p, "worldkeepers:paper_glider") == 1 && count(p, "worldkeepers:travel_map") == 1, "gliders " + count(p, "worldkeepers:paper_glider") + ", maps " + count(p, "worldkeepers:travel_map"));
        leave(p);
        t.succeed();
    }

    /** The order book first, before anybody was spoken to: the class brings the armour too, and nothing is asked twice. */
    public static void backwards(GameTestHelper t) {
        ServerPlayer p = join(t, "backwards");
        fresh(p);
        Quests.start(p, QUEST);
        talk(p, "tolly");
        choose(p, "mage");
        t.assertTrue(hand(p).equals("worldkeepers:keeper_staff") && worn(p) == 4, "a mage with " + hand(p) + " and " + worn(p) + " pieces");
        is(t, p, "after Tolly and a class", "inn");
        talk(p, "bram");
        talk(p, "marta");
        t.assertTrue(count(p, "minecraft:stone_axe") == 1 && worn(p) == 4 && count(p, "worldkeepers:keeper_medium_helmet") == 1, "Marta gave the set again, or no tools");
        is(t, p, "with tools", "spell");
        learn(t, p);
        // The steel is lost, and Marta believes it once a day.
        call(Firstmark.class, "won", new Class<?>[]{ServerPlayer.class}, p);
        p.getInventory().clearOrCountMatchingItems(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals("firstmark_steel"), 99, p.inventoryMenu.getCraftSlots());
        for (int i = 0; i < 2; i++) talk(p, "marta");
        t.assertTrue(count(p, "firstmark:firstmark_steel") == 3, "after the loss there are " + count(p, "firstmark:firstmark_steel") + " bars");
        is(t, p, "with steel again", "upgrade");
        forge(t, p);
        talk(p, "marta");
        is(t, p, "with everything", "marker");
        leave(p);
        t.succeed();
    }

    /** A full bag loses nothing: what was in the hand lies at the feet of its owner, for nobody else and for ever. */
    public static void full(GameTestHelper t) {
        ServerPlayer p = join(t, "full");
        fresh(p);
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, new ItemStack(i == p.getInventory().selected ? Items.CLOCK : Items.STICK, i == p.getInventory().selected ? 1 : 64));
        choose(p, "guardian");
        int lying = p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4), e -> e.getItem().is(Items.CLOCK)).stream().mapToInt(e -> e.getItem().getCount()).sum();
        t.assertTrue(hand(p).equals("worldkeepers:keeper_hammer") && count(p, "minecraft:stick") == 35 * 64, "holds " + hand(p) + " with " + count(p, "minecraft:stick") + " sticks");
        t.assertTrue(count(p, "minecraft:clock") + lying == 1 || kept(p), "the clock is gone");
        leave(p);
        t.succeed();
    }

    private static boolean kept(ServerPlayer p) {
        return Keeper.of(p).tag().toString().contains("minecraft:clock");
    }

    /** The first weapon of every class, once for each, and none for whoever has one of that kind. */
    public static void later(GameTestHelper t) {
        ServerPlayer p = join(t, "later");
        fresh(p);
        choose(p, "mage");
        choose(p, "swordsman");
        t.assertTrue(hand(p).equals("worldkeepers:keeper_sword") && count(p, "worldkeepers:keeper_staff") == 1, "a new swordsman holds " + hand(p));
        p.getInventory().clearContent();
        choose(p, "mage");
        t.assertTrue(count(p, "worldkeepers:keeper_staff") == 0, "a second staff for the same class");
        p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:keeper_hammer"))));
        choose(p, "guardian");
        t.assertTrue(count(p, "worldkeepers:keeper_hammer") == 1, "a second hammer");
        ServerPlayer ladle = join(t, "ladle");
        ladle.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:good_ladle"))));
        choose(ladle, "guardian");
        t.assertTrue(hand(ladle).equals("worldkeepers:keeper_hammer") && count(ladle, "firstmark:good_ladle") == 1, "with Bram's ladle a guardian holds " + hand(ladle));
        ladle.server.getPlayerList().remove(ladle);
        choose(p, "archer");
        t.assertTrue(hand(p).equals("worldkeepers:keeper_bow"), "an archer holds " + hand(p));
        leave(p);
        t.succeed();
    }

    /** A target answers to every thing in the hand and to both buttons. Only the own weapon comes out of it, when it is lost, once a day. */
    public static void targets(GameTestHelper t) {
        ServerPlayer p = join(t, "targets");
        fresh(p);
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("firstmark:target_hammer")).defaultBlockState());
        for (String thing : List.of("minecraft:air", "firstmark:good_ladle", "worldkeepers:keeper_staff", "worldkeepers:keeper_bow", "minecraft:stone_axe", "minecraft:dirt", "minecraft:bread")) for (boolean left : new boolean[]{true, false}) {
            p.getInventory().clearContent();
            Keeper.of(p).tag().putString("class", "guardian");
            Keeper.of(p).tag().remove("firstmark:lent");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(thing))));
            t.assertTrue(thing.equals("minecraft:air") || !p.getMainHandItem().isEmpty(), "no such thing: " + thing);
            for (int i = 0; i < 2; i++) {
                if (left) AttackBlockCallback.EVENT.invoker().interact(p, t.getLevel(), InteractionHand.MAIN_HAND, at, Direction.NORTH);
                else t.assertTrue(UseBlockCallback.EVENT.invoker().interact(p, t.getLevel(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false)).consumesAction(), "right click with " + thing + " does nothing");
            }
            t.assertTrue(count(p, "worldkeepers:keeper_hammer") == 1, (left ? "left" : "right") + " click with " + thing + " twice: " + count(p, "worldkeepers:keeper_hammer") + " hammers");
        }
        // Lost: only the weapon of the own class comes back, and once a day.
        for (String clazz : List.of("mage", "guardian")) for (int i = 0; i < 3; i++) {
            Keeper.of(p).tag().putString("class", clazz);
            if (i == 0) Keeper.of(p).tag().remove("firstmark:lent");
            p.getInventory().clearContent();
            AttackBlockCallback.EVENT.invoker().interact(p, t.getLevel(), InteractionHand.MAIN_HAND, at, Direction.NORTH);
            t.assertTrue(count(p, "worldkeepers:keeper_hammer") == (clazz.equals("guardian") && i == 0 ? 1 : 0), clazz + ", lost " + (i + 1) + " times: " + count(p, "worldkeepers:keeper_hammer") + " hammers");
        }
        leave(p);
        t.succeed();
    }

    /** The first real player, on 0.2.1: a mage with a staff, one of six targets counted, the light on the side quest and nowhere to go. */
    public static void owner(GameTestHelper t) {
        ServerPlayer p = join(t, "owner");
        Save save = fresh(p);
        Save.Quest q = new Save.Quest(), side = new Save.Quest();
        q.steps.addAll(List.of("inn", "smithy"));
        side.have.put("hit", 1);
        save.quests.put(QUEST, q);
        save.quests.put(SIDE, side);
        save.seen.put("worldkeepers:class_chosen", 1);
        Keeper k = Keeper.of(p);
        for (String f : List.of("fed", "tools", "target_staff")) k.flag("firstmark:" + f, true);
        k.tag().putString("class", "mage");
        k.tag().putString("tracked", SIDE);
        p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:keeper_staff"))));
        Quests.login(p);
        t.assertTrue(tracked(p).equals(QUEST), "the light is still on " + tracked(p));
        wages(p);
        Quests.second(p.server);
        is(t, p, "the owner", "spell");
        t.assertTrue(worn(p) == 4 && count(p, "worldkeepers:keeper_staff") == 1, "wears " + worn(p) + " pieces and has " + count(p, "worldkeepers:keeper_staff") + " staffs");
        t.assertTrue(count(p, "worldkeepers:coin") == 6, "the half done side quest paid " + count(p, "worldkeepers:coin"));
        wages(p);
        t.assertTrue(count(p, "worldkeepers:coin") == 6, "paid twice");
        talk(p, "tolly");
        learn(t, p);
        is(t, p, "the owner after Tolly", "fight");
        leave(p);
        t.succeed();
    }

    /** Saves from before 0.2.2 are not sent back, but hear what is missing. A class without a weapon gets it, once. */
    public static void old(GameTestHelper t) {
        ServerPlayer p = join(t, "old");
        Save save = fresh(p);
        Save.Quest q = new Save.Quest();
        q.steps.addAll(List.of("inn", "smithy", "tolly", "marker", "crane"));
        save.quests.put(QUEST, q);
        Keeper k = Keeper.of(p);
        for (String f : List.of("fed", "tools", "mapped")) k.flag("firstmark:" + f, true);
        Quests.login(p);
        t.assertTrue(Quests.state(p, QUEST).equals("step:mile"), "the save was sent back to " + Quests.state(p, QUEST));
        is(t, p, "on the way to the boss", "smithy", "mile");
        talk(p, "marta");
        t.assertTrue(worn(p) == 4 && count(p, "minecraft:stone_axe") == 0, "Marta gave " + worn(p) + " pieces, and the tools again");
        is(t, p, "with armour", "sign", "mile");
        // Chosen on the old version, which gave nothing with it.
        k.tag().putString("class", "guardian");
        wages(p);
        t.assertTrue(hand(p).equals("worldkeepers:keeper_hammer"), "a guardian from before holds " + hand(p));
        is(t, p, "with a class", "spell", "mile");
        learn(t, p);
        // The three Scribbles came right after the food then. Nobody has to beat them again.
        k.flag("firstmark:first_fight", true);
        call(Firstmark.class, "begin", new Class<?>[]{ServerPlayer.class, Keeper.class, ServerLevel.class}, p, k, p.serverLevel());
        is(t, p, "the old fight counts", "upgrade", "mile");
        forge(t, p);
        talk(p, "marta");
        talk(p, "tolly");
        p.getInventory().clearContent();
        wages(p);
        t.assertTrue(count(p, "worldkeepers:keeper_hammer") == 0, "a hammer every second");
        is(t, p, "ready", "mile");

        // The side quest was done and paid on the old version.
        ServerPlayer paid = join(t, "paid");
        Keeper.of(paid).sub("paid").putBoolean(SIDE, true);
        Keeper.of(paid).tag().putString("class", "archer");
        wages(paid);
        t.assertTrue(count(paid, "worldkeepers:coin") == 0, "paid twice");

        // Behind the boss nobody is asked for anything any more, and nobody gets a beginner's coat.
        ServerPlayer late = join(t, "late");
        q.steps.addAll(List.of("mile", "peg", "porch"));
        Facts.set(p.server, "overworld:road_open", "yes");
        is(t, late, "behind the boss", "inside");
        Keeper.of(late).tag().putString("class", "mage");
        wages(late);
        t.assertTrue(worn(late) == 0 && count(late, "worldkeepers:keeper_staff") == 1, "late: " + worn(late) + " pieces, " + count(late, "worldkeepers:keeper_staff") + " staffs");
        leave(p, paid, late);
        t.succeed();
    }

    /** The quest goes on with the first, and the friend still gets their own of everything. */
    public static void two(GameTestHelper t) {
        ServerPlayer a = join(t, "ada"), b = join(t, "bo");
        fresh(a);
        Quests.start(a, QUEST);
        talk(a, "bram");
        talk(a, "marta");
        choose(a, "mage");
        learn(t, a);
        fightAndForge(t, a);
        talk(a, "marta");
        talk(a, "tolly");
        is(t, a, "ready", "marker");
        is(t, b, "has done nothing", "inn", "marker");
        t.assertTrue(Quests.mark(b, "firstmark:bram").equals("?") && !Quests.mark(a, "firstmark:bram").equals("?"), "Bram waits for the wrong one");
        talk(b, "bram");
        is(t, b, "after Bram", "smithy", "marker");
        talk(b, "marta");
        t.assertTrue(worn(b) == 4, "Marta has a set for one only");
        is(t, b, "with armour", "sign", "marker");
        choose(b, "assassin");
        t.assertTrue(hand(b).equals("worldkeepers:keeper_daggers"), "no weapon for the second");
        wages(b);
        t.assertTrue(count(b, "worldkeepers:coin") == 6, "no wages for the second");
        is(t, b, "with a class", "spell", "marker");
        learn(t, b);
        is(t, b, "with a technique", "fight", "marker");
        fightAndForge(t, b);
        is(t, b, "with a better weapon", "bag", "marker");
        talk(b, "marta");
        is(t, b, "with a backpack", "glider", "marker");
        talk(b, "tolly");
        is(t, b, "ready", "marker");
        leave(a, b);
        t.succeed();
    }

    /** The light stays on the story unless the player moves it, and comes back when the errand is over. */
    public static void light(GameTestHelper t) {
        String errand = "firstmark:spoon";
        ServerPlayer p = join(t, "light");
        Save save = fresh(p);
        Quests.start(p, errand);
        t.assertTrue(tracked(p).equals(errand), "alone it has the light, not " + tracked(p));
        Quests.start(p, QUEST);
        t.assertTrue(tracked(p).equals(QUEST), "the story does not take the light");
        save.quests.remove(errand);
        Quests.start(p, errand);
        t.assertTrue(tracked(p).equals(QUEST), "an errand took the light");
        Keeper.of(p).tag().putString("tracked", "");
        save.quests.remove(errand);
        Quests.start(p, errand);
        t.assertTrue(tracked(p).equals(QUEST), "with no light at all it went to " + tracked(p));
        Quests.track(p, errand);
        Quests.second(p.server);
        t.assertTrue(tracked(p).equals(errand), "the player may follow an errand");
        save.quests.get(errand).done = true;
        Quests.second(p.server);
        t.assertTrue(tracked(p).equals(QUEST), "the errand is over and the light is on " + tracked(p));
        leave(p);
        t.succeed();
    }

    /** Closing a page counts as having talked, unless an answer that does something is still open. Marta speaks about the hammer before she takes it. */
    public static void pages(GameTestHelper t) {
        ServerPlayer p = join(t, "reader");
        Save save = fresh(p);
        Quests.start(p, "firstmark:left_at_camp");
        Save.Quest q = save.quests.get("firstmark:left_at_camp");
        t.assertTrue(q != null, "the hammer quest did not start");
        q.steps.addAll(List.of("camp", "roll"));
        p.getInventory().add(new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:ilses_hammer"))));
        Quests.check(p.server, p);
        Quests.check(p.server, p);
        t.assertTrue(Quests.wanted(p.server, "firstmark:marta") && !Quests.wanted(p.server, "firstmark:lew"), "who is waited for: " + Quests.state(p, "firstmark:left_at_camp"));
        String said = Content.str(Talks.open(p, "firstmark:marta", -1), "text", "");
        Talks.close(p);
        t.assertTrue(said.contains("Where did you"), "Marta says: " + said);
        t.assertTrue(count(p, "firstmark:ilses_hammer") == 0, "she did not take the hammer");
        save.quests.clear();
        Quests.start(p, "firstmark:second_map");
        save.quests.get("firstmark:second_map").steps.addAll(List.of("inn", "smithy", "tolly", "marker"));
        t.assertTrue(!Quests.waiting(p.server, "firstmark:crane").isEmpty(), "Crane is never waited for: " + Quests.state(p, "firstmark:second_map"));
        Talks.open(p, "firstmark:crane", -1);
        Talks.close(p);
        t.assertTrue(Quests.waiting(p.server, "firstmark:crane").isEmpty(), "Esc after Crane's page leaves the step open");
        leave(p);
        t.succeed();
    }
}
