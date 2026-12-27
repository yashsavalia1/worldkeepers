package dev.worldkeepers.client.economy.gacha;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.gacha.GachaNet;
import dev.worldkeepers.economy.gacha.Reveal;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The four banners, and the show at the machine when somebody has pulled. */
final class GachaScreen extends Screen {
    private static final int W = 312, H = 218, WEAPON = 3;
    private static final String[] NAMES = {"white", "green", "blue", "purple", "gold"};
    /** For letters on paper: the lights, darker. */
    private static final int[] INKS = {0xFF857E71, 0xFF4E7D3A, 0xFF2F5D8C, 0xFF7A4A9C, 0xFF9A7223};
    private static int banner;

    private final JsonObject coins = Design.section("coins");
    private final Set<Integer> held = new HashSet<>();
    private final List<SoundInstance> playing = new ArrayList<>();
    private GachaNet.Show now;
    /** Null while one only looks at the banners. */
    private @Nullable Stage stage;
    /** Null when there is no machine to look at. Then the show plays in a picture. */
    private @Nullable Eye eye;
    private @Nullable CameraType camera;
    private boolean gui, quiet;
    private Vec3 stood = Vec3.ZERO;
    private float health;
    private int time;
    /** For pictures: the time stands still. */
    private boolean frozen;

    GachaScreen(GachaNet.Show m) {
        super(Component.literal(Content.list(Content.obj(Design.section("coins"), "lucky"), m.head().ns()).get(0).getAsString()));
        now = m;
    }

    static GachaScreen at(GachaNet.Show m, int time, boolean picture) {
        GachaScreen s = new GachaScreen(m);
        s.minecraft = Minecraft.getInstance();
        banner = WEAPON;
        s.begin(m, picture);
        s.time = time;
        s.frozen = true;
        return s;
    }

    void to(int time) {
        this.time = time;
    }

    static GachaScreen menu(GachaNet.Show m, int at) {
        banner = at;
        return new GachaScreen(m);
    }

    void take(GachaNet.Show m) {
        begin(m, false);
        rebuildWidgets();
    }

    static void start(GachaNet.Show m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof GachaScreen s) {
            s.take(m);
            return;
        }
        GachaScreen s = new GachaScreen(m);
        mc.setScreen(s);
        if (!m.capsules().isEmpty()) s.take(m);
    }

    // ---- the show: begin and end

    private void begin(GachaNet.Show m, boolean picture) {
        leave();
        now = m;
        time = 0;
        Minecraft mc = Minecraft.getInstance();
        if (m.capsules().isEmpty() || mc.player == null) return;
        eye = picture ? null : Eye.find(m.head().at());
        float[] from = {.1f, 1.5f, 3.6f, 0, 1.3f, 0};
        if (eye != null) {
            Vec3 head = mc.player.getEyePosition();
            float[] a = eye.stage(head), b = eye.stage(head.add(mc.player.getLookAngle().scale(3)));
            from = new float[]{a[0], a[1], a[2], b[0], b[1], b[2]};
        }
        stage = new Stage(m.capsules(), UiOptions.now.calm, from);
        stood = mc.player.position();
        health = mc.player.getHealth();
        if (eye == null) return;
        eye.path = () -> stage == null ? new float[]{0, 1, 2, 0, 1, 0} : stage.camera(clock(), wide((float) mc.getWindow().getWidth() / mc.getWindow().getHeight(), mc.options.fov().get()));
        camera = mc.options.getCameraType();
        gui = mc.options.hideGui;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.hideGui = true;
        mc.setCameraEntity(eye);
    }

    /** Gives back everything the show has borrowed. */
    private void leave() {
        Minecraft mc = Minecraft.getInstance();
        if (quiet) mc.getSoundManager().resume();
        quiet = false;
        if (eye != null) {
            if (mc.getCameraEntity() == eye && mc.player != null) mc.setCameraEntity(mc.player);
            mc.options.hideGui = gui;
            if (camera != null) mc.options.setCameraType(camera);
        }
        eye = null;
        stage = null;
        held.clear();
    }

    @Override
    public void removed() {
        leave();
        hush();
    }

    private static float wide(float aspect, double fov) {
        return (float) (Math.max(1, 1.55 / aspect) * Math.tan(Math.toRadians(35)) / Math.tan(Math.toRadians(Mth.clamp(fov, 40, 110) / 2)));
    }

    private float clock() {
        return time + (frozen ? 0 : Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
    }

    private boolean over() {
        return stage == null || time >= stage.end;
    }

    /** One press goes to the result, the next one back to the banners. */
    void press() {
        if (stage == null || time < 5) return;
        if (!over()) {
            hush();
            time = stage.end;
            if (quiet) minecraft.getSoundManager().resume();
            quiet = false;
            rebuildWidgets();
        } else {
            leave();
            rebuildWidgets();
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (stage == null) return super.keyPressed(key, scan, mods);
        // Keys one still holds from walking repeat by themselves and do not count.
        if (held.add(key)) press();
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        held.remove(key);
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (stage == null) return super.mouseClicked(x, y, button);
        press();
        return true;
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (stage == null || frozen || mc.player == null) return;
        if (mc.player.getHealth() < health - .01f || mc.player.isDeadOrDying() || mc.player.position().distanceToSqr(stood) > 2.3 || eye != null && eye.level() != mc.level) {
            mc.player.displayClientMessage(Component.literal(stage.capsules.size() == 1 ? "Your prize is in your bag." : "Your prizes are in your bag."), true);
            onClose();
            return;
        }
        health = Math.max(health, mc.player.getHealth());
        time++;
        sounds();
        if (time == stage.end) rebuildWidgets();
    }

    private void sound(String name, float volume) {
        SoundInstance s = SimpleSoundInstance.forUI(Sounds.get("sfx.gacha_" + name), 1, volume);
        playing.add(s);
        Minecraft.getInstance().getSoundManager().play(s);
    }

    private void hush() {
        playing.forEach(Minecraft.getInstance().getSoundManager()::stop);
        playing.clear();
    }

    private void sounds() {
        List<Integer> lights = stage.lights;
        int n = lights.size(), last = n - 1;
        if (time == 1) sound("lever", .9f);
        if (time == Reveal.WHIRL) sound(n == 1 ? "whirl" : "whirl_long", .9f);
        if (n > 1 && time == Reveal.front(lights)) sound("roll", .8f);
        for (int i = 0; i < n; i++) {
            int l = lights.get(i), s = Reveal.shows(lights, i), b = Reveal.bangs(lights, i);
            boolean big = i == last;
            if (time == Reveal.drops(i)) sound("drop", n == 1 ? .9f : .45f);
            if (time == Reveal.drops(i) + 7) sound("roll", n == 1 ? .9f : .4f);
            if (time == b) {
                if (quiet) Minecraft.getInstance().getSoundManager().resume();
                quiet = false;
                sound("burst_" + NAMES[l], big ? 1 : .6f);
                if (big && l >= 3 && !stage.calm) ClientFx.shake(l == 4 ? 1.1f : .6f, l == 4 ? 12 : 8);
            }
            if (!big) continue;
            if (l == Reveal.GOLD) {
                if (time == s) {
                    // Music, wind and voices hold their breath until it opens.
                    Minecraft.getInstance().getSoundManager().pause();
                    quiet = true;
                }
                if (time == b - 28) {
                    sound("drums", 1);
                    sound("swell_gold", .9f);
                }
                if (time == b + 3) sound("fanfare", 1);
                if (time == b + Stage.SWING + 3 && stage.swings()) sound("swing", .9f);
            } else if (time == b - new int[]{6, 9, 17, 25}[l]) sound("swell_" + NAMES[l], 1);
            if (l == 1 && time == s + 2 || l == 2 && (time == s + 1 || time == s + 10) || l == 3 && (time == s + 4 || time == s + 12 || time == s + 19)) sound("shake", .8f);
        }
    }

    // ---- the show: pictures

    /** Called when the world stands. */
    void world(WorldRenderContext ctx) {
        if (stage == null || eye == null || minecraft.getCameraEntity() != eye || ctx.matrixStack() == null) return;
        float t = clock();
        stage.render(eye.view(ctx.matrixStack().last().pose(), ctx.camera().getPosition()), eye.path.get(), t, eye.light(), false);
    }

    /** The same show in a window of the menu, with its own tent. */
    private void picture(GuiGraphics g, int x, int y, int w, int h) {
        g.flush();
        double k = minecraft.getWindow().getGuiScale();
        int px = (int) (x * k), py = (int) (minecraft.getWindow().getHeight() - (y + h) * k), pw = (int) (w * k), ph = (int) (h * k);
        float aspect = (float) w / h;
        float[] c = stage.camera(clock(), wide(aspect, 70));
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setPerspective((float) Math.toRadians(70), aspect, .05f, 60), VertexSorting.DISTANCE_TO_ORIGIN);
        var model = RenderSystem.getModelViewStack();
        model.pushMatrix();
        model.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.viewport(px, py, pw, ph);
        RenderSystem.enableScissor(px, py, pw, ph);
        RenderSystem.clear(256, Minecraft.ON_OSX);
        stage.render(new Matrix4f().setLookAt(c[0], c[1], c[2], c[3], c[4], c[5], 0, 1, 0), c, clock(), .95f, true);
        RenderSystem.clear(256, Minecraft.ON_OSX);
        RenderSystem.disableScissor();
        RenderSystem.viewport(0, 0, minecraft.getWindow().getWidth(), minecraft.getWindow().getHeight());
        model.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        Lighting.setupFor3DItems();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    /** What is written over the show. The window is x, y, w, h. */
    private void words(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        float t = clock();
        int i = stage.now(t), n = stage.lights.size(), l = stage.lights.get(i);
        boolean big = i == n - 1;
        GachaNet.Capsule c = stage.capsules.get(i);
        float since = t - Reveal.bangs(stage.lights, i);
        if (since >= 0) {
            if (big && l >= 3 && since < 5 && !stage.calm) g.fill(x, y, x + w, y + h, (int) (115 * (1 - since / 5)) << 24 | Stage.LIGHT[l]);
            float in = Mth.clamp(since / 3, 0, 1), pop = 1 + .7f * (1 - in) * (1 - in);
            if (big && l > 1) {
                String word = rarity(c) + "!";
                float size = h * (.05f + .011f * l) * pop, wide = Paper.lettersWidth(word, size);
                g.pose().pushPose();
                g.pose().translate(x + w / 2f, y + h * .13f, 50);
                g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-3));
                for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {1, 2}, {2, 2}}) Paper.letters(g, word, -wide / 2 + o[0] * 1.3f, -size / 2 + o[1] * 1.3f, size, (int) (255 * in) << 24 | 0x2B2A28);
                Paper.letters(g, word, -wide / 2, -size / 2, size, (int) (255 * in) << 24 | Stage.LIGHT[l]);
                g.pose().popPose();
            }
            if (since > 2) {
                String name = name(c.name(), c.items());
                // Written for a window 270 high, so it is as large on every screen.
                float k = Math.max(.7f, h / 270f), in2 = Mth.clamp((since - 2) / 4, 0, 1);
                int wide = Math.min((int) (w / k) - 24, Math.max(80, (int) Paper.lettersWidth(name, 10) + 30));
                g.pose().pushPose();
                g.pose().translate(x + w / 2f, y + h * .845f, 60);
                g.pose().scale(k * (.6f + .4f * in2), k * (.6f + .4f * in2), 1);
                Paper.panel(g, -wide / 2, -13, wide, 26);
                float width = Math.min(Paper.lettersWidth(name, 10), wide - 16);
                Paper.fitted(g, name, -width / 2, -5, 10, wide - 16, INKS[l]);
                g.pose().popPose();
            }
            if (over() && n == 1 && !c.items().isEmpty() && Math.abs(mx - x - w / 2) < h / 7 && Math.abs(my - y - h * .44f) < h / 6f) tip(g, name(c.name(), c.items()), c.items(), mx, my);
        }
        if (time < 5) return;
        String hint = over() ? "Click to go on" : "Any key: skip";
        float k = Math.max(.7f, h / 360f);
        g.pose().pushPose();
        g.pose().translate(x + w - (font.width(hint) + 6) * k, y + h - 13 * k, 60);
        g.pose().scale(k, k, 1);
        g.drawString(font, hint, 0, 0, 0xC0FFFFFF, true);
        g.pose().popPose();
    }

    private String rarity(GachaNet.Capsule c) {
        return Content.list(plan(banner), "rows").get(c.rarity()).getAsJsonArray().get(0).getAsString();
    }

    /** All ten on one sheet. */
    private void result(GuiGraphics g, int mx, int my) {
        int w = 306, h = 178, x = (width - w) / 2, y = (height - h) / 2, cw = 58, ch = 72;
        Paper.panel(g, x, y, w, h);
        Paper.title(g, "All ten", width / 2, y + 9);
        GachaNet.Capsule over = null;
        for (int i = 0; i < now.capsules().size(); i++) {
            GachaNet.Capsule c = now.capsules().get(i);
            int cx = x + 8 + i % 5 * cw, cy = y + 24 + i / 5 * ch, l = c.light();
            g.fill(cx + 1, cy + 1, cx + cw - 1, cy + ch - 2, Paper.WHITE);
            g.fill(cx + 1, cy + 1, cx + cw - 1, cy + 4, 0xFF000000 | Stage.LIGHT[l]);
            g.renderOutline(cx + 1, cy + 1, cw - 2, ch - 3, l == 0 ? 0xFFC9C1B0 : INKS[l]);
            if (l > 1) Paper.glow(g, cx + cw / 2f, cy + 26, 22, 0x70000000 | Stage.LIGHT[l]);
            item(g, c.items(), cx + cw / 2, cy + 25, 2);
            Paper.centered(g, name(c.name(), c.items()), cx + 4, cy + ch - 21, cw - 8, Paper.INK);
            if (mx >= cx && mx < cx + cw && my >= cy && my < cy + ch) over = c;
        }
        if (over != null && !over.items().isEmpty()) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            tip(g, name(over.name(), over.items()), over.items(), mx, my);
            g.pose().popPose();
        }
    }

    // ---- the banners

    private int x() {
        return (width - W) / 2;
    }

    private int y() {
        return (height - H) / 2;
    }

    private GachaNet.Banner at() {
        return now.banners().get(banner);
    }

    private JsonObject plan(int i) {
        return Content.objects(Content.obj(Design.section("gacha"), now.head().ns()), "banners").get(i);
    }

    private @Nullable GachaNet.Big picked() {
        return at().big().stream().filter(b -> b.key().equals(at().pick())).findFirst().orElse(at().big().isEmpty() ? null : at().big().getFirst());
    }

    private int light(int row) {
        String r = Content.list(plan(banner), "rows").get(row).getAsJsonArray().get(0).getAsString();
        return Math.max(0, List.of(NAMES).indexOf(Content.str(Content.obj(coins, "light"), r, "")));
    }

    @Override
    protected void init() {
        int x = x(), y = y();
        banner = Math.min(banner, now.banners().size() - 1);
        if (stage != null) return;
        int tabs = now.banners().size(), w = (W - 16) / tabs;
        for (int i = 0; i < tabs; i++) {
            int n = i;
            addRenderableWidget(Paper.tab(Content.str(plan(i), "name", "").replace(" Banner", ""), x + 8 + i * w, y + 25, w - 3, 18, () -> banner == n, () -> {
                banner = n;
                rebuildWidgets();
            }));
        }
        if (at().big().size() > 1) for (int d : new int[]{-1, 1}) addRenderableWidget(Paper.button(d < 0 ? "<" : ">", d < 0 ? x + 8 : x + 96, y + 77, 14, 20, () -> pick(d)));
        int ten = Content.integer(coins, "ten", 10), free = banner == WEAPON ? now.head().free() : 0;
        long price = Content.integer(plan(banner), "price", 0);
        for (int n : new int[]{1, ten}) {
            int paid = Math.max(0, n - free);
            String label = n == 1 ? free > 0 ? "Free pull (" + free + " left)" : "Pull once: " + Marks.text(price) : paid == 0 ? n + " free pulls" : paid < n ? "Pull " + n + ", " + free + " free: " + Marks.text(paid * price) : "Pull " + n + " times: " + Marks.text(n * price);
            Button b = addRenderableWidget(Paper.button(label, n == 1 ? x + 8 : x + W / 2 + 2, y + H - 29, W / 2 - 10, 20, () -> send(n)));
            b.active = now.head().marks() >= paid * price;
        }
    }

    private void pick(int d) {
        List<GachaNet.Big> all = at().big();
        String key = all.get(Math.floorMod(all.indexOf(picked()) + d, all.size())).key();
        List<GachaNet.Banner> banners = new ArrayList<>(now.banners());
        banners.set(banner, new GachaNet.Banner(at().left(), at().sure(), key, all));
        now = new GachaNet.Show(now.head(), banners, List.of());
        ClientPlayNetworking.send(new GachaNet.Pull(banner, 0, key));
    }

    void send(int n) {
        children().forEach(c -> {
            if (c instanceof Button b) b.active = false;
        });
        ClientPlayNetworking.send(new GachaNet.Pull(banner, n, at().pick()));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        if (stage != null) return;
        Paper.dim(g);
        Paper.panel(g, x(), y(), W, H);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (stage == null) {
            super.render(g, mx, my, partial);
            machine(g, mx, my);
            return;
        }
        if (over() && now.capsules().size() > 1) {
            if (eye == null) Paper.dim(g);
            result(g, mx, my);
            return;
        }
        if (eye != null) {
            words(g, 0, 0, width, height, mx, my);
            return;
        }
        int w = Math.min(width - 24, (height - 24) * 16 / 9) * 9 / 10, h = w * 9 / 16, x = (width - w) / 2, y = (height - h) / 2;
        Paper.dim(g);
        Paper.panel(g, x - 6, y - 6, w + 12, h + 12);
        picture(g, x, y, w, h);
        words(g, x, y, w, h, mx, my);
    }

    private void machine(GuiGraphics g, int mx, int my) {
        int x = x(), y = y();
        GachaNet.Big big = picked();
        String have = "You have " + Marks.text(now.head().marks());
        Paper.letters(g, title.getString(), x + 9, y + 9, 10, Paper.INK);
        Paper.line(g, have, Math.max(x + 130, x + W - 9 - font.width(have)), y + 11, Math.min(W - 139, font.width(have)), Paper.INK);
        int px = x + 24, py = y + 50, size = 70;
        if (big == null) {
            Paper.text(g, Keeper.local.getString("class").isEmpty() ? "Pick your class first. Then this banner has special weapons for you." : "You have every special weapon you can win here. New ones come with the next world.", x + 10, y + 56, 98, Paper.INK);
        } else {
            int l = light(big.rarity());
            String name = name(big.name(), big.items());
            g.fill(px, py, px + size, py + size, Paper.WHITE);
            sun(g, px + size / 2f, py + size / 2f, size / 2f, l);
            g.renderOutline(px, py, size, size, INKS[l]);
            item(g, big.items(), px + size / 2, py + size / 2, 3);
            Paper.centered(g, "Your big prize", x + 8, y + 124, 102, Paper.FAINT);
            Paper.centered(g, name, x + 8, y + 136, 102, INKS[l]);
        }
        chances(g, x + 120, y + 50, W - 130, 100);
        List<Integer> left = at().left();
        JsonArray rows = Content.list(plan(banner), "rows");
        List<String> sure = new ArrayList<>();
        for (int i = 0; i < left.size(); i++) if (left.get(i) > 0) sure.add(rows.get(i).getAsJsonArray().get(0).getAsString() + (left.get(i) == 1 ? ": sure in the next pull." : ": sure within " + left.get(i) + " pulls."));
        g.fill(x + 9, y + 155, x + W - 9, y + 156, 0x602F5D8C);
        Paper.line(g, String.join("  ", sure), x + 9, y + 161, W - 18, Paper.INK);
        if (big != null && at().big().stream().filter(b -> b.rarity() == big.rarity()).count() > 1) {
            String what = rows.get(big.rarity()).getAsJsonArray().get(0).getAsString();
            Paper.line(g, at().sure() ? "The next " + what + " one is your big prize for sure." : "Half of all " + what + " ones are your big prize. If one isn't, the next one is.", x + 9, y + 173, W - 18, Paper.FAINT);
        }
        if (big != null && mx >= px && mx < px + size && my >= py && my < py + size) tip(g, name(big.name(), big.items()), big.items(), mx, my);
    }

    /** Rays in two tones behind the big prize, like on a poster of the fair. */
    private void sun(GuiGraphics g, float cx, float cy, float r, int l) {
        g.enableScissor((int) (cx - r), (int) (cy - r), (int) (cx + r), (int) (cy + r));
        for (int i = 0; i < 12; i++) {
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(i * 30 + 7));
            for (int k = 0; k < 13; k++) g.fill(k * 4, -k, k * 4 + 4, k + 1, 0x48000000 | Stage.LIGHT[l]);
            g.pose().popPose();
        }
        Paper.glow(g, cx, cy, r * .95f, 0xB0FFFFFF);
        g.disableScissor();
    }

    /** What is in the machine, and how likely. Written smaller where the words need more room. */
    private void chances(GuiGraphics g, int x, int y, int w, int h) {
        JsonArray rows = Content.list(plan(banner), "rows");
        float k = 1;
        while (k > .6f && tall(rows, (int) (w / k) - 20) * k > h) k -= .05f;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1);
        int dy = 0;
        for (int i = 0; i < rows.size(); i++) {
            JsonArray r = rows.get(i).getAsJsonArray();
            ball(g, 0, dy, light(i));
            g.drawString(font, r.get(0).getAsString() + " " + r.get(1).getAsInt() + "%", 20, dy, INKS[light(i)], false);
            dy += 9;
            for (var line : font.split(Component.literal(r.get(2).getAsString()), (int) (w / k) - 20)) {
                g.drawString(font, line, 20, dy, Paper.INK, false);
                dy += 9;
            }
            dy += 4;
        }
        g.pose().popPose();
    }

    private int tall(JsonArray rows, int w) {
        int out = 0;
        for (int i = 0; i < rows.size(); i++) out += font.split(Component.literal(rows.get(i).getAsJsonArray().get(2).getAsString()), w).size() * 9 + 13;
        return out;
    }

    /** The small capsule of the list. */
    private static void ball(GuiGraphics g, int x, int y, int l) {
        RenderSystem.enableBlend();
        g.blit(Brush.PARTS, x, y, 0, 48, 16, 16, 64, 64);
        int c = Stage.LIGHT[l];
        g.setColor((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1);
        g.blit(Brush.PARTS, x, y, 16, 48, 16, 16, 64, 64);
        g.setColor(1, 1, 1, 1);
    }

    private static String name(String name, List<ItemStack> items) {
        return !name.isEmpty() ? name : items.isEmpty() ? "Your marks back" : (items.getFirst().getCount() > 1 ? items.getFirst().getCount() + " " : "") + items.getFirst().getHoverName().getString() + (items.size() > 1 ? " and more" : "");
    }

    private void tip(GuiGraphics g, String name, List<ItemStack> items, int mx, int my) {
        if (items.size() == 1) g.renderTooltip(font, items.getFirst(), mx, my);
        else g.renderComponentTooltip(font, Stream.concat(Stream.of(Component.literal(name)), items.stream().map(s -> Component.literal(s.getCount() + " " + s.getHoverName().getString()).withColor(0xA0A0A0))).collect(Collectors.toList()), mx, my);
    }

    private void item(GuiGraphics g, List<ItemStack> items, int cx, int cy, float k) {
        if (items.isEmpty()) return;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(k, k, k);
        g.renderItem(items.getFirst(), -8, -8);
        g.pose().popPose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
