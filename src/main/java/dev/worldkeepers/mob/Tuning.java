package dev.worldkeepers.mob;

import java.util.HashMap;
import java.util.Map;

/** Share of its written damage each boss really deals and of its health it has, so that a fight lasts long enough and an average player wins about two of three first tries on Fair and four of five against minibosses. Measured, see docs/difficulty.md: the run prints new lines for this table. */
final class Tuning {
    private static final Map<String, Float> DAMAGE = new HashMap<>(), HEALTH = new HashMap<>(), CALM = new HashMap<>(), CRUEL = new HashMap<>();

    static {
        for (String line : """
                bone_orchard:anniversary 1.12 1.30 1.00 0.93
                bone_orchard:bellwether 1.03 0.80 1.50 0.89
                bone_orchard:little_finger 1.66 1.63 1.00
                bone_orchard:old_sow 1.30 1.00 1.00
                bone_orchard:sexton 1.20 1.18 1.00
                bone_orchard:toothache 1.97 1.25 1.00
                bone_orchard:unnamed 1.30 1.35 1.00
                borrowed_moon:bailiff 1.31 1.61 1.00
                borrowed_moon:borrower 1.06 1.32 1.00
                borrowed_moon:fathom 0.90 1.10 1.00
                borrowed_moon:hale 2.50 1.26 0.65
                borrowed_moon:kettle 1.92 1.36 1.00
                borrowed_moon:reverend 2.97 1.69 0.65
                borrowed_moon:seamwright 2.70 1.38 0.65
                borrowed_moon:waymark 2.06 1.15 0.65
                buried_sun:king_upstairs 2.83 1.44 1.00
                buried_sun:molten_behemoth 0.66 1.75 1.50 0.91
                buried_sun:mother_soot 1.84 1.26 1.00
                buried_sun:old_forty 3.10 1.82 0.85
                buried_sun:old_grist 2.60 3.00 0.65
                buried_sun:shut_off_man 1.65 1.72 0.85
                buried_sun:sunkeeper 1.07 1.15 1.00
                buried_sun:the_index 1.22 1.81 1.00
                buried_sun:the_lodger 0.93 1.61 1.00
                empty_throne:arrears 2.65 1.15 1.00
                empty_throne:draft_boy 1.30 0.80 1.60
                empty_throne:draft_nurse 1.30 0.80 1.60
                empty_throne:draft_rain 1.30 0.80 1.60
                empty_throne:draft_smith 1.30 0.80 1.60
                empty_throne:draft_walker 1.30 0.80 1.60
                empty_throne:draft_youth 1.30 0.80 1.60
                empty_throne:eleventh 1.85 2.33 0.65
                empty_throne:first_draft 0.99 1.35 2.00
                empty_throne:lisle 1.76 1.98 0.65
                empty_throne:ruler_abel 0.27 1.48 1.50 0.93
                empty_throne:ruler_dinah 0.46 1.40 1.20 0.93
                empty_throne:ruler_edmund 0.72 1.14 2.20
                empty_throne:ruler_hanne 0.56 1.10 2.20
                empty_throne:ruler_ruth 0.98 1.00 1.20
                empty_throne:ruler_walter 1.02 1.00 1.20
                empty_throne:sedan 2.70 1.81 0.65
                empty_throne:understudy 2.26 2.01 0.65
                false_heaven:bellkeeper 0.99 1.52 1.25 0.98
                false_heaven:clapper 1.09 1.35 1.00 0.77
                false_heaven:hand_of_renewal 1.38 1.32 1.00
                false_heaven:host 2.59 1.50 1.00
                false_heaven:iron_frame 0.82 1.42 1.00
                false_heaven:peacock 2.43 1.54 0.65
                false_heaven:seamstress 1.22 1.85 0.85
                false_heaven:strake 1.52 1.60 1.00
                firstmark:bandit_chief 0.90 2.26 1.00
                firstmark:blank_acre 0.76 1.87 1.00
                firstmark:late_coach 1.45 1.74 1.00
                firstmark:lost_mile 1.80 1.55 1.00
                firstmark:mother_rut 0.93 1.46 1.00
                firstmark:the_correction 1.10 1.28 1.00
                firstmark:the_fair_copy 0.79 1.38 1.00
                firstmark:the_landlord 0.99 1.96 1.00
                firstmark:toll_short 0.87 1.15 1.00
                firstmark:toll_tall 0.62 2.32 1.00
                firstmark:turnpike 0.67 1.90 1.50
                last_migration:cartbreaker 0.99 1.45 1.00
                last_migration:drover 1.42 1.45 1.00
                last_migration:follower 1.04 1.05 1.00
                last_migration:left_luggage 0.77 1.55 1.00
                last_migration:loose_nell 1.35 2.02 0.85
                last_migration:number_six 0.92 1.00 1.00 0.88
                last_migration:second_lamp 1.86 1.98 0.85
                last_migration:turnpike 2.26 2.21 1.00
                museum:attendant 2.08 1.53 1.00
                museum:crate_ninety 0.69 0.96 1.25
                museum:exhibit_88 1.55 2.05 1.00
                museum:full_moon 0.56 1.00 1.50
                museum:light_man 1.79 1.83 1.00
                museum:long_afternoon 0.44 1.00 1.50
                museum:quarter_to 0.73 1.28 1.00
                museum:sunkeeper_devoured 0.68 1.33 1.25
                seventh_expedition:any_other_business 1.25 1.85 1.00
                seventh_expedition:argument 0.73 1.18 1.25 0.93
                seventh_expedition:dummy 0.49 1.64 1.00 0.90
                seventh_expedition:eighth_fault 1.29 0.89 1.25
                seventh_expedition:footnote 1.54 1.40 0.85
                seventh_expedition:ilse 1.22 1.10 1.00
                seventh_expedition:old_lesson 1.29 1.44 1.00
                seventh_expedition:regulator 0.66 1.28 1.25
                seventh_expedition:sixth_hill 1.68 1.65 1.00
                seventh_expedition:standing_order 1.45 1.39 1.00
                sleeping_kingdom:commodores_pike 1.60 1.13 1.00
                sleeping_kingdom:head_of_table 1.58 1.55 1.00
                sleeping_kingdom:knocker_up 0.83 1.68 1.00 0.96
                sleeping_kingdom:long_queue 0.66 1.35 1.00
                sleeping_kingdom:osbert 0.67 1.10 1.00 0.98
                sleeping_kingdom:under_bed_nine 0.99 1.60 1.00
                sleeping_kingdom:waltzing_smith 0.99 1.40 1.00
                workshop:do_not_wind 0.82 1.76 1.00
                workshop:nearly 2.55 1.58 0.80
                workshop:overdone 0.72 1.33 1.00
                workshop:wet_paint 0.35 0.72 1.25
                workshop:wrong_way_up 1.05 1.88 1.00
                """.lines().toList()) {
            String[] a = line.trim().split(" ");
            if (a.length < 3) continue;
            DAMAGE.put(a[0], Float.parseFloat(a[1]));
            HEALTH.put(a[0], Float.parseFloat(a[2]));
            if (a.length > 3) CALM.put(a[0], Float.parseFloat(a[3]));
            if (a.length > 4) CRUEL.put(a[0], Float.parseFloat(a[4]));
        }
    }

    private Tuning() {}

    static float damage(String boss) {
        return DAMAGE.getOrDefault(boss, 1f);
    }

    /** Above 1 it pauses longer and announces its attacks earlier, below 1 it hurries. */
    static float calm(String boss) {
        return CALM.getOrDefault(boss, 1f);
    }

    /** A fifth number in its line: share of its damage on Cruel only, for those that stand out there but not on Fair. */
    static float damage(String boss, Difficulty hard) {
        return damage(boss) * (hard == Difficulty.CRUEL ? CRUEL.getOrDefault(boss, 1f) : 1);
    }

    static float health(String boss) {
        return HEALTH.getOrDefault(boss, 1f);
    }
}
