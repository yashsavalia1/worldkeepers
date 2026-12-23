package dev.worldkeepers.client.mixin.ui;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Deque;
import java.util.List;

/** Notes come one at a time, after the name of a place, and as large as the rest of our HUD. */
@Mixin(ToastComponent.class)
abstract class Toasts {
    @Shadow @Final private List<?> visible;
    @Shadow @Final private Deque<Toast> queued;
    @Unique private boolean worldkeepers$scaled;

    /** The game's own notes cover our pages. */
    @Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$onlyOurs(Toast toast, CallbackInfo ci) {
        if (toast instanceof RecipeToast || toast instanceof AdvancementToast || toast instanceof TutorialToast) ci.cancel();
        // Our quest notes carry "kind|quest" as their token. A newer one makes the older ones of the same quest wrong.
        String[] now = String.valueOf(toast.getToken()).split("\\|", 2);
        if (now.length == 2 && List.of("start", "step", "done", "late").contains(now[0])) queued.removeIf(t -> t.getToken().equals("step|" + now[1]) || t.getToken().equals("start|" + now[1]));
    }

    @Inject(method = "findFreeIndex", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$oneByOne(int slots, CallbackInfoReturnable<Integer> cir) {
        if (!visible.isEmpty() || UiClient.arriving() || UiClient.naming()) cir.setReturnValue(-1);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$large(GuiGraphics g, CallbackInfo ci) {
        UiClient.toasts = visible.size();
        if (UiClient.moved) queued.removeIf(t -> String.valueOf(t.getToken()).startsWith("step|") || String.valueOf(t.getToken()).startsWith("start|"));
        UiClient.moved = false;
        if (UiClient.view()) {
            ci.cancel();
            return;
        }
        float k = UiClient.notes();
        g.pose().pushPose();
        worldkeepers$scaled = true;
        // Smaller ones still have to stay below the small map.
        g.pose().translate(g.guiWidth() * (1 - k), Math.max(0, 72 * (1 - k)), 0);
        g.pose().scale(k, k, 1);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void worldkeepers$back(GuiGraphics g, CallbackInfo ci) {
        if (!worldkeepers$scaled) return;
        worldkeepers$scaled = false;
        g.pose().popPose();
    }
}
