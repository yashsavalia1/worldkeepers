package friends.mixin;

import friends.Texts;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The one place through which all words on the screen go. When it is dry nothing reaches the graphics card. */
@Mixin(GuiGraphics.class)
abstract class GuiMixin {
    @Inject(method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I", at = @At("HEAD"), cancellable = true)
    private void friends$string(Font font, String text, int x, int y, int color, boolean shadow, CallbackInfoReturnable<Integer> out) {
        if (!Texts.on) return;
        if (text != null) Texts.text((GuiGraphics) (Object) this, text, x, y, font.width(text), color);
        if (Texts.dry) out.setReturnValue(x);
    }

    @Inject(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I", at = @At("HEAD"), cancellable = true)
    private void friends$sequence(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow, CallbackInfoReturnable<Integer> out) {
        if (!Texts.on) return;
        StringBuilder s = new StringBuilder();
        text.accept((i, style, c) -> {
            s.appendCodePoint(c);
            return true;
        });
        Texts.text((GuiGraphics) (Object) this, s.toString(), x, y, font.width(text), color);
        if (Texts.dry) out.setReturnValue(x);
    }

    @Inject(method = "fill(Lnet/minecraft/client/renderer/RenderType;IIIIII)V", at = @At("HEAD"), cancellable = true)
    private void friends$fill(RenderType type, int x0, int y0, int x1, int y1, int z, int color, CallbackInfo ci) {
        if (!Texts.on) return;
        if ((color >>> 24) >= 0x30) Texts.paper((GuiGraphics) (Object) this, (color >>> 24) >= 0x60 ? "fill" : "veil", x0, y0, x1, y1, (color >>> 24) >= 0xA8);
        if (Texts.dry) ci.cancel();
    }

    @Inject(method = "enableScissor", at = @At("HEAD"), cancellable = true)
    private void friends$scissor(int x0, int y0, int x1, int y1, CallbackInfo ci) {
        if (!Texts.on) return;
        Texts.clip(x0, y0, x1, y1);
        if (Texts.dry) ci.cancel();
    }

    @Inject(method = "disableScissor", at = @At("HEAD"), cancellable = true)
    private void friends$whole(CallbackInfo ci) {
        if (!Texts.on) return;
        Texts.unclip();
        if (Texts.dry) ci.cancel();
    }

    @Inject(method = {"innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V", "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V"}, at = @At("HEAD"), cancellable = true)
    private void friends$blit(CallbackInfo ci) {
        if (Texts.dry) ci.cancel();
    }

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V", at = @At("HEAD"), cancellable = true)
    private void friends$item(LivingEntity who, Level level, ItemStack stack, int x, int y, int seed, int z, CallbackInfo ci) {
        if (Texts.dry) ci.cancel();
    }
}
