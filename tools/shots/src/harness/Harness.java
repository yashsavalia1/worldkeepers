package harness;

import dev.worldkeepers.client.Scenes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Runs every scene once. Scenes whose name starts with "menu" run before a world is loaded. */
public final class Harness implements ClientModInitializer {
    private static final File OUT = new File(System.getProperty("harness.out"));
    private static final List<String> ONLY = List.of(System.getProperty("harness.scenes", "").split(","));
    private final List<String> menu = new ArrayList<>(), world = new ArrayList<>();
    private int state, wait, idx, patience, serverTick;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            try {
                step(mc);
            } catch (Throwable t) {
                System.out.println("HARNESS ERROR " + t);
                t.printStackTrace(System.out);
                mc.stop();
            }
        });
    }

    private void step(Minecraft mc) {
        if (wait-- > 0) return;
        List<String> list = state < 10 ? menu : world;
        switch (state % 10) {
            case 0 -> {
                if (state == 0) {
                    mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
                    if (mc.getOverlay() != null || mc.screen == null) return;
                    for (String s : Scenes.ALL.keySet()) if (ONLY.contains("") || ONLY.contains(s)) (s.startsWith("menu") ? menu : world).add(s);
                    state = 1;
                    return;
                }
                if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || mc.screen != null && patience++ < 200) return;
                Scenes.command(mc, "gamerule doDaylightCycle false");
                Scenes.command(mc, "gamerule doWeatherCycle false");
                Scenes.command(mc, "gamerule sendCommandFeedback false");
                Scenes.command(mc, "time set 5000");
                state = 11;
                wait = 60;
            }
            case 1 -> {
                if (idx >= list.size()) {
                    idx = 0;
                    if (state == 11 || world.isEmpty()) {
                        System.out.println("HARNESS DONE " + (menu.size() + world.size()));
                        mc.stop();
                        state = 9;
                        return;
                    }
                    state = 10;
                    boolean real = Boolean.getBoolean("harness.real");
                    mc.createWorldOpenFlows().createFreshLevel("shots", new LevelSettings("shots", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                            new WorldOptions(7, real, false), ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(real ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
                    return;
                }
                Scenes.Scene s = Scenes.ALL.get(list.get(idx));
                try {
                    s.setup().accept(mc);
                } catch (Throwable t) {
                    System.out.println("HARNESS ERROR in " + list.get(idx) + " " + t);
                    t.printStackTrace(System.out);
                }
                state++;
                wait = s.ticks();
                patience = 0;
                serverTick = mc.getSingleplayerServer() == null ? 0 : mc.getSingleplayerServer().getTickCount();
            }
            case 2 -> {
                // Patience starts when the server has carried out the scene: making new land can block it for a minute.
                if (mc.getSingleplayerServer() != null && mc.getSingleplayerServer().getTickCount() < serverTick + 20) return;
                if (mc.level != null && (mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen || !loaded(mc) || !mc.levelRenderer.hasRenderedAllSections()) && patience++ < 1200) return;
                Screenshot.grab(OUT, list.get(idx) + ".png", mc.getMainRenderTarget(), c -> {});
                System.out.println("HARNESS SHOT " + list.get(idx));
                idx++;
                state--;
                wait = 3;
            }
            default -> {}
        }
    }

    /** hasRenderedAllSections is also true while whole chunks have not arrived yet. */
    private static boolean loaded(Minecraft mc) {
        if (mc.player == null) return true;
        var c = mc.player.chunkPosition();
        int r = Math.min(8, mc.options.getEffectiveRenderDistance() - 1);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (!mc.level.getChunkSource().hasChunk(c.x + x, c.z + z)) return false;
        return true;
    }
}
