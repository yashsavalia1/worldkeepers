package dev.worldkeepers.combat;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** What the set of one world can do, level by level, as gearset() and upgrade() of the plan word it. level is 1 to 5 and every level keeps what the lower ones can. */
abstract class SetPower {
    private static final Map<String, SetPower> ALL = new HashMap<>();
    private static final SetPower NONE = new SetPower() {};

    static SetPower of(String ns) {
        return ALL.getOrDefault(ns, NONE);
    }

    static void register() {
        ALL.put("firstmark", new SteelSet());
        ALL.put("museum", new ClockSet());
        ALL.put("workshop", new SpringSet());
        ALL.put("buried_sun", new SolheartSet());
        ALL.put("last_migration", new RunnerSet());
        ALL.put("sleeping_kingdom", new DreamSet());
        ALL.put("bone_orchard", new BoneSet());
        ALL.put("borrowed_moon", new MoonSet());
        ALL.put("seventh_expedition", new WarSet());
        ALL.put("false_heaven", new AngelSet());
        ALL.put("empty_throne", new RoyalSet());
        Hooks.onSignal((p, id, n) -> {
            if (id.equals("ride:dodge")) Fighter.of(p).rollUntil = Fighter.of(p).now + 8;
            if (id.startsWith("used:")) ALL.values().forEach(s -> s.signal(Fighter.of(p), p, id));
        });
        for (var e : ALL.entrySet()) Hooks.effect(e.getKey() + ":set", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                e.getValue().worn(Fighter.of(p), p, Sets.level(p, e.getKey(), "armor"));
            }

            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                return e.getValue().guard(Fighter.of(p), p, source, damage, Sets.level(p, e.getKey(), "armor"));
            }

            @Override
            public float hit(ServerPlayer p, LivingEntity target, float damage) {
                return e.getValue().armed(Fighter.of(p), p, target, damage, Sets.level(p, e.getKey(), "armor"));
            }
        });
    }

    // ---- the weapon

    /** Every tick in the main hand. */
    void held(Fighter f, ServerPlayer p, ItemStack s, int level) {}

    /** Returns the damage of a hit. */
    float hit(SetFamily.Blow b, float damage) {
        return damage;
    }

    /** After the hit. b.first() is true for the first enemy of a swing only. */
    void landed(SetFamily.Blow b, float damage) {}

    /** An enemy was beaten with the weapon in hand. */
    void beat(Fighter f, ServerPlayer p, ItemStack s, LivingEntity dead, int level) {}

    /** A hit on the player who holds the weapon. Returns what is left of it. */
    float hurt(Fighter f, ServerPlayer p, ItemStack s, DamageSource source, float amount, int level) {
        return amount;
    }

    // ---- the armor

    /** Every tick with two pieces or more. */
    void worn(Fighter f, ServerPlayer p, int level) {}

    /** A hit on the player who wears the armor, before the armor itself. Returns what is left of it. */
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        return amount;
    }

    /** The player hits somebody while wearing it, with whatever weapon. Returns the damage. */
    float armed(Fighter f, ServerPlayer p, LivingEntity target, float damage, int level) {
        return damage;
    }

    /** The player rolled out of a hit at the last moment. */
    void dodged(Fighter f, ServerPlayer p, LivingEntity by, int level) {}

    /** Something that tells of itself with "used:...": the gadgets of the worlds. */
    void signal(Fighter f, ServerPlayer p, String id) {}

    static void dodged(ServerPlayer p, LivingEntity by) {
        ALL.forEach((ns, s) -> {
            if (Sets.wears(p, ns, 1)) s.dodged(Fighter.of(p), p, by, Sets.level(p, ns, "armor"));
        });
    }

    // ---- what several need

    /** One plain hit with a set of this world at the player's armor level, for what armor does to enemies. */
    static float plain(ServerPlayer p, String ns) {
        return (float) Balance.grown(Balance.weapon(Balance.step(ns)), Math.max(1, Sets.level(p, ns, "armor")), home(p, ns));
    }

    static boolean airborne(ServerPlayer p) {
        return !p.onGround() && !p.isInWater() && !p.onClimbable() && !p.isPassenger();
    }

    /** Sees nothing: loses its target and stands there. */
    static void blind(LivingEntity e, int ticks) {
        Strike.effect(e, MobEffects.BLINDNESS, ticks, 0);
        Strike.stun(e, ticks);
    }

    /** Stops a hit whole, even that of somebody very big, see Defence. */
    static float nothing(ServerPlayer p) {
        Blows.saved(p);
        return 0;
    }

    /** This hit would kill, and the armor has not saved anybody for so long. */
    static boolean saves(ServerPlayer p, DamageSource source, float amount, String key, int ticks) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && Armour.left(p, source, amount) >= p.getHealth() + p.getAbsorptionAmount() && rested(p, key, ticks);
    }


    static void slow(LivingEntity e, int ticks) {
        Strike.effect(e, MobEffects.MOVEMENT_SLOWDOWN, ticks, 2);
    }

    /** Whoever struck, if it was somebody. */
    static LivingEntity by(DamageSource source) {
        Entity e = source.getEntity();
        return e instanceof LivingEntity living ? living : null;
    }

    /** True at most once in so many ticks. */
    static boolean ready(Fighter f, String key, int every) {
        if (f.now < f.bag("ready " + key, () -> 0L)) return false;
        f.bag.put("ready " + key, f.now + every);
        return true;
    }

    /** The same for long rests: it goes on through death and other worlds. */
    static boolean rested(ServerPlayer p, String key, int ticks) {
        var rest = Keeper.of(p).sub("sets_rest");
        long now = p.server.overworld().getGameTime();
        if (rest.contains(key) && rest.getLong(key) > now && rest.getLong(key) - now <= ticks) return false;
        rest.putLong(key, now + ticks);
        return true;
    }

    static boolean home(ServerPlayer p, String ns) {
        return Worldkeepers.ns(p.level()).equals(ns);
    }

    /** What a hit has to be multiplied by, so that a raised shield or armor in front does not count. */
    static float through(ServerPlayer p, LivingEntity t) {
        if (!(t instanceof WkMob m)) return 1;
        WkMob.State s = m.state();
        boolean shield = s == WkMob.State.GUARD || (m.def().has("front_armour") || m.def().has("knock")) && s != WkMob.State.STUN && s != WkMob.State.OPEN && s != WkMob.State.DOWN;
        Vec3 side = p.position().subtract(t.position()).multiply(1, 0, 1).normalize();
        return shield && side.dot(Vec3.directionFromRotation(0, t.yBodyRot)) > .3 ? 1 / .15f : 1;
    }

    static float health(LivingEntity e) {
        return e.getHealth() / e.getMaxHealth();
    }
}
