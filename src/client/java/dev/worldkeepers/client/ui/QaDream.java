package dev.worldkeepers.client.ui;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Plays the Sleeping Kingdom and the Bone Orchard for {@code ./check shots qa_sk|qa_bo real}: bosses to the end, memories, outcomes, places. */
public final class QaDream {
    private static final String SK = "sleeping_kingdom", BO = "bone_orchard";
    private static Minecraft mc;
    private static MinecraftServer server;
    private static String ns;
    private static boolean fighting;
    private static final Map<String, float[]> TAKEN = new TreeMap<>();

    private QaDream() {}

    public static void init() {
        Scenes.add("qa_sk", c -> play(c, SK, QaDream::kingdom), 20000);
        Scenes.add("qa_sleep", c -> play(c, SK, () -> {
            views();
            moment();
        }), 20000);
        Scenes.add("qa_dream_look", c -> play(c, SK, QaDream::looks), 20000);
        Scenes.add("qa_dream_boss", c -> play(c, SK, () -> {
            on(() -> WorldSystem.warp(p(), SK));
            nap(3000);
            sleepers();
            ns = BO;
            on(() -> WorldSystem.warp(p(), BO));
            nap(4000);
            giants();
        }), 20000);
        Scenes.add("qa_sk_boss", c -> play(c, SK, () -> {
            on(() -> WorldSystem.warp(p(), SK));
            nap(3000);
            sleepers();
        }), 20000);
        Scenes.add("qa_bo_boss", c -> play(c, BO, () -> {
            on(() -> WorldSystem.warp(p(), BO));
            nap(3000);
            giants();
        }), 20000);
        Scenes.add("qa_bo", c -> play(c, BO, QaDream::orchard), 20000);
    }

    private static void play(Minecraft client, String world, Runnable script) {
        mc = client;
        server = client.getSingleplayerServer();
        ns = world;
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (fighting && e instanceof ServerPlayer) {
                float[] f = TAKEN.computeIfAbsent(source.getMsgId(), k -> new float[3]);
                f[0]++;
                f[1] += amount;
                f[2] = Math.max(f[2], amount);
            }
            return true;
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (fighting) s.getPlayerList().getPlayers().forEach(p -> {
                p.setHealth(p.getMaxHealth());
                p.getFoodData().eat(20, 1);
            });
        });
        new Thread(() -> {
            try {
                script.run();
            } catch (Throwable t) {
                log("ERROR " + t);
                t.printStackTrace(System.out);
            }
            log("DONE");
            mc.execute(mc::stop);
        }, "qa").start();
    }

    // --- tools --------------------------------------------------------------------------------------------------------

    private static void log(String s) {
        System.out.println("HARNESS QA " + s);
    }

    private static <T> T ask(Supplier<T> s) {
        return server.submit(s).join();
    }

    private static void on(Runnable r) {
        server.submit(r).join();
    }

    private static ServerPlayer p() {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static ServerLevel level() {
        return Worldkeepers.level(server, ns);
    }

    private static void nap(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static void pass(int ticks) {
        int end = server.getTickCount() + ticks;
        while (server.getTickCount() < end) nap(5);
    }

    private static void rate(int tps) {
        Scenes.command(mc, "tick rate " + tps);
    }

    private static void shot(String name, boolean gui, int ms) {
        mc.execute(() -> mc.options.hideGui = !gui);
        nap(ms);
        long end = System.currentTimeMillis() + 9000;
        while (System.currentTimeMillis() < end && !mc.submit(() -> mc.levelRenderer.hasRenderedAllSections() && !(mc.screen instanceof ReceivingLevelScreen)).join()) nap(100);
        mc.submit(() -> Screenshot.grab(new File(System.getProperty("harness.out")), name + ".png", mc.getMainRenderTarget(), c -> {})).join();
        nap(150);
        log("shot " + name);
    }

    private static void watch(Vec3 from, Vec3 to) {
        on(() -> {
            ServerPlayer p = p();
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            boolean dream = ns.equals(SK) && from.x > WorldSystem.mirror(SK) / 2.;
            CompoundTag s = Keeper.of(p).sub("eider");
            s.putBoolean("asleep", dream);
            s.putFloat("comfort", 0);
            if (dream) s.putDouble("y", 300);
            Vec3 d = to.subtract(from);
            p.teleportTo(level(), from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        });
    }

    /** From in front of a site: out and side in blocks from the middle, up above its floor. */
    private static void cam(String site, boolean dream, double out, double side, double up, double look) {
        WorldSystem.Site s = ask(() -> WorldSystem.site(server, ns + ":" + site));
        if (s == null) {
            log("NO SITE " + site);
            return;
        }
        Vec3 front = Vec3.atLowerCornerOf(s.rotation().rotate(Direction.SOUTH).getNormal()), c = Vec3.atCenterOf(s.center()).add(dream ? WorldSystem.mirror(ns) : 0, 0, 0);
        watch(c.add(front.scale(out)).add(front.yRot(1.5708f).scale(side)).add(0, up, 0), c.add(0, look, 0));
    }

    private static void above(String site, boolean dream) {
        WorldSystem.Site s = ask(() -> WorldSystem.site(server, ns + ":" + site));
        if (s == null) return;
        double wide = Math.max(s.box().getXSpan(), s.box().getZSpan()) / 2., tall = s.box().maxY() - s.center().getY();
        cam(site, dream, wide * 1.2 + 10, wide * .6, tall * .6 + 10, tall * .3);
    }

    private static boolean use(String id, BlockPos pos, String item) {
        return ask(() -> Hooks.USES.get(ns + ":" + id).use(p(), level(), pos, item == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)))));
    }

    private static BlockPos point(String name) {
        return ask(() -> WorldSystem.find(server, ns + ":" + name));
    }

    /** The nearest block of this kind round a place, in the layer asked for. */
    private static BlockPos seek(BlockPos about, boolean dream, int r, String id) {
        int m = WorldSystem.mirror(ns);
        BlockPos mid = about.getX() > m / 2 == dream ? about : about.offset(dream ? m : -m, 0, 0);
        return ask(() -> BlockPos.findClosestMatch(mid, r, r, q -> BuiltInRegistries.BLOCK.getKey(level().getBlockState(q).getBlock()).toString().equals(ns + ":" + id)).orElse(null));
    }

    private static boolean dreaming() {
        return ask(() -> p().getX() > WorldSystem.mirror(SK) / 2.);
    }

    /** Uses the lantern and waits for the other side. */
    private static void cross() {
        boolean was = dreaming();
        int t = server.getTickCount();
        use("lantern", null, null);
        while (dreaming() == was && server.getTickCount() - t < 400) nap(5);
        log((was ? "woke" : "fell asleep") + " in " + (server.getTickCount() - t) + " ticks" + (dreaming() == was ? " FAILED" : "") + " at " + ask(() -> p().blockPosition().toShortString() + " wall=" + p().isInWall()));
        pass(25);
    }

    private static void go(BlockPos at) {
        on(() -> p().teleportTo(level(), at.getX() + .5, at.getY() + .1, at.getZ() + .5, 0, 0));
    }

    // --- bosses -------------------------------------------------------------------------------------------------------

    private static void boss(String name, int act, String picture, int attack, IntConsumer shut) {
        String id = ns + ":" + name;
        float blow = (float) Balance.weapon(Balance.tier(act));
        TAKEN.clear();
        on(() -> {
            p().setGameMode(GameType.SURVIVAL);
            p().getInventory().clearContent();
        });
        fighting = true;
        for (int i = 0; i < 60 && ask(() -> MobSystem.find(level(), id)) == null; i++) pass(10);
        WkMob[] now = {ask(() -> MobSystem.find(level(), id))};
        WkMob b = now[0];
        if (b == null) {
            log(id + " IS NOWHERE");
            fighting = false;
            return;
        }
        on(() -> {
            Vec3 at = b.position();
            for (int[] d : new int[][]{{0, 9}, {9, 0}, {0, -9}, {-9, 0}, {0, 6}, {6, 0}, {0, -6}, {-6, 0}}) {
                BlockPos q = BlockPos.containing(at.x + d[0], at.y + .1, at.z + d[1]);
                if (!level().getBlockState(q).getCollisionShape(level(), q).isEmpty() || !level().getBlockState(q.above()).getCollisionShape(level(), q.above()).isEmpty() || level().getBlockState(q.below()).isAir()) continue;
                p().teleportTo(level(), q.getX() + .5, q.getY(), q.getZ() + .5, (float) Math.toDegrees(Math.atan2(d[0], -d[1])), -12);
                break;
            }
        });
        pass(70);
        log(id + " state after coming near: " + ask(() -> b.state() + " target=" + (b.getTarget() != null) + " dist=" + (int) b.distanceTo(p())));
        on(() -> {
            if (b.state() == WkMob.State.SLEEP) MobSystem.wake(p(), id);
        });
        pass(80);
        on(() -> {
            p().lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, b.getEyePosition());
            b.perform(attack, p());
        });
        pass(20);
        shot(picture, true, 50);
        rate(100);
        int hits = 0, still = 0, phase = -1, start = server.getTickCount(), rounds = 0;
        while (server.getTickCount() - start < 9000 && rounds < 9) {
            on(() -> {
                WkMob again = now[0].isRemoved() ? MobSystem.find(level(), id) : null;
                if (again == null) return;
                log(id + " is a new body: was removed as " + now[0].getRemovalReason() + ", phase " + now[0].phase() + " now " + again.phase() + ", state " + again.state() + ", health " + again.getHealth() / again.getMaxHealth());
                now[0] = again;
            });
            int ph = ask(() -> !now[0].isAlive() || now[0].isRemoved() ? 99 : now[0].state() == WkMob.State.KNEEL ? 98 : now[0].state() == WkMob.State.SLEEP ? 97 : now[0].phase());
            if (ph >= 97) {
                if (ph == 97) log(id + " WENT BACK TO SLEEP at hit " + hits);
                if (ph != 97) break;
                rounds++;
                on(() -> MobSystem.wake(p(), id));
                pass(50);
                continue;
            }
            if (ph != phase) log(id + " phase " + (phase = ph) + " at hit " + hits + ", tick " + (server.getTickCount() - start));
            if (ask(() -> Math.abs(now[0].getX() - p().getX()) > 4000)) cross();
            int[] did = ask(() -> {
                if (now[0].distanceTo(p()) > 4.5) p().teleportTo(level(), now[0].getX() + 1.6, now[0].getY() + .1, now[0].getZ(), 90, 0);
                now[0].invulnerableTime = 0;
                float was = now[0].getHealth();
                now[0].hurt(p().damageSources().playerAttack(p()), blow);
                return new int[]{now[0].getHealth() < was || !now[0].isAlive() ? 1 : 0};
            });
            hits += did[0];
            still = did[0] > 0 ? 0 : still + 1;
            pass(11);
            if (still < 12) continue;
            log(id + " shut at phase " + phase + ", hit " + hits);
            shut.accept(phase);
            rounds++;
            still = 0;
        }
        pass(200);
        rate(20);
        fighting = false;
        StringBuilder taken = new StringBuilder();
        TAKEN.forEach((k, f) -> taken.append(k).append(" x").append((int) f[0]).append(" sum ").append((int) f[1]).append(" max ").append(f[2]).append("; "));
        String end = ask(() -> (now[0].isRemoved() ? "gone " + now[0].getRemovalReason() : now[0].state().toString()) + " counted=" + Keeper.of(p()).sub("bosses").contains(id) + " got=" + p().getInventory().items.stream().filter(i -> !i.isEmpty()).map(i -> i.getCount() + " " + BuiltInRegistries.ITEM.getKey(i.getItem()).getPath()).toList());
        log(id + " END hits=" + hits + " ticks=" + (server.getTickCount() - start) + " " + end + " standing still took " + taken);
    }

    private static List<WkMob> crowd(String id, double r) {
        return ask(() -> level().getEntitiesOfClass(WkMob.class, new AABB(p().position(), p().position()).inflate(r), m -> m.contentId().equals(ns + ":" + id)));
    }

    /** Arrival, the great sight and the three outcomes of both worlds. */
    private static void looks() {
        outcomes(SK, "nightgate", "kings_house", "lull", 52, 1);
        ns = BO;
        outcomes(BO, "nursery", "marl", "marl", 58, 2);
    }

    private static void outcomes(String world, String hub, String sight, String town, double out, int n) {
        on(() -> {
            p().setGameMode(GameType.SURVIVAL);
            WorldSystem.warp(p(), world);
        });
        nap(7000);
        Vec3 feet = ask(() -> p().position()), ahead = ask(() -> p().getLookAngle());
        log(world + " arrival at " + feet + " looks " + ahead + ", sight at " + ask(() -> WorldSystem.site(server, world + ":" + sight).center().toShortString()));
        shot("a" + n + "0_arrival", false, 4000);
        if (n == 1) {
            cross();
            shot("a" + n + "1_asleep", false, 1500);
            cross();
        }
        cam(sight, false, n == 1 ? 120 : 150, 45, 38, 32);
        shot("a" + n + "2_sight", false, 5000);
        cam(sight, false, n == 1 ? 72 : 85, 0, n == 1 ? 14 : 4, 38);
        shot("a" + n + "3_sight_eye", false, 2500);
        for (String end : List.of("keep", "share", "free")) {
            cam(hub, false, out, 30, 24, 8);
            nap(2500);
            on(() -> Facts.set(server, world + ":resolution", end));
            rate(100);
            pass(1100);
            rate(20);
            shot("a" + n + "5_" + end + "_above", false, 1500);
            watch(feet, feet.add(ahead.scale(20)));
            shot("a" + n + "5_" + end + "_eye", false, 1500);
            cam(town, false, 80, 40, 45, 10);
            nap(1500);
            rate(100);
            pass(900);
            rate(20);
            shot("a" + n + "6_" + end + "_town", false, 1500);
        }
    }

    private static void sleepers() {
        on(() -> Facts.set(server, SK + ":elias", "free"));
        cam("belfry", false, 0, 0, 40, 40);
        nap(2500);
        BlockPos cup = point("cupboard");
        fighting = true;
        go(seek(cup, false, 6, "tied_cupboard").south(2));
        cross();
        boss("knocker_up", 1, "a06_knocker", 0, ph -> {
            cross();
            BlockPos c = seek(cup, false, 6, "tied_cupboard");
            go(c.south(2));
            use("cupboard", c, null);
            cross();
        });
        on(() -> Keeper.of(p()).sub("eider").putBoolean("asleep", false));

        cam("shut_gate", false, 6, 0, 2, 2);
        nap(3500);
        BlockPos leaf = point("shut_gate_leaf");
        boss("long_queue", 1, "a07_queue", 0, ph -> {
            if (ph == 2) {
                for (int i = 0; i < 3; i++) {
                    go(seek(leaf, false, 14, "gate_leaf").south(2));
                    use("gate", seek(leaf, false, 14, "gate_leaf"), null);
                    pass(50);
                }
                return;
            }
            cross();
            BlockPos g = seek(leaf, true, 14, "gate_leaf");
            log("dream gate leaf " + g + ", guests within 40: " + crowd("guest", 40).size());
            if (g == null) return;
            go(g.south(3));
            List<WkMob> guests = crowd("guest", 40);
            if (guests.size() < 3) for (int i = 0; i < 3; i++) ask(() -> MobSystem.spawn(level(), SK + ":guest", p().blockPosition()));
            else on(() -> guests.forEach(m -> m.teleportTo(p().getX(), p().getY(), p().getZ())));
            use("gate", g, null);
            pass(130);
            cross();
        });

        cam("kings_house", false, -20, 0, 27, 27);
        nap(3500);
        BlockPos lamp = point("queens_lamp");
        boss("osbert", 1, "a08_osbert", 0, ph -> {
            if (ph == 1) {
                cross();
                BlockPos l = seek(lamp, true, 5, "queens_lamp");
                log("dream lamp " + l + ", courtiers within 40: " + crowd("courtier", 40).size());
                if (l == null) return;
                for (int i = 0; i < 6; i++) {
                    go(l.north(2));
                    List<WkMob> all = crowd("courtier", 40);
                    on(() -> all.forEach(m -> m.teleportTo(p().getX(), p().getY(), p().getZ())));
                    use("queens_lamp", l, null);
                    pass(70);
                }
                cross();
            }
        });
        log("lamp awake " + seek(lamp, false, 5, "queens_lamp"));
    }

    private static void kingdom() {
        on(() -> {
            p().setGameMode(GameType.SURVIVAL);
            WorldSystem.warp(p(), SK);
        });
        nap(5000);
        log("arrival at " + ask(() -> p().blockPosition().toShortString() + " floor=" + level().getBlockState(p().blockPosition().below()).getBlock() + " looks=" + (int) p().getYRot()));
        shot("a01_arrival", true, 3000);
        cross();
        shot("a02_arrival_asleep", true, 1200);
        cross();
        cam("kings_house", false, 175, 45, 42, 30);
        shot("a03_king", false, 6000);
        cam("kings_house", false, 118, 0, 5, 34);
        shot("a04_king_eye", false, 2500);
        cam("kings_house", true, 175, 45, 42, 30);
        shot("a05_king_dream", false, 5000);

        sleepers();

        for (String end : List.of("keep", "free", "share")) {
            on(() -> Facts.set(server, SK + ":resolution", end));
            cam("nightgate", false, 52, 30, 24, 8);
            shot("a1_" + end, false, 5000);
        }
        for (String s : List.of("lull", "mill", "belfry", "pine", "shut_gate", "viaduct", "maze", "noon")) {
            above(s, false);
            shot("b_" + s, false, 3500);
            above(s, true);
            shot("b_" + s + "_dream", false, 3500);
        }
    }

    private static void memory(String key, int stage, String picture, int seconds) {
        on(() -> {
            p().setGameMode(GameType.SURVIVAL);
            try {
                var begin = Class.forName("dev.worldkeepers.worlds.BoneOrchard").getDeclaredMethod("begin", MinecraftServer.class, String.class, int.class, List.class, List.class);
                begin.setAccessible(true);
                begin.invoke(null, server, key, stage, List.of(p()), List.of());
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        });
        int start = server.getTickCount();
        pass(20);
        BlockPos in = ask(() -> p().blockPosition());
        log("memory " + key + stage + " at " + in.toShortString() + " floor=" + ask(() -> level().getBlockState(in.below()).getBlock().toString()));
        nap(seconds * 1000L);
        shot(picture, true, 50);
        rate(100);
        while (server.getTickCount() - start < 4000 && ask(() -> p().blockPosition().closerThan(in, 130))) nap(50);
        log("memory " + key + stage + (server.getTickCount() - start >= 4000 ? " NEVER ENDED" : " over after " + (server.getTickCount() - start) / 20 + " s"));
        rate(20);
    }

    private static void giants() {
        cam("heap_pit", false, 10, 0, 6, 2);
        nap(3500);
        boss("sexton", 2, "a08_sexton", 0, ph -> {});
        cam("furrow", false, 10, 20, 6, 6);
        nap(3500);
        boss("bellwether", 2, "a09_bellwether", 0, ph -> {});
        cam("mem_square", false, 14, 0, 4, 4);
        nap(3500);
        boss("anniversary", 2, "a10_anniversary", 0, ph -> {});
        nap(4000);
        shot("a11_after", true, 500);
        log("evening=" + Facts.get(server, BO + ":evening") + " after the square at " + ask(() -> p().blockPosition().toShortString()));
        use("way_out", null, null);
        memory("pippin", 1, "a05_kitchen", 9);
        memory("winnow", 3, "a06_market", 9);
        memory("bellwether", 3, "a07_crossroads", 9);
    }

    private static void orchard() {
        on(() -> {
            p().setGameMode(GameType.SURVIVAL);
            WorldSystem.warp(p(), BO);
        });
        nap(6000);
        log("arrival at " + ask(() -> p().blockPosition().toShortString() + " floor=" + level().getBlockState(p().blockPosition().below()).getBlock() + " looks=" + (int) p().getYRot()));
        shot("a01_arrival", true, 3000);
        on(() -> {
            BlockPos m = WorldSystem.site(server, BO + ":marl").center();
            p().lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(m).add(0, 40, 0));
        });
        shot("a02_marl_from_arrival", false, 1500);
        cam("marl", false, 140, 60, 50, 35);
        shot("a03_marl", false, 5000);
        cam("marl", false, 85, -20, 4, 40);
        shot("a04_marl_eye", false, 2500);
        giants();
        for (String end : List.of("keep", "free", "share")) {
            on(() -> Facts.set(server, BO + ":resolution", end));
            cam("nursery", false, 58, 34, 26, 8);
            shot("a1_" + end, false, 5000);
        }
        for (String s : List.of("winnow", "long_room", "heap_pit", "split", "sow_field", "furrow", "mem_kitchen", "mem_market", "mem_crossroads", "mem_square", "mem_holding", "marl")) {
            above(s, false);
            shot("b_" + s, false, 3500);
        }
    }

    // --- round two: the views, a boss that dozes off, the castle in the sky, the tournament, the moon, the wave ------------------

    private static BlockPos dreamt(String point) {
        BlockPos b = point(point);
        return b == null ? null : b.offset(WorldSystem.mirror(SK), 0, 0);
    }

    /** From one point towards another, forward blocks past the first and up. */
    private static void between(String a, String b, boolean dream, double fwd, double side, double up, double upTo) {
        BlockPos x = dream ? dreamt(a) : point(a), y = dream ? dreamt(b) : point(b);
        if (x == null || y == null) { log("NO POINT " + a + " " + b); return; }
        Vec3 f = Vec3.atCenterOf(x), t = Vec3.atCenterOf(y), d = t.subtract(f).multiply(1, 0, 1).normalize();
        watch(f.add(d.scale(fwd)).add(new Vec3(-d.z, 0, d.x).scale(side)).add(0, up, 0), t.add(0, upTo, 0));
    }

    /** Repeated buildings are not in the list of sites, so ask the plan. */
    private static void copy(String kind, boolean dream, double out, double side, double up, double look, String name) {
        Object[] at = ask(() -> {
            try {
                Class<?> plan = Class.forName("dev.worldkeepers.world.Plan");
                var of = plan.getDeclaredMethod("of", net.minecraft.world.level.Level.class); of.setAccessible(true);
                var near = plan.getDeclaredMethod("near", int.class, int.class, int.class, int.class); near.setAccessible(true);
                Object[] best = null; double d = 1e9;
                for (Object place : (List<?>) near.invoke(of.invoke(null, level()), -900, -900, 900, 900)) {
                    var site = place.getClass().getDeclaredMethod("site"); site.setAccessible(true);
                    WorldSystem.Site s = (WorldSystem.Site) site.invoke(place);
                    if (!s.id().endsWith(":" + kind)) continue;
                    double e = s.center().distSqr(BlockPos.ZERO);
                    if (e < d) { d = e; best = new Object[]{s}; }
                }
                return best;
            } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        });
        if (at == null) { log("NONE OF " + kind); return; }
        WorldSystem.Site s = (WorldSystem.Site) at[0];
        log(kind + " at " + s.center().toShortString());
        Vec3 front = Vec3.atLowerCornerOf(s.rotation().rotate(Direction.SOUTH).getNormal()), c = Vec3.atCenterOf(s.center()).add(dream ? WorldSystem.mirror(ns) : 0, 0, 0);
        watch(c.add(front.scale(out)).add(front.yRot(1.5708f).scale(side)).add(0, up, 0), c.add(0, look, 0));
        nap(6000); shot(name, false, 3000);
    }

    private static void views() {
        on(() -> WorldSystem.warp(p(), SK)); nap(9000); shot("50_arrival_awake", false, 2000);
        cam("lull", false, 78, 40, 40, 6); nap(9000); shot("51_lull_awake", false, 2000);
        on(() -> WorldSystem.warp(p(), SK)); nap(3000); cross(); nap(11000); shot("52_arrival_dream", false, 2000);
        cam("kings_bed", true, 100, 56, 66, 44); nap(9000); shot("53_bed_dream", false, 2000);
        between("belly", "kings_mouth", true, 22, 0, 19, 15); shot("54_face", false, 2000);
        doze("osbert", "hall");
    }

    /** Wakes a boss, puts it to sleep at once and looks at the arena before, during and after. */
    private static void doze(String id, String at) {
        cross(); BlockPos hall = point(at); go(hall); nap(6000);
        on(() -> { p().setGameMode(GameType.SURVIVAL); p().addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 99999, 4, false, false)); });
        WkMob b = ask(() -> { WkMob m = dev.worldkeepers.mob.MobSystem.find(level(), SK + ":" + id); if (m == null) { m = dev.worldkeepers.mob.MobSystem.spawn(level(), SK + ":" + id, hall); m.home(hall); } p().teleportTo(level(), m.getX() + 9, m.getY() + 1, m.getZ() + 2, 100, 5); m.begin(p()); return m; });
        TAKEN.clear(); fighting = true; pass(80); shot("60_boss_before", true, 100);
        on(() -> dev.worldkeepers.worlds.SleepingKingdomExtra.doze(b)); pass(34); shot("61_boss_dream", true, 100);
        log("doze " + ask(() -> b.state() + " fact " + dev.worldkeepers.core.Facts.get(server, SK + ".flip") + " at " + b.blockPosition().toShortString()));
        pass(300); shot("62_boss_after", true, 100); fighting = false; log("hurt in the dream by " + TAKEN.entrySet().stream().map(e -> e.getKey() + " x" + (int) e.getValue()[0]).toList());
        log("awake again " + ask(() -> b.state() + " fact " + dev.worldkeepers.core.Facts.get(server, SK + ".flip")));
        on(() -> { b.discard(); p().removeAllEffects(); });
    }

    private static String book() {
        return ask(() -> dev.worldkeepers.core.Facts.questState.apply(p(), SK + ":housekeeping_book"));
    }

    private static void moment() {
        on(() -> WorldSystem.warp(p(), SK));
        nap(4000);
        on(() -> { p().setGameMode(GameType.SURVIVAL); p().addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 99999, 4, false, false)); dev.worldkeepers.core.Hooks.run(p(), List.of("start:" + SK + ":housekeeping_book")); });
        BlockPos hall = point("hall");
        go(hall);
        pass(60); shot("30_yawn", true, 100);
        pass(60);
        log("first ride: asleep " + dreaming() + " quest " + book());
        // Whoever leaves the world in the middle of the ride gets another one.
        on(() -> WorldSystem.warp(p(), "firstmark"));
        nap(5000);
        on(() -> WorldSystem.warp(p(), SK));
        nap(3000);
        log("back: asleep " + dreaming() + " quest " + book());
        go(hall);
        pass(330); shot("31_sky_hall", true, 1500);
        log("riding: asleep " + dreaming() + " at " + ask(() -> p().blockPosition().toShortString() + " wall " + p().isInWall()));
        go(dreamt("sky_yard")); pass(30); shot("32_yard", true, 1500);
        for (int i = 1; i <= 4; i++) {
            BlockPos k = dreamt("knob_" + i);
            go(k.offset(0, 0, 0).above(2)); pass(12);
            if (i == 2) { cam("sky_castle", true, 78, 40, 30, 0); shot("33_castle_flying", false, 3000); go(k.above(2)); pass(10); }
            use("tuck", k, null); pass(20); shot("34_knob" + i, true, 800);
        }
        pass(60);
        log("after: asleep " + dreaming() + " at " + ask(() -> p().blockPosition().toShortString()) + " feat " + ask(() -> dev.worldkeepers.ui.Feats.has(p(), SK + ":tucked_in")) + " quest " + book());
        // the tournament
        cross();
        BlockPos ring = dreamt("pillow_ring");
        go(ring.above()); pass(30);
        on(() -> Hooks.run(p(), List.of("give:" + SK + ":feather_pillow*1")));
        use("tournament", ring, null);
        pass(100); shot("35_tournament", true, 500);
        for (int i = 0; i < 60; i++) {
            on(() -> level().getEntitiesOfClass(WkMob.class, p().getBoundingBox().inflate(12), m -> m.contentId().contains("pillow_")).stream().limit(1).forEach(m -> { p().teleportTo(level(), m.getX() + (p().getX() - m.getX()) * .3, p().getY(), m.getZ() + (p().getZ() - m.getZ()) * .3, 0, 0); m.hurt(p().damageSources().playerAttack(p()), 5); }));
            pass(20);
            if (i == 20) shot("36_tournament", true, 100);
        }
        rate(100); pass(1300); rate(20);
        log("tournament: feat " + ask(() -> dev.worldkeepers.ui.Feats.has(p(), SK + ":fluffed")) + " items " + ask(() -> p().getInventory().items.stream().filter(i -> !i.isEmpty()).toList()));
        shot("37_after", true, 200);
        BlockPos door = dreamt("head_door");
        go(door); pass(30); use("bigger", door, null); pass(20); shot("38_kings_dream", true, 2000);
        log("dream room " + ask(() -> p().blockPosition().toShortString() + " wall " + p().isInWall()));
        use("bigger", p().blockPosition(), null); pass(20);
        log("back in head " + ask(() -> p().blockPosition().toShortString()) + " want " + door.toShortString());
        BlockPos moon = dreamt("moon_door"); go(moon); pass(20); for (int i = 0; i < 4; i++) { use("knock", moon.above(), null); pass(10); }
        shot("39_in_the_moon", true, 2000);
        use("knock", p().blockPosition(), null); pass(10); log("moon out " + ask(() -> p().blockPosition().toShortString()) + " want " + moon.toShortString());
        go(dreamt("surf_from").above(1)); pass(300); shot("40_wave", true, 100);
        for (int i = 0; i < 12; i++) { pass(20); log("surf " + ask(() -> p().blockPosition().toShortString())); if (i == 3) shot("qa_sleep", true, 50); }
    }
}
