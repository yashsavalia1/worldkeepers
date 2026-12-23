package dev.worldkeepers.client.mixin.ui;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.ui.Score;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.sounds.Music;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game would start its own music under every fight: stopping it overflows the delay to the next piece. */
@Mixin(MusicManager.class)
abstract class OneMusic {
    @Shadow private int nextSongDelay;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
    private void worldkeepers$fightOrScene(CallbackInfo ci) {
        if (ClientFx.musical()) nextSongDelay = 400; // the victory rings out first
        else if (!Score.resting(Minecraft.getInstance())) return;
        ci.cancel();
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getSituationalMusic()Lnet/minecraft/sounds/Music;"), require = 1)
    private Music worldkeepers$ofThisWorld(Music usual) {
        Music own = Score.here(Minecraft.getInstance());
        return own == null ? usual : own;
    }
}
