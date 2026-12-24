package dev.worldkeepers.worlds;

import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The Healing Flask, the Safety Rope, and the two attacks only the Iron Giant has. */
final class WorkshopExtra {
    private static final ParticleOptions STEEL = new DustParticleOptions(new Vector3f(.35f, .38f, .42f), 1f), YELLOW = new DustParticleOptions(new Vector3f(1f, .76f, .2f), 1.6f);

    private WorkshopExtra() {}

    static void init() {
        WorkshopRelics.init();
        Hooks.attack("workshop:haul", (mob, target, json, tick) -> haul(mob, target, tick));
        Hooks.attack("workshop:borrowed_crane", (mob, target, json, tick) -> crane(mob, target, tick));
        // The old armour still names this one. It goes with it.
        Hooks.effect("workshop:apron", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer player, DamageSource source, float damage) {
                return source.getEntity() != null && player.getRandom().nextInt(8) == 0 ? 0 : damage;
            }
        });
        Hooks.effect("workshop:two_cups", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer player) {
                if (player.tickCount % 100 == 0 && player.getHealth() < player.getMaxHealth() * .5f) player.heal(3);
            }
        });
        Hooks.effect("workshop:spirit_level", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer player) {
                Workshop.stood(player);
                if (player.hurtTime < 4 || player.onGround()) return;
                for (int i = 1; i < 6; i++) if (!player.level().getBlockState(player.blockPosition().below(i)).isAir()) return;
                Vec3 safe = Workshop.safe(player);
                if (safe != null && safe.distanceToSqr(player.position()) < 100) Fx.launch(player, safe.subtract(player.position()).normalize().scale(.6).add(0, .35, 0));
            }
        });
    }

    /** His chain flies in a straight line and brings back what it catches. */
    private static boolean haul(WkMob mob, LivingEntity target, int tick) {
        if (!(mob.level() instanceof ServerLevel level) || target == null) return true;
        Vec3 from = mob.position().add(0, mob.getBbHeight() * .6, 0), dir = Vec3.directionFromRotation(0, mob.getYRot()), to = from.add(dir.scale(20));
        if (tick < 6) {
            Fx.line(level, ParticleTypes.CRIT, from, from.add(dir.scale(4 + tick * 3.2)), .4);
            if (tick == 0) Fx.sound(level, from, Sounds.get("sfx.whoosh"), 2, .6f);
            return false;
        }
        Vec3 d = target.position().subtract(from);
        double along = d.x * dir.x + d.z * dir.z, off = Math.abs(d.x * dir.z - d.z * dir.x);
        if (along > 0 && along < 20 && off < 1.5 && mob.hasLineOfSight(target) && Hooks.mayHurt(mob, target)) {
            mob.strike(target, .5);
            Fx.launch(target, new Vec3(-dir.x * (.5 + along * .11), .45, -dir.z * (.5 + along * .11)));
            Fx.popup(level, target.position().add(0, 2, 0), "GOTCHA!", 0xC5D0D9);
            Fx.line(level, ParticleTypes.CRIT, from, target.position().add(0, 1, 0), .3);
        } else Fx.sound(level, to, Sounds.get("sfx.clang"), 1, 1.2f);
        return true;
    }

    /** A crate comes down where the target stood when he looked up. */
    private static boolean crane(WkMob mob, LivingEntity target, int tick) {
        if (!(mob.level() instanceof ServerLevel level) || target == null) return true;
        String key = "workshop_crate";
        if (tick == 0) {
            mob.getTags().removeIf(t -> t.startsWith(key));
            mob.addTag(key + "|" + target.getX() + "|" + target.getY() + "|" + target.getZ());
        }
        String[] at = mob.getTags().stream().filter(t -> t.startsWith(key)).findFirst().orElse("").split("\\|");
        if (at.length < 4) return true;
        Vec3 spot = new Vec3(Double.parseDouble(at[1]), Double.parseDouble(at[2]), Double.parseDouble(at[3]));
        if (tick < 26) {
            Fx.ring(level, YELLOW, spot.add(0, .15, 0), 4.5 - tick * .05, 30);
            level.sendParticles(STEEL, spot.x, spot.y + 24 - tick * .9, spot.z, 26, 1.6, .4, 1.6, 0);
            return false;
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(spot, spot).inflate(4.5, 3, 4.5), e -> e != mob && Hooks.mayHurt(mob, e))) {
            mob.strike(e, 1);
            Fx.launch(e, e.position().subtract(spot).multiply(1, 0, 1).normalize().scale(.7).add(0, .5, 0));
        }
        Fx.boom(level, mob, spot, 0);
        Fx.shake(level, spot, 40, 2.4f, 16);
        Fx.sound(level, spot, Sounds.get("sfx.clang"), 2, .6f);
        return true;
    }
}
