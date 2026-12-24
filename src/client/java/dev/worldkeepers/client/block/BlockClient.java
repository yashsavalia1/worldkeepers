package dev.worldkeepers.client.block;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.block.Note;
import dev.worldkeepers.block.WkItem;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;

import java.util.function.Predicate;

public final class BlockClient {
    private BlockClient() {}

    public static void init() {
        BlockSystem.DEFS.forEach((block, def) -> {
            RenderType layer = switch (Content.str(def, "layer", "solid")) {
                case "cutout" -> block instanceof LeavesBlock ? RenderType.cutoutMipped() : RenderType.cutout();
                case "translucent" -> RenderType.translucent();
                default -> null;
            };
            if (layer != null) BlockRenderLayerMap.INSTANCE.putBlock(block, layer);
        });
        BlockSystem.LIQUIDS.forEach((l, colour) -> {
            FluidRenderHandlerRegistry.INSTANCE.register(l.getSource(), l.getFlowing(), SimpleFluidRenderHandler.coloredWater(colour));
            BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), l.getSource(), l.getFlowing());
        });
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            String note = Design.note(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            if (!note.isEmpty()) lines.addAll(1, WkItem.wrap(note));
        });
        ClientPlayNetworking.registerGlobalReceiver(Note.TYPE, (note, ctx) -> ctx.client().setScreen(new Sheet(note)));
        Scenes.add("note", mc -> mc.setScreen(new Sheet(new Note("Letter from the stoke house", "The west line has been cold for nine days. We burn what is left of the pews and the children sleep three to a coat. If you can read this, the door wasn't locked, and you are already kinder than the last one who came."))), 10);
        // Everything the plan has brought: portal parts, ores, crops, liquids.
        Scenes.add("blocks_plan", mc -> shelf(mc, b -> b instanceof LiquidBlock && !BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("minecraft") && Content.namespaces().contains(BuiltInRegistries.BLOCK.getKey(b).getNamespace())
                || BlockSystem.DEFS.containsKey(b) && (b instanceof CropBlock || BlockSystem.DEFS.get(b).has("lore") || !Content.list(BlockSystem.DEFS.get(b), "ore").isEmpty())), 160);
        for (String ns : Content.namespaces()) {
            Scenes.add("blocks_" + ns, mc -> shelf(mc, b -> BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals(ns) && BlockSystem.DEFS.containsKey(b)), 60);
            Scenes.add("tab_" + ns, mc -> tab(mc, ns), 10);
        }
    }

    /** Blocks on steps in front of the player. */
    private static void shelf(Minecraft mc, Predicate<Block> which) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayers().getFirst();
            var level = player.serverLevel();
            BlockPos at = player.blockPosition().offset(-13, 0, 6);
            int i = 0;
            for (Block block : BuiltInRegistries.BLOCK) {
                if (!which.test(block)) continue;
                int row = i / 14;
                BlockPos pos = at.offset(i % 14 * 2, row * 2, row * 2);
                level.setBlock(pos.below(), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                if (block instanceof LadderBlock) level.setBlock(pos.south(), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
                var state = block instanceof CropBlock crop ? crop.getStateForAge(crop.getMaxAge()) : block.defaultBlockState();
                level.setBlock(pos, state, 3);
                if (block instanceof DoublePlantBlock) DoublePlantBlock.placeAt(level, state, pos, 3);
                if (block instanceof DoorBlock) level.setBlock(pos.above(), state.setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
                i++;
            }
            player.teleportTo(level, at.getX() + 13.5, at.getY() + 5, at.getZ() - 9.5, 0, 14);
        });
    }

    private static void tab(Minecraft mc, String ns) {
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(ResourceLocation.fromNamespaceAndPath(ns, "all"));
        var screen = new CreativeModeInventoryScreen(mc.player, mc.level.enabledFeatures(), true);
        mc.setScreen(screen);
        screen.switchToPage(screen.getPage(tab));
        screen.setSelectedItemGroup(tab);
    }

    private static final class Sheet extends Screen {
        private static final int W = 250;
        private final Note note;
        private int h;

        Sheet(Note note) {
            super(Component.literal(note.title()));
            this.note = note;
        }

        @Override
        protected void init() {
            h = font.split(Component.literal(note.text()), W - 32).size() * 10 + (note.title().isEmpty() ? 58 : 76);
            addRenderableWidget(Paper.button("Put away", width / 2 - 40, height / 2 + h / 2 - 28, 80, 18, this::onClose));
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
            super.renderBackground(g, mx, my, partial);
            int x = (width - W) / 2, y = (height - h) / 2;
            Paper.panel(g, x, y, W, h);
            if (!note.title().isEmpty()) {
                Paper.title(g, note.title(), width / 2, y + 14);
                y += 18;
            }
            Paper.text(g, note.text(), x + 16, y + 16, W - 32, Paper.INK);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
