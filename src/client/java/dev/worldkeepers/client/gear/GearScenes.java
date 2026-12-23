package dev.worldkeepers.client.gear;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.gear.GearSystem;
import dev.worldkeepers.gear.ToolItem;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.function.Consumer;

/** Pictures of tools and jewellery, for `check shots`. */
final class GearScenes {
    private GearScenes() {}

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        mc.setScreen(null);
        mc.getSingleplayerServer().execute(() -> run.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.contains(":") ? id : "toolbox:" + id)));
    }

    private static ItemStack tool(String id, int tier) {
        ItemStack s = stack(id);
        s.set(CombatSystem.TIER, tier);
        return s;
    }

    private static void wear(ServerPlayer p, String... ids) {
        for (int i = 0; i < 7; i++) CombatSystem.accessories(p).setItem(i, ItemStack.EMPTY);
        for (String id : ids) {
            p.getInventory().setItem(30, stack(id));
            CombatSystem.equip(p, 30, -1);
        }
    }

    /** A stone wall with some ore in front of the player, on a clean floor. */
    private static BlockPos wall(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        // Far from every town: inside one, tools take a single block at a time.
        BlockPos at = new BlockPos(5000, 120, 5000);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-12, 0, -10), at.offset(12, 12, 14))) p.level().setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-12, -1, -10), at.offset(12, -1, 14))) p.level().setBlock(b, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, 0, 4), at.offset(9, 9, 12))) p.level().setBlock(b, (Math.floorMod(b.asLong() * 31, 97) == 0 ? Blocks.IRON_ORE : Math.floorMod(b.asLong() * 17, 211) == 0 ? Blocks.DIAMOND_ORE : Blocks.STONE).defaultBlockState(), 2);
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + 1.4, 0, 4);
        return at;
    }

    private static void hold(ServerPlayer p, ItemStack s) {
        p.getInventory().setItem(p.getInventory().selected, s);
    }

    private static void mine(Minecraft mc, boolean on) {
        mc.options.keyAttack.setDown(on);
    }

    /** As large as it fits. */
    private static void inventory(String name, Consumer<ServerPlayer> dress) {
        Scenes.add(name, mc -> {
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.guiScale().set(Math.max(1, mc.getWindow().getHeight() / 200));
            mc.resizeDisplay();
            server(mc, p -> {
                p.getInventory().clearContent();
                dress.accept(p);
            });
            mc.tell(() -> mc.setScreen(new InventoryScreen(mc.player)));
        }, 40);
    }

    static void init() {
        for (boolean front : new boolean[]{true, false}) Scenes.add(front ? "gear_worn" : "gear_worn_back", mc -> {
            mc.options.fov().set(30);
            mc.options.hideGui = true;
            server(mc, p -> {
                BlockPos at = wall(p);
                wear(p, "moonfall", "glass_ring", "cinder_ring", "lantern_belt", "rubber_duck", "snail_house", "paper_crown");
                p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() - 3, front ? 180 : 0, 10);
            });
            mc.options.setCameraType(front ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
        }, 70);
        inventory("gear_slots", p -> {
            wear(p, "echo_locket", "tack_ring", "root_ring", "tool_belt", "good_stone", "loose_spring", "tiny_trumpet");
            int i = 0;
            for (ToolItem t : ToolItem.ALL.values()) if (i < 9 && t.kind == ToolItem.Kind.PICKAXE) p.getInventory().setItem(i++, new ItemStack(t));
        });
        inventory("gear_slots_empty", GearScenes::wear);
        inventory("gear_tip_ring", p -> {
            wear(p, "tack_ring");
            ItemStack s = stack("glass_ring");
            s.set(GearSystem.LEVEL, 2);
            for (int i = 9; i < 36; i++) p.getInventory().setItem(i, s.copy());
        });
        inventory("gear_tip_tool", p -> {
            for (int i = 9; i < 36; i++) p.getInventory().setItem(i, tool("staple_iron_pickaxe", 3));
        });
        Scenes.add("gear_outline", mc -> {
            mc.setScreen(null);
            mc.options.fov().set(70);
            server(mc, p -> {
                wall(p);
                wear(p);
                hold(p, tool("tacksteel_pickaxe", 4));
            });
        }, 50);
        Scenes.add("gear_cracks", mc -> mine(mc, true), 9);
        Scenes.add("gear_treasure", mc -> {
            mine(mc, false);
            server(mc, p -> {
                wall(p);
                hold(p, tool("bell_metal_pickaxe", 4));
                Sched.in(30, () -> p.gameMode.useItem(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND));
            });
        }, 50);
        Scenes.add("gear_lift", mc -> {
            mc.options.fov().set(70);
            server(mc, p -> {
                wall(p);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool("staple_iron_pickaxe", 3));
                Sched.in(20, () -> p.gameMode.useItem(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND));
            });
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }, 60);
        Scenes.add("gear_clerks", mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(mc, p -> {
                BlockPos at = wall(p);
                p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() - 1.5, 0, 6);
                ItemStack s = tool("gilt_lead_pickaxe", 5);
                hold(p, s);
                Sched.in(15, () -> s.useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.offset(0, 1, 4).getCenter(), net.minecraft.core.Direction.NORTH, at.offset(0, 1, 4), false))));
            });
        }, 75);
        Scenes.add("gear_dream", mc -> {
            mc.options.fov().set(70);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server(mc, p -> {
                BlockPos at = wall(p);
                ItemStack s = tool("dreamweave_pickaxe", 2);
                hold(p, s);
                Sched.in(15, () -> s.useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.offset(0, 1, 4).getCenter(), net.minecraft.core.Direction.NORTH, at.offset(0, 1, 4), false))));
            });
        }, 45);
    }
}
