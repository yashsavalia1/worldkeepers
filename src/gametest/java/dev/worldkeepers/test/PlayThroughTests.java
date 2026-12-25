package dev.worldkeepers.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.Probe;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.Shops;
import dev.worldkeepers.gear.ToolSteps;
import dev.worldkeepers.mob.Brawl;
import dev.worldkeepers.mob.MobData;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.skills.SkillProbe;
import dev.worldkeepers.skills.Tree;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.story.Talker;
import dev.worldkeepers.travel.Waystations;
import dev.worldkeepers.world.Gate;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

/**
 * One player plays a world from beginning to end. Everything comes out of the plan and the quests. What does not go on is written down, helped over, and the play goes on.
 * Needs real land: run play1=PlayThrough="WK_LAND=1 WK_PLAY=firstmark". See dev/handover/playtest.md.
 */
public final class PlayThroughTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "play_firstmark", timeoutTicks = 10_000_000)
    public void firstmark(GameTestHelper t) {
        play(t, "firstmark", "museum");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_museum", timeoutTicks = 10_000_000)
    public void museum(GameTestHelper t) {
        play(t, "museum", "workshop");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_workshop", timeoutTicks = 10_000_000)
    public void workshop(GameTestHelper t) {
        play(t, "workshop", "buried_sun");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_buried_sun", timeoutTicks = 10_000_000)
    public void buriedSun(GameTestHelper t) {
        play(t, "buried_sun", "bone_orchard");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_last_migration", timeoutTicks = 10_000_000)
    public void lastMigration(GameTestHelper t) {
        play(t, "last_migration", "borrowed_moon");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_sleeping_kingdom", timeoutTicks = 10_000_000)
    public void sleepingKingdom(GameTestHelper t) {
        play(t, "sleeping_kingdom", "seventh_expedition");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_bone_orchard", timeoutTicks = 10_000_000)
    public void boneOrchard(GameTestHelper t) {
        play(t, "bone_orchard", "false_heaven");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_borrowed_moon", timeoutTicks = 10_000_000)
    public void borrowedMoon(GameTestHelper t) {
        play(t, "borrowed_moon", "false_heaven");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_seventh_expedition", timeoutTicks = 10_000_000)
    public void seventhExpedition(GameTestHelper t) {
        play(t, "seventh_expedition", "false_heaven");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_false_heaven", timeoutTicks = 10_000_000)
    public void falseHeaven(GameTestHelper t) {
        play(t, "false_heaven", "empty_throne");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "play_empty_throne", timeoutTicks = 10_000_000)
    public void emptyThrone(GameTestHelper t) {
        play(t, "empty_throne", "");
    }

    private static void play(GameTestHelper t, String ns, String next) {
        if (System.getenv("WK_LAND") == null || !List.of(Objects.requireNonNullElse(System.getenv("WK_PLAY"), ns).split(",")).contains(ns)) {
            t.succeed();
            return;
        }
        Game g = new Game(t, ns, next);
        // Not t.onEachTick: it writes down every tick up to the time limit and looks at all of them each tick.
        ServerTickEvents.END_SERVER_TICK.register(server -> g.tick());
        t.startSequence().thenWaitUntil(() -> t.assertTrue(g.over, "still playing")).thenExecute(() -> {
            if (!g.found.isEmpty()) t.fail(g.found.size() + " found: " + g.found.subList(0, Math.min(5, g.found.size())));
        }).thenSucceed();
    }

    /** One step of the play: asked every tick until it says true, given up after so many ticks. */
    private record Step(String name, int most, BooleanSupplier done) {}

    private static final class Game {
        /** A healthy world takes one to two minutes. */
        static final long LONGEST = 330_000_000_000L;
        final GameTestHelper t;
        final String ns, next;
        final Brawl b;
        final ServerPlayer p;
        final Deque<Step> todo = new ArrayDeque<>();
        List<Step> fresh = new ArrayList<>();
        final List<String> found = new ArrayList<>();
        final Map<String, Integer> handed = new TreeMap<>(), box = new TreeMap<>(), visits = new TreeMap<>();
        final Set<String> crafted = new TreeSet<>();
        final long began = System.nanoTime();
        int age, ticks;
        boolean over;
        String marker = "";

        Game(GameTestHelper t, String ns, String next) {
            this.t = t;
            this.ns = ns;
            this.next = next;
            var s = t.getLevel().getServer();
            for (String w : List.of(ns, next, "workshop")) if (!w.isEmpty() && Worldkeepers.level(s, w) == null) EmptyThroneTests.open(s, w);
            ServerLevel home = Worldkeepers.level(s, ns);
            for (ServerLevel l : s.getAllLevels()) {
                l.noSave = true;
                l.getChunkSource().setViewDistance(5);
                l.getChunkSource().setSimulationDistance(5);
            }
            b = new Brawl(home, "walker");
            p = b.p;
            // The first join has a journey of its own, a second one would not start beside it.
            pause(20);
            dev.worldkeepers.core.Hooks.onSignal((who, id, n) -> {
                if (who == p && id.startsWith("kill:")) counted.merge(id.substring(5), n, Integer::sum);
            });
            step("joined", 60000, () -> !WorldSystem.travels(p));
            before();
            warp(ns, () -> {});
            run("start", () -> say("starts at " + p.blockPosition().toShortString() + " in " + Worldkeepers.ns(p.level()) + ", seed " + home.getSeed() + ", " + state()));
            run("quests", this::quests);
            todo.addAll(fresh);
            fresh = new ArrayList<>();
        }

        // ------------------------------------------------------------ the clock

        void step(String name, int most, BooleanSupplier done) {
            fresh.add(new Step(name, most, done));
        }

        void run(String name, Runnable act) {
            step(name, 1, () -> {
                act.run();
                return true;
            });
        }

        String state() {
            return "alive " + p.isAlive() + ", removed " + p.getRemovalReason() + ", disconnected " + p.hasDisconnected() + ", listed " + p.server.getPlayerList().getPlayers().contains(p) + ", health " + p.getHealth() + ", mode " + p.gameMode.getGameModeForPlayer() + ", ticks " + p.tickCount + ", in " + p.level().dimension().location();
        }

        void pause(int n) {
            int[] left = {n};
            step("wait", n + 5, () -> --left[0] <= 0);
        }

        void say(String text) {
            Worldkeepers.LOG.info("PLAY {} {}m{}s tick {} | {}", ns, (System.nanoTime() - began) / 60_000_000_000L, (System.nanoTime() - began) / 1_000_000_000L % 60, ticks, text);
        }

        void bad(String text) {
            // The same thing over and over is one finding, seen many times.
            if (often.merge(text.replaceAll("-?\\d+", "#"), 1, Integer::sum) > 4) return;
            found.add(text);
            say("FOUND " + text);
            if (p != null && p.getInventory().getFreeSlot() < 0 && asked.add("full bag")) say("BAG " + p.getInventory().items);
        }

        void tick() {
            if (over) return;
            ticks++;
            if (ticks % 20 == 0 && p != null) {
                String now = Talker.marker(p);
                if (!now.isEmpty() && !now.equals(marker)) say("MARKER " + now + " | walker " + p.blockPosition().toShortString());
                marker = now;
            }
            if (System.nanoTime() - began > LONGEST) {
                bad("out of time in: " + todo.stream().limit(4).map(Step::name).toList());
                end();
                return;
            }
            for (int i = 0; i < 40 && !todo.isEmpty(); i++) {
                Step s = todo.peek();
                boolean done;
                try {
                    done = s.done.getAsBoolean();
                } catch (RuntimeException e) {
                    Worldkeepers.LOG.error("PLAY step {}", s.name, e);
                    bad(s.name + ": " + e + " at " + Arrays.stream(e.getStackTrace()).filter(x -> x.getClassName().startsWith("dev.worldkeepers")).findFirst().orElse(null));
                    done = true;
                }
                if (!done && ++age > s.most) {
                    bad(s.name + ": does not end, player at " + p.blockPosition().toShortString());
                    done = true;
                }
                if (done) {
                    todo.poll();
                    age = 0;
                }
                for (int k = fresh.size() - 1; k >= 0; k--) todo.push(fresh.get(k));
                fresh = new ArrayList<>();
                if (!done) break;
            }
            if (todo.isEmpty()) end();
            else b.live();
        }

        void end() {
            over = true;
            say("visits " + visits + ", deaths " + b.deaths + ", health lost " + Math.round(b.lost) + ", meals " + b.meals + ", jumps in fights " + b.jumps);
            say("crafted " + crafted.size() + ": " + crafted);
            say("handed over " + handed);
            say("result: " + found.size() + " found");
            for (String f : found) Worldkeepers.LOG.info("PLAY {} RESULT {}", ns, f);
            p.server.getPlayerList().remove(p);
        }

        // ------------------------------------------------------------ places

        ServerLevel level() {
            return p.serverLevel();
        }

        /** The arrival every player has: Travel, with its safe landing. */
        void warp(String where, Runnable then) {
            run("warp", () -> WorldSystem.warp(p, where));
            step("arrival in " + where, 60000, () -> {
                LockSupport.parkNanos(2_000_000);
                return !WorldSystem.travels(p);
            });
            pause(10);
            run("there", then);
        }

        final Set<Long> held = new HashSet<>();

        /** Loads the land of a box, and lets go of the one before. */
        void load(BoundingBox a) {
            ServerLevel l = level();
            Set<Long> want = new HashSet<>();
            for (int x = (a.minX() >> 4) - 1; x <= (a.maxX() >> 4) + 1; x++) for (int z = (a.minZ() >> 4) - 1; z <= (a.maxZ() >> 4) + 1; z++) {
                want.add(ChunkPos.asLong(x, z));
                if (mirror() > 0) want.add(ChunkPos.asLong(x + (dreams(a.minX()) ? -1 : 1) * (mirror() >> 4), z));
            }
            run("load", () -> {
                for (long c : held) if (!want.contains(c)) l.setChunkForced(ChunkPos.getX(c), ChunkPos.getZ(c), false);
                for (long c : want) l.setChunkForced(ChunkPos.getX(c), ChunkPos.getZ(c), true);
                held.clear();
                held.addAll(want);
            });
            step("land at " + a.getCenter().toShortString(), 60000, () -> {
                LockSupport.parkNanos(2_000_000);
                return want.stream().allMatch(c -> l.getChunkSource().getChunkNow(ChunkPos.getX(c), ChunkPos.getZ(c)) != null);
            });
        }

        void put(BlockPos at) {
            p.stopRiding();
            p.setDeltaMovement(Vec3.ZERO);
            p.resetFallDistance();
            p.teleportTo(level(), at.getX() + .5, at.getY() + low(at), at.getZ() + .5, p.getYRot(), 0);
        }

        double low(BlockPos at) {
            var s = level().getBlockState(at).getCollisionShape(level(), at);
            return s.isEmpty() || door(level().getBlockState(at)) ? 0 : s.max(Direction.Axis.Y);
        }

        /** Travels to a place: loads it and stands next to it. The way over land itself is not walked. */
        void go(BlockPos at) {
            load(new BoundingBox(at).inflatedBy(16));
            run("go", () -> {
                BlockPos to = near(at, 6);
                put(to == null ? at : to);
            });
            pause(3);
        }

        /** Where one stands outside at x, z. Under a roof of rock: the floor nearest to that height. */
        BlockPos ground(int x, int y, int z) {
            BlockPos top = new BlockPos(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (top.getY() < y + 60) return top;
            for (int i = 0; i < 40; i++) for (int s : new int[]{1, -1}) if (stands(top.atY(y + i * s)) && !swims(top.atY(y + i * s))) return top.atY(y + i * s);
            return top.atY(y);
        }

        BlockPos near(BlockPos at, int far) {
            return BlockPos.withinManhattanStream(at, far, 4, far).map(BlockPos::immutable).filter(this::stands).min(Comparator.comparingDouble(q -> q.distSqr(at))).orElse(null);
        }

        // ------------------------------------------------------------ walking

        boolean door(BlockState s) {
            return s.getBlock() instanceof DoorBlock && !s.is(Blocks.IRON_DOOR) || s.getBlock() instanceof FenceGateBlock;
        }

        boolean free(BlockPos q) {
            BlockState s = level().getBlockState(q);
            return door(s) || s.is(net.minecraft.tags.BlockTags.CLIMBABLE) || !s.getFluidState().is(FluidTags.LAVA) && s.getCollisionShape(level(), q).isEmpty();
        }

        boolean swims(BlockPos q) {
            BlockState s = level().getBlockState(q);
            return s.is(net.minecraft.tags.BlockTags.CLIMBABLE) || s.getFluidState().is(FluidTags.WATER) && free(q);
        }

        boolean stands(BlockPos q) {
            if (!free(q.above())) return false;
            if (swims(q)) return true;
            if (!free(q)) return low(q) <= .5625;
            BlockPos u = q.below();
            return level().getBlockState(u).is(net.minecraft.tags.BlockTags.CLIMBABLE) || !free(u) && low(u) > .5625;
        }

        int mirror() {
            return WorldSystem.mirror(Worldkeepers.ns(level()));
        }

        boolean dreams(int x) {
            return mirror() > 0 && x > mirror() / 2;
        }

        /** What the player has made, here or in a world before. */
        boolean owns(String id) {
            String w = id.substring(0, id.indexOf(':'));
            return has(id) > 0 || made.contains(id) || !w.equals(ns) && Design.layer(w) < Design.layer(ns);
        }

        final Set<String> made = new HashSet<>();

        /** How many blocks high one jumps. */
        int high() {
            boolean springs = owns("borrowed_moon:moon_springs");
            return Worldkeepers.ns(level()).equals("borrowed_moon") ? springs ? 12 : 4 : springs ? 3 : 1;
        }

        /** Every spot one can walk, climb, jump, swim, glide or dream to, with the spot before it. */
        Map<BlockPos, BlockPos> reach(BlockPos from, BoundingBox in) {
            Map<BlockPos, BlockPos> way = new HashMap<>();
            Deque<BlockPos> open = new ArrayDeque<>(List.of(from));
            way.put(from, from);
            int high = high(), wide = high > 1 ? 6 : 3, drop = owns("firstmark:glider") || high > 3 ? 200 : 6, m = owns("sleeping_kingdom:dream_lantern") ? mirror() : 0;
            while (!open.isEmpty() && way.size() < 250_000) {
                BlockPos q = open.poll();
                List<BlockPos> to = new ArrayList<>();
                if (swims(q)) to.addAll(List.of(q.above(), q.below()));
                else if (swims(q.below())) to.add(q.below());
                int up = 0;
                while (up < high && free(q.above(up + 2))) up++;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos a = q.relative(d);
                    for (int i = 1; i <= up; i++) to.add(a.above(i));
                    to.add(a);
                    if (!free(a) && low(a) > .5625 || !free(a.above())) continue;
                    fall(to, a, drop, in);
                    // A jump over a gap.
                    if (up > 0 && free(a.above(2))) for (int far = 2; far <= wide; far++) {
                        BlockPos c = q.relative(d, far);
                        to.add(c);
                        if (far == 2) to.add(c.above());
                        if (!free(c) || !free(c.above()) || !free(c.above(2))) break;
                    }
                }
                if (m > 0) {
                    BlockPos o = q.east(dreams(q.getX()) ? -m : m);
                    if (!free(o)) o = o.above();
                    if (free(o) && free(o.above())) {
                        to.add(o);
                        fall(to, o, drop, in);
                    }
                }
                for (BlockPos n : to) if (inside(in, n) && !way.containsKey(n) && stands(n)) {
                    way.put(n, q);
                    open.add(n);
                }
            }
            return way;
        }

        boolean inside(BoundingBox in, BlockPos q) {
            return in.isInside(q) || dreams(q.getX()) && in.isInside(q.west(mirror()));
        }

        void fall(List<BlockPos> to, BlockPos a, int most, BoundingBox in) {
            BlockPos down = a.below();
            for (int i = 0; i < most && down.getY() >= in.minY() && !stands(down.above()); i++, down = down.below()) to.add(down);
        }

        /** Spots one gets to with a thing out of the bag, and with which. */
        final Map<BlockPos, String> with = new HashMap<>();

        /** Goes on where feet do not: lifts and moving loads, the hook, the glider, wings. True when somebody can click it then. */
        boolean extend(Map<BlockPos, BlockPos> way, Spread.Spot s, BoundingBox in, BlockPos goal) {
            if (beside(way, goal) != null) return true;
            Map<String, BlockPos> marks = new HashMap<>();
            s.marks().forEach(m -> marks.put(m.key(), m.at()));
            for (boolean more = true; more; ) {
                more = false;
                for (var e : marks.entrySet()) for (String[] x : new String[][]{{"_a_", "_b_"}, {"_from", "_to"}, {"own:bridge", "own:island"}, {"own:lift_foot", "down"}}) {
                    if (!e.getKey().contains(x[0])) continue;
                    BlockPos one = e.getValue(), two = marks.get(e.getKey().replace(x[0], x[1]));
                    if (two == null) continue;
                    for (int i = 0; i < 2; i++) more |= bind(way, in, i == 0 ? one : two, i == 0 ? two : one, e.getKey().substring(4).replaceAll("_?\\d+$", ""));
                }
            }
            boolean hook = owns("workshop:grappling_hook"), wings = owns("false_heaven:sky_wings"), glide = owns("firstmark:glider");
            Set<BlockPos> tried = new HashSet<>();
            for (int hop = 0; hop < 16 && beside(way, goal) == null && (hook || wings || glide); hop++) {
                List<BlockPos> from = new ArrayList<>();
                way.keySet().stream().filter(q -> tried.stream().noneMatch(o -> o.closerThan(q, 5)) && dreams(q.getX()) == dreams(goal.getX())).sorted(Comparator.comparingDouble(q -> q.distSqr(goal))).limit(20000).forEach(q -> {
                    if (from.size() < 5 && from.stream().noneMatch(o -> o.closerThan(q, 5))) from.add(q);
                });
                BlockPos best = null, start = null;
                for (BlockPos a : from) {
                    tried.add(a);
                    Vec3 eye = Vec3.atBottomCenterOf(a).add(0, 1.62, 0);
                    double had = Math.sqrt(a.distSqr(goal)) - 1.5;
                    List<BlockPos> can = new ArrayList<>();
                    // From inside only to other places inside, or all the land outside comes first.
                    boolean in2 = s.rooms().stream().anyMatch(o -> o.box().isInside(a));
                    for (BlockPos q : BlockPos.betweenClosed(a.offset(-36, -36, -36), a.offset(36, 36, 36))) {
                        double far = q.distSqr(goal);
                        if ((far < had * had || Math.abs(q.getY() - goal.getY()) < Math.abs(a.getY() - goal.getY()) - 3) && inside(in, q) && (!in2 || s.rooms().stream().anyMatch(o -> o.box().isInside(q))) && !way.containsKey(q) && (hook || wings || a.getY() - q.getY() > 3 + Math.sqrt(q.distSqr(a)) / 7) && stands(q)) can.add(q.immutable());
                    }
                    can.sort(Comparator.comparingDouble(q -> q.distSqr(goal)));
                    best = can.stream().limit(4000).filter(q -> sees(eye, Vec3.atBottomCenterOf(q).add(0, .6, 0)) || hook && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> free(q.below().relative(d)) && sees(eye, q.below().relative(d).getCenter()))).findFirst().orElse(null);
                    start = a;
                    if (best != null) break;
                }
                // Nobody gets up from here. Perhaps from a spot farther away.
                if (best == null) continue;
                join(way, in, start, best, hook ? "Grappling Hook" : wings ? "Sky Wings" : "Paper Glider");
            }
            return beside(way, goal) != null;
        }

        boolean sees(Vec3 eye, Vec3 at) {
            return level().clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
        }

        boolean bind(Map<BlockPos, BlockPos> way, BoundingBox in, BlockPos one, BlockPos two, String tool) {
            BlockPos a = BlockPos.withinManhattanStream(one, 5, 4, 5).filter(way::containsKey).map(BlockPos::immutable).findFirst().orElse(null), b = near(two, 5);
            if (a == null || b == null || way.containsKey(b)) return false;
            join(way, in, a, b, tool);
            return true;
        }

        void join(Map<BlockPos, BlockPos> way, BoundingBox in, BlockPos a, BlockPos b, String tool) {
            reach(b, in).forEach(way::putIfAbsent);
            way.put(b, a);
            with.put(b, tool);
        }

        String where = "";
        final Set<String> used = new HashSet<>();

        void used(String tool) {
            if (used.add(tool + where)) say("USED " + tool + " in " + where);
        }

        List<BlockPos> path(Map<BlockPos, BlockPos> way, BlockPos to) {
            LinkedList<BlockPos> out = new LinkedList<>();
            for (BlockPos q = to; ; q = way.get(q)) {
                out.addFirst(q);
                if (way.get(q).equals(q)) return out;
            }
        }

        final Map<String, Integer> counted = new HashMap<>();
        final Set<String> uncounted = new HashSet<>();
        final Map<UUID, Integer> tired = new HashMap<>();

        /** At the speed of a run. Whoever attacks on the way is fought first. */
        void walk(List<BlockPos> path) {
            for (int k = 1; k < path.size(); k++) {
                BlockPos a = path.get(k - 1), c = path.get(k);
                if (Math.abs(a.getX() - c.getX()) > 1000) used("Dream Lantern");
                else if (with.containsKey(c) && !a.closerThan(c, 4)) used(with.get(c));
                else if (a.getY() - c.getY() > 6) used("Paper Glider");
                else if (c.getY() - a.getY() > 4) used("Moon Springs");
            }
            int[] i = {0, 0};
            step("walk", 60 + path.size() * 3 + 12000, () -> {
                WkMob foe = b.foe(5);
                if (foe != null && tired.merge(foe.getUUID(), 1, Integer::sum) < 500) {
                    arm();
                    b.fight(foe);
                    return false;
                }
                if (++i[1] % 3 != 0) return false;
                if (i[0] >= path.size()) return true;
                put(path.get(i[0]++));
                return i[0] >= path.size();
            });
        }

        /** The spot from which a block can be clicked, or null. */
        BlockPos beside(Map<BlockPos, BlockPos> way, BlockPos at) {
            Vec3 mid = at.getCenter();
            return BlockPos.withinManhattanStream(at, 3, 3, 3).filter(way::containsKey).map(BlockPos::immutable).filter(q -> {
                Vec3 eye = Vec3.atBottomCenterOf(q).add(0, 1.62, 0);
                if (eye.distanceTo(mid) > 4.4) return false;
                BlockHitResult hit = level().clip(new ClipContext(eye, mid, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
                return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().closerThan(at, 1.1);
            }).min(Comparator.comparingDouble(q -> q.distSqr(at))).orElse(null);
        }

        void look(Vec3 at) {
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
        }

        void click(BlockPos at) {
            look(at.getCenter());
            p.gameMode.useItemOn(p, level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(at.getCenter(), p.getDirection().getOpposite(), at, false));
        }

        static String id(BlockState s) {
            return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
        }

        // ------------------------------------------------------------ the bag

        static Item item(String id) {
            return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        }

        static String id(ItemStack s) {
            return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        }

        int has(String id) {
            return (BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id)) ? p.getInventory().countItem(item(id)) : 0) + box.getOrDefault(id, 0);
        }

        /** The chest at home: what stacks and is not needed now does not fill the bag. */
        void stow(Set<String> keep) {
            for (int i = 0; i < 36; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.isEmpty() || i == p.getInventory().selected || keep.contains(id(s)) || s.has(DataComponents.FOOD) && s.getItem() != Items.WHEAT && s.getComponentsPatch().isEmpty() && raw(id(s)) == null || ToolSteps.Kind.of(s) != null || s.getItem() instanceof dev.worldkeepers.combat.Weapon && (Sets.worldOf(s).equals(ns) || Sets.level(p, ns, "weapon") == 0) || Sets.worldOf(s).equals(ns) || id(s).matches("firstmark:purse|museum:stop_watch|minecraft:torch") || Marks.worth(s) > 0) continue;
                if (s.getComponentsPatch().isEmpty()) box.merge(id(s), s.getCount(), Integer::sum);
                p.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }

        void out(String id, int n) {
            if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))) return;
            int more = Math.min(n - p.getInventory().countItem(item(id)), box.getOrDefault(id, 0));
            if (more <= 0) return;
            box.merge(id, -more, Integer::sum);
            StorySystem.give(p, StorySystem.stack(id + "*" + more));
        }

        void hand(String id, int n) {
            if (n <= 0) return;
            handed.merge(id, n, Integer::sum);
            // Into the chest at home: a full bag would drop it.
            box.merge(id, n, Integer::sum);
        }

        void take(String id, int n) {
            Item what = item(id);
            int got = what == Items.AIR ? 0 : p.getInventory().clearOrCountMatchingItems(s -> s.is(what), n, p.inventoryMenu.getCraftSlots());
            if (got < n) box.merge(id, got - n, Integer::sum);
        }

        /** A right click with a thing in the hand. */
        void use(String id) {
            hold(id);
            p.gameMode.useItem(p, level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        }

        void arm() {
            if (p.getMainHandItem().getItem() instanceof dev.worldkeepers.combat.Weapon) return;
            int best = -1, level = -1;
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).getItem() instanceof dev.worldkeepers.combat.Weapon && SkillProbe.type(p.getInventory().getItem(i)).equals("sword")) {
                String of = Sets.worldOf(p.getInventory().getItem(i));
                int l = of.isEmpty() ? 0 : of.equals(ns) ? 1000 : 10 + (int) (10 * Design.layer(of));
                if (l > level) {
                    level = l;
                    best = i;
                }
            }
            if (best >= 0) swap(best);
        }

        void swap(int slot) {
            ItemStack now = p.getMainHandItem();
            p.setItemInHand(InteractionHand.MAIN_HAND, p.getInventory().getItem(slot));
            p.getInventory().setItem(slot, now);
        }

        void hold(String id) {
            out(id, 1);
            for (int i = 0; i < 36; i++) if (id(p.getInventory().getItem(i)).equals(id)) {
                if (i != p.getInventory().selected) swap(i);
                return;
            }
            bad("not in the bag: " + id);
        }

        void wear() {
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).getItem() instanceof ArmorItem a && Sets.worldOf(p.getInventory().getItem(i)).equals(ns)) {
                EquipmentSlot s = a.getEquipmentSlot();
                ItemStack old = p.getItemBySlot(s);
                p.setItemSlot(s, p.getInventory().getItem(i));
                p.getInventory().setItem(i, ItemStack.EMPTY);
                if (!old.isEmpty() && !Sets.worldOf(old).isEmpty()) p.getInventory().add(old);
            }
        }

        // ------------------------------------------------------------ making

        JsonObject recipe(String id) {
            for (var g : Design.section("gates").entrySet()) for (JsonObject r : Content.objects(g.getValue().getAsJsonObject(), "recipes")) if (Content.str(r, "out", "").equals(id)) return r;
            for (String w : Design.section("worlds").keySet()) {
                for (JsonObject r : Content.objects(Design.world(w), "recipes")) if (Content.str(r, "out", "").equals(id)) return r;
                for (JsonElement e : Content.list(Design.section("weapons"), w)) if (Content.str(e.getAsJsonArray().get(2).getAsJsonObject(), "out", "").equals(id)) return e.getAsJsonArray().get(2).getAsJsonObject();
                if (w.equals(ns)) return null;
            }
            return null;
        }

        JsonObject raw(String id) {
            for (String w : Design.section("worlds").keySet()) for (JsonObject r : Content.objects(Design.world(w), "raws")) if (Content.str(r, "id", "").equals(id)) return r;
            return null;
        }

        Map<String, Integer> ins(JsonObject r) {
            Map<String, Integer> out = new LinkedHashMap<>();
            for (JsonElement e : Content.list(r, "ins")) out.merge(e.getAsJsonArray().get(0).getAsString(), e.getAsJsonArray().get(1).getAsInt(), Integer::sum);
            return out;
        }

        /** Gets so many of a thing the way the plan says: makes it, or gathers it. */
        void need(String id, int n) {
            run("need " + id, () -> {
                int miss = n - has(id);
                if (miss <= 0) return;
                boolean away = !Worldkeepers.ns(level()).equals(ns);
                JsonObject r = recipe(id), raw = raw(id);
                if (r != null && raw == null) {
                    make(r, (miss + Content.integer(r, "n", 1) - 1) / Content.integer(r, "n", 1), 0);
                } else if (away) hand(id, miss);
                else if (id.equals("create:honey")) {
                    // An Item Drain makes it out of bottles.
                    need("minecraft:honey_bottle", miss);
                    run("drain", () -> {
                        take("minecraft:honey_bottle", miss);
                        box.merge(id, miss, Integer::sum);
                    });
                }
                else if (lies(id) instanceof String at && visits.getOrDefault(at, 0) < 3) {
                    visit(at);
                    need(id, n);
                }
                else if (raw != null && id.startsWith(ns)) gather(raw, n);
                else if (raw != null && Content.str(raw, "id", "").startsWith("minecraft") && ns.equals("firstmark")) gather(raw, n);
                else hand(id, miss);
            });
        }

        /** The small place or dungeon of this world that has such a thing in its chests, though it is no thing of the plan. */
        String lies(String id) {
            if (raw(id) != null) return null;
            return Content.objects(Content.file(ns), "goods").stream().filter(g -> Content.obj(g, "chests").has(id) || Content.obj(g, "heaps").has(id)).map(g -> Content.str(g, "id", "")).findFirst().orElse(null);
        }

        void make(JsonObject r, int times, int tries) {
            ins(r).forEach((id, k) -> need(id, k * times));
            run("make", () -> {
                String out = Content.str(r, "out", "");
                Map<String, Integer> all = ins(r);
                List<String> none = all.entrySet().stream().filter(e -> has(e.getKey()) < e.getValue() * times).map(Map.Entry::getKey).toList();
                if (!none.isEmpty() && tries < 4) {
                    make(r, times, tries + 1);
                    return;
                }
                none.forEach(i -> {
                    bad(out + ": " + i + " runs out while it is made");
                    hand(i, all.get(i) * times);
                });
                stow(all.keySet());
                all.forEach((id, k) -> out(id, k * times));
                for (int i = 0; i < times; i++) if (!once(r)) break;
            });
        }

        static final Map<String, String> WAYS = new HashMap<>(Map.of("smelt", "minecraft:smelting", "blast", "minecraft:blasting", "smoke", "minecraft:smoking", "cook", "farmersdelight:cooking", "cut", "farmersdelight:cutting", "bigcraft", "create:mechanical_crafting", "assembly", "create:sequenced_assembly"));

        static {
            // As in tools/bridge.py, SIMPLE.
            String all = "mill=milling wash=splashing haunt=haunting polish=sandpaper_polishing crush=crushing press=pressing saw=cutting mix=mixing heat=mixing superheat=mixing compact=compacting deploy=deploying fill=filling drain=emptying";
            for (String s : all.split(" ")) WAYS.put(s.split("=")[0], "create:" + s.split("=")[1]);
        }

        /** The file of this recipe: made out of the plan, so it is enough that the machine has read it. */
        static boolean named(ResourceLocation id, String out) {
            return Design.section("worlds").has(id.getNamespace()) && (out + "|" + out.replace(':', '_')).matches("(.*[:|])?\\Q" + id.getPath().replaceAll("_\\d+$", "") + "\\E([|].*)?|.*\\Q" + id.getPath() + "\\E");
        }

        /** A machine that knows two things to make of one takes the first. */
        void clash(String type, JsonObject r) {
            if (!Content.str(r, "how", "").matches("mill|wash|haunt|polish|press|saw|crush|smelt|blast|smoke|cut") || !asked.add(Content.str(r, "out", ""))) return;
            ItemStack in = new ItemStack(item(ins(r).keySet().iterator().next()));
            for (RecipeHolder<?> h : level().getRecipeManager().getRecipes()) {
                if (!BuiltInRegistries.RECIPE_TYPE.getKey(h.value().getType()).toString().equals(type) || h.value().getIngredients().isEmpty() || !h.value().getIngredients().getFirst().test(in)) continue;
                ItemStack out = h.value().getResultItem(level().registryAccess());
                if (!out.is(item(Content.str(r, "out", "")))) bad(type + " makes two things of " + in + ": " + Content.str(r, "out", "") + " and " + out + " (" + h.id() + ")");
            }
        }

        final Set<String> asked = new HashSet<>();
        final Map<String, Integer> often = new HashMap<>();

        /** One time, with exactly the things of the plan: at a real crafting table, or as a recipe that machine knows. */
        boolean once(JsonObject r) {
            String how = Content.str(r, "how", ""), out = Content.str(r, "out", "");
            int n = Content.integer(r, "n", 1), had = p.getInventory().countItem(item(out));
            if (how.equals("craft") || how.equals("loose")) {
                CraftingMenu menu = new CraftingMenu(1, p.getInventory(), ContainerLevelAccess.create(level(), p.blockPosition()));
                p.containerMenu = menu;
                List<String> cells = new ArrayList<>(Collections.nCopies(9, ""));
                if (how.equals("craft")) {
                    List<String> grid = Content.strings(r, "grid");
                    for (int y = 0; y < grid.size(); y++) for (int x = 0; x < grid.get(y).length(); x++) if (grid.get(y).charAt(x) != ' ') cells.set(y * 3 + x, Content.str(Content.obj(r, "key"), "" + grid.get(y).charAt(x), ""));
                } else {
                    int i = 0;
                    for (var e : ins(r).entrySet()) for (int k = 0; k < e.getValue(); k++) cells.set(i++, e.getKey());
                }
                for (int i = 0; i < 9; i++) if (!cells.get(i).isEmpty()) {
                    Item what = item(cells.get(i));
                    if (p.getInventory().clearOrCountMatchingItems(s -> s.is(what), 1, p.inventoryMenu.getCraftSlots()) < 1) {
                        bad(out + ": not enough " + cells.get(i));
                        break;
                    }
                    menu.getSlot(i + 1).set(new ItemStack(what));
                }
                ItemStack made = menu.getSlot(0).getItem().copy();
                if (!made.is(item(out)) || made.getCount() != n) {
                    bad("crafting " + cells + " gives " + made + " and not " + n + " " + out);
                    p.closeContainer();
                    hand(out, n);
                    return false;
                }
                menu.clicked(0, 0, ClickType.QUICK_MOVE, p);
                p.closeContainer();
                if (p.getInventory().countItem(item(out)) < had + n) {
                    bad(out + " does not come out of the crafting table, bag full: " + (p.getInventory().getFreeSlot() < 0));
                    return false;
                }
            } else {
                String type = WAYS.get(how);
                RecipeHolder<?> real = level().getRecipeManager().getRecipes().stream().filter(h -> BuiltInRegistries.RECIPE_TYPE.getKey(h.value().getType()).toString().equals(type) && (named(h.id(), out) || fits(h.value(), r))).findFirst().orElse(null);
                if (real == null) bad("no recipe " + how + " (" + type + ") " + ins(r) + " to " + n + " " + out);
                else warm(real.value(), out);
                if (real != null) clash(type, r);
                for (var e : ins(r).entrySet()) take(e.getKey(), e.getValue());
                box.merge(out, n, Integer::sum);
                out(out, 1);
            }
            crafted.add(out);
            made.add(out);
            return true;
        }

        boolean fits(Recipe<?> real, JsonObject r) {
            ItemStack out = real.getResultItem(level().registryAccess());
            if (!out.is(item(Content.str(r, "out", ""))) || out.getCount() != Content.integer(r, "n", 1)) return false;
            List<Ingredient> left = new ArrayList<>(real.getIngredients().stream().filter(i -> !i.isEmpty()).toList());
            for (var e : ins(r).entrySet()) for (int k = 0; k < e.getValue(); k++) {
                ItemStack s = new ItemStack(item(e.getKey()));
                Ingredient one = left.stream().filter(i -> i.test(s)).findFirst().orElse(null);
                if (one == null) return false;
                left.remove(one);
            }
            return left.isEmpty();
        }

        void warm(Recipe<?> r, String out) {
            try {
                Object heat = r.getClass().getMethod("getRequiredHeat").invoke(r);
                if (!heat.toString().equals("NONE")) say(out + " needs heat " + heat);
            } catch (ReflectiveOperationException e) {
                // No recipe of Create.
            }
        }

        // ------------------------------------------------------------ gathering

        void gather(JsonObject raw, int n) {
            String id = Content.str(raw, "id", ""), where = Content.str(raw, "where", "");
            switch (Content.str(raw, "kind", "")) {
                case "drop" -> hunt(id, n);
                case "ore", "crop", "plant" -> {
                    if (Content.strings(raw, "need").stream().anyMatch(k -> k.contains("seed"))) {
                        if (planted.add(id)) say("NOTE " + id + " has to be planted, handed over");
                        hand(id, n - has(id));
                    } else dig(id, where, n);
                }
                case "loot", "miniboss", "scavenge" -> {
                    if (visits.getOrDefault(where, 0) >= 3) {
                        bad(id + ": " + has(id) + " after 3 visits of " + where + ", " + n + " needed");
                        hand(id, n - has(id));
                        return;
                    }
                    if (visits.containsKey(where)) say(id + ": one visit of " + where + " is not enough, " + has(id) + " of " + n);
                    visit(where);
                    need(id, n);
                }
                case "boss" -> {
                    bad(id + ": the final boss is needed again, " + has(id) + " of " + n);
                    hand(id, n - has(id));
                }
                default -> hand(id, n - has(id));
            }
        }

        final Set<String> planted = new HashSet<>();

        /** Three real kills show that it comes, the rest is handed over. */
        void hunt(String id, int n) {
            String who = Content.objects(Content.file(ns), "mobs").stream().filter(m -> Content.list(m, "drops").asList().stream().anyMatch(d -> d.getAsJsonArray().get(0).getAsString().equals(id))).map(m -> Content.str(m, "id", "")).findFirst().orElse("");
            if (who.isEmpty()) {
                bad("nobody drops " + id);
                hand(id, n - has(id));
                return;
            }
            stow(Set.of());
            int before = has(id);
            wild();
            for (int i = 0; i < 10; i++) {
                int k = i;
                run("next " + who, () -> {
                    if (k < 3 || has(id) == before) kill(who, 6);
                });
            }
            run("rest", () -> {
                if (has(id) == before) bad("ten " + who + " dropped no " + id);
                if (has(id) < n) hand(id, n - has(id));
            });
        }

        /** Open land outside the town: near a Waystation no enemy stays. */
        void wild() {
            run("out of the town", () -> {
                BlockPos spawn = Gate.spawn(level());
                if (p.blockPosition().closerThan(out, 24) && !Waystations.safe(level(), p.blockPosition())) return;
                boolean[] there = {false};
                for (int i = 0; i < 12; i++) {
                    int x = spawn.getX() + (int) (Math.cos(i * Math.PI / 6 + .3) * 150), z = spawn.getZ() + (int) (Math.sin(i * Math.PI / 6 + .3) * 150);
                    run("open land", () -> {
                        if (there[0]) return;
                        load(new BoundingBox(x, 0, z, x, 0, z).inflatedBy(24));
                        run("is it flat", () -> {
                            BlockPos q = ground(x, spawn.getY(), z);
                            if (!stands(q) || swims(q) || Waystations.safe(level(), q)) return;
                            if (Stream.of(q.offset(6, 0, 0), q.offset(-6, 0, 0), q.offset(0, 0, 6), q.offset(0, 0, -6)).anyMatch(o -> Math.abs(ground(o.getX(), q.getY(), o.getZ()).getY() - q.getY()) > 2)) return;
                            there[0] = true;
                            out = q;
                            put(q);
                        });
                    });
                }
                run("found", () -> {
                    if (!there[0]) bad("no flat land around the town to fight on");
                    else if (met.isEmpty()) {
                        met.addAll(b.comes());
                        say("COMES at " + p.blockPosition().toShortString() + ", time " + level().getDayTime() + ": " + met);
                    }
                });
            });
        }

        BlockPos out = new BlockPos(0, -1000, 0);
        final Set<String> met = new TreeSet<>();

        void kill(String who, int far) {
            WkMob[] m = {null};
            Map<String, Integer> had = new TreeMap<>();
            run("meet", () -> {
                arm();
                p.getInventory().items.forEach(s -> had.merge(id(s), s.getCount(), Integer::sum));
                BlockPos at = near(p.blockPosition().offset(far, 0, 0), 5);
                m[0] = MobSystem.spawn(level(), who, at == null ? p.blockPosition() : at);
                if (m[0] == null) bad(who + " cannot be there");
            });
            int[] n = {0, 0};
            int deaths = b.deaths;
            float[] least = {1};
            int[] told = {counted.getOrDefault(who, 0)};
            step("fight " + who, 4000, () -> {
                if (m[0] != null && m[0].isAlive()) least[0] = Math.min(least[0], m[0].getHealth() / m[0].getMaxHealth());
                if (m[0] == null || !m[0].isAlive()) return ++n[0] > 25;
                // Somewhere it cannot be seen: a person goes on to the next one.
                if (++n[1] % 1200 == 0 && least[0] == 1) {
                    say("NOTE cannot get at " + Brawl.scene(m[0], p));
                    m[0].teleportTo(p.getX(), p.getY(), p.getZ());
                }
                arm();
                b.fight(m[0]);
                return false;
            });
            run("pick up", () -> {
                for (ItemEntity e : level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(14))) {
                    e.setNoPickUpDelay();
                    e.playerTouch(p);
                }
                if (m[0] != null && m[0].getRemovalReason() != net.minecraft.world.entity.Entity.RemovalReason.KILLED) bad(who + " was not killed: " + m[0].getRemovalReason() + ", " + Brawl.scene(m[0], p) + " in " + level().getBlockState(m[0].blockPosition()));
                else if (m[0] != null && counted.getOrDefault(who, 0) == told[0]) {
                    if (uncounted.add(who)) bad(who + (least[0] == 1 ? " fell to the first hit" : " was beaten") + " and counts for no quest, last hurt by " + (m[0].getLastDamageSource() == null ? null : m[0].getLastDamageSource().type().msgId() + " of " + m[0].getLastDamageSource().getEntity()) + ", " + Brawl.scene(m[0], p));
                } else if (m[0] != null) say("killed " + who + " in " + n[1] / 20 + " s by " + (m[0].getLastDamageSource() == null ? null : m[0].getLastDamageSource().type().msgId()) + ", got " + p.getInventory().items.stream().filter(s -> !s.isEmpty() && p.getInventory().countItem(s.getItem()) > had.getOrDefault(id(s), 0)).map(s -> id(s) + " " + (p.getInventory().countItem(s.getItem()) - had.getOrDefault(id(s), 0))).distinct().toList());
                if (m[0] != null) m[0].discard();
                if (b.deaths > deaths) say(who + ": " + (b.deaths - deaths) + " deaths");
            });
        }

        Set<Block> blocks(String id) {
            Set<Block> out = new HashSet<>();
            for (JsonObject o : Content.objects(Content.file(id.substring(0, id.indexOf(':'))), "blocks")) {
                String drops = Content.str(o, "drops", ""), own = Content.str(o, "id", "");
                if (drops.equals(id) || drops.equals("self") && own.equals(id)) out.add(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(own)));
            }
            String path = id.substring(id.indexOf(':') + 1), ore = path.replace("raw_", "") + "_ore";
            for (String s : List.of(path, ore, "deepslate_" + ore)) BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id.substring(0, id.indexOf(':') + 1) + s)).filter(x -> x != Blocks.AIR).ifPresent(out::add);
            return out;
        }

        /** Looks for the block in the land, breaks some with the real tool. The rest is handed over. */
        void dig(String id, String where, int n) {
            Set<Block> what = blocks(id);
            int before = has(id);
            if (what.isEmpty()) {
                bad("no block gives " + id);
                hand(id, n - before);
                return;
            }
            stow(Set.of());
            BlockPos start = p.blockPosition();
            BlockPos[] at = {null};
            List<BlockPos> tries = new ArrayList<>(List.of(start));
            Spread.Spot s = where.isEmpty() ? null : Spread.nearest(level(), ns + "/" + where, start, x -> true);
            BlockPos site = where.isEmpty() || s != null ? null : WorldSystem.find(p.server, ns + ":" + where);
            // The gardens of the town.
            if (where.isEmpty()) for (int i = 0; i < 9; i++) tries.add(i + 1, Gate.spawn(level()).offset(i % 3 * 48 - 48, 0, i / 3 * 48 - 48));
            if (s != null) tries.addFirst(s.at());
            if (site != null) tries.addFirst(site);
            for (int r = 160; r <= 640; r += 160) for (int i = 0; i < 8; i++) tries.add(start.offset((int) (Math.cos(i * Math.PI / 4) * r), 0, (int) (Math.sin(i * Math.PI / 4) * r)));
            int[] looked = {0};
            for (BlockPos q : tries) run("look for " + id, () -> {
                if (at[0] != null) return;
                looked[0]++;
                load(new BoundingBox(q).inflatedBy(24));
                run("look", () -> at[0] = seek(what, q));
            });
            run("dig " + id, () -> {
                if (at[0] == null) {
                    bad(id + " grows or lies nowhere within " + tries.size() + " spots around " + start.toShortString() + (where.isEmpty() ? "" : ", should be at " + where));
                    hand(id, n - has(id));
                    return;
                }
                // What falls out in land that has only just loaded is not seen yet.
                int[] n0 = {0};
                step("land wakes up", 210, () -> {
                    if (n0[0]++ == 0) put(Objects.requireNonNullElse(near(at[0], 4), at[0].above()));
                    return level().isPositionEntityTicking(at[0]) || n0[0] > 200;
                });
                for (int i = 0; i < 6; i++) run("dig", () -> {
                    if (has(id) >= n) return;
                    BlockPos q = seek(what, at[0]);
                    if (q == null) return;
                    BlockPos by = near(q, 4);
                    put(by == null ? q.above() : by);
                    BlockState state = level().getBlockState(q);
                    tool(state);
                    if (Content.str(Objects.requireNonNullElse(Content.get("blocks", id(state)), new JsonObject()), "use", "").isEmpty()) {
                        if (state.requiresCorrectToolForDrops() && !p.hasCorrectToolForDrops(state)) bad(p.getMainHandItem() + " is too weak for " + id(state));
                        if (!p.gameMode.destroyBlock(q)) say(id(state) + " at " + q.toShortString() + " cannot be broken");
                    } else click(q);
                    for (ItemEntity e : level().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(q).inflate(5))) {
                        e.setNoPickUpDelay();
                        e.playerTouch(p);
                    }
                });
                run("rest", () -> {
                    if (has(id) == before) bad("free slot " + p.getInventory().getFreeSlot() + ", " + level().getBlockState(at[0]) + ", " + what + " at " + at[0].toShortString() + " gave no " + id);
                    say(id + ": " + (has(id) - before) + " out of the land at " + at[0].toShortString() + ", looked at " + looked[0] + " spots");
                    if (has(id) < n) hand(id, n - has(id));
                });
            });
        }

        void tool(BlockState state) {
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).getDestroySpeed(state) > 1 && ToolSteps.Kind.of(p.getInventory().getItem(i)) != null) {
                if (i != p.getInventory().selected) swap(i);
                return;
            }
            // A weapon breaks no block at all.
            for (int i = 0; i < 36; i++) if (ToolSteps.Kind.of(p.getInventory().getItem(i)) != null) {
                if (i != p.getInventory().selected) swap(i);
                return;
            }
        }

        static boolean young(BlockState s) {
            if (s.getBlock() instanceof CropBlock crop) return !crop.isMaxAge(s);
            for (var x : s.getProperties()) if (x instanceof IntegerProperty n && x.getName().equals("age") && !s.is(Blocks.SUGAR_CANE)) return s.getValue(n) < n.getPossibleValues().stream().mapToInt(i -> i).max().orElse(0);
            return false;
        }

        BlockPos seek(Set<Block> what, BlockPos around) {
            BlockPos best = null;
            for (int cx = (around.getX() >> 4) - 2; cx <= (around.getX() >> 4) + 2; cx++) for (int cz = (around.getZ() >> 4) - 2; cz <= (around.getZ() >> 4) + 2; cz++) {
                var c = level().getChunkSource().getChunkNow(cx, cz);
                if (c == null) continue;
                for (int i = 0; i < c.getSectionsCount(); i++) {
                    if (!c.getSection(i).maybeHas(s -> what.contains(s.getBlock()))) continue;
                    int y0 = c.getSectionYFromSectionIndex(i) << 4;
                    for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                        BlockState s = c.getSection(i).getBlockState(x, y, z);
                        if (!what.contains(s.getBlock()) || young(s)) continue;
                        BlockPos q = new BlockPos((cx << 4) + x, y0 + y, (cz << 4) + z);
                        if (best == null || q.distSqr(around) < best.distSqr(around)) best = q;
                    }
                }
            }
            return best;
        }

        // ------------------------------------------------------------ dungeons and places to search

        /** Places seen, and what was opened there. */
        final Set<BlockPos> been = new HashSet<>(), opened = new HashSet<>();

        void visit(String place) {
            Bosses.Boss boss = Bosses.of(ns + "/" + place);
            if (boss != null && boss.last()) {
                altar(boss);
                return;
            }
            long clock = System.nanoTime();
            Spread.Spot fresh = Spread.nearest(level(), ns + "/" + place, p.blockPosition(), x -> !Dungeons.done(p, x) && !been.contains(x.at()));
            Spread.Spot s = fresh != null ? fresh : Spread.nearest(level(), ns + "/" + place, p.blockPosition(), x -> !Dungeons.done(p, x));
            where = place;
            for (String k : Content.strings(Spread.design(ns + "/" + place), "need")) if (!k.startsWith("beat:")) need(k, 1);
            visits.merge(place, 1, Integer::sum);
            if (s == null) {
                bad(place + ": none of its kind in this world");
                return;
            }
            BlockPos next = Dungeons.next(p, ns + "/" + place);
            if (!s.at().equals(next) && !been.contains(next)) bad(place + ": the map leads to " + next + " and not to " + s.at());
            been.add(s.at());
            say(place + " " + Math.round(Math.sqrt(s.at().distSqr(p.blockPosition()))) + " blocks away at " + s.at().toShortString() + ", " + s.rooms().size() + " rooms, found in " + (System.nanoTime() - clock) / 1_000_000 + " ms");
            BoundingBox area = BoundingBox.encapsulatingBoxes(List.of(s.box(), new BoundingBox(s.at()).inflatedBy(8))).orElseThrow().inflatedBy(4);
            area = new BoundingBox(area.minX(), area.minY(), area.minZ(), area.maxX(), area.maxY() + 12, area.maxZ());
            BoundingBox in = area;
            load(area);
            run("in front of " + place, () -> {
                BlockPos out = ground(s.at().getX(), s.at().getY(), s.at().getZ());
                // On the ground outside, not on a roof.
                BlockPos best = null;
                for (int r = 6; r <= 40 && best == null; r += 3) for (int i = 0; i < 16 && best == null; i++) {
                    int x = s.at().getX() + (int) (Math.cos(i * Math.PI / 8) * r), z = s.at().getZ() + (int) (Math.sin(i * Math.PI / 8) * r);
                    BlockPos q = ground(x, s.at().getY(), z);
                    if (in.isInside(q) && stands(q) && Math.abs(q.getY() - s.at().getY()) <= 3 && s.rooms().stream().noneMatch(o -> o.box().isInside(q))) best = q;
                }
                put(best == null ? out : best);
                // Chests, altars and enemies come up around a player, twice a second.
                pause(25);
                if (s.dungeon() && s.lock()) lock(s, in);
                front = p.blockPosition();
                explore(s, in, boss, new HashSet<>(opened), 0);
            });
            pause(25);
            run("leave " + place, () -> held.forEach(c -> level().setChunkForced(ChunkPos.getX(c), ChunkPos.getZ(c), false)));
            run("free", held::clear);
        }

        void lock(Spread.Spot s, BoundingBox in) {
            run("door of " + s.place(), () -> {
                if (!Dungeons.closed(level(), s)) return;
                Map<BlockPos, BlockPos> way = reach(p.blockPosition(), in);
                extend(way, s, in, s.door());
                BlockPos by = beside(way, s.door());
                BlockPos crank = s.marks().stream().filter(m -> m.key().equals("own:lift_crank")).map(Spread.Mark::at).findFirst().orElse(null);
                if (crank != null && beside(way, crank) != null) {
                    walk(path(way, beside(way, crank)));
                    for (String k : Spread.keys(s.place())) need(k, 1);
                    run("lift", () -> {
                        Spread.keys(s.place()).forEach(k -> out(k, 1));
                        click(crank);
                    });
                    int top = crank.getY();
                    step("ride down", 900, () -> !p.isPassenger() && p.getY() < top - 8);
                    run("down", () -> used("lift"));
                    return;
                }
                if (by == null) {
                    bad(s.place() + ": no way from the land at " + p.blockPosition().toShortString() + " to its door at " + s.door().toShortString() + ", " + way.size() + " spots reached");
                    BlockPos front = near(s.door().relative(s.out(), 2), 3);
                    put(front == null ? s.door().relative(s.out(), 2) : front);
                } else walk(path(way, by));
                for (String k : Spread.keys(s.place())) need(k, 1);
                run("unlock", () -> {
                    BlockPos front = p.blockPosition();
                    Spread.keys(s.place()).forEach(k -> out(k, 1));
                    click(s.door());
                    if (Dungeons.closed(level(), s)) {
                        bad(s.place() + ": the door stays shut with " + Spread.keys(s.place()) + " in the bag, player at " + front.toShortString());
                        Dungeons.open(p, level(), s.door());
                    } else say(s.place() + ": the door opens");
                });
            });
        }

        boolean chest(Spread.Mark m) {
            return m.key().equals("chest") || m.key().startsWith("extra:");
        }

        /** The nearest thing still to do that one can walk to. What stands in the way and can be used is used. The miniboss is last. */
        void explore(Spread.Spot s, BoundingBox in, Bosses.Boss boss, Set<BlockPos> done, int stuck) {
            run("look around in " + s.place(), () -> {
                Map<BlockPos, BlockPos> way = reach(p.blockPosition(), in);
                List<Spread.Mark> left = s.marks().stream().filter(m -> (chest(m) || m.key().equals("search")) && !done.contains(m.at())).toList();
                Spread.Mark best = null;
                BlockPos by = null;
                int least = Integer.MAX_VALUE;
                for (Spread.Mark m : left) {
                    BlockPos q = beside(way, m.at());
                    int far = q == null ? Integer.MAX_VALUE : path(way, q).size();
                    if (far >= least) continue;
                    least = far;
                    best = m;
                    by = q;
                }
                Spread.Mark lair = s.marks().stream().filter(m -> m.key().equals("miniboss")).findFirst().orElse(null);
                if (best != null) {
                    Spread.Mark m = best;
                    done.add(m.at());
                    opened.add(m.at());
                    walk(path(way, by));
                    open(s, m);
                    explore(s, in, boss, done, 0);
                    return;
                }
                BlockPos bed = lair == null || boss == null ? null : BlockPos.withinManhattanStream(lair.at(), 4, 3, 4).filter(way::containsKey).map(BlockPos::immutable).min(Comparator.comparingDouble(q -> q.distSqr(lair.at()))).orElse(null);
                if (!left.isEmpty() || lair != null && boss != null && bed == null) {
                    BlockPos use = null;
                    for (BlockPos q : BlockPos.betweenClosed(in.minX(), in.minY(), in.minZ(), in.maxX(), in.maxY(), in.maxZ())) {
                        JsonObject o = Content.get("blocks", id(level().getBlockState(q)));
                        if (o == null || Content.str(o, "use", "").isEmpty() || id(level().getBlockState(q)).contains("waystation") || done.contains(q) || beside(way, q) == null) continue;
                        use = q.immutable();
                        break;
                    }
                    if (use != null) {
                        BlockPos u = use;
                        done.add(u);
                        walk(path(way, beside(way, u)));
                        run("use", () -> {
                            Content.strings(Spread.design(s.place()), "need").stream().filter(k -> !k.startsWith("beat:")).forEach(k -> out(k, 1));
                            click(u);
                        });
                        pause(5);
                        explore(s, in, boss, done, stuck);
                        return;
                    }
                    // Some shut the doors behind one, and open them when they are beaten.
                    WkMob guard = b.around(24).stream().filter(m -> !beaten.contains(m.getUUID()) && way.containsKey(m.blockPosition())).findFirst().orElse(null);
                    if (guard != null) {
                        beaten.add(guard.getUUID());
                        int[] n = {0};
                        step("fight " + guard.contentId(), 1500, () -> {
                            arm();
                            if (guard.isAlive()) b.fight(guard);
                            return !guard.isAlive() || ++n[0] > 1400;
                        });
                        explore(s, in, boss, done, stuck);
                        return;
                    }
                    boolean more = false;
                    for (Spread.Mark m : left) more |= extend(way, s, in, m.at());
                    if (!more && lair != null && bed == null) more = extend(way, s, in, lair.at());
                    if (more && stuck < 2) {
                        BlockPos to = left.stream().map(m -> beside(way, m.at())).filter(Objects::nonNull).findFirst().orElseGet(() -> beside(way, lair.at()));
                        if (to != null) {
                            walk(path(way, to));
                            Spread.Mark m = left.stream().filter(x -> to.equals(beside(way, x.at()))).findFirst().orElse(null);
                            if (m != null) {
                                done.add(m.at());
                                opened.add(m.at());
                                open(s, m);
                            }
                            explore(s, in, boss, done, m == null ? stuck + 1 : 0);
                            return;
                        }
                    }
                    if (!way.containsKey(front) && !p.blockPosition().closerThan(front, 3) && turned.add(p.blockPosition())) {
                        say("NOTE went back to the entrance of " + s.place() + " from " + p.blockPosition().toShortString() + ", no way back on foot");
                        put(front);
                        explore(s, in, boss, done, stuck);
                        return;
                    }
                    if (stuck == 0 && !left.isEmpty() || bed == null && lair != null && boss != null) {
                        say("ROOMS " + s.place() + " door " + s.door() + " out " + s.out() + ": " + s.rooms().stream().map(o -> o.id().replaceAll(".*:", "") + " " + o.box().minX() + "," + o.box().minY() + "," + o.box().minZ() + " to " + o.box().maxX() + "," + o.box().maxY() + "," + o.box().maxZ() + " reached " + way.keySet().stream().filter(o.box()::isInside).count()).toList());
                        bad(s.place() + "@" + s.at().toShortString() + ": no way from " + p.blockPosition().toShortString() + " (" + way.size() + " spots) to " + Stream.concat(left.stream(), bed == null && lair != null ? Stream.of(lair) : Stream.of()).map(m -> m.key() + " in " + (m.room() < 0 ? "no room" : s.rooms().get(m.room()).id()) + " at " + m.at().toShortString()).toList());
                    }
                    // Helped over, or half of the world would stay unseen.
                    if (!left.isEmpty()) {
                        Spread.Mark m = left.getFirst();
                        done.add(m.at());
                        BlockPos q = near(m.at(), 3), was = p.blockPosition();
                        opened.add(m.at());
                        put(q == null ? m.at().above() : q);
                        pause(25);
                        open(s, m);
                        run("back", () -> put(was));
                        explore(s, in, boss, done, 1);
                        return;
                    }
                }
                if (lair == null || boss == null) return;
                if (bed != null) walk(path(way, bed));
                else run("help", () -> put(Objects.requireNonNullElse(near(lair.at(), 4), lair.at())));
                duel(boss, lair.at());
            });
        }

        /** Where the walker came in, and from where it has gone back there already. */
        BlockPos front = BlockPos.ZERO;
        final Set<BlockPos> turned = new HashSet<>();
        final Set<UUID> beaten = new HashSet<>();

        void open(Spread.Spot s, Spread.Mark m) {
            int[] there = {0};
            step("chest comes up", 80, () -> !level().getBlockState(m.at()).isAir() || ++there[0] > 60);
            if (chest(m)) run("chest", () -> {
                stow(Set.of());
                if (!(p.getMainHandItem().getItem() instanceof dev.worldkeepers.combat.Weapon)) arm();
                click(m.at());
                if (!(p.containerMenu instanceof ChestMenu c)) {
                    bad(s.place() + ": the chest at " + m.at().toShortString() + " does not open, there is " + level().getBlockState(m.at()));
                    return;
                }
                boolean empty = true;
                for (int i = 0; i < 27; i++) {
                    empty &= c.getSlot(i).getItem().isEmpty();
                    c.clicked(i, 0, ClickType.QUICK_MOVE, p);
                }
                if (empty) bad(s.place() + ": the chest at " + m.at().toShortString() + " is empty");
                p.closeContainer();
            });
            else {
                int[] n = {0};
                run("room", () -> stow(Set.of()));
                step("search", 100, () -> {
                    if (n[0]++ % 4 == 0) click(m.at());
                    return n[0] > 56;
                });
                run("searched", () -> {
                    if (Keeper.of(p).sub("searched").getAllKeys().stream().noneMatch(k -> k.endsWith(m.at().toShortString().replace(" ", "")))) bad(s.place() + ": nothing to find in " + level().getBlockState(m.at()) + " at " + m.at().toShortString());
                });
            }
        }

        // ------------------------------------------------------------ bosses

        void duel(Bosses.Boss boss, BlockPos at) {
            Map<String, Integer> had = new HashMap<>();
            int[] n = {0, 0, 0};
            int deaths = b.deaths, jumps = b.jumps, meals = b.meals, wins = Bosses.wins(p, boss.place());
            double lost = b.lost;
            Set<WkMob> all = new LinkedHashSet<>();
            run("before the fight", () -> {
                stow(Set.of());
                wear();
                arm();
                if (p.getInventory().countItem(Items.COOKED_BEEF) < 8) hand("minecraft:cooked_beef", 8);
                out("minecraft:cooked_beef", 8);
                p.setHealth(p.getMaxHealth());
                boss.drops().forEach(d -> had.put(id(d), has(id(d))));
            });
            step("fight with " + boss.name(), 14000, () -> {
                n[0]++;
                all.addAll(level().getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(at).inflate(boss.last() ? 48 : 90, 24, boss.last() ? 48 : 90), m -> boss.mobs().contains(m.contentId())));
                List<WkMob> foes = all.stream().filter(m -> m.isAlive() && !m.isRemoved()).toList();
                if (n[0] == 60 && foes.isEmpty() && Bosses.wins(p, boss.place()) == wins) {
                    bad(boss.place() + ": " + boss.name() + " is not there at " + at.toShortString());
                    return true;
                }
                if (Bosses.wins(p, boss.place()) > wins) return true;
                if (foes.isEmpty()) return n[0] > 200;
                if (n[0] == 100 && foes.stream().noneMatch(Brawl::awake)) bad(boss.place() + ": " + boss.name() + " sleeps on with somebody in the room. " + Brawl.scene(foes.getFirst(), p));
                WkMob foe = foes.stream().min(Comparator.comparingDouble(m -> m.distanceTo(p) + (m.isInvulnerable() ? 50 : 0))).orElseThrow();
                foe = trick(foe);
                arm();
                b.fight(foe);
                if (n[0] % 2400 == 0 || n[0] > 2400 && n[0] < 3000 && n[0] % 25 == 0) say(Brawl.scene(foe, p));
                if (n[0] == 2400) say("BETWEEN " + foe.position() + " and " + p.position() + ": " + around(foe.blockPosition()) + " / " + around(p.blockPosition()));
                if (n[0] < 12000) return false;
                bad(boss.place() + ": no end after ten minutes. " + Brawl.scene(foe, p));
                foes.forEach(m -> m.finish(p));
                return false;
            });
            pause(25);
            run("after the fight", () -> {
                for (ItemEntity e : level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20))) {
                    e.setNoPickUpDelay();
                    e.playerTouch(p);
                }
                say("FIGHT " + boss.name() + " with weapon level " + Sets.level(p, ns, "weapon") + ", armor level " + Sets.level(p, ns, "armor") + ": " + n[0] / 20 + " s, " + (b.deaths - deaths) + " deaths, " + Math.round(b.lost - lost) + " health lost, " + (b.meals - meals) + " meals, " + (b.jumps - jumps) + " times out of reach, health left " + Math.round(p.getHealth()) + " of " + Math.round(p.getMaxHealth()));
                if (b.lost == lost) say("NOTE " + boss.place() + ": " + boss.name() + " never hurt the player");
                if (Bosses.wins(p, boss.place()) == wins) bad(boss.place() + ": the win does not count");
                for (ItemStack d : boss.drops()) if (has(id(d)) - had.getOrDefault(id(d), 0) < d.getCount()) bad(boss.place() + ": " + (has(id(d)) - had.getOrDefault(id(d), 0)) + " " + id(d) + " and not " + d.getCount());
            });
        }

        /** The blocks around a spot that are not air, from below to above. */
        String around(BlockPos at) {
            return BlockPos.betweenClosedStream(at.offset(-1, -1, -1), at.offset(1, 3, 1)).filter(q -> !level().getBlockState(q).isAir()).map(q -> q.subtract(at).toShortString() + " " + id(level().getBlockState(q)).replaceAll(".*:", "")).toList().toString();
        }

        /** What the plan tells the player to do against one boss. */
        WkMob trick(WkMob foe) {
            int m = owns("sleeping_kingdom:dream_lantern") ? mirror() : 0;
            if (m > 0) {
                BlockPos bed = dreams(foe.getBlockX()) ? foe.blockPosition() : foe.blockPosition().east(m);
                WkMob twin = level().getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(bed).inflate(30), x -> x.isAlive() && x.contentId().matches(".*:(crowd_apart|king_asleep)")).stream().findFirst().orElse(null);
                WkMob now = twin == null ? foe : twin;
                if (dreams(p.getBlockX()) != dreams(now.getBlockX()) && !p.getCooldowns().isOnCooldown(item("sleeping_kingdom:dream_lantern"))) {
                    use("sleeping_kingdom:dream_lantern");
                    used("Dream Lantern against " + foe.contentId());
                }
                return now;
            }
            // The Chalk King: his drawings first.
            if (foe.isInvulnerable()) return level().getEntitiesOfClass(WkMob.class, foe.getBoundingBox().inflate(48), x -> x.guest && x.isAlive()).stream().min(Comparator.comparingDouble(x -> x.distanceTo(p))).orElse(foe);
            if (!Brawl.attack(foe).contains("museum:heal")) return foe;
            for (int i = 0; i < 36; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (!id(s).equals("museum:stop_watch") || p.getCooldowns().isOnCooldown(s.getItem())) continue;
                dev.worldkeepers.core.Hooks.USES.get("museum:stop_watch").use(p, level(), null, s);
            }
            return foe;
        }

        void altar(Bosses.Boss boss) {
            String site = ns + ":" + boss.place().substring(ns.length() + 1), call = id(boss.summon());
            need(call, 1);
            run("to the altar", () -> {
                BlockPos at = WorldSystem.find(p.server, site);
                if (at == null) {
                    bad(boss.place() + " stands nowhere");
                    return;
                }
                load(new BoundingBox(at).inflatedBy(48));
                run("up the hill", () -> put(Objects.requireNonNullElse(near(at, 8), at.above(2))));
                pause(25);
                run("altar", () -> {
                    BlockPos altar = MobData.of(p.server).altars.entrySet().stream().filter(e -> e.getValue().equals(boss.place())).map(e -> e.getKey().pos()).findFirst().orElse(null);
                    if (altar == null) {
                        bad(boss.place() + ": no altar in the land");
                        return;
                    }
                    BlockPos by = near(altar.offset(2, 0, 0), 3);
                    put(by == null ? altar.above() : by);
                    pause(20);
                    run("call", () -> {
                        hold(call);
                        click(altar);
                        if (p.getInventory().countItem(item(call)) > 0) bad(boss.place() + ": the altar does not take " + call);
                    });
                    duel(boss, altar);
                });
            });
        }

        // ------------------------------------------------------------ quests

        void quests() {
            if (!Worldkeepers.ns(level()).equals(ns)) {
                warp(ns, this::quests);
                return;
            }
            for (boolean main : new boolean[]{true, false}) for (JsonObject q : Content.objects(Content.file(ns), "quests")) {
                String id = Content.str(q, "id", ""), state = Quests.state(p, id);
                if (Content.str(q, "cat", "").equals("main") != main || !id.startsWith(ns + ":") || state.equals("done") || state.equals("locked")) continue;
                quest(q);
                run("next quest", this::quests);
                return;
            }
            List<String> open = Content.objects(Content.file(ns), "quests").stream().map(q -> Content.str(q, "id", "")).filter(q -> q.startsWith(ns + ":") && !Quests.state(p, q).equals("done")).toList();
            if (!open.isEmpty()) bad("never done: " + open);
            shop();
            door();
            rest();
        }

        /** The portal in the Workshop that needs a piece of three worlds. The other two worlds count as done. */
        void door() {
            for (JsonObject q : Content.objects(Content.file("workshop"), "quests")) {
                List<String> after = Content.strings(q, "after");
                if (!Content.str(q, "id", "").startsWith("gate") || !after.contains(ns + ":portal")) continue;
                run("the other worlds", () -> {
                    after.forEach(a -> Talker.finish(p, a));
                    Content.objects(Content.file("workshop"), "quests").stream().map(x -> Content.str(x, "id", "")).filter(x -> x.startsWith("workshop:")).forEach(x -> Talker.finish(p, x));
                });
                warp("workshop", () -> quest(q));
                warp(ns, () -> {});
            }
        }

        void quest(JsonObject q) {
            String id = Content.str(q, "id", ""), giver = Content.str(q, "giver", "");
            if (Quests.state(p, id).equals("new") || Talker.words(p, giver)) talk(giver);
            run("begin " + id, () -> {
                if (Quests.state(p, id).equals("new")) {
                    bad(id + ": " + giver + " does not give it in the talk");
                    Quests.start(p, id);
                }
            });
            work(q, 0, List.of());
            run("end of " + id, () -> say("QUEST " + id + " " + Quests.state(p, id) + ", marks " + Marks.has(p)));
        }

        /** One open thing after the other, until the quest itself says it is done. */
        void work(JsonObject q, int round, List<Talker.Want> last) {
            String id = Content.str(q, "id", "");
            run("work on " + id, () -> {
                List<Talker.Want> open = Talker.open(p, q);
                if (open.isEmpty()) return;
                int now = open.equals(last) ? round : 0;
                if (now > 2 + open.size()) {
                    bad(id + " does not finish, still open: " + open);
                    Talker.force(p, q);
                    return;
                }
                want(q, open.get(now % open.size()));
                pause(45);
                work(q, now + 1, open);
            });
        }

        void want(JsonObject q, Talker.Want w) {
            String[] k = w.key().split(":", 2);
            String arg = k.length > 1 ? k[1] : "", giver = Content.str(q, "giver", "");
            switch (k[0]) {
                case "in" -> home(arg);
                case "last_migration" -> {
                    forge();
                }
                case "place" -> run("to " + arg, () -> {
                    Spread.Spot s = Spread.nearest(level(), arg, p.blockPosition(), x -> true);
                    BlockPos at = s != null ? s.at() : WorldSystem.find(p.server, arg.replace('/', ':'));
                    if (at == null) bad(arg + " stands nowhere");
                    else go(at);
                });
                case "find" -> find(arg, w.n(), () -> {});
                case "use" -> {
                    need(arg, 1);
                    run("use " + arg, () -> use(arg));
                }
                case "trial" -> trial(q, arg);
                case "enchanted" -> enchant();
                case "bookshelf" -> shelf();
                case "did" -> did(q, w, arg);
                case "got" -> {
                    // What is in the chest at home does not count, what comes into the bag does.
                    need(arg, w.n());
                    run("bring " + arg, () -> {
                        int n = p.getInventory().clearOrCountMatchingItems(s -> s.is(item(arg)), -1, p.inventoryMenu.getCraftSlots());
                        box.merge(arg, n, Integer::sum);
                    });
                    pause(25);
                    run("in the bag " + arg, () -> out(arg, w.n()));
                }
                case "weapon", "armor" -> {
                    if (Sets.level(p, arg, k[0]) == 0) first(arg, k[0]);
                    for (int l = 2; l <= w.n(); l++) up(arg, k[0], l);
                }
                case "tools" -> {
                    for (int i = 1; i <= w.n(); i++) kit(arg, i);
                }
                case "won" -> visit(arg.substring(arg.indexOf('/') + 1));
                case "chest", "search" -> {
                    for (int i = 0; i < w.n(); i++) run("next one", () -> {
                        if (Quests.state(p, Content.str(q, "id", "")).startsWith("step:")) visit(arg.substring(arg.indexOf('/') + 1));
                    });
                }
                case "kill" -> {
                    wild();
                    for (int i = 0; i < w.n(); i++) kill(arg, 6);
                }
                case "lamp" -> lamp();
                case "portal" -> portal(arg);
                case "worldkeepers" -> {
                    if (Talker.words(p, giver)) talk(giver);
                    run("class", () -> SkillProbe.choose(p, "swordsman"));
                }
                case "firstmark" -> {
                    if (Talker.words(p, giver)) talk(giver);
                    if (arg.equals("first_spell")) run("first skill", () -> {
                        boolean more = true;
                        while (more && !Tree.trained(Keeper.of(p).tag())) {
                            more = false;
                            for (Tree.Node n : Tree.CLASSES.get("swordsman").nodes().values()) if (n.kind() != Tree.Kind.SMALL && !Tree.owns(Keeper.of(p).tag(), n.id()) && SkillProbe.buy(p, n.id())) {
                                more = true;
                                break;
                            }
                        }
                        if (!Tree.trained(Keeper.of(p).tag())) bad("the first points do not buy a skill");
                    });
                    if (arg.equals("first_win")) {
                        run("to the well", () -> go(WorldSystem.find(p.server, "firstmark:well")));
                        step("practice", 4000, () -> {
                            arm();
                            WkMob m = b.foe(16);
                            if (m != null) b.fight(m);
                            return Keeper.of(p).flag("firstmark:first_win");
                        });
                    }
                }
                default -> {
                    // Something the talk itself does, like warm soup.
                    if (Talker.words(p, giver)) talk(giver);
                    pause(25);
                    skip(q, w.key());
                }
            }
        }

        void skip(JsonObject q, String why) {
            run("skip", () -> {
                if (!Quests.state(p, Content.str(q, "id", "")).startsWith("step:")) return;
                say("NOT PLAYED " + Content.str(q, "id", "") + ": " + why);
                Talker.force(p, q);
            });
        }

        /** Home by the lit portal in the town. */
        void home(String to) {
            run("home to " + to, () -> {
                String here = Worldkeepers.ns(level());
                if (here.equals(to)) return;
                go(Gate.spawn(level()));
                run("the way back", () -> {
                    Portals.Frame f = Portals.FRAMES.stream().filter(x -> x.keys().stream().anyMatch(k -> k.to().equals(here))).findFirst().orElseThrow();
                    if (Facts.get(p.server, here + ":way_back").equals(Facts.UNKNOWN)) {
                        // The walker began here without coming through a portal, which would have built this.
                        var wish = Gate.marks(level(), "portal_back").entrySet().stream().findFirst().orElse(null);
                        BlockPos spawn = Gate.spawn(level());
                        WorldSystem.Site site = WorldSystem.siteAt(level(), spawn, 8);
                        BlockPos town = site == null ? spawn : site.center();
                        if (wish != null) go(wish.getKey());
                        run("raise", () -> {
                            Portals.Stand s = wish == null ? Portals.room(level(), f, spawn, town, Gate.marks(level(), "").keySet()) : Portals.facing(f, wish.getKey(), wish.getValue().getValue().rotate(Direction.EAST), town);
                            if (s == null) bad("no room for the portal back in " + here);
                            else Portals.raise(level(), s);
                        });
                    }
                    back(here, f.home());
                });
            });
        }

        /** Marks one only has to come close to. */
        void find(String arg, int n, Runnable there) {
            String key = "find:" + arg.substring(arg.indexOf('/') + 1);
            run("find " + arg, () -> {
                Set<BlockPos> all = new LinkedHashSet<>(Gate.marks(level(), key).keySet());
                for (JsonObject o : Content.objects(Design.world(ns), "places")) {
                    Set<BlockPos> seen = new HashSet<>();
                    for (int i = 0; i < 6 && all.size() < n + 2; i++) {
                        Spread.Spot s = Spread.nearest(level(), ns + "/" + Content.str(o, "id", ""), p.blockPosition(), x -> !seen.contains(x.at()));
                        if (s == null) break;
                        seen.add(s.at());
                        s.marks().stream().filter(m -> m.key().equals(key)).forEach(m -> all.add(m.at()));
                    }
                }
                if (all.size() < n) {
                    roam(arg, n);
                    return;
                }
                all.stream().sorted(Comparator.comparingDouble(q -> q.distSqr(p.blockPosition()))).limit(n).forEach(at -> {
                    go(at);
                    run("there", there);
                    pause(45);
                });
            });
        }

        /** What stands here and there in the land of a quest's place: walks through it until enough are found. */
        void roam(String arg, int n) {
            String pin = Content.objects(Content.file(ns), "quests").stream().flatMap(q -> Content.objects(q, "steps").stream()).filter(s -> Content.strings(s, "want").stream().anyMatch(w -> w.startsWith("find:" + arg))).map(s -> Content.str(s, "pin", "")).findFirst().orElse("").replace('/', ':');
            BlockPos spawn = Gate.spawn(level());
            List<BlockPos> land = new ArrayList<>();
            for (int x = -900; x <= 900; x += 60) for (int z = -900; z <= 900; z += 60) {
                JsonObject o = WorldSystem.zone(level(), spawn.offset(x, 0, z));
                if (o != null && Content.str(o, "id", "").replaceFirst("^(?!.*:)", ns + ":").equals(pin)) land.add(spawn.offset(x, 0, z));
            }
            land.sort(Comparator.comparingDouble(q -> q.distSqr(spawn)));
            int[] got = {0, 0};
            for (BlockPos q : land.stream().limit(160).toList()) run("roam", () -> {
                if (got[0] >= n) return;
                got[1]++;
                load(new BoundingBox(q).inflatedBy(24));
                run("over the land", () -> put(ground(q.getX(), q.getY(), q.getZ())));
                pause(25);
                run("seen", () -> Talker.finds(p, ns, arg.substring(arg.indexOf('/') + 1)).forEach(at -> {
                    got[0]++;
                    go(at);
                    pause(25);
                }));
            });
            run("roamed", () -> {
                say("found " + got[0] + " " + arg + " at " + got[1] + " of " + land.size() + " spots of " + pin);
                if (got[0] < n) bad(arg + " is there " + got[0] + " times at " + got[1] + " spots of " + pin + ", " + n + " needed");
            });
        }

        void did(JsonObject q, Talker.Want w, String what) {
            switch (what) {
                case "awake_moths" -> {
                    wild();
                    for (int i = 0; i < w.n() * 2; i++) run("moth", () -> {
                        if (Talker.open(p, q).contains(w)) kill("sleeping_kingdom:linen_moth", 6);
                    });
                }
                case "ride" -> {
                    wild();
                    need("last_migration:caravan_whistle", 1);
                    run("whistle", () -> use("last_migration:caravan_whistle"));
                    int[] n = {0};
                    step("get on", 400, () -> {
                        if (n[0]++ > 60 && !p.isPassenger()) level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(16), e -> e != p && !(e instanceof WkNpc)).stream().filter(e -> !(e instanceof WkMob m) || !m.def().mood.equals("hostile")).min(Comparator.comparingDouble(e -> e.distanceTo(p))).ifPresent(e -> {
                            put(e.blockPosition());
                            p.interactOn(e, InteractionHand.MAIN_HAND);
                        });
                        return p.isPassenger() || n[0] > 380;
                    });
                    pause(45);
                    run("get off", p::stopRiding);
                }
                case "watered_beds" -> {
                    String can = Design.section("names").keySet().stream().filter(i -> i.endsWith("watering_can") && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(i))).findFirst().orElse("minecraft:water_bucket");
                    if (has(can) == 0) hand(can, 1);
                    find("bone_orchard/garden_bed", w.n(), () -> {
                        hold(can);
                        int[] n = {0};
                        step("water", 60, () -> {
                            p.swing(InteractionHand.MAIN_HAND);
                            return ++n[0] > 45;
                        });
                    });
                }
                case "geese" -> find("empty_throne/pond", 1, () -> {
                    for (int i = 0; i < 5; i++) MobSystem.spawn(level(), "empty_throne:queue_goose", Objects.requireNonNullElse(near(p.blockPosition().offset(i - 2, 0, 3), 5), p.blockPosition()));
                });
                case "potato_cannon" -> {
                    wild();
                    need("create:potato_cannon", 1);
                    run("potatoes", () -> {
                        if (has("minecraft:potato") < 64) hand("minecraft:potato", 64);
                        out("minecraft:potato", 64);
                    });
                    WkMob[] m = {null};
                    int[] n = {0, 0};
                    step("shoot", 9000, () -> {
                        if (!Quests.state(p, Content.str(q, "id", "")).startsWith("step:") || n[0] > 8900) return true;
                        if (p.getInventory().countItem(Items.POTATO) == 0) {
                            n[1]++;
                            StorySystem.give(p, new ItemStack(Items.POTATO, 64));
                        }
                        if (m[0] == null || !m[0].isAlive()) m[0] = MobSystem.spawn(level(), foe(), Objects.requireNonNullElse(near(p.blockPosition().offset(5, 0, 0), 4), p.blockPosition()));
                        if (m[0] != null) look(m[0].getEyePosition());
                        if (n[0]++ % 12 == 0) use("create:potato_cannon");
                        return false;
                    });
                    run("shot", () -> say("POTATO CANNON: " + n[0] / 20 + " s and more than " + 64 * n[1] + " potatoes for five enemies"));
                }
                default -> {}
            }
            pause(45);
            // Tried for real above. Whoever knows no way is waved through.
            if (!Set.of("awake_moths", "ride", "watered_beds", "geese", "potato_cannon").contains(what)) skip(q, w.key());
            else run("did it count", () -> {
                if (Talker.open(p, q).contains(w)) {
                    bad(Content.str(q, "id", "") + ": " + w + " does not count");
                    Talker.force(p, q);
                }
            });
        }

        /** Somebody ordinary of this world to fight. */
        String foe() {
            return switch (ns) {
                case "firstmark" -> "firstmark:rutback";
                case "museum" -> "museum:not_yet";
                case "buried_sun" -> "buried_sun:cinderling";
                case "sleeping_kingdom" -> "sleeping_kingdom:drape";
                case "false_heaven" -> "false_heaven:chipped_cherub";
                case "workshop" -> Content.objects(Content.file(ns), "mobs").stream().filter(m -> !Content.str(m, "kind", "").equals("boss") && Content.str(m, "mood", "hostile").equals("hostile") && !Content.list(m, "drops").isEmpty()).max(Comparator.comparingDouble(m -> Content.num(m, "hits", 1))).map(m -> Content.str(m, "id", "")).orElseThrow();
                default -> Content.objects(Content.file(ns), "mobs").stream().filter(m -> Content.str(m, "mood", "hostile").equals("hostile") && !Content.list(m, "drops").isEmpty() && Content.num(m, "hits", 5) <= 6).map(m -> Content.str(m, "id", "")).findFirst().orElse("firstmark:rutback");
            };
        }

        /** The class trial with every skill a Swordsman can learn. */
        void trial(JsonObject q, String w) {
            String id = Content.str(q, "id", "");
            List<Tree.Node> all = Tree.CLASSES.get("swordsman").nodes().values().stream().filter(n -> n.active() && n.kind() == Tree.Kind.TECH).toList();
            if (w.equals("seventh_expedition")) run("circle", () -> go(Objects.requireNonNullElse(WorldSystem.find(p.server, "seventh_expedition:trial_circle"), WorldSystem.find(p.server, "seventh_expedition:tib"))));
            else if (w.equals("bone_orchard")) run("orchard", () -> {
                Spread.Spot s = Spread.nearest(level(), "bone_orchard/orchard", p.blockPosition(), x -> true);
                BlockPos at = s != null ? s.at() : WorldSystem.find(p.server, "bone_orchard:orchard");
                if (at == null) wild();
                else go(at);
            });
            else wild();
            run("skills", () -> {
                SkillProbe.give(p, all.stream().map(Tree.Node::id).toArray(String[]::new));
                arm();
                if (w.equals("sleeping_kingdom") && !dreams(p.getBlockX())) {
                    use("sleeping_kingdom:dream_lantern");
                    arm();
                }
            });
            pause(25);
            WkMob[] m = {null};
            int[] n = {0, 0};
            boolean calm = w.equals("seventh_expedition");
            step("trial of " + w, 9000, () -> {
                if (!Quests.state(p, id).startsWith("step:") || n[0]++ > 8900) return true;
                if (m[0] == null || !m[0].isAlive()) {
                    m[0] = calm ? b.foe(14) : n[0] % 30 == 0 ? MobSystem.spawn(level(), foe(), Objects.requireNonNullElse(near(p.blockPosition().offset(3, 0, 0), 4), p.blockPosition())) : null;
                    return false;
                }
                arm();
                look(m[0].getEyePosition());
                if (calm) {
                    // The dummies come by themselves. A skill would carry one out of the circle.
                    BlockPos c = WorldSystem.find(p.server, "seventh_expedition:trial_circle");
                    if (c != null && !p.blockPosition().closerThan(c, 5)) put(Objects.requireNonNullElse(near(c, 3), c));
                    if (m[0].distanceTo(p) < 4) b.fight(m[0]);
                    return false;
                }
                if (!calm && n[0] % 20 == 0 && m[0].distanceTo(p) > 3) put(Objects.requireNonNullElse(near(m[0].blockPosition().offset(1, 0, 0), 3), p.blockPosition()));
                if (w.equals("borrowed_moon")) p.setJumping(true);
                if (w.equals("last_migration")) p.xxa = n[0] / 10 % 2 == 0 ? .8f : -.8f;
                Tree.Node s = all.get(n[1] % all.size());
                if (n[0] % 6 == 0) SkillProbe.press(p, s.id(), true);
                if (n[0] % 6 == 5) {
                    if (s.hold()) SkillProbe.press(p, s.id(), false);
                    n[1]++;
                }
                return false;
            });
            run("trial over", () -> {
                if (m[0] != null) m[0].discard();
                say("TRIAL of " + w + ": " + Keeper.of(p).sub("trials").getInt(w) + " after " + n[0] / 20 + " s, " + Quests.state(p, id));
                if (w.equals("sleeping_kingdom") && dreams(p.getBlockX())) use("sleeping_kingdom:dream_lantern");
            });
            skip(q, "trial, " + "the scripted player did not manage it");
        }

        void enchant() {
            run("enchanting", () -> {
                BlockPos at = Gate.marks(level(), "enchanting").keySet().stream().min(Comparator.comparingDouble(x -> x.distSqr(p.blockPosition()))).orElse(null);
                if (at == null) {
                    bad("no Enchanting Table in the town");
                    return;
                }
                go(at);
                run("at the table", () -> {
                    arm();
                    if (p.experienceLevel < 30) {
                        handed.merge("experience levels", 30, Integer::sum);
                        p.giveExperienceLevels(30);
                    }
                    click(at);
                    if (!(p.containerMenu instanceof dev.worldkeepers.enchanting.EnchantMenu m)) {
                        bad("the Enchanting Table at " + at.toShortString() + " does not open: " + level().getBlockState(at));
                        return;
                    }
                    m.clicked(28 + p.getInventory().selected, 0, ClickType.QUICK_MOVE, p);
                    String why = "nothing fits " + m.item();
                    for (var e : m.fits(m.item())) if (why != null) why = m.enchant(p, new HashMap<>(Map.of(e.id(), 1)));
                    if (why != null) bad("enchanting does not work: " + why + ", " + m.shelves() + " bookshelves");
                    else say("ENCHANTED " + m.item().getEnchantments());
                    m.clicked(0, 0, ClickType.QUICK_MOVE, p);
                    p.closeContainer();
                });
            });
        }

        void shelf() {
            need("minecraft:bookshelf", 1);
            run("shelf", () -> {
                BlockPos at = Gate.marks(level(), "bookshelf").keySet().stream().min(Comparator.comparingDouble(x -> x.distSqr(p.blockPosition()))).orElse(null);
                if (at == null) {
                    bad("no spots for bookshelves in the town");
                    return;
                }
                go(at);
                run("put it up", () -> {
                    BlockPos free = Gate.marks(level(), "bookshelf").keySet().stream().filter(x -> id(level().getBlockState(x)).endsWith("town_shelf") && level().getBlockState(x).getCollisionShape(level(), x).isEmpty()).findFirst().orElse(null);
                    if (free == null) {
                        bad("no free spot for a bookshelf");
                        return;
                    }
                    put(Objects.requireNonNullElse(near(free, 3), free));
                    hold("minecraft:bookshelf");
                    click(free);
                });
            });
        }

        void talk(String who) {
            run("to " + who, () -> {
                GlobalPos at = MobSystem.home(p.server, who);
                BlockPos to = at == null ? null : at.pos();
                if (to == null) to = Gate.marks(level(), "npc:" + who).keySet().stream().findFirst().orElse(null);
                for (JsonObject o : Content.objects(Design.world(Worldkeepers.ns(level())), "places")) if (to == null) {
                    Spread.Spot s = Spread.nearest(level(), Worldkeepers.ns(level()) + "/" + Content.str(o, "id", ""), p.blockPosition(), x -> true);
                    if (s != null) to = s.marks().stream().filter(m -> m.key().equals("npc:" + who) || m.key().equals("npc:" + who.substring(who.indexOf(':') + 1))).map(Spread.Mark::at).findFirst().orElse(null);
                }
                if (to == null) {
                    bad(who + " lives nowhere");
                    return;
                }
                BlockPos home = to;
                // Nobody comes home while a player stands on the spot.
                go(home.offset(3, 0, 0));
                WkNpc[] npc = {null};
                step("find " + who, 200, () -> {
                    npc[0] = level().getEntitiesOfClass(WkNpc.class, new net.minecraft.world.phys.AABB(home).inflate(24), n -> n.contentId().equals(who)).stream().findFirst().orElse(null);
                    return npc[0] != null;
                });
                run("talk to " + who, () -> {
                    if (npc[0] == null) return;
                    BlockPos by = near(npc[0].blockPosition().offset(1, 0, 1), 3);
                    if (by != null) put(by);
                    look(npc[0].getEyePosition());
                    if (npc[0].distanceTo(p) > 4) bad(who + ": nobody can stand near");
                    p.swing(InteractionHand.MAIN_HAND);
                    p.interactOn(npc[0], InteractionHand.MAIN_HAND);
                    Talker.answer(p, 0);
                });
                pause(3);
            });
        }

        // ------------------------------------------------------------ the forge

        void first(String world, String track) {
            for (String i : track.equals("weapon") ? List.of("set_weapon") : List.of("set_helmet", "set_chest", "set_legs", "set_boots")) need(world + ":" + i, 1);
            pause(25);
            run("put on", () -> {
                wear();
                Probe.look(p);
                if (Sets.level(p, world, track) != 1) bad("the first " + track + " of " + world + " is level " + Sets.level(p, world, track));
            });
        }

        void up(String world, String track, int l) {
            run("level", () -> {
                if (Sets.level(p, world, track) >= l) return;
                String cost = Sets.needs(world, track, l);
                need(cost, 1);
                forge();
                run("forge", () -> {
                    out(cost, 1);
                    int had = has(cost);
                    if (!Probe.make(p, "set:" + world + ":" + track) || Sets.level(p, world, track) != l || has(cost) != had - 1) {
                        bad("forge: " + track + " is level " + Sets.level(p, world, track) + " and not " + l);
                        Probe.level(p, world, track, l);
                    } else say("forge: " + track + " level " + l);
                });
            });
        }

        /** The game only works on things for somebody who stands at a forge. */
        void forge() {
            run("to the forge", () -> {
                Set<Block> what = new HashSet<>();
                for (String w : Content.namespaces()) Content.objects(Content.file(w), "blocks").stream().filter(o -> Content.str(o, "use", "").equals("worldkeepers:forge")).forEach(o -> what.add(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(Content.str(o, "id", "")))));
                BlockPos town = Gate.spawn(level());
                if (seek(what, p.blockPosition()) instanceof BlockPos q && q.closerThan(p.blockPosition(), 5)) return;
                go(town);
                load(new BoundingBox(town).inflatedBy(128));
                run("find the forge", () -> {
                    BlockPos at = null;
                    for (int x = -128; x <= 128; x += 32) for (int z = -128; z <= 128; z += 32) if (seek(what, town.offset(x, 0, z)) instanceof BlockPos q && (at == null || q.distSqr(town) < at.distSqr(town))) at = q;
                    if (at == null) {
                        bad("no forge in the town of " + ns);
                        return;
                    }
                    BlockPos by = near(at, 3);
                    if (by == null) bad("nobody can stand at the forge at " + at.toShortString());
                    else put(by);
                });
            });
        }

        void kit(String world, int i) {
            run("tools", () -> {
                if (ToolSteps.owns(p, world, i)) return;
                String id = Content.objects(Design.world(world), "upgrades").stream().filter(u -> Content.str(u, "track", "").equals("tools") && Content.integer(u, "step", Content.integer(u, "level", 0)) == i).map(u -> Content.str(u, "item", "")).findFirst().orElse("");
                if (id.isEmpty()) id = world + ":tools_kit_" + i;
                String kit = id;
                need(kit, 1);
                forge();
                run("forge tools", () -> {
                    out(kit, 1);
                    if (!Probe.make(p, "tools:" + kit) || !ToolSteps.owns(p, world, i)) bad("forge: " + kit + " does not go on the tools");
                    else say("forge: tools step " + i);
                });
            });
        }

        // ------------------------------------------------------------ lamp, shop, the rest

        void lamp() {
            run("lamp", () -> {
                BlockPos at = Gate.marks(level(), "waystation").keySet().stream().min(Comparator.comparingDouble(q -> q.distSqr(p.blockPosition()))).orElse(null);
                if (at == null) {
                    bad("no waystation in the town");
                    return;
                }
                go(at);
                run("light", () -> {
                    if (has("minecraft:torch") == 0) hand("minecraft:torch", 1);
                    out("minecraft:torch", 1);
                    BlockPos cold = BlockPos.betweenClosedStream(at.offset(-5, -2, -5), at.offset(5, 13, 5)).filter(q -> id(level().getBlockState(q)).matches(".*waystation_lamp(_cold)?")).map(BlockPos::immutable).min(Comparator.comparingInt(BlockPos::getY)).orElse(null);
                    if (cold == null) bad("the waystation at " + at.toShortString() + " has no lamp");
                    else click(cold);
                    if (Waystations.lit(p.server, ns).isEmpty()) bad("the lamp at " + at.toShortString() + " stays dark");
                });
            });
        }

        void shop() {
            run("shop", () -> {
                stow(Set.of());
                for (String who : Shops.people()) if (who.startsWith(ns + "/")) {
                    var offers = Shops.offers(who);
                    int i = -1;
                    for (int k = 0; k < offers.size(); k++) if (i < 0 && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(offers.get(k).item()))) i = k;
                    if (i < 0) continue;
                    var o = offers.get(i);
                    out(o.item(), o.n());
                    if (!Shops.open(p, who)) {
                        bad(who + " has no shop");
                        continue;
                    }
                    long before = Marks.has(p);
                    int have = has(o.item());
                    boolean pays = before >= o.price();
                    if (pays && (Shops.buy(p, i, 1) != 1 || Marks.has(p) != before - o.price() || has(o.item()) != have + o.n())) bad(who + " does not sell " + o.item() + " for " + o.price() + " to somebody with " + before + ": now " + Marks.has(p) + ", " + have + " became " + has(o.item()) + ", left today " + Shops.left(p, who, o));
                    long then = Marks.has(p);
                    if (has(o.item()) >= o.n() && (Shops.sell(p, i, 1) != 1 || Marks.has(p) != then + o.back())) bad(who + " does not buy " + o.item() + ": " + then + " marks became " + Marks.has(p) + " and not " + o.back() + " more, spends " + Shops.purse(p, who) + ", bag " + StorySystem.count(p, o.item()));
                    say("SHOP " + who + " " + o.item() + ": " + (pays ? "bought and sold" : "too dear, " + o.price() + " with " + before + " marks") + ", now " + Marks.has(p));
                    p.closeContainer();
                }
            });
        }

        /** Every recipe of the plan that nobody needed on the way, with things from the hand. */
        void rest() {
            run("all other recipes", () -> {
                List<JsonObject> all = new ArrayList<>(Content.objects(Design.world(ns), "recipes"));
                for (JsonElement e : Content.list(Design.section("weapons"), ns)) all.add(e.getAsJsonArray().get(2).getAsJsonObject());
                Set<String> way = new TreeSet<>(crafted);
                int[] n = {0};
                p.getInventory().clearContent();
                for (JsonObject r : all) if (!way.contains(Content.str(r, "out", ""))) {
                    p.getInventory().clearContent();
                    ins(r).forEach((id, k) -> StorySystem.give(p, StorySystem.stack(id + "*" + k)));
                    if (once(r)) n[0]++;
                }
                say("RECIPES " + way.size() + " made on the way, " + n[0] + " more of the world's plan with things from the hand");
            });
        }

        // ------------------------------------------------------------ the portal

        void portal(String any) {
            Portals.Frame f = Portals.FRAMES.stream().filter(x -> x.keys().stream().anyMatch(k -> k.to().equals(any))).findFirst().orElseThrow();
            // One of several keys: the one into the world that is open here.
            String to = f.keys().stream().anyMatch(k -> k.to().equals(next)) ? next : any;
            Portals.Key key = f.keys().stream().filter(k -> k.to().equals(to)).findFirst().orElseThrow();
            Map<String, Integer> parts = new LinkedHashMap<>();
            f.grid().forEach(row -> row.chars().forEach(c -> {
                if (f.blocks().containsKey((char) c)) parts.merge(f.blocks().get((char) c), 1, Integer::sum);
            }));
            say("portal of " + parts + ", in the bag " + parts.keySet().stream().map(this::has).toList());
            parts.forEach(this::need);
            need(key.item(), 1);
            run("a place for the portal", () -> {
                var mark = Gate.marks(level(), "portal_place").entrySet().stream().filter(e -> (e.getValue().getKey().contains(":") ? e.getValue().getKey().substring(13) : Worldkeepers.ns(level())).equals(f.id())).findFirst().orElse(null);
                if (mark == null) say("NOTE no portal_place for " + f.id() + " among " + Gate.marks(level(), "portal_place").values().stream().map(Map.Entry::getKey).toList());
                BlockPos spawn = Gate.spawn(level());
                go(mark == null ? spawn : mark.getKey());
                run("build", () -> {
                    WorldSystem.Site site = WorldSystem.siteAt(level(), spawn, 8);
                    BlockPos town = site == null ? spawn : site.center();
                    Portals.Stand s = mark == null ? Portals.room(level(), f, spawn, town, Set.of()) : Portals.facing(f, mark.getKey(), mark.getValue().getValue().rotate(Direction.EAST), town);
                    if (s == null) {
                        bad("no flat ground for the portal near the town");
                        return;
                    }
                    build(s, f);
                    run("key", () -> {
                        hold(key.item());
                        click(s.look(level()).missing().keySet().stream().findFirst().orElse(corner(s)));
                    });
                    pause(3);
                    run("step in", () -> {
                        BlockPos in = light(corner(s), to);
                        if (in == null) {
                            bad("the portal to " + to + " stays dark: " + s.look(level()));
                            Portals.light(level(), s, to);
                            in = light(corner(s), to);
                        } else say("the portal to " + to + " is lit at " + in.toShortString());
                        through(in, to);
                    });
                });
            });
        }

        /** The first block of the bottom row. */
        BlockPos corner(Portals.Stand s) {
            String low = s.frame().grid().getLast();
            int i = 0;
            while (low.charAt(i) == ' ') i++;
            return s.at().relative(s.right(), i);
        }

        BlockPos light(BlockPos near, String to) {
            return BlockPos.betweenClosedStream(near.offset(-7, -1, -7), near.offset(7, 7, 7)).filter(q -> level().getBlockEntity(q) instanceof Gate.Entry e && e.to.equals(to)).map(BlockPos::immutable).min(Comparator.comparingInt(BlockPos::getY)).orElse(null);
        }

        void build(Portals.Stand s, Portals.Frame f) {
            Portals.Look begin = s.look(level());
            if (!begin.wrong().isEmpty()) bad("something stands where the portal belongs: " + begin.wrong());
            Set<BlockPos> help = new LinkedHashSet<>();
            int[] n = {0};
            put(Objects.requireNonNullElse(near(s.at().relative(s.right(), f.width() / 2).relative(s.right().getClockWise(), 3), 2), p.blockPosition()));
            step("frame", 400, () -> {
                Map<BlockPos, String> miss = s.look(level()).missing();
                if (miss.isEmpty()) {
                    help.forEach(q -> level().destroyBlock(q, false));
                    say("frame built with " + n[0] + " blocks" + (help.isEmpty() ? "" : ", " + help.size() + " helping blocks beside it"));
                    return true;
                }
                BlockPos at = miss.keySet().stream().sorted(Comparator.comparingInt(BlockPos::getY)).filter(q -> support(q) != null).findFirst().orElse(null);
                String what = at == null ? "minecraft:dirt" : miss.get(at);
                if (at == null) {
                    at = miss.keySet().stream().flatMap(q -> Arrays.stream(Direction.values()).map(q::relative)).filter(q -> !miss.containsKey(q) && level().getBlockState(q).canBeReplaced() && support(q) != null).min(Comparator.comparingInt(BlockPos::getY)).orElse(null);
                    if (at == null) {
                        bad("the frame cannot be built on, missing " + miss);
                        return true;
                    }
                    p.getInventory().add(new ItemStack(Items.DIRT));
                    help.add(at);
                }
                hold(what);
                Direction d = support(at);
                BlockPos on = at.relative(d);
                p.gameMode.useItemOn(p, level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(on.getCenter().add(new Vec3(d.getOpposite().step()).scale(.5)), d.getOpposite(), on, false));
                if (!level().getBlockState(at).is(((BlockItem) item(what)).getBlock())) {
                    bad(what + " cannot be placed at " + at.toShortString() + ", there is " + level().getBlockState(at));
                    level().setBlockAndUpdate(at, ((BlockItem) item(what)).getBlock().defaultBlockState());
                } else n[0]++;
                return false;
            });
        }

        Direction support(BlockPos q) {
            for (Direction d : Direction.values()) if (!level().getBlockState(q.relative(d)).canBeReplaced() && !level().getBlockState(q.relative(d)).is(WorldSystem.GATE)) return d;
            return null;
        }

        void through(BlockPos in, String to) {
            String here = Worldkeepers.ns(level());
            run("walk in", () -> put(in));
            step("through the portal", 60000, () -> {
                LockSupport.parkNanos(2_000_000);
                if (Worldkeepers.ns(level()).equals(to)) return true;
                if (!WorldSystem.travels(p) && age > 100) {
                    bad("the light of the portal takes nobody");
                    WorldSystem.warp(p, to);
                    age = -50000;
                }
                return false;
            });
            pause(10);
            run("arrived", () -> {
                BlockPos spawn = Gate.spawn(level());
                Vec3 eye = p.getEyePosition();
                HitResult ahead = level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(4)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
                say("ARRIVED in " + to + " at " + p.blockPosition().toShortString() + ", looks " + p.getDirection() + " " + Math.round(p.getYRot()) + ", " + (ahead.getType() == HitResult.Type.MISS ? "free view" : "sees " + level().getBlockState(((BlockHitResult) ahead).getBlockPos()) + " at " + String.format(Locale.ROOT, "%.1f", ahead.getLocation().distanceTo(eye))));
                if (spawn == null || !spawn.closerThan(p.blockPosition(), 8)) bad("arrival in " + to + " at " + p.blockPosition().toShortString() + ", the town begins at " + spawn);
                if (ahead.getType() != HitResult.Type.MISS && ahead.getLocation().distanceTo(eye) < 2.5) bad("who arrives in " + to + " looks at " + level().getBlockState(((BlockHitResult) ahead).getBlockPos()));
                if (!stands(p.blockPosition())) bad("who arrives in " + to + " does not stand: " + level().getBlockState(p.blockPosition()) + " over " + level().getBlockState(p.blockPosition().below()));
            });
            step("the portal back in " + to, 3000, () -> {
                LockSupport.parkNanos(1_000_000);
                return !Facts.get(p.server, to + ":way_back").equals(Facts.UNKNOWN);
            });
            run("and back", () -> back(to, here));
        }

        /** Through the lit portal in the town of one world. */
        void back(String from, String here) {
            run("back", () -> {
                String[] w = Facts.get(p.server, from + ":way_back").split(" ");
                if (w.length != 3) return;
                BlockPos at = new BlockPos(Integer.parseInt(w[0]), Integer.parseInt(w[1]), Integer.parseInt(w[2])), lit = light(at, here);
                if (lit == null) bad("the portal back at " + at.toShortString() + " is not lit");
                else {
                    say("the portal back stands lit at " + lit.toShortString() + ", " + Math.round(Math.sqrt(lit.distSqr(p.blockPosition()))) + " blocks away");
                    pause(60);
                    run("walk back", () -> put(lit));
                    step("back to " + here, 60000, () -> {
                        LockSupport.parkNanos(2_000_000);
                        if (!WorldSystem.travels(p) && Worldkeepers.ns(level()).equals(from) && age > 200) {
                            bad("the portal back takes nobody");
                            WorldSystem.warp(p, here);
                            age = -50000;
                        }
                        return Worldkeepers.ns(level()).equals(here);
                    });
                    run("home again", () -> say("back in " + here + " at " + p.blockPosition().toShortString()));
                }
            });
        }

        // ------------------------------------------------------------ what somebody has who comes from the worlds before

        void before() {
            run("before", () -> {
                if (ns.equals("firstmark")) return;
                // Creative for a moment: far from a forge.
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                double newest = Design.section("worlds").keySet().stream().mapToDouble(Design::layer).filter(l -> l < Design.layer(ns)).max().orElse(0);
                SkillProbe.choose(p, "swordsman");
                for (String i : List.of("iron_pickaxe", "iron_axe", "iron_shovel", "iron_hoe")) p.getInventory().add(new ItemStack(item("minecraft:" + i)));
                for (String w : Design.section("worlds").keySet()) {
                    if (w.equals(ns)) break;
                    if (Design.layer(w) >= Design.layer(ns)) continue;
                    for (String i : List.of("set_weapon", "set_helmet", "set_chest", "set_legs", "set_boots")) {
                        ItemStack s = new ItemStack(item(w + ":" + i));
                        if (s.getItem() instanceof ArmorItem a) p.setItemSlot(a.getEquipmentSlot(), s);
                        else p.getInventory().add(s);
                    }
                    Probe.level(p, w, "weapon", 5);
                    Probe.level(p, w, "armor", 5);
                    for (int i = 1; i <= 3; i++) {
                        p.getInventory().add(new ItemStack(item(w + ":tools_kit_" + i)));
                        if (!Probe.make(p, "tools:" + w + ":tools_kit_" + i)) bad("tools of " + w + " step " + i + " do not go on");
                        String kit = w + ":tools_kit_" + i;
                        p.getInventory().clearOrCountMatchingItems(s -> id(s).equals(kit), -1, p.inventoryMenu.getCraftSlots());
                    }
                }
                p.getInventory().add(new ItemStack(item("firstmark:purse")));
                // The old sets stay at home, only the newest weapon comes along.
                for (int i = 0; i < 36; i++) {
                    ItemStack s = p.getInventory().getItem(i);
                    if (s.getItem() instanceof dev.worldkeepers.combat.Weapon && Design.layer(Sets.worldOf(s)) < newest) p.getInventory().setItem(i, ItemStack.EMPTY);
                }
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                Probe.look(p);
            });
        }
    }
}
