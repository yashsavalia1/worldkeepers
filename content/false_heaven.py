"""The Sky City: land, blocks, creatures. The buildings, the rooms of the dungeons and the people live in the files next to this one. Names, texts and recipes of all things come from the plan."""
from math import cos, sin, pi, radians
from wk import *
from rooms import around

MAR, MAR2, MAR3 = '#f3ecdd', '#e2d7c3', '#cbbda6'
APR, SKYB, LIL, LIL2 = '#f6c99a', '#bfd7e6', '#a79bb5', '#7d7190'
BRZ, BRZ2, BRZ3 = '#a97b3c', '#7e5826', '#d2a35a'
GOLD, PAPER, BLUE, INK, RED = '#e7b84a', '#efe9dc', '#2f5d8c', '#1e1a22', '#b8433a'
GLOW, IRON, IRON2 = '#ffe9a8', '#5b5560', '#8a8494'

# --- the land: a high plain with cliffs. The land around each kind of place looks its own way and repeats with it ------------
LAND = gen('plateau', base=170, amp=11, rough=.35, scale=120, stone='everwell_limestone', deep='everwell_limestone')
LAND.update(min_y=-64, height=448)  # the Bell Tower needs more sky than a plateau gets by itself
FLOWERS = [sc('still_daisy', .8, 8), sc('everwell_rose', .3, 3), sc('white_tulip', .6, 5), sc('short_grass', 1, 16)]
world('false_heaven', 'The Sky City', act=3, subtitle='A white and gold city on clouds', tint=APR, gen=LAND, arrival='sky_town',
      sky=sky(time=1000, fog='#fbe6c8', sky='#a9cdea', light=.3, clouds=False, fog_near=150, fog_far=620),
      zones=[
          zone('town_lawns', 'The City Lawns', ring(0, 175), 'grass_block', 'dirt', grass='#a4cc80', amp=5,
               scatter=[*FLOWERS, sc('blossom_tree', .4), sc('white_bench', .2), sc('white_boulder', .15), sc('bell_boulder', .35)], spawns=[sp('still_lamb', 12, (2, 4))]),
          zone('garden_land', 'The Garden Land', around('gardens', 'fountain', 'sewing_house'), 'grass_block', 'dirt', grass='#93c58a', amp=7, particles='cherry_leaves',
               scatter=[*FLOWERS, sc('blossom_tree', .8, 3), sc('topiary_ball', .5, 2), sc('topiary_spiral', .4), sc('waitfruit_bush', .25, 2), sc('white_bench', .2), sc('birdbath', .2), sc('pink_petals', .8, 12)],
               spawns=[sp('still_lamb', 12, (2, 4)), sp('topiary_lion', 6, (1, 1)), sp('gilder', 3, (1, 1))]),
          zone('party_lawns', 'The Party Lawns', around('banquet'), 'grass_block', 'dirt', grass='#a9cf7a', amp=5, particles='cherry_leaves',
               scatter=[*FLOWERS, sc('blossom_tree', .5, 2), sc('party_table', .35), sc('garland', .3), sc('topiary_ball', .4), sc('white_bench', .2)],
               spawns=[sp('banquet_hound', 9, (1, 3)), sp('banquet_guest', 6, (1, 2)), sp('still_lamb', 5, (2, 3))]),
          zone('gold_fields', 'The Golden Fields', around('vault'), 'grass_block', 'dirt', grass='#d9c66a', amp=9, particles='wax_off',
               scatter=[sc('short_grass', 1, 22), sc('still_daisy', .5, 6), sc('gold_boulder', .4), sc('leaning_column', .4), sc('white_statue_tall', .2), sc('white_boulder', .3)],
               spawns=[sp('warder', 8, (1, 2)), sp('halo', 6, (1, 1)), sp('gilder', 5, (1, 1))]),
          zone('loose_acre', 'The Windy Cliffs', around('broken_stairs', 'bell_tower'), 'grass_block', 'everwell_limestone', grass='#c4cf9a', amp=22, sound='wind', particles='white_ash',
               scatter=[sc('floating_rock', .55), sc('leaning_column', .5), sc('white_boulder', .4), sc('still_daisy', .6, 5), sc('ribbon_pole', .4), sc('short_grass', 1, 8), sc('bell_boulder', .2)],
               spawns=[sp('chipped_cherub', 9, (1, 3)), sp('faller', 6, (1, 2)), sp('halo', 3, (1, 1))]),
          zone('lawns', 'The Sky Lawns', None, 'grass_block', 'dirt', grass='#a4cc80', amp=9,
               scatter=[*FLOWERS, sc('blossom_tree', .35), sc('white_bench', .15), sc('white_boulder', .2), sc('leaning_column', .15), sc('bell_boulder', .2), sc('floating_rock', .15)],
               spawns=[sp('still_lamb', 11, (2, 4)), sp('banquet_hound', 5, (1, 3)), sp('topiary_lion', 4, (1, 1)), sp('chipped_cherub', 5, (1, 2)), sp('gilder', 3, (1, 1))]),
      ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('everwell_marble', 'White Marble', 'marble', [MAR, MAR2, MAR3], shape='set')
block('everwell_limestone', 'Pale Limestone', 'stone', ['#e6dcc8', '#d5c8b0', '#bfb198'])
block('chalk_brick', 'White Bricks', 'bricks', ['#f0e9da', '#ddd2bf', '#c2b5a0'], shape='set')
block('apricot_plaster', 'Apricot Plaster', 'plaster', [APR, '#efb987', '#fbd9b4'], shape='set')
block('pale_slate', 'Lilac Roof Tiles', 'roof_tiles', [LIL, '#94879f', '#beb3ca'], shape='set')
block('gold_tile', 'Golden Roof Tiles', 'roof_tiles', ['#f0c04a', '#d99a2c', '#ffe08a'], shape='set', sound='metal')
block('bell_bronze', 'Bell Bronze', 'metal', [BRZ, BRZ2, BRZ3], shape='set', hard=3)
block('white_pillar', 'Smooth White Stone', 'smooth', ['#f6efe4', '#e8dccb', '#ffffff'])
block('chapel_glass', 'Golden Glass', 'glass', ['#f9d7a8', SKYB, '#ffffff'])
block('halo_gold', 'Shining Gold', 'smooth', ['#ffe9a0', '#f7cf62', '#fff8dc'], light=12, glow=True, sound='metal')
block('city_lamp', 'City Lamp', 'lamp', ['#ffeccb', BRZ, '#ffd48a'], light=15, glow=True)
block('clipped_hedge', 'Clipped Hedge', 'leaves', ['#7fae78', '#5f8f62', '#a3c98f'], sound='leaves')
block('cloud', 'Cloud', 'cloth', ['#fdfaf4', '#f3f4f7', '#ffffff'], glow=True, sound='snow', hard=.3, bounce=.5, tool='shovel')
block('storm_cloud', 'Thick Cloud', 'cloth', ['#eef2f8', '#dfe6f0', '#fbfdff'], glow=True, sound='snow', hard=-1, drops=None, light=6)
block('hanging_stone', 'Floating Marble', 'marble', ['#ece3f0', LIL, '#ffffff'], hard=.8)
block('loose_stone', 'Loose Stone', 'checker', [MAR, '#ddd0ba', GOLD], hard=-1, drops=None)
block('tower_floor', 'Tower Floor', 'tiles', ['#e9ddc9', LIL, BRZ3], hard=-1, drops=None)
block('bell_vein', 'Bell Metal Ore', 'ore', ['#e6dcc8', '#8f5722', '#5e3510'], hard=3, ore=('bell_metal_scrap', 60, 176, 10))
block('gold_drawer', 'Gold Drawers', 'checker', ['#e9e1d0', '#d5cab4', GOLD], sound='wood', tool='axe')
block('vault_plate', 'Vault Wall', 'plate', ['#cfa647', '#a87f2c', '#f0cf7a'], sound='metal', hard=3)
block('vault_shutter', 'Vault Shutter', 'grate', [GOLD, '#a87f2c', '#3a3340'], sound='metal', hard=-1, drops=None, light=4)
block('coin_heap', 'Heap of Coins', 'scales', ['#f0c04a', '#c98f2a', '#ffe08a'], sound='chain', hard=.6, tool='shovel')
block('everwell_rose', 'White Garden Rose', 'flower', ['#f6c2b8', '#6d9a62', '#fbe3dc'])
block('still_daisy', 'Sky Daisy', 'flower', ['#fffdf6', '#7fae78', GOLD])
block('waitfruit_bush', 'Sky Berry Bush', 'crop', ['#f2a052', '#6d9a62', '#ffd08a'], drops='waitfruit')
BENCH = [B((0, 6, 4), (16, 2, 9), MAR, 'stone'), B((0, 8, 12), (16, 8, 2), MAR2, 'stone'), B((1, 0, 5), (2, 6, 7), MAR3, 'stone'), B((13, 0, 5), (2, 6, 7), MAR3, 'stone')]
block('founders_bench', 'White Bench', 'planks', [MAR], shape='prop', sound='stone', model=BENCH)
block('still_candle', 'White Candle', 'wax', ['#fff6e0'], shape='prop', solid=False, light=11, sound='wool', hard=.2, model=[
    B((6, 0, 6), (4, 1, 4), GOLD, 'metal'), B((7, 1, 7), (2, 8, 2), '#fff6e0'), B((7.5, 9, 7.5), (1, 3, 1), '#ffd27a', 'glow', glow=True)])
block('white_statue', 'White Statue', 'marble', [MAR], shape='prop', sound='stone', hard=2, light=2, model=[
    B((2, 0, 2), (12, 2, 12), GOLD, 'metal'), B((4, 2, 4), (8, 14, 8), MAR, 'cloth'), B((4.5, 16, 5), (7, 7, 6), MAR2, 'cloth'), B((5.5, 23, 5.5), (5, 5, 5), MAR, 'face:sleepy'), B((4, 28, 4), (8, 1, 8), GOLD, 'metal'), B((1.5, 18, 6), (3, 11, 3), MAR, 'stone'), B((11.5, 18, 6), (3, 11, 3), MAR, 'stone')])
block('small_bell', 'Little Bell', 'metal', [BRZ, BRZ3], shape='prop', sound='metal', model=[
    B((2, 0, 2), (12, 2, 12), MAR, 'stone'), B((3, 2, 7), (1, 13, 2), BRZ2, 'metal'), B((12, 2, 7), (1, 13, 2), BRZ2, 'metal'), B((3, 14, 7), (10, 2, 2), BRZ2, 'metal'), B((6, 11, 6), (4, 3, 4), BRZ, 'metal'), B((5, 7, 5), (6, 4, 6), BRZ, 'metal'), B((4, 6, 4), (8, 1, 8), BRZ3, 'metal'), B((7, 4, 7), (2, 2, 2), BRZ2, 'metal')])
# It flies to the north of its model, that is where the wind blows to.
block('wind_ribbon', 'White Ribbon', 'cloth', ['#ffffff'], shape='prop', solid=False, sound='wool', hard=.2, model=[
    B((7, 0, 13), (2, 16, 2), GOLD, 'metal'), B((7.4, 11, 7), (1.2, 4, 6), '#ffffff', 'cloth'), B((7.4, 9, 1), (1.2, 4, 6), '#f6f2ff', 'cloth'), B((7.4, 11, -5), (1.2, 4, 6), '#ffffff', 'cloth'), B((7.4, 12.5, -11), (1.2, 3, 6), '#f6f2ff', 'cloth'), B((7.4, 5, 8), (1.2, 3, 5), '#ffffff', 'cloth'), B((7.4, 4, 3), (1.2, 3, 5), '#f6f2ff', 'cloth')])
# What stands on the long tables. The boards are half blocks, so these sit half a block lower.
block('table_pie', 'Party Pie', 'planks', ['#c98a4a'], shape='prop', solid=False, sound='wool', hard=.2, drops=None, model=[
    B((1, -8, 1), (14, 1, 14), '#ffffff', 'metal'), B((3, -7, 3), (10, 4, 10), '#e2b77a', 'plain'), B((4, -3, 4), (8, 1, 8), '#c98a4a', 'spots'), B((13, -7, 3), (1, 1, 8), IRON2, 'metal')])
block('table_cups', 'Party Cups', 'glass', [SKYB], shape='prop', solid=False, sound='glass', hard=.2, drops=None, model=[
    *[B((x, -8, z), (4, 1, 4), GOLD, 'metal') for x, z in ((1, 2), (9, 1), (5, 9))], *[B((x + 1.5, -7, z + 1.5), (1, 3, 1), GOLD, 'metal') for x, z in ((1, 2), (9, 1), (5, 9))], *[B((x, -4, z), (4, 5, 4), c, 'glass') for x, z, c in ((1, 2, APR), (9, 1, SKYB), (5, 9, '#d98f8f'))]])
block('table_lights', 'Party Candles', 'wax', ['#fff6e0'], shape='prop', solid=False, light=12, sound='wool', hard=.2, drops=None, model=[
    B((5, -8, 5), (6, 1, 6), GOLD, 'metal'), B((7, -7, 7), (2, 5, 2), GOLD, 'metal'), B((2, -2, 7), (12, 1, 2), GOLD, 'metal'), *[B((x, -1, 7), (2, 6, 2), '#fff6e0') for x in (2, 7, 12)], *[B((x + .5, 5, 7.5), (1, 3, 1), '#ffd27a', 'glow', glow=True) for x in (2, 7, 12)]])
block('coat_stand', 'Clothes Stand', 'planks', ['#8a6544', '#fdfaf2'], shape='prop', sound='wood', hard=-1, drops=None, light=5, model=[
    B((4, 0, 4), (8, 1, 8), '#54371f', 'wood'), B((7.4, 1, 7.4), (1.2, 21, 1.2), '#6b4a2c', 'wood'), B((3, 7, 5.5), (10, 11, 5), '#fdfaf2', 'cloth'), B((1, 9, 6), (2, 8, 4), '#efe6d6', 'cloth'), B((13, 9, 6), (2, 8, 4), '#efe6d6', 'cloth'), B((7.5, 7, 5), (1, 11, 1), GOLD, 'glow', glow=True), B((5, 18, 6), (6, 1.5, 4), LIL, 'cloth')])
block('coat_basket', 'Basket of Coats', 'planks', ['#c9a26a', '#fdfaf2'], shape='prop', sound='wood', hard=-1, drops=None, light=5, model=[
    B((1, 0, 1), (14, 8, 14), '#c9a26a', 'wood'), B((.5, 7, .5), (15, 1.5, 15), '#a9825a', 'wood'), B((3, 8, 3), (10, 3, 9), '#fdfaf2', 'cloth'), B((8, 9, -1), (5, 2, 8), '#efe6d6', 'cloth'), B((4, 11, 5), (6, 1, 5), LIL, 'cloth'), B((5, 10, 2.6), (1, 2, 1), GOLD, 'glow', glow=True)])

food('waitfruit', 'Sky Berry', 'fruit', ['#f2a052', '#ffd08a', '#6d9a62'], hunger=4, sat=.6, effects=[('regeneration', 6, 0)])

item('used_ball', 'Bouncing Ball', 'stone', ['#fbf1dc', GOLD, '#b8433a'], kind='curio', stack=16)  # what The Bouncing Ball shoots

import false_heaven_gear  # noqa: E402,F401
import false_heaven_extra  # noqa: E402,F401

recipe('chalk_brick', 4, 'everwell_limestone*4')
recipe('everwell_marble', 4, 'everwell_limestone*3', 'marble_dust*1')
recipe('white_pillar', 4, 'everwell_marble*4')
recipe('apricot_plaster', 4, 'everwell_limestone*3', 'waitfruit*1')
recipe('pale_slate', 4, 'chalk_brick*3', 'marble_dust*1')
recipe('gold_tile', 8, 'pale_slate*8', 'gold_ingot*1')
recipe('bell_bronze', 4, 'bell_metal*1', 'copper_ingot*3')
recipe('chapel_glass', 4, 'glass*4', 'waitfruit*1')
recipe('halo_gold', 2, 'halo_wire*1', 'gold_ingot*1')
recipe('city_lamp', 2, 'halo_wire*1', 'chapel_glass*1', 'bell_metal_scrap*1')
recipe('still_candle', 2, 'stillwool*1', 'honeycomb*1')
recipe('founders_bench', 2, 'everwell_marble*3')
recipe('small_bell', 1, 'bell_metal*2', 'everwell_marble*2')
recipe('white_statue', 1, 'everwell_marble*4', 'gold_tile*1')
recipe('wind_ribbon', 2, 'white_wool*1', 'stick*1')

# --- creatures --------------------------------------------------------------------------------------------------------

def pair(name, x, make, **k):
    """The same part on both sides."""
    return [P(f'{name}_{n}', (s * x, *k.get('at', (0, 0))), make(s), rot=tuple(r * (s if i else 1) for i, r in enumerate(k.get('rot', (0, 0, 0)))), role=k.get('role'), parent=k.get('parent')) for s, n in ((1, 'l'), (-1, 'r'))]

mob('chipped_cherub', 'Chipped Cherub', hits=4, speed=1.05, move='fly', voice='stone', gesture='throw', box=(.9, 1.5), text='A small flying statue. It drops Stone Feathers.',
    body=[P('body', (0, 7, 0), [B((-5, 0, -4), (10, 10, 8), MAR, 'stone'), B((-6, -2, -5), (12, 4, 10), '#ffffff', 'cloth'), B((-3, 3, -5), (6, 5, 1), MAR2, 'stone')], role='body'),
          P('head', (0, 18, 0), [B((-5, 0, -5), (10, 9, 9), MAR, 'face:angry'), B((-6, 7, -5), (12, 3, 11), GOLD, 'fur'), B((-6, 3, 1), (12, 5, 5), GOLD, 'fur')], role='head'),
          *pair('arm', 8, lambda s: [B((-2, -8, -2), (4, 8, 4), MAR, 'stone'), B((-1.5, -11, -2), (3, 2, 4), MAR2, 'stone')], at=(16, 0), role='bob', rot=(0, 0, 12)),
          *pair('leg', 3, lambda s: [B((-2, -7, -2), (4, 7, 5), MAR, 'stone')], at=(7, 0), role='leg'),
          P('wing_l', (8, 17, 4), [B((0, -4, 0), (9, 8, 1), '#ffffff', 'feathers'), B((9, -1, 0), (4, 5, 1), '#ffffff', 'feathers')], role='wing'),
          P('wing_r', (-8, 17, 4), [B((-6, -3, 0), (6, 6, 1), '#ffffff', 'feathers')], role='wing')],
    attacks=[atk('melee', windup=15, cooldown=30, range=2.6, tell='BONK!'), atk('shoot', windup=20, cooldown=90, range=14, look='marble_dust', speed=1.0, arc=True, tell='STONES!')],
    drops=[('stone_feather', 1, 2, 1)])

mob('halo', 'Halo', hits=3, speed=1.15, move='roll', voice='glass', gesture='charge', box=(.8, 2.2), traits=['immune:arrows'], text='A ring of light. While it floats over another enemy, nothing hurts that one. Hit the ring first.',
    body=[P('wheel', (0, 18, 0), [B((-2, round(sin(k * pi / 6) * 15) - 4, round(cos(k * pi / 6) * 15) - 4), (4, 8, 8), GLOW if k % 2 else '#fff6d8', 'glow', glow=True) for k in range(12)], role='spin')],
    attacks=[atk('charge', windup=20, cooldown=80, range=12, speed=1.3, length=14, tell='WHUMM!', color=GOLD), atk('custom', windup=10, cooldown=160, range=20, hook='settle', color=GOLD, pose='float')],
    drops=[('glowstone_dust', 1, 2, .8)])

NEEDLE = lambda s: [B((-1, -28, -1), (2, 29, 2), GOLD, 'metal')]
def mender(skin=MAR, dress=LIL):
    return [*[P(f'leg_{n}', (x * 3, 26, z * 2), NEEDLE(1), rot=(-z * 20, 0, x * 22), role='leg') for n, x, z in (('a', 1, -1), ('b', -1, -1), ('c', 1, 1), ('d', -1, 1))],
            P('body', (0, 25, 0), [B((-3, 0, -2), (6, 12, 4), dress, 'cloth'), B((-4, -3, -3), (8, 5, 6), dress, 'cloth'), B((-3, 10, -2.4), (6, 2, 5), '#ffffff', 'cloth')], role='body'),
            P('head', (0, 37, 0), [B((-3, 0, -3), (6, 7, 6), skin, 'face:old'), B((-3.4, 5, -2), (7, 3, 6), '#8a8494', 'fur'), B((-2, 7, 0), (4, 4, 4), '#8a8494', 'fur'), B((-5, 9, 1.5), (10, 1, 1), GOLD, 'metal')], role='head'),
            *pair('arm', 4, lambda s: [B((-1, -13, -1), (2, 13, 2), dress, 'cloth'), B((-.5, -22, -.5), (1, 10, 1), GOLD, 'glow', glow=True)], at=(36, 0), rot=(-50, 0, 8), role='arm')]
mob('gold_mender', 'Gold Mender', hits=4, speed=.9, voice='stone', gesture='grab', box=(1.3, 2.7), text='A thin statue that sews. Her thread holds you fast: hit her and it snaps. She drops Golden Thread.', body=mender(),
    attacks=[atk('melee', windup=14, cooldown=34, range=3.2, arc=50, tell='SNIP!'), atk('custom', windup=26, cooldown=150, range=11, hook='sew', tell='HOLD STILL', color=GOLD)],
    drops=[('gold_thread', 1, 3, 1)])

mob('faller', 'Faller', hits=6, hurts='heavy', speed=.75, move='float', voice='stone', box=(1.1, 1.4), text='A heavy statue that floats over your head and drops. Step out of the ring on the ground.',
    body=[P('body', (0, 14, 0), [B((-4, -4, -6), (8, 6, 13), MAR, 'stone'), B((-4.5, -4.5, 4), (9, 6, 6), MAR2, 'cloth')], rot=(-18, 0, 0), role='bob'),
          P('head', (0, 12, -7), [B((-4, -3, -7), (8, 8, 7), MAR, 'face:none'), B((-4.4, 3, -6), (9, 3, 8), MAR2, 'stone')], role='head'),
          *pair('arm', 5, lambda s: [B((-1.5, 0, -1.5), (3, 13, 3), MAR, 'stone')], at=(14, -4), rot=(-28, 0, -34), role='sway'),
          *pair('leg', 2, lambda s: [B((-2, 0, -2), (4, 13, 4), MAR, 'stone')], at=(14, 8), rot=(38, 0, -10), role='sway')],
    attacks=[atk('custom', windup=8, cooldown=90, range=12, hook='drop', tell='LOOK UP!', power=1.1)], drops=[('hanging_stone', 1, 1, .6)])

mob('banquet_hound', 'Banquet Hound', hits=4, speed=1.35, voice='dog', gesture='bite', box=(.8, 1.1), traits=['pack'], text='A dog from the party. Throw food on the ground and it forgets you.',
    body=[P('body', (0, 12, 0), [B((-3, -3, -9), (6, 8, 9), '#c8bccb', 'fur'), B((-2, 0, 0), (4, 5, 10), '#c8bccb', 'fur')], role='body'),
          P('head', (0, 17, -9), [B((-2.5, -1, -5), (5, 5, 5), '#c8bccb', 'eyes'), B((-1.5, -1, -12), (3, 3, 7), '#b4a6b9', 'fur'), B((-1, 1, -13), (2, 2, 1), INK), B((-4, -5, -3), (8, 5, 5), '#ffffff', 'spots'), B((-3, 2, -1), (1, 5, 2), '#a596aa', 'fur'), B((2, 2, -1), (1, 5, 2), '#a596aa', 'fur')], role='head'),
          P('jaw', (0, 16, -14), [B((-1, -1, -6), (2, 1, 7), '#a596aa')], parent='head', role='jaw'),
          P('tail', (0, 16, 9), [B((-.5, -8, 0), (1, 9, 1), '#b4a6b9', 'fur')], rot=(30, 0, 0), role='tail'),
          *[P(f'leg_{n}', (x * 2, 12, z), [B((-1, -12, -1), (2, 12, 2), '#b4a6b9', 'fur')], role='leg') for n, x, z in (('a', 1, -7), ('b', -1, -7), ('c', 1, 8), ('d', -1, 8))]],
    attacks=[atk('melee', windup=14, cooldown=24, range=2.4, tell='SNAP!', pose='bite'), atk('leap', windup=18, cooldown=90, range=7, radius=2, tell='WOOF!')], drops=[('bone', 1, 2, .5)])

mob('warder', 'Warder', hits=5, speed=.95, voice='person', gesture='charge', box=(.7, 2.1), text='A guard with a lantern. In the vault they shut the doors. Hit one hard enough and the lantern breaks: the doors open.',
    body=person(skin='#2b2632', hair='#2b2632', top='#fbf7f0', legs=LIL, style='coat', hat=('hood', '#fbf7f0'), face='none', extra=[
        P('lantern', (7, 13, -4), [B((-3, -9, -3), (6, 7, 6), '#5b5560', 'metal'), B((-2, -8, -4), (4, 5, 1), GLOW, 'glow', glow=True), B((-1, -2, -1), (2, 2, 2), BRZ, 'metal')], role='sway')]),
    attacks=[atk('melee', windup=16, cooldown=36, range=2.8, tell='GO AWAY!'), atk('custom', windup=22, cooldown=300, range=16, hook='shut', tell='DOORS SHUT!', color=GOLD)],
    drops=[('iron_nugget', 2, 5, .7)])

mob('still_lamb', 'Still Lamb', quad('#fbf7f0', '#e8d6c4', length=11, height=9, leg=5, head='goat', tail='#fbf7f0'), hits=2, mood='shy', speed=.8, voice='sheep', drops=[('stillwool', 1, 2, 1)], text='A white sheep. Use shears for Cloud Wool and it stays alive.')
mob('fountain_carp', 'Fountain Carp', fish('#e8a050', '#fbf0dc', length=16), hits=4, mood='neutral', move='swim', voice='water', attacks=[atk('melee', windup=14, cooldown=34, range=2.2, tell='CHOMP!', pose='bite')], drops=[('cod', 1, 2, 1)], text='A big old fish. It only bites when you hit it.')
mob('banquet_guest', 'Banquet Guest', person(skin='#d8cdd8', hair=LIL2, top='#e9c7b8', legs=LIL, style='dress', hair_style='bun', face='sleepy', extra=[P('plate', (0, 14, -5), [B((-4, 0, -3), (8, 1, 6), '#ffffff', 'metal')], role='sway')]), hits=2, hurts='light', speed=.85, voice='person',
    attacks=[atk('melee', windup=16, cooldown=36, range=2.6, tell='MORE PIE!'), atk('shoot', windup=20, cooldown=110, range=12, look='flower_pot', speed=1, arc=True, tell='PLATE!')], drops=[('minecraft:bread', 1, 1, .3)], text='A guest who does not want to go home. They throw plates.')

mob('topiary_lion', 'Topiary Lion', hits=6, hurts='heavy', speed=1.2, voice='beast', gesture='charge', box=(1.5, 1.7), traits=['ambush', 'weak:fire'], text='A lion made of hedge. It stands still until you come close. Fire hurts it more.',
    body=[P('body', (0, 13, 0), [B((-6, -4, -10), (12, 11, 20), '#6f9f68', 'fur'), B((-5, 6, -8), (10, 2, 15), '#8fbf84', 'fur')], role='body'),
          P('mane', (0, 18, -10), [B((-9, -8, -4), (18, 17, 6), '#4f7f54', 'fur'), B((-7, 9, -3), (14, 2, 4), '#6f9f68', 'fur'), B((3, 3, -5), (3, 3, 2), '#f6c2b8', 'fur'), B((-7, -5, -5), (3, 3, 2), '#fffdf6', 'fur')], role='sway'),
          P('head', (0, 18, -13), [B((-5, -4, -6), (10, 9, 7), '#7fae78', 'face:angry'), B((-3, -4, -9), (6, 4, 4), '#8fbf84', 'fur')], role='head'), P('jaw', (0, 14, -14), [B((-3, -2, -7), (6, 2, 7), '#5f8f62', 'fur'), B((-2, 0, -7), (1, 2, 1), MAR), B((1, 0, -7), (1, 2, 1), MAR)], parent='head', role='jaw'),
          P('tail', (0, 18, 10), [B((-1, -1, 0), (2, 2, 11), '#6f9f68', 'fur'), B((-2, -2, 10), (4, 4, 4), '#4f7f54', 'fur')], rot=(24, 0, 0), role='tail'),
          *[P(f'leg_{n}', (x * 4, 10, z), [B((-2, -10, -2), (4, 10, 4), '#5f8f62', 'fur'), B((-2.5, -10, -3.5), (5, 2, 5), '#7fae78', 'fur')], role='leg') for n, x, z in (('a', 1, -7), ('b', -1, -7), ('c', 1, 8), ('d', -1, 8))]],
    attacks=[atk('melee', windup=16, cooldown=34, range=3, arc=110, tell='SNAP!', pose='bite'), atk('leap', windup=20, cooldown=90, range=11, radius=3, tell='RUSTLE!'), atk('cone', windup=22, cooldown=150, range=7, angle=70, tell='ROAR!', color='#7fae78')],
    drops=[('stick', 1, 3, .7), ('clipped_hedge', 1, 3, .7)])

mob('gilder', 'Gilder', hits=5, speed=.85, voice='person', gesture='throw', box=(.9, 2.1), traits=['flees'], text='Paints other enemies gold, and then they take less damage. Beat the one with the brush first.',
    body=person(skin='#8d8a8c', hair=GOLD, top='#e9dfc8', legs='#8d8a8c', style='apron', hat=('cap', GOLD), face='none', extra=[P('brush', (7, 12, -3), [B((-1, -14, -1), (2, 26, 2), '#a9825a', 'wood'), B((-4, -22, -2), (8, 8, 4), GOLD, 'fur')], rot=(-30, 0, 0), role='arm'), P('pot', (-8, 7, 0), [B((-3, -6, -3), (6, 6, 6), '#5b5560', 'metal'), B((-2.5, 0, -2.5), (5, 1, 5), GOLD, 'glow', glow=True)], role='sway')]),
    attacks=[atk('custom', windup=22, cooldown=130, range=14, hook='gild', tell='GOLD PAINT!', color=GOLD), atk('shoot', windup=18, cooldown=60, range=14, look='gold_nugget', count=3, spread=26, speed=1, tell='SPLAT!', color=GOLD), atk('melee', windup=16, cooldown=40, range=3, tell='SLAP!')],
    drops=[('gold_nugget', 2, 6, .9)])

# --- the bosses. Names, tips and drops come from the plan --------------------------------------------------------------------
miniboss('host', 'The Party Host', music='miniboss', size=1.5, voice='person', arena=20, gesture='throw',
    body=person(skin='#e0c3b4', hair='#f4efe8', top='#7a2f45', legs=INK, style='robe', hat='crown', hair_style='beard', extra=[P('glass', (9, 25, -3), [B((-1, 0, -1), (2, 5, 2), SKYB, 'glass'), B((-3, 5, -3), (6, 7, 6), APR, 'glass', glow=True)], role='bob')]),
    phases=[phase(1, [atk('custom', windup=20, cooldown=170, range=20, hook='toast', tell='CHEERS!', color=GOLD), atk('custom', windup=24, cooldown=240, range=20, hook='guests', tell='SIT DOWN!'), atk('melee', windup=18, cooldown=40, range=3.6, arc=120, tell='SLICE!')]),
            phase(.45, [atk('custom', windup=20, cooldown=150, range=20, hook='toast', tell='CHEERS AGAIN!', color=GOLD), atk('custom', windup=24, cooldown=220, range=20, hook='guests', tell='MORE GUESTS!'), atk('charge', windup=24, cooldown=100, range=12, tell='SECONDS!'), atk('rain', windup=26, cooldown=140, range=14, count=7, radius=9, look='cake', tell='CAKE!'), atk('melee', windup=16, cooldown=36, range=3.6, arc=120, tell='SLICE!')], say='"Nobody leaves before the cake!"')],
    start='"New guests! Sit down. You will never leave."', end='"Is it that late already? Then good night, everybody."')

miniboss('strake', 'The Vault Keeper', music='miniboss', size=1.25, voice='person', arena=16, gesture='charge', hits=48, box=(2.6, 3),
    body=[*[P(f'leg_{n}', (x * 15, 10, z * 7), [B((-2, -10, -2), (4, 10, 4), '#54371f', 'wood')], role='leg') for n, x, z in (('a', 1, -1), ('b', -1, -1), ('c', 1, 1), ('d', -1, 1))],
          P('desk', (0, 10, 0), [B((-19, 0, -10), (38, 12, 20), '#8a6544', 'wood'), B((-21, 12, -12), (42, 2, 24), '#6b4a2c', 'wood'), *[B((x, y, -11), (10, 4, 1), '#c9a26a', 'wood') for x in (-17, -5, 7) for y in (1, 7)], B((-18, 14, -8), (9, 5, 10), PAPER, 'letters'), B((9, 14, -6), (8, 3, 9), PAPER, 'letters'), B((13, 17, -3), (2, 5, 2), INK)], role='body'),
          P('torso', (0, 24, 5), [B((-5, 0, -3), (10, 15, 6), '#fbf7f0', 'cloth'), B((-1, 1, -4), (2, 13, 1), BRZ, 'metal'), B((-7, 11, -4), (14, 4, 8), '#efe6d6', 'cloth')]),
          P('head', (0, 39, 5), [B((-4, 0, -4), (8, 9, 8), '#dcbfa6', 'face:old'), B((-4.5, 6, -4), (9, 4, 9), '#5b5560', 'fur'), B((-3, 9, -1), (6, 6, 5), '#5b5560', 'fur')], role='head'),
          P('stamp', (8, 36, 3), [B((-2, -4, -14), (4, 4, 15), '#fbf7f0', 'cloth'), B((-2, -14, -17), (4, 14, 4), '#6b4a2c', 'wood'), B((-6, -18, -21), (12, 5, 12), RED, 'letters')], role='arm'),
          P('pen', (-8, 36, 3), [B((-2, -12, -2), (4, 12, 4), '#fbf7f0', 'cloth'), B((-1, -16, -2), (1, 6, 1), INK)], role='arm')],
    phases=[phase(1, [atk('custom', windup=34, cooldown=130, range=18, hook='stamp', tell='STAMP! RUN!', color=RED), atk('shoot', windup=18, cooldown=60, range=18, look='gold_ingot', count=5, spread=40, speed=1.1, tell='COINS!'), atk('melee', windup=18, cooldown=50, range=4, arc=140, tell='SHOVE!')]),
            phase(.5, [atk('custom', windup=30, cooldown=110, range=18, hook='stamp', tell='BIG STAMP! RUN!', color=RED), atk('summon', windup=24, cooldown=300, range=18, mob='warder', count=1, tell='GUARD!'), atk('lines', windup=24, cooldown=90, range=14, count=5, length=16, width=2, tell='RULERS!'), atk('shoot', windup=18, cooldown=60, range=18, look='gold_ingot', count=7, spread=60, speed=1.1, tell='COINS!')], say='"Now I use the big stamp."')],
    start='"This gold belongs to the Queen. Go away."', end='"Take it, then. But sign here first."')

BELL = [B((-w / 2, y, -w / 2), (w, h, w), c, 'metal') for y, h, w, c in ((0, 3, 30, BRZ3), (3, 5, 27, BRZ), (8, 6, 24, BRZ), (14, 5, 21, BRZ2), (19, 4, 16, BRZ), (23, 3, 8, BRZ2))]
miniboss('bellkeeper', 'The Bell Keeper', hits=60, hurts='heavy', speed=.85, size=2.1, arena=15, voice='person', gesture='charge', box=(2.5, 3.6), music='boss_false_heaven',
    body=[*pair('leg', 5, lambda s: [B((-3.5, -12, -3.5), (7, 12, 7), '#4a4658', 'cloth'), B((-4, -12, -5), (8, 4, 9), '#3a2a20')], at=(12, 2), role='leg'),
          P('body', (0, 12, 2), [B((-9, 0, -5), (18, 14, 11), '#7d6a58', 'cloth'), B((-9.5, 2, -5.5), (19, 3, 12), '#54371f')], rot=(-34, 0, 0), role='body'),
          P('bell', (0, 20, 6), BELL, rot=(-22, 0, 0), role='sway'),
          P('head', (0, 21, -10), [B((-5, -5, -8), (10, 10, 9), '#cf9f7c', 'face:old'), B((-5.5, 3, -7), (11, 4, 9), '#8a8494', 'fur'), B((-5, -9, -9), (10, 6, 4), '#a9a2b0', 'fur')], role='head'),
          *pair('arm', 11, lambda s: [B((-3, -17, -3), (6, 17, 6), '#7d6a58', 'cloth'), B((-3.5, -22, -3.5), (7, 6, 7), '#cf9f7c', 'skin')], at=(24, -5), rot=(-14, 0, 6), role='arm'),
          P('rope', (13, 8, -7), [B((-1, -7, -1), (2, 14, 2), '#c9a26a', 'cloth'), B((-3, -8, -3), (6, 2, 6), '#c9a26a', 'cloth')], role='sway')],
    phases=[phase(1, [atk('charge', windup=30, cooldown=90, range=20, length=24, speed=1.1, tell='SLIDE!', color=BRZ), atk('slam', windup=30, cooldown=110, range=7, radius=7, rings=1, power=.8, tell='BONG! JUMP!', color=BRZ3), atk('melee', windup=20, cooldown=46, range=4, arc=110, tell='SWING!')], traits=['stuck_after_charge']),
            phase(.667, [atk('charge', windup=28, cooldown=80, range=20, length=24, speed=1.2, tell='SLIDE!', color=BRZ), atk('custom', windup=20, cooldown=150, range=18, hook='bells', tell='BELLS! LOOK UP!', color=LIL), atk('slam', windup=28, cooldown=100, range=7, radius=7, rings=1, power=.8, tell='BONG! JUMP!', color=BRZ3), atk('melee', windup=18, cooldown=44, range=4, arc=110, tell='SWING!')], traits=['stuck_after_charge'], say='The floor breaks!'),
            phase(.334, [atk('charge', windup=26, cooldown=70, range=20, length=24, speed=1.3, tell='SLIDE!', color=BRZ), atk('custom', windup=20, cooldown=120, range=18, hook='bells', tell='BELLS! LOOK UP!', color=LIL), atk('slam', windup=26, cooldown=90, range=8, radius=8, rings=2, power=.8, tell='BONG BONG! JUMP!', color=BRZ3), atk('melee', windup=18, cooldown=40, range=4, arc=110, tell='SWING!')], traits=['stuck_after_charge'], say='The next floor breaks too!')],
    start='"Nobody touches my bells! Who are you? Who am I?"', end='"My head is clear again. I am going home to Comfort. I have to be back up here tomorrow. The bells are my job."')

FRAME = [*pair('leg', 9, lambda s: [B((-2, -22, -2), (4, 22, 4), IRON, 'metal'), B((-2.6, -12, -2.6), (5.2, 3, 5.2), GOLD, 'metal'), B((-4, -22, -6), (8, 3, 11), IRON2, 'metal')], at=(22, 0), role='leg'),
         P('cage', (0, 22, 0), [B((-11, 0, -7), (22, 3, 14), IRON2, 'metal'), *[B((x, 3, z), (2, 34, 2), IRON, 'metal') for x in (-11, 9) for z in (-7, 5)], B((-11, 37, -7), (22, 3, 14), IRON2, 'metal'), B((-5, 40, -4), (10, 5, 8), BRZ, 'metal'), B((-11, 20, 5), (22, 2, 2), IRON, 'metal'), B((-2, 41, -6), (4, 3, 2), GLOW, 'glow', glow=True)], role='body'),
         *[P(f'limb_{k}', (s * 11, 28 + 9 * j, 5 - 4 * j), [B((-1.5 if s > 0 else -18.5, -1.5, -1.5), (20, 3, 3), IRON, 'metal'), B((17 if s > 0 else -20, -18, -2), (3, 20, 4), IRON2, 'metal'), B((16 if s > 0 else -21, -23, -3), (5, 5, 6), BRZ, 'metal')], rot=(-14 + 9 * j, s * (30 - 14 * j), s * (28 - 13 * j)), role='arm' if j % 2 else 'sway') for k, (s, j) in enumerate((s, j) for s in (1, -1) for j in range(4))]]
boss('iron_frame', 'The Sky Queen', hits=160, hurts='heavy', speed=.8, size=2.1, arena=24, voice='metal', gesture='throw', box=(3, 6.6), music='boss_false_heaven',
    body=[*FRAME, P('coat', (0, 27, 0), [B((-6, 0, -3), (12, 19, 6), '#fbf7f0', 'cloth'), B((-7, 15, -4), (14, 5, 8), GOLD, 'cloth'), B((-1, 1, -3.5), (2, 14, 1), GOLD, 'glow', glow=True), B((-7, -6, -4), (14, 7, 8), '#fbf7f0', 'cloth')], role='sway'),
          P('head', (0, 46, 0), [B((-4, 0, -4), (8, 8, 8), '#e4c5a9', 'face:angry'), B((-4.5, 5, -3), (9, 4, 8), '#f4efe8', 'fur'), B((-6, -8, 1), (12, 14, 4), '#f4efe8', 'fur'), B((-4.6, 8, -4.6), (9.2, 2, 9.2), GOLD, 'metal'), *[B((x, 10, z), (2, 3, 2), GOLD, 'glow', glow=True) for x, z in ((-4.6, -4.6), (-1, -4.6), (2.6, -4.6), (-4.6, 2.6), (2.6, 2.6))]], role='head'),
          P('halo', (0, 56, 8), [B((round(cos(k * pi / 10) * 17, 1) - 1.8, round(sin(k * pi / 10) * 17, 1) - 1.8, 0), (3.6, 3.6, 1.6), GOLD, 'metal') for k in range(-3, 14)] + [B((round(cos(k * pi / 5) * 22, 1) - 1, round(sin(k * pi / 5) * 22, 1) - 1, .3), (2, 2, 1), GLOW, 'glow', glow=True) for k in range(-1, 7)], role='bob'),
          P('trim', (0, 22, 0), [B((-11.6, -.6, -7.6), (23.2, 3.8, 15.2), GOLD, 'metal'), B((-11.6, 36.8, -7.6), (23.2, 2, 15.2), GOLD, 'metal')], parent='cage')],
    phases=[phase(1, [atk('custom', windup=20, cooldown=300, range=40, hook='arms', tell='ARMS UP! HIT HER!', color=GOLD), atk('rain', windup=36, cooldown=80, range=20, count=5, radius=8, look='iron_block', tell='IRON RAIN!', color=IRON2), atk('melee', windup=24, cooldown=54, range=6, arc=170, tell='SCISSORS!', color=IRON2), atk('lines', windup=28, cooldown=100, range=18, count=2, length=20, width=3, tell='STAND STILL!', color=IRON2)]),
            phase(.67, [atk('custom', windup=20, cooldown=260, range=40, hook='arms', tell='ARMS UP! HIT HER!', color=GOLD), atk('rain', windup=32, cooldown=80, range=20, count=8, radius=9, look='iron_block', tell='IRON RAIN!', color=IRON2), atk('melee', windup=22, cooldown=50, range=6, arc=170, tell='SCISSORS!', color=IRON2), atk('grab', windup=28, cooldown=180, range=10, ticks=40, tell='GOT YOU!', color=IRON2)], say='"Statues! Why does nobody help me?"'),
            phase(.34, [atk('custom', windup=20, cooldown=220, range=40, hook='arms', tell='ARMS UP! HIT HER!', color=RED), atk('melee', windup=18, cooldown=36, range=6, arc=360, tell='SPIN!', color=RED), atk('charge', windup=24, cooldown=80, range=18, length=18, tell='OUT OF MY WAY!', color=RED), atk('rain', windup=26, cooldown=70, range=20, count=11, radius=11, look='iron_block', tell='IRON RAIN!', color=IRON2), atk('slam', windup=26, cooldown=90, range=8, radius=8, rings=2, tell='STAMP STAMP!', color=RED)], say='"This is my city! Mine!"')],
    start='"Who rings a bell in my city? I broke them all!"', end='Her iron armor breaks into pieces, and all the statues stand still.')

import false_heaven_builds  # noqa: E402,F401
import false_heaven_people  # noqa: E402,F401
