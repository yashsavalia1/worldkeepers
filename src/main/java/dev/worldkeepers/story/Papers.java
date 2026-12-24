package dev.worldkeepers.story;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/**
 * Letters, quest things and curios live in the journal and not in the bag. Kept in the Keeper under "papers": id to n (how many),
 * t (when the last one came) and out (its owner wants it in the bag, so it is left there).
 */
public final class Papers {
    /** The button of the page: into the bag, or back out of it. */
    public record Move(String id) implements CustomPacketPayload {
        public static final Type<Move> TYPE = new Type<>(Worldkeepers.id("paper_move"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Move> CODEC = StreamCodec.of((buf, m) -> buf.writeUtf(m.id, 128), buf -> new Move(buf.readUtf(128)));

        @Override
        public Type<Move> type() {
            return TYPE;
        }
    }

    /** The code of a world looks for these in the hand or in the bag itself. */
    private static final Set<String> HELD = Set.of(
            "firstmark:tollys_cutting",
            "workshop:cutting", "workshop:heart_plate", "workshop:pump_handle", "workshop:stove_door", "workshop:crane_hook", "workshop:catapult_cord", "workshop:brass_valve", "workshop:cart_wheel", "workshop:long_rope",
            "bone_orchard:doorknob", "bone_orchard:childs_shoe", "bone_orchard:little_bell", "bone_orchard:worn_spade");
    private static final Set<String> ALL = new HashSet<>();
    /** What came in since the player was last told. */
    private static final Map<UUID, Set<String>> FRESH = new HashMap<>();

    private Papers() {}

    static void init() {
        PayloadTypeRegistry.playC2S().register(Move.TYPE, Move.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Move.TYPE, (msg, ctx) -> move(ctx.player(), msg.id));
    }

    static void index() {
        ALL.clear();
        all("items").forEach((id, i) -> {
            if (Set.of("letter", "key", "curio").contains(str(i, "kind", "")) && str(i, "use", "").isEmpty()) ALL.add(id);
        });
        ALL.removeAll(HELD);
        // Clicked with, crafted with, forged with or paid with: all of that looks into the bag.
        all("quests").values().forEach(q -> objects(q, "steps").forEach(s -> {
            if (Quests.goal(s).kind().equals("use")) ALL.remove(Quests.goal(s).id());
        }));
        each("recipes", (ns, r) -> strings(r, "in").forEach(s -> ALL.remove(StorySystem.id(s))));
        for (String made : List.of("families", "armours", "gear", "accessories")) each(made, (ns, f) -> f.entrySet().forEach(e -> {
            if (e.getValue().isJsonPrimitive()) ALL.remove(e.getValue().getAsString());
        }));
        all("npcs").values().forEach(n -> list(n, "shop").forEach(t -> ALL.remove(StorySystem.id(t.getAsJsonArray().get(0).getAsString()))));
    }

    /** Whether this item belongs on the page and not in the bag. */
    public static boolean is(String id) {
        return ALL.contains(id);
    }

    private static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    private static CompoundTag page(ServerPlayer p) {
        return Keeper.of(p).sub("papers");
    }

    static int count(ServerPlayer p, String id) {
        return page(p).getCompound(id).getInt("n");
    }

    /** Copies of everything on the page. Take with {@link StorySystem#take}. */
    public static List<ItemStack> stacks(ServerPlayer p) {
        CompoundTag all = page(p);
        return all.getAllKeys().stream().filter(id -> all.getCompound(id).getInt("n") > 0 && StorySystem.known(id)).map(id -> StorySystem.stack(id + "*" + all.getCompound(id).getInt("n"))).toList();
    }

    /** Takes the whole stack in, which is empty afterwards. False: it does not belong here, nothing has happened. */
    static boolean keep(ServerPlayer p, ItemStack s) {
        String id = id(s);
        // A renamed or marked one is somebody's own thing.
        if (s.isEmpty() || !ALL.contains(id) || !s.getComponentsPatch().isEmpty()) return false;
        CompoundTag all = page(p), one = all.getCompound(id);
        if (one.getBoolean("out")) return false;
        one.putInt("n", one.getInt("n") + s.getCount());
        one.putLong("t", p.server.overworld().getGameTime());
        all.put(id, one);
        s.setCount(0);
        FRESH.computeIfAbsent(p.getUUID(), k -> new LinkedHashSet<>()).add(id);
        return true;
    }

    /** Returns how many there were to take. */
    static int take(ServerPlayer p, String id, int n) {
        CompoundTag all = page(p), one = all.getCompound(id);
        int got = Math.min(n, one.getInt("n"));
        if (got <= 0) return 0;
        one.putInt("n", one.getInt("n") - got);
        if (one.getInt("n") == 0) all.remove(id);
        Keeper.of(p).sync();
        return got;
    }

    /** The last one was handed over: the next one starts on the page again. */
    static void gone(ServerPlayer p, String id) {
        if (!page(p).contains(id)) return;
        page(p).remove(id);
        Keeper.of(p).sync();
    }

    public static void move(ServerPlayer p, String id) {
        CompoundTag all = page(p), one = all.getCompound(id);
        if (!p.isAlive() || p.isSpectator() || !all.contains(id) || !StorySystem.known(id)) return;
        if (one.getBoolean("out")) {
            one.remove("out");
            sweep(p);
            FRESH.remove(p.getUUID());
            if (one.getInt("n") == 0) all.remove(id);
        } else {
            ItemStack s = StorySystem.stack(id + "*" + one.getInt("n"));
            int free = (int) p.getInventory().items.stream().filter(ItemStack::isEmpty).count();
            if (free * s.getMaxStackSize() < s.getCount()) {
                p.displayClientMessage(Component.literal("Your bag is full. It stays in the journal.").withStyle(ChatFormatting.RED), false);
                return;
            }
            one.putInt("n", 0);
            one.putBoolean("out", true);
            StorySystem.give(p, s);
        }
        Keeper.of(p).sync();
    }

    /** What lies in the bag and belongs on the page. */
    private static void sweep(ServerPlayer p) {
        Inventory inv = p.getInventory();
        boolean any = false;
        for (int i = 0; i < inv.getContainerSize(); i++) any |= keep(p, inv.getItem(i));
        if (!any) return;
        inv.setChanged();
        p.containerMenu.broadcastChanges();
    }

    /** Once a second. */
    static void second(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return;
        sweep(p);
        // With a full bag nothing is picked up, but these need no place in it.
        if (p.getInventory().getFreeSlot() < 0) for (ItemEntity e : p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(1, .5, 1), e -> e.isAlive() && !e.hasPickUpDelay() && ALL.contains(id(e.getItem())))) {
            CompoundTag tag = e.saveWithoutId(new CompoundTag());
            if (tag.hasUUID("Owner") && !tag.getUUID("Owner").equals(p.getUUID())) continue;
            ItemStack s = e.getItem().copy();
            Rescue.held(p, s);
            if (!keep(p, s)) continue;
            p.take(e, e.getItem().getCount());
            e.discard();
        }
        Set<String> fresh = FRESH.remove(p.getUUID());
        if (fresh == null) return;
        Keeper.of(p).sync();
        CompoundTag tag = Keeper.of(p).tag();
        if (!tag.getBoolean("papers_told")) {
            tag.putBoolean("papers_told", true);
            StorySystem.toast(p, "late", "Kept in your journal", "Letters, quest things and curios do not go into your bag. Open the journal and choose Papers to read them.", List.copyOf(fresh).subList(0, Math.min(6, fresh.size())));
            return;
        }
        Component what = fresh.size() == 1 ? StorySystem.stack(fresh.iterator().next()).getHoverName() : Component.literal(fresh.size() + " things");
        p.displayClientMessage(Component.empty().append(what).append(" went into your journal (").append(Component.keybind("Worldkeepers: Journal")).append("), page Papers.").withStyle(ChatFormatting.GOLD), true);
    }

    static void clear() {
        FRESH.clear();
    }
}
