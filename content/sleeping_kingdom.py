"""The Dream Kingdom: blocks, land and creatures. The land lies twice, the dream is the same ground again, `mirror` blocks to the east. Items, recipes, people and quests come from the plan."""
import math
from wk import *
from rooms import around

DUSK, DUST, LINEN, LAMP = '#3e4c6b', '#a9a6a0', '#d8d2c4', '#e9a94b'
BUTTER, GREEN, LAV, ROSE = '#f3d98b', '#8db56a', '#b7a3cf', '#e3a79b'
AWAKE = dict(under='dirt', water='#3a6a9a'); DREAM = dict(under='dirt', water='#7fc6f0', mirror=True, particles=('petals', .012))
SKY_THINGS = [sc('low_cloud', .3), sc('star_on_string', .6), sc('pillow_rock', .35)]


CROPS = [sc('farmersdelight:wild_carrots', .2, 4), sc('farmersdelight:wild_beetroots', .2, 4), sc('minecraft:sweet_berry_bush[age=3]', .2, 4)]  # what grows wild here, the same three as in FOOD of design/coins.py


def land(id, name, dream, where, top, awake, asleep, grass, bright, foes, dreamt, particles='fireflies', **k):
    """One kind of land, awake and in the dream. The awake one has the name of the place it lies around."""
    return [zone(id, name, where, top, grass=grass, scatter=awake + CROPS, spawns=foes, particles=particles, **AWAKE, **k), zone(dream, name, where, 'sewn_lawn', grass=bright, scatter=asleep + SKY_THINGS + CROPS, spawns=dreamt, **DREAM, **k)]


ZONES = [
    *land('lavender_fields', 'The Lavender Fields', 'lavender_dream', around('lavender_fields'), 'seam_turf', [sc('lavender', 1, 34), sc('lavender', .9, 24), sc('seam_hedge_row', .4), sc('haystack', .2), sc('lone_bed', .15), sc('field_lamp', .5)], [sc('lavender', 1, 34), sc('lavender', .9, 24), sc('dream_poppy', .6, 8), sc('parasol_tree', .2)],
          '#7a7fb8', '#c4b0ee', [sp('drape', 9, (2, 3)), sp('linen_moth', 9, (2, 3)), sp('eider', 5, (2, 4))], [sp('drape', 10, (2, 3)), sp('eider', 5, (2, 4))], 'mist', amp=8),
    *land('pine_wood', 'The Tall Pines', 'pine_dream', around('pine'), 'pine_litter', [sc('sheet_pine', .7, 2), sc('tall_pine', .8, 3), sc('nettle', .5, 5), sc('fern', .8, 8)], [sc('mast_pine', .7, 2), sc('floss_blue', .7, 2), sc('dream_poppy', .6, 8)],
          '#4d7a6c', '#6fd0b8', [sp('eider', 12, (3, 5)), sp('drape', 3, 1)], [sp('eider', 12, (3, 5)), sp('drape', 3, 1)], 'mist', amp=16),
    *land('hedge_land', 'The Hedge Gardens', 'hedge_dream', around('maze'), 'quilted_turf', [sc('seam_hedge_row', .9, 3), sc('old_oak', .4), sc('short_grass', .9, 14), sc('lone_bed', .3)], [sc('clipped_hedge', .8, 3), sc('floss_pink', .5), sc('pink_tulip', .7, 8), sc('oxeye_daisy', .7, 8)],
          '#5f8a86', '#7fd08a', [sp('drape', 4, (1, 2)), sp('dust_bunny', 5, (1, 2)), sp('eider', 3, (2, 3))], [sp('mare', 9, 1), sp('drape', 4, (1, 2)), sp('eider', 3, (2, 3))], amp=7),
    *land('mill_meadows', 'The Mill Meadows', 'mill_dream', around('mill'), 'quilted_turf', [sc('washing_line', .6), sc('tall_grass', .9, 12), sc('short_grass', .9, 14), sc('haystack', .3), sc('basket_clump', .3), sc('old_oak', .2)], [sc('washing_line_dream', .6), sc('oxeye_daisy', .9, 12), sc('picnic', .3), sc('parasol_tree', .3)],
          '#6a9a82', '#8fd87a', [sp('crumb', 7, (3, 5)), sp('dust_bunny', 6, (1, 3)), sp('eider', 4, (2, 4))], [sp('crumb', 5, (3, 5)), sp('drape', 3, 1), sp('eider', 5, (2, 4))], amp=6),
    *land('clock_hills', 'The Clock Hills', 'clock_dream', around('belfry'), 'quilted_turf', [sc('fallen_wall', .6), sc('chalk_rock', .7, 2), sc('bare_giant', .15), sc('short_grass', .9, 12), sc('field_lamp', .4)], [sc('chalk_rock', .5), sc('floss_gold', .7, 2), sc('bunting', .25), sc('dream_poppy', .9, 12)],
          '#5f8a86', '#a8d870', [sp('folding_bed', 4, 1), sp('dust_bunny', 6, (1, 3)), sp('linen_moth', 3, 1)], [sp('alarm_clock', 7, (1, 2)), sp('drape', 3, 1)], amp=22, drama=.9),
    *land('pale_wood', 'The Pale Wood', 'pale_dream', around('shut_gate'), 'pine_litter', [sc('bare_giant', .8, 2), sc('under_a_sheet', .5), sc('nettle', .7, 6), sc('lone_bed', .5, 2)], [sc('floss_pink', .9, 3), sc('floss_gold', .3), sc('picnic', .3), sc('pink_tulip', .8, 10)],
          '#5a6e78', '#f0b0d0', [sp('folding_bed', 7, 1), sp('host', 5, 1), sp('yawn', 3, 1)], [sp('host', 8, (1, 2)), sp('mare', 2, 1)], 'mist', amp=12),
    zone('counterpane_dream', 'The Meadows', patch(9), 'sewn_lawn', grass='#7fd08a', scatter=[*SKY_THINGS, sc('floss_pink', .4), sc('oxeye_daisy', .8, 8), sc('clipped_hedge', .3), *CROPS], spawns=[sp('eider', 5, (2, 4)), sp('drape', 4, 1)], **DREAM),
    zone('counterpane', 'The Meadows', None, 'quilted_turf', grass='#5f8a86', scatter=[sc('lone_bed', .3), sc('seam_hedge_row', .5), sc('old_oak', .3), sc('field_lamp', .4), sc('short_grass', .9, 14), *CROPS], spawns=[sp('eider', 5, (2, 4)), sp('dust_bunny', 5, (1, 2)), sp('drape', 3, 1)], particles='fireflies', **AWAKE)]

world('sleeping_kingdom', 'The Dream Kingdom', act=1, subtitle='Every place is there twice: awake and in the dream', arrival='lull', tint=BUTTER,
      gen=gen('hills', base=72, amp=13, rough=.3, scale=130, fluid='water', level=56, stone='chalkstone', deep='chalkstone', edge=1250, mirror=8192),
      sky=sky(day=True, time=22700, fog='#4d4a86', sky='#161d4c', fog_near=135, fog_far=320, stars=True, light=.42, sun=False, moon=44, haze='#f0a271'),
      mirror_sky=sky(day=True, time=12600, fog='#ffc4dc', sky='#7d8ff0', fog_near=135, fog_far=340, stars=True, light=.55, sun=False, clouds=False, aurora=('#ffb0d8', '#a8f0d0', '#ffe39a'), rays=.7, haze='#ffd9b0'), zones=ZONES)

# --- blocks -----------------------------------------------------------------------------------------------------------
block('ticking_plaster', 'Ticking Plaster', 'stripes', ['#d9d3c3', '#6f84a8', '#efe9da'], shape='set')
block('lavender_brick', 'Lavender Brick', 'bricks', ['#8d86a6', '#7a7394', '#a39cb8'], shape='set', hard=2)
block('whitewashed_board', 'Whitewashed Board', 'planks', ['#cfcabd', '#bdb7a8', '#e2ddd0'], shape='set')
block('nightcap_tile', 'Nightcap Tile', 'roof_tiles', ['#34406a', '#2a3458', '#46548a'], shape='set', hard=2)
block('candlewax_stone', 'Candlewax Stone', 'marble', ['#e8dcc0', '#d6c8a8', '#f5ecd6'], shape='set', sound='stone', light=3)
block('chalkstone', 'Chalkstone', 'stone', ['#9aa0a8', '#868d97', '#b2b8be'], shape='set')
block('butter_plaster', 'Butter Plaster', 'plaster', [BUTTER, '#e8c873', '#fbe9b4'], shape='set')
block('tearose_tile', 'Tea-rose Tile', 'roof_tiles', [ROSE, '#cf8d80', '#f0c0b5'], shape='set', hard=2)
block('quilted_turf', 'Quilted Turf', 'grass', ['#5f8a80', '#4d7470', '#80aaa0'], drops='dirt')
block('seam_turf', 'Seam Turf', 'grass', ['#7379aa', '#5f6594', '#969cd0'], drops='dirt')
block('pine_litter', 'Pine Litter', 'moss', ['#4b5a55', '#3b4844', '#66776d'], drops='dirt')
block('sewn_lawn', 'Sewn Lawn', 'grass', [GREEN, '#7aa35a', '#a9cc84'], drops='dirt')
block('seam_hedge', 'Seam Hedge', 'leaves', ['#4a6656', '#3a5145', '#5f7f69'], shape='leaves')
block('dream_hedge', 'Clipped Hedge', 'leaves', ['#7fae5c', '#6a974b', '#9cc678'], shape='leaves')
block('dustwood', 'Dustwood', 'log', ['#8a8078', '#6e655f', '#a39a90'], shape='pillar', hard=2)
block('night_quilt', 'Night Quilt', 'quilt', ['#3a4a7c', '#5d70a8', '#e0b458'], shape='set')
block('tea_quilt', 'Tea Quilt', 'quilt', [LAV, BUTTER, ROSE], shape='set')
block('sheet', 'Hung Sheet', 'cloth', ['#e4dfd2', '#cfc9ba', '#f5f1e8'], hard=.4)
block('nightlight', 'Nightlight', 'lamp', [LAMP, '#fbd68a', '#8a5a2a'], light=15, glow=True)
block('dust_sheet', 'Dust Sheet', 'cloth', ['#d8d2c4', '#bdb7aa', '#ece7db'], hard=.4)
block('nettle', 'Nettle', 'plant', ['#4f7a52', '#6b9a68', '#36553a'], shape='plant', hard=0, step='effect:slowness:1')
block('lavender', 'Lavender', 'flower', ['#8f78bd', '#b7a3cf', '#5f7f5a'], shape='plant', hard=0)
block('dream_vein', 'Dream Vein', 'ore', ['#9aa0a8', '#b79bf0', '#e0b0ff'], ore=('dream_thread', -30, 62, 9), hard=2.4, light=5, glow=True)
block('dream_poppy', 'Dream Poppy', 'flower', ['#ffd84a', '#f3b93a', '#7aa35a'], shape='plant', hard=0, light=3)

# what the dream is made of
block('cloudstuff', 'Firm Cloud', 'plaster', ['#ffffff', '#f7ecf8', '#fff6fb'], sound='wool', hard=.4, bounce=.7, light=4)
block('candyfloss', 'Candyfloss Leaves', 'leaves', ['#ff9fce', '#f57fbb', '#ffd0ea'], shape='leaves', light=6)
block('candyfloss_blue', 'Blue Candyfloss Leaves', 'leaves', ['#8fd8ff', '#6cc0f5', '#d0f2ff'], shape='leaves', light=6)
block('candyfloss_gold', 'Golden Candyfloss Leaves', 'leaves', ['#ffd76a', '#f7bd45', '#fff0b0'], shape='leaves', light=6)
block('moonrock', 'Moon Rock', 'bone', ['#fff4cf', '#f1dfa6', '#ffffff'], shape='set', hard=1.5, light=13, glow=True)
block('feather_fill', 'Pillow Stuffing', 'moss', ['#f4f0e6', '#ded8ca', '#ffffff'], sound='wool', hard=.3, bounce=.4)
block('rose_quilt', 'Rose Quilt', 'quilt', ['#f08fb0', '#ffc4d6', '#fff0c0'], shape='set')
block('sky_quilt', 'Sky Quilt', 'quilt', ['#6fb4ee', '#b5e0ff', '#ffffff'], shape='set')
block('mint_quilt', 'Mint Quilt', 'quilt', ['#7fd1a8', '#c4f2d8', '#fff0c0'], shape='set')
block('plum_quilt', 'Plum Quilt', 'quilt', ['#7a5cc4', '#b79bf0', '#ffd76a'], shape='set')
block('dusty_blue_quilt', 'Dusty Blue Quilt', 'quilt', ['#5c6b8c', '#7d8ba6', '#a8a496'], shape='set')
block('dusty_rose_quilt', 'Dusty Rose Quilt', 'quilt', ['#8a6f7c', '#a58d97', '#b8b0a0'], shape='set')
block('dusty_grey_quilt', 'Dusty Grey Quilt', 'quilt', ['#76767e', '#918f92', '#b0aa9c'], shape='set')

WOOD, SHEET = '#6b5a4c', '#e8e2d4'


def bed(id, name, quilt, hair, skin, wood=WOOD, use=None, awake=False):
    """Two props: head end and foot end, head to the north."""
    frame = lambda z: [B((0, 0, 0), (16, 4, 16), wood, 'wood'), B((0, 0, z), (16, 13 if z == 0 else 9, 2), wood, 'wood'), B((1, 4, 2 if z == 0 else 0), (14, 3, 14), SHEET, 'cloth')]
    head, foot = frame(0) + [B((3, 7, 3), (10, 2, 6), '#f4f0e6', 'cloth')], frame(14)
    if awake: head += [B((1, 7, 12), (14, 2, 4), quilt, 'cloth')]; foot += [B((1, 7, 0), (6, 4, 13), quilt, 'cloth'), B((7, 6, 6), (8, 2, 8), quilt, 'cloth')]
    else:
        head += [B((5, 8, 4), (6, 5, 6), skin, 'skin'), B((4, 8, 3), (8, 6, 3), hair, 'fur'), B((1, 7, 10), (14, 4, 6), quilt, 'cloth'), B((4, 10, 11), (8, 2, 5), quilt, 'cloth')]
        foot += [B((1, 7, 0), (14, 3, 14), quilt, 'cloth'), B((4, 9, 0), (8, 2, 10), quilt, 'cloth'), B((4, 9, 9), (3, 3, 3), quilt, 'cloth'), B((9, 9, 9), (3, 3, 3), quilt, 'cloth')]
    block(id + '_head', name, 'cloth', [quilt, SHEET, wood], shape='prop', sound='wool', use=use, model=head, drops=None)
    block(id + '_foot', name, 'cloth', [quilt, SHEET, wood], shape='prop', sound='wool', use=use, model=foot, drops=None)


bed('sleeper_a', 'Sleeper', '#56719f', '#6d4c33', '#e0b394')
bed('sleeper_b', 'Sleeper', '#a77f8e', '#cfc8bd', '#d9a988')
bed('rumpled', 'Unmade Bed', '#56719f', '#6d4c33', '#e0b394', awake=True)


def prop(id, name, boxes, use=None, **k): block(id, name, 'planks', [WOOD], shape='prop', model=boxes, use=use, **k)


TABLE = [B((1, 0, 1), (2, 10, 2), WOOD, 'wood'), B((13, 0, 1), (2, 10, 2), WOOD, 'wood'), B((1, 0, 13), (2, 10, 2), WOOD, 'wood'), B((13, 0, 13), (2, 10, 2), WOOD, 'wood'), B((0, 10, 0), (16, 2, 16), '#8a7460', 'wood')]
prop('bedside_table', 'Bedside Table', TABLE + [B((2, 5, 2), (12, 5, 12), '#7c6856', 'wood'), B((7, 7, 1), (2, 2, 1), '#d9b25a', 'metal'), B((0, 12, 0), (16, 0.5, 16), '#efe9da', 'cloth')])
prop('thread_peg', 'Thread Peg', [B((6, 0, 6), (4, 13, 4), '#8a7460', 'wood'), B((4, 0, 4), (8, 2, 8), WOOD, 'wood'), B((5, 7, 5), (6, 4, 6), '#f3d98b', 'cloth', glow=True)], light=7)
prop('standing_candle', 'Standing Candle', [B((4, 0, 4), (8, 2, 8), '#c9a24e', 'metal'), B((7, 2, 7), (2, 6, 2), '#c9a24e', 'metal'), B((6, 8, 6), (4, 7, 4), '#f5ecd6', 'plain'), B((7, 15, 7), (2, 1, 2), '#ffd36a', 'glow', glow=True)], light=13)
prop('watch_bell', 'Watch Bell', [B((2, 3, 2), (12, 3, 12), '#c99a3e', 'metal'), B((3, 6, 3), (10, 7, 10), '#d9ad52', 'metal'), B((6, 13, 6), (4, 3, 4), '#6b5a4c', 'wood'), B((6, 1, 6), (4, 3, 4), '#8a6a2a', 'metal')], 'bell', sound='metal')
prop('mantel_clock', 'Mantel Clock', [B((3, 0, 5), (10, 12, 6), WOOD, 'wood'), B((4, 3, 4), (8, 8, 1), '#f4f0e6', 'plain'), B((7, 6, 3), (1, 4, 1), '#2a2a2a', 'plain'), B((8, 6, 3), (3, 1, 1), '#2a2a2a', 'plain')])
IRON, GLINT = '#5a6068', '#ffe9a0'
prop('old_loom', 'Old Loom', [B((0, 0, 1), (2, 14, 14), WOOD, 'wood'), B((14, 0, 1), (2, 14, 14), WOOD, 'wood'), B((2, 11, 2), (12, 2, 2), '#8a7460', 'wood'), B((2, 2, 11), (12, 2, 2), '#8a7460', 'wood'), B((3, 3, 6), (10, 8, 1), '#d8d2c4', 'cloth'), B((6, 5, 4), (1, 7, 2), '#b0b8c0', 'metal', glow=True), B((6, 3, 4), (1, 2, 2), '#7a4a3a', 'wood'), B((7, 9, 3.5), (1, 2, 1), GLINT, 'glow', glow=True)], hard=-1, light=4, drops=None)
LEVER = lambda turn, c: [B((3, 0, 8), (10, 12, 8), '#6b5a4c', 'wood'), B((4, 2, 7), (8, 8, 1), IRON, 'metal'), B((7, 5, 0), (2, 2, 8), '#8a7460', 'wood', turn=('x', turn)), B((6, 4 + (6 if turn > 0 else -3), 0), (4, 4, 4), c, 'glow', glow=True)]
prop('mill_lever', 'Red Lever', LEVER(22.5, '#e8483c'), 'mill_lever', hard=-1, light=9, drops=None)
prop('mill_lever_down', 'Lever', LEVER(-22.5, '#6ab04a'), hard=-1, light=6, drops=None, text='This lever is down already.')
prop('mill_sluice', 'Sluice Gate', [*[B((x, 0, 6), (3, 16, 4), '#6b5a4c', 'wood') for x in (1, 6.5, 12)], B((0, 3, 5), (16, 3, 6), IRON, 'metal'), B((0, 11, 5), (16, 3, 6), IRON, 'metal')], 'mill_sluice', hard=-1, drops=None)
prop('kings_bed', "The King's Bed", [B((0, 0, 0), (16, 6, 16), '#8a6a2a', 'wood'), B((0, 6, 0), (16, 5, 16), '#f4f0e6', 'cloth'), B((1, 11, 1), (14, 2, 14), '#7c5cc4', 'cloth'), B((5, 13, 5), (6, 1, 6), '#ffd76a', 'metal', glow=True)], hard=-1, light=8, drops=None)

# --- things ----- names and texts of what the plan has come from there ------------------------------------------------
item('dream_thread', 'Dream Thread', 'thread', [BUTTER, '#fff3c4', LAV])
item('dreamweave', 'Dream Cloth', 'cloth', ['#3a4a7c', '#7c8fd0', BUTTER])
item('wink', 'Dream Core', 'gem', ['#e8dcc0', '#3a4a7c', '#ffffff'])
item('eider_down', 'Soft Feather', 'feather', ['#f4f0e6', '#d8d2c4', '#ffffff'])
item('old_linen', 'Old Bed Sheet', 'cloth', [LINEN, DUST, '#efe9da'])
item('silver_thread', 'Silver Thread', 'thread', ['#c9c6cc', '#e8e6ec', '#9a98a4'])
item('moth_dust', 'Moth Powder', 'dust', ['#b9ad98', '#d9cfbb', '#8f8470'])
item('black_horsehair', 'Black Horse Hair', 'thread', ['#1f1d28', '#3a3748', '#0f0e14'])
item('bed_spring', 'Strong Spring', 'coin', ['#c99a3e', '#e8c36a', '#8a6a2a'])
item('bell_clapper', 'Bell Hammer', 'tooth', ['#8a6a2a', '#c99a3e', '#5c4a3c'])
item('dream_lantern', 'Dream Lantern', 'lamp', [BUTTER, '#c9a24e', '#fff3c4'], kind='tool', use='lantern', stack=1)
food('lavender_milk', 'Lavender Milk', 'bottle', ['#d9cfe8', '#ffffff', LAV], hunger=4, sat=.8, effects=[('regeneration', 300, 0)])

import sleeping_kingdom_gear  # noqa: E402,F401
accessory('eider_feather', 'Feather Charm', 'feather', ['#ffffff', LINEN, BUTTER], effect='eider_feather', text='You land softly from any height.')
import sleeping_kingdom_extra  # noqa: E402,F401

for out, n, *of in (('night_quilt', 4, 'blue_wool*3', 'dream_thread*1'), ('tea_quilt', 4, 'yellow_wool*3', 'dream_thread*1'), ('ticking_plaster', 8, 'white_terracotta*4', 'blue_dye*1'), ('butter_plaster', 8, 'white_terracotta*4', 'yellow_dye*1'), ('whitewashed_board', 8, 'oak_planks*8', 'bone_meal*1'),
                    ('nightcap_tile', 8, 'chalkstone*4', 'blue_dye*1'), ('tearose_tile', 8, 'chalkstone*4', 'pink_dye*1'), ('nightlight', 2, 'candle*2', 'glass*1')): recipe(out, n, *of)

# --- creatures --------------------------------------------------------------------------------------------------------
BLACK = '#2b2a35'


def pair(name, x, y, z, boxes, role):
    """A right and a left part, mirrored. boxes: corner and size for the right side (x grows outwards)."""
    side = lambda s: [B(((c[0] if s > 0 else -c[0] - d[0]), c[1], c[2]), d, *rest) for c, d, *rest in boxes]
    return [P(name + '_r', (x, y, z), side(1), role=role), P(name + '_l', (-x, y, z), side(-1), role=role)]


mob('host', 'Ghost', hits=5, speed=.95, voice='cloth', gesture='grab', text='Step out of the ring that appears under you.',
    body=[P('body', (0, 18, 0), [B((-5, 0, -3), (10, 15, 6), '#a9b8d6', 'cloth'), B((-2, 1, -4), (4, 13, 1), '#f4f0e6', 'cloth'), B((-2, 12, -5), (4, 2, 1), '#5c6b94'), B((-5, -8, 2), (4, 8, 1), '#a9b8d6', 'cloth'), B((1, -8, 2), (4, 8, 1), '#a9b8d6', 'cloth')]),
          P('head', (0, 33, 0), [B((-4, 0, -4), (8, 10, 8), '#eef2ff'), B((-5, 7, -4), (10, 4, 9), '#c4cfe8', 'fur')], role='head'), *pair('leg', 2.5, 18, 0, [((-2, -18, -2), (4, 18, 4), '#8c9cc0', 'cloth')], 'leg'),
          P('tray_arm', (6, 30, 0), [B((0, -3, -11), (3, 4, 13), '#a9b8d6', 'cloth'), B((0, -3, -14), (3, 3, 3), '#f4f0e6')]), P('tray', (7, 31, -14), [B((-7, 0, -7), (14, 1, 14), '#d9d6de', 'metal'), B((-5, 1, -4), (4, 3, 4), '#ffffff'), B((1, 1, 0), (5, 5, 5), LAV, 'spots'), B((2, 6, 1), (3, 1, 3), '#c9a24e'), B((2, 1, -5), (3, 2, 3), BUTTER)], role='bob'),
          P('arm', (-6.5, 31, 0), [B((-1.5, -14, -2), (3, 14, 4), '#a9b8d6', 'cloth'), B((-1.5, -16, -2), (3, 2, 4), '#f4f0e6')], role='arm')],
    attacks=[atk('custom', hook='seat', windup=26, cooldown=110, range=7, power=.6, tell='SIT DOWN', color=LAV), atk('melee', windup=16, cooldown=36, range=3, tell='BOO')])
mob('drape', 'Drape', hits=4, speed=1.05, move='float', voice='cloth', gesture='grab', drops=[('old_linen', 1, 2, 1)], traits=['ambush'], text="There when you're awake and in the dream. Step back when it lifts its arms.",
    body=[P('body', (0, 0, 0), [B((-5, 6, -5), (10, 20, 10), LINEN, 'cloth'), B((-7, 0, -6), (14, 8, 12), '#cfc9ba', 'cloth'), B((-4, 25, -4), (8, 3, 8), '#e4dfd2', 'cloth'), B((-3, 18, -6), (2, 4, 1), '#5c5850'), B((1, 18, -6), (2, 4, 1), '#5c5850')], role='sway'),
          *pair('arm', 5, 20, 0, [((0, -12, -3), (3, 13, 6), '#cfc9ba', 'cloth')], 'arm')],
    attacks=[atk('grab', windup=22, cooldown=100, range=4, tell='FLUMP', ticks=30, power=.7, effect='slowness:2:2'), atk('melee', windup=14, cooldown=34, range=2.6)])
mob('linen_moth', 'Linen Moth', hits=3, hurts='light', speed=1.15, move='fly', voice='wing', drops=[('moth_dust', 1, 2, 1)], traits=['blanks', 'pack'], text='A big moth. It is only there while you are awake.',
    body=[P('body', (0, 10, 0), [B((-3, -3, -5), (6, 6, 11), '#cfc6b4', 'fur'), B((-2, -2, 6), (4, 4, 5), '#a99e88', 'stripes')]), P('head', (0, 11, -5), [B((-3, -3, -4), (6, 5, 4), '#e0d8c6', 'fur'), B((-4, -1, -5), (2, 3, 2), LAMP, glow=True), B((2, -1, -5), (2, 3, 2), LAMP, glow=True), B((-3, 2, -6), (1, 5, 1), '#8f8470'), B((2, 2, -6), (1, 5, 1), '#8f8470')], role='head'),
          *pair('wing', 3, 12, 0, [((0, 0, -7), (15, 1, 9), '#b9ad98', 'cloth'), ((0, 0, 2), (10, 1, 7), '#a0937c', 'cloth'), ((9, 0.2, -5), (4, 1, 4), '#5c5140', 'spots')], 'wing')],
    attacks=[atk('charge', windup=16, cooldown=60, range=9, speed=1.0, length=9, tell='FFFT'), atk('melee', windup=14, cooldown=40, range=2)])
mob('folding_bed', 'Folding Bed', hits=6, hurts='normal', speed=.75, move='hop', voice='metal', gesture='shell', traits=['ambush', 'stuck_after_charge'], text='A bed that bites. Real beds have a dent in the pillow.',
    body=[P('body', (0, 6, 0), [B((-8, -2, 0), (16, 3, 16), '#4a4a55', 'metal'), B((-7, 1, 0), (14, 4, 15), '#f4f0e6', 'cloth'), B((-5, 5, 8), (10, 3, 6), '#ffffff', 'cloth'), B((-8, -2, 15), (16, 16, 2), '#4a4a55', 'metal'), B((-8, -6, 12), (2, 4, 2), '#4a4a55', 'metal'), B((6, -6, 12), (2, 4, 2), '#4a4a55', 'metal')]),
          P('jaw', (0, 6, 0), [B((-8, -2, -16), (16, 3, 16), '#4a4a55', 'metal'), B((-7, 1, -15), (14, 4, 15), '#56719f', 'cloth'), B((-8, -2, -17), (16, 9, 2), '#4a4a55', 'metal'), B((-8, -6, -14), (2, 4, 2), '#4a4a55', 'metal'), B((6, -6, -14), (2, 4, 2), '#4a4a55', 'metal')] + [B((x, 5, -13), (1, 3, 1), '#d9ad52', 'metal') for x in (-6, -3, 0, 3, 5)], role='jaw')],
    attacks=[atk('leap', windup=26, cooldown=80, range=8, radius=3, tell='SPROING'), atk('melee', windup=18, cooldown=44, range=3, tell='SNAP')])
mob('mare', 'Mare', hits=6, hurts='heavy', speed=1.2, voice='horse', gesture='charge', size=1.15, drops=[('black_horsehair', 1, 2, 1)], text='Only in the dream. When it vanishes, hoof prints circle you. Run when they stop.',
    body=[P('body', (0, 20, 0), [B((-5, -5, -11), (10, 11, 22), '#17161d', 'fur'), B((-1, 6, -12), (2, 4, 12), '#2f2c3d', 'fur')]), P('neck', (0, 24, -10), [B((-3, -3, -5), (6, 14, 7), '#17161d', 'fur'), B((-1, 0, 2), (2, 13, 2), '#2f2c3d', 'fur')], role='head'),
          P('head', (0, 34, -12), [B((-3, -3, -9), (6, 6, 11), '#1f1d28', 'fur'), B((-4, 0, -4), (1, 2, 2), '#e8e6ff', glow=True), B((3, 0, -4), (1, 2, 2), '#e8e6ff', glow=True), B((-3, 3, 0), (2, 3, 1), '#17161d'), B((1, 3, 0), (2, 3, 1), '#17161d')], role='head'),
          P('tail', (0, 23, 11), [B((-1, -14, 0), (3, 15, 3), '#2f2c3d', 'fur')], role='tail')] + [P(f'leg_{n}', (x, 16, z), [B((-1.5, -7, -1.5), (3, 8, 3), '#17161d', 'fur'), B((-2, -8, -2.5), (4, 3, 4), '#2f2c3d'), B((-1, -13, 0), (2, 6, 2), '#17161d', 'fur'), B((-2, -13, -1), (4, 2, 4), '#2f2c3d'), B((-1.5, -16, -2), (3, 3, 4), '#0f0e14')], role='leg') for n, x, z in (('fr', 3, -8), ('fl', -3, -8), ('br', 3, 8), ('bl', -3, 8))],
    attacks=[atk('custom', hook='cross', windup=20, cooldown=180, range=16, power=1.1, tell='clip clop', color='#8f8ad0'), atk('melee', windup=16, cooldown=40, range=3)])
mob('yawn', 'Yawn', hits=3, hurts='light', speed=.7, move='float', voice='paper', text='It puts you to sleep. Look away when it breathes in.',
    body=[P('body', (0, 14, 0), [B((-6, 5, -2), (12, 3, 4), '#f4f0e6', 'chalk'), B((-6, -8, -2), (12, 3, 4), '#f4f0e6', 'chalk'), B((-8, -6, -2), (3, 12, 4), '#f4f0e6', 'chalk'), B((5, -6, -2), (3, 12, 4), '#f4f0e6', 'chalk'), B((-5, -5, 0), (10, 10, 1), '#14131a'), B((-3, 3, -1), (2, 2, 2), '#ffffff'), B((1, 3, -1), (2, 2, 2), '#ffffff')], role='bob'), P('jaw', (0, 9, 0), [B((-3, 0, -3), (6, 2, 3), ROSE)], role='jaw')],
    attacks=[atk('custom', hook='yawn', windup=34, cooldown=110, range=14, tell='haaaaAAAH', color='#f4f0e6', power=.3), atk('melee', windup=14, cooldown=40, range=2)])
mob('crumb', 'Crumb', hits=1, hurts='light', speed=1.25, move='hop', size=.8, voice='paper', traits=['pack'], text='One is nothing. It is never one.',
    body=[P('body', (0, 3, 0), [B((-3, -3, -3), (6, 5, 6), '#c98a4a', 'spots'), B((-1, 2, -2), (3, 2, 3), '#e0ae6a', 'spots'), B((-2, 0, -4), (1, 1, 1), '#2a1f14'), B((1, 0, -4), (1, 1, 1), '#2a1f14')], role='bob'), *pair('leg', 2, 1, 0, [((0, -1, -1), (2, 1, 2), '#8a5a2a')], 'leg')],
    attacks=[atk('melee', windup=14, cooldown=26, range=1.6)])
mob('dust_bunny', 'Dust Bunny', hits=3, hurts='light', speed=1.2, move='hop', voice='paper', traits=['splits:crumb:2', 'pack'], text='It falls apart into Crumbs when you beat it.',
    body=[P('body', (0, 5, 0), [B((-5, -5, -5), (10, 9, 11), '#8f8b8a', 'fur'), B((-4, 3, -3), (8, 3, 7), '#a39f9c', 'fur'), B((-6, -4, -2), (12, 5, 5), '#a39f9c', 'fur')], role='bob'), P('head', (0, 9, -4), [B((-4, -3, -5), (8, 7, 6), '#9a9694', 'fur'), B((-3, 0, -6), (2, 2, 1), '#ffd36a', glow=True), B((1, 0, -6), (2, 2, 1), '#ffd36a', glow=True), B((-1, -2, -6), (2, 1, 1), '#5c5850')], role='head'), *pair('ear', 1, 13, -5, [((0, 0, -1), (3, 10, 2), '#b3aeaa', 'fur')], 'ear')],
    attacks=[atk('leap', windup=20, cooldown=60, range=7, radius=2, tell='ah — ah —', power=.8), atk('zone', windup=22, cooldown=130, range=4, radius=3, ticks=70, look='white_ash', tell='CHOO', color='#b3aeaa', effect='slowness:2:1', power=.35)])
mob('alarm_clock', 'Alarm Clock', hits=4, speed=1.35, voice='metal', gesture='charge', traits=['explodes'], text='It rings, and then it bursts. Beat it quickly or run.',
    body=[P('body', (0, 14, 0), [B((-7, -8, -3), (14, 14, 6), '#e8483c', 'metal'), B((-6, -7, -4), (12, 12, 1), '#fffaf0', 'plain'), B((-1, -1, -5), (1, 5, 1), '#14131a'), B((-1, -1, -5), (4, 1, 1), '#14131a'), B((-4, 1, -5), (2, 2, 1), '#14131a'), B((2, 1, -5), (2, 2, 1), '#14131a'), B((-3, -5, -5), (6, 1, 1), '#e8483c')], role='sway'), P('bell_r', (4, 21, 0), [B((-3, 0, -3), (6, 4, 6), '#ffd76a', 'metal')], role='bob'), P('bell_l', (-4, 21, 0), [B((-3, 0, -3), (6, 4, 6), '#ffd76a', 'metal')], role='bob'), P('hammer', (0, 20, 0), [B((-1, 0, -1), (2, 6, 2), '#5a6068', 'metal'), B((-2, 5, -1), (4, 2, 2), '#5a6068', 'metal')], role='sway'), *pair('leg', 4, 7, 0, [((-1, -7, -1), (3, 7, 3), '#c9a24e', 'metal'), ((-1, -7, -3), (3, 2, 3), '#c9a24e', 'metal')], 'leg')],
    attacks=[atk('custom', hook='ring_ring', windup=30, cooldown=130, range=9, power=.7, tell='RRRRING', color='#ffd76a'), atk('melee', windup=14, cooldown=34, range=2.4, tell='tick')])
mob('big_teddy', 'Giant Teddy', hits=9, hurts='heavy', speed=.8, voice='bear', gesture='grab', size=1.7, text='It wants a hug. Its hugs hurt.',
    body=[P('body', (0, 8, 0), [B((-7, -3, -5), (14, 15, 11), '#c08a4e', 'fur'), B((-5, -1, -6), (10, 10, 1), '#e8c890', 'fur'), B((-1, 4, -7), (2, 2, 1), '#8a4a3a', 'cloth')]), P('head', (0, 20, 0), [B((-6, 0, -5), (12, 11, 10), '#c08a4e', 'fur'), B((-3, 1, -8), (6, 5, 3), '#e8c890', 'fur'), B((-1, 4, -9), (2, 2, 1), '#14131a'), B((-4, 6, -6), (2, 2, 1), '#14131a'), B((2, 6, -6), (2, 2, 1), '#14131a'), B((-8, 9, -2), (4, 5, 3), '#c08a4e', 'fur'), B((4, 9, -2), (4, 5, 3), '#c08a4e', 'fur')], role='head'), *pair('arm', 7, 18, 0, [((0, -10, -3), (5, 12, 6), '#a87440', 'fur')], 'arm'), *pair('leg', 4, 6, 0, [((-3, -6, -4), (6, 7, 8), '#a87440', 'fur')], 'leg')],
    attacks=[atk('grab', windup=26, cooldown=110, range=4, ticks=36, power=1.1, tell='HUG', color='#ffb0c0'), atk('slam', windup=26, cooldown=80, range=5, radius=5, tell='SIT'), atk('melee', windup=18, cooldown=40, range=3.4)])
mob('eider', 'Eider', mood='shy', hits=2, voice='duck', speed=.8, drops=[('raw_eider', 2, 3, 1), ('eider_down', 1, 2, 1)], text='A fat duck. Drops Raw Eider and Soft Feathers.',
    body=[P('body', (0, 4, 0), [B((-5, 0, -7), (10, 8, 14), '#f4f0e6', 'feathers'), B((-4, 1, 6), (8, 5, 4), BLACK, 'feathers'), B((-4, -1, -5), (8, 2, 10), BLACK, 'feathers')]), P('head', (0, 11, -6), [B((-3, 0, -3), (6, 6, 6), '#f4f0e6', 'feathers'), B((-3, 5, -3), (6, 2, 6), BLACK, 'feathers'), B((-2, 1, -7), (4, 2, 4), '#a9a06a'), B((-4, 2, -2), (1, 2, 1), '#14131a'), B((3, 2, -2), (1, 2, 1), '#14131a')], role='head'),
          *pair('wing', 5, 11, -1, [((0, -6, -4), (1, 6, 10), '#e4dfd2', 'feathers')], 'wing'), *pair('leg', 2, 4, 0, [((-1, -4, -1), (2, 4, 2), '#8a8a4a'), ((-1, -4, -4), (3, 1, 4), '#8a8a4a')], 'leg')])
mob('night_light', 'Night Lamp', move='float', speed=.8, hits=4, hurts='light', voice='glass', text='A lamp that shoots light. Keep moving.',
    body=[P('body', (0, 0, 0), [B((-6, 0, -6), (12, 3, 12), '#c9a24e', 'metal'), B((-2, 3, -2), (4, 8, 4), '#c9a24e', 'metal')]), P('moon', (0, 20, 0), [B((-8, -8, -3), (6, 16, 6), '#fff2c0', glow=True), B((-3, 5, -3), (9, 4, 6), '#fff2c0', glow=True), B((-3, -9, -3), (9, 4, 6), '#fff2c0', glow=True), B((-3, -2, -4), (3, 1, 1), '#3a4a7c')], role='bob')],
    attacks=[atk('shoot', windup=22, cooldown=70, range=14, count=3, spread=24, look='nightlight', tell='BLINK', color='#fff2c0', power=.7), atk('melee', windup=16, cooldown=40, range=2.4)])

# --- bosses. What they drop stands in the plan, their tricks are in worlds/SleepingKingdom.java -------------------------
miniboss('commodores_pike', 'The Giant Pike', tip='Dodge its charge, then hit it while it is stuck.', title='It ate the lunch, the hook and half of the rod', hurts='heavy', move='float', speed=1.2, voice='fish', arena=20, size=1.5, text='A pike as long as a barge.',
         body=[P('body', (0, 12, 0), [B((-6, -6, -18), (12, 13, 34), '#6b8a5f', 'scales'), B((-5, -7, -16), (10, 2, 30), '#d9cf98', 'scales'), B((-1, 7, 2), (2, 6, 12), '#8a5a3a', 'cloth')]),
               P('head', (0, 13, -18), [B((-5, -1, -16), (10, 7, 16), '#7a9a6c', 'scales'), B((-6, 3, -8), (1, 3, 3), BUTTER, glow=True), B((5, 3, -8), (1, 3, 3), BUTTER, glow=True)] + [B((x, -3, -15 + i * 3), (1, 2, 1), '#ffffff') for x in (-5, 4) for i in range(5)], role='head'),
               P('jaw', (0, 11, -18), [B((-4, -4, -14), (8, 4, 14), '#d9cf98', 'scales')], role='jaw'), P('tail', (0, 12, 16), [B((-4, -4, 0), (8, 8, 10), '#6b8a5f', 'scales'), B((-1, -10, 9), (2, 20, 10), '#8a5a3a', 'cloth')], role='tail'), *pair('wing', 6, 8, -6, [((0, -1, 0), (8, 1, 7), '#8a5a3a', 'cloth')], 'wing')],
         music='miniboss', encore=[atk('beam', windup=26, cooldown=120, range=16, length=16, sweep=110, ticks=36, tell='WATER JET', color='#7fb6d6'), atk('rain', windup=22, cooldown=110, range=20, count=9, radius=9, look='water', tell='SPLASH', color='#7fb6d6', power=.8)],
     phases=[phase(1, [atk('charge', windup=26, cooldown=70, range=18, speed=1.4, length=16, tell='GLOOP'), atk('cone', windup=24, cooldown=80, range=9, angle=70, tell='SPLOSH', color='#7fb6d6')], traits=['stuck_after_charge']),
                 phase(.4, [atk('leap', windup=28, cooldown=70, range=14, radius=5, tell='JUMP'), atk('charge', windup=25, cooldown=55, range=18, speed=1.6, length=18, tell='GLOOP')], traits=['stuck_after_charge'])])

miniboss('knocker_up', 'The Clock Keeper', tip='Jump over the rings of light from his bell, then hit him.', title='He wakes everybody up', hits=60, speed=.85, voice='wood', arena=17, size=2.0, box=(1.6, 6.8), start='Four o\'clock! Everybody up!', end='At last. I was so tired.', text='As thin as his ladder and as tall as a house.',
     body=[P('body', (0, 26, 0), [B((-5, 0, -3), (10, 20, 7), '#3a4a7c', 'cloth'), B((-6, -10, -4), (12, 12, 9), '#2f3b64', 'cloth'), B((-6, 15, -4), (12, 4, 9), '#c9a24e', 'cloth'), B((-3, 5, -4), (6, 6, 1), '#fffaf0', 'plain'), B((0, 8, -5), (1, 3, 1), '#14131a'), B((0, 8, -5), (2, 1, 1), '#14131a')]),
           P('head', (0, 46, 0), [B((-5, 0, -5), (10, 11, 10), '#4a4038', 'wood'), B((-4, 1, -6), (4, 4, 1), '#14131a', 'glass'), B((1, 1, -6), (4, 4, 1), '#ffd36a', glow=True), B((-4, 6, -6), (4, 4, 1), '#ffd36a', glow=True), B((1, 6, -6), (4, 4, 1), '#14131a', 'glass'), B((-6, 11, -7), (12, 3, 13), '#5c5140', 'cloth'), B((-5, 10, -9), (10, 1, 4), '#4a4132', 'cloth')], role='head'),
           *pair('leg', 3, 26, 0, [((-2, -26, -2), (4, 26, 4), '#23201d', 'cloth'), ((-2, -26, -5), (4, 3, 4), '#14131a')], 'leg'), P('arm_l', (-6, 42, 0), [B((-3, -22, -2), (3, 23, 4), '#3a4a7c', 'cloth'), B((-3, -25, -2), (3, 4, 4), '#cdbfb6', 'skin'), B((-6, -34, -5), (9, 9, 9), '#ffd76a', 'metal')], role='arm'),
           P('arm_r', (6, 42, 0), [B((0, -16, -2), (3, 17, 4), '#3a4a7c', 'cloth'), B((0, -19, -3), (3, 4, 5), '#cdbfb6', 'skin'), B((1, -30, -4), (2, 30, 2), WOOD, 'wood'), B((-2, -34, -7), (8, 5, 8), '#5a6068', 'metal')], role='arm')],
     music='miniboss', encore=[atk('rain', windup=24, cooldown=120, range=24, count=10, radius=11, look='watch_bell', tell='BELLS!', color='#ffe2a0', power=.9)],
     phases=[phase(1, [atk('custom', hook='rings', windup=34, cooldown=130, range=24, tell='DONG', color='#ffe2a0', power=.6), atk('melee', windup=20, cooldown=44, range=5, arc=140), atk('cone', windup=24, cooldown=80, range=12, angle=50, tell='SCRAPE', power=.7)]),
             phase(.5, [atk('custom', hook='rings', windup=28, cooldown=100, range=24, tell='DONG DONG', color='#ffe2a0', power=.6), atk('melee', windup=20, cooldown=40, range=5, arc=140), atk('slam', windup=26, cooldown=90, range=6, radius=6, tell='BONK')], say='Louder!')])


def ghosts(apart):
    """Nine people in a row, bent like a snake, hand on shoulder. In the dream they stand apart. One cannot see through them, but they glow."""
    out = []
    for i in range(9):
        a = -1.15 + i * .29; x, z = math.sin(a) * 58, (1 - math.cos(a)) * 58 - 10 + (i % 2) * 3; tall = (0, -2, 1, -5, 0, 2, -6, 1, 0)[i]; coat = ('#b8c4dc', '#9fb0cc', '#c8d0e4')[i % 3]
        if apart: x, z = x * 1.25, z + (-14 if i % 2 else 12)
        out += [P(f'b{i}', (x, 8 + tall, z), [B((-4, -8, -2), (8, 20, 5), coat, 'cloth'), B((-5, 7, -3), (10, 6, 7), '#dfe6f4', 'cloth')] + ([] if apart else [B((3, 9, -3), (9, 3, 3), coat, 'cloth')]), role='bob' if apart else 'sway'),
                P(f'h{i}', (x, 21 + tall, z), [B((-3, 0, -3), (7, 7, 7), '#e8eefc', 'face:sleepy' if apart else 'face:angry'), B((-4, 5, -4), (9, 4, 9), ('#7a88a8', '#94a2c0', '#6a789a')[i % 3], 'fur')], role='head')]
    return out


miniboss('long_queue', 'The Ghost Crowd', tip="Can't be hurt while they link arms. Step into the dream and hit them there.", title='Nine ghosts who let nobody in', hits=60, speed=.8, voice='crowd', arena=20, box=(4.2, 2.0), start='Nobody comes in here!', end='Can we go home now?', text='Nine ghosts in one row.',
     body=[*ghosts(False), P('lantern', (-52, 22, 22), [B((-3, -8, -3), (6, 8, 6), '#ffd36a', glow=True), B((-4, 0, -4), (8, 2, 8), '#5a5148', 'metal'), B((-1, 2, -1), (2, 5, 2), '#5a5148', 'metal')], role='bob')],
     music='miniboss', encore=[atk('shoot', windup=24, cooldown=110, range=20, look='nightlight', count=12, spread=170, tell='CATCH', power=.6)],
     phases=[phase(1, [atk('custom', hook='link', windup=30, cooldown=240, range=30, tell='ARMS LINKED', color='#ffffff'), atk('custom', hook='shuffle', windup=34, cooldown=130, range=16, tell='STAMP STAMP', color='#c9c6cc'), atk('melee', windup=18, cooldown=40, range=5, arc=120), atk('lines', windup=28, cooldown=80, range=16, count=2, length=16, width=2, tell='PUSH', color='#ffd36a')]),
             phase(.5, [atk('custom', hook='link', windup=26, cooldown=200, range=30, tell='ARMS LINKED', color='#ffffff'), atk('custom', hook='shuffle', windup=30, cooldown=110, range=16, tell='STAMP STAMP', color='#c9c6cc'), atk('charge', windup=34, cooldown=100, range=16, speed=1.1, length=14, tell='ALL TOGETHER'), atk('lines', windup=28, cooldown=60, range=16, count=3, length=16, width=2, tell='PUSH', color='#ffd36a')], say='Hold on tight!')])
mob('crowd_apart', 'The Ghost Crowd', mood='calm', move='still', hits=400, voice='crowd', size=1.0, box=(4.6, 2.2), text='In the dream they stand apart. Hit them.', body=ghosts(True))

KING = [P('cap', (0, 31, 0), [B((-5, 0, -5), (10, 3, 10), '#c9a24e', 'metal'), B((-4, 3, -4), (8, 4, 8), '#3a4a7c', 'cloth'), B((2, 5, 1), (6, 3, 5), '#3a4a7c', 'cloth'), B((7, 2, 2), (3, 3, 3), '#f4f0e6', 'fur')], role='head')]
boss('osbert', 'The Sleepless King', tip="Can't be hurt while awake. When he yawns, step into the dream and hit him. He sleeps for 5 seconds.", title='He has not slept for two hundred years', hits=150, speed=.95, voice='person', arena=22, size=1.9, start='WHO MAKES ALL THAT NOISE?', end='Oh. That is soft ...', text='A very tired, very angry king in a dressing gown.',
     body=person('#e2b89a', '#cfc8bd', '#7a3b46', '#d8d2c4', style='robe', hair_style='beard', age='adult', extra=[*KING, P('snuffer', (8, 18, -5), [B((-1, -16, -1), (2, 34, 2), '#c9a24e', 'metal'), B((-2, 17, -5), (4, 4, 5), '#8a6a2a', 'metal')], role='sway')]),
     music='boss_sleeping_kingdom', encore=[atk('safe', windup=44, cooldown=260, range=24, gaps=3, radius=20, tell='LIGHTS OUT', color='#3a4a7c', power=1.1), atk('beam', windup=26, cooldown=130, range=14, length=15, sweep=200, ticks=34, tell='QUIET', color='#ffe2a0', power=.9)],
     phases=[phase(1, [atk('custom', hook='big_yawn', windup=40, cooldown=170, range=40, tell='HAAAAAH', color='#b7a3cf', power=.5), atk('melee', windup=20, cooldown=40, range=5, arc=160, tell='SWISH'), atk('cone', windup=28, cooldown=100, range=11, angle=60, tell='PILLOW', color='#f4f0e6', power=.8)]),
             phase(.6, [atk('custom', hook='big_yawn', windup=38, cooldown=160, range=40, tell='HAAAAAH', color='#b7a3cf', power=.5), atk('melee', windup=20, cooldown=40, range=5, arc=160, tell='SWISH'), atk('slam', windup=28, cooldown=80, range=7, radius=7, tell='STAMP'), atk('push', windup=26, cooldown=110, range=8, radius=7, tell='GO AWAY')], say='I only want to sleep!'),
             phase(.3, [atk('custom', hook='big_yawn', windup=34, cooldown=150, range=40, tell='HAAAAAH', color='#b7a3cf', power=.5), atk('leap', windup=28, cooldown=90, range=14, radius=5, tell='JUMP ON THE BED'), atk('slam', windup=26, cooldown=70, range=7, radius=7, rings=2, tell='STAMP'), atk('melee', windup=18, cooldown=36, range=5, arc=160, tell='SWISH')], say='So ... tired ...')])
mob('king_asleep', 'The Sleepless King, asleep', mood='calm', move='still', hits=400, voice='person', size=1.9, box=(1.4, 1.6), text='He sleeps for five seconds. Hit him.', body=person('#e2b89a', '#cfc8bd', '#7a3b46', '#d8d2c4', style='robe', hair_style='beard', age='adult', face='sleepy', extra=[*KING, P('blanket', (0, 4, 0), [B((-8, 0, -6), (16, 12, 13), '#7c5cc4', 'cloth'), B((-9, 11, -7), (18, 3, 15), '#fff0c0', 'cloth')], role='bob')]))

import sleeping_kingdom_builds  # noqa: E402,F401
import sleeping_kingdom_people  # noqa: E402,F401
