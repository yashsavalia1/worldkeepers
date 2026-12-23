package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.story.Votes;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The first hour, played in a real world: {@code check shots hour_...  real}. Every step prints one line "HOUR": what the key
 * "What now?" says at that moment. Whoever reads the lines from top to bottom reads what a new player is told.
 */
final class HourScenes {
    private static final int STEPS = 40, PACE = 24;
    private static int walking, pause;

    private HourScenes() {}

    private static String saw = "";

    /** One line whenever something else is written large, with the time: the order of an arrival can be read without pictures. */
    private static void see(Minecraft mc) {
        if (mc.level == null) return;
        String now = UiClient.here() + ": " + (Hud.view() ? "view" : Hud.showing != null && Hud.titled > 0 ? "BOTH AT ONCE" : Hud.showing != null ? "name " + Content.str(Hud.showing, "name", "") : Hud.titled > 0 ? "title " + Hud.said : Hud.arriving() ? "nothing" : "quest" + (UiClient.toasts > 0 ? " and note" : ""));
        if (!now.equals(saw)) System.out.println("HARNESS SEES " + mc.level.getGameTime() + " " + (saw = now));
    }

    /** A scene that takes its own pictures, name_1 and on, at these ticks. Others may stand between two scenes, but not in here. */
    private static void series(String name, Consumer<Minecraft> setup, int... at) {
        Scenes.add(name, mc -> {
            setup.accept(mc);
            SNAPS.clear();
            for (int i = 0; i < at.length; i++) SNAPS.put(at[i], name + "_" + (i + 1));
            age = 0;
        }, at[at.length - 1] + 20);
    }

    private static final Map<Integer, String> SNAPS = new HashMap<>();
    private static int age;

    static void init() {
        if (System.getProperty("harness.out") != null) ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            see(mc);
            String snap = SNAPS.remove(++age);
            if (snap != null) Screenshot.grab(new File(System.getProperty("harness.out")), snap + ".png", mc.getMainRenderTarget(), c -> {});
            if (walking <= 0 || mc.level == null || ++pause < PACE) return;
            pause = 0;
            walking--;
            step(mc);
        });
        // All steps in one scene: it walks from goal to goal, so the distances are those of a player.
        Scenes.add("hour_walk", mc -> walking = STEPS, STEPS * PACE + 60);
        for (String stop : new String[]{"firstmark:bram", "firstmark:crane", "firstmark:turnaround", "workshop:spare"}) Scenes.add("hour_at_" + stop.substring(stop.indexOf(':') + 1), mc -> {
            Next.asked = 0;
            server(mc, p -> stand(p, stop));
        }, 120);
        // The name of an old place waits when the player leaves: it must never be seen again.
        series("come", mc -> {
            Next.asked = 0;
            Hud.area(JsonParser.parseString("{name:'An Old Place',line:'This must not be seen'}").getAsJsonObject());
            mc.setScreen(null);
            server(mc, p -> {
                WorldSystem.warp(p, "borrowed_moon");
                Sched.in(3, () -> Fx.title(p, Component.literal("Something Else"), Component.literal("It comes after the name of the world."), 6, 70, 16));
            });
        }, 20, 80, 140, 200);
        // A new thing and a new place almost at once, in both orders.
        for (boolean thing : new boolean[]{true, false}) series(thing ? "both_thing" : "both_place", mc -> {
            mc.setScreen(null);
            Hud.reset();
            Runnable place = () -> Hud.area(JsonParser.parseString("{name:'The Long Table',line:'Now on your map'}").getAsJsonObject());
            if (!thing) place.run();
            server(mc, p -> {
                Sched.in(thing ? 1 : 12, () -> Fx.title(p, Component.literal("Hook on a Line"), Component.literal("It holds on to walls, trees and people you do not like."), 6, 70, 16));
                if (thing) Sched.in(12, () -> mc.execute(place));
            });
        }, 40, 80, 130, 180);
        // Every page that others open, at the size of a fresh Minecraft window: 427 x 240 units.
        for (String page : new String[]{"shop", "talk", "vote", "forge", "fair_ducks", "fair_bell", "fair_pots", "fair_hats", "trades_smith", "trades_page_trade_smith", "trades_page_trade_finder", "trades_page_rod", "trades_page_water_bone_orchard", "skill_tree", "class_choice"}) Scenes.add("small_" + page, mc -> {
            dev.worldkeepers.client.title.TitleScenes.scale(mc, 3);
            Scenes.Scene scene = Scenes.ALL.get(page);
            if (scene == null) System.out.println("HARNESS ERROR no scene " + page);
            else scene.setup().accept(mc);
        }, 200);
        size("size_1080_auto", 1920, 1080, 0);
        size("size_1080_gui2", 1920, 1080, 2);
        size("size_1440_auto", 2560, 1440, 0);
        size("size_1440_gui2", 2560, 1440, 2);
    }

    private static void size(String name, int w, int h, int gui) {
        Scenes.add(name, mc -> {
            int dots = Math.max(1, mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getScreenWidth()));
            mc.getWindow().setWindowed(w / dots, h / dots);
            mc.options.guiScale().set(gui);
            mc.resizeDisplay();
            Next.asked = 0;
            Hints.show("[%now] What now? Shows the next step and lights the way.");
        }, 40);
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    /** Writes down what the player is told, then does it. */
    private static void step(Minecraft mc) {
        mc.setScreen(null);
        JsonObject q = UiClient.tracked();
        String told = q == null ? "NOTHING IS TRACKED" : String.join(" + ", Next.lines(q)) + " | " + Next.where(mc, UiClient.questTarget(q));
        UiClient.Target goal = q == null ? null : UiClient.questTarget(q);
        System.out.println("HARNESS HOUR in " + UiClient.here() + " | walk " + (goal == null || !goal.ns().equals(UiClient.here()) ? "-" : String.valueOf(Math.round(goal.distance(mc)))) + " | " + (q == null ? "-" : Content.str(q, "id", "")) + " | " + told + " | light " + (Next.walk() == null ? "NO" : "yes"));
        if (q == null) return;
        if (goal != null && goal.ns().equals(UiClient.here())) server(mc, p -> p.teleportTo(p.serverLevel(), goal.x() + .5, goal.y() + 1, goal.z() + .5, p.getYRot(), 0));
        String quest = Content.str(q, "id", "");
        if (quest.equals("lead")) {
            String giver = Content.str(UiClient.openSteps(q).getFirst(), "pin", "");
            server(mc, p -> Hooks.signal(p, "talk:" + giver));
            return;
        }
        for (JsonObject open : UiClient.openSteps(q)) {
            String id = Content.str(open, "id", "");
            JsonObject step = Content.objects(Content.get("quests", quest), "steps").stream().filter(s -> Content.str(s, "id", "").equals(id)).findFirst().orElse(null);
            if (step != null) server(mc, p -> fulfil(p, quest + "/" + id, Content.str(step, "goal", "")));
        }
    }

    /** Five steps in front of a place or a person, looking at them. */
    private static void stand(ServerPlayer p, String id) {
        String ns = id.substring(0, id.indexOf(':'));
        var site = WorldSystem.site(p.server, id);
        var at = site != null ? site.center() : WorldSystem.find(p.server, id);
        if (at == null) {
            System.out.println("HARNESS ERROR nowhere: " + id);
            return;
        }
        p.teleportTo(dev.worldkeepers.Worldkeepers.level(p.server, ns), at.getX() + .5, at.getY() + 1, at.getZ() + 5.5, 180, 5);
    }

    private static void fulfil(ServerPlayer p, String step, String goal) {
        // Three steps are the way into the next world.
        String to = switch (step) {
            case "firstmark:second_map/inside" -> "museum";
            case "museum:mind_the_rope/door" -> "workshop";
            case "workshop:first_heat/settle" -> "bone_orchard";
            default -> "";
        };
        int star = goal.indexOf('*'), n = star < 0 ? 1 : Integer.parseInt(goal.substring(star + 1));
        String what = star < 0 ? goal : goal.substring(0, star), rest = what.substring(what.indexOf(':') + 1);
        if (what.startsWith("signal:")) Hooks.signal(p, rest, n);
        else if (what.startsWith("fact:")) Facts.set(p.server, rest.substring(0, rest.indexOf('=')), rest.substring(rest.indexOf('=') + 1));
        else if (what.startsWith("have:")) p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), "give @s " + rest + " " + n);
        else if (what.startsWith("vote:")) {
            Votes.open(p, rest, List.of(p));
            Votes.pick(p, "keep");
        }
        else Hooks.signal(p, what, n);
        if (!to.isEmpty()) WorldSystem.warp(p, to);
    }
}
