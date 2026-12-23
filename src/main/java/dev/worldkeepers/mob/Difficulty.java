package dev.worldkeepers.mob;

import dev.worldkeepers.core.Facts;
import net.minecraft.server.MinecraftServer;

import java.util.Locale;

/** How hard the whole save is. Chosen at the start, can be changed at any time: every number is read at the moment it is needed. */
public enum Difficulty {
    //        damage health pause warning crowd loot elites chain
    GENTLE(   .55f,  .8f,   1.35f, 1.25f,  1,   1,     .025f, .2f),
    FAIR(     1,     1,     1,     1,      2,   1,     .05f,  .5f),
    CRUEL(    1.25f, 1.1f,  .9f,   .95f,   3,   1.5f,  .08f,  .6f),
    MERCILESS(1.85f, 1.25f, .7f,   .82f,   4,   2.25f, .12f,  .8f);

    public static final String FACT = "worldkeepers:difficulty";
    /** What a hit does and what one takes. */
    public final float damage, health;
    /** Length of the pauses between attacks and of the warning before them. */
    public final float pause, warning;
    /** How many ordinary creatures may swing at one player at the same time. */
    public final int crowd;
    /** Expected amount of loot. */
    public final float loot;
    /** Chance of an ordinary creature to be an elite. */
    public final float elites;
    /** Chance of a boss in the second half of a phase to attack twice in one breath. */
    public final float chain;

    Difficulty(float damage, float health, float pause, float warning, int crowd, float loot, float elites, float chain) {
        this.damage = damage;
        this.health = health;
        this.pause = pause;
        this.warning = warning;
        this.crowd = crowd;
        this.loot = loot;
        this.elites = elites;
        this.chain = chain;
    }

    /** Share of the damage a boss keeps. On the two hardest its longer life and shorter pauses alone cost a player far more, and long fights add everything up. */
    double boss(String kind) {
        boolean big = kind.equals("boss");
        return this == CRUEL ? big ? .74 : .9 : this == MERCILESS ? big ? .55 : .65 : 1;
    }

    public static Difficulty of(MinecraftServer server) {
        return parse(Facts.get(server, FACT));
    }

    /** FAIR for anything unknown. */
    public static Difficulty parse(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "gentle" -> GENTLE;
            case "cruel" -> CRUEL;
            case "merciless" -> MERCILESS;
            default -> FAIR;
        };
    }

    public static void set(MinecraftServer server, Difficulty d) {
        Facts.set(server, FACT, d.name().toLowerCase(Locale.ROOT));
    }
}
