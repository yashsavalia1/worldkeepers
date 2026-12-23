package dev.worldkeepers.client.trades;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.trades.Fishing;
import dev.worldkeepers.trades.TradesNet;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

/** Fishing lines in the world, and the strip on which one reads one's own. */
final class Lines {
    private static final class Seen {
        TradesNet.Line now;
        int age, quiet;
        /** What is drawn runs after what is known. */
        float dist, tension;
    }

    private static final Map<Integer, Seen> ALL = new HashMap<>();
    private static final Fishing.State[] STATES = Fishing.State.values();
    private static int time;
    /** A warp keeps ALL. The end of a line is sent only near the old bobber. */
    private static Object world;

    private Lines() {}

    private static void here() {
        Object now = Minecraft.getInstance().level;
        if (now == world) return;
        ALL.clear();
        Fishing.busy = false;
        world = now;
    }

    static void take(TradesNet.Line l) {
        here();
        if (l.state() == 0) ALL.remove(l.who());
        else {
            Seen s = ALL.computeIfAbsent(l.who(), k -> new Seen());
            if (s.now == null || s.now.state() != l.state()) s.age = 0;
            if (s.now == null || s.now.start() != l.start()) {
                s.dist = l.dist();
                s.tension = l.tension();
            }
            s.now = l;
            s.quiet = 0;
        }
        busy();
    }

    static void clear() {
        ALL.clear();
        Fishing.busy = false;
        world = null;
    }

    private static void busy() {
        var p = Minecraft.getInstance().player;
        Fishing.busy = p != null && ALL.containsKey(p.getId());
    }

    static void tick() {
        here();
        time++;
        ALL.values().removeIf(s -> ++s.quiet > 40);
        for (Seen s : ALL.values()) {
            s.age++;
            s.dist += (s.now.dist() - s.dist) * .4f;
            s.tension += (s.now.tension() - s.tension) * .5f;
        }
        busy();
    }

    private static int string(float tension) {
        float t = Mth.clamp((tension - .45f) / .5f, 0, 1);
        return 0xFF000000 | Mth.lerpInt(t, 0xF4, 0xFF) << 16 | Mth.lerpInt(t, 0xF0, 0x3A) << 8 | Mth.lerpInt(t, 0xE6, 0x2A);
    }

    // ---- in the world

    static void render(WorldRenderContext ctx) {
        PoseStack pose = ctx.matrixStack();
        var mc = Minecraft.getInstance();
        here();
        if (pose == null || ALL.isEmpty() || mc.level == null) return;
        float part = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        var buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        Vec3 cam = ctx.camera().getPosition();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = pose.last().pose();
        ALL.forEach((id, s) -> {
            if (!(mc.level.getEntity(id) instanceof Player p)) return;
            Vec3 tip = tip(p, part, p == mc.player && mc.options.getCameraType().isFirstPerson()), at = s.now.at();
            Fishing.State state = STATES[s.now.state()];
            if (state == Fishing.State.FLY) {
                double t = Math.min(1, (s.age + part) / 10);
                at = tip.lerp(at, t).add(0, Math.sin(t * Math.PI) * 2, 0);
            }
            double dip = state == Fishing.State.BITE ? -.35 : state == Fishing.State.TUG || state == Fishing.State.MOVE ? -.2 + Math.sin((time + part) * 1.3) * .08 : Math.sin((time + part) * .12) * .05;
            at = at.add(0, dip, 0);
            boolean tight = state.ordinal() >= Fishing.State.TUG.ordinal();
            double sag = tight ? Math.max(0, .5 - s.tension) * 2 : 1.2;
            Vec3 last = tip;
            int color = tight ? string(s.tension) : 0xFFF4F0E6;
            for (int i = 1; i <= 16; i++) {
                double t = i / 16.0, shake = tight && s.tension > .7 ? Math.sin(i * 2.3 + time * 2) * .02 * s.tension : 0;
                Vec3 next = tip.lerp(at, t).add(0, -Math.sin(t * Math.PI) * sag + shake, 0);
                ribbon(vc, m, last, next, cam, .012f + .0012f * (float) last.distanceTo(cam), color);
                last = next;
            }
            box(vc, m, at, .11f, 0xFFD8483C, 0xFFF6F1E4);
        });
        pose.popPose();
        buffers.endBatch(RenderType.debugQuads());
    }

    private static Vec3 tip(Player p, float part, boolean own) {
        Vec3 eye = p.getEyePosition(part), look = p.getViewVector(part);
        boolean left = !Fishing.rod(p.getMainHandItem()) == (p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT);
        Vec3 side = new Vec3(-look.z, 0, look.x).normalize().scale(left ? -1 : 1);
        if (own) return eye.add(look.scale(.9)).add(side.scale(.52)).add(0, .06, 0);
        Vec3 flat = Vec3.directionFromRotation(0, Mth.lerp(part, p.yBodyRotO, p.yBodyRot));
        Vec3 arm = new Vec3(-flat.z, 0, flat.x).scale(left ? -.38 : .38);
        return p.getPosition(part).add(arm).add(flat.scale(1.05)).add(0, p.isCrouching() ? 1.35 : 1.7, 0);
    }

    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 cam, float w, int color) {
        Vec3 side = b.subtract(a).cross(a.subtract(cam));
        if (side.lengthSqr() < 1e-9) return;
        side = side.normalize().scale(w / 2);
        Vec3[] q = {a.add(side), a.subtract(side), b.subtract(side), b.add(side)};
        for (Vec3 v : q) vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z).setColor(color);
    }

    private static void box(VertexConsumer vc, Matrix4f m, Vec3 c, float r, int top, int low) {
        for (int half = 0; half < 2; half++) {
            float y0 = (float) c.y + (half == 0 ? -r : 0), y1 = y0 + r, x = (float) c.x, z = (float) c.z;
            int col = half == 0 ? low : top, dark = col & 0xFF000000 | (col >> 16 & 255) * 4 / 5 << 16 | (col >> 8 & 255) * 4 / 5 << 8 | (col & 255) * 4 / 5;
            float[][] f = {{x - r, z - r, x + r, z - r}, {x + r, z - r, x + r, z + r}, {x + r, z + r, x - r, z + r}, {x - r, z + r, x - r, z - r}};
            for (int i = 0; i < 4; i++) {
                int k = i % 2 == 0 ? col : dark;
                vc.addVertex(m, f[i][0], y0, f[i][1]).setColor(k);
                vc.addVertex(m, f[i][2], y0, f[i][3]).setColor(k);
                vc.addVertex(m, f[i][2], y1, f[i][3]).setColor(k);
                vc.addVertex(m, f[i][0], y1, f[i][1]).setColor(k);
            }
            float y = half == 0 ? y0 : y1;
            vc.addVertex(m, x - r, y, z - r).setColor(col);
            vc.addVertex(m, x + r, y, z - r).setColor(col);
            vc.addVertex(m, x + r, y, z + r).setColor(col);
            vc.addVertex(m, x - r, y, z + r).setColor(col);
        }
    }

    // ---- the strip

    static void hud(GuiGraphics g, float part) {
        var mc = Minecraft.getInstance();
        here();
        if (mc.player == null || mc.options.hideGui) return;
        Seen s = ALL.get(mc.player.getId());
        if (s == null) return;
        Fishing.State state = STATES[s.now.state()];
        int w = 190, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 92;
        // Whoever has a few fish in the book knows what to do.
        boolean novice = Keeper.local.getCompound("trades").getCompound("book").size() < 6;
        if (state.ordinal() < Fishing.State.TUG.ordinal()) {
            String text = state == Fishing.State.BITE ? "NOW!" : state == Fishing.State.NIBBLE ? s.now.word().isEmpty() ? "..." : s.now.word() + "..." : novice && state == Fishing.State.WAIT ? "Wait until it bites. Then click, or crouch." : "";
            if (text.isEmpty()) return;
            int tw = mc.font.width(text) + 16, tx = (g.guiWidth() - tw) / 2;
            Paper.slip(g, tx, y + 14, tw, 17, 1);
            g.drawString(mc.font, text, tx + 8, y + 19, state == Fishing.State.BITE ? Paper.RED : Paper.INK, false);
            return;
        }
        int flags = s.now.flags();
        boolean run = (flags & TradesNet.RUN) != 0, shiver = (flags & TradesNet.SHIVER) != 0, heave = (flags & TradesNet.HEAVE) != 0, big = (flags & TradesNet.BIG) != 0;
        Paper.slip(g, x, y, w, 38, 1);
        Paper.line(g, s.now.word(), x + 9, y + 5, w - 60, big ? Paper.GOLD : Paper.INK);
        for (int i = 0; i < s.now.most(); i++) {
            int sx = x + w - 13 - i * 7;
            boolean whole = i < s.now.strands();
            for (int k = 0; k < 8; k++) if (whole || k < 2 || k > 5) g.fill(sx + (k % 4 < 2 ? 0 : 1), y + 5 + k, sx + (k % 4 < 2 ? 2 : 3), y + 6 + k, whole ? Paper.BLUE : 0x80B5402F);
        }
        if (state != Fishing.State.TUG) {
            String text = state == Fishing.State.LAND ? "Hit it three times!" : (flags & TradesNet.TOW) != 0 ? "It pulls. Hold the line!" : "Step out of the ring!";
            Paper.line(g, text, x + 9, y + 21, w - 18, Paper.RED);
            return;
        }
        // The line itself: it hangs when slack, is straight when tight, and goes red before it snaps.
        int x0 = x + 14, x1 = x + w - 16, len = x1 - x0, mid = y + 24;
        float share = Mth.clamp(s.dist / Math.max(1, s.now.start() * 1.5f), 0, 1), fx = x0 + 6 + (len - 6) * share;
        float t = time + part;
        int color = string(s.tension) == 0xFFF4F0E6 ? Paper.INK : mix(Paper.INK, 0xFFE03A2A, Mth.clamp((s.tension - .4f) / .5f, 0, 1));
        for (int px = x0; px < fx; px++) {
            float k = (px - x0) / Math.max(1, fx - x0), hang = Mth.sin(k * Mth.PI) * Math.max(0, .45f - s.tension) * 12, buzz = s.tension > .65f ? Mth.sin(px * 1.7f + t * 3) * (s.tension - .6f) * 3 : 0;
            int py = Math.round(mid + hang + buzz);
            g.fill(px, py, px + 1, py + (s.tension > .8f ? 2 : 1), color);
        }
        g.fill(x0 - 3, mid - 6, x0 - 1, mid + 6, 0xFF6A4028);
        // The fish looks away while it runs and at you when it comes.
        int size = big ? 9 : 6, body = run ? 0xFFB5402F : heave ? 0xFF4E7D3A : Paper.BLUE, jump = Math.round(run ? Mth.sin(t * 1.6f) * 2 : shiver ? Mth.sin(t * 4) * 1.4f : 0), cx = Math.round(fx) + size, cy = mid + jump;
        for (int i = -size; i <= size; i++) {
            int hh = Math.round((float) Math.sqrt(Math.max(0, 1 - (i / (float) size) * (i / (float) size))) * size * .55f);
            g.fill(cx + i, cy - hh, cx + i + 1, cy + hh + 1, body);
        }
        int way = run ? -1 : 1, tail = cx + way * size;
        for (int i = 0; i < size / 2 + 1; i++) g.fill(Math.min(tail + way * i, tail + way * i + 1), cy - i - 1, Math.min(tail + way * i, tail + way * i + 1) + 1, cy + i + 2, body);
        g.fill(cx - way * size / 2, cy - 1, cx - way * size / 2 + 1, cy, 0xFFFBF7EC);
        String text = heave ? "PULL!" : run ? novice || s.tension > .75f ? "let go" : "" : novice ? shiver ? "careful..." : "hold" : "";
        if (!text.isEmpty()) {
            int tw = mc.font.width(text) + 12, tx = (g.guiWidth() - tw) / 2;
            Paper.slip(g, tx, y - 17, tw, 16, 1);
            g.drawString(mc.font, text, tx + 6, y - 13, heave ? Paper.GREEN : run ? Paper.RED : Paper.INK, false);
        }
    }

    private static int mix(int a, int b, float t) {
        return 0xFF000000 | Mth.lerpInt(t, a >> 16 & 255, b >> 16 & 255) << 16 | Mth.lerpInt(t, a >> 8 & 255, b >> 8 & 255) << 8 | Mth.lerpInt(t, a & 255, b & 255);
    }
}
