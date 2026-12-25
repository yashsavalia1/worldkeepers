package dev.worldkeepers.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.mob.Spawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Our creatures come with Minecraft's own, and none of them that attack in a safe place. */
@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
    @Inject(method = "mobsAt", at = @At("RETURN"), cancellable = true)
    private static void worldkeepers$ours(ServerLevel level, StructureManager structures, ChunkGenerator generator, MobCategory category, BlockPos pos, Holder<Biome> biome, CallbackInfoReturnable<WeightedRandomList<MobSpawnSettings.SpawnerData>> cir) {
        cir.setReturnValue(Spawner.mobs(level, cir.getReturnValue(), category, pos));
    }

    @Inject(method = "isValidSpawnPostitionForType", at = @At("RETURN"), cancellable = true)
    private static void worldkeepers$safe(ServerLevel level, MobCategory category, StructureManager structures, ChunkGenerator generator, MobSpawnSettings.SpawnerData data, BlockPos.MutableBlockPos pos, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && (category == MobCategory.MONSTER || category == MobCategory.AMBIENT) && Spawner.safe(level, pos.immutable())) cir.setReturnValue(false);
    }

    @WrapOperation(method = "createState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;requiresCustomPersistence()Z"))
    private static boolean worldkeepers$apart(Mob mob, Operation<Boolean> stays) {
        return stays.call(mob) || Spawner.apart(mob);
    }

    /** On Peaceful ours still walk around, for what they carry and for the quests. They do not start anything, and Minecraft's refuse by themselves. */
    @ModifyVariable(method = "spawnForChunk", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static boolean worldkeepers$peaceful(boolean monsters, ServerLevel level, LevelChunk chunk, NaturalSpawner.SpawnState state, boolean friends, boolean foes, boolean rare) {
        return monsters || level.getDifficulty() == Difficulty.PEACEFUL && !Worldkeepers.ns(level).isEmpty();
    }
}
