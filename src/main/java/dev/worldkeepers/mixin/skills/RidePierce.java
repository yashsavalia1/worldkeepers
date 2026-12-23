package dev.worldkeepers.mixin.skills;

import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractArrow.class)
public interface RidePierce {
    @Invoker("setPierceLevel")
    void wk$pierce(byte level);
}
