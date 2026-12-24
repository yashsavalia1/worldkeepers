package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.Helper;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.dungeon.Finds;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.Check;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.worlds.SeventhExpeditionExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** World 9, The Battlefield. */
public final class SeventhExpeditionTests implements FabricGameTest {
    private static final String NS = "seventh_expedition", P = NS + ":", BATCH = "battlefield";

    private static List<String> marks(String build) {
        for (JsonObject b : Content.objects(Content.file(NS), "builds")) if (Content.str(b, "id", "").equals(P + build)) return Content.objects(b, "marks").stream().map(m -> Content.str(m, "k", "")).toList();
        return List.of();
    }

    private static long count(String build, String mark) {
        return marks(build).stream().filter(mark::equals).count();
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + id));
    }

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(P + id)));
    }

    /** What the plan names stands where it belongs, every click answers, and there is enough for one player. */
    @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
    public void thePlanStandsThere(GameTestHelper t) {
        List<String> wrong = new ArrayList<>();
        for (String section : List.of("blocks", "items")) for (JsonObject o : Content.objects(Content.file(NS), section)) {
            String use = Content.str(o, "use", "");
            if (!use.isEmpty() && !Hooks.USES.containsKey(use)) wrong.add(Content.str(o, "id", "") + " wants " + use);
        }
        Stream.of("spawn", "enchanting", "anvil", "waystation:big", "npc:worldkeepers:lucky_lex", "portal_back", "own:burner", "point:" + P + "trial_circle", "npc:" + P + "tib", "npc:" + P + "bess", "npc:" + P + "olga", "npc:" + P + "pike", "npc:" + P + "sandy")
                .filter(m -> count("camp", m) != 1).forEach(m -> wrong.add(m + " in the camp " + marks("camp")));
        for (String b : List.of("army_camps", "army_camps_far")) if (count(b, "chest") != 6 || count(b, "search") != 6) wrong.add(b + " has " + count(b, "chest") + " chests and " + count(b, "search") + " heaps");
        if (count("no_mans_land", "search") != 8 || count("no_mans_land", "extra:" + P + "seventh_chair") != 1) wrong.add("the wrecks: " + marks("no_mans_land"));
        if (count("no_mans_land_far", "search") != 4) wrong.add("the small field: " + marks("no_mans_land_far"));
        if (count("machine_hall", "altar") != 1 || count("machine_hall", "boss:" + P + "regulator") != 1) wrong.add("the altar and the machine");
        IntStream.range(0, 9).filter(i -> count("machine_hall", "own:pipe_" + i) != 1 || count("machine_hall", "own:wheel_" + i) != 1).forEach(i -> wrong.add("pipe " + i));
        for (String place : List.of("training_fort", "crane_yard", "rope_fort", "machine_hall")) for (String mob : Bosses.of(NS + "/" + place).mobs()) if (!MobDef.ALL.containsKey(mob)) wrong.add("nobody plays " + mob);
        for (String who : List.of("soldier_1", "soldier_6", "deserter", "straw_recruit", "empty_coat", "tryhound", "scarecut", "pikehedge", "backchat", "rivetjack", "linewalker", "swatch_sheep", "pressure_moth", "crane_load")) if (!MobDef.ALL.containsKey(P + who)) wrong.add("no " + who);
        for (String[] g : new String[][]{{"no_mans_land", "broken_weapon", "16"}, {"army_camps", "dented_armor", "12"}, {"army_camps", "proofsteel", "12"}, {"training_fort", "cannon_parts", "12"}, {"training_fort", "army_coat", "3"}, {"crane_yard", "crane_chain", "14"}, {"rope_fort", "signal_flare", "3"}}) {
            int n = Finds.goods(NS + "/" + g[0], g[1].matches("broken_weapon|dented_armor"), false).getOrDefault(P + g[1], 0);
            if (n < Integer.parseInt(g[2])) wrong.add(n + " " + g[1] + " in " + g[0]);
        }
        t.assertTrue(wrong.isEmpty(), wrong.toString());
        t.succeed();
    }

    /** A ball hurts in the open. In a trench it flies over, under a banner it bounces off, and that ends after 20 seconds with 20 of rest. */
    @GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 200)
    public void trenchAndBannerStopTheCannons(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        ServerLevel l = p.serverLevel();
        p.getAbilities().instabuild = p.getAbilities().invulnerable = false;
        BlockPos at = t.absolutePos(new BlockPos(4, 3, 4));
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, -3, -3), at.offset(3, -1, 3))) l.setBlock(q, Blocks.DIRT.defaultBlockState(), 2);
        // Nothing hurts a player in the first three seconds.
        t.runAfterDelay(70, () -> {
            p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
            p.setHealth(p.getMaxHealth());
            SeventhExpeditionExtra.land(l, p.position());
            t.assertTrue(p.getHealth() < p.getMaxHealth(), "in the open it hurts");

            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
            for (int x = -1; x <= 1; x++) for (int y = -2; y < 0; y++) l.setBlock(at.offset(x, y, 0), Blocks.AIR.defaultBlockState(), 2);
            p.teleportTo(at.getX() + .5, at.getY() - 2, at.getZ() + .5);
            SeventhExpeditionExtra.land(l, Vec3.atBottomCenterOf(at));
            t.assertTrue(p.getHealth() == p.getMaxHealth(), "a trench is safe");

            p.teleportTo(at.getX() + 2.5, at.getY(), at.getZ() + 2.5);
            ItemStack banner = item("shield_banner");
            Hooks.USES.get(P + "shield_banner").use(p, l, null, banner);
            t.assertTrue(SeventhExpeditionExtra.covered(p) && p.getCooldowns().isOnCooldown(banner.getItem()), "the banner is up");
            SeventhExpeditionExtra.land(l, p.position());
            t.assertTrue(p.getHealth() == p.getMaxHealth() && !p.hurt(l.damageSources().arrow(new net.minecraft.world.entity.projectile.Arrow(l, 0, 0, 0, new ItemStack(net.minecraft.world.item.Items.ARROW), null), null), 5), "balls and arrows bounce off");
            t.assertTrue(p.hurt(l.damageSources().generic(), 1), "a fist does not");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
    public void theHornCallsDogs(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        for (int n : new int[]{2, 3}) {
            Keeper.of(p).flag(P + "three_dogs", n == 3);
            List<Helper> dogs = SeventhExpeditionExtra.dogs(p);
            t.assertTrue(dogs.size() == n && dogs.stream().allMatch(d -> d.isAlive() && d.life == SeventhExpeditionExtra.DOGS && d.getOwner() == p), n + " dogs, not " + dogs.size());
            dogs.forEach(Helper::discard);
        }
        CombatTests.leave(p);
        t.succeed();
    }

    /** One brake alone does nothing, the second within eight seconds jams both arms. */
    @GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 300)
    public void bothBrakesJamTheCrane(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        ServerLevel l = p.serverLevel();
        BlockPos a = t.absolutePos(new BlockPos(0, 2, 0)), b = t.absolutePos(new BlockPos(7, 2, 7));
        for (BlockPos q : List.of(a, b)) l.setBlock(q, block("brake").defaultBlockState(), 3);
        WkMob crane = MobSystem.spawn(l, P + "argument", t.absolutePos(new BlockPos(4, 2, 4)));
        t.assertTrue(crane != null, "the crane is there");
        crane.begin(p);
        crane.setTarget(p);
        Hooks.USES.get(P + "brake").use(p, l, a, ItemStack.EMPTY);
        Hooks.USES.get(P + "brake").use(p, l, a, ItemStack.EMPTY);
        t.assertTrue(crane.state() != WkMob.State.STUN, "one is not enough");
        Hooks.USES.get(P + "brake").use(p, l, b, ItemStack.EMPTY);
        t.succeedWhen(() -> {
            t.assertTrue(crane.state() == WkMob.State.STUN, "both jam it, it is " + crane.state());
            crane.discard();
            for (BlockPos q : List.of(a, b)) l.removeBlock(q, false);
            CombatTests.leave(p);
        });
    }

    /** The load waits on both sides, is over the wall in between, and never jumps. */
    @GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
    public void theLoadsGoOverTheWall(GameTestHelper t) {
        Vec3 a = new Vec3(0, 1, 10), b = new Vec3(0, 1, 34), was = SeventhExpeditionExtra.load(a, b, 0);
        t.assertTrue(was.equals(a) && SeventhExpeditionExtra.load(a, b, SeventhExpeditionExtra.HALF).distanceTo(b) < .01, "it begins at one side and waits at the other");
        for (int i = 1; i <= 2 * SeventhExpeditionExtra.HALF; i++) {
            Vec3 now = SeventhExpeditionExtra.load(a, b, i);
            t.assertTrue(now.distanceTo(was) < .5, "a jump at " + i);
            t.assertTrue(Math.abs(now.z - 22) > 2.6 || now.y > 11, "through the wall at " + i + ": " + now);
            was = now;
        }
        t.succeed();
    }

    private static void force(ServerLevel l, BlockPos at, boolean on) {
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) l.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, on);
    }

    private static BlockPos mark(Spread.Spot s, String key) {
        return s.marks().stream().filter(m -> m.key().equals(key)).findFirst().orElseThrow().at();
    }

    /** A real Crane Yard: the keg opens it from the painted gate outside, and a load carries over its high wall and sets down unhurt. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "crane_yard", timeoutTicks = 3000)
    public void theKegOpensAndTheLoadCarries(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(6000, 90, 3000));
        force(l, at, true);
        Spread.Spot s = Spread.test(l, P.replace(':', '/') + "crane_yard", 5, at);
        ServerPlayer p = Dummy.join(l, "crane");
        ItemStack keg = item("powder_keg");
        p.getInventory().add(keg);
        Vec3 before = s.door().getCenter().add(new Vec3(s.out().step()).scale(-20)), a = Vec3.atBottomCenterOf(mark(s, "own:load_a_0")), b = Vec3.atBottomCenterOf(mark(s, "own:load_b_0"));
        p.setNoGravity(true);
        p.teleportTo(before.x, before.y, before.z);
        t.assertTrue(Dungeons.closed(l, s), "it is closed first");
        Hooks.USES.get(P + "keg").use(p, l, null, keg);
        t.runAfterDelay(70, () -> {
            t.assertTrue(!Dungeons.closed(l, s), "the gate stays closed, there stands " + l.getBlockState(s.door()));
            p.setNoGravity(false);
            t.onEachTick(() -> SeventhExpeditionExtra.loads(l));
            ride(t, l, p, s, a, b, 0, new double[]{0, 0});
        });
    }

    /** seen: whether they rode, and how high. */
    private static void ride(GameTestHelper t, ServerLevel l, ServerPlayer p, Spread.Spot s, Vec3 a, Vec3 b, int n, double[] seen) {
        long time = Math.floorMod(l.getGameTime(), 2L * SeventhExpeditionExtra.HALF);
        // The guards of the room would pull them off.
        l.getEntitiesOfClass(WkMob.class, AABB.of(s.box())).stream().filter(m -> !m.getTags().contains("se_load")).forEach(WkMob::discard);
        if (p.getVehicle() != null && p.getVehicle().getTags().contains("se_load")) {
            seen[0] = 1;
            seen[1] = Math.max(seen[1], p.getY() - a.y);
            t.assertTrue(p.position().distanceTo(p.getVehicle().position()) < 2, "the player is not on it: " + p.position() + " and " + p.getVehicle().position());
        } else if (seen[0] == 0) p.teleportTo(a.x + (time < 50 ? 0 : 5), a.y + .4, a.z);
        else {
            t.assertTrue(seen[1] > 10, "it only went up " + seen[1] + ", now at " + p.position());
            t.assertTrue(p.position().distanceTo(b) < 5 && p.getY() - b.y < .6 && l.noCollision(p), "set down at " + p.position() + ", the other side is " + b);
            t.runAfterDelay(30, () -> {
                t.assertTrue(p.isAlive() && p.getY() > b.y - .6 && p.position().distanceTo(b) < 5 && p.getVehicle() == null, "after it at " + p.position() + ", other side " + b);
                l.getEntitiesOfClass(WkMob.class, AABB.of(s.box())).forEach(WkMob::discard);
                force(l, s.at(), false);
                CombatTests.leave(p);
                t.succeed();
            });
            return;
        }
        t.assertTrue(n < 1100, "nobody rides: " + p.position() + ", loads " + l.getEntitiesOfClass(WkMob.class, AABB.of(s.box())).stream().filter(m -> m.getTags().contains("se_load")).map(m -> m.position() + " " + m.isAlive()).toList() + ", ticking " + l.isPositionEntityTicking(BlockPos.containing(a)));
        t.runAfterDelay(1, () -> ride(t, l, p, s, a, b, n + 1, seen));
    }

    /** From the red ring on there are at least 1.5 seconds. Whoever stays loses at most half. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "cannonball", timeoutTicks = 300)
    public void aBallLeavesHalf(GameTestHelper t) {
        t.assertTrue(SeventhExpeditionExtra.WARNS >= 30 && SeventhExpeditionExtra.WARNS <= SeventhExpeditionExtra.FLIES, "the ring shows too short");
        ServerPlayer p = CombatTests.player(t);
        p.getAbilities().instabuild = p.getAbilities().invulnerable = false;
        t.runAfterDelay(70, () -> {
            // The arena has a roof, balls come down on it.
            BlockPos at = p.serverLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, t.absolutePos(new BlockPos(4, 1, 4)));
            p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
            p.setHealth(p.getMaxHealth());
            SeventhExpeditionExtra.fire(p.serverLevel(), at.above(20), p.position());
            t.runAfterDelay(SeventhExpeditionExtra.FLIES - 3, () -> t.assertTrue(p.getHealth() == p.getMaxHealth(), "hurt before it lands"));
            t.runAfterDelay(SeventhExpeditionExtra.FLIES + 4, () -> {
                t.assertTrue(p.getHealth() < p.getMaxHealth() && p.getHealth() >= p.getMaxHealth() * .5f - .01f, "left with " + p.getHealth() + " of " + p.getMaxHealth() + " at " + p.position());
                CombatTests.leave(p);
                t.succeed();
            });
        });
    }

    /** The water wheels of the camp turn the Mixer fast enough to mix. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "camp_mixer", timeoutTicks = 600)
    public void theMixerTurns(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(-6000, 90, 3000));
        force(l, at, true);
        var box = Check.stand(l, P + "camp", at);
        List<BlockPos> all = BlockPos.betweenClosedStream(box).filter(q -> BuiltInRegistries.BLOCK.getKey(l.getBlockState(q).getBlock()).toString().matches("create:(mechanical_mixer|water_wheel)")).map(BlockPos::immutable).toList();
        t.assertTrue(all.size() == 4, "three wheels and a Mixer, not " + all.size());
        t.runAfterDelay(300, () -> {
            String says = all.stream().map(q -> l.getBlockState(q).getBlock() + " " + (l.getBlockEntity(q) instanceof KineticBlockEntity k ? k.getSpeed() : "nothing")).toList().toString();
            t.assertTrue(all.stream().allMatch(q -> l.getBlockEntity(q) instanceof KineticBlockEntity k && Math.abs(k.getSpeed()) >= (k instanceof MechanicalMixerBlockEntity ? 30 : 1)), says);
            dev.worldkeepers.Worldkeepers.LOG.info("GAME TESTS mixer {}", says);
            force(l, at, false);
            t.succeed();
        });
    }
}
