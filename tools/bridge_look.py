"""How every new thing of the plan looks. bridge.py reads LOOK, tools/paint.py draws the shapes.
  '<world>:<id>': (shape, [colours])            an item, also the colours of a liquid
  '<world>:<id>': (look, [colours], shape)      a block, shape None: a full cube
  '<id>_ore' the ore block of a raw thing, '<id>_icon' the flat picture of a block in the bag, '<id>_plant' the grown plant
python3 tools/bridge_look.py [world ...]   checks that nothing of the plan is missing and draws build/look/plan_<world>.png"""
import json, sys
from pathlib import Path

LOOK = {}
STEEL, BRASS, TACK, BLACK = ['#8a94a0', '#4a5560', '#d0d8e0'], ['#cfa55a', '#8a6a35', '#f6dfa0'], ['#8f9daa', '#5d6975', '#c5d0d9'], ['#3d414c', '#262832', '#8a93a6']
EMBER, FROST, AMBER = ['#b0694a', '#4b3a3a', '#ffb060'], ['#9fd8f0', '#5b8fb0', '#ffffff'], ['#f0962c', '#a85a14', '#ffe0a0']
BONE, GIANT, MOON, BRIGHT = ['#efe6cf', '#b9a57e', '#ffffff'], ['#8f3a26', '#5f2417', '#d8603a'], ['#5c6672', '#3d4550', '#93a0ae'], ['#a9bbd6', '#5c6672', '#f2f8ff']
WAR, BELL, SKYGOLD, RING = ['#c3c8cc', '#6f757b', '#e8762c'], ['#a97b3c', '#7e5826', '#d2a35a'], ['#f2c043', '#b07c1e', '#fff3b8'], ['#dcd3b4', '#a97b3c', '#ffffff']
ROYAL, SILVER, DREAM = ['#b79a5b', '#8a7140', '#ffe9a0'], ['#cfcfe6', '#8d8aae', '#ffffff'], ['#7c8fd0', '#3a4a7c', '#f3d98b']


def world(ns, metal, trim, shine, weapon, armor, tools, land, sheet='#e8dcb8', **looks):
    """What every world has: the map, the set, its levels and the three tool upgrades. weapon, armor, tools: the colour of the special part of each level."""
    looks = {'world_map': ('worldmap', [sheet, land, '#c8402f']), 'set_weapon': ('sword', [metal, trim, '#6b4a32']),
             **{f'set_{k}': (s, [metal, trim, shine]) for k, s in (('helmet', 'helmet'), ('chest', 'chestplate'), ('legs', 'leggings'), ('boots', 'greaves'))},
             **{f'weapon_up_{n}': (f'weapon_up_{n}', [metal, c, shine]) for n, c in zip(range(2, 6), weapon)}, **{f'armor_up_{n}': (f'armor_up_{n}', [metal, c, shine]) for n, c in zip(range(2, 6), armor)},
             **{f'tools_kit_{n}': (f'tools_up_{n}', [c, trim, s]) for n, (c, s) in zip(range(1, 4), tools)}, **looks}
    add(ns, **looks)


def add(ns, **looks): LOOK.update({f'{ns}:{k}': v for k, v in looks.items()})


def helpers(metal, water='#5ab4e8'):
    """The farm tools of one metal."""
    return dict(watering_can=('watering_can', [metal[0], metal[1], water]), sprinkler=('sprinkler', [metal[0], metal[1], water]), tiller=('tiller', [metal[0], '#8a5f35', metal[2]]), sickle=('sickle', [metal[0], '#8a5f35', metal[2]]), harvester=('harvester', [metal[0], metal[1], '#e8c458']))


def farm(ns, name, metal, *kinds): add(ns, **{f'{name}_{k}': helpers(metal)[k] for k in kinds})


# --- 1 The Overworld: steel, blue crystals, green roots
world('firstmark', '#8a94a0', '#7a5a40', '#6ac0ff', ['#b08a4a', '#3f8fe0', '#a8d83a', '#c2452f'], ['#7a5a40', '#5f9a78', '#a8d83a', '#c2452f'], [('#8a94a0', '#d0d8e0'), ('#b08a4a', '#6ac0ff'), ('#7ea84a', '#d8ff7a')], '#6f9a4a',
      signal_crystal=('crystals', ['#4a9ae8', '#5c5e68', '#cfeaff']), signal_crystal_ore=('ore_gem', ['#55565e', '#4a9ae8', '#cfeaff'], None),
      old_gears=('gears', ['#9a7a45', '#6f6a62', '#d8b878']), chiefs_keys=('keys', ['#8f8a80', '#7a5a34', '#c9a04e']), glow_root=('root', ['#a8d83a', '#e8ff9a']), root_heart=('root_heart', ['#b03a2c', '#6b4a2a', '#ffb04a']),
      giant_stone=('rubble', ['#a8a296', '#6d675c', '#d0cabc']), coal_dust=('dust', ['#33343c']), steel_blend=('mixdust', ['#8a94a0', '#2e2f36', '#c8a08a']), twine=('twine', ['#cbb58a', '#8a6238', '#ffffff']),
      waxed_hide=('hide', ['#5a3d28', '#8a6242', '#f0dcae']), eel_skin=('strip', ['#6a8a5a', '#3f5a40', '#c8dca0']), glider=('glider', ['#efe6cc', '#8a6238', '#c8553f']),
      purse=('purse', ['#8a5f3c', '#4a3626', '#f0c24a']), money_amulet=('amulet', ['#f0c24a', '#8a6238', '#5ac878']), return_stone=('rune', ['#8d95a0', '#4ac0f0', '#ffffff']), home_lamp=('waylamp', ['#8d8a94', '#c8784a', '#ffd27a']),
      cellar_key=('key_leaf', ['#8a7a66', '#a8e04a', '#3a3026']), portal_key=('key_clock', ['#8a94a0', '#f6dfa0', '#5c4320']),
      backpack_up_1=('backpack', ['#8a5f3c', '#8a94a0', '#d0d8e0']), steel_chest=('chest', ['#8a94a0', '#4a5560', '#d8b04a']),
      horn_body=('horn_body', ['#a07c58', '#8a94a0', '#d0d8e0']), horn_reed=('reed', ['#8a94a0', '#8a6238', '#6a8a5a']), road_horn=('horn', ['#a07c58', '#8a94a0']),
      portal_stone=('gate_path', ['#a8a296', '#6ac0ff'], None), portal_lamp=('lamp', ['#8a94a0', '#c8ff6a'], None))
farm('firstmark', 'steel', STEEL, 'watering_can', 'sprinkler')

# --- 2 The Clock Museum: brass, amber, red velvet, white marble
world('museum', '#cfa55a', '#7a1f2b', '#ffb84a', ['#8a6a35', '#f0962c', '#a8dce8', '#2f3e5a'], ['#c8443c', '#f4ecd2', '#8fa8b8', '#4b4f55'], [('#cfa55a', '#f6dfa0'), ('#e08a2a', '#ffc868'), ('#9cc8d8', '#6ac0ff')], '#8aa08c', '#f0e8d0',
      brass_scrap=('scrap', ['#9a7a45', '#5a4a30', '#5f8a78']), brass_scrap_ore=('ore', ['#7d7a74', '#dca63a', '#ffe9a0'], None), cloudy_amber=('rough', ['#c98a4a', '#7a7a78', '#e8c49a']), cloudy_amber_ore=('ore_round', ['#8d9296', '#d8842c', '#ffcf86'], None),
      big_clock_hand=('clockhand', ['#3a3d4a', '#cfa55a', '#f6dfa0']), dirty_lens=('dirty_lens', ['#a9b8b0', '#8a6a35', '#6a5a40']), keepers_keys=('keys', ['#5f7f8a', '#cfa55a', '#a9c8d0']), gold_frame=('frame', ['#e8b83a', '#4a6a7a', '#f4e8c0']),
      brass_sheet=('sheet', BRASS), clock_gear=('gear', ['#cfa55a']), steel_sheet=('sheet', STEEL), clock_oil=('oilcan', ['#cfa55a', '#8a6a35', '#8a5ab0']), clean_brass=('nuggets', BRASS),
      sea_amber=('gem', ['#f0962c', '#ffd890']), amber_glass=('pane', ['#f4a848', '#a85a14', '#ffffff']), clean_lens=('lens', ['#bfe8f4', '#cfa55a', '#ffffff']), stop_watch=('stopwatch', ['#cfa55a', '#f7f3e6', '#c8332c']),
      fish_glue=('jar', ['#e8dcae', '#8a5f35', '#cfe0dc']), glued_paper=('paper', ['#e8dfc4', '#b8b094', '#fff8d0']), hard_paper=('board', ['#f0e6c8', '#b9a578', '#ffffff']), gallery_key=('key_frame', ['#cfa55a', '#ffe28a', '#5a1a26']),
      clock_case=('clockcase', ['#cfa55a', '#4a3a20', '#f6dfa0']), clock_works=('works', ['#d8b060', '#6b4a2c', '#c8332c']), clock_face=('clockface', ['#f7f3e6', '#8a6a35', '#2b2a2e']), alarm_clock=('alarm', ['#c8332c', '#f7f3e6', '#cfa55a']),
      portal_stone=('gate_gear', ['#ece8de', '#cfa55a'], None), portal_lamp=('clock', ['#f4f1e8', '#cfa55a', '#2b2a2e'], None), portal_key=('key_hammer', ['#cfa55a', '#d8e4f0', '#3a4450']),
      backpack_up_2=('backpack', ['#7a1f2b', '#cfa55a', '#f6dfa0']), brass_chest=('chest', ['#cfa55a', '#8a6a35', '#7a1f2b']))
farm('museum', 'brass', BRASS, 'watering_can', 'sprinkler', 'tiller', 'sickle', 'harvester')

# --- 3 The Workshop: grey tacks, black steel, pine, toy red and paint
world('workshop', '#8f9daa', '#d9b77e', '#ff6a4a', ['#5d6975', '#d0483a', '#2c2e38', '#c99a3c'], ['#d9a08a', '#7fb050', '#3a7ad0', '#c84ab0'], [('#8f9daa', '#c5d0d9'), ('#3d414c', '#8a93a6'), ('#3a7ad0', '#ffc05a')], '#d9b77e', '#f2eee2',
      graphite=('rough', ['#3a3c46', '#c8c0ae', '#aab0c0']), graphite_ore=('ore', ['#e2dccb', '#2c2d35', '#9a9eb0'], None), broken_toy=('toy', ['#d0483a', '#8f9daa', '#f0c24a']), kiln_heart=('fireheart', ['#a8321c', '#ff8a2a', '#ffe28a']),
      toy_motor=('motor', ['#d0483a', '#c5d0d9', '#f0c24a']), old_paint=('paint', ['#3a7ad0', '#8f9daa', '#a8d0ff']), living_paint=('livingpaint', ['#c84ab0', '#8f9daa', '#ffffff']), giant_scrap=('hull', ['#7a8794', '#d0483a', '#c5d0d9']),
      clean_tacks=('tacks', ['#c5d0d9', '#5d6975', '#ffffff']), tack_mix=('mixdust', ['#aeb9c4', '#4b4f55', '#d9a45a']), tack_sheet=('sheet', TACK), hard_board=('board', ['#b98a4e', '#7a5630', '#e8cd9b']), wood_wheel=('pulley', ['#c99a5c', '#8f9daa', '#cbb58a']),
      toy_spring=('spring', ['#aebac6', '#5d6975', '#ffffff']), rubber=('rubber', ['#d98a78', '#a85a4a', '#ffffff']), bean_rope=('rope', ['#7fa84e', '#d9b77e', '#c8e08a']), pike_teeth=('teeth', ['#f0ead8', '#6f8a98', '#ffffff']),
      hot_glue=('pot', ['#ffb04a', '#5d6975', '#c08c4e']), black_steel=('ingot', BLACK[:2]), black_rubber=('rubber', ['#3a3438', '#1f1c20', '#8a8088']), lead_mix=('mixdust', ['#4a4c56', '#c08a6a', '#9aa0ae']), pencil_lead=('rod', ['#3a3c46', '#d9b77e', '#ffffff']),
      grappling_hook=('grapple', ['#5c6470', '#cbb58a', '#c5d0d9']), paint_remover=('bottle', ['#7fd8c0', '#d0483a', '#d8f0ea']), arm_plates=('armplate', ['#8f9daa', '#d0483a', '#c5d0d9']), arm_ropes=('ropes', ['#7fa84e', '#8f9daa', '#c5d0d9']), arm_motor=('engine', ['#8f9daa', '#cfa55a', '#d0483a']),
      iron_arm=('arm', ['#8f9daa', '#d0483a', '#f0c24a']), portal_beam=('gate_hammer', ['#b98a4e', '#aebac6'], None), portal_gear=('cog', ['#8f9daa', '#cfa55a', '#ff9a2a'], None),
      sun_key=('key_sun', ['#b0694a', '#ffd24a', '#4a1f14']), road_key=('key_wheel', ['#b98b4e', '#f6ead0', '#6a2a1c']), dream_key=('key_dream', ['#9a8fd8', '#fff0b0', '#2a2f5c']), travel_stone=('rune_star', ['#6d7888', '#ffb04a', '#ffffff']),
      backpack_up_3=('backpack', ['#5e6f8a', '#c5d0d9', '#ff6a4a']), tack_chest=('chest', ['#8f9daa', '#4b545e', '#d0483a']))
farm('workshop', 'tack', TACK, 'watering_can', 'sprinkler', 'tiller', 'sickle', 'harvester')

# --- 4 The Buried Sun: glowing steel, ice and old brass
world('buried_sun', '#c4602c', '#4b3a3a', '#ffc24a', ['#8a5a3a', '#e8b03a', '#ff7a1a', '#fff0a0'], ['#c89a4a', '#6d5550', '#9fd8f0', '#e8f8ff'], [('#c4602c', '#ffb060'), ('#c89a4a', '#9fd8f0'), ('#ffc24a', '#fff6c0')], '#c4602c', '#e8cfa0',
      frost_quartz=('rough', ['#9fd8f0', '#6a7a8c', '#ffffff']), frost_quartz_ore=('ore_gem', ['#3a3134', '#8fd4f4', '#ffffff'], None), guard_armor=('oldarmor', ['#7a7078', '#9a5a34', '#c0b8c0']), drill_head=('drill', ['#8d949c', '#5a4a48', '#c89a4a']),
      reading_lamp=('desklamp', ['#c89a4a', '#3e6a58', '#6a7070']), bell_plan=('blueprint', ['#2f5d9c', '#e8f2ff', '#ffffff']), frozen_blade=('iceblade', ['#8d9aa8', '#5b6f8c', '#b4e4f8']), ember_dust=('dust', ['#ff7a2a']),
      sunwort_thread=('thread', ['#ffcf5a', '#8a5a40']), guard_plate=('breastplate', ['#8d8790', '#c4602c', '#ffc24a']), quenching_oil=('bucket', ['#5a4a2c', '#8d949c', '#8a7a4a']), ice_water=('bucket', ['#7fd0f4', '#8d949c', '#ffffff']), carp_oil=('bucket', ['#ff9a2a', '#8d949c', '#ffe08a']),
      hard_plate=('plate', ['#54464a', '#ffb060', '#8a7478']), frost_rod=('frostrod', ['#a9dcf4', '#5b8fb0', '#ffffff']), fire_glass=('fireglass', ['#8a5a3a', '#ff8a2a', '#fff0a0']), sunwort_wick=('wick', ['#e8c45a', '#ff9a2a', '#fff0a0']), brass_gear=('cog', ['#c89a4a', '#8a5a40', '#ffe08a']),
      library_key=('key_book', ['#c89a4a', '#cfeaff', '#2a4a66']), empty_lantern=('sunlamp', ['#c89a4a', '#6a4a40', '#5a5050']), sun_lantern=('sunlamp', ['#c89a4a', '#ff9a2a', '#fff0a0']),
      bell_body=('bellshell', ['#c4602c', '#ffb060', '#4b3a3a']), unlit_clapper=('clapper', ['#6d5550', '#c89a4a', '#ffffff']), burning_clapper=('clapper_lit', ['#6d5550', '#ff8a2a', '#fff0a0']), striker=('mallet', ['#8d949c', '#6b4a32', '#c89a4a']), cold_handle=('handle', ['#7a5a48', '#bfe8f8', '#5b8fb0']),
      noon_bell=('noonbell', ['#e0842c', '#8a4a24', '#fff0a0']), liquid_sun=('bucket', ['#ffd84a', '#8d949c', '#fffbe0']), gate_stone=('gate_sun', ['#c8784a', '#ffe06a'], None), gate_seal=('seal_sun', ['#c89a4a', '#ffe06a', '#7a2f1a']))

# --- 4 The Walking Town: wool, wheels, red and cream
world('last_migration', '#a8442f', '#b98b4e', '#f2c14e', ['#7a7670', '#3f6a8a', '#8a6242', '#f4ead0'], ['#6a7f9a', '#8f8c84', '#d8b45a', '#ffb84a'], [('#8a94a0', '#c8c4bc'), ('#7a7670', '#a8d0e0'), ('#ede6d3', '#f2c14e')], '#d8a850',
      dirty_wool=('wool', ['#8a8478', '#5a4a3a', '#a8a294']), dirty_wool_ore=('ore_round', ['#4a5a6a', '#a8a294', '#d8d2c4'], None), raw_wheel_iron=('raw', ['#a86a48', '#5f5a58', '#d8a07a']), raw_wheel_iron_ore=('ore_round', ['#4a5a6a', '#c8703c', '#f0a878'], None),
      old_coat=('coat', ['#6a7f9a', '#a8442f', '#d0a044']), shepherd_shears=('shears', ['#a9b0b4', '#a8442f', '#5a5f64']), sheep_bell=('cowbell', ['#d0a044', '#8a5f3c', '#8a6420']), giant_leash=('leash', ['#a8442f', '#d8d4c8', '#d0a044']), old_wheel=('wheel', ['#9a744a', '#6b4e30', '#c8a878']), worm_tooth=('bigfang', ['#e8d8b0', '#a86a5a', '#b09a6a']),
      bed_spring=('bedspring', ['#a8aeb4', '#6a6f78', '#ffffff']), house_lamp=('houselamp', ['#7a5a3a', '#a8442f', '#6a7078']), white_hide=('hide', ['#ede6d3', '#cfc2a4', '#ffffff']), felt_sheet=('folded', ['#9a978e', '#a8442f', '#d8d4c8']), hook_strap=('strap', ['#6a5a4a', '#c8b894', '#a9b0b4']),
      barley_glue=('pot', ['#e8cf8a', '#8a6242', '#d8b45a']), eel_oil=('bucket', ['#b8a03a', '#8d949c', '#f0e08a']), axle_grease=('tin', ['#4a4438', '#a8442f', '#f2c14e']), coat_patch=('patch', ['#6a7f9a', '#8a9ab4', '#f0e6cc']), wheel_iron=('ingot', ['#7a7670', '#b0aca4']), wheel_iron_sheet=('sheet', ['#7a7670', '#4a4844', '#b0aca4']),
      lift_winch=('winch', ['#8a6242', '#c8b080', '#7a7670']), walker_saddle=('saddle', ['#8a4a30', '#f2c14e', '#d0a044']), iron_wheel=('wheel', ['#8a6a48', '#7a7670', '#b0aca4']), little_cart=('cart', ['#b98b4e', '#7a7670', '#f2c14e']), strong_board=('cornerboard', ['#a8784a', '#d0a044', '#ffffff']),
      felt_roof=('roof', ['#a8442f', '#8a6242', '#ffffff']), lit_lamp=('houselamp', ['#7a5a3a', '#a8442f', '#ffd24a']), little_house=('house', ['#d8b888', '#a8442f', '#ffe28a']), bait_house=('wheelhouse', ['#d8b888', '#a8442f', '#ffe28a']),
      gate_stone=('gate_wheel', ['#e4dcc6', '#a8442f'], None), gate_seal=('seal_wheel', ['#ede6d3', '#f2c14e', '#8a3424']))

# --- 4 The Dream Kingdom: violet, silver, night blue
world('sleeping_kingdom', '#7c8fd0', '#b7a3cf', '#f3d98b', ['#cfcfe6', '#2a2838', '#e8f4ff', '#c99a3e'], ['#e8dcff', '#c99a3e', '#9a6ac8', '#a82f4c'], [('#8f9daa', '#7c8fd0'), ('#cfcfe6', '#ffffff'), ('#f4f0e0', '#cfcfe6')], '#9a80c8', '#ece4f4',
      dream_silver=('raw', ['#cfcfe6', '#7a74a0', '#ffffff']), dream_silver_ore=('ore_gem', ['#9aa0a8', '#c0acff', '#ffffff'], None), cloth_knife=('knife', ['#9a7a6a', '#6b5846', '#b0562c']), loom_needle=('needle', ['#d8d4e8', '#9a6ac8', '#ffffff']), pike_tooth=('fang', ['#e8ecd8', '#5f8a7a', '#ffffff']),
      red_velvet=('bolt', ['#a82f4c', '#f3d98b', '#6b4a32']), royal_crest=('crest', ['#7a7484', '#4f4a5c', '#a49c8c']), sleep_sand=('sack', ['#f3e0a0', '#6a5aa8', '#f3d98b']),
      dream_fire=('plant', ['#8a5ae8', '#f0d8ff'], None), dream_fire_icon=('flame', ['#8a5ae8', '#c89aff', '#fff0ff']), clean_linen=('folded', ['#f4f0ea', '#b7a3cf', '#ffffff']), woven_cloth=('cloth', ['#c8bce0', '#f3d98b']), sharp_knife=('knife', ['#dcdcf0', '#7c5aa8', '#ffffff']),
      silver_sheet=('sheet', SILVER), silver_mirror=('mirror', ['#c8e4f8', '#cfcfe6', '#ffffff']), sharp_tooth=('fang', ['#f8f8ff', '#cfcfe6', '#ffffff']), dream_down=('plume', ['#c8b4f0', '#f4ecff', '#f3d98b']),
      tower_key=('key_clock', ['#cfcfe6', '#f3d98b', '#4a3a7a']), gate_bell=('handbell', ['#cfcfe6', '#5a3f7a', '#f3d98b']), puffer_bag=('puffbag', ['#d8c8a8', '#a88ac0', '#f3d98b']), lavender_powder=('dust', ['#a88ad8']), shiny_crest=('crest', ['#cfcfe6', '#6a3f9a', '#ffe08a']),
      pillow_filling=('stuffing', ['#f4f0ea', '#a88ad8', '#f3d98b']), pillow_case=('pillowcase', ['#4a5a9c', '#a82f4c', '#f3d98b']), pillow_border=('border', ['#cfcfe6', '#f3d98b', '#ffffff']), kings_pillow=('pillow', ['#4a5a9c', '#cfcfe6', '#f3d98b']),
      gate_stone=('gate_dream', ['#8d86b6', '#f3e0a0'], None), gate_seal=('seal_dream', ['#cfcfe6', '#fff0b0', '#4a3a8a']))

# --- 5 The Giant's Bones: bone, rust red iron, amber, pumpkins and moss
world('bone_orchard', '#e6dcc3', '#8f3a26', '#f0a82c', ['#9a8a74', '#f0a82c', '#ffffff', '#c86a2c'], ['#8ea04a', '#e8862c', '#5f7a34', '#3a2c4a'], [('#a3482f', '#d8603a'), ('#e8d8b0', '#f0a82c'), ('#ffffff', '#ffe08a')], '#c8842c', '#efe4c8',
      giant_hook=('hook', ['#8d8578', '#a3482f']), bone_amber=('rough', ['#f4b83a', '#d8ccb0', '#fff6c0']), bone_amber_ore=('ore_round', ['#cbbd9a', '#f0a020', '#fff0a8'], None),
      giant_pumpkin=('pumpkin', ['#e8862c', '#5f7a34', '#ffffff']), giants_seed_plant=('crop', ['#5f8a3a', '#e8862c'], None), giant_pumpkin_block=('pumpkin', ['#e8862c', '#5f7a34'], None),
      queen_tusk=('tusk', ['#f4ead0', '#8a4a30', '#ffffff']), queen_silk=('cocoon', ['#f0ecdc', '#c8d8a0', '#ffffff']), beetle_shell=('shell', ['#4a3a6a', '#8fb04a', '#c8b8f0']), giantiron_dust=('dust', ['#a3482f']), giant_meal=('sack', ['#f8f2e4', '#b9a57e', '#8f3a26']), bone_steel=('ingot', ['#d0c0a8', '#8f3a26']), amber_dust=('dust', ['#f4b83a']),
      bone_soil=('bone_soil', ['#6b5038', '#e6dcc3'], None), hook_blade=('hookblade', ['#b8b0a0', '#a3482f', '#ffffff']), pumpkin_peel=('peel', ['#e8862c', '#f8d088', '#ffffff']), dried_rosemary=('bunch', ['#8a8a58', '#a86a3c', '#9a8ac0']), bone_grower=('grower', ['#efe6cf', '#6f9a3c', '#ffe08a']),
      herb_mask=('beakmask', ['#8a6242', '#d0a044', '#9fc8a0']), giant_plate=('dish', ['#efe6cf', '#8f3a26', '#ffffff']), giant_fork=('fork', ['#d0c0a8', '#8f3a26', '#ffffff']), giant_stew=('stewpot', ['#8ea84e', '#6a4438', '#e8862c']), pea_flour=('sack', ['#c8d890', '#8a7a4a', '#5f7a34']), pumpkin_mash=('bowl', ['#f09a3a', '#8a5a34']),
      raw_giant_pie=('pie', ['#f0dfb4', '#e8a05a', '#c8bca0']), giant_pie=('pie', ['#d08a3c', '#b8481c', '#8f3a26']), giants_dinner=('feast', ['#efe6cf', '#c87a34', '#8ea84e']), gate_stone=('gate_bone', ['#cbb890', '#fffaf0'], None), gate_seal=('seal_bone', ['#8f3a26', '#fff6e0', '#4a2018']))

# --- 5 The Moon: dark iron, pale blue light, yellow and red from the office
world('borrowed_moon', '#6a7686', '#dfe3ee', '#8fb7ff', ['#c4a672', '#4f8fa8', '#2f9ac8', '#e8c33b'], ['#a8c0d8', '#e8c33b', '#a9bbd6', '#ffffff'], [('#6a7686', '#93a0ae'), ('#dfe8f8', '#8fb7ff'), ('#6fa8f0', '#ffe07a')], '#b8bcc8', '#e4e2da',
      moonstone=('rough', ['#e8f0ff', '#a4a19b', '#ffffff']), moonstone_ore=('ore_gem', ['#a4a19b', '#a8ccff', '#ffffff'], None), bent_ship_plate=('hull', ['#9ab0b8', '#a8583c', '#d8e4e8']), chain_link=('link', ['#7a8694', '#a4b0bc', '#b0463c']), rooster_claw=('claw', ['#e8b03a', '#b0463c', '#ffffff']),
      big_spring=('bigspring', ['#93a0ae', '#e8c33b', '#ffffff']), giant_staple=('staple', ['#93a0ae', '#5c6672', '#ffffff']), block_of_sea=('seacube', ['#3f9ac0', '#e8c33b', '#d8f4ff']), whale_anchor=('anchor', ['#5c6672', '#4f9a8a', '#ffffff']), cod_stone=('pebble', ['#4a5560', '#8a96a0', '#ffffff']), kite_fin=('fin', ['#b0463c', '#e8c33b', '#dfe3ee']),
      fire_dough=('dough', ['#d8a870', '#8a4a2c', '#ff8a2a']), clean_staple=('staples', ['#a8b4c0', '#5c6672', '#ffffff']), moon_iron_sheet=('sheet', MOON), ship_plate=('plate', ['#b4c8d0', '#6f8a94', '#ffffff']), polished_moonstone=('orb', ['#d4e2fa', '#8fb7ff', '#ffffff']), bright_moon_iron=('ingot', BRIGHT[:2]),
      staple_puller=('puller', ['#93a0ae', '#b0463c', '#e8c33b']), moon_springs=('springs', ['#a9bbd6', '#e8c33b', '#5c6672']), little_farm=('farmslab', ['#6f9a4a', '#7a5638', '#e8c33b']), little_sea=('seaslab', ['#3f9ac0', '#2f6c8d', '#e88a4a']), little_earth=('globe', ['#3f8ec8', '#6fae4a', '#e8c33b']),
      gate_stone=('gate_moon', ['#e8c33b', '#b0463c'], None), gate_seal=('seal_moon', ['#a9bbd6', '#f4f8ff', '#2f3a54']))

# --- 5 The Battlefield: pale steel, orange, red cloth, black powder
world('seventh_expedition', '#c3c8cc', '#a33b2e', '#ff8a2a', ['#2b2a2d', '#d0a045', '#e8362c', '#e8762c'], ['#d9c79c', '#e8b03a', '#55626c', '#e8362c'], [('#c3c8cc', '#e8762c'), ('#4a4a50', '#ffd24a'), ('#e8b03a', '#c3c8cc')], '#a08a5a',
      battle_sulfur=('crushed', ['#e8d03a', '#c8a82a', '#fff6a0']), battle_sulfur_ore=('ore', ['#a39f92', '#ecd22c', '#fff8a0'], None), broken_weapon=('brokensword', ['#8d949a', '#a33b2e', '#6e4f33']), dented_armor=('oldarmor', ['#9aa0a4', '#6e4f33', '#d8dce0']), cannon_parts=('cannon', ['#5a5f66', '#d0a045', '#ffffff']), army_coat=('coat', ['#a33b2e', '#f3f0e6', '#d0a045']),
      dummy_bucket=('facebucket', ['#a4aab0', '#3a383d', '#a8583c']), crane_chain=('chain', ['#e8b03a', '#6f757b', '#ffffff']), crane_engine=('engine', ['#e8b03a', '#5a5f66', '#c8332c']), signal_flare=('flare', ['#c8332c', '#f3f0e6', '#ffb04a']), captain_sticks=('drumsticks', ['#a8743c', '#e8d0a0', '#a33b2e']), machine_plate=('hull', ['#5a6066', '#e8762c', '#9aa0a4']),
      war_steel_sheet=('sheet', WAR), welded_blade=('weldedblade', ['#c3c8cc', '#6e4f33', '#ff9a3a']), hammered_plate=('breastplate', ['#c3c8cc', '#9aa0a4', '#e8762c']), camp_rope=('rope', ['#c8a872', '#a33b2e', '#e8d0a0']), straw_padding=('padding', ['#d8c39a', '#e8c84a', '#ffffff']), eel_oil=('bottle', ['#7a9a4a', '#6e4f33', '#d8e8d0']),
      small_gearbox=('gearbox', ['#8d949a', '#d0a045', '#e8762c']), armor_plate=('layers', ['#c3c8cc', '#e8c84a', '#e8762c']), cannon_powder=('dust', ['#2b2a2d']), powder_keg=('keg', ['#a8683c', '#4a4a50', '#fff0c0']), shield_banner=('banner', ['#a33b2e', '#8a6238', '#f3f0e6']),
      drum_shell=('drumshell', ['#a33b2e', '#d0a045', '#ffffff']), drum_head=('drumhead', ['#e8d8b0', '#a33b2e', '#d0a045']), drum_engine=('motor', ['#5a5f66', '#e8762c', '#d0a045']), war_drum=('drum', ['#a33b2e', '#d0a045', '#f0e4c4']),
      gate_stone=('gate_war', ['#6f757b', '#ff9a3a'], None), gate_seal=('seal_war', ['#c3c8cc', '#ffb04a', '#7a261c']))

# --- 6 The Sky City: white, gold and sky blue
world('false_heaven', '#f3ecdd', '#a97b3c', '#ffd24a', ['#a97b3c', '#ffe28a', '#7ac8d8', '#8a6ad0'], ['#a79bb5', '#7ab0d8', '#e7b84a', '#8a6ad0'], [('#a97b3c', '#d2a35a'), ('#f2c043', '#fff3b8'), ('#dcd3b4', '#bfe0f4')], '#bfd7e6', '#f8f2e4',
      raw_sky_gold=('raw', ['#f2c043', '#d5c8b0', '#fff3b8']), raw_sky_gold_ore=('ore_round', ['#e6dcc8', '#f0b020', '#fff0a0'], None), stone_feather=('feather', ['#c8c4cc', '#8d8a96']), unfinished_coat=('halfcoat', ['#fbf7f0', '#e7b84a', '#6a8ac8']), silver_spoon=('spoon', ['#d4dae2', '#9aa4b4', '#ffffff']), vault_key_half=('brokenkey', ['#e7b84a', '#7ac8d8', '#fff0b8']), wind_stone=('windstone', ['#a8b8c8', '#f4fcff', '#ffffff']),
      bell_dust=('crushed', BELL), sky_gold=('ingot', SKYGOLD[:2]), sky_gold_sheet=('sheet', SKYGOLD), ringing_metal=('ingot', ['#dcd3b4', '#a97b3c']), marble_plate=('slab', ['#f0eaf0', '#a79bb5', '#ffffff']), sky_cloth=('folded', ['#cfe6f6', '#e7b84a', '#ffffff']), glow_thread=('thread', ['#8ff0e0', '#e7b84a']),
      coat_piece=('patch', ['#fbf7f0', '#e8e0d2', '#e7b84a']), harp_string=('strings', ['#e8f4ff', '#e7b84a', '#ffffff']), bell_polish=('tin', ['#f8e8d0', '#7ab0d8', '#f2a052']), vault_key=('key_vault', ['#f2c043', '#fff6d0', '#8a5a1a']), sky_wings=('wings', ['#fbf8f0', '#e8c860', '#dfeaf8']),
      bell_mold=('mold', ['#e8e2ec', '#a79bb5', '#ffffff']), molten_bell_metal=('bucket', ['#ff9a3a', '#8d949c', '#ffe08a']), bell_body=('bellshell', ['#b8863f', '#ffe28a', '#7e5826']), bell_beam=('beam', ['#e8dcc4', '#c3c8cc', '#e7b84a']), bell_rope=('bellrope', ['#8ff0e0', '#e7b84a', '#7c8fd0']), shiny_clapper=('clapper', ['#e0b050', '#fff0b8', '#ffffff']),
      sky_bell=('grandbell', ['#e8b440', '#f3ecdd', '#bfe8ff']), portal_key=('key_crown', ['#f3ecdd', '#ffd24a', '#4a2030']))

# --- 7 The Royal Palace: old gold, ruby, dark red, chalk white
world('empty_throne', '#d0a84c', '#6b2a3a', '#ff6a7a', ['#8a7140', '#c8283c', '#d4dae2', '#4a8ad8'], ['#f8f4ea', '#ff9a5c', '#9ae0d0', '#6a5ad8'], [('#b79a5b', '#ffe9a0'), ('#c8283c', '#ffb0b8'), ('#5aa8e8', '#e8f8ff')], '#8a3a4c', '#f4ecd4',
      rough_ruby=('rough', ['#c8283c', '#d8d0bc', '#ff9aa8']), rough_ruby_ore=('ore_gem', ['#c9bfa8', '#c8203a', '#ff9aa8'], None), coach_handle=('doorhandle', ['#e0b84a', '#6b2a3a', '#4a3020']), old_costume=('coat', ['#6b2a3a', '#f8f4ea', '#e0b84a']), coach_spring=('leafspring', ['#8d949c', '#e0b84a', '#ffffff']),
      sky_jewel=('jewel_round', ['#5ab4f0', '#e0b84a', '#ffffff']), road_jewel=('jewel_square', ['#e87a2c', '#e0b84a', '#ffffff']), night_jewel=('jewel_drop', ['#6a4ad0', '#e0b84a', '#ffffff']), kings_chalk=('chalk', ['#f8f6ee', '#6b2a3a', '#ffffff']),
      red_ribbon=('ribbon', ['#c8283c', '#f0a0a0', '#ffffff']), crushed_gold=('crushed', ['#a8905a', '#6f6a60', '#d6bd7e']), clean_gold=('nuggets', ['#d8b45c', '#8a7140', '#fff0b0']), gold_sheet=('sheet', ['#b79a5b', '#8a7140', '#ffe9a0']), white_fur=('fur', ['#fbf8f0', '#2b2a2d', '#ffffff']), crown_ruby=('ruby', ['#d8203c', '#8a1024', '#ffd0d8']),
      ruby_plate=('gemplate', ['#c8a654', '#d8203c', '#ffe9a0']), chalk_dust=('dust', ['#f4f1e8']), poppy_juice=('bucket', ['#5a7ae8', '#8d949c', '#c0d0ff']), royal_paint=('paint', ['#7a2fb8', '#e0b84a', '#e0a8ff']), helper_bell=('handbell', ['#f4f1e8', '#6b2a3a', '#7a2fb8']), smoked_perch=('fish', ['#a8703c', '#7a4a28', '#e0b070']),
      ghost_cloth=('folded', ['#9ae0d0', '#6b2a3a', '#ffffff']), sky_key=('key_cloud', ['#e0b84a', '#d8f0ff', '#2f6aa8']), road_key=('key_path', ['#e0b84a', '#ffe0b0', '#a84a1c']), night_key=('key_star', ['#e0b84a', '#e8e0ff', '#3a2a7a']),
      hard_glass=('glass', ['#f08a78', '#c04a5a', '#ffd070']), palace_silver=('ingot', ['#c9ced6', '#8d9299']), red_wax=('bucket', ['#c8283c', '#8d949c', '#ff9aa8']), royal_candle=('candle', ['#b8243a', '#e0b84a', '#ffb84a']),
      sky_point=('crownpoint', ['#e0b84a', '#5ab4f0', '#ffffff']), palace_clockwork=('works', ['#e0b84a', '#5a2030', '#d8203c']), road_point=('crownpoint', ['#e0b84a', '#e87a2c', '#c9ced6']), night_point=('crownpoint', ['#e0b84a', '#6a4ad0', '#b8243a']), crown_ring=('crownring', ['#e0b84a', '#c8283c', '#ffffff']), royal_cushion=('cushion', ['#a8243c', '#e0b84a', '#ffffff']),
      royal_crown=('crown', ['#e8bc48', '#a8243c', '#5ab4f0']), world_throne=('throne', ['#e0b84a', '#a8243c', '#8fd0ff']))

# --- the catch, drawn by fish_art
for i, c in {'firstmark:rope_eel': ['#b08a50', '#e6d2a0', '#6a4a28'], 'museum:early_herring': ['#9db9bd', '#eef4f2', '#d4b25a'], 'workshop:tack_pike': ['#aab6c1', '#eef5fb', '#2f65ad'], 'buried_sun:wick_eel': ['#e8dcc0', '#fff6e0', '#ff9a2a'], 'buried_sun:boiler_carp': ['#a8623a', '#d9a878', '#4b3a3a'],
             'last_migration:road_eel': ['#7d8590', '#d5dae0', '#3a3f48'], 'sleeping_kingdom:pillow_puffer': ['#e8eef4', '#ffffff', '#b8c4dc'], 'bone_orchard:rib_fish': ['#f1e6cf', '#ffffff', '#6a5240'], 'borrowed_moon:ballast_cod': ['#5c6672', '#b9c4ce', '#c89b3c'], 'borrowed_moon:kite_herring': ['#e23b3b', '#fbf5e4', '#4a78a8'],
             'seventh_expedition:trench_eel': ['#6e5a44', '#b8a07a', '#3a3230'], 'false_heaven:harp_ray': ['#d9b45a', '#fff3d0', '#ffffff'], 'empty_throne:tape_eel': ['#b5402f', '#e88a78', '#7a1f2b'], 'empty_throne:sealing_perch': ['#efe0c0', '#fff6e4', '#b5302f']}.items(): LOOK[i] = ('fish_' + i.split(':')[1], c)
add('borrowed_moon', loose_star=('starfish', ['#ffd86a', '#ffffff', '#fff6d0']))

# --- things that were there before and have a new name or a picture that did not say what they are
WHITE = '#ffffff'
add('firstmark', rut_hide=('hide', ['#7a5a40', '#a07c58', '#c8a884']), tallow=('pebble', ['#efe6c0', '#c8b880', WHITE]), waystone_chip=('core_path', ['#a8a296', '#e6f2ff', '#3f7ac0']), eel_pie=('pie', ['#d09a58', '#6a7a4a', '#c88a48']))
add('museum', late_thyme=('bunch', ['#5f7d55', '#8a6238', '#b79ac8']), paper_dust=('scrap', ['#f4f1e8', '#8fa0b0', '#d8cfba']), red_cord=('rope', ['#a8283a', '#b08d4c', '#d86a70']), clock_spring=('spring', ['#c09a50', '#6b5426', '#f6dfa0']), velvet_drape=('bolt', ['#8a1f2f', '#b08d4c', '#6b4a2c']),
    eighty_eighth_helm=('helmet', ['#8f979c', '#5f676c', '#c8332c']), stopped_minute=('core_clock', ['#b08d4c', '#fffbe8', '#4a8a94']), white_gloves=('glove', ['#f7f5ef', '#e4ddcc', '#b08d4c']))
add('workshop', tack_scrap=('tacks', ['#8f8a80', '#5f5a52', '#b8b0a0']), clay_lump=('pebble', ['#b5745a', '#d49a7c', WHITE]), kiln_coal=('crushed', ['#3a3432', '#e0762f', '#ffb45a']), twin_key=('windkey', ['#c99a3c', '#4b4f55', '#ffe8a8']), master_rivet=('core_gear', ['#8f9daa', '#fff0c0', '#d0642a']),
    spirit_level=('strap', ['#e8762c', '#f4ead0', '#c5d0d9']), two_cup_flask=('flask', ['#e0506a', '#c99a3c']))
add('buried_sun', raw_embersteel=('raw', ['#a8522c', '#3a3134', '#ffa04a']), sunwort=('grain', ['#ffcf5a', '#c89a3a', '#c4673a']), kings_crown=('crownpoint', ['#cfe8f2', '#5b8fb0', '#c89a4a']), solar_core=('core_sun', ['#8a4a34', '#fff6c0', '#f07a1a']), living_flame=('flame', ['#ff8a2a', '#ffd24a', '#fff0a0']), kings_seal=('ring', ['#c89a4a', '#a9cfe0']))
add('last_migration', barley=('grain', ['#d8b45a', '#a88a4a', '#a8442f']), brass_corner=('corner', ['#d0a044', '#6b4e20', '#ffe8a8']), hobnail=('nail', ['#8a9098', '#c8ccd4', WHITE]), milestone=('core_wheel', ['#b98b4e', '#fff0d0', '#a8442f']), treadwool=('wool', ['#b4b0a6', '#8f8c84', '#e0dcd0']), camp_pegs=('tent', ['#d8b888', '#8a6a42', '#a8442f']),
    rolled_bridge=('bolt', ['#c8a070', '#8a6a42', '#6a4a2a']), dobs_spoon=('spoon', ['#c8a878', '#a8442f', '#e8d0a8']))
add('sleeping_kingdom', lavender=('bunch', ['#6f9a68', '#f3d98b', '#a88ad8']), old_linen=('folded', ['#c8c0ae', '#8f8a80', '#a9a6a0']), black_horsehair=('twine', ['#2e2c3c', '#7a6a9a', '#5a5670']), bed_spring=('bigspring', ['#c99a3e', '#8a6a2a', '#e8c36a']), bell_clapper=('mallet', ['#c99a3e', '#5c4a3c', '#8d8aae']),
    wink=('core_dream', ['#cfcfe6', '#fff0b0', '#4a3f9a']), dream_lantern=('sunlamp', ['#cfcfe6', '#5a4ab0', '#f3d98b']), eider_feather=('plume', [WHITE, '#f3d98b', '#f3d98b']))
add('bone_orchard', raw_giantiron=('raw', ['#a3361f', '#cbbd9a', '#d8603a']), marrowfat_peas=('peas', ['#6f9a3c', '#a8d05a', '#f0ffc8']), giants_seed=('seeds', ['#f0e6c8', '#a8984a', WHITE]), worn_spade=('spade', ['#8a98a0', '#8b6e4a', '#a3482f']), cord_fibre=('twine', ['#7f8a4a', '#a98a63', '#c5cf8a']), wishbone=('core_bone', ['#e6dcc3', WHITE, '#a3361f']), robin_pin=('robin', ['#d8502f', '#8b6e4a', '#f0e6d0']))
add('borrowed_moon', dust_potato=('pebble', ['#cdbf9c', '#a08f6a', WHITE]), lunar_fragment=('core_moon', ['#5c6672', WHITE, '#5a86d0']), district_cord=('rope', ['#b0463c', '#e8c33b', '#e88a7a']), hawser=('rope', ['#d8cfae', '#5c6672', WHITE]), paperweight=('amulet', ['#c89b3c', '#5c6672', '#5a6a80']), clerks_cuff=('crownring', ['#3f9ac0', '#c89b3c', '#d8f4ff']), carp_pie=('pie', ['#d59a4e', '#5c6672', '#8c5a26']))
add('seventh_expedition', line_scale=('raw', ['#6fa0a8', '#4a6a72', '#e8762c']), waitwheat=('grain', ['#d8c06a', '#a99a4a', '#8fb1c9']), swatch_wool=('wool', ['#8fb1c9', '#e8762c', WHITE]), drumskin=('hide', ['#d9c79c', '#a98f60', '#fff0d0']), line_rivet=('tacks', ['#74787a', '#3a383d', '#c3c8cc']), slate_ear=('ear', ['#55626c', '#c8a8a0', '#f3f0e6']), hard_lesson=('core_war', ['#6f757b', '#ffd890', '#b0301c']),
    cracked_blank=('ingot', ['#e8683a', '#ffb060']), spare_hat=('hat', ['#3a3a42', '#d0a045', '#8a8a94']), fort_biscuit=('dough', ['#d8c39a', '#a98f60', '#b89a68']))
add('false_heaven', bell_metal_scrap=('raw', ['#a97b3c', '#e6dcc8', '#d2a35a']), stillwool=('wool', ['#fbf7f0', '#d8e4ec', WHITE]), damask_napkin=('folded', ['#fbfbff', '#b8433a', '#f3e0e0']), halo_wire=('crownring', ['#ffe9a8', '#e7b84a', WHITE]), great_clapper=('clapper', ['#7e5826', '#5b5560', '#a97b3c']), held_breath=('core_sky', ['#e7b84a', WHITE, '#6ab0d8']), frame_arm=('armplate', ['#5b5560', '#e7b84a', '#8a8494']), founders_pie=('pie', ['#e2b77a', '#f2802a', '#c98a4a']))
add('empty_throne', candle_wax=('pebble', ['#ece0c0', '#e8963c', WHITE]), chalk_cord=('chalk', ['#d0e4f4', '#2f5d8c', WHITE]), puppet_glove=('glove', ['#fbfaf4', '#6b2a3a', '#e0b84a']), silver_tray=('dish', ['#c9ced6', '#8d9299', WHITE]), lamp_wick=('wick', ['#ece0c0', '#7a6ae8', '#e8e0ff']), seal_of_office=('core_crown', ['#d0a84c', '#fff0b8', '#7a2038']))

# --- the two portals between the worlds
# Things only the plan defines. Without a line here the picture is guessed from the name.
add('workshop', beans_on_a_rung=('bowl', ['#a7cf62', '#e06a4a', '#d9b77e']))
add('buried_sun', slag_shard=('shard', ['#c98a4a', '#5a3a30']), moth_dust=('dust', ['#d8cdb4', '#8a7a9a']), rime_shard=('shard', ['#bfe6f2', '#ffffff']), brass_ring=('ring', ['#cfa55a', '#ffe08a']), embersteel=('ingot', ['#b0694a', '#ffb060']))
add('last_migration', kneeroot_root=('root', ['#c9b18a', '#8f7a55']), burr_hook=('hook', ['#7a5a3a', '#a07a50']), walking_stew=('bowl', ['#a8642f', '#d0a044', '#b98b4e']))
add('bone_orchard', pea_soup=('bowl', ['#8ea84e', '#efe6cf']), medlar_jam=('jar', ['#7a2f22', '#c0683f']))
add('borrowed_moon', bag_silk=('cloth', ['#dfe6ea', '#b4c4cf', WHITE]), fish_oil=('bottle', ['#d3b45a', '#8a6a2a', '#f1e2a0']), sewn_soil=('dust', ['#7a5638', '#5e4029', '#9a7a55']), staple_iron=('ingot', ['#5c6672', '#3d4550', '#93a0ae']))
add('seventh_expedition', proofsteel=('ingot', ['#c3c8cc', '#e8762c']), canteen_soup=('bowl', ['#b8703a', '#4b4f55']))
add('false_heaven', gold_thread=('thread', ['#f2c043', '#b07c1e', '#fff0b8']), street_bell=('bell', BELL), standing_rain=('bottle', ['#8fc4e8', WHITE, '#8fb8d2']), bell_metal=('ingot', BELL), marble_dust=('dust', ['#f3ecdd', '#d8cfbd', WHITE]))
add('empty_throne', dock_leaf=('leaf', ['#5f8a5a', '#8a4a5a']), livery_cloth=('cloth', ['#6b2a3a', '#b79a5b']), loose_string=('thread', ['#d8cdb4', '#8a7140']), gilt_lead=('ingot', ['#b79a5b', '#8a7140', '#6f7178']))
add('gate4', gate_socket=('keystone', ['#a09a92', '#d8b060', '#5ab4e8'], None), bones_key=('key_bone', ['#e6dcc3', '#ffffff', '#6a2a1c']), moon_key=('key_moon', ['#9aa8c0', '#fff6c8', '#28304a']), war_key=('key_war', ['#8d949a', '#ffb04a', '#5a1f18']))
add('gate5', sky_key=('key_sky', ['#e7b84a', '#ffffff', '#4a8ac0']))


# Pictures for blocks whose models others write: written to src/main/resources by `python3 tools/bridge_look.py files`
FILES = {f'{i}{k}': ('harvester', c, k[1:]) for i, c in (('museum:brass_harvester', BRASS[:2]), ('workshop:tack_harvester', TACK[:2])) for k in ('_side', '_top')}
FILES |= {i: ('plate', c, 'all') for i, c in (('firstmark:steel_sprinkler', STEEL[:2]), ('museum:brass_sprinkler', BRASS[:2]), ('workshop:tack_sprinkler', TACK[:2]))}
ITEM_FILES = ['firstmark:steel_watering_can', 'museum:brass_watering_can', 'workshop:tack_watering_can', 'museum:brass_tiller', 'workshop:tack_tiller', 'museum:brass_sickle', 'workshop:tack_sickle']


def files():
    import paint
    for i, im in [*((k.replace(':', '/textures/block/'), paint.block(l, c, 1)[s]) for k, (l, c, s) in FILES.items()), *((k.replace(':', '/textures/item/'), paint.item(*LOOK[k])) for k in ITEM_FILES)]:
        p = Path(__file__).resolve().parents[1] / f'src/main/resources/assets/{i}.png'; p.parent.mkdir(parents=True, exist_ok=True); im.save(p)


def wanted(all=False):
    """New ids of the plan with their names, all: the old ones too."""
    p = json.loads((Path(__file__).resolve().parents[1] / 'src/main/generated/wk/plan.json').read_text())
    return {r['id']: (r['name'], r.get('kind')) for w in [*p['worlds'].values(), *p['gates'].values()] for r in w['raws'] + w['items'] if (all or r['new'] or r.get('kind') == 'fish') and r['id'].split(':')[0] in {*p['worlds'], *p['gates']}}


def check():
    import paint
    want, old = wanted(), wanted(True); bad = [f'no look: {i}' for i in want if i not in LOOK] + [f'no ore block: {i}' for i, (_, k) in want.items() if k == 'ore' and i + '_ore' not in LOOK]
    bad += [f'not in the plan: {i}' for i in LOOK if i not in old and i.rsplit('_', 1)[0] not in old]
    bad += [f'unknown look: {i} {v[0]}' for i, v in LOOK.items() if v[0] not in (paint.SHAPES if len(v) == 2 else paint.LOOKS)]
    seen = {}
    for i, v in LOOK.items():
        if (k := (v[0], str(v[1]))) in seen: bad.append(f'same picture: {i} and {seen[k]}')
        seen[k] = i
    return bad


def sheet(ns):
    import paint, zlib
    from PIL import Image, ImageDraw
    want = wanted(True); mine = [(i, v) for i, v in LOOK.items() if i.startswith(ns + ':')]
    out = Image.new('RGBA', (1500, 104 * (-(-len(mine) // 14)) + 8), '#8b8b8b'); d = ImageDraw.Draw(out)
    for n, (i, v) in enumerate(mine):
        x, y = 8 + n % 14 * 106, 6 + n // 14 * 104
        if len(v) == 2: im = paint.item(*v)
        else: b = paint.block(v[0], v[1], zlib.crc32(i.encode()) % 100000, i.split(':')[1]); im = b.get('all') or b['side']
        im = im.resize((80, 80), 0); out.paste(im, (x, y), im); d.text((x - 4, y + 81), want.get(i, (i.split(':')[1],))[0][:18], fill='white')
    p = Path(__file__).resolve().parents[1] / f'build/look/plan_{ns}.png'; p.parent.mkdir(parents=True, exist_ok=True); out.convert('RGB').save(p); return p


if __name__ == '__main__':
    if sys.argv[1:] == ['files']: files(); sys.exit()
    bad = check(); print(len(LOOK), 'looks,', len(wanted()), 'wanted', *bad, sep='\n')
    for ns in sys.argv[1:] or sorted({i.split(':')[0] for i in LOOK}): print(sheet(ns))
    sys.exit(bool(bad))
