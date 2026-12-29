"""The Battlefield: land, blocks, creatures. The buildings, the rooms of the dungeons and the people live in the files next to this one. Names, texts and recipes of all things come from the plan."""
from wk import *
from rooms import around

WHITE, BRICK, POWDER, SOOT, CAST, ORANGE = '#e9e4d4', '#a33b2e', '#8fb1c9', '#2b2a2d', '#9a9c94', '#e8762c'
WOOL, STRAW, BRASS, WOOD, CHALK, IRON, PLANK = '#cfc6ae', '#d9b95a', '#d0a045', '#6e4f33', '#f3f0e6', '#5c6064', '#a47c4f'
COAT = [WOOL, POWDER, BRICK, '#4a4346', '#7b7f80', ORANGE]

# --- the land: the machine in the middle, the six camps and the town around it. Further out each dungeon stands in its own kind of land -----------
MEADOW = dict(grass='#8f9f56', water='#6f97a8')
NIGHT = [sp('linewalker', 2, 1, night=True), sp('deserter', 3, (1, 2), night=True)]
CROPS = [sc('farmersdelight:wild_potatoes', .2, 4), sc('farmersdelight:wild_cabbages', .2, 4), sc('farmersdelight:wild_beetroots', .2, 4)]  # what grows wild here, the same three as in FOOD of design/coins.py
world('seventh_expedition', 'The Battlefield', act=2, subtitle='Six armies fight over a huge machine. It shoots at everybody', arrival='camp', tint=ORANGE,
      gen=gen('hills', base=72, amp=8, rough=.4, scale=130, fluid='water', level=58, stone='yard_rock', deep='yard_deep', drama=.3),
      sky=sky(day=True, fog='#c3c4bd', sky='#7ea6c4', light=.15, clouds=True, fog_near=300, fog_far=1000),
      zones=[
          zone('machine_field', 'The Machine Field', ring(0, 235), 'trodden_mud', 'dirt', amp=1, base=72, **MEADOW,
               scatter=[sc('stake_row', .2), sc('dud_cannon', .07), sc('crater', .16), sc('pipe_stump', .08), sc('sandbag_wall', .16), sc('short_grass', .5, 8, on='grass_block'), sc('dead_bush', .3, 3), *CROPS], spawns=[sp('swatch_sheep', 8, (3, 5)), sp('pressure_moth', 4, (3, 6)), sp('tryhound', 3, (1, 2))]),   # the sheep of the first quest graze between the camps and the town
          zone('no_mans_land', "No Man's Land", around('no_mans_land'), 'trodden_mud', 'coarse_dirt', amp=4, base=70, grass='#7a7a52', water='#6a6a50',
               scatter=[sc('crater', .7, 2), sc('sulfur_crater', .3), sc('trench_piece', .28), sc('stake_row', .4), sc('sandbag_wall', .35), sc('dead_tree', .4), sc('dud_cannon', .14), sc('dead_wheel', .1), sc('dead_bush', .6, 5)],
               spawns=[sp('soldier_3', 6, (1, 3)), sp('pikehedge', 5, (1, 2)), sp('deserter', 5, (1, 2)), *NIGHT]),
          zone('farm_land', 'The Wheat Fields', around('army_farm'), 'grass_block', 'dirt', amp=3, base=70, grass='#a9b56a', water='#6f97a8',
               scatter=[sc('hay_rick', .3), sc('dry_wall', .35), sc('shed', .1), sc('beanpoles', .2), sc('washing_line', .1), sc('row_birch', .4, 2), sc('short_grass', .9, 14), sc('oxeye_daisy', .6, 8), sc('wild_wheat', .6, 9), *CROPS],
               spawns=[sp('scarecut', 6, (1, 2)), sp('backchat', 8, (1, 3)), sp('swatch_sheep', 4, (2, 4)), *NIGHT]),
          zone('wet_land', 'The Wet Land', around('flooded_trench'), 'grass_block', 'dirt', amp=3, base=66, grass='#6f8a52', water='#57705a',
               scatter=[sc('crater', .3), sc('trench_piece', .25), sc('fern', .8, 10), sc('dead_tree', .25), sc('sandbag_wall', .2), sc('short_grass', .9, 12), sc('pipe_stump', .1), *CROPS],
               spawns=[sp('rivetjack', 9, (1, 2)), sp('backchat', 4, (1, 2)), sp('deserter', 3, 1), *NIGHT]),
          zone('parade', 'The Red Fields', around('training_fort'), 'grass_block', 'dirt', amp=5, base=74, grass='#7f9a3e',
               scatter=[sc('clipped_poplar', .7, 3), sc('stake_row', .2), sc('target_stand', .25), sc('straw_dummy', .3, 2), sc('dud_cannon', .1), sc('red_flag', .12), sc('parade_gravel', .3, 12, on='grass_block'), sc('square_bush', .4, 2), sc('short_grass', .7, 12), sc('red_tulip', .4, 6)],
               spawns=[sp('soldier_3', 7, (1, 3)), sp('straw_recruit', 5, (1, 3)), sp('empty_coat', 4, (1, 2)), sp('tryhound', 3, (1, 2)), *NIGHT]),
          zone('scrap_land', 'The Scrap Land', around('crane_yard'), 'slag', 'slag', stone='yard_deep', amp=11, base=74, grass='#6d6a55', water='#5a5750',
               scatter=[sc('spoil_heap', .45), sc('clinker', .45, 4), sc('dead_bush', .4, 5), sc('rail_scrap', .25), sc('dead_wheel', .16), sc('lone_stack', .1), sc('scrap_tree', .3), sc('pipe_stump', .12)],
               spawns=[sp('soldier_4', 6, (1, 2)), sp('soldier_5', 6, (2, 3)), sp('rivetjack', 6, (1, 2)), *NIGHT]),
          zone('rope_hills', 'The Rope Hills', around('rope_fort'), 'grass_block', 'dirt', amp=22, base=84, grass='#c98f3e', water='#7aa0b4',
               scatter=[sc('wind_pine', .7, 3), sc('rope_cairn', .2), sc('orange_tuft', .8, 12), sc('boulder_heap', .35), sc('needle', .18), sc('lost_sail', .1), sc('fern', .4, 8)],
               spawns=[sp('soldier_6', 7, (1, 3)), sp('linewalker', 5, 1), sp('pressure_moth', 4, (2, 4)), *NIGHT]),
          zone('white_hills', 'The Sheep Hills', None, 'grass_block', 'dirt', amp=8, base=74, **MEADOW,
               scatter=[sc('short_grass', 1, 16), sc('tidy_oak', .35, 2), sc('dry_wall', .2), sc('hay_rick', .1), sc('crater', .15), sc('trench_piece', .08), sc('stake_row', .12), sc('poppy', .5, 7), sc('oxeye_daisy', .4, 5), sc('boulder_heap', .14), sc('dud_cannon', .06), sc('square_bush', .2), *CROPS],
               spawns=[sp('swatch_sheep', 7, (2, 5)), sp('soldier_1', 3, (1, 2)), sp('soldier_2', 3, (1, 2)), sp('tryhound', 4, (1, 2)), sp('pikehedge', 3, 1), sp('deserter', 2, 1), *NIGHT]),
      ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('field_stone', 'Field Stone', 'stone', ['#8d897c', '#6f6b60', '#a9a593'], shape='set')
block('blue_copper', 'Blue Copper Sheet', 'plate', [POWDER, '#5f86a3', '#c6dbe8'], shape='set')
block('fort_brick', 'Fort Brick', 'bricks', [BRICK, '#7c2a20', '#c65a47'], shape='set')
block('black_plate', 'Black Iron Plate', 'plate', ['#3a383d', '#232125', '#57545a'], shape='set')
block('cast_stone', 'Pale Cast Stone', 'smooth', ['#b0b2a9', CAST, '#c8cac1'], shape='set')
block('orange_canvas', 'Orange Canvas', 'quilt', [ORANGE, '#b9541a', '#ffa05a'], shape='set')
block('line_pipe', 'Iron Pipe', 'metal', ['#74787a', '#4b4d50', '#9a9ea0'], shape='pillar', hard=4)
block('wall_plate', 'Riveted Wall Plate', 'plate', ['#6d7072', '#55585a', '#8c9092'], hard=6)
block('chalk_bed', 'Chalk Bed', 'chalk', ['#f1ede0', '#d8d2c0'])
block('yard_rock', 'Yard Rock', 'stone', ['#a39f92', '#8b877b', '#b8b4a6'])
block('yard_deep', 'Deep Yard Rock', 'stone', ['#5f5c58', '#4b4946', '#74716c'], hard=3)
block('slag', 'Slag', 'gravel', ['#4a4548', '#35312f', '#6a5a52'])
block('clinker', 'Warm Clinker', 'rust', ['#5a3a30', '#c0562a', '#2f2826'], light=6, glow=True)
block('parade_gravel', 'Parade Gravel', 'gravel', ['#b8705a', '#9a5747', '#cf917c'])
block('white_door_board', 'White Board', 'planks', ['#f1ede2', '#d8d1be'], shape='set')
block('scale_ore', 'Gun Ore', 'ore', ['#a39f92', '#4f86b8', '#e8762c'], ore=('line_scale', 10, 90, 9), hard=3)
block('iron_ore_sample', 'Iron Ore', 'ore', ['#a39f92', '#d8a27c', '#8b877b'], ore=('raw_iron', -20, 80, 10), hard=3)
block('line_lamp', 'Machine Lamp', 'lamp', ['#ffd9a0', IRON, ORANGE], light=15, glow=True)
block('practice_post', 'Training Dummy', 'planks', [WOOD], shape='prop', use='practice', sound='wood', tool='axe', model=[
    B((6, 0, 6), (4, 16, 4), WOOD, 'wood'), B((0, 10, 7), (16, 2, 2), PLANK, 'wood'), B((4, 3, 4), (8, 6, 8), STRAW, 'fur'), B((5, 12, 5), (6, 4, 6), '#8d9396', 'metal')])
block('handwheel', 'Handwheel', 'metal', ['#74787a'], shape='prop', model=[
    B((7, 0, 7), (2, 9, 2), '#4b4d50', 'metal'), B((1, 8, 1), (14, 2, 2), IRON, 'metal'), B((1, 8, 13), (14, 2, 2), IRON, 'metal'), B((1, 8, 3), (2, 2, 10), IRON, 'metal'), B((13, 8, 3), (2, 2, 10), IRON, 'metal'), B((3, 8, 7), (10, 2, 2), '#74787a', 'metal')])
block('hat_pile', 'Pile of Hats', 'cloth', [SOOT], shape='prop', sound='wool', tool=None, model=[
    B((1, 0, 1), (14, 2, 14), SOOT, 'cloth'), B((4, 2, 4), (8, 3, 8), SOOT, 'cloth'), B((3, 5, 2), (9, 4, 9), BRICK, 'cloth'), B((5, 9, 4), (7, 4, 7), '#f1ece0', 'fur'), B((6, 13, 5), (6, 2, 7), '#7b7f80', 'cloth')])
block('worn_cup', 'Tin Cup', 'metal', ['#b8bcbd'], shape='prop', hard=.3, model=[B((5, 0, 5), (6, 6, 6), '#b8bcbd', 'metal'), B((6, 5, 6), (4, 1, 4), '#5a3b22', 'plain'), B((11, 2, 7), (2, 3, 2), '#8d9396', 'metal')])
block('orange_tuft', 'Orange Grass', 'plant', ['#d98a3a', '#b9641f'], shape='plant', drops=None)
block('slate_tiles', 'Slate Roof', 'roof_tiles', ['#4e5560', '#3b414b', '#687180'], shape='set')
block('soot_brick', 'Soot Brick', 'bricks', ['#4a3a38', '#2f2626', '#6a4a42'], shape='set')
block('corrugated', 'Corrugated Iron', 'stripes', ['#8a8f92', '#6c7174', '#a8adb0'], shape='set', sound='metal', tool='pickaxe')
block('sandbags', 'Sandbags', 'quilt', ['#b9a67c', '#96855f', '#d2c199'], shape='set', sound='sand', tool='shovel')
block('lecture_glass', 'Pale Blue Glass', 'glass', ['#a9d0e6', POWDER, '#dff1fa'])
block('brass_boss', 'Brass Plate', 'plate', [BRASS, '#9a722c', '#f0cf7a'], hard=3)
block('trodden_mud', 'Trodden Mud', 'dirt', ['#7d6a4c', '#6b5a40', '#8f7b5a'], hard=.6)
block('wild_wheat', 'Wild Camp Wheat', 'crop', ['#d8c06a', '#a99a4a'], shape='plant', hard=0, drops='waitwheat')
for i, c in enumerate(COAT, 1): block(f'flag_{i}', f'Army Flag {i}', 'cloth', [c, WHITE if i not in (1, 2) else SOOT], sound='wool')
fixed = dict(shape='prop', hard=-1, drops=None)
block('brake', 'Crane Brake', 'metal', [ORANGE], use='brake', light=6, model=[B((2, 0, 4), (12, 5, 8), '#4b4d50', 'metal'), B((7, 4, 7), (2, 12, 2), '#9a9ea0', 'metal'), B((6, 13, 6), (4, 3, 4), ORANGE, 'plain', glow=True)], **fixed)
def wheel_(c, glow): return [B((7, 0, 7), (2, 9, 2), '#4b4d50', 'metal'), *[B(p, s, c, 'metal', glow=glow) for p, s in (((1, 8, 1), (14, 2, 2)), ((1, 8, 13), (14, 2, 2)), ((1, 8, 3), (2, 2, 10)), ((13, 8, 3), (2, 2, 10)), ((3, 8, 7), (10, 2, 2)))]]
block('pipe_wheel', 'Pipe Wheel', 'metal', ['#74787a'], use='wheel', model=wheel_(IRON, False), **fixed)
block('pipe_wheel_hot', 'Glowing Pipe Wheel', 'metal', ['#ff7a2a'], use='wheel', light=14, model=wheel_('#ff8a2a', True), **fixed)
block('broken_heap', 'Broken Weapons', 'metal', [IRON, WOOD], sound='metal', light=5, model=[B((1, 0, 2), (14, 4, 12), '#4b4d50', 'metal'), B((3, 4, 4), (10, 2, 8), WOOD, 'wood'), B((2, 5, 3), (2, 2, 12), '#9aa0aa', 'metal', turn=('x', 22.5)), B((8, 4, 2), (2, 10, 2), '#b8bcc0', 'metal', turn=('z', 22.5)), B((11, 4, 9), (2, 8, 2), '#8a8d90', 'metal', turn=('x', 22.5)), B((5, 6, 8), (8, 1.5, 2), ORANGE, 'metal')], **fixed)
block('armor_heap', 'Scrap Heap', 'metal', [IRON, BRICK], sound='metal', light=5, model=[B((0, 0, 0), (16, 3, 16), '#4b4d50', 'metal'), B((2, 3, 2), (7, 6, 6), '#9aa0aa', 'metal'), B((3, 4, 1.6), (5, 2, 1), SOOT), B((9, 3, 8), (6, 5, 6), '#8a8d90', 'metal', turn=('y', 22.5)), B((4, 3, 10), (4, 4, 4), BRICK, 'metal'), B((10, 3, 2), (4, 2, 4), BRASS, 'metal')], **fixed)

# --- things of the plan that do something. Names and texts come from the plan ---------------------------------------------
item('muster_horn', 'War Dog Horn', 'horn', [BRASS, ORANGE], kind='tool', use='horn', stack=1)
item('shield_banner', 'Shield Banner', 'cloth', [BRICK, WOOD], kind='tool', use='shield_banner', stack=1)
item('powder_keg', 'Powder Keg', 'bottle', [WOOD, SOOT], kind='key', use='keg', stack=1)
accessory('spare_hat', 'Spare Hat', 'cup', [SOOT, BRASS], 'spare_hat', 'Once a day it saves you from dying, then it falls off.')

import seventh_expedition_gear  # noqa: E402,F401
import seventh_expedition_extra  # noqa: E402,F401

recipe('field_stone', 4, 'yard_rock*4')
recipe('blue_copper', 4, 'copper_ingot', 'yard_rock*3')
recipe('fort_brick', 4, 'brick*4', 'parade_gravel')
recipe('black_plate', 4, 'iron_ingot', 'slag*3')
recipe('cast_stone', 4, 'yard_rock*2', 'chalk_bed*2')
recipe('orange_canvas', 4, 'swatch_wool*2')
recipe('white_door_board', 4, 'oak_planks*4', 'chalk_bed')
recipe('line_pipe', 4, 'iron_ingot*2', 'line_rivet')
recipe('line_lamp', 2, 'line_scale', 'glowstone_dust', 'iron_nugget*4')
recipe('slate_tiles', 4, 'cobbled_deepslate*2', 'clay_ball*2')
recipe('soot_brick', 4, 'fort_brick*3', 'coal')
recipe('corrugated', 4, 'iron_ingot*2', 'line_scale')
recipe('sandbags', 4, 'sand*3', 'string')
recipe('lecture_glass', 4, 'glass*4', 'blue_copper')
recipe('brass_boss', 2, 'copper_ingot*2', 'gold_nugget*2')
recipe('handwheel', 1, 'iron_ingot*3', 'line_rivet')

# --- creatures --------------------------------------------------------------------------------------------------------
def hat(n, y=32, parent='head'):
    K = '#232125'
    return [P('hat', (0, y, 0), {
        1: [B((-8, 0, -8), (16, 1, 16), K, 'cloth'), B((-4, 1, -4), (8, 5, 8), K, 'cloth'), B((-5, 1, -5), (10, 1, 10), '#6a6456', 'cloth')],
        2: [B((-5, -2, -4), (10, 9, 9), '#f4efe4', 'fur'), B((-4, 7, -3), (8, 5, 7), '#f4efe4', 'fur'), B((-7, -8, -2), (3, 7, 5), '#e6dfd0', 'fur'), B((4, -8, -2), (3, 7, 5), '#e6dfd0', 'fur'), B((-2, -6, 5), (4, 3, 1), '#2b3f63', 'cloth')],
        3: [B((-5, -1, -5), (10, 2, 10), K, 'cloth'), B((-4, 1, -4), (8, 10, 8), BRICK, 'cloth'), B((-3, 2, -5), (6, 7, 1), BRASS, 'metal'), B((-1, 11, -1), (2, 2, 2), WHITE, 'fur')],
        4: [B((-6, 0, -6), (12, 1, 12), K, 'cloth'), B((-4, 1, -4), (8, 12, 8), K, 'cloth'), B((-5, 2, -5), (10, 2, 10), '#7a4a26', 'cloth')],
        5: [B((-5, -1, -4), (10, 3, 10), '#8a8e8f', 'cloth'), B((-4, -1, -8), (8, 1, 4), '#5f6364', 'cloth')],
        6: [B((-5, -9, -3), (10, 10, 8), ORANGE, 'cloth'), B((-6, -11, -5), (12, 3, 10), '#ffa05a', 'fur')],
        7: [B((-6, 0, -6), (12, 1, 12), '#d9483b', 'cloth'), B((-4, 1, -4), (4, 6, 8), BRICK, 'cloth'), B((0, 1, -4), (4, 6, 8), POWDER, 'cloth'), B((-1, 7, -1), (2, 3, 2), ORANGE, 'fur')]}[n], parent=parent)]

def held(*boxes, arm='arm_r', at=(-6, 13, -1)): return [P('held', at, list(boxes), parent=arm)]

ARMS = {
    1: held(B((-1, -10, -1), (2, 30, 2), PLANK, 'wood'), B((-3, 20, -1), (6, 2, 2), '#f1ede2', 'wood')) + [P('bell', (6, 12, -1), [B((-2, -5, -2), (4, 5, 4), BRASS, 'metal')], parent='arm_l')],
    2: held(B((0, 0, -16), (1, 1, 18), BRASS, 'metal'), B((-1, -1, -19), (3, 3, 3), '#bfe3ff', 'glass', glow=True)) + [P('book', (6, 12, -2), [B((-2, -2, -3), (5, 7, 2), '#2b3f63', 'letters')], parent='arm_l')],
    3: held(B((-1, 0, -20), (2, 2, 26), WOOD, 'wood'), B((0, 1, -28), (1, 1, 10), '#dfe4e8', 'metal'), B((-1, -2, 4), (2, 4, 6), WOOD, 'wood')),
    4: held(B((-1, -4, -1), (2, 20, 2), WOOD, 'wood'), B((-4, 15, -3), (8, 6, 6), '#3a383d', 'metal')),
    5: held(B((-1, -2, -1), (2, 18, 2), '#a9adae', 'metal'), B((-3, 15, -1), (6, 3, 2), '#a9adae', 'metal'), B((-3, 18, -1), (2, 4, 2), '#a9adae', 'metal'), B((1, 18, -1), (2, 4, 2), '#a9adae', 'metal')),
    6: held(B((-1, -8, -1), (2, 26, 2), WOOD, 'wood'), B((-1, 18, -5), (2, 2, 5), IRON, 'metal'), B((-1, 14, -5), (2, 4, 1), IRON, 'metal')) + [P('coil', (0, 18, 0), [B((-6, -7, -3), (12, 3, 6), '#cbb27a', 'cloth'), B((-2, -6, 2), (7, 9, 2), '#cbb27a', 'cloth')], parent='body')]}
SKIN = ['#e3b99a', '#f0cdb4', '#c98e6b', '#9a6a4c', '#d9a07c', '#7a5038']


def uniform(n, skin=None, hair='#5a4632', hair_style='short', extra=(), age='adult', arms=True, style=None):
    top, legs = COAT[n - 1], ['#8d8570', '#f1ece0', '#f1ece0', '#2b2a2d', '#63676a', '#5a4a3a'][n - 1]
    return person(skin or SKIN[n - 1], hair, top, legs, style=style or ['robe', 'coat', 'uniform', 'apron', 'coat', 'coat'][n - 1], hair_style=hair_style, age=age, extra=[*hat(n), *(ARMS[n] if arms else []), *extra])


# The guards of the camps (1, 2, 4) are weaker: one meets them before the first armor.
NUGGET = ('iron_nugget', 1, 3, .6)
TROOPS = [('Black Hat Guard', [atk('push', 18, 70, 4, .6, 'MIND OUT', radius=4), atk('melee', 16, 45, 3.5, .8, 'SHOO', arc=120)], 'A guard of the first army. He shoves you away.'),
          ('White Wig Guard', [atk('beam', 26, 90, 14, .9, 'LOOK HERE', color=POWDER, length=14, sweep=40, ticks=24), atk('melee', 15, 40, 3, .7, 'TUT')], 'Guard of the second army. Burns a line into the grass with a lens.'),
          ('Redcoat', [atk('shoot', 28, 75, 18, 1.1, 'FIRE!', pose='aim', look='iron_nugget', speed=2.2), atk('charge', 20, 80, 9, 1, 'CHARGE!', length=9)], 'Soldier of the third army. Shoots once, then runs at you.'),
          ('Hammer Guard', [atk('slam', 26, 80, 4, 1.3, 'HUP', radius=4), atk('melee', 18, 45, 3, 1, 'CLANG')], 'Guard of the fourth army. Slow, but hits hard.'),
          ('Spanner Guard', [atk('melee', 14, 35, 3, .7, 'AND ONE'), atk('shoot', 20, 90, 12, .6, 'CATCH', look='line_rivet', count=2, arc=True)], 'A soldier of the fifth army. He is never alone.'),
          ('Rope Guard', [atk('pull', 22, 90, 10, .5, 'HOOK', radius=9), atk('zone', 26, 120, 13, .7, 'FLARE', color=ORANGE, radius=3, ticks=60, look='flame')], 'Soldier of the sixth army. The hook pulls you in, the flare burns the ground.')]
for i, (n, a, t) in enumerate(TROOPS, 1):
    mob(f'soldier_{i}', n, uniform(i), hits=[4, 4, 5, 5, 4, 4][i - 1], hurts=['light', 'light', 'normal', 'light', 'normal', 'normal'][i - 1], speed=[.8, .95, 1, .85, 1.05, 1.15][i - 1], box=(.7, 1.95), traits=['pack'] if i == 5 else [], attacks=a,
        drops=[NUGGET, *([('string', 0, 2, .5)] if i == 6 else [('arrow', 0, 3, .5)] if i == 3 else [])], voice='person', gesture=['shell', 'spit', 'throw', 'charge', 'throw', 'grab'][i - 1], text=t)

mob('deserter', 'Deserter', person('#d9a07c', '#8a6a3a', BRICK, '#63676a', style='rags', hair_style='beard', extra=[*hat(4), P('scarf', (0, 24, 0), [B((-5, -2, -3), (10, 3, 6), ORANGE, 'cloth'), B((1, -10, -3), (3, 9, 1), ORANGE, 'cloth')], parent='body'), *ARMS[5]]),
    hits=5, box=(.7, 1.95), attacks=[atk('melee', 15, 40, 3, .8, 'SORRY'), atk('shoot', 26, 90, 14, .9, 'DUCK', look='iron_nugget', speed=2), atk('push', 18, 100, 3, .5, 'BACK', radius=3)], drops=[NUGGET, ('bread', 0, 1, .4)], voice='person', gesture='throw', text='He ran away from two armies. He fights for himself now.')
mob('straw_recruit', 'Straw Dummy', [P('body', (0, 0, 0), [B((-1, 0, -1), (2, 22, 2), WOOD, 'wood'), B((-4, 10, -3), (8, 9, 6), STRAW, 'fur')], role='body'), P('arm_r', (0, 17, 0), [B((-11, -1, -1), (22, 2, 2), PLANK, 'wood')], role='sway'), P('head', (0, 22, 0), [B((-3, 0, -3), (6, 6, 6), '#c9b184', 'face:calm')], role='head')],
    hits=1, hurts='light', move='hop', attacks=[atk('melee', 20, 50, 2.5, .8, 'THREE')], drops=[('waitwheat', 0, 1, .3)], voice='wood', text='A dummy that hops. One good hit is enough.')
mob('empty_coat', 'Empty Coat', person(BRICK, BRICK, BRICK, '#f1ece0', style='uniform', hair_style='bald', extra=[P('hole', (0, 24, 0), [B((-5, 0, -5), (10, 8, 10), '#7c2a20', 'cloth'), B((-4, 1, -6), (8, 6, 1), SOOT)], parent='head'), *hat(3), *ARMS[3]]), hits=2, hurts='light', attacks=[atk('charge', 20, 60, 8, .8, 'THREE', length=8)], drops=[('red_wool', 0, 1, .4)], voice='metal', text='A red coat with nobody in it.')

def hound(c, c2, big=False):
    return quad(c, c2, length=15, height=11, leg=9, head='dog', pattern='fur') + [
        P('ear', (0, 19, -11), [B((-1 if big else 0, 0, 0), (15, 17, 2), '#55626c', 'stone'), B((2, 4, -1), (9, 1, 1), CHALK), B((2, 7, -1), (6, 1, 1), CHALK), B((2, 10, -1), (8, 1, 1), CHALK)], parent='head', rot=(0, 0, -14), role='ear')]


mob('tryhound', 'Tryhound', hound('#d8d2c0', '#8b867a'), hits=3, hurts='light', speed=1.25, traits=['pack'], attacks=[atk('leap', 16, 55, 6, .9, 'HUP', radius=2), atk('melee', 14, 35, 2.5, .7, 'SNAP')], drops=[('slate_ear', 1, 1, .8), ('bone', 0, 2, .5)], voice='beast', text='A war dog with one big ear.')
mob('scarecut', 'Angry Scarecrow', [P('leg_r', (0, 14, 0), [B((-1, -14, -1), (3, 14, 3), WOOD, 'wood')], role='bob'), P('body', (0, 14, 0), [B((-6, 0, -3), (12, 14, 7), '#8a6f4a', 'cloth'), B((-7, -2, -4), (14, 3, 9), STRAW, 'fur'), B((-2, 4, -4), (5, 5, 1), POWDER, 'cloth')], role='body'),
    P('arm_r', (-6, 26, 0), [B((-14, -2, -1), (14, 3, 3), '#8a6f4a', 'cloth'), B((-18, -3, -2), (5, 5, 5), STRAW, 'fur')], parent='body', role='arm'), P('arm_l', (6, 26, 0), [B((0, -2, -1), (14, 3, 3), '#8a6f4a', 'cloth'), B((13, -3, -2), (5, 5, 5), STRAW, 'fur')], parent='body', role='arm'),
    P('head', (0, 28, 0), [B((-5, 0, -5), (10, 10, 10), '#d8c39a', 'face:angry')], role='head'), P('brim', (0, 37, 0), [B((-8, 0, -8), (16, 1, 16), '#7a5f3a', 'cloth'), B((-4, 1, -4), (8, 6, 8), '#7a5f3a', 'cloth')], parent='head', rot=(0, 0, 9)),
    P('w_blade', (-16, 25, 0), [B((-1, -2, -20), (2, 2, 22), '#c3c8cc', 'metal')], parent='arm_r')], hits=5, move='hop', box=(.9, 2.3),
    attacks=[atk('melee', 17, 45, 3.2, 1, 'SNICK', arc=120), atk('shoot', 24, 80, 14, .9, 'STRAW!', look='stick', speed=1.6), atk('slam', 25, 110, 4, 1.2, 'THUD', radius=4)], drops=[('waitwheat', 1, 3, 1), ('string', 0, 2, .5)], voice='wood', gesture='throw', text='It guards the wheat with a pair of scissors.')
mob('pikehedge', 'Rolling Hedge', [P('body', (0, 10, 0), [B((-9, -9, -9), (18, 18, 18), '#4f7a4a', 'fur'), B((-10, -5, -5), (20, 10, 10), '#5f8d52', 'fur'), B((-5, -10, -5), (10, 20, 10), '#5f8d52', 'fur'), B((-5, -5, -10), (10, 10, 20), '#5f8d52', 'fur')], role='spin'),
    P('eyes', (0, 13, -11), [B((-4, 0, 0), (3, 4, 1), WHITE), B((1, 0, 0), (3, 4, 1), WHITE), B((-3, 1, -1), (1, 2, 1), SOOT), B((2, 1, -1), (1, 2, 1), SOOT)]),
    *[P('t_' + n, (0, 10, 0), [B((a, b, -19), (1, 1, 9), '#c9b184', 'bone') for a in (-5, 0, 5) for b in (-5, 0, 5)], rot=(0, r, 0), role='extra:' + n) for n, r in (('front', 0), ('back', 180), ('left', 90), ('right', -90))]],
    hits=5, move='roll', box=(1.2, 1.2), attacks=[atk('charge', 22, 80, 12, 1.1, 'RUSTLE', length=12), atk('slam', 20, 90, 3, .8, 'PRICKLE', radius=3)], drops=[('stick', 1, 3, .8), ('sweet_berries', 0, 2, .5)], voice='leaves', gesture='charge', text='It grows thorns on the side you hit last. Hit another side.')
mob('backchat', 'Backchat', [P('body', (0, 5, 0), [B((-8, -1, -6), (16, 9, 15), '#6a8f5a', 'spots'), B((-8, 7, -7), (5, 5, 5), '#7fa56a'), B((3, 7, -7), (5, 5, 5), '#7fa56a'), B((-7, 9, -8), (3, 2, 1), SOOT), B((4, 9, -8), (3, 2, 1), SOOT), B((-7, 3, -8), (14, 1, 2), '#3f5a36')], role='body'),
    P('throat', (0, 4, -6), [B((-5, -3, -5), (10, 6, 5), '#e6dcae', 'skin')], parent='body', role='bob'), P('full', (0, 4, -6), [B((-10, -4, -14), (20, 13, 13), '#f0d27a', 'skin'), B((-7, -2, -15), (14, 9, 1), '#f7e3a6', 'skin')], parent='body', role='extra:full'),
    *[P(f'leg{n}', (x, 5, z), [B((-2, -5, -5), (4, 5, 8), '#5a7a4c')], role='leg') for n, (x, z) in enumerate([(-8, -3), (8, -3), (-9, 7), (9, 7)])]], hits=5, move='hop', box=(1.1, 1), attacks=[atk('leap', 18, 70, 7, .8, 'BRRP', radius=2.5), atk('cone', 24, 90, 6, .8, 'BLAH', angle=70)], drops=[('drumskin', 1, 2, 1), ('slime_ball', 0, 2, .5)], voice='beast', gesture='spit', text='Swallows the first hit. Wait for the croak, then hit it.')
mob('rivetjack', 'Rivetjack', bug('#5c6064', ORANGE, legs=6, shell=True) + [P(f'tong{s}', (s * 8, 8, -8), [B((-2, -2, -14), (4, 4, 14), IRON, 'metal'), B((-4, -3, -20), (3, 6, 8), ORANGE, 'metal'), B((2, -3, -20), (3, 6, 8), ORANGE, 'metal')], rot=(0, -s * 14, 0), role='arm') for s in (-1, 1)],
    hits=5, speed=.95, box=(1.2, .9), traits=['front_armour'], attacks=[atk('grab', 20, 90, 4, .6, 'CLACK', ticks=30, effect='weakness:4:0'), atk('melee', 16, 45, 3, .9, 'SNIP', arc=60)], drops=[('line_rivet', 1, 3, 1)], voice='metal', gesture='grab', text='An iron crab. Its front is hard, so hit it from behind.')
mob('linewalker', 'Rope Walker', [P('body', (0, 40, 0), [B((-3, 0, -2), (6, 16, 5), '#3f4a52', 'skin')], role='body'), P('head', (0, 40, -1), [B((-3, -9, -4), (6, 9, 6), '#cfd6d8', 'skin'), B((-2, -6, -5), (1, 3, 1), SOOT), B((1, -6, -5), (1, 3, 1), SOOT)], role='head'),
    *[P(f'leg_{s}', (s * 3, 55, 0), [B((-1, 0, -1), (2, 14, 2), '#3f4a52'), B((s * 6 - 1, 12, -1), (2, 4, 2), '#3f4a52'), B((min(0, s * 6), 12, -1), (6, 2, 2), '#3f4a52'), B((s * 6 - 1, -55, -1), (2, 68, 2), '#4d5a63')], role='leg') for s in (-1, 1)],
    *[P(f'arm_{s}', (s * 4, 42, 0), [B((-1, -32, -1), (2, 34, 2), '#4d5a63'), B((-2, -38, -2), (4, 7, 4), '#cfd6d8', 'skin')], role='arm') for s in (-1, 1)]], hits=5, hurts='heavy', speed=.8, box=(.9, 3.6), traits=['invisible_far', 'climbs'], attacks=[atk('blink', 26, 140, 20, .5, '...', behind=True), atk('grab', 24, 90, 4, .9, 'UP YOU COME', ticks=40), atk('melee', 20, 50, 4.5, 1, 'SWISH', arc=140)],
    drops=[('string', 1, 3, .9)], voice='whisper', gesture='grab', text='It has very long arms and climbs on ropes.')
mob('swatch_sheep', 'Swatch Sheep', quad('#efe8d8', '#4a4038', length=14, height=11, leg=7, head='goat', pattern='fur') + [P('swatch', (0, 14, 0), [B((-7, -4, -8), (7, 10, 6), POWDER, 'stripes'), B((0, -4, -8), (7, 10, 6), ORANGE, 'spots'), B((-7, -4, -2), (7, 10, 6), '#e8b23c', 'spots'), B((0, -4, -2), (7, 10, 6), BRICK, 'stripes'), B((-7, -4, 4), (14, 10, 5), '#8fae7a', 'letters')], parent='body')],
    hits=2, mood='shy', drops=[('swatch_wool', 1, 3, 1), ('patchwork_chop', 2, 3, 1)], voice='beast', text='A sheep with stripes and dots. Drops Patchwork Chop and Patterned Wool.')
mob('pressure_moth', 'Steam Moth', [P('body', (0, 6, 0), [B((-1, -1, -4), (3, 3, 9), '#8a7a6a', 'fur')], role='body'), *[P(f'wing{s}', (s, 7, 0), [B((0 if s > 0 else -11, 0, -6), (11, 1, 12), ORANGE, 'spots', glow=True)], parent='body', role='wing') for s in (-1, 1)]], hits=1, mood='shy', move='fly', box=(.7, .5), traits=['flees'], drops=[('glowstone_dust', 0, 1, .4)], voice='moth', text='They like the warm pipes.')
mob('crane_load', 'Hanging Load', [P('body', (0, 0, 0), [B((-24, 0, -24), (48, 4, 48), PLANK, 'wood'), *[B(p, s, IRON, 'metal') for p, s in (((-25, 0, -25), (50, 5, 3)), ((-25, 0, 22), (50, 5, 3)), ((-25, 0, -22), (3, 5, 44)), ((22, 0, -22), (3, 5, 44)))], *[B((x, 5, z), (2, 40, 2), '#74787a', 'metal') for x in (-22, 20) for z in (-22, 20)],
    B((-23, 44, -23), (46, 3, 46), ORANGE, 'metal'), B((-1.5, 47, -1.5), (3, 60, 3), '#74787a', 'metal'), B((-3, 40, -3), (6, 5, 6), '#ffd9a0', 'glow', True)], role='body')], hits=5000, mood='calm', move='still', box=(2.8, .6), voice='metal', text='It swings over the wall. Step on it.')

# --- minibosses and the final boss. What they drop stands in the plan ----------------------------------------------------
HL = dict(music='boss_seventh_expedition')
miniboss('dummy', 'The Giant Dummy', tip='Stop hitting when it knocks twice on its bucket, or your hit comes back to you.', body=[
    P('post', (0, 0, 0), [B((-3, 0, -3), (6, 30, 6), WOOD, 'wood'), B((-4, 0, -4), (8, 3, 8), IRON, 'metal')], role='bob'),
    P('body', (0, 24, 0), [B((-9, -8, -6), (18, 20, 12), STRAW, 'fur'), B((-10, -3, -7), (20, 2, 14), '#8a6f4a', 'cloth'), B((-10, 6, -7), (20, 2, 14), '#8a6f4a', 'cloth'), B((-4, 0, -7), (8, 5, 1), BRICK, 'cloth'), B((3, 7, -8), (2, 3, 1), SOOT), B((-7, -6, -7), (3, 4, 1), '#8a6f4a', 'cloth')], parent='post', role='body'),
    P('arm_r', (0, 34, 0), [B((-24, -2, -2), (48, 4, 4), PLANK, 'wood'), B((-28, -4, -4), (7, 8, 8), STRAW, 'fur'), B((21, -4, -4), (7, 8, 8), STRAW, 'fur')], parent='body', role='sway'),
    P('head', (0, 38, 0), [B((-6, 0, -6), (12, 12, 12), '#8d9396', 'metal'), B((-7, 10, -7), (14, 2, 14), '#74787a', 'metal'), B((-4, 5, -7), (3, 2, 1), SOOT), B((2, 5, -7), (3, 2, 1), SOOT), B((-3, 2, -7), (6, 1, 1), SOOT), B((-8, 11, -1), (1, 5, 2), '#5c6064', 'metal'), B((7, 11, -1), (1, 5, 2), '#5c6064', 'metal')], parent='body', role='head'),
    P('rack1', (-26, 34, 0), [B((-1, -2, -26), (2, 3, 26), '#c3c8cc', 'metal')], parent='arm_r'), P('rack2', (26, 34, 0), [B((-5, -5, -14), (10, 10, 9), IRON, 'metal'), B((-1, -1, -6), (2, 2, 6), WOOD, 'wood')], parent='arm_r')],
    size=1.25, box=(1.4, 4), move='hop', arena=17, voice='wood', gesture='charge', phases=[
        phase(1, [atk('melee', 24, 55, 5.5, 1, 'CREAK', arc=200, pose='spin'), atk('custom', 28, 110, 20, 1.2, 'KNOCK KNOCK', hook='mirror', color=BRASS), atk('slam', 28, 95, 7, 1.1, 'THUD', radius=6)]),
        phase(.5, [atk('leap', 25, 75, 14, 1.2, 'HOP', radius=5), atk('custom', 26, 100, 20, 1.2, 'KNOCK KNOCK', hook='mirror', color=BRASS), atk('charge', 26, 95, 16, 1.1, 'HERE I COME', length=14), atk('summon', 30, 280, 24, tell='EVERYBODY OUT!', mob='straw_recruit', count=2)], say='It pulls its own post out of the ground.')], **HL, text='Every soldier hit it, every day. Now it hits back.')

def cab(s, c, trim):
    n, x = ('west', 'east')[s > 0], s * 22
    return [P('cab_' + n, (x, 46, 0), [B((-10, -8, -9), (20, 18, 18), c, 'metal'), B((-11, 10, -10), (22, 3, 20), trim, 'metal'), B((-7, 0, -10), (14, 7, 1), '#ffe2a0', 'glass', glow=True), B((-1, 0, -11), (2, 7, 1), trim, 'metal'), B((s * 11 - 1, 2, -5), (3, 3, 10), BRASS, 'metal'), B((-3, 13, 2), (6, 9, 6), SOOT if s < 0 else '#c8cac1', 'metal')], parent='tower', role='sway'),
            P('arm_' + n, (x, 44, -8), [B((-3, -3, -34), (6, 6, 34), trim, 'metal'), B((-4, -4, -36), (8, 8, 4), ORANGE, 'metal'), B((-1, -26, -35), (2, 24, 2), IRON, 'metal'), B((-5, -34, -38), (10, 9, 8), c, 'metal'), B((-2, -40, -36), (4, 6, 4), IRON, 'metal')], parent='cab_' + n, role='arm')]


miniboss('argument', 'The Twin Crane', tip='Pull the orange brake on both sides within 8 seconds to jam its arms, then hit it.', body=[
    P('base', (0, 0, 0), [B((-22, 0, -16), (44, 8, 32), '#4b4d50', 'metal'), *[B((x, -1, z), (9, 9, 5), SOOT, 'metal') for x in (-21, 12) for z in (-18, 13)], B((-14, 8, -10), (28, 6, 20), IRON, 'metal')]),
    P('tower', (0, 14, 0), [B((-7, 0, -7), (14, 44, 14), WOOD, 'wood'), B((-9, 8, -9), (18, 3, 18), IRON, 'metal'), B((-9, 28, -9), (18, 3, 18), IRON, 'metal'), B((-34, 40, -4), (68, 7, 8), WOOD, 'wood'), B((-3, 47, -3), (6, 14, 6), IRON, 'metal'), B((-2, 20, -8), (4, 5, 1), BRASS, 'letters')], role='body'),
    *cab(-1, '#3a383d', '#7a4a26'), *cab(1, CAST, BRICK),
    P('horn1', (-8, 64, -6), [B((-4, 0, -8), (8, 8, 9), BRASS, 'metal')], parent='tower', rot=(0, 24, 0), role='bob'), P('horn2', (8, 64, -6), [B((-4, 0, -8), (8, 8, 9), BRASS, 'metal')], parent='tower', rot=(0, -24, 0), role='bob')],
    size=1.7, box=(4.4, 6.5), move='still', arena=18, voice='metal', gesture='grab', phases=[
        phase(1, [atk('rain', 32, 90, 26, 1.2, 'HOOK', count=4, radius=10, look='anvil'), atk('slam', 32, 95, 14, 1.2, 'HEAVY LOAD', radius=11, rings=1), atk('pull', 26, 130, 16, .6, 'CHAIN', radius=15)]),
        phase(.5, [atk('beam', 34, 120, 22, 1.2, 'DING DING', length=20, sweep=160, ticks=50, color=ORANGE), atk('slam', 32, 95, 14, 1.2, 'HEAVY LOAD', radius=12, rings=2), atk('rain', 30, 90, 26, 1.2, 'LOOK OUT!', count=7, radius=13, look='anvil')], say='Both arms swing now.')], **HL, text='One crane, two arms, two drivers.')

OLD = person('#d8a98a', '#e6e3da', ORANGE, '#4a3f36', style='coat', hair_style='bun', age='old', extra=[*hat(6), *ARMS[6], P('patch', (0, 20, 0), [B((-4, -1, -3), (5, 2, 1), WHITE, 'letters')], parent='body'), P('flares', (0, 14, 0), [B((-6, -2, -3), (2, 5, 2), '#d9483b'), B((4, -2, -3), (2, 5, 2), '#d9483b'), B((4, -3, 1), (3, 3, 3), BRASS, 'metal')], parent='body')])
miniboss('ilse', 'Captain Hask', tip='Leave the orange light before her archers shoot, then run to her and hit.', body=OLD, hits=130, size=1.05, box=(.8, 2), speed=1.1, arena=18, mercy=True, voice='person', gesture='grab', phases=[
    phase(1, [atk('rain', 34, 80, 24, 1, 'ARCHERS!', count=5, radius=8, look='arrow', color=ORANGE), atk('pull', 24, 110, 14, .5, 'ROPE!', radius=13), atk('melee', 18, 50, 3.5, .9, 'HA!', arc=120), atk('summon', 30, 460, 26, tell='TO ME!', mob='soldier_6', count=1)]),
    phase(.5, [atk('rain', 30, 70, 24, 1, 'ALL ARCHERS!', count=8, radius=10, look='arrow', color=ORANGE), atk('lines', 28, 100, 20, 1, 'CANNONS!', count=4, length=18, width=2, color=ORANGE), atk('blink', 20, 140, 20, .4, 'UP TOP', behind=False), atk('melee', 16, 45, 3.5, .9, 'HA!', arc=120)], say='Faster! All of you!')], end='All right. You win. Nobody ever got this far.', **HL, text='The captain of the sixth army.')

boss('regulator', 'The War Machine', tip='It calls DUCK or JUMP: sneak or jump. Click the glowing wheel to shut a hissing pipe, then hit it.', body=[
    P('foot', (0, 0, 0), [B((-14, 0, -14), (28, 4, 28), IRON, 'metal'), B((-10, 4, -10), (20, 5, 20), '#4b4d50', 'metal'), B((-6, 9, -6), (12, 8, 12), IRON, 'metal')]),
    P('body', (0, 17, 0), [B((-3, 0, -3), (6, 52, 6), '#74787a', 'metal'), B((-5, 8, -5), (10, 3, 10), ORANGE, 'metal'), B((-5, 30, -5), (10, 3, 10), ORANGE, 'metal')], role='body'),
    P('head', (0, 34, 0), [B((-8, -4, -8), (16, 14, 6), '#4b4d50', 'metal'), B((-6, -2, -9), (12, 10, 1), '#f4efdc', 'letters', glow=True), B((0, 2, -10), (1, 5, 1), '#d9483b', glow=True), B((-3, -14, -9), (6, 11, 1), WHITE, 'letters')], parent='body', role='head'),
    P('hub', (0, 68, 0), [B((-7, -3, -7), (14, 7, 14), BRASS, 'metal'), B((-3, 4, -3), (6, 8, 6), ORANGE, 'metal', glow=True)], parent='body', role='spin'),
    *[P(f'rib{k}', (0, 66, 0), [B((-1, -1, 6), (2, 2, 30), '#74787a', 'metal'), B((-5, -5, 34), (10, 10, 10), SOOT if k < 8 else ORANGE, 'metal', glow=k == 8), B((-1, -18, 14), (1, 1, 1), IRON)], parent='hub', rot=(28, k * 40, 0)) for k in range(9)]],
    size=1.9, box=(2.6, 8.4), move='still', arena=24, voice='machine', gesture='shell', phases=[
        phase(1, [atk('custom', 36, 70, 30, 1.2, 'DUCK!', hook='swing', color=ORANGE), atk('custom', 30, 110, 40, 1.2, 'HISSS', hook='pipe', color='#d9483b'), atk('lines', 30, 90, 28, 1, 'CANNONS', count=5, length=22, width=2)]),
        phase(.66, [atk('custom', 32, 65, 30, 1.2, 'JUMP!', hook='swing', color='#5c6064'), atk('custom', 30, 100, 40, 1.2, 'HISSS', hook='pipe', color='#d9483b'), atk('custom', 32, 80, 30, 1.2, 'DUCK!', hook='swing', color=ORANGE), atk('slam', 32, 100, 16, 1.2, 'STAMP', radius=12, rings=2)], say='The big wheel turns faster.'),
        phase(.33, [atk('safe', 48, 180, 40, 1.3, 'EVERYTHING AT ONCE', gaps=3, radius=24), atk('custom', 28, 60, 30, 1.2, 'DUCK!', hook='swing', color=ORANGE), atk('custom', 28, 60, 30, 1.2, 'JUMP!', hook='swing', color='#5c6064'), atk('custom', 28, 90, 40, 1.2, 'HISSS', hook='pipe', color='#d9483b'), atk('rain', 26, 110, 30, 1.1, 'CANNONBALLS', count=9, radius=15, look='anvil')], say='Steam comes out of every pipe.')], **HL, text='Six armies want it. It shoots at all of them.')

import sys, types  # noqa: E402
sys.modules['seventh_expedition'] = _m = types.ModuleType('seventh_expedition'); _m.__dict__.update({k: v for k, v in globals().items() if k != '_m'})   # the people use the figures' hats and coats
from seventh_expedition_builds import *  # noqa: E402,F401,F403
from seventh_expedition_people import *  # noqa: E402,F401,F403
