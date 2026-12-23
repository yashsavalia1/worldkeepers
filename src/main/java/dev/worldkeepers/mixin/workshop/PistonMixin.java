package dev.worldkeepers.mixin.workshop;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.worlds.WorkshopExtra;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PistonStructureResolver.class)
abstract class PistonMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private BlockPos pistonPos;
    @Shadow @Final private boolean extending;
    @Shadow @Final private BlockPos startPos;
    @Shadow @Final private Direction pushDirection;
    @Shadow @Final private List<BlockPos> toPush;
    @Shadow @Final private List<BlockPos> toDestroy;

    @ModifyReturnValue(method = "resolve", at = @At("RETURN"))
    private boolean worldkeepers$plot(boolean moves) {
        if (!moves || !(level instanceof ServerLevel server)) return moves;
        List<BlockPos> cells = new ArrayList<>(toDestroy);
        if (extending) cells.add(startPos);
        for (BlockPos p : toPush) {
            cells.add(p);
            cells.add(p.relative(pushDirection));
        }
        for (BlockPos p : cells) {
            if (!WorkshopExtra.apart(server, pistonPos, p)) continue;
            // Clients pull a sticky piston's block on their own and have to be told that it stayed.
            if (!extending) Sched.in(6, () -> cells.forEach(server.getChunkSource()::blockChanged));
            return false;
        }
        return true;
    }
}
