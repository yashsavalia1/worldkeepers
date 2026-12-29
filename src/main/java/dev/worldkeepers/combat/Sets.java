package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/** The weapon and armor set of every world and its levels 1 to 5. The level belongs to player and set, not to the item. Owner: sets. */
public final class Sets {
    public static final int MOST = 5;
    static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Until when somebody is frozen, in game time of its world. */
    private static final Map<LivingEntity, Long> FROZEN = new WeakHashMap<>(), WEAK = new WeakHashMap<>(), CRACKED = new WeakHashMap<>(), SILENT = new WeakHashMap<>();

    private Sets() {}

    public static void init() {
        SetPower.register();
    }

    // ---- levels

    /** How far this player has come. track: "weapon" or "armor", 0 when they have no piece of it yet, else 1 to 5: the best weapon, or what all four pieces of armor have reached. What a piece can do stands on the piece. */
    public static int level(ServerPlayer p, String ns, String track) {
        return level(Keeper.of(p).tag(), ns, track);
    }

    /** The same from the data the client has: Keeper.local. */
    public static int level(CompoundTag keeper, String ns, String track) {
        return keeper.getCompound("sets").getInt(ns + ":" + track);
    }

    static void level(ServerPlayer p, String ns, String track, int level) {
        Keeper.of(p).sub("sets").putInt(ns + ":" + track, Math.clamp(level, 1, MOST));
        Keeper.of(p).sync();
        Hooks.signal(p, "set:" + ns + ":" + track + ":" + level);
    }

    /** This player made this piece better. */
    static void took(ServerPlayer p, ItemStack s) {
        String ns = worldOf(s), track = trackOf(s);
        if (ns.isEmpty()) return;
        CompoundTag sets = Keeper.of(p).sub("sets");
        int now = Math.max(1, sets.getInt(ns + ":" + track)), then = level(s);
        if (s.getItem() instanceof Armour.Piece a) {
            // Before 0.4.3 all four had one level, so a piece without a number of its own is as far as the armor.
            String mine = ns + ":" + a.getEquipmentSlot().getName();
            for (EquipmentSlot slot : WORN) if (!sets.contains(ns + ":" + slot.getName())) sets.putInt(ns + ":" + slot.getName(), now);
            sets.putInt(mine, Math.max(then, sets.getInt(mine)));
            for (EquipmentSlot slot : WORN) then = Math.min(then, sets.getInt(ns + ":" + slot.getName()));
        }
        if (then > now) level(p, ns, track, then);
    }

    /** The world whose set this item belongs to, or "". */
    public static String worldOf(ItemStack stack) {
        return worldOf(stack.getItem());
    }

    static String worldOf(Item item) {
        return switch (item) {
            case Weapon w when w.family instanceof SetFamily f -> f.ns;
            case Armour.Piece a -> a.world;
            default -> "";
        };
    }

    /** "weapon", "armor", or "" for anything that is no set piece. */
    public static String trackOf(ItemStack stack) {
        return worldOf(stack).isEmpty() ? "" : stack.getItem() instanceof Weapon ? "weapon" : "armor";
    }

    /** What the worn armor of this set can do, on both sides: 0 below two pieces, 1 with two or three, with all four the level that every one of them has. */
    public static int armor(Player p, String ns) {
        int n = 0, low = MOST;
        for (EquipmentSlot slot : WORN) {
            ItemStack s = p.getItemBySlot(slot);
            if (!(s.getItem() instanceof Armour.Piece a) || !a.world.equals(ns)) continue;
            n++;
            low = Math.min(low, level(s));
        }
        return n < 2 ? 0 : n < 4 ? 1 : low;
    }

    public static boolean worn(Player p, String ns, int level) {
        return armor(p, ns) >= level;
    }

    public static boolean wears(ServerPlayer p, String ns, int level) {
        return worn(p, ns, level);
    }

    /** A weapon of that set is in the main hand, at this level or higher. */
    public static boolean holds(ServerPlayer p, String ns, int level) {
        return worldOf(p.getMainHandItem()).equals(ns) && level(p.getMainHandItem()) >= level;
    }

    static void look(ServerPlayer p) {
        look(p, Worldkeepers.ns(p.level()));
    }

    /** Writes what this world, here, makes of every weapon and piece of armor the player carries, never a level. The first piece begins the set. */
    static void look(ServerPlayer p, String here) {
        CompoundTag sets = Keeper.of(p).tag().getCompound("sets");
        Set<String> fresh = new LinkedHashSet<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!(s.getItem() instanceof Weapon) && !(s.getItem() instanceof Armour.Piece)) continue;
            String ns = worldOf(s);
            boolean home = !ns.isEmpty() && ns.equals(here), old = old(s, here);
            if (home(s) != home) s.set(CombatSystem.HOME, home);
            if (old(s) != old) s.set(CombatSystem.OLD, old);
            if (!ns.isEmpty() && sets.getInt(ns + ":" + trackOf(s)) == 0) fresh.add(ns + ":" + trackOf(s));
        }
        for (String set : fresh) level(p, set.substring(0, set.indexOf(':')), set.substring(set.indexOf(':') + 1), 1);
    }

    /** As written on the item, 1 to 5. */
    public static int level(ItemStack s) {
        return s.getOrDefault(CombatSystem.LEVEL, 1);
    }

    static boolean home(ItemStack s) {
        return s.getOrDefault(CombatSystem.HOME, false);
    }

    static boolean old(ItemStack s) {
        return s.getOrDefault(CombatSystem.OLD, false);
    }

    /** Half as strong here as at home: in every later world and in the others of its group. What one begins with is from the first world. The Nether, the End and the Night Shift have no layer, nothing is old there. */
    private static boolean old(ItemStack s, String here) {
        if (s.getItem() instanceof Weapon w && w.family instanceof Relic r) return r.old(s, here);
        String ns = worldOf(s).isEmpty() ? "firstmark" : worldOf(s);
        return !ns.equals(here) && Design.layer(here) >= Design.layer(ns);
    }

    /** What is left of its strength at home when it is old. */
    static double share(ItemStack s) {
        return old(s) ? .5 : 1;
    }

    /** Of a set piece, from what its world gives at level 1: the bonus of its own world, half of all that where it is old, neither in an earlier world. */
    static double strength(ItemStack s, double base) {
        return Balance.grown(base, level(s), home(s) || old(s)) * share(s);
    }

    // ---- the plan

    /** What the set of this world is called, "Steel". */
    public static String name(String ns) {
        return Content.str(Content.obj(Design.world(ns), "gearset"), "name", "");
    }

    /** The step of the plan that leads to this level, or an empty object. */
    static JsonObject step(String ns, String track, int level) {
        for (JsonObject u : Content.objects(Design.world(ns), "upgrades")) if (Content.str(u, "track", "").equals(track) && Content.integer(u, "step", 0) == level) return u;
        return new JsonObject();
    }

    /** The item that leads to this level. */
    public static String needs(String ns, String track, int level) {
        return Content.str(step(ns, track, level), "id", "");
    }

    /** What this level can do, in the words of the plan. */
    public static String gives(String ns, String track, int level) {
        return level <= 1 ? Content.str(Content.obj(Design.world(ns), "gearset"), track, "") : Content.str(step(ns, track, level), "gives", "");
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    // ---- for the gadgets of the worlds

    /** Stops somebody. Bosses only get slower. The Stop Watch calls this: whoever is frozen takes double damage from the Clock weapon at level 4. */
    public static void freeze(LivingEntity e, int ticks) {
        mark(FROZEN, e, ticks);
        if (big(e)) Strike.effect(e, MobEffects.MOVEMENT_SLOWDOWN, ticks * 2, 2);
        else {
            Strike.stun(e, ticks);
            Strike.effect(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, 9);
        }
    }

    /** How long roots, nets and jaws hold somebody who is caught for so many ticks. */
    public static int held(LivingEntity e, int ticks) {
        if (!(e instanceof ServerPlayer p)) return ticks;
        if (wears(p, "bone_orchard", 1) && SetPower.home(p, "bone_orchard")) return 0;
        return !wears(p, "firstmark", 1) ? ticks : SetPower.home(p, "firstmark") ? 0 : ticks / 2;
    }

    private static void mark(Map<LivingEntity, Long> all, LivingEntity e, int ticks) {
        all.put(e, e.level().getGameTime() + ticks);
    }

    private static boolean marked(Map<LivingEntity, Long> all, LivingEntity e) {
        return all.getOrDefault(e, 0L) > e.level().getGameTime();
    }

    static boolean frozen(LivingEntity e) {
        return marked(FROZEN, e);
    }

    /** Hits weaker for a while. */
    static void weaken(LivingEntity e, int ticks) {
        mark(WEAK, e, ticks);
    }

    static boolean weak(LivingEntity e) {
        return marked(WEAK, e);
    }

    static void crack(LivingEntity e, int ticks) {
        mark(CRACKED, e, ticks);
    }

    static boolean cracked(LivingEntity e) {
        return marked(CRACKED, e);
    }

    static void silence(LivingEntity e, int ticks) {
        mark(SILENT, e, ticks);
    }

    /** Cannot shoot at the moment. For mob/Striker, when it picks an attack: shoot, rain and beam are out then. */
    public static boolean silent(LivingEntity e) {
        return marked(SILENT, e);
    }

    /** The Bone armor climbs bones and vines, on both sides. */
    public static boolean climbs(Player p) {
        if (!worn(p, "bone_orchard", 2) || p.isSpectator() || p.onGround() && !p.horizontalCollision) return false;
        double reach = p.getBbWidth() / 2 + .1;
        for (Direction d : Direction.Plane.HORIZONTAL) if (hold(p.level().getBlockState(BlockPos.containing(p.position().add(d.getStepX() * reach, .1, d.getStepZ() * reach))))) return true;
        return hold(p.getInBlockState());
    }

    private static boolean hold(BlockState s) {
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        return !s.isAir() && (id.contains("bone") || id.contains("rib") || id.contains("vine") || id.contains("root"));
    }

    /** Every boss and miniboss, and whoever is as big as one. */
    static boolean big(LivingEntity e) {
        return e instanceof dev.worldkeepers.mob.WkMob m ? !m.kind().equals("mob") : e.getMaxHealth() >= 100;
    }
}
