package dev.worldkeepers.farming;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.mob.Spawner;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.Set;

/** Wild crops grow in around the players of worlds 2 to 11, by the scatter of the zone: on land from before they existed, and where somebody picked them. */
public final class Forage {
    private static final int EVERY = 400;

    private Forage() {}

    /** The blocks that grow wild in a world, from FOOD in design/coins.py. */
    public static Set<Block> wild(String ns) {
        return Content.strings(Content.obj(Content.obj(Design.section("coins"), "food"), ns), "wild").stream().map(i -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse(i))).collect(Collectors.toSet());
    }

    static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if ((server.getTickCount() + p.getId()) % EVERY == 0 && !p.isSpectator()) grow(p);
    }

    /** One patch, 25 to 64 blocks away, where nothing of its kind is near. False when no place was found this time. */
    public static boolean grow(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Set<Block> wild = wild(Worldkeepers.ns(level));
        RandomSource r = level.random;
        for (int i = 0; i < 8 && !wild.isEmpty(); i++) {
            double a = r.nextDouble() * Math.PI * 2, far = 25 + r.nextDouble() * 39;
            BlockPos at = Spawner.meadow(level, Mth.floor(p.getX() + Math.cos(a) * far), p.getBlockY(), Mth.floor(p.getZ() + Math.sin(a) * far));
            // Torches keep it off, so it stays out of the garden of a player.
            if (at == null || level.getBrightness(LightLayer.BLOCK, at) > 7) continue;
            JsonObject zone = WorldSystem.zone(level, at);
            List<BlockState> able = states(zone, false).filter(s -> wild.contains(s.getBlock())).toList();
            if (able.isEmpty()) continue;
            BlockState crop = able.get(r.nextInt(able.size()));
            if (near(level, at, crop.getBlock())) continue;
            // Moon dust and ash hold no plant, there it stands on the same other earth as the flowers.
            BlockState earth = states(zone, true).filter(s -> s.is(BlockTags.DIRT)).findFirst().orElse(null);
            int n = crop.isCollisionShapeFullBlock(level, at) ? 1 : 3 + r.nextInt(2);
            boolean any = false;
            for (int k = 0; k < 24 && n > 0; k++) {
                BlockPos q = k == 0 ? at : Spawner.meadow(level, at.getX() + r.nextInt(5) - 2, at.getY(), at.getZ() + r.nextInt(5) - 2);
                if (q == null || Math.abs(q.getY() - at.getY()) > 2) continue;
                BlockState here = level.getBlockState(q);
                if (!here.isAir() && !(here.canBeReplaced() && here.getFluidState().isEmpty())) continue;
                if (!crop.canSurvive(level, q)) {
                    if (earth == null || !level.getBlockState(q.below()).isCollisionShapeFullBlock(level, q.below())) continue;
                    level.setBlockAndUpdate(q.below(), earth);
                    if (!crop.canSurvive(level, q)) continue;
                }
                level.setBlockAndUpdate(q, crop);
                any = true;
                n--;
            }
            if (any) return true;
        }
        return false;
    }

    private static Stream<BlockState> states(JsonObject zone, boolean ground) {
        return Content.objects(zone, "scatter").stream().filter(s -> !Content.str(s, "block", "").isEmpty() && Content.str(s, "block", "").indexOf('/') < 0 && Content.str(s, "y", "surface").equals("ground") == ground).map(s -> WorldSystem.state(Content.str(s, "block", "")));
    }

    /** Whether one of these stands in this chunk or one of the eight around it. */
    private static boolean near(ServerLevel level, BlockPos at, Block crop) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            int cx = SectionPos.blockToSectionCoord(at.getX()) + x, cz = SectionPos.blockToSectionCoord(at.getZ()) + z;
            if (!level.hasChunk(cx, cz)) continue;
            LevelChunk chunk = level.getChunk(cx, cz);
            for (int y = at.getY() - 16; y <= at.getY() + 16; y += 16) {
                if (level.isOutsideBuildHeight(y)) continue;
                LevelChunkSection s = chunk.getSection(chunk.getSectionIndex(y));
                // The list of what may be in a section still names what was taken away, so it only saves the look at the others.
                if (s.maybeHas(b -> b.is(crop))) for (int i = 0; i < 4096; i++) if (s.getBlockState(i & 15, i >> 8, i >> 4 & 15).is(crop)) return true;
            }
        }
        return false;
    }
}
