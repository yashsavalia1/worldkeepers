"""Shared by every world: the Unfinishing and its Drafts, starter gear, travel things."""
from pathlib import Path
from wk import *

INK, PAPER, CHALK, BLUE, RED = '#2a2a3c', '#efe9da', '#f6f6f2', '#4a78c8', '#d0483c'

# --- the Unfinishing --------------------------------------------------------------------------------------------------
block('paper', 'Blank Paper', 'paper', [PAPER, '#d8cfb8', '#fbf8ef'], shape='set', hard=.4)
block('paper_log', 'Blank Log', 'log', ['#e4dcc8', '#f7f2e4'], hard=.5, sound='paper')
block('paper_leaves', 'Blank Leaves', 'leaves', ['#ece6d6', '#cfc6b0', '#fbf8ef'], hard=.1, sound='paper', drops=None)
block('paper_grass', 'Paper Sprig', 'plant', ['#ece6d6', '#c8bea6'], hard=0, sound='paper', drops=None)
block('chalk', 'Chalk', 'chalk', [CHALK, '#d4d6da', '#ffffff'], shape='set', hard=.8)
block('chalk_line', 'Chalk Line', 'chalk', [CHALK, '#dfe2e8'], shape='carpet', hard=.1, solid=False, drops='chalk_stick', sound='sand', tool=None)
block('blueprint', 'Blueprint', 'blueprint', ['#2f5fa8', '#dce8ff', '#244a86'], shape='set', hard=.6, light=3)
block('grid_glass', 'Construction Grid', 'glass', ['#8fb4f0', '#dce8ff'], hard=.3, light=4, drops=None)
block('ink', 'Dried Ink', 'smooth', [INK, '#1c1c2a', '#44445c'], hard=.6)
block('correction', 'Correction Mark', 'cloth', [RED, '#a83028', '#e87064'], shape='carpet', hard=.1, solid=False, sound='paper')

# --- fixtures ---------------------------------------------------------------------------------------------------------
block('gateway_stone', 'Gateway Stone', 'bricks', ['#8d8a94', '#6c6974', '#b4b0ba'], shape='set', hard=4, blast=1200)
block('gateway', 'Gateway', 'glass', ['#7fb0ff', '#e6f0ff', '#b49cff'], shape='pane', hard=-1, light=12, glow=True, solid=False, drops=None, use='gateway')
block('forge', 'Celestial Forge', 'metal', ['#4a4a5a'], shape='prop', hard=4, blast=1200, light=11, sound='metal', use='forge', model=[
    B((1, 0, 1), (14, 3, 14), '#6c6974', 'stone'), B((3, 3, 3), (10, 3, 10), '#4a4a5a', 'metal'), B((0, 6, 2), (16, 5, 12), '#3c3c4c', 'metal'), B((2, 10.5, 4), (9, 1, 8), '#ffb347', 'glow', True), B((-2, 8, 5), (3, 2, 6), '#3c3c4c', 'metal'),
    B((12, 11, 4), (3, 4, 3), '#e0b84a', 'metal'), B((13, 11, 10), (1, 5, 1), '#8a6a42', 'wood'), B((11, 15, 9), (4, 2, 3), '#9a9aaa', 'metal')])
block('arena_stone', 'Arena Stone', 'stone', ['#8d8a94'], shape='prop', hard=-1, blast=3600000, light=7, drops=None, use='rematch', model=[
    B((2, 0, 2), (12, 2, 12), '#6c6974', 'stone'), B((4, 2, 4), (8, 11, 8), '#8d8a94', 'stone'), B((3, 13, 3), (10, 2, 10), '#a8a4b0', 'stone'), B((6, 5, 3.4), (4, 5, 1), '#ffd070', 'glow', True), B((7, 15, 7), (2, 1, 2), '#ffd070', 'glow', True)])
block('mark_stone', 'Carved Stone', 'letters', ['#9a968c', '#5e5a52', '#bdb8ac'], shape='pillar', hard=4, blast=1200, light=5, text='A line of small knots, cut into the stone. Somebody measured from here.')
block('rope_ladder', 'Rope Ladder', 'planks', ['#b08a56', '#7a5a34', '#d8b87c'], shape='ladder', hard=.3, sound='wool', solid=False)

# --- things in every pocket -------------------------------------------------------------------------------------------
item('coin', 'Copper Mark', 'coin', ['#d08a4a', '#8a5228', '#f2c08a'], 'Every world takes them. Nobody remembers who agreed to that.')
item('chalk_stick', 'Stick of Chalk', 'shard', [CHALK, '#c8ccd4'], 'Good for arrows on tunnel walls.')
item('spilled_ink', 'Spilled Ink', 'dust', [INK, '#15151f', '#5a5a78'], 'What a Draft leaves behind. It has not decided on a shape.')
item('graphite', 'Graphite', 'shard', ['#5a5c66', '#33343c', '#8c8e9a'], 'Broken off something that wanted to be a line.')
item('return_stone', 'Return Stone', 'stone', ['#8f9cc0', '#5a668c', '#e6ecff'], 'Warm on the side that faces home.', kind='tool', use='return_stone', stack=1)
item('travel_map', 'Travel Map', 'map', ['#e8d9b0', '#8a6a42', RED], 'Drawn as you walk. It never argues with your feet.', kind='tool', use='map', stack=1)
food('waybread', 'Waybread', 'bread', ['#c89858', '#8a6030', '#ecc88c'], 7, .8, lore='Flat, dense, and still good on Thursday.')
food('long_table_stew', 'Long Table Stew', 'bowl', ['#a8602c', '#6a4a30', '#e0a050'], 10, .9, [('regeneration', 6, 0)], 'Whatever was left. It is always the best one.')
food('honey_drop', 'Honey Drop', 'gem', ['#f0b030', '#b87818', '#ffe08a'], 2, .3, [('speed', 20, 0)], 'Kept in coat pockets, mostly for other people.')
food('pickled_pear', 'Pickled Pear', 'fruit', ['#b8c458', '#7a8a30', '#e0e89c'], 4, .6, [('resistance', 12, 0)], 'An acquired taste. Nobody admits when they acquired it.')
recipe('rope_ladder', 6, 'string*4', 'stick*3')
recipe('return_stone', 1, 'smooth_stone', 'lapis_lazuli*2', 'graphite')
recipe('travel_map', 1, 'minecraft:paper*2', 'spilled_ink', 'feather')
recipe('chalk_stick', 4, 'bone_meal*2', 'clay_ball')
recipe('chalk', 2, 'chalk_stick*4')
recipe('grid_glass', 4, 'glass*4', 'chalk_stick')
recipe('ink', 4, 'spilled_ink*4')
recipe('waybread', 2, 'wheat*4', 'sugar')
recipe('long_table_stew', 1, 'bowl', 'potato', 'carrot', 'brown_mushroom', at='cook')
recipe('honey_drop', 3, 'honey_bottle', 'sugar*2', at='cook')
loot('traveller', [('coin', 2, 6, 1), ('waybread', 1, 3, .7), ('honey_drop', 1, 2, .4), ('rope_ladder', 3, 8, .35), ('torch', 4, 10, .5), ('return_stone', 1, 1, .08)])
loot('unfinished', [('spilled_ink', 1, 4, 1), ('graphite', 1, 3, .8), ('chalk_stick', 2, 5, .6), ('coin', 3, 9, .6), ('travel_map', 1, 1, .1)])

# --- starter gear -----------------------------------------------------------------------------------------------------
family('keeper', 'Keeper', 'tack', ['#9aa0ac', '#6a4a30', '#c8a45a'], metal='iron_ingot', text='Plain work, well made. It does what you do.',
       sword='Borrowed Sword', bow='Fence-Wood Bow', staff='Walking Staff', daggers='Kitchen Pair', hammer='Post Hammer', catalyst='Pocket Charm', shield='Barrel Lid', spear='Boat Hook',
       greatsword='Gate Bar', crossbow='Barn Crossbow', spellbook='Copybook', throwing='Tent Pegs', totem='Door Guardian')
armour('keeper', 'Keeper', ['#7a6248', '#9aa0ac', '#c8a45a'], heavy="Watchman's", medium="Traveller's", light="Clerk's", text='Somebody wore it before you and came home.')
for n, parts in dict(sword=['iron_ingot*2', 'stick'], bow=['stick*3', 'string*3', 'iron_ingot'], staff=['stick*4', 'iron_ingot', 'lapis_lazuli'], daggers=['iron_ingot*2', 'stick*2'], hammer=['iron_ingot*4', 'stick*2'], catalyst=['iron_ingot', 'lapis_lazuli*2', 'string'], shield=['oak_planks*5', 'iron_ingot*2']).items():
    recipe(f'keeper_{n}', 1, *parts)


# --- Drafts -----------------------------------------------------------------------------------------------------------
def wire(o, s, color=CHALK, up='#7fa8ec'):
    """The twelve edges of a box, one pixel thick."""
    (x, y, z), (w, h, d) = o, s; line = lambda a, b: B(a, b, up if b[1] > 1 else color, 'chalk')
    return [line((x, y + j * (h - 1), z + k * (d - 1)), (w, 1, 1)) for j in (0, 1) for k in (0, 1)] + [line((x + i * (w - 1), y, z + k * (d - 1)), (1, h, 1)) for i in (0, 1) for k in (0, 1)] + [line((x + i * (w - 1), y + j * (h - 1), z), (1, 1, d)) for i in (0, 1) for j in (0, 1)]


tangle = [P(f'loop_{i}', (0, 6, 0), [B((-5, -.5, -.5), (10, 1, 1), INK), B((-.5, -4, -.5), (1, 8, 1), INK), B((3, -3, -.5), (1, 6, 1), INK), B((-4, -2, -.5), (1, 5, 1), INK)], parent='body', rot=r, role='spin' if i == 1 else 'sway') for i, r in enumerate([(0, 20, 35), (30, 80, -25), (-25, 130, 50), (60, 10, 15)])]
mob('scribble', 'Scribble', hits=1, hurts='light', speed=1.35, move='hop', box=(.6, .7), voice='paper', gesture='bite', traits=['pack'],
    body=[P('body', (0, 0, 0), [B((-3, 3, -3), (6, 6, 6), INK, 'spots')], role='bob'), P('head', (0, 6, -3), [B((-2.5, -.5, -.6), (2, 3, 1), CHALK), B((.8, 0, -.6), (2, 2, 1), CHALK), B((-1.6, .5, -.9), (1, 1, 1), INK), B((1.4, .5, -.9), (1, 1, 1), INK)], parent='body', role='head'), *tangle,
          P('leg_l', (2, 3, 0), [B((-.5, -3, -.5), (1, 3, 1), INK)], role='leg'), P('leg_r', (-2, 3, 0), [B((-.5, -3, -.5), (1, 3, 1), INK)], role='leg')],
    attacks=[atk('leap', windup=12, cooldown=45, range=5, power=.7, radius=1, tell='SCRITCH!', pose='crouch', color=INK)],
    drops=[('spilled_ink', 0, 1, .5)], text='Somebody was testing the pen.')
mob('outline', 'Outline', hits=5, hurts='normal', speed=1.05, box=(.7, 1.95), voice='chalk', gesture='grab',
    body=[P('body', (0, 12, 0), wire((-4, 0, -2), (8, 12, 4)) + [B((-1, 5, -1), (2, 2, 2), BLUE, 'glow', True)], role='body'), P('head', (0, 24, 0), wire((-4, 0, -4), (8, 8, 8)) + [B((-2.5, 3, -4.2), (1, 2, 1), RED, 'glow', True), B((1.5, 3, -4.2), (1, 2, 1), RED, 'glow', True)], role='head'),
          *[P(f'arm_{n}', (s * 6, 22, 0), wire((-2, -10, -2.5), (4, 12, 5)), role='arm') for n, s in (('l', 1), ('r', -1))], *[P(f'leg_{n}', (s * 2, 12, 0), wire((-2, -12, -2.5), (4, 12, 5)), role='leg') for n, s in (('l', 1), ('r', -1))]],
    attacks=[atk('melee', windup=16, cooldown=40, range=3, arc=100, tell='SKRRT!', color=CHALK), atk('lines', windup=26, cooldown=130, range=12, count=2, length=12, width=1, tell='RULE!', pose='point', color=BLUE)],
    drops=[('chalk_stick', 0, 2, .6), ('graphite', 0, 1, .3)], text='The idea of somebody. You have met the finished version.')
mob('smudge', 'Smudge', hits=8, hurts='light', speed=.6, move='roll', box=(1.3, 1.1), voice='slime', gesture='spit', traits=['heals_in:paper'],
    body=[P('body', (0, 0, 0), [B((-10, 0, -9), (20, 2, 18), '#6a6a78', 'spots'), B((-8, 1, -7), (16, 7, 14), '#565664', 'spots'), B((-6, 7, -5), (12, 5, 10), '#6a6a78', 'plain'), B((-3, 11, -3), (6, 3, 6), '#8a8a98', 'plain')], role='bob'), P('head', (0, 6, -7), [B((-4, 0, -.7), (2, 3, 1), PAPER), B((2, 1, -.7), (2, 3, 1), PAPER), B((-3, -3, -.6), (7, 1, 1), INK)], role='head'),
          *[P(f'drip_{i}', (x, 5, z), [B((-1.5, -5, -1.5), (3, 6, 3), '#4a4a58', 'plain')], role='sway') for i, (x, z) in enumerate([(-9, 2), (9, -3), (4, 8), (-5, 8)])]],
    attacks=[atk('zone', windup=22, cooldown=110, range=9, power=.4, radius=3, ticks=100, look='squid_ink', effect='slowness:3:1', tell='SMEAR!', color='#565664'), atk('dark', windup=30, cooldown=260, range=10, power=0, ticks=70, tell='BLUR!', pose='swell', color=INK)],
    drops=[('spilled_ink', 1, 3, .9)], text='A line that was rubbed, not removed.')
mob('eraser', 'Eraser', hits=18, hurts='heavy', speed=.75, box=(1.9, 2.8), voice='slime', gesture='charge', traits=['blanks', 'knock'],
    body=[P('body', (0, 9, 0), [B((-12, 0, -7), (24, 13, 14), '#e58c94', 'plain'), B((-12.5, 13, -7.5), (25, 13, 15), '#4a78c8', 'cloth'), B((-12, 26, -7), (24, 5, 14), '#e58c94', 'plain'), B((-12.7, 18, -7.7), (25, 2, 15), PAPER, 'letters'), B((-9, -1.5, -6), (18, 2, 12), '#b8646c', 'spots')], role='body'),
          P('head', (0, 33, -7), [B((-7, 0, -.8), (4, 4, 1), PAPER), B((3, 0, -.8), (4, 4, 1), PAPER), B((-5, 0, -1.2), (2, 2, 1), INK), B((3.5, 0, -1.2), (2, 2, 1), INK), B((-5, -4, -.6), (10, 1, 1), INK)], role='head'),
          *[P(f'arm_{n}', (s * 14, 30, 0), [B((-2, -16, -2), (4, 17, 4), '#f0c04a', 'wood'), B((-4, -22, -4), (8, 7, 8), '#e58c94', 'plain'), B((-2.5, -16, -2.5), (5, 2, 5), '#b0b4bc', 'metal')], rot=(0, 0, s * 6), role='arm') for n, s in (('l', 1), ('r', -1))],
          *[P(f'leg_{n}', (s * 6, 9, 0), [B((-3, -9, -3), (6, 10, 6), '#b8646c', 'plain'), B((-4, -9, -5), (8, 3, 9), '#e58c94', 'plain')], role='leg') for n, s in (('l', 1), ('r', -1))]],
    attacks=[atk('slam', windup=28, cooldown=90, range=5, radius=5, rings=1, power=1.2, tell='RUB OUT!', color='#e58c94'), atk('charge', windup=24, cooldown=140, range=14, length=14, speed=1.1, tell='WIPE!', pose='lean', color=PAPER), atk('cone', windup=20, cooldown=100, range=6, angle=70, power=.8, tell='CRUMBS!', color=PAPER)],
    drops=[('graphite', 1, 3, 1), ('spilled_ink', 1, 3, 1), ('coin', 2, 5, 1)], text='It is only being tidy.')


# --- small pieces for scatter ----------------------------------------------------------------------------------------
@prefab('first_stone', size=(7, 7, 7))
def first_stone(g):
    g.disc(3, 0, 3, 3, mix(('cobblestone', 3), ('andesite', 2), ('gateway_stone', 2))); g.box(3, 1, 3, 3, 3, 3, 'mark_stone'); g.set(3, 4, 3, 'gateway_stone_slab[type=bottom]')
    for a, b, f in ((2, 3, 'east'), (4, 3, 'west'), (3, 2, 'south'), (3, 4, 'north')): g.set(a, 1, b, f'gateway_stone_stairs[facing={f}]')


# --- things to move with ----------------------------------------------------------------------------------------------
# Picking one of these up hangs it on the belt for good, see ride/Ride.java.
item('paper_glider', 'Paper Glider', 'map', [PAPER, '#b08a56', BLUE], 'Tolly Rule folded it from a map of a road that is gone. Jump in the air and it opens.', kind='tool', stack=1)
item('silk_canvas', 'Silk Canvas', 'cloth', ['#e8c27a', '#a8642c', '#fff0c8'], 'Caravan awning, sewn on Lower Lamps. For the glider: it goes further and turns quicker.', kind='tool', stack=1)
item('storm_canvas', 'Storm Canvas', 'cloth', ['#5a6a9a', '#2a3050', '#bfe8ff'], 'Mended by Hob Five from nets that held the sea up. For the glider: it throws you higher.', kind='tool', stack=1)
item('hook_line', 'Hook on a Line', 'hook', ['#9aa0ac', '#5a4630', '#d8c8a0'], 'Made in Cutter\'s Row, for getting on a house that does not stop. Either it comes to you, or you go to it.', kind='tool', stack=1)
recipe('paper_glider', 1, 'minecraft:paper*4', 'stick*3', 'string*2')
recipe('silk_canvas', 1, 'string*6', 'honeycomb', 'feather*2')
recipe('storm_canvas', 1, 'phantom_membrane*3', 'string*4', 'lightning_rod')
recipe('hook_line', 1, 'iron_ingot*3', 'string*5')

WOOD, IRON, GILT, CLOTH = '#8a6440', '#4a4d56', '#d8a840', '#f4f0ea'
sides = (('l', 1), ('r', -1))


def ride(id, name, body, cloth, size=1.0, move='walk', text='', box=(1.5, 2), socks=True, **more):
    """A mount is two bodies on the same joints: the animal, and what is dyed in the rider's colour. Same legs, or they fall out of step."""
    feet = []
    for p in body:
        if p['role'] != 'leg': continue
        b = p['boxes'][-1]; (x, y, z), (w, h, d) = b['o'], b['s']
        feet.append(P(p['name'], p['at'], [B((x - .4, y, z - .4), (w + .8, min(4, h) if socks else .2, d + .8), CLOTH, 'cloth')], p['parent'], p['rot'], 'leg'))
    for k, n, b in (('', name, body), ('_cloth', name + ' Cloth', cloth + feet), *((f'_{k}', f'{name} {k.title()}', v) for k, v in more.items())):
        mob(f'mount_{id}{k}', n, body=b, size=size, move=move if k != '_air' else 'fly', box=box, hits=5, hurts='light', mood='calm', voice='beast', text=text if not k else '')


# The Goose: runs over water, and nobody argues with a honk.
goose = [P('body', (0, 14, 0), [B((-11, 0, -16), (22, 18, 34), '#f4f2ea', 'feathers'), B((-9, 16, -12), (18, 4, 26), '#e4e0d4', 'feathers'), B((-9, -2, -12), (18, 3, 26), '#dcd8cc', 'feathers'), B((-8, 2, -20), (16, 14, 5), '#f4f2ea', 'feathers')], role='body'),
         P('neck', (0, 28, -15), [B((-4, -4, -5), (8, 14, 8), '#f4f2ea', 'feathers'), B((-3.5, 9, -7), (7, 14, 7), '#f8f6f0', 'feathers')], parent='body'),
         P('head', (0, 50, -19), [B((-5, 0, -8), (10, 9, 11), '#f8f6f0', 'feathers'), B((-3.5, 1, -16), (7, 3, 9), '#e88a2a', 'bone'), B((-4, 3.6, -10), (8, 2, 3), '#c86a1a', 'bone'), B((-5.4, 4, -5), (1, 3, 3), '#1c1c22'), B((4.4, 4, -5), (1, 3, 3), '#1c1c22'), B((-5.6, 7, -6), (2, 1, 5), '#cfcabc', 'feathers'), B((3.6, 7, -6), (2, 1, 5), '#cfcabc', 'feathers')], role='head'),
         P('beak', (0, 51, -26), [B((-3, -1.6, -8), (6, 2, 8), '#d0741e', 'bone')], parent='head', role='jaw'),
         *[P(f'wing_{n}', (s * 11, 30, -8), [B((0 if s > 0 else -3, -13, -3), (3, 14, 25), '#e9e6da', 'feathers'), B((.6 if s > 0 else -3.6, -9, 6), (3, 9, 22), '#d3cebf', 'feathers')], role='wing') for n, s in sides],
         P('tail', (0, 28, 17), [B((-7, -3, 0), (14, 4, 9), '#e4e0d4', 'feathers'), B((-4, 0, 6), (8, 3, 8), '#f4f2ea', 'feathers')], rot=(28, 0, 0), role='tail'),
         *[P(f'leg_{n}', (s * 6, 15, 2), [B((-2, -13, -2), (4, 14, 4), '#e88a2a', 'scales'), B((-5, -15, -9), (10, 2, 13), '#e07a1e', 'scales')], role='leg') for n, s in sides]]
goose_cloth = [P('body', (0, 14, 0), [B((-11.6, 5, -8), (23.2, 15.6, 17), CLOTH, 'cloth'), B((-7, 20, -6), (14, 2, 13), CLOTH, 'stripes'), B((-12, 4, -8.4), (24, 2, 17.8), '#d8d2c4', 'stripes')], role='body'),
               P('scarf', (0, 28, -15), [B((-4.7, 7, -7.6), (9.4, 4, 9), CLOTH, 'cloth'), B((2, -5, -8), (3, 13, 2), CLOTH, 'stripes')], parent='body')]
ride('goose', 'The Goose', goose, goose_cloth, box=(1.5, 2.2), text='It is not lost. You are.', air=goose)

# The Range: a kitchen stove with somewhere to be.
stove = [P('body', (0, 15, 0), [B((-13, 0, -11), (26, 22, 24), IRON, 'metal'), B((-14, 21, -12), (28, 3, 26), '#33353c', 'metal'), B((-14, -1, -12), (28, 3, 26), '#33353c', 'metal'), B((-10, 24, -9), (8, 1, 8), '#ff7a2a', 'glow', True), B((3, 24, -9), (7, 1, 7), '#ffb03a', 'glow', True),
                                   B((-13.6, 14, -11.8), (27, 2, 1), GILT, 'metal'), *[B((x, 16.6, -12.6), (3, 3, 2), GILT, 'metal') for x in (-11, -6, 3, 8)], B((13, 6, -6), (1, 10, 14), '#5a5e68', 'rust'), B((-14, 6, -6), (1, 10, 14), '#5a5e68', 'rust')], role='body'),
         P('fire', (0, 15, -11), [B((-9, 2.5, -.6), (18, 10, 1), '#ff9a30', 'glow', True), B((-6, 4, -1), (3, 5, 1), '#fff0a0', 'glow', True), B((3, 4, -1), (3, 5, 1), '#fff0a0', 'glow', True)], parent='body'),
         P('door', (0, 17, -12), [B((-11, -1, -2), (22, 2, 2), '#33353c', 'metal'), B((-11, 11, -2), (22, 2, 2), '#33353c', 'metal'), B((-11, 1, -2), (2, 10, 2), '#33353c', 'metal'), B((9, 1, -2), (2, 10, 2), '#33353c', 'metal'), B((-7, 13, -3), (14, 1, 1), GILT, 'metal'), *[B((x, 1, -2), (1, 10, 1), '#33353c', 'metal') for x in (-4, 0, 4)]], parent='body', role='jaw'),
         P('pipe', (8, 38, 8), [B((-3, 0, -3), (6, 20, 6), '#3a3c44', 'metal'), B((-3.5, 8, -3.5), (7, 2, 7), GILT, 'metal'), B((-4, 19, -4), (8, 3, 8), '#33353c', 'metal'), B((-2, 22, -2), (4, 1, 4), '#ff7a2a', 'glow', True)], role='sway'),
         P('kettle', (-6, 40, -5), [B((-4, 0, -4), (8, 7, 8), '#c0563a', 'metal'), B((-1.5, 7, -1.5), (3, 2, 3), '#2b2a28'), B((4, 3, -1), (4, 2, 2), '#c0563a', 'metal'), B((7, 4, -1), (1.6, 3, 2), '#c0563a', 'metal')], role='bob'),
         P('pan', (-14, 32, 6), [B((-1.5, -13, -1), (1, 9, 2), '#2b2a28', 'metal'), B((-2, -22, -5), (2, 10, 10), '#2b2a28', 'metal')], role='sway'),
         *[P(f'leg_{a}{n}', (s * 10, 16, z), [B((-2.5, -10, -2.5), (5, 11, 5), '#33353c', 'metal'), B((-3.5, -12, -4), (7, 4, 7), '#33353c', 'metal'), B((-4, -16, -6), (8, 5, 10), '#8a5a34', 'plain')], role='leg') for a, z in (('f', -8), ('b', 9)) for n, s in sides]]
stove_cloth = [P('body', (0, 15, 0), [B((-10, 24, 2), (16, 3, 10), CLOTH, 'cloth'), B((-10.4, 23, 1.6), (16.8, 1.6, 10.8), '#d8d2c4', 'stripes'), B((-7, 5, -14.6), (14, 10, 1), CLOTH, 'stripes'), B((-15, 9, -8), (1.4, 14, 16), CLOTH, 'cloth'), B((13.6, 9, -8), (1.4, 14, 16), CLOTH, 'cloth')], role='body')]
ride('stove', 'The Range', stove, stove_cloth, box=(1.6, 2.4), text='Dinner will be early.')

# The House Guest: a snail that took the house along.
shell = [B((-13, 0, -13), (26, 18, 28), '#c89a68', 'wood'), B((-14, 17, -15), (28, 3, 32), '#9a4030', 'scales'), B((-11, 20, -14), (22, 4, 30), '#b04a36', 'scales'), B((-8, 24, -13), (16, 4, 28), '#9a4030', 'scales'), B((-4, 28, -12), (8, 3, 26), '#b04a36', 'scales'),
         B((-3, 0, -13.8), (7, 12, 1), '#5a3a28', 'wood'), B((2, 5, -14.4), (1, 1, 1), GILT, 'metal'), *[B((x, 7, z), (1, 7, 7), '#ffd880', 'glow', True) for x in (-13.6, 12.6) for z in (-8, 4)], *[B((x, 10, z), (1.4, 1, 7), '#5a3a28', 'wood') for x in (-14, 12.8) for z in (-8, 4)],
         B((6, 25, 6), (5, 12, 5), '#7a6a60', 'stone'), B((5.4, 36, 5.4), (6.2, 2, 6.2), '#5a4e48', 'stone'), B((-7, 5, 15), (14, 12, 3), '#b8845a', 'wood'), B((-4, 8, 17), (8, 6, 2), '#c89a68', 'wood')]
snail = [P('body', (0, 0, 0), [B((-9, 0, -30), (18, 9, 54), '#9aa86a', 'scales'), B((-10.5, 0, -26), (21, 4, 50), '#b8c488', 'spots'), B((-6, 0, 22), (12, 5, 14), '#9aa86a', 'scales'), B((-8, 8, -30), (16, 7, 12), '#a4b274', 'scales')], role='body'),
         P('house', (0, 8, 8), shell, role='sway'),
         P('head', (0, 14, -28), [B((-8, -4, -10), (16, 13, 13), '#a8b678', 'scales'), B((-6, -5, -11), (12, 4, 4), '#c0cc94', 'plain'), B((-4, -1, -10.6), (8, 1, 1), '#5a6438')], role='head'),
         *[P(f'eye_{n}', (s * 5, 22, -34), [B((-1.5, 0, -1.5), (3, 11, 3), '#a8b678', 'plain'), B((-3, 10, -3), (6, 6, 6), '#f4f0e0', 'plain'), B((-1.5, 11.5, -3.6), (3, 3, 1), '#1c1c22')], parent='head', rot=(-12, 0, s * -14), role='ear') for n, s in sides]]
snail_cloth = [P('body', (0, 0, 0), [B((-10, 9, -24), (20, 7, 10), CLOTH, 'cloth'), B((-7, 16, -23), (14, 2, 9), CLOTH, 'cloth')], role='body'),
               P('house', (0, 8, 8), [B((-14.4, 14, -15.4), (28.8, 3, 1), CLOTH, 'stripes'), B((-15, 14, -15), (1, 3, 32), CLOTH, 'stripes'), B((14, 14, -15), (1, 3, 32), CLOTH, 'stripes'), B((-12, 6, -14.4), (6, 6, 1), CLOTH, 'cloth'), B((7, 6, -14.4), (5, 6, 1), CLOTH, 'cloth')], role='sway')]
snail_sail = [P('body', (0, 0, 0), [B((-1, 36, 4), (2, 22, 2), WOOD, 'wood'), B((-34, 58, -26), (68, 1.6, 58), CLOTH, 'stripes'), B((-26, 59.6, -20), (52, 3, 46), CLOTH, 'cloth'), B((-14, 62.6, -12), (28, 2.4, 30), CLOTH, 'stripes'), B((-36, 52, -26), (2, 7, 58), CLOTH, 'cloth'), B((34, 52, -26), (2, 7, 58), CLOTH, 'cloth')], role='body')]
ride('snail', 'The House Guest', snail, snail_cloth, box=(1.6, 2.6), text='The rent is paid until spring.', sail=snail_sail)

# The Four-Poster: asleep, and very fast.
bed = [P('body', (0, 14, 0), [B((-15, 0, -24), (30, 5, 48), WOOD, 'wood'), B((-14, 5, -22), (28, 6, 44), '#efe9dc', 'cloth'), B((-16, -2, 22), (32, 30, 4), '#7a5636', 'wood'), B((-12, 28, 22.5), (24, 5, 3), '#7a5636', 'wood'), B((-6, 33, 22.8), (12, 3, 2), GILT, 'wood'), B((-11, 11, 10), (22, 6, 10), '#fbf8f0', 'cloth'), B((-10, 13, 7), (20, 3, 4), '#f0ece0', 'cloth')], role='body'),
       P('head', (0, 18, -24), [B((-16, -5, -4), (32, 17, 4), '#7a5636', 'wood'), B((-13, 12, -3.6), (26, 4, 3), '#8a6440', 'wood'), B((-9, -3, -4.8), (18, 12, 1), '#c8a070', 'face:sleepy'), B((-17, 11, -4.6), (4, 5, 4.6), GILT, 'metal'), B((13, 11, -4.6), (4, 5, 4.6), GILT, 'metal')], role='head'),
       P('lamp', (13, 32, -26), [B((-.5, -1, -7), (1, 1, 7), '#3a3c44', 'metal'), B((-2.5, -9, -9), (5, 7, 5), '#ffd880', 'glow', True), B((-3, -2.4, -9.5), (6, 2, 6), '#3a3c44', 'metal')], parent='head', role='sway'),
       *[P(f'leg_{a}{n}', (s * 12, 15, z), [B((-2.5, -12, -2.5), (5, 13, 5), '#6a4a2e', 'wood'), B((-3.5, -7, -3.5), (7, 3, 7), '#7a5636', 'wood'), B((-4, -15, -6), (8, 5, 10), '#e8e0d0', 'cloth')], role='leg') for a, z in (('f', -18), ('b', 18)) for n, s in sides]]
bed_cloth = [P('body', (0, 14, 0), [B((-15.6, 4, -23), (31.2, 8, 31), CLOTH, 'cloth'), B((-16.4, -5, -21), (1.6, 13, 28), CLOTH, 'stripes'), B((14.8, -5, -21), (1.6, 13, 28), CLOTH, 'stripes'), B((-15.8, 11.6, 3), (31.6, 1.6, 6), '#dcd6c8', 'stripes')], role='body'),
             P('cap', (0, 34, -26), [B((-6, 0, -3), (12, 5, 6), CLOTH, 'cloth'), B((-4, 5, -2), (8, 4, 5), CLOTH, 'cloth'), B((2, 7, -1), (8, 3, 3), CLOTH, 'cloth'), B((9, 3, -1.5), (4, 4, 4), '#ffffff', 'cloth')], role='sway')]
ride('bed', 'The Four-Poster', bed, bed_cloth, box=(1.6, 2.2), text='Do not wake it. It knows the way.')

# Hundredweight: a centipede of somebody else's ribs.
BONE, OLD = '#e6dcc3', '#c4b592'
cent = [P('body', (0, 10, 0), [b for i, z in enumerate((-22, -4, 14)) for b in (B((-5, 2, z), (10, 9, 16), BONE, 'bone'), B((-11, 6, z + 2), (22, 4, 11), OLD, 'bone'), B((-12, -1, z + 3), (3, 9, 3), BONE, 'bone'), B((9, -1, z + 3), (3, 9, 3), BONE, 'bone'), B((-12, -1, z + 9), (3, 9, 3), BONE, 'bone'), B((9, -1, z + 9), (3, 9, 3), BONE, 'bone'), B((-1.5, 10, z + 3), (3, 6, 4), OLD, 'bone'), B((-3, 3, z + 15), (6, 6, 3), '#8a7c5c', 'bone'), B((-6, 0, z + 1), (12, 3, 12), '#6e7f3a', 'plain'))], role='body'),
        P('head', (0, 17, -22), [B((-9, -5, -15), (18, 14, 16), BONE, 'bone'), B((-7, -8, -14), (14, 4, 11), OLD, 'bone'), B((-7, 0, -15.6), (5, 5, 1), '#2a2620'), B((2, 0, -15.6), (5, 5, 1), '#2a2620'), B((-5.4, 1.6, -16), (2, 2, 1), '#c8f070', 'glow', True), B((3.4, 1.6, -16), (2, 2, 1), '#c8f070', 'glow', True), B((-1, -2, -15.6), (2, 2, 1), '#2a2620'), *[B((x, -6, -15.4), (1.6, 3, 1), '#fbf4e0', 'bone') for x in (-6, -3.4, -.8, 1.8, 4.4)]], role='head'),
        *[P(f'jaw_{n}', (s * 7, 12, -34), [B((-2, -2, -11), (4, 4, 12), OLD, 'bone'), B((-2 - s * 3, -1.6, -13), (4, 3, 4), OLD, 'bone')], parent='head', rot=(0, s * -12, 0), role='sway') for n, s in sides],
        *[P(f'horn_{n}', (s * 6, 25, -28), [B((-1, 0, -1), (2, 14, 2), OLD, 'bone'), B((-2, 13, -2), (4, 4, 4), '#6e7f3a', 'plain')], parent='head', rot=(-34, 0, s * -22), role='ear') for n, s in sides],
        P('tail', (0, 16, 30), [B((-4, -4, 0), (8, 8, 14), BONE, 'bone'), B((-8, 0, 2), (16, 3, 8), OLD, 'bone')], role='tail'), P('tail_2', (0, 16, 43), [B((-3, -3, 0), (6, 6, 12), BONE, 'bone'), B((-1, 2, 4), (2, 5, 3), OLD, 'bone')], parent='tail', role='tail'), P('tail_3', (0, 16, 54), [B((-1.5, -1.5, 0), (3, 3, 12), OLD, 'bone')], parent='tail_2', role='tail'),
        *[P(f'leg_{i}{n}', (s * 9, 14, z), [B((0 if s > 0 else -13, -1.5, -1.5), (13, 3, 3), BONE, 'bone'), B((11 if s > 0 else -14, -14, -2), (3, 14, 4), OLD, 'bone')], role='leg') for i, z in enumerate((-17, -8, 1, 10, 19, 28)) for n, s in sides]]
cent_cloth = [P('body', (0, 10, 0), [b for z in (-21, -3, 15) for b in (B((-8, 11, z), (16, 3, 14), CLOTH, 'cloth'), B((-12.6, 5, z + 1), (1.4, 8, 12), CLOTH, 'stripes'), B((11.2, 5, z + 1), (1.4, 8, 12), CLOTH, 'stripes'), B((-12, 10.6, z + 1), (24, 1.4, 12), CLOTH, 'cloth'))], role='body')]
ride('centipede', 'Hundredweight', cent, cent_cloth, box=(1.5, 1.8), text='Four seats. It counted them itself.')

# The Tide Hare: weighs what it feels like.
hare = [P('body', (0, 16, 2), [B((-10, -2, -14), (20, 18, 28), '#cfcbc2', 'fur'), B((-12, -5, 2), (24, 20, 16), '#c2beb4', 'fur'), B((-8, -4, -12), (16, 4, 18), '#e6e2d8', 'fur'), B((-5, 2, 17), (10, 10, 6), '#f4f2ec', 'fur'), B((-9, 4, -17), (18, 11, 4), '#dad6cc', 'fur')], role='body'),
        P('head', (0, 36, -15), [B((-8, -4, -12), (16, 14, 14), '#d8d4ca', 'fur'), B((-5, -4, -15), (10, 7, 4), '#ece8de', 'fur'), B((-1.5, 1, -15.6), (3, 2, 1), '#c87a78'), B((-8.5, 2, -8), (1, 5, 5), '#161a26'), B((7.5, 2, -8), (1, 5, 5), '#161a26'), B((-8.8, 5, -7), (1, 1.6, 1.6), '#bfe3ff', 'glow', True), B((7.8, 5, -7), (1, 1.6, 1.6), '#bfe3ff', 'glow', True), B((-2, -5.4, -15), (4, 2, 1), '#fbf8f0', 'bone')], role='head'),
        *[P(f'ear_{n}', (s * 4, 45, -11), [B((-2.5, 0, -1.5), (5, 24, 3), '#c2beb4', 'fur'), B((-1.5, 2, -2), (3, 19, 1), '#d8a8a0', 'skin'), B((-3, 21, -2), (6, 2, 4), '#e8c33b', 'metal')], parent='head', rot=(-14, 0, s * -10), role='ear') for n, s in sides],
        P('stone', (0, 22, -18), [B((-3, -7, -3), (6, 6, 4), '#8a8f9c', 'stone'), B((-.5, -2, -2), (1, 8, 1), '#5c6672', 'metal')], role='sway'),
        *[P(f'leg_f{n}', (s * 7, 15, -10), [B((-2.5, -13, -2.5), (5, 14, 5), '#cfcbc2', 'fur'), B((-3, -15, -5), (6, 3, 8), '#e6e2d8', 'fur')], role='leg') for n, s in sides],
        *[P(f'leg_b{n}', (s * 11, 15, 10), [B((-3.5, -10, -6), (7, 14, 13), '#c2beb4', 'fur'), B((-1.5, -12, 2), (3, 4, 3), '#5c6672', 'metal'), B((-4, -15, -12), (8, 4, 20), '#e6e2d8', 'fur')], role='leg') for n, s in sides]]
hare_cloth = [P('body', (0, 16, 2), [B((-10.8, 5, -11), (21.6, 12, 13), CLOTH, 'cloth'), B((-6, 17, -10), (12, 3, 12), CLOTH, 'cloth'), B((-11.2, 4, -11.4), (22.4, 1.6, 13.8), CLOTH, 'stripes'), B((-10.6, 1, -14.6), (21.2, 5, 3), CLOTH, 'cloth')], role='body')]
ride('hare', 'The Tide Hare', hare, hare_cloth, box=(1.5, 2.2), move='hop', text='One stone, please. Thank you.')

# Number Seven: tested to destruction, six times.
ORANGE, STEEL = '#e8762c', '#9a9c94'
plates = [(-20, 17, 12), (-10, 21, 15), (1, 23, 17), (12, 21, 15), (22, 16, 11)]
bug7 = [P('body', (0, 7, 0), [b for i, (z, w, h) in enumerate(plates) for b in (B((-w / 2 - 2, 0, z - 5), (w + 4, h * .55, 11), STEEL, 'metal'), B((-w / 2, h * .5, z - 5.4), (w, h * .5, 11.6), '#aeb0a8', 'metal'), B((-w / 2 - 2.4, h * .45, z + 3.6), (w + 4.8, 2, 2), ORANGE if i % 2 else '#7a7c74', 'metal'))] + [B((-3, 17.4, 0), (6, 1, 2), '#f4f0e0'), B((1, 17.4, 2), (2, 1, 5), '#f4f0e0')], role='body'),
        P('head', (0, 12, -25), [B((-7, -5, -8), (14, 11, 9), '#8a8c84', 'metal'), B((-6, 0, -8.6), (4, 4, 1), '#2b2a2d'), B((2, 0, -8.6), (4, 4, 1), '#2b2a2d'), B((-5, 1.4, -9), (2, 2, 1), '#ffd070', 'glow', True), B((3, 1.4, -9), (2, 2, 1), '#ffd070', 'glow', True), B((-8, 5, -7), (16, 3, 8), ORANGE, 'metal')], role='head'),
        *[P(f'feeler_{n}', (s * 4, 18, -32), [B((-.5, 0, -.5), (1, 11, 1), '#2b2a2d'), B((-1.5, 10, -1.5), (3, 3, 3), ORANGE, 'plain')], parent='head', rot=(-46, 0, s * -20), role='ear') for n, s in sides],
        *[P(f'leg_{i}{n}', (s * 9, 8, z), [B((-1.5, -8, -1.5), (3, 9, 3), '#2b2a2d', 'metal')], role='leg') for i, z in enumerate((-16, -8, 0, 8, 16)) for n, s in sides]]
ball = [P('body', (0, 0, 0), [B((-12, 4, -12), (24, 24, 24), STEEL, 'metal'), B((-9, 1, -9), (18, 30, 18), '#aeb0a8', 'metal'), B((-9, 7, -15), (18, 18, 30), '#aeb0a8', 'metal'), B((-14, 8, -8), (28, 16, 16), '#8a8c84', 'metal'), B((-3, .4, -10), (6, 31.2, 20), ORANGE, 'metal'), B((-3, 6, -15.6), (6, 20, 31.2), ORANGE, 'metal'), B((-14.4, 13, -3), (28.8, 6, 6), ORANGE, 'metal')])]
bug7_cloth = [P('body', (0, 7, 0), [B((-10, 17, -6), (20, 2, 12), CLOTH, 'cloth'), B((-6, 19, -5), (12, 2, 10), CLOTH, 'cloth'), B((-14, 5, -5), (1.4, 13, 10), CLOTH, 'stripes'), B((12.6, 5, -5), (1.4, 13, 10), CLOTH, 'stripes')], role='body')]
ride('seven', 'Number Seven', bug7, bug7_cloth, box=(1.5, 1.9), text='Passed. Passed. Passed. Passed. Passed. Rolled away.', ball=ball)

# The Choir Moth: hums what the bell forgot.
FUR, APR = '#f3e6d0', '#f6b87a'
wing = lambda s, w, d, c, c2, e: [B((0 if s > 0 else -w, -.5, 0), (w, 1, d), c, 'scales'), B((w * .82 if s > 0 else -w, -.6, 1), (w * .18, 1.2, d - 2), c2, 'spots'), B(((w * .5 if s > 0 else -w * .5 - 7), -.9, d * .3), (7, 1.8, 7), '#5a4a78', 'plain'), B(((w * .5 + 2 if s > 0 else -w * .5 - 5), -1.2, d * .3 + 2), (3, 2.4, 3), e, 'glow', True), B((0 if s > 0 else -w, -.8, 0), (w, 1.6, 2), '#a97b3c', 'bone')]
moth = [P('body', (0, 14, 0), [B((-8, -4, -12), (16, 15, 14), FUR, 'fur'), B((-6.5, -4, 2), (13, 12, 12), APR, 'stripes'), B((-5, -4, 14), (10, 9, 11), FUR, 'stripes'), B((-3, -3, 25), (6, 6, 7), APR, 'fur')], role='body'),
        P('head', (0, 21, -12), [B((-6, -6, -9), (12, 11, 10), '#fbf2e2', 'fur'), B((-7.4, -2, -8), (4, 6, 6), '#3a2f58'), B((3.4, -2, -8), (4, 6, 6), '#3a2f58'), B((-7.8, 1.4, -8.4), (2, 2, 2), '#ffe8b8', 'glow', True), B((5.8, 1.4, -8.4), (2, 2, 2), '#ffe8b8', 'glow', True)], role='head'),
        *[P(f'feather_{n}', (s * 3, 25, -18), [B((-.5, 0, -.5), (1, 15, 1), '#a97b3c'), *[B((-3 + k * .3, 2 + k * 3, -.5), (6 - k * .6, 1, 1), APR, 'feathers') for k in range(5)]], parent='head', rot=(-38, 0, s * -24), role='ear') for n, s in sides],
        *[P(f'wing_f{n}', (s * 7, 24, -10), wing(s, 40, 24, '#f8d8b0', APR, '#fff4d0'), rot=(0, s * 8, 0), role='wing') for n, s in sides], *[P(f'wing_b{n}', (s * 6, 22, 4), wing(s, 28, 22, APR, '#e89a6a', '#ffe8b8'), rot=(0, s * -14, 0), role='wing') for n, s in sides],
        P('bell', (0, 10, -14), [B((-.5, -3, -.5), (1, 4, 1), '#a97b3c', 'metal'), B((-3, -8, -3), (6, 5, 6), GILT, 'metal'), B((-3.6, -9, -3.6), (7.2, 1.4, 7.2), GILT, 'metal')], role='sway'),
        *[P(f'leg_{i}{n}', (s * 5, 11, z), [B((-1.2, -11, -1.2), (2.4, 12, 2.4), '#c8a070', 'fur')], role='leg') for i, z in enumerate((-9, -1, 7)) for n, s in sides]]
moth_cloth = [P('body', (0, 14, 0), [B((-8.8, 5, -9), (17.6, 7, 12), CLOTH, 'cloth'), B((-5, 12, -8), (10, 2, 10), CLOTH, 'cloth'), B((-8.6, -4.4, -13), (17.2, 16, 4), CLOTH, 'fur'), B((-9.2, 4, -9.4), (18.4, 1.6, 12.8), CLOTH, 'stripes')], role='body')]
ride('moth', 'The Choir Moth', moth, moth_cloth, box=(1.5, 2), move='fly', text='It only ever flew toward one light.')

# The Vacant Seat: looking for somebody, or at least running.
VELVET = '#8a2434'
throne = [P('body', (0, 18, 0), [B((-14, 0, -12), (28, 6, 26), GILT, 'metal'), B((-12, -3, -10), (24, 4, 22), '#a87c28', 'wood'), B((-14, 6, 11), (28, 40, 4), GILT, 'metal'), B((-11, 9, 10), (22, 32, 2), VELVET, 'cloth'), B((-10, 46, 11.4), (20, 5, 3), GILT, 'metal'), B((-5, 51, 11.6), (10, 5, 2.6), GILT, 'metal'), B((-2, 52, 10.8), (4, 4, 1), '#e04a5a', 'glow', True), *[B((x, 46, 11), (4, 9, 4), GILT, 'metal') for x in (-15, 11)], *[B((x, 55, 11.6), (3, 3, 3), '#e04a5a', 'glow', True) for x in (-14.5, 11.5)],
                                    *[b for x in (-16, 11) for b in (B((x, 14, -12), (5, 3, 23), GILT, 'metal'), B((x + 1, 6, -10), (3, 8, 3), '#a87c28', 'metal'), B((x - .5, 13, -15), (6, 5, 5), GILT, 'metal'))], B((-10, 2, -12.8), (20, 3, 1), '#e8c868', 'letters')], role='body'),
          P('roll', (0, 12, -16), [B((-12, -4.5, -4.5), (24, 9, 9), VELVET, 'cloth'), B((-12.4, -2.5, -2.5), (24.8, 5, 5), GILT, 'metal')], role='spin'),
          *[P(f'tassel_{n}', (s * 15, 32, -13), [B((-1.5, -9, -1.5), (3, 6, 3), GILT, 'cloth'), B((-.5, -4, -.5), (1, 5, 1), GILT, 'cloth')], role='sway') for n, s in sides],
          *[P(f'leg_{a}{n}', (s * 11, 17, z), [B((-2.5, -10, -3), (5, 11, 6), '#c09030', 'metal'), B((-2, -14, -1), (4, 6, 4), GILT, 'metal'), B((-4, -17, -6), (8, 4, 10), '#a87c28', 'metal')], role='leg') for a, z in (('f', -9), ('b', 10)) for n, s in sides]]
throne_cloth = [P('body', (0, 18, 0), [B((-10.6, 6, -11), (21.2, 5, 21), CLOTH, 'cloth'), B((-10, 13, 9.4), (20, 24, 1.4), CLOTH, 'cloth'), B((-15, 1, 15), (30, 40, 1.4), CLOTH, 'cloth'), B((-15, -11, 15.2), (30, 12, 1), CLOTH, 'stripes')], role='body')]
ride('seat', 'The Vacant Seat', throne, throne_cloth, box=(1.6, 2.6), text='Somebody should sit down.')


# Three wings for the same glider, light, because the player's colour is laid over them. The spar lies at y=0, above the hands.
def glider(n, name, a, b, c, span, glow=False):
    k = span / 2; pat = ('paper', 'cloth', 'scales')[n - 1]
    parts = [P('spar', (0, 0, 0), [B((-1, -1, -18), (2, 2, 42), c, 'wood'), B((-9, -9, -1), (18, 1.6, 1.6), c, 'wood'), *[B((x, -9, -.6), (1, 9, 1), c, 'wood') for x in (-9, 8)]])]
    for m, s in sides:
        r = lambda x, w: x if s > 0 else -x - w
        parts.append(P(f'sail_{m}', (0, 1, 0), [B((r(0, k * .45), -.5, -17), (k * .45, 1, 36), a, pat), B((r(k * .45, k * .3), -.4, -11), (k * .3, 1, 26), b, pat), B((r(k * .75, k * .25), -.3, -4), (k * .25, 1, 15), a, pat), B((r(0, k), -1.4, -5), (k, 1.4, 1.6), c, 'wood'), B((r(k * .2, 1), -.8, -15), (1, 1.6, 32), c if not glow else '#bfe8ff', 'glow' if glow else 'plain', glow), B((r(k * .6, 1), -.7, -10), (1, 1.5, 23), c if not glow else '#bfe8ff', 'glow' if glow else 'plain', glow)], rot=(0, 0, s * (12 if n < 3 else 7))))
    parts.append(P('tail', (0, 0, 23), [B((-7, -.5, 0), (14, 1, 9), b, pat), B((-.5, -.6, 8), (1, 1, 14), c, 'plain'), B((-3, -.7, 14), (6, 1.2, 3), a, pat), B((-3, -.7, 20), (6, 1.2, 3), b, pat)], role='tail'))
    mob(f'glider_{n}', name, body=parts, move='still', box=(1, 1), hits=5, hurts='light', mood='calm', voice='paper')


glider(1, 'Paper Glider', '#f4eedd', '#dfe8f6', '#a07a48', 62)
glider(2, 'Silk Glider', '#fffaf0', '#c9b48e', '#8a6844', 72)
glider(3, 'Storm Glider', '#f2f6ff', '#8f9cc8', '#4a5070', 84, True)
mob('hook_head', 'Hook', body=[P('hook', (0, 0, 0), [B((-1.5, -1.5, -2), (3, 3, 9), '#6a7078', 'metal'), B((-1, -1, 7), (2, 2, 2), GILT, 'metal'), *[B(o, d, '#9aa0ac', 'metal') for o, d in (((-6, -1, -4), (12, 2, 2)), ((-1, -6, -4), (2, 12, 2)), ((-6, -1, -2), (2, 2, 4)), ((4, -1, -2), (2, 2, 4)), ((-1, -6, -2), (2, 2, 4)), ((-1, 4, -2), (2, 2, 4)))]])], move='still', box=(.5, .5), hits=5, hurts='light', mood='calm', voice='metal')


# --- feats that belong to no single world (counted in ui/Logbook.java) ------------------------------------------------
feat('pest_control', 'Pest Control', 'Beat 100 creatures', count=100)
feat('nobody_left', 'It Got Quiet', 'Beat 1,000 creatures', title='the Loud', count=1000)
feat('great_and_down', 'The Bigger They Are', 'Beat 5 different great ones', title='the Stubborn', count=5)
feat('nothing_left_standing', 'Nothing Left Standing', 'Beat 40 different great ones', title='Last One Up', count=40)
feat('not_a_scratch', 'Not a Scratch', 'Beat a great one without being hit once', title='the Untouched')
feat('places_to_be', 'Places to Be', 'Beat a boss in under a minute', title='the Brisk')
feat('half_a_heart', 'That Was the Plan', 'Win a boss fight with one heart left or less', title='the Barely')
feat('dressed_down', 'Come As You Are', 'Beat a boss without a single piece of armour', title='the Underdressed')
feat('no_mercy_asked', 'No Mercy Asked', 'Beat 3 bosses on Merciless', title='the Merciless', count=3)
feat('again_louder', 'Once More, but Louder', 'Win a fight the museum shows once more', title='the Regular')
feat('standing_ovation', 'Season Ticket', 'Win 10 fights the museum shows once more', title='Friend of the House', count=10)
feat('name_taker', 'Taking Names', 'Beat 25 creatures with a name of their own', title='Taker of Names', count=25)
feat('stop_thief', 'Stop, Thief', 'Catch 3 treasure thieves before they are gone', count=3)
feat('good_boots', 'Good Boots', 'Find 20 places', count=20)
feat('better_boots', 'Better Boots', 'Find 80 places', title='the Well-Travelled', count=80)
feat('all_doors', 'Every Door There Is', 'Set foot in 11 worlds', title='of All Doors', count=11)
feat('good_with_names', 'Good with Names', 'Talk to 60 people', title="Everybody's Friend", count=60)
feat('bestiary', 'Field Notes', 'Meet 100 kinds of creatures', title='the Curious', count=100)
feat('odd_collection', 'An Odd Collection', 'Own 5 relics', count=5)
feat('needs_a_bigger_wall', 'Needs a Bigger Wall', 'Own 25 relics', title='the Collector', count=25)
feat('hold_on', 'Hold On', 'Choose to keep, in four worlds', title='the Keeper', count=4)
feat('let_go', 'Let Go', 'Choose to free, in four worlds', title='the Open Hand', count=4)
feat('go_halves', 'Go Halves', 'Choose to share, in four worlds', title='the Fair', count=4)
feat('own_handwriting', 'Own Handwriting', 'Have your name on 5 best lists', title='the Record Holder', count=5)
feat('stairs_are_slow', 'Stairs Are Slow', 'Jump off a wall 50 times', count=50)
feat('free_heating', 'Free Heating', 'Let warm air carry you 10 times', title='the Light', count=10)
feat('walks_it_off', 'Walks It Off', 'Die 10 times and come back 10 times', title='the Persistent', secret=True, count=10)


if (Path(__file__).parent / 'worldkeepers_helpers.py').exists(): import worldkeepers_helpers
