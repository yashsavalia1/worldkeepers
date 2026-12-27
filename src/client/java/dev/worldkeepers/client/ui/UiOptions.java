package dev.worldkeepers.client.ui;

import dev.worldkeepers.core.Facts;
import dev.worldkeepers.ui.UiSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.google.gson.Gson;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.world.Skyline;
import dev.worldkeepers.world.Ceiling;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** What the HUD shows and how large. config/worldkeepers-ui.json */
public final class UiOptions extends Screen {
    public static final class Values {
        public boolean tracker = true, compass = true, gauge = true, names = true;
        /** The light in the world where the next step is. */
        public boolean marker = true;
        public boolean hints = true, combo = true, lowHealth = true;
        /** How much the player's own hits take, and the comic words. */
        public boolean hitNumbers = true, words = true;
        /** Less flashing, pulsing and hit stop. */
        public boolean calm;
        /** The camera never shakes. */
        public boolean still;
        /** On ceilings the picture does not turn over. */
        public boolean upright;
        /** What people say is written larger. */
        public boolean largeTalk;
        /** Land and buildings beyond the view distance, as coarse shapes. */
        public boolean horizon = true;
        /** One press instead of holding a key: sneak, sprint, use, and our own keys. */
        public boolean toggle;
        /** Warnings on the ground with a hard rim, in orange and blue. */
        public boolean clearWarnings;
        /** -1 smaller, 0 as the game, 1 larger. In whole screen pixels, so letters stay crisp. */
        public int size = 0;
        /** Hints this player has already had. */
        public Set<String> told = new HashSet<>();
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("worldkeepers-ui.json");
    public static Values now = load();

    private final Screen parent;

    public UiOptions(Screen parent) {
        super(Component.literal("Worldkeepers settings"));
        this.parent = parent;
    }

    private static Values load() {
        try {
            Values v = Files.exists(FILE) ? new Gson().fromJson(Files.readString(FILE), Values.class) : null;
            if (v == null) return new Values();
            if (v.told == null) v.told = new HashSet<>();
            return v;
        } catch (Exception e) {
            Worldkeepers.LOG.warn("Settings start fresh: {}", e.toString());
            return new Values();
        }
    }

    static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, new Gson().toJson(now));
        } catch (Exception e) {
            Worldkeepers.LOG.warn("Settings not saved: {}", e.toString());
        }
    }

    /** Passes on what other parts of the game look up themselves. */
    static void apply() {
        ClientFx.calm = now.calm ? .15f : 1;
        ClientFx.words = now.words;
        Skyline.on = now.horizon;
        Ceiling.upright = now.upright;
    }

    private int x, y, w, column, panel, step;

    @Override
    protected void init() {
        w = Math.min(430, width - 16);
        x = (width - w) / 2;
        panel = Math.min(212, height - 4);
        step = Math.max(8, Math.min(14, (panel - 73) / 9));
        y = Math.max(4, (height - panel) / 2);
        column = (w - 34) / 2;
        int left = x + 12, right = x + 22 + column;
        toggle(left, 0, "Next step", now.tracker, "Your quest, top left.", () -> now.tracker = !now.tracker);
        toggle(left, 1, "Compass", now.compass, "Top middle. It gives way to the bar of a boss.", () -> now.compass = !now.compass);
        toggle(left, 2, "Light at the goal", now.marker, "A pillar of light where the next step is.", () -> now.marker = !now.marker);
        toggle(left, 3, "World gauge", now.gauge, "Heat, weight, attention: what each world measures.", () -> now.gauge = !now.gauge);
        toggle(left, 4, "Names of places", now.names, "Written across the sky when you arrive.", () -> now.names = !now.names);
        toggle(left, 5, "Hints", now.hints, "Small notes, each of them once. Switching them on tells you everything again.", () -> {
            now.hints = !now.hints;
            if (now.hints) now.told.clear();
        });
        toggle(left, 6, "Combo marks", now.combo, "Three small marks above the crosshair. The third hit is the heavy one.", () -> now.combo = !now.combo);
        toggle(left, 7, "Damage numbers", now.hitNumbers, "How much damage your hits do.", () -> now.hitNumbers = !now.hitNumbers);
        // This one belongs to the save, like the difficulty.
        if (minecraft.level != null && DifficultyScreen.may(minecraft)) {
            boolean on = !Facts.client.getOrDefault(UiSystem.EVENTS, "on").equals("off");
            toggle(left, 8, "Visitors", on, "Raids, the fair, hunts and rare weather, for everybody in this world. All of them ask first.", () -> {
                Facts.client.put(UiSystem.EVENTS, on ? "off" : "on");
                if (ClientPlayNetworking.canSend(UiSystem.Ask.TYPE)) ClientPlayNetworking.send(new UiSystem.Ask("events", on ? "off" : "on"));
            });
        }
        toggle(right, 0, "Larger talk", now.largeTalk, "What people say, and what you can answer.", () -> now.largeTalk = !now.largeTalk);
        toggle(right, 1, "Press, don't hold", now.toggle, "One press sneaks, sprints, draws a bow or raises a shield, the next one ends it.", () -> {
            now.toggle = !now.toggle;
            minecraft.options.toggleCrouch().set(now.toggle);
            minecraft.options.toggleSprint().set(now.toggle);
            minecraft.options.save();
        });
        toggle(right, 2, "Less flashing", now.calm, "Flashes become faint, nothing pulses, nothing stops for a hit.", () -> now.calm = !now.calm);
        toggle(right, 3, "No camera shake", now.still, "The picture stays still, whatever falls down. Strange weather holds still too, and doesn't push.", () -> now.still = !now.still);
        toggle(right, 4, "Picture stays upright", now.upright, "On ceilings the picture doesn't turn over. You hang, the world doesn't.", () -> now.upright = !now.upright);
        toggle(right, 5, "Clear warnings", now.clearWarnings, "Danger on the ground gets a white rim and is orange, safe ground is blue. For colour-blind eyes, or tired ones.", () -> now.clearWarnings = !now.clearWarnings);
        toggle(right, 6, "Low health warning", now.lowHealth, "A red edge when it gets serious.", () -> now.lowHealth = !now.lowHealth);
        toggle(right, 7, "BONK!", now.words, "The big words in the world.", () -> now.words = !now.words);
        toggle(right, 8, "Far land", now.horizon, "Hills and towers beyond the view distance. Off saves some work on slow computers.", () -> now.horizon = !now.horizon);
        int foot = y + 35 + 9 * step;
        addRenderableWidget(Paper.button("Size: " + (now.size < 0 ? "small" : now.size > 0 ? "large" : "normal"), left, foot, column, 16, () -> set(() -> now.size = now.size > 0 ? -1 : now.size + 1)));
        if (minecraft.level != null) addRenderableWidget(Paper.button("sword", "Difficulty: " + DifficultyScreen.current().label, "How hard this world is, for everybody in it.", right, foot, column, 16, () -> minecraft.setScreen(new DifficultyScreen(this))));
        addRenderableWidget(Paper.button("Done", x + w / 2 - 45, foot + 24, 90, 18, this::onClose));
    }

    private void toggle(int tx, int row, String name, boolean on, String hint, Runnable change) {
        addRenderableWidget(new Tick(tx, y + 31 + row * step, column, Math.min(14, step), name, on, hint, () -> set(change)));
    }

    /** A box to tick, with its name behind it. */
    private static final class Tick extends Button {
        private final boolean on;

        Tick(int x, int y, int w, int h, String name, boolean on, String hint, Runnable press) {
            super(x, y, w, h, Component.literal(name), b -> press.run(), s -> Component.literal(name + (on ? ", on" : ", off")));
            this.on = on;
            setTooltip(Tooltip.create(Component.literal(hint)));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            if (isHoveredOrFocused()) g.fill(getX(), getY(), getX() + width, getY() + height, 0x1C2F5D8C);
            Paper.sprite(g, "field", getX() + 2, getY() + 2, 12, 12);
            if (on) Paper.icon(g, "check", getX() + 2, getY(), 14, 0xFFFFFFFF);
            Paper.line(g, getMessage().getString(), getX() + 20, getY() + 4, width - 22, on ? Paper.INK : Paper.FAINT);
        }
    }

    private void set(Runnable change) {
        change.run();
        save();
        apply();
        rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        if (minecraft.level == null) Paper.sheet(g, 0, 0, width, height, 0, 0);
        else Paper.dim(g);
        Paper.panel(g, x, y, w, panel);
        Paper.title(g, "Settings of the worlds", width / 2, y + 13);
        g.fill(x + 12, y + 27, x + w - 12, y + 28, 0x602F5D8C);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return parent == null || parent.isPauseScreen();
    }
}
