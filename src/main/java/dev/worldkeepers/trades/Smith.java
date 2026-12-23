package dev.worldkeepers.trades;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** What the smith can do with the thing in the main hand. Client and server make the same list, and the server checks again. */
public final class Smith {
    /** step: the step that teaches it. result: what is in the hand afterwards. gain: what one gets besides. lock: why not, or null. */
    public record Work(String key, int step, String name, String text, ItemStack result, List<ItemStack> gain, List<Forge.Cost> cost, String lock) {}

    private static final String ASLEEP = "trades_asleep", OTHER = "trades_other";
    private static final int HABITS = 3;

    private Smith() {}

    static void init() {
        UseBlockCallback.EVENT.register(TradesSystem.FIRST, (player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator() || !bench(level.getBlockState(hit.getBlockPos()))) return InteractionResult.PASS;
            ItemStack s = player.getMainHandItem();
            CompoundTag mine = player instanceof ServerPlayer p ? TradesSystem.mine(p) : Keeper.local.getCompound("trades");
            boolean knows = mine.getInt("smith") >= 1;
            // After taking something apart the hand is empty, and it can still be put together again.
            if (!works(s) && !(knows && s.isEmpty() && !mine.getCompound("last").isEmpty())) {
                if (!knows || !(s.getItem() instanceof Weapon) && !s.isDamageableItem()) return InteractionResult.PASS;
                if (player instanceof ServerPlayer p) TradesSystem.tell(p, s.getItem() instanceof Weapon ? "A relic is one of a kind. It stays what it is." : "This is not forge work. Only weapons and armour from a forge come apart.");
                return InteractionResult.SUCCESS;
            }
            if (player instanceof ServerPlayer p) {
                if (knows) Fx.send(p, new TradesNet.Open());
                else TradesSystem.tell(p, "It could be taken apart, if one knew how. Marta Hask in Firstmark does.");
            }
            return InteractionResult.SUCCESS;
        });
    }

    private static boolean bench(BlockState s) {
        if (s.getBlock() instanceof AnvilBlock || s.is(Blocks.SMITHING_TABLE) || s.is(Blocks.GRINDSTONE)) return true;
        JsonObject b = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString());
        return b != null && Content.str(b, "use", "").equals("worldkeepers:forge");
    }

    // ---- the thing itself

    /** Weapons and armour of ours. A relic is one of a kind and stays what it is. */
    static boolean works(ItemStack s) {
        return s.getItem() instanceof Weapon w ? !(w.family instanceof Relic) : s.getItem() instanceof Armour.Piece && family(s) != null;
    }

    private static Family family(ItemStack s) {
        if (s.getItem() instanceof Weapon w) return w.family;
        String ns = BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace();
        for (Family f : CombatSystem.FAMILIES.values()) if (f.id.startsWith(ns + ":") && !(f instanceof Relic)) return f;
        return CombatSystem.FAMILIES.get("worldkeepers:keeper");
    }

    private static String metal(Family f) {
        String id = Content.str(f.json, "metal", "");
        return id.isEmpty() || !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id)) ? "minecraft:iron_ingot" : id;
    }

    private static ItemStack item(String id, int n) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), n);
    }

    /** Less than it took to make, and nothing a boss or a puzzle left. */
    static List<ItemStack> scrap(ItemStack s) {
        List<ItemStack> out = new ArrayList<>();
        Family f = family(s);
        if (f == null) return out;
        int n = s.getItem() instanceof Weapon ? f.home == 0 ? 2 : 5 : s.getItem() instanceof Armour.Piece a && a.getType() == ArmorItem.Type.CHESTPLATE || s.getItem() instanceof Armour.Piece b && b.getType() == ArmorItem.Type.LEGGINGS ? 3 : 2;
        out.add(item(metal(f), n));
        int habits = habits(s).size() + asleep(s).size();
        if (habits > 0) out.add(item("worldkeepers:coin", 6 * habits));
        for (String seat : s.getOrDefault(CombatSystem.SEATS, List.<String>of())) if (!seat.isEmpty()) out.add(item(seat, 1));
        return out;
    }

    static List<String> habits(ItemStack s) {
        return s.getOrDefault(CombatSystem.QUIRKS, List.of());
    }

    public static List<String> asleep(ItemStack s) {
        List<String> out = new ArrayList<>();
        for (Tag t : s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getList(ASLEEP, 8)) out.add(t.getAsString());
        return out;
    }

    /** The weapon on the other end of the handle, or nothing. */
    public static ItemStack other(ItemStack s, net.minecraft.core.HolderLookup.Provider lookup) {
        CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return t.contains(OTHER, 10) ? ItemStack.parseOptional(lookup, t.getCompound(OTHER)) : ItemStack.EMPTY;
    }

    private static boolean doubled(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(OTHER);
    }

    private static ItemStack bound(ItemStack s, ItemStack other, net.minecraft.core.HolderLookup.Provider lookup) {
        ItemStack out = s.copy();
        CustomData.update(DataComponents.CUSTOM_DATA, out, t -> {
            if (other.isEmpty()) t.remove(OTHER);
            else t.put(OTHER, other.save(lookup));
        });
        return out;
    }

    static boolean fits(String habit, ItemStack s) {
        Quirks.Quirk q = Quirks.ALL.get(habit);
        if (q == null) return false;
        if (s.getItem() instanceof Armour.Piece) return q.fits().equals("armour");
        if (!(s.getItem() instanceof Weapon w)) return false;
        return switch (q.fits()) {
            case "weapon" -> true;
            case "melee" -> switch (w.type) {
                case SWORD, GREATSWORD, DAGGERS, SPEAR, SHIELD, SCYTHE, GAUNTLETS, FLAIL -> true;
                default -> false;
            };
            case "shots" -> switch (w.type) {
                case BOW, CROSSBOW, CANNON, THROWING, STAFF, SPELLBOOK -> true;
                default -> false;
            };
            default -> false;
        };
    }

    /** What fits is awake, the rest sleeps in the metal. */
    private static ItemStack wake(ItemStack s, List<String> all) {
        List<String> up = all.stream().filter(q -> fits(q, s)).toList(), down = all.stream().filter(q -> !fits(q, s)).toList();
        if (up.isEmpty()) s.remove(CombatSystem.QUIRKS);
        else s.set(CombatSystem.QUIRKS, up);
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> {
            ListTag l = new ListTag();
            down.forEach(q -> l.add(StringTag.valueOf(q)));
            if (l.isEmpty()) t.remove(ASLEEP);
            else t.put(ASLEEP, l);
        });
        return s;
    }

    static ItemStack turned(ItemStack s, Weapon into) {
        ItemStack out = s.transmuteCopy(into, 1);
        out.remove(CombatSystem.SHELLS);
        Set<String> all = new LinkedHashSet<>(habits(s));
        all.addAll(asleep(s));
        return wake(out, List.copyOf(all));
    }

    // ---- the list

    public static List<Work> list(Player p, CompoundTag trades) {
        List<Work> out = new ArrayList<>();
        ItemStack s = p.getMainHandItem();
        int step = trades.getInt("smith");
        CompoundTag last = trades.getCompound("last");
        if (works(s) && step >= 1) {
            out.add(new Work("apart", 1, "Take it apart", "What it is made of comes back, though not all of it. It can be put together again until you take the next thing apart.", ItemStack.EMPTY, scrap(s), List.of(), doubled(s) ? "Take the other end off first." : null));
        }
        if (!last.isEmpty()) {
            ItemStack was = ItemStack.parseOptional(p.registryAccess(), last.getCompound("item"));
            if (!was.isEmpty()) out.add(new Work("again", 1, "Put the last one together", "Everything back where it was. It will not hold it against you.", was, List.of(), scrap(was).stream().map(x -> new Forge.Cost(TradesSystem.id(x), x.getCount())).toList(), null));
        }
        if (!works(s)) return out;
        if (step >= 2 && s.getItem() instanceof Weapon w) CombatSystem.WEAPONS.forEach((id, to) -> {
            if (to.family == w.family && to != w) out.add(new Work("turn:" + id, 2, new ItemStack(to).getHoverName().getString(), "The same iron with another handle. Rank, habits, marks and name stay.", turned(s, to), List.of(), List.of(new Forge.Cost(metal(w.family), 2)), null));
        });
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack from = inv.items.get(i);
            if (i == inv.selected || !works(from) || doubled(from)) continue;
            if (step >= 4) for (String q : habits(from)) {
                Set<String> all = new LinkedHashSet<>(habits(s));
                all.addAll(asleep(s));
                if (!fits(q, s) || all.contains(q)) continue;
                boolean full = all.size() >= HABITS;
                all.add(q);
                out.add(new Work("habit:" + i + ":" + q, 4, Quirks.ALL.get(q).note(), Quirks.ALL.get(q).text() + " Out of: " + from.getHoverName().getString() + ". What is left of it is metal.", full ? s.copy() : wake(s.copy(), List.copyOf(all)), scrap(from), List.of(), full ? "Three habits are all that one thing can remember." : null));
            }
            if (step >= 5 && s.getItem() instanceof Weapon w && from.getItem() instanceof Weapon && !doubled(s))
                out.add(new Work("two:" + i, 5, "+ " + from.getHoverName().getString(), "On the other end of the handle. Crouch and press the key for swapping hands to turn it over. It comes off again whenever you like.", bound(s, from, p.registryAccess()), List.of(), List.of(new Forge.Cost(metal(w.family), 4)), null));
        }
        if (doubled(s)) out.add(new Work("split", 5, "Take the other end off", "Two weapons again.", bound(s, ItemStack.EMPTY, p.registryAccess()), List.of(other(s, p.registryAccess())), List.of(), null));
        return out;
    }

    public static boolean pays(Player p, Work w) {
        return w.lock == null && (p.getAbilities().instabuild || w.cost.stream().allMatch(c -> Forge.carried(p, c.item()) >= c.need()));
    }

    /** Nothing is taken before the result is certain. */
    public static boolean make(ServerPlayer p, String key) {
        if (!p.isAlive() || p.isSpectator() || !near(p)) return false;
        Work w = list(p, TradesSystem.mine(p)).stream().filter(x -> x.key.equals(key)).findFirst().orElse(null);
        if (w == null || !pays(p, w)) return false;
        ItemStack held = p.getMainHandItem().copy();
        Inventory inv = p.getInventory();
        if (!p.getAbilities().instabuild) Forge.pay(p, w.cost);
        String[] part = key.split(":", 3);
        CompoundTag mine = TradesSystem.mine(p);
        switch (part[0]) {
            case "apart" -> {
                CompoundTag last = new CompoundTag();
                last.put("item", held.save(p.registryAccess()));
                mine.put("last", last);
                inv.setItem(inv.selected, ItemStack.EMPTY);
            }
            case "again" -> {
                mine.remove("last");
                TradesSystem.give(p, w.result.copy());
            }
            case "habit", "two" -> {
                inv.items.set(Integer.parseInt(part[1]), ItemStack.EMPTY);
                inv.setItem(inv.selected, w.result.copy());
            }
            default -> inv.setItem(inv.selected, w.result.copy());
        }
        for (ItemStack g : w.gain) TradesSystem.give(p, g.copy());
        if (part[0].equals("apart")) TradesSystem.deed(p, "smith", 1, "");
        if (!part[0].equals("again")) TradesSystem.deed(p, "smith", 2, "");
        if (part[0].matches("turn|habit|two")) TradesSystem.deed(p, "smith", 3, metal(family(held)));
        Keeper.of(p).sync();
        p.inventoryMenu.broadcastChanges();
        TradesSystem.sound(p, "sfx.forge_hammer", 1, 1);
        Blows.puff(p, p.position().add(p.getLookAngle().scale(1.4)).add(0, 1.1, 0), ParticleTypes.LAVA, 8, .3, 0);
        Blows.say(p, p.getEyePosition().add(p.getLookAngle().scale(2)), switch (part[0]) {
            case "apart" -> "CLATTER!";
            case "again" -> "AS IT WAS!";
            case "habit" -> "REMEMBERED!";
            default -> "CLANG!";
        }, 0xF2B45A, 1.2f);
        return true;
    }

    private static boolean near(ServerPlayer p) {
        if (Boolean.getBoolean("fabric-api.gametest") || p.isCreative()) return true;
        for (BlockPos pos : BlockPos.withinManhattan(p.blockPosition(), 7, 5, 7)) if (bench(p.level().getBlockState(pos))) return true;
        return false;
    }

    /** Turns the handle over. */
    public static void flip(ServerPlayer p) {
        ItemStack s = p.getMainHandItem(), other = other(s, p.registryAccess());
        if (other.isEmpty() || !p.isAlive() || p.getCooldowns().isOnCooldown(s.getItem()) && !p.isCreative()) return;
        ItemStack now = bound(other, bound(s, ItemStack.EMPTY, p.registryAccess()), p.registryAccess());
        p.getInventory().setItem(p.getInventory().selected, now);
        TradesSystem.sound(p, "sfx.swing", 1, 1.4f);
        Blows.say(p, p.getEyePosition().add(p.getLookAngle().scale(1.6)), "TURN!", 0xE8E4DA, .8f);
    }

    // ---- deeds

    /** Anything of ours that came off a forge. */
    static void made(ServerPlayer p, String id) {
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (item instanceof Weapon || item instanceof Armour.Piece) TradesSystem.deed(p, "smith", 3, metal(family(new ItemStack(item))));
    }

    static void beat(ServerPlayer p, String mob) {
        JsonObject m = Content.get("mobs", mob);
        if (m != null ? !Content.str(m, "kind", "mob").equals("mob") : mob.matches("minecraft:(warden|wither|ender_dragon|elder_guardian)")) TradesSystem.deed(p, "smith", 4, "");
    }

    /** The forge counts its works itself. */
    static void watch(ServerPlayer p) {
        CompoundTag t = TradesSystem.mine(p);
        int forged = Keeper.of(p).tag().getInt("forged"), seen = t.getInt("forged");
        if (forged == seen) return;
        t.putInt("forged", forged);
        for (int i = 0; i < Math.min(3, forged - seen); i++) TradesSystem.deed(p, "smith", TradesSystem.knows(p, "smith", 1) ? 2 : 0, "");
    }
}
