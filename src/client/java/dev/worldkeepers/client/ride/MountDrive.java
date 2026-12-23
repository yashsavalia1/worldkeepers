package dev.worldkeepers.client.ride;

import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.ride.Kind;
import dev.worldkeepers.ride.Mount;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** The reins. One rider per client, so one set of numbers. */
final class MountDrive {
    /** Ticks of its move that are left, and how far Jump is wound up, 0 to 1. */
    static int breath;
    static float charge;
    private static Mount last;
    private static boolean jump;
    private static int air, cool, rush, stuck, bounce, hold, steps;
    private static double peak;

    private MountDrive() {}

    static void drive(Mount m, Player rider) {
        if (!(rider instanceof LocalPlayer p)) return;
        Kind k = m.kind();
        if (m != last) {
            last = m;
            breath = k.breath();
            charge = cool = rush = stuck = bounce = hold = air = 0;
            jump = p.input.jumping;
            peak = 0;
        }
        boolean now = p.input.jumping, pressed = now && !jump, let = !now && jump;
        jump = now;
        if (cool > 0) cool--;
        boolean water = m.isInWater(), on = m.onGround();
        Vec3 wish = Motion.wish(p), v = m.getDeltaMovement(), ahead = Vec3.directionFromRotation(0, m.getYRot());
        double g = .08 * Mth.clamp(p.getAttributeValue(Attributes.GRAVITY) / .08, .1, 1.5);
        double speed = k.speed * (p.input.forwardImpulse < 0 ? .5 : 1), grip = on ? wish == Vec3.ZERO ? .2 : .13 : .05;
        Vec3 h = new Vec3(v.x, 0, v.z);
        double y = on ? -.12 : v.y;
        boolean act = m.acts(), landed = on && air > 3;
        if (landed) thud(m, p);

        if (k == Kind.GOOSE) {
            double top = surface(m);
            if (top > -99 && v.y <= .05) {
                // Wet feet, dry goose.
                y = Mth.clamp((top - m.getY()) * .5, -.2, .35);
                on = true;
                if (h.lengthSqr() > .04) for (int i = 0; i < 3; i++) p.level().addParticle(ParticleTypes.SPLASH, m.getRandomX(.6), top + .1, m.getRandomZ(.6), 0, .1, 0);
            }
        } else if (water) {
            speed *= .6;
            grip = .08;
            y = m.getFluidHeight(FluidTags.WATER) > .8 ? Math.min(v.y + .05, .16) : v.y - .02;
        }
        air = on || water ? 0 : air + 1;
        if (!on && !water) y = (v.y - g) * .98;

        switch (k) {
            case GOOSE -> {
                if (pressed && on) {
                    y = .6;
                    if (cool == 0) {
                        cool = 60;
                        RideClient.send("move", "", 0, Vec3.ZERO);
                    }
                }
                if (now && !on && y < -.1) y = Math.max(y, -.24);
            }
            case STOVE -> {
                if (pressed && cool == 0) {
                    rush = 17;
                    cool = 55;
                    act = true;
                    RideClient.send("move", "", 0, Vec3.ZERO);
                } else if (pressed && on) y = .5;
                if (rush > 0) {
                    h = ahead.scale(1.2);
                    speed = 1.2;
                    if (--rush == 0) act = false;
                }
            }
            case SNAIL -> {
                if (pressed && on) y = .52;
                act = !on && !water && now && air > 3;
                if (act) {
                    double warm = Motion.warmth(m);
                    y = warm > 0 ? Math.min(v.y + warm, .6) : Math.max(Math.min(v.y, .3) - g * .3, -.1);
                    speed = .84;
                    grip = .06;
                }
            }
            case BED -> {
                if (on && now) {
                    y = .5 + Math.min(4, bounce) * .13;
                    bounce++;
                    Motion.sound(p, "sfx.boing", .4f, .8f + Math.min(4, bounce) * .12f);
                } else if (on) bounce = 0;
                speed *= 1 + Math.min(4, bounce) * .07;
                if (bounce > 0) grip = Math.max(grip, .08);
            }
            case CENTIPEDE -> {
                boolean wall = wish != Vec3.ZERO && hold == 0 && !m.level().noCollision(m, m.getBoundingBox().move(wish.x * .3, .1, wish.z * .3)) && !m.level().noCollision(m, m.getBoundingBox().move(wish.x * .3, 1.7, wish.z * .3)) || act && hold == 0 && touches(m, ahead);
                if (hold > 0) hold--;
                if (wall && (act || m.horizontalCollision)) {
                    act = true;
                    y = p.input.forwardImpulse > 0 ? .34 : p.input.forwardImpulse < 0 ? -.3 : 0;
                    h = ahead.scale(.06);
                    speed = 0;
                    steps = 8;
                    if (pressed) {
                        h = ahead.scale(-.6);
                        y = .5;
                        hold = 12;
                        act = false;
                    }
                } else {
                    // Over the edge with all twenty-four feet.
                    if (act) y = .5;
                    act = false;
                    if (steps > 0 && --steps > 0 && !on) h = ahead.scale(.4);
                    if (pressed && on) y = .55;
                }
            }
            case HARE -> {
                if (now && on) {
                    charge = Math.min(1, charge + .055f);
                    speed *= 1 - charge * .7;
                    if (charge == 1 && hold++ == 0) Motion.sound(p, "sfx.ready", .6f, 1.2f);
                } else if (let && on || charge > 0 && !on) {
                    y = .55 + charge * 1.15;
                    h = h.add(ahead.scale(charge * .7));
                    peak = charge;
                    act = true;
                    Motion.sound(p, "sfx.boing", .8f, 1.2f - charge * .5f);
                    charge = hold = 0;
                }
                if (!on) {
                    speed = Math.max(speed, .55 + peak * .5);
                    if (act) y += g * .25;
                }
                if (landed && act) {
                    act = false;
                    RideClient.send("move", "", (int) (peak * 100), Vec3.ZERO);
                    peak = 0;
                }
            }
            case SEVEN -> {
                if (now && !act) {
                    act = true;
                    hold = 0;
                    h = h.add(ahead.scale(.25));
                    RideClient.send("move", "", 0, Vec3.ZERO);
                    Motion.sound(p, "sfx.gear", .8f, .7f);
                } else if (!now && act) {
                    act = false;
                    Motion.sound(p, "sfx.gear", .8f, 1.1f);
                }
                if (act) {
                    if (++hold % 10 == 0) RideClient.send("move", "", 1, Vec3.ZERO);
                    if (m.horizontalCollision && h.length() < .12 && hold > 3) h = ahead.scale(-.5);
                    boolean down = m.getY() < m.yo - .02;
                    h = h.add(wish.scale(.026)).scale(on ? .985 : .998);
                    if (down && on && h.lengthSqr() > .01) h = h.add(h.normalize().scale(.045));
                    if (h.length() > 1.6) h = h.normalize().scale(1.6);
                    speed = 0;
                    grip = 0;
                }
            }
            case MOTH -> {
                if (pressed && breath > 20 && !act) {
                    act = true;
                    y = .5;
                    hold = 0;
                    Motion.sound(p, "sfx.whoosh", 1, .7f);
                }
                if (act) {
                    hold++;
                    breath--;
                    Vec3 to = p.getLookAngle().scale(p.input.forwardImpulse > 0 ? .86 : 0).add(wish.scale(p.input.forwardImpulse > 0 ? 0 : .3)).add(0, now ? .3 : 0, 0);
                    Vec3 f = v.lerp(to, .1);
                    h = new Vec3(f.x, 0, f.z);
                    y = f.y;
                    speed = 0;
                    grip = 0;
                    if (hold % 8 == 0) Motion.sound(p, "sfx.whoosh", .25f, .6f);
                    if (breath <= 0 || on && hold > 12) act = false;
                } else if (!on) {
                    y = Math.max(y, -.16);
                    speed = .6;
                }
            }
            case SEAT -> {
                if (pressed && on) y = .5;
                boolean over = !on && now && breath > 0 && (act || v.y < .12);
                if (over && !act) Motion.sound(p, "sfx.page", 1, .7f);
                act = over;
                if (act) {
                    breath--;
                    y = 0;
                    speed = .86;
                    grip = .12;
                }
            }
        }
        if (k.breath() > 0 && on) breath = Math.min(k.breath(), breath + 4);
        if (grip > 0) h = h.lerp(wish.scale(speed), grip);

        // Two steps high it walks up by itself. Anything else gets a hop, so that nobody hangs on a corner.
        stuck = on && wish != Vec3.ZERO && m.horizontalCollision && Math.hypot(m.getX() - m.xo, m.getZ() - m.zo) < .05 && !act ? stuck + 1 : 0;
        if (stuck > 7) {
            y = .78;
            stuck = 0;
        }
        m.mine = act;
        if (m.tickCount % 5 == 0 || act != sent) RideClient.send("act", "", act ? 1 : 0, Vec3.ZERO);
        sent = act;
        Vec3 to = new Vec3(h.x, y, h.z);
        m.setDeltaMovement(to);
        m.move(MoverType.SELF, to);
        if (k == Kind.SEVEN && act && m.horizontalCollision && h.length() > .35) bounce(m, p, h);
        m.calculateEntityAnimation(false);
        m.resetFallDistance();
        steps(m, p, on);
    }

    private static boolean sent;

    private static boolean touches(Mount m, Vec3 dir) {
        return !m.level().noCollision(m, m.getBoundingBox().move(dir.x * .4, 0, dir.z * .4));
    }

    /** Height of the water under or around the feet, -100 without. */
    private static double surface(Mount m) {
        for (double dy : new double[]{1, 0, -.35}) {
            BlockPos c = BlockPos.containing(m.getX(), m.getY() + dy, m.getZ());
            var f = m.level().getFluidState(c);
            if (f.is(FluidTags.WATER)) return c.getY() + f.getHeight(m.level(), c);
        }
        return -100;
    }

    private static void bounce(Mount m, LocalPlayer p, Vec3 before) {
        Vec3 d = m.getDeltaMovement();
        m.setDeltaMovement(d.x == 0 ? -before.x * .7 : before.x, d.y, d.z == 0 ? -before.z * .7 : before.z);
        Motion.sound(p, "sfx.clang", .7f, .8f + p.getRandom().nextFloat() * .3f);
        dev.worldkeepers.client.ClientFx.shake(.6f, 5);
    }

    private static void thud(Mount m, LocalPlayer p) {
        double fall = Math.min(1, air / 40.0);
        p.playSound(Sounds.get("sfx.thud"), .3f + (float) fall * .5f, 1.1f - (float) fall * .4f);
        if (fall > .3) dev.worldkeepers.client.ClientFx.shake((float) fall, 6);
    }

    private static double walked;

    /** One footfall for every stride, in the voice of what it is made of. */
    private static void steps(Mount m, LocalPlayer p, boolean on) {
        if (!on || m.acts()) return;
        walked += Math.hypot(m.getX() - m.xo, m.getZ() - m.zo);
        if (walked < 1.9) return;
        walked = 0;
        String s = switch (m.kind()) {
            case STOVE, SEVEN -> "sfx.hit_metal";
            case BED -> "sfx.hit_wood";
            case CENTIPEDE -> "sfx.hit_bone";
            case SEAT -> "sfx.coin";
            case SNAIL -> "sfx.splat";
            default -> "sfx.hit_soft";
        };
        p.playSound(Sounds.get(s), .16f, .75f + p.getRandom().nextFloat() * .2f);
    }
}
