package dev.worldkeepers.skills;

import dev.worldkeepers.core.*;
import dev.worldkeepers.skills.State.Zone;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

import java.util.*;

import static dev.worldkeepers.skills.Fight.*;
import static dev.worldkeepers.skills.Nodes.*;

final class Mage extends Kit {
    private static final String[] SPELLS = {"spark", "frost", "fire"};

    @Override
    int cast(ServerPlayer p, State s, String id, boolean down) {
        ServerLevel level = p.serverLevel();
        switch (id) {
            case "spark_frost_flame" -> {
                String el = SPELLS[(s.add("spells", 1) - 1) % 3];
                p.swing(p.getUsedItemHand(), true);
                bolt(p, s, el, 1);
                again(p, scale -> bolt(p, s, el, scale));
            }
            case "all_at_once" -> {
                List<LivingEntity> all = foes(p, p.position(), tune(p, "all_at_once.radius", 16)).stream().filter(e -> e.isOnFire() || chilled(e) || sparked(e)).toList();
                if (all.isEmpty()) {
                    say(p, "Nothing here burns, freezes or crackles.");
                    return FAIL;
                }
                sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 1, 1.6f);
                Fx.sphere(level, ParticleTypes.END_ROD, mid(p), 3, 60);
                for (int i = 0; i < 3; i++) {
                    String el = SPELLS[i];
                    later(p, 8 + i * 7, () -> {
                        for (LivingEntity e : all) {
                            if (!e.isAlive()) continue;
                            Fx.sphere(level, particle(el), mid(e), 1.4, 20);
                            element(p, e, el, 1.5);
                        }
                        Fx.shake(level, p.position(), 20, 1.8f, 8);
                    });
                }
                word(p, p, "ALL AT ONCE!", GOLD, 1.3f);
            }
            case "circle" -> {
                Vec3 at = spot(p, 22);
                circle(p, s, at, 1);
                again(p, scale -> circle(p, s, at.add(flat(p.getLookAngle()).scale(3)), scale));
            }
            case "move_it" -> {
                Vec3 to = spot(p, tune(p, "move_it.range", 12));
                Zone z = s.zones("circle").stream().min(Comparator.comparingDouble(c -> c.at.distanceToSqr(p.position()))).orElse(null);
                if (z == null) {
                    say(p, "There is no circle to move.");
                    return FAIL;
                }
                Vec3 from = z.at;
                List<LivingEntity> in = foes(p, z.at, z.r + 1).stream().filter(z::covers).toList();
                sound(level, from, SoundEvents.GRINDSTONE_USE, .7f, .6f);
                each(p, 14, 1, i -> {
                    Vec3 next = from.lerp(to, (i + 1) / 14.0), step = next.subtract(z.at);
                    for (LivingEntity e : in) if (e.isAlive()) put(p, e, e.position().add(step.x, step.y > 0 ? step.y : 0, step.z));
                    z.at = next;
                    draw(z);
                    if (i == 13) fire(p, "moved", null, to);
                });
            }
            case "closed_figure" -> {
                List<Zone> c = s.zones("circle");
                if (c.size() < 3 || c.stream().anyMatch(a -> c.stream().noneMatch(b -> a != b && a.at.distanceTo(b.at) <= a.r + b.r + 1))) {
                    say(p, "Three circles that touch. You have " + c.size() + ".");
                    return FAIL;
                }
                int time = (int) tune(p, "closed_figure.time", 120);
                Set<LivingEntity> in = new HashSet<>();
                for (Zone z : c) {
                    z.end = now + time;
                    foes(p, z.at, z.r + 1).stream().filter(z::covers).forEach(in::add);
                    lay(s, new Zone("cage", "cage", level, z.at, z.at, z.r, time, z.color));
                }
                in.forEach(e -> hold(e, time));
                each(p, time / 10, 10, i -> in.forEach(e -> {
                    if (e.isAlive()) as("closed_figure", () -> hit(p, e, tune(p, "closed_figure.power", .35)));
                }));
                Vec3 mid = c.get(0).at.add(c.get(1).at).add(c.get(2).at).scale(1 / 3.0);
                Fx.popup(level, mid.add(0, 3, 0), "CLOSED.", Fight.color(""), 2);
                sound(level, mid, SoundEvents.IRON_DOOR_CLOSE, 1.5f, .5f);
                Fx.shake(level, mid, 20, 2, 10);
            }
            case "long_word" -> {
                if (down) {
                    if (s.on("reading")) return HELD;
                    s.count.put("read", 0);
                    running(p, "long_word", (int) tune(p, "long_word.max", 80));
                    s.set("reading", 400);
                    sound(level, p.position(), SoundEvents.BOOK_PAGE_TURN, 1, .8f);
                    return HELD;
                }
                if (!s.on("reading")) return HELD;
                double full = Math.min(1, s.n("read") / tune(p, "long_word.max", 80));
                s.end("reading");
                running(p, "long_word", 0);
                send(p, s, spot(p, 28), full, 1);
                again(p, scale -> send(p, s, spot(p, 28), full, scale));
            }
            case "whole_page" -> {
                int time = (int) tune(p, "whole_page.time", 160);
                running(p, id, time);
                s.count.put("page", 1);
                s.home = p.position();
                foes(p, p.position(), 24).forEach(e -> {
                    if (e instanceof Mob m) m.setTarget(p);
                });
                sound(level, p.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 1, .7f);
                say(p, "Stay with the page.");
            }
            default -> {
                return FAIL;
            }
        }
        return OK;
    }

    /** Footnote: the last spell once more, small. */
    private static void again(ServerPlayer p, java.util.function.DoubleConsumer spell) {
        if (!has(p, "footnote")) return;
        later(p, 22, () -> {
            word(p, p, "*", WHITE, 1.4f);
            as("footnote", () -> spell.accept(tune(p, "footnote.power", .4)));
        });
    }

    private static void bolt(ServerPlayer p, State s, String el, double scale) {
        ServerLevel level = p.serverLevel();
        double range = tune(p, "spark_frost_flame.range", 20);
        LivingEntity t = aim(p, range);
        Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(.6)).subtract(0, .3, 0);
        Vec3 to = t != null ? mid(t) : level.clip(new net.minecraft.world.level.ClipContext(from, from.add(p.getLookAngle().scale(range)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getLocation();
        Fx.line(level, particle(el), from, to, scale < 1 ? .6 : .25);
        sound(level, from, el.equals("fire") ? SoundEvents.BLAZE_SHOOT : el.equals("frost") ? SoundEvents.SNOWBALL_THROW : SoundEvents.FIREWORK_ROCKET_TWINKLE, .6f, el.equals("frost") ? .6f : 1.5f);
        if (has(p, "coloured_circle")) for (Zone z : s.zones("circle")) {
            if (!z.element.isEmpty() || to.subtract(z.at).horizontalDistance() > z.r && !z.covers(p)) continue;
            z.element = el;
            z.color = Fight.color(el);
            draw(z);
        }
        if (t != null) element(p, t, el, .75 * scale);
    }

    /** A burning enemy froze, or a frozen one caught fire. */
    static void steam(ServerPlayer p, LivingEntity t) {
        ServerLevel level = p.serverLevel();
        Vec3 at = mid(t);
        double r = tune(p, "steam.radius", 3.5);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 70, r / 3, r / 4, r / 3, .12);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, .5, .3, .5, 0);
        sound(level, at, SoundEvents.FIRE_EXTINGUISH, 1.4f, .6f);
        sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), .7f, 1.4f);
        Fx.shake(level, at, 14, 1.4f, 7);
        word(p, t, "PSSSHH!", WHITE, 1.5f);
        for (LivingEntity e : foes(p, at, r)) {
            soak(e, 200);
            hit(p, e, tune(p, "steam.power", 1.6));
            if (e != t) away(e, at, .5);
        }
        fire(p, "steam", null, at);
    }

    private static void circle(ServerPlayer p, State s, Vec3 at, double scale) {
        ServerLevel level = p.serverLevel();
        List<Zone> old = s.zones("circle");
        if (scale == 1 && old.size() >= 3) drop(s, old.getFirst());
        Zone z = lay(s, new Zone(scale == 1 ? "circle" : "note", "circle", level, at, at, tune(p, "circle.radius", 3.5) * Math.sqrt(scale), (int) (tune(p, "circle.time", 240) * scale), 0x9BC4E8));
        sound(level, at, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1, .8f);
        String under = under(level, at, z.r);
        if (!under.isEmpty()) {
            z.element = under;
            z.color = Fight.color(under);
            draw(z);
            Fx.sphere(level, particle(under), at.add(0, .4, 0), z.r * .8, 50);
            word(p, p, under.equals("fire") ? "HOT INK" : under.equals("frost") ? "COLD INK" : "LIVE INK", z.color, 1.1f);
        }
        String by = scale == 1 ? "circle" : "footnote";
        z.tick = q -> as(by, () -> {
            if (q.age() % 10 != 0) return;
            for (LivingEntity e : foes(p, q.at, q.r + 1)) {
                if (!q.covers(e)) continue;
                slow(e, 25, overlap(p, e) > 1 ? 4 : 2);
                if (q.element.isEmpty()) {
                    if (q.age() % 20 == 0) hit(p, e, .15);
                } else if (q.age() % 30 == 0) element(p, e, q.element, .25);
            }
        });
        if (scale == 1) fire(p, "drawn", null, at);
    }

    /** What lies in the circle flows into the drawing: fire and lava, water and ice, copper and redstone. */
    private static String under(ServerLevel level, Vec3 at, double r) {
        int[] n = new int[3];
        for (net.minecraft.core.BlockPos c : net.minecraft.core.BlockPos.betweenClosed(net.minecraft.core.BlockPos.containing(at.x - r, at.y - 1, at.z - r), net.minecraft.core.BlockPos.containing(at.x + r, at.y + 1, at.z + r))) {
            var b = level.getBlockState(c);
            if (b.isAir()) continue;
            String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath();
            if (b.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) || id.matches("(soul_)?fire|magma_block|(soul_)?campfire|.*ember.*|(soul_)?lantern")) n[0]++;
            else if (b.getFluidState().is(net.minecraft.tags.FluidTags.WATER) || id.matches(".*(ice|snow|frost).*")) n[1]++;
            else if (id.matches(".*(copper|redstone|lightning_rod|cable|wire).*")) n[2]++;
        }
        int best = n[0] >= n[1] && n[0] >= n[2] ? 0 : n[1] >= n[2] ? 1 : 2;
        return n[best] == 0 ? "" : List.of("fire", "frost", "spark").get(best);
    }

    /** 1, or more for a foe where two of the player's circles meet. */
    static double overlap(ServerPlayer p, LivingEntity t) {
        if (!has(p, "overlap")) return 1;
        return state(p).zones("circle").stream().filter(z -> z.covers(t)).count() > 1 ? 1 + tune(p, "overlap.power", .3) : 1;
    }

    private static void send(ServerPlayer p, State s, Vec3 at, double full, double scale) {
        ServerLevel level = p.serverLevel();
        double r = (1.5 + full * (tune(p, "long_word.radius", 4) - 1.5)) * Math.sqrt(scale);
        Vec3 from = p.getEyePosition().add(p.getLookAngle());
        sound(level, from, SoundEvents.ILLUSIONER_CAST_SPELL, 1, 1.3f - (float) full * .6f);
        each(p, 7, 1, i -> {
            Vec3 v = from.lerp(at.add(0, .6, 0), (i + 1) / 7.0);
            level.sendParticles(ParticleTypes.ENCHANT, v.x, v.y, v.z, 14, r / 6, r / 6, r / 6, .2);
            level.sendParticles(ParticleTypes.END_ROD, v.x, v.y, v.z, 2, r / 8, r / 8, r / 8, 0);
            if (i < 6) return;
            Fx.sphere(level, ParticleTypes.WITCH, at.add(0, .6, 0), r * .8, (int) (20 + 50 * full));
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1, at.z, 1 + (int) (full * 4), r / 3, .3, r / 3, 0);
            sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), .4f + (float) full, 1.5f - (float) full * .7f);
            Fx.shake(level, at, 20, (float) (.6 + full * 2.2), 10);
            if (scale == 1) Fx.popup(level, at.add(0, 2.4, 0), full > .95 ? "AND SO ON!" : full > .5 ? "ET CETERA" : "ER...", WHITE, .8f + (float) full);
            List<LivingEntity> all = new ArrayList<>();
            as(scale == 1 ? "long_word" : "footnote", () -> all.addAll(burst(p, at.add(0, .6, 0), r, (1 + 5.5 * full * full) * scale)));
            if (has(p, "long_list")) for (LivingEntity e : all) for (String el : SPELLS) if (e.isAlive()) element(p, e, el, .2);
            if (full > .95) fire(p, "word", null, at);
        });
    }

    @Override
    void tick(ServerPlayer p, State s) {
        ServerLevel level = p.serverLevel();
        boolean word = s.on("reading"), page = s.n("page") > 0, home = s.zones("circle").stream().anyMatch(z -> z.covers(p));
        attribute(p, Attributes.MOVEMENT_SPEED, "technique", word ? -.55 : 0, Operation.ADD_MULTIPLIED_TOTAL);
        attribute(p, Attributes.KNOCKBACK_RESISTANCE, "technique", home && has(p, "reading_room") || (word || page) && has(p, "unbroken") ? 1 : 0, Operation.ADD_VALUE);
        if (home && p.tickCount % 40 == 0) fire(p, "home", null);
        if (word) {
            int n = s.add("read", 1), max = (int) tune(p, "long_word.max", 80);
            double f = Math.min(1, n / (double) max);
            if (n % 3 == 0) Fx.ring(level, ParticleTypes.ENCHANT, p.position().add(0, 1.6, 0), .4 + f, 3 + (int) (f * 8));
            if (n % 10 == 0) {
                // The letters circle the reader and bite whoever leans in.
                double r = 2.6 + f * 1.2;
                for (int i = 0; i < 14; i++) {
                    Vec3 v = p.position().add(new Vec3(r, 1, 0).yRot(i * .449f + n * .1f));
                    level.sendParticles(ParticleTypes.ENCHANTED_HIT, v.x, v.y, v.z, 2, .1, .3, .1, 0);
                }
                for (LivingEntity e : foes(p, p.position().add(0, 1, 0), r)) {
                    as("long_word", () -> hit(p, e, tune(p, "long_word.letters", .35)));
                    away(e, p.position(), .3);
                }
            }
            if (n % 10 == 0 && n <= max) sound(level, p.position(), SoundEvents.BOOK_PAGE_TURN, .7f, .8f + (float) f * .8f);
            if (n == max) {
                sound(level, p.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 1, .7f);
                word(p, p, "!", GOLD, 1.4f);
            }
        }
        if ((word || page) && p.tickCount % 20 == 0) fire(p, "reading", null);
        if (!page) return;
        if (p.position().distanceTo(s.home) > 1.5) {
            stop(p, s, "You lost the line.");
        } else if (!s.on("whole_page")) {
            s.count.remove("page");
            Fx.flash(p, 0x77FFFFFF, 10);
            word(p, p, "THE END", GOLD, 2.2f);
            sound(level, p.position(), SoundEvents.END_PORTAL_SPAWN, .6f, 1.5f);
            Fx.shake(level, p.position(), 30, 3, 20);
            List<LivingEntity> all = foes(p, p.position(), 24);
            for (int i = 0; i < all.size(); i++) {
                LivingEntity e = all.get(i);
                later(p, 1 + i * 2, () -> {
                    if (!e.isAlive()) return;
                    Fx.line(level, ParticleTypes.ENCHANT, mid(e).add(0, 9, 0), mid(e), .3);
                    Fx.sphere(level, ParticleTypes.END_ROD, mid(e), 1.2, 24);
                    as("whole_page", () -> hit(p, e, tune(p, "whole_page.power", 12)));
                });
            }
        } else if (p.tickCount % 2 == 0) {
            Fx.ring(level, ParticleTypes.ENCHANT, p.position().add(0, .2, 0), 1 + s.left("whole_page") / 40.0, 10);
            if (p.tickCount % 16 == 0) sound(level, p.position(), SoundEvents.BOOK_PAGE_TURN, 1, 1.5f - s.left("whole_page") / 200f);
        }
    }

    private static void stop(ServerPlayer p, State s, String why) {
        if (s.count.remove("page") != null) {
            running(p, "whole_page", 0);
            cool(p, "whole_page", 240);
        }
        if (s.on("reading")) {
            s.end("reading");
            running(p, "long_word", 0);
            cool(p, "long_word", 40);
        }
        say(p, why);
        sound(p.level(), p.position(), SoundEvents.FIRE_EXTINGUISH, .5f, 1.8f);
    }

    @Override
    void hurt(ServerPlayer p, State s, DamageSource src, float taken) {
        if (!s.on("reading") && s.n("page") == 0) return;
        if (has(p, "unbroken") && taken < p.getMaxHealth() * tune(p, "unbroken.below", .12)) {
            // The page answers: the word grows, and whoever is close is pushed off.
            if (s.on("reading")) s.add("read", 12);
            Fx.ring(p.serverLevel(), ParticleTypes.ENCHANT, p.position().add(0, .8, 0), 2.6, 40);
            sound(p.level(), p.position(), SoundEvents.BOOK_PUT, 1, .6f);
            foes(p, p.position(), 3).forEach(e -> away(e, p.position(), .7));
            return;
        }
        if (has(p, "reading_room") && s.zones("circle").stream().anyMatch(z -> z.covers(p))) return;
        stop(p, s, "You were interrupted.");
    }
}
