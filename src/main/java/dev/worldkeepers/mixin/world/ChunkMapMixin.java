package dev.worldkeepers.mixin.world;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import net.minecraft.Util;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/** Bags are always written at once. A chest that waits ten seconds longer would lose in a crash what was just put into it. */
@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
    @Shadow @Final private Long2LongMap chunkSaveCooldowns;
    @Shadow @Final ServerLevel level;

    @Inject(method = "saveAllChunks", at = @At("HEAD"))
    private void worldkeepers$all(boolean flush, CallbackInfo ci) {
        chunkSaveCooldowns.clear();
    }

    /** Land that is still being made goes back into this queue at once. A stopping game has endless time, so it would never get to finish that land. What is left waits for the next round, and the game does not stop before nothing is left. */
    @ModifyVariable(method = "processUnloads", at = @At("HEAD"), argsOnly = true)
    private BooleanSupplier worldkeepers$patience(BooleanSupplier time) {
        if (!level.getServer().isStopped()) return time;   // after a crash it still counts as running
        while (level.getChunkSource().pollTask()) {}
        long end = Util.getMillis() + 50;
        return () -> time.getAsBoolean() && Util.getMillis() < end;
    }
}
