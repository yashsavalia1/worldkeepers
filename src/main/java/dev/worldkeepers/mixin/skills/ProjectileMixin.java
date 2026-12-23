package dev.worldkeepers.mixin.skills;

import dev.worldkeepers.skills.SkillSystem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Projectile.class)
abstract class ProjectileMixin {
    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void land(BlockHitResult hit, CallbackInfo ci) {
        Projectile self = (Projectile) (Object) this;
        if (self.getOwner() instanceof ServerPlayer p) SkillSystem.landed(p, self, hit.getLocation(), hit.getBlockPos());
    }
}
