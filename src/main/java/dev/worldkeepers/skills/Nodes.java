package dev.worldkeepers.skills;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Keeper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What a character owns, and the small nodes: "kill>speed:3:1" does something, "+dome.radius=2" changes a number of a technique, "|" stands between two of them. */
final class Nodes {
    record Rule(String id, int every, String act, double a, double b) {}

    private record Loadout(Set<String> owned, Map<String, Double> tunes, Map<String, List<Rule>> rules) {}

    private static final Map<UUID, Loadout> LOADOUTS = new HashMap<>();

    private Nodes() {}

    static void refresh(ServerPlayer p) {
        LOADOUTS.remove(p.getUUID());
    }

    private static Loadout of(ServerPlayer p) {
        return LOADOUTS.computeIfAbsent(p.getUUID(), k -> {
            CompoundTag tag = Keeper.of(p).tag();
            Loadout l = new Loadout(new HashSet<>(), new HashMap<>(), new HashMap<>());
            Tree.Clazz c = Tree.of(tag);
            if (c == null) return l;
            for (Tree.Node n : c.all()) {
                if (!Tree.owns(tag, n.id())) continue;
                l.owned.add(n.id());
                for (String fx : n.fx().split("\\|")) read(l, n, fx);
            }
            for (Tree.Mix m : c.mixes()) if (Tree.mixed(tag, m)) l.owned.add(m.id());
            return l;
        });
    }

    private static void read(Loadout l, Tree.Node n, String fx) {
        if (fx.isEmpty()) return;
        if (fx.startsWith("+")) {
            int eq = fx.indexOf('=');
            l.tunes.merge(fx.substring(1, eq), Double.parseDouble(fx.substring(eq + 1)), Double::sum);
            return;
        }
        String[] parts = fx.split(">"), when = parts[0].split("\\*"), act = parts[1].split(":");
        l.rules.computeIfAbsent(when[0], k -> new ArrayList<>()).add(new Rule(n.id(), when.length > 1 ? Integer.parseInt(when[1]) : 1, act[0],
                act.length > 1 ? Double.parseDouble(act[1]) : 0, act.length > 2 ? Double.parseDouble(act[2]) : 0));
    }

    static boolean has(ServerPlayer p, String id) {
        return of(p).owned.contains(id);
    }

    static double tune(ServerPlayer p, String key, double base) {
        return base + of(p).tunes.getOrDefault(key, 0.0);
    }

    static void fire(ServerPlayer p, String trigger, LivingEntity target) {
        fire(p, trigger, target, target != null ? target.position() : p.position());
    }

    static void fire(ServerPlayer p, String trigger, LivingEntity target, Vec3 at) {
        for (Rule r : of(p).rules.getOrDefault(trigger, List.of())) {
            if (r.every == 1 || Fight.state(p).every(r.id, r.every)) act(p, r.act, r.a, r.b, target, at);
        }
    }

    static void act(ServerPlayer p, String act, double a, double b, LivingEntity t, Vec3 at) {
        var level = p.serverLevel();
        Vec3 me = p.position();
        switch (act) {
            case "speed" -> {
                Fight.give(p, MobEffects.MOVEMENT_SPEED, a, b);
                level.sendParticles(ParticleTypes.CLOUD, me.x, me.y + .1, me.z, 6, .2, 0, .2, .03);
            }
            case "haste" -> Fight.give(p, MobEffects.DIG_SPEED, a, b);
            case "jump" -> Fight.give(p, MobEffects.JUMP, a, b);
            case "resist" -> Fight.give(p, MobEffects.DAMAGE_RESISTANCE, a, b);
            case "absorb" -> {
                if (Fight.hearts(p, a)) Fight.give(p, MobEffects.ABSORPTION, 10, a / 4 - 1);
            }
            case "heal" -> {
                float got = Fight.mend(p, p, a);
                if (got >= .5f) level.sendParticles(ParticleTypes.HEART, me.x, me.y + 2, me.z, (int) Math.ceil(got), .3, .1, .3, 0);
            }
            case "back" -> Fx.push(p, Fight.flat(p.getLookAngle()).scale(-a).add(0, .3, 0));
            case "hide" -> Fight.hide(p, (int) (a * 20));
            case "cool" -> {
                Fight.coolAll(p, (int) (a * 20));
                Fight.sound(level, me, SoundEvents.EXPERIENCE_ORB_PICKUP, .3f, 1.6f);
            }
            case "arrow" -> {
                if (!p.hasInfiniteMaterials()) p.getInventory().placeItemBackInInventory(new ItemStack(Items.ARROW, (int) a));
                Fight.sound(level, me, SoundEvents.ITEM_PICKUP, .5f, 1.4f);
            }
            case "ring" -> {
                Fx.ring(level, ParticleTypes.CLOUD, me.add(0, .3, 0), a * .7, 24);
                Fight.sound(level, me, SoundEvents.WIND_CHARGE_BURST.value(), .5f, 1.3f);
                for (LivingEntity e : Fight.foes(p, me, a)) if (e != t || !Fight.dazed(e)) Fight.away(e, me, b);
            }
            case "burst" -> {
                Vec3 c = at.add(0, .8, 0);
                Fx.ring(level, ParticleTypes.CRIT, c, a * .8, 28);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 3, a / 3, .1, a / 3, 0);
                Fight.sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1, .8f);
                for (LivingEntity e : Fight.foes(p, at, a)) if (e != t) Fight.hit(p, e, b);
            }
            case "dazeall" -> Fight.foes(p, at, a).forEach(e -> Fight.daze(e, (int) b));
            case "slowall" -> {
                Fx.ring(level, ParticleTypes.WHITE_ASH, at.add(0, .3, 0), a * .8, 24);
                Fight.foes(p, at, a).forEach(e -> Fight.slow(e, (int) (b * 20), 2));
            }
            case "burnall" -> Fight.foes(p, at, a).forEach(e -> e.igniteForTicks((int) (b * 20)));
            case "liftall" -> Fight.foes(p, at, a).forEach(e -> Fight.shove(e, new Vec3(0, b, 0)));
            default -> {
                if (t == null || !t.isAlive()) return;
                // The blow that set this off is still on its way. Wait for it.
                Fight.later(p, 1, () -> onTarget(p, act, a, b, t));
            }
        }
    }

    private static void onTarget(ServerPlayer p, String act, double a, double b, LivingEntity t) {
        if (!t.isAlive() || !Fight.foe(p, t)) return;
        var level = p.serverLevel();
        switch (act) {
            case "more" -> {
                Fight.hit(p, t, a);
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, t.getX(), Fight.mid(t).y, t.getZ(), 16, .3, .4, .3, .4);
                Fight.sound(level, t.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1, .8f);
            }
            case "shove" -> Fight.away(t, p.position(), a);
            case "pull" -> Fight.shove(t, Fight.flat(p.position().subtract(t.position())).scale(a).add(0, .2, 0));
            case "lift" -> Fight.shove(t, new Vec3(0, a, 0));
            case "slow" -> Fight.slow(t, (int) (a * 20), (int) b);
            case "burn" -> t.igniteForTicks((int) (a * 20));
            case "daze" -> Fight.daze(t, (int) a);
            case "glow" -> Fight.give(t, MobEffects.GLOWING, a, 0);
            case "spark" -> Fight.element(p, t, "spark", a);
            default -> throw new IllegalArgumentException("Unknown small node action " + act);
        }
    }
}
