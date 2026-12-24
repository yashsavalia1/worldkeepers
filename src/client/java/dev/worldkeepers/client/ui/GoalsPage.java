package dev.worldkeepers.client.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.mob.Screenplay;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.trades.TradesPage.Line;
import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Family;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.Tree;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** What to make next, chapter by chapter: boss, what it drops, what that makes, what that opens. Costs and locks are always read from {@link Forge}. */
public final class GoalsPage {
    /** Something to make. rank: the lower, the sooner it is worth it. better: what it does for you. lock: what has to happen first, or null. */
    record Goal(String id, String ns, String name, String better, ItemStack icon, List<Forge.Cost> cost, String lock, boolean done, int rank) {
        boolean ready() {
            return !done && lock == null && !cost.isEmpty() && missing().isEmpty();
        }

        List<Forge.Cost> missing() {
            return cost.stream().filter(c -> have(c) < c.need()).toList();
        }

        float part() {
            float need = 0, have = 0;
            for (Forge.Cost c : cost) {
                need += c.need();
                have += have(c);
            }
            return need == 0 ? 0 : have / need;
        }
    }

    /** What the end of a chapter leads to. hidden: a world whose name nobody has told yet. */
    private record Open(String id, String icon, String name, String text, boolean done, boolean hidden) {}

    private record Chapter(String ns, int act, boolean seen, List<String> bosses, List<String> stuff, List<Goal> goals, List<Open> opens) {
        int done() {
            return (int) (bosses.stream().filter(b -> Progress.wins(b) > 0).count() + goals.stream().filter(Goal::done).count());
        }

        int all() {
            return bosses.size() + goals.size();
        }
    }

    /** One picture in the tree. state: 0 later, 1 open, 2 next, 3 done. up: the pictures above that lead here. */
    private record Node(String key, String mob, ItemStack item, String icon, String name, String count, int state, boolean hidden, Set<String> up) {}

    /** A line of a quest's reward. good: what it is good for. */
    record Gift(ItemStack item, String icon, String name, String good) {}

    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int BOX = 26;
    private static Map<String, Chapter> chapters = Map.of();
    private static Goal next;
    private static long looked;
    /** The thing that was clicked, "" for the tree. */
    private static String picked = "";
    private static boolean flipped;

    private GoalsPage() {}

    // ---------------------------------------------------------------- what there is to make

    private static int have(Forge.Cost c) {
        Player p = Minecraft.getInstance().player;
        return p == null ? 0 : Math.min(c.need(), Forge.carried(p, c.item()));
    }

    private static String ns(String id) {
        return Progress.ns(id);
    }

    private static String clazz() {
        String mine = Keeper.local.getString("class");
        return mine.isEmpty() ? "swordsman" : mine;
    }

    private static void look() {
        Player p = Minecraft.getInstance().player;
        if (p == null || System.currentTimeMillis() - looked < 500) return;
        looked = System.currentTimeMillis();
        // The forge hides families nobody has held yet. Here they are asked for all the same.
        CompoundTag keeper = Keeper.local.copy(), flags = keeper.getCompound("flags");
        CombatSystem.FAMILIES.keySet().forEach(f -> flags.putBoolean("recipe:" + f, true));
        keeper.put("flags", flags);
        Map<String, Forge.Option> options = new LinkedHashMap<>();
        for (Forge.Option o : Forge.options(p, keeper, k -> Facts.client.getOrDefault(k, Facts.UNKNOWN))) options.putIfAbsent(o.key(), o);
        int slot = weapon(p);
        ItemStack held = slot < 0 ? ItemStack.EMPTY : p.getInventory().getItem(slot);
        Map<String, Chapter> out = new LinkedHashMap<>();
        List<String> worlds = Progress.worlds().stream().filter(ns -> ns.equals("firstmark") || family(ns) != null).sorted(Comparator.comparingInt(GoalsPage::act)).toList();
        for (String ns : worlds) {
            List<Goal> goals = new ArrayList<>();
            Goal weapon = weapon(ns, options, held, slot);
            if (weapon != null) goals.add(weapon);
            armour(ns, options, p, goals);
            int extra = 0;
            for (Forge.Option o : options.values()) {
                String id = BuiltInRegistries.ITEM.getKey(o.result().getItem()).toString();
                if (o.tab() != Forge.Tab.RECIPES || !ns(id).equals(ns) || o.result().getItem() instanceof Armour.Piece || extra++ >= 3) continue;
                goals.add(new Goal("craft:" + id, ns, o.result().getHoverName().getString(), "", o.result(), o.cost(), o.lock(), Progress.owned(id) || Forge.carried(p, id) > 0, 99));
            }
            Set<String> stuff = new LinkedHashSet<>();
            for (Goal g : goals) g.cost.forEach(c -> stuff.add(c.item()));
            List<String> bosses = Content.objects(Content.file(ns), "mobs").stream().filter(m -> Content.str(m, "kind", "").equals("boss")).map(m -> Content.str(m, "id", "")).toList();
            out.put(ns, new Chapter(ns, act(ns), Progress.visited(ns), bosses, List.copyOf(stuff), goals, opens(ns, worlds)));
        }
        chapters = out;
        next = out.values().stream().filter(Chapter::seen).flatMap(c -> c.goals.stream()).filter(g -> !g.done && g.lock == null && g.rank < 99 && !g.cost.isEmpty())
                .min(Comparator.comparingInt(Goal::rank).thenComparing(g -> !g.ready()).thenComparingDouble(g -> -g.part())).orElse(null);
    }

    private static int act(String ns) {
        return Content.integer(Content.world(ns), "act", 0);
    }

    private static Family family(String ns) {
        for (Family f : CombatSystem.FAMILIES.values()) if (f.id.startsWith(ns + ":") && !(f instanceof Relic)) return f;
        return null;
    }

    /** The best weapon of the player's class in the bag, or -1. */
    private static int weapon(Player p) {
        int best = -1;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.getItem() instanceof Weapon w && w.type.owner.equals(clazz()) && (best < 0 || CombatSystem.tier(s) > CombatSystem.tier(p.getInventory().getItem(best)))) best = i;
        }
        return best;
    }

    private static String harder(int from, int to) {
        return Balance.TIERS[to] + ". A good hit does " + (int) Balance.weapon(to) + " damage" + (from < 0 ? "." : " instead of " + (int) Balance.weapon(from) + ".");
    }

    private static Goal weapon(String ns, Map<String, Forge.Option> options, ItemStack held, int slot) {
        int tier = held.isEmpty() ? -1 : CombatSystem.tier(held);
        String type = held.getItem() instanceof Weapon w ? w.type.id() : "";
        Family f = family(ns);
        if (f == null) {
            // Firstmark has no metal of its own: whatever its forge lifts a plain weapon with.
            Forge.Option way = null;
            for (Forge.Option o : options.values()) if (tier == 0 && o.key().startsWith("u:" + slot + ":") && o.cost().stream().allMatch(c -> List.of(ns, "worldkeepers", "minecraft").contains(ns(c.item())))) way = o;
            if (way != null) return new Goal("weapon:" + ns, ns, "Better " + type, harder(0, 1), way.result(), way.cost(), way.lock(), false, -1);
            return tier < 1 ? null : new Goal("weapon:" + ns, ns, "Better " + type, "", held, List.of(), null, true, 0);
        }
        String best = "";
        for (JsonObject w : Content.objects(f.json, "weapons")) {
            String id = Content.str(w, "item", "");
            Weapon item = CombatSystem.WEAPONS.get(id);
            if (item != null && item.type.owner.equals(clazz()) && (best.isEmpty() || item.type.id().equals(type))) best = id;
        }
        if (best.isEmpty()) return null;
        int rank = 4 * f.home - 5;
        if (tier >= f.home) return new Goal("weapon:" + ns, ns, Progress.itemName(best), harder(-1, f.home), Pages.stack(best), List.of(), null, true, rank);
        Forge.Option up = tier == f.home - 1 ? options.get("u:" + slot + ":" + f.id) : null, make = options.get("w:" + best);
        if (up != null) return new Goal("weapon:" + ns, ns, "Better " + type, harder(tier, f.home), up.result(), up.cost(), up.lock(), false, rank);
        return make == null ? null : new Goal("weapon:" + ns, ns, Progress.itemName(best), harder(tier, f.home), make.result(), make.cost(), make.lock(), false, rank);
    }

    private static Armour.Weight weight(Player p) {
        for (ItemStack s : p.getArmorSlots()) if (s.getItem() instanceof Armour.Piece a) return a.weight;
        return switch (clazz()) {
            case "guardian", "swordsman" -> Armour.Weight.HEAVY;
            case "archer", "summoner" -> Armour.Weight.MEDIUM;
            default -> Armour.Weight.LIGHT;
        };
    }

    private static void armour(String ns, Map<String, Forge.Option> options, Player p, List<Goal> goals) {
        Armour.Weight weight = weight(p);
        for (EquipmentSlot at : WORN) for (var e : Armour.ALL.entrySet()) {
            Armour.Piece a = e.getValue();
            if (!e.getKey().startsWith(ns + ":") || a.weight != weight || a.getEquipmentSlot() != at) continue;
            Forge.Option o = options.get("a:" + e.getKey());
            ItemStack icon = Pages.stack(e.getKey()), worn = p.getItemBySlot(at);
            int home = CombatSystem.tier(icon);
            boolean done = Forge.carried(p, e.getKey()) > 0 || worn.getItem() instanceof Armour.Piece && CombatSystem.tier(worn) >= home;
            if (o != null || done) goals.add(new Goal("armour:" + ns + ":" + at.getName(), ns, Progress.itemName(e.getKey()), Balance.TIERS[home] + " armour. Hits hurt less.", icon, o == null || done ? List.of() : o.cost(), o == null || done ? null : o.lock(), done, Math.max(0, 4 * home - 2)));
            break;
        }
    }

    private static List<Open> opens(String ns, List<String> worlds) {
        List<Open> out = new ArrayList<>();
        for (JsonObject q : Content.objects(Content.file(ns), "quests")) for (String r : Content.strings(q, "reward")) {
            Tree.Ability a = r.startsWith("flag:ability_") ? Tree.ABILITIES.get(r.substring(13)) : null;
            if (a != null) out.add(new Open("ability:" + a.id(), "sun", a.name(), a.text() + " You get this ability for the quest \"" + Content.str(q, "name", "") + "\".", Keeper.local.getCompound("flags").getBoolean("ability_" + a.id()), false));
        }
        int at = worlds.indexOf(ns), act = act(ns);
        boolean last = at + 1 >= worlds.size();
        int then = last ? -1 : act == 0 ? act(worlds.get(at + 1)) : worlds.stream().mapToInt(GoalsPage::act).filter(n -> n > act).min().orElse(-1);
        for (String w : worlds) {
            if (act(w) != then || act == 0 && then == 0 && !w.equals(worlds.get(at + 1))) continue;
            boolean seen = Progress.visited(w);
            out.add(new Open("world:" + w, seen ? "gate" : "question", seen ? UiClient.worldName(w) : "A new world", seen ? "You have been there. It has its own chapter here." : then < 2 ? "The story opens the way there." : "Settle two worlds of the act before, and the way opens.", seen, !seen));
        }
        if (then < 0) out.add(new Open("end:all", "crown", "The end of the story", "This is the last chapter.", !Facts.client.getOrDefault("worldkeepers:ending", Facts.UNKNOWN).equals(Facts.UNKNOWN), false));
        return out;
    }

    private static Goal goal(String id) {
        for (Chapter c : chapters.values()) for (Goal g : c.goals) if (g.id.equals(id)) return g;
        return null;
    }

    // ---------------------------------------------------------------- the one thing on the screen

    private static String pin = "", save = "";

    private static Path file() {
        return FabricLoader.getInstance().getGameDir().resolve("worldkeepers/map").resolve(save.replaceAll("[^A-Za-z0-9_-]", "_")).resolve("goal.txt");
    }

    private static void read() {
        String now = Content.str(UiClient.map, "save", "");
        if (now.isEmpty() || now.equals(save)) return;
        save = now;
        pin = "";
        try {
            if (Files.exists(file())) pin = Files.readString(file()).trim();
        } catch (IOException e) {
            Worldkeepers.LOG.warn("Pinned goal not read: {}", e.toString());
        }
    }

    private static void pin(String id) {
        pin = id;
        if (save.isEmpty()) return;
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), id);
        } catch (IOException e) {
            Worldkeepers.LOG.warn("Pinned goal not saved: {}", e.toString());
        }
    }

    /** What stands under the quest, line by line. Empty without a pin. */
    static List<String> pinned() {
        Goal g = pin.isEmpty() ? null : goal(pin);
        if (g == null || g.done) return List.of();
        if (g.lock != null) return List.of(g.name + ": " + g.lock);
        List<Forge.Cost> missing = g.missing();
        if (missing.isEmpty()) return List.of(g.name, "Ready: go to a forge");
        List<String> out = new ArrayList<>();
        for (Forge.Cost c : missing) out.add((out.isEmpty() ? g.name + ": " : "") + have(c) + " of " + c.need() + " " + Progress.itemName(c.item()));
        return out;
    }

    static boolean ready() {
        Goal g = goal(pin);
        return g != null && g.ready();
    }

    // ---------------------------------------------------------------- after a boss

    private static final Set<String> WON = new LinkedHashSet<>();
    private static Set<String> known;
    private static int calm;
    /** The tours that play whole stories by themselves close no pages. */
    private static boolean tour = System.getProperty("harness.out") != null;

    static void reset() {
        known = null;
        WON.clear();
        chapters = Map.of();
        next = null;
        looked = 0;
        pin = save = picked = "";
    }

    static void tick(Minecraft mc) {
        read();
        if (!pin.isEmpty()) {
            look();
            Goal g = goal(pin);
            if (g != null && g.done) pin("");
        }
        if (!Keeper.local.getBoolean("own")) return;
        Set<String> beaten = Keeper.local.getCompound("bosses").getAllKeys();
        if (known == null) known = new HashSet<>(beaten);
        for (String b : beaten) if (known.add(b) && Content.str(Content.get("mobs", b), "kind", "").equals("boss")) WON.add(b);
        if (WON.isEmpty()) return;
        boolean quiet = mc.screen == null && mc.player.isAlive() && mc.player.hurtTime == 0 && mc.player.onGround() && !Hud.boss(mc) && !Hud.arriving() && !Hud.naming() && !Hud.praising() && Screenplay.rises() == 0 && !StoryClient.talks();
        calm = quiet ? calm + 1 : 0;
        if (calm < 100) return;
        calm = 0;
        List<String> won = List.copyOf(WON);
        WON.clear();
        if (!tour) mc.setScreen(new Won(won));
    }

    // ---------------------------------------------------------------- rewards

    /** The reward of a quest whose note only carries its words. */
    public static List<String> reward(String name, String why) {
        for (JsonObject q : Content.all("quests").values()) if (Content.str(q, "name", "").equals(name) && Content.str(q, "why", "").equals(why)) return Content.strings(q, "reward");
        return List.of();
    }

    /** Null for what happens unseen. */
    static Gift gift(String r) {
        if (r.startsWith("xp:")) return new Gift(ItemStack.EMPTY, "star", r.substring(3) + " XP", "XP raises your level. Every level gives a skill point.");
        if (r.startsWith("flag:ability_")) {
            Tree.Ability a = Tree.ABILITIES.get(r.substring(13));
            return a == null ? null : new Gift(ItemStack.EMPTY, "sun", "Ability: " + a.name(), a.text());
        }
        if (r.startsWith("resident:")) return new Gift(ItemStack.EMPTY, "person", Doll.name(r.substring(9)) + " comes to stay", "Somebody new to talk to at home.");
        String id = r.split("\\*")[0].trim();
        if (!id.matches("[a-z0-9_]+:[a-z0-9_/]+") || !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))) return null;
        return new Gift(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))), "", (r.contains("*") ? r.substring(r.indexOf('*') + 1).trim() : "1") + " " + Progress.itemName(id), use(id));
    }

    /** One line about the best of a reward. */
    public static String good(List<String> rewards) {
        String best = "";
        for (String r : rewards) {
            Gift o = gift(r);
            if (o == null || o.good.isEmpty() || r.startsWith("xp:") || r.startsWith("resident:")) continue;
            if (r.startsWith("flag:")) return "New " + o.name.toLowerCase(Locale.ROOT).replaceFirst(": .*", "") + o.name.substring(o.name.indexOf(':')) + ". It is in the journal under Abilities.";
            if (best.isEmpty()) best = o.item.getHoverName().getString() + ": " + o.good;
        }
        return best;
    }

    /** What a thing is good for, in one sentence. "" when nobody knows. */
    static String use(String item) {
        look();
        if (next != null) for (Forge.Cost c : next.cost) if (c.item().equals(item)) return "For your next upgrade, " + next.name + ". You have " + have(c) + " of " + c.need() + ".";
        for (Chapter ch : chapters.values()) if (ch.seen) for (Goal g : ch.goals) if (!g.done && g.cost.stream().anyMatch(c -> c.item().equals(item))) return "For " + g.name + ", at a forge.";
        if (item.equals("worldkeepers:coin")) return "Money. Shops and forges take it.";
        for (Family f : CombatSystem.FAMILIES.values()) for (String k : new String[]{"metal", "boss", "puzzle"}) if (Content.str(f.json, k, "").equals(item)) return "For weapons and armour at a forge. Keep it.";
        ItemStack s = Pages.stack(item);
        if (s.getItem() instanceof Weapon) return "A weapon. Hold it to fight.";
        if (s.getItem() instanceof Armour.Piece) return "Armour. Wear it.";
        for (String section : new String[]{"accessories", "gear"}) if (Content.get(section, item) != null) return Content.str(Content.get(section, item), "text", "");
        if (s.has(DataComponents.FOOD)) return "Food. Eat it when you are hurt or hungry.";
        List<String> makes = new ArrayList<>();
        for (String ns : Content.namespaces()) for (JsonObject r : Content.objects(Content.file(ns), "recipes")) if (makes.size() < 2 && Content.strings(r, "in").stream().anyMatch(i -> i.split("\\*")[0].equals(item))) makes.add(Progress.itemName(Content.str(r, "out", "")));
        return makes.isEmpty() ? "" : "You can make " + String.join(" and ", makes) + " with it.";
    }

    // ---------------------------------------------------------------- the list on the left

    public static List<Line> rows() {
        looked = 0;
        look();
        List<Line> out = new ArrayList<>();
        out.add(new Line("next", "Your next step", "star", null, false, "", ""));
        int act = -1;
        for (Chapter c : chapters.values()) {
            String head = act == c.act ? null : c.act == 0 ? "The beginning" : "Act " + List.of("I", "II", "III", "IV").get(Mth.clamp(c.act, 1, 4) - 1);
            act = c.act;
            out.add(new Line(c.ns, c.seen ? UiClient.worldName(c.ns) : "Not seen yet", c.seen ? c.done() >= c.all() ? "check" : "gate" : "lock", head, !c.seen, "", c.seen ? c.done() + "/" + c.all() : ""));
        }
        return out;
    }

    public static String title(String id) {
        Chapter c = chapters.get(id);
        return id.equals("next") ? "Your next step" : c == null ? "" : c.seen ? UiClient.worldName(id) : "Not seen yet";
    }

    /** Back to the tree, when another row or tab is opened. */
    static void back() {
        picked = "";
        flipped = false;
    }

    /** True once after a click that turned the page. */
    static boolean turned() {
        boolean now = flipped;
        flipped = false;
        return now;
    }

    private static void open(String key) {
        picked = key;
        flipped = true;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1f));
    }

    /** Returns the y below the last thing drawn. */
    public static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        look();
        if (!picked.isEmpty()) {
            Pages.link(g, "< Back", px + 6 + Minecraft.getInstance().font.width("< Back"), py, mx, my, () -> open(""));
            return page(g, picked, px, py + 16, pw, mx, my);
        }
        if (id.equals("next")) return next(g, px, py, pw, mx, my);
        Chapter c = chapters.get(id);
        return c == null ? py : tree(g, c, px, py, pw, mx, my);
    }

    private static int next(GuiGraphics g, int px, int py, int pw, int mx, int my) {
        int ty = py;
        if (Keeper.local.getString("class").isEmpty()) ty = Pages.note(g, "person", "You have no class yet. Follow the story, somebody will offer you one.", px, ty, pw, Paper.RED) + 2;
        if (next == null) {
            String lock = chapters.values().stream().filter(c -> c.seen).flatMap(c -> c.goals.stream()).filter(o -> !o.done && o.lock != null).map(Goal::lock).findFirst().orElse("");
            ty += Paper.text(g, "Your gear is as good as it can be for now. Follow the story: the next world brings the next upgrade.", px, ty, pw, Paper.INK) + 5;
            return lock.isEmpty() ? ty : Pages.note(g, "lock", lock, px, ty, pw, Paper.RED);
        }
        ty += Paper.text(g, next.ready() ? "You have everything for this:" : "This helps you the most now:", px, ty, pw, Paper.FAINT) + 5;
        return make(g, next, px, ty, pw, mx, my, true);
    }

    // ---------------------------------------------------------------- the tree

    private static int tree(GuiGraphics g, Chapter c, int px, int py, int pw, int mx, int my) {
        Set<String> way = new HashSet<>();
        if (next != null && next.ns.equals(c.ns)) {
            way.add(next.id);
            for (Forge.Cost m : next.missing()) {
                way.add("item:" + m.item());
                c.bosses.stream().filter(b -> gives(b, m.item())).findFirst().ifPresent(b -> way.add("boss:" + b));
            }
        }
        List<Node> bosses = new ArrayList<>(), stuff = new ArrayList<>(), goals = new ArrayList<>(), opens = new ArrayList<>();
        for (String b : c.bosses) {
            boolean won = Progress.wins(b) > 0;
            bosses.add(new Node("boss:" + b, b, ItemStack.EMPTY, "skull", c.seen ? Doll.name(b) : "", "", won ? 3 : !c.seen ? 0 : way.contains("boss:" + b) ? 2 : 1, !c.seen, Set.of()));
        }
        for (String i : c.stuff) {
            Set<String> up = new HashSet<>();
            for (String b : c.bosses) if (gives(b, i)) up.add("boss:" + b);
            int most = c.goals.stream().filter(o -> !o.done).flatMap(o -> o.cost.stream()).filter(o -> o.item().equals(i)).mapToInt(Forge.Cost::need).max().orElse(0), have = Minecraft.getInstance().player == null ? 0 : Forge.carried(Minecraft.getInstance().player, i);
            stuff.add(new Node("item:" + i, "", Pages.stack(i), "", c.seen ? Progress.itemName(i) : "", c.seen && most > 0 ? have + "/" + most : "", !c.seen ? 0 : way.contains("item:" + i) ? 2 : most == 0 || have >= most ? 3 : 1, !c.seen, up));
        }
        for (Goal o : c.goals) {
            Set<String> up = new HashSet<>();
            o.cost.forEach(m -> up.add("item:" + m.item()));
            goals.add(new Node(o.id, "", o.icon, "", c.seen ? o.name : "", o.ready() ? "ready" : "", o.done ? 3 : !c.seen || o.lock != null ? 0 : way.contains(o.id) ? 2 : 1, !c.seen, up));
        }
        Set<String> gear = new HashSet<>();
        c.goals.stream().filter(o -> !o.id.startsWith("craft:")).forEach(o -> gear.add(o.id));
        for (Open o : c.opens) opens.add(new Node(o.id, "", ItemStack.EMPTY, c.seen ? o.icon : "question", c.seen ? o.name : "", "", o.done ? 3 : c.seen && !o.hidden ? 1 : 0, !c.seen, gear));
        int ty = py;
        if (!c.seen) ty += Paper.text(g, "You have not been here. This is its shape. The names come when you arrive.", px, ty, pw, Paper.FAINT) + 5;
        else ty = legend(g, px, ty, pw) + 4;
        List<List<Node>> layers = new ArrayList<>(List.of(bosses, stuff, goals, opens));
        String[] heads = {"1. Beat", "2. Collect", "3. Make", "4. This opens"};
        Map<String, int[]> at = new HashMap<>();
        int[] tops = new int[4];
        boolean names = pw >= 210 && c.seen;
        int cell = names ? 54 : BOX + 5, tall = names ? BOX + 17 : BOX + 8, per = Math.max(1, pw / cell);
        for (int l = 0; l < 4; l++) {
            List<Node> layer = layers.get(l);
            if (layer.isEmpty()) continue;
            tops[l] = ty;
            ty += 16;
            for (int i = 0; i < layer.size(); i++) {
                int row = i / per, n = Math.min(per, layer.size() - row * per);
                at.put(layer.get(i).key, new int[]{px + (pw - n * cell) / 2 + i % per * cell + (cell - BOX) / 2, ty + row * tall});
            }
            ty += (layer.size() + per - 1) / per * tall + 1;
        }
        String over = "";
        for (List<Node> layer : layers) for (Node n : layer) if (inside(at.get(n.key), mx, my)) over = n.key;
        // Plain lines first, the ones that matter on top of them.
        for (int pass = 0; pass < 3; pass++) for (List<Node> layer : layers) for (Node n : layer) for (String u : n.up) {
            int[] a = at.get(u), b = at.get(n.key);
            if (a == null || b == null) continue;
            boolean lit = u.equals(over) || n.key.equals(over), gold = way.contains(u) && way.contains(n.key);
            if ((lit ? 2 : gold ? 1 : 0) == pass) lines(g, a, b, names ? 16 : 0, lit ? Paper.RED : gold ? 0xFFD79A2B : 0x382F5D8C, pass > 0 ? 2 : 1);
        }
        for (int l = 0; l < 4; l++) if (!layers.get(l).isEmpty()) {
            g.fill(px - 1, tops[l], px + (int) Paper.lettersWidth(heads[l], 7) + 3, tops[l] + 10, 0xFFEFE9DC);
            Paper.letters(g, heads[l], px, tops[l] + 1, 7, Paper.BLUE);
        }
        for (List<Node> layer : layers) for (Node n : layer) node(g, n, at.get(n.key), names ? cell : 0, n.key.equals(over));
        return ty;
    }

    private static boolean inside(int[] at, int mx, int my) {
        return at != null && mx >= at[0] && mx < at[0] + BOX && my >= at[1] && my < at[1] + BOX;
    }

    private static boolean gives(String boss, String item) {
        JsonObject o = Content.get("mobs", boss);
        for (String key : new String[]{"first", "drops"}) for (JsonElement e : Content.list(o, key)) if (e.getAsJsonArray().get(0).getAsString().equals(item)) return true;
        return false;
    }

    private static int legend(GuiGraphics g, int px, int py, int pw) {
        int cols = pw >= 180 ? 4 : 2;
        for (int s = 3; s >= 0; s--) {
            String word = new String[]{"later", "open", "next", "done"}[s];
            int x = px + (3 - s) % cols * (pw / cols), y = py + (3 - s) / cols * 11;
            g.fill(x, y, x + 8, y + 8, fill(s));
            g.renderOutline(x, y, 8, 8, edge(s));
            Paper.line(g, word, x + 11, y, pw / cols - 13, Paper.FAINT);
        }
        return py + (cols == 4 ? 12 : 23);
    }

    private static int fill(int state) {
        return switch (state) {
            case 3 -> 0xFFD5E3C8;
            case 2 -> 0xFFFFE7AE;
            case 1 -> 0xFFFBF7EC;
            default -> 0xFFD9D4C8;
        };
    }

    private static int edge(int state) {
        return switch (state) {
            case 3 -> Paper.GREEN;
            case 2 -> 0xFFD79A2B;
            case 1 -> Paper.BLUE;
            default -> 0xFFA8A194;
        };
    }

    /** Down, across, down. name: the room of the words under a picture. */
    private static void lines(GuiGraphics g, int[] a, int[] b, int name, int color, int thick) {
        int ax = a[0] + BOX / 2, bx = b[0] + BOX / 2, mid = b[1] - 5;
        g.fill(ax, a[1] + BOX + name, ax + thick, mid, color);
        g.fill(Math.min(ax, bx), mid, Math.max(ax, bx) + thick, mid + thick, color);
        g.fill(bx, mid, bx + thick, b[1], color);
    }

    private static void node(GuiGraphics g, Node n, int[] at, int cell, boolean over) {
        int x = at[0], y = at[1];
        g.fill(x, y, x + BOX, y + BOX, over ? 0xFFFFFFFF : fill(n.state));
        g.renderOutline(x, y, BOX, BOX, edge(n.state));
        if (n.state == 2) {
            float beat = UiOptions.now.calm ? 1 : .6f + .4f * Mth.sin(System.currentTimeMillis() % 6283 / 250f);
            g.renderOutline(x - 1, y - 1, BOX + 2, BOX + 2, (int) (beat * 255) << 24 | 0xD79A2B);
            g.renderOutline(x - 2, y - 2, BOX + 4, BOX + 4, (int) (beat * 120) << 24 | 0xD79A2B);
        }
        if (!n.mob.isEmpty()) {
            if (!Doll.draw(g, n.mob, x + 2, y + 2, BOX - 4, BOX - 4, -22, n.hidden || !Progress.seen(n.mob))) Paper.icon(g, "skull", x + 5, y + 5, 16, 0xFFFFFFFF);
        } else if (!n.item.isEmpty()) Doll.item(g, n.item, x + BOX / 2f, y + BOX / 2f, 18, 0, n.hidden);
        else Paper.icon(g, n.icon, x + 5, y + 5, 16, n.state == 0 ? 0x90FFFFFF : 0xFFFFFFFF);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (n.state == 3) Paper.icon(g, "check", x + BOX - 9, y - 3, 11, 0xFFFFFFFF);
        if (!n.count.isEmpty()) {
            int wide = Minecraft.getInstance().font.width(n.count);
            float k = Math.min(1, (BOX - 2f) / wide);
            g.pose().pushPose();
            g.pose().translate(x + BOX - 1 - wide * k, y + BOX - 1 - 8 * k, 0);
            g.pose().scale(k, k, 1);
            g.fill(-1, -1, wide, 8, 0xD0FBF7EC);
            g.drawString(Minecraft.getInstance().font, n.count, 0, 0, n.count.equals("ready") ? Paper.GREEN : Paper.INK, false);
            g.pose().popPose();
        }
        g.pose().popPose();
        if (cell > 0 && !n.name.isEmpty()) Paper.centered(g, n.name, x + (BOX - cell) / 2 + 2, y + BOX + 5, cell - 4, n.state == 0 ? Paper.FAINT : Paper.INK);
        if (over) Pages.tip = n.hidden ? List.of("Not seen yet") : List.of(n.name, n.state == 3 ? "Done. Click to look." : n.state == 2 ? "Next! Click to see how." : "Click to see how.");
        if (!n.hidden) Pages.SPOTS.add(new Pages.Spot(x, y, x + BOX, y + BOX, () -> open(n.key)));
    }

    // ---------------------------------------------------------------- one thing

    private static int page(GuiGraphics g, String key, int px, int py, int pw, int mx, int my) {
        String id = key.substring(key.indexOf(':') + 1);
        if (key.startsWith("boss:")) return boss(g, id, px, py, pw, mx, my);
        if (key.startsWith("item:")) return item(g, id, px, py, pw, mx, my);
        for (Chapter c : chapters.values()) for (Open o : c.opens) if (o.id.equals(key)) {
            int ty = title(g, ItemStack.EMPTY, o.icon, o.name, o.done ? "Done" : "", px, py, pw);
            return ty + Paper.text(g, o.text, px, ty, pw, Paper.INK) + 4;
        }
        Goal goal = goal(key);
        return goal == null ? py : make(g, goal, px, py, pw, mx, my, true);
    }

    private static int title(GuiGraphics g, ItemStack item, String icon, String name, String line, int px, int py, int pw) {
        Paper.frame(g, px, py, 32, 32);
        if (item.isEmpty()) Paper.icon(g, icon, px + 6, py + 6, 20, 0xFFFFFFFF);
        else Doll.item(g, item, px + 16, py + 16, 24, 0, false);
        int rows = Paper.text(g, name, px + 38, py + 3, pw - 40, Paper.INK);
        rows += Paper.text(g, line, px + 38, py + 4 + rows, pw - 40, Paper.FAINT);
        return py + Math.max(38, rows + 9);
    }

    /** What to make: what it needs, how much is there, and where the rest is. */
    private static int make(GuiGraphics g, Goal o, int px, int py, int pw, int mx, int my, boolean ways) {
        int ty = title(g, o.icon, "", o.name, o.better, px, py, pw);
        if (o.done) return Pages.note(g, "check", "Done. You have this, or something better.", px, ty, pw, Paper.GREEN);
        if (o.lock != null) ty = Pages.note(g, "lock", "The forge cannot do this yet. " + o.lock, px, ty, pw, Paper.RED) + 2;
        if (o.ready()) ty = Pages.note(g, "check", "Ready: go to a forge and right-click it. Marta has one in Firstmark" + (Progress.visited("workshop") ? ", and one stands in the Workshop." : "."), px, ty, pw, Paper.GREEN) + 2;
        boolean on = o.id.equals(pin);
        Pages.link(g, on ? "Take it off the screen" : "Keep it on the screen", px + 15 + Minecraft.getInstance().font.width(on ? "Take it off the screen" : "Keep it on the screen"), ty, mx, my, () -> pin(on ? "" : o.id));
        Paper.icon(g, "flag", px, ty - 1, 11, on ? 0xFFFFFFFF : 0x90FFFFFF);
        ty += 17;
        Paper.letters(g, "You need", px, ty, 7, Paper.BLUE);
        ty += 12;
        for (Forge.Cost c : o.cost) ty = cost(g, c, px, ty, pw, mx, my, ways);
        return ty;
    }

    private static int cost(GuiGraphics g, Forge.Cost c, int px, int ty, int pw, int mx, int my, boolean ways) {
        int have = have(c);
        boolean full = have >= c.need();
        String count = have + " of " + c.need();
        int wide = Minecraft.getInstance().font.width(count), from = ty;
        g.renderItem(Pages.stack(c.item()), px, ty);
        if (mx >= px && mx < px + pw && my >= ty && my < ty + 17) g.fill(px + 18, ty, px + pw, ty + 17, 0x1C2F5D8C);
        Paper.line(g, Progress.itemName(c.item()), px + 20, ty + 1, pw - 28 - wide, Paper.INK);
        g.drawString(Minecraft.getInstance().font, count, px + pw - 4 - wide, ty + 1, full ? Paper.GREEN : Paper.RED, false);
        Paper.bar(g, px + 20, ty + 11, pw - 24, 5, have / (float) c.need(), full ? Paper.GREEN : Paper.GOLD);
        ty += 20;
        if (ways && !full) ty = ways(g, c.item(), 2, px + 20, ty, pw - 22);
        Pages.SPOTS.add(new Pages.Spot(px, from, px + pw, from + 17, () -> open("item:" + c.item())));
        return ty + 3;
    }

    private static int ways(GuiGraphics g, String item, int most, int px, int py, int pw) {
        List<Progress.Way> ways = Progress.ways(item, most);
        if (ways.isEmpty()) return Pages.note(g, "question", Progress.plain(item), px, py, pw, Paper.FAINT);
        for (Progress.Way w : ways) py = Pages.note(g, w.icon(), w.text(), px, py, pw, 0xFF5C564B);
        return py;
    }

    private static int item(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        Player p = Minecraft.getInstance().player;
        int ty = title(g, Pages.stack(id), "", Progress.itemName(id), "You have " + (p == null ? 0 : Forge.carried(p, id)) + " in your bag.", px, py, pw);
        Paper.letters(g, "Where to get it", px, ty, 7, Paper.BLUE);
        ty = ways(g, id, 6, px, ty + 12, pw) + 4;
        List<Goal> uses = chapters.values().stream().filter(c -> c.seen).flatMap(c -> c.goals.stream()).filter(o -> !o.done && o.cost.stream().anyMatch(c -> c.item().equals(id))).toList();
        if (uses.isEmpty()) return use(id).isEmpty() ? ty : Pages.note(g, "gear", use(id), px, ty, pw, Paper.INK);
        Paper.letters(g, "What it makes", px, ty, 7, Paper.BLUE);
        ty += 12;
        for (Goal o : uses) {
            int need = o.cost.stream().filter(c -> c.item().equals(id)).mapToInt(Forge.Cost::need).findFirst().orElse(0), y = ty;
            Doll.item(g, o.icon, px + 8, ty + 8, 16, 0, false);
            if (mx >= px && mx < px + pw && my >= y && my < y + 17) g.fill(px + 18, ty, px + pw, ty + 17, 0x1C2F5D8C);
            Paper.line(g, o.name + " (needs " + need + ")", px + 20, ty + 5, pw - 24, Paper.INK);
            Pages.SPOTS.add(new Pages.Spot(px, y, px + pw, y + 17, () -> open(o.id)));
            ty += 18;
        }
        return ty;
    }

    private static int boss(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        int ty = py, wins = Progress.wins(id);
        Paper.frame(g, px, ty, pw, 74);
        if (!Doll.draw(g, id, px + 6, ty + 5, pw - 12, 64, -22, !Progress.seen(id))) Paper.icon(g, "skull", px + pw / 2f - 12, ty + 25, 24, 0xFFFFFFFF);
        ty += 80;
        ty += Paper.text(g, Doll.name(id), px, ty, pw, Paper.INK) + 2;
        ty = Pages.note(g, wins > 0 ? "check" : "skull", wins > 0 ? "Beaten. The stone at its place shows the same fight again, for more of what it leaves." : "Not beaten yet.", px, ty, pw, wins > 0 ? Paper.GREEN : Paper.RED);
        ty = Pages.note(g, "map", Progress.home(id), px, ty, pw, Paper.INK) + 3;
        JsonObject o = Content.get("mobs", id);
        String key = wins == 0 && !Content.list(o, "first").isEmpty() ? "first" : "drops";
        Paper.letters(g, wins == 0 ? "The first win gives you" : "Every win gives you", px, ty, 7, Paper.BLUE);
        return spoils(g, o, key, px, ty + 12, pw, mx, my);
    }

    /** What a boss leaves, one line each. A click leads to the thing. */
    private static int spoils(GuiGraphics g, JsonObject boss, String key, int px, int ty, int pw, int mx, int my) {
        int cols = pw >= 250 ? 2 : 1, cw = pw / cols, i = 0, from = px;
        for (JsonElement e : Content.list(boss, key)) {
            var d = e.getAsJsonArray();
            String id = d.get(0).getAsString();
            if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))) continue;
            if (i > 0 && i % cols == 0) ty += 18;
            px = from + i++ % cols * cw;
            int least = d.size() > 1 ? d.get(1).getAsInt() : 1, most = d.size() > 2 ? d.get(2).getAsInt() : least, y = ty;
            boolean luck = d.size() > 3 && d.get(3).getAsDouble() < 1;
            g.renderItem(Pages.stack(id), px, ty);
            if (mx >= px && mx < px + cw && my >= y && my < y + 17) g.fill(px + 18, ty, px + cw - 2, ty + 17, 0x1C2F5D8C);
            Paper.line(g, (least == most ? "" + least : least + " to " + most) + " " + Progress.itemName(id) + (luck ? ", with luck" : ""), px + 20, ty + 5, cw - 24, Paper.INK);
            Pages.SPOTS.add(new Pages.Spot(px, y, px + cw, y + 17, () -> open("item:" + id)));
        }
        return ty + (i > 0 ? 21 : 3);
    }

    // ---------------------------------------------------------------- the page after a boss

    /** Opens by itself when it is calm after a first win. */
    static final class Won extends Screen {
        private final List<String> bosses;
        private final Paper.Scroll scroll = new Paper.Scroll();
        private int x, y, w, h;

        Won(List<String> bosses) {
            super(Component.literal("Beaten"));
            this.bosses = bosses;
        }

        @Override
        protected void init() {
            looked = 0;
            back();
            w = Math.min(330, width - 16);
            h = Math.min(320, height - 16);
            x = (width - w) / 2;
            y = (height - h) / 2;
            scroll.place(x + 12, y + 36, w - 24, h - 66);
            int half = (w - 32) / 2;
            addRenderableWidget(Paper.button("Show the goals", x + 12, y + h - 26, half, 17, () -> minecraft.setScreen(JournalScreen.at("GOALS", "next"))));
            addRenderableWidget(Paper.button("Go on (E)", x + w - 12 - half, y + h - 26, half, 17, this::onClose));
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
            Paper.dim(g);
            Paper.panel(g, x, y, w, h);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partial) {
            super.render(g, mx, my, partial);
            look();
            Pages.SPOTS.clear();
            Pages.tip = List.of();
            Paper.fitted(g, "You beat " + (bosses.size() == 1 ? Doll.name(bosses.getFirst()) : bosses.size() + " bosses") + "!", x + 14, y + 13, 11, w - 28, Paper.RED);
            int hx = scroll.over(mx, my) ? mx : -99, hy = scroll.over(mx, my) ? my : -99, px = scroll.x + 2, pw = scroll.w - 10, top = scroll.y - scroll.offset(), ty = top + 2;
            scroll.begin(g);
            Paper.letters(g, "It left you", px, ty, 7, Paper.BLUE);
            ty += 12;
            for (String b : bosses) ty = spoils(g, Content.get("mobs", b), "first", px, ty, pw, hx, hy);
            List<Goal> can = chapters.values().stream().filter(c -> c.seen).flatMap(c -> c.goals.stream()).filter(Goal::ready).toList();
            if (!can.isEmpty()) {
                Paper.letters(g, "You can make this now, at a forge", px, ty, 7, Paper.BLUE);
                ty += 12;
                int cols = pw >= 250 ? 2 : 1, cw = pw / cols;
                for (int i = 0; i < can.size(); i++) {
                    Goal o = can.get(i);
                    int cx = px + i % cols * cw, cy = ty + i / cols * 18;
                    Doll.item(g, o.icon, cx + 8, cy + 8, 16, 0, false);
                    if (hx >= cx && hx < cx + cw && hy >= cy && hy < cy + 17) g.fill(cx + 18, cy, cx + cw - 2, cy + 17, 0x1C2F5D8C);
                    Paper.line(g, o.name, cx + 20, cy + 5, cw - 24, Paper.INK);
                    Pages.SPOTS.add(new Pages.Spot(cx, cy, cx + cw, cy + 17, () -> open(o.id)));
                }
                ty += (can.size() + cols - 1) / cols * 18 + 3;
            }
            if (next != null) {
                Paper.letters(g, "Best next for you", px, ty, 7, Paper.BLUE);
                ty = make(g, next, px, ty + 12, pw, hx, hy, false);
            }
            scroll.content = ty - top + 4;
            scroll.end(g);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (super.mouseClicked(mx, my, button)) return true;
            if (scroll.over(mx, my)) for (Pages.Spot s : List.copyOf(Pages.SPOTS)) if (mx >= s.x0() && mx < s.x1() && my >= s.y0() && my < s.y1()) {
                s.press().run();
                String key = picked;
                if (key.isEmpty()) return true;
                minecraft.setScreen(JournalScreen.at("GOALS", "next"));
                picked = key;
                return true;
            }
            return true;
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double sx, double sy) {
            return scroll.wheel(mx, my, sy);
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            if (key == GLFW.GLFW_KEY_E || minecraft.options.keyInventory.matches(key, scan)) {
                onClose();
                return true;
            }
            return super.keyPressed(key, scan, modifiers);
        }

        /** Alone, the world waits meanwhile. */
        @Override
        public boolean isPauseScreen() {
            return true;
        }
    }

    // ---------------------------------------------------------------- pictures

    /** Somebody after the first boss of the Museum, with half of what the next weapon needs. */
    private static void sample(Minecraft mc, int wide, int gui) {
        reset();
        mc.getWindow().setWindowed(wide, wide * (wide < 700 ? 3 : 9) / (wide < 700 ? 4 : 16));
        mc.options.guiScale().set(gui);
        mc.resizeDisplay();
        mc.setScreen(null);
        for (String give : new String[]{"worldkeepers:keeper_staff", "museum:afterbrass 5", "museum:stopped_minute 2", "minecraft:iron_ingot 7", "minecraft:stick 9"}) Scenes.command(mc, "give @s " + give);
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            Keeper k = Keeper.of(server.getPlayerList().getPlayers().getFirst());
            k.tag().putString("class", "mage");
            for (String ns : new String[]{"firstmark", "museum"}) k.sub("ui_worlds").putBoolean(ns, true);
            k.sub("bosses").putInt("firstmark:lost_mile", 1);
            k.sub("bosses").putInt("museum:attendant", 1);
            k.sync();
        });
    }

    private static void scene(String name, int wide, int gui, java.util.function.Consumer<Minecraft> then) {
        Scenes.add(name, mc -> {
            sample(mc, wide, gui);
            // The bag and the character come back from the server first.
            new Thread(() -> {
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException e) {
                    return;
                }
                mc.execute(() -> then.accept(mc));
            }).start();
        }, 60);
    }

    private static void win(Minecraft mc, String boss) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            Keeper k = Keeper.of(server.getPlayerList().getPlayers().getFirst());
            k.sub("bosses").putInt(boss, 1);
            k.sync();
        });
    }

    /** goals_*: the pages of this class and the rewards, in a large, a small and the smallest window. */
    public static void scenes() {
        // The tip has to come first, the long note after it.
        scene("goals_tip", 1280, 2, mc -> {
            StoryClient.note("how", "Day Ticket", "One.\nTwo.\nThree.\nFour.\nFive.\nSix.", List.of());
            StoryClient.note("collect", "A find 1/9", "Something small.", List.of());
            new Thread(() -> {
                try {
                    Thread.sleep(2500);
                } catch (InterruptedException e) {
                    return;
                }
                mc.execute(() -> StoryClient.note("tip", "The Attendant", "Walk round it. Hit the back.", List.of()));
            }).start();
        });
        // A first win, and then nothing but waiting: the page has to open by itself.
        scene("goals_calm", 1280, 2, mc -> {
            tour = false;
            win(mc, "firstmark:turnpike");
        });
        for (int[] size : new int[][]{{1280, 2}, {1280, 3}, {640, 2}}) {
            String end = "_" + size[0] / size[1];
            for (String tab : new String[]{"QUESTS", "ABILITIES", "PAPERS", "WORLDS"}) scene("goals_tab_" + tab.toLowerCase(Locale.ROOT) + end, size[0], size[1], mc -> mc.setScreen(JournalScreen.at(tab, "")));
            for (String row : new String[]{"next", "firstmark", "museum", "workshop", "empty_throne"}) scene("goals_" + row + end, size[0], size[1], mc -> mc.setScreen(JournalScreen.at("GOALS", row)));
            for (String key : new String[]{"weapon:museum", "item:museum:afterbrass", "boss:museum:attendant"}) scene("goals_" + key.replace(':', '_') + end, size[0], size[1], mc -> {
                mc.setScreen(JournalScreen.at("GOALS", "museum"));
                picked = key;
            });
            scene("goals_won" + end, size[0], size[1], mc -> mc.setScreen(new Won(List.of("museum:attendant"))));
            scene("goals_hud" + end, size[0], size[1], mc -> {
                look();
                pin("weapon:museum");
                JsonObject q = Content.get("quests", "museum:mind_the_rope");
                StoryClient.note("start", Content.str(q, "name", ""), Content.str(q, "why", ""), List.of());
                StoryClient.note("done", Content.str(q, "name", ""), "", Content.strings(q, "reward"));
            });
        }
    }
}
