package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Learn from the last hit you took. The first memory is the notch: strike, shot, spell or rush. */
final class Vanguard extends Family {
    private static final class Ward {
        String kind;
        int stopped;
        long until;
    }

    Vanguard(JsonObject json) {
        super(json, "LEARNED!", "NOTED!", "NOT TWICE!", "SEEN IT!");
        does(Type.SWORD, "Easier to parry the kind of attack that hit you last. The riposte copies what you parried.");
        does(Type.BOW, "A full arrow breaks off that kind of attack while the enemy is still winding up.");
        for (Type t : new Type[]{Type.SCYTHE, Type.GAUNTLETS, Type.FLAIL}) does(t, "What gets through to you is learned: your next hit answers in kind.");
        does(Type.STAFF, "The big spell turns the notch into a ward against that kind. The third one it stops is thrown back.");
        does(Type.DAGGERS, "While you dash, that kind goes right through you, and you come out behind the attacker.");
        does(Type.HAMMER, "Block that kind to grow plates. The slam fires them off.");
        does(Type.CATALYST, "Calls a straw recruit that draws attacks and learns. When it falls, the next one already knows.");
    }

    static String kind(ServerPlayer p, DamageSource source) {
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return "shot";
        if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.WITCH_RESISTANT_TO) || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.SONIC_BOOM)) return "spell";
        Entity by = source.getEntity();
        if (by == null) return "";
        if (source.getDirectEntity() != by && source.getDirectEntity() != null) return "shot";
        return by.getDeltaMovement().horizontalDistance() > .32 ? "rush" : "strike";
    }

    /** What the creature is about to do, in the same four words. */
    private static String coming(LivingEntity e) {
        return !(e instanceof WkMob w) ? "" : switch (w.windup()) {
            case "" -> "";
            case "shoot", "rain" -> "shot";
            case "beam", "cone", "zone", "lines", "pull", "push", "dark", "safe" -> "spell";
            case "charge", "leap", "blink" -> "rush";
            default -> "strike";
        };
    }

    private String notch(ItemStack s) {
        return memory(s).stream().filter(m -> !m.contains(":")).findFirst().orElse("");
    }

    private void notch(ServerPlayer p, ItemStack s, String kind) {
        if (kind.isEmpty() || kind.equals(notch(s))) return;
        List<String> list = memory(s);
        list.removeIf(m -> !m.contains(":"));
        list.addFirst(kind);
        memory(s, list);
        Strike.say(p, Strike.top(p), "NOTED: " + kind.toUpperCase(Locale.ROOT), bright, .8f);
    }

    @Override
    public List<String> hud(ItemStack s, Type type) {
        String n = notch(s);
        return n.isEmpty() ? List.of() : List.of(n.toUpperCase(Locale.ROOT));
    }

    @Override
    public void notes(ItemStack s, Type type, List<String> out) {
        out.add(notch(s).isEmpty() ? "No notch yet. Something has to hit you first." : "Notch: " + notch(s));
    }

    @Override
    float hurt(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        String kind = kind(p, source);
        Fighter f = Fighter.of(p);
        if (kind.isEmpty()) return amount;
        LivingEntity by = source.getEntity() instanceof LivingEntity e ? e : null;
        if (f.bag.get("phase") instanceof Long until && f.now < until && kind.equals(notch(s)) && by != null) {
            behind(p, by);
            return 0;
        }
        if (f.bag.get("ward") instanceof Ward w && w.kind.equals(kind) && f.now < w.until) {
            w.stopped++;
            Vis.orb(p.serverLevel(), p.position().add(0, 1, 0), 1.3f, bright, 8);
            Strike.sound(p, p.position(), SoundEvents.SHIELD_BLOCK, 1, 1 + w.stopped * .2f);
            Strike.say(p, Strike.top(p), w.stopped + " OF 3", bright, .8f);
            if (w.stopped < 3) return 0;
            f.bag.remove("ward");
            if (by != null) {
                Shot b = new Shot(p, Shot.ORB, bright, .7f);
                b.real = false;
                b.kind = DamageTypes.INDIRECT_MAGIC;
                b.damage = CombatSystem.damage(s) * 2.4f + amount;
                b.homing = by;
                b.heavy = true;
                b.onHit = (x, e) -> Strike.say(p, Strike.top(e), "RETURN TO SENDER!", bright, 1.3f);
                b.shoot(by.getEyePosition().subtract(p.getEyePosition()), 1.4f);
                p.level().addFreshEntity(b);
            }
            return 0;
        }
        notch(p, s, kind);
        if (t == Type.SCYTHE || t == Type.GAUNTLETS || t == Type.FLAIL) f.bag.put("copy", kind);
        return amount;
    }

    private void behind(ServerPlayer p, LivingEntity by) {
        Vec3 to = Strike.ground(p.serverLevel(), by.position().subtract(Strike.flat(by.getLookAngle()).scale(1.5)).add(0, .5, 0));
        Vis.beam(p.serverLevel(), p.position().add(0, 1, 0), to.add(0, 1, 0), .3f, bright, 8);
        if (p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(to))) {
            Vec3 d = by.position().subtract(to);
            p.teleportTo(p.serverLevel(), to.x, to.y, to.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), 0);
        }
        Fighter f = Fighter.of(p);
        f.behindUntil = f.now + 30;
        f.dashUntil = f.now + 6;
        Strike.say(p, Strike.top(by), "BEHIND YOU", bright, 1.1f);
    }

    @Override
    int parryWindow(ServerPlayer p, ItemStack s, DamageSource source, int ticks) {
        return kind(p, source).equals(notch(s)) ? 15 : ticks;
    }

    @Override
    void parried(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        Fighter.of(p).bag.put("copy", kind(p, source));
    }

    @Override
    float hit(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        String copy = (String) Fighter.of(p).bag.remove("copy");
        if (copy == null) return damage;
        Strike.say(p, Strike.top(target), "YOUR OWN " + copy.toUpperCase(Locale.ROOT), bright, 1.1f);
        switch (copy) {
            case "shot" -> {
                for (int i = -1; i <= 1; i++) dart(p, target, i * 25, damage * .5f);
            }
            case "spell" -> Moves.burst(p, this, target.getBoundingBox().getCenter(), 3, damage * .8f, List.of(target));
            case "rush" -> {
                Fx.launch(p, Strike.flat(p.getLookAngle()).scale(1.1).add(0, .15, 0));
                Strike.push(target, Strike.flat(p.getLookAngle()).scale(1).add(0, .4, 0));
                return damage * 1.4f;
            }
            default -> {
                Vis.slash(p.serverLevel(), p.getEyePosition().add(0, -.3, 0), p.getYRot(), p.getXRot(), 40, 3.6f, 180, 0xFFFFFF, 8);
                return damage * 1.7f;
            }
        }
        return damage;
    }

    private void dart(ServerPlayer p, LivingEntity target, float turn, float dmg) {
        Shot b = new Shot(p, Shot.FEATHER, bright, .4f);
        b.real = false;
        b.kind = DamageTypes.THROWN;
        b.damage = dmg;
        b.homing = target;
        b.shoot(Vec3.directionFromRotation(p.getXRot() - 8, p.getYRot() + turn), 1.2f);
        p.level().addFreshEntity(b);
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        String n = notch(s);
        if (!full || n.isEmpty()) return;
        shot.damage *= 1.15f;
        shot.onHit = (b, e) -> {
            if (e instanceof WkMob && !coming(e).equals(n)) return;
            Strike.stun(e, 30);
            Strike.puff(p, e.getEyePosition(), ParticleTypes.CRIT, 12, .2, .3);
            Strike.say(p, Strike.top(e), "NOT TODAY!", bright, 1.2f);
        };
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        String n = notch(s);
        if (n.isEmpty() || Fighter.of(p).bag.get("ward") instanceof Ward old && Fighter.of(p).now < old.until && old.kind.equals(n)) return false;
        Fighter f = Fighter.of(p);
        Ward w = new Ward();
        w.kind = n;
        w.until = f.now + 200 + (long) (200 * full);
        f.bag.put("ward", w);
        // Or one notch would keep that kind out for good, one ward after the other.
        List<String> list = memory(s);
        list.remove(n);
        memory(s, list);
        Strike.going(p, p.position(), (int) (w.until - f.now) / 20, 20, (now, i) -> {
            if (Fighter.of(now).bag.get("ward") == w) Vis.orb(now.serverLevel(), now.position().add(0, 1, 0), 1.25f, bright, 6);
        });
        Strike.sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, .6f, 1.4f);
        Strike.say(p, Strike.top(p), "NO " + n.toUpperCase(Locale.ROOT) + "S, PLEASE", bright, 1);
        return true;
    }

    @Override
    boolean dash(ServerPlayer p, ItemStack s) {
        Fighter f = Fighter.of(p);
        if (!notch(s).isEmpty()) {
            f.bag.put("phase", f.now + 22);
            // The dash itself must let that hit arrive, or nobody comes out behind.
            Strike.later(p, 1, now -> Fighter.of(now).dashUntil = 0);
        }
        return false;
    }

    @Override
    void blocked(ServerPlayer p, ItemStack s, Type t, DamageSource source, float stopped) {
        String kind = kind(p, source);
        if (kind.equals(notch(s))) charge(s, charge(s) + 20);
        else notch(p, s, kind);
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        if (charge < 33) return;
        List<LivingEntity> near = Strike.around(p, at, 14);
        int n = 3 + charge / 12;
        for (int i = 0; i < n; i++) {
            Shot b = new Shot(p, Shot.FEATHER, bright, .5f);
            b.setPos(p.position().add(0, 1.2, 0));
            b.real = false;
            b.kind = DamageTypes.THROWN;
            b.damage = dmg * .3f;
            b.pierce = 1;
            if (!near.isEmpty()) b.homing = near.get(i % near.size());
            b.life = 36;
            b.shoot(Vec3.directionFromRotation(-8, p.getYRot() + i * 360f / n), 1.1f);
            p.level().addFreshEntity(b);
        }
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        h.look("mob:worldkeepers:helper_recruit");
        h.taunt = 9;
        h.toughness(h.getMaxHealth() * 1.6f);
        for (String m : memory(s)) if (m.startsWith("recruit:")) learn(h, m.substring(8));
        h.onHurt = (source, amount) -> {
            String kind = kind(p, source);
            ItemStack held = p.getMainHandItem();
            if (kind.isEmpty()) return amount;
            boolean knows = held.getItem() == s.getItem() && memory(held).contains("recruit:" + kind);
            if (!knows && held.getItem() == s.getItem()) {
                List<String> list = memory(held);
                list.removeIf(m -> m.startsWith("recruit:"));
                list.add("recruit:" + kind);
                memory(held, list);
                learn(h, kind);
                Strike.say(p, Strike.top(h), "LEARNED!", bright, 1);
            }
            return knows ? amount * .5f : amount;
        };
    }

    private void learn(Helper h, String kind) {
        h.range = kind.equals("shot") || kind.equals("spell") ? 9 : 2.6;
        h.every = kind.equals("strike") ? 16 : 24;
        h.shots = kind.equals("shot") ? 2 : 1;
        h.shotColor = bright;
        h.onHit = switch (kind) {
            case "spell" -> (x, t) -> {
                if (x.owner() != null) Moves.burst(x.owner(), this, t.getBoundingBox().getCenter(), 2.2f, x.power * .6f, List.of(t));
            };
            case "rush" -> (x, t) -> Strike.push(t, Strike.flat(t.position().subtract(x.position())).scale(.7).add(0, .3, 0));
            default -> (x, t) -> {};
        };
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        if (target != null) Strike.hurt(p, target, dmg * .4f);
        Strike.effect(p, net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 40, 0);
        Vis.orb(p.serverLevel(), p.position().add(0, 1, 0), 1.1f, bright, 6);
    }
}
