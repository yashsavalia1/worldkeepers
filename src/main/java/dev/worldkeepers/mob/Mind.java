package dev.worldkeepers.mob;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.WkMob.State;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Decides where a creature goes: moods, traits and ways of moving. */
final class Mind {
    private static Block paper;

    private final WkMob mob;
    private final RandomSource random;
    int carry;
    private int lost, repath, fleeing, stuck, detour, side = 1, friends, gapRest;
    private int nimble;
    private boolean going, shaken;
    /** Ordinary creatures after the same target. */
    private List<WkMob> peers = List.of();
    private @Nullable LivingEntity scare;
    private Vec3 lastPos = Vec3.ZERO, around = Vec3.ZERO;
    private BlockPos lastBlock = BlockPos.ZERO;

    Mind(WkMob mob) {
        this.mob = mob;
        random = mob.getRandom();
    }

    int friends() {
        return friends;
    }

    private ServerLevel level() {
        return (ServerLevel) mob.level();
    }

    private String move() {
        return mob.def().move;
    }

    void tick() {
        going = false;
        int beat = mob.tickCount + mob.getId();
        if (beat % 10 == 0) senses();
        traits(beat);
        LivingEntity t = mob.getTarget();
        boolean frozen = beat % 2 == 0 ? watched() : mob.state() == State.FREEZE;
        if (frozen != (mob.state() == State.FREEZE)) mob.state(frozen ? State.FREEZE : State.NORMAL, -1);
        if (frozen) {
            mob.striker.cancel();
            halt();
            mob.setDeltaMovement(mob.getDeltaMovement().multiply(0, 1, 0));
            return;
        }
        if (mob.isInWater() && !move().equals("swim") && mob.getFluidHeight(FluidTags.WATER) > mob.getBbHeight() * .5 && random.nextFloat() < .8f) mob.getJumpControl().jump();
        if (mob.striker.tick()) return;
        if (mob.state() == State.HIDE) {
            halt();
            return;
        }
        if (carry > 0) carrying();
        else if (fleeing > 0 && scare != null && scare.isAlive()) flee();
        else if (t != null) hunt(t);
        else idle();
        if (beat % 20 == 0) progress();
    }

    // --- who ----------------------------------------------------------------------------------------------------------

    /** May this be, or stay, a target? */
    boolean valid(@Nullable LivingEntity t) {
        return t != null && t.isAlive() && t.level() == mob.level() && t.canBeSeenAsEnemy() && !(t instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    private double sight() {
        return mob.has("guards") ? 12 : mob.fight != null ? 40 : 17 + mob.getBbWidth();
    }

    private void senses() {
        MobDef d = mob.def();
        LivingEntity t = mob.getTarget();
        if (t != null) {
            lost = mob.getSensing().hasLineOfSight(t) ? 0 : lost + 10;
            boolean far = mob.fight == null && (t.distanceToSqr(mob) > Mth.square(sight() * 1.8) || lost > 160);
            boolean post = mob.has("guards") && mob.home != null && mob.home.distSqr(mob.blockPosition()) > 16 * 16;
            if (!valid(t) || far || post) mob.setTarget(null);
        }
        if (mob.has("pack")) {
            List<WkMob> pack = level().getEntitiesOfClass(WkMob.class, mob.getBoundingBox().inflate(14), m -> m != mob && m.getType() == mob.getType() && m.isAlive());
            friends = pack.size();
            if (mob.getTarget() != null) pack.forEach(m -> {
                if (m.getTarget() == null) m.setTarget(mob.getTarget());
            });
        }
        if (mob.fight != null) return;
        LivingEntity same = mob.getTarget();
        peers = same == null ? List.of() : level().getEntitiesOfClass(WkMob.class, mob.getBoundingBox().inflate(12), m -> m != mob && m.fight == null && m.isAlive() && m.getTarget() == same);
        boolean ambush = mob.has("ambush");
        if (mob.getTarget() == null && d.mood.equals("hostile") && !mob.harmless()) {
            Player p = level().getNearestPlayer(TargetingConditions.forCombat().range(ambush ? 5.5 : sight()), mob);
            if (p != null) {
                mob.setTarget(p);
                lost = 0;
                if (mob.state() == State.HIDE) {
                    mob.state(State.NORMAL, -1);
                    mob.voice("attack", 1);
                    mob.striker.ready();
                    if (mob.onGround()) mob.setDeltaMovement(0, .42, 0);
                }
            } else if (ambush && mob.state() == State.NORMAL && mob.onGround()) mob.state(State.HIDE, -1);
        }
        if (d.mood.equals("shy")) {
            Player p = level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 7.5, e -> e instanceof Player x && !x.isSpectator() && !x.isCrouching());
            if (p != null && fleeing <= 0) flee(p, 60);
        }
        if (mob.has("flees_light")) {
            Player p = level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 7, e -> e instanceof Player x && !x.isSpectator() && (shines(x.getMainHandItem()) || shines(x.getOffhandItem())));
            if (p != null) flee(p, 40);
        }
    }

    private static boolean shines(net.minecraft.world.item.ItemStack s) {
        return Block.byItem(s.getItem()).defaultBlockState().getLightEmission() > 7;
    }

    void provoked(@Nullable Entity by) {
        if (by instanceof OwnableEntity o && o.getOwner() instanceof Player owner) by = owner;
        if (!(by instanceof LivingEntity e) || !valid(e) || mob.fight != null) return;
        String mood = mob.def().mood;
        if (mood.equals("calm") && dev.worldkeepers.core.Content.str(mob.def().json, "gesture", "").equals("shell")) {
            mob.state(State.HIDE, 60);
            return;
        }
        if (mood.equals("shy") || mood.equals("calm") || mob.has("flees") && mob.getHealth() < mob.getMaxHealth() * .4f) {
            flee(e, 120);
            return;
        }
        if (mob.getTarget() == null || random.nextInt(3) == 0) mob.setTarget(e);
        if (mob.has("pack")) for (WkMob m : level().getEntitiesOfClass(WkMob.class, mob.getBoundingBox().inflate(16), m -> m.getType() == mob.getType() && m.getTarget() == null)) m.setTarget(e);
    }

    /** only_moves_unseen stands still while a player looks, only_moves_seen while nobody does. */
    private boolean watched() {
        boolean unseen = mob.has("only_moves_unseen"), seen = mob.has("only_moves_seen");
        if (!unseen && !seen) return false;
        boolean looked = false;
        for (ServerPlayer p : level().players()) {
            if (p.isSpectator() || p.distanceToSqr(mob) > 40 * 40) continue;
            Vec3 to = mob.getBoundingBox().getCenter().subtract(p.getEyePosition());
            if (p.getViewVector(1).dot(to.normalize()) > .6 && p.hasLineOfSight(mob)) looked = true;
        }
        return looked == unseen;
    }

    // --- traits that just happen --------------------------------------------------------------------------------------

    private void traits(int beat) {
        ServerLevel level = level();
        if (beat % 10 == 0 && mob.has("drains")) for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(4), mob::mayHit)) {
            Hooks.gauge(p, -2);
            Fx.line(level, ParticleTypes.SMOKE, p.position().add(0, 1, 0), mob.position().add(0, mob.getBbHeight() * .5, 0), .6);
        }
        String heals = mob.trait("heals_in");
        if (heals != null && beat % 20 == 0 && mob.getHealth() < mob.getMaxHealth()) {
            Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(heals));
            if (mob.getInBlockState().is(b) || level.getBlockState(mob.getOnPos()).is(b)) {
                mob.heal(mob.getMaxHealth() * .03f);
                level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + mob.getBbHeight(), mob.getZ(), 2, .3, .2, .3, 0);
            }
        }
        String leaves = mob.trait("leaves");
        if (leaves != null && !mob.blockPosition().equals(lastBlock)) {
            if (mob.onGround()) MobData.of(level.getServer()).trail(level, lastBlock, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(leaves)).defaultBlockState());
            lastBlock = mob.blockPosition();
        }
        if (beat % 25 == 0 && mob.has("blanks")) blank(level);
        if (beat % 10 == 0 && mob.has("shoves")) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(.25), mob::mayHit)) {
            Vec3 away = e.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
            WkMob.shove(e, away.scale(.7).add(0, .2, 0), true);
        }
    }

    /** Nearby players see a few blocks as blank paper for a while. The world itself never changes. */
    private void blank(ServerLevel level) {
        if (paper == null) paper = List.of("worldkeepers:blank_paper", "worldkeepers:paper", "worldkeepers:paper_block", "worldkeepers:blank").stream().map(ResourceLocation::parse)
                .filter(BuiltInRegistries.BLOCK::containsKey).map(BuiltInRegistries.BLOCK::get).findFirst().orElse(Blocks.WHITE_WOOL);
        List<ServerPlayer> near = level.getPlayers(p -> p.distanceToSqr(mob) < 48 * 48);
        for (int i = 0; i < 5; i++) {
            BlockPos p = mob.blockPosition().offset(random.nextInt(5) - 2, random.nextInt(3) - 2, random.nextInt(5) - 2);
            BlockState s = level.getBlockState(p);
            if (!s.isSolidRender(level, p) || s.hasBlockEntity()) continue;
            near.forEach(n -> n.connection.send(new ClientboundBlockUpdatePacket(p, paper.defaultBlockState())));
            dev.worldkeepers.core.Sched.in(240, () -> near.forEach(n -> {
                if (n.level() == level && level.isLoaded(p)) n.connection.send(new ClientboundBlockUpdatePacket(level, p));
            }));
        }
    }

    // --- what to do ---------------------------------------------------------------------------------------------------

    private void hunt(LivingEntity t) {
        MobDef d = mob.def();
        double dist = Striker.gap(mob, t);
        mob.getLookControl().setLookAt(t, 40, 40);
        MobDef.Atk a = mob.striker.choose(t, dist);
        if (a != null) {
            mob.striker.start(a, t);
            return;
        }
        double want = mob.striker.want();
        boolean resting = mob.striker.resting(), queued = mob.striker.queued(), still = move().equals("still"), far = want > 4;
        if (!still && mob.fight == null) {
            if (mob.tickCount % 4 == 0 && sidestep(t)) return;
            // Somebody who is nearly done and has company lets the others work for a moment.
            if (!shaken && !peers.isEmpty() && mob.elite == null && mob.getHealth() < mob.getMaxHealth() * .3f) {
                shaken = true;
                if (random.nextInt(3) > 0) {
                    flee(t, 45);
                    return;
                }
            }
        }
        if (far && dist < want * .55 && !still) go(retreat(t, want), 1.1);
        else if (far && lost > 0) go(t.position(), 1.1);
        else if (dist > want + (queued ? 2.5 : 0) && !(resting && dist < want + 3)) go(approach(t, dist, want), mob.fight != null && dist > 8 ? 1.4 : 1.15);
        else {
            // Between two attacks it steps back and circles, away from the others, so that they end up all around.
            if (random.nextInt(50) == 0) side = -side;
            double r = Math.max(want * .8, 1) + (mob.getBbWidth() + t.getBbWidth()) / 2 + (resting ? 1.3 : 0) + (queued ? 1.5 : 0);
            double mine = angle(t, mob), turn = side * .45;
            for (WkMob o : peers) {
                double off = Mth.wrapDegrees((mine - angle(t, o)) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
                if (Math.abs(off) < 1) turn += (off < 0 || off == 0 && mob.getId() < o.getId() ? -1 : 1) * (1 - Math.abs(off)) * .7;
            }
            if (mob.tickCount % 5 == 0) around = t.position().add(Math.cos(mine + turn) * r, 0, Math.sin(mine + turn) * r);
            if (around != Vec3.ZERO && !d.move.equals("hop")) go(around, queued ? .9 : .75);
            mob.face(t.position(), 14);
        }
    }

    private static double angle(LivingEntity from, Entity to) {
        return Math.atan2(to.getZ() - from.getZ(), to.getX() - from.getX());
    }

    /** With company one goes straight in and the others come from the sides. */
    private Vec3 approach(LivingEntity t, double dist, double want) {
        if (mob.fight != null || peers.isEmpty() || dist < 3.5 || dist > 14) return t.position();
        int before = (int) peers.stream().filter(o -> o.getId() < mob.getId()).count();
        if (before == 0) return t.position();
        double a = angle(t, mob) + (before % 2 == 0 ? 1 : -1) * Math.min(1.4, .55 * (before + 1) / 2 + .35), r = Math.max(want, 2) + dist * .35;
        Vec3 p = t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r);
        return blocked(p) ? t.position() : p;
    }

    /** Away from the target, along the wall if there is one behind. */
    private Vec3 retreat(LivingEntity t, double want) {
        double a = angle(t, mob);
        for (double turn : new double[]{0, .8 * side, -.8 * side, 1.5 * side, -1.5 * side}) {
            Vec3 p = mob.position().add(Math.cos(a + turn) * 4, 0, Math.sin(a + turn) * 4);
            if (!blocked(p) && (mob.airborne() || foot(p, 3) != null)) return p;
        }
        return t.position().add(Math.cos(a) * (want + 2), 0, Math.sin(a) * (want + 2));
    }

    /** Nimble ones hop out of the way of an arrow or a spell now and then. */
    private boolean sidestep(LivingEntity t) {
        if (mob.tickCount < nimble || mob.def().speed < 1 || !mob.onGround() || mob.isPassenger()) return false;
        for (var shot : level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class, mob.getBoundingBox().inflate(6), x -> x.getOwner() == t)) {
            Vec3 to = mob.getBoundingBox().getCenter().subtract(shot.position()), v = shot.getDeltaMovement();
            if (v.lengthSqr() < .05 || to.normalize().dot(v.normalize()) < .9) continue;
            nimble = mob.tickCount + 50;
            if (random.nextFloat() > .1f + .15f * mob.hard().ordinal()) return false;
            Vec3 n = new Vec3(-v.z, 0, v.x).normalize().scale(random.nextBoolean() ? .5 : -.5);
            if (foot(mob.position().add(n.scale(4)), 2) == null) n = n.scale(-1);
            mob.setDeltaMovement(n.x, .28, n.z);
            mob.hasImpulse = true;
            return true;
        }
        return false;
    }

    void flee(LivingEntity from, int ticks) {
        scare = from;
        if (fleeing <= 0) mob.getNavigation().stop();
        fleeing = ticks;
        if (!mob.def().mood.equals("hostile")) mob.setTarget(null);
    }

    private void flee() {
        fleeing--;
        if (mob.airborne()) go(mob.position().add(mob.position().subtract(scare.position()).normalize().scale(6)).add(0, 1.5, 0), 1.5);
        else if (mob.getNavigation().isDone() || --repath <= 0) {
            repath = 20;
            Vec3 p = DefaultRandomPos.getPosAway(mob, 14, 7, scare.position());
            if (p != null) mob.getNavigation().moveTo(p.x, p.y, p.z, 1.5);
        }
        going = true;
        if (fleeing == 0) mob.getNavigation().stop();
    }

    private void carrying() {
        LivingEntity held = mob.getFirstPassenger() instanceof LivingEntity e ? e : null;
        if (held == null || --carry <= 0) {
            carry = 0;
            if (held != null) {
                held.stopRiding();
                WkMob.shove(held, mob.getLookAngle().multiply(1, 0, 1).normalize().scale(.9).add(0, .6, 0), false);
                Fx.popup(level(), held.getEyePosition(), "WHEEE!", 0xFFE060, 1.2f);
            }
            return;
        }
        if (mob.airborne()) go(mob.position().add(mob.getLookAngle().multiply(1, 0, 1).normalize().scale(5)).add(0, carry > 25 ? 2 : 0, 0), 1.2);
        else if (mob.getNavigation().isDone()) {
            Vec3 p = DefaultRandomPos.getPos(mob, 12, 4);
            if (p != null) mob.getNavigation().moveTo(p.x, p.y, p.z, 1.4);
        }
    }

    void idle() {
        if (mob.has("follows_player")) {
            Player p = level().getNearestPlayer(mob, 28);
            if (p != null && !p.isSpectator()) {
                mob.getLookControl().setLookAt(p);
                if (p.distanceToSqr(mob) > 4.5 * 4.5) {
                    go(p.position(), p.distanceToSqr(mob) > 100 ? 1.5 : 1.1);
                    return;
                }
                halt();
                return;
            }
        }
        double range = mob.has("guards") ? 4 : mob.fight != null ? 6 : 14;
        if (mob.home != null && mob.home.distSqr(mob.blockPosition()) > range * range) {
            go(Vec3.atBottomCenterOf(mob.home), 1);
            return;
        }
        if (move().equals("still")) return;
        if (around != Vec3.ZERO && mob.airborne()) {
            if (mob.position().distanceToSqr(around) < 1.5 || random.nextInt(160) == 0) around = Vec3.ZERO;
            else go(around, .55);
        } else if (!mob.getNavigation().isDone()) going = true;
        else if (random.nextInt(110) == 0) {
            if (mob.airborne()) around = airPoint();
            else {
                Vec3 p = DefaultRandomPos.getPos(mob, 8, 5);
                if (p != null) mob.getNavigation().moveTo(p.x, p.y, p.z, .75);
            }
        } else if (random.nextInt(70) == 0) {
            Player p = level().getNearestPlayer(mob, 9);
            if (p != null) mob.getLookControl().setLookAt(p);
        }
    }

    private Vec3 airPoint() {
        Vec3 c = mob.home == null ? mob.position() : Vec3.atCenterOf(mob.home);
        for (int i = 0; i < 8; i++) {
            Vec3 p = c.add(random.nextDouble() * 16 - 8, random.nextDouble() * 6 - 2, random.nextDouble() * 16 - 8);
            if (move().equals("fly")) p = new Vec3(p.x, Math.min(p.y, ground(p) + 7), p.z);
            if (move().equals("swim") != level().getFluidState(BlockPos.containing(p)).is(FluidTags.WATER)) continue;
            if (level().noCollision(mob, mob.getBoundingBox().move(p.subtract(mob.position()))) && !blocked(p)) return p;
        }
        return Vec3.ZERO;
    }

    // --- getting there ------------------------------------------------------------------------------------------------

    private double ground(Vec3 p) {
        BlockPos.MutableBlockPos b = BlockPos.containing(p).mutable();
        for (int i = 0; i < 12; i++, b.move(0, -1, 0)) {
            BlockState s = level().getBlockState(b);
            if (!s.getCollisionShape(level(), b).isEmpty() || !s.getFluidState().isEmpty()) return b.getY() + 1;
        }
        return p.y - 12;
    }

    private boolean blocked(Vec3 p) {
        return level().clip(new ClipContext(mob.getBoundingBox().getCenter(), p.add(0, mob.getBbHeight() * .5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)).getType() != HitResult.Type.MISS;
    }

    void halt() {
        mob.getNavigation().stop();
        if (mob.airborne()) mob.setDeltaMovement(mob.getDeltaMovement().scale(.8));
    }

    void go(Vec3 p, double speed) {
        if (move().equals("still") || mob.isPassenger() || mob.scripted()) return;
        going = true;
        if (mob.fight != null) p = mob.fight.leash(p);
        if (detour > 0) {
            detour--;
            p = around;
        }
        if (mob.airborne()) {
            double y = switch (move()) {
                case "float" -> ground(mob.position()) + 1;
                case "fly" -> p.y + (mob.getTarget() == null ? 0 : Math.min(2.2, .4 + mob.striker.want() * .4));
                default -> p.y;
            };
            if (move().equals("float") && Math.abs(p.y - mob.getY()) > 3) y = p.y + 1;
            Vec3 goal = new Vec3(p.x, y, p.z);
            if (mob.getBbWidth() < 1.6 && blocked(goal)) path(goal, speed);
            else {
                mob.getNavigation().stop();
                mob.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, speed);
            }
            return;
        }
        if (mob.getBbWidth() > 2.5 && !blocked(p) || detour > 0) {
            mob.getNavigation().stop();
            mob.getMoveControl().setWantedPosition(p.x, p.y, p.z, speed);
        } else path(p, speed);
        if (--gapRest <= 0 && mob.onGround() && !move().equals("hop")) gap(p);
    }

    private void path(Vec3 p, double speed) {
        if (--repath > 0 && !mob.getNavigation().isDone()) return;
        repath = 8 + random.nextInt(6);
        if (!mob.getNavigation().moveTo(p.x, p.y, p.z, 1, speed)) mob.getMoveControl().setWantedPosition(p.x, p.y, p.z, speed);
    }

    /** Jumps over a hole when the path ends in front of it. */
    private void gap(Vec3 p) {
        var path = mob.getNavigation().getPath();
        if (path != null && path.canReach()) return;
        Vec3 d = p.subtract(mob.position()).multiply(1, 0, 1);
        if (d.lengthSqr() < 4) return;
        d = d.normalize();
        double w = mob.getBbWidth() / 2;
        if (foot(mob.position().add(d.scale(w + .8)), 2) != null) return;
        for (double r = w + 1.8; r < w + 6.5; r += .8) {
            Vec3 land = foot(mob.position().add(d.scale(r)), 3);
            if (land == null || !level().noCollision(mob, mob.getBoundingBox().move(land.subtract(mob.position())).deflate(.05))) continue;
            land = land.add(d.scale(.4));
            mob.script(land, 8 + (int) (r * 1.7), 1.1 + r * .15);
            gapRest = 40;
            return;
        }
        gapRest = 10;
    }

    /** The floor at a place, at most so many blocks lower or one higher. */
    private @Nullable Vec3 foot(Vec3 p, int down) {
        BlockPos.MutableBlockPos b = BlockPos.containing(p.x, mob.getY() + 1.01, p.z).mutable();
        for (int i = 0; i <= down + 1; i++, b.move(0, -1, 0)) {
            var shape = level().getBlockState(b).getCollisionShape(level(), b);
            if (!shape.isEmpty()) return new Vec3(p.x, b.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), p.z);
        }
        return null;
    }

    /** Whether a peaceful hopper may jump there: not further away than RANGE from its home, and with a floor all along the jump and a step behind it. One block lower at most, from two it could not jump back, but down to its home by as many as a path may drop. */
    private boolean lands(double dx, double dz, double far) {
        if (mob.home != null) {
            double x = mob.getX() - mob.home.getX() - .5, z = mob.getZ() - mob.home.getZ() - .5;
            if (x * x + z * z > RANGE * RANGE && x * dx + z * dz > 0) return false;
        }
        int down = mob.home != null && mob.getY() > mob.home.getY() + 2 ? 4 : 2;
        for (double r = .5; r < far + 1.2; r += .5) if (foot(mob.position().add(dx * r, 0, dz * r), down) == null) return false;
        return true;
    }

    private static final double RANGE = 18;

    /** Once a second: whoever wants to move and does not tries another way. */
    private void progress() {
        boolean moved = mob.position().distanceToSqr(lastPos) > .15;
        lastPos = mob.position();
        if (moved || !going) {
            stuck = 0;
            return;
        }
        stuck++;
        LivingEntity t = mob.getTarget();
        if (stuck == 2 || stuck == 4) {
            detour = 25;
            double a = random.nextDouble() * Math.PI * 2;
            around = mob.position().add(Math.cos(a) * 5, mob.airborne() ? random.nextInt(5) - 1 : 0, Math.sin(a) * 5);
            if (mob.onGround()) mob.getJumpControl().jump();
        } else if (stuck >= 6) {
            stuck = 0;
            if (mob.fight != null && t != null) mob.striker.poof(t, false);
            else if (t != null) mob.setTarget(null);
        }
    }

    // --- controls -----------------------------------------------------------------------------------------------------

    /** Flying, floating and swimming: eases towards the point and never stops dead. */
    static final class Steer extends MoveControl {
        private final WkMob me;

        Steer(WkMob mob) {
            super(mob);
            me = mob;
        }

        @Override
        public void tick() {
            if (!me.airborne()) {
                // A swimmer on land flops.
                if (operation == Operation.MOVE_TO && me.onGround() && me.getRandom().nextInt(8) == 0) {
                    Vec3 d = new Vec3(wantedX - me.getX(), 0, wantedZ - me.getZ()).normalize();
                    me.setDeltaMovement(d.x * .25, .35, d.z * .25);
                    me.face(me.position().add(d), 90);
                }
                operation = Operation.WAIT;
                return;
            }
            Vec3 v = me.getDeltaMovement();
            if (operation != Operation.MOVE_TO) {
                me.setDeltaMovement(v.x * .9, v.y * .9, v.z * .9);
                return;
            }
            operation = Operation.WAIT;
            Vec3 d = new Vec3(wantedX - me.getX(), wantedY - me.getY(), wantedZ - me.getZ());
            double l = d.length();
            if (l < .3) return;
            double top = speedModifier * me.def().speed * (me.def().move.equals("float") ? .26 : .36) * Math.min(1, .3 + l * .35);
            me.setDeltaMovement(v.scale(.82).add(d.scale(top * .18 / l)));
            if (d.x * d.x + d.z * d.z > .5) me.setYRot(rotlerp(me.getYRot(), (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90, 12));
        }
    }

    /** Hops towards the point and rests a moment after each hop. */
    static final class Hop extends MoveControl {
        private int rest;

        Hop(WkMob mob) {
            super(mob);
        }

        @Override
        public void tick() {
            mob.setZza(0);
            mob.setSpeed(0);
            if (mob.onGround() && rest > 0) rest--;
            if (operation != Operation.MOVE_TO) return;
            operation = Operation.WAIT;
            double x = wantedX - mob.getX(), z = wantedZ - mob.getZ(), l = Math.sqrt(x * x + z * z);
            if (l < .3) return;
            mob.setYRot(rotlerp(mob.getYRot(), (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90, 30));
            if (!mob.onGround() || rest > 0) return;
            rest = 3 + mob.getRandom().nextInt(5);
            double v = Math.min(.34 * speedModifier * ((WkMob) mob).def().speed, l * .2 + .05);
            // A peaceful one never jumps over an edge: shorter, or not at all.
            if (((WkMob) mob).def().mood.matches("calm|shy")) while (v > 0 && !((WkMob) mob).mind.lands(x / l, z / l, v * 9)) v -= .06;
            if (v <= 0) return;
            mob.setDeltaMovement(x / l * v, wantedY > mob.getY() + .8 ? .56 : .42, z / l * v);
            mob.hasImpulse = true;
        }
    }
}
