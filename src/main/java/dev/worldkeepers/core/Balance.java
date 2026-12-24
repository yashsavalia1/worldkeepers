package dev.worldkeepers.core;

import com.google.gson.JsonObject;

/** How strong things are. A step is the layer of a world less one, 0 to 6. The base numbers come from the plan. */
public final class Balance {
    public static final String[] TIERS = {"Basic", "Enhanced", "Rare", "Epic", "Legendary", "Mythic", "Ascended"};
    private static final double[] WEAPON = numbers("weapon"), ARMOR = numbers("armor");
    /** In its own world a set is this much stronger. */
    public static final double HOME = Content.num(Design.section("numbers"), "home", 1.3);
    /** One level of a set, four of them make it 1.6 times as strong. */
    private static final double LEVEL = Math.pow(Content.num(Design.section("numbers"), "top", 1.6), .25);
    private Balance() {}

    private static double[] numbers(String key) {
        JsonObject o = Content.obj(Design.section("numbers"), key);
        double[] out = new double[7];
        for (int i = 0; i < 7; i++) out[i] = Content.num(o, String.valueOf(i + 1), 1);
        return out;
    }

    private static double at(double[] all, int step) {
        return all[Math.clamp(step, 0, all.length - 1)];
    }

    /** The step of a world, or what its content says when the plan does not know it. */
    public static int step(String ns, int otherwise) {
        int layer = Design.layer(ns);
        return layer > 0 ? layer - 1 : otherwise;
    }

    public static int step(String ns) {
        return step(ns, Content.integer(Content.world(ns), "act", 0));
    }

    /** One good hit with a set weapon at level 1, away from its world. */
    public static double weapon(int step) {
        return at(WEAPON, step);
    }

    /** All four pieces of a set at level 1, away from their world. */
    public static double armor(int step) {
        return at(ARMOR, step);
    }

    /** level 1 to 5. */
    public static double grown(double base, int level, boolean home) {
        return base * Math.pow(LEVEL, Math.clamp(level, 1, 5) - 1) * (home ? HOME : 1);
    }

    /** Weapons are as strong as the step of their world. */
    public static int tier(int step) {
        return Math.clamp(step, 0, 6);
    }

    /** Of an ordinary creature that stands so many plain hits. The level of its place and the home world come on top. */
    public static double enemyHealth(int step, double hits) {
        return hits * weapon(step);
    }

    /** Before armor, see Armour.absorb for what is left. */
    public static double enemyDamage(int step, String hurts) {
        double base = switch (hurts) {
            case "light" -> 2;
            case "heavy" -> 6;
            case "brutal" -> 9;
            default -> 3.5;
        };
        return base * threat(step);
    }

    /** How much harder creatures of this step hit than those of the first world. */
    public static double threat(int step) {
        return armor(step) / armor(0);
    }
}
