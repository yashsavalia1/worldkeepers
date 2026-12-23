package dev.worldkeepers.mixin.block;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Block.class)
abstract class BounceMixin {
    @Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
    private void wk$softLanding(Level level, BlockState state, BlockPos pos, Entity entity, float distance, CallbackInfo ci) {
        if (entity.isSuppressingBounce() || !BlockSystem.BOUNCE.containsKey((Block) (Object) this)) return;
        if (distance > 3 && level instanceof ServerLevel server) {
            Fx.sound(level, entity.position(), SoundEvents.SLIME_BLOCK_FALL, 1, 1.3f);
            if (entity instanceof LivingEntity) Fx.popup(server, entity.position().add(0, 1, 0), "BOING!", 0xFFD34E, 1);
        }
        ci.cancel();
    }

    @Inject(method = "updateEntityAfterFallOn", at = @At("HEAD"), cancellable = true)
    private void wk$bounce(BlockGetter level, Entity entity, CallbackInfo ci) {
        Float bounce = BlockSystem.BOUNCE.get((Block) (Object) this);
        Vec3 v = entity.getDeltaMovement();
        if (bounce == null || entity.isSuppressingBounce() || v.y >= 0) return;
        entity.setDeltaMovement(v.x, Math.min(2.5, -v.y * bounce * (entity instanceof LivingEntity ? 1 : .8)), v.z);
        ci.cancel();
    }
}
