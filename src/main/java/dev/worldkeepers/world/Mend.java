package dev.worldkeepers.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.ride.Mount;
import dev.worldkeepers.world.Plan.Place;
import dev.worldkeepers.world.Plan.Step;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.Util;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Saddleable;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

/**
 * A building that was repaired after players' worlds had it already: every cell that differs, what stood there and what belongs there now.
 * tools/gen.py makes the files from the plans in dev/former. Only cells that still are what an old plan put there are renewed.
 */
final class Mend {
    private static final Map<String, Mend> ALL = new ConcurrentHashMap<>();
    /** Cells looked at in a tick, over all buildings of a world, and how long that may take: light and packets cost more than the blocks. */
    static final int BUDGET = 1000;
    private static final long NANOS = 4_000_000;

    final int n;
    private final short[] x, y, z;
    private final char[] set, to;
    private final int[][] sets;
    /** One based, by rotation. Null for a block that is not there any more. */
    private final BlockState[][] states;
    /** Marks that stand elsewhere now: key, old and new place from the base cell. */
    final List<Map.Entry<String, BlockPos[]>> moved = new ArrayList<>();
    private final Long2IntOpenHashMap at = new Long2IntOpenHashMap();

    private Mend(InputStream raw) throws IOException {
        DataInputStream in = new DataInputStream(new GZIPInputStream(raw, 1 << 16));
        JsonObject head = JsonParser.parseString(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
        n = Content.integer(head, "n", 0);
        List<String> names = Content.strings(head, "palette");
        states = new BlockState[4][names.size() + 1];
        for (int i = 0; i < names.size(); i++) for (Rotation r : Rotation.values()) {
            BlockState s = known(names.get(i));
            states[r.ordinal()][i + 1] = s == null ? null : s.rotate(r);
        }
        JsonArray kinds = Content.list(head, "sets");
        sets = new int[kinds.size()][];
        for (int i = 0; i < sets.length; i++) sets[i] = kinds.get(i).getAsJsonArray().asList().stream().mapToInt(JsonElement::getAsInt).toArray();
        for (JsonElement e : Content.list(head, "moved")) moved.add(Map.entry(e.getAsJsonArray().get(0).getAsString(), new BlockPos[]{spot(e, 1), spot(e, 2)}));
        ByteBuffer b = ByteBuffer.wrap(in.readNBytes(n * 10)).order(ByteOrder.LITTLE_ENDIAN);
        x = new short[n];
        y = new short[n];
        z = new short[n];
        set = new char[n];
        to = new char[n];
        for (short[] a : new short[][]{x, y, z}) for (int i = 0; i < n; i++) a[i] = b.getShort();
        for (char[] a : new char[][]{set, to}) for (int i = 0; i < n; i++) a[i] = b.getChar();
        at.defaultReturnValue(-1);
        for (int i = 0; i < n; i++) at.put(BlockPos.asLong(x[i], y[i], z[i]), i);
    }

    private static BlockPos spot(JsonElement e, int i) {
        JsonArray p = e.getAsJsonArray().get(i).getAsJsonArray();
        return new BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt());
    }

    private static BlockState known(String text) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (CommandSyntaxException e) {
            return null;
        }
    }

    /** Empty when all worlds have the building as it is now. */
    static String hash(String build) {
        JsonObject head = Content.get("builds", build);
        return head == null ? "" : Content.str(head, "mend", "");
    }

    static Mend get(String build) {
        return ALL.computeIfAbsent(build, id -> {
            String[] s = id.split(":");
            try (InputStream in = Content.class.getResourceAsStream("/wk/builds/" + s[0] + "/" + s[1] + ".mend")) {
                if (in != null) return new Mend(in);
                Worldkeepers.LOG.error("Building {} has no repairs", id);
            } catch (IOException e) {
                Worldkeepers.LOG.error("Repairs of {} cannot be read", id, e);
            }
            return null;
        });
    }

    static void put(String build, InputStream in) throws IOException {
        ALL.put(build, new Mend(in));
    }

    static void forget(String build) {
        ALL.remove(build);
    }

    // ------------------------------------------------------------ steps in the log of a site

    /** The step names the building and the state of its repairs. ~ stands for the mirrored half. */
    static String build(Step s) {
        return s.arg().substring(s.arg().startsWith("~") ? 1 : 0, s.arg().indexOf('#'));
    }

    private static int shift(Plan plan, String arg) {
        return arg.startsWith("~") && plan.land instanceof Terrain t ? t.mirror : 0;
    }

    static BoundingBox box(Plan plan, Step s, Place p) {
        return get(build(s)).box(p.site().center().east(shift(plan, s.arg())), p.site().rotation());
    }

    private BoundingBox box(BlockPos center, Rotation r) {
        BoundingBox b = null;
        for (int i = 0; i < n; i++) {
            BlockPos p = Build.turn(x[i], y[i], z[i], r);
            if (b == null) b = new BoundingBox(p);
            else b.encapsulate(p);
        }
        return b == null ? new BoundingBox(center) : b.moved(center.getX(), center.getY(), center.getZ());
    }

    // ------------------------------------------------------------ work

    /** One building with everything that decides what belongs in its cells. */
    private static final class Target {
        final Plan plan;
        final Mend mend;
        final Build build;
        final String key;
        final BlockPos center;
        final Rotation rotation;
        final int seq;
        /** The layers of the site from the bottom, and which of them this building is. */
        final List<Step> log;
        final int own;
        final Build ground;
        final LongOpenHashSet marks = new LongOpenHashSet();
        final Map<Long, int[]> chunks = new HashMap<>();
        /** Renewed, right already, a player's, different, filled, under a later building, under a mount. */
        final int[] count = new int[7];
        /** Chunks where a mount stands in the way, and when to look again. */
        final Map<Long, Long> later = new HashMap<>();

        Target(Plan plan, Place place, String key, String build, int seq, int shift, List<Step> log) {
            this.plan = plan;
            this.key = key;
            this.seq = seq;
            this.log = List.copyOf(log);
            this.build = Build.get(build);
            mend = get(build);
            center = place.site().center().east(shift);
            rotation = place.site().rotation();
            int own = -1;
            for (int i = 0; i < log.size(); i++) if (log.get(i).kind().equals("put") && log.get(i).arg().equals(build)) own = i;
            this.own = own;
            ground = own < 0 ? null : place.build();
            for (Build.Mark m : this.build.marks) {
                BlockPos p = center.offset(Build.turn(m.at().getX(), m.at().getY(), m.at().getZ(), rotation));
                if (m.key().matches("(chest|gate|sign|item|collect).*") && plan.done.contains(m.key() + "@" + p.asLong())) marks.add(p.asLong());
            }
            Map<Long, it.unimi.dsi.fastutil.ints.IntArrayList> all = new HashMap<>();
            for (int i = 0; i < mend.n; i++) all.computeIfAbsent(ChunkPos.asLong(at(i)), k -> new it.unimi.dsi.fastutil.ints.IntArrayList()).add(i);
            all.forEach((c, l) -> chunks.put(c, l.toIntArray()));
        }

        BlockPos at(int i) {
            return center.offset(Build.turn(mend.x[i], mend.y[i], mend.z[i], rotation));
        }

        BlockPos back(BlockPos p) {
            return Build.turn(p.getX() - center.getX(), p.getY() - center.getY(), p.getZ() - center.getZ(), Build.back(rotation));
        }

        /** After the exchanges that came later than layer i. */
        BlockState swapped(BlockState s, int i) {
            for (int k = i + 1; k < log.size() && s != null; k++) {
                Step step = log.get(k);
                BlockState t = step.kind().equals("swap") && step.seq() < seq ? Changes.swap(step.arg()).of(s) : null;
                if (t != null) s = t;
            }
            return s;
        }

        private BlockState put(int i, BlockPos rel) {
            Build b = log.get(i).kind().equals("put") ? Build.get(log.get(i).arg()) : null;
            return b == null ? null : b.at(rel, rotation);
        }

        /** What an older layer of the site put there, or null. */
        BlockState below(BlockPos rel) {
            for (int i = own - 1; i >= 0; i--) {
                BlockState s = put(i, rel);
                if (s != null) return swapped(s, i);
            }
            return ground == null ? null : swapped(ground.at(rel, rotation), -1);
        }

        boolean covered(BlockPos rel) {
            for (int i = own + 1; i < log.size(); i++) if (put(i, rel) != null) return true;
            return false;
        }

        BlockState state(int k) {
            return swapped(mend.states[rotation.ordinal()][k], own);
        }

        /** What belongs there now. Null leaves the land alone. */
        BlockState now(int i) {
            if (mend.to[i] > 0) return state(mend.to[i]);
            BlockState s = below(new BlockPos(mend.x[i], mend.y[i], mend.z[i]));
            return s != null ? s : mend.y[i] > 0 ? Blocks.AIR.defaultBlockState() : null;
        }

        boolean was(int i, BlockState is) {
            for (int k : mend.sets[mend.set[i]]) {
                BlockState s = k > 0 ? state(k) : below(new BlockPos(mend.x[i], mend.y[i], mend.z[i]));
                if (k > 0 && s == null) continue;
                if (s == null) {
                    if (open(is) || natural(is)) return true;
                } else if (s.isAir() ? open(is) : alike(s.getBlock(), is.getBlock())) return true;
                // On the edge of a lawn the land itself was left where it reached up to the plan.
                else if (s.canOcclude() && mend.y[i] <= 0 && mend.y[i] > -5 && natural(is)) return true;
            }
            return false;
        }

        private boolean natural(BlockState is) {
            if (is.is(BlockTags.DIRT) || is.is(BlockTags.SAND) || is.is(BlockTags.BASE_STONE_OVERWORLD) || is.is(Blocks.GRAVEL)) return true;
            if (plan.land instanceof Terrain t) for (Terrain.Zone o : t.zones) if (is.is(o.top().getBlock()) || is.is(o.under().getBlock()) || is.is(o.stone().getBlock())) return true;
            return false;
        }
    }

    private static boolean open(BlockState is) {
        return is.isAir() || is.canBeReplaced() && is.getFluidState().isEmpty() && !is.hasBlockEntity();
    }

    /** The same block, also after years of weather. */
    private static boolean alike(Block a, Block b) {
        if (a == b) return true;
        if (b == Blocks.DIRT || b == Blocks.GRASS_BLOCK) return a == Blocks.DIRT || a == Blocks.GRASS_BLOCK || a == Blocks.FARMLAND;
        return a instanceof WeatheringCopper && WeatheringCopper.getFirst(a) == WeatheringCopper.getFirst(b);
    }

    private static final class Job {
        final Target target;
        final long chunk;
        final int[] cells;
        final boolean urgent;
        final LongOpenHashSet hung = new LongOpenHashSet(), mounts = new LongOpenHashSet(), fresh = new LongOpenHashSet();
        final int[] before;
        int next;

        Job(Target target, long chunk, boolean urgent) {
            this.target = target;
            this.chunk = chunk;
            this.urgent = urgent;
            cells = target.chunks.getOrDefault(chunk, new int[0]);
            before = target.count.clone();
        }
    }

    private static final Map<List<Object>, Target> TARGETS = new HashMap<>();
    private static final Map<Plan, Deque<Job>> JOBS = new HashMap<>();

    static void forget() {
        TARGETS.clear();
        JOBS.clear();
    }

    /** Lines up one chunk of a site whose next step is a repair. urgent: the story waits for it, so nobody in the way holds it up. */
    static void want(Plan plan, Place place, Step step, long chunk, boolean urgent) {
        String key = place.site().id();
        int shift = shift(plan, step.arg());
        List<Step> log = shift > 0 ? List.of() : plan.logs.getOrDefault(key, List.of());
        want(plan, place, key, build(step), step.seq(), shift, log, chunk, urgent);
    }

    private static void want(Plan plan, Place place, String key, String build, int seq, int shift, List<Step> log, long chunk, boolean urgent) {
        Target t = TARGETS.computeIfAbsent(List.of(plan, key, seq, shift, List.copyOf(log)), k -> new Target(plan, place, key, build, seq, shift, log));
        if (!urgent && t.later.getOrDefault(chunk, 0L) > plan.level.getGameTime()) return;
        JOBS.computeIfAbsent(plan, p -> new ArrayDeque<>()).add(new Job(t, chunk, urgent));
    }

    static boolean busy(Plan plan) {
        return JOBS.containsKey(plan) && !JOBS.get(plan).isEmpty();
    }

    static void tick(Plan plan) {
        for (ServerPlayer p : List.copyOf(plan.level.players())) if (p.tickCount <= 1) arrived(plan, p);
        Deque<Job> jobs = JOBS.get(plan);
        if (jobs == null) return;
        int budget = BUDGET;
        long end = System.nanoTime() + NANOS;
        while (budget > 0 && !jobs.isEmpty()) {
            Job job = jobs.peek();
            Target t = job.target;
            if (plan.level.getChunkSource().getChunkNow(ChunkPos.getX(job.chunk), ChunkPos.getZ(job.chunk)) == null || !job.urgent && (!peopled(plan.level, job.chunk) || inTheWay(job))) {
                jobs.poll();
                recount(job);
                budget -= 20;
                continue;
            }
            if (job.next == 0) for (HangingEntity h : plan.level.getEntitiesOfClass(HangingEntity.class, new AABB(ChunkPos.getX(job.chunk) * 16 - 1, plan.level.getMinBuildHeight(), ChunkPos.getZ(job.chunk) * 16 - 1, ChunkPos.getX(job.chunk) * 16 + 17, plan.level.getMaxBuildHeight(), ChunkPos.getZ(job.chunk) * 16 + 17))) {
                job.hung.add(h.getPos().asLong());
                job.hung.add(h.getPos().relative(h.getDirection().getOpposite()).asLong());
            }
            if (job.next == 0) System.arraycopy(t.count, 0, job.before, 0, t.count.length);
            job.mounts.clear();
            if (!job.urgent) for (Entity e : near(job)) if (mount(e)) BlockPos.betweenClosedStream(e.getBoundingBox().deflate(.001)).forEach(p -> job.mounts.add(p.asLong()));
            if (job.next == 0 && strange(job)) job.next = job.cells.length;
            for (; job.next < job.cells.length && budget > 0; budget--) {
                renew(job, job.cells[job.next++]);
                if (System.nanoTime() > end) budget = 0;
            }
            if (!job.fresh.isEmpty()) lift(job);
            if (job.next < job.cells.length) return;
            jobs.poll();
            budget--;
            if (t.count[6] > job.before[6]) {
                recount(job);
                t.later.put(job.chunk, plan.level.getGameTime() + 100);
            } else plan.applied(t.key, job.chunk, t.seq);
            if (jobs.isEmpty()) for (Target o : TARGETS.values()) if (o.plan == plan && o.count[0] + o.count[3] > 0) {
                Worldkeepers.LOG.info("{}: {} blocks of {} renewed; left alone: {} of a player, {} changed since, {} with something in them, {} under a later building", plan.ns, o.count[0], o.key, o.count[2], o.count[3], o.count[4], o.count[5]);
                Arrays.fill(o.count, 0);
            }
        }
    }

    /** Most cells hold something no plan ever had: a world from before the plans that are kept, or one that was rebuilt. New pieces would only spoil it. */
    private static boolean strange(Job job) {
        int other = 0;
        for (int i : job.cells) {
            BlockPos at = job.target.at(i);
            if (alone(job, i, at, job.target.plan.level.getBlockState(at)) == 3) other++;
        }
        if (other * 2 <= job.cells.length) return false;
        job.target.count[3] += job.cells.length;
        return true;
    }

    private static boolean inTheWay(Job job) {
        for (ServerPlayer p : job.target.plan.level.players()) {
            if (p.isSpectator()) continue;
            AABB near = p.getBoundingBox().inflate(2);
            if (!near.intersects(ChunkPos.getX(job.chunk) * 16, near.minY, ChunkPos.getZ(job.chunk) * 16, ChunkPos.getX(job.chunk) * 16 + 16, near.maxY, ChunkPos.getZ(job.chunk) * 16 + 16)) continue;
            for (int k = job.next; k < job.cells.length; k++) {
                BlockPos at = job.target.at(job.cells[k]);
                if (near.intersects(new AABB(at)) && judge(job, job.cells[k], at, job.target.plan.level.getBlockState(at)) == 0) return true;
            }
        }
        return false;
    }

    /** The chunk comes again later: what was left alone is counted then. */
    private static void recount(Job job) {
        if (job.next > 0) System.arraycopy(job.before, 1, job.target.count, 1, job.before.length - 1);
    }

    /** Animals and people are read a little later than their chunk. */
    private static boolean peopled(ServerLevel level, long chunk) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            int cx = ChunkPos.getX(chunk) + x, cz = ChunkPos.getZ(chunk) + z;
            if (level.getChunkSource().getChunkNow(cx, cz) != null && !level.areEntitiesLoaded(ChunkPos.asLong(cx, cz))) return false;
        }
        return true;
    }

    private static List<Entity> near(Job job) {
        ServerLevel level = job.target.plan.level;
        BoundingBox b = job.target.mend.box(job.target.center, job.target.rotation);
        int x0 = ChunkPos.getX(job.chunk) * 16, z0 = ChunkPos.getZ(job.chunk) * 16;
        return level.getEntities((Entity) null, new AABB(x0, b.minY() - 2, z0, x0 + 16, b.maxY() + 1, z0 + 16), e -> !e.isSpectator() && (e instanceof LivingEntity || e instanceof VehicleEntity || e instanceof ItemEntity));
    }

    private static boolean mount(Entity e) {
        return e instanceof OwnableEntity o && o.getOwnerUUID() != null || e instanceof Saddleable s && s.isSaddled() || e instanceof Mount || e.isVehicle();
    }

    /** Nobody is left inside a new wall, not for a single tick. */
    private static void lift(Job job) {
        ServerLevel level = job.target.plan.level;
        for (Entity e : near(job)) {
            if (BlockPos.betweenClosedStream(e.getBoundingBox()).noneMatch(p -> job.fresh.contains(p.asLong())) || level.noCollision(e, e.getBoundingBox().deflate(.05))) continue;
            if (e.isPassenger()) e.stopRiding();
            free(level, e);
        }
        job.fresh.clear();
    }

    private static void free(ServerLevel level, Entity e) {
        if (e instanceof ServerPlayer p) {
            Travel.free(p);
            return;
        }
        BlockPos to = Travel.beside(level, e);
        e.teleportTo(to.getX() + .5, to.getY(), to.getZ() + .5);
        e.resetFallDistance();
    }

    /** A street can have risen over the place where somebody left the game. Who only has to crawl is not stuck. */
    private static void arrived(Plan plan, ServerPlayer p) {
        Entity e = p.getRootVehicle();
        if (p.isSpectator() || plan.placed.contains(e.blockPosition().asLong())) return;
        AABB box = (e == p ? p.getDimensions(Pose.SWIMMING).makeBoundingBox(p.position()) : e.getBoundingBox()).deflate(.05);
        BlockPos.betweenClosedStream(box).forEach(plan.level::getChunkAt); // a chunk that is not there yet collides with nobody
        if (!plan.level.noCollision(e, box)) free(plan.level, e);
    }

    private static void renew(Job job, int i) {
        Target t = job.target;
        BlockPos at = t.at(i);
        BlockState is = t.plan.level.getBlockState(at);
        int why = judge(job, i, at, is);
        t.count[why]++;
        if (why != 0) return;
        BlockState to = t.now(i);
        List<BlockPos> twins = new ArrayList<>(2);
        for (BlockState s : new BlockState[]{is, to}) {
            BlockPos p = twin(at, s);
            if (p != null) twins.add(p);
        }
        t.plan.level.setBlock(at, to, Changes.QUIET);
        job.fresh.add(at.asLong());
        for (BlockPos p : twins) {
            int k = t.mend.at.get(t.back(p).asLong());
            BlockState half = k < 0 ? null : t.now(k);
            if (half == null) continue;
            t.plan.level.setBlock(p, half, Changes.QUIET);
            job.fresh.add(p.asLong());
        }
    }

    /** 0: to be renewed. Else the reason not to, see count. Both halves of a door, a bed or a tall plant go together. */
    private static int judge(Job job, int i, BlockPos at, BlockState is) {
        Target t = job.target;
        int why = alone(job, i, at, is);
        if (why != 0) return why;
        ServerLevel level = t.plan.level;
        BlockState to = t.now(i);
        for (BlockState s : new BlockState[]{is, to}) {
            BlockPos p = twin(at, s);
            if (p == null) continue;
            if (level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null) return 3;
            BlockState there = level.getBlockState(p);
            int k = t.mend.at.get(t.back(p).asLong());
            if (s == is && there.getBlock() != is.getBlock()) return t.plan.placed.contains(p.asLong()) ? 2 : 3;
            if (k < 0 && (s == is ? to.getBlock() == is.getBlock() && p.equals(twin(at, to)) : there.getBlock() == to.getBlock())) continue;
            if (k < 0) return t.plan.placed.contains(p.asLong()) ? 2 : 3;
            why = alone(job, k, p, there);
            if (why > 1) return why;
        }
        return 0;
    }

    private static int alone(Job job, int i, BlockPos at, BlockState is) {
        Target t = job.target;
        Plan plan = t.plan;
        BlockState to = t.now(i);
        if (to == null || to == is) return 1;
        long key = at.asLong();
        if (plan.placed.contains(key)) return 2;
        if (is.is(WorldSystem.GATE) || t.marks.contains(key)) return 3;
        BlockPos rel = new BlockPos(t.mend.x[i], t.mend.y[i], t.mend.z[i]);
        if (t.covered(rel)) return 5;
        if (!t.was(i, is)) return 3;
        if (is.hasBlockEntity() && !untouched(plan.level, at, is)) return 4;
        if (job.hung.contains(key)) return 2;
        // What hangs on this block or stands on it would fall with the next breath of wind.
        if (!is.isAir() && (to.isAir() || is.canOcclude() && !to.canOcclude())) for (Direction d : Direction.values()) if (plan.placed.contains(at.relative(d).asLong())) return 2;
        return job.mounts.contains(key) ? 6 : 0;
    }

    private static boolean untouched(ServerLevel level, BlockPos at, BlockState is) {
        BlockEntity e = level.getBlockEntity(at);
        if (e == null) return true;
        BlockEntity empty = is.getBlock() instanceof EntityBlock b ? b.newBlockEntity(at, is) : null;
        return empty != null && e.saveCustomOnly(level.registryAccess()).equals(empty.saveCustomOnly(level.registryAccess()));
    }

    /** Where the other half stands, or null. */
    private static BlockPos twin(BlockPos at, BlockState s) {
        if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) return s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? at.above() : at.below();
        if (s.getBlock() instanceof BedBlock) return at.relative(s.getValue(BedBlock.PART) == BedPart.FOOT ? s.getValue(BedBlock.FACING) : s.getValue(BedBlock.FACING).getOpposite());
        return null;
    }

    // ------------------------------------------------------------ small places in the wild

    private record Copy(Place place, long chunk, int shift) {}

    /** Repeated buildings have no log, so every chunk of every copy remembers for itself. Where they stand takes long to find out, so others look for them. */
    static void wild(Plan plan) {
        if (!plan.worn || busy(plan)) return;
        ServerLevel level = plan.level;
        LongOpenHashSet near = new LongOpenHashSet();
        for (ServerPlayer p : level.players()) for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) near.add(ChunkPos.asLong(p.chunkPosition().x + dx, p.chunkPosition().z + dz));
        near.removeIf((long c) -> plan.looked.contains(c) || level.getChunkSource().getChunkNow(ChunkPos.getX(c), ChunkPos.getZ(c)) == null);
        if (near.isEmpty()) return;
        plan.looked.addAll(near);
        CompletableFuture.supplyAsync(() -> {
            List<Copy> found = new ArrayList<>();
            for (long c : near.toLongArray()) {
                int shift = plan.land instanceof Terrain t && t.mirrored(ChunkPos.getX(c) << 4) ? t.mirror : 0;
                for (Place p : plan.chunk(ChunkPos.getX(c) - (shift >> 4), ChunkPos.getZ(c))) if (plan.place(p.site().id()) != p) found.add(new Copy(p, c, shift));
            }
            return found;
        }, Util.backgroundExecutor()).thenAcceptAsync(found -> found.forEach(f -> {
            Build b = f.shift > 0 ? f.place.mirror() : f.place.build();
            String hash = b == null ? "" : hash(b.id);
            if (hash.isEmpty() || plan.mended.contains("*|" + b.id + "#" + hash) || get(b.id) == null) return;
            BlockPos c = f.place.site().center();
            String key = b.id + "#" + hash + "@" + (c.getX() + f.shift) + "," + c.getZ();
            if (plan.applied(key, f.chunk) > 0) return;
            want(plan, f.place, key, b.id, 1, f.shift, List.of(), f.chunk, false);
            plan.looked.remove(f.chunk); // looked at again until it is done
        }), level.getServer());
    }
}
