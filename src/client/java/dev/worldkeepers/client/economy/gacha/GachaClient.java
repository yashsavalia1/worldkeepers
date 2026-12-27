package dev.worldkeepers.client.economy.gacha;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.economy.gacha.GachaNet;
import dev.worldkeepers.economy.gacha.Reveal;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class GachaClient {
    /** For pictures: the tent stands around this block of the machine. */
    private static BlockPos tent;

    private GachaClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(GachaNet.Show.TYPE, (m, ctx) -> GachaScreen.start(m));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx -> {
            if (Minecraft.getInstance().screen instanceof GachaScreen s) s.world(ctx);
        });
        if (System.getProperty("harness.out") != null) scenes();
    }

    private static void scenes() {
        Scenes.add("gacha_tent", GachaClient::build, 60);
        for (int b = 0; b < 4; b++) {
            int n = b;
            Scenes.add("gacha_menu" + b, mc -> mc.setScreen(GachaScreen.menu(show(n), n)), 5);
        }
        // Single ones by light, ten, and the same in the picture of the menu.
        int[][] single = {{14, 22, 30, 36, 45, 50, 56, 64}, {30, 45, 52, 62}, {30, 46, 55, 60, 63, 75}, {30, 47, 58, 66, 69, 74, 88}, {3, 9, 15, 22, 27, 32, 41, 46, 54, 64, 73, 79, 81, 84, 90, 96, 99, 102, 114}};
        for (int l = 0; l < 5; l++) for (int t : single[l]) {
            GachaNet.Show m = show(4, l);
            moment("gacha_one" + l, m, t, false);
        }
        GachaNet.Show ten = show(4, 0, 0, 0, 1, 0, 1, 2, 2, 3, 4);
        List<Integer> lights = ten.capsules().stream().map(GachaNet.Capsule::light).toList();
        int s = Reveal.shows(lights, 9), b = Reveal.bangs(lights, 9);
        for (int t : new int[]{20, 34, 40, 50, 62, 76, Reveal.bangs(lights, 6) + 4, Reveal.bangs(lights, 8) + 5, s - 5, s + 8, b - 8, b + 2, b + 8, b + 30, b + 60}) moment("gacha_ten", ten, t, false);
        // A real pull through the server, to the end and back, and one that is broken off.
        Scenes.add("gacha_live_0", mc -> server(mc, p -> {
            mc.execute(() -> mc.setScreen(null));
            dev.worldkeepers.economy.Marks.give(p, 100000);
            dev.worldkeepers.economy.gacha.Gacha.open(p, tent);
        }), 20);
        Scenes.add("gacha_live_1", mc -> ((GachaScreen) mc.screen).send(1), 45);
        Scenes.add("gacha_live_2", GachaClient::state, 100);
        Scenes.add("gacha_live_3", mc -> {
            ((GachaScreen) mc.screen).press();
            state(mc);
        }, 10);
        Scenes.add("gacha_live_4", mc -> ((GachaScreen) mc.screen).send(10), 60);
        Scenes.add("gacha_live_5", mc -> {
            state(mc);
            Scenes.command(mc, "tp @s ~ ~ ~4");
        }, 20);
        Scenes.add("gacha_live_6", GachaClient::state, 5);
        for (int t : new int[]{58, 75, 81, 100}) Scenes.add("gacha_calm_" + String.format("%03d", t), mc -> {
            boolean was = dev.worldkeepers.client.ui.UiOptions.now.calm;
            dev.worldkeepers.client.ui.UiOptions.now.calm = true;
            Scenes.ALL.get("gacha_one4_" + String.format("%03d", 81)).setup().accept(mc);
            ((GachaScreen) mc.screen).to(t);
            dev.worldkeepers.client.ui.UiOptions.now.calm = was;
        }, 4);
        for (int t : new int[]{20, 41, 72, 85, 100}) moment("gacha_picture", show(4, 4), t, true);
    }

    private static void server(Minecraft mc, java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> run) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void state(Minecraft mc) {
        System.out.println("HARNESS GACHA screen " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()) + ", own eyes " + (mc.getCameraEntity() == mc.player) + ", hidden hud " + mc.options.hideGui);
    }

    private static void moment(String name, GachaNet.Show m, int t, boolean picture) {
        Scenes.add(name + "_" + String.format("%03d", t), mc -> {
            var c = new GachaNet.Show(new GachaNet.Head("firstmark", tent == null ? mc.player.blockPosition() : tent, 570, 3), m.banners(), m.capsules());
            mc.setScreen(null);
            mc.setScreen(GachaScreen.at(c, t, picture));
        }, 4);
    }

    private static void build(Minecraft mc) {
        server(mc, p -> {
            dev.worldkeepers.core.Keeper.of(p).tag().putString("class", "swordsman");
            dev.worldkeepers.core.Keeper.of(p).sync();
        });
        BlockPos p = mc.player.blockPosition();
        int x0 = p.getX() - 3, y0 = p.getY() - 1, z0 = p.getZ() - 5;
        tent = new BlockPos(x0 + 3, y0 + 1, z0 + 1);
        java.util.function.BiConsumer<int[], String> set = (at, what) -> Scenes.command(mc, "setblock " + (x0 + at[0]) + " " + (y0 + at[1]) + " " + (z0 + at[2]) + " " + what);
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) set.accept(new int[]{x, 0, z}, (x + z) % 2 != 0 ? "smooth_quartz" : "green_concrete");
        java.util.function.IntFunction<String> stripe = k -> k % 2 != 0 ? "red_wool" : "white_wool";
        for (int k = 0; k < 7; k++) for (int y = 1; y < 4; y++) {
            set.accept(new int[]{k, y, 0}, stripe.apply(k));
            if (k > 0) for (int x : new int[]{0, 6}) set.accept(new int[]{x, y, k}, k == 6 ? "stripped_birch_log" : stripe.apply(k));
        }
        for (int r = 3; r >= 0; r--) for (int x = 3 - r; x < 4 + r; x++) for (int z = 3 - r; z < 4 + r; z++) if (Math.max(Math.abs(x - 3), Math.abs(z - 3)) == r) set.accept(new int[]{x, 7 - r, z}, stripe.apply(Math.abs(z - 3) == r ? x : z));
        for (int x = 2; x < 5; x++) {
            set.accept(new int[]{x, 1, 1}, "worldkeepers:capsule_" + (x == 3 ? "machine" : "side") + "[facing=south]");
            for (int y = 2; y < 4; y++) set.accept(new int[]{x, y, 1}, "worldkeepers:capsule_glass[facing=south]");
            set.accept(new int[]{x, 4, 1}, x == 3 ? "red_concrete" : "red_nether_brick_stairs[facing=" + (x == 2 ? "east" : "west") + "]");
            for (int z = 3; z < 6; z++) set.accept(new int[]{x, 1, z}, "green_carpet");
        }
        for (int x : new int[]{1, 5}) set.accept(new int[]{x, 4, 5}, "lantern[hanging=true]");
        Scenes.command(mc, "tp @s " + (x0 + 3.5) + " " + (y0 + 1.07) + " " + (z0 + 5.5) + " 180 5");
    }

    private static ItemStack stack(String id, int n) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), n);
    }

    private static GachaNet.Show show(int banner, int... lights) {
        List<GachaNet.Big> gear = List.of(new GachaNet.Big("b", "The whole Steel armor", 3, pieces()), new GachaNet.Big("c", "", 3, List.of(stack("firstmark:set_sword", 1))));
        List<GachaNet.Big> weapons = new ArrayList<>();
        for (Extras.Extra x : Extras.ALL.values()) if (x.clazz().equalsIgnoreCase("swordsman")) weapons.add(new GachaNet.Big(x.id(), "", x.rank() + 1, List.of(stack(x.id(), 1))));
        weapons.sort(java.util.Comparator.comparingInt(w -> -w.rarity()));
        List<GachaNet.Banner> banners = List.of(new GachaNet.Banner(List.of(0, 0, 7, 33), false, "crate", List.of(new GachaNet.Big("crate", "A big crate", 3, List.of(stack("minecraft:iron_ingot", 21))))),
                new GachaNet.Banner(List.of(0, 0, 7, 33), false, "k", List.of(new GachaNet.Big("k", "Extra Hearts 3", 3, List.of(stack("minecraft:enchanted_book", 1))), new GachaNet.Big("l", "Timber", 3, List.of(stack("minecraft:enchanted_book", 1))))),
                new GachaNet.Banner(List.of(0, 0, 7, 33), true, "b", gear), new GachaNet.Banner(List.of(0, 12, 31, 0), false, weapons.getFirst().key(), weapons));
        List<GachaNet.Capsule> out = new ArrayList<>();
        String[] plain = {"minecraft:raw_iron", "minecraft:experience_bottle", "firstmark:old_gears", "minecraft:wheat"};
        for (int i = 0; i < lights.length; i++) {
            int l = lights[i], row = Math.max(0, l - 1);
            ItemStack s = l == 0 ? stack(plain[i % 4], 8) : l == 1 ? stack("minecraft:enchanted_book", 1) : weapons.stream().filter(w -> w.rarity() == row).toList().get(i % 2).items().getFirst();
            out.add(new GachaNet.Capsule(row, l, "", List.of(s)));
        }
        return new GachaNet.Show(new GachaNet.Head("firstmark", BlockPos.ZERO, 570, banner == 3 ? 3 : 0), banners, out);
    }

    private static List<ItemStack> pieces() {
        return List.of(stack("minecraft:iron_chestplate", 1), stack("minecraft:iron_helmet", 1), stack("minecraft:iron_leggings", 1), stack("minecraft:iron_boots", 1));
    }
}
