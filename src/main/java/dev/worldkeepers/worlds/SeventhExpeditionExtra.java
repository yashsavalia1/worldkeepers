package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.Helper;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.gear.GearSystem;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.travel.Waystations;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.Spread.Spot;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.worlds.SeventhExpedition.*;

/** The cannons before the Rope Fort, and what one carries in the bag: Shield Banner, War Dog Horn, Powder Keg. And the loads that swing over the wall of the Crane Yard. */
public final class SeventhExpeditionExtra {
    private static final String ROPE = NS + "/rope_fort", CRANE = NS + "/crane_yard", BALL = "se_ball", LOAD = "se_load";
    /** Ticks: the banner covers so long, then it rests as long. */
    public static final int COVER = 400, REST = 400;
    public static final int DOGS = 1200;
    static final double BESIDE = 5;

    /** Who holds the banner up, and until when. */
    private static final Map<UUID, Long> BANNER = new HashMap<>();
    private static final Map<UUID, Long> BOUNCED = new HashMap<>();

    private SeventhExpeditionExtra() {}

    static void clear() {
        for (Map<?, ?> m : List.of(BANNER, BOUNCED, LOADS, RODE, BOARDED, NEXT)) m.clear();
        LIVE.clear();
    }

    static void init() {
        Hooks.use(P + "shield_banner", (p, l, pos, stack) -> banner(p, stack));
        Hooks.use(P + "horn", (p, l, pos, stack) -> horn(p, stack));
        Hooks.use(P + "keg", (p, l, pos, stack) -> keg(p, l, pos, stack));
        Hooks.onSignal((p, id, n) -> {
            if (id.equals("opened:" + CRANE)) blast(p);
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (!(e instanceof ServerPlayer p) || BANNER.isEmpty() || !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.IS_EXPLOSION) || !covered(p)) return true;
            bounce(p);
            return false;
        });
        ServerTickEvents.END_SERVER_TICK.register(SeventhExpeditionExtra::tick);
        // Balls and loads that come back from disk belong to nothing.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if ((e.getTags().contains(LOAD) || e.getTags().contains(BALL)) && !LIVE.contains(e.getUUID())) Sched.in(1, e::discard);
        });
    }

    private static final Set<UUID> LIVE = new HashSet<>();

    private static void tick(MinecraftServer s) {
        if (!BANNER.isEmpty()) banners(s);
        ServerLevel l = Worldkeepers.level(s, NS);
        if (l == null) return;
        if (l.players().isEmpty()) {
            LOADS.clear();
            return;
        }
        loads(l);
        if (l.getGameTime() % 10 == 0) for (Spot spot : spots(l, ROPE, 60)) cannons(l, spot);
    }

    private static Collection<Spot> spots(ServerLevel l, String place, int near) {
        Set<Spot> out = new LinkedHashSet<>();
        for (ServerPlayer p : l.players()) for (Spot spot : Spread.around(l, p.blockPosition(), near)) if (spot.place().equals(place)) out.add(spot);
        return out;
    }

    private static BlockPos mark(Spot s, String key) {
        for (Spread.Mark m : s.marks()) if (m.key().equals(key)) return m.at();
        return null;
    }

    // --- the Shield Banner --------------------------------------------------------------------------------------------

    private static boolean banner(ServerPlayer p, ItemStack stack) {
        if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
        p.getCooldowns().addCooldown(stack.getItem(), COVER + REST);
        BANNER.put(p.getUUID(), (long) p.server.getTickCount() + COVER);
        Fx.popup(p.serverLevel(), p.getEyePosition().add(0, 1, 0), "UNDER THE BANNER!", 0xE9E4D4, 1.6f);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.horn"), 1, 1.3f);
        return true;
    }

    private static void banners(MinecraftServer s) {
        int now = s.getTickCount();
        for (UUID who : List.copyOf(BANNER.keySet())) {
            ServerPlayer p = s.getPlayerList().getPlayer(who);
            long left = BANNER.get(who) - now;
            if (p == null || !p.isAlive() || left <= 0) {
                BANNER.remove(who);
                if (p != null) say(p, "The banner rests for 20 seconds.");
                continue;
            }
            if (now % 5 != 0) continue;
            ServerLevel l = p.serverLevel();
            for (int i = 0; i < 20; i++) {
                double a = Math.PI * 2 * i / 20 + now * .02;
                l.sendParticles(ParticleTypes.END_ROD, p.getX() + Math.cos(a) * BESIDE, p.getY() + .3, p.getZ() + Math.sin(a) * BESIDE, 1, 0, .05, 0, 0);
            }
            if (left % 20 < 5) for (ServerPlayer o : l.players()) if (o.distanceTo(p) <= BESIDE) say(o, "Under the banner: " + (left / 20 + 1));
        }
    }

    /** Whether a banner covers this player now, their own or that of somebody beside them. */
    public static boolean covered(ServerPlayer p) {
        int now = p.server.getTickCount();
        for (Map.Entry<UUID, Long> e : BANNER.entrySet()) {
            ServerPlayer o = p.server.getPlayerList().getPlayer(e.getKey());
            if (e.getValue() > now && o != null && o.level() == p.level() && o.distanceTo(p) <= BESIDE) return true;
        }
        return false;
    }

    private static void bounce(ServerPlayer p) {
        long now = p.level().getGameTime();
        if (now - BOUNCED.getOrDefault(p.getUUID(), -99L) < 5) return;
        BOUNCED.put(p.getUUID(), now);
        Fx.sound(p.level(), p.position(), SoundEvents.SHIELD_BLOCK, 1, .9f);
        Fx.popup(p.serverLevel(), p.getEyePosition().add(0, .8, 0), "BOING", 0xE9E4D4);
    }

    // --- the War Dog Horn ---------------------------------------------------------------------------------------------

    private static boolean horn(ServerPlayer p, ItemStack stack) {
        if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
        p.getCooldowns().addCooldown(stack.getItem(), DOGS + 600);
        ServerLevel l = p.serverLevel();
        Fx.sound(l, p.position(), Sounds.get("sfx.horn"), 2, 1.1f);
        dogs(p);
        return true;
    }

    /** Two, or three for whoever has helped Pike. */
    public static List<Helper> dogs(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        List<Helper> out = new ArrayList<>();
        int n = Keeper.of(p).flag(P + "three_dogs") ? 3 : 2;
        double strong = Balance.weapon(Balance.step(NS));
        for (int i = 0; i < n; i++) {
            Vec3 side = Vec3.directionFromRotation(0, p.getYRot() + 120 + 60 * i).scale(1.8);
            Vec3 at = l.noCollision(new AABB(p.position().add(side), p.position().add(side)).inflate(.4, 0, .4).expandTowards(0, .9, 0)) ? p.position().add(side) : p.position();
            Helper h = new Helper(p, at);
            h.look("mob:" + P + "tryhound");
            h.life = DOGS;
            h.power = (float) (strong * .5);
            h.every = 16;
            h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(1000, strong * 8));
            h.setHealth(h.getMaxHealth());
            l.addFreshEntity(h);
            l.sendParticles(ParticleTypes.POOF, at.x, at.y + .5, at.z, 10, .3, .3, .3, .03);
            out.add(h);
        }
        Fx.popup(l, p.getEyePosition().add(0, 1, 0), "GOOD DOGS!", ORANGE, 1.4f);
        return out;
    }

    // --- the Powder Keg -----------------------------------------------------------------------------------------------

    /** Three seconds, then the gate is open. The keg is a key like every other: it stays, and opens every Crane Yard. */
    private static boolean keg(ServerPlayer p, ServerLevel l, BlockPos pos, ItemStack stack) {
        // The painted gate is one room before the door itself.
        Spot s = Spread.around(l, p.blockPosition(), 16).stream().filter(o -> o.place().equals(CRANE) && o.door() != null && o.door().closerThan(p.blockPosition(), 34) && Dungeons.closed(l, o)).findFirst().orElse(null);
        if (s == null) {
            say(p, "Put it in front of the cracked gate of the Crane Yard.");
            return true;
        }
        if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
        p.getCooldowns().addCooldown(stack.getItem(), 80);
        BlockPos at = s.door().relative(s.out().getOpposite()).below();
        while (!l.getBlockState(at).canBeReplaced() && at.getY() < s.door().getY() + 2) at = at.above();
        BlockPos keg = at;
        if (l.getBlockState(keg).isAir()) l.setBlock(keg, Blocks.BARREL.defaultBlockState(), 3);
        Sched.repeat(3, 20, i -> {
            Fx.popup(l, Vec3.atCenterOf(keg).add(0, 1.2, 0), String.valueOf(3 - i), RED, 2);
            Fx.sound(l, Vec3.atCenterOf(keg), SoundEvents.TNT_PRIMED, 1, 1);
            l.sendParticles(ParticleTypes.FLAME, keg.getX() + .5, keg.getY() + 1.1, keg.getZ() + .5, 12, .1, .2, .1, .02);
        });
        Sched.undo(62, () -> {
            if (l.getBlockState(keg).is(Blocks.BARREL)) l.removeBlock(keg, false);
            Dungeons.open(p, l, s.door());
        });
        return true;
    }

    private static void blast(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        for (Spot s : Spread.around(l, p.blockPosition(), 24)) if (s.place().equals(CRANE) && s.door() != null) {
            Vec3 at = s.door().getCenter();
            l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 2, .5, .5, .5, 0);
            l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 40, 1.4, 1.2, 1.4, .05);
            Fx.sound(l, at, SoundEvents.GENERIC_EXPLODE.value(), 3, .7f);
            Fx.shake(l, at, 40, 1.6f, 16);
            Fx.popup(l, at.add(0, 2, 0), "BOOOM!", ORANGE, 2.4f);
        }
    }

    // --- the cannons before the Rope Fort -----------------------------------------------------------------------------

    /** Ticks a ball flies. */
    public static final int FLIES = 46;
    /** Ticks the red ring shows before it lands. */
    public static final int WARNS = 36;
    private static final double HOLE = 2.8;
    private static final Map<String, Long> NEXT = new HashMap<>();

    /** Whoever is on the open path gets aimed at. For everybody else they only fire now and then, so that one sees from afar where it is. */
    private static void cannons(ServerLevel l, Spot s) {
        long now = l.getGameTime();
        BlockPos from = mark(s, "own:path_from"), to = mark(s, "own:path_to");
        if (from == null || to == null || !l.isLoaded(from) || !l.isLoaded(to) || NEXT.getOrDefault(s.key(), 0L) > now) return;
        BlockPos captain = mark(s, "miniboss");
        if (captain != null && Bosses.dead(l, ROPE, captain)) return;
        List<BlockPos> guns = s.marks().stream().filter(m -> m.key().startsWith("own:gun_")).map(Spread.Mark::at).toList();
        if (guns.isEmpty()) return;
        List<ServerPlayer> on = l.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && onPath(p.position(), from, to)).toList();
        Vec3 a = Vec3.atBottomCenterOf(from), b = Vec3.atBottomCenterOf(to), side = b.subtract(a).multiply(1, 0, 1).normalize().yRot((float) Math.PI / 2);
        NEXT.put(s.key(), now + (on.isEmpty() ? 60 + l.random.nextInt(60) : 20));
        for (ServerPlayer p : on) {
            Vec3 v = p.getKnownMovement().multiply(1, 0, 1);
            fire(l, guns.get(l.random.nextInt(guns.size())), p.position().add(v.scale(FLIES * .6)).add(l.random.nextGaussian() * 1.2, 0, l.random.nextGaussian() * 1.2));
        }
        fire(l, guns.get(l.random.nextInt(guns.size())), a.lerp(b, l.random.nextDouble()).add(side.scale(l.random.nextDouble() * 16 - 8)));
    }

    /** Between the two marks, and not further from the line than the ground is wide. */
    static boolean onPath(Vec3 at, BlockPos from, BlockPos to) {
        Vec3 a = Vec3.atBottomCenterOf(from), way = Vec3.atBottomCenterOf(to).subtract(a).multiply(1, 0, 1), me = at.subtract(a);
        double along = me.dot(way.normalize());
        return along > 0 && along < way.length() && me.multiply(1, 0, 1).subtract(way.normalize().scale(along)).length() < 14 && Math.abs(me.y) < 8;
    }

    /** One ball in a high curve. The War Armor at level 4 shows at once where it comes down, everybody else sees it just before. */
    public static void fire(ServerLevel l, BlockPos gun, Vec3 want) {
        BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(want));
        Vec3 from = gun.getCenter(), to = new Vec3(want.x, top.getY(), want.z);
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(to) < 72 * 72 && Sets.wears(p, NS, 4)) Fx.send(p, new Danger.Shape(1 << 27 | l.random.nextInt(1 << 26), Danger.RING, -1, List.of(to), 0, (float) HOLE, 0, 0xFF3020, FLIES, 0, ""));
        FallingBlockEntity ball = FallingBlockEntity.fall(l, gun, block("black_plate").defaultBlockState());
        LIVE.add(ball.getUUID());
        ball.addTag(BALL);
        ball.disableDrop();
        ball.dropItem = false;
        ball.setPos(from);
        ball.setNoGravity(true);
        ball.noPhysics = true;
        Fx.sound(l, from, SoundEvents.GENERIC_EXPLODE.value(), 2, 1.5f);
        l.sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y, from.z, 14, .4, .4, .4, .04);
        Sched.repeat(FLIES + 1, 1, i -> {
            double t = (double) i / FLIES;
            if (ball.isRemoved()) return;
            ball.setDeltaMovement(Vec3.ZERO);
            ball.setPos(from.lerp(to, t).add(0, Math.sin(Math.PI * t) * 14, 0));
            ball.hasImpulse = true;
            if (i % 2 == 0) l.sendParticles(ParticleTypes.SMOKE, ball.getX(), ball.getY(), ball.getZ(), 2, .1, .1, .1, .01);
            if (i == FLIES - WARNS) Danger.ring(l, to, HOLE, WARNS, 0xFF3020);
            if (i < FLIES) return;
            LIVE.remove(ball.getUUID());
            ball.discard();
            land(l, to);
        });
    }

    /** Whether cannonballs fly over this player: a trench, a banner, a lamp of the travellers. */
    public static boolean safe(ServerPlayer p) {
        return GearSystem.sheltered(p) || covered(p) || Waystations.shelter(p);
    }

    /** A ball comes down here. */
    public static void land(ServerLevel l, Vec3 at) {
        l.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + .5, at.z, 3, .6, .3, .6, 0);
        l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + .4, at.z, 8, .8, .3, .8, .03);
        Fx.sound(l, at, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 1);
        Fx.shake(l, at, 14, .8f, 8);
        for (ServerPlayer p : l.players()) {
            if (p.isSpectator() || p.position().subtract(at).horizontalDistance() > HOLE + .3 || Math.abs(p.getY() - at.y) > 3) continue;
            if (safe(p)) {
                if (covered(p)) bounce(p);
                continue;
            }
            if (p.hurt(l.damageSources().explosion(null, null), Math.min(ball(), p.getMaxHealth() * (l.getDifficulty() == Difficulty.HARD ? .33f : .5f)))) Fx.push(p, p.position().subtract(at).multiply(1, 0, 1).normalize().scale(.7).add(0, .4, 0));
        }
    }

    // --- the loads over the high wall ---------------------------------------------------------------------------------

    private static final Map<String, WkMob> LOADS = new HashMap<>();
    private static final Map<UUID, Long> RODE = new HashMap<>(), BOARDED = new HashMap<>();
    /** Ticks it waits on the ground, climbs, and swings over. Together half of its round. */
    private static final int WAITS = 60, CLIMBS = 50, SWINGS = 100;
    public static final int HALF = WAITS + 2 * CLIMBS + SWINGS;
    private static final double HIGH = 10.4;

    /** Where a load is at this time: on the ground at a, over the wall, on the ground at b, and back. */
    public static Vec3 load(Vec3 a, Vec3 b, long time) {
        long t = Math.floorMod(time, 2L * HALF);
        if (t >= HALF) return load(b, a, t - HALF);
        double up = t < WAITS ? 0 : t < WAITS + CLIMBS ? (t - WAITS) / (double) CLIMBS : t < WAITS + CLIMBS + SWINGS ? 1 : (HALF - t) / (double) CLIMBS;
        double over = Math.clamp((t - WAITS - CLIMBS) / (double) SWINGS, 0, 1);
        return a.lerp(b, over * over * (3 - 2 * over)).add(0, up * HIGH, 0);
    }

    public static void loads(ServerLevel l) {
        long now = l.getGameTime();
        if (now % 20 == 0) {
            Set<String> wanted = new HashSet<>();
            for (Spot s : spots(l, CRANE, 0)) for (int i = 0; i < 2; i++) {
                BlockPos a = mark(s, "own:load_a_" + i);
                if (a == null || !l.isPositionEntityTicking(a) || l.players().stream().noneMatch(p -> p.blockPosition().closerThan(a, 60))) continue;
                String key = s.key() + " " + i;
                wanted.add(key);
                WkMob old = LOADS.get(key);
                if (old == null || old.isRemoved()) {
                    WkMob m = MobSystem.spawn(l, P + "crane_load", a);
                    if (m == null) continue;
                    LIVE.add(m.getUUID());
                    m.addTag(LOAD);
                    m.setNoAi(true);
                    m.noPhysics = true;
                    m.setInvulnerable(true);
                    m.setPersistenceRequired();
                    m.seat(new Vec3(0, .35, 0));
                    LOADS.put(key, m);
                    WAYS.put(m.getUUID(), new Vec3[]{Vec3.atBottomCenterOf(a), Vec3.atBottomCenterOf(mark(s, "own:load_b_" + i))});
                }
            }
            LOADS.entrySet().removeIf(e -> {
                if (wanted.contains(e.getKey()) || e.getValue().isVehicle()) return false;
                WAYS.remove(e.getValue().getUUID());
                LIVE.remove(e.getValue().getUUID());
                e.getValue().discard();
                return true;
            });
        }
        for (WkMob m : LOADS.values()) {
            Vec3[] way = WAYS.get(m.getUUID());
            if (way == null || m.isRemoved()) continue;
            Vec3 at = load(way[0], way[1], now);
            boolean low = at.y - way[0].y < .01;
            m.setPos(at.x, at.y, at.z);
            m.setYRot(0);
            m.setYBodyRot(0);
            long t = Math.floorMod(now, (long) HALF);
            if (t == WAITS || t == HALF - 1) Fx.sound(l, at, Sounds.get("sfx.creak"), 1, .8f);
            if (low) for (ServerPlayer p : List.copyOf(l.players())) {
                // Down again: off with everybody. Whoever steps on while it waits comes along.
                if (p.getVehicle() == m && t < 5 && now - BOARDED.getOrDefault(p.getUUID(), 0L) > WAITS) {
                    RODE.put(p.getUUID(), now + 80);
                    p.stopRiding();
                    Vec3 out = at.subtract(way[0].add(way[1]).scale(.5)).multiply(1, 0, 1).normalize().scale(3.4);
                    p.teleportTo(at.x + out.x, way[0].y, at.z + out.z);
                } else if (p.getVehicle() == null && !p.isSpectator() && RODE.getOrDefault(p.getUUID(), 0L) < now && t < WAITS - 2 && Math.abs(p.getX() - at.x) < 1.6 && Math.abs(p.getZ() - at.z) < 1.6 && Math.abs(p.getY() - at.y) < 1.5 && p.startRiding(m, true)) BOARDED.put(p.getUUID(), now);
            }
        }
        // Whoever gets off up there must not break a leg.
        for (ServerPlayer p : l.players()) {
            if (p.getVehicle() instanceof WkMob m && m.getTags().contains(LOAD)) RODE.put(p.getUUID(), now + 60);
            else if (RODE.getOrDefault(p.getUUID(), 0L) > now && !p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0, false, false));
        }
    }

    private static final Map<UUID, Vec3[]> WAYS = new HashMap<>();
}
