package dev.worldkeepers.client.combat;

import dev.worldkeepers.combat.CombatNet;
import dev.worldkeepers.combat.Sets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Jumps in the air and steering there: Spring armor, and Moon armor from level 3 on. ride/Motion asks before the glider opens. */
public final class Jumps {
    private static int used;

    private Jumps() {}

    private static int most(LocalPlayer p) {
        return (Sets.worn(p, "workshop", 1) ? 1 : 0) + (Sets.worn(p, "borrowed_moon", 4) ? 1 : 0);
    }

    /** The jump key was pressed in the air. True: it became a jump. */
    public static boolean jump(LocalPlayer p) {
        if (used >= most(p) || p.getAbilities().flying || p.isInWater() || p.isPassenger()) return false;
        used++;
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x * 1.05, .46, v.z * 1.05);
        p.fallDistance = 0;
        p.playSound(SoundEvents.SLIME_BLOCK_FALL, .7f, 1.5f);
        for (int i = 0; i < 8; i++) p.level().addParticle(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), p.getRandom().nextGaussian() * .08, .01, p.getRandom().nextGaussian() * .08);
        ClientPlayNetworking.send(new CombatNet.AirJump());
        return true;
    }

    static void tick(LocalPlayer p) {
        if (p.onGround() || p.onClimbable() || p.isInWater()) {
            used = 0;
            return;
        }
        if (p.getAbilities().flying || p.isPassenger() || p.isFallFlying() || !Sets.worn(p, "borrowed_moon", 3)) return;
        Vec3 wish = new Vec3(p.input.leftImpulse, 0, p.input.forwardImpulse);
        if (wish.lengthSqr() < .01) return;
        Vec3 v = p.getDeltaMovement(), now = v.add(wish.normalize().yRot(-p.getYRot() * Mth.DEG_TO_RAD).scale(.035));
        double flat = now.horizontalDistance(), most = Math.max(.34, v.horizontalDistance());
        if (flat > most) now = new Vec3(now.x * most / flat, now.y, now.z * most / flat);
        p.setDeltaMovement(now);
    }
}
