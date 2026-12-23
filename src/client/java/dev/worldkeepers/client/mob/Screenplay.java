package dev.worldkeepers.client.mob;

import com.mojang.blaze3d.platform.InputConstants;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.mob.Show;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The moments of a boss fight on the screen: a short camera walk around it, its name, the win. Any new key press ends the walk. */
public final class Screenplay {
    public record Shot(Vec3 pos, float yaw, float pitch) {}

    private static @Nullable Show card, film, flash;
    private static int rises;
    private static float half;
    private static int cardAge, filmAge, flashAge;
    private static int leave;
    private static final Set<KeyMapping> HELD = new HashSet<>();
    private static CameraType before = CameraType.FIRST_PERSON;

    private Screenplay() {}

    static void add(Show s) {
        if (s.kind() == Show.PHASE) {
            flash = s;
            flashAge = 0;
            return;
        }
        card = s;
        cardAge = 0;
        Minecraft mc = Minecraft.getInstance();
        if (s.kind() != Show.ENTER || film != null || mc.screen != null || mc.player == null || mc.options.hideGui || UiOptions.now.calm) return;
        film = s;
        filmAge = 0;
        leave = s.ticks() - 14;
        before = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        HELD.clear();
        for (KeyMapping k : keys(mc)) if (k.isDown()) HELD.add(k);
    }

    static void clear() {
        end(false);
        card = flash = null;
    }

    private static List<KeyMapping> keys(Minecraft mc) {
        var o = mc.options;
        return List.of(o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keyAttack, o.keyUse, o.keyTogglePerspective, o.keyInventory);
    }

    private static boolean pressed(Minecraft mc, KeyMapping k) {
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(k);
        return key.getType() == InputConstants.Type.KEYSYM ? InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getValue()) : k.isDown();
    }

    /** Before the player's own tick: keys held since before the scene do nothing until they are let go. */
    static void input(Minecraft mc) {
        if (film == null || mc.player == null) return;
        boolean skip = mc.player.hurtTime > 0 || mc.screen != null || !mc.player.isAlive();
        for (KeyMapping k : keys(mc)) {
            if (!pressed(mc, k)) HELD.remove(k);
            else if (HELD.contains(k)) k.setDown(false);
            else skip = true;
        }
        if (skip && filmAge < leave) leave = filmAge;
    }

    static void tick(Minecraft mc) {
        if (card != null && ++cardAge > card.ticks()) card = null;
        if (flash != null && ++flashAge > flash.ticks()) flash = null;
        if (film != null && (++filmAge > leave + 12 || mc.level == null || mc.level.getEntity(film.entity()) == null)) end(true);
    }

    private static void end(boolean walkOn) {
        if (film == null) return;
        film = null;
        Minecraft mc = Minecraft.getInstance();
        mc.options.setCameraType(before);
        if (walkOn) for (KeyMapping k : HELD) if (pressed(mc, k)) k.setDown(true);
        HELD.clear();
    }

    /** How far the name of a boss or the win reaches up from the lower edge, in GUI pixels. 0 without one. */
    public static int rises() {
        return card == null ? 0 : rises;
    }

    /** Where that stands, in GUI pixels, or null. */
    public static float[] stands(int w, int h) {
        return rises() == 0 ? null : new float[]{w / 2f - half, h - rises, w / 2f + half, h};
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Where the camera stands now, or null for its normal place. */
    public static @Nullable Shot shot(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (film == null || mc.player == null || mc.level == null || !(mc.level.getEntity(film.entity()) instanceof WkMob m)) return null;
        float t = filmAge + partial, k = ease(t / 14) * (1 - ease((t - leave) / 12)), walk = t / film.ticks();
        Vec3 eye = mc.player.getEyePosition(partial), mid = m.getPosition(partial).add(0, m.getBbHeight() * .55, 0);
        Vec3 back = eye.subtract(mid).multiply(1, 0, 1);
        back = back.lengthSqr() < .01 ? new Vec3(0, 0, 1) : back.normalize();
        double far = Math.max(m.getBbHeight() * 1.25, m.getBbWidth() * 1.6) + 2.2, turn = Math.toRadians(42 - 62 * ease(walk));
        Vec3 want = mid.add(back.yRot((float) turn).scale(far * (1.15 - .3 * walk))).add(0, m.getBbHeight() * (-.35 + .6 * ease(walk)), 0);
        HitResult hit = mc.level.clip(new ClipContext(mid, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, m));
        if (hit.getType() != HitResult.Type.MISS) want = hit.getLocation().add(mid.subtract(want).normalize().scale(.4));
        Vec3 look = mid.subtract(want);
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG);
        return new Shot(eye.lerp(want, k), Mth.rotLerp(k, mc.player.getViewYRot(partial), yaw), Mth.lerp(k, mc.player.getViewXRot(partial), pitch));
    }

    // --- on the screen ------------------------------------------------------------------------------------------------

    static void draw(GuiGraphics g, float partial) {
        int w = g.guiWidth(), h = g.guiHeight();
        if (flash != null) edge(g, w, h, flash.color(), 1 - (flashAge + partial) / flash.ticks());
        if (film != null) {
            float t = filmAge + partial, k = ease(t / 10) * (1 - ease((t - leave) / 12));
            int bar = (int) (h * .1f * k);
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
        }
        if (card == null) return;
        float t = cardAge + partial, in = ease(t / 7), out = 1 - ease((t - card.ticks() + 10) / 10), a = in * out;
        if (a <= .03f) return;
        boolean win = card.kind() == Show.WIN;
        int color = card.color() & 0xFFFFFF, alpha = (int) (a * 255) << 24;
        float size = Math.min(win ? 30 : 24, 30f * (w - 40) / Math.max(1, Paper.lettersWidth(card.title(), 30)));
        float y = Math.min(h * (win ? .6f : .66f), h - StoryClient.aboveHearts(Minecraft.getInstance()) - size - (card.note().isEmpty() ? 17 : 29)), wide = Paper.lettersWidth(card.title(), size), pop = win ? 1 + .25f * (1 - ease(t / 5)) : 1;
        rises = h - (int) y + 9;
        // A dark band behind it, soft to both sides, so that it reads in snow as well.
        var font = Minecraft.getInstance().font;
        half = Math.max(wide, Math.max(font.width(card.line()), font.width(card.note()))) / 2f + 4;
        float reach = Math.max(Math.max(wide, 120), Math.max(font.width(card.line()), font.width(card.note()))) * .5f + 60;
        for (int i = 0; i < 24; i++) {
            float x0 = w / 2f - reach + i * reach / 12, soft = 1 - Math.abs(i - 11.5f) / 12;
            g.fill((int) x0, (int) y - 7, (int) (x0 + reach / 12), (int) (y + size + (card.note().isEmpty() ? 18 : 31)), (int) (a * 150 * Math.min(1, soft * 2)) << 24 | 0x0B0A0C);
        }
        g.pose().pushPose();
        g.pose().translate(w / 2f, y + size / 2, 0);
        g.pose().scale(pop, pop, 1);
        Paper.letters(g, card.title(), -wide / 2, -size / 2, size, alpha | color);
        g.pose().popPose();
        int line = (int) (wide * .5f * ease((t - 4) / 12));
        g.fill(w / 2 - line, (int) (y + size + 2), w / 2 + line, (int) (y + size + 3), alpha | color);
        if (alpha >>> 24 < 8) return;
        g.drawCenteredString(font, card.line(), w / 2, (int) (y + size + 6), alpha | 0xF4EEDF);
        if (!card.note().isEmpty()) g.drawCenteredString(font, card.note(), w / 2, (int) (y + size + 18), alpha | 0xC9C2B2);
    }

    /** Colour that comes in from the borders of the screen. */
    static void edge(GuiGraphics g, int w, int h, int rgb, float strength) {
        int a = (int) (Mth.clamp(strength, 0, 1) * (UiOptions.now.calm ? 45 : 130)) << 24 | rgb & 0xFFFFFF, no = rgb & 0xFFFFFF, d = h / 5;
        g.fillGradient(0, 0, w, d, a, no);
        g.fillGradient(0, h - d, w, h, no, a);
        for (int i = 0; i < 12; i++) {
            int c = (int) ((a >>> 24) * (1 - i / 12f) * .8f) << 24 | no, s = w / 90;
            g.fill(i * s, 0, (i + 1) * s, h, c);
            g.fill(w - (i + 1) * s, 0, w - i * s, h, c);
        }
    }
}
