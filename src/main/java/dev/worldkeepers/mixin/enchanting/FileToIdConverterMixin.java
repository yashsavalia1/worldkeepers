package dev.worldkeepers.mixin.enchanting;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.enchanting.Enchants;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Mixin(FileToIdConverter.class)
abstract class FileToIdConverterMixin {
    @Shadow
    @Final
    private String prefix;

    @ModifyReturnValue(method = "listMatchingResources", at = @At("RETURN"))
    private Map<ResourceLocation, Resource> plan(Map<ResourceLocation, Resource> files) {
        return prefix.equals("enchantment") || prefix.equals("advancement") || prefix.equals("predicate") || prefix.equals("loot_table") ? Enchants.without(files) : files;
    }
}
