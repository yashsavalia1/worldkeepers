"""The Workshop: world, blocks, creatures, bosses. Items and recipes come from the plan through tools/bridge.py."""
from wk import *
from workshop_builds import PINE, CHALK, BLUE, MOSS, IRON, FORGE, PAPER, LINE, INK, BRASS, COPPER, DARK, wire, TAG, EYES, nearly


CROPS = [sc('farmersdelight:wild_potatoes', .2, 4), sc('farmersdelight:wild_tomatoes', .2, 4), sc('minecraft:sweet_berry_bush[age=3]', .2, 4)]  # what grows wild here, the same three as in FOOD of design/coins.py
world('workshop', 'The Workshop', 0, subtitle='Islands in the sky', tint=PINE, arrival='home',
      gen=gen('islands', base=100, amp=26, rough=.6, scale=64, stone='chalk_rock', deep='stone', edge=1400),
      sky=sky(day=True, fog='#f1e7d2', sky='#a9c8da', light=.28, sun=True, fog_near=260, fog_far=900),
      zones=[
          zone('home', 'The Workshop House', ring(0, 118), 'grass_block', 'dirt', amp=0, grass='#8fae5a', water='#5aa9d6', particles='white_ash', sound='wind', scatter=CROPS, spawns=[sp('doughling', 6, (2, 4))]),
          zone('paper_islands', 'The Paper Islands', patch(.43), 'paper_turf', 'chalk_rock', amp=20, grass='#e8e2d0', water='#a9c4dc', particles='white_ash', sound='wind',
               scatter=[sc('drawn_tree', .5), sc('paper_grass', .9, 14), sc('ink_puddle', .25)],
               spawns=[sp('thumbnail', 10, (2, 4)), sp('inkling', 7, (1, 3)), sp('blunt', 6, (1, 2))]),
          zone('rope_islands', 'The Rope Islands', patch(.5), 'moss_brick', 'stone', amp=30, base=94, grass='#7f8f55',
               scatter=[sc('scaffold_bit', .5), sc('spool', .35), sc('glue_barrel', .3), sc('hanging_lamp_post', .3), sc('cupmoss', .6, 5), sc('ladder_beans', .7, 5), sc('bean_pole', .4)],
               spawns=[sp('gluepot', 9, (1, 2)), sp('kiln_mite', 8, (1, 2)), sp('snapline', 7, (1, 3))]),
          zone('pine_islands', 'The Pine Islands', None, 'grass_block', 'dirt', amp=22, grass='#86a857', water='#5aa9d6', particles='spore_blossom_air',
               scatter=[sc('workshop_pine', .9, 3), sc('big_shaving', .15), sc('stump_table', .2), sc('plank_pile', .3), sc('raincress', .8, 8), sc('cupmoss', .7, 6), sc('short_grass', .9, 20), *CROPS],
               spawns=[sp('sawhorse', 8, (2, 3)), sp('trestle', 8, (1, 2)), sp('front_half', 6, (1, 2)), sp('back_half', 6, (1, 2)), sp('doughling', 6, (2, 4))]),
      ])

# --- palette ----------------------------------------------------------------------------------------------------------
block('pine_board', 'Pine Board', 'planks', [PINE, '#c49f63', '#e8cd9b'], shape='set', hard=1.2)
block('pine_heartwood', 'Pine Log', 'log', ['#c08c4e', '#e3c48c', '#8f6233'])
block('chalk_plaster', 'Chalked Plaster', 'plaster', [CHALK, '#dcd6c8', '#b9c9d8'], shape='set', hard=1)
block('blueprint_tile', 'Blueprint Tile', 'blueprint', [BLUE, '#9cc4ea', '#244a72'], shape='set', hard=1, sound='paper')
block('drawn_board', 'Drawn Wall', 'blueprint', ['#e9e3d2', '#7fb0dd', '#cfd9df'], shape='set', hard=.8, light=3, sound='paper')
block('chalk_step', 'Chalk Step', 'chalk', ['#fbfaf6', '#cfdcea', '#e4ebf0'], shape='set', hard=.6, light=6, sound='paper')
block('riveted_beam', 'Riveted Beam', 'plate', [IRON, '#6b7078', '#2f3237'], shape='pillar', hard=2.5, sound='metal')
block('patched_copper', 'Patched Copper', 'metal', [COPPER, '#d98b5a', '#5f8f7c'], shape='set', hard=2, sound='copper')
block('sawdust', 'Sawdust Floor', 'sand', ['#dcc08d', '#c9a86d', '#efdcb2'], hard=.5, sound='sand')
block('skylight', 'Paned Skylight', 'glass', ['#cfe6f2', '#4b4f55'], hard=.4)
block('moss_brick', 'Moss Brick', 'bricks', ['#8b8d80', '#6e8b4a', '#6c6e66'], shape='set')
block('shingle', 'Workshop Shingle', 'roof_tiles', ['#7f4a34', '#96593d', '#5f3527'], shape='set')
block('chalk_rock', 'White Rock', 'chalk', ['#e2dccb', '#d2cab6', '#f2eee2'], hard=1.2)
block('paper_turf', 'Paper Turf', 'paper', [PAPER, '#d8d0ba', '#b9cbd9'], hard=.6)
block('drawers', 'Wall of Drawers', 'planks', [PINE], shape='prop', sound='wood', tool='axe', model=[B((0, 0, 0), (16, 16, 16), DARK, 'wood')]
      + [b for x in (1, 8.5) for y in (1, 8.5) for b in (B((x, y, -.3), (6.5, 6.5, 1), PINE, 'wood'), B((x + 2.7, y + 2.7, -.8), (1, 1, 1), BRASS, 'metal'), B((x, y, 15.3), (6.5, 6.5, 1), PINE, 'wood'), B((x + 2.7, y + 2.7, 15.8), (1, 1, 1), BRASS, 'metal'),
                                                         B((-.3, y, x), (1, 6.5, 6.5), PINE, 'wood'), B((-.8, y + 2.7, x + 2.7), (1, 1, 1), BRASS, 'metal'), B((15.3, y, x), (1, 6.5, 6.5), PINE, 'wood'), B((15.8, y + 2.7, x + 2.7), (1, 1, 1), BRASS, 'metal'))])
block('tack_ore', 'Tack Ore', 'ore', ['#d2cab6', '#6f7b88', '#aeb9c4'], ore=('tack_scrap', 40, 130, 7), hard=2)
block('paper_lamp', 'Paper Lamp', 'lamp', ['#fff3cf', '#ffd98a', DARK], light=15, glow=True, hard=.4, sound='paper')
block('glue_spill', 'Spilled Glue', 'wax', ['#f0e3b8', '#d9c78e', '#fff7da'], shape='carpet', hard=.2, solid=False, step='effect:slowness:2', drops=None)
block('blue_paint', 'Wet Blue Paint', 'wax', ['#2f6fc4', '#4f92e6', '#7fb8f4'], shape='carpet', hard=.2, solid=False, step='effect:slowness:2', drops=None)
block('red_paint', 'Wet Red Paint', 'wax', ['#c42f2f', '#e6553a', '#ff8a5a'], shape='carpet', hard=.2, solid=False, light=6, step='hurt:1', drops=None)
block('red_ring', 'Red Ring', 'metal', ['#e0382c', '#ff7a5a'], shape='prop', light=13, glow=True, hard=-1, drops=None, sound='metal', text='The Grappling Hook holds on to it.', model=[B((2, 1, 6), (12, 3, 4), '#ff4a3a', 'glow', True), B((2, 12, 6), (12, 3, 4), '#ff4a3a', 'glow', True), B((1, 3, 6), (3, 10, 4), '#ff4a3a', 'glow', True), B((12, 3, 6), (3, 10, 4), '#ff4a3a', 'glow', True), B((7, 14, 7), (2, 2, 2), IRON, 'metal')])

# --- plants -----------------------------------------------------------------------------------------------------------
block('raincress', 'Raincress', 'plant', ['#5fa56a', '#8fd08a', '#5aa9d6'])
block('cupmoss', 'Cupmoss', 'plant', ['#7f9a4a', '#c5d67a', '#e8c15a'])
block('ladder_beans', 'Ladder Beans', 'crop', ['#5e8f3e', '#a7cf62', '#e06a4a'], shape='tall_plant')
block('ember_fern', 'Ember Fern', 'plant', ['#9c3f26', '#f0883a', '#ffd06a'], light=7, glow=True)
block('milk_clover', 'Milk Clover', 'flower', ['#5c8a45', '#f6efe0', '#d9a7b8'])
block('evening_bell', 'Evening Bell', 'flower', ['#3f5a6e', '#8f7fd6', '#ffe08a'], light=9, glow=True)
block('rivet_thistle', 'Rivet Thistle', 'flower', ['#6b6f62', '#c56a3c', '#e8b48a'])

# --- half-done things. The blue lines are what is missing. ------------------------------------------------------------
def gap(id, name, model, **k): block(id, name, 'blueprint', [BLUE, '#9cc4ea'], shape='prop', use='finish', hard=-1, drops=None, sound='paper', tool=None, light=7, model=model, **k)


gap('gap_hook', 'Broken Crane. It needs a hook', [B((6, 6, 6), (4, 10, 4), IRON, 'metal'), B((5, 5, 5), (6, 2, 6), BRASS, 'metal')] + wire(6, 0, 7, 4, 5, 2))
gap('gap_cord', 'Broken Catapult. It needs a rope', [B((1, 0, 6), (3, 14, 4), PINE, 'wood'), B((12, 0, 6), (3, 14, 4), PINE, 'wood'), B((0, 0, 4), (16, 2, 8), DARK, 'wood')] + wire(4, 9, 7, 8, 2, 2))
gap('gap_valve', 'Broken Pump. It needs a valve', [B((3, 0, 3), (10, 11, 10), COPPER, 'metal'), B((2, 2, 2), (12, 2, 12), IRON, 'metal'), B((2, 8, 2), (12, 2, 12), IRON, 'metal')] + wire(4, 12, 4, 8, 2, 8) + wire(7, 11, 7, 2, 4, 2))
block('crane_done', 'Crane', 'metal', [IRON], shape='prop', model=[B((6, 6, 6), (4, 10, 4), IRON, 'metal'), B((5, 5, 5), (6, 2, 6), BRASS, 'metal'), B((7, 1, 7), (2, 4, 2), IRON, 'metal'), B((4, 0, 7), (5, 2, 2), IRON, 'metal'), B((3, 1, 7), (2, 3, 2), IRON, 'metal')])
block('catapult_done', 'Catapult', 'planks', [PINE], shape='prop', model=[B((1, 0, 6), (3, 14, 4), PINE, 'wood'), B((12, 0, 6), (3, 14, 4), PINE, 'wood'), B((0, 0, 4), (16, 2, 8), DARK, 'wood'), B((4, 9, 7), (8, 2, 2), '#c9a35c', 'cloth'), B((7, 9, 1), (2, 2, 12), DARK, 'wood'), B((6, 10, 0), (4, 2, 4), IRON, 'metal')])
block('pump_done', 'Pump', 'metal', [COPPER], shape='prop', model=[B((5, 0, 5), (6, 13, 6), COPPER, 'metal'), B((4, 0, 4), (8, 2, 8), IRON, 'metal'), B((7, 8, 1), (2, 2, 5), COPPER, 'metal'), B((7, 6, 1), (2, 2, 2), COPPER, 'metal'), B((6, 13, 6), (4, 2, 4), IRON, 'metal'), B((7, 11, 11), (2, 2, 5), IRON, 'metal'), B((7, 3, 14), (2, 9, 2), PINE, 'wood')])
block('stove_done', 'Stove', 'metal', [IRON], shape='prop', light=12, model=[B((1, 0, 1), (14, 14, 14), IRON, 'metal'), B((0, 14, 0), (16, 2, 16), '#2f3237', 'metal'), B((3, 3, 0), (10, 9, 1), '#2f3237', 'metal'), B((5, 5, -.4), (6, 5, 1), '#ffa03c', 'glow', True), B((11, 7, -1), (1, 2, 1), BRASS, 'metal'), B((4, 16, 5), (5, 4, 5), COPPER, 'metal'), B((9, 17, 7), (2, 1, 1), COPPER, 'metal')])

MOUTH = [B((0, 0, 3), (16, 16, 13), '#6c6e66', 'stone'), B((2, 2, 2), (12, 12, 2), IRON, 'metal')]
block('forge_warm', 'Forge Fire', 'metal', [IRON], shape='prop', hard=-1, drops=None, light=15, tool=None, model=MOUTH + [B((4, 4, 1), (8, 8, 2), FORGE, 'glow', True), B((6, 6, .4), (4, 4, 1), '#fff0b0', 'glow', True)])

# --- things of the house that do something ----------------------------------------------------------------------------
def station(id, name, model, look='planks', **k): block(id, name, look, [PINE, DARK], shape='prop', model=model, **k)


station('drafting_table', 'Drafting Table', [B((1, 0, 2), (2, 11, 2), DARK, 'wood'), B((13, 0, 2), (2, 11, 2), DARK, 'wood'), B((1, 0, 12), (2, 13, 2), DARK, 'wood'), B((13, 0, 12), (2, 13, 2), DARK, 'wood'), B((-4, 11, 0), (24, 2, 16), PINE, 'wood'), B((-2, 13, 2), (12, .4, 12), BLUE, 'letters'), B((9, 13.2, 3), (9, .4, 10), CHALK, 'letters'), B((4, 13.6, 8), (8, 1, 1), '#e0a030', 'wood')])
station('stew_pot', 'Stew Pot', [B((3, 0, 3), (10, 8, 10), IRON, 'metal'), B((2, 7, 2), (12, 2, 12), '#2f3237', 'metal'), B((4, 8.4, 4), (8, 1, 8), '#b0713a', 'spots'), B((10, 8, 9), (1, 7, 1), PINE, 'wood')], look='metal', light=6)
station('two_cups', 'Two Cups', [B((1, 0, 3), (14, 1, 10), BRASS, 'metal'), B((3, 1, 6), (4, 4, 4), CHALK, 'plain'), B((2, 2, 7), (1, 2, 2), CHALK, 'plain'), B((9, 1, 6), (4, 4, 4), CHALK, 'plain'), B((13, 2, 7), (1, 2, 2), CHALK, 'plain'), B((3.5, 4.4, 6.5), (3, .8, 3), '#8a4a22', 'plain'), B((9.5, 4.4, 6.5), (3, .8, 3), '#8a4a22', 'plain')], look='smooth')
station('last_parts_jar', 'Jar of Brass Pins', [B((0, 0, 2), (16, 3, 12), DARK, 'wood'), B((3, 3, 4), (6, 8, 6), '#cfe6f2', 'glass'), B((4, 3.2, 5), (4, 4, 4), BRASS, 'spots'), B((3, 11, 4), (6, 1, 6), DARK, 'wood')])

# --- stations of the finished house and isles. WorkshopExtra.java knows what each one does ---------------------------
def fixed(id, name, model, use, **k): station(id, name, model, use=use, hard=-1, drops=None, **k)


block('painted_steel', 'Painted Steel', 'plate', ['#d6962c', '#f0b84a', '#9a6418'], shape='set', hard=2.5, sound='metal')
block('lattice', 'Crane Lattice', 'grate', ['#5a6068', '#2f3237', '#8a929a'], hard=2, sound='metal')
block('brass_trim', 'Brass Trim', 'gold', [BRASS, '#ffe39a', '#8a6420'], shape='set', hard=1.8, sound='metal')

# --- things to put on a shelf ------------------------------------------------------------------------------------------



station('floor_lamp', 'Reading Lamp', [B((5, 0, 5), (6, 1, 6), IRON, 'metal'), B((7.4, 1, 7.4), (1.2, 20, 1.2), BRASS, 'metal'), B((3, 20, 3), (10, 7, 10), '#ffe2a0', 'glow', True)], look='lamp', light=15, hard=.4)


block('toy_heap', 'Heap of Broken Toys', 'planks', ['#c94a3e', '#f3d36a', '#5a86b0'], shape='prop', sound='wood', hard=-1, drops=None, model=[B((2, 0, 3), (11, 4, 10), '#a8743a', 'wood'), B((3, 4, 4), (5, 4, 5), '#c94a3e', 'plain'), B((8, 4, 7), (5, 3, 5), '#5a86b0', 'plain'), B((5, 8, 6), (3, 3, 3), '#f3d36a', 'plain'), B((1, 0, 1), (3, 3, 3), '#6eb04a', 'plain'), B((12, 0, 2), (3, 5, 2), PINE, 'wood'), B((9, 7, 8), (2, 5, 1), IRON, 'metal'), B((8, 11, 8), (4, 1, 1), IRON, 'metal')])

# --- items ------------------------------------------------------------------------------------------------------------
# Only their pictures: names, texts and recipes are those of the plan.
item('master_rivet', 'Workshop Core', 'button', ['#d8dde2', BRASS, IRON])
item('tacksteel', 'Tack Steel', 'ingot', ['#8f9daa', '#c5d0d9', '#5d6975'])
item('tack_scrap', 'Dusty Tacks', 'dust', ['#aeb9c4', '#6f7b88'])
item('glue', 'Glue', 'jar', ['#f0e3b8', '#d9c78e', DARK])
item('clay_lump', 'Good Clay', 'stone', ['#b5745a', '#d49a7c'])
item('kiln_coal', 'Kiln Coal', 'stone', ['#3a3432', FORGE, '#ffb45a'])
item('twin_key', 'Winding Key', 'key', [BRASS, IRON])
# The parts for the three machines in the Giant's Yard. They lie around there and go nowhere else.
item('crane_hook', 'Big Hook', 'hook', [IRON, '#8f9daa'], "For the broken crane in the Giant's Yard.", kind='key')
item('catapult_cord', 'Thick Rope', 'cord', ['#c9a35c', '#8a6a34'], "For the broken catapult in the Giant's Yard.", kind='key')
item('brass_valve', 'Brass Valve', 'gear', [BRASS, '#ffe39a'], "For the broken pump in the Giant's Yard.", kind='key')

import workshop_gear  # noqa: E402,F401
accessory('two_cup_flask', 'Healing Flask', 'flask', [CHALK, BRASS], slot='belt', effect='two_cups', text='At low health, heals you a little every 5 seconds.')
accessory('spirit_level', 'Safety Rope', 'charm', [PINE, '#a7e05a', BRASS], effect='spirit_level', text='If a hit throws you off an island, it pulls you back.')
import workshop_extra  # noqa: E402,F401

# --- creatures --------------------------------------------------------------------------------------------------------
def trestle(done=False):
    legs = [P(f'leg_{a}{b}', (x, 16, z), [B((-1.5, -16, -1.5), (3, 16, 3), PINE, 'wood'), B((-2, -16, -2), (4, 2, 4), DARK, 'wood'), B((-2, -4, -2), (4, 3, 4), DARK, 'wood')], rot=(z * .7, 0, -x * .7), role='leg') for a, x in (('r', -9), ('l', 9)) for b, z in (('f', -8), ('b', 8))]
    rails = [B((-9, -2, -9), (18, 2, 2), DARK, 'wood'), B((-9, -2, 7), (18, 2, 2), DARK, 'wood'), B((-10, -5, -8), (2, 2, 16), DARK, 'wood'), B((8, -5, -8), (2, 2, 16), DARK, 'wood')]
    top = [B((-13, 0, -12), (26, 2, 24), PINE, 'wood'), B((-10, 2, -13), (20, .6, 26), '#c94a3e', 'stripes'), B((-3, 2.6, -2), (4, 5, 4), '#5a86b0', 'plain'), B((-2, 7, -1), (2, 4, 2), '#e8c15a', 'fur')] if done else wire(-13, 0, -12, 26, 2, 24)
    return [P('body', (0, 16, 0), rails + top + EYES(-3, -10.4, 3, INK if done else LINE), role='body'), *legs] + ([] if done else [TAG(9, 16, -10)])


def gluepot(done=False):
    pot = [B((-8, 0, -8), (16, 11, 16), '#5d5048', 'metal'), B((-9, 2, -9), (18, 6, 18), '#6b5c52', 'metal'), B((-9, 11, -9), (18, 2, 18), '#40372f', 'metal'), B((-7, 9.5, -7), (14, 3, 14), '#f0e3b8', 'spots'), B((-8.6, 3, -10), (3, 9, 1.5), '#f0e3b8', 'plain'), B((4, 6, -10), (2, 6, 1.5), '#f0e3b8', 'plain')]
    lid = [B((-8.5, 13, -8.5), (17, 2, 17), IRON, 'metal'), B((-5, 15, -5), (10, 2, 10), IRON, 'metal'), B((-1.5, 17, -1.5), (3, 3, 3), BRASS, 'metal')] if done else wire(-8.5, 15, -8.5, 17, 2, 17)
    return [P('body', (0, 4, 0), pot + lid + [B((s * 3 - 1.5, 4, -9.8), (3, 4, 1), CHALK, 'plain') for s in (-1, 1)] + [B((s * 3 - .5, 4.4, -10.2), (1, 2, 1), INK, 'plain') for s in (-1, 1)], role='bob')] + [P(f'leg_{i}', (x, 4, z), [B((-2, -4, -2), (4, 5, 4), '#40372f', 'metal')], role='leg') for i, (x, z) in enumerate(((-6, -5), (6, -5), (-6, 5), (6, 5)))] + ([] if done else [TAG(9.5, 13, -4)])


def snapline(done=False):
    out = []
    for s, a in ((-1, 'r'), (1, 'l')):
        out.append(P(f'spool_{a}', (s * 13, 8, 0), [B((-3, -8, -3), (6, 2, 6), DARK, 'wood'), B((-3, 5, -3), (6, 2, 6), DARK, 'wood'), B((-2, -6, -2), (4, 11, 4), CHALK, 'stripes'), *[B((q * 1.4 - .6, 0, -2.8), (1.2, 2, 1), INK, 'plain') for q in (-1, 1)]], role='bob'))
        out.append(P(f'leg_{a}', (s * 13, 1, 0), [B((-1, -1, -4), (2, 1, 5), DARK, 'wood')], role='leg'))
    wash = [B((-9, -6, -.4), (6, 7, .8), '#c94a3e', 'cloth'), B((-1, -4, -.4), (3, 5, .8), CHALK, 'cloth'), B((3, -4, -.4), (3, 5, .8), CHALK, 'cloth'), B((7.5, -7, -.4), (4, 8, .8), '#5a86b0', 'stripes')] if done else []
    return [P('body', (0, 9, 0), [B((-11, 0, -.4), (22, .8, .8), CHALK if done else LINE, 'glow', not done)] + wash, role='sway'), *out] + ([] if done else [P('peg', (0, 0, -7), wire(-1, 0, -1, 2, 7, 2))])


def hare(front=True, back=True, blue=True):
    F, C = '#c9ad86', '#efe3cc'; out = []; seam = [B((-4, 0, -.5), (8, 9, 1), LINE, 'glow', True)] if front != back else []
    if front:
        out += [P('body', (0, 7, 0), [B((-4, 0, -9), (8, 9, 9), F, 'fur'), B((-3.5, -.5, -8), (7, 3, 8), C, 'fur')] + seam + (wire(-4, 0, 1, 8, 9, 9) if not back else []), role='body'),
                P('head', (0, 14, -8), [B((-3.5, -1, -6), (7, 7, 7), F, 'fur'), B((-2, -1, -7.4), (4, 3, 2), C, 'fur'), B((-.7, 1.4, -8), (1.4, 1, 1), '#c56a6a', 'plain')] + [B((s * 3.5 - (.6 if s > 0 else .4), 2.4, -4), (1, 2.4, 2), INK, 'plain') for s in (-1, 1)], role='head')]
        out += [P(f'ear_{a}', (s * 1.8, 20, -5), [B((-1.2, 0, -.6), (2.4, 11, 1.2), F, 'fur'), B((-.7, 1, -.9), (1.4, 8, .6), '#e2a8a0', 'fur')], rot=(-8, 0, -s * 9), role='ear') for s, a in ((-1, 'r'), (1, 'l'))]
        out += [P(f'leg_f{a}', (s * 2.6, 7, -6), [B((-1.3, -7, -1.3), (2.6, 8, 2.6), F, 'fur'), B((-1.4, -7, -2.4), (2.8, 1.6, 3.6), C, 'fur')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]
    if back:
        out += [P('rump', (0, 7, 0), [B((-4.5, 0, 0), (9, 10, 10), F, 'fur'), B((-3.5, -.5, 0), (7, 3, 8), C, 'fur')] + ([B((-4.5, 0, -.6), (9, 10, 1), LINE, 'glow', True)] + wire(-4, 0, -10, 8, 9, 9) + EYES(4, -1.2, 2, INK) if not front else []), role='body'),
                P('tail', (0, 14, 10), [B((-2, -1, 0), (4, 4, 3), '#ffffff', 'fur')], role='tail')]
        out += [P(f'leg_b{a}', (s * 3.6, 8, 5), [B((-1.7, -5, -3), (3.4, 7, 6), F, 'fur'), B((-1.5, -8, -5), (3, 3, 8), C, 'fur')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]
    return out


def mite(done=False):
    if done: return [P('body', (0, 0, 0), [B((-6, 0, -6), (12, 14, 12), '#b5603f', 'spots'), B((-7, 3, -7), (14, 8, 14), '#c5704a', 'stripes'), B((-4, 14, -4), (8, 3, 8), '#9a4f33', 'plain'), B((-5, 17, -5), (10, 2, 10), '#c5704a', 'plain'), B((-3, 18.5, -3), (6, 4, 6), '#5fa56a', 'fur')] + EYES(6, -7.6, 3, INK), role='bob')]
    C = '#b5745a'; return [P('body', (0, 9, 0), [B((-8, -6, -6), (16, 12, 12), C, 'spots'), B((-6, -8, -6), (12, 16, 12), C, 'spots'), B((-6, -6, -8), (12, 12, 16), C, 'spots'), B((4, 5, -3), (5, 2, 2), PINE, 'wood'), B((-9, 1, 2), (3, 4, 4), IRON, 'metal'), B((-2, 7, 3), (3, 3, 3), CHALK, 'bone'), B((-3, -9, -2), (4, 2, 5), MOSS, 'fur')], role='spin'), P('eyes', (0, 10, -8.4), EYES(0, 0, 3, CHALK) + EYES(.4, -.4, 3, INK))]


def blunt(done=False):
    S = '#dfe8ee' if done else '#8a8f96'; edge = [B((-.4, -3, -17), (.8, 2, 15), '#ffffff', 'glow', True)] if done else wire(-.8, -3.4, -17, 1.6, 2, 15)
    return [P('body', (0, 12, 0), [B((-3, -3, -4), (6, 6, 13), '#5a6a78', 'feathers'), B((-2, -2, 9), (4, 4, 6), DARK, 'wood')], role='body'), P('head', (0, 13, -4), [B((-1, -1.5, -14), (2, 5, 14), S, 'metal'), B((-.8, 0, -17), (1.6, 3, 3), S, 'metal'), B((-2.5, -2, -2), (5, 6, 4), '#5a6a78', 'feathers')] + edge + [B((s * 2.5 - (.6 if s > 0 else .4), 1, -1.4), (1, 2, 2), '#ffd45a', 'glow', True) for s in (-1, 1)], role='head')] + \
           [P(f'wing_{a}', (s * 3, 14, 0), [B((0 if s > 0 else -13, 0, -4), (13, 1, 8), S, 'metal'), B((0 if s > 0 else -9, -.4, 3), (9, 1, 4), '#5a6a78', 'feathers')], role='wing') for s, a in ((-1, 'r'), (1, 'l'))] + [P(f'leg_{a}', (s * 2, 9, 4), [B((-.5, -5, -.5), (1, 5, 1), DARK, 'wood')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]


mob('trestle', 'Trestle', trestle(), hurts='light', hits=4, speed=.85, attacks=[atk('melee', 20, 55, range=3.4, arc=360, tell='KICK!')], drops=[('pine_board', 1, 3, .8)], voice='wood', gesture='throw', text='A wooden stand that kicks. Stay behind it or keep away.')
mob('gluepot', 'Gluepot', gluepot(), hits=5, speed=.6, traits=['leaves:glue_spill'], attacks=[atk('shoot', 22, 70, range=12, look='glue', arc=True, speed=.9, power=.8, effect='slowness:3:2', tell='BLORP!')], drops=[('glue', 1, 2, 1)], voice='slime', gesture='spit', text='Spits glue that slows you. Drops Glue.')
mob('snapline', 'Snapline', snapline(), hits=3, hurts='light', speed=1.1, attacks=[atk('lines', 22, 60, range=11, count=1, length=12, width=1, tell='TWANG!', color=LINE)], drops=[('string', 1, 2, .8)], voice='wood', gesture='grab', text='Two spools with a rope. Step off the line before it snaps.')
mob('front_half', 'Front Half', hare(True, False), hits=3, speed=1.25, move='hop', attacks=[atk('leap', 16, 50, range=8, radius=2, tell='HOP!')], drops=[('rabbit', 1, 1, .5)], voice='animal', text='The front of a toy hare. It jumps at you.')
mob('back_half', 'Back Half', hare(False, True), hits=3, speed=1.25, move='hop', attacks=[atk('leap', 16, 50, range=8, radius=2, tell='THUMP!')], drops=[('rabbit_hide', 1, 1, .5)], voice='animal', text='The back of a toy hare. It jumps at you.')
mob('kiln_mite', 'Kiln Mite', mite(), hits=5, speed=1.1, move='roll', traits=['grows', 'weak:fire', 'stuck_after_charge'], attacks=[atk('charge', 20, 60, range=11, length=11, speed=1.1, tell='SQUELCH!')], drops=[('clay_lump', 1, 2, 1)], voice='slime', gesture='shell', text='Rolls at you. Drops Good Clay.')
mob('blunt', 'Blunt', blunt(), hits=4, hurts='light', speed=1.1, move='fly', attacks=[atk('push', 24, 75, range=4, radius=4, power=.6, tell='SHOVE!'), atk('charge', 20, 80, range=10, length=10, power=.8, tell='NOT SHARP!')], drops=[('iron_nugget', 1, 3, .7)], voice='metal', text='Pushes you off your island.')
mob('thumbnail', 'Thumbnail', [P('body', (0, 7, 0), [B((-5, -6, -.4), (10, 12, .8), '#fbf7ea', 'chalk'), *wire(-5, -6, -.8, 10, 12, 1.6, INK, .8), B((-3, 1, -1), (2, 3, 1), INK, 'plain'), B((1, 1, -1), (2, 3, 1), INK, 'plain'), B((-3, -3, -1), (6, 1, 1), INK, 'plain'), B((-1, 6, -.3), (1, 4, .6), INK, 'plain')], role='sway'), *[P(f'leg_{a}', (s * 3, 2, 0), [B((-.5, -2, -.5), (1, 3, 1), INK, 'plain')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]],
    hits=2, hurts='light', speed=1.3, traits=['grows'], attacks=[atk('melee', 14, 40, range=2, tell='SCRITCH!', color=INK)], drops=[('minecraft:paper', 1, 1, .5)], voice='paper', text='Weak hits make it grow. Hit it once, hard.')
mob('sawhorse', 'Sawhorse', [P('body', (0, 13, 0), [B((-3, 0, -11), (6, 5, 22), PINE, 'wood'), B((-3.4, 4, -4), (7, 2, 9), '#c94a3e', 'cloth')], role='body'), P('neck', (0, 16, -10), [B((-1.5, 0, -3), (3, 9, 4), PINE, 'wood')], rot=(20, 0, 0)), P('head', (0, 24, -12), [B((-2.5, -2, -8), (5, 5, 10), PINE, 'wood'), B((-1, 3, -2), (2, 5, 2), DARK, 'fur'), B((-2.8, 0, -4), (1, 2, 2), INK, 'plain'), B((1.8, 0, -4), (1, 2, 2), INK, 'plain')], role='head'),
    P('tail', (0, 17, 11), [B((-1, -8, 0), (2, 9, 2), '#e8cd9b', 'fur')], role='tail'), *[P(f'leg_{a}{b}', (s * 2.5, 14, z), [B((-1, -14, -1.5), (2, 14, 3), DARK, 'wood')], rot=(0, 0, s * 13), role='leg') for s, a in ((-1, 'r'), (1, 'l')) for z, b in ((-8, 'f'), (8, 'b'))]],
    hits=8, mood='calm', speed=1.2, voice='wood', gesture='charge', drops=[('pine_board', 1, 2, 1)], text='A calm wooden horse.')
mob('inkling', 'Inkling', [P('body', (0, 3, 0), [B((-4, 0, -4), (8, 7, 8), INK, 'plain'), B((-3, 7, -3), (6, 3, 6), INK, 'plain'), B((-1.5, 10, -1.5), (3, 3, 3), '#3a4a70', 'plain'), B((-3, 1, -4.4), (2, 2, 1), '#5a6a98', 'glow', True)], role='bob'), P('head', (0, 8, -3), [B((-1, -1, -3), (2, 1, 3), '#e0a030', 'bone'), B((-2.6, 0, -1), (1.4, 2, 1), CHALK, 'plain'), B((1.2, 0, -1), (1.4, 2, 1), CHALK, 'plain')], role='head'), *[P(f'leg_{a}', (s * 2, 3, 0), [B((-.5, -3, -.5), (1, 3, 1), '#e0a030', 'plain'), B((-1, -3, -2), (2, .6, 3), '#e0a030', 'plain')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))], *[P(f'wing_{a}', (s * 4, 9, 0), [B((0 if s > 0 else -1, -5, -2), (1, 5, 6), '#3a4a70', 'plain')], role='wing') for s, a in ((-1, 'r'), (1, 'l'))]],
    hits=2, mood='shy', speed=1.2, voice='bird', drops=[('ink_sac', 1, 1, .8)], text='A small bird of ink.')

# The one to eat, as plain as Minecraft's own: 4 boxes and the pixels of the eyes, 16 pixels to a block.
_D, _B, _E = '#ecd9b0', '#cc9853', '#1c1a22'
mob('doughling', 'Doughling', hits=2, hurts='light', mood='calm', move='hop', speed=.8, voice='slime', box=(.7, .75), drops=[('workshop:live_dough', 2, 3, 1)], text='Dough that got out of the oven. Drops Live Dough.', body=[
    P('body', (0, 2, 0), [B((-5, 0, -5), (10, 8, 10), _D), B((-4, 8, -4), (8, 1, 8), _B), B((-3, 3, -5.05), (1, 2, 1), _E), B((2, 3, -5.05), (1, 2, 1), _E)], role='body'),
    *[P(f'leg_{a}', (s * 2.5, 2, -1), [B((-1.5, -2, -2), (3, 2, 4), _B)], role='leg') for a, s in (('l', 1), ('r', -1))]])

# Their loot comes from the plan: Dungeons for the three minibosses, Bosses for the giant.
# --- the bigger ones --------------------------------------------------------------------------------------------------
# Share of the usual damage, per phase.
NP = (0.40, 0.25, 0.25)
boss('nearly', 'The Iron Giant', 'He wants his missing arm', nearly(), tip='Jump over the ring when his anvil lands. Put the loose parts into the 3 machines to knock him down.', hits=120, hurts='light', arena=24, speed=.95, voice='heavy', gesture='throw', mercy=True, music='boss_workshop', start='MY ARM! GIVE IT!', end='Good arm. Thank you.',
    
     encore=[atk('custom', 36, 150, range=24, hook='borrowed_crane', tell='MIND YOUR HEAD!', color='#d6962c', say='Look up!'), atk('lines', 32, 110, range=18, count=5, length=18, width=2, power=.5, tell='ALL FIVE FINGERS!', color='#ffd45a')], text='A giant of wood and iron with only one arm.',
     phases=[
         phase(1.0, say='You have two arms! I have one!', attacks=[atk('slam', 34, 95, range=10, radius=8, rings=1, power=round(1.2 * NP[0], 2), tell='ANVIL!', color=FORGE), atk('charge', 28, 85, range=18, length=18, speed=1.25, power=NP[0], tell='BARGE!'), atk('melee', 18, 45, range=5, arc=120, power=NP[0], tell='SWAT!')]),
         phase(.65, say='Come here!', attacks=[atk('custom', 30, 90, range=20, hook='haul', tell='RATTLE!', color='#c5d0d9'), atk('rain', 26, 110, range=20, count=6, radius=10, look='riveted_beam', power=round(.8 * NP[1], 2), tell='LOOSE BOLTS!'), atk('summon', 30, 900, range=30, mob='trestle', count=1, say='Help me!'), atk('melee', 18, 45, range=5, arc=120, power=NP[1], tell='SWAT!')]),
         phase(.3, say='NOW I AM ANGRY!', attacks=[atk('slam', 42, 80, range=12, radius=7, rings=2, power=round(1.5 * NP[2], 2), tell='TIMBER!', pose='lean', color='#ffd45a'), atk('cone', 38, 120, range=11, angle=70, power=round(1.1 * NP[2], 2), tell='TOO HOT!', color='#ff7a20'), atk('melee', 22, 55, range=6, arc=360, power=NP[2], tell='WINDMILL!'), atk('custom', 30, 120, range=20, hook='haul', tell='RATTLE!', color='#c5d0d9')], traits=['stuck_after_charge'])])

miniboss('overdone', 'The Kiln Monster', 'Its front is too hard', tip='Run around it and hit it from behind.', body= [P('body', (0, 6, 0), [B((-16, 0, -16), (32, 18, 32), '#a4553a', 'stone'), B((-13, 18, -13), (26, 8, 26), '#8f4731', 'stone'), B((-9, 26, -9), (18, 6, 18), '#a4553a', 'stone'), B((-7, 3, -17), (14, 12, 2), '#1c1412', 'plain'), B((-5, 4, -17.4), (10, 8, 1), FORGE, 'glow', True), *[B((x, h, z), (6, 14 + i * 3, 6), c, 'metal') for i, (x, h, z, c) in enumerate(((-15, 17, 6, COPPER), (8, 17, 8, IRON), (-3, 31, -3, COPPER), (9, 17, -14, '#7f4a34'), (-14, 17, -13, IRON)))],
     *[B((x, 6, -18), (3, 3, 3), BRASS, 'metal') for x in (-14, 11)], B((-17, 4, -8), (2, 10, 12), IRON, 'metal'), B((15, 6, -4), (2, 9, 14), IRON, 'metal'), B((-11, 16, -17.6), (5, 5, 1), CHALK, 'letters'), B((5, 17, -17.6), (5, 5, 1), CHALK, 'letters')], role='bob'), *[P(f'leg_{i}', (x, 6, z), [B((-4, -6, -4), (8, 7, 8), IRON, 'metal')], role='leg') for i, (x, z) in enumerate(((-11, -11), (11, -11), (-11, 11), (11, 11)))]],
     speed=.6, voice='heavy', gesture='spit', traits=['immune:fire', 'front_armour'], start='HOT! HOT! HOT!', end='Cold...', encore=[atk('beam', 34, 140, range=18, length=18, sweep=80, ticks=50, power=.6, tell='DOOR SIX!', color=FORGE), atk('safe', 44, 260, range=22, gaps=3, radius=18, power=1.2, tell='PREHEATED!', color='#ffa03c')], text='An oven on legs. Hit it from behind.',
     phases=[phase(1, [atk('cone', 30, 80, range=9, angle=70, tell='DOOR ONE!', color=FORGE), atk('rain', 28, 120, range=18, count=8, radius=9, look='magma_block', tell='CRUMBS!'), atk('shoot', 22, 70, range=18, look='kiln_coal', count=3, spread=24)]), phase(.5, [atk('cone', 24, 60, range=10, angle=110, tell='ALL DOORS!', color=FORGE), atk('slam', 32, 90, range=8, radius=8, tell='LID!'), atk('zone', 24, 130, range=14, radius=4, ticks=90, look='flame', tell='OVERCOOKED!')], say='HOTTER!')])

KEY = P('key', (0, 34, 9), [B((-1, -1, 0), (2, 2, 6), BRASS, 'metal'), B((-7, -5, 6), (6, 10, 2), BRASS, 'metal'), B((1, -5, 6), (6, 10, 2), BRASS, 'metal')], role='spin')
miniboss('do_not_wind', 'The Wind-Up Soldier', 'Every hit makes it faster', tip='Every hit makes it faster. Dodge until it runs down, then hit it in the back.', body= person('#f0cfa8', '#7a3b22', '#c94a3e', '#2f4a7a', 'uniform', ('tall', '#c94a3e'), face='none', extra=[KEY, P('cheeks', (0, 24, 0), [B((-4.2, 2, -4.6), (2, 2, 1), '#e0705a', 'plain'), B((2.2, 2, -4.6), (2, 2, 1), '#e0705a', 'plain'), B((-3, 4, -4.5), (2, 2, 1), INK, 'plain'), B((1, 4, -4.5), (2, 2, 1), INK, 'plain'), B((-2, 1, -4.4), (4, 1, 1), '#7a2a22', 'plain')], parent='head')]), size=2.6, speed=.8, voice='metal', gesture='throw',
     start='Tick.', end='...tock.', encore=[atk('charge', 20, 34, range=20, length=20, speed=1.7, tell='OVERWOUND!'), atk('summon', 30, 500, range=30, mob='shaving' if False else 'snapline', count=2, say='Tick. Tock.')], text='A toy soldier as big as a tree.',
     phases=[phase(1, [atk('melee', 26, 70, range=5, arc=120, tell='TICK!'), atk('slam', 34, 110, range=8, radius=6, tell='TOCK!')]), phase(.75, [atk('melee', 20, 45, range=5, arc=140, tell='TICK!'), atk('charge', 22, 70, range=16, length=16, speed=1.2, tell='TICKTICK!'), atk('slam', 28, 80, range=8, radius=7, tell='TOCK!')], say='Tick tick.'),
             phase(.5, [atk('melee', 15, 24, range=5, arc=360, tell='TICKTICK!'), atk('charge', 18, 45, range=18, length=18, speed=1.5, tell='WHIRR!'), atk('slam', 24, 50, range=9, radius=8, rings=2, tell='TOCK!')], say='Ticktickticktick.'), phase(.2, [atk('melee', 40, 130, range=5, arc=90, tell='tick.')], traits=['back_weak'], say='Tick... tick...')])

miniboss('wet_paint', 'The Paint Monster', 'Blue is slow, red burns', tip='Blue paint slows you, red paint burns. Fight it on clean floor.', body= [P('body', (0, 14, 0), [B((-10, 0, -7), (20, 22, 14), '#e9e3d2', 'chalk'), B((-10.5, 14, -7.5), (21, 9, 15), '#5a86b0', 'plain'), B((-9, 8, -7.8), (4, 7, 1), '#5a86b0', 'plain'), B((2, 5, -7.8), (3, 10, 1), '#5a86b0', 'plain'), B((-6, 3, -7.9), (6, 5, 1), CHALK, 'letters')], role='body'), P('head', (0, 36, 0), [B((-6, 0, -6), (12, 10, 12), '#d8d2c0', 'metal'), B((-7, 9, -7), (14, 2, 14), IRON, 'metal'), B((-5, 9.5, -5), (10, 2.4, 10), '#c94a3e', 'plain'), B((-6.6, 4, -7), (3, 7, 2), '#c94a3e', 'plain'), *EYES(3, -6.8, 3, INK)], role='head'),
     P('arm_r', (-13, 33, 0), [B((-3, -16, -3), (6, 18, 6), '#e9e3d2', 'chalk'), B((-1.5, -19, -22), (3, 3, 24), PINE, 'wood'), B((-4, -20.5, -32), (8, 6, 10), '#5a86b0', 'fur')], role='arm'), P('arm_l', (13, 33, 0), [B((-3, -16, -3), (6, 18, 6), '#e9e3d2', 'chalk'), B((-5, -28, -5), (10, 9, 10), IRON, 'metal'), B((-4, -20, -4), (8, 1.4, 8), '#ffffff', 'plain')], role='arm'), *[P(f'leg_{a}', (s * 5, 14, 0), [B((-4, -14, -4), (8, 14, 8), '#d8d2c0', 'chalk'), B((-4.6, -14, -6), (9, 4, 11), '#5a86b0', 'plain')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]],
     speed=.9, voice='slime', gesture='spit', start='SPLASH!', end='Dry...', encore=[atk('rain', 30, 110, range=20, count=14, radius=12, look='blue_concrete', tell='PAINT FROM ABOVE!'), atk('safe', 44, 260, range=22, gaps=4, radius=18, power=1.1, tell='RED EVERYWHERE!', color='#c94a3e')], text='Paint that got up and walked away with the brush.',
     phases=[phase(1, [atk('zone', 24, 90, range=16, radius=4, ticks=140, look='falling_water', effect='slowness:3:2', power=.3, tell='BLUE!', color='#5a86b0'), atk('zone', 26, 100, range=16, radius=4, ticks=140, look='flame', tell='RED!', color='#c94a3e'), atk('melee', 20, 50, range=6, arc=150, tell='SPLAT!')]), phase(.45, [atk('cone', 28, 90, range=12, angle=80, tell='BLUE SPLASH!', color='#5a86b0', effect='slowness:3:2'), atk('zone', 22, 70, range=16, radius=5, ticks=140, look='flame', tell='RED!', color='#c94a3e'), atk('shoot', 20, 60, range=18, look='red_concrete', count=5, spread=40, tell='FLICK!')], say='MORE PAINT!')])

import workshop_people  # noqa: E402,F401
