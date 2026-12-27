package dev.worldkeepers.skills;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/** What a character is in the middle of. Never saved, gone after logout and death. */
final class State {
    /** Something that lies in the world for a while: a circle, a snare, a dome. */
    static final class Zone {
        final String kind, shape;
        final int id = ++ids;
        final ServerLevel level;
        final long born = Fight.now;
        final Set<UUID> met = new HashSet<>();
        Vec3 at, to;
        double r;
        long end;
        int color;
        float power;
        String element = "";
        Consumer<Zone> tick = z -> {}, over = z -> {};

        Zone(String kind, String shape, ServerLevel level, Vec3 at, Vec3 to, double r, int ticks, int color) {
            this.kind = kind;
            this.shape = shape;
            this.level = level;
            this.at = at;
            this.to = to;
            this.r = r;
            this.end = Fight.now + ticks;
            this.color = color;
        }

        int age() {
            return (int) (Fight.now - born);
        }

        int left() {
            return (int) (end - Fight.now);
        }

        boolean covers(LivingEntity e) {
            return e.level() == level && Math.abs(e.getY() - at.y) < 3 + r / 2 && e.position().subtract(at).horizontalDistance() < r + e.getBbWidth() / 2;
        }
    }

    static int ids;

    final Map<String, Long> until = new HashMap<>();
    final Map<String, Integer> count = new HashMap<>();
    final List<Zone> zones = new ArrayList<>();
    final List<Helper> helpers = new ArrayList<>();
    final List<Knife> knives = new ArrayList<>();
    final Deque<String> armed = new ArrayDeque<>();
    /** picked: whoever the player looked straight at with the last skill. A skill hurts them like a plain blow, peaceful or not. */
    LivingEntity target, partner, picked;
    Vec3 last = Vec3.ZERO, home;
    int still, walked, air;
    long parried, swung = -1, felled = -1, skilled = -1;
    /** The skill last used by key, and the world whose class trial is running, both "" for none. */
    String skill = "", trial = "";
    final Map<UUID, Trials.Met> met = new HashMap<>();
    int out;
    String coat = "";
    float store, bill, mend = 2;
    long mended = Fight.now;

    boolean on(String key) {
        return left(key) > 0;
    }

    int left(String key) {
        return (int) Math.max(0, until.getOrDefault(key, 0L) - Fight.now);
    }

    void set(String key, int ticks) {
        until.put(key, Fight.now + ticks);
    }

    void end(String key) {
        until.remove(key);
    }

    int n(String key) {
        return count.getOrDefault(key, 0);
    }

    int add(String key, int by) {
        return count.merge(key, by, Integer::sum);
    }

    /** True on every nth call. */
    boolean every(String key, int n) {
        if (add(key, 1) < n) return false;
        count.remove(key);
        return true;
    }

    /** The current target if it still stands. */
    LivingEntity target() {
        return target != null && target.isAlive() && !target.isRemoved() ? target : null;
    }

    /** With whom the player goes halves, or null for nobody but Jot. */
    LivingEntity partner() {
        return partner != null && partner.isAlive() && !partner.isRemoved() ? partner : null;
    }

    List<Zone> zones(String kind) {
        return zones.stream().filter(z -> z.kind.equals(kind)).toList();
    }
}
