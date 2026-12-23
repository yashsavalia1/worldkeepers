package dev.worldkeepers.client.ride;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.client.mob.MobClient;
import dev.worldkeepers.ride.Kind;
import dev.worldkeepers.ride.Mount;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The body from content, and over it what is dyed in the rider's colour. */
final class MountRenderer extends EntityRenderer<Mount> {
    MountRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 1;
    }

    @Override
    public ResourceLocation getTextureLocation(Mount m) {
        return ResourceLocation.fromNamespaceAndPath("worldkeepers", "textures/entity/mount_" + m.kind().id + ".png");
    }

    @Override
    public void render(Mount m, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Kind k = m.kind();
        float age = m.tickCount + partial, body = Mth.rotLerp(partial, m.yBodyRotO, m.yBodyRot), squash = Mth.lerp(partial, m.squashO, m.squash), climb = Mth.lerp(partial, m.climbO, m.climb);
        boolean act = m.acts(), air = !m.onGround() && m.level().noCollision(m, m.getBoundingBox().move(0, -.4, 0));
        float rise = (float) (m.getY() - m.yo);
        // Slow wings on the ground, fast ones in the air.
        if (k == Kind.MOTH && !act) age *= .3f;
        if (k == Kind.HARE && MountDrive.charge > 0 && m.mine != null) squash -= MountDrive.charge * .3f;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-body));
        if (climb > 0) {
            pose.translate(0, climb * .9, climb * .35);
            pose.mulPose(Axis.XP.rotationDegrees(-90 * climb));
        }
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, m.leanO, m.lean)));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, m.pitchO, m.pitch)));
        pose.scale(1 - squash * .5f, 1 + squash, 1 - squash * .5f);
        float swing = m.walkAnimation.position(partial), amount = Math.min(1, m.walkAnimation.speed(partial));
        if (k == Kind.SEAT && act) amount = 1;
        if (k == Kind.CENTIPEDE && climb > .4f && Math.abs(rise) > .02f) {
            amount = 1;
            swing = age * 1.4f;
        }
        String id = "worldkeepers:mount_" + k.id;
        int tint = 0xFF000000 | m.tint();
        if (k == Kind.SEVEN && act) {
            pose.pushPose();
            pose.translate(0, 1, 0);
            pose.mulPose(Axis.XP.rotation(Mth.lerp(partial, m.rollO, m.roll)));
            pose.translate(0, -1, 0);
            MobClient.draw(id + "_ball", pose, buffers, light, 0, 0, 0, 0, -1);
            pose.popPose();
        } else {
            MobClient.draw(k == Kind.GOOSE && air ? id + "_air" : id, pose, buffers, light, age, swing, amount, 0, -1);
            MobClient.draw(id + "_cloth", pose, buffers, light, age, swing, amount, 0, tint);
        }
        if (k == Kind.SNAIL && act) MobClient.draw(id + "_sail", pose, buffers, light, age, 0, 0, 0, tint);
        pose.popPose();
        super.render(m, yaw, partial, pose, buffers, light);
    }
}
