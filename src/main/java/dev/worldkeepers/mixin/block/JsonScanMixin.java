package dev.worldkeepers.mixin.block;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import dev.worldkeepers.block.Recipes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(SimpleJsonResourceReloadListener.class)
abstract class JsonScanMixin {
    @Inject(method = "scanDirectory", at = @At("TAIL"))
    private static void wk$addRecipes(ResourceManager manager, String directory, Gson gson, Map<ResourceLocation, JsonElement> files, CallbackInfo ci) {
        Recipes.scan(directory, files);
    }
}
