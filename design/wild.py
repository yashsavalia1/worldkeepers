"""What grows of Regions Unexplored in each zone of each world, put before the zone's own scatter by zone() in wk.py.
A name with a slash grows as a whole (tree/ patch/ shrub/ single/), y='ground' is a round spot of other earth."""
from wk import sc

G = lambda what, chance, count=1, **k: sc(f'regions_unexplored:{what}', chance, count, **k)
T = lambda chance, *names: [G(f'tree/{n}', chance) for n in names]
P = lambda chance, *names: [G(f'patch/{n}', chance) for n in names]
S = lambda chance, *names: [G(f'shrub/group/{n}', chance) for n in names]
F = lambda chance, count, *names: [G(n, chance, count) for n in names]
E = lambda chance, *names: [G(n, chance, y='ground') for n in names]

GROWS = {
    'firstmark': {
        'fields': [*E(.12, 'silt_grass_block', 'peat_grass_block'), *P(.6, 'lupines', 'prairie_flowers', 'daisies'), *P(.35, 'clover', 'mallow', 'purple_coneflower', 'orange_coneflower', 'hyssop'), *P(.5, 'grass_sprouts'), *P(.1, 'barley', 'flowers/tundra'), *F(.4, 3, 'felicia_daisy', 'salmon_poppy_bush'), *S(.5, 'orchard'), *T(.14, 'maple', 'silver_birch', 'apple_oak'), *T(.08, 'magnolia', 'flowering_oak', 'red_maple')],
        'hills': [*E(.1, 'silt_grass_block', 'peat_grass_block'), *P(.3, 'lupines', 'prairie_flowers'), *P(.2, 'clover', 'daisies', 'purple_coneflower', 'flowers/wisteria_grove'), *P(.4, 'grass_sprouts'), *F(.35, 3, 'aster', 'meadow_sage'), *S(.4, 'shrubland'), *T(.16, 'silver_birch', 'larch'), *T(.07, 'larch_golden', 'maple', 'magnolia'), *P(.1, 'flowering_lily_pad', 'duckweed')],
        'old_woods': [*E(.3, 'peat_podzol', 'peat_grass_block'), *P(.5, 'flowers/autumnal_maple_forest'), *P(.4, 'fern'), *P(.2, 'wilting_trillium', 'tsubaki'), *F(.4, 3, 'day_lily', 'bleeding_heart'), *S(.8, 'maple_forest'), *T(.3, 'silver_birch_tall', 'pine'), *T(.14, 'red_maple', 'orange_maple', 'willow'), *T(.05, 'big_maple'), *P(.1, 'flowering_lily_pad', 'duckweed')],
        'bandit_hills': [*E(.2, 'silt_coarse_dirt', 'silt_grass_block'), *P(.4, 'windswept_grass', 'poppies'), *P(.3, 'orange_coneflower', 'flowers/tundra'), *F(.4, 4, 'fireweed', 'mallow'), *S(.5, 'dry_bushland'), *T(.16, 'pine', 'larch_golden'), *T(.08, 'dead_pine', 'red_maple')]},
    'museum': {
        **dict.fromkeys(('lawns', 'lawns_far'), [*E(.1, 'silt_grass_block'), *P(.25, 'daisies', 'clover'), *P(.15, 'hyssop', 'lupines'), *F(.35, 4, 'white_snowbelle', 'light_blue_snowbelle', 'felicia_daisy'), *F(.3, 1, 'blue_magnolia_shrub', 'white_magnolia_shrub'), *T(.1, 'blue_magnolia', 'white_magnolia'), *T(.06, 'silver_birch')]),
        **dict.fromkeys(('winter', 'winter_far'), T(.1, 'spruce_tundra', 'pine_tundra')),
        'yards': [*E(.3, 'silt_coarse_dirt', 'silt_grass_block'), *F(.7, 12, 'short_dead_grass', 'fireweed'), *T(.04, 'dead_pine')],
        'dry_sea': [*E(.15, 'silt_coarse_dirt'), *F(.5, 10, 'short_dead_grass', 'tall_dead_grass'), *T(.05, 'palm')]},
    'workshop': {
        'home': [*P(.3, 'daisies', 'lupines', 'clover'), *F(.3, 2, 'felicia_daisy', 'pink_magnolia_shrub')],
        'paper_islands': [*E(.6, 'chalk_grass_block'), *F(.8, 16, 'white_snowbelle', 'gray_snowbelle', 'daisy'), *T(.08, 'silver_birch', 'white_magnolia')],
        'rope_islands': [*E(.6, 'peat_grass_block'), *F(.8, 16, 'orange_coneflower', 'bladed_grass'), *T(.09, 'eucalyptus', 'maple')],
        'pine_islands': [*E(.25, 'peat_podzol', 'peat_grass_block'), *T(.2, 'pine', 'lush_pine'), *T(.1, 'larch', 'redwood_small'), *S(.6, 'pine_taiga'), *P(.3, 'purple_coneflower', 'salmonberry_bush', 'lupines'), *F(.4, 3, 'day_lily', 'mallow')]},
    'buried_sun': {
        'city': [*E(.4, 'ashen_dirt'), *F(.7, 14, 'ashen_grass', 'orange_snowbelle', 'red_snowbelle'), *T(.06, 'ashen')],
        'slag_fields': [*E(.35, 'ashen_dirt'), *F(.7, 14, 'ashen_grass', 'orange_snowbelle'), *T(.08, 'ashen_pine', 'ashen')],
        'ice_edge': T(.06, 'dead_pine', 'pine_tundra'),
        'light_river': [*E(.2, 'silt_grass_block'), *F(.5, 5, 'yellow_snowbelle', 'day_lily', 'yellow_lupine'), *P(.3, 'hibiscus', 'cattail'), *T(.12, 'larch_golden', 'willow')],
        'pale_forest': [*E(.2, 'peat_podzol'), *F(.5, 5, 'yellow_snowbelle', 'orange_snowbelle', 'cave_hyssop'), *P(.25, 'orange_coneflower', 'wilting_trillium'), *F(.4, 2, 'golden_larch_shrub'), *T(.15, 'larch_golden'), *T(.06, 'orange_maple')]},
    'last_migration': {
        'town_fields': [*E(.15, 'silt_grass_block'), *P(.35, 'orange_coneflower', 'mallow', 'windswept_grass'), *P(.25, 'poppies', 'prairie_flowers'), *F(.3, 3, 'salmon_poppy_bush'), *T(.09, 'orange_maple', 'red_maple')],
        'dry_shelf': [*E(.25, 'silt_coarse_dirt'), *P(.5, 'grasses_steppe'), *F(.3, 2, 'joshua_shrub'), *F(.4, 4, 'mallow'), *T(.12, 'joshua_medium', 'joshua_small'), *T(.05, 'saguaro_cactus')],
        'long_grass': [*P(.4, 'grasses_steppe', 'barley', 'windswept_grass'), *P(.2, 'orange_coneflower', 'poppies'), *T(.1, 'small_eucalyptus', 'larch_golden')],
        'lake_land': [*E(.35, 'silt_grass_block', 'peat_grass_block'), *P(.5, 'cattail'), *P(.35, 'willow_flowers', 'windswept_grass'), *F(.4, 3, 'aster', 'day_lily'), *T(.14, 'willow', 'silver_birch')],
        'plains': [*E(.12, 'silt_grass_block'), *P(.35, 'prairie_flowers', 'windswept_grass', 'orange_coneflower'), *P(.2, 'mallow', 'barley'), *F(.3, 3, 'salmon_poppy_bush'), *S(.3, 'dry_bushland'), *T(.06, 'orange_maple', 'small_eucalyptus'), *T(.02, 'mega_baobab')]},
    'sleeping_kingdom': {
        'lavender_fields': [*E(.15, 'silt_grass_block'), *P(.5, 'hyssop'), *F(.5, 6, 'purple_lupine', 'purple_snowbelle', 'aster'), *T(.14, 'wisteria_lavender'), *T(.04, 'wisteria_large_lavender')],
        'lavender_dream': [*P(.4, 'lupines', 'hyssop'), *F(.5, 6, 'purple_snowbelle', 'pink_snowbelle'), *T(.14, 'wisteria_lavender', 'wisteria_salmon'), *T(.05, 'wisteria_large_lavender')],
        'pine_wood': [*E(.3, 'peat_podzol'), *P(.4, 'fern'), *P(.3, 'wilting_trillium', 'flowers/autumnal_maple_forest'), *S(.5, 'pine_taiga'), *T(.2, 'pine', 'dead_pine')],
        'pine_dream': [*F(.6, 6, 'pink_snowbelle', 'magenta_snowbelle', 'pink_lupine'), *T(.12, 'pink_magnolia', 'wisteria_salmon')],
        'hedge_land': [*P(.35, 'tsubaki', 'clover'), *F(.4, 4, 'bleeding_heart', 'white_snowbelle'), *S(.4, 'wisteria_grove'), *T(.07, 'wisteria_lavender')],
        'hedge_dream': [*F(.6, 6, 'light_blue_snowbelle', 'cyan_snowbelle', 'blue_lupine'), *S(.5, 'wisteria_grove'), *T(.12, 'wisteria_sky')],
        'mill_meadows': [*E(.15, 'silt_grass_block'), *P(.35, 'daisies', 'barley', 'lupines'), *P(.4, 'cattail'), *T(.14, 'willow', 'apple_oak')],
        'mill_dream': [*F(.6, 6, 'pink_lupine', 'yellow_snowbelle', 'orange_snowbelle'), *T(.12, 'wisteria_salmon', 'flowering_oak')],
        'clock_hills': [*F(.4, 3, 'meadow_sage', 'aster'), *P(.25, 'hyssop', 'windswept_grass'), *T(.12, 'silver_birch', 'wisteria_lavender')],
        'clock_dream': [*F(.6, 6, 'magenta_snowbelle', 'light_blue_snowbelle', 'yellow_lupine'), *T(.12, 'wisteria_sky', 'wisteria_salmon')],
        'pale_wood': [*E(.2, 'peat_podzol'), *P(.5, 'flowers/autumnal_maple_forest'), *F(.5, 5, 'white_snowbelle', 'light_gray_snowbelle'), *T(.25, 'silver_birch_tall')],
        'pale_dream': [*F(.6, 6, 'white_snowbelle', 'light_blue_snowbelle', 'pink_lupine'), *T(.12, 'white_magnolia', 'wisteria_sky')],
        'counterpane': [*E(.1, 'silt_grass_block'), *P(.25, 'lupines', 'clover', 'hyssop'), *F(.3, 3, 'aster'), *T(.06, 'wisteria_lavender', 'silver_birch')],
        'counterpane_dream': [*F(.5, 6, 'pink_snowbelle', 'yellow_snowbelle', 'light_blue_snowbelle', 'purple_lupine'), *S(.3, 'wisteria_grove'), *T(.09, 'wisteria_lavender', 'wisteria_salmon', 'wisteria_sky')]},
    'bone_orchard': {
        'village_fields': [*E(.12, 'peat_grass_block'), *P(.3, 'mallow', 'orange_coneflower', 'barley'), *S(.4, 'autumnal_maple_forest'), *T(.1, 'orange_maple', 'apple_oak', 'red_maple')],
        'gardens': [*P(.35, 'hyssop', 'tsubaki', 'mallow'), *F(.4, 4, 'red_snowbelle', 'orange_snowbelle', 'day_lily'), *S(.3, 'autumnal_maple_forest'), *T(.1, 'red_maple', 'maple')],
        'orchard': [*E(.2, 'peat_podzol', 'peat_grass_block'), *P(.3, 'flowers/autumnal_maple_forest', 'orange_coneflower'), *F(.7, 8, 'orange_maple_leaf_litter', 'red_maple_leaf_litter'), *S(.7, 'autumnal_maple_forest'), *T(.3, 'orange_maple', 'red_maple'), *T(.2, 'maple', 'larch_golden'), *T(.05, 'big_orange_maple')],
        'rib_hills': [*E(.2, 'peat_grass_block'), *P(.4, 'windswept_grass', 'fern'), *P(.25, 'wilting_trillium'), *S(.3, 'mountains'), *T(.14, 'larch', 'larch_golden')],
        'pumpkin_fields': [*E(.25, 'silt_grass_block', 'silt_coarse_dirt'), *P(.45, 'barley'), *P(.3, 'orange_coneflower', 'windswept_grass'), *T(.07, 'orange_maple', 'larch_golden')],
        'skull_land': [*E(.25, 'peat_coarse_dirt'), *P(.4, 'wilting_trillium'), *F(.6, 6, 'short_dead_grass', 'red_snowbelle'), *T(.1, 'dead', 'dead_pine')],
        'compost_land': [*E(.4, 'peat_mud', 'peat_grass_block'), *P(.3, 'wilting_trillium', 'green_bioshroom'), *F(.3, 1, 'corpse_flower'), *F(.4, 4, 'brown_snowbelle'), *T(.1, 'willow', 'dead')],
        'pond_meadows': [*E(.35, 'peat_grass_block', 'silt_grass_block'), *P(.6, 'cattail'), *P(.4, 'willow_flowers', 'daisies'), *F(.4, 3, 'day_lily', 'aster'), *T(.14, 'willow', 'orange_maple')],
        'autumn_hills': [*E(.15, 'peat_podzol', 'peat_grass_block'), *P(.35, 'flowers/autumnal_maple_forest', 'orange_coneflower'), *F(.6, 6, 'orange_maple_leaf_litter', 'red_maple_leaf_litter'), *S(.5, 'autumnal_maple_forest'), *T(.17, 'orange_maple', 'red_maple', 'larch_golden'), *T(.03, 'big_red_maple')]},
    'borrowed_moon': {
        'town_land': [*E(.4, 'chalk_grass_block'), *F(.9, 16, 'white_snowbelle', 'light_blue_snowbelle', 'daisy'), *T(.05, 'silver_birch', 'white_magnolia')],
        'grey_fields': [*E(.6, 'silt_grass_block', 'silt_coarse_dirt'), *F(.9, 18, 'white_snowbelle', 'light_gray_snowbelle', 'yellow_lupine', 'barley'), *T(.05, 'silver_birch', 'apple_oak')],
        'standing_sea': [*T(.07, 'palm'), *E(.2, 'silt_grass_block'), *F(.7, 14, 'cyan_snowbelle', 'hibiscus')],
        'lamp_street': [*E(.4, 'chalk_grass_block'), *F(.9, 16, 'light_blue_snowbelle', 'blue_lupine'), *T(.07, 'blue_magnolia')],
        'crack': [*E(.3, 'stone_grass_block'), *F(.8, 14, 'blue_snowbelle', 'cave_hyssop')],
        'grey_land': [*E(.35, 'chalk_grass_block', 'silt_grass_block'), *F(.8, 16, 'white_snowbelle', 'gray_snowbelle', 'light_blue_snowbelle'), *T(.03, 'silver_birch', 'white_magnolia', 'dead')]},
    'seventh_expedition': {
        'machine_field': [*E(.3, 'silt_mud', 'peat_grass_block'), *F(.5, 6, 'fireweed', 'poppy_bush', 'short_dead_grass'), *T(.04, 'dead')],
        'no_mans_land': [*E(.35, 'peat_mud', 'silt_coarse_dirt'), *F(.6, 7, 'fireweed', 'short_dead_grass', 'red_snowbelle'), *P(.2, 'wilting_trillium'), *T(.1, 'dead', 'dead_pine')],
        'farm_land': [*E(.12, 'silt_grass_block'), *P(.4, 'barley', 'poppies'), *P(.2, 'lupines', 'daisies'), *S(.3, 'orchard'), *T(.16, 'silver_birch', 'apple_oak')],
        'wet_land': [*E(.4, 'peat_grass_block', 'peat_mud'), *P(.6, 'cattail'), *P(.3, 'willow_flowers', 'wilting_trillium'), *T(.14, 'cypress', 'willow'), *T(.06, 'dead_bog')],
        'parade': [*F(.6, 8, 'red_lupine', 'red_snowbelle'), *P(.3, 'tsubaki', 'poppies'), *T(.12, 'red_maple')],
        'scrap_land': [*E(.4, 'ashen_dirt'), *F(.7, 14, 'ashen_grass', 'fireweed'), *T(.06, 'dead_pine', 'ashen')],
        'rope_hills': [*E(.15, 'peat_grass_block'), *P(.4, 'orange_coneflower', 'windswept_grass'), *S(.4, 'autumnal_maple_forest'), *T(.14, 'orange_maple', 'larch_golden')],
        'white_hills': [*E(.1, 'silt_grass_block'), *P(.35, 'daisies', 'prairie_flowers'), *P(.2, 'lupines', 'clover'), *F(.4, 5, 'white_snowbelle'), *S(.25, 'shrubland'), *T(.12, 'silver_birch'), *T(.05, 'maple')]},
    'false_heaven': {
        'town_lawns': [*P(.3, 'daisies', 'clover'), *F(.4, 5, 'white_snowbelle', 'yellow_lupine', 'white_trillium'), *F(.3, 1, 'white_magnolia_shrub'), *T(.13, 'white_magnolia'), *T(.08, 'pink_magnolia')],
        'garden_land': [*P(.35, 'tsubaki', 'lupines'), *F(.5, 6, 'pink_lupine', 'pink_snowbelle', 'bleeding_heart'), *S(.4, 'magnolia_woodland'), *T(.25, 'pink_magnolia'), *T(.14, 'magnolia', 'white_magnolia')],
        'party_lawns': [*P(.35, 'hibiscus', 'daisies'), *F(.5, 5, 'magenta_snowbelle', 'yellow_snowbelle', 'pink_snowbelle'), *T(.14, 'magnolia', 'pink_magnolia')],
        'gold_fields': [*P(.4, 'hibiscus', 'barley'), *F(.6, 8, 'yellow_lupine', 'yellow_snowbelle'), *T(.18, 'larch_golden'), *T(.05, 'larch_golden_large')],
        'loose_acre': [*E(.15, 'chalk_grass_block'), *P(.45, 'windswept_grass'), *F(.4, 4, 'aster', 'white_snowbelle'), *T(.08, 'silver_birch', 'white_magnolia')],
        'lawns': [*P(.25, 'lupines', 'daisies', 'clover'), *F(.4, 5, 'white_snowbelle', 'light_blue_snowbelle'), *S(.25, 'magnolia_woodland'), *T(.1, 'white_magnolia', 'magnolia'), *T(.05, 'blue_magnolia')]},
    'empty_throne': {
        'garden': [*E(.12, 'peat_grass_block'), *F(.5, 5, 'blue_lupine', 'purple_snowbelle', 'white_snowbelle', 'aster'), *F(.3, 1, 'blue_magnolia_shrub'), *T(.1, 'blue_magnolia'), *T(.06, 'white_magnolia')],
        'cold_hills': [*F(.6, 8, 'frozen_grass'), *F(.4, 4, 'light_blue_snowbelle', 'blue_snowbelle'), *T(.11, 'pine_tundra', 'spruce_tundra')],
        'dark_valley': [*E(.25, 'peat_podzol'), *P(.25, 'blue_bioshroom', 'cattail'), *F(.5, 5, 'black_snowbelle', 'cyan_snowbelle', 'cave_hyssop'), *T(.1, 'willow', 'wisteria_sky')],
        'paper_land': [*E(.5, 'chalk_grass_block'), *F(.8, 16, 'white_snowbelle', 'light_gray_snowbelle', 'daisy'), *T(.05, 'silver_birch')],
        'old_roads': [*E(.15, 'peat_grass_block'), *P(.3, 'hyssop'), *F(.4, 4, 'purple_lupine', 'day_lily'), *S(.3, 'blackwood_taiga'), *T(.11, 'silver_birch', 'blackwood')],
        'palace_hills': [*E(.12, 'peat_grass_block'), *P(.25, 'hyssop', 'windswept_grass'), *F(.45, 5, 'blue_lupine', 'purple_snowbelle'), *T(.1, 'blackwood', 'blue_magnolia')]}}
