package dev.worldkeepers.client;

import net.minecraft.client.Minecraft;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Named situations that {@code ./check shots} photographs. Setup runs on the client thread with a creative player in a loaded world. */
public final class Scenes {
    /** ticks: how long to wait before the picture is taken. */
    public record Scene(Consumer<Minecraft> setup, int ticks) {}

    public static final Map<String, Scene> ALL = new LinkedHashMap<>();

    static {
        add("core", mc -> dev.worldkeepers.client.ClientFx.popup(new dev.worldkeepers.core.Net.Popup(mc.player.position().add(mc.player.getLookAngle().scale(4)).add(0, 1.5, 0), "BONK!", 0xFFCC00, 1.5f)), 10);
    }

    private Scenes() {}

    public static void add(String name, Consumer<Minecraft> setup, int ticks) {
        ALL.put(name, new Scene(setup, ticks));
    }

    /** Runs a command as the server, positioned at the player. */
    public static void command(Minecraft mc, String command) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var p = server.getPlayerList().getPlayers().getFirst();
            server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
        });
    }
}
