package friends;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.events.*;
import dev.worldkeepers.ride.Kind;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.skills.SkillProbe;
import dev.worldkeepers.skills.Tree;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.story.Votes;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.NightShift;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.InetAddress;
import java.nio.file.*;
import java.util.*;
import java.util.stream.StreamSupport;

/** One method per order. Runs on the server thread. */
final class Verbs {
    private Verbs() {}

    static MinecraftServer s() {
        return Stage.server;
    }

    static ServerPlayer p(String name) {
        ServerPlayer p = s().getPlayerList().getPlayerByName(name);
        if (p == null) throw new IllegalArgumentException("no player " + name);
        return p;
    }

    static Object invoke(Object of, String method) {
        try {
            var m = of.getClass().getDeclaredMethod(method);
            m.setAccessible(true);
            return m.invoke(of);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** What Minecraft's own private fields are called in the released game. */
    private static final List<String> NAMES = List.of(System.getProperty("friends.names", "").split(","));

    static Object field(Object of, String name) {
        try {
            for (Class<?> c = of instanceof Class<?> k ? k : of.getClass(); c != null; c = c.getSuperclass()) for (Field f : c.getDeclaredFields()) if (f.getName().equals(name) || NAMES.contains(name + "=" + f.getName())) {
                f.setAccessible(true);
                return f.get(of instanceof Class<?> ? null : of);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        throw new IllegalArgumentException(of + " has no " + name);
    }

    /** A static method that is not public. */
    static Object run(Class<?> of, String method, Object... args) {
        try {
            for (var m : of.getDeclaredMethods()) if (m.getName().equals(method) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(null, args);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e.getCause() == null ? e : e.getCause());
        }
        throw new IllegalArgumentException(of + " has no " + method);
    }

    static double call(Object of, String method) {
        try {
            var m = of.getClass().getDeclaredMethod(method);
            m.setAccessible(true);
            return ((Number) m.invoke(of)).doubleValue();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // --- the server ---------------------------------------------------------------------------------------------------

    /** The test server has one. The only final number of the list, whatever it is called in the released game. */
    private static void seats() throws ReflectiveOperationException {
        for (Field f : net.minecraft.server.players.PlayerList.class.getDeclaredFields()) {
            int m = f.getModifiers();
            if (f.getType() != int.class || java.lang.reflect.Modifier.isStatic(m) || !java.lang.reflect.Modifier.isFinal(m)) continue;
            f.setAccessible(true);
            f.setInt(s().getPlayerList(), 8);
        }
    }

    /** Only this Mac can reach it. */
    static Object port(String[] a) throws Exception {
        seats();
        s().setUsesAuthentication(false);
        s().getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"), Integer.parseInt(a[0]));
        return "open";
    }

    /** seek PLAYER BLOCK RADIUS DOWN UP: the nearest block of this kind. */
    static Object seek(String[] a) {
        ServerPlayer p = p(a[0]);
        int r = Integer.parseInt(a[2]);
        BlockPos me = p.blockPosition(), best = null;
        for (BlockPos b : BlockPos.betweenClosed(me.offset(-r, -Integer.parseInt(a[3]), -r), me.offset(r, Integer.parseInt(a[4]), r)))
            if (BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString().equals(a[1]) && (best == null || b.distSqr(me) < best.distSqr(me))) best = b.immutable();
        return best == null ? List.of() : List.of(best.getX(), best.getY(), best.getZ());
    }

    /** shoulder PLAYER: what is in the hand goes into its place next to the armour, as by the inventory. */
    static Object shoulder(String[] a) {
        return dev.emi.trinkets.api.TrinketItem.equipItem(p(a[0]), p(a[0]).getMainHandItem());
    }

    /** fill PLAYER [ITEM COUNT ...]: these things into the backpack this player wears. */
    static Object fill(String[] a) throws ReflectiveOperationException {
        ServerPlayer p = p(a[0]);
        Class<?> bag = Class.forName("com.tiviacz.travelersbackpack.component.ComponentUtils");
        for (var m : bag.getMethods()) if (m.getName().equals("getBackpackWrapper") && m.getParameterCount() == 1) {
            Object wrapper = m.invoke(null, p), storage = wrapper.getClass().getMethod("getStorage").invoke(wrapper);
            for (int i = 1; i + 1 < a.length; i += 2) for (var set : storage.getClass().getMethods()) if (set.getName().equals("setStackInSlot"))
                set.invoke(storage, (i - 1) / 2 * 5, new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(a[i])), Integer.parseInt(a[i + 1])));
        }
        return "on";
    }

    /** kit PLAYER: accessories in their order, the backpack with everything in it, the game's level and ours. */
    static Object kit(String[] a) throws ReflectiveOperationException {
        ServerPlayer p = p(a[0]);
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("places", dev.worldkeepers.combat.Accessories.stacks(p).stream().map(x -> x.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(x.getItem()).toString()).toList());
        for (var m : Class.forName("com.tiviacz.travelersbackpack.component.ComponentUtils").getMethods()) if (m.getName().equals("getWearingBackpack")) {
            ItemStack x = (ItemStack) m.invoke(null, p);
            o.put("backpack", x.isEmpty() ? "" : x.save(p.registryAccess()).toString());
        }
        o.put("experience", p.experienceLevel + " " + Math.round(p.experienceProgress * 100));
        var tag = Keeper.of(p).tag();
        o.put("level", tag.getInt("level") + " " + tag.getInt("xp"));
        o.put("tree", String.valueOf(tag.get("tree")));
        return o;
    }

    /** edge PLAYER RADIUS: the nearest place to stand with nothing at all beside it, and the way out. */
    static Object edge(String[] a) {
        ServerPlayer p = p(a[0]);
        ServerLevel l = p.serverLevel();
        var top = net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING;
        int r = Integer.parseInt(a[1]), low = l.getMinBuildHeight(), px = p.getBlockX(), pz = p.getBlockZ();
        List<Integer> best = List.of();
        double near = 1e9;
        for (int x = px - r; x <= px + r; x++) for (int z = pz - r; z <= pz + r; z++) {
            double d = Math.hypot(x - px, z - pz);
            int y = d < near && l.hasChunk(x >> 4, z >> 4) ? l.getHeight(top, x, z) : low;
            if (y <= low || Math.abs(y - p.getY()) > 8) continue;
            for (var way : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                boolean free = true;
                for (int k = 1; k < 8 && free; k++) free = l.hasChunk(x + way.getStepX() * k >> 4, z + way.getStepZ() * k >> 4) && l.getHeight(top, x + way.getStepX() * k, z + way.getStepZ() * k) <= low;
                if (!free) continue;
                near = d;
                best = List.of(x, y, z, way.getStepX(), way.getStepZ());
                break;
            }
        }
        return best;
    }

    /** house PLAYER RADIUS: the lowest cell of the pipe under the nearest hanging house, how far it has grown, and the first solid block below. */
    static Object house(String[] a) throws ReflectiveOperationException {
        ServerPlayer p = p(a[0]);
        ServerLevel l = p.serverLevel();
        BlockPos pipe = (BlockPos) Class.forName("dev.worldkeepers.world.Ladders").getMethod("near", ServerLevel.class, BlockPos.class, int.class).invoke(null, l, p.blockPosition(), Integer.parseInt(a[1]));
        if (pipe == null) return List.of();
        l.getChunk(pipe);
        BlockPos at = pipe;
        while (l.getBlockState(at.below()).is(l.getBlockState(pipe).getBlock())) at = at.below();
        BlockPos ground = at.below();
        while (l.getBlockState(ground).isAir() && ground.getY() > l.getMinBuildHeight()) ground = ground.below();
        return List.of(pipe.getX(), pipe.getY(), pipe.getZ(), pipe.getY() - at.getY(), ground.getY(), BuiltInRegistries.BLOCK.getKey(l.getBlockState(pipe).getBlock()).toString());
    }

    /** The port of a world that was opened to the network, for games without an account. */
    static Object lan(String[] a) {
        s().setUsesAuthentication(false);
        return s().isPublished() ? s().getPort() : 0;
    }

    static Object pace(String[] a) {
        Stage.paced = a[0].equals("on");
        // Real games are judged like on any server. Scripted players hang in the air, so they need the leave to.
        if (s().isDedicatedServer()) s().setFlightAllowed(!Stage.paced || a.length > 1);
        return Stage.paced;
    }

    static Object quit(String[] a) {
        Bot.ALL.values().stream().toList().forEach(Bot::leave);
        s().halt(false);
        return "bye";
    }

    /** What people see and what stays awake, in chunks. */
    static Object view(String[] a) {
        s().getPlayerList().setViewDistance(Integer.parseInt(a[0]));
        s().getPlayerList().setSimulationDistance(Integer.parseInt(a[1]));
        return "ok";
    }

    /** An automatic save. With an argument: waits until everything is on the disk, like leaving the game. */
    static Object save(String[] a) {
        long t = System.nanoTime();
        s().saveEverything(true, a.length > 0, false);
        return ms(System.nanoTime() - t);
    }

    /** What takes how long in an automatic save, in milliseconds. */
    static Object parts(String[] a) {
        Map<String, Object> o = new LinkedHashMap<>();
        long t = System.nanoTime();
        s().getPlayerList().saveAll();
        o.put("players", ms(System.nanoTime() - t));
        t = System.nanoTime();
        for (ServerLevel l : s().getAllLevels()) l.getDataStorage().save();
        o.put("data", ms(System.nanoTime() - t));
        t = System.nanoTime();
        for (ServerLevel l : s().getAllLevels()) l.getChunkSource().save(false);
        o.put("chunks", ms(System.nanoTime() - t));
        t = System.nanoTime();
        s().saveEverything(true, false, false);
        o.put("entities and the rest", ms(System.nanoTime() - t));
        return o;
    }

    /** The game-test server forgets what time it was, the real one does not. */
    static Object clock(String[] a) {
        ServerLevelData d = (ServerLevelData) s().overworld().getLevelData();
        if (a.length > 0) d.setGameTime(Long.parseLong(a[0]));
        return d.getGameTime();
    }

    static Object cmd(String[] a) {
        List<String> out = new ArrayList<>();
        CommandSource into = new CommandSource() {
            public void sendSystemMessage(Component c) { out.add(c.getString()); }
            public boolean acceptsSuccess() { return true; }
            public boolean acceptsFailure() { return true; }
            public boolean shouldInformAdmins() { return false; }
        };
        var source = a[0].isEmpty() ? s().createCommandSourceStack() : p(a[0]).createCommandSourceStack();
        s().getCommands().performPrefixedCommand(source.withPermission(4).withSource(into), a[1]);
        return out;
    }

    static double ms(long nanos) {
        return Math.round(nanos / 1e4) / 100d;
    }

    /** Tick times since the last call, entities, chunks, memory and everything static that can grow. */
    static Object stats(String[] a) {
        Map<String, Object> o = new LinkedHashMap<>();
        List<Long> t = new ArrayList<>(Stage.TICKS);
        Stage.TICKS.clear();
        Collections.sort(t);
        if (!t.isEmpty()) {
            o.put("ticks", t.size());
            o.put("avg", ms((long) t.stream().mapToLong(x -> x).average().orElse(0)));
            o.put("p99", ms(t.get(t.size() * 99 / 100)));
            o.put("max", ms(t.getLast()));
            o.put("over50", t.stream().filter(x -> x > 50_000_000L).count());
            o.put("over200", t.stream().filter(x -> x > 200_000_000L).count());
        }
        o.put("stalls", Stage.STALLS.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(4).map(e -> e.getValue() + " ms " + e.getKey()).toList());
        Stage.STALLS.clear();
        o.put("frozen", ms(Stage.FROZEN.getOrDefault("all", 0L)));
        Stage.FROZEN.clear();
        long gc = java.lang.management.ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b -> b.getCollectionTime()).sum();
        o.put("gc", gc - Stage.gc);
        System.gc();
        Stage.gc = java.lang.management.ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b -> b.getCollectionTime()).sum();
        Runtime r = Runtime.getRuntime();
        o.put("mb", r.totalMemory() - r.freeMemory() >> 20);
        Map<String, Integer> es = new TreeMap<>();
        int n = 0, chunks = 0;
        for (ServerLevel l : s().getAllLevels()) {
            for (Entity e : l.getAllEntities()) {
                n++;
                es.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
            }
            chunks += l.getChunkSource().getLoadedChunksCount();
        }
        o.put("entities", n);
        o.put("chunks", chunks);
        o.put("most", es.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(6).map(e -> e.getKey() + "*" + e.getValue()).toList());
        o.put("statics", statics());
        return o;
    }

    private static List<Class<?>> classes;

    /** Sizes of all static collections of the mod, plus public static maps of saved data. */
    static Map<String, Integer> statics() {
        if (classes == null) {
            classes = new ArrayList<>();
            for (Path root : FabricLoader.getInstance().getModContainer("worldkeepers").orElseThrow().getRootPaths()) {
                Path base = root.resolve("dev/worldkeepers");
                if (!Files.exists(base)) continue;
                try (var all = Files.walk(base)) {
                    for (Path f : (Iterable<Path>) all::iterator) {
                        String rel = root.relativize(f).toString();
                        if (!rel.endsWith(".class") || rel.contains("/client/") || rel.contains("/mixin/")) continue;
                        classes.add(Class.forName(rel.substring(0, rel.length() - 6).replace('/', '.'), false, Verbs.class.getClassLoader()));
                    }
                } catch (java.io.IOException | ClassNotFoundException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        Map<String, Integer> out = new TreeMap<>();
        for (Class<?> c : classes) for (Field f : c.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) || !Map.class.isAssignableFrom(f.getType()) && !Collection.class.isAssignableFrom(f.getType())) continue;
            try {
                f.setAccessible(true);
                Object v = f.get(null);
                int n = v instanceof Map<?, ?> m ? m.size() : v instanceof Collection<?> k ? k.size() : 0;
                if (n > 0) out.put(c.getName().substring("dev.worldkeepers.".length()) + "." + f.getName(), n);
            } catch (IllegalAccessException | RuntimeException e) {
                out.put(c.getSimpleName() + "." + f.getName(), -1);
            }
        }
        return out;
    }

    /** Files of the save and their size in KB. */
    static Object disk(String[] a) throws java.io.IOException {
        Path root = s().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).normalize();
        Map<String, Long> by = new TreeMap<>();
        try (var all = Files.walk(root)) {
            for (Path f : (Iterable<Path>) all::iterator) if (Files.isRegularFile(f)) {
                String rel = root.relativize(f).toString();
                by.merge(rel.endsWith(".mca") ? rel.substring(0, rel.lastIndexOf('/')) : rel, Files.size(f), Long::sum);
            }
        }
        by.replaceAll((k, v) -> v / 1024);
        by.values().removeIf(v -> v < 8);
        by.put("total", by.values().stream().mapToLong(x -> x).sum());
        return by;
    }

    // --- players ------------------------------------------------------------------------------------------------------

    static Object join(String[] a) throws ReflectiveOperationException {
        if (Bot.ALL.isEmpty()) {
            seats();
        }
        new Bot(s(), a[0]);
        return who(a);
    }

    static Object leave(String[] a) {
        Bot.ALL.get(a[0]).leave();
        return "left";
    }

    static Object respawn(String[] a) {
        p(a[0]).connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        return who(a);
    }

    /** Everything about a player that could be left wrong. */
    static Object who(String[] a) {
        ServerPlayer p = p(a[0]);
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("ns", Worldkeepers.ns(p.level()).isEmpty() ? p.level().dimension().location().toString() : Worldkeepers.ns(p.level()));
        o.put("pos", List.of(Math.round(p.getX() * 10) / 10d, Math.round(p.getY() * 10) / 10d, Math.round(p.getZ() * 10) / 10d));
        o.put("hp", p.getHealth());
        o.put("max", p.getMaxHealth());
        o.put("dead", p.isDeadOrDying());
        o.put("mode", p.gameMode.getGameModeForPlayer().getName());
        o.put("vehicle", p.getVehicle() == null ? "" : BuiltInRegistries.ENTITY_TYPE.getKey(p.getVehicle().getType()).toString());
        o.put("camera", p.getCamera() == p ? "" : p.getCamera().toString());
        o.put("wall", p.isInWall());
        BlockPos under = p.getOnPos();
        o.put("under", BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(under).getBlock()).toString());
        o.put("ground", StreamSupport.stream(BlockPos.betweenClosed(p.blockPosition().below(4), p.blockPosition()).spliterator(), false).anyMatch(b -> !p.level().getBlockState(b).getCollisionShape(p.level(), b).isEmpty()));
        List<String> odd = new ArrayList<>();
        if (p.isInvulnerable()) odd.add("invulnerable");
        if (p.isNoGravity()) odd.add("no gravity");
        if (p.isInvisible() && !p.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)) odd.add("invisible");
        if (p.noPhysics && !p.isSpectator()) odd.add("no physics");
        if (p.isChangingDimension()) odd.add("changing dimension");
        if (p.getAbilities().flying) odd.add("flying");
        if (p.getAbilities().mayfly && !p.isCreative() && !p.isSpectator()) odd.add("may fly");
        o.put("odd", odd);
        o.put("effects", p.getActiveEffects().stream().map(e -> e.getEffect().getRegisteredName().replace("minecraft:", "") + ":" + e.getAmplifier() + ":" + e.getDuration()).sorted().toList());
        List<String> mods = new ArrayList<>();
        for (AttributeInstance i : p.getAttributes().getSyncableAttributes()) i.getModifiers().forEach(m -> mods.add(i.getAttribute().getRegisteredName().replace("minecraft:", "") + " " + m.id() + " " + m.amount()));
        o.put("mods", mods.stream().sorted().toList());
        o.put("menu", p.containerMenu == p.inventoryMenu ? "" : p.containerMenu.getClass().getSimpleName());
        return o;
    }

    static Object bag(String[] a) {
        ServerPlayer p = p(a[0]);
        Map<String, Integer> o = new TreeMap<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack x = p.getInventory().getItem(i);
            if (!x.isEmpty()) o.merge(BuiltInRegistries.ITEM.getKey(x.getItem()).toString(), x.getCount(), Integer::sum);
        }
        return o;
    }

    static Object keeper(String[] a) {
        var t = Keeper.of(p(a[0])).tag();
        return a.length < 2 ? t.toString() : String.valueOf(t.get(a[1]));
    }

    /** What reached a scripted player since the last call: message kinds with their numbers, the last of each, chat. */
    static Object seen(String[] a) {
        Bot b = Bot.ALL.get(a[0]);
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("count", new TreeMap<>(b.count));
        Map<String, String> last = new TreeMap<>();
        for (var e : b.last.entrySet()) {
            String v = show(e.getValue());
            last.put(e.getKey(), v.length() > 300 ? v.substring(0, 300) : v);
        }
        o.put("last", last);
        o.put("chat", List.copyOf(b.chat));
        b.count.clear();
        b.chat.clear();
        return o;
    }

    private static String show(CustomPacketPayload p) {
        return p.toString();
    }

    static Object tp(String[] a) {
        ServerPlayer p = p(a[0]);
        ServerLevel l = a[1].isEmpty() ? p.serverLevel() : Worldkeepers.level(s(), a[1]);
        p.teleportTo(l, Double.parseDouble(a[2]), Double.parseDouble(a[3]), Double.parseDouble(a[4]), p.getYRot(), p.getXRot());
        return who(a);
    }

    /** Next to a named point, person or site. */
    static Object at(String[] a) {
        ServerPlayer p = p(a[0]);
        BlockPos b = WorldSystem.find(s(), a[1]);
        if (b == null) return Map.of("error", "no place " + a[1]);
        ServerLevel l = Worldkeepers.level(s(), a[1].split(":")[0]);
        double off = a.length > 2 ? Double.parseDouble(a[2]) : 0;
        l.getChunk(b);
        p.teleportTo(l, b.getX() + .5 + off, b.getY(), b.getZ() + .5, p.getYRot(), p.getXRot());
        return who(a);
    }

    static Object warp(String[] a) {
        WorldSystem.warp(p(a[0]), a[1]);
        return "going";
    }

    // --- the story ----------------------------------------------------------------------------------------------------

    static Object facts(String[] a) {
        Map<String, String> o = new TreeMap<>(Facts.all(s()));
        if (a.length > 0) o.keySet().removeIf(k -> !k.startsWith(a[0]));
        return o;
    }

    static Object fact(String[] a) {
        Facts.set(s(), a[0], a[1].isEmpty() ? null : a[1]);
        return "set";
    }

    static Object run(String[] a) {
        Hooks.run(p(a[0]), List.of(a).subList(1, a.length));
        return "ran";
    }

    static Object quest(String[] a) {
        return Quests.state(p(a[0]), a[1]);
    }

    /** Whatever the open steps of this quest wait for has happened. Returns its state afterwards. */
    static Object step(String[] a) {
        String state = Quests.state(p(a[0]), a[1]);
        for (JsonObject step : Content.objects(Content.get("quests", a[1]), "steps"))
            if (List.of(state.split("\\|")).contains("step:" + Content.str(step, "id", ""))) Hooks.signal(p(a[0]), String.valueOf(invoke(Quests.goal(step), "signal")), 1);
        return Quests.state(p(a[0]), a[1]);
    }

    static Object signal(String[] a) {
        Hooks.signal(p(a[0]), a[1], a.length > 2 ? Integer.parseInt(a[2]) : 1);
        return "sent";
    }

    static Object talk(String[] a) {
        ServerPlayer p = p(a[0]);
        WkMob m = MobSystem.find(p.serverLevel(), a[1]);
        return Talks.open(p, a[1], m == null ? -1 : m.getId());
    }

    static Object answer(String[] a) {
        return Talks.answer(p(a[0]), Integer.parseInt(a[1]));
    }

    static Object bye(String[] a) {
        Talks.close(p(a[0]));
        return "closed";
    }

    static Object vote(String[] a) {
        Votes.open(p(a[0]), a[1], List.copyOf(s().getPlayerList().getPlayers()));
        return ballot(a);
    }

    static Object pick(String[] a) {
        Votes.pick(p(a[0]), a[1]);
        return ballot(a);
    }

    static Object ballot(String[] a) {
        Object now = field(Votes.class, "now");
        if (now == null) return "none";
        return Map.of("id", field(now, "id"), "voters", field(now, "voters").toString(), "picks", field(now, "picks").toString(), "left", field(now, "left"), "options", field(now, "options"));
    }

    static Object use(String[] a) {
        ServerPlayer p = p(a[0]);
        BlockPos b = a.length > 2 && !a[2].isEmpty() ? WorldSystem.find(s(), a[2]) : null;
        return Hooks.USES.get(a[1]).use(p, p.serverLevel(), b, p.getMainHandItem());
    }

    /** Opens the nearest grave of the finished pack. */
    static Object grave(String[] a) {
        ServerPlayer p = p(a[0]);
        BlockPos at = BlockPos.findClosestMatch(p.blockPosition(), 24, 24, b -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(b).getBlock()).toString().equals("yigd:grave")).orElse(null);
        if (at == null) return "none";
        p.teleportTo(at.getX() + .5, at.getY() + 1, at.getZ() + .5);
        return p.gameMode.useItemOn(p, p.serverLevel(), ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.UP, at, false)).toString();
    }

    // --- an evening ---------------------------------------------------------------------------------------------------

    /** Calls a raid or the fair, without the hour of waiting. */
    static Object happen(String[] a) {
        return a[0].equals("raid") ? Probes.raid(s(), p(a[1])) : Probes.fair(s(), p(a[1]));
    }

    /** What is on, everything the save knows about it, and what stands in the world because of it. */
    static Object event(String[] a) {
        String now = EventsSystem.what(s());
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("now", now);
        o.put("tag", EventsSystem.peek(s()).getCompound(now).toString());
        o.put("wave", EventsSystem.peek(s()).getCompound(now).getInt("wave"));
        o.put("on", EventsSystem.peek(s()).getCompound(now).getString("phase"));
        o.put("staged", Probes.staged(s()));
        Map<String, Integer> people = new TreeMap<>();
        int crated = 0;
        for (Entity e : s().overworld().getAllEntities()) if (e instanceof WkMob m) {
            if (m.shown().id.equals("events:crate")) crated++;
            if (m.contentId().startsWith("events:")) people.merge(m.contentId(), 1, Integer::sum);
        }
        o.put("crated", crated);
        o.put("people", people);
        return o;
    }

    /** This wave of the raid falls over, and the next one hurries. Returns how many there were. */
    static Object fell(String[] a) {
        Probes.hurry(s());
        return Probes.fell(s(), p(a[0]));
    }

    static Object camp(String[] a) {
        ServerPlayer p = p(a[0]);
        BlockPos b = Probes.ground(s().overworld(), Probes.camp(s()).getX(), Probes.camp(s()).getZ());
        p.teleportTo(s().overworld(), b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
        return who(a);
    }

    /** Pays for a game at the fair: bell or pots. */
    static Object pay(String[] a) {
        return Fair.go(p(a[0]), a[1].equals("bell") ? FairGames.BELL : FairGames.POTS);
    }

    /** Plays it without a mistake. */
    static Object win(String[] a) {
        ServerPlayer p = p(a[0]);
        long seed = Keeper.of(p).sub("fair").getLong("seed");
        List<Integer> in = new ArrayList<>();
        if (a[1].equals("pots")) {
            FairGames.Pots pots = new FairGames.Pots(seed);
            for (int r = 0; r < FairGames.Pots.ROUNDS; r++) in.add(pots.answer(r));
            return Fair.result(p, FairGames.POTS, seed, in.stream().mapToInt(Integer::intValue).toArray());
        }
        FairGames.Bell bell = new FairGames.Bell();
        while (bell.done < FairGames.Bell.STRIKES) {
            int ms = bell.start;
            while (bell.mark(ms) < .95) ms += 5;
            bell.strike(ms);
            in.add(ms);
        }
        return Fair.result(p, FairGames.BELL, seed, in.stream().mapToInt(Integer::intValue).toArray());
    }

    /** Puts the punch card into the clock where this player stands. Whoever is near comes along. */
    static Object clock_in(String[] a) {
        ServerPlayer p = p(a[0]);
        return Hooks.USES.get("night_shift:clock_in").use(p, p.serverLevel(), p.blockPosition(), ItemStack.EMPTY);
    }

    /** Everybody named hits what is there, the first one also opens doors. */
    static Object work(String[] a) {
        Map<String, Object> o = new LinkedHashMap<>();
        for (String name : a) {
            ServerPlayer p = p(name);
            o.put(name, NightShift.status(p));
            if (!NightShift.working(p)) continue;
            p.setHealth(p.getMaxHealth());
            List<WkMob> foes = NightShift.foes(p);
            if (!foes.isEmpty()) p.teleportTo(foes.getFirst().getX() + foes.getFirst().getBbWidth() / 2 + 1.5, foes.getFirst().getY() + .1, foes.getFirst().getZ());
            for (WkMob m : foes) if (m.tickCount > 30) {
                m.invulnerableTime = 0;
                m.hurt(p.damageSources().playerAttack(p), m.getMaxHealth() * (m.def().boss() ? .04f : .5f));
            }
            if (name.equals(a[0])) NightShift.tend(p);
        }
        o.put("round", NightShift.round(p(a[0])));
        return o;
    }

    /** A thief of the shift takes something from this player. Returns what it holds now. */
    static Object robbed(String[] a) {
        ServerPlayer p = p(a[0]);
        for (WkMob m : NightShift.foes(p)) if (!m.def().boss()) {
            m.elite("light_fingered");
            p.invulnerableTime = 0;
            m.strike(p, .2);
            return m.getMainHandItem().toString();
        }
        return "";
    }

    // --- things -------------------------------------------------------------------------------------------------------

    /** One accessory in each of the seven places, put on the way the screen does it. */
    static Object wear(String[] a) {
        ServerPlayer p = p(a[0]);
        Set<String> used = new HashSet<>();
        for (String place : Accessories.PLACES) for (var w : Accessories.ALL.values()) {
            if (!w.slot.equals(place) || !used.add(w.id)) continue;
            p.getInventory().setItem(8, new ItemStack(w));
            run(Accessories.class, "equip", p, 8, -1);
            break;
        }
        return Accessories.ids(p);
    }

    static Object worn(String[] a) {
        return Accessories.ids(p(a[0]));
    }

    static Object pantry(String[] a) {
        return List.copyOf(dev.worldkeepers.pantry.PantrySystem.ALL.keySet());
    }

    private static net.minecraft.world.level.block.entity.ChestBlockEntity box(ServerPlayer p) {
        return BlockPos.betweenClosedStream(p.blockPosition().offset(-12, -6, -12), p.blockPosition().offset(12, 8, 12)).map(b -> p.level().getBlockEntity(b))
                .filter(e -> e instanceof net.minecraft.world.level.block.entity.ChestBlockEntity).map(e -> (net.minecraft.world.level.block.entity.ChestBlockEntity) e)
                .min(Comparator.comparingDouble(e -> e.getBlockPos().distSqr(p.blockPosition()))).orElse(null);
    }

    /** What is in the nearest chest. With an item and a number: puts that in first. With "open": looks into it. */
    static Object chest(String[] a) {
        ServerPlayer p = p(a[0]);
        var c = box(p);
        if (c == null) return "none";
        if (a.length > 1 && a[1].equals("open")) p.openMenu(c);
        else if (a.length > 1) c.setItem(13, new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(a[1])), Integer.parseInt(a[2])));
        Map<String, Integer> o = new TreeMap<>();
        for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) o.merge(BuiltInRegistries.ITEM.getKey(c.getItem(i).getItem()).toString(), c.getItem(i).getCount(), Integer::sum);
        return o;
    }

    /** A click on a place of the menu that is open. */
    static Object menu(String[] a) {
        ServerPlayer p = p(a[0]);
        p.containerMenu.clicked(Integer.parseInt(a[1]), 0, net.minecraft.world.inventory.ClickType.PICKUP, p);
        return p.containerMenu.getClass().getSimpleName();
    }

    /** Learns an animal, whistles for it and sits on it. */
    static Object mount(String[] a) {
        ServerPlayer p = p(a[0]);
        p.stopRiding();
        Kind k = Kind.of(a[1]);
        Ride.learn(p, k);
        Keeper.of(p).sub("ride").putString("mount", k.id);
        return run(Ride.class, "call", p, run(Ride.class, "of", p));
    }

    /** saddle MOB SCALE SEAT PLAYER...: puts them on its back, high up in the empty sky. SEAT: Class.FIELD in our worlds, or "-" for the place in front. */
    static Object saddle(String[] a) throws ReflectiveOperationException {
        ServerPlayer first = p(a[3]);
        ServerLevel l = first.serverLevel();
        BlockPos at = new BlockPos(first.getBlockX(), 220, first.getBlockZ());
        for (Entity e : l.getEntities((Entity) null, new net.minecraft.world.phys.AABB(at).inflate(60), e -> e instanceof WkMob)) e.discard();
        WkMob m = MobSystem.spawn(l, a[0], at);
        m.setNoAi(true);
        m.setNoGravity(true);
        m.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        m.yBodyRot = m.yHeadRot = 0;
        if (!a[1].equals("1")) m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(Double.parseDouble(a[1]));
        if (!a[2].equals("-")) {
            int dot = a[2].indexOf('.');
            Field f = Class.forName("dev.worldkeepers.worlds." + a[2].substring(0, dot)).getDeclaredField(a[2].substring(dot + 1));
            f.setAccessible(true);
            m.seat((Vec3) f.get(null));
        }
        Map<String, String> out = new TreeMap<>();
        for (int i = 3; i < a.length; i++) {
            p(a[i]).stopRiding();
            p(a[i]).startRiding(m, true);
        }
        for (int i = 3; i < a.length; i++) out.put(a[i], p(a[i]).position().subtract(m.position()).toString());
        out.put("size", m.getBbWidth() + " x " + m.getBbHeight());
        return out;
    }

    /** pack PLAYER: a called animal with a totem on its back, four blocks south. */
    static Object pack(String[] a) throws ReflectiveOperationException {
        ServerPlayer p = p(a[0]);
        Object s = run(Class.forName("dev.worldkeepers.skills.Fight"), "state", p);
        LivingEntity pet = (LivingEntity) run(Class.forName("dev.worldkeepers.skills.Helper"), "spawn", p, s, "creature", p.position().add(0, 0, 4), 400);
        LivingEntity totem = (LivingEntity) run(Class.forName("dev.worldkeepers.skills.Helper"), "spawn", p, s, "shoot", p.position().add(0, 0, 4), 400);
        totem.startRiding(pet, true);
        for (LivingEntity e : List.of(pet, totem)) if (e instanceof net.minecraft.world.entity.Mob m) m.setNoAi(true);
        pet.setYRot(90);
        pet.setYBodyRot(90);
        return totem.position().subtract(pet.position()) + " on " + pet.getBbHeight();
    }

    /** Sits down behind a friend. */
    static Object behind(String[] a) {
        var m = Ride.mount(p(a[1]));
        return m == null ? "none" : m.interact(p(a[0]), InteractionHand.MAIN_HAND).toString();
    }

    static Object item(String[] a) {
        ServerPlayer p = p(a[0]);
        return p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND).toString();
    }

    // --- numbers and names --------------------------------------------------------------------------------------------

    /** Every registry and all block states in the order of their numbers. "" is a hole, "TWICE" something that has no name and number of its own. */
    static Object numbers(String[] a) {
        Map<String, Object> o = new TreeMap<>();
        BuiltInRegistries.REGISTRY.forEach(r -> o.put(r.key().location().toString(), names(r)));
        var states = net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY;
        List<String> all = new ArrayList<>();
        for (int i = 0; i < states.size(); i++) all.add(states.byId(i) == null ? "" : Integer.toHexString(states.byId(i).toString().hashCode()));
        o.put("block states", all);
        return o;
    }

    private static <T> List<String> names(net.minecraft.core.Registry<T> all) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < all.size() + 64; i++) {
            var h = all.getHolder(i).orElse(null);
            out.add(h == null ? "" : h.key().location() + (all.get(h.key().location()) == h.value() && all.getId(h.value()) == i ? "" : " TWICE"));
        }
        while (!out.isEmpty() && out.getLast().isEmpty()) out.removeLast();
        return out;
    }

    private static final List<Entity> SHOWN = new ArrayList<>();

    /** One of each of these kinds of entity beside this player, by their numbers. Those of the last time go. Returns which entity is what, and what cannot be made. */
    static Object every(String[] a) {
        SHOWN.forEach(Entity::discard);
        SHOWN.clear();
        ServerPlayer p = p(a[0]);
        Map<String, String> made = new LinkedHashMap<>(), not = new LinkedHashMap<>();
        BuiltInRegistries.ENTITY_TYPE.stream().skip(Integer.parseInt(a[1])).limit(Integer.parseInt(a[2])).forEach(type -> {
            String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            if (type == net.minecraft.world.entity.EntityType.FISHING_BOBBER) {
                not.put(name, "needs somebody who fishes");
                return;
            }
            try {
                Entity e = type.create(p.serverLevel());
                if (e == null) not.put(name, "nothing");
                else {
                    e.moveTo(p.getX() + 4, p.getY() + 1, p.getZ() + SHOWN.size() - 4, 90, 0);
                    SHOWN.add(e);
                    if (p.serverLevel().addFreshEntity(e)) made.put(String.valueOf(e.getId()), name);
                    else not.put(name, "not let in");
                }
            } catch (RuntimeException x) {
                not.put(name, x.toString());
            }
        });
        return Map.of("made", made, "not", not);
    }

    /** This player learns everything of a class. Returns what can be cast. */
    static Object learn(String[] a) {
        ServerPlayer p = p(a[0]);
        var all = Tree.CLASSES.get(a[1]).all();
        SkillProbe.choose(p, a[1]);
        SkillProbe.give(p, all.stream().map(Tree.Node::id).toArray(String[]::new));
        SkillProbe.refresh(p);
        return all.stream().filter(Tree.Node::active).map(Tree.Node::id).toList();
    }

    static Object cast(String[] a) {
        return SkillProbe.cast(p(a[0]), a[1], a[2].equals("down"));
    }

    static Object kick(String[] a) {
        p(a[0]).connection.disconnect(Component.literal(a[1]));
        return "gone";
    }

    static Object classes(String[] a) {
        return List.copyOf(Tree.CLASSES.keySet());
    }

    // --- looking around ------------------------------------------------------------------------------------------------

    /** Puts a player in front of the nearest block of this kind, looking at it: front Ada worldkeepers:forge [radius] [the world behind a gate]. */
    static Object front(String[] a) {
        ServerPlayer p = p(a[0]);
        ServerLevel l = p.serverLevel();
        int r = a.length > 2 ? Integer.parseInt(a[2]) : 24;
        BlockPos best = null;
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-r, -8, -r), p.blockPosition().offset(r, 12, r)))
            if (BuiltInRegistries.BLOCK.getKey(l.getBlockState(b).getBlock()).toString().equals(a[1]) && (a.length < 4 || l.getBlockEntity(b) instanceof dev.worldkeepers.world.Gate.Entry g && g.to.equals(a[3])) && (best == null || b.distSqr(p.blockPosition()) < best.distSqr(p.blockPosition()))) best = b.immutable();
        if (best == null) return "nowhere";
        var shape = l.getBlockState(best).getShape(l, best);
        Vec3 at = shape.isEmpty() ? Vec3.atCenterOf(best) : Vec3.atLowerCornerOf(best).add(shape.bounds().getCenter());
        for (double d : new double[]{2, 2.6, 1.5}) for (int i = 0; i < 16; i++) for (int up : new int[]{0, -1, 1, -2}) {
            BlockPos feet = BlockPos.containing(at.add(Vec3.directionFromRotation(0, i * 22.5f).scale(d))).above(up);
            var ground = l.getBlockState(feet.below()).getCollisionShape(l, feet.below());
            Vec3 stand = Vec3.atBottomCenterOf(feet).add(0, ground.isEmpty() ? 0 : ground.max(net.minecraft.core.Direction.Axis.Y) - 1, 0), eye = stand.add(0, 1.62, 0), to = at.subtract(eye);
            if (l.getBlockState(feet.below()).getBlock() instanceof net.minecraft.world.level.block.AbstractCauldronBlock || l.getBlockState(feet.below()).getCollisionShape(l, feet.below()).isEmpty() || !l.noCollision(p, p.getBoundingBox().move(stand.subtract(p.position())))) continue;
            // A little higher and lower as well, and past the middle: thin shapes are missed otherwise.
            boolean sure = true;
            for (double dy : new double[]{-.12, 0, .12}) {
                Vec3 from = eye.add(0, dy, 0);
                var hit = l.clip(new net.minecraft.world.level.ClipContext(from, from.add(to.scale(1.2)), net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
                sure &= shape.isEmpty() || hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS && hit.getBlockPos().equals(best);
            }
            if (!sure) continue;
            p.teleportTo(l, stand.x, stand.y, stand.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
            return "seen";
        }
        return "hidden";
    }

    /** Puts the player where this person or place can be seen well from so far away. "again": it was far off, ask once more when the land is there. */
    static Object gaze(String[] a) {
        ServerPlayer p = p(a[0]);
        double away = Double.parseDouble(a[2]);
        var where = WorldSystem.locate(s(), a[1]);
        ServerLevel l = where == null ? p.serverLevel() : s().getLevel(where.dimension());
        WkMob m = MobSystem.find(l, a[1]);
        if (where == null && m == null) return "nowhere";
        Vec3 at = m != null ? m.getEyePosition() : Vec3.atCenterOf(where.pos()).add(0, .8, 0);
        if (p.level() != l || p.position().distanceTo(at) > 40) {
            l.getChunk(BlockPos.containing(at));
            p.teleportTo(l, at.x, at.y + 1, at.z, 0, 20);
            return "again";
        }
        for (double d : new double[]{away, away * .7, away * 1.5}) for (int i = 0; i < 16; i++) {
            Vec3 side = at.add(Vec3.directionFromRotation(0, (m == null ? 0 : m.yBodyRot) + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 22.5f).scale(d));
            for (int up : new int[]{0, 1, -1, 2, -2, 3}) {
                BlockPos feet = BlockPos.containing(side.x, at.y - 1.4 + up, side.z);
                Vec3 stand = Vec3.atBottomCenterOf(feet), eye = stand.add(0, 1.62, 0), to = at.subtract(eye);
                if (l.getBlockState(feet.below()).getCollisionShape(l, feet.below()).isEmpty() || !l.noCollision(p, p.getBoundingBox().move(stand.subtract(p.position())))) continue;
                var hit = l.clip(new net.minecraft.world.level.ClipContext(eye, at, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
                if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS && hit.getLocation().distanceTo(at) > 1.2) continue;
                p.stopRiding();
                p.teleportTo(l, stand.x, stand.y, stand.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
                return "seen";
            }
        }
        return "no free spot to see it from";
    }

    /** Everybody within 72 blocks: who, where, and whether somebody is stuck, in the air or inside somebody else. */
    static Object figures(String[] a) {
        ServerPlayer p = p(a[0]);
        ServerLevel l = p.serverLevel();
        List<LivingEntity> all = l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(72), e -> !(e instanceof net.minecraft.world.entity.player.Player) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand));
        List<List<String>> out = new ArrayList<>();
        for (LivingEntity e : all) {
            List<String> bad = new ArrayList<>();
            var box = e.getBoundingBox();
            if (e.isInWall()) bad.add("head in a block");
            else if (!l.noBlockCollision(e, box.deflate(.12))) bad.add("partly in a block");
            var down = l.clip(new net.minecraft.world.level.ClipContext(e.position().add(0, .1, 0), e.position().add(0, -8, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.ANY, e));
            double gap = e.getY() - down.getLocation().y;
            if (gap > .3 && !e.isPassenger() && l.noBlockCollision(e, box.move(0, -.3, 0))) bad.add("in the air by " + Math.round(gap * 10) / 10d);
            for (LivingEntity o : all) if (o != e && o.getId() > e.getId() && !o.isPassengerOfSameVehicle(e) && box.deflate(.15).intersects(o.getBoundingBox().deflate(.15))) bad.add("inside " + kind(o));
            out.add(List.of(kind(e), e.blockPosition().toShortString(), String.join(", ", bad)));
        }
        return out;
    }

    private static String kind(Entity e) {
        return e instanceof WkMob m ? m.contentId() : BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
    }

    // --- fights -------------------------------------------------------------------------------------------------------

    static Object wake(String[] a) {
        MobSystem.wake(p(a[0]), a[1]);
        return boss(a);
    }

    static Object boss(String[] a) {
        WkMob m = MobSystem.find(p(a[0]).serverLevel(), a[1]);
        if (m == null) return "none";
        Object f = field(m, "fight");
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("hp", m.getHealth());
        o.put("max", m.getMaxHealth());
        o.put("state", m.state().toString());
        o.put("phase", m.phase());
        o.put("last", m.phase() == m.def().phases.size() - 1);
        o.put("age", m.tickCount);
        o.put("group", field(m, "group"));
        o.put("pos", m.blockPosition().toShortString());
        o.put("home", String.valueOf(field(m, "home")));
        o.put("target", m.getTarget() == null ? "" : m.getTarget().getScoreboardName());
        if (f != null) {
            o.put("awake", field(f, "awake"));
            o.put("minions", ((Collection<?>) field(f, "minions")).size());
            o.put("bar", ((net.minecraft.server.level.ServerBossEvent) field(f, "bar")).getPlayers().stream().map(ServerPlayer::getScoreboardName).toList());
        }
        return o;
    }

    /** share of its whole health, through every rule a real hit goes through. */
    static Object hit(String[] a) {
        ServerPlayer p = p(a[0]);
        WkMob m = MobSystem.find(p.serverLevel(), a[1]);
        if (m == null) return "none";
        m.invulnerableTime = 0;
        double full = m.getMaxHealth() * call(m.def(), "pool") * (double) field(m, "group");
        boolean ok = m.hurt(p.damageSources().playerAttack(p), (float) (full * Double.parseDouble(a[2])));
        return Map.of("hit", ok, "hp", m.getHealth() / m.getMaxHealth(), "state", m.state().toString());
    }

    static Object kill_player(String[] a) {
        ServerPlayer p = p(a[0]);
        p.invulnerableTime = 0;
        boolean shift = NightShift.working(p);   // nobody dies there, and once is enough
        p.hurt(a.length > 1 ? p.damageSources().fellOutOfWorld() : shift ? p.damageSources().genericKill() : p.damageSources().generic(), 1e6f);
        if (!shift && !p.isDeadOrDying()) p.kill();
        return who(a);
    }

    /** A right click on a person or creature nearby, through every listener of the mod. */
    static Object click(String[] a) {
        ServerPlayer p = p(a[0]);
        WkMob m = MobSystem.find(p.serverLevel(), a[1]);
        if (m == null) return "none";
        return net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, m, null).toString();
    }

    /** It does this attack of its list at this player now. */
    static Object perform(String[] a) {
        ServerPlayer p = p(a[0]);
        WkMob m = MobSystem.find(p.serverLevel(), a[1]);
        m.perform(Integer.parseInt(a[2]), p);
        return m.nextAttack();
    }

    /** Puts a creature that only does what it is told four steps in front of a player. */
    static Object foe(String[] a) {
        ServerPlayer p = p(a[0]);
        WkMob m = MobSystem.spawn(p.serverLevel(), a[1], p.blockPosition().relative(p.getDirection(), Integer.parseInt(a[2])));
        return m.getId();
    }

    static Object near(String[] a) {
        ServerPlayer p = p(a[0]);
        double r = a.length > 1 ? Double.parseDouble(a[1]) : 32;
        Map<String, Integer> o = new TreeMap<>();
        for (Entity e : p.serverLevel().getEntities(p, p.getBoundingBox().inflate(r))) o.merge(e instanceof WkMob m ? m.contentId() : BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
        return o;
    }

    /** Milliseconds for so many packets of each kind: the scratch write that Fx.send does first. Warm, the middle one of 40 tries. */
    static Object scratch(String[] a) {
        int n = Integer.parseInt(a[0]);
        Map<String, CustomPacketPayload> kinds = new LinkedHashMap<>();
        kinds.put("shake", new Net.Shake(1, 5));
        kinds.put("popup", new Net.Popup(Vec3.ZERO, "KRA-KOOOM", 0xFFFFFF, 1));
        kinds.put("one fact", new Net.FactSync(Map.of("buried_sun:resolution", "keep")));
        kinds.put("all facts", new Net.FactSync(Facts.all(s())));
        kinds.put("character", new Net.KeeperSync(Keeper.of(s().getPlayerList().getPlayers().getFirst()).tag()));
        Map<String, Object> o = new LinkedHashMap<>();
        kinds.forEach((name, p) -> {
            long[] took = new long[40];
            for (int k = 0; k < took.length; k++) {
                long t = System.nanoTime();
                for (int i = 0; i < n; i++) Fx.fits(s().registryAccess(), p);
                took[k] = System.nanoTime() - t;
            }
            Arrays.sort(took);
            o.put(name, ms(took[20]));
        });
        return o;
    }

    static Object weapons(String[] a) {
        return List.copyOf(CombatSystem.WEAPONS.keySet());
    }

    /** "id|slot|set number" */
    static Object armours(String[] a) {
        List<String> out = new ArrayList<>(), sets = new ArrayList<>();
        dev.worldkeepers.combat.Armour.ALL.forEach((id, piece) -> {
            String set = id.substring(0, id.lastIndexOf('_'));
            if (!sets.contains(set)) sets.add(set);
            var item = (net.minecraft.world.item.ArmorItem) BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
            out.add(id + "|" + item.getEquipmentSlot().getName() + "|" + sets.indexOf(set));
        });
        return out;
    }

    static Object ping(String[] a) {
        return p(a[0]).connection.latency();
    }

    static Object content(String[] a) {
        return List.copyOf(Content.all(a[0]).keySet());
    }

    static Object json(String[] a) {
        JsonObject o = Content.get(a[0], a[1]);
        return o == null ? "none" : o;
    }
}
