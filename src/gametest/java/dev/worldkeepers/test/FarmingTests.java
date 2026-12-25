package dev.worldkeepers.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.li64.tide.Tide;
import com.li64.tide.data.fishing.FishData;
import com.li64.tide.data.fishing.selector.FishingEntry;
import com.li64.tide.data.minigame.FishCatchMinigame;
import com.li64.tide.registries.TideEntityTypes;
import com.li64.tide.registries.entities.misc.fishing.TideFishingHook;
import com.li64.tide.registries.items.TideFishingRodItem;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.farming.Farming;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tonicarter.farming.block.HarvesterBlock;
import net.tonicarter.farming.block.SprinklerBlock;
import net.tonicarter.farming.item.SickleItem;
import net.tonicarter.farming.item.TillerItem;
import net.tonicarter.farming.item.WateringCanItem;

import java.util.*;

/** Farming and fishing with the real mods: one tool of each kind, every crop, one fish of the plan in every world. */
public final class FarmingTests implements FabricGameTest {
    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    private static InteractionResult click(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack s) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        InteractionResult early = UseBlockCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, hit);
        return early != InteractionResult.PASS ? early : s.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    private static int count(ServerLevel level, BlockPos mid, int r, java.util.function.Predicate<BlockState> what) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(mid.offset(-r, 0, -r), mid.offset(r, 0, r))) if (what.test(level.getBlockState(q))) n++;
        return n;
    }

    private static void fill(ServerLevel level, BlockPos mid, int r, BlockState s) {
        for (BlockPos q : BlockPos.betweenClosed(mid.offset(-r, 0, -r), mid.offset(r, 0, r))) level.setBlock(q, s, 2);
    }

    private static void end(GameTestHelper t, ServerPlayer p, List<String> bad) {
        CombatTests.leave(p);
        bad.forEach(b -> Worldkeepers.LOG.error("failed: {}", b));
        t.assertTrue(bad.isEmpty(), bad.size() + " problems, first: " + (bad.isEmpty() ? "" : bad.getFirst()));
    }

    /** Numbers against the plan, and nothing wears out. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theToolsOfThePlan(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        int ours = 0;
        for (JsonElement kind : Content.list(Design.section("farming"), "steps")) for (JsonElement e : kind.getAsJsonArray().get(2).getAsJsonArray()) {
            JsonArray step = e.getAsJsonArray(), more = step.get(3).getAsJsonArray();
            String name = step.get(1).getAsString(), id = name.contains(":") ? name.replace("farm:", "tonifarming:") : step.get(0).getAsString() + ":" + name;
            int r = step.get(2).getAsInt();
            Item i = item(id);
            boolean right = i instanceof WateringCanItem c ? c.radius == r && c.capacity == more.get(0).getAsInt() && Math.round(c.chance * 100) == more.get(1).getAsInt()
                    : i instanceof TillerItem x ? x.radius == r : i instanceof SickleItem y ? y.radius == r
                    : block(id) instanceof SprinklerBlock s ? s.radius == r : block(id) instanceof HarvesterBlock h && h.radius == r && h.perCycle == more.get(0).getAsInt();
            if (!right) bad.add(id + " is not as in the plan");
            if (name.contains(":")) continue;
            ours++;
            if (new ItemStack(i).isDamageableItem()) bad.add(id + " wears out");
        }
        if (ours != 12) bad.add(ours + " tools of ours, not 12");
        var recipes = t.getLevel().getRecipeManager();
        var access = t.getLevel().registryAccess();
        Set<String> made = new HashSet<>();
        recipes.getRecipes().forEach(h -> made.add(BuiltInRegistries.ITEM.getKey(h.value().getResultItem(access).getItem()).toString()));
        for (String gone : List.of("golden_watering_can", "diamond_watering_can", "netherite_watering_can", "golden_sprinkler", "diamond_sprinkler", "diamond_tiller", "netherite_tiller", "diamond_sickle", "netherite_sickle", "diamond_harvester", "netherite_harvester", "guide_book"))
            if (made.contains("tonifarming:" + gone)) bad.add(gone + " still has a recipe");
        bad.forEach(b -> Worldkeepers.LOG.error("failed: {}", b));
        t.assertTrue(bad.isEmpty(), bad.size() + " problems, first: " + (bad.isEmpty() ? "" : bad.getFirst()));
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "farming_tools")
    public void oneToolOfEachKind(GameTestHelper t) {
        ServerPlayer p = player(t);
        ServerLevel level = t.getLevel();
        List<String> bad = new ArrayList<>();
        BlockPos ground = t.absolutePos(new BlockPos(4, 20, 4)), crop = ground.above();
        for (Block soil : Farming.SOILS) {
            fill(level, crop, 3, Blocks.AIR.defaultBlockState());
            fill(level, ground, 3, soil.defaultBlockState());
            click(p, level, ground, new ItemStack(item("workshop:tack_tiller")));
            int n = count(level, ground, 3, s -> s.getBlock() instanceof FarmBlock);
            if (n != 49) bad.add("the tiller made " + n + " of 49 fields out of " + soil);
        }
        for (String own : List.of("peat", "silt")) for (String crop1 : List.of("minecraft:wheat", "farmersdelight:onions", "buried_sun:sunwort_crop")) {
            level.setBlock(ground, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("regions_unexplored:" + own + "_farmland")).defaultBlockState(), 2);
            if (!BuiltInRegistries.BLOCK.get(ResourceLocation.parse(crop1)).defaultBlockState().canSurvive(level, crop)) bad.add(crop1 + " does not grow in " + own);
        }
        if (Farming.SOILS.size() < 10) bad.add("only " + Farming.SOILS.size() + " kinds of ground");
        fill(level, ground, 3, Blocks.FARMLAND.defaultBlockState());
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        fill(level, crop, 3, wheat.getStateForAge(3));
        ItemStack can = new ItemStack(item("workshop:tack_watering_can"));
        click(p, level, crop, can);
        if (((WateringCanItem) can.getItem()).water(can) != 399) bad.add("the can has " + ((WateringCanItem) can.getItem()).water(can) + " left, not 399");
        if (count(level, ground, 3, s -> s.getBlock() instanceof FarmBlock && s.getValue(FarmBlock.MOISTURE) == 7) != 49) bad.add("the can did not water 49 fields");
        fill(level, crop, 3, wheat.getStateForAge(7));
        click(p, level, crop, new ItemStack(item("workshop:tack_sickle")));
        int cut = count(level, crop, 3, s -> s.is(Blocks.WHEAT) && s.getValue(CropBlock.AGE) == 0);
        if (cut != 49) bad.add("the sickle took " + cut + " of 49");
        // Machines: a sprinkler beside water, a harvester with a chest on it.
        fill(level, crop, 3, wheat.getStateForAge(7));
        level.setBlockAndUpdate(crop, block("workshop:tack_harvester").defaultBlockState());
        level.setBlockAndUpdate(crop.above(), Blocks.CHEST.defaultBlockState());
        BlockPos spray = ground.offset(5, 0, 0);
        level.setBlockAndUpdate(spray.below(), Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(spray, block("workshop:tack_sprinkler").defaultBlockState());
        t.runAfterDelay(200, () -> {
            if (!level.getBlockState(spray).getValue(SprinklerBlock.ACTIVE)) bad.add("the sprinkler does not run");
            if (!(level.getBlockEntity(crop.above()) instanceof ChestBlockEntity chest) || chest.countItem(Items.WHEAT) < 40) bad.add("the harvester put too little into the chest");
            for (BlockPos q : List.of(crop, spray)) if (Block.getDrops(level.getBlockState(q), level, q, null).isEmpty()) bad.add(level.getBlockState(q) + " drops nothing");
            end(t, p, bad);
            t.succeed();
        });
    }

    /** Every crop of the plan ripens, and sickle and bare hand take it and plant it again. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "farming_crops")
    public void everyCrop(GameTestHelper t) {
        ServerPlayer p = player(t);
        ServerLevel level = t.getLevel();
        List<String> bad = new ArrayList<>();
        BlockPos ground = t.absolutePos(new BlockPos(4, 20, 4)), at = ground.above();
        int n = 0;
        for (String ns : Content.namespaces()) for (JsonObject b : Content.objects(Content.file(ns), "blocks")) {
            if (!Content.str(b, "shape", "").equals("crop")) continue;
            String id = Content.str(b, "id", "");
            n++;
            if (!(block(id) instanceof CropBlock crop)) {
                bad.add(id + " is no crop");
                continue;
            }
            List<String> own = Content.strings(b, "ground");
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(ground, (Content.flag(b, "only", false) ? block(own.getFirst()) : Blocks.FARMLAND).defaultBlockState(), 2);
            level.setBlockAndUpdate(at, crop.getStateForAge(0));
            for (int i = 0; i < 20000 && level.getBlockState(at).is(crop) && !crop.isMaxAge(level.getBlockState(at)); i++) level.getBlockState(at).randomTick(level, at, level.random);
            if (id.equals("bone_orchard:giants_seed_crop")) {
                level.setBlockAndUpdate(at, block("bone_orchard:giant_pumpkin").defaultBlockState());
                take(p, level, at, new ItemStack(item("workshop:tack_sickle")), id + " sickle", "bone_orchard:giant_pumpkin", crop, bad);
                level.setBlockAndUpdate(at, block("bone_orchard:giant_pumpkin").defaultBlockState());
                take(p, level, at, ItemStack.EMPTY, id + " hand", "bone_orchard:giant_pumpkin", crop, bad);
                continue;
            }
            if (!level.getBlockState(at).is(crop) || !crop.isMaxAge(level.getBlockState(at))) bad.add(id + " does not ripen: " + level.getBlockState(at));
            for (ItemStack tool : List.of(new ItemStack(item("workshop:tack_sickle")), ItemStack.EMPTY)) {
                level.setBlockAndUpdate(at, crop.getStateForAge(crop.getMaxAge()));
                take(p, level, at, tool, id + (tool.isEmpty() ? " hand" : " sickle"), BuiltInRegistries.ITEM.getKey(crop.asItem()).toString(), crop, bad);
            }
        }
        if (n != 11) bad.add(n + " crops, not 11");
        end(t, p, bad);
        t.succeed();
    }

    private static void take(ServerPlayer p, ServerLevel level, BlockPos at, ItemStack tool, String what, String gives, CropBlock crop, List<String> bad) {
        AABB near = new AABB(at).inflate(6);
        level.getEntitiesOfClass(ItemEntity.class, near).forEach(ItemEntity::discard);
        click(p, level, at, tool);
        if (level.getEntitiesOfClass(ItemEntity.class, near).stream().noneMatch(e -> e.getItem().is(item(gives)))) bad.add(what + ": nothing comes out");
        if (!level.getBlockState(at).equals(crop.getStateForAge(0))) bad.add(what + ": not planted again but " + level.getBlockState(at));
    }

    /** All our fish are known to Tide, and nobody has a second recipe for a rod. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void tideKnowsOurFish(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (JsonObject g : Content.objects(Content.file("trades"), "gear")) if (Content.str(g, "kind", "").equals("fish")) {
            String id = Content.str(g, "id", ""), plan = Content.str(g, "ns", "") + ":" + id.split(":")[1];
            n++;
            if (FishData.get(item(id)).isEmpty() && FishData.get(item(plan)).isEmpty()) bad.add(id);
        }
        if (n != 77) bad.add(n + " fish, not 77");
        t.getLevel().getRecipeManager().getRecipes().forEach(h -> {
            if (h.id().getNamespace().equals("tide") && h.id().getPath().endsWith("_rod_smithing")) bad.add(h.id() + " is still there");
        });
        bad.forEach(b -> Worldkeepers.LOG.error("failed: {}", b));
        t.assertTrue(bad.isEmpty(), bad.size() + " problems, first: " + (bad.isEmpty() ? "" : bad.getFirst()));
        t.succeed();
    }

    /** Every rod of Tide, the ordinary one included, is as good as new after a thousand casts and says nothing about it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "farming_rods")
    public void noRodWearsOut(GameTestHelper t) {
        ServerPlayer p = player(t);
        List<String> bad = new ArrayList<>();
        int n = 0;
        for (Item i : BuiltInRegistries.ITEM) if (i instanceof TideFishingRodItem) {
            n++;
            ItemStack s = new ItemStack(i);
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            s.hurtAndBreak(1000, p, EquipmentSlot.MAINHAND);
            if (s.isEmpty() || s.isDamaged()) bad.add(i + " wears out");
            if (s.getTooltipLines(Item.TooltipContext.of(t.getLevel()), p, TooltipFlag.NORMAL).stream().anyMatch(l -> l.getContents() instanceof TranslatableContents c && c.getKey().equals("item.unbreakable"))) bad.add(i + " has the extra line");
        }
        if (n != 14) bad.add(n + " rods, not 14");
        end(t, p, bad);
        t.succeed();
    }

    /** With a real hook in the real world: the fish of the plan comes up in its water with its rod, and never with another where it needs one. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "farming_fish")
    public void oneFishOfThePlanInEveryWorld(GameTestHelper t) {
        ServerPlayer p = player(t);
        List<String> bad = new ArrayList<>();
        int[] n = {0};
        // The third lesson counts different fish. It is done after three, so it starts anew for each.
        Runnable lesson = () -> {
            Keeper.of(p).sub("trades").putInt("finder", 2);
            Keeper.of(p).sub("trades").remove("finder_seen");
        };
        List<String> worlds = List.copyOf(Design.section("worlds").keySet());
        // A world each, with a rest between them: every one is made anew with its real ground and buildings.
        for (int i = 0; i < worlds.size(); i++) {
            String ns = worlds.get(i);
            t.runAfterDelay(1 + i * 5L, () -> {
                ServerLevel level = EmptyThroneTests.open(t.getLevel().getServer(), ns);
                for (JsonObject r : Content.objects(Design.world(ns), "raws")) if (Content.str(r, "kind", "").equals("fish")) {
                    String id = Content.str(r, "id", ""), rod = Content.strings(r, "need").stream().filter(x -> x.endsWith("_fishing_rod")).findFirst().orElse("");
                    n[0]++;
                    lesson.run();
                    try {
                        String wrong = fish(p, level, ns, id, rod.isEmpty() ? "minecraft:fishing_rod" : rod, 60);
                        if (!wrong.isEmpty()) bad.add(id + ": " + wrong);
                        else if (!Keeper.of(p).sub("trades").getCompound("finder_seen").contains(id)) bad.add(id + " is not counted");
                        if (!rod.isEmpty() && fish(p, level, ns, id, rod.contains("netherite") ? "tide:diamond_fishing_rod" : "tide:netherite_fishing_rod", 25).isEmpty()) bad.add(id + " also bites on another rod");
                    } catch (RuntimeException e) {
                        Worldkeepers.LOG.error("{}", id, e);
                        bad.add(id + ": " + e);
                    }
                }
                try {
                    others(p, level, ns, bad);
                } catch (RuntimeException e) {
                    Worldkeepers.LOG.error("{}", ns, e);
                    bad.add(ns + ": " + e);
                }
                if (level != t.getLevel()) EmptyThroneTests.close(level);
            });
        }
        t.runAfterDelay(worlds.size() * 5L + 10, () -> {
            if (n[0] != 15) bad.add(n[0] + " fish of the plan, not 15");
            end(t, p, bad);
            t.succeed();
        });
    }

    /** Every other fish of a world can bite in each kind of water it has: water, its own ground, over an edge, in the sky. */
    private static void others(ServerPlayer p, ServerLevel level, String ns, List<String> bad) {
        JsonObject water = Content.get("gear", "trades:" + ns);
        List<String> kinds = new ArrayList<>(List.of("water"));
        for (String b : Content.strings(water, "on")) kinds.add(b);
        if (Content.flag(water, "drop", false)) kinds.add("edge");
        if (Content.flag(water, "sky", false)) kinds.add("sky");
        Set<String> want = new TreeSet<>();
        for (JsonObject g : Content.objects(Content.file("trades"), "gear")) if (Content.str(g, "kind", "").equals("fish") && Content.str(g, "ns", "").equals(ns) && Content.str(g, "id", "").startsWith("trades:")) want.add(Content.str(g, "id", ""));
        BlockPos at = new BlockPos(200, level.getMaxBuildHeight() - 40, 200);
        level.getChunk(at);
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        p.setItemInHand(InteractionHand.MAIN_HAND, rod);
        for (String kind : kinds) {
            boolean air = kind.equals("edge") || kind.equals("sky");
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -3, -4), at.offset(4, 8, 4))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            if (kind.equals("edge")) for (int y = level.getMinBuildHeight(); y < at.getY(); y++) level.setBlock(at.atY(y), Blocks.AIR.defaultBlockState(), 2);
            if (!air) {
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -3, -4), at.offset(4, 0, 4))) level.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, -2, -3), at.offset(3, 0, 3))) level.setBlock(q, kind.equals("water") ? Blocks.WATER.defaultBlockState() : block(kind).defaultBlockState(), 2);
            }
            p.moveTo(at.getX() + .5, at.getY() + (kind.equals("edge") ? 8 : kind.equals("sky") ? -8 : 2), at.getZ() + .5, 0, 0);
            TideFishingHook hook = new TideFishingHook(TideEntityTypes.FISHING_BOBBER, p, level, 0, 0, 1, rod);
            hook.setPos(at.getX() + .5, at.getY() + (air ? .8 : kind.equals("water") ? .8 : 1.5), at.getZ() + .5);
            hook.setDeltaMovement(Vec3.ZERO);
            try {
                for (int i = 0; i < 60 && !hook.isRemoved(); i++) hook.tick();
                String medium = hook.isRemoved() || hook.getCurrentMedium() == null ? "nothing" : hook.getCurrentMedium().id().getPath();
                if (!medium.equals(air || kind.equals("water") ? kind : "ground")) {
                    bad.add(ns + ": the hook does not swim in " + kind + " but in " + medium);
                    continue;
                }
                Map<FishingEntry, Double> can = new HashMap<>();
                Tide.FISHING_MANAGER.getFishSelector().getResult(hook.getContext(), can, e -> true);
                Set<String> missing = new TreeSet<>(want);
                can.keySet().forEach(e -> missing.remove(e instanceof FishData d ? BuiltInRegistries.ITEM.getKey(d.fish().value()).toString() : ""));
                if (!missing.isEmpty()) bad.add(ns + " in " + kind + ": never bites " + missing);
                if (kind.equals("sky") && hook.getY() < p.getEyeY() + 4) bad.add("the hook fell out of the sky");
                if (air) {
                    // Half a minute with a fish on the line, as long as the little game may last.
                    double y = hook.getY();
                    for (int i = 0; i < 900 && !hook.isRemoved() && !hook.isFishHooked(); i++) hook.tick();
                    hook.setMinigameActive(true);
                    for (int i = 0; i < 600 && !hook.isRemoved(); i++) hook.tick();
                    if (hook.isRemoved() || !hook.isFishHooked() || Math.abs(hook.getY() - y) > 2) bad.add(ns + ": a fish pulls the hook out of the " + kind + ", from " + y + " to " + hook.getY());
                }
            } finally {
                if (!hook.isRemoved()) hook.discard();
                p.fishing = null;
            }
        }
    }

    /** Empty when the fish was landed within so many bites. */
    private static String fish(ServerPlayer p, ServerLevel level, String ns, String id, String rodId, int bites) {
        JsonObject data = data(id);
        String in = Content.str(data, "in", "water"), place = Content.str(Content.objects(Design.world(ns), "raws").stream().filter(r -> Content.str(r, "id", "").equals(id)).findFirst().orElseThrow(), "where", "");
        BlockPos at = spot(level, ns, place);
        level.getChunk(at);
        if (!in.equals("edge")) for (BlockPos q : BlockPos.betweenClosed(at.offset(-4, -3, -4), at.offset(4, 0, 4))) level.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, -2, -3), at.offset(3, 6, 3))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        if (in.equals("edge")) for (int y = level.getMinBuildHeight(); y < at.getY() + 7; y++) level.setBlock(at.atY(y), Blocks.AIR.defaultBlockState(), 2);
        else for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, -2, -3), at.offset(3, 0, 3)))
            level.setBlock(q, switch (in) {
                case "lava" -> Blocks.LAVA.defaultBlockState();
                case "ground" -> block("buried_sun:sunstream").defaultBlockState();
                default -> Blocks.WATER.defaultBlockState();
            }, 2);
        ItemStack rod = new ItemStack(item(rodId));
        p.setItemInHand(InteractionHand.MAIN_HAND, rod);
        // The hook lies in that world, the angler only has to be close enough by the numbers.
        p.moveTo(at.getX() + .5, at.getY() + (in.equals("edge") ? 8 : 2), at.getZ() + .5, 0, 0);
        TideFishingHook hook = new TideFishingHook(TideEntityTypes.FISHING_BOBBER, p, level, 0, 0, 1, rod);
        hook.setPos(at.getX() + .5, at.getY() + .8, at.getZ() + .5);
        hook.setDeltaMovement(Vec3.ZERO);
        Set<String> came = new TreeSet<>();
        boolean was = false;
        try {
            for (int i = 0, n = 0; i < 90000 && n < bites; i++) {
                hook.tick();
                if (hook.isRemoved()) return "the hook is gone after " + i + " ticks at " + hook.position().subtract(at.getCenter()) + ", " + came;
                boolean now = hook.isFishHooked();
                if (now && !was) {
                    n++;
                    hook.getHookedItems().forEach(s -> came.add(BuiltInRegistries.ITEM.getKey(s.getItem()).toString()));
                    if (hook.getHookedItems().stream().anyMatch(s -> s.is(item(id)))) {
                        FishCatchMinigame.create(p).onWin(false);
                        return level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(12), e -> e.getItem().is(item(id))).isEmpty() && level.isLoaded(at) && !hook.isRemoved() ? "won, but nothing came up" : "";
                    }
                }
                was = now;
            }
            return "never bites, only " + came;
        } finally {
            if (!hook.isRemoved()) hook.discard();
            p.fishing = null;
        }
    }

    private static JsonObject data(String id) {
        ResourceLocation r = ResourceLocation.parse(id);
        try (var in = FarmingTests.class.getResourceAsStream("/data/tide/fishing/fish/worldkeepers/" + r.getNamespace() + "/" + r.getPath() + ".json")) {
            return com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(Objects.requireNonNull(in, id))).getAsJsonObject().getAsJsonArray("conditions").get(0).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Above the place of the plan, high enough to be free. */
    private static BlockPos spot(ServerLevel level, String ns, String place) {
        JsonObject plan = Content.objects(Design.world(ns), "places").stream().filter(q -> Content.str(q, "id", "").equals(place)).findFirst().orElse(new JsonObject());
        List<String> names = List.of(Content.str(plan, "name", "-"), Content.str(plan, "was", "-"));
        var site = WorldSystem.sites(level.getServer(), ns).stream().filter(q -> q.id().equals(ns + ":" + place) || names.contains(Content.str(q.json(), "name", ""))).findFirst();
        if (site.isPresent()) return site.get().center().atY(Math.min(site.get().box().maxY(), level.getMaxBuildHeight() - 20));
        BlockPos point = WorldSystem.find(level.getServer(), ns + ":" + place);
        if (point != null) return point;
        // Some places are areas of their world.
        for (int r = 0; r < 1600; r += 48) for (int x = -r; x <= r; x += 48) for (int z = -r; z <= r; z += 48) {
            if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
            JsonObject zone = WorldSystem.zone(level, new BlockPos(x, 150, z));
            if (zone != null && names.contains(Content.str(zone, "name", ""))) return new BlockPos(x, 150, z);
        }
        return new BlockPos(8, 150, 8);
    }
}
