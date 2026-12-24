package dev.worldkeepers.test;

import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A server that stops while something is still waiting to be cleaned up. The first start leaves everything half done and ends, the second start in the same folder looks at what is left. */
public final class RestartTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "zz_restart")
    public void nothingStaysBehind(GameTestHelper t) throws IOException {
        Path note = t.getLevel().getServer().getWorldPath(LevelResource.ROOT).resolve("restart_test.txt");
        if (Files.exists(note)) second(t, note);
        else first(t, note);
    }

    private static void first(GameTestHelper t, Path note) {
        ServerLevel l = t.getLevel();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        BlockPos at = t.absolutePos(new BlockPos(4, 1, 4)), lava = at.offset(0, 0, -14), road = at.offset(0, 14, 0), house = at.offset(0, 0, 14);
        Mock.land(l, at);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, 0, -20), at.offset(9, 9, 26))) l.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-9, -1, -20), at.offset(9, -1, 26))) l.setBlock(b, Blocks.STONE.defaultBlockState(), 2);
        for (BlockPos b : BlockPos.betweenClosed(lava.offset(-3, -1, -3), lava.offset(3, -1, 3))) l.setBlock(b, Blocks.LAVA.defaultBlockState(), 2);
        t.runAfterDelay(20, () -> {
            stand(p, house);
            t.assertTrue(house(p), "no house");
            CompoundTag h = houses(p).get(p.getUUID());
            // As if the server stopped while a house far away is still being called.
            h.putLong("busy", l.getGameTime() + 400);
            stand(p, lava);
            call("enchanting.Hits", "slag", p, 2);
            t.assertTrue(count(l, lava, 4, Blocks.MAGMA_BLOCK) > 5, "the lava did not get firm");
            stand(p, road);
            call("worlds.LastMigrationExtra", "bridge", p, l, road, new ItemStack(net.minecraft.world.item.Items.STICK));
            t.assertTrue(MobSystem.spawn(l, "pantry:pell", at) != null, "no Pell");
        });
        t.runAfterDelay(50, () -> {
            t.assertTrue(count(l, road, 14, Blocks.SPRUCE_PLANKS) > 10, "no planks lie there");
            t.assertTrue(count(l, lava, 4, Blocks.MAGMA_BLOCK) > 5, "the lava has already melted, the server has to stop before that");
            try {
                Files.writeString(note, at.asLong() + " " + p.getUUID());
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            t.succeed();
        });
    }

    private static void second(GameTestHelper t, Path note) throws IOException {
        String[] was = Files.readString(note).split(" ");
        Files.delete(note);
        ServerLevel l = t.getLevel();
        BlockPos at = BlockPos.of(Long.parseLong(was[0])), lava = at.offset(0, 0, -14), road = at.offset(0, 14, 0), house = at.offset(0, 0, 14);
        Mock.land(l, at);
        t.runAfterDelay(60, () -> {
            t.assertTrue(count(l, lava, 4, Blocks.MAGMA_BLOCK) == 0 && count(l, lava, 4, Blocks.LAVA) == 49, "of the firm lava is left: " + count(l, lava, 4, Blocks.MAGMA_BLOCK) + ", lava " + count(l, lava, 4, Blocks.LAVA));
            t.assertTrue(count(l, road, 14, Blocks.SPRUCE_PLANKS) == 0, "planks still hang in the air");
            List<WkMob> pell = l.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(40), m -> m.contentId().equals("pantry:pell"));
            t.assertTrue(pell.isEmpty() && MobSystem.find(l, "pantry:pell") == null, "Pell has stayed");
        });
        // The house may be busy for 20 seconds at most, then it obeys again.
        t.runAfterDelay(480, () -> {
            ServerPlayer p = t.makeMockServerPlayerInLevel();
            houses(p).put(p.getUUID(), houses(p).remove(UUID.fromString(was[1])));
            stand(p, house);
            t.assertTrue(solid(l, house) > 40, "the house is gone from the ground: " + solid(l, house));
            t.assertTrue(house(p), "the house does not fold after the restart");
            t.assertTrue(solid(l, house) == 0, "the folded house left " + solid(l, house) + " blocks");
            t.assertTrue(house(p) && solid(l, house) > 40, "the house does not come out again");
            t.succeed();
        });
    }

    private static void stand(ServerPlayer p, BlockPos at) {
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
    }

    private static int count(ServerLevel l, BlockPos at, int r, Block what) {
        return (int) BlockPos.betweenClosedStream(at.offset(-r, -2, -r), at.offset(r, 1, r)).filter(b -> l.getBlockState(b).is(what)).count();
    }

    private static int solid(ServerLevel l, BlockPos at) {
        return (int) BlockPos.betweenClosedStream(at.offset(-5, 0, 0), at.offset(5, 8, 11)).filter(b -> !l.getBlockState(b).isAir()).count();
    }

    private static boolean house(ServerPlayer p) {
        ItemStack paper = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("pantry:pocket_house")));
        // A player without a real game never gets over the rest after a use.
        p.getCooldowns().removeCooldown(paper.getItem());
        return Hooks.USES.get("pantry:pocket_house").use(p, p.serverLevel(), null, paper);
    }

    @SuppressWarnings("unchecked")
    private static Map<UUID, CompoundTag> houses(ServerPlayer p) {
        try {
            var f = Class.forName("dev.worldkeepers.pantry.Temp").getDeclaredField("houses");
            f.setAccessible(true);
            return (Map<UUID, CompoundTag>) f.get(call("pantry.Temp", "of", p.server));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object call(String of, String method, Object... args) {
        try {
            for (var m : Class.forName("dev.worldkeepers." + of).getDeclaredMethods()) if (m.getName().equals(method) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(null, args);
            }
            throw new IllegalStateException("no " + of + "." + method);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
