package dev.worldkeepers.client.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Somebody large on the left, what they say on paper, up to four answers. */
public final class TalkScreen extends ZoomScreen {
    private static final int LINES = 4, HEIGHT = 80, ANSWERS = 216;
    private JsonObject page;
    private List<String> lines = List.of();
    private int from, age, answersAge, hover = -1;
    private boolean sent;

    TalkScreen(JsonObject page) {
        super(Component.literal(Content.str(page, "name", "")));
        this.page = page;
    }

    boolean same(JsonObject o) {
        return Content.integer(o, "entity", -1) == Content.integer(page, "entity", -1) && Content.str(o, "npc", "").equals(Content.str(page, "npc", ""));
    }

    void page(JsonObject next) {
        page = next;
        from = age = answersAge = 0;
        sent = false;
        layout();
    }

    @Override
    protected void layout() {
        lines = font.getSplitter().splitLines(Content.str(page, "text", ""), textWidth(), Style.EMPTY).stream().map(net.minecraft.network.chat.FormattedText::getString).toList();
        from = Math.min(from, Math.max(0, lines.size() - 1) / LINES * LINES);
    }

    @Override
    protected float large() {
        return Mth.clamp(Math.min(width / 320f, height / 180f), 1, 1.5f);
    }

    private int left() {
        return Math.max(8, (width - 560) / 2);
    }

    /** Pixels for one block of the person. */
    private float size() {
        return Math.min(170, height * .5f);
    }

    private int textX() {
        return left() + (int) (size() * 1.15f) + 10;
    }

    private int textWidth() {
        return Math.max(40, width - left() - 22 - textX());
    }

    private List<String> now() {
        return lines.subList(from, Math.min(lines.size(), from + LINES));
    }

    private int length() {
        return now().stream().mapToInt(String::length).sum();
    }

    private boolean typing() {
        return age * 2 < length();
    }

    private boolean last() {
        return from + LINES >= lines.size();
    }

    private List<JsonObject> answers() {
        return Content.objects(page, "ask");
    }

    private boolean asking() {
        return !typing() && last() && !answers().isEmpty() && !sent;
    }

    @Override
    public void tick() {
        if (typing()) {
            if (age++ % 3 == 0) StoryClient.sound("voice.talk_" + (1 + (int) (Math.random() * 4)), (float) Content.num(page, "voice", 1) * (.92f + minecraft.level.random.nextFloat() * .16f), .4f);
        } else if (asking()) answersAge++;
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        int x = left(), w = width - 2 * x, y = height - HEIGHT - 6;
        g.fillGradient(0, height / 2, width + 1, height + 1, 0, 0x90000000);
        Paper.panel(g, x, y, w, HEIGHT);
        String name = Content.str(page, "name", "");
        // An arm or a stick ends where the words begin.
        g.enableScissor(0, 0, (int) ((textX() - 3) * zoom), g.guiHeight());
        person(g, x + (int) (size() * .6f), partial);
        g.disableScissor();
        Paper.named(g, name, Content.str(page, "job", ""), textX(), y + 10, textWidth());
        int left = Math.round((age + (typing() ? partial : 0)) * 2), ty = y + 26;
        for (String l : now()) {
            if (left <= 0) break;
            g.drawString(font, l.substring(0, Math.min(l.length(), left)), textX(), ty, Paper.INK, false);
            left -= l.length();
            ty += 11;
        }
        if (!typing() && !asking() && !sent && System.currentTimeMillis() / 400 % 2 == 0) g.drawString(font, last() ? "x" : ">", x + w - 13, y + HEIGHT - 15, Paper.BLUE, false);
        hover = -1;
        if (asking()) answers(g, mx, my, y - 4, partial);
    }

    private void answers(GuiGraphics g, int mx, int my, int bottom, float partial) {
        List<JsonObject> all = answers();
        int w = Math.min(ANSWERS, width - textX() - 8), y = bottom;
        for (JsonObject a : all) y -= rowHeight(a, w) + 3;
        if (y < 2) {
            // No room above: answers in one line each, over the person.
            w = width - 16;
            y = bottom;
            for (JsonObject a : all) y -= rowHeight(a, w) + 3;
        }
        for (int i = 0; i < all.size(); i++) {
            List<FormattedCharSequence> text = font.split(Component.literal(Content.str(all.get(i), "text", "")), w - 38);
            int h = rowHeight(all.get(i), w), slide = (int) (Mth.clamp(1 - (answersAge + partial - i * 2) / 5f, 0, 1) * 30), x = width - left() - w + slide;
            boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
            if (over) hover = i;
            g.fill(x, y, x + w, y + h, over ? 0xFFDCE6EE : Paper.PAPER);
            g.renderOutline(x, y, w, h, Paper.BLUE);
            g.fill(x, y, x + 14, y + h, Paper.BLUE);
            g.drawString(font, String.valueOf(i + 1), x + 5, y + (h - 8) / 2, Paper.PAPER, false);
            for (int l = 0; l < text.size(); l++) g.drawString(font, text.get(l), x + 20, y + 5 + l * 10, Paper.INK, false);
            String icon = Content.str(all.get(i), "icon", "");
            g.drawString(font, icon, x + w - 11, y + (h - 8) / 2, icon.equals("!") ? Paper.RED : Paper.GOLD, false);
            y += h + 3;
        }
    }

    private int rowHeight(JsonObject a, int w) {
        return font.split(Component.literal(Content.str(a, "text", "")), w - 38).size() * 10 + 8;
    }

    private void person(GuiGraphics g, int x, float partial) {
        if (minecraft.level == null || !(minecraft.level.getEntity(Content.integer(page, "entity", -1)) instanceof LivingEntity e)) return;
        float nod = typing() ? Mth.sin((age + partial) * .9f) * 4 : 0;
        float body = e.yBodyRot, bodyO = e.yBodyRotO, yaw = e.getYRot(), pitch = e.getXRot(), pitchO = e.xRotO, head = e.yHeadRot, headO = e.yHeadRotO;
        e.yBodyRot = e.yBodyRotO = 156;
        e.setYRot(162);
        e.yHeadRot = e.yHeadRotO = 162;
        e.setXRot(nod);
        e.xRotO = nod;
        // Large people shrink, children stay small.
        float scale = size() * Math.min(1, 1.95f / e.getBbHeight());
        InventoryScreen.renderEntityInInventory(g, x, height + scale * .42f, scale, new Vector3f(), new Quaternionf().rotateZ((float) Math.PI), null, e);
        e.yBodyRot = body;
        e.yBodyRotO = bodyO;
        e.setYRot(yaw);
        e.setXRot(pitch);
        e.xRotO = pitchO;
        e.yHeadRot = head;
        e.yHeadRotO = headO;
    }

    @Override
    protected boolean press(double mx, double my) {
        if (hover >= 0) answer(hover);
        else next();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_4) {
            if (asking()) answer(key - GLFW.GLFW_KEY_1);
            else if (typing()) next();
            return true;
        }
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            next();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private void next() {
        if (typing()) age = length();
        else if (!last()) {
            from += LINES;
            age = 0;
        } else if (answers().isEmpty()) onClose();
    }

    private void answer(int i) {
        if (sent || i >= answers().size()) return;
        sent = true;
        StoryClient.sound("sfx.choice", 1, .6f);
        StoryClient.send("answer", "i", i);
    }

    @Override
    public void removed() {
        StoryClient.send("close", new JsonObject());
    }
}
