package dev.worldkeepers.mob;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.MobDef.Atk;
import dev.worldkeepers.mob.WkMob.State;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** What makes a creature a boss: it waits, wakes, has phases and an arena, and ends in a win or starts over. */
final class Fight {
    /** Fights whose bar somebody sees. */
    private static final Set<Fight> SEEN = new HashSet<>();

    private final WkMob mob;
    final ServerBossEvent bar;
    final List<UUID> minions = new ArrayList<>();
    /** The attacks of a partner that fell before. */
    private final List<Atk> inherited = new ArrayList<>();
    private final List<WkMob> fallen = new ArrayList<>();
    private final Map<UUID, Integer> turns = new HashMap<>();
    int phase;
    /** Ticks in which it only roars: at the start and between phases. */
    int calm;
    /** The harder version with its extra attacks, for the late rounds of the Night Shift. */
    boolean encore;
    /** Known since the fight began, also while the world does not list it yet. */
    private @Nullable WkMob mate;
    private boolean awake, heated;
    private int alone;
    private long began;
    /** Hits each player took. */
    private final Map<UUID, Integer> blows = new HashMap<>();
    private int hurtAt;
    private float health, healths;
    /** A miniboss never leaves its room. */
    private @Nullable BoundingBox room;
    private boolean asked;

    Fight(WkMob mob) {
        this.mob = mob;
        bar = new ServerBossEvent(Component.literal(mob.def().name), mob.def().kind.equals("boss") ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        mob.state(State.SLEEP, -1);
        mob.setPersistenceRequired();
    }

    private ServerLevel level() {
        return (ServerLevel) mob.level();
    }

    boolean awake() {
        return awake;
    }

    MobDef.Phase now() {
        List<MobDef.Phase> all = mob.def().phases;
        return all.get(Math.min(phase, all.size() - 1));
    }

    List<Atk> attacks() {
        boolean late = phase > 0 || mob.def().phases.size() == 1 && mob.getHealth() < mob.getMaxHealth() * .5f;
        boolean wild = encore || late && mob.hard() == Difficulty.MERCILESS;
        Atk taste = wild || !hot() ? null : taste();
        if (inherited.isEmpty() && !wild && taste == null) return now().attacks();
        List<Atk> all = new ArrayList<>(now().attacks());
        all.addAll(inherited);
        if (taste != null) all.add(taste);
        if (wild) all.addAll(mob.def().encore);
        return all;
    }

    /** What the second half of a phase adds: a first look at the next one, at the very end what only an encore has. */
    private @Nullable Atk taste() {
        List<MobDef.Phase> all = mob.def().phases;
        boolean last = phase + 1 >= all.size();
        if (last && all.size() > 1 && mob.hard().ordinal() < Difficulty.CRUEL.ordinal()) return null;
        // Tricks of a later phase may need what only that phase sets up.
        return (last ? mob.def().encore : all.get(phase + 1).attacks()).stream().filter(a -> !a.kind.equals("custom") && !a.kind.equals("summon") && now().attacks().stream().noneMatch(o -> o.tell.equals(a.tell))).findFirst().orElse(null);
    }

    /** Somebody was hurt by this boss. */
    void struck(ServerPlayer p) {
        blows.merge(p.getUUID(), 1, Integer::sum);
    }

    /** The colour of this fight right now. */
    private int color() {
        return encore ? 0xC060FF : now().attacks().isEmpty() ? 0xFF6040 : now().attacks().getFirst().color;
    }

    /** Pause between two attacks. Later phases are quicker, but there is always a moment to hit back. */
    int breath() {
        WkMob other = partner();
        if (other != null && other.fight.awake) {
            other.striker.ready();
            return 45;
        }
        return Math.max(18, 30 - phase * 5) + mob.getRandom().nextInt(10);
    }

    /** The room of the dungeon it lives in, or null for one with a round arena. */
    private @Nullable BoundingBox room() {
        if (!asked) {
            asked = true;
            MobData.Place p = mob.den.isEmpty() ? null : MobData.of(level().getServer()).place(mob);
            room = p == null ? null : p.room;
        }
        return room;
    }

    /** In a world that lies there twice: how far east of its home the side is on which it stands now. */
    private int side() {
        int m = mirror();
        if (m == 0 || mob.home == null) return 0;
        double off = mob.getX() - mob.home.getX();
        return Math.abs(off - m) < Math.abs(off) ? m : Math.abs(off + m) < Math.abs(off) ? -m : 0;
    }

    /** The middle of its arena, on its side of the world. */
    Vec3 center() {
        if (mob.home == null) return mob.position();
        Vec3 bed = Vec3.atBottomCenterOf(mob.home);
        return (room() == null ? bed : new Vec3((room.minX() + room.maxX() + 1) / 2.0, bed.y, (room.minZ() + room.maxZ() + 1) / 2.0)).add(side(), 0, 0);
    }

    double arena() {
        return room() == null ? mob.def().arena : Math.min(mob.def().arena, Math.min(room.getXSpan(), room.getZSpan()) / 2.0);
    }

    /** The nearest point inside the arena. */
    Vec3 leash(Vec3 p) {
        Vec3 c = center(), d = p.subtract(c).multiply(1, 0, 1);
        double r = arena();
        return d.length() <= r ? p : new Vec3(c.x, p.y, c.z).add(d.normalize().scale(r));
    }

    private @Nullable WkMob partner() {
        String id = partnerId();
        if (mate != null && mate.isAlive() && !mate.isRemoved()) return mate;
        return id == null ? null : level().getEntitiesOfClass(WkMob.class, mob.getBoundingBox().inflate(arena() * 2 + 8), m -> m != mob && m.isAlive() && m.fight != null && m.contentId().equals(id)).stream().findFirst().orElse(null);
    }

    private @Nullable String partnerId() {
        String id = Content.str(mob.json(), "pair", "");
        if (!id.isEmpty()) return id;
        for (MobDef d : MobDef.ALL.values()) if (Content.str(d.json, "pair", "").equals(mob.contentId())) return d.id;
        return null;
    }

    // --- being hit ----------------------------------------------------------------------------------------------------

    /** Asleep it only wakes up, between phases nothing gets through. */
    boolean open(DamageSource source) {
        if (!awake) {
            if (source.getEntity() instanceof ServerPlayer p && mob.state() == State.SLEEP) wake(p);
            return false;
        }
        return calm <= 0;
    }

    /** No hit can skip a phase. */
    float gate(float amount) {
        List<MobDef.Phase> all = mob.def().phases;
        if (phase + 1 >= all.size()) return amount;
        float floor = (float) all.get(phase + 1).at() * mob.getMaxHealth();
        return Math.max(.01f, Math.min(amount, mob.getHealth() - floor + .01f));
    }

    // --- the course of the fight --------------------------------------------------------------------------------------

    void wake(@Nullable ServerPlayer by) {
        if (awake) return;
        awake = true;
        phase = 0;
        alone = 0;
        ServerLevel level = level();
        began = level.getGameTime();
        blows.clear();
        hurtAt = mob.tickCount;
        mob.setHealth(mob.getMaxHealth());
        mob.state(State.NORMAL, -1);
        mob.act("roar", 14, 20);
        mob.voice("attack", 1.5f);
        mob.aura(encore ? color() : 0);
        var scale = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (scale != null) scale.setBaseValue(encore ? 1.12 : 1);
        Vec3 at = mob.position();
        Fx.shake(level, at, 40, 1.2f, 20);
        Fx.sound(level, at, Sounds.get("sfx.boss_wake"), 1.4f, Mth.clamp(1.3f - mob.getBbHeight() * .1f, .7f, 1.2f));
        if (encore) Fx.sound(level, at, Sounds.get("sfx.encore"), 1.4f, 1);
        if (mob.def().voice.equals("growl") && mob.getBbWidth() > 1.8f) Fx.sound(level, at, Sounds.get("sfx.roar"), 1.5f, 1.2f - Math.min(.6f, mob.getBbWidth() * .1f));
        Danger.wave(level, at, arena(), .7, color());
        bar.setColor(encore ? BossEvent.BossBarColor.PURPLE : mob.def().kind.equals("boss") ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        bar.setName(Component.literal(mob.def().name));
        String title = Content.str(mob.json(), "title", "");
        boolean film = false;
        for (ServerPlayer p : present()) {
            boolean met = Keeper.of(p).sub("met").getBoolean(mob.contentId()), calm = !met && !encore && peaceful(p);
            film |= calm;
            Keeper.of(p).sub("met").putBoolean(mob.contentId(), true);
            Fx.send(p, new Show(calm ? Show.ENTER : Show.NAME, mob.getId(), mob.def().name, encore ? "Harder this time" : title, "", encore ? 0xC060FF : 0xFFC24A, calm ? 64 : 50));
            watch(p, true);
            if (!mob.guest) Hooks.signal(p, "fight:" + mob.contentId());
        }
        calm = film ? 70 : 40;
        speak(Content.str(mob.json(), "start", ""));
        String tip = Content.str(mob.json(), "tip", "");
        if (!tip.isEmpty() && !encore) for (ServerPlayer p : present()) dev.worldkeepers.story.StorySystem.toast(p, "tip", mob.def().name, tip, java.util.List.of());
        audience();
        if (!mob.guest) MobData.of(level.getServer()).down(mob, false);
        WkMob other = partner();
        if (other == null && partnerId() != null) {
            other = MobSystem.spawn(level, partnerId(), mob.blockPosition().offset(2, 0, 2));
            if (other != null) {
                other.home = mob.home;
                other.den = mob.den.replace(mob.contentId(), other.contentId());
            }
            if (other != null && !mob.guest) MobData.of(level.getServer()).claim(other);
        }
        if (other != null) {
            mate = other;
            other.fight.mate = mob;
        }
        if (other != null && !other.fight.awake) {
            other.like(mob);
            other.fight.encore = encore;
            other.fight.wake(by);
            other.striker.pause(100);
        }
    }

    /** Nobody is after this player and nothing has just hurt him, so his camera may go for a walk. */
    private boolean peaceful(ServerPlayer p) {
        if (p.hurtTime > 0 || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 100 || p.isOnFire() || p.isInLava() || p.getHealth() < p.getMaxHealth() * .4f || !p.onGround() && !p.isInWater()) return false;
        return level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(20), m -> m != mob && m.isAlive() && m.getTarget() == p && !(m instanceof WkMob w && w.fight != null)).isEmpty();
    }

    private void speak(String line) {
        if (line.isEmpty()) return;
        mob.say(line);
        Component text = Component.literal(mob.def().name + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(line).withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : present()) p.sendSystemMessage(text);
    }

    private List<ServerPlayer> present() {
        return present(0);
    }

    /** Players in the arena, or in the same place of the mirrored half of the world. */
    private List<ServerPlayer> present(int mirror) {
        // A pair is one fight in two arenas.
        Fight other = mate == null ? null : mate.fight;
        return level().getPlayers(p -> p.isAlive() && !p.isSpectator() && (within(p, mirror) || other != null && other.within(p, mirror)));
    }

    private boolean within(ServerPlayer p, int mirror) {
        if (room() != null) {
            BlockPos at = p.blockPosition().west(side());
            return room.isInside(at) || mirror != 0 && (room.isInside(at.east(mirror)) || room.isInside(at.west(mirror)));
        }
        return Math.min(flat(p, 0), Math.min(flat(p, mirror), flat(p, -mirror))) < arena() + 8 && Math.abs(p.getY() - center().y) < 24;
    }

    private double flat(ServerPlayer p, int off) {
        return Math.hypot(p.getX() + off - center().x, p.getZ() - center().z);
    }

    private int mirror() {
        return Math.max(0, WorldSystem.mirror(Worldkeepers.ns(level())));
    }

    private void watch(ServerPlayer p, boolean on) {
        if (on == bar.getPlayers().contains(p)) return;
        if (on) {
            bar.addPlayer(p);
            SEEN.add(this);
        } else bar.removePlayer(p);
        String music = Content.str(mob.json(), "music", "boss");
        Fx.music(p, on ? Sounds.get("music." + music.substring(music.indexOf(':') + 1)) : null);
    }

    /** Takes bar and music from whoever left. The boss cannot do it: far from every player it does not tick, and unloading does not tell it. */
    static void sweep() {
        SEEN.removeIf(f -> {
            if (f.mob.isRemoved()) f.close();
            else {
                List<ServerPlayer> here = f.present(f.mirror());
                for (ServerPlayer p : List.copyOf(f.bar.getPlayers())) if (!here.contains(p)) f.watch(p, false);
            }
            return f.bar.getPlayers().isEmpty();
        });
    }

    /** Bar, music and strength follow the players who are here now. */
    private void audience() {
        List<ServerPlayer> here = present(mirror());
        for (ServerPlayer p : List.copyOf(bar.getPlayers())) if (!here.contains(p)) watch(p, false);
        int fighters = 0;
        for (ServerPlayer p : here) {
            watch(p, true);
            if (p.isCreative()) continue;
            fighters++;
            mob.took.add(p.getUUID());
        }
        mob.group = 1 + .6 * (Math.max(1, fighters) - 1);
    }

    /** True while it does nothing else. */
    boolean tick() {
        ServerLevel level = level();
        if (mob.home == null) mob.home = mob.blockPosition();
        int beat = mob.tickCount + mob.getId();
        if (!awake) {
            if (beat % 10 != 0) return true;
            if (mob.state() != State.SLEEP) mob.state(State.SLEEP, -1);
            Vec3 bed = Vec3.atBottomCenterOf(mob.home);
            if (mob.position().distanceToSqr(bed) > 9) mob.teleportTo(bed.x, bed.y, bed.z);
            double r = Math.min(arena(), 13);
            for (ServerPlayer p : present(room() == null ? 0 : mirror())) if (!p.isCreative() && (room != null || p.position().distanceTo(mob.position()) - mob.getBbWidth() / 2 < r && mob.hasLineOfSight(p))) {
                wake(p);
                break;
            }
            return true;
        }
        bar.setProgress(Mth.clamp(mob.getHealth() / mob.getMaxHealth(), 0, 1));
        if (beat % 10 == 0) {
            edge(level);
            audience();
            clear(level);
            if (hot() != heated && (heated = !heated)) {
                mob.voice("attack", 1.5f);
                Fx.shake(level, mob.position(), 20, .7f, 8);
                Fx.sphere(level, WkMob.dust(color(), 1.6f), mob.position().add(0, mob.getBbHeight() / 2, 0), mob.getBbWidth() * .8 + .4, 40);
            }
            alone = present(mirror()).isEmpty() ? alone + 10 : 0;
            if (alone > 100) {
                reset();
                return true;
            }
            if (mob.position().subtract(center()).horizontalDistance() > arena() + 6 || mob.getY() < center().y - 12) mob.striker.poofTo(center());
        }
        List<MobDef.Phase> all = mob.def().phases;
        if (phase + 1 < all.size() && mob.getHealth() <= all.get(phase + 1).at() * mob.getMaxHealth() + .02f) turn(level);
        if (calm > 0) {
            calm--;
            if (mob.getTarget() != null) mob.face(mob.getTarget().position(), 6);
            return true;
        }
        if (mob.striker.now() == null && (!mob.mind.valid(mob.getTarget()) || beat % 40 == 0)) pick();
        return false;
    }

    /** Nobody has hurt anybody for 45 seconds: something hangs. It goes back to its place and starts anew, with the health it has. */
    void unstick() {
        List<ServerPlayer> here = present(mirror()).stream().filter(p -> !p.isCreative()).toList();
        float mine = mob.getHealth(), theirs = (float) here.stream().mapToDouble(p -> p.getHealth() + p.getAbsorptionAmount()).sum();
        // Whoever sits or cannot be hurt is part of a scene, and a riddle may take its time.
        if (WkMob.RIDDLES.stream().anyMatch(r -> r.test(mob)) || mine < health || theirs < healths || here.isEmpty() || mob.state() == State.SIT || mob.isInvulnerable() || mob.tickCount < hurtAt) hurtAt = mob.tickCount;
        health = mine;
        healths = theirs;
        if (mob.tickCount - hurtAt < 900) return;
        hurtAt = mob.tickCount;
        ServerPlayer p = here.getFirst();
        Worldkeepers.LOG.warn("STUCK {} phase {} {} attack {} calm {} target {} at {} on {}, home {}, player at {} on {}, sees {}, mate {}", mob.contentId(), phase, mob.state(), mob.striker.now() == null ? "none" : mob.striker.now().kind, calm, mob.getTarget() == null ? "none" : mob.getTarget() == p ? "player" : "other", mob.position(), mob.getBlockStateOn().getBlock(), center(), p.position(), p.getBlockStateOn().getBlock(), mob.hasLineOfSight(p), mate != null && mate.isAlive());
        mob.striker.cancel();
        mob.state(State.NORMAL, -1);
        calm = 0;
        mob.setTarget(null);
        mob.striker.poofTo(center());
    }

    /** A few sparks where the arena ends, for those who are close to it. */
    private void edge(ServerLevel level) {
        if (room() != null) return;
        double r = arena();
        Vec3 c = center();
        for (ServerPlayer p : bar.getPlayers()) {
            Vec3 d = p.position().subtract(c).multiply(1, 0, 1);
            if (d.length() < r - 5 || d.length() > r + 5) continue;
            double a = Math.atan2(d.z, d.x);
            for (int i = -5; i <= 5; i++) level.sendParticles(p, WkMob.dust(color(), 1.3f), false, c.x + Math.cos(a + i * .8 / r) * r, p.getY() + .3 + mob.getRandom().nextDouble(), c.z + Math.sin(a + i * .8 / r) * r, 1, 0, .1, 0, 0);
        }
    }

    private void turn(ServerLevel level) {
        phase++;
        int color = color();
        mob.aura(color);
        Danger.wave(level, mob.position(), Math.min(arena(), 18), .8, color);
        mob.striker.clearLingers();
        for (ServerPlayer p : bar.getPlayers()) Fx.send(p, new Show(Show.PHASE, mob.getId(), "", "", "", color, 14));
        Fx.sphere(level, ParticleTypes.FLASH, mob.position().add(0, mob.getBbHeight() * .5, 0), .2, 1);
        Fx.sphere(level, WkMob.dust(color, 2), mob.position().add(0, mob.getBbHeight() * .5, 0), mob.getBbWidth() + .8, 60);
        mob.striker.cancel();
        mob.striker.pause(20);
        calm = 45;
        mob.act("roar", 12, 26);
        mob.voice("attack", 1.5f);
        speak(now().say());
        Fx.shake(level, mob.position(), 36, 1.4f, 16);
        Fx.sound(level, mob.position(), Sounds.get("sfx.boss_phase"), 1.4f, 1);
        Fx.sphere(level, ParticleTypes.POOF, mob.position().add(0, mob.getBbHeight() / 2, 0), mob.getBbWidth() * .8, 40);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(3), mob::mayHit)) WkMob.shove(e, e.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(1.1).add(0, .4, 0), true);
    }

    boolean mateBusy() {
        return mate != null && mate.isAlive() && !mate.isRemoved() && mate.striker.now() != null;
    }

    /** The second half of a phase. */
    boolean hot() {
        List<MobDef.Phase> all = mob.def().phases;
        double to = phase + 1 < all.size() ? all.get(phase + 1).at() : 0, from = phase == 0 ? 1 : all.get(phase).at();
        return mob.getHealth() / mob.getMaxHealth() < (from + to) / 2;
    }

    /** Everybody gets a turn: whoever was left alone longest is next. */
    private void pick() {
        LivingEntity best = null;
        int when = Integer.MAX_VALUE;
        for (ServerPlayer p : present()) {
            int t = turns.getOrDefault(p.getUUID(), 0);
            if (mob.mind.valid(p) && mob.canAttack(p) && t < when) {
                best = p;
                when = t;
            }
        }
        if (best == null && mob.mind.valid(mob.getTarget())) return;
        if (best != null) turns.put(best.getUUID(), mob.tickCount + 1);
        mob.setTarget(best);
    }

    /** Everybody left or died: it heals, goes back and waits again. */
    void reset() {
        ServerLevel level = level();
        List<WkMob> gone = List.copyOf(fallen);
        close();
        mob.striker.cancel();
        mob.striker.clearLingers();
        mob.setTarget(null);
        mob.took.clear();
        awake = encore = false;
        mob.aura(0);
        phase = calm = alone = 0;
        turns.clear();
        inherited.clear();
        fallen.clear();
        mob.setHealth(mob.getMaxHealth());
        mob.state(State.SLEEP, -1);
        mob.striker.poofTo(center());
        gone.forEach(m -> MobData.of(level.getServer()).down(m, false));
    }

    boolean fights(ServerPlayer p) {
        return awake && mob.isAlive() && within(p, mirror());
    }

    /** True while a boss fights where this player is. */
    static boolean near(ServerPlayer p) {
        return !p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(64, 32, 64), m -> m.fight != null && m.fight.fights(p)).isEmpty();
    }

    /** What came along from the open country runs away. A boss brings its own helpers, and its numbers are made for those. */
    private void clear(ServerLevel level) {
        if (room() != null) return;
        double r = arena() + 8;
        for (WkMob m : level.getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(center(), center()).inflate(r, 24, r), m -> m.natural && !m.minion && m.isAlive() && m.def().mood.equals("hostile"))) {
            level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY(.5), m.getZ(), 12, .3, .4, .3, .03);
            m.discard();
        }
    }

    void close() {
        for (ServerPlayer p : List.copyOf(bar.getPlayers())) watch(p, false);
        if (mob.level() instanceof ServerLevel level) for (UUID u : minions) if (level.getEntity(u) instanceof WkMob m && m.isAlive()) m.sit(20);
        minions.clear();
    }

    // --- the end ------------------------------------------------------------------------------------------------------

    void died() {
        if (awake) over();
        else close();
    }

    private void over() {
        ServerLevel level = level();
        WkMob other = partner();
        MobData data = MobData.of(level.getServer());
        if (other != null && other.fight.awake) {
            other.took.addAll(mob.took);
            other.fight.fallen.addAll(fallen);
            other.fight.fallen.add(mob);
            other.fight.inherited.addAll(now().attacks());
            other.heal(other.getMaxHealth() * .15f);
            other.fight.calm = 40;
            other.act("roar", 12, 26);
            Fx.popup(level, other.getEyePosition(), "!!!", 0xFF5040, 2);
            other.fight.blows.putAll(blows);
            if (!mob.guest) data.down(mob, true);
            close();
            awake = false;
            return;
        }
        speak(Content.str(mob.json(), "end", ""));
        List<ServerPlayer> here = present(mirror());
        fallen.add(mob);
        List<String> beaten = fallen.stream().map(WkMob::contentId).toList();
        Set<UUID> took = new LinkedHashSet<>(mob.took);
        here.stream().filter(p -> !p.isCreative()).forEach(p -> took.add(p.getUUID()));
        close();
        awake = false;
        int time = (int) (level.getGameTime() - began);
        Map<UUID, Integer> best = new HashMap<>();
        if (!mob.guest) for (ServerPlayer p : here) if (!p.isCreative()) {
            var times = Keeper.of(p).sub("times");
            int old = times.getInt(mob.contentId());
            best.put(p.getUUID(), old);
            if (old == 0 || time < old) times.putInt(mob.contentId(), time);
        }
        if (!mob.guest) {
            fallen.forEach(data::beaten);
            Bosses.Boss plan = Bosses.by(mob.contentId());
            BlockPos lived = fallen.stream().filter(m -> plan != null && m.contentId().equals(plan.mobs().getFirst()) && data.place(m) != null).findFirst().map(m -> data.place(m).at.pos()).orElse(BlockPos.containing(center()));
            if (plan != null) Facts.set(level.getServer(), Bosses.fact(plan.place()), "yes");
            for (UUID u : took) {
                MobSystem.reward(level.getServer(), u, beaten);
                if (plan != null) Bosses.WON.forEach(w -> w.won(level.getServer(), u, plan.place(), lived));
            }
        }
        Vec3 mid = mob.position().add(0, mob.getBbHeight() * .5, 0);
        for (ServerPlayer p : here) {
            int hits = blows.getOrDefault(p.getUUID(), 0);
            int old = best.getOrDefault(p.getUUID(), 0);
            String mark = old == 0 ? "" : time < old ? "  ·  your best" : "  ·  best " + clock(old);
            Fx.send(p, new Show(Show.WIN, mob.getId(), "BEATEN", mob.def().name, clock(time) + "  ·  " + (hits == 0 ? "not a scratch" : hits == 1 ? "hit once" : "hit " + hits + " times") + mark, encore ? 0xC060FF : 0xFFC24A, 90));
            Fx.send(p, new dev.worldkeepers.combat.CombatNet.Stop(150));
        }
        if (here.size() == level.getServer().getPlayerList().getPlayerCount() && here.stream().anyMatch(p -> net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, Show.TYPE))) Show.slow(level.getServer());
        Fx.sound(level, mob.position(), Sounds.get("sfx.boss_down"), 2, 1);
        Fx.sound(level, mob.position(), Sounds.get("sfx.victory"), 1.6f, 1);
        Fx.sphere(level, ParticleTypes.FIREWORK, mid, 2.5, 60);
        Fx.sphere(level, ParticleTypes.END_ROD, mid, mob.getBbWidth() * .6 + .5, 40);
        Danger.wave(level, mob.position(), Math.min(arena(), 22), .9, encore ? 0xC060FF : 0xFFC24A);
        if (!mob.guest) fountain(level, mid, beaten);
        encore = false;
        inherited.clear();
        fallen.clear();
        mob.took.clear();
    }

    private static String clock(int ticks) {
        return ticks / 1200 + ":" + String.format("%02d", ticks / 20 % 60);
    }

    /** What was won flies up once more for everybody to see. The real things are already in the pockets, these vanish. */
    private void fountain(ServerLevel level, Vec3 at, List<String> beaten) {
        List<net.minecraft.world.item.ItemStack> all = MobSystem.drops(beaten, level.random, 4);
        if (all.isEmpty()) return;
        for (int i = 0; i < 22; i++) {
            int n = i;
            dev.worldkeepers.core.Sched.in(4 + i, () -> {
                double a = n * 2.4;
                var e = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y, at.z, all.get(n % all.size()).copyWithCount(1), Math.cos(a) * .22, .45 + level.random.nextDouble() * .2, Math.sin(a) * .22);
                e.setNeverPickUp();
                // Only for looking at: whoever sweeps up loot leaves it out.
                e.addTag("wk_show");
                e.setGlowingTag(true);
                level.addFreshEntity(e);
                if (n % 4 == 0) Fx.sound(level, at, Sounds.get("sfx.coin"), .8f, .8f + n * .03f);
                dev.worldkeepers.core.Sched.in(44, e::discard);
            });
        }
    }

    /** From the start, wherever it stands. */
    void rematch(ServerPlayer by) {
        if (awake) return;
        mob.setHealth(mob.getMaxHealth());
        mob.state(State.SLEEP, -1);
        wake(by);
    }
}
