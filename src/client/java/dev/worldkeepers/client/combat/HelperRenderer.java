package dev.worldkeepers.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.client.mob.MobClient;
import dev.worldkeepers.combat.Helper;
import dev.worldkeepers.core.Content;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Any body for a helper: from content, from the game, or the player's own. */
public final class HelperRenderer extends EntityRenderer<Helper> {
    private static final Map<String, Entity> DOLLS = new HashMap<>();
    private static PlayerModel<LivingEntity> wide, slim;

    HelperRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = .35f;
        wide = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    static void clear() {
        DOLLS.clear();
    }

    @Override
    public ResourceLocation getTextureLocation(Helper h) {
        return DefaultPlayerSkin.getDefaultTexture();
    }

    @Override
    public void render(Helper h, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        String look = h.look();
        if (!draw(h, look, h.tint(), look.startsWith("player:") ? h.size() / 1.35f : h.size(), partial, pose, buffers, light)) {
            pose.pushPose();
            pose.translate(0, .8, 0);
            var vc = buffers.getBuffer(RenderType.debugQuads());
            Visuals.ball(vc, pose.last().pose(), .4f * h.size(), Visuals.a(h.tint(), .5f));
            Visuals.ball(vc, pose.last().pose(), .24f * h.size(), Visuals.a(Visuals.mix(h.tint()), .95f));
            pose.popPose();
        }
        super.render(h, yaw, partial, pose, buffers, light);
    }

    /** False when nobody knows this look. */
    public static boolean draw(LivingEntity e, String look, int argb, float size, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        String id = look.substring(look.indexOf(':') + 1);
        float body = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot), swing = e.walkAnimation.position(partial), amount = Math.min(1, e.walkAnimation.speed(partial)), age = e.tickCount + partial;
        if (look.startsWith("mob:")) {
            if (Content.get("mobs", id) == null && Content.get("npcs", id) == null) return false;
            if (e instanceof Helper h) {
                MobClient.friend(id, h, h.swung() + partial, h.step(), false, size, argb, partial, pose, buffers, light);
                return true;
            }
            pose.pushPose();
            pose.scale(size, size, size);
            MobClient.draw(id, pose, buffers, light, age, swing, amount, body, argb);
            pose.popPose();
            return true;
        }
        if (look.startsWith("type:")) {
            Minecraft mc = Minecraft.getInstance();
            Entity doll = DOLLS.computeIfAbsent(id, k -> BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(k)).create(mc.level));
            if (!(doll instanceof LivingEntity d)) return false;
            d.tickCount = e.tickCount;
            d.yBodyRot = d.yBodyRotO = d.yHeadRot = d.yHeadRotO = body;
            d.setYRot(body);
            d.walkAnimation.setSpeed(amount);
            d.walkAnimation.update(amount, .2f);
            pose.pushPose();
            pose.scale(size, size, size);
            mc.getEntityRenderDispatcher().getRenderer(d).render(d, body, partial, pose, buffers, light);
            pose.popPose();
            return true;
        }
        if (!look.startsWith("player:") || wide == null) return false;
        UUID uuid = UUID.fromString(id);
        var skin = e.level().getPlayerByUUID(uuid) instanceof AbstractClientPlayer p ? p.getSkin() : DefaultPlayerSkin.get(uuid);
        PlayerModel<LivingEntity> model = skin.model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM ? slim : wide;
        pose.pushPose();
        pose.scale(size * .9375f, size * .9375f, size * .9375f);
        pose.mulPose(Axis.YP.rotationDegrees(180 - body));
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501f, 0);
        model.young = false;
        model.attackTime = e.getAttackAnim(partial);
        model.setupAnim(e, swing, amount, age, Mth.wrapDegrees(Mth.rotLerp(partial, e.yHeadRotO, e.yHeadRot) - body), Mth.lerp(partial, e.xRotO, e.getXRot()));
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light, OverlayTexture.NO_OVERLAY, argb);
        pose.popPose();
        return true;
    }
}
