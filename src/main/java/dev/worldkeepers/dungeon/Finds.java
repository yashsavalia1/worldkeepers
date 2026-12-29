package dev.worldkeepers.dungeon;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.block.LootChest;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.enchanting.Enchanting;
import dev.worldkeepers.gear.Artifacts;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.Spread.Mark;
import dev.worldkeepers.world.Spread.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What lies in the chests and heaps of a place, out of the plan. Everybody finds their own. */
public final class Finds {
    /** Ticks one has to hold the button. */
    private static final int LONG = 40;
    /** One place holds this much more of what one searches for than one player needs, as a few heaps are always overlooked. */
    private static final double MORE = 1.4;
    private static final int UNKNOWN = 8;

    private record Hold(BlockPos at, int since, int last) {}

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    private Finds() {}

    static boolean chest(String mark) {
        return mark.equals("chest") || mark.startsWith("extra:");
    }

    static String key(ServerLevel level, BlockPos pos) {
        return LootChest.key(level, pos);
    }

    static boolean had(ServerPlayer p, BlockPos pos) {
        String key = key(p.serverLevel(), pos);
        return Keeper.of(p).sub("chests").contains(key) || Keeper.of(p).sub("searched").getBoolean(key);
    }

    /** A click on a block. True when it is one of ours. */
    public static boolean use(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        Spot s = Spread.at(level, pos);
        Mark m = s == null ? null : s.mark(pos);
        if (m == null) return false;
        if (m.key().equals("search")) {
            search(p, s, m);
            return true;
        }
        if (!chest(m.key()) || level.getBlockState(pos).isAir()) return false;
        LootChest.show(p, pos, false, () -> {
            List<ItemStack> out = things(p, s, m);
            Hooks.signal(p, "chest:" + s.place());
            return out;
        });
        done(p, s);
        return true;
    }

    /** Called every four ticks while the button is held. */
    private static void search(ServerPlayer p, Spot s, Mark m) {
        ServerLevel level = p.serverLevel();
        if (had(p, m.at())) {
            p.displayClientMessage(Component.literal("You have searched this already."), true);
            return;
        }
        int now = p.server.getTickCount();
        Hold h = HOLDS.get(p.getUUID());
        if (h == null || !h.at.equals(m.at()) || now - h.last > 8) h = new Hold(m.at(), now, now);
        int long_ = now - h.since;
        Vec3 at = m.at().getCenter();
        if (long_ < LONG) {
            HOLDS.put(p.getUUID(), new Hold(m.at(), h.since, now));
            int full = 1 + long_ * 10 / LONG;
            p.displayClientMessage(Component.literal("Searching  " + "■".repeat(full) + "□".repeat(10 - full)), true);
            Fx.sound(level, at, level.getBlockState(m.at()).getSoundType().getHitSound(), .5f, .8f + long_ * .01f);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y + .5, at.z, 3, .3, .2, .3, .05);
            return;
        }
        HOLDS.remove(p.getUUID());
        Keeper.of(p).sub("searched").putBoolean(key(level, m.at()), true);
        List<ItemStack> found = things(p, s, m);
        StringBuilder text = new StringBuilder();
        for (ItemStack i : found) text.append(text.isEmpty() ? "" : ", ").append(i.getCount()).append(" ").append(i.getHoverName().getString());
        found.forEach(i -> StorySystem.give(p, i.copy()));
        p.displayClientMessage(Component.literal(text.isEmpty() ? "Nothing here." : "You found " + text), true);
        Fx.ring(level, ParticleTypes.WAX_ON, at.add(0, .5, 0), .7, 14);
        Fx.sound(level, at, SoundEvents.PLAYER_LEVELUP, .35f, 1.7f);
        Hooks.signal(p, "search:" + s.place());
        done(p, s);
    }

    /** A small place is done once everything in it was opened. */
    private static void done(ServerPlayer p, Spot s) {
        if (!s.dungeon() && s.marks().stream().noneMatch(m -> m.key().equals("miniboss")) && s.marks().stream().filter(m -> chest(m.key()) || m.key().equals("search")).allMatch(m -> had(p, m.at()))) Dungeons.finish(p, s);
    }

    static void forget(UUID who) {
        HOLDS.remove(who);
    }

    /** Sparks over what this player has not searched yet. */
    static void shimmer(ServerPlayer p, Spot s) {
        for (Mark m : s.marks()) {
            if (!m.key().equals("search") || !m.at().closerThan(p.blockPosition(), 24) || had(p, m.at())) continue;
            p.serverLevel().sendParticles(p, ParticleTypes.WAX_ON, false, m.at().getX() + .5, m.at().getY() + .7, m.at().getZ() + .5, 2, .35, .3, .35, 0);
        }
    }

    // ------------------------------------------------------------ what lies there

    /** For all chests of a place together, or for all its heaps: id and how many, for one player and one visit. */
    public static Map<String, Integer> goods(String place, boolean heaps, boolean chestsToo) {
        String ns = place.substring(0, place.indexOf('/')), id = place.substring(place.indexOf('/') + 1);
        Map<String, Integer> out = new LinkedHashMap<>();
        JsonObject needs = Content.obj(Design.section("needs"), ns);
        for (JsonObject r : Content.objects(Design.world(ns), "raws")) {
            String kind = Content.str(r, "kind", ""), item = Content.str(r, "id", "");
            if (!Content.str(r, "where", "").equals(id)) continue;
            if (kind.equals("loot") && (!heaps || chestsToo)) out.put(item, Content.integer(needs, item, UNKNOWN));
            // What grows or lies around a small place is in its chests too.
            if (kind.matches("ore|plant|drop|crop") && !heaps) out.put(item, 6);
            if (kind.equals("scavenge") && (heaps || chestsToo)) out.put(item, (int) Math.ceil(Content.integer(needs, item, UNKNOWN) * MORE));
        }
        JsonArray metal = Content.list(Content.obj(Design.section("spoils"), ns), id);
        if ((!heaps || chestsToo) && !metal.isEmpty()) for (var e : metal.get(0).getAsJsonObject().entrySet()) out.merge(e.getKey(), e.getValue().getAsInt(), Integer::sum);
        // What the plan only says in words stands in goods() of the world's rooms file.
        for (JsonObject g : Content.objects(Content.file(ns), "goods")) {
            if (!Content.str(g, "id", "").equals(id)) continue;
            for (String part : new String[]{"chests", "heaps"}) if (chestsToo || heaps == part.equals("heaps")) Content.obj(g, part).entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsInt()));
        }
        return out;
    }

    /** The share of one chest or heap. Spread evenly, so that no chest holds everything and none is empty. */
    static List<ItemStack> share(Spot s, Mark mark) {
        List<Mark> chests = s.marks().stream().filter(m -> chest(m.key())).toList(), heaps = s.marks().stream().filter(m -> m.key().equals("search")).toList();
        boolean heap = mark.key().equals("search");
        List<Mark> same = heap ? heaps : chests;
        int i = same.indexOf(mark), n = same.size(), shift = 0;
        List<ItemStack> out = new ArrayList<>();
        for (Map.Entry<String, Integer> g : goods(s.place(), heap, (heap ? chests : heaps).isEmpty()).entrySet()) {
            int count = g.getValue() / n + (Math.floorMod(i + shift, n) < g.getValue() % n ? 1 : 0);
            shift += g.getValue() % n;
            if (count > 0) add(out, g.getKey(), count);
        }
        if (!out.isEmpty()) return out;
        // Where the plan names nothing: two of the things one gathers in this world.
        String ns = s.place().substring(0, s.place().indexOf('/'));
        List<String> raws = Content.objects(Design.world(ns), "raws").stream().filter(r -> Content.str(r, "kind", "").matches("ore|crop|plant|drop")).map(r -> Content.str(r, "id", "")).toList();
        RandomSource random = RandomSource.create(mark.at().asLong());
        for (int k = 0; k < 2 && !raws.isEmpty(); k++) add(out, raws.get(random.nextInt(raws.size())), 2 + random.nextInt(3));
        return out;
    }

    private static void add(List<ItemStack> out, String id, int n) {
        ItemStack all = StorySystem.stack(id);
        while (n > 0 && !all.isEmpty()) {
            int k = Math.min(n, all.getMaxStackSize());
            out.add(all.copyWithCount(k));
            n -= k;
        }
    }

    /** In one chest of four, on top of the rest: a meal of this world's cook or some of what one cooks with, from FOOD in design/coins.py. Mostly nothing. */
    public static ItemStack food(String ns, RandomSource random) {
        JsonObject food = Content.obj(Content.obj(Design.section("coins"), "food"), ns);
        boolean meal = random.nextBoolean();
        List<String> of = Content.strings(food, meal ? "meals" : "goods");
        if (of.isEmpty() || random.nextInt(4) > 0) return ItemStack.EMPTY;
        return StorySystem.stack(of.get(random.nextInt(of.size())) + "*" + (meal ? 1 : 2 + random.nextInt(3)));
    }

    private static List<ItemStack> things(ServerPlayer p, Spot s, Mark mark) {
        List<ItemStack> out = share(s, mark);
        String ns = s.place().substring(0, s.place().indexOf('/'));
        boolean heap = mark.key().equals("search");
        List<Mark> same = s.marks().stream().filter(m -> heap ? m.key().equals("search") : chest(m.key())).toList();
        if (!heap && (s.dungeon() || s.marks().stream().anyMatch(o -> o.key().equals("miniboss")))) Artifacts.lay(p, s.place(), same.stream().allMatch(m -> m == mark || had(p, m.at())), out);
        long marks = same.indexOf(mark) < Content.integer(Design.section("coins"), heap ? "finds" : "chests", 5) ? Income.of(ns, heap ? "found" : "chest") : 0;
        if (marks > 0) Marks.give(p, marks);
        CompoundTag books = Keeper.of(p).sub("dungeons");
        if (!books.getBoolean("book:" + s.place())) {
            List<ItemStack> all = Enchanting.books(p.registryAccess(), s.place());
            if (!all.isEmpty()) books.putBoolean("book:" + s.place(), true);
            out.addAll(all);
        }
        ItemStack food = heap ? ItemStack.EMPTY : food(ns, p.getRandom());
        if (!food.isEmpty()) out.add(food);
        if (mark.key().startsWith("extra:")) {
            ItemStack weapon = Extras.take(p, mark.key().substring(6));
            if (!weapon.isEmpty()) out.add(weapon);
        }
        return out;
    }
}
