package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** What the character has, what is left, and what may be said about it without spoiling. Client only, from content and the synced character. */
final class Progress {
    /** One line of a world's page. words: what is missing. */
    record Need(String icon, String name, int have, int need, int weight, String words) {}

    /** Where a creature lives: zones by name, sites by id, small: in the camps and ruins between the sites. */
    private static final class Home {
        final Set<String> zones = new LinkedHashSet<>(), sites = new LinkedHashSet<>();
        boolean small, day, night;
    }

    private static final String[] WORDS = {"no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve"};
    private static Map<String, Home> homes;
    private static Map<String, List<String>> builtAt;

    private Progress() {}

    static String ns(String id) {
        return id.substring(0, Math.max(0, id.indexOf(':')));
    }

    static String count(int n) {
        return n < WORDS.length ? WORDS[n] : String.valueOf(n);
    }

    private static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String many(int n, String one, String more) {
        return cap(count(n)) + " " + (n == 1 ? one : more);
    }

    static CompoundTag log(String key) {
        return Keeper.local.getCompound("log").getCompound(key);
    }

    // ---------------------------------------------------------------- creatures

    static boolean seen(String mob) {
        return Keeper.local.getCompound("ui_seen").contains(mob) || wins(mob) > 0;
    }

    static int wins(String boss) {
        return Keeper.local.getCompound("bosses").getInt(boss);
    }

    static boolean visited(String ns) {
        return ns.equals("worldkeepers") || ns.equals("links") || ns.equals("toolbox") || ns.equals("trades") || ns.equals("pantry") || ns.equals("events") || Keeper.local.getCompound("ui_worlds").contains(ns);
    }

    private static void index() {
        if (homes != null) return;
        Map<String, Home> all = new HashMap<>();
        builtAt = new HashMap<>();
        Content.each("sites", (ns, s) -> builtAt.computeIfAbsent(Content.str(s, "build", Content.str(s, "id", "")), k -> new ArrayList<>()).add(Content.str(s, "id", "")));
        for (String ns : Content.namespaces()) {
            for (JsonObject z : Content.objects(Content.world(ns), "zones")) for (JsonObject s : Content.objects(z, "spawns")) {
                Home h = all.computeIfAbsent(Content.str(s, "mob", ""), k -> new Home());
                h.zones.add(Content.str(z, "name", ""));
                if (Content.flag(s, "night", false)) h.night = true;
                else h.day = true;
            }
        }
        Content.each("builds", (ns, b) -> Content.objects(b, "marks").forEach(m -> {
            String[] k = Content.str(m, "k", "").split(":");
            if (k.length < 3 || !k[0].equals("mob") && !k[0].equals("boss")) return;
            Home h = all.computeIfAbsent(k[1] + ":" + k[2], x -> new Home());
            List<String> at = builtAt.get(Content.str(b, "id", ""));
            if (at == null) h.small = true;
            else h.sites.addAll(at);
        }));
        homes = all;
    }

    /** Things that only stand in a scene have no page of their own until they are met. */
    static boolean listed(String mob) {
        index();
        return homes.containsKey(mob) || great(mob);
    }

    /** Saddles, sails and hooks are creatures to the engine only: nobody wrote a note about them and they live nowhere. */
    static boolean part(String mob) {
        return !listed(mob) && Content.str(Content.get("mobs", mob), "text", "").isEmpty();
    }

    static boolean great(String mob) {
        JsonObject o = Content.get("mobs", mob);
        return o != null && Content.str(o, "kind", "mob").contains("boss");
    }

    private static boolean found(String site) {
        return Keeper.local.getCompound("ui_found").contains(site);
    }

    private static String place(String site) {
        JsonObject s = Content.get("sites", site);
        if (s == null) return "";
        if (found(site)) return "At " + Content.str(s, "name", "") + ".";
        String hint = Content.str(s, "hint", "");
        return hint.isEmpty() ? "In a place that is not on your map yet." : "In a place that is not on your map yet. They say: \"" + hint + "\"";
    }

    /** Where it waits, with names only for places the player has been to. */
    static String home(String mob) {
        index();
        Home h = homes.get(mob);
        if (h == null) return great(mob) ? "It is not on any map. It comes when its time has come." : "It comes and goes with the story.";
        List<String> out = new ArrayList<>();
        if (!h.zones.isEmpty()) out.add((h.night && !h.day ? "After dark, in " : "In ") + String.join(", ", h.zones.stream().limit(3).toList()) + (h.zones.size() > 3 ? " and elsewhere" : "") + ".");
        h.sites.stream().sorted((a, b) -> Boolean.compare(found(b), found(a))).limit(great(mob) ? 1 : out.isEmpty() ? 2 : 1).map(Progress::place).forEach(out::add);
        if (out.isEmpty() && h.small) out.add("In the small places between the big ones.");
        return String.join(" ", out);
    }

    // ---------------------------------------------------------------- gear

    static boolean owned(String item) {
        return log("own").contains(item) || Keeper.local.getCompound("found").contains(item);
    }

    /** Artifacts, pairs and tools: section "gear", told apart by kind. */
    static List<JsonObject> gear(String kind) {
        return Content.all("gear").values().stream().filter(o -> Content.str(o, "kind", "").equals(kind)).toList();
    }

    /** What a small thing does, once it was owned. */
    static String text(String item) {
        for (String section : new String[]{"accessories", "gear"}) {
            JsonObject o = Content.get(section, item);
            if (o != null && !Content.str(o, "text", "").isEmpty()) return Content.str(o, "text", "");
        }
        return "Yours, or it was.";
    }

    static String itemName(String id) {
        return new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))).getHoverName().getString();
    }

    private static boolean holds(JsonObject o, String key, String item) {
        for (JsonElement e : Content.list(o, key)) if (e.isJsonArray() && e.getAsJsonArray().get(0).getAsString().equals(item)) return true;
        return false;
    }

    private static String whose(String mob) {
        String name = Doll.name(mob);
        return seen(mob) ? name + " has it." : great(mob) ? "Somebody very large has it. " + home(mob) : "Something you have not met has it. " + home(mob);
    }

    /** Where a relic or a trinket comes from. A hint, never the solution. */
    static String source(String item) {
        for (var e : Content.all("mobs").entrySet()) if (holds(e.getValue(), "first", item) || holds(e.getValue(), "drops", item)) return whose(e.getKey());
        for (String ns : Content.namespaces()) {
            for (var e : Content.obj(Content.file(ns), "loot").entrySet()) {
                boolean in = false;
                for (JsonElement line : e.getValue().getAsJsonArray()) if (line.isJsonArray() && line.getAsJsonArray().get(0).getAsString().equals(item)) in = true;
                if (in) return "In a chest. " + chest(e.getKey(), ns);
            }
            for (JsonObject c : Content.objects(Content.file(ns), "collects")) if (gives(c, "reward", item)) return "Somebody gives it to whoever finds every " + Content.str(c, "name", "") + ".";
            for (JsonObject q : Content.objects(Content.file(ns), "quests")) {
                boolean in = gives(q, "reward", item);
                for (JsonObject s : Content.objects(q, "steps")) in |= Content.strings(s, "done").stream().anyMatch(a -> a.startsWith("give:" + item));
                if (in) return quest(Content.str(q, "id", "")) ? "It was the thanks for \"" + Content.str(q, "name", "") + "\"." : "It is somebody's way of saying thank you, in " + UiClient.worldName(ns) + ".";
            }
            for (JsonObject n : Content.objects(Content.file(ns), "npcs")) for (JsonElement t : Content.list(n, "shop")) {
                JsonArray trade = t.getAsJsonArray();
                String id = Content.str(n, "id", "");
                if (trade.get(trade.size() - 1).getAsString().split("\\*")[0].equals(item)) return Content.strings(StoryClient.state, "met").contains(id) ? Content.str(n, "name", "") + " sells it." : "Somebody in " + UiClient.worldName(ns) + " sells it.";
            }
            for (JsonObject r : Content.objects(Content.file(ns), "recipes")) if (Content.str(r, "out", "").equals(item)) return "It can be made: " + Content.strings(r, "in").stream().map(Progress::amount).collect(Collectors.joining(", ")) + (switch (Content.str(r, "at", "hand")) {
                case "forge" -> ", at a forge.";
                case "cook" -> ", over a fire.";
                default -> ".";
            });
        }
        return "Nobody talks about this one. It is there, though. Look where nobody sends you.";
    }

    private static boolean gives(JsonObject o, String key, String item) {
        return Content.strings(o, key).stream().anyMatch(r -> r.split("\\*")[0].equals(item));
    }

    private static String chest(String table, String ns) {
        index();
        List<String> at = new ArrayList<>();
        Content.each("builds", (n, b) -> {
            if (Content.objects(b, "marks").stream().anyMatch(m -> Content.str(m, "k", "").equals("chest:" + table))) at.addAll(builtAt.getOrDefault(Content.str(b, "id", ""), List.of()));
        });
        return at.isEmpty() ? "Somewhere in " + UiClient.worldName(ns) + "." : place(at.getFirst());
    }

    static String amount(String spec) {
        String[] p = spec.split("\\*");
        return (p.length > 1 && !p[1].equals("1") ? p[1] + " " : "") + itemName(p[0]);
    }

    /** What a forge wants for a weapon of a family. */
    static String forge(JsonObject family) {
        List<String> parts = new ArrayList<>();
        for (String[] k : new String[][]{{"metal", "8 "}, {"boss", "2 "}, {"puzzle", "1 "}}) {
            String id = Content.str(family, k[0], "");
            if (!id.isEmpty()) parts.add(k[1] + itemName(id));
        }
        return parts.isEmpty() ? "" : "At a forge: " + String.join(", ", parts) + ".";
    }

    // ---------------------------------------------------------------- where to get a thing, in plain words

    /** kind: quest ore boss mini mob chest shop craft. sure: every time, or only with luck. */
    record Way(String kind, String ns, String id, String more, boolean sure) {
        String icon() {
            return switch (kind) {
                case "quest" -> "quest";
                case "ore" -> "mine";
                case "boss", "mini" -> "skull";
                case "mob" -> "paw";
                case "chest" -> "chest";
                case "shop" -> "shop";
                default -> "bench";
            };
        }

        /** Nobody hears a name from a world they have not seen. */
        String text() {
            if (!visited(ns)) return "In a world you have not seen yet.";
            String in = " in " + UiClient.worldName(ns);
            return switch (kind) {
                case "quest" -> quest(id) ? "You already got some for the quest \"" + more + "\"." : "Finish the quest \"" + more + "\"" + in + ".";
                case "ore" -> "Mine " + more + in + ".";
                case "boss" -> (wins(id) > 0 ? "Beat " + Doll.name(id) + " again. " : "Beat the boss " + Doll.name(id) + ". ") + (sure ? "" : "With luck. ") + home(id);
                case "mini" -> "Beat the small boss " + Doll.name(id) + ". " + (sure ? "" : "With luck. ") + home(id);
                case "mob" -> "Beat a " + Doll.name(id) + ". " + (sure ? "" : "With luck. ") + home(id);
                case "chest" -> "Open chests" + in + ".";
                case "shop" -> "Buy it from " + Doll.name(id) + in + " for " + more + ".";
                default -> "Make it from " + more + ".";
            };
        }
    }

    private static Map<String, List<Way>> ways;

    private static void way(String item, Way w) {
        List<Way> all = ways.computeIfAbsent(item, k -> new ArrayList<>());
        if (all.stream().noneMatch(o -> o.kind.equals(w.kind) && o.ns.equals(w.ns) && (o.id.equals(w.id) || w.kind.equals("chest")))) all.add(w);
    }

    /** Every way to get a thing: what is sure and near first. */
    static List<Way> ways(String item) {
        if (ways == null) {
            ways = new HashMap<>();
            for (String ns : Content.namespaces()) {
                JsonObject file = Content.file(ns);
                for (JsonObject q : Content.objects(file, "quests")) {
                    Way w = new Way("quest", ns, Content.str(q, "id", ""), Content.str(q, "name", ""), true);
                    Content.strings(q, "reward").forEach(r -> way(r.split("\\*")[0], w));
                    for (JsonObject s : Content.objects(q, "steps")) for (String a : Content.strings(s, "done")) if (a.startsWith("give:")) way(a.substring(5).split("\\*")[0], w);
                }
                for (JsonObject b : Content.objects(file, "blocks")) if (!Content.list(b, "ore").isEmpty()) way(Content.list(b, "ore").get(0).getAsString(), new Way("ore", ns, Content.str(b, "id", ""), Content.str(b, "name", ""), true));
                for (JsonObject m : Content.objects(file, "mobs")) {
                    String kind = Content.str(m, "kind", "mob"), id = Content.str(m, "id", "");
                    if (kind.equals("npc")) continue;
                    for (String key : new String[]{"first", "drops"}) for (JsonElement e : Content.list(m, key)) if (e instanceof JsonArray a && !a.isEmpty()) {
                        boolean sure = key.equals("first") && wins(id) == 0 || a.size() < 4 || a.get(3).getAsDouble() >= 1;
                        way(a.get(0).getAsString(), new Way(kind.equals("boss") ? "boss" : kind.contains("boss") ? "mini" : "mob", ns, id, "", sure));
                    }
                }
                for (var e : Content.obj(file, "loot").entrySet()) for (JsonElement line : e.getValue().getAsJsonArray()) if (line.isJsonArray()) way(line.getAsJsonArray().get(0).getAsString(), new Way("chest", ns, e.getKey(), "", false));
                for (JsonObject n : Content.objects(file, "npcs")) for (JsonElement t : Content.list(n, "shop")) {
                    JsonArray trade = t.getAsJsonArray();
                    List<String> price = new ArrayList<>();
                    for (int i = 0; i < trade.size() - 1; i++) price.add(amount(trade.get(i).getAsString()));
                    way(trade.get(trade.size() - 1).getAsString().split("\\*")[0], new Way("shop", ns, Content.str(n, "id", ""), String.join(" and ", price), true));
                }
                for (JsonObject r : Content.objects(file, "recipes")) way(Content.str(r, "out", ""), new Way("craft", ns, Content.str(r, "out", ""), Content.strings(r, "in").stream().map(Progress::amount).collect(Collectors.joining(", ")) + switch (Content.str(r, "at", "hand")) {
                    case "forge" -> ", at a forge";
                    case "cook" -> ", in a furnace or over a fire";
                    default -> ", at a crafting table";
                }, true));
            }
        }
        List<String> order = List.of("quest", "ore", "boss", "mini", "shop", "mob", "chest", "craft");
        return ways.getOrDefault(item, List.of()).stream().sorted(java.util.Comparator.comparing((Way w) -> !visited(w.ns)).thenComparing(w -> w.kind.equals("quest") && quest(w.id)).thenComparing(w -> w.kind.equals("quest") && !Content.str(Content.get("quests", w.id), "cat", "").equals("main")).thenComparing(w -> !w.sure).thenComparing(w -> order.indexOf(w.kind))).toList();
    }

    /** At most so many lines. All unseen worlds together are one. */
    static List<Way> ways(String item, int most) {
        List<Way> all = new ArrayList<>(), out = new ArrayList<>();
        for (Way w : ways(item)) if (all.stream().noneMatch(o -> o.text().equals(w.text()))) all.add(w);
        // One of each kind, before a second quest or a second boss.
        for (int round = 1; round <= most; round++) for (Way w : all) {
            int each = round;
            if (out.size() < most && !out.contains(w) && out.stream().filter(o -> o.kind.equals(w.kind)).count() < each) out.add(w);
        }
        out.sort(java.util.Comparator.comparingInt(all::indexOf));
        return out;
    }

    /** For things of the plain game, which our content does not explain. */
    static String plain(String item) {
        return switch (item) {
            case "minecraft:iron_ingot" -> "Mine iron ore and melt it in a furnace.";
            case "minecraft:stick" -> "Make it from two planks at a crafting table.";
            case "minecraft:copper_ingot" -> "Mine copper ore and melt it in a furnace.";
            case "minecraft:string" -> "Beat spiders, or cut cobwebs.";
            case "minecraft:leather" -> "From cows.";
            case "worldkeepers:coin" -> "Sell something, or beat somebody.";
            default -> item.startsWith("minecraft:") ? "A thing of the plain game. Look at it in your bag and press R for its recipe." : "Look in the corners of " + UiClient.worldName(ns(item)) + ".";
        };
    }

    // ---------------------------------------------------------------- feats

    static int feat(String id) {
        return Keeper.local.getCompound("feats").getInt(id);
    }

    static boolean earned(JsonObject f) {
        return feat(Content.str(f, "id", "")) >= Content.integer(f, "count", 1);
    }

    static boolean close(JsonObject f) {
        int need = Content.integer(f, "count", 1), have = feat(Content.str(f, "id", ""));
        return !Content.flag(f, "secret", false) && have < need && have > 0 && have >= dev.worldkeepers.ui.Feats.close(need);
    }

    // ---------------------------------------------------------------- worlds

    private static boolean quest(String id) {
        return Content.objects(StoryClient.state, "quests").stream().anyMatch(q -> Content.str(q, "id", "").equals(id) && Content.str(q, "state", "").equals("done"));
    }

    static List<String> worlds() {
        return Content.namespaces().stream().filter(ns -> ns.equals("firstmark") || Content.world(ns).has("gen") && Content.obj(Content.world(ns), "gen").size() > 0).toList();
    }

    static List<Need> world(String ns) {
        List<Need> out = new ArrayList<>();
        JsonObject file = Content.file(ns);
        int main = 0, mainDone = 0, side = 0, sideDone = 0;
        for (JsonObject q : Content.objects(file, "quests")) {
            boolean done = quest(Content.str(q, "id", ""));
            if (Content.str(q, "cat", "").equals("main")) {
                main++;
                if (done) mainDone++;
            } else {
                side++;
                if (done) sideDone++;
            }
        }
        boolean open = Content.objects(file, "votes").stream().anyMatch(v -> !Facts.client.containsKey(Content.str(v, "fact", "-")));
        add(out, "quest", "The story", mainDone, main, 35, open ? "It is not over here. Something has to be decided." : "There is a little more to hear.");
        add(out, "person", "Favours", sideDone, side, 20, many(side - sideDone, "person here still hopes that you ask.", "people here still hope that you ask."));
        List<JsonObject> sites = Content.objects(file, "sites");
        int been = (int) sites.stream().filter(s -> found(Content.str(s, "id", ""))).count();
        add(out, "map", "Places", been, sites.size(), 12, many(sites.size() - been, "place has not seen you yet.", "places have not seen you yet."));
        int great = 0, down = 0, met = 0, kinds = 0;
        for (JsonObject m : Content.objects(file, "mobs")) {
            String id = Content.str(m, "id", "");
            if (great(id)) {
                great++;
                if (wins(id) > 0) down++;
            } else if (listed(id)) {
                kinds++;
                if (seen(id)) met++;
            }
        }
        add(out, "skull", "The great ones", down, great, 15, many(great - down, "of them is still standing.", "of them are still standing."));
        add(out, "paw", "Creatures", met, kinds, 5, many(kinds - met, "kind has kept out of your way.", "kinds have kept out of your way."));
        for (JsonObject c : Content.objects(StoryClient.state, "collects")) {
            if (!ns(Content.str(c, "id", "")).equals(ns)) continue;
            int have = Content.integer(c, "have", 0), need = Content.integer(c, "need", 1);
            add(out, "eye", Content.str(c, "name", ""), have, need, 5, many(need - have, "is still lying about.", "are still lying about."));
        }
        List<String> relics = Content.objects(file, "families").stream().filter(f -> f.has("relic")).map(f -> Content.str(Content.objects(f, "weapons").getFirst(), "item", "")).toList();
        int mine = (int) relics.stream().filter(Progress::owned).count();
        add(out, "sword", "Relics", mine, relics.size(), 5, many(relics.size() - mine, "is not in your hands yet.", "are not in your hands yet."));
        List<JsonObject> feats = Content.objects(file, "feats");
        int got = (int) feats.stream().filter(Progress::earned).count(), secret = (int) feats.stream().filter(f -> !earned(f) && Content.flag(f, "secret", false)).count();
        add(out, "star", "Feats", got, feats.size(), 3, many(feats.size() - got, "is open", "are open") + (secret == 0 ? "." : secret == feats.size() - got ? ", and nobody will tell you how." : ", " + count(secret) + " of them a secret."));
        return out;
    }

    private static void add(List<Need> out, String icon, String name, int have, int need, int weight, String words) {
        if (need > 0) out.add(new Need(icon, name, have, need, weight, have >= need ? "" : words));
    }

    /** 0 to 100. A hundred is only said when nothing is left. */
    static int percent(List<Need> all) {
        double sum = 0, have = 0;
        for (Need n : all) {
            sum += n.weight;
            have += n.weight * Math.min(1, n.have / (double) n.need);
        }
        boolean full = all.stream().allMatch(n -> n.have >= n.need);
        return sum == 0 ? 0 : full ? 100 : Math.min(99, (int) (have / sum * 100));
    }
}
