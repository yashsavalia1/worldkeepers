package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Pictures of The Battlefield for the harness: arrival, the hall, the entrances, rooms, and the three things that move: cannons, loads, the gate. */
public final class QaSeven {
    private static final String NS = "seventh_expedition", P = NS + ":";

    private QaSeven() {}

    public static void init() {
        Scenes.add("seven_arrive", mc -> QaSun.server(mc, p -> WorldSystem.warp(p, NS)), 300);
        look("seven_town", "camp", new Vec3(38, 34, 62), new Vec3(0, 2, 0));
        look("seven_square", "camp", new Vec3(4, 3, 22), new Vec3(-2, 5, -30));
        look("seven_machines", "camp", new Vec3(-24, 4, -18), new Vec3(-31, 2, -32));
        look("seven_hall", "machine_hall", new Vec3(60, 40, 130), new Vec3(0, 34, 0));
        look("seven_altar", "machine_hall", new Vec3(4, 5, 27), new Vec3(0, 6, -10));
        look("seven_camp", "army_camps", new Vec3(60, 16, 160), new Vec3(79, 0, 137));
        look("seven_wrecks", "no_mans_land", new Vec3(50, 40, 75), new Vec3(0, 6, 0));
        look("seven_farm", "army_farm", new Vec3(30, 18, 42), new Vec3(0, 0, 0));
        look("seven_trench", "flooded_trench", new Vec3(40, 14, 30), new Vec3(0, -2, 0));
        for (String d : List.of("training_fort", "crane_yard", "rope_fort")) {
            Scenes.add("seven_" + d, mc -> QaSun.server(mc, p -> {
                Spread.Spot s = spot(p, d);
                Vec3 out = new Vec3(s.out().step()).scale(-1), at = s.door() == null ? Vec3.atCenterOf(s.at()) : s.door().getCenter();
                eye(p, at.add(out.scale(d.equals("rope_fort") ? 86 : 52)).add(out.yRot(1.57f).scale(18)).add(0, 26, 0), at.add(0, 10, 0));
            }), 420);
            for (int i = 0; i < 7; i++) {
                int n = i;
                Scenes.add("seven_" + d + "_" + i, mc -> QaSun.server(mc, p -> {
                    List<Spread.Room> rooms = spot(p, d).rooms();
                    var b = rooms.get(n == 6 ? rooms.size() - 1 : Math.min(n * 2, rooms.size() - 1)).inside();
                    eye(p, new Vec3(b.minX() + 1.5, b.minY() + 4.4, b.minZ() + 1.5), new Vec3((b.minX() + b.maxX()) / 2. + 1, b.minY() + 1, (b.minZ() + b.maxZ()) / 2. + 1));
                }), 260);
            }
        }
        Scenes.add("seven_cannons", mc -> QaSun.server(mc, QaSeven::cannons), 420);
        Scenes.add("seven_gate", mc -> QaSun.server(mc, QaSeven::gate), 420);
        Scenes.add("seven_load", mc -> QaSun.server(mc, QaSeven::load), 860);
    }

    private static void log(String text) {
        System.out.println("QA seven " + text);
    }

    /** Stands on the open path without a banner, then goes into a trench. */
    private static void cannons(ServerPlayer p) {
        Spread.Spot s = spot(p, "rope_fort");
        BlockPos from = mark(s, "own:path_from"), to = mark(s, "own:path_to"), trench = mark(s, "own:trench_1");
        Vec3 open = Vec3.atBottomCenterOf(from).lerp(Vec3.atBottomCenterOf(to), .6);
        eye(p, open.add(0, 2, 0), Vec3.atCenterOf(to).add(0, 12, 0));
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        Sched.in(140, () -> {
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(p.getMaxHealth());
        });
        Sched.in(270, () -> {
            log("cannons in the open: health " + p.getHealth() + " of " + p.getMaxHealth());
            p.setHealth(p.getMaxHealth());
            p.teleportTo(trench.getX() + .5, trench.getY(), trench.getZ() + .5);
        });
        Sched.in(400, () -> {
            log("cannons in the trench: health " + p.getHealth() + ", safe " + dev.worldkeepers.worlds.SeventhExpeditionExtra.safe(p));
            p.setGameMode(GameType.CREATIVE);
        });
    }

    private static void gate(ServerPlayer p) {
        Spread.Spot s = spot(p, "crane_yard");
        Vec3 out = new Vec3(s.out().step()).scale(-1), at = s.door().getCenter();
        eye(p, at.add(out.scale(9)).add(0, 1, 0), at);
        Sched.in(140, () -> {
            StorySystem.give(p, StorySystem.stack(P + "powder_keg"));
            log("gate closed before " + Dungeons.closed(level(p), s) + ", " + p.blockPosition() + " in " + p.level().dimension().location() + ", door " + s.door() + " " + level(p).getBlockState(s.door()) + ", places " + Spread.around(level(p), p.blockPosition(), 16).stream().map(Spread.Spot::key).toList());
            Hooks.USES.get(P + "keg").use(p, level(p), null, StorySystem.stack(P + "powder_keg"));
        });
        Sched.in(230, () -> log("gate closed after " + Dungeons.closed(level(p), s)));
    }

    /** Steps on a load and looks where it takes one. */
    private static void load(ServerPlayer p) {
        Spread.Spot s = spot(p, "crane_yard");
        BlockPos a = mark(s, "own:load_a_0"), b = mark(s, "own:load_b_0");
        eye(p, Vec3.atCenterOf(a).add(5, 2, 5), Vec3.atCenterOf(a));
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        
        boolean[] rode = {false};
        Sched.repeat(80, 10, i -> {
            Entity on = p.getVehicle();
            if (on == null && !rode[0] && i > 12 && level(p).getGameTime() % 520 < 50) p.teleportTo(a.getX() + .5, a.getY() + .6, a.getZ() + .5);
            rode[0] |= on != null;
            if (i % 8 == 0) log("loads " + level(p).getEntitiesOfClass(dev.worldkeepers.mob.WkMob.class, p.getBoundingBox().inflate(40)).stream().filter(m -> m.getTags().contains("se_load")).map(m -> m.position() + " " + m.isAlive()).toList() + " in " + p.level().dimension().location() + ", time " + level(p).getGameTime() % 520 + ", places " + Spread.around(level(p), p.blockPosition(), 0).stream().map(Spread.Spot::key).toList());
            if (i % 8 == 0) log("load rides " + (on != null) + " at " + p.blockPosition() + ", from " + a + " to " + b);
        });
    }

    private static BlockPos mark(Spread.Spot s, String key) {
        return s.marks().stream().filter(m -> m.key().equals(key)).map(Spread.Mark::at).findFirst().orElse(null);
    }

    private static ServerLevel level(ServerPlayer p) {
        return Worldkeepers.level(p.server, NS);
    }

    private static Spread.Spot spot(ServerPlayer p, String place) {
        return Spread.nearest(level(p), NS + "/" + place, BlockPos.ZERO, s -> true);
    }

    private static void look(String name, String site, Vec3 from, Vec3 to) {
        Scenes.add(name, mc -> QaSun.server(mc, p -> QaSun.look(p, NS, site, from, to)), 380);
    }

    private static void eye(ServerPlayer p, Vec3 at, Vec3 to) {
        Vec3 d = to.subtract(at);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(level(p), at.x, at.y - 1.6, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }
}
