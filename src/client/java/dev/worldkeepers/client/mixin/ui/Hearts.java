package dev.worldkeepers.client.mixin.ui;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.worldkeepers.client.ui.BarScenes;
import dev.worldkeepers.client.ui.Bars;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Our bars in place of hearts and armor icons. What AppleSkin and Farmer's Delight lay over the hearts hangs on the end of renderHearts and goes with them. */
@Mixin(Gui.class)
abstract class Hearts {
    @Shadow @Final private Minecraft minecraft;

    @Shadow
    private LivingEntity getPlayerVehicleWithHealth() {
        throw new AssertionError();
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void worldkeepers$scenes(CallbackInfo ci) {
        if (System.getProperty("harness.out") != null) BarScenes.init();
    }

    @Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
    private static void worldkeepers$noArmor(GuiGraphics g, Player p, int y, int rows, int step, int x, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "renderHearts", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$bars(GuiGraphics g, Player p, int x, int y, int step, int bounce, float max, int health, int shown, int gold, boolean blink, CallbackInfo ci) {
        Bars.player(g, p, x, y, shown > health ? shown - p.getHealth() : 0, blink);
        ci.cancel();
    }

    /** Hunger stays while riding: the game only draws it for somebody whose animal has no hearts. */
    @ModifyExpressionValue(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;getVehicleMaxHearts(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int worldkeepers$hunger(int hearts) {
        return 0;
    }

    @Inject(method = "renderVehicleHealth", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$animal(GuiGraphics g, CallbackInfo ci) {
        LivingEntity e = getPlayerVehicleWithHealth();
        if (Bars.animal(e) && minecraft.gameMode.canHurtPlayer()) Bars.animal(g, e, g.guiWidth() / 2 + 91, g.guiHeight() - 39);
        ci.cancel();
    }

    /** The air bubbles go up one row for the bar of the animal. */
    @Inject(method = "getVisibleVehicleHeartRows", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$row(int hearts, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(Bars.animal(getPlayerVehicleWithHealth()) ? 1 : 0);
    }
}
