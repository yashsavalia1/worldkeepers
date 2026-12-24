package dev.worldkeepers.mob;

import com.google.gson.JsonElement;
import com.mojang.authlib.GameProfile;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobDef.Atk;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** One boss against one scripted player: a quick fight against somebody who steps out of danger, then every attack once at somebody who stands still. */
public final class Bout {
    private static final int LIMIT = 3000, SWING = 5, PLAYED = 40, REACTION = 6, FAIR = 14;
    private static final double REACH = 2.8;
    /** Hitting only gets it halfway, then the player hands the knots over. */
    static final Set<String> BY_HAND = Set.of("empty_throne:first_draft");
    private static final List<Bout> ALL = new ArrayList<>();
    /** The full test set has no time for the drills, only for the fights. */
    private static final boolean DRILLS = FabricLoader.getInstance().getEntrypointContainers("fabric-gametest", Object.class).size() == 1;
    private static Set<String> facts;
    private static long ticks, began;

    record Seen(Danger.Shape shape, long first, long at) {
        long end() {
            return at + shape.total() + shape.hold() + 2;
        }
    }

    private static final class Use {
        int used, hits, bare, off, lead = 999;
    }

    private static final class Blow {
        final Atk atk;
        final long start;
        Blow before;
        boolean over;

        Blow(Atk atk, long start, Blow before) {
            this.atk = atk;
            this.start = start;
            this.before = before;
            if (before != null) before.before = null;
        }
    }

    private static final class Round {
        int ticks, hits, wasted, shots, windups;
        double taken, others;
    }

    private final ServerLevel level;
    private final MobDef def;
    private final BlockPos at;
    private final int chunks;
    private final EmbeddedChannel channel;
    private final ServerPlayer p;
    private final Round[] rounds;
    /** Whose attacks are shown one by one. */
    private final List<String> drills = new ArrayList<>();
    private final Set<String> taught = new HashSet<>();
    private int lesson, stage, lull, busy;
    private float low = 1;
    private final List<String> problems = new ArrayList<>();
    private final Set<String> signals = new HashSet<>();
    private final Map<Integer, Seen> shapes = new HashMap<>();
    private final Deque<Long> starts = new ArrayDeque<>();
    private final List<WkMob> bosses = new ArrayList<>();
    private final Map<WkMob, Blow> blows = new HashMap<>();
    private final Map<String, Use> uses = new LinkedHashMap<>();
    private final Map<String, Integer> phases = new TreeMap<>(), strange = new TreeMap<>();
    private int index, wait = 20, swings;
    private long nextSwing, lastReach;
    private boolean started, done;

    private Bout(ServerLevel level, MobDef def) {
        this.level = level;
        this.def = def;
        drills.add(def.id);
        for (MobDef d : MobDef.ALL.values()) if (Content.str(d.json, "pair", "").equals(def.id) || Content.str(def.json, "pair", "").equals(d.id)) drills.add(d.id);
        rounds = java.util.stream.Stream.generate(Round::new).limit(DRILLS ? drills.size() + 1 : 1).toArray(Round[]::new);
        int n = ALL.size(), x = 20000 + n % 10 * 320, z = 20000 + n / 10 * 320;
        chunks = Mth.ceil((def.arena + 10) / 16);
        force(x, z, true);
        at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        var line = new EmbeddedChannel[1];
        p = Dummy.join(level, "bout" + n, line);
        channel = line[0];
        p.teleportTo(x + .5, at.getY(), z + 9.5);
        ALL.add(this);
    }

    private void force(int x, int z, boolean on) {
        for (int i = -chunks; i <= chunks; i++) for (int k = -chunks; k <= chunks; k++) level.setChunkForced((x >> 4) + i, (z >> 4) + k, on);
    }

    /** All bosses of one world. WK_BOSS=buried_sun in the environment or -Dwk.boss leaves the others out. */
    public static void world(GameTestHelper t, String ns) {
        if (Human.wanted()) {
            t.succeed();
            return;
        }
        if (facts == null) listen(t.getLevel());
        String only = System.getProperty("wk.boss", Objects.requireNonNullElse(System.getenv("WK_BOSS"), ""));
        List<Bout> mine = new ArrayList<>();
        if (only.isBlank() || List.of(only.split(",")).contains(ns)) for (MobDef d : List.copyOf(MobDef.ALL.values())) {
            String pair = Content.str(d.json, "pair", "");
            if (d.ns.equals(ns) && d.boss() && mine.stream().noneMatch(b -> b.def.id.equals(pair) || Content.str(b.def.json, "pair", "").equals(d.id))) mine.add(new Bout(t.getLevel(), d));
        }
        t.startSequence().thenWaitUntil(() -> t.assertTrue(mine.stream().allMatch(b -> b.done), "still fighting")).thenExecute(() -> {
            List<String> bad = mine.stream().filter(b -> !b.problems.isEmpty()).map(b -> b.def.path + ": " + String.join("; ", b.problems)).toList();
            t.assertTrue(bad.isEmpty(), "see build/bosses.txt. " + String.join(" | ", bad));
        }).thenSucceed();
    }

    private static void listen(ServerLevel level) {
        level.getServer().getPlayerList().setViewDistance(4);
        level.getServer().getPlayerList().setSimulationDistance(4);
        facts = new HashSet<>(Facts.all(level.getServer()).keySet());
        WkMob.BROKEN.clear();
        began = System.nanoTime();
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            List.copyOf(ALL).forEach(Bout::tick);
            if (++ticks % 100 == 0 && ALL.stream().anyMatch(b -> !b.done)) write();
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            for (Bout b : ALL) if (b.p == e && !b.done) b.hurt(source, taken);
        });
        Hooks.onSignal((who, id, n) -> {
            for (Bout b : ALL) if (b.p == who) b.signals.add(id);
        });
        Danger.watch = (l, s) -> {
            for (Bout b : ALL) if (!b.done && b.level == l && s.at().getFirst().subtract(Vec3.atCenterOf(b.at)).horizontalDistance() < 130) b.see(s);
        };
    }

    public static boolean watches(ServerPlayer p, WkMob boss) {
        return boss.fight.bar.getPlayers().contains(p);
    }

    // --- the course of it ---------------------------------------------------------------------------------------------

    private void tick() {
        channel.outboundMessages().clear();
        if (done) return;
        // Sends no packets, so the chunks that run would stay where it joined.
        if (level.getGameTime() % 10 == 0) level.getChunkSource().move(p);
        try {
            if (wait > 0) {
                if (--wait == 0) begin();
            } else if (index == 0) play();
            else drill();
        } catch (RuntimeException e) {
            problem("threw " + e + " at " + Arrays.stream(e.getStackTrace()).filter(f -> f.getClassName().startsWith("dev.worldkeepers")).limit(3).toList());
            next();
        }
    }

    private void begin() {
        clear();
        shapes.clear();
        bosses.clear();
        blows.clear();
        started = false;
        p.stopRiding();
        p.removeAllEffects();
        p.clearFire();
        p.setDeltaMovement(Vec3.ZERO);
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + 9.5);
        lastReach = level.getGameTime();
        WkMob m = index == 0 ? MobData.of(p.server).settle(level, def.id, at) : MobSystem.spawn(level, drills.get(index - 1), at);
        if (m == null) {
            problem("does not spawn");
            next();
            return;
        }
        bosses.add(m);
        if (index == 0) return;
        m.home = at;
        m.fight.rematch(p);
        taught.clear();
        lesson = stage = lull = busy = 0;
    }

    private void clear() {
        MobData.of(p.server).places.remove(def.id);
        level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(110, 80, 110)).forEach(Entity::discard);
    }

    private void next() {
        if (++index < rounds.length) {
            wait = 70;
            write();
            return;
        }
        index = rounds.length - 1;
        done = true;
        if (WkMob.BROKEN.stream().anyMatch(b -> phases.containsKey(b))) problem("an attack threw, see the log");
        clear();
        p.server.getPlayerList().remove(p);
        force(at.getX(), at.getZ(), false);
        write();
        if (ALL.stream().allMatch(b -> b.done)) for (String key : List.copyOf(Facts.all(p.server).keySet())) if (!facts.contains(key)) Facts.set(p.server, key, Facts.UNKNOWN);
    }

    private void problem(String what) {
        String line = (index == 0 ? "" : "standing still: ") + what;
        if (!problems.contains(line)) problems.add(line);
    }

    private void play() {
        long now = level.getGameTime();
        Round r = rounds[index];
        r.ticks++;
        for (WkMob m : level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(def.arena + 40, 60, def.arena + 40), m -> m.fight != null)) if (!bosses.contains(m)) bosses.add(m);
        if (!started) {
            started = bosses.stream().anyMatch(m -> m.fight.awake());
            if (!started && r.ticks == 80) {
                problem("does not wake when somebody stands nine blocks away");
                MobSystem.wake(p, def.id);
            } else if (r.ticks > 200) {
                problem("does not wake at all");
                next();
            }
            p.doTick();
            return;
        }
        for (WkMob m : bosses) {
            phases.merge(m.contentId(), m.phase(), Math::max);
            low = Math.min(low, m.getHealth() / m.getMaxHealth());
            follow(m, now);
        }
        List<WkMob> foes = bosses.stream().filter(m -> m.isAlive() && m.fight.awake() && m.state() != WkMob.State.KNEEL).sorted(Comparator.comparingDouble(m -> Striker.gap(p, m))).toList();
        if (foes.isEmpty()) {
            if (bosses.stream().allMatch(m -> !m.isAlive() || m.state() == WkMob.State.KNEEL)) {
                if (index == 0) judge();
            } else problem("went back to sleep in the middle of the fight");
            next();
            return;
        }
        if (BY_HAND.contains(def.id) && low <= .505f && foes.getFirst().phase() == def.phases.size() - 2) {
            next();
            return;
        }
        // Three pairs with a rest after each take most of the usual time alone.
        int limit = BY_HAND.contains(def.id) ? LIMIT * 3 / 2 : LIMIT;
        if (r.ticks > limit) {
            problem("gave up after " + limit + " ticks: lowest health " + Math.round(low * 100) + "%, phase " + (foes.getFirst().phase() + 1) + " of " + foes.getFirst().def().phases.size() + ", " + r.hits + " hits, " + r.wasted + " without effect, state " + foes.getFirst().state() + ", ticked " + foes.getFirst().tickCount + " of " + r.ticks);
            next();
            return;
        }
        shapes.values().removeIf(s -> now > s.end());
        while (!starts.isEmpty() && starts.peekFirst() < now - 700) starts.pollFirst();
        WkMob other = helper(foes.getFirst());
        move(other == null ? foes.getFirst() : other, now);
        swing(foes, now, r);
        p.doTick();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
    }

    private void follow(WkMob m, long now) {
        Atk a = m.striker.now();
        Blow b = blows.get(m);
        if (a != null && (b == null || b.over || b.atk != a)) {
            blows.put(m, new Blow(a, now, b));
            use(a).used++;
        } else if (a == null && b != null) b.over = true;
    }

    /** Every attack of every phase once, at a player who stands where it reaches. */
    private void drill() {
        long now = level.getGameTime();
        Round r = rounds[index];
        WkMob m = bosses.getFirst();
        for (WkMob o : level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(def.arena + 40, 60, def.arena + 40), o -> o != m && o.fight != null)) o.discard();
        if (!m.isAlive() || ++r.ticks > LIMIT) {
            problem((m.isAlive() ? "ran out of time" : "died") + " after " + taught.size() + " attacks");
            next();
            return;
        }
        follow(m, now);
        shapes.values().removeIf(s -> now > s.end());
        if (m.striker.now() == null) {
            m.striker.pause(60);
            lull--;
        }
        if (lull <= 0 && m.striker.now() == null || ++busy > 220) {
            Atk a = null;
            List<MobDef.Phase> all = m.def().phases;
            while (a == null && stage < all.size()) {
                List<Atk> list = all.get(stage).attacks();
                if (lesson >= list.size()) {
                    stage++;
                    lesson = 0;
                } else if (!taught.add(key(list.get(lesson++)))) continue;
                else a = list.get(lesson - 1);
            }
            if (a == null) {
                next();
                return;
            }
            level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(60), o -> o.fight == null).forEach(Entity::discard);
            m.striker.cancel();
            m.striker.clearLingers();
            m.fight.phase = stage;
            m.fight.calm = 0;
            m.setHealth(m.getMaxHealth());
            m.state(WkMob.State.NORMAL, -1);
            m.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
            p.stopRiding();
            p.setDeltaMovement(Vec3.ZERO);
            p.invulnerableTime = 0;
            p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5 + m.getBbWidth() / 2 + Mth.clamp(a.reach() * .5, 1, 7));
            m.setTarget(p);
            m.striker.start(a, p);
            follow(m, now);
            r.hits++;
            r.windups += a.windup;
            lull = 45;
            busy = 0;
        }
        p.zza = p.xxa = 0;
        p.setJumping(false);
        p.doTick();
        p.setHealth(p.getMaxHealth());
    }

    private void judge() {
        for (String id : new TreeSet<>(bosses.stream().map(WkMob::contentId).toList())) {
            MobDef d = MobDef.of(id);
            if (phases.getOrDefault(id, 0) < d.phases.size() - 1) problem(id + " ended in phase " + (phases.getOrDefault(id, 0) + 1) + " of " + d.phases.size());
            if (Keeper.of(p).sub("bosses").getInt(id) < 1) problem(id + ": win not counted");
            if (!Facts.get(p.server, id.replace(":", ":boss_")).equals("beaten")) problem(id + ": fact missing");
            if (!signals.contains("boss:" + id)) problem(id + ": no signal");
            for (JsonElement e : Content.list(d.json, "first")) {
                if (e.isJsonArray() && e.getAsJsonArray().size() > 3) continue;
                ItemStack s = MobDef.stack(e, level.random);
                if (!s.isEmpty() && dev.worldkeepers.story.StorySystem.count(p, net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString()) < 1) problem(id + ": no " + s.getItem());
            }
        }
    }

    // --- the player ---------------------------------------------------------------------------------------------------

    private void see(Danger.Shape s) {
        if (s.total() == 0 && s.a() == 0) {
            shapes.remove(s.id());
            return;
        }
        long now = level.getGameTime();
        Seen old = shapes.get(s.id());
        if (old == null) starts.addLast(now);
        shapes.put(s.id(), new Seen(s, old == null ? now : old.first, now));
    }

    private boolean inside(Seen seen, Vec3 q, double more) {
        return inside(level, seen, q, more);
    }

    static boolean inside(ServerLevel level, Seen seen, Vec3 q, double more) {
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

    /** Looks at the boss and walks to the best of a hundred places. */
    /** Whom to go for while the boss itself cannot be hurt: the First Draft stands still until the two it came apart into are down. */
    private WkMob helper(WkMob boss) {
        return !boss.isInvulnerable() ? null : level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(def.arena + 10, 20, def.arena + 10), m -> m.fight == null && m.isAlive() && !m.isInvulnerable() && Hooks.mayHurt(p, m)).stream().min(Comparator.comparingDouble(m -> Striker.gap(p, m))).orElse(null);
    }

    private void move(WkMob foe, long now) {
        Vec3 me = p.position(), best = me;
        double least = 1e9;
        List<Seen> known = index == 0 ? shapes.values().stream().filter(s -> now - s.first >= REACTION).toList() : List.of();
        boolean armoured = foe.has("front_armour") && foe.state() != WkMob.State.STUN;
        Vec3 front = Vec3.directionFromRotation(0, foe.yBodyRot);
        for (double r : new double[]{0, 1.5, 3, 5, 7.5, 10, 13}) for (int i = 0; i < (r == 0 ? 1 : 16); i++) {
            Vec3 q = me.add(Math.cos(i * Math.PI / 8) * r, 0, Math.sin(i * Math.PI / 8) * r);
            double gap = Math.hypot(q.x - foe.getX(), q.z - foe.getZ()) - foe.getBbWidth() / 2 - .3, score = r * .15 + Math.max(0, gap - 2) + (gap < .3 ? 3 : 0);
            for (Seen s : known) if (inside(s, q, .7)) score += 60;
            if (armoured && index == 0) score += 2 + 2 * q.subtract(foe.position()).multiply(1, 0, 1).normalize().dot(front);
            if (Math.hypot(q.x - at.getX(), q.z - at.getZ()) > def.arena - 1) score += 40;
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
        p.setXRot((float) -(Mth.atan2(foe.getEyeY() - p.getEyeY(), to.horizontalDistance()) * Mth.RAD_TO_DEG));
        boolean walk = go.length() > .4;
        go = walk ? go.normalize() : Vec3.ZERO;
        float sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        p.zza = (float) (-go.x * sin + go.z * cos);
        p.xxa = (float) (go.x * cos + go.z * sin);
        p.setSprinting(walk && best.distanceTo(me) > 2);
        boolean jump = false;
        for (Seen s : known) if (s.shape.kind() == Danger.WAVE) {
            double ahead = me.subtract(s.shape.at().getFirst()).horizontalDistance() - (now - s.first) * s.shape.b();
            jump |= ahead > 0 && ahead < s.shape.b() * 4;
        }
        p.setJumping(jump);
        p.setShiftKeyDown(p.isPassenger() && now % 20 == 0);
    }

    private void swing(List<WkMob> foes, long now, Round r) {
        if (now < nextSwing) return;
        // Forty blows end a boss here, so in the moment before the pairs come out they would skip that whole phase.
        if (index == 0 && BY_HAND.contains(def.id) && foes.getFirst().phase() == def.phases.size() - 3 && !foes.getFirst().isInvulnerable()) return;
        WkMob near = foes.stream().filter(m -> Striker.gap(p, m) <= REACH && p.hasLineOfSight(m)).findFirst().orElse(null);
        WkMob pest = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(REACH), m -> m.fight == null && m.isAlive() && Hooks.mayHurt(p, m)).stream().findFirst().orElse(null);
        WkMob t = near == null || pest != null && (swings % 2 == 1 || near.isInvulnerable()) ? pest : near;
        double power = 1;
        if (near != null) lastReach = now;
        if (t == null) {
            WkMob other = helper(foes.getFirst());
            t = other == null ? foes.getFirst() : other;
            if (now - lastReach < 20 || p.distanceTo(t) > 28 || !p.hasLineOfSight(t)) return;
            power = .8;
            nextSwing = now + 10;
            r.shots++;
        } else nextSwing = now + SWING;
        swings++;
        float before = t.getHealth();
        t.invulnerableTime = 0;
        boolean ok = t.hurt(level.damageSources().playerAttack(p), (float) ((t.fight == null ? Balance.weapon(Balance.tier(def.act)) : t.def().health / PLAYED) * power));
        if (t.fight == null) return;
        if (ok && t.getHealth() < before) r.hits++;
        else r.wasted++;
    }

    private void hurt(DamageSource source, float taken) {
        Round r = rounds[index];
        r.taken += taken;
        if (!(source.getEntity() instanceof WkMob m) || m.fight == null) {
            r.others += taken;
            if (source.getEntity() == null) strange.merge(source.getMsgId(), 1, Integer::sum);
            return;
        }
        Blow b = blows.get(m);
        // Waves and fire of the last attack go on while the next one winds up.
        if (b != null && b.before != null && m.striker.winding()) b = b.before;
        if (b == null) return;
        Use u = use(b.atk);
        u.hits++;
        long now = level.getGameTime(), start = b.start, first = starts.stream().filter(x -> x >= start).findFirst().orElse(now);
        u.lead = Math.min(u.lead, (int) (now - first));
        if (now - first < FAIR) u.bare++;
        if (!b.atk.kind.equals("shoot") && shapes.values().stream().noneMatch(s -> s.shape.kind() == Danger.WAVE || inside(s, p.position(), 1))) u.off++;
    }

    // --- the report ---------------------------------------------------------------------------------------------------

    static String key(Atk a) {
        String hook = Content.str(a.json, "hook", "");
        return a.kind + (hook.isEmpty() ? "" : ":" + hook.substring(hook.indexOf(':') + 1)) + (a.tell.isEmpty() ? "" : " \"" + a.tell + "\"");
    }

    private Use use(Atk a) {
        return uses.computeIfAbsent(key(a), k -> new Use());
    }

    /** Weapon hits a player of the right tier needs, with armour, weak moments and healing as they were in the quick fight. */
    private double real() {
        double all = drills.stream().mapToDouble(id -> MobDef.of(id).health).sum() / Balance.weapon(Balance.tier(def.act));
        return rounds[0].hits == 0 ? all : all * rounds[0].hits / (PLAYED * drills.size());
    }

    private String fought() {
        Round r = rounds[0];
        double length = real() * 12;
        return String.format("%d ticks, %d hits%s%s. For real about %.0f hits, %.0f s, %.1f lives lost%s", r.ticks, r.hits, r.wasted > 0 ? " (" + r.wasted + " without effect)" : "", r.shots > 0 ? ", " + r.shots + " from afar" : "", real(), length / 20,
                lives(r.taken * length / Math.max(1, r.ticks)), r.others > r.taken * .3 ? ", " + Math.round(r.others * 100 / r.taken) + "% by helpers" : "");
    }

    private String stood() {
        double taken = 0, windups = 0, n = 0;
        for (int i = 1; i < rounds.length; i++) {
            taken += rounds[i].taken;
            windups += rounds[i].windups;
            n += rounds[i].hits;
        }
        return String.format("%.0f attacks, %.0f damage. For real about %.1f lives lost", n, taken, n == 0 ? 0 : lives(taken / n * real() * 12 / (windups / n + 35)));
    }

    private double lives(double damage) {
        return damage * .6 / (20 + 5 * def.act);
    }

    private static void write() {
        List<String> out = new ArrayList<>();
        out.add(ticks + " ticks, " + (System.nanoTime() - began) / 1000000 / Math.max(1, ticks) + " ms each, " + ALL.stream().filter(b -> !b.done).count() + " of " + ALL.size() + " fights still go on");
        String ns = "";
        for (Bout b : ALL.stream().sorted(Comparator.comparing(x -> x.def.ns)).toList()) {
            if (!ns.equals(b.def.ns)) out.add("== " + (ns = b.def.ns));
            if (!b.done) out.add("     (still fighting, tick " + b.rounds[b.index].ticks + " of round " + (b.index + 1) + ")");
            out.add((b.problems.isEmpty() ? "OK   " : "BAD  ") + b.def.id + "  " + b.def.kind + (BY_HAND.contains(b.def.id) ? ", not ended by hits but by the story" : "") + ", meant for " + Math.round(Content.num(b.def.json, "hits", b.def.kind.equals("boss") ? 150 : 45)) + " hits");
            b.problems.forEach(x -> out.add("     PROBLEM   " + x));
            out.add("     dodging   " + b.fought());
            if (DRILLS) out.add("     standing  " + b.stood());
            b.uses.forEach((k, u) -> {
                if (u.bare > 0) out.add("     UNWARNED  " + k + ": " + u.bare + " of " + u.hits + " hits, shortest warning " + u.lead + " ticks");
                if (u.off > u.hits * .5) out.add("     OUTSIDE   " + k + ": " + u.off + " of " + u.hits + " hits were not where the warning was drawn");
            });
            if (!b.strange.isEmpty()) out.add("     no culprit: " + b.strange);
            List<String> idle = b.def.phases.stream().flatMap(x -> x.attacks().stream()).map(Bout::key).distinct().filter(k -> !b.uses.containsKey(k)).toList();
            if (!idle.isEmpty()) out.add("     never used " + idle);
        }
        try {
            Files.write(Path.of(System.getProperty("wk.bosses", "../bosses.txt")), out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
