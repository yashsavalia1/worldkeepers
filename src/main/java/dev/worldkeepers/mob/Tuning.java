package dev.worldkeepers.mob;

import java.util.HashMap;
import java.util.Map;

/** For each boss: share of its written damage, share of its written hits (halved health included), pauses, damage on Cruel. Measured in played fights. One hit is one plain blow with the set that the plan wants at that place. */
final class Tuning {
    private static final Map<String, Float> DAMAGE = new HashMap<>(), HEALTH = new HashMap<>(), CALM = new HashMap<>(), CRUEL = new HashMap<>();

    static {
        for (String line : """
                bone_orchard:anniversary 0.63 1.17 1.00 0.93
                bone_orchard:old_sow 0.64 0.80 1.00
                bone_orchard:sexton 0.67 1.06 1.00
                bone_orchard:toothache 0.97 1.00 1.00
                borrowed_moon:fathom 0.50 0.99 1.00
                borrowed_moon:hale 1.40 1.13 0.65
                borrowed_moon:reverend 1.46 1.35 0.65
                borrowed_moon:seamwright 1.32 1.10 0.65
                buried_sun:king_upstairs 1.98 0.94 1.00
                buried_sun:old_grist 1.77 2.03 0.65
                buried_sun:sunkeeper 0.75 0.75 1.00
                buried_sun:the_index 0.83 1.22 1.00
                empty_throne:first_draft 0.99 0.68 2.00
                empty_throne:ruler_abel 0.27 1.55 1.50 0.93
                empty_throne:ruler_dinah 0.46 1.47 1.20 0.93
                empty_throne:ruler_edmund 0.71 1.20 2.20
                empty_throne:ruler_hanne 0.55 1.16 2.20
                empty_throne:ruler_ruth 0.97 1.05 1.20
                empty_throne:ruler_walter 1.01 1.05 1.20
                empty_throne:sedan 1.46 1.36 0.65
                empty_throne:understudy 1.22 1.51 0.65
                false_heaven:bellkeeper 0.79 1.33 1.25 0.98
                false_heaven:host 2.12 1.39 1.00
                false_heaven:iron_frame 0.66 1.24 1.00
                false_heaven:strake 1.25 1.48 1.00
                firstmark:bandit_chief 0.49 1.08 1.00
                firstmark:lost_mile 1.04 0.81 1.00
                firstmark:the_landlord 0.53 0.94 1.00
                last_migration:cartbreaker 0.67 0.98 1.00
                last_migration:drover 0.97 0.98 1.00
                last_migration:follower 0.73 0.68 1.00
                last_migration:number_six 0.64 0.65 1.00 0.88
                museum:attendant 1.21 0.80 1.00
                museum:exhibit_88 0.84 0.98 1.00
                museum:light_man 0.97 0.88 1.00
                museum:quarter_to 0.39 0.61 1.00
                night_shift:blank_page 1.00 0.50
                night_shift:lost_property 1.00 0.50
                night_shift:supervisor 1.00 0.50
                seventh_expedition:argument 0.41 1.06 1.25 0.93
                seventh_expedition:dummy 0.27 1.48 1.00 0.90
                seventh_expedition:ilse 0.68 0.99 1.00
                seventh_expedition:regulator 0.37 1.15 1.25
                sleeping_kingdom:commodores_pike 1.09 0.76 1.00
                sleeping_kingdom:knocker_up 0.58 1.09 1.00 0.96
                sleeping_kingdom:long_queue 0.46 0.88 1.00
                sleeping_kingdom:osbert 0.47 0.72 1.00 0.98
                trades:lost_trunk 0.54 0.48
                workshop:do_not_wind 0.44 0.84 1.00
                workshop:nearly 1.48 0.82 0.80
                workshop:overdone 0.39 0.64 1.00
                workshop:wet_paint 0.19 0.35 1.25
                """.lines().toList()) {
            String[] a = line.trim().split(" ");
            if (a.length < 3) continue;
            DAMAGE.put(a[0], Float.parseFloat(a[1]));
            HEALTH.put(a[0], Float.parseFloat(a[2]));
            if (a.length > 3) CALM.put(a[0], Float.parseFloat(a[3]));
            if (a.length > 4) CRUEL.put(a[0], Float.parseFloat(a[4]));
        }
    }

    /** So many plain hits a miniboss stands at most, two that fight together share them. Some were full bosses once. */
    static final double MOST = 90;

    private Tuning() {}

    private static float damage(String boss) {
        return DAMAGE.getOrDefault(boss, MobDef.of(boss).boss() ? .65f : 1);
    }

    /** Above 1 it pauses longer and announces its attacks earlier, below 1 it hurries. */
    static float calm(String boss) {
        return CALM.getOrDefault(boss, 1f);
    }

    /** A fifth number in its line: share of its damage on Cruel only, for those that stand out there but not on Fair. */
    static float damage(String boss, Difficulty hard) {
        return damage(boss) * (hard == Difficulty.CRUEL ? CRUEL.getOrDefault(boss, 1f) : 1);
    }

    static float health(String id, boolean boss) {
        return HEALTH.getOrDefault(id, boss ? .8f : 1);
    }
}
