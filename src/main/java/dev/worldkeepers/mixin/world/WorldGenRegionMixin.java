package dev.worldkeepers.mixin.world;

import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
abstract class WorldGenRegionMixin {
    @Shadow @Final private ServerLevel level;

    @Inject(method = "ensureCanWrite", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$guard(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (WorldSystem.guarded(level, pos, () -> ((WorldGenRegion) (Object) this).getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ()) - 1)) cir.setReturnValue(false);
    }
}
