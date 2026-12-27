package dev.worldkeepers.client.combat;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.combat.Weapon;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;

import java.io.File;
import java.util.ArrayDeque;
import java.util.List;
import java.util.function.Consumer;

/** Pictures for ./check shots: every kind of weapon in both hands, at rest, in a blow and in use, beside Minecraft's own. */
public final class HandScenes {
    /** Does something, waits, takes a picture when it has a name. */
    public record Shot(Consumer<Minecraft> what, int ticks, String name) {}

    private static final ArrayDeque<Shot> LEFT = new ArrayDeque<>();
    private static int wait;

    private HandScenes() {}

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(HandScenes::tick);
        List<Shot> all = new java.util.ArrayList<>();
        all.add(new Shot(mc -> {
            window(mc, 480, 270, 1);
            Scenes.command(mc, "clear @s");
            Scenes.command(mc, "tp @s ~ ~ ~ 0 0");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }, 10, ""));
        for (String id : ("minecraft:iron_sword minecraft:iron_axe minecraft:trident firstmark:set_weapon firstmark:set_bow firstmark:set_staff firstmark:set_daggers firstmark:set_hammer firstmark:set_shield firstmark:set_catalyst "
                + "bone_orchard:set_greatsword bone_orchard:set_crossbow bone_orchard:set_spellbook bone_orchard:set_throwing bone_orchard:set_totem bone_orchard:set_spear bone_orchard:set_scythe bone_orchard:set_gauntlets bone_orchard:set_flail bone_orchard:set_cannon "
                + "minecraft:iron_pickaxe[worldkeepers:tool_steps=[\"firstmark:1\"]] minecraft:iron_axe[worldkeepers:tool_steps=[\"firstmark:1\"]] minecraft:iron_shovel[worldkeepers:tool_steps=[\"firstmark:1\"]] minecraft:iron_hoe[worldkeepers:tool_steps=[\"firstmark:1\"]] firstmark:wrong_turn firstmark:right_of_way sleeping_kingdom:champions_pillow workshop:oven_door night_shift:last_torch buried_sun:night_lantern").split(" ")) {
            String n = "hand_" + String.format("%02d", all.size() / 5) + "_" + id.replaceAll("^.*?:|\\[.*", "");
            all.add(new Shot(mc -> {
                mc.options.keyUse.setDown(false);
                mc.setScreen(null);
                Scenes.command(mc, "kill @e[type=!player]");
                Scenes.command(mc, "item replace entity @s weapon.mainhand with " + id);
                Scenes.command(mc, "item replace entity @s weapon.offhand with " + id);
            }, 18, n + "_a"));
            all.add(new Shot(mc -> {
                Scenes.command(mc, "item replace entity @s weapon.offhand with air");
                strike(mc, 0);
            }, 2, n + "_b"));
            all.add(new Shot(mc -> {}, 2, n + "_c"));
            all.add(new Shot(mc -> {}, 10, ""));
            all.add(new Shot(mc -> {
                if (!(mc.player.getMainHandItem().getItem() instanceof Weapon)) return;
                mc.options.keyUse.setDown(true);
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            }, 10, n + "_d"));
        }
        for (String id : "minecraft:iron_axe firstmark:set_weapon firstmark:set_hammer bone_orchard:set_scythe firstmark:wrong_turn firstmark:set_bow".split(" ")) all.add(new Shot(mc -> {
            mc.options.keyUse.setDown(false);
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            Scenes.command(mc, "kill @e[type=!player]");
            Scenes.command(mc, "item replace entity @s weapon.mainhand with " + id);
            Scenes.command(mc, "item replace entity @s weapon.offhand with " + id);
        }, 18, "third_" + id.substring(id.indexOf(':') + 1)));
        all.add(new Shot(mc -> {
            mc.options.keyUse.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            window(mc, 854, 480, 2);
        }, 5, ""));
        roll("hands", all);

        List<Shot> special = new java.util.ArrayList<>();
        special.add(all.getFirst());
        for (String id : List.of(
                "firstmark:landlords_keys", "events:tenth_sack", "firstmark:last_call", "firstmark:good_ladle",
                "museum:do_not_touch", "museum:one_valley", "night_shift:night_mop", "workshop:tagalong",
                "workshop:house_brush", "workshop:other_down", "workshop:glue_stick", "buried_sun:night_lantern",
                "buried_sun:kettle", "buried_sun:icicle_knives", "last_migration:follow_me", "last_migration:back_door",
                "events:the_last_peg", "sleeping_kingdom:lights_out", "bone_orchard:sows_hat", "bone_orchard:passing_bell",
                "bone_orchard:rib_bow", "borrowed_moon:pocket_moon", "night_shift:time_puncher", "seventh_expedition:twelfth_coat",
                "false_heaven:running_stitch", "false_heaven:four_all", "false_heaven:high_five", "empty_throne:best_umbrella")) {
            special.add(new Shot(mc -> Scenes.command(mc, "item replace entity @s weapon.mainhand with " + id), 12, "special_" + id.split(":")[1]));
        }
        special.add(all.getLast());
        roll("special_hands", special);
    }

    public static void roll(String name, List<Shot> shots) {
        Scenes.add(name, mc -> {
            LEFT.clear();
            LEFT.addAll(shots);
            wait = 0;
        }, shots.stream().mapToInt(s -> s.ticks + 1).sum() + 10);
    }

    public static void window(Minecraft mc, int w, int h, int gui) {
        mc.getWindow().setWindowed(w, h);
        mc.options.guiScale().set(gui);
        mc.resizeDisplay();
    }

    private static void strike(Minecraft mc, int step) {
        CombatClient.step = step;
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    private static void tick(Minecraft mc) {
        if (LEFT.isEmpty() || mc.player == null) return;
        Shot s = LEFT.peek();
        if (wait++ == 0) s.what.accept(mc);
        if (wait <= s.ticks) return;
        if (!s.name.isEmpty()) Screenshot.grab(new File(System.getProperty("harness.out", ".")), s.name + ".png", mc.getMainRenderTarget(), c -> {});
        LEFT.poll();
        wait = 0;
    }
}
