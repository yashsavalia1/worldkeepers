package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.ride.Kind;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.ride.RideNet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** For ./check shots: every state of the bars on one sheet, the first four are those of build/hud/bars.png, and the bars in the real game. */
public final class BarScenes {
    private BarScenes() {}

    private interface Paint {
        void at(GuiGraphics g, int x, int y);
    }

    private record Cell(String name, Paint paint) {}

    /** x, y: where the game's hearts would begin. */
    private static Cell cell(String name, Bars.Ink ink, double hp, double max, double gold, double lost, double here, double home, double full) {
        return new Cell(name, (g, x, y) -> {
            Bars.armor(g, x + 3, y - 11, here, home, full);
            Bars.health(g, x + 3, y - 1, ink, hp, max, gold, lost, lost > 0);
        });
    }

    private static final Cell[] CELLS = {
            cell("Full health", Bars.Ink.RED, 22, 22, 0, 0, 20.8, 20.8, 20.8),
            cell("You just got hit", Bars.Ink.RED, 9, 22, 0, 6, 20.8, 20.8, 20.8),
            cell("Old armor in a new world", Bars.Ink.RED, 18, 22, 0, 0, 10.4, 20.8, 31.2),
            cell("Poisoned, 6 golden health", Bars.Ink.POISON, 15, 22, 6, 0, 19.5, 19.5, 31.2),
            cell("Withered", Bars.Ink.WITHER, 13, 22, 0, 3, 5, 10, 31.2),
            cell("Frozen", Bars.Ink.FROZEN, 16.5, 22, 0, 0, 2, 4, 31.2),
            cell("Nearly dead, a hard hit", Bars.Ink.RED, 2, 22, 0, 20, 8, 16, 20.8),
            cell("Little health, much gold", Bars.Ink.RED, 6, 22, 20, 4, 198.4, 257.9, 20.8),
            cell("Large numbers", Bars.Ink.RED, 104, 120, 16, 8, 128.96, 257.9, 257.9),
            new Cell("On an animal", (g, x, y) -> {
                Bars.armor(g, x + 3, y - 11, 9, 9, 20.8);
                Bars.health(g, x + 3, y - 1, Bars.Ink.RED, 20, 20, 0, 0, false);
                Bars.animal(g, x + 182 - 78, y - 11, 41, 60);
            })};

    private static final class Sheet extends Screen {
        Sheet() {
            super(Component.literal("Bars"));
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
            g.fill(0, 0, width, height, 0xFFEFE6D2);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partial) {
            super.render(g, mx, my, partial);
            for (int i = 0; i < CELLS.length; i++) {
                int x = 8 + i % 2 * 244, y = 8 + i / 2 * 68;
                g.fill(x, y, x + 236, y + 64, 0xFFD9B455);
                g.drawString(font, CELLS[i].name, x + 4, y + 1, 0xFF2B2A28, false);
                sprite(g, "hotbar", 182, 22, x + 27, y + 40, 182);
                sprite(g, "experience_bar_background", 182, 5, x + 27, y + 33, 182);
                sprite(g, "experience_bar_progress", 182, 5, x + 27, y + 33, 118);
                for (int f = 0; f < 10; f++) {
                    sprite(g, "food_empty", 9, 9, x + 200 - f * 8, y + 23, 9);
                    if (f < 8) sprite(g, "food_full", 9, 9, x + 200 - f * 8, y + 23, 9);
                }
                CELLS[i].paint.at(g, x + 27, y + 23);
            }
        }

        private static void sprite(GuiGraphics g, String name, int w, int h, int x, int y, int part) {
            g.blitSprite(ResourceLocation.withDefaultNamespace("hud/" + name), w, h, 0, 0, x, y, part, h);
        }
    }

    private static void size(Minecraft mc, int gui) {
        mc.options.guiScale().set(gui);
        mc.resizeDisplay();
    }

    /** The bars where they belong, on somebody who can be hurt. */
    private static void real(String name, int gui, String... commands) {
        Scenes.add(name, mc -> {
            size(mc, gui);
            mc.setScreen(null);
            UiOptions.now.calm = false;
            for (String c : new String[]{"gamemode survival", "clear @s", "effect clear @s", "attribute @s minecraft:generic.max_health base set 22", "effect give @s minecraft:instant_health 1 5"}) Scenes.command(mc, c);
            for (String part : new String[]{"head helmet", "chest chest", "legs legs", "feet boots"}) Scenes.command(mc, "item replace entity @s armor." + part.split(" ")[0] + " with firstmark:set_" + part.split(" ")[1] + "[worldkeepers:level=5]");
            for (String c : commands) Scenes.command(mc, c);
        }, 60);
    }

    private static int until;
    private static Runnable then;

    /** Somebody who loses 8 health so many ticks before the picture. */
    private static void hit(String name, int age, boolean calm) {
        real(name, 4);
        Scenes.Scene s = Scenes.ALL.get(name);
        Scenes.add(name, mc -> {
            s.setup().accept(mc);
            UiOptions.now.calm = calm;
            later(s.ticks() - age, () -> Scenes.command(mc, "damage @s 8 minecraft:generic"));
        }, s.ticks());
    }

    /** On a horse with 60 health. what: happens so many ticks before the picture. */
    private static void ride(String name, int gui, int before, Consumer<Minecraft> what) {
        real(name, gui, "ride @s dismount", "kill @e[tag=bars]", "summon minecraft:horse ~ ~ ~ {Tame:1b,Tags:[\"bars\"],attributes:[{id:\"minecraft:generic.max_health\",base:60}],Health:60f}", "ride @s mount @e[tag=bars,limit=1]");
        Scenes.Scene s = Scenes.ALL.get(name);
        Scenes.add(name, mc -> {
            s.setup().accept(mc);
            later(s.ticks() - before, () -> what.accept(mc));
        }, s.ticks());
    }

    private static void later(int ticks, Runnable what) {
        until = ticks;
        then = what;
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (then == null || until-- > 0) return;
            then.run();
            then = null;
        });
        for (int gui : new int[]{2, 4}) Scenes.add("bars" + gui, mc -> {
            size(mc, gui);
            mc.setScreen(new Sheet());
        }, 10);
        // First, so that the land is there and the hits after it are photographed on time.
        real("bars_home", 4);
        hit("bars_hit", 11, false);
        hit("bars_between", 8, false);
        hit("bars_after", 30, false);
        hit("bars_calm", 11, true);
        real("bars_wither", 2, "effect give @s minecraft:wither 30 2");
        ride("bars_ride", 4, 0, mc -> {});
        ride("bars_ride2", 2, 0, mc -> {});
        ride("bars_ride_hit", 4, 12, mc -> Scenes.command(mc, "damage @e[tag=bars,limit=1] 19 minecraft:generic"));
        ride("bars_ride_air", 4, 5, mc -> mc.player.setAirSupply(150));
        ride("bars_ride_bare", 4, 40, mc -> {
            for (String part : new String[]{"head", "chest", "legs", "feet"}) Scenes.command(mc, "item replace entity @s armor." + part + " with air");
        });
        // One of our own never loses health: no bar, only hunger.
        real("bars_mount", 4, "ride @s dismount", "kill @e[tag=bars]");
        Scenes.Scene mount = Scenes.ALL.get("bars_mount");
        Scenes.add("bars_mount", mc -> {
            mount.setup().accept(mc);
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                var p = server.getPlayerList().getPlayers().getFirst();
                Ride.learn(p, Kind.GOOSE);
                Ride.act(p, new RideNet.Do("whistle", "", 0, Vec3.ZERO));
            });
        }, mount.ticks());
        real("bars_museum", 4, "ride @s dismount", "execute in museum:world run tp @s 0 120 0", "effect give @s minecraft:slow_falling 60", "effect give @s minecraft:absorption 60 4", "effect give @s minecraft:poison 60");
        Scenes.add("bars_creative", mc -> {
            mc.setScreen(null);
            Scenes.command(mc, "gamemode creative");
        }, 20);
    }
}
