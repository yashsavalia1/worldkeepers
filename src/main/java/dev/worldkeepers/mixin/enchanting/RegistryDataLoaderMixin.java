package dev.worldkeepers.mixin.enchanting;

import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.worldkeepers.enchanting.Enchants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RegistryDataLoader.class)
abstract class RegistryDataLoaderMixin {
    @ModifyExpressionValue(method = "loadElementFromResource", at = @At(value = "INVOKE", target = "Lcom/google/gson/JsonParser;parseReader(Ljava/io/Reader;)Lcom/google/gson/JsonElement;", remap = false))
    private static JsonElement plan(JsonElement json, @Local(argsOnly = true) ResourceKey<?> key) {
        return key.isFor(Registries.ENCHANTMENT) ? Enchants.patch(key.location(), json) : json;
    }
}
