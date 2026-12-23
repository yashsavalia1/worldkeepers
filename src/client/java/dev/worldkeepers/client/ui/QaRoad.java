package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.*;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.LastMigrationExtra;
import java.lang.reflect.Field;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Pictures, one whole march and the fights of The Last Migration for the harness. */
public final class QaRoad {
    private static final String NS = "last_migration", P = NS + ":";

    private QaRoad() {}

    public static void init() {
        Play.add();
        Scenes.add("road_arrive", mc -> QaSun.server(mc, p -> WorldSystem.warp(p, NS)), 300);
        Scenes.add("road_line", mc -> QaSun.server(mc, p -> {
            WorldSystem.warp(p, level(p), WorldSystem.find(p.server, P + "kettle_fire"));
            Sched.in(100, () -> {
                for (String s : new String[]{"load_fodder", "load_seats", "road_low", "pace_hard", "depart"}) Hooks.signal(p, P + s);
                System.out.println("QA march line " + fact(p, "line") + " road " + fact(p, "road") + " loaded " + fact(p, "loaded"));
            });
            Sched.in(130, () -> Sched.repeat(9, 30, i -> beside(p, 20, 6)));
            Sched.in(420, () -> beside(p, 30, 11));
        }), 520);
        Scenes.add("road_beast", mc -> QaSun.server(mc, p -> beside(p, 14, 2)), 110);
        Scenes.add("road_walk", mc -> {
            Scenes.command(mc, "tick rate 60");
            QaSun.server(mc, QaRoad::walk);
        }, 4700);
        for (String end : new String[]{"free", "share", "keep"}) Scenes.add("road_" + end, mc -> {
            Scenes.command(mc, "tick rate 20");
            QaSun.server(mc, p -> {
                Facts.set(p.server, P + "lid", "open");
                Sched.in(560, () -> Facts.set(p.server, P + "resolution", end));
                QaSun.look(p, NS, "bide", new Vec3(0, 2.6, 3), new Vec3(0, 2.6, 40));
            });
        }, 960);
        QaSun.fight(NS, "drover", "sheepfold", 45);
        QaSun.fight(NS, "cartbreaker", "quarry", 45);
        QaSun.fight(NS, "second_lamp", "lamp_causeway", 45);
        QaSun.fight(NS, "left_luggage", "lost_property", 45);
        QaSun.fight(NS, "number_six", "heel_lake", 150);
    }

    private static ServerLevel level(ServerPlayer p) {
        return Worldkeepers.level(p.server, NS);
    }

    private static String fact(ServerPlayer p, String key) {
        return Facts.get(p.server, P + key);
    }

    /** Next to the line, a little behind its first house. */
    private static void beside(ServerPlayer p, double side, double up) {
        WkMob drum = null;
        for (String h : new String[]{"drum", "kitchen", "wright", "stores", "school", "sick", "lamp"}) if (drum == null) drum = MobSystem.find(level(p), P + "line_" + h);
        if (drum == null) {
            System.out.println("QA march has no drum house, way " + fact(p, "way") + ", line " + fact(p, "line"));
            return;
        }
        double yaw = drum.getYRot() * Mth.DEG_TO_RAD;
        Vec3 d = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), mid = drum.position().subtract(d.scale(Math.min(side, 22))), at = mid.add(-d.z * side, 0, d.x * side), to = mid.add(0, 5, 0);
        double y = Math.max(drum.getY() + up, level(p).getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(at.x), (int) Math.floor(at.z)) + 1);
        Vec3 look = to.subtract(at.x, y + 1.6, at.z);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(level(p), at.x, y, at.z, (float) (Mth.atan2(-look.x, look.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** Walks with the line to the next camp, votes at every choice and fights what stands on the road. */
    private static void walk(ServerPlayer p) {
        int[] n = {0, 0};
        Sched.repeat(465, 10, i -> {
            if (n[0] > 0) return;
            if (fact(p, "reached_toll").equals("yes")) {
                n[0] = 1;
                System.out.println("QA march arrived after " + i * 10 + " ticks, lost " + fact(p, "lost") + ", camp " + fact(p, "camp") + ", line " + fact(p, "line") + ", boss hits " + n[1] + ", player " + p.blockPosition());
                return;
            }
            WkMob boss = MobSystem.find(level(p), P + "turnpike");
            if (boss != null && boss.isAlive()) {
                n[1]++;
                boss.invulnerableTime = 0;
                boss.hurt(p.damageSources().playerAttack(p), (float) Balance.weapon(Balance.tier(1)));
            }
            if (i % 4 == 0) beside(p, i / 60 % 2 == 0 ? 7 : -7, 1);
            if (i % 40 == 0) System.out.println("QA march tick " + i * 10 + " way " + fact(p, "way") + " white " + fact(p, "white") + " lost " + fact(p, "lost") + " boss " + (boss == null ? "none" : boss.getHealth()));
        });
    }

    /** A scripted player for the scenes of the Last Migration. */
    static final class Play {
        static String mode = "";
        static int ticks;
        static double low = 99;
        static volatile double steer, push;
        static volatile boolean crouch;

        static void log(String s) {
            System.out.println("HARNESS LM " + s);
        }

        static Object get(Object of, String name) {
            try {
                Field f = (of instanceof Class<?> c ? c : of.getClass()).getDeclaredField(name);
                f.setAccessible(true);
                return f.get(of instanceof Class<?> ? null : of);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }

        static void set(String name, int v) {
            try {
                Field f = LastMigrationExtra.class.getDeclaredField(name);
                f.setAccessible(true);
                f.setInt(null, v);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }

        static void s(String n, int ticks, Consumer<ServerPlayer> run) {
            Scenes.add(n, mc -> mc.getSingleplayerServer().execute(() -> {
                try {
                    run.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst());
                } catch (Throwable t) {
                    log("BROKEN " + n + " " + t);
                    t.printStackTrace(System.out);
                }
            }), ticks);
        }

        static void cmd(ServerPlayer p, String c) {
            p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), c);
        }

        static void cam(ServerPlayer p, Vec3 from, Vec3 to, boolean fly) {
            Vec3 d = to.subtract(from);
            p.stopRiding();
            p.getAbilities().flying = fly;
            p.onUpdateAbilities();
            p.teleportTo(Worldkeepers.level(p.server, "last_migration"), from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
        }

        static Vec3 at(ServerPlayer p, String site, double x, double y, double z) {
            var s = WorldSystem.site(p.server, P + site);
            return LastMigrationExtra.world(s.center(), s.rotation(), new Vec3(x, y, z));
        }

        static Vec3 y(ServerPlayer p, double x, double y, double z) {
            return at(p, "yonder", x, y, z);
        }

        static Vec3 c(ServerPlayer p, String site, double a, double h, double b) {
            return at(p, site, 88 + a, 2 + h, 38 + b);
        }

        static void survive(ServerPlayer p) {
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(p.getMaxHealth());
            low = 99;
        }

        static void bell(ServerPlayer p) {
            BlockPos b = BlockPos.containing(c(p, "racecourse", -10, 1, 19));
            for (BlockPos q : BlockPos.betweenClosed(b.offset(-9, -4, -9), b.offset(9, 6, 9))) if (BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(q).getBlock()).getPath().equals("derby_bell")) {
                Hooks.USES.get(P + "derby").use(p, p.serverLevel(), q.immutable(), ItemStack.EMPTY);
                log("bell rung, race=" + (get(LastMigrationExtra.class, "race") != null));
                return;
            }
            log("NO BELL FOUND");
        }

        static int count(ServerPlayer p, String id) {
            return p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        }

        static String state(ServerPlayer p) {
            return "coins " + count(p, "worldkeepers:coin") + " treadwool " + count(p, P + "treadwool") + " health " + p.getHealth() + " low " + low + " riding " + p.isPassenger() + " at " + p.blockPosition().toShortString() + " yonder=" + Facts.get(p.server, P + "yonder") + " drive=" + Facts.get(p.server, P + "drive") + " race=" + Facts.get(p.server, P + "race") + " storm=" + Facts.get(p.server, P + "storm");
        }

        static void add() {
            ClientTickEvents.START_CLIENT_TICK.register(mc -> {
                if (mc.player == null || mode.isEmpty()) return;
                mc.options.keyUp.setDown(push > 0);
                mc.options.keyDown.setDown(push < 0);
                mc.options.keyLeft.setDown(steer > 0);
                mc.options.keyRight.setDown(steer < 0);
                mc.options.keyShift.setDown(crouch);
            });
            ServerTickEvents.END_SERVER_TICK.register(Play::tick);
            s("lm_fair", 60, p -> cam(p, Vec3.atCenterOf(WorldSystem.site(p.server, P + "bide").center()).add(14, 26, -58), y(p, 88, 50, 38), true));
            s("lm_front", 100, p -> cam(p, y(p, 226, 10, 74), y(p, 120, 50, 38), true));
            s("lm_deck", 100, p -> cam(p, y(p, 122, 69, 44), y(p, 80, 84, 38), false));
            s("lm_heel", 160, p -> cam(p, c(p, "heel_camp", 60, 44, 70), c(p, "heel_camp", -10, 0, -20), true));
            s("lm_foot", 60, p -> cam(p, y(p, 150, 4, 74), y(p, 118, 24, 46), false));
            s("lm_kettle", 140, p -> cam(p, c(p, "kettle_ford", 20, 8, 34), c(p, "kettle_ford", -20, 12, -60), true));
            s("lm_gorge", 60, p -> cam(p, c(p, "kettle_ford", 70, 14, -66), c(p, "kettle_ford", -30, 6, -84), true));
            s("lm_turn", 140, p -> cam(p, c(p, "the_turn", 40, 22, 44), c(p, "the_turn", 90, 4, 88), true));
            s("lm_turn_street", 100, p -> cam(p, c(p, "the_turn", 76, 2, 20), c(p, "the_turn", 78, 9, 90), true));
            s("lm_toll", 160, p -> cam(p, c(p, "toll_camp", 10, 6, 50), c(p, "toll_camp", -30, 12, -40), true));

            s("lm_far", 240, p -> {
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.renderDistance().set(16));
                BlockPos b = WorldSystem.site(p.server, P + "bide").center();
                cam(p, Vec3.atCenterOf(b).add(0, 1, 3), y(p, 88, 40, 38), false);
            });

            story("lm_night", Play::night);
            story("lm_day", Play::day);
        }

        // --- long scenes, told by the server's clock and not by the camera's ---

        interface Tale {
            void tell(Stage on) throws Exception;
        }

        static void story(String n, Tale tale) {
            Scenes.add(n, mc -> {
                Thread t = new Thread(() -> {
                    try {
                        tale.tell(new Stage(mc, mc.getSingleplayerServer()));
                        log("THE END of " + n);
                    } catch (Throwable e) {
                        log("BROKEN " + n + " " + e);
                        e.printStackTrace(System.out);
                    }
                    System.out.println("HARNESS SHOT " + n);
                    mc.execute(mc::stop);
                }, n);
                t.setDaemon(true);
                t.start();
            }, 20000);
        }

        record Stage(Minecraft mc, MinecraftServer server) {
            <T> T ask(java.util.function.Function<ServerPlayer, T> what) {
                return server.submit(() -> what.apply(server.getPlayerList().getPlayers().getFirst())).join();
            }

            void run(Consumer<ServerPlayer> what) {
                ask(p -> {
                    what.accept(p);
                    return true;
                });
            }

            boolean until(String what, int seconds, java.util.function.Predicate<ServerPlayer> yes) throws InterruptedException {
                for (int i = 0; i < seconds * 20; i++) {
                    if (ask(yes::test)) return true;
                    Thread.sleep(50);
                }
                log("NEVER: " + what);
                return false;
            }

            /** The server stands still meanwhile, so the picture shows this very moment. */
            void snap(String n) throws InterruptedException {
                var taken = new java.util.concurrent.CountDownLatch(1);
                server.execute(() -> {
                    try {
                        taken.await(9, java.util.concurrent.TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        throw new IllegalStateException(e);
                    }
                });
                Thread.sleep(1800);
                mc.execute(() -> {
                    net.minecraft.client.Screenshot.grab(new java.io.File(System.getProperty("harness.out")), n + ".png", mc.getMainRenderTarget(), c -> {});
                    taken.countDown();
                });
                taken.await();
                log("picture " + n);
            }
        }

        static int time() {
            Object d = get(LastMigrationExtra.class, "drive");
            return d == null ? -1 : (int) get(d, "t");
        }

        static void time(int t) {
            Object d = get(LastMigrationExtra.class, "drive");
            try {
                Field f = d.getClass().getDeclaredField("t");
                f.setAccessible(true);
                f.setInt(d, t);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }

        static void night(Stage on) throws Exception {
            on.run(p -> {
                survive(p);
                cam(p, y(p, 112, 68.1, 30), y(p, 80, 72, 40), false);
            });
            on.until("Halla is on deck", 90, p -> MobSystem.find(p.serverLevel(), P + "halla") != null);
            on.run(p -> {
                Hooks.signal(p, P + "start_drive");
                log("drive started: " + state(p));
                still = true;
                mode = "drive";
                ticks = 0;
            });
            on.until("under way", 60, p -> time() > 100);
            on.run(p -> cam(p, y(p, 128, 68.1, 10), y(p, 200, 58, -30), false));
            on.until("land", 30, p -> time() > 125);
            on.snap("lm_drive_land");
            on.run(p -> cam(p, y(p, 70, 68.1, 26), y(p, 62, 69.5, 20), false));
            on.until("somebody cuts", 60, p -> ((float[]) get(get(LastMigrationExtra.class, "drive"), "tie"))[0] < 92);
            on.snap("lm_drive_cut");
            still = false;
            on.until("a while", 120, p -> time() > 500);
            still = true;
            on.run(p -> {
                p.setHealth(p.getMaxHealth());
                cam(p, y(p, 122, 68.1, 44), y(p, 170, 71, 40), false);
            });
            on.until("DUCK", 30, p -> time() > 576);
            crouch = true;
            on.until("branch", 30, p -> time() > 590);
            on.snap("lm_drive_duck");
            on.until("branch gone", 30, p -> time() > 650);
            crouch = false;
            log("health after the branch " + on.ask(LivingEntity::getHealth));
            on.run(p -> {
                time(760);
                cam(p, y(p, 124, 68.1, 14), y(p, 80, 74, 38), false);
            });
            on.until("jump", 30, p -> time() > 822);
            log("in the air: " + on.ask(p -> p.getY() - y(p, 0, 68, 0).y));
            on.snap("lm_drive_jump");
            on.run(p -> time(1149));
            on.until("the white one", 30, p -> time() > 1152);
            on.run(p -> {
                time(1660);
                cam(p, y(p, 22, 68.1, 38), y(p, -24, 58, 38), false);
            });
            on.until("closer", 30, p -> time() > 1690);
            on.snap("lm_drive_white");
            on.run(p -> {
                time(1890);
                p.setHealth(p.getMaxHealth());
            });
            on.until("Nell", 30, p -> get(get(LastMigrationExtra.class, "drive"), "nell") != null && time() > 1935);
            on.run(p -> {
                WkMob n = (WkMob) get(get(LastMigrationExtra.class, "drive"), "nell");
                cam(p, n.position().add(9, .1, 2), n.position().add(0, 2.4, 0), false);
            });
            on.snap("lm_drive_nell");
            still = false;
            hard = 30;
            on.until("Nell falls", 120, p -> time() < 0 || (int) get(get(LastMigrationExtra.class, "drive"), "ending") >= 0);
            hard = 8;
            still = true;
            log("morning: " + on.ask(Play::state));
            on.run(p -> cam(p, y(p, 128, 68.1, 10), y(p, 200, 62, -10), false));
            on.until("arrived", 150, p -> time() < 0);
            mode = "";
            log("after the drive: " + on.ask(Play::state));
            Thread.sleep(3000);
            on.snap("lm_drive_end");
            on.run(p -> {
                p.setGameMode(GameType.CREATIVE);
                cam(p, at(p, stands(p), 60, 45, 190), at(p, stands(p), 88, 55, 38), true);
            });
            Thread.sleep(14000);
            on.snap("lm_there");
            on.run(p -> cam(p, y(p, 88, 40, 150), y(p, 88, 4, 38), true));
            Thread.sleep(14000);
            on.snap("lm_left");
            on.run(p -> {
                survive(p);
                cam(p, y(p, 104, 68.1, 30), y(p, 80, 72, 40), false);
                LastMigrationExtra.catchUp(p);
            });
            Thread.sleep(5000);
            log("logged in again: " + on.ask(p -> LastMigrationExtra.local(WorldSystem.site(p.server, P + stands(p)).center(), WorldSystem.site(p.server, P + stands(p)).rotation(), p.position())) + " " + on.ask(Play::state));
            on.snap("lm_caught");
            on.run(p -> {
                Hooks.signal(p, P + "start_drive");
                log("nobody ties: " + state(p));
                Arrays.fill((float[]) get(get(LastMigrationExtra.class, "drive"), "tie"), 1);
                cam(p, at(p, stands(p), 98, 68.1, 38), at(p, stands(p), 80, 72, 40), false);
                mode = "idle";
                ticks = 0;
            });
            on.until("all knots lost", 120, p -> time() < 0);
            mode = "";
            log("after the lost drive: " + on.ask(Play::state));
            on.run(p -> {
                p.setGameMode(GameType.CREATIVE);
                Vec3 h = Vec3.atCenterOf(WorldSystem.site(p.server, P + "bide").center());
                cam(p, h.add(0, 40, -240), h, true);
                set("alone", 12000);
            });
            on.until("she goes home", 100, p -> stands(p).equals("yonder"));
            log("homeward: " + on.ask(Play::state));
        }

        static String stands(ServerPlayer p) {
            String now = Facts.get(p.server, P + "yonder").replace(P, "");
            return now.equals(Facts.UNKNOWN) ? "yonder" : now;
        }

        static Object race(String field) {
            Object r = get(LastMigrationExtra.class, "race");
            return r == null ? null : get(r, field);
        }

        static void day(Stage on) throws Exception {
            on.run(p -> cam(p, c(p, "racecourse", -8, 1, 21), c(p, "racecourse", 0, 6, 31), false));
            Thread.sleep(8000);
            on.run(p -> {
                survive(p);
                p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:coin")), 10));
                Hooks.signal(p, P + "race_ride");
                Hooks.signal(p, P + "bet_auntie");
                log("before the race: " + state(p));
                bell(p);
                mode = "race";
                ticks = 0;
            });
            on.until("off they go", 60, p -> race("t") != null && (int) race("t") > 150);
            on.snap("lm_race_ride");
            on.until("over the line", 150, p -> race("field") == null || (int) get(((List<?>) race("field")).getLast(), "done") > 0);
            on.snap("lm_race_end");
            on.until("race over", 60, p -> race("t") == null);
            log("after the race: " + on.ask(Play::state));
            on.run(p -> {
                cam(p, c(p, "racecourse", -8, 1, 21), c(p, "racecourse", 0, 6, 31), false);
                Hooks.signal(p, P + "race_ride");
                Hooks.signal(p, P + "bet_gravy");
                bell(p);
                mode = "lazy";
                ticks = 0;
            });
            on.until("off again", 60, p -> race("t") != null && (int) race("t") > 60);
            on.until("lazy race over", 150, p -> race("t") == null);
            mode = "";
            log("after the lazy race: " + on.ask(Play::state));
            on.run(p -> {
                p.setGameMode(GameType.CREATIVE);
                Vec3 h = Vec3.atCenterOf(WorldSystem.site(p.server, P + "bide").center());
                for (int i = 0; i < 40; i++) {
                    double a = i * .9;
                    BlockPos q = BlockPos.containing(h.x + Math.cos(a) * 330, h.y, h.z + Math.sin(a) * 330);
                    if (WorldSystem.siteAt(p.serverLevel(), q, 70) != null) continue;
                    cam(p, new Vec3(q.getX(), h.y + 60, q.getZ()), h, true);
                    break;
                }
            });
            Thread.sleep(12000);
            on.run(p -> {
                survive(p);
                p.teleportTo(p.getX(), p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()), p.getZ());
                try {
                    var m = LastMigrationExtra.class.getDeclaredMethod("stampede", ServerLevel.class, ServerPlayer.class);
                    m.setAccessible(true);
                    m.invoke(null, p.serverLevel(), p);
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
                Vec3 d = (Vec3) get(LastMigrationExtra.class, "herdDir");
                cam(p, p.position(), p.position().subtract(d.scale(30)).add(0, 3, 0), false);
                log("stampede: " + ((List<?>) get(LastMigrationExtra.class, "HERD")).size() + " beasts, " + state(p));
                still = true;
                mode = "herd";
                ticks = 0;
            });
            on.until("they come", 30, p -> ticks > 34);
            on.snap("lm_herd");
            still = false;
            if (on.until("in the saddle", 30, LivingEntity::isPassenger)) {
                Thread.sleep(3000);
                on.snap("lm_herd_ride");
            }
            on.until("the herd is gone", 90, p -> ((List<?>) get(LastMigrationExtra.class, "HERD")).isEmpty());
            log("after the stampede: " + on.ask(Play::state));
            on.run(p -> {
                mode = "storm";
                ticks = 0;
                set("storm", 1100);
                Facts.set(p.server, P + "storm", "on");
            });
            on.until("somebody large", 90, p -> get(LastMigrationExtra.class, "giant") != null && (int) get(LastMigrationExtra.class, "giantAge") > 130);
            on.run(p -> {
                WkMob g = (WkMob) get(LastMigrationExtra.class, "giant");
                log("giant " + (g == null ? "none" : g.position() + " " + g.distanceTo(p)) + " " + state(p));
                if (g != null) cam(p, p.position(), g.position().add(0, 12, 0), false);
            });
            on.snap("lm_giant");
            on.until("the storm is over", 150, p -> Facts.get(p.server, P + "storm").equals("off"));
            mode = "";
            log("after the storm: " + on.ask(Play::state));
        }

        static volatile boolean still;
        static volatile float hard = 8;

        static void tick(MinecraftServer server) {
            if (mode.isEmpty() || server.getPlayerList().getPlayers().isEmpty()) return;
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            ServerLevel level = p.serverLevel();
            ticks++;
            low = Math.min(low, p.getHealth());
            if (!mode.equals("race")) steer = push = 0;
            try {
                switch (mode) {
                    case "race", "lazy" -> race(p);
                    case "herd" -> {
                        if (!still && !p.isPassenger() && ticks < 300) for (Object o : (List<?>) get(LastMigrationExtra.class, "HERD")) if (((WkMob) o).distanceTo(p) < 5 && !((WkMob) o).isVehicle()) {
                            net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, (WkMob) o, null);
                            log("jumped on: " + p.isPassenger() + " at tick " + ticks);
                            if (p.isPassenger()) break;
                        }
                        if (ticks % 60 == 0) log("herd " + ticks + ": " + ((List<?>) get(LastMigrationExtra.class, "HERD")).size() + " " + state(p));
                    }
                    case "storm" -> {
                        if (ticks % 200 == 0) log("storm " + get(LastMigrationExtra.class, "storm") + " grit " + level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(48), m -> m.id().equals(P + "grit")).size() + " " + state(p));
                        hit(p, level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(5), m -> m.id().equals(P + "grit")), false);
                    }
                    case "drive", "idle" -> drive(p, level);
                    default -> {}
                }
            } catch (Throwable t) {
                log("BROKEN in " + mode + " " + t);
                t.printStackTrace(System.out);
                mode = "";
            }
        }

        static void hit(ServerPlayer p, List<WkMob> foes, boolean go) {
            if (ticks % 12 != 0 || foes.isEmpty()) return;
            WkMob m = foes.stream().filter(LivingEntity::isAlive).min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
            if (m == null) return;
            if (go && m.distanceTo(p) > 4) p.teleportTo(m.getX() + 1.5, m.getY() + .2, m.getZ() + 1);
            m.hurt(p.damageSources().playerAttack(p), hard);
        }

        static void race(ServerPlayer p) {
            Object r = get(LastMigrationExtra.class, "race");
            if (r == null) {
                if (ticks > 0) log("race over at tick " + ticks + " " + state(p));
                ticks = -100000;
                return;
            }
            List<?> field = (List<?>) get(r, "field");
            Object me = field.getLast();
            double s = (double) get(me, "s"), lane = (double) get(me, "lane"), breath = (double) get(me, "breath"), len = ((LastMigrationExtra.Race) r).length;
            if (ticks % 200 == 0) log("race tick " + ticks + " s " + (int) s + "/" + (int) (2 * len) + " lane " + lane + " breath " + (int) breath + " done " + get(me, "done") + " keys " + p.xxa + "," + p.zza + " riding " + p.isPassenger());
            if (mode.equals("lazy")) return;
            double[] here = (double[]) get(r, "here");
            int[][] spots = (int[][]) get(LastMigrationExtra.class, "SPOTS");
            int next = 0;
            double near = 1e9;
            for (int k = 0; k < here.length; k++) {
                double d = ((here[k] - s) % len + len) % len;
                if (d < near) {
                    near = d;
                    next = k;
                }
            }
            double want = spots[next][2] > 0 ? spots[next][1] : Math.abs(spots[next][1]) > 2.1 ? 0 : -Math.signum(spots[next][1]);
            steer = Math.abs(want - lane) < .3 ? 0 : Math.signum(want - lane);
            push = breath > 30 || 2 * len - s < 60 ? 1 : 0;
        }

        static void drive(ServerPlayer p, ServerLevel level) {
            Object d = get(LastMigrationExtra.class, "drive");
            if (d == null) {
                if (ticks > 0) log("drive over at tick " + ticks + " " + state(p));
                ticks = -100000;
                return;
            }
            int t = (int) get(d, "t");
            WkMob nell = (WkMob) get(d, "nell");
            if (t % 200 == 0) log("drive t " + t + " ties " + Arrays.toString((float[]) get(d, "tie")) + " raiders " + ((List<?>) get(d, "raiders")).size() + " thrown " + get(d, "thrown") + " things " + ((List<?>) get(d, "things")).size() + " ending " + get(d, "ending") + " nell " + (nell == null ? "-" : nell.getHealth() + " phase " + nell.phase()) + " " + state(p));
            if (mode.equals("idle")) return;
            if (still) return;
            @SuppressWarnings("unchecked") List<WkMob> foes = new ArrayList<>((List<WkMob>) get(d, "raiders"));
            if (nell != null && nell.isAlive()) foes = List.of(nell);
            hit(p, foes, true);
        }
    }
}
