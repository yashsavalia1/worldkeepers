package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.title.TitleScenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.util.List;

/** Situations for ./check shots: the pages of the journal and what lies over the world. */
final class UiScenes {
    private UiScenes() {}

    /** Somebody in the middle of the first world, with half of what the next things need. */
    private static void sample(Minecraft mc, int wide, int gui) {
        boolean small = wide < 700;
        mc.getWindow().setWindowed(wide, small ? wide * 3 / 4 : wide * 9 / 16);
        mc.options.guiScale().set(gui);
        mc.resizeDisplay();
        int x = mc.player.getBlockX(), y = mc.player.getBlockY(), z = mc.player.getBlockZ();
        List<JsonObject> all = Content.objects(Content.file("firstmark"), "quests");
        JsonArray quests = new JsonArray();
        // Real quests of the plan: the first four done, the next one open, one offered.
        int n = 0;
        for (JsonObject def : all) {
            boolean main = Content.str(def, "cat", "").equals("main");
            if (main && ++n > 5 || !main && Content.str(def, "cat", "").equals("class")) continue;
            boolean done = main && n < 5, offer = !main;
            JsonObject q = new JsonObject();
            for (String k : List.of("id", "name", "cat", "why", "giver")) q.addProperty(k, Content.str(def, k, ""));
            q.addProperty("ns", "firstmark");
            q.addProperty("state", done ? "done" : "active");
            if (offer) q.addProperty("offer", true);
            JsonArray steps = new JsonArray();
            boolean first = true;
            for (JsonObject s : Content.objects(def, "steps")) {
                JsonObject t = new JsonObject();
                t.addProperty("id", Content.str(s, "id", ""));
                t.addProperty("text", offer ? "Right-click the person with the sign." : Content.str(s, "text", ""));
                t.addProperty("done", done);
                t.addProperty("open", !done && first);
                t.addProperty("need", 1);
                JsonArray items = new JsonArray();
                Content.strings(s, "want").stream().filter(want -> want.startsWith("got:")).forEach(want -> items.add(want.substring(4).split("[*|]")[0]));
                if (!done && !offer && !items.isEmpty()) t.add("items", items);
                if (first && !done) {
                    t.addProperty("pin", "firstmark:marta");
                    t.add("at", JsonParser.parseString("[" + (x - 90) + "," + y + "," + (z - 170) + "]"));
                }
                first = false;
                steps.add(t);
                if (offer) break;
            }
            q.add("steps", steps);
            quests.add(q);
            if (main && !done) StoryClient.state.addProperty("tracked", Content.str(def, "id", ""));
        }
        StoryClient.state.add("quests", quests);
        JsonObject map = JsonParser.parseString("""
                {save:'shots',maps:{firstmark:{name:'The Overworld',x:%d,z:%d,sites:[
                 {id:'firstmark:city',name:'Firstmark Town',icon:'city',hint:'',found:true,safe:true,x:%d,y:64,z:%d,bosses:[]}]}}}""".formatted(x + 10, z + 10, x + 40, z + 30)).getAsJsonObject();
        if (UiClient.map.has("save")) map.add("save", UiClient.map.get("save"));
        UiClient.receive("map", map);
        JsonObject world = new JsonObject();
        JsonArray places = new JsonArray();
        world.addProperty("ns", "firstmark");
        world.addProperty("map", true);
        int k = 0;
        for (JsonObject p : Content.objects(Design.world("firstmark"), "places")) {
            JsonObject o = p.deepCopy();
            o.addProperty("count", Content.str(p, "id", "").equals("fort") ? 2 : 0);
            o.addProperty("done", false);
            o.addProperty("x", x + 120 * (k % 3 - 1) + 40);
            o.addProperty("y", 64);
            o.addProperty("z", z + 90 * (k++ / 3 - 1));
            places.add(o);
        }
        world.add("places", places);
        UiClient.receive("world", world);
        CompoundTag worlds = new CompoundTag(), sets = new CompoundTag(), bosses = new CompoundTag(), tools = new CompoundTag(), extra = new CompoundTag();
        for (String ns : new String[]{"firstmark", "museum", "workshop"}) worlds.putBoolean(ns, true);
        sets.putInt("firstmark:weapon", 2);
        sets.putInt("firstmark:armor", 1);
        tools.putBoolean("firstmark:1", true);
        Bosses.of("firstmark/fort").mobs().forEach(m -> bosses.putInt(m, 2));
        extra.putInt("firstmark:exact_change", 1);
        Keeper.local.putString("class", "archer");
        Keeper.local.put("ui_worlds", worlds);
        Keeper.local.put("sets", sets);
        Keeper.local.put("bosses", bosses);
        Keeper.local.put("tools", tools);
        Keeper.local.put("relics", extra);
        for (String give : new String[]{"firstmark:firstmark_steel 5", "firstmark:old_gears 1", "firstmark:portal_stone 6", "firstmark:portal_lamp 1", "minecraft:cobblestone 12"}) Scenes.command(mc, "give @s " + give);
        UiClient.others = new JsonArray();
    }

    private static void turn(Minecraft mc, int x, int z) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(x - mc.player.getX()), z - mc.player.getZ()));
        Scenes.command(mc, "tp @s ~ ~ ~ " + (yaw + 24) + " -4");
    }

    /** Waits until the bag has come back from the server, then opens the page. */
    private static void page(String name, int wide, int gui, java.util.function.Consumer<Minecraft> then) {
        Scenes.add(name, mc -> {
            sample(mc, wide, gui);
            mc.setScreen(null);
            Thread t = new Thread(() -> {
                try {
                    Thread.sleep(700);
                } catch (InterruptedException e) {
                    return;
                }
                mc.execute(() -> {
                    sample(mc, wide, gui);
                    then.accept(mc);
                });
            });
            t.setDaemon(true);
            t.start();
        }, 40);
    }

    static void init() {
        TitleScenes.init();
        // As on most screens, and the least room the game ever gives: 320 by 240. This counts for a screen with double pixels.
        for (int[] size : new int[][]{{1280, 5}, {640, 4}}) {
            String end = size[0] == 1280 ? "" : "_small";
            String[][] pages = {{"quest", "QUESTS", ""}, {"later", "QUESTS", "firstmark:horn"}, {"world", "WORLD", "world"}, {"dungeon", "WORLD", "fort"}, {"boss", "WORLD", "giants_rest"}, {"search", "WORLD", "watchtower"},
                    {"weapon", "SETS", "firstmark:weapon"}, {"armor", "SETS", "firstmark:armor"}, {"tools", "SETS", "firstmark:tools"}, {"portal", "PORTALS", "firstmark"}, {"portal3", "PORTALS", "workshop"},
                    {"extra", "EXTRAS", "firstmark:right_of_way"}, {"extra_mine", "EXTRAS", "firstmark:exact_change"}, {"keys", "KEYS", "glider"}, {"trades", "TRADES", ""}};
            for (String[] p : pages) page("log_" + p[0] + end, size[0], size[1], mc -> mc.setScreen(JournalScreen.at(p[1], p[2])));
            page("hud" + end, size[0], size[1], mc -> {
                Hud.reset();
                Scenes.command(mc, "gamemode survival @s");
                turn(mc, mc.player.getBlockX() - 80, mc.player.getBlockZ() - 150);
            });
            page("hud_now" + end, size[0], size[1], mc -> {
                Hud.reset();
                Next.ask(mc);
            });
            page("hud_hint" + end, size[0], size[1], mc -> {
                Hud.reset();
                Hints.reset();
                Hints.show("[%use] Talk to somebody. Gold sign: your quest. Blue sign: something new for you.");
            });
            page("map" + end, size[0], size[1], mc -> mc.setScreen(new MapScreen()));
        }
        // Title, chat, a voice and three people who speak at once in the smallest window: the third waits its turn.
        page("bubbles_small", 640, 4, mc -> {
            Hud.reset();
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayers().getFirst();
                String[] who = {"firstmark:marta", "firstmark:bram", "firstmark:tolly"}, says = {"You look hungry! Sit down and eat something first.", "The smithy is right over there, on the other side of the square.", "Somebody should draw all of this on a map, and I think I know who."};
                for (int i = 0; i < 3; i++) {
                    WkMob m = MobSystem.spawn(p.serverLevel(), who[i], p.blockPosition().relative(p.getDirection(), 5).relative(p.getDirection().getClockWise(), i - 1));
                    if (m != null) dev.worldkeepers.core.Fx.send(p, new Danger.Speech(m.getId(), says[i], 300));
                    System.out.println("HARNESS BUBBLE " + who[i] + " " + m);
                }
            });
            for (String c : new String[]{"title @s times 0 400 0", "title @s title \"Firstmark Town\"", "say Somebody writes something in the chat"}) Scenes.command(mc, c);
        });
        Scenes.add("bubbles_small_later", mc -> System.out.println("HARNESS BUBBLES " + UiClient.bubbles.size()), 340);
        // Nothing made up: a new world as the server tells it. Run these with "real".
        Scenes.add("live_hud", mc -> {
            mc.options.guiScale().set(5);
            mc.resizeDisplay();
            mc.setScreen(null);
            for (String to : Design.section("worlds").keySet()) for (String from : new String[]{"firstmark", "sleeping_kingdom", "borrowed_moon"}) {
                var f = from.equals(to) ? null : Next.door(from, to);
                System.out.println("HARNESS WAY " + from + " to " + to + ": " + (f == null ? "-" : f.name()));
            }
        }, 260);
        Scenes.add("live_quest", mc -> {
            System.out.println("HARNESS WORLD " + UiClient.world);
            mc.setScreen(JournalScreen.at("QUESTS", ""));
        }, 30);
        Scenes.add("live_world", mc -> mc.setScreen(JournalScreen.at("WORLD", "world")), 10);
        Scenes.add("live_fort", mc -> mc.setScreen(JournalScreen.at("WORLD", "fort")), 10);
        Scenes.add("live_map", mc -> {
            Scenes.command(mc, "give @s firstmark:world_map");
            mc.setScreen(new MapScreen());
        }, 160);
        // Only with EMI in the game: a click on a thing opens its recipe, and closing that leads back to the page.
        page("emi_open", 1280, 4, mc -> {
            mc.setScreen(JournalScreen.at("SETS", "firstmark:weapon"));
            Pages.recipe("firstmark:weapon_up_3");
        });
        Scenes.add("emi_back", mc -> {
            System.out.println("HARNESS EMI shows " + mc.screen);
            if (mc.screen != null) mc.screen.onClose();
        }, 20);
        Scenes.add("emi_end", mc -> System.out.println("HARNESS EMI went back to " + mc.screen), 5);
        for (int gui : new int[]{2, 3}) {
            String end = gui == 2 ? "" : "3";
            Scenes.add("difficulty" + end, mc -> {
                TitleScenes.scale(mc, gui);
                mc.setScreen(new DifficultyScreen(null) {
                    // A stopped server never gets to the picture.
                    @Override
                    public boolean isPauseScreen() {
                        return false;
                    }
                });
            }, 20);
            page("settings" + end, 1280, gui, mc -> mc.setScreen(new UiOptions(new JournalScreen())));
            page("hud_fight" + end, 1280, gui, mc -> {
                Hud.reset();
                Hints.reset();
                for (String c : new String[]{"bossbar add wk:t \"The Road Giant\"", "bossbar set wk:t value 60", "bossbar set wk:t players @s"}) Scenes.command(mc, c);
                Hud.combo(2);
                var at = mc.player.getEyePosition().add(mc.player.getLookAngle().scale(4));
                ClientFx.number(at.add(.6, .5, 0), "38", 0xF6F1E4);
                ClientFx.number(at.add(-.5, .2, 0), "112", 0xFFB02E);
            });
        }
        TitleScenes.place();
        HourScenes.init();
    }
}
