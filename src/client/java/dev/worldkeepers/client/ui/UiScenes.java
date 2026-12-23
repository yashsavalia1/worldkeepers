package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.title.TitleScenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.nbt.CompoundTag;

/** Situations for ./check shots, with a made-up story so they never depend on content. */
final class UiScenes {
    private UiScenes() {}

    private static void sample(Minecraft mc, int gui) {
        TitleScenes.scale(mc, gui);
        int x = mc.player.getBlockX(), z = mc.player.getBlockZ();
        StoryClient.state = JsonParser.parseString("""
                {tracked:'firstmark:mile',quests:[
                 {id:'firstmark:mile',name:'The Lost Mile',cat:'main',ns:'firstmark',giver:'firstmark:tolly',state:'active',why:'Bram says the valley road has grown a mile. Three people give three distances, and somebody has to walk it.',steps:[
                  {id:'a',text:'Ask at the Marker Gate',have:1,need:1,done:true,open:false},
                  {id:'b',text:'Follow the old road to the survey marker',have:0,need:1,done:false,open:true,pin:'firstmark:marker',at:[%d,%d,%d]},
                  {id:'c',text:'Collect pale grass',how:'It grows along the old road',have:2,need:5,done:false,open:true}]},
                 {id:'firstmark:tags',name:'Everything Back Where It Belongs',cat:'discovery',ns:'firstmark',giver:'firstmark:nettie',state:'active',why:'Lost things want to go home.',steps:[]},
                 {id:'firstmark:first',name:'A Tag on Your Boot',cat:'main',ns:'firstmark',giver:'firstmark:nettie',state:'done',why:'New people get a label.',steps:[{id:'a',text:'Get up',done:true}]}],
                 collects:[{id:'firstmark:buttons',name:'Buttons',have:3,need:24,texts:['Brass, two holes. Not mine.','Wood. Chewed.']}],met:['firstmark:tolly','firstmark:bram'],bosses:['firstmark:turnaround']}""".formatted(x - 90, mc.player.getBlockY(), z - 170)).getAsJsonObject();
        JsonObject map = JsonParser.parseString("""
                {save:'shots',maps:{firstmark:{name:'The Overworld',x:%d,z:%d,sites:[
                 {id:'firstmark:city',name:'Firstmark',icon:'city',hint:'Lamps at dusk.',found:true,safe:true,x:%d,y:64,z:%d,bosses:[]},
                 {id:'firstmark:arena',name:'The Turnaround',icon:'skull',hint:'The road loops back.',found:true,x:%d,y:64,z:%d,bosses:['firstmark:turnaround']},
                 {id:'firstmark:camp',name:'Reed Crossing',icon:'boat',hint:'',found:true,x:%d,y:64,z:%d,bosses:[]},
                 {id:'firstmark:marker',name:'Survey marker',icon:'stone',hint:'A leaning stone in pale grass.',found:false,x:%d,y:64,z:%d}]}}}""".formatted(x + 10, z + 10, x + 40, z + 30, x + 150, z - 60, x - 60, z + 100, x - 80, z - 150)).getAsJsonObject();
        if (UiClient.map.has("save")) map.add("save", UiClient.map.get("save"));
        UiClient.receive("map", map);
        CompoundTag seen = new CompoundTag();
        Content.all("mobs").keySet().stream().limit(14).forEach(id -> seen.putBoolean(id, true));
        for (String id : new String[]{"cinderling", "rime_crab", "soot_hen", "molten_behemoth", "slagback"}) seen.putBoolean("buried_sun:" + id, true);
        Keeper.local.put("ui_seen", seen);
        CompoundTag worlds = new CompoundTag(), found = new CompoundTag(), log = new CompoundTag(), kills = new CompoundTag(), own = new CompoundTag(), feats = new CompoundTag(), records = new CompoundTag(), bosses = new CompoundTag(), times = new CompoundTag();
        for (String ns : new String[]{"firstmark", "museum", "workshop", "buried_sun", "night_shift"}) worlds.putBoolean(ns, true);
        for (String id : new String[]{"firstmark:city", "buried_sun:stoke", "buried_sun:royal_mines"}) found.putBoolean(id, true);
        kills.putInt("buried_sun:molten_behemoth", 3);
        bosses.putInt("buried_sun:molten_behemoth", 3);
        times.putInt("buried_sun:molten_behemoth", 3120);
        for (String id : new String[]{"sword", "bow", "hammer"}) own.putBoolean("buried_sun:solheart_" + id, true);
        Content.all("families").values().stream().filter(f -> f.has("relic")).limit(1).forEach(f -> own.putBoolean(Content.str(Content.objects(f, "weapons").getFirst(), "item", ""), true));
        int[] i = {0};
        Content.all("feats").forEach((id, f) -> feats.putInt(id, i[0]++ % 3 == 0 ? Content.integer(f, "count", 1) : Content.integer(f, "count", 1) * (i[0] % 5) / 5));
        Content.all("records").forEach((id, r) -> {
            records.putDouble(id, 67.4);
            UiClient.boards.add(id, JsonParser.parseString("[{name:'Robin',value:58.2},{name:'Dev',value:67.4},{name:'Mika',value:81}]"));
        });
        log.put("kills", kills);
        log.put("own", own);
        Keeper.local.put("ui_worlds", worlds);
        Keeper.local.put("ui_found", found);
        Keeper.local.put("log", log);
        Keeper.local.put("bosses", bosses);
        Keeper.local.put("times", times);
        Keeper.local.put("feats", feats);
        Keeper.local.put("records", records);
        CompoundTag trades = new CompoundTag();
        trades.putInt("smith", 2);
        Keeper.local.put("trades", trades);
        Content.world("firstmark").add("gauge", JsonParser.parseString("{id:'g',name:'Heat',low:0,high:100,colors:['#5aa0ff','#e0e0e0','#ff7040'],text:['Cold','','Hot']}"));
        UiClient.others = new JsonArray();
        MapStore.pins.clear();
        MapStore.pins.add(new MapStore.Pin("Iron here", "firstmark", x + 110, z + 70));
    }

    private static void turn(Minecraft mc, int x, int z) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(x - mc.player.getX()), z - mc.player.getZ()));
        Scenes.command(mc, "tp @s ~ ~ ~ " + (yaw + 24) + " -4");
    }

    static void init() {
        TitleScenes.init();
        for (int gui : new int[]{2, 3}) {
            String end = gui == 2 ? "" : "3";
            Scenes.add("hud" + end, mc -> {
                sample(mc, gui);
                mc.setScreen(null);
                ClientFx.gauge = 82;
                Hud.reset();
                Hud.area(JsonParser.parseString("{name:'The Turnaround',line:'Now on your map',first:true,world:false}").getAsJsonObject());
            }, 40);
            Scenes.add("map" + end, mc -> {
                sample(mc, gui);
                mc.setScreen(new MapScreen());
            }, 70);
            Scenes.add("journal" + end, mc -> {
                sample(mc, gui);
                mc.setScreen(gui == 2 ? JournalScreen.at("CREATURES", "") : JournalScreen.at("QUESTS", ""));
            }, 15);
        }
        String[][] pages = {{"quest", "QUESTS", "firstmark:mile"}, {"boss", "CREATURES", "buried_sun:molten_behemoth"}, {"unmet", "CREATURES", "buried_sun:sunkeeper"}, {"relic", "GEAR", "first relic"}, {"family", "GEAR", "family:buried_sun:solheart"},
                {"wear", "GEAR", "wear:me"}, {"finds", "GEAR", "artifact:rare"}, {"trade", "TRADES", "trade:smith"}, {"catch", "TRADES", "water:firstmark"}, {"feats", "FEATS", "worldkeepers"}, {"record", "RECORDS", ""}, {"world", "WORLDS", "buried_sun"}};
        for (int gui : new int[]{2, 3}) for (String[] page : pages) Scenes.add("log_" + page[0] + (gui == 2 ? "" : "3"), mc -> {
            sample(mc, gui);
            if (page[0].equals("wear")) Progress.gear("pair").stream().limit(1).forEach(pair -> {
                String[] places = {"amulet", "chest necklace 0", "ring", "hand ring 0", "belt", "legs belt 0", "charm", "charm charm 0"};
                for (String key : new String[]{"a", "b"}) {
                    String item = Content.str(pair, key, ""), slot = Content.str(Content.get("accessories", item), "slot", "charm");
                    String place = places[java.util.Arrays.asList(places).indexOf(slot) + 1];
                    Scenes.command(mc, "trinkets set " + (key.equals("b") ? place.replace("charm charm 0", "charm charm 1") : place) + " " + item);
                }
            });
            String id = page[2].equals("first relic") ? Content.all("families").values().stream().filter(f -> f.has("relic")).findFirst().map(f -> "family:" + Content.str(f, "id", "")).orElse("") : page[2];
            mc.setScreen(JournalScreen.at(page[1], id));
        }, 15);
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
            Scenes.add("settings" + end, mc -> {
                sample(mc, gui);
                mc.setScreen(new UiOptions(new JournalScreen()));
            }, 10);
            Scenes.add("hud_now" + end, mc -> {
                sample(mc, gui);
                mc.setScreen(null);
                Hud.reset();
                turn(mc, mc.player.getBlockX() - 80, mc.player.getBlockZ() - 150);
                Next.ask(mc);
                Scenes.command(mc, "effect give @s minecraft:instant_health 1 4");
                Hud.praise("feat", JsonParser.parseString("{name:'Not Even Warm',how:'Beat the Sunkeeper without venting',title:'the Unburnt',have:1,need:1}").getAsJsonObject());
            }, 40);
            Scenes.add("hud_hint" + end, mc -> {
                sample(mc, gui);
                mc.setScreen(null);
                Hud.reset();
                Hints.reset();
                Scenes.command(mc, "gamemode survival @s");
                Scenes.command(mc, "damage @s 15");
                Hints.show("[%use] Guard at the very last moment. That is a parry, and it hurts them.");
                Hud.praise("near", JsonParser.parseString("{name:'Pest Control',how:'Beat 100 creatures',title:'',have:84,need:100}").getAsJsonObject());
                mc.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 900));
                mc.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 900));
            }, 40);
        }
        for (int gui : new int[]{2, 3}) Scenes.add("hud_fight" + (gui == 2 ? "" : "3"), mc -> {
            sample(mc, gui);
            mc.setScreen(null);
            Hud.reset();
            Hints.reset();
            for (String c : new String[]{"bossbar add wk:t \"The Molten Behemoth\"", "bossbar set wk:t value 60", "bossbar set wk:t players @s", "title @s title \"Firstmark\"", "title @s subtitle \"Every road was measured from here\""}) Scenes.command(mc, c);
            Hud.combo(2);
            var at = mc.player.getEyePosition().add(mc.player.getLookAngle().scale(4));
            dev.worldkeepers.client.ClientFx.number(at.add(.6, .5, 0), "38", 0xF6F1E4);
            dev.worldkeepers.client.ClientFx.number(at.add(-.5, .2, 0), "112", 0xFFB02E);
        }, 12);
        Scenes.add("pause", mc -> {
            sample(mc, 2);
            mc.setScreen(new PauseScreen(true) {
                    // A stopped server never gets to the picture.
                    @Override
                    public boolean isPauseScreen() {
                        return false;
                    }
                });
        }, 10);
        TitleScenes.place();
        HourScenes.init();
    }
}
