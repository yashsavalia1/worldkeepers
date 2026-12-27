package dev.worldkeepers.combat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.gacha.Gacha;
import dev.worldkeepers.story.StorySystem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Each player can claim each reward in design/rare.py once. */
public final class Extras {
    /** world: where it belongs, not always the namespace of its id. way: boss, chest, craft, quest or trade. where: that place, quest or person. */
    public record Extra(String id, String name, String world, String way, String where, List<Forge.Cost> wants, String says, String clazz, String rarity, String best, String kind) {
        public String owner() {
            return clazz.substring(0, 1).toUpperCase(Locale.ROOT) + clazz.substring(1);
        }

        public int color() {
            return switch (rank()) {
                case 0 -> 0x5599FF;
                case 1 -> 0xC47AFF;
                default -> Relic.COLOR;
            };
        }

        /** 0 Rare, 1 Epic, 2 Legendary. */
        public int rank() {
            return Math.max(0, List.of("Rare", "Epic", "Legendary").indexOf(rarity));
        }
    }

    /** By item id. */
    public static final Map<String, Extra> ALL = read();
    /** In Keeper: whoever has one, however they got it. */
    private static final String HAS = "relics";
    /** In Keeper: which sure ways are used up. */
    private static final String DONE = "extras";

    private Extras() {}

    private static Map<String, Extra> read() {
        Map<String, Extra> out = new LinkedHashMap<>();
        for (var world : Design.section("rare").entrySet()) for (JsonElement e : world.getValue().getAsJsonArray()) {
            JsonObject x = e.getAsJsonObject();
            List<Forge.Cost> wants = new ArrayList<>();
            for (JsonElement w : Content.list(x, "wants")) wants.add(new Forge.Cost(w.getAsJsonArray().get(0).getAsString(), w.getAsJsonArray().get(1).getAsInt()));
            String id = Content.str(x, "id", "");
            out.put(id, new Extra(id, Content.str(x, "name", id), world.getKey(), Content.str(x, "way", ""), Content.str(x, "where", ""), List.copyOf(wants), Content.str(x, "says", ""), Content.str(x, "class", ""), Content.str(x, "rarity", "Rare"), Content.str(x, "best", ""), Content.str(x, "kind", "")));
        }
        return Collections.unmodifiableMap(out);
    }

    public static void init() {
        Relic.add("worldkeepers:makers_mark", new MakersMark());
        Hooks.onSignal((p, id, count) -> {
            if (id.startsWith("won:")) from(p, "boss", id.substring(4));
            else if (id.equals("chest:buried_sun/winter_garden")) from(p, "chest", id.substring(6));
            else if ((id.startsWith("made:") || id.startsWith("craft:")) && ALL.containsKey(id.substring(id.indexOf(':') + 1))) got(p, id.substring(id.indexOf(':') + 1));
        });
    }

    /** Got it once, by whatever way. */
    public static boolean has(ServerPlayer p, String id) {
        return Keeper.of(p).sub(HAS).contains(id);
    }

    /** They have it from now on, from the gacha or their own hands. Its sure way then pays marks. The item is not given here. */
    public static void got(ServerPlayer p, String id) {
        if (!ALL.containsKey(id) || has(p, id)) return;
        Keeper k = Keeper.of(p);
        k.sub(HAS).putInt(id, 1);
        k.sync();
        if (CombatSystem.WEAPONS.get(id) instanceof Weapon w && w.family instanceof Relic r) r.reveal(p, w);
    }

    /** What a boss, a quest or a trade gives. place: "firstmark/fort", "firstmark/pie", "firstmark/tolly". */
    public static List<Extra> at(String way, String place) {
        return ALL.values().stream().filter(x -> x.way.equals(way) && (x.world + "/" + x.where).equals(place)).toList();
    }

    /** The sure way: gives what is there to get, the first time. */
    public static void from(ServerPlayer p, String way, String place) {
        for (Extra x : at(way, place)) {
            ItemStack s = take(p, x.id);
            if (!s.isEmpty()) StorySystem.give(p, s);
        }
    }

    /** For the chest with the mark "extra:id": the weapon the first time this player opens one like it, else nothing. Whoever has it already gets marks. */
    public static ItemStack take(ServerPlayer p, String id) {
        Extra x = ALL.get(id);
        CompoundTag done = Keeper.of(p).sub(DONE);
        if (x == null || done.getBoolean(id)) return ItemStack.EMPTY;
        done.putBoolean(id, true);
        if (!x.clazz.equals(Keeper.of(p).tag().getString("class"))) {
            String article = x.clazz.startsWith("a") ? "an " : "a ";
            Gacha.free(p, 1, x.name + " is for " + article + x.owner() + ".");
            return ItemStack.EMPTY;
        }
        if (has(p, id)) {
            long marks = Income.units(x.world, Content.num(Design.section("coins"), "owned", 0));
            Marks.give(p, marks);
            p.sendSystemMessage(Component.literal("You have " + x.name + " already. You get " + Marks.text(marks) + " for it."));
            Keeper.of(p).sync();
            return ItemStack.EMPTY;
        }
        got(p, id);
        return StorySystem.stack(id);
    }

    /** Whether this player can still get it by its sure way. */
    public static boolean open(ServerPlayer p, String id) {
        return ALL.containsKey(id) && !Keeper.of(p).sub(DONE).getBoolean(id);
    }

    /** Swaps the things for the weapon. False, and nothing is taken, when something is missing or it was done before. */
    public static boolean trade(ServerPlayer p, String id) {
        Extra x = ALL.get(id);
        if (x == null || !x.way.equals("trade") || !open(p, id) || x.wants.stream().anyMatch(c -> StorySystem.count(p, c.item()) < c.need())) return false;
        x.wants.forEach(c -> StorySystem.take(p, c.item(), c.need()));
        from(p, "trade", x.world + "/" + x.where);
        return true;
    }

    /** One short sentence: how to get it. */
    public static String how(String id) {
        Extra x = ALL.get(id);
        if (x == null) return "";
        JsonObject w = Design.world(x.world);
        return switch (x.way) {
            case "boss" -> "Beat " + lower(entry(w, "places", x.where, "boss")) + ".";
            case "chest" -> "Open the chest: " + entry(w, "places", x.where, "name") + ".";
            case "craft" -> "Craft it.";
            case "quest" -> "Do the quest \"" + entry(w, "quests", x.where, "name") + "\".";
            default -> "Trade with " + entry(w, "people", x.where, "name") + ".";
        };
    }

    private static String lower(String name) {
        return name.startsWith("The ") ? "the " + name.substring(4) : name;
    }

    private static String entry(JsonObject world, String list, String id, String key) {
        for (JsonObject o : Content.objects(world, list)) if (Content.str(o, "id", "").equals(id)) return Content.str(o, key, id);
        return id;
    }
}
