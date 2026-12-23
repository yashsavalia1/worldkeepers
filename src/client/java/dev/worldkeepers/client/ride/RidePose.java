package dev.worldkeepers.client.ride;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** How a body looks while it rolls, slides, hangs, glides or swings. Public for the mixins only. */
public final class RidePose {
    private RidePose() {}

    public static void limbs(Player p, PlayerModel<?> m, float age) {
        String mode = RideClient.mode(p);
        if (mode.isEmpty()) return;
        float sway = Mth.sin(age * .16f) * .08f;
        switch (mode) {
            case "glide" -> {
                m.rightArm.setRotation(-2.95f, 0, .32f);
                m.leftArm.setRotation(-2.95f, 0, -.32f);
                m.rightLeg.setRotation(.24f + sway, 0, .06f);
                m.leftLeg.setRotation(.24f - sway, 0, -.06f);
            }
            case "swing" -> {
                m.rightArm.setRotation(-2.7f, 0, 0);
                m.leftArm.setRotation(.35f + sway, 0, -.45f);
                m.rightLeg.setRotation(.55f + sway, 0, .05f);
                m.leftLeg.setRotation(-.45f - sway, 0, -.05f);
            }
            case "hang" -> {
                m.rightArm.setRotation(-2.85f, 0, .12f);
                m.leftArm.setRotation(-2.85f, 0, -.12f);
                m.rightLeg.setRotation(.12f + sway, 0, 0);
                m.leftLeg.setRotation(-.25f, 0, 0);
            }
            case "roll" -> {
                m.rightArm.setRotation(-1.1f, -.4f, 0);
                m.leftArm.setRotation(-1.1f, .4f, 0);
                m.rightLeg.setRotation(-1.5f, 0, .05f);
                m.leftLeg.setRotation(-1.5f, 0, -.05f);
                m.head.xRot = .7f;
            }
            case "slide" -> {
                m.rightArm.setRotation(.6f, 0, .5f);
                m.leftArm.setRotation(-.4f, 0, -.7f);
                m.rightLeg.setRotation(-.15f, 0, .05f);
                m.leftLeg.setRotation(-.7f, 0, -.05f);
            }
            default -> {}
        }
        m.hat.copyFrom(m.head);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
    }

    public static void body(Player p, PoseStack pose, float yaw, float partial) {
        if (p.getVehicle() instanceof dev.worldkeepers.ride.Mount m) {
            pose.translate(0, .6, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partial, m.leanO, m.lean)));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, m.climbO, m.climb) * 70 - Mth.lerp(partial, m.pitchO, m.pitch)));
            pose.translate(0, -.6, 0);
            return;
        }
        String mode = RideClient.mode(p);
        if (mode.isEmpty()) return;
        float t = RideClient.age(p) + partial;
        switch (mode) {
            case "roll" -> {
                boolean me = p == Minecraft.getInstance().player;
                Vec3 v = me ? Motion.rolling() : RideClient.OTHERS.containsKey(p.getId()) ? RideClient.OTHERS.get(p.getId()).at() : p.getDeltaMovement();
                if (v.lengthSqr() < .001) return;
                Vec3 axis = new Vec3(v.z, 0, -v.x).normalize().yRot(-(180 - yaw) * Mth.DEG_TO_RAD);
                float turn = Mth.clamp(t / 9, 0, 1);
                pose.translate(0, .75, 0);
                pose.mulPose(new Quaternionf().rotationAxis(turn * Mth.TWO_PI, (float) axis.x, 0, (float) axis.z));
                float small = 1 - Mth.sin(turn * Mth.PI) * .22f;
                pose.scale(small, small, small);
                pose.translate(0, -.75 - Mth.sin(turn * Mth.PI) * .2, 0);
            }
            case "slide" -> pose.mulPose(Axis.XP.rotationDegrees(Math.min(1, t / 3) * 52));
            case "glide" -> {
                float far = Math.min(1, t / 6) * (18 + (float) Mth.clamp(p.getDeltaMovement().horizontalDistance() * 34, 0, 42));
                pose.translate(0, 2.05, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-far));
                pose.translate(0, -2.05, 0);
            }
            case "swing" -> {
                Vec3 v = p.getDeltaMovement().yRot(-(180 - yaw) * Mth.DEG_TO_RAD);
                pose.translate(0, 2, 0);
                pose.mulPose(Axis.XP.rotationDegrees((float) Mth.clamp(v.z * 34, -45, 45)));
                pose.mulPose(Axis.ZP.rotationDegrees((float) Mth.clamp(-v.x * 34, -45, 45)));
                pose.translate(0, -2, 0);
            }
            default -> {}
        }
    }
}
