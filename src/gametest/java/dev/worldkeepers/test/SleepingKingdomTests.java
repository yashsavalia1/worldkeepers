package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** One visit in the real Dream Kingdom: the lantern, the people on both sides, the levers of the mill, and every boss trick. */
public final class SleepingKingdomTests implements FabricGameTest {
    private static final String NS = "sleeping_kingdom";
    private static final int M = 8192;

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    /** Whoever joins stands in the first world, wherever it was meant to be. */
    private static void go(ServerPlayer p, BlockPos at) {
        p.teleportTo(Worldkeepers.level(p.server, NS), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.serverLevel().getChunkSource().move(p);
    }

    /** Here and on the other side, at once: the test server runs far quicker than the land is made. */
    private static void load(ServerLevel level, BlockPos mid, int r, boolean on) {
        for (int side = 0; side <= M; side += M) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            int cx = (mid.getX() + side >> 4) + x, cz = (mid.getZ() >> 4) + z;
            level.setChunkForced(cx, cz, on);
            if (on) level.getChunk(cx, cz);
        }
    }

    private static boolean dreams(ServerPlayer p) {
        return p.getX() > M / 2.;
    }

    /** Nobody lets the pauses of a scripted player run out, so they end here. */
    private static void click(ServerPlayer p) {
        p.getCooldowns().removeCooldown(StorySystem.stack(NS + ":dream_lantern").getItem());
        tap(p);
    }

    private static void tap(ServerPlayer p) {
        ItemStack s = StorySystem.stack(NS + ":dream_lantern");
        Hooks.USES.get(NS + ":lantern").use(p, p.serverLevel(), null, s);
    }

    private static List<WkMob> all(ServerLevel level, BlockPos at, String id, double r) {
        return level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(r), m -> m.isAlive() && m.contentId().equals(NS + ":" + id));
    }

    /** The attack with this hook out of the boss's first phase. */
    private static JsonObject attack(String boss, String hook) {
        for (JsonObject phase : Content.objects(Content.get("mobs", NS + ":" + boss), "phases")) for (JsonObject a : Content.objects(phase, "attacks")) if (Content.str(a, "hook", "").endsWith(hook)) return a;
        throw new IllegalStateException(boss + " has no " + hook);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 12000, batch = "sk_world")
    public void visit(GameTestHelper t) {
        ServerLevel level = EmptyThroneTests.open(t.getLevel().getServer(), NS);
        ServerPlayer p = dev.worldkeepers.mob.Dummy.join(level, "Dreamer");
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(true);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 99999, 4));
        BlockPos spawn = WorldSystem.site(level.getServer(), NS + ":lull").center().offset(0, 5, 0), castle = WorldSystem.site(level.getServer(), NS + ":kings_house").center();
        load(level, spawn, 6, true);
        go(p, spawn);
        List<String> heard = new ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p) heard.add(id);
        });
        Vec3[] was = new Vec3[1];
        Spread.Spot[] mill = new Spread.Spot[1];
        GameTestSequence s = t.startSequence().thenWaitUntil(() -> t.assertTrue(level.isPositionEntityTicking(spawn), "still loading the town")).thenIdle(110);
        // --- the lantern ---
        s.thenExecute(() -> {
            was[0] = p.position();
            click(p);
            t.assertTrue(p.position().distanceTo(was[0].add(M, 0, 0)) < 1.1, "not on the same spot: " + was[0] + " and " + p.position());
            t.assertTrue(heard.contains("used:" + NS + ":dream_lantern"), "nobody hears of the click");
            tap(p);
            t.assertTrue(dreams(p), "no pause between two clicks");
        }).thenIdle(20).thenExecute(() -> {
            click(p);
            t.assertTrue(p.position().distanceTo(was[0]) < 1.6, "not back where I was: " + was[0] + " and " + p.position());
        }).thenIdle(20).thenExecute(() -> {
            BlockPos there = p.blockPosition().offset(M, 0, 0);
            for (BlockPos q : BlockPos.betweenClosed(there.offset(-1, 0, -1), there.offset(1, 4, 1))) level.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
            click(p);
            t.assertTrue(!dreams(p), "it went through a wall");
            for (BlockPos q : BlockPos.betweenClosed(there.offset(-1, 0, -1), there.offset(1, 4, 1))) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            // --- the people ---
            for (String who : List.of("mabel", "barnaby", "tibby", "augusta", "percy")) t.assertTrue(MobSystem.home(level.getServer(), NS + ":" + who) != null, who + " stands nowhere");
            for (String who : List.of("mabel", "barnaby", "tibby")) t.assertTrue(!all(level, MobSystem.home(level.getServer(), NS + ":" + who).pos(), who, 12).isEmpty(), who + " is not there awake");
        }).thenIdle(20).thenExecute(() -> click(p)).thenIdle(60).thenExecute(() -> {
            for (String who : List.of("mabel", "barnaby", "tibby")) t.assertTrue(!all(level, MobSystem.home(level.getServer(), NS + ":" + who).pos().offset(M, 0, 0), who, 12).isEmpty(), who + " is not there in the dream");
            // --- the levers of the mill ---
            mill[0] = Spread.nearest(level, NS + "/mill", spawn, o -> true);
            t.assertTrue(mill[0] != null && mill[0].gate() != null, "no mill, or no gate in it");
            click(p);
            load(level, spawn, 6, false);
            load(level, mill[0].at(), 7, true);
            go(p, mill[0].at().above(2));
        }).thenWaitUntil(() -> t.assertTrue(level.isPositionEntityTicking(mill[0].at()) && level.isLoaded(mill[0].gate()), "still loading the mill")).thenIdle(20).thenExecute(() -> {
            BlockPos gate = mill[0].gate();
            t.assertTrue(level.getBlockState(gate).is(block("mill_sluice")) && level.getBlockState(gate.offset(M, 0, 0)).is(block("mill_sluice")), "no sluice before the pool: " + level.getBlockState(gate));
            List<BlockPos> levers = Dungeons.marks(level, mill[0].at(), "own:lever").stream().filter(q -> q.getX() < M / 2).toList();
            t.assertValueEqual(levers.size(), 3, "levers");
            t.assertValueEqual((int) levers.stream().map(BlockPos::getY).distinct().count(), 3, "floors with a lever");
            t.assertValueEqual((int) mill[0].marks().stream().filter(m -> m.key().equals("search")).count(), 8, "looms");
            for (BlockPos q : levers) {
                t.assertTrue(level.getBlockState(gate).is(block("mill_sluice")), "open too early");
                Hooks.USES.get(NS + ":mill_lever").use(p, level, q, ItemStack.EMPTY);
                t.assertTrue(level.getBlockState(q).is(block("mill_lever_down")) && level.getBlockState(q.offset(M, 0, 0)).is(block("mill_lever_down")), "the lever is not down on both sides");
            }
            t.assertTrue(level.getBlockState(gate).isAir() && level.getBlockState(gate.offset(M, 0, 0)).isAir(), "three levers and the pool stays shut");
            for (String place : List.of("belfry", "shut_gate", "pine", "maze", "lavender_fields")) t.assertTrue(Spread.nearest(level, NS + "/" + place, spawn, o -> true) != null, "nowhere: " + place);
            load(level, mill[0].at(), 7, false);
            load(level, castle, 5, true);
            go(p, WorldSystem.find(level.getServer(), NS + ":hall"));
        });
        split(t, s, level, p, "osbert", "big_yawn", "king_asleep", 100);
        split(t, s, level, p, "long_queue", "link", "crowd_apart", 160);
        // --- the pike comes after me ---
        WkMob[] pike = new WkMob[1];
        s.thenExecute(() -> {
            pike[0] = MobSystem.spawn(level, NS + ":commodores_pike", p.blockPosition().offset(0, 1, 6));
            pike[0].begin(p);
        }).thenIdle(20).thenExecute(() -> click(p)).thenIdle(60).thenExecute(() -> {
            t.assertTrue(dreams(p) && pike[0].getX() > M / 2., "the pike stays behind at " + pike[0].position());
            pike[0].discard();
            load(level, castle, 5, false);
            p.server.getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** A boss who is somebody else in the dream: nothing hurts it awake, it can be hurt there, and then everybody wakes up. */
    private static void split(GameTestHelper t, GameTestSequence s, ServerLevel level, ServerPlayer p, String id, String hook, String twin, int ticks) {
        WkMob[] b = new WkMob[1];
        float[] life = new float[1];
        s.thenWaitUntil(() -> t.assertTrue(level.isPositionEntityTicking(p.blockPosition()) && !dreams(p), "still loading for " + id)).thenIdle(30).thenExecute(() -> {
            b[0] = MobSystem.spawn(level, NS + ":" + id, p.blockPosition().offset(0, 0, 5));
            b[0].begin(p);
        }).thenIdle(100).thenExecute(() -> b[0].perform(attack(id, hook), p)).thenWaitUntil(() -> t.assertTrue(!all(level, b[0].blockPosition().offset(M, 0, 0), twin, 6).isEmpty(), id + " does not appear in the dream")).thenExecute(() -> {
            life[0] = b[0].getHealth();
            b[0].invulnerableTime = 0;
            b[0].hurt(p.damageSources().playerAttack(p), 50);
            t.assertTrue(b[0].getHealth() == life[0], id + " can be hurt awake");
            click(p);
            t.assertTrue(dreams(p), "the lantern does nothing in the fight with " + id);
        }).thenIdle(5).thenExecute(() -> {
            WkMob d = all(level, p.blockPosition(), twin, 30).getFirst();
            d.invulnerableTime = 0;
            t.assertTrue(d.hurt(p.damageSources().playerAttack(p), 50), "the blow at " + twin + " does nothing");
            t.assertTrue(b[0].getHealth() < life[0], "a blow at " + twin + " does not reach " + id);
            Worldkeepers.LOG.info("GAME TESTS {} lost {} of {}", id, life[0] - b[0].getHealth(), b[0].getMaxHealth());
        }).thenIdle(ticks + 75).thenExecute(() -> {
            t.assertTrue(all(level, p.blockPosition(), twin, 60).isEmpty() && all(level, p.blockPosition().offset(M, 0, 0), twin, 60).isEmpty(), twin + " is still there");
            t.assertTrue(!dreams(p), "nobody woke me up after " + id);
            b[0].discard();
        });
    }
}
