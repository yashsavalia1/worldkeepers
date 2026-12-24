"""The Bone Orchard: buried giants grow back from their bones, and remember with whatever has grown so far."""
from wk import *

BONE, BONE_D, BONE_L, MOSS, MOSS_D, OCHRE, RUST, SLATE, SOIL = '#e6dcc3', '#c2b592', '#f5efdf', '#6e7f3a', '#4c5a28', '#b98a4b', '#9c4a2f', '#4b5358', '#2a231d'
HUES = {'amber': ('#d99a3c', '#a86f22', '#ffd98a'), 'slate': ('#5b7f9c', '#3c5a75', '#cfe8ff'), 'rust': ('#a84a34', '#6f2a20', '#ffb48a')}

# --- world ------------------------------------------------------------------------------------------------------------
TREES = [sc('bone_tree', .55, 2), sc('bone_tree_gold', .55, 2), sc('bone_tree_green', .2, 1), sc('fruit_tree', .45, 1), sc('tall_bone_tree', .16, 1)]
world('bone_orchard', 'The Bone Orchard', act=2, subtitle='Whatever has grown so far, remembers', arrival='nursery', tint=BONE,
      gen=gen('hills', base=72, amp=24, rough=.45, scale=120, stone='marl', deep='deep_marl', fluid='water', level=57),
      sky=sky(day=True, fog='#f6d2a2', sky='#5f9fce', light=.12, clouds=False, fog_near=150, fog_far=520),
      gauge=gauge('growth', 'Growing', 0, 100, 0, colors=(SOIL, BONE, MOSS), text=('Feet', 'Ears', 'Eyes')),
      zones=[
          zone('nursery', 'The Nursery', ring(0, 150), 'grass_block', 'black_loam', amp=8, grass='#a3a24a', water='#7a9f96', particles='white_ash',
               scatter=[sc('seedling_bone', .7, 2), sc('fruit_tree', .16, 1), sc('bone_tree_gold', .16, 1), sc('rosemary', .8, 6), sc('garden_wall', .3, 1), sc('cabbage_row', .35, 1), sc('short_grass', 1, 24), sc('oxeye_daisy', .6, 6)],
               spawns=[sp('calfling', 8, (1, 2)), sp('robin', 10, (1, 3)), sp('headstone_snail', 4, 1), sp('marrow_grub', 6, (1, 2), night=True)]),
          zone('the_heap', 'The Heap', sector(222, 278), 'black_loam', 'black_loam', base=62, amp=7, grass='#4c5228', water='#3a3a22', particles='ash',
               scatter=[sc('heap_mushroom', .7, 2), sc('heap_cap', 1, 10), sc('steam_vent', .4, 1), sc('beetle_husk', .25, 1), sc('grave_moss', 1, 12), sc('brown_mushroom', .8, 6), sc('dead_rib', .35, 1), sc('fern', .8, 8)],
               spawns=[sp('puffcap', 9, (1, 2)), sp('marrow_grub', 9, (1, 3)), sp('bindweed', 5, 1), sp('mite', 6, (2, 4)), sp('wrong_bone', 3, 1)]),
          zone('the_furrow', 'The Furrow', sector(66, 124), 'grass_block', 'black_loam', base=70, amp=6, grass='#cfa94e', water='#8b8a6a',
               scatter=[sc('milestone', .3, 1), sc('dead_rib', .5, 1), sc('wheat_clump', .9, 5), sc('old_harness', .2, 1), sc('dead_bush', .6, 4), sc('tall_grass', .9, 10), sc('bone_tree', .25, 1)],
               spawns=[sp('root_boar', 9, (1, 2)), sp('ribwalker', 3, 1), sp('echo_heron', 7, 1), sp('pickbone', 5, (1, 2)), sp('robin', 4, (1, 3)), sp('wrong_bone', 4, 1, night=True)]),
          zone('the_shoulder', 'The Shoulder', sector(142, 200), 'grass_block', 'marl', base=78, amp=20, grass='#94933f', water='#7a8f86', particles='falling_spore_blossom',
               scatter=[sc('rib_arch', .4, 1), sc('vertebra_rock', .5, 1), sc('moss_carpet', .8, 10), sc('bone_tree', .6, 2), sc('seedling_bone', .5, 2), sc('rosemary', .5, 5), sc('fern', .8, 8)],
               spawns=[sp('wrong_bone', 8, (1, 2)), sp('skull_choir', 5, 1), sp('snapjaw', 5, 1), sp('ribwalker', 3, 1, night=True), sp('bindweed', 6, 1), sp('pickbone', 6, (1, 2)), sp('calfling', 4, 1), sp('headstone_snail', 3, 1)]),
          zone('standing_rows', 'The Standing Rows', None, 'grass_block', 'black_loam', grass='#b98a3c', water='#7a8f86', particles='white_ash',
               scatter=TREES + [sc('shin_post', .8, 2), sc('rib_arch', .35, 1), sc('hand_up', .12, 1), sc('leaf_litter', 1, 14), sc('grave_moss', .6, 6), sc('fern', .7, 6), sc('red_mushroom', .3, 2)],
               spawns=[sp('root_boar', 8, (1, 2)), sp('pickbone', 7, (1, 2)), sp('bindweed', 7, 1), sp('marrow_grub', 6, (1, 2)), sp('echo_heron', 3, 1), sp('snapjaw', 5, 1), sp('skull_choir', 4, 1), sp('ribwalker', 3, 1), sp('skull_bees', 4, 1), sp('robin', 5, 1), sp('wrong_bone', 5, 1, night=True)]),
      ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('marl', 'Marl', 'stone', ['#cbbd9a', '#b8a983', '#ddd1b2'], hard=1.2)
block('deep_marl', 'Deep Marl', 'stone', ['#8d8a7a', '#767566', '#a19d8b'], hard=2)
block('black_loam', 'Black Loam', 'dirt', [SOIL, '#1c1713', '#3b3128'], hard=.5)
block('weathered_bone', 'Weathered Bone', 'bone', [BONE, BONE_D, BONE_L], shape='set')
block('long_bone', 'Long Bone', 'bone', [BONE_L, BONE_D, BONE], shape='pillar')
block('mossy_vertebra', 'Mossy Vertebra', 'bone', ['#b7b384', MOSS, BONE_D], shape='pillar')
block('marl_brick', 'Marl Brick', 'bricks', [OCHRE, '#9a6f38', '#d2a868'], shape='set')
block('bone_shingle', 'Bone Shingle', 'roof_tiles', [SLATE, '#3a4146', '#66707a'], shape='set')
block('leaf_thatch', 'Leaf Thatch', 'scales', [RUST, '#7a3622', '#c0683f'], shape='set', sound='leaves', tool='axe', hard=.8)
block('ribwood', 'Ribwood Planks', 'planks', ['#a98a63', '#8b6e4a', '#c4a67d'], shape='set')
block('ribwood_log', 'Ribwood', 'log', ['#7d6547', '#5f4b33', '#c4a67d'])
block('tooth_tile', 'Tooth Tile', 'tiles', ['#efe7d2', '#d6cab0', '#fffaf0'], shape='set')
block('rust_leaves', 'Autumn Bone Leaves', 'leaves', [RUST, '#b9643a', '#7a3622'])
block('ember_leaves', 'Ember Bone Leaves', 'leaves', ['#d9702c', '#ee9440', '#a84c20'])
block('gold_leaves', 'Golden Bone Leaves', 'leaves', ['#e2aa36', '#f4cf6a', '#b57f22'])
block('amber_glass', 'Amber Glass', 'glass', ['#e8952c', '#ffc05a', '#b8651a'], light=4, sound='glass')
block('honey_glass', 'Honey Glass', 'glass', ['#f4cd5c', '#ffe9a0', '#c99a30'], light=4, sound='glass')
block('ember_glass', 'Ember Glass', 'glass', ['#c4482a', '#ee7a4a', '#8a2c18'], light=4, sound='glass')
block('giant_hide', "Giant's Hide", 'moss', ['#7d8f45', '#6a7a38', '#94a658'], shape='set', sound='moss')
block('giant_hide_pale', "Giant's Hide, Pale", 'moss', ['#a9b06a', '#93995a', '#c2c886'], sound='moss')
block('giant_cheek', "Giant's Cheek", 'moss', ['#c98f62', '#b87d54', '#dba67a'], sound='moss', use='cheek', text='Warm. It dents a little, and then it does not.')
block('heartwood', 'Heartwood', 'lamp', ['#ff9a3c', '#d9541e', '#ffd98a'], light=15, glow=True, text='Boom. A long wait. Boom.')
block('jaw_lantern', 'Jaw Lantern', 'bone', [BONE, BONE_D, '#ffb84a'], shape='prop', light=14, solid=False, hard=.5, model=[B((4, 4, 4), (8, 7, 8), BONE, 'bone'), B((5, 1, 4), (6, 3, 6), BONE_D, 'bone'), B((5, 6, 3.6), (2, 2, 1), '#ffb84a', glow=True), B((9, 6, 3.6), (2, 2, 1), '#ffb84a', glow=True), B((7, 11, 7), (2, 5, 2), '#7f6a49', 'wood')])
block('shin_fruit', 'Ripe Shin', 'bone', [BONE, BONE_D, MOSS], shape='prop', solid=False, hard=.2, drops='shin_seed', sound='bone', model=[B((7, 12, 7), (2, 4, 2), '#7d6547', 'wood'), B((6, 1, 6), (4, 3, 4), BONE_L, 'bone'), B((7, 3, 7), (2, 7, 2), BONE, 'bone'), B((6, 9, 6), (4, 3, 4), BONE_L, 'bone'), B((3, 13, 6), (5, 1, 4), '#93a552', 'plain')])
block('hand_fruit', 'Ripe Hand', 'bone', [BONE, BONE_D, MOSS], shape='prop', solid=False, hard=.2, drops='hand_seed', sound='bone', model=[B((7, 12, 7), (2, 4, 2), '#7d6547', 'wood'), B((5, 7, 6), (6, 5, 3), BONE_L, 'bone'), *[B((4 + i * 2.4, 2 + abs(i - 1.5), 6.5), (1.4, 6 - abs(i - 1.5), 1.6), BONE, 'bone') for i in range(4)], B((11, 8, 6.5), (3, 1.4, 1.6), BONE, 'bone')])
block('moss_leaves', 'Spring Bone Leaves', 'leaves', [MOSS, '#93a552', MOSS_D])
block('rib_lamp', 'Rib Lamp', 'lamp', ['#ffc873', '#e09a3e', BONE], light=15, glow=True, hard=.6)
block('giantiron_ore', 'Giantiron Ore', 'ore', ['#cbbd9a', '#a3361f', '#d8603a'], hard=3, ore=('raw_giantiron', 0, 95, 9))
block('giantiron_block', 'Giantiron Block', 'metal', ['#8f3a26', '#6d2919', '#bf6a4c'], shape='set', hard=4)
block('grave_moss', 'Grave Moss', 'moss', [MOSS, MOSS_D, '#93a552'], shape='carpet', hard=.1)
block('leaf_litter', 'Fallen Leaves', 'moss', [RUST, OCHRE, '#7a3622'], shape='carpet', hard=.1, sound='leaves')
block('rosemary', 'Rosemary', 'flower', ['#5f7a55', '#8a86c9', '#46603f'], text='Rosemary. For remembering, they say, and for lamb.')
block('heap_cap', 'Lamp Cap', 'flower', ['#d8c49a', '#e8894a', '#ffd38a'], light=6, glow=True)
block('bean_row', 'Beans on Poles', 'crop', ['#5e8a3c', '#c94f3d', '#a98a63'], shape='tall_plant')
block('quickbone', 'Quickbone', 'bone', ['#fbf6e8', '#d9e0b8', BONE], hard=.3, drops=None, text='It is already thinking of falling down.')
block('ribwork', 'Ribwork', 'vine', ['#e6dcc3', MOSS, BONE_D], climb=True, use='ribwork', text='')
block('bone_bed', 'Bone Bed', 'dirt', [SOIL, BONE, '#3b3128'], shape='prop', sound='gravel', tool='shovel', hard=1, use='bed',
      model=[B((0, 0, 0), (16, 9, 16), SOIL, 'spots'), B((0, 9, 0), (16, 2, 2), '#a98a63', 'wood'), B((0, 9, 14), (16, 2, 2), '#a98a63', 'wood'), B((0, 9, 2), (2, 2, 12), '#a98a63', 'wood'), B((14, 9, 2), (2, 2, 12), '#a98a63', 'wood'),
             B((7, 9, 7), (2, 6, 2), BONE, 'bone'), B((6, 14, 6), (4, 2, 4), BONE_L, 'bone')])
block('plant_label', 'Plant Label', 'planks', ['#c4a67d', BONE], shape='prop', sound='wood', tool='axe', hard=.5, solid=False, use='label',
      model=[B((7, 0, 7), (2, 9, 2), '#8b6e4a', 'wood'), B((2, 8, 6), (12, 6, 1), BONE_L, 'letters')])
block('lead_bell_block', 'The Lead Bell', 'metal', ['#6b6f76', '#4b4f57', '#8d9299'], shape='prop', sound='metal', hard=-1, use='lead_bell', drops=None,
      model=[B((7, 12, 7), (2, 4, 2), '#8b6e4a', 'wood'), B((4, 9, 4), (8, 4, 8), '#7a7f88', 'metal'), B((3, 4, 3), (10, 5, 10), '#6b6f76', 'metal'), B((2, 2, 2), (12, 2, 12), '#565a63', 'metal'), B((7, 0, 7), (2, 3, 2), '#3c3f46', 'metal')])
block('way_out', 'The Way Back to the Bed', 'bone', [BONE_L, '#fff7d6', BONE], light=13, glow=True, hard=-1, drops=None, use='way_out', text='')
for hue, (a, b, c) in HUES.items():
    n = {'amber': 'Market', 'slate': 'Crossroads', 'rust': 'Evening'}[hue]
    block(f'{hue}_memory', f'Remembered {n}', 'plaster', [a, b, c], shape='set', hard=-1, drops=None)
    block(f'{hue}_mark', f'Remembered {n}, Worn', 'bricks', [b, a, b], hard=-1, drops=None)
    block(f'{hue}_light', f'Remembered {n} Lamp', 'lamp', [c, a, '#fffbe8'], hard=-1, light=15, glow=True, drops=None)
block('white_door', 'A White Door', 'plaster', ['#fdfbf3', '#e9e4d4', '#ffffff'], light=9, glow=True, hard=-1, drops=None)
block('salted_soil', 'Salted Soil', 'sand', ['#e7e4da', '#cfcabb', '#ffffff'], hard=.5, text='White, dry, and perfectly tidy. Nothing will grow here on purpose.')

# --- materials --------------------------------------------------------------------------------------------------------
item('raw_giantiron', 'Raw Giantiron', 'shard', ['#a3361f', '#d8603a'], lore='Rust-red. This is a place where a giant bled.')
item('giantiron_ingot', 'Giantiron Ingot', 'ingot', ['#8f3a26', '#bf6a4c'], lore='Warm on the side nearest the ground.')
item('wishbone', 'Wishbone', 'bone', [BONE_L, OCHRE], lore='Two people pull. One gets the bigger half and has to do the wishing.')
item('milk_tooth', 'Milk Tooth', 'tooth', ['#ffffff', BONE], lore='You get one for looking properly. Giants keep theirs in a jar as well.')
item('marrow_fat', 'Marrow Fat', 'jar', ['#e8c77a', BONE], lore='Good for lamps, hinges and soup, in that order.')
item('cord_fibre', 'Cord Fibre', 'thread', ['#7f8a4a', '#a98a63'], lore='Bindweed, once it has given up.')
item('bright_button', 'Bright Button', 'button', ['#e0b23c', '#c94f3d'], lore='Somebody did up a coat with this.')
item('boar_tusk', 'Spade Tusk', 'tooth', [BONE, '#8b6e4a'], lore='It has dug up more family secrets than the priest.')
item('heap_spores', 'Heap Spores', 'dust', ['#b9643a', '#e8894a'], lore='Do not sneeze.')
item('slate_feather', 'Slate Feather', 'feather', [SLATE, '#8a98a0'], lore='If you drop it, it lands twice.')
item('grave_plaster', 'Grave Plaster', 'dust', ['#efe9da', '#cfc6b0'], lore='Ground marl. It takes the shape of whatever stood there.')
item('giants_seed', "A Giant's Seed", 'seed', [BONE, MOSS], lore='From a calfling that took root. It would like more room than this.', kind='curio')
item('orchard_graft', 'A Graft', 'leaf', [MOSS, BONE], lore="Somebody's hour, tied to a twig. It is not yours. That is the point.", kind='curio')

# Quickbone and garden tools
item('rib_seed', 'Rib Seed', 'seed', [BONE, '#8b6e4a'], use='rib', kind='tool', lore='Throw it at a gap. An arch grows, six paces long, for a minute. Boars get stuck in it.')
item('shin_seed', 'Shin Seed', 'seed', [BONE_L, MOSS], use='shin', kind='tool', lore='Grows under your feet, five paces high. Look down first and say goodbye.')
item('hand_seed', 'Hand Seed', 'seed', [BONE, RUST], use='hand', kind='tool', lore='A hand comes up and holds the nearest thing for three seconds. It means well.')
item('watering_can', 'Dented Watering Can', 'flask', ['#7a8f86', '#4b5358'], use='can', kind='tool', stack=1, lore='Use it on a bone bed. It never runs dry, only heavy.')
item('worn_spade', 'Worn Spade', 'tool', ['#8b6e4a', '#8a98a0'], kind='curio', stack=1, lore='Worn down on its left side. Medlar is right-handed. She does not know whose it was. Right-click a bed with it to dig up what you buried there.')
item('leaf_whistle', 'Leaf Whistle', 'whistle', [MOSS, BONE], use='whistle', kind='tool', stack=1, lore='Calls Long Tom. He comes up under you, politely, and takes you to the garden gate.')
item('shoulder_frame', 'Shoulder Frame', 'tool', ['#a98a63', '#7f8a4a'], use='frame', kind='tool', stack=1, lore='A carrying frame with foot-loops. Use it facing a wall of bone, moss or rock and go up.')

# Bones for beds, keepsakes, things of the story
item('jawbone', "Pippin's Jawbone", 'bone', [BONE, '#a98a63'], kind='key', lore='A small dog, forty-one years dead. Good boy. Put him in the little bed by the wall.')
item('ear_bone', "Bellwether's Ear Bone", 'horn', [BONE, SLATE], kind='key', lore='The size of a loaf. The Sexton had put it by for him.')
item('doorknob', 'Brass Doorknob', 'button', ['#d9a441', '#8b6e4a'], kind='curio', lore='A keepsake for a bed. The giant will keep an eye on its door.')
item('childs_shoe', "A Child's Shoe", 'boots', ['#a3563b', '#5f3a28'], kind='curio', lore='A keepsake for a bed. Left foot. The giant will watch where she stands.')
item('little_bell', 'Little Bell', 'bell', ['#e0c067', '#a37b2f'], kind='curio', lore='A keepsake for a bed. The giant will listen near the bell.')
item('burnt_pan', 'The Good Pan, Burnt', 'bowl', ['#2d2a28', '#5a514a'], kind='key', lore='She could not reach it, so she stood on the crate, on a book.')
item('childs_drawing', 'A Drawing', 'ticket', [BONE_L, '#c94f3d'], kind='key', lore='Nine children and a table. Two big chairs with nobody on them. She has drawn the dust.')
item('second_cup', 'The Second Cup', 'cup', ['#c9b48a', '#7a8f86'], kind='curio', lore='The handle is on the left.')
item('snowdrop_ribbon', 'A White Ribbon', 'cloth', ['#ffffff', '#dfe7ea'], kind='curio', lore='She left it where the big girl would find it.')
item('boot_heel', 'A Boot Heel, Stamped V', 'boots', ['#4a3b30', '#8a98a0'], kind='curio', lore='Found in the Split. It is exactly as old as the orchard. Somebody will know what V stands for.')
item('heel_lake', 'Drawing of a Lake', 'map', [BONE_L, '#5b7f9c'], kind='curio', lore='A lake in the shape of a heel, and a tower going up beside it. Titled: a place somebody would know.')
item('lead_bell', 'The Lead Bell', 'bell', ['#6b6f76', '#4b4f57'], kind='curio', use='ring_lead', stack=1, lore="From Bellwether's harness. Ring it and somebody very large thinks: this way.")
item('marls_count', "Marl's Count", 'tag', [BONE, RUST], kind='key', lore='3,112. He did not round it.')
item('old_twine', 'Old Twine', 'cord', ['#a98a63', '#7f6a49'], kind='curio', lore='Old twine, knotted at even lengths.')
item('salt_letter', 'A Letter from a Smith', 'letter', [BONE_L, SLATE], kind='letter', lore='To whoever is gardening. Every shelf in my smithy fell down on Thursday evening, all at once, towards you. I have put them up again. I would like to know if I should bother. Yours, with a hammer.')
item('frost_notes', "Frost's Notebook", 'book', ['#8fa3ad', BONE], kind='letter', lore='Ninety people went in. Ninety people say how it began. Pump, lamps, a crack, the ropes. Then: and then we left. I have ninety beginnings and I am seventeen.')
item('sitters_card', "A Sitter's Card", 'ticket', [BONE_L, RUST], kind='letter', lore='In: Sunday. Out: soon. In: Sunday. Out: soon. In: Sunday. The word soon has been stamped, because it was used so often.')
item('nearly_note', 'The Ninety-First Ending', 'letter', [BONE_L, MOSS], kind='letter', lore='I stayed until the child asked him. Then I ran as well. He was only at two thousand and something. I have been too ashamed to tell the boy with the notebook. W.')
item('tread_cast', 'The Tread Cast', 'letter', ['#efe9da', '#b8a983'], kind='letter', stack=1, lore='TESTIMONY. A plaster cast of a crossroads. Eight great treads, all going one way. Small shoes of many makes around them, coming back. A few pairs stand at a threshold with the toes pointing in. On the back, in chalk: 3,112 came down. Eight went in.')

# --- food, recipes, loot ----------------------------------------------------------------------------------------------
food('marrowfat_peas', 'Marrowfat Peas', 'seed', ['#8ea84e', '#c5cf8a'], hunger=2, sat=.4)
food('medlars', 'Medlars', 'fruit', ['#8b5a34', '#5f3a24'], hunger=3, sat=.3, lore='You eat them rotten. Not before. Medlar will check.')
food('pea_soup', 'Pea Soup with Marrow', 'bowl', ['#8ea84e', BONE], hunger=9, sat=1.0, effects=[('regeneration', 20, 0)], lore='Better when somebody else is at the table.')
food('rosemary_loaf', 'Rosemary Loaf', 'bread', ['#c79a5b', '#5f7a55'], hunger=7, sat=.9, effects=[('night_vision', 90, 0), ('luck', 90, 0)], lore='You notice more with your mouth full.')
food('medlar_jam', 'Medlar Jam', 'jar', ['#7a2f22', '#c0683f'], hunger=4, sat=.6, effects=[('absorption', 120, 1)], lore='Only from rotten fruit. Some things have to be finished first.')
food('skull_honey', 'Skull Honey', 'jar', ['#e8a63c', '#ffd98a'], hunger=4, sat=.8, effects=[('speed', 40, 0), ('resistance', 20, 0)], lore="Tastes of somebody's kitchen. Never the same one.")
food('burnt_porridge', "Teasel's Porridge", 'bowl', ['#6b5846', '#3a2f26'], hunger=5, sat=.5, effects=[('strength', 45, 0)], lore='Black at the bottom. Say thank you.')

recipe('giantiron_ingot', 1, 'raw_giantiron*1', at='cook')
recipe('giantiron_block', 1, 'giantiron_ingot*9')
recipe('rib_seed', 6, 'bone*1', 'bone_meal*2')
recipe('shin_seed', 6, 'bone*1', 'bone_meal*1', 'stick*1')
recipe('hand_seed', 4, 'bone*1', 'bone_meal*1', 'cord_fibre*1')
recipe('bone_bed', 1, 'black_loam*4', 'ribwood*2', 'bone*1')
recipe('plant_label', 2, 'ribwood*1', 'stick*1')
recipe('ribwork', 6, 'stick*4', 'cord_fibre*1', 'bone*1')
recipe('ribwood', 4, 'ribwood_log*1')
recipe('weathered_bone', 4, 'bone_block*1', 'bone_meal*2')
recipe('long_bone', 2, 'weathered_bone*2')
recipe('mossy_vertebra', 2, 'weathered_bone*2', 'grave_moss*1')
recipe('marl_brick', 4, 'marl*4')
recipe('bone_shingle', 4, 'marl*3', 'bone_meal*1')
recipe('leaf_thatch', 4, 'rust_leaves*4')
recipe('tooth_tile', 4, 'weathered_bone*4')
recipe('rib_lamp', 2, 'weathered_bone*2', 'marrow_fat*1', 'torch*1')
recipe('grave_plaster', 4, 'marl*1', 'bone_meal*1')
recipe('leaf_whistle', 1, 'moss_leaves*2', 'bone*1', 'cord_fibre*2')
recipe('shoulder_frame', 1, 'ribwood*4', 'cord_fibre*4', 'giantiron_ingot*1')
recipe('pea_soup', 2, 'marrowfat_peas*3', 'marrow_fat*1', 'bowl*2', at='cook')
recipe('rosemary_loaf', 2, 'wheat*3', 'rosemary*2', at='cook')
recipe('medlar_jam', 2, 'medlars*4', 'sugar*1', at='cook')

SEEDS = [('rib_seed', 2, 5, .8), ('shin_seed', 2, 5, .8), ('hand_seed', 2, 4, .6)]
loot('grave', SEEDS + [('bone', 2, 6, 1), ('bright_button', 1, 4, .7), ('raw_giantiron', 2, 5, .6), ('milk_tooth', 1, 1, .08), ('little_bell', 1, 1, .15), ('small_row', 1, 1, .3)])
loot('shed', SEEDS + [('marrowfat_peas', 2, 6, .9), ('medlars', 2, 5, .6), ('cord_fibre', 1, 4, .7), ('bone_meal', 3, 8, .9), ('bone_bed', 1, 1, .4), ('plant_label', 1, 2, .3), ('small_row', 1, 1, .25)])
loot('pond', [('childs_shoe', 1, 1, .5), ('doorknob', 1, 1, .4), ('bright_button', 1, 5, .8), ('cod', 1, 3, .7), ('raw_giantiron', 1, 4, .5), ('small_row', 1, 1, .5)])
loot('skull', [('skull_honey', 1, 3, .9), ('marrow_fat', 2, 4, .8), ('wishbone', 1, 1, .06), ('giantiron_ingot', 2, 5, .6), ('milk_tooth', 1, 1, .15), ('small_row', 1, 1, .5)])
loot('pantry', [('pea_soup', 1, 2, .8), ('rosemary_loaf', 1, 2, .8), ('medlar_jam', 1, 1, .5), ('burnt_porridge', 1, 1, .6), ('marrowfat_peas', 3, 8, 1)])
loot('nest', [('bright_button', 3, 9, 1), ('doorknob', 1, 1, .5), ('little_bell', 1, 1, .5), ('childs_shoe', 1, 1, .4), ('gold_nugget', 3, 9, .8), ('small_row', 1, 2, .8)])
loot('sexton_store', [('wishbone', 1, 1, .3), ('giantiron_ingot', 3, 6, 1), ('bone', 6, 12, 1), ('grave_plaster', 2, 4, 1), ('medlar_jam', 1, 2, .7)])

# --- gear -------------------------------------------------------------------------------------------------------------
family('ossuary', 'Ossuary', 'bone', [BONE, OCHRE, RUST], metal='giantiron_ingot', boss='wishbone', puzzle='milk_tooth',
       text='Remembers the last creature it killed and can bring back one gesture of it, in bone. The memory is used up when it plays.',
       sword='Ossuary Greatsword', bow='Ossuary Bow', staff='Ossuary Staff', daggers='Ossuary Daggers', hammer='Ossuary Hammer', catalyst='Ossuary Catalyst', alt={'sword': 'greatsword'})
armour('gravedigger', "Gravedigger's Set", [BONE, '#6b5846', MOSS], heavy='Rib Harness', medium='Barrow Coat', light="Gardener's Smock", effect='rooted',
       text='Stand still for two seconds and roots hold you: you cannot be pushed, take less, and hit harder with the next blow.')
accessory('robin_pin', 'Robin Pin', 'pin', ['#c94f3d', '#8b6e4a'], effect='robin', text='Chirps near buried things. The nearer, the prouder.')
accessory('knucklebones', 'Knucklebones', 'bone', [BONE, RUST], effect='knucklebones', text='Rolls by itself each morning. Two of the six faces are good, three are fine, one is a bone.')
accessory('half_wishbone', 'Half a Wishbone', 'charm', [BONE_L, OCHRE], effect='half_wishbone', slot='amulet', text='When you are badly hurt it pulls towards the others, who feel where you are, and it holds you together for a moment.')

# --- creatures --------------------------------------------------------------------------------------------------------
WHITE, INK, FUR, GRUB = '#f7f3e6', '#1b1a1d', '#5a4030', '#efe2c0'


def legs(points, size, colour, pattern='plain', pre='leg'):
    """Legs that hang from their joint down to the ground."""
    w = size
    return [P(f'{pre}{i}', (x, y, z), [B((-w / 2, -y, -w / 2), (w, y, w), colour, pattern)], role='leg') for i, (x, y, z) in enumerate(points)]


def bindweed():
    p = [P('body', (0, 13, 0), [B((-6, -5, -6), (12, 12, 12), MOSS_D, 'stripes'), B((-9, -1, -3), (18, 4, 6), MOSS, 'cloth'), B((-3, 1, -9), (6, 4, 18), '#7f9440', 'cloth'), B((-3, 6, -7), (3, 2, 1), '#fff3b0', 'eyes', glow=True), B((1, 6, -7), (3, 2, 1), '#fff3b0', 'eyes', glow=True)], role='body')]
    p += legs([(-6, 10, -6), (6, 10, -6), (-6, 10, 6), (6, 10, 6)], 3, MOSS, 'stripes')
    for i, (x, z, h) in enumerate(((-5, 2, 9), (5, 3, 6), (0, -2, 13))):
        p.append(P(f'trumpet{i}', (x, 18, z), [B((-1, 0, -1), (2, h, 2), MOSS), B((-3, h, -3), (6, 3, 6), WHITE, 'cloth'), B((-5, h + 3, -5), (10, 2, 10), '#ffffff', 'cloth'), B((-1, h + 4, -1), (2, 3, 2), '#e8c45a')], role='sway'))
    return p


def grub(c=GRUB, n=5, w=13):
    p = [P('head', (0, 7, -n * 3), [B((-5, -5, -7), (10, 10, 7), '#7a4526', 'skin'), B((-4, -5, -10), (3, 3, 4), '#3a2114'), B((1, -5, -10), (3, 3, 4), '#3a2114'), B((-4, 1, -8), (2, 2, 1), INK), B((2, 1, -8), (2, 2, 1), INK)], role='head')]
    for i in range(n):
        s = w - abs(i - n // 2) * 2; p.append(P(f'ring{i}', (0, 0, -n * 3 + i * 6.5), [B((-s / 2, 0, 0), (s, s, 7), c if i % 2 else '#dccb9f', 'skin')], role='bob'))
    return p


def pickbone():
    return [P('body', (0, 17, 0), [B((-4, -4, -6), (8, 8, 12), INK, 'feathers'), B((-4.5, -4.5, -5), (9, 5, 6), WHITE, 'feathers')], role='body'),
            P('head', (0, 22, -6), [B((-3, -1, -5), (6, 6, 6), INK, 'feathers'), B((-1.5, 0, -14), (3, 3, 9), BONE, 'bone'), B((-1, -3, -14), (2, 4, 2), BONE, 'bone'), B((-3.4, 2, -4), (1, 2, 2), '#ffcf3f', glow=True), B((2.4, 2, -4), (1, 2, 2), '#ffcf3f', glow=True)], role='head'),
            P('wing_l', (4, 20, -2), [B((0, -1, -3), (13, 1, 9), INK, 'feathers'), B((9, -1.2, -2), (5, 1, 7), '#2f5f7a', 'feathers')], role='wing'), P('wing_r', (-4, 20, -2), [B((-13, -1, -3), (13, 1, 9), INK, 'feathers'), B((-14, -1.2, -2), (5, 1, 7), '#2f5f7a', 'feathers')], role='wing'),
            P('tail', (0, 18, 6), [B((-2, -1, 0), (4, 1, 14), '#2f5f7a', 'feathers')], role='tail')] + legs([(-2, 14, 0), (2, 14, 0)], 1.5, '#8b6e4a')


def boar(helmet=False):
    p = [P('body', (0, 14, 0), [B((-8, -5, -11), (16, 14, 23), FUR, 'fur'), B((-3, 8, -9), (6, 4, 20), MOSS_D, 'fur'), B((-5, 9, 4), (10, 2, 6), '#3b3128', 'fur')], role='body'),
         P('head', (0, 15, -11), [B((-6, -6, -9), (12, 11, 9), '#6b4c38', 'fur'), B((-4, -6, -14), (8, 6, 5), '#8b6250', 'skin'), B((-7, 1, -10), (14, 5, 4), BONE, 'bone'), B((-10, -8, -15), (4, 9, 2), BONE_L, 'bone'), B((6, -8, -15), (4, 9, 2), BONE_L, 'bone'), B((-5, -1, -9.6), (2, 2, 1), '#ff7a3a', glow=True), B((3, -1, -9.6), (2, 2, 1), '#ff7a3a', glow=True)], role='head'),
         P('tail', (0, 18, 12), [B((-1, -6, 0), (2, 7, 2), FUR)], role='tail')] + legs([(-5, 9, -7), (5, 9, -7), (-5, 9, 8), (5, 9, 8)], 4, '#4a3426', 'fur')
    if helmet:
        ribs = [B((s * (11 + i % 2), -9, -14 + i * 5), (2, 17, 2), BONE, 'bone') for i in range(4) for s in (-1, .82)] + [B((-11, 7, -14 + i * 5), (22, 2, 2), BONE, 'bone') for i in range(4)] + [B((-2, 8, -16), (4, 3, 22), BONE_D, 'bone')]
        p.append(P('helmet', (0, 16, -11), ribs, parent='head'))
    return p


def puffcap(cap=RUST):
    return [P('body', (0, 6, 0), [B((-4, 0, -4), (8, 11, 8), '#e2d3b0', 'skin'), B((-3, 5, -4.4), (2, 2, 1), INK), B((1, 5, -4.4), (2, 2, 1), INK), B((-1, 2, -4.4), (2, 1, 1), '#6b3a2a')], role='body'),
            P('cap', (0, 15, 0), [B((-11, 0, -11), (22, 5, 22), cap, 'spots'), B((-8, 5, -8), (16, 4, 16), cap, 'spots'), B((-4, 9, -4), (8, 2, 8), '#c0683f', 'spots'), B((-9, -1, -9), (18, 1, 18), '#ffd38a', 'stripes', glow=True)], role='bob')] + legs([(-2.5, 7, 0), (2.5, 7, 0)], 3, '#cdbb92')


def heron():
    return [P('body', (0, 38, 0), [B((-5, -4, -8), (10, 10, 18), SLATE, 'feathers'), B((-3, -6, 4), (6, 5, 14), '#3a4146', 'feathers'), B((-5.5, 2, -6), (11, 5, 13), '#66747c', 'feathers')], role='body'),
            P('neck', (0, 43, -7), [B((-2, 0, -4), (4, 9, 4), '#8a98a0', 'feathers'), B((-2, 8, -1), (4, 9, 4), '#8a98a0', 'feathers')], role='sway'),
            P('head', (0, 60, -7), [B((-3, -1, -5), (6, 6, 9), '#c9d2d6', 'feathers'), B((-1, 0, -21), (2, 3, 16), OCHRE), B((-1, 4, 2), (2, 2, 12), INK, 'feathers'), B((-3.4, 2, -3), (1, 2, 2), '#ffe27a', glow=True), B((2.4, 2, -3), (1, 2, 2), '#ffe27a', glow=True)], role='head'),
            P('folded', (2, 32, 2), [B((-1, -10, -1), (2, 10, 2), OCHRE), B((-1, -11, -8), (2, 2, 8), OCHRE)], role='sway')] + legs([(-1, 34, 0)], 2, OCHRE)


def wrong_bone():
    b = lambda o, s, c=BONE: B(o, s, c, 'bone')
    return [P('body', (0, 14, 0), [b((-2, 0, -2), (4, 13, 4)), b((-7, 2, -3), (14, 2, 6)), b((-6, 6, -3), (12, 2, 6)), b((-8, 10, -3), (16, 2, 6))], role='body'),
            P('skull', (-7, 12, 0), [b((-8, -6, -4), (8, 8, 8)), B((-7, -3, -4.5), (2, 2, 1), INK), B((-3, -3, -4.5), (2, 2, 1), INK), B((-7, -6, -5), (6, 1, 2), INK)], role='bob'),
            P('arm_top', (0, 27, 0), [b((-1.5, 0, -1.5), (3, 14, 3)), b((-4, 14, -1), (2, 5, 2)), b((-1, 14, -1), (2, 6, 2)), b((2, 14, -1), (2, 5, 2))], role='sway'),
            P('red', (8, 24, 0), [B((-1.5, -11, -1.5), (4, 13, 4), '#e0392b', 'bone', glow=True)], role='arm'), P('foot_hand', (7, 14, 1), [b((-1, -4, -6), (3, 3, 10))], role='bob')] + legs([(-3, 14, 0), (4, 14, 0)], 3, BONE_D, 'bone')


def hollow():
    c, e = '#15131a', '#3a3542'
    return [P('body', (0, 12, 0), [B((-4, 0, -2), (8, 12, 4), c), B((-5, 1, 1.6), (10, 13, 1), e, 'cloth')], role='body'), P('head', (0, 24, 0), [B((-4, 0, -4), (8, 8, 8), c), B((-5, -1, 3), (10, 10, 1), e, 'cloth')], role='head'),
            P('arm_l', (6, 23, 0), [B((-2, -16, -2), (4, 16, 4), c)], role='arm'), P('arm_r', (-6, 23, 0), [B((-2, -16, -2), (4, 16, 4), c)], role='arm')] + legs([(-2, 12, 0), (2, 12, 0)], 4, c)


def snail():
    return [P('body', (0, 0, 0), [B((-3, 0, -9), (6, 4, 20), '#a99a6a', 'skin')], role='body'), P('head', (0, 4, -8), [B((-2.5, -1, -4), (5, 5, 5), '#b8a978', 'skin'), B((-2, 4, -3), (1, 5, 1), '#a99a6a'), B((1, 4, -3), (1, 5, 1), '#a99a6a'), B((-2.5, 8, -3.5), (2, 2, 2), INK), B((.5, 8, -3.5), (2, 2, 2), INK)], role='head'),
            P('stone', (0, 4, 3), [B((-6, 0, -2), (12, 14, 4), '#8d8f8a', 'stone'), B((-4, 14, -2), (8, 2, 4), '#8d8f8a', 'stone'), B((-4, 5, -2.6), (8, 6, 1), '#6f726d', 'letters'), B((-6.4, 0, -2.4), (5, 4, 5), MOSS, 'fur')], role='sway')]


def calfling():
    return [P('body', (0, 7, 0), [B((-4, 0, -3), (8, 7, 6), BONE, 'bone'), B((-4.4, 4, -3.4), (9, 4, 7), MOSS, 'fur')], role='body'), P('head', (0, 14, -1), [B((-4, 0, -4), (8, 7, 7), BONE_L, 'face:calm'), B((-4.4, 5, -4.4), (9, 3, 8), MOSS, 'fur'), B((-.5, 8, -1), (1, 5, 1), '#7d6547'), B((0, 11, -1), (5, 1, 3), '#93a552'), B((-5, 12, -1), (5, 1, 3), '#93a552')], role='head'),
            P('arm_l', (5, 13, 0), [B((-1, -8, -1.5), (3, 8, 3), BONE, 'bone')], role='arm'), P('arm_r', (-5, 13, 0), [B((-2, -8, -1.5), (3, 8, 3), BONE, 'bone')], role='arm'),
            P('foot_l', (3, 7, 0), [B((-2, -7, -2), (4, 7, 4), BONE, 'bone'), B((-3, -7, -6), (6, 3, 8), BONE_D, 'bone')], role='leg'), P('foot_r', (-3, 7, 0), [B((-2, -7, -2), (4, 7, 4), BONE, 'bone'), B((-3, -7, -6), (6, 3, 8), BONE_D, 'bone')], role='leg')]


def robin():
    return [P('body', (0, 4, 0), [B((-2.5, 0, -3), (5, 5, 6), '#8b6e4a', 'feathers'), B((-2.8, .4, -3.4), (5.6, 4, 2), '#d8502f', 'feathers')], role='body'), P('head', (0, 8, -2), [B((-2, 0, -2), (4, 4, 4), '#d8502f', 'feathers'), B((-2.2, 2, -1.6), (4.4, 2.2, 4), '#8b6e4a', 'feathers'), B((-.5, 1, -4), (1, 1, 2), '#3a2a1c')], role='head'),
            P('wing_l', (2.5, 8, 0), [B((0, -1, -2), (5, 1, 4), '#6b5236', 'feathers')], role='wing'), P('wing_r', (-2.5, 8, 0), [B((-5, -1, -2), (5, 1, 4), '#6b5236', 'feathers')], role='wing'), P('tail', (0, 7, 3), [B((-1, 0, 0), (2, 1, 4), '#6b5236')], role='tail')] + legs([(-1, 4, 0), (1, 4, 0)], .8, '#3a2a1c')


def skull_bees():
    p = [P('skull', (0, 12, 0), [B((-5, 0, -5), (10, 9, 10), BONE, 'bone'), B((-3.5, -3, -5), (7, 3, 7), BONE_D, 'bone'), B((-3.5, 3, -5.5), (3, 3, 1), '#ffb84a', glow=True), B((.5, 3, -5.5), (3, 3, 1), '#ffb84a', glow=True), B((-3, -4, -1), (3, 4, 3), '#e8a63c', 'plain')], role='bob')]
    for i, (x, y, z) in enumerate(((-9, 14, -4), (9, 18, 2), (3, 24, 7), (-6, 21, 6), (7, 11, -8))):
        p.append(P(f'bee{i}', (0, y, 0), [B((x - 1.5, 0, z - 2), (3, 3, 4), '#e8b23c', 'stripes'), B((x - 3, 3, z - 1), (6, .5, 2), '#ffffff')], role='spin'))
    return p


def mite(): return [P('body', (0, 3, 0), [B((-3, 0, -3), (6, 4, 7), '#d8702f', 'skin'), B((-2, 1, -5), (4, 2, 2), INK)], role='body')] + legs([(-4, 3, -2), (4, 3, -2), (-4, 3, 1), (4, 3, 1), (-4, 3, 4), (4, 3, 4)], 1, INK)


def tooth_queen():
    molar = [P('body', (0, 16, 0), [B((-15, 0, -13), (30, 18, 26), '#efe5c8', 'bone'), B((-15, 18, -13), (9, 6, 9), '#f7efd8', 'bone'), B((6, 18, -13), (9, 6, 9), '#f7efd8', 'bone'), B((-15, 18, 4), (9, 6, 9), '#f7efd8', 'bone'), B((6, 18, 4), (9, 6, 9), '#f7efd8', 'bone'), B((-7, 4, -13.6), (12, 10, 1), '#4a2d18', 'spots'), B((-6, 18, -6), (12, 3, 12), '#3a2114', 'spots')], role='body'),
             P('queen', (0, 36, 0), [B((-6, -4, -6), (12, 12, 12), GRUB, 'skin'), B((-5, 8, -5), (10, 9, 10), '#dccb9f', 'skin'), B((-6, 16, -9), (12, 9, 11), '#7a4526', 'skin'), B((-5, 15, -14), (3, 4, 6), '#3a2114'), B((2, 15, -14), (3, 4, 6), '#3a2114'), B((-4, 21, -9.6), (3, 3, 1), '#ffcf3f', glow=True), B((1, 21, -9.6), (3, 3, 1), '#ffcf3f', glow=True), B((-5, 25, -5), (2, 6, 2), OCHRE), B((-1, 25, -5), (2, 8, 2), OCHRE), B((3, 25, -5), (2, 6, 2), OCHRE)], role='sway')]
    return molar + legs([(-10, 17, -8), (10, 17, -8), (-10, 17, 8), (10, 17, 8)], 7, '#d9cba5', 'bone')


def finger():
    j = lambda y, h, w: B((-w / 2, y, -w / 2), (w, h, w), BONE, 'bone')
    return [P('body', (0, 0, 0), [j(0, 18, 15), B((-9, 16, -9), (18, 5, 18), BONE_D, 'bone'), B((-8, 2, 5), (16, 9, 4), MOSS, 'fur')], role='body'), P('middle', (0, 20, 0), [j(0, 17, 13), B((-8, 15, -8), (16, 5, 16), BONE_D, 'bone')], role='sway'),
            P('tip', (0, 39, 0), [j(0, 14, 11), B((-5, 3, -7), (10, 13, 2), '#cfa97a', 'bone'), B((-4, 14, -4), (8, 2, 8), BONE_L, 'bone')], parent='middle', role='sway')]


def sexton():
    p = [P('body', (0, 13, 0), [B((-13, -6, -8), (26, 15, 34), '#17151a', 'metal'), B((-13.6, -5, -3), (27.2, 14.6, 7), '#e8862c', 'spots'), B((-13.6, -5, 12), (27.2, 14.6, 7), '#e8862c', 'spots'), B((-10, 9, -5), (20, 3, 28), '#232027', 'metal'), B((-10, -5, 26), (20, 10, 7), '#2a262e', 'fur')], role='body'),
         P('neck', (0, 15, -8), [B((-12, -5, -10), (24, 13, 10), '#211d24', 'fur'), B((-9, 8, -9), (18, 2, 8), '#e8c45a', 'fur')], role='body'),
         P('head', (0, 13, -18), [B((-7, -5, -9), (14, 11, 10), '#17151a', 'metal'), B((-7, -6, -14), (4, 5, 6), '#3a2114'), B((3, -6, -14), (4, 5, 6), '#3a2114'), B((-7.6, 1, -7), (2, 4, 4), '#ffd98a', glow=True), B((5.6, 1, -7), (2, 4, 4), '#ffd98a', glow=True)], role='head')]
    for s in (-1, 1):
        p.append(P(f'feeler{s + 1}', (s * 4, 19, -26), [B((-1, 0, -8), (2, 2, 9), '#3a2114'), B((-2.5, -1, -14), (5, 4, 6), '#e8862c', 'fur')], role='sway'))
        for i, z in enumerate((-12, 4, 18)): p.append(P(f'leg{s + 1}{i}', (s * 12, 12, z), [B((0 if s > 0 else -11, -2, -2), (11, 4, 4), '#211d24', 'metal'), B((s * 10 - 2, -12, -2), (4, 11, 4), '#3a2114', 'metal')], role='leg'))
    return p


def bellwether():
    b, m = lambda o, s, c=BONE: B(o, s, c, 'bone'), lambda o, s: B(o, s, MOSS, 'fur')
    p = [P(f'leg{i}', (x, 40, 0), [b((-5, -20, -5), (10, 20, 10)), b((-6, -23, -6), (12, 6, 12), BONE_D), b((-4, -36, -4), (8, 14, 8)), m((-5, -14, -5.5), (10, 8, 3)), b((-7, -40, -12), (14, 6, 20)), B((-5.5, -34, -5), (11, 5, 10), RUST, 'fur')], role='leg') for i, x in enumerate((-11, 11))]
    p += [P('hips', (0, 40, 0), [b((-16, -3, -7), (32, 9, 14), BONE_D), m((-17, 3, -8), (34, 4, 16))], role='body'),
          P('spine', (0, 48, 0), [b((-4, 0, 3), (8, 34, 7)), *[b((-17, 5 + i * 7, -9), (34, 3, 3)) for i in range(4)], *[b((s, 5 + i * 7, -9), (3, 3, 18)) for i in range(4) for s in (-18, 15)], b((-2, 4, -10), (4, 26, 3), BONE_L), B((-7, 10, -4), (14, 14, 8), '#e8a63c', 'glow', glow=True), m((-19, 30, -9), (38, 5, 19))], role='sway'),
          P('head', (0, 84, 0), [b((-9, 0, -10), (18, 9, 18)), b((-7, -4, -10), (14, 5, 14), BONE_D), B((-7, 9, -7), (4, 4, 4), BONE_L, 'bone'), B((3, 9, 1), (5, 6, 4), BONE_L, 'bone'), B((-4, 9, 2), (3, 3, 5), BONE_L, 'bone')], role='head')]
    for s in (-1, 1):
        p.append(P(f'arm{s + 1}', (s * 22, 78, 0), [b((-5, -22, -4), (9, 24, 9)), b((-4, -46, -4), (7, 23, 7)), b((-6, -56, -6), (11, 11, 11), BONE_D), m((-6, -3, -5), (11, 7, 11))], role='arm'))
        p.append(P(f'bell{s + 1}', (s * 12, 50, -12), [B((-1, -4, -1), (2, 5, 2), '#7f6a49'), B((-4, -12, -4), (8, 8, 8), '#6b6f76', 'metal'), B((-5, -13, -5), (10, 2, 10), '#8d9299', 'metal')], role='bob'))
    return p


def crowd_figure():
    """One stooping figure made of ninety evenings of people."""
    import random; r = random.Random(3112); out = []
    cols = ['#a84a34', '#6f2a20', '#c96a4a', '#8a3a3f', '#d99a6c', '#5a2430', '#b85a3a']

    def folk(x, y, z, n, w, h, d):
        b = []
        for _ in range(n):
            px, py, pz = r.uniform(-w / 2, w / 2 - 4), r.uniform(0, h - 8), r.uniform(-d / 2, d / 2 - 3); c = r.choice(cols)
            b += [B((px, py, pz), (4, 6, 3), c, 'cloth'), B((px + .5, py + 6, pz), (3, 3, 3), r.choice(['#e8b48c', '#c98a68', '#f0c8a4']), 'plain')]
        return b
    out.append(P('body', (0, 34, 0), [B((-10, 0, -7), (20, 24, 14), '#6f2a20', 'cloth'), *folk(0, 0, 0, 16, 26, 26, 18)], role='body', rot=(18, 0, 0)))
    out.append(P('head', (0, 56, -12), [B((-6, -2, -7), (12, 12, 12), '#5a2430', 'cloth'), *folk(0, 0, 0, 7, 16, 14, 14), B((-4, 3, -8), (3, 3, 1), '#ffd98a', glow=True), B((1, 3, -8), (3, 3, 1), '#ffd98a', glow=True)], role='head'))
    for s in (-1, 1):
        out.append(P(f'arm{s + 1}', (s * 15, 54, -6), [B((-3, -38, -3), (6, 38, 6), '#6f2a20', 'cloth'), *[B((r.uniform(-6, 2), -40 + i * 7, r.uniform(-6, 2)), (4, 7, 4), r.choice(cols), 'cloth') for i in range(6)], B((-5, -44, -5), (10, 7, 10), '#e8b48c', 'plain')], role='arm'))
        out.append(P(f'leg{s + 1}', (s * 7, 34, 0), [B((-4, -34, -4), (8, 34, 8), '#5a2430', 'cloth'), *[B((r.uniform(-6, 2), -34 + i * 8, r.uniform(-6, 2)), (4, 7, 4), r.choice(cols), 'cloth') for i in range(4)]], role='leg'))
    return out


mob('bindweed', 'Bindweed', bindweed(), hits=5, speed=.8, mood='hostile', traits=['weak:fire'], attacks=[atk('custom', hook='tie', windup=26, cooldown=130, range=8, power=.6, tell='TIED!', color=MOSS), atk('melee', windup=16, cooldown=45, range=3, power=.8)],
    drops=[('cord_fibre', 1, 3, .9), ('vine', 1, 2, .4)], voice='slime', gesture='grab', text='Ties you to where you stand. Cut it, or let the time run out and do not run.')
mob('marrow_grub', 'Marrow Grub', grub(), hits=4, speed=.7, traits=['ambush'], attacks=[atk('leap', windup=20, cooldown=70, range=8, radius=2, power=1.1, tell='POP!')], drops=[('marrow_fat', 1, 2, .8), ('bone_meal', 1, 3, .5)], voice='slime', gesture='spit', text='Comes to footsteps. Stamp, step back, wait.')
mob('pickbone', 'Pickbone', pickbone(), hits=3, hurts='light', speed=1.3, move='fly', traits=['steals'], attacks=[atk('melee', windup=16, cooldown=80, range=2.5, tell='MINE!')], drops=[('bright_button', 1, 3, .8), ('feather', 1, 2, .5), ('little_bell', 1, 1, .05)], voice='bird', gesture='throw', text='Takes what shines. Whatever it took is in its nest, or falls out of it.')
mob('root_boar', 'Root Boar', boar(), hits=6, hurts='heavy', speed=1.05, traits=['stuck_after_charge'], attacks=[atk('charge', windup=26, cooldown=90, range=16, speed=1.4, length=15, tell='SNORT', power=1.1), atk('melee', windup=16, cooldown=50, range=3, power=.7)], drops=[('boar_tusk', 1, 2, .7), ('porkchop', 1, 3, .8), ('leather', 0, 2, .6)], voice='beast', gesture='charge', text='Runs in a line. Grow a Rib in its path and it will not come out for a while.')
mob('puffcap', 'Puffcap', puffcap(), hits=4, hurts='light', speed=.75, move='hop', traits=['weak:fire'], attacks=[atk('zone', windup=22, cooldown=110, range=6, radius=3, ticks=70, every=14, look='spore_blossom_air', tell='PUFF', color='#e8894a', effect=('slowness', 3, 0))], drops=[('heap_spores', 1, 2, .8), ('heap_cap', 1, 1, .4)], voice='slime', gesture='spit', text='Whatever dies near it gets up again. Fight somewhere else, or begin with the mushroom.')
mob('echo_heron', 'Echo Heron', heron(), hits=6, speed=.9, mood='neutral', attacks=[atk('custom', hook='echo', windup=20, cooldown=80, range=9, power=1.3, tell='...AGAIN', color='#8a98a0'), atk('lines', count=1, length=9, width=1.5, windup=18, cooldown=60, range=8, tell='STAB')], drops=[('slate_feather', 1, 2, .9)], voice='bird', gesture='bite', text='Every blow near it happens again, three seconds later, in the same spot. Step away and let it hit itself.')
mob('wrong_bone', 'Wrong Bone', wrong_bone(), hits=5, speed=1.0, traits=['reforms'], attacks=[atk('melee', windup=16, cooldown=40, range=3.2, arc=140), atk('shoot', look='bone', windup=22, cooldown=90, range=14, tell='HAVE ONE', arc=True)], drops=[('bone', 1, 3, .9), ('ink_sac', 1, 2, .6), ('raw_giantiron', 0, 2, .4)], voice='bone', gesture='throw', text='Somebody put it together from memory. The bone drawn in red is the one that matters.')
mob('hollow', 'Hollow', hollow(), hits=4, speed=.9, traits=['only_moves_unseen'], attacks=[atk('pull', windup=24, cooldown=80, range=9, radius=9, tell='COME ALONG', color='#3a3542', power=.5), atk('grab', windup=20, cooldown=90, range=2.5, ticks=30, power=.8)], voice='wind', gesture='grab', text='Somebody the giant forgot. Look at it, and it has to stand still.')
mob('mite', 'Grave Mite', mite(), hits=1, hurts='light', speed=1.35, size=.8, attacks=[atk('melee', windup=16, cooldown=40, range=1.6, effect=('slowness', 3, 1), tell='CLING')], voice='bug', gesture='bite', text='Clings. Roll, and it lets go.')

mob('calfling', 'Calfling', calfling(), hits=6, hurts='light', speed=.7, mood='calm', traits=['follows_player'], voice='giant', gesture='shell', text="A giant's sapling. If you stand still it stands on your foot.")
mob('robin', 'Robin', robin(), hits=1, hurts='light', speed=1.0, mood='shy', move='hop', voice='bird', gesture='bite', text='Follows spades. Where it lands, something is buried.')
mob('headstone_snail', 'Headstone Snail', snail(), hits=6, hurts='light', speed=.25, mood='calm', drops=[('slime_ball', 1, 1, .6)], voice='slime', gesture='shell', text='Not every headstone wishes to stay where it was put. The names on them are always half right.')
mob('skull_bees', 'Skull Bees', skull_bees(), hits=3, hurts='light', speed=.7, mood='neutral', move='float', attacks=[atk('melee', windup=16, cooldown=40, range=2.5, effect=('poison', 3, 0), tell='BZZ')], drops=[('skull_honey', 1, 1, .8)], voice='bug', gesture='spit', text='Their honey tastes of a kitchen you have never been in.')
for hue, (a, b, c) in HUES.items():
    mob(f'{hue}_folk', 'Somebody', person(b, b, a, b, style='coat', hat=None, hair_style='short'), hits=20, hurts='light', mood='calm', speed=.8, voice='person', text='They cannot see you. It was six hundred years ago and they were busy.')
    mob(f'{hue}_child', 'Somebody Small', person(c, b, a, b, style='dress', hair_style='long', age='child'), hits=20, hurts='light', mood='calm', speed=1.0, voice='person')

miniboss('old_sow', 'Old Sow', 'Hat by an unknown giant', boar(True), first=[('sows_hat', 1)], size=2.5, tip='She charges in a straight line. Get her stuck: hold a Rib Seed, crouch and right-click, and a wall of bone grows in front of you. When she runs into it, hit her for as long as she is stuck.', music='miniboss', hits=48, speed=.95, arena=18, traits=['stuck_after_charge'], voice='beast', gesture='charge', start="Somebody planted something. She can smell it.", end='The ribs come off at last. She had only been trying to get out.',
         phases=[phase(1, [atk('charge', windup=30, cooldown=70, range=26, speed=1.6, length=26, tell='SNORT', power=1.2), atk('slam', windup=28, cooldown=100, range=8, radius=6, tell='STAMP')]),
                 phase(.45, [atk('charge', windup=26, cooldown=45, range=26, speed=1.8, length=28, tell='AND AGAIN', power=1.2), atk('slam', windup=26, cooldown=80, range=8, radius=7, rings=2, tell='STAMP'), atk('summon', mob='root_boar', count=1, windup=30, cooldown=400, tell='SUPPER!')], say='She has found her second wind, and her children.')],
         encore=[atk('custom', hook='planting', windup=34, cooldown=240, range=26, tell='EVERYTHING UP', color=BONE, power=1.0), atk('charge', windup=20, cooldown=30, range=26, speed=2.2, length=30, tell='AGAIN AGAIN', power=1.1)],
         drops=[('sows_hat', 1, 1, .2), ('boar_tusk', 3, 5, 1), ('giantiron_ingot', 3, 6, 1), ('wishbone', 1, 1, .35), ('small_row', 1, 1, .7)])
miniboss('toothache', 'The Toothache', 'Second molar, lower left', tooth_queen(), first=[('bad_teeth', 1)], size=1.5, tip='When she calls JAWS, run into one of the green circles before the jaw closes. Everywhere else hurts.', music='miniboss', hits=45, speed=.55, arena=15, voice='bug', gesture='spit', start='Something in here has been complaining for ninety years.', end='The jaw relaxes. Somewhere a very long way down, something says: aah.',
         phases=[phase(1, [atk('safe', windup=50, cooldown=260, range=20, gaps=4, radius=16, tell='JAWS!', power=1.4), atk('shoot', look='marrow_fat', count=5, spread=40, arc=True, windup=22, cooldown=70, range=16, tell='PTUI'), atk('summon', mob='marrow_grub', count=1, windup=30, cooldown=300, tell='BREAKFAST')]),
                 phase(.5, [atk('safe', windup=44, cooldown=200, range=20, gaps=3, radius=16, tell='JAWS!', power=1.4), atk('cone', angle=70, windup=26, cooldown=80, range=9, tell='HALITOSIS', effect=('poison', 4, 0)), atk('slam', windup=26, cooldown=90, range=7, radius=6, tell='GRIND')], say='The tooth begins to wobble. So does everything else.')],
         encore=[atk('beam', windup=34, cooldown=160, range=18, length=18, sweep=140, ticks=60, tell='THE DRILL', color='#c9d6dc', power=1.1), atk('rain', look='tooth_tile', count=14, radius=13, windup=32, cooldown=150, range=20, tell='MILK TEETH')],
         drops=[('bad_teeth', 1, 1, .2), ('milk_tooth', 1, 1, 1), ('marrow_fat', 3, 6, 1), ('giantiron_ingot', 2, 5, 1), ('small_row', 1, 1, .7)])
miniboss('little_finger', "Marl's Little Finger", 'It grew back on its own', finger(), first=[('pointing_finger', 1)], size=1.7, tip='TIMBER: he falls on the circle, so step out of it. POINT: step sideways out of the line. Hit him right after.', music='miniboss', hits=45, speed=.8, move='hop', arena=15, voice='bone', gesture='shell', start='It taps on the ground. It is waiting for something, impatiently.', end='It curls up, and holds on to nothing in particular.',
         phases=[phase(1, [atk('leap', windup=32, cooldown=80, range=14, radius=4, tell='TIMBER', power=1.3), atk('lines', count=1, length=14, width=4, windup=30, cooldown=90, range=13, tell='POINT')]),
                 phase(.5, [atk('lines', count=3, length=16, width=3, windup=30, cooldown=80, range=14, tell='POINT POINT POINT'), atk('leap', windup=28, cooldown=60, range=14, radius=5, tell='TIMBER', power=1.3), atk('push', windup=24, cooldown=110, range=8, radius=8, tell='FLICK')], say='It has noticed that you are not a splinter.')],
         encore=[atk('custom', hook='fingers', windup=30, cooldown=170, range=24, tell='AND HIS BROTHERS', color=BONE, power=1.1), atk('slam', windup=32, cooldown=140, range=14, radius=9, rings=3, tell='KNOCK KNOCK KNOCK')],
         drops=[('pointing_finger', 1, 1, .2), ('wishbone', 1, 1, .5), ('raw_giantiron', 4, 8, 1), ('shin_seed', 6, 10, 1), ('small_row', 1, 1, .7)])
miniboss('unnamed', 'The Unnamed', 'Everyone walks round it', hollow(), size=3.1, tip='WHO AM I pulls you in: run away from him, then out of the circle. The small ones that come later stand still while you look at them.', music='miniboss', hits=45, speed=.6, arena=14, voice='wind', gesture='grab', start='The whole market walks round one spot, and nobody looks at it.', end='Oh. That was his name. He sold hats.',
         phases=[phase(1, [atk('pull', windup=30, cooldown=110, range=14, radius=14, tell='WHO AM I', color='#3a3542', power=.6), atk('slam', windup=28, cooldown=80, range=7, radius=6, tell='NOBODY')]),
                 phase(.5, [atk('dark', windup=20, cooldown=320, ticks=70, tell='...'), atk('summon', mob='hollow', count=1, windup=30, cooldown=360, tell='AND US'), atk('slam', windup=26, cooldown=70, range=8, radius=7, rings=2, tell='NOBODY')], say='You read the stone in Overwinter. Say it: Corin Pell, hatter.')],
         encore=[atk('custom', hook='forget', windup=30, cooldown=260, range=24, tell='WHERE WAS I', color='#3a3542'), atk('zone', windup=26, cooldown=160, range=16, radius=6, ticks=120, every=12, look='squid_ink', tell='A GAP', color='#3a3542')],
         drops=[('milk_tooth', 1, 1, 1), ('bright_button', 4, 8, 1), ('small_row', 1, 1, .7)])

boss('sexton', 'The Sexton', 'It is behind with its work', sexton(), tip='A dark circle under you sinks: walk out of it. When it drums, run to the middle of the pit. Or throw 16 bones on the ground in front of it: it takes them and leaves, and you have won.', music='boss_bone_orchard', size=2.3, hits=150, hurts='heavy', speed=.8, arena=24, point=False, mercy=True, voice='bug', gesture='grab', first=[('last_shovel', 1), ('wishbone', 2), ('ear_bone', 1)],
     start="Barley, from the rim: It's not angry. It's behind.", end='Medlar: Somebody has to put things away.',
     encore=[atk('custom', hook='graves', windup=34, cooldown=200, range=34, tell='SEATS FOR EVERYONE', color='#7a5230', power=1.2), atk('custom', hook='hearse', windup=36, cooldown=220, range=40, tell='MAKE WAY', color='#e8862c', power=1.2), atk('summon', mob='mite', count=1, windup=26, cooldown=300, tell='THE CHILDREN')],
     drops=[('last_shovel', 1, 1, .15), ('wishbone', 1, 2, 1), ('giantiron_ingot', 3, 6, 1), ('bone', 4, 9, 1), ('small_row', 1, 1, .5)],
     phases=[phase(1, [atk('custom', hook='undermine', windup=32, cooldown=90, range=22, tell='DIG DIG', color=SOIL, power=1.0), atk('charge', windup=30, cooldown=100, range=22, speed=1.3, length=20, tell='SHOVEL', power=1.1), atk('melee', windup=20, cooldown=50, range=6, arc=110)], say='A hump of soil moves across the pit, humming.'),
             phase(.66, [atk('rain', look='skeleton_skull', count=9, radius=13, windup=34, cooldown=120, range=24, tell='MIND YOUR HEADS'), atk('summon', mob='mite', count=1, windup=26, cooldown=260, tell='MITES'), atk('leap', windup=34, cooldown=130, range=22, radius=6, tell='WHOMP', power=1.2), atk('custom', hook='undermine', windup=30, cooldown=100, range=22, tell='DIG DIG', color=SOIL)], say='It opens its wing cases. It is as loud as a mill.'),
             phase(.33, [atk('custom', hook='bury', windup=60, cooldown=240, range=40, tell='THE RIM!', color=SOIL, power=1.3), atk('cone', angle=80, windup=28, cooldown=80, range=10, tell='HISS', effect=('weakness', 5, 0)), atk('custom', hook='undermine', windup=28, cooldown=90, range=22, tell='DIG DIG', color=SOIL), atk('summon', mob='mite', count=1, windup=26, cooldown=300, tell='MITES')], say='It rears up over a ball of earth. The ball is full of young. Sixteen bones would feed them.')])
boss('bellwether', 'Bellwether, Still Walking', 'He is not coming for you. He is just going', bellwether(), tip='Hold Hand Seeds and right-click when he is near. Every third one knocks him down for five seconds: hit him then. Walk out of the circle before his foot lands.', music='boss_bone_orchard', size=2.1, hits=160, hurts='heavy', speed=.45, arena=30, voice='giant', gesture='charge', first=[('passing_bell', 1), ('wishbone', 2), ('lead_bell', 1)],
     start="Frost: He isn't coming for us. He's just going.", end='Bellwether, one breath that takes ten seconds: Is it far?',
     encore=[atk('custom', hook='footsteps', windup=30, cooldown=220, range=50, tell='EVERYBODY BEHIND ME', color='#8a98a0', power=1.2), atk('custom', hook='carillon', windup=34, cooldown=260, range=40, tell='DING DONG DING', color='#ffd98a', power=1.0)],
     drops=[('passing_bell', 1, 1, .15), ('wishbone', 1, 2, 1), ('giantiron_ingot', 4, 7, 1), ('slate_feather', 1, 3, .6), ('small_row', 1, 1, .5)],
     phases=[phase(1, [atk('slam', windup=36, cooldown=80, range=14, radius=8, rings=1, tell='LEFT', power=1.1), atk('slam', windup=34, cooldown=80, range=14, radius=8, rings=1, tell='RIGHT', power=1.1), atk('rain', look='lead_bell_block', count=5, radius=12, windup=36, cooldown=160, range=30, tell='DING')], say='A step every four seconds. Hand Seeds in the footprints: three that hold bring him down.'),
             phase(.65, [atk('push', windup=36, cooldown=130, range=16, radius=14, tell='HFFFF', color='#cfe8ff', power=.5), atk('summon', mob='pickbone', count=1, windup=30, cooldown=320, tell='CAW'), atk('slam', windup=38, cooldown=90, range=16, radius=10, rings=2, tell='UP... NO', power=1.1), atk('summon', mob='bindweed', count=1, windup=30, cooldown=420)], say='He is on his knees, and trying to remember why.'),
             phase(.3, [atk('slam', windup=44, cooldown=110, range=20, radius=12, rings=3, tell='BOTH HANDS', power=1.3), atk('custom', hook='wrong_way', windup=30, cooldown=150, range=40, tell='WIND', color='#8a98a0'), atk('lines', count=3, length=22, width=4, windup=34, cooldown=90, range=20, tell='LEFT RIGHT LEFT')], say='Now he can hear. The first thing he hears is wind like ropes breaking.')])
boss('anniversary', 'The Anniversary', 'Ninety evenings, none of them finished', crowd_figure(), tip='First, stand in a lane without dust. Then a voice calls and everybody runs to it: stay out of that line. At the end only the crowd with a dark ring under it is real: hit that one.', music='boss_bone_orchard', size=1.7, hits=170, hurts='heavy', speed=.9, arena=22, voice='crowd', gesture='throw', first=[('ninety_first', 1), ('wishbone', 3), ('marls_count', 1)],
     start='Ninety voices, not quite together: Not yet. Not yet. Not yet.', end="One voice: That's everyone.",
     encore=[atk('custom', hook='sixth_lane', windup=34, cooldown=180, range=40, tell='WAS IT RAINING?', color='#5b7f9c', power=1.2), atk('custom', hook='tilt', windup=30, cooldown=260, range=40, tell='HE SHIFTS HIS GRIP', color='#a84a34'), atk('safe', windup=56, cooldown=300, range=40, gaps=3, radius=22, tell='HOLD ON', power=1.4)],
     drops=[('ninety_first', 1, 1, .15), ('wishbone', 2, 3, 1), ('milk_tooth', 1, 1, 1), ('giantiron_ingot', 4, 8, 1), ('small_row', 1, 1, .5)],
     phases=[phase(1, [atk('custom', hook='stampede', windup=40, cooldown=110, range=40, tell='THREE LANES', color='#d99a6c', power=1.1), atk('slam', windup=30, cooldown=90, range=10, radius=7, tell='WEIGHT')], say='FEET. You cannot see them. Watch what they do to the ground.'),
             phase(.7, [atk('custom', hook='calling', windup=44, cooldown=120, range=40, tell='"LINNET!"', color='#ffb48a', power=1.1), atk('dark', windup=20, cooldown=360, ticks=80, tell='LAMPS OUT'), atk('lines', count=2, length=30, width=2, windup=30, cooldown=100, range=30, tell='ROPE!')], say='EARS. A voice calls, and everybody runs to it. Do not stand between.'),
             phase(.4, [atk('custom', hook='copies', windup=30, cooldown=300, range=40, tell='WHICH ONE?', color='#a84a34'), atk('custom', hook='stampede', windup=34, cooldown=100, range=40, tell='OUT OF STEP', color='#d99a6c', power=1.1), atk('grab', windup=28, cooldown=120, range=7, ticks=36, tell='COME AWAY, LOVE', power=.6), atk('slam', windup=28, cooldown=90, range=10, radius=7, rings=2, tell='WEIGHT')], say='EYES. Ninety crowds, and only one of them has a shadow.')])

# --- a new giant, Lantern Head, the Alley -------------------------------------------------------------------------------
block('walk_bell', 'The Walking Bell', 'metal', ['#d99a3c', '#a86f22', '#ffd98a'], shape='prop', sound='metal', hard=-1, use='walk_bell', drops=None, light=8,
      model=[B((7, 13, 7), (2, 3, 2), '#8b6e4a', 'wood'), B((5, 10, 5), (6, 3, 6), '#e0ab52', 'metal'), B((4, 5, 4), (8, 5, 8), '#d99a3c', 'metal'), B((3, 2, 3), (10, 3, 10), '#b9802e', 'metal'), B((7, 0, 7), (2, 3, 2), '#5a4030', 'metal')])
block('skittle_bell', 'The Alley Bell', 'metal', ['#c4482a', '#8a2c18', '#ffd98a'], shape='prop', sound='metal', hard=-1, use='skittle_bell', drops=None,
      model=[B((4, 0, 4), (8, 2, 8), '#8b6e4a', 'wood'), B((5, 2, 5), (6, 6, 6), '#c4482a', 'metal'), B((4, 2, 4), (8, 2, 8), '#a83a22', 'metal'), B((7, 8, 7), (2, 2, 2), '#ffd98a', 'metal')])
block('dark_eye', 'A Dark Eye', 'glass', ['#2d2a33', '#4a4452', '#191820'], hard=-1, drops=None, sound='glass')
block('lit_eye', 'A Lit Eye', 'lamp', ['#ffc259', '#ff9a3c', '#fff0c0'], light=15, glow=True, hard=-1, drops=None, sound='glass')
block('eye_wick', 'The Wick of an Eye', 'bone', [BONE, '#3b3128', OCHRE], shape='prop', solid=False, hard=-1, drops=None, use='eye_wick', sound='wood',
      model=[B((4, 0, 4), (8, 3, 8), OCHRE, 'metal'), B((5, 3, 5), (6, 5, 6), '#e8dcb0', 'cloth'), B((7, 8, 7), (2, 4, 2), '#3b3128', 'cloth'), B((7, 12, 7), (2, 2, 2), '#ff9a3c', glow=True)])
PAINT = {'crayon_yellow': ('Yellow Crayon', 'chalk', ['#f0cf52', '#ddb838', '#fbe79a']), 'crayon_blue': ('Blue Crayon', 'chalk', ['#4d74b8', '#3b5e9e', '#86a5d8']), 'crayon_paper': ('Drawing Paper', 'paper', ['#f3ecd8', '#e8dfc6', '#ffffff']), 'crayon_line': ('Dark Crayon', 'chalk', ['#2c3a5c', '#1f2a46', '#4a5a80']),
         'dab_rose': ('A Dab of Rose', 'moss', ['#e08a78', '#c96a62', '#f6b8a2']), 'dab_gold': ('A Dab of Gold', 'moss', ['#ecb548', '#d2942c', '#fbdc8c']), 'dab_green': ('A Dab of Green', 'moss', ['#93a653', '#74883c', '#c0cd84']), 'dab_sky': ('A Dab of Sky', 'moss', ['#7fa9c4', '#5f8aa8', '#b5d3e2']),
         'print_white': ('Printed White', 'paper', ['#eef0e6', '#dfe3da', '#ffffff']), 'print_blue': ('Printed Blue', 'paper', ['#5f8fb4', '#4a789c', '#8fb6d2']), 'print_deep': ('Printed Indigo', 'paper', ['#1f3f66', '#17304f', '#365c88']), 'print_line': ('A Printed Line', 'paper', ['#10192a', '#0a101c', '#22304a']),
         'mosaic_gold': ('Gold Tesserae', 'tiles', ['#e3ac3a', '#b9821f', '#ffe08a']), 'mosaic_ruby': ('Ruby Tesserae', 'tiles', ['#a8322c', '#7c201f', '#d8584a']), 'mosaic_night': ('Night Tesserae', 'tiles', ['#2c2a52', '#1d1b3a', '#4b4880']), 'mosaic_lead': ('Lead Line', 'metal', ['#26211f', '#171311', '#3f3733']),
         'oil_dark': ('Oil, Umber', 'wax', ['#2e1712', '#21100c', '#48261c']), 'oil_ember': ('Oil, Ember', 'wax', ['#b4502c', '#8c3a1e', '#dc7a48']), 'oil_light': ('Oil, Lamplight', 'wax', ['#f0b466', '#d8944a', '#ffdca0'])}
for k, (n, look, c) in PAINT.items(): block(k, n, look, c, hard=-1, drops=None, light=5 if k in ('mosaic_gold', 'oil_light', 'print_white', 'crayon_paper') else 0)

item('small_pip', 'A Small Pip', 'seed', ['#93a552', '#f4cf6a'], kind='key', lore='It was in the bed with Pippin. Nothing died to make it. Nobody here knows what to do with one of those.')
item('giant_ticket', 'A Ticket, Torn', 'ticket', ['#f3ecd8', '#c94f3d'], kind='curio', lore='Admit nine children, one worm, and somebody who knows the way. Good for ever.')
loot('growth_chart', [('growing_pain', 1, 1, 1), ('milk_tooth', 1, 1, 1), ('gold_nugget', 5, 12, 1), ('rosemary_loaf', 1, 2, 1)])
loot('mulch_head', [('milk_tooth', 1, 1, 1), ('giantiron_ingot', 4, 8, 1), ('skull_honey', 1, 3, 1), ('bright_button', 5, 9, 1)])
loot('mulch_crown', [('wishbone', 1, 1, 1), ('milk_tooth', 1, 1, 1), ('giants_seed', 1, 1, 1), ('small_row', 1, 1, 1)])
loot('undercroft', SEEDS + [('giantiron_ingot', 3, 7, 1), ('milk_tooth', 1, 1, .3), ('wishbone', 1, 1, .15), ('small_row', 1, 1, .6), ('skull_honey', 1, 2, .6), ('robin_pin', 1, 1, .06), ('knucklebones', 1, 1, .06), ('jaw_lantern', 1, 3, .6)])
loot('lantern', [('milk_tooth', 1, 1, 1), ('wishbone', 1, 1, .5), ('jaw_lantern', 4, 8, 1), ('giantiron_ingot', 3, 6, 1), ('medlar_jam', 1, 2, 1)])
recipe('jaw_lantern', 2, 'bone*2', 'marrow_fat*1', 'stick*1')
recipe('amber_glass', 4, 'glass*4', 'skull_honey*1')
recipe('honey_glass', 4, 'amber_glass*4', 'glowstone_dust*1')
recipe('ember_glass', 4, 'amber_glass*4', 'heap_spores*1')
recipe('heartwood', 2, 'ribwood_log*2', 'marrow_fat*1', 'heap_cap*2')
recipe('giant_hide', 4, 'moss_block*4', 'marrow_fat*1')
recipe('giant_hide_pale', 1, 'giant_hide*1', 'bone_meal*1')
recipe('giant_cheek', 1, 'giant_hide*1', 'medlars*1')

# --- three more creatures ----------------------------------------------------------------------------------------------
def snapjaw():
    t = lambda y, up: [B((x, y, -11), (2, 3 if up else 3, 2), BONE_L, 'bone') for x in range(-9, 9, 4)] + [B((s, y, z), (2, 3, 2), BONE_L, 'bone') for s in (-11, 9) for z in (-6, -1, 4)]
    return [P('body', (0, 0, 0), [B((-12, 0, -12), (24, 4, 22), BONE_D, 'bone'), B((-8, 3, -8), (16, 1, 16), '#7a2f22', 'skin'), B((-13, 0, 4), (26, 5, 7), MOSS, 'fur'), *t(4, True)], role='body'),
            P('jaw', (0, 6, 9), [B((-11, 0, -20), (22, 6, 20), BONE, 'bone'), B((-8, 6, -14), (16, 5, 14), BONE, 'bone'), B((-7, 5, -20.6), (5, 5, 1), INK), B((2, 5, -20.6), (5, 5, 1), INK), B((-6, 6, -21), (2, 2, 1), '#ffb84a', glow=True), B((3, 6, -21), (2, 2, 1), '#ffb84a', glow=True), B((-12, 9, -6), (24, 4, 8), MOSS, 'fur'), *[B((x, -3, -19), (2, 3, 2), BONE_L, 'bone') for x in range(-9, 9, 4)]], role='jaw', rot=(-14, 0, 0))]


def skull_choir():
    def one(n, x, y, z, s, c): return P(n, (x, y, z), [B((-s, 0, -s), (2 * s, 1.7 * s, 2 * s), c, 'bone'), B((-s * .7, -s * .5, -s), (1.4 * s, s * .5, 1.4 * s), BONE_D, 'bone'), B((-s * .75, s * .55, -s - .5), (s * .55, s * .55, 1), '#ffb84a', glow=True), B((s * .2, s * .55, -s - .5), (s * .55, s * .55, 1), '#ffb84a', glow=True), B((-s * .35, -s * .25, -s - .4), (s * .7, s * .5, 1), INK)], role='bob')
    return [P('body', (0, 6, 0), [B((-1, 0, -1), (2, 34, 2), '#7d6547', 'wood'), B((-9, 13, -1), (18, 2, 2), '#7d6547', 'wood'), B((-4, -4, -4), (8, 5, 8), RUST, 'cloth')], role='sway'), one('low', 0, 12, 0, 7, BONE), one('mid_l', 9, 24, 0, 5, BONE_L), one('mid_r', -9, 25, 0, 5, BONE_D), one('top', 0, 38, 0, 5.5, BONE_L)]


def ribwalker():
    p = [P('body', (0, 40, 0), [B((-3, -2, -12), (6, 5, 26), BONE_D, 'bone'), *[B((s, -16, -11 + i * 6), (2, 15, 2), BONE, 'bone') for i in range(4) for s in (-11, 9)], *[B((-10, -2, -11 + i * 6), (20, 2, 2), BONE, 'bone') for i in range(4)], *[B((-10, -18, -11 + i * 6), (7, 2, 2), BONE, 'bone') for i in range(4)], *[B((3, -18, -11 + i * 6), (7, 2, 2), BONE, 'bone') for i in range(4)], B((-4, -13, -5), (8, 9, 8), '#ff9a3c', 'glow', glow=True), B((-5, 2, -10), (10, 3, 18), AUT, 'fur')], role='body'),
         P('head', (0, 44, -13), [B((-4, -3, -8), (8, 7, 9), BONE_L, 'bone'), B((-3, -5, -7), (6, 2, 6), BONE_D, 'bone'), B((-3.4, 0, -8.6), (2, 2, 1), '#ff9a3c', glow=True), B((1.4, 0, -8.6), (2, 2, 1), '#ff9a3c', glow=True)], role='head')]
    for i, (x, z) in enumerate(((-9, -10), (9, -10), (-10, 1), (10, 1), (-9, 12), (9, 12))): p.append(P(f'leg{i}', (x, 40, z), [B((-1.5 + (6 if x > 0 else -6), -2, -1.5), (3, 14, 3), BONE, 'bone'), B((0 if x > 0 else -7, -2, -1.5), (7, 3, 3), BONE, 'bone'), B(((8 if x > 0 else -10), -40, -1), (2, 48, 2), BONE_D, 'bone')], role='leg'))
    return p


AUT = '#d9702c'
mob('snapjaw', 'Snapjaw', snapjaw(), hits=5, hurts='heavy', speed=.4, move='still', size=1.1, traits=['ambush'], attacks=[atk('grab', windup=18, cooldown=70, range=3, ticks=30, power=1.0, tell='CLOP'), atk('pull', windup=26, cooldown=110, range=8, radius=7, power=.3, tell='SLUUURP', color='#7a2f22')], drops=[('milk_tooth', 1, 1, .04), ('bone', 2, 4, 1), ('marrow_fat', 0, 2, .5)], voice='bone', gesture='bite', text='It lies in the leaves with its mouth open and waits for somebody to be tired.')
mob('skullet', 'Skullet', [P('body', (0, 4, 0), [B((-4, 0, -4), (8, 7, 8), BONE_L, 'bone'), B((-3, -2, -4), (6, 2, 6), BONE_D, 'bone'), B((-3, 2, -4.5), (2, 2, 1), '#ffb84a', glow=True), B((1, 2, -4.5), (2, 2, 1), '#ffb84a', glow=True)], role='body')], hits=1, hurts='light', speed=1.2, move='hop', attacks=[atk('leap', windup=16, cooldown=50, range=6, radius=1.4, tell='AH!')], drops=[('bone_meal', 1, 2, .6)], voice='bone', gesture='bite', text='Soprano.')
mob('skull_choir', 'Skull Choir', skull_choir(), hits=6, speed=.6, traits=['splits:skullet:1'], attacks=[atk('zone', windup=26, cooldown=120, range=9, radius=4, ticks=60, every=15, look='note', tell='LAAAA', color='#ffb84a', effect=('slowness', 2, 0)), atk('push', windup=22, cooldown=90, range=6, radius=6, tell='FORTISSIMO', color='#ffd98a', power=.8), atk('heal', windup=30, cooldown=200, range=14, amount=.12, tell='AND ALL')], drops=[('jaw_lantern', 1, 1, .4), ('bone', 1, 4, .9), ('giantiron_ingot', 1, 1, .3)], voice='crowd', gesture='shell', text='Three heads on a coat stand. Take away the stand and they go solo.')
mob('ribwalker', 'Ribwalker', ribwalker(), hits=9, hurts='heavy', speed=.95, size=1.35, traits=['weak:charge'], attacks=[atk('grab', windup=24, cooldown=120, range=4, ticks=36, power=.7, tell='IN YOU GO'), atk('slam', windup=24, cooldown=70, range=5, radius=4, tell='STAMP'), atk('lines', count=2, length=12, width=1.6, windup=22, cooldown=80, range=11, tell='LEG LEG')], drops=[('giantiron_ingot', 1, 3, .9), ('rib_seed', 2, 4, 1), ('milk_tooth', 1, 1, .08)], voice='bone', gesture='grab', text='A ribcage that went for a walk and found it liked company. The company has to stay inside.')

# --- skittles, and Mulch when he is up ----------------------------------------------------------------------------------
mob('skittle', 'Skittle', [P('body', (0, 0, 0), [B((-6, 0, -6), (12, 5, 12), BONE_L, 'bone'), B((-4, 5, -4), (8, 22, 8), BONE, 'bone'), B((-4.5, 14, -4.5), (9, 4, 9), '#c4482a', 'stripes'), B((-6, 27, -6), (12, 6, 12), BONE_L, 'bone'), B((-4, 33, -4), (8, 4, 8), BONE_D, 'bone')], role='body')], hits=50, hurts='light', speed=0, mood='calm', move='still', size=1.9, voice='bone', gesture='shell', text='A shin. It is prouder of this than of anything it did in life.')
mob('skull_ball', 'The Ball', [P('body', (0, 0, 0), [B((-9, 0, -9), (18, 18, 18), BONE, 'bone'), B((-7, 1, -11), (14, 16, 22), BONE_L, 'bone'), B((-11, 1, -7), (22, 16, 14), BONE_L, 'bone'), B((-6, 8, -11.6), (4, 5, 1), INK), B((2, 8, -11.6), (4, 5, 1), INK), B((-5, 9, -12), (2, 2, 1), '#ff9a3c', glow=True), B((3, 9, -12), (2, 2, 1), '#ff9a3c', glow=True), B((-5, 2, -11.8), (10, 3, 1), INK)], role='body')], hits=50, hurts='light', speed=0, mood='calm', move='roll', size=2.2, box=(3, 3), voice='bone', gesture='charge', text='He says he can see the pins coming. He cannot say it for long.')


def mulch_body():
    """Standing up at last. One pixel is a bit less than a block. The left shoulder is over the origin: somebody sits there."""
    WOODEN = '#8b6e4a'; O, H, HP, CH, L1, L2, L3 = -25, '#7d8f45', '#a9b06a', '#c98f62', '#d9702c', '#e2aa36', '#9c4a2f'; q = lambda o, s, c=H, k='fur': B(o, s, c, k); p = []
    for s, n in ((1, 'l'), (-1, 'r')):
        p.append(P(f'thigh_{n}', (O + s * 13, 98, 0), [q((-9, -44, -9), (18, 46, 18)), B((-6, -30, -9.6), (12, 10, 1), BONE, 'bone'), q((-10, -14, -10), (20, 7, 20), HP), B((-9.6, -44, -9.6), (19.2, 5, 19.2), L1, 'fur')]))
        p.append(P(f'shin_{n}', (O + s * 13, 55, 0), [q((-7.5, -44, -7), (15, 46, 15)), B((-8.4, -5, -9.4), (16.8, 9, 5), BONE_L, 'bone'), B((-8, -30, -7.6), (16, 6, 16), L2, 'fur'), B((-3, -26, -7.8), (6, 14, 1), BONE, 'bone')], parent=f'thigh_{n}'))
        p.append(P(f'foot_{n}', (O + s * 13, 12, 0), [q((-9, -12, -18), (18, 11, 29)), *[B((-9 + i * 3.8, -12, -23 + abs(i - 1)), (3.4, 6, 6), HP, 'fur') for i in range(5)], *[B((-8.4 + i * 3.8, -7.6, -23.6 + abs(i - 1)), (2, 1.6, 1), BONE_L, 'bone') for i in range(5)]], parent=f'shin_{n}'))
    p.append(P('hips', (O, 98, 0), [q((-22, -5, -12), (44, 17, 24)), B((-23, 6, -13), (46, 6, 26), L1, 'fur'), B((-20, -8, -10), (40, 5, 20), L3, 'fur')]))
    p.append(P('chest', (O, 108, 0), [q((-20, 0, -13), (40, 22, 26)), q((-25, 18, -14), (50, 26, 28)), B((-13, 10, -14.6), (26, 24, 2), '#e8952c', 'glow', glow=True), *[B((-20, 9 + i * 7, -15.6), (40, 2.4, 3), BONE, 'bone') for i in range(4)], B((-2, 6, -16.4), (4, 30, 3), BONE_L, 'bone'), B((-26, 40, -15), (52, 6, 30), HP, 'fur'), B((-24, 44, -2), (22, 6, 16), L2, 'fur'), B((-28, 45, 4), (14, 7, 12), L1, 'fur'), q((22, 36, -12), (24, 10, 26)), B((21, 44, -12.4), (26, 3, 27.4), HP, 'fur'), B((24, 46.8, -3), (20, .6, 14), '#4f6a2c', 'fur'), B((31, 47, -6), (10, 4, 2), WOODEN, 'wood'), B((31, 47, -12), (10, 1.2, 7), WOODEN, 'wood'), B((44, 47, -12), (1, 5, 1), WOODEN, 'wood'), B((44, 47, 8), (1, 5, 1), WOODEN, 'wood'), B((44.2, 50, -12), (.6, .6, 20), '#d9c79a', 'cloth'), B((43.6, 52, -13.4), (1.8, 2.6, 1.8), '#ffc259', glow=True), B((26, 46.6, 8), (5, 3, 4), L3, 'fur')], parent='hips'))
    p.append(P('head', (O, 154, -3), [q((-20, 0, -19), (40, 34, 37)), q((-15, -4, -20), (30, 7, 28), HP), B((-21, 18, -15), (42, 4, 30), H, 'fur'), B((-15.6, 13, -20.4), (12, 12, 2), WHITE, 'plain'), B((3.6, 13, -20.4), (12, 12, 2), WHITE, 'plain'), B((-12, 14, -21), (7, 9, 1.4), '#e8952c', 'plain', glow=True), B((5, 14, -21), (7, 9, 1.4), '#e8952c', 'plain', glow=True), B((-10.4, 15.4, -21.6), (4, 6, 1.4), INK), B((6.4, 15.4, -21.6), (4, 6, 1.4), INK), B((-7.4, 19.4, -22), (1.8, 1.8, 1), '#ffffff', glow=True), B((9.4, 19.4, -22), (1.8, 1.8, 1), '#ffffff', glow=True),
        B((-3.4, 7, -24), (7, 7, 6), CH, 'skin'), B((-19, 6, -19.8), (7, 6, 2), CH, 'skin'), B((12, 6, -19.8), (7, 6, 2), CH, 'skin'), B((-8, 2, -20.8), (16, 1.8, 1.4), INK), B((-9.6, 3.4, -20.8), (2, 1.8, 1.4), INK), B((7.6, 3.4, -20.8), (2, 1.8, 1.4), INK), B((-16, 26.6, -21), (12, 2.6, 3), L3, 'fur'), B((4, 26.6, -21), (12, 2.6, 3), L3, 'fur'),
        B((-22, 28, -20), (44, 9, 40), L1, 'fur'), B((-18, 35, -16), (36, 7, 32), L2, 'fur'), B((-24, 20, 2), (48, 14, 18), L1, 'fur'), B((-15, 40, -8), (16, 7, 16), L1, 'fur'), B((2, 40, -4), (13, 6, 14), L3, 'fur'), B((-1, 44, -1), (3, 14, 3), '#7d6547', 'wood'), B((-8, 54, -8), (17, 8, 17), L2, 'fur'), B((-5, 61, -5), (11, 5, 11), L1, 'fur'), B((20, 6, -5), (3, 13, 10), HP, 'fur'), B((21.4, 8, -3), (2.2, 8, 6), CH, 'skin'), B((-23, 6, -5), (3, 13, 10), HP, 'fur'), *[B((18 + i % 2 * 2, 24 - i * 2.6, 3 + i * 3), (5, 9 + i, 4), (L1, L2, L3)[i % 3], 'fur') for i in range(5)], *[B((-23 - i % 2, 24 - i * 2.6, 3 + i * 3), (5, 9 + i, 4), (L2, L1, L3)[i % 3], 'fur') for i in range(5)], *[B((-18 + i * 6.4, 25 - i % 2 * 2, -22), (5, 6 + i % 3 * 2, 4), (L1, L2, L1, L3)[i % 4], 'fur') for i in range(6)], B((14, 11, -20), (2, 2, 1), '#5c6b30'), B((17, 9, -20), (1.6, 1.6, 1), '#5c6b30'), B((-17, 11, -20), (2, 2, 1), '#5c6b30'), B((20, 13, -14), (1, 2, 2), '#5c6b30'), B((20, 9, -11), (1, 1.6, 1.6), '#5c6b30')], parent='chest'))
    for s, n in ((1, 'l'), (-1, 'r')):
        p.append(P(f'arm_{n}', (O + s * 30, 147, 0), [q((-7, -38, -7), (14, 42, 14)), B((-8, -2, -8), (16, 7, 16), HP if s > 0 else L1, 'fur'), B((-7.6, -22, -7.6), (15.2, 6, 15.2), L2, 'fur')], parent='chest', rot=(0, 0, 0)))
        p.append(P(f'fore_{n}', (O + s * 30, 110, 0), [q((-6, -36, -6), (12, 38, 12)), B((-6.6, -3, 3), (13, 7, 4), BONE_L, 'bone'), q((-8, -48, -8), (16, 14, 15), HP), *[B((-8 + i * 4.2, -56, -8 + (i % 2)), (3.4, 10, 5), HP, 'fur') for i in range(4)], B((-10 if s > 0 else 6, -48, -10), (4, 9, 5), HP, 'fur')], parent=f'arm_{n}'))
    return p


mob('mulch_walking', 'Mulch', mulch_body(), hits=5000, hurts='light', speed=.5, mood='calm', move='still', size=1.65, box=(4.5, 20), voice='giant', gesture='shell', text='He has been alive for one evening and has already been polite to everybody.')

# --- relics -------------------------------------------------------------------------------------------------------------
WOOD, IRON, IRON_L = '#8b6e4a', '#6b6f76', '#a9b0b8'
relic('last_shovel', "The Sexton's Spare", 'hammer', ['#8a98a0', WOOD, '#e8862c'], skill='Six Feet Under', cooldown=220,
      text='Dig yourself in: for two seconds you are a hump of soil that nobody can hit and that runs. Then you come up, and everybody above you goes up as well. Every heavy blow leaves a small grave that holds whoever steps on it.', lore='The Sexton put it by for whoever does the job next.',
      model=[B((-1, -14, -1), (2, 34, 2), WOOD, 'wood'), B((-5, -16, -1.2), (10, 2, 2.4), WOOD, 'wood'), B((-6, -14, -1), (2, 4, 2), WOOD, 'wood'), B((4, -14, -1), (2, 4, 2), WOOD, 'wood'), B((-4, 17, -1.6), (8, 3, 3.2), '#e8862c', 'metal'), B((-7, 19, -1), (14, 12, 2), '#8a98a0', 'metal'), B((-5, 31, -1), (10, 4, 2), '#a9b8c0', 'metal'), B((-3, 35, -.8), (6, 2, 1.6), '#c9d6dc', 'metal'), B((-1, 19, -2), (2, 12, 4), '#5f6b72', 'metal'), B((-8, 19, -1.2), (2, 7, 2.4), '#5f6b72', 'metal'), B((-2, 5, -1.5), (4, 3, 3), '#17151a', 'metal')])
relic('passing_bell', 'The Passing Bell', 'flail', ['#8d9299', '#8b6e4a', '#ffd98a'], skill='Left, Right', cooldown=300,
      text='Somebody very large walks where you point: five steps, left and right, and each is a crater. Every third swing rings, and everybody who hears it comes closer.', lore='Bellwether wore it so that the others would know where the front was.',
      model=[B((-1, -8, -1), (2, 22, 2), WOOD, 'wood'), B((-1.6, -10, -1.6), (3.2, 3, 3.2), IRON, 'metal'), B((-1.5, 13, -1.5), (3, 3, 3), IRON, 'metal'), B((-.8, 16, -.8), (1.6, 3, 1.6), '#4b4f57', 'metal'), B((.4, 18, -.8), (1.6, 3, 1.6), '#5f636b', 'metal'), B((-2, 21, -2), (4, 2, 4), '#8d9299', 'metal'), B((-4, 23, -4), (8, 7, 8), '#7a7f88', 'metal'), B((-5, 30, -5), (10, 4, 10), '#8d9299', 'metal'), B((-6, 34, -6), (12, 2, 12), '#a9b0b8', 'metal'), B((-1, 34, -1), (2, 4, 2), '#ffd98a', 'metal', glow=True), B((-4.4, 25, -4.4), (8.8, 1.4, 8.8), '#ffd98a', 'metal')])
relic('ninety_first', 'The Ninety-First Evening', 'scythe', ['#a84a34', '#3b2a22', '#ffd98a'], skill='Once More', cooldown=260,
      text='Everything you did in the last five seconds happens again, all at once, done by ninety people. Each cut leaves a lamp in the air; the sixth lamp calls the crowd by itself.', lore='The one evening that was allowed to finish.',
      model=[B((-1, -14, -1), (2, 44, 2), '#3b2a22', 'wood'), B((-1.6, 27, -1.6), (3.2, 4, 3.2), '#a84a34', 'cloth'), B((1, 27, -.7), (8, 4, 1.4), '#c96a4a', 'metal'), B((8, 25, -.7), (6, 4, 1.4), '#d99a6c', 'metal'), B((13, 22, -.6), (4, 4, 1.2), '#e8b48c', 'metal'), B((16, 18, -.5), (2, 5, 1), '#ffd9a8', 'metal'), B((-6, 26, -.8), (5, 3, 1.6), '#8a3a3f', 'metal'), *[B((3 + i * 4, 20 - i * 1.5, -1), (2, 3, 2), '#ffd98a', 'glow', glow=True) for i in range(3)], *[B((3.7 + i * 4, 23 - i * 1.5, -.3), (.6, 4, .6), '#3b2a22') for i in range(3)], B((-1.8, 6, -1.8), (3.6, 3, 3.6), '#a84a34', 'cloth')])
relic('bad_teeth', 'The Bad Teeth', 'gauntlets', ['#efe5c8', '#7a4526', '#c94f3d'], skill='Chomp', cooldown=200,
      text='A jaw the size of a cart comes out of the ground where you look and closes. Whoever is inside stays inside for a moment. A kill gives you a bite to eat.', lore='Second molar, lower left, and its neighbour. They still do not get on.',
      model=[B((-4, -3, -4), (8, 8, 8), '#7a4526', 'skin'), B((-6, 4, -5), (12, 5, 10), '#efe5c8', 'bone'), *[B((x, 9, z), (3, 5, 3), '#fff7e2', 'bone') for x in (-6, -1.5, 3) for z in (-5, 2)], B((-5, 5, -5.6), (10, 2, 1), '#c94f3d', 'skin'), B((-3, 11, -2), (2, 5, 2), '#4a2d18', 'spots'), B((-5, -5, -5), (10, 2, 10), '#8b6e4a', 'cloth')])
relic('sows_hat', "The Sow's Hat", 'spear', [BONE, '#5a4030', '#ff7a3a'], skill='Get On', cooldown=240,
      text='A boar made of bone comes up under you and runs where you look for two seconds, through everybody. Jump off and it goes on alone.', lore='She only ever wanted it off. Now it is a stick with ribs on.',
      model=[B((-1, -16, -1), (2, 44, 2), '#7d6547', 'wood'), *[B((-6 + i, 14 + i * 4, -1), (12 - i * 2, 2, 2), BONE, 'bone') for i in range(4)], B((-1.6, 12, -1.6), (3.2, 18, 3.2), BONE_D, 'bone'), B((-2, 29, -1.4), (4, 5, 2.8), BONE_L, 'bone'), B((-1, 34, -1), (2, 5, 2), '#ffffff', 'bone'), B((-7, 13, -1), (2, 7, 2), BONE_L, 'bone'), B((5, 13, -1), (2, 7, 2), BONE_L, 'bone'), B((-2, 4, -1.8), (4, 4, 3.6), '#ff7a3a', 'cloth')])
relic('pointing_finger', 'The Pointing Finger', 'cannon', [BONE, '#cfa97a', MOSS], skill='Flick', cooldown=200,
      text='It points, and what it points at gets a fingertip. Flick sends one enemy a very long way; whoever it lands on is hurt as well, and a wall hurts most.', lore="Marl's little finger. It never learned that pointing is rude.",
      model=[B((-3, -6, -3), (6, 12, 6), BONE_D, 'bone'), B((-4, 5, -4), (8, 3, 8), BONE_L, 'bone'), B((-3.4, 8, -3.4), (6.8, 9, 6.8), BONE, 'bone'), B((-4, 16, -4), (8, 3, 8), BONE_L, 'bone'), B((-3, 19, -3), (6, 8, 6), BONE, 'bone'), B((-2.4, 21, -4), (4.8, 7, 1.4), '#cfa97a', 'bone'), B((-1.6, 27, -1.6), (3.2, 1, 3.2), '#2a231d'), B((-1, -10, 1), (2, 6, 3), WOOD, 'wood'), B((-3.8, 9, 2), (7.6, 6, 2), MOSS, 'fur')])
relic('growing_pain', 'The Growing Pain', 'sword', ['#e2aa36', '#a98a63', '#c94f3d'], skill='This Big', cooldown=600,
      text='For ten seconds you are twice as tall: longer arms, long steps, and every landing shakes the ground. Every kill puts a new mark on it, and at ten marks the next hit counts double.', lore='A yardstick. The children had marked it up to here, and here, and then the door frame ended.',
      model=[B((-1.6, -7, -1.4), (3.2, 7, 2.8), '#c94f3d', 'cloth'), B((-4, 0, -1.6), (8, 2, 3.2), '#8b6e4a', 'wood'), B((-2.4, 2, -.8), (4.8, 26, 1.6), '#e2aa36', 'wood'), *[B((-2.4 if i % 2 else -.6, 4 + i * 2.6, -1), (4.8 if i % 2 else 3, .7, 2), '#5a4030') for i in range(9)], B((-2, 28, -.8), (4, 2, 1.6), '#f4cf6a', 'wood'), B((-1, 30, -.8), (2, 1.4, 1.6), '#ffe9a8', 'wood'), B((2.2, 12, -1.1), (1.2, 2, 2.2), '#c94f3d')])

feat('chart', 'Nobody Has Said Anything Up Here', 'Stand on top of the growth chart.')
feat('on_the_knee', 'On His Knee', 'Sit on the knee of somebody who is still growing.')
feat('up_he_gets', 'Up He Gets', 'Sit on his shoulder while Mulch stands up.', title="the Giant's Friend")
feat('steady', 'Not One Stumble', 'Finish a whole walk without letting Mulch stumble.', title='the Steady')
feat('all_ten', 'All Ten', 'Knock down every skittle with one ball.', title='the Bowler')
feat('wanted_supper', 'It Only Wanted Supper', 'Let the Sexton go home with sixteen bones.', title='the Undertaker')
feat('green_bones', 'Green Bones', 'Grow seven small animals from their bones.', count=7, title='the Gardener')
feat('good_evening', 'Good Evening, Heads', 'Light all six eyes of Lantern Head.', title='of the Six Eyes')
feat('bless_you', 'A Hat Shop, Gone', 'Make a giant sneeze.', secret=True)
feat('six_notes', 'Six Notes', 'Hum with Pippin, Winnow, Bellwether, Marl and Mulch.', secret=True, count=5)
feat('own_medicine', 'It Heard Itself', 'Let an Echo Heron hit itself three times.', secret=True, count=3)
record('skittles', 'The Alley', unit='points')
record('walk', 'A walk with Mulch, stumbles', unit='stumbles', low=True)

from bone_orchard_builds import *  # noqa: E402,F403
from bone_orchard_people import *  # noqa: E402,F403
