package dev.worldkeepers.mixin.test;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.gametest.framework.GameTestInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game changes its list of delayed steps while walking through it when a step adds another one, and the whole test server dies. */
@Mixin(GameTestInfo.class)
abstract class NestedDelayMixin {
    @Shadow @Final private Object2LongMap<Runnable> runAtTickTimeMap;
    @Unique private final Map<Runnable, Long> late = new LinkedHashMap<>();
    @Unique private boolean walking;

    @Inject(method = "tickInternal", at = @At("HEAD"))
    private void begin(CallbackInfo ci) {
        late.forEach((r, t) -> runAtTickTimeMap.put(r, t.longValue()));
        late.clear();
        walking = true;
    }

    @Inject(method = "tickInternal", at = @At("RETURN"))
    private void end(CallbackInfo ci) {
        walking = false;
    }

    @Inject(method = "setRunAtTickTime", at = @At("HEAD"), cancellable = true)
    private void later(long tick, Runnable run, CallbackInfo ci) {
        if (!walking) return;
        late.put(run, tick);
        ci.cancel();
    }
}
