package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.trades.TradesPage.Line;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.story.Papers;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Letters, quest things and curios, which live here and not in the bag. */
public final class PapersPage {
    private PapersPage() {}

    private static CompoundTag mine() {
        return Keeper.local.getCompound("papers");
    }

    private static int bag(String id) {
        var p = Minecraft.getInstance().player;
        return p == null ? 0 : p.getInventory().countItem(Pages.stack(id).getItem());
    }

    /** How many there are, on the page or taken out of it. */
    private static int count(String id) {
        CompoundTag one = mine().getCompound(id);
        return one.getInt("n") + (one.getBoolean("out") ? bag(id) : 0);
    }

    private static String world(String id) {
        return Content.str(Content.world(id.substring(0, id.indexOf(':'))), "name", "From everywhere");
    }

    /** By world, the world with the newest one first, and in it the newest on top. */
    public static List<Line> rows() {
        List<String> ids = new ArrayList<>(mine().getAllKeys().stream().filter(id -> count(id) > 0 && !Pages.stack(id).isEmpty()).toList());
        Map<String, Long> newest = new HashMap<>();
        for (String id : ids) newest.merge(world(id), mine().getCompound(id).getLong("t"), Math::max);
        ids.sort(Comparator.comparingLong((String id) -> -newest.get(world(id))).thenComparing(PapersPage::world).thenComparingLong(id -> -mine().getCompound(id).getLong("t")).thenComparing(id -> id));
        List<Line> out = new ArrayList<>();
        String last = "";
        for (String id : ids) {
            String world = world(id), tail = mine().getCompound(id).getBoolean("out") ? "in bag" : ItemNotes.quest(id) != null ? "quest" : count(id) > 1 ? "x" + count(id) : "";
            out.add(new Line(id, Pages.stack(id).getHoverName().getString(), "", world.equals(last) ? null : world, false, id, tail));
            last = world;
        }
        return out;
    }

    public static String title(String id) {
        return id.isEmpty() || !mine().contains(id) ? "" : Pages.stack(id).getHoverName().getString();
    }

    /** Returns the y below the last thing drawn. */
    public static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        if (id.isEmpty() || !mine().contains(id)) return py;
        JsonObject def = Content.get("items", id);
        String kind = def == null ? "" : Content.str(def, "kind", ""), quest = ItemNotes.quest(id);
        boolean out = mine().getCompound(id).getBoolean("out");
        int n = count(id), ty = py + 2;
        g.pose().pushPose();
        g.pose().translate(px, ty, 0);
        g.pose().scale(2.5f, 2.5f, 1);
        g.renderItem(Pages.stack(id), 0, 0);
        g.pose().popPose();
        int tx = px + 48, tw = pw - 48;
        Paper.line(g, (kind.equals("letter") ? "Something to read" : kind.equals("key") ? "A thing for a quest" : "A keepsake") + (n > 1 ? ". You have " + n : ""), tx, ty + 2, tw, Paper.FAINT);
        Paper.text(g, quest == null ? "No open quest needs it." : "Needed for the quest \"" + quest + "\".", tx, ty + 14, tw, quest == null ? Paper.FAINT : Paper.RED);
        ty += 48;
        if (def != null) ty += Paper.text(g, Content.str(def, "lore", ""), px, ty, pw, Paper.INK) + 8;
        String label = out ? "Put it back in the journal" : "Take it into the bag";
        int bw = Math.min(pw, Minecraft.getInstance().font.width(label) + 16);
        Paper.skin(g, Component.literal(label), px, ty, bw, 18, true, mx >= px && mx < px + bw && my >= ty && my < ty + 18, false);
        Pages.SPOTS.add(new Pages.Spot(px, ty, px + bw, ty + 18, () -> {
            if (ClientPlayNetworking.canSend(Papers.Move.TYPE)) ClientPlayNetworking.send(new Papers.Move(id));
        }));
        ty += 23;
        ty += Paper.text(g, out ? "It stays in your bag until you put it back here." : "Quests see it here too. You do not have to carry it, and you keep it when you die.", px, ty, pw, Paper.FAINT);
        return ty + 4;
    }
}
