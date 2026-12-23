package dev.worldkeepers.mixin.world;

import dev.worldkeepers.world.Ceiling;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class CeilingEntityMixin {
    @Shadow public boolean verticalCollision;

    @Shadow public abstract float getBbHeight();

    @ModifyArg(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setOnGroundWithMovement(ZLnet/minecraft/world/phys/Vec3;)V"), index = 0)
    private boolean wk$ceiling(boolean ground) {
        return ground || verticalCollision && Ceiling.on((Entity) (Object) this);
    }

    @Inject(method = "getEyeHeight()F", at = @At("RETURN"), cancellable = true)
    private void wk$eyes(CallbackInfoReturnable<Float> cir) {
        if (Ceiling.on((Entity) (Object) this)) cir.setReturnValue(getBbHeight() - cir.getReturnValueF());
    }

    @Inject(method = "getEyeY", at = @At("RETURN"), cancellable = true)
    private void wk$eyeY(CallbackInfoReturnable<Double> cir) {
        Entity e = (Entity) (Object) this;
        if (Ceiling.on(e)) cir.setReturnValue(e.getY() * 2 + getBbHeight() - cir.getReturnValueD());
    }

    /** Only a client turns itself by hand. */
    @ModifyVariable(method = "turn", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private double wk$yaw(double v) {
        return Ceiling.turned((Entity) (Object) this) ? -v : v;
    }

    @ModifyVariable(method = "turn", at = @At("HEAD"), ordinal = 1, argsOnly = true)
    private double wk$pitch(double v) {
        return Ceiling.turned((Entity) (Object) this) ? -v : v;
    }
}
