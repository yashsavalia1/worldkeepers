package dev.worldkeepers.client.mixin.world;

import dev.worldkeepers.client.world.Sky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin extends Level {
    private ClientLevelMixin(WritableLevelData data, ResourceKey<Level> key, RegistryAccess access, Holder<DimensionType> type, Supplier<ProfilerFiller> profiler, boolean client, boolean debug, long seed, int updates) {
        super(data, key, access, type, profiler, client, debug, seed, updates);
    }

    @Override
    public float getTimeOfDay(float partial) {
        float fixed = Sky.active() ? Sky.time() : -1;
        return fixed >= 0 ? fixed : super.getTimeOfDay(partial);
    }

    @Inject(method = "getSkyColor", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$sky(Vec3 at, float partial, CallbackInfoReturnable<Vec3> cir) {
        if (Sky.active()) cir.setReturnValue(Sky.color(getTimeOfDay(partial)));
    }

    @Inject(method = "getSkyDarken(F)F", at = @At("RETURN"), cancellable = true)
    private void worldkeepers$moonlight(float partial, CallbackInfoReturnable<Float> cir) {
        if (Sky.active()) cir.setReturnValue(Math.max(cir.getReturnValueF(), Sky.moonlight()));
    }
}
