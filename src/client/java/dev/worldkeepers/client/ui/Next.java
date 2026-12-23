package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Sounds;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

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
            mc.setScreen(JournalScreen.at("QUESTS", ""));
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
        JsonObject now = UiClient.followed();
        if (!news || best == null || now != null && !Content.str(now, "cat", "").equals("main")) return;
        UiClient.Target t = now == null ? null : UiClient.questTarget(now);
        if (now != null && (t == null || t.ns().equals(here))) return;
        String id = Content.str(best, "id", "");
        StoryClient.track(id);
        StoryClient.state.addProperty("tracked", id);
    }

    static void tick(Minecraft mc, String signature) {
        if (asked > 0) asked--;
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
        if (here.equals("workshop")) return to.equals("firstmark") ? "The gateway home leads there." : "Through the Gateway Ring, west of the house.";
        if (door(here, to) != null) return "Its gateway is in this world, see the compass.";
        if (to.equals("firstmark")) return "Your Return Stone brings you home, or go back through the gateway.";
        if (to.equals("workshop")) return "The gateway where you arrived leads there.";
        return "Go to the workshop first. The Gateway Ring there leads on.";
    }

    /** The place in this world with a gateway to another one, if it is on the map. */
    private static JsonObject door(String here, String to) {
        for (JsonObject s : Content.objects(Content.obj(Content.obj(UiClient.map, "maps"), here), "sites")) {
            JsonObject site = Content.get("sites", Content.str(s, "id", "")), build = site == null ? null : Content.get("builds", Content.str(site, "build", Content.str(s, "id", "")));
            if (build != null && Content.objects(build, "marks").stream().anyMatch(m -> Content.str(m, "k", "").equals("gate:" + to))) return s;
        }
        return null;
    }

    /** Where to walk now: the goal itself, or the gateway towards it. Null when nobody knows. */
    static UiClient.Target walk() {
        UiClient.Target t = UiClient.target();
        String here = UiClient.here();
        if (t == null || t.ns().equals(here)) return t;
        JsonObject s = door(here, t.ns());
        if (s == null) s = door(here, "workshop");
        return s == null ? null : new UiClient.Target("To " + UiClient.worldName(t.ns()), here, Content.integer(s, "x", 0), Content.integer(s, "y", 64), Content.integer(s, "z", 0), t.quest());
    }

    // ---------------------------------------------------------------- the light

    static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = ctx.matrixStack();
        boolean loud = asked > 0;
        if (pose == null || mc.player == null || mc.options.hideGui || mc.screen instanceof PauseScreen || !UiOptions.now.marker && !loud) return;
        UiClient.Target t = walk();
        if (t == null || !loud && Hud.boss(mc)) return;
        Vec3 cam = ctx.camera().getPosition();
        double dx = t.x() + .5 - cam.x, dz = t.z() + .5 - cam.z, far = Math.hypot(dx, dz), dy = t.y() - cam.y;
        float near = Mth.clamp((float) (far - 5) / 9, 0, 1), a = near * (loud ? 1 : .55f);
        if (a <= .01f) return;
        // Beyond the drawn world it stands at the edge, in the same direction and as large as it would look there.
        double reach = Math.min(far, mc.options.getEffectiveRenderDistance() * 16 * .9), k = reach / far;
        float time = (mc.level.getGameTime() % 24000 + ctx.tickCounter().getGameTimeDeltaPartialTick(false)), breath = UiOptions.now.calm ? 1 : .88f + .12f * Mth.sin(time * .09f);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(dx * k, dy * k, dz * k);
        Matrix4f m = pose.last().pose();
        // Seen from the side it always has the same width.
        float sx = (float) (-dz / far), sz = (float) (dx / far), wide = (float) Math.max(.22, reach * .0045);
        int color = t.quest() ? 0xFFC24A : 0xE86A50;
        VertexConsumer v = buffers.getBuffer(RenderType.debugQuads());
        for (float[] layer : new float[][]{{3.4f, .13f}, {1.7f, .22f}, {.55f, .7f}}) {
            float w = wide * layer[0], c = a * layer[1] * breath;
            strip(v, m, sx * w, sz * w, -2, 18, color, c, c);
            strip(v, m, sx * w, sz * w, 18, 90, color, c, 0);
        }
        buffers.endBatch(RenderType.debugQuads());
        pose.popPose();
        // The sign floats above the goal and is seen through walls.
        double up = dy * k + 2.6 * Math.max(1, reach / 24), dist = Math.sqrt(reach * reach + up * up);
        pose.pushPose();
        pose.translate(dx * k, up, dz * k);
        pose.mulPose(ctx.camera().rotation());
        float s = (float) (Math.max(5, dist) * .0021);
        pose.scale(s, -s, s);
        int alpha = (int) (Mth.clamp(a * (loud ? 1 : 1.35f), 0, 1) * 235);
        m = pose.last().pose();
        VertexConsumer q = buffers.getBuffer(RenderType.textBackgroundSeeThrough());
        diamond(q, m, 7.5f, 0, alpha << 24 | Paper.INK & 0xFFFFFF);
        diamond(q, m, 6, .02f, alpha << 24 | color);
        diamond(q, m, 2.2f, .04f, alpha << 24 | 0xFFF3D2);
        String text = Math.round(far) + " m";
        Font font = mc.font;
        if (alpha > 12) font.drawInBatch(text, -font.width(text) / 2f, 11, alpha << 24 | 0xFFFFFF, true, m, buffers, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
        buffers.endBatch();
        pose.popPose();
    }

    private static void strip(VertexConsumer v, Matrix4f m, float x, float z, float y0, float y1, int rgb, float a0, float a1) {
        int low = (int) (Mth.clamp(a0, 0, 1) * 255) << 24 | rgb, high = (int) (Mth.clamp(a1, 0, 1) * 255) << 24 | rgb;
        v.addVertex(m, -x, y0, -z).setColor(low);
        v.addVertex(m, x, y0, z).setColor(low);
        v.addVertex(m, x, y1, z).setColor(high);
        v.addVertex(m, -x, y1, -z).setColor(high);
    }

    private static void diamond(VertexConsumer v, Matrix4f m, float r, float z, int argb) {
        for (float[] p : new float[][]{{0, -r}, {-r, 0}, {0, r}, {r, 0}}) v.addVertex(m, p[0], p[1], z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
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
