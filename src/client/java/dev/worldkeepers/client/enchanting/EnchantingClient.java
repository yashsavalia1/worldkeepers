package dev.worldkeepers.client.enchanting;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.enchanting.EnchantMenu;
import dev.worldkeepers.enchanting.Enchants;
import dev.worldkeepers.enchanting.Town;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class EnchantingClient {
    private EnchantingClient() {}

    public static void init() {
        MenuScreens.register(EnchantMenu.TYPE, EnchantScreen::new);
        BlockRenderLayerMap.INSTANCE.putBlock(Town.SHELF, RenderType.translucent());
        // Under the name of an enchantment what it does: always on a book, with Shift on everything else.
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            ItemEnchantments book = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY), on = book.isEmpty() ? stack.getEnchantments() : book;
            boolean tell = !book.isEmpty() || Screen.hasShiftDown();
            int last = -1;
            for (var e : on.entrySet()) {
                String gives = e.getKey().unwrapKey().map(k -> Enchants.gives(k.location())).orElse(""), name = Enchantment.getFullname(e.getKey(), e.getIntValue()).getString();
                for (int i = 0; i < lines.size(); i++) if (lines.get(i).getString().equals(name)) {
                    if (tell && !gives.isEmpty()) lines.add(i + 1, Component.literal(" " + gives).withColor(0x808080));
                    last = Math.max(last, i);
                    break;
                }
            }
            if (!tell && last >= 0) lines.add(last + 1, Component.literal("Hold Shift to read what they do.").withColor(0x808080));
        });
        Scenes.add("enchanting_tips", mc -> mc.setScreen(new Screen(Component.empty()) {
            private ItemStack with(ItemStack s, String... ids) {
                for (String id : ids) minecraft.level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(ResourceLocation.parse(id)).ifPresent(h -> s.enchant(h, h.value().getMaxLevel()));
                return s;
            }

            @Override
            public boolean isPauseScreen() {
                return false;
            }

            @Override
            public void render(GuiGraphics g, int x, int y, float part) {
                super.render(g, x, y, part);
                g.renderTooltip(font, with(new ItemStack(Items.ENCHANTED_BOOK), "minecraft:mending"), 10, 30);
                g.renderTooltip(font, with(new ItemStack(Items.ENCHANTED_BOOK), "enchantplus:armor/lifeplus", "worldkeepers:quick_cast"), 10, 80);
                g.renderTooltip(font, with(new ItemStack(Items.DIAMOND_SWORD), "minecraft:sharpness", "enchantplus:sword/reach", "minecraft:unbreaking"), 10, 160);
            }
        }), 20);
        Scenes.add("enchanting_town", mc -> {
            mc.setScreen(null);
            Scenes.command(mc, "tp @s ~ ~ ~ 0 20");
            Scenes.command(mc, "setblock ~ ~ ~4 worldkeepers:town_table");
            Scenes.command(mc, "setblock ~-3 ~ ~4 worldkeepers:town_anvil[facing=west]");
            for (int i = 0; i < 5; i++) for (int y = 0; y < 2; y++) Scenes.command(mc, "setblock ~" + (i - 2) + " ~" + y + " ~6 worldkeepers:town_shelf[filled=" + (i + y * 5 < 5 - y * 2 && i != 3) + "]");
        }, 60);
        scene("enchanting_empty", 360, 40, false, null);
        scene("enchanting_poor", 360, 5, true, EnchantScreen::all);
        scene("enchanting_small", 240, 40, true, EnchantScreen::all);
        scene("enchanting_chosen", 360, 40, true, s -> {
            for (int i = 0; i < 4; i++) s.pick(s.fits.get(i * 2), Math.min(i + 2, s.fits.get(i * 2).levels()));
        });
        scene("enchanting_done", 360, 40, true, s -> {
            s.all();
            s.go.onPress();
        });
        scene("enchanting", 360, 40, true, null);
        anvil("anvil_never", "firstmark:set_weapon", "", 1, "book", "minecraft:mending", 1);
        anvil("anvil_unfit", "firstmark:set_weapon", "", 1, "book", "minecraft:blast_protection", 1);
        anvil("anvil_apart", "minecraft:diamond_pickaxe", "minecraft:silk_touch", 1, "book", "minecraft:fortune", 1);
        anvil("anvil_highest", "firstmark:set_weapon", "minecraft:smite", 1, "book", "minecraft:smite", 1);
        anvil("anvil_swap", "firstmark:set_weapon", "minecraft:smite", 1, "firstmark:set_weapon", "minecraft:smite", 3);
        anvil("anvil_combines", "firstmark:set_weapon", "minecraft:sharpness", 3, "firstmark:set_weapon", "minecraft:knockback", 1);
    }

    /** Both slots of an anvil filled, each with one enchantment at its highest level. */
    private static void anvil(String name, String one, String with, int level, String two, String and, int step) {
        Scenes.add(name, mc -> {
            mc.options.guiScale().set(mc.getWindow().getHeight() / 240);
            mc.resizeDisplay();
            for (String c : new String[]{"gamemode survival", "experience set @s 40 levels", "clear @s"}) Scenes.command(mc, c);
            mc.execute(() -> mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                p.openMenu(new SimpleMenuProvider((id, bag, who) -> new AnvilMenu(id, bag), Component.translatable("container.repair")));
                p.containerMenu.getSlot(0).set(filled(p.registryAccess(), one, with, level));
                p.containerMenu.getSlot(1).set(filled(p.registryAccess(), two, and, step));
            }));
        }, 40);
    }

    private static ItemStack filled(HolderLookup.Provider access, String item, String with, int level) {
        var on = with.isEmpty() ? null : access.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.parse(with)));
        if (item.equals("book")) return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(on, on.value().getMaxLevel()));
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)));
        if (item.startsWith("firstmark")) s.set(CombatSystem.LEVEL, level);
        if (on != null) s.enchant(on, on.value().getMaxLevel());
        return s;
    }

    /** The menu at a table with 15 bookshelves. Size: how many pixels of the menu fit into the height of the window, 240 is the least Minecraft allows. */
    private static void scene(String name, int size, int levels, boolean item, Consumer<EnchantScreen> then) {
        Scenes.add(name, mc -> {
            mc.options.guiScale().set(mc.getWindow().getHeight() / size);
            mc.resizeDisplay();
            for (String c : new String[]{"gamemode survival", "experience set @s 0 points", "experience set @s " + levels + " levels", "clear @s", "fill ~1 ~ ~-2 ~5 ~1 ~2 bookshelf", "fill ~2 ~ ~-1 ~4 ~1 ~1 air", "setblock ~1 ~1 ~ air", "setblock ~3 ~ ~ enchanting_table"}) Scenes.command(mc, c);
            for (String i : new String[]{"bow", "diamond_chestplate", "diamond_pickaxe", "fishing_rod", "shield"}) Scenes.command(mc, "give @s minecraft:" + i);
            mc.execute(() -> mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                p.openMenu(dev.worldkeepers.enchanting.Enchanting.menu(p.level(), p.blockPosition().east(3)));
                if (item) p.containerMenu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
            }));
            if (then != null) CompletableFuture.delayedExecutor(2, TimeUnit.SECONDS).execute(() -> mc.execute(() -> {
                if (mc.screen instanceof EnchantScreen s) then.accept(s);
            }));
        }, 70);
    }
}
