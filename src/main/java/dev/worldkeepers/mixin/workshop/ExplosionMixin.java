package dev.worldkeepers.mixin.workshop;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.worldkeepers.worlds.WorkshopExtra;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
abstract class ExplosionMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private ObjectArrayList<BlockPos> toBlow;

    @Inject(method = "explode", at = @At("TAIL"))
    private void worldkeepers$plot(CallbackInfo ci) {
        toBlow.removeIf(p -> WorkshopExtra.held(level, p));
    }

    @ModifyExpressionValue(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> worldkeepers$plot(List<Entity> hit) {
        return hit.stream().filter(e -> !WorkshopExtra.kept(e)).toList();
    }
}
