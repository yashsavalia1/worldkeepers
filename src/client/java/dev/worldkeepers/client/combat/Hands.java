package dev.worldkeepers.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.combat.Type;
import dev.worldkeepers.combat.Weapon;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** How a weapon moves in the first person. */
public final class Hands {
    private Hands() {}

    /** False: the game's own swing. */
    public static boolean swing(PoseStack pose, HumanoidArm arm, float t) {
        var p = Minecraft.getInstance().player;
        if (p == null || t <= 0 || !(p.getMainHandItem().getItem() instanceof Weapon w)) return false;
        boolean second = arm != p.getMainArm();
        if (second && !(w.type.pair() && p.getOffhandItem().isEmpty())) return false;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float out = Mth.sin(Mth.sqrt(t) * Mth.PI), late = Mth.sin(t * Mth.PI);
        switch (w.type) {
            case SPEAR -> {
                pose.translate(-side * .25f * out, .1f * out, -1.1f * out);
                pose.mulPose(Axis.YP.rotationDegrees(side * 45));
                pose.mulPose(Axis.XP.rotationDegrees(-82 * out));
                pose.mulPose(Axis.YP.rotationDegrees(side * -45));
            }
            case HAMMER -> over(pose, side, t);
            case GAUNTLETS -> {
                if (CombatClient.step == 2) {
                    // From below.
                    float low = Mth.sin(Math.min(1, t * 2.5f) * Mth.PI), up = t < .3f ? 0 : Mth.sin((t - .3f) / .7f * Mth.PI);
                    pose.translate(-side * .4f * up, -.3f * low + .55f * up, -.5f * up);
                    pose.mulPose(Axis.XP.rotationDegrees(45 * up));
                } else {
                    pose.translate(-side * .38f * out, .2f * out, -.85f * out);
                    pose.mulPose(Axis.YP.rotationDegrees(side * 14 * out));
                    pose.mulPose(Axis.ZP.rotationDegrees(side * -35 * out));
                }
            }
            case SCYTHE -> {
                boolean back = CombatClient.step == 1;
                if (CombatClient.step == 2) {
                    // Out on one side, in again on the other.
                    float x = t < .5f ? -3.6f * t : 1.8f * (1 - t) * 2;
                    pose.translate(side * x, .15f * late, -.35f * late);
                    pose.mulPose(Axis.ZP.rotationDegrees(side * 78 * late));
                } else {
                    pose.translate(side * (back ? -1.3f * late + .5f * out : -1.35f * out + .3f * late), .1f * late, -.4f * late);
                    pose.mulPose(Axis.YP.rotationDegrees(side * (back ? -55 : 60) * late));
                    pose.mulPose(Axis.ZP.rotationDegrees(side * (back ? 60 : 72) * out));
                }
                pose.mulPose(Axis.XP.rotationDegrees(-30 * late));
            }
            case FLAIL -> {
                // Once round over the head, then forward.
                float round = t < .55f ? t / .55f : 1, hit = t < .45f ? 0 : Mth.sin((t - .45f) / .55f * Mth.PI);
                pose.translate(-side * .45f * hit, .3f * Mth.sin(round * Mth.PI) - .1f * hit, -.6f * hit);
                pose.mulPose(Axis.ZP.rotationDegrees(side * (CombatClient.step == 1 ? -360 : 360) * (1 - (1 - round) * (1 - round))));
                pose.mulPose(Axis.XP.rotationDegrees(-85 * hit));
            }
            case CANNON -> {
                if (CombatClient.struck(w)) {
                    float kick = t < .2f ? t / .2f : (1 - t) / .8f;
                    pose.translate(0, .06f * kick, .34f * kick);
                    pose.mulPose(Axis.XP.rotationDegrees(34 * kick * kick));
                } else {
                    pose.translate(-side * .18f * late, -.16f * late, .1f * late);
                    pose.mulPose(Axis.ZP.rotationDegrees(side * 32 * late));
                    pose.mulPose(Axis.XP.rotationDegrees(26 * late));
                }
            }
            case SWORD, GREATSWORD, DAGGERS, SHIELD -> {
                if (CombatClient.step == 2) {
                    over(pose, side, t);
                    return true;
                }
                boolean back = CombatClient.step == 1 && !second;
                pose.translate(side * (back ? -.75f + 1.2f * t : -.55f * out) * (back ? late : 1), .12f * late, -.35f * out);
                pose.mulPose(Axis.YP.rotationDegrees(side * 45));
                pose.mulPose(Axis.ZP.rotationDegrees(side * out * (back ? 70 : -75)));
                pose.mulPose(Axis.XP.rotationDegrees(-72 * out));
                pose.mulPose(Axis.YP.rotationDegrees(side * (-45 + (back ? -50 : 35) * late)));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Up first, then down with everything it has. */
    private static void over(PoseStack pose, int side, float t) {
        float up = t < .4f ? t / .4f : 0, down = t < .4f ? 0 : Mth.sin(Math.min(1, (t - .4f) / .35f) * Mth.HALF_PI) * (t > .8f ? (1 - t) / .2f : 1);
        pose.translate(-side * .3f * (up + down), .45f * up - .25f * down, -.25f * up - .5f * down);
        pose.mulPose(Axis.YP.rotationDegrees(side * 45));
        pose.mulPose(Axis.XP.rotationDegrees(38 * up - 95 * down));
        pose.mulPose(Axis.YP.rotationDegrees(side * -45));
    }

    public static void hold(PoseStack pose, HumanoidArm arm) {
        var p = Minecraft.getInstance().player;
        if (p == null || !p.isUsingItem() || !(p.getUseItem().getItem() instanceof Weapon w)) return;
        HumanoidArm used = p.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
        if (arm != used) return;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        if (w.type == Type.FLAIL) {
            float a = (p.getTicksUsingItem() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) * Math.min(1.5f, .8f + p.getTicksUsingItem() * .012f);
            pose.translate(-side * .3f + Mth.cos(a) * .14f, .42f, -.1f + Mth.sin(a) * .14f);
            pose.mulPose(Axis.YP.rotation(-a));
            pose.mulPose(Axis.ZP.rotationDegrees(62));
        } else if (w.type == Type.GREATSWORD) {
            // Swung back over the shoulder. The game then aims it like a trident, blade at the sky; the second half undoes that.
            pose.translate(-side * .2f, .1f, -.2f);
            pose.mulPose(Axis.ZP.rotationDegrees(side * -12));
            pose.mulPose(Axis.XP.rotationDegrees(12));
            pose.mulPose(Axis.YP.rotationDegrees(side * 45));
            pose.mulPose(Axis.ZP.rotationDegrees(side * 9.785f));
            pose.mulPose(Axis.YP.rotationDegrees(side * -35.3f));
            pose.mulPose(Axis.XP.rotationDegrees(55));
            pose.translate(side * .5f, -.7f, -.1f);
        } else if (w.type == Type.SHIELD) pose.translate(-side * .45f, .22f, .1f);
        else if (w.type == Type.HAMMER) {
            // Lower than a sword: the head is too thick for the middle of the screen.
            pose.translate(-side * .3f, -.08f, -.15f);
            pose.mulPose(Axis.YP.rotationDegrees(side * 25));
            pose.mulPose(Axis.ZP.rotationDegrees(side * 50));
        } else if (w.type.guard > 0) {
            pose.translate(-side * .22f, .16f, .1f);
            pose.mulPose(Axis.YP.rotationDegrees(side * 20));
            pose.mulPose(Axis.ZP.rotationDegrees(side * 62));
        } else if (w.type == Type.STAFF || w.type == Type.SPELLBOOK) {
            float shake = Mth.sin(p.tickCount * .9f) * .008f;
            pose.translate(-side * .16f, .1f + shake, -.18f);
            pose.mulPose(Axis.XP.rotationDegrees(-16));
        }
    }
}
