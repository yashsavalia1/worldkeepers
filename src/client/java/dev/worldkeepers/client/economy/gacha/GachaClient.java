package dev.worldkeepers.client.economy.gacha;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.economy.gacha.GachaNet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class GachaClient {
    private GachaClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(GachaNet.Show.TYPE, (m, ctx) -> show(ctx.client(), m));
        if (System.getProperty("harness.out") == null) return;
        Scenes.add("gacha_machine", mc -> {
            for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) Scenes.command(mc, "setblock ~" + (x) + " ~" + y + " ~4 worldkeepers:capsule_" + (y > 0 ? "glass" : x == 0 ? "machine" : "side") + "[facing=north]");
            Scenes.command(mc, "summon minecraft:armor_stand ~3 ~ ~4");
            Scenes.command(mc, "tp @s ~ ~ ~ 0 5");
        }, 40);
        Scenes.add("gacha", mc -> show(mc, sample(0)), 10);
        Scenes.add("gacha_glow", mc -> show(mc, sample(1)), 32);
        Scenes.add("gacha_ten", mc -> show(mc, sample(10)), 260);
    }

    private static void show(Minecraft mc, GachaNet.Show m) {
        if (mc.screen instanceof GachaScreen s) s.take(m);
        else mc.setScreen(new GachaScreen(m));
    }

    private static GachaNet.Show sample(int n) {
        List<GachaNet.Big> big = List.of(new GachaNet.Big("a", "", List.of(new ItemStack(Items.DIAMOND_SWORD))), new GachaNet.Big("b", "The whole Steel armor", List.of(new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_BOOTS))));
        GachaNet.Banner b = new GachaNet.Banner(List.of(0, 0, 7, 33), true, "b", big);
        List<GachaNet.Capsule> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(n == 1 || i == 9 ? new GachaNet.Capsule(3, "The whole Steel armor", big.get(1).items()) : new GachaNet.Capsule(i / 4, "", List.of(new ItemStack(i % 2 == 0 ? Items.RAW_IRON : Items.EXPERIENCE_BOTTLE, 8 + i))));
        return new GachaNet.Show("firstmark", 570, List.of(b, b, b), out);
    }
}
