package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.combat.CombatClient;
import dev.worldkeepers.client.ride.RideClient;
import dev.worldkeepers.client.trades.TradesPage.Line;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.ride.Kind;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.skills.Tree;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Everything this player can do and the key for it, and what is still to come. */
public final class AbilitiesPage {
    /** key: as it is bound now, or "". text: what it does. how: how to get it, or how to get a better one. card: its card, "" for none. */
    record Entry(String id, String card, String head, String name, String item, String key, String text, boolean has, String how) {}

    private AbilitiesPage() {}

    /** The name of a key the way the player has set it. */
    public static String key(KeyMapping k) {
        return k.getTranslatedKeyMessage().getString().replace("Right Button", "Right click").replace("Left Button", "Left click");
    }

    private static String key(String name) {
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings) if (k.getName().equals(name)) return key(k);
        return "?";
    }

    /** What glider and hook do and how, for the page, the card and the item itself. */
    public static String use(String place) {
        String jump = key(Minecraft.getInstance().options.keyJump), hook = key(RideClient.HOOK);
        boolean toggle = UiOptions.now.toggle;
        return place.equals("glider") ? "Jump, then press " + jump + " again in the air. You glide instead of falling."
                : toggle ? "Press " + hook + " twice quickly to pull yourself to a wall or tree, or a small enemy to you. Press once to swing, and again to let go."
                : "Tap " + hook + " to pull yourself to a wall or tree, or a small enemy to you. Hold " + hook + " to swing.";
    }

    /** How to get what belongs in the place. */
    public static String how(String place, int level) {
        return !place.equals("glider") ? "You get it at level 10 or when you first enter another world. Or make one from 3 iron ingots and 5 string."
                : switch (level) {
            case 0 -> "Talk to Tolly in the city, she gives you one. If you missed her, it comes by itself at level 10 or when you first enter another world. Or make one from 4 paper, 3 sticks and 2 string.";
            case 1 -> "Better: the Silk Glider. You get it when two worlds are settled. Or make one from 6 string, a honeycomb and 2 feathers.";
            case 2 -> "Better: the Storm Glider. You get it when five worlds are settled. Or make one from 3 phantom membranes, 4 string and a lightning rod.";
            default -> "This is the best glider there is.";
        };
    }

    static List<Entry> all() {
        Minecraft mc = Minecraft.getInstance();
        List<Entry> out = new ArrayList<>();
        if (mc.player == null) return out;
        CompoundTag k = Keeper.local, ride = k.getCompound("ride");
        String jump = key(mc.options.keyJump), sneak = key(mc.options.keyShift);

        out.add(new Entry("dodge", "", "Moving", "Dodge roll", "minecraft:leather_boots", key(RideClient.DODGE), "Rolls out of the way. For a moment nothing can hurt you.", true, ""));
        int glider = ride.getInt("glider");
        out.add(gear("glider", "glider" + (glider > 1 ? glider : ""), glider, jump));
        out.add(gear("hook", "hook", ride.getInt("hook"), key(RideClient.HOOK)));
        out.add(new Entry("slide", "", null, "Slide", "minecraft:packed_ice", sneak, "Press " + sneak + " while you run.", true, ""));
        out.add(new Entry("wall", "", null, "Wall jump", "minecraft:ladder", jump, "Jump at a wall and press " + jump + " again when you touch it.", true, ""));

        Tree.Clazz c = Tree.of(k);
        String plan = key("Character and construction plan");
        for (int i = 0; i < 4; i++) {
            Tree.Node n = c == null ? null : c.nodes().get(k.getCompound("bar").getString("" + i));
            String slot = key("Technique " + (i + 1)), head = i == 0 ? "Fighting" : null;
            out.add(n != null ? new Entry("tech" + i, "technique", head, n.name(), "minecraft:" + n.icon(), slot, n.text(), true, "Press " + plan + " to learn more or to change what is on this key.")
                    : new Entry("tech" + i, "", head, "Technique " + (i + 1), "", slot, "A strong move of your class.", false, c == null ? "Choose a class first." : "Press " + plan + ", learn a technique and put it on this key."));
        }
        ItemStack held = mc.player.getMainHandItem();
        String relic = key(CombatClient.RELIC);
        out.add(held.getItem() instanceof Weapon w && w.family instanceof Relic r
                ? new Entry("relic", "", null, r.skill, id(held), relic, r.text, true, "It belongs to the weapon in your hand: " + held.getHoverName().getString() + ".")
                : new Entry("relic", "", null, "Relic skill", "", relic, "A move that only one weapon has.", false, "Hold a relic in your hand. Relics are weapons there is only one of. Strong enemies with a name have them."));

        String whistle = key(RideClient.MOUNT), now = ride.getString("mount");
        for (Kind m : Kind.values()) {
            boolean has = ride.getCompound("mounts").getBoolean(m.id), seen = has || Progress.visited(m.world);
            out.add(new Entry("mount:" + m.id, "mount:" + m.id, m.ordinal() == 0 ? "Mounts" : null, seen ? m.title : "Not seen yet", has ? "minecraft:saddle" : "", whistle,
                    has ? "Press " + whistle + " and it comes. Press again to send it home. Hold " + whistle + " to choose " + (m.id.equals(now) ? "another. " : "it. ") + m.move : "An animal to ride.", has,
                    has ? "" : m == Kind.GOOSE ? "Beat the Lost Mile, then decide in Firstmark who keeps the old road. " + m.keeper + " keeps it until then." : seen ? "Finish the story of " + UiClient.worldName(m.world) + ". " + m.keeper + " keeps it until then." : "Finish the story of a world you have not seen yet."));
        }

        String use = key("Travel ability (hold to choose)"), chosen = k.getString("ability");
        boolean first = true;
        for (Tree.Ability a : Tree.ABILITIES.values()) {
            boolean has = k.getCompound("flags").getBoolean("ability_" + a.id()), seen = has || Progress.visited(a.world());
            out.add(new Entry("ability:" + a.id(), "ability:" + a.id(), first ? "Learned in the worlds" : null, seen ? a.name() : "Not seen yet", has ? "minecraft:" + a.icon() : "", use,
                    has ? a.text() + (a.id().equals(chosen) ? " Press " + use + " to use it." : " Hold " + use + " to choose it, then press " + use + " to use it.") : seen ? a.text() : "Every world teaches one ability.", has,
                    has ? "" : seen ? "You learn it in " + UiClient.worldName(a.world()) + ". Follow the story there." : "Follow the story of a world you have not seen yet."));
            first = false;
        }

        ItemStack belt = Accessories.stacks(mc.player).get(List.of(Accessories.PLACES).indexOf("belt"));
        boolean worn = belt.getItem() instanceof Accessories.Worn;
        out.add(new Entry("belt", "", "On your belt", worn ? belt.getHoverName().getString() : "Belt", worn ? id(belt) : "", "", worn ? "Works by itself while you wear it. Point at it in your inventory to read what it does." : "Works by itself while you wear it.", worn, worn ? "" : slot("belt")));
        return out;
    }

    private static Entry gear(String place, String card, int level, String key) {
        ItemStack s = Ride.item(place, Math.max(1, level));
        return new Entry(place, card, null, level > 0 ? s.getHoverName().getString() : place.equals("glider") ? "Glider" : "Hook on a Line", id(s), key, use(place), level > 0, place.equals("hook") && level > 0 ? "" : how(place, level));
    }

    /** For an empty place next to the picture of the player. */
    public static String slot(String place) {
        return switch (place) {
            case "glider", "hook" -> how(place, 0);
            case "ring", "amulet", "belt", "charm" -> "Strong enemies with a name carry them, and some lie in chests. Right click one to wear it.";
            default -> "";
        };
    }

    static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    static ItemStack stack(String id) {
        return id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    public static JournalScreen open(String id) {
        return JournalScreen.at("ABILITIES", id);
    }

    public static List<Line> rows() {
        return all().stream().map(e -> new Line(e.id, e.name, e.has ? "star" : "lock", e.head, !e.has, e.has ? e.item : "", e.has ? e.key : "")).toList();
    }

    public static String title(String id) {
        return all().stream().filter(e -> e.id.equals(id)).map(Entry::name).findFirst().orElse("");
    }

    /** Returns the y below the last thing drawn. */
    public static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        Entry e = all().stream().filter(x -> x.id.equals(id)).findFirst().orElse(null);
        if (e == null) return py;
        int x = px, y = py + 2;
        ItemStack s = stack(e.item);
        if (!s.isEmpty()) {
            big(g, s, px, y, e.has);
            x += 42;
        }
        g.drawString(Minecraft.getInstance().font, e.has ? e.key.isEmpty() ? "No key needed" : "Key" : "You do not have this yet", x, y + 3, e.has ? Paper.FAINT : Paper.RED, false);
        if (e.has && !e.key.isEmpty()) cap(g, e.key, x, y + 16);
        y += s.isEmpty() ? e.has && !e.key.isEmpty() ? 34 : 17 : 40;
        y += Paper.text(g, e.text, px, y, pw, e.has ? Paper.INK : Paper.FAINT) + 6;
        if (e.how.isEmpty()) return y;
        if (!e.has) {
            g.drawString(Minecraft.getInstance().font, "How to get it", px, y, Paper.BLUE, false);
            y += 11;
        }
        return y + Paper.text(g, e.how, px, y, pw, e.has ? Paper.FAINT : Paper.INK);
    }

    /** The picture of an item, twice as large, on a small sheet. */
    static void big(GuiGraphics g, ItemStack s, int x, int y, boolean has) {
        g.fill(x, y, x + 36, y + 36, 0xFFFFFBF0);
        g.renderOutline(x, y, 36, 36, Paper.BLUE);
        g.pose().pushPose();
        g.pose().translate(x + 2, y + 2, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(s, 0, 0);
        g.pose().popPose();
        if (has) return;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x + 1, y + 1, x + 35, y + 35, 0xA0E6DFCF);
        g.pose().popPose();
    }

    /** A key cap. Returns its width. */
    static int cap(GuiGraphics g, String key, int x, int y) {
        var font = Minecraft.getInstance().font;
        int w = font.width(key) + 8;
        g.fill(x, y, x + w, y + 14, Paper.BLUE);
        g.fill(x + 1, y + 1, x + w - 1, y + 12, Paper.WHITE);
        g.drawString(font, key, x + 4, y + 3, Paper.BLUE, false);
        return w;
    }
}
