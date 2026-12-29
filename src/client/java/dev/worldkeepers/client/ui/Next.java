package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.mob.Screenplay;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.portal.Portals;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** "What now?": the next step, where it is, how to get there, and the light that stands on it. */
final class Next {
    static final int SHOW = 240, IDLE = 20 * 60 * 5;
    private static final String[] WINDS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
    /** Ticks the large note stays, and whether the player asked for it or stood still. */
    static int asked;
    static boolean gentle;
    private static int quiet;
    private static double nearest = Double.MAX_VALUE;
    private static String key = "";

    private Next() {}

    /** The key. Again while it is open: the page in the journal. */
    static void ask(Minecraft mc) {
        if (asked > 0 && !gentle) {
            asked = 0;
            mc.setScreen(JournalScreen.at("QUESTS", Content.str(StoryClient.state, "tracked", "")));
            return;
        }
        if (UiClient.unfollowed()) {
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("You aren't following a quest. Press " + UiClient.JOURNAL.getTranslatedKeyMessage().getString() + " to pick one."), true);
            return;
        }
        if (UiClient.tracked() == null) follow();
        quiet = 0;
        if (UiClient.tracked() == null) {
            // Nothing is open. The server knows who has something new, and says so in a note.
            StoryClient.stuck();
            return;
        }
        asked = SHOW;
        gentle = false;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(Sounds.get("sfx.map_ping"), 1, .6f));
    }

    static void show() {
        if (UiClient.tracked() == null) return;
        asked = SHOW;
        gentle = false;
    }

    /** Nothing is tracked, but something is open: the story first. */
    private static void follow() {
        JsonObject best = null;
        for (JsonObject q : Content.objects(StoryClient.state, "quests")) {
            if (Content.str(q, "state", "").equals("done")) continue;
            if (best == null || Content.str(q, "cat", "").equals("main") && !Content.str(best, "cat", "").equals("main")) best = q;
        }
        if (best == null) return;
        String id = Content.str(best, "id", "");
        StoryClient.track(id);
        StoryClient.state.addProperty("tracked", id);
    }

    /** Main quests that are open, to notice when one is added. -1: just arrived. */
    private static int open = -1;

    static void arrive() {
        open = -1;
        goals = List.of();
        offers = Map.of();
        lands = people = List.of();
        MapStore.aim = null;
    }

    /** On arrival, and when a story begins, the story of this world is the one to follow. What the player picks after that stays. */
    static void follow(Minecraft mc) {
        if (mc.player.tickCount % 10 != 0) return;
        String here = UiClient.here();
        JsonObject best = null;
        int n = 0;
        for (JsonObject q : Content.objects(StoryClient.state, "quests")) {
            if (Content.str(q, "state", "").equals("done") || !Content.str(q, "cat", "").equals("main")) continue;
            n++;
            UiClient.Target t = UiClient.questTarget(q);
            if (t != null && t.ns().equals(here)) best = q;
        }
        boolean news = n > open;
        open = n;
        JsonObject now = UiClient.tracked();
        if (!news || best == null || UiClient.unfollowed() || now != null && !Content.str(now, "cat", "").equals("main")) return;
        UiClient.Target t = now == null ? null : UiClient.questTarget(now);
        if (now != null && (t == null || t.ns().equals(here))) return;
        String id = Content.str(best, "id", "");
        StoryClient.track(id);
        StoryClient.state.addProperty("tracked", id);
    }

    static void tick(Minecraft mc, String signature) {
        // The card waits until the title has gone.
        if (asked > 0 && !(asked == SHOW && Hud.naming()) && Screenplay.rises() == 0) asked--;
        if (mc.player.tickCount % 4 == 0) look(mc);
        UiClient.Target t = UiClient.target();
        double far = t == null || !t.ns().equals(UiClient.here()) ? Double.MAX_VALUE : t.distance(mc);
        boolean busy = !key.equals(signature) || mc.screen != null || mc.player.hurtTime > 0 || Hud.boss(mc);
        // Somebody who walks towards it does not need to be told.
        if (busy || far < nearest - 16) {
            key = signature;
            nearest = far;
            if (mc.screen == null) quiet = 0;
            return;
        }
        if (++quiet < IDLE) return;
        quiet = 0;
        nearest = Double.MAX_VALUE;
        if (!UiOptions.now.hints || asked > 0 || UiClient.tracked() == null) return;
        asked = SHOW;
        gentle = true;
    }

    // ---------------------------------------------------------------- words

    /** "210 m north-east, up, at Stoke", or the way into another world. */
    static String where(Minecraft mc, UiClient.Target t) {
        if (t == null) return "No fixed place. The text says how.";
        String here = UiClient.here();
        if (!t.ns().equals(here)) return "In " + UiClient.worldName(t.ns()) + ". " + way(here, t.ns());
        double dx = t.x() + .5 - mc.player.getX(), dz = t.z() + .5 - mc.player.getZ(), far = Math.hypot(dx, dz);
        int dy = t.y() - mc.player.getBlockY();
        String high = Math.abs(dy) > 7 ? dy > 0 ? dy + " m up" : -dy + " m down" : "";
        if (far < 7) return high.isEmpty() ? "Right here." : "Right here, " + high + ".";
        String wind = WINDS[Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8)], at = site(t);
        return Math.round(far) + " m " + wind + (high.isEmpty() ? "" : ", " + high) + (at.isEmpty() ? "" : ", " + at) + ".";
    }

    private static String site(UiClient.Target t) {
        String best = "";
        double near = 60;
        for (JsonObject s : Content.objects(Content.obj(Content.obj(UiClient.map, "maps"), t.ns()), "sites")) {
            double d = Math.hypot(UiClient.side(t.ns(), Content.integer(s, "x", 0)) - t.x(), Content.integer(s, "z", 0) - t.z());
            if (!Content.flag(s, "found", false) || d >= near || Content.str(s, "name", "").isEmpty()) continue;
            near = d;
            best = "near " + Content.str(s, "name", "");
        }
        return best;
    }

    private static String way(String here, String to) {
        Portals.Frame f = door(here, to);
        if (f == null) return "";
        if (at(here, f) != null) return "Go through " + low(f.name()) + ", see the compass.";
        return (here.equals(f.home()) ? "Build " : "Find or build ") + low(f.name()) + ". The journal shows how, on the page Portals.";
    }

    private static String low(String name) {
        return name.startsWith("The ") ? "the " + name.substring(4) : name;
    }

    /** The portal of this world that is the first one on the way to another world, or null. */
    static Portals.Frame door(String here, String to) {
        Map<String, Portals.Frame> first = new HashMap<>();
        Deque<String> todo = new ArrayDeque<>(List.of(to));
        while (!todo.isEmpty() && !first.containsKey(here)) {
            String w = todo.poll();
            for (Portals.Frame f : Portals.FRAMES) {
                List<String> ends = new ArrayList<>(List.of(f.home()));
                f.keys().forEach(k -> ends.add(k.to()));
                if (ends.contains(w)) for (String e : ends) if (!e.equals(to) && first.putIfAbsent(e, f) == null) todo.add(e);
            }
        }
        return first.get(here);
    }

    /** Where the lit portal of this kind stands in a world, or null. */
    private static int[] at(String ns, Portals.Frame f) {
        String at = PortalPage.lit(ns, f);
        return at == null || !at.matches("-?\\d{1,8} -?\\d{1,8} -?\\d{1,8}") ? null : Arrays.stream(at.split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    /** An open step in this world. who: the person or creature it is about, once it is in sight. */
    record Goal(UiClient.Target at, String name, Entity who) {
        Vec3 pos(float partial) {
            return who == null ? new Vec3(at.x() + .5, at.y(), at.z() + .5) : who.getPosition(partial);
        }

        double far(Minecraft mc) {
            Vec3 p = pos(1);
            return Math.hypot(p.x - mc.player.getX(), p.z - mc.player.getZ());
        }
    }

    /** Every goal in this world, the one to walk to first. */
    static List<Goal> goals = List.of();
    /** People with something new to say, by the sign above them. */
    private static Map<Entity, String> offers = Map.of();

    /** Five times a second is enough: who is a goal, and where they have gone. */
    static void look(Minecraft mc) {
        Map<String, Entity> near = new HashMap<>();
        Map<Entity, String> news = new HashMap<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof WkMob m) || !m.isAlive()) continue;
            near.merge(m.contentId(), e, (a, b) -> a.distanceToSqr(mc.player) <= b.distanceToSqr(mc.player) ? a : b);
            String mark = e instanceof WkNpc ? StoryClient.mark(m.contentId()) : "";
            if (!mark.isEmpty()) news.put(e, mark);
        }
        List<Goal> out = new ArrayList<>();
        JsonObject quest = UiClient.tracked();
        if (quest != null) for (JsonObject step : UiClient.openSteps(quest)) {
            String id = creature(quest, step), label = Content.str(step, "label", "");
            Entity who = near.get(id);
            UiClient.Target t = UiClient.stepTarget(quest, step);
            if (who == null && (t == null || !t.ns().equals(UiClient.here()))) continue;
            if (who != null) t = new UiClient.Target(Content.str(step, "text", ""), UiClient.here(), who.getBlockX(), who.getBlockY(), who.getBlockZ(), true);
            Goal goal = new Goal(t, who != null && !(who instanceof WkNpc) ? who.getName().getString() : label.isEmpty() ? name(id, t) : label, who);
            if (out.stream().noneMatch(o -> o.pos(1).distanceToSqr(goal.pos(1)) < 4)) out.add(goal);
        }
        if (out.isEmpty()) {
            UiClient.Target t = gate(UiClient.target());
            if (t != null) out.add(new Goal(t, t.name(), null));
        }
        // The light does not jump to and fro between two that are equally far.
        Goal old = goals.isEmpty() ? null : goals.getFirst();
        out.sort(Comparator.comparingDouble(o -> o.far(mc) - (old != null && o.name.equals(old.name) && o.at.name().equals(old.at.name()) ? 6 : 0)));
        for (Goal o : out) news.remove(o.who);
        goals = out;
        offers = news;
        String here = UiClient.here();
        people = MapStore.people(here).stream().map(l -> {
            Entity e = near.get(l.key().substring(4));
            return e == null ? l : new MapStore.Land(l.key(), l.icon(), l.size(), l.name(), e.getBlockX(), e.getBlockY(), e.getBlockZ(), false, false, l.note());
        }).sorted(Comparator.comparingDouble(l -> Math.hypot(l.x() - mc.player.getX(), l.z() - mc.player.getZ()))).toList();
        // Once they have told it, nobody has to be led there any more.
        if (MapStore.goal != null && MapStore.goal.key().startsWith("npc:") && MapStore.goal.ns().equals(here) && !Content.objects(StoryClient.state, "quests").isEmpty() && people.stream().noneMatch(l -> l.key().equals(MapStore.goal.key()))) {
            MapStore.goal = null;
            dev.worldkeepers.client.travel.TravelClient.goal(null);
        }
        lands = MapStore.lands(here).stream().filter(l -> !l.icon().equals("question")).sorted(Comparator.comparingDouble(l -> Math.hypot(l.x() - mc.player.getX(), l.z() - mc.player.getZ()))).toList();
        MapStore.aim = aim(here);
    }

    /** Landmarks of this world the player has seen, the nearest first. */
    private static List<MapStore.Land> lands = List.of();
    /** Everybody in this world with something new, the nearest first. */
    private static List<MapStore.Land> people = List.of();

    private static MapStore.Goal aim(String here) {
        MapStore.Goal o = MapStore.goal;
        UiClient.Target t = o == null ? null : gate(new UiClient.Target(o.name(), o.ns(), UiClient.side(o.ns(), o.x()), o.y(), o.z(), false));
        if (t == null) return null;
        String icon = o.ns().equals(here) ? lands.stream().filter(l -> l.key().equals(o.key())).map(MapStore.Land::icon).findFirst().orElse(o.icon()) : "gate";
        return new MapStore.Goal(o.key(), t.name(), here, t.x(), t.y(), t.z(), icon, o.rgb());
    }

    /** Whom a step is about. The pin of a fight is often only the place. */
    private static String creature(JsonObject quest, JsonObject step) {
        String pin = Content.str(step, "pin", ""), goal = "";
        for (JsonObject s : Content.objects(Content.get("quests", Content.str(quest, "id", "")), "steps")) if (Content.str(s, "id", "").equals(Content.str(step, "id", ""))) goal = Content.str(s, "goal", "");
        return goal.startsWith("talk:") || goal.startsWith("boss:") || goal.startsWith("kill:") ? goal.substring(5).replaceFirst("\\*\\d+$", "") : goal.startsWith("bring:") && goal.contains(">") ? goal.substring(goal.indexOf('>') + 1) : pin;
    }

    /** The name of a person, a creature or a place, "" if it has none. */
    private static String name(String id, UiClient.Target t) {
        for (String kind : new String[]{"npcs", "mobs", "sites"}) {
            JsonObject o = Content.get(kind, id);
            if (o != null && !Content.str(o, "name", "").isEmpty()) return Content.str(o, "name", "");
        }
        return t == null ? "" : site(t).replaceFirst("^near ", "");
    }

    /** A step in a few words: who and where. "" when neither has a name. */
    static String brief(JsonObject quest, JsonObject step) {
        UiClient.Target t = UiClient.stepTarget(quest, step);
        String label = Content.str(step, "label", ""), who = label.isEmpty() ? name(creature(quest, step), t) : label, at = t == null ? "" : site(t).replaceFirst("^near ", "");
        return who.isEmpty() || at.isEmpty() || who.equals(at) ? who.isEmpty() ? at : who : who + ", " + at;
    }

    /** The step the light stands on. */
    static boolean leads(JsonObject step) {
        return !goals.isEmpty() && goals.getFirst().at.name().equals(Content.str(step, "text", ""));
    }

    static boolean marked(Entity e) {
        for (Goal o : goals) if (o.who == e) return shown(Minecraft.getInstance());
        return false;
    }

    /** Where to walk now. Null when nobody knows. */
    static UiClient.Target walk() {
        return goals.isEmpty() ? gate(UiClient.target()) : goals.getFirst().at;
    }

    /** The goal itself, or the portal towards it. */
    private static UiClient.Target gate(UiClient.Target t) {
        String here = UiClient.here();
        if (t == null || t.ns().equals(here)) return t;
        Portals.Frame f = door(here, t.ns());
        int[] at = f == null ? null : at(here, f);
        return at == null ? null : new UiClient.Target("To " + UiClient.worldName(t.ns()), here, UiClient.side(here, at[0]), at[1], at[2], t.quest());
    }

    // ---------------------------------------------------------------- the light

    private static final int QUEST = 0xFFC24A, OWN = 0xE86A50, NEWS = 0x8FC7F2;

    /** From the world to the screen, as the last frame saw it. */
    private static Matrix4f view;
    private static Vec3 eye = Vec3.ZERO;

    static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = ctx.matrixStack();
        eye = ctx.camera().getPosition();
        view = new Matrix4f(ctx.projectionMatrix()).mul(ctx.positionMatrix());
        // Whoever navigates somewhere has the one light there, see TravelClient.
        if (pose == null || goals.isEmpty() || MapStore.aim != null || !shown(mc) || mc.screen instanceof PauseScreen) return;
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false), time = mc.level.getGameTime() % 24000 + partial;
        Goal o = goals.getFirst();
        Vec3 at = o.pos(partial).subtract(eye);
        // Beyond the drawn world it stands at the edge, in the same direction.
        double far = Math.max(.01, Math.hypot(at.x, at.z)), k = Math.min(1, mc.options.getEffectiveRenderDistance() * 16 * .9 / far);
        // It would lie on the words of whoever speaks.
        if (o.who != null && far < 32 && UiClient.speaks.test(o.who.getId())) return;
        light(pose, mc.renderBuffers().bufferSource(), at.multiply(k, 1, k), far * k, o.who == null ? 0 : o.who.getBbHeight() + .3, o.at.quest() ? QUEST : OWN, UiOptions.now.calm ? 1 : .9f + .1f * Mth.sin(time * .09f));
    }

    /** The light, the signs and the outline. */
    private static boolean shown(Minecraft mc) {
        return mc.player != null && mc.level != null && !mc.options.hideGui && !Hud.view() && (asked > 0 || UiOptions.now.marker && !Hud.boss(mc));
    }

    private static void light(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 at, double far, double from, int color, float breath) {
        // Near by the sign and the outline show who it is, and the light would only lie over the view.
        float a = breath * Mth.clamp((float) (far - 1) / 6, 0, 1) * .75f + breath * Mth.clamp((float) (far - 1) / 12, 0, 1) * .25f;
        if (a <= .01f) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        Matrix4f m = pose.last().pose();
        // Seen from the side it always has the same width.
        float sx = (float) (-at.z / far), sz = (float) (at.x / far), wide = (float) Math.max(.2, far * .006);
        VertexConsumer v = buffers.getBuffer(RenderType.debugQuads());
        for (float[] layer : new float[][]{{3.2f, .26f}, {1.8f, .42f}, {.7f, .95f}}) {
            // Each layer a little nearer than the one before, or they flicker through each other.
            pose.translate(-at.x * .004, 0, -at.z * .004);
            float w = wide * layer[0], c = a * layer[1], y = (float) from;
            int rgb = layer[0] < 1 ? 0xFFF6DC : color;
            strip(v, m, sx * w, sz * w, y, 40, rgb, c, c);
            strip(v, m, sx * w, sz * w, 40, 140, rgb, c, 0);
        }
        buffers.endBatch(RenderType.debugQuads());
        pose.popPose();
    }

    // ---------------------------------------------------------------- the signs

    /** The signs are drawn on the screen and not in the world: as sharp as all other text, over walls and crowds, and never cut by the edge. taken: where notes of ours lie. */
    static void signs(GuiGraphics g, Minecraft mc, int w, int h, float partial, List<float[]> taken) {
        if (view == null || mc.level == null || mc.screen != null && !(mc.screen instanceof ChatScreen)) return;
        float bob = UiOptions.now.calm ? 0 : Mth.sin((mc.level.getGameTime() % 24000 + partial) * .16f) * 2;
        List<float[]> full = new ArrayList<>(taken);
        if (shown(mc)) for (int i = 0; i < goals.size(); i++) {
            Goal o = goals.get(i);
            Vec3 at = o.pos(partial).add(0, o.who == null ? 1.5 : o.who.getBbHeight() + (UiClient.speaks.test(o.who.getId()) ? 1.9 : .75), 0);
            List<String> lines = new ArrayList<>(o.name.isEmpty() ? List.of() : Hud.wrap(mc.font, o.name, 130));
            lines.add(Math.round(o.far(mc)) + " m");
            sign(g, mc.font, at, "!", lines, o.at.quest() ? QUEST : OWN, i == 0 ? 13 : 9, i == 0, bob, w, h, full);
        }
        if (Hud.view() || Hud.boss(mc)) return;
        offers.forEach((e, mark) -> {
            double far = e.distanceTo(mc.player);
            if (!e.isRemoved() && far < 32 && !UiClient.speaks.test(e.getId())) sign(g, mc.font, e.getPosition(partial).add(0, e.getBbHeight() + .75, 0), mark, far < 10 ? List.of(e.getName().getString()) : List.of(), NEWS, 8, false, bob * .5f, w, h, full);
        });
        for (var some : UiClient.NOTES) for (UiClient.Note n : some.get()) {
            if (n.at().distanceTo(eye) < 12 && mc.level.clip(new ClipContext(eye, n.at(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS) sign(g, mc.font, n.at(), "", n.lines(), NEWS, 0, false, 0, w, h, full);
        }
    }

    /** first: the one goal that is never lost. Out of view it waits at the edge, on the side to turn to. */
    private static void sign(GuiGraphics g, Font font, Vec3 to, String mark, List<String> lines, int color, int r, boolean first, float bob, int w, int h, List<float[]> taken) {
        Vec3 d = to.subtract(eye);
        Vector4f p = view.transform(new Vector4f((float) d.x, (float) d.y, (float) d.z, 1));
        float x = (p.x / p.w + 1) / 2 * w, y = (1 - p.y / p.w) / 2 * h;
        int side = p.w > .05f && x > 4 && x < w - 4 ? 0 : (p.w > 0 ? x > w / 2f : p.x > 0) ? 1 : -1;
        if (side != 0 && !first || !first && (y < -20 || y > h + 20)) return;
        if (side != 0) lines = lines.subList(lines.size() - 1, lines.size());
        float half = Math.max(r + 1, lines.stream().mapToInt(font::width).max().orElse(0) / 2f + 5), text = lines.isEmpty() ? 0 : lines.size() * 10 + 4, tall = text + r * 2 + 10;
        x = Mth.clamp(x, half + 4, w - half - 4);
        if (side != 0) {
            x = side < 0 ? half + 12 : w - half - 12;
            y = side < 0 ? h * .52f : h * .74f;
        }
        // Above the sheet of whoever speaks.
        int said = UiClient.lift();
        float low = said > 0 ? h - (said + 40) / Hud.scale() : h - 40;
        // The chat is 320 wide.
        float over = UiClient.chat > 0 && x - half < 330 / Hud.scale() ? UiClient.chat / Hud.scale() - 3 : h;
        y = Mth.clamp(y, tall + 4, Math.max(tall + 4, Math.min(Math.min(low, over), h - 62)));
        // Whatever lies there already is not covered.
        for (int turn = 0; turn < 3; turn++) for (float[] o : taken) if (x + half > o[0] && x - half < o[2] && y > o[1] && y - tall < o[3]) {
            if (!first && r > 0 && o.length > 4) return;
            // A small step aside keeps the face free, a step down would cover it.
            float right = o[2] - x + half + 1, left = o[0] - x - half - 1;
            if (right < 50 && x + right + half < w) x += right;
            else if (left > -50 && x + left - half > 0) x += left;
            else y = o[3] + tall + 2;
        }
        if (y > low) return;
        // Under the card of a new ability a sign waits until it is closed.
        float[] card = AbilityCard.lies();
        float k = Hud.scale();
        if (card != null && x + half > card[0] / k && x - half < card[2] / k && y > card[1] / k && y - tall < card[3] / k) return;
        taken.add(new float[]{x - half, y - tall, x + half, y, 1});
        y += bob;
        if (side == 0) {
            wedge(g, x, y, 0, 6, Paper.INK);
            wedge(g, x, y - 2, 0, 4, 0xFF000000 | color);
        } else {
            wedge(g, x + side * (half + 9), y - tall / 2, side, 7, Paper.INK);
            wedge(g, x + side * (half + 7), y - tall / 2, side, 5, 0xFF000000 | color);
        }
        float top = y - 6 - text;
        if (!lines.isEmpty()) {
            box(g, x - half - 1, top - 1, x + half + 1, y - 5, Paper.INK);
            box(g, x - half, top, x + half, y - 6, Paper.PAPER);
            for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), (int) (x - font.width(lines.get(i)) / 2f), (int) (top + 3 + i * 10), Paper.INK, false);
        }
        if (r == 0) return;
        float mid = top - r;
        diamond(g, x, mid, r + 1.5f, Paper.INK);
        diamond(g, x, mid, r, 0xFF000000 | color);
        float big = r > 10 ? 2 : 1;
        g.pose().pushPose();
        g.pose().translate(x - (font.width(mark) - 1) / 2f * big, mid - 3.5f * big, 0);
        g.pose().scale(big, big, 1);
        g.drawString(font, mark, 0, 0, Paper.INK, false);
        g.pose().popPose();
    }

    private static void box(GuiGraphics g, float x0, float y0, float x1, float y1, int argb) {
        g.fill((int) x0, (int) y0, (int) x1, (int) y1, argb);
    }

    private static void diamond(GuiGraphics g, float x, float y, float r, int argb) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(45));
        g.pose().scale(r * .7071f / 8, r * .7071f / 8, 1);
        g.fill(-8, -8, 8, 8, argb);
        g.pose().popPose();
    }

    /** A small arrow with its tip at x, y: down, or to one side. */
    private static void wedge(GuiGraphics g, float x, float y, int side, int size, int argb) {
        for (int i = 0; i < size; i++) {
            if (side == 0) box(g, x - i, y - i - 1, x + i + 1, y - i, argb);
            else box(g, side > 0 ? x - i - 1 : x + i, y - i, side > 0 ? x - i : x + i + 1, y + i + 1, argb);
        }
    }

    private static void strip(VertexConsumer v, Matrix4f m, float x, float z, float y0, float y1, int rgb, float a0, float a1) {
        int low = (int) (Mth.clamp(a0, 0, 1) * 255) << 24 | rgb, high = (int) (Mth.clamp(a1, 0, 1) * 255) << 24 | rgb;
        v.addVertex(m, -x, y0, -z).setColor(low);
        v.addVertex(m, x, y0, z).setColor(low);
        v.addVertex(m, x, y1, z).setColor(high);
        v.addVertex(m, -x, y1, -z).setColor(high);
    }

    // ---------------------------------------------------------------- the small map

    /** Where the small map lay in the last frame, in GUI pixels, and when. */
    private static float[] map;
    private static long mapped;

    static float[] map(Minecraft mc) {
        return map == null || mc.level == null || Math.abs(mc.level.getGameTime() - mapped) > 5 ? null : map;
    }

    /** The pose is the middle of the map. ps and pc turn it, zoom is its size of a block, w and h reach from the middle to the frame. */
    static void minimap(GuiGraphics g, double ps, double pc, double zoom, int w, int h, boolean circle) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || Hud.view() || Hud.boss(mc)) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false), beat = UiOptions.now.calm ? 1 : 1 + .1f * Mth.sin((mc.level.getGameTime() % 24000 + partial) * .14f);
        Vector3f from = g.pose().last().pose().transformPosition(new Vector3f(-w, -h, 0)), to = g.pose().last().pose().transformPosition(new Vector3f(w, h, 0));
        map = new float[]{from.x, from.y, to.x, to.y};
        mapped = mc.level.getGameTime();
        g.pose().pushPose();
        g.pose().translate(0, 0, 1);
        Vec3 me = mc.player.getPosition(partial);
        MapStore.Goal aim = MapStore.aim;
        // Only what lies on the small map, never two on one spot, and not more than a dozen.
        List<double[]> there = new ArrayList<>();
        for (MapStore.Pin p : MapStore.pins) if (p.ns().equals(UiClient.here()) && (MapStore.goal == null || !p.key().equals(MapStore.goal.key()))) small(g, there, new Vec3(UiClient.side(p.ns(), p.x()) + .5, 0, p.z() + .5).subtract(me), ps, pc, zoom, w, h, circle, w * .2f, "pin", 0xFFFFFFFF);
        for (MapStore.Land l : lands) if (aim == null || Math.hypot(l.x() - aim.x(), l.z() - aim.z()) > 8) small(g, there, new Vec3(l.x() + .5, 0, l.z() + .5).subtract(me), ps, pc, zoom, w, h, circle, w * .19f, l.icon(), l.dark() ? 0xB0707070 : 0xFFFFFFFF);
        // The nearest ones wait at the frame when they are further away, so that one knows where to go.
        List<double[]> named = new ArrayList<>();
        for (int i = 0; i < people.size(); i++) {
            MapStore.Land l = people.get(i);
            if (aim != null && Math.hypot(l.x() - aim.x(), l.z() - aim.z()) < 8) continue;
            float size = w * .15f;
            double[] at = onMap(l.x() + .5 - me.x, l.z() + .5 - me.z, ps, pc, zoom, w - size * .7, h - size * .7, circle);
            if (at[2] != 0 && i >= 4 || named.stream().anyMatch(o -> Math.hypot(o[0] - at[0], o[1] - at[1]) < size)) continue;
            named.add(at);
            news(g, (float) at[0], (float) at[1], size / 2);
            if (at[2] == 0) tag(g, mc.font, l.name(), (float) at[0], (float) at[1] + size * .6f, w, h);
        }
        if (shown(mc)) for (int i = goals.size() - 1; i >= 0; i--) {
            Goal o = goals.get(i);
            pin(g, o.pos(partial).subtract(me), ps, pc, zoom, w, h, circle, w * (i == 0 ? .24f * beat : .18f), o.at.quest() ? "quest" : "pin", true);
        }
        if (aim != null) {
            float size = w * .15f * beat;
            Vec3 way = new Vec3(aim.x() + .5, 0, aim.z() + .5).subtract(me);
            double[] at = onMap(way.x, way.z, ps, pc, zoom, w - size * .85, h - size * .85, circle);
            float x = (float) at[0], y = (float) at[1], r = size * .62f;
            diamond(g, x, y, r + w * .03f, Paper.INK);
            diamond(g, x, y, r, 0xFF000000 | aim.rgb());
            // ImmediatelyFast sorts by texture and would lay the diamond over its icon.
            g.flush();
            Paper.icon(g, aim.icon(), x - size / 2, y - size / 2, size, 0xFFFFFFFF);
        }
        g.pose().popPose();
    }

    /** The sign of somebody with something new, as it hangs over them in the world. */
    static void news(GuiGraphics g, float x, float y, float r) {
        diamond(g, x, y, r * 1.35f, Paper.INK);
        diamond(g, x, y, r * 1.1f, 0xFF000000 | NEWS);
        g.flush();
        Font font = Minecraft.getInstance().font;
        float k = r * 1.35f / 8;
        g.pose().pushPose();
        g.pose().translate(x - .5f * k, y - 3.5f * k, 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, "!", 0, 0, Paper.INK, false);
        g.pose().popPose();
        g.flush();
    }

    /** A small name on the small map. */
    private static void tag(GuiGraphics g, Font font, String name, float x, float y, int w, int h) {
        float k = w / 110f, wide = font.width(name) * k;
        if (wide > w) return;
        x = Mth.clamp(x - wide / 2, -w + 2, w - wide - 2);
        if (y + 9 * k > h) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1);
        g.fill(-1, -1, font.width(name) + 1, 9, 0xD0F5F0E4);
        g.flush();
        g.drawString(font, name, 0, 0, Paper.INK, false);
        g.pose().popPose();
        g.flush();
    }

    private static void small(GuiGraphics g, List<double[]> there, Vec3 to, double ps, double pc, double zoom, int w, int h, boolean circle, float size, String icon, int tint) {
        double[] at = onMap(to.x, to.z, ps, pc, zoom, w - size * .5, h - size * .5, circle);
        if (at[2] != 0 || there.size() >= 12 || there.stream().anyMatch(o -> Math.hypot(o[0] - at[0], o[1] - at[1]) < size * .8)) return;
        there.add(at);
        Paper.icon(g, icon, (float) at[0] - size / 2, (float) at[1] - size / 2, size, tint);
    }

    private static void pin(GuiGraphics g, Vec3 to, double ps, double pc, double zoom, int w, int h, boolean circle, float size, String icon, boolean edge) {
        double[] at = onMap(to.x, to.z, ps, pc, zoom, w - size * .55, h - size * .55, circle);
        if (at[2] == 0 || edge) Paper.icon(g, icon, (float) at[0] - size / 2, (float) at[1] - size / 2, size, 0xFFFFFFFF);
    }

    /** Where a spot so many blocks away lies on the map, pulled in to the frame along its direction. The third number is 1 when it had to be. */
    static double[] onMap(double dx, double dz, double ps, double pc, double zoom, double w, double h, boolean circle) {
        double x = (ps * dx - pc * dz) * zoom, y = (pc * dx + ps * dz) * zoom, over = circle ? Math.hypot(x, y) / w : Math.max(Math.abs(x) / w, Math.abs(y) / h);
        return over <= 1 ? new double[]{x, y, 0} : new double[]{x / over, y / over, 1};
    }

    /** What to call the way of doing it, from the kind of goal. */
    static List<String> lines(JsonObject quest) {
        List<String> out = new ArrayList<>();
        for (JsonObject s : UiClient.openSteps(quest)) {
            int need = Content.integer(s, "need", 1);
            String count = need > 1 ? Content.integer(s, "have", 0) + " of " + need : "", how = Content.str(s, "how", ""), more = count + (count.isEmpty() || how.isEmpty() ? "" : ". ") + how;
            out.add(Content.str(s, "text", "") + (more.isEmpty() ? "" : " (" + more + ")"));
        }
        return out;
    }
}
