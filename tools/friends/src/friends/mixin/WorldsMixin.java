package friends.mixin;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.WorldLoader;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The game-test server only knows a flat Overworld. Ours gets every world of the mod and real ground. */
@Mixin(GameTestServer.class)
public class WorldsMixin {
    @org.spongepowered.asm.mixin.injection.ModifyConstant(method = "<clinit>", constant = @org.spongepowered.asm.mixin.injection.Constant(longValue = 0))
    private static long friends$seed(long none) {
        return Long.getLong("friends.seed", none);
    }

    @Redirect(method = "method_40377", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;bake(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/levelgen/WorldDimensions$Complete;"))
    private static WorldDimensions.Complete friends$worlds(WorldDimensions flat, Registry<LevelStem> none, LevelSettings settings, WorldLoader.DataLoadContext data) {
        return data.datapackWorldgen().registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions().bake(data.datapackDimensions().registryOrThrow(Registries.LEVEL_STEM));
    }
}
