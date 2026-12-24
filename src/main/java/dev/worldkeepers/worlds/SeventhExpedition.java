package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.Spread;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** World 9, The Battlefield: what the bosses do that no other boss does, the frogs and the hedges, the Training Dummy, the hot Mixer of the camp. The rest is in SeventhExpeditionExtra. */
public final class SeventhExpedition {
    static final String NS = "seventh_expedition", P = NS + ":";
    static final int ORANGE = 0xE8762C, RED = 0xD9483B, GREEN = 0x8FC98F;
    /** So long both brakes have to be pulled within. */
    public static final int BRAKES = 160;
    private static final int PIPES = 9;

    /** When a creature was hit last, for the bucket of the Giant Dummy. */
    private static final Map<UUID, Long> STRUCK = new HashMap<>();
    /** The pipe that hisses for a boss, and whether somebody has shut it. */
    private static final Map<UUID, int[]> HISS = new HashMap<>();
    private static final Map<BlockPos, Long> PULLED = new HashMap<>();

    private SeventhExpedition() {}

    static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            for (Map<?, ?> m : List.of(STRUCK, HISS, PULLED)) m.clear();
            SeventhExpeditionExtra.clear();
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof WkMob m && m.contentId().startsWith(P) && taken > 0) struck((ServerLevel) m.level(), m, source, taken);
        });
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void second(ServerPlayer p) {
                for (BlockPos at : Dungeons.marks(p.serverLevel(), p.blockPosition(), "own:burner")) burn(p.serverLevel(), at);
            }
        });
        Hooks.use(P + "practice", (p, l, pos, stack) -> {
            if (pos != null) practise(p, l, pos);
            return true;
        });
        Hooks.use(P + "brake", (p, l, pos, stack) -> {
            if (pos != null) brake(l, pos.immutable());
            return true;
        });
        Hooks.use(P + "wheel", (p, l, pos, stack) -> {
            if (pos != null) wheel(l, pos);
            return true;
        });
        Hooks.attack(P + "mirror", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            boolean hit = l.getGameTime() - STRUCK.getOrDefault(m.getUUID(), -99L) <= Content.integer(atk, "windup", 28) - 6;
            Fx.popup(l, m.getEyePosition().add(0, 1, 0), hit ? "RIGHT BACK!" : "HM.", hit ? RED : GREEN, 1.4f);
            if (hit) {
                Fx.line(l, ParticleTypes.CRIT, m.getEyePosition(), t.getEyePosition(), .4);
                if (m.strike(t, Content.num(atk, "power", 1))) Fx.push(t, t.position().subtract(m.position()).multiply(1, 0, 1).normalize().scale(1.1).add(0, .4, 0));
            } else m.stagger(60);
            return true;
        });
        Hooks.attack(P + "swing", (m, t, atk, tick) -> swing(m, atk, tick));
        Hooks.attack(P + "pipe", (m, t, atk, tick) -> pipe(m, atk, tick));
        SeventhExpeditionRelics.init();
        SeventhExpeditionExtra.init();
    }

    // --- helpers ------------------------------------------------------------------------------------------------------

    static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + id));
    }

    static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    /** The marks with this key in the place of that name around a position. The six camps lie around the hall, so asking for "the" place there is not enough. */
    static List<BlockPos> marks(ServerLevel l, String place, BlockPos near, String key) {
        for (Spread.Spot s : Spread.around(l, near, 4)) if (s.place().equals(NS + "/" + place)) return s.marks().stream().filter(m -> m.key().equals(key)).map(Spread.Mark::at).toList();
        return List.of();
    }

    private static WkMob boss(ServerLevel l, BlockPos pos, String id) {
        return l.getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(pos).inflate(44, 24, 44), m -> m.isAlive() && m.contentId().equals(P + id) && m.getTarget() != null).stream().findFirst().orElse(null);
    }

    // --- creatures ----------------------------------------------------------------------------------------------------

    private static void struck(ServerLevel l, WkMob m, DamageSource source, float taken) {
        ServerPlayer p = source.getEntity() instanceof ServerPlayer q ? q : source.getEntity() instanceof OwnableEntity o && o.getOwner() instanceof ServerPlayer q ? q : null;
        if (p == null) return;
        STRUCK.put(m.getUUID(), l.getGameTime());
        if (!m.isAlive()) return;
        if (m.contentId().equals(P + "pikehedge")) {
            Vec3 to = p.position().subtract(m.position());
            double a = (Math.toDegrees(Math.atan2(-to.x, to.z)) - m.yBodyRot + 405 + 360) % 360;
            String side = List.of("front", "right", "back", "left").get((int) (a / 90) % 4);
            if (m.shows(side) && source.getDirectEntity() == p) {
                m.setHealth(Math.min(m.getMaxHealth(), m.getHealth() + taken * .6f));
                m.strike(p, .5);
                Fx.popup(l, m.getEyePosition().add(0, .8, 0), "THORNS! OTHER SIDE", 0x7FC060);
            }
            for (String x : List.of("front", "right", "back", "left")) m.show(x, x.equals(side));
        } else if (m.contentId().equals(P + "backchat") && !m.shows("full") && m.state() != WkMob.State.STUN) {
            m.setHealth(Math.min(m.getMaxHealth(), m.getHealth() + taken * .8f));
            m.show("full", true);
            Fx.popup(l, m.getEyePosition().add(0, .8, 0), "GULP", 0xF0D27A);
            Danger.ring(l, m.position(), 5, 32, 0xF0D27A);
            Sched.in(32, () -> {
                if (!m.isAlive()) return;
                m.show("full", false);
                Fx.popup(l, m.getEyePosition().add(0, 1, 0), "CROAK!", 0xF0D27A, 1.6f);
                Fx.sound(l, m.position(), Sounds.get("sfx.boing"), 1.2f, .6f);
                for (ServerPlayer t : l.players()) if (t.distanceTo(m) < 5 && m.strike(t, 1)) Fx.push(t, t.position().subtract(m.position()).normalize().scale(.9).add(0, .35, 0));
                m.stagger(50);
            });
        }
    }

    // --- the camp -----------------------------------------------------------------------------------------------------

    /** The burner under the Mixer of the camp never goes out. Create keeps that in the same place as for its creative cake. */
    private static void burn(ServerLevel l, BlockPos at) {
        if (!l.isLoaded(at) || !BuiltInRegistries.BLOCK.getKey(l.getBlockState(at).getBlock()).toString().equals("create:blaze_burner") || !(l.getBlockEntity(at) instanceof BlockEntity be)) return;
        CompoundTag tag = be.saveWithoutMetadata(l.registryAccess());
        if (tag.getBoolean("isCreative")) return;
        tag.remove("fuelLevel");
        tag.remove("burnTimeRemaining");
        tag.putBoolean("isCreative", true);
        be.loadWithComponents(tag, l.registryAccess());
        be.setChanged();
        BlockState now = l.getBlockState(at);
        for (var prop : now.getProperties()) if (prop.getName().equals("blaze")) l.setBlock(at, with(now, prop, "kindled"), 3);
    }

    private static <T extends Comparable<T>> BlockState with(BlockState s, net.minecraft.world.level.block.state.properties.Property<T> p, String value) {
        return p.getValue(value).map(v -> s.setValue(p, v)).orElse(s);
    }

    private static final Map<UUID, Long> HIT = new HashMap<>();

    /** A swing reaches the dummy twice, once as a swing and once as a click, and a held button every tick. */
    private static void practise(ServerPlayer p, ServerLevel l, BlockPos pos) {
        if (l.getGameTime() - HIT.getOrDefault(p.getUUID(), -99L) < 5) return;
        HIT.put(p.getUUID(), l.getGameTime());
        Vec3 at = Vec3.atCenterOf(pos).add(0, 1, 0);
        ItemStack s = p.getMainHandItem();
        float one = Math.max(CombatSystem.damage(s), (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE));
        Fx.popup(l, at.add(l.random.nextDouble() - .5, l.random.nextDouble() * .4, 0), String.format(Locale.ROOT, one < 10 ? "%.1f" : "%.0f", one), 0xFFE060, 1.4f);
        Fx.sound(l, at, Sounds.get("sfx.hit_wood"), .8f, .9f + l.random.nextFloat() * .2f);
        say(p, "One hit with this: " + String.format(Locale.ROOT, "%.1f", one) + " damage");
    }

    /** A boss shakes off a second stop for a few seconds. What his own machine does to him waits until it counts. */
    private static void jam(WkMob m, int ticks) {
        boolean[] done = {false};
        Sched.repeat(24, 5, i -> {
            if (done[0] || !m.isAlive()) return;
            m.stagger(ticks);
            done[0] = m.state() == WkMob.State.STUN;
            if (done[0]) Fx.popup((ServerLevel) m.level(), m.getEyePosition().add(0, 2, 0), "HIT IT NOW!", ORANGE, 1.8f);
        });
    }

    // --- the Twin Crane -----------------------------------------------------------------------------------------------

    private static void brake(ServerLevel l, BlockPos pos) {
        WkMob m = boss(l, pos, "argument");
        Vec3 at = Vec3.atCenterOf(pos);
        long now = l.getGameTime();
        Fx.sound(l, at, Sounds.get("sfx.gear"), 1.4f, .8f);
        if (m == null || PULLED.getOrDefault(pos, 0L) > now) return;
        PULLED.put(pos, now + BRAKES);
        BlockPos other = PULLED.entrySet().stream().filter(e -> !e.getKey().equals(pos) && e.getValue() > now && e.getKey().closerThan(pos, 60)).map(Map.Entry::getKey).findFirst().orElse(null);
        Fx.popup(l, at.add(0, 1.4, 0), other == null ? "HALF STUCK. NOW THE OTHER BRAKE!" : "JAMMED!", ORANGE, 1.5f);
        if (other == null) return;
        PULLED.remove(other);
        PULLED.remove(pos);
        jam(m, 120);
        Fx.shake(l, m.position(), 40, 1.4f, 14);
    }

    // --- the War Machine ----------------------------------------------------------------------------------------------

    /** Big balls swing over the floor. High ones: sneak. Low ones: jump. */
    private static boolean swing(WkMob m, com.google.gson.JsonObject atk, int tick) {
        ServerLevel l = (ServerLevel) m.level();
        boolean high = Content.str(atk, "tell", "").startsWith("DUCK");
        if (tick == 0) {
            Danger.wave(l, m.position(), 24, 1, high ? ORANGE : 0x5C6064);
            for (ServerPlayer p : l.players()) if (p.distanceTo(m) < 40) Fx.popup(l, p.getEyePosition().add(p.getLookAngle().scale(3)), high ? "DUCK!" : "JUMP!", high ? ORANGE : 0xB8C4D0, 1.6f);
            Fx.sound(l, m.position(), Sounds.get(high ? "sfx.warn_high" : "sfx.warn_low"), 2, 1);
        }
        for (ServerPlayer p : l.players()) {
            double d = p.position().subtract(m.position()).horizontalDistance();
            if (Math.abs(d - tick) < .8 && (high ? !p.isCrouching() : p.onGround()) && m.strike(p, Content.num(atk, "power", 1))) Fx.push(p, p.position().subtract(m.position()).multiply(1, 0, 1).normalize().scale(.9).add(0, .4, 0));
        }
        return tick >= 24;
    }

    private static final int WARN = 70;

    /** One pipe hisses and its wheel glows. Whoever turns the wheel in time shuts it, and the steam goes back into the machine. */
    private static boolean pipe(WkMob m, com.google.gson.JsonObject atk, int tick) {
        ServerLevel l = (ServerLevel) m.level();
        int[] h = HISS.get(m.getUUID());
        if (tick == 0 || h == null) HISS.put(m.getUUID(), h = new int[]{l.random.nextInt(PIPES), 0});
        Vec3 from = mouth(l, m, "own:pipe_" + h[0]), dir = m.position().subtract(from).multiply(1, 0, 1).normalize();
        if (tick == 0) {
            glow(l, m, h[0], true);
            Danger.line(l, from, Math.toDegrees(Math.atan2(-dir.x, dir.z)), 48, 6, WARN, RED);
            Fx.popup(l, from.add(0, 4, 0), "TURN THE GLOWING WHEEL!", RED, 2);
        }
        if (tick % 8 == 0) {
            Fx.sound(l, from, Sounds.get("sfx.steam"), .8f + tick * .012f, 1.4f - tick * .006f);
            l.sendParticles(ParticleTypes.CLOUD, from.x, from.y + 3, from.z, 6 + tick / 6, 1, 1.2, 1, .06);
        }
        if (h[1] == 0 && tick < WARN) return false;
        glow(l, m, h[0], false);
        HISS.remove(m.getUUID());
        if (h[1] == 1) {
            Fx.sound(l, m.position(), Sounds.get("sfx.clang"), 1.6f, .7f);
            jam(m, 110);
            return true;
        }
        Fx.sound(l, from, Sounds.get("sfx.steam"), 2, .6f);
        Fx.shake(l, from, 40, 1.4f, 14);
        for (int i = 0; i < 48; i += 2) l.sendParticles(ParticleTypes.CLOUD, from.x + dir.x * i, from.y + 1, from.z + dir.z * i, 6, 1.2, .6, 1.2, .05);
        for (ServerPlayer p : l.players()) {
            Vec3 to = p.position().subtract(from);
            double along = to.dot(dir), off = to.subtract(dir.scale(along)).horizontalDistance();
            if (along > 0 && along < 48 && off < 3.2 && Math.abs(to.y) < 6 && m.strike(p, Content.num(atk, "power", 1))) Fx.push(p, dir.scale(1.2).add(0, .4, 0));
        }
        return true;
    }

    private static Vec3 mouth(ServerLevel l, WkMob m, String key) {
        List<BlockPos> at = marks(l, "machine_hall", m.blockPosition(), key);
        if (!at.isEmpty()) return Vec3.atBottomCenterOf(at.getFirst());
        double a = Math.toRadians(220 + 35 * Integer.parseInt(key.substring(key.length() - 1)));
        return m.position().add(Math.sin(a) * 25, 0, -Math.cos(a) * 25);
    }

    private static void glow(ServerLevel l, WkMob m, int n, boolean on) {
        for (BlockPos at : marks(l, "machine_hall", m.blockPosition(), "own:wheel_" + n)) if (l.getBlockState(at).is(block(on ? "pipe_wheel" : "pipe_wheel_hot"))) l.setBlock(at, block(on ? "pipe_wheel_hot" : "pipe_wheel").withPropertiesOf(l.getBlockState(at)), 3);
    }

    private static void wheel(ServerLevel l, BlockPos pos) {
        Fx.sound(l, Vec3.atCenterOf(pos), Sounds.get("sfx.gear"), 1.2f, 1.1f);
        if (!l.getBlockState(pos).is(block("pipe_wheel_hot"))) return;
        WkMob m = boss(l, pos, "regulator");
        int[] h = m == null ? null : HISS.get(m.getUUID());
        // Left over from a fight that ended while it glowed.
        if (h == null) l.setBlock(pos, block("pipe_wheel").withPropertiesOf(l.getBlockState(pos)), 3);
        else {
            h[1] = 1;
            Fx.popup(l, Vec3.atCenterOf(pos).add(0, 1.4, 0), "SHUT!", GREEN, 1.6f);
        }
    }

    /** What one cannonball does, before armor. */
    static float ball() {
        return (float) Balance.enemyDamage(Balance.step(NS), "heavy");
    }
}
