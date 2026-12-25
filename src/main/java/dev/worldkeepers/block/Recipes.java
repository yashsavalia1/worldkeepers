package dev.worldkeepers.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Content recipes. Hand and cook recipes enter the game as ordinary data-pack files with their recipe book entries. */
public final class Recipes {
    /** in: "ns:item*4". */
    public record Recipe(ResourceLocation id, String at, String out, int n, List<String> in) {
        public ItemStack result() {
            return BlockSystem.stack(out + "*" + n);
        }

        public List<ItemStack> ingredients() {
            return in.stream().map(BlockSystem::stack).toList();
        }
    }

    private static List<Recipe> all;
    private static final JsonObject GONE = read("/wk/gone.json").getAsJsonObject();

    private Recipes() {}

    public static synchronized List<Recipe> all() {
        if (all != null) return all;
        List<Recipe> out = new ArrayList<>();
        each("recipes", (ns, r) -> out.add(new Recipe(ResourceLocation.parse(str(r, "id", "")), str(r, "at", "hand"), str(r, "out", ""), integer(r, "n", 1), strings(r, "in"))));
        return all = List.copyOf(out);
    }

    /** Adds ours to what the data packs brought. A data pack that has the same id wins. */
    public static void scan(String directory, Map<ResourceLocation, JsonElement> files) {
        if (!directory.equals("recipe") && !directory.equals("advancement")) return;
        boolean book = directory.equals("advancement");
        if (!book) files.entrySet().removeIf(e -> replaced(e.getKey(), e.getValue()));
        for (Recipe r : all()) {
            if (r.result().isEmpty() || r.ingredients().stream().anyMatch(ItemStack::isEmpty)) continue;
            Map<ResourceLocation, JsonObject> made = files(r);
            if (book) files.putIfAbsent(r.id.withPrefix("recipes/"), unlock(r, made.keySet()));
            else made.forEach(files::putIfAbsent);
        }
    }

    /** What other mods make in another way than the plan, wk/gone.json. */
    private static boolean replaced(ResourceLocation id, JsonElement recipe) {
        if (namespaces().contains(id.getNamespace()) || !(recipe instanceof JsonObject o)) return false;
        for (String s : strings(GONE, "ids")) if (id.toString().matches(s)) return true;
        JsonElement made = o.has("result") ? o.get("result") : o.get("results");
        while (made instanceof JsonArray a && !a.isEmpty()) made = a.get(0);
        while (made instanceof JsonObject r) made = r.has("id") ? r.get("id") : r.get("item");
        return made != null && made.isJsonPrimitive() && strings(GONE, "out").contains(made.getAsString()) && !id.getPath().endsWith("_clean");
    }

    private static Map<ResourceLocation, JsonObject> files(Recipe r) {
        Map<ResourceLocation, JsonObject> out = new LinkedHashMap<>();
        List<ItemStack> in = r.ingredients();
        JsonObject content = get("items", r.out);
        boolean food = content != null && str(content, "kind", "").equals("food");
        // Vanilla ovens take one item and give one item. A dish of several things is put together like a stew.
        if (r.at.equals("cook") && r.n == 1 && in.size() == 1 && in.getFirst().getCount() == 1) {
            out.put(r.id, oven("smelting", 200, r, food));
            if (food) {
                out.put(r.id.withSuffix("_from_smoking"), oven("smoking", 100, r, true));
                out.put(r.id.withSuffix("_from_campfire"), oven("campfire_cooking", 600, r, true));
            } else out.put(r.id.withSuffix("_from_blasting"), oven("blasting", 100, r, false));
            return out;
        }
        JsonObject o = new JsonObject(), result = new JsonObject();
        JsonArray parts = new JsonArray();
        // Any wood will do, except where wood is all there is: four planks are a crafting table.
        boolean only = in.stream().allMatch(s -> wood(s) != null);
        for (ItemStack s : in) for (int i = 0; i < s.getCount(); i++) parts.add(only ? item(s) : any(s));
        if (parts.size() > 9) {
            Worldkeepers.LOG.error("Recipe {} needs {} items, a crafting grid holds 9", r.id, parts.size());
            return out;
        }
        o.addProperty("type", "minecraft:crafting_shapeless");
        o.addProperty("category", get("blocks", r.out) != null ? "building" : "misc");
        o.add("ingredients", parts);
        result.addProperty("id", r.out);
        result.addProperty("count", r.n);
        o.add("result", result);
        out.put(r.id, o);
        return out;
    }

    private static JsonObject oven(String type, int time, Recipe r, boolean food) {
        JsonObject o = new JsonObject(), result = new JsonObject();
        o.addProperty("type", "minecraft:" + type);
        o.addProperty("category", food ? "food" : "misc");
        o.add("ingredient", item(r.ingredients().getFirst()));
        result.addProperty("id", r.out);
        o.add("result", result);
        o.addProperty("experience", .35);
        o.addProperty("cookingtime", time);
        return o;
    }

    private static String wood(ItemStack s) {
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        return !id.matches("minecraft:(dark_)?(oak|spruce|birch|jungle|acacia|cherry|mangrove)_(planks|slab|log)") ? null : id.endsWith("planks") ? "planks" : id.endsWith("slab") ? "wooden_slabs" : "logs";
    }

    private static JsonObject any(ItemStack s) {
        String tag = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().startsWith("oak_") ? wood(s) : null;
        if (tag == null) return item(s);
        JsonObject o = new JsonObject();
        o.addProperty("tag", "minecraft:" + tag);
        return o;
    }

    private static JsonObject item(ItemStack s) {
        JsonObject o = new JsonObject();
        o.addProperty("item", BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
        return o;
    }

    /** The recipe book opens a recipe when the player first holds one of its own-world ingredients. */
    private static JsonObject unlock(Recipe r, Set<ResourceLocation> recipes) {
        List<String> ids = new ArrayList<>(r.ingredients().stream().map(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).toList());
        if (ids.stream().anyMatch(i -> !i.startsWith("minecraft:"))) ids.removeIf(i -> i.startsWith("minecraft:"));
        JsonObject o = new JsonObject(), criteria = new JsonObject(), rewards = new JsonObject();
        JsonArray any = new JsonArray(), all = new JsonArray(), given = new JsonArray();
        for (String id : ids) {
            JsonObject c = new JsonObject(), cond = new JsonObject(), item = new JsonObject();
            JsonArray items = new JsonArray();
            item.addProperty("items", id);
            items.add(item);
            cond.add("items", items);
            c.addProperty("trigger", "minecraft:inventory_changed");
            c.add("conditions", cond);
            criteria.add("has_" + id, c);
            any.add("has_" + id);
        }
        all.add(any);
        recipes.forEach(id -> given.add(id.toString()));
        rewards.add("recipes", given);
        o.addProperty("parent", "minecraft:recipes/root");
        o.add("criteria", criteria);
        o.add("requirements", all);
        o.add("rewards", rewards);
        return o;
    }
}
