package dev.worldkeepers.client.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.GoalsPage;
import dev.worldkeepers.client.mixin.ui.BossBars;
import dev.worldkeepers.client.ui.UiClient;
import dev.worldkeepers.core.Content;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class PaperToast implements Toast {
    private long held, seen;
    private static final int WIDTH = 176;
    /** The small map sits in the corner above. */
    private static final int DOWN = 72;
    private final String kind, title;
    private static float[] lies;
    private static long liesAt;

    /** Where a note lies now, in GUI pixels, or null. */
    public static float[] lies() {
        return System.currentTimeMillis() - liesAt > 150 ? null : lies;
    }

    private final List<FormattedCharSequence> lines = new ArrayList<>();
    private final List<ItemStack> items = new ArrayList<>();
    private final List<String> parts = new ArrayList<>();
    private String xp = "";
    /** The newest tip. It goes before everything else. */
    private static PaperToast tip;
    /** A tip about somebody whose bar was there when it came. */
    private final boolean fight;
    /** The same note from the start. This one has given way and only leaves. */
    private final Supplier<PaperToast> again;
    private boolean gone;

    PaperToast(String kind, String title, String text, List<String> rewards) {
        this.kind = kind;
        this.title = title;
        fight = kind.equals("tip") && bar();
        again = () -> new PaperToast(kind, title, text, rewards);
        if (kind.equals("tip")) tip = this;
        Font font = Minecraft.getInstance().font;
        List<String> pay = kind.equals("start") && rewards.isEmpty() ? GoalsPage.reward(title, text) : rewards;
        String good = kind.equals("done") ? GoalsPage.good(pay) : "", words = text + (text.isEmpty() || good.isEmpty() ? good : "\n" + good);
        if (!words.isEmpty()) for (String part : words.split("\n")) {
            parts.add(part);
            // Two steps are two things to do.
            if (!lines.isEmpty() && words.length() < 200) lines.add(FormattedCharSequence.EMPTY);
            lines.addAll(font.split(Component.literal(part), WIDTH - 20));
        }
        for (String r : pay) {
            if (r.startsWith("xp:")) xp = r.substring(3) + " XP";
            else if (r.matches("[a-z0-9_]+:[a-z0-9_/]+(\\*\\d+)?") && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(r.split("\\*")[0]))) items.add(StoryClient.stack(r));
        }
    }

    private boolean bar() {
        return ((BossBars) Minecraft.getInstance().gui.getBossOverlay()).worldkeepers$events().values().stream().anyMatch(b -> b.getName().getString().equals(title));
    }

    /** A tip waits behind this note. A step is dropped, the tracker shows it anyway, and so is a quest that already has its first step waiting. Everything else comes again after the tip. */
    private boolean yields(ToastComponent toasts) {
        if (tip == null || kind.equals("tip") || toasts.getToast(PaperToast.class, tip.getToken()) == null) return false;
        if (!kind.equals("step") && !(kind.equals("start") && toasts.getToast(PaperToast.class, "step|" + title) != null)) toasts.addToast(again.get());
        return true;
    }

    /** What this note asks for has been done meanwhile, or the fight it is about is over. */
    private boolean over() {
        if (fight) return !bar();
        if (!kind.equals("step")) return false;
        for (JsonObject q : Content.objects(StoryClient.state, "quests")) if (Content.str(q, "name", "").equals(title))
            return Content.objects(q, "steps").stream().noneMatch(s -> Content.flag(s, "open", false) && !Content.flag(s, "done", false) && parts.stream().anyMatch(p -> Content.str(s, "text", "").startsWith(p)));
        return false;
    }

    private String head() {
        return switch (kind) {
            case "start" -> "NEW QUEST";
            case "step" -> "NEXT";
            case "done" -> "DONE";
            case "collect" -> "FOUND";
            case "vote" -> "VOTE";
            case "tip" -> "HOW TO BEAT IT";
            case "rule", "how" -> "HOW IT WORKS";
            case "learn" -> "GOOD TO KNOW";
            case "kit" -> "YOU ARE NOW";
            default -> "NEWS";
        };
    }

    /** Older slips about the same quest are dropped by this, see mixin/ui. */
    @Override
    public Object getToken() {
        return kind + "|" + title;
    }

    @Override
    public int width() {
        return WIDTH;
    }

    @Override
    public int height() {
        return 36 + lines.size() * 10 + (rewards() ? paid() ? 30 : 18 : 0);
    }

    /** Read, not only noticed. */
    private boolean read() {
        return List.of("tip", "rule", "how", "learn").contains(kind);
    }

    /** The pictures are a reward, and not only what the words are about. */
    private boolean paid() {
        return kind.equals("start") || kind.equals("done") || kind.equals("late");
    }

    private boolean rewards() {
        return !kind.equals("collect") && (!items.isEmpty() || !xp.isEmpty());
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent toasts, long time) {
        if (gone || fight && over()) return Visibility.HIDE;
        if (yields(toasts)) {
            gone = true;
            return Visibility.HIDE;
        }
        Vector3f from = g.pose().last().pose().transformPosition(new Vector3f(0, DOWN, 0)), to = g.pose().last().pose().transformPosition(new Vector3f(WIDTH, DOWN + height(), 0));
        float[] rect = {from.x, from.y, to.x, to.y};
        // It waits while a page is open, where it would cover the buttons in the corner, and it never lies on what is told in the middle.
        if (Minecraft.getInstance().screen != null || UiClient.told(rect)) {
            held += time - seen;
            seen = time;
            return Visibility.SHOW;
        }
        seen = time;
        time -= held;
        lies = rect;
        liesAt = System.currentTimeMillis();
        Font font = toasts.getMinecraft().font;
        g.pose().pushPose();
        g.pose().translate(0, DOWN, 0);
        Paper.slip(g, 0, 0, WIDTH, height(), 1);
        boolean done = kind.equals("done") || kind.equals("late");
        g.drawString(font, head(), 10, 8, done ? Paper.RED : Paper.BLUE, false);
        if (kind.equals("collect") && !items.isEmpty()) g.renderItem(items.getFirst(), WIDTH - 27, 8);
        Paper.line(g, title, 10, 18, WIDTH - (kind.equals("collect") ? 40 : 20), Paper.INK);
        int y = 29;
        for (FormattedCharSequence l : lines) {
            g.drawString(font, l, 10, y, 0xFF5F5A52, false);
            y += 10;
        }
        if (rewards()) {
            if (paid()) {
                g.drawString(font, done ? "You got:" : "Your reward:", 10, y + 1, Paper.BLUE, false);
                y += 12;
            }
            int x = 10;
            for (ItemStack s : items) {
                if (x > WIDTH - 26 - font.width(xp)) break;
                g.renderItem(s, x, y - 1);
                g.renderItemDecorations(font, s, x, y - 1);
                x += 20;
            }
            g.drawString(font, xp, x + 2, y + 4, Paper.BLUE, false);
        }
        g.pose().popPose();
        return time > 1000 && over() || time >= (4500 + lines.size() * 600L + (rewards() ? 2500 : 0)) * (read() ? 2 : 1) * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
