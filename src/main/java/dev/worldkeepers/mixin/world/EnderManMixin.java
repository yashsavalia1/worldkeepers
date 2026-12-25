package dev.worldkeepers.mixin.world;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.mob.Spawner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Endermen do not turn up in towns and other safe places. */
@Mixin(EnderMan.class)
abstract class EnderManMixin {
    @Inject(method = "teleport(DDD)Z", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$safe(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (((EnderMan) (Object) this).level() instanceof ServerLevel l && !Worldkeepers.ns(l).isEmpty() && Spawner.safe(l, BlockPos.containing(x, y, z))) cir.setReturnValue(false);
    }
}
