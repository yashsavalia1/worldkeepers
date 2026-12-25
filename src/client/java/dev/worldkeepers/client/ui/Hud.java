package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.combat.CombatClient;
import dev.worldkeepers.client.mixin.ui.BossBars;
import dev.worldkeepers.client.mob.Screenplay;
import dev.worldkeepers.client.story.PaperToast;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Next step and hints on the left, compass top middle, the world's gauge on the right, names of places. The top right corner belongs to the small map,
 * the bottom right to the class ({@link #skillArea}), the line under the crosshair to the weapon.
 */
public final class Hud {
    private static final int NAME_TICKS = 90;
    private static final Deque<JsonObject> NAMES = new ArrayDeque<>();
    static JsonObject showing;
    private static int nameAge, questAge, gaugeAge;
    private static String lastQuest = "";
    private static float gauge, lastGauge;
    private static final int COMBO = 26;
    private static final Map<Integer, Float> HEALTH = new HashMap<>();
    private static int left, comboAge = COMBO, comboStep;
    /** How far right and down our things at the left edge reach. */
    static int wide, covered;
    /** Ticks until the large title counts as gone. */
    static int titled;
    /** An arrival: this long nothing but the view, then the name of the world, then everything else. */
    private static final int VIEW = 35, SETTLED = 240;
    private static int arrived = SETTLED, waited, saidAge;
    /** The last name that was written large, so that no two senders write it twice. */
    static String said = "";
    private static boolean swung;
    private static float alarm;
    private static Runnable waiting;
    private static SoundInstance heart;

    /** What the compass covers now, in GUI pixels. */
    static Rect2i top;

    private Hud() {}

    /** x, y, width and height that map, tracker and gauge leave free for class resource and abilities. In GUI pixels. */
    public static int[] skillArea(int guiWidth, int guiHeight) {
        return new int[]{guiWidth - 96, guiHeight - 62, 92, 58};
    }

    static void init() {
        HudRenderCallback.EVENT.register((g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            top = null;
            if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || mc.screen instanceof MapScreen || mc.screen instanceof JournalScreen || mc.screen instanceof DifficultyScreen) return;
            render(g, mc, delta.getGameTimeDeltaPartialTick(false));
        });
    }

    /** For pictures. */
    static void combo(int step) {
        comboStep = step;
        comboAge = 0;
    }

    static void reset() {
        titled = 0;
        arrived = SETTLED;
        said = "";
        NAMES.clear();
        showing = null;
        lastQuest = "";
        HEALTH.clear();
        Next.asked = 0;
        waiting = null;
        alarm = 0;
        heart = null;
    }

    /** Opens a screen as soon as no other one is open. */
    static void later(Runnable open) {
        waiting = open;
    }

    /** The room in the middle beside what lies at the left edge. */
    private static int free(int w) {
        return Math.max(80, Math.min(w - 40, w - 2 * wide));
    }

    /** The large title of the game in the hand of this one, above everything that comes from the right. */
    static void title(GuiGraphics g, String title, String line, int color, float a) {
        titled = 5;
        said = title;
        saidAge = 0;
        Font font = Minecraft.getInstance().font;
        float k = scale();
        int w = (int) (g.guiWidth() / k), free = free(w);
        List<String> parts = wrap(font, line, free);
        float size = Math.min(20, 20 * free / Math.max(1, Paper.lettersWidth(title, 20))), wide = Paper.lettersWidth(title, size), x = (w - wide) / 2, y = 37;
        crowded = y + size + 7 + parts.size() * 10 > floor((int) (g.guiHeight() / k));
        if (crowded) {
            written = null;
            return;
        }
        g.pose().pushPose();
        g.pose().scale(k, k, 1);
        RenderSystem.enableBlend();
        Paper.letters(g, title, x + 1, y + 1, size, alpha(0x14181E, a * .8f));
        Paper.letters(g, title, x, y, size, alpha(color, a));
        int ty = (int) (y + size + 5);
        for (String part : parts) {
            g.drawString(font, part, (w - font.width(part)) / 2, ty, alpha(0xFFFFFF, a), true);
            ty += 10;
        }
        written = new float[]{w / 2f - 130, y - 4, w / 2f + 130, ty + 2};
        g.pose().popPose();
    }

    static boolean boss(Minecraft mc) {
        return !((BossBars) mc.gui.getBossOverlay()).worldkeepers$events().isEmpty();
    }

    /** The name of a place. Only the newest one waits, and an empty one takes it back: the player has left. */
    static void area(JsonObject json) {
        boolean world = Content.flag(json, "world", false);
        NAMES.removeIf(n -> world || !Content.flag(n, "world", false));
        waited = 0;
        if (world) NAMES.addFirst(json);
        else if (!Content.str(json, "name", "").isEmpty()) NAMES.addLast(json);
    }

    /** Another world: whatever was about the old one is over. */
    static void arrive() {
        NAMES.clear();
        showing = null;
        said = "";
        titled = 0;
        Minecraft.getInstance().gui.clear();
        look();
    }

    static void look() {
        arrived = 0;
    }

    static boolean view() {
        return arrived < VIEW || Minecraft.getInstance().screen instanceof DifficultyScreen;
    }

    /** The view and the name of the world have the screen for themselves. */
    static boolean arriving() {
        return arrived < VIEW + 10 || arrived < SETTLED && (titled > 0 || world() != null);
    }

    /** The name of the world, while it waits or is on the screen. */
    private static JsonObject world() {
        JsonObject next = showing != null ? showing : NAMES.peek();
        return next != null && Content.flag(next, "world", false) ? next : null;
    }

    /** Two large texts never run into each other: a title waits for the view, for the name of the world, and for the name of a place that is on the screen. */
    static boolean hold(String title) {
        if (view()) return true;
        JsonObject name = showing != null ? showing : arrived < SETTLED ? world() : null;
        return name != null && !Content.str(name, "name", "").equals(title);
    }

    /** Where the last title or name of a place stood, and the gauge. */
    static float[] written;
    static float[] gauged;
    /** No room for the title, or for the name of a place. */
    static boolean crowded, stuck;

    /** The lower end of the room in the middle. */
    private static float floor(int h) {
        return h - (UiClient.lift() + 44) / scale();
    }

    static boolean naming() {
        return titled > 0 || showing != null;
    }

    /** How much larger than the game's own size we draw. A small GUI size must not make the text unreadable: 360 lines fill the height at least. */
    static float scale() {
        var window = Minecraft.getInstance().getWindow();
        double gui = window.getGuiScale();
        int size = UiOptions.now.size, least = size < 0 ? 1 : Math.round(window.getHeight() / 360f);
        return (float) (Math.max(least, gui + size) / gui);
    }

    /** Notes at the right edge: as readable as the rest, but never half as wide as the screen. */
    static float notes() {
        var window = Minecraft.getInstance().getWindow();
        double gui = window.getGuiScale();
        return (float) (Math.max(Math.round(window.getHeight() / 360f) + UiOptions.now.size, Math.ceil(gui * .6)) / gui);
    }

    static void tick(Minecraft mc) {
        if (waiting != null && mc.screen == null) {
            Runnable open = waiting;
            waiting = null;
            open.run();
            return;
        }
        questAge++;
        gaugeAge++;
        JsonObject q = UiClient.tracked();
        String now = q == null ? "" : signature(q);
        if (!now.equals(lastQuest)) {
            lastQuest = now;
            questAge = 0;
        }
        if (Math.abs(ClientFx.gauge - lastGauge) > .5f) {
            lastGauge = ClientFx.gauge;
            gaugeAge = 0;
        }
        gauge = Mth.lerp(.2f, gauge, ClientFx.gauge);
        if (showing != null && !(stuck && UiOptions.now.names) && ++nameAge > NAME_TICKS) showing = null;
        if (titled > 0) titled--;
        if (arrived < SETTLED && mc.screen == null) arrived++;
        saidAge++;
        if (++waited > 260) NAMES.clear();
        if (showing == null && !NAMES.isEmpty() && titled == 0 && arrived >= VIEW + 10 && (Content.flag(NAMES.peek(), "world", false) || UiClient.toasts == 0)) {
            JsonObject next = NAMES.poll();
            String name = Content.str(next, "name", "");
            if (!name.equals(said) || saidAge > 1200) {
                showing = next;
                if (Content.flag(next, "first", false)) Score.discovered(mc);
                nameAge = 0;
                said = name;
                saidAge = 0;
            }
        }
        Next.tick(mc, now);
        Score.tick(mc);
        combo(mc);
        heart(mc);
        numbers(mc);
    }

    private static void sound(Minecraft mc, String name, float volume) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(Sounds.get(name), 1, volume));
    }

    private static void combo(Minecraft mc) {
        comboAge++;
        boolean now = mc.player.swinging && mc.player.swingTime <= 1 && mc.player.getMainHandItem().getItem() instanceof Weapon;
        if (now && !swung) {
            comboStep = CombatClient.step;
            comboAge = 0;
        }
        swung = now;
    }

    /** The edge turns red below a third, and the heart is heard below a quarter. */
    private static void heart(Minecraft mc) {
        float part = mc.player.getHealth() / Math.max(1, mc.player.getMaxHealth());
        boolean low = UiOptions.now.lowHealth && mc.player.isAlive() && !mc.player.isCreative() && !mc.player.isSpectator();
        alarm = Mth.lerp(.15f, alarm, low ? Mth.clamp((.36f - part) / .24f, 0, 1) : 0);
        boolean beat = low && part < .25f;
        if (beat && heart == null) mc.getSoundManager().play(heart = new SimpleSoundInstance(Sounds.get("sfx.near_death").getLocation(), SoundSource.PLAYERS, .5f, 1, mc.level.random, true, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        else if (!beat && heart != null) {
            mc.getSoundManager().stop(heart);
            heart = null;
        }
    }

    /** The client sees the health of everybody near, so the numbers need nobody's help. */
    private static void numbers(Minecraft mc) {
        if (!UiOptions.now.numbers) {
            HEALTH.clear();
            return;
        }
        Map<Integer, Float> now = new HashMap<>();
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(32), e -> e != mc.player)) {
            float health = e.getHealth(), before = HEALTH.getOrDefault(e.getId(), health);
            now.put(e.getId(), health);
            // What a large creature shows is scaled down to the game's limit.
            double real = e instanceof WkMob m ? Math.max(1, m.def().health / m.getMaxHealth()) : 1, lost = (before - health) * real;
            if (lost < .5) continue;
            double r = e.getBbWidth() * .5 + .3, a = Math.random() * Math.PI * 2;
            ClientFx.number(e.position().add(Math.cos(a) * r, e.getBbHeight() * (.55 + Math.random() * .4), Math.sin(a) * r), String.valueOf(Math.round(lost)), lost >= e.getMaxHealth() * real * .12 ? 0xFFB02E : 0xF6F1E4);
        }
        HEALTH.clear();
        HEALTH.putAll(now);
    }

    private static String signature(JsonObject q) {
        StringBuilder s = new StringBuilder(Content.str(q, "id", ""));
        for (JsonObject step : UiClient.openSteps(q)) s.append(Content.str(step, "id", "")).append(Content.integer(step, "have", 0));
        return s.toString();
    }

    private static void render(GuiGraphics g, Minecraft mc, float partial) {
        float k = scale();
        int w = (int) (g.guiWidth() / k), h = (int) (g.guiHeight() / k);
        g.pose().pushPose();
        g.pose().scale(k, k, 1);
        RenderSystem.enableBlend();
        if (alarm > .02f) edge(g, w, h, partial);
        boolean bossBars = boss(mc);
        List<float[]> taken = new ArrayList<>();
        // What lay there in the frame before.
        if (covered > 7) taken.add(new float[]{0, 0, wide, covered});
        if (UiOptions.now.compass && !bossBars) taken.add(new float[]{w / 2f - 74, 0, w / 2f + 74, 30});
        if (written != null && naming()) taken.add(written);
        for (float[] b : UiClient.bubbles) taken.add(new float[]{(1 + b[0]) / 2 * w, (1 - b[3]) / 2 * h, (1 + b[2]) / 2 * w, (1 - b[1]) / 2 * h});
        float[] note = PaperToast.lies();
        if (note != null) taken.add(new float[]{note[0] / k, note[1] / k, w, note[3] / k});
        if (gauged != null) taken.add(gauged);
        gauged = null;
        float[] map = Next.map(mc);
        if (map != null) taken.add(new float[]{map[0] / k - 4, 0, w, map[3] / k + 16});
        Next.signs(g, mc, w, h, partial, taken);
        left = 7;
        wide = 0;
        // Under a page these would only be half seen.
        // In a narrow window tracker and hints stand where names are written, so they wait for those too.
        boolean named = w / 2 - 75 - 26 < 90 && naming(), arriving = arriving() || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen);
        if (arriving || named) left = 7;
        else if (Next.asked > 0 && Next.asked < Next.SHOW && Screenplay.rises() == 0) card(g, mc, w, h);
        else if (UiOptions.now.tracker) tracker(g, mc.font, w, h, bossBars);
        // The compass takes the middle 150 pixels, the bars of the bosses a little more.
        int room = Math.max(48, Math.min(190, w / 2 - (bossBars ? 93 : 75) - 26));
        boolean hint = !arriving && !named && Next.asked == 0 && Screenplay.rises() == 0 && Hints.showing();
        if (hint && room < 90) {
            left = Math.max(left, 36);
            room = w / 2 - 34;
        }
        if (hint) left = Hints.render(g, mc, 7, left, room);
        covered = left;
        if (hint) wide = Math.max(wide, room + 26);
        if (!bossBars) left = Math.max(left, h * 2 / 5);
        if (UiOptions.now.compass && !bossBars && !view() && (!arriving || arriving())) {
            top = new Rect2i((int) ((w / 2 - 74) * k), 0, (int) (148 * k), (int) Math.ceil(31 * k));
            compass(g, mc, w, partial);
        }
        if (UiOptions.now.gauge) gauge(g, mc.font, w, h, Math.max(map == null ? 0 : map[3] / k + 16, note == null ? 0 : note[3] / k));
        // Some places send their own title with the same words.
        if (UiOptions.now.names && showing != null && titled == 0) name(g, w, h, nameAge + partial);
        if (UiOptions.now.combo && comboAge < COMBO && mc.screen == null) pips(g, w, h, partial);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
    }

    private static int alpha(int rgb, float a) {
        return Math.max(8, (int) (a * 255)) << 24 | rgb & 0xFFFFFF;
    }

    // ---------------------------------------------------------------- body

    private static void edge(GuiGraphics g, int w, int h, float partial) {
        float beat = UiOptions.now.calm ? .7f : .62f + .38f * (float) Math.pow(.5 + .5 * Math.sin((Minecraft.getInstance().player.tickCount + partial) * .31), 3);
        int d = (int) (Math.min(w, h) * (.16f + .1f * alarm)), red = (int) (Mth.clamp(alarm * beat * .75f, 0, .8f) * 255) << 24 | 0xA8201A, none = 0x00A8201A;
        g.fillGradient(0, 0, w, d, red, none);
        g.fillGradient(0, h - d, w, h, none, red);
        // The game only blends downwards.
        for (int i = 0; i < d; i += 2) {
            int c = (int) (Mth.clamp(alarm * beat * .75f * (1 - i / (float) d) * .9f, 0, .8f) * 255) << 24 | 0xA8201A;
            g.fill(i, 0, i + 2, h, c);
            g.fill(w - i - 2, 0, w - i, h, c);
        }
    }

    /** Three marks above the crosshair fill up. The third one is the heavy hit. */
    private static void pips(GuiGraphics g, int w, int h, float partial) {
        float t = comboAge + partial, a = Mth.clamp((COMBO - t) / 8, 0, 1), pop = Mth.clamp(1 - t / 4, 0, 1);
        for (int i = 0; i < 3; i++) {
            boolean on = i <= comboStep, last = i == comboStep;
            float r = (i == 2 ? 3.4f : 2.4f) + (last && !UiOptions.now.calm ? pop * 2.2f : 0);
            g.pose().pushPose();
            g.pose().translate(w / 2f + (i - 1) * 9, h / 2f - 15, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(45));
            g.pose().scale(r / 4, r / 4, 1);
            g.fill(-5, -5, 5, 5, alpha(0x15181C, a * .55f));
            if (on) g.fill(-3, -3, 3, 3, alpha(comboStep == 2 ? 0xFFC24A : 0xF6F1E4, a));
            g.pose().popPose();
        }
    }

    // ---------------------------------------------------------------- quest

    private static int deep(List<String> steps, int room) {
        return steps.stream().mapToInt(s -> Paper.height(s, room - 12) + 3).sum();
    }

    /** "What now?" at full length, after the key or five idle minutes. */
    private static void card(GuiGraphics g, Minecraft mc, int w, int h) {
        JsonObject q = UiClient.tracked();
        Font font = mc.font;
        // Beside the compass, or in a narrow window under it.
        boolean beside = w / 2 - 75 - 26 >= 110;
        int room = Math.min(210, beside ? w / 2 - 75 - 26 : w - 40), x = 7, y = beside ? 7 : 36, ty = y + 9;
        float a = Mth.clamp(Math.min((Next.SHOW - Next.asked) / 6f, Next.asked / 14f), 0, 1);
        String name = q == null ? "Free" : Content.str(q, "name", "");
        List<String> all = q == null ? List.of("You have no task. Look at the map (" + UiClient.MAP.getTranslatedKeyMessage().getString() + "), or talk to somebody with an ! above the head.") : Next.lines(q);
        String where = q == null ? "" : Next.where(mc, UiClient.target()), more = q == null ? "" : "Press " + UiClient.NOW.getTranslatedKeyMessage().getString() + " again: the journal.";
        // Many things at once: the nearest at full length, the others by who and where, and what is left over is in the journal.
        List<String> steps = new ArrayList<>(all);
        List<Forge.Cost> missing = q == null ? List.of() : Pages.missing(parts(q, UiClient.openSteps(q)));
        if (!missing.isEmpty()) steps.set(0, steps.getFirst() + " Still missing: " + String.join(", ", missing.stream().map(c -> c.need() - Pages.have(c.item()) + " " + Pages.name(c.item())).toList()) + ".");
        // Wide enough to touch the hearts, it ends above them.
        int space = h - (y - 7) - (x + room + 16 > w / 2 - 95 ? 102 : 60) - (where.isEmpty() ? 0 : Paper.height(where, room - 14) + 15);
        if (q != null && deep(steps, room) > space) {
            List<JsonObject> open = UiClient.openSteps(q);
            for (int i = 1; i < steps.size(); i++) {
                String who = Next.brief(q, open.get(i));
                if (!who.isEmpty() && Paper.height(who, room - 12) < Paper.height(steps.get(i), room - 12)) steps.set(i, who);
            }
            int dropped = 0;
            while (steps.size() > 1 && deep(steps, room) + 13 > space) {
                steps.removeLast();
                dropped++;
            }
            if (dropped > 0) steps.add("And " + dropped + " more, see the journal.");
        }
        float size = Math.min(9, 9 * room / Math.max(1, Paper.lettersWidth(name, 9)));
        int tall = 42, wide = room;
        for (String s : steps) tall += Paper.height(s, room - 12) + 3;
        if (!where.isEmpty()) tall += Paper.height(where, room - 14) + (Next.gentle ? 4 : 15);
        g.setColor(1, 1, 1, a);
        Paper.panel(g, x, y, wide + 16, tall);
        g.setColor(1, 1, 1, 1);
        left = y + tall + 8;
        Hud.wide = x + wide + 24;
        if (a < .5f) return;
        Paper.letters(g, Next.gentle ? "In case you wondered" : "What now?", x + 10, ty, 6, Paper.RED);
        Paper.letters(g, name, x + 10, ty + 11, size, Paper.BLUE);
        ty += 25;
        for (String s : steps) {
            Paper.icon(g, "quest", x + 8, ty, 9, 0xFFFFFFFF);
            ty += Paper.text(g, s, x + 20, ty, room - 12, Paper.INK) + 3;
        }
        if (where.isEmpty()) return;
        Paper.icon(g, "arrow", x + 8, ty, 9, 0xFFFFFFFF);
        ty += Paper.text(g, where, x + 20, ty, room - 14, Paper.GOLD) + 3;
        if (!Next.gentle) Paper.line(g, more, x + 10, ty, room, Paper.FAINT);
    }

    /** A step in at most so many lines: all of it, or who and where and then as many whole sentences as fit. A sentence is never cut. */
    private static List<String> step(Font font, JsonObject quest, JsonObject s, int width, int most) {
        int need = Content.integer(s, "need", 1);
        String text = Content.str(s, "text", ""), count = need > 1 ? "  " + Content.integer(s, "have", 0) + "/" + need : "";
        List<String> best = wrap(font, text + count, width);
        String head = best.size() <= most ? "" : Next.brief(quest, s);
        if (head.isEmpty()) return best;
        best = wrap(font, head + count, width);
        String[] parts = text.split("(?<=[.!?]) ");
        for (int n = 1; n < parts.length; n++) {
            List<String> more = wrap(font, head + ". " + String.join(" ", List.of(parts).subList(0, n)) + count, width);
            if (more.size() <= most) best = more;
        }
        return best;
    }

    /** What the thing of the step one works on is made of. Empty when there is nothing to craft. */
    private static List<Forge.Cost> parts(JsonObject quest, List<JsonObject> steps) {
        for (JsonObject s : steps) {
            String thing = QuestPage.thing(quest, s);
            if (!thing.isEmpty() && Pages.have(thing) == 0) return Pages.parts(thing);
        }
        return List.of();
    }

    private static int cell(Font font, Forge.Cost c) {
        return font.width(Pages.have(c.item()) + "/" + c.need()) + 22;
    }

    private static void tracker(GuiGraphics g, Font font, int w, int h, boolean fight) {
        JsonObject q = UiClient.tracked();
        if (q == null) return;
        // In a fight it is as short as can be.
        float calm = fight ? 1 : Mth.clamp((questAge - 200) / 40f, 0, 1), a = 1 - calm * .12f;
        // The compass takes the middle 150 pixels.
        int room = w / 2 - (fight ? 93 : 75) - 26;
        // In a narrow window there is more room under it.
        boolean beside = room >= 90;
        room = Math.min(170, beside ? room : w / 2 - 34);
        List<JsonObject> steps = UiClient.openSteps(q);
        List<String> texts = new ArrayList<>();
        List<Boolean> first = new ArrayList<>();
        int share = steps.size() == 1 ? 9 : steps.size() < 4 ? 3 : 2;
        for (int most : new int[]{fight ? 1 : calm < 1 ? 99 : share, share, 1}) {
            if (!texts.isEmpty() && texts.size() * 10 <= h * 3 / 5) break;
            texts.clear();
            first.clear();
            for (JsonObject s : steps) {
                // The one the light leads to is written out, the others by who and where.
                List<String> lines = step(font, q, s, room - 9, most == share && !fight && Next.leads(s) ? 99 : most);
                for (int i = 0; i < lines.size(); i++) first.add(i == 0);
                texts.addAll(lines);
            }
        }
        // Eight things in any order, in a small window: whole steps go, and it says so.
        int more = 0;
        while (texts.size() * 10 > h * 3 / 5 && first.lastIndexOf(true) > 0) {
            int from = first.lastIndexOf(true);
            texts.subList(from, texts.size()).clear();
            first.subList(from, first.size()).clear();
            more++;
        }
        if (more > 0) for (String line : wrap(font, "And " + more + " more in the journal", room - 9)) {
            texts.add(line);
            first.add(false);
        }
        boolean title = calm < 1;
        int width = title ? Math.round(Math.min(room, Paper.lettersWidth(Content.str(q, "name", ""), 7))) : 0;
        for (String t : texts) width = Math.max(width, font.width(t) + 9);
        // In a fight nobody crafts.
        List<Forge.Cost> parts = fight || steps.isEmpty() ? List.of() : parts(q, steps);
        List<Forge.Cost> missing = Pages.missing(parts);
        int cells = 0, rows = missing.isEmpty() ? 0 : 1, all = parts.size() - missing.size();
        for (Forge.Cost c : missing) {
            int cell = cell(font, c);
            if (cells > 0 && cells + cell > room - 9) {
                width = Math.max(width, cells + 9);
                cells = 0;
                rows++;
            }
            cells += cell;
        }
        width = Math.max(width, cells + 9);
        boolean ready = !parts.isEmpty() && missing.isEmpty();
        if (ready) width = Math.max(width, font.width("You have all of it") + 21);
        int height = texts.size() * 10 + (title ? 13 : 0) + 7 + rows * 16 + (ready ? 12 : 0), x = 7, y = beside ? 7 : 36;
        Paper.slip(g, x, y, width + 14, height, a * .94f);
        left = y + height + 8;
        wide = x + width + 22;
        int ty = y + 5;
        if (title) {
            String name = Content.str(q, "name", "");
            float size = Math.min(7, 7 * room / Math.max(1, Paper.lettersWidth(name, 7)));
            Paper.letters(g, name, x + 7, ty + (7 - size) / 2, size, alpha(Paper.BLUE, a * (1 - calm)));
            ty += 13;
        }
        for (int i = 0; i < texts.size(); i++) {
            if (first.get(i)) Paper.icon(g, "quest", x + 5, ty, 8, alpha(0xFFFFFF, a));
            g.drawString(font, texts.get(i), x + 16, ty, Paper.INK, false);
            ty += 10;
        }
        if (ready) {
            Paper.icon(g, "check", x + 15, ty, 9, 0xFFFFFFFF);
            g.drawString(font, "You have all of it", x + 28, ty + 1, 0xFF2E6B34, false);
        }
        int cx = 0;
        for (Forge.Cost c : missing) {
            int cell = cell(font, c);
            if (cx > 0 && cx + cell > room - 9) {
                cx = 0;
                ty += 16;
            }
            Doll.item(g, Pages.stack(c.item()), x + 22 + cx, ty + 7, 14, 0, false);
            g.drawString(font, Pages.have(c.item()) + "/" + c.need(), x + 31 + cx, ty + 4, Paper.INK, false);
            cx += cell;
        }
        if (questAge < 24) {
            float f = 1 - questAge / 24f;
            g.fill(x + 3, y + height - 3, x + 3 + (int) ((width + 8) * (1 - f * f)), y + height - 2, alpha(Paper.RED, 1));
        }
    }

    static List<String> wrap(Font font, String text, int width) {
        return font.getSplitter().splitLines(text, width, net.minecraft.network.chat.Style.EMPTY).stream().map(net.minecraft.network.chat.FormattedText::getString).toList();
    }

    // ---------------------------------------------------------------- compass

    private static void compass(GuiGraphics g, Minecraft mc, int w, float partial) {
        int half = 68, cx = w / 2, y = 5, h = 12;
        float yaw = Mth.wrapDegrees(mc.player.getViewYRot(partial));
        g.fill(cx - half, y, cx + half, y + h, 0xC8EFE9DC);
        g.fill(cx - half - 4, y, cx + half + 4, y + 1, 0xE02F5D8C);
        g.fill(cx - half - 4, y + h - 1, cx + half + 4, y + h, 0xE02F5D8C);
        for (int d = 0; d < 360; d += 15) {
            float off = Mth.wrapDegrees(d - yaw);
            if (Math.abs(off) > 66) continue;
            int x = Math.round(cx + off);
            if (d % 90 == 0) {
                String s = d == 0 ? "S" : d == 90 ? "W" : d == 180 ? "N" : "E";
                if (Math.abs(off) < 63) g.drawString(mc.font, s, x - 2, y + 2, d == 180 ? Paper.RED : Paper.INK, false);
            } else g.fill(x, y + h - (d % 45 == 0 ? 6 : 4), x + 1, y + h - 1, 0x902F5D8C);
        }
        String here = UiClient.here();
        UiClient.Target goal = UiClient.target(), t = Next.walk();
        MapStore.Goal mine = MapStore.goal, aim = MapStore.aim;
        JsonObject map = Content.obj(Content.obj(UiClient.map, "maps"), here);
        for (JsonObject s : Content.objects(map, "sites")) {
            int sx = UiClient.side(here, Content.integer(s, "x", 0)), sz = Content.integer(s, "z", 0);
            double far = Math.hypot(sx - mc.player.getX(), sz - mc.player.getZ());
            if (!Content.flag(s, "found", false) || far > 260 || far < 12 || t != null && Math.abs(t.x() - sx) + Math.abs(t.z() - sz) < 8 || aim != null && Math.abs(aim.x() - sx) + Math.abs(aim.z() - sz) < 8) continue;
            float off = toward(mc, sx, sz, yaw);
            if (Math.abs(off) < 62) Paper.icon(g, Content.str(s, "icon", "tower"), cx + off - 4, y + 2, 8, alpha(0xFFFFFF, .85f - (float) far / 520));
        }
        for (var e : UiClient.others) {
            JsonObject o = e.getAsJsonObject();
            if (!Content.str(o, "ns", "").equals(here) || Content.str(o, "id", "").equals(mc.player.getUUID().toString())) continue;
            float off = toward(mc, Content.integer(o, "x", 0), Content.integer(o, "z", 0), yaw);
            if (Math.abs(off) < 62) Paper.icon(g, "person", cx + off - 4, y + 2, 8, 0xFFFFFFFF);
        }
        g.fill(cx, y - 2, cx + 1, y + 2, Paper.RED);
        if (goal == null && mine == null) return;
        String label = goal == null || goal.ns().equals(here) ? "" : "in " + UiClient.worldName(goal.ns());
        if (t != null) {
            float off = Mth.clamp(toward(mc, t.x(), t.z(), yaw), -half + 4, half - 4);
            Paper.icon(g, t.quest() ? "quest" : "pin", cx + off - 5, y + 1, 10, 0xFFFFFFFF);
            if (label.isEmpty()) label = far(mc, t.distance(mc), t.y());
        }
        if (aim != null) {
            float off = Mth.clamp(toward(mc, aim.x(), aim.z(), yaw), -half + 5, half - 5);
            int left = Math.round(cx + off) - 6;
            g.fill(left - 1, y - 1, left + 13, y + h + 1, Paper.INK);
            g.fill(left, y, left + 12, y + h, 0xFF000000 | aim.rgb());
            Paper.icon(g, aim.icon(), left, y, 12, 0xFFFFFFFF);
            label = aim.name() + ", " + far(mc, Math.hypot(aim.x() + .5 - mc.player.getX(), aim.z() + .5 - mc.player.getZ()), aim.y());
        } else if (mine != null) label = mine.name() + ", in " + UiClient.worldName(mine.ns());
        if (label.isEmpty()) return;
        int lw = Math.min(half * 2, mc.font.width(label));
        g.fill(cx - lw / 2 - 4, y + h, cx + lw / 2 + 4, y + h + 11, 0xB0EFE9DC);
        Paper.centered(g, label, cx - lw / 2, y + h + 1, lw, Paper.INK);
    }

    private static String far(Minecraft mc, double far, int y) {
        int dy = y - mc.player.getBlockY();
        return far < 6 && Math.abs(dy) < 5 ? "here" : Math.round(far) + " m" + (far < 60 && Math.abs(dy) > 7 ? dy > 0 ? ", up" : ", down" : "");
    }

    private static float toward(Minecraft mc, double x, double z, float yaw) {
        return Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-(x + .5 - mc.player.getX()), z + .5 - mc.player.getZ())) - yaw);
    }

    // ---------------------------------------------------------------- the world's own bar

    private static void gauge(GuiGraphics g, Font font, int w, int h, float under) {
        JsonObject j = Content.obj(Content.world(UiClient.here()), "gauge");
        if (j.size() == 0) return;
        float low = (float) Content.num(j, "low", 0), high = (float) Content.num(j, "high", 100), f = Mth.clamp((gauge - low) / Math.max(1, high - low), 0, 1);
        List<String> colors = Content.strings(j, "colors"), words = Content.strings(j, "text");
        int bar = 76, x = w - 15, y = Math.max(h / 2 - bar / 2 - 12, Math.min((int) under + 17, h - bar - 4)), third = Math.min(2, (int) (f * 3));
        // Where a world begins is not an alarm.
        boolean extreme = third != 1 && third != Math.min(2, (int) ((Content.num(j, "start", low) - low) / Math.max(1, high - low) * 3));
        float a = gaugeAge < 160 || extreme ? 1 : Math.max(.45f, 1 - (gaugeAge - 160) / 40f);
        int c0 = alpha(Content.color(at(colors, 0), 0x5AA0FF), a), c1 = alpha(Content.color(at(colors, 1), 0xE0E0E0), a), c2 = alpha(Content.color(at(colors, 2), 0xFF7040), a);
        g.fill(x - 2, y - 2, x + 9, y + bar + 2, alpha(Paper.PAPER, a * .9f));
        g.fillGradient(x, y, x + 7, y + bar / 2, c2, c1);
        g.fillGradient(x, y + bar / 2, x + 7, y + bar, c1, c0);
        g.renderOutline(x - 2, y - 2, 11, bar + 4, alpha(Paper.BLUE, a));
        for (int i = 1; i < 6; i++) g.fill(x + (i % 2 == 0 ? 3 : 5), y + bar * i / 6, x + 7, y + bar * i / 6 + 1, alpha(Paper.INK, a * .5f));
        int my = y + Math.round((1 - f) * (bar - 1));
        g.fill(x - 5, my - 1, x + 9, my + 2, alpha(Paper.INK, a));
        g.fill(x - 4, my, x + 8, my + 1, alpha(Paper.WHITE, a));
        String what = Content.str(j, "name", "");
        gauged = new float[]{w - font.width(what) - 11, y - 17, w, y + bar + 4};
        g.fill(w - font.width(what) - 9, y - 15, w - 4, y - 4, alpha(Paper.PAPER, a * .85f));
        g.drawString(font, what, w - font.width(what) - 6, y - 13, alpha(Paper.BLUE, a), false);
        String word = ClientFx.gaugeNote.isEmpty() ? at(words, third) : ClientFx.gaugeNote;
        if (word.isEmpty()) return;
        int ww = font.width(word), wy = Mth.clamp(my - 4, y, y + bar - 8);
        g.fill(x - ww - 13, wy - 2, x - 6, wy + 9, alpha(Paper.PAPER, a * .85f));
        gauged[0] = Math.min(gauged[0], x - ww - 15);
        g.drawString(font, word, x - ww - 10, wy, alpha(extreme ? Paper.RED : Paper.INK, a), false);
    }

    private static String at(List<String> list, int i) {
        return i < list.size() ? list.get(i) : "";
    }

    // ---------------------------------------------------------------- names of places

    private static void name(GuiGraphics g, int w, int h, float t) {
        String name = Content.str(showing, "name", ""), line = Content.str(showing, "line", "");
        boolean world = Content.flag(showing, "world", false);
        float size = world ? 22 : 15, wide = Paper.lettersWidth(name, size);
        size = Math.min(size, size * free(w) / Math.max(1, wide));
        wide = Paper.lettersWidth(name, size);
        Font font = Minecraft.getInstance().font;
        List<String> parts = line.isEmpty() ? List.of() : wrap(font, line, free(w));
        // Somebody speaks or a sheet lies there: then it stands higher, and without any room it waits.
        float a = Mth.clamp((NAME_TICKS - t) / 18, 0, 1), x = (w - wide) / 2, y = Math.min(Math.max(h * .19f, 76), floor(h) - size - 8 - parts.size() * 10);
        stuck = y < 37;
        if (stuck) {
            written = null;
            return;
        }
        String shown = name.substring(0, Mth.clamp((int) (t / 18 * name.length()) + 1, 0, name.length()));
        Paper.letters(g, shown, x + 1, y + 1, size, alpha(0x14181E, a * .75f));
        Paper.letters(g, shown, x, y, size, alpha(Paper.WHITE, a));
        float draw = Mth.clamp(t / 20, 0, 1), under = y + size + 5;
        int x0 = (int) (w / 2f - (wide / 2 + 14) * draw), x1 = (int) (w / 2f + (wide / 2 + 14) * draw);
        g.fill(x0, (int) under, x1, (int) under + 1, alpha(0x9CC4E6, a));
        written = new float[]{w / 2f - 130, y - 4, w / 2f + 130, under + 3};
        if (line.isEmpty()) return;
        int ty = (int) under + 5, fade = alpha(0xFFFFFF, a * Mth.clamp((t - 14) / 10, 0, 1));
        for (String part : parts) {
            g.drawString(font, part, (w - font.width(part)) / 2, ty, fade, true);
            ty += 10;
        }
        written = new float[]{w / 2f - 130, y - 4, w / 2f + 130, ty + 2};
    }
}
