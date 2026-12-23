package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.*;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Pictures of the inside of the museum for the harness. */
public final class QaMuseum {
    private QaMuseum() {}

    static Vec3 rel(ServerPlayer p, String point, double x, double y, double z) {
        BlockPos o = WorldSystem.find(p.server, "museum:orrery"), g = WorldSystem.find(p.server, "museum:hall_gate"), at = WorldSystem.find(p.server, "museum:" + point);
        Vec3 v = new Vec3(x, y, z);
        if (point.equals("orrery")) {
            int dx = g.getX() - o.getX(), dz = g.getZ() - o.getZ(), sx = Math.abs(dx) > Math.abs(dz) ? Integer.signum(dx) : 0, sz = sx == 0 ? Integer.signum(dz) : 0;
            v = new Vec3(x * sz + z * sx, y, z * sz - x * sx);
        } else {
            var s = WorldSystem.siteAt(p.server.getLevel(Worldkeepers.dimension("museum")), at, 0);
            v = switch (s.rotation()) { case NONE -> v; case CLOCKWISE_90 -> new Vec3(-z, y, x); case CLOCKWISE_180 -> new Vec3(-x, y, -z); default -> new Vec3(z, y, -x); };
        }
        return at.getCenter().add(v);
    }

    static void view(String name, String point, double x, double y, double z, double tx, double ty, double tz, int ticks, java.util.function.Consumer<ServerPlayer> before) {
        Scenes.add(name, mc -> server(mc, p -> {
            before.accept(p);
            aim(p, rel(p, point, x, y, z), rel(p, point, tx, ty, tz));
            Sched.in(ticks - 20, () -> {
                var in = WorldSystem.siteAt(p.serverLevel(), p.blockPosition(), 0);
                System.out.println("QA " + name + ": eye in " + p.serverLevel().getBlockState(BlockPos.containing(p.getEyePosition())) + " at " + p.blockPosition() + ", " + (in == null ? "no site" : in.id() + " " + in.rotation() + " " + in.box()));
            });
        }), ticks);
    }

    static void done(ServerPlayer p) {
        Facts.set(p.server, "museum:attendant", "done");
    }

    /** Every copy of the small places within reach, by building. */
    @SuppressWarnings("unchecked")
    static java.util.Map<String, java.util.List<WorldSystem.Site>> small(ServerPlayer p) {
        var out = new java.util.TreeMap<String, java.util.List<WorldSystem.Site>>();
        try {
            Class<?> plan = Class.forName("dev.worldkeepers.world.Plan");
            var of = plan.getDeclaredMethod("of", net.minecraft.world.level.Level.class);
            var near = plan.getDeclaredMethod("near", int.class, int.class, int.class, int.class);
            of.setAccessible(true);
            near.setAccessible(true);
            for (Object o : (java.util.List<Object>) near.invoke(of.invoke(null, Worldkeepers.level(p.server, "museum")), -900, -900, 900, 900)) {
                var f = o.getClass().getDeclaredField("site");
                f.setAccessible(true);
                WorldSystem.Site s = (WorldSystem.Site) f.get(o);
                out.computeIfAbsent(s.id(), k -> new java.util.ArrayList<>()).add(s);
            }
        } catch (ReflectiveOperationException e) {
            System.out.println("QA small places: " + e);
        }
        return out;
    }

    /** in front of a small place, or anywhere in it: x y z from its base, as built. */
    static void place(String id, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("s_" + id, mc -> server(mc, p -> {
            var all = small(p);
            if (id.equals("great_picture")) all.forEach((k, v) -> System.out.println("QA " + v.size() + " x " + k));
            var s = all.getOrDefault("museum:" + id, java.util.List.of()).stream().findFirst().orElse(null);
            if (s == null) {
                System.out.println("QA nowhere: " + id);
                return;
            }
            Vec3 c = s.center().getCenter();
            aim(p, c.add(turn(s, new Vec3(x, y, z))), c.add(turn(s, new Vec3(tx, ty, tz))));
        }), 260);
    }

    static Vec3 turn(WorldSystem.Site s, Vec3 v) {
        return switch (s.rotation()) { case NONE -> v; case CLOCKWISE_90 -> new Vec3(-v.z, v.y, v.x); case CLOCKWISE_180 -> new Vec3(-v.x, v.y, -v.z); default -> new Vec3(v.z, v.y, -v.x); };
    }

    static void aim(ServerPlayer p, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(Worldkeepers.level(p.server, "museum"), from.x, from.y - 1.6, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    static void server(net.minecraft.client.Minecraft mc, java.util.function.Consumer<ServerPlayer> run) {
        var u = mc.player.getUUID();
        mc.getSingleplayerServer().execute(() -> run.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(u)));
    }

    /** The arena while its boss is awake and down to a quarter. */
    static void fight(String boss, String mid, double x, double y, double z, double tx, double ty, double tz) {
        Scenes.add("f_" + boss, mc -> server(mc, p -> {
            aim(p, rel(p, mid, x, y, z), rel(p, mid, tx, ty, tz));
            Sched.in(130, () -> {
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 400, 4, true, false));
                MobSystem.wake(p, "museum:" + boss);
            });
            Sched.in(170, () -> {
                WkMob m = MobSystem.find(p.serverLevel(), "museum:" + boss);
                System.out.println("QA " + boss + (m == null ? " did not wake" : " wakes, target " + (m.getTarget() != null)));
                if (m != null) m.setHealth(m.getMaxHealth() * .28f);
            });
            Sched.in(338, () -> aim(p, rel(p, mid, x, y, z), rel(p, mid, tx, ty, tz)));
            Sched.in(352, () -> {
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                WkMob m = MobSystem.find(p.serverLevel(), "museum:" + boss);
                System.out.println("QA " + boss + " after: phase " + (m == null ? "gone" : m.phase()) + ", player health " + p.getHealth());
                if (m != null) m.setHealth(m.getMaxHealth());
            });
        }), 346);
    }

    static void ticket(ServerPlayer p, String when) {
        var in = WorldSystem.siteAt(p.serverLevel(), p.blockPosition(), 0);
        System.out.println("QA ticket " + when + ": " + p.level().dimension().location() + " " + p.blockPosition() + ", " + (in == null ? "no site" : in.id()));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, dev.worldkeepers.story.StorySystem.stack("museum:day_ticket"));
        p.setShiftKeyDown(true);
        p.gameMode.useItem(p, p.serverLevel(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
        p.setShiftKeyDown(false);
    }

    /** Sneak and use: in from the city, home from the Closed Wing, home from the open lawn, then back to the city. */
    static void tickets() {
        Scenes.add("m13_ticket", mc -> server(mc, p -> {
            Facts.set(p.server, "museum:gate", "open");
            ServerLevel city = p.server.overworld();
            p.teleportTo(city, city.getSharedSpawnPos().getX(), city.getSharedSpawnPos().getY() + 2, city.getSharedSpawnPos().getZ(), 0, 0);
            Sched.in(60, () -> ticket(p, "1 city"));
            Sched.in(200, () -> ticket(p, "2 should be the rotunda, now goes out"));
            Sched.in(300, () -> ticket(p, "3 should be the city, now goes in"));
            Sched.in(440, () -> aim(p, rel(p, "closed_mid", 0, 2, 20), rel(p, "closed_mid", 0, 2, 0)));
            Sched.in(540, () -> ticket(p, "4 wing"));
            Sched.in(680, () -> {
                System.out.println("QA ticket 5 should be the rotunda: " + p.blockPosition());
                Vec3 lawn = rel(p, "closed_mid", 0, 0, 60);
                p.teleportTo(p.serverLevel(), lawn.x, lawn.y + 1, lawn.z, 0, 0);
            });
            Sched.in(760, () -> ticket(p, "6 lawn"));
            Sched.in(900, () -> ticket(p, "7 should be the rotunda, now goes out"));
            Sched.in(1000, () -> System.out.println("QA ticket 8 should be the city: " + p.level().dimension().location() + " " + p.blockPosition()));
        }), 1060);
    }

    public static void init() {
        tickets();
        Scenes.add("m1_arrival", mc -> { var u = mc.player.getUUID(); mc.getSingleplayerServer().execute(() -> WorldSystem.warp(mc.getSingleplayerServer().getPlayerList().getPlayer(u), "museum")); }, 300);
        view("m2_floor", "orrery", 20, -50, 12, -10, 8, -10, 220, p -> {});
        view("m3_gallery", "orrery", -41, -10, 6, 20, -8, -10, 220, p -> {});
        view("m4_dome", "orrery", -30, 14, 12, 15, 38, -15, 220, p -> {});
        view("m5_trophies", "orrery", 26, -64.5, 25, 37, -65, -4, 260, p -> Content.all("mobs").keySet().forEach(id -> { if (MobDef.of(id).kind.endsWith("boss")) Keeper.of(p).sub("bosses").putInt(id, 1); }));
        view("m6_vault", "orrery", 8, -83, 13, 0, -80, -17, 260, QaMuseum::done);
        view("m7_night", "orrery", 0, -35, 38, 0, -12, 0, 300, p -> { done(p); Facts.set(p.server, "museum:night_from", "" + Worldkeepers.level(p.server, "museum").getGameTime()); });
        view("m8_closed", "closed_mid", -14, 2, 28, 4, 16, -20, 260, p -> {});
        view("m9_sun", "fut_sun_mid", 0, 2, 26, 0, 24, -10, 260, p -> {});
        view("m9_tea", "fut_tea_mid", 6, 3, 26, -2, 9, -12, 260, p -> {});
        view("m9_moon", "fut_moon_mid", 0, 3, 20, 0, 14, -14, 420, p -> {});
        view("b_outside", "box_inherit", 26, 16, 44, 12, 8, 8, 260, p -> {});
        for (String b : java.util.List.of("inherit", "release", "destroy", "complete")) view("b_" + b, "box_" + b, 5, 2, 3, -3, 3, -8, 200, p -> {});
        view("m10_gallery", "hall_mid", 0, 4, 26, 0, 7, -24, 260, p -> {});
        view("m11_stores", "dial_mid", 0, 5, 11, 0, 13, -14, 260, p -> {});
        view("m12_lamp", "lamp_mid", 0, 4, 15, 0, 6, -8, 260, p -> {});
        for (String[] e : new String[][]{{"ferry", "-6"}, {"oven", "-9"}, {"pond", "-14"}, {"bees", "-14"}, {"school", "-14"}}) view("e_" + e[0], "sc_" + e[0], 0, 2.2, 0, 0, 4.5, Double.parseDouble(e[1]), 170, p -> {});
        place("great_picture", 6, 16, 26, 0, 9, 0);
        place("cold_store", 8, 5, 18, 0, 4, 0);
        place("the_queue", 10, 7, 20, 0, 0, -8);
        place("fallen_planet", 3, 5, 24, 0, 7, 0);
        place("clock_tree", 3, 3, 22, 0, 13, 0);
        place("other_weather", 5, 4, 16, 0, 7, 0);
        place("crate_stack", 8, 5, 22, 0, 12, 0);
        place("glasshouse", 8, 5, 28, 0, 9, 0);
        place("bandstand", 6, 5, 24, 0, 12, 0);
        fight("light_man", "lamp_mid", 0, 4, 15, 0, 3, -8);
        fight("quarter_to", "dial_mid", 2, 6, 11, 0, 1, -6);
        fight("exhibit_88", "hall_mid", 2, 5, -9, 0, 2, -27);
        fight("crate_ninety", "crate_mid", 0, 7, 14, 0, 0, -4);
        fight("attendant", "closed_mid", -8, 5, 22, 0, 6, -10);
        fight("long_afternoon", "fut_tea_mid", 4, 6, 24, 0, 2, -8);
        fight("full_moon", "fut_moon_mid", 0, 6, 20, 0, 6, -12);
        fight("sunkeeper_devoured", "fut_sun_mid", 0, 6, 24, 0, 6, -10);
    }
}