package dev.worldkeepers.combat;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

/** The forge: a thing, its upgrade, what comes out. Works like a smithing table. */
public final class ForgeMenu extends ItemCombinerMenu {
    public static final MenuType<ForgeMenu> TYPE = Registry.register(BuiltInRegistries.MENU, Worldkeepers.id("forge"), new MenuType<>(ForgeMenu::new, FeatureFlags.VANILLA_SET));

    /** The first slot of the bag. */
    public static final int BAG = 3;
    /** For the screen: somebody just took the result. */
    public java.util.function.Consumer<ItemStack> struck = out -> {};

    private ForgeMenu(int id, Inventory bag) {
        this(id, bag, ContainerLevelAccess.NULL);
    }

    public ForgeMenu(int id, Inventory bag, ContainerLevelAccess at) {
        super(TYPE, id, bag, at);
    }

    static void init() {}

    @Override
    protected ItemCombinerMenuSlotDefinition createInputSlotDefinitions() {
        return ItemCombinerMenuSlotDefinition.create().withSlot(0, 27, 44, Forge::thing).withSlot(1, 133, 44, Forge::adds).withResultSlot(2, 80, 44).build();
    }

    @Override
    protected boolean isValidBlock(BlockState state) {
        var block = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        return block != null && Content.str(block, "use", "").equals("worldkeepers:forge");
    }

    @Override
    protected boolean mayPickup(Player p, boolean full) {
        return full;
    }

    @Override
    public void createResult() {
        Forge.Done d = Forge.combine(inputSlots.getItem(0), inputSlots.getItem(1));
        resultSlots.setItem(0, d == null ? ItemStack.EMPTY : d.out());
    }

    @Override
    protected void onTake(Player p, ItemStack out) {
        Forge.Done d = Forge.combine(inputSlots.getItem(0), inputSlots.getItem(1));
        // A Shift-click has moved everything out of the stack before this is called.
        if (out.isEmpty() && d != null) out = d.out();
        out.onCraftedBy(p.level(), p, out.getCount());
        ItemStack add = d != null && d.left() != null ? d.left() : inputSlots.getItem(1).copyWithCount(inputSlots.getItem(1).getCount() - 1);
        inputSlots.setItem(0, ItemStack.EMPTY);
        inputSlots.setItem(1, add);
        access.execute((level, pos) -> level.levelEvent(LevelEvent.SOUND_SMITHING_TABLE_USED, pos, 0));
        if (p instanceof ServerPlayer s) Forge.taken(s, out);
        else struck.accept(out);
    }

    /** Both lie there, but nothing comes of it. */
    public boolean wrong() {
        return !inputSlots.getItem(0).isEmpty() && !inputSlots.getItem(1).isEmpty() && resultSlots.isEmpty();
    }
}
