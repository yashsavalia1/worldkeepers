package dev.worldkeepers.client.farming;

import dev.worldkeepers.farming.Farming;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

public final class FarmingClient {
    private FarmingClient() {}

    public static void init() {
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> Farming.machines());
    }
}
