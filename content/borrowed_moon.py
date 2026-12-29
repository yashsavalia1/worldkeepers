"""The Moon: land, blocks, things and creatures. Rooms, buildings and people are in the files next to this one. Items, recipes, names and texts come from the plan."""
from wk import *
from rooms import around

DUST, CORE, IRON, IRON2, YELLOW, SEA = '#cfcbc2', '#8f8d8a', '#5c6672', '#3d4550', '#e8c33b', '#2f6c7d'
BRASS, BRASS2, PAPER, INK, WOOD, LAMP = '#c89b3c', '#8a6420', '#efe8d6', '#1d2230', '#7a5a3c', '#ffe9a8'

# --- the land: grey hills under a black sky. What grows and lies around changes with the place it lies around ---------------
EARTHLY = [sc('piece_of_earth', .07), sc('tethered_tree', .05)]
STAPLES = [sc('door_staple', .4), sc('small_staple', .05)]
CROPS = [sc('farmersdelight:wild_potatoes', .6, 16), sc('farmersdelight:wild_carrots', .6, 16), sc('minecraft:melon', .12)]  # what grows wild here, the same three as in FOOD of design/coins.py. Moon dust holds no plant, they need one of the spots of other earth
W = world('borrowed_moon', 'The Moon', act=2, subtitle='You jump high here, and you fall slowly', arrival='town', tint='#dfe3ee',
  gen=dict(gen('hills', base=76, amp=9, rough=.35, scale=110, stone='moon_core', deep='moon_core', drama=.35, floats=.5), min_y=-64, height=384),
  sky=sky(day=False, time=5000, fog='#222b42', sky='#0b0d14', stars=True, light=.62, sun=False, fog_near=110, fog_far=460, orb=dict(colors=['#2f74c0', '#4f9a55', '#eef4fa'], size=54, height=29)),
  zones=[
    zone('town_land', 'The Town Land', ring(0, 150), 'moon_dust', 'moon_core', amp=2, grass='#9aa08a', particles='white_ash', sound='gravel', scatter=[sc('moon_rock', .15), sc('crater', .08), sc('door_staple', .15), sc('dust_potato_plant', .15, 2), *CROPS], spawns=[sp('dust_ray', 6, (2, 4))]),
    zone('grey_fields', 'The Grey Fields', around('grey_fields', 'farm'), 'moon_dust', 'moon_core', amp=6, grass='#6f9d52', particles='white_ash', sound='gravel',
      scatter=[sc('dust_potato_plant', 1, 7), sc('dust_potato_plant', .5, 5), sc('moon_rock', .15), sc('crater', .2), sc('scarecrow', .06), sc('hay_rick', .05), sc('field_fence', .12), *STAPLES, *EARTHLY, *CROPS],
      spawns=[sp('drifter', 12, (1, 3)), sp('tare', 8, (1, 3)), sp('dust_ray', 6, (2, 4))]),
    zone('standing_sea', 'The Standing Sea', around('standing_sea', 'harbour', 'ship_graveyard'), 'pale_sand', 'moon_core', amp=3, grass='#8fa06a', water=SEA, particles='white_ash', sound='sand',
      scatter=[sc('tide_pool', .25), sc('upturned_boat', .07), sc('buoy', .08), sc('net_rack', .06), sc('driftwood', .25), sc('shell_heap', .25), *STAPLES],
      spawns=[sp('slosh', 11, (1, 2)), sp('squatter', 6, (1, 1)), sp('tare', 6, (1, 2))]),
    zone('lamp_street', 'The Lamp Street', around('lamp_street'), 'moon_dust', 'moon_core', amp=3, grass='#9aa08a', particles='white_ash', sound='gravel',
      scatter=[sc('lost_lamp', .7), sc('moon_rock', .2), sc('crate_stack', .06), sc('lost_chair', .12), *STAPLES, *CROPS],
      spawns=[sp('lamplighter', 12, (1, 2)), sp('squatter', 6, (1, 1))]),
    zone('crack', 'The Crack', around('crack', 'tunnels'), 'moon_core', 'moon_core', amp=9, grass='#9aa08a', particles='white_ash', sound='stone',
      scatter=[sc('crack_vent', .3), sc('needle', .05), sc('bent_girder', .08), sc('moon_rock', .35), *STAPLES],
      spawns=[sp('staple_beetle', 11, (1, 2)), sp('cutout', 7, (1, 1)), sp('sinker', 5, (1, 1))]),
    zone('grey_land', 'The Grey Land', None, 'moon_dust', 'moon_core', amp=9, grass='#9aa08a', particles='white_ash', sound='gravel',
      scatter=[sc('moon_rock', .4), sc('crater', .4), sc('lift_hole', .08), sc('bent_girder', .05), sc('dust_potato_plant', .3, 2), sc('crate_stack', .03), *STAPLES, *EARTHLY, *CROPS],
      spawns=[sp('drifter', 7, (1, 2)), sp('tare', 9, (1, 3)), sp('cutout', 5, (1, 1)), sp('squatter', 4, (1, 1)), sp('staple_beetle', 4, (1, 1)), sp('dust_ray', 6, (2, 4))]),
  ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('moon_dust', 'Moon Dust', 'sand', [DUST, '#bdb8ad', '#dedad1'], hard=.6)
block('moon_core', 'Moon Rock', 'stone', ['#a4a19b', '#8b8883', '#bbb8b0'], hard=1.6)
block('pale_sand', 'Moon Sand', 'sand', ['#d9cfb4', '#c8bc9c', '#e8e0ca'], hard=.6)
block('dust_brick', 'Moon Brick', 'bricks', [DUST, '#a9a498', '#dfdbd2'], shape='set')
block('office_tile', 'Yellow Tile', 'tiles', [YELLOW, '#c79f22', '#f4d96a'], shape='set')
block('staple_iron_plate', 'Moon Iron Plate', 'plate', [IRON, IRON2, '#7c8794'], shape='set', hard=3)
block('girder', 'Girder', 'grate', [IRON, IRON2, '#8792a0'], shape='pillar', hard=2.5, sound='metal')
block('filing_drawer', 'Drawer Wall', 'planks', ['#8c9078', '#6d715c', BRASS], hard=1.2, sound='metal')
block('cut_edge', 'Cut Earth', 'dirt', ['#7a5638', '#5e4029', '#9a7a55'], shape='pillar', hard=.8)
block('hall_glass', 'Pale Glass', 'glass', ['#e8f0ee', '#b9cfd2', '#ffffff'], hard=1)
block('standing_water', 'Standing Water', 'glass', ['#3f8ea3', SEA, '#8fd0dc'], hard=-1, light=4, drops=None, text='The sea stands up here like a wall.')
block('brass', 'Moon Brass', 'gold', [BRASS, BRASS2, '#f0cf7a'], shape='set', hard=2, sound='copper')
block('yellow_lamp', 'Yellow Lamp', 'lamp', [LAMP, BRASS, '#ffffff'], light=15, glow=True, hard=.6)
block('lit_window', 'Bright Window', 'lamp', ['#8a744c', '#ffc65c', '#fff0b8'], light=11, glow=True, hard=.6, sound='glass')
block('dust_potato_plant', 'Moon Potato', 'crop', ['#8ea07a', '#c9b98a', '#e3dccb'], hard=0, drops='dust_potato')
block('staple_scrap', 'Rusty Staple', 'rust', ['#8a5a40', '#a86a44', '#5c5450'], hard=2.4, sound='metal', ore=('staple_scrap', 30, 100, 9))
block('crack', 'Bright Crack', 'crystal', ['#cfe6ff', '#8fb7ff', '#ffffff'], hard=-1, light=13, glow=True, sound='crystal', drops=None)
block('crack_stone', 'Cracked Moon Rock', 'ore', ['#a4a19b', '#8fb7ff', '#e8f4ff'], hard=1.8, light=6, glow=True)
block('staple_dark', 'Dark Iron', 'plate', ['#3b444f', '#262d36', '#5a6572'], shape='set', hard=3, sound='metal')
block('staple_bright', 'Bright Iron', 'plate', ['#8d9aa8', '#66727f', '#c3ccd6'], shape='set', hard=3, sound='metal')
block('staple_rust', 'Rusty Iron', 'rust', ['#7a5a48', '#a0623a', '#4d4a4c'], hard=2.6, sound='metal')
block('big_rope', 'Big Rope', 'cloth', ['#c4a672', '#9a7c4a', '#e2c994'], shape='pillar', hard=1.2, sound='wood', climb=True, drops=None)
block('big_rope_dark', 'Dark Big Rope', 'cloth', ['#7d6440', '#5a4629', '#9a8258'], shape='pillar', hard=1.2, sound='wood', climb=True, drops=None)
block('district_roof', 'Blue Roof Tile', 'roof_tiles', ['#3f5a66', '#2c414b', '#5d7c88'], shape='set', hard=1.4)
block('sewn_turf', 'Earth Grass', 'grass', ['#6fa04e', '#5b8a3f', '#8abb63'], hard=.6, drops='minecraft:dirt')
block('sea_stripes', 'Sea Stripes', 'stripes', ['#2f6c7d', '#e9e6de', '#8fd0dc'], hard=1.2)
block('wet_boards', 'Wet Boards', 'planks', ['#5a4634', '#49382a', '#7f95a0'], hard=1.5, sound='wood', slip=.98)
block('red_cord', 'Red Cord', 'cloth', ['#b0463c', '#7c2c28', YELLOW], shape='pillar', hard=-1, light=6, use='cord', drops=None, text='Click it.')
block('lift_stone', 'Lift Stone', 'circuit', ['#c8ccd4', IRON2, '#ffffff'], hard=-1, light=11, glow=True, drops=None, text='Lifts you up when you are light.')
block('wind_stone', 'Wind Stone', 'circuit', ['#dfe4ec', '#8d9aa8', '#ffffff'], hard=-1, light=13, glow=True, drops=None, text='Carries you to the roof when you are light.')
block('loose_plate', 'Loose Plate', 'plate', ['#9ab0b8', '#a8583c'], shape='prop', sound='metal', hard=-1, drops=None, light=5, model=[B((1, 0, 3), (14, 3, 11), '#9ab0b8', 'metal'), B((2, 3, 4), (12, 2, 9), '#7f979f', 'metal', turn=('z', 22.5)), B((3, 1, 2), (3, 6, 2), '#a8583c', 'rust'), B((11, 2, 11), (2, 2, 2), '#d8e4e8', 'metal'), B((3, 2, 11), (2, 2, 2), '#d8e4e8', 'metal')])

# --- things of the plan that do something ----------------------------------------------------------------------------------
item('weighted_boots', 'Boot Weights', 'boots', [IRON2, IRON, BRASS], kind='tool', stack=1, use='boots')
item('moon_springs', 'Moon Springs', 'boots', [IRON2, IRON, BRASS], kind='tool', stack=1, use='springs')
food('dust_potato', 'Moon Potato', 'root', ['#cdbf9c', '#a08f6a', '#e6dcc2'], 3, .5)
food('carp_pie', 'Heavy Fish Pie', 'bread', ['#d59a4e', '#8c5a26', '#f3cf8e'], 10, .9)
accessory('paperweight', 'Heavy Charm', 'stone', [BRASS, BRASS2, '#f0cf7a'], effect='paperweight', text='Hits push you back less.')
accessory('clerks_cuff', 'Sea Bracelet', 'cloth', [INK, PAPER, YELLOW], slot='ring', effect='cuff', text='Each hit you land heals you a little.')
import borrowed_moon_gear  # noqa: E402,F401
import borrowed_moon_extra  # noqa: E402,F401

recipe('dust_brick', 4, 'moon_dust*4')
recipe('staple_iron_plate', 4, 'staple_iron*2', 'dust_brick*2')
recipe('girder', 4, 'staple_iron*3')
recipe('brass', 4, 'staple_iron*1', 'copper_ingot*2')
recipe('hall_glass', 4, 'glass*4', 'moon_dust*1')
recipe('yellow_lamp', 2, 'glowstone_dust*2', 'glass*1', 'staple_iron*1')
recipe('filing_drawer', 2, 'oak_planks*3', 'staple_iron*1')
recipe('district_roof', 6, 'dust_brick*6', 'blue_dye*1')
recipe('pale_sand', 4, 'moon_dust*2', 'sand*2')

# --- creatures --------------------------------------------------------------------------------------------------------
EYE = '#f7f4e6'


def legs2(x, y, w, color, pattern='plain', z=0, foot=None):
    """A left and a right leg with the joint at height y."""
    return [P(f'leg{i}', (s * x, y, z), [B((-w / 2, -y, -w / 2), (w, y, w), color, pattern)] + ([B((-w / 2 - .5, -y, -w / 2 - 2), (w + 1, 1.5, w + 2), foot, 'metal')] if foot else []), role='leg') for i, s in enumerate((-1, 1))]


mob('tare', 'Tare', hits=3, hurts='light', speed=1.25, size=1.0, box=(.8, 1.2), voice='metal', gesture='grab', body=[
  P('body', (0, 9, 0), [B((-5, -5, -5), (10, 10, 10), '#d7cfb8', 'fur'), B((-6, -4, -4), (12, 8, 8), '#c9c0a6', 'fur'), B((-4, -1, -5.6), (8, 4, 1), EYE, 'eyes')], role='body'),
  P('hook', (0, 14, 0), [B((-1, 0, -1), (2, 7, 2), IRON, 'metal'), B((-1, 6, -7), (2, 2, 7), IRON, 'metal'), B((-1, 1, -8), (2, 6, 2), IRON, 'metal'), B((-1, 1, -6), (2, 2, 2), '#aab4c0', 'metal')], role='head'),
  *legs2(2.5, 4, 2, INK, foot=IRON2), P('arm0', (-6, 9, 0), [B((-2, -5, -1), (2, 6, 2), '#c9c0a6', 'fur')], role='arm'), P('arm1', (6, 9, 0), [B((0, -5, -1), (2, 6, 2), '#c9c0a6', 'fur')], role='arm')],
  traits=['steals', 'pack'], attacks=[atk('leap', windup=16, cooldown=70, range=6, radius=2, tell='MINE', color='#c89b3c')],
  drops=[('iron_nugget', 1, 3, .8)], text='Steals an item and runs away.')

mob('sinker', 'Sinker', hits=5, speed=1.1, size=1.2, box=(1.5, 1.0), move='walk', voice='beast', body=[
  P('body', (0, 6, 0), [B((-5, -5, -14), (10, 9, 24), '#8d94a0', 'scales'), B((-4, -6, -12), (8, 2, 20), '#d5d3cb', 'plain'), B((-1, 4, -4), (2, 9, 8), '#6b7280', 'scales'), B((-1, 11, 0), (2, 3, 6), '#6b7280', 'scales')], role='body'),
  P('jaw', (0, 4, -14), [B((-4, -3, -6), (8, 3, 7), '#6b7280', 'scales'), B((-3, 0, -5), (6, 1, 5), '#f4f0e4', 'bone')], role='jaw'),
  P('head', (0, 6, -14), [B((-4.5, -1, -7), (9, 5, 8), '#8d94a0', 'scales'), B((-5, 1, -5), (10, 2, 2), '#f0d060', glow=True)], role='head'),
  P('tail', (0, 6, 10), [B((-2, -2, 0), (4, 5, 8), '#8d94a0', 'scales'), B((-1, -5, 7), (2, 13, 4), '#6b7280', 'scales')], role='tail'),
  P('fin0', (-5, 3, -4), [B((-7, -1, 0), (7, 1, 6), '#6b7280', 'scales')], role='wing'), P('fin1', (5, 3, -4), [B((0, -1, 0), (7, 1, 6), '#6b7280', 'scales')], role='wing')],
  traits=['ambush'], attacks=[atk('custom', hook='sinker', windup=18, cooldown=60, range=5, tell='SNAP', color='#e8c33b')],
  drops=[('bone', 0, 2, .6)], text="Bites from below. Can't feel you when you are light.")

mob('drifter', 'Drifter', hits=4, hurts='light', speed=.8, move='float', size=1.3, box=(1.2, 1.9), voice='ghost', gesture='grab', body=[
  P('bag', (0, 18, 0), [B((-6, 0, -6), (12, 11, 12), '#e4eaf0', 'cloth'), B((-7, 2, -5), (14, 7, 10), '#d3dde6', 'cloth'), B((-4, 10, -4), (8, 3, 8), '#f4f7fa', 'cloth'), B((-3, 3, -6.6), (6, 3, 1), INK, 'eyes')], role='bob'),
  *[P(f'arm{i}', (x, 18, z), [B((-1, -15 - i % 2 * 3, -1), (2, 15 + i % 2 * 3, 2), '#b9c9d6', 'cloth')], role='sway') for i, (x, z) in enumerate(((-5, -4), (5, -4), (-5, 4), (5, 4), (0, 0)))]],
  attacks=[atk('custom', hook='wrap', windup=20, cooldown=110, range=3, tell='UP WE GO', color='#bfe3ff')],
  drops=[('bag_silk', 1, 3, 1)], text='Lifts you up. Be heavy to break free. Drops Balloon Silk.')

mob('counterweights', 'Counterweights', hits=6, speed=.9, move='hop', size=1.2, box=(1.7, 1.7), voice='metal', gesture='charge', body=[
  P('pulley', (0, 20, 0), [B((-1, 0, -3), (2, 6, 6), BRASS, 'metal'), B((-9, 2, -1), (18, 2, 2), IRON2, 'metal')], role='body'),
  P('ball0', (-9, 21, 0), [B((-.5, -8, -.5), (1, 8, 1), '#aab4c0', 'metal'), B((-5, -18, -5), (10, 10, 10), IRON, 'metal'), B((-3, -14, -5.6), (6, 3, 1), EYE, 'eyes'), B((-3, -21, -1), (2, 3, 2), INK), B((1, -21, -1), (2, 3, 2), INK)], role='sway'),
  P('ball1', (9, 21, 0), [B((-.5, -4, -.5), (1, 4, 1), '#aab4c0', 'metal'), B((-5, -14, -5), (10, 10, 10), IRON2, 'metal'), B((-3, -10, -5.6), (6, 3, 1), EYE, 'eyes'), B((-3, -17, -1), (2, 3, 2), INK), B((1, -17, -1), (2, 3, 2), INK)], role='sway')],
  attacks=[atk('slam', windup=22, cooldown=70, range=4, radius=3, tell='ONE DOWN'), atk('leap', windup=20, cooldown=90, range=8, radius=3, tell='ONE UP')],
  drops=[('iron_nugget', 2, 4, .8)], text='Two iron balls on a rope. One drops, the other rises.')

mob('cornerman', 'Cornerman', hits=5, speed=1.0, move='climb', size=1.15, box=(.7, 2.3), voice='paper', gesture='throw', body=[
  P('body', (0, 20, 0), [B((-3, 0, -2), (6, 14, 4), '#2b3040', 'cloth'), B((-1, 2, -2.6), (2, 10, 1), PAPER, 'paper')], role='body'),
  P('neck', (0, 34, 0), [B((-1.5, 0, -1.5), (3, 4, 3), '#d8cbb4', 'skin'), B((-1.5, 3, -9), (3, 3, 9), '#d8cbb4', 'skin')], role='head'),
  P('face', (0, 36, -9), [B((-3, -4, -5), (6, 7, 5), '#d8cbb4', 'skin'), B((-3, -1, -5.6), (6, 2, 1), INK, 'eyes'), B((-4, 3, -6), (8, 1, 7), '#2b3040', 'cloth'), B((-3, 4, -5), (6, 3, 5), '#2b3040', 'cloth')], parent='neck', role='bob'),
  *[P(f'arm{i}', (s * 4, 33, 0), [B((-1, -20, -1), (2, 20, 2), '#2b3040', 'cloth'), B((-1, -24, -1), (2, 4, 2), '#d8cbb4', 'skin')], role='arm') for i, s in enumerate((-1, 1))], *legs2(2, 20, 2, '#1f2330', 'cloth')],
  traits=['climbs'], attacks=[atk('rain', windup=20, cooldown=80, range=14, count=3, radius=3, look='filing_drawer', tell='BELOW!', color='#8c9078')],
  drops=[('minecraft:paper', 1, 3, .6)], text='He climbs up the walls and drops drawers on you.')

mob('slosh', 'Slosh', hits=5, speed=.95, move='hop', size=1.4, box=(1.3, 1.3), voice='slime', gesture='charge', body=[
  P('water', (0, 8, 0), [B((-8, -8, -8), (16, 16, 16), '#4d9fb8', 'glass'), B((-9, 6, -5), (18, 2, 10), '#bfe6ee', 'plain'), B((-6, 8, -8.5), (5, 2, 5), '#e8f7fa', 'plain')], role='body'),
  P('fish', (0, 8, 0), [B((-2, -2, -5), (4, 5, 8), '#f08a3c', 'scales'), B((-1, -3, 3), (2, 7, 3), '#d06a24', 'scales'), B((-2.6, 0, -4), (5, 2, 2), INK, 'eyes')], role='bob')],
  traits=['weak:charge'], attacks=[atk('charge', windup=20, cooldown=80, range=10, speed=1.1, length=10, effect='slowness:3:1', tell='SPLOSH', color=SEA)],
  drops=[('cod', 0, 1, .6)], text='A piece of the sea with a fish in it.')

mob('staple_beetle', 'Staple Beetle', hits=6, speed=.9, size=1.1, box=(1.4, 1.1), voice='metal', gesture='charge', body=[
  P('body', (0, 9, 0), [B((-3, 2, -10), (6, 5, 20), IRON, 'metal'), B((-3, -8, -13), (6, 14, 4), IRON, 'metal'), B((-3, -8, 9), (6, 14, 4), IRON, 'metal'), B((-2, -9, -12), (4, 2, 2), '#c3ccd6', 'metal'), B((-2, -9, 10), (4, 2, 2), '#c3ccd6', 'metal'), B((-3.5, 6, -6), (7, 2, 12), YELLOW, 'stripes')], role='body'),
  P('head', (0, 13, -13), [B((-3, -2, -4), (6, 5, 4), IRON2, 'metal'), B((-3, 0, -4.6), (6, 2, 1), '#ffb84a', 'eyes', glow=True)], role='head'),
  *[P(f'leg{i}', (s * 3, 9, z), [B((-1 if s < 0 else 0, -1, -1), (1, 2, 2), INK), B((-5 if s < 0 else 0, 0, -1), (5, 1, 1), INK), B((-5 if s < 0 else 4, -9, -1), (1, 9, 1), INK)], role='leg') for i, (s, z) in enumerate(((-1, -5), (1, -5), (-1, 0), (1, 0), (-1, 5), (1, 5)))]],
  traits=['front_armour'], attacks=[atk('custom', hook='staple', windup=20, cooldown=90, range=3, tell='KA-CHUNK', color=IRON)],
  drops=[('staple_scrap', 1, 2, .8)], text='Staples your feet to the ground. Jump to get free. Hit it from behind.')

mob('cutout', 'Cutout', hits=5, hurts='normal', speed=1.0, move='float', size=1.3, box=(2.2, .5), voice='chalk', gesture='grab', body=[
  P('square', (0, 2, 0), [B((-14, 0, -14), (28, 1, 5), '#f4f2ea', 'chalk'), B((-14, 0, 9), (28, 1, 5), '#f4f2ea', 'chalk'), B((-14, 0, -9), (9, 1, 18), '#f4f2ea', 'chalk'), B((5, 0, -9), (9, 1, 18), '#f4f2ea', 'chalk'), B((-3, 0, -9), (2, 1, 4), '#f4f2ea', 'chalk'), B((-5, 0, 2), (3, 1, 7), '#f4f2ea', 'chalk'), B((2, 0, 2), (3, 1, 7), '#f4f2ea', 'chalk')], role='bob'),
  P('dots', (0, 4, 0), [B((-15, 0, -15), (2, 3, 2), '#4a78c8', 'chalk'), B((13, 0, -15), (2, 3, 2), '#4a78c8', 'chalk'), B((-15, 0, 13), (2, 3, 2), '#4a78c8', 'chalk'), B((13, 0, 13), (2, 3, 2), '#4a78c8', 'chalk')], role='spin')],
  traits=['immune:arrows', 'blanks'], attacks=[atk('custom', hook='fall_up', windup=24, cooldown=80, range=3, tell='CUT HERE', color='#f4f2ea')],
  drops=[('ink_sac', 1, 2, .8)], text='A floating white square. Stand inside it and you fall up.')

mob('squatter', 'Squatter', hits=7, hurts='heavy', speed=.75, size=1.4, box=(2.0, 2.0), voice='stone', gesture='shell', body=[
  P('house', (0, 8, 2), [B((-9, 0, -8), (18, 13, 17), '#e4dccb', 'stone'), B((-10, 13, -9), (20, 3, 19), '#8c3a2a', 'wood'), B((-7, 16, -6), (14, 3, 13), '#a0483a', 'wood'), B((-4, 19, -3), (8, 3, 7), '#8c3a2a', 'wood'), B((5, 15, 3), (4, 10, 4), '#7a5a48', 'stone'), B((-6, 5, -8.6), (4, 5, 1), '#ffd25a', glow=True), B((2, 0, -8.6), (4, 9, 1), '#5a3a26', 'wood')], role='body'),
  P('head', (0, 6, -7), [B((-4, -2, -5), (8, 5, 6), '#c8553a', 'scales'), B((-3, 3, -4), (1, 5, 1), '#c8553a'), B((2, 3, -4), (1, 5, 1), '#c8553a'), B((-3.5, 8, -4.5), (2, 2, 2), INK, 'eyes'), B((1.5, 8, -4.5), (2, 2, 2), INK, 'eyes')], role='head'),
  P('arm0', (-9, 7, -6), [B((-6, -2, -8), (6, 5, 9), '#d9664a', 'scales'), B((-6, -2, -13), (2, 4, 5), '#e8846a', 'scales'), B((-2, -2, -13), (2, 4, 5), '#e8846a', 'scales')], role='arm'), P('arm1', (9, 7, -6), [B((0, -2, -5), (4, 4, 6), '#d9664a', 'scales'), B((0, -2, -9), (1.5, 3, 4), '#e8846a', 'scales'), B((2.5, -2, -9), (1.5, 3, 4), '#e8846a', 'scales')], role='arm'),
  *[P(f'leg{i}', (sx * 8, 6, z), [B((-6 if sx < 0 else 0, -1, -1), (6, 2, 2), '#c8553a', 'scales'), B((-7 if sx < 0 else 5, -6, -1), (2, 7, 2), '#a8442e', 'scales')], role='leg') for i, (sx, z) in enumerate(((-1, -3), (1, -3), (-1, 3), (1, 3), (-1, 8), (1, 8)))]],
  traits=['front_armour'], attacks=[atk('melee', windup=18, cooldown=45, range=3.5, arc=140, tell='SNIP'), atk('charge', windup=24, cooldown=110, range=10, length=9, tell='VISITORS', color='#c8553a')],
  drops=[('iron_nugget', 1, 3, .6)], text='A crab that lives in a small house. Its front is armor.')

mob('lamplighter', 'Lamplighter', hits=5, hurts='normal', speed=.8, move='float', size=1.2, box=(1.5, 1.4), voice='fish', gesture='bite', body=[
  P('body', (0, 8, 0), [B((-6, -5, -7), (12, 11, 15), '#2b3a4a', 'scales'), B((-5, -6, -5), (10, 2, 11), '#1e2a36', 'scales'), B((-6.5, 2, -5), (13, 3, 2), '#e8f4ff', 'eyes', glow=True), B((-1, 6, -2), (2, 3, 8), '#3f5a66', 'scales')], role='bob'),
  P('jaw', (0, 5, -5), [B((-5.5, -4, -5), (11, 3, 8), '#24323f', 'scales'), B((-5, -1, -5), (10, 2, 1), '#efe9d8', 'bone')], role='jaw'), P('tail', (0, 8, 8), [B((-1, -5, 0), (2, 11, 7), '#3f5a66', 'scales')], role='tail'),
  P('rod', (0, 14, -4), [B((-.5, 0, -.5), (1, 7, 1), BRASS, 'metal'), B((-.5, 6, -9), (1, 1, 9), BRASS, 'metal'), B((-2.5, 2, -11), (5, 4, 5), YELLOW, 'metal'), B((-2, .5, -10.5), (4, 2, 4), '#fff2b0', glow=True)], role='sway')],
  traits=['ambush'], attacks=[atk('pull', windup=26, cooldown=120, range=10, radius=9, tell='COME AND SIGN', color='#fff2b0'), atk('melee', windup=16, cooldown=40, range=3, tell='CHOMP')], drops=[('fish_oil', 1, 2, 1)], text='Looks like a desk lamp. Pulls you in. Drops Lamp Oil.')

# The one to eat. As plain as Minecraft's own: 6 boxes and the pixels of the eyes, 16 pixels to a block.
_S, _L, _E = '#66709a', '#c6cde2', '#1c1a22'
mob('dust_ray', 'Dust Ray', hits=2, hurts='light', mood='calm', move='float', speed=.7, voice='squeak', box=(1.2, .4), drops=[('borrowed_moon:raw_ray', 2, 3, 1)], text='Glides over the moon dust. Drops Raw Ray.', body=[
    P('body', (0, 2, 0), [B((-4, 0, -7), (8, 3, 13), _S), B((-4.05, 1, -7.05), (1, 1, 1), _E), B((3.05, 1, -7.05), (1, 1, 1), _E)], role='body'),
    *[p for a, s in (('l', 1), ('r', -1)) for p in (P(f'slow_{a}', (s * 4, 3, 0), [B((0 if s > 0 else -7, 0, -5), (7, 1, 9), _S)], 'body', role='wing'), P(f'slow_tip_{a}', (s * 11, 3, 0), [B((0 if s > 0 else -5, 0, -3), (5, 1, 6), _L)], f'slow_{a}', role='wing'))],
    P('tail', (0, 3, 6), [B((-.5, 0, 0), (1, 1, 11), _L)], 'body', role='tail')])

# --- the minibosses and the final boss. What they drop stands in the plan ------------------------------------------------
WHALE = lambda anchors: [
  P('body', (0, 20, 0), [B((-17, -16, -30), (34, 28, 54), '#3b4a5c', 'plain'), B((-15, -18, -28), (30, 4, 48), '#c4cbd0', 'stripes'), B((-13, 10, -24), (26, 4, 40), '#4a5b6e', 'spots')] +
    [b for x, z in (((-9, -16), (9, -10), (-8, 4), (8, 12)) if anchors else ()) for b in (B((x - 1, 13, z - 1), (2, 11, 2), IRON, 'rust'), B((x - 5, 14, z - 1), (10, 2, 2), IRON, 'rust'), B((x - 2, 23, z - 2), (4, 2, 4), IRON2, 'rust'))], role='body'),
  P('head', (0, 20, -30), [B((-15, -12, -20), (30, 23, 20), '#3b4a5c', 'plain'), B((-15.6, -3, -10), (31.2, 3, 4), '#e9f2c9', 'eyes', glow=True), B((-12, 10, -16), (24, 2, 14), '#4a5b6e', 'spots')], role='head'),
  P('jaw', (0, 9, -30), [B((-14, -6, -19), (28, 6, 20), '#c4cbd0', 'stripes')], role='jaw'),
  P('fin0', (-17, 10, -14), [B((-20, -2, -6), (20, 3, 13), '#33414f', 'plain')], role='wing'), P('fin1', (17, 10, -14), [B((0, -2, -6), (20, 3, 13), '#33414f', 'plain')], role='wing'),
  P('tail', (0, 20, 24), [B((-9, -8, 0), (18, 15, 20), '#3b4a5c', 'plain'), B((-5, -4, 20), (10, 8, 14), '#3b4a5c', 'plain')], role='tail'),
  P('fluke', (0, 20, 56), [B((-24, -1, -2), (48, 3, 13), '#33414f', 'plain'), B((-6, -2, -4), (12, 5, 6), '#33414f', 'plain')], parent='tail', role='tail')]
miniboss('reverend', 'The Giant Rooster', hits=45, hurts='normal', speed=1.15, size=1.5, box=(1.9, 4.0), voice='bird', arena=17, body=[
  P('body', (0, 22, 0), [B((-8, -8, -10), (16, 15, 20), '#a8482c', 'feathers'), B((-7, -10, -9), (14, 3, 16), '#5a2a1e', 'feathers'), B((-6, 4, -12), (12, 9, 8), '#d98a3a', 'feathers')], role='body'),
  P('head', (0, 34, -9), [B((-4, 0, -4), (8, 11, 8), '#e0a04a', 'feathers'), B((-2, 4, -9), (4, 3, 5), '#e8c33b', 'bone'), B((-1, 10, -5), (2, 6, 10), '#d03a2e', 'cloth'), B((-2, -2, -7), (4, 5, 2), '#d03a2e', 'cloth'), B((-4.5, 6, -3), (9, 2, 2), INK, 'eyes')], role='head'),
  P('tail', (0, 27, 9), [B((-2, 0, 0), (4, 16, 6), '#1f4a44', 'feathers'), B((-6, -2, 0), (4, 13, 5), '#2c6a5c', 'feathers'), B((2, -2, 0), (4, 13, 5), '#2c6a5c', 'feathers'), B((-1.5, 13, 4), (3, 5, 8), '#1f4a44', 'feathers')], role='tail'),
  P('wing0', (-8, 26, -2), [B((-3, -11, -5), (3, 12, 14), '#7a3422', 'feathers')], role='wing'), P('wing1', (8, 26, -2), [B((0, -11, -5), (3, 12, 14), '#7a3422', 'feathers')], role='wing'),
  *[P(f'leg{i}', (s * 4, 14, 0), [B((-1.5, -14, -1.5), (3, 14, 3), '#e8c33b', 'bone'), B((-3, -14, -7), (6, 2, 9), '#e8c33b', 'bone'), B((-1, -9, 1), (2, 2, 4), '#cfa62c', 'bone')], role='leg') for i, s in enumerate((-1, 1))]],
  tip="Turn on your Boot Weights so his crow can't lift you. Hit him while he crows.",
  music='miniboss', encore=[atk('custom', hook='crow', windup=34, cooldown=200, range=30, tell='DOODLE-DOO', color='#e8c33b'), atk('rain', windup=30, cooldown=160, range=20, count=8, radius=9, look='hay_block', tell='HAY!', color='#e8c33b')],
  phases=[phase(1.0, [atk('custom', hook='crow', windup=30, cooldown=160, range=16, tell='COCK-A-', color='#e8c33b'), atk('slam', windup=22, cooldown=60, range=5, radius=4, tell='STOMP'), atk('melee', windup=14, cooldown=35, range=4, tell='PECK')]),
          phase(.5, [atk('custom', hook='crow', windup=26, cooldown=130, range=16, tell='COCK-A-', color='#e8c33b'), atk('leap', windup=24, cooldown=80, range=12, radius=4, tell='FLAP'), atk('charge', windup=22, cooldown=80, range=12, length=12, tell='RUN!')])],
  start='The rooster wakes up.', end='He lies down and goes to sleep.', drops=[('feather', 6, 12, 1)], text='A rooster as big as the barn.')

miniboss('seamwright', 'The Big Stapler', hits=50, hurts='heavy', speed=.85, size=1.6, box=(2.8, 3.4), voice='machine', arena=20, traits=['front_armour'], body=[
  P('arch', (0, 30, 0), [B((-20, 0, -5), (40, 8, 10), IRON, 'metal'), B((-20, -30, -5), (8, 30, 10), IRON, 'metal'), B((12, -30, -5), (8, 30, 10), IRON, 'metal'), B((-18, -32, -3), (4, 3, 6), '#c3ccd6', 'metal'), B((14, -32, -3), (4, 3, 6), '#c3ccd6', 'metal'), B((-12, 8, -4), (24, 3, 8), YELLOW, 'stripes')], role='body'),
  P('head', (0, 28, -2), [B((-5, -10, -5), (10, 10, 10), IRON2, 'metal'), B((-3, -7, -5.7), (6, 4, 1), '#ff6a3c', 'eyes', glow=True)], role='head'),
  P('arm0', (-12, 24, -5), [B((-1, -2, -14), (3, 3, 14), BRASS, 'metal'), B((-1, -8, -16), (3, 8, 3), '#c3ccd6', 'metal')], role='arm'), P('arm1', (12, 24, -5), [B((-2, -2, -14), (3, 3, 14), BRASS, 'metal'), B((-2, -8, -16), (3, 8, 3), '#c3ccd6', 'metal')], role='arm')],
  tip='Hit it from behind. When it staples your feet to the floor, jump to get free.',
  music='miniboss', encore=[atk('lines', windup=30, cooldown=140, range=18, count=6, length=20, width=2, tell='CLACK CLACK', color='#c3ccd6'), atk('rain', windup=30, cooldown=170, range=20, count=8, radius=10, look='staple_scrap', tell='STAPLES!', color='#8d9aa8')],
  phases=[phase(1.0, [atk('custom', hook='staple', windup=22, cooldown=80, range=6, tell='KA-CHUNK', color=IRON), atk('lines', windup=28, cooldown=100, range=16, count=2, length=16, width=2, tell='CLACK'), atk('melee', windup=18, cooldown=45, range=5, tell='SNAP')]),
          phase(.5, [atk('summon', windup=26, cooldown=200, range=20, mob='staple_beetle', count=1, tell='REFILL'), atk('custom', hook='staple', windup=20, cooldown=60, range=6, tell='KA-CHUNK', color=IRON), atk('lines', windup=26, cooldown=80, range=16, count=4, length=18, width=2, tell='CLACK CLACK')])],
  start='The machine turns to you.', end='It stops. It is quiet down here now.', text='The machine that staples pieces of the Earth to the moon.')

miniboss('fathom', 'The Old Whale', hits=130, hurts='heavy', speed=1.0, move='float', size=3.4, box=(7.2, 5.6), voice='whale', gesture='charge', arena=21, mercy=True, body=WHALE(True),
  tip='Dodge until she hangs still, then jump up and pull out one of the 4 anchors in her back.',
  music='miniboss', encore=[atk('rain', windup=34, cooldown=180, range=36, count=14, radius=16, look='standing_water', tell='SPLASH', color=SEA), atk('slam', windup=40, cooldown=200, range=20, radius=12, rings=3, tell='BIG WAVE', color='#bfe6ee')],
  phases=[
    phase(1.0, [atk('custom', hook='breach', windup=30, cooldown=140, range=34, tell='UP SHE GOES', color='#ffffff'), atk('custom', hook='bow_wave', windup=34, cooldown=110, range=34, tell='WAVE', color=SEA), atk('slam', windup=32, cooldown=90, range=12, radius=9, rings=1, tell='TAIL', color='#bfe6ee')]),
    phase(.55, [atk('custom', hook='breach', windup=26, cooldown=120, range=34, tell='UP SHE GOES', color='#ffffff'), atk('custom', hook='bow_wave', windup=30, cooldown=100, range=34, tell='WAVE', color=SEA), atk('pull', windup=30, cooldown=140, range=20, radius=16, tell='PULLED IN', color=SEA), atk('slam', windup=30, cooldown=90, range=12, radius=9, rings=2, tell='TAIL', color='#bfe6ee')])],
  start='She is not bad. She hurts.', end='The last anchor is out. She can sleep now.', drops=[('cod', 4, 8, 1)], text='Jump up when she hangs still and pull the 4 anchors out of her back.')
boss('hale', 'The Moon Thief', hits=160, hurts='heavy', speed=.55, size=1.7, box=(2.6, 3.6), voice='person', gesture='throw', arena=25, mercy=True,
  body=person('#e2c9b0', '#e6e3dc', '#2b3040', '#1f2330', style='uniform', hair_style='bun', age='old') + [
    P('desk', (0, 0, -9), [B((-16, 11, -6), (32, 2, 12), WOOD, 'wood'), B((-15, 0, -5), (8, 11, 10), '#8c9078', 'metal'), B((7, 0, -5), (8, 11, 10), '#8c9078', 'metal'), B((-15.4, 2, -5.6), (9, 3, 1), BRASS, 'metal'), B((-15.4, 7, -5.6), (9, 3, 1), BRASS, 'metal'), B((6.6, 2, -5.6), (9, 3, 1), BRASS, 'metal'), B((6.6, 7, -5.6), (9, 3, 1), BRASS, 'metal'), B((-13, 13, -3), (7, 6, 6), PAPER, 'letters'), B((8, 13, -3), (4, 3, 4), '#efe8d6', 'plain')]),
    P('files0', (-20, 0, 2), [B((-6, 0, -6), (12, 34, 12), '#6d715c', 'metal'), B((-5, 4, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 13, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 22, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-7, 34, -5), (13, 5, 10), PAPER, 'letters')], role='sway'),
    P('files1', (20, 0, 2), [B((-6, 0, -6), (12, 42, 12), '#6d715c', 'metal'), B((-5, 4, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 13, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 22, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 31, -6.6), (10, 6, 1), '#a5a98c', 'metal'), B((-5, 42, -4), (10, 4, 8), PAPER, 'letters')], role='sway'),
    P('rod', (11, 20, -6), [B((-1, -8, -1), (2, 34, 2), BRASS, 'metal'), B((-8, 24, -1), (16, 2, 2), '#f0cf7a', 'metal'), B((-9, 17, -2), (4, 1, 4), '#f0cf7a', 'metal'), B((5, 17, -2), (4, 1, 4), '#f0cf7a', 'metal'), B((-2, 26, -2), (4, 4, 4), '#dfe3ee', glow=True)], role='arm')],
  tip='Be heavy, the floor tilts. Click the red cords behind her to stun her, then hit her.',
  music='boss_borrowed_moon', encore=[atk('custom', hook='up', windup=44, cooldown=300, range=34, tell='UP WITH YOU', color='#ffe07a'), atk('lines', windup=32, cooldown=170, range=28, count=5, length=28, width=2, tell='RED LINES', color='#b0463c')],
  phases=[
    phase(1.0, [atk('custom', hook='tilt', windup=34, cooldown=200, range=30, tell='THE FLOOR TILTS', color=BRASS), atk('shoot', windup=22, cooldown=50, range=28, look='brass', count=3, spread=36, speed=.9, tell='CATCH', color=BRASS), atk('lines', windup=30, cooldown=90, range=24, count=3, length=24, width=2, tell='RED LINES', color='#b0463c')], traits=['front_armour'], say='You want my Earth? I collected it piece by piece.'),
    phase(.65, [atk('custom', hook='tilt', windup=34, cooldown=160, range=30, tell='THE FLOOR TILTS', color=BRASS), atk('rain', windup=30, cooldown=90, range=28, count=7, radius=10, look='filing_drawer', tell='DRAWERS!', color='#b0463c'), atk('shoot', windup=20, cooldown=60, range=28, look='brass', count=5, spread=50, speed=1.0, tell='CATCH', color=BRASS), atk('custom', hook='up', windup=34, cooldown=220, range=30, tell='UP WITH YOU', color='#efe8d6')], traits=['guards'], say='Do not touch my red cords!'),
    phase(.25, [atk('custom', hook='roll', windup=40, cooldown=170, range=32, tell='THE FLOOR ROLLS', color='#ffe07a'), atk('custom', hook='up', windup=40, cooldown=260, range=32, tell='UP WITH YOU', color='#ffe07a'), atk('rain', windup=28, cooldown=60, range=28, count=12, radius=14, look='filing_drawer', tell='ALL THE DRAWERS!', color='#efe8d6')], say='It is mine. All of it!')],
  start='A little Earth! Give it to me!', end='Fine. Take it back. All of it.', text='She pulls pieces of the Earth up to the moon.')

from borrowed_moon_builds import *  # noqa: E402,F401,F403
from borrowed_moon_people import *  # noqa: E402,F401,F403
