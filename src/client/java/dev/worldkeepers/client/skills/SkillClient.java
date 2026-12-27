package dev.worldkeepers.client.skills;

import dev.worldkeepers.client.ui.UiClient;
import dev.worldkeepers.client.ui.WelcomeScreen;
import dev.worldkeepers.client.story.StoryClient;
import com.mojang.blaze3d.platform.InputConstants;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.combat.CombatClient;
import dev.worldkeepers.client.combat.HandScenes;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.SkillNet.Act;
import dev.worldkeepers.skills.SkillNet.Bar;
import dev.worldkeepers.skills.SkillNet.Shape;
import dev.worldkeepers.skills.SkillProbe;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.skills.Tree;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Keys, the action bar, and what the server says about cooldowns. */
public final class SkillClient {
    private record Timer(long start, int ticks) {
        float left() {
            return ticks <= 0 ? 0 : Math.max(0, 1 - (Util.getMillis() - start) / (ticks * 50f));
        }
    }

    static final KeyMapping[] SLOTS = {key("Technique 1", InputConstants.KEY_R), key("Technique 2", InputConstants.KEY_G), key("Technique 3", InputConstants.KEY_V), key("Technique 4", InputConstants.KEY_C)};
    static final KeyMapping ABILITY = dev.worldkeepers.client.ride.RideClient.holdKey("Travel ability (hold to choose)", InputConstants.KEY_H);
    static final KeyMapping PLAN = key("Character and construction plan", InputConstants.KEY_K);
    private static final Map<String, Timer> COOL = new HashMap<>(), RUN = new HashMap<>();
    private static final Map<String, Integer> FILL = new HashMap<>();
    private static final Map<String, ItemStack> ICONS = new HashMap<>();
    private static final boolean[] DOWN = new boolean[4];
    private static final long[] FLASH = new long[4];
    /** Where the training targets were used. Points can be handed back near them. */
    static Vec3 practice;
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> practiceIn;
    private static long slowUntil;
    private static int held;
    /** The first page: 0 not asked for, 1 waits for the screen to be free, 2 was read. */
    private static int welcome;
    /** Upper end of the action bar. */
    static int top;

    private SkillClient() {}

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, code, "Worldkeepers"));
    }

    static void send(String what, String arg, int n) {
        if (ClientPlayNetworking.canSend(Act.TYPE)) ClientPlayNetworking.send(new Act(what, arg, n));
    }

    public static boolean slow() {
        return Util.getMillis() < slowUntil;
    }

    /** The picture of a skill. Without one of its own it is the weapon of the class. */
    public static ItemStack icon(String id) {
        Tree.Clazz c = id.isEmpty() ? Tree.of(Keeper.local) : null;
        return ICONS.computeIfAbsent(c == null ? id : c.icon(), k -> k.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(k))));
    }

    static boolean practises() {
        var p = Minecraft.getInstance().player;
        return practice != null && p != null && p.level().dimension() == practiceIn && p.position().distanceTo(practice) < 15;
    }

    static String keyName(KeyMapping key) {
        String s = key.getTranslatedKeyMessage().getString();
        return s.length() > 3 ? s.substring(0, 3) : s.toUpperCase(java.util.Locale.ROOT);
    }

    public static void init() {
        EntityRendererRegistry.register(SkillSystem.HELPER, HelperRenderer::new);
        EntityRendererRegistry.register(SkillSystem.KNIFE, KnifeRenderer::new);
        Shapes.init();
        Farewell.init();
        ClientPlayNetworking.registerGlobalReceiver(Shape.TYPE, (s, ctx) -> Shapes.add(s));
        ClientPlayNetworking.registerGlobalReceiver(Bar.TYPE, (b, ctx) -> bar(b));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> {
            COOL.clear();
            RUN.clear();
            FILL.clear();
            Shapes.clear();
            practice = null;
            welcome = 0;
        }));
        ClientTickEvents.END_CLIENT_TICK.register(SkillClient::tick);
        HudRenderCallback.EVENT.register((g, delta) -> hud(g));
        PointsSign.init();
        scenes();
        PetScenes.init();
        dev.worldkeepers.client.ride.RideClient.init();
    }

    private static void bar(Bar b) {
        Minecraft mc = Minecraft.getInstance();
        switch (b.kind()) {
            case "cool" -> COOL.put(b.id(), new Timer(Util.getMillis(), b.ticks()));
            case "run" -> RUN.put(b.id(), new Timer(Util.getMillis(), b.ticks()));
            case "fill" -> FILL.put(b.id(), b.ticks());
            case "slow" -> slowUntil = Util.getMillis() + Math.min(400, b.ticks());
            case "open" -> {
                if (b.id().equals("welcome")) {
                    if (welcome == 0) welcome = 1;
                    return;
                }
                practice = mc.player.position();
                practiceIn = mc.player.level().dimension();
                mc.setScreen(Tree.of(Keeper.local) == null ? new ClassScreen() : new SkillScreen());
            }
            case "card" -> {
                Tree.Clazz c = Tree.CLASSES.get(b.id());
                if (c != null) StoryClient.card(c.name(), manual(c));
            }
            case "paper" -> StoryClient.card(b.id().split("\n", 2)[0], b.id().split("\n", 2)[1]);
            case "next" -> UiClient.next();
            default -> {}
        }
    }

    /** Normal hit, heavy hit, the first technique with its key. */
    private static String manual(Tree.Clazz c) {
        String use = switch (c.weapons().getFirst()) {
            case "sword" -> "A sword, in your hand.\nLeft click: three hits, the third is heavy.\nRight click: guard.";
            case "bow" -> "A bow, in your hand.\nHold right click and let go: an arrow. A full draw hits hard.";
            case "staff" -> "A staff, in your hand.\nLeft click: bolts.\nHold right click: the big one.";
            case "daggers" -> "Daggers, in your hand.\nLeft click: fast cuts, more from behind.\nRight click: dash.";
            case "hammer" -> "A hammer, in your hand.\nLeft click: slam.\nRight click: block, and the next slam hits harder.";
            default -> "A catalyst, in your hand.\nLeft click: a wisp.\nRight click: call a helper.";
        };
        Tree.Node first = c.nodes().get(Keeper.local.getCompound("bar").getString("0"));
        String key = keyName(SLOTS[0]), plan = keyName(PLAN);
        return use + (first != null ? "\n" + key + ": " + first.name() + ".\n" + plan + ": all techniques." : "\n" + plan + ": your techniques. The one you have works by itself.");
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null) return;
        if (welcome == 1 && mc.screen == null) {
            welcome = 2;
            mc.setScreen(new WelcomeScreen(() -> send("welcomed", "", 0)));
        }
        for (int i = 0; i < 4; i++) {
            boolean down = SLOTS[i].isDown() && mc.screen == null;
            while (SLOTS[i].consumeClick()) if (!down && !DOWN[i] && mc.screen == null) {
                // Pressed and let go within one tick.
                send("slot", "down", i);
                send("slot", "up", i);
                FLASH[i] = Util.getMillis();
            }
            if (down != DOWN[i]) {
                DOWN[i] = down;
                send("slot", down ? "down" : "up", i);
                if (down) FLASH[i] = Util.getMillis();
            }
        }
        boolean tapped = ABILITY.consumeClick();
        if (mc.screen == null && ABILITY.isDown()) {
            if (++held == dev.worldkeepers.client.ride.RideClient.tap()) {
                dev.worldkeepers.client.ride.RideClient.letGo(ABILITY);
                mc.setScreen(new WheelScreen());
            }
        } else {
            if (mc.screen == null && (held > 0 && held < dev.worldkeepers.client.ride.RideClient.tap() || held == 0 && tapped)) send("ability", "", 0);
            held = 0;
        }
        while (PLAN.consumeClick()) if (mc.screen == null) mc.setScreen(Tree.of(Keeper.local) == null && practises() ? new ClassScreen() : new SkillScreen());
    }

    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        CompoundTag k = Keeper.local;
        Tree.Clazz c = Tree.of(k);
        if (mc.options.hideGui || mc.player == null || mc.player.isSpectator() || mc.screen instanceof SkillScreen || mc.screen instanceof ClassScreen) return;
        Weapon extra = mc.player.getMainHandItem().getItem() instanceof Weapon w && w.family instanceof Relic ? w : null;
        Tree.Ability a = Tree.ABILITIES.get(k.getString("ability"));
        // How many squares there are beside the hotbar. In a small window the sixth goes on top, in the smallest one all of them go above the hearts.
        int room = (g.guiWidth() - 97 - g.guiWidth() / 2) / 23;
        boolean both = extra != null && a != null, high = both && room < 6;
        int x = g.guiWidth() - (both && !high ? 6 : 5) * 23 - 3, y = g.guiHeight() - (room < 5 ? 72 : 25);
        top = y - (high ? 32 : 0);
        if (c != null && k.getCompound("bar").size() > 0) for (int i = 0; i < 4; i++) {
            Tree.Node n = c.nodes().get(k.getCompound("bar").getString("" + i));
            slot(g, x + i * 23, y, n == null ? null : n.id(), n == null ? null : n.icon(), keyName(SLOTS[i]), Util.getMillis() - FLASH[i] < 120);
        }
        if (extra != null) slot(g, x + 4 * 23, y, mc.player.getMainHandItem(), keyName(CombatClient.RELIC), CombatClient.skilled(), 0, CombatClient.resting(extra), CombatClient.rest(extra), 0);
        if (a != null) slot(g, x + (both && !high ? 5 : 4) * 23 + (both && high ? 0 : 2), top, a.id(), a.icon(), keyName(ABILITY), false);
        // The chain of the Berserker and what else runs without a slot.
        Timer chain = RUN.get("chain"), fade = RUN.get("fade");
        int cx = g.guiWidth() / 2;
        if (chain != null && chain.left() > 0) line(g, cx - 20, g.guiHeight() / 2 + 14, 40, chain.left(), Paper.RED);
        if (fade != null && fade.left() > 0) line(g, cx - 20, g.guiHeight() / 2 + 18, 40, fade.left(), 0xFFC3B2F2);
        for (String id : new String[]{"long_word", "whole_page", "one_arrow", "riposte"}) {
            Timer t = RUN.get(id);
            if (t != null && t.left() > 0) line(g, cx - 24, g.guiHeight() / 2 + 22, 48, id.equals("riposte") ? t.left() : 1 - t.left(), Paper.GOLD);
        }
    }

    private static void line(GuiGraphics g, int x, int y, int w, float part, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + 3, 0x90101010);
        g.fill(x, y, x + (int) (w * part), y + 2, color);
    }

    /** One square of the action bar: paper, icon, key, a shade that sinks while it cools down. */
    static void slot(GuiGraphics g, int x, int y, String id, String icon, String key, boolean pressed) {
        Timer run = id == null ? null : RUN.get(id), cool = id == null ? null : COOL.get(id);
        slot(g, x, y, icon == null ? ItemStack.EMPTY : icon(icon), key, pressed, run == null ? 0 : run.left(), cool == null ? 0 : cool.left(), cool == null ? 0 : cool.ticks, id == null ? 0 : FILL.getOrDefault(id, 0));
    }

    /** run: what is left of the time it works, left: what is left of the rest of ticks, both 1 to 0. fill: percent. */
    private static void slot(GuiGraphics g, int x, int y, ItemStack icon, String key, boolean pressed, float run, float left, int ticks, int fill) {
        Font font = Minecraft.getInstance().font;
        g.fill(x, y, x + 21, y + 21, pressed ? 0xFFFFFFFF : 0xE8EFE9DC);
        g.renderOutline(x, y, 21, 21, run > 0 ? Paper.GOLD : Paper.BLUE);
        if (!icon.isEmpty()) g.renderItem(icon, x + 2, y + 2);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        if (left > 0) {
            g.fill(x + 1, y + 20 - (int) (19 * left), x + 20, y + 20, 0xA0302E2A);
            int s = (int) Math.ceil(left * ticks / 20);
            if (ticks > 40) g.drawString(font, "" + s, x + 11 - font.width("" + s) / 2, y + 7, 0xFFFFFFFF, true);
        }
        if (run > 0) g.fill(x + 1, y + 18, x + 1 + (int) (19 * run), y + 20, Paper.GOLD);
        if (fill > 0) g.fill(x + 1, y + 1, x + 1 + 19 * Math.min(100, fill) / 100, y + 3, 0xFF5BA3D9);
        g.fill(x, y - 8, x + font.width(key) + 3, y + 1, Paper.BLUE);
        g.drawString(font, key, x + 2, y - 7, 0xFFFFFFFF, false);
        g.pose().popPose();
    }

    private static void scenes() {
        Scenes.add("skill_tree", mc -> {
            hero(mc, p -> {});
            practice = mc.player.position();
            practiceIn = mc.player.level().dimension();
            mc.setScreen(new SkillScreen());
        }, 30);
        Scenes.add("class_choice", mc -> mc.setScreen(new ClassScreen()), 10);
        // The class page and the action bar: normal window, middle one, the smallest there is.
        List<HandScenes.Shot> page = new ArrayList<>(), bars = new ArrayList<>();
        for (int[] size : new int[][]{{1280, 720, 2}, {854, 480, 2}, {640, 480, 2}}) {
            String at = "_" + size[0];
            page.add(new HandScenes.Shot(mc -> {
                HandScenes.window(mc, size[0], size[1], size[2]);
                mc.setScreen(new ClassScreen());
            }, 8, "class" + at + "_none"));
            for (int i : new int[]{0, 4}) page.add(new HandScenes.Shot(mc -> ((ClassScreen) mc.screen).pick(i), 4, "class" + at + "_" + i));
            for (String kind : new String[]{"plain", "ready", "resting", "both"}) bars.add(new HandScenes.Shot(mc -> {
                mc.setScreen(null);
                if (kind.equals("plain")) HandScenes.window(mc, size[0], size[1], size[2]);
                hero(mc, p -> {
                    if (!kind.equals("both")) Keeper.of(p).tag().putString("ability", "");
                    CompoundTag bar = Keeper.of(p).sub("bar");
                    List<String> own = List.of("perfect_parry", "riposte", "counterattack", "elemental_edge");
                    for (int i = 0; i < 4; i++) bar.putString("" + i, own.get(i));
                    Keeper.of(p).sync();
                });
                Scenes.command(mc, "item replace entity @s weapon.mainhand with " + (kind.equals("plain") ? "firstmark:set_weapon" : "firstmark:wrong_turn"));
                if (kind.equals("ready")) CombatClient.rested((Weapon) BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:wrong_turn")), 400, 400);
                else CombatClient.rested((Weapon) BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:wrong_turn")), 160, 400);
            }, 16, "bar" + at + "_" + kind));
        }
        HandScenes.roll("class_pages", page);
        HandScenes.roll("skill_bars", bars);
        Scenes.add("action_bar", mc -> {
            mc.setScreen(null);
            hero(mc, p -> {
            SkillProbe.choose(p, "mage");
            SkillProbe.give(p, "basic", "spark_frost_flame", "circle", "overlap", "move_it", "closed_figure", "long_word");
            CompoundTag bar = Keeper.of(p).sub("bar");
            bar.putString("0", "spark_frost_flame");
            bar.putString("1", "circle");
            bar.putString("2", "closed_figure");
            bar.putString("3", "long_word");
            Keeper.of(p).sync();
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 28);
            for (float yaw : new float[]{-22, 22, 0}) {
                p.setYRot(yaw);
                SkillProbe.cast(p, "circle", true);
            }
            SkillProbe.cast(p, "closed_figure", true);
            SkillProbe.show(p);
            });
        }, 14);
    }

    private static void hero(Minecraft mc, Consumer<ServerPlayer> then) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            Keeper k = Keeper.of(p);
            SkillProbe.choose(p, "swordsman");
            k.tag().putInt("level", 24);
            k.tag().putInt("xp", 300);
            k.sub("points").putInt("dungeon", 19);
            k.sub("points").putInt("final", 6);
            k.sub("points").putInt("class", 6);
            for (String a : new String[]{"ask_the_way", "finish", "nap"}) k.flag("ability_" + a, true);
            k.tag().putString("ability", "nap");
            for (String id : new String[]{"basic", "perfect_parry", "mastery1", "duelist.0", "duelist.1", "riposte", "duelist.2", "duelist.3", "duelist.4", "counterattack", "elemental_edge", "spellblade.0", "spellblade.1", "mana_infusion"}) SkillProbe.buy(p, id);
            k.sync();
            then.accept(p);
        });
    }
}
