package dev.worldkeepers.enchanting;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Hooks;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.EnchantingTableBlock;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One item, the bag, and the number of bookshelves. What one picks stays with the client until the button is pressed. */
public final class EnchantMenu extends AbstractContainerMenu {
    public static final MenuType<EnchantMenu> TYPE = Registry.register(BuiltInRegistries.MENU, Worldkeepers.id("enchanting"), new MenuType<>((id, bag) -> new EnchantMenu(id, bag, ContainerLevelAccess.NULL), FeatureFlags.VANILLA_SET));
    public static final int ITEM_X = 9, ITEM_Y = 46, BAG_X = 18, BAG_Y = 148;

    /** Enchantment to level: how the item shall be. */
    public record Wish(int menu, Map<ResourceLocation, Integer> want) implements CustomPacketPayload {
        public static final Type<Wish> TYPE = new Type<>(Worldkeepers.id("enchant"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Wish> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Wish::menu, ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT, 128), Wish::want, Wish::new);

        @Override
        public Type<Wish> type() {
            return TYPE;
        }
    }

    /** Registers the menu: only a call into this class does, and later the registry is frozen. */
    static void init() {}

    private final Player player;
    private final ContainerLevelAccess at;
    private final DataSlot shelves = addDataSlot(DataSlot.standalone());
    private final SimpleContainer input = new SimpleContainer(1);

    EnchantMenu(int id, Inventory bag, ContainerLevelAccess at) {
        super(TYPE, id);
        player = bag.player;
        this.at = at;
        addSlot(new Slot(input, 0, ITEM_X, ITEM_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !fits(stack).isEmpty();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) addSlot(new Slot(bag, 9 + y * 9 + x, BAG_X + x * 18, BAG_Y + y * 18));
        for (int x = 0; x < 9; x++) addSlot(new Slot(bag, x, BAG_X + x * 18, BAG_Y + 58));
        count();
    }

    private void count() {
        at.execute((level, pos) -> shelves.set(Town.shelves(level, pos)));
    }

    public List<Enchants.Entry> fits(ItemStack stack) {
        return Enchants.fits(player.registryAccess(), stack);
    }

    public ItemStack item() {
        return input.getItem(0);
    }

    public int shelves() {
        return shelves.get();
    }

    /** Null when all is well, else why the button does nothing. */
    public String enchant(ServerPlayer p, Map<ResourceLocation, Integer> want) {
        ItemStack stack = item();
        List<Enchants.Entry> fits = fits(stack);
        Enchants.Bill bill = Enchants.bill(fits, stack, want);
        if (!bill.news() && !bill.less()) return "nothing";
        if (!p.hasInfiniteMaterials() && p.experienceLevel < bill.need() && bill.news()) return "level";
        ItemEnchantments.Mutable on = new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        for (Enchants.Entry e : fits) {
            int now = Enchants.level(stack, e.id()), then = want.getOrDefault(e.id(), 0);
            if (then < 0 || then > e.levels()) return "highest";
            if (then > now && shelves.get() < Enchants.shelves(then, e.levels())) return "shelves";
            Enchants.Entry apart = Enchants.apart(e);
            if (then > 0 && apart != null && want.getOrDefault(apart.id(), 0) > 0) return "apart";
            Holder<Enchantment> h = Enchants.holder(p.registryAccess(), e);
            on.set(h, then);
        }
        stack.set(DataComponents.ENCHANTMENTS, on.toImmutable());
        if (!p.hasInfiniteMaterials()) p.onEnchantmentPerformed(stack, bill.pay());
        input.setChanged();
        broadcastChanges();
        at.execute((level, pos) -> level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1, level.random.nextFloat() * .1f + .9f));
        if (bill.news()) Hooks.signal(p, "enchanted");
        return null;
    }

    @Override
    public void broadcastChanges() {
        count();
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player p, int i) {
        Slot from = slots.get(i), to = slots.getFirst();
        ItemStack stack = from.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (i == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), false)) return ItemStack.EMPTY;
            from.setChanged();
            return ItemStack.EMPTY;
        }
        if (!to.mayPlace(stack) || stack.getCount() > 1) return ItemStack.EMPTY;
        ItemStack old = to.getItem();
        to.setByPlayer(stack);
        from.setByPlayer(old);
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player p) {
        return at.evaluate((level, pos) -> level.getBlockState(pos).getBlock() instanceof EnchantingTableBlock && p.canInteractWithBlock(pos, 4), true);
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        at.execute((level, pos) -> clearContainer(p, input));
    }
}
