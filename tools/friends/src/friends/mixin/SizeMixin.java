package friends.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A window of any size, without asking the desktop for one. */
@Mixin(Window.class)
public interface SizeMixin {
    @Accessor("width")
    void friends$width(int v);

    @Accessor("height")
    void friends$height(int v);

    @Accessor("framebufferWidth")
    void friends$pixelsWide(int v);

    @Accessor("framebufferHeight")
    void friends$pixelsHigh(int v);
}
