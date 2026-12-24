package dev.worldkeepers.gear;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.gear.ToolSteps.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.BooleanSupplier;

/** Many blocks with one swing. Each one breaks the way the game breaks a block, so that claims, drops and the other powers count. */
public final class Dig {
    private static final int VEIN = 64;
    /** True while blocks break because of another one. */
    private static boolean busy;

    private Dig() {}

    /** From the mixin, around the one block the player really hit. What other mods break along with it does not come through here. */
    public static boolean swing(ServerPlayer p, BlockPos pos, BooleanSupplier hit) {
        List<BlockPos> more = more(p, p.getMainHandItem(), pos, Shape.face(p, pos));
        if (!hit.getAsBoolean()) return false;
        int n = 0;
        for (BlockPos b : more) if (also(p, b)) n++;
        if (n == 0) return true;
        Fx.shake(p.serverLevel(), Vec3.atCenterOf(pos), 14, Math.min(.8f, .1f + n * .02f), 6);
        if (n >= 6) Fx.sound(p.level(), Vec3.atCenterOf(pos), Sounds.get("sfx.dig"), .7f, 1);
        return true;
    }

    /** What breaks together with this block. Client and server ask the same question, so the outline never lies. */
    static Collection<BlockPos> plan(Player p, ItemStack s, BlockPos pos, Direction face) {
        Kind k = Kind.of(s);
        BlockState state = p.level().getBlockState(pos);
        Set<BlockPos> out = new LinkedHashSet<>();
        if (k == null || p.isShiftKeyDown() || !s.isCorrectToolForDrops(state) || GearSystem.careful(p, pos)) return out;
        if (veins(p, s) && Shape.ore(state)) out.addAll(Shape.vein(p.level(), pos, VEIN - 1));
        if (k == Kind.PICKAXE && ToolSteps.has(s, "seventh_expedition", 2)) out.addAll(Shape.area(p, s, pos, face, 3, 3, 3));
        else if (k == Kind.PICKAXE && ToolSteps.has(s, "workshop", 2) || k == Kind.SHOVEL && ToolSteps.has(s, "bone_orchard", 2)) out.addAll(Shape.area(p, s, pos, face, 3, 3, 1));
        else if (k == Kind.PICKAXE && ToolSteps.has(s, "firstmark", 2)) out.addAll(Shape.area(p, s, pos, face, 1, 2, 1));
        return out;
    }

    private static List<BlockPos> more(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
        return busy ? List.of() : List.copyOf(plan(p, s, pos, face));
    }

    /** Whether a block hit now may take its whole vein along. Also the answer for the mod VeinMiner. */
    static boolean veins(Player p, ItemStack s) {
        return (p.level().isClientSide || !busy) && !p.isShiftKeyDown() && Kind.of(s) == Kind.PICKAXE && ToolSteps.has(s, "museum", 2);
    }

    /** One more block for the same swing. */
    static boolean also(ServerPlayer p, BlockPos pos) {
        if (!p.level().isLoaded(pos)) return false;
        BlockState state = p.level().getBlockState(pos);
        if (state.isAir()) return false;
        boolean before = busy;
        busy = true;
        try {
            if (!p.gameMode.destroyBlock(pos)) return false;
        } finally {
            busy = before;
        }
        // The game leaves out the one who digs, because their own client has already shown it. Not this time.
        p.connection.send(new ClientboundLevelEventPacket(2001, pos, Block.getId(state), false));
        return true;
    }
}
