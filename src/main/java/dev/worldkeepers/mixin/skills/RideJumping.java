package dev.worldkeepers.mixin.skills;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface RideJumping {
    @Accessor("jumping")
    boolean wk$jumping();
}
