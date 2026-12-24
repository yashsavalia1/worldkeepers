package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;

/** The Clock Museum: the Stop Watch, the light on the stairs of the lighthouse, things that fall in the dungeons, and what the Museum Guard does. */
final class Museum {
    private static final String NS = "museum:";
    static final int GOLD = 0xF2C14E, RED = 0xB0303F, LIGHT = 0xFFF0B8;
    /** One turn of the light on the stairs, how long the watch stops it, and how long the watch rests. */
    private static final int TURN = 100, HALT = 160, REST = 300;
    /** One turn of the clock hand on the floor of the Closed Wing, and how long the Museum Guard glows. */
    private static final int ROUND = 160, GLOW = 120;

    /** A light on the stairs: where it points, and until when it stands still. */
    private static final class Light {
        double angle;
        long until, last;
    }

    private static final Map<BlockPos, Light> LIGHTS = new HashMap<>();
    /** When something fell here last. */
    private static final Map<BlockPos, Long> FELL = new HashMap<>();
    private static final Map<UUID, Long> NUDGED = new HashMap<>();
    private static final Map<UUID, Set<UUID>> KNOWN = new HashMap<>();
    /** Guards that glow right now, with the health they had when it began. */
    private static final Map<UUID, Float> GLOWING = new HashMap<>();
    /** Where the clock hand of a guard turns right now. */
    private static final Map<UUID, Vec3> MID = new HashMap<>();

    private Museum() {}

    static void init() {
        MuseumExtra.init();
        MuseumRelics.init();
        ServerLifecycleEvents.SERVER_STARTED.register(Museum::derive);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            for (Map<?, ?> m : List.of(LIGHTS, FELL, NUDGED, KNOWN, GLOWING, MID)) m.clear();
        });
        Facts.onChange((server, key, old, now) -> derive(server));
        Hooks.onSignal((p, id, count) -> {
            if (id.equals("won:museum/closed_wing")) Facts.set(p.server, NS + "attendant", "done");
        });
        // Pear Soup works in every world.
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Museum::soup));
        Hooks.rule("museum", new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                stairs(p);
                falling(p);
                if (p.tickCount % 20 == 0) uninvited(p, NS + "attendant", "");
            }
        });
        Hooks.use(NS + "stop_watch", Museum::stop);
        Hooks.use(NS + "pick", (p, level, pos, stack) -> {
            if (pos == null) return false;
            level.destroyBlock(pos, false, p);
            p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "winter_pear"))));
            return true;
        });
        Hooks.use(NS + "board", (p, level, pos, stack) -> {
            String round = Facts.get(p.server, "night_shift:best_round"), who = Facts.get(p.server, "night_shift:best_name");
            tell(p, round.equals(Facts.UNKNOWN) ? "Night Shift. Nobody has tried it yet." : "Night Shift. The best so far: " + who + ", round " + round + ".");
            return true;
        });
        gear();
        Hooks.attack(NS + "hand", (m, t, json, tick) -> hand(m, tick));
        Hooks.attack(NS + "heal", (m, t, json, tick) -> heal(m, tick));
    }

    /** The door under the hall opens when the Museum Guard is beaten. */
    private static void derive(MinecraftServer s) {
        if (Facts.get(s, NS + "attendant").equals("done") && !Facts.get(s, "night_shift:gate").equals("open")) Facts.set(s, "night_shift:gate", "open");
    }

    // ------------------------------------------------------------ the Stop Watch

    private static boolean stop(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
        p.getCooldowns().addCooldown(stack.getItem(), REST);
        long now = level.getGameTime();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10, 5, 10), e -> e != p && e.isAlive() && (e instanceof Enemy || e instanceof WkMob) && Hooks.mayHurt(p, e))) {
            Sets.freeze(e, 60);
            Fx.ring(level, dust(LIGHT, 1.2f), e.position().add(0, e.getBbHeight() / 2, 0), e.getBbWidth() * .7 + .3, 12);
        }
        for (WkMob guard : level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(28, 10, 28), m -> GLOWING.containsKey(m.getUUID()))) caught(level, guard);
        LIGHTS.forEach((at, light) -> {
            if (at.distSqr(p.blockPosition()) < 24 * 24) light.until = now + HALT;
        });
        for (int r = 2; r <= 10; r += 2) Fx.ring(level, dust(GOLD, 1.3f), p.position().add(0, .3, 0), r, r * 7);
        Fx.popup(level, p.position().add(0, 2.4, 0), "STOP!", GOLD, 1.6f);
        sound(level, p.position(), "sfx.clock_strike", 1.2f);
        return true;
    }

    // ------------------------------------------------------------ Pear Soup

    /** For five minutes nothing slows whoever has eaten one. */
    private static void soup(ServerPlayer p) {
        if (p.tickCount % 10 == 0) {
            int eaten = p.getStats().getValue(Stats.ITEM_USED.get(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "wednesday_soup"))));
            CompoundTag t = Keeper.of(p).sub("museum");
            if (eaten > t.getInt("soups")) {
                t.putInt("soups", eaten);
                t.putLong("soup", p.server.overworld().getGameTime() + 6000);
                Fx.popup(p.serverLevel(), p.position().add(0, 2.3, 0), "NOTHING SLOWS YOU!", GOLD);
            }
        }
        if (p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && Keeper.of(p).sub("museum").getLong("soup") > p.server.overworld().getGameTime()) p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    // ------------------------------------------------------------ the dungeons

    /** On the stairs of the lighthouse a light with two arms turns around the pole. Whoever it touches flies off. */
    private static void stairs(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        for (BlockPos at : Dungeons.marks(level, p.blockPosition(), "own:beam")) {
            Vec3 c = Vec3.atBottomCenterOf(at), d = p.position().subtract(c);
            if (Math.abs(d.x) > 24 || Math.abs(d.z) > 24 || Math.abs(d.y) > 18) continue;
            Light light = LIGHTS.computeIfAbsent(at.immutable(), k -> new Light());
            boolean halted = light.until > now;
            if (light.last != now) {
                light.last = now;
                if (!halted) light.angle += Math.PI * 2 / TURN;
                if (now % 2 == 0) for (int arm = 0; arm < 2; arm++) {
                    double a = light.angle + arm * Math.PI;
                    for (double y = 1.2; y < 10; y += 1.7) Fx.line(level, dust(halted ? 0x8FA0A8 : LIGHT, 1.4f), c.add(Math.cos(a), y, Math.sin(a)), c.add(Math.cos(a) * 5.4, y, Math.sin(a) * 5.4), .55);
                }
                if (!halted && now % 25 == 0) sound(level, c.add(0, 5, 0), "sfx.whoosh", .6f);
            }
            double far = Math.hypot(d.x, d.z);
            if (halted || far < .8 || far > 5.4 || d.y < .4 || d.y > 9 || p.isSpectator() || p.getAbilities().flying || NUDGED.getOrDefault(p.getUUID(), 0L) > now) continue;
            if (Math.abs(Math.sin(Math.atan2(d.z, d.x) - light.angle)) * far > .7) continue;
            NUDGED.put(p.getUUID(), now + 20);
            Fx.launch(p, new Vec3(d.x / far * .95, .35, d.z / far * .95));
            Fx.popup(level, p.position().add(0, 2.3, 0), "WHOOSH!", LIGHT);
            sound(level, p.position(), "sfx.blink", .8f);
            tell(p, "The light throws you off. Stop it with the Stop Watch and run up.");
        }
    }

    /** Crates, anchors and swords that hang over a mark on the floor. They fall a second after somebody steps under them. */
    private static void falling(ServerPlayer p) {
        if (p.isSpectator() || p.isCreative()) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        for (BlockPos at : Dungeons.marks(level, p.blockPosition(), "own:drop")) {
            Vec3 c = Vec3.atBottomCenterOf(at);
            if (p.distanceToSqr(c) > 1.7 * 1.7 || now - FELL.getOrDefault(at, -1000L) < 80) continue;
            FELL.put(at.immutable(), now);
            sound(level, c, "sfx.chain", 1.2f);
            Fx.popup(level, c.add(0, 2.6, 0), "LOOK UP!", RED);
            Sched.repeat(5, 4, i -> Fx.ring(level, dust(RED, 1.4f), c.add(0, .12, 0), 1.8, 22));
            Sched.in(20, () -> {
                Fx.sphere(level, ParticleTypes.CRIT, c.add(0, .6, 0), 1.2, 30);
                Fx.shake(level, c, 10, .6f, 8);
                sound(level, c, "sfx.slam", 1.1f);
                float damage = (float) Balance.enemyDamage(Balance.step("museum"), "heavy");
                for (ServerPlayer q : level.getEntitiesOfClass(ServerPlayer.class, AABB.ofSize(c.add(0, 1, 0), 3.6, 2.4, 3.6))) if (q.position().subtract(c).horizontalDistance() < 1.8) q.hurt(level.damageSources().generic(), damage);
            });
        }
    }

    // ------------------------------------------------------------ worn things

    private static void gear() {
        Hooks.effect(NS + "white_gloves", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                // What arrives counts, so armour has its say first.
                float left = Armour.left(p, source, damage), most = p.getMaxHealth() / 3;
                return left > most ? damage * most / left : damage;
            }
        });
        Hooks.effect(NS + "visitors_pin", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                if (!(source.getEntity() instanceof LivingEntity e) || e == p) return damage;
                Set<UUID> met = KNOWN.computeIfAbsent(p.getUUID(), k -> new HashSet<>());
                if (met.size() > 400) met.clear();
                if (!met.add(e.getUUID())) return damage;
                Fx.popup(p.serverLevel(), p.position().add(0, 2.2, 0), "MISSED!", GOLD);
                return 0;
            }
        });
    }

    // ------------------------------------------------------------ the Museum Guard

    /** Share of his usual damage, per phase, as AP in content/museum.py. */
    private static final double[] EASE = {0.40, 0.25, 0.25};

    private static double ease(WkMob m) {
        return EASE[Math.min(EASE.length - 1, m.phase())];
    }

    /** The middle of the clock on the floor: the altar, or where he stands when he fights somewhere else. */
    private static Vec3 clock(WkMob m) {
        BlockPos mid = WorldSystem.find(((ServerLevel) m.level()).getServer(), NS + "closed_mid");
        return mid != null && m.level().dimension() == Worldkeepers.dimension("museum") && mid.distSqr(m.blockPosition()) < 40 * 40 ? Vec3.atBottomCenterOf(mid) : m.position();
    }

    /** A brass clock hand goes round at knee height, in every phase a little further. Jump over it. */
    private static boolean hand(WkMob m, int tick) {
        ServerLevel level = level(m);
        if (tick == 0) {
            MID.put(m.getUUID(), clock(m));
            sound(level, m.position(), "sfx.bell", 1);
        }
        Vec3 c = MID.getOrDefault(m.getUUID(), m.position());
        double turn = Math.PI * 2 / ROUND * (1 + m.phase() * .15), a = tick * turn;
        for (int arm = 0; arm < 2; arm++) {
            double b = a + arm * Math.PI;
            Vec3 way = new Vec3(Math.cos(b), 0, Math.sin(b)), next = new Vec3(Math.cos(b + turn * 5), 0, Math.sin(b + turn * 5));
            if (tick % 5 == 0) MuseumExtra.hand(level, "hand" + arm + m.getUUID(), c, next);
            if (tick % 4 == 0) Fx.line(level, dust(GOLD, 1.2f), c.add(way.scale(2)).add(0, .3, 0), c.add(way.scale(23)).add(0, .3, 0), 1.2);
            for (ServerPlayer p : victims(m, c, 24)) {
                Vec3 d = p.position().subtract(c);
                double along = d.x * way.x + d.z * way.z, off = Math.abs(d.x * way.z - d.z * way.x);
                if (along < 1.5 || off > .7 || d.y > .55 || NUDGED.getOrDefault(p.getUUID(), 0L) > level.getGameTime()) continue;
                NUDGED.put(p.getUUID(), level.getGameTime() + 20);
                if (m.strike(p, ease(m))) Fx.popup(level, p.position().add(0, 2.2, 0), "JUMP!", RED);
            }
        }
        if (tick % 20 == 0) sound(level, c, "sfx.clock_tick", 1);
        if (tick < ROUND) return false;
        MID.remove(m.getUUID());
        return true;
    }

    /** He glows, and his wounds close bit by bit, a sixth of his health in all. The Stop Watch ends it and leaves him open. */
    private static boolean heal(WkMob m, int tick) {
        ServerLevel level = level(m);
        if (tick == 0) {
            GLOWING.put(m.getUUID(), m.getHealth());
            m.setGlowingTag(true);
            sound(level, m.position(), "sfx.heal", .7f);
            victims(m, m.position(), 40).forEach(p -> tell(p, "He heals! Use your Stop Watch now."));
        }
        boolean on = GLOWING.containsKey(m.getUUID());
        if (on && tick % 10 == 0) {
            // Without a crumb of the phase before: a part of the fight that is won stays won.
            m.setHealth(Math.min(m.getMaxHealth() * top(m), m.getHealth() + m.getMaxHealth() / 6 / (GLOW / 10f)));
            Fx.sphere(level, dust(LIGHT, 1.6f), m.position().add(0, m.getBbHeight() / 2, 0), 1.8, 30);
            Fx.popup(level, m.getEyePosition().add(0, .6, 0), "+", 0x8FE070, 1.2f);
        }
        if (on && tick < GLOW) return false;
        GLOWING.remove(m.getUUID());
        m.setGlowingTag(false);
        return true;
    }

    private static float top(WkMob m) {
        return new float[]{1, .7f, .35f}[Math.min(2, m.phase())];
    }

    private static void caught(ServerLevel level, WkMob m) {
        Float was = GLOWING.remove(m.getUUID());
        if (was == null) return;
        m.setGlowingTag(false);
        m.setHealth(Math.min(m.getHealth(), was));
        Fx.popup(level, m.getEyePosition().add(0, 1, 0), "STOPPED!", GOLD, 2);
        Fx.shake(level, m.position(), 40, 1.2f, 15);
        sound(level, m.position(), "sfx.boss_stagger", 1);
        Sched.in(2, () -> {
            if (m.isAlive()) m.stagger(120);
        });
    }

    /** A boss fight is not joined by passers-by: whoever else goes for a player leaves, except one helper the boss has called. */
    static void uninvited(ServerPlayer p, String boss, String helper) {
        WkMob m = MobSystem.find(p.serverLevel(), boss);
        if (m == null || m.getTarget() == null || m.distanceTo(p) > 40) return;
        boolean kept = false;
        for (WkMob w : p.serverLevel().getEntitiesOfClass(WkMob.class, m.getBoundingBox().inflate(28, 12, 28), x -> x.isAlive() && x.kind().equals("mob") && x.getTarget() instanceof ServerPlayer)) {
            if (!kept && w.contentId().equals(helper)) {
                kept = true;
                continue;
            }
            p.serverLevel().sendParticles(ParticleTypes.POOF, w.getX(), w.getY() + .8, w.getZ(), 10, .3, .5, .3, .02);
            w.discard();
        }
    }

    // ------------------------------------------------------------ small helpers

    private static ServerLevel level(WkMob m) {
        return (ServerLevel) m.level();
    }

    private static List<ServerPlayer> victims(WkMob m, Vec3 at, double radius) {
        return m.level().getEntitiesOfClass(ServerPlayer.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2), p -> p.position().distanceToSqr(at) <= radius * radius && Hooks.mayHurt(m, p));
    }

    static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    static void sound(ServerLevel level, Vec3 at, String name, float pitch) {
        Fx.sound(level, at, Sounds.get(name), 1, pitch);
    }

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }
}
