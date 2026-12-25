package dev.worldkeepers.mob;

import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Hooks;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.*;

/** A player who really fights: sees warnings after half a second, steps out of two of three, swings, eats. */
public final class Brawl {
    private static final int REACT = 9, CHEW = 32;
    private static final double DODGE = .65, HIT = .75;
    private static final Method SWING;

    static {
        try {
            SWING = Class.forName("dev.worldkeepers.combat.Moves").getDeclaredMethod("swing", ServerPlayer.class);
            SWING.setAccessible(true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private record Seen(Danger.Shape shape, long first, long at) {
        long end() {
            return at + shape.total() + shape.hold() + 2;
        }
    }

    public final ServerPlayer p;
    private final EmbeddedChannel line;
    private final Map<Integer, Seen> shapes = new HashMap<>();
    private final Set<Long> judged = new HashSet<>(), known = new HashSet<>();
    private long next, reached;
    private int chewing, food = -1;
    /** Since the start. After a death the player goes on where they fell, with full health, and the enemy keeps what it lost. */
    public int deaths, meals, jumps;
    /** Health taken by enemies and falls. */
    public double lost;
    private float was;

    public Brawl(ServerLevel level, String name) {
        EmbeddedChannel[] c = new EmbeddedChannel[1];
        p = Dummy.join(level, name, c);
        line = c[0];
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        p.setHealth(p.getMaxHealth());
        Danger.watch = (l, s) -> {
            if (l != p.level()) return;
            if (s.total() == 0 && s.a() == 0) shapes.remove(s.id());
            else {
                Seen old = shapes.get(s.id());
                shapes.put(s.id(), new Seen(s, old == null ? l.getGameTime() : old.first, l.getGameTime()));
            }
        };
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            if (e != p) return true;
            deaths++;
            lost += was;
            p.setHealth(p.getMaxHealth());
            p.removeAllEffects();
            p.clearFire();
            p.invulnerableTime = 60;
            return false;
        });
    }

    /** Once a tick, after everything else. */
    public void live() {
        line.outboundMessages().clear();
        // What a real game answers after it has drawn another world. Without it nothing hurts this player any more.
        if (p.isChangingDimension()) p.hasChangedDimension();
        float is = p.getHealth();
        if (is < was) lost += was - is;
        was = is;
        if (p.tickCount % 10 == 0) p.serverLevel().getChunkSource().move(p);
        p.doTick();
        p.zza = p.xxa = 0;
        p.setJumping(false);
        p.setSprinting(false);
    }

    /** Somebody ordinary who is after this player and close. */
    public WkMob foe(double near) {
        return p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(near, 3, near), m -> m.fight == null && m.isAlive() && m.def().mood.equals("hostile") && Hooks.mayHurt(p, m) && !m.isInvulnerable() && p.hasLineOfSight(m)).stream().min(Comparator.comparingDouble(m -> Striker.gap(p, m))).orElse(null);
    }

    /** All ordinary enemies around, the nearest first. */
    public List<WkMob> around(double near) {
        return p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(near, 6, near), m -> m.fight == null && m.isAlive() && m.def().mood.equals("hostile")).stream().sorted(Comparator.comparingDouble(m -> m.distanceTo(p))).toList();
    }

    public static boolean awake(WkMob m) {
        return m.fight != null && m.fight.awake();
    }

    public static String attack(WkMob m) {
        return m.striker.now() == null ? "" : m.striker.now().json.toString();
    }

    /** What comes around the player when the game's own spawning gets its turn often. */
    public Set<String> comes() {
        Set<String> out = new TreeSet<>();
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 300; i++) {
            double a = level.random.nextDouble() * Math.PI * 2, r = 26 + level.random.nextDouble() * 30;
            int x = (int) (p.getX() + Math.cos(a) * r), z = (int) (p.getZ() + Math.sin(a) * r);
            net.minecraft.world.level.NaturalSpawner.spawnCategoryForPosition(net.minecraft.world.entity.MobCategory.MONSTER, level, new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z));
        }
        for (WkMob m : p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(80, 40, 80), m -> m.fight == null)) out.add(m.contentId());
        return out;
    }

    public static String scene(WkMob m, ServerPlayer p) {
        return String.format(Locale.ROOT, "%s %s phase %d %.0f%% awake %s attack %s gap %.1f sees %s invulnerable %s at %s, player at %s", m.contentId(), m.state(), m.phase(), 100 * m.getHealth() / m.getMaxHealth(), awake(m), m.striker.now() == null ? "none" : m.striker.now().kind, Striker.gap(p, m), p.hasLineOfSight(m), m.isInvulnerable(), m.blockPosition().toShortString(), p.blockPosition().toShortString());
    }

    /** One tick of a fight. */
    public void fight(WkMob boss) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        shapes.values().removeIf(s -> now > s.end());
        for (Seen s : shapes.values()) if (now - s.first >= REACT && judged.add(s.first) && level.random.nextDouble() < DODGE) known.add(s.first);
        WkMob other = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(24, 8, 24), m -> m != boss && m.fight == null && m.isAlive() && Hooks.mayHurt(p, m) && m.getTarget() == p).stream().min(Comparator.comparingDouble(m -> Striker.gap(p, m))).orElse(null);
        WkMob aim = other != null && (boss.isInvulnerable() || boss.state() == WkMob.State.SIT || Striker.gap(p, other) < 2) ? other : boss;
        boolean danger = move(aim, now);
        if (Striker.gap(p, aim) <= 3 && p.hasLineOfSight(aim)) reached = now;
        // Behind a corner or too high for steps in a straight line: goes around, which here is a jump.
        if (now - reached > 160) {
            reached = now;
            jumps++;
            Vec3 at = beside(aim);
            if (at != null) p.teleportTo(at.x, at.y, at.z);
        }
        if (chewing > 0) {
            p.zza *= .3f;
            p.xxa *= .3f;
            if (--chewing == 0 && food >= 0) {
                ItemStack s = p.getInventory().getItem(food);
                if (s.has(DataComponents.FOOD)) p.getInventory().setItem(food, s.finishUsingItem(level, p));
                meals++;
            }
        } else if (!danger && p.canEat(false) && (p.getFoodData().getFoodLevel() < 18 || p.getHealth() < p.getMaxHealth() * .45f) && (food = food()) >= 0) chewing = CHEW;
        else if (now >= next && Striker.gap(p, aim) <= 2.8 && p.getMainHandItem().getItem() instanceof Weapon w) {
            next = now + w.pace(p);
            if (level.random.nextDouble() < HIT) try {
                p.swing(InteractionHand.MAIN_HAND);
                SWING.invoke(null, p);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private int food() {
        for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).has(DataComponents.FOOD) && p.getInventory().getItem(i).get(DataComponents.FOOD).nutrition() >= 5) return i;
        return -1;
    }

    private Vec3 beside(WkMob m) {
        for (double r : new double[]{1.4, 2.2, .8}) for (int i = 0; i < 8; i++) for (int y : new int[]{0, 1, -1, -2, -3}) {
            double far = m.getBbWidth() / 2 + r;
            BlockPos b = BlockPos.containing(m.getX() + Math.cos(i * Math.PI / 4) * far, m.getY() + y, m.getZ() + Math.sin(i * Math.PI / 4) * far);
            Vec3 at = Vec3.atBottomCenterOf(b);
            // Not on the other side of a wall.
            if (stands(at) && p.level().clip(new ClipContext(at.add(0, 1.5, 0), m.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return at;
        }
        return null;
    }

    private boolean stands(Vec3 at) {
        var box = p.getDimensions(p.getPose()).makeBoundingBox(at);
        return !p.level().noCollision(p, box.move(0, -1.2, 0)) && p.level().noCollision(p, box.deflate(.01));
    }

    private static boolean inside(ServerLevel level, Seen seen, Vec3 q, double more) {
        Danger.Shape s = seen.shape;
        Entity e = s.attach() < 0 ? null : level.getEntity(s.attach());
        Vec3 c = e == null ? s.at().getFirst() : e.position();
        double dx = q.x - c.x, dz = q.z - c.z, d = Math.hypot(dx, dz), yaw = s.yaw() + (e == null ? 0 : e.getYRot());
        return switch (s.kind()) {
            case Danger.RING -> d <= s.a() + more;
            case Danger.LINE -> {
                Vec3 v = Vec3.directionFromRotation(0, (float) yaw);
                double along = dx * v.x + dz * v.z;
                yield along > -1 - more && along <= s.a() + more && Math.abs(dx * v.z - dz * v.x) <= s.b() / 2 + more;
            }
            case Danger.CONE -> d <= s.a() + more && (d < 1.2 || Math.abs(Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG - 90 - yaw))) <= s.b() / 2 + Math.toDegrees(Math.atan2(more, d)));
            case Danger.SPOTS -> s.at().stream().anyMatch(v -> Math.hypot(v.x - q.x, v.z - q.z) <= s.a() + more);
            case Danger.SAFE -> d <= s.a() && s.at().stream().skip(1).noneMatch(v -> Math.hypot(v.x - q.x, v.z - q.z) < s.b() - .4);
            default -> false;
        };
    }

    /** Walks to the best of some places around. True while it stands in a danger it has seen. */
    private boolean move(WkMob foe, long now) {
        ServerLevel level = p.serverLevel();
        Vec3 me = p.position(), best = me;
        List<Seen> seen = shapes.values().stream().filter(s -> known.contains(s.first)).toList();
        boolean armoured = foe.has("front_armour") && foe.state() != WkMob.State.STUN;
        Vec3 front = Vec3.directionFromRotation(0, foe.yBodyRot), eye = p.getEyePosition();
        double least = 1e9;
        for (double r : new double[]{0, 1.5, 3, 5, 8}) for (int i = 0; i < (r == 0 ? 1 : 12); i++) {
            Vec3 q = me.add(Math.cos(i * Math.PI / 6) * r, 0, Math.sin(i * Math.PI / 6) * r);
            double gap = Math.hypot(q.x - foe.getX(), q.z - foe.getZ()) - foe.getBbWidth() / 2 - .3, score = r * .15 + Math.max(0, gap - 2) + (gap < .3 ? 3 : 0);
            for (Seen s : seen) if (inside(level, s, q, .7)) score += 60;
            if (armoured) score += 2 + 2 * q.subtract(foe.position()).multiply(1, 0, 1).normalize().dot(front);
            if (r > 0) {
                if (level.clip(new ClipContext(eye, q.add(0, eye.y - me.y, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) score += 40;
                if (level.noCollision(p, p.getBoundingBox().move(q.subtract(me)).expandTowards(0, -3.5, 0))) score += 80;
            }
            if (score < least) {
                least = score;
                best = q;
            }
        }
        Vec3 to = foe.position().subtract(me), go = best.subtract(me).multiply(1, 0, 1);
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        if (foe.def().has("only_moves_unseen") && now % 120 < 70) yaw += 180;
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        p.setXRot((float) -(Mth.atan2(foe.getY() + foe.getBbHeight() * .6 - p.getEyeY(), to.horizontalDistance()) * Mth.RAD_TO_DEG));
        boolean walk = go.length() > .4;
        go = walk ? go.normalize() : Vec3.ZERO;
        float sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        p.zza = (float) (-go.x * sin + go.z * cos);
        p.xxa = (float) (go.x * cos + go.z * sin);
        p.setSprinting(walk && best.distanceTo(me) > 2);
        boolean jump = walk && p.horizontalCollision;
        for (Seen s : seen) if (s.shape.kind() == Danger.WAVE) {
            double ahead = me.subtract(s.shape.at().getFirst()).horizontalDistance() - (now - s.first) * s.shape.b();
            jump |= ahead > 0 && ahead < s.shape.b() * 4;
        }
        p.setJumping(jump);
        p.setShiftKeyDown(p.isPassenger() && now % 20 == 0);
        for (Seen s : seen) if (inside(level, s, me, .5)) return true;
        return false;
    }
}
