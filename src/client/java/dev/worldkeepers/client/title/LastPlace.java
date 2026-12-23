package dev.worldkeepers.client.title;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.LevelResource;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/** What the player last saw in a save, without hand and HUD. Taken when the pause menu opens, shown behind the title screen. worldkeepers/last/&lt;save&gt;.png */
final class LastPlace {
    private static final int WIDE = 1280;
    private static final ResourceLocation ID = Worldkeepers.id("last_place");
    private static boolean paused, take;
    /** Whoever quits at once would otherwise find a file that is still empty. */
    private static CompletableFuture<?> writing = CompletableFuture.completedFuture(null);

    private final int w, h;

    private LastPlace(NativeImage image) {
        w = image.getWidth();
        h = image.getHeight();
        DynamicTexture texture = new DynamicTexture(image);
        texture.setFilter(true, false);
        Minecraft.getInstance().getTextureManager().register(ID, texture);
    }

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean now = mc.screen instanceof PauseScreen && mc.getSingleplayerServer() != null;
            if (now && !paused) take = true;
            paused = now;
        });
        WorldRenderEvents.END.register(ctx -> {
            if (!take) return;
            take = false;
            shoot(Minecraft.getInstance());
        });
    }

    private static Path file(String level) {
        return FabricLoader.getInstance().getGameDir().resolve("worldkeepers/last").resolve(level.replaceAll("[^A-Za-z0-9 ._-]", "_") + ".png");
    }

    static String level(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
    }

    private static void shoot(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (server == null) return;
        Path to = file(level(server));
        NativeImage full = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        writing = CompletableFuture.runAsync(() -> {
            try (full; NativeImage small = new NativeImage(WIDE, Math.max(1, WIDE * full.getHeight() / full.getWidth()), false)) {
                full.resizeSubRectTo(0, 0, full.getWidth(), full.getHeight(), small);
                Files.createDirectories(to.getParent());
                small.writeToFile(to);
            } catch (Exception e) {
                Worldkeepers.LOG.warn("No picture for the title screen: {}", e.toString());
            }
        }, Util.ioPool());
    }

    /** Null when there is none. */
    static LastPlace of(String level) {
        writing.join();
        if (level == null || !Files.exists(file(level))) return null;
        try (InputStream in = Files.newInputStream(file(level))) {
            return new LastPlace(NativeImage.read(in));
        } catch (Exception e) {
            Worldkeepers.LOG.warn("The last place of {} is unreadable: {}", level, e.toString());
            return null;
        }
    }

    /** Slowly closer and slowly back, never still, never at the edge of the picture. */
    void render(GuiGraphics g, int gw, int gh, float t, float mx, float my, float alpha) {
        float zoom = 1.12f + .05f * Mth.sin(t * .07f), k = Math.max(gw / (float) w, gh / (float) h) * zoom, pw = w * k, ph = h * k;
        float dx = (gw - pw) / 2 * (1 + .6f * Mth.sin(t * .045f) + .25f * mx), dy = (gh - ph) / 2 * (1 + .5f * Mth.sin(t * .058f + 1) + .25f * my);
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, alpha);
        g.pose().pushPose();
        g.pose().translate(dx, dy, 0);
        g.pose().scale(k, k, 1);
        g.blit(ID, 0, 0, 0, 0, w, h, w, h);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
        // The sheet shows through at the rim, as if the place had been painted on it.
        int paper = 0xEFE9DC, rim = gh / 5, full = (int) (alpha * 215) << 24 | paper;
        g.fillGradient(0, 0, gw, rim, full, paper);
        g.fillGradient(0, gh - rim, gw, gh, paper, full);
        int side = gw / 7;
        for (int i = 0; i < side; i += 2) {
            int c = (int) (alpha * 215 * (1 - i / (float) side) * (1 - i / (float) side)) << 24 | paper;
            g.fill(i, 0, i + 2, gh, c);
            g.fill(gw - i - 2, 0, gw - i, gh, c);
        }
    }
}
