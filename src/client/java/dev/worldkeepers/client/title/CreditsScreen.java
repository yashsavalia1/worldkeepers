package dev.worldkeepers.client.title;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Sounds;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Labels of the museum roll by. One look per ending: on cords, in fresh earth, tied to lamps, on a slate. */
public final class CreditsScreen extends Screen {
    private static final class Label {
        final String head, body;
        int y, h;
        float light;

        Label(String head, String body) {
            this.head = head;
            this.body = body;
        }
    }

    private static final int WIDE = 210, QUIET = 150;
    /** What a world looks like afterwards: kept, freed, shared. */
    private static final Map<String, String[]> WORLDS = Map.of(
            "buried_sun", new String[]{"Every street is lit. Pell knocks on a pipe, puts her ear to it, and waits.", "A dark city with a hundred small fires. A coat hangs up to dry.", "Children on six streets look up at the same moment."},
            "last_migration", new String[]{"Eight lamps walk along a ridge. One lamp burns on a tower.", "Chimney smoke. A cook feeds his mother on her own doorstep.", "Half the windows are lit. Someone wipes a slate and writes the next name."},
            "sleeping_kingdom", new String[]{"A chair at a window, with a matron's cap in it.", "Sunrise on rubble. A table laid for two, one man at it.", "Two people pass a lamp in a doorway."},
            "bone_orchard", new String[]{"Ribs in full leaf. A girl on a crate stirs a pot.", "Wheat on black soil. A woman holds a ribbon.", "A fire, a story, somebody correcting it."},
            "borrowed_moon", new String[]{"A cow on a new square of grass, looking surprised.", "An iron ring with lights in it. A clerk with an empty desk.", "A signature book, with a pen on a string."},
            "seventh_expedition", new String[]{"Six old people at six wheels.", "A letterbox, open, with a note in it.", "One table, one rota, six hats, an argument."},
            "false_heaven", new String[]{"Scaffolding. A woman counts small socks.", "An empty bench with a white coat over it.", "One street is busy, and a bell is about to ring."},
            "museum", new String[]{"A lit desk. She does not look up.", "A bricked-up corridor. She is asleep in a chair.", "Muddy boots, soup, a full sign-in book."},
            "workshop", new String[]{"Chalk on the cellar door, and Jot in front of it.", "Open drawers, a postcard.", "A table that is too short."});
    private static final Map<String, String[][]> AFTER = Map.of(
            "inherit", new String[][]{{"The chair", "Somebody sits in it again. The lamps burn steady."}, {"The roads", "People go home, one after another, on roads that hold."}, {"Tolly Rule", "Back in the shop, happy. She shows everybody the map with the building on it."}, {"Inch", "Asleep on the step."}, {"The Curator", "Her coat is gone from the hook. She stopped at the inn for a moment and did not know why."}, {"The night sky", "One lamp, very bright."}},
            "release", new String[][]{{"The door", "Everyone you ever did something for walked through it."}, {"The hands", "They set the city down as carefully as a cup, and opened."}, {"Tolly Rule", "Draws the first map of a new valley. Remembers everything."}, {"Inch", "A young dog who knows you."}, {"The museum", "A ruin with a door. Children play in it."}, {"The night sky", "Stars nobody has named. You may."}},
            "destroy", new String[][]{{"The chair", "Only wood, in the end."}, {"The nine knots", "String."}, {"Tolly Rule", "Keeps the shop. She does not go near the well any more."}, {"Inch", "Very old. He went to sleep that night, and that was all."}, {"The museum", "Staff leave the doors open."}, {"The night sky", "Nine faint lamps, drifting."}},
            "complete", new String[][]{{"Monday, ovens", "Oda Brenn"}, {"Tuesday, tides", "Hale One"}, {"Wednesday, sleep", "Mabel Lamb"}, {"Thursday, roads", "Gerda of Drum Hill"}, {"Friday, names", "Medlar Boyce"}, {"Saturday, nerve", "Tib, after asking everybody"}, {"Sunday, new things", "Hopestill Wray, and Jot"}, {"Any day, what is coming", "Nettie Odel"}, {"Tolly Rule", "Teaches measuring. Forgets names, because she is sixty."}, {"Inch", "Gets up every morning."}});
    private static final Map<String, String[]> LAST = Map.of("inherit", new String[]{"Keeper", "\"I'm so sorry. What was your name again?\""}, "release", new String[]{"Morning", "A bird sings. Nobody knows which one."},
            "destroy", new String[]{"Ten worlds", "All of them hum the tune, each at its own speed. Each finishes alone."}, "complete", new String[]{"String", "\"Was importent.\""});

    private final String ending;
    private final JsonObject facts;
    private final Screen parent;
    private final List<Label> labels = new ArrayList<>();
    private float at, before, time;
    private int total, quiet, age;
    private boolean fast, playing;

    /** json as sent by UiSystem.ending. parent is null when opened in the world. */
    public CreditsScreen(JsonObject json, Screen parent) {
        super(Component.literal("Credits"));
        String id = Content.str(json, "id", "inherit");
        ending = AFTER.containsKey(id) ? id : "inherit";
        facts = json;
        this.parent = parent;
    }

    private void write() {
        labels.clear();
        labels.add(new Label("Worldkeepers", Gallery.NAMES.get(ending)));
        for (String[] a : AFTER.get(ending)) labels.add(new Label(a[0], a[1]));
        for (String ns : Content.namespaces()) {
            String[] texts = WORLDS.get(ns);
            if (texts == null || !facts.has("days")) continue;
            int kind = List.of("keep", "free", "share").indexOf(Facts.client.getOrDefault(ns + ":resolution", ""));
            labels.add(new Label(Content.str(Content.world(ns), "name", ns), kind < 0 ? "Not yet met." : texts[kind]));
        }
        if (facts.has("days")) {
            labels.add(new Label(Content.str(facts, "name", "You"), "was here for " + n("days", "day") + "."));
            labels.add(new Label(n("distance", "metre"), "on foot, on horses, in boats, and some of it falling."));
            labels.add(new Label(count(Content.list(StoryClient.state, "bosses").size(), "great one"), "faced. " + count(dev.worldkeepers.client.ui.UiClient.met().size(), "person").replace("persons", "people") + " met. " + n("kills", "creature") + " sent off."));
            labels.add(new Label(n("meals", "meal"), "eaten. Got up again " + n("deaths", "time") + "."));
        }
        FabricLoader.getInstance().getModContainer(Worldkeepers.ID).ifPresent(m -> m.getMetadata().getAuthors().forEach(p -> labels.add(new Label("Made by", p.getName()))));
        labels.add(new Label("Standing on", "Minecraft by Mojang Studios. Fabric by its contributors. Neither made nor approved this."));
        labels.add(new Label("And you", "for finishing something."));
        labels.add(new Label(ending.equals("inherit") ? Content.str(facts, "name", "You") : LAST.get(ending)[0], ending.equals("inherit") ? "Keeper" : LAST.get(ending)[1]));
        int y = 0;
        for (Label l : labels) {
            l.y = y;
            l.h = 30 + Paper.height(l.body, WIDE - 28);
            y += l.h + 34;
        }
        total = y;
    }

    @Override
    protected void init() {
        write();
        if (playing) return;
        playing = true;
        var theme = Sounds.get("music.title").getLocation();
        if (theme.getPath().contains("title")) ClientFx.music(theme.toString());
    }

    @Override
    public void tick() {
        age++;
        before = at;
        at += fast ? 7 : .85f;
        // On the chair the cord keeps ringing, and somebody has to answer.
        if (ending.equals("inherit") && age % 90 == 0 && quiet == 0) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BELL_BLOCK, 1.3f, .25f));
        for (Label l : labels) {
            if (l.light > 0) l.light = Math.min(1, l.light + .08f);
        }
        if (at > total + height * .75f && ++quiet > QUIET) onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        switch (ending) {
            case "release" -> {
                g.fillGradient(0, 0, width, height, 0xFFAFD9E2, 0xFFF9E7BD);
                Paper.glow(g, width * .8f, height * .3f, 90, 0x90FFF3C8);
                g.fillGradient(0, height - 46, width, height, 0xFF8B6A48, 0xFF4F3926);
                for (int i = 0; i < width; i += 7) g.fill(i, height - 46 - i * 13 % 5, i + 1, height - 45, 0xFF6F9B4A);
            }
            case "destroy" -> {
                g.fillGradient(0, 0, width, height, 0xFF0A1024, 0xFF24345A);
                for (int i = 0; i < 90; i++) g.fill(i * 7919 % width, i * 104729 % height, i * 7919 % width + 1, i * 104729 % height + 1, 60 + (int) (60 * Math.sin(time * .05 + i)) << 24 | 0xDCE8FF);
            }
            case "complete" -> {
                g.fill(0, 0, width, height, 0xFF6B4A2E);
                g.fillGradient(8, 8, width - 8, height - 8, 0xFF33423F, 0xFF2A3634);
                for (int i = 0; i < 14; i++) g.fill(8 + i * 97 % (width - 60), 20 + i * 53 % (height - 40), 48 + i * 97 % (width - 60), 21 + i * 53 % (height - 40), 0x0EFFFFFF);
            }
            default -> {
                g.fillGradient(0, 0, width, height, 0xFF17131D, 0xFF443029);
                for (int i = 0; i < 10; i++) {
                    float x = width * (i + .5f) / 10, y = 22 + i * 7 % 3 * 9;
                    g.fill((int) x, 0, (int) x + 1, (int) y, 0x80C8973F);
                    Paper.glow(g, x, y + 6, 26, 0x58FFC95C);
                    Paper.icon(g, "lamp", x - 7, y, 14, 0xFFFFFFFF);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        time = age + partial;
        renderBackground(g, mx, my, partial);
        float shift = Mth.lerp(partial, before, at);
        for (int i = 0; i < labels.size(); i++) {
            Label l = labels.get(i);
            float y = height + l.y - shift;
            if (y > -l.h - 40 && y < height + 10) label(g, l, i, y);
        }
        if (quiet > 0) quiet(g, partial);
        List<String> help = ending.equals("inherit") ? List.of("Space: answer", "Down: faster", "Esc: skip") : List.of("Space: faster", "Esc: skip");
        if (age < 240) g.fill(width - help.stream().mapToInt(font::width).max().orElse(0) - 18, height - 13 - help.size() * 11, width - 10, height - 9, 0xE0141A22);
        for (int i = 0; i < help.size() && age < 240; i++) g.drawString(font, help.get(i), width - font.width(help.get(i)) - 14, height - 10 - (help.size() - i) * 11, 0xB0FFFFFF, true);
    }

    private void label(GuiGraphics g, Label l, int i, float y) {
        float x = (width - WIDE) / 2f, scale = 1;
        if (ending.equals("destroy")) {
            scale = Mth.clamp(.65f + .4f * y / height, .65f, 1);
            x += (float) Math.sin(time * .012 + i * 2.2) * width * .1f;
        }
        g.pose().pushPose();
        g.pose().translate(x + WIDE * (1 - scale) / 2, y, 0);
        g.pose().scale(scale, scale, 1);
        int head = Paper.INK, body = 0xFF4A463E;
        switch (ending) {
            case "release" -> {
                g.fill(WIDE / 2 - 2, l.h - 4, WIDE / 2 + 3, l.h + 22, 0xFF8A6B4A);
                float grow = Mth.clamp((height - y) / height * 1.6f, .1f, 1) * 22;
                Paper.icon(g, "tree", WIDE + 8, l.h - grow, grow, 0xFFFFFFFF);
                Paper.slip(g, 0, 0, WIDE, l.h, 1);
            }
            case "destroy" -> {
                boolean flicker = i % 4 == 2;
                g.fill(WIDE / 2, -10, WIDE / 2 + 1, 2, 0xB0C9DCEB);
                Paper.glow(g, WIDE / 2f, -18, 26, (int) (110 * (flicker ? .5 + .5 * Math.sin(time * .6) : 1)) << 24 | 0xFFD98A);
                Paper.icon(g, "lamp", WIDE / 2f - 8, -26, 16, 0xFFFFFFFF);
                Paper.slip(g, 0, 0, WIDE, l.h, .93f);
            }
            case "complete" -> {
                head = 0xFFFFFFFF;
                body = 0xFFD5DFDA;
                g.fill(6, l.h + 8, WIDE - 6, l.h + 9, 0x40FFFFFF);
            }
            default -> {
                g.fill(WIDE / 2, -34, WIDE / 2 + 1, 2, 0xC0C8973F);
                Paper.slip(g, 0, 0, WIDE, l.h, .7f + .3f * l.light);
                if (l.light > 0) Paper.glow(g, WIDE / 2f, l.h / 2f, 90 * l.light, 0x38FFD98A);
            }
        }
        float size = Math.min(11, 11 * (WIDE - 24) / Math.max(1, Paper.lettersWidth(l.head, 11)));
        Paper.letters(g, l.head, 13, 10, size, head);
        Paper.text(g, l.body, 14, 26, WIDE - 28, body);
        g.pose().popPose();
    }

    private void quiet(GuiGraphics g, float partial) {
        float t = quiet + partial, in = Mth.clamp(t / 30, 0, 1), out = Mth.clamp((QUIET - t) / 25, 0, 1);
        g.fill(0, 0, width, height, (int) (in * 255) << 24 | 0x15171B);
        String line = LAST.get(ending)[1];
        int a = Math.max(8, (int) (Mth.clamp((t - 25) / 25, 0, 1) * out * 255));
        Paper.text(g, line, Math.max(8, (width - Math.min(width - 16, Math.max(40, font.width(line)))) / 2), height / 2 - 4, Math.max(40, width - 16), a << 24 | 0xEFE9DC);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE && ending.equals("inherit")) {
            for (Label l : labels) {
                float y = height + l.y - at;
                if (y < 10 || y > height * .8f || l.light > 0) continue;
                l.light = .05f;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), .8f + .06f * (labels.indexOf(l) % 7), .7f));
                break;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_DOWN) fast = true;
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_DOWN) fast = false;
        return super.keyReleased(key, scan, modifiers);
    }

    private String n(String key, String unit) {
        return count((long) Content.num(facts, key, 0), unit);
    }

    private static String count(long n, String unit) {
        return String.format(java.util.Locale.ROOT, "%,d", n) + " " + unit + (n == 1 ? "" : "s");
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        ClientFx.music("");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** For pictures: some way into the roll. */
    static CreditsScreen at(String ending, float at) {
        JsonObject o = com.google.gson.JsonParser.parseString("{name:'Dev',days:41,distance:81240,meals:96,deaths:12,kills:733}").getAsJsonObject();
        o.addProperty("id", ending);
        CreditsScreen s = new CreditsScreen(o, null);
        s.at = s.before = at;
        s.age = 100;
        return s;
    }
}
