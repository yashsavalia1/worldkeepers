package dev.worldkeepers.mixin.world;

import dev.worldkeepers.world.WorldSystem;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No creeper leaves a hole in a building of ours. */
@Mixin(Explosion.class)
abstract class ExplosionMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private ObjectArrayList<BlockPos> toBlow;

    @Inject(method = "explode", at = @At("TAIL"))
    private void worldkeepers$buildings(CallbackInfo ci) {
        if (level instanceof ServerLevel l && ((Explosion) (Object) this).getIndirectSourceEntity() instanceof Mob) toBlow.removeIf(pos -> WorldSystem.ours(l, pos));
    }
}
