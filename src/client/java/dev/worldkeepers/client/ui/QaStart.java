package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.world.Gate;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.File;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Plays the first hour, the museum, the workshop and both Blank Nights with a bot and logs it: {@code ./check shots qa_start real}, qa_start2. */
public final class QaStart {
    private interface Step {
        boolean tick(ServerPlayer p, int t);
    }

    private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
    private static int time;
    private static boolean ready;

    static {
        init();
    }

    private QaStart() {}

    public static void init() {
        if (ready) return;
        ready = true;
        Scenes.add("qa_start", mc -> firstHour(), 200000);
        Scenes.add("qa_start2", mc -> therest(), 200000);
        Scenes.add("qa_work", mc -> work(), 200000);
        Scenes.add("qa_gates", mc -> gates(), 200000);
        Scenes.add("qa_bays", mc -> bays(), 200000);
        Scenes.add("qa_still", mc -> {
            add(once(p -> List.of("museum", "workshop").forEach(w -> Facts.set(p.server, w + ":gate", "open"))));
            go("workshop");
            still("workshop:nearly", "workshop:yard_gate", 1, .6, .28);
            go("museum");
            still("museum:attendant", "museum:closed_mid", 1, .6, .28);
        }, 200000);
        Scenes.add("qa_halls", mc -> halls(), 200000);
        Scenes.add("qa_road", mc -> roads(), 200000);
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (STEPS.isEmpty() || s.getPlayerList().getPlayers().isEmpty()) return;
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            boolean done = true;
            try {
                done = STEPS.peek().tick(p, time++);
            } catch (Throwable e) {
                log("ERROR " + e + " " + Arrays.stream(e.getStackTrace()).limit(4).toList());
            }
            if (!done && time < 9000) return;
            if (!done) log("GAVE UP on a step");
            STEPS.poll();
            time = 0;
            if (STEPS.isEmpty()) {
                log("DONE");
                Minecraft.getInstance().execute(Minecraft.getInstance()::stop);
            }
        });
    }

    // --- the two plays ----------------------------------------------------------------------------------------------
    private static void firstHour() {
        add(once(p -> {
            p.setGameMode(GameType.SURVIVAL);
            ServerLevel l = p.serverLevel();
            Vec3 stone = at(p, "firstmark:first_stone");
            log("spawn " + p.blockPosition() + " yaw " + Math.round(p.getYRot()) + " on " + id(l, p.blockPosition().below()) + " sky " + l.canSeeSky(p.blockPosition()) + " to first stone " + (stone == null ? "?" : Math.round(stone.distanceTo(p.position()))) + " quest " + quest(p, "firstmark:second_map"));
        }));
        add(shot("a01_spawn", 90));
        add(once(p -> {
            log("after 5 s: quest " + quest(p, "firstmark:second_map"));
            reach(p, "city", p.blockPosition(), WorldSystem.site(p.server, "firstmark:city").box(), "bram", "marta", "tolly", "joan", "nettie", "wilf", "first_stone", "targets", "smithy", "bell", "gate_marker", "outside_marker", "outside_west", "outside_reed", "well_bottom");
            people(p, "firstmark");
        }));
        talk("firstmark:bram", "a02_bram");
        talk("firstmark:marta", null);
        add(view("a03_targets", p -> beside(p, "firstmark:targets"), true));
        add(once(p -> {
            List<BlockPos> targets = blocks(p, at(p, "firstmark:targets"), 16, "firstmark:target_");
            targets.forEach(b -> AttackBlockCallback.EVENT.invoker().interact(p, p.serverLevel(), InteractionHand.MAIN_HAND, b, Direction.UP));
            log("targets " + targets.size() + ", quest " + quest(p, "firstmark:second_map") + ", has " + bag(p));
        }));
        add((p, t) -> {
            if (t == 0) {
                List<BlockPos> book = blocks(p, at(p, "firstmark:smithy"), 20, "firstmark:order_book");
                log("order book " + book);
                if (book.isEmpty()) return true;
                stand(p, Vec3.atCenterOf(book.getFirst()), 3);
                use(p, book.getFirst());
            }
            if (t == 40) {
                log("class screen: " + screen() + ", quest " + quest(p, "firstmark:second_map"));
                snap("a04_class");
            }
            if (t == 46) Minecraft.getInstance().execute(() -> log("took a class: " + QaStory.becomes()));
            if (t == 60) close();
            return t > 64;
        });
        talk("firstmark:tolly", null);
        add(once(p -> log("before the road: " + quest(p, "firstmark:second_map") + ", has " + bag(p))));
        add(view("a05_road", p -> new Vec3[]{at(p, "firstmark:outside_marker").add(0, 26, 0), at(p, "firstmark:outside_marker").lerp(at(p, "firstmark:survey_marker"), .16)}, false));
        add(once(p -> {
            BlockPos a = WorldSystem.find(p.server, "firstmark:outside_marker"), b = WorldSystem.find(p.server, "firstmark:survey_marker"), c = WorldSystem.find(p.server, "firstmark:turnaround_in");
            for (BlockPos[] way : new BlockPos[][]{{a, b}, {b, c}}) {
                BoundingBox box = BoundingBox.fromCorners(way[0], way[1]).inflatedBy(60);
                reach(p, "road", way[0], box, way[1] == b ? "survey_marker" : "turnaround_in");
            }
        }));
        add(view("a06_marker", p -> eye(p, "firstmark:survey_marker"), false));
        add((p, t) -> {
            if (t == 0) {
                p.setGameMode(GameType.SURVIVAL);
                stand(p, at(p, "firstmark:marker"), 4);
            }
            // Walks a spiral over the pale ring, as somebody looking for a peg would.
            if (t >= 60 && t < 160) {
                Vec3 m = at(p, "firstmark:marker").add(Math.cos(t * .35) * (t - 60) / 16, .1, Math.sin(t * .35) * (t - 60) / 16);
                p.teleportTo(p.serverLevel(), m.x, m.y, m.z, 0, 40);
            }
            if (t < 170) return false;
            if (!bag(p).contains("survey_peg")) {
                blocks(p, at(p, "firstmark:survey_marker"), 18, "").stream().filter(b -> p.serverLevel().getBlockEntity(b) != null).limit(6).forEach(b -> {
                    log("block with content " + id(p.serverLevel(), b) + " " + b);
                    p.teleportTo(p.serverLevel(), b.getX() + .5, b.getY() + 1, b.getZ() + .5, 0, 0);
                    use(p, b);
                });
            }
            log("peg picked up: " + bag(p).contains("survey_peg") + ", " + quest(p, "firstmark:second_map"));
            if (!bag(p).contains("survey_peg")) Hooks.run(p, List.of("give:firstmark:survey_peg"));
            return true;
        });
        talk("firstmark:crane", null);
        fight("firstmark:lost_mile", "firstmark:turnaround_in", "a07_mile");
        add((p, t) -> {
            if (t == 0) p.setGameMode(GameType.SURVIVAL);
            if (t == 20) {
                List<BlockPos> end = blocks(p, at(p, "firstmark:road_end"), 6, "firstmark:road_end");
                log("road end " + end + ", " + quest(p, "firstmark:second_map"));
                if (!end.isEmpty()) {
                    stand(p, Vec3.atCenterOf(end.getFirst()), 3);
                    use(p, end.getFirst());
                }
            }
            if (t == 60) log("peg planted: " + quest(p, "firstmark:second_map"));
            return t > 60;
        });
        add(view("a08_porch", p -> eye(p, "firstmark:museum_porch"), false));
        gate("firstmark:museum_porch", "museum", "a09_museum");
        add(once(p -> {
            log("in the museum: " + p.blockPosition() + " on " + id(p.serverLevel(), p.blockPosition().below()) + ", " + quest(p, "firstmark:second_map") + ", " + quest(p, "museum:mind_the_rope"));
            reach(p, "rotunda", p.blockPosition(), WorldSystem.site(p.server, "museum:rotunda").box(), "cloakroom", "curator", "hall_bell_a", "hall_bell_b", "hall_gate", "bay_1", "bay_3", "bay_10", "reading_room", "small_room", "last_exhibit", "doormat");
            people(p, "museum");
        }));
        add(view("a10_rotunda", p -> new Vec3[]{at(p, "museum:hall_gate").add(0, 2, 0), at(p, "museum:curator").add(0, 6, 0)}, false));
        add(view("a12_way_out", p -> new Vec3[]{at(p, "museum:hall_gate").add(0, 2.5, 2), at(p, "museum:hall_gate").add(8, 1.5, 16)}, false));
        gate("museum:rotunda", "firstmark", null);
        add(once(p -> log("back home: " + p.blockPosition() + " on " + id(p.serverLevel(), p.blockPosition().below()) + ", " + quest(p, "firstmark:second_map"))));
        talk("firstmark:tolly", null);
        talk("firstmark:joan", "a11_vote");
        add(once(p -> log("at the end: " + quest(p, "firstmark:second_map"))));
    }

    /** Flies along the old road as a player would and looks for places on its middle line that were never painted. */
    private static void roads() {
        String[] stops = {"outside_marker", "old_waystation", "survey_marker", "turnaround", "museum_porch", "nethercote"};
        int[] sum = new int[2];
        for (int i = 1; i < stops.length; i++) for (int k = 0; k < 4; k++) {
            String a = "firstmark:" + stops[i - 1], b = "firstmark:" + stops[i];
            double part = k / 4.;
            String name = "r" + i + k;
            add(view(name, p -> {
                Vec3 at = at(p, a).lerp(at(p, b), part);
                p.serverLevel().getChunk(BlockPos.containing(at));
                return new Vec3[]{at.with(Direction.Axis.Y, 105), at(p, a).lerp(at(p, b), part + .1).with(Direction.Axis.Y, 66)};
            }, false));
            add(once(p -> gaps(p, sum)));
        }
        add(once(p -> log("road middle points painted " + sum[0] + ", not painted " + sum[1])));
    }

    @SuppressWarnings("unchecked")
    private static void gaps(ServerPlayer p, int[] sum) {
        ServerLevel l = p.serverLevel();
        Set<String> fine = Set.of("firstmark:road_cobble", "minecraft:gravel", "minecraft:coarse_dirt", "minecraft:dirt_path", "minecraft:spruce_planks");
        try {
            Class<?> roads = Class.forName("dev.worldkeepers.worlds.Firstmark$Roads");
            var index = roads.getDeclaredMethod("index", net.minecraft.server.MinecraftServer.class);
            index.setAccessible(true);
            Map<Long, List<double[]>> points = (Map<Long, List<double[]>>) index.invoke(null, p.server);
            int bad = 0, good = 0;
            StringBuilder where = new StringBuilder();
            var here = p.chunkPosition();
            for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) {
                var chunk = l.getChunkSource().getChunkNow(here.x + i, here.z + j);
                if (chunk == null) continue;
                for (double[] q : points.getOrDefault(chunk.getPos().toLong(), List.of())) {
                    BlockPos at = BlockPos.containing(q[0], 0, q[1]);
                    if (!new net.minecraft.world.level.ChunkPos(at).equals(chunk.getPos())) continue;
                    int top = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ());
                    if (WorldSystem.siteAt(l, at.atY(top), 2) != null) continue;
                    boolean ok = false;
                    for (int y = top; y > top - 40 && !ok; y--) ok = fine.contains(id(l, at.atY(y)));
                    if (ok) good++;
                    else if (bad++ < 3) where.append(at.atY(top).toShortString()).append(' ').append(id(l, at.atY(top))).append("; ");
                }
            }
            sum[0] += good;
            sum[1] += bad;
            log("road near " + p.blockPosition().toShortString() + ": " + good + " painted, " + bad + " not " + where);
        } catch (ReflectiveOperationException e) {
            log("ERROR " + e);
        }
    }

    private static void therest() {
        for (int n = 1; n <= 2; n++) {
            int night = n;
            add(once(p -> {
                Facts.set(p.server, "worldkeepers:act", String.valueOf(night + 1));
                Facts.set(p.server, "firstmark:museum_seen", "yes");
                Facts.set(p.server, night == 1 ? "buried_sun:resolution" : "sleeping_kingdom:resolution", "keep");
                Facts.set(p.server, "last_migration:resolution", "share");
                Hooks.run(p, List.of("start:firstmark:blank_night_" + night));
                arm(p);
                strong(p, night + 1);
            }));
            add(night(n));
        }
        add(once(p -> {
            Facts.set(p.server, "museum:gate", "open");
            strong(p, 0);
        }));
        fight("museum:attendant", "museum:closed_mid", "b03_attendant");
        add(once(p -> Facts.set(p.server, "workshop:gate", "open")));
        add(view("b04_door", p -> eye(p, "museum:unfinished_door"), false));
        gate("museum:unfinished_door", "workshop", "b05_workshop");
        add(once(p -> {
            log("in the workshop: " + p.blockPosition() + " on " + id(p.serverLevel(), p.blockPosition().below()) + ", " + quest(p, "workshop:one_short"));
            BoundingBox home = WorldSystem.site(p.server, "workshop:home").box();
            reach(p, "jetty", p.blockPosition(), home, "gap_0", "first_gap", "spare");
            reach(p, "house", WorldSystem.find(p.server, "workshop:spare"), home, "gap_2", "huff", "pump", "stove", "forge_mouth", "gate_ring", "nearly_bench", "later", "door", "garden", "small_jot", "last_but_one", "half_past");
            people(p, "workshop");
        }));
        for (String who : List.of("spare", "huff", "upstairs", "jot")) talk("workshop:" + who, null);
        add(view("b06_house", p -> new Vec3[]{at(p, "workshop:first_gap").add(0, 3, 0), at(p, "workshop:spare").add(0, 6, 0)}, false));
        add(once(p -> {
            for (String f : List.of("workshop:forge", "workshop:nearly")) Facts.set(p.server, f, f.endsWith("forge") ? "lit" : "beaten");
            for (String ns : List.of("buried_sun", "last_migration", "sleeping_kingdom")) Facts.set(p.server, ns + ":gate", "open");
        }));
        add(view("b07_forge", p -> beside(p, "workshop:forge_mouth"), false));
        add(view("b08_ring", p -> {
            Vec3 c = at(p, "workshop:gate_ring");
            return new Vec3[]{c.add(17, 11, 17), c.add(0, 3, 0)};
        }, false));
        add(once(p -> people(p, "workshop")));
        add(once(p -> Facts.set(p.server, "workshop:nearly", Facts.UNKNOWN)));
        fight("workshop:nearly", "workshop:yard_gate", "b09_nearly");
        add(view("b10_yard", p -> eye(p, "workshop:yard"), false));
        add(view("b11_isle", p -> eye(p, "workshop:isle_wet"), false));
    }

    // --- the home, the forge and the halls --------------------------------------------------------------------------
    private static final Map<String, BlockPos> PANES = new HashMap<>();
    private static final Map<String, int[]> BEFORE = new HashMap<>();
    private static List<BlockPos> gaps = List.of();

    private static void work() {
        add(once(p -> Facts.set(p.server, "workshop:gate", "open")));
        go("workshop");
        for (int i = 0; i < 3; i++) repair("workshop:gap_" + i, 3, "workshop:gap_plank", "minecraft:oak_planks", 4);
        talk("workshop:spare", null);
        repair("workshop:pump", 6, "workshop:gap_handle", "workshop:pump_handle", 1);
        repair("workshop:spare", 16, "workshop:gap_door", "workshop:stove_door", 1);
        add(view("a1_wet_before", p -> eye(p, "workshop:isle_wet"), false));
        add(once(p -> before(p, "workshop:isle_wet")));
        bridge("isle_wet", "heart_wet");
        repair("workshop:heart_wet", 4, "workshop:heart_wet", "firstmark:tollys_cutting", 1);
        add((p, t) -> t > 240);
        add(once(p -> after(p, "workshop:isle_wet")));
        add(view("a2_wet_after", p -> eye(p, "workshop:isle_wet"), false));
        talk("workshop:huff", null);
        bridge("yard", "yard_gate");
        add(once(QaStart::dress));
        fight("workshop:nearly", "workshop:yard_gate", null);
        talk("workshop:nearly_hand", "workshop:nearly_bench", null);
        add((p, t) -> {
            Vec3 at = at(p, "workshop:later");
            if (t == 0) p.teleportTo(p.serverLevel(), at.x, at.y, at.z, 0, 0);
            if (t == 60) {
                log("behind LATER: " + screen() + ", " + quest(p, "workshop:one_short"));
                dev.worldkeepers.story.Votes.pick(p, "share");
            }
            if (t == 90) {
                log("   voted: resolution " + Facts.get(p.server, "workshop:resolution") + ", " + quest(p, "workshop:one_short"));
                close();
            }
            return t > 95;
        });
        repair("workshop:forge_mouth", 8, "workshop:forge_cold", "workshop:heart_plate", 1);
        add((p, t) -> t > 80);
        add(once(p -> {
            log("forge " + Facts.get(p.server, "workshop:forge") + ", blocks " + blocks(p, at(p, "workshop:forge_mouth"), 8, "workshop:forge_").stream().map(b -> id(p.serverLevel(), b)).distinct().toList() + ", gates " + List.of("buried_sun", "last_migration", "sleeping_kingdom").stream().map(w -> w + "=" + Facts.get(p.server, w + ":gate")).toList() + ", " + quest(p, "workshop:one_short") + ", " + quest(p, "workshop:first_heat"));
            panes(p, "workshop:home");
        }));
        add(view("a3_forge", p -> beside(p, "workshop:forge_mouth"), false));
        smith();
        for (String w : List.of("buried_sun", "last_migration", "sleeping_kingdom")) through(w);
    }

    private static void halls() {
        add(once(p -> Facts.set(p.server, "museum:gate", "open")));
        go("museum");
        talk("museum:cloakroom", null);
        ropes();
        add(once(p -> reach(p, "behind the bells", WorldSystem.find(p.server, "museum:doormat"), WorldSystem.site(p.server, "museum:rotunda").box(), "curator", "bay_1", "bay_3", "bay_5", "bay_10", "reading_room", "small_room", "last_exhibit")));
        talk("museum:curator", null);
        exhibit("ferry", "museum:one", "b1_ferry");
        exhibit("oven", "museum:two", "b2_oven");
        add(once(p -> {
            for (String site : List.of("firstmark:city", "museum:rotunda", "workshop:home", "workshop:isle_cold")) before(p, site);
            Facts.set(p.server, "workshop:gate", "open");
            Facts.set(p.server, "buried_sun:resolution", "share");
            Facts.set(p.server, "sleeping_kingdom:resolution", "free");
        }));
        go("museum");
        add((p, t) -> t > 200);
        add(once(p -> after(p, "museum:rotunda")));
        add(view("b3_bay_sun", p -> beside(p, "museum:bay_7"), false));
        add(view("b4_bay_sleep", p -> beside(p, "museum:bay_9"), false));
        talk("museum:curator", null);
        go("firstmark");
        add((p, t) -> t > 200);
        add(once(p -> after(p, "firstmark:city")));
        for (String who : List.of("stoke_shift", "cuthbert", "marta", "bram")) talk("firstmark:" + who, who.equals("stoke_shift") ? "b5_guest" : null);
        go("workshop");
        add((p, t) -> t > 200);
        add(once(p -> after(p, "workshop:home")));
        talk("workshop:spare", null);
        repair("workshop:heart_cold", 4, "workshop:heart_cold", "minecraft:stick", 1);
        add((p, t) -> t > 240);
        add(once(p -> after(p, "workshop:isle_cold")));
        add(view("b6_cold", p -> eye(p, "workshop:isle_cold"), false));
        add(once(p -> people(p, "workshop")));
    }

    /** The last third of One Short from the state after the repairs and the fight, with the real clicks and talks. */
    private static void gates() {
        add(once(p -> {
            for (String f : List.of("overworld:road_open=yes", "overworld:road=share", "firstmark:museum_seen=yes", "museum:gate=open", "museum:attendant=done", "workshop:gate=open")) Facts.set(p.server, f.split("=")[0], f.split("=")[1]);
        }));
        go("workshop");
        add((p, t) -> {
            if (t == 0) stand(p, at(p, "workshop:gate_ring"), 6);
            return t > 200;
        });
        add(once(p -> panes(p, "workshop:home")));
        add(view("a1_gates_before", QaStart::frames, false));
        for (String s : List.of("workshop:bridge_home*3", "workshop:met_spare*1", "workshop:pump*1", "workshop:stove*1", "isle", "workshop:met_huff*1", "boss:workshop:nearly*1")) {
            add(once(p -> {
                if (s.equals("isle")) Facts.set(p.server, "workshop:isle_wet", "done");
                else {
                    if (s.startsWith("boss:")) Facts.set(p.server, "workshop:boss_nearly", "beaten");
                    Hooks.signal(p, s.split("\\*")[0], Integer.parseInt(s.split("\\*")[1]));
                }
            }));
            add((p, t) -> t > 40);
        }
        add(once(p -> log("story: after the repairs and the fight " + quest(p, "workshop:one_short"))));
        talk("workshop:nearly_hand", "workshop:nearly_bench", null);
        add((p, t) -> t > 60);
        add(once(p -> {
            log("story: after the hand " + quest(p, "workshop:one_short") + ", later " + Facts.get(p.server, "workshop:later"));
            reach(p, "to LATER", WorldSystem.find(p.server, "workshop:spare"), WorldSystem.site(p.server, "workshop:home").box(), "later");
        }));
        add((p, t) -> {
            Vec3 at = at(p, "workshop:later");
            if (t == 0) p.teleportTo(p.serverLevel(), at.x, at.y, at.z, 0, 0);
            if (t == 60) {
                log("story: behind LATER " + quest(p, "workshop:one_short") + ", screen " + screen());
                dev.worldkeepers.story.Votes.pick(p, "share");
            }
            if (t == 120) {
                log("story: after the vote " + quest(p, "workshop:one_short") + ", resolution " + Facts.get(p.server, "workshop:resolution"));
                close();
            }
            return t > 130;
        });
        add(once(p -> log("story: before the forge " + open(p))));
        repair("workshop:forge_mouth", 8, "workshop:forge_cold", "workshop:heart_plate", 1);
        add((p, t) -> t > 80);
        add(once(p -> log("story: after the forge " + quest(p, "workshop:one_short") + ", forge " + Facts.get(p.server, "workshop:forge") + ", " + open(p))));
        add((p, t) -> {
            if (t == 0) stand(p, at(p, "workshop:gate_ring"), 6);
            return t > 200;
        });
        add(once(p -> panes(p, "workshop:home")));
        add(view("a2_gates_after", QaStart::frames, false));
        for (String w : List.of("buried_sun", "last_migration", "sleeping_kingdom")) through(w);
    }

    private static String open(ServerPlayer p) {
        return "gates " + List.of("buried_sun", "last_migration", "sleeping_kingdom").stream().map(w -> Facts.get(p.server, w + ":gate")).toList();
    }

    private static Vec3[] frames(ServerPlayer p) {
        Vec3 g = Vec3.atBottomCenterOf(PANES.get("last_migration"));
        return new Vec3[]{g.add(0, 5, 22), g.add(0, 2, 0)};
    }

    /** Buried Sun is bay 7, Last Migration 8, Sleeping Kingdom 9. 3 and 5 belong to Act II and must stay covered. */
    private static void bays() {
        add(once(p -> Facts.set(p.server, "museum:gate", "open")));
        go("museum");
        add(once(p -> sheets(p, "before")));
        for (int b : new int[]{7, 9}) add(view("b" + b + "_1_before", p -> bay(p, b), false));
        add(once(p -> {
            Facts.set(p.server, "buried_sun:resolution", "share");
            Facts.set(p.server, "sleeping_kingdom:resolution", "free");
        }));
        add((p, t) -> t > 400);
        add(once(p -> sheets(p, "after")));
        for (int b : new int[]{7, 9}) add(view("b" + b + "_2_after", p -> bay(p, b), false));
    }

    private static Vec3 bayMiddle(ServerPlayer p, int n, double r) {
        Vec3 c = Vec3.atBottomCenterOf(WorldSystem.site(p.server, "museum:rotunda").center()), at = at(p, "museum:bay_" + n), out = at.subtract(c).multiply(1, 0, 1).normalize().scale(r);
        return new Vec3(c.x + out.x, at.y, c.z + out.z);
    }

    private static Vec3[] bay(ServerPlayer p, int n) {
        return new Vec3[]{bayMiddle(p, n, 25).add(0, 4, 0), bayMiddle(p, n, 43).add(0, 2, 0)};
    }

    private static void sheets(ServerPlayer p, String when) {
        StringBuilder s = new StringBuilder();
        for (int n : new int[]{3, 5, 7, 8, 9}) s.append(" bay ").append(n).append(": ").append(blocks(p, bayMiddle(p, n, 42).add(0, 4, 0), 7, "museum:dust_sheet").size()).append(',');
        log("dust sheets " + when + s);
    }

    private static void go(String ns) {
        add((p, t) -> {
            if (t == 0 && !Worldkeepers.ns(p.level()).equals(ns)) WorldSystem.warp(p, ns);
            if (t == 0) p.setGameMode(GameType.SURVIVAL);
            if (t < 100 || !Worldkeepers.ns(p.level()).equals(ns) && t < 1200) return false;
            log("now in " + Worldkeepers.ns(p.level()) + " at " + p.blockPosition().toShortString());
            return true;
        });
    }

    private static void hold(ServerPlayer p, String item, int n) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)), n);
        if (s.isEmpty()) log("NO SUCH ITEM " + item);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
    }

    /** Stands beside the thing with the part in hand and clicks it. */
    private static void repair(String point, int r, String block, String item, int n) {
        add((p, t) -> {
            if (t == 0) {
                p.setGameMode(GameType.SURVIVAL);
                stand(p, at(p, point), 3);
            }
            if (t < 20) return false;
            List<BlockPos> all = blocks(p, at(p, point), r, block);
            if (all.isEmpty()) {
                log("repair " + point + ": NO " + block + " THERE");
                return true;
            }
            BlockPos g = all.getFirst();
            if (t == 20) {
                stand(p, Vec3.atCenterOf(g), 3);
                hold(p, item, n);
            }
            if (t < 45) return false;
            use(p, g);
            log("repair " + point + ": " + block + " -> " + id(p.serverLevel(), g) + ", " + item + " " + n + " -> " + p.getMainHandItem().getCount() + ", " + quest(p, "workshop:one_short"));
            return true;
        });
    }

    private static void bridge(String to, String goal) {
        add((p, t) -> {
            if (t % 30 != 0) return false;
            ServerLevel l = p.serverLevel();
            var plank = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("workshop:gap_plank"));
            BlockPos end = WorldSystem.find(p.server, "workshop:" + goal);
            if (t == 0) {
                p.setGameMode(GameType.SURVIVAL);
                BoundingBox b = WorldSystem.site(p.server, "workshop:home").box();
                int y = WorldSystem.site(p.server, "workshop:home").center().getY();
                List<BlockPos> found = new ArrayList<>();
                for (BlockPos q : BlockPos.betweenClosed(b.minX() - 30, y - 14, b.minZ() - 30, b.maxX() + 30, y + 16, b.maxZ() + 30)) if (l.getBlockState(q).is(plank)) found.add(q.immutable());
                found.sort(Comparator.comparingDouble(q -> q.distSqr(end)));
                gaps = found.stream().filter(q -> q.closerThan(found.getFirst(), 13)).toList();
                log("bridge " + to + ": " + found.size() + " missing planks on all bridges, here " + gaps.size() + (gaps.isEmpty() ? "" : " near " + gaps.getFirst().toShortString()));
                if (gaps.isEmpty()) return true;
            }
            BlockPos next = gaps.stream().filter(q -> l.getBlockState(q).is(plank)).findFirst().orElse(null);
            if (next != null && t < 600) {
                stand(p, Vec3.atCenterOf(next), 4);
                hold(p, "minecraft:oak_planks", 4);
                use(p, next);
                return false;
            }
            if (!Facts.get(p.server, "workshop:bridge_" + to).equals("done") && t < 900) return false;
            log("   bridge " + to + " is " + Facts.get(p.server, "workshop:bridge_" + to) + " after " + t / 20 + " s");
            BlockPos from = WorldSystem.find(p.server, "workshop:spare");
            reach(p, "over the bridge " + to, from, BoundingBox.fromCorners(from, end).inflatedBy(90), goal);
            return true;
        });
    }

    private static void dress(ServerPlayer p) {
        var slots = List.of(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET);
        var names = List.of("helmet", "chestplate", "leggings", "boots");
        for (int i = 0; i < 4; i++) p.setItemSlot(slots.get(i), new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("firstmark:gate_road_medium_" + names.get(i)))));
    }

    /** One minute per part of the fight in the armour of that act, without moving a foot. */
    private static void still(String boss, String from, double... parts) {
        for (double part : parts) {
            double[] sum = new double[3];
            int[] n = new int[2];
            Map<String, Integer> by = new TreeMap<>();
            add((p, t) -> {
                if (t == 0) {
                    arm(p);
                    dress(p);
                    Vec3 a = at(p, from);
                    if (part == 1) p.teleportTo(p.serverLevel(), a.x, a.y, a.z, 0, 0);
                }
                if (t < 60) return false;
                WkMob m = MobSystem.find(p.serverLevel(), boss);
                if (m == null) {
                    rate(p, 20);
                    log("still " + boss + ": NOBODY THERE");
                    return true;
                }
                if (t == 60) {
                    p.teleportTo(p.serverLevel(), m.getX() + 4, m.getY(), m.getZ(), 90, 0);
                    MobSystem.wake(p, boss);
                    rate(p, 60);
                }
                float pin = (float) (m.getMaxHealth() * part);
                if (t == 140 && part < 1 || t > 140 && t % 20 == 0 && m.getHealth() < pin) m.setHealth(pin);
                if (t <= 240) {
                    if (t == 240 || p.getHealth() < 8) p.setHealth(p.getMaxHealth());
                    sum[1] = p.getHealth();
                    return false;
                }
                float health = p.getHealth();
                sum[0] += Math.max(0, sum[1] - health);
                sum[2] += Math.max(0, health - sum[1]);
                if (sum[1] - health > .1) {
                    n[1]++;
                    var hit = p.getLastDamageSource();
                    by.merge(hit == null ? "?" : hit.getEntity() instanceof WkMob w ? w.contentId().substring(w.contentId().indexOf(':') + 1) : hit.getMsgId(), 1, Integer::sum);
                }
                if (health < 5) {
                    p.setHealth(p.getMaxHealth());
                    n[0]++;
                }
                sum[1] = p.getHealth();
                if (p.getAttackStrengthScale(.5f) >= 1) near(p, 4).stream().filter(e -> e instanceof WkMob w && w.isAlive() && !w.kind().equals("npc") && w.distanceTo(p) < 3.6 + w.getBbWidth() / 2).min(Comparator.comparingDouble(e -> e == m ? 99 : e.distanceTo(p))).ifPresent(e -> {
                    p.attack(e);
                    p.resetAttackStrengthTicker();
                });
                if (t < 1440) return false;
                rate(p, 20);
                log("still " + boss + " " + part + ": net " + Math.round((sum[0] - sum[2]) * 10) / 10. + " gross " + Math.round(sum[0] * 10) / 10. + " in " + n[1] + " hits by " + by + ", refilled " + n[0] + " times, health " + Math.round(p.getMaxHealth()) + ", armour " + p.getArmorValue());
                return true;
            });
        }
    }

    private static void panes(ServerPlayer p, String site) {
        BoundingBox b = WorldSystem.site(p.server, site).box();
        PANES.clear();
        for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
            if (!(p.serverLevel().getBlockState(q).getBlock() instanceof Gate)) continue;
            var e = p.serverLevel().getBlockEntity(q);
            PANES.putIfAbsent(e == null ? "nothing" : e.getUpdateTag(p.registryAccess()).getString("to"), q.immutable());
        }
        log("gateways in " + site + ": " + PANES);
    }

    private static void through(String ns) {
        go("workshop");
        add((p, t) -> {
            BlockPos at = PANES.get(ns);
            if (at == null) {
                log("NO GATEWAY to " + ns);
                return true;
            }
            if (t == 0) p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
            boolean there = Worldkeepers.ns(p.level()).equals(ns);
            if (!there && t < 1500) return false;
            log("gateway to " + ns + ": " + (there ? "arrived after " + t + " at " + p.blockPosition().toShortString() + " on " + id(p.serverLevel(), p.blockPosition().below()) : "STILL in " + Worldkeepers.ns(p.level())));
            return true;
        });
        add((p, t) -> {
            if (t < 120 || t < 400 && !Minecraft.getInstance().levelRenderer.hasRenderedAllSections()) return false;
            snap("a4_" + ns);
            log("   alive " + p.isAlive() + ", health " + p.getHealth() + ", at " + p.blockPosition().toShortString());
            return true;
        });
    }

    /** One option of every tab of the forge, with exactly the material it asks for. */
    private static void smith() {
        Set<String> done = new HashSet<>();
        add((p, t) -> {
            if (t == 0) {
                arm(p);
                p.getInventory().clearContent();
                arm(p);
                stand(p, at(p, "workshop:forge_mouth"), 4);
            }
            if (t % 20 != 19) return false;
            var all = dev.worldkeepers.combat.Forge.options(p, dev.worldkeepers.core.Keeper.of(p).tag(), k -> Facts.get(p.server, k));
            if (done.isEmpty()) {
                Map<String, String> sum = new TreeMap<>();
                all.forEach(o -> sum.merge(o.tab() + "/" + o.group() + (shut(o.lock()) ? " locked: " + o.lock() : " open"), "1", (a, b) -> String.valueOf(Integer.parseInt(a) + 1)));
                log("forge offers " + sum);
                Set<String> hooks = new TreeSet<>();
                blocks(p, at(p, "workshop:forge_mouth"), 14, "").forEach(b -> {
                    JsonObject o = Content.get("blocks", id(p.serverLevel(), b));
                    if (o != null && !Content.str(o, "use", "").isEmpty()) hooks.add(id(p.serverLevel(), b) + ">" + Content.str(o, "use", ""));
                });
                log("things to use near the forge: " + hooks);
                done.add("");
            }
            var pick = all.stream().filter(o -> !shut(o.lock()) && !done.contains(String.valueOf(o.tab()))).min(Comparator.comparingInt(o -> BuiltInRegistries.ITEM.getKey(o.result().getItem()).getPath().equals("genesis_sword") ? 0 : 1)).orElse(null);
            if (pick != null) {
                done.add(String.valueOf(pick.tab()));
                pick.cost().forEach(c -> dev.worldkeepers.story.StorySystem.give(p, dev.worldkeepers.story.StorySystem.stack(c.item() + "*" + c.need())));
                String had = pick.cost().stream().map(c -> c.item() + " " + dev.worldkeepers.combat.Forge.count(p, c.item())).toList().toString();
                String bag = numbers(p);
                boolean ok = false;
                try {
                    var make = dev.worldkeepers.combat.Forge.class.getDeclaredMethod("make", ServerPlayer.class, String.class);
                    make.setAccessible(true);
                    ok = (boolean) make.invoke(null, p, pick.key());
                    if (!ok) for (BlockPos b : blocks(p, at(p, "workshop:forge_mouth"), 14, "")) {
                        if (ok || !id(p.serverLevel(), b).matches(".*(anvil|smithing|forge).*")) continue;
                        stand(p, Vec3.atCenterOf(b), 3);
                        ok = (boolean) make.invoke(null, p, pick.key());
                        if (ok) log("   only works beside " + id(p.serverLevel(), b) + " " + b.toShortString());
                    }
                } catch (ReflectiveOperationException e) {
                    log("ERROR " + e + " " + e.getCause());
                }
                log("forge " + pick.tab() + " " + pick.key() + " " + pick.way() + ": " + (ok ? "MADE " : "REFUSED ") + pick.result().getHoverName().getString() + ", cost " + had + " -> " + pick.cost().stream().map(c -> c.item() + " " + dev.worldkeepers.combat.Forge.count(p, c.item())).toList());
                log("   weapons before " + bag + ", after " + numbers(p));
                return false;
            }
            dev.worldkeepers.story.StorySystem.give(p, dev.worldkeepers.story.StorySystem.stack("workshop:spirit_level*1"));
            int slot = -1;
            for (int i = 0; i < p.getInventory().items.size(); i++) if (id(p.getInventory().items.get(i)).equals("workshop:spirit_level")) slot = i;
            boolean worn = slot >= 0 && dev.worldkeepers.combat.CombatSystem.equip(p, slot, 0);
            log("accessory: worn " + worn + ", in the slot " + id(dev.worldkeepers.combat.CombatSystem.accessories(p).getItem(0)) + ", works " + dev.worldkeepers.combat.CombatSystem.has(p, "workshop:spirit_level") + ", still in the bag " + bag(p).contains("spirit_level"));
            return true;
        });
    }

    private static boolean shut(String lock) {
        return lock != null && !lock.isEmpty();
    }

    private static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    private static String numbers(ServerPlayer p) {
        StringBuilder out = new StringBuilder();
        for (ItemStack s : p.getInventory().items) if (!s.isEmpty() && dev.worldkeepers.combat.CombatSystem.damage(s) > 0) out.append(id(s)).append(" tier ").append(dev.worldkeepers.combat.CombatSystem.tier(s)).append(" damage ").append(dev.worldkeepers.combat.CombatSystem.damage(s)).append("; ");
        return out.toString();
    }

    private static BlockPos hooked(ServerPlayer p, String point, int r, String hook) {
        for (BlockPos b : blocks(p, at(p, point), r, "")) {
            JsonObject o = Content.get("blocks", id(p.serverLevel(), b));
            if (o != null && Content.str(o, "use", "").equals(hook)) return b;
        }
        return null;
    }

    /** Pull one bell, walk to the other, use the ticket, pull that one when the copy pulls the first. */
    private static void ropes() {
        int[] n = new int[2];
        add((p, t) -> {
            Vec3 b = at(p, "museum:hall_bell_b");
            if (t == 0) stand(p, at(p, "museum:hall_bell_a"), 3);
            if (t < 30) return false;
            if (t == 30) {
                BlockPos rope = hooked(p, "museum:hall_bell_a", 3, "museum:rope");
                log("first rope " + rope + ", ticket " + bag(p));
                if (rope == null) return true;
                use(p, rope);
            }
            if (t < 40) return false;
            Vec3 to = b.subtract(p.position()).multiply(1, 0, 1);
            if (n[0] == 0) {
                if (to.length() > 2.4 && t < 400) {
                    step(p, to.normalize().scale(.25), b.add(0, 1.6, 0));
                    return false;
                }
                n[0] = t;
                for (ItemStack s : p.getInventory().items) if (id(s).contains("ticket") && !id(p.getMainHandItem()).contains("ticket")) {
                    ItemStack ticket = s.copy();
                    s.setCount(0);
                    p.setItemInHand(InteractionHand.MAIN_HAND, ticket);
                }
                var used = p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
                log("at the second rope after " + (t - 30) + " ticks, used " + id(p.getMainHandItem()) + ": " + used + ", copies " + near(p, 40).stream().filter(e -> e.getTags().contains("museum_echo")).count());
            }
            if (t % 8 == 0) {
                BlockPos rope = hooked(p, "museum:hall_bell_b", 3, "museum:rope");
                if (rope != null) use(p, rope);
            }
            long shutters = blocks(p, at(p, "museum:hall_gate"), 4, "museum:shutter").size();
            if (shutters > 0 && t < n[0] + 500) return false;
            log("hall gate: " + shutters + " shutters left, " + (t - n[0]) + " ticks after the ticket, " + quest(p, "museum:mind_the_rope"));
            return true;
        });
    }

    private static void exhibit(String room, String change, String picture) {
        add((p, t) -> {
            String in = "museum:in_" + room, scene = "museum:sc_" + room;
            if (t == 0) {
                p.setGameMode(GameType.SURVIVAL);
                stand(p, at(p, in), 3);
            }
            if (t == 30) {
                BlockPos door = hooked(p, in, 5, "museum:enter");
                log("exhibit " + room + ": way in " + door);
                if (door == null) return true;
                use(p, door);
            }
            if (t == 130) {
                snap(picture);
                BlockPos lever = hooked(p, scene, 26, change);
                log("   inside, " + Math.round(at(p, scene).distanceTo(p.position())) + " from its middle, change " + lever);
                if (lever == null) return true;
                stand(p, Vec3.atCenterOf(lever), 3);
                use(p, lever);
            }
            if (t < 400) return false;
            log("   " + room + " = " + Facts.get(p.server, "museum:scene_" + room) + ", back outside " + (at(p, in).distanceTo(p.position()) < 12) + ", " + quest(p, "museum:mind_the_rope"));
            return true;
        });
    }

    private static int[] states(ServerPlayer p, String site) {
        ServerLevel l = Worldkeepers.level(p.server, site.substring(0, site.indexOf(':')));
        BoundingBox b = WorldSystem.site(p.server, site).box();
        int[] out = new int[b.getXSpan() * b.getYSpan() * b.getZSpan()];
        int i = 0;
        for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) out[i++] = net.minecraft.world.level.block.Block.getId(l.getBlockState(q));
        return out;
    }

    private static void before(ServerPlayer p, String site) {
        BEFORE.put(site, states(p, site));
    }

    private static void after(ServerPlayer p, String site) {
        int[] a = BEFORE.get(site), b = states(p, site);
        Map<String, Integer> now = new HashMap<>();
        int n = 0;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) {
            n++;
            now.merge(BuiltInRegistries.BLOCK.getKey(net.minecraft.world.level.block.Block.stateById(b[i]).getBlock()).toString(), 1, Integer::sum);
        }
        log("changed in " + site + ": " + n + " blocks, now mostly " + now.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(6).toList());
    }

    // --- steps ------------------------------------------------------------------------------------------------------
    private static void add(Step s) {
        STEPS.add(s);
    }

    private static Step once(Consumer<ServerPlayer> run) {
        return (p, t) -> {
            run.accept(p);
            return true;
        };
    }

    private static Step shot(String name, int after) {
        return (p, t) -> {
            if (t == after) snap(name);
            return t > after + 4;
        };
    }

    private static Step view(String name, java.util.function.Function<ServerPlayer, Vec3[]> where, boolean gui) {
        return (p, t) -> {
            if (t == 0) {
                Vec3[] v = where.apply(p);
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                look(p, v[0], v[1]);
                Minecraft.getInstance().options.hideGui = !gui;
            }
            boolean drawn = t > 70 && Minecraft.getInstance().levelRenderer.hasRenderedAllSections() || t > 260;
            if (!drawn) return false;
            snap(name);
            time = 100000;
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().options.hideGui = false);
            return true;
        };
    }

    private static void talk(String npc, String picture) {
        talk(npc, npc, picture);
    }

    /** place: for people who came later, because only those of the first day are found by name. */
    private static void talk(String npc, String place, String picture) {
        add((p, t) -> {
            if (t == 0) {
                p.setGameMode(GameType.SURVIVAL);
                String ns = npc.substring(0, npc.indexOf(':'));
                if (!Worldkeepers.ns(p.level()).equals(ns)) WorldSystem.warp(p, ns);
                Vec3 there = at(p, place);
                if (there == null) {
                    log(npc + " has NO PLACE");
                    return true;
                }
                stand(p, there, 3);
            }
            if (t < 50) return false;
            if (t == 50) {
                WkMob m = MobSystem.find(p.serverLevel(), npc);
                if (m == null) {
                    log(npc + " IS NOT THERE");
                    return true;
                }
                look(p, p.position(), m.getEyePosition());
                p.interactOn(m, InteractionHand.MAIN_HAND);
            }
            if (t < 100) return false;
            if (picture != null) snap(picture);
            WkMob m = MobSystem.find(p.serverLevel(), npc);
            log(npc + " screen " + screen() + " at " + m.blockPosition() + " facing " + Math.round(m.getYRot()));
            JsonObject page = Talks.open(p, npc, m.getId());
            for (int i = 0; i < 6 && page != null; i++) {
                log("   " + cut(String.valueOf(page.get("text"))) + " " + cut(String.valueOf(page.get("ask"))));
                if (Content.objects(page, "ask").isEmpty()) break;
                page = Talks.answer(p, 0);
            }
            Talks.close(p);
            if (picture == null || !picture.contains("vote")) close();
            else log("vote screen " + screen());
            log("   then " + quest(p, "firstmark:second_map") + ", " + quest(p, "workshop:one_short") + ", " + quest(p, "museum:mind_the_rope"));
            return true;
        });
    }

    private static void gate(String site, String to, String picture) {
        add((p, t) -> {
            if (t == 0) {
                p.setGameMode(GameType.SURVIVAL);
                WorldSystem.Site s = WorldSystem.site(p.server, site);
                ServerLevel l = Worldkeepers.level(p.server, s.ns());
                List<BlockPos> panes = new ArrayList<>();
                for (BlockPos b : BlockPos.betweenClosed(s.box().minX(), s.box().minY(), s.box().minZ(), s.box().maxX(), s.box().maxY(), s.box().maxZ())) if (l.getBlockState(b).getBlock() instanceof Gate) panes.add(b.immutable());
                log("gate " + site + ": " + panes.size() + " panes, first " + (panes.isEmpty() ? "-" : panes.getFirst()));
                if (panes.isEmpty()) return true;
                BlockPos low = panes.stream().min(Comparator.comparingInt(BlockPos::getY)).get();
                p.teleportTo(l, low.getX() + .5, low.getY(), low.getZ() + .5, 0, 0);
            }
            boolean there = Worldkeepers.ns(p.level()).equals(to);
            if (t < 240 && !there) return false;
            log("facing " + Math.round(p.getYRot()) + " at " + p.blockPosition());
            log("walked through " + site + ": " + (there ? "now in " + to + " after " + t : "STILL in " + Worldkeepers.ns(p.level())));
            return true;
        });
        if (picture != null) add((p, t) -> {
            if (t < 100 || t < 400 && !Minecraft.getInstance().levelRenderer.hasRenderedAllSections()) return false;
            snap(picture);
            return true;
        });
    }

    /** A beginner: walks up, swings when ready, and steps aside a third of a second after a warning starts. */
    private static void fight(String boss, String from, String picture) {
        int[] n = new int[4];
        double[] sum = new double[2];
        Set<String> seen = new TreeSet<>();
        add((p, t) -> {
            if (t == 0) {
                arm(p);
                p.teleportTo(Worldkeepers.level(p.server, boss.substring(0, boss.indexOf(':'))), at(p, from).x, at(p, from).y, at(p, from).z, 0, 0);
                sum[1] = p.getHealth();
            }
            if (t < 60) return false;
            WkMob m = MobSystem.find(p.serverLevel(), boss);
            if (t == 60) {
                log("fight " + boss + ": " + (m == null ? "NOBODY THERE" : m.blockPosition() + " health " + m.getMaxHealth() + " " + m.state()) + ", me " + p.blockPosition());
                rate(p, 60);
            }
            if (t == 400 && (m == null || m.state() == WkMob.State.SLEEP)) {
                log("   had to be woken");
                MobSystem.wake(p, boss);
            }
            boolean over = n[0] > 0 && (m == null || m.state() == WkMob.State.KNEEL || !m.isAlive());
            if (over || t > 8000) {
                if (n[3]++ < 100) return false;
                rate(p, 20);
                log("   " + (over ? "WON" : "NOT WON, health " + (m == null ? "-" : m.getHealth())) + " in " + t / 20 + " s, " + n[0] + " swings, " + n[1] + " times down, harm " + Math.round(sum[0]) + ", saw " + seen + ", fact " + Facts.get(p.server, boss.replace(":", ":boss_")) + ", " + quest(p, "firstmark:second_map") + ", has " + bag(p));
                p.setHealth(p.getMaxHealth());
                return true;
            }
            if (m == null) return false;
            if (t == 260 && picture != null) snap(picture);
            sum[0] += Math.max(0, sum[1] - p.getHealth());
            if (p.getHealth() < 8) {
                n[1]++;
                p.setHealth(p.getMaxHealth());
            }
            sum[1] = p.getHealth();
            String warn = m.windup();
            if (!warn.isEmpty()) seen.add(m.nextAttack());
            n[2] = warn.isEmpty() ? 0 : n[2] + 1;
            Vec3 to = m.position().subtract(p.position()).multiply(1, 0, 1);
            double reach = 2.4 + m.getBbWidth() / 2;
            Vec3 go = Vec3.ZERO;
            if (n[2] > 7) go = warn.equals("lines") || warn.equals("charge") ? to.normalize().yRot(1.57f) : to.normalize().scale(-1);
            else if (to.length() > reach) go = to.normalize();
            step(p, go.scale(.25), m.getEyePosition());
            if (to.length() <= reach + .6 && p.getAttackStrengthScale(.5f) >= 1 && m.state() != WkMob.State.SLEEP) {
                n[0]++;
                p.attack(m);
                p.resetAttackStrengthTicker();
            }
            return false;
        });
    }

    private static Step night(int number) {
        int[] n = new int[3];
        double[] sum = new double[2];
        Map<String, Integer> met = new TreeMap<>();
        Set<UUID> known = new HashSet<>();
        return (p, t) -> {
            ServerLevel l = p.server.overworld();
            if (t == 0) {
                List<BlockPos> bells = blocks(p, at(p, "firstmark:bell"), 24, "firstmark:bell");
                log("night " + number + ": " + quest(p, "firstmark:blank_night_" + number) + ", bell blocks " + bells.size() + " near " + at(p, "firstmark:bell"));
                stand(p, at(p, "firstmark:bell"), 3);
                for (BlockPos b : bells) {
                    use(p, b);
                    if (Facts.get(p.server, "firstmark:night").equals("on")) break;
                }
                log("   after the bell: " + Facts.get(p.server, "firstmark:night") + ", " + quest(p, "firstmark:blank_night_" + number));
                sum[1] = p.getHealth();
            }
            if (t == 30) {
                stand(p, at(p, "firstmark:first_stone"), 6);
                rate(p, 60);
            }
            if (t < 40) return false;
            boolean on = Facts.get(p.server, "firstmark:night").equals("on");
            if (!on && t > 60 || t > 8500) {
                rate(p, 20);
                log("   night " + number + " over after " + t / 20 + " s: " + quest(p, "firstmark:blank_night_" + number) + ", met " + met + ", swings " + n[0] + ", down " + n[1] + ", harm " + Math.round(sum[0]) + ", day time " + l.getDayTime() % 24000);
                return true;
            }
            sum[0] += Math.max(0, sum[1] - p.getHealth());
            if (p.getHealth() < 8) {
                n[1]++;
                p.setHealth(p.getMaxHealth());
            }
            sum[1] = p.getHealth();
            List<WkMob> foes = l.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(130, 60, 130), m -> m.isAlive() && m.getTags().contains("firstmark_night"));
            foes.forEach(m -> {
                if (known.add(m.getUUID())) met.merge(m.contentId().substring(m.contentId().indexOf(':') + 1), 1, Integer::sum);
            });
            if (t % 600 == 0) log("   " + t / 20 + " s: " + foes.size() + " left, nearest to the stone " + foes.stream().mapToDouble(m -> m.position().distanceTo(at(p, "firstmark:first_stone"))).min().orElse(-1) + " " + foes.stream().limit(3).map(m -> m.contentId() + m.blockPosition().toShortString()).toList());
            if (foes.stream().anyMatch(m -> m.kind().equals("miniboss")) && n[2]++ == 200) snap("b0" + number + "_night");
            Vec3 stone = at(p, "firstmark:first_stone");
            WkMob m = foes.stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p) + x.position().distanceToSqr(stone) * .3)).orElse(null);
            Vec3 goal = m == null || m.position().distanceTo(stone) > 40 ? stone.add(4, 0, 4) : m.position();
            Vec3 to = goal.subtract(p.position()).multiply(1, 0, 1);
            double reach = m == null ? 2 : 2.2 + m.getBbWidth() / 2;
            step(p, to.length() > reach ? to.normalize().scale(.25) : Vec3.ZERO, m == null ? stone.add(0, 2, 0) : m.getEyePosition());
            if (m != null && p.distanceTo(m) <= reach + .8 && p.getAttackStrengthScale(.5f) >= 1) {
                n[0]++;
                p.attack(m);
                p.resetAttackStrengthTicker();
            }
            return false;
        };
    }

    // --- hands and eyes ---------------------------------------------------------------------------------------------
    private static void log(String text) {
        System.out.println("QA " + text);
    }

    private static String cut(String s) {
        return s.length() > 230 ? s.substring(0, 230) + "…" : s;
    }

    private static void rate(ServerPlayer p, int rate) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "tick rate " + rate);
    }

    private static String quest(ServerPlayer p, String id) {
        return id.substring(id.indexOf(':') + 1) + "=" + Quests.state(p, id);
    }

    private static String screen() {
        var s = Minecraft.getInstance().screen;
        return s == null ? "none" : s.getClass().getSimpleName();
    }

    private static void close() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen(null));
    }

    private static void snap(String name) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> Screenshot.grab(new File(System.getProperty("harness.out", ".")), name + ".png", mc.getMainRenderTarget(), c -> {}));
    }

    private static String id(ServerLevel l, BlockPos pos) {
        return BuiltInRegistries.BLOCK.getKey(l.getBlockState(pos).getBlock()).toString();
    }

    private static String bag(ServerPlayer p) {
        StringBuilder s = new StringBuilder();
        for (ItemStack i : p.getInventory().items) if (!i.isEmpty()) s.append(BuiltInRegistries.ITEM.getKey(i.getItem()).getPath()).append('*').append(i.getCount()).append(' ');
        return s.toString();
    }

    private static Vec3 at(ServerPlayer p, String id) {
        BlockPos b = WorldSystem.find(p.server, id);
        return b == null ? null : Vec3.atBottomCenterOf(b);
    }

    private static void arm(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:keeper_sword"))));
    }

    /** As hard as with the weapon a player carries in that act. */
    private static void strong(ServerPlayer p, int act) {
        var damage = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        double more = dev.worldkeepers.core.Balance.weapon(dev.worldkeepers.core.Balance.tier(act)) / dev.worldkeepers.core.Balance.weapon(1) - 1;
        damage.addOrUpdateTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ResourceLocation.parse("worldkeepers:qa"), more, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static List<Entity> near(ServerPlayer p, double r) {
        return p.serverLevel().getEntities(p, AABB.ofSize(p.position(), r * 2, r, r * 2), e -> true);
    }

    private static List<BlockPos> blocks(ServerPlayer p, Vec3 around, int r, String prefix) {
        List<BlockPos> out = new ArrayList<>();
        if (around == null) return out;
        BlockPos c = BlockPos.containing(around);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) if (!p.serverLevel().getBlockState(b).isAir() && id(p.serverLevel(), b).startsWith(prefix)) out.add(b.immutable());
        out.sort(Comparator.comparingDouble(b -> b.distSqr(c)));
        return out;
    }

    private static void use(ServerPlayer p, BlockPos b) {
        p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(b), Direction.UP, b, false));
    }

    private static void look(ServerPlayer p, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        p.teleportTo(p.serverLevel(), from.x, from.y, from.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private static Vec3[] eye(ServerPlayer p, String site) {
        WorldSystem.Site s = WorldSystem.site(p.server, site);
        if (!Worldkeepers.ns(p.level()).equals(s.ns())) WorldSystem.warp(p, site);
        double wide = Math.max(s.box().getXSpan(), s.box().getZSpan()) / 2.;
        Vec3 c = Vec3.atCenterOf(s.center()), out = Vec3.atLowerCornerOf(s.rotation().rotate(Direction.SOUTH).getNormal());
        Vec3 from = c.add(out.scale(wide + 4));
        BlockPos g = BlockPos.containing(from);
        p.serverLevel().getChunk(g);
        double y = Math.max(from.y + 1.5, p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, g.getX(), g.getZ()) + 1.7);
        return new Vec3[]{new Vec3(from.x, y, from.z), c.add(0, Math.min((s.box().maxY() - s.center().getY()) * .4, 10), 0)};
    }

    private static Vec3[] beside(ServerPlayer p, String point) {
        Vec3 to = at(p, point);
        stand(p, to, 7);
        return new Vec3[]{p.position().add(0, .4, 0), to.add(0, 1, 0)};
    }

    /** Puts the player on free ground about r blocks away, in sight of the place, and turns towards it. */
    private static void stand(ServerPlayer p, Vec3 to, int r) {
        ServerLevel l = p.serverLevel();
        BlockPos c = BlockPos.containing(to);
        BlockPos best = null;
        double least = 1e9;
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 2, r))) {
            double d = Math.sqrt(b.distSqr(c)), off = Math.abs(d - r * .8) + Math.abs(b.getY() - c.getY());
            if (d < 1.5 || off >= least || !walkable(l, b)) continue;
            var hit = l.clip(new net.minecraft.world.level.ClipContext(Vec3.atBottomCenterOf(b).add(0, 1.6, 0), to.add(0, 1.4, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            if (hit.getLocation().distanceTo(to.add(0, 1.4, 0)) > 1.5) continue;
            least = off;
            best = b.immutable();
        }
        if (best == null) log("no free place beside " + c);
        look(p, Vec3.atBottomCenterOf(best == null ? c : best), to.add(0, best == null ? 0 : -.2, 0));
    }

    private static void step(ServerPlayer p, Vec3 by, Vec3 face) {
        Vec3 from = p.position(), to = from;
        for (double up : new double[]{0, .5, 1}) if (p.serverLevel().noCollision(p, p.getBoundingBox().move(by.x, up, by.z))) {
            to = from.add(by.x, up, by.z);
            break;
        }
        for (int i = 0; i < 4 && p.serverLevel().noCollision(p, p.getBoundingBox().move(to.subtract(from)).move(0, -.25, 0)); i++) to = to.add(0, -.25, 0);
        look(p, to, face.subtract(0, 1.6, 0));
    }

    private static void people(ServerPlayer p, String ns) {
        ServerLevel l = Worldkeepers.level(p.server, ns);
        StringBuilder bad = new StringBuilder();
        int fine = 0;
        for (JsonObject o : Content.objects(Content.file(ns), "npcs")) {
            String id = Content.str(o, "id", "");
            BlockPos at = WorldSystem.find(p.server, id);
            if (at == null || !l.isLoaded(at) || at.distSqr(p.blockPosition()) > 110 * 110) continue;
            WkMob m = MobSystem.find(l, id);
            if (m == null) bad.append(id).append(" not there ").append(at.toShortString()).append("; ");
            else if (!l.noCollision(m, m.getBoundingBox().deflate(.1))) bad.append(id).append(" in a wall ").append(m.blockPosition().toShortString()).append(" (").append(id(l, m.blockPosition())).append("); ");
            else if (l.getBlockState(m.blockPosition().below()).isAir() && l.getBlockState(m.blockPosition()).isAir()) bad.append(id).append(" in the air ").append(m.blockPosition().toShortString()).append("; ");
            else fine++;
        }
        log("people of " + ns + ": " + fine + " fine, " + (bad.isEmpty() ? "none wrong" : bad));
    }

    // --- can one walk there -----------------------------------------------------------------------------------------
    private static boolean free(ServerLevel l, BlockPos b) {
        BlockState s = l.getBlockState(b);
        if (s.is(net.minecraft.tags.BlockTags.CLIMBABLE) || s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock || s.getBlock() instanceof TrapDoorBlock) return true;
        VoxelShape v = s.getCollisionShape(l, b);
        return v.isEmpty() || v.max(Direction.Axis.Y) <= .5;
    }

    private static boolean climb(ServerLevel l, BlockPos b) {
        BlockState s = l.getBlockState(b);
        return !s.getFluidState().isEmpty() || s.is(net.minecraft.tags.BlockTags.CLIMBABLE);
    }

    private static boolean walkable(ServerLevel l, BlockPos b) {
        if (!free(l, b) || !free(l, b.above())) return false;
        if (climb(l, b) || !l.getBlockState(b).getCollisionShape(l, b).isEmpty()) return true;
        VoxelShape v = l.getBlockState(b.below()).getCollisionShape(l, b.below());
        return !v.isEmpty() && v.max(Direction.Axis.Y) <= 1;
    }

    private static void reach(ServerPlayer p, String name, BlockPos from, BoundingBox box, String... goals) {
        ServerLevel l = p.serverLevel();
        String ns = Worldkeepers.ns(l) + ":";
        BlockPos start = null;
        for (BlockPos b : BlockPos.betweenClosed(from.offset(-2, -2, -2), from.offset(2, 2, 2))) if (walkable(l, b) && (start == null || b.distSqr(from) < start.distSqr(from))) start = b.immutable();
        if (start == null) {
            log("walk " + name + ": NO START at " + from);
            return;
        }
        Map<String, BlockPos> open = new LinkedHashMap<>();
        StringBuilder missing = new StringBuilder(), found = new StringBuilder();
        for (String g : goals) {
            BlockPos at = WorldSystem.find(p.server, ns + g);
            if (at == null) missing.append(g).append(' ');
            else open.put(g, at);
        }
        BlockPos goal = goals.length == 1 ? open.values().stream().findFirst().orElse(null) : null;
        Map<Long, Integer> steps = new HashMap<>();
        PriorityQueue<long[]> queue = new PriorityQueue<>(Comparator.comparingLong(a -> a[1]));
        queue.add(new long[]{start.asLong(), 0});
        steps.put(start.asLong(), 0);
        while (!queue.isEmpty() && !open.isEmpty() && steps.size() < 400000) {
            BlockPos at = BlockPos.of(queue.poll()[0]);
            int n = steps.get(at.asLong());
            open.entrySet().removeIf(e -> {
                boolean here = Math.abs(e.getValue().getX() - at.getX()) <= 2 && Math.abs(e.getValue().getZ() - at.getZ()) <= 2 && Math.abs(e.getValue().getY() - at.getY()) <= 2;
                if (here) found.append(e.getKey()).append(' ').append(n).append(", ");
                return here;
            });
            List<BlockPos> next = new ArrayList<>();
            if (climb(l, at) || climb(l, at.below())) {
                next.add(at.above());
                next.add(at.below());
            }
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = at.relative(d);
                if (walkable(l, q)) next.add(q);
                else if (walkable(l, q.above()) && free(l, at.above(2))) next.add(q.above());
                else if (free(l, q) && free(l, q.above())) for (int k = 1; k <= 3 && free(l, q.below(k)); k++) if (walkable(l, q.below(k))) {
                    next.add(q.below(k));
                    break;
                }
            }
            for (BlockPos q : next) {
                if (!box.isInside(q) || steps.containsKey(q.asLong()) || !free(l, q) || !free(l, q.above())) continue;
                steps.put(q.asLong(), n + 1);
                queue.add(new long[]{q.asLong(), goal == null ? n + 1 : (long) (n + 1 + 1.6 * Math.sqrt(q.distSqr(goal)))});
            }
        }
        log("walk " + name + ": " + found + (open.isEmpty() ? "all reached" : "CANNOT REACH " + open) + (missing.isEmpty() ? "" : ", no such place " + missing) + ", looked at " + steps.size());
    }
}
