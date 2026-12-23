package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.NightShift;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Pictures of The Night Shift for the harness. The halls only exist while somebody works in them. */
public final class QaNight {
    private QaNight() {}

    public static void init() {
        for (String h : "stokehole carousel platform banquet dormitory ribcage crater drill_yard cloister antechamber library clockwork greenhouse theatre rink rooftops aquarium chess kitchen lost_property observatory blueprint bellows toybox gallery".split(" ")) hall("room_" + h, "FIGHT");
        for (String h : List.of("round", "dial", "garden")) hall("arena_" + h, "FIGHT");
        for (String[] q : new String[][]{{"tea", "REST"}, {"shop", "SHOP"}, {"vault", "TREASURE"}, {"coin", "GAMBLE"}, {"portraits", "EVENT"}, {"puzzle", "PUZZLE"}}) hall("room_" + q[0], q[1]);
        for (String[] b : new String[][]{{"supervisor", "arena_dial"}, {"lost_property", "arena_round"}}) scene("boss_" + b[0], 230, p -> {
            work(p);
            NightShift.jump(p, "BOSS", b[1], "night_shift:" + b[0]);
            Sched.in(180, () -> look(p, NightShift.spot(p, "center").add(6, 3, 12), NightShift.spot(p, "center").add(0, 2.5, -4)));
        });
        scene("notes", 70, p -> {
            NightShift.win(p);
            Vec3 v = NightShift.spot(p, "prize");
            look(p, v.add(0, 1, 8), v.add(0, 1, 0));
        });
        scene("doors", 170, p -> {
            work(p);
            NightShift.jump(p, "FIGHT", "arena_garden", "");
            Sched.in(100, () -> {
                NightShift.win(p);
                Vec3 v = NightShift.spot(p, "door_2");
                look(p, v.add(0, 1.5, 11), v.add(0, 1.5, 0));
            });
        });
        scene("lobby", 200, p -> {
            NightShift.quit(p);
            WorldSystem.warp(p, "night_shift");
            Sched.in(140, () -> look(p, p.position().add(0, 5, 0), p.position().add(0, 2, -30)));
        });
        scene("lobby_corner", 30, p -> look(p, p.position().add(6, -3, -12), p.position().add(-14, -5, -24)));
        for (int i = 0; i < 4; i++) {
            int n = i;
            scene("blank_" + i, i == 0 ? 260 : 190, p -> {
                if (n == 0) NightShift.play(List.of(p), 25, true);
                else NightShift.foes(p).stream().filter(m -> m.def().boss()).findFirst().ifPresent(m -> m.setHealth(m.getMaxHealth() * (1 - n * .25f - .03f)));
                Sched.in(n == 0 ? 220 : 150, () -> {
                    WkMob m = NightShift.foes(p).stream().filter(x -> x.def().boss()).findFirst().orElseThrow();
                    look(p, m.position().add(Vec3.directionFromRotation(0, m.yBodyRot).scale(16)).add(2, 3, 0), m.position().add(0, 4, 0));
                });
            });
        }
    }

    private static void scene(String name, int ticks, java.util.function.Consumer<ServerPlayer> run) {
        Scenes.add("night_" + name, mc -> QaSun.server(mc, run), ticks);
    }

    private static void work(ServerPlayer p) {
        p.setGameMode(GameType.CREATIVE);
        if (!NightShift.working(p)) NightShift.play(List.of(p), 7, false);
    }

    private static void hall(String build, String kind) {
        scene(build.substring(build.startsWith("room_") ? 5 : 0), 135, p -> {
            work(p);
            NightShift.jump(p, kind, build, "");
            Sched.in(105, () -> {
                boolean low = build.contains("cloister") || build.contains("tea");
                look(p, NightShift.spot(p, "spawn").add(0, low ? 1.5 : 4.2, 1.2), NightShift.spot(p, "center").add(0, .5, -6));
            });
        });
    }

    private static void look(ServerPlayer p, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        p.getAbilities().flying = true;
        p.getInventory().clearContent();
        p.onUpdateAbilities();
        p.teleportTo(p.serverLevel(), from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }
}
