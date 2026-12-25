package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.world.Plan.Place;
import dev.worldkeepers.world.Plan.Step;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;

/**
 * What happens to the world when facts change. Every site has a log of layers, every chunk of it remembers how far it has come,
 * so a chunk that was not loaded catches up when it returns.
 */
final class Changes {
    /** No drops, no updates to neighbours. */
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** One layer growing outward from the middle while somebody watches. */
    private static final class Job {
        final Step step;
        final Place place;
        final int[][] columns;
        final LongOpenHashSet whole;
        final double speed;
        double radius;
        int next, age;

        Job(Step step, Place place, LongOpenHashSet whole) {
            this.step = step;
            this.place = place;
            this.whole = whole;
            BoundingBox b = box(null, step, place);
            double cx = (b.minX() + b.maxX()) / 2., cz = (b.minZ() + b.maxZ()) / 2.;
            List<int[]> all = new ArrayList<>();
            for (int x = b.minX(); x <= b.maxX(); x++) for (int z = b.minZ(); z <= b.maxZ(); z++) all.add(new int[]{x, z, (int) ((x - cx) * (x - cx) + (z - cz) * (z - cz))});
            all.sort(Comparator.comparingInt(c -> c[2]));
            columns = all.toArray(int[][]::new);
            speed = Math.max(8, Math.sqrt(columns[columns.length - 1][2]) / 10) / 20;
        }
    }

    private static final Map<String, Job> JOBS = new HashMap<>();

    private Changes() {}

    static void forget() {
        JOBS.clear();
        Mend.forget();
    }

    // ------------------------------------------------------------ facts

    /** Runs the ops of every change whose facts have just begun to hold. */
    static void refresh(MinecraftServer server) {
        Plan main = Plan.of(server.overworld());
        if (main == null) return;
        List<List<JsonObject>> begin = new ArrayList<>();
        for (String ns : Content.namespaces()) {
            int i = 0;
            for (JsonObject c : Content.objects(Content.file(ns), "changes")) {
                String key = ns + "#" + i++;
                boolean now = Facts.test(Content.obj(c, "when"), server);
                if (now == main.on.contains(key)) continue;
                if (now) {
                    main.on.add(key);
                    begin.add(Content.objects(c, "ops"));
                } else main.on.remove(key);
                main.setDirty();
            }
        }
        begin.forEach(ops -> ops.forEach(op -> run(server, op)));
    }

    private static void run(MinecraftServer server, JsonObject op) {
        String npc = Content.str(op, "npc", "");
        switch (Content.str(op, "op", "")) {
            case "put" -> layer(server, Content.str(op, "site", ""), "put", Content.str(op, "build", ""));
            case "swap" -> layer(server, Content.str(op, "site", ""), "swap", Content.obj(op, "map").toString());
            case "gone" -> MobSystem.remove(server, npc);
            case "move", "spawn" -> {
                GlobalPos to = Travel.locate(server, Content.str(op, "to", ""));
                if (to == null) Worldkeepers.LOG.error("{} cannot go to {}", npc, op.get("to"));
                else MobSystem.place(server.getLevel(to.dimension()), npc, to.pos());
            }
            // The client reads skylook, the creature system reads the spawn ops.
            default -> {}
        }
    }

    static void layer(MinecraftServer server, String site, String kind, String arg) {
        for (Plan p : Plan.all()) {
            if (p.place(site) == null) continue;
            if (kind.equals("put") && Build.get(arg) == null) break;
            p.add(site, kind, arg);
            return;
        }
        Worldkeepers.LOG.error("Cannot {} {} at {}", kind, arg, site);
    }

    // ------------------------------------------------------------ layers

    private static BoundingBox box(Plan plan, Step s, Place p) {
        return s.kind().equals("mend") ? Mend.box(plan, s, p) : s.kind().equals("put") ? Build.get(s.arg()).box(p.site().center(), p.site().rotation()) : p.site().box();
    }

    private static boolean covers(BoundingBox b, long chunk) {
        int x = ChunkPos.getX(chunk) << 4, z = ChunkPos.getZ(chunk) << 4;
        return b.minX() <= x + 15 && b.maxX() >= x && b.minZ() <= z + 15 && b.maxZ() >= z;
    }

    private static boolean known(Step s) {
        return switch (s.kind()) {
            case "put" -> Build.get(s.arg()) != null;
            case "mend" -> Mend.get(Mend.build(s)) != null;
            default -> true;
        };
    }

    /** True while a layer has not reached this chunk yet. */
    static boolean behind(Plan plan, Place place, List<Step> log, long chunk) {
        int at = plan.applied(place.site().id(), chunk);
        return log.stream().anyMatch(s -> s.seq() > at && known(s) && covers(box(plan, s, place), chunk));
    }

    static void tick(Plan plan) {
        if (plan.flat) return;
        ServerLevel level = plan.level;
        Mend.tick(plan);
        if (level.getGameTime() % 20 == 0) Mend.wild(plan);
        if (level.getGameTime() % 100 == 7) regrow(plan);
        if (plan.logs.isEmpty()) return;
        if (plan.redraw) level.players().forEach(WorldSystem::skyline);
        plan.redraw = false;
        for (Map.Entry<String, List<Step>> e : plan.logs.entrySet()) {
            String site = e.getKey();
            Job job = JOBS.get(site);
            if (job != null) {
                if (advance(plan, job)) JOBS.remove(site);
                continue;
            }
            if (level.getGameTime() % 5 != 0) continue;
            Place place = plan.place(site);
            if (place == null) continue;
            begin(plan, place, e.getValue());
        }
    }

    /** The lowest pieces of the Sugar Cane in a town, about a minute after somebody broke them. Whatever a player put there stays. */
    static void regrow(Plan plan) {
        BlockState cane = Blocks.SUGAR_CANE.defaultBlockState();
        for (Place p : plan.places) for (Build.Mark m : p.build().marks) {
            if (!m.key().equals("find:sugar_cane")) continue;
            BlockPos at = Plan.at(p.site(), m);
            if (!plan.level.isLoaded(at) || !plan.level.getBlockState(at).isAir() || plan.placed.contains(at.asLong()) || plan.level.random.nextInt(12) > 0) continue;
            if (!behind(plan, p, plan.logs.getOrDefault(p.site().id(), List.of()), ChunkPos.asLong(at)) && cane.canSurvive(plan.level, at)) plan.level.setBlockAndUpdate(at, cane);
        }
    }

    static void begin(Plan plan, Place place, List<Step> log) {
        List<Step> known = log.stream().filter(Changes::known).toList();
        if (known.isEmpty()) return;
        String site = place.site().id();
        Map<Integer, BoundingBox> boxes = new HashMap<>();
        BoundingBox all = null;
        for (Step s : known) {
            BoundingBox b = box(plan, s, place);
            boxes.put(s.seq(), b);
            all = all == null ? new BoundingBox(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()) : all.encapsulate(b);
        }
        int newest = known.getLast().seq();
        boolean free = !Mend.busy(plan);
        Map<Step, LongOpenHashSet> waiting = new LinkedHashMap<>();
        for (int x = all.minX() >> 4; x <= all.maxX() >> 4; x++) for (int z = all.minZ() >> 4; z <= all.maxZ() >> 4; z++) {
            long chunk = ChunkPos.asLong(x, z);
            int at = plan.applied(site, chunk);
            if (at >= newest || plan.level.getChunkSource().getChunkNow(x, z) == null) continue;
            Step next = known.stream().filter(s -> s.seq() > at && covers(boxes.get(s.seq()), chunk)).findFirst().orElse(null);
            if (next == null) plan.applied(site, chunk, newest);
            else if (next.kind().equals("mend")) {
                // A repair is quiet and takes its own time.
                if (free) Mend.want(plan, place, next, chunk, known.stream().anyMatch(s -> s.seq() > next.seq() && !s.kind().equals("mend") && covers(boxes.get(s.seq()), chunk)));
            } else waiting.computeIfAbsent(next, k -> new LongOpenHashSet()).add(chunk);
        }
        if (waiting.isEmpty()) return;
        Step first = waiting.keySet().stream().min(Comparator.comparingInt(Step::seq)).get();
        BoundingBox b = boxes.get(first.seq());
        boolean watched = plan.level.players().stream().anyMatch(p -> b.inflatedBy(64).isInside(p.blockPosition()));
        if (watched) {
            JOBS.put(site, new Job(first, place, waiting.get(first)));
            return;
        }
        int budget = 4;
        for (long chunk : waiting.get(first)) {
            int x0 = ChunkPos.getX(chunk) << 4, z0 = ChunkPos.getZ(chunk) << 4;
            for (int x = Math.max(x0, b.minX()); x <= Math.min(x0 + 15, b.maxX()); x++) for (int z = Math.max(z0, b.minZ()); z <= Math.min(z0 + 15, b.maxZ()); z++) column(plan, place, first, x, z);
            plan.applied(site, chunk, first.seq());
            if (--budget == 0) break;
        }
    }

    private static boolean advance(Plan plan, Job job) {
        ServerLevel level = plan.level;
        job.radius += job.speed;
        double reach = job.radius * job.radius;
        int sparks = 8;
        BlockPos edge = null;
        while (job.next < job.columns.length && job.columns[job.next][2] <= reach) {
            int[] c = job.columns[job.next++];
            long chunk = ChunkPos.asLong(c[0] >> 4, c[1] >> 4);
            if (!job.whole.contains(chunk)) continue;
            if (level.getChunkSource().getChunkNow(c[0] >> 4, c[1] >> 4) == null) {
                job.whole.remove(chunk);
                continue;
            }
            int top = column(plan, job.place, job.step, c[0], c[1]);
            if (top == Land.NONE) continue;
            edge = new BlockPos(c[0], top, c[1]);
            if (sparks-- > 0) level.sendParticles(ParticleTypes.END_ROD, c[0] + .5, top + 1, c[1] + .5, 1, .2, .3, .2, .02);
        }
        if (edge != null) {
            if (job.age++ % 6 == 0) level.playSound(null, edge, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 1, .7f + level.random.nextFloat() * .3f);
            for (ServerPlayer p : level.players()) {
                if (!p.isSpectator() && p.blockPosition().closerThan(edge, job.radius + 24) && !level.noCollision(p, p.getBoundingBox().deflate(.05))) Travel.free(p);
            }
        }
        if (job.next < job.columns.length) return false;
        for (long chunk : job.whole) plan.applied(job.place.site().id(), chunk, job.step.seq());
        return true;
    }

    /** Applies a layer to one column. Returns the highest changed y, or NONE. */
    static int column(Plan plan, Place place, Step step, int x, int z) {
        ServerLevel level = plan.level;
        int[] top = {Land.NONE};
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        if (step.kind().equals("put")) {
            Build.get(step.arg()).stamp(place.site().center(), place.site().rotation(), x, z, x, z, (a, y, b, s) -> {
                if (exchange(plan, at.set(a, y, b), s)) top[0] = y;
            });
            return top[0];
        }
        Swap swap = swap(step.arg());
        for (int y = Math.max(level.getMinBuildHeight(), place.site().box().minY()); y <= Math.min(level.getMaxBuildHeight() - 1, place.site().box().maxY()); y++) {
            BlockState to = swap.of(level.getBlockState(at.set(x, y, z)));
            if (to != null && exchange(plan, at, to)) top[0] = y;
        }
        return top[0];
    }

    private static boolean exchange(Plan plan, BlockPos.MutableBlockPos at, BlockState to) {
        BlockState is = plan.level.getBlockState(at);
        if (is == to || plan.placed.contains(at.asLong()) || is.is(WorldSystem.GATE) || is.hasBlockEntity() && plan.level.getBlockEntity(at) instanceof Container) return false;
        return plan.level.setBlock(at, to, QUIET);
    }

    private static final Map<String, Swap> SWAPS = new HashMap<>();

    static Swap swap(String json) {
        return SWAPS.computeIfAbsent(json, Swap::new);
    }

    static BlockState[] swapped(BlockState[] palette, List<String> swaps) {
        BlockState[] out = palette.clone();
        for (String json : swaps) {
            Swap swap = new Swap(json);
            for (int i = 0; i < out.length; i++) {
                BlockState to = swap.of(out[i]);
                if (to != null) out[i] = to;
            }
        }
        return out;
    }
}
