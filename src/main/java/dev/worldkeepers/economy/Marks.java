package dev.worldkeepers.economy;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Rescue;
import dev.worldkeepers.story.StorySystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** All marks of a player, Purse and bag together, counted in copper. 100 copper are one silver, 100 silver one gold. Owner: money. */
public final class Marks {
    public static final String COPPER = "worldkeepers:coin", SILVER = "worldkeepers:silver_mark", GOLD = "worldkeepers:gold_mark", PURSE = "firstmark:purse", AMULET = "firstmark:money_amulet";
    /** Largest first, with what one is worth in copper. */
    public static final List<String> KINDS = List.of(GOLD, SILVER, COPPER);
    public static final int[] WORTH = {10000, 100, 1};
    /** On marks taken out of a Purse: whose. That Purse leaves them in the bag. */
    private static final String OUT = "wk_out";

    private Marks() {}

    public static void init() {
        MoneyNet.init();
        Purse.init();
        Shops.init();
        Income.init();
        // After everybody who can still save the player.
        ResourceLocation last = Worldkeepers.id("marks");
        ServerLivingEntityEvents.ALLOW_DEATH.addPhaseOrdering(Event.DEFAULT_PHASE, last);
        ServerLivingEntityEvents.ALLOW_DEATH.register(last, (e, source, amount) -> {
            if (e instanceof ServerPlayer p && !totem(p, source)) {
                die(p);
                // A grave mod empties the bag before dropAll.
                Rescue.die(p);
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (e instanceof WkMob m) fell(m, source);
            // Minecraft's own pay half as often.
            else if (e instanceof net.minecraft.world.entity.monster.Enemy && source.getEntity() instanceof ServerPlayer && !Worldkeepers.ns(e.level()).isEmpty() && e.getRandom().nextBoolean() && Income.carries(e.getRandom().nextDouble()))
                stacks(Income.of(Worldkeepers.ns(e.level()), "enemy")).forEach(e::spawnAtLocation);
        });
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** What one of these is worth in copper, 0 for anything that is no mark. */
    public static int worth(ItemStack s) {
        if (!s.isEmpty()) for (int i = 0; i < WORTH.length; i++) if (s.is(item(KINDS.get(i)))) return WORTH[i];
        return 0;
    }

    private static CompoundTag tag(ServerPlayer p) {
        return Keeper.of(p).sub("money");
    }

    /** What lies in the Purse. It belongs to the player, not to the item. */
    public static long inPurse(ServerPlayer p) {
        return tag(p).getLong("marks");
    }

    private static void inPurse(ServerPlayer p, long copper) {
        tag(p).putLong("marks", copper);
    }

    /** Worn or anywhere in the bag. */
    public static boolean purse(ServerPlayer p) {
        Item purse = item(PURSE);
        ItemStack worn = Accessories.tool(p, "purse");
        return purse != Items.AIR && (worn != null && worn.is(purse) || p.getInventory().hasAnyMatching(s -> s.is(purse)));
    }

    private static long inBag(ServerPlayer p) {
        long n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) n += (long) worth(p.getInventory().getItem(i)) * p.getInventory().getItem(i).getCount();
        return n;
    }

    public static long has(ServerPlayer p) {
        return inPurse(p) + inBag(p);
    }

    /** Takes them from bag and Purse. False, and nothing is taken, when there are too few. */
    public static boolean pay(ServerPlayer p, long copper) {
        if (copper < 0 || has(p) < copper) return false;
        long purse = Math.min(inPurse(p), copper), rest = copper - purse;
        inPurse(p, inPurse(p) - purse);
        if (rest > 0) put(p, take(p, s -> true) - rest);
        p.containerMenu.broadcastChanges();
        return true;
    }

    /** Into the Purse, without one into the bag. Says so in one line above the hotbar. */
    public static void give(ServerPlayer p, long copper) {
        if (copper <= 0) return;
        put(p, copper);
        tell(p, copper);
    }

    private static void put(ServerPlayer p, long copper) {
        if (purse(p)) inPurse(p, inPurse(p) + copper);
        else stacks(copper).forEach(s -> StorySystem.give(p, s));
    }

    private static void tell(ServerPlayer p, long copper) {
        p.displayClientMessage(Component.literal("+ " + text(copper)).withStyle(ChatFormatting.GOLD), true);
        p.playNotifySound(Sounds.get("sfx.coin"), SoundSource.PLAYERS, .6f, 1);
    }

    /** The fewest marks that make this sum, in stacks. For drops and chests. */
    public static List<ItemStack> stacks(long copper) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < WORTH.length; i++) {
            Item kind = item(KINDS.get(i));
            for (long n = copper / WORTH[i]; n > 0; n -= kind.getDefaultMaxStackSize()) out.add(new ItemStack(kind, (int) Math.min(n, kind.getDefaultMaxStackSize())));
            copper %= WORTH[i];
        }
        return out;
    }

    /** Removes marks from the bag. Returns what they were worth. */
    private static long take(ServerPlayer p, Predicate<ItemStack> which) {
        long n = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (worth(s) == 0 || !which.test(s)) continue;
            n += (long) worth(s) * s.getCount();
            inv.setItem(i, ItemStack.EMPTY);
        }
        return n;
    }

    private static boolean takenOut(ServerPlayer p, ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d != null && d.copyTag().getString(OUT).equals(p.getStringUUID());
    }

    /** From the bag into the Purse. all: also what the player took out before. */
    public static void collect(ServerPlayer p, boolean all) {
        long n = take(p, s -> all || !takenOut(p, s));
        if (n == 0) return;
        inPurse(p, inPurse(p) + n);
        tell(p, n);
    }

    /** kind: a place in {@link #KINDS}. Takes them out as items, for a friend. */
    public static boolean takeOut(ServerPlayer p, int kind, int n) {
        if (kind < 0 || kind >= WORTH.length || n < 1 || n > 64 || !purse(p) || inPurse(p) < (long) n * WORTH[kind]) return false;
        inPurse(p, inPurse(p) - (long) n * WORTH[kind]);
        ItemStack out = new ItemStack(item(KINDS.get(kind)), n);
        CustomData.update(DataComponents.CUSTOM_DATA, out, t -> t.putString(OUT, p.getStringUUID()));
        StorySystem.give(p, out);
        return true;
    }

    private static boolean totem(ServerPlayer p, DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (p.getMainHandItem().is(Items.TOTEM_OF_UNDYING) || p.getOffhandItem().is(Items.TOTEM_OF_UNDYING));
    }

    private static void fell(WkMob m, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer) || m.guest || m.def().boss() || !m.def().mood.equals("hostile") || !Income.carries(m.getRandom().nextDouble())) return;
        stacks(Income.of(Worldkeepers.ns(m.level()), "enemy")).forEach(m::spawnAtLocation);
    }

    /** Half of all marks is gone. The rest, the Purse and the amulet stay with the player and out of the grave. */
    static void die(ServerPlayer p) {
        ItemStack worn = Accessories.tool(p, "amulet");
        boolean purse = purse(p), safe = worn != null && !worn.isEmpty() && worn.is(item(AMULET));
        long all = inPurse(p) + take(p, s -> true), lost = safe ? 0 : all * Content.integer(Design.section("coins"), "lost", 0) / 100;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !s.is(item(PURSE)) && !s.is(item(AMULET))) continue;
            inv.setItem(i, ItemStack.EMPTY);
            StorySystem.give(p, s);
        }
        if (purse) inPurse(p, all - lost);
        else {
            // Without a Purse the bag pays first, what an old Purse holds stays where it is.
            long kept = Math.min(inPurse(p), all - lost);
            inPurse(p, kept);
            stacks(all - lost - kept).forEach(s -> StorySystem.give(p, s));
        }
        if (lost > 0) p.sendSystemMessage(Component.literal("You lost " + text(lost) + ". A Money Amulet keeps them safe.").withStyle(ChatFormatting.GOLD));
    }

    /** "2 silver 40 copper" */
    public static String text(long copper) {
        long g = copper / 10000, s = copper / 100 % 100, c = copper % 100;
        return ((g > 0 ? g + " gold " : "") + (s > 0 ? s + " silver " : "") + (c > 0 || copper == 0 ? c + " copper" : "")).trim();
    }
}
