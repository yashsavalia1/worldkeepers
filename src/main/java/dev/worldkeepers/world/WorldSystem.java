package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.world.Plan.Place;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.Util;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

public final class WorldSystem {
    /** A landmark of this save. json is the entry from content. center is the ground block under the building's base cell. */
    public record Site(String id, String ns, JsonObject json, BlockPos center, Rotation rotation, BoundingBox box) {}

    public interface MarkHandler {
        /** Called once per save for each mark, as soon as its chunk is loaded and a player is within 96 blocks. arg is what follows the kind: a full id, "id:3" or text. */
        void place(ServerLevel level, String arg, BlockPos pos, Site site);
    }

    /** Gives the roads of a world their own look. */
    public interface Paver {
        /** For every column up to two blocks beyond the road. y is the top block, side the signed distance from the middle, far the way to the arrival building. True when nothing more is to be done here. */
        boolean column(WorldGenLevel level, int x, int y, int z, double side, double along, double far, boolean bridge);

        /** at is the ground block beside the road, (dx, dz) points along it. */
        void post(WorldGenLevel level, BlockPos at, int index, double dx, double dz, double far);
    }

    /** By namespace. Worlds with a paver get a post every 12 blocks. */
    public static final Map<String, Paver> PAVERS = new HashMap<>();
    public static final Map<String, MarkHandler> MARKS = new HashMap<>();
    public static final Block GATE = Registry.register(BuiltInRegistries.BLOCK, Worldkeepers.id("gate"),
            new Gate(BlockBehaviour.Properties.of().strength(-1, 3600000).noCollission().noLootTable().lightLevel(s -> 11).sound(SoundType.AMETHYST).pushReaction(PushReaction.BLOCK)));
    public static final BlockEntityType<Gate.Entry> GATE_ENTRY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Worldkeepers.id("gate"), BlockEntityType.Builder.of(Gate.Entry::new, GATE).build(null));

    private WorldSystem() {}

    public static void init() {
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Worldkeepers.id("world"), WorldGen.CODEC);
        Registry.register(BuiltInRegistries.BIOME_SOURCE, Worldkeepers.id("zones"), ZoneSource.CODEC);
        Registry.register(BuiltInRegistries.FEATURE, Worldkeepers.id("sites"), new SiteFeature());
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, ResourceKey.create(Registries.PLACED_FEATURE, Worldkeepers.id("sites")));

        // A bare chest gets what the plan says, see dungeon/Finds.
        onMark("chest", (level, arg, pos, site) -> {
            if (!arg.isEmpty()) BlockSystem.chest(level, pos, open(level, pos, site), arg);
            else if (level.getBlockState(pos).canBeReplaced()) level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, open(level, pos, site)));
        });
        onMark("gate", (level, arg, pos, site) -> Gate.open(level, pos, arg, site.rotation()));
        onMark("spawn", (level, arg, pos, site) -> {});
        Hooks.doer("warp", WorldSystem::warp);

        ServerWorldEvents.LOAD.register((server, level) -> Plan.load(level));
        ServerLifecycleEvents.SERVER_STARTED.register(Changes::refresh);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Plan.forget();
            Travel.forget();
            Changes.forget();
        });
        Facts.onChange((server, key, old, now) -> Changes.refresh(server));
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            Plan plan = Plan.of(level);
            if (plan == null || level.players().isEmpty()) return;
            Changes.tick(plan);
            RoadLamps.tick(plan);
            Ladders.tick(plan);
            if (level.getGameTime() % 10 == 0 && (!plan.flat || plan.spread != null && plan.spread.tests)) marks(plan);
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
            Plan plan = Plan.of(level);
            if (plan != null && !level.isClientSide && plan.placed.remove(pos.asLong())) plan.setDirty();
        });
        PayloadTypeRegistry.playS2C().register(Skyline.TYPE, Skyline.CODEC);
        PayloadTypeRegistry.playS2C().register(Far.TYPE, Far.CODEC);
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> {
            skyline(p);
            land(p);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 40 == 0) server.getPlayerList().getPlayers().forEach(WorldSystem::land);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer p = handler.player;
            SENT.remove(p);
            skyline(p);
            land(p);
            Plan plan = Plan.of(p.level());
            if (plan == null || !plan.wild || plan.flat || plan.spawn() == null || Keeper.of(p).flag("arrived")) return;
            Keeper.of(p).flag("arrived", true);
            Travel.warp(p, "firstmark");
        });
        // Without a bed one wakes where one first came in, or after a death at a nearer place without monsters. Coming out of the Nether or the End, the game would choose the roof over the spawn point.
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
            Plan plan = Plan.of(old.level());
            boolean out = plan == null;
            if (out) plan = Plan.of(now.level());
            if ((!alive || out) && now.getRespawnPosition() == null && plan != null && !plan.flat) Travel.warp(now, alive ? plan.ns : dev.worldkeepers.story.Rescue.wake(old, plan.ns));
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(Commands.literal("wk").requires(s -> s.hasPermission(2))
                .then(Commands.literal("warp").then(Commands.argument("target", StringArgumentType.greedyString())
                        .suggests((c, b) -> {
                            for (Plan p : Plan.all()) {
                                b.suggest(p.ns);
                                SharedSuggestionProvider.suggest(p.places.stream().map(q -> q.site().id()), b);
                            }
                            return b.buildFuture();
                        })
                        .executes(c -> {
                            warp(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "target"));
                            return 1;
                        })))
                .then(Commands.literal("sites").executes(c -> {
                    for (Site s : sites(c.getSource().getServer(), Worldkeepers.ns(c.getSource().getLevel()))) c.getSource().sendSuccess(() -> Component.literal(s.id() + "  " + s.center().toShortString()), false);
                    return 1;
                }))));
    }

    private static Direction open(ServerLevel level, BlockPos pos, Site site) {
        Direction front = site.rotation().rotate(Direction.SOUTH);
        for (Direction d : new Direction[]{front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) if (level.getBlockState(pos.relative(d)).getCollisionShape(level, pos.relative(d)).isEmpty()) return d;
        return front;
    }

    /** kind is npc, boss, rematch, mob, item, point, sign, collect. Chests, gates and spawn belong to this system. */
    public static void onMark(String kind, MarkHandler handler) {
        MARKS.put(kind, handler);
    }

    // ------------------------------------------------------------ marks

    private static void marks(Plan plan) {
        ServerLevel level = plan.level;
        Map<String, List<Plan.Step>> logs = plan.logs;
        for (ServerPlayer player : level.players()) {
            BlockPos me = player.blockPosition();
            if (!plan.flat) for (Place p : plan.places) {
                int off = Math.max(0, mirror(plan.ns));
                if (p.site().box().inflatedBy(110).isInside(me)) {
                    fire(plan, p.site(), p.build(), me);
                    for (Plan.Step s : logs.getOrDefault(p.site().id(), List.of())) if (s.kind().equals("put")) fire(plan, p.site(), Build.get(s.arg()), me);
                }
                if (p.mirror() != null && p.site().box().moved(off, 0, 0).inflatedBy(110).isInside(me)) {
                    Site s = p.site();
                    fire(plan, new Site(s.id(), s.ns(), s.json(), s.center().east(off), s.rotation(), s.box().moved(off, 0, 0)), p.mirror(), me);
                }
            }
            if (plan.spread != null) for (Spread.Spot s : Spread.around(level, me, 64)) {
                if (s.places().size() == 1 && plan.places.contains(s.places().getFirst())) continue;
                Site site = s.places().getLast().site();
                for (Spread.Mark m : s.marks()) {
                    if (plan.done.contains(m.key() + "@" + m.at().asLong()) || !level.isLoaded(m.at()) || !m.at().closerThan(me, m.key().startsWith("foe:") ? 30 : 64)) continue;
                    // Enemies come one room ahead of a player, not through the rock from above.
                    if (m.key().startsWith("foe:") && m.room() >= 0 && !s.rooms().get(m.room()).box().inflatedBy(17, 3, 17).isInside(Spread.awake(level, me))) continue;
                    fire(plan, m.key(), m.at(), site);
                }
            }
            if (!plan.loose.isEmpty()) plan.loose.entrySet().removeIf(e -> {
                BlockPos at = e.getKey();
                if (!at.closerThan(me, 96) || !level.isLoaded(at)) return false;
                Build b = Build.get(e.getValue().build());
                JsonObject json = new JsonObject();
                json.addProperty("id", e.getValue().build());
                json.addProperty("build", e.getValue().build());
                if (b != null) fire(plan, e.getValue().key(), at, Layout.site(json, at, e.getValue().rotation()));
                plan.setDirty();
                return true;
            });
        }
    }

    private static void fire(Plan plan, Site site, Build build, BlockPos me) {
        if (build == null) return;
        for (Build.Mark m : build.marks) {
            BlockPos at = Plan.at(site, m);
            if (!at.closerThan(me, 96) || !plan.level.isLoaded(at) || plan.done.contains(m.key() + "@" + at.asLong())) continue;
            // A layer that has not reached this chunk yet comes first.
            List<Plan.Step> log = plan.logs.get(site.id());
            if (log != null && !log.isEmpty() && Changes.behind(plan, plan.place(site.id()), log, net.minecraft.world.level.ChunkPos.asLong(at))) continue;
            fire(plan, m.key(), at, site);
        }
    }

    private static void fire(Plan plan, String key, BlockPos at, Site site) {
        int colon = key.indexOf(':');
        MarkHandler handler = MARKS.get(colon < 0 ? key : key.substring(0, colon));
        if (handler == null || !plan.done.add(key + "@" + at.asLong())) return;
        plan.setDirty();
        try {
            handler.place(plan.level, colon < 0 ? "" : key.substring(colon + 1), at, site);
        } catch (RuntimeException e) {
            Worldkeepers.LOG.error("Mark {} at {}", key, at, e);
        }
    }

    // ------------------------------------------------------------ for everybody

    /** The zone from content at a place, or null. */
    public static JsonObject zone(ServerLevel level, BlockPos pos) {
        Plan p = Plan.of(level);
        return p == null ? null : p.land.zone(pos.getX(), pos.getY(), pos.getZ());
    }

    /** Known before the first chunk is made. For firstmark: everything in the Overworld. */
    public static List<Site> sites(MinecraftServer server, String ns) {
        ServerLevel level = Worldkeepers.level(server, ns);
        Plan p = level == null ? null : Plan.of(level);
        return p == null ? List.of() : p.places.stream().map(Place::site).toList();
    }

    public static Site site(MinecraftServer server, String fullId) {
        for (Plan p : Plan.all()) {
            Place at = p.place(fullId);
            if (at != null) return at.site();
        }
        return null;
    }

    /** The buildings one sees from far away. Each is an id and the block exchanges since, one a line. at holds x y z and the rotation of each. */
    public record Skyline(String ns, List<String> builds, int[] at) implements CustomPacketPayload {
        public static final Type<Skyline> TYPE = new Type<>(Worldkeepers.id("skyline"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Skyline> CODEC = StreamCodec.of((buf, s) -> {
            buf.writeUtf(s.ns);
            buf.writeCollection(s.builds, FriendlyByteBuf::writeUtf);
            buf.writeVarIntArray(s.at);
        }, buf -> new Skyline(buf.readUtf(), buf.readList(FriendlyByteBuf::readUtf), buf.readVarIntArray()));

        @Override
        public Type<Skyline> type() {
            return TYPE;
        }
    }

    /** The land to the horizon: the height of every eighth column and what it is made of. zone -1 is a hole, from 64 on there is water. In the Overworld the zones are the biomes listed. */
    public record Far(String ns, List<String> biomes, int x0, int z0, int n, short[] y, byte[] zone) implements CustomPacketPayload {
        public static final int STEP = 8;
        public static final Type<Far> TYPE = new Type<>(Worldkeepers.id("far"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Far> CODEC = StreamCodec.of((buf, f) -> {
            buf.writeUtf(f.ns);
            buf.writeCollection(f.biomes, FriendlyByteBuf::writeUtf);
            buf.writeInt(f.x0);
            buf.writeInt(f.z0);
            buf.writeVarInt(f.n);
            for (short y : f.y) buf.writeShort(y);
            buf.writeBytes(f.zone);
        }, buf -> {
            String ns = buf.readUtf();
            List<String> biomes = buf.readList(FriendlyByteBuf::readUtf);
            int x0 = buf.readInt(), z0 = buf.readInt(), n = buf.readVarInt();
            if (n < 0 || n > 400) throw new io.netty.handler.codec.DecoderException("too much land");
            short[] y = new short[n * n];
            for (int i = 0; i < y.length; i++) y[i] = buf.readShort();
            byte[] zone = new byte[n * n];
            buf.readBytes(zone);
            return new Far(ns, biomes, x0, z0, n, y, zone);
        });

        @Override
        public Type<Far> type() {
            return TYPE;
        }
    }

    /** Faces of four corners each, x y z, and one colour a face. */
    public record Shape(float[] corners, int[] colors) {}

    static void skyline(ServerPlayer p) {
        Plan plan = Plan.of(p.level());
        List<String> builds = new ArrayList<>();
        List<Integer> at = new ArrayList<>();
        if (plan != null && !plan.flat) for (Place q : plan.places) {
            if (q.build().sy - q.build().by < 18 && !q.site().json().has("rise")) continue;
            Site s = q.site();
            String here = q.build().id;
            List<String> stands = new ArrayList<>(), swaps = new ArrayList<>();
            for (Plan.Step step : plan.logs.getOrDefault(s.id(), List.of())) {
                if (step.kind().equals("swap")) swaps.add(step.arg());
                Build put = step.kind().equals("put") ? Build.get(step.arg()) : null;
                if (put == null) continue;
                // One of the same size takes the place of the building, a smaller one is added to it.
                if (put.sx == q.build().sx && put.sy == q.build().sy && put.sz == q.build().sz) here = put.id;
                else stands.add(put.id);
            }
            stands.addFirst(here);
            int mirror = plan.land instanceof Terrain t ? t.mirror : 0;
            if (mirror > 0 && q.mirror() != null) stands.add(q.mirror().id);
            for (String id : stands) {
                builds.add(String.join("\n", id, String.join("\n", swaps)));
                at.addAll(List.of(s.center().getX() + (mirror > 0 && q.mirror() != null && id.equals(q.mirror().id) ? mirror : 0), s.center().getY(), s.center().getZ(), s.rotation().ordinal()));
            }
        }
        if (!ServerPlayNetworking.canSend(p, Skyline.TYPE)) return;
        ServerPlayNetworking.send(p, new Skyline(Worldkeepers.ns(p.level()), builds, at.stream().mapToInt(i -> i).toArray()));
    }

    private static final Map<ServerPlayer, Object> SENT = new java.util.WeakHashMap<>();

    /** Sends the land around a player when they have come far enough to need other land. */
    private static void land(ServerPlayer p) {
        Plan plan = Plan.of(p.level());
        if (plan == null || plan.flat || !ServerPlayNetworking.canSend(p, Far.TYPE)) return;
        ServerLevel level = p.serverLevel();
        BlockPos middle = plan.middle(p.blockPosition());
        Object key = List.of(plan.ns, middle);
        if (key.equals(SENT.put(p, key))) return;
        java.util.concurrent.CompletableFuture.supplyAsync(() -> plan.far(middle), Util.backgroundExecutor()).thenAcceptAsync(f -> {
            if (f != null && p.level() == level && !p.hasDisconnected()) ServerPlayNetworking.send(p, f);
        }, p.server);
    }

    /** The leaves of the trees that grow in a zone, and how much of its ground they cover. Null where there are none. */
    public static Map.Entry<net.minecraft.world.level.block.state.BlockState, Float> trees(JsonObject zone) {
        net.minecraft.world.level.block.state.BlockState leaf = null;
        float cover = 0;
        for (JsonObject s : Content.objects(zone, "scatter")) {
            Build b = Build.get(Content.str(s, "prefab", ""));
            if (b == null) continue;
            for (var v : b.palette()) if (v.is(net.minecraft.tags.BlockTags.LEAVES)) {
                if (leaf == null) leaf = v;
                cover += (float) (Content.num(s, "chance", 1) * Content.num(s, "count", 1) * b.sx * b.sz * .7 / 256);
                break;
            }
        }
        return leaf == null ? null : Map.entry(leaf, Math.min(.85f, cover));
    }

    public static net.minecraft.world.level.block.state.BlockState state(String text) {
        return Build.state(text);
    }

    /** Every block of a building as {@link #shape} meets it, exchanges included. */
    public static List<net.minecraft.world.level.block.state.BlockState> palette(String build) {
        String[] lines = build.split("\n");
        Build b = Build.get(lines[0]);
        return b == null ? List.of() : List.of(Changes.swapped(b.palette(), List.of(lines).subList(1, lines.length)));
    }

    /** What a building looks like from far away. Slow, not for the main thread. */
    public static Shape shape(String build, java.util.function.ToIntBiFunction<net.minecraft.world.level.block.state.BlockState, net.minecraft.core.Direction> paint) {
        String[] lines = build.split("\n");
        Build b = Build.get(lines[0]);
        return b == null ? new Shape(new float[0], new int[0]) : b.shape(List.of(lines).subList(1, lines.length), paint);
    }

    /** Every road as a line of points on which one can stand. Empty until they are ready. */
    public static List<List<Vec3>> roads(MinecraftServer server, String ns) {
        ServerLevel level = Worldkeepers.level(server, ns);
        Plan p = level == null ? null : Plan.of(level);
        return p == null ? List.of() : p.lines();
    }

    /** True for a block that belongs to a site or a small place of ours and was not put there by a player. */
    public static boolean ours(ServerLevel level, BlockPos pos) {
        Plan p = Plan.of(level);
        return p != null && !p.flat && p.inside(pos, 0) && !p.placed.contains(pos.asLong());
    }

    /** The site whose box, widened by margin, holds this place, or null. */
    public static Site siteAt(ServerLevel level, BlockPos pos, int margin) {
        Plan p = Plan.of(level);
        if (p != null) for (Place q : p.places) if (q.site().box().inflatedBy(margin).isInside(pos)) return q.site();
        return null;
    }

    /** Where a named point or a site lies ("buried_sun:mines", "buried_sun:west_line"), or null. Also finds people and bosses. Needs no loaded chunk. */
    public static BlockPos find(MinecraftServer server, String fullId) {
        GlobalPos at = Travel.locate(server, fullId);
        return at == null ? null : at.pos();
    }

    /** Like {@link #find}, with the dimension. */
    public static GlobalPos locate(MinecraftServer server, String fullId) {
        return Travel.locate(server, fullId);
    }

    /** To the arrival point of a world, a site or a point. Always lands safely. */
    public static void warp(ServerPlayer player, String target) {
        Travel.warp(player, target);
    }

    /** To any place, with the same care. */
    public static void warp(ServerPlayer player, ServerLevel level, BlockPos pos) {
        Travel.go(player, level, pos, player.getYRot());
    }

    /** Where the return stone leads: the bound place, else the city. */
    public static boolean travels(ServerPlayer player) {
        return Travel.MOVING.containsKey(player.getUUID());
    }

    public static void home(ServerPlayer player) {
        Travel.home(player);
    }

    /** Binds the return stone to a place in the player's present world. */
    public static void bind(ServerPlayer player, BlockPos pos) {
        Travel.bind(player, pos);
    }

    /** Lays a building over a site, block by block from the middle, now or as soon as its chunks are loaded. */
    public static void put(MinecraftServer server, String siteId, String buildId) {
        Changes.layer(server, siteId, "put", buildId);
    }

    /** Distance along x to the mirrored half of a world, 0 when it has none. */
    public static int mirror(String ns) {
        return Content.integer(Content.obj(Content.world(ns), "gen"), "mirror", 0);
    }

    // ------------------------------------------------------------ for the mixins

    /** Null leaves the choice to the game. */
    public static BlockPos firstSpawn(ServerLevel level) {
        Plan p = Plan.of(level);
        if (p == null || p.flat) return null;
        BlockPos at = p.spawn();
        if (at != null) level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, level.getServer());
        return at;
    }

    public static void placed(ServerLevel level, BlockPos pos) {
        Plan p = Plan.of(level);
        if (p != null && p.inside(pos, 24) && p.placed.add(pos.asLong())) p.setDirty();
    }

    /** True where only our own blocks may be written while a chunk is made. */
    public static boolean guarded(ServerLevel level, BlockPos pos, IntSupplier ground) {
        if (level.dimension() != Level.OVERWORLD || SiteFeature.OWN.get()) return false;
        Plan p = Plan.of(level);
        return p != null && !p.flat && p.guarded(pos, ground);
    }

    /** True where the game's own villages and ruins would touch a site. */
    public static boolean crowded(net.minecraft.world.level.chunk.ChunkGenerator generator, int x, int z) {
        for (Plan p : Plan.all()) {
            if (p.generator != generator || !p.wild) continue;
            for (Place q : p.places) {
                BoundingBox b = q.site().box();
                if (x > b.minX() - 110 && x < b.maxX() + 110 && z > b.minZ() - 110 && z < b.maxZ() + 110) return true;
            }
        }
        return false;
    }
}
