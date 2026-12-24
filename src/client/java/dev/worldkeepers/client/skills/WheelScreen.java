package dev.worldkeepers.client.skills;

import com.mojang.blaze3d.platform.InputConstants;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.Tree;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Hold the key, point, let go. */
final class WheelScreen extends Screen {
    private record Entry(String id, String name, String icon, String text) {}

    private final List<Entry> all = new ArrayList<>();
    private int over = -1;
    private boolean up;

    WheelScreen() {
        super(Component.literal("Travel abilities"));
        ListTag extra = Keeper.local.getList("extra", 8);
        for (int i = 0; i < extra.size(); i++) all.add(new Entry("extra:" + i, extra.getString(i), "string", "Only in this world."));
        for (Tree.Ability a : Tree.ABILITIES.values()) if (Keeper.local.getCompound("flags").getBoolean("ability_" + a.id())) all.add(new Entry(a.id(), a.name(), a.icon(), a.text()));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        int cx = width / 2, cy = height / 2, r = Math.min(84, height / 2 - 30);
        double dx = mx - cx, dy = my - cy;
        over = all.isEmpty() || Math.hypot(dx, dy) < 18 ? -1 : Math.floorMod((int) Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Math.PI * 2) * all.size()), all.size());
        for (int i = 0; i < all.size(); i++) {
            double a = Math.PI * 2 * i / all.size() - Math.PI / 2;
            int x = cx + (int) (Math.cos(a) * r) - 11, y = cy + (int) (Math.sin(a) * r) - 11;
            boolean chosen = all.get(i).id.equals(Keeper.local.getString("ability"));
            g.fill(x, y, x + 22, y + 22, i == over ? 0xFFFFFFFF : 0xE8EFE9DC);
            g.renderOutline(x, y, 22, 22, i == over ? Paper.RED : chosen ? Paper.GOLD : Paper.BLUE);
            g.renderItem(SkillClient.icon(all.get(i).icon), x + 3, y + 3);
        }
        String title = all.isEmpty() ? "Class trials teach abilities. You have none yet." : over < 0 ? dev.worldkeepers.client.ui.UiOptions.now.toggle ? "Point at one and press again" : "Point at one and let go" : all.get(over).name;
        int w = Math.max(over < 0 ? 0 : 104, (int) Paper.lettersWidth(title, 10) + 18), lines = over < 0 ? 0 : font.split(Component.literal(all.get(over).text), 96).size();
        Paper.panel(g, cx - w / 2, cy - 9 - lines * 5, w, 18 + lines * 10);
        Paper.title(g, title, cx, cy - 4 - lines * 5);
        if (over >= 0) Paper.text(g, all.get(over).text, cx - 48, cy + 7 - lines * 5, 96, Paper.FAINT);
    }

    private void close(boolean pick) {
        if (pick && over >= 0) SkillClient.send("pick", all.get(over).id, 0);
        onClose();
    }

    @Override
    public void tick() {
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(SkillClient.ABILITY);
        if (key.getType() != InputConstants.Type.KEYSYM) return;
        boolean down = InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getValue()), toggle = dev.worldkeepers.client.ui.UiOptions.now.toggle;
        // Held: gone with the finger. Toggled: with the second press.
        if (toggle ? down && up : !down) close(true);
        up = !down;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        close(true);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
