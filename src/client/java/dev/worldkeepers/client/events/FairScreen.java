package dev.worldkeepers.client.events;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.events.Fair;
import dev.worldkeepers.events.FairGames;
import dev.worldkeepers.events.FairGames.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** The four games of the fair. What is drawn here is the same arithmetic the server does again afterwards. */
public final class FairScreen extends Screen {
    private static final List<String> NAMES = List.of("Tin Ducks", "The Strength Bell", "Three Teapots", "Hat Throw");
    private static final List<String> HOW = List.of("Click or Space: fire a cork. Aim a little ahead. Seven points wins; the hen costs two.",
            "Space or click when the mark is in the gold. Two out of three wins.",
            "Watch the bean. Click a pot, or press 1, 2 or 3. All three rounds wins.",
            "Aim with the mouse or Up and Down. Hold Space or the button, let go to throw.");
    private static final int INK = 0xFF2B2A28, SKY = 0xFF233048, WOOD = 0xFF8A6238, DARK = 0xFF4A3826, GOLD = 0xFFE8B84A, RED = 0xFFC8403A, CREAM = 0xFFF2E6C8, TEAL = 0xFF3F9A92;

    private final int game;
    private final long seed, opened = Util.getMillis();
    private final List<Integer> did = new ArrayList<>();
    private final Ducks ducks;
    private final Bell bell = new Bell();
    private final Pots pots;
    private final Hats hats;
    private boolean sent, won;
    private long endsAt = -1;
    private boolean held;
    private int mouseX, mouseY;
    private float zoom = 1;

    // ducks: the corks in the air
    private final List<int[]> corks = new ArrayList<>();
    // pots
    private int round, roundStart, picked = -1, pickedAt;
    // hats
    private int angle = 40, charging = -1, flying = -1, flyAngle, flyPower, flyWind, flyHit;
    private double flyFor;

    private FairScreen(int game, long seed) {
        super(Component.literal(NAMES.get(game)));
        this.game = game;
        this.seed = seed;
        ducks = new Ducks(seed);
        pots = new Pots(seed);
        hats = new Hats(seed);
    }

    static void hook() {
        ClientPlayNetworking.registerGlobalReceiver(Fair.Open.TYPE, (p, ctx) -> {
            if (p.game() >= 0 && p.game() < NAMES.size()) ctx.client().setScreen(new FairScreen(p.game(), p.seed()));
        });
    }

    private int now() {
        return (int) (Util.getMillis() - opened);
    }

    @Override
    protected void init() {
        float fits = Math.min((width - 8) / (float) (FairGames.W + 24), (height - 8) / (float) (FairGames.H + 64));
        // Whole steps of real pixels keep the letters sharp.
        double pixel = minecraft.getWindow().getGuiScale();
        zoom = Math.max(.25f, (float) (Math.max(1, Math.floor(fits * pixel)) / pixel));
    }

    private int left() {
        return ((int) (width / zoom) - FairGames.W) / 2;
    }

    private int top() {
        return ((int) (height / zoom) - FairGames.H - 40) / 2 + 20;
    }

    private int gx(double x) {
        return (int) Math.round(x / zoom);
    }

    private int gy(double y) {
        return (int) Math.round(y / zoom);
    }

    private void play(String sound, float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(Sounds.get(sound), pitch, .7f));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------ input

    private boolean over() {
        return endsAt >= 0;
    }

    private void act(int mx, int my) {
        int t = now();
        if (over()) {
            if (t > endsAt + 600) onClose();
            return;
        }
        switch (game) {
            case FairGames.DUCKS -> {
                int x = mx - left(), y = my - top();
                if (x < 0 || y < 0 || x > FairGames.W || y > FairGames.H) return;
                int hit = ducks.shoot(t, x, y);
                if (hit == -2) return;
                add(t, x, y);
                corks.add(new int[]{t, x, y, hit});
                play("sfx.cork", 1);
            }
            case FairGames.BELL -> {
                if (!bell.strike(t)) return;
                add(t);
                boolean rang = bell.height[bell.done - 1] >= Bell.RINGS;
                play(rang ? "sfx.bell" : "sfx.thud", rang ? 1.2f : .9f);
            }
            case FairGames.HATS -> {
                if (charging < 0 && flying < 0 && hats.thrown < Hats.BALLS) charging = t;
            }
            default -> {}
        }
    }

    private void add(int... values) {
        for (int v : values) did.add(v);
    }

    /** How hard the ball would go, up and down again while one holds. */
    private int power() {
        if (charging < 0) return 0;
        double u = (now() - charging) % 2400 / 2400.0;
        return (int) Math.round(100 * (1 - Math.abs(2 * u - 1)));
    }

    private void release() {
        if (game != FairGames.HATS || charging < 0 || over()) return;
        int power = power();
        charging = -1;
        flyAngle = angle;
        flyPower = power;
        flyWind = hats.wind();
        add(angle, power);
        boolean[] before = hats.down.clone();
        Hats.Flight f = hats.fly(angle, power);
        flyFor = f.seconds();
        flyHit = f.hit();
        // It falls on the screen only when the ball gets there.
        System.arraycopy(before, 0, shown, 0, shown.length);
        flying = now();
        play("sfx.whoosh", 1);
    }

    private final boolean[] shown = new boolean[Hats.HATS];

    private void pick(int slot) {
        if (game != FairGames.POTS || over() || picked >= 0 || !waiting()) return;
        picked = slot;
        pickedAt = now();
        add(slot);
        boolean right = slot == pots.answer(round);
        play(right ? "sfx.ding" : "sfx.boing", right ? 1 + round * .15f : .8f);
    }

    private boolean waiting() {
        return now() - roundStart >= Pots.SHOW + pots.swaps(round).size() * pots.speed(round);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = gx(mx), y = gy(my);
        if (game == FairGames.POTS && !over()) {
            for (int i = 0; i < 3; i++) if (Math.abs(x - left() - slot(i)) < 32 && Math.abs(y - top() - 100) < 36) pick(i);
        } else act(x, y);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        release();
        return true;
    }

    @Override
    public void mouseMoved(double mx, double my) {
        mouseX = gx(mx);
        mouseY = gy(my);
        if (game == FairGames.HATS) angle = Math.clamp(Math.round(Math.toDegrees(Math.atan2(top() + Hats.FROM_Y - mouseY, mouseX - left() - Hats.FROM_X))), -10, 85);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        mouseMoved(mx, my);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            // A held key repeats itself, and one press is one swing.
            if (!held) act(mouseX, mouseY);
            held = true;
        }
        else if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_3) pick(key - GLFW.GLFW_KEY_1);
        else if (key == GLFW.GLFW_KEY_UP) angle = Math.min(85, angle + 1);
        else if (key == GLFW.GLFW_KEY_DOWN) angle = Math.max(-10, angle - 1);
        else return super.keyPressed(key, scan, mods);
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            held = false;
            release();
        }
        return true;
    }

    private void send() {
        if (sent) return;
        sent = true;
        if (ClientPlayNetworking.canSend(Fair.Played.TYPE)) ClientPlayNetworking.send(new Fair.Played(game, seed, did.stream().mapToInt(Integer::intValue).toArray()));
    }

    /** Walking away counts as whatever had happened by then. */
    @Override
    public void removed() {
        send();
    }

    // ------------------------------------------------------------ the pictures

    private void finish() {
        if (over()) return;
        endsAt = now();
        won = FairGames.won(game, seed, did.stream().mapToInt(Integer::intValue).toArray());
        send();
        play(won ? "sfx.victory" : "sfx.deny", 1);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Paper.dim(g);
        g.pose().pushPose();
        g.pose().scale(zoom, zoom, 1);
        mx = gx(mx);
        my = gy(my);
        int x = left(), y = top(), t = now();
        Paper.panel(g, x - 10, y - 24, FairGames.W + 20, FairGames.H + 58);
        Paper.title(g, NAMES.get(game), (int) (width / zoom) / 2, y - 17);
        g.fill(x, y, x + FairGames.W, y + FairGames.H, SKY);
        for (int i = 0; i < 12; i++) {
            int lx = x + 12 + i * 25, ly = y + 6 + (int) (Math.sin(Math.PI * (i % 4 + .5) / 4) * 5);
            Paper.glow(g, lx, ly, 7, (i + t / 700) % 3 == 0 ? 0xA0FFD27A : 0x70FFB060);
            g.fill(lx - 1, ly - 1, lx + 2, ly + 2, GOLD);
        }
        // Scissors do not follow the pose.
        g.enableScissor((int) (x * zoom), (int) (y * zoom), (int) Math.ceil((x + FairGames.W) * zoom), (int) Math.ceil((y + FairGames.H) * zoom));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        String status = switch (game) {
            case FairGames.DUCKS -> ducks(g, t);
            case FairGames.BELL -> bell(g, t);
            case FairGames.POTS -> pots(g, t);
            default -> hats(g, t);
        };
        g.pose().popPose();
        g.disableScissor();
        g.drawString(font, status, x + 4, y + FairGames.H - 11, CREAM, true);
        Paper.text(g, over() ? "Click or Space to step back." : HOW.get(game), x, y + FairGames.H + 4, FairGames.W, INK);
        if (over()) {
            g.fill(x + 30, y + 58, x + FairGames.W - 30, y + 110, 0xE0141A22);
            int mid = (int) (width / zoom) / 2;
            g.drawCenteredString(font, won ? "WON!" : "Not this time.", mid, y + 70, won ? GOLD : CREAM);
            g.drawCenteredString(font, won ? Fair.TICKETS + " fair tickets for you." : "The fair will be glad to take two more marks.", mid, y + 90, CREAM);
        }
        g.pose().popPose();
    }

    private void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.sqrt(r * r - dy * dy + r * .5);
            g.fill(cx - w, cy + dy, cx + w + 1, cy + dy + 1, color);
        }
    }

    private String ducks(GuiGraphics g, int t) {
        for (int i = 0; i < 9; i++) {
            if (i % 3 == 0) g.fill(0, ducks.y(i) + 12, FairGames.W, ducks.y(i) + 16, WOOD);
            int cx = (int) ducks.x(i, t), cy = ducks.y(i), kind = ducks.kind(i), dir = i / 3 == 1 ? -1 : 1;
            if (ducks.down(i, t)) {
                g.fill(cx - 9, cy + 9, cx + 10, cy + 12, 0xFF7D8894);
                continue;
            }
            g.fill(cx - 1, cy + 6, cx + 1, cy + 12, 0xFF7D8894);
            int body = kind == Ducks.GOLD ? GOLD : kind == Ducks.HEN ? 0xFFB06A48 : 0xFFF4F0E6, s = kind == Ducks.GOLD ? 3 : 0;
            disc(g, cx, cy + 2, 8 - s, body);
            disc(g, cx + dir * (7 - s), cy - 5 + s, 5 - s / 2, body);
            g.fill(cx + dir * (11 - s), cy - 5 + s, cx + dir * (16 - s) + 1, cy - 3 + s, kind == Ducks.HEN ? GOLD : 0xFFE8803A);
            g.fill(cx + dir * (8 - s), cy - 7 + s, cx + dir * (8 - s) + 2, cy - 5 + s, INK);
            if (kind == Ducks.HEN) g.fill(cx + dir * 7 - 2, cy - 13, cx + dir * 7 + 3, cy - 9, RED);
        }
        for (int[] c : corks) {
            int age = t - c[0];
            if (age < Ducks.FLIGHT) disc(g, c[1], c[2], 2 + (Ducks.FLIGHT - age) / 40, 0xFFC9A878);
            else if (age < Ducks.FLIGHT + 350) {
                if (c[3] >= 0) g.drawCenteredString(font, ducks.kind(c[3]) == Ducks.HEN ? "BUKAW! -2" : ducks.kind(c[3]) == Ducks.GOLD ? "+3" : "+1", c[1], c[2] - 8, ducks.kind(c[3]) == Ducks.HEN ? RED : GOLD);
                else disc(g, c[1], c[2], 3, DARK);
            }
            if (c[0] >= 0 && age >= Ducks.FLIGHT && c[0] + Ducks.FLIGHT > t - 40) {
                c[0] -= 40;
                play(c[3] >= 0 ? "sfx.hit_metal" : "sfx.hit_wood", 1.2f);
            }
        }
        int mx = mouseX - left(), my = mouseY - top();
        g.fill(mx - 6, my, mx - 1, my + 1, CREAM);
        g.fill(mx + 2, my, mx + 7, my + 1, CREAM);
        g.fill(mx, my - 6, mx + 1, my - 1, CREAM);
        g.fill(mx, my + 2, mx + 1, my + 7, CREAM);
        if (t >= Ducks.TIME + Ducks.FLIGHT || ducks.corks == Ducks.CORKS && !corks.isEmpty() && t - corks.getLast()[0] > 600) finish();
        return "Score " + ducks.score + "/" + Ducks.WIN + "   Corks " + (Ducks.CORKS - ducks.corks) + "   Time " + Math.max(0, (Ducks.TIME - (over() ? (int) endsAt : t)) / 1000);
    }

    private String bell(GuiGraphics g, int t) {
        // The gauge that is struck against.
        g.fill(50, 20, 74, 150, DARK);
        g.fill(52, 22, 72, 22 + (int) (126 * (1 - Bell.RINGS)), GOLD);
        int m = 148 - (int) (bell.mark(t) * 126);
        g.fill(46, m - 2, 78, m + 2, CREAM);
        // The pole and its puck.
        g.fill(188, 26, 196, 152, WOOD);
        for (int i = 0; i < 10; i++) g.fill(182, 40 + i * 11, 202, 41 + i * 11, DARK);
        int since = bell.done == 0 ? 100000 : t - (bell.start - Bell.BREATH);
        double high = bell.done == 0 ? 0 : bell.height[bell.done - 1];
        double up = since > 900 ? 0 : Math.sin(Math.PI * since / 900.0) * Math.pow(high, 3);
        if (high >= Bell.RINGS && since < 900 && since > 300) Paper.glow(g, 192, 30, 24, 0xC0FFD27A);
        int shake = high >= Bell.RINGS && since > 350 && since < 900 ? (since / 50 % 2) * 2 - 1 : 0;
        disc(g, 192 + shake, 28, 9, GOLD);
        g.fill(182 + shake, 32, 203 + shake, 36, GOLD);
        int puck = 148 - (int) (up * 112);
        g.fill(180, puck - 3, 204, puck + 3, 0xFFC8CCD4);
        for (int i = 0; i < Bell.STRIKES; i++) disc(g, 238 + i * 16, 90, 5, i >= bell.done ? DARK : bell.height[i] >= Bell.RINGS ? GOLD : RED);
        if (since < 900) g.drawCenteredString(font, high >= Bell.RINGS ? "BONG!" : high > .6 ? "clonk" : "pff", 254, 66, high >= Bell.RINGS ? GOLD : CREAM);
        if (bell.done >= Bell.STRIKES && since > 900 || t > 30000) finish();
        return "Rung " + bell.rung + "/" + Bell.WIN + "   Swing " + Math.min(Bell.STRIKES, bell.done + 1) + " of " + Bell.STRIKES;
    }

    private static int slot(int i) {
        return 70 + i * 80;
    }

    private void pot(GuiGraphics g, int cx, int cy) {
        disc(g, cx, cy, 20, TEAL);
        g.fill(cx - 20, cy + 14, cx + 21, cy + 20, 0xFF2F7A74);
        g.fill(cx - 10, cy - 24, cx + 11, cy - 19, CREAM);
        disc(g, cx, cy - 26, 3, GOLD);
        g.fill(cx + 19, cy - 6, cx + 30, cy - 1, TEAL);
        g.fill(cx + 27, cy - 12, cx + 31, cy - 6, TEAL);
        g.fill(cx - 29, cy - 9, cx - 19, cy - 5, TEAL);
        g.fill(cx - 29, cy - 9, cx - 25, cy + 9, TEAL);
        g.fill(cx - 29, cy + 5, cx - 19, cy + 9, TEAL);
    }

    private String pots(GuiGraphics g, int t) {
        g.fill(0, 122, FairGames.W, 130, WOOD);
        g.fill(0, 130, FairGames.W, FairGames.H, DARK);
        int here = t - roundStart, speed = pots.speed(round);
        List<Pots.Swap> swaps = pots.swaps(round);
        String say = "Round " + (round + 1) + " of " + Pots.ROUNDS;
        if (picked >= 0) {
            int bean = pots.answer(round);
            disc(g, slot(bean), 117, 4, 0xFF9ACD50);
            for (int i = 0; i < 3; i++) pot(g, slot(i), i == picked || i == bean ? 68 : 101);
            g.drawCenteredString(font, picked == bean ? "There it is." : "Not there.", 150, 30, picked == bean ? GOLD : CREAM);
            if (t - pickedAt > 1200 && !over()) {
                if (picked != bean || round == Pots.ROUNDS - 1) finish();
                else {
                    round++;
                    roundStart = t;
                    picked = -1;
                }
            }
        } else if (here < Pots.SHOW) {
            int bean = pots.bean(round);
            double lift = Math.sin(Math.PI * Math.min(1, here / (double) Pots.SHOW));
            disc(g, slot(bean), 117, 4, 0xFF9ACD50);
            for (int i = 0; i < 3; i++) pot(g, slot(i), 101 - (i == bean ? (int) (lift * 38) : 0));
        } else {
            int n = (here - Pots.SHOW) / speed;
            double k = (here - Pots.SHOW) % speed / (double) speed;
            Pots.Swap s = n < swaps.size() ? swaps.get(n) : null;
            for (int i = 0; i < 3; i++) if (s == null || i != s.a() && i != s.b()) pot(g, slot(i), 101);
            if (s != null) {
                double go = s.feint() ? Math.sin(Math.PI * k) * .28 : (1 - Math.cos(Math.PI * k)) / 2;
                int arc = (int) (Math.sin(Math.PI * k) * (s.feint() ? 8 : 26)), far = slot(s.b()) - slot(s.a());
                pot(g, slot(s.a()) + (int) (far * go), 101 - arc);
                pot(g, slot(s.b()) - (int) (far * go), 101 + arc / 3);
            } else {
                g.drawCenteredString(font, "Which one?", 150, 30, CREAM);
                if (here > Pots.SHOW + swaps.size() * speed + 15000) finish();
            }
        }
        for (int i = 0; i < 3; i++) g.drawCenteredString(font, String.valueOf(i + 1), slot(i), 136, CREAM);
        return say;
    }

    private String hats(GuiGraphics g, int t) {
        double s = flying < 0 ? 0 : (t - flying) / 1000.0;
        boolean landed = flying >= 0 && s >= flyFor;
        g.fill(0, Hats.GROUND, FairGames.W, FairGames.H, 0xFF35502C);
        for (int i = 0; i < Hats.HATS; i++) {
            int hx = hats.x[i], hy = hats.y[i];
            boolean down = flying >= 0 && i == flyHit && !landed ? shown[i] : hats.down[i];
            g.fill(hx - 1, hy + 6, hx + 2, Hats.GROUND, WOOD);
            if (down) {
                g.fill(hx + 4, Hats.GROUND - 5, hx + 18, Hats.GROUND - 1, INK);
                continue;
            }
            g.fill(hx - 10, hy + 3, hx + 11, hy + 6, INK);
            g.fill(hx - 6, hy - 8, hx + 7, hy + 3, i == 1 ? RED : INK);
            g.fill(hx - 6, hy - 1, hx + 7, hy + 1, GOLD);
        }
        // Whoever throws.
        g.fill(Hats.FROM_X - 6, Hats.FROM_Y + 2, Hats.FROM_X + 3, Hats.GROUND, TEAL);
        disc(g, Hats.FROM_X - 2, Hats.FROM_Y - 5, 5, 0xFFE0A884);
        // The wind, on a flag.
        int wind = flying >= 0 && !landed ? flyWind : hats.wind(), dir = Integer.signum(wind);
        g.fill(150, 14, 151, 40, CREAM);
        if (wind == 0) g.fill(148, 16, 153, 30, RED);
        else for (int i = 0; i < Math.abs(wind) / 15; i++) for (int j = 0; j < 5; j++) g.fill(151 + dir * (i * 10 + j * 2), 16 + j, 151 + dir * (i * 10 + j * 2) + 2, 25 - j, i % 2 == 0 ? RED : CREAM);
        if (flying >= 0) {
            double[] p = Hats.at(flyAngle, flyPower, flyWind, Math.min(s, flyFor));
            disc(g, (int) p[0], (int) p[1], 4, CREAM);
            if (s > flyFor + .5) {
                flying = -1;
                if (hats.standing() == 0 || hats.thrown >= Hats.BALLS) finish();
            } else if (landed && flyHit >= 0) g.drawCenteredString(font, "OFF IT GOES", hats.x[flyHit], hats.y[flyHit] - 22, GOLD);
        } else {
            int power = power();
            disc(g, Hats.FROM_X, Hats.FROM_Y, 4, CREAM);
            // Only the first moment of the way is shown; the rest is up to the arm.
            for (int i = 1; i <= 7; i++) {
                double[] p = Hats.at(angle, charging < 0 ? 40 : power, wind, i * .033);
                g.fill((int) p[0], (int) p[1], (int) p[0] + 2, (int) p[1] + 2, 0xC0F2E6C8);
            }
            g.fill(4, 40, 10, 126, DARK);
            g.fill(5, 125 - power * 84 / 100, 9, 125, GOLD);
        }
        if (t > 60000) finish();
        return "Balls " + (Hats.BALLS - hats.thrown) + "   Hats " + hats.standing() + "   Wind " + (dir > 0 ? "with you" : dir < 0 ? "against you" : "asleep");
    }
}
