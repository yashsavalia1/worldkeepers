package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.Shops;
import dev.worldkeepers.story.Quests;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static dev.worldkeepers.core.Content.*;

/** One coloured line on every item: what it is good for. All of it is read from the content, nothing is listed by hand. */
public final class ItemNotes {
    /** What a line says and its colour. */
    public record Note(String text, int color) {}

    private static final int QUEST = 0xFFD24A, CRAFT = 0x7FC8F8, GEAR = 0x8FE07A, SELL = 0xB8B0A4, PLAIN = 0xE0A050;
    private static final Pattern ID = Pattern.compile("(?<![a-z_0-9])(?=([a-z_0-9]+:[a-z_0-9]+))");
    /** Places in the content that hand something out or only name it. */
    private static final Set<String> GIVES = Set.of("stamp", "loot", "drops", "first", "reward", "id", "out", "marks", "text", "texts", "lore", "name");
    /** To words, or to the id of what is made: names are not loaded yet when this is filled. */
    private static final Map<String, Set<String>> MAKES = new HashMap<>();
    private static final Map<String, Set<String>> ASKED = new HashMap<>();
    private static final Map<String, List<String>> BUYERS = new HashMap<>();
    private static final Set<String> USED = new HashSet<>(), WORN = new HashSet<>(), FISH = new HashSet<>(), BIG = new HashSet<>();
    private static final Map<String, Note> NOTES = new HashMap<>();
    /** All names in our own classes. Null until they are read. */
    private static volatile String code;
    private static Object manager;
    private static final Set<Item> OTHER = new HashSet<>();

    private ItemNotes() {}

    static void init() {
        index();
        Thread t = new Thread(ItemNotes::code, "worldkeepers item notes");
        t.setDaemon(true);
        t.start();
        ItemTooltipCallback.EVENT.register((s, ctx, type, lines) -> {
            Note n = note(s);
            if (n != null) lines.add(Math.min(lines.size(), 1), Component.literal(n.text).withColor(n.color));
        });
    }

    private static void makes(String item, String what) {
        MAKES.computeIfAbsent(item, k -> new LinkedHashSet<>()).add(what);
    }

    private static void asked(String item, String quest) {
        ASKED.computeIfAbsent(item, k -> new LinkedHashSet<>()).add(quest);
    }

    private static void index() {
        // Sets first: that is what somebody wants to hear about a thing.
        for (String ns : Design.section("worlds").keySet()) {
            for (JsonObject u : Content.objects(Design.world(ns), "upgrades")) makes(str(u, "id", ""), Sets.name(ns) + " " + str(u, "track", "") + (str(u, "track", "").equals("tools") ? "" : " level " + str(u, "step", "")));
            for (JsonObject r : Content.objects(Design.world(ns), "recipes")) if (str(r, "out", "").contains(":set_") || str(r, "out", "").contains("_up_")) for (Forge.Cost c : Forge.parts(str(r, "out", ""))) makes(c.item(), "the " + Sets.name(ns) + " Set");
        }
        for (String section : new String[]{"worlds", "gates"}) for (JsonElement w : Design.section(section).asMap().values()) for (JsonObject r : objects(w.getAsJsonObject(), "recipes")) {
            String out = str(r, "out", "");
            if (!out.contains(":set_") && !out.contains("_up_")) for (JsonElement in : list(r, "ins")) makes(in.getAsJsonArray().get(0).getAsString(), out);
        }
        for (Extras.Extra x : Extras.ALL.values()) x.wants().forEach(c -> makes(c.item(), x.id()));
        each("gear", (ns, g) -> {
            if (str(g, "kind", "").equals("tools")) makes(str(g, "metal", ""), str(g, "name", "") + " tools");
            if (str(g, "kind", "").equals("fish")) FISH.add(str(g, "id", ""));
            if (str(g, "kind", "").equals("fish") && flag(g, "big", false)) BIG.add(str(g, "id", ""));
            if (str(g, "kind", "").equals("artifact")) WORN.add(str(g, "id", ""));
        });
        WORN.addAll(all("accessories").keySet());
        // Tools in the content, but worn: see GEAR in ride/Ride.java.
        WORN.addAll(List.of("firstmark:glider", "false_heaven:sky_wings", "workshop:grappling_hook"));
        for (String id : List.of("paper_glider", "silk_glider", "storm_glider", "hook_line")) WORN.add("worldkeepers:" + id);
        each("recipes", (ns, r) -> strings(r, "in").forEach(in -> makes(id(in), str(r, "out", ""))));
        each("quests", (ns, q) -> objects(q, "steps").forEach(s -> {
            Quests.Goal g = Quests.goal(s);
            if (Set.of("have", "bring", "use", "craft").contains(g.kind())) asked(g.id(), str(q, "id", ""));
            asked(str(s, "part", ""), str(q, "id", ""));
        }));
        for (String person : Shops.people()) {
            int cut = person.indexOf('/');
            String who = objects(Design.world(person.substring(0, cut)), "people").stream().filter(p -> str(p, "id", "").equals(person.substring(cut + 1))).map(p -> str(p, "name", "")).findFirst().orElse("");
            for (Shops.Offer o : Shops.offers(person)) if (!who.isEmpty()) BUYERS.computeIfAbsent(o.item(), k -> new ArrayList<>()).add(who);
        }
        for (String ns : namespaces()) file(ns).entrySet().forEach(e -> walk(e.getKey(), e.getValue()));
        USED.addAll(FISH);
    }

    /** Every name in the content outside of the places that give. */
    private static void walk(String key, JsonElement e) {
        if (GIVES.contains(key)) return;
        if (e.isJsonObject()) for (Map.Entry<String, JsonElement> x : e.getAsJsonObject().entrySet()) {
            names(x.getKey());
            walk(x.getKey(), x.getValue());
        } else if (e instanceof JsonArray a) for (JsonElement x : a) walk("", key.equals("shop") && x.isJsonArray() ? x.getAsJsonArray().get(0) : x);
        else if (e.isJsonPrimitive() && !e.getAsString().startsWith("give:")) names(e.getAsString());
    }

    private static void names(String text) {
        for (Matcher m = ID.matcher(text); m.find(); ) USED.add(m.group(1));
    }

    /** Some things are used by the code of a world and by nothing in the content. */
    private static void code() {
        StringBuilder all = new StringBuilder();
        for (Path root : FabricLoader.getInstance().getModContainer(Worldkeepers.ID).orElseThrow().getRootPaths()) {
            Path ours = root.resolve("dev/worldkeepers");
            if (!Files.isDirectory(ours)) continue;
            try (var files = Files.walk(ours)) {
                for (Path f : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".class"))::iterator) all.append(new String(Files.readAllBytes(f), StandardCharsets.ISO_8859_1));
            } catch (IOException e) {
                Worldkeepers.LOG.error("Item notes cannot read our own classes", e);
                return;
            }
        }
        if (!all.isEmpty()) code = all.toString();
    }

    private static String id(String spec) {
        return spec.replaceFirst("\\*.*", "").trim();
    }

    private static String name(String id) {
        return !id.contains(":") ? id : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))).getHoverName().getString();
    }

    /** The open quest that needs this item, or null. */
    public static String quest(String item) {
        for (JsonObject q : objects(StoryClient.state, "quests")) if (!str(q, "state", "").equals("done"))
            for (JsonObject s : objects(q, "steps")) if (flag(s, "open", false) && strings(s, "items").contains(item)) return str(q, "name", "");
        return null;
    }

    /** Whether a quest that is not done yet will ask for it. */
    private static boolean later(String item) {
        Set<String> quests = ASKED.getOrDefault(item, Set.of());
        if (quests.isEmpty()) return false;
        List<JsonObject> known = objects(StoryClient.state, "quests");
        return quests.stream().anyMatch(id -> known.stream().noneMatch(q -> str(q, "id", "").equals(id) && str(q, "state", "").equals("done")));
    }

    /** A recipe of the game itself or of another mod. */
    private static boolean elsewhere(Item item) {
        var level = Minecraft.getInstance().level;
        if (level == null) return true;
        if (manager != level.getRecipeManager()) {
            manager = level.getRecipeManager();
            OTHER.clear();
            level.getRecipeManager().getRecipes().forEach(r -> {
                for (Ingredient i : r.value().getIngredients()) for (ItemStack s : i.getItems()) OTHER.add(s.getItem());
            });
        }
        return OTHER.contains(item);
    }

    private static String two(Collection<String> names) {
        List<String> l = names.stream().map(ItemNotes::name).distinct().toList();
        return l.size() == 1 ? l.getFirst() : l.size() == 2 ? l.get(0) + " and " + l.get(1) : l.get(0) + ", " + l.get(1) + " and more";
    }

    /** Null for what is none of ours and in none of our recipes. */
    public static Note note(ItemStack s) {
        if (s.isEmpty()) return null;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(s.getItem());
        String id = key.toString(), quest = quest(id);
        if (quest != null) return new Note("Quest: needed for " + quest, QUEST);
        Note n = NOTES.computeIfAbsent(id, k -> fixed(s, k));
        if (n != null) return n;
        if (!namespaces().contains(key.getNamespace())) return null;
        if (later(id)) return new Note("Quest: keep it, somebody will ask for it", QUEST);
        Set<String> buyers = new LinkedHashSet<>(BUYERS.getOrDefault(id, List.of()));
        if (!buyers.isEmpty()) return new Note("Sell: " + two(buyers) + (buyers.size() == 1 ? " takes it" : " take it"), SELL);
        // From here on it has to be sure that nothing wants it.
        JsonObject def = get("items", id);
        if (def == null || code == null) return null;
        if (USED.contains(id) || elsewhere(s.getItem()) || code.contains(key.getPath()) || !str(def, "kind", "").equals("material")) return new Note("Keep it: somewhere there is a place for it", PLAIN);
        return new Note("Throw it away: nothing needs it", SELL);
    }

    /** What never changes. */
    private static Note fixed(ItemStack s, String id) {
        boolean ours = namespaces().contains(id.substring(0, id.indexOf(':')));
        JsonObject def = get("items", id);
        String kind = def == null ? "" : str(def, "kind", "");
        Set<String> makes = MAKES.getOrDefault(id, Set.of());
        if (ours) {
            if (s.getItem() instanceof Weapon) return new Note("Gear: fight with it", GEAR);
            if (s.getItem() instanceof Armour.Piece || WORN.contains(id)) return new Note("Gear: wear it", GEAR);
            if (Marks.KINDS.contains(id)) return new Note("Money: every shop takes it", PLAIN);
            if (s.has(DataComponents.FOOD)) return new Note(makes.isEmpty() ? "Food: eat it" : "Food: eat it. Also good for: " + two(makes), PLAIN);
            if (def != null && !str(def, "use", "").isEmpty() || kind.equals("tool")) return new Note("Gear: hold it and right click", GEAR);
        }
        if (!makes.isEmpty()) return new Note("Good for: " + two(makes), CRAFT);
        if (!ours) return null;
        if (s.getItem() instanceof BlockItem && !BUYERS.containsKey(id)) return new Note("Building: place it", PLAIN);
        if (FISH.contains(id)) return new Note(BIG.contains(id) ? "Fish: cook it, or hang it on a wall" : "Fish: for cooking", PLAIN);
        return null;
    }
}
