"""The Walking Town: land, blocks, creatures. The buildings, the rooms of the dungeons and the people live in the files next to this one. Names, texts and recipes of all things come from the plan."""
from wk import *
from rooms import around

OCHRE, RED, DUSK, SLATE, LAMP, BONE = '#b98b4e', '#a8442f', '#7c8a4a', '#4a5a6a', '#f2c14e', '#ede6d3'
HIDE, HIDE2, HIDE3 = '#8f7a62', '#75624d', '#b5a286'
WOOD, WOOD2, STRAP = '#8a6a42', '#64492c', '#5a3b28'

# --- the land: wide plains. The land around each kind of dungeon looks its own way and repeats with it -----------------------
GREEN = dict(grass='#8f9a58', water='#6f97a8')
HERDS = sp('hurrybeast', 9, (4, 7))
CROPS = [sc('farmersdelight:wild_carrots', .2, 4), sc('farmersdelight:wild_cabbages', .2, 4), sc('farmersdelight:wild_onions', .2, 4)]  # what grows wild here, the same three as in FOOD of design/coins.py
world('last_migration', 'The Walking Town', act=1, subtitle='A town on legs, and a white beast behind it', arrival='yonder', tint=OCHRE,
      gen=gen('hills', base=74, amp=4, rough=.2, scale=240, fluid='water', level=70, stone='road_slate', deep='road_slate', drama=.12),
      sky=sky(day=True, time=11600, fog='#e9c79a', sky='#9db4cf', light=.24, clouds=True, rays=.5, fog_near=220, fog_far=900),
      zones=[
          zone('town_fields', 'The Town Fields', ring(0, 150), 'dusk_grass', 'dirt', amp=1.5, base=74, **GREEN,
               scatter=[sc('short_grass', 1, 16), sc('lantern_pole', .1), sc('wool_rock', .12), sc('poppy', .3, 4), sc('oxeye_daisy', .3, 4), sc('leaning_tree', .06), *CROPS], spawns=[sp('bellwether', 3, (2, 3)), sp('hurrybeast', 3, (3, 5))]),
          zone('dry_shelf', 'The Orange Plains', around('quarry'), 'shelf_earth', 'shelf_earth', stone='shelf_rock', amp=4, base=77, grass='#b7a25a',
               scatter=[sc('shelf_barley', .7, 14), sc('shelf_pine', .3), sc('dead_bush', .8, 3), sc('road_thistle', .5, 4), sc('shelf_table', .22), sc('wheel_wreck', .1), sc('line_kite', .03)],
               spawns=[sp('gleaner', 7, (1, 3)), HERDS, sp('strap_cutter', 5, (1, 3)), sp('treadworm', 7, (1, 2))]),
          zone('long_grass', 'The High Grass', around('sheepfold'), 'dusk_grass', 'dirt', amp=4, base=74, grass='#a3a24c', water='#6f97a8',
               scatter=[sc('hat_high_grass', 1, 70), sc('kneeroot', .8, 4), sc('road_thistle', .5, 4), sc('leaning_tree', .22), sc('split_rock', .1), sc('wool_rock', .12), sc('lantern_pole', .05), sc('line_kite', .04), *CROPS],
               spawns=[sp('heeler', 9, (2, 4)), sp('burr', 5, (2, 3)), sp('bellwether', 5, (2, 4)), HERDS]),
          zone('lake_land', 'The Lake Land', around('heel_lake'), 'dusk_grass', 'dirt', amp=6, base=75, grass='#7f8f5a', water='#54788c',
               scatter=[sc('slate_fang', .35), sc('leaning_tree', .25), sc('short_grass', 1, 14), sc('split_rock', .3), sc('wool_rock', .25), sc('kneeroot', .3, 2), sc('lantern_pole', .05), *CROPS],
               spawns=[sp('empty_boots', 8, (1, 2)), sp('trunk_crab', 6, (1, 3)), sp('burr', 5, (2, 3)), HERDS]),
          zone('plains', 'The Wide Plains', None, 'dusk_grass', 'dirt', amp=3, base=74, **GREEN,
               scatter=[sc('short_grass', 1, 22), sc('hat_high_grass', .5, 8), sc('bent_willow', .08), sc('split_rock', .15), sc('wool_rock', .22), sc('wheel_wreck', .07), sc('lantern_pole', .05), sc('road_thistle', .4, 4), sc('line_kite', .03), sc('leaning_tree', .1), *CROPS],
               spawns=[HERDS, sp('burr', 6, (2, 4)), sp('empty_boots', 5, (1, 2)), sp('heeler', 4, (2, 3)), sp('gleaner', 4, (1, 2)), sp('trunk_crab', 4, (1, 2)), sp('bellwether', 3, (1, 3))]),
      ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('dusk_grass', 'Dusk Grass', 'grass', [DUSK, '#69773d', '#94a25c'], hard=.6)
block('shelf_earth', 'Shelf Earth', 'dirt', ['#c48d4a', '#b27b3d', '#d5a564'], hard=.6)
block('shelf_rock', 'Shelf Rock', 'stone', ['#b97f45', '#a26c38', '#cb975c'], shape='set')
block('road_earth', 'Packed Road', 'dirt', [OCHRE, '#a57a41', '#c99c60'], shape='set', hard=.7)
block('road_slab_stone', 'Road Stone', 'tiles', ['#cfc4ac', '#b9ad92', '#e0d6c0'], shape='set')
block('road_slate', 'Slate', 'stone', [SLATE, '#3d4b59', '#5c6d7e'], shape='set')
block('slate_shingle', 'Slate Shingle', 'roof_tiles', [SLATE, '#3a4754', '#62758a'], shape='set')
block('red_felt', 'Red Felt', 'cloth', [RED, '#923926', '#bd5843'], shape='set', hard=.8)
block('rope_beam', 'Lashed Beam', 'log', [WOOD, WOOD2, '#c8b080'])
block('bone_plaster', 'Pale Plaster', 'plaster', ['#e6ddc6', '#d3c9af', '#f2ebd9'], shape='set')
block('amber_lamp', 'Amber Lamp', 'lamp', [LAMP, '#ffe59a', '#c98b2a'], light=15, glow=True)
block('packing_crate', 'Packing Crate', 'planks', ['#a8814f', '#8b683b', '#c49b66'], shape='pillar')
block('road_thistle', 'Road Thistle', 'flower', ['#7b5a8a', '#a07ab0', '#6f8350'], hard=0)
block('sail_cloth', 'Sail Cloth', 'cloth', ['#e2d3ae', '#cfbd93', '#f0e5c8'], shape='set', hard=.8)
block('kite_red', 'Red Kite Cloth', 'stripes', [RED, LAMP, BONE], sound='wool', hard=.6)
block('kite_blue', 'Blue Kite Cloth', 'stripes', ['#50738a', BONE, '#7fb6d8'], sound='wool', hard=.6)
block('net_ladder', 'Climbing Net', 'vine', ['#c8b080', WOOD2, '#a08a5c'], shape='ladder', sound='wool', hard=.4, tool=None)
block('tread_felt', 'Walker Felt', 'cloth', ['#8f8c84', '#7b7871', '#a5a29a'], shape='set', hard=.8)
block('amble_hide', 'Walker Hide', 'moss', [HIDE, HIDE2, '#a28c72'], shape='set', hard=-1, sound='wool', drops=None)
block('amble_belly', 'Walker Belly', 'moss', [HIDE3, '#a08d72', '#c8b699'], hard=-1, sound='wool', drops=None)
block('amble_toe', 'Walker Toe', 'bone', [BONE, '#d6ccb2', '#f8f3e6'], shape='set', hard=-1, drops=None)
block('amble_eye', 'Walker Eye', 'crystal', ['#2a1c12', '#5a3b20', '#c98b2a'], hard=-1, drops=None)
block('yonder_moss', 'Mossy Hide', 'moss', ['#7c8a4a', '#6a6a48', '#94a25c'], hard=-1, sound='moss', drops=None)
block('harness', 'Harness Strap', 'stripes', [STRAP, '#6e4a33', '#caa24c'], sound='wool')
block('camp_table', 'Camp Table', 'planks', [WOOD], shape='prop', sound='wood',
      model=[*[B((x, 0, z), (2, 13, 2), WOOD2, 'wood') for x in (1, 13) for z in (1, 13)], B((0, 13, 0), (16, 3, 16), WOOD, 'wood')])
for _id, _n, _c in (('red', 'Red', ['#b0503a', '#96402d', '#c4664e']), ('blue', 'Blue', ['#50738a', '#406074', '#66899f']), ('green', 'Green', ['#6f8350', '#5d7042', '#849964']), ('ochre', 'Ochre', ['#d0a044', '#b58735', '#e0b765']), ('bone', 'White', [BONE, '#d5ccb4', '#f7f1e2'])):
    block(f'board_{_id}', f'{_n} Painted Board', 'planks', _c, shape='set')
block('dark_window', 'Dark Window', 'lamp', ['#7a6a4a', '#94825c', '#574a32'], light=1)
block('trodden_seam', 'Dirty Wool Ore', 'ore', ['#6a7076', '#d2ccbe', '#a8a49a'], hard=3, sound='stone', ore=('treadwool', 0, 92, 9))
block('runner_stone', 'Fast Road Stone', 'stripes', ['#cfc4ac', RED, LAMP], step='effect:speed:2:2')
block('hat_high_grass', 'High Grass', 'plant', ['#a5a24c', '#8c8a3c', '#c3bd68'], shape='tall_plant', hard=0, drops=None)
block('lantern_reed', 'Lantern Reed', 'plant', ['#7c8a4a', '#b98b4e', '#f2c14e'], shape='tall_plant', hard=0, light=3)
block('shelf_barley', 'Wild Barley', 'crop', ['#d8b45a', '#b8923e', '#efd28a'], shape='plant', hard=0, drops='barley')
block('kneeroot', 'Kneeroot', 'flower', ['#c9b18a', '#7c8a4a', '#e8dcc0'], hard=0, drops='kneeroot_root')
block('tent_cloth', 'Tent Cloth', 'cloth', [RED, '#a8483a', '#d0a044'], sound='wool', hard=.3, drops=None)
block('tent_pole', 'Tent Pole', 'planks', [WOOD, LAMP], shape='prop', sound='wood', light=12, use='unpitch', drops='camp_pegs', text='Pull it, and the tent folds itself up.',
      model=[B((7, 0, 7), (2, 16, 2), WOOD2, 'wood'), B((5, 8, 5), (6, 6, 6), LAMP, 'glow', True), B((4, 14, 4), (8, 1.4, 8), WOOD2, 'wood'), B((4, 7, 4), (8, 1.4, 8), WOOD2, 'wood')])
block('bedroll', 'Bedroll', 'cloth', ['#50738a', BONE], shape='prop', sound='wool', use='bedroll', drops=None,
      model=[B((1, 0, 0), (14, 3, 16), '#50738a', 'cloth'), B((2, 3, 1), (12, 3, 5), BONE, 'cloth'), B((.8, 1, 8), (14.4, 3, 8.2), RED, 'cloth')])
CASE = lambda c, c2: [B((1, 0, 4), (14, 11, 8), c, 'cloth'), B((0.6, 3, 3.6), (2, 5, 9), c2, 'cloth'), B((13.4, 3, 3.6), (2, 5, 9), c2, 'cloth'), B((1, 5, 3.7), (14, 1, 8.6), WOOD2, 'wood'), B((6, 11, 7), (4, 2, 2), WOOD2, 'wood'), B((4, 5, 3), (2, 2, 1), '#d0a044', 'metal'), B((10, 5, 3), (2, 2, 1), '#d0a044', 'metal')]
block('red_suitcase', 'Red Suitcase', 'cloth', ['#c0392b', '#8a2a20'], shape='prop', sound='wood', hard=-1, drops=None, light=5, model=CASE('#c0392b', '#e8c070'))
block('old_suitcase', 'Old Suitcase', 'cloth', ['#8a6038', '#64492c'], shape='prop', sound='wood', hard=.6, model=CASE('#8a6038', '#5a3b28'))
block('blue_suitcase', 'Blue Suitcase', 'cloth', ['#50738a', '#3a5568'], shape='prop', sound='wood', hard=.6, model=CASE('#50738a', '#c8b080'))
block('lost_box', 'Lost Box', 'planks', ['#a8814f', '#8b683b'], shape='prop', sound='wood', hard=-1, drops=None, light=5, model=[B((1, 0, 1), (14, 11, 14), '#a8814f', 'wood'), B((.6, 4, .6), (14.8, 2, 14.8), RED, 'cloth'), B((6, 0, .5), (4, 11.4, 15), RED, 'cloth'), B((2, 11, 3), (9, 1.4, 11), '#c49b66', 'wood', turn=('x', 22.5)), B((9, 10, 5), (3, 5, 3), '#9aa0aa', 'metal')])
block('broken_cart', 'Broken Cart', 'planks', [WOOD, '#6a6f78'], shape='prop', sound='wood', hard=-1, drops=None, light=5, model=[B((0, 0, 2), (16, 7, 12), WOOD2, 'wood'), B((1, 7, 3), (14, 1, 10), '#3a2a1c', 'wood'), B((2, 6, 4), (5, 5, 5), '#8a7348', 'cloth'), B((8, 7, 5), (6, 6, 2), '#6a6f78', 'metal', turn=('z', 22.5)), B((9, 7, 9), (5, 3, 4), '#a8814f', 'wood')])
block('spilled_grease', 'Spilled Grease', 'smooth', ['#4a3d30', '#5d4c3a', '#6e5c46'], slip=.985, hard=.8, drops=None)
block('lift_crank', 'Lift Crank', 'metal', ['#6a6f78', WOOD], shape='prop', sound='metal', use='lift', hard=-1, drops=None, light=7, model=[B((3, 0, 5), (10, 3, 6), '#4a4f58', 'metal'), B((4, 3, 6), (2, 10, 4), WOOD, 'wood'), B((10, 3, 6), (2, 10, 4), WOOD, 'wood'), B((3, 9, 7), (10, 2, 2), '#9aa0aa', 'metal'), B((13, 5, 7), (1, 6, 2), '#9aa0aa', 'metal'), B((13, 4, 7), (3, 2, 2), RED, 'wood')])

# --- things of the plan that do something. Names and texts come from the plan ---------------------------------------------
item('caravan_whistle', 'Walker Whistle', 'whistle', ['#d0a044', RED], kind='tool', stack=1, use='whistle')
item('rolled_bridge', 'Rolled Bridge', 'cord', ['#c8b080', WOOD], kind='tool', stack=1, use='bridge')
item('camp_pegs', 'Pocket Tent', 'pin', [WOOD, RED], kind='tool', stack=1, use='pitch')
accessory('dobs_spoon', 'Sharing Spoon', 'tool', ['#c8a878', WOOD], effect='dobs_spoon', text='When you eat, friends beside you are fed too.')

import last_migration_gear  # noqa: E402,F401
import last_migration_extra  # noqa: E402,F401

recipe('tread_felt', 4, 'treadwool*4')
recipe('red_felt', 8, 'white_wool*4', 'red_dye*1')
recipe('road_earth', 8, 'dirt*4', 'gravel*4')
recipe('road_slab_stone', 8, 'road_slate*4', 'bone_meal*2')
recipe('slate_shingle', 8, 'road_slate*6')
recipe('amber_lamp', 2, 'lantern_reed*4', 'glass*1')
recipe('packing_crate', 4, 'oak_planks*4', 'brass_corner*1')
recipe('rope_beam', 4, 'oak_log*2', 'string*2')
recipe('sail_cloth', 6, 'white_wool*4', 'string*1')
recipe('kite_red', 4, 'sail_cloth*2', 'red_dye*1')
recipe('kite_blue', 4, 'sail_cloth*2', 'blue_dye*1')
recipe('net_ladder', 6, 'string*5')
for _id, _d in (('red', 'red_dye'), ('blue', 'blue_dye'), ('green', 'green_dye'), ('ochre', 'yellow_dye'), ('bone', 'white_dye')): recipe(f'board_{_id}', 8, 'oak_planks*8', f'{_d}*1')

# --- creatures --------------------------------------------------------------------------------------------------------
HOUSES = {  # id: name, wall, roof, what stands on it
    'drum': ('Drum House', '#b0503a', '#4a5a6a'), 'kitchen': ('Kitchen', '#d0a044', '#a8442f'), 'wright': ("Wright's Shop", '#50738a', '#7a5a3a'), 'stores': ('Stores', '#6f8350', '#4a5a6a'),
    'school': ('School', '#ede6d3', '#a8442f'), 'map': ('Map House', '#50738a', '#ede6d3'), 'sick': ('Sickhouse', '#ede6d3', '#6f8350'), 'lamp': ('Lamp House', '#a8442f', '#d0a044')}


def legs6(x, h, zs, w, color, foot):
    return [P(f'leg_{i}{"r" if s < 0 else "l"}', (s * x, h, z), [B((-w / 2, -h, -w / 2), (w, h + 2, w), color, 'fur'), B((-w / 2 - 1, -h - .02, -w / 2 - 2), (w + 2, 4, w + 3), foot, 'bone')], role='leg') for i, z in enumerate(zs) for s in (-1, 1)]


def amble(hide=HIDE, dark=HIDE2, light=HIDE3, harness=False):
    out = [P('body', (0, 18, 0), [B((-11, 0, -20), (22, 15, 40), hide, 'fur'), B((-10, -2, -17), (20, 3, 34), light, 'fur'), B((-12, 5, -21), (24, 11, 13), hide, 'fur'), B((-12, 4, 9), (24, 12, 12), hide, 'fur'), B((-10, 15, -19), (20, 1.5, 38), dark, 'fur'),
        *([B((-12.4, -2.6, z), (25, 20, 2), STRAP, 'cloth') for z in (-7, 5)] if harness else [])], role='body'), *legs6(8.5, 18, (-14, 0, 14), 7, dark, BONE),
        P('neck', (0, 27, -19), [B((-5, -6, -17), (10, 11, 19), hide, 'fur'), B((-5.5, 3, -16), (11, 3, 16), dark, 'fur')], rot=(-18, 0, 0)),
        P('head', (0, 21, -34), [B((-5, -5, -9), (10, 10, 11), hide, 'fur'), B((-4.5, -6, -16), (9, 7, 8), light, 'fur'), B((-3, -2.5, -16.6), (2, 2, 1), '#3a2a20'), B((1, -2.5, -16.6), (2, 2, 1), '#3a2a20'), B((-5.5, 0, -7), (1, 3, 3), '#1c1410', 'eyes'), B((4.5, 0, -7), (1, 3, 3), '#1c1410', 'eyes'), B((-5.6, 3, -8), (11.2, 1.5, 5), dark, 'fur'),
            *([B((-5.5, -3, -10), (11, 2, 2), STRAP, 'cloth'), B((-1.5, -9.5, -8), (3, 4, 3), '#d0a044', 'metal')] if harness else [])], role='head')]
    for s, n in ((-1, 'r'), (1, 'l')): out.append(P(f'ear_{n}', (s * 5, 24, -29), [B((0 if s > 0 else -7, -6, -1), (7, 7, 2), dark, 'fur')], rot=(0, 0, s * 24), role='ear'))
    return out + [P('tail', (0, 32, 21), [B((-1.5, -13, 0), (3, 14, 2), dark, 'fur'), B((-2.5, -17, -.5), (5, 5, 3), light, 'fur')], rot=(14, 0, 0), role='tail')]


def house(kind, y=34):
    _, wall, roof = HOUSES[kind]; g = lambda x, h, z, w, t: B((x, h, z), (w, t, 5) if w == 1 else (w, t, 1), LAMP, 'glow', True)
    b = [B((-13, 0, -15), (26, 2, 30), WOOD, 'wood'), B((-9, 2, -10), (18, 14, 20), wall, 'wood'), B((-9.5, 2, -10.5), (2, 14, 2), WOOD2, 'wood'), B((7.5, 2, -10.5), (2, 14, 2), WOOD2, 'wood'), B((-9.5, 2, 8.5), (2, 14, 2), WOOD2, 'wood'), B((7.5, 2, 8.5), (2, 14, 2), WOOD2, 'wood'),
         B((-11.5, 15, -13), (23, 3, 26), roof, 'cloth'), B((-8.5, 18, -12.5), (17, 3, 25), roof, 'cloth'), B((-5, 21, -12), (10, 3, 24), roof, 'cloth'), B((-1.5, 24, -13), (3, 1.5, 26), WOOD2, 'wood'),
         B((-3, 2, 9.4), (6, 10, 1), WOOD2, 'wood'), g(-9.4, 6, -7, 1, 5), g(-9.4, 6, 2, 1, 5), g(8.4, 6, -7, 1, 5), g(8.4, 6, 2, 1, 5), g(-4, 6, -10.4, 8, 5), B((-13, 2, 14), (26, 4, 1), WOOD2, 'wood'), B((-6, -6, 15), (12, 2, 3), WOOD, 'wood'), B((-6, -3, 14), (12, 2, 3), WOOD, 'wood'),
         B((-13.4, 6, -4), (1, 6, 6), BONE, 'plain'), B((-14, 7, -3), (1, 1, 4), RED), B((-14, 8, -3), (1, 1, 3), RED), B((-14, 9, -3), (1, 1, 2), RED)]
    b += {'drum': [B((-6, 2, -22), (12, 9, 8), RED, 'wood'), B((-6.5, 3, -23), (13, 7, 1), BONE, 'skin'), B((-13, 0, -22), (26, 2, 8), WOOD, 'wood')],
          'kitchen': [B((3, 18, 2), (5, 14, 5), '#7a6a60', 'stone'), B((2, 31, 1), (7, 2, 7), '#5a4d46', 'stone'), B((-12.5, 2, -14.5), (6, 5, 5), '#3a3a40', 'metal'), B((-12, 6.5, -14), (5, 1, 4), '#e08030', 'glow', True)],
          'wright': [B((9.6, 2, -9), (2, 11, 11), WOOD2, 'wood'), B((10, 5, -6), (2.4, 5, 5), '#6a6f78', 'metal'), B((-13, 24, -8), (26, 2, 2), WOOD, 'wood'), B((-13, 24, 4), (26, 2, 2), WOOD, 'wood')],
          'stores': [B((-12, 2, -14.5), (7, 6, 4.5), '#a8814f', 'wood'), B((4, 2, -14.5), (8, 8, 4.5), '#a8814f', 'wood'), B((-7, 24, -6), (8, 6, 8), '#a8814f', 'wood'), B((2, 23, 1), (6, 5, 6), '#c8b080', 'cloth')],
          'school': [B((-4, 24, -5), (8, 2, 8), WOOD, 'wood'), B((-4, 26, -5), (1, 8, 1), WOOD2), B((3, 26, -5), (1, 8, 1), WOOD2), B((-4, 26, 2), (1, 8, 1), WOOD2), B((3, 26, 2), (1, 8, 1), WOOD2), B((-5, 34, -6), (10, 2, 10), roof, 'cloth'), B((-1.5, 28, -3), (4, 5, 4), '#d0a044', 'metal')],
          'map': [B((-11, 4, -8), (2, 9, 4), BONE, 'letters'), B((-11, 4, 2), (2, 9, 4), BONE, 'letters'), B((9, 4, -8), (2, 9, 4), BONE, 'letters'), B((9, 4, 2), (2, 9, 4), BONE, 'letters'), B((-5, 20, -12.6), (10, 6, 1), BONE, 'letters')],
          'sick': [B((-12, 2, -14), (24, 11, 1), '#f7f1e2', 'cloth'), B((-2, 25, -5), (4, 7, 1), RED), B((-5, 27.5, -5), (10, 2, 1), RED)],
          'lamp': [B((-1, 25, 8), (2, 16, 2), WOOD2, 'wood'), B((-4, 38, 5), (8, 10, 8), LAMP, 'glow', True), B((-5, 48, 4), (10, 2, 10), WOOD2, 'metal'), B((-5, 37, 4), (10, 1.5, 10), WOOD2, 'metal')]}[kind]
    return [P('house', (0, y, 0), b, parent='body')]


SADDLE = [P('saddle', (0, 33, 0), [B((-8, 0, -10), (16, 3, 20), RED, 'cloth'), B((-7, 3, 7), (14, 5, 3), STRAP, 'cloth'), B((-13, -14, -7), (2, 15, 14), RED, 'cloth'), B((11, -14, -7), (2, 15, 14), RED, 'cloth'), B((-13.4, -8, -3), (1, 5, 6), LAMP, 'letters'), B((12.4, -8, -3), (1, 5, 6), LAMP, 'letters')], parent='body')]
mob('walker', 'Walker', amble('#9a8468', '#75624d', '#c4b192', harness=True) + SADDLE, hits=200, speed=1.5, mood='calm', size=1.05, box=(1.9, 2.6), voice='growl', gesture='charge', text='It comes when you blow the Walker Whistle. Ride it.')
mob('quarry_lift', 'Lift', [P('body', (0, 0, 0), [B((-36, 0, -36), (72, 4, 72), WOOD, 'wood'), B((-38, 0, -38), (76, 5, 4), WOOD2, 'wood'), B((-38, 0, 34), (76, 5, 4), WOOD2, 'wood'), *[B((x, 4, z), (3, 22, 3), WOOD2, 'wood') for x in (-36, 33) for z in (-36, 33)], *[B((x, 22, -34), (2, 2, 68), '#c8b080', 'cloth') for x in (-36, 34)], B((-4, 60, -4), (8, 6, 8), LAMP, 'glow', True), B((-1, 66, -1), (2, 90, 2), '#6a6f78', 'metal'), B((-36, 58, -1.5), (72, 3, 3), WOOD2, 'wood'), *[B((x, 24, -1), (2, 35, 2), '#6a6f78', 'metal') for x in (-35, 33)]], role='body')], hits=5000, mood='calm', move='still', box=(3.5, 1.0), voice='wood', text='It goes down into the Wheel Quarry.')
mob('walking_town', 'The Walking Town', amble(harness=True) + house('lamp') + [P(f'more_{n}', (x, y, z), [B((-w / 2, 0, -w / 2), (w, 9, w), c, 'wood'), B((-w / 2 - 1, 9, -w / 2 - 1), (w + 2, 3, w + 2), r, 'cloth'), B((-2, 3, -w / 2 - .4), (4, 4, 1), LAMP, 'glow', True), B((w / 2 - .6, 3, -2), (1, 4, 4), LAMP, 'glow', True), B((-w / 2 - .4, 3, -2), (1, 4, 4), LAMP, 'glow', True)], parent='body') for n, (x, y, z, w, c, r) in enumerate(((-7, 34, -20, 9, '#50738a', SLATE), (7, 34, -21, 8, '#6f8350', RED), (0, 58, -2, 12, '#d0a044', SLATE)))],
    hits=5000, mood='calm', size=11, box=(6, 20), voice='growl', gesture='charge', text='The town, on its way to the next stop.')
mob('walking_house', 'Walker with a House', amble(harness=True) + house('school'), hits=5000, mood='calm', size=2.6, box=(4.2, 7.0), voice='growl', gesture='charge', text='It walks behind the big one.')

mob('hurrybeast', 'Hurrybeast', quad('#c98a4a', '#6a4a2c', 20, 12, 17, 'horse', '#e6dcc2', 'bushy') + [P('mane', (0, 34, -8), [B((-1.5, 0, -2), (3, 6, 12), BONE, 'fur')], role='sway')], hits=5, speed=1.7, mood='shy', size=1.15, box=(1.3, 2.1), drops=[('raw_hurrybeast', 2, 3, 1), ('leather', 1, 2, 1)], voice='growl', gesture='charge', text='They run over the plains in herds. Drop Raw Hurrybeast and leather.')
mob('bellwether', 'Bell Sheep', quad('#ece4d2', '#3a3430', 15, 11, 7, 'dog', tail='short') + [P('bell', (0, 17, -12), [B((-2.5, -5, -2.5), (5, 5, 5), '#d0a044', 'metal'), B((-1, -6.5, -1), (2, 2, 2), '#8f6a24', 'metal'), B((-3.5, 0, -3), (7, 1.5, 7), RED, 'cloth')], role='sway')], hits=6, speed=.9, mood='calm', drops=[('white_wool', 1, 2, 1), ('mutton', 1, 2, 1)], voice='bell', text='A sheep with a bell around its neck.')
_brass = '#d0a044'

def trunk(c, lid):
    return [P('body', (0, 8, 0), [B((-9, 0, -6), (18, 9, 12), c, 'wood'), *[B((x, y, z), (3, 3, 3), _brass, 'metal') for x in (-9.5, 6.5) for y in (-.5, 6.5) for z in (-6.5, 3.5)], B((-9.3, 3, -6.3), (18.6, 1.5, 12.6), STRAP, 'cloth')], role='body'),
            P('head', (0, 17, 6), [B((-9, 0, -12), (18, 5, 12), lid, 'wood'), B((-6, 4.6, -10), (12, 2, 8), c, 'wood'), B((-1.5, -2, -12.8), (3, 4, 1.4), _brass, 'metal'), B((-6, -2.4, -11), (2, 2.4, 1), BONE, 'bone'), B((4, -2.4, -11), (2, 2.4, 1), BONE, 'bone'), B((-4, 1, -12.5), (2, 2, 1), LAMP, 'glow', True), B((2, 1, -12.5), (2, 2, 1), LAMP, 'glow', True)], rot=(14, 0, 0), role='jaw'),
            *[P(f'leg_{i}{s}', (s * 8, 9, -5 + i * 3.4), [B((0 if s > 0 else -8, 0, -.7), (8, 1.4, 1.4), WOOD2), B((7 if s > 0 else -8, -9, -.7), (1.4, 10, 1.4), WOOD2)], role='leg') for i in range(4) for s in (-1, 1)]]


mob('trunk_crab', 'Trunk Crab', trunk('#7a5230', '#8a6038'), hits=4, speed=1.25, traits=['steals'], attacks=[atk('melee', 15, 45, 2.4, 1.0, 'SNAP', arc=80), atk('leap', 22, 120, 7, .8, 'MINE!', radius=2)], drops=[('brass_corner', 1, 2, 1)], voice='wood', gesture='bite', text='A suitcase with legs. It drops Brass Corners.')
mob('red_trunk', 'Trunk Crab', trunk('#c0392b', '#d0503c'), hits=4, speed=1.4, traits=['flees'], attacks=[atk('melee', 15, 45, 2.4, 1.0, 'SNAP', arc=80)], drops=[('old_coat', 1, 1, 1), ('brass_corner', 1, 1, 1)], voice='wood', gesture='bite', text='A red suitcase that runs away. There is a coat in it.')
mob('heeler', 'Sheepdog', quad('#6a5a48', '#c9b18a', 24, 8, 7, 'dog', tail='bushy') + [P('hook', (0, 14, 2), [B((-1.5, 0, 0), (3, 9, 3), '#4a3d30', 'fur'), B((-1.5, 7, -6), (3, 3, 7), '#4a3d30', 'fur'), B((-1, 4, -6), (2, 4, 2), BONE, 'bone')], role='sway')], hits=4, speed=1.35, traits=['pack'],
    attacks=[atk('melee', 14, 40, 2.4, .9, 'NIP', arc=90), atk('push', 26, 160, 5, .3, 'GET ALONG', radius=5, color='#c9b18a')], drops=[('white_wool', 1, 2, .6)], voice='growl', gesture='bite', text='It hunts with others. It goes for whoever walks alone.')
_spikes = [B((x * 5.5 - .75, y * 5.5 + 5.25, z * 5.5 - .75), (1.5, 1.5, 1.5), '#c9b18a', 'bone') for x, y, z in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, 0, 1), (0, 0, -1), (.75, .75, 0), (-.75, .75, 0), (0, .75, .75), (0, .75, -.75), (.75, 0, .75), (-.75, 0, -.75), (.75, 0, -.75), (-.75, 0, .75))]
mob('burr', 'Burr', [P('body', (0, 0, 0), [B((-5, 1, -5), (10, 10, 10), '#7a5a3a', 'fur'), *_spikes, B((-2.5, 6, -5.6), (1.5, 2, 1), LAMP, 'glow', True), B((1, 6, -5.6), (1.5, 2, 1), LAMP, 'glow', True)], role='spin')], hits=3, hurts='light', speed=1.2, move='roll', box=(.7, .75),
    attacks=[atk('leap', 16, 60, 5, .8, 'STICK', radius=1.5, effect='slowness:3:1')], drops=[('burr_hook', 1, 2, 1)], voice='squeak', gesture='charge', text='Rolls at you and sticks. Drops Burr Hooks.')
_seg = lambda n, z, s: P(n, (0, 0, z), [B((-s, 0, -4.5), (2 * s, s * 1.2, 9), '#8a6a4c', 'scales'), B((-s - .6, 0, -2), (2 * s + 1.2, s * 1.3, 3), '#6e523a', 'scales')], role='sway')
mob('treadworm', 'Worm', [P('head', (0, 0, -14), [B((-6, 0, -8), (12, 10, 10), '#9a7856', 'scales'), B((-4, 2, -8.6), (8, 6, 1), '#2a1812'), *[B((x, y, -9.4), (1.5, 2, 1), BONE, 'bone') for x, y in ((-4, 2), (-1, 2), (2, 2), (-3, 6), (0, 6), (2.5, 6))]], role='head'), _seg('body', -5, 6), _seg('s2', 4, 5.4), _seg('s3', 12, 4.4), _seg('s4', 19, 3)],
    hits=5, hurts='heavy', speed=1.0, box=(1.0, .8), traits=['ambush'], attacks=[atk('leap', 24, 80, 8, 1.0, 'THUMP THUMP', radius=2.5, color='#8a6a4c'), atk('slam', 26, 140, 4, .8, 'CRUNCH', radius=4)], drops=[('bone', 0, 2, .6)], voice='growl', gesture='bite', text='It waits under the ground and bites from below.')
mob('gleaner', 'Umbrella Bird', [P('body', (0, 22, 0), [B((-1, -4, -1), (2, 24, 2), WOOD2, 'wood'), B((-1.5, 18, -1.5), (3, 4, 3), BONE, 'bone')], role='bob'), *[P(f'wing_{i}', (0, 40, 0), [B((0 if s else -1, -18, -5) if i < 2 else (-5, -18, 0 if s else -1), (1, 17, 10) if i < 2 else (10, 17, 1), '#4a4452' if i % 2 else '#5c5566', 'cloth')], rot=((0, 0, 14 if s else -14) if i < 2 else (-14 if s else 14, 0, 0)), role='wing') for i, s in ((0, 0), (1, 1), (2, 0), (3, 1))],
    P('head', (0, 20, 0), [B((-3, -4, -3), (6, 5, 6), '#3a3542', 'feathers'), B((-1, -3, -9), (2, 2, 6), LAMP, 'bone'), B((-3.4, -2, -2), (1, 2, 2), '#ff7040', 'glow', True), B((2.4, -2, -2), (1, 2, 2), '#ff7040', 'glow', True)], role='head'), *[P(f'leg_{n}', (s * 1.6, 17, 0), [B((-.5, -17, -.5), (1, 18, 1), '#c9a24a', 'bone'), B((-1.5, -17, -3), (3, 1, 4), '#c9a24a', 'bone')], role='leg') for s, n in ((-1, 'r'), (1, 'l'))]],
    hits=3, speed=1.15, move='fly', box=(.8, 2.4), attacks=[atk('leap', 24, 90, 12, 1.0, 'FWUMP', radius=2.5, color='#5c5566')], drops=[('feather', 1, 3, .9)], voice='bird', gesture='spit', text='A bird like an umbrella. It dives on whoever stands still.')
_boot = lambda s, n: P(f'leg_{n}', (s * 3.4, 10, 0), [B((-2.5, -10, -2.5), (5, 10, 5), '#5a3b28', 'cloth'), B((-3, -10, -7), (6, 4, 10), '#4a2f20', 'cloth'), B((-3, -10.2, -7), (6, 1, 10), '#2a1c14'), B((-2.8, -1, -2.8), (5.6, 1.6, 5.6), '#7a5236', 'cloth'), B((-1, -7, -3.4), (2, 6, 1), '#c8b080', 'cloth')], role='leg')
mob('empty_boots', 'Empty Boots', [_boot(-1, 'r'), _boot(1, 'l')], hits=4, speed=1.2, box=(.8, .9), attacks=[atk('melee', 14, 40, 2.2, 1.0, 'KICK', arc=80), atk('push', 22, 130, 3.5, .7, 'OUT', radius=3.5)], drops=[('hobnail', 1, 3, 1)], voice='wood', gesture='charge', text='Two boots with nobody in them. They drop Boot Nails.')
mob('strap_cutter', 'Strap Cutter', person('#c49a74', '#2a2024', '#4a5a4a', '#3a3230', style='rags', hat=('goggles', '#8fd0e0'), hair_style='short', extra=[P('shears', (9, 14, -5), [B((-1, -2, -14), (2, 2, 16), '#9aa0aa', 'metal'), B((-1, 1, -13), (2, 2, 15), '#c4cad2', 'metal'), B((-1.5, -4, 1), (3, 3, 5), RED, 'cloth'), B((-1.5, 2, 1), (3, 3, 5), RED, 'cloth')], rot=(20, 0, 0), role='sway'), P('coil', (0, 16, 3), [B((-5, -4, 0), (10, 10, 3), '#c8b080', 'cloth'), B((-2, -1, 2), (4, 4, 2), '#8a7348', 'cloth')], role='bob')]),
    hits=4, speed=1.25, move='climb', traits=['climbs'], box=(.7, 1.9), attacks=[atk('melee', 16, 44, 2.6, 1.0, 'SNIP', arc=90), atk('leap', 24, 120, 8, .9, 'LOOSE!', radius=2)], drops=[('string', 1, 3, .8)], voice='squeak', gesture='throw', text='A thief with big scissors. It climbs walls.')

# --- minibosses and the final boss. What they drop stands in the plan ----------------------------------------------------
miniboss('drover', 'The Giant Sheepdog', tip='Dodge its charge, then hit it right after its whip cracks.', body=quad('#4f4335', '#b8a47c', 34, 15, 15, 'dog', tail='long') + [P('hook', (0, 28, 2), [B((-2.5, 0, 0), (5, 15, 5), '#3a3027', 'fur'), B((-2.5, 12, -11), (5, 5, 12), '#3a3027', 'fur'), B((-1.5, 6, -11), (3, 7, 3), BONE, 'bone')], role='sway'), P('whip', (0, 26, 17), [B((-1, -1, 0), (2, 2, 30), STRAP, 'cloth'), B((-1.5, -1.5, 28), (3, 3, 6), RED, 'cloth')], rot=(-18, 0, 0), role='tail')],
    hits=45, size=1.4, box=(2.0, 2.6), speed=1.3, arena=18, attacks=[atk('charge', 26, 80, 16, 1.0, 'WOOF!', length=16, speed=1.4), atk('cone', 28, 90, 7, .9, 'CRACK', angle=80), atk('summon', 30, 260, 16, 0, 'HERE, DOGS', mob='heeler', count=1), atk('melee', 16, 40, 3, .8, 'SNAP')], voice='growl', text='A sheepdog as big as a house.')
miniboss('cartbreaker', 'The Giant Worm', tip='Dodge its charge. Hit it while it is stuck in the ground.', body=[P('head', (0, 2, -40), [B((-13, 0, -14), (26, 21, 18), '#9a7856', 'scales'), B((-9, 4, -14.6), (18, 13, 1), '#2a1812'), *[B((-9 + i * 4, 4 + (i % 2) * 9, -16.5), (3, 4, 3), BONE, 'bone') for i in range(5)], B((-11, 17, -15), (4, 4, 2), LAMP, 'glow', True), B((7, 17, -15), (4, 4, 2), LAMP, 'glow', True)], role='head'),
    *[P(n, (0, 2, z), [B((-w / 2, 0, -9), (w, w * .72, 18), '#8a6a4c', 'scales'), B((-w / 2 - 1, 0, -4), (w + 2, w * .78, 6), '#6e523a', 'scales'), *([B((w / 2 - 1, 3, -6), (3, 12, 12), WOOD, 'wood'), B((-w / 2 - 2, 3, -6), (3, 12, 12), WOOD, 'wood')] if i % 2 else [])], role='sway') for i, (n, z, w) in enumerate((('body', -20, 25), ('s2', -3, 24), ('s3', 14, 21), ('s4', 30, 17), ('s5', 44, 11)))]],
    hits=50, size=1.2, box=(2.4, 1.8), speed=.9, arena=18, traits=['stuck_after_charge'], attacks=[atk('charge', 28, 90, 18, 1.0, 'RUMBLE', length=18), atk('leap', 30, 110, 14, 1.1, 'BELOW YOU', radius=4, color='#8a6a4c'), atk('slam', 30, 130, 6, .9, 'DUM DUM DUM', radius=6, rings=2), atk('shoot', 24, 100, 16, .7, 'PTOO', look='cobblestone', count=5, spread=40, arc=True)], voice='growl', text='It has eaten four carts.')
miniboss('number_six', 'The Runaway House', tip='Ride beside it, never in front of it, and hit its legs.', body=amble('#8a7a68', '#6a5a4a', '#b5a286', harness=True) + house('lamp') + [P('rope', (0, 40, 24), [B((-.6, -1, 0), (1.2, 1.2, 26), '#c8b080', 'cloth'), B((-1.4, -1.8, 25), (2.8, 2.8, 4), RED, 'cloth')], rot=(20, 0, 0), role='tail')],
    hits=60, size=2.6, box=(4.6, 7.5), speed=1.2, arena=70, mercy=True, voice='growl', gesture='charge', traits=['shoves'], phases=[
        phase(1.0, [atk('custom', 20, 30, 70, .8, 'KEEP UP', hook='lap'), atk('slam', 34, 110, 9, .9, 'STOMP', radius=9, rings=1), atk('shoot', 28, 120, 24, .7, 'BOXES!', look='packing_crate', count=3, spread=40, arc=True)]),
        phase(.5, [atk('custom', 20, 40, 70, .8, 'KEEP UP', hook='lap'), atk('slam', 32, 90, 9, .9, 'STOMP STOMP', radius=9, rings=2), atk('shoot', 26, 100, 24, .7, 'BOXES!', look='packing_crate', count=6, spread=70, arc=True)])],
    end='It kneels down. The house is still in one piece.', text="Wen's house, on its Walker. It has been running for years.")

_white, _white2, _dark = '#f1eee6', '#d9d4c6', '#3a3a44'


def giant():
    """Six legs, a white coat down to its knees, a low head with horns like two bent trees."""
    out = [P('body', (0, 26, 0), [B((-12, 0, -24), (24, 18, 48), _white, 'fur'), B((-14, 5, -25), (28, 14, 17), _white, 'fur'), B((-13, 6, 8), (26, 14, 16), _white, 'fur'), B((-9, 17, -22), (18, 7, 20), _white, 'fur'), B((-7, 23, -20), (14, 4, 13), _white2, 'fur'), B((-8, 17, 6), (16, 4, 16), _white2, 'fur'),
        *[B((s * 12 - 1.5, -7 - (i % 2) * 3, -23 + i * 8), (3, 12 + (i % 2) * 3, 7), _white2 if i % 2 else _white, 'fur') for i in range(6) for s in (-1, 1)], B((-10, -4, -22), (20, 5, 44), _white2, 'fur')], role='body')]
    for i, z in enumerate((-18, 0, 18)):
        for s in (-1, 1): out.append(P(f'leg_{i}{"r" if s < 0 else "l"}', (s * 11, 28, z), [B((-5, -13, -5), (10, 16, 10), _white, 'fur'), B((-4, -25, -4), (8, 13, 8), _white2, 'fur'), B((-5.5, -28, -7), (11, 5, 12), _dark, 'bone'), *[B((-5 + k * 4, -28, -9), (2.6, 3, 3), BONE, 'bone') for k in range(3)], B((-4.4, -16, -5.6), (8.8, 2, 1), '#c0392b', 'chalk')], role='leg'))
    out += [P('neck', (0, 40, -22), [B((-7, -9, -16), (14, 16, 18), _white, 'fur'), B((-8, -14, -13), (16, 8, 14), _white2, 'fur')], rot=(14, 0, 0)),
            P('head', (0, 35, -38), [B((-6.5, -6, -12), (13, 13, 15), _white, 'fur'), B((-5, -8, -20), (10, 9, 10), _white2, 'fur'), B((-3.6, -3, -20.6), (2.4, 2.4, 1), _dark), B((1.2, -3, -20.6), (2.4, 2.4, 1), _dark), B((-6.9, 1, -10), (1, 3, 4), '#ff5a3a', 'glow', True), B((5.9, 1, -10), (1, 3, 4), '#ff5a3a', 'glow', True), B((-7, 5, -11), (14, 3, 10), _white2, 'fur')], role='head'),
            P('jaw', (0, 28, -46), [B((-4.6, -3, -11), (9.2, 3, 14), _white2, 'fur'), *[B((-4 + k * 2.4, 0, -10.6), (1.4, 2, 1.4), BONE, 'bone') for k in range(4)], B((-3, -10, -8), (6, 8, 5), _white, 'fur')], role='jaw')]
    for s, n in ((-1, 'r'), (1, 'l')): out += [P(f'horn_{n}', (s * 6, 42, -40), [B((-2 if s > 0 else -9, -2, -2), (11, 5, 5), _dark, 'bone'), B((s * 10 - 2, 0, -2.4), (4.4, 13, 4.4), _dark, 'bone'), B((s * 8 - 1.5, 11, -6), (3.4, 4, 9), '#55555f', 'bone'), B((s * 7 - 1, 13, -12), (2.4, 3, 8), BONE, 'bone')], rot=(0, 0, s * 8), parent='head')]
    return out + [P('tail', (0, 42, 24), [B((-2, -16, 0), (4, 18, 3), _white2, 'fur'), B((-3.5, -23, -.6), (7, 8, 5), _white, 'fur')], rot=(16, 0, 0), role='tail')]


boss('follower', 'The Giant Walker', tip='Step off the red lines before it stomps, then hit its legs.', body=giant(), hits=165, size=3.3, box=(6.4, 7.0), speed=.95, arena=34, music='boss_last_migration', voice='growl', gesture='charge', traits=['shoves'], phases=[
        phase(1.0, [atk('lines', 38, 70, 24, 1.0, 'STOMP', count=3, length=26, width=3, color='#c0392b'), atk('slam', 32, 110, 8, .9, 'STOMP', radius=8, rings=1, color='#c0392b'), atk('charge', 34, 130, 24, .9, 'RUN!', length=20, speed=1.1)]),
        phase(.66, [atk('lines', 36, 76, 24, 1.0, 'STOMP STOMP', count=5, length=26, width=3, color='#c0392b'), atk('slam', 30, 100, 9, .9, 'STOMP', radius=9, rings=2, color='#c0392b'), atk('charge', 32, 120, 24, .9, 'RUN!', length=20, speed=1.2), atk('summon', 30, 320, 30, 0, 'SQUAWK', mob='gleaner', count=1)], say='It stamps with all six feet.'),
        phase(.32, [atk('lines', 34, 66, 26, 1.0, 'STOMP STOMP STOMP', count=7, length=28, width=3, color='#c0392b'), atk('slam', 28, 90, 10, .9, 'STOMP', radius=10, rings=3, color='#c0392b'), atk('rain', 32, 130, 24, .8, 'ROCKS!', count=10, radius=13, look='road_slate'), atk('charge', 30, 110, 24, .9, 'RUN!', length=22, speed=1.3)], say='It is angry now. Rocks fall from the houses around the square.')],
    text='A giant white beast. It has hunted the town for years.')


# --- the three kinds of people that live here ------------------------------------------------------------------------------
def stilt(skin='#b98a62', top=RED, hat=SLATE, scarf=LAMP, extra=(), old=False):
    """Two and a half blocks: heron legs, long coat, small round hat."""
    leg = '#6e4a2c'
    return [P('body', (0, 20, 0), [B((-4, 0, -2.5), (8, 11, 5), top, 'cloth'), B((-4.6, -5, -3), (9.2, 7, 6), top, 'cloth'), B((-4.8, 8, -3.2), (9.6, 3, 6.4), scarf, 'cloth'), B((1, 1, -3.6), (2, 8, 1), scarf, 'cloth')], rot=(10 if old else 0, 0, 0), role='body'),
            P('head', (0, 31, -1), [B((-1.5, 0, -1.5), (3, 3, 3), skin, 'skin'), B((-3.5, 2, -3.5), (7, 7, 7), skin, f'face:{"old" if old else "calm"}'), B((-1, 4, -7), (2, 2, 4), '#8f6a48', 'skin'), B((-3.8, 5, .5), (7.6, 4, 3.4), '#cfc8bb' if old else '#4a3020', 'fur'), B((-5, 8, -5), (10, 1, 10), hat, 'cloth'), B((-3, 9, -3), (6, 3, 6), hat, 'cloth')], role='head'),
            *[P(f'arm_{n}', (s * 5, 30, 0), [B((-1.2, -13, -1.5), (2.4, 14, 3), top, 'cloth'), B((-1, -16, -1), (2, 3, 2), skin, 'skin')], rot=(0, 0, s * 4), role='arm') for s, n in ((-1, 'r'), (1, 'l'))],
            *[P(f'leg_{n}', (s * 2.4, 20, 0), [B((-1.5, -10, -1.5), (3, 11, 3), '#5a4a3c', 'cloth'), B((-1, -19, -.6), (2, 10, 2), leg, 'bone'), B((-1.6, -11, -.2), (3, 3, 3), leg, 'bone'), B((-1, -20, -5), (2, 1.2, 7), leg, 'bone'), B((-3, -20, -3), (6, 1, 2), leg, 'bone')], role='leg') for s, n in ((-1, 'r'), (1, 'l'))], *extra]


def barrow(fur='#6a6460', top='#50738a', stripe=BONE, extra=()):
    """Low and broad like a badger."""
    return [P('body', (0, 6, 0), [B((-8, 0, -5), (16, 13, 11), top, 'cloth'), B((-8.5, -1, -5.5), (17, 4, 12), WOOD2, 'cloth'), B((-7, 9, -5.6), (14, 5, 2), stripe, 'fur'), B((-4, 1, -6), (8, 8, 1), '#c8b080', 'cloth')], role='body'),
            P('head', (0, 18, -3), [B((-5.5, -1, -5), (11, 9, 9), fur, 'fur'), B((-1.5, 1, -5.4), (3, 7.4, 9.8), stripe, 'fur'), B((-2.5, -1, -9), (5, 4, 5), stripe, 'fur'), B((-1, 1.8, -9.6), (2, 1.6, 1), '#1c1a1c'), B((-4, 3, -5.6), (1.6, 1.6, 1), '#15120f', 'eyes'), B((2.4, 3, -5.6), (1.6, 1.6, 1), '#15120f', 'eyes'), B((-6, 6.5, -1), (3, 3, 2), stripe, 'fur'), B((3, 6.5, -1), (3, 3, 2), stripe, 'fur')], role='head'),
            *[P(f'arm_{n}', (s * 9.5, 17, -1), [B((-2.5, -11, -2.5), (5, 12, 5), top, 'cloth'), B((-3, -14, -3.5), (6, 4, 6), fur, 'fur')], rot=(14, 0, s * 6), role='arm') for s, n in ((-1, 'r'), (1, 'l'))],
            *[P(f'leg_{n}', (s * 4.5, 6, 0), [B((-3, -6, -3), (6, 7, 6), '#4a4038', 'cloth'), B((-3.4, -6, -5), (6.8, 3, 8), fur, 'fur')], role='leg') for s, n in ((-1, 'r'), (1, 'l'))], *extra]


def roomer(skin='#c9a27c', shirt=OCHRE, wall=BONE, roof=RED, rooms=2, smoke=False, apron=None, extra=()):
    """A snail's foot, a person's front, and a house that gains a room every ten years."""
    shell = []
    for i in range(rooms):
        w = 13 - 1.6 * i; y = i * 8; x = (-1) ** i * .9 * i
        shell += [B((x - w / 2, y, -w / 2), (w, 8, w), wall if i % 2 == 0 else '#d8c8a4', 'wood'), B((x - w / 2 - .5, y + 7, -w / 2 - .5), (w + 1, 1.6, w + 1), WOOD2, 'wood'), B((x - 1.5, y + 2.4, w / 2 - .4), (3, 3.4, 1), LAMP, 'glow', True), B((x + w / 2 - .4, y + 2.4, -1.5), (1, 3.4, 3), LAMP, 'glow', True), B((x - w / 2 - .6, y + 2.4, -1.5), (1, 3.4, 3), LAMP, 'glow', True)]
    y = rooms * 8; w = 14 - 1.6 * (rooms - 1); x = (-1) ** (rooms - 1) * .9 * (rooms - 1)
    shell += [B((x - w / 2, y, -w / 2), (w, 3, w), roof, 'cloth'), B((x - w / 2 + 2, y + 3, -w / 2 + 1), (w - 4, 2.6, w - 2), roof, 'cloth'), B((x - w / 2 + 4.5, y + 5.4, -w / 2 + 2), (max(1, w - 9), 2, w - 4), roof, 'cloth')]
    if smoke: shell += [B((x + 2, y + 2, 1), (3, 9, 3), '#7a6a60', 'stone'), B((x + 1.5, y + 10, .5), (4, 1.6, 4), '#4a4038', 'stone')]
    return [P('body', (0, 0, 0), [B((-5, 0, -9), (10, 4, 26), skin, 'skin'), B((-4, 0, 16), (8, 2.4, 7), skin, 'skin'), B((-5.6, 0, -10), (11.2, 1.6, 27), '#a8845f', 'skin'), B((-4.5, 3.6, -9), (9, 12, 7), shirt, 'cloth'), apron and B((-3.6, 4, -9.8), (7.2, 10, 1), apron, 'cloth')], role='body'),
            P('shell', (0, 4, 7), shell, role='bob'),
            P('head', (0, 15.6, -6), [B((-4, 0, -4), (8, 8, 8), skin, 'face:calm'), B((-1, 2.6, -5), (2, 2, 1), '#b48a64', 'skin'), B((-4.5, 7, -4.5), (9, 1.6, 9), roof, 'cloth')], role='head'),
            *[P(f'horn_{n}', (s * 2.4, 23, -7), [B((-.7, 0, -.7), (1.4, 5, 1.4), skin, 'skin'), B((-1.3, 5, -1.3), (2.6, 2.6, 2.6), '#1c1410', 'eyes')], parent='head', rot=(-10, 0, s * 14), role='ear') for s, n in ((-1, 'r'), (1, 'l'))],
            *[P(f'arm_{n}', (s * 6, 14, -6), [B((-1.6, -9, -1.6), (3.2, 10, 3.2), shirt, 'cloth'), B((-1.4, -11, -1.4), (2.8, 2.6, 2.8), skin, 'skin')], rot=(22, 0, s * 5), role='arm') for s, n in ((-1, 'r'), (1, 'l'))], *extra]


import sys, types  # noqa: E402
sys.modules['last_migration'] = _m = types.ModuleType('last_migration'); _m.__dict__.update({k: v for k, v in globals().items() if k != '_m'})   # the people use the figures' colours
from last_migration_builds import *  # noqa: E402,F401
from last_migration_people import *  # noqa: E402,F401
