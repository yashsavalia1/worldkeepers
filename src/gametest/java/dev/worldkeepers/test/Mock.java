package dev.worldkeepers.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

import java.util.Set;

/** Cardinal Components (it comes with Trinkets) throws out every player without a real client. The players of the tests say they have one. */
public final class Mock implements ModInitializer {
    private static boolean on;

    static void init() {
        if (on) return;
        on = true;
        ServerPlayConnectionEvents.INIT.register((handler, server) -> {
            try {
                Class<?> c = ServerNetworkingImpl.getAddon(handler).getClass();
                while (!c.getSimpleName().equals("AbstractChanneledNetworkAddon")) c = c.getSuperclass();
                var f = c.getDeclaredField("sendableChannels");
                f.setAccessible(true);
                @SuppressWarnings("unchecked") Set<ResourceLocation> known = (Set<ResourceLocation>) f.get(ServerNetworkingImpl.getAddon(handler));
                known.add(ResourceLocation.fromNamespaceAndPath("cardinal-components", "entity_sync"));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** Keeps the land around a place ticking. By itself only the test box does, for a player without a real game brings no land along: whatever steps out of the box stands still for ever. */
    static void land(ServerLevel l, BlockPos at) {
        ChunkPos.rangeClosed(new ChunkPos(at), 3).forEach(c -> l.setChunkForced(c.x, c.z, true));
    }

    @Override
    public void onInitialize() {
        init();
    }
}
