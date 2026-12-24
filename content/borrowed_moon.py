"""The Borrowed Moon: land, blocks, things and creatures. Buildings and people are in the two other files."""
from wk import *

DUST, CORE, IRON, IRON2, YELLOW, GREEN, SEA, NIGHT = '#cfcbc2', '#8f8d8a', '#5c6672', '#3d4550', '#e8c33b', '#5e8c4a', '#2f6c7d', '#0b0d14'
BRASS, BRASS2, PAPER, INK, WOOD, LAMP, PALE = '#c89b3c', '#8a6420', '#efe8d6', '#1d2230', '#7a5a3c', '#ffe9a8', '#e9e6de'
ORB = dict(colors=['#2f74c0', '#4f9a55', '#eef4fa'], size=54, height=29)


def night(fog='#222b42', light=.62, **more): return sky(day=False, time=5000, fog=fog, sky=NIGHT, stars=True, light=light, sun=False, fog_near=90, fog_far=420, orb=ORB, **more)


W = world('borrowed_moon', 'The Borrowed Moon', act=2, subtitle='Lender not at home',
  gen=dict(gen('quilt', base=84, amp=22, rough=.5, scale=112, stone='moon_core', deep='moon_core'), min_y=-64, height=384),
  sky=night(), arrival='district_one', tint='#dfe3ee',
  gauge=gauge('stones', 'Weight', low=0, high=6, start=3, colors=('#bfe3ff', '#e9e6de', '#5c6672'), text=('Light', 'True', 'Heavy')),
  zones=[
    zone('fields', 'The Fields', patch(3), 'grass_block', 'dirt', grass='#6f9d52', amp=5, sound='grass',
      scatter=[sc('wheat_patch', .7, 2), sc('apple_tree', .8, 2), sc('hay_rick', .35), sc('scarecrow', .18), sc('field_fence', .4), sc('tethered_tree', .3), sc('short_grass', 1, 30), sc('poppy', .6, 5), sc('cornflower', .5, 5), sc('dust_potato_plant', .35, 3)],
      spawns=[sp('stilt_cow', 8, (2, 3)), sp('squatter', 5, (1, 1)), sp('pocket_hare', 7, (1, 3)), sp('tare', 9, (1, 3)), sp('counterweights', 5, (1, 1)), sp('cutout', 3, (1, 1))]),
    zone('sands', 'The Lent Sands', patch(2), 'sand', 'sandstone', grass='#b9a45a', amp=8, sound='sand',
      scatter=[sc('sand_rock', .7, 2), sc('palm', .45, 2), sc('dry_well', .12), sc('half_arch', .2), sc('dead_bush', .9, 6), sc('cactus', .7, 3)],
      spawns=[sp('sinker', 10, (1, 2)), sp('staple_beetle', 7, (1, 2)), sp('pocket_hare', 5, (1, 2)), sp('tare', 6, (1, 2)), sp('cutout', 3, (1, 1))]),
    zone('heath', 'The Heath', patch(3), 'grass_block', 'coarse_dirt', grass='#7f8a5c', amp=7, sound='grass',
      scatter=[sc('heather', 1, 34), sc('heath_wall', .5), sc('thorn_tree', .6, 2), sc('blank_sign', .2), sc('tide_grave', .15), sc('peat_stack', .3), sc('fern', .8, 10), sc('standing_stone', .16)],
      spawns=[sp('moor_pony', 9, (2, 4)), sp('cornerman', 5, (1, 1)), sp('drifter', 6, (1, 2)), sp('tare', 6, (1, 2)), sp('cutout', 3, (1, 1))]),
    zone('strand', 'The Strand', patch(2), 'sand', 'sandstone', grass='#8fa06a', water='#2f6c7d', amp=3, sound='sand',
      scatter=[sc('tide_pool', .7, 2), sc('upturned_boat', .35), sc('buoy', .4), sc('net_rack', .35), sc('driftwood', .6, 2), sc('shell_heap', .4)],
      spawns=[sp('slosh', 10, (1, 2)), sp('squatter', 8, (1, 2)), sp('lamplighter', 6, (1, 1)), sp('sinker', 6, (1, 1)), sp('staple_beetle', 5, (1, 2)), sp('lantern_carp', 6, (3, 5))]),
    zone('seam', 'The Seam', patch(3), 'moon_dust', 'moon_core', amp=10, grass='#9aa08a', particles='white_ash', sound='gravel',
      scatter=[sc('moon_rock', .9, 3), sc('crater', .5), sc('bent_girder', .45), sc('small_staple', .3), sc('crack_vent', .5), sc('needle', .3), sc('tethered_tree', .25), sc('lost_luggage', .25), sc('dust_potato_plant', .4, 4), sc('crate_stack', .3), sc('sea_lantern_post', .25)],
      spawns=[sp('sinker', 7, (1, 2)), sp('drifter', 9, (1, 3)), sp('lamplighter', 7, (1, 1)), sp('staple_beetle', 8, (1, 3)), sp('tare', 8, (2, 4)), sp('lantern_carp', 9, (4, 7)), sp('counterweights', 5, (1, 1)), sp('cutout', 4, (1, 2))]),
    # The last zone is what a quilt puts between its plots: the one crack that everything is stapled across.
    zone('crack', 'The Crack', None, 'crack', 'crack_stone', amp=8, grass='#9aa08a'),
  ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('moon_dust', 'Packed Moon Dust', 'sand', [DUST, '#bdb8ad', '#dedad1'], hard=.6)
block('moon_core', 'Old Moon', 'stone', ['#a4a19b', '#8b8883', '#bbb8b0'], hard=1.6)
block('dust_brick', 'Dust Brick', 'bricks', [DUST, '#a9a498', '#dfdbd2'], shape='set')
block('office_tile', 'Yellow Office Tile', 'tiles', [YELLOW, '#c79f22', '#f4d96a'], shape='set')
block('staple_iron_plate', 'Staple Iron Plate', 'plate', [IRON, IRON2, '#7c8794'], shape='set', hard=3)
block('girder', 'Girder', 'grate', [IRON, IRON2, '#8792a0'], shape='pillar', hard=2.5, sound='metal')
block('filing_drawer', 'Filing Drawer', 'planks', ['#8c9078', '#6d715c', BRASS], hard=1.2, sound='metal', use='borrowed_moon:drawer')
block('cut_edge', 'Cut Edge', 'dirt', ['#7a5638', '#5e4029', '#9a7a55'], shape='pillar', hard=.8)
block('harbour_glass', 'Harbour Glass', 'glass', ['#3f8ea3', SEA, '#8fd0dc'], hard=1, light=3)
block('hall_glass', 'Hall Glass', 'glass', ['#e8f0ee', '#b9cfd2', '#ffffff'], hard=1)
block('brass', 'Weighing Brass', 'gold', [BRASS, BRASS2, '#f0cf7a'], shape='set', hard=2, sound='copper')
block('moon_lamp', 'Office Lamp', 'lamp', [LAMP, BRASS, '#ffffff'], light=15, glow=True, hard=.6)
block('heather', 'Heather', 'flower', ['#9a6fa8', '#5e7048', '#c79bd0'], hard=0)
block('dust_potato_plant', 'Dust Potato', 'crop', ['#8ea07a', '#c9b98a', '#e3dccb'], hard=0, drops='dust_potato')
block('staple_scrap', 'Old Staple in Stone', 'ore', ['#a4a19b', IRON, '#8a96a5'], hard=2.4, ore=('staple_iron', 30, 96, 9))
block('district_cord', 'District Cord', 'cloth', ['#b0463c', '#7c2c28', YELLOW], shape='pillar', hard=-1, light=6, use='borrowed_moon:cord')
block('anchor_post', 'Anchor Post', 'metal', [IRON], shape='prop', hard=2, light=4, use='borrowed_moon:post', model=[
  B((3, 0, 3), (10, 2, 10), IRON2, 'metal'), B((6, 2, 6), (4, 10, 4), IRON, 'metal'), B((4, 11, 4), (8, 3, 8), IRON2, 'metal'), B((6, 14, 6), (4, 2, 4), YELLOW, glow=True)])
block('brass_weight', 'Brass Weight, Three Stones', 'gold', [BRASS], shape='prop', hard=2, use='borrowed_moon:post', model=[
  B((2, 0, 2), (12, 9, 12), BRASS, 'metal'), B((4, 9, 4), (8, 2, 8), BRASS2, 'metal'), B((6, 11, 6), (4, 2, 4), BRASS, 'metal'), B((5, 13, 5), (6, 3, 6), '#e4be62', 'metal')])
block('garden_gate', 'A Garden Gate, on Loan', 'planks', ['#5f8a4e'], shape='prop', hard=-1, sound='wood', use='borrowed_moon:gate', model=[
  B((0, 0, 7), (2, 16, 2), '#4f7a40', 'wood'), B((14, 0, 7), (2, 16, 2), '#4f7a40', 'wood'), B((2, 3, 7), (12, 2, 2), '#6f9a5c', 'wood'), B((2, 11, 7), (12, 2, 2), '#6f9a5c', 'wood'),
  B((4, 1, 7), (2, 14, 1), '#7faa6a', 'wood'), B((7, 1, 7), (2, 15, 1), '#7faa6a', 'wood'), B((10, 1, 7), (2, 14, 1), '#7faa6a', 'wood'), B((9, 9, 6), (4, 3, 1), PAPER, 'paper')])
block('drift_crate', 'Drift Crate', 'planks', ['#a5814f'], shape='prop', hard=1.5, sound='wood', use='borrowed_moon:crate', model=[
  B((1, 2, 1), (14, 12, 14), '#a5814f', 'wood'), B((0, 1, 0), (16, 2, 16), WOOD, 'wood'), B((0, 13, 0), (16, 2, 16), WOOD, 'wood'), B((6, 15, 6), (4, 1, 4), '#bfe3ff', glow=True)])
block('loudspeaker', 'Loudspeaker', 'metal', [IRON], shape='prop', hard=1.5, use='borrowed_moon:speaker', model=[
  B((7, 0, 7), (2, 7, 2), IRON2, 'metal'), B((5, 7, 6), (6, 6, 6), IRON, 'metal'), B((3, 5, 2), (10, 10, 4), YELLOW, 'metal'), B((5, 7, 1), (6, 6, 1), INK)])
block('hall_shutter', 'Closed Until Further Notice', 'grate', [IRON2, YELLOW, INK], hard=-1, sound='metal')
block('lit_window', 'Somebody Is Home', 'lamp', ['#8a744c', '#ffc65c', '#fff0b8'], light=11, glow=True, hard=.6, sound='glass', text='Warm from both sides.')
block('dead_lamp', 'Office Lamp, Off', 'lamp', ['#6b6a62', IRON2, '#8c8a80'], hard=.6)
block('main_hatch', 'Hatch on the Main', 'plate', [BRASS, '#4e8c7a', '#ff9a3c'], hard=-1, light=7, use='borrowed_moon:hatch')
block('scale_light', 'Scale Plate, One or Less', 'metal', ['#bfe3ff', '#7fb0d0', '#ffffff'], hard=-1, light=5)
block('scale_true', 'Scale Plate, Three Exactly', 'metal', [PALE, BRASS, '#ffffff'], hard=-1, light=5)
block('scale_five', 'Scale Plate, Five or More', 'metal', ['#6f7a88', IRON2, YELLOW], hard=-1, light=5)
block('down_far', 'A Down, Pointing Very Far Up', 'circuit', ['#8fb7ff', IRON2, '#ffffff'], hard=-1, light=13, glow=True)
block('down_over', 'A Down, Turned Over', 'checker', ['#f4ecff', '#6a5acd', '#ffe07a'], hard=-1, light=12, glow=True, text='Step on it and your down is somewhere else. Step on another one to have it back.')
block('crack', 'The Crack', 'crystal', ['#cfe6ff', '#8fb7ff', '#ffffff'], hard=-1, light=13, glow=True, sound='crystal', text='Moonlight, from the inside. It gives back whatever you drop on it.')
block('crack_stone', 'Cracked Moon', 'ore', ['#a4a19b', '#8fb7ff', '#e8f4ff'], hard=1.8, light=6, glow=True)
block('staple_dark', 'First Staple Iron', 'plate', ['#3b444f', '#262d36', '#5a6572'], shape='set', hard=3, sound='metal')
block('staple_bright', 'Bright Staple Iron', 'plate', ['#8d9aa8', '#66727f', '#c3ccd6'], shape='set', hard=3, sound='metal')
block('staple_rust', 'Old Staple Iron', 'rust', ['#7a5a48', '#a0623a', '#4d4a4c'], hard=2.6, sound='metal')
block('down_side', 'A Down, Leaning', 'circuit', ['#6a5acd', '#2f2a5c', '#ffe07a'], hard=-1, light=9, glow=True, climb=True, text='Walk against it. The wall does not mind.')
block('hawser', 'Hawser', 'cloth', ['#c4a672', '#9a7c4a', '#e2c994'], shape='pillar', hard=1.2, sound='wood', climb=True)
block('hawser_dark', 'Tarred Hawser', 'cloth', ['#7d6440', '#5a4629', '#9a8258'], shape='pillar', hard=1.2, sound='wood', climb=True)
block('district_roof', 'District Roof', 'roof_tiles', ['#3f5a66', '#2c414b', '#5d7c88'], shape='set', hard=1.4)
block('sewn_turf', 'Sewn Turf', 'grass', ['#6fa04e', '#5b8a3f', '#8abb63'], hard=.6)
block('sewn_soil', 'Soil on Loan', 'dirt', ['#7a5638', '#5e4029', '#9a7a55'], hard=.6)
block('loose_staple', 'The Loose Staple', 'metal', ['#a0623a', '#c3ccd6', '#3b444f'], hard=-1, light=6, glow=True, use='borrowed_moon:tear', text='It has been working its way out for years.')
block('copier', 'Copying Press', 'metal', ['#6f7d8a', BRASS, PAPER], hard=-1, light=8, glow=True, use='borrowed_moon:copier', text='Makes a copy of whatever house is on file. Copies are light. Sneak to throw.')
block('tide_mark', 'High Water Mark', 'stripes', ['#2f6c7d', '#e9e6de', '#8fd0dc'], hard=1.2)
block('down_up', 'A Down, Pointing Up', 'circuit', [BRASS, IRON2, '#ffe07a'], hard=-1, light=11, glow=True)

# --- things -----------------------------------------------------------------------------------------------------------
item('plumb', 'The Plumb', 'charm', [IRON, BRASS, '#aab4c0'], kind='tool', stack=1, use='borrowed_moon:plumb', lore='Right-click a post, a brass weight or a creature: one stone goes to you, and you get heavier. Sneak and right-click: one stone goes to it, and you get lighter.')
item('tide_kite', 'Tide Kite', 'cloth', ['#e8dcc0', '#b0463c', SEA], kind='tool', stack=1, use='borrowed_moon:kite', lore='Right-click in the air while you weigh one stone or less: a push the way you look.')
item('tether', 'Tether', 'hook', [IRON, '#d8c9a0', BRASS], kind='tool', stack=1, use='borrowed_moon:tether', lore='Right-click something up to 24 blocks away: the lighter end moves. Try to know which end you are.')
item('weighted_boots', 'Weighted Boots', 'boots', [IRON2, IRON, BRASS], kind='tool', stack=1, use='borrowed_moon:boots', lore='Right-click: two stones heavier. Right-click again: off. On the Moon only.')
item('staple_iron', 'Staple Iron', 'ingot', [IRON, IRON2, '#93a0ae'], lore='Has held two countries together for 139 years.')
item('lunar_fragment', 'Lunar Fragment', 'shard', ['#f3f1ea', '#b9c4d6', '#ffffff'], lore='A chip of the real one.')
item('true_weight', 'True Weight', 'bell', ['#9aa3ad', IRON, '#d5dbe2'], lore='Lead. Exactly what it says it is.')
item('bag_silk', 'Bag Silk', 'cloth', ['#dfe6ea', '#b4c4cf', '#ffffff'], lore='Weighs less than nothing, by a very little.')
item('fish_oil', 'Seam Oil', 'bottle', ['#d3b45a', '#8a6a2a', '#f1e2a0'], lore='From a fish that never met water.')
item('stone_chit', 'Stone Chit', 'coin', ['#d8d3c6', IRON, BRASS], lore='One stone, owed.', stack=99)
item('saw_wheel', 'Saw Wheel', 'gear', ['#aab4c0', IRON2, '#e8c33b'], kind='curio', lore='Still warm. Has cut eleven villages, none of them on purpose.')
item('gate_item', 'Garden Gate', 'tool', ['#6f9a5c', '#4f7a40', PAPER], kind='key', stack=1, lore='Green once. The slip says: District Two, one gate, small.')
item('slip_farm', 'Loan Slip: The Farm', 'letter', [PAPER, YELLOW, '#b0463c'], kind='letter', stack=1, lore='One farm, with lane. Vacant land. Lender not at home. Extended 139 times.')
item('slip_lamps', 'Loan Slip: One Main, Warm', 'letter', [PAPER, YELLOW, '#b0463c'], kind='letter', stack=1, lore='One pipe, with contents. Lender not at home. Under Contents somebody has written: warmth, assorted.')
item('slip_harbour', 'Loan Slip: One Sea, Near Side', 'letter', [PAPER, YELLOW, '#b0463c'], kind='letter', stack=1, lore='One harbour, with sea. Far shore not included. Lender not at home.')
item('cloth_scrap', 'Scrap of Cloth', 'letter', ['#a8624a', '#7a4434', PAPER], kind='letter', stack=1, lore='Whoever is on this line. We are cold. West furnace. There is a coat button sewn to it, so that it would sink.')
item('next_slip', 'The Next Slip', 'letter', ['#ffffff', YELLOW, INK], kind='letter', stack=1, lore='One valley, 96 by 96, with river. Vacant land. Lender not at home. The sketch shows eleven roofs and a washing line.')
item('book_of_cuts', 'The Book of Cuts', 'book', [IRON2, YELLOW, PAPER], kind='letter', stack=1, lore='District Three, cut in the second year. By far the largest. Origin: none recorded. Claim: none possible.')
item('stair_knocker', 'A Loose Knocker', 'key', [BRASS, BRASS2, '#f0cf7a'], kind='curio', stack=1, lore='A small brass stair, five steps. It came off in your hand. It does not say which door in the world it belongs to.')
item('testimony', 'Page of the Weigh Book', 'letter', [PAPER, '#c9bf9f', INK], kind='letter', stack=1,
  lore='Between second and third bell, eight weights, each greater than a world, went through one door. The door was shut from this side. Signed for by the House of Heaven. Nine lines. Eight are struck through. Beside the ninth, small: still moving.')
item('pim_form', 'Form for a Number', 'ticket', [PAPER, YELLOW, INK], kind='key', stack=1, lore='Name: Pim. District: None. Birthplace: the pen has been put down here and picked up again.')
item('hen_crate', 'A Very Small Hen', 'egg', ['#efe0c0', '#b0463c', YELLOW], kind='key', stack=1, lore='Normal size, in fact. Up here nobody has seen one.')
item('ines_stamp', "Ines's Own Stamp", 'seal', ['#b0463c', '#6f2622', PAPER], kind='curio', stack=1, lore='RETURNED. The ink pad is worn in the shape of one use.')
item('rafe_cup', 'One Cup Too Many', 'bowl', ['#7f9aa8', '#50646f', '#dfe8ec'], kind='curio', stack=1, lore='He says you may as well have it. He will only put it out again.')
food('stilt_milk', 'Stilt Milk', 'bottle', ['#fbf8ee', '#cfd8da', '#ffffff'], 4, .6, [('slow_falling', 60, 0)], lore='Milked from a ladder.')
food('stilt_cheese', 'Stilt Cheese', 'bread', ['#f2dd8f', '#c9a94e', '#fff4c4'], 7, .9, [('slow_falling', 30, 0)], lore='A tall cheese. They cut it lying down.')
food('dust_potato', 'Dust Potato', 'root', ['#cdbf9c', '#a08f6a', '#e6dcc2'], 8, 1.0, [('resistance', 20, 0)], lore='Very filling. You will feel it on the stairs.')
food('carp_pie', 'Carp Pie', 'bread', ['#d59a4e', '#8c5a26', '#f3cf8e'], 9, .9, [('jump_boost', 180, 1)], lore='Hold it down while you eat.')
food('level_tea', 'Level Tea', 'bowl', ['#a86a34', '#efe8d6', '#d8a45c'], 3, .8, [('regeneration', 8, 0), ('speed', 60, 0)], lore='Weighed twice, so that you know what you had.')

family('lunaris', 'Lunaris', 'moon', ['#dfe3ee', IRON, '#8fb7ff'], metal='staple_iron', boss='lunar_fragment', puzzle='true_weight',
  text='Every hit moves a stone. The third lifts them off their feet. Strike down, and everything you took lands at once.',
  sword='Lunaris Sword', bow='Lunaris Bow', staff='Lunaris Staff', daggers='Lunaris Daggers', hammer='Tidewall', catalyst='Tide Post', alt={'hammer': 'shield', 'catalyst': 'totem'})
armour('registry', 'Registry', [IRON, YELLOW, '#dfe3ee'], heavy="Bailiff's Plate", medium="Surveyor's Coat", light='Drift Silks', effect='borrowed_moon:glide', text='The first blow of a fight that would throw you becomes a glide you can steer.')
accessory('ear_bone', 'Ear Bone of an Older Whale', 'bone', ['#efe9d8', '#b9ad8c', SEA], slot='amulet', effect='borrowed_moon:ear', text='A low note, a moment before something heavy falls on you. Heavy blows hurt less.')
accessory('paperweight', 'The Paperweight', 'stone', [BRASS, BRASS2, '#f0cf7a'], effect='borrowed_moon:paperweight', text='Borrowed weight cannot make you lighter than two stones. Blows throw you less far.')
accessory('clerks_cuff', "Clerk's Cuff", 'cloth', [INK, PAPER, YELLOW], slot='ring', effect='borrowed_moon:cuff', text='What you borrow, you keep a little longer. Each hit you land mends you slightly.')

recipe('dust_brick', 4, 'moon_dust*4')
recipe('office_tile', 4, 'dust_brick*4', 'yellow_dye')
recipe('staple_iron_plate', 4, 'staple_iron*2', 'dust_brick*2')
recipe('girder', 4, 'staple_iron*3')
recipe('brass', 4, 'staple_iron*1', 'copper_ingot*2')
recipe('harbour_glass', 4, 'glass*4', 'fish_oil*1')
recipe('hall_glass', 4, 'glass*4', 'moon_dust*1')
recipe('moon_lamp', 2, 'glowstone_dust*2', 'glass*1', 'staple_iron*1')
recipe('anchor_post', 1, 'staple_iron*4', 'true_weight*1')
recipe('brass_weight', 1, 'brass*3')
recipe('drift_crate', 1, 'bag_silk*3', 'oak_planks*4')
recipe('filing_drawer', 2, 'oak_planks*3', 'staple_iron*1')
recipe('loudspeaker', 1, 'staple_iron*2', 'redstone*1')
recipe('plumb', 1, 'staple_iron*2', 'string*1')
recipe('tide_kite', 1, 'bag_silk*4', 'stick*2', 'string*2')
recipe('tether', 1, 'staple_iron*2', 'string*4', 'true_weight*1')
recipe('weighted_boots', 1, 'staple_iron*4', 'leather*2')
recipe('stilt_cheese', 1, 'stilt_milk*2', at='cook')
recipe('carp_pie', 1, 'cod*1', 'wheat*2', at='cook')
recipe('level_tea', 1, 'heather*2', 'stilt_milk*1', at='cook')

COMMON = [('stone_chit', 3, 9, .9), ('dust_potato', 1, 3, .5), ('loan_slips', 1, 1, .35)]
loot('office', COMMON + [('minecraft:paper', 2, 6, .7), ('staple_iron', 1, 3, .5), ('level_tea', 1, 2, .3)])
loot('farm', COMMON + [('wheat', 3, 9, .8), ('stilt_milk', 1, 2, .7), ('stilt_cheese', 1, 2, .4), ('apple', 1, 4, .5)])
loot('engine', COMMON + [('staple_iron', 2, 5, .8), ('redstone', 2, 6, .4), ('true_weight', 1, 1, .2)])
loot('boat', COMMON + [('cod', 1, 4, .7), ('fish_oil', 1, 3, .6), ('string', 2, 5, .5), ('carp_pie', 1, 1, .4)])
loot('home', [('stone_chit', 1, 3, .4), ('loan_slips', 1, 1, .45), ('bread', 1, 2, .3), ('candle', 1, 3, .5), ('leather', 1, 2, .4)])
loot('scale', COMMON + [('true_weight', 1, 1, 1), ('staple_iron', 2, 5, .8), ('bag_silk', 1, 2, .5)])
loot('vault', [('true_weight', 2, 3, 1), ('staple_iron', 5, 9, 1), ('stone_chit', 10, 20, 1), ('lunar_fragment', 1, 1, .25), ('loan_slips', 1, 1, .8)])

# --- creatures --------------------------------------------------------------------------------------------------------
EYE = '#f7f4e6'


def legs2(x, y, w, color, pattern='plain', z=0, foot=None):
    """A left and a right leg with the joint at height y."""
    return [P(f'leg{i}', (s * x, y, z), [B((-w / 2, -y, -w / 2), (w, y, w), color, pattern)] + ([B((-w / 2 - .5, -y, -w / 2 - 2), (w + 1, 1.5, w + 2), foot, 'metal')] if foot else []), role='leg') for i, s in enumerate((-1, 1))]


mob('tare', 'Tare', hits=3, hurts='light', speed=1.25, size=1.0, box=(.8, 1.2), voice='metal', gesture='grab', body=[
  P('body', (0, 9, 0), [B((-5, -5, -5), (10, 10, 10), '#d7cfb8', 'fur'), B((-6, -4, -4), (12, 8, 8), '#c9c0a6', 'fur'), B((-4, -1, -5.6), (8, 4, 1), EYE, 'eyes')], role='body'),
  P('hook', (0, 14, 0), [B((-1, 0, -1), (2, 7, 2), IRON, 'metal'), B((-1, 6, -7), (2, 2, 7), IRON, 'metal'), B((-1, 1, -8), (2, 6, 2), IRON, 'metal'), B((-1, 1, -6), (2, 2, 2), '#aab4c0', 'metal')], role='head'),
  *legs2(2.5, 4, 2, INK, foot=IRON2), P('arm0', (-6, 9, 0), [B((-2, -5, -1), (2, 6, 2), '#c9c0a6', 'fur')], role='arm'), P('arm1', (6, 9, 0), [B((0, -5, -1), (2, 6, 2), '#c9c0a6', 'fur')], role='arm')],
  traits=['steals', 'pack'], attacks=[atk('leap', windup=16, cooldown=70, range=6, radius=2, gauge=-1, tell='MINE', color='#c89b3c')],
  drops=[('stone_chit', 1, 3, .8), ('moon_dust', 0, 2, .3)], text='Hooks a stone off you and runs. Greedy ones run slowly.')

mob('sinker', 'Sinker', hits=5, speed=1.1, size=1.2, box=(1.5, 1.0), move='walk', voice='beast', body=[
  P('body', (0, 6, 0), [B((-5, -5, -14), (10, 9, 24), '#8d94a0', 'scales'), B((-4, -6, -12), (8, 2, 20), '#d5d3cb', 'plain'), B((-1, 4, -4), (2, 9, 8), '#6b7280', 'scales'), B((-1, 11, 0), (2, 3, 6), '#6b7280', 'scales')], role='body'),
  P('jaw', (0, 4, -14), [B((-4, -3, -6), (8, 3, 7), '#6b7280', 'scales'), B((-3, 0, -5), (6, 1, 5), '#f4f0e4', 'bone')], role='jaw'),
  P('head', (0, 6, -14), [B((-4.5, -1, -7), (9, 5, 8), '#8d94a0', 'scales'), B((-5, 1, -5), (10, 2, 2), '#f0d060', glow=True)], role='head'),
  P('tail', (0, 6, 10), [B((-2, -2, 0), (4, 5, 8), '#8d94a0', 'scales'), B((-1, -5, 7), (2, 13, 4), '#6b7280', 'scales')], role='tail'),
  P('fin0', (-5, 3, -4), [B((-7, -1, 0), (7, 1, 6), '#6b7280', 'scales')], role='wing'), P('fin1', (5, 3, -4), [B((0, -1, 0), (7, 1, 6), '#6b7280', 'scales')], role='wing')],
  traits=['ambush'], attacks=[atk('custom', hook='sinker', windup=18, cooldown=60, range=5, tell='SNAP', color='#e8c33b')],
  drops=[('fish_oil', 1, 1, .6), ('stone_chit', 1, 3, .5)], text='Strikes at heavy steps. It cannot feel you when you are Light.')

mob('drifter', 'Drifter', hits=4, hurts='light', speed=.8, move='float', size=1.3, box=(1.2, 1.9), voice='ghost', gesture='grab', body=[
  P('bag', (0, 18, 0), [B((-6, 0, -6), (12, 11, 12), '#e4eaf0', 'cloth'), B((-7, 2, -5), (14, 7, 10), '#d3dde6', 'cloth'), B((-4, 10, -4), (8, 3, 8), '#f4f7fa', 'cloth'), B((-3, 3, -6.6), (6, 3, 1), INK, 'eyes')], role='bob'),
  *[P(f'arm{i}', (x, 18, z), [B((-1, -15 - i % 2 * 3, -1), (2, 15 + i % 2 * 3, 2), '#b9c9d6', 'cloth')], role='sway') for i, (x, z) in enumerate(((-5, -4), (5, -4), (-5, 4), (5, 4), (0, 0)))]],
  attacks=[atk('custom', hook='wrap', windup=20, cooldown=110, range=3, tell='UP WE GO', color='#bfe3ff')],
  drops=[('bag_silk', 1, 2, .7)], text='Wraps around you and rises. Be too heavy for it.')

mob('counterweights', 'Counterweights', hits=6, speed=.9, move='hop', size=1.2, box=(1.7, 1.7), voice='metal', gesture='charge', body=[
  P('pulley', (0, 20, 0), [B((-1, 0, -3), (2, 6, 6), BRASS, 'metal'), B((-9, 2, -1), (18, 2, 2), IRON2, 'metal')], role='body'),
  P('ball0', (-9, 21, 0), [B((-.5, -8, -.5), (1, 8, 1), '#aab4c0', 'metal'), B((-5, -18, -5), (10, 10, 10), IRON, 'metal'), B((-3, -14, -5.6), (6, 3, 1), EYE, 'eyes'), B((-3, -21, -1), (2, 3, 2), INK), B((1, -21, -1), (2, 3, 2), INK)], role='sway'),
  P('ball1', (9, 21, 0), [B((-.5, -4, -.5), (1, 4, 1), '#aab4c0', 'metal'), B((-5, -14, -5), (10, 10, 10), IRON2, 'metal'), B((-3, -10, -5.6), (6, 3, 1), EYE, 'eyes'), B((-3, -17, -1), (2, 3, 2), INK), B((1, -17, -1), (2, 3, 2), INK)], role='sway')],
  attacks=[atk('slam', windup=22, cooldown=70, range=4, radius=3, tell='ONE DOWN'), atk('leap', windup=20, cooldown=90, range=8, radius=3, tell='ONE UP')],
  drops=[('staple_iron', 1, 2, .5), ('stone_chit', 2, 4, .6)], text='When one goes down, the other goes up. They have never agreed on lunch.')

mob('cornerman', 'Cornerman', hits=5, speed=1.0, move='climb', size=1.15, box=(.7, 2.3), voice='paper', gesture='throw', body=[
  P('body', (0, 20, 0), [B((-3, 0, -2), (6, 14, 4), '#2b3040', 'cloth'), B((-1, 2, -2.6), (2, 10, 1), PAPER, 'paper')], role='body'),
  P('neck', (0, 34, 0), [B((-1.5, 0, -1.5), (3, 4, 3), '#d8cbb4', 'skin'), B((-1.5, 3, -9), (3, 3, 9), '#d8cbb4', 'skin')], role='head'),
  P('face', (0, 36, -9), [B((-3, -4, -5), (6, 7, 5), '#d8cbb4', 'skin'), B((-3, -1, -5.6), (6, 2, 1), INK, 'eyes'), B((-4, 3, -6), (8, 1, 7), '#2b3040', 'cloth'), B((-3, 4, -5), (6, 3, 5), '#2b3040', 'cloth')], parent='neck', role='bob'),
  *[P(f'arm{i}', (s * 4, 33, 0), [B((-1, -20, -1), (2, 20, 2), '#2b3040', 'cloth'), B((-1, -24, -1), (2, 4, 2), '#d8cbb4', 'skin')], role='arm') for i, s in enumerate((-1, 1))], *legs2(2, 20, 2, '#1f2330', 'cloth')],
  traits=['climbs'], attacks=[atk('rain', windup=20, cooldown=80, range=14, count=3, radius=3, look='filing_drawer', tell='BELOW!', color='#8c9078')],
  drops=[('minecraft:paper', 1, 3, .6), ('stone_chit', 1, 4, .6)], text='Lives where the wall meets the ceiling and drops things. Give it a stone. It remembers where down is.')

mob('slosh', 'Slosh', hits=5, speed=.95, move='hop', size=1.4, box=(1.3, 1.3), voice='slime', gesture='charge', body=[
  P('water', (0, 8, 0), [B((-8, -8, -8), (16, 16, 16), '#4d9fb8', 'glass'), B((-9, 6, -5), (18, 2, 10), '#bfe6ee', 'plain'), B((-6, 8, -8.5), (5, 2, 5), '#e8f7fa', 'plain')], role='body'),
  P('fish', (0, 8, 0), [B((-2, -2, -5), (4, 5, 8), '#f08a3c', 'scales'), B((-1, -3, 3), (2, 7, 3), '#d06a24', 'scales'), B((-2.6, 0, -4), (5, 2, 2), INK, 'eyes')], role='bob')],
  traits=['weak:charge'], attacks=[atk('charge', windup=20, cooldown=80, range=10, speed=1.1, length=10, effect='slowness:3:1', tell='SPLOSH', color=SEA)],
  drops=[('cod', 0, 1, .6), ('fish_oil', 0, 1, .3)], text='A cube of borrowed sea. The fish has not been told.')

mob('staple_beetle', 'Staple Beetle', hits=6, speed=.9, size=1.1, box=(1.4, 1.1), voice='metal', gesture='charge', body=[
  P('body', (0, 9, 0), [B((-3, 2, -10), (6, 5, 20), IRON, 'metal'), B((-3, -8, -13), (6, 14, 4), IRON, 'metal'), B((-3, -8, 9), (6, 14, 4), IRON, 'metal'), B((-2, -9, -12), (4, 2, 2), '#c3ccd6', 'metal'), B((-2, -9, 10), (4, 2, 2), '#c3ccd6', 'metal'), B((-3.5, 6, -6), (7, 2, 12), YELLOW, 'stripes')], role='body'),
  P('head', (0, 13, -13), [B((-3, -2, -4), (6, 5, 4), IRON2, 'metal'), B((-3, 0, -4.6), (6, 2, 1), '#ffb84a', 'eyes', glow=True)], role='head'),
  *[P(f'leg{i}', (s * 3, 9, z), [B((-1 if s < 0 else 0, -1, -1), (1, 2, 2), INK), B((-5 if s < 0 else 0, 0, -1), (5, 1, 1), INK), B((-5 if s < 0 else 4, -9, -1), (1, 9, 1), INK)], role='leg') for i, (s, z) in enumerate(((-1, -5), (1, -5), (-1, 0), (1, 0), (-1, 5), (1, 5)))]],
  traits=['front_armour'], attacks=[atk('custom', hook='staple', windup=20, cooldown=90, range=3, tell='KA-CHUNK', color=IRON)],
  drops=[('staple_iron', 1, 1, .8)], text='Thinks you are two things that ought to be one. Move a stone and you pull free.')

mob('cutout', 'The Cutout', hits=5, hurts='normal', speed=1.0, move='float', size=1.3, box=(2.2, .5), voice='chalk', gesture='grab', body=[
  P('square', (0, 2, 0), [B((-14, 0, -14), (28, 1, 5), '#f4f2ea', 'chalk'), B((-14, 0, 9), (28, 1, 5), '#f4f2ea', 'chalk'), B((-14, 0, -9), (9, 1, 18), '#f4f2ea', 'chalk'), B((5, 0, -9), (9, 1, 18), '#f4f2ea', 'chalk'), B((-3, 0, -9), (2, 1, 4), '#f4f2ea', 'chalk'), B((-5, 0, 2), (3, 1, 7), '#f4f2ea', 'chalk'), B((2, 0, 2), (3, 1, 7), '#f4f2ea', 'chalk')], role='bob'),
  P('dots', (0, 4, 0), [B((-15, 0, -15), (2, 3, 2), '#4a78c8', 'chalk'), B((13, 0, -15), (2, 3, 2), '#4a78c8', 'chalk'), B((-15, 0, 13), (2, 3, 2), '#4a78c8', 'chalk'), B((13, 0, 13), (2, 3, 2), '#4a78c8', 'chalk')], role='spin')],
  traits=['immune:arrows', 'blanks'], attacks=[atk('custom', hook='fall_up', windup=24, cooldown=80, range=3, tell='CUT HERE', color='#f4f2ea')],
  drops=[('ink_sac', 1, 2, .8)], text='A chalk square with a hole the shape of a person. What stands inside falls upward.')

mob('stilt_cow', 'Stilt Cow', mood='calm', hits=4, speed=.7, size=1.0, box=(1.1, 3.4), voice='beast', drops=[('stilt_milk', 1, 1, .8), ('leather', 0, 2, .5)],
  body=quad('#f1ece0', '#6b4a34', length=18, height=11, leg=38, head='cow', horns='#d8cbb4', tail='#6b4a34', pattern='spots'), text='An ordinary cow whose legs kept growing. Milked from a ladder.')
mob('lantern_carp', 'Lantern Carp', mood='calm', hits=2, speed=.6, move='float', size=1.0, box=(.8, .7), voice='fish', drops=[('cod', 1, 1, .7)], body=[
  P('body', (0, 6, 0), [B((-3, -3, -7), (6, 7, 12), '#ff9d4a', 'scales', glow=True), B((-2, -4, -5), (4, 1, 8), '#ffe0a0', glow=True), B((-1, 4, -3), (2, 3, 6), '#e8702a', 'scales'), B((-3.6, 0, -6), (7, 2, 2), INK, 'eyes')], role='bob'),
  P('tail', (0, 6, 5), [B((-1, -4, 0), (2, 9, 5), '#e8702a', 'scales')], role='tail'), P('note', (0, 2, 0), [B((-.5, -5, -.5), (1, 5, 1), '#d8c9a0', 'cloth'), B((-2, -9, -.5), (4, 4, 1), PAPER, 'letters')], role='sway')], text='Children tie notes to them. Nobody has had an answer yet.')
mob('moor_pony', 'Moor Pony', mood='shy', hits=4, speed=1.1, size=1.0, box=(1.1, 1.3), voice='beast', drops=[('leather', 0, 2, .6)],
  body=quad('#8a6a4c', '#4a3626', length=17, height=10, leg=9, head='horse', tail='#3a2a1e', pattern='fur') + [P('mane', (0, 20, -7), [B((-2, 0, -3), (4, 5, 9), '#3a2a1e', 'fur'), B((-5, -4, 2), (10, 3, 10), '#9a7a5a', 'fur')], role='sway')], text='They all face the same way to sleep.')
mob('squatter', 'Squatter', hits=7, hurts='heavy', speed=.75, size=1.4, box=(2.0, 2.0), voice='stone', gesture='shell', body=[
  P('house', (0, 8, 2), [B((-9, 0, -8), (18, 13, 17), '#e4dccb', 'stone'), B((-10, 13, -9), (20, 3, 19), '#8c3a2a', 'wood'), B((-7, 16, -6), (14, 3, 13), '#a0483a', 'wood'), B((-4, 19, -3), (8, 3, 7), '#8c3a2a', 'wood'), B((5, 15, 3), (4, 10, 4), '#7a5a48', 'stone'), B((-6, 5, -8.6), (4, 5, 1), '#ffd25a', glow=True), B((2, 0, -8.6), (4, 9, 1), '#5a3a26', 'wood')], role='body'),
  P('head', (0, 6, -7), [B((-4, -2, -5), (8, 5, 6), '#c8553a', 'scales'), B((-3, 3, -4), (1, 5, 1), '#c8553a'), B((2, 3, -4), (1, 5, 1), '#c8553a'), B((-3.5, 8, -4.5), (2, 2, 2), INK, 'eyes'), B((1.5, 8, -4.5), (2, 2, 2), INK, 'eyes')], role='head'),
  P('arm0', (-9, 7, -6), [B((-6, -2, -8), (6, 5, 9), '#d9664a', 'scales'), B((-6, -2, -13), (2, 4, 5), '#e8846a', 'scales'), B((-2, -2, -13), (2, 4, 5), '#e8846a', 'scales')], role='arm'), P('arm1', (9, 7, -6), [B((0, -2, -5), (4, 4, 6), '#d9664a', 'scales'), B((0, -2, -9), (1.5, 3, 4), '#e8846a', 'scales'), B((2.5, -2, -9), (1.5, 3, 4), '#e8846a', 'scales')], role='arm'),
  *[P(f'leg{i}', (sx * 8, 6, z), [B((-6 if sx < 0 else 0, -1, -1), (6, 2, 2), '#c8553a', 'scales'), B((-7 if sx < 0 else 5, -6, -1), (2, 7, 2), '#a8442e', 'scales')], role='leg') for i, (sx, z) in enumerate(((-1, -3), (1, -3), (-1, 3), (1, 3), (-1, 8), (1, 8)))]],
  traits=['front_armour'], attacks=[atk('melee', windup=18, cooldown=45, range=3.5, arc=140, tell='SNIP'), atk('charge', windup=24, cooldown=110, range=10, length=9, tell='VISITORS', color='#c8553a')],
  drops=[('stone_chit', 1, 3, .6), ('staple_iron', 0, 1, .5)], text='A crab that moved into somebody\'s cottage. It keeps the lamp on. Lift the house and there is not much crab.')
mob('lamplighter', 'Lamplighter', hits=5, hurts='normal', speed=.8, move='float', size=1.2, box=(1.5, 1.4), voice='fish', gesture='bite', body=[
  P('body', (0, 8, 0), [B((-6, -5, -7), (12, 11, 15), '#2b3a4a', 'scales'), B((-5, -6, -5), (10, 2, 11), '#1e2a36', 'scales'), B((-6.5, 2, -5), (13, 3, 2), '#e8f4ff', 'eyes', glow=True), B((-1, 6, -2), (2, 3, 8), '#3f5a66', 'scales')], role='bob'),
  P('jaw', (0, 5, -5), [B((-5.5, -4, -5), (11, 3, 8), '#24323f', 'scales'), B((-5, -1, -5), (10, 2, 1), '#efe9d8', 'bone')], role='jaw'), P('tail', (0, 8, 8), [B((-1, -5, 0), (2, 11, 7), '#3f5a66', 'scales')], role='tail'),
  P('rod', (0, 14, -4), [B((-.5, 0, -.5), (1, 7, 1), BRASS, 'metal'), B((-.5, 6, -9), (1, 1, 9), BRASS, 'metal'), B((-2.5, 2, -11), (5, 4, 5), YELLOW, 'metal'), B((-2, .5, -10.5), (4, 2, 4), '#fff2b0', glow=True)], role='sway')],
  traits=['ambush'], attacks=[atk('pull', windup=26, cooldown=120, range=10, radius=9, tell='COME AND SIGN', color='#fff2b0'), atk('melee', windup=16, cooldown=40, range=3, tell='CHOMP')], drops=[('fish_oil', 0, 1, .7), ('stone_chit', 1, 2, .5)], text='From far away it is a desk lamp somebody left on. Heavy ones do not get pulled in.')
mob('pocket_hare', 'Pocket Hare', mood='shy', hits=2, speed=1.3, move='hop', size=.8, box=(.5, .8), voice='squeak', drops=[('rabbit', 0, 1, .5)], body=[
  P('body', (0, 5, 0), [B((-3, -3, -3), (6, 6, 9), '#e8e4da', 'fur'), B((-2, 1, 5), (4, 4, 3), '#ffffff', 'fur')], role='body'), P('head', (0, 9, -3), [B((-2.5, -2, -5), (5, 5, 5), '#e8e4da', 'fur'), B((-2.6, 0, -5.4), (5.2, 2, 1), INK, 'eyes')], role='head'),
  P('ear0', (-1.5, 12, -4), [B((-1, 0, 0), (2, 10, 1), '#d9b8b0', 'fur')], role='ear'), P('ear1', (1.5, 12, -4), [B((-1, 0, 0), (2, 10, 1), '#d9b8b0', 'fur')], role='ear'), *legs2(2, 3, 2, '#cfcabd', 'fur', z=-1)], text='Weighs nothing. Has to be held down.')


# --- minibosses -------------------------------------------------------------------------------------------------------
miniboss('reverend', 'Reverend', 'The rooster of District Two', hits=45, hurts='normal', speed=1.15, size=1.5, box=(1.9, 4.0), voice='bird', arena=10, body=[
  P('body', (0, 22, 0), [B((-8, -8, -10), (16, 15, 20), '#a8482c', 'feathers'), B((-7, -10, -9), (14, 3, 16), '#5a2a1e', 'feathers'), B((-6, 4, -12), (12, 9, 8), '#d98a3a', 'feathers')], role='body'),
  P('head', (0, 34, -9), [B((-4, 0, -4), (8, 11, 8), '#e0a04a', 'feathers'), B((-2, 4, -9), (4, 3, 5), '#e8c33b', 'bone'), B((-1, 10, -5), (2, 6, 10), '#d03a2e', 'cloth'), B((-2, -2, -7), (4, 5, 2), '#d03a2e', 'cloth'), B((-4.5, 6, -3), (9, 2, 2), INK, 'eyes')], role='head'),
  P('tail', (0, 27, 9), [B((-2, 0, 0), (4, 16, 6), '#1f4a44', 'feathers'), B((-6, -2, 0), (4, 13, 5), '#2c6a5c', 'feathers'), B((2, -2, 0), (4, 13, 5), '#2c6a5c', 'feathers'), B((-1.5, 13, 4), (3, 5, 8), '#1f4a44', 'feathers')], role='tail'),
  P('wing0', (-8, 26, -2), [B((-3, -11, -5), (3, 12, 14), '#7a3422', 'feathers')], role='wing'), P('wing1', (8, 26, -2), [B((0, -11, -5), (3, 12, 14), '#7a3422', 'feathers')], role='wing'),
  *[P(f'leg{i}', (s * 4, 14, 0), [B((-1.5, -14, -1.5), (3, 14, 3), '#e8c33b', 'bone'), B((-3, -14, -7), (6, 2, 9), '#e8c33b', 'bone'), B((-1, -9, 1), (2, 2, 4), '#cfa62c', 'bone')], role='leg') for i, s in enumerate((-1, 1))]],
  tip='When he crows, everybody lighter than five stones flies up. Right-click him three times with the plumb: you are heavy, and he goes limp for four seconds. Hit him then.',
  music='miniboss', encore=[atk('custom', hook='crow', windup=34, cooldown=200, range=30, tell='DOODLE-DOO', color='#e8c33b'), atk('rain', windup=30, cooldown=160, range=20, count=8, radius=9, look='hay_block', tell='HARVEST', color='#e8c33b')],
  phases=[phase(1.0, [atk('custom', hook='crow', windup=30, cooldown=160, range=16, tell='COCK-A-', color='#e8c33b'), atk('slam', windup=22, cooldown=60, range=5, radius=4, tell='STAMP'), atk('melee', windup=14, cooldown=35, range=4, tell='PECK')], say='He has a very small yard for so much rooster.'),
          phase(.5, [atk('custom', hook='crow', windup=26, cooldown=130, range=16, tell='DOODLE-', color='#e8c33b'), atk('leap', windup=24, cooldown=80, range=12, radius=4, tell='FLAP'), atk('charge', windup=22, cooldown=80, range=12, length=12, tell='HENS FIRST')])],
  start='Reverend ruffles. It takes a while.', end='He sits down, very carefully, on nothing in particular.', drops=[('weathercock', 1, 1, .2), ('feather', 6, 12, 1), ('staple_iron', 2, 4, 1), ('stone_chit', 8, 14, 1)], text='More rooster than barn. He crows, and everything loose jumps.')

PAN = lambda x, n, h: P(f'pan{n}', (x, 44, 0), [B((-.5, -h, -.5), (1, h, 1), '#aab4c0', 'metal'), B((-7, -h - 2, -7), (14, 2, 14), BRASS, 'metal'), B((-7, -h, -7), (14, 1, 1), '#f0cf7a', 'metal'), B((-7, -h, 6), (14, 1, 1), '#f0cf7a', 'metal')], role='sway')
miniboss('bailiff', 'The Bailiff', 'He weighs what you owe', hits=45, hurts='heavy', speed=.8, size=1.4, box=(1.8, 4.6), voice='metal', arena=16, body=[
  P('body', (0, 16, 0), [B((-3, 0, -3), (6, 30, 6), IRON2, 'metal'), B((-6, 8, -4), (12, 14, 8), '#2b3040', 'cloth'), B((-2, 9, -4.6), (4, 12, 1), YELLOW, 'stripes')], role='body'),
  P('beam', (0, 46, 0), [B((-22, -1, -1.5), (44, 3, 3), BRASS, 'metal'), B((-2, 1, -2), (4, 4, 4), '#f0cf7a', 'metal')], role='sway'), PAN(-20, 0, 22), PAN(20, 1, 15),
  P('head', (0, 50, 0), [B((-4, 0, -4), (8, 8, 8), '#c9bda4', 'stone'), B((-4, 3, -4.6), (8, 3, 1), '#ffd25a', 'eyes', glow=True), B((-6, 8, -6), (12, 1, 12), INK, 'cloth'), B((-4, 9, -4), (8, 8, 8), INK, 'cloth'), B((-4.5, 9, -4.5), (9, 2, 9), YELLOW, 'cloth')], role='head'), *legs2(4, 16, 5, IRON2, 'metal', foot=IRON)],
  tip='He weighs what he carries. Sneak (Shift) and right-click him twice with the plumb: two stones too many, and he buckles for six seconds. Hit him then.',
  music='miniboss', encore=[atk('lines', windup=30, cooldown=140, range=18, count=4, length=18, width=2, tell='ITEMISED', color='#c89b3c'), atk('pull', windup=28, cooldown=170, range=18, radius=14, tell='SEIZURE', color='#c89b3c')],
  phases=[phase(1.0, [atk('custom', hook='collect', windup=24, cooldown=120, range=10, tell='DUE.', color='#c89b3c'), atk('melee', windup=20, cooldown=50, range=5, arc=200, tell='BALANCE'), atk('slam', windup=26, cooldown=90, range=6, radius=5, tell='PAID IN FULL')], say='Name. District. Weight.'),
          phase(.45, [atk('custom', hook='collect', windup=22, cooldown=90, range=12, tell='WITH INTEREST', color='#c89b3c'), atk('melee', windup=16, cooldown=36, range=5, arc=300, tell='BALANCE'), atk('slam', windup=26, cooldown=80, range=8, radius=5, rings=2, tell='FINAL NOTICE')])],
  start='You are three stones in arrears.', end='The account is closed. Mind how you go.', drops=[('staple_iron', 3, 6, 1), ('true_weight', 1, 1, .6), ('stone_chit', 15, 25, 1)], text='Takes your stones and keeps them in his pans. Sneak and give him more than he can carry.')

miniboss('kettle', 'Boiler Six', 'Off its bolts, and floating', hits=45, speed=.9, move='float', size=1.5, box=(2.2, 3.2), voice='machine', arena=14, body=[
  P('boiler', (0, 22, 0), [B((-9, 0, -9), (18, 16, 18), '#8c4a30', 'rust'), B((-7, 16, -7), (14, 4, 14), '#a85c3a', 'rust'), B((-3, 20, -3), (6, 4, 6), BRASS, 'metal'), B((-9.5, 5, -9.5), (19, 2, 19), BRASS, 'metal'), B((-5, 7, -9.8), (10, 6, 1), '#ff9a3c', 'eyes', glow=True)], role='bob'),
  P('spout', (9, 32, 0), [B((0, -2, -2), (8, 4, 4), BRASS, 'metal'), B((6, 0, -2), (4, 6, 4), BRASS, 'metal')], role='sway'),
  *[P(f'pipe{i}', (x, 22, z), [B((-1.5, -10, -1.5), (3, 10, 3), '#4e8c7a', 'metal'), B((-2, -12, -2), (4, 2, 4), BRASS, 'metal'), B((-1, -20, -1), (2, 8, 2), '#4e8c7a', 'metal')], role='sway') for i, (x, z) in enumerate(((-6, -6), (6, -6), (-6, 6), (6, 6), (0, 0)))]],
  tip='Take its weight away. Right-click it three times with the plumb, and it goes limp for four seconds. Hit it then.',
  music='miniboss', encore=[atk('slam', windup=30, cooldown=150, range=12, radius=6, rings=3, tell='ROLLING BOIL', color='#ff9a3c'), atk('shoot', windup=24, cooldown=110, range=20, look='moon_lamp', count=7, spread=80, speed=.8, tell='SPIT', color='#ff9a3c')],
  phases=[phase(1.0, [atk('cone', windup=24, cooldown=70, range=9, angle=70, effect='slowness:3:0', tell='HISSS', color='#ffffff'), atk('slam', windup=24, cooldown=90, range=6, radius=5, tell='CLANG'), atk('zone', windup=20, cooldown=120, range=10, radius=3, ticks=100, look='cloud', tell='SCALD', color='#ff9a3c')], say='It has been told to calm down by a valve.'),
          phase(.4, [atk('beam', windup=30, cooldown=110, range=16, length=16, sweep=80, ticks=40, tell='WHISTLE', color='#ffffff'), atk('cone', windup=20, cooldown=60, range=9, angle=100, tell='HISSS', color='#ffffff')])],
  start='Boiler Six is not off.', end='It lets out one long breath, and settles like a cat.', drops=[('staple_iron', 3, 5, 1), ('copper_ingot', 3, 8, 1), ('stone_chit', 8, 14, 1)], text='Floats like a jellyfish with pipes for arms. Take its weight and it drifts up into the cold.')

miniboss('seamwright', 'The Seamwright', 'Mends what is apart', hits=50, hurts='heavy', speed=.85, size=1.6, box=(2.8, 3.4), voice='machine', arena=16, traits=['front_armour'], body=[
  P('arch', (0, 30, 0), [B((-20, 0, -5), (40, 8, 10), IRON, 'metal'), B((-20, -30, -5), (8, 30, 10), IRON, 'metal'), B((12, -30, -5), (8, 30, 10), IRON, 'metal'), B((-18, -32, -3), (4, 3, 6), '#c3ccd6', 'metal'), B((14, -32, -3), (4, 3, 6), '#c3ccd6', 'metal'), B((-12, 8, -4), (24, 3, 8), YELLOW, 'stripes')], role='body'),
  P('head', (0, 28, -2), [B((-5, -10, -5), (10, 10, 10), IRON2, 'metal'), B((-3, -7, -5.7), (6, 4, 1), '#ff6a3c', 'eyes', glow=True)], role='head'),
  P('arm0', (-12, 24, -5), [B((-1, -2, -14), (3, 3, 14), BRASS, 'metal'), B((-1, -8, -16), (3, 8, 3), '#c3ccd6', 'metal')], role='arm'), P('arm1', (12, 24, -5), [B((-2, -2, -14), (3, 3, 14), BRASS, 'metal'), B((-2, -8, -16), (3, 8, 3), '#c3ccd6', 'metal')], role='arm')],
  tip='Its front is armour, so hit it from behind. When it staples your feet down, use the plumb on anything: as soon as one stone moves, you are free.',
  music='miniboss', encore=[atk('lines', windup=30, cooldown=140, range=18, count=6, length=20, width=2, tell='HEM', color='#c3ccd6'), atk('rain', windup=30, cooldown=170, range=20, count=8, radius=10, look='staple_scrap', tell='LOOSE CHANGE', color='#8d9aa8')],
  phases=[phase(1.0, [atk('custom', hook='staple', windup=22, cooldown=80, range=6, tell='KA-CHUNK', color=IRON), atk('lines', windup=28, cooldown=100, range=16, count=2, length=16, width=2, tell='SEAM'), atk('melee', windup=18, cooldown=45, range=5, tell='TACK')], say='Gap found.'),
          phase(.5, [atk('summon', windup=26, cooldown=200, range=20, mob='staple_beetle', count=1, tell='REFILL'), atk('custom', hook='staple', windup=20, cooldown=60, range=6, tell='KA-CHUNK', color=IRON), atk('lines', windup=26, cooldown=80, range=16, count=4, length=18, width=2, tell='SEAMS')])],
  start='Gap found. Closing.', end='No gap. No gap. No...', drops=[('stapler', 1, 1, .2), ('staple_iron', 6, 10, 1), ('true_weight', 1, 1, .5), ('stone_chit', 10, 16, 1)], text='The machine that repairs staples. It thinks you are a gap.')

miniboss('waymark', 'The Waymark', 'It only wants past', hits=40, hurts='heavy', speed=1.7, size=1.5, box=(1.3, 3.0), voice='stone', arena=16, traits=['only_moves_unseen'], body=[
  P('stone', (0, 0, 0), [B((-8, 0, -5), (16, 26, 10), '#9d998f', 'stone'), B((-6, 26, -5), (12, 4, 10), '#aba79c', 'stone'), B((-9, 0, -6), (18, 4, 12), '#7e7b72', 'stone'), B((-5, 12, -5.4), (10, 10, 1), '#c9c5ba', 'plain'), B((-8.5, 3, -4), (4, 4, 8), '#6f8a5a', 'fur')], role='body')],
  tip='It only moves while nobody looks at it. Keep it in view, hit it, and step out of the ring on the ground before it lands.',
  music='miniboss', encore=[atk('rain', windup=30, cooldown=150, range=20, count=6, radius=8, look='moon_core', tell='MILES', color='#9d998f'), atk('lines', windup=30, cooldown=150, range=18, count=3, length=20, width=3, tell='THIS WAY', color='#9d998f')],
  phases=[phase(1.0, [atk('slam', windup=24, cooldown=70, range=4, radius=4, tell='THUD', color='#9d998f'), atk('push', windup=20, cooldown=90, range=6, radius=7, tell='PAST')], say='There is nothing written on it.')],
  start='The milestone is closer than it was.', end='It stops at the very edge, and faces out.', drops=[('moon_core', 4, 8, 1), ('stone_chit', 10, 16, 1), ('loan_slips', 1, 1, 1)], text='A milestone with nothing written on it. It moves when nobody looks, always toward the edge.')

# --- relics ---------------------------------------------------------------------------------------------------------------
relic('last_cut', 'One Square, Borrowed', 'greatsword', ['#c3ccd6', IRON2, YELLOW], skill='Borrowed', cooldown=260,
      text='Cuts a square out of the ground in front of you. Everybody on it falls upward, and then remembers.', lore='The slip on the handle is still blank.', model=[
    B((-1, -8, -1), (2, 14, 2), IRON2, 'metal'), B((-1.5, -9, -1.5), (3, 2, 3), YELLOW, 'metal'), B((-5, 5, -1.5), (10, 3, 3), YELLOW, 'stripes'), B((-2.5, 8, -.8), (5, 22, 1.6), '#aab4c0', 'metal'), B((-1.5, 30, -.8), (3, 3, 1.6), '#aab4c0', 'metal'),
    *[B((2.5, 9 + i * 4, -.6), (2, 2, 1.2), '#e4eaf0', 'metal') for i in range(5)], *[B((-4.5, 11 + i * 4, -.6), (2, 2, 1.2), '#e4eaf0', 'metal') for i in range(5)], B((-.5, 9, -1), (1, 20, 2), '#8fb7ff', 'glow', True)])
relic('anchor_four', 'Anchor Four', 'hammer', ['#6f7d8a', '#2f6c7d', '#8fd0dc'], skill='Weigh Anchor', cooldown=220,
      text='Throws the anchor. Light ones come to you, heavy ones make you come to them. Then the sea arrives.', lore='She does not want it back.', model=[
    B((-1, -10, -1), (2, 30, 2), '#8a6a42', 'wood'), B((-1.5, 18, -1.5), (3, 12, 3), '#6f7d8a', 'metal'), B((-9, 27, -1.5), (18, 3, 3), '#6f7d8a', 'metal'), B((-11, 21, -1.5), (3, 8, 3), '#5a6672', 'metal'), B((8, 21, -1.5), (3, 8, 3), '#5a6672', 'metal'), B((-12.5, 19, -1), (3, 4, 2), '#8d9aa8', 'metal'), B((9.5, 19, -1), (3, 4, 2), '#8d9aa8', 'metal'),
    B((-4, 16, -1), (8, 2, 2), '#8a6a42', 'wood'), B((-2, 26, -2.2), (4, 4, 4.4), '#8fd0dc', 'glow', True)])
relic('good_rod', 'The Good Rod', 'staff', [BRASS, WOOD, '#fff2b0'], skill='To the Ounce', cooldown=300,
      text='Puts what you have lost on one pan and everybody near on the other. The less health you have, the heavier it falls on them, and a little of it comes back.', lore='It was never wrong. That was the trouble.', model=[
    B((-1, -14, -1), (2, 38, 2), WOOD, 'wood'), B((-1.5, 6, -1.5), (3, 2, 3), BRASS, 'metal'), B((-10, 23, -1), (20, 2, 2), BRASS, 'metal'), B((-11, 16, -.5), (1, 7, 1), '#c3ccd6', 'metal'), B((10, 13, -.5), (1, 10, 1), '#c3ccd6', 'metal'), B((-13, 15, -2.5), (5, 1, 5), BRASS, 'metal'), B((8, 12, -2.5), (5, 1, 5), BRASS, 'metal'), B((-2, 24, -2), (4, 5, 4), '#fff2b0', 'glow', True), B((9, 13, -1.5), (3, 2, 3), '#8fb7ff', 'glow', True)])
relic('stapler', 'The Stapler', 'crossbow', [IRON, IRON2, '#ff6a3c'], skill='Ka-Chunk', cooldown=240,
      text='Staples up to five enemies to each other. For ten seconds, a bolt that hits one of them hits the others as well.', lore='Gap found. Closing.', model=[
    B((-2, -8, 0), (4, 8, 3), IRON2, 'metal'), B((-2.5, -1, -3), (5, 20, 5), IRON, 'metal'), B((-2, -3, -5), (4, 20, 2), '#8d9aa8', 'metal'), B((-3, 17, -4), (6, 4, 6), IRON2, 'metal'), B((-7, 14, -2), (14, 2, 2), '#c3ccd6', 'metal'), B((-7, 16, -2), (2, 6, 2), '#c3ccd6', 'metal'), B((5, 16, -2), (2, 6, 2), '#c3ccd6', 'metal'), B((-1, 2, -5.6), (2, 10, 1), '#ff6a3c', 'glow', True)])
relic('weathercock', 'The Weathercock', 'spear', ['#c89b3c', '#8c3a2a', '#ffd25a'], skill='Cock-A-Doodle', cooldown=200,
      text='Crows. Everything loose jumps, everybody else forgets to move. In the air your spear hits twice as hard.', lore='It points at whoever is next.', model=[
    B((-1, -14, -1), (2, 38, 2), '#5a3a26', 'wood'), B((-7, 21, -.8), (14, 1.5, 1.6), BRASS, 'metal'), B((-3, 24, -1.5), (7, 5, 3), '#c89b3c', 'metal'), B((-7, 26, -1), (5, 6, 2), '#8c3a2a', 'metal'), B((3, 28, -1), (3, 4, 2), '#c89b3c', 'metal'), B((6, 29, -.5), (3, 1.5, 1), '#ffd25a', 'glow', True), B((3, 32, -.5), (3, 2, 1), '#d03a2e', 'metal'), B((-.8, 29, -.8), (1.6, 7, 1.6), '#e8e4d8', 'metal')])
relic('pocket_moon', 'The Pocket Moon', 'flail', ['#d9d5cc', IRON, '#8fb7ff'], skill='Tide', cooldown=260,
      text='Lets go of a small moon. It goes round you, and everything goes round it.', lore='Nobody has reported it missing. Nobody has dared to look.', model=[
    B((-1, -9, -1), (2, 17, 2), IRON2, 'metal'), B((-1.5, -10, -1.5), (3, 2, 3), BRASS, 'metal'), B((-.8, 8, -.8), (1.6, 3, 1.6), IRON, 'metal'), B((-.4, 11, -1), (.8, 3, 2), IRON, 'metal'), B((-.8, 14, -.8), (1.6, 3, 1.6), IRON, 'metal'), B((-5, 17, -5), (10, 10, 10), '#d9d5cc', 'stone'), B((-6, 18.5, -3.5), (12, 7, 7), '#cbc6bb', 'stone'), B((-3.5, 18.5, -6), (7, 7, 12), '#cbc6bb', 'stone'), B((-3.5, 16, -3.5), (7, 12, 7), '#cbc6bb', 'stone'), B((-1, 17, -6.3), (1, 10, 12.6), '#8fb7ff', 'glow', True)])
loot('chain_top', [('pocket_moon', 1, 1, 1), ('lunar_fragment', 1, 1, 1), ('stone_chit', 6, 12, 1)])
feat('torn', 'Still Attached', 'Be on a piece of the moon when it leaves, and bring it back')
feat('delivered', 'In Triplicate', 'Throw twenty houses at somebody', count=20)
feat('chain_top', 'Two Links Too Far', 'Stand on the chain above the First Staple', title='the Unweighed', secret=True)
feat('ceiling', 'Upper Lower Street', 'Walk on a street that is hanging from a rock')
feat('low_room', 'Grandfather\'s Net', 'Find what the sea keeps under the quay', secret=True)
feat('staple_top', 'Nought', 'Stand on the crown of the First Staple')
feat('regatta_gold', 'One Person by the End', 'Finish the Crate Regatta in fifty seconds', title='the Beckers')
feat('drop_gold', 'Do Not Aim for the Hall', 'Finish the Long Drop in ten seconds')
feat('ka_chunk', 'All Stapled', 'Staple five enemies together')
record('regatta', 'Crate Regatta', unit='seconds', low=True)
record('drop', 'The Long Drop', unit='seconds', low=True)

# --- bosses -----------------------------------------------------------------------------------------------------------
BLEG = lambda n, sx, sz: [P(f'leg{n}', (sx * 7, 46, sz * 7), [B((0 if sx > 0 else -26, 4, -2), (26, 4, 4), YELLOW, 'metal'), B((22 if sx > 0 else -26, -36, -2), (4, 42, 4), IRON, 'metal'), B((21 if sx > 0 else -27, 2, -3), (6, 7, 6), IRON2, 'metal')], role='leg'),
  P(f'saw{n}', (sx * 31, 9, sz * 7), [B((-1, -8, -4), (2, 16, 8), '#c3ccd6', 'metal'), B((-1, -4, -8), (2, 8, 16), '#c3ccd6', 'metal'), B((-1.5, -6, -6), (3, 12, 12), '#aab4c0', 'metal'), B((-2, -2, -2), (4, 4, 4), '#b0463c', 'metal')], parent=f'leg{n}', role='spin')]
boss('borrower', 'The Borrower', 'Until told to stop', hits=150, hurts='heavy', speed=.8, size=2.2, box=(4.6, 9.0), voice='machine', gesture='charge', arena=30, body=[
  P('cabin', (0, 44, 0), [B((-10, 0, -10), (20, 3, 20), IRON2, 'metal'), B((-10, 3, 8), (20, 16, 2), YELLOW, 'metal'), B((-10, 3, -10), (2, 16, 2), YELLOW, 'metal'), B((8, 3, -10), (2, 16, 2), YELLOW, 'metal'), B((-12, 19, -12), (24, 3, 24), YELLOW, 'stripes'), B((-3, 3, 1), (6, 5, 6), WOOD, 'wood'), B((-3, 8, 5), (6, 8, 2), WOOD, 'wood'), B((6, 3, 2), (2, 9, 2), '#b0463c', 'metal'), B((-10, -5, -4), (20, 5, 8), IRON, 'metal')], role='body'),
  P('lamp', (0, 47, -11), [B((-4, 0, -4), (8, 6, 4), IRON2, 'metal'), B((-3, 1, -4.8), (6, 4, 1), '#fff2b0', glow=True)], role='head'),
  P('horn', (6, 66, 6), [B((-1, 0, -1), (2, 5, 2), IRON2, 'metal'), B((-3, 5, -5), (6, 5, 6), YELLOW, 'metal')], role='bob'),
  *BLEG(0, -1, -1), *BLEG(1, 1, -1), *BLEG(2, -1, 1), *BLEG(3, 1, 1)],
  tip='Sneak (Shift) and right-click it twice with the plumb: it kneels for six seconds, hit it then. When it pulls light things in, right-click it without sneaking. With four stones or more you stay where you are.',
  music='boss_borrowed_moon', encore=[atk('custom', hook='roll', windup=44, cooldown=260, range=34, tell='LOAD SHIFTING', color='#e8c33b'), atk('lines', windup=40, cooldown=190, range=30, count=6, length=34, width=3, tell='RECOUNT', color='#ffffff')],
  phases=[
    phase(1.0, [atk('lines', windup=40, cooldown=80, range=26, count=2, length=30, width=3, tell='CUTTING', color='#ffffff'), atk('custom', hook='stamp', windup=30, cooldown=170, range=24, tell='BORROWED', color='#b0463c'), atk('slam', windup=28, cooldown=100, range=8, radius=7, tell='STAMP')], say='Marking. Please remain inside the square.'),
    phase(.65, [atk('custom', hook='lift', windup=32, cooldown=120, range=26, tell='LIFTING', color='#e8c33b'), atk('custom', hook='grab_light', windup=36, cooldown=190, range=30, tell='LOOSE ITEMS', color='#fff2b0'), atk('rain', windup=30, cooldown=110, range=26, count=9, radius=12, look='cut_edge', tell='MIND THE SOIL', color='#7a5638'), atk('lines', windup=36, cooldown=120, range=26, count=3, length=30, width=3, tell='CUTTING', color='#ffffff')], say='Lifting. The land may be warm.'),
    phase(.3, [atk('custom', hook='siren', windup=44, cooldown=200, range=32, tell='WEE-OO', color='#b0463c'), atk('shoot', windup=24, cooldown=70, range=28, look='saw_wheel', count=5, spread=50, speed=.8, tell='WHEELS', color='#aab4c0'), atk('lines', windup=32, cooldown=100, range=26, count=4, length=32, width=3, tell='CUTTING', color='#ffffff'), atk('summon', windup=30, cooldown=320, range=30, mob='cutout', count=1, tell='SEE ATTACHED')], say='Filing. This will not take long.')],
  start='Lender not at home. Cutting.', end='No further slips. Thank you for your patience.', drops=[('last_cut', 1, 1, .12), ('lunar_fragment', 1, 1, 1), ('staple_iron', 5, 9, 1), ('stone_chit', 20, 30, 1)], first=[('last_cut', 1), ('lunar_fragment', 1), ('saw_wheel', 1)], point=True,
  text='The machine that cuts the land. There is an empty chair in the cabin. Hand its legs two stones too many and it kneels.')

WHALE = lambda anchors: [
  P('body', (0, 20, 0), [B((-17, -16, -30), (34, 28, 54), '#3b4a5c', 'plain'), B((-15, -18, -28), (30, 4, 48), '#c4cbd0', 'stripes'), B((-13, 10, -24), (26, 4, 40), '#4a5b6e', 'spots')] +
    [b for x, z in (((-9, -16), (9, -10), (-8, 4), (8, 12)) if anchors else ()) for b in (B((x - 1, 13, z - 1), (2, 11, 2), IRON, 'rust'), B((x - 5, 14, z - 1), (10, 2, 2), IRON, 'rust'), B((x - 2, 23, z - 2), (4, 2, 4), IRON2, 'rust'))], role='body'),
  P('head', (0, 20, -30), [B((-15, -12, -20), (30, 23, 20), '#3b4a5c', 'plain'), B((-15.6, -3, -10), (31.2, 3, 4), '#e9f2c9', 'eyes', glow=True), B((-12, 10, -16), (24, 2, 14), '#4a5b6e', 'spots')], role='head'),
  P('jaw', (0, 9, -30), [B((-14, -6, -19), (28, 6, 20), '#c4cbd0', 'stripes')], role='jaw'),
  P('fin0', (-17, 10, -14), [B((-20, -2, -6), (20, 3, 13), '#33414f', 'plain')], role='wing'), P('fin1', (17, 10, -14), [B((0, -2, -6), (20, 3, 13), '#33414f', 'plain')], role='wing'),
  P('tail', (0, 20, 24), [B((-9, -8, 0), (18, 15, 20), '#3b4a5c', 'plain'), B((-5, -4, 20), (10, 8, 14), '#3b4a5c', 'plain')], role='tail'),
  P('fluke', (0, 20, 56), [B((-24, -1, -2), (48, 3, 13), '#33414f', 'plain'), B((-6, -2, -4), (12, 5, 6), '#33414f', 'plain')], parent='tail', role='tail')]
boss('fathom', 'Old Fathom', 'What holds the sea on its edge', hits=130, hurts='heavy', speed=1.0, move='float', size=4.2, box=(9.0, 7.0), voice='whale', gesture='charge', arena=34, mercy=True, point=False, body=WHALE(True),
  tip='Your blows hardly matter, the anchors in her back do. Dodge until she hangs still in the air, then right-click her with the plumb: one anchor falls out. Four, and she is free.',
  music='boss_borrowed_moon', encore=[atk('rain', windup=34, cooldown=180, range=36, count=14, radius=16, look='harbour_glass', tell='THE SEA COMES TOO', color=SEA), atk('slam', windup=40, cooldown=200, range=20, radius=12, rings=3, tell='FULL FATHOM', color='#bfe6ee')],
  phases=[
    phase(1.0, [atk('custom', hook='bow_wave', windup=34, cooldown=110, range=34, tell='SWELL', color=SEA), atk('slam', windup=32, cooldown=90, range=12, radius=9, rings=1, tell='TAIL', color='#bfe6ee'), atk('custom', hook='breach', windup=30, cooldown=170, range=34, tell='UP SHE COMES', color='#ffffff')], say='A shadow goes by, and goes on going by.'),
    phase(.55, [atk('custom', hook='breach', windup=26, cooldown=130, range=34, tell='UP SHE COMES', color='#ffffff'), atk('charge', windup=34, cooldown=120, range=30, speed=1.4, length=26, tell='SHE TURNS', color=SEA), atk('pull', windup=30, cooldown=140, range=20, radius=16, tell='UNDERTOW', color=SEA), atk('custom', hook='roll', windup=36, cooldown=260, range=36, tell='THE SEA TURNS OVER', color='#bfe6ee'), atk('slam', windup=30, cooldown=90, range=12, radius=9, rings=2, tell='TAIL', color='#bfe6ee')], say='The iron in her back has rusted to the bone.')],
  start="Ster: Don't hurt her if you can help it. She was here before me.", end='Ster: There she goes. Look at that. Look at that.', drops=[('anchor_four', 1, 1, .12), ('lunar_fragment', 1, 1, 1), ('fish_oil', 4, 8, 1), ('staple_iron', 4, 8, 1)], first=[('anchor_four', 1), ('ear_bone', 1)],
  text='A whale with four anchors in her back. Take the stones out of an anchor while she hangs in the air, and it drops off.')
mob('fathom_free', 'Fathom', mood='calm', hits=5000, hurts='light', speed=.35, move='fly', size=4, box=(8, 5), voice='whale', body=WHALE(False), text='She was here before anybody.')

boss('hale', 'The Registrar, Hale One', 'To the ounce', hits=160, hurts='heavy', speed=.55, size=1.7, box=(2.6, 3.6), voice='person', gesture='throw', arena=26, mercy=True,
  body=person('#e2c9b0', '#e6e3dc', '#2b3040', '#1f2330', style='uniform', hair_style='bun', age='old') + [
    P('desk', (0, 0, -9), [B((-16, 11, -6), (32, 2, 12), WOOD, 'wood'), B((-15, 0, -5), (8, 11, 10), '#8c9078', 'metal'), B((7, 0, -5), (8, 11, 10), '#8c9078', 'metal'), B((-15.4, 2, -5.6), (9, 3, 1), BRASS, 'metal'), B((-15.4, 7, -5.6), (9, 3, 1), BRASS, 'metal'), B((6.6, 2, -5.6), (9, 3, 1), BRASS, 'metal'), B((6.6, 7, -5.6), (9, 3, 1), BRASS, 'metal'), B((-13, 13, -3), (7, 6, 6), PAPER, 'letters'), B((8, 13, -3), (4, 3, 4), '#efe8d6', 'plain')]),
    P('files0', (-20, 0, 2), [B((-6, 0, -6), (12, 34, 12), '#6d715c', 'metal'), B((-5, 4, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 13, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 22, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-7, 34, -5), (13, 5, 10), PAPER, 'letters')], role='sway'),
    P('files1', (20, 0, 2), [B((-6, 0, -6), (12, 42, 12), '#6d715c', 'metal'), B((-5, 4, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 13, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 22, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 31, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 42, -4), (10, 4, 8), PAPER, 'letters')], role='sway'),
    P('rod', (11, 20, -6), [B((-1, -8, -1), (2, 34, 2), BRASS, 'metal'), B((-8, 24, -1), (16, 2, 2), '#f0cf7a', 'metal'), B((-9, 17, -2), (4, 1, 4), '#f0cf7a', 'metal'), B((5, 17, -2), (4, 1, 4), '#f0cf7a', 'metal'), B((-2, 26, -2), (4, 4, 4), '#dfe3ee', glow=True)], role='arm')],
  tip='Five red cords hang behind her. Right-click one: she loses health and is stunned for six seconds. Each cord works once. With five stones or more the tilting floor hardly moves you.',
  music='boss_borrowed_moon', encore=[atk('custom', hook='ceiling', windup=44, cooldown=300, range=34, tell='THE OTHER PAN', color='#ffe07a'), atk('lines', windup=32, cooldown=170, range=28, count=5, length=28, width=2, tell='AUDIT', color='#b0463c')],
  phases=[
    phase(1.0, [atk('custom', hook='assess', windup=36, cooldown=200, range=30, tell='SCRATCH. SCRATCH.', color='#efe8d6'), atk('shoot', windup=22, cooldown=50, range=28, look='brass_weight', count=3, spread=36, speed=.9, gauge=1, tell='PAPERWEIGHT', color=BRASS), atk('lines', windup=30, cooldown=90, range=24, count=3, length=24, width=2, tell='RULED OFF', color='#b0463c')], traits=['front_armour'], say='Sit down carefully. We will begin with what you weigh.'),
    phase(.65, [atk('custom', hook='pans', windup=34, cooldown=160, range=30, tell='THE BEAM CREAKS', color=BRASS), atk('rain', windup=30, cooldown=90, range=28, count=7, radius=10, look='filing_drawer', tell='OVERDUE', color='#b0463c'), atk('shoot', windup=20, cooldown=60, range=28, look='brass_weight', count=5, spread=50, speed=1.0, gauge=1, tell='PAPERWEIGHT', color=BRASS), atk('custom', hook='assess', windup=34, cooldown=220, range=30, tell='SCRATCH. SCRATCH.', color='#efe8d6')], traits=['guards'], say='I am calling in the districts. All five. Mind the cords.'),
    phase(.25, [atk('custom', hook='roll', windup=40, cooldown=170, range=32, tell='WHICH WAY IS DOWN', color='#ffe07a'), atk('custom', hook='ceiling', windup=40, cooldown=260, range=32, tell='THE OTHER PAN', color='#ffe07a'), atk('rain', windup=28, cooldown=60, range=28, count=12, radius=14, look='filing_drawer', tell='139 YEARS OF PAPER', color='#efe8d6')], say='Do not touch it. It is the last piece. I have it. I have it.')],
  start='I know what we took. I know it to the ounce. Do you know what it holds up?', end="Then you hold it. Go on. I'd like to see somebody else hold it.",
  drops=[('good_rod', 1, 1, .12), ('lunar_fragment', 1, 2, 1), ('true_weight', 1, 2, 1), ('stone_chit', 25, 40, 1)], first=[('good_rod', 1), ('lunar_fragment', 2), ('paperweight', 1)], point=True,
  text='She has signed every extension for 48 years. Pull the red cords and the districts take back what is theirs.')

from borrowed_moon_builds import *  # noqa: E402,F401,F403
from borrowed_moon_people import *  # noqa: E402,F401,F403
