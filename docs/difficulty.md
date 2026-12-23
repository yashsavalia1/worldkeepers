# How hard it is, measured

A scripted person really plays every boss and miniboss: real steps, a sword and armour of the act, seven worn things nobody polished, three meals. They understand a warning after 0.45 s, step out of 65% of what they understood and land 65% of their blows. No learning, no techniques, no friends, no Root Ring, and no panic either: a human looks away and gets lost, this one never does.

**All rows under "Played" were measured with that gear, and nobody owns it when they meet the first boss of an act.** What one owns then is under "With the gear one really has".

Aim, average player: Fair 65 to 75% at bosses and 80 to 90% at minibosses, Cruel 30 to 45%. A boss takes 2:30 to 4:00, a miniboss 1:00 to 1:45. No blow on Fair takes more than 45% of full health, and every blow is announced.

Three places hold the numbers. `core/Balance.java`: health and damage of bosses and minibosses by act, because a player deals more than plain blows, and more so in every act. `mob/Tuning.java`: damage, health and calm (longer pauses and warnings) of single ones. `mob/Difficulty.java`: Gentle, Fair, Cruel, Merciless. On Cruel a boss keeps 74% and a miniboss 90% of that damage: health, shorter pauses and double attacks alone already cost a quarter more over a long fight. The night shift, hunts, raids and the First Draft bring their own strength and do not take the factors by act.

Play one: `WK_HUMAN=1 WK_BOSS=museum,workshop:nearly WK_PLAY=AVERAGE:FAIR:3 python3 check test Boss`.

What decides a fight is all damage taken until the end, in bars of full health: about 2.6 is the edge at bosses, 2.35 at minibosses (three meals and a full stomach). Below it nearly everybody wins, above it nearly nobody. So tune by that sum (bars lost a minute times length), it says after two fights what the win rate says after ten. Aim 2.3 and 1.8 on Fair.

## With the gear one really has

The first boss of an act is met with less than the act's gear, because its metal and boss material come from there. Counted along the main quests, not guessed. Measured on 23 December 2026, 10 fights each, average player on Fair: with the last act's weapon and armour the first bosses of Acts I to III, Lisle and the First Draft were all lost, 0 of 10, while the same fights with the act's gear stood at 6 to 10 of 10 (only the Dummy at 0).

Two things put that right, and neither makes a fight shorter (only the Sunkeeper got a little less health in his own line):

- **The weapon.** The last main quest before the first boss hands out what one weapon of the act costs (2 boss material, 1 puzzle material, 8 metal) and says that the forge in the Workshop makes it. `ForgeTests.aWeaponBeforeTheFirstBoss` counts it in all eight worlds.
- **The armour.** Nobody can forge a set before the second boss. Until somebody present has beaten two bosses of the act (or a later one), every boss and miniboss of acts I to IV hits as for the armour of the act before: damage times threat(act - 1) / threat(act). Health stays. Fixed when the fight begins, the best record of those present counts. `WkMob.measure`, `ForgeTests.bossesWaitForTheArmourOfTheirAct`. The Prologue is left out, the Lost Mile is tuned to the newcomer's kit.

Played with the act's weapon, the last act's armour and 3 (Act I) or 5 worn things. Old: last act's weapon and armour, before the rule. Act's gear: weapon, armour and seven worn things. A number is wins of fights, length is the middle one of a whole fight. Other gear stands in brackets as weapon:armour:worn things.

| Act | Who | Old | Act's gear | Now, Fair | Now, Cruel | Length on Fair | Damage in `Tuning.java` |
| ---: | --- | ---: | ---: | ---: | ---: | ---: | --- |
| 0 | workshop:nearly, with the newcomer's kit | | | 15 of 15 | 13 of 20 | 5:42 | 3.18 to 2.55 |
| 1 | buried_sun:molten_behemoth | 0 of 10 | 10 of 10 | 34 of 55 | 28 of 60 | 2:59 | 0.64 to 0.66 |
| 1 | last_migration:number_six | 0 of 10 | 6 of 10 | 38 of 50 | 30 of 60 | 2:46 | 0.92 as before |
| 1 | sleeping_kingdom:knocker_up | 0 of 10 | 6 of 10 | 25 of 40 | 23 of 60 | 4:07 | 1.04 to 0.83 |
| 1 | buried_sun:sunkeeper, second boss | | | 28 of 40 | 12 of 20 | 2:26 | 1.19 to 1.07, health 1.30 to 1.15 |
| 1 | last_migration:follower, second boss | | | 40 of 55 | 24 of 40 | 2:50 | 1.09 to 1.04 |
| 1 | sleeping_kingdom:long_queue, second boss | | | 45 of 55 | 14 of 40 | 3:40 | 0.88 to 0.66 |
| 1 | sleeping_kingdom:osbert, third boss (2:2:5) | | | 38 of 55 | 18 of 40 | 3:40 | 0.74 to 0.67 |
| 2 | bone_orchard:sexton | 0 of 10 | 10 of 10 | 36 of 50 | 16 of 40 | 3:28 | 1.11 to 1.20 |
| 2 | borrowed_moon:borrower | 0 of 10 | 9 of 10 | 41 of 50 | 12 of 20 | 3:34 | 1.26 to 1.06 |
| 2 | seventh_expedition:dummy | 0 of 10 | 0 of 10 | 49 of 75 | 31 of 60 | 4:42 | 0.78 to 0.49 |
| 2 | bone_orchard:bellwether, second boss | | | 44 of 60 | 20 of 40 | 3:14 | 1.15 to 1.03 |
| 2 | borrowed_moon:hale, second boss | | | 31 of 40 | 19 of 40 | 3:43 | 3.02 to 2.50 |
| 2 | seventh_expedition:argument, second boss | | | 32 of 55 | 27 of 60 | 3:30 | 0.90 to 0.73 |
| 2 | bone_orchard:anniversary, third boss (3:3:5) | | | 26 of 40 | 20 of 40 | 4:06 | 1.24 to 1.12 |
| 2 | seventh_expedition:ilse, third boss (3:3:5) | | | 9 of 10 | 17 of 20 | 2:37 | as before |
| 2 | seventh_expedition:regulator, last boss (3:3:5) | | | 22 of 30 | 11 of 20 | 4:43 | 0.75 to 0.66 |
| 3 | false_heaven:bellkeeper | 0 of 10 | 10 of 10 | 28 of 40 | 15 of 40 | 2:48 | 0.80 to 0.99 |
| 3 | false_heaven:hand_of_renewal, second boss | | | 10 of 10 | 18 of 20 | 3:11 | as before |
| 3 | false_heaven:iron_frame, third boss (4:4:5) | | | 9 of 10 | 19 of 20 | 2:55 | as before |
| 3 | false_heaven:clapper (miniboss) | | | 8 of 10 | 19 of 40 | 1:05 | as before |
| 4 | empty_throne:ruler_hanne and partner | | | 7 of 10 | 9 of 20 | 2:47 | as before |
| 4 | empty_throne:ruler_ruth and partner | | | 9 of 10 | 11 of 20 | 2:48 | as before |
| 4 | empty_throne:ruler_abel and partner | | | 7 of 10 | 16 of 40 | 3:34 | 0.31 to 0.27, Dinah 0.52 to 0.46 |
| 4 | empty_throne:lisle (miniboss) | 0 of 10 | 10 of 10 | 10 of 10 | 13 of 20 | 1:21 | as before |
| 4 | empty_throne:first_draft, last boss (5:5:5) | 0 of 10 | 6 of 10 | 14 of 20 | 10 of 20 | 4:08 | as before |

Cruel: a boss deals 1.25 times its damage and keeps 74% of that, before it was 78% (`Difficulty.boss`). The bosses above except the rulers and the two minibosses, and with the Lost Mile and Fathom, went from 30% to about 45% by that, on average. Those that stood out below that have a fifth number in their line of `Tuning.java`: a share of their damage on Cruel only, .77 to .98, so Fair stays as it is. The Iron Frame, the Hand of Renewal and Ilse are still nearly free on Cruel.

Ten fights leave a wide spread, about 25 points either way: the Sexton won 10 of 10 and then 26 of 40 with the same values. Use 40 before a line is called good. The edge is steep: the Bellkeeper fell from 28 of 40 at 0.99 to 3 of 20 at 1.10. Fathom, on no main quest, stands at 7 of 10 with 3:3:5. The King Upstairs, on no main quest either, was lost with 5 worn things (0 of 40): two thirds of all damage was the draught, which hits three times a gust and can only be waited out behind something solid. Now its first second only pushes, two hits are left: 38 of 80. The scripted player stands in the open, in his hall there are pillars and frozen courtiers to stand behind. Not measured with this gear: the other minibosses, Gentle and Merciless.

The game's own armour counts by its points against our creatures (`Armour.stopped`): a set of iron takes off 17% like a Basic medium set, diamond 25%, netherite 26%. Before that iron was better than our Basic and Enhanced sets. Against everything else it protects as ever.

Side minibosses of the Prologue with the newcomer's kit (`WK_KIT=newcomer`: her weapon, set and food), average player on Fair, 23 December 2026. Before: Overdone, Wrong Way Up, Quarter To, the Fair Copy and Exhibit 88 0 of 20, Landlord and Toll Tall 1, Mother Rut and the Late Coach 2, the Correction and Wet Paint 4, Do Not Wind 6. Less damage, health as it was, now: Landlord 27 of 40, Fair Copy 14 of 20, the Correction 25 of 40, Wet Paint 12 of 20, Wrong Way Up 18 of 40, Quarter To 29 of 40, Do Not Wind 25 of 40, Exhibit 88 26 of 40, Mother Rut 19 of 40, Late Coach 26 of 40, Toll Tall and Short 11 of 20, Overdone 1.00: 10 of 20, but 13 of 40 at .85 and .90, so in truth about 40%. Not changed: Crate Ninety 16 of 20, Blank Acre 14, Bandit Chief 18, Light Man 10. On Gentle a poor player wins all twelve, 20 of 20. The Lost Mile with the same food: 14 of 20 in Marta's set, 13 of 20 in iron. The Overdone was measured once more after that and stands at 0.72 of its written damage, 27 of 40 won.

Try it: `WK_KIT=act WK_GEAR=<weapon tier>:<armour tier, iron, diamond or none>:<worn things>` in front of the line above, `WK_KIT=newcomer` for the kit of the first hour, `WK_WON=<n>` for another record, `WK_TUNE="<boss> <damage> <health> <calm> <share on Cruel>"` for other values without a build, several with commas.

## Played, with the gear of the act

178 fights on exactly these numbers. Length is the middle one, for a lost fight the time it would have taken. With one or two fights a single row says little; the averages count.

| | Fair | Length | Cruel | Length |
| --- | ---: | ---: | ---: | ---: |
| all bosses | 25 of 32 (78%) | 3:19 | 13 of 32 (41%) | 3:46 |
| all minibosses | 45 of 57 (79%) | 1:20 | 25 of 57 (44%) | 1:30 |

Gentle and Merciless were played after that, one fight each, with the bosses of the night shift (38 bosses, 59 minibosses). No fight got stuck.

- **Merciless:** a good player (understands after 0.3 s, steps out of 85%, lands 80%, two meals) won 10 of 38 bosses (26%, middle length 3:23) and 17 of 59 minibosses (29%, 1:23). The average player won 4 of 38 bosses (11%, 4:12) and did not play the minibosses on these numbers. Biggest blow: 32% at bosses, 39% at minibosses.
- A boss keeps 55% and a miniboss 65% of its damage on Merciless. With all of it the good player won 1 of 38 bosses, the average player 1 of 38 bosses and 2 of 59 minibosses.
- **Gentle:** the average player won 37 of 38 bosses (2:29, biggest blow 20%), all but the First Draft, and 29 of 29 minibosses (0:58). The other 30 minibosses were not played on Gentle.

| Act | Who | Fair | Length | Biggest blow | Cruel | Length | Hurts most |
| ---: | --- | ---: | ---: | ---: | ---: | ---: | --- |
| 0 | **firstmark:lost_mile** | 1 of 1 | 3:28 | 10% | 0 of 1 | 4:06 | slam "JUMP!" |
| 0 | **firstmark:turnpike** | 0 of 1 | 3:22 | 7% | 0 of 1 | 3:13 | helpers |
| 0 | **museum:attendant** | 1 of 1 | 3:13 | 9% | 1 of 1 | 3:26 | melee "PLEASE" |
| 0 | **museum:full_moon** | 1 of 1 | 3:42 | 9% | 0 of 1 | 3:48 | slam "STAMP" |
| 0 | **museum:long_afternoon** | 1 of 1 | 3:49 | 8% | 0 of 1 | 4:23 | melee |
| 0 | **museum:sunkeeper_devoured** | 0 of 1 | 3:51 | 14% | 0 of 1 | 4:09 | shoot "COLLAR" |
| 0 | **workshop:nearly** | 1 of 1 | 3:19 | 11% | 0 of 1 | 4:01 | slam "ANVIL!" |
| 0 | firstmark:bandit_chief | 1 of 1 | 1:36 | 9% | 0 of 1 | 1:54 | leap "BELLY FLOP!" |
| 0 | firstmark:blank_acre | 1 of 1 | 1:31 | 7% | 1 of 1 | 1:36 | slam "LEVEL!" |
| 0 | firstmark:late_coach | 1 of 1 | 1:11 | 18% | 0 of 1 | 1:29 | rain "LUGGAGE!" |
| 0 | firstmark:mother_rut | 1 of 1 | 1:16 | 11% | 0 of 1 | 1:32 | slam "STAMP!" |
| 0 | firstmark:the_correction | 1 of 1 | 0:55 | 13% | 1 of 1 | 1:02 | slam "WRONG!" |
| 0 | firstmark:the_fair_copy | 1 of 1 | 1:45 | 11% | 0 of 1 | 1:36 | charge "MOVING HOUSE!" |
| 0 | firstmark:the_landlord | 0 of 1 | 1:35 | 12% | 1 of 1 | 1:14 | slam "UPSTAIRS NEIGHBOUR!" |
| 0 | firstmark:toll_tall | 1 of 1 | 1:25 | 10% | 0 of 1 | 1:33 | slam "EXACT CHANGE!" |
| 0 | museum:crate_ninety | 1 of 1 | 2:02 | 7% | 1 of 1 | 2:10 | helpers |
| 0 | museum:exhibit_88 | 1 of 1 | 1:24 | 20% | 1 of 1 | 1:30 | slam "HAMMER" |
| 0 | museum:light_man | 1 of 1 | 0:56 | 20% | 1 of 1 | 1:14 | shoot |
| 0 | museum:quarter_to | 1 of 1 | 1:14 | 9% | 0 of 1 | 1:21 | slam "QUARTER TO" |
| 0 | workshop:do_not_wind | 1 of 1 | 1:31 | 9% | 1 of 1 | 1:34 | slam "TOCK!" |
| 0 | workshop:overdone | 1 of 1 | 0:58 | 20% | 0 of 1 | 1:00 | slam "LID!" |
| 0 | workshop:wet_paint | 0 of 1 | 6:15 | 5% | 1 of 1 | 0:54 | zone "RED!" |
| 0 | workshop:wrong_way_up | 1 of 1 | 1:31 | 13% | 1 of 1 | 1:24 | leap "LOOK DOWN!" |
| 1 | **buried_sun:king_upstairs** | 0 of 1 | 2:57 | 22% | 0 of 1 | 2:59 | custom:draught "WHEEEEE" |
| 1 | **buried_sun:molten_behemoth** | 1 of 1 | 2:36 | 11% | 0 of 1 | 3:33 | slam "JUMP!" |
| 1 | **buried_sun:sunkeeper** | 1 of 1 | 2:57 | 16% | 0 of 1 | 2:55 | custom:rings "WARM FLOOR" |
| 1 | **last_migration:follower** | 1 of 1 | 2:57 | 14% | 1 of 1 | 3:00 | lines "STRIKE OUT" |
| 1 | **last_migration:number_six** | 0 of 1 | 3:11 | 10% | 1 of 1 | 2:59 | slam "SIX STEPS" |
| 1 | **sleeping_kingdom:knocker_up** | 1 of 1 | 3:59 | 11% | 0 of 1 | 4:57 | custom:rings "EVERYBODY UP" |
| 1 | **sleeping_kingdom:long_queue** | 1 of 1 | 3:42 | 10% | 1 of 1 | 3:34 | custom:shuffle "STAMP STAMP" |
| 1 | **sleeping_kingdom:osbert** | 1 of 1 | 3:06 | 8% | 1 of 1 | 4:01 | melee "SCRAPE" |
| 1 | buried_sun:mother_soot | 0 of 1 | 1:10 | 22% | 0 of 1 | 1:01 | melee "SWEEP" |
| 1 | buried_sun:old_forty | 1 of 1 | 1:06 | 30% | 1 of 1 | 1:19 | shoot "PTOOEY" |
| 1 | buried_sun:old_grist | 1 of 1 | 1:03 | 28% | 1 of 1 | 1:03 | melee "GRIND" |
| 1 | buried_sun:shut_off_man | 0 of 1 | 1:08 | 19% | 0 of 1 | 1:11 | melee "SHUT" |
| 1 | buried_sun:the_index | 1 of 1 | 1:05 | 14% | 1 of 1 | 1:11 | slam "THUD" |
| 1 | buried_sun:the_lodger | 1 of 1 | 1:13 | 13% | 0 of 1 | 1:14 | leap "BOING" |
| 1 | last_migration:cartbreaker | 1 of 1 | 1:14 | 12% | 0 of 1 | 1:35 | slam "DUM DUM DUM" |
| 1 | last_migration:drover | 1 of 1 | 1:11 | 17% | 0 of 1 | 1:44 | charge "MOVE ALONG" |
| 1 | last_migration:left_luggage | 1 of 1 | 2:04 | 8% | 0 of 1 | 3:22 | slam "WHUMP" |
| 1 | last_migration:loose_nell | 0 of 1 | 1:39 | 14% | 0 of 1 | 1:46 | lines "CUT HERE" |
| 1 | last_migration:second_lamp | 0 of 1 | 1:10 | 22% | 0 of 1 | 1:30 | melee "GULP" |
| 1 | last_migration:turnpike | 0 of 1 | 1:27 | 24% | 0 of 1 | 1:27 | slam "PAY" |
| 1 | sleeping_kingdom:commodores_pike | 1 of 1 | 1:28 | 17% | 0 of 1 | 1:36 | charge "GLOOP" |
| 1 | sleeping_kingdom:head_of_table | 0 of 1 | 1:45 | 19% | 1 of 1 | 1:48 | slam "GRACE!" |
| 1 | sleeping_kingdom:under_bed_nine | 1 of 1 | 1:37 | 11% | 1 of 1 | 1:40 | lines "SHFFF" |
| 1 | sleeping_kingdom:waltzing_smith | 1 of 1 | 1:41 | 11% | 0 of 1 | 1:43 | slam "THREE" |
| 2 | **bone_orchard:anniversary** | 0 of 1 | 4:08 | 10% | 0 of 1 | 4:11 | slam "WEIGHT" |
| 2 | **bone_orchard:bellwether** | 1 of 1 | 3:00 | 11% | 0 of 1 | 3:35 | slam "BOTH HANDS" |
| 2 | **bone_orchard:sexton** | 1 of 1 | 3:33 | 10% | 1 of 1 | 3:46 | cone "HISS" |
| 2 | **borrowed_moon:borrower** | 1 of 1 | 3:35 | 13% | 0 of 1 | 3:51 | lines "CUTTING" |
| 2 | **borrowed_moon:fathom** | 1 of 1 | 3:12 | 10% | 1 of 1 | 3:55 | slam "TAIL" |
| 2 | **borrowed_moon:hale** | 1 of 1 | 3:39 | 23% | 0 of 1 | 4:04 | shoot "PAPERWEIGHT" |
| 2 | **seventh_expedition:argument** | 0 of 1 | 3:29 | 9% | 0 of 1 | 3:50 | beam "DING DING" |
| 2 | **seventh_expedition:dummy** | 0 of 1 | 4:36 | 8% | 0 of 1 | 4:53 | shoot "BOW" |
| 2 | **seventh_expedition:ilse** | 1 of 1 | 2:23 | 9% | 1 of 1 | 3:24 | helpers |
| 2 | **seventh_expedition:regulator** | 1 of 1 | 4:01 | 7% | 0 of 1 | 4:56 | custom:swing "WHINE" |
| 2 | bone_orchard:little_finger | 1 of 1 | 1:15 | 14% | 0 of 1 | 1:24 | leap "TIMBER" |
| 2 | bone_orchard:old_sow | 1 of 1 | 1:23 | 10% | 0 of 1 | 1:21 | slam "STAMP" |
| 2 | bone_orchard:toothache | 1 of 1 | 1:18 | 19% | 1 of 1 | 1:15 | shoot "PTUI" |
| 2 | bone_orchard:unnamed | 1 of 1 | 1:45 | 9% | 0 of 1 | 2:53 | slam "NOBODY" |
| 2 | borrowed_moon:bailiff | 1 of 1 | 1:35 | 9% | 1 of 1 | 1:24 | slam "FINAL NOTICE" |
| 2 | borrowed_moon:kettle | 1 of 1 | 1:10 | 13% | 0 of 1 | 1:10 | slam "CLANG" |
| 2 | borrowed_moon:reverend | 1 of 1 | 1:30 | 12% | 0 of 1 | 1:39 | slam "STAMP" |
| 2 | borrowed_moon:seamwright | 1 of 1 | 1:18 | 18% | 0 of 1 | 1:25 | custom:staple "KA-CHUNK" |
| 2 | borrowed_moon:waymark | 1 of 1 | 1:38 | 10% | 1 of 1 | 2:01 | slam "THUD" |
| 2 | seventh_expedition:any_other_business | 1 of 1 | 1:41 | 9% | 1 of 1 | 1:49 | slam "ORDER!" |
| 2 | seventh_expedition:eighth_fault | 1 of 1 | 1:26 | 11% | 0 of 1 | 2:00 | slam "EIGHT" |
| 2 | seventh_expedition:footnote | 0 of 1 | 2:01 | 11% | 1 of 1 | 1:30 | zone "CF." |
| 2 | seventh_expedition:old_lesson | 1 of 1 | 1:20 | 10% | 1 of 1 | 1:40 | leap "I KNOW" |
| 2 | seventh_expedition:sixth_hill | 1 of 1 | 1:11 | 16% | 1 of 1 | 1:03 | charge "DOWNHILL" |
| 2 | seventh_expedition:standing_order | 1 of 1 | 1:21 | 11% | 1 of 1 | 1:32 | slam "TWO" |
| 3 | **false_heaven:bellkeeper** | 1 of 1 | 2:41 | 8% | 1 of 1 | 2:55 | custom:pluck "CATCH!" |
| 3 | **false_heaven:hand_of_renewal** | 1 of 1 | 3:01 | 17% | 1 of 1 | 2:57 | slam "PAT PAT" |
| 3 | **false_heaven:iron_frame** | 1 of 1 | 2:59 | 8% | 1 of 1 | 2:56 | melee "CLANGLANGLANG" |
| 3 | false_heaven:clapper | 1 of 1 | 0:51 | 9% | 0 of 1 | 1:25 | custom:swing "CREEEAK" |
| 3 | false_heaven:host | 1 of 1 | 0:58 | 22% | 0 of 1 | 1:26 | charge "SECONDS!" |
| 3 | false_heaven:peacock | 0 of 1 | 1:17 | 24% | 0 of 1 | 1:12 | shoot "ADMIRE! ME!" |
| 3 | false_heaven:seamstress | 1 of 1 | 1:03 | 11% | 1 of 1 | 1:21 | melee "SNIP!" |
| 3 | false_heaven:strake | 1 of 1 | 1:10 | 10% | 0 of 1 | 1:37 | shoot "COPIES!" |
| 4 | **empty_throne:first_draft** | 1 of 1 | 4:13 | 19% | 1 of 1 | 3:48 | helpers |
| 4 | **empty_throne:ruler_abel** | 1 of 1 | 3:18 | 7% | 0 of 1 | 3:38 | slam "IT BREAKS!" |
| 4 | **empty_throne:ruler_hanne** | 1 of 1 | 2:42 | 11% | 0 of 1 | 3:10 | slam "MIND THE STEP!" |
| 4 | **empty_throne:ruler_ruth** | 1 of 1 | 2:55 | 7% | 1 of 1 | 3:10 | slam "(a whisper)" |
| 4 | empty_throne:arrears | 1 of 1 | 0:54 | 10% | 0 of 1 | 39:20 | charge "URGENT!" |
| 4 | empty_throne:eleventh | 0 of 1 | 1:45 | 11% | 0 of 1 | 1:34 | leap "ONCE MORE!" |
| 4 | empty_throne:lisle | 1 of 1 | 1:13 | 11% | 1 of 1 | 1:17 | slam "LUNCH!" |
| 4 | empty_throne:sedan | 0 of 1 | 1:20 | 10% | 0 of 1 | 1:38 | slam "SET DOWN!" |
| 4 | empty_throne:understudy | 1 of 1 | 1:12 | 8% | 1 of 1 | 1:26 | slam "ALL SIX!" |

## Calculated, only for the order

These win rates are not what a player sees. They come from the attacks that hit somebody who stands still, before the factors by act, and real play was much easier than they say. They show which fight is harder than which, and what Gentle and Merciless change.

Win rate in percent for poor / average / good. Length, health left and the attack that hurts most: average player on Fair.

### firstmark, act 0

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **The Lost Mile** | 90 / 100 / 100 | 5 / 64 / 97 | 1 / 33 / 88 | 0 / 3 / 47 | 3:10 | 52% | slam "JUMP!" 34% |
| **The Turnpike** | 85 / 100 / 100 | 1 / 58 / 96 | 0 / 21 / 84 | 0 / 2 / 40 | 3:16 | 48% | helpers 34% |
| Mother Rut | 93 / 100 / 100 | 13 / 75 / 98 | 4 / 45 / 88 | 0 / 7 / 55 | 1:11 | 59% | charge "PLOUGH!" 70% |
| Amos Toll | 97 / 100 / 100 | 3 / 81 / 98 | 0 / 46 / 92 | 0 / 6 / 56 | 1:09 | 57% | slam "EXACT CHANGE!" 44% |
| The Late Coach | 95 / 100 / 100 | 21 / 80 / 98 | 4 / 44 / 92 | 0 / 4 / 51 | 1:07 | 67% | rain "LUGGAGE!" 40% |
| The Blank Acre | 97 / 100 / 100 | 16 / 84 / 99 | 3 / 47 / 93 | 0 / 7 / 58 | 1:43 | 57% | rain "FALLOW!" 33% |
| The Correction | 95 / 100 / 100 | 23 / 82 / 99 | 6 / 58 / 92 | 0 / 12 / 60 | 1:15 | 59% | slam "WRONG!" 73% |
| The Fair Copy | 93 / 100 / 100 | 18 / 76 / 98 | 3 / 46 / 86 | 0 / 8 / 59 | 1:15 | 60% | rain "ROOF!" 63% |
| Big Hal | 92 / 100 / 100 | 17 / 81 / 98 | 0 / 51 / 91 | 0 / 9 / 59 | 1:37 | 56% | melee "MINE!" 49% |
| The Landlord | 98 / 100 / 100 | 17 / 85 / 99 | 2 / 57 / 94 | 0 / 4 / 65 | 1:17 | 59% | slam "UPSTAIRS NEIGHBOUR!" 43% |

### museum, act 0

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **The Attendant** | 83 / 100 / 100 | 4 / 56 / 94 | 0 / 20 / 80 | 0 / 2 / 34 | 3:17 | 49% | slam "OUT" 39% |
| **The Sunkeeper, Devoured** | 75 / 99 / 100 | 6 / 58 / 93 | 1 / 26 / 79 | 0 / 4 / 42 | 3:24 | 53% | melee 35% |
| **The Long Afternoon** | 84 / 100 / 100 | 2 / 55 / 96 | 0 / 23 / 83 | 0 / 2 / 42 | 4:06 | 51% | push "HUSH" 19% |
| **Full Moon** | 88 / 100 / 100 | 6 / 65 / 97 | 1 / 30 / 85 | 0 / 4 / 45 | 3:38 | 51% | slam "STAMP" 36% |
| The Light Man | 91 / 100 / 100 | 25 / 78 / 97 | 3 / 52 / 89 | 0 / 15 / 60 | 1:17 | 63% | beam "ALL ROUND" 30% |
| Quarter To | 98 / 100 / 100 | 16 / 80 / 98 | 4 / 47 / 92 | 0 / 9 / 57 | 1:18 | 59% | slam "QUARTER TO" 43% |
| Exhibit 88 | 97 / 100 / 100 | 44 / 85 / 98 | 32 / 64 / 90 | 12 / 31 / 68 | 1:25 | 77% | slam "HAMMER" 100% |
| Crate Ninety | 95 / 100 / 100 | 6 / 80 / 99 | 0 / 50 / 91 | 0 / 1 / 58 | 1:26 | 55% | helpers 49% |

### workshop, act 0

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **NEARLY** | 86 / 100 / 100 | 1 / 60 / 97 | 0 / 23 / 85 | 0 / 2 / 42 | 3:57 | 48% | helpers 26% |
| OVERDONE | 96 / 100 / 100 | 26 / 76 / 97 | 8 / 47 / 85 | 0 / 12 / 60 | 1:11 | 69% | slam "LID!" 83% |
| WRONG WAY UP | 96 / 100 / 100 | 14 / 81 / 98 | 2 / 51 / 94 | 0 / 10 / 59 | 1:14 | 59% | leap "LOOK DOWN!" 32% |
| DO NOT WIND | 97 / 100 / 100 | 15 / 82 / 99 | 2 / 50 / 92 | 0 / 9 / 64 | 1:14 | 60% | slam "TOCK!" 49% |
| WET PAINT | 94 / 100 / 100 | 40 / 81 / 98 | 17 / 59 / 89 | 1 / 19 / 60 | 1:21 | 66% | zone "RED!" 68% |

### buried_sun, act 1

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **The Molten Behemoth** | 85 / 100 / 100 | 4 / 59 / 97 | 0 / 24 / 82 | 0 / 2 / 43 | 3:51 | 50% | slam "JUMP!" 71% |
| **The King Upstairs** | 88 / 100 / 100 | 10 / 66 / 94 | 2 / 35 / 84 | 0 / 5 / 49 | 3:25 | 55% | custom:draught "WHEEEEE" 100% |
| **The Sunkeeper** | 86 / 100 / 100 | 4 / 64 / 96 | 0 / 30 / 84 | 0 / 4 / 47 | 3:22 | 55% | custom:rings "WARM FLOOR" 28% |
| Old Grist | 96 / 100 / 100 | 57 / 86 / 98 | 39 / 71 / 93 | 5 / 30 / 68 | 1:38 | 74% | rain "MIND YOUR HEADS" 82% |
| The Index | 98 / 100 / 100 | 18 / 81 / 100 | 1 / 51 / 93 | 0 / 7 / 59 | 1:13 | 57% | slam "THUD" 40% |
| The Shut-off Man | 97 / 100 / 100 | 1 / 81 / 99 | 0 / 51 / 92 | 0 / 6 / 54 | 1:22 | 58% | melee "SHUT" 66% |
| Mother Soot | 97 / 100 / 100 | 16 / 83 / 98 | 2 / 54 / 93 | 0 / 8 / 54 | 1:07 | 60% | melee "SWEEP" 42% |
| The Lodger | 96 / 100 / 100 | 8 / 78 / 99 | 0 / 44 / 92 | 0 / 6 / 58 | 1:16 | 57% | leap "BOING" 44% |
| Old Forty | 95 / 100 / 100 | 24 / 73 / 94 | 8 / 49 / 86 | 0 / 7 / 55 | 1:14 | 69% | beam "HOT WATER" 75% |

### last_migration, act 1

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **Number Six** | 90 / 100 / 100 | 2 / 66 / 97 | 0 / 31 / 88 | 0 / 1 / 49 | 3:42 | 51% | slam "SIX STEPS" 47% |
| **The Follower** | 81 / 100 / 100 | 2 / 60 / 94 | 0 / 24 / 81 | 0 / 2 / 44 | 3:31 | 49% | slam "NO SUCH PLACE" 21% |
| Two Posts and a Bar | 90 / 100 / 100 | 15 / 70 / 96 | 3 / 36 / 83 | 0 / 5 / 47 | 1:25 | 58% | slam "PAY" 100% |
| The Drover | 90 / 100 / 100 | 5 / 74 / 98 | 1 / 42 / 88 | 0 / 3 / 52 | 1:27 | 56% | cone "CRACK" 38% |
| Cartbreaker | 96 / 100 / 100 | 9 / 77 / 98 | 1 / 41 / 92 | 0 / 4 / 53 | 1:22 | 54% | slam "DUM DUM DUM" 43% |
| The Second Lamp | 93 / 100 / 100 | 24 / 80 / 98 | 4 / 50 / 89 | 0 / 8 / 56 | 1:13 | 61% | leap "SPLASH" 45% |
| Left Luggage | 88 / 100 / 100 | 17 / 72 / 96 | 3 / 49 / 88 | 0 / 7 / 58 | 1:41 | 55% | slam "WHUMP" 48% |
| Nell Loose-Ends | 96 / 100 / 100 | 8 / 84 / 100 | 1 / 53 / 93 | 0 / 1 / 61 | 1:21 | 58% | lines "CUT HERE" 48% |

### sleeping_kingdom, act 1

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **The Knocker-Up** | 79 / 100 / 100 | 1 / 54 / 93 | 0 / 23 / 78 | 0 / 2 / 37 | 3:13 | 49% | custom:tap "TAP TAP" 31% |
| **The Long Queue** | 91 / 100 / 100 | 6 / 70 / 97 | 0 / 34 / 87 | 0 / 4 / 46 | 3:23 | 51% | rain "MIND YOUR HEADS" 43% |
| **King Osbert, the Last One Up** | 90 / 100 / 100 | 4 / 66 / 98 | 0 / 28 / 86 | 0 / 2 / 44 | 3:28 | 52% | melee "SCRAPE" 46% |
| The Head of the Table | 91 / 100 / 100 | 9 / 75 / 97 | 1 / 41 / 88 | 0 / 5 / 51 | 1:17 | 53% | charge "TING TING TING" 63% |
| The Smith Who Waltzes | 92 / 100 / 100 | 3 / 71 / 98 | 0 / 36 / 89 | 0 / 6 / 53 | 1:17 | 52% | slam "THREE" 65% |
| What Is Under Bed Nine | 98 / 100 / 100 | 19 / 86 / 99 | 1 / 56 / 95 | 0 / 9 / 66 | 1:10 | 59% | lines "SHFFF" 51% |
| The Commodore's Pike | 96 / 100 / 100 | 17 / 82 / 98 | 2 / 49 / 91 | 0 / 10 / 57 | 1:15 | 54% | charge "GLOOP" 50% |

### bone_orchard, act 2

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **The Sexton** | 78 / 100 / 100 | 1 / 56 / 94 | 0 / 23 / 81 | 0 / 1 / 41 | 3:10 | 51% | custom:undermine "DIG DIG" 39% |
| **Bellwether, Still Walking** | 90 / 100 / 100 | 4 / 68 / 96 | 0 / 29 / 86 | 0 / 4 / 45 | 3:17 | 50% | helpers 23% |
| **The Anniversary** | 88 / 100 / 100 | 8 / 68 / 96 | 2 / 36 / 86 | 0 / 4 / 46 | 3:20 | 53% | slam "WEIGHT" 62% |
| Old Sow | 95 / 100 / 100 | 12 / 78 / 98 | 1 / 46 / 92 | 0 / 8 / 57 | 1:10 | 56% | slam "STAMP" 42% |
| The Toothache | 91 / 100 / 100 | 11 / 74 / 97 | 2 / 37 / 89 | 0 / 5 / 47 | 1:12 | 54% | safe "JAWS!" 29% |
| Marl's Little Finger | 92 / 100 / 100 | 10 / 76 / 97 | 1 / 42 / 88 | 0 / 4 / 48 | 1:12 | 55% | leap "TIMBER" 57% |
| The Unnamed | 96 / 100 / 100 | 17 / 79 / 98 | 3 / 45 / 91 | 0 / 9 / 61 | 1:19 | 58% | slam "NOBODY" 81% |

### borrowed_moon, act 2

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **The Borrower** | 89 / 100 / 100 | 5 / 64 / 97 | 1 / 32 / 86 | 0 / 4 / 47 | 3:12 | 52% | lines "CUTTING" 28% |
| **Old Fathom** | 89 / 100 / 100 | 9 / 68 / 97 | 1 / 34 / 86 | 0 / 5 / 48 | 3:23 | 51% | slam "TAIL" 55% |
| **The Registrar, Hale One** | 72 / 98 / 100 | 15 / 61 / 91 | 3 / 30 / 82 | 0 / 3 / 32 | 3:34 | 49% | shoot "PAPERWEIGHT" 43% |
| Reverend | 89 / 100 / 100 | 6 / 75 / 97 | 0 / 23 / 89 | 0 / 1 / 54 | 1:16 | 56% | leap "FLAP" 34% |
| The Bailiff | 92 / 100 / 100 | 8 / 74 / 98 | 0 / 41 / 90 | 0 / 5 / 54 | 1:11 | 54% | slam "FINAL NOTICE" 45% |
| Boiler Six | 96 / 100 / 100 | 16 / 80 / 98 | 2 / 52 / 90 | 0 / 8 / 52 | 1:15 | 60% | cone "HISSS" 41% |
| The Seamwright | 93 / 100 / 100 | 18 / 75 / 97 | 4 / 47 / 88 | 0 / 7 / 52 | 1:16 | 59% | custom:staple "KA-CHUNK" 67% |
| The Waymark | 95 / 100 / 100 | 6 / 83 / 98 | 0 / 56 / 92 | 0 / 14 / 59 | 1:12 | 63% | push "PAST" 43% |

### seventh_expedition, act 2

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **The Dummy** | 90 / 100 / 100 | 4 / 65 / 97 | 0 / 27 / 85 | 0 / 3 / 47 | 3:20 | 52% | leap "HOP" 21% |
| **The Argument** | 88 / 100 / 100 | 4 / 65 / 97 | 0 / 30 / 86 | 0 / 3 / 42 | 3:30 | 50% | slam "HEAVE" 42% |
| **Captain Ilse Hask** | 81 / 100 / 100 | 6 / 61 / 95 | 1 / 29 / 83 | 0 / 4 / 43 | 4:04 | 52% | helpers 38% |
| **The Regulator** | 81 / 100 / 100 | 3 / 57 / 95 | 0 / 24 / 84 | 0 / 2 / 42 | 4:03 | 52% | custom:bells "BELLS" 29% |
| The Sixth Hill | 95 / 100 / 100 | 12 / 75 / 98 | 2 / 43 / 90 | 0 / 6 / 52 | 1:17 | 56% | slam "RUMBLE" 46% |
| The Footnote | 93 / 100 / 100 | 11 / 75 / 98 | 2 / 43 / 88 | 0 / 5 / 50 | 1:24 | 54% | zone "CF." 45% |
| The Standing Order | 94 / 100 / 100 | 11 / 75 / 96 | 1 / 42 / 90 | 0 / 5 / 53 | 1:10 | 56% | slam "TWO" 62% |
| Any Other Business | 93 / 100 / 100 | 7 / 78 / 97 | 1 / 42 / 90 | 0 / 3 / 56 | 1:18 | 56% | slam "ORDER!" 42% |
| Old Lesson | 94 / 100 / 100 | 15 / 81 / 98 | 0 / 52 / 92 | 0 / 4 / 61 | 1:17 | 56% | leap "I KNOW" 39% |
| The Eighth Fault | 95 / 100 / 100 | 11 / 77 / 99 | 1 / 43 / 90 | 0 / 6 / 57 | 1:42 | 55% | slam "EIGHT" 26% |

### false_heaven, act 3

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **Thankful Rudd** | 90 / 100 / 100 | 3 / 63 / 98 | 0 / 27 / 84 | 0 / 2 / 45 | 3:16 | 49% | melee "HEAVE!" 30% |
| **The Hand of Renewal** | 80 / 100 / 100 | 8 / 58 / 94 | 2 / 33 / 80 | 0 / 5 / 46 | 3:15 | 52% | slam "PAT PAT" 44% |
| **Prudence Arkwright** | 85 / 100 / 100 | 2 / 59 / 97 | 0 / 23 / 84 | 0 / 2 / 42 | 3:24 | 47% | slam "STAMP STAMP" 27% |
| The Host | 96 / 100 / 100 | 6 / 84 / 99 | 0 / 56 / 93 | 0 / 12 / 60 | 1:09 | 57% | helpers 29% |
| Auditor-General Obedience Strake | 95 / 100 / 100 | 10 / 79 / 99 | 2 / 47 / 91 | 0 / 6 / 55 | 1:12 | 57% | slam "THUD!" 27% |
| The Loose Clapper | 98 / 100 / 100 | 15 / 86 / 99 | 2 / 54 / 94 | 0 / 8 / 60 | 1:09 | 56% | slam "DONG DONG" 40% |
| The Seamstress of Bell Street | 93 / 100 / 100 | 3 / 82 / 99 | 0 / 44 / 93 | 0 / 2 / 59 | 1:15 | 56% | slam "PIN!" 27% |
| The Peacock | 98 / 100 / 100 | 9 / 80 / 99 | 0 / 34 / 93 | 0 / 2 / 68 | 1:11 | 61% | shoot "ADMIRE! ME!" 67% |

### empty_throne, act 4

| | Gentle | Fair | Cruel | Merciless | Length | Left | Hurts most |
| --- | --- | --- | --- | --- | ---: | ---: | --- |
| **Hanne Brenn** | 85 / 100 / 100 | 4 / 60 / 98 | 0 / 29 / 84 | 0 / 3 / 46 | 3:21 | 52% | slam "MIND THE STEP!" 30% |
| **Ruth Hallam** | 88 / 100 / 100 | 0 / 59 / 98 | 0 / 22 / 84 | 0 / 1 / 40 | 4:18 | 46% | helpers 47% |
| **Abel Latch** | 92 / 100 / 100 | 3 / 70 / 98 | 0 / 30 / 90 | 0 / 2 / 48 | 3:41 | 48% | push "BELLY!" 18% |
| Gilbert Lisle | 96 / 100 / 100 | 9 / 82 / 100 | 1 / 45 / 93 | 0 / 3 / 61 | 1:29 | 56% | slam "LUNCH!" 40% |
| The Understudy | 97 / 100 / 100 | 1 / 82 / 98 | 0 / 27 / 92 | 0 / 2 / 62 | 1:16 | 55% | slam "ALL SIX!" 38% |
| The Arrears | 95 / 100 / 100 | 12 / 78 / 98 | 0 / 46 / 91 | 0 / 7 / 55 | 1:11 | 56% | helpers 68% |
| The Eleventh Challenger | 93 / 100 / 100 | 7 / 80 / 99 | 0 / 17 / 92 | 0 / 1 / 62 | 1:13 | 59% | leap "ONCE MORE!" 40% |
| The Empty Sedan | 97 / 100 / 100 | 3 / 81 / 98 | 0 / 22 / 92 | 0 / 0 / 56 | 1:09 | 56% | slam "SET DOWN!" 34% |
