package friends;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.io.File;
import java.util.*;

/** The same for a real, hidden game. */
public final class Guest implements ClientModInitializer {
    private static int hold;
    private static Stage.Order held;
    private static final Map<String, Integer> KEYS = new HashMap<>();
    private static final Deque<double[]> TRACE = new ArrayDeque<>();
    private static boolean ready;
    private static String aim, pressKey;
    private static int offset, press = -1, lastAct;
    /** Everything that came into view since the game was started, by its number. */
    private static final Map<Integer, String> CAME = new LinkedHashMap<>();

    @Override
    public void onInitializeClient() {
        ClientEntityEvents.ENTITY_LOAD.register((e, level) -> CAME.put(e.getId(), BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString()));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!ready && mc.getOverlay() == null && mc.screen != null) {
                ready = true;
                mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
                Stage.say("ready", mc.screen.getClass().getSimpleName());
            }
            for (var e : List.copyOf(KEYS.entrySet())) {
                KeyMapping k = key(e.getKey());
                k.setDown(e.getValue() > 0);
                if (e.getValue() <= 0) KEYS.remove(e.getKey());
                else KEYS.put(e.getKey(), e.getValue() - 1);
            }
            if (aim != null && mc.level != null) {
                for (var e : mc.level.entitiesForRendering()) if (e instanceof dev.worldkeepers.mob.WkMob m && m.contentId().equals(aim) && m.act() != lastAct) {
                    lastAct = m.act();
                    int windup = lastAct >>> 3 & 1023;
                    if (windup > 0) press = windup + offset;
                }
                if (press >= 0 && press-- == 0) KEYS.put(pressKey, 8);
            }
            fight(mc);
            if (mc.player != null) {
                TRACE.add(new double[]{mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getHealth()});
                if (TRACE.size() > 200) TRACE.poll();
            }
            if (hold > 0 && --hold == 0) Stage.say(held.id(), "ok");
            for (Stage.Order o; hold == 0 && (o = Stage.CLIENT.poll()) != null; ) {
                if (o.words()[0].equals("c:ticks")) {
                    held = o;
                    hold = Math.max(1, Integer.parseInt(o.words()[1]));
                } else Stage.run(Guest.class, o);
            }
        });
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static KeyMapping key(String name) {
        for (KeyMapping k : mc().options.keyMappings) if (k.getName().equals(name) || k.getName().endsWith("." + name)) return k;
        throw new IllegalArgumentException("no key " + name);
    }

    static Object connect(String[] a) {
        ServerAddress at = ServerAddress.parseString("127.0.0.1:" + a[0]);
        ConnectScreen.startConnecting(new TitleScreen(), mc(), at, new ServerData("friends", at.toString(), ServerData.Type.OTHER), false, null);
        return "connecting";
    }

    static Object disconnect(String[] a) {
        if (mc().level != null) mc().level.disconnect();
        mc().disconnect();   // as the pause screen does it: the title comes when the world is closed
        mc().setScreen(new TitleScreen());
        return "title";
    }

    static Object create(String[] a) {
        boolean real = a.length > 1;
        mc().createWorldOpenFlows().createFreshLevel(a[0], new LevelSettings(a[0], GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(7, true, false), ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(real ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(), mc().screen);
        return "creating";
    }

    /** Starts a script of client/ui/Qa*.java, as ./check shots does. Returns how many ticks it wants. */
    static Object qa(String[] a) {
        var s = dev.worldkeepers.client.Scenes.ALL.get(a[0]);
        if (s == null) throw new IllegalArgumentException("no script " + a[0] + " in " + dev.worldkeepers.client.Scenes.ALL.keySet());
        s.setup().accept(mc());
        return s.ticks();
    }

    static Object load(String[] a) {
        mc().createWorldOpenFlows().openWorld(a[0], () -> mc().setScreen(new TitleScreen()));
        return "loading";
    }

    static Object numbers(String[] a) {
        return Verbs.numbers(a);
    }

    static Object came(String[] a) {
        var all = Map.copyOf(CAME);
        CAME.clear();
        return all;
    }

    /** The signpost of this world: who, where, and what the light stands on: name, world and place. */
    static Object light(String[] a) throws ReflectiveOperationException {
        Map<String, Object> out = new LinkedHashMap<>();
        var lead = Class.forName("dev.worldkeepers.client.ui.UiClient").getDeclaredField("lead");
        var goals = Class.forName("dev.worldkeepers.client.ui.Next").getDeclaredField("goals");
        lead.setAccessible(true);
        goals.setAccessible(true);
        out.put("lead", String.valueOf(lead.get(null)));
        out.put("goals", ((List<?>) goals.get(null)).stream().map(String::valueOf).toList());
        return out;
    }

    static Object statics(String[] a) {
        return Verbs.statics();
    }

    static Object pause(String[] a) {
        mc().setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
        return "paused";
    }

    /** The screen a player makes a new world on. */
    static Object make(String[] a) {
        net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc(), new TitleScreen());
        return "open";
    }

    /** A left click on the open screen, both numbers in dots of the interface away from its middle. */
    static Object point(String[] a) {
        var s = mc().screen;
        if (s == null) return "";
        double x = s.width / 2. + Double.parseDouble(a[0]), y = s.height / 2. + Double.parseDouble(a[1]);
        boolean hit = s.mouseClicked(x, y, 0);
        s.mouseReleased(x, y, 0);
        return hit;
    }

    /** Presses the first button with this label that can be pressed. Returns the title and all labels of the screen it was on. */
    static Object press(String[] a) {
        if (mc().screen == null) return "";
        List<net.minecraft.client.gui.components.Button> all = new ArrayList<>();
        for (var c : mc().screen.children()) if (c instanceof net.minecraft.client.gui.components.Button b) all.add(b);
        String names = mc().screen.getTitle().getString() + " " + all.stream().map(b -> b.getMessage().getString()).toList();
        all.stream().filter(b -> b.active && b.getMessage().getString().matches(a[0])).findFirst().ifPresent(net.minecraft.client.gui.components.Button::onPress);
        return names;
    }

    static Object quit(String[] a) {
        mc().stop();
        return "bye";
    }

    static Object shot(String[] a) {
        Screenshot.grab(new File(System.getProperty("harness.out")), a[0] + ".png", mc().getMainRenderTarget(), c -> {});
        return a[0];
    }

    /** What this player sees. */
    static Object state(String[] a) {
        Minecraft mc = mc();
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("screen", mc.screen == null ? "" : mc.screen.getClass().getSimpleName());
        if (mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen d) o.put("why", String.valueOf(Verbs.field(d, "details")));
        if (mc.player == null || mc.level == null) return o;
        o.put("ns", Worldkeepers.ns(mc.level));
        o.put("pos", List.of(mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        o.put("hp", mc.player.getHealth());
        o.put("camera", mc.getCameraEntity() == mc.player ? "" : String.valueOf(mc.getCameraEntity()));
        o.put("view", mc.options.getCameraType().toString());
        o.put("hidden", mc.options.hideGui);
        o.put("gauge", ClientFx.gauge);
        o.put("note", ClientFx.gaugeNote);
        o.put("tint", Verbs.field(ClientFx.class, "tint"));
        o.put("music", String.valueOf(Verbs.field(ClientFx.class, "music")));
        o.put("facts", Facts.client.size());
        o.put("level", Keeper.local.getInt("level"));
        o.put("title", String.valueOf(Keeper.local.get("title")));
        o.put("fps", mc.getFps());
        o.put("drawn", mc.levelRenderer.hasRenderedAllSections());
        List<Map<String, Object>> others = new ArrayList<>();
        for (Player p : mc.level.players()) if (p != mc.player) {
            Map<String, Object> q = new LinkedHashMap<>();
            q.put("name", p.getScoreboardName());
            q.put("shown", p.getDisplayName().getString());
            q.put("away", p.distanceTo(mc.player));
            q.put("vehicle", p.getVehicle() == null ? "" : p.getVehicle().toString());
            for (EquipmentSlot s : EquipmentSlot.values()) if (!p.getItemBySlot(s).isEmpty()) q.put(s.getName(), BuiltInRegistries.ITEM.getKey(p.getItemBySlot(s).getItem()).toString() + p.getItemBySlot(s).getComponentsPatch());
            others.add(q);
        }
        o.put("others", others);
        List<String> bars = new ArrayList<>();
        ((Map<?, ?>) Verbs.field(mc.gui.getBossOverlay(), "events")).values().forEach(b -> bars.add(((net.minecraft.world.BossEvent) b).getName().getString()));
        o.put("bars", bars);
        return o;
    }

    /** A person who presses a key so many ticks after (or before, if negative) the moment a blow lands on their own screen. */
    static Object react(String[] a) {
        aim = a[0].isEmpty() ? null : a[0];
        pressKey = a[1];
        offset = Integer.parseInt(a[2]);
        press = -1;
        return "ready";
    }

    /** Comic words that are in the air. */
    static Object popups(String[] a) {
        List<String> out = new ArrayList<>();
        for (Object p : (List<?>) Verbs.field(ClientFx.class, "POPUPS")) out.add(((dev.worldkeepers.core.Net.Popup) Verbs.field(p, "data")).text());
        return out;
    }

    /** The player list as Tab shows it. */
    static Object tab(String[] a) {
        return mc().player.connection.getListedOnlinePlayers().stream().map(i -> mc().gui.getTabList().getNameForDisplay(i).getString()).sorted().toList();
    }

    static Object face(String[] a) {
        for (Player p : mc().level.players()) if (p.getScoreboardName().equals(a[0])) mc().player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        return "ok";
    }

    static Object trace(String[] a) {
        List<double[]> t = List.copyOf(TRACE);
        TRACE.clear();
        return t;
    }

    /** Holds a key down for some ticks, by the end of its name. */
    static Object hold(String[] a) {
        KEYS.put(a[0], Integer.parseInt(a[1]));
        return "down";
    }

    static Object click(String[] a) {
        KeyMapping k = key(a[0]);
        KeyMapping.click(((com.mojang.blaze3d.platform.InputConstants.Key) Verbs.field(k, "key")));
        return "clicked";
    }

    static Object keys(String[] a) {
        return Arrays.stream(mc().options.keyMappings).map(k -> k.getName() + "=" + k.saveString()).filter(k -> k.contains("worldkeepers")).toList();
    }

    static Object screen(String[] a) {
        mc().setScreen(null);
        return "closed";
    }

    static Object look(String[] a) {
        mc().player.setYRot(Float.parseFloat(a[0]));
        mc().player.setXRot(Float.parseFloat(a[1]));
        return "ok";
    }

    static Object slot(String[] a) {
        mc().player.getInventory().selected = Integer.parseInt(a[0]);
        return "ok";
    }

    static Object chat(String[] a) {
        if (a[0].startsWith("/")) mc().player.connection.sendCommand(a[0].substring(1));
        else mc().player.connection.sendChat(a[0]);
        return "said";
    }

    /** The last lines of the chat window. */
    static Object lines(String[] a) {
        List<String> out = new ArrayList<>();
        for (Object m : (List<?>) Verbs.field(mc().gui.getChat(), "allMessages")) if (out.size() < 12) out.add(((net.minecraft.client.GuiMessage) m).content().getString());
        return out;
    }

    static Object story(String[] a) {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("i", a.length > 1 && a[1].matches("-?\\d+") ? Integer.parseInt(a[1]) : -1);
        o.addProperty("id", a.length > 1 ? a[1] : "");
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new dev.worldkeepers.story.StoryNet.In(a[0], o.toString()));
        return "sent";
    }

    static Object respawn(String[] a) {
        mc().player.respawn();
        mc().setScreen(null);
        return "back";
    }

    private static String foe, helpers = "";
    private static int foeAct, aside = -1, react, side = 1, swings, rolls, meals, eating, blade, guard;

    /** Fights like somebody with a mouse and keys: turns to this creature, walks up, strikes when the arm is ready, rolls aside shortly before a blow lands. Without a name: stops. Returns what was done. */
    static Object duel(String[] a) {
        foe = a.length == 0 || a[0].isEmpty() ? null : a[0];
        helpers = a.length > 1 ? a[1] : "";
        return Map.of("swings", swings, "rolls", rolls, "meals", meals);
    }

    private static void fight(Minecraft mc) {
        var p = mc.player;
        if (foe == null || p == null || mc.screen != null || p.isDeadOrDying()) return;
        dev.worldkeepers.mob.WkMob m = null;
        for (var e : mc.level.entitiesForRendering()) if (e instanceof dev.worldkeepers.mob.WkMob w && w.contentId().equals(foe) && w.isAlive() && (m == null || w.distanceTo(p) < m.distanceTo(p))) m = w;
        if (m == null) return;
        if (m.act() != foeAct) {
            foeAct = m.act();
            int windup = foeAct >>> 3 & 1023;
            // A short warning is a swing: the blade goes up. A long one is for the ground: away from it.
            if (windup > 24) aside = windup - 5;
            else if (windup > 0) guard = windup + 4;
            react = 9;
        }
        if (aside < 0) for (var e : mc.level.entitiesForRendering()) if (e instanceof dev.worldkeepers.mob.WkMob w && w.contentId().equals(helpers) && w.isAlive() && w.distanceTo(p) < 5) m = w;
        var to = m.getBoundingBox().getCenter().subtract(p.getEyePosition());
        double away = Math.hypot(to.x, to.z) - m.getBbWidth() / 2;
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        p.setYRot(p.getYRot() + net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(yaw - p.getYRot()), -18, 18));
        p.setXRot(p.getXRot() + net.minecraft.util.Mth.clamp(pitch - p.getXRot(), -12, 12));
        if (aside >= 0 && aside-- == 0) {
            side = -side;
            KEYS.put(side > 0 ? "right" : "left", 6);
            click(new String[]{"Dodge roll"});
            rolls++;
        }
        // Nine ticks to understand a warning, then out of its reach until it is over.
        boolean flee = aside >= 0 && react-- <= 0 && away < 9;
        if (guard > 0) {
            int left = guard--;
            KEYS.put("use", left > 1 && left < 13 ? 2 : 0);
            if (left < 13) return;
        }
        if (eating == 0 && !flee && p.getHealth() < p.getMaxHealth() * .55f && aside < 0) for (int i = 0; i < 9; i++) {
            var food = p.getInventory().getItem(i).get(net.minecraft.core.component.DataComponents.FOOD);
            if (food == null || !p.canEat(food.canAlwaysEat())) continue;
            blade = p.getInventory().selected;
            p.getInventory().selected = i;
            eating = 40;
            meals++;
            break;
        }
        if (eating > 0) {
            KEYS.put("use", 2);
            if (--eating == 0) {
                KEYS.put("use", 0);
                p.getInventory().selected = blade;
            }
        }
        if (flee || eating > 0) {
            KEYS.put("back", 2);
            KEYS.put("forward", 0);
            return;
        }
        KEYS.put("forward", away > 1.8 ? 2 : 0);
        if (away > 7) KEYS.put("sprint", 2);
        if (p.horizontalCollision && p.onGround()) KEYS.put("jump", 2);
        if (p.getAttackStrengthScale(0) >= 1 && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult h && h.getEntity() == m) {
            click(new String[]{"attack"});
            swings++;
        }
    }
}
