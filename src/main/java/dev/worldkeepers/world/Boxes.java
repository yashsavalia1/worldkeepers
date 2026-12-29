package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.world.Plan.Place;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Small finds in the chests and barrels our buildings are furnished with. Each is looked at once, when a player first opens or breaks it, and is an ordinary box from then on. */
public final class Boxes {
    /** A trade: words in the name of the room, blocks that speak for it and how much, and what lies there as "id least most". */
    private record Trade(Pattern room, Map<String, Double> blocks, List<String> things) {}

    private static final List<Trade> TRADES = new ArrayList<>();
    private static final Trade FORT, CELLAR, STORE;

    static {
        trade("kitchen|mess|cheese|cake|feast|tea", "smoker 3 stove 3 cooking_pot 2 cutting_board 2 skillet 2 cake 2 table_pie 1 onion_crate 1 furnace 1 campfire 1",
                "bread 1 3", "bread 1 2", "wheat 2 5", "egg 1 4", "carrot 1 3", "potato 1 4", "beetroot 1 3", "apple 1 2", "sugar 1 3", "bowl 1 2", "farmersdelight:onion 1 2", "farmersdelight:tomato 1 2");
        trade("smith|forge|gun|armor|chain|wheel_store|headframe", "anvil 3 blast_furnace 3 forge 3 smithing_table 2 armor_rack 2 grindstone 1 iron_block 1 mechanical_press 1",
                "coal 2 5", "coal 1 4", "iron_nugget 2 7", "iron_nugget 2 5", "charcoal 1 3", "flint 1 3", "stick 2 5", "raw_iron 1 2");
        trade("wool|needle|net_store|sewing|coat|costume", "loom 4 thread_peg 2 costume_stand 2 white_wool 1 orange_wool 1 red_wool 1 yellow_wool 1 blue_wool 1 light_blue_wool 1 pink_wool 1 brown_wool 1",
                "string 1 4", "string 1 3", "white_wool 1 3", "brown_wool 1 2", "leather 1 2", "red_dye 1 2", "blue_dye 1 2");
        trade("library|office|desk|shelves|ink", "bookshelf 2 chiseled_bookshelf 2 lectern 2 cartography_table 3 filing_drawer 2",
                "paper 2 6", "paper 1 4", "book 1 2", "feather 1 3", "feather 1 2", "ink_sac 1 2", "candle 1 2");
        trade("fish|harbour|dock|basin|sea_door|ferry", "water_cauldron 2.5 wet_boards 2 standing_water 2 dried_kelp_block 2",
                "FISH 1 2", "cod 1 3", "cod 1 2", "salmon 1 2", "string 1 3", "dried_kelp 1 4", "fishing_rod 1 1");
        trade("barn|cow|hay|seed|stable|orchard|farm", "hay_block 2 composter 1.5 farmland 1 rail 1 clipped_hedge 1",
                "wheat 2 6", "wheat 1 4", "wheat_seeds 2 6", "carrot 1 4", "beetroot_seeds 1 4", "bone_meal 1 3", "apple 1 2", "leather 1 1");
        trade("bunk|barracks|inn|bedroom", "_bed 3 _quilt 1",
                "candle 1 3", "candle 1 2", Marks.COPPER + " 1 3", "paper 1 3", "string 1 2", "apple 1 2", "leather 1 1", "book 1 1");
        trade("herb|moss|jars", "brewing_stand 3 flower_pot 1 potted_ 1 decorated_pot 1",
                "glass_bottle 1 3", "sugar 1 3", "poppy 1 3", "dandelion 1 3", "brown_mushroom 1 3", "honeycomb 1 2", "wheat_seeds 1 4");
        trade("tool|spade|shed|spring|loot_store|drawers", "crafting_table 1.5 stonecutter 2 fletching_table 2 packing_crate 1 rope_beam 1",
                "stick 2 8", "stick 2 5", "torch 2 5", "oak_planks 2 6", "string 1 3", "flint 1 3", "coal 1 3");
        FORT = new Trade(null, Map.of(), List.of("arrow 3 8", "arrow 2 6", "bread 1 3", "torch 2 6", "bone 1 4"));
        CELLAR = new Trade(null, Map.of(), List.of("potato 1 4", "potato 1 3", "glass_bottle 1 2", "stick 2 6"));
        STORE = new Trade(null, Map.of(), List.of("torch 2 5", "stick 2 6", "bread 1 2", "apple 1 2", "string 1 3", "coal 1 3", "paper 1 3", "leather 1 1"));
    }

    private Boxes() {}

    private static void trade(String room, String blocks, String... things) {
        Map<String, Double> of = new LinkedHashMap<>();
        String[] b = blocks.split(" ");
        for (int i = 0; i < b.length; i += 2) of.put(b[i], Double.valueOf(b[i + 1]));
        TRADES.add(new Trade(Pattern.compile(room), of, List.of(things)));
    }

    static boolean box(BlockState s) {
        return s.getBlock() instanceof ChestBlock || s.getBlock() instanceof BarrelBlock;
    }

    /** A player opens or breaks this. Nothing happens to a box of theirs, to one with something in it, or a second time. */
    public static void look(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        BlockState state = level.getBlockState(pos);
        Plan plan = Plan.of(level);
        if (plan == null || !box(state)) return;
        List<BlockPos> halves = new ArrayList<>(List.of(pos));
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) halves.add(pos.relative(ChestBlock.getConnectedDirection(state)));
        boolean empty = halves.stream().allMatch(h -> level.getBlockEntity(h) instanceof Container c && !(c instanceof net.minecraft.world.RandomizableContainer r && r.getLootTable() != null) && c.isEmpty());
        halves.removeIf(h -> plan.done.contains(key(h)) || !ours(plan, h, level.getBlockState(h)));
        if (halves.isEmpty()) return;
        halves.forEach(h -> plan.done.add(key(h)));
        plan.setDirty();
        BlockPos at = Collections.min(halves);
        if (!empty) return;
        List<ItemStack> found = new ArrayList<>(things(level::getBlockState, at, level.getSeed(), plan.ns, room(level, plan, at)));
        if (pile(level::getBlockState, at) < 3) found.add(dev.worldkeepers.dungeon.Finds.food(plan.ns, RandomSource.create(Rnd.mix(level.getSeed() ^ ~at.asLong()))));
        Container c = (Container) level.getBlockEntity(at);
        RandomSource random = RandomSource.create(level.getSeed() ^ at.asLong());
        for (ItemStack s : found) {
            int slot = random.nextInt(c.getContainerSize());
            while (!c.getItem(slot).isEmpty()) slot = (slot + 1) % c.getContainerSize();
            c.setItem(slot, s);
        }
        c.setChanged();
    }

    private static String key(BlockPos pos) {
        return "box@" + pos.asLong();
    }

    /** Drawn just like this in one of our buildings, not put there by a player, and nothing a mark speaks for. */
    private static boolean ours(Plan plan, BlockPos pos, BlockState is) {
        if (!box(is) || plan.placed.contains(pos.asLong())) return false;
        Spread.Spot spot = Spread.at(plan.level, pos);
        if (spot != null && spot.mark(pos) != null) return false;
        int off = pos.getX() - Spread.awake(plan.level, pos).getX();
        BlockPos at = pos.west(off);
        Set<Place> here = new LinkedHashSet<>(plan.chunk(at.getX() >> 4, at.getZ() >> 4));
        if (spot != null) here.addAll(spot.places());
        for (Place q : here) {
            if (!q.site().box().isInside(at)) continue;
            BlockPos rel = at.subtract(q.site().center()), in = Build.turn(rel.getX(), rel.getY(), rel.getZ(), Build.back(q.site().rotation()));
            List<Build> layers = new ArrayList<>();
            layers.add(off > 0 ? q.mirror() : q.build());
            if (off == 0) for (Plan.Step s : plan.logs.getOrDefault(q.site().id(), List.of())) if (s.kind().equals("put")) layers.add(Build.get(s.arg()));
            for (Build b : layers) {
                BlockState drawn = b == null ? null : b.at(in, q.site().rotation());
                if (drawn == null || drawn.getBlock() != is.getBlock()) continue;
                return b.marks.stream().noneMatch(m -> m.at().equals(in) && m.key().matches("(chest|extra|search|item|collect).*"));
            }
        }
        return false;
    }

    /** What the place and the room are called, as far as they have a name. */
    private static String room(ServerLevel level, Plan plan, BlockPos pos) {
        Spread.Spot spot = Spread.at(level, pos);
        if (spot != null) return spot.place() + " " + spot.rooms().stream().filter(r -> r.box().isInside(pos)).map(Spread.Room::id).findFirst().orElse("");
        BlockPos at = Spread.awake(level, pos);
        return plan.chunk(at.getX() >> 4, at.getZ() >> 4).stream().filter(q -> q.site().box().isInside(at)).map(q -> q.site().id()).findFirst().orElse("");
    }

    /** What lies in the box here, the same every time. About half of the single chests and one barrel in six have something, piles almost never. */
    static List<ItemStack> things(Function<BlockPos, BlockState> world, BlockPos pos, long seed, String ns, String room) {
        RandomSource random = RandomSource.create(Rnd.mix(seed ^ Rnd.mix(pos.asLong() + ns.hashCode())));
        double chance = pile(world, pos) > 2 ? .03 : world.apply(pos).getBlock() instanceof ChestBlock ? .5 : 1 / 6.;
        if (random.nextDouble() >= chance) return List.of();
        List<String> pool = trade(world, pos, room).things, local = raws(ns, "crop|plant|drop"), fish = raws(ns, "fish");
        Map<String, ItemStack> out = new LinkedHashMap<>();
        double r = random.nextDouble();
        for (int n = r < .45 ? 1 : r < .8 ? 2 : 3; n > 0; n--) {
            // Now and then something this world is known for.
            String[] row = (!local.isEmpty() && random.nextInt(4) == 0 ? local.get(random.nextInt(local.size())) + " 1 2" : pool.get(random.nextInt(pool.size()))).split(" ");
            if (row[0].equals("FISH")) row[0] = fish.isEmpty() ? "cod" : fish.get(random.nextInt(fish.size()));
            ResourceLocation id = ResourceLocation.parse(row[0]);
            int least = Integer.parseInt(row[1]), count = least + random.nextInt(Integer.parseInt(row[2]) - least + 1);
            if (BuiltInRegistries.ITEM.containsKey(id)) out.putIfAbsent(row[0], new ItemStack(BuiltInRegistries.ITEM.get(id), count));
        }
        return List.copyOf(out.values());
    }

    /** How many boxes touch each other here, three is the most it counts. */
    private static int pile(Function<BlockPos, BlockState> world, BlockPos pos) {
        Set<BlockPos> seen = new LinkedHashSet<>(List.of(pos));
        for (BlockPos p : List.of(pos.above(), pos.below(), pos.north(), pos.south(), pos.east(), pos.west())) if (box(world.apply(p)) && seen.add(p) && seen.size() > 2) return 3;
        if (seen.size() == 2) {
            BlockPos other = List.copyOf(seen).get(1);
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) if (box(world.apply(other.relative(d))) && seen.add(other.relative(d))) return 3;
        }
        return seen.size();
    }

    private static Trade trade(Function<BlockPos, BlockState> world, BlockPos pos, String room) {
        if (room.startsWith("firstmark/fort")) return FORT;
        if (room.startsWith("firstmark/cellar")) return CELLAR;
        double[] score = new double[TRADES.size()];
        Map<String, Double> near = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 2, 4))) {
            BlockState s = world.apply(p);
            if (!s.isAir()) near.merge(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), 1. / (2 + p.distManhattan(pos)), Math::max);
        }
        for (int i = 0; i < score.length; i++) {
            Trade t = TRADES.get(i);
            if (t.room.matcher(room).find()) score[i] += 1;
            for (var word : t.blocks.entrySet()) {
                boolean part = word.getKey().startsWith("_") || word.getKey().endsWith("_");
                score[i] += word.getValue() * (part ? near.entrySet().stream().filter(e -> e.getKey().contains(word.getKey())).mapToDouble(Map.Entry::getValue).max().orElse(0) : near.getOrDefault(word.getKey(), 0.));
            }
        }
        int best = 0;
        for (int i = 1; i < score.length; i++) if (score[i] > score[best]) best = i;
        return score[best] < .2 ? STORE : TRADES.get(best);
    }

    /** What anybody can pick, hunt or fish in a world. Its metals, keys and boss parts are other kinds, and what needs a better tool or seed is left out. */
    private static List<String> raws(String ns, String kinds) {
        return Content.objects(Design.world(ns), "raws").stream().filter(r -> Content.str(r, "kind", "").matches(kinds) && Content.list(r, "need").isEmpty()).map((JsonObject r) -> Content.str(r, "id", "")).toList();
    }
}
