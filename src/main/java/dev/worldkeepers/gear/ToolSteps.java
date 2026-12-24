package dev.worldkeepers.gear;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/** The three tool upgrades of every world. They sit on the tool itself and all stay. The tools are the ordinary ones of the game. Owner: tools. */
public final class ToolSteps {
    public enum Kind {
        PICKAXE(PickaxeItem.class, BlockTags.MINEABLE_WITH_PICKAXE), SHOVEL(ShovelItem.class, BlockTags.MINEABLE_WITH_SHOVEL), AXE(AxeItem.class, BlockTags.MINEABLE_WITH_AXE), HOE(HoeItem.class, BlockTags.MINEABLE_WITH_HOE);

        private final Class<? extends Item> type;
        public final TagKey<Block> digs;

        Kind(Class<? extends Item> type, TagKey<Block> digs) {
            this.type = type;
            this.digs = digs;
        }

        /** Null for everything that is no tool. */
        public static Kind of(ItemStack s) {
            for (Kind k : values()) if (k.type.isInstance(s.getItem())) return k;
            return null;
        }

        public String word() {
            return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
        }
    }

    /** word: what the tool is called afterwards. */
    record Kit(String id, String ns, int step, String gives, String word) {
        String key() {
            return ns + ":" + step;
        }
    }

    /** "museum:2" and so on, in the order they were put on. */
    public static final DataComponentType<List<String>> STEPS = GearSystem.component("tool_steps", Codec.STRING.listOf(), ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()));

    /** By item id. */
    private static final Map<String, Kit> KITS = new LinkedHashMap<>();
    /** By {@link Kit#key}. */
    private static final Map<String, Kit> BY_KEY = new LinkedHashMap<>();
    /** The ore of each world that needs its first upgrade. */
    private static final Map<String, TagKey<Block>> NEEDS = new LinkedHashMap<>();

    static {
        for (String ns : Design.section("worlds").keySet()) {
            NEEDS.put(ns, TagKey.create(Registries.BLOCK, Worldkeepers.id("needs_tools/" + ns)));
            for (JsonObject u : Content.objects(Design.world(ns), "upgrades")) {
                if (!Content.str(u, "track", "").equals("tools")) continue;
                String id = Content.str(u, "id", "");
                Kit k = new Kit(id, ns, Content.integer(u, "step", 0), Content.str(u, "gives", ""), Design.name(id).replace(" Tool Upgrade", ""));
                KITS.put(id, k);
                BY_KEY.put(k.key(), k);
            }
        }
    }

    private ToolSteps() {}

    public static void init() {
        Powers.init();
        Forge.add(new Forge.Source() {
            @Override
            public List<Forge.Job> jobs(Player p, CompoundTag keeper) {
                return ToolSteps.jobs(p);
            }

            @Override
            public boolean work(ServerPlayer p, Forge.Job job) {
                return job.key().startsWith("tools:") && put(p, job.key().substring(6));
            }
        });
    }

    // ---- what a tool has

    /** Whether this tool has upgrade 1, 2 or 3 of that world. */
    public static boolean has(ItemStack tool, String ns, int step) {
        List<String> steps = tool.get(STEPS);
        return steps != null && steps.contains(ns + ":" + step);
    }

    static List<Kit> kits(ItemStack tool) {
        return tool.getOrDefault(STEPS, List.<String>of()).stream().map(BY_KEY::get).filter(Objects::nonNull).toList();
    }

    /** The world whose upgrade went on last, or "". It gives the tool its name and its look. */
    public static String newest(ItemStack tool) {
        List<Kit> all = kits(tool);
        return all.isEmpty() ? "" : all.getLast().ns;
    }

    /** What this upgrade does, for the item itself. "" for everything else. */
    public static String gives(ItemStack kit) {
        Kit k = KITS.get(id(kit.getItem()));
        return k == null ? "" : k.gives;
    }

    /** Whether this player ever carried a tool with that upgrade. For quests: it also counts what came from a friend or the gacha. */
    public static boolean owns(ServerPlayer p, String ns, int step) {
        return Keeper.of(p).sub("tools").getBoolean(ns + ":" + step);
    }

    private static int layer(ItemStack tool) {
        int best = 0;
        List<String> steps = tool.get(STEPS);
        if (steps != null) for (String s : steps) best = Math.max(best, Design.layer(s.substring(0, s.indexOf(':'))));
        return best;
    }

    // ---- digging, from the mixin on ItemStack

    public static float speed(ItemStack tool, float plain) {
        int layer = plain > 1 ? layer(tool) : 0;
        return layer == 0 ? plain : Math.max(plain, (float) Content.num(Content.obj(Design.section("numbers"), "dig"), "" + layer, plain));
    }

    public static boolean correct(ItemStack tool, BlockState state, boolean plain) {
        int layer = layer(tool);
        Tool base = tool.get(DataComponents.TOOL);
        if (layer == 0 || base == null || base.getMiningSpeed(state) <= 1) return plain;
        String ns = need(state);
        return ns.isEmpty() ? plain || !state.is(layer > 1 ? BlockTags.INCORRECT_FOR_DIAMOND_TOOL : BlockTags.INCORRECT_FOR_IRON_TOOL) : has(tool, ns, 1);
    }

    /** The world whose first upgrade this ore needs, or "". */
    static String need(BlockState state) {
        for (var e : NEEDS.entrySet()) if (state.is(e.getValue())) return e.getKey();
        return "";
    }

    static String kitName(String ns, int step) {
        Kit k = BY_KEY.get(ns + ":" + step);
        return k == null ? "" : Design.name(k.id);
    }

    // ---- at the forge

    /** Every upgrade the player carries that still fits a tool they carry, and the next one of the world they are in. */
    static List<Forge.Job> jobs(Player p) {
        List<Forge.Job> out = new ArrayList<>();
        Collection<ItemStack> tools = tools(p).values();
        boolean next = true;
        for (Kit k : KITS.values()) {
            ItemStack now = tools.stream().filter(t -> !has(t, k.ns, k.step)).findFirst().orElse(null);
            if (now == null || carried(p, k) == 0 && !(next && Worldkeepers.ns(p.level()).equals(k.ns))) continue;
            if (Worldkeepers.ns(p.level()).equals(k.ns)) next = false;
            ItemStack then = now.copy();
            List<String> steps = new ArrayList<>(now.getOrDefault(STEPS, List.of()));
            steps.add(k.key());
            set(then, steps);
            out.add(new Forge.Job("tools:" + k.id, now, then, Design.name(k.id), k.gives, List.of(new Forge.Cost(k.id, 1)), "Put it on your tools"));
        }
        return out;
    }

    /** Takes one upgrade and puts it on the pickaxe, axe, shovel and hoe the player carries. A newer tool learns what the others can already do. */
    static boolean put(ServerPlayer p, String kit) {
        Kit k = KITS.get(kit);
        Collection<ItemStack> tools = tools(p).values();
        if (k == null || carried(p, k) == 0 || tools.stream().allMatch(t -> has(t, k.ns, k.step))) return false;
        Set<String> all = new LinkedHashSet<>();
        tools.forEach(t -> all.addAll(t.getOrDefault(STEPS, List.of())));
        all.remove(k.key());
        all.add(k.key());
        tools.forEach(t -> set(t, all));
        Item item = item(k);
        if (!p.hasInfiniteMaterials()) p.getInventory().clearOrCountMatchingItems(s -> s.is(item), 1, p.inventoryMenu.getCraftSlots());
        notice(p);
        p.inventoryMenu.broadcastChanges();
        return true;
    }

    static void set(ItemStack tool, Collection<String> steps) {
        tool.set(STEPS, List.copyOf(steps));
        List<Kit> all = kits(tool);
        if (!all.isEmpty()) tool.set(DataComponents.ITEM_NAME, Component.literal(all.getLast().word + " " + Kind.of(tool).word()));
    }

    /** One of each kind, the one that can do the most. */
    static Map<Kind, ItemStack> tools(Player p) {
        Map<Kind, ItemStack> out = new EnumMap<>(Kind.class);
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            Kind k = Kind.of(s);
            if (k != null) out.merge(k, s, (a, b) -> kits(b).size() > kits(a).size() ? b : a);
        }
        return out;
    }

    /** Tells the quests about every upgrade this player has for the first time, wherever it came from. */
    static void notice(ServerPlayer p) {
        for (ItemStack t : tools(p).values()) for (String s : t.getOrDefault(STEPS, List.<String>of())) {
            if (Keeper.of(p).sub("tools").getBoolean(s)) continue;
            Keeper.of(p).sub("tools").putBoolean(s, true);
            Hooks.signal(p, "tools:" + s);
        }
    }

    private static int carried(Player p, Kit k) {
        Item item = item(k);
        return item == Items.AIR ? 0 : p.getInventory().countItem(item);
    }

    private static Item item(Kit k) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(k.id));
    }

    private static String id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    // ---- words

    /** An older upgrade that a newer one has outgrown is not listed any more. */
    private static final Map<String, List<String>> OUTGROWN = Map.of("firstmark:2", List.of("workshop:2", "seventh_expedition:2"), "workshop:2", List.of("seventh_expedition:2"), "last_migration:2", List.of("false_heaven:3"));

    /** What this tool can do, in the words of the plan. Only what counts for this kind of tool. */
    public static List<String> words(ItemStack tool) {
        Kind kind = Kind.of(tool);
        List<String> out = new ArrayList<>(), ores = new ArrayList<>();
        if (kind == null) return out;
        for (Kit k : kits(tool)) {
            String mine = "Your pickaxe can mine ";
            if (k.gives.startsWith(mine)) ores.add(k.gives.substring(mine.length()).replace(".", ""));
            else if ((kind == Kind.PICKAXE || !k.gives.contains("pickaxe")) && (kind == Kind.SHOVEL || !k.gives.contains("shovel")) && OUTGROWN.getOrDefault(k.key(), List.of()).stream().noneMatch(tool.getOrDefault(STEPS, List.<String>of())::contains)) out.add(k.gives);
        }
        if (kind == Kind.PICKAXE && !ores.isEmpty()) out.addFirst("Can mine " + String.join(", ", ores) + ".");
        return out;
    }
}
