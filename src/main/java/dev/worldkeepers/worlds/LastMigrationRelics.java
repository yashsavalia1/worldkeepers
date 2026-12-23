package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What the one-of-a-kind weapons of the Herd Road do. */
final class LastMigrationRelics {
    private static final String P = "last_migration:";
    private static final int RED = 0xC0392B, LAMP = 0xF2C14E, BLUE = 0x50738A, DUST = 0xC79452;

    private LastMigrationRelics() {}

    static void init() {
        Relic.add(P + "back_door", door());
        Relic.add(P + "strike_out", pen());
        Relic.add(P + "toll_bar", bar());
        Relic.add(P + "fourth_wheel", wheel());
        Relic.add(P + "one_lamp_too_many", lamp());
        Relic.add(P + "loose_ends", shears());
        Relic.add(P + "follow_me", bell());
    }

    private static Vec3 flat(ServerPlayer p) {
        return Vec3.directionFromRotation(0, p.getYRot());
    }

    private static void sound(ServerPlayer p, String id, float volume, float pitch) {
        Fx.sound(p.level(), p.position(), Sounds.get("sfx." + id), volume, pitch);
    }

    /** Puts the player there if they fit. */
    private static boolean step(ServerPlayer p, Vec3 to) {
        if (!p.serverLevel().noCollision(p, p.getBoundingBox().move(to.subtract(p.position())))) return false;
        p.teleportTo(p.serverLevel(), to.x, to.y, to.z, p.getYRot(), p.getXRot());
        p.resetFallDistance();
        return true;
    }

    private static Power door() {
        return new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 from = p.position(), dir = flat(p), to = null;
                for (double d = 14; d >= 3 && to == null; d -= 1) {
                    Vec3 q = Blows.ground(p, from.add(dir.scale(d)).add(0, 1.2, 0));
                    if (Math.abs(q.y - from.y) < 5 && step(p, q.add(0, .05, 0))) to = q;
                }
                if (to == null) return false;
                ServerLevel level = p.serverLevel();
                for (Vec3 at : new Vec3[]{from, to}) Vis.wall(level, at, p.getYRot(), 1.6f, 2.6f, BLUE, 26);
                Blows.say(p, to.add(0, 2.4, 0), "KNOCK KNOCK", LAMP, 1.5f);
                sound(p, "hit_wood", 1.2f, .7f);
                Vis.beam(level, from.add(0, 1.1, 0), to.add(0, 1.1, 0), 1.6f, 0xDCE8F0, 12);
                for (LivingEntity e : Blows.line(p, from, to, 2.6)) {
                    Blows.hurt(p, e, Blows.power(s) * 4);
                    Blows.push(e, dir.scale(1.2).add(0, .5, 0));
                }
                return true;
            }

            @Override
            public void parried(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
                Blows.say(p, p.getEyePosition().add(flat(p)), "SLAM!", LAMP, 1.3f);
                for (LivingEntity e : Blows.cone(p, 6, 100)) {
                    Blows.hurt(p, e, Blows.power(s) * 1.2f);
                    Blows.push(e, flat(p).scale(1.3).add(0, .35, 0));
                }
            }
        };
    }

    private static Power pen() {
        return new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 dir = flat(p), from = p.position().add(dir), to = from.add(dir.scale(18));
                ServerLevel level = p.serverLevel();
                sound(p, "crack", 1, 1.4f);
                Blows.repeat(p, 10, 1, (q, i) -> Vis.disc(level, from.add(dir.scale(i * 1.9)).add(0, .1, 0), 1.1f, RED, 24 - i));
                Blows.later(p, 14, q -> {
                    Vis.beam(level, from.add(0, .4, 0), to.add(0, .4, 0), 2.4f, RED, 14);
                    Vis.beam(level, from.add(0, 1.4, 0), to.add(0, 1.4, 0), 1.2f, 0xF4F1E8, 18);
                    Blows.say(q, from.add(dir.scale(8)).add(0, 2.4, 0), "NO SUCH PLACE", RED, 1.8f);
                    Blows.feel(q, from, 3, true);
                    for (LivingEntity e : Blows.line(q, from, to, 2.6)) {
                        Blows.hurt(q, e, Blows.power(s) * 5.5f);
                        Blows.stun(e, 20);
                    }
                });
                return true;
            }

            @Override
            public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                Set<LivingEntity> marked = Blows.keep(p, "struck", HashSet::new);
                marked.removeIf(e -> !e.isAlive());
                if (marked.remove(target)) {
                    Blows.say(p, Blows.top(target), "STRUCK OUT", RED, 1.3f);
                    return damage * 1.6f;
                }
                if (heavy) marked.add(target);
                return damage;
            }
        };
    }

    private static Power bar() {
        return new Power() {
            final Item coin = BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:coin"));

            @Override
            public void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {
                if (Blows.count(p, "toll", 3) < 3 || p.getInventory().clearOrCountMatchingItems(i -> i.is(coin), 1, p.inventoryMenu.getCraftSlots()) < 1) return;
                Keeper.of(p).tag().putInt(P + "toll", Keeper.of(p).tag().getInt(P + "toll") + 1);
                Blows.say(p, at.add(0, 2, 0), "PAID", LAMP, 1.6f);
                Vis.ring(p.serverLevel(), at.add(0, .2, 0), radius + 2, LAMP, 14);
                sound(p, "coin", 1, .8f);
                for (LivingEntity e : Blows.around(p, at, radius + 1.5)) Blows.hurt(p, e, damage);
            }

            @Override
            public void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {
                int owed = Keeper.of(p).tag().getInt(P + "toll");
                if (owed == 0 || dead instanceof WkMob m && m.getTags().contains("lm_line") && !m.contentId().endsWith("loose_nell")) return;
                p.getInventory().placeItemBackInInventory(new ItemStack(coin, owed + 1));
                Keeper.of(p).tag().remove(P + "toll");
                Blows.say(p, Blows.top(dead), "PAID BACK", LAMP, 1.3f);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 dir = flat(p), mid = p.position().add(dir.scale(3)), side = new Vec3(-dir.z, 0, dir.x);
                Blows.say(p, mid.add(0, 3, 0), "NO THROUGH ROAD", RED, 1.6f);
                sound(p, "slam", 1.2f, .8f);
                Blows.repeat(p, 25, 4, (q, i) -> {
                    if (i % 4 == 0) Vis.wall(q.serverLevel(), mid, (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)), 11, 2.4f, i % 8 == 0 ? RED : 0xEDE6D3, 18);
                    for (LivingEntity e : Blows.line(q, mid.subtract(side.scale(5.5)), mid.add(side.scale(5.5)), 2)) {
                        Blows.push(e, dir.scale(1.1).add(0, .3, 0));
                        if (i % 3 == 0) Blows.hurt(q, e, Blows.power(s) * .9f);
                    }
                });
                return true;
            }
        };
    }

    private static Power wheel() {
        return new Power() {
            @Override
            public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
                shot.pierce = 12;
                shot.life = 26;
                shot.onEnd = (b, at) -> Blows.later(p, 1, q -> {
                    Shot back = Blows.shot(q, s, Shot.ITEM, LAMP, shot.size(), shot.damage * .8f, 1.3f, 0);
                    back.item(s);
                    back.setPos(at);
                    back.ghost = true;
                    back.pierce = 12;
                    back.life = 40;
                    back.onTick = w -> {
                        Vec3 way = q.getEyePosition().add(0, -.5, 0).subtract(w.position());
                        if (way.length() < 1.6) w.discard();
                        else w.fly(way.normalize().scale(1.3));
                    };
                    Blows.fly(q, s, back);
                });
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Set<LivingEntity> met = new HashSet<>();
                Blows.say(p, p.position().add(0, 2.4, 0), "MIND THE SPOKES", LAMP, 1.5f);
                sound(p, "step_wood", 1.4f, .8f);
                Blows.repeat(p, 44, 1, (q, i) -> {
                    if (q.isShiftKeyDown()) return;
                    Vec3 d = flat(q);
                    if (i % 2 == 0) Fx.launch(q, new Vec3(d.x * .95, q.horizontalCollision ? .5 : Math.max(-.4, Math.min(.1, q.getDeltaMovement().y)), d.z * .95));
                    q.fallDistance = 0;
                    if (i % 4 == 0) Vis.slash(q.serverLevel(), q.position().add(0, .5, 0), q.getYRot() + 90, 90, i * 24, 1.3f, 330, LAMP, 8);
                    Blows.puff(q, q.position(), Blows.dust(DUST, 1.4f), 3, .3, 0);
                    for (LivingEntity e : Blows.around(q, q.position().add(d), 2.4)) if (met.add(e)) {
                        Blows.hurt(q, e, Blows.power(s) * 3.4f);
                        Blows.push(e, d.scale(1.2).add(0, .6, 0));
                        Blows.say(q, Blows.top(e), "BONK", LAMP, 1.2f);
                    }
                });
                return true;
            }
        };
    }

    private static Power lamp() {
        return new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = Blows.ground(p, Blows.spot(p, 24)).add(0, .1, 0);
                ServerLevel level = p.serverLevel();
                Vis.orb(level, at.add(0, 2.6, 0), .9f, LAMP, 62);
                Blows.say(p, at.add(0, 4, 0), "COME AND SEE", LAMP, 1.4f);
                sound(p, "bell", .8f, 1.5f);
                Blows.repeat(p, 26, 2, (q, i) -> {
                    if (i % 5 == 0) Vis.ring(level, at, 10 - i * .2f, LAMP, 12);
                    for (LivingEntity e : Blows.around(q, at, 11)) {
                        Vec3 way = at.subtract(e.position()).multiply(1, 0, 1);
                        if (way.length() > 1.2) Blows.push(e, way.normalize().scale(.34));
                    }
                });
                Blows.later(p, 56, q -> {
                    Blows.say(q, at.add(0, 3, 0), "GULP", 0xEDE6D3, 2.2f);
                    Blows.feel(q, at, 3, true);
                    for (int i = 0; i < 12; i++) {
                        double a = i * Math.PI / 6;
                        Vis.pillar(level, at.add(Math.cos(a) * 4.2, 0, Math.sin(a) * 4.2), .5f, 3.4f, 0xEDE6D3, 14);
                    }
                    Vis.disc(level, at, 5, 0x23262E, 20);
                    for (LivingEntity e : Blows.around(q, at, 5)) Blows.spell(q, e, Blows.power(s) * 5);
                });
                return true;
            }
        };
    }

    private static Power shears() {
        return new Power() {
            @Override
            public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                List<LivingEntity> ends = Blows.keep(p, "ends", ArrayList::new);
                ends.removeIf(e -> !e.isAlive() || e.distanceTo(p) > 40);
                if (ends.contains(target) || ends.size() >= 5) return;
                ends.add(target);
                Blows.say(p, Blows.top(target), "LOOSE " + ends.size(), RED, .9f);
            }

            @Override
            public void held(ServerPlayer p, ItemStack s) {
                if (p.tickCount % 10 != 0) return;
                for (LivingEntity e : Blows.keep(p, "ends", ArrayList<LivingEntity>::new)) if (e.isAlive() && e.distanceTo(p) < 40) Fx.line(p.serverLevel(), Blows.dust(RED, .5f), p.position().add(0, 1, 0), e.getBoundingBox().getCenter(), .8);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                List<LivingEntity> ends = Blows.keep(p, "ends", ArrayList::new);
                ends.removeIf(e -> !e.isAlive() || e.level() != p.level() || e.distanceTo(p) > 24);
                if (ends.isEmpty()) {
                    p.displayClientMessage(net.minecraft.network.chat.Component.literal("No loose ends. Cut somebody first."), true);
                    return false;
                }
                List<LivingEntity> todo = List.copyOf(ends);
                ends.clear();
                Vec3 home = p.position();
                for (int i = 0; i < todo.size(); i++) {
                    LivingEntity e = todo.get(i);
                    Blows.later(p, i * 4 + 1, q -> {
                        if (!e.isAlive()) return;
                        Vec3 a = q.position(), off = e.position().subtract(a).multiply(1, 0, 1).normalize().scale(e.getBbWidth() / 2 + 1);
                        if (!step(q, e.position().add(off))) step(q, e.position().subtract(off));
                        Vis.beam(q.serverLevel(), a.add(0, 1, 0), q.position().add(0, 1, 0), .5f, RED, 10);
                        Vis.slash(q.serverLevel(), e.getBoundingBox().getCenter(), q.getYRot(), 0, 30, 2.4f, 200, 0xE4E8EE, 9);
                        Blows.hurt(q, e, Blows.power(s) * (2.4f + todo.size() * .3f));
                        Blows.say(q, Blows.top(e), "SNIP", RED, 1.3f);
                        sound(q, "swing_heavy", 1, 1.5f);
                    });
                }
                Blows.later(p, todo.size() * 4 + 2, q -> step(q, home));
                return true;
            }
        };
    }

    private static Power bell() {
        return new Power() {
            @Override
            public void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {
                sound(p, "bell", 1, .8f);
                Vis.ring(p.serverLevel(), at.add(0, .2, 0), 9, LAMP, 14);
                for (LivingEntity e : Blows.around(p, at, 9)) Blows.push(e, at.subtract(e.position()).multiply(1, 0, 1).normalize().scale(.7).add(0, .15, 0));
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                ServerLevel level = p.serverLevel();
                Vec3 dir = flat(p), side = new Vec3(-dir.z, 0, dir.x), start = p.position().subtract(dir.scale(3));
                Set<LivingEntity> met = new HashSet<>();
                List<WkMob> goats = new ArrayList<>();
                for (int i = 0; i < 7; i++) {
                    WkMob g = LastMigrationExtra.puppet(level, P + "bellwether", start.add(side.scale((i - 3) * 1.7)).subtract(dir.scale(i * 3 % 4)), dir);
                    if (g != null) goats.add(g);
                }
                Blows.say(p, p.position().add(0, 3, 0), "FOLLOW ME!", LAMP, 1.8f);
                sound(p, "bell", 1.6f, .7f);
                Blows.effect(p, MobEffects.MOVEMENT_SPEED, 80, 1);
                Blows.repeat(p, 46, 1, (q, i) -> {
                    for (WkMob g : goats) {
                        if (g.isRemoved()) continue;
                        Vec3 to = LastMigrationExtra.floor(level, g.position().add(dir.scale(.75)), 2.5);
                        if (to == null) {
                            LastMigrationExtra.vanish(g);
                            continue;
                        }
                        LastMigrationExtra.move(g, to, dir);
                        for (LivingEntity e : Blows.around(q, to, 2)) if (met.add(e)) {
                            Blows.hurt(q, e, Blows.power(s) * 4.4f);
                            Blows.push(e, dir.scale(1.3).add(0, .55, 0));
                            Blows.say(q, Blows.top(e), "MEH-EH-EH", 0xEDE6D3, 1);
                        }
                        if (i % 8 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, to.x, to.y + .2, to.z, 1, .2, 0, .2, .01);
                    }
                    if (i == 45) goats.forEach(LastMigrationExtra::vanish);
                });
                // Repeat stops when the player is gone, so the last tick never vanishes the goats.
                Sched.in(50, () -> goats.forEach(g -> {
                    if (!g.isRemoved()) LastMigrationExtra.vanish(g);
                }));
                return true;
            }
        };
    }
}
