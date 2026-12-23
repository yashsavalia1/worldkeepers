package dev.worldkeepers.client.mixin.combat;

import dev.worldkeepers.combat.Weapon;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Walking speed while drawing, holding or guarding. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @ModifyConstant(method = "aiStep", constant = @Constant(floatValue = .2f))
    private float speed(float vanilla) {
        return ((LocalPlayer) (Object) this).getUseItem().getItem() instanceof Weapon w ? w.useSpeed() : vanilla;
    }
}
