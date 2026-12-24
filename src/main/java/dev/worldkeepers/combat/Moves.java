package dev.worldkeepers.combat;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.enchanting.Hits;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What the hands do. The family gets its word at every step. */
final class Moves {
    private Moves() {}

    static void swing(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        if (!(s.getItem() instanceof Weapon w) || !p.isAlive() || p.isSpectator()) return;
        if (p.isUsingItem()) {
            if (w.type.guard == 0) return;
            if (w.type == Type.HAMMER) p.stopUsingItem();
        }
        Fighter f = Fighter.of(p);
        // The client may be two ticks ahead.
        if (f.now < f.ready - 2) return;
        f.step = f.now > f.ready + 16 ? 0 : (f.step + 1) % 3;
        // From when it was due, or two ticks early every time would make fast weapons twice as fast.
        f.ready = Math.max(f.now, f.ready) + w.pace(p);
        int step = f.step;
        boolean heavy = step == 2 && w.type.blade();
        f.struck = true;
        CombatSystem.LISTENERS.forEach(l -> l.swung(p, s, step, heavy));
        knock(p);
        if (w.type.wind == 0) act(p, s, w, step, heavy);
        else {
            Strike.sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, .45f);
            Strike.later(p, w.type.wind, now -> {
                if (now.getMainHandItem().getItem() == w) act(now, now.getMainHandItem(), w, step, heavy);
            });
        }
    }

    /** With a weapon in hand the game never attacks a block, so the swing has to do it, and say why nothing breaks. */
    private static void knock(ServerPlayer p) {
        Fighter f = Fighter.of(p);
        BlockPos last = f.digs;
        f.digs = null;
        if (!(p.pick(p.blockInteractionRange(), 1, false) instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK || knock(p, h, false) || f.fighting()) return;
        BlockPos at = h.getBlockPos();
        BlockSystem.struck(p, at);
        f.dug = at.equals(last) ? f.dug + 1 : 1;
        f.digs = at;
        if (f.dug % 4 == 0 && p.level().getBlockState(at).getDestroySpeed(p.level(), at) >= 0) p.displayClientMessage(Component.literal("Weapons don't dig. Take a tool, or an empty hand."), true);
    }

    /** shot: the bolt of a swing that has already knocked here, or three pages at once, count as one knock. */
    static boolean knock(ServerPlayer p, BlockHitResult h, boolean shot) {
        if (!BlockSystem.answers(p.level().getBlockState(h.getBlockPos()))) return false;
        Fighter f = Fighter.of(p);
        if (shot && f.knocked != null && h.getBlockPos().closerThan(f.knocked, 3) && f.now - f.knockedAt < 8) return true;
        f.knocked = h.getBlockPos();
        f.knockedAt = f.now;
        AttackBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, h.getBlockPos(), h.getDirection());
        return true;
    }

    static void act(ServerPlayer p, ItemStack s, Weapon w, int step, boolean heavy) {
        float dmg = CombatSystem.damage(s) * w.type.power;
        switch (w.type) {
            case STAFF, CATALYST, TOTEM -> {
                Shot b = bolt(p, s, w, dmg, 0);
                LivingEntity near = Strike.aim(p, 24) instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity e ? e : null;
                if (w.type == Type.STAFF && step == 2) {
                    b.size(.55f);
                    b.damage = dmg * 1.7f;
                    b.pierce = 3;
                    Strike.sound(p, p.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, .8f, .7f);
                }
                if (w.type == Type.CATALYST) {
                    b.homing = near != null ? near : Strike.nearest(p, p.position().add(p.getLookAngle().scale(6)), 6);
                    b.shoot(p.getLookAngle().add(0, .12, 0), .95f);
                }
                if (w.type == Type.TOTEM) {
                    b.size(.45f);
                    b.gravity(.045f);
                    b.shoot(p.getLookAngle().add(0, .22, 0), 1.05f);
                    b.onEnd = (shot, at) -> {
                        ServerPlayer now = shot.owner();
                        if (now != null) burst(now, w.family, at, 2.8f, dmg, shot.seen);
                    };
                }
                w.family.bolt(p, s, b);
                fly(p, s, b, false);
                if (w.type != Type.STAFF && near != null) Fighter.of(p).target = near;
            }
            case SPELLBOOK -> {
                int wide = step == 2 ? 3 : 1;
                for (int i = -wide; i <= wide; i++) {
                    Shot b = bolt(p, s, w, dmg, i * 9);
                    w.family.bolt(p, s, b);
                    fly(p, s, b, false);
                }
            }
            case THROWING -> knife(p, s, w, dmg, 0, step == 2);
            case CANNON -> Heavy.fire(p, s, w, dmg);
            case GAUNTLETS -> {
                if (!Heavy.toss(p, s, w)) melee(p, s, w, step, heavy, 1);
            }
            case HAMMER -> slam(p, s, w, dmg);
            default -> melee(p, s, w, step, heavy, 1);
        }
    }

    /** Reach from skills, drinks and relics. */
    private static float longer(ServerPlayer p) {
        return (float) (p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) - p.getAttributeBaseValue(Attributes.ENTITY_INTERACTION_RANGE));
    }

    static void melee(ServerPlayer p, ItemStack s, Weapon w, int step, boolean heavy, float boost) {
        Type t = w.type;
        Family fam = w.family;
        if (fam.swing(p, s, t, step, heavy)) return;
        // A bow's power is that of a full draw.
        float power = t == Type.BOW || t == Type.CROSSBOW ? .4f : t.power, dmg = CombatSystem.damage(s) * power * boost * (heavy ? 1.5f : 1);
        float reach = t.reach + (heavy ? .5f : 0) + longer(p), arc = heavy ? t == Type.SCYTHE ? 360 : Math.max(40, t.arc * .7f) : t.arc;
        ServerLevel level = p.serverLevel();
        slash(p, w, step, heavy, reach, arc);
        List<LivingEntity> hit = Strike.cone(p, reach, arc);
        int n = 0;
        for (LivingEntity e : hit) {
            float cut = t == Type.SCYTHE ? Heavy.reap(e) : 1;
            if (!Strike.hit(p, e, s, cut * (n == 0 ? dmg : dmg * (t == Type.GREATSWORD ? .75f : t == Type.SCYTHE ? .9f : t == Type.SWORD ? .5f : t == Type.DAGGERS ? .4f : .7f)), heavy, p, DamageTypes.PLAYER_ATTACK)) continue;
            n++;
            Vec3 away = Strike.flat(e.position().subtract(p.position()));
            double push = (t == Type.SHIELD ? .55 : .1 * t.weight) + (heavy ? .3 : 0);
            if (t == Type.SCYTHE) push = Strike.gap(e, p.position()) > 1.4 ? -.42 : 0;
            if (push != 0) Strike.push(e, away.scale(push).add(0, heavy ? .18 : .04, 0));
            level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(.6), e.getZ(), 5 + t.weight * 3, .2, .3, .2, .25);
            level.sendParticles(fam.dust(), e.getX(), e.getY(.6), e.getZ(), 6, .25, .3, .25, 0);
        }
        if (n == 0) {
            Strike.sound(p, p.position(), t == Type.DAGGERS ? SoundEvents.PLAYER_ATTACK_NODAMAGE : SoundEvents.PLAYER_ATTACK_SWEEP, .5f, heavy ? .8f : 1.2f - t.weight * .15f);
            return;
        }
        Strike.feel(p, hit.getFirst().position(), t.weight, heavy);
        if (t == Type.GAUNTLETS) Heavy.flurry(p, hit.getFirst());
        if (heavy && level.random.nextInt(3) == 0) Strike.say(p, Strike.top(hit.getFirst()), fam.word(p.getRandom()), fam.bright, 1);
    }

    private static void slash(ServerPlayer p, Weapon w, int step, boolean heavy, float reach, float arc) {
        if (w.type == Type.GAUNTLETS) {
            Vec3 side = Vec3.directionFromRotation(0, p.getYRot() + (step == 1 ? -90 : 90)).scale(.3), from = p.getEyePosition().add(0, -.3, 0).add(side);
            Vis.beam(p.serverLevel(), from.add(p.getLookAngle().scale(.9)), from.add(p.getLookAngle().scale(heavy ? 2.8 : 2.1)), heavy ? .5f : .28f, w.family.bright, 4);
            return;
        }
        float roll = w.type == Type.SCYTHE ? step == 1 ? 186 : -6 : w.type == Type.FLAIL ? step == 1 ? 200 : heavy ? 60 : -20 : w.type == Type.GREATSWORD ? step == 1 ? 184 : heavy ? 80 : -4 : step == 0 ? -24 : step == 1 ? 204 : 84;
        Vec3 at = p.getEyePosition().add(0, -.35, 0);
        if (w.type == Type.SPEAR) Vis.beam(p.serverLevel(), at.add(p.getLookAngle().scale(.8)), at.add(p.getLookAngle().scale(reach)), heavy ? .35f : .18f, w.family.bright, 5);
        else Vis.slash(p.serverLevel(), at, p.getYRot(), p.getXRot(), roll, reach * .85f, arc >= 360 ? 360 : Math.min(200, arc + 25), w.family.bright, w.type.weight > 1 ? 8 : 6);
    }

    /** A weapon with a full head hits wider and harder. */
    static void slam(ServerPlayer p, ItemStack s, Weapon w, float dmg) {
        ServerLevel level = p.serverLevel();
        int charge = w.family.charge(s);
        if (charge >= 33) w.family.spend(s);
        else charge = 0;
        Vec3 at = Strike.ground(level, p.position().add(Strike.flat(p.getLookAngle()).scale(2.1 + longer(p) * .5)).add(0, .5, 0));
        float r = 2.5f + charge * .017f + longer(p) * .5f, power = dmg * (1 + charge * .009f);
        boolean big = charge > 0;
        List<LivingEntity> hit = Strike.around(p, at, r);
        for (LivingEntity e : hit) {
            if (Strike.hit(p, e, s, power, big, p, DamageTypes.PLAYER_ATTACK)) Strike.push(e, Strike.flat(e.position().subtract(at)).scale(.25 + charge * .004).add(0, .3 + charge * .004, 0));
        }
        Vis.ring(level, at.add(0, .08, 0), r + .6f, w.family.bright, big ? 12 : 8);
        var ground = level.getBlockState(net.minecraft.core.BlockPos.containing(at).below());
        if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + .1, at.z, 24 + charge / 2, r * .35, .1, r * .35, .2);
        Strike.sound(p, at, big ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, 1, big ? .8f : 1.1f);
        if (!hit.isEmpty() || big) {
            Strike.feel(p, at, 3, big);
            if (big || level.random.nextInt(3) == 0) Strike.say(p, at.add(0, 1.8, 0), big ? w.family.word(p.getRandom()) : "BONK!", w.family.bright, big ? 1.5f : 1);
        }
        w.family.slam(p, s, at, r, charge, power);
        CombatSystem.LISTENERS.forEach(l -> l.slammed(p, at, r));
    }

    // ---- things that fly

    static Shot bolt(ServerPlayer p, ItemStack s, Weapon w, float dmg, float spread) {
        Shot b = new Shot(p, Shot.ORB, w.family.bright, .32f);
        b.kind = DamageTypes.INDIRECT_MAGIC;
        b.damage = dmg;
        b.life = 40;
        b.shoot(Vec3.directionFromRotation(p.getXRot(), p.getYRot() + spread), 1.5f);
        Strike.sound(p, p.position(), SoundEvents.AMETHYST_BLOCK_HIT, .8f, 1.3f + p.getRandom().nextFloat() * .3f);
        Strike.sound(p, p.position(), SoundEvents.BLAZE_SHOOT, .16f, 1.9f);
        return b;
    }

    private static void knife(ServerPlayer p, ItemStack s, Weapon w, float dmg, float spread, boolean jumps) {
        Shot b = new Shot(p, Shot.ITEM, w.family.bright, .5f);
        b.item(s);
        b.kind = DamageTypes.THROWN;
        b.damage = dmg;
        b.gravity(.02f);
        b.life = 60;
        b.shoot(Vec3.directionFromRotation(p.getXRot(), p.getYRot() + spread), 1.7f);
        Strike.sound(p, p.position(), SoundEvents.TRIDENT_THROW.value(), .5f, 1.6f);
        w.family.shot(p, s, w.type, b, false);
        if (jumps) jump(b, 2);
        fly(p, s, b, false);
    }

    /** Goes on to so many others nearby. */
    private static void jump(Shot shot, int left) {
        var hit = shot.onHit;
        shot.onHit = (b, e) -> {
            hit.accept(b, e);
            ServerPlayer p = b.owner();
            LivingEntity next = p == null || left == 0 ? null : Strike.around(p, e.getBoundingBox().getCenter(), 9).stream().filter(x -> x != e && !b.seen.contains(x)).findFirst().orElse(null);
            if (next == null) return;
            Shot c = new Shot(p, b.look(), b.color(), b.size());
            c.item(b.item());
            c.weapon = b.weapon;
            c.kind = b.kind;
            c.damage = b.damage * .7f;
            c.real = false;
            c.life = 30;
            c.seen.addAll(b.seen);
            c.homing = next;
            c.setPos(e.getBoundingBox().getCenter());
            c.shoot(next.getBoundingBox().getCenter().subtract(c.position()), 1.4f);
            jump(c, left - 1);
            p.level().addFreshEntity(c);
        };
    }

    static void fly(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
        shot.weapon = s.copy();
        CombatSystem.LISTENERS.forEach(l -> l.shot(p, s, shot, full));
        p.level().addFreshEntity(shot);
    }

    // ---- right click

    static void special(ServerPlayer p, ItemStack s, Weapon w) {
        float dmg = CombatSystem.damage(s) * w.type.power;
        switch (w.type) {
            case DAGGERS -> {
                p.getCooldowns().addCooldown(w, 34);
                dash(p, s, w, 1.35, 6, 0);
            }
            case SPEAR -> {
                p.getCooldowns().addCooldown(w, 44);
                dash(p, s, w, 1.25, 7, dmg * 1.2f);
            }
            case THROWING -> {
                p.getCooldowns().addCooldown(w, 18);
                for (int i = -1; i <= 1; i++) knife(p, s, w, dmg, i * 11, false);
            }
            case SCYTHE -> {
                p.getCooldowns().addCooldown(w, 60);
                Heavy.haul(p, s, w);
            }
            case GAUNTLETS -> Heavy.grab(p, s, w);
            case CANNON -> Heavy.load(p, s, w);
            case CATALYST -> {
                p.getCooldowns().addCooldown(w, 20);
                Helper h = companion(p);
                if (h == null || !p.isShiftKeyDown() && companions(p) < 1 + Hits.helpers(s)) summon(p, s, w);
                else if (p.isShiftKeyDown()) w.family.dismiss(p, s, h);
                else order(p, s, w, h);
            }
            case TOTEM -> {
                p.getCooldowns().addCooldown(w, 30);
                totem(p, s, w);
            }
            default -> {}
        }
    }

    /** Through enemies, and nothing touches you on the way. A cut above 0 hurts whoever is passed. */
    static void dash(ServerPlayer p, ItemStack s, Weapon w, double speed, int ticks, float cut) {
        Fighter f = Fighter.of(p);
        Vec3 from = p.position(), dir = Strike.flat(p.getLookAngle());
        f.dashUntil = f.now + ticks + 3;
        Fx.launch(p, dir.scale(speed).add(0, .16, 0));
        Strike.sound(p, from, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.5f);
        Strike.sound(p, from, SoundEvents.BREEZE_JUMP, .5f, 1.4f);
        Strike.puff(p, from.add(0, .3, 0), ParticleTypes.CLOUD, 8, .2, .03);
        Set<LivingEntity> through = new LinkedHashSet<>();
        Strike.going(p, from, ticks, 1, (now, i) -> {
            Strike.puff(now, now.position().add(0, .9, 0), w.family.dust(), 5, .25, 0);
            for (LivingEntity e : Strike.around(now, now.position().add(0, .8, 0), 1.7)) {
                if (!through.add(e) || cut <= 0) continue;
                Strike.hit(now, e, now.getMainHandItem(), cut, true, now, DamageTypes.PLAYER_ATTACK);
                Strike.feel(now, e.position(), 1, true);
            }
            if (i < ticks - 1) return;
            CombatSystem.LISTENERS.forEach(l -> l.dashed(now, from, now.position()));
        });
    }

    static Helper companion(ServerPlayer p) {
        return Fighter.of(p).helpers.stream().filter(h -> h.companion && h.isAlive() && h.level() == p.level()).findFirst().orElse(null);
    }

    private static long companions(ServerPlayer p) {
        return Fighter.of(p).helpers.stream().filter(h -> h.companion && !h.still && h.isAlive() && h.level() == p.level()).count();
    }

    static void summon(ServerPlayer p, ItemStack s, Weapon w) {
        Vec3 side = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + 60).scale(1.4));
        Helper h = new Helper(p, Strike.ground(p.serverLevel(), side.add(0, .5, 0)));
        h.companion = true;
        h.power = CombatSystem.damage(s) * .5f;
        h.toughness(30 + CombatSystem.damage(s) * 3);
        w.family.summon(p, s, h);
        appear(p, h);
        Strike.say(p, Strike.top(h), "HELLO!", w.family.bright, .8f);
    }

    static void appear(ServerPlayer p, Helper h) {
        Fighter.of(p).helpers.add(h);
        p.level().addFreshEntity(h);
        Strike.puff(p, h.position().add(0, .7, 0), ParticleTypes.POOF, 12, .3, .03);
        Strike.sound(p, h.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, .8f, 1.3f);
        CombatSystem.LISTENERS.forEach(l -> l.helper(p, h));
    }

    /** "That one." */
    private static void order(ServerPlayer p, ItemStack s, Weapon w, Helper h) {
        LivingEntity t = Strike.aim(p, 28) instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity e ? e : Strike.nearest(p, h.position(), 12);
        if (t == null) {
            h.moveTo(Strike.ground(p.serverLevel(), p.position().add(Strike.flat(p.getLookAngle()).scale(1.5))));
            Strike.sound(p, h.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, .6f, 1.6f);
            return;
        }
        Fighter.of(p).target = t;
        h.setTarget(t);
        Strike.say(p, Strike.top(t), "THAT ONE", w.family.bright, .7f);
    }

    private static void totem(ServerPlayer p, ItemStack s, Weapon w) {
        Vec3 at = Strike.spot(p, 10);
        Fighter f = Fighter.of(p);
        List<Helper> old = f.helpers.stream().filter(h -> h.still && h.companion && h.isAlive()).toList();
        if (old.size() >= 2 + Hits.helpers(s)) old.getFirst().home();
        Helper h = new Helper(p, at);
        h.companion = h.still = true;
        h.life = 700;
        h.look("mob:worldkeepers:helper_totem");
        h.tint(w.family.bright);
        h.range = 11;
        h.every = 24;
        h.power = CombatSystem.damage(s) * .5f;
        h.toughness(20 + CombatSystem.damage(s) * 2);
        w.family.totem(p, s, h);
        appear(p, h);
        Vis.ring(p.serverLevel(), at.add(0, .1, 0), 2.5f, w.family.bright, 10);
        Strike.sound(p, at, SoundEvents.STONE_PLACE, 1, .7f);
    }

    // ---- hold and let go

    static void holding(ServerPlayer p, ItemStack s, Weapon w, int ticks) {
        Type t = w.type;
        if (t.bow() && ticks == w.fullDraw(p)) {
            Strike.sound(p, p.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, .35f, 1.7f);
            Strike.puff(p, p.getEyePosition().add(p.getLookAngle()), w.family.dust(), 6, .1, 0);
        }
        if ((t == Type.STAFF || t == Type.SPELLBOOK) && ticks % 3 == 0) {
            float full = Math.min(1, ticks / (25f * Hits.ready(s)));
            Vec3 tip = p.getEyePosition().add(p.getLookAngle().scale(1.6)).add(0, -.1, 0);
            Vis.orb(p.serverLevel(), tip, .08f + .3f * full, w.family.bright, 4);
            if (ticks % 6 == 0) Strike.sound(p, tip, SoundEvents.AMETHYST_BLOCK_RESONATE, .3f, .6f + full);
            if (ticks == Math.round(27 * Hits.ready(s))) Strike.sound(p, tip, SoundEvents.EXPERIENCE_ORB_PICKUP, .35f, 1.5f);
        }
        if (t == Type.GREATSWORD && ticks == 18) {
            Strike.sound(p, p.position(), SoundEvents.TRIDENT_RETURN, .7f, .8f);
            Strike.puff(p, p.getEyePosition().add(0, .7, 0), w.family.dust(), 10, .2, 0);
        }
        if (t == Type.FLAIL) Heavy.whirl(p, s, w, ticks);
    }

    static void release(ServerPlayer p, ItemStack s, Weapon w, int ticks) {
        Fighter f = Fighter.of(p);
        f.struck = true;
        switch (w.type) {
            case GREATSWORD -> {
                if (ticks < 8) return;
                float full = Math.min(1, ticks / 18f);
                p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                f.ready = f.now + 14;
                Strike.later(p, 3, now -> {
                    if (now.getMainHandItem().getItem() == w) melee(now, now.getMainHandItem(), w, 2, true, .7f + .5f * full);
                });
            }
            case FLAIL -> Heavy.hurl(p, s, w, ticks);
            case BOW, CROSSBOW -> {
                float draw = Math.min(1, ticks / (float) w.fullDraw(p));
                if (draw < .2f) {
                    return;
                }
                boolean full = draw >= 1;
                Shot a = arrow(p, w, CombatSystem.damage(s) * w.type.power * (full ? 1 : .2f + draw * .45f), draw);
                w.family.shot(p, s, w.type, a, full);
                fly(p, s, a, full);
                Strike.sound(p, p.position(), w.type == Type.BOW ? SoundEvents.ARROW_SHOOT : SoundEvents.CROSSBOW_SHOOT, 1, .8f + draw * .4f);
                if (full) Fx.shake(p.serverLevel(), p.position(), 3, .25f, 4);
            }
            case STAFF, SPELLBOOK -> {
                if (ticks < 8) return;
                float full = Math.min(1, ticks / (25f * Hits.ready(s))), dmg = CombatSystem.damage(s) * 2 * (.4f + .6f * full);
                p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                p.getCooldowns().addCooldown(w, 12);
                Strike.sound(p, p.position(), SoundEvents.EVOKER_CAST_SPELL, .8f, 1.2f);
                big(p, s, w, full, dmg);
                Hits.again(p, s, now -> big(now, s, w, full, dmg));
            }
            default -> {}
        }
    }

    private static void big(ServerPlayer p, ItemStack s, Weapon w, float full, float dmg) {
        Vec3 at = Strike.spot(p, 22);
        if (w.family.cast(p, s, at, full, dmg)) return;
        if (w.type == Type.STAFF) ball(p, s, w, dmg, full);
        else circle(p, w, at, dmg * .23f);
    }

    static Shot arrow(ServerPlayer p, Weapon w, float dmg, float draw) {
        Shot a = new Shot(p, Shot.ARROW, w.family.bright, .5f);
        a.kind = DamageTypes.ARROW;
        a.damage = dmg;
        a.heavy = draw >= 1;
        a.pierce = w.type == Type.CROSSBOW ? 1 : 0;
        if (w.type == Type.CROSSBOW && draw >= 1) {
            var hit = a.onHit;
            a.onHit = (shot, e) -> {
                hit.accept(shot, e);
                ServerPlayer now = shot.owner();
                if (now != null && shot.seen.size() <= 1) burst(now, w.family, e.getBoundingBox().getCenter(), 3, dmg * .5f, List.of(e));
            };
        }
        a.gravity(w.type == Type.CROSSBOW ? .008f : .035f);
        a.life = 80;
        a.shoot(p.getLookAngle(), .8f + draw * (w.type == Type.CROSSBOW ? 2.4f : 1.9f));
        return a;
    }

    /** The plain big spell. */
    static void ball(ServerPlayer p, ItemStack s, Weapon w, float dmg, float full) {
        Shot b = bolt(p, s, w, dmg, 0);
        b.size(.4f + full * .5f);
        b.heavy = true;
        b.shoot(p.getLookAngle(), 1.15f);
        b.onEnd = (shot, at) -> {
            ServerPlayer now = shot.owner();
            if (now != null) burst(now, w.family, at, 2 + full * 1.4f, dmg * .7f, shot.seen);
        };
        fly(p, s, b, true);
    }

    static void burst(ServerPlayer p, Family fam, Vec3 at, float r, float dmg, Collection<LivingEntity> spare) {
        Vis.orb(p.serverLevel(), at, r * .8f, fam.bright, 6);
        Vis.ring(p.serverLevel(), at.add(0, .1, 0), r, fam.bright, 9);
        Strike.puff(p, at, fam.dust(), 24, r * .4, 0);
        Strike.sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .55f, 1.5f);
        Fx.shake(p.serverLevel(), at, r * 3, .4f, 6);
        for (LivingEntity e : Strike.around(p, at, r)) {
            if (spare.contains(e) || !Strike.spell(p, e, dmg)) continue;
            Strike.push(e, Strike.flat(e.position().subtract(at)).scale(.35).add(0, .22, 0));
        }
    }

    private static void circle(ServerPlayer p, Weapon w, Vec3 at, float dmg) {
        Vis.disc(p.serverLevel(), at.add(0, .06, 0), 3.2f, w.family.bright, 90);
        Strike.going(p, at, 6, 15, (now, i) -> {
            Vis.ring(now.serverLevel(), at.add(0, .1, 0), 3.2f, w.family.bright, 8);
            Strike.sound(now, at, SoundEvents.AMETHYST_BLOCK_CHIME, .6f, .9f + i * .1f);
            Strike.around(now, at, 3.2).forEach(e -> Strike.spell(now, e, dmg));
        });
    }
}
