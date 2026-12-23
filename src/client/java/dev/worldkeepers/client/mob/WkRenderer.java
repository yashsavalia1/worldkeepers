package dev.worldkeepers.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/** Draws every creature and person from content. */
final class WkRenderer extends EntityRenderer<WkMob> {
    /** What a body carries over from one tick to the next: a spring for squash and stretch, and how far it has rolled. */
    private static final class Motion {
        int tick = -1, hurt;
        float squash, before, pull, roll, rollBefore, fall;
        boolean ground = true;
        Vec3 speed = Vec3.ZERO;
        /** Held parts: now, one tick ago. */
        final Map<String, float[][]> held = new java.util.HashMap<>();
    }

    private static final Map<WkMob, Motion> MOTION = new WeakHashMap<>();
    private final ItemRenderer items;

    WkRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        items = ctx.getItemRenderer();
    }

    private static Motion motion(WkMob m) {
        Motion o = MOTION.computeIfAbsent(m, k -> new Motion());
        if (o.tick == m.tickCount) return o;
        o.tick = m.tickCount;
        o.speed = new Vec3(m.getX() - m.xo, m.getY() - m.yo, m.getZ() - m.zo);
        o.before = o.squash;
        o.rollBefore = o.roll;
        if (m.onGround() && !o.ground) o.pull -= Mth.clamp(-o.fall * .35f, 0, .22f);
        if (m.hurtTime > o.hurt) o.pull -= m.isDeadOrDying() ? 0 : .1f;
        o.hurt = m.hurtTime;
        o.ground = m.onGround();
        o.fall = (float) o.speed.y;
        o.pull += -o.squash * .38f - o.pull * .28f;
        o.squash = Mth.clamp(o.squash + o.pull, -.45f, .35f);
        Map<String, Vec3> held = m.held();
        o.held.keySet().retainAll(held.keySet());
        held.forEach((k, v) -> {
            if (k.equals("@")) return;
            float[] want = {(float) v.x, (float) v.y, (float) v.z};
            float[][] h = o.held.computeIfAbsent(k, x -> new float[][]{want.clone(), want.clone()});
            h[1] = h[0].clone();
            for (int i = 0; i < 3; i++) h[0][i] += Mth.wrapDegrees(want[i] - h[0][i]) * .4f;
        });
        if (m.def().move.equals("roll")) {
            float d = (float) o.speed.horizontalDistance() / Math.max(.2f, m.getBbHeight() / 2);
            // It comes to rest on its feet.
            o.roll += d > .02f ? d : Mth.clamp(-Mth.wrapDegrees(o.roll * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD, -.2f, .2f);
        }
        return o;
    }

    static WkModel.Anim anim(WkMob m, float partial) {
        WkModel.Anim a = new WkModel.Anim();
        Motion o = motion(m);
        a.age = m.tickCount + partial;
        a.seed = m.getId();
        a.limb = m.walkAnimation.position(partial);
        a.amount = m.walkAnimation.speed(partial);
        float body = Mth.rotLerp(partial, m.yBodyRotO, m.yBodyRot);
        a.headYaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partial, m.yHeadRotO, m.yHeadRot) - body), -70, 70);
        a.headPitch = Mth.clamp(Mth.lerp(partial, m.xRotO, m.getXRot()), -50, 50);
        int act = m.act();
        a.pose = act & 7;
        a.windup = act >> 3 & 1023;
        a.active = act >> 13 & 1023;
        a.act = m.tickCount - m.actStart + partial;
        // Whoever comes into view long after an attack does not see it again.
        if (m.actStart == 0 && a.act < 3) a.pose = 0;
        a.state = m.state();
        a.rides = m.rides();
        a.stateAge = m.stateStart == 0 ? 99 : m.tickCount - m.stateStart + partial;
        a.squash = Mth.lerp(partial, o.before, o.squash);
        a.roll = Mth.lerp(partial, o.rollBefore, o.roll);
        a.speed = (float) o.speed.horizontalDistance();
        a.rise = (float) o.speed.y;
        a.ground = m.onGround();
        a.water = m.isInWater();
        a.move = m.def().move;
        a.death = m.deathTime <= 0 ? 0 : (m.deathTime + partial) / (m.def().boss() ? 50 : 20);
        a.extras = m::shows;
        if (!o.held.isEmpty()) {
            a.held = new java.util.HashMap<>();
            o.held.forEach((k, h) -> a.held.put(k, new float[]{Mth.lerp(partial, h[1][0], h[0][0]), Mth.lerp(partial, h[1][1], h[0][1]), Mth.lerp(partial, h[1][2], h[0][2])}));
        }
        return a;
    }

    /** 1 near, 0 out of sight for creatures that hide in the distance. */
    private float seen(WkMob m) {
        if (!m.def().has("invisible_far")) return m.isInvisible() ? .15f : 1;
        float d = (float) Math.sqrt(entityRenderDispatcher.distanceToSqr(m));
        return Mth.clamp((9 - d) / 4, 0, 1);
    }

    /** Somebody harmless who walks into the player does not fill the picture. */
    private static boolean inside(WkMob m, MobDef def) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return (def.kind.equals("npc") || def.mood.equals("calm") || def.mood.equals("shy")) && mc.options.getCameraType().isFirstPerson() && mc.player != null && mc.player.getVehicle() != m
            && m.getBoundingBox().inflate(.1).contains(mc.gameRenderer.getMainCamera().getPosition());
    }

    @Override
    public void render(WkMob m, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        MobDef def = m.shown();
        float seen = seen(m);
        if (def == MobDef.NONE || seen <= .02f || inside(m, def)) return;
        WkModel model = WkModel.of(def);
        WkModel.Anim a = anim(m, partial);
        model.pose(a);
        // White just before the hit, red when hurt.
        float left = a.windup - a.act;
        float white = a.pose > 0 && a.pose < 6 && left > 0 && left < 5 ? .55f : 0;
        int overlay = OverlayTexture.pack(OverlayTexture.u(white), OverlayTexture.v(m.hurtTime > 0));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, m.yBodyRotO, m.yBodyRot)));
        model.enter(pose, a, def.size * m.getScale());
        int aura = m.aura(), tint = 0xFFFFFF;
        float beat = .5f + Mth.sin((m.tickCount + partial) * .12f) * .5f;
        if (aura != 0) tint = mix(0xFFFFFF, aura, .22f + .1f * beat);
        model.draw(pose, buffers, light, overlay, (int) (seen * 255) << 24 | tint);
        if (aura != 0 && !m.isDeadOrDying()) {
            pose.pushPose();
            float mid = m.getBbHeight() / 2 / def.size / m.getScale(), wide = 1.05f + .035f * beat;
            pose.translate(0, -mid, 0);
            pose.scale(wide, wide, wide);
            pose.translate(0, mid, 0);
            model.shell(pose, buffers, (int) ((m.def().boss() ? 46 : 34) + 34 * beat) << 24 | aura & 0xFFFFFF);
            pose.popPose();
        }
        var held = m.getMainHandItem();
        if (!held.isEmpty()) {
            pose.pushPose();
            if (model.hand(pose)) items.renderStatic(m, held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose, buffers, m.level(), light, OverlayTexture.NO_OVERLAY, m.getId());
            pose.popPose();
        }
        pose.popPose();
        super.render(m, yaw, partial, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(WkMob m) {
        if (m.hasCustomName() && !(m instanceof WkNpc)) return !Minecraft.getInstance().options.hideGui && entityRenderDispatcher.distanceToSqr(m) < 16 * 16;
        return m instanceof WkNpc && Minecraft.getInstance().screen == null && !Minecraft.getInstance().options.hideGui && entityRenderDispatcher.distanceToSqr(m) < 6 * 6 && !Speeches.speaks(m.getId());
    }

    @Override
    protected void renderNameTag(WkMob m, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        boolean named = m.hasCustomName() && !(m instanceof WkNpc);
        String job = named ? "" : Content.str(m.json(), "job", "");
        pose.pushPose();
        pose.translate(0, m.getBbHeight() + .42, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(.021f, -.021f, .021f);
        Font font = getFont();
        font.drawInBatch(name, -font.width(name) / 2f, 0, 0xFFFFF4DC, true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        if (named) {
            // What is left of it, under the name.
            var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.textBackgroundSeeThrough());
            float full = 24, left = full * 2 * Mth.clamp(m.getHealth() / m.getMaxHealth(), 0, 1) - full;
            strip(vc, pose.last().pose(), -full - 1, 10, full + 1, 14, 0, 0xC0101010);
            strip(vc, pose.last().pose(), -full, 11, left, 13, .01f, 0xFF000000 | m.aura());
        }
        if (!job.isEmpty()) {
            pose.scale(.7f, .7f, .7f);
            font.drawInBatch(job, -font.width(job) / 2f, 14, 0xFFB9C4CC, true, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        }
        pose.popPose();
    }

    private static void strip(com.mojang.blaze3d.vertex.VertexConsumer vc, org.joml.Matrix4f m, float x0, float y0, float x1, float y1, float z, int argb) {
        vc.addVertex(m, x0, y0, z).setColor(argb).setLight(0xF000F0);
        vc.addVertex(m, x0, y1, z).setColor(argb).setLight(0xF000F0);
        vc.addVertex(m, x1, y1, z).setColor(argb).setLight(0xF000F0);
        vc.addVertex(m, x1, y0, z).setColor(argb).setLight(0xF000F0);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255);
        return r << 16 | g << 8 | (int) Mth.lerp(t, a & 255, b & 255);
    }

    @Override
    protected float getShadowRadius(WkMob m) {
        return seen(m) < .5f || m.shown() == MobDef.NONE ? 0 : Math.min(2.6f, m.getBbWidth() * .55f);
    }

    @Override
    public ResourceLocation getTextureLocation(WkMob m) {
        MobDef d = m.shown();
        return ResourceLocation.fromNamespaceAndPath(d.ns, "textures/entity/" + d.path + ".png");
    }
}
