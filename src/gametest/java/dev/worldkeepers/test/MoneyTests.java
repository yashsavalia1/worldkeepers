package dev.worldkeepers.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.dungeon.Finds;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.Shops;
import dev.worldkeepers.farming.Forage;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.Meat;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.Spawner;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Boxes;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;
import java.util.concurrent.locks.LockSupport;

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
        is(t, Shops.people().size(), 37, "people");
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

    private static JsonObject food(String ns) {
        return Content.obj(Content.obj(Design.section("coins"), "food"), ns);
    }

    private static List<String> others() {
        return Design.section("worlds").keySet().stream().filter(ns -> !ns.equals("firstmark")).toList();
    }

    private static String names(Collection<String> ids) {
        return String.join(", ", ids.stream().distinct().map(i -> StorySystem.stack(i).getHoverName().getString()).toList());
    }

    /** Worlds 2 to 11: a cook with three meals or more, others in every world, for what two or three ordinary mobs bring, and three seeds or more. Animals, plants and one chest of four as well. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "money")
    public void food(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        Map<String, String> sold = new HashMap<>();
        ServerPlayer p = player(t);
        is(t, others().size(), 10, "worlds after the first");
        for (String ns : others()) {
            List<String> meals = Content.strings(food(ns), "meals"), seeds = Content.strings(food(ns), "seeds"), wild = Content.strings(food(ns), "wild"), goods = Content.strings(food(ns), "goods");
            String cook = ns + "/" + Content.str(food(ns), "cook", "");
            // Not every mob carries marks.
            double mob = Income.of(ns, "enemy") * Content.num(Design.section("coins"), "carry", 0) / 100;
            if (!Shops.open(p, cook)) bad.add(cook + " has no shop");
            Set<String> hot = new HashSet<>(), grow = new HashSet<>();
            long price = 0;
            for (int i = 0; i < Shops.offers(cook).size(); i++) {
                Shops.Offer o = Shops.offers(cook).get(i);
                ItemStack one = StorySystem.stack(o.item());
                if (meals.contains(o.item())) {
                    FoodProperties f = one.get(DataComponents.FOOD);
                    if (f == null || f.nutrition() < 5) bad.add(o.item() + " is no meal");
                    if (o.price() < 2 * mob || o.price() > 3 * mob) bad.add(o.item() + " costs " + o.price() + ", a mob brings " + mob);
                    if (sold.put(o.item(), ns) != null) bad.add(o.item() + " is sold in two worlds");
                    hot.add(o.item());
                    price = o.price();
                } else if (seeds.contains(o.item())) {
                    if (!(one.getItem() instanceof BlockItem)) bad.add(o.item() + " cannot be planted");
                    if (o.price() > 8 || o.n() != 4) bad.add(o.n() + " " + o.item() + " cost " + o.price());
                    grow.add(o.item());
                } else continue;
                p.getInventory().clearContent();
                Marks.give(p, o.price());
                if (Shops.buy(p, i, 1) != 1 || Marks.has(p) != 0 || p.getInventory().countItem(one.getItem()) != o.n()) bad.add(cook + " does not sell " + o.item());
            }
            p.getInventory().clearContent();
            if (hot.size() < 3 || grow.size() < 3) bad.add(cook + " sells only " + hot + " and " + grow);
            for (String i : goods) if (StorySystem.stack(i).isEmpty()) bad.add(i + " is no item");

            List<JsonObject> zones = Content.objects(Content.world(ns), "zones");
            for (String i : wild) {
                if (!BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(i))) bad.add(i + " is no block");
                long n = zones.stream().filter(z -> Content.objects(z, "scatter").stream().anyMatch(s -> Content.str(s, "block", "").replaceFirst("\\[.*", "").equals(i))).count();
                if (n < 2) bad.add(i + " grows in " + n + " kinds of land of " + ns);
            }
            if (wild.size() != 3) bad.add(ns + " has " + wild);
            Set<String> animals = new TreeSet<>();
            for (JsonObject z : zones) for (JsonObject s : Content.objects(z, "spawns")) if (Meat.has(MobDef.of(Content.str(s, "mob", "")))) animals.add(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(Content.str(s, "mob", ""))).getDescription().getString());
            if (animals.isEmpty()) bad.add("no animal with meat in " + ns);

            RandomSource random = RandomSource.create(45);
            Map<String, Integer> chests = new TreeMap<>();
            for (int i = 0; i < 4000; i++) {
                ItemStack s = Finds.food(ns, random);
                if (!s.isEmpty()) chests.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), 1, Integer::sum);
            }
            int share = chests.values().stream().mapToInt(i -> i).sum() / 40;
            Set<String> all = new TreeSet<>(meals);
            all.addAll(goods);
            if (share < 22 || share > 28 || !chests.keySet().equals(all)) bad.add(share + "% of the chests in " + ns + " hold food: " + chests);
            Worldkeepers.LOG.info("FOOD {} | animals: {} | wild: {} | its own: {} | meals of {} for {}: {} | seeds: {} | {}% of the chests", Content.str(Design.world(ns), "name", ns), String.join(", ", animals),
                String.join(", ", wild.stream().map(i -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse(i)).getName().getString()).toList()),
                names(Content.objects(Design.world(ns), "raws").stream().filter(r -> Content.str(r, "kind", "").matches("crop|fish")).map(r -> Content.str(r, "id", "")).toList()), cook, price, names(hot), names(grow), share);
        }
        for (int i = 0; i < 100; i++) if (!Finds.food("firstmark", p.getRandom()).isEmpty()) bad.add("food in a chest of the first world");
        CombatTests.leave(p);
        t.assertTrue(bad.isEmpty(), "food: " + bad);
        t.succeed();
    }

    /** Raw, cooked and the dish of every world after the first. */
    private static final List<String> OWN = List.of("museum:raw_dodo roast_dodo pear_glazed_dodo", "workshop:live_dough warm_bun stuffed_bun", "buried_sun:raw_soot_hen smoked_soot_hen ember_skewer", "last_migration:raw_hurrybeast hurrybeast_steak road_wrap",
        "sleeping_kingdom:raw_eider roast_eider lavender_eider", "bone_orchard:raw_snail baked_snail snail_stew", "borrowed_moon:raw_ray grilled_ray ray_and_potatoes", "seventh_expedition:patchwork_chop grilled_patchwork_chop camp_skillet",
        "false_heaven:raw_still_lamb roast_still_lamb sky_berry_lamb", "empty_throne:raw_goose roast_goose royal_roast");

    /** The 30 foods of ours: all can be eaten and fill like Minecraft's, the meat cooks in furnace, smoker and campfire, and each dish needs only what its own world grows or sells. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "money")
    public void ownFood(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer p = player(t);
        List<String> bad = new ArrayList<>();
        var recipes = level.getRecipeManager();
        var wolf = net.minecraft.world.entity.EntityType.WOLF.create(level);
        TagKey<Item> dough = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:foods/dough"));
        Map<String, String> knife = Map.of("museum:raw_dodo", "chicken", "buried_sun:raw_soot_hen", "chicken", "sleeping_kingdom:raw_eider", "chicken", "empty_throne:raw_goose", "chicken", "last_migration:raw_hurrybeast", "beef",
            "seventh_expedition:patchwork_chop", "mutton", "false_heaven:raw_still_lamb", "mutton", "borrowed_moon:raw_ray", "fish");
        int[][] fill = {{2, 3}, {6, 8}, {9, 12}};
        Set<String> all = new HashSet<>();
        for (String row : OWN) {
            String ns = row.substring(0, row.indexOf(':'));
            String[] ids = row.substring(ns.length() + 1).split(" ");
            ItemStack[] food = new ItemStack[3];
            StringBuilder says = new StringBuilder();
            for (int i = 0; i < 3; i++) {
                food[i] = StorySystem.stack(ns + ":" + ids[i]);
                all.add(ns + ":" + ids[i]);
                FoodProperties f = food[i].get(DataComponents.FOOD);
                if (f == null || f.nutrition() < fill[i][0] || f.nutrition() > fill[i][1]) {
                    bad.add(ids[i] + " fills " + (f == null ? "nothing" : f.nutrition()));
                    continue;
                }
                p.removeAllEffects();
                p.getFoodData().setFoodLevel(3);
                food[i].copy().finishUsingItem(level, p);
                if (p.getFoodData().getFoodLevel() != 3 + f.nutrition()) bad.add(ids[i] + " was not eaten");
                int long_ = p.getActiveEffects().stream().mapToInt(e -> e.getDuration()).max().orElse(0);
                if (p.getActiveEffects().size() != (i == 2 ? 1 : 0) || i == 2 && (long_ < 1100 || long_ > 3700)) bad.add(ids[i] + " gives " + p.getActiveEffects());
                if (i < 2 && !wolf.isFood(food[i])) bad.add("no wolf eats " + ids[i]);
                says.append(food[i].getHoverName().getString()).append(' ').append(f.nutrition()).append(", ");
            }
            if (!bad.isEmpty()) continue;
            var in = new SingleRecipeInput(food[0]);
            Map<String, ItemStack> ways = new LinkedHashMap<>();
            ways.put("furnace", recipes.getRecipeFor(RecipeType.SMELTING, in, level).map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY));
            ways.put("smoker", recipes.getRecipeFor(RecipeType.SMOKING, in, level).map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY));
            ways.put("campfire", recipes.getRecipeFor(RecipeType.CAMPFIRE_COOKING, in, level).map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY));
            ways.forEach((way, out) -> {
                if (!out.is(food[1].getItem())) bad.add(ids[0] + " in the " + way + " gives " + out);
            });
            if (ns.equals("workshop") && !food[0].is(dough)) bad.add("the dough is none");
            String kind = knife.get(ns + ":" + ids[0]);
            if (kind != null) {
                if (!food[0].is(TagKey.create(Registries.ITEM, ResourceLocation.parse("c:foods/raw_" + kind)))) bad.add(ids[0] + " is not known as raw " + kind);
                if (recipes.getRecipes().stream().noneMatch(r -> BuiltInRegistries.RECIPE_TYPE.getKey(r.value().getType()).toString().equals("farmersdelight:cutting") && r.value().getIngredients().stream().anyMatch(g -> g.test(food[0])))) bad.add("no knife cuts " + ids[0]);
            }
            // What one finds, grows or buys without leaving this world.
            Set<Item> here = new HashSet<>(Set.of(food[1].getItem()));
            Content.objects(Design.world(ns), "raws").forEach(r -> here.add(StorySystem.stack(Content.str(r, "id", "")).getItem()));
            Content.strings(food(ns), "goods").forEach(i -> here.add(StorySystem.stack(i).getItem()));
            var made = recipes.getRecipes().stream().filter(r -> r.value().getResultItem(level.registryAccess()).is(food[2].getItem())).toList();
            if (made.isEmpty()) bad.add("nothing makes " + ids[2]);
            for (var r : made) {
                var parts = r.value().getIngredients().stream().filter(g -> !g.isEmpty()).toList();
                if (parts.size() < 2 || parts.size() > 3 || parts.stream().noneMatch(g -> g.test(food[1]))) bad.add(ids[2] + " is made of " + parts.size() + " things");
                for (var g : parts) if (here.stream().noneMatch(i -> g.test(new ItemStack(i)))) bad.add(ids[2] + " needs " + Arrays.toString(g.getItems()) + ", not from " + ns);
                says.append(BuiltInRegistries.RECIPE_TYPE.getKey(r.value().getType())).append(": ").append(String.join(" + ", parts.stream().map(g -> g.getItems()[0].getHoverName().getString()).toList())).append(' ');
            }
            Worldkeepers.LOG.info("FOOD own {}: {}", ns, says);
        }
        is(t, all.size(), 30, "different foods");
        CombatTests.leave(p);
        t.assertTrue(bad.isEmpty(), "own food: " + bad);
        t.succeed();
    }

    /** A real dungeon of the second world, its first chest opened again and again: food lies there on top, and never in place of what belongs there. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 24000, batch = "food_dungeon")
    public void foodInDungeons(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(-3000, 90, 3000));
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
        Spread.Spot s = Spread.test(level, "museum/lighthouse", 5, at);
        ServerPlayer p = player(t);
        p.setInvulnerable(true);
        Spread.Mark m = s.marks().stream().filter(x -> x.key().equals("chest")).findFirst().orElseThrow();
        p.teleportTo(m.at().getX() + .5, m.at().getY() + 1, m.at().getZ() + .5);
        Set<String> foods = new HashSet<>(Content.strings(food("museum"), "meals"));
        foods.addAll(Content.strings(food("museum"), "goods"));
        t.runAfterDelay(25, () -> {
            int with = 0;
            Map<String, Integer> rest = null;
            for (int i = 0; i < 400; i++) {
                Keeper.of(p).tag().remove("chests");
                t.assertTrue(Finds.use(p, m.at()) && p.containerMenu instanceof ChestMenu, "the chest opens");
                Map<String, Integer> now = new TreeMap<>();
                boolean food = false;
                for (ItemStack x : ((ChestMenu) p.containerMenu).getContainer() instanceof net.minecraft.world.SimpleContainer c ? c.getItems() : List.<ItemStack>of()) {
                    String id = BuiltInRegistries.ITEM.getKey(x.getItem()).toString();
                    if (foods.contains(id)) food = true;
                    else if (!x.isEmpty() && id.startsWith("museum:")) now.merge(id, x.getCount(), Integer::sum);
                }
                p.closeContainer();
                if (food) with++;
                if (rest == null) rest = now;
                t.assertTrue(rest.equals(now) && !rest.isEmpty(), "the rest of the chest stays: " + rest + ", then " + now);
            }
            Worldkeepers.LOG.info("FOOD in {} of 400 openings of a chest in a dungeon, beside {}", with, rest);
            t.assertTrue(with > 60 && with < 140, with + " of 400 with food");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** Real land of all ten worlds near the town: crops grow there from the start, come back when all are gone, only on free ground and never more than fit. The chests of the town hold food, and what a player stored stays. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 10_000_000, batch = "food_land")
    public void wildCrops(GameTestHelper t) {
        Land l = new Land(t.getLevel().getServer());
        ServerTickEvents.END_SERVER_TICK.register(x -> l.tick());
        t.startSequence().thenWaitUntil(() -> t.assertTrue(l.p == null && l.left.isEmpty(), "still in " + l.ns)).thenExecute(() -> {
            Worldkeepers.LOG.info("CROPS {} of {} single town chests and barrels hold food, {} more stand in piles, {} hold anything", l.food, l.boxes, l.piles, l.full);
            t.assertTrue(l.food > 0, "no food in " + l.boxes + " town chests");
            t.assertTrue(l.wrong.isEmpty(), l.wrong.size() + " wrong: " + l.wrong.stream().limit(8).toList());
        }).thenSucceed();
    }

    private static final class Land {
        final MinecraftServer server;
        final Deque<String> left = new ArrayDeque<>(others());
        final Set<String> wrong = new LinkedHashSet<>();
        String ns = "";
        ServerLevel level;
        ServerPlayer p;
        BlockPos stand;
        int wait, boxes, food, piles, full;

        Land(MinecraftServer server) {
            this.server = server;
        }

        void enter() {
            ns = left.poll();
            level = Worldkeepers.level(server, ns) != null ? Worldkeepers.level(server, ns) : EmptyThroneTests.open(server, ns);
            level.noSave = true;
            for (ServerLevel l : server.getAllLevels()) {
                l.getChunkSource().setViewDistance(l == level ? 9 : 2);
                l.getChunkSource().setSimulationDistance(l == level ? 7 : 2);
            }
            BoundingBox town = WorldSystem.sites(server, ns).stream().filter(s -> Content.flag(s.json(), "safe", false)).findFirst().orElseThrow().box();
            stand = null;
            for (int r = Math.max(town.getXSpan(), town.getZSpan()) / 2 + 30, most = r + 400; stand == null && r < most; r += 16) for (int k = 0; k < 16 && stand == null; k++) {
                int x = town.getCenter().getX() + (int) (Math.cos(k * Math.PI / 8) * r), z = town.getCenter().getZ() + (int) (Math.sin(k * Math.PI / 8) * r);
                BlockPos q = new BlockPos(x, level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState()), z);
                var zone = WorldSystem.zone(level, q);
                if (q.getY() > level.getMinBuildHeight() + 1 && zone != null && Content.objects(zone, "scatter").stream().anyMatch(s -> Content.str(s, "block", "").startsWith("farmersdelight:wild_"))) stand = q;
            }
            if (stand == null) {
                wrong.add("no land with wild crops near the town of " + ns);
                return;
            }
            p = Dummy.join(level, "farmer");
            p.teleportTo(level, stand.getX() + .5, stand.getY(), stand.getZ() + .5, 0, 0);
            wait = 0;
        }

        /** Every wild crop within six chunks. */
        List<BlockPos> crops() {
            Set<Block> wild = Forage.wild(ns);
            List<BlockPos> out = new ArrayList<>();
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                LevelChunk c = level.getChunk(p.chunkPosition().x + x, p.chunkPosition().z + z);
                for (int k = 0; k < c.getSectionsCount(); k++) {
                    LevelChunkSection s = c.getSection(k);
                    if (!s.maybeHas(b -> wild.contains(b.getBlock()))) continue;
                    for (int i = 0; i < 4096; i++) if (wild.contains(s.getBlockState(i & 15, i >> 8, i >> 4 & 15).getBlock())) out.add(new BlockPos(c.getPos().getBlockX(i & 15), level.getSectionYFromSectionIndex(k) * 16 + (i >> 8), c.getPos().getBlockZ(i >> 4 & 15)));
                }
            }
            return out;
        }

        void tick() {
            if (p == null) {
                if (!left.isEmpty()) enter();
                return;
            }
            p.setPos(stand.getX() + .5, stand.getY() + 1, stand.getZ() + .5);
            p.setHealth(p.getMaxHealth());
            level.getChunkSource().move(p);
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) if (!level.hasChunk(p.chunkPosition().x + x, p.chunkPosition().z + z)) {
                LockSupport.parkNanos(3_000_000);
                return;
            }
            if (++wait < 40) return;
            if (wait > 40) {
                // The first world waits for the patch that comes by itself.
                if (!crops().isEmpty()) leave();
                else if (wait > 6000) {
                    wrong.add("nothing came by itself in " + ns);
                    leave();
                }
                return;
            }
            chests();
            List<BlockPos> made = crops();
            Set<Block> kinds = new HashSet<>();
            made.forEach(q -> kinds.add(level.getBlockState(q).getBlock()));
            if (made.size() < 10 || kinds.size() < 3) wrong.add("new land of " + ns + " has only " + made.size() + " wild crops of " + kinds);
            made.forEach(q -> level.setBlock(q, Blocks.AIR.defaultBlockState(), 18));
            int[] n = new int[3];
            Set<Block> back = new HashSet<>();
            for (int round = 0; round < 3; round++) {
                for (int i = 0; i < 300; i++) Forage.grow(p);
                n[round] = crops().size();
            }
            Map<String, Integer> each = new TreeMap<>();
            for (BlockPos q : crops()) {
                Block b = level.getBlockState(q).getBlock();
                back.add(b);
                each.merge(BuiltInRegistries.BLOCK.getKey(b).getPath(), 1, Integer::sum);
                if (!level.getBlockState(q).canSurvive(level, q)) wrong.add(b + " cannot stand at " + q.toShortString() + " in " + ns);
                if (Spawner.safe(level, q) || WorldSystem.ours(level, q.below())) wrong.add(b + " grows in a place of people at " + q.toShortString() + " in " + ns);
                if (q.distToCenterSqr(p.getX(), q.getY(), p.getZ()) < 20 * 20) wrong.add(b + " grows beside the player");
            }
            Worldkeepers.LOG.info("CROPS {} at {}: {} from the start, after all were picked {} then {} then {}: {}", ns, stand.toShortString(), made.size(), n[0], n[1], n[2], each);
            if (n[0] < 12 || back.size() < 3) wrong.add("only " + each + " came back in " + ns);
            // Two patches of a kind never stand in chunks that touch, so there is room for 25 around a player.
            if (n[2] > 3 * 25 * 4 || n[2] > n[1] * 1.3) wrong.add("no end in " + ns + ": " + Arrays.toString(n));
            crops().forEach(q -> level.setBlock(q, Blocks.AIR.defaultBlockState(), 18));
            if (!ns.equals("museum")) leave();
        }

        void chests() {
            Set<String> foods = new HashSet<>(Content.strings(food(ns), "meals"));
            foods.addAll(Content.strings(food(ns), "goods"));
            boolean stored = false;
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (var e : List.copyOf(level.getChunk(p.chunkPosition().x + x, p.chunkPosition().z + z).getBlockEntities().values())) {
                if (!(e instanceof ChestBlockEntity || e instanceof BarrelBlockEntity) || !(e instanceof RandomizableContainerBlockEntity c) || !c.isEmpty()) continue;
                boolean mine = !stored;
                if (mine) c.setItem(3, new ItemStack(Items.DIAMOND, 5));
                Boxes.look(p, c.getBlockPos());
                if (mine) {
                    stored = true;
                    if (c.countItem(Items.DIAMOND) != 5 || c.hasAnyMatching(i -> !i.isEmpty() && !i.is(Items.DIAMOND))) wrong.add("a chest with something in it was touched in " + ns);
                    continue;
                }
                // Piles are furniture and hold next to nothing.
                if (Arrays.stream(net.minecraft.core.Direction.values()).filter(d -> level.getBlockEntity(c.getBlockPos().relative(d)) instanceof RandomizableContainerBlockEntity).count() > 1) piles++;
                else boxes++;
                if (!c.isEmpty()) full++;
                if (c.hasAnyMatching(i -> foods.contains(BuiltInRegistries.ITEM.getKey(i.getItem()).toString()))) food++;
                c.clearContent();
                Boxes.look(p, c.getBlockPos());
                if (!c.isEmpty()) wrong.add("an emptied chest was filled again in " + ns);
            }
        }

        void leave() {
            server.getPlayerList().remove(p);
            p = null;
        }
    }
}
