package dev.worldkeepers.mob;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import net.minecraft.world.entity.EntityType;

import java.util.*;

/** What content says about one creature, with the numbers worked out. The same on both sides. */
public final class MobDef {
    /** The game caps health at 1,024. Bigger pools divide the damage instead. */
    private static final double CAP = 1000;

    /** Content may call a voice what it likes, these are the ones that were recorded. */
    private static final Map<String, String> VOICES = Map.ofEntries(Map.entry("beast", "growl"), Map.entry("dog", "growl"), Map.entry("whale", "growl"), Map.entry("giant", "growl"),
            Map.entry("person", "growl"), Map.entry("crowd", "growl"), Map.entry("cat", "squeak"), Map.entry("fish", "squeak"), Map.entry("slime", "squeak"), Map.entry("bone", "wood"),
            Map.entry("chalk", "paper"), Map.entry("cloth", "paper"), Map.entry("clock", "bell"), Map.entry("machine", "metal"), Map.entry("fire", "ghost"), Map.entry("wind", "ghost"),
            Map.entry("cow", "growl"), Map.entry("animal", "growl"), Map.entry("heavy", "growl"), Map.entry("sheep", "growl"), Map.entry("small", "squeak"), Map.entry("leaves", "paper"));

    public static final Map<String, MobDef> ALL = new LinkedHashMap<>();
    static final Map<EntityType<?>, MobDef> TYPES = new HashMap<>();
    public static final MobDef NONE = new MobDef("worldkeepers:nobody", new JsonObject());

    public final JsonObject json;
    public final String id, ns, path, name, kind, mood, move, voice, hurts;
    /** The layer of its world less one, 0 to 6: how strong things are there. */
    public final int act;
    /** damage: of one plain hit, before armor. */
    public final double health, damage, speed, arena;
    public final float size, width, height;
    public final Set<String> traits;
    public final List<Atk> attacks;
    public final List<Phase> phases = new ArrayList<>();
    /** What a boss adds in an encore and in the later phases of Merciless. */
    public final List<Atk> encore;

    /** One attack from content. */
    public static final class Atk {
        public final JsonObject json;
        public final String kind, tell, pose, say, look;
        public final int windup, cooldown, color;
        /** Hurts badly or hits a whole area. */
        final boolean big;
        public final double range, power, gauge;

        Atk(JsonObject j) {
            this(j, false);
        }

        /** Bosses always leave time to step aside. */
        Atk(JsonObject j, boolean boss) {
            json = j;
            kind = Content.str(j, "kind", "melee");
            tell = Content.str(j, "tell", "");
            pose = Content.str(j, "pose", "raise");
            say = Content.str(j, "say", "");
            look = Content.str(j, "look", "");
            cooldown = Content.integer(j, "cooldown", 60);
            color = Content.color(Content.str(j, "color", null), 0xFF4030);
            range = Content.num(j, "range", 3);
            power = Content.num(j, "power", 1);
            windup = Math.max(!boss || kind.matches("blink|heal|guard|summon|dark") ? 4 : power >= 1.6 ? 27 : power >= 1.2 ? 21 : 16, Content.integer(j, "windup", 20));
            gauge = Content.num(j, "gauge", 0);
            big = power >= 1.2 || kind.matches("slam|safe|lines|beam|leap|charge|rain|boom|cone|custom") && power >= .6;
        }

        /** Ticks of warning. Whatever the difficulty, a big hit announces itself 0.6 seconds ahead, 0.8 on Fair. */
        int warn(float share) {
            if (kind.matches("blink|heal|guard|summon|dark")) return windup;
            int least = big ? Math.max(12, Math.round(16 * Math.min(1, share))) : Math.min(windup, 9);
            return Math.max(least, Math.round(windup * share));
        }

        public double num(String key, double def) {
            return Content.num(json, key, def);
        }

        public int integer(String key, int def) {
            return Content.integer(json, key, def);
        }

        /** How far the target may stand, from skin to skin, when it begins. Content leaves range at 3 unless it means something else. */
        double reach() {
            boolean set = range != 3;
            return switch (kind) {
                case "melee", "grab" -> range;
                case "cone" -> set ? range : 6;
                case "charge", "lines" -> num("length", 14) * .9;
                case "leap" -> set ? range : 11;
                case "shoot" -> set ? range : 16;
                case "slam", "push" -> num("radius", 5) * .8;
                case "pull" -> num("radius", 8);
                case "beam" -> num("length", 20) * .9;
                case "heal", "guard", "safe" -> 64;
                case "boom" -> 1.6;
                default -> set ? range : 18;
            };
        }

        boolean close() {
            return switch (kind) {
                case "melee", "grab", "cone", "slam", "push", "boom" -> true;
                default -> false;
            };
        }
    }

    public record Phase(double at, List<Atk> attacks, Set<String> traits, String say) {}

    MobDef(String id, JsonObject j) {
        json = j;
        this.id = id;
        int colon = id.indexOf(':');
        ns = id.substring(0, colon);
        path = id.substring(colon + 1);
        Bosses.Boss plan = Bosses.by(id);
        if (plan != null) {
            // Everybody who reads the entry, also the journal, finds what the plan says.
            j.addProperty("name", plan.name(id));
            j.addProperty("tip", plan.trick());
            j.addProperty("title", "");
            j.addProperty("kind", plan.last() ? "boss" : "miniboss");
        }
        name = Content.str(j, "name", path);
        kind = Content.str(j, "kind", "mob");
        boolean person = kind.equals("npc");
        mood = Content.str(j, "mood", person ? "calm" : "hostile");
        move = Content.str(j, "move", "walk");
        voice = VOICES.getOrDefault(Content.str(j, "voice", ""), Content.str(j, "voice", ""));
        hurts = Content.str(j, "hurts", "normal");
        act = Balance.step(ns, Content.integer(j, "act", 1));
        // As strong as the set one should have at its place. At home a set is stronger, bosses count on that, others do not.
        double hits = Content.num(j, "hits", kind.equals("boss") ? 150 : kind.equals("miniboss") ? 45 : 5) * Tuning.health(id, boss());
        if (plan != null && !plan.last()) hits = Math.min(hits, Tuning.MOST / plan.mobs().size());
        health = Math.max(1, Balance.grown(Balance.enemyHealth(act, hits), Bosses.level(id), boss()));
        damage = Balance.grown(Balance.enemyDamage(act, hurts), Bosses.level(id), boss());
        speed = Content.num(j, "speed", 1);
        arena = Content.num(j, "arena", 16);
        size = (float) Content.num(j, "size", 1);
        var box = Content.list(j, "box");
        width = box.size() == 2 ? box.get(0).getAsFloat() : .6f * size;
        height = box.size() == 2 ? box.get(1).getAsFloat() : 1.8f * size;
        traits = Set.copyOf(Content.strings(j, "traits"));
        List<Atk> own = new ArrayList<>(atks(j, "attacks"));
        for (JsonObject p : Content.objects(j, "phases")) {
            List<Atk> list = new ArrayList<>(atks(p, "attacks"));
            list.addAll(own);
            Set<String> t = new HashSet<>(traits);
            t.addAll(Content.strings(p, "traits"));
            phases.add(new Phase(Content.num(p, "at", 1), list, t, Content.str(p, "say", "")));
        }
        phases.sort(Comparator.comparingDouble(p -> -p.at));
        if (own.isEmpty() && phases.isEmpty() && !person && !mood.equals("calm") && !mood.equals("shy") && !has("explodes")) {
            JsonObject bump = new JsonObject();
            bump.addProperty("range", 1.6);
            bump.addProperty("windup", 14);
            bump.addProperty("cooldown", 30);
            bump.addProperty("pose", "lean");
            own.add(new Atk(bump));
        }
        attacks = own;
        List<Atk> wild = atks(j, "encore");
        encore = !wild.isEmpty() || !boss() ? wild : List.of(
                new Atk(plain("kind", "slam", "radius", 5, "rings", 3, "windup", 30, "cooldown", 160, "power", 1, "tell", "AND AGAIN", "color", "#ffb020"), true),
                new Atk(plain("kind", "lines", "count", 9, "length", 16, "width", 1.8, "windup", 26, "cooldown", 140, "power", 1, "tell", "ONCE MORE!", "pose", "spin", "color", "#c060ff"), true));
        if (phases.isEmpty()) phases.add(new Phase(1, own, traits, ""));
    }

    static JsonObject plain(Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i < kv.length; i += 2) {
            if (kv[i + 1] instanceof Number n) o.addProperty((String) kv[i], n);
            else o.addProperty((String) kv[i], kv[i + 1].toString());
        }
        return o;
    }

    private List<Atk> atks(JsonObject o, String key) {
        return Content.objects(o, key).stream().map(a -> new Atk(a, boss())).toList();
    }

    public boolean boss() {
        return kind.equals("boss") || kind.equals("miniboss");
    }

    public boolean has(String trait) {
        return arg(traits, trait) != null;
    }

    /** What follows the name: "splits:ns:mob:2" gives "ns:mob:2". Empty without one, null when the trait is missing. */
    static String arg(Set<String> traits, String trait) {
        for (String t : traits) {
            if (t.equals(trait)) return "";
            if (t.startsWith(trait) && t.charAt(trait.length()) == ':') return t.substring(trait.length() + 1);
        }
        return null;
    }

    double bar() {
        return Math.min(CAP, health);
    }

    /** Real health per point of the game's health. */
    double pool() {
        return health / bar();
    }

    static MobDef of(EntityType<?> type) {
        return TYPES.getOrDefault(type, NONE);
    }

    public static MobDef of(String id) {
        return ALL.getOrDefault(id, NONE);
    }

    /** The item id and count of one entry: "a:b*2", ["a:b",2] or ["a:b",min,max,chance]. */
    static net.minecraft.world.item.ItemStack stack(JsonElement e, net.minecraft.util.RandomSource random) {
        return stack(e, random, 1);
    }

    /** luck multiplies the chance, and what goes beyond certainty comes on top. */
    static net.minecraft.world.item.ItemStack stack(JsonElement e, net.minecraft.util.RandomSource random, double luck) {
        String id;
        int n = 1;
        double chance = 1;
        if (e.isJsonArray()) {
            var a = e.getAsJsonArray();
            id = a.get(0).getAsString();
            if (a.size() > 1) n = a.get(1).getAsInt();
            if (a.size() > 2) n += random.nextInt(Math.max(1, a.get(2).getAsInt() - n + 1));
            if (a.size() > 3) chance = a.get(3).getAsDouble();
        } else {
            String[] s = e.getAsString().split("\\*");
            id = s[0];
            if (s.length > 1) n = Integer.parseInt(s[1]);
        }
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
        chance *= luck;
        n = Math.min(n * ((int) chance + (random.nextDouble() < chance % 1 ? 1 : 0)), item.getDefaultMaxStackSize());
        return n <= 0 ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(item, n);
    }
}
