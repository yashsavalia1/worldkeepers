package dev.worldkeepers.test;

import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Family;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.dungeon.Finds;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.worlds.LastMigration;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** World 5, The Walking Town. */
public final class LastMigrationTests implements FabricGameTest {
    private static final String NS = "last_migration", P = NS + ":";

    @GameTest(template = EMPTY_STRUCTURE)
    public void theTownKeepsItsPlacesWhereverItStands(GameTestHelper t) {
        BlockPos c = new BlockPos(500, 70, -300);
        for (Rotation r : Rotation.values()) {
            Vec3 deck = new Vec3(62, 68, 20), w = LastMigration.world(c, r, deck);
            t.assertTrue(LastMigration.local(c, r, w).distanceTo(deck) < 1e-6, "there and back with " + r);
            t.assertTrue(BlockPos.containing(w).equals(c.offset(new BlockPos(62 - 88, 66, 20 - 38).rotate(r))), "same block as the building with " + r);
        }
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everybodyOfThePlanIsThere(GameTestHelper t) {
        int n = 0;
        for (Family f : CombatSystem.FAMILIES.values()) if (f instanceof Relic r && r.effect.startsWith(P)) {
            n++;
            t.assertTrue(r.power().getClass().getName().contains("LastMigrationRelics"), r.effect + " does nothing");
        }
        t.assertTrue(n == 7, "7 extra weapons, not " + n);
        for (String place : List.of("sheepfold", "quarry", "heel_lake", "bide")) for (String mob : Bosses.of(NS + "/" + place).mobs()) t.assertTrue(MobDef.ALL.containsKey(mob), "nobody plays " + mob);
        for (String who : List.of("walker", "walking_town", "walking_house", "quarry_lift", "red_trunk", "trunk_crab", "hurrybeast", "burr", "heeler", "treadworm", "empty_boots", "strap_cutter", "gleaner", "bellwether")) t.assertTrue(MobDef.ALL.containsKey(P + who), "no " + who);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theTentGoesBackIntoItsPegs(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) t.setBlock(x, 1, z, Blocks.STONE);
        p.setPos(Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 4))));
        p.setYRot(-90);
        Item pegs = item("camp_pegs");
        ItemStack stack = new ItemStack(pegs);
        p.getInventory().clearContent();
        p.getInventory().setItem(0, stack);
        Hooks.USES.get("last_migration:pitch").use(p, t.getLevel(), null, stack);
        t.assertTrue(p.getInventory().countItem(pegs) == 0, "the pegs are in the ground");
        t.assertTrue(t.getBlockState(new BlockPos(6, 2, 4)).is(((BlockItem) item("tent_pole")).getBlock()), "a pole at the back");
        Hooks.USES.get("last_migration:unpitch").use(p, t.getLevel(), t.absolutePos(new BlockPos(6, 2, 4)), ItemStack.EMPTY);
        t.assertTrue(p.getInventory().countItem(pegs) == 1, "and back");
        for (BlockPos q : BlockPos.betweenClosed(0, 2, 0, 7, 6, 7)) t.assertTrue(t.getBlockState(q).isAir(), "nothing stays behind");
        // Two tents that touch would come down together, so there is always a gap.
        t.setBlock(2, 2, 4, ((BlockItem) item("tent_cloth")).getBlock());
        Hooks.USES.get("last_migration:pitch").use(p, t.getLevel(), null, new ItemStack(pegs));
        p.getCooldowns().removeCooldown(pegs);
        Hooks.USES.get("last_migration:pitch").use(p, t.getLevel(), null, new ItemStack(pegs));
        t.assertTrue(!t.getBlockState(new BlockPos(6, 2, 4)).is(((BlockItem) item("tent_pole")).getBlock()), "a tent wall to wall with another");
        t.setBlock(2, 2, 4, Blocks.AIR);
        t.getLevel().getServer().getPlayerList().remove(p);
        t.succeed();
    }

    /** The three stops, the marks of the lift and of the round, and nine wheels, four shears and six springs for every player. The town that walks is played in the real game (QaRoad), a test server has no worlds of ours. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void enoughLiesInTheDungeons(GameTestHelper t) {
        for (String[] g : new String[][]{{"sheepfold", "shepherd_shears", "4"}, {"sheepfold", "sheep_bell", "3"}, {"quarry", "old_wheel", "9"}, {"heel_lake", "bed_spring", "6"}, {"lost_property", "old_coat", "5"}}) {
            int n = Finds.goods(NS + "/" + g[0], g[0].equals("lost_property"), true).getOrDefault(P + g[1], 0);
            t.assertTrue(n >= Integer.parseInt(g[2]), n + " " + g[1] + " in " + g[0]);
        }
        t.succeed();
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }
}
