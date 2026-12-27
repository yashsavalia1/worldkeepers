package dev.worldkeepers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.core.Net;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Client half of {@link dev.worldkeepers.core.Fx}. */
public final class ClientFx {
    private static final int POPUP_LIFE = 30;

    private static final class Popup {
        final Net.Popup data;
        final float tilt;
        final int life;
        /** A plain number: drawn even without comic words. */
        final boolean number;
        int age;

        Popup(Net.Popup data, boolean number) {
            this.data = data;
            this.number = number;
            life = number ? 22 : POPUP_LIFE;
            tilt = number ? 0 : (float) (Math.random() * 30 - 15);
        }
    }

    private static final List<Popup> POPUPS = new ArrayList<>();
    /** Last value the server sent for the world's gauge. */
    public static float gauge;
    public static String gaugeNote = "";
    /** Share of shaking and flashing that gets through, from the options. */
    public static float calm = 1;
    /** Comic words in the world, from the options. */
    public static boolean words = true;
    private static int tint, hits;
    private static float shakePower;
    private static int shakeTicks;
    private static int shakeTotal = 1;
    private static int flashColor;
    private static int flashTicks;
    private static int flashTotal = 1;
    private static @Nullable SoundInstance music;
    /** The level all this belongs to. Asked before every packet, so that one for the new level is not wiped with the old. */
    private static Object world;

    /** A flash stays: it covers the jump itself and fades alone. */
    private static void here() {
        Object now = Minecraft.getInstance().level;
        if (now == world) return;
        world = now;
        POPUPS.clear();
        shakeTicks = 0;
        tint = 0;
        if (music != null) {
            Minecraft.getInstance().getSoundManager().stop(music);
            music = null;
        }
    }

    private ClientFx() {}

    public static void init() {
        ClientConfigurationNetworking.registerGlobalReceiver(Net.Pack.TYPE, (p, ctx) -> {});
        ClientPlayNetworking.registerGlobalReceiver(Net.Popup.TYPE, (p, ctx) -> popup(p));
        ClientPlayNetworking.registerGlobalReceiver(Net.Dealt.TYPE, (p, ctx) -> dealt(p));
        ClientPlayNetworking.registerGlobalReceiver(Net.Shake.TYPE, (p, ctx) -> shake(p.intensity(), p.ticks()));
        ClientPlayNetworking.registerGlobalReceiver(Net.Flash.TYPE, (p, ctx) -> flash(p.argb(), p.ticks()));
        ClientPlayNetworking.registerGlobalReceiver(Net.Music.TYPE, (p, ctx) -> music(p.sound()));
        ClientPlayNetworking.registerGlobalReceiver(Net.Tint.TYPE, (p, ctx) -> {
            here();
            tint = p.argb();
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.Gauge.TYPE, (p, ctx) -> {
            gauge = p.value();
            gaugeNote = p.note();
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.KeeperSync.TYPE, (p, ctx) -> Keeper.local = p.tag());
        ClientPlayNetworking.registerGlobalReceiver(Net.FactSync.TYPE, (p, ctx) -> p.values().forEach((k, v) -> {
            if (v.equals(Facts.UNKNOWN)) Facts.client.remove(k);
            else Facts.client.put(k, v);
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(ClientFx::reset));
        ClientTickEvents.END_CLIENT_TICK.register(ClientFx::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(ClientFx::renderPopups);
        HudRenderCallback.EVENT.register((g, delta) -> {
            here();
            if (tint != 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), tint);
            if (flashTicks <= 0) return;
            float fade = Mth.clamp((flashTicks - delta.getGameTimeDeltaPartialTick(false)) / flashTotal, 0, 1);
            int alpha = (int) ((flashColor >>> 24) * fade * calm);
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), alpha << 24 | flashColor & 0xFFFFFF);
        });
    }

    public static void popup(Net.Popup popup) {
        here();
        POPUPS.add(new Popup(popup, false));
    }

    /** A small, straight, short popup for damage numbers. Shown whatever {@link #words} says. */
    public static void number(Vec3 pos, String text, int rgb) {
        here();
        number(pos, text, rgb, .45f);
    }

    private static void number(Vec3 pos, String text, int rgb, float scale) {
        POPUPS.add(new Popup(new Net.Popup(pos, text, rgb, scale), true));
    }

    private static final float[] ASIDE = {-.9f, .75f, -.3f, 1.1f, .2f};

    /** In front of the body, on the side of whoever hits. Quick ones stand side by side. */
    private static void dealt(Net.Dealt d) {
        Minecraft mc = Minecraft.getInstance();
        if (!UiOptions.now.hitNumbers || mc.level == null || mc.player == null || !(mc.level.getEntity(d.entity()) instanceof net.minecraft.world.entity.LivingEntity e)) return;
        here();
        boolean big = !d.small() && d.amount() >= 20 && d.amount() >= e.getMaxHealth() * .12;
        Vec3 to = mc.player.position().subtract(e.position()).multiply(1, 0, 1);
        double away = to.length(), wide = e.getBbWidth() * .5 + .3;
        to = away < .1 ? new Vec3(0, 0, 1) : to.scale(1 / away);
        Vec3 at = e.position().add(to.scale(Math.min(wide + .4, away * .6))).add(new Vec3(-to.z, 0, to.x).scale(wide * ASIDE[hits++ % 5])).add(0, e.getBbHeight() * (.62 + .1 * (hits % 4)), 0);
        float n = d.amount();
        number(at, n < 9.95f && Math.abs(n - Math.round(n)) > .05f ? String.format(java.util.Locale.ROOT, "%.1f", n) : String.valueOf(Math.round(n)), d.small() ? 0xFF9A4A : big ? 0xFFC83C : 0xF6F1E4, d.small() ? .36f : big ? .85f : .55f);
    }

    public static void shake(float intensity, int ticks) {
        here();
        if (intensity * ticks < raw(0) * shakeTicks) return;
        shakePower = intensity;
        shakeTicks = shakeTotal = Math.max(1, ticks);
    }

    public static void flash(int argb, int ticks) {
        here();
        flashColor = argb;
        flashTicks = flashTotal = Math.max(1, ticks);
    }

    public static void music(String sound) {
        here();
        Minecraft mc = Minecraft.getInstance();
        if (music != null) mc.getSoundManager().stop(music);
        music = null;
        if (sound.isEmpty()) return;
        mc.getMusicManager().stopPlaying();
        music = new SimpleSoundInstance(ResourceLocation.parse(sound), SoundSource.RECORDS, 0.7f, 1f,
                RandomSource.create(), true, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        mc.getSoundManager().play(music);
    }

    /** A fight or a scene has its own piece on. */
    public static boolean musical() {
        return music != null && Minecraft.getInstance().getSoundManager().isActive(music);
    }

    /** Current shake strength in degrees. */
    public static float shakeNow(float partial) {
        here();
        return UiOptions.now.still ? 0 : raw(partial);
    }

    private static float raw(float partial) {
        return shakeTicks <= 0 ? 0 : shakePower * 2.5f * Mth.clamp((shakeTicks - partial) / shakeTotal, 0, 1);
    }

    private static void reset() {
        POPUPS.clear();
        shakeTicks = 0;
        flashTicks = 0;
        tint = 0;
        gauge = 0;
        gaugeNote = "";
        Facts.client.clear();
        Keeper.local = new net.minecraft.nbt.CompoundTag();
        world = null;
        music("");
    }

    private static void tick(Minecraft mc) {
        here();
        if (mc.isPaused()) return;
        if (shakeTicks > 0) shakeTicks--;
        if (flashTicks > 0) flashTicks--;
        POPUPS.removeIf(p -> ++p.age > p.life);
    }

    private static void renderPopups(WorldRenderContext ctx) {
        here();
        PoseStack pose = ctx.matrixStack();
        if (POPUPS.isEmpty() || pose == null) return;
        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        for (Popup p : POPUPS) {
            if (!words && !p.number) continue;
            float t = (p.age + partial) / p.life;
            float pop = t < 0.15f ? Mth.lerp(t / 0.15f, 0f, 1.35f) : Mth.lerp(Math.min(1, (t - 0.15f) / 0.15f), 1.35f, 1f);
            float scale = 0.045f * p.data.scale() * pop * (t > 0.8f ? (1 - t) / 0.2f : 1);
            if (scale <= 0) continue;
            pose.pushPose();
            pose.translate(p.data.pos().x - cam.x, p.data.pos().y - cam.y + t * (p.number ? .6 : 1.2), p.data.pos().z - cam.z);
            pose.mulPose(ctx.camera().rotation());
            pose.mulPose(Axis.ZP.rotationDegrees(p.tilt));
            pose.scale(scale, -scale, scale);
            Font font = mc.font;
            FormattedCharSequence text = Component.literal(p.data.text()).withStyle(s -> s.withBold(true)).getVisualOrderText();
            font.drawInBatch8xOutline(text, -font.width(text) / 2f, -4, 0xFF000000 | p.data.color(), 0xFF101010,
                    pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
