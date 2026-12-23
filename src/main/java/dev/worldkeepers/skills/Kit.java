package dev.worldkeepers.skills;

import dev.worldkeepers.core.*;
import dev.worldkeepers.skills.State.Zone;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

import java.util.*;

import static dev.worldkeepers.skills.Fight.*;
import static dev.worldkeepers.skills.Nodes.*;

/** What the techniques of one class do. One object per class, everything that changes lives in {@link State}. */
abstract class Kit {
    /** Results of {@link #cast}: nothing happened, the usual cooldown, no cooldown yet. Anything above is a cooldown in ticks. */
    static final int FAIL = -1, OK = 0, HELD = -2;
    static final Map<String, Kit> ALL = Map.of("swordsman", new Swordsman(), "archer", new Archer(), "mage", new Mage(), "assassin", new Assassin(), "guardian", new Guardian(), "summoner", new Summoner());

    static Kit of(ServerPlayer p) {
        return ALL.get(Keeper.of(p).tag().getString("class"));
    }

    /** down is false when a held key is let go. */
    abstract int cast(ServerPlayer p, State s, String id, boolean down);

    /** Whether a technique may be used although it is not ready, for a price paid here. */
    boolean pays(ServerPlayer p, State s, String id) {
        return false;
    }

    void tick(ServerPlayer p, State s) {}

    /** A blow of the player lands. Returns how much harder. */
    float strikes(ServerPlayer p, State s, Hit h) {
        return 1;
    }

    void kill(ServerPlayer p, State s, LivingEntity target) {}

    /** True when a blow does not reach the player at all. */
    boolean avoid(ServerPlayer p, State s, DamageSource src, LivingEntity attacker, float amount) {
        return false;
    }

    float soften(ServerPlayer p, State s, DamageSource src) {
        return 1;
    }

    void hurt(ServerPlayer p, State s, DamageSource src, float taken) {}

    void blocked(ServerPlayer p, State s, LivingEntity attacker, float amount) {}

    /** The player let a projectile fly. */
    void shot(ServerPlayer p, State s, Projectile shot) {}

    void landed(ServerPlayer p, State s, Projectile shot, Vec3 at) {}

    static void clean(ServerPlayer p) {
        Nodes.refresh(p);
        for (var a : List.of(Attributes.ATTACK_SPEED, Attributes.KNOCKBACK_RESISTANCE, Attributes.ENTITY_INTERACTION_RANGE, Attributes.GRAVITY, Attributes.MOVEMENT_SPEED, Attributes.STEP_HEIGHT)) attribute(p, a, "technique", 0, Operation.ADD_VALUE);
    }

    /** Foes close to a line on the ground. */
    static List<LivingEntity> onLine(ServerPlayer p, Vec3 a, Vec3 b, double width) {
        Vec3 d = b.subtract(a);
        double len = Math.max(.01, d.horizontalDistanceSqr());
        return foes(p, a.add(d.scale(.5)), d.length() / 2 + width).stream().filter(e -> {
            Vec3 v = e.position().subtract(a);
            double t = Math.clamp((v.x * d.x + v.z * d.z) / len, 0, 1);
            return v.subtract(d.scale(t)).horizontalDistance() < width + e.getBbWidth() / 2;
        }).toList();
    }
}
