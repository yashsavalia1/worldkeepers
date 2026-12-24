package dev.worldkeepers.client.ride;

import dev.worldkeepers.client.combat.Jumps;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.ride.Mount;
import dev.worldkeepers.ride.Physics;
import dev.worldkeepers.ride.Ride;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The player's own body. All of it happens here at once, the server only hears about it, so 100 ms of line are not felt. */
final class Motion {
    static String mode = "";
    static int age;
    /** What the camera adds: roll in degrees, and how fast the world rushes by, 0 to 1. */
    static float tilt, tiltO, rush, rushO;
    /** Warm air under the wing right now. */
    static double rise;
    static int flaps, cooldown;
    static Vec3 anchor = Vec3.ZERO;
    static int target;

    private static final int ROLL = 9, COOLDOWN = 20;
    private static Vec3 dir = Vec3.ZERO, wall = Vec3.ZERO, lastWall = Vec3.ZERO, vel = Vec3.ZERO;
    private static boolean jump, sneak, sprint, airDodge, zip;
    private static int air, noLedge, mantle, forward, held, blocked, tapDir = -1, tapAge, warm;
    private static double length, top;
    private static final boolean[] keys = new boolean[4];

    private Motion() {}

    static void reset() {
        mode = "";
        airDodge = false;
        tilt = tiltO = rush = rushO = 0;
        mantle = cooldown = 0;
        target = 0;
    }

    static Vec3 rolling() {
        return dir;
    }

    private static int glider() {
        return Keeper.local.getCompound("ride").getInt("glider");
    }

    private static void set(LocalPlayer p, String now) {
        if (now.equals(mode)) return;
        mode = now;
        age = 0;
        if (!now.equals("roll") && !now.equals("swing")) RideClient.send("mode", now, 0, dir);
    }

    static void sound(LocalPlayer p, String id, float volume, float pitch) {
        p.playSound(Sounds.get(id), volume, pitch);
    }

    /** Where the keys point, flat, length 0 or 1. */
    static Vec3 wish(LocalPlayer p) {
        Vec3 v = new Vec3(p.input.leftImpulse, 0, p.input.forwardImpulse);
        return v.lengthSqr() < .01 ? Vec3.ZERO : v.normalize().yRot(-p.getYRot() * Mth.DEG_TO_RAD);
    }

    private static Vec3 look(LocalPlayer p) {
        return Vec3.directionFromRotation(0, p.getYRot());
    }

    // --- keys ---------------------------------------------------------------------------------------------------------

    /** Once a tick before the body moves, also while riding or swimming. */
    static void tick(Minecraft mc, LocalPlayer p) {
        tiltO = tilt;
        rushO = rush;
        age++;
        tapAge++;
        if (cooldown > 0) cooldown--;
        if (noLedge > 0) noLedge--;
        if (warm > 0) warm--;
        float lean = 0, fast = 0;
        double speed = p.getDeltaMovement().length();
        switch (mode) {
            case "glide" -> {
                lean = Mth.clamp(Mth.wrapDegrees(p.getYRot() - p.yRotO) * 1.1f, -14, 14);
                fast = (float) Mth.clamp((speed - .4) / 1.4, 0, 1);
            }
            // The hook leaves the view alone.
            case "swing" -> {}
            case "roll" -> lean = (float) dir.dot(look(p).yRot(-Mth.HALF_PI)) * 7;
            case "slide" -> {
                lean = -3;
                fast = .35f;
            }
            default -> {
                if (p.getVehicle() instanceof Mount m) fast = (float) Mth.clamp((m.getDeltaMovement().length() - .6) / 1.2, 0, .8);
            }
        }
        tilt += (lean - tilt) * .25f;
        rush += (fast - rush) * .2f;
        if (mc.screen != null || p.isSpectator()) return;
        boolean dodge = RideClient.DODGE.consumeClick();
        while (RideClient.DODGE.consumeClick()) dodge = true;
        if (!dodge) dodge = tapped(p);
        if (dodge) dodge(p);
        hookKey(p);
    }

    /** Left, back or right twice. Forward twice is the game's own sprint. */
    private static boolean tapped(LocalPlayer p) {
        boolean[] now = {p.input.up, p.input.left, p.input.down, p.input.right};
        boolean hit = false;
        for (int i = 0; i < 4; i++) {
            if (now[i] && !keys[i]) {
                hit |= i > 0 && tapDir == i && tapAge <= 5;
                tapDir = hit ? -1 : i;
                tapAge = 0;
            }
            keys[i] = now[i];
        }
        return hit;
    }

    private static boolean free(LocalPlayer p) {
        return !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying() && !p.isInLava() && !p.isSleeping() && p.isAlive();
    }

    private static void dodge(LocalPlayer p) {
        if (!free(p) || cooldown > 0 || p.isInWater() || mode.equals("hang")) return;
        if (!p.onGround()) {
            if (airDodge) return;
            airDodge = true;
        }
        dir = wish(p);
        if (dir == Vec3.ZERO) dir = look(p).scale(-1);
        vel = dir.scale(p.onGround() ? .66 : .56);
        cooldown = COOLDOWN;
        mode = "roll";
        age = 0;
        RideClient.send("dodge", "", 0, dir);
        sound(p, "sfx.dodge", .8f, .95f + p.getRandom().nextFloat() * .1f);
        for (int i = 0; i < 8; i++) p.level().addParticle(ParticleTypes.POOF, p.getX(), p.getY() + .1, p.getZ(), -dir.x * .1 + p.getRandom().nextGaussian() * .03, .02, -dir.z * .1 + p.getRandom().nextGaussian() * .03);
    }

    // --- the hook -----------------------------------------------------------------------------------------------------

    private static void hookKey(LocalPlayer p) {
        boolean down = RideClient.HOOK.isDown(), press = false;
        while (RideClient.HOOK.consumeClick()) press = true;
        if (mode.equals("swing")) {
            held = down ? held + 1 : held;
            if (!down && held > RideClient.tap() && !zip) release(p, false);
            else if (!down) zip = true;
            else if (press && age > 3) release(p, false);
            return;
        }
        if (!press && down) RideClient.letGo(RideClient.HOOK);
        if (!press || !free(p) || cooldown > 12) return;
        if (Keeper.local.getCompound("ride").getInt("hook") < 1) {
            p.displayClientMessage(Component.literal("You wear no hook. " + dev.worldkeepers.client.ui.AbilitiesPage.how("hook", 0)), true);
            return;
        }
        throwIt(p);
    }

    /** The middle first, then a ring around it: a near miss at a gutter still holds. */
    private static void throwIt(LocalPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        EntityHitResult who = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p.level(), p, eye, eye.add(look.scale(Ride.REACH)), p.getBoundingBox().expandTowards(look.scale(Ride.REACH)).inflate(1), Ride::holds, .4f);
        BlockHitResult hit = ray(p, eye, look);
        if (who != null && (hit == null || who.getLocation().distanceToSqr(eye) < hit.getLocation().distanceToSqr(eye) + 1)) {
            Entity e = who.getEntity();
            attach(p, e.getBoundingBox().getCenter(), e.getId());
            if (!Ride.heavy(e)) held = -99;
            return;
        }
        for (int ring = 1; hit == null && ring <= 3; ring++) for (int i = 0; hit == null && i < 8; i++) {
            double a = Math.PI / 4 * i, r = ring * 2.2;
            hit = ray(p, eye, Vec3.directionFromRotation(p.getXRot() - (float) (Math.sin(a) * r), p.getYRot() + (float) (Math.cos(a) * r)));
        }
        if (hit == null) {
            sound(p, "sfx.deny", .4f, 1.4f);
            p.displayClientMessage(Component.literal("Nothing to hold on to within " + (int) Ride.REACH + " blocks."), true);
            return;
        }
        attach(p, hit.getLocation(), 0);
    }

    private static BlockHitResult ray(LocalPlayer p, Vec3 eye, Vec3 dir) {
        BlockHitResult h = p.level().clip(new ClipContext(eye, eye.add(dir.scale(Ride.REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return h.getType() == HitResult.Type.MISS ? null : h;
    }

    private static void attach(LocalPlayer p, Vec3 at, int entity) {
        anchor = at;
        target = entity;
        length = at.distanceTo(p.getEyePosition());
        held = 0;
        blocked = 0;
        zip = false;
        mode = "swing";
        age = 0;
        RideClient.send("hook", "", entity, at);
        sound(p, "sfx.dash", .6f, 1.5f);
    }

    static void release(LocalPlayer p, boolean hop) {
        if (!mode.equals("swing")) return;
        set(p, "");
        RideClient.send("mode", "", 0, Vec3.ZERO);
        Vec3 v = p.getDeltaMovement().scale(1.06);
        p.setDeltaMovement(hop ? new Vec3(v.x * .75, Math.max(.46, v.y), v.z * .75) : v);
        airDodge = false;
        lastWall = Vec3.ZERO;
        cooldown = Math.max(cooldown, 4);
        target = 0;
        sound(p, "sfx.whoosh", .4f, 1.3f);
    }

    // --- moving -------------------------------------------------------------------------------------------------------

    /** In place of the game's own movement. False: the game does it. */
    static boolean travel(LocalPlayer p) {
        boolean jumpNow = p.input.jumping, sneakNow = p.input.shiftKeyDown, jumped = jumpNow && !jump, ducked = sneakNow && !sneak, ran = sprint;
        jump = jumpNow;
        sneak = sneakNow;
        sprint = p.isSprinting();
        boolean ground = p.onGround();
        air = ground ? 0 : air + 1;
        if (ground) {
            airDodge = false;
            lastWall = Vec3.ZERO;
        }
        if (!free(p) || p.isInWater() || p.onClimbable()) {
            if (!mode.isEmpty()) set(p, "");
            mantle = 0;
            return false;
        }
        if (mantle > 0) {
            climb(p);
            return true;
        }
        switch (mode) {
            case "roll" -> {
                return roll(p, ground, jumped);
            }
            case "slide" -> {
                return slide(p, ground, jumped, sneakNow);
            }
            case "glide" -> {
                return glide(p, ground, jumped, ducked);
            }
            case "swing" -> {
                return swing(p, jumped, ducked);
            }
            case "hang" -> {
                return hang(p, jumped, ducked);
            }
            default -> {}
        }
        if (ground) {
            if (ducked && ran && p.getDeltaMovement().horizontalDistance() > .1) {
                dir = wish(p) == Vec3.ZERO ? look(p) : wish(p);
                startSlide(p, dir.scale(.52));
                return slide(p, true, false, true);
            }
            return false;
        }
        if (ledge(p)) return hang(p, false, false);
        if (jumped && air > 1) {
            Vec3 away = wall(p);
            if (away != null && away.distanceToSqr(lastWall) > .01) {
                wallJump(p, away);
                return false;
            }
            if (Jumps.jump(p)) return false;
            if (glider() > 0 && !p.getAbilities().mayfly && !chestFlies(p)) {
                open(p);
                return glide(p, false, false, false);
            }
        }
        return false;
    }

    private static boolean chestFlies(LocalPlayer p) {
        return p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof net.minecraft.world.item.ElytraItem;
    }

    private static double weight(LocalPlayer p) {
        return Mth.clamp(p.getAttributeValue(Attributes.GRAVITY) / .08, .1, 2);
    }


    private static boolean roll(LocalPlayer p, boolean ground, boolean jumped) {
        if (age > ROLL || jumped && ground) {
            set(p, "");
            RideClient.send("mode", "", 0, Vec3.ZERO);
            p.setDeltaMovement(vel.x * .8, p.getDeltaMovement().y, vel.z * .8);
            return false;
        }
        vel = vel.scale(age < 3 ? 1 : .9);
        double y = ground ? -.08 : airDodge ? Math.max(p.getDeltaMovement().y - .05 * weight(p), -.6) : p.getDeltaMovement().y - .08 * weight(p);
        Vec3 v = new Vec3(vel.x, y, vel.z);
        p.setDeltaMovement(v);
        p.move(MoverType.SELF, v);
        p.calculateEntityAnimation(false);
        return true;
    }

    private static void startSlide(LocalPlayer p, Vec3 v) {
        vel = new Vec3(v.x, 0, v.z);
        dir = vel.normalize();
        set(p, "slide");
        sound(p, "sfx.whoosh", .5f, 1.2f);
    }

    private static boolean slide(LocalPlayer p, boolean ground, boolean jumped, boolean down) {
        // A sneaking body stops at every edge, on the server too. A sliding one must not.
        p.input.shiftKeyDown = false;
        double s = vel.horizontalDistance();
        if (jumped && ground) {
            set(p, "");
            p.setDeltaMovement(vel.x * 1.12, .46, vel.z * 1.12);
            sound(p, "sfx.dash", .4f, 1.4f);
            p.move(MoverType.SELF, p.getDeltaMovement());
            return true;
        }
        if (s < .2 || age > 6 && !down || !ground && air > 6 || p.horizontalCollision && age > 1) {
            set(p, "");
            p.setDeltaMovement(vel.x, p.getDeltaMovement().y, vel.z);
            return false;
        }
        boolean downhill = p.getY() < p.yo - .01;
        vel = vel.scale(downhill ? 1.03 : .962).add(wish(p).scale(.012));
        if (vel.length() > 1.1) vel = vel.normalize().scale(1.1);
        Vec3 v = new Vec3(vel.x, ground ? -.3 : p.getDeltaMovement().y - .08 * weight(p), vel.z);
        p.setDeltaMovement(v);
        p.move(MoverType.SELF, v);
        p.calculateEntityAnimation(false);
        BlockState under = p.level().getBlockState(p.getOnPos());
        if (ground && !under.isAir()) for (int i = 0; i < 2; i++) p.level().addParticle(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), p.getX(), p.getY() + .1, p.getZ(), -vel.x * 3, 1.2, -vel.z * 3);
        return true;
    }

    // --- walls and ledges ---------------------------------------------------------------------------------------------

    /** Away from the wall within reach, or null. Fences and the like count, thin air at the feet does not. */
    private static Vec3 wall(LocalPlayer p) {
        AABB b = p.getBoundingBox().deflate(0, .3, 0);
        Vec3 wish = wish(p), best = null;
        double most = -2;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Vec3 n = Vec3.atLowerCornerOf(d.getNormal());
            double score = n.dot(wish == Vec3.ZERO ? look(p) : wish);
            if (score > most && !p.level().noCollision(p, b.move(n.scale(.3)))) {
                most = score;
                best = n.scale(-1);
            }
        }
        return best;
    }

    private static void wallJump(LocalPlayer p, Vec3 away) {
        Vec3 v = p.getDeltaMovement(), along = v.subtract(away.scale(v.dot(away))).multiply(1, 0, 1), wish = wish(p);
        p.setDeltaMovement(along.scale(1.05).add(away.scale(.36)).add(wish.scale(.08)).add(0, .52 / Math.sqrt(Math.max(.5, weight(p))) * Math.min(1, weight(p) + .3), 0));
        lastWall = away;
        air = 1;
        airDodge = false;
        noLedge = 4;
        p.resetFallDistance();
        RideClient.send("wall", "", 0, away);
        sound(p, "sfx.hit_soft", .7f, 1.4f);
        tilt += (float) away.dot(look(p).yRot(-Mth.HALF_PI)) * 5;
    }

    /** True when the hands found an edge. */
    private static boolean ledge(LocalPlayer p) {
        if (noLedge > 0 || sneak || p.getDeltaMovement().y > .06 || p.input.forwardImpulse <= 0 || p.isUsingItem() || p.getAbilities().mayfly && p.isCreative() && air < 4) return false;
        Direction d = p.getDirection();
        Vec3 n = Vec3.atLowerCornerOf(d.getNormal());
        AABB b = p.getBoundingBox();
        if (p.level().noCollision(p, b.deflate(0, .2, 0).move(n.scale(.22))) || !p.level().noCollision(p, b.expandTowards(0, -.6, 0))) return false;
        double found = -1;
        for (double h = .9; h <= 2.15; h += .125) {
            if (!p.level().noCollision(p, b.move(n.x * .3, h, n.z * .3))) {
                found = -1;
                continue;
            }
            found = h;
            break;
        }
        if (found < 0 || !p.level().noCollision(p, b.move(0, found, 0))) return false;
        // Fine tune: the edge is where the box stops touching.
        while (found > .5 && p.level().noCollision(p, b.move(n.x * .3, found - .05, n.z * .3))) found -= .05;
        top = p.getY() + found;
        wall = n;
        dir = n;
        forward = 0;
        set(p, "hang");
        p.setDeltaMovement(Vec3.ZERO);
        sound(p, "sfx.grab", .5f, 1.2f);
        return true;
    }

    private static boolean hang(LocalPlayer p, boolean jumped, boolean ducked) {
        p.resetFallDistance();
        forward = p.input.forwardImpulse > 0 ? forward + 1 : 0;
        if (ducked || p.input.forwardImpulse < 0 && age > 3) {
            set(p, "");
            noLedge = 12;
            return false;
        }
        if (age > 2 && (jumped || forward > 5)) {
            set(p, "");
            mantle = 14;
            sound(p, "sfx.whoosh", .4f, 1.1f);
            climb(p);
            return true;
        }
        p.input.shiftKeyDown = false;
        p.setDeltaMovement(Vec3.ZERO);
        p.calculateEntityAnimation(false);
        return true;
    }

    /** Hands, elbow, knee: up until the feet are over the edge, then onto it. */
    private static void climb(LocalPlayer p) {
        mantle--;
        double left = top - p.getY();
        Vec3 v = left > .01 ? new Vec3(wall.x * .02, Math.min(left + .02, .24), wall.z * .02) : new Vec3(wall.x * .2, -.02, wall.z * .2);
        p.setDeltaMovement(v);
        p.move(MoverType.SELF, v);
        p.resetFallDistance();
        p.calculateEntityAnimation(false);
        if (left <= .01 && p.onGround() || mantle == 0) {
            mantle = 0;
            p.setDeltaMovement(wall.scale(.16));
        }
    }

    // --- the wing -----------------------------------------------------------------------------------------------------

    private static void open(LocalPlayer p) {
        flaps = Math.min(3, glider());
        Vec3 v = p.getDeltaMovement(), look = look(p);
        double s = Math.max(.42, v.horizontalDistance() + Math.max(0, -v.y) * .35);
        p.setDeltaMovement(look.x * s, Math.max(v.y * .3, -.1) + .16, look.z * s);
        dir = look;
        set(p, "glide");
        sound(p, "sfx.paper", 1, .8f);
    }

    private static boolean glide(LocalPlayer p, boolean ground, boolean jumped, boolean ducked) {
        Vec3 v = p.getDeltaMovement();
        if (ground && age > 1) {
            sound(p, "sfx.paper", .7f, 1.2f);
            set(p, "");
            if (v.horizontalDistance() > .45) {
                startSlide(p, v.multiply(.9, 0, .9));
                return slide(p, true, false, true);
            }
            return false;
        }
        if (ducked) {
            set(p, "");
            sound(p, "sfx.paper", .7f, 1.2f);
            return false;
        }
        if (age % 3 == 0) rise = warmth(p);
        double up = rise * (glider() > 2 ? 1.7 : glider() > 1 ? 1.3 : 1);
        if (rise > 0 && warm == 0) {
            warm = 200;
            RideClient.send("updraft", "", 0, Vec3.ZERO);
            sound(p, "sfx.push", .5f, 1.4f);
        }
        if (jumped && flaps > 0) {
            flaps--;
            v = v.add(look(p).scale(.18)).add(0, Math.max(0, .1 - v.y) + .5, 0);
            RideClient.send("flap", "", 0, Vec3.ZERO);
            sound(p, "sfx.whoosh", .8f, .8f);
        }
        // The fourth step of the world 10 armor climbs twice as fast.
        int wing = glider() == Physics.WINGS && Sets.worn(p, "false_heaven", 4) ? Physics.WINGS + 1 : glider();
        v = Physics.glide(v, p.getXRot(), p.getYRot(), wing, weight(p), v.y < .9 ? up : 0);
        p.setDeltaMovement(v);
        p.move(MoverType.SELF, v);
        p.calculateEntityAnimation(false);
        p.resetFallDistance();
        return true;
    }

    static double warmth(Entity p) {
        return dev.worldkeepers.ride.Ride.warmth(p);
    }

    // --- the rope -----------------------------------------------------------------------------------------------------

    private static boolean swing(LocalPlayer p, boolean jumped, boolean ducked) {
        if (target != 0) {
            Entity e = p.level().getEntity(target);
            if (e == null || !e.isAlive()) {
                release(p, false);
                return false;
            }
            anchor = e.getBoundingBox().getCenter();
            if (!Ride.heavy(e)) {
                // It comes to us. Nothing to do but hold on.
                if (age > 9) release(p, false);
                return false;
            }
        }
        if (jumped && age > 2 || ducked) {
            release(p, jumped);
            return false;
        }
        Vec3 eye = p.getEyePosition(), to = anchor.subtract(eye);
        double dist = to.length();
        boolean reel = zip || target != 0;
        if (dist < (reel ? 2.2 : 1.4) || age > 200) {
            release(p, reel);
            return false;
        }
        if (age % 4 == 0 && target == 0) {
            BlockHitResult h = p.level().clip(new ClipContext(eye, anchor, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            blocked = h.getType() != HitResult.Type.MISS && h.getLocation().distanceTo(anchor) > 1.5 ? blocked + 1 : 0;
            if (blocked > 3) {
                release(p, false);
                return false;
            }
        }
        // Held: a rope that slowly gets shorter. Tapped: a winch.
        length = Math.min(length, reel ? dist : Math.max(3, length - (age < 14 ? .32 : .07)));
        Vec3 v = p.getDeltaMovement();
        if (age == 1 && p.onGround()) v = v.add(0, .42, 0);
        v = Physics.swing(v, to, length, wish(p), reel ? .15 : .045, reel ? .3 : weight(p));
        if (reel) {
            Vec3 n = to.scale(1 / dist);
            v = v.scale(.9).add(n.scale(Math.max(0, v.dot(n)) * .1));
        }
        p.setDeltaMovement(v);
        p.move(MoverType.SELF, v);
        if (p.horizontalCollision && reel) p.move(MoverType.SELF, new Vec3(0, .2, 0));
        p.calculateEntityAnimation(false);
        p.resetFallDistance();
        return true;
    }
}
