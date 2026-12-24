package dev.worldkeepers.combat;

import dev.worldkeepers.core.*;
import dev.worldkeepers.enchanting.Hits;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Who is hit, how hard, and how it feels. */
final class Strike {
    private Strike() {}

    /** Something kept going by a player: a flame, a wall, a small moon. Ends when the player leaves, dies or changes worlds. */
    static final class Going {
        final Vec3 at;
        boolean over;

        Going(Vec3 at) {
            this.at = at;
        }
    }

    // ---- who

    /** An enemy, as opposed to a cow that happens to stand there. */
    static boolean foe(ServerPlayer p, Entity e) {
        if (!(e instanceof LivingEntity living) || !Hooks.mayHurt(p, e)) return false;
        if (living == Fighter.of(p).target) return true;
        if (e instanceof Mob m && (m.getTarget() instanceof Player || m.getTarget() instanceof Helper)) return true;
        return e instanceof WkMob w ? Content.str(w.json(), "mood", "hostile").equals("hostile") : e instanceof Enemy;
    }

    static List<LivingEntity> around(ServerPlayer p, Vec3 at, double near) {
        double r = near + Hits.wider(p);
        List<LivingEntity> out = p.serverLevel().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, r * 2, r * 2, r * 2), e -> foe(p, e) && gap(e, at) <= r);
        out.sort(Comparator.comparingDouble(e -> gap(e, at)));
        return out;
    }

    /** Distance from a point to the nearest part of a body. */
    static double gap(Entity e, Vec3 at) {
        return Math.sqrt(e.getBoundingBox().distanceToSqr(at));
    }

    static List<LivingEntity> cone(ServerPlayer p, double reach, double arc) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Entity direct = aim(p, reach) instanceof EntityHitResult h ? h.getEntity() : null;
        List<LivingEntity> out = p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach + 1), e -> {
            if (!Hooks.mayHurt(p, e) || gap(e, eye) > reach || e != direct && !p.hasLineOfSight(e)) return false;
            if (e == direct) return true;
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            // Width counts to the sides. Up and down it is forgiving, so that short ones are not missed.
            double side = Math.toDegrees(Math.acos(Math.clamp(flat(look).dot(flat(to)), -1, 1)));
            return foe(p, e) && (side <= arc / 2 || gap(e, eye) < .6) && Math.abs(to.normalize().y - look.y) < .9;
        });
        out.sort(Comparator.comparingDouble(e -> e == direct ? -1 : gap(e, eye)));
        return out;
    }

    static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 to, double width) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width + 1), e -> foe(p, e) && (e.getBoundingBox().inflate(width).clip(from, to).isPresent() || e.getBoundingBox().inflate(width).contains(from)));
    }

    static HitResult aim(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(range));
        BlockHitResult block = p.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(p.level(), p, eye, block.getLocation(), new AABB(eye, to).inflate(1), e -> Hooks.mayHurt(p, e), .25f);
        return entity != null ? entity : block;
    }

    /** Where a spell lands: at the feet of the creature aimed at, or on the ground below the end of the look. */
    static Vec3 spot(ServerPlayer p, double range) {
        HitResult hit = aim(p, range);
        return hit instanceof EntityHitResult e ? e.getEntity().position() : ground(p.serverLevel(), hit.getLocation().subtract(p.getLookAngle().scale(.2)));
    }

    static Vec3 ground(ServerLevel level, Vec3 at) {
        BlockHitResult b = level.clip(new ClipContext(at.add(0, .6, 0), at.add(0, -12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return b.getType() == HitResult.Type.MISS ? at : b.getLocation();
    }

    static LivingEntity nearest(ServerPlayer p, Vec3 at, double r) {
        List<LivingEntity> all = around(p, at, r);
        return all.isEmpty() ? null : all.getFirst();
    }

    static List<ServerPlayer> friends(ServerPlayer p, Vec3 at, double r) {
        return p.serverLevel().getPlayers(o -> o.isAlive() && !o.isSpectator() && o.position().distanceTo(at) <= r);
    }

    static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    static boolean behind(Entity attacker, LivingEntity target) {
        return flat(target.getLookAngle()).dot(flat(target.position().subtract(attacker.position()))) > .35;
    }

    /** "mob:ns:id" for our creatures, "type:minecraft:zombie" for the others. */
    static String look(Entity e) {
        return e instanceof WkMob w ? "mob:" + w.id() : "type:" + BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
    }

    static String nameOf(String look) {
        String id = look.substring(look.indexOf(':') + 1);
        if (look.startsWith("mob:")) for (String section : new String[]{"mobs", "npcs"}) {
            var json = Content.get(section, id);
            if (json != null) return Content.str(json, "name", id);
        }
        String path = id.substring(id.indexOf(':') + 1).replace('_', ' ');
        return path.isEmpty() ? "?" : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    // ---- how hard

    static DamageSource source(ServerPlayer p, Entity direct, ResourceKey<DamageType> type) {
        return new DamageSource(p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, p);
    }

    static boolean hurt(ServerPlayer p, LivingEntity t, float damage) {
        return hurt(p, t, damage, p, DamageTypes.PLAYER_ATTACK);
    }

    static boolean spell(ServerPlayer p, LivingEntity t, float damage) {
        return hurt(p, t, damage, p, DamageTypes.INDIRECT_MAGIC);
    }

    /** Every bit of damage from here goes through this. No family mechanic listens to it, so echoes cannot echo. */
    static boolean hurt(ServerPlayer p, LivingEntity t, float damage, Entity direct, ResourceKey<DamageType> type) {
        if (!Hooks.mayHurt(p, t)) return false;
        Fighter f = Fighter.of(p);
        f.fight();
        f.target = t;
        damage *= (float) (1 + (p.getAttributeValue(Attributes.ATTACK_DAMAGE) - 1) * .1);
        // What a helper does by itself counts by the weapon that called it, see Hits.
        ItemStack with = direct instanceof Shot b ? b.weapon : direct instanceof Helper ? ItemStack.EMPTY : p.getMainHandItem();
        damage = Hits.before(p, t, with, damage);
        if (!f.inEffect) {
            f.inEffect = true;
            for (Hooks.Effect e : f.worn()) damage = e.hit(p, t, damage);
            f.inEffect = false;
        }
        Vec3 before = t.getDeltaMovement();
        t.invulnerableTime = 0;
        boolean done = t.hurt(source(p, direct, type), damage);
        t.invulnerableTime = 0;
        // Fast weapons and spells nudge. The weapon itself decides who flies.
        if (done && !(t instanceof EnderDragon)) t.setDeltaMovement(before.add(t.getDeltaMovement().subtract(before).scale(.45)));
        if (done) Hits.after(p, t, with, direct instanceof Shot);
        return done;
    }

    /** A hit by the weapon itself: the family joins in. */
    static boolean hit(ServerPlayer p, LivingEntity t, ItemStack s, float damage, boolean heavy, Entity direct, ResourceKey<DamageType> type) {
        if (!(s.getItem() instanceof Weapon w)) return hurt(p, t, damage, direct, type);
        if (!Hooks.mayHurt(p, t)) return false;
        Fighter f = Fighter.of(p);
        f.fight();
        if (w.type == Type.DAGGERS || w.type == Type.THROWING) {
            if (behind(direct, t) || f.now < f.behindUntil) {
                damage *= 1.6f;
                ServerLevel level = p.serverLevel();
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, t.getX(), t.getY(.7), t.getZ(), 8, .2, .2, .2, .3);
                if (level.random.nextInt(4) == 0) Fx.popup(level, top(t), "FROM BEHIND", 0xE8E4DA, .6f);
            }
        }
        if (f.now < f.riposteUntil) {
            f.riposteUntil = 0;
            damage *= 1.6f;
            Fx.popup(p.serverLevel(), top(t), "RIPOSTE!", 0xFFFFFF, .9f);
        }
        damage = w.family.hit(p, s, w.type, t, damage, heavy);
        if (!hurt(p, t, damage, direct, type)) return false;
        f.hitAt = f.now;
        f.struck = true;
        w.family.landed(p, s, w.type, t, damage, heavy);
        float dealt = damage;
        CombatSystem.LISTENERS.forEach(l -> l.landed(p, t, s, dealt, heavy));
        return true;
    }

    // ---- how it feels

    static Vec3 top(Entity e) {
        return e.position().add(0, e.getBbHeight() + .3, 0);
    }

    static void say(ServerPlayer p, Vec3 at, String word, int color, float scale) {
        Fx.popup(p.serverLevel(), at, word, color, scale);
    }

    /** weight 0 to 3. Only the one who hits sees the picture stop. */
    static void feel(ServerPlayer p, Vec3 at, int weight, boolean heavy) {
        int w = weight + (heavy ? 1 : 0);
        Fx.send(p, new CombatNet.Stop(25 + 28 * w));
        if (w > 0) Fx.shake(p.serverLevel(), at, 6 + w * 3, .16f * w * w, 4 + w * 2);
        var sound = w >= 3 ? SoundEvents.PLAYER_ATTACK_CRIT : w >= 1 ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK;
        float pitch = 1.15f - w * .13f + p.getRandom().nextFloat() * .12f;
        Fx.sound(p.level(), at, sound, 1, pitch);
        if (w >= 2) Fx.sound(p.level(), at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .7f);
    }

    static ParticleOptions dust(int color, float size) {
        return new DustParticleOptions(new Vector3f((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f), size);
    }

    static void puff(ServerPlayer p, Vec3 at, ParticleOptions particle, int n, double spread, double speed) {
        p.serverLevel().sendParticles(particle, at.x, at.y, at.z, n, spread, spread, spread, speed);
    }

    static void sound(ServerPlayer p, Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        Fx.sound(p.level(), at, sound, volume, pitch);
    }

    static void effect(LivingEntity e, net.minecraft.core.Holder<MobEffect> effect, int ticks, int level) {
        e.addEffect(new MobEffectInstance(effect, ticks, level, false, false, e instanceof Player));
    }

    /** Stands there and does nothing. */
    static void stun(LivingEntity e, int ticks) {
        if (e instanceof WkMob w) w.stagger(ticks);
        else {
            effect(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, 5);
            effect(e, MobEffects.WEAKNESS, ticks, 4);
        }
    }

    /** Bosses and other heavy ones move less. */
    static void push(LivingEntity e, Vec3 v) {
        double keep = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (keep > 0) Fx.push(e, v.scale(keep));
    }

    // ---- later

    static ServerPlayer online(ServerPlayer p, ServerLevel level) {
        ServerPlayer now = level.getServer().getPlayerList().getPlayer(p.getUUID());
        return now != null && now.isAlive() && now.serverLevel() == level ? now : null;
    }

    static void later(ServerPlayer p, int ticks, Consumer<ServerPlayer> run) {
        ServerLevel level = p.serverLevel();
        Sched.in(ticks, () -> {
            ServerPlayer now = online(p, level);
            if (now != null) run.accept(now);
        });
    }

    static Going going(ServerPlayer p, Vec3 at, int times, int every, BiConsumer<ServerPlayer, Integer> run) {
        ServerLevel level = p.serverLevel();
        Going g = new Going(at);
        Sched.repeat(times, every, i -> {
            if (g.over) return;
            ServerPlayer now = online(p, level);
            if (now == null) g.over = true;
            else run.accept(now, i);
            if (i == times - 1) g.over = true;
        });
        return g;
    }
}
