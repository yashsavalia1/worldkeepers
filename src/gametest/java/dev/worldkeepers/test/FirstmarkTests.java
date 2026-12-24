package dev.worldkeepers.test;

import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** World 1: the levers, the lamps and the first gifts. */
public final class FirstmarkTests implements FabricGameTest {
    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("firstmark:" + id));
    }

    private static ServerPlayer somebody(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        BlockPos at = t.absolutePos(new BlockPos(1, 2, 1));
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        return p;
    }

    private static void use(GameTestHelper t, ServerPlayer p, String hook, BlockPos at) {
        t.assertTrue(Hooks.USES.get("firstmark:" + hook).use(p, p.serverLevel(), t.absolutePos(at), ItemStack.EMPTY), hook + " does nothing");
    }

    /** A lever opens its own gate and nobody else's, and the lever on the other side goes down with it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "fm_lever")
    public void lever(GameTestHelper t) {
        BlockPos lever = new BlockPos(2, 60, 2), other = new BlockPos(2, 60, 8), gate = new BlockPos(3, 60, 5), far = new BlockPos(2, 60, 24), farLever = new BlockPos(2, 60, 20);
        t.setBlock(lever, block("gate_lever"));
        t.setBlock(other, block("gate_lever"));
        t.setBlock(farLever, block("gate_lever"));
        for (int y = 0; y < 3; y++) {
            t.setBlock(gate.above(y), block("fort_gate"));
            t.setBlock(far.above(y), block("fort_gate"));
        }
        ServerPlayer p = somebody(t);
        use(t, p, "gate_lever", lever);
        for (int y = 0; y < 3; y++) {
            t.assertTrue(t.getBlockState(gate.above(y)).isAir(), "the gate is still closed");
            t.assertBlockPresent(block("fort_gate"), far.above(y));
        }
        t.assertBlockPresent(block("gate_lever_down"), lever);
        t.assertBlockPresent(block("gate_lever_down"), other);
        t.assertBlockPresent(block("gate_lever"), farLever);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** A lamp drives away the roots around it, those further away stay. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "fm_lamp")
    public void lamp(GameTestHelper t) {
        BlockPos lamp = new BlockPos(2, 80, 2), near = new BlockPos(6, 80, 4), wall = new BlockPos(2, 81, 6), far = new BlockPos(2, 80, 14);
        t.setBlock(lamp, block("cellar_lamp_off"));
        t.setBlock(near, block("grasping_root"));
        t.setBlock(wall, block("root_wall"));
        t.setBlock(far, block("grasping_root"));
        ServerPlayer p = somebody(t);
        use(t, p, "cellar_lamp", lamp);
        t.assertBlockPresent(block("cellar_lamp"), lamp);
        t.assertTrue(t.getBlockState(near).isAir() && t.getBlockState(wall).isAir(), "the roots do not mind the light");
        t.assertBlockPresent(block("grasping_root"), far);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** Marta's armor, the weapon of the class and the backpack come once. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "fm_gifts")
    public void gifts(GameTestHelper t) {
        dev.worldkeepers.story.Play.nothingFinished(t.getLevel().getServer());
        ServerPlayer p = somebody(t);
        for (int i = 0; i < 2; i++) {
            Hooks.signal(p, "firstmark:coat");
            Keeper.of(p).tag().putString("class", "archer");
            Hooks.signal(p, "class:archer");
            Hooks.signal(p, "firstmark:pack");
        }
        for (EquipmentSlot s : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) t.assertTrue(!p.getItemBySlot(s).isEmpty(), "nothing on the " + s);
        int weapons = 0, packs = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof Weapon) weapons += s.getCount();
            if (BuiltInRegistries.ITEM.getKey(s.getItem()).toString().matches("travelersbackpack:standard|minecraft:bundle")) packs += s.getCount();
        }
        t.assertTrue(weapons == 1 && packs == 1, weapons + " weapons and " + packs + " backpacks");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }
}
