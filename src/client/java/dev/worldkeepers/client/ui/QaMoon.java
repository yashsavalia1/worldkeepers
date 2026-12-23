package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.BorrowedMoonExtra;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Playtest scenes of the Borrowed Moon and the Seventh Expedition: arrival, endings, and every boss fought at its own place. */
public final class QaMoon {
    private static final String M = "borrowed_moon", S = "seventh_expedition";
    private static final Map<String, String> BOSSES = new LinkedHashMap<>();
    private static final Deque<String> queue = new ArrayDeque<>();
    private static String id;
    private static WkMob mob;
    private static int t, hits, landed, hurts, blind, moved, lastTell, shot;
    private static float sum, most;
    private static final Set<String> tells = new TreeSet<>(), states = new TreeSet<>();
    private static final Set<Integer> phases = new TreeSet<>();

    static {
        for (String s : "bailiff@bailiff_ring reverend@farm seamwright@understaple kettle@lamps waymark@unclaimed fathom@harbour borrower@cutting_yard hale@district_one".split(" ")) BOSSES.put(M + ":" + s.split("@")[0], M + ":" + s.split("@")[1]);
        for (String s : "sixth_hill@row_nine footnote@second_opinion standing_order@fort_reply any_other_business@halves old_lesson@the_gap dummy@fort_reply argument@halves ilse@homefire regulator@coupling".split(" ")) BOSSES.put(S + ":" + s.split("@")[0], S + ":" + s.split("@")[1]);
    }

    private QaMoon() {}

    public static void init() {
        for (String ns : List.of(M, S)) Scenes.add("qm_warp_" + ns, mc -> server(mc, p -> {
            p.setYRot(200);
            WorldSystem.warp(p, ns);
        }), 160);
        view("qm_moon_arrive", M + ":district_one", 0, 3, 42, 0, 20, -20, "");
        view("qm_yard_arrive", S + ":coupling", -15, 3, 66, 0, 24, 0, "");
        view("qm_yard_north", S + ":coupling", 70, 46, -96, 0, 8, -20, "");
        view("qm_yard_south", S + ":coupling", -92, 40, 92, 0, 10, 10, "");
        view("qm_yard_west", S + ":coupling", -112, 7, -44, -40, 6, -20, "");
        view("qm_sitting", S + ":coupling", 4, 6, 56, 0, 1, 45, "sitting=called");
        Scenes.add("qm_fights", mc -> server(mc, p -> {
            queue.addAll(BOSSES.keySet());
            p.server.tickRateManager().setTickRate(100);
        }), 20);
        Scenes.add("qm_play", mc -> server(mc, p -> {
            mc.options.hideGui = false;
            playMoon();
            playRide();
            playYard();
            playing = true;
        }), 20);
        for (boolean yard : new boolean[]{true, false}) Scenes.add(yard ? "qm_play_yard" : "qm_play_ride", mc -> server(mc, p -> {
            mc.options.hideGui = false;
            if (yard) playYard();
            else playRide();
            playing = true;
        }), 20);
        Hooks.onSignal((p, what, count) -> signals.add(what));
        Scenes.add("qm_two", mc -> server(mc, p -> {
            queue.addAll(List.of(S + ":regulator", S + ":ilse"));
            p.server.tickRateManager().setTickRate(100);
        }), 20);
        for (int far : new int[]{30, 85}) Scenes.add("qm_halves_" + far, mc -> server(mc, p -> path(p, far)), 160);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            if (playing && e instanceof ServerPlayer) System.out.println("QA " + Worldkeepers.ns(e.level()) + " DAMAGE " + taken + " by " + source.getMsgId() + " from " + source.getEntity());
            if (id == null || mob == null || !(e instanceof ServerPlayer) || t - lastTell <= 60) return;
            String who = source.getEntity() instanceof WkMob m ? m.contentId() : String.valueOf(source.getEntity());
            System.out.println("QA late hit in " + id + " by " + who + " " + source.getMsgId() + " via " + source.getDirectEntity() + ", " + (t - lastTell) + " ticks after the last wind-up, phase " + mob.phase());
        });
        for (String end : List.of("free", "share", "keep")) {
            view("qm_moon_" + end, M + ":district_one", 0, 3, 42, 0, 20, -20, "resolution=" + end);
            view("qm_yard_" + end, S + ":coupling", -15, 3, 66, 0, 16, 0, "resolution=" + end);
        }
        places();
        ServerTickEvents.END_SERVER_TICK.register(QaMoon::tick);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (id != null || !queue.isEmpty() || playing) hold();
        });
    }

    /** Stands on the ground this far in front of the Halves, and walks the way in on paper: one block up, four down. */
    private static void path(ServerPlayer p, int far) {
        WorldSystem.Site s = WorldSystem.site(p.server, S + ":halves");
        ServerLevel l = Worldkeepers.level(p.server, S);
        var out = s.rotation().rotate(Direction.SOUTH).getNormal();
        var side = s.rotation().rotate(Direction.EAST).getNormal();
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        Vec3 c = Vec3.atBottomCenterOf(s.center()), at = c.add(out.getX() * (53 + far), 40, out.getZ() * (53 + far));
        face(p, l, at, c);
        Sched.in(100, () -> {
            int[][] h = new int[101][61];
            for (int i = 0; i <= 100; i++) for (int k = 0; k <= 60; k++) h[i][k] = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.center().getX() + out.getX() * (45 + i) + side.getX() * (k - 30), s.center().getZ() + out.getZ() * (45 + i) + side.getZ() * (k - 30));
            StringBuilder line = new StringBuilder();
            for (int i = 0; i <= 100; i += 5) line.append(h[i][30] - s.center().getY()).append(' ');
            boolean[][] seen = new boolean[101][61];
            Deque<int[]> open = new ArrayDeque<>(List.of(new int[]{100, 30}));
            int near = 100;
            while (!open.isEmpty()) {
                int[] q = open.poll();
                if (seen[q[0]][q[1]]) continue;
                seen[q[0]][q[1]] = true;
                near = Math.min(near, q[0]);
                for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, 1}, {0, -1}}) {
                    int i = q[0] + d[0], k = q[1] + d[1];
                    if (i < 0 || k < 0 || i > 100 || k > 60 || seen[i][k]) continue;
                    int up = h[i][k] - h[q[0]][q[1]];
                    if (up <= 1 && up >= -4) open.add(new int[]{i, k});
                }
            }
            int y = h[8 + far][30];
            BlockPos feet = BlockPos.containing(at.x, y, at.z);
            System.out.println("QA seventh halves path " + (near == 0 ? "PASS" : "FAIL stops " + (near - 8) + " blocks before the edge") + ", light " + l.getMaxLocalRawBrightness(feet) + ", ground from inside out: " + line);
            face(p, l, new Vec3(at.x, y + .2, at.z), c.add(0, 8, 0));
        });
    }

    /** A point in the coordinates of a building's own drawing. */
    private static Vec3 in(MinecraftServer s, String site, double x, double y, double z) {
        WorldSystem.Site at = WorldSystem.site(s, M + ":" + site);
        JsonArray b = Content.get("builds", Content.str(at.json(), "build", "")).getAsJsonArray("base");
        return Vec3.atCenterOf(at.center().offset(BlockPos.containing(x - b.get(0).getAsInt(), y - b.get(1).getAsInt(), z - b.get(2).getAsInt()).rotate(at.rotation())));
    }

    /** From one point of a building to another, at this hour of the tide. */
    private static void look(String name, int ticks, long tide, String site, double[] from, double[] to, Consumer<ServerPlayer> more) {
        Scenes.add(name, mc -> server(mc, p -> {
            ((net.minecraft.world.level.storage.ServerLevelData) p.server.overworld().getLevelData()).setGameTime(120000 + tide);
            boolean fly = from.length < 4;
            p.setGameMode(fly ? GameType.CREATIVE : GameType.SURVIVAL);
            p.getAbilities().flying = fly;
            p.onUpdateAbilities();
            face(p, Worldkeepers.level(p.server, M), in(p.server, site, from[0], from[1], from[2]).add(0, fly ? -1.6 : -.45, 0), in(p.server, site, to[0], to[1], to[2]));
            more.accept(p);
        }), ticks);
    }

    private static double[] v(double... d) {
        return d;
    }

    private static void touch(ServerPlayer p, String use, BlockPos at) {
        Hooks.USES.get(M + ":" + use).use(p, p.serverLevel(), at, net.minecraft.world.item.ItemStack.EMPTY);
    }

    private static void places() {
        Consumer<ServerPlayer> no = p -> {};
        look("mo_arrive", 300, 4000, "district_one", v(151, 60, 213), v(160, 110, 50), no);
        look("mo_outside", 260, 4000, "district_one", v(310, 84, 330), v(150, 90, 100), no);
        look("mo_square", 200, 4000, "district_one", v(140, 52, 186), v(168, 46, 140), no);
        look("mo_crown", 240, 4000, "district_one", v(140, 192, 55), v(170, 215, 10), no);
        look("mo_down", 200, 4000, "district_one", v(181, 191, 58), v(150, 40, 190), no);
        look("mo_gallery", 200, 4000, "district_one", v(100, 175, 50), v(200, 173, 50), no);
        look("mo_under", 200, 4000, "district_one", v(100, 44, 112), v(40, 75, 104), no);
        // Through the plate, up forty blocks and on along the street, as a player would.
        look("mo_street", 260, 4000, "district_one", v(34, 41, 106, 1), v(90, 40, 106), no);
        look("mo_street_upright", 260, 4000, "district_one", v(34, 41, 106, 1), v(90, 40, 106), p -> {
            dev.worldkeepers.world.Ceiling.upright = true;
            Sched.in(280, () -> dev.worldkeepers.world.Ceiling.upright = false);
        });
        look("mo_wall", 160, 4000, "district_one", v(34, 52, 72), v(60, 90, 50), no);
        look("mo_farm", 240, 4000, "farm", v(130, 34, 120), v(100, 36, 70), no);
        look("mo_orangery", 240, 4000, "lamps", v(134, 22, 74), v(160, 30, 74), no);
        look("mo_church", 240, 4000, "unclaimed", v(70, 40, 90), v(84, 66, 28), no);
        look("mo_light", 260, 1000, "harbour", v(50, 62, 101), v(92, 56, 40), no);
        look("mo_quay", 200, 4000, "harbour", v(20, 53, 32), v(110, 55, 18), no);
        look("mo_hall", 200, 4000, "harbour", v(103, 53, 21), v(124, 56, 8), no);
        look("mo_ship", 240, 1000, "harbour", v(58, 53, 86), v(76, 58, 100), no);
        look("mo_race", 170, 4000, "harbour", v(121, 52, 53, 1), v(112, 56, 74), p -> Sched.in(110, () -> touch(p, "crate", BlockPos.containing(in(p.server, "harbour", 121, 51, 55)))));
        look("mo_low", 300, 6500, "harbour", v(60, 55, 60), v(30, 40, 36), p -> Sched.in(80, () -> {
            BlockPos a = WorldSystem.find(p.server, M + ":sea_a"), b = WorldSystem.find(p.server, M + ":sea_b");
            BlockPos lo = new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ())), hi = new BlockPos(Math.max(a.getX(), b.getX()), a.getY(), Math.max(a.getZ(), b.getZ()));
            for (int e = Facts.number(p.server, M + ":sea"); e < BorrowedMoonExtra.EBB; e++) while (!BorrowedMoonExtra.move(p.serverLevel(), lo, hi, e, true)) {}
            Facts.set(p.server, M + ":sea", String.valueOf(BorrowedMoonExtra.EBB));
        }));
        look("mo_fathom", 260, 1000, "harbour", v(70, 62, 40), v(88, 56, 74), p -> Sched.in(100, () -> MobSystem.spawn(p.serverLevel(), M + ":fathom", BlockPos.containing(in(p.server, "harbour", 88, 53, 74)))));
        look("mo_yard", 240, 4000, "cutting_yard", v(88, 30, 150), v(88, 50, 60), no);
        look("mo_house", 150, 4000, "cutting_yard", v(88, 21, 100, 1), v(88, 24, 60), p -> Sched.in(100, () -> touch(p, "copier", p.blockPosition())));
        look("mo_tear", 330, 4000, "cutting_yard", v(88, 21, 129, 1), v(88, 10, 100), p -> Sched.in(60, () -> touch(p, "tear", p.blockPosition())));
    }

    /** The harness counts ticks, a fight takes as long as it takes. */
    private static void hold() {
        for (var e : FabricLoader.getInstance().getEntrypoints("client", ClientModInitializer.class)) try {
            if (!e.getClass().getSimpleName().equals("Harness")) continue;
            var f = e.getClass().getDeclaredField("wait");
            f.setAccessible(true);
            f.setInt(e, 10);
        } catch (ReflectiveOperationException x) {
            throw new IllegalStateException(x);
        }
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> run) {
        mc.options.hideGui = true;
        MinecraftServer s = mc.getSingleplayerServer();
        s.execute(() -> run.accept(s.getPlayerList().getPlayers().getFirst()));
    }

    private static void view(String name, String site, double x, double y, double z, double tx, double ty, double tz, String fact) {
        Scenes.add(name, mc -> server(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            WorldSystem.Site s = WorldSystem.site(p.server, site);
            Vec3 c = Vec3.atBottomCenterOf(s.center()), from = c.add(x, y, z);
            face(p, Worldkeepers.level(p.server, s.ns()), from, c.add(tx, ty, tz));
            if (!fact.isEmpty()) Facts.set(p.server, s.ns() + ":" + fact.split("=")[0], fact.split("=")[1]);
        }), fact.isEmpty() ? 140 : 200);
    }

    private static void face(ServerPlayer p, ServerLevel l, Vec3 at, Vec3 to) {
        Vec3 d = to.subtract(at.add(0, 1.6, 0));
        p.teleportTo(l, at.x, at.y, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** Puts the player on a free spot at this distance from the boss, looking at it. */
    private static void beside(ServerPlayer p, double d) {
        d += mob.getBbWidth() / 2;
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI / 6 + 1;
            Vec3 at = new Vec3(mob.getX() + Math.sin(a) * d, mob.getY() + i / 12, mob.getZ() + Math.cos(a) * d);
            if (!p.serverLevel().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at))) continue;
            face(p, p.serverLevel(), at, mob.getBoundingBox().getCenter());
            return;
        }
        face(p, p.serverLevel(), mob.position(), mob.position().add(1, 0, 0));
    }

    // --- the rules, played as a player would -------------------------------------------------------------------------

    /** Runs when ready, or at the latest after this many ticks. */
    private record Step(int most, Predicate<ServerPlayer> ready, Consumer<ServerPlayer> run) {}

    private static final Deque<Step> steps = new ArrayDeque<>();
    private static final Set<String> signals = new HashSet<>();
    private static boolean playing, calm;
    private static int pause, ring, began, hop, blows, stuck;
    private static double base, top, best;
    private static BlockPos spot, five, light, exact, post;
    private static WkMob other;
    private static String greeting = "", welcome = "";

    private static void then(int wait, Consumer<ServerPlayer> run) {
        steps.addLast(new Step(wait, null, run));
    }

    private static void when(int most, Predicate<ServerPlayer> ready, Consumer<ServerPlayer> run) {
        steps.addLast(new Step(most, ready, run));
    }

    private static void ok(String what, boolean good, Object more) {
        System.out.println("QA " + what + (good ? " PASS " : " FAIL ") + more);
    }

    private static void play(ServerPlayer p) {
        top = Math.max(top, p.getY() - base);
        // Whoever only stands about to watch the tide would be eaten. Fights have their own scene.
        if (calm && p.tickCount % 5 == 0) p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(28), m -> m.kind().equals("mob") && m != other).forEach(WkMob::discard);
        Step s = steps.peek();
        if (s == null) {
            playing = false;
            p.server.tickRateManager().setTickRate(20);
            return;
        }
        if (++pause < s.most && (s.ready == null || !s.ready.test(p))) return;
        steps.poll();
        pause = 0;
        try {
            s.run.accept(p);
        } catch (RuntimeException x) {
            System.out.println("QA borrowed or seventh step broke: " + x + " at " + Arrays.stream(x.getStackTrace()).filter(e -> e.getClassName().contains("worldkeepers")).limit(3).toList());
        }
    }

    private static ItemStack item(String what) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(what)));
    }

    private static void rate(ServerPlayer p, float r) {
        p.server.tickRateManager().setTickRate(r);
    }

    private static void mortal(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        p.setHealth(20);
        p.getFoodData().setFoodLevel(20);
    }

    private static int weight(ServerPlayer p) {
        var m = p.getAttribute(Attributes.GRAVITY).getModifier(ResourceLocation.fromNamespaceAndPath(M, "weight"));
        double[] g = {-.8, -.72, -.5, -.45, -.35, 0, .2};
        for (int i = 0; m != null && i < g.length; i++) if (Math.abs(g[i] - m.amount()) < .001) return i;
        return -1;
    }

    private static void weighs(String what, int want) {
        then(8, p -> ok("borrowed " + what, weight(p) == want, "weighs " + weight(p) + ", wanted " + want + ", health " + p.getHealth()));
    }

    private static BlockPos nearest(ServerPlayer p, BlockPos c, String what, int r, int h) {
        var b = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(what));
        return BlockPos.betweenClosedStream(c.offset(-r, -h, -r), c.offset(r, h, r)).filter(x -> p.serverLevel().getBlockState(x).is(b)).map(BlockPos::immutable).min(Comparator.comparingDouble(x -> x.distSqr(c))).orElse(null);
    }

    private static void stand(ServerPlayer p, BlockPos by) {
        ServerLevel l = p.serverLevel();
        for (int r = 1; r <= 3; r++) for (BlockPos b : BlockPos.betweenClosed(by.offset(-r, -1, -r), by.offset(r, 1, r))) {
            if (b.equals(by) || l.getBlockState(b.below()).getCollisionShape(l, b.below()).isEmpty()) continue;
            Vec3 at = Vec3.atBottomCenterOf(b);
            if (!l.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at))) continue;
            face(p, l, at, Vec3.atCenterOf(by));
            return;
        }
        face(p, l, Vec3.atBottomCenterOf(by.above()), Vec3.atCenterOf(by));
    }

    private static void on(ServerPlayer p, BlockPos plate) {
        face(p, p.serverLevel(), Vec3.atBottomCenterOf(plate.above()), Vec3.atCenterOf(plate).add(3, 0, 0));
    }

    private static void use(ServerPlayer p, BlockPos pos, boolean sneak) {
        p.setShiftKeyDown(sneak);
        if (pos == null) p.gameMode.useItem(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        else p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        p.setShiftKeyDown(false);
    }

    private static void jump(String what, double least, double most) {
        then(1, p -> {
            base = p.getY();
            top = 0;
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                mc.setScreen(null);
                mc.options.keyJump.setDown(true);
            });
        });
        then(6, p -> Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.keyJump.setDown(false)));
        when(500, p -> pause > 20 && p.onGround(), p -> ok("borrowed " + what, top >= least && top <= most && p.getHealth() >= 20, String.format("rose %.1f, health %.0f, back on the ground after %d ticks", top, p.getHealth(), pause)));
    }

    private static void snap(String name) {
        then(4, p -> {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> Screenshot.grab(new File(System.getProperty("harness.out", ".")), name + ".png", mc.getMainRenderTarget(), c -> {}));
        });
    }

    /** Moves the clock forward to this point of the next tide table. */
    private static void clock(ServerPlayer p, int at) {
        var d = p.server.getWorldData().overworldData();
        long next = d.getGameTime() - d.getGameTime() % 12000 + at;
        d.setGameTime(next <= d.getGameTime() ? next + 12000 : next);
    }

    private static void look(ServerPlayer p, Vec3 way) {
        float yaw = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG), pitch = (float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
        p.setYRot(yaw);
        p.setXRot(pitch);
        Minecraft.getInstance().execute(() -> {
            var me = Minecraft.getInstance().player;
            me.setYRot(yaw);
            me.setXRot(pitch);
        });
    }

    private static boolean steer(ServerPlayer p) {
        BlockPos next = WorldSystem.find(p.server, M + ":ring_" + (ring + 1));
        if (next == null || !p.isPassenger()) return true;
        Vec3 d = Vec3.atCenterOf(next).subtract(p.position());
        if (d.length() < 4.5) {
            ring++;
            stuck = 0;
            best = 1e9;
            return ring == 8;
        }
        if (d.length() < best - .3) {
            best = d.length();
            stuck = 0;
        } else if (++stuck > 100) {
            best = 1e9;
            stuck = 0;
        } else if (stuck > 40) {
            look(p, new Vec3(-d.x * .3, d.length(), -d.z * .3));
            return false;
        }
        look(p, d.multiply(1, .5 / .34, 1));
        return false;
    }

    private static BlockPos scales(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        var plate = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(M + ":scale_five"));
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) {
            LevelChunk c = l.getChunkSource().getChunkNow(p.chunkPosition().x + x, p.chunkPosition().z + z);
            for (int i = 0; c != null && i < c.getSectionsCount(); i++) {
                var part = c.getSection(i);
                if (part.hasOnlyAir() || !part.maybeHas(b -> b.is(plate))) continue;
                for (int k = 0; k < 4096; k++) {
                    if (!part.getBlockState(k & 15, k >> 8, k >> 4 & 15).is(plate)) continue;
                    BlockPos at = new BlockPos(c.getPos().getMinBlockX() + (k & 15), l.getSectionYFromSectionIndex(i) * 16 + (k >> 8), c.getPos().getMinBlockZ() + (k >> 4 & 15));
                    if (WorldSystem.siteAt(l, at, 4) == null) return at;
                }
            }
        }
        return null;
    }

    private static long doors(ServerPlayer p, BlockPos at) {
        return BlockPos.betweenClosedStream(at.offset(-7, -1, -7), at.offset(7, 3, 7)).map(b -> p.serverLevel().getBlockState(b)).filter(b -> b.is(Blocks.IRON_DOOR) && b.getValue(DoorBlock.OPEN)).count();
    }

    private static void playMoon() {
        then(1, p -> {
            clock(p, 3000);
            mortal(p);
            WorldSystem.warp(p, M);
        });
        when(900, p -> Worldkeepers.ns(p.level()).equals(M), p -> rate(p, 50));
        then(120, p -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, item(M + ":plumb"));
            spot = nearest(p, p.blockPosition(), M + ":anchor_post", 40, 9);
            stand(p, spot);
        });
        weighs("starts at three", 3);
        for (int i = 0; i < 3; i++) then(5, p -> use(p, spot, true));
        weighs("plumb gives three stones to a post", 0);
        snap("play_plumb_light");
        jump("jump at no weight at all", 2, 40);
        then(5, p -> stand(p, spot));
        for (int i = 0; i < 3; i++) then(5, p -> use(p, spot, false));
        weighs("plumb takes them back", 3);
        then(5, p -> other = MobSystem.spawn(p.serverLevel(), M + ":pocket_hare", p.blockPosition().offset(2, 0, 0)));
        for (int i = 0; i < 3; i++) then(6, p -> {
            other.moveTo(p.getX() + 2, p.getY(), p.getZ());
            face(p, p.serverLevel(), p.position(), other.getBoundingBox().getCenter());
            use(p, null, false);
        });
        weighs("plumb takes a creature's stones", 6);
        snap("play_plumb_heavy");
        jump("still hops a block at six stones", 1, 3);
        then(100, p -> ok("borrowed creature gets its stones back", weight(p) == 3, "weighs " + weight(p)));
        then(5, p -> stand(p, spot));
        for (int i = 0; i < 2; i++) then(5, p -> use(p, spot, true));
        then(5, p -> {
            face(p, p.serverLevel(), p.position(), p.position().add(.01, 60, 0));
            use(p, null, true);
        });
        weighs("sneaking in the open calls all stones home", 3);
        then(1, p -> p.setItemInHand(InteractionHand.MAIN_HAND, item(M + ":weighted_boots")));
        then(5, p -> use(p, null, false));
        weighs("boots on", 5);
        then(5, p -> use(p, null, false));
        weighs("boots off", 3);
        // one tide in and out, on the jetty
        then(5, p -> {
            BlockPos at = WorldSystem.find(p.server, M + ":regatta");
            face(p, p.serverLevel(), Vec3.atBottomCenterOf(at), Vec3.atCenterOf(at).add(6, 0, 0));
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        then(160, p -> {
            mortal(p);
            spot = p.blockPosition();
            calm = true;
            clock(p, 12000 - 1210);
            rate(p, 100);
        });
        then(1150, p -> ok("borrowed before high tide", weight(p) == 3, "weighs " + weight(p)));
        then(80, p -> ok("borrowed high tide", weight(p) == 1, "weighs " + weight(p) + ", moved " + p.blockPosition().distManhattan(spot)));
        jump("jump at high tide", 2, 30);
        then(1, p -> clock(p, 2395));
        weighs("high tide is over", 3);
        then(1, p -> clock(p, 6000 - 1210));
        then(1240, p -> ok("borrowed low tide", weight(p) == 4, "weighs " + weight(p) + ", moved " + p.blockPosition().distManhattan(spot)));
        then(2420, p -> ok("borrowed low tide is over", weight(p) == 3 && p.getHealth() >= 20, "weighs " + weight(p) + ", health " + p.getHealth()));
    }

    /** One crate ride from the jetty through all rings, letting go high up, and the nearest house of scales. */
    private static void playRide() {
        then(1, p -> {
            mortal(p);
            WorldSystem.warp(p, M);
            calm = true;
        });
        when(900, p -> Worldkeepers.ns(p.level()).equals(M), p -> {});
        then(60, p -> {
            BlockPos at = WorldSystem.find(p.server, M + ":regatta");
            face(p, p.serverLevel(), Vec3.atBottomCenterOf(at), Vec3.atCenterOf(at).add(6, 0, 0));
        });
        then(120, p -> clock(p, 2300));
        then(80, p -> ok("borrowed late in the high tide", weight(p) == 1, "weighs " + weight(p)));
        jump("caught in the air when the tide ends", 1, 30);
        then(5, p -> {
            clock(p, 3000);
            rate(p, 40);
            stand(p, spot = nearest(p, WorldSystem.find(p.server, M + ":regatta"), M + ":drift_crate", 24, 8));
        });
        then(40, p -> {
            use(p, spot, false);
            ring = stuck = 0;
            best = 1e9;
            began = p.server.getTickCount();
        });
        then(10, p -> ok("borrowed crate takes a rider", p.isPassenger(), p.getVehicle()));
        snap("play_ride");
        when(1900, QaMoon::steer, p -> ok("borrowed crate ride", signals.contains(M + ":regatta"), ring + " of 8 rings in " + (p.server.getTickCount() - began) + " ticks, at " + p.blockPosition() + ", next " + WorldSystem.find(p.server, M + ":ring_" + (ring + 1))));
        when(110, p -> {
            look(p, new Vec3(.01, 1, 0));
            return !p.isPassenger();
        }, p -> {
            base = p.getY();
            p.stopRiding();
        });
        when(900, p -> pause > 10 && (p.onGround() || p.isInWater()), p -> ok("borrowed letting go of a crate high up", p.getHealth() >= 20, String.format("fell %.0f in %d ticks, health %.0f", base - p.getY(), pause, p.getHealth())));
        // the nearest house of scales
        then(1, p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            rate(p, 60);
            hop = 0;
        });
        for (int i = 0; i < 14; i++) then(100, p -> {
            if (five != null || (five = scales(p)) != null) return;
            double a = hop++ * Math.PI / 7;
            face(p, p.serverLevel(), new Vec3(Math.sin(a) * 330, 150, Math.cos(a) * 330), Vec3.ZERO);
        });
        then(5, p -> {
            face(p, p.serverLevel(), Vec3.atBottomCenterOf(five.above(12)), Vec3.atCenterOf(five));
        });
        then(80, p -> {
            mortal(p);
            light = nearest(p, five, M + ":scale_light", 14, 4);
            exact = nearest(p, five, M + ":scale_true", 26, 6);
            p.setItemInHand(InteractionHand.MAIN_HAND, item(M + ":plumb"));
            stand(p, spot = nearest(p, five, M + ":brass_weight", 12, 3));
        });
        for (int i = 0; i < 2; i++) then(8, p -> use(p, spot, false));
        weighs("house of scales: two stones off the brass weight", 5);
        then(2, p -> {
            signals.clear();
            on(p, five);
        });
        snap("play_scales");
        then(60, p -> {
            ok("borrowed house of scales: heavy plate", signals.contains(M + ":balanced"), doors(p, five) + " door halves open");
            stand(p, post = nearest(p, light, M + ":anchor_post", 12, 3));
        });
        for (int i = 0; i < 4; i++) then(8, p -> use(p, post, true));
        weighs("house of scales: four stones into the post", 1);
        then(2, p -> {
            signals.clear();
            on(p, light);
        });
        then(60, p -> {
            ok("borrowed house of scales: light plate", signals.contains(M + ":balanced"), doors(p, light) + " door halves open");
            stand(p, post);
        });
        for (int i = 0; i < 2; i++) then(8, p -> use(p, post, false));
        then(8, p -> {
            signals.clear();
            on(p, exact);
        });
        then(60, p -> ok("borrowed house of scales: solved", signals.contains(M + ":balanced") && p.getInventory().countItem(item(M + ":true_weight").getItem()) > 0, "weighs " + weight(p) + ", true weights " + p.getInventory().countItem(item(M + ":true_weight").getItem())));
    }

    /** What whoever stands at the gate of people n says first. */
    private static String greet(ServerPlayer p, int n) {
        for (JsonObject o : Content.objects(Content.file(S), "npcs")) {
            String all = Content.list(o, "talk").toString();
            if (!all.contains("standing_" + n + "\":\"war") || !all.contains("standing_" + n + "\":\"sworn")) continue;
            String said = Content.str(Talks.open(p, Content.str(o, "id", ""), -1), "text", "");
            Talks.close(p);
            return Content.str(o, "id", "").substring(S.length() + 1) + ": " + said.substring(0, Math.min(60, said.length()));
        }
        return "";
    }

    private static String fact(ServerPlayer p, String key) {
        return Facts.get(p.server, S + ":" + key);
    }

    /** Goes through a talk to its end. Each time takes the answer that does what is wanted, else the first. */
    private static int talk(ServerPlayer p, String npc, int entity, String wish) {
        JsonObject who = Content.get("npcs", npc), page = Talks.open(p, npc, entity);
        int pages = 0;
        for (; page != null && pages < 40; pages++) {
            String text = Content.str(page, "text", "");
            JsonArray ask = Content.list(page, "ask");
            if (ask.isEmpty()) break;
            int pick = 0;
            for (JsonObject n : Content.objects(who, "talk")) {
                List<String> lines = new ArrayList<>();
                Content.list(n, "text").forEach(x -> lines.add(x.getAsString()));
                if (!String.join(" ", lines).equals(text)) continue;
                for (JsonObject o : Content.objects(n, "ask")) if (Content.list(o, "do").toString().contains(wish))
                    for (int i = 0; i < ask.size(); i++) if (Content.str(ask.get(i).getAsJsonObject(), "text", "").equals(Content.str(o, "text", "-"))) pick = i;
            }
            page = Talks.answer(p, pick);
        }
        Talks.close(p);
        return pages;
    }

    private static List<WkMob> all(ServerPlayer p, String what, double r) {
        return p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(r), m -> m.contentId().equals(S + ":" + what));
    }

    private static boolean strikes(ServerPlayer p) {
        if (other.state() == WkMob.State.SIT || !other.isAlive()) return true;
        if (pause % 10 == 0) {
            blows++;
            other.invulnerableTime = 0;
            other.hurt(p.damageSources().playerAttack(p), (float) Balance.weapon(Balance.tier(2)));
        }
        return false;
    }

    private static void playYard() {
        then(1, p -> {
            calm = false;
            mortal(p);
            WorldSystem.warp(p, S);
        });
        when(900, p -> Worldkeepers.ns(p.level()).equals(S), p -> rate(p, 50));
        then(140, p -> {
            greeting = greet(p, 1);
            Hooks.signal(p, S + ":heard_1");
        });
        then(40, p -> {
            welcome = greet(p, 1);
            ok("seventh standing goes up", fact(p, "standing_1").equals("welcome") && !welcome.equals(greeting), "[" + greeting + "] -> [" + welcome + "]");
        });
        when(900, p -> nearest(p, WorldSystem.find(p.server, S + ":table"), S + ":seat_1_welcome", 14, 4) != null, p -> {
            ok("seventh chair turns to the table", nearest(p, WorldSystem.find(p.server, S + ":table"), S + ":seat_1_welcome", 14, 4) != null, "after " + (40 + pause) + " ticks");
            blows = 0;
            other = MobSystem.spawn(p.serverLevel(), S + ":soldier_1", p.blockPosition().offset(2, 0, -3));
        });
        when(600, QaMoon::strikes, p -> {});
        then(4, p -> {
            boolean hat = !p.serverLevel().getEntitiesOfClass(ItemEntity.class, other.getBoundingBox().inflate(6), e -> e.getItem().is(item(S + ":hat_1").getItem())).isEmpty();
            float was = other.getHealth();
            other.invulnerableTime = 0;
            other.hurt(p.damageSources().playerAttack(p), 28);
            ok("seventh surrender", other.isAlive() && other.state() == WkMob.State.SIT && hat && other.getHealth() == was, "after " + blows + " blows, hat on the ground " + hat + ", sits " + other.state() + ", safe while sitting " + (other.getHealth() == was));
            ok("seventh standing goes down", fact(p, "standing_1").equals("stranger") && greet(p, 1).equals(greeting), fact(p, "standing_1") + " [" + greet(p, 1) + "]");
        });
        snap("play_surrender");
        then(230, p -> ok("seventh soldier leaves you alone afterwards", !other.isAlive() || other.getTarget() == null, "state " + other.state() + ", alive " + other.isAlive() + ", target " + other.getTarget() + ", health " + other.getHealth()));
        then(5, p -> Hooks.signal(p, S + ":muster_1"));
        then(40, p -> {
            String war = greet(p, 1);
            List<WkMob> nine = all(p, "sitter", 24);
            nine.forEach(m -> UseEntityCallback.EVENT.invoker().interact(p, p.serverLevel(), InteractionHand.MAIN_HAND, m, null));
            ok("seventh war is declared", fact(p, "standing_1").equals("war") && !war.equals(greeting), nine.size() + " sit in the way [" + war + "]");
        });
        then(40, p -> {
            ok("seventh wheel after the war", fact(p, "wheel_1").equals("taken"), fact(p, "wheel_1"));
            ItemStack hats = item(S + ":hat_1");
            hats.setCount(5);
            p.getInventory().add(hats);
            for (JsonObject o : Content.objects(Content.file(S), "npcs")) if (Content.list(o, "talk").toString().contains("peace_1")) talk(p, Content.str(o, "id", ""), -1, "peace_1");
        });
        then(10, p -> {
            ok("seventh peace for five hats", fact(p, "standing_1").equals("welcome") && greet(p, 1).equals(welcome), fact(p, "standing_1"));
            for (int n = 1; n <= 6; n++) Hooks.signal(p, S + ":heard_" + n);
            Facts.set(p.server, S + ":argument", "settled");
            Facts.set(p.server, S + ":hask", "settled");
            talk(p, S + ":tib", -1, "start:");
            BlockPos table = WorldSystem.find(p.server, S + ":table");
            face(p, p.serverLevel(), Vec3.atBottomCenterOf(table), Vec3.atCenterOf(table).add(0, 0, -6));
        });
        for (boolean good : new boolean[]{false, true}) {
            then(60, p -> {
                other = MobSystem.find(p.serverLevel(), S + ":tib");
                int pages = talk(p, S + ":tib", other.getId(), "sit_call");
                ok("seventh Tib rings for the Sitting", fact(p, "sitting").equals("called"), pages + " pages, " + fact(p, "sitting") + ", Tib is " + Math.round(other.distanceTo(p)) + " blocks away");
            });
            then(400, p -> {
                StringBuilder far = new StringBuilder();
                int seated = 0;
                for (JsonObject c : Content.objects(Content.file(S), "changes")) for (JsonObject o : Content.objects(c, "ops")) {
                    String to = Content.str(o, "to", "");
                    if (!to.contains(":seat_") || !Content.str(o, "op", "").equals("move")) continue;
                    WkMob m = MobSystem.find(p.serverLevel(), Content.str(o, "npc", ""));
                    BlockPos seat = WorldSystem.find(p.server, to.replace("point:", ""));
                    if (m != null && seat != null && seat.closerToCenterThan(m.position(), 3.5)) seated++;
                    else far.append(' ').append(Content.str(o, "npc", ""));
                }
                ok("seventh all six come to the table", seated == 6, seated + " seated, missing:" + far);
                Talks.open(p, S + ":tib", other.getId());
                Talks.answer(p, 0);
            });
            snap("play_sitting_" + (good ? "won" : "lost"));
            then(20, p -> {
                Talks.close(p);
                int pages = talk(p, S + ":tib", other.getId(), good ? ":chair" : ":hat");
                String is = fact(p, "sitting");
                ok("seventh argument " + (good ? "won" : "lost, and Tib will ring again"), pages > 5 && is.equals(good ? "done" : Facts.UNKNOWN), pages + " pages, sitting " + is + ", wheels " + fact(p, "wheels"));
            });
        }
        then(40, p -> {
            StringBuilder all = new StringBuilder();
            for (int n = 1; n <= 6; n++) all.append(fact(p, "standing_" + n)).append(' ');
            ok("seventh after the Sitting", fact(p, "wheels").equals("6") && !all.toString().contains("stranger"), all);
        });
    }

    private static void tick(MinecraftServer server) {
        if (playing) {
            play(server.getPlayerList().getPlayers().getFirst());
            return;
        }
        if (id == null && queue.isEmpty()) return;
        ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
        if (id == null) {
            id = queue.poll();
            mob = null;
            t = hits = landed = hurts = blind = moved = shot = 0;
            sum = most = 0;
            tells.clear();
            states.clear();
            phases.clear();
            WorldSystem.Site s = WorldSystem.site(server, BOSSES.get(id));
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            Vec3 c = Vec3.atBottomCenterOf(s.center());
            face(p, Worldkeepers.level(server, s.ns()), c.add(0, 14, 0), c);
            return;
        }
        t++;
        if (mob == null) {
            WkMob m = t > 60 ? MobSystem.find(p.serverLevel(), id) : null;
            if (m == null && t < 400) return;
            if (m == null) System.out.println("QA " + id + " NOT PLACED at its site");
            p.setGameMode(GameType.SURVIVAL);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            p.setHealth(1000);
            if (m != null) {
                mob = m;
                beside(p, 3);
            }
            MobSystem.wake(p, id);
            mob = MobSystem.find(p.serverLevel(), id);
            if (mob == null) end(p, "CANNOT WAKE");
            t = 0;
            return;
        }
        float lost = 1000 - p.getHealth();
        if (p.isDeadOrDying()) {
            end(p, "PLAYER DIED");
            return;
        }
        String tell = mob.windup();
        if (tell != null && !tell.isEmpty()) {
            tells.add(tell);
            lastTell = t;
        }
        if (lost > .01f) {
            hurts++;
            sum += lost;
            most = Math.max(most, lost);
            if (t - lastTell > 60) blind++;
            p.setHealth(1000);
        }
        phases.add(mob.phase());
        states.add(mob.state().name());
        p.getFoodData().setFoodLevel(20);
        if (Keeper.of(p).sub("bosses").getInt(id) > 0) {
            end(p, "WON");
            return;
        }
        if (t > 3200) {
            end(p, "NO END, health " + Math.round(100 * mob.getHealth() / mob.getMaxHealth()) + "%");
            return;
        }
        boolean big = mob.kind().equals("boss");
        if (big && shot == 0 && t > 200 && !tell.isEmpty()) {
            shot = t;
            beside(p, 9);
        }
        if (shot > 0 && t <= shot + 14) {
            if (t == shot + 14) {
                String name = "fight_" + id.substring(id.indexOf(':') + 1) + ".png";
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> Screenshot.grab(new File(System.getProperty("harness.out", ".")), name, mc.getMainRenderTarget(), c -> {}));
            }
            return;
        }
        if (mob.isRemoved() || t % 5 != 0) return;
        if (p.distanceTo(mob) > 5 + mob.getBbWidth() / 2) {
            moved++;
            beside(p, 2.5);
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(hits / 8 % 2 == 0 ? Items.IRON_SWORD : Items.IRON_AXE));
        float before = mob.getHealth();
        mob.invulnerableTime = 0;
        mob.hurt(p.damageSources().playerAttack(p), (float) Balance.weapon(Balance.tier(2)));
        hits++;
        if (mob.getHealth() < before) landed++;
    }

    private static void end(ServerPlayer p, String how) {
        System.out.println(String.format("QA %s %s: hits %d landed %d ticks %d phases %s | hurt %dx avg %.1f max %.1f blind %d | moved %d | %s | %s", id, how, hits, landed, t, phases, hurts, hurts == 0 ? 0 : sum / hurts, most, blind, moved, tells, states));
        id = null;
        if (!queue.isEmpty()) return;
        p.server.tickRateManager().setTickRate(20);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        p.setHealth(20);
    }
}
