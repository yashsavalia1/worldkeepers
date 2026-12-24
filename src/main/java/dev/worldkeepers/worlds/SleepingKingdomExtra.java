package dev.worldkeepers.worlds;

import static dev.worldkeepers.worlds.SleepingKingdom.*;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.Spread;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * The bosses of the Dream Kingdom. The Ghost Crowd and the Sleepless King are somebody else in the dream for a few seconds: a second creature stands there
 * at the same spot, and every blow it takes goes on to the real one. The Giant Pike and the Clock Keeper follow to the side where everybody is.
 */
final class SleepingKingdomExtra {
    /** How long the ghosts keep their arms linked, and how long the king sleeps. */
    static final int LINKED = 160, ASLEEP = 100;
    private static final Set<String> FOLLOW = Set.of("commodores_pike", "knocker_up"), SPLIT = Set.of("long_queue", "osbert"), TWINS = Set.of("crowd_apart", "king_asleep");

    private record Nap(WkMob boss, WkMob twin, long until) {}

    private static final Map<UUID, Nap> NAPS = new HashMap<>();
    /** Ticks a boss has been alone on its side, and a player in the dream while nobody sleeps there. */
    private static final Map<UUID, Integer> ALONE = new HashMap<>(), WAITING = new HashMap<>();
    private static final Map<UUID, Vec3> CIRCLE = new HashMap<>();
    private static boolean passing;

    private SleepingKingdomExtra() {}

    static void init() {
        WkMob.RIDDLES.add(m -> shield(m) != null);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (passing || !(e instanceof WkMob mob) || !(source.getEntity() instanceof ServerPlayer p) || shield(mob) == null) return true;
            if (mob.tickCount % 3 == 0) Fx.popup((ServerLevel) mob.level(), mob.getEyePosition(), shield(mob), 0xFFFFFF, .9f);
            if (mob.tickCount % 20 < 4) tell(p, named(mob, "osbert") ? "Nothing hurts him while he is awake. When he yawns, step into the dream." : "Nothing hurts them now. Step into the dream: there they stand apart.");
            return false;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            if (!(e instanceof WkMob twin) || !twin(twin)) return;
            Nap n = NAPS.values().stream().filter(x -> x.twin == twin).findFirst().orElse(null);
            float whole = (float) (taken * twin.whole() / twin.getMaxHealth());
            twin.setHealth(twin.getMaxHealth());
            if (n == null || !n.boss.isAlive()) return;
            passing = true;
            n.boss.invulnerableTime = 0;
            n.boss.hurt(source, whole);
            passing = false;
        });
        // A game that ended in the middle of it leaves nobody behind.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof WkMob mob && twin(mob)) Sched.in(1, () -> {
                if (NAPS.values().stream().noneMatch(n -> n.twin == mob)) mob.discard();
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            NAPS.values().removeIf(n -> {
                if (n.boss.isAlive() && n.twin.isAlive() && n.twin.level().getGameTime() < n.until) return false;
                n.twin.discard();
                return true;
            });
            ServerLevel level = server.getTickCount() % 10 == 0 ? Worldkeepers.level(server, NS) : null;
            if (level != null) sides(level);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> NAPS.values().forEach(n -> n.twin.discard()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            for (Map<?, ?> m : List.of(NAPS, ALONE, WAITING, CIRCLE)) m.clear();
        });
        attacks();
    }

    private static boolean twin(WkMob m) {
        return m.contentId().startsWith(NS + ":") && TWINS.contains(m.contentId().substring(NS.length() + 1));
    }

    static boolean napping(WkMob boss) {
        return NAPS.containsKey(boss.getUUID());
    }

    /** The word over a blow that does nothing, or null when the blow counts. */
    private static String shield(WkMob m) {
        return named(m, "osbert") ? "WIDE AWAKE" : named(m, "long_queue") && napping(m) ? "ARMS LINKED" : null;
    }

    /** Two seconds of the players' time on the wrong side, twice a second. */
    private static void sides(ServerLevel level) {
        Set<WkMob> bosses = new HashSet<>();
        for (ServerPlayer p : level.players()) for (int off : new int[]{0, dream(p) ? -m() : m()}) for (WkMob b : mobs(level, p.position().add(off, 0, 0), 40)) {
            String id = b.contentId().substring(b.contentId().indexOf(':') + 1);
            if ((FOLLOW.contains(id) || SPLIT.contains(id)) && b.contentId().startsWith(NS + ":") && !b.resting()) bosses.add(b);
        }
        Set<UUID> waiting = new HashSet<>();
        for (WkMob b : bosses) {
            List<ServerPlayer> here = level.getPlayers(p -> p.isAlive() && !p.isSpectator() && together(level, b, p));
            keepLoaded(level, b.blockPosition());
            if (SPLIT.contains(b.contentId().substring(NS.length() + 1))) {
                // In the dream there is only something to do while they sleep there. Then the dream is over for everybody.
                if (!napping(b)) for (ServerPlayer p : here) if (dream(p)) {
                    waiting.add(p.getUUID());
                    if (WAITING.merge(p.getUUID(), 10, Integer::sum) < 50) continue;
                    WAITING.remove(p.getUUID());
                    cross(p, true);
                    tell(p, named(b, "osbert") ? "He shakes you awake. Wait for his next yawn." : "The ghosts shake you awake. Wait until they link arms.");
                }
            } else if (here.isEmpty() || here.stream().anyMatch(p -> dream(p) == dream(b))) ALONE.remove(b.getUUID());
            else if (ALONE.merge(b.getUUID(), 10, Integer::sum) >= 30) {
                ALONE.remove(b.getUUID());
                Vec3 at = b.position().add(dream(b) ? -m() : m(), 0, 0);
                level.sendParticles(ParticleTypes.CLOUD, b.getX(), b.getY() + 1, b.getZ(), 40, 1.5, 1, 1.5, .02);
                b.teleportTo(at.x, at.y, at.z);
                level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1, at.z, 40, 1.5, 1, 1.5, .02);
                Fx.popup(level, b.getEyePosition(), "!", 0xFFFFFF, 1.6f);
            }
        }
        WAITING.keySet().retainAll(waiting);
    }

    /** In the same room, whichever side. In the castle: close by. */
    private static boolean together(ServerLevel level, WkMob b, ServerPlayer p) {
        BlockPos boss = awake(b.blockPosition()), me = awake(p.blockPosition());
        Spread.Spot s = Dungeons.at(level, boss);
        if (s != null) for (Spread.Room r : s.rooms()) if (r.box().isInside(boss)) return r.box().isInside(me);
        return me.closerThan(boss, 30);
    }

    /** From now on, for so many ticks, this boss is somebody else in the dream. */
    static void nap(WkMob boss, String twin, int ticks, String word) {
        ServerLevel level = (ServerLevel) boss.level();
        if (dream(boss)) boss.teleportTo(boss.getX() - m(), boss.getY(), boss.getZ());
        BlockPos there = other(boss.blockPosition());
        keepLoaded(level, there);
        keepLoaded(level, boss.blockPosition());
        level.getChunkAt(there);
        WkMob t = MobSystem.spawn(level, NS + ":" + twin, there);
        if (t == null) return;
        t.moveTo(boss.getX() + m(), boss.getY(), boss.getZ(), boss.getYRot(), 0);
        t.yBodyRot = t.yHeadRot = boss.getYRot();
        NAPS.put(boss.getUUID(), new Nap(boss, t, level.getGameTime() + ticks));
        WAITING.clear();
        Fx.popup(level, t.getEyePosition().add(0, .8, 0), word, BUTTER, 1.8f);
        Fx.ring(level, ParticleTypes.END_ROD, t.position().add(0, .2, 0), 2.5, 30);
    }

    private static void attacks() {
        attack("link", (mob, target, json, tick) -> {
            if (tick == 0) {
                nap(mob, "crowd_apart", LINKED, "HIT THEM NOW");
                for (ServerPlayer p : players(mob, 40)) tell(p, "They link arms. Step into the dream!");
            }
            if (tick % 10 == 0) Fx.ring((ServerLevel) mob.level(), ParticleTypes.WAX_OFF, mob.position().add(0, 1, 0), 4, 24);
            return tick >= LINKED || !napping(mob);
        });
        attack("big_yawn", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                nap(mob, "king_asleep", ASLEEP, "HIT HIM NOW");
                Danger.wave(level, mob.position(), 16, .8, 0xB7A3CF);
                Fx.sound(level, mob.position(), SoundEvents.ENDER_DRAGON_GROWL, .7f, .6f);
                for (ServerPlayer p : players(mob, 16)) {
                    tell(p, "He yawns. Step into the dream!");
                    if (Sets.wears(p, NS, 1)) continue;
                    mob.strike(p, Content.num(json, "power", .5));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
                    Fx.popup(level, p.getEyePosition(), "zzz", DUSK, 1.4f);
                }
            }
            return tick >= ASLEEP || !napping(mob);
        });
        attack("rings", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick % 26 == 0 && tick < 60) {
                Danger.wave(level, mob.position(), 17, .55, 0xFFE2A0);
                Fx.sound(level, mob.position(), SoundEvents.BELL_BLOCK, 3, .6f + tick * .008f);
            }
            for (int i = 0; i < 3; i++) {
                double r = (tick - i * 26) * .55;
                if (r < .5 || r > 17) continue;
                if (tick % 2 == 0) Fx.ring(level, ParticleTypes.END_ROD, mob.position().add(0, .3, 0), r, (int) (r * 5) + 6);
                for (ServerPlayer p : players(mob, 20)) {
                    if (Math.abs(p.position().subtract(mob.position()).horizontalDistance() - r) > .6 || p.getY() - mob.getY() > .6 || !mob.strike(p, Content.num(json, "power", .6))) continue;
                    Fx.popup(level, p.getEyePosition(), "JUMP!", 0xFFE2A0, 1.5f);
                }
            }
            if (tick < 84) return false;
            // Out of breath: now it is the players' turn.
            mob.stagger(60);
            return true;
        });
        attack("shuffle", (mob, target, json, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                CIRCLE.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 9, 66, 0xC9C6CC);
            }
            Vec3 mid = CIRCLE.getOrDefault(mob.getUUID(), mob.position());
            double r = 9 - Math.max(0, tick - 16) * .16;
            if (tick % 2 == 0) Fx.ring(level, ParticleTypes.CLOUD, mid.add(0, .5, 0), r, (int) (r * 6) + 4);
            if (tick % 10 == 0) Fx.sound(level, mid, SoundEvents.WOOD_STEP, 2, .6f);
            for (ServerPlayer p : players(mob, 40)) {
                Vec3 d = p.position().subtract(mid);
                if (tick < 16 || Math.abs(d.horizontalDistance() - r) > .7 || Math.abs(d.y) > .8 || !mob.strike(p, .7)) continue;
                Fx.launch(p, d.multiply(-.12, 0, -.12).add(0, .25, 0));
                Fx.popup(level, p.getEyePosition(), "JUMP OUT!", 0xC9C6CC, 1);
            }
            if (tick < 66) return false;
            CIRCLE.remove(mob.getUUID());
            return true;
        });
    }
}
