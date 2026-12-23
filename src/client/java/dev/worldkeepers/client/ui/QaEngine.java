package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Type;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;

import java.io.File;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Tours for the photographer: every gateway, death everywhere, spawning, every weapon, the HUD in a fight, the skies. Results are logged as QA lines. */
public final class QaEngine {
    private record Step(Runnable run, BooleanSupplier until, int max) {}

    private static final Deque<Step> TODO = new ArrayDeque<>();
    private static Step now;
    private static int age;
    private static long clock;
    private static boolean touring;
    private static volatile boolean sprinting;
    private static volatile String goal = "";

    private QaEngine() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(QaEngine::tick);
        List<String> worlds = Content.namespaces().stream().filter(n -> !n.equals("firstmark") && Content.obj(Content.world(n), "gen").size() > 0).toList();
        int half = (worlds.size() + 1) / 2;
        Scenes.add("qa_travel_a", mc -> tour(() -> {
            zone("firstmark");
            worlds.subList(0, half).forEach(QaEngine::travel);
        }), 9500);
        Scenes.add("qa_travel_b", mc -> tour(() -> worlds.subList(half, worlds.size()).forEach(QaEngine::travel)), 9500);
        Scenes.add("qa_bar", mc -> tour(QaEngine::bar), 3000);
        Scenes.add("qa_feel", mc -> tour(() -> {
            weapons();
            hud();
            worlds.forEach(QaEngine::sky);
        }), 9500);
    }

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static void tour(Runnable plan) {
        touring = true;
        command("execute in minecraft:overworld run forceload add -16 -16 16 16");
        step(() -> {}, () -> false, 60);
        step(() -> command("execute in minecraft:overworld run fill -15 199 -24 15 199 15 minecraft:stone"), () -> false, 5);
        plan.run();
    }

    private static void tick(Minecraft mc) {
        if (!touring) return;
        if (now != null && ++age < now.max && !now.until.getAsBoolean()) return;
        now = TODO.poll();
        age = 0;
        if (now == null) {
            touring = false;
            say("TOUR DONE");
            mc.stop();
            return;
        }
        try {
            now.run.run();
        } catch (RuntimeException e) {
            say("THREW " + e);
        }
    }

    private static void step(Runnable run, BooleanSupplier until, int max) {
        TODO.add(new Step(run, until, max));
    }

    private static void rest(int ticks) {
        step(() -> {}, () -> false, ticks);
    }

    private static void say(String what) {
        System.out.println("QA " + what);
    }

    private static void command(String c) {
        Scenes.command(mc(), c);
    }

    private static void server(Consumer<ServerPlayer> run) {
        var server = mc().getSingleplayerServer();
        server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void photo(String name) {
        step(() -> Screenshot.grab(new File(System.getProperty("harness.out", ".")), name + ".png", mc().getMainRenderTarget(), c -> {}), () -> false, 2);
    }

    private static String here() {
        return mc().level == null ? "" : Worldkeepers.ns(mc().level);
    }

    private static boolean drawn() {
        return age > 15 && mc().screen == null && mc().levelRenderer.hasRenderedAllSections();
    }

    private static String standing(ServerPlayer p) {
        BlockPos under = p.getOnPos();
        return Worldkeepers.ns(p.level()) + " " + p.blockPosition().toShortString() + " on " + BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(under).getBlock()).getPath() + (p.onGround() ? "" : " NOT ON GROUND")
                + (p.isInWall() ? " IN A WALL" : "") + (p.isInWater() ? " IN WATER" : "") + ", light " + p.level().getMaxLocalRawBrightness(p.blockPosition()) + ", health " + Math.round(p.getHealth());
    }

    // --- travel -------------------------------------------------------------------------------------------------------

    private static String gate() {
        return BuiltInRegistries.BLOCK.stream().filter(b -> b.getClass().getSimpleName().equals("Gate")).findFirst().map(b -> BuiltInRegistries.BLOCK.getKey(b).toString()).orElse("minecraft:stone");
    }

    private static void before(String ns) {
        command("execute in minecraft:overworld run fill -4 200 0 4 203 0 minecraft:air");
        server(p -> Sched.in(3, () -> command("execute in minecraft:overworld run fill -4 200 0 4 203 0 " + gate() + "{to:\"" + ns + "\"}")));
        command("execute in minecraft:overworld run tp @s 0.5 200 4.5 180 0");
    }

    private static void travel(String ns) {
        step(() -> {
            command("gamemode survival @s");
            command("effect give @s minecraft:instant_health 1 10 true");
            before(ns);
        }, () -> here().equals("firstmark") && age > 10, 200);
        step(() -> mc().options.keyUp.setDown(true), () -> !here().equals("firstmark"), 40);
        step(() -> {
            say(ns + " locked gate " + (here().equals("firstmark") ? "holds" : "LETS THROUGH to " + here()));
            mc().options.keyUp.setDown(false);
        }, () -> false, 4);
        if (TODO.size() < 24) photo("locked");
        step(() -> {
            server(p -> Facts.set(p.server, ns + ":gate", "open"));
            before(ns);
        }, () -> here().equals("firstmark") && age > 10, 200);
        step(() -> {
            clock = System.nanoTime();
            mc().options.keyUp.setDown(true);
        }, () -> here().equals(ns), 500);
        step(() -> {
            mc().options.keyUp.setDown(false);
            say(ns + " open gate " + (here().equals(ns) ? "works" : "DOES NOT WORK, still in " + here()) + " after " + (System.nanoTime() - clock) / 1000000 + " ms");
        }, QaEngine::drawn, 300);
        step(() -> server(p -> say(ns + " drawn after " + (System.nanoTime() - clock) / 1000000 + " ms, arrives at " + standing(p) + ", tick " + p.server.getAverageTickTimeNanos() / 10000 / 100. + " ms")), () -> false, 5);
        photo("arrive_" + ns);
        step(() -> server(p -> back(p, ns)), () -> !here().equals(ns), 200);
        step(() -> say(ns + " own gateway back " + (here().equals(goal) ? "works" : "DOES NOT LEAD BACK, in " + here())), () -> false, 2);
        to(ns);
        step(() -> {
            String stone = BuiltInRegistries.ITEM.keySet().stream().filter(k -> k.getNamespace().equals(Worldkeepers.ID) && k.getPath().contains("return")).map(Object::toString).findFirst().orElse("");
            if (stone.isEmpty()) say("NO RETURN STONE among the items");
            else command("item replace entity @s weapon.mainhand with " + stone);
        }, () -> false, 12);
        step(() -> {
            mc().gameMode.useItem(mc().player, InteractionHand.MAIN_HAND);
            mc().options.keyUse.setDown(true);
        }, () -> here().equals("firstmark"), 200);
        step(() -> {
            mc().options.keyUse.setDown(false);
            say(ns + " return stone " + (here().equals("firstmark") ? "works" : "DOES NOT WORK, in " + here()));
        }, () -> false, 5);
        to(ns);
        step(() -> command("kill @s"), () -> mc().player != null && mc().player.isDeadOrDying() && age > 25, 80);
        step(() -> {
            if (mc().player.isDeadOrDying()) mc().player.respawn();
            else say(ns + " CANNOT DIE");
        }, () -> age > 10 && mc().player != null && !mc().player.isDeadOrDying() && drawn(), 300);
        rest(20);
        step(() -> server(p -> say(ns + " after death at " + standing(p) + (p.isAlive() ? "" : " STILL DEAD"))), () -> false, 5);
        zone(ns);
    }

    private static void to(String ns) {
        step(() -> server(p -> WorldSystem.warp(p, ns)), () -> here().equals(ns) && drawn(), 400);
    }

    /** Through the nearest gateway of the world itself. */
    private static void back(ServerPlayer p, String ns) {
        ServerLevel level = p.serverLevel();
        Block gate = BuiltInRegistries.BLOCK.stream().filter(b -> b.getClass().getSimpleName().equals("Gate")).findFirst().orElseThrow();
        BlockPos best = null;
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-56, -24, -56), p.blockPosition().offset(56, 30, 56))) {
            if (level.getBlockState(b).is(gate) && (best == null || b.distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) best = b.immutable();
        }
        if (best == null) {
            say(ns + " has NO GATEWAY within 56 blocks of the arrival");
            return;
        }
        var e = level.getBlockEntity(best);
        goal = e == null ? "?" : e.saveWithoutMetadata(level.registryAccess()).getString("to");
        if (!goal.equals("firstmark")) Facts.set(p.server, goal + ":gate", "open");
        say(ns + " gateway to \"" + goal + "\" is " + Math.round(Math.sqrt(best.distSqr(p.blockPosition()))) + " blocks away");
        p.teleportTo(best.getX() + .5, best.getY(), best.getZ() + .5);
    }

    // --- spawning and time --------------------------------------------------------------------------------------------

    private static BlockPos wild(ServerLevel level, String ns) {
        var sites = WorldSystem.sites(level.getServer(), ns);
        int y0 = sites.stream().findFirst().map(s -> s.center().getY()).orElse(70);
        for (int r = 280; r > 60; r -= 60) for (int i = 0; i < 12; i++) {
            int x = (int) (Math.cos(i * .52) * r), z = (int) (Math.sin(i * .52) * r);
            BlockPos at = new BlockPos(x, y0, z);
            if (sites.stream().anyMatch(s -> s.box().inflatedBy(48).isInside(at))) continue;
            level.getChunk(x >> 4, z >> 4);
            for (int k = 0; k < 170; k++) {
                BlockPos b = at.above(k % 2 == 0 ? k / 2 : -(k + 1) / 2);
                if (!level.isOutsideBuildHeight(b) && level.getBlockState(b).isAir() && level.getBlockState(b.above()).isAir() && level.getBlockState(b.below()).isCollisionShapeFullBlock(level, b.below())) return b;
            }
        }
        return null;
    }

    private static void zone(String ns) {
        step(() -> server(p -> {
            ServerLevel level = Worldkeepers.level(p.server, ns);
            if (level != null) level.getChunk(40 >> 4, -480 >> 4);
            BlockPos at = level == null ? null : ns.equals("firstmark") ? level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(40, 0, -480)) : wild(level, ns);
            if (at == null) {
                say(ns + " has no wild ground");
                return;
            }
            p.setGameMode(GameType.CREATIVE);
            p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        }), () -> here().equals(ns) && age > 40 && drawn(), 300);
        step(() -> server(p -> {
            say(ns + " worst tick while the land loaded: " + Arrays.stream(p.server.getTickTimesNanos()).max().orElse(0) / 1000000 + " ms");
            clock = System.nanoTime();
            p.server.tickRateManager().requestGameToSprint(1200);
            sprinting = true;
        }), () -> sprinting && age > 10 && !mc().getSingleplayerServer().tickRateManager().isSprinting(), 900);
        step(() -> {
            long ns1200 = System.nanoTime() - clock;
            sprinting = false;
            server(p -> census(p, ns, ns1200));
        }, () -> false, 10);
        photo("wild_" + ns);
    }

    private static void census(ServerPlayer p, String ns, long time) {
        ServerLevel level = p.serverLevel();
        Map<String, Integer> near = new TreeMap<>();
        int inside = 0, foes = 0;
        for (WkMob m : level.getEntities(EntityTypeTest.forClass(WkMob.class), m -> m.kind().equals("mob"))) {
            boolean foe = m.def().mood.equals("hostile");
            if (m.distanceTo(p) < 80) {
                near.merge(m.contentId(), 1, Integer::sum);
                if (foe) foes++;
            }
            if (foe && WorldSystem.sites(p.server, ns).stream().anyMatch(s -> Content.flag(s.json(), "safe", false) && s.box().isInside(m.blockPosition()))) inside++;
        }
        String who = ns.equals("firstmark") ? spy(() -> chunks(level, 2000)) : "";
        long t = System.nanoTime();
        chunks(level, ns.equals("firstmark") ? 4000 : -p.getBlockX());
        say(ns + " wild at " + p.blockPosition().toShortString() + ": " + time / 12000000 / 100. + " ms per tick, " + (System.nanoTime() - t) / 36000000 + " ms per new chunk" + who + ", " + foes + " foes, creatures " + near + (inside > 0 ? ", " + inside + " FOES IN SAFE PLACES" : ""));
    }

    private static void chunks(ServerLevel level, int x) {
        for (int i = 0; i < 6; i++) for (int k = 0; k < 6; k++) level.getChunk((x >> 4) + i, k);
    }

    /** How much of the work is ours, and where. */
    private static String spy(Runnable work) {
        Map<String, Integer> ours = new HashMap<>();
        int[] all = {0};
        Thread boss = Thread.currentThread(), spy = new Thread(() -> {
            while (!Thread.interrupted()) {
                Thread.getAllStackTraces().forEach((t, f) -> {
                    if (f.length == 0 || !t.getName().startsWith("Worker-") && t != boss || f[0].getMethodName().startsWith("park")) return;
                    all[0]++;
                    for (StackTraceElement x : f) if (x.getClassName().startsWith("dev.worldkeepers") && !x.getClassName().contains("QaEngine")) {
                        ours.merge(x.getFileName() + ":" + x.getLineNumber(), 1, Integer::sum);
                        break;
                    }
                });
                try {
                    Thread.sleep(8);
                } catch (InterruptedException e) {
                    return;
                }
            }
        });
        spy.start();
        work.run();
        spy.interrupt();
        try {
            spy.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return " (ours is " + ours.values().stream().mapToInt(Integer::intValue).sum() * 100 / Math.max(1, all[0]) + "% of it: " + ours.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(4).toList() + ")";
    }

    // --- feel ---------------------------------------------------------------------------------------------------------

    private static void weapons() {
        Map<Type, String> one = new EnumMap<>(Type.class);
        for (String id : CombatSystem.WEAPONS.keySet()) one.putIfAbsent(CombatSystem.WEAPONS.get(id).type, id);
        step(() -> {
            command("gamemode creative @s");
            command("execute in minecraft:overworld run tp @s 0.5 200 4.5 180 4");
        }, QaEngine::drawn, 200);
        one.forEach((type, id) -> {
            step(() -> {
                command("kill @e[type=minecraft:zombie]");
                command("summon zombie 0.5 200 1.2 {NoAI:1b,Silent:1b}");
                command("item replace entity @s weapon.mainhand with " + id);
            }, () -> false, 24);
            step(() -> KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(0)), () -> false, 5);
            photo("feel_" + type.name().toLowerCase(Locale.ROOT));
            rest(8);
        });
    }

    private static void scale(int n) {
        mc().options.guiScale().set(n);
        mc().resizeDisplay();
    }

    private static void hud() {
        step(() -> {
            command("kill @e[type=minecraft:zombie]");
            command("gamemode survival @s");
            command("effect give @s minecraft:resistance 120 4 true");
            command("execute in minecraft:overworld run tp @s 0.5 200 7.5 180 4");
            server(p -> Hooks.run(p, List.of("wake:buried_sun:old_grist")));
        }, () -> false, 95);
        photo("hud_2");
        step(() -> {
            scale(3);
            server(p -> Content.all("quests").keySet().stream().filter(q -> q.startsWith("firstmark:")).limit(2).forEach(q -> Hooks.run(p, List.of("start:" + q))));
        }, () -> false, 16);
        photo("hud_3");
        step(() -> Scenes.ALL.entrySet().stream().filter(e -> e.getKey().contains("journal")).findFirst().ifPresentOrElse(e -> e.getValue().setup().accept(mc()), () -> say("no journal scene")), () -> false, 12);
        photo("journal_3");
        step(() -> {
            mc().setScreen(null);
            scale(2);
            command("kill @e[type=!player,distance=..60]");
            command("gamemode creative @s");
        }, () -> false, 10);
    }

    /** Leaves a world in the middle of a fight. */
    private static void bar() {
        step(() -> {
            command("gamemode survival @s");
            command("effect give @s minecraft:resistance 120 4 true");
            server(p -> {
                ServerLevel level = p.serverLevel();
                level.getChunk(3000 >> 4, 0);
                p.teleportTo(level, 3000.5, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(3000, 0, 8)).getY(), 8.5, 180, 0);
            });
        }, QaEngine::drawn, 300);
        step(() -> server(p -> Hooks.run(p, List.of("wake:buried_sun:old_grist"))), () -> age > 40 && bars() > 0, 200);
        step(() -> say("boss bars in the fight: " + bars()), () -> false, 2);
        to("workshop");
        rest(60);
        step(() -> say("boss bars in " + here() + " after leaving the fight: " + bars()), () -> false, 2);
    }

    private static int bars() {
        try {
            var events = net.minecraft.client.gui.components.BossHealthOverlay.class.getDeclaredField("events");
            events.setAccessible(true);
            return ((Map<?, ?>) events.get(mc().gui.getBossOverlay())).size();
        } catch (ReflectiveOperationException e) {
            return -1;
        }
    }

    private static void sky(String ns) {
        JsonObject world = Content.world(ns);
        int mirror = Content.integer(Content.obj(world, "gen"), "mirror", 0);
        boolean orb = Content.obj(Content.obj(world, "sky"), "orb").size() > 0;
        if (!orb && mirror == 0) return;
        to(ns);
        if (orb) {
            step(() -> server(p -> p.connection.teleport(p.getX(), p.getY(), p.getZ(), -145, -22)), QaEngine::drawn, 200);
            photo("sky_" + ns);
        }
        if (mirror > 0) {
            step(() -> server(p -> p.teleportTo(p.serverLevel(), p.getX() + mirror, p.getY(), p.getZ(), p.getYRot(), -12)), () -> age > 40 && drawn(), 300);
            photo("mirror_" + ns);
        }
    }
}
