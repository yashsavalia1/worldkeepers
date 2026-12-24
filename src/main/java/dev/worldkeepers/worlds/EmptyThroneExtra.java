package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.Spread;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.worlds.EmptyThrone.*;

/** The tricks of the six rulers, and the Chalk King with the old bosses he draws. */
final class EmptyThroneExtra {
    static final String KING = NS + "first_draft";
    /** These need something of their own world, so nobody can fight them here. */
    private static final Set<String> NOT = Set.of(KING, "sleeping_kingdom:osbert", "borrowed_moon:hale", "seventh_expedition:regulator", "museum:attendant");
    /** Ticks he needs for a drawing, pairs he can draw, good hits each copy stands. */
    static final int DRAWING = 150, PAIRS = 3, HITS = 22;

    private EmptyThroneExtra() {}

    private interface Trick {
        /** True when it is over. */
        boolean go(WkMob m, LivingEntity t, ServerLevel l, int tick);
    }

    private static void trick(String id, Trick run) {
        Hooks.attack(NS + id, (m, t, json, tick) -> t == null || run.go(m, t, (ServerLevel) m.level(), tick));
    }

    static void init() {
        trick("swap", (m, t, l, tick) -> {
            Vec3 a = m.position(), b = t.position();
            m.teleportTo(b.x, b.y, b.z);
            t.teleportTo(a.x, a.y, a.z);
            Fx.popup(l, a.add(0, 2, 0), "SWAP!", 0x2F5D8C, 1.2f);
            return true;
        });
        rulers();
        trick("chalk_wall", (m, t, l, tick) -> {
            Vec3 d = flat(m, t);
            for (int i = -4; i <= 4; i++) blow(m, t.position().add(-d.z * i * 2.6, 0, d.x * i * 2.6), 1.6, 24, .9, 0x2F5D8C, null);
            return true;
        });
        trick("draw", EmptyThroneExtra::draw);
        WkMob.RIDDLES.add(m -> m.contentId().equals(KING) && m.isInvulnerable());
        WkMob.IN_VAIN.add((m, p) -> {
            Drawing d = m.contentId().equals(KING) ? KINGS.get(m) : null;
            if (d == null || p.tickCount - d.told < 60 && p.tickCount >= d.told) return;
            d.told = p.tickCount;
            Fx.popup(p.serverLevel(), m.getEyePosition().add(0, .7, 0), "NOT ME. THEM.", CHALK, 1.5f);
            bar(p, "Nothing hurts the Chalk King while his drawings stand. Beat both!", CHALK);
            d.copies.forEach(c -> c.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false)));
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            for (ServerLevel l : s.getAllLevels()) Chalk.of(l).wipe(l);
            if (s.getTickCount() % 10 == 0) List.copyOf(KINGS.keySet()).forEach(EmptyThroneExtra::reign);
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> {
            if (e instanceof WkMob m && m.contentId().equals(KING) && !m.guest) KINGS.putIfAbsent(m, new Drawing());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            KINGS.clear();
            LAMPS.clear();
            SAT.clear();
            OUT.clear();
        });
    }

    // --- the six rulers -----------------------------------------------------------------------------------------------

    private static void rulers() {
        trick("put_out", (m, t, l, tick) -> {
            BlockPos fire = null;
            for (BlockPos q : BlockPos.betweenClosed(m.blockPosition().offset(-24, -2, -24), m.blockPosition().offset(24, 2, 24))) if (is(l, q, "lit_fire") && (fire == null || q.distSqr(m.blockPosition()) < fire.distSqr(m.blockPosition()))) fire = q.immutable();
            if (fire == null) return true;
            if (tick % 10 == 0) m.getNavigation().moveTo(fire.getX(), fire.getY(), fire.getZ(), 1.3);
            if (!fire.closerThan(m.blockPosition(), 4) && tick < 120) return false;
            turn(l, fire, "cold_fire");
            Fx.popup(l, fire.getCenter().add(0, 1.2, 0), "PFFT.", FROST);
            return true;
        });
        trick("crack", (m, t, l, tick) -> {
            m.getNavigation().stop();
            if (tick == 0) {
                Vec3 d = flat(m, t);
                for (int i = 1; i <= 8; i++) blow(m, m.position().add(d.scale(i * 2.2)), 1.8, 16 + i * 3, 1, 0xC98A4A, null);
            }
            if (tick == 44) open(m, "HE IS STUCK! HIT HIM!", 0xC98A4A);
            if (tick > 44 && tick % 12 == 0) l.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + .2, m.getZ(), 8, .8, .1, .8, .02);
            return tick >= 130;
        });
        trick("stones", (m, t, l, tick) -> {
            if (tick % 24 == 0) {
                Vec3 at = t.position();
                Fx.line(l, dust(0xEFE9DC, 1), at, at.add(0, 10, 0), .5);
                blow(m, at, 2.4, 34, 1.2, 0xC98A4A, null);
                Sched.in(34, () -> Fx.shake(l, at, 20, .8f, 8));
            }
            return tick >= 48;
        });
        trick("chair", (m, t, l, tick) -> {
            int sat = m.tickCount - SAT.getOrDefault(m.getUUID(), -1000);
            if (sat < 100) {
                m.getNavigation().stop();
                return sat >= 80 && SAT.remove(m.getUUID()) != null;
            }
            List<BlockPos> all = Dungeons.marks(l, m.blockPosition(), "own:chair");
            if (all.isEmpty()) return true;
            BlockPos chair = all.get(Math.floorMod((m.tickCount - tick) / 60, all.size()));
            Vec3 at = Vec3.atBottomCenterOf(chair);
            if (tick == 0) {
                Fx.popup(l, at.add(0, 2, 0), "A CHAIR!", 0xFFD070, 1.6f);
                players(l, m.position(), 40).forEach(p -> bar(p, "Run to the chair that lights up! The Tired King will sit down there.", 0xFFD070));
            }
            if (tick % 10 == 0) m.getNavigation().moveTo(at.x, at.y, at.z, 1.1);
            if (tick % 5 == 0) {
                Fx.ring(l, dust(0xFFD070, 1.4f), at.add(0, .2, 0), 1.6, 14);
                Fx.line(l, ParticleTypes.END_ROD, at.add(0, 1, 0), at.add(0, 5, 0), .8);
            }
            if (m.position().distanceTo(at) > 2.4 && tick < 160) return false;
            SAT.put(m.getUUID(), m.tickCount);
            m.teleportTo(at.x, at.y + .5, at.z);
            open(m, "HE SITS! HIT HIM!", 0xFFD070);
            m.say("Ahh ... finally ...");
            return false;
        });
        trick("door_punch", (m, t, l, tick) -> {
            BlockPos door = Dungeons.marks(l, m.blockPosition(), "own:door").stream().min(Comparator.comparingDouble(b -> b.distSqr(t.blockPosition()))).orElse(null);
            if (door == null) return true;
            if (tick < 24) {
                if (tick % 6 == 0) Fx.popup(l, door.getCenter().add(0, 1.6, 0), "KNOCK", 0xE0A030, 1.1f);
                return false;
            }
            if (tick == 24) {
                m.teleportTo(door.getX() + .5, door.getY(), door.getZ() + .5);
                Fx.popup(l, m.getEyePosition(), "HERE I AM!", 0xE0A030, 1.4f);
            }
            Fx.launch(m, flat(m, t).scale(1.1).add(0, .12, 0));
            if (m.distanceTo(t) < 3 && m.strike(t, 1.1)) {
                Fx.launch(t, flat(m, t).scale(.9).add(0, .4, 0));
                return true;
            }
            return tick > 44;
        });
        trick("lamps_out", (m, t, l, tick) -> {
            Spread.Room room = room(Dungeons.at(l, m.blockPosition()), m.blockPosition());
            if (room == null || tick % 8 != 0) return room == null;
            List<BlockPos> lamps = lamps(l, room);
            int n = tick / 8, stays = Math.floorMod(m.getUUID().hashCode() + (m.tickCount - tick) / 60, Math.max(1, lamps.size()));
            if (n == 0) players(l, m.position(), 45).forEach(p -> bar(p, "The lamps go out! Run to the one that still burns.", NIGHTBLUE));
            if (n >= lamps.size()) return true;
            OUT.put(room.box(), l.getGameTime() + 180);
            if (n == stays) {
                Fx.popup(l, lamps.get(n).getCenter().add(0, 1.2, 0), "HERE!", 0xFFE2A0, 1.6f);
                return false;
            }
            l.setBlock(lamps.get(n), block("hall_light_out").defaultBlockState(), 3);
            Fx.sound(l, lamps.get(n).getCenter(), Sounds.get("sfx.click"), 1.5f, 1);
            return false;
        });
        trick("tuck", (m, t, l, tick) -> {
            boolean along = Math.abs(m.getX() - t.getX()) >= Math.abs(m.getZ() - t.getZ());
            for (int i = -3; i <= 3; i++) blow(m, t.position().add(along ? i * 3.6 : 0, 0, along ? 0 : i * 3.6), 1.9, 28, .9, 0xE8E4D8, MobEffects.MOVEMENT_SLOWDOWN);
            return true;
        });
        trick("breathe", (m, t, l, tick) -> {
            m.getNavigation().stop();
            if (tick == 0) open(m, "HE BREATHES IN! HIT HIM!", 0x7FA86F);
            return tick >= 70;
        });
    }

    private static final Map<UUID, Integer> SAT = new HashMap<>();
    private static final Map<BoundingBox, List<BlockPos>> LAMPS = new HashMap<>();
    /** Until when the lamps of a great ward stay out. */
    private static final Map<BoundingBox, Long> OUT = new HashMap<>();

    /** The lamps on the stands of the great ward. */
    static List<BlockPos> lamps(ServerLevel l, Spread.Room room) {
        return LAMPS.computeIfAbsent(room.box(), b -> {
            List<BlockPos> out = new ArrayList<>();
            int y = b.minY() + 4;
            for (BlockPos q : BlockPos.betweenClosed(b.minX() + 1, y, b.minZ() + 1, b.maxX() - 1, y, b.maxZ() - 1)) if (is(l, q, "hall_light") || is(l, q, "hall_light_out")) out.add(q.immutable());
            return out;
        });
    }

    static void relight(ServerLevel l, Spread.Room room) {
        if (l.getGameTime() < OUT.getOrDefault(room.box(), 0L)) return;
        for (BlockPos b : lamps(l, room)) if (is(l, b, "hall_light_out")) l.setBlock(b, block("hall_light").defaultBlockState(), 3);
    }

    // --- the Chalk King -----------------------------------------------------------------------------------------------

    /** The state of one fight. */
    static final class Drawing {
        final List<WkMob> copies = new ArrayList<>();
        final List<String> done = new ArrayList<>();
        int pairs, told, since = -1000;
        boolean busy;
    }

    private static final Map<WkMob, Drawing> KINGS = new WeakHashMap<>();

    static Drawing drawing(WkMob king) {
        return KINGS.computeIfAbsent(king, k -> new Drawing());
    }

    /** Twice a second: he is safe while a copy stands, and draws again when both are gone. */
    private static void reign(WkMob king) {
        Drawing d = KINGS.get(king);
        d.copies.removeIf(c -> !c.isAlive());
        if (!king.isAlive() || king.state() == WkMob.State.SLEEP || king.getTarget() == null && players((ServerLevel) king.level(), king.position(), 60).isEmpty()) {
            d.copies.forEach(WkMob::discard);
            king.setInvulnerable(false);
            if (king.isAlive()) KINGS.put(king, new Drawing());
            else KINGS.remove(king);
            return;
        }
        king.setInvulnerable(!d.copies.isEmpty());
        // Something broke the drawing off.
        if (king.tickCount - d.since > DRAWING + 80) d.busy = false;
        if (!d.copies.isEmpty() || d.busy || d.pairs >= PAIRS || king.getTarget() == null || king.tickCount < 40) return;
        d.busy = true;
        d.since = king.tickCount;
        king.perform(attack(), king.getTarget());
    }

    private static JsonObject attack() {
        JsonObject a = new JsonObject();
        a.addProperty("kind", "custom");
        a.addProperty("hook", NS + "draw");
        a.addProperty("windup", 10);
        a.addProperty("cooldown", 40);
        a.addProperty("range", 60);
        a.addProperty("power", 0);
        a.addProperty("tell", "HE DRAWS!");
        a.addProperty("pose", "raise");
        a.addProperty("color", "#f4f1e8");
        return a;
    }

    private static boolean draw(WkMob m, LivingEntity t, ServerLevel l, int tick) {
        Drawing d = drawing(m);
        m.getNavigation().stop();
        if (tick == 0) {
            open(m, "HE DRAWS! HIT HIM NOW!", CHALK);
            players(l, m.position(), 50).forEach(p -> bar(p, d.pairs == 0 ? "The Chalk King draws two old bosses. Hit him while he draws!" : "Both are beaten! Hit him while he draws the next two!", CHALK));
        }
        Vec3[] at = {spot(m, l, 1), spot(m, l, -1)};
        if (tick % 6 == 0) for (Vec3 v : at) Fx.ring(l, dust(CHALK, 1.6f), v.add(0, .15 + 3. * tick / DRAWING, 0), 1.8, 26);
        if (tick < DRAWING) return false;
        d.busy = false;
        d.pairs++;
        for (Vec3 v : at) {
            WkMob c = copy(l, m, d, BlockPos.containing(v), t);
            if (c != null) d.copies.add(c);
        }
        m.setInvulnerable(!d.copies.isEmpty());
        return true;
    }

    /** Left and right of him, on the floor of the throne. */
    private static Vec3 spot(WkMob m, ServerLevel l, int side) {
        BlockPos home = MobSystem.home(l.getServer(), KING) == null ? m.blockPosition() : MobSystem.home(l.getServer(), KING).pos();
        BlockPos c = home.closerThan(m.blockPosition(), 60) ? home : m.blockPosition();
        return Vec3.atBottomCenterOf(c.offset(side * 12, 0, 4));
    }

    static List<String> old() {
        return Bosses.all().stream().filter(Bosses.Boss::last).map(b -> b.mobs().isEmpty() ? "" : b.mobs().getFirst()).filter(id -> !NOT.contains(id) && MobDef.ALL.containsKey(id)).toList();
    }

    /** An old final boss out of chalk: as strong as this world, but it does not last long. */
    private static WkMob copy(ServerLevel l, WkMob king, Drawing d, BlockPos at, LivingEntity t) {
        List<String> left = new ArrayList<>(old());
        left.removeAll(d.done);
        if (left.isEmpty()) return null;
        String who = left.get(king.getRandom().nextInt(left.size()));
        d.done.add(who);
        WkMob c = MobSystem.spawn(l, who, at);
        if (c == null) return null;
        c.guest = true;
        c.home(at);
        int step = Balance.step("empty_throne");
        c.fit(Balance.weapon(step), Balance.threat(step));
        c.tough *= HITS / Math.max(HITS, Content.num(c.json(), "hits", 100));
        c.fierce *= .7;
        String name = Bosses.by(who) == null ? "Drawing" : Bosses.by(who).name();
        c.setCustomName(Component.literal(name + ", in chalk"));
        Fx.sphere(l, dust(CHALK, 1.6f), at.getCenter().add(0, 1.5, 0), 2, 60);
        Fx.popup(l, at.getCenter().add(0, 3.5, 0), name.toUpperCase(Locale.ROOT) + "!", CHALK, 1.6f);
        if (t instanceof ServerPlayer p) c.begin(p);
        else c.setTarget(t);
        Worldkeepers.LOG.info("The Chalk King draws {}", who);
        return c;
    }

    // --- small helpers ------------------------------------------------------------------------------------------------

    /** Stops for a moment, with big words for everybody. */
    private static void open(WkMob m, String text, int color) {
        ServerLevel l = (ServerLevel) m.level();
        Fx.popup(l, m.getEyePosition().add(0, .8, 0), text, color, 1.7f);
        Fx.sound(l, m.position(), Sounds.get("sfx.boss_stagger"), 1.2f, 1);
    }

    private static Vec3 flat(LivingEntity from, LivingEntity to) {
        Vec3 d = to.position().subtract(from.position()).multiply(1, 0, 1);
        return d.lengthSqr() < .01 ? new Vec3(1, 0, 0) : d.normalize();
    }

    static List<ServerPlayer> players(ServerLevel l, Vec3 at, double r) {
        return l.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(at) <= r);
    }

    /** A ring on the floor, and the blow that lands there. */
    private static void blow(WkMob by, Vec3 at, double r, int in, double power, int color, Holder<MobEffect> effect) {
        ServerLevel l = (ServerLevel) by.level();
        Danger.ring(l, at, r, in, color);
        Sched.in(in, () -> {
            if (!by.isAlive()) return;
            l.sendParticles(ParticleTypes.POOF, at.x, at.y + .3, at.z, 12, r / 2, .2, r / 2, .02);
            Fx.sound(l, at, Sounds.get("sfx.hit_stone"), .8f, .8f);
            for (ServerPlayer p : players(l, at, r + 2)) {
                if (Math.hypot(p.getX() - at.x, p.getZ() - at.z) > r || Math.abs(p.getY() - at.y) > 2.5) continue;
                by.strike(p, power);
                if (effect != null) p.addEffect(new MobEffectInstance(effect, 50, 2));
            }
        });
    }

    /** Blocks that stand in empty air for a while. Saved with the level, so that a crash does not leave them there for ever. */
    public static final class Chalk extends SavedData {
        private record Line(BlockState now, long due) {}

        private final Map<BlockPos, Line> lines = new HashMap<>();

        public static Chalk of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Chalk::new, Chalk::read, null), "empty_throne_chalk");
        }

        public static Chalk read(CompoundTag tag, HolderLookup.Provider lookup) {
            Chalk out = new Chalk();
            var blocks = lookup.lookupOrThrow(Registries.BLOCK);
            for (var t : tag.getList("lines", 10)) {
                CompoundTag c = (CompoundTag) t;
                out.lines.put(BlockPos.of(c.getLong("at")), new Line(NbtUtils.readBlockState(blocks, c.getCompound("now")), c.getLong("due")));
            }
            return out;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            ListTag list = new ListTag();
            lines.forEach((p, l) -> {
                CompoundTag c = new CompoundTag();
                c.putLong("at", p.asLong());
                c.put("now", NbtUtils.writeBlockState(l.now));
                c.putLong("due", l.due);
                list.add(c);
            });
            tag.put("lines", list);
            return tag;
        }

        /** Only ever into empty air. */
        public void draw(ServerLevel level, BlockPos at, BlockState now, int ticks) {
            if (!level.getBlockState(at).isAir()) return;
            level.setBlock(at, now, 3);
            lines.put(at.immutable(), new Line(now, level.getGameTime() + ticks));
            setDirty();
        }

        /** Takes away what is due. A line in a chunk nobody has loaded waits until somebody comes by. */
        public void wipe(ServerLevel level) {
            if (lines.isEmpty()) return;
            long time = level.getGameTime();
            if (lines.entrySet().removeIf(e -> {
                if (time < e.getValue().due || !level.isLoaded(e.getKey())) return false;
                if (level.getBlockState(e.getKey()).is(e.getValue().now.getBlock())) level.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), 3);
                return true;
            })) setDirty();
        }
    }
}
