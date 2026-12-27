package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Family;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.dungeon.Finds;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.worlds.BoneOrchard;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** World 7, The Giant's Bones. */
public final class BoneOrchardTests implements FabricGameTest {
    private static final String NS = "bone_orchard", P = NS + ":";

    @GameTest(template = EMPTY_STRUCTURE)
    public void everybodyOfThePlanIsThere(GameTestHelper t) {
        int n = 0;
        for (Family f : CombatSystem.FAMILIES.values()) if (f instanceof Relic r && r.effect.startsWith(P)) {
            n++;
            t.assertTrue(r.power().getClass().getName().contains("BoneOrchardRelics"), r.effect + " does nothing");
        }
        t.assertTrue(n == 8, "8 special weapons, not " + n);
        for (String place : List.of("boar_farm", "skull", "compost_pit", "giants_hand")) for (String mob : Bosses.of(NS + "/" + place).mobs()) t.assertTrue(MobDef.ALL.containsKey(mob), "nobody plays " + mob);
        for (String who : List.of("marrow_grub", "root_boar", "bindweed", "skull_bees", "echo_heron", "mite", "pickbone", "wrong_bone", "ribwalker", "skullet", "snapjaw", "puffcap", "skull_choir", "bone_copy")) t.assertTrue(MobDef.ALL.containsKey(P + who), who + " is missing");
        for (String gone : List.of("bellwether", "unnamed", "little_finger", "mulch_walking", "hollow", "amber_folk")) t.assertTrue(!MobDef.ALL.containsKey(P + gone), gone + " is still there");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void enoughLiesInTheDungeons(GameTestHelper t) {
        for (String[] g : new String[][]{{"boar_farm", "giants_seed", "5"}, {"boar_farm", "worn_spade", "4"}, {"skull", "milk_tooth", "10"}, {"compost_pit", "grave_moss", "7"}, {"giants_coat", "giant_hook", "5"}}) {
            int n = Finds.goods(NS + "/" + g[0], g[0].equals("giants_coat"), false).getOrDefault(P + g[1], 0);
            t.assertTrue(n >= Integer.parseInt(g[2]), n + " " + g[1] + " in " + g[0]);
        }
        t.succeed();
    }

    /** A bridge of six, a wall when one crouches, the grower stays in the hand, and after a minute the ground is as before. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1400)
    public void theBoneGrowerIsNeverUsedUp(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Block bone = block("quickbone");
        BlockPos stand = new BlockPos(0, 3, 3);
        t.setBlock(stand.below(), Blocks.STONE);
        p.setPos(Vec3.atBottomCenterOf(t.absolutePos(stand)));
        p.setYRot(-90);
        ItemStack grower = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(P + "bone_grower")));
        t.assertTrue(!grower.isEmpty(), "no Bone Grower");
        Hooks.USES.get(P + "grow").use(p, t.getLevel(), null, grower);
        for (int x = 1; x <= 6; x++) for (int z = 2; z <= 4; z++) t.assertTrue(t.getBlockState(new BlockPos(x, 2, z)).is(bone), "no bridge at " + x + "," + z);
        t.assertTrue(grower.getCount() == 1, "the grower is used up");
        p.getCooldowns().removeCooldown(grower.getItem());
        p.setShiftKeyDown(true);
        p.setPose(net.minecraft.world.entity.Pose.CROUCHING);
        Hooks.USES.get(P + "grow").use(p, t.getLevel(), null, grower);
        for (int y = 3; y <= 5; y++) for (int z = 2; z <= 4; z++) t.assertTrue(t.getBlockState(new BlockPos(2, y, z)).is(bone), "no wall at " + y + "," + z);
        t.runAfterDelay(1230, () -> {
            for (BlockPos q : BlockPos.betweenClosed(1, 2, 2, 6, 5, 4)) t.assertTrue(t.getBlockState(q).isAir(), "a bone stays at " + q);
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theGapIsWiderThanABridge(GameTestHelper t) {
        BlockPos mid = new BlockPos(100, 80, 100);
        t.assertTrue(BoneOrchard.overGap(mid, new Vec3(100.5, 81, 128)) && !BoneOrchard.overGap(mid, new Vec3(100.5, 81, 118)) && !BoneOrchard.overGap(mid, new Vec3(100.5, 81, 138)), "the ring of the gap is wrong");
        t.succeed();
    }

    /** He runs along his lanes himself, and the attack ends. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void theBoneGiantRunsHisLanes(GameTestHelper t) {
        WkMob m = MobSystem.spawn(t.getLevel(), P + "bone_copy", t.absolutePos(new BlockPos(3, 2, 3)));
        t.assertTrue(m != null, "no giant");
        m.setNoGravity(true);
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.setPos(m.position().add(0, 0, 6));
        for (String hook : List.of("lanes", "all_lanes", "dash", "copies")) {
            Vec3 from = m.position();
            double far = 0;
            int tick = 0;
            while (tick < 400 && !Hooks.ATTACKS.get(P + hook).tick(m, p, new JsonObject(), tick)) {
                far = Math.max(far, m.position().distanceTo(from));
                tick++;
            }
            t.assertTrue(tick < 400, hook + " never ends");
            t.assertTrue(hook.equals("copies") || far > 15, hook + ": he moved only " + far);
        }
        t.getLevel().getEntitiesOfClass(WkMob.class, m.getBoundingBox().inflate(80), o -> o.contentId().equals(P + "bone_copy")).forEach(WkMob::discard);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void peaSoupHoldsOneInPlace(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        BoneOrchard.soup(p);
        t.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 0, "firm without soup");
        Keeper.of(p).sub(NS).putInt("soup", -1);
        BoneOrchard.soup(p);
        t.assertTrue(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1, "not firm after the soup");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + name));
    }
}
