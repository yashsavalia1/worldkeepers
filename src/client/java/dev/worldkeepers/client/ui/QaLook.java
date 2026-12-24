package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Cameras anywhere, for the harness. build/views.txt, one a line: name world site x y z tx ty tz, counted from the base of the site as it was drawn. */
public final class QaLook {
    private QaLook() {}

    public static void init() {
        QaStory.init();
        Path f = Path.of("../../views.txt");
        if (!Files.exists(f)) return;
        try {
            for (String line : Files.readAllLines(f)) {
                String[] a = line.trim().split("\\s+");
                if (a.length >= 9) Scenes.add(a[0], mc -> QaSun.server(mc, p -> QaSun.look(p, a[1], a[2], turned(p, a, 3), turned(p, a, 6))), 200);
            }
        } catch (IOException e) {
            System.out.println("HARNESS ERROR " + e);
        }
    }

    private static Vec3 turned(ServerPlayer p, String[] a, int i) {
        double x = Double.parseDouble(a[i]), y = Double.parseDouble(a[i + 1]), z = Double.parseDouble(a[i + 2]);
        return switch (WorldSystem.site(p.server, a[1] + ":" + a[2]).rotation()) {
            case NONE -> new Vec3(x, y, z);
            case CLOCKWISE_90 -> new Vec3(-z, y, x);
            case CLOCKWISE_180 -> new Vec3(-x, y, -z);
            case COUNTERCLOCKWISE_90 -> new Vec3(z, y, -x);
        };
    }
}
