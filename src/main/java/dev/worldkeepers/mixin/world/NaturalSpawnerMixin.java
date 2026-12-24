package dev.worldkeepers.mixin.world;

import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.Spawner;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zombies do not appear in the city's kitchens, and before the first boss only in caves. */
@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
    @Inject(method = "isValidSpawnPostitionForType", at = @At("HEAD"), cancellable = true)
    private static void worldkeepers$safe(ServerLevel level, MobCategory category, StructureManager structures, ChunkGenerator generator, MobSpawnSettings.SpawnerData data, BlockPos.MutableBlockPos pos, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (category != MobCategory.MONSTER) return;
        // An emptied dungeon stays empty.
        dev.worldkeepers.world.Spread.Spot spot = dev.worldkeepers.world.Spread.at(level, pos);
        if (dev.worldkeepers.travel.Waystations.safe(level, pos) || spot != null && spot.dungeon()) {
            cir.setReturnValue(false);
            return;
        }
        WorldSystem.Site site = WorldSystem.siteAt(level, pos, 12);
        if (site != null && Content.flag(site.json(), "safe", false)) cir.setReturnValue(false);
        else if ((level.getBrightness(LightLayer.SKY, pos) > 7 || pos.getY() >= level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ())) && Spawner.newcomers(level)) cir.setReturnValue(false);
    }
}
