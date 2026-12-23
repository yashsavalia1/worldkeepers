package friends.mixin;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The time that is left for the line above the hotbar. */
@Mixin(Gui.class)
public interface LineMixin {
    @Accessor("overlayMessageTime")
    void friends$left(int v);

    @Accessor("overlayMessageTime")
    int friends$time();
}
