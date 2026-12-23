package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.events.Fair;
import dev.worldkeepers.events.Probes;
import dev.worldkeepers.events.Weather;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Pictures of the fair, the rare weathers, a raid wave and a hunt den. */
public final class QaEvents {
    private static final List<String> GAMES = List.of("ducks", "bell", "pots", "hats");
    private static final List<String> WORLDS = List.of("firstmark", "buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven");

    private QaEvents() {}

    public static void init() {
        camp("fair_camp_day", 2000, false);
        camp("fair_camp_night", 18000, false);
        camp("fair_lane", 9000, true);
        for (int g = 0; g < GAMES.size(); g++) game(g);
        for (String ns : WORLDS) weather(ns);
        Scenes.add("raid_wave", mc -> {
            quiet(mc);
            Scenes.command(mc, "time set 2000");
            QaSun.server(mc, p -> {
                WorldSystem.warp(p, "firstmark");
                // Arrival is the town square; the raid itself needs the player inside the walls.
                whenThere(p, "firstmark", 0, () -> {
                    if (!Probes.raid(p.server, p)) return;
                    Sched.repeat(60, 8, i -> {
                        Probes.hurry(p.server);
                        Vec3 at = Probes.raidFocus(p.server);
                        if (at != null) seeing(p, at, 7, 3);
                    });
                });
            });
        }, 460);
        Scenes.add("hunt_den", mc -> {
            quiet(mc);
            Scenes.command(mc, "time set 11500");
            QaSun.server(mc, p -> {
                WorldSystem.warp(p, "firstmark");
                whenThere(p, "firstmark", 0, () -> {
                    if (!Probes.huntDen(p.server, p)) return;
                    BlockPos den = Probes.den(p.server);
                    if (den == null) return;
                    ServerLevel over = p.server.overworld();
                    BlockPos floor = Probes.floor(over, den);
                    over.getChunk(floor);
                    p.teleportTo(over, floor.getX() + .5, floor.getY(), floor.getZ() + .5, 0, 0);
                    Sched.in(60, () -> {
                        BlockPos again = Probes.den(p.server);
                        if (again != null) seeing(p, Vec3.atBottomCenterOf(Probes.floor(over, again)).add(0, 1, 0), 10, 4.5);
                    });
                });
            });
        }, 380);
        Scenes.add("hunt_trail", mc -> {
            quiet(mc);
            Scenes.command(mc, "time set 2000");
            QaSun.server(mc, p -> {
                WorldSystem.warp(p, "firstmark");
                whenThere(p, "firstmark", 0, () -> {
                    List<Vec3> path = Probes.huntTrail(p.server, p);
                    if (path.size() < 6) return;
                    ServerLevel over = p.server.overworld();
                    Vec3 a = path.getFirst(), b = path.get(4);
                    look(p, over, Vec3.atBottomCenterOf(Probes.floor(over, BlockPos.containing(a))).add(0, 1.4, 0), Vec3.atBottomCenterOf(Probes.floor(over, BlockPos.containing(b))));
                });
            });
        }, 380);
    }

    private static void camp(String name, long time, boolean inside) {
        Scenes.add(name, mc -> {
            quiet(mc);
            Scenes.command(mc, "time set " + time);
            QaSun.server(mc, p -> {
                WorldSystem.warp(p, "firstmark");
                // The fair only looks at ground that has loaded.
                whenThere(p, "firstmark", 0, () -> Sched.in(120, () -> {
                    if (!Probes.fair(p.server, p)) return;
                    BlockPos mid = Probes.camp(p.server);
                    if (mid == null) return;
                    ServerLevel over = p.server.overworld();
                    over.getChunk(mid);
                    // teleportTo, so a warp still in flight cannot put the player back on the square.
                    p.teleportTo(over, mid.getX() + .5, mid.getY(), mid.getZ() + .5, 0, 0);
                    // The tents rise only while somebody is near, on a twenty-tick beat.
                    Sched.in(50, () -> inFront(p, inside));
                }));
            });
        }, 460);
    }

    private static void game(int g) {
        Scenes.add("fair_" + GAMES.get(g), mc -> {
            quiet(mc);
            mc.options.hideGui = false;
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                if (!Probes.fair(p.server, p)) return;
                if (!p.getAbilities().instabuild) p.getInventory().add(new ItemStack(Probes.item("worldkeepers:coin"), 8));
                Sched.in(8, () -> Fair.go(p, g));
            });
        }, 80);
    }

    private static void weather(String ns) {
        Scenes.add("weather_" + ns, mc -> {
            quiet(mc);
            QaSun.server(mc, p -> {
                WorldSystem.warp(p, ns);
                p.server.overworld().setDayTime(3000);
                whenThere(p, ns, 0, () -> {
                    Probes.weather(p.server, ns);
                    // The sky colour takes about 125 ticks to fill in after the sign.
                    Sched.in(160, () -> {
                        BlockPos c = WorldSystem.sites(p.server, ns).stream().findFirst().map(WorldSystem.Site::center).orElse(p.blockPosition());
                        switch (ns) {
                            // The bow stands in the north.
                            case "firstmark" -> look(p, new Vec3(c.getX(), c.getY() + 34, c.getZ() + 75), new Vec3(c.getX(), c.getY() + 42, c.getZ() - 40));
                            case "seventh_expedition" -> look(p, new Vec3(c.getX() + 95, c.getY() + 38, c.getZ() + 95), new Vec3(c.getX(), c.getY() + 40, c.getZ()));
                            default -> wide(p, p.position(), 18, 10);
                        }
                    });
                });
            });
        }, 560);
    }

    /** Warp waits for chunks; start the event only once the player is in that world. */
    private static void whenThere(ServerPlayer p, String ns, int n, Runnable then) {
        if (Worldkeepers.ns(p.level()).equals(ns) || n > 80) then.run();
        else Sched.in(5, () -> whenThere(p, ns, n + 1, then));
    }

    private static void quiet(Minecraft mc) {
        mc.setScreen(null);
        mc.options.setCameraType(CameraType.FIRST_PERSON);
    }

    /** Out through the gate, looking back at the tent, or in the lane between tent and stalls. */
    private static void inFront(ServerPlayer p, boolean inside) {
        BlockPos mid = Probes.camp(p.server);
        if (mid == null) return;
        Direction face = Probes.campFace(p.server);
        ServerLevel level = p.server.overworld();
        Vec3 out = Vec3.atLowerCornerOf(face.getNormal()), side = Vec3.atLowerCornerOf(face.getClockWise().getNormal()), at = Vec3.atBottomCenterOf(mid);
        Vec3 from = inside ? at.add(out.scale(8.5)).add(side.scale(2)) : at.add(out.scale(23)).add(side.scale(1.5));
        BlockPos g = Probes.ground(level, from.x, from.z);
        look(p, level, new Vec3(from.x, g.getY() + (inside ? .4 : 2), from.z), at.add(side.scale(inside ? -4 : 0)).add(0, inside ? 2 : 3.6, 0));
    }

    /** The first place around this from which nothing stands in between. */
    private static void seeing(ServerPlayer p, Vec3 at, double far, double up) {
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 8, d = far - i / 16 * 1.8;
            Vec3 from = at.add(Math.cos(a) * d, up - i / 16, Math.sin(a) * d);
            if (blocked(level, from) || level.clip(new ClipContext(at, from.add(0, 1.6, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) continue;
            look(p, from, at);
            return;
        }
        look(p, at.add(4, up + 3, 4), at);
    }

    /** A wide view from 16 to 20 blocks out, looking slightly up so the sky stays in the picture. */
    private static void wide(ServerPlayer p, Vec3 at, double far, double up) {
        ServerLevel level = p.serverLevel();
        double[][] offs = {{far, far * .7}, {-far, far * .7}, {far, -far * .7}, {-far, -far * .7}, {far, 0}, {0, far}};
        for (double[] o : offs) {
            BlockPos g = Probes.floor(level, BlockPos.containing(at.x + o[0], at.y, at.z + o[1]));
            Vec3 from = new Vec3(g.getX() + .5, g.getY() + up, g.getZ() + .5);
            if (blocked(level, from)) continue;
            look(p, from, at.add(0, 12, 0));
            return;
        }
        look(p, at.add(far, up + 4, far * .7), at.add(0, 12, 0));
    }

    private static boolean blocked(ServerLevel level, Vec3 from) {
        BlockPos b = BlockPos.containing(from);
        BlockState s = level.getBlockState(b), up = level.getBlockState(b.above());
        return !s.getCollisionShape(level, b).isEmpty() || !up.getCollisionShape(level, b.above()).isEmpty();
    }

    private static void look(ServerPlayer p, Vec3 from, Vec3 to) {
        look(p, p.serverLevel(), from, to);
    }

    private static void look(ServerPlayer p, ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        p.getAbilities().flying = true;
        p.getInventory().clearContent();
        p.onUpdateAbilities();
        p.teleportTo(level, from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }
}
