package dev.worldkeepers.test;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl;
import net.minecraft.resources.ResourceLocation;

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

    @Override
    public void onInitialize() {
        init();
    }
}
