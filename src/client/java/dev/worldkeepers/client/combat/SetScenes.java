package dev.worldkeepers.client.combat;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/** `check shots sets_proof`: what the sets do in the player's own game, with the real keys. It writes lines that begin with SETS. */
final class SetScenes {
    private static final Map<Integer, Consumer<Minecraft>> STEPS = new TreeMap<>();
    private static int now = -1;
    private static Vec3 from = Vec3.ZERO;
    private static double top;

    private SetScenes() {}

    static void init() {
        Scenes.add("sets_proof", mc -> now = 0, 700);
        if (System.getProperty("harness.out") == null) return;
        script();
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (now < 0 || mc.player == null) return;
            top = Math.max(top, mc.player.getY() - from.y);
            var step = STEPS.get(now++);
            if (step != null) step.accept(mc);
        });
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        var s = mc.getSingleplayerServer();
        s.execute(() -> run.accept(s.getPlayerList().getPlayers().getFirst()));
    }

    /** Four pieces of a set at this level, or nothing for "". */
    private static void wear(Minecraft mc, String ns, int level) {
        server(mc, p -> {
            String[] parts = {"helmet", "chest", "legs", "boots"};
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            if (!ns.isEmpty()) Keeper.of(p).sub("sets").putInt(ns + ":armor", level);
            for (int i = 0; i < 4; i++) p.setItemSlot(slots[i], ns.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(ns + ":set_" + parts[i]))));
        });
    }

    private static void start(Minecraft mc) {
        from = mc.player.position();
        top = 0;
    }

    private static void say(Minecraft mc, String what) {
        Vec3 way = mc.player.position().subtract(from);
        System.out.printf(java.util.Locale.ROOT, "SETS %s: %.2f high, %.2f far%n", what, top, way.horizontalDistance());
    }

    /** One jump, and the key again six ticks later. */
    private static void jumps(int at, String what) {
        STEPS.put(at, mc -> {
            start(mc);
            mc.options.keyJump.setDown(true);
        });
        STEPS.put(at + 3, mc -> mc.options.keyJump.setDown(false));
        STEPS.put(at + 7, mc -> mc.options.keyJump.setDown(true));
        STEPS.put(at + 10, mc -> mc.options.keyJump.setDown(false));
        STEPS.put(at + 40, mc -> say(mc, what));
    }

    /** Straight up, and only in the air forward. */
    private static void steers(int at, String what) {
        STEPS.put(at, mc -> {
            start(mc);
            mc.options.keyJump.setDown(true);
        });
        STEPS.put(at + 2, mc -> {
            mc.options.keyJump.setDown(false);
            mc.options.keyUp.setDown(true);
        });
        STEPS.put(at + 11, mc -> {
            mc.options.keyUp.setDown(false);
            say(mc, what);
        });
    }

    private static void climbs(int at, String what) {
        STEPS.put(at, mc -> {
            start(mc);
            mc.options.keyUp.setDown(true);
        });
        STEPS.put(at + 45, mc -> {
            say(mc, what);
            mc.options.keyUp.setDown(false);
        });
    }

    private static void weapon(Minecraft mc, int level) {
        server(mc, p -> {
            Keeper.of(p).sub("sets").putInt("firstmark:weapon", level);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:set_weapon"))));
        });
    }

    private static void light(Minecraft mc, String what) {
        System.out.println("SETS light " + what + ": " + mc.level.getBrightness(LightLayer.BLOCK, mc.player.blockPosition()));
    }

    private static void script() {
        STEPS.put(0, mc -> {
            mc.setScreen(null);
            Scenes.command(mc, "gamemode survival @s");
            Scenes.command(mc, "clear @s");
            Scenes.command(mc, "time set 18000");
            Scenes.command(mc, "tp @s 3000.5 -60 3000.5 0 0");
        });
        jumps(80, "jump twice without a set");
        STEPS.put(125, mc -> wear(mc, "workshop", 1));
        jumps(145, "jump twice with Spring armor");
        STEPS.put(190, mc -> wear(mc, "", 0));
        steers(205, "steer without a set");
        STEPS.put(225, mc -> wear(mc, "borrowed_moon", 3));
        steers(250, "steer with Moon armor 3");
        STEPS.put(275, mc -> {
            wear(mc, "", 0);
            server(mc, p -> {
                for (BlockPos b : BlockPos.betweenClosed(2996, -60, 3006, 3005, -50, 3006)) p.serverLevel().setBlockAndUpdate(b, net.minecraft.world.level.block.Blocks.BONE_BLOCK.defaultBlockState());
            });
            Scenes.command(mc, "tp @s 3000.5 -60 3005.5 0 0");
        });
        climbs(300, "climb bones without a set");
        STEPS.put(350, mc -> wear(mc, "bone_orchard", 2));
        climbs(375, "climb bones with Bone armor 2");
        STEPS.put(425, mc -> {
            wear(mc, "", 0);
            Scenes.command(mc, "tp @s 3000.5 -60 2990.5 180 10");
            weapon(mc, 2);
        });
        STEPS.put(480, mc -> {
            light(mc, "with a Steel weapon at level 2");
            weapon(mc, 3);
        });
        STEPS.put(530, mc -> light(mc, "with a Steel weapon at level 3"));
    }
}
