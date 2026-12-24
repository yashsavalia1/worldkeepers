package dev.worldkeepers.portal;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.world.Gate;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.BiConsumer;

/** Portals the players build themselves, block by block as the plan shows them. */
public final class Portals {
    /** item opens the way to a world. how: one plain line for the journal. */
    public record Key(String item, String to, String how) {}

    /** grid is the front view, rows from the top, '.' is the light and ' ' does not matter. blocks: what a letter stands for. home: the world it is built in. */
    public record Frame(String id, String name, String home, List<String> grid, Map<Character, String> blocks, List<Key> keys) {
        public int width() {
            return grid.getFirst().length();
        }
    }

    public static final List<Frame> FRAMES = read();

    static final ResourceLocation FIRST = Worldkeepers.id("portals");

    private Portals() {}

    private static List<Frame> read() {
        List<Frame> out = new ArrayList<>();
        for (String section : List.of("worlds", "gates")) Design.section(section).entrySet().forEach(e -> {
            List<JsonObject> all = Content.objects(e.getValue().getAsJsonObject(), "portals");
            if (all.isEmpty()) return;
            JsonObject first = all.getFirst();
            List<String> grid = new ArrayList<>();
            first.getAsJsonArray("grid").forEach(r -> grid.add(r.getAsString()));
            Map<Character, String> blocks = new LinkedHashMap<>();
            Content.obj(first, "key").entrySet().forEach(k -> blocks.put(k.getKey().charAt(0), k.getValue().getAsString()));
            List<Key> keys = new ArrayList<>();
            for (JsonObject p : all) p.getAsJsonArray("light").forEach(l -> keys.add(new Key(l.getAsString(), Content.str(p, "to", ""), Content.str(p, "how", ""))));
            // Both portals between the groups stand in the Workshop.
            out.add(new Frame(e.getKey(), Content.str(first, "name", ""), section.equals("worlds") ? e.getKey() : "workshop", List.copyOf(grid), blocks, List.copyOf(keys)));
        });
        return List.copyOf(out);
    }

    // ------------------------------------------------------------ a frame in the world

    /** right: where the right side of the picture lies. at: the block on the bottom left. */
    public record Stand(Frame frame, BlockPos at, Direction right) {
        void cells(BiConsumer<BlockPos, Character> each) {
            int rows = frame.grid.size();
            for (int r = 0; r < rows; r++) for (int c = 0; c < frame.width(); c++) {
                char what = frame.grid.get(r).charAt(c);
                if (what != ' ') each.accept(at.relative(right, c).above(rows - 1 - r), what);
            }
        }

        public Look look(Level level) {
            Map<BlockPos, String> missing = new LinkedHashMap<>();
            List<BlockPos> wrong = new ArrayList<>();
            int[] good = {0};
            cells((p, what) -> {
                BlockState s = level.getBlockState(p);
                boolean free = s.is(WorldSystem.GATE) || s.canBeReplaced();
                if (what == '.') {
                    if (!free) wrong.add(p);
                } else if (s.is(block(frame.blocks.get(what))) || level.getBlockEntity(p) instanceof Part.Entry e && e.id.equals(frame.blocks.get(what))) good[0]++;
                else {
                    missing.put(p, frame.blocks.get(what));
                    if (!free) wrong.add(p);
                }
            });
            return new Look(missing, wrong, good[0]);
        }

        private BlockPos middle() {
            return at.relative(right, frame.width() / 2);
        }

        private String spot() {
            BlockPos p = middle();
            return p.getX() + " " + p.getY() + " " + p.getZ();
        }

        /** Whether it belongs to the world and not to a player. */
        public boolean fixed(Level level) {
            boolean[] out = {false};
            cells((p, what) -> out[0] |= level.getBlockState(p).is(Part.BLOCK));
            return out[0];
        }

        /** Two steps in front of the light, on the side where somebody stands. */
        private BlockPos before(Vec3 who) {
            Direction out = right.getClockWise();
            Vec3 v = who.subtract(Vec3.atCenterOf(middle()));
            return middle().relative(v.x * out.getStepX() + v.z * out.getStepZ() < 0 ? out.getOpposite() : out, 2);
        }
    }

    /** missing: where which block still has to go. wrong: what is in the way. good: how many are right. */
    public record Look(Map<BlockPos, String> missing, List<BlockPos> wrong, int good) {
        public boolean done() {
            return missing.isEmpty() && wrong.isEmpty();
        }
    }

    public static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    private static boolean known(Frame f) {
        return f.blocks.values().stream().noneMatch(b -> block(b) == Blocks.AIR);
    }

    /** The frame somebody means who clicks this block: the one with the most right blocks. Null when there is nothing of it here. */
    public static Stand find(Level level, BlockPos clicked, Frame f, Direction facing) {
        Stand best = null;
        long most = 0;
        int rows = f.grid.size();
        if (known(f)) for (Direction right : Direction.Plane.HORIZONTAL) for (int r = 0; r < rows; r++) for (int c = 0; c < f.width(); c++) {
            if (f.grid.get(r).charAt(c) == ' ') continue;
            int up = rows - 1 - r;
            Stand s = new Stand(f, clicked.relative(right, -c).below(up), right);
            Look look = s.look(level);
            // Few wrong blocks, then from the ground up, then as the player sees it.
            long score = look.good * 1_000_000L - look.wrong.size() * 1000L - up * 10L + (right == facing.getClockWise() ? 1 : 0);
            if (look.good == 0 || best != null && score <= most) continue;
            best = s;
            most = score;
        }
        return best;
    }

    /** Where a key leads from a world, and from there back again. Null where this portal cannot stand. */
    public static String leads(Frame f, Key k, String here) {
        if (here.equals(k.to)) return f.home;
        return here.equals(f.home) || f.keys.stream().anyMatch(o -> o.to.equals(here)) ? k.to : null;
    }

    // ------------------------------------------------------------ the key

    private static Map.Entry<Frame, Key> key(ItemStack stack) {
        if (stack.isEmpty()) return null;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (Frame f : FRAMES) for (Key k : f.keys) if (k.item.equals(id)) return Map.entry(f, k);
        return null;
    }

    private static InteractionResult click(Player player, Level level, BlockPos pos, ItemStack held) {
        var k = player.isSpectator() ? null : key(held);
        Stand s = k == null ? null : find(level, pos, k.getKey(), player.getDirection());
        if (s == null) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p) use(p, s, k.getValue(), leads(k.getKey(), k.getValue(), Worldkeepers.ns(level)));
        return InteractionResult.SUCCESS;
    }

    /** Opens the portal, or shows what is not right yet. */
    public static void use(ServerPlayer p, Stand s, Key k, String to) {
        if (s.fixed(p.level())) {
            tell(p, "This portal leads back to " + the(s.frame.home) + ". Walk in.");
            return;
        }
        if (to == null) {
            elsewhere(p, s.frame);
            return;
        }
        Look look = s.look(p.level());
        if (look.done()) {
            light(p.serverLevel(), s, to);
            tell(p, "This portal now leads to " + the(to) + ". Walk in.");
            return;
        }
        show(p, look);
    }

    private static void elsewhere(ServerPlayer p, Frame f) {
        tell(p, "This portal has to stand in " + the(f.home) + ".");
    }

    private static void show(ServerPlayer p, Look look) {
        Fx.send(p, new Shown(Shown.BLOCKS, 300, List.copyOf(look.missing.keySet()), look.missing.values().stream().map(b -> Block.getId(block(b).defaultBlockState())).toList()));
        Fx.send(p, new Shown(Shown.WRONG, 300, look.wrong, List.of()));
        if (look.missing.isEmpty()) {
            tell(p, "Something stands inside the frame. Take out what is marked red.");
            return;
        }
        Map<String, Integer> all = new LinkedHashMap<>();
        look.missing.values().forEach(b -> all.merge(Design.name(b), 1, Integer::sum));
        tell(p, "Still missing: " + String.join(", ", all.entrySet().stream().map(e -> e.getValue() + " x " + e.getKey()).toList()) + (look.wrong.isEmpty() ? "" : ". Red is in the way."));
    }

    public static void light(ServerLevel level, Stand s, String to) {
        s.cells((p, what) -> {
            if (what != '.') return;
            Gate.light(level, p, s.right.getAxis(), to, s.frame.id, s.at, s.right);
            level.sendParticles(ParticleTypes.END_ROD, p.getX() + .5, p.getY() + .5, p.getZ() + .5, 4, .3, .3, .3, .04);
        });
        level.playSound(null, s.at, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 1.2f);
        Facts.set(level.getServer(), fact(level, s.frame.id), s.spot());
    }

    /** Where the lit portal of a world stands, for maps. */
    private static String fact(Level level, String frame) {
        return Worldkeepers.ns(level) + ":portal_" + frame;
    }

    private static Stand stand(Gate.Entry e) {
        return FRAMES.stream().filter(f -> f.id.equals(e.frame)).findFirst().map(f -> new Stand(f, e.at, e.right)).orElse(null);
    }

    /** A light went out. */
    public static void out(ServerLevel level, Gate.Entry e) {
        Stand s = stand(e);
        if (s == null) return;
        MinecraftServer server = level.getServer();
        String ns = Worldkeepers.ns(level), way = ns + ":way_back";
        if (Facts.get(server, way).equals(s.spot())) Facts.set(server, way, null);
        // The map goes back to showing the one that belongs to the world.
        if (Facts.get(server, fact(level, e.frame)).equals(s.spot())) Facts.set(server, fact(level, e.frame), s.frame == to(ns) ? Facts.get(server, way) : null);
    }

    /** Somebody stands in the light. */
    public static void enter(ServerPlayer p, Gate.Entry e) {
        if (WorldSystem.travels(p)) return;
        ServerLevel level = p.serverLevel();
        Stand s = stand(e);
        Look look = s == null ? null : s.look(level);
        if (look != null && look.missing.isEmpty()) {
            CompoundTag from = Keeper.of(p).sub("portal_from");
            String here = Worldkeepers.ns(level);
            if (s.fixed(level)) {
                // Out of the portal one went in, or into the town for whoever came another way.
                CompoundTag was = from.getCompound(here);
                if (was.getString("world").equals(e.to)) WorldSystem.warp(p, Worldkeepers.level(p.server, e.to), BlockPos.of(was.getLong("at")));
                else WorldSystem.warp(p, e.to);
                return;
            }
            CompoundTag now = new CompoundTag();
            now.putString("world", here);
            now.putLong("at", s.before(p.position()).asLong());
            from.put(e.to, now);
            THROUGH.put(p.getUUID(), e.to);
            WorldSystem.warp(p, e.to);
            return;
        }
        // A corner is gone. No light touches it, so nothing noticed before.
        BlockPos at = e.getBlockPos();
        level.removeBlock(at, false);
        if (s != null) {
            s.cells((q, what) -> {
                if (what == '.' && level.getBlockState(q).is(WorldSystem.GATE)) level.removeBlock(q, false);
            });
            show(p, look);
        }
    }

    // ------------------------------------------------------------ the way back

    /** Who is on the way through a portal, and where to. */
    private static final Map<UUID, String> THROUGH = new HashMap<>();

    /** The frame that leads into a world. */
    private static Frame to(String ns) {
        return FRAMES.stream().filter(f -> f.keys.stream().anyMatch(k -> k.to.equals(ns))).findFirst().orElse(null);
    }

    /** The first one who comes through a portal finds the same frame in the town. tries: its land may still be loading. */
    private static void back(ServerPlayer p, ServerLevel level, int tries) {
        String ns = Worldkeepers.ns(level);
        Frame f = to(ns);
        if (f == null || !known(f) || p.level() != level) return;
        String[] was = Facts.get(p.server, ns + ":way_back").split(" ");
        if (was.length == 3) {
            BlockPos at = new BlockPos(Integer.parseInt(was[0]), Integer.parseInt(was[1]), Integer.parseInt(was[2]));
            if (!level.hasChunkAt(at) || level.getBlockState(at.above()).is(WorldSystem.GATE)) return;
        }
        BlockPos spawn = Gate.spawn(level) == null ? p.blockPosition() : Gate.spawn(level);
        WorldSystem.Site site = WorldSystem.siteAt(level, spawn, 8);
        BlockPos town = site == null ? spawn : site.center();
        var wish = Gate.marks(level, "portal_back").entrySet().stream().findFirst().orElse(null);
        Stand s;
        if (wish == null) s = room(level, f, spawn, town, Gate.marks(level, "").keySet());
        else s = level.hasChunkAt(wish.getKey()) ? facing(f, wish.getKey(), wish.getValue().getValue().rotate(Direction.EAST), town) : null;
        if (s != null) raise(level, s);
        else if (tries < 10) Sched.in(40, () -> back(p, level, tries + 1));
        else Worldkeepers.LOG.error("No room for the portal back in {}, it needs a mark portal_back", ns);
    }

    /** On the blocks an author marked, its front to the town. */
    public static Stand facing(Frame f, BlockPos mark, Direction along, BlockPos town) {
        BlockPos at = mark.relative(along, -f.width() / 2);
        Direction away = along.getCounterClockWise();
        boolean back = (mark.getX() - town.getX()) * away.getStepX() + (mark.getZ() - town.getZ()) * away.getStepZ() < 0;
        return back ? new Stand(f, at.relative(along, f.width() - 1), along.getOpposite()) : new Stand(f, at, along);
    }

    /** Builds the frame that belongs to a world, lit. */
    public static void raise(ServerLevel level, Stand s) {
        s.cells((p, what) -> {
            if (what != '.') Part.put(level, p, s.frame.blocks.get(what));
        });
        light(level, s, s.frame.home);
        Facts.set(level.getServer(), Worldkeepers.ns(level) + ":way_back", s.spot());
    }

    /** Free flat ground close to where one arrives, its front to the town. taken: where something else will stand. */
    public static Stand room(ServerLevel level, Frame f, BlockPos spawn, BlockPos town, Set<BlockPos> taken) {
        for (int pass = 0; pass < 3; pass++) {
            Stand best = null;
            int least = Integer.MAX_VALUE;
            for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) {
                int far = dx * dx + dz * dz;
                if (far < 30 || far >= least) continue;
                BlockPos c = spawn.offset(dx, 0, dz);
                Direction away = Direction.getNearest(c.getX() - town.getX(), 0, c.getZ() - town.getZ());
                // First only where also the one who arrives sees the front.
                if (away.getAxis() == Direction.Axis.Y || pass == 0 && dx * away.getStepX() + dz * away.getStepZ() < 3) continue;
                for (int dy : new int[]{0, -1, 1, -2, 2, -3, 3}) {
                    Stand s = new Stand(f, c.above(dy).relative(away.getClockWise(), -f.width() / 2), away.getClockWise());
                    if (!fits(level, s, away, pass < 2 ? 2 : 0, pass < 2 ? 3 : 1, taken)) continue;
                    best = s;
                    least = far;
                    break;
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    /** Level ground and air, with room to walk around it. */
    private static boolean fits(ServerLevel level, Stand s, Direction away, int side, int front, Set<BlockPos> taken) {
        for (int i = -side; i < s.frame.width() + side; i++) for (int k = -front; k <= front; k++) {
            BlockPos q = s.at.relative(s.right, i).relative(away, k);
            if (!level.hasChunkAt(q) || !level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP)) return false;
            for (int y = 0; y < s.frame.grid.size(); y++) {
                BlockState there = level.getBlockState(q.above(y));
                if (!there.canBeReplaced() || !there.getFluidState().isEmpty() || taken.contains(q.above(y))) return false;
            }
        }
        return level.getEntitiesOfClass(LivingEntity.class, AABB.encapsulatingFullBlocks(s.at, s.at.relative(s.right, s.frame.width() - 1).above(s.frame.grid.size() - 1))).isEmpty();
    }

    // ------------------------------------------------------------ who was where

    private static boolean ours(String ns) {
        return Design.section("worlds").has(ns);
    }

    /** Whether a player has ever been in a world. tag: their Keeper, or Keeper.local on the client. */
    public static boolean been(CompoundTag tag, String ns) {
        return ns.equals("firstmark") || tag.getCompound("portals").getBoolean(ns) || tag.getCompound("ui_worlds").contains(ns);
    }

    public static boolean been(ServerPlayer p, String ns) {
        return been(Keeper.of(p).tag(), ns);
    }

    /** Whether anybody on this server has ever been there. */
    public static boolean reached(MinecraftServer server, String ns) {
        return ns.equals("firstmark") || Facts.get(server, ns + ":reached").equals("yes");
    }

    public static void arrived(ServerPlayer p, String ns) {
        if (!ours(ns) || Keeper.of(p).sub("portals").getBoolean(ns)) return;
        Keeper.of(p).sub("portals").putBoolean(ns, true);
        Keeper.of(p).sync();
        Facts.set(p.server, ns + ":reached", "yes");
        Hooks.signal(p, "portal:" + ns);
    }

    // ------------------------------------------------------------ words and pictures

    /** "the Clock Museum" */
    public static String the(String ns) {
        String name = Content.str(Design.world(ns), "name", ns);
        return name.startsWith("The ") ? "the " + name.substring(4) : name;
    }

    private static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    /** What the client draws for a while: see-through blocks, red boxes around what is in the way, or a faint outline on the ground. The next one of its kind replaces it. */
    public record Shown(int kind, int ticks, List<BlockPos> at, List<Integer> states) implements CustomPacketPayload {
        public static final int BLOCKS = 0, WRONG = 1, GROUND = 2;
        public static final Type<Shown> TYPE = new Type<>(Worldkeepers.id("portal_shown"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shown> CODEC = StreamCodec.of((buf, s) -> {
            buf.writeVarInt(s.kind);
            buf.writeVarInt(s.ticks);
            buf.writeCollection(s.at, (b, p) -> b.writeBlockPos(p));
            buf.writeCollection(s.states, (b, i) -> b.writeVarInt(i));
        }, buf -> new Shown(buf.readVarInt(), buf.readVarInt(), buf.readList(b -> b.readBlockPos()), buf.readList(b -> b.readVarInt())));

        @Override
        public Type<Shown> type() {
            return TYPE;
        }
    }

    /** Outlines on the ground where a world would like its portal, as long as nothing is lit there. */
    private static void suggest(ServerLevel level) {
        if (level.players().isEmpty()) return;
        var places = Gate.marks(level, "portal_place");
        if (places.isEmpty()) return;
        for (ServerPlayer p : level.players()) {
            List<BlockPos> ground = new ArrayList<>();
            places.forEach((at, what) -> {
                Frame f = FRAMES.stream().filter(x -> x.id.equals(what.getKey().contains(":") ? what.getKey().substring(13) : Worldkeepers.ns(level))).findFirst().orElse(null);
                if (f == null || !at.closerThan(p.blockPosition(), 40) || !level.isLoaded(at) || level.getBlockState(at.above()).is(WorldSystem.GATE)) return;
                Direction right = what.getValue().rotate(Direction.EAST);
                for (int c = 0; c < f.width(); c++) ground.add(at.relative(right, c - f.width() / 2));
            });
            if (!ground.isEmpty()) Fx.send(p, new Shown(Shown.GROUND, 50, ground, List.of()));
        }
    }

    public static void init() {
        Part.init();
        PayloadTypeRegistry.playS2C().register(Shown.TYPE, Shown.CODEC);
        // Before a block shows its text.
        UseBlockCallback.EVENT.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(FIRST, (player, level, hand, hit) -> click(player, level, hit.getBlockPos(), player.getItemInHand(hand)));
        // Nothing of the frame is there yet: the whole picture, right where one looks.
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack held = player.getItemInHand(hand);
            var k = player.isSpectator() ? null : key(held);
            if (k == null || !(player instanceof ServerPlayer p)) return InteractionResultHolder.pass(held);
            Frame f = k.getKey();
            if (leads(f, k.getValue(), Worldkeepers.ns(level)) == null) elsewhere(p, f);
            else {
                HitResult hit = p.pick(8, 1, false);
                if (known(f) && hit.getType() == HitResult.Type.BLOCK) {
                    Direction right = p.getDirection().getClockWise();
                    show(p, new Stand(f, ((BlockHitResult) hit).getBlockPos().relative(((BlockHitResult) hit).getDirection()).relative(right, -f.width() / 2), right).look(level));
                }
                tell(p, k.getValue().how);
            }
            return InteractionResultHolder.success(held);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> {
            String ns = Worldkeepers.ns(to);
            arrived(p, ns);
            if (ns.equals(THROUGH.remove(p.getUUID()))) back(p, to, 0);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> THROUGH.clear());
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.getGameTime() % 40 == 0) suggest(level);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            for (Frame f : FRAMES) if (!known(f)) Worldkeepers.LOG.error("{} has parts that are no blocks: {}", f.name, f.blocks.values().stream().filter(b -> block(b) == Blocks.AIR).toList());
            // A save from the time when the story opened the gates.
            Design.section("worlds").keySet().forEach(ns -> {
                if (!Facts.get(server, ns + ":gate").equals("open")) return;
                Facts.set(server, ns + ":gate", null);
                Facts.set(server, ns + ":reached", "yes");
            });
        });
        Throne.init();
    }
}
