package dev.worldkeepers.combat;

import java.util.Locale;

/** How a weapon handles. power is the share of the tier's damage one good hit does, weight 0 to 3 is how hard it feels. */
public enum Type {
    //         class        power pace reach arc  weight wind swing guard
    SWORD("swordsman",      .95f, 10, 3.7f, 115, 1, 0, 7, .5f),
    GREATSWORD("swordsman", 2f, 21, 4.5f, 190, 2, 4, 12, 0),
    BOW("archer",           2.9f, 10, 3f, 60, 1, 0, 6, 0),
    CROSSBOW("archer",      2.8f, 10, 3f, 60, 2, 0, 6, 0),
    STAFF("mage",           .65f, 9, 0, 0, 0, 0, 6, 0),
    SPELLBOOK("mage",       .3f, 13, 0, 0, 0, 0, 7, 0),
    DAGGERS("assassin",     .47f, 5, 3.2f, 80, 0, 0, 4, 0),
    THROWING("assassin",    .6f, 8, 0, 0, 0, 0, 5, 0),
    HAMMER("guardian",      1.6f, 22, 3.6f, 90, 3, 5, 13, .8f),
    SPEAR("guardian",       1.2f, 13, 5.4f, 40, 1, 1, 7, 0),
    SHIELD("guardian",      .9f, 15, 3.2f, 100, 2, 0, 7, 1),
    CATALYST("summoner",    .9f, 11, 0, 0, 0, 0, 6, 0),
    TOTEM("summoner",       .5f, 11, 0, 0, 0, 0, 6, 0),
    SCYTHE("summoner",      1.25f, 17, 4.6f, 200, 2, 2, 10, 0),
    GAUNTLETS("assassin",   .36f, 4, 3f, 80, 0, 0, 4, 0),
    FLAIL("guardian",       1.2f, 17, 4.8f, 170, 2, 2, 10, 0),
    CANNON("archer",        1.3f, 11, 0, 0, 2, 0, 7, 0);

    public final String owner;
    public final float power, reach, guard;
    public final int pace, arc, weight, wind, swing;

    Type(String owner, float power, int pace, float reach, int arc, int weight, int wind, int swing, float guard) {
        this.owner = owner;
        this.power = power;
        this.pace = pace;
        this.reach = reach;
        this.arc = arc;
        this.weight = weight;
        this.wind = wind;
        this.swing = swing;
        this.guard = guard;
    }

    public String owner(Weapon weapon) {
        return weapon.family instanceof Relic r ? r.extra.clazz() : owner;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Type of(String id) {
        return valueOf(id.toUpperCase(Locale.ROOT));
    }

    /** Swung by hand, so the third hit in a row is the heavy one. */
    boolean blade() {
        return reach > 0 && this != HAMMER && this != BOW && this != CROSSBOW;
    }

    /** Worn or held in both hands. */
    public boolean pair() {
        return this == DAGGERS || this == GAUNTLETS;
    }

    boolean bow() {
        return this == BOW || this == CROSSBOW;
    }

    /** Whose tool it was before it was a weapon, or "". */
    String from() {
        return switch (this) {
            case SCYTHE -> "Nethercote brings in the hay with these.";
            case GAUNTLETS -> "The bakers of Firstmark take bread out with these. And people.";
            case FLAIL -> "A bucket used to hang on it. The well keepers of the valley swing it when the water is low.";
            case CANNON -> "The valley's farmers shout at crows with it. The crows have never got used to it.";
            default -> "";
        };
    }

    /** What the type itself does, for the tooltip. */
    String text() {
        return switch (this) {
            case SWORD -> "Three-hit combo, the third is heavy. Right click guards, at the last moment it parries.";
            case GREATSWORD -> "Slow and wide. Hold right click for an overhead blow.";
            case BOW -> "Hold right click. A full draw is worth waiting for.";
            case CROSSBOW -> "Hold right click to wind it. Flies flat and goes through two.";
            case STAFF -> "Left click for bolts, the third goes through three. Hold right click for the big one.";
            case SPELLBOOK -> "Left click throws three pages, the third time seven. Hold right click to write a circle.";
            case DAGGERS -> "Fast. Hits from behind count more. Right click dashes.";
            case THROWING -> "Left click throws one, right click three. Every third jumps on to the next two.";
            case HAMMER -> "Slams. Right click blocks, and a blocked hit is stored for the next slam.";
            case SPEAR -> "Longer than their arm. Right click lunges.";
            case SHIELD -> "Right click blocks everything from the front. Left click bashes.";
            case CATALYST -> "Left click sends a wisp that finds its own way. Right click calls a helper, and points it at a target. Sneak and right click sends it home.";
            case SCYTHE -> "Wide cuts that drag them in, the third goes all the way round. The weaker they are, the deeper it cuts, and what it reaps heals you. Right click hauls in everybody ahead.";
            case GAUNTLETS -> "Very fast. Every tenth hit in a row sends them flying. Right click grabs one, left click throws it at the others. What is too heavy to lift gets an uppercut.";
            case FLAIL -> "Hold right click to whirl it around you, faster and faster. Let go and the head flies out, hooks a light enemy and brings it back. A heavy one, or a wall, brings you.";
            case CANNON -> "Four shells. The kick throws you back: aim at the ground and jump. Right click loads one, and a second click right on the beat loads a hot one.";
            case TOTEM -> "Left click lobs a lump that bursts. Right click places a helper that holds its ground. Two at a time.";
        };
    }
}
