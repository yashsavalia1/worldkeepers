package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** What the bosses of the museum leave behind, and an umbrella. */
final class MuseumRelics {
    private static final int BRASS = 0xFFD98A, RED = 0xB0303F, EMBER = 0xFF9A2E, TEA = 0xF3D98B, SLIP = 0xE8C33B, RAIN = 0xBFD6D9;

    private MuseumRelics() {}

    static void init() {
        Relic.add("museum:do_not_touch", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 mid = Blows.spot(p, 20);
                Vis.disc(p.serverLevel(), mid.add(0, .06, 0), 4, BRASS, 100);
                for (int i = 0; i < 4; i++) {
                    float yaw = i * 90;
                    Vec3 post = mid.add(i % 2 == 0 ? 3.5 : -3.5, 0, i < 2 ? 3.5 : -3.5), side = Vec3.directionFromRotation(0, yaw).scale(3.5);
                    Vis.pillar(p.serverLevel(), post, .3f, 1.4f, BRASS, 100);
                    Vis.wall(p.serverLevel(), mid.add(side), yaw, 7, 1.1f, RED, 100);
                }
                Blows.say(p, mid.add(0, 2.4, 0), "MIND THE ROPE", BRASS, 1.2f);
                sound(p, mid, "sfx.gate_open", 1.4f);
                Blows.repeat(p, 25, 4, (o, n) -> {
                    for (LivingEntity e : Blows.around(o, mid, 5.5)) {
                        Vec3 d = e.position().subtract(mid);
                        if (Math.max(Math.abs(d.x), Math.abs(d.z)) < 2.4) continue;
                        Blows.push(e, new Vec3(-d.x, 0, -d.z).normalize().scale(.55).add(0, .1, 0));
                        if (n % 3 == 0) Blows.hurt(o, e, Blows.power(s) * .6f);
                    }
                });
                return true;
            }
        });
        Relic.add("museum:later_than_it_was", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = p.position();
                float health = p.getHealth();
                var where = p.level().dimension();
                Vis.disc(p.serverLevel(), at.add(0, .06, 0), 1.2f, BRASS, 80);
                Blows.say(p, at.add(0, 2.4, 0), "TICK", BRASS, 1);
                Blows.repeat(p, 4, 20, (o, n) -> sound(o, o.position(), "sfx.clock_tick", 1 + n * .1f));
                Blows.later(p, 80, o -> {
                    if (o.level().dimension() != where) return;
                    o.teleportTo(at.x, at.y, at.z);
                    o.resetFallDistance();
                    o.setHealth(Math.max(o.getHealth(), Math.min(health, o.getMaxHealth())));
                    strike(o, s, at, 5, 3, "AS IT WAS");
                });
                return true;
            }

            @Override
            public void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {
                if (Blows.count(p, "hour", 4) >= 4) strike(p, s, at, 6, 1.5f, "DONG");
            }
        });
        Relic.add("museum:second_helping", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 sun = Blows.spot(p, 26).add(0, 3, 0);
                Vis.orb(p.serverLevel(), sun, 1.3f, 0x1C1512, 80);
                Vis.orb(p.serverLevel(), sun, 1.7f, EMBER, 80);
                sound(p, sun, "sfx.rumble", 1.3f);
                Blows.repeat(p, 19, 4, (o, n) -> {
                    if (n % 4 == 0) Vis.ring(o.serverLevel(), sun.add(0, -2.8, 0), 7 - n * .25f, EMBER, 10);
                    for (LivingEntity e : Blows.around(o, sun, 9)) {
                        Vec3 d = sun.add(0, -2, 0).subtract(e.position());
                        if (d.lengthSqr() > 2) Blows.push(e, d.normalize().scale(.32));
                        if (n % 5 == 0) Blows.spell(o, e, Blows.power(s) * .5f);
                    }
                });
                Blows.later(p, 80, o -> {
                    Blows.around(o, sun, 6).forEach(e -> Blows.spell(o, e, Blows.power(s) * 4));
                    Vis.ring(o.serverLevel(), sun.add(0, -2.8, 0), 7, EMBER, 14);
                    Blows.say(o, sun, "FULL", EMBER, 1.6f);
                    Blows.feel(o, sun, 3, true);
                    sound(o, sun, "sfx.fire", .7f);
                });
                return true;
            }
        });
        Relic.add("museum:one_more_cup", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = Blows.spot(p, 20);
                Shot pot = Blows.shot(p, s, Shot.ITEM, TEA, 1.4f, 0, 1, 0);
                pot.item(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("museum:good_teapot"))));
                pot.ghost = true;
                Vec3 from = p.getEyePosition();
                pot.setPos(from);
                pot.fly(at.subtract(from).scale(1 / 14.0));
                pot.gravity(0);
                pot.onTick = now -> {
                    if (now.tickCount >= 14) now.discard();
                };
                Blows.fly(p, s, pot);
                Blows.later(p, 14, o -> {
                    Vis.disc(o.serverLevel(), at.add(0, .06, 0), 4.5f, TEA, 120);
                    Blows.say(o, at.add(0, 2, 0), "DO SIT DOWN", TEA, 1.2f);
                    sound(o, at, "sfx.shatter", 1.4f);
                    Blows.repeat(o, 12, 10, (q, n) -> {
                        for (LivingEntity e : Blows.around(q, at, 4.5)) {
                            Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 4);
                            if (n % 4 == 0) Blows.stun(e, 15);
                            Blows.spell(q, e, Blows.power(s) * .35f);
                        }
                        for (ServerPlayer f : q.serverLevel().players()) if (f.position().distanceToSqr(at) < 20) f.heal(1);
                    });
                });
                return true;
            }
        });
        Relic.add("museum:one_valley", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                var all = Blows.cone(p, 9, 110);
                float power = Blows.power(s);
                List<Mob> taken = new ArrayList<>();
                for (LivingEntity e : all) {
                    if (e instanceof Mob m && taken.size() < 8 && m.getBbWidth() < 2.5 && !(m instanceof WitherBoss) && !(m instanceof WkMob w && w.def().boss())) taken.add(m);
                    else {
                        Blows.hurt(p, e, power * 4);
                        Blows.stun(e, 15);
                        Blows.say(p, Blows.top(e), "TOO LARGE", SLIP, 1);
                    }
                }
                Vec3 mid = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5));
                Vis.disc(p.serverLevel(), mid.add(0, .06, 0), 4.5f, SLIP, 16);
                Blows.say(p, mid.add(0, 3, 0), taken.isEmpty() ? "NOTHING TO COLLECT" : "ACQUIRED", SLIP, 1.4f);
                sound(p, mid, "sfx.whoosh", 1.4f);
                for (Mob m : taken) {
                    Vis.pillar(p.serverLevel(), m.position(), 1, 3, SLIP, 10);
                    m.stopRiding();
                    Blows.stun(m, HELD + 10);
                    var size = m.getAttribute(Attributes.SCALE);
                    if (size != null) size.addOrUpdateTransientModifier(new AttributeModifier(SMALL, -.85, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
                // Not Blows.later: they have to come back even when the player does not.
                List<Vec3> from = taken.stream().map(Mob::position).toList();
                if (!taken.isEmpty()) Sched.repeat(HELD, 1, t -> {
                    boolean there = p.isAlive() && !p.hasDisconnected() && taken.stream().allMatch(m -> m.level() == p.level());
                    if (!there || t == HELD - 1) putBack(p, s, power, taken, from, there);
                    else for (int k = 0; k < taken.size(); k++) {
                        Mob m = taken.get(k);
                        if (m.isRemoved() || !m.getAttribute(Attributes.SCALE).hasModifier(SMALL)) continue;
                        double a = t * .12 + k * Math.PI * 2 / taken.size();
                        m.teleportTo(p.getX() + Math.cos(a) * 1.1, p.getEyeY() + .35, p.getZ() + Math.sin(a) * 1.1);
                        m.setDeltaMovement(Vec3.ZERO);
                        m.resetFallDistance();
                    }
                });
                return true;
            }
        });
        Relic.add("museum:left_umbrella", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                for (LivingEntity e : Blows.around(p, p.position(), 5)) {
                    Blows.push(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.2).add(0, .35, 0));
                    Blows.hurt(p, e, Blows.power(s) * 1.5f);
                }
                Vis.ring(p.serverLevel(), p.position().add(0, 1, 0), 5, RAIN, 12);
                Blows.say(p, p.position().add(0, 2.6, 0), "FWUMP", RAIN, 1.3f);
                sound(p, p.position(), "sfx.whoosh", 1.3f);
                Blows.fling(p, p.getLookAngle().multiply(.6, 0, .6).add(0, 1.15, 0), true);
                Blows.effect(p, MobEffects.SLOW_FALLING, 120, 0);
                return true;
            }

            @Override
            public float hurt(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
                return source.getDirectEntity() != source.getEntity() ? amount * .7f : amount;
            }
        });
    }

    private static void strike(ServerPlayer p, ItemStack s, Vec3 at, double radius, float times, String word) {
        for (LivingEntity e : Blows.around(p, at, radius)) {
            Blows.hurt(p, e, Blows.power(s) * times);
            Blows.stun(e, 35);
        }
        Vis.ring(p.serverLevel(), at.add(0, .1, 0), (float) radius, BRASS, 14);
        Blows.say(p, at.add(0, 2, 0), word, BRASS, 1.5f);
        Blows.feel(p, at, 2, true);
        sound(p, at, "sfx.clock_strike", .8f);
    }

    private static void sound(ServerPlayer p, Vec3 at, String name, float pitch) {
        Museum.sound(p.serverLevel(), at, name, pitch);
    }

    private static final int HELD = 60;
    private static final ResourceLocation SMALL = ResourceLocation.fromNamespaceAndPath("worldkeepers", "collected");

    private static void putBack(ServerPlayer p, ItemStack s, float power, List<Mob> taken, List<Vec3> from, boolean there) {
        Vec3 at = there ? Blows.spot(p, 14) : null;
        boolean any = false;
        for (int k = 0; k < taken.size(); k++) {
            Mob m = taken.get(k);
            var size = m.getAttribute(Attributes.SCALE);
            if (size == null || !size.hasModifier(SMALL)) continue;
            size.removeModifier(SMALL);
            if (m.isRemoved()) continue;
            Vec3 to = from.get(k);
            for (int h = 7; there && h >= 0; h--) {
                Vec3 v = at.add(Math.cos(k * 2.4) * .3 * k, h + .1, Math.sin(k * 2.4) * .3 * k);
                if (!m.level().noCollision(m, m.getDimensions(m.getPose()).makeBoundingBox(v))) continue;
                to = v;
                break;
            }
            m.teleportTo(to.x, to.y, to.z);
            m.resetFallDistance();
            Blows.push(m, new Vec3(0, -.8, 0));
            any = true;
        }
        if (!there || !any) return;
        Blows.say(p, at.add(0, 4, 0), "RETURNED WITH THANKS", SLIP, 1.3f);
        Blows.later(p, 9, o -> {
            for (Mob m : taken) if (m.isAlive() && m.level() == o.level()) Blows.hurt(o, m, power * 5);
            Vis.ring(o.serverLevel(), at.add(0, .1, 0), 5, SLIP, 12);
            Blows.feel(o, at, 3, true);
            sound(o, at, "sfx.slam", .8f);
        });
    }
}
