package dev.worldkeepers.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.world.Boxes;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

import java.util.*;
import java.util.function.BiPredicate;

import static dev.worldkeepers.core.Content.*;

/** Everything in the content sections blocks, items, recipes and loot. */
public final class BlockSystem {
    /** Content of every block registered here. Stairs, slabs and walls share the entry of their base block. */
    public static final Map<Block, JsonObject> DEFS = new IdentityHashMap<>();
    /** How much of the fall a block gives back. */
    public static final Map<Block, Float> BOUNCE = new IdentityHashMap<>();
    /** The liquids of the plan with their colour. */
    public static final Map<Liquid, Integer> LIQUIDS = new LinkedHashMap<>();
    public static final Set<Block> CLIMB = Collections.newSetFromMap(new IdentityHashMap<>());
    public static final Map<String, SoundType> SOUNDS = new HashMap<>();
    private static final Map<String, JsonArray> LOOT = new HashMap<>();
    private static final Set<String> SEE_THROUGH = Set.of("pane", "door", "ladder", "leaves", "plant", "tall_plant", "prop", "giant");
    /** Blocks that give nothing without the right tool. Everything softer always drops. */
    private static final Set<SoundType> HARD = Set.of(SoundType.STONE, SoundType.METAL, SoundType.DEEPSLATE, SoundType.COPPER, SoundType.BASALT, SoundType.TUFF, SoundType.NETHER_BRICKS, SoundType.CALCITE);

    static {
        Object[] s = {"stone", SoundType.STONE, "wood", SoundType.WOOD, "gravel", SoundType.GRAVEL, "dirt", SoundType.GRAVEL, "grass", SoundType.GRASS, "leaves", SoundType.GRASS, "plant", SoundType.GRASS,
                "metal", SoundType.METAL, "glass", SoundType.GLASS, "ice", SoundType.GLASS, "wool", SoundType.WOOL, "cloth", SoundType.WOOL, "felt", SoundType.WOOL, "sand", SoundType.SAND, "snow", SoundType.SNOW,
                "ladder", SoundType.LADDER, "anvil", SoundType.ANVIL, "slime", SoundType.SLIME_BLOCK, "honey", SoundType.HONEY_BLOCK, "bamboo", SoundType.BAMBOO, "vine", SoundType.VINE, "crop", SoundType.CROP,
                "lantern", SoundType.LANTERN, "roots", SoundType.ROOTS, "fungus", SoundType.FUNGUS, "soul_sand", SoundType.SOUL_SAND, "basalt", SoundType.BASALT, "netherrack", SoundType.NETHERRACK, "bone", SoundType.BONE_BLOCK,
                "chain", SoundType.CHAIN, "candle", SoundType.CANDLE, "wax", SoundType.CANDLE, "amethyst", SoundType.AMETHYST, "crystal", SoundType.AMETHYST, "tuff", SoundType.TUFF, "calcite", SoundType.CALCITE, "chalk", SoundType.CALCITE,
                "copper", SoundType.COPPER, "moss", SoundType.MOSS, "mud", SoundType.MUD, "deepslate", SoundType.DEEPSLATE, "sculk", SoundType.SCULK, "froglight", SoundType.FROGLIGHT, "nether_bricks", SoundType.NETHER_BRICKS,
                "bricks", SoundType.NETHER_BRICKS, "paper", SoundType.CHERRY_LEAVES, "web", SoundType.COBWEB, "cobweb", SoundType.COBWEB, "netherite", SoundType.NETHERITE_BLOCK, "cherry_wood", SoundType.CHERRY_WOOD, "coral", SoundType.CORAL_BLOCK};
        for (int i = 0; i < s.length; i += 2) SOUNDS.put((String) s[i], (SoundType) s[i + 1]);
    }

    private BlockSystem() {}

    public static void init() {
        each("blocks", (ns, b) -> {
            if (str(b, "shape", "").equals("crop")) block(str(b, "id", ""), b, new Shapes.Crop(props(b, "plant").randomTicks(), b));
        });
        each("blocks", (ns, b) -> {
            if (!str(b, "shape", "").equals("crop")) register(b);
        });
        each("items", (ns, i) -> item(i));
        for (String ns : namespaces()) {
            obj(file(ns), "loot").entrySet().forEach(e -> LOOT.put(e.getKey(), e.getValue().getAsJsonArray()));
            tab(ns);
        }
        PayloadTypeRegistry.playS2C().register(Note.TYPE, Note.CODEC);
        LootChest.init();
        UseBlockCallback.EVENT.register(BlockSystem::useBlock);
        // Last, so that a block with an answer of its own has given it.
        ResourceLocation last = Worldkeepers.id("blocks_last");
        AttackBlockCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, last);
        AttackBlockCallback.EVENT.register(last, (player, level, hand, pos, side) -> {
            if (player instanceof ServerPlayer p) struck(p, pos);
            return InteractionResult.PASS;
        });
        // What a place needs to work stays there. What a player has put down is theirs.
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
            if (player.isCreative() || !works(state) || !(level instanceof ServerLevel l) || !WorldSystem.ours(l, pos)) return true;
            player.displayClientMessage(Component.literal("That belongs here. Somebody still needs it."), true);
            return false;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(BlockSystem::step));
    }

    // ---- for everybody

    /** A solid block that does something when it is used. Soft ones, like a dust sheet, are there to be torn off. */
    static boolean works(BlockState state) {
        JsonObject def = DEFS.get(state.getBlock());
        return def != null && !str(def, "use", "").isEmpty() && num(def, "hard", 1.5) >= 1;
    }

    /** "museum:1" when only a tool with that upgrade of that world mines this, else "". */
    public static String toolNeed(BlockState state) {
        JsonObject def = DEFS.get(state.getBlock());
        return def == null ? "" : str(def, "need", "");
    }

    /** "ns:item*4" to a stack. Empty and logged when there is no such item. */
    public static ItemStack stack(String text) {
        int star = text.indexOf('*');
        ResourceLocation id = ResourceLocation.tryParse(star < 0 ? text : text.substring(0, star));
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            Worldkeepers.LOG.error("No such item: {}", text);
            return ItemStack.EMPTY;
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(id), star < 0 ? 1 : Integer.parseInt(text.substring(star + 1)));
    }

    /** Recipes made at {@code hand} or {@code cook}. Works on both sides. */
    public static List<Recipes.Recipe> recipes(String at) {
        return Recipes.all().stream().filter(r -> r.at().equals(at)).toList();
    }

    /** Rolls a loot list from content. luck 0 is normal, 1 makes everything a quarter more likely. Never empty for a list that exists. */
    public static List<ItemStack> loot(ServerLevel level, String lootId, float luck) {
        JsonArray list = LOOT.get(lootId);
        List<ItemStack> out = new ArrayList<>();
        if (list == null) {
            Worldkeepers.LOG.error("No such loot: {}", lootId);
            return out;
        }
        RandomSource random = level.random;
        JsonArray best = null;
        for (JsonElement e : list) {
            JsonArray row = e.getAsJsonArray();
            if (best == null || row.get(3).getAsDouble() > best.get(3).getAsDouble()) best = row;
            if (random.nextDouble() < row.get(3).getAsDouble() * (1 + .25 * luck)) add(out, row, random);
        }
        if (out.isEmpty() && best != null) add(out, best, random);
        return out;
    }

    private static void add(List<ItemStack> out, JsonArray row, RandomSource random) {
        int min = row.get(1).getAsInt(), max = Math.max(min, row.get(2).getAsInt());
        ItemStack all = stack(row.get(0).getAsString());
        int n = Math.max(1, min + random.nextInt(max - min + 1));
        while (n > 0 && !all.isEmpty()) {
            int k = Math.min(n, all.getMaxStackSize());
            out.add(all.copyWithCount(k));
            n -= k;
        }
    }

    /** Puts a loot chest here, or turns the chest or barrel that already stands here into one. Every player finds their own content once. */
    public static void chest(ServerLevel level, BlockPos pos, Direction facing, String lootId) {
        LootChest.place(level, pos, facing, lootId);
    }

    /** Short text goes above the hotbar, longer text onto a sheet of paper. */
    public static void note(ServerPlayer player, String title, String text) {
        if (title.isEmpty() && text.length() <= 70) player.displayClientMessage(Component.literal(text), true);
        else Fx.send(player, new Note(title, text));
    }

    // ---- registration

    private static void register(JsonObject b) {
        String id = str(b, "id", ""), shape = str(b, "shape", "cube");
        Block base = add(id, b, create(b, shape));
        if (!shape.equals("set")) return;
        add(id + "_stairs", b, new StairBlock(base.defaultBlockState(), props(b, shape)));
        add(id + "_slab", b, new SlabBlock(props(b, shape)));
        add(id + "_wall", b, new WallBlock(props(b, shape).forceSolidOn()));
    }

    private static Block add(String id, JsonObject b, Block block) {
        ResourceLocation key = ResourceLocation.parse(id);
        block(id, b, block);
        Item.Properties p = new Item.Properties();
        String lore = str(b, "lore", ""), crop = str(b, "crop", "");
        if (!lore.isEmpty()) p.component(DataComponents.LORE, new ItemLore(WkItem.wrap(lore)));
        Registry.register(BuiltInRegistries.ITEM, key, !crop.isEmpty() ? new ItemNameBlockItem(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(crop)), p)
                : block instanceof DoorBlock || block instanceof DoublePlantBlock ? new DoubleHighBlockItem(block, p) : new BlockItem(block, p));
        if (!crop.isEmpty()) Item.BY_BLOCK.put(block, BuiltInRegistries.ITEM.get(key));
        return block;
    }

    private static Block block(String id, JsonObject b, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, ResourceLocation.parse(id), block);
        DEFS.put(block, b);
        float bounce = amount(b, "bounce", 1, 0);
        if (bounce > 0) BOUNCE.put(block, bounce);
        if (flag(b, "climb", false)) CLIMB.add(block);
        return block;
    }

    private static Block create(JsonObject b, String shape) {
        BlockBehaviour.Properties p = props(b, shape);
        return switch (shape) {
            case "pillar" -> new RotatedPillarBlock(p);
            case "plant" -> new Shapes.Plant(p);
            case "tall_plant" -> new Shapes.TallPlant(p);
            case "pane" -> new IronBarsBlock(p);
            case "carpet" -> new CarpetBlock(p);
            case "leaves" -> new Shapes.Leaves(p);
            case "ladder" -> new LadderBlock(p);
            case "fence" -> new FenceBlock(p);
            case "door" -> new DoorBlock(doorType(str(b, "sound", "stone")), p);
            case "prop" -> new Shapes.Prop(p, objects(b, "model"));
            case "falling" -> new ColoredFallingBlock(new ColorRGBA(0xFF000000 | color(b)), p);
            case "soil" -> new Shapes.Soil(p.randomTicks());
            default -> !list(b, "ore").isEmpty() ? new DropExperienceBlock(UniformInt.of(1, 3), p)
                    : str(b, "layer", "solid").equals("solid") ? new Block(p) : new TransparentBlock(p);
        };
    }

    private static BlockSetType doorType(String sound) {
        return switch (sound) {
            case "metal", "copper", "anvil", "chain", "netherite" -> BlockSetType.COPPER;
            case "stone", "deepslate", "basalt", "tuff", "calcite", "chalk", "bone" -> BlockSetType.STONE;
            case "wool", "cloth", "felt", "paper" -> BlockSetType.CHERRY;
            default -> BlockSetType.OAK;
        };
    }

    private static BlockBehaviour.Properties props(JsonObject b, String shape) {
        double hard = num(b, "hard", 1.5);
        if (hard == 1.5) hard = switch (shape) {
            case "plant", "tall_plant" -> 0;
            case "carpet" -> .1;
            case "leaves" -> .3;
            case "pane", "ladder" -> .5;
            default -> hard;
        };
        SoundType sound = SOUNDS.getOrDefault(str(b, "sound", "stone"), SoundType.STONE);
        boolean unbreakable = hard < 0, solid = flag(b, "solid", true), layered = !str(b, "layer", "solid").equals("solid");
        var p = BlockBehaviour.Properties.of().mapColor(nearest(color(b))).sound(sound).friction(Math.min(.99f, amount(b, "slip", .98f, .6f)))
                .strength(unbreakable ? -1 : (float) hard, unbreakable ? 3_600_000 : (float) num(b, "blast", hard * 4));
        int light = integer(b, "light", 0);
        // No creeper and no piston takes a bell, a lever or a machine away.
        if (!str(b, "use", "").isEmpty()) p.explosionResistance(3_600_000).pushReaction(PushReaction.BLOCK);
        if (light > 0) p.lightLevel(state -> light);
        if (flag(b, "glow", false)) p.emissiveRendering((state, level, pos) -> true);
        if (hard >= 1.5 && HARD.contains(sound) && str(b, "tool", "").equals("pickaxe") && List.of("cube", "pillar", "set").contains(shape)) p.requiresCorrectToolForDrops();
        if (shape.equals("plant") || shape.equals("tall_plant")) p.noCollission().pushReaction(PushReaction.DESTROY);
        if (!solid) p.noCollission();
        if (!solid || layered || SEE_THROUGH.contains(shape)) {
            BlockBehaviour.StatePredicate never = (state, level, pos) -> false;
            p.noOcclusion().isSuffocating(never).isViewBlocking(never).isRedstoneConductor(never).isValidSpawn((state, level, pos, type) -> false);
        }
        String look = str(b, "look", "");
        if (shape.equals("plant") && (look.equals("plant") || look.equals("flower") || look.equals("grass"))) p.offsetType(BlockBehaviour.OffsetType.XZ);
        return p;
    }

    /** true, false or a number in content. */
    private static float amount(JsonObject o, String key, float whenTrue, float def) {
        if (!(o.get(key) instanceof JsonPrimitive v)) return def;
        if (v.isBoolean()) return v.getAsBoolean() ? whenTrue : def;
        return v.getAsFloat() > 0 ? v.getAsFloat() : def;
    }

    private static int color(JsonObject b) {
        List<String> colors = strings(b, "colors");
        return Content.color(colors.isEmpty() ? null : colors.getFirst(), 0x808080);
    }

    /** What maps show. */
    private static MapColor nearest(int rgb) {
        MapColor best = MapColor.STONE;
        int least = Integer.MAX_VALUE;
        for (int i = 1; i < 62; i++) {
            MapColor c = MapColor.byId(i);
            int r = (c.col >> 16 & 255) - (rgb >> 16 & 255), g = (c.col >> 8 & 255) - (rgb >> 8 & 255), bl = (c.col & 255) - (rgb & 255), d = r * r + g * g + bl * bl;
            if (d < least) {
                least = d;
                best = c;
            }
        }
        return best;
    }

    private static void item(JsonObject i) {
        ResourceLocation id = ResourceLocation.parse(str(i, "id", ""));
        if (BuiltInRegistries.ITEM.containsKey(id)) return;
        String crop = str(i, "crop", "");
        if (i.has("fluid")) LIQUIDS.put(Liquid.register(id, WkItem.props(i)), Content.color(str(i, "fluid", ""), 0xFFFFFF));
        else Registry.register(BuiltInRegistries.ITEM, id, crop.isEmpty() ? new WkItem(i) : new ItemNameBlockItem(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(crop)), WkItem.props(i)));
    }

    private static void tab(String ns) {
        String name = str(world(ns), "name", ns.startsWith("gate") ? "Three Worlds Portal" : "Worldkeepers");
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath(ns, "all"), FabricItemGroup.builder()
                .title(Component.literal(name))
                .icon(() -> icon(ns))
                .displayItems((params, out) -> BuiltInRegistries.ITEM.stream().filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(ns)).forEach(out::accept))
                .build());
    }

    private static ItemStack icon(String ns) {
        List<JsonObject> items = objects(file(ns), "items"), blocks = objects(file(ns), "blocks");
        for (String kind : new String[]{"curio", "key", "tool", "material"})
            for (JsonObject i : items) if (kind.equals(str(i, "kind", ""))) return stack(str(i, "id", ""));
        return blocks.isEmpty() ? new ItemStack(Items.FILLED_MAP) : stack(str(blocks.getFirst(), "id", ""));
    }

    // ---- behaviour

    /** What a use hook takes from the hand. Such a thing is handed over even while sneaking, every other block is placed. */
    public static final Map<String, BiPredicate<BlockState, ItemStack>> TAKES = new HashMap<>();

    private static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) return InteractionResult.PASS;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (player instanceof ServerPlayer p && LootChest.open(p, pos)) return InteractionResult.SUCCESS;
        // Crouched with something in a hand opens no box.
        if (player instanceof ServerPlayer p && !(p.isSecondaryUseActive() && !(p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty()))) Boxes.look(p, pos);
        JsonObject def = DEFS.getOrDefault(state.getBlock(), new JsonObject());
        String use = str(def, "use", ""), text = str(def, "text", "");
        // Tools and blocks have a crouched click of their own. A blade only has one at a forge, the smith's work, see trades/Smith.
        ItemStack held = player.getMainHandItem();
        boolean blade = held.getItem() instanceof dev.worldkeepers.combat.Weapon || held.getItem() instanceof SwordItem, taken = TAKES.containsKey(use) && TAKES.get(use).test(state, held);
        if (player.isSecondaryUseActive() && !taken && !held.isEmpty() && (!blade || use.equals("worldkeepers:forge"))) return InteractionResult.PASS;
        boolean ours = !use.isEmpty() || !text.isEmpty();
        if (!(player instanceof ServerPlayer p)) return ours ? InteractionResult.SUCCESS : InteractionResult.PASS;
        Hooks.Use hook = Hooks.USES.get(use);
        boolean worked = hook == null || hook.use(p, p.serverLevel(), pos, p.getMainHandItem());
        if (!text.isEmpty()) note(p, "", text);
        if (worked) {
            if (!use.isEmpty()) Hooks.signal(p, use);
            Hooks.signal(p, "use:" + (def.has("id") ? str(def, "id", "") : BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()));
        }
        // The game has shown no block, so a refusal must not place one.
        return ours && (worked || !text.isEmpty() || held.getItem() instanceof BlockItem) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    private static final Map<ServerPlayer, Long> STRUCK = new WeakHashMap<>();

    /** See {@link dev.worldkeepers.combat.CombatSystem#ANSWERS}. */
    public static boolean answers(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        return CombatSystem.ANSWERS.contains(id) || CombatSystem.ANSWERS.stream().anyMatch(a -> a.endsWith("*") && id.startsWith(a.substring(0, a.length() - 1)));
    }

    /** Somebody hits a block that wants to be used, and is told so. With a weapon of ours in hand the game attacks no block, so a swing has to call this. */
    public static void struck(ServerPlayer p, BlockPos pos) {
        BlockState state = p.level().getBlockState(pos);
        JsonObject def = DEFS.get(state.getBlock());
        long now = p.level().getGameTime();
        if (def == null || str(def, "use", "").isEmpty() && str(def, "text", "").isEmpty() || p.hasInfiniteMaterials() || p.isSpectator() || answers(state)) return;
        if (Math.abs(now - STRUCK.getOrDefault(p, -60L)) < 60) return;
        STRUCK.put(p, now);
        p.displayClientMessage(Component.translatable("Hitting it does nothing. Use it with [%s].", Component.keybind("key.use")), true);
    }

    /** Twice a second for whoever stands on or in a block with a step. */
    private static void step(ServerPlayer p) {
        if (p.tickCount % 10 != 0 || p.isSpectator() || p.isPassenger()) return;
        JsonObject def = DEFS.get(p.getInBlockState().getBlock());
        if (def == null || list(def, "step").isEmpty()) def = p.onGround() ? DEFS.get(p.getBlockStateOn().getBlock()) : null;
        if (def == null) return;
        for (String step : strings(def, "step")) {
            String[] s = step.split(":");
            switch (s[0]) {
                case "gauge" -> Hooks.gauge(p, Float.parseFloat(s[1]));
                case "hurt" -> p.hurt(integer(def, "light", 0) > 0 ? p.damageSources().hotFloor() : p.damageSources().cactus(), Float.parseFloat(s[1]));
                case "effect" -> effect(s[1], s.length > 2 ? Integer.parseInt(s[2]) : 2, s.length > 3 ? Integer.parseInt(s[3]) : 0).ifPresent(p::addEffect);
                default -> Worldkeepers.LOG.error("Unknown step {}", step);
            }
        }
    }

    static Optional<MobEffectInstance> effect(String name, int seconds, int amp) {
        var holder = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(name));
        if (holder.isEmpty()) Worldkeepers.LOG.error("No such effect: {}", name);
        return holder.map(h -> new MobEffectInstance((net.minecraft.core.Holder<MobEffect>) h, seconds * 20 + 10, amp));
    }

    /** Next to a wall one can climb, or inside a climbable block. */
    public static boolean climbs(Player p) {
        if (CLIMB.isEmpty() || p.isSpectator()) return false;
        if (CLIMB.contains(p.getInBlockState().getBlock())) return true;
        if (p.onGround() && !p.horizontalCollision) return false;
        double reach = p.getBbWidth() / 2 + .1;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = BlockPos.containing(p.position().add(d.getStepX() * reach, .1, d.getStepZ() * reach));
            BlockState wall = p.level().getBlockState(at);
            if (CLIMB.contains(wall.getBlock()) && wall.isCollisionShapeFullBlock(p.level(), at)) return true;
        }
        return false;
    }
}
