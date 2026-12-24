package dev.worldkeepers.combat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.*;
import dev.worldkeepers.storage.Backpack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** The one place where things get better: sets, tools, the backpack, and enchantments that move to a new set. Client and server make the same list, and the server checks again. */
public final class Forge {
    public record Cost(String item, int need) {}

    /** One line at the forge. then: how it will look, EMPTY when there is nothing left to do. text: what gets better. button: "" for a line that only tells something. */
    public record Job(String key, ItemStack now, ItemStack then, String title, String text, List<Cost> cost, String button) {}

    /** Somebody who can do something at the forge. */
    public interface Source {
        /** Everything this player could do now, whether they have the materials or not. The same on client and server. keys must not change while nothing changes. */
        List<Job> jobs(Player p, CompoundTag keeper);

        /** The player pressed the button, and the forge has seen that they can pay. Takes the materials, with {@link Forge#pay}, and does the work. False: nothing happened. */
        boolean work(ServerPlayer p, Job job);
    }

    private static final List<Source> SOURCES = new ArrayList<>();
    private static Map<String, String> from;

    private Forge() {}

    /** Call it in an init() that runs on both sides. The order of the calls is the order in the list, the sets come first. */
    public static void add(Source source) {
        SOURCES.add(source);
    }

    static void init() {
        SOURCES.addFirst(new OfSets());
        SOURCES.add(1, new OfBackpack());
        Hooks.use("worldkeepers:forge", (p, level, pos, stack) -> {
            Sets.look(p);
            Fx.send(p, new CombatNet.OpenForge());
            return true;
        });
    }

    public static List<Job> jobs(Player p, CompoundTag keeper) {
        List<Job> out = new ArrayList<>();
        for (Source s : SOURCES) out.addAll(s.jobs(p, keeper));
        return out;
    }

    /** The weapon and the armor of every set the player carries. */
    private static final class OfSets implements Source {
        @Override
        public List<Job> jobs(Player p, CompoundTag keeper) {
            Map<String, ItemStack> best = new LinkedHashMap<>();
            // What is in the hand and on the body comes first.
            seen(best, p.getMainHandItem());
            for (ItemStack s : p.getArmorSlots()) seen(best, s);
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) seen(best, p.getInventory().getItem(i));
            List<Job> out = new ArrayList<>();
            best.forEach((set, s) -> out.add(job(set, s, keeper)));
            return out;
        }

        private static void seen(Map<String, ItemStack> best, ItemStack s) {
            String ns = Sets.worldOf(s);
            if (!ns.isEmpty()) best.putIfAbsent(ns + ":" + Sets.trackOf(s), s);
        }

        private static Job job(String set, ItemStack s, CompoundTag keeper) {
            String ns = set.substring(0, set.indexOf(':')), track = set.substring(set.indexOf(':') + 1);
            int level = Math.max(1, Sets.level(keeper, ns, track));
            String title = Sets.name(ns) + (track.equals("weapon") ? " Weapons" : " Armor") + ", Level " + level;
            if (level >= Sets.MOST) return new Job("set:" + set, s, ItemStack.EMPTY, title, "This is the highest level.", List.of(), "");
            ItemStack then = s.copyWithCount(1);
            then.set(CombatSystem.LEVEL, level + 1);
            return new Job("set:" + set, s, then, title, Sets.gives(ns, track, level + 1), List.of(new Cost(Sets.needs(ns, track, level + 1), 1)), "Make it level " + (level + 1));
        }

        @Override
        public boolean work(ServerPlayer p, Job job) {
            if (!job.key.startsWith("set:")) return false;
            String set = job.key.substring(4), ns = set.substring(0, set.indexOf(':')), track = set.substring(set.indexOf(':') + 1);
            pay(p, job.cost);
            Sets.level(p, ns, track, Math.max(1, Sets.level(p, ns, track)) + 1);
            return true;
        }
    }

    /** The backpack on the back or in the bag, one size after the other. Which it is follows from the backpack itself. */
    private static final class OfBackpack implements Source {
        @Override
        public List<Job> jobs(Player p, CompoundTag keeper) {
            List<Job> out = new ArrayList<>();
            add(out, "worn", Backpack.worn(p));
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) add(out, String.valueOf(i), p.getInventory().getItem(i));
            return out;
        }

        private static void add(List<Job> out, String where, ItemStack s) {
            ItemStack next = s.isEmpty() ? ItemStack.EMPTY : Backpack.next(s);
            if (next.isEmpty()) return;
            String up = Backpack.upgrade(s);
            out.add(new Job("backpack:" + where, s, next, "Backpack", use(up), List.of(new Cost(up, 1)), "Make it bigger"));
        }

        @Override
        public boolean work(ServerPlayer p, Job job) {
            if (!job.key.startsWith("backpack:")) return false;
            pay(p, job.cost);
            String where = job.key.substring(9);
            if (where.equals("worn")) Backpack.wear(p, job.then);
            else p.getInventory().setItem(Integer.parseInt(where), job.then.copy());
            return true;
        }
    }

    /** What the plan says a thing is for. */
    private static String use(String id) {
        for (JsonObject i : Content.objects(Design.world(id.substring(0, id.indexOf(':'))), "items")) if (Content.str(i, "id", "").equals(id)) return Content.str(i, "use", "");
        return "";
    }

    // ---- words

    public static String itemName(String id) {
        return id.isEmpty() ? "" : new ItemStack(Sets.item(id)).getHoverName().getString();
    }

    /** Where a thing comes from, in the words of the plan. */
    public static String where(String id) {
        if (from == null) {
            Map<String, String> out = new HashMap<>();
            for (var w : Design.section("worlds").entrySet()) for (JsonObject raw : Content.objects(w.getValue().getAsJsonObject(), "raws")) out.putIfAbsent(Content.str(raw, "id", ""), Content.str(raw, "how", ""));
            from = out;
        }
        String known = from.get(id);
        if (known != null) return known;
        List<Cost> parts = parts(id);
        if (parts.isEmpty()) return "";
        StringJoiner out = new StringJoiner(", ", "Made from ", ".");
        parts.forEach(c -> out.add(c.need + " " + itemName(c.item)));
        return out.toString();
    }

    /** What the plan makes a thing from. Empty for what is not made. */
    public static List<Cost> parts(String id) {
        String ns = id.substring(0, Math.max(0, id.indexOf(':')));
        List<JsonObject> all = new ArrayList<>(Content.objects(Design.world(ns), "recipes"));
        for (JsonElement w : Content.list(Design.section("weapons"), ns)) all.add(w.getAsJsonArray().get(2).getAsJsonObject());
        for (JsonObject r : all) {
            if (!Content.str(r, "out", "").equals(id)) continue;
            List<Cost> out = new ArrayList<>();
            for (JsonElement in : Content.list(r, "ins")) out.add(new Cost(in.getAsJsonArray().get(0).getAsString(), in.getAsJsonArray().get(1).getAsInt()));
            return out;
        }
        return List.of();
    }

    // ---- paying

    /** The off hand counts as well. {@link #pay} takes from the same places. */
    public static int carried(Player p, String id) {
        return p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    /** Takes nothing from somebody in creative mode. */
    public static void pay(Player p, List<Cost> cost) {
        if (p.getAbilities().instabuild) return;
        for (Cost c : cost) {
            Item item = Sets.item(c.item);
            p.getInventory().clearOrCountMatchingItems(s -> s.is(item), c.need, p.inventoryMenu.getCraftSlots());
        }
    }

    public static boolean pays(Player p, Job o) {
        return !o.button.isEmpty() && (p.getAbilities().instabuild || o.cost.stream().allMatch(c -> carried(p, c.item) >= c.need));
    }

    // ---- the work

    static boolean make(ServerPlayer p, String key) {
        if (!p.isAlive() || p.isSpectator() || !near(p)) return false;
        for (Source source : SOURCES) for (Job job : source.jobs(p, Keeper.of(p).tag())) {
            if (!job.key.equals(key)) continue;
            if (!pays(p, job) || !source.work(p, job)) return false;
            p.inventoryMenu.broadcastChanges();
            Strike.sound(p, p.position(), SoundEvents.ANVIL_USE, .7f, 1.1f);
            Strike.sound(p, p.position(), SoundEvents.SMITHING_TABLE_USE, 1, 1);
            Strike.puff(p, p.position().add(p.getLookAngle().scale(1.5)).add(0, 1.2, 0), ParticleTypes.LAVA, 8, .3, 0);
            Hooks.signal(p, "worldkeepers:upgraded");
            return true;
        }
        return false;
    }

    /** The screen only opens at a forge, so work only happens at one. */
    private static boolean near(ServerPlayer p) {
        if (Boolean.getBoolean("fabric-api.gametest")) return true;
        for (var pos : BlockPos.withinManhattan(p.blockPosition(), 8, 6, 8)) {
            JsonObject b = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(pos).getBlock()).toString());
            if (b != null && Content.str(b, "use", "").equals("worldkeepers:forge")) return true;
        }
        return p.isCreative();
    }
}
