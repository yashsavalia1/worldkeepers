package dev.worldkeepers.mixin.world;

import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ServerLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "setInitialSpawn", at = @At("HEAD"), cancellable = true)
    private static void worldkeepers$city(ServerLevel level, ServerLevelData data, boolean chest, boolean debug, CallbackInfo ci) {
        BlockPos at = debug ? null : WorldSystem.firstSpawn(level);
        if (at == null) return;
        data.setSpawn(at, 0);
        ci.cancel();
    }
}
