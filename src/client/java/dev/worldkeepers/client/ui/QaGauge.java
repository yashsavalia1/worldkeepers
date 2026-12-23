package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.world.WorldSystem;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** Lives a short while under the rule of a world and writes down what its gauge does. */
public final class QaGauge {
    private static String name;
    private static int t;
    private static final StringBuilder LINE = new StringBuilder();

    private QaGauge() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (name == null || mc.player == null) return;
            if (++t % 40 == 0) LINE.append(' ').append(Math.round(ClientFx.gauge)).append(ClientFx.gaugeNote.isEmpty() ? "" : "(" + ClientFx.gaugeNote + ")");
            boolean walk = (name.equals("last_migration") || name.equals("buried_sun")) && t > 120 && t < 420;
            mc.options.keyUp.setDown(walk);
            mc.options.keySprint.setDown(walk);
            if (t == 640) System.out.println("QA gauge " + name + ":" + LINE + " | health " + mc.player.getHealth());
        });
        add("buried_sun", p -> {}, p -> {});
        add("last_migration", p -> {}, p -> {});
        add("sleeping_kingdom", p -> {
            ItemStack lantern = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("sleeping_kingdom:dream_lantern")));
            p.setItemInHand(InteractionHand.MAIN_HAND, lantern);
            p.gameMode.useItem(p, p.serverLevel(), lantern, InteractionHand.MAIN_HAND);
        }, p -> {});
        add("false_heaven", p -> p.hurt(p.damageSources().generic(), 9), p -> {});
        add("bone_orchard", p -> {}, p -> {});
        add("empty_throne", p -> {}, p -> {});
    }

    private static void add(String ns, Consumer<ServerPlayer> early, Consumer<ServerPlayer> late) {
        Scenes.add("gauge_" + ns, mc -> {
            LINE.setLength(0);
            t = 0;
            name = ns;
            QaSun.server(mc, p -> {
                p.setGameMode(GameType.SURVIVAL);
                p.setHealth(p.getMaxHealth());
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 2000));
                WorldSystem.warp(p, ns);
                dev.worldkeepers.core.Sched.in(100, () -> early.accept(p));
                dev.worldkeepers.core.Sched.in(330, () -> late.accept(p));
            });
            mc.options.hideGui = false;
        }, 660);
    }
}
