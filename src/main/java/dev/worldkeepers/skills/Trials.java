package dev.worldkeepers.skills;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.skills.SkillNet.Shape;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The class trials, one per world. They count only while the quest is open and the player is in its world, and end with the signal "trial:world". */
public final class Trials {
    /** What happened to one enemy: skill to the tick it last hit. */
    static final class Met {
        final Map<String, Long> skills = new HashMap<>();
        boolean plain, stood, counted;
        long seen;
    }

    /** How often. The quest texts of the plan say the same in words. */
    public static final Map<String, Integer> NEED = Map.ofEntries(Map.entry("firstmark", 10), Map.entry("museum", 10), Map.entry("workshop", 5), Map.entry("buried_sun", 8), Map.entry("last_migration", 10), Map.entry("sleeping_kingdom", 10),
            Map.entry("bone_orchard", 8), Map.entry("borrowed_moon", 8), Map.entry("seventh_expedition", 10), Map.entry("false_heaven", 10), Map.entry("empty_throne", 12));
    /** A skill counts as the reason for a kill for that long after it hit. */
    private static final int SOON = 60;
    /** Skills that do no harm themselves: a plain blow shortly after belongs to them. */
    private static final Set<String> SOFT = Set.of("kick_off", "move_it", "swap", "behind_me", "counterattack", "good_dog");
    /** Skills that work by themselves inside another one. */
    private static final Map<String, String> WITH = Map.of("long_word", "unbroken", "whole_page", "unbroken", "totem", "spare_parts", "pin", "off_the_wall", "fan", "off_the_wall");
    private static final Set<String> STATUES = Set.of("chipped_cherub", "gold_mender", "faller");
    private static final double CIRCLE = 5;
    private static final List<WkMob> DUMMIES = new ArrayList<>();

    private Trials() {}

    static void init() {
        for (String ns : NEED.keySet()) Hooks.STEPS.put(quest(ns) + " 1", p -> text(p, ns));
    }

    /** The id of the quest of a trial, "museum:trial". */
    public static String quest(String ns) {
        return Content.objects(Design.world(ns), "quests").stream().filter(q -> Content.str(q, "kind", "").equals("class")).map(q -> ns + ":" + Content.str(q, "id", "")).findFirst().orElse(ns + ":trial");
    }

    /** "7 of 10", or "" before the first one. */
    public static String text(ServerPlayer p, String ns) {
        int n = Keeper.of(p).sub("trials").getInt(ns);
        return n == 0 ? "" : Math.min(n, NEED.get(ns)) + " of " + NEED.get(ns);
    }

    private static Met met(State s, LivingEntity e) {
        Met m = s.met.computeIfAbsent(e.getUUID(), k -> new Met());
        m.seen = Fight.now;
        return m;
    }

    /** A skill hits somebody, or helps against them. */
    static void touch(ServerPlayer p, LivingEntity e, String skill) {
        State s = Fight.state(p);
        if (s.trial.isEmpty() || !Fight.foe(p, e)) return;
        Met m = met(s, e);
        m.skills.put(skill, Fight.now);
        if (WITH.containsKey(skill) && Nodes.has(p, WITH.get(skill))) m.skills.put(WITH.get(skill), Fight.now);
        if (Mage.overlap(p, e) > 1) m.skills.put("overlap", Fight.now);
        boolean ok = switch (s.trial) {
            case "firstmark" -> m.skills.keySet().stream().anyMatch(id -> step(p, id) == 0) && !m.counted;
            case "workshop" -> m.skills.values().stream().filter(t -> Fight.now - t <= 200).count() >= 3;
            case "borrowed_moon" -> s.air > 2 && !m.counted;
            default -> false;
        };
        if (!ok) return;
        if (s.trial.equals("workshop")) m.skills.clear();
        else m.counted = true;
        add(p, s);
    }

    /** A blow or shot of a weapon. Skills that work by themselves are in it, or it is a plain one. */
    static void blow(ServerPlayer p, State s, Fight.Hit h) {
        if (s.trial.isEmpty()) return;
        LivingEntity t = h.target();
        List<String> in = new ArrayList<>();
        if (h.melee()) {
            if (Nodes.has(p, "bloodlust")) in.add("bloodlust");
            if (Nodes.has(p, "frenzy") && s.on("chain") && s.n("chain") >= 8) in.add("frenzy");
            if (Nodes.has(p, "reach")) in.add("reach");
            for (String id : List.of("riposte", "elemental_edge", "phantom_dance", "undying_rage")) if (s.on(id)) in.add(id);
        } else {
            if (Archer.FROM.containsKey(h.shot())) in.add(Archer.FROM.get(h.shot()));
            if (Nodes.has(p, "long_breath") && Archer.full(h.shot())) in.add("long_breath");
            if (Nodes.has(p, "hang_time") && s.air > 2) in.add("hang_time");
            for (String id : List.of("never_landed", "one_arrow")) if (s.on(id)) in.add(id);
        }
        if (s.on("nobody_falls")) in.add("nobody_falls");
        if (s.on("that_one") && t == s.target()) in.add("that_one");
        for (State.Zone z : s.zones) {
            if (z.kind.equals("dome") && z.covers(p) || Set.of("circle", "crack").contains(z.kind) && z.covers(t)) in.add(z.kind);
            if (z.kind.equals("line")) in.add("hold_the_line");
        }
        if (SOFT.contains(s.skill) && Fight.now - s.skilled <= 100) in.add(s.skill);
        if (in.isEmpty()) plain(s, t);
        else in.forEach(id -> touch(p, t, id));
    }

    /** A blow without any skill. */
    static void plain(State s, LivingEntity t) {
        if (!s.trial.isEmpty()) met(s, t).plain = true;
    }

    static void killed(ServerPlayer p, LivingEntity e) {
        State s = Fight.state(p);
        if (s.trial.isEmpty() || !(e instanceof net.minecraft.world.entity.Mob)) return;
        String id = e instanceof WkMob w ? w.id().substring(w.id().indexOf(':') + 1) : "";
        if (s.trial.equals("seventh_expedition")) {
            if (s.out == 0 && inside(p)) add(p, s);
            return;
        }
        Met m = s.met.remove(e.getUUID());
        if (m == null) return;
        List<String> soon = m.skills.entrySet().stream().filter(k -> Fight.now - k.getValue() <= SOON).sorted(Map.Entry.<String, Long>comparingByValue().reversed()).map(Map.Entry::getKey).toList();
        if (soon.isEmpty()) return;
        boolean ok = switch (s.trial) {
            case "museum" -> id.equals("not_yet") && soon.stream().anyMatch(k -> second(p, k));
            case "buried_sun" -> id.equals("cinderling");
            case "last_migration" -> !m.stood;
            case "sleeping_kingdom" -> m.skills.containsValue(Fight.now) && WorldSystem.mirror("sleeping_kingdom") > 0 && e.getX() > WorldSystem.mirror("sleeping_kingdom") / 2.0;
            case "bone_orchard" -> !m.plain && at(p, "orchard");
            case "false_heaven" -> STATUES.contains(id);
            case "empty_throne" -> other(p, soon);
            default -> false;
        };
        if (ok) add(p, s);
        else if (s.trial.equals("empty_throne")) Fight.say(p, "Class trial: the same skill again doesn't count. Use another one.");
    }

    /** Which skill won last, for the trial that never wants the same twice in a row. */
    private static boolean other(ServerPlayer p, List<String> skills) {
        var tag = Keeper.of(p).sub("trials");
        String next = skills.stream().filter(k -> !k.equals(tag.getString("last"))).findFirst().orElse(null);
        if (next != null) tag.putString("last", next);
        return next != null;
    }

    /** An enemy got through. */
    static void hurt(ServerPlayer p, State s, LivingEntity by) {
        if (s.trial.equals("buried_sun") && by instanceof WkMob w && w.id().equals("buried_sun:cinderling")) again(p, s, "A Cinderling touched you.");
        if (s.trial.equals("false_heaven") && Fight.foe(p, by)) again(p, s, "You were hit.");
    }

    static void tick(ServerPlayer p, State s) {
        if (p.tickCount % 20 == 3) {
            s.trial = open(p);
            s.met.values().removeIf(m -> Fight.now - m.seen > 1200);
        }
        if (s.trial.equals("last_migration") && s.still == 40) {
            boolean busy = false;
            for (Met m : s.met.values()) if (!m.stood && Fight.now - m.seen < 200) busy = m.stood = true;
            if (busy) Fight.say(p, "Class trial: you stood still. The enemies you already hit don't count.");
        }
        if (s.trial.equals("seventh_expedition")) circle(p, s);
    }

    /** The world whose trial this player is on and stands in, or "". */
    private static String open(ServerPlayer p) {
        String ns = Worldkeepers.ns(p.level());
        return NEED.containsKey(ns) && Keeper.of(p).sub("trials").getInt(ns) < NEED.get(ns) && Quests.state(p, quest(ns)).contains("step:") ? ns : "";
    }

    private static void add(ServerPlayer p, State s) {
        String ns = s.trial;
        var tag = Keeper.of(p).sub("trials");
        tag.putInt(ns, tag.getInt(ns) + 1);
        Fight.say(p, "Class trial: " + text(p, ns));
        Fight.sound(p.level(), p.position(), net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, .6f, 1.2f);
        if (tag.getInt(ns) < NEED.get(ns)) return;
        s.trial = "";
        s.met.clear();
        clear(p);
        Hooks.signal(p, "trial:" + ns);
    }

    private static void again(ServerPlayer p, State s, String why) {
        s.met.clear();
        if (Keeper.of(p).sub("trials").getInt(s.trial) == 0) return;
        Keeper.of(p).sub("trials").putInt(s.trial, 0);
        Fight.say(p, "Class trial: " + why + " Start again.");
    }

    // Which skill

    /** 0 for the first skill of a path, 1 for the second. -1 if it is none. */
    private static int step(ServerPlayer p, String id) {
        Tree.Clazz c = Tree.of(Keeper.of(p).tag());
        Tree.Node n = c == null ? null : c.nodes().get(id);
        return n == null || n.kind() != Tree.Kind.TECH ? -1 : n.step();
    }

    /** The second one of a path, or the first one of a second path. */
    private static boolean second(ServerPlayer p, String id) {
        var tag = Keeper.of(p).tag();
        int step = step(p, id);
        return step > 0 || step == 0 && !tag.getCompound("bar").getString("0").equals(id) && Tree.of(tag).all().stream().filter(n -> n.kind() == Tree.Kind.TECH && Tree.owns(tag, n.id())).count() > 1;
    }

    // Where

    private static boolean at(ServerPlayer p, String place) {
        String ns = Worldkeepers.ns(p.level());
        JsonObject plan = Content.objects(Design.world(ns), "places").stream().filter(o -> Content.str(o, "id", "").equals(place)).findFirst().orElse(new JsonObject());
        java.util.function.Predicate<JsonObject> it = z -> z != null && (Content.str(z, "id", "").equals(place) || Set.of(Content.str(plan, "name", "?"), Content.str(plan, "was", "??")).contains(Content.str(z, "name", "")));
        return Content.objects(Content.world(ns), "zones").stream().noneMatch(it) || it.test(WorldSystem.zone(p.serverLevel(), p.blockPosition()));
    }

    /** The white circle: the mark "point:trial_circle" in the camp, else beside the camp keeper. */
    private static BlockPos centre(ServerPlayer p) {
        BlockPos at = WorldSystem.find(p.server, "seventh_expedition:trial_circle");
        return at != null ? at : WorldSystem.find(p.server, "seventh_expedition:tib");
    }

    private static boolean inside(ServerPlayer p) {
        BlockPos c = centre(p);
        return c != null && Vec3.atBottomCenterOf(c).subtract(p.position()).horizontalDistance() <= CIRCLE && Math.abs(p.getY() - c.getY()) < 6;
    }

    /** Straw dummies come one after the other for whoever stands in the circle. */
    private static void circle(ServerPlayer p, State s) {
        BlockPos c = centre(p);
        if (c == null || p.tickCount % 10 != 0) return;
        ServerLevel level = p.serverLevel();
        Vec3 at = Vec3.atBottomCenterOf(c);
        if (at.distanceTo(p.position()) < 64 && p.tickCount % 20 == 0) Fx.send(p, new Shape(-1_900_000, "circle", 0, at.add(0, .05, 0), at, (float) CIRCLE, Fight.WHITE, 30, ""));
        DUMMIES.removeIf(d -> !d.isAlive());
        if (!inside(p)) {
            // Two seconds, because some skills carry one out for a moment.
            if (Keeper.of(p).sub("trials").getInt(s.trial) == 0 && mine(p).isEmpty() || (s.out += 10) < 40) return;
            clear(p);
            again(p, s, "You left the circle.");
            return;
        }
        s.out = 0;
        if (p.tickCount % 40 != 0 || mine(p).size() >= 3) return;
        for (int i = 0; i < 12; i++) {
            Vec3 to = Fight.safe(level, p, at.add(new Vec3(CIRCLE + 3, 0, 0).yRot(p.getRandom().nextFloat() * 6.28f)));
            if (to == null) continue;
            WkMob d = MobSystem.spawn(level, "seventh_expedition:straw_recruit", BlockPos.containing(to));
            if (d == null) return;
            d.setTarget(p);
            d.addTag("trial:" + p.getUUID());
            DUMMIES.add(d);
            return;
        }
    }

    private static List<WkMob> mine(ServerPlayer p) {
        return DUMMIES.stream().filter(d -> d.isAlive() && d.getTags().contains("trial:" + p.getUUID())).toList();
    }

    static void clear(ServerPlayer p) {
        mine(p).forEach(net.minecraft.world.entity.Entity::discard);
    }
}
