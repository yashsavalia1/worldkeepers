package dev.worldkeepers.events;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.story.*;
import dev.worldkeepers.ui.UiSystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What Comes Along. Decides when something comes, and that it is only ever one thing. How it all works: docs/events.md. */
public final class EventsSystem {
    /** The fact behind the switch in the settings. Anything but "off" is on. */
    public static final String SWITCH = "worldkeepers:events";
    public static final String NOW = "events:now";
    static final int HOUR = 72000, MINUTE = 1200;
    static final Raid RAID = new Raid();
    static final Hunt HUNT = new Hunt();
    static final Fair FAIR = new Fair();
    static final Weather WEATHER = new Weather();
    static final List<Happening> ALL = List.of(RAID, HUNT, FAIR, WEATHER);
    private static Hooks.Use board;

    private EventsSystem() {}

    private static final class State extends SavedData {
        CompoundTag tag = new CompoundTag();

        static State read(CompoundTag t, HolderLookup.Provider lookup) {
            State s = new State();
            s.tag = t.getCompound("events");
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider lookup) {
            t.put("events", tag);
            return t;
        }

        @Override
        public boolean isDirty() {
            return true;
        }
    }

    private static State state(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(State::new, State::read, DataFixTypes.LEVEL), "worldkeepers_events");
    }

    static CompoundTag data(MinecraftServer s) {
        return state(s).tag;
    }

    public static void init() {
        Stage.init();
        Goods.init();
        Raid.hooks();
        Tracks.init();
        Fair.init();
        Weather.init();
        ServerLifecycleEvents.SERVER_STARTED.register(EventsSystem::wake);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> forget());
        ServerTickEvents.END_SERVER_TICK.register(EventsSystem::tick);
        Facts.onChange((s, key, old, now) -> {
            if (key.equals(SWITCH) && "off".equals(now)) s.execute(() -> stop(s));
        });
        Hooks.onSignal((p, id, n) -> {
            if (id.startsWith("events:")) hear(p, id.substring(7));
        });
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> Fx.send(h.player, HUNT.tracks(s)));
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof WkNpc m) level.getServer().execute(() -> RAID.uncrate(m));
        });
        Quests.ALSO.add(EventsSystem::journal);
    }

    private static void forget() {
        ALL.forEach(Happening::forget);
        Stage.forget();
    }

    private static void wake(MinecraftServer s) {
        Hooks.Use now = Hooks.USES.get("firstmark:board");
        if (now != null && board == null) {
            board = now;
            // The crier's notice hangs in front of everything else on the board.
            Hooks.use("firstmark:board", (p, level, pos, stack) -> {
                if (!Facts.get(p.server, NOW).startsWith("raid")) return board.use(p, level, pos, stack);
                paper(p, "events:board");
                return true;
            });
        }
        CompoundTag d = data(s);
        BlockPos at = WorldSystem.find(s, "firstmark:board");
        if (at != null && !d.getBoolean("effie")) {
            MobSystem.place(s.overworld(), "events:effie", at.offset(3, 0, 2));
            d.putBoolean("effie", true);
        }
        // A save that has been played for long need not wait another hour.
        if (!d.contains("clock")) d.putLong("clock", Math.min(HOUR, s.overworld().getGameTime()));
        tell(s);
    }

    // ------------------------------------------------------------ when

    static long clock(MinecraftServer s) {
        return data(s).getLong("clock");
    }

    static boolean on(MinecraftServer s) {
        return !Facts.get(s, SWITCH).equals("off");
    }

    static int act(MinecraftServer s) {
        return UiSystem.act(Facts.all(s));
    }

    static Happening now(MinecraftServer s) {
        String id = data(s).getString("now");
        for (Happening h : ALL) if (h.id.equals(id)) return h;
        return null;
    }

    /** What is on right now, "" for nothing. */
    public static String what(MinecraftServer s) {
        Happening h = now(s);
        return h == null ? "" : h.id;
    }

    static CompoundTag tag(MinecraftServer s, Happening h) {
        return data(s).getCompound(h.id);
    }

    /** Ticks of play until it may come the next time. */
    private static long next(CompoundTag d, Happening h) {
        String key = "next_" + h.id;
        if (!d.contains(key)) d.putLong(key, HOUR + h.pause() / 3);
        return d.getLong(key);
    }

    private static void tick(MinecraftServer s) {
        if (s.getPlayerList().getPlayerCount() == 0) return;
        Happening h = now(s);
        // The hour begins with the first road, too.
        if (h == null && early(s)) return;
        CompoundTag d = data(s);
        long clock = d.getLong("clock") + 1;
        d.putLong("clock", clock);
        if (h != null) {
            h.tick(s, tag(s, h));
            return;
        }
        if (clock % 20 != 0 || clock < HOUR || !on(s) || young(s) || busy(s) || fell(s)) return;
        for (Happening x : ALL) if (next(d, x) <= clock) {
            if (begin(s, x)) return;
            d.putLong("next_" + x.id, clock + MINUTE);
        }
    }

    /** Nobody is visited while everyone online is still in the first hour. One new player must not freeze events for the rest. */
    private static boolean young(MinecraftServer s) {
        return s.getPlayerList().getPlayers().stream().allMatch(p -> p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) < HOUR);
    }

    /** Nothing comes before the first boss is beaten and the road to the museum open. */
    static boolean early(MinecraftServer s) {
        return !Facts.get(s, "museum:gate").equals("open");
    }

    /** Until the first boss is beaten nobody is handed anything they did not ask for. */
    public static boolean fresh(ServerPlayer p) {
        return Keeper.of(p).sub("bosses").getAllKeys().stream().noneMatch(id -> MobDef.ALL.containsKey(id) && MobDef.of(id).kind.equals("boss"));
    }

    /** Parcels and letters share one queue: ten minutes of play apart, and only in a quiet minute. True takes the turn. */
    public static boolean turn(ServerPlayer p) {
        if (fresh(p) || !p.isAlive() || p.isSpectator()) return false;
        CompoundTag t = Keeper.of(p).sub("unasked");
        long now = p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
        if (!t.contains("last")) t.putLong("last", now);
        if (now - t.getLong("last") < 10 * MINUTE || Talks.busy(p) || CombatSystem.quiet(p) < MINUTE || !what(p.server).isEmpty()) return false;
        t.putLong("last", now);
        return true;
    }

    /** Whoever fell in the last five minutes is on the way back to something. */
    private static boolean fell(MinecraftServer s) {
        return s.getPlayerList().getPlayers().stream().anyMatch(p -> p.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_DEATH)) < 5 * MINUTE);
    }

    /** Somebody is in a talk, in front of a boss, in the last rooms or in the Blank Night. */
    static boolean busy(MinecraftServer s) {
        return busyBut(s, null);
    }

    /** The same, apart from the talk this player is just leaving. */
    static boolean busyBut(MinecraftServer s, ServerPlayer asks) {
        if (Facts.get(s, "firstmark:night").equals("on")) return true;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            String ns = Worldkeepers.ns(p.level());
            if (ns.equals("empty_throne") || ns.equals("night_shift") || p != asks && Talks.busy(p)) return true;
            if (!p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(70), e -> !Stage.ours(e) && (e instanceof EnderDragon || e instanceof WitherBoss
                    || e instanceof WkMob m && m.kind().endsWith("boss") && m.getTarget() != null)).isEmpty()) return true;
        }
        return false;
    }

    /** Starts it if nothing else is on. */
    static boolean begin(MinecraftServer s, Happening h) {
        CompoundTag d = data(s), t = new CompoundTag();
        if (now(s) != null || !on(s) || !h.start(s, t)) return false;
        d.put(h.id, t);
        d.putString("now", h.id);
        tell(s);
        return true;
    }

    /** It is over, for whatever reason. */
    static void done(MinecraftServer s) {
        Happening h = now(s);
        if (h == null) return;
        CompoundTag d = data(s);
        h.clear(s, tag(s, h));
        d.remove(h.id);
        d.putString("now", "");
        d.putLong("next_" + h.id, clock(s) + h.pause());
        // Two things on one evening are one too many.
        for (Happening x : ALL) if (next(d, x) < clock(s) + 10 * MINUTE) d.putLong("next_" + x.id, clock(s) + 10 * MINUTE);
        tell(s);
    }

    static void stop(MinecraftServer s) {
        done(s);
    }

    /** Facts and journal say what is on. */
    static void tell(MinecraftServer s) {
        Happening h = now(s);
        String fact = h == null ? "none" : h.fact(tag(s, h));
        if (!Facts.get(s, NOW).equals(fact)) Facts.set(s, NOW, fact);
    }

    // ------------------------------------------------------------ words

    private static void hear(ServerPlayer p, String what) {
        MinecraftServer s = p.server;
        switch (what) {
            // The page that asked closes itself after this.
            case "wanted" -> Sched.in(1, () -> {
                HUNT.offer(s, false);
                paper(p, "events:wanted");
            });
            case "hunt_next" -> Sched.in(1, () -> {
                HUNT.offer(s, true);
                paper(p, "events:wanted");
            });
            case "board" -> {
                BlockPos at = WorldSystem.find(s, "firstmark:board");
                if (board != null && at != null) Sched.in(1, () -> board.use(p, s.overworld(), at, p.getMainHandItem()));
            }
            case "coming" -> whisper(p, coming(s));
            default -> {
                if (what.startsWith("raid_") || what.equals("bait")) RAID.hear(p, what);
                else if (what.startsWith("fair_") || what.equals("where") && now(s) == FAIR) FAIR.hear(p, what);
                else if (what.startsWith("hunt_") || what.equals("trail") || what.equals("where") && now(s) == HUNT) HUNT.hear(p, what);
            }
        }
    }

    /** A talk without a body. Paper is nobody one has met. */
    static void paper(ServerPlayer p, String id) {
        Talks.open(p, id, -1);
        Keeper.of(p).sub("met").remove(id);
    }

    private static String coming(MinecraftServer s) {
        if (!on(s)) return "NOTHING. YOU ASKED FOR QUIET, AND QUIET IS WHAT I AM GOOD AT.";
        if (early(s)) return "NOTHING. FIRST THE OLD ROAD, THEN THE NEWS.";
        Happening best = null;
        CompoundTag d = data(s);
        for (Happening h : ALL) if (h != HUNT && (best == null || next(d, h) < next(d, best))) best = h;
        if (best == null) return "NOTHING THAT I KNOW OF.";
        long left = next(d, best) - clock(s);
        String when = left > HOUR ? "NOT TODAY." : left > HOUR / 3 ? "BUT NOT YET." : "AND SOON.";
        return switch (best.id) {
            case "raid" -> "SOMEBODY IS COUNTING OUR SACKS FROM OUTSIDE, ";
            case "fair" -> "THERE ARE FLAGS ON THE ROAD, ";
            default -> "THE AIR SMELLS OF SOMETHING RARE, ";
        } + when;
    }

    /** Effie in capitals, to one player. */
    static void whisper(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("Effie Loud, on a slip: ").withStyle(ChatFormatting.GRAY).append(Component.literal(text).withStyle(ChatFormatting.GOLD)));
        p.playNotifySound(Sounds.get("sfx.paper"), SoundSource.NEUTRAL, 1, 1);
    }

    /** The same to everybody, with a bell. */
    static void cry(MinecraftServer s, String text, boolean bell) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (fresh(p)) continue;
            whisper(p, text);
            if (bell) p.playNotifySound(Sounds.get("sfx.bell"), SoundSource.NEUTRAL, .8f, 1.1f);
        }
    }

    // ------------------------------------------------------------ journal

    private static List<JsonObject> journal(ServerPlayer p) {
        Happening h = now(p.server);
        JsonObject page = h == null || fresh(p) ? null : h.page(p, tag(p.server, h));
        return page == null ? List.of() : List.of(page);
    }

    static JsonObject page(String id, String name, String ns, String why, String giver, JsonObject... steps) {
        JsonObject o = new JsonObject();
        o.addProperty("id", "events:" + id);
        o.addProperty("name", name);
        o.addProperty("cat", "side");
        o.addProperty("ns", ns);
        o.addProperty("why", why);
        o.addProperty("giver", giver);
        o.addProperty("state", "active");
        JsonArray all = new JsonArray();
        for (JsonObject x : steps) if (x != null) all.add(x);
        o.add("steps", all);
        return o;
    }

    static JsonObject step(String id, String text, String how, int have, int need, BlockPos at, String ns) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("text", text);
        o.addProperty("have", Math.min(have, need));
        o.addProperty("need", need);
        o.addProperty("done", have >= need);
        o.addProperty("open", have < need);
        o.addProperty("goal", "signal");
        o.addProperty("how", how);
        o.addProperty("pin", at == null ? "" : ns + ":event");
        if (at != null) {
            JsonArray a = new JsonArray();
            a.add(at.getX());
            a.add(at.getY());
            a.add(at.getZ());
            o.add("at", a);
        }
        return o;
    }

    // ------------------------------------------------------------ ground

    /** The first free place on the ground of this column. */
    static BlockPos ground(ServerLevel level, double x, double z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z));
    }

    /** The nearest place under the open sky that is as high as this one. */
    static BlockPos outside(ServerLevel level, BlockPos p, int from) {
        for (int r = from; r < 18; r++) for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            BlockPos g = ground(level, p.getX() + .5 + Math.cos(a) * r, p.getZ() + .5 + Math.sin(a) * r);
            BlockState under = level.getBlockState(g.below());
            if (Math.abs(g.getY() - p.getY()) <= 2 && under.isSolidRender(level, g.below()) && level.getFluidState(g).isEmpty() && level.getBlockState(g).getCollisionShape(level, g).isEmpty()) return g;
        }
        return p;
    }

    // ------------------------------------------------------------ for the tests and the cameras

    /** Begins at once, without the hour and the waiting. */
    public static boolean force(MinecraftServer s, String id) {
        for (Happening h : ALL) if (h.id.equals(id)) return begin(s, h);
        return false;
    }

    public static CompoundTag peek(MinecraftServer s) {
        return data(s);
    }

    /** What a restart does: the memory goes, the save comes back from bytes. */
    public static void restart(MinecraftServer s) {
        State st = state(s);
        CompoundTag was = st.save(new CompoundTag(), s.registryAccess());
        forget();
        for (ServerLevel l : s.getAllLevels()) for (var e : com.google.common.collect.Lists.newArrayList(l.getAllEntities())) if (e != null && e.getTags().contains("wk_event")) s.execute(e::discard);
        try {
            var out = new java.io.ByteArrayOutputStream();
            net.minecraft.nbt.NbtIo.writeCompressed(was, out);
            st.tag = State.read(net.minecraft.nbt.NbtIo.readCompressed(new java.io.ByteArrayInputStream(out.toByteArray()), net.minecraft.nbt.NbtAccounter.unlimitedHeap()), s.registryAccess()).tag;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        wake(s);
    }
}
