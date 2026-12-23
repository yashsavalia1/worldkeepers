# Effects of armour sets and accessories

Write one of these ids as `effect=` of `armour(...)` or `accessory(...)`. Sets need three of four pieces. All of them work in every world. **Own rule of a world:** ask `CombatSystem.has(player, "<id>")` in Java. A new id is one `Hooks.effect("ns:name", ...)` away. Unknown ids do nothing and are logged once. `vanilla:<effect>` (`vanilla:speed`, `vanilla:night_vision:1`) gives a potion effect while worn.

Short names that also work: `workshop:apron two_cups`, `borrowed_moon:glide ear paperweight cuff`, `buried_sun:relief cuff seal bell`, `bone_orchard:rooted robin half_wishbone`, `empty_throne:noras_corner`. If a world registers its own effect under the id it wrote, only that one runs.

| Set | What it does |
| --- | --- |
| `firstmark:gate_road` | Lamps of ours near you that go out are lit again at once |
| `museum:house_uniform` | When a copy of you finishes, your next technique costs nothing (`CombatSystem.takeFreeSkill`). Signal `museum:copy_done` counts too |
| `workshop:extra_seat` | The chest piece has a seat (forge). Its material answers whoever hits you, every 8 seconds |
| `buried_sun:free_vent` | Once per fight, fire, ice or heat that would hurt you bursts outward instead. Sends signal `buried_sun:free_vent` |
| `last_migration:roadworn` | Heavy: hits do not break Stride. Medium: Stride falls half as fast. Light: landing from a fall adds Stride |
| `sleeping_kingdom:eiderdown` | The first heavy hit of a fight lands on a dream copy, you stand four blocks to the side |
| `bone_orchard:roots` | Stand still for two seconds: nothing pushes you, and memories play without being used up |
| `borrowed_moon:drift` | Once per fight a blow that would throw you becomes a slow glide |
| `seventh_expedition:volunteer` | Heavy: the second hit of the same kind hurts much less. Medium: after a hit your next dash goes further. Light: a new kind of hit makes your weapon ready at once |
| `false_heaven:waiting` | After ten quiet seconds the next hit waits eight seconds, and is forgiven if you win or land five hits by then |
| `empty_throne:livery` | Answering a call (any signal `empty_throne:answer...`) shields you for three seconds |

| Accessory | What it does |
| --- | --- |
| `firstmark:knotted_cord` | Sneak: shows the distance to what you look at |
| `firstmark:sergeants_whistle` | Sneak for two seconds: the nearest horse or pony comes |
| `firstmark:pressed_button` | Better barter. Shops ask `CombatSystem.has` |
| `museum:white_gloves` | Nothing you carry slows you down |
| `museum:visitors_pin` | Neutral creatures stay neutral |
| `museum:cloakroom_stub` | Once per fight a potion you drank is handed back |
| `workshop:pocket_loupe` | Things that can be used sparkle within 8 blocks |
| `workshop:two_cup_flask` | Eating or drinking heals you and the nearest friend |
| `workshop:spirit_level` | Nothing pushes you off an edge |
| `buried_sun:burnt_ear_cuff` | Sneak: enemies behind walls glow |
| `buried_sun:kings_seal` | Nothing pushes you out of a doorway |
| `buried_sun:night_bell` | Once per day, when you are badly hurt, enemies nearby fall quiet for three seconds |
| `last_migration:spare_laces` | The first stop each minute costs no Stride |
| `last_migration:tail_lamp` | Marks at the lower edge of the screen show enemies behind you |
| `last_migration:dobs_spoon` | When you eat, friends and helpers nearby are fed as well |
| `sleeping_kingdom:sleep_mask` | After three seconds of standing still the next copy lasts twice as long |
| `sleeping_kingdom:stopped_watch` | Ticks before a heavy attack on you |
| `sleeping_kingdom:eider_feather` | The last four blocks of any fall are slow |
| `bone_orchard:robin_pin` | Chirps near chests and buried things |
| `bone_orchard:knucklebones` | Once a day, sneak and look up: choose the gesture your next kill leaves |
| `bone_orchard:half_a_wishbone` | Two friends wear one each. When one is badly hurt, the other sees where |
| `borrowed_moon:fathoms_ear_bone` | Hear a heavy attack a moment early |
| `borrowed_moon:the_paperweight` | You are pushed only half as far. World rule: never below two stones |
| `borrowed_moon:clerks_cuff` | Borrowed weight stays away twice as long |
| `seventh_expedition:spare_hat` | Once a day a blow that would drop you knocks off the hat instead |
| `seventh_expedition:rudges_button` | Names the kind of every attack that hits you |
| `seventh_expedition:blounts_errata` | The first hit that slips past your raised guard in a fight costs nothing |
| `false_heaven:felt_clapper` | For the world's own bell rule |
| `false_heaven:midwifes_watch` | Shows what is still waiting, in numbers |
| `false_heaven:road_seal` | A door you walk through shuts behind you |
| `empty_throne:number_212` | Once a day you act first: when a fight starts, enemies nearby stand still for two seconds |
| `empty_throne:edmunds_plumb` | Nothing pushes you while you stand still |
| `empty_throne:noras_sheet_corner` | When you heal, the nearest friend heals half as much |
