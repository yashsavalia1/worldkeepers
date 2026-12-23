package dev.worldkeepers.core;

/** Numbers from docs/progression.md. Tier and act: 0 prologue, 1 to 4 the acts, 5 after the end. */
public final class Balance {
    public static final String[] TIERS = {"Basic", "Enhanced", "Rare", "Epic", "Legendary", "Mythic", "Ascended"};
    private static final double[] WEAPON = {6, 10, 15, 28, 45, 70, 95};
    private static final double[] THREAT = {1, 1.5, 2.2, 2.9, 3.5, 4.2};

    /** By act. A player deals far more than plain blows, and more so in every act: combos, charge, worn things. From played fights, see docs/difficulty.md. */
    private static final double[] BOSS_HEALTH = {1.3, 1.3, 1.8, 1.75, 2.1, 2.1}, MINIBOSS_HEALTH = {1.2, 1.35, 1.6, 1.85, 1.5, 1.5};
    private static final double[] BOSS_DAMAGE = {0.58, 0.70, 0.56, 0.80, 0.99, 0.99}, MINIBOSS_DAMAGE = {0.54, 0.68, 0.49, 0.82, 0.54, 0.54};

    private Balance() {}

    public static double weapon(int tier) {
        return WEAPON[Math.clamp(tier, 0, WEAPON.length - 1)];
    }

    /** The weapon tier a player is expected to carry in an act. */
    public static int tier(int act) {
        return Math.clamp(act + 1, 1, 6);
    }

    public static double enemyHealth(int act, double hits) {
        return hits * weapon(tier(act)) * (act == 0 ? .8 : 1);
    }

    /** Factor on the health of a boss or miniboss, so that a fight lasts as long as it is meant to. */
    public static double bossHealth(int act, String kind) {
        return big(act, kind, BOSS_HEALTH, MINIBOSS_HEALTH);
    }

    /** Factor on its damage: a longer fight may not hurt harder as well. */
    public static double bossDamage(int act, String kind) {
        return big(act, kind, BOSS_DAMAGE, MINIBOSS_DAMAGE);
    }

    private static double big(int act, String kind, double[] boss, double[] miniboss) {
        return switch (kind) {
            case "boss" -> boss[Math.clamp(act, 0, 5)];
            case "miniboss" -> miniboss[Math.clamp(act, 0, 5)];
            default -> 1;
        };
    }

    /** Before armour. Players have 20 to 40 health, matching armour lets 50 to 75 percent of (this / threat * 1.2) through. */
    public static double enemyDamage(int act, String hurts) {
        double base = switch (hurts) {
            case "light" -> 2;
            case "heavy" -> 6;
            case "brutal" -> 9;
            default -> 3.5;
        };
        return base * threat(act);
    }

    public static double threat(int act) {
        return THREAT[Math.clamp(act, 0, THREAT.length - 1)];
    }
}
