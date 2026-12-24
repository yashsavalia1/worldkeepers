package dev.worldkeepers.combat;

import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.enchanting.Hits;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** The toolbox for one-of-a-kind weapons. Friends, pets and people are never hit by anything in here. Shapes to look at: {@link Vis}. */
public final class Blows {
    private Blows() {}

    /** The damage of one good hit with this weapon at its tier. A skill is worth about four to six of them. */
    public static float power(ItemStack s) {
        return CombatSystem.damage(s);
    }

    /** Enemies within r of a point, nearest first. */
    public static List<LivingEntity> around(ServerPlayer p, Vec3 at, double r) {
        return Strike.around(p, at, r);
    }

    /** Enemies in front. arc in degrees. */
    public static List<LivingEntity> cone(ServerPlayer p, double reach, double arc) {
        return Strike.cone(p, reach, arc);
    }

    public static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 to, double width) {
        return Strike.line(p, from, to, width);
    }

    /** Whoever the player looks at, or null. */
    public static LivingEntity aim(ServerPlayer p, double range) {
        return Strike.aim(p, range) instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity e ? e : null;
    }

    /** The point the player looks at. */
    public static Vec3 spot(ServerPlayer p, double range) {
        return Strike.spot(p, range);
    }

    /** The floor below a point. */
    public static Vec3 ground(ServerPlayer p, Vec3 at) {
        return Strike.ground(p.serverLevel(), at);
    }

    public static Vec3 top(LivingEntity e) {
        return Strike.top(e);
    }

    public static boolean hurt(ServerPlayer p, LivingEntity target, float damage) {
        return Strike.hurt(p, target, damage);
    }

    public static boolean spell(ServerPlayer p, LivingEntity target, float damage) {
        return Strike.spell(p, target, damage);
    }

    /** Heavy ones and bosses move less. */
    public static void push(LivingEntity e, Vec3 v) {
        Strike.push(e, v);
    }

    /** Throws the player themselves. Forgives the landing if safe. */
    public static void fling(ServerPlayer p, Vec3 v, boolean safe) {
        Fx.push(p, v);
        if (safe) later(p, 1, now -> now.fallDistance = -40);
    }

    public static void stun(LivingEntity e, int ticks) {
        Strike.stun(e, ticks);
    }

    public static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int level) {
        Strike.effect(e, effect, ticks, level);
    }

    /** A projectile that is ready to fly. Set pierce, homing, onHit, onEnd, onTick, stay, then {@link #fly}. look: Shot.ARROW ORB ITEM FEATHER. */
    public static Shot shot(ServerPlayer p, ItemStack s, int look, int color, float size, float damage, float speed, float spread) {
        Shot b = new Shot(p, look, color, size);
        b.damage = damage;
        b.real = false;
        b.shoot(Vec3.directionFromRotation(p.getXRot(), p.getYRot() + spread), speed);
        return b;
    }

    public static void fly(ServerPlayer p, ItemStack s, Shot shot) {
        shot.weapon = s.copy();
        Hits.fly(s, shot);
        p.level().addFreshEntity(shot);
    }

    /** Later, if the player is still there, alive and in the same world. */
    public static void later(ServerPlayer p, int ticks, Consumer<ServerPlayer> run) {
        Strike.later(p, ticks, run);
    }

    /** Counts 1, 2 ... n and starts over, per player and key: "every third slam". Forgotten on death and when changing worlds. */
    public static int count(ServerPlayer p, String key, int n) {
        int[] c = Fighter.of(p).bag("count:" + key, () -> new int[1]);
        return c[0] = c[0] % n + 1;
    }

    /** Something to remember for this player and this fight, such as a set of marked enemies. */
    public static <T> T keep(ServerPlayer p, String key, java.util.function.Supplier<T> def) {
        return Fighter.of(p).bag("keep:" + key, def);
    }

    /** Several times. The number counts from 0. */
    public static void repeat(ServerPlayer p, int times, int every, BiConsumer<ServerPlayer, Integer> run) {
        Strike.going(p, p.position(), times, every, run);
    }

    /** A word in the air. */
    public static void say(ServerPlayer p, Vec3 at, String word, int color, float scale) {
        Strike.say(p, at, word, color, scale);
    }

    /** Hit stop, shake and sound. weight 0 to 3. */
    public static void feel(ServerPlayer p, Vec3 at, int weight, boolean heavy) {
        Strike.feel(p, at, weight, heavy);
    }

    public static ParticleOptions dust(int color, float size) {
        return Strike.dust(color, size);
    }

    public static void puff(ServerPlayer p, Vec3 at, ParticleOptions particle, int n, double spread, double speed) {
        Strike.puff(p, at, particle, n, spread, speed);
    }

    /** Too big for what lives off ordinary enemies: every boss and miniboss, and whoever stands more than 25 blows. */
    public static boolean huge(LivingEntity e, double power) {
        // Against the weapon its act expects, or whoever holds none would find everything very big.
        return e instanceof WkMob m ? !m.kind().equals("mob") || m.whole() > Math.max(power, Balance.weapon(Balance.tier(m.def().act))) * 25 : e.getMaxHealth() > power * 25;
    }

    /** Something worn has just saved a life, as it does once in minutes. Then a blow of a very big one may be stopped whole, or it would kill all the same. */
    public static void saved(ServerPlayer p) {
        Fighter.of(p).saved = true;
    }

    public static boolean huge(LivingEntity e, ServerPlayer p) {
        return huge(e, Balance.weapon(Math.max(CombatSystem.tier(p.getMainHandItem()), CombatSystem.tier(p.getOffhandItem()))));
    }

    /** Somebody very big is in this fight. A boss that still sleeps is not. Looks around at most twice a second. */
    public static boolean giants(ServerPlayer p) {
        Fighter f = Fighter.of(p);
        if (f.now >= f.askGiants) {
            f.askGiants = f.now + 10;
            f.giants = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48), e -> huge(e, p) && Strike.foe(p, e) && !beaten(e));
        }
        return !beaten(f.giants);
    }

    static boolean beaten(List<LivingEntity> all) {
        return all.stream().allMatch(Blows::beaten);
    }

    /** Dead, on its knees, asleep again, or only watching while others fight for it. */
    private static boolean beaten(LivingEntity e) {
        return !e.isAlive() || e.isInvulnerable() || e instanceof WkMob m && m.resting();
    }
}
