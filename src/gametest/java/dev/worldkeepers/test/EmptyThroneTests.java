package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Probe;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Votes;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.EmptyThrone;
import dev.worldkeepers.worlds.EmptyThroneExtra;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;

/** The great chair stands where it should, one can walk up to it, and the last fight and all four endings really change it. */
public final class EmptyThroneTests implements FabricGameTest {
    private static BlockPos point(MinecraftServer s, String name) {
        BlockPos p = WorldSystem.find(s, "empty_throne:" + name);
        if (p == null) throw new IllegalStateException("no point " + name);
        return p;
    }

    private static String block(ServerLevel l, BlockPos at) {
        return BuiltInRegistries.BLOCK.getKey(l.getBlockState(at).getBlock()).getPath();
    }

    private static final Map<ResourceKey<Level>, ServerLevel> LEFT = new java.util.HashMap<>();

    /** The game-test server only has the three vanilla dimensions. This opens a real one of ours, with its plan and its terrain. */
    @SuppressWarnings("unchecked")
    public static ServerLevel open(MinecraftServer s, String ns) {
        ServerLevel there = Worldkeepers.level(s, ns);
        if (there != null) return there;
        // Two that are open write into the same files. Not closed any earlier: a block change that still waits for its turn would then wait for ever.
        try {
            ServerLevel old = LEFT.remove(Worldkeepers.dimension(ns));
            if (old != null) old.close();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        try (var in = EmptyThroneTests.class.getResourceAsStream("/data/" + ns + "/dimension/world.json")) {
            var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            LevelStem stem = LevelStem.CODEC.parse(s.registryAccess().createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
            ServerLevel l = new ServerLevel(s, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) field(MinecraftServer.class, "storageSource").get(s), new DerivedLevelData(s.getWorldData(), s.getWorldData().overworldData()),
                    Worldkeepers.dimension(ns), stem, LoggerChunkProgressListener.create(0), false, 0, List.of(), false, null);
            ((Map<ResourceKey<Level>, ServerLevel>) field(MinecraftServer.class, "levels").get(s)).put(l.dimension(), l);
            ServerWorldEvents.LOAD.invoker().onWorldLoad(s, l);
            field(Class.forName("dev.worldkeepers.world.Travel"), "index").set(null, Map.of());
            return l;
        } catch (IOException | ReflectiveOperationException e) {
            throw new IllegalStateException("cannot open " + ns, e);
        }
    }

    /** Takes it out again, so that the tests after this one find the server as they expect it. */
    public static void close(ServerLevel l) {
        try {
            for (ServerPlayer p : List.copyOf(l.players())) l.getServer().getPlayerList().remove(p);
            ((Map<?, ?>) field(MinecraftServer.class, "levels").get(l.getServer())).remove(l.dimension());
            ((Map<?, ?>) field(Class.forName("dev.worldkeepers.world.Plan"), "LIVE").get(null)).remove(l.dimension());
            field(Class.forName("dev.worldkeepers.world.Travel"), "index").set(null, Map.of());
            LEFT.put(l.dimension(), l);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field field(Class<?> c, String name) throws ReflectiveOperationException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    /** The only one of this name that takes one thing. */
    private static Method method(String of, String name) throws ReflectiveOperationException {
        Method m = Arrays.stream(Class.forName(of).getDeclaredMethods()).filter(x -> x.getName().equals(name) && x.getParameterCount() == 1).findFirst().orElseThrow(() -> new NoSuchMethodException(of + "." + name));
        m.setAccessible(true);
        return m;
    }

    private static final int[] HALL = {-6, 6, -6, 8};

    /** Every chunk of the Throne. Loaded for real, not only asked for: this server ticks faster than the ground grows. */
    private static void hall(ServerLevel l, BlockPos chair, boolean on) {
        for (int x = HALL[0]; x <= HALL[1]; x++) for (int z = HALL[2]; z <= HALL[3]; z++) l.setChunkForced((chair.getX() >> 4) + x, (chair.getZ() >> 4) + z, on);
    }

    private static void loaded(GameTestHelper t, ServerLevel l, BlockPos chair) {
        LockSupport.parkNanos(5_000_000);
        for (int x = HALL[0]; x <= HALL[1]; x++) for (int z = HALL[2]; z <= HALL[3]; z++) t.assertTrue(l.isPositionEntityTicking(new BlockPos(chair.getX() + x * 16, 0, chair.getZ() + z * 16)), "still loading");
    }

    /** These tests use the same world: it takes a minute to grow. */
    private static int users = 4;

    private static void done(ServerLevel l) {
        if (--users == 0) close(l);
    }

    /** A step that throws anything but a failed assertion would stop the whole server, and every test after this one with it. */
    private record Steps(GameTestSequence run) {
        private static Runnable firm(Runnable step) {
            return () -> {
                try {
                    step.run();
                } catch (GameTestAssertException e) {
                    throw e;
                } catch (RuntimeException e) {
                    StackTraceElement at = Arrays.stream(e.getStackTrace()).filter(f -> f.getClassName().startsWith("dev.worldkeepers")).findFirst().orElse(e.getStackTrace()[0]);
                    throw new GameTestAssertException(e + " at " + at);
                }
            };
        }

        Steps thenExecute(Runnable step) {
            run.thenExecute(firm(step));
            return this;
        }

        Steps thenWaitUntil(Runnable step) {
            run.thenWaitUntil(firm(step));
            return this;
        }

        Steps thenIdle(int ticks) {
            run.thenIdle(ticks);
            return this;
        }

        void thenSucceed() {
            run.thenSucceed();
        }
    }

    private static void need(GameTestHelper t, boolean ok, String what) {
        if (!ok) t.fail(what);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100000, batch = "empty_throne_seat")
    public void theSeatAndItsPictures(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        ServerLevel l = open(s, "empty_throne");
        BlockPos chair = point(s, "the_chair").north(2), gate = point(s, "margin_gate");
        need(t, chair.getY() - gate.getY() == 56, "the seat is " + (chair.getY() - gate.getY()) + " above the ground, not 56");
        for (int i = 0; i < 10; i++) {
            BlockPos lamp = point(s, "sky_lamp_" + i);
            need(t, lamp.getY() - chair.getY() == (i < 5 ? 75 : 21) && lamp.getZ() - chair.getZ() == -44, "lamp " + i + " hangs at " + lamp.subtract(chair));
        }
        hall(l, chair, true);
        var run = new Steps(t.startSequence()).thenWaitUntil(() -> loaded(t, l, chair)).thenIdle(20).thenExecute(() -> {
            need(t, block(l, chair).equals("plain_chair"), "on the seat stands " + block(l, chair));
            int feet = gate.getY();
            for (int z = gate.getZ(); z > chair.getZ() + 3; z--) {   // every step of the stair, up the middle
                int next = feet - 2;
                for (int y = feet + 1; y >= feet - 1; y--) {
                    BlockPos at = new BlockPos(chair.getX(), y, z);
                    if (l.getBlockState(at.below()).getCollisionShape(l, at.below()).isEmpty() || !l.getBlockState(at).getCollisionShape(l, at).isEmpty() || !l.getBlockState(at.above()).getCollisionShape(l, at.above()).isEmpty()) continue;
                    next = y;
                    break;
                }
                need(t, next >= feet - 1, "the stair breaks off at " + (z - chair.getZ()) + " south, height " + (feet - gate.getY()));
                feet = next;
            }
            need(t, feet == chair.getY(), "the stair ends " + (chair.getY() - feet) + " below the seat");
            EmptyThroneExtra.redraw(l, 0);
        }).thenIdle(60).thenExecute(() -> {
            need(t, block(l, chair.offset(0, -1, 9)).equals("chalk_line"), "the Draft drew no line, but " + block(l, chair.offset(0, -1, 9)));
            EmptyThroneExtra.redraw(l, -1);
        }).thenIdle(60);
        Map<String, Supplier<String>> wrong = new LinkedHashMap<>();
        wrong.put("inherit", () -> block(l, chair.offset(0, -1, 9)).equals("wine_cloth") && !l.getBlockState(chair.above(6)).isAir() ? null : "no carpet or no thread");
        wrong.put("release", () -> block(l, chair.offset(10, -1, 3)).matches("grass_block|moss_block") ? null : "no hill but " + block(l, chair.offset(10, -1, 3)));
        wrong.put("complete", () -> block(l, chair.offset(15, -1, 3)).endsWith("terracotta") ? null : "no wedge but " + block(l, chair.offset(15, -1, 3)));
        wrong.put("destroy", () -> l.getBlockState(chair.offset(0, 145, -44)).isAir() ? null : "the curve still stands");
        for (var e : wrong.entrySet()) run = run.thenExecute(() -> {
            need(t, !l.getBlockState(chair.offset(0, 145, -44)).isAir(), "there was no curve on top of the chair before " + e.getKey());
            EmptyThroneExtra.rehearse(l, e.getKey());
        }).thenIdle(60).thenExecute(() -> need(t, e.getValue().get() == null, e.getKey() + ": " + e.getValue().get()));
        run.thenExecute(() -> done(l)).thenSucceed();
    }

    private static List<WkMob> pieces(ServerLevel l) {
        List<WkMob> out = new ArrayList<>();
        for (Entity e : l.getAllEntities()) if (e instanceof WkMob m && m.isAlive() && m.contentId().startsWith("empty_throne:draft_")) out.add(m);
        return out;
    }

    private static List<Entity> guests(ServerLevel l) {
        List<Entity> out = new ArrayList<>();
        for (Entity e : l.getAllEntities()) if (e instanceof WkMob m && m.contentId().startsWith("empty_throne:guest_")) out.add(m);
        return out;
    }

    private static BlockPos stone(MinecraftServer s) {
        var at = WorldSystem.locate(s, "rematch:empty_throne:first_draft");   // the key the museum uses
        if (at == null) throw new GameTestAssertException("the Draft has no stone for a rematch");
        return at.pos();
    }

    private static final List<String> DUTIES = List.of("warmth", "passage", "rest", "memory", "weight", "daring", "renewal", "foresight", "making");

    /** The answers on the open ballot. */
    private static List<String> ballot() {
        try {
            Object now = field(Votes.class, "now").get(null);
            return now == null ? List.of() : List.copyOf((java.util.Collection<String>) field(now.getClass(), "options").get(now));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void hit(ServerPlayer p, WkMob m) {
        m.invulnerableTime = 0;
        m.hurt(p.damageSources().playerAttack(p), 1e5f);
    }

    private static WkMob draft(ServerLevel l) {
        return MobSystem.find(l, "empty_throne:first_draft");
    }

    /** In pair n: two pieces, the right health, and awake. */
    private static void at(GameTestHelper t, ServerLevel l, int pair, String when) {
        WkMob d = draft(l);
        t.assertTrue(d != null, when + ": there is no Draft");
        float left = d.getHealth() / d.getMaxHealth(), want = EmptyThroneExtra.left(pair);
        t.assertTrue(d.phase() == EmptyThroneExtra.APART && Math.abs(left - want) < .02f && pieces(l).size() == 2, when + ": phase " + d.phase() + ", " + Math.round(left * 100) + " % instead of " + Math.round(want * 100) + ", " + pieces(l).size() + " pieces, " + d.state());
    }

    private static void stand(ServerPlayer p, ServerLevel l, BlockPos at) {
        p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, 180, 0);
        p.hasChangedDimension();   // the client's answer; until then nothing can hurt them
    }

    /** What a quit and a new start do to the hall: everybody is written down, taken away and read again. */
    private static void restart(ServerLevel l) {
        for (ServerPlayer p : List.copyOf(l.players())) l.getServer().getPlayerList().remove(p);
        List<WkMob> all = pieces(l);
        all.add(draft(l));
        for (WkMob m : all) {
            CompoundTag tag = new CompoundTag();
            m.save(tag);
            m.discard();
            l.addFreshEntity(EntityType.loadEntityRecursive(tag, l, e -> e));
        }
        try {
            ((List<?>) field(Class.forName("dev.worldkeepers.worlds.EmptyThrone"), "PAIR").get(null)).clear();
            field(Class.forName("dev.worldkeepers.worlds.EmptyThrone"), "stage").setInt(null, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Whatever happens once the Draft has come apart, the fight goes on where it was. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100000, batch = "empty_throne_fight")
    public void theLastFightHolds(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        for (ServerPlayer q : List.copyOf(s.getPlayerList().getPlayers())) {   // left by other tests, each would get a vote
            Worldkeepers.LOG.info("Last fight: {} of another test leaves", q.getScoreboardName());
            s.getPlayerList().remove(q);
        }
        ServerLevel l = open(s, "empty_throne");
        BlockPos chair = point(s, "the_chair"), den = chair.north(8);
        Map<String, String> before = new HashMap<>();
        Map<String, String> won = Map.of("first_court", "yes", "second_court", "yes", "third_court", "yes",
                "court_sky", "hanne", "court_night", "ruth", "court_roads", "abel");
        for (String f : List.of("pieces", "loose", "draft", "ending", "resolution", "keeper", "scene", "drawn", "dim", "upstairs",
                "held_warmth", "held_weight", "held_rest", "held_memory", "held_passage", "held_daring")) before.put(f, Facts.get(s, "empty_throne:" + f));
        won.keySet().forEach(f -> before.put(f, Facts.get(s, "empty_throne:" + f)));
        before.keySet().forEach(f -> Facts.set(s, "empty_throne:" + f, won.get(f)));
        hall(l, chair, true);
        ServerPlayer[] p = new ServerPlayer[3], away = new ServerPlayer[1];
        ItemStack[] hand = {ItemStack.EMPTY};
        List<java.util.function.Supplier<List<String>>> told = new ArrayList<>();
        java.util.function.LongSupplier hints = () -> told.getFirst().get().stream().filter(x -> x.contains("The Draft cannot be hurt")).count();
        String act = Facts.get(s, "worldkeepers:act");
        long time = s.overworld().getDayTime();
        new Steps(t.startSequence()).thenWaitUntil(() -> loaded(t, l, chair)).thenIdle(40).thenExecute(() -> {
            if (draft(l) == null) MobSystem.place(l, "empty_throne:first_draft", den);
        }).thenIdle(20).thenExecute(() -> {
            away[0] = Dummy.join(s.overworld(), "Hal");   // is in another world all the time and never answers
            p[0] = Dummy.join(l, "Ada");
            stand(p[0], l, den.south(8));
            MobSystem.wake(p[0], "empty_throne:first_draft");
            draft(l).setHealth(draft(l).getMaxHealth() * .78f);
        }).thenWaitUntil(() -> at(t, l, 0, "the first pair")).thenExecute(() -> {
            // Its blows do nothing while the two stand, and whoever tries is told once in three seconds.
            told.add(told(p[0], "say"));
            float health = draft(l).getHealth();
            for (int i = 0; i < 5; i++) dev.worldkeepers.combat.Blows.hurt(p[0], draft(l), 500);
            need(t, draft(l).getHealth() == health, "the Draft was hurt while its two stand");
            need(t, hints.getAsLong() == 1, "told " + hints.getAsLong() + " times instead of once: " + told.getFirst().get());
            for (WkMob m : pieces(l)) need(t, m.hasEffect(MobEffects.GLOWING), m.contentId() + " does not glow");
        }).thenIdle(40).thenExecute(() -> {
            hit(p[0], draft(l));
            need(t, hints.getAsLong() == 1, "told again after two seconds");
        }).thenIdle(30).thenExecute(() -> {
            hit(p[0], draft(l));
            need(t, hints.getAsLong() == 2, "told " + hints.getAsLong() + " times instead of a second time after three seconds");
            p[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 90, 4));
            p[0].getFoodData().setFoodLevel(10);
            p[0].setHealth(5);
            hand[0] = p[0].getMainHandItem();
            p[0].setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            pieces(l).forEach(Entity::discard);
        }).thenIdle(86).thenExecute(() -> {
            float got = p[0].getHealth() - 5, want = p[0].getMaxHealth() * .2f;
            p[0].setItemInHand(InteractionHand.MAIN_HAND, hand[0]);
            need(t, got > want - .2f && got < want + 2, "between two pairs bare hands get " + got + " health instead of " + want);
        })
        .thenWaitUntil(() -> at(t, l, 1, "the second pair")).thenExecute(() -> {
            stand(p[0], l, den.south(60));
            WkMob far = pieces(l).getFirst();
            far.teleportTo(den.getX() + 40, den.getY(), den.getZ());
        }).thenIdle(400).thenExecute(() -> {
            at(t, l, 1, "60 blocks away for 20 seconds");
            for (WkMob m : pieces(l)) need(t, Math.hypot(m.getX() - den.getX(), m.getZ() - den.getZ()) < 26, "a piece got " + m.position().distanceTo(Vec3.atCenterOf(den)) + " away");
            need(t, draft(l).state() == WkMob.State.SIT, "it does not wait but is " + draft(l).state());
            stand(p[0], l, den.south(8));
        }).thenIdle(60).thenExecute(() -> {
            at(t, l, 1, "back again");
            need(t, draft(l).state() != WkMob.State.SIT, "it still sits");
            p[1] = Dummy.join(l, "Ben");
            stand(p[1], l, den.south(6));
            for (int i = 0; i < 20 && !p[0].hasEffect(MobEffects.DAMAGE_RESISTANCE); i++) {
                p[0].invulnerableTime = 0;
                p[0].hurt(l.damageSources().mobAttack(draft(l)), 1e6f);
            }
            need(t, p[0].isAlive() && p[0].hasEffect(MobEffects.DAMAGE_RESISTANCE), "nobody catches whoever falls in the last fight");
        }).thenIdle(200).thenExecute(() -> {
            at(t, l, 1, "one of two fell");
            need(t, p[0].isAlive() && p[0].position().distanceTo(Vec3.atCenterOf(chair)) < 30, "whoever fell is not back at the chair");
            restart(l);
        }).thenIdle(60).thenExecute(() -> {
            p[2] = Dummy.join(l, "Cleo");
            stand(p[2], l, den.south(20));
        }).thenWaitUntil(() -> at(t, l, 1, "after a restart")).thenExecute(() -> {
            stand(p[2], l, den.south(300));   // out of the hall for long enough that it gives up
        }).thenIdle(400).thenExecute(() -> stand(p[2], l, den.south(20)))
        .thenWaitUntil(() -> at(t, l, 1, "after everybody had left")).thenExecute(() -> pieces(l).forEach(Entity::discard))
        .thenWaitUntil(() -> at(t, l, 2, "the third pair")).thenExecute(() -> pieces(l).forEach(Entity::discard))
        .thenWaitUntil(() -> t.assertTrue(draft(l).phase() == EmptyThroneExtra.LAMPS && !draft(l).isInvulnerable(), "the lamps do not begin")).thenIdle(40).thenExecute(() -> restart(l))
        .thenIdle(20).thenExecute(() -> stand(p[0] = Dummy.join(l, "Dora"), l, den.south(8)))   // near enough to wake it by herself
        .thenWaitUntil(() -> t.assertTrue(draft(l).phase() == EmptyThroneExtra.LAMPS && draft(l).getHealth() < draft(l).getMaxHealth() * .34f, "a restart at the lamps: phase " + draft(l).phase()))
        .thenWaitUntil(() -> t.assertTrue(EmptyThroneExtra.lit() == 4, "only " + EmptyThroneExtra.lit() + " of four lamps burn"))
        .thenExecute(() -> draft(l).setHealth(draft(l).getMaxHealth() * .12f))
        .thenWaitUntil(() -> t.assertTrue(draft(l).phase() == EmptyThroneExtra.LAST, "it does not let go")).thenIdle(40).thenExecute(() -> {
            need(t, Facts.get(s, "empty_throne:loose").equals("yes"), "nobody wrote down that it has let go");
            need(t, Facts.get(s, "empty_throne:draft").equals(Facts.UNKNOWN), "it finished before the knots were handed over");
            restart(l);
        }).thenIdle(20).thenExecute(() -> stand(p[0] = Dummy.join(l, "Eve"), l, den.south(8)))
        .thenIdle(60).thenExecute(() -> need(t, draft(l).phase() == EmptyThroneExtra.LAST, "come back at the very end: phase " + draft(l).phase() + ", health " + draft(l).getHealth()))
        .thenExecute(() -> stand(p[0], l, den.south(300))).thenIdle(200).thenExecute(() -> {
            need(t, draft(l) != null && draft(l).phase() == EmptyThroneExtra.LAST, "the Draft left while the hall was empty");
            stand(p[0], l, den.south(8));
        }).thenIdle(240).thenExecute(() -> {
            need(t, draft(l) != null && draft(l).phase() == EmptyThroneExtra.LAST && draft(l).state() == WkMob.State.SIT, "the last handoff did not wait");
            need(t, Facts.get(s, "empty_throne:dim").equals(Facts.UNKNOWN), "lamps in the sky are still out");
            // Eve came after the last court, and everybody who won one is gone.
            need(t, p[0].getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse("empty_throne:knotted_cord"))) == 1, "whoever comes late has no cord");
            // A friend with three of them has walked off and does not touch the keyboard.
            p[1] = Dummy.join(l, "Fay");
            stand(p[1], l, den.south(300));
            for (String d : List.of("warmth", "weight", "rest")) Facts.set(s, "empty_throne:held_" + d, p[1].getStringUUID());
        }).thenWaitUntil(() -> {
            for (Entity e : List.copyOf(guests(l))) UseEntityCallback.EVENT.invoker().interact(p[0], l, InteractionHand.MAIN_HAND, e, null);
            t.assertTrue(Facts.get(s, "empty_throne:draft").equals("held"), "somebody who came late cannot let go, or a friend who is away keeps the knots");
        }).thenExecute(() -> s.getPlayerList().remove(p[1])).thenWaitUntil(() -> t.assertTrue(Facts.get(s, "empty_throne:draft").equals("seen"), "Tolly does not come to an end")).thenExecute(() -> {
            need(t, draft(l) == null, "the Draft is still there after Tolly");
            stand(p[0], l, stone(s).above());   // where the museum sends a rematch
            MobSystem.wake(p[0], "empty_throne:first_draft");
        }).thenIdle(200).thenExecute(() -> {
            need(t, draft(l) != null && draft(l).state() != WkMob.State.SLEEP, "the rematch fell asleep: its stone is too far away");
            float full = p[0].getHealth();
            p[0].invulnerableTime = 0;
            p[0].hurt(l.damageSources().mobAttack(draft(l)), 20);
            need(t, p[0].getHealth() < full, "nothing hurts in a rematch");
            for (int i = 0; i < 20 && p[0].isAlive(); i++) {
                p[0].invulnerableTime = 0;
                p[0].hurt(l.damageSources().mobAttack(draft(l)), 1e6f);
            }
            need(t, !p[0].isAlive(), "a rematch cannot be lost");
            p[0] = s.getPlayerList().respawn(p[0], false, Entity.RemovalReason.KILLED);
            p[0].connection.player = p[0];   // a client's click on "respawn" does this
            p[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            p[0].setHealth(1000);
        }).thenWaitUntil(() -> {   // the world's own journey to the arrival has ended
            LockSupport.parkNanos(1_000_000);
            try {
                t.assertFalse(((Map<?, ?>) field(Class.forName("dev.worldkeepers.world.Travel"), "MOVING").get(null)).containsKey(p[0].getUUID()), "still travelling");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }).thenIdle(100).thenExecute(() -> {
            need(t, p[0].level() == l && p[0].position().distanceTo(Vec3.atCenterOf(chair)) < 30, "whoever loses a rematch does not come back to the hall but to " + p[0].blockPosition().subtract(chair) + " in " + p[0].level().dimension().location());
            need(t, Facts.get(s, "empty_throne:draft").equals("seen") && Facts.get(s, "empty_throne:ending").equals(Facts.UNKNOWN), "a lost rematch took the first win away");
            stand(p[0], l, den.south(300));   // gives up
        }).thenIdle(400).thenExecute(() -> {
            stand(p[0], l, den.south(20));
        }).thenIdle(60).thenExecute(() -> {
            need(t, draft(l) == null, "a rematch that was given up waits beside the chair");
            s.getPlayerList().remove(away[0]);   // alone one can put the question away
            Hooks.USES.get("empty_throne:chair").use(p[0], l, chair, ItemStack.EMPTY);
            need(t, ballot().equals(List.of("keep", "free", "share")), "after a lost rematch one can choose " + ballot());
            for (String d : DUTIES) Facts.set(s, "empty_throne:signed_" + d, "yes");
            Votes.pick(p[0], "");   // put away, nothing decided
            Hooks.USES.get("empty_throne:chair").use(p[0], l, chair, ItemStack.EMPTY);
            need(t, ballot().equals(List.of("keep", "free", "share", "other")), "nine signatures do not open the fourth: " + ballot());
            Votes.pick(p[0], "");
            for (String d : DUTIES) Facts.set(s, "empty_throne:signed_" + d, null);
            stand(p[0], l, stone(s).above());
            MobSystem.wake(p[0], "empty_throne:first_draft");
        }).thenIdle(40).thenExecute(() -> {
            stand(p[0], l, den.south(8));
            draft(l).setHealth(draft(l).getMaxHealth() * .78f);
        }).thenWaitUntil(() -> {
            for (WkMob m : pieces(l)) hit(p[0], m);
            t.assertTrue(draft(l).phase() == EmptyThroneExtra.LAMPS, "the six of the rematch cannot be beaten: " + pieces(l).size() + " left");
        }).thenExecute(() -> draft(l).setHealth(draft(l).getMaxHealth() * .12f)).thenWaitUntil(() -> {
            if (draft(l) != null) hit(p[0], draft(l));
            t.assertTrue(draft(l) == null, "the rematch has no end");
        }).thenIdle(40).thenExecute(() -> {
            need(t, Facts.get(s, "empty_throne:draft").equals("seen") && Facts.get(s, "empty_throne:ending").equals(Facts.UNKNOWN), "the rematch changed the story");
            away[0] = Dummy.join(s.overworld(), "Hal");
            ServerPlayer leaves = Dummy.join(l, "Ivy");
            Hooks.USES.get("empty_throne:chair").use(p[0], l, chair, ItemStack.EMPTY);
            Votes.pick(leaves, "free");
            s.getPlayerList().remove(leaves);
            Votes.pick(p[0], "keep");
        }).thenIdle(100).thenExecute(() -> {
            need(t, away[0].connection.isAcceptingMessages() && Facts.get(s, "empty_throne:ending").equals(Facts.UNKNOWN), "nobody waited for the friend in another world");
        }).thenWaitUntil(() -> t.assertTrue(Facts.get(s, "empty_throne:keeper").equals(p[0].getStringUUID()), "nobody sat down, ending " + Facts.get(s, "empty_throne:ending"))).thenIdle(60).thenExecute(() -> {
            s.getPlayerList().remove(away[0]);
            need(t, !Feats.has(p[0], "empty_throne:morning_after"), "the morning after came while the ending still plays");
            p[1] = Dummy.join(s.overworld(), "Finn");   // a friend in another world
        }).thenWaitUntil(() -> t.assertTrue(Facts.get(s, "empty_throne:scene").equals(Facts.UNKNOWN), "the ending has no end"))
        .thenExecute(() -> p[2] = Dummy.join(s.overworld(), "Gus")).thenIdle(80).thenExecute(() -> {
            need(t, Feats.has(p[0], "empty_throne:morning_after"), "no morning after for whoever decided");
            need(t, Feats.has(p[1], "empty_throne:morning_after"), "no morning after for a friend in another world");
            need(t, !Feats.has(p[2], "empty_throne:morning_after"), "a morning after for somebody who was not there");
            for (Entity e : guests(s.overworld())) MobSystem.remove(s, ((WkMob) e).contentId());
            for (ServerPlayer q : p) s.getPlayerList().remove(q);
            s.overworld().setDayTime(time);
            Facts.set(s, "worldkeepers:act", act.equals(Facts.UNKNOWN) ? null : act);
            try {
                Object save = method("dev.worldkeepers.story.Save", "of").invoke(null, s);
                ((Map<?, ?>) field(save.getClass(), "votes").get(save)).remove("empty_throne:ending");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            before.forEach((f, v) -> Facts.set(s, "empty_throne:" + f, v.equals(Facts.UNKNOWN) ? null : v));
            for (ServerPlayer q : List.copyOf(l.players())) s.getPlayerList().remove(q);
            done(l);
        }).thenSucceed();
    }

    /** "Which Door?" strikes from behind with every fourth stab, and only then. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "empty_throne_door")
    public void theFourthStabOpensADoor(GameTestHelper t) {
        ServerPlayer p = Dummy.join(t.getLevel(), "Dinah");
        Vec3 at = Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 1)));
        p.moveTo(at.x, at.y, at.z, 0, 0);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CombatSystem.WEAPONS.values().stream().filter(w -> w.family.id.equals("empty_throne:relic_which_door")).findFirst().orElseThrow()));
        LivingEntity z = Probe.zombie(t, p, 2);
        z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));   // or it burns by day
        float full = z.getHealth();
        for (int i = 0; i < 3; i++) Probe.land(p, z);
        t.runAfterDelay(10, () -> {
            need(t, z.getHealth() == full, "a door before the fourth stab");
            Probe.land(p, z);
        });
        t.runAfterDelay(20, () -> {
            need(t, z.getHealth() < full, "the fourth stab opens no door");
            z.discard();
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    private static net.minecraft.world.level.block.state.BlockState thing(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("empty_throne:" + path)).defaultBlockState();
    }

    /** Whoever leaves in the middle of the hour leaves no cold house here, no house in the world they go to, and the court free for the next. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "empty_throne_work")
    public void theHourEndsWithItsWorker(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        ServerLevel l = open(s, "empty_throne"), home = s.overworld();
        List<BlockPos> houses = java.util.stream.IntStream.range(0, 12).mapToObj(i -> WorldSystem.find(s, "empty_throne:house_" + i)).toList();
        java.util.function.Function<ServerLevel, List<String>> look = w -> houses.stream().map(b -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(w.getBlockState(b).getBlock()).getPath()).toList();
        BlockPos at = houses.getFirst();
        List<String> warm = look.apply(l), before = look.apply(home);
        ServerPlayer[] p = new ServerPlayer[3];
        java.util.function.IntConsumer start = i -> {
            p[i] = Dummy.join(l, "Worker" + i);
            p[i].teleportTo(l, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 0, 0);
            Hooks.signal(p[i], "empty_throne:work_sky", 1);
        };
        start.accept(0);
        t.runAfterDelay(130, () -> {
            need(t, !look.apply(l).equals(warm), "nothing goes cold in the first hour");
            p[0].teleportTo(home, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 0, 0);
        });
        t.runAfterDelay(135, () -> {
            need(t, look.apply(home).equals(before), "the hour built houses in another world");
            need(t, look.apply(l).equals(warm), "a house stays cold after its worker left");
            start.accept(1);
        });
        t.runAfterDelay(265, () -> {
            need(t, !look.apply(l).equals(warm), "nothing goes cold in the second hour");
            net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p[1].connection, s);
            s.getPlayerList().remove(p[1]);
        });
        t.runAfterDelay(270, () -> {
            need(t, look.apply(l).equals(warm), "a house stays cold after its worker quit");
            start.accept(2);
        });
        BlockPos lamp = WorldSystem.find(s, "empty_throne:ward_lamp_0").above(6), hearth = WorldSystem.find(s, "empty_throne:fire_0");
        t.runAfterDelay(400, () -> {
            need(t, !look.apply(l).equals(warm), "the court stays occupied after its worker quit");
            s.getPlayerList().remove(p[0]);
            p[1] = Dummy.join(l, "Nobody");   // somebody has to be in this world, or nothing happens there
            p[1].teleportTo(l, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 0, 0);
            p[2].teleportTo(home, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 0, 0);
        });
        // What a stop of the server in the middle leaves behind.
        t.runAfterDelay(410, () -> {
            l.setChunkForced(lamp.getX() >> 4, lamp.getZ() >> 4, true);
            l.setChunkForced(hearth.getX() >> 4, hearth.getZ() >> 4, true);
            l.setBlock(at, thing("tiny_house_lost"), 3);
            need(t, l.getBlockState(lamp).is(thing("hall_light").getBlock()), "over the ward hangs " + l.getBlockState(lamp));
            l.setBlock(lamp, thing("hall_light_out"), 3);
            l.setBlock(hearth, thing("lit_fire"), 3);
            Facts.set(s, "empty_throne:morning", "keep");
            EmptyThrone.morning(s, home.getSharedSpawnPos());
        });
        t.runAfterDelay(450, () -> {
            need(t, look.apply(l).equals(warm), "a lost house stays lost after a restart");
            need(t, l.getBlockState(lamp).is(thing("hall_light").getBlock()), "a ward lamp stays out after a restart");
            need(t, l.getBlockState(hearth).is(thing("cold_fire").getBlock()), "a fire burns on after a restart");
            need(t, MobSystem.find(home, "empty_throne:guest_curator") != null, "nobody comes in the morning after a restart");
            need(t, Facts.get(s, "empty_throne:morning").equals(Facts.UNKNOWN), "the guests of the morning would come twice");
            for (String g : List.of("guest_curator", "guest_crane", "guest_nettie")) MobSystem.remove(s, "empty_throne:" + g);
            l.setChunkForced(lamp.getX() >> 4, lamp.getZ() >> 4, false);
            l.setChunkForced(hearth.getX() >> 4, hearth.getZ() >> 4, false);
            s.getPlayerList().remove(p[1]);
            s.getPlayerList().remove(p[2]);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void chalkSurvivesACrash(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        BlockPos line = t.absolutePos(new BlockPos(1, 2, 1)), built = line.east(2);
        var before = new EmptyThroneExtra.Chalk();
        before.draw(l, line, Blocks.WHITE_WOOL.defaultBlockState(), 0);
        before.draw(l, built, Blocks.WHITE_WOOL.defaultBlockState(), 0);
        need(t, block(l, line).equals("white_wool"), "nothing was drawn");
        l.setBlockAndUpdate(built, Blocks.STONE.defaultBlockState());   // a player built over this one
        EmptyThroneExtra.Chalk.read(before.save(new CompoundTag(), l.registryAccess()), l.registryAccess()).wipe(l);
        need(t, l.getBlockState(line).isAir(), "the line stayed after a restart");
        need(t, block(l, built).equals("stone"), "wiping took a block that was not chalk");
        t.succeed();
    }

    /** What this player is told from now on, by quests ("toast") or by somebody ("say"). */
    private static java.util.function.Supplier<List<String>> told(ServerPlayer p, String kind) {
        try {
            Class<?> c = net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl.getAddon(p.connection).getClass();
            while (!c.getSimpleName().equals("AbstractChanneledNetworkAddon")) c = c.getSuperclass();
            @SuppressWarnings("unchecked") var known = (java.util.Set<net.minecraft.resources.ResourceLocation>) field(c, "sendableChannels").get(net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl.getAddon(p.connection));
            known.add(dev.worldkeepers.story.StoryNet.Out.TYPE.id());
            var line = field(net.minecraft.server.network.ServerCommonPacketListenerImpl.class, "connection").get(p.connection);
            var channel = (io.netty.channel.embedded.EmbeddedChannel) field(net.minecraft.network.Connection.class, "channel").get(line);
            channel.outboundMessages().clear();
            return () -> ((io.netty.channel.embedded.EmbeddedChannel) channel.flush()).outboundMessages().stream().filter(m -> m instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket x && x.payload() instanceof dev.worldkeepers.story.StoryNet.Out o && o.kind().equals(kind))
                    .map(m -> ((dev.worldkeepers.story.StoryNet.Out) ((net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket) m).payload()).json()).toList();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Basil's brush comes back, but never onto the ground every second. And nobody is sent to a court that is already won. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "empty_throne_brush")
    public void oneBrushAndTheRightCourt(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        ServerLevel l = open(s, "empty_throne");
        BlockPos at = WorldSystem.find(s, "empty_throne:house_0");
        var brush = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("empty_throne:green_brush"));
        ServerPlayer p = Dummy.join(l, "Painter");
        p.teleportTo(l, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 0, 0);
        for (int i = 0; i < 36; i++) p.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
        Hooks.run(p, List.of("start:empty_throne:green_paint"));
        t.runAfterDelay(100, () -> {
            need(t, Facts.questState.apply(p, "empty_throne:green_paint").equals("step:paint"), "the painting has not begun");
            need(t, p.getInventory().countItem(brush) == 0 && l.getEntities(EntityType.ITEM, e -> e.getItem().is(brush)).isEmpty(), "brushes rain on a full bag");
            p.getInventory().items.set(5, ItemStack.EMPTY);
        });
        t.runAfterDelay(160, () -> {
            need(t, p.getInventory().countItem(brush) == 1, "brushes in the bag: " + p.getInventory().countItem(brush));
            var told = told(p, "toast");
            Map<String, String> old = new HashMap<>();
            for (String f : List.of("court_roads", "court_night", "court_sky", "third_court")) {
                old.put(f, Facts.get(s, "empty_throne:" + f));
                Facts.set(s, "empty_throne:" + f, Facts.UNKNOWN);
            }
            Facts.set(s, "empty_throne:court_roads", "ruth");
            Facts.set(s, "empty_throne:court_night", "walter");
            Hooks.run(p, List.of("start:empty_throne:last_court"));
            String all = String.join(" ", told.get());
            old.forEach((f, was) -> Facts.set(s, "empty_throne:" + f, was));
            need(t, all.contains("The last court. Go to the Court of Sky") && !all.contains("Court of Night"), Facts.questState.apply(p, "empty_throne:last_court") + ", told: " + all);
            s.getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** Nobody who jumps no higher than a block gets stuck on the way there. */
    private static boolean walks(ServerLevel l, BlockPos from, BlockPos to) {
        java.util.function.Predicate<BlockPos> free = q -> l.getBlockState(q).getCollisionShape(l, q).isEmpty();
        java.util.function.Predicate<BlockPos> floor = q -> !free.test(q.below()) && l.getBlockState(q.below()).getCollisionShape(l, q.below()).max(net.minecraft.core.Direction.Axis.Y) <= 1 && free.test(q) && free.test(q.above());
        var todo = new java.util.ArrayDeque<>(List.of(from));
        var seen = new java.util.HashSet<>(todo);
        while (!todo.isEmpty()) {
            BlockPos at = todo.poll();
            if (at.closerThan(to, 3)) return true;
            for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) for (int up = free.test(at.above(2)) ? 1 : 0; up >= -3; up--) {
                BlockPos next = at.relative(side).above(up);
                if (up < 0 && !free.test(next.above(-up)) || !floor.test(next)) continue;
                if (from.closerThan(next, 160) && seen.add(next)) todo.add(next);
                break;
            }
        }
        return false;
    }

    private static void ground(ServerLevel l, BlockPos at, boolean on) {
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) l.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, on);
    }

    private static void grown(GameTestHelper t, ServerLevel l, BlockPos at) {
        LockSupport.parkNanos(5_000_000);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) t.assertTrue(l.isPositionEntityTicking(at.offset(x * 16, 0, z * 16)), "still loading");
    }

    /** The words name the button, and the light leads to somebody to talk to and never between two sleeping rulers. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "empty_throne_words")
    public void theLightLeadsToPeople(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        ServerLevel l = open(s, "empty_throne");
        List<String> bad = new ArrayList<>();
        for (String q : List.of("take_a_number", "first_court", "doors_shut", "last_court", "two_chairs", "the_chair")) for (var step : dev.worldkeepers.core.Content.objects(dev.worldkeepers.core.Content.get("quests", "empty_throne:" + q), "steps")) {
            String text = dev.worldkeepers.core.Content.str(step, "text", ""), goal = step.get("goal").toString(), pin = dev.worldkeepers.core.Content.str(step, "pin", "");
            if (text.toLowerCase().replace("right click", "").contains("click")) bad.add(q + " does not say which click: " + text);
            BlockPos at = WorldSystem.find(s, pin);
            if (!pin.startsWith("empty_throne:")) continue;   // the other worlds are not open here
            if (at == null) bad.add(q + " leads nowhere: " + pin);
            else if (goal.contains("_court") || goal.contains("talk")) for (String r : List.of("hanne", "edmund", "ruth", "walter", "abel", "dinah")) if (at.closerThan(WorldSystem.find(s, "boss:empty_throne:ruler_" + r), 20)) bad.add(q + " leads into the fight with " + r);
        }
        dev.worldkeepers.core.Content.all("mobs").forEach((id, m) -> {
            if (id.startsWith("empty_throne:") && dev.worldkeepers.core.Content.str(m, "kind", "").matches("boss|miniboss") && dev.worldkeepers.core.Content.str(m, "tip", "").isEmpty()) bad.add(id + " does not say how to beat it");
        });
        need(t, bad.isEmpty(), String.join("; ", bad));
        t.succeed();
    }

    /** One can walk into every court and out again, one Lisle is enough, and two players share an hour and a fight. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100000, batch = "empty_throne_courts")
    public void theCourtsForTwo(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        ServerLevel l = open(s, "empty_throne");
        ServerPlayer[] p = new ServerPlayer[2];
        Map<String, String> before = new HashMap<>();
        for (String f : List.of("court_sky", "court_night", "court_roads", "worked_sky", "first_hour", "boss_ruler_hanne", "boss_ruler_edmund", "fell_sky")) before.put(f, Facts.get(s, "empty_throne:" + f));
        before.keySet().forEach(f -> Facts.set(s, "empty_throne:" + f, null));
        var run = new Steps(t.startSequence());
        Map<String, BlockPos> outside = new LinkedHashMap<>();   // from the workroom to the lawn
        outside.put("night", new BlockPos(-41, 8, -26));
        outside.put("roads", new BlockPos(0, 0, 14));
        outside.put("sky", new BlockPos(0, 0, 21));
        for (var e : outside.entrySet()) {
            BlockPos work = point(s, "work_" + e.getKey()), hall = point(s, e.getKey() + "_hall"), door = work.offset(e.getValue());
            run = run.thenExecute(() -> ground(l, work, true)).thenWaitUntil(() -> grown(t, l, work)).thenIdle(20).thenExecute(() -> {
                String at = "the Court of " + e.getKey();
                need(t, walks(l, door, work), at + ": no way in to the people");
                need(t, walks(l, work, door), at + ": no way out again");
                need(t, walks(l, work, hall) && walks(l, hall, door), at + ": no way to the hall or out of it");
                if (!e.getKey().equals("sky")) ground(l, work, false);
            });
        }
        BlockPos table = point(s, "work_sky"), front = point(s, "front_hall");
        String lisle = "empty_throne:lisle", steward = "empty_throne:lisle_steward";
        run.thenExecute(() -> {
            for (int i = 0; i < 2; i++) {
                p[i] = Dummy.join(l, i == 0 ? "Hal" : "Ivy");
                p[i].addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 99999, 4));
                stand(p[i], l, table);
            }
            Hooks.signal(p[0], "empty_throne:work_sky", 1);
            Hooks.signal(p[1], "empty_throne:work_sky", 1);
        }).thenWaitUntil(() -> {
            BlockPos cold = null;
            for (int i = 0; i < 12; i++) if (block(l, point(s, "house_" + i)).matches("tiny_house_(cold|loose)")) cold = point(s, "house_" + i);
            t.assertTrue(cold != null, "nothing goes cold");
            net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.invoker().interact(p[1], l, InteractionHand.MAIN_HAND, cold, net.minecraft.core.Direction.UP);
            need(t, block(l, cold).equals("tiny_house"), "a friend's left click does not help: " + block(l, cold));
        }).thenExecute(() -> {
            try {
                Object cord = ((Map<?, ?>) field(EmptyThrone.class, "CORDS").get(null)).get(p[0].getUUID()), work = field(cord.getClass(), "work").get(cord);
                field(work.getClass(), "tick").setInt(work, 1198);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }).thenIdle(10).thenExecute(() -> {
            for (ServerPlayer q : p) need(t, dev.worldkeepers.core.Keeper.of(q).flag("empty_throne:hour_sky"), q.getScoreboardName() + " has not done the hour");
            need(t, Facts.get(s, "empty_throne:worked_sky").equals("yes") && Facts.get(s, "empty_throne:first_hour").equals("yes"), "the way does not lead on to the fight");
            Hooks.signal(p[0], "empty_throne:enter_sky", 1);
        }).thenWaitUntil(() -> {
            WkMob hanne = MobSystem.find(l, "empty_throne:ruler_hanne");
            t.assertTrue(hanne != null && MobSystem.find(l, "empty_throne:ruler_edmund") != null, "nobody sits in the hall");
            hit(p[0], hanne);
            t.assertTrue(hanne.state() == WkMob.State.KNEEL, "Hanne does not kneel but is " + hanne.state());
        }).thenExecute(() -> Hooks.signal(p[1], "empty_throne:enter_sky", 1)).thenIdle(50).thenExecute(() -> {
            need(t, MobSystem.find(l, "empty_throne:ruler_hanne").state() == WkMob.State.KNEEL, "a friend who comes in later wakes the one who was beaten");
            need(t, MobSystem.find(l, "empty_throne:ruler_edmund").state() != WkMob.State.SLEEP, "the other one fell asleep");
            ground(l, table, false);
            ground(l, front, true);
        }).thenWaitUntil(() -> grown(t, l, front)).thenExecute(() -> {
            for (ServerPlayer q : p) stand(q, l, front.north(30));
        }).thenIdle(40).thenExecute(() -> {
            for (ServerPlayer q : p) stand(q, l, front);
        }).thenIdle(100).thenExecute(() -> {
            need(t, MobSystem.find(l, lisle) == null && MobSystem.find(l, steward) != null, "in the front hall: the one who fights " + MobSystem.find(l, lisle) + ", the one who talks " + MobSystem.find(l, steward));
            Hooks.run(p[0], List.of("wake:" + lisle));
        }).thenIdle(40).thenExecute(() -> {
            WkMob m = MobSystem.find(l, lisle);
            need(t, m != null && m.state() != WkMob.State.SLEEP && MobSystem.find(l, steward) == null, "asked to open the doors: the one who fights " + m + ", the one who talks " + MobSystem.find(l, steward));
            for (ServerPlayer q : p) stand(q, l, front.north(60));   // they give up
        }).thenIdle(300).thenExecute(() -> {
            need(t, MobSystem.find(l, lisle) == null && MobSystem.find(l, steward) != null, "after a lost fight nobody is there to ask again");
            ground(l, front, false);
            before.forEach((f, v) -> Facts.set(s, "empty_throne:" + f, v.equals(Facts.UNKNOWN) ? null : v));
            for (ServerPlayer q : p) s.getPlayerList().remove(q);
            done(l);
        }).thenSucceed();
    }

    // --- after the four endings ---------------------------------------------------------------------------------------

    private static final String NS = "empty_throne:";

    /** Remembers all facts and quests. Running it puts them back. */
    @SuppressWarnings("unchecked")
    static Runnable story(MinecraftServer s) {
        Map<String, String> facts = new HashMap<>(Facts.all(s));
        Map<String, Object> story = new HashMap<>();
        for (String f : List.of("quests", "seen", "votes")) story.put(f, new LinkedHashMap<>((Map<String, Object>) save(s, f)));
        for (String f : List.of("pending", "had")) story.put(f, new java.util.LinkedHashSet<>((java.util.Set<String>) save(s, f)));
        return () -> {
            for (String f : List.copyOf(Facts.all(s).keySet())) if (!facts.containsKey(f)) Facts.set(s, f, null);
            facts.forEach((f, v) -> Facts.set(s, f, v));
            forget(s, null);
            for (String f : List.of("quests", "seen", "votes")) ((Map<String, Object>) save(s, f)).putAll((Map<String, Object>) story.get(f));
            for (String f : List.of("pending", "had")) ((java.util.Set<String>) save(s, f)).addAll((java.util.Set<String>) story.get(f));
        };
    }

    /** Nobody has done any quest yet, nor been paid for one. */
    static void forget(MinecraftServer s, ServerPlayer p) {
        for (String f : List.of("quests", "seen", "votes")) ((Map<?, ?>) save(s, f)).clear();
        for (String f : List.of("pending", "had")) ((java.util.Set<?>) save(s, f)).clear();
        if (p == null) return;
        dev.worldkeepers.core.Keeper.of(p).tag().remove("paid");
        dev.worldkeepers.core.Keeper.of(p).tag().remove("seats");
        p.getInventory().clearContent();
    }

    /** These quests are over. */
    @SuppressWarnings("unchecked")
    static void finished(MinecraftServer s, List<String> quests) throws ReflectiveOperationException {
        var fresh = Class.forName("dev.worldkeepers.story.Save$Quest").getDeclaredConstructor();
        fresh.setAccessible(true);
        for (String q : quests) {
            Object done = fresh.newInstance();
            var f = done.getClass().getDeclaredField("done");
            f.setAccessible(true);
            f.setBoolean(done, true);
            ((Map<String, Object>) save(s, "quests")).put(q, done);
        }
    }

    private static Object save(MinecraftServer s, String name) {
        try {
            Object save = method("dev.worldkeepers.story.Save", "of").invoke(null, s);
            return field(save.getClass(), name).get(save);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Without the scene, and without the blocks this ending exchanges: they would stay for the other tests of this world.
     * swapped() says which ones those are.
     */
    @SuppressWarnings("unchecked")
    private static void ending(MinecraftServer s, String how, Runnable sets) {
        try {
            Object plan = method("dev.worldkeepers.world.Plan", "of").invoke(null, s.overworld());
            var on = (java.util.Set<String>) field(plan.getClass(), "on").get(plan);
            int i = 0;
            for (JsonObject c : Content.objects(Content.file("empty_throne"), "changes")) {
                if (Content.str(Content.obj(c, "when"), NS + "ending", "").equals(how)) on.add("empty_throne#" + i);
                i++;
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        sets.run();
        Facts.set(s, NS + "scene", null);
    }

    private static java.util.Set<String> swapped(String how) {
        var out = new java.util.HashSet<String>();
        for (JsonObject c : Content.objects(Content.file("empty_throne"), "changes")) if (Content.str(Content.obj(c, "when"), NS + "ending", "").equals(how))
            for (JsonObject op : Content.objects(c, "ops")) if (Content.str(op, "site", "").equals(NS + "chair_hall")) out.addAll(Content.obj(op, "map").keySet());
        return out;
    }

    /** Somebody of this world has to stand somewhere, and nobody may have left for good. Takes every new quest. */
    static void talk(ServerPlayer p, String npc, java.util.Set<String> bad) {
        talk(p, npc, bad, new java.util.HashSet<>());
    }

    /** used: answers that were given before. The next talk with the same set takes another way. */
    static void talk(ServerPlayer p, String npc, java.util.Set<String> bad, java.util.Set<String> used) {
        try {
            if (Worldkeepers.level(p.server, npc.split(":")[0]) != null && WorldSystem.find(p.server, "npc:" + npc) == null && MobSystem.home(p.server, npc) == null) bad.add(npc + " stands nowhere");
            Method gone = dev.worldkeepers.story.Quests.class.getDeclaredMethod("gone", MinecraftServer.class, String.class);
            gone.setAccessible(true);
            if ((boolean) gone.invoke(null, p.server, npc)) bad.add(npc + " has left");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        JsonObject page = Talks.open(p, npc, -1);
        if (page == null) bad.add("nobody is called " + npc);
        while (page != null && !Content.objects(page, "ask").isEmpty()) {   // to its end, or the talk does not count
            List<JsonObject> ask = Content.objects(page, "ask");
            int best = ask.size() - 1;
            for (int i = best; i >= 0; i--) if (!used.contains(Content.str(ask.get(i), "text", ""))) best = i;
            for (int i = 0; i < ask.size(); i++) if (Content.str(ask.get(i), "icon", "").equals("!")) best = i;
            page = used.add(Content.str(ask.get(best), "text", "")) ? Talks.answer(p, best) : null;
        }
        Talks.close(p);
    }

    /** Whoever a step leads to has a word about it, in a talk of their own or in the step. */
    private static void speaks(ServerPlayer p, String npc, String quest, JsonObject step, String what, java.util.Set<String> bad) {
        String said = Content.str(Talks.open(p, npc, -1), "text", ""), words = String.join(" ", Content.strings(step, "words"));
        boolean own = Content.list(Content.get("npcs", npc), "talk").toString().contains("\"quest:" + quest + "\"");
        // Two quests can lead to the same person, one after the other.
        if (words.isEmpty() ? !own && !npc.endsWith(":hopestill") : !said.equals(words) && Content.all("quests").values().stream().flatMap(q -> Content.objects(q, "steps").stream()).noneMatch(x -> String.join(" ", Content.strings(x, "words")).equals(said))) bad.add(what + npc + " has no word for it, only: " + said);
    }

    /** Does what the step says, with what is there after this ending. Says why, if that is impossible. */
    private static void act(ServerPlayer p, ServerLevel l, String how, String quest, JsonObject step, java.util.Set<String> bad) {
        MinecraftServer s = l.getServer();
        var g = dev.worldkeepers.story.Quests.goal(step);
        String what = quest + ", \"" + Content.str(step, "text", "") + "\": ", pin = Content.str(step, "pin", "");
        BlockPos at = pin.isEmpty() ? null : WorldSystem.find(s, pin.contains(":") ? pin : NS + pin);
        if (pin.startsWith(NS) && at == null) bad.add(what + "the light leads nowhere, " + pin);
        switch (g.kind()) {
            case "talk" -> {
                speaks(p, g.id(), quest, step, what, bad);
                talk(p, g.id(), bad);
            }
            case "bring" -> {
                ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(g.id())), g.n());
                if (stack.isEmpty()) bad.add(what + "there is no " + g.id());
                p.getInventory().add(stack);
                speaks(p, g.extra(), quest, step, what, bad);
                talk(p, g.extra(), bad);
            }
            case "visit", "boss" -> {
                if (WorldSystem.find(s, g.kind().equals("boss") ? "boss:" + g.id() : g.id()) == null) bad.add(what + "there is no " + g.id());
                Hooks.signal(p, g.kind() + ":" + g.id());
            }
            default -> {
                if (g.id().startsWith(NS + "signed_") || g.id().startsWith(NS + "answered") || g.id().equals(NS + "both_at_once")) return;   // the other quests write the names, the rematch comes last
                if (g.id().equals(NS + "ending") || g.id().equals(NS + "laid")) {
                    boolean any = false;
                    for (BlockPos b : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 1, 2))) {
                        String hook = switch (block(l, b)) {
                            case "plain_chair" -> "chair";
                            case "page_stand" -> "page_stand";
                            default -> "";
                        };
                        if (hook.isEmpty() || swapped(how).contains(NS + block(l, b))) continue;
                        any = true;
                        BlockPos seat = b.immutable();
                        ending(s, "complete", () -> Hooks.USES.get(NS + hook).use(p, l, seat, ItemStack.EMPTY));
                    }
                    if (!any) bad.add(what + "nothing to click at " + pin);
                } else if (g.id().equals(NS + "sat")) {
                    BlockPos nora = WorldSystem.find(s, "npc:" + NS + "nora");
                    for (BlockPos b : BlockPos.betweenClosed(nora.offset(-70, -6, -70), nora.offset(70, 10, 70))) if (l.isLoaded(b) && block(l, b).equals("visitor_chair")) Hooks.USES.get(NS + "sit").use(p, l, b.immutable(), ItemStack.EMPTY);
                } else if (g.id().equals(NS + "painted")) {
                    if (swapped(how).contains(NS + "margin_paper")) bad.add(what + "there is a floor over the Margin");
                    int n = 0;
                    for (BlockPos b : BlockPos.betweenClosed(at.offset(-12, -2, -12), at.offset(12, 1, 12))) if (n < g.n() && block(l, b).equals("margin_paper")) {
                        n++;
                        var was = l.getBlockState(b);
                        Hooks.USES.get(NS + "paint").use(p, l, b.immutable(), ItemStack.EMPTY);
                        l.setBlock(b, was, 3);
                    }
                } else bad.add(what + "nothing does " + g.id() + " after the ending");
            }
        }
    }

    /** After each of the four endings every side quest can still be taken and finished, with what is there then. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100000, batch = "empty_throne_ends")
    @SuppressWarnings("unchecked")
    public void everyEndingLetsYouFinish(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        ServerLevel l = open(s, "empty_throne");
        BlockPos chair = point(s, "the_chair").north(2), nora = WorldSystem.find(s, "npc:" + NS + "nora"), sky = point(s, "sky_hall");
        List<String> stands = List.of("choice_door", "choice_pegs", "choice_page"), rulers = List.of(NS + "ruler_hanne", NS + "ruler_edmund");
        Runnable before = story(s);
        List<String> mine = Content.all("quests").keySet().stream().filter(q -> q.startsWith(NS)).toList();
        ServerPlayer[] p = new ServerPlayer[1];
        java.util.Set<String> bad = new java.util.TreeSet<>();
        Map<BlockPos, net.minecraft.world.level.block.state.BlockState> floor = new HashMap<>();
        long time = s.overworld().getDayTime();
        hall(l, chair, true);
        ground(l, nora, true);
        ground(l, sky, true);
        Runnable clean = () -> {
            s.getPlayerList().remove(p[0]);
            for (String r : rulers) MobSystem.remove(s, r);
            floor.forEach((at, was) -> l.setBlock(at, was, 3));
            before.run();
            s.overworld().setDayTime(time);
            ground(l, nora, false);
            ground(l, sky, false);
            done(l);
        };
        boolean[] over = new boolean[1];   // the steps after a failed one still run in the same tick
        java.util.function.BiConsumer<Boolean, Supplier<String>> must = (ok, what) -> {   // the tests after this one need the world as it was
            if (ok) return;
            over[0] = true;
            String why = what.get();
            clean.run();
            t.fail(why);
        };
        var run = new Steps(t.startSequence()).thenWaitUntil(() -> loaded(t, l, chair)).thenWaitUntil(() -> grown(t, l, nora)).thenWaitUntil(() -> grown(t, l, sky)).thenExecute(() -> {
            for (String f : stands) floor.put(point(s, f), l.getBlockState(point(s, f)));
            p[0] = Dummy.join(l, "Kit");
            p[0].addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 99999, 4));
            var keeper = dev.worldkeepers.core.Keeper.of(p[0]);
            for (String f : List.of("cord", "page")) keeper.flag(NS + f, true);
            keeper.tag().putInt("level", 30);
        });
        int n = 0;
        for (String how : List.of("before", "inherit", "release", "destroy", "complete")) {   // before: nobody has gone to the last fight yet
            String home = List.of("keep", "free", "share").get(n++ % 3);
            boolean early = how.equals("before");
            var said = new Supplier[1];
            int[] tries = new int[1], calls = new int[1];
            Runnable play = () -> {
                if (over[0]) return;
                for (int round = 0; round < 30; round++) {
                    String was = mine.stream().map(q -> Facts.questState.apply(p[0], q)).toList().toString();
                    for (String q : mine) {
                        String now = Facts.questState.apply(p[0], q), giver = Content.str(Content.get("quests", q), "giver", "");
                        if (now.equals("new") && !giver.isEmpty()) talk(p[0], giver, bad);
                        for (JsonObject step : Content.objects(Content.get("quests", q), "steps")) if (List.of(Facts.questState.apply(p[0], q).split("\\|")).contains("step:" + Content.str(step, "id", ""))) act(p[0], l, how, q, step, bad);
                    }
                    if (was.equals(mine.stream().map(q -> Facts.questState.apply(p[0], q)).toList().toString())) break;
                }
            };
            run = run.thenExecute(() -> {
                if (over[0]) return;
                forget(s, p[0]);
                for (String f : List.copyOf(Facts.all(s).keySet())) if (f.startsWith(NS)) Facts.set(s, f, null);
                for (String f : List.of("first_court", "second_court", "third_court")) Facts.set(s, NS + f, "yes");
                for (String f : List.of("court_sky=hanne", "court_night=ruth", "court_roads=abel", "gate=open", "draft=seen")) Facts.set(s, NS + f.split("=")[0], f.split("=")[1]);
                for (String r : List.of("hanne", "edmund", "ruth", "walter", "abel", "dinah")) Facts.set(s, NS + "boss_ruler_" + r, "beaten");
                for (String world : List.of("buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "museum", "workshop")) Facts.set(s, world + ":resolution", home);
                Facts.set(s, "worldkeepers:act", "5");
                try {
                    method("dev.worldkeepers.worlds.EmptyThrone", "things").invoke(null, l);
                    finished(s, mine.stream().filter(q -> Content.str(Content.get("quests", q), "cat", "main").equals("main")).toList());
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
                if (early) {
                    Facts.set(s, NS + "draft", null);
                    for (String duty : List.of("warmth", "rest", "passage")) Facts.set(s, NS + "held_" + duty, p[0].getStringUUID());
                } else ending(s, how, () -> Facts.set(s, NS + "ending", how));
                stand(p[0], l, nora.above());
                Hooks.run(p[0], List.of("give:" + NS + "page"));
                said[0] = told(p[0], "say");
            }).thenIdle(140).thenExecute(play).thenWaitUntil(() -> {   // the Page and the quests nobody gives come by themselves
                if (!early || over[0]) return;
                p[0].setShiftKeyDown(true);
                try {   // in a fight, and no long wait for the next call
                    Object cord = method("dev.worldkeepers.worlds.EmptyThrone", "cord").invoke(null, p[0]);
                    field(cord.getClass(), "fight").setInt(cord, 100);
                    field(cord.getClass(), "next").setInt(cord, 1);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
                for (String q : List.of("hour_off step:answer", "hold_this step:hold")) t.assertTrue(++calls[0] > 4000 || !Facts.questState.apply(p[0], NS + q.split(" ")[0]).contains(q.split(" ")[1]), "still answering calls");
            }).thenExecute(() -> p[0].setShiftKeyDown(false)).thenExecute(play).thenExecute(() -> {
                if (over[0]) return;
                must.accept(bad.isEmpty(), () -> "after " + how + ": " + String.join("; ", bad));
                must.accept(early || Facts.get(s, NS + "ending").equals(how.equals("release") ? "release" : "complete"), () -> "nine names after " + how + " lead to " + Facts.get(s, NS + "ending") + ", " + mine.stream().filter(q -> !Facts.questState.apply(p[0], q).equals("done")).map(q -> q + " " + Facts.questState.apply(p[0], q)).toList());
                if (how.equals("release")) {
                    must.accept(said[0].get().toString().contains("as a promise"), () -> "the chair says nothing to nine names: " + said[0].get());
                    must.accept(p[0].getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "page"))) == 0, () -> "the Page is still in the bag");
                }
                BlockPos bell = null;
                for (BlockPos b : BlockPos.betweenClosed(sky.offset(-60, -12, -60), sky.offset(60, 16, 60))) if (l.isLoaded(b) && block(l, b).equals("desk_bell")) bell = b.immutable();
                must.accept(bell != null, () -> "no visitors' bell in the Court of the Sky");
                must.accept(Hooks.USES.get(NS + "visitors_bell").use(p[0], l, bell, ItemStack.EMPTY), () -> "the bell does nothing");
            }).thenWaitUntil(() -> {
                for (String r : rulers) t.assertTrue(MobSystem.find(l, r) != null && !List.of(WkMob.State.SLEEP, WkMob.State.KNEEL).contains(MobSystem.find(l, r).state()), "after " + how + " the bell does not call " + r + ": " + MobSystem.find(l, r));
            }).thenWaitUntil(() -> {
                for (String r : rulers) if (MobSystem.find(l, r) instanceof WkMob m && m.state() != WkMob.State.KNEEL) hit(p[0], m);
                t.assertTrue(++tries[0] > 600 || Facts.questState.apply(p[0], NS + "both_at_once").equals("done"), "still fighting");
            }).thenExecute(() -> {
                if (over[0]) return;
                List<String> open = mine.stream().filter(q -> !Facts.questState.apply(p[0], q).equals("done") && !(early && Facts.questState.apply(p[0], q).equals("step:wait"))).map(q -> q + " " + Facts.questState.apply(p[0], q)).toList();
                must.accept(open.isEmpty(), () -> "after " + how + " nobody can finish " + open);
            });
        }
        run.thenExecute(() -> {
            if (!over[0]) clean.run();
        }).thenSucceed();
    }
}
