package dev.worldkeepers.mixin.oldworlds;

import dev.worldkeepers.oldworlds.OldWorlds;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;

/** Every event of a starting server comes after level.dat was already written again. */
@Mixin(LevelStorageSource.class)
abstract class ServerWorldMixin {
    @Shadow
    public abstract Path getLevelPath(String id);

    @Inject(method = "validateAndCreateAccess", at = @At("HEAD"))
    private void worldkeepers$guard(String id, CallbackInfoReturnable<LevelStorageSource.LevelStorageAccess> cir) {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) OldWorlds.guard(getLevelPath(id));
    }
}
