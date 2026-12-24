package dev.worldkeepers.mob;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.MobDef.Atk;
import dev.worldkeepers.mob.WkMob.State;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Runs the attacks of one creature: warn, wait, hit, breathe. */
final class Striker {
    private static final Atk BOOM = new Atk(MobDef.plain("kind", "boom", "windup", 26, "cooldown", 200, "radius", 3.5, "power", 2.2, "tell", "TSSSS", "pose", "crouch"));
    private static final double WAVE = .42;
    /** Custom attacks that draw their own warning as soon as they begin. */
    private static final Set<String> DRAWS = new HashSet<>();
    /** Custom attacks that were seen to hit too soon after that. */
    private static final Set<String> SUDDEN = new HashSet<>();
    /** At most two ordinary creatures may swing at the same player at once. */
    private static final Map<UUID, long[]> TURNS = new HashMap<>();

    /** Goes on after the attack that made it. True when over. */
    private interface Linger {
        boolean tick();
    }

    private final WkMob mob;
    private final RandomSource random;
    private final Map<Atk, Integer> ready = new IdentityHashMap<>();
    private final List<Linger> lingers = new ArrayList<>();
    private final List<Integer> drawn = new ArrayList<>();
    private final Set<Integer> hit = new HashSet<>();
    private final Map<Integer, Integer> again = new HashMap<>();
    private @Nullable Atk now, last;
    private @Nullable LivingEntity target;
    /** windup: ticks of warning of the current attack at this difficulty. */
    private boolean chained;
    private int age, windup, rest = 10, struggle, quiet, queue;
    private boolean locked;
    private float yaw;
    private Vec3 spot = Vec3.ZERO, start = Vec3.ZERO;
    private List<Vec3> spots = List.of();

    Striker(WkMob mob) {
        this.mob = mob;
        random = mob.getRandom();
    }

    private ServerLevel level() {
        return (ServerLevel) mob.level();
    }

    /** Horizontal distance from skin to skin. */
    static double gap(Entity a, Entity b) {
        double d = Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()) - (a.getBbWidth() + b.getBbWidth()) / 2;
        double dy = Math.max(0, Math.max(b.getY() - a.getBoundingBox().maxY, a.getY() - b.getBoundingBox().maxY));
        return Math.max(0, d) + dy;
    }

    // --- choosing -----------------------------------------------------------------------------------------------------

    @Nullable Atk now() {
        return now;
    }

    boolean winding() {
        return now != null && age < windup;
    }

    boolean resting() {
        return rest > 0;
    }

    /** Others are attacking the same player right now, so it has to wait for its turn. */
    boolean queued() {
        return mob.tickCount < queue;
    }

    /** The next attack may begin at once. */
    void ready() {
        rest = 0;
    }

    void pause(int ticks) {
        rest = Math.max(rest, ticks);
    }

    boolean holds(Entity e) {
        return now != null && now.kind.equals("grab");
    }

    private List<Atk> attacks() {
        List<Atk> all = mob.fight != null ? mob.fight.attacks() : mob.elite != null ? mob.elite.attacks : mob.def().attacks;
        if (!mob.has("explodes")) return all;
        List<Atk> more = new ArrayList<>(all);
        more.add(BOOM);
        return more;
    }

    @Nullable Atk likely() {
        List<Atk> all = attacks();
        return all.stream().filter(a -> a != last || all.size() == 1).min(Comparator.comparingInt(a -> ready.getOrDefault(a, 0))).orElse(null);
    }

    /** How close it wants to be. */
    double want() {
        double close = 99, far = 0;
        for (Atk a : attacks()) {
            if (a.close()) close = Math.min(close, a.reach());
            else far = Math.max(far, Math.min(a.reach(), 12));
        }
        return close < 99 ? Math.max(.4, close * .7) : far * .65;
    }

    @Nullable Atk choose(LivingEntity t, double dist) {
        if (--rest > 0) return null;
        // Two bosses at once take turns, unless the worlds lean hard.
        if (mob.fight != null && mob.hard().crowd < 3 && mob.fight.mateBusy()) return null;
        List<Atk> can = new ArrayList<>();
        boolean sees = mob.fight != null || mob.getSensing().hasLineOfSight(t), silent = dev.worldkeepers.combat.Sets.silent(mob);
        for (Atk a : attacks()) {
            if (silent && a.kind.matches("shoot|rain|beam")) continue;
            if (ready.getOrDefault(a, 0) > mob.tickCount || dist > a.reach()) continue;
            boolean ok = switch (a.kind) {
                case "heal" -> mob.getHealth() < mob.getMaxHealth() * .7f;
                // More only come when most of the last ones are gone.
                case "summon" -> minions(a) * 2 <= a.integer("count", 3) * (mob.hard().crowd - 1) && room() > 0;
                case "blink" -> dist > 4 || mob.fight != null;
                case "charge", "leap" -> sees && dist > 1.5;
                case "guard" -> dist < 8;
                default -> sees;
            };
            if (ok) can.add(a);
        }
        if (can.size() > 1) can.remove(last);
        if (can.isEmpty()) return null;
        if (mob.fight == null && t instanceof ServerPlayer) {
            long[] turns = TURNS.computeIfAbsent(t.getUUID(), k -> new long[8]);
            long time = level().getGameTime();
            int free = -1;
            for (int i = 0; i < (mob.minion ? Math.max(1, mob.hard().crowd - 1) : mob.hard().crowd); i++) if (turns[i] <= time || turns[i] > time + 400) free = i;
            if (free < 0) {
                queue = mob.tickCount + 10;
                rest = 6;
                return null;
            }
            Atk a = can.get(random.nextInt(can.size()));
            turns[free] = time + a.warn(mob.warning()) + 6;
            return a;
        }
        return can.get(random.nextInt(can.size()));
    }

    private long minions(Atk a) {
        String id = Content.str(a.json, "mob", "");
        if (mob.fight != null) return mob.fight.minions.stream().filter(u -> level().getEntity(u) instanceof WkMob m && m.isAlive() && m.contentId().equals(id)).count();
        return level().getEntitiesOfClass(WkMob.class, mob.getBoundingBox().inflate(32), m -> m.minion && m.contentId().equals(id)).size();
    }

    // --- one attack ---------------------------------------------------------------------------------------------------

    void again() {
        if (last == null || target == null || !target.isAlive()) return;
        cancel();
        start(last, target);
    }

    void start(Atk a, LivingEntity t) {
        now = last = a;
        target = t;
        age = 0;
        windup = a.warn(mob.warning());
        struggle = 0;
        locked = false;
        hit.clear();
        again.clear();
        drawn.clear();
        spots = List.of();
        start = mob.position();
        mob.getNavigation().stop();
        mob.face(t.position(), 30);
        yaw = mob.getYRot();
        spot = t.position();
        mob.act(a.pose, windup, active(a));
        Vec3 head = mob.position().add(Vec3.directionFromRotation(0, yaw).scale(half() + .4)).add(0, mob.getBbHeight() * .8, 0);
        if (!a.tell.isEmpty()) Fx.popup(level(), head, a.tell, bright(a.color), Mth.clamp(.8f + mob.getBbHeight() * .15f, 1, 2.2f));
        if (!a.say.isEmpty() && mob.tickCount > quiet) {
            quiet = mob.tickCount + 160;
            mob.say(a.say);
        } else mob.voice("attack", 1);
        boolean wide = a.kind.matches("slam|safe|rain|lines|beam|pull|push|boom");
        Fx.sound(level(), mob.position(), Sounds.get(windup < 14 ? "sfx.warn_high" : wide || windup > 32 ? "sfx.warn_low" : "sfx.warn"), mob.fight != null ? 1 : .5f, 1);
        prepare(a);
        draw(a, true);
    }

    /** Words stay readable whatever colour the attack has. */
    private static int bright(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return (r + 255) / 2 << 16 | (g + 255) / 2 << 8 | (b + 160) / 2;
    }

    private int active(Atk a) {
        return switch (a.kind) {
            case "charge" -> (int) (a.num("length", 14) / a.num("speed", 1.2)) + 2;
            case "leap" -> flight();
            case "beam", "grab", "guard" -> a.integer("ticks", 40);
            case "custom" -> 20;
            default -> 0;
        };
    }

    private int flight() {
        return (int) Mth.clamp(9 + Math.sqrt(mob.distanceToSqr(target)) * .8, 10, 24);
    }

    /** Places that are fixed from the start. */
    private void prepare(Atk a) {
        Vec3 c = mob.fight != null && a.kind.equals("safe") ? mob.fight.center() : mob.position();
        switch (a.kind) {
            case "rain" -> {
                List<Vec3> s = new ArrayList<>();
                double r = a.num("radius", 10);
                List<LivingEntity> near = around(mob.position(), r + 4, 12);
                int n = a.integer("count", 8);
                for (LivingEntity e : near) if (s.size() < n) s.add(e.position().add(e.getDeltaMovement().multiply(6, 0, 6)));
                while (s.size() < n) s.add(floor(c.add(polar(random.nextDouble() * 360, 2 + random.nextDouble() * (r - 2)))));
                spots = s;
            }
            case "safe" -> {
                List<Vec3> s = new ArrayList<>();
                double r = Math.min(a.num("radius", 24), 32), off = random.nextDouble() * 360;
                int n = Math.max(1, a.integer("gaps", 3));
                for (int i = 0; i < n; i++) s.add(floor(c.add(polar(off + i * 360. / n, r * (.25 + random.nextDouble() * .35)))));
                spots = s;
                spot = c;
            }
            case "summon" -> {
                List<Vec3> s = new ArrayList<>();
                int n = Math.min(a.integer("count", 3), Math.max(1, room()));
                double off = random.nextDouble() * 360;
                for (int i = 0; i < n; i++) s.add(floor(mob.position().add(polar(off + i * 360. / n, mob.getBbWidth() / 2 + 2.5))));
                spots = s;
            }
            case "blink" -> {
                Vec3 look = target.getLookAngle().multiply(1, 0, 1).normalize().scale(mob.getBbWidth() / 2 + 1.6);
                Vec3 p = floor(target.position().add(Content.flag(a.json, "behind", true) ? look.scale(-1) : look));
                spot = level().noCollision(mob, mob.getBoundingBox().move(p.subtract(mob.position())).deflate(.1)) ? p : floor(mob.position());
            }
            default -> {}
        }
    }

    /** How many more may come when one of the open country calls: no more than the Spawner would let near this player. */
    private int room() {
        return (mob.natural || !mob.den.isEmpty()) && mob.getTarget() instanceof ServerPlayer p ? Spawner.most(p.serverLevel()) - Spawner.foes(p).size() : 99;
    }

    private static Vec3 polar(double degrees, double r) {
        double a = Math.toRadians(degrees);
        return new Vec3(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    /** The ground at a place, near the height of the creature. */
    private Vec3 floor(Vec3 p) {
        var b = net.minecraft.core.BlockPos.containing(p.x, p.y + 3, p.z).mutable();
        for (int i = 0; i < 9; i++, b.move(0, -1, 0)) {
            var shape = level().getBlockState(b).getCollisionShape(level(), b);
            if (!shape.isEmpty()) return new Vec3(p.x, b.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), p.z);
        }
        return p;
    }

    private double half() {
        return mob.getBbWidth() / 2;
    }

    /** Shows the danger. First it follows the creature or its target, once locked it stays. */
    private void draw(Atk a, boolean fresh) {
        ServerLevel level = level();
        List<Integer> old = List.copyOf(drawn);
        drawn.clear();
        int left = windup - age, i = 0;
        Entity me = locked ? null : mob;
        Vec3 at = mob.position();
        double y = locked ? yaw : 0;
        switch (a.kind) {
            case "melee" -> add(old, Danger.CONE, me, List.of(at), y, half() + a.range, a.num("arc", 90), a, left, 0);
            case "grab" -> add(old, Danger.CONE, me, List.of(at), y, half() + a.range, 60, a, left, 0);
            case "cone" -> add(old, Danger.CONE, me, List.of(at), y, half() + a.reach(), a.num("angle", 60), a, left, 0);
            case "charge" -> add(old, Danger.LINE, me, List.of(at), y, half() + a.num("length", 14), mob.getBbWidth() + .6, a, left, active(a));
            case "beam" -> {
                add(old, Danger.CONE, me, List.of(at), y, half() + a.num("length", 20), Math.max(8, a.num("sweep", 60)), a, left, active(a));
            }
            case "shoot" -> add(old, Danger.LINE, me, List.of(at), y, half() + Math.min(a.reach(), 24), .5, a, left, 0);
            case "lines" -> {
                int n = Math.max(1, a.integer("count", 3));
                for (; i < n; i++) add(old, Danger.LINE, me, List.of(at), y + spread(i, n), half() + a.num("length", 16), a.num("width", 2), a, left, 0);
            }
            case "slam", "push", "pull", "boom" -> add(old, Danger.RING, me, List.of(at), 0, half() + a.num("radius", 5), 0, a, left, 0);
            case "leap" -> add(old, Danger.RING, locked ? null : target, List.of(locked ? spot : target.position()), 0, a.num("radius", 3), 0, a, left + active(a), 0);
            case "zone" -> add(old, Danger.RING, locked ? null : target, List.of(locked ? spot : target.position()), 0, a.num("radius", 4), 0, a, left, a.integer("ticks", 100));
            case "rain" -> add(old, Danger.SPOTS, null, spots, 0, 1.7, 0, a, left, 0);
            case "summon" -> add(old, Danger.SPOTS, null, spots, 0, .9, 0, a, left, 0);
            case "blink" -> add(old, Danger.RING, null, List.of(spot), 0, half() + .8, 0, a, left, 0);
            case "safe" -> {
                List<Vec3> all = new ArrayList<>(List.of(spot));
                all.addAll(spots);
                add(old, Danger.SAFE, null, all, 0, Math.min(a.num("radius", 24), 32), 2.6, a, left, 0);
            }
            case "custom" -> {
                if (a.json.has("radius")) add(old, Danger.RING, me, List.of(at), 0, half() + a.num("radius", 5), 0, a, left, 0);
                else if (a.power > 0 && (!DRAWS.contains(Content.str(a.json, "hook", "")) || SUDDEN.contains(Content.str(a.json, "hook", "")))) add(old, Danger.RING, locked ? null : target, List.of(locked ? spot : target.position()), 0, 2.5, 0, a, left, 0);
            }
            default -> {}
        }
    }

    private void add(List<Integer> old, int kind, @Nullable Entity attach, List<Vec3> at, double yaw, double a, double b, Atk atk, int total, int hold) {
        int id = old.size() > drawn.size() ? old.get(drawn.size()) : -1;
        drawn.add(Danger.show(level(), id, kind, attach, at, yaw, a, b, atk.color, Math.max(1, total), hold, atk.kind.equals("rain") ? atk.look.isEmpty() ? "minecraft:stone" : atk.look : ""));
    }

    private static double spread(int i, int n) {
        return n > 6 ? i * 360. / n : (i - (n - 1) / 2.) * Math.min(32, 150. / n);
    }

    private int lockAt(Atk a) {
        return Math.max(1, windup - switch (a.kind) {
            case "melee", "grab" -> 5;
            case "leap", "zone" -> Math.max(4, windup / 4);
            default -> Math.max(5, windup / 3);
        });
    }

    /** True while an attack runs. */
    boolean tick() {
        if (now == null) return false;
        Atk a = now;
        age++;
        if (target == null || !target.isAlive() || target.level() != mob.level()) {
            if (age < windup) {
                cancel();
                return false;
            }
        }
        if (age < windup) {
            wind(a);
            return true;
        }
        if (age == windup) {
            lock(a);
            if (fire(a)) done(a);
            return true;
        }
        if (now == a && run(a, age - windup)) done(a);
        return true;
    }

    private void wind(Atk a) {
        if (!locked) {
            double gap = gap(mob, target);
            mob.face(target.position(), mob.fight != null ? 7 : 11);
            // Small things keep creeping closer until they swing.
            if (a.kind.equals("melee") && mob.fight == null && gap > a.range * .5 && !mob.airborne()) mob.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), .7);
            if (age >= lockAt(a)) lock(a);
        } else mob.faceYaw(yaw, 30);
        if (mob.airborne()) mob.setDeltaMovement(mob.getDeltaMovement().scale(.85));
        ServerLevel level = level();
        switch (a.kind) {
            case "pull" -> {
                Vec3 p = mob.position().add(polar(random.nextDouble() * 360, a.num("radius", 8)));
                level.sendParticles(ParticleTypes.CLOUD, p.x, p.y + .6, p.z, 0, mob.getX() - p.x, .2, mob.getZ() - p.z, .12);
            }
            case "heal" -> level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getRandomX(.8), mob.getRandomY(), mob.getRandomZ(.8), 1, 0, 0, 0, 0);
            case "boom" -> {
                level.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY(1), mob.getZ(), 2, .1, .1, .1, .02);
                if (gap(mob, target) > 7) cancel();
            }
            default -> {
                if (age % 3 == 0) level.sendParticles(WkMob.dust(a.color, 1), mob.getRandomX(.6), mob.getRandomY(), mob.getRandomZ(.6), 1, 0, 0, 0, 0);
            }
        }
    }

    private void lock(Atk a) {
        if (locked) return;
        locked = true;
        yaw = mob.getYRot();
        if (target != null && !a.kind.matches("safe|blink|boom")) spot = a.kind.matches("leap|zone") ? floor(target.position()) : target.position();
        if (age < windup) draw(a, false);
    }

    private void done(Atk a) {
        if (now != a) return;
        ready.put(a, mob.tickCount + (int) (a.cooldown * mob.pause()));
        now = null;
        drawn.clear();
        rest = a.kind.equals("blink") ? 5 : (int) (mob.pause() * (mob.fight != null ? mob.fight.breath() : 14 + random.nextInt(14)));
        // After a big one it has to catch its breath: that is when people hit back.
        if (mob.fight != null && a.big) rest += (int) (12 * mob.pause());
        // In the second half of a phase two attacks come in one breath, and the breath after them is a long one.
        if (mob.fight != null && !a.kind.matches("blink|heal|guard|summon|dark")) {
            if (chained) rest += (int) (22 * mob.pause());
            chained = !chained && mob.fight.hot() && random.nextFloat() < mob.hard().chain;
            if (chained) rest = 3;
        }
        if (mob.state() == State.GUARD) mob.state(State.NORMAL, -1);
        // The trait "opens": after every swing the armor in front is down for a moment.
        if (mob.has("opens") && a.kind.matches("melee|charge")) {
            mob.state(State.OPEN, 40);
            Fx.popup(level(), mob.getEyePosition().add(0, .6, 0), "NOW!", 0xFFE060, 1.4f);
        }
        mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0);
    }

    /** A custom attack has just hurt somebody. */
    void landed() {
        if (now != null && now.kind.equals("custom") && !now.json.has("radius") && age >= windup && age - windup < 14) SUDDEN.add(Content.str(now.json, "hook", ""));
    }

    /** Stops at once and takes the warning off the ground. */
    void cancel() {
        if (now == null) return;
        Atk a = now;
        if (mob.level() instanceof ServerLevel level && age < windup + active(a)) drawn.forEach(id -> Danger.clear(level, mob.position(), id));
        mob.stopScript();
        mob.ejectPassengers();
        mob.act("", 0, 0);
        done(a);
    }

    void clearLingers() {
        lingers.clear();
    }

    void linger() {
        lingers.removeIf(Linger::tick);
    }

    /** A burning patch that stays for a while. */
    void patch(Atk a, Vec3 at) {
        Vec3 was = spot;
        spot = at;
        Danger.show(level(), -1, Danger.RING, null, List.of(at), 0, a.num("radius", 1), 0, a.color, 10, a.integer("ticks", 60), "");
        zone(a);
        spot = was;
    }

    /** share: of its whole health. Heavy hits interrupt small creatures, and anybody's healing. */
    void hurt(float share, @Nullable Entity by) {
        if (now == null) return;
        if (now.kind.equals("heal") && winding() && share > .02f) {
            cancel();
            mob.state(State.STUN, 30);
            Fx.popup(level(), mob.getEyePosition(), "INTERRUPTED!", 0x90FFA0, 1.1f);
        } else if (now.kind.equals("grab") && by != null && ++struggle >= 3 && !winding()) cancel();
        else if (mob.fight == null && winding() && share >= .35f && !now.kind.equals("boom")) mob.stagger(12);
    }

    // --- the hit ------------------------------------------------------------------------------------------------------

    private List<LivingEntity> around(Vec3 c, double r, double up) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 1, up, r + 1), mob::mayHit);
    }

    /** A bit of the body may stick into the shape without being hit. */
    private static double body(Entity e) {
        return e.getBbWidth() * .3;
    }

    private List<LivingEntity> disc(Vec3 c, double r) {
        return around(c, r, Math.max(2.5, mob.getBbHeight() * .6)).stream().filter(e -> Math.hypot(e.getX() - c.x, e.getZ() - c.z) <= r + body(e)).toList();
    }

    private List<LivingEntity> cone(double yaw, double length, double angle) {
        Vec3 c = mob.position();
        return around(c, length, Math.max(3, mob.getBbHeight())).stream().filter(e -> {
            double dx = e.getX() - c.x, dz = e.getZ() - c.z, d = Math.hypot(dx, dz);
            float off = Math.abs(Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90 - (float) yaw));
            return d <= length + body(e) && (d < half() + .4 || off <= angle / 2 + Math.toDegrees(Math.atan2(body(e), d))) && mob.hasLineOfSight(e);
        }).toList();
    }

    private List<LivingEntity> line(Vec3 c, double yaw, double length, double width) {
        Vec3 d = Vec3.directionFromRotation(0, (float) yaw);
        return around(c, length, Math.max(3, mob.getBbHeight())).stream().filter(e -> {
            double dx = e.getX() - c.x, dz = e.getZ() - c.z, along = dx * d.x + dz * d.z;
            return along > -half() && along <= length + body(e) && Math.abs(dx * d.z - dz * d.x) <= width / 2 + body(e) && mob.hasLineOfSight(e);
        }).toList();
    }

    private void hitAll(List<LivingEntity> who, Atk a, Vec3 origin) {
        for (LivingEntity e : who) if (hit.add(e.getId())) mob.hit(e, a.power, a, origin, null);
    }

    private void thump(Vec3 at, double r, float power, String sound) {
        ServerLevel level = level();
        var ground = level.getBlockState(net.minecraft.core.BlockPos.containing(at).below());
        if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + .2, at.z, (int) Math.min(90, 14 + r * 9), r * .4, .1, r * .4, .15);
        Fx.sound(level, at, Sounds.get(sound), 1.2f, Mth.clamp(1.25f - mob.getBbHeight() * .1f, .55f, 1.2f));
        Fx.shake(level, at, 10 + r * 2, power * (mob.fight != null ? 1.3f : .6f), 7);
    }

    /** The first moment after the wind-up. True when the attack is over with it. */
    boolean fire(Atk a) {
        ServerLevel level = level();
        Vec3 me = mob.position(), look = Vec3.directionFromRotation(0, yaw);
        switch (a.kind) {
            case "melee" -> {
                double r = half() + a.range;
                hitAll(cone(yaw, r, a.num("arc", 90)), a, me);
                Vec3 p = me.add(look.scale(r * .7));
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, mob.getY(.55), p.z, 1 + (int) half(), half() * .5, .1, half() * .5, 0);
                Fx.sound(level, me, Sounds.get("sfx.swing"), 1, Mth.clamp(1.3f - mob.getBbHeight() * .15f, .5f, 1.3f));
                if (mob.fight != null) thump(p, 1.5, .5f, "sfx.thud");
                return true;
            }
            case "cone" -> {
                double r = half() + a.reach(), angle = a.num("angle", 60);
                hitAll(cone(yaw, r, angle), a, me);
                for (int i = 0; i < 40; i++) {
                    Vec3 d = Vec3.directionFromRotation(random.nextFloat() * 10 - 5, (float) (yaw + (random.nextDouble() - .5) * angle));
                    Vec3 p = me.add(d.scale(half() + random.nextDouble() * r * .8)).add(0, mob.getBbHeight() * .4, 0);
                    level.sendParticles(WkMob.dust(a.color, 1.8f), p.x, p.y, p.z, 1, .1, .1, .1, 0);
                    if (i % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 0, d.x, d.y, d.z, .25);
                }
                Fx.sound(level, me, Sounds.get("sfx.whoosh"), 1.2f, .8f);
                Fx.shake(level, me, 16, .5f, 6);
                return true;
            }
            case "slam" -> {
                double r = half() + a.num("radius", 5);
                hitAll(disc(me, r), a, me);
                thump(me, r, 1.2f, "sfx.slam");
                for (int i = 0; i < a.integer("rings", 1); i++) wave(a, me, half() + .5, r * 1.8 + 3, i * 12);
                return true;
            }
            case "boom" -> {
                spot = me;
                burst(a);
                mob.hurt(mob.damageSources().genericKill(), Float.MAX_VALUE);
                return true;
            }
            case "lines" -> {
                int n = Math.max(1, a.integer("count", 3));
                double length = half() + a.num("length", 16), width = a.num("width", 2);
                for (int i = 0; i < n; i++) {
                    double y = yaw + spread(i, n);
                    hitAll(line(me, y, length, width), a, me);
                    Vec3 d = Vec3.directionFromRotation(0, (float) y);
                    for (double s = half(); s < length; s += .8) {
                        Vec3 p = floor(me.add(d.scale(s)));
                        level.sendParticles(WkMob.dust(a.color, 2), p.x, p.y + .4, p.z, 2, width * .2, .4, width * .2, 0);
                        level.sendParticles(ParticleTypes.CRIT, p.x, p.y + .2, p.z, 1, width * .2, .1, width * .2, .3);
                    }
                }
                thump(me.add(look.scale(3)), 3, .9f, "sfx.slam");
                return true;
            }
            case "rain" -> {
                for (Vec3 s : spots) {
                    for (LivingEntity e : disc(s, 1.7)) if (hit.add(e.getId())) mob.hit(e, a.power, a, s, null);
                    thump(s, 1.2, .35f, "sfx.thud");
                }
                return true;
            }
            case "safe" -> {
                double r = Math.min(a.num("radius", 24), 32);
                for (LivingEntity e : around(spot, r, 16)) {
                    if (e.position().distanceToSqr(spot) > r * r + 60 || spots.stream().anyMatch(s -> Math.hypot(s.x - e.getX(), s.z - e.getZ()) < 2.9)) continue;
                    mob.hit(e, a.power, a, spot, null);
                    if (e instanceof ServerPlayer p) Fx.flash(p, 0x80000000 | a.color, 10);
                }
                for (int i = 0; i < 140; i++) {
                    Vec3 p = floor(spot.add(polar(random.nextDouble() * 360, Math.sqrt(random.nextDouble()) * r)));
                    if (spots.stream().noneMatch(s -> s.distanceToSqr(p) < 7.5)) level.sendParticles(WkMob.dust(a.color, 3), p.x, p.y + .6, p.z, 2, .3, .8, .3, 0);
                }
                thump(spot, 8, 2, "sfx.explode");
                return true;
            }
            case "pull", "push" -> {
                boolean in = a.kind.equals("pull");
                for (LivingEntity e : disc(me, half() + a.num("radius", 8))) {
                    if (!mob.hasLineOfSight(e)) continue;
                    Vec3 d = e.position().subtract(me).multiply(1, 0, 1);
                    double l = Math.max(.1, d.length());
                    d = d.scale(1 / l);
                    if (!in || l < half() + 2.5) mob.hit(e, a.power, a, me, null);
                    WkMob.shove(e, in ? d.scale(-Math.min(1.6, l * .17)).add(0, .3, 0) : d.scale(1.5).add(0, .5, 0), false);
                }
                Fx.ring(level, ParticleTypes.CLOUD, me.add(0, .5, 0), half() + (in ? 3 : a.num("radius", 8) * .7), 30);
                Fx.sound(level, me, Sounds.get(in ? "sfx.pull" : "sfx.push"), 1.4f, 1);
                Fx.shake(level, me, 18, .6f, 6);
                return true;
            }
            case "shoot" -> {
                shoot(a);
                return true;
            }
            case "summon" -> {
                String id = Content.str(a.json, "mob", "");
                for (Vec3 s : spots) {
                    WkMob m = MobSystem.spawn(level, id, net.minecraft.core.BlockPos.containing(s));
                    if (m == null) break;
                    m.moveTo(s.x, s.y, s.z, random.nextFloat() * 360, 0);
                    m.minion = m.natural = true;
                    m.like(mob);
                    m.fierce *= mob.tuned();
                    m.setTarget(target);
                    if (mob.fight != null) mob.fight.minions.add(m.getUUID());
                    level.sendParticles(ParticleTypes.POOF, s.x, s.y + .5, s.z, 12, .3, .4, .3, .05);
                }
                Fx.sound(level, me, Sounds.get("sfx.summon"), 1.2f, 1);
                return true;
            }
            case "blink" -> {
                poofTo(spot);
                return true;
            }
            case "zone" -> {
                zone(a);
                return true;
            }
            case "heal" -> {
                mob.heal(mob.getMaxHealth() * (float) a.num("amount", .05));
                Fx.popup(level, mob.getEyePosition(), "+", 0x70FF80, 2);
                level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY(1), mob.getZ(), 6, .5, .3, .5, 0);
                Fx.sound(level, me, Sounds.get("sfx.heal"), 1, 1);
                return true;
            }
            case "dark" -> {
                int ticks = a.integer("ticks", 80);
                // Only bosses take somebody's sight, and it shows as an effect. Everybody else vanishes in smoke.
                if (!mob.def().boss()) level.sendParticles(ParticleTypes.LARGE_SMOKE, me.x, me.y + .5, me.z, 30, .5, .6, .5, .02);
                for (LivingEntity e : around(me, 32, 16)) {
                    if (mob.def().boss()) e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ticks + 40, 0, false, false, true), mob);
                    if (a.gauge != 0 && e instanceof ServerPlayer p) Hooks.gauge(p, (float) a.gauge);
                }
                Fx.sound(level, me, Sounds.get("sfx.dark"), 1.5f, 1);
                if (target != null) blinkNear(target, 5);
                return true;
            }
            case "guard" -> {
                mob.state(State.GUARD, -1);
                return false;
            }
            case "leap" -> {
                mob.script(spot, active(a), 1.6 + Math.sqrt(me.distanceToSqr(spot)) * .16);
                Fx.sound(level, me, Sounds.get("sfx.dash"), 1, Mth.clamp(1.3f - mob.getBbHeight() * .12f, .6f, 1.3f));
                return false;
            }
            case "charge" -> {
                start = me;
                Fx.sound(level, me, Sounds.get("sfx.whoosh"), 1.2f, .9f);
                return false;
            }
            case "beam" -> {
                Danger.show(level, -1, Danger.BEAM, mob, List.of(me), yaw, half() + a.num("length", 20), a.num("sweep", 60), a.color, 1, active(a), "");
                Fx.sound(level, me, Sounds.get("sfx.beam"), 1.5f, 1);
                return false;
            }
            case "grab" -> {
                List<LivingEntity> near = cone(yaw, half() + a.range, 60);
                if (near.isEmpty()) {
                    Fx.popup(level, mob.getEyePosition(), "MISSED!", 0xE0E0E0, .9f);
                    return true;
                }
                LivingEntity e = near.getFirst();
                if (!mob.hit(e, a.power * .5, a, me, null) || !e.startRiding(mob, true)) return true;
                Fx.popup(level, e.getEyePosition(), "GRABBED!", 0xFFB040, 1.3f);
                Fx.sound(level, e.position(), Sounds.get("sfx.grab"), 1, 1);
                if (e instanceof ServerPlayer p) p.displayClientMessage(net.minecraft.network.chat.Component.literal("Sneak or hit back to get free"), true);
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    /** Every tick after that, t from 1. */
    private boolean run(Atk a, int t) {
        ServerLevel level = level();
        switch (a.kind) {
            case "charge" -> {
                double v = a.num("speed", 1.2);
                Vec3 d = Vec3.directionFromRotation(0, yaw);
                mob.faceYaw(yaw, 90);
                boolean edge = !mob.airborne() && mob.onGround() && floorless(mob.position().add(d.scale(half() + v)));
                if (edge && mob.fight == null) edge = random.nextInt(3) > 0;
                if (!edge) mob.setDeltaMovement(d.x * v, mob.airborne() ? 0 : Math.min(mob.getDeltaMovement().y, -.1), d.z * v);
                if (!edge) {
                    Vec3 before = mob.position();
                    mob.move(net.minecraft.world.entity.MoverType.SELF, mob.getDeltaMovement());
                    mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
                    level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, mob.getX(), mob.getY() + .1, mob.getZ(), 1, half() * .5, .05, half() * .5, .01);
                    boolean wall = mob.position().subtract(before).multiply(1, 0, 1).length() < v * .3;
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(.35), mob::mayHit)) if (hit.add(e.getId()) && mob.hit(e, a.power, a, mob.position().subtract(d), null)) {
                        WkMob.shove(e, d.scale(.9).add(0, .35, 0), true);
                        thump(e.position(), 1, .8f, "sfx.bonk");
                    }
                    if (wall && t > 1) {
                        thump(mob.position().add(d.scale(half())), 2, 1.1f, "sfx.bonk");
                        boolean stuck = mob.has("stuck_after_charge");
                        Fx.popup(level, mob.getEyePosition(), stuck ? "STUCK!" : "BONK!", 0xFFD040, 1.4f);
                        if (stuck) mob.state(State.STUN, 70);
                        return true;
                    }
                }
                return edge || mob.position().subtract(start).horizontalDistance() >= a.num("length", 14) || t > active(a) + 8;
            }
            case "leap" -> {
                if (mob.scripted() && t < 40) return false;
                double r = a.num("radius", 3);
                Vec3 at = mob.position();
                hitAll(disc(at, r), a, at);
                thump(at, r, 1, "sfx.slam");
                return true;
            }
            case "beam" -> {
                int n = active(a);
                double y = yaw + a.num("sweep", 60) * ((double) t / n - .5);
                mob.faceYaw((float) y, 90);
                for (LivingEntity e : line(mob.position(), y, half() + a.num("length", 20), 1.1)) {
                    if (again.getOrDefault(e.getId(), 0) > t) continue;
                    again.put(e.getId(), t + 12);
                    mob.hit(e, a.power, a, mob.position(), null);
                }
                if (t % 4 == 0) Fx.shake(level, mob.position(), 20, .25f, 5);
                return t >= n;
            }
            case "grab" -> {
                if (!(mob.getFirstPassenger() instanceof LivingEntity e)) return true;
                if (t % 12 == 0 && mob.mayHit(e)) mob.hit(e, a.power * .3, a, mob.position(), null);
                if (t < dev.worldkeepers.combat.Sets.held(e, active(a))) return false;
                e.stopRiding();
                WkMob.shove(e, mob.getLookAngle().multiply(1, 0, 1).normalize().scale(1.1).add(0, .5, 0), false);
                return true;
            }
            case "guard" -> {
                if (target != null) mob.face(target.position(), 5);
                return t >= active(a);
            }
            case "custom" -> {
                String hook = Content.str(a.json, "hook", "");
                Hooks.Attack run = Hooks.ATTACKS.get(hook);
                if (run == null) {
                    if (ready.putIfAbsent(a, 0) == null) Worldkeepers.LOG.error("{}: no attack hook {}", mob.contentId(), hook);
                    return true;
                }
                int before = Danger.next;
                boolean over = run.tick(mob, target, a.json, t - 1) || t > 600;
                if (t <= 2 && Danger.next != before) DRAWS.add(hook);
                if (t == 2 && !over && a.power > 0 && !a.json.has("radius") && !DRAWS.contains(hook)) add(List.of(), Danger.RING, mob, List.of(mob.position()), 0, half() + 3, 0, a, 14, 20);
                return over;
            }
            default -> {
                return true;
            }
        }
    }

    private boolean floorless(Vec3 p) {
        var b = net.minecraft.core.BlockPos.containing(p).mutable();
        for (int i = 0; i < 6; i++, b.move(0, -1, 0)) if (!level().getBlockState(b).getCollisionShape(level(), b).isEmpty()) return false;
        return true;
    }

    private void shoot(Atk a) {
        ServerLevel level = level();
        int n = Math.max(1, a.integer("count", 1));
        double v = a.num("speed", 1.2), spread = a.num("spread", 10);
        boolean arc = Content.flag(a.json, "arc", false);
        Vec3 from = mob.position().add(0, mob.getBbHeight() * .65, 0).add(Vec3.directionFromRotation(0, yaw).scale(half() + .3));
        Vec3 aim = target == null ? from.add(Vec3.directionFromRotation(0, yaw).scale(10)) : target.position().add(0, target.getBbHeight() * .5, 0);
        // The line on the ground was locked, so the shot follows it and only the height is still aimed.
        double flat = Math.max(1, Math.hypot(aim.x - from.x, aim.z - from.z)), up = aim.y - from.y;
        double vy = arc ? up / (flat / (v * .8)) + .5 * .05 * flat / (v * .8) * 1.08 : up / flat * v;
        for (int i = 0; i < n; i++) {
            WkShot s = new WkShot(MobSystem.SHOT, level);
            double y = yaw + (n == 1 ? 0 : n > 8 && spread >= 40 ? i * 360. / n : (i - (n - 1) / 2.) * spread);
            Vec3 d = Vec3.directionFromRotation(0, (float) y).scale(arc ? v * .8 : v);
            s.setOwner(mob);
            s.setItem(item(a.look));
            s.atk = a;
            s.arc = arc;
            if (Content.flag(a.json, "homing", false)) s.chase = target;
            s.setPos(from);
            s.setDeltaMovement(d.x, Mth.clamp(vy, -v * 1.5, v * 1.5), d.z);
            level.addFreshEntity(s);
        }
        Fx.sound(level, from, Sounds.get("sfx.swing_light"), 1, .9f + random.nextFloat() * .2f);
    }

    static ItemStack item(String id) {
        var item = id.isEmpty() ? Items.FIRE_CHARGE : BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        return new ItemStack(item == Items.AIR ? Items.FIRE_CHARGE : item);
    }

    /** An explosion somewhere, also of somebody who is already dead. */
    void last(Atk a, Vec3 at, double r) {
        ServerLevel level = level();
        for (LivingEntity e : around(at, r, 3)) if (e.position().subtract(at).horizontalDistance() <= r + body(e)) mob.hit(e, a.power, a, at, null);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + .5, at.z, 1, 0, 0, 0, 0);
        Fx.popup(level, at.add(0, 1.5, 0), "BOOM!", 0xFFB020, 1.6f);
        thump(at, r, 1.4f, "sfx.explode");
    }

    private void burst(Atk a) {
        double r = half() + a.num("radius", 3.5);
        ServerLevel level = level();
        for (LivingEntity e : disc(spot, r)) mob.hit(e, a.power, a, spot, null);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, spot.x, spot.y + .5, spot.z, 1, 0, 0, 0, 0);
        Fx.popup(level, spot.add(0, 1.5, 0), "BOOM!", 0xFFB020, 1.6f);
        thump(spot, r, 1.4f, "sfx.explode");
    }

    /** A ring that runs along the floor. Whoever is in the air when it passes is fine. */
    private void wave(Atk a, Vec3 c, double r0, double max, int delay) {
        ServerLevel level = level();
        Set<Integer> done = new HashSet<>();
        int[] t = {-delay};
        lingers.add(() -> {
            if (t[0]++ < 0) return false;
            if (t[0] == 1) {
                Danger.wave(level, c, max, WAVE, a.color);
                Fx.sound(level, c, Sounds.get("sfx.shockwave"), 1, 1);
            }
            double r = t[0] * WAVE;
            if (r < r0) return false;
            for (LivingEntity e : around(c, r + 1, 2.5)) {
                double d = Math.hypot(e.getX() - c.x, e.getZ() - c.z);
                if (Math.abs(d - r) < .45 && e.onGround() && done.add(e.getId())) mob.hit(e, a.power * .6, a, c, null);
            }
            return r > max;
        });
    }

    private void zone(Atk a) {
        ServerLevel level = level();
        Vec3 c = spot;
        double r = a.num("radius", 4);
        int every = Math.max(5, a.integer("every", 10)), ticks = a.integer("ticks", 100);
        ParticleOptions look = particle(a.look, a.color);
        int[] t = {0};
        Fx.sound(level, c, Sounds.get("sfx.splat"), 1.2f, .7f);
        lingers.add(() -> {
            for (int i = 0; i < 3; i++) {
                Vec3 p = c.add(polar(random.nextDouble() * 360, Math.sqrt(random.nextDouble()) * r));
                level.sendParticles(look, p.x, p.y + .2, p.z, 1, .1, .1, .1, .01);
            }
            if (++t[0] % every == 0) for (LivingEntity e : disc(c, r)) mob.hit(e, a.power * .5, a, c, null);
            return t[0] >= ticks;
        });
    }

    private static ParticleOptions particle(String id, int color) {
        if (!id.isEmpty() && BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.parse(id)) instanceof ParticleOptions p) return p;
        return WkMob.dust(color, 1.6f);
    }

    /** Next to somebody, somewhere it fits. */
    private void blinkNear(LivingEntity t, double r) {
        for (int i = 0; i < 10; i++) {
            Vec3 p = floor(t.position().add(polar(random.nextDouble() * 360, half() + r)));
            if (mob.fight != null && p.distanceToSqr(mob.fight.leash(p)) > .01) continue;
            if (level().noCollision(mob, mob.getBoundingBox().move(p.subtract(mob.position())).deflate(.1))) {
                poofTo(p);
                return;
            }
        }
    }

    void poof(LivingEntity t, boolean behind) {
        blinkNear(t, behind ? 1.5 : 4);
    }

    void poofTo(Vec3 p) {
        ServerLevel level = level();
        for (int i = 0; i < 2; i++) {
            level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(.5), mob.getZ(), 25, half() * .6, mob.getBbHeight() * .3, half() * .6, .04);
            if (i == 0) mob.teleportTo(p.x, p.y, p.z);
        }
        Fx.sound(level, p, Sounds.get("sfx.blink"), 1, .8f);
        if (target != null) mob.face(target.position(), 180);
    }
}
