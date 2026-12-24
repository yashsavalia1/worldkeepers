package dev.worldkeepers.skills;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** wk_skills.json: six classes, 160 points each. Both sides read it, and both ask {@link #why} before a point is spent. */
public final class Tree {
    public enum Kind {TRUNK, TECH, SMALL}

    /** step: 0 to 3 for trunk and techniques, 0 to 9 for small nodes. cd in ticks, 0 = works by itself. */
    public record Node(String id, String name, String text, String icon, int cost, Kind kind, String branch, int step, int cd, boolean hold, String fx) {
        public boolean active() {
            return cd > 0;
        }
    }

    public record Branch(String id, String name, String habit, List<Node> techs, List<Node> small) {}

    public record Mix(String id, String a, String b, String text) {}

    public record Clazz(String id, String name, String line, String text, String icon, int color, List<String> weapons, String heavy, List<Branch> branches, List<Mix> mixes, Map<String, Node> nodes) {
        public Branch branch(String id) {
            return branches.stream().filter(b -> b.id.equals(id)).findFirst().orElseThrow();
        }

        /** Every node of the class in an order in which it can be bought. */
        public Collection<Node> all() {
            return nodes.values();
        }
    }

    public record Ability(String id, String name, String world, String icon, int cd, String text) {}

    /** Source and how many points it can give. Places and worlds are counted in the plan. */
    public static final Map<String, Integer> SOURCES = new LinkedHashMap<>();
    public static final Map<String, Clazz> CLASSES = new LinkedHashMap<>();
    public static final Map<String, Ability> ABILITIES = new LinkedHashMap<>();
    public static final int MAX_LEVEL = 40;
    /** START to begin with: together with the first level enough for Basic Training and a first technique. ALL_TRIALS on top once every class trial is done. */
    public static final int START = 3, ALL_TRIALS = 3;
    /** Small nodes a technique needs, by its step. */
    private static final int[] SMALL_NEEDED = {0, 2, 5, 10};
    /** Technique a small node needs, by its step. */
    private static final int[] TECH_NEEDED = {0, 0, 1, 1, 1, 2, 2, 2, 2, 2};

    static {
        SOURCES.put("level", MAX_LEVEL);
        SOURCES.put("dungeon", places("dungeon"));
        SOURCES.put("final", places("boss"));
        SOURCES.put("class", Design.section("worlds").size() + ALL_TRIALS);
        JsonObject root;
        try (Reader in = new InputStreamReader(Objects.requireNonNull(Tree.class.getResourceAsStream("/wk_skills.json")), StandardCharsets.UTF_8)) {
            root = JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        for (JsonObject c : Content.objects(root, "classes")) {
            Map<String, Node> nodes = new LinkedHashMap<>();
            int step = 0;
            for (JsonObject t : Content.objects(root, "trunk")) {
                Node n = node(t, Kind.TRUNK, "", step, Content.str(t, "id", ""), Content.str(t, "text", "") + (step == 3 ? Content.str(c, "heavy", "") + "." : ""));
                nodes.put(n.id, n);
                step++;
            }
            List<Branch> branches = new ArrayList<>();
            for (JsonObject b : Content.objects(c, "branches")) {
                String id = Content.str(b, "id", "");
                List<Node> techs = new ArrayList<>(), small = new ArrayList<>();
                for (JsonObject t : Content.objects(b, "techs")) techs.add(node(t, Kind.TECH, id, techs.size(), Content.str(t, "id", ""), Content.str(t, "text", "")));
                for (JsonObject t : Content.objects(b, "nodes")) small.add(node(t, Kind.SMALL, id, small.size(), id + "." + small.size(), Content.str(t, "text", "")));
                for (int i = 0, s = 0; i < 4; i++) {
                    for (; s < SMALL_NEEDED[i]; s++) nodes.put(small.get(s).id, small.get(s));
                    nodes.put(techs.get(i).id, techs.get(i));
                }
                branches.add(new Branch(id, Content.str(b, "name", ""), Content.str(b, "habit", ""), techs, small));
            }
            List<Mix> mixes = Content.objects(c, "mixes").stream().map(m -> new Mix(Content.str(m, "id", ""), Content.str(m, "a", ""), Content.str(m, "b", ""), Content.str(m, "text", ""))).toList();
            CLASSES.put(Content.str(c, "id", ""), new Clazz(Content.str(c, "id", ""), Content.str(c, "name", ""), Content.str(c, "line", ""), Content.str(c, "text", ""), Content.str(c, "icon", ""),
                    0xFF000000 | Content.color(Content.str(c, "color", ""), 0), Content.strings(c, "weapons"), Content.str(c, "heavy", ""), branches, mixes, nodes));
        }
        for (JsonObject a : Content.objects(root, "abilities")) {
            ABILITIES.put(Content.str(a, "id", ""), new Ability(Content.str(a, "id", ""), Content.str(a, "name", ""), Content.str(a, "world", ""), Content.str(a, "icon", ""), Content.integer(a, "cd", 20), Content.str(a, "text", "")));
        }
    }

    private Tree() {}

    private static int places(String kind) {
        JsonObject worlds = Design.section("worlds");
        return (int) worlds.keySet().stream().flatMap(w -> Content.objects(Content.obj(worlds, w), "places").stream()).filter(p -> Content.str(p, "kind", "").equals(kind)).count();
    }

    private static Node node(JsonObject o, Kind kind, String branch, int step, String id, String text) {
        String fx = Content.str(o, "fx", "");
        if (fx.contains(">heal:") || fx.contains(">absorb:")) text += " In a fight with the very big ones, almost nothing.";
        return new Node(id, Content.str(o, "name", ""), text, Content.str(o, "icon", ""), Content.integer(o, "cost", 1), kind, branch, step, (int) (Content.num(o, "cd", 0) * 20), Content.flag(o, "hold", false), fx);
    }

    /** The class of a character, or null. */
    public static Clazz of(CompoundTag keeper) {
        return CLASSES.get(keeper.getString("class"));
    }

    public static boolean owns(CompoundTag keeper, String id) {
        return keeper.getCompound("tree").getBoolean(id);
    }

    public static int points(CompoundTag keeper, String source) {
        return source.equals("level") ? Math.clamp(keeper.getInt("level"), 1, MAX_LEVEL) : keeper.getCompound("points").getInt(source);
    }

    public static int total(CompoundTag keeper) {
        return START + SOURCES.keySet().stream().mapToInt(s -> points(keeper, s)).sum();
    }

    /** Points this character can still get. */
    public static int left(CompoundTag keeper) {
        return START + SOURCES.values().stream().mapToInt(i -> i).sum() - total(keeper);
    }

    public static int spent(CompoundTag keeper) {
        Clazz c = of(keeper);
        return c == null ? 0 : c.all().stream().filter(n -> owns(keeper, n.id)).mapToInt(Node::cost).sum();
    }

    public static int free(CompoundTag keeper) {
        return total(keeper) - spent(keeper);
    }

    /** What is still missing for a node, or null when it can be bought now. */
    public static String why(CompoundTag keeper, String id) {
        Clazz c = of(keeper);
        Node n = c == null ? null : c.nodes.get(id);
        if (n == null) return "Not part of your class.";
        if (owns(keeper, id)) return "You have it.";
        String missing = missing(keeper, c, n);
        if (missing != null) return missing;
        // Otherwise the points of a beginner are gone before the first technique.
        if (n.kind == Kind.TRUNK && n.step > 0 && !trained(keeper)) return "Learn a technique first, on the right.";
        return free(keeper) < n.cost ? "Costs " + n.cost + ". You have " + Math.max(0, free(keeper)) + "." : null;
    }

    private static String missing(CompoundTag keeper, Clazz c, Node n) {
        if (n.kind == Kind.TRUNK) {
            if (n.step == 0) return null;
            Node before = c.all().stream().filter(o -> o.kind == Kind.TRUNK && o.step == n.step - 1).findFirst().orElseThrow();
            return owns(keeper, before.id) ? null : "Needs " + before.name + ".";
        }
        Branch b = c.branch(n.branch);
        if (n.kind == Kind.SMALL) {
            Node tech = b.techs.get(TECH_NEEDED[n.step]);
            return owns(keeper, tech.id) ? null : "Needs " + tech.name + ".";
        }
        if (n.step == 0) return owns(keeper, "basic") ? null : "Needs Basic Training.";
        if (!owns(keeper, b.techs.get(n.step - 1).id)) return "Needs " + b.techs.get(n.step - 1).name + ".";
        int have = (int) b.small.stream().filter(s -> owns(keeper, s.id)).count(), need = SMALL_NEEDED[n.step];
        return have < need ? "Needs " + (need - have) + " more small node" + (need - have == 1 ? "" : "s") + " of this branch." : null;
    }

    /** Whether any technique was bought, not only training and small nodes. */
    public static boolean trained(CompoundTag keeper) {
        Clazz c = of(keeper);
        return c != null && c.all().stream().anyMatch(n -> n.kind == Kind.TECH && owns(keeper, n.id));
    }

    /** Whether the free points are enough for something. */
    public static boolean canBuy(CompoundTag keeper) {
        Clazz c = of(keeper);
        return c != null && free(keeper) > 0 && c.all().stream().anyMatch(n -> why(keeper, n.id) == null);
    }

    /** Whether nothing else that was bought stands on this node. */
    public static boolean loose(CompoundTag keeper, String id) {
        Clazz c = of(keeper);
        if (c == null || !owns(keeper, id)) return false;
        CompoundTag without = keeper.copy();
        without.getCompound("tree").remove(id);
        return c.all().stream().filter(n -> owns(without, n.id)).allMatch(n -> missing(without, c, n) == null);
    }

    /** A bonus for two branches, once the second technique of both is there. */
    public static boolean mixed(CompoundTag keeper, Mix m) {
        Clazz c = of(keeper);
        return c != null && owns(keeper, c.branch(m.a).techs.get(1).id) && owns(keeper, c.branch(m.b).techs.get(1).id);
    }

    public static int xpFor(int level) {
        return 60 + 20 * level;
    }
}
