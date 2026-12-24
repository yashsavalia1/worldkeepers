package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Pictures;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.Spread.Spot;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What one can use in the world of the Walking Town (whistle, lift, tent, bridge), the herds on the plains, and the round the Runaway House runs. */
public final class LastMigrationExtra {
    private static final String NS = "last_migration", P = NS + ":", QUARRY = NS + "/quarry", WINCH = P + "lift_winch";
    private static final int LAMP = 0xF2C14E;
    /** Creatures that only play a part. */
    static final Set<UUID> LIVE = new HashSet<>();

    private LastMigrationExtra() {}

    static void init() {
        Hooks.use(P + "whistle", (p, level, pos, stack) -> {
            if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
            p.getCooldowns().addCooldown(stack.getItem(), 30);
            Ride.walker(p);
            return true;
        });
        Hooks.use(P + "lift", (p, level, pos, stack) -> {
            if (pos != null) lift(p, level, pos);
            return true;
        });
        Hooks.use(P + "bridge", LastMigrationExtra::bridge);
        Hooks.use(P + "pitch", (p, level, pos, stack) -> {
            if (!p.getCooldowns().isOnCooldown(stack.getItem())) pitch(p, level, stack);
            return true;
        });
        Hooks.use(P + "unpitch", (p, level, pos, stack) -> {
            if (pos != null) unpitch(p, level, pos);
            return true;
        });
        Hooks.use(P + "bedroll", (p, level, pos, stack) -> {
            if (pos != null) sleep(p, level, pos);
            return true;
        });
        Hooks.attack(P + "lap", LastMigrationExtra::lap);
        // The red ones are Trunk Crabs too.
        Hooks.onSignal((p, id, n) -> {
            if (id.equals("kill:" + P + "red_trunk")) Hooks.signal(p, "kill:" + P + "trunk_crab", n);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            HERD.clear();
            LIFTS.clear();
            ROUNDS.clear();
            nextHerd = 2400;
        });
    }

    static void tick(ServerLevel level) {
        if (!HERD.isEmpty()) herd(level);
        if (level.getGameTime() % 20 != 0) return;
        for (ServerPlayer p : level.players()) for (Spot s : Spread.around(level, p.blockPosition(), 40)) if (s.place().equals(QUARRY)) hook(level, s);
        if ((nextHerd -= 20) > 0) return;
        nextHerd = 5000 + level.random.nextInt(5000);
        ServerPlayer p = outside(level);
        if (p != null && HERD.isEmpty()) stampede(level, p);
    }

    // --- helpers ------------------------------------------------------------------------------------------------------

    static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + id));
    }

    /** A creature that only plays a part: no mind of its own, gone after a restart. */
    static WkMob puppet(ServerLevel level, String id, Vec3 at, Vec3 dir) {
        WkMob m = MobSystem.spawn(level, id, BlockPos.containing(at));
        if (m == null) return null;
        LIVE.add(m.getUUID());
        m.addTag("lm_line");
        m.setNoAi(true);
        m.noPhysics = true;
        m.setInvulnerable(true);
        m.setPersistenceRequired();
        move(m, at, dir);
        return m;
    }

    static void move(WkMob m, Vec3 to, Vec3 dir) {
        m.setPos(to.x, to.y, to.z);
        float yaw = Mth.rotLerp(.3f, m.getYRot(), (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        m.setYRot(yaw);
        m.setYBodyRot(yaw);
        m.setYHeadRot(yaw);
    }

    static void vanish(WkMob m) {
        if (m == null || m.isRemoved()) return;
        m.ejectPassengers();
        ((ServerLevel) m.level()).sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + m.getBbHeight() / 2, m.getZ(), 16, m.getBbWidth() / 2, m.getBbHeight() / 3, m.getBbWidth() / 2, .02);
        LIVE.remove(m.getUUID());
        m.discard();
    }

    /** The ground near this height, or null if there is none within reach or the chunk is not there. */
    static Vec3 floor(ServerLevel level, Vec3 at, double reach) {
        BlockPos b = BlockPos.containing(at.x, at.y + reach, at.z);
        if (!level.isLoaded(b)) return null;
        for (int i = 0; i <= reach * 2 + 1; i++, b = b.below()) {
            if (!level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty() && level.getBlockState(b).getCollisionShape(level, b).isEmpty()) return new Vec3(at.x, b.getY(), at.z);
        }
        return null;
    }

    /** The ground there, or null where the chunk is missing. */
    static Vec3 surface(ServerLevel level, double x, double z) {
        BlockPos b = BlockPos.containing(x, 0, z);
        return level.isLoaded(b) ? new Vec3(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, b.getX(), b.getZ()), z) : null;
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    // --- the lift of the Wheel Quarry ---------------------------------------------------------------------------------

    private static final Map<String, WkMob> LIFTS = new HashMap<>();

    private static BlockPos mark(Spot s, String key) {
        for (Spread.Mark m : s.marks()) if (m.key().equals(key)) return m.at();
        return null;
    }

    /** As long as there is no winch, its picture hangs on the empty hook. */
    private static void hook(ServerLevel level, Spot s) {
        BlockPos down = mark(s, "down");
        String id = "lift:" + s.key();
        if (down == null || !level.isLoaded(down)) return;
        if (Dungeons.closed(level, s)) Pictures.show(level, id, Vec3.atCenterOf(down).add(0, 3.4, 0), StorySystem.stack(WINCH));
        else Pictures.hide(level, id);
    }

    private static void lift(ServerPlayer p, ServerLevel level, BlockPos pos) {
        Spot s = Dungeons.at(level, pos);
        BlockPos foot = s == null ? null : mark(s, "own:lift_foot"), down = s == null ? null : mark(s, "down"), crank = s == null ? null : mark(s, "own:lift_crank");
        if (foot == null || down == null || crank == null) return;
        if (Dungeons.closed(level, s)) {
            if (StorySystem.count(p, WINCH) < 1) {
                say(p, "The lift has no winch. Craft a Lift Winch.");
                Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get("sfx.deny"), .7f, 1);
                return;
            }
            Dungeons.open(p, level, foot);
            Fx.popup(level, Vec3.atCenterOf(pos).add(0, 1.4, 0), "IT TURNS!", LAMP, 1.4f);
        }
        WkMob old = LIFTS.get(s.key());
        if (old != null && !old.isRemoved()) {
            say(p, "The lift is on its way.");
            return;
        }
        boolean goesDown = pos.getY() > (foot.getY() + down.getY()) / 2;
        Vec3 top = Vec3.atBottomCenterOf(down), low = Vec3.atBottomCenterOf(foot), from = goesDown ? top : low, to = goesDown ? low : top;
        List<ServerPlayer> with = level.players().stream().filter(q -> !q.isSpectator() && q.blockPosition().closerThan(pos, 9) && Math.abs(q.getY() - pos.getY()) < 4).toList();
        WkMob m = puppet(level, P + "quarry_lift", from, new Vec3(0, 0, 1));
        if (m == null) return;
        LIFTS.put(s.key(), m);
        m.seat(new Vec3(0, .3, 0));
        for (ServerPlayer q : with) {
            q.stopRiding();
            q.startRiding(m, true);
        }
        int ticks = Math.max(20, (int) (Math.abs(top.y - low.y) / .22));
        Fx.sound(level, from, Sounds.get("sfx.creak"), 1.4f, .8f);
        Sched.repeat(ticks + 1, 1, i -> {
            if (m.isRemoved()) return;
            Vec3 at = from.lerp(to, (double) i / ticks);
            m.setPos(at.x, at.y, at.z);
            if (i % 14 == 0) Fx.sound(level, at, Sounds.get("sfx.creak"), 1, .7f);
            // Whoever gets off on the way must not break a leg.
            for (ServerPlayer q : with) if (q.getVehicle() != m && !q.onGround() && q.level() == level && q.position().distanceTo(at) < 40) q.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0, false, false));
            if (i < ticks) return;
            List<ServerPlayer> on = with.stream().filter(q -> q.getVehicle() == m).toList();
            vanish(m);
            for (ServerPlayer q : on) WorldSystem.warp(q, level, goesDown ? foot : crank);
            Fx.sound(level, to, Sounds.get("sfx.thud"), 1, 1);
        });
    }

    // --- things in the bag --------------------------------------------------------------------------------------------

    /** Twelve planks over a gap. They roll up again behind whoever has crossed. */
    private static boolean bridge(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
        p.getCooldowns().addCooldown(stack.getItem(), 260);
        Direction d = p.getDirection();
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
        List<BlockPos> laid = new ArrayList<>();
        for (int i = 1; i <= 12; i++) for (int w = 0; w < 2; w++) {
            BlockPos b = p.blockPosition().below().relative(d, i).relative(d.getClockWise(), w);
            Sched.in(i * 2, () -> {
                if (!level.isLoaded(b) || !level.getBlockState(b).isAir() || !p.mayInteract(level, b)) return;
                level.setBlock(b, plank, 3);
                Fx.sound(level, Vec3.atCenterOf(b), plank.getSoundType().getPlaceSound(), .8f, 1);
                laid.add(b);
            });
        }
        rollUp(level, laid, 12, 60);
        return true;
    }

    /** Once a second: when nobody has stood on the planks for two seconds they go, after twelve at the earliest and a minute at the latest. */
    private static void rollUp(ServerLevel level, List<BlockPos> laid, int left, int most) {
        Sched.undo(20, () -> {
            boolean used = level.players().stream().anyMatch(p -> laid.contains(p.blockPosition().below()) || laid.contains(p.blockPosition()));
            int next = used ? Math.max(2, left - 1) : left - 1;
            if (next > 0 && most > 0 && level.getServer().isRunning()) rollUp(level, laid, next, most - 1);
            else for (BlockPos b : laid) if (level.getBlockState(b).is(Blocks.SPRUCE_PLANKS)) level.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
        });
    }

    private static void sleep(ServerPlayer p, ServerLevel level, BlockPos pos) {
        p.startSleepInBed(pos).ifLeft(why -> {
            if (why.getMessage() != null) p.displayClientMessage(why.getMessage(), true);
        });
    }

    private static void pitch(ServerPlayer p, ServerLevel level, ItemStack stack) {
        p.getCooldowns().addCooldown(stack.getItem(), 30);
        Direction on = p.getDirection(), side = on.getClockWise();
        BlockPos c = p.blockPosition().relative(on, 4);
        boolean room = p.mayBuild() && WorldSystem.siteAt(level, c, 4) == null;
        for (int a = -2; a <= 2 && room; a++) for (int b = -2; b <= 2 && room; b++) {
            BlockPos q = c.relative(side, a).relative(on, b);
            room = level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP);
            for (int h = 0; h < 4 && room; h++) room = level.getBlockState(q.above(h)).canBeReplaced() && level.getFluidState(q.above(h)).isEmpty();
        }
        // Tents that touch would come down together.
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-3, -1, -3), c.offset(3, 4, 3))) room &= !tent().contains(level.getBlockState(q).getBlock());
        if (!room) {
            p.displayClientMessage(Component.literal("The tent needs flat, free ground, five by five."), true);
            return;
        }
        stack.shrink(1);
        BlockState cloth = block("tent_cloth").defaultBlockState();
        for (int b = -2; b <= 2; b++) for (int a = -2; a <= 2; a++) for (int h = 0; h < 4; h++) {
            boolean roof = Math.abs(a) == (h < 2 ? 2 : 3 - h), back = b == 2 && Math.abs(a) < (h < 2 ? 2 : 3 - h);
            if (roof || back) level.setBlock(c.relative(side, a).relative(on, b).above(h), cloth, 3);
        }
        level.setBlock(c.relative(on, 1), block("tent_pole").defaultBlockState(), 3);
        level.setBlock(c.relative(side, 1), block("bedroll").defaultBlockState(), 3);
        level.sendParticles(ParticleTypes.CLOUD, c.getX() + .5, c.getY() + 1, c.getZ() + .5, 40, 1.6, 1, 1.6, .02);
        Fx.sound(level, Vec3.atCenterOf(c), Sounds.get("sfx.hit_soft"), 1.4f, .7f);
        Fx.popup(level, Vec3.atCenterOf(c).add(0, 4, 0), "FWUMP", LAMP, 1.6f);
    }

    private static Set<Block> tent() {
        return Set.of(block("tent_cloth"), block("bedroll"), block("tent_pole"));
    }

    /** Everything that hangs together with this pole. */
    private static void unpitch(ServerPlayer p, ServerLevel level, BlockPos pole) {
        Set<Block> tent = tent();
        Set<BlockPos> seen = new LinkedHashSet<>(List.of(pole.immutable()));
        List<BlockPos> todo = new ArrayList<>(seen);
        for (int i = 0; i < todo.size() && i < 400; i++) for (BlockPos q : BlockPos.betweenClosed(todo.get(i).offset(-1, -1, -1), todo.get(i).offset(1, 1, 1))) if (tent.contains(level.getBlockState(q).getBlock()) && seen.add(q.immutable())) todo.add(q.immutable());
        int pegs = 0;
        for (BlockPos q : seen) {
            if (level.getBlockState(q).is(block("tent_pole"))) pegs++;
            level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
        }
        if (pegs > 0) StorySystem.give(p, StorySystem.stack(P + "camp_pegs").copyWithCount(pegs));
        Fx.sound(level, Vec3.atCenterOf(pole), Sounds.get("sfx.hit_soft"), 1.4f, 1.2f);
        level.sendParticles(ParticleTypes.CLOUD, pole.getX() + .5, pole.getY() + 1, pole.getZ() + .5, 30, 1.6, 1, 1.6, .02);
    }

    // --- the herds ----------------------------------------------------------------------------------------------------

    private static final List<WkMob> HERD = new ArrayList<>();
    private static Vec3 herdDir;
    private static int herdAge, nextHerd = 2400;

    private static ServerPlayer outside(ServerLevel level) {
        List<ServerPlayer> all = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && !p.isPassenger() && level.canSeeSky(p.blockPosition()) && WorldSystem.siteAt(level, p.blockPosition(), 30) == null && Dungeons.at(level, p.blockPosition()) == null).toList();
        return all.isEmpty() ? null : all.get(level.random.nextInt(all.size()));
    }

    static void stampede(ServerLevel level, ServerPlayer p) {
        double a = level.random.nextDouble() * Math.PI * 2;
        Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-d.z, 0, d.x);
        for (int i = 0; i < 15; i++) {
            Vec3 at = p.position().subtract(d.scale(46 + i % 5 * 4)).add(side.scale((i - 7) * 2.6));
            at = surface(level, at.x, at.z);
            WkMob m = at == null || Dungeons.at(level, BlockPos.containing(at)) != null ? null : puppet(level, P + "hurrybeast", at, d);
            if (m != null) HERD.add(m);
        }
        herdDir = d;
        herdAge = 0;
        Fx.sound(level, p.position(), Sounds.get("sfx.rumble"), 3, .8f);
        Fx.title(p, Component.empty(), Component.literal(Sets.wears(p, NS, 2) ? "A herd! It runs around you" : "A herd! Step aside"), 5, 34, 12);
    }

    private static void herd(ServerLevel level) {
        herdAge++;
        Vec3 side = new Vec3(-herdDir.z, 0, herdDir.x);
        for (WkMob m : HERD) {
            Vec3 at = m.position().add(herdDir.scale(.62)).add(side.scale(Math.sin((herdAge + m.getId() * 7) * .06) * .08));
            // With the Runner Armor at level 2 they make room.
            for (ServerPlayer p : level.players()) {
                Vec3 off = at.subtract(p.position()).multiply(1, 0, 1);
                if (off.lengthSqr() < 20 && Sets.wears(p, NS, 2)) at = at.add(side.scale(off.dot(side) >= 0 ? .3 : -.3));
            }
            Vec3 to = surface(level, at.x, at.z);
            // Not over the roofs.
            if (to == null || !level.getFluidState(BlockPos.containing(to).below()).isEmpty() || Math.abs(to.y - m.getY()) > 5 || herdAge > 420) {
                vanish(m);
                continue;
            }
            move(m, new Vec3(to.x, Mth.lerp(.35, m.getY(), to.y), to.z), herdDir);
            if (herdAge % 6 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, to.x, to.y + .3, to.z, 1, .4, .1, .4, .02);
            if (herdAge % 2 == 0) for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, m.getBoundingBox().inflate(.3))) {
                if (p.isPassenger() || p.invulnerableTime > 10 || !Hooks.mayHurt(m, p) || Sets.wears(p, NS, 2)) continue;
                p.hurt(level.damageSources().mobAttack(m), 4);
                Fx.launch(p, side.scale(level.random.nextBoolean() ? .8 : -.8).add(0, .6, 0));
            }
        }
        HERD.removeIf(WkMob::isRemoved);
        if (herdAge % 12 != 0 || HERD.isEmpty()) return;
        Vec3 at = HERD.getFirst().position();
        Fx.sound(level, at, Sounds.get("sfx.step_beast"), 2.5f, 1.2f);
        Fx.shake(level, at, 24, .35f, 8);
    }

    // --- the Runaway House --------------------------------------------------------------------------------------------

    private static final int CORNERS = 20;
    private static final Map<UUID, Vec3[]> ROUNDS = new HashMap<>();

    /** The corners of the road round this lake, or null anywhere else. */
    private static Vec3[] round(WkMob mob, ServerLevel level) {
        return ROUNDS.computeIfAbsent(mob.getUUID(), k -> {
            Vec3[] out = new Vec3[CORNERS];
            for (int i = 0; i < CORNERS; i++) {
                List<BlockPos> at = Dungeons.marks(level, mob.blockPosition(), "own:lap_" + i);
                if (at.isEmpty()) return null;
                out[i] = Vec3.atBottomCenterOf(at.getFirst());
            }
            return out;
        });
    }

    /** It runs a piece of the road. On foot one falls behind, and whoever is in front of it gets thrown aside. */
    private static boolean lap(WkMob mob, LivingEntity target, JsonObject json, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        Vec3[] road = round(mob, level);
        if (road == null) return true;
        int best = 0;
        for (int i = 1; i < CORNERS; i++) if (road[i].subtract(mob.position()).horizontalDistanceSqr() < road[best].subtract(mob.position()).horizontalDistanceSqr()) best = i;
        Vec3 a = road[best], b = road[(best + 1) % CORNERS], to = a.subtract(mob.position()).horizontalDistance() < 7 || mob.position().subtract(a).dot(b.subtract(a)) > 0 ? b : a, dir = to.subtract(mob.position()).multiply(1, 0, 1).normalize();
        Vec3 p = surface(level, mob.getX() + dir.x * SPEED, mob.getZ() + dir.z * SPEED);
        if (p == null || !level.isPositionEntityTicking(BlockPos.containing(p))) return true;
        // Lamps and boxes beside the road are no hills.
        mob.setPos(p.x, Math.abs(p.y - mob.getY()) > 3 ? mob.getY() : Mth.lerp(.5, mob.getY(), p.y), p.z);
        float yaw = Mth.rotLerp(.2f, mob.getYRot(), (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)));
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        if (tick % 9 == 0) {
            Fx.sound(level, p, Sounds.get("sfx.slam"), 1.6f, .7f);
            Fx.shake(level, p, 20, .4f, 5);
        }
        if (tick % 5 == 0) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().move(dir.scale(3)).inflate(.4))) {
            Vec3 off = e.position().subtract(mob.position()).multiply(1, 0, 1).normalize(), side = new Vec3(-dir.z, 0, dir.x);
            if (e == mob || off.dot(dir) < .55 || !Hooks.mayHurt(mob, e) || e.invulnerableTime > 0) continue;
            if (mob.strike(e, .8)) Fx.launch(e, side.scale(off.dot(side) >= 0 ? 1.1 : -1.1).add(0, .55, 0));
        }
        return tick >= 150;
    }

    /** Blocks a tick. A sprinting player does .28, a Walker .8. */
    private static final double SPEED = .5;
}
