"""Buildings of the Last Migration: the walking town at five camps, Bide under the Heath, and what lies along the roads."""
import math, re
import numpy as np
from wk import *
from grid import solid

MEANT = [('kite_camp', None, 'loose', 'kites in the wind'), ('heel_lake', None, 'loose:spruce_planks', 'rafts on the water'), ('bide', None, 'edge', 'whoever falls there falls slowly, LastMigration.bide'),
         ('laydown', (-48, 6, -48, 48, 6, 48), 'edge:spruce_slab', 'the roofs of the porches: whoever stands there has climbed onto a roof'), ('yonder', (-12, 3, 4, 3, 3, 26), 'edge:amble_hide', 'the feet of the beast, three high')]

CAMPS = {'kettle': ('Kettle Ford', 45), 'toll': ('The Toll Camp', 117), 'bend': ('The Long Bend', 189), 'heel': ('Heel Lake Camp', 261), 'turn': ('The Turn', 333)}
LINE = ['drum', 'kitchen', 'wright', 'stores', 'school', 'map', 'sick', 'lamp']
C, D, G = 63, 50, 3                                     # middle of a camp, distance of the beasts from it, ground row
SPOTS = dict(zip(LINE, [(-D, -13, 3), (-D, 39, 3), (-13, D, 2), (39, D, 2), (D, 13, 1), (D, -39, 1), (13, -D, 0), (-39, -D, 0)]))
STAND = dict(fire=(0, 9), gerda=(-10, -5), board=(-13, 3), dob=(-25, 24), marl=(6, 9), iddo=(27, 13), rolf=(-22, -24), ottoline=(-9, 27), wick=(-28, -28), wen=(27, -27), pim=(24, 19), crane=(30, 2))
BOARDS = dict(drum='board_red', kitchen='board_ochre', wright='board_blue', stores='board_green', school='board_bone', map='board_blue', sick='board_bone', lamp='board_red')
ROOFS = dict(drum='slate_shingle', kitchen='red_felt', wright='tread_felt', stores='slate_shingle', school='red_felt', map='board_bone', sick='board_green', lamp='board_ochre')
GROUND = mix(('road_earth', 6), ('coarse_dirt', 2), ('gravel', 1))
WALL = mix(('road_slate', 5), ('stone', 1), ('cobblestone', 2))
POST = 'rope_beam[axis=y]'
# more lamps where it was too dark (tools/light.py), for g.lamps
LAMPS = {'bide': '-14,-59,7,p 11,-59,14,p -61,-5,7,h0 4,-59,16,p -12,-59,10,p -38,-25,30,p -4,-59,18,p 10,-59,11,p -61,-6,-9,h0 -18,-59,5,p',
         'turn': '-72,2,-75,f -76,1,-73,h0 -84,1,-82,h0 -69,1,-74,h0 -75,6,-73,h0',
         'bend': '-5,1,1,p 11,1,1,p 79,4,-10,h4 -4,1,7,p',
         'yonder': '15,16,0,l -43,1,1,l 26,1,9,l -58,1,-3,l 18,1,2,l 38,1,3,l -32,1,3,l 6,1,20,l -27,1,-19,l 4,29,22,l -21,1,18,l 39,1,-6,l 17,1,-4,l -2,1,-6,l -42,2,-7,l 9,1,3,l 3,1,-20,l -16,1,2,l 46,1,4,l -2,66,6,h0 4,17,1,l 1,22,7,h0 -14,66,-6,h0 20,1,8,l -16,78,-5,l -9,16,5,h4 -16,1,21,l -36,1,16,l -60,1,7,l 25,1,-8,l -19,72,-4,h0 -39,1,-17,l -37,1,6,l 9,1,15,l 32,1,7,l -61,1,-10,l -25,1,21,l'}


def span(g, X, Z, y0, y1, m):
    """Fills columns from y0 to y1, each with its own heights."""
    y0, y1 = np.broadcast_to(y0, X.shape), np.broadcast_to(y1, X.shape)
    if X.size:
        for y in range(int(y0.min()), int(y1.max()) + 1): k = (y0 <= y) & (y <= y1); g.put(X[k], np.full(int(k.sum()), y), Z[k], m)


def stair_sign(g, x, y, z, facing):
    """The small painted stair on every house of Overmorrow."""
    f = g._frame(x, y, z, facing)
    g.fill([f(i, j) for i in range(-1, 2) for j in range(3)], 'board_bone'); g.fill([f(-1, 0), f(0, 0), f(1, 0), f(0, 1), f(1, 1), f(1, 2)], 'red_felt')


def table(g, x, y, z, w=2, d=1, m='spruce', **k): g.table(x, y, z, w, d, m, **k); g.box(x, y, z, x + w - 1, y, z + d - 1, 'camp_table')


def tie(g, x, y, z, m, d=1, most=30):
    """From here up (d=1) or down (d=-1) to whatever comes first, so that nothing hangs in the air."""
    n = 0
    while n < most and g.free(x, y + d * n, z): n += 1
    if 0 < n < most: g.box(x, y, z, x, y + d * (n - 1), z, m)


def guard(g, x0, y0, z0, x1, y1, z1, fall=4, m='spruce_planks', rail='spruce_fence'):
    """Wherever one could walk off a made floor in this box and fall: a board beside it and a rail on the board."""
    base = g.base[1]; hard = lambda x, y, z: (g.get(x, y, z) is None and y <= base) or not g.free(x, y, z) and solid(g.get(x, y, z)); add = set()
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(y0, y1 + 1):
                f = g.get(x, y - 1, z)
                if not f or not re.search('planks|stairs|slab|beam|board_|road_|felt', f) or hard(x, y, z) or hard(x, y + 1, z): continue
                for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if all(g.free(x + a, y + k, z + b) and not hard(x + a, y + k, z + b) for k in range(-fall, 2)): add.add((x + a, y, z + b))
    for x, y, z in add: g.set(x, y - 1, z + 0, m)
    for x, y, z in add: g.set(x, y, z, rail)


def fallen(g):
    """Takes away what holes and weather have cut off from the ground."""
    from scipy import ndimage
    lab, n = ndimage.label(g.a > 1, np.ones((3, 3, 3))); held = np.zeros(n + 1, bool); held[np.unique(lab[:, :g.base[1] + 2])] = True; g.a[(lab > 0) & ~held[lab]] = 1


def hut(g, x0, y, z0, x1, z1, wall, roof, door='south', h=5, along='x', lamp='amber_lamp', doorx=None):
    """A painted house: y is its floor. Everything Overmorrow builds looks like this, on a beast or off it."""
    g.box(x0, y, z0, x1, y, z1, 'spruce_planks'); g.box(x0 + 1, y + 1, z0 + 1, x1 - 1, y + h + 1, z1 - 1, 'air'); g.walls(x0, y + 1, z0, x1, y + h, z1, wall)
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, y + 1, z, x, y + h, z, POST)
    g.walls(x0, y + h, z0, x1, y + h, z1, 'rope_beam[axis=x]')
    g.gable(x0, y + h + 1, z0, x1, z1, roof, along, 1, 1, wall=wall)
    cx, cz = doorx or (x0 + x1) // 2, (z0 + z1) // 2; dx, dz = {'south': (cx, z1), 'north': (cx, z0), 'east': (x1, cz), 'west': (x0, cz)}[door]
    for f, n, fixed in (('south', x1 - x0, z1), ('north', x1 - x0, z0), ('east', z1 - z0, x1), ('west', z1 - z0, x0)):
        for t in range(3, n - 1, 5):
            x, z = (x0 + t, fixed) if f in ('south', 'north') else (fixed, z0 + t)
            if f == door and abs(x - dx) + abs(z - dz) < 4: continue
            g.window(x, y + 2, z, 2, 2, f, 'glass_pane', None, style='flat', sill=False, shutters='spruce')
    g.door(dx, y + 1, dz, 'spruce', door, frame=POST); f = g._frame(dx, y + 1, dz, door); g.set(*f(2, 2, 1), lamp)
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2; tie(g, mx, y + h + 1, mz, 'chain'); g.set(mx, y + h, mz, lamp)
    return dx, dz


def hearth(g, x, y, z, facing='south', pipe=9):
    """A stove without a container in it, so that nothing can be lost when the house is packed."""
    f = g._frame(x, y, z, facing); g.fill([f(i, j) for i in (-1, 0, 1) for j in (0, 1)], 'bricks'); g.set(*f(0, 0), 'campfire[lit=true]'); g.set(*f(-1, 1), 'water_cauldron[level=3]'); g.set(*f(1, 1), 'cauldron'); g.set(*f(0, 1), 'iron_trapdoor[half=bottom,open=false]'); g.fill([f(0, j, -1) for j in range(pipe)], 'bricks')


def crates(g, x, y, z, n=5): g.crates(x, y, z, n, mix(('packing_crate[axis=y]', 3), ('packing_crate[axis=x]', 2), ('hay_block', 1)))
def books(g, x, y, z, w, h, facing): g.shelf(x, y, z, w, h, facing, m=mix(('bookshelf', 1)))


def furnish(g, k, x0, y, z0, x1, z1):
    """Inside of the eight houses, y is the cell above the floor. The door is in the south wall."""
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2; bed = lambda x, z, c: g.bed(x, y, z, 'south', c, side=False)
    g.rug(mx - 3, y, mz - 2, mx + 3, mz + 2, {'drum': 'red', 'kitchen': 'orange', 'wright': 'gray', 'stores': 'brown', 'school': 'green', 'map': 'light_blue', 'sick': 'white', 'lamp': 'yellow'}[k])
    if k == 'drum':
        table(g, mx - 1, y, mz, 3, 2, 'spruce'); bed(x0 + 1, z0 + 1, 'red'); books(g, x1 - 3, y, z0 + 1, 3, 3, 'south'); g.set(x1 - 1, y, mz + 2, 'road_drum'); g.set(x0 + 5, y, z0 + 1, 'law_board'); g.banner(x0 + 1, y + 4, mz, 'red', 'east', 3)
    if k == 'kitchen':
        hearth(g, x0 + 3, y, z0 + 2, 'south', 12); hearth(g, x0 + 8, y, z0 + 2, 'south', 12); table(g, mx - 3, y, mz + 1, 7, 2, 'spruce'); crates(g, x1 - 2, y, z0 + 2, 6); [(g.set(x1 - 1, y + 1, z, 'spruce_slab[type=top]'), g.set(x1 - 1, y + 2, z, 'potted_fern')) for z in (mz, mz + 2)]; [(g.set(mx - 3 + 2 * i, y + 3, mz - 2, 'hay_block' if i % 2 else 'dried_kelp_block'), tie(g, mx - 3 + 2 * i, y + 4, mz - 2, 'chain')) for i in range(4)]
    if k == 'wright':
        g.ring(x1 - 1, y + 2, mz, 2, 'rope_beam', axis='x'); g.set(x1 - 1, y + 2, mz, 'harness'); [g.set(x0 + 1 + i, y, z0 + 1, b) for i, b in enumerate(('smithing_table', 'crafting_table', 'stonecutter[facing=south]', 'anvil[facing=east]', 'grindstone[face=floor,facing=south]'))]; bed(x1 - 1, z0 + 1, 'blue'); g.box(mx - 2, y, mz, mx + 2, y, mz, 'rope_beam[axis=x]'); g.box(x0 + 1, y, mz + 1, x0 + 2, y + 2, mz + 3, 'harness')
    if k == 'stores':
        for x in range(x0 + 1, x1, 3): crates(g, x, y, z0 + 1, 6)
        [g.box(x1 - 1, y, z, x1 - 1, y + int(h), z, 'packing_crate[axis=y]') for z, h in zip(range(z0 + 2, z1 - 1), (2, 1, 2, 0, 1, 2, 1, 0, 1, 1))]; g.box(x0 + 1, y, mz, x0 + 2, y + 1, mz + 3, 'hay_block'); g.box(mx - 1, y, mz - 1, mx + 1, y, mz, 'white_wool')
    if k == 'school':
        [g.chair(x, y, z, 'north', 'spruce') for x in range(x0 + 3, x1 - 2, 2) for z in (mz, mz + 2, mz + 4)]; g.box(mx - 3, y + 1, z0 + 1, mx + 3, y + 3, z0 + 1, 'green_terracotta'); g.box(mx - 3, y, z0 + 1, mx + 3, y, z0 + 1, 'spruce_slab[type=top]'); books(g, x0 + 1, y, mz, 5, 3, 'east'); g.set(x1 - 1, y, z0 + 1, 'cartography_table')
    if k == 'map':
        g.set(mx, y, mz, 'map_table'); g.mark('point:map_table', mx, y, mz + 1); bed(x1 - 1, z0 + 1, 'light_blue'); books(g, x0 + 3, y, z0 + 1, 4, 2, 'south')
        for z in range(z0 + 2, z1 - 1, 3):
            for x, q in ((x0 + 1, 1), (x1 - 1, -1)):
                if x == x1 - 1 and z < z0 + 4: continue
                g.box(x, y + 1, z - 1, x, y + 3, z + 1, 'board_ochre'); g.set(x, y + 2, z, 'blank_ground')
    if k == 'sick':
        for i, x in enumerate(range(x0 + 2, x1, 4)): bed(x, z0 + 1, 'white'); g.box(x + 2, y, z0 + 1, x + 2, y + 2, z0 + 2, 'white_stained_glass_pane'); g.set(x + 1, y, z0 + 1, 'potted_white_tulip')
        table(g, x1 - 3, y, mz + 2, 2, 1, 'spruce'); g.set(x0 + 1, y, mz + 2, 'water_cauldron[level=3]'); g.set(x0 + 1, y, mz + 3, 'composter')
    if k == 'lamp':
        bed(x0 + 1, z0 + 1, 'yellow'); g.box(mx, y, z0 + 2, mx, y + 10, z0 + 2, 'rope_beam[axis=y]'); g.ladder(mx, y, z0 + 3, 11, 'south'); [g.set(x1 - 1, y + j, z, 'amber_lamp' if (j + z) % 2 else 'glass') for j in (0, 1, 2) for z in range(z0 + 2, mz + 2)]; table(g, x0 + 3, y, mz + 3, 2, 1, 'spruce')


_beasts = {}


def beast(kind):
    """A kneeling amble, nose to the east, with a whole house strapped to its back. 48 long."""
    if kind in _beasts: return _beasts[kind]
    g = Grid((48, 46, 30), (24, 0, 13), seed=len(kind) * 7 + ord(kind[0])); z0 = 13; hide = mix(('amble_hide', 9), ('brown_terracotta', 1))
    body = lambda X, Y, Z: abs((X - 18.5) / 16.5) ** 3 + abs((Z - z0) / 8.8) ** 2.6 + abs((Y - 6) / 6.9) ** 3 <= 1
    g.where(1, 1, 2, 36, 12, 24, body, hide); g.where(1, 1, 2, 36, 3, 24, body, 'amble_belly')
    for x in (9, 28): g.where(x - 9, 1, 2, x + 9, 12, 24, lambda X, Y, Z: ((X - x) / 7.5) ** 2 + ((Z - z0) / 10.2) ** 2 + ((Y - 6) / 6.4) ** 2 <= 1, hide)
    for x in (8, 18, 28):                                # six folded legs, toes forward
        for s in (-1, 1) if x > 8 else (-1,):           # the hind leg beside the stair is tucked in
            q = z0 + s * 9; g.sphere(x, 3, q, 3.4, hide, squash=.95); g.box(x + 2, 1, q - 1, x + 5, 2, q + 1, 'amble_hide'); g.box(x + 5, 1, q - 2, x + 6, 2, q + 2, 'amble_toe'); [g.set(x + 7, 1, q + i, 'amble_toe_stairs[facing=west]') for i in (-2, 0, 2)]
    for x in (13, 25): g.where(x, 1, 2, x + 1, 12, 24, lambda X, Y, Z: body(X, Y, Z) & ~(abs((Z - z0) / 7.6) ** 2.6 + abs((Y - 6) / 5.8) ** 3 <= .93), 'harness')
    g.line((32, 9, z0), (40, 5, z0), hide, 3.6); g.line((33, 12, z0), (39, 8, z0), 'amble_belly', 1)
    g.where(35, 1, 6, 47, 10, 20, lambda X, Y, Z: ((X - 41) / 5) ** 2 + ((Y - 4.8) / 4.2) ** 2 + ((Z - z0) / 4.2) ** 2 <= 1, hide); g.where(42, 1, 8, 47, 5, 18, lambda X, Y, Z: ((X - 43.5) / 3.2) ** 2 + ((Y - 3.2) / 2.6) ** 2 + ((Z - z0) / 3.3) ** 2 <= 1, 'amble_belly')
    for s in (-1, 1): g.box(42, 6, z0 + s * 4, 43, 6, z0 + s * 4, 'amble_eye'); g.set(46, 4, z0 + s, 'black_terracotta'); g.box(38, 5, z0 + s * 5, 40, 7, z0 + s * 5, hide); g.box(37, 3, z0 + s * 6, 39, 6, z0 + s * 6, 'amble_hide')
    g.box(40, 2, z0 - 1, 40, 9, z0 + 1, 'harness'); g.set(41, 1, z0, 'gold_block'); g.line((3, 9, z0), (0, 2, z0), hide, 1); g.sphere(1, 2, z0, 1.5, 'amble_belly')
    # the deck
    for z in (5, 13, 21): g.box(7, 12, z, 32, 12, z, 'rope_beam[axis=x]')
    g.box(7, 13, 4, 32, 13, 22, 'spruce_planks'); g.walls(7, 13, 4, 32, 13, 22, 'rope_beam[axis=x]'); g.railing([(7, 14, 22), (7, 14, 4), (32, 14, 4), (32, 14, 22), (24, 14, 22)], 'spruce_fence')
    g.stairs(6, 1, 23, 13, BOARDS[kind], 'east', 2); g.box(19, 13, 23, 23, 13, 24, 'spruce_planks'); g.box(7, 14, 22, 18, 14, 22, 'spruce_fence'); g.box(19, 14, 22, 23, 15, 22, 'air'); g.box(24, 14, 23, 24, 14, 24, 'spruce_fence'); [g.box(x, 1, 24, x, 12, 24, POST) for x in (20, 23)]
    for x, z in ((7, 4), (32, 4), (32, 22), (7, 22)): g.box(x, 14, z, x, 16, z, 'spruce_fence'); g.set(x, 17, z, 'amber_lamp')
    for x in (10, 22, 30): g.box(x, 8, 2, x + 2, 10, 3, 'packing_crate[axis=x]'); g.box(x, 11, 3, x, 13, 3, 'chain')   # what hangs on the outer flank
    g.box(14, 8, 2, 19, 9, 3, 'red_felt'); [g.box(x, 10, 3, x, 13, 3, 'chain') for x in (14, 19)]
    hut(g, 12, 13, 6, 28, 20, BOARDS[kind], ROOFS[kind], 'south', 5, 'x', doorx=21); furnish(g, kind, 12, 14, 6, 28, 20); g.mark(f'point:in_{kind}', 21, 14, 18); stair_sign(g, 15, 16, 21, 'south'); g.set(21, 14, 21, 'air')
    if kind == 'drum': g.box(30, 13, 9, 36, 13, 17, 'spruce_planks'); g.cyl(33, 14, 13, 3, 4, 'red_felt'); g.cyl(33, 18, 13, 3, 1, 'board_bone'); g.cyl(33, 15, 13, 3, 1, 'harness', 1); g.cyl(33, 17, 13, 3, 1, 'harness', 1)
    if kind == 'kitchen': [g.chimney(x, 25, 7, 8, 'bricks') for x in (15, 20)]
    if kind == 'wright': g.box(12, 28, 13, 40, 28, 13, 'rope_beam[axis=x]'); g.box(38, 20, 13, 38, 27, 13, 'chain'); g.set(38, 19, 13, 'packing_crate'); g.box(20, 24, 13, 20, 30, 13, POST)
    if kind == 'stores': [g.box(x, 24, z, x + 2, 26, z + 2, 'packing_crate[axis=y]') for x, z in ((14, 9), (18, 14), (23, 10))]; g.box(24, 24, 15, 27, 25, 17, 'hay_block')
    if kind == 'school': [(g.box(x, 27, z, x, 32, z, POST), tie(g, x, 26, z, POST, -1)) for x in (18, 22) for z in (11, 15)]; g.hip(18, 33, 11, 22, 15, 'red_felt'); g.set(20, 31, 13, 'bell[attachment=ceiling]'); g.box(18, 32, 11, 22, 32, 15, 'spruce_planks')
    if kind == 'map': [g.banner(x, 22, 21, 'white', 'south', 5, 1, 'light_blue') for x in (25,)]; g.box(20, 28, 13, 20, 36, 13, POST); tie(g, 20, 27, 13, POST, -1); g.box(16, 32, 13, 19, 35, 13, 'board_bone'); g.set(17, 34, 13, 'red_felt')
    if kind == 'sick': g.box(20, 28, 13, 20, 33, 13, 'red_felt'); tie(g, 20, 27, 13, 'red_felt', -1); g.box(18, 31, 13, 22, 31, 13, 'red_felt')
    if kind == 'lamp': g.box(20, 27, 13, 20, 33, 13, POST); tie(g, 20, 26, 13, POST, -1); g.box(17, 33, 10, 23, 33, 16, 'spruce_planks'); g.box(18, 34, 11, 22, 38, 15, 'amber_lamp'); [g.box(x, 34, z, x, 39, z, 'harness') for x in (17, 23) for z in (10, 16)]; g.hip(17, 40, 10, 23, 16, 'slate_shingle'); g.railing([(17, 34, 11), (17, 34, 15)], 'spruce_fence')
    guard(g, 5, 2, 22, 24, 15, 24); guard(g, 33, 14, 8, 36, 14, 18)
    _beasts[kind] = g; return g


def feature(g, camp, x, z, y=G):
    """What each camp is known by. The same before and after the town has left."""
    if camp == 'kettle':                                 # a kettle big enough to sleep in
        for a in range(3): b = a * 2.094; g.line((x + 9 * math.cos(b), y, z + 9 * math.sin(b)), (x, y + 22, z), 'rope_beam', .9)
        g.box(x, y + 15, z, x, y + 21, z, 'chain'); g.sphere(x, y + 7, z, 7, mix(('road_slate', 5), ('stone', 1)), t=1.6, squash=.85, inside='air'); g.cyl(x, y + 12, z, 7, 3, 'air'); g.ring(x, y + 11, z, 6, 'polished_andesite', 2); g.disc(x, y + 2, z, 4, 'spruce_planks'); g.disc(x, y + 1, z, 4, 'road_slate')
        for a in range(3): b = a * 2.094; g.line((x + 6 * math.cos(b), y + 11, z + 6 * math.sin(b)), (x, y + 22, z), 'rope_beam', .9)   # the kettle was cut out of its own legs
        g.box(x - 1, y + 2, z + 4, x + 1, y + 2, z + 7, 'spruce_planks'); g.arch(x, y + 3, z + 7, 3, 4, 'polished_andesite', 'south', 4); g.stairs(x, y + 1, z + 9, 2, 'road_slate', 'north', 3); g.bed(x - 3, y + 3, z - 2, 'south', 'red', side=False); g.rug(x - 1, y + 3, z - 1, x + 2, z + 2, 'orange'); g.set(x + 3, y + 3, z - 2, 'packing_crate'); g.box(x, y + 11, z - 6, x, y + 11, z - 6, 'amber_lamp'); g.line((x - 7, y + 8, z), (x - 11, y + 11, z), 'road_slate', 1); g.mark('point:kettle_inside', x, y + 3, z + 1)
    if camp == 'toll':                                   # scales for a whole cart
        g.box(x, y + 1, z, x, y + 13, z, POST); g.box(x - 9, y + 13, z, x + 9, y + 13, z, 'rope_beam[axis=x]'); g.set(x, y + 14, z, 'gold_block')
        for s, h in ((-1, 3), (1, 6)): g.box(x + s * 8, y + h + 1, z, x + s * 8, y + 12, z, 'chain'); g.disc(x + s * 8, y + h, z, 3, 'road_slab_stone'); g.ring(x + s * 8, y + h + 1, z, 3, 'spruce_slab')
        crates(g, x - 8, y + 4, z + 1, 5); g.sphere(x + 8, y + 8, z + 1, 1.4, 'road_slate'); g.disc(x, y, z, 5, 'road_slab_stone')
    if camp == 'bend':                                   # a signpost for everywhere
        g.box(x, y + 1, z, x, y + 19, z, 'rope_beam[axis=y]'); g.box(x + 1, y + 1, z, x + 1, y + 8, z, POST); g.set(x, y + 20, z, 'amber_lamp')
        for i in range(14): a = i * 2.4; h = y + 5 + i; L = 4 + i % 3; g.line((x + math.cos(a), h, z + math.sin(a)), (x + math.cos(a) * L, h, z + math.sin(a) * L), ('board_red', 'board_blue', 'board_green', 'board_ochre', 'board_bone')[i % 5])
        g.rocks(x, y + 1, z + 1, 2, WALL)
    if camp == 'heel':                                   # ladders tied to nothing
        for s in (-1, 1): g.line((x + s * 9, y, z), (x + s * 6, y + 20, z), WALL, 2.4)
        g.line((x - 6, y + 20, z), (x, y + 25, z), WALL, 2.2); g.line((x + 6, y + 20, z), (x, y + 25, z), WALL, 2.2)
        for i, a in enumerate((-4, -1, 2, 5)): g.box(x + a, y + (1 if a == -1 else 5 + i * 2), z + 1, x + a, y + 23, z + 1, 'air'); g.box(x + a, y + (1 if a == -1 else 5 + i * 2), z, x + a, y + 22, z, 'spruce_planks'); g.ladder(x + a, y + (1 if a == -1 else 5 + i * 2), z + 1, 23 - (0 if a == -1 else 4 + i * 2), 'south')
        g.box(x - 3, y + 25, z + 1, x + 1, y + 28, z + 3, 'air'); g.box(x - 3, y + 24, z + 1, x + 1, y + 24, z + 3, 'spruce_planks'); g.box(x - 1, y + 24, z + 1, x - 1, y + 24, z + 1, 'ladder[facing=south]'); g.mark('point:ladder_top', x - 3, y + 25, z + 2); guard(g, x - 4, y + 24, z - 1, x + 2, y + 27, z + 4)
    if camp == 'turn':                                   # the oldest fire ring
        g.disc(x, y - 1, z, 9, 'coarse_dirt'); g.disc(x, y, z, 8, 'air'); g.disc(x, y - 1, z, 7, mix(('gray_concrete_powder', 3), ('gravel', 1), ('coal_block', 1))); g.ring(x, y, z, 9, WALL, 1.6)
        for i in range(16): a = i * math.pi / 8; g.box(x + 9 * math.cos(a), y + 1, z + 9 * math.sin(a), x + 9 * math.cos(a), y + 1 + i % 3, z + 9 * math.sin(a), WALL)
        for i in range(5): a = i * 1.3; g.line((x + 5 * math.cos(a), y, z + 5 * math.sin(a)), (x - 2 * math.cos(a), y + 3, z - 2 * math.sin(a)), 'stripped_dark_oak_log', .6)
        g.mark('item:lost_spoon', x + 4, y, z + 4); g.mark('point:old_fire', x + 4, y, z + 5)


def camp(g, name, town, around=True):
    """town: the houses that are here. Empty: only what they left."""
    y = G; g.box(0, y + 1, 0, 126, 47, 126, 'air'); n = lambda X, Z: g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 9, 4)
    g.where(0, y, 0, 126, y, 126, lambda X, Y, Z: (abs(np.hypot(X - C, Z - C) - 53 + 5 * n(X, Z)) < 3.2) | ((abs(np.sin(4 * np.arctan2(Z - C, X - C))) * np.hypot(X - C, Z - C) / 4 < 1.8 + n(X, Z)) & (np.hypot(X - C, Z - C) < 55)), GROUND)
    g.where(0, y, 0, 126, y, 126, lambda X, Y, Z: np.hypot(X - C, Z - C) + 9 * n(X, Z) < 38, GROUND)
    g.where(0, y, 0, 126, y, 126, lambda X, Y, Z: np.hypot(X - C, Z - C) + 5 * n(X, Z) < 15, mix(('road_slab_stone', 3), ('road_earth', 2)))
    lamp = 'amber_lamp' if town else 'amber_lamp_out'; lit = 'true' if town else 'false'
    # the common fire
    g.disc(C, y, C, 5, 'gravel'); g.disc(C, y - 1, C, 3, 'coarse_dirt'); g.disc(C, y, C, 3, 'coal_block' if town else 'gray_concrete_powder'); g.ring(C, y + 1, C, 4, 'road_slate_slab[type=bottom]')
    [g.set(C + a, y + 1, C + b, f'campfire[lit={lit}]') for a in range(-2, 3) for b in range(-2, 3) if abs(a) + abs(b) < 4 and (town or (a + 2 * b) % 3 == 0)]
    if town: g.line((C - 2, y + 2, C - 2), (C + 1, y + 5, C + 1), 'stripped_oak_log'); g.line((C + 2, y + 2, C - 1), (C - 1, y + 5, C + 1), 'stripped_oak_log')
    for i in range(8):
        a = i * math.pi / 4 + .39; x, z = C + round(9 * math.cos(a)), C + round(9 * math.sin(a)); along = abs(math.sin(a)) > .7
        if town or i % 3: g.box(x - along, y + 1, z - (not along), x + along, y + 1, z + (not along), f'stripped_spruce_log[axis={"x" if along else "z"}]')
    # mast with its strings of lamps
    mx, mz = C + 2, C - 13; g.box(mx, y + 1, mz, mx, y + (28 if town else 9), mz, POST); g.disc(mx, y, mz, 2, 'road_slab_stone')
    if town:
        g.sphere(mx, y + 29, mz, 1.5, 'amber_lamp'); g.box(mx, y + 31, mz, mx, y + 35, mz, 'spruce_fence'); g.box(mx + 1, y + 33, mz, mx + 5, y + 35, mz, 'red_felt')
        for a in range(8):
            q = a * math.pi / 4 + .2; e = (round(C + 37 * math.cos(q)), y + 17, round(C + 37 * math.sin(q))); tie(g, *e, POST, -1); lights(g, (mx, y + 27, mz), e, 5)
    for a, b in ((-17, 14), (17, 16), (-16, -15), (30, -10), (12, 28), (-30, 8)): g.box(C + a, y + 1, C + b, C + a, y + 4, C + b, 'spruce_fence'); g.set(C + a, y + 5, C + b, lamp)
    # drum stage and board
    g.box(C - 18, y + 1, C - 9, C - 11, y + 1, C - 1, 'spruce_planks'); g.walls(C - 18, y + 1, C - 9, C - 11, y + 1, C - 1, 'rope_beam[axis=x]'); g.box(C - 14, y + 1, C, C - 13, y + 1, C, 'spruce_slab[type=bottom]')
    if town: g.set(C - 14, y + 2, C - 5, 'road_drum'); g.set(C - 17, y + 2, C - 8, 'law_board'); g.banner(C - 18, y + 5, C - 5, 'red', 'east', 4)
    else: g.set(C - 17, y + 2, C - 8, 'milestone_post')
    if town:                                             # living room of a whole town
        table(g, C - 32, y + 1, C + 19, 9, 2, 'spruce'); hearth(g, C - 24, y + 1, C + 31, 'north', 3)
        for x, z, col in ((C + 14, C + 30, 'red_felt'), (C + 24, C + 27, 'board_ochre'), (C - 30, C - 14, 'board_blue')):    # awnings
            [g.box(x + a, y + 1, z + b, x + a, y + 4 + (b < 0), z + b, 'spruce_fence') for a in (-3, 3) for b in (-2, 2)]; [g.box(x - 3, y + 6 if b < 0 else y + 5, z + b, x + 3, y + 6 if b < 0 else y + 5, z + b, col if b % 2 else 'white_wool') for b in range(-2, 3)]; crates(g, x - 1, y + 1, z, 4); g.rug(x, y + 1, z - 1, x + 2, z + 1, 'brown')
        g.railing([(C - 34, y + 1, C - 36), (C - 24, y + 1, C - 36), (C - 24, y + 1, C - 28), (C - 34, y + 1, C - 28), (C - 34, y + 1, C - 36)], 'spruce_fence'); g.box(C - 33, y + 1, C - 35, C - 32, y + 1, C - 34, 'hay_block')
        for i in range(12): i % 3 != 2 and g.set(C + 20 + i, y + 4, C + 6, ('white_wool', 'red_felt', 'light_blue_wool', 'board_ochre')[i % 4]); g.set(C + 20 + i, y + 5, C + 6, 'chain[axis=x]')
        [g.box(x, y + 1, C + 6, x, y + 5, C + 6, 'spruce_fence') for x in (C + 19, C + 32)]
    else:                                                # cold: prints, ruts and what was forgotten
        for k, (a, b, t) in SPOTS.items():
            if k == 'map' and town is not None: continue
            ux, uz = ((1, 0), (0, 1), (-1, 0), (0, -1))[t]; x, z = C + a - 5 * ux, C + b - 5 * uz; rx, rz = (17, 9) if ux else (9, 17)
            g.where(x - 18, y, z - 18, x + 18, y, z + 18, lambda X, Y, Z: ((X - x) / rx) ** 2 + ((Z - z) / rz) ** 2 < 1, mix(('coarse_dirt', 3), ('road_earth', 3), ('packed_mud', 1)))
            for i in (-10, 0, 10):
                for s in (-1, 1): px, pz = x + ux * i + uz * s * 9, z + uz * i + ux * s * 9; g.disc(px, y, pz, 2, 'air'); g.disc(px, y - 1, pz, 2, 'coarse_dirt')
        for x, z, m in ((C + 13, C + 24, 'packing_crate'), (C - 21, C + 21, 'cauldron'), (C + 23, C + 13, 'spruce_stairs[facing=east]'), (C - 7, C + 14, 'potted_dead_bush'), (C + 31, C - 5, 'hay_block'), (C - 26, C + 29, 'tread_felt_slab')): g.set(x, y + 1, z, m)
        g.line((C - 20, y + 1, C + 30), (C - 14, y + 1, C + 34), 'spruce_fence')
        g.box(mx, y + 10, mz, mx, y + 21, mz, POST); g.set(mx, y + 22, mz, 'amber_lamp'); [g.box(mx + 1 + i, y + 18 - i // 3, mz + (i // 2) % 2, mx + 1 + i, y + 20 - (i * 5) % 3, mz + (i // 2) % 2, ('red_felt', 'kite_red')[i % 4 == 3]) for i in range(8)]
        [lights(g, (mx, y + 20, mz), (C + a, y + 6, C + b), 0, 0) for a, b in ((-17, 14), (17, 16), (-16, -15))]
        for i in range(70):
            a, r = i * 2.4, 14 + i * .62; X, Z = C + r * math.cos(a), C + r * math.sin(a); g.get(X, y + 1, Z) in (None, 'air') and g.set(X, y + 1, Z, ('heath_tuft', 'short_grass', 'road_slate_slab[type=bottom]', 'dead_bush')[i % 4])
    feature(g, name, C + 20, C - 17)
    for k in town or ():
        a, b, t = SPOTS[k]; g.paste(beast(k), C + a, y, C + b, t)
    kit(g, name, bool(town))
    if not around and name == 'heel': g.mark('point:heel_maps', C + 40, y + 1, C - 58)   # foot of the stairs to the Map House, which only stands here after Number Six
    if around: big, base = round_about(name); merge(g, big, (base[0] - C, base[1] - G, base[2] - C))
    for who, (a, b) in STAND.items():
        g.mark(f'point:{name}_{who}', C + a, y + 1, C + b)
        for h in (1, 2, 3): g.get(C + a, y + h, C + b) not in (None, 'air') and g.set(C + a, y + h, C + b, 'air')


# --- the land round the camps ---------------------------------------------------------------------------------------------
# Every camp has its own place: size of the whole building and its middle. The town itself is the inner 127 blocks.
LAND = {'kettle': ((191, 92, 191), (95, 28, 95)), 'toll': ((191, 74, 191), (95, 4, 95)), 'bend': ((191, 88, 191), (95, 4, 95)), 'heel': ((191, 66, 191), (95, 14, 95)), 'turn': ((191, 84, 191), (95, 4, 95))}
SLATE_WALL = mix(('road_slate', 6), ('stone', 2), ('cobblestone', 1), ('tuff', 1)); RIB = mix(('old_rib', 6), ('bone_block', 2), ('yonder_moss', 1)); LINGER = weather('linger_brick', 'cobblestone', 'mossy_cobblestone', .4)
SHELF = mix(('shelf_rock', 7), ('orange_terracotta', 1), ('terracotta', 1))


def merge(g, big, d):
    """Adds what stands in the big grid wherever nothing stands here. d: this grid's corner in the big one."""
    s = tuple(slice(o, o + n) for o, n in zip(d, g.size)); v = big.a[s]; k = (v > 1) & (g.a <= 1)
    if d == (0, 0, 0): k = (v > 1) & (g.a <= 1)
    lut = np.array([0] + [g.id(n) for n in big.names], np.uint16); g.a[k] = lut[v[k]]


def field(g): return np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij')


def hills(g, y, where, high, top, under, cell=17, seed=3, sharp=1.0):
    """Rolling ground from y up where the test holds; it fades out at the edge of the grid, so no site ends in a line."""
    X, Z = field(g); n = g.noise(X * 1., Z * 1., cell, seed) * .65 + g.noise(X * 1., Z * 1., cell / 2.6, seed + 1) * .35; edge = np.minimum.reduce([X, Z, g.size[0] - 1 - X, g.size[2] - 1 - Z]); w = where(X, Z)
    h = np.round(np.clip((n * .5 + .5) ** sharp * high * np.clip(w, 0, 1) * np.clip(edge / 9, 0, 1), 0, 99)).astype(int); q = h > 0
    span(g, X[q], Z[q], y + 1, y + h[q], under); span(g, X[q], Z[q], y + h[q], y + h[q], top); return h


def sow(g, y, h, n, make, r0=66, r1=93, seed=1, keep=None):
    """Plants things on the hills, between two distances from the middle."""
    rng = np.random.default_rng(seed); cx, cz = g.size[0] // 2, g.size[2] // 2; done = []
    for _ in range(n * 12):
        if len(done) >= n: break
        x, z = (int(v) for v in rng.integers(6, g.size[0] - 6, 2))
        if max(abs(x - cx), abs(z - cz)) < r0 or max(abs(x - cx), abs(z - cz)) > r1 or keep and keep(x, z) or any(math.hypot(x - a, z - b) < 7 for a, b in done): continue
        done.append((x, z)); make(x, y + int(h[x, z]) + 1, z, len(done))


def grass(g, y, h, r0, plants, chance=.3, seed=2, keep=None):
    rng = np.random.default_rng(seed); X, Z = field(g); c = g.size[0] // 2; q = (np.maximum(abs(X - c), abs(Z - c)) > r0) & (rng.random(X.shape) < chance)
    if keep is not None: q &= ~keep(X, Z)
    for x, z in zip(X[q], Z[q]):
        t = y + int(h[x, z]) + 1; below = g.get(x, t - 1, z)
        if below in (None, 'dusk_grass', 'grass_block', 'moss_block', 'shelf_earth', 'coarse_dirt') and g.free(x, t, z): m = plants[int(rng.integers(len(plants)))]; g.set(x, t, z, m)


def windmill(g, x, y, z, h, color='sail_cloth', facing='south', turn=.4):
    """A tall mast tower with four real sails."""
    g.cone(x, y, z, 4, h, mix(('board_ochre', 3), ('spruce_planks', 2)), 2.2); g.cyl(x, y + h, z, 3.4, 1, 'rope_beam[axis=y]'); g.cone(x, y + h + 1, z, 3.4, 5, 'red_felt'); g.box(x - 1, y, z + 3, x + 1, y + 2, z + 5, 'air'); s = 1 if facing == 'south' else -1; f = z + s * 4; o = (x, y + h - 3, f); g.line((x, o[1], z), o, 'rope_beam[axis=z]')
    for q in range(4):
        a = turn + q * math.pi / 2; ux, uy = math.cos(a), math.sin(a); L = h * .62; g.line(o, (x + ux * L, o[1] + uy * L, f), 'stripped_spruce_log')
        for i in range(4, int(L)): [g.set(round(x + ux * i - uy * w), round(o[1] + uy * i + ux * w), f, color if (i + w) % 5 else 'spruce_fence') for w in range(1, 5)]


def lights(g, p, q, sag=4, every=5):
    """A string of lamps that never tears: where its height changes, the chain runs down as well."""
    n = int(math.dist(p, q)); run = f'chain[axis={"x" if abs(p[0] - q[0]) > abs(p[2] - q[2]) else "z"}]'; last = None
    for i in range(n + 1):
        t = i / max(1, n); x, y, z = (round(a + (b - a) * t) for a, b in zip(p, q)); y -= round(sag * 4 * t * (1 - t))
        if last:
            u, v, w = last; hi = max(v, y); k = (u, w) if y > v else (x, z)
            if x != u and z != w: g.soft(x, hi, w, run)
            for h in range(min(v, y), hi + 1): g.soft(k[0], h, k[1], 'chain' if h > min(v, y) else run)
        g.soft(x, y, z, run); last = (x, y, z); every and i % every == 2 and g.soft(x, y - 1, z, 'amber_lamp')


def land_kettle(g, cx, y, cz):
    """The ford lies in a gorge: rope bridges, a mill, a light on the far cliff."""
    X, Z = field(g); mid = cz - 80 + 5 * np.sin((X - cx) / 23.); d = Z - mid; along = np.clip((92 - abs(X - cx)) / 14, 0, 1); far = d < 0
    cliff = hills(g, y, lambda X, Z: np.where((Z - mid) < -8, 1.1 * along, 0), 13, 'dusk_grass', SLATE_WALL, 14, 4, .5)
    h = hills(g, y, lambda X, Z: np.where((np.maximum(abs(X - cx), Z - cz) > 66) & (Z > mid + 13), np.clip((np.maximum(abs(X - cx), Z - cz) - 66) / 8, 0, 1), 0), 6, 'dusk_grass', 'dirt', 19, 5); h = np.maximum(h, cliff)
    w = 8.5 * along + g.noise(X * 1., Z * 1., 6, 8) * 1.8 * along
    for dy in range(0, 25): q = abs(d) < w - dy * .13; q &= along > .15; span(g, X[q], Z[q], y - dy, y - dy, 'air')
    q = (abs(d) < w + 1.5) & (along > .15); span(g, X[q], Z[q], y - 26, y - 25, SLATE_WALL); q = (abs(d) < w - 2.5) & (along > .15); span(g, X[q], Z[q], y - 24, y - 22, 'water')
    rim = (abs(d) >= w - 3.4) & (abs(d) < w + 1.8) & (along > .15); 
    for dy in range(1, 25): k = rim & (abs(d) >= w - dy * .13); span(g, X[k], Z[k], y - dy, y - dy, SLATE_WALL)
    m = lambda x: round(cz - 80 + 5 * math.sin((x - cx) / 23.))
    for bx, sag in ((cx - 30, 3), (cx + 26, 4)):
        z = m(bx); top = y + int(max(0, h[bx, z - 13])); g.box(bx - 2, y + 1, z - 13, bx + 2, y + 16, z - 9, 'air'); g.box(bx - 3, y, z - 14, bx + 3, y, z - 9, 'spruce_planks'); g.box(bx - 3, y, z + 9, bx + 3, y, z + 14, 'spruce_planks'); g.bridge((bx, y, z - 10), (bx, y, z + 10), 'spruce_planks', 3, 'spruce_fence', sag)
        for s in (-1, 1):
            for e in (-10, 10): g.box(bx + s * 3, y + 1, z + e, bx + s * 3, y + 7, z + e, POST); g.set(bx + s * 3, y + 8, z + e, 'amber_lamp')
            lights(g, (bx + s * 3, y + 7, z - 10), (bx + s * 3, y + 7, z + 10), 1.4, 4)
        g.box(bx - 3, y + 7, z + 10, bx + 3, y + 7, z + 10, 'rope_beam[axis=x]')
        pass
    # Ford Light, on the far cliff between the bridges
    tx, tz = cx - 2, m(cx - 2) - 10; g.cyl(tx, y - 4, tz, 6.4, 18, SLATE_WALL); None
    for s, bx in ((1, cx - 30), (-1, cx + 26)):           # steps along the cliff from each bridge to the tower's foot
        zb = m(bx) - 12
        for i in range(1, 30):
            x, h_ = bx + s * (3 + i), min(i, 13)
            if abs(x - tx) < 6: break
            zc = round(zb + (tz - zb) * min(1, i / 18)); g.box(x, y + h_ + 1, zc - 1, x, y + h_ + 5, zc + 1, 'air'); g.box(x, y + h_ - 2, zc - 1, x, y + h_ - 1, zc + 1, SLATE_WALL); g.box(x, y + h_, zc - 1, x, y + h_, zc + 1, f'road_slate_stairs[facing={"east" if s > 0 else "west"}]' if i <= 13 else 'road_slab_stone')
    g.tower(tx, y + 14, tz, 4, 26, SLATE_WALL, 'slate_shingle', 'flat', 6, 'road_slab_stone', stair=True, door='north'); g.railing([(tx - 5, y + 41, tz - 5), (tx + 5, y + 41, tz - 5), (tx + 5, y + 41, tz + 5), (tx - 5, y + 41, tz + 5), (tx - 5, y + 41, tz - 5)], 'spruce_fence'); g.box(tx - 2, y + 41, tz - 2, tx + 2, y + 45, tz + 2, 'amber_lamp'); [g.box(tx + a, y + 41, tz + b, tx + a, y + 46, tz + b, 'harness') for a in (-3, 3) for b in (-3, 3)]; g.hip(tx - 3, y + 47, tz - 3, tx + 3, tz + 3, 'red_felt'); g.box(tx, y + 13, tz + 4, tx, y + 40, tz + 4, SLATE_WALL); g.box(tx - 1, y + 14, tz + 5, tx + 1, y + 16, tz + 6, 'air'); g.box(tx, y + 41, tz + 4, tx, y + 43, tz + 4, 'air'); g.ladder(tx, y + 14, tz + 5, 27, 'south'); g.box(tx, y + 41, tz + 5, tx, y + 42, tz + 5, 'air'); g.set(tx + 1, y + 24, tz + 1, 'amber_lamp'); tie(g, tx + 1, y + 25, tz + 1, 'chain'); guard(g, tx - 14, y + 13, tz - 8, tx + 12, y + 15, tz + 8); g.box(tx + 5, y + 12, tz - 5, tx + 5, y + 13, tz + 5, SLATE_WALL); g.box(tx + 6, y + 12, tz - 5, tx + 6, y + 12, tz - 4, SLATE_WALL); g.mark('chest:yonder', tx + 4, y + 41, tz); g.box(tx + 1, y + 40, tz - 4, tx + 3, y + 40, tz - 3, 'air') if False else None
    # the mill in the gorge
    x = cx + 58; z = m(x); g.box(x - 6, y - 3, z + 8, x + 6, y - 1, z + 17, SLATE_WALL); hut(g, x - 5, y, z + 9, x + 5, z + 17, 'board_blue', 'slate_shingle', 'south', 5, 'x'); g.ring(x, y - 13, z + 5, 11, 'rope_beam', 1.6, axis='z'); g.ring(x, y - 13, z + 5, 6, 'spruce_planks', 1, axis='z'); [g.line((x, y - 13, z + 5), (x + 11 * math.cos(a), y - 13 + 11 * math.sin(a), z + 5), 'spruce_planks') for a in np.linspace(0, math.pi * 2, 9)[:-1]]; g.box(x, y - 13, z + 5, x, y - 13, z + 9, 'rope_beam[axis=z]')
    # fish racks, nets, boats below
    for x in range(cx - 74, cx + 70, 23): z = m(x) + 16; g.box(x, y + 1, z, x, y + 4, z, 'spruce_fence'); g.box(x + 6, y + 1, z, x + 6, y + 4, z, 'spruce_fence'); g.box(x, y + 5, z, x + 6, y + 5, z, 'rope_beam[axis=x]'); [g.box(x + i, y + 3, z, x + i, y + 4, z, ('net_ladder[facing=south]', 'dried_kelp_block', 'net_ladder[facing=south]')[i % 3]) for i in range(1, 6)]
    for x in (cx - 55, cx + 8): z = m(x); g.sphere(x, y - 21, z, 3.4, 'spruce_planks', squash=.5); g.box(x - 2, y - 20, z - 1, x + 2, y - 18, z + 1, 'air'); g.box(x, y - 20, z, x, y - 15, z, 'spruce_fence'); g.box(x + 1, y - 17, z, x + 3, y - 15, z, 'kite_blue')
    keep = lambda x, z: abs(z - mid[x, z]) < 15 if np.ndim(x) == 0 else abs(z - mid) < 14
    sow(g, y, h, 22, lambda x, t, z, n: g.tree(x, t, z, ('willow', 'poplar', 'oak')[n % 3], 7 + n % 5, leaves='azalea_leaves' if n % 3 == 0 else None), 70, 90, 11, keep); sow(g, y, h, 14, lambda x, t, z, n: g.rocks(x, t, z, 2 + n % 2, WALL), 68, 92, 12, keep); grass(g, y, h, 66, ('short_grass', 'short_grass', 'fern', 'sorrel', 'lantern_reed[half=lower]'), .22, 3, keep)
    fix_reeds(g)


def fix_reeds(g):
    for name in ('lantern_reed', 'hat_high_grass'):
        for q in np.argwhere(g.a == g.id(f'{name}[half=lower]')):
            if q[1] + 1 < g.size[1] and g.free(q[0], q[1] + 1, q[2]): g.set(q[0], q[1] + 1, q[2], f'{name}[half=upper]')


def land_toll(g, cx, y, cz):
    """The camp behind the sails: a wall of cloth against a wind that never stops, and what the dust has already taken."""
    X, Z = field(g); r = np.hypot(X - cx, Z - cz); sq = np.maximum(abs(X - cx), abs(Z - cz)); h = hills(g, y, lambda X, Z: np.clip((sq - 66) / 9, 0, 1), 9, 'shelf_dust', 'shelf_dust', 15, 6, 1.2)
    for a, b, w, t in ((-80, -78, 11, 42), (78, -80, 13, 34), (82, 76, 9, 26), (-79, 79, 10, 20)):   # table rocks
        x, z = cx + a, cz + b; g.cone(x, y - 1, z, w * .72, t, SHELF, w * .55); g.where(x - w - 2, y + t - 4, z - w - 2, x + w + 2, y + t, z + w + 2, lambda X, Y, Z: np.hypot(X - x, Z - z) < w * .8 + (Y - y - t + 4) * .8, SHELF); g.where(x - w, y + t + 1, z - w, x + w, y + t + 1, z + w, lambda X, Y, Z: (np.hypot(X - x, Z - z) < w) & (g.noise(X * 1. + 0 * Z, Z * 1. + 0 * X, 4) > .2), 'dead_bush')
    for i in range(15):                                  # sails, an arc from west over north to east
        a = math.radians(176 + i * 13.4); x, z = cx + 76 * math.cos(a), cz + 76 * math.sin(a); t = y + 27 + (i % 3) * 4; g.box(x, y + 1, z, x, t, z, POST); g.set(x, t + 1, z, 'amber_lamp'); lights(g, (x + 7 * math.cos(a), y + 1, z + 7 * math.sin(a)), (x, t - 3, z), 0, 0)
        if i < 14 and i != 7:
            b = math.radians(176 + (i + 1) * 13.4); x2, z2 = cx + 76 * math.cos(b), cz + 76 * math.sin(b); col = ('sail_cloth', 'red_felt', 'sail_cloth', 'kite_blue', 'sail_cloth', 'kite_red')[i % 6]
            for k in range(1, 18):
                f = k / 18; bulge = 4.2 * math.sin(math.pi * f); mx, mz = x + (x2 - x) * f - bulge * math.cos((a + b) / 2), z + (z2 - z) * f - bulge * math.sin((a + b) / 2); lo = 5 + round(3 * math.sin(math.pi * f)); hi = 25 - round(4 * math.sin(math.pi * f)) + i % 3 * 3; g.box(mx, y + lo, mz, mx, y + hi, mz, col); g.set(mx, y + hi, mz, 'rope_beam[axis=x]')
    windmill(g, cx - 38, y + 1, cz + 82, 25, 'sail_cloth', 'north', .5); windmill(g, cx + 40, y + 1, cz + 83, 30, 'red_felt', 'north', .1)
    for a, b in ((-84, 30), (83, -28), (70, 30), (-70, -40)):   # carts up to the axle in dust
        x, z = cx + a, cz + b; t = y + int(h[x, z]); g.box(x - 4, t, z - 2, x + 4, t + 1, z + 2, 'spruce_planks'); g.walls(x - 4, t + 2, z - 2, x + 4, t + 2, z + 2, 'spruce_fence'); g.ring(x - 3, t + 1, z + 3, 2, 'rope_beam', axis='z'); g.ring(x + 3, t + 1, z + 3, 2, 'rope_beam', axis='z'); [g.box(x + i, t + 3, z - 2, x + i, t + 5, z - 2, 'sail_cloth') for i in (-3, -1, 0, 3)]; crates(g, x - 2, t + 2, z, 4); g.box(x + 4, t + 2, z - 1, x + 4, t + 2, z + 1, 'air'); [g.box(x + 5 + k, y + 1 + int(h[x + 5 + k, z + w]), z + w, x + 5 + k, t + 1 - k, z + w, 'shelf_dust') for k in range(5) for w in (-1, 0, 1) if y + int(h[x + 5 + k, z + w]) <= t - k]
    [g.box(cx - 78 + i, y + 1, cz + 29, cx - 78 + i, 7 - i, cz + 31, 'shelf_dust') for i in range(3)]
    g.mark('chest:luggage', cx - 81, y + int(h[cx - 84, cz + 30]) + 2, cz + 30)
    x, z = cx - 80, cz - 78; g.box(x + 8, y + 1, z, x + 8, y + 42, z, 'air'); g.box(x + 7, y + 1, z, x + 7, y + 42, z, 'shelf_rock'); g.ladder(x + 8, y + 1, z, 42, 'east'); g.box(x + 8, y + 39, z, x + 9, y + 42, z, 'air'); g.ladder(x + 8, y + 1, z, 42, 'east'); g.box(x - 1, y + 43, z - 1, x + 1, y + 43, z + 1, 'road_slate'); g.set(x, y + 44, z, 'campfire[lit=true,signal_fire=true]'); g.mark('chest:yonder', x - 4, y + 43, z + 2); g.set(x + 3, y + 43, z - 4, 'spruce_stairs[facing=south]')
    sow(g, y, h, 9, lambda x, t, z, n: (g.line((x, t, z), (x + 3, t + 8, z), 'acacia_log'), g._cloud(x + 3, t + 9, z, 4, 'acacia_leaves', .32)), 72, 90, 21); sow(g, y, h, 10, lambda x, t, z, n: g.rocks(x, t, z, 2 + n % 3, SHELF), 68, 92, 22); grass(g, y, h, 66, ('dead_bush', 'road_thistle', 'dead_bush', 'shelf_barley'), .05, 4)


def land_bend(g, cx, y, cz):
    """The camp lies in what is left of a beast nobody could have harnessed."""
    X, Z = field(g); sq = np.maximum(abs(X - cx), abs(Z - cz)); h = hills(g, y, lambda X, Z: np.clip((sq - 66) / 9, 0, 1), 7, 'dusk_grass', 'dirt', 18, 7)
    spine = lambda x: y + 70 - round(((x - cx + 6) / 92) ** 4 * 62)
    for x in range(cx - 90, cx + 74, 2): g.sphere(x, spine(x), cz, 3.4, RIB); x % 6 == 0 and g.line((x, spine(x), cz), (x - 4, spine(x) + 9, cz), RIB, 1.4)
    for n, x in enumerate(range(cx - 74, cx + 62, 17)):
        t = spine(x)
        for s in (-1, 1):
            short = n == 6 and s < 0; p = [(x, t, cz)] + [(x + 3 * k / 9, y + (t - y) * math.cos(k / 9 * 1.45) ** .55 + 1, cz + s * (12 + 75 * math.sin(k / 9 * 1.75) - (k == 9) * 3)) for k in range(1, 10)]; p[-1] = (x + 4, y - 1, cz + s * 74)
            for i, (a, b) in enumerate(zip(p, p[1:])):
                if short and i > 4: break
                g.line(a, b, RIB, 2.6 - i * .12)
        if n % 2 == 0: g.box(x, t - 14, cz, x, t - 4, cz, 'chain'); g.sphere(x, t - 16, cz, 2.2, 'amber_lamp'); g.ring(x, t - 16, cz, 3, 'harness')
    # the head lies on its side to the east
    x, z = cx + 82, cz - 2; g.sphere(x - 2, y + 9, z, 13, RIB, squash=.86); g.sphere(x - 2, y + 8, z, 9.4, 'air', squash=.8); [g.sphere(x + 5, y + 13, z + s * 8, 4, 'air') for s in (-1, 1)]; g.box(x + 8, y + 1, z - 5, x + 12, y + 4, z + 5, 'air'); [g.cone(x + 9, y + 1, z + k, 1.2, 4, 'old_rib') for k in range(-6, 7, 3)]; g.disc(x - 3, y, z, 8, 'moss_block'); g.box(x - 16, y + 1, z - 1, x - 8, y + 3, z + 1, 'air'); g.set(x - 4, y + 1, z, 'campfire[lit=true]'); g.box(x - 6, y + 1, z - 4, x - 3, y + 1, z - 4, 'stripped_oak_log[axis=x]'); g.mark('chest:barrow', x - 5, y + 1, z + 6); g.hanging_lamp(x - 3, y + 14, z, 2, 'amber_lamp')
    for s in (-1, 1): g.line((x + 2, y + 6, z + s * 10), (x + 6, y + 18, z + s * 20), RIB, 2); g.line((x + 6, y + 18, z + s * 20), (x - 6, y + 27, z + s * 23), RIB, 1.2)
    # up a rib: nets, a crow's nest on the spine
    bx, bz = cx - 6, cz + 74; n = 0; path = [(bx + 4, y + 1, cz + 78)]
    nx, nt = cx - 6, spine(cx - 6); g.box(nx - 5, nt + 4, cz - 5, nx + 5, nt + 4, cz + 5, 'spruce_planks'); g.railing([(nx - 5, nt + 5, cz - 5), (nx + 5, nt + 5, cz - 5), (nx + 5, nt + 5, cz + 5), (nx - 5, nt + 5, cz + 5), (nx - 5, nt + 5, cz - 5)], 'spruce_fence'); [g.box(nx + a, nt + 5, cz + b, nx + a, nt + 9, cz + b, 'spruce_fence') for a in (-5, 5) for b in (-5, 5)]; g.pyramid(nx, nt + 10, cz, 6, 4, 'red_felt'); g.set(nx, nt + 9, cz, 'amber_lamp'); g.mark('chest:yonder', nx - 3, nt + 5, cz - 3)
    lx, lz = cx + 2, cz + 5; g.box(lx, y + 1, lz + 3, lx, nt + 3, lz + 3, POST) if False else None
    g.box(nx + 3, nt - 60, cz + 4, nx + 3, nt + 3, cz + 4, 'net_ladder[facing=south]') if False else None
    mast = (cx + 2, cz - 13)                              # the camp's own mast reaches up to the spine here
    g.box(nx + 4, y + 30, cz + 3, nx + 4, nt + 4, cz + 3, POST); g.box(nx + 4, y + 30, cz + 4, nx + 4, nt + 4, cz + 4, 'net_ladder[facing=south]'); g.box(nx + 2, y + 29, cz + 3, nx + 6, y + 29, cz + 7, 'spruce_planks'); g.box(nx + 4, nt + 4, cz + 4, nx + 4, nt + 4, cz + 4, 'net_ladder[facing=south]')
    q = [(nx + 5, y + 29, cz + 7)]
    for s, z1 in ((1, cz + 72),): g.bridge((nx + 4, y + 29, cz + 7), (nx + 4, y + 21, z1 - 1), 'spruce_planks', 3, 'spruce_fence', 5); g.box(nx + 1, y + 21, z1, nx + 7, y + 21, z1 + 6, 'spruce_planks'); g.stairs(nx - 15, y + 1, z1 + 8, 20, 'spruce_planks', 'east', 3, False); g.box(nx + 5, y + 21, z1 + 4, nx + 7, y + 21, z1 + 9, 'spruce_planks'); [g.box(nx - 14 + k, y + 1, z1 + 8, nx - 14 + k, y + k, z1 + 8, POST) for k in (4, 9, 14, 19)]; g.railing([(nx + 7, y + 22, z1), (nx + 7, y + 22, z1 + 9)], 'spruce_fence'); guard(g, nx - 16, y + 3, z1 - 1, nx + 8, y + 24, z1 + 11); guard(g, nx + 1, y + 28, cz + 2, nx + 7, y + 31, cz + 8)
    for a, h_, b in ((73, 8, -6), (75, 8, 4), (88, 8, -1)): g.set(cx + a, y + h_, cz + b, 'amber_lamp'); tie(g, cx + a, y + h_ + 1, cz + b, 'chain')
    sow(g, y, h, 16, lambda x, t, z, n: (g.line((x, t, z), (x + 5, t + 7, z), 'oak_log', .5), g._cloud(x + 7, t + 8, z, 4.2, 'oak_leaves', .5)), 74, 90, 31, lambda x, z: abs(z - cz) < 22); sow(g, y, h, 12, lambda x, t, z, n: g.rocks(x, t, z, 2, WALL), 68, 92, 32); grass(g, y, h, 65, ('hat_high_grass[half=lower]', 'hat_high_grass[half=lower]', 'short_grass', 'road_thistle'), .4, 5); fix_reeds(g)


def land_heel(g, cx, y, cz):
    """The camp stands in a footprint. The heel is south, the toes are north, and there were five of them."""
    X, Z = field(g); e = lambda a, b, p, q: ((abs(X - cx - a) / p) ** 3 + (abs(Z - cz - b) / q) ** 3) ** (1 / 3); foot = e(0, 6, 80, 78); n = g.noise(X * 1., Z * 1., 11, 9)
    toes = [(-60, -80, 13), (-31, -84, 9), (-7, -86, 8), (15, -85, 7.4), (36, -82, 7)]; td = np.min([np.hypot(X - cx - a, Z - cz - b) / r for a, b, r in toes], 0); edge = np.minimum.reduce([X, Z, 190 - X, 190 - Z])
    rim = np.clip(1 - abs(foot - 1.09) / .13, 0, 1); rim = np.maximum(rim, np.clip(1 - abs(td - 1.35) / .5, 0, 1)); ang = np.degrees(np.arctan2(Z - cz, X - cx)) % 360; gate = np.min([abs((ang - a + 180) % 360 - 180) for a in (0, 90, 180, 335, 205)], 0)
    H = np.round(np.clip(rim, 0, 1) ** .6 * (10 + 4 * n) * np.clip(edge / 7, 0, 1) * np.clip((gate - 3) / 6, 0, 1)); H = np.where(np.maximum(abs(X - cx), abs(Z - cz)) < 64, 0, H).astype(int); H = np.where(td < .98, 0, H); q = H > 0; span(g, X[q], Z[q], y + 1, y + H[q], SLATE_WALL); top = q & (n > -.3); span(g, X[top], Z[top], y + H[top], y + H[top], 'dusk_grass')
    for i, (a, b, r) in enumerate(toes):                 # every toe is a room of its own
        x, z = cx + a, cz + b; k = np.hypot(X - x, Z - z) < r - .5; g.where(x - r, y - 6, z - r, x + r, y + 16, z + r, lambda X, Y, Z: np.hypot(X - x, Z - z) < r - .8, 'air'); g.disc(x, y - 7, z, r, SLATE_WALL); g.cyl(x, y - 7, z, r, 8, SLATE_WALL, 1.4)
        if i in (0, 3): g.cyl(x, y - 6, z, r - 1.4, 6, 'water'); [g.soft(x + int(v), y, z + int(w), 'lily_pad') for v, w in g.rng.integers(-5, 6, (7, 2)) if math.hypot(v, w) < r - 2]
        if i in (1, 4): g.cyl(x, y - 6, z, r - 1.4, 6, 'dirt'); g.disc(x, y, z, r - 1.4, 'moss_block'); g.tree(x, y + 1, z, 'cherry' if i == 1 else 'oak', 7)
        if i == 2:                                       # the middle toe goes down
            g.box(x, y - 6, z + 7, x, y, z + 7, SLATE_WALL); g.ladder(x, y - 6, z + 6, 7, 'north'); g.disc(x, y - 7, z, r - 1.4, 'road_slab_stone'); g.set(x + 2, y - 6, z + 2, 'campfire[lit=true]'); g.mark('chest:barrow', x + 4, y - 6, z - 1); g.mark('mob:trunk_crab:2', x, y - 6, z + 1); g.set(x + 5, y - 5, z + 3, 'amber_lamp')
        s = cz - 64 - (cz + b + r); 
        g.box(x - 1, y + 1, z + r - 2, x + 1, y + 15, cz - 63, 'air')
        if i == 2: g.rail(x - 9, y, z - 9, x + 9, y, z + 9, 'cobblestone_wall'); g.set(x, y + 1, z + 7, 'air')  # not in front of the ladder
    # steps over the rim, seats along it, a signpost that has given up on scale
    for a in (45, 135, 270): x, z = cx + 86 * math.cos(math.radians(a)), cz + 84 * math.sin(math.radians(a)); g.lamp_post(x, y + 1 + int(H[int(x), int(z)]), z, 5, 'spruce_fence', 'amber_lamp', None, 'road_slate')
    for a, s in ((4, 1), (176, -1)): x, z = cx + 80 * math.cos(math.radians(a)), cz + 80 * math.sin(math.radians(a)); [g.box(x, y + 1, z + b, x, y + 9, z + b, POST) for b in (-5, 5)]; g.box(x, y + 10, z - 6, x, y + 10, z + 6, 'rope_beam[axis=z]'); lights(g, (x, y + 10, z - 5), (x, y + 10, z + 5), 1, 3); g.box(x, y + 6, z - 3, x, y + 8, z + 3, 'board_bone')
    sow(g, y, H, 16, lambda x, t, z, n: (g.line((x, t - 1, z), (x + 1, t + 9 + n % 4, z + 1), WALL, 1.5), g.line((x - 1, t - 1, z), (x - 2, t + 4, z - 1), WALL, 1)), 72, 91, 41, lambda x, z: td[x, z] < 1.6 or gate[x, z] < 12); sow(g, y, H, 12, lambda x, t, z, n: g.tree(x, t, z, 'spruce', 8 + n % 4), 72, 91, 42, lambda x, z: td[x, z] < 1.6 or gate[x, z] < 12); grass(g, y, H, 65, ('short_grass', 'kneeroot', 'fern', 'short_grass'), .24, 6, lambda X, Z: td < 1.1)


def ruin(g, x0, y, z0, w, d, h, seed, roof=True):
    """A house of Linger, as it is now."""
    x1, z1 = x0 + w, z0 + d; g.box(x0, y, z0, x1, y, z1, mix(('spruce_planks', 3), ('coarse_dirt', 1))); g.box(x0 + 1, y + 1, z0 + 1, x1 - 1, y + h + 3, z1 - 1, 'air'); g.walls(x0, y + 1, z0, x1, y + h, z1, LINGER); [g.box(x, y + 1, z, x, y + h, z, 'dark_oak_log') for x in (x0, x1) for z in (z0, z1)]
    for k in range(2, h - 1, 5): [g.box(x, y + k, z, x, y + k + 1, z, 'air') for z in (z0, z1) for x in range(x0 + 2, x1 - 1, 4)]; [g.box(x, y + k, z, x, y + k + 1, z, 'air') for x in (x0, x1) for z in range(z0 + 2, z1 - 1, 4)]; k > 2 and g.where(x0 + 1, y + k - 2, z0 + 1, x1 - 1, y + k - 2, z1 - 1, lambda X, Y, Z: g.noise(X * 1. + 0 * Z, Z * 1. + 0 * X, 4, seed) > -.15, 'dark_oak_planks')
    g.box((x0 + x1) // 2, y + 1, z1, (x0 + x1) // 2 + 1, y + 3, z1, 'air')
    if roof: g.gable(x0, y + h + 1, z0, x1, z1, 'linger_tile', 'x' if w >= d else 'z', 1.1, 1, wall='linger_brick')
    n = lambda X, Y, Z: g.noise(X * 1. + Y * .9, Z * 1. - Y * .7, 6, seed); g.where(x0 - 1, y + 3, z0 - 1, x1 + 1, y + h + 12, z1 + 1, lambda X, Y, Z: n(X + 0 * Y + 0 * Z, Y + 0 * X + 0 * Z, Z + 0 * X + 0 * Y) > .62 - (Y - y) * .035, 'air')


def land_turn(g, cx, y, cz):
    """Linger: the city that wanted to finish one more roof first. The White has had half of it."""
    X, Z = field(g); sq = np.maximum(abs(X - cx), abs(Z - cz)); h = hills(g, y, lambda X, Z: np.clip((sq - 82) / 6, 0, 1), 5, 'dusk_grass', 'dirt', 15, 9); street = (sq > 63) & (sq < 88); span(g, X[street], Z[street], y, y, mix(('road_slab_stone', 4), ('gravel', 1), ('coarse_dirt', 1), ('road_slate', 1)))
    rng = np.random.default_rng(12); k = 0
    for side in range(4):
        t = -86
        while t < 76:
            w, d, H = int(rng.integers(9, 14)), int(rng.integers(9, 13)), int(rng.integers(7, 19)); near = 68 + int(rng.integers(0, 4)); gap = abs(t + w / 2) < 9
            if not gap:
                a, b = (t, -near - d) if side == 0 else (t, near) if side == 1 else (-near - w, t) if side == 2 else (near, t); k += 1; ruin(g, cx + a, y, cz + b, w, d, H, k, k % 3 > 0)
                if k % 4 == 1: g.mark('chest:last_day' if k > 8 else 'chest:cellar', cx + a + 2, y + 1, cz + b + 2); g.set(cx + a + 2, y + 1, cz + b + 2, 'air')
                if k % 5 == 2: g.mark('mob:empty_boots:1', cx + a + w // 2, y + 1, cz + b + d // 2)
            t += w + 3
    # the bell tower that leans, and the wall with its two gates
    x, z = cx - 80, cz - 80
    for i in range(62): o = round(i * .13); q = 6 if i < 44 else 5; g.walls(x - q + o, y + 1 + i, z - q + o // 2, x + q + o, y + 1 + i, z + q + o // 2, LINGER, 2 if i < 30 else 1); i % 11 == 10 and g.walls(x - q - 1 + o, y + 1 + i, z - q - 1 + o // 2, x + q + 1 + o, y + 1 + i, z + q + 1 + o // 2, 'road_slab_stone')
    o = 8; [g.box(x + o + a, y + 48, z + o // 2 + b, x + o + a, y + 56, z + o // 2 + b, 'air') for a in range(-5, 6) for b in range(-6, 7) if abs(a) < 3 or abs(b) < 3]; g.hip(x - 5 + o, y + 63, z - 5 + 4, x + 5 + o, z + 5 + 4, 'linger_tile', 1.4); g.box(x + o - 2, y + 50, z + 2, x + o + 2, y + 54, z + 6, 'gold_block'); g.box(x + o - 3, y + 49, z + 1, x + o + 3, y + 49, z + 7, 'gold_block'); g.box(x + o, y + 55, z + 4, x + o, y + 62, z + 4, 'chain'); g.box(x + o - 3, y + 63, z + 4, x + o + 3, y + 63, z + 4, 'dark_oak_log[axis=x]'); g.rail(x + o - 6, y + 47, z - 4, x + o + 6, y + 47, z + 10, 'spruce_fence')
    for i in range(0, 47): o = round(i * .13); a = i % 40; g.box(x - 3 + o, y + 1 + i, z - 3 + o // 2, x + 3 + o, y + 1 + i, z + 3 + o // 2, 'air')
    g.box(x + 3, y + 47, z - 1, x + 12, y + 47, z + 8, 'dark_oak_planks'); g.box(x + 4, y + 1, z + 2, x + 4, y + 47, z + 2, 'dark_oak_log'); g.box(x + 3, y + 1, z + 1, x + 3, y + 46, z + 3, 'air'); g.ladder(x + 3, y + 1, z + 2, 47, 'west'); g.box(x + 3, y + 48, z - 1, x + 4, y + 50, z + 8, 'air')
    g.box(x - 1, y + 1, z + 5, x + 1, y + 4, z + 8, 'air'); g.mark('chest:yonder', x + 4, y + 48, z + 6)
    # what is white is still there. It only is not anything any more
    # first the colours go, then the lines are only pencil, and at the far end it is all paper
    def bleach(b, far):
        b, _, st = b.partition('['); st = _ + st; kind = b.rpartition('_')[2]
        if kind in ('stairs', 'slab'): return f'{"smooth_quartz" if far else "diorite"}_{kind}{st}'
        if kind in ('log', 'wood') or 'beam' in b: return 'white_concrete' if far else 'light_gray_concrete'
        if kind in ('pane', 'glass'): return 'white_stained_glass' + (f'_pane{st}' if kind == 'pane' else '')
        if kind in ('wall', 'fence', 'chain', 'bars'): return 'diorite_wall'
        if kind == 'planks': return 'smooth_quartz' if far else 'birch_planks'
        return 'blank_ground' if far or kind in ('grass', 'dirt') else 'calcite'
    X3, Y3, Z3 = np.nonzero(g.a > 1); n = g.noise(X3 * 1., Z3 * 1., 9, 4) * 5; deep = (X3 - cx) + (Z3 - cz) * .55 + n - 74; q = (deep > 0) & (np.maximum(abs(X3 - cx), abs(Z3 - cz)) > 63)
    X3, Y3, Z3, deep = X3[q], Y3[q], Z3[q], deep[q]; old = g.a[X3, Y3, Z3]; r = np.random.default_rng(4).random(len(deep)); names = list(g.names)
    for far in (0, 1):
        lut = np.array([0] + [g.id(b if b == 'air' else bleach(b, far)) for b in names], np.uint16); m = (r < .25 + deep / 14) & ((deep + r * 16 > 40) == bool(far)); g.a[X3[m], Y3[m], Z3[m]] = lut[old[m]]
    # the paper was squared once, for whoever drew all this
    top = (Y3 <= y + 5) & ((X3 % 9 == 0) | (Z3 % 9 == 0)) & (deep > 6) & np.isin(g.a[X3, Y3, Z3], [g.id('blank_ground'), g.id('calcite')]) & (g.a[X3, np.minimum(Y3 + 1, g.size[1] - 1), Z3] < 2); g.a[X3[top], Y3[top], Z3[top]] = g.id('light_gray_wool')
    line = deep < 1.8; g.a[X3[line], Y3[line], Z3[line]] = g.id('red_concrete')
    # corrections: a red line through every front that is to go next
    for a, b in ((84, -30), (84, 6), (70, 82), (30, 84), (86, 44)):
        for i in range(-9, 10):
            for t in (0, 1):
                u, v, w = (cx + a, y + 6 + t + i // 4, cz + b + i) if abs(a) > abs(b) else (cx + a + i, y + 6 + t + i // 4, cz + b)
                for back in range(-6, 7):
                    P = (u + back, v, w) if abs(a) > abs(b) else (u, v, w + back)
                    if g.get(*P) not in (None, 'air') and 'log' not in g.get(*P): g.set(*P, 'red_concrete'); break
    sow(g, y, h, 9, lambda x, t, z, n: g.tree(x, t, z, 'dead', 7 + n % 4) if x - cx + (z - cz) * .55 < 60 else None, 86, 91, 51); grass(g, y, h, 64, ('short_grass', 'dead_bush', 'heath_tuft'), .12, 7, lambda X, Z: X - cx + (Z - cz) * .55 > 66)
    x, z = cx - 80, cz - 80; guard(g, x - 1, y + 43, z - 4, x + 16, y + 51, z + 12, m='dark_oak_planks', rail='dark_oak_fence'); g.set(x + 3, y + 3, z + 1, 'amber_lamp'); fallen(g)


_round = {}


def round_about(name):
    if name not in _round:
        size, base = LAND[name]; g = Grid(size, base, seed=23); globals()[f'land_{name}'](g, *base); _round[name] = g
    return _round[name], LAND[name][1]


def kit(g, name, town):
    """What stands about between the fire and the beasts, different at every camp."""
    y = G + 1; at = lambda a, b: (C + a, C + b)
    def rack(a, b, m): x, z = at(a, b); [g.box(x + e, y, z, x + e, y + 3, z, 'spruce_fence') for e in (0, 5)]; g.box(x, y + 4, z, x + 5, y + 4, z, 'rope_beam[axis=x]'); [g.box(x + i, y + 2, z, x + i, y + 3, z, m[i % len(m)]) for i in range(1, 5)]
    def logs(a, b): x, z = at(a, b); [g.box(x, y + j, z + i + j * .5, x + 4, y + j, z + i + j * .5, 'spruce_log[axis=x]') for j in range(3) for i in range(4 - j)]
    def well(a, b): x, z = at(a, b); g.cyl(x, y, z, 2, 2, WALL, 1); g.disc(x, y, z, 1, 'water'); [g.box(x + s * 2, y + 2, z, x + s * 2, y + 4, z, 'spruce_fence') for s in (-1, 1)]; g.pyramid(x, y + 5, z, 3, 2, 'slate_shingle')
    def tents(a, b, col):
        x, z = at(a, b)
        for i in range(5): [g.box(x - 3, y + i, z + s * (4 - i), x + 3, y + i, z + s * (4 - i), col) for s in (-1, 1) if town or s > 0 or i > 1]
        g.box(x - 2, y, z - 2, x + 2, y, z + 2, 'air'); g.rug(x - 2, y, z - 1, x + 2, z + 1, 'brown'); town and g.set(x, y + 3, z, 'amber_lamp')
    logs(10, 33); well(-33, 3) if name in ('kettle', 'toll', 'turn') else logs(-34, 1); rack(-8, 34, {'kettle': ('net_ladder[facing=south]', 'dried_kelp_block'), 'toll': ('sail_cloth', 'red_felt'), 'bend': ('white_wool', 'brown_wool'), 'heel': ('dried_kelp_block', 'sail_cloth'), 'turn': ('kite_blue', 'white_wool')}[name])
    for a, b, c in ((33, -6, 'sail_cloth'), (33, 22, 'red_felt'), (-33, 12, 'tread_felt')): tents(a, b, c)
    if name == 'toll': [g.box(C + 24 * math.cos(t), y, C + 24 * math.sin(t), C + 24 * math.cos(t), y + 2, C + 24 * math.sin(t), mix(('shelf_dust', 3), ('packing_crate[axis=y]', 1))) for t in np.linspace(3.5, 4.6, 26)]
    if name == 'bend': [g.line((C + a, y, C + b), (C + a * .8, y + 9, C + b * .8), 'old_rib', .8) for a, b in ((36, -28), (37, -18), (-36, 30), (-37, 20))]
    if name == 'turn': [g.box(C + a, y, C + b, C + a, y + h, C + b, LINGER) for a, b, h in ((30, 30, 5), (31, 30, 4), (32, 30, 2), (30, 31, 3), (-30, -33, 6), (-31, -33, 3), (-30, -32, 2))]
    if name == 'heel': g.rocks(C + 31, y, C + 31, 2, WALL); g.rocks(C - 32, y, C + 31, 3, WALL)

SEVEN, EIGHT = [k for k in LINE if k != 'map'], LINE
for _c, (_name, _deg) in CAMPS.items():
    for _kind, _town in (('cold', ()), ('town', EIGHT if _c == 'turn' else SEVEN), ('town8', EIGHT)):
        if _kind == 'town8' and _c == 'turn': continue
        def _draw(g, c=_c, town=_town): camp(g, c, town)
        build(f'{_c}_{_kind}', (127, 48, 127), base=(C, G, C))(_draw)
    def _whole(g, c=_c):
        sub = Grid((127, 48, 127), (C, G, C), seed=5); camp(sub, c, SEVEN if c == 'kettle' else (), False)
        if c == 'kettle':
            for who in ('gerda', 'board', 'dob', 'marl', 'iddo', 'rolf', 'ottoline', 'wick', 'pim'): a, b = STAND[who]; sub.mark(f'npc:{who}', C + a, G + 1, C + b)
        a, base = round_about(c)
        for m in a.marks: g.marks.append(m)
        g.paste(a, base[0], base[1], base[2]); g.marks = list(a.marks); g.paste(sub, base[0], base[1], base[2]); merge(g, a, (0, 0, 0)); g.lamps(LAMPS.get(c, ''), 'spruce_fence', 'amber_lamp')
    build(f'{_c}_land', LAND[_c][0], base=LAND[_c][1])(_whole)
    site(f'{_c}_land', _name, 430, _deg, pad=16, icon='camp', hint={'kettle': 'Seven lamps on a ridge.', 'toll': 'The road east climbs to a shelf.', 'bend': 'Where the road turns because it always has.', 'heel': 'Slate, wind, and a lake with toes.', 'turn': 'The last hill before the road starts again.'}[_c], safe=True, known=_c == 'kettle', id={'kettle': 'kettle_ford', 'toll': 'toll_camp', 'bend': 'long_bend', 'heel': 'heel_camp', 'turn': 'the_turn'}[_c])


# --- Bide ---------------------------------------------------------------------------------------------------------------
M, GY, CUT = 72, 66, 24                                   # middle, surface row, where the straight cut begins
DROP, PITCH, RIM = 21.8, 12, 68                           # per turn: blocks down, blocks inward
END = 2.75
FAST = [('deg', 4), ('deg', 20), ('deg', 38), ('deg', 56), ('deg', 74), ('stair', 1), ('deg', 465), ('deg', 480), ('deg', 495), ('deg', 511), ('deg', 526), ('deg', 540), ('stair', 2), ('deg', 938), ('deg', 954), ('deg', 970), ('deg', 984)]


def street(deg, v=9.4):
    """Middle of the street, deg counted from its beginning at the rim."""
    t = deg / 360; r = RIM - PITCH * t - v; a = math.radians(deg + 75); return M + min(CUT - 3, r * math.cos(a)), min(GY - 1, GY - DROP * t), M + r * math.sin(a)


@build('bide', size=(145, 84, 145), base=(M, GY, M))
def bide(g):
    X, Z = np.meshgrid(np.arange(145), np.arange(145), indexing='ij'); dx, dz = X - M, Z - M; r = np.hypot(dx, dz); th = (np.degrees(np.arctan2(dz, dx)) - 75) % 360
    k = np.floor((RIM - r) / PITCH - th / 360); t = k + th / 360; v = RIM - PITCH * t - r; bowl = (r <= RIM) & (dx <= CUT) & (t >= 0); cut = (dx > CUT) & (dx <= 64) & (abs(dz) <= 60); tower = (abs(dx) <= 6) & (abs(dz) <= 6)
    square = bowl & (t > END); town = bowl & ~square; yf = np.where(square, 6., GY - DROP * t); fl = np.minimum(np.floor(yf), GY - 1).astype(int); rock = mix(('road_slate', 6), ('stone', 1), ('cobblestone', 1), ('tuff', 1))
    pave = mix(('road_slab_stone', 6), ('road_slate', 1), ('gravel', .4)); put = lambda q, y0, y1, m: span(g, X[q], Z[q], y0[q] if np.ndim(y0) else y0, y1[q] if np.ndim(y1) else y1, m)
    # ground, open space, lid
    put(bowl, fl + 1, 63, 'air'); put(town & (v >= 9), np.maximum(0, fl - 23), fl - 1, rock); put(town & (v < 9), np.maximum(0, fl - 4), fl - 1, rock); put(town, fl, fl, pave); put(square, 2, 5, rock); put(square, 6, 6, pave)
    put(square & (abs(r - 15) < .7), 6, 6, 'road_slate'); put(square & (abs(r - 21) < .7), 6, 6, 'road_slate')
    half = town & (yf - np.floor(yf) >= .5) & (fl < 62) & (v >= 7); put(half, fl + 1, fl + 1, 'road_slab_stone_slab[type=bottom]')
    put(cut, 3, 63, 'air'); put(cut, 2, 2, 'clean_cut'); put(cut & ((dx == 64) | (abs(dz) == 60)), 2, 63, 'clean_cut'); put(cut & ((dx - CUT) % 10 == 5) & (dz % 2 == 0), 2, 2, 'red_concrete'); put(cut & (dz % 15 == 0) & (dx % 2 == 0), 2, 2, 'red_concrete')
    # houses: every ten blocks along the inner wall, but not where the places with names are
    edges = [.055]
    while edges[-1] < END: edges.append(edges[-1] + 10 / (2 * math.pi * (RIM - PITCH * edges[-1] - 3.5)))
    edges = np.array(edges); i = np.clip(np.searchsorted(edges, t, side='right') - 1, 0, len(edges) - 2); u = (t - edges[i]) * 2 * math.pi * r
    no = np.zeros(X.shape, bool)
    for a, b in ((-1, .055), (1.17, 1.4), (2.47, 9)): no |= (t >= a) & (t < b)
    home = town & (v < 7) & ~no; mid = (edges[:-1] + edges[1:]) / 2; floors = np.round(GY - DROP * mid).astype(int); tall = np.array([5 if n % 3 == 1 or floors[n] > 55 else 9 for n in range(len(mid))]); hf, H = floors[i], tall[i]; wall = home & ((u < 1) | (v < 1) | (v >= 6)); face = home & (v >= 6)
    put(home, hf, hf, 'spruce_planks'); put(home & (hf > fl), fl, hf - 1, rock); put(home, hf + 1, hf + H + 1, 'air')
    paint = ['bone_plaster', 'board_ochre', 'bone_plaster', 'board_blue', 'bone_plaster', 'board_red', 'board_green']; tiles = ['slate_shingle', 'red_felt', 'slate_shingle', 'road_slate', 'tread_felt']
    for n in range(len(mid)):
        q = home & (i == n)
        if not q.any(): continue
        p, f, h = paint[n % 7], floors[n], tall[n]; W = lambda s, a, b, m: span(g, X[s], Z[s], a, b, m); W(q & wall, f + 1, f + h, p); W(q & face & ((u < 1.2) | (u > 9)), f + 1, f + h, POST); W(q, f + 5, f + 5, 'spruce_planks'); W(q & wall & (u < 1), f + 1, f + h, 'dark_oak_log[axis=y]' if n % 2 else rock)
        shed = np.round((6.9 - v) * .55).astype(int) if n % 3 else np.round(np.maximum(0, 4 - abs(u - 5))).astype(int); s = q; span(g, X[s], Z[s], np.full(s.sum(), f + h + 1), f + h + shed[s], p); span(g, X[s], Z[s], f + h + 1 + shed[s], f + h + 1 + shed[s], tiles[n % 5])
        W(q & face & (u >= 4) & (u < 6), f + 1, f + 3, 'air'); W(q & face & ((u >= 1.8) & (u < 3.4) | (u >= 7) & (u < 8.4)), f + 2, f + 3, 'glass'); w = f'window_lamp_{"ab"[n % 2]}'
        if h > 6: W(q & face & ((u >= 2) & (u < 4) | (u >= 6) & (u < 8)), f + 7, f + 8, w)
        else: W(q & face & (u >= 4.4) & (u < 5.6), f + 4, f + 4, w)
        def at(U, V): T = edges[n] + U / (2 * math.pi * (RIM - PITCH * mid[n] - V)); R = RIM - PITCH * T - V; a = math.radians(T * 360 + 75); return round(M + R * math.cos(a)), round(M + R * math.sin(a))
        for U, V, m in ((2.4, 2, 'red_felt_slab[type=bottom]'), (3.2, 2, 'board_bone_slab[type=bottom]'), (7.6, 2, ('bookshelf', 'loom', 'crafting_table', 'cauldron', 'packing_crate', 'composter')[n % 6]), (7.4, 3.4, 'spruce_fence'), (5, 1.8, ('potted_dead_bush', 'cake', 'candle[candles=3]', 'flower_pot')[n % 4])):
            x, z = at(U, V)
            if x - M <= CUT - 1 and not g.free(x, f, z): g.soft(x, f + 1, z, m)
        x, z = at(7.4, 3.4); x - M < CUT and g.soft(x, f + 2, z, 'spruce_pressure_plate'); x, z = at(5, 4)
        if x - M < CUT: g.light(x, f + 4, z, 11); n % 2 == 0 and g.mark('item:house_key', x, f + 1, z); n % 7 == 3 and g.mark('chest:last_day', *(lambda c: (c[0], f + 1, c[1]))(at(3.4, 3.6)))
        if n % 5 == 2 and x - M < CUT - 4: x, z = at(8, 1.6); g.box(x, f + h + 1, z, x, f + h + 5, z, 'bricks'); g.set(x, f + h + 6, z, 'cold_hearth')
    # the cut face and the parapet
    q = bowl & (dx == CUT) & ~square; put(q, np.maximum(0, fl - 23), fl, 'clean_cut'); par = town & (v >= 11.1) & (dx < CUT); put(par, fl + 1, fl + 1, 'road_slate_wall'); put(par & (np.round(t * 360) % 9 == 0), fl + 2, fl + 2, 'amber_lamp_out')
    # where the street has lost its ground, a pale ledge as wide as a ruler
    prev = None
    for n in range(0, int(END * 360) + 1):
        T = n / 360; a = math.radians(n + 75); inside = (RIM - PITCH * T - 9.4) * math.cos(a) > CUT - 3
        if inside and prev is None: prev = (n, M + (RIM - PITCH * T - 9.4) * math.sin(a))
        if prev and (not inside or n == int(END * 360)):
            z0, z1 = prev[1], M + (RIM - PITCH * T - 9.4) * math.sin(a); y0, y1 = GY - DROP * prev[0] / 360, GY - DROP * T; prev = None
            for z in range(round(z0) - 1, round(z1) + 2):
                y = y0 + (y1 - y0) * (z - z0) / max(1, z1 - z0); b = math.floor(y); g.box(M + CUT - 4, b + 1, z, M + CUT, b + 4, z, 'air'); g.box(M + CUT - 5, b - 1, z, M + CUT, b, z, 'clean_cut')
                if y - b >= .5: g.box(M + CUT - 5, b + 1, z, M + CUT - 1, b + 1, z, 'road_slab_stone_slab[type=bottom]')
                g.set(M + CUT, b + 1, z, 'clean_cut'); z % 12 == 0 and g.box(M + CUT, b + 2, z, M + CUT, b + 2, z, 'amber_lamp_out')
    # Drum Hill, at the rim
    x, y, z = street(9, 3.5); g.cyl(x, y + 1, z, 3.4, 4, 'red_felt'); g.cyl(x, y + 5, z, 3.4, 1, 'board_bone'); g.cyl(x, y + 2, z, 3.4, 1, 'harness', 1)
    # Bread Stair: ovens all the way down
    for n in range(24):
        z, xc, y = M + 25 - n, M + round(-44.6 - 4.8 * n / 23), 61 - n; g.box(xc - 1, 36, z, xc + 2, y - 1, z, 'road_slab_stone'); g.box(xc - 1, y + 1, z, xc + 2, y + 5, z, 'air'); [g.set(xc + w, y, z, 'road_slab_stone_stairs[facing=south]') for w in range(-1, 3)]
        g.box(xc + 3, max(36, y - 4), z, xc + 3, y + 1, z, 'bone_plaster')
        if n % 6 == 3: g.box(xc - 4, y - 3, z - 2, xc - 2, y + 3, z + 1, 'bricks'); g.box(xc - 2, y - 1, z - 1, xc - 2, y, z, 'air'); g.set(xc - 3, y - 1, z, 'campfire[lit=false]'); g.box(xc - 3, y + 4, z, xc - 3, y + 6, z, 'bricks'); g.set(xc - 3, y + 7, z, 'cold_hearth'); g.set(xc + 3, y + 2, z, 'amber_lamp_out')
    g.box(M - 52, 61, M + 26, M - 43, 61, M + 29, 'road_slab_stone'); g.box(M - 50, 62, M + 26, M - 42, 65 - 2, M + 29, 'air'); g.box(M - 53, 38, M - 2, M - 46, 38, M + 2, 'road_slab_stone')
    # Far Paddock, Two Wells
    q = town & (t >= 1.3) & (t < 1.36) & (v < 7); put(q, fl, fl, mix(('grass_block', 3), ('dusk_grass', 2))); put(q & ((v < 1) | (v >= 6)), fl + 1, fl + 1, 'spruce_fence')
    x, y, z = street(480, 3.4); g.box(x - 1, y + 1, z, x, y + 1, z, 'hay_block')
    for deg in (493, 500): x, y, z = (round(c) for c in street(deg, 3.6)); g.cyl(x, y + 1, z, 2, 1, 'road_slate', 1); g.disc(x, y, z, 1, 'water'); [g.box(x + s * 2, y + 2, z, x + s * 2, y + 4, z, 'spruce_fence') for s in (-1, 1)]; g.box(x - 2, y + 5, z - 1, x + 2, y + 5, z + 1, 'slate_shingle'); g.set(x, y + 4, z, 'chain')
    # under the High Shelf
    for n in range(24):
        x, zc, y = M - 10 + n, M + round(-35 + 4 * n / 23), 33 - n; g.box(x, 8, zc - 1, x, y - 1, zc + 2, 'road_slab_stone'); g.box(x, y + 1, zc - 1, x, y + 4, zc + 2, 'air'); [g.set(x, y, zc + w, 'road_slab_stone_stairs[facing=west]') for w in range(-1, 3)]
        g.box(x, max(8, y - 4), zc + 3, x, y + 1, zc + 3, 'bone_plaster')
        if 2 < n < 21: g.box(x, y + 5, zc - 2, x, y + 5, zc + 3, 'dark_oak_planks'); n % 4 == 0 and (g.set(x, y + 6, zc + 2, ('packing_crate', 'potted_fern', 'hay_block', 'bookshelf')[n // 4 % 4]), g.box(x, y + 1, zc + 3, x, y + 4, zc + 3, POST), g.set(x, y + 4, zc - 1, 'amber_lamp_out'))
    g.box(M - 14, 33, M - 40, M - 11, 33, M - 33, 'road_slab_stone'); g.box(M - 14, 34, M - 40, M - 11, 37, M - 33, 'air')
    # Low Wall, Lower Lamps
    for deg in range(935, 990, 9): x, y, z = (round(c) for c in street(deg, 4)); g.box(x, y + 1, z, x, y + 1, z, 'road_slate'); g.box(x, y + 2, z, x, y + 3, z, 'spruce_fence'); g.set(x, y + 4, z, 'amber_lamp_out'); tie(g, x, y, z, 'road_slate', -1, 4)
    # the tower with its stair outside, twice around
    a, b = abs(dx), abs(dz); q = np.maximum(a, b); g.hollow(M - 6, 6, M - 6, M + 6, GY - 1, M + 6, 'bone_plaster', floor='road_slab_stone')
    for y in range(18, GY - 2, 12): g.walls(M - 6, y, M - 6, M + 6, y, M + 6, 'road_slate'); [g.window(M + s * o, y - 6, M + o_, 1, 3, f, 'glass_pane', 'road_slate', sill=False) for f, s, o, o_ in (('east', 1, 6, 0), ('west', -1, 6, 0))]; [g.window(M, y - 6, M + s * 6, 1, 3, f, 'glass_pane', 'road_slate', sill=False) for f, s in (('south', 1), ('north', -1))]
    g.walls(M - 6, 6, M - 6, M + 6, 8, M + 6, 'road_slate'); g.box(M - 5, 13, M - 5, M + 5, 13, M + 5, 'spruce_planks')
    c8 = lambda w: np.clip(w, -8, 8); way = np.where((dz >= 7) & (dx < 7), 8 - c8(dx) + 0, np.where((dx <= -7), 16 + 8 - c8(dz), np.where(dz <= -7, 32 + c8(dx) + 8, 48 + c8(dz) + 8))); step = (q >= 7) & (q <= 9)
    for n in (0, 1):
        s = way + 64 * n; ok = step & (s <= 120); y2 = np.floor(s).astype(int); y = 6 + y2 // 2; e = ok & (y2 % 2 == 0); put(ok, y + 1, np.minimum(y + 4, 65), 'air'); put(e, y, y, 'road_slab_stone'); put(ok & (y2 % 2 == 1), y + 1, y + 1, 'road_slab_stone_slab[type=bottom]'); put(ok & (y2 % 2 == 1), y, y, 'road_slate'); put(ok & (y > 8), y - 1, y - 1, 'road_slate')
        rail = ok & (q == 9) & (y < 64) & (y > 7); put(rail, y + 1, y + 1, 'road_slab_stone'); put(rail, y + 2, y + 2, 'road_slate_wall'); put(rail & (y2 % 8 == 0), y + 3, y + 3, 'amber_lamp_out')
    g.arch(M, 7, M + 6, 3, 4, 'road_slate', 'south', 1); table(g, M - 4, 7, M - 3, 3, 2, 'spruce'); books(g, M + 2, 7, M - 5, 5, 3, 'south'); g.rug(M - 2, 7, M - 1, M + 2, M + 3, 'red'); g.hanging_lamp(M, 12, M, 1, 'amber_lamp'); g.mark('chest:last_day', M + 4, 7, M)
    # lid over all of it, tower top left out: that is where one arrives
    lid = (bowl | cut) & ~tower; put(lid, np.where(town, np.maximum(fl + 1, 64), 64), GY, 'heath_lid'); g.box(M - 6, GY, M - 6, M + 6, GY, M + 6, 'heath_turf')
    g.set(M, GY + 1, M, 'milestone_post'); g.set(M + 5, GY + 1, M - 4, 'road_slate_wall'); g.box(M + 5, GY + 2, M - 4, M + 5, GY + 5, M - 4, 'spruce_fence'); g.set(M + 5, GY + 6, M - 4, 'tower_lamp')
    [g.box(M + s * 2, GY + 1, M - 5, M + s * 2, GY + 4, M - 5, 'road_slate') for s in (-1, 1)]; g.box(M - 2, GY + 5, M - 5, M + 2, GY + 5, M - 5, 'slate_shingle'); g.mark('gate:workshop', M, GY + 1, M - 5); g.mark('spawn', M, GY + 1, M + 3)
    # the crack through the square
    line = [(-21, -9), (-14, -13), (-8, -11), (-1, -15), (6, -12), (12, -14), (18, -10), (24, -12)]; pts = [(p[0] + (q_[0] - p[0]) * s / 12, p[1] + (q_[1] - p[1]) * s / 12) for p, q_ in zip(line, line[1:]) for s in range(13)]; d = np.min([np.hypot(dx - a_, dz - b_) for a_, b_ in pts], 0); wide = 1.3 + 1.1 * (dx + 21) / 45
    put(square & (d < wide + 1.6), 1, 6, 'crack_lip'); put(square & (d < wide), 3, 6, 'air'); put(square & (d < wide), 1, 2, 'crack_deep'); put(square & (d < wide + 1.6), 7, 9, 'air')
    g.box(M + 3, 7, M - 10, M + 3, 9, M - 10, 'spruce_fence'); g.set(M + 3, 10, M - 10, 'wide_black_hat'); g.mark('point:hat', M + 4, 7, M - 9)
    [g.lamp_post(M + a_, 7, M + b_, 4, 'spruce_fence', 'amber_lamp_out', None, 'road_slate') for a_, b_ in ((-14, 12), (13, 14), (-17, 3), (17, 4))]; g.fountain(M - 11, 7, M + 17, 3, 'road_slate'); g.garden(M + 7, 6, M + 18, M + 12, M + 20, ('short_grass', 'dead_bush', 'fern'), 'coarse_dirt')
    g.set(M, 7, M + 11, 'name_stone'); g.mark('point:bide_square', M, 7, M + 14); g.mark('point:crack_out', M + 2, 7, M + 17)
    # Four Steps: a passage that is longer than it is
    g.box(M - 53, 7, M - 2, M - 22, 10, M + 2, 'road_slate'); g.box(M - 53, 6, M - 1, M - 20, 6, M + 1, 'road_slab_stone'); g.box(M - 52, 7, M - 1, M - 20, 9, M + 1, 'air')
    for x in range(M - 52, M - 22, 4): g.box(x, 6, M - 1, x, 6, M + 1, 'road_slate'); g.set(x + 2, 10, M, 'amber_lamp'); g.set(x, 7, M - 2, 'bone_plaster'); g.set(x, 8, M + 2, 'bone_plaster')
    g.hollow(M - 62, 6, M - 4, M - 53, 11, M + 4, 'bone_plaster', floor='spruce_planks'); g.arch(M - 53, 7, M, 1, 2, 'board_blue', 'east', 1); g.door(M - 53, 7, M, 'spruce', 'east'); g.set(M - 57, 10, M, 'amber_lamp'); g.rug(M - 59, 7, M - 2, M - 56, M + 2, 'blue'); table(g, M - 60, 7, M - 2, 1, 2, 'spruce'); g.mark('chest:four_steps', M - 60, 7, M + 2)
    g.mark('point:four_in', M - 24, 7, M); g.mark('point:four_out', M - 51, 7, M); g.mark('point:fourth_door', M - 56, 7, M); g.set(M - 22, 7, M + 3, 'milestone_post')
    # marks: the way down, where people stand afterwards
    way_ = []
    for kind, n in FAST:
        if kind == 'deg': x, y, z = street(n); way_.append((x, math.floor(y) + 1, z))
        elif n == 1: way_ += [(M - 46, 62, M + 27), (M - 44, 61, M + 24), (M - 47, 50, M + 13), (M - 49, 39, M + 1)]
        else: way_ += [(M - 12, 34, M - 36), (M - 9, 33, M - 35), (M + 2, 22, M - 33), (M + 13, 11, M - 31)]
    way_ += [(M + 17, 7, M + 8), (M, 7, M + 14)]
    for n, (x, y, z) in enumerate(way_): g.mark(f'point:way_{n}', x, y, z); [g.set(x, y + h, z, 'air') for h in (1,) if y > 7]
    half = [street((a + b) / 2) for (k, a), (l, b) in zip(FAST, FAST[1:]) if k == l == 'deg']   # between two corners of the way
    for x, y, z in [(x, y - 1, z) for x, y, z in way_] + [(x, math.floor(y), z) for x, y, z in half] + [(M + a, 6, M + b) for a, b in ((7, 27), (-12, -4), (-6, 11), (10, 6), (-8, 24), (21, 13), (6, -7))]: g.set(x, y, z, 'amber_lamp')
    t = camp_on_lid(g)
    for v in np.unique(t.a[t.a > 0]): q = t.a == v; g.a[q] = g.id(t.get(*map(int, np.argwhere(q)[0])))
    for n, who in enumerate(('gerda', 'dob', 'marl', 'iddo', 'rolf', 'ottoline', 'wick', 'wen', 'crane', 'pim', 'tace', 'osk')): a_ = math.radians(20 + n * 12.7); g.mark(f'point:bide_{who}', M + round(17 * math.cos(a_)), 7, M + round(17 * math.sin(a_)))
    for n in range(4): a_ = n * math.pi / 2 + .8; g.mark(f'point:bide_house_{n}', M + round(12 * math.cos(a_)), 7, M + round(12 * math.sin(a_)))
    g.set(M + 21, GY - 56, M - 9, 'air'); g.lamps(LAMPS['bide'], 'spruce_fence', 'amber_lamp')


WAYS = 4 + 1 + 4 + 6 + 4 + 4 + 2                          # number of way_ points, Java counts them itself


# --- landmarks ----------------------------------------------------------------------------------------------------------
# --- the Heath above Bide: the camp one arrives in, and what each ending makes of it -------------------------------------
KIND = dict(size=(145, 84, 145), base=(M, GY, M))
FLOWERS = ('dandelion', 'poppy', 'cornflower', 'oxeye_daisy', 'orange_tulip')
def top(g):
    X, Z = np.meshgrid(np.arange(145), np.arange(145), indexing='ij'); dx, dz = X - M, Z - M
    return dx, dz, np.hypot(dx, dz), lambda q, y0, y1, m: span(g, X[q], Z[q], y0, y1, m)


def wagon(g, dx, dz, col, loaded=False):
    x, y, z = M + dx, GY + 1, M + dz
    for a in (-2, 2):
        for b in (-2, 2): g.ring(x + a, y + 1, z + b, 1, 'rope_beam[axis=z]', axis='z')
    g.box(x - 3, y + 2, z - 1, x + 3, y + 2, z + 1, 'spruce_planks'); [g.box(x + 4, y + 1, z + b, x + 6, y + 1, z + b, 'spruce_fence') for b in (-1, 1)]
    if loaded: g.box(x - 3, y + 3, z - 1, x + 2, y + 3, z + 1, 'packing_crate[axis=y]'); g.box(x - 2, y + 4, z - 1, x + 1, y + 4, z, 'hay_block'); g.box(x - 3, y + 4, z - 1, x - 3, y + 4, z + 1, 'red_felt'); g.set(x, y + 5, z, 'packing_crate[axis=x]')
    else:
        for i in range(-3, 4): c = f'{col}_wool' if i % 2 else 'white_wool'; [g.box(x + i, y + 4, z + b, x + i, y + 5, z + b, c) for b in (-2, 2)]; g.box(x + i, y + 6, z - 1, x + i, y + 6, z + 1, c); g.set(x + i, y + 3, z - 1, ('barrel[facing=up]', 'melon', 'pumpkin', 'hay_block')[i % 4])
    g.box(x + 3, y + 3, z, x + 3, y + 4, z, 'spruce_fence'); g.set(x + 3, y + 5, z, 'amber_lamp')


def tent(g, dx, dz, col):
    x, y, z = M + dx, GY + 1, M + dz
    for i in range(5):
        for s in (-1, 1): g.box(x - 3, y + i, z + s * (4 - i), x + 3, y + i, z + s * (4 - i), col)
        g.box(x + 3, y + i, z - 3 + i, x + 3, y + i, z + 3 - i, 'bone_plaster') if i < 4 else None
    g.box(x - 2, y, z - 2, x + 2, y, z + 2, 'red_carpet'); g.set(x + 1, y + 3, z, 'amber_lamp'); g.box(x - 4, y, z, x - 4, y + 5, z, 'spruce_fence')


def flag(g, dx, dz, h, col, stripe, w=6, t=3):
    x, y, z = M + dx, GY + 1, M + dz; g.box(x, y, z, x, y + h, z, 'rope_beam[axis=y]'); g.set(x, y + h + 1, z, 'amber_lamp')
    for i in range(1, w + 1): o = round(1.3 * math.sin(i * .85)); g.box(x + i, y + h - t, z + o, x + i, y + h, z + o, col); g.box(x + i, y + h - t + t // 2, z + o, x + i, y + h - t + t // 2 + (t > 4), z + o, stripe)


def strings(g, p, q, h, sag=2.5): lights(g, (M + p[0], GY + 1 + h, M + p[1]), (M + q[0], GY + 1 + h, M + q[1]), sag, 4)


def pole(g, dx, dz, h=4): x, z = M + dx, M + dz; g.box(x, GY + 1, z, x, GY + h, z, 'spruce_fence'); g.set(x, GY + h + 1, z, 'amber_lamp')
def fireside(g, dx, dz):
    x, y, z = M + dx, GY + 1, M + dz; g.set(x, y, z, 'campfire[lit=true]')
    for a, b, k in ((-2, 0, 'z'), (2, 0, 'z'), (0, 2, 'x')): g.box(x + a - (k == 'x'), y, z + b - (k == 'z'), x + a + (k == 'x'), y, z + b + (k == 'z'), f'stripped_oak_log[axis={k}]')
def washing(g, dx, dz, n=10):
    x, y, z = M + dx, GY + 1, M + dz; [g.box(x + e, y, z, x + e, y + 4, z, 'spruce_fence') for e in (0, n)]; g.box(x + 1, y + 4, z, x + n - 1, y + 4, z, 'chain[axis=x]')
    for i in range(1, n):
        if i % 4: g.box(x + i, y + 3 - i % 2, z, x + i, y + 3, z, ('white_wool', 'red_wool', 'light_blue_wool', 'yellow_wool', 'white_wool')[i * 3 % 5])
def trough(g, dx, dz): x, y, z = M + dx, GY + 1, M + dz; g.box(x, y, z, x + 4, y, z, 'water_cauldron[level=3]'); [g.set(x + e, y, z, 'hay_block') for e in (-1, 5)]
def cottage(g, dx, dz, k, door='north'):
    a = (M + dx - 4, GY, M + dz - 3, M + dx + 3, M + dz + 3, BOARDS[k], ROOFS[k])
    try: hut(g, *a, door)
    except Exception: hut(g, *a, 'south')
    x, z = M + dx - 4, M + dz - 5; [g.set(x + i, GY + 1, z, FLOWERS[(i + dx) % 5]) for i in range(8) if i not in (3, 4)]
def blossom(g, dx, dz, h=6, m='cherry'): x, z = M + dx, M + dz; g.box(x, GY + 1, z, x, GY + h, z, f'{m}_log[axis=y]'); g._cloud(x, GY + h + 2, z, 4, f'{m}_leaves', .3)


def dress(g):
    """The camp round the arch. It stands on the lid, so it packs up before the lid does anything."""
    dx, dz, r, put = top(g); y = GY + 1; rng = g.rng; one = np.ones_like(dx); deg = np.degrees(np.arctan2(dz, dx)) % 360
    ok = (r <= 64) & (dx <= 62) & (abs(dz) <= 58) & ~((r > 53) & (deg > 68) & (deg < 220)); tower = np.maximum(abs(dx), abs(dz)) <= 6
    road = [(36 * s * s, -4 + 65 * s) for s in np.linspace(0, 1, 90)]; d = np.min([np.hypot(dx - a, dz - b) for a, b in road], 0); ring = abs(r - 20)
    n = g.noise(dx * 1. * one, dz * 1. * one, 9); free = ok & ~tower & (d > 3.6) & (ring > 3)
    green = free & (n > -.1); put(green, GY, GY, 'grass_block'); dice = rng.random(dx.shape); put(green & (dice < .3), y, y, 'short_grass'); [put(green & (dice > .9 + i * .012) & (dice < .912 + i * .012), y, y, f) for i, f in enumerate(FLOWERS)]
    trod = ok & ((d <= 3.4) | (ring <= 2.8) | (r > 25) & (r < 37) & (n < .05) & (dz > 0)); put(trod & ~tower, y, y, 'air'); put(trod, GY, GY, GROUND); put(ok & ((abs(d - 1.7) < .55) | (abs(ring - 1.5) < .5)), GY, GY, 'packed_mud')
    for a, b, c in ((20, 27, 'red'), (32, 28, 'blue'), (35, 15, 'yellow'), (38, 0, 'green'), (-7, 29, 'yellow'), (-20, 30, 'red'), (-31, 22, 'blue'), (-37, 8, 'green'), (-36, -8, 'red')): wagon(g, a, b, c)
    for i, (a, b) in enumerate(((-5, 41), (-17, 43), (-29, 37), (-41, 25), (-47, 7), (31, 43), (43, 37), (48, 21), (50, 5), (41, -17), (28, -31), (-27, -33), (0, -37), (-43, -19))): tent(g, a, b, ('red_felt', 'tread_felt', 'yellow_wool', 'blue_wool')[i % 4])
    for a, b in ((-13, 35), (24, 35), (-40, 15), (40, -7)): washing(g, a, b)
    for a, b in ((-14, 25), (26, 22), (-31, -14), (28, -14)): trough(g, a, b)
    for a, b in ((-13, 31), (3, 35), (25, 39), (-25, 33), (41, 11), (-42, 0), (12, -30)): fireside(g, a, b)
    # the way out: gate, flags on both sides, lamps between them, a stone every few steps
    gx, gz = 10, 31
    for e in (-6, 6): g.box(M + gx + e, y, M + gz, M + gx + e + 1, y + 10, M + gz + 1, 'rope_beam[axis=y]'); g.set(M + gx + e, y + 7, M + gz - 1, 'amber_lamp')
    g.box(M + gx - 8, y + 9, M + gz, M + gx + 9, y + 10, M + gz + 1, 'rope_beam[axis=x]'); g.box(M + gx - 3, y + 7, M + gz, M + gx + 4, y + 8, M + gz, 'board_ochre'); [g.box(M + gx - 9 + k, y + 11 + k, M + gz - 1 + k // 2, M + gx + 10 - k, y + 11 + k, M + gz + 2 - k // 2, 'red_felt') for k in range(3)]
    side = {-1: [], 1: []}
    for k, s in enumerate((.42, .56, .68, .8, .92)):
        for e in (-1, 1): a, b = 36 * s * s, -4 + 65 * s; u, v = 72 * s, 65; L = math.hypot(u, v); p = (round(a + e * 7 * v / L), round(b - e * 7 * u / L)); side[e].append(p); flag(g, *p, 12 + k % 2 * 2, *(('red_wool', 'yellow_wool'), ('blue_wool', 'white_wool'), ('orange_wool', 'red_wool'))[(k + (e > 0)) % 3]); g.set(M + round(a + e * 4.4 * v / L), y, M + round(b - e * 4.4 * u / L), 'milestone_post')
    for e in side: [strings(g, p, q, 8) for p, q in zip(side[e], side[e][1:])]
    for a, b in ((-26, 27), (30, 8), (-34, -20), (20, -30), (-22, 40)): flag(g, a, b, 13, 'red_wool', 'yellow_wool')


def camp_on_lid(g):
    """Always the same seed: what bide sets up, bide_packed has to find again."""
    t = type(g)(KIND['size'], KIND['base'], 7); dress(t); return t


@build('bide_packed', **KIND)
def bide_packed(g):
    """Takes the camp off the lid again."""
    full = camp_on_lid(g).a > 0; g.a[full] = g.id('air'); dx, dz, r, put = top(g); tower = np.maximum(abs(dx), abs(dz)) <= 6; row = full[:, GY, :]; put(row & ~tower, GY, GY, 'heath_lid'); put(row & tower, GY, GY, 'heath_turf')


def open_heath(g):
    """The last value: where the outer stair of the tower comes up."""
    dx, dz, r, put = top(g); return dx, dz, r, put, (dx >= 2) & (dx <= 9) & (dz >= -9) & (dz <= 1)
def meadow(g, q, put, r):
    """Green ground hung between the tower and the streets, with flowers up to the paws."""
    rng = g.rng; dice = rng.random(r.shape); put(q, GY - 2, GY - 1, mix(('dirt', 3), ('rooted_dirt', 1))); put(q, GY, GY, 'moss_block'); far = q & (abs(r - 15) > 3); put(far & (dice < .04), GY + 1, GY + 1, 'flowering_azalea'); [put(far & (dice > .72 + i * .05) & (dice < .77 + i * .05), GY + 1, GY + 1, f) for i, f in enumerate(FLOWERS)]
def deck(g, q, edge, rut, put):
    put(q, GY + 1, GY + 16, 'air'); put(q, GY - 2, GY - 1, 'spruce_planks'); put(q, GY, GY, GROUND); put(q & rut, GY, GY, 'packed_mud'); put(q & edge, GY, GY, 'rope_beam[axis=x]'); put(q & edge, GY + 1, GY + 1, 'spruce_fence')


@build('bide_keep', **KIND)
def bide_keep(g):
    """They walk on: a hanging road of lamps from one horizon to the other."""
    dx, dz, r, put, hole = open_heath(g); put((r > 1) & (np.maximum(abs(dx), abs(dz)) <= 6), GY, GY, GROUND); v = dz - 18; q = (abs(v) <= 5) & (abs(dx) <= 72); link = (abs(dx) <= 2) & (dz >= 7) & (dz <= 13)
    lay = (abs(abs(dx) - 17) <= 7) & (dz >= 7) & (dz <= 13) & (abs(dx) > 9); put(lay | link, GY - 1, GY, 'spruce_planks'); deck(g, q, abs(v) == 5, abs(abs(v) - 2) < 1, put); put((abs(dx) <= 2) & (dz == 13), GY + 1, GY + 1, 'air')
    for a in range(-72, 73, 6):
        for b in (13, 23): abs(a) > 2 and pole(g, a, b, 5)
    for s in (-1, 1):
        wagon(g, s * 17 - 1, 10, 'red', True)
        for b in (12, 24):
            x, z = M + s * 30, M + b; g.box(x - 1, GY - 6, z, x + 1, GY + 14, z, 'rope_beam[axis=y]'); g.set(x, GY + 15, z, 'amber_lamp'); g.box(x, GY + 16, z, x, GY + 16, z, 'red_felt'); was = {}   # the building ends 17 above the ground
            for i in range(1, 41) if b > 20 else ():   # cables of lamps, down to the middle and out to the rim
                for e, L in ((-s, 30), (s, 40)):
                    if i > L: break
                    t = i / L; cx, cy = x + e * i, GY + 14 - round(9 * (1 - (1 - t) ** 2)); g.box(cx, cy, z, cx, was.get(e, cy), z, 'spruce_fence'); was[e] = cy; i % 3 == 0 and g.set(cx, cy - 1, z, 'amber_lamp')
        g.box(M + s * 30, GY + 13, M + 12, M + s * 30, GY + 14, M + 24, 'rope_beam[axis=z]'); g.box(M + s * 30, GY + 7, M + 14, M + s * 30, GY + 12, M + 22, 'red_wool'); g.box(M + s * 30, GY + 9, M + 14, M + s * 30, GY + 10, M + 22, 'yellow_wool')


@build('bide_free', **KIND)
def bide_free(g):
    """They have arrived: seven houses set down in a meadow, and nothing on anybody's back."""
    dx, dz, r, put, hole = open_heath(g); put(np.maximum(abs(dx), abs(dz)) <= 6, GY, GY, 'moss_block'); q = (r <= 37) & (np.maximum(abs(dx), abs(dz)) > 6) & ~hole; meadow(g, q, put, r); put(q & (r > 36), GY + 1, GY + 1, 'flowering_azalea_leaves')
    way = (abs(dx) <= 2) & (dz >= 7) & (dz <= 60); put(way, GY + 1, GY + 6, 'air'); put(way, GY - 1, GY - 1, 'spruce_planks'); put(way, GY, GY, 'dirt_path'); put((abs(dx) == 3) & (dz > 36) & (dz <= 60), GY, GY + 1, 'flowering_azalea_leaves')
    for a, b, k in ((-10, 27, 'drum'), (10, 28, 'kitchen'), (-21, 22, 'wright'), (22, 21, 'stores'), (-30, 10, 'school'), (31, 8, 'sick'), (-28, -8, 'lamp')): cottage(g, a, b, k)
    for a, b in ((-16, -26), (16, -24), (0, -30), (28, -12), (-34, 1), (16, 31), (-17, 30)): blossom(g, a, b)
    for x0, z0 in ((-27, -24), (6, -22)): z = M + z0; g.box(M + x0, GY, z, M + x0 + 8, GY, z + 4, 'farmland[moisture=7]'); g.box(M + x0, GY + 1, z, M + x0 + 8, GY + 1, z + 4, 'wheat[age=7]')
    for s in (-1, 1): flag(g, s * 5, 23, 15, 'lime_wool', 'yellow_wool', 7, 4); [pole(g, s * 4, b, 3) for b in range(25, 60, 7)]
    washing(g, 12, 21, 8); fireside(g, -5, 21)


@build('bide_share', **KIND)
def bide_share(g):
    """Half of them stay and half of them go, and the gate between them has two flags."""
    dx, dz, r, put, hole = open_heath(g); core = np.maximum(abs(dx), abs(dz)) <= 6; put(core & (dx > 0), GY, GY, 'moss_block'); put(core & (dx < 0), GY, GY, GROUND); put(core & (dx == 0), GY, GY, 'mended_seam'); out = np.maximum(abs(dx), abs(dz)) > 6; q = (r <= 37) & out & ~hole; meadow(g, q & (dx >= 1), put, r); put(q & (r > 36) & (dx > 1), GY + 1, GY + 1, 'flowering_azalea_leaves')
    here = q & (dx < 0); put(here, GY - 2, GY - 1, 'spruce_planks'); put(here, GY, GY, GROUND); u = dx + 18; lane = (abs(u) <= 5) & (dz >= -68) & (dz <= 66); deck(g, lane, (abs(u) == 5) & (r > 36), abs(abs(u) - 2) < 1, put); put((dx == 0) & (dz >= 7) & (dz <= 37), GY - 1, GY, 'mended_seam')
    for b in range(-66, 67, 7): pole(g, -23, b, 5); abs(b) > 30 and pole(g, -13, b, 5)
    for a, b, k in ((13, 28, 'kitchen'), (23, 21, 'stores'), (31, 6, 'sick'), (28, -14, 'school')): cottage(g, a, b, k)
    for a, b in ((14, -26), (33, -4), (19, 31), (6, 33)): blossom(g, a, b)
    wagon(g, -7, 30, 'red', True); wagon(g, -7, -20, 'red', True); y = GY + 1
    for s, m in ((-1, 'board_red'), (1, 'board_green')):
        x = M + s * 8; g.box(x - 1, y, M + 24, x + 1, y + 13, M + 26, m); g.box(x - 1, y + 5, M + 24, x + 1, y + 5, M + 26, 'mended_seam'); g.set(x, y + 9, M + 23, 'amber_lamp'); g.box(min(x, M), y + 14, M + 24, max(x, M), y + 15, M + 26, m); g.cone(x, y + 16, M + 25, 2, 4, 'slate_shingle')
        col, st = (('red_wool', 'orange_wool') if s < 0 else ('lime_wool', 'yellow_wool')); f0 = M + s * 2; g.box(min(f0, f0 + s * 4), y + 7, M + 25, max(f0, f0 + s * 4), y + 13, M + 25, col); g.box(min(f0, f0 + s * 4), y + 9, M + 25, max(f0, f0 + s * 4), y + 11, M + 25, st)
        flag(g, s * 8 - (6 if s < 0 else 0), 27, 21, col, st, 8, 6)
    g.box(M - 1, y + 14, M + 24, M + 1, y + 17, M + 26, 'mended_seam')


@build('toll_house', size=(52, 42, 46), base=(26, 8, 23))
def toll_house(g):
    y = 8; stone = mix(('road_slab_stone', 6), ('road_slate', 1), ('stone', 1)); g.box(0, y + 1, 0, 51, 41, 45, 'air'); g.box(0, y, 18, 51, y, 28, GROUND)
    for z0, z1 in ((3, 16), (30, 42)): g.hollow(12, y, z0, 40, y + 7, z1, stone, floor='spruce_planks')
    g.hollow(12, y + 7, 3, 40, y + 14, 42, stone, floor='spruce_planks'); g.box(12, y + 1, 17, 40, y + 6, 29, 'air'); g.box(13, y + 7, 17, 39, y + 7, 29, 'dark_oak_planks')
    for x in (12, 40): g.arch(x, y + 1, 23, 11, 6, 'road_slate', 'west' if x == 12 else 'east', 1); [g.column(x, y + 1, z, 6, 'road_slate') for z in (17, 29)]
    g.gable(12, y + 15, 3, 40, 42, 'slate_shingle', 'z', .7, 1, wall='board_red')
    for x in range(16, 38, 5): [g.window(x, y + 3, z, 2, 2, f, 'glass_pane', 'road_slate', style='flat', shutters='spruce') for z, f in ((3, 'north'), (42, 'south'))]; [g.window(x, y + 10, z, 2, 3, f, 'glass_pane', 'road_slate', style='flat', shutters='spruce') for z, f in ((3, 'north'), (42, 'south'))]
    for z in range(8, 40, 6): [g.window(x, y + 10, z, 2, 3, f, 'glass_pane', 'road_slate', style='flat', shutters='spruce') for x, f in ((12, 'west'), (40, 'east'))]
    g.box(12, y + 13, 20, 12, y + 13, 26, 'board_bone'); stair_sign(g, 11, y + 10, 23, 'west')
    # the bar that stayed, open; its twin walked off
    g.box(10, y + 1, 18, 10, y + 4, 18, 'road_slate'); g.line((10, y + 5, 18), (10, y + 12, 21), 'red_felt'); g.box(10, y + 1, 28, 10, y + 1, 28, 'cobblestone_wall'); g.rocks(8, y + 1, 29, 1.6, WALL)
    # office
    g.door(24, y + 1, 16, 'spruce', 'south', frame='road_slate'); g.set(28, y + 1, 8, 'toll_book'); g.mark('point:toll_book', 28, y + 1, 10); table(g, 18, y + 1, 7, 4, 2, 'spruce'); g.mark('npc:crane', 20, y + 1, 10); books(g, 15, y + 1, 4, 4, 4, 'south'); books(g, 35, y + 1, 4, 7, 4, 'south'); g.rug(23, y + 1, 7, 31, 12, 'red', 'yellow'); g.hanging_lamp(26, y + 6, 10, 1, 'amber_lamp'); g.hanging_lamp(17, y + 6, 11, 1, 'amber_lamp'); g.hanging_lamp(36, y + 6, 11, 1, 'amber_lamp')
    g.stairs(38, y + 1, 13, 7, 'spruce_planks', 'west', 2); g.box(30, y + 7, 13, 37, y + 7, 14, 'air'); g.box(31, y + 8, 13, 31, y + 10, 14, 'air')
    # cellar: names behind the third shelf
    g.hollow(13, 1, 4, 39, y - 1, 15, 'road_slate', floor='cobblestone'); g.box(13, y, 4, 39, y, 15, 'spruce_planks'); g.box(13, 2, 14, 13, y + 1, 14, 'road_slate'); g.ladder(14, 2, 14, 8, 'east')
    for i in range(6): g.box(16 + i, 3 + i, 13, 16 + i, y, 14, 'air'); g.box(16 + i, 2, 13, 16 + i, 2 + i, 14, 'road_slate')   # cellar steps
    g.box(32, 2, 8, 32, 4, 10, 'air')
    for x in (18, 23, 28): books(g, x, 2, 5, 3, 3, 'south'); g.crates(x, 2, 12, 3, 'packing_crate')
    g.hollow(32, 1, 4, 39, 6, 15, 'road_slate', floor='red_felt'); g.box(32, 2, 9, 32, 3, 9, 'air'); g.set(33, 5, 9, 'amber_lamp'); g.set(22, 6, 9, 'amber_lamp'); g.set(16, 6, 9, 'amber_lamp'); table(g, 36, 2, 8, 2, 2, 'spruce'); g.set(35, 2, 6, 'spruce_stairs[facing=north]')
    for x, z in ((34, 13), (37, 13), (38, 6)): g.mark('item:cutting', x, 2, z)
    g.mark('point:cellar', 34, 2, 9); g.mark('chest:cellar', 38, 2, 11); g.mark('point:latch_desk', 35, 2, 10)
    # stable, upper hall
    g.door(24, y + 1, 30, 'spruce', 'north', frame='road_slate'); [g.box(x, y + 1, 35, x, y + 3, 41, 'spruce_fence') for x in (19, 26, 33)]; [g.box(x, y + 1, 40, x + 1, y + 1, 41, 'hay_block') for x in (15, 22, 29, 36)]; g.hanging_lamp(20, y + 6, 32, 1, 'amber_lamp'); g.hanging_lamp(32, y + 6, 32, 1, 'amber_lamp'); g.mark('item:house_key', 30, y + 1, 37)
    table(g, 20, y + 8, 21, 12, 3, 'spruce'); [g.hanging_lamp(x, y + 13, z, 1, 'amber_lamp') for x in (18, 34) for z in (9, 22, 36)]; books(g, 26, y + 8, 41, 13, 4, 'north'); g.bed(37, y + 8, 38, 'west', 'red', side=False); g.banner(13, y + 13, 30, 'red', 'east', 5); g.mark('chest:cellar', 15, y + 8, 38); g.mark('item:house_key', 26, y + 8, 30)
    [g.lamp_post(x, y + 1, z, 5, 'spruce_fence', 'amber_lamp', 'south' if z < 23 else 'north', 'road_slate') for x in (4, 47) for z in (17, 29)]; g.set(5, y + 1, 31, 'milestone_post')
    g.box(24, y + 22, 20, 28, y + 27, 26, 'board_bone'); [g.box(a, y + 23, b, a, y + 26, b, 'amber_lamp') for a in (24, 28) for b in (22, 23, 24)]; g.hip(23, y + 28, 19, 29, 27, 'slate_shingle', 1.2); g.tree(5, y + 1, 8, 'oak', 8); g.tree(47, y + 1, 38, 'oak', 9); cart(g, 6, y, 38, load=6); g.rocks(46, y + 1, 7, 3, WALL)
    g.rails('-11,0,-11,-7,0,-10 -10,0,-8,-7,0,-8 3,7,-12,12,7,-8', 'spruce_fence')


@build('laydown', size=(97, 46, 97), base=(48, 4, 48))
def laydown(g):
    y, c = 4, 48; g.cyl(c, y + 1, c, 46, 25, 'air'); g.where(0, y, 0, 96, y, 96, lambda X, Y, Z: np.hypot(X - c, Z - c) <= 46, mix(('grass_block', 5), ('dusk_grass', 3), ('coarse_dirt', 1)))
    for n in range(5): g.where(0, y + n, 0, 96, y + n, 96, lambda X, Y, Z: ((R := np.hypot(X - c, Z - c)) > 37 + n) & (R < 47 - n) & (abs(Z - c) > 5), 'dusk_grass' if n else 'dirt')
    g.path([(0, y, c), (30, y, c), (c, y, c), (96, y, c)], GROUND, 5); g.path([(c, y, c), (c, y, 14)], GROUND, 3); g.path([(c, y, c), (c, y, 82)], GROUND, 3); g.disc(c, y, c, 9, mix(('road_slab_stone', 2), ('road_earth', 3)))
    g.disc(c, y, c, 2, 'gravel'); [g.set(c + a, y + 1, c + b, 'campfire[lit=true]') for a, b in ((0, 0), (1, 0), (0, 1))]
    plots = [(12, 22, 26, 34, 'board_red', 'slate_shingle', 'south'), (33, 10, 44, 24, 'board_blue', 'red_felt', 'south'), (54, 11, 68, 23, 'board_ochre', 'slate_shingle', 'south'), (71, 24, 84, 35, 'board_green', 'red_felt', 'south'), (12, 60, 25, 72, 'board_bone', 'tread_felt', 'north'), (30, 72, 44, 84, 'board_green', 'slate_shingle', 'north'), (54, 73, 66, 85, 'board_red', 'red_felt', 'north'), (70, 61, 84, 72, 'board_blue', 'slate_shingle', 'north')]
    for n, (x0, z0, x1, z1, w, r, d) in enumerate(plots):
        s = 1 if d == 'south' else -1; dx, dz = hut(g, x0, y + 1, z0, x1, z1, w, r, d, 4, 'x' if x1 - x0 >= z1 - z0 else 'z', lamp='amber_lamp_out'); front = z1 if s > 0 else z0; g.box(x0, y + 1, front + s, x1, y + 1, front + 3 * s, 'spruce_planks'); g.set(dx, y + 1, front + 4 * s, f'spruce_stairs[facing={"north" if s > 0 else "south"}]'); [g.box(x, y + 2, front + 3 * s, x, y + 5, front + 3 * s, 'spruce_fence') for x in (x0, x1)]; g.box(x0 - 1, y + 6, front + s, x1 + 1, y + 6, front + 4 * s, 'spruce_slab[type=bottom]')
        for k, x in enumerate(range(x0 + 1, x1, 3)): abs(x - dx) > 1 and g.set(x, y + 2, front + 2 * s, f'spruce_stairs[facing={"north" if s > 0 else "south"}]')            # every chair faces the road
        g.bed(x0 + 2, y + 2, z0 + 2, 'south', ('red', 'blue', 'yellow', 'green')[n % 4], side=False); table(g, x1 - 3, y + 2, (z0 + z1) // 2, 2, 1, 'spruce'); hearth(g, x1 - 3, y + 2, z0 + 2, 'south', 9); g.rug(dx - 1, y + 2, (z0 + z1) // 2 - 1, dx + 1, (z0 + z1) // 2 + 1, ('red', 'light_blue', 'orange', 'green')[n % 4]); stair_sign(g, x0 + 2, y + 3, front, d); g.light((x0 + x1) // 2, y + 4, (z0 + z1) // 2 + 1, 12)
        for q in (x0, x1): g.box(q, y, z0, q, y, z1, 'rope_beam[axis=z]')
    g.garden(28, y, 36, 40, 42, ('shelf_barley', 'sorrel', 'kneeroot'), 'coarse_dirt', density=.9); g.garden(56, y, 54, 68, 60, ('sorrel', 'kneeroot', 'shelf_barley'), 'coarse_dirt', density=.9); g.garden(57, y, 35, 66, 40, ('poppy', 'road_thistle', 'oxeye_daisy'), density=.8)
    for a, b in ((-20, 4), (-10, -4), (10, 4), (20, -4), (32, 4), (-32, -4)): g.box(c + a, y + 1, c + b, c + a, y + 4, c + b, 'spruce_fence'); g.set(c + a, y + 5, c + b, 'amber_lamp_out')
    g.box(c - 5, y + 1, c - 9, c + 4, y + 1, c - 9, 'spruce_stairs[facing=north]'); g.set(c + 6, y + 1, c - 9, 'law_board'); g.lamp_post(c + 12, y + 1, c - 13, 4, 'spruce_fence', 'amber_lamp', None, 'road_slate')
    windmill(g, 21, y, 47 - 6, 24, 'sail_cloth', 'south', .7); [g.tree(a, y + 1, b, 'oak', h) for a, b, h in ((49, 28, 9), (30, 62, 8), (70, 48 - 9, 8), (88, 60, 7), (46, 66, 8))]; g.fountain(c - 12, y + 1, c + 12, 3, 'road_slab_stone')
    # the reins that nobody took down
    g.box(78, y + 1, 47, 78, y + 3, 47, 'spruce_fence'); g.box(78, y + 3, 48, 78, y + 3, 50, 'harness'); g.sphere(80, y + 1, 40, 2, 'hay_block')
    for who, x, z in (('osk', c - 4, c - 6), ('tace', 62, 28), ('wen', 76, c), ('marl', c + 4, c + 6), ('pim', 58, 30)): g.mark(f'point:laydown_{who}', x, y + 1, z); who in ('osk', 'tace', 'wen') and g.mark(f'npc:{who}', x, y + 1, z)
    g.mark('chest:laydown', 24, y + 2, 25); g.mark('chest:laydown', 64, y + 2, 13); g.mark('item:house_key', 15, y + 2, 70); g.mark('item:house_key', 42, y + 2, 82); g.mark('mob:dawdle:2', 34, y + 1, 58); g.mark('mob:amble_calf:1', 74, y + 1, 52)


LAPS = 20


def lap(n, k=1.0): a = n * 2 * math.pi / LAPS; return 70 + 58 * k * math.cos(a), 56 + 42 * k * math.sin(a)


@build('heel_lake', size=(141, 46, 113), base=(70, 9, 56))
def heel_lake(g):
    """From high up it is the print of a bare foot."""
    y = 9; g.box(0, y + 1, 0, 140, 45, 112, 'air'); X, Z = np.meshgrid(np.arange(141), np.arange(113), indexing='ij'); e = lambda a, b, p, q: ((X - a) / p) ** 2 + ((Z - b) / q) ** 2
    foot = np.minimum.reduce([e(38, 56, 21, 19), e(62, 60, 26, 15), e(82, 57, 20, 22)]); toes = [e(109, 36, 6, 7), e(114, 49, 4.8, 5), e(115, 60, 4.4, 4.6), e(112, 70, 4, 4.2), e(107, 78, 3.6, 3.8)]; q = np.minimum.reduce([foot, *toes]); wet = q < 1
    shore = (((X - 70) / 66) ** 2 + ((Z - 56) / 50) ** 2 < 1) & ~wet; span(g, X[shore], Z[shore], y, y, mix(('dusk_grass', 6), ('road_slate', 1), ('grass_block', 2))); near = (q >= 1) & (q < 1.25); span(g, X[near], Z[near], y, y, mix(('road_slate', 3), ('gravel', 2)))
    depth = np.round(6.5 * np.sqrt(np.maximum(0, 1 - q))).astype(int) + 1; span(g, X[wet], Z[wet], y - depth[wet] - 1, y - 1, mix(('road_slate', 5), ('clay', 1), ('gravel', 1))); span(g, X[wet], Z[wet], y - depth[wet] + 1, y - 1, 'water'); span(g, X[wet], Z[wet], y, y, 'air')
    road = [(*lap(n), 0) for n in range(LAPS + 1)]; g.path([(a, y, b) for a, b, _ in road], GROUND, 9, 'gravel'); g.path([(a, y + 1, b) for a, b, _ in road], 'air', 13, clear=9); g.path([(a, y, b) for a, b, _ in road], GROUND, 8)
    for n in range(LAPS): x, z = lap(n); g.mark(f'point:lap_{n}', x, y + 1, z); xo, zo = lap(n, 1.13); 0 < xo < 140 and 0 < zo < 112 and (g.box(xo, y + 1, zo, xo, y + 3, zo, 'spruce_fence'), g.set(xo, y + 4, zo, 'amber_lamp'))
    # cliff arch with ladders that somebody taller tied here
    for x in (8, 20): g.line((x, y - 2, 14), (x + (6 if x == 8 else -1), y + 24, 10), WALL, 4)
    g.line((13, y + 25, 10), (19, y + 25, 10), WALL, 3.6); g.line((8, y, 20), (4, y + 12, 26), WALL, 4)
    for x, low in ((11, 9), (14, 1), (17, 12)): g.box(x, y + low, 14, x, y + 27, 14, 'spruce_planks'); g.box(x, y + low, 15, x, y + 28, 15, 'air'); g.ladder(x, y + low, 15, 28 - low, 'south')
    g.box(10, y + 28, 7, 19, y + 28, 14, 'road_slate'); g.box(10, y + 29, 7, 19, y + 34, 15, 'air'); g.box(12, y + 28, 14, 17, y + 28, 14, 'stripped_oak_log[axis=x]'); g.set(18, y + 29, 8, 'milestone_post'); g.mark('point:footprint', 13, y + 29, 11); g.mark('chest:roadside', 16, y + 29, 8); guard(g, 9, y + 28, 6, 20, y + 31, 15)
    x, z = lap(5); g.mark('boss:number_six', x, y + 1, z); g.mark('point:six_start', x, y + 1, z); x, z = lap(3); g.mark('point:lake_wen', 125, y + 1, 92); g.rocks(127, y + 1, 95, 3, WALL); g.mark('rematch:number_six', 122, y + 1, 96); x, z = lap(6, .72); g.box(60, y - 1, 78, 60, y, 88, 'spruce_planks'); g.box(61, y, 78, 61, y, 88, 'spruce_planks')
    g.mark('item:house_key', 60, y + 1, 80); g.mark('mob:hearthbird:3', 96, y + 1, 92)
    for a, b in ((44, 52), (70, 66), (84, 52)):            # rafts with lamps, for whoever still swims out to look
        g.box(a - 2, y, b - 2, a + 2, y, b + 2, 'spruce_planks'); g.box(a, y + 1, b, a, y + 5, b, 'spruce_fence'); g.set(a, y + 6, b, 'amber_lamp'); g.box(a + 1, y + 3, b, a + 3, y + 5, b, 'kite_blue'); g.set(a - 2, y + 1, b + 1, 'packing_crate')
    hut(g, 84, y + 3, 80, 92, 87, 'board_blue', 'slate_shingle', 'north', 4, 'x'); g.box(83, y + 3, 77, 93, y + 3, 79, 'spruce_planks'); [g.box(x, y - 3, z, x, y + 2, z, POST) for x in (84, 92) for z in (78, 87)]; g.box(88, y - 1, 76, 88, y + 3, 76, 'net_ladder[facing=north]'); g.box(88, y - 1, 77, 88, y + 2, 77, 'rope_beam[axis=y]'); g.bed(85, y + 4, 84, 'south', 'blue', side=False); g.mark('chest:roadside', 91, y + 4, 85)
    for a, b, h in ((6, 98, 12), (133, 10, 13), (134, 100, 11), (4, 46, 10), (66, 108, 11)): g.tree(a, y + 1, b, 'spruce', h)
    for a, b in ((100, 30), (106, 84), (30, 80), (52, 40)): g.rocks(a, y, b, 2, WALL)
    wet_ = np.isin(g.a[:, :-1], [1, g.id('water')]) & (g.a[:, 1:] == g.id('gravel')); g.a[:, 1:][wet_] = g.id('coarse_dirt')   # gravel would fall into the lake


site('toll_house', 'The Toll House', 625, 117, pad=10, icon='gate', hint='A house across the road. It still charges.')
site('laydown', 'Laydown', 665, 189, pad=8, icon='village', hint='Lamps turned low. Nobody in the line mentions it.', safe=True)
site('heel_lake', 'Heel Lake', 715, 261, pad=12, icon='lake', hint='At night something runs laps around it with every lamp lit.')


# --- on the roads -------------------------------------------------------------------------------------------------------
def ground(g, c, r, y=2, m=GROUND, h=20): g.cyl(c, y + 1, c, r, h, 'air'); g.where(0, y, 0, 2 * c, y, 2 * c, lambda X, Y, Z: np.hypot(X - c, Z - c) + 3 * g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 5) < r - 2, m)


@build('turnpike_gate', size=(41, 40, 41), base=(20, 2, 20))
def turnpike_gate(g):
    ground(g, 20, 18); y = 2
    for z in (12, 28): g.box(18, y, z - 2, 22, y, z + 2, 'road_slate'); g.box(19, y - 1, z - 1, 21, y, z + 1, 'air'); g.disc(20, y - 2, z, 1, 'coarse_dirt')       # two sockets, nobody in them
    for z in range(1, 41):
        if not 9 < z < 31: g.set(20, y + 1, z, 'road_slate_wall'); z % 5 == 0 and g.set(20, y + 2, z, 'road_slate_wall')
    hut(g, 24, y, 4, 31, 10, 'board_bone', 'slate_shingle', 'south', 4, 'x'); table(g, 26, y + 1, 6, 2, 1, 'spruce'); g.mark('chest:roadside', 30, y + 1, 5); g.box(10, y + 1, 32, 10, y + 5, 32, 'spruce_fence'); g.box(8, y + 5, 32, 12, y + 6, 32, 'board_red'); g.mark('boss:turnpike', 26, y + 1, 20); g.mark('rematch:turnpike', 32, y + 1, 14); g.mark('item:house_key', 28, y + 1, 8)
    [g.lamp_post(x, y + 1, z, 4, 'spruce_fence', 'amber_lamp', None, 'road_slate') for x, z in ((14, 13), (14, 27))]
    g.tower(6, y, 9, 3, 20, SLATE_WALL, 'slate_shingle', 'cone', 6, 'road_slab_stone', stair=True, door='east'); g.box(6, y + 27, 9, 6, y + 33, 9, 'spruce_fence'); [g.box(6 + i, y + 29, 9, 6 + i, y + 32, 9, 'kite_red') for i in range(1, 5)]; None
    g.tree(34, y + 1, 33, 'oak', 9); cart(g, 8, y, 24, load=5); cart(g, 6, y, 33, wheels=(1, 1, 0, 1)); g.rocks(36, y + 1, 12, 3, WALL); g.mark('point:turnpike_box', 22, 3, 6)  # beside the house, outside the fight


@build('sheepfold', size=(49, 32, 49), base=(24, 2, 24))
def sheepfold(g):
    ground(g, 24, 23, m=mix(('dusk_grass', 4), ('coarse_dirt', 2), ('road_earth', 1))); y = 2; a = lambda X, Z: np.degrees(np.arctan2(Z - 24, X - 24)) % 360
    for r, gap in ((20, 0), (13, 140), (7, 280)): g.where(0, y + 1, 0, 48, y + 2, 48, lambda X, Y, Z: (abs(np.hypot(X - 24, Z - 24) - r) < .8) & (abs((a(X, Z) - gap + 180) % 360 - 180) > 150 / r), WALL); g.where(0, y + 3, 0, 48, y + 3, 48, lambda X, Y, Z: (abs(np.hypot(X - 24, Z - 24) - r) < .5) & (abs((a(X, Z) - gap + 180) % 360 - 180) > 150 / r), 'road_slate_wall')
    g.mark('boss:drover', 24, y + 1, 24); g.mark('rematch:drover', 41, y + 1, 30); g.mark('mob:bellwether:1', 24, y + 1, 34); g.sphere(31, y + 1, 17, 2, 'hay_block'); g.mark('chest:roadside', 14, y + 1, 24); g.mark('item:house_key', 15, y + 1, 26)
    g.lamp_post(40, y + 1, 20, 4, 'spruce_fence', 'amber_lamp', None, 'road_slate'); g.box(38, y + 1, 37, 40, y + 1, 37, 'spruce_fence'); g.set(39, y + 2, 37, 'red_felt')
    g.tree(9, y + 1, 10, 'oak', 13); hut(g, 38, y, 4, 46, 11, 'board_green', 'tread_felt', 'south', 4, 'x'); g.bed(40, y + 1, 6, 'south', 'green', side=False); table(g, 43, y + 1, 8, 2, 1, 'spruce'); windmill(g, 7, y, 41, 14, 'sail_cloth', 'north', .5); g.mark('point:fold', 42, 3, 13)
    for a in range(0, 360, 40): x, z = 24 + 20 * math.cos(math.radians(a + 20)), 24 + 20 * math.sin(math.radians(a + 20)); g.set(x, y + 4, z, 'amber_lamp' if a % 80 else 'red_felt')


@build('quarry', size=(57, 46, 57), base=(28, 14, 28))
def quarry(g):
    y = 14; c = 28; g.cyl(c, y + 1, c, 27, 15, 'air'); rock = mix(('shelf_rock', 6), ('road_slab_stone', 1), ('terracotta', 1))
    for n in range(4): h = 26 - n * 4; g.box(c - h, y - n * 3 - 3, c - h, c + h, y - n * 3, c + h, rock); g.box(c - h + 4, y - n * 3 - 2, c - h + 4, c + h - (4 if n else 12), y - n * 3, c + h - 4, 'air')
    g.box(c - 10, y - 12, c - 10, c + 10, y - 12, c + 10, GROUND)
    for n in range(4): g.stairs(c - 23 + n * 4, y - n * 3 - 2, c + 18 - n * 4, 3, 'shelf_rock', 'west', 3)
    for x, z, h in ((19, 33, 3), (35, 19, 5), (35, 34, 2), (20, 20, 2)): g.box(x, y - 11, z, x + 2, y - 12 + h, z + 2, 'road_slab_stone')
    for x, z in ((29, 37), (22, 19)): g.ring(x, y - 9, z, 2, 'rope_beam', axis='z'); g.set(x, y - 9, z, 'harness')
    g.box(47, y + 1, 26, 47, y + 9, 26, POST); g.box(33, y + 9, 26, 50, y + 9, 26, 'rope_beam[axis=x]'); g.box(35, y - 4, 26, 35, y + 8, 26, 'chain'); g.box(34, y - 6, 25, 36, y - 5, 27, 'road_slab_stone')
    g.mark('boss:cartbreaker', c, y - 11, c); g.mark('rematch:cartbreaker', 46, y + 1, 33); g.mark('chest:luggage', 33, y - 11, 20); g.mark('npc:joss', 49, y + 1, 39); g.mark('item:house_key', 50, y + 1, 18); hut(g, 45, y, 42, 52, 48, 'board_ochre', 'red_felt', 'north', 4, 'x'); g.bed(46, y + 1, 46, 'south', 'red', side=False)
    [g.lamp_post(c + a, y - 11, c + b, 3, 'spruce_fence', 'amber_lamp', None, 'road_slate') for a, b in ((-8, 0), (8, 0))]
    for z in (6, 12): g.line((4, y, z), (9, y + 22, 9), POST, .6)                                  # the great crane, still holding a milestone
    g.line((9, y + 22, 9), (24, y + 27, 20), 'rope_beam[axis=x]', .7); g.line((9, y + 22, 9), (2, y + 17, 4), 'rope_beam[axis=x]', .7); g.box(24, y + 5, 20, 24, y + 26, 20, 'chain'); g.box(22, y - 1, 19, 26, y + 5, 21, 'road_slab_stone'); g.box(23, y + 1, 22, 25, y + 3, 22, 'board_bone'); g.ring(6, y + 5, 4, 4, 'rope_beam', 1.4, axis='z'); g.box(1, y + 14, 3, 4, y + 17, 6, 'road_slate')
    g.box(38, y - 2, 5, 45, y - 2, 7, 'spruce_planks'); [g.box(x, y - 8, z, x, y - 2, z, POST) for x in (38, 45) for z in (5, 7)]; g.crates(41, y - 1, 6, 4, 'packing_crate'); g.tree(5, y + 1, 48, 'oak', 7); lights(g, (47, y + 9, 26), (9, y + 20, 9), 4)
    g.rails('15,0,-20,15,0,15', 'spruce_fence')


@build('lamp_causeway', size=(61, 40, 61), base=(30, 5, 30))
def lamp_causeway(g):
    y = 5; c = 30; g.cyl(c, y + 1, c, 29, 12, 'air'); g.where(0, 1, 0, 60, y, 60, lambda X, Y, Z: np.hypot(X - c, Z - c) + 4 * g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 7) < 27, 'mud'); wet = lambda X, Y, Z: (np.hypot(X - c, Z - c) + 4 * g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 7) < 25) & (g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 6, 2) > -.35)
    g.where(0, 3, 0, 60, y, 60, wet, 'water'); g.box(0, y, c - 2, 60, y, c + 2, 'spruce_planks'); [g.box(x, 1, z, x, y, z, POST) for x in range(4, 60, 6) for z in (c - 3, c + 3)]
    for n, x in enumerate(range(7, 60, 9)): z = c - 3 if n % 2 else c + 3; g.box(x, y + 1, z, x, y + 3, z, 'spruce_fence'); g.set(x, y + 4, z, 'amber_lamp')
    g.where(0, y, 0, 60, y, 60, lambda X, Y, Z: (np.hypot(X - 40, Z - 44) < 7), mix(('dusk_grass', 3), ('mud', 1))); g.where(0, y, 0, 60, y, 60, lambda X, Y, Z: (abs(X - 40) < 2) & (Z > c) & (Z < 44), 'spruce_planks')
    hut(g, 34, y + 6, 46, 43, 53, 'board_green', 'slate_shingle', 'north', 4, 'x'); g.box(33, y + 6, 43, 44, y + 6, 45, 'spruce_planks'); [g.box(x, y - 2, z, x, y + 5, z, POST) for x in (34, 43) for z in (43, 53)]; g.box(38, y + 1, 43, 38, y + 6, 43, 'net_ladder[facing=north]'); g.box(38, y + 1, 44, 38, y + 5, 44, 'rope_beam[axis=y]'); g.bed(35, y + 7, 50, 'east', 'blue', side=False); g.mark('chest:yonder', 42, y + 7, 51)   # the keeper's house, on legs
    g.box(39, y + 14, 49, 39, y + 26, 49, POST); g.box(38, y + 27, 48, 40, y + 29, 50, 'amber_lamp'); g.pyramid(39, y + 30, 49, 2, 2, 'slate_shingle'); [(g.box(a, 1, b, a, y, b, 'spruce_log'), g.tree(a, y, b, 'dead', h)) for a, b, h in ((12, 14, 9), (48, 12, 11), (16, 48, 8))]; g.sphere(30, y - 1, 14, 4, 'spruce_planks', squash=.4); g.line((28, y + 1, 14), (33, y + 1, 14), 'air', 1); g.box(30, y, 14, 30, y + 9, 14, 'spruce_fence')
    g.mark('boss:second_lamp', 20, y + 1, c); g.mark('rematch:second_lamp', 43, y + 1, 46); g.mark('chest:roadside', 41, y + 1, 48); g.mark('item:house_key', 38, y + 1, 45); g.mark('point:lamp_island', 40, 6, 38)
    rng = np.random.default_rng(4)
    for a, b in rng.integers(6, 54, (60, 2)): abs(b - c) > 4 and math.hypot(a - c, b - c) < 24 and g.get(a, y, b) == 'mud' and g.set(a, y + 1, b, 'lantern_reed[half=lower]') or None
    for q in np.argwhere(g.a == g.id('lantern_reed[half=lower]')): g.set(q[0], q[1] + 1, q[2], 'lantern_reed[half=upper]')
    g.rails('3,6,13,7,6,13 9,6,13,14,6,15', 'spruce_fence')


@build('lost_property', size=(45, 34, 45), base=(22, 2, 22))
def lost_property(g):
    ground(g, 22, 21); y = 2; g.box(6, y + 1, 3, 38, y + 1, 8, 'spruce_planks'); [g.box(x, y + 2, z, x, y + 7, z, POST) for x in range(6, 39, 8) for z in (3, 8)]; g.roof(5, y + 8, 2, 39, 9, lambda X, Z: (Z - 1) * .4, 'red_felt')
    for x in range(8, 38, 3): g.box(x, y + 2, 3, x + 1, y + 2 + (x * 7) % 4, 4, mix(('packing_crate[axis=y]', 4), ('red_felt', 1), ('blue_wool', 1), ('hay_block', 1), ('harness', 1)))
    for a in range(16): b = a * 2.4; q = 11 + a % 4 * 2; crates(g, round(22 + q * math.cos(b)), y + 1, round(25 + q * .75 * math.sin(b)), 2 + a % 4)
    things = mix(('packing_crate[axis=y]', 5), ('packing_crate[axis=x]', 3), ('red_felt', 2), ('board_blue', 1), ('board_ochre', 1), ('hay_block', 1), ('gold_block', 1), ('bookshelf', 1), ('kite_blue', 1), ('spruce_planks', 1))
    for a, b, r, h in ((36, 34, 8, 19), (8, 33, 7, 12), (30, 40, 5, 8)): g.where(a - r, y, b - r, a + r, y + h, b + r, lambda X, Y, Z: np.hypot(X - a, Z - b) + 2 * g.noise(X * np.ones_like(Z) + Y, Z * np.ones_like(X) - Y, 3, 5) < r * (1 - (Y - y) / h) ** .8, things)
    g.box(36, y + 18, 34, 36, y + 22, 34, 'spruce_fence'); [g.box(36 - w, y + 23 + k, 34 - w, 36 + w, y + 23 + k, 34 + w, 'red_felt') for k, w in ((0, 3), (1, 2), (2, 1))]; g.ring(8, y + 11, 33, 3, 'rope_beam', axis='z'); g.set(20, y + 1, 36, 'spruce_door[half=lower,facing=north]'); g.set(20, y + 2, 36, 'spruce_door[half=upper,facing=north]')
    g.box(14, y + 5, 9, 30, y + 6, 9, 'board_bone'); g.mark('boss:left_luggage', 22, y + 1, 24); g.mark('rematch:left_luggage', 36, y + 1, 12); g.mark('npc:perrin', 11, y + 2, 7); g.mark('chest:luggage', 34, y + 2, 6); g.mark('chest:luggage', 22, y + 2, 5); g.mark('item:house_key', 28, y + 2, 7); g.hanging_lamp(14, y + 7, 6, 1, 'amber_lamp'); g.hanging_lamp(30, y + 7, 6, 1, 'amber_lamp'); tie(g, 14, y + 8, 6, 'chain'); tie(g, 30, y + 8, 6, 'chain')


@build('broken_bridge', size=(65, 50, 41), base=(32, 20, 20))
def broken_bridge(g):
    y = 20; g.box(0, y + 1, 0, 64, 49, 40, 'air')
    g.where(0, 1, 0, 64, y, 40, lambda X, Y, Z: abs(X - 32 + 4 * g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 9)) < 9 + (Y - 4) * .35, 'air'); g.where(0, 1, 0, 64, 3, 40, lambda X, Y, Z: abs(X - 32) < 12, 'road_slate'); g.where(0, 3, 0, 64, 4, 40, lambda X, Y, Z: abs(X - 32 + 4 * g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 9)) < 8, 'water')
    g.box(0, y, 17, 19, y, 23, GROUND); g.box(45, y, 17, 64, y, 23, GROUND)
    for x in (18, 46): [g.box(x, y - 4, z, x, y + 6, z, POST) for z in (16, 24)]; g.box(x, y + 6, 16, x, y + 6, 24, 'rope_beam[axis=z]')
    g.bridge((18, y, 20), (28, y - 1, 20), 'spruce_planks', 5, 'spruce_fence'); g.bridge((46, y, 20), (37, y - 1, 20), 'spruce_planks', 5, 'spruce_fence'); g.line((28, y + 1, 22), (37, y + 1, 22), 'spruce_planks'); g.line((28, y, 18), (30, y - 6, 18), 'spruce_planks')
    g.path([(47, y, 27), (44, y - 4, 32), (40, y - 9, 29), (37, y - 13, 24), (34, 4, 20)], 'road_slate', 3, clear=4); g.path([(17, y, 27), (20, y - 4, 32), (24, y - 9, 29), (28, y - 13, 24), (31, 4, 20)], 'road_slate', 3, clear=4)
    for x, col in ((12, 'board_red'), (52, 'board_blue')):                                             # two gate towers, each sure the other one started it
        for z in (12, 28): g.box(x - 2, y - 2, z - 2, x + 2, y + 16, z + 2, SLATE_WALL); g.hip(x - 3, y + 17, z - 3, x + 3, z + 3, 'slate_shingle', 1.6); g.set(x + (3 if x < 32 else -3), y + 9, z, 'amber_lamp')
        g.box(x - 1, y + 11, 13, x + 1, y + 15, 27, col); g.box(x - 1, y + 16, 13, x + 1, y + 16, 27, 'road_slab_stone'); g.battlement([(x - 1, y + 17, 15), (x - 1, y + 17, 25)], 'road_slate') if False else None; s = 1 if x < 32 else -1; g.box(x + s * 2, y + 8, 18, x + s * 2, y + 14, 22, 'kite_red' if x < 32 else 'kite_blue')
    g.box(24, 5, 2, 24, y, 2, 'water') if False else None; g.tree(6, y + 1, 34, 'poplar', 10); g.tree(59, y + 1, 7, 'poplar', 11); lights(g, (14, y + 14, 16), (50, y + 14, 16), 6)
    g.mark('npc:sib', 58, y + 1, 27); g.mark('point:sib_camp', 58, y + 1, 27); g.set(57, y + 1, 25, 'campfire[lit=true]'); g.box(55, y + 1, 29, 57, y + 3, 31, 'red_felt'); g.box(56, y + 1, 29, 56, y + 2, 30, 'air'); g.mark('chest:roadside', 8, y + 1, 27); g.mark('point:bridge_end', 26, y + 1, 20); g.mark('item:house_key', 40, 5, 20); [g.lamp_post(x, y + 1, 15, 4, 'spruce_fence', 'amber_lamp', None, 'road_slate') for x in (15, 49)]


for _b, _n, _d, _a, _h in (('turnpike_gate', 'The Empty Gateposts', 352, 81, 'Two sockets by the road. The posts went for a walk.'), ('sheepfold', 'The Sheepfold', 352, 153, 'Three walls inside each other, and something that likes them full.'), ('quarry', 'Wheel Quarry', 575, 153, 'The road is cut into the rock here. So are some carts.'),
                           ('lamp_causeway', 'The Causeway', 352, 225, 'Count the lamps.'), ('lost_property', 'Lost Property', 575, 225, 'Everything anybody ever dropped, sorted by nobody.'), ('broken_bridge', 'The Short Bridge', 575, 297, 'It is a bridge from both sides.')):
    site(_b, _n, _d, _a, pad=8, icon='road', hint=_h)


# --- Yonder: the mother of all beasts, and the town on her back -----------------------------------------------------------
YS, YB = (178, 122, 78), (88, 2, 38)                     # size and base; she looks east. Three places of the world are kept free for her
HIDE_ = mix(('amble_hide', 8), ('brown_terracotta', 1), ('yonder_moss', 1)); DECK = 67
YCOL = dict(red=('board_red', 'slate_shingle'), ochre=('board_ochre', 'red_felt'), blue=('board_blue', 'tread_felt'), green=('board_green', 'slate_shingle'), bone=('board_bone', 'red_felt'))


def blob3(g, c, r, m, p=2.0, lo=None):
    """A rounded body part: centre, half axes."""
    (x, y, z), (a, b, d) = c, r; g.where(x - a, max(1, y - b if lo is None else lo), z - d, x + a, y + b, z + d, lambda X, Y, Z: abs((X - x) / a) ** p + abs((Y - y) / b) ** p + abs((Z - z) / d) ** p <= 1, m)


def wind(g, x, y, z, r0, r1, h, m='spruce_planks', rail='spruce_fence', start=0.):
    """A stair of half steps round something thick. Rises half a block for every block walked."""
    R = (r0 + r1) / 2; n = int(h * 2); step = 1.0 / R; X, Z = np.meshgrid(np.arange(math.floor(x - r1) - 1, math.ceil(x + r1) + 2), np.arange(math.floor(z - r1) - 1, math.ceil(z + r1) + 2), indexing='ij'); D = np.hypot(X - x, Z - z); A = np.arctan2(Z - z, X - x); band = (D >= r0) & (D <= r1); last = None
    for k in range(n + 1):
        a = start + k * step; q = band & (abs((A - a + math.pi) % (2 * math.pi) - math.pi) <= step * .8); Y = y + k // 2; xs, zs = X[q], Z[q]
        for j in range(1, 4): g.put(xs, np.full(xs.shape, Y + j), zs, 'air')
        g.put(xs, np.full(xs.shape, Y), zs, f'spruce_slab[type={"top" if k % 2 else "bottom"}]'); e = q & (D > r1 - 1)
        if k % 2 == 0: g.put(X[e], np.full(int(e.sum()), Y + 1), Z[e], rail)
        last = (x + R * math.cos(a), Y, z + R * math.sin(a), a)
        if k % 14 == 7: g.set(x + (r1 + .2) * math.cos(a), Y + 2, z + (r1 + .2) * math.sin(a), 'amber_lamp')
    return last


def storey(g, x0, y, z0, x1, z1, wall, m='spruce_planks', h=6, seed=0):
    """One floor of the Stack: posts, windows that glow, a ledge all round. Floor at y, next floor at y+h."""
    g.box(x0 - 2, y, z0 - 2, x1 + 2, y, z1 + 2, m); g.box(x0, y + 1, z0, x1, y + h - 1, z1, 'air'); g.walls(x0, y + 1, z0, x1, y + h - 1, z1, wall); g.walls(x0, y + h - 1, z0, x1, y + h - 1, z1, 'rope_beam[axis=x]')
    for x in range(x0, x1 + 1):
        for z in ((z0, z1) if x not in (x0, x1) else range(z0, z1 + 1)):
            t = (x - x0) + (z - z0)
            if x in (x0, x1) and z in (z0, z1) or t % 6 == 0: g.box(x, y + 1, z, x, y + h - 1, z, POST)
            elif t % 6 in (2, 3, 4) and h > 4: g.box(x, y + 2, z, x, y + 3, z, 'glass_pane' if (t // 6 + seed) % 3 else 'amber_lamp')
    for i, x in enumerate(range(x0 - 2, x1 + 3, 3)): [g.set(x, y - 1, z, 'spruce_stairs[facing=%s,half=top]' % f) for z, f in ((z0 - 2, 'south'), (z1 + 2, 'north'))]
    g.railing([(x0 - 2, y + 1, z0 - 2), (x1 + 2, y + 1, z0 - 2), (x1 + 2, y + 1, z1 + 2), (x0 - 2, y + 1, z1 + 2), (x0 - 2, y + 1, z0 - 2)], 'spruce_fence')
    for x in (x0 - 2, x1 + 2):
        for z in (z0 - 2, z1 + 2): g.set(x, y + 2, z, 'amber_lamp')


def flight(g, x, y, z, h, facing, w=2):
    """A stair through the floor above, with room for heads."""
    o = DIRS[facing]; s = DIRS[OPP[facing]]
    for k in range(h):
        X, Z = x + o[0] * k, z + o[1] * k; a = (0, 1) if o[0] else (1, 0)
        for i in range(w): px, pz = X + a[0] * i, Z + a[1] * i; g.box(px, y + k + 1, pz, px, y + k + 4, pz, 'air'); g.set(px, y + k, pz, f'spruce_stairs[facing={facing}]'); k and g.set(px, y + k - 1, pz, f'spruce_stairs[facing={OPP[facing]},half=top]')


@build('yonder', size=YS, base=YB)
def yonder(g):
    """She has been lifting that foot since spring."""
    cz, y0 = 38, 2
    # legs first: six of them, one in the air
    feet = [(38, -15), (36, 15), (78, -15), (82, 15), (118, -15), (124, 15)]; lifted = 5
    for i, (x, s) in enumerate(feet):
        z, up = cz + s, 11 if i == lifted else 0; top = (x + (4 if x < 60 else 0 if x < 100 else -6), 44, cz + s * .8); knee = (x + (3 if i != lifted else 7), 24 + up * .6, z); foot = (x, 5 + up, z)
        g.line(top, knee, HIDE_, 8.4); g.line(knee, foot, HIDE_, 6.4); g.sphere(knee[0] + 2, knee[1], z, 7.4, HIDE_); g.cyl(x + 1, max(1, 1 + up), z, 8.4, 5, HIDE_); g.cyl(x + 1, 1 + up, z, 8, 1, 'amble_belly')
        for k in (-5, 0, 5): g.sphere(x + 8.4, 2.4 + up, z + k, 3, 'amble_toe', squash=.9)
        for dy in (0, 1, 2): g.ring(knee[0] - 1, 34 + dy, cz + s * .87, 9, 'harness' if dy == 1 else 'red_felt', 1.6) if i in (0, 3, 4) else None
    # body, humps, neck, head
    blob3(g, (80, 46, cz), (60, 17.5, 20), HIDE_, 2.5); blob3(g, (42, 48, cz), (24, 19, 22), HIDE_, 2.3); blob3(g, (118, 49, cz), (24, 19.5, 22.5), HIDE_, 2.3); blob3(g, (80, 40, cz), (56, 13, 17), 'amble_belly', 2.4)
    for a, b, r in (((132, 52, cz), (150, 62, cz), 10.5), ((148, 61, cz), (158, 63, cz), 9)): g.line(a, b, HIDE_, r)
    blob3(g, (160, 62, cz), (13, 10.5, 10.5), HIDE_, 2.3); blob3(g, (169, 57, cz), (8, 7.5, 8), 'amble_belly', 2.2); [g.sphere(176, 58, cz + s * 3, 1.2, 'black_terracotta') for s in (-1, 1)]
    for s in (-1, 1):
        g.sphere(164, 65, cz + s * 9.6, 2.2, 'amble_eye'); g.line((163, 69, cz + s * 8), (168, 68, cz + s * 9), HIDE_, 1.4)
        g.where(140, 60, cz - 38, 162, 92, cz + 38, lambda X, Y, Z: (abs((X - 151) - (Y - 72) * -.18) < 1.4) & (((Y - 73) / 11.) ** 2 + ((Z - cz - s * 17) / 9.) ** 2 < 1), HIDE_); g.where(140, 60, cz - 38, 162, 92, cz + 38, lambda X, Y, Z: (abs((X - 152.6) - (Y - 72) * -.18) < 1) & (((Y - 73) / 8.) ** 2 + ((Z - cz - s * 17) / 6.) ** 2 < 1), 'amble_belly'); g.sphere(151, 67, cz + s * 11, 4, HIDE_)
        g.line((168, 52, cz + s * 8), (175, 44, cz + s * 11), 'amble_toe', 2); g.line((175, 44, cz + s * 11), (177, 50, cz + s * 13), 'amble_toe', 1.2); g.box(175, 38, cz + s * 11, 175, 42, cz + s * 11, 'chain'); g.sphere(175, 36, cz + s * 11, 1.6, 'amber_lamp')
    g.line((18, 50, cz), (8, 34, cz), HIDE_, 3); g.line((8, 34, cz), (5, 18, cz + 3), HIDE_, 1.6); g.sphere(5, 15, cz + 3, 3.4, 'yonder_moss')
    # the meadow on her: moss, grass, small trees where nobody has built
    P_ = np.argwhere((g.a[:, 1:, :] <= 1) & (g.a[:, :-1, :] > 1)); rng = g.rng
    ids = {g.id(n) for n in ('amble_hide', 'brown_terracotta', 'yonder_moss')}
    for x, y, z in P_:
        if y > 44 and g.a[x, y, z] in ids and g.noise(x * 1., z * 1., 9, 3) > -.1: g.a[x, y, z] = g.id('yonder_moss'); rng.random() < .3 and y + 1 < 120 and g.set(x, y + 1, z, ('short_grass', 'fern', 'dandelion', 'short_grass')[int(rng.integers(4))])
    # harness: three girdles and the deck
    for x in (52, 80, 106): g.where(x - 1, 22, 8, x + 1, 68, 68, lambda X, Y, Z: (abs((Y - 46) / 19.) ** 2.5 + abs((Z - cz) / 21.8) ** 2.5 <= 1.06) & (abs((Y - 46) / 17.5) ** 2.5 + abs((Z - cz) / 20.) ** 2.5 > .97), 'harness')
    d0, d1, e0, e1 = 24, 132, cz - 25, cz + 25; Y = DECK; oval = lambda X, Z: abs((X - 78) / 55.) ** 5 + abs((Z - cz) / 25.6) ** 5
    g.where(d0 - 2, Y + 1, e0 - 2, d1 + 2, 121, e1 + 2, lambda X, Y_, Z: oval(X, Z) <= 1.02, 'air'); g.where(d0 - 2, Y, e0 - 2, d1 + 2, Y, e1 + 2, lambda X, Y_, Z: oval(X, Z) <= 1, mix(('spruce_planks', 6), ('oak_planks', 1), ('stripped_spruce_log[axis=x]', 1))); g.where(d0 - 2, Y - 1, e0 - 2, d1 + 2, Y - 1, e1 + 2, lambda X, Y_, Z: (oval(X, Z) <= .98) & ((X % 9 == 0) | (abs(Z - cz) % 12 == 0)), 'rope_beam[axis=z]')
    g.where(d0 - 2, Y, e0 - 2, d1 + 2, Y, e1 + 2, lambda X, Y_, Z: (oval(X, Z) <= 1) & (oval(X, Z) > .88), 'rope_beam[axis=x]'); g.where(d0 - 2, Y + 1, e0 - 2, d1 + 2, Y + 1, e1 + 2, lambda X, Y_, Z: (oval(X, Z) <= 1) & (oval(X, Z) > .887), 'spruce_fence')
    for x in range(30, 130, 9):                          # brackets, lamps and long cloths over the side
        for s in (-1, 1):
            g.line((x, Y - 1, cz + s * 24), (x, Y - 9, cz + s * 19), 'rope_beam[axis=y]')
            if g.free(x, Y, cz + s * 25): continue   # the deck is an oval
            g.box(x, Y + 1, cz + s * 25, x, Y + 4, cz + s * 25, 'spruce_fence'); g.set(x, Y + 5, cz + s * 25, 'amber_lamp')
            if x % 2: g.box(x + 3, Y - 15, cz + s * 26, x + 6, Y, cz + s * 26, ('red_felt', 'kite_blue', 'kite_red')[x // 9 % 3]); g.box(x + 4, Y - 17, cz + s * 26, x + 5, Y - 16, cz + s * 26, ('red_felt', 'kite_blue', 'kite_red')[x // 9 % 3])
    # the way up: round the middle leg on the south side, then along her flank
    lx, lz = 82, cz + 15; end = wind(g, lx + 1, 3, lz, 9.4, 12.2, 27, start=1.6); ex, ey, ez = round(end[0]), end[1], round(end[2])
    fz = cz + 29; g.box(min(ex, 72) - 1, 30, fz - 2, max(ex, 96) + 1, 30, fz + 1, 'spruce_planks'); g.box(min(ex, 72) - 1, 31, fz - 2, max(ex, 96) + 1, 34, fz + 1, 'air'); g.line((ex, 30, ez), (ex, 30, fz), 'spruce_planks', 1.4); g.where(ex - 2, 31, min(ez, fz) - 1, ex + 2, 33, max(ez, fz) + 1, lambda X, Y_, Z: True, 'air')
    flight(g, 74, 31, fz, 18, 'west', 2) if False else None
    for k in range(18): x = 92 - k; g.box(x, 31 + k + 1, fz, x, 31 + k + 4, fz + 1, 'air'); [g.set(x, 31 + k, fz + i, 'spruce_stairs[facing=west]') for i in (0, 1)]; [g.set(x, 30 + k, fz + i, 'spruce_stairs[facing=east,half=top]') for i in (0, 1)]; g.set(x, 32 + k, fz + 2, 'spruce_fence'); g.set(x, 31 + k, fz + 2, 'rope_beam[axis=x]')
    g.box(70, 48, fz - 1, 74, 48, fz + 2, 'spruce_planks'); g.box(70, 49, fz - 1, 74, 53, fz + 2, 'air'); g.railing([(70, 49, fz - 1), (70, 49, fz + 2), (73, 49, fz + 2)], 'spruce_fence')
    for k in range(19): x = 74 + k; g.box(x, 49 + k + 1, fz - 2, x, 49 + k + 4, fz - 1, 'air'); [g.set(x, 49 + k, fz - 2 + i, 'spruce_stairs[facing=east]') for i in (0, 1)]; [g.set(x, 48 + k, fz - 2 + i, 'spruce_stairs[facing=west,half=top]') for i in (0, 1)]
    g.box(93, Y, fz - 6, 96, Y, fz, 'spruce_planks'); g.box(93, Y + 1, fz - 8, 95, Y + 5, fz - 1, 'air'); g.railing([(93, Y + 1, fz), (96, Y + 1, fz), (96, Y + 1, fz - 4)], 'spruce_fence'); [g.box(x, 31, fz + 2, x, 47, fz + 2, POST) for x in (72,)]
    for x in (74, 92): g.line((x, 48 if x == 74 else 31, fz + 1), (x, 38 if x == 74 else 24, cz + 18), 'rope_beam[axis=y]')
    guard(g, 56, 5, 40, 100, 72, 72)
    # the hoist for people who have seen enough stairs
    hx, hz = 58, cz + 28; g.box(hx, 3, hz, hx, 3, hz, 'hoist'); g.disc(hx, 2, hz, 3, 'road_slab_stone'); g.mark('point:yonder_foot', hx + 2, 3, hz + 1); g.box(hx - 1, Y, hz - 3, hx + 1, Y, hz - 2, 'spruce_planks'); g.line((hx, Y + 1, hz - 6), (hx, Y + 7, hz), 'rope_beam[axis=y]', .5); g.box(hx, 6, hz, hx, Y + 6, hz, 'chain'); g.set(hx + 2, Y + 1, hz - 6, 'hoist'); g.mark('point:yonder_deck', hx + 3, Y + 1, hz - 9); [g.set(hx + a, 3, hz - 2, 'packing_crate') for a in (-2, 2)]
    # the Stack: six storeys, none of them straight above the last
    S = [(62, 92, 26, 50, 'board_red'), (66, 92, 28, 48, 'board_ochre'), (64, 86, 30, 50, 'board_blue'), (68, 88, 28, 44, 'board_bone'), (68, 84, 31, 45, 'board_green'), (71, 83, 32, 43, 'board_red')]; h = 6
    for n, (x0, x1, z0, z1, w) in enumerate(S): storey(g, x0, Y + n * h, z0, x1, z1, w, seed=n)
    x0, x1, z0, z1, _ = S[-1]; t = Y + len(S) * h; g.box(x0 - 2, t, z0 - 2, x1 + 2, t, z1 + 2, 'spruce_planks'); g.gable(x0, t, z0, x1, z1, 'slate_shingle', 'x', 1, 1, wall='board_red') if False else None
    x0, x1, z0, z1, _ = S[0]; [g.box((x0 + x1) // 2 - 1, Y + 1, z, (x0 + x1) // 2 + 2, Y + 2, z, 'air') for z in (z0 - 2, z1 + 2)]
    # storeys are joined by stairs inside, east and west by turns
    for n in range(len(S)):
        x0, x1, z0, z1, w = S[n]; nx = S[n + 1] if n + 1 < len(S) else (72, 82, 33, 42); y = Y + n * h; a = max(x0, nx[0]) + 2; b = min(x1, nx[1]) - 2
        zz = max(z0, nx[2]) + 1 if n % 2 == 0 else min(z1, nx[3]) - 2; flight(g, b if n % 2 else a, y + 1, zz, h, 'west' if n % 2 else 'east', 2)
        dz = z1; g.box((x0 + x1) // 2, y + 1, z1, (x0 + x1) // 2 + 1, y + 3, z1, 'air'); g.box((x0 + x1) // 2, y + 1, z0, (x0 + x1) // 2 + 1, y + 3, z0, 'air'); n and g.hanging_lamp((x0 + x1) // 2, y + h - 1, (z0 + z1) // 2, 1, 'amber_lamp'); g.light((x0 + x1) // 2 - 6, y + 3, (z0 + z1) // 2, 13); g.light((x0 + x1) // 2 + 6, y + 3, (z0 + z1) // 2, 13)
    # what is on the floors
    y = Y + 1; table(g, 80, y, 34, 7, 2, 'spruce'); table(g, 80, y, 41, 7, 2, 'spruce'); g.box(66, y, 40, 66, y, 47, 'spruce_planks'); [g.set(66, y + 1, z, 'potted_fern' if z % 3 else 'cake') for z in range(40, 48, 2)]; hearth(g, 64, y, 44, 'east', 5); g.mark('npc:nan', 64, y, 41); g.rug(72, y, 34, 78, 44, 'red', 'yellow'); [g.barrels(90, y, z, 4) for z in (30, 46)]; g.hanging_lamp(76, Y + 5, 39, 1, 'amber_lamp')
    y += h; [g.bed(x, y, 46, 'north', c, side=False) for x, c in ((70, 'red'), (73, 'blue'), (76, 'yellow'), (79, 'green'), (82, 'red'), (85, 'blue'))]; g.rug(72, y, 36, 86, 41, 'orange'); g.set(90, y, 30, 'loom'); g.mark('item:house_key', 88, y, 38); books(g, 91, y, 36, 5, 3, 'west')
    y += h; g.set(70, y, 34, 'map_table'); [g.chair(x, y, z, 'west', 'spruce') for x in (76, 79, 82) for z in (36, 39, 42)]; books(g, 74, y, 31, 9, 3, 'south'); g.box(65, y + 1, 36, 65, y + 3, 44, 'green_terracotta'); g.rug(72, y, 45, 82, 48, 'light_blue'); [g.set(x, y, z, 'air') for x in range(72, 83) for z in range(45, 49) if g.free(x, y - 1, z)]
    y += h; [g.crates(x, y, z, 6, mix(('packing_crate[axis=y]', 3), ('packing_crate[axis=x]', 2), ('hay_block', 1))) for x, z in ((72, 41), (80, 41), (85, 40))]; g.mark('chest:yonder', 86, y, 31); g.set(74, y, 30, 'smithing_table'); g.set(75, y, 30, 'grindstone[face=floor,facing=south]'); g.ring(78, y + 2, 43, 2, 'rope_beam', axis='z')
    y += h; g.bed(82, y, 33, 'south', 'purple', side=False); g.set(80, y, 33, 'chest[facing=south]'); table(g, 75, y, 41, 3, 1, 'spruce'); hearth(g, 81, y, 43, 'north', 6); g.rug(74, y, 35, 80, 39, 'purple', 'yellow'); books(g, 72, y, 32, 4, 3, 'south'); g.mark('item:house_key', 71, y, 40)
    y += h; [g.set(x, y, 33, 'potted_fern') for x in (73, 77, 81) if not g.free(x, y - 1, 33)]; g.set(76, y, 41, 'spyglass' if False else 'cartography_table'); g.rug(74, y, 36, 80, 39, 'white')
    # on the roof: the great lamp and the bell that can be heard in five camps
    g.box(70, t, 31, 84, t, 44, 'spruce_planks'); flight(g, 80, Y + 31, 40, 6, 'west', 2); g.railing([(69, t + 1, 30), (85, t + 1, 30), (85, t + 1, 45), (69, t + 1, 45), (69, t + 1, 30)], 'spruce_fence'); [g.box(x, t + 1, z, x, t + 7, z, 'rope_beam[axis=y]') for x in (72, 82) for z in (33, 42)]
    zz = 33; g.box(74, t, 33, 79, t, 34, 'air') if False else None
    g.box(74, t + 4, 35, 80, t + 8, 40, 'amber_lamp'); [g.box(x, t + 3, z, x, t + 9, z, 'harness') for x in (73, 81) for z in (34, 41)]; g.box(73, t + 3, 34, 81, t + 3, 41, 'rope_beam[axis=x]'); g.hip(72, t + 9, 33, 82, 42, 'red_felt', 1); g.box(77, t + 14, 37, 77, 121, 37, 'spruce_fence'); g.mark('point:yonder_top', 71, t + 1, 38); g.mark('chest:yonder', 83, t + 1, 38); stair_sign(g, 77, Y + 3, 51, 'south')
    # fore: a windmill over the shoulders and small houses; aft: gardens
    windmill(g, 116, Y + 1, cz, 24, 'kite_red', 'south', .5); g.box(115, Y + 1, cz + 3, 117, Y + 3, cz + 6, 'air')
    for a, b, k, door in ((100, 16, 'blue', 'south'), (112, 15, 'ochre', 'south'), (101, 53, 'green', 'north'), (113, 54, 'red', 'north'), (32, 17, 'bone', 'south'), (44, 15, 'red', 'south'), (45, 54, 'blue', 'north')):
        w, r = YCOL[k]; hut(g, a, Y, b, a + 9, b + 7, w, r, door, 4, 'x'); g.bed(a + 2, Y + 1, b + 2, 'south', ('red', 'blue', 'yellow')[a % 3], side=False); table(g, a + 6, Y + 1, b + 4, 2, 1, 'spruce'); g.rug(a + 3, Y + 1, b + 3, a + 5, b + 5, 'brown')
    g.mark('chest:yonder', 118, Y + 1, 17); g.mark('item:house_key', 107, Y + 1, 55); g.mark('chest:yonder', 34, Y + 1, 22)
    g.garden(28, Y, 32, 42, 38, ('shelf_barley', 'sorrel', 'kneeroot', 'shelf_barley'), 'coarse_dirt', density=.9); g.garden(28, Y, 42, 42, 46, ('poppy', 'cornflower', 'oxeye_daisy'), density=.8); [g.tree(x, Y + 1, z, 'cherry', 6) for x, z in ((50, 36), (31, 50))]; g.bush(54, Y + 1, 29); g.mark('mob:bellwether:1', 48, Y + 1, 42); g.mark('mob:amble_calf:1', 52, Y + 1, 44)
    for a, b in ((54, 26), (98, 30), (98, 46), (54, 50)): g.market_stall(a, Y + 1, b, 'west' if a > 80 else 'east', ('red', 'white') if b < 40 else ('blue', 'yellow'))
    for a, b in (((69, t + 6, 31), (30, Y + 6, 14)), ((69, t + 6, 44), (30, Y + 6, 62)), ((85, t + 6, 31), (127, Y + 6, 14)), ((85, t + 6, 44), (127, Y + 6, 62)), ((69, t + 6, 38), (26, Y + 8, 38))): lights(g, a, b, 3)
    for a, b, col, w in ((27, 24, 'kite_red', 11), (27, 52, 'kite_blue', 11), (128, 22, 'kite_blue', 8), (128, 54, 'kite_red', 8)):   # flags that point backwards: she is always on her way
        g.box(a, Y + 1, b, a, Y + 19, b, POST); g.set(a, Y + 20, b, 'amber_lamp')
        for i in range(1, w + 1): o = round(1.4 * math.sin(i * .8)); g.box(a - i, Y + 14, b + o, a - i, Y + 18 - i // 4, b + o, col)
    # four lashings hold it all
    for n, (a, b) in enumerate(((62, 20), (94, 20), (62, 56), (94, 57))): g.disc(a, Y, b, 2, 'road_slab_stone'); g.box(a - 2, Y + 1, b - 2, a + 2, Y + 4, b + 2, 'air'); g.set(a, Y + 1, b, 'lashing'); g.box(a, Y + 2, b, a, Y + 2, b, 'harness'); g.mark(f'point:lash_{n}', a + 1, Y + 1, b)
    g.mark('npc:halla', 124, Y + 1, cz); g.mark('rematch:loose_nell', 52, Y + 1, cz - 3); g.set(127, Y + 1, cz, 'road_drum')
    guard(g, 24, Y + 1, 10, 132, Y + 1, 66)
    [g.set(88 + a, 66, cz + b, 'amber_lamp') for a, b in ((-1, 0), (12, 7), (-5, 8), (20, 15), (20, -17))]   # under the deck
    # the bridge along her neck, and the seat between her ears
    g.box(130, Y, cz - 2, 134, Y, cz + 2, 'spruce_planks'); g.box(130, Y + 1, cz - 1, 134, Y + 3, cz + 1, 'air'); g.bridge((133, Y, cz), (150, Y + 6, cz), 'spruce_planks', 3, 'spruce_fence', 1); g.box(149, Y + 6, cz - 4, 160, Y + 6, cz + 4, 'spruce_planks'); g.box(149, Y + 7, cz - 4, 160, Y + 12, cz + 4, 'air'); [g.box(x, Y + 1, z, x, Y + 5, z, POST) for x in (150, 159) for z in (cz - 3, cz + 3)]; g.railing([(151, Y + 7, cz - 4), (160, Y + 7, cz - 4), (160, Y + 7, cz + 4), (151, Y + 7, cz + 4)], 'spruce_fence'); [g.box(x, Y + 7, z, x, Y + 11, z, 'spruce_fence') for x in (151, 160) for z in (cz - 4, cz + 4)]; g.pyramid(155, Y + 12, cz, 6, 4, 'red_felt'); g.set(155, Y + 11, cz, 'amber_lamp'); g.set(157, Y + 7, cz, 'spruce_stairs[facing=west]'); g.rug(152, Y + 7, cz - 2, 156, cz + 2, 'red'); g.mark('point:yonder_head', 153, Y + 7, cz)
    # in her left ear lives nobody. It is furnished, though
    s = 1; g.box(158, Y + 6, cz + 3, 159, Y + 6, cz + 3, 'air'); g.ladder(158, Y - 4, cz + 3, 11, 'west') if False else None
    g.box(154, 60, cz - 3, 162, 64, cz + 3, 'air'); g.box(154, 59, cz - 3, 162, 59, cz + 3, 'spruce_planks'); g.box(152, 60, cz + 2, 152, Y + 6, cz + 2, 'air'); g.box(153, 60, cz + 2, 153, 62, cz + 2, 'air'); g.box(151, 60, cz + 2, 151, Y + 5, cz + 2, POST); g.box(152, 60, cz + 2, 152, Y + 6, cz + 2, 'ladder[facing=east]'); g.set(152, Y + 7, cz + 2, 'spruce_trapdoor[half=bottom,open=false,facing=east]'); g.rug(156, 60, cz - 1, 160, cz + 1, 'orange'); g.bed(161, 60, cz - 2, 'west', 'red', side=False); g.set(155, 60, cz - 3, 'bookshelf'); g.set(156, 60, cz - 3, 'potted_fern'); g.set(158, 64, cz, 'amber_lamp'); table(g, 158, 60, cz + 3, 2, 1, 'spruce', chairs=False); g.mark('point:yonder_ear', 157, 60, cz); g.mark('item:follow_me', 161, 60, cz + 2)
    # under her belly: a net full of cargo, a cabin nobody mentions
    g.box(96, 18, cz - 5, 108, 26, cz + 5, 'air'); g.hollow(96, 17, cz - 5, 108, 25, cz + 5, 'board_ochre', floor='spruce_planks'); [g.box(x, 26, z, x, 32, z, 'chain') for x in (97, 107) for z in (cz - 4, cz + 4)]; g.box(96, 18, cz, 96, 20, cz, 'air'); [g.window(x, 20, z, 3, 2, f, 'glass_pane', None, style='flat', sill=False) for x in (100, 105) for z, f in ((cz - 5, 'north'), (cz + 5, 'south'))]; g.bed(106, 18, cz - 3, 'west', 'green', side=False); g.crates(105, 18, cz + 3, 5); g.set(101, 24, cz, 'amber_lamp'); g.mark('chest:barrow', 100, 18, cz - 3); g.bridge((93, 17, cz + 12), (95, 17, cz), 'spruce_planks', 1, None) if False else None
    g.box(93, 17, cz - 1, 95, 17, cz + 1, 'spruce_planks'); g.box(94, 3, cz, 94, 17, cz, 'net_ladder[facing=west]'); g.box(95, 3, cz, 95, 16, cz, 'rope_beam[axis=y]'); g.set(94, 17, cz, 'net_ladder[facing=west]'); g.set(94, 18, cz, 'air'); guard(g, 92, 18, cz - 2, 95, 18, cz + 2)
    for x in range(56, 74, 3): g.box(x, 27 - (x % 2), cz - 6, x, 27, cz + 6, 'net_ladder[facing=south]') if False else None
    # ground: prints, a camp in her shadow, and the sign under the foot that has not come down yet
    X, Z = field(g); n = g.noise(X * 1., Z * 1., 12, 6); r = np.hypot((X - 82) / 74, (Z - cz) / 34) + .16 * n; q = r < .96; span(g, X[q], Z[q], 2, 2, mix(('road_earth', 4), ('coarse_dirt', 3), ('packed_mud', 1), ('dusk_grass', 2)))
    [g.box(x, 3, cz - 35, x, 6, cz - 35, 'spruce_fence') for x in (86, 90)]; g.box(85, 6, cz - 35, 91, 8, cz - 35, 'board_red'); g.mark('sign:STAIRS ON THE OTHER SIDE. They always are.', 88, 7, cz - 36)
    [g.lamp_post(88 + a, 3, cz + b, 2, 'spruce_fence', 'amber_lamp', None, 'road_slate') for a, b in ((6, -5), (-53, 2), (-8, -1), (-32, -4), (-18, 8), (-19, -8), (44, -2), (27, 1), (-39, 8), (-32, -14), (7, -16), (62, -1), (4, 6), (17, -10), (18, 13), (-28, 14)) if g.free(88 + a, 3, cz + b)]
    fx, fz_ = 132, cz + 15; g.set(fx - 7, 3, fz_ + 1, 'campfire[lit=true]'); g.box(fx - 12, 3, fz_ - 2, fx - 11, 3, fz_ + 2, 'stripped_oak_log[axis=z]'); g.box(fx - 1, 3, fz_ + 8, fx - 1, 6, fz_ + 8, 'spruce_fence'); g.box(fx - 3, 6, fz_ + 8, fx + 1, 7, fz_ + 8, 'board_red'); g.mark('sign:DO NOT CAMP HERE. She has been about to put it down since spring.', fx - 1, 5, fz_ + 9); g.mark('point:lifted_foot', fx - 8, 3, fz_); [g.set(fx - 8 + a, 3, fz_ + b, 'road_thistle' if (a + b) % 2 else 'poppy') for a in range(-4, 5) for b in range(-5, 6) if (a * 7 + b * 5) % 6 == 0 and g.free(fx - 8 + a, 3, fz_ + b)]; g.mark('chest:roadside', fx - 10, 3, fz_ - 5)
    for a, b, c in ((14, cz - 26, 'red_felt'), (56, cz - 32, 'sail_cloth'), (102, cz - 31, 'kite_blue'), (146, cz + 26, 'red_felt')):
        for i in range(5): [g.box(a - 3, 3 + i, b + s * (4 - i), a + 3, 3 + i, b + s * (4 - i), c) for s in (-1, 1)]
        g.set(a, 6, b, 'amber_lamp'); g.rug(a - 2, 3, b - 2, a + 2, b + 2, 'brown')
    g.lamps(LAMPS['yonder'], 'spruce_fence', 'amber_lamp')


@build('yonder_rest', size=YS, base=YB)
def yonder_rest(g):
    """Where she stood, or will stand: six prints as big as ponds."""
    g.box(0, 3, 0, 177, 121, 77, 'air'); X, Z = field(g); cz = 38; n = g.noise(X * 1., Z * 1., 12, 6); r = np.hypot((X - 82) / 74, (Z - cz) / 34) + .16 * n; q = r < .96; span(g, X[q], Z[q], 2, 2, mix(('road_earth', 4), ('coarse_dirt', 3), ('packed_mud', 1), ('dusk_grass', 2)))
    for i, (x, s) in enumerate([(38, -15), (36, 15), (78, -15), (82, 15), (118, -15), (124, 15)]):
        z = cz + s; g.disc(x + 1, 2, z, 8, 'air'); g.disc(x + 1, 1, z, 8, 'air'); g.disc(x + 1, 0, z, 8, 'packed_mud'); [g.sphere(x + 9, 1, z + k, 2.6, 'air') for k in (-5, 0, 5)]; g.disc(x + 9, 0, z, 6, 'packed_mud'); i % 2 and g.disc(x + 1, 1, z, 6, 'water')
        for a in range(16): b = a * math.pi / 8; g.soft(x + 1 + 10 * math.cos(b), 3, z + 10 * math.sin(b), 'coarse_dirt' if a % 3 else 'air')
    g.lamp_post(20, 3, cz - 22, 5, 'spruce_fence', 'amber_lamp', None, 'road_slate'); g.set(22, 3, cz - 22, 'milestone_post')
    rng = np.random.default_rng(6)
    for x, z in rng.integers(4, 74, (90, 2)): x = int(x * 2.3); g.get(x, 2, z) in ('dusk_grass', None) and g.soft(x, 3, z, 'short_grass')


site('yonder', 'Yonder', 0, at=(0, 152), pad=4, icon='tower', hint='That hill has a town on it. That hill is breathing.', safe=True, known=True)
site('yonder_rest', 'The Long Rest', 850, 284, pad=14, icon='camp', hint='Six ponds in two rows.', id='yonder_lake')
site('yonder_rest', 'The Dry Rest', 830, 136, pad=14, icon='camp', hint='Six ponds in two rows. No water.', id='yonder_shelf')


# --- the Hundred-Leg Stakes -----------------------------------------------------------------------------------------------
TURNS = 24


def bend(n, k=1.0): a = n * 2 * math.pi / TURNS; return 60 + 46 * k * math.copysign(abs(math.cos(a)) ** .72, math.cos(a)), 44 + 31 * k * math.copysign(abs(math.sin(a)) ** .72, math.sin(a))


@build('racecourse', size=(121, 44, 89), base=(60, 3, 44))
def racecourse(g):
    y = 3; X, Z = field(g); g.where(0, y + 1, 0, 120, 43, 88, lambda X, Y, Z: abs((X - 60) / 60.) ** 3 + abs((Z - 44) / 44.) ** 3 < 1, 'air'); pts = [bend(n) for n in range(TURNS + 1)]
    g.path([(a, y, b) for a, b in pts], mix(('road_earth', 5), ('coarse_dirt', 2), ('packed_mud', 1)), 12)
    for n in range(TURNS * 4):
        a, b = bend(n / 4, 1.0); u, v = bend(n / 4 + .1, 1.0); d = math.hypot(u - a, v - b); nx, nz = -(v - b) / d, (u - a) / d
        for s in (-7, 7): g.soft(a + nx * s, y + 1, b + nz * s, 'spruce_fence'); n % 8 == 0 and (g.box(a + nx * s, y + 2, b + nz * s, a + nx * s, y + 4, b + nz * s, 'spruce_fence'), g.set(a + nx * s, y + 5, b + nz * s, 'amber_lamp'))
    for n in range(TURNS): g.mark(f'point:race_{n}', round(bend(n)[0]), y + 1, round(bend(n)[1]))
    # finish: an arch of two kneeling beasts' worth of flags, in the south straight
    fx = 60
    for z in (67, 83): g.box(fx - 1, y + 1, z, fx + 1, y + 14, z + 1, 'rope_beam[axis=y]'); g.set(fx, y + 15, z, 'amber_lamp')
    g.box(fx - 1, y + 12, 67, fx + 1, y + 14, 84, 'board_red'); g.box(fx, y + 10, 69, fx, y + 11, 82, 'kite_red'); [g.set(fx, y, z, 'black_wool' if z % 2 else 'white_wool') for z in range(69, 83)]; [g.set(fx + 1, y, z, 'white_wool' if z % 2 else 'black_wool') for z in range(69, 83)]
    # the stand in the middle: benches that climb, a roof on poles, the judge's tower
    for k in range(8): g.box(34, y + 1, 58 - k * 2, 84, y + 1 + k, 58 - k * 2 - 1, 'spruce_planks'); g.box(34, y + 2 + k, 57 - k * 2, 84, y + 2 + k, 57 - k * 2, 'spruce_stairs[facing=north]'); [g.set(x, y + 2 + k, 57 - k * 2, 'air') for x in (46, 47, 71, 72)]; [g.set(x, y + 1 + k, 58 - k * 2, 'spruce_stairs[facing=north]') for x in (46, 47, 71, 72)]
    g.walls(34, y + 1, 40, 84, y + 9, 43, 'board_ochre'); [g.box(x, y + 2, z, x, y + 17, z, POST) for x in range(34, 85, 10) for z in (41, 58)]; g.roof(33, y + 18, 39, 85, 60, lambda X, Z: 1 + (60 - Z) * .22, 'red_felt'); [tie(g, x, y + 18, z, POST) for x in range(34, 85, 10) for z in (41, 58)]; guard(g, 33, y + 2, 39, 85, y + 12, 60); [g.lamp_post(x, h_, z, 1, 'spruce_fence', 'amber_lamp', None, 'spruce_fence') for x, h_, z in ((47, 9, 51), (59, 9, 52), (68, 9, 52), (75, 11, 48))]; [g.box(x, y + 16, 59, x + 4, y + 17, 59, 'kite_red' if x % 20 == 4 else 'kite_blue') for x in range(34, 82, 10)]
    g.box(52, y + 1, 26, 66, y + 1, 38, 'spruce_planks'); storey(g, 54, y + 1, 28, 64, 36, 'board_blue', h=7); storey(g, 55, y + 8, 29, 63, 35, 'board_bone', h=6, seed=1); storey(g, 56, y + 14, 30, 62, 34, 'board_red', h=6, seed=2); g.hip(56, y + 21, 30, 62, 34, 'slate_shingle', 1.3); g.box(56, y + 20, 30, 62, y + 20, 34, 'spruce_planks'); g.box(59, y + 2, 36, 60, y + 4, 38, 'air'); g.box(55, y + 2, 34, 55, y + 19, 34, 'air'); g.box(54, y + 2, 34, 54, y + 15, 34, 'board_blue'); g.ladder(57, y + 2, 31, 19, 'east'); g.box(56, y + 2, 31, 56, y + 19, 31, POST); [g.box(57, y + h_, 31, 57, y + h_, 31, 'ladder[facing=east]') for h_ in (8, 14)]; g.mark('chest:roadside', 62, y + 2, 34); [g.light(60, y + h_, 32, 13) for h_ in (3, 10, 16)]; table(g, 60, y + 9, 32, 2, 1, 'spruce')
    # betting booth, bell, stalls
    g.market_stall(44, y + 1, 63, 'south', ('red', 'white')); g.mark('npc:bettany', 44, y + 1, 63); g.set(50, y + 1, 63, 'derby_bell'); g.mark('point:race_start', 52, y + 1, 63); g.box(37, y + 1, 62, 37, y + 7, 62, 'spruce_fence'); g.box(34, y + 5, 62, 40, y + 9, 62, 'board_bone'); stair_sign(g, 37, y + 6, 63, 'south')
    for i, c in enumerate(('board_red', 'board_ochre', 'board_blue', 'board_bone', 'board_green')): x = 26 + i * 9; hut(g, x, y, 12 + 12, x + 7, 34, c, 'slate_shingle' if i % 2 else 'red_felt', 'north', 5, 'z') if x < 50 else None
    for x in (72, 81): hut(g, x, y, 24, x + 7, 34, 'board_green', 'red_felt', 'north', 5, 'z')
    for x in (28, 37, 74, 83): g.box(x, y + 1, 30, x + 4, y + 2, 32, 'hay_block')
    # hazards on the track: straw walls and mud
    for n, lane, m in ((4, -3, 'mud'), (9, 3, 'mud'), (15, -2, 'mud'), (20, 3, 'mud'), (2, 3, 'runner_stone'), (12, -3, 'runner_stone'), (17, 3, 'runner_stone'), (22, -2, 'runner_stone')):
        a, b = bend(n); u, v = bend(n + .1); d = math.hypot(u - a, v - b); g.disc(round(a + (v - b) / d * lane), y, round(b - (u - a) / d * lane), 2, m)
    for a, b, col in ((6, 10, 'kite_red'), (112, 8, 'kite_blue'), (6, 76, 'kite_blue'), (113, 78, 'kite_red'), (60, 8, 'kite_red')):
        g.box(a, y + 1, b, a, y + 17, b, POST); [g.box(a + i, y + 12 - i // 3, b + round(math.sin(i * .9)), a + i, y + 16, b + round(math.sin(i * .9)), col) for i in range(1, 7)]
    rng = np.random.default_rng(3)
    for a, b in ((15, 10), (105, 11), (106, 77), (14, 78), (32, 44), (88, 47)): g.tree(a, y + 1, b, 'oak', 6)
    lights(g, (34, y + 17, 62), (6, y + 16, 76), 3); lights(g, (84, y + 17, 60), (113, y + 16, 78), 3)


site('racecourse', 'The Hundred-Leg Stakes', 285, 140, pad=12, icon='flag', hint='Five beasts, thirty legs, one bell. Somebody could not count.', safe=True)


# --- anywhere -----------------------------------------------------------------------------------------------------------
@build('old_camp', size=(17, 8, 17), base=(8, 1, 8))
def old_camp(g):
    g.where(0, 1, 0, 16, 1, 16, lambda X, Y, Z: np.hypot(X - 8, Z - 8) < 6.5, GROUND); g.ring(8, 2, 8, 2, 'road_slate_slab[type=bottom]'); g.set(8, 2, 8, 'campfire[lit=false]'); g.box(4, 2, 7, 4, 2, 10, 'stripped_spruce_log[axis=z]'); g.box(7, 2, 12, 10, 2, 12, 'stripped_spruce_log[axis=x]'); g.box(12, 2, 5, 12, 4, 5, 'spruce_fence'); g.set(12, 5, 5, 'amber_lamp_out'); g.set(5, 2, 4, 'packing_crate'); g.mark('chest:roadside', 11, 2, 11); g.mark('mob:hearthbird:2', 8, 2, 5)


@build('waiting_house', size=(23, 20, 21), base=(11, 1, 10))
def waiting_house(g):
    """One house, no beast, a lamp in the window."""
    g.box(3, 1, 2, 19, 1, 16, 'road_earth'); g.box(4, 2, 3, 18, 17, 15, 'air'); hut(g, 5, 2, 4, 17, 13, 'board_ochre', 'tread_felt', 'south', 4, 'x'); g.box(5, 2, 14, 17, 2, 16, 'spruce_planks'); g.set(11, 2, 17, 'spruce_stairs[facing=north]'); g.bed(6, 3, 5, 'south', 'yellow', side=False); table(g, 13, 3, 8, 2, 1, 'spruce'); hearth(g, 15, 3, 6, 'south', 9); stair_sign(g, 7, 4, 14, 'south'); [g.set(x, 3, 15, 'spruce_stairs[facing=north]') for x in (7, 8, 14)]; g.mark('chest:laydown', 16, 3, 11)


@build('stopped_beast', size=(41, 28, 23), base=(20, 1, 11))
def stopped_beast(g):
    """It lay down on the road and the grass came up through it. The house is still on its back."""
    y = 1; bone = mix(('amble_toe', 5), ('bone_block', 3)); g.line((4, y + 7, 11), (30, y + 7, 11), bone, 1)
    for x in range(6, 30, 4):
        for s in (-1, 1): p = [(x, y + 7, 11), (x, y + 6, 11 + s * 5), (x, y + 3, 11 + s * 7), (x, y, 11 + s * 6)]; [g.line(a, b, bone) for a, b in zip(p, p[1:])]
    g.line((30, y + 7, 11), (35, y + 3, 11), bone, 1); g.sphere(37, y + 2, 11, 2.8, bone); [g.set(38, y + 3, 11 + s * 3, 'air') for s in (-1, 1)]; [g.line((x, y, 11 + s * 8), (x + 3, y, 11 + s * 9), bone) for x in (8, 18, 27) for s in (-1, 1)]
    hut(g, 11, y + 8, 6, 23, 16, 'board_blue', 'tread_felt', 'south', 4, 'x'); g.bed(12, y + 9, 8, 'south', 'blue', side=False); g.mark('chest:luggage', 21, y + 9, 8); g.box(17, y + 8, 17, 18, y + 8, 18, 'spruce_planks'); g.box(18, y + 1, 18, 18, y + 7, 18, POST); g.ladder(18, y + 1, 19, 8, 'south'); g.box(18, y + 8, 18, 18, y + 8, 18, 'spruce_planks'); g.erode(.12, 4, above=y + 13)
    for x in range(5, 36, 3): g.soft(x, y + 1, 11 + (x * 5) % 9 - 4, 'short_grass')


@build('cairn_shelter', size=(13, 10, 13), base=(6, 1, 6))
def cairn_shelter(g):
    g.disc(6, 1, 6, 5, 'road_earth'); g.dome(6, 1, 6, 5, WALL, 1.3, 5); g.box(6, 2, 10, 6, 3, 12, 'air'); g.box(5, 4, 11, 7, 4, 11, 'road_slate_slab[type=bottom]'); g.disc(6, 1, 6, 3, 'spruce_planks'); g.bed(4, 2, 5, 'south', 'gray', side=False); g.set(8, 2, 6, 'packing_crate'); g.set(8, 3, 6, 'candle[candles=3,lit=true]'); g.set(6, 6, 6, 'amber_lamp'); g.box(6, 7, 6, 6, 8, 6, 'road_slate'); g.mark('chest:roadside', 6, 2, 3); g.light(6, 4, 6, 12)


@build('broken_cart', size=(15, 9, 13), base=(7, 1, 6))
def broken_cart(g):
    g.box(3, 1, 3, 12, 1, 9, 'road_earth'); g.box(4, 3, 4, 10, 3, 8, 'spruce_planks'); g.walls(4, 4, 4, 10, 4, 8, 'spruce_fence'); g.ring(4, 3, 9, 2, 'rope_beam', axis='z'); g.ring(10, 3, 9, 2, 'rope_beam', axis='z'); g.ring(4, 3, 3, 2, 'rope_beam', axis='z'); g.line((11, 3, 6), (14, 2, 6), 'spruce_fence'); crates(g, 6, 4, 6, 5); g.set(12, 2, 3, 'packing_crate'); g.set(1, 2, 10, 'packing_crate'); g.mark('chest:luggage', 9, 4, 6); g.mark('mob:trunk_crab:1', 2, 2, 5)


repeat('old_camp', 11, chance=.55); repeat('waiting_house', 21, chance=.45); repeat('stopped_beast', 23, chance=.5); repeat('cairn_shelter', 15, chance=.55); repeat('broken_cart', 16, chance=.5)


# --- out on the steppe: small places, a joke or two, three ways down --------------------------------------------------------
def mound(g, x, y, z, rx, rz, h, top, under, p=2.0):
    """A soft hill on the ground; y is the ground."""
    n = lambda X, Z: g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 6, 7) * 1.4; H = lambda X, Z: h * np.clip(1 - (abs((X - x) / rx) ** p + abs((Z - z) / rz) ** p), 0, 1) ** .75 + n(X, Z) * (((X - x) / rx) ** 2 + ((Z - z) / rz) ** 2 < .8)
    g.where(x - rx, y, z - rz, x + rx, y + h + 2, z + rz, lambda X, Y, Z: (((X - x) / rx) ** 2 + ((Z - z) / rz) ** 2 < 1) & (Y - y <= H(X, Z)), under); g.where(x - rx, y, z - rz, x + rx, y + h + 2, z + rz, lambda X, Y, Z: (((X - x) / rx) ** 2 + ((Z - z) / rz) ** 2 < 1) & (Y - y <= H(X, Z)) & (Y - y > H(X, Z) - 1), top)


def cart(g, x, y, z, turn=0, wheels=(1, 1, 1, 1), load=4):
    """A cart as the road left it: some wheels, some load."""
    g.box(x - 4, y + 2, z - 2, x + 4, y + 2, z + 2, 'spruce_planks'); g.walls(x - 4, y + 3, z - 2, x + 4, y + 3, z + 2, 'spruce_fence'); g.box(x - 4, y + 3, z - 2, x - 4, y + 4, z + 2, 'spruce_planks')
    for on, (a, b) in zip(wheels, ((-3, 3), (3, 3), (-3, -3), (3, -3))): on and g.ring(x + a, y + 2, z + b, 2, 'rope_beam', axis='z')
    crates(g, x, y + 3, z, load)


@build('wreck_field', size=(65, 26, 65), base=(32, 2, 32))
def wreck_field(g):
    """A whole line stopped here once. Nobody wrote down why."""
    y = 2; X, Z = field(g); n = g.noise(X * 1., Z * 1., 10, 4); q = np.hypot(X - 32, Z - 32) + n * 6 < 27; span(g, X[q], Z[q], y, y, mix(('road_earth', 4), ('coarse_dirt', 3), ('gravel', 1)))
    cart(g, 14, y + 1, 18, wheels=(1, 0, 1, 1)); cart(g, 47, y + 1, 14, wheels=(1, 1, 0, 0), load=7); cart(g, 20, y + 1, 48, wheels=(0, 0, 1, 1)); g.mark('chest:luggage', 47, y + 1, 19); g.mark('chest:luggage', 20, y + 1, 43)
    g.ring(38, y + 9, 40, 11, 'rope_beam', 2, axis='z'); g.ring(38, y + 9, 40, 4, 'spruce_planks', 1.4, axis='z'); [g.line((38, y + 9, 40), (38 + 11 * math.cos(a), y + 9 + 11 * math.sin(a), 40), 'spruce_planks', .6) for a in np.linspace(.2, 2 * math.pi + .2, 9)[:-1]]
    for i in range(9): g.line((24 + i, y + 1, 22 + i // 3), (24 + i, y + 7 - abs(i - 4) // 2, 30 + i // 3), 'board_blue')            # a house on its side, floor to the sky
    g.box(24, y + 1, 26, 33, y + 1, 31, 'board_blue'); g.box(26, y + 2, 27, 31, y + 4, 30, 'air'); g.set(28, y + 2, 28, 'amber_lamp_out'); g.set(30, y + 2, 29, 'red_bed[part=foot,facing=east]') if False else g.set(30, y + 2, 29, 'packing_crate')
    g.box(52, y + 1, 40, 52, y + 15, 40, POST); [g.box(52 - i, y + 11 + i // 4, 40 + round(math.sin(i)), 52 - i, y + 14, 40 + round(math.sin(i)), 'kite_red') for i in range(1, 8)]; g.sphere(12, y + 2, 34, 3, 'hay_block', squash=.6)
    g.line((8, y + 1, 44), (13, y + 7, 41), 'old_rib', 1.2); g.line((13, y + 7, 41), (19, y + 1, 39), 'old_rib', 1.2)
    for a in range(18): b = a * 2.4; r = 9 + (a * 7) % 17; g.soft(32 + r * math.cos(b), y + 1, 32 + r * math.sin(b), ('packing_crate', 'spruce_slab[type=bottom]', 'road_thistle', 'cobblestone_wall', 'hay_block', 'short_grass')[a % 6])
    g.mark('mob:strap_cutter:2', 32, y + 1, 20); g.mark('mob:cart_ghost:1', 32, y + 1, 34) if False else g.mark('mob:empty_boots:1', 32, y + 1, 36)


@build('kite_camp', size=(49, 42, 49), base=(24, 2, 24))
def kite_camp(g):
    """People who live by what the wind brings, and tie it down."""
    y, c = 2, 24; g.where(0, y, 0, 48, y, 48, lambda X, Y, Z: np.hypot(X - c, Z - c) + 3 * g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 7) < 18, GROUND); g.box(c, y + 1, c - 6, c, y + 27, c - 6, POST); g.set(c, y + 28, c - 6, 'amber_lamp'); g.box(c - 3, y + 20, c - 6, c + 3, y + 20, c - 6, 'rope_beam[axis=x]')
    for n, (a, b, h, col) in enumerate(((-17, -14, 35, 'kite_red'), (16, -16, 38, 'kite_blue'), (-12, 14, 31, 'sail_cloth'), (18, 9, 33, 'kite_red'))):   # kites on long lines
        x, z, t = c + a, c + b, y + h - 2; lights(g, (c, y + 24, c - 6), (x, t - 3, z), 0, 0)
        for i in range(-4, 5): w = 4 - abs(i); g.box(x - w, t + i // 2, z + i, x + w, t + i // 2, z + i, col if abs(i) % 3 else 'white_wool')
        [g.set(x + (k % 2), t - 3 - k, z + 5, ('red_wool', 'yellow_wool')[k % 2]) for k in range(4)]
    for a, b, col in ((-12, 2, 'red_felt'), (10, 4, 'sail_cloth'), (-2, 13, 'tread_felt')):
        x, z = c + a, c + b; g.cyl(x, y + 1, z, 4.4, 3, col, 1); g.cone(x, y + 4, z, 5, 4, col); g.cyl(x, y + 1, z, 3.4, 3, 'air'); g.box(x - 1, y + 1, z - 5, x, y + 2, z - 3, 'air'); g.rug(x - 2, y + 1, z - 1, x + 2, z + 1, 'orange'); g.set(x, y + 4, z, 'amber_lamp'); g.set(x + 2, y + 1, z + 2, 'packing_crate')
    g.set(c, y + 1, c, 'campfire[lit=true]'); [g.box(c + a, y + 1, c + b, c + a, y + 1, c + b, 'stripped_oak_log[axis=x]') for a, b in ((-3, 0), (3, 0), (-2, 3), (2, 3))]; g.box(c + 8, y + 1, c - 8, c + 13, y + 1, c - 8, 'spruce_planks'); [g.box(x, y + 2, c - 8, x, y + 4, c - 8, 'spruce_fence') for x in (c + 8, c + 13)]; g.box(c + 9, y + 3, c - 8, c + 12, y + 4, c - 8, 'kite_blue')
    g.mark('chest:roadside', c - 12, y + 1, c + 4); g.mark('mob:bellwether:1', c - 5, y + 1, c - 10); g.mark('mob:hearthbird:3', c + 5, y + 1, c + 10)


@build('buried_house', size=(41, 38, 41), base=(20, 24, 20))
def buried_house(g):
    """Only the roof is out. The rest of the house is still furnished, and somebody dusts."""
    y, c = 24, 20; mound(g, c, y, c, 19, 19, 6, 'shelf_dust', 'shelf_dust'); W = 'board_ochre'
    for n, fl in enumerate((y - 4, y - 11, y - 18)): g.hollow(12, fl, 13, 28, fl + 7, 27, W if n < 2 else 'road_slate', floor='spruce_planks')
    g.gable(11, y + 3, 12, 29, 28, 'red_felt', 'x', 1, 1, wall=W); g.box(13, y - 3, 14, 27, y + 3, 26, 'air'); g.box(13, y + 3, 14, 27, y + 3, 26, 'spruce_planks'); g.box(18, y + 4, 17, 22, y + 8, 23, 'air'); g.chimney(26, y + 8, 16, 6, 'cobblestone', True)
    g.box(19, y + 5, 11, 21, y + 7, 18, 'air'); g.box(19, y + 4, 9, 21, y + 4, 14, 'spruce_planks'); [g.box(x, y + 5, 11, x, y + 7, 11, 'spruce_planks') for x in (18, 22)]; g.box(18, y + 8, 11, 22, y + 8, 11, 'spruce_planks'); g.set(20, y + 8, 11, 'amber_lamp')
    # a hatch, then stairs down along the walls; every floor holds one more than you hoped
    g.box(14, y + 4, 18, 26, y + 6, 23, 'air'); g.box(24, y + 3, 21, 25, y + 3, 22, 'air'); g.box(25, y - 3, 23, 25, y + 4, 23, W); g.ladder(25, y - 3, 22, 8, 'north')
    flight(g, 14, y - 10, 15, 7, 'east', 2); flight(g, 26, y - 17, 24, 7, 'west', 2)
    table(g, 18, y - 3, 20, 5, 2, 'spruce'); g.bed(26, y - 3, 15, 'south', 'red', side=False); books(g, 16, y - 3, 14, 7, 3, 'south') if False else books(g, 22, y - 3, 26, 1, 3, 'north'); hearth(g, 14, y - 10, 20, 'east', 5); [g.chair(x, y - 10, 20, 'west', 'spruce') for x in (19, 22, 25)]; g.rug(17, y - 10, 18, 25, 22, 'orange', 'red'); books(g, 20, y - 10, 14, 7, 4, 'south')
    for x, z in ((15, 16), (25, 17), (16, 25)): g.where(x - 3, y - 17, z - 3, x + 3, y - 13, z + 3, lambda X, Y, Z: (Y - y + 18) < 4 - np.hypot(X - x, Z - z), 'shelf_dust')
    [g.hanging_lamp(x, fl + 6, z, 1, 'amber_lamp') for fl, x, z in ((y - 4, 20, 18), (y - 11, 22, 22), (y - 18, 20, 20))]; [g.light(x, fl + 3, z, 11) for fl in (y - 4, y - 11, y - 18) for x, z in ((15, 23), (25, 17))]; g.box(13, y - 17, 19, 14, y - 17, 21, 'road_slab_stone'); g.mark('chest:barrow', 14, y - 16, 20); g.mark('chest:luggage', 26, y - 10, 15); g.mark('mob:grit:1', 20, y - 3, 23); g.mark('mob:gleaner:2', 22, y - 10, 23); g.mark('mob:grit:2', 20, y - 17, 21)
    g.rails('3,3,0,5,3,2', 'spruce_fence')


@build('toe_hole', size=(47, 34, 47), base=(23, 24, 23))
def toe_hole(g):
    """The print of one toe. It went rather deep."""
    y, c = 24, 23; g.where(0, y, 0, 46, y + 4, 46, lambda X, Y, Z: (abs(np.hypot((X - 23) / 1.15, Z - 16) - 13) < 3.4 - (Y - y) * .8), 'dusk_grass'); g.where(8, y - 19, 4, 38, y + 6, 28, lambda X, Y, Z: ((X - 23) / 13.) ** 2 + ((Z - 16) / 11.) ** 2 < np.clip((Y - y + 21) / 14., .25, 1) ** 1.2, 'air')
    g.where(6, y - 20, 2, 40, y - 1, 30, lambda X, Y, Z: (((X - 23) / 14.6) ** 2 + ((Z - 16) / 12.6) ** 2 < np.clip((Y - y + 21) / 14., .28, 1) ** 1.2) & (((X - 23) / 13.) ** 2 + ((Z - 16) / 11.) ** 2 >= np.clip((Y - y + 21) / 14., .25, 1) ** 1.2), WALL); g.disc(23, y - 20, 16, 8, 'moss_block')
    g.path([(35, y, 16), (33, y - 3, 24), (22, y - 7, 25), (12, y - 11, 19), (14, y - 15, 10), (24, y - 19, 10)], 'road_slab_stone', 3, clear=4)
    for x0, z0, x1, z1, m in ((18, 28, 30, 38, 0), (4, 30, 15, 42, 1), (32, 32, 43, 43, 2)): g.hollow(x0, y - 20, z0, x1, y - 13, z1, SLATE_WALL, floor='road_slab_stone')
    g.box(21, y - 19, 22, 25, y - 16, 28, 'air'); g.box(21, y - 20, 22, 25, y - 20, 28, 'road_slab_stone'); g.box(15, y - 19, 33, 18, y - 17, 35, 'air'); g.box(15, y - 20, 33, 18, y - 20, 35, 'road_slab_stone'); g.box(30, y - 19, 35, 32, y - 17, 37, 'air'); g.box(30, y - 20, 35, 32, y - 20, 37, 'road_slab_stone')
    for a, b in ((19, 29), (29, 29), (19, 37), (29, 37)): g.column(a, y - 19, b, 6, 'road_slate')
    g.disc(24, y - 20, 33, 2, 'water'); g.set(24, y - 14, 33, 'amber_lamp'); [g.bed(5 + i * 3, y - 19, 41, 'north', col, side=False) for i, col in enumerate(('red', 'blue', 'yellow'))]; g.set(9, y - 14, 36, 'amber_lamp'); table(g, 8, y - 19, 35, 3, 1, 'spruce'); g.set(38, y - 14, 38, 'amber_lamp'); [g.box(x, y - 19, 42, x, y - 17, 42, 'old_rib') for x in range(33, 43, 3)]; g.box(36, y - 19, 41, 39, y - 19, 41, 'road_slab_stone'); g.mark('chest:barrow', 38, y - 18, 41); g.mark('chest:roadside', 5, y - 19, 32)
    g.mark('mob:trunk_crab:2', 24, y - 19, 30); g.mark('mob:empty_boots:2', 10, y - 19, 38); g.mark('mob:treadworm:2', 37, y - 19, 36); g.tree(17, y - 19, 14, 'cherry', 7); g.lamp_post(36, y + 1, 26, 4, 'spruce_fence', 'amber_lamp', None, 'road_slate')


@build('beast_barrow', size=(71, 36, 43), base=(35, 12, 21))
def beast_barrow(g):
    """They buried this one. It took a town eleven days. It is still warm."""
    y, c = 12, 21; mound(g, 35, y, c, 34, 20, 15, 'dusk_grass', mix(('dirt', 4), ('road_slate', 1)), 2.6)
    for x in range(14, 60, 7): p = [(x, y - 1, c - 17), (x, y + 9, c - 14), (x, y + 17, c - 5), (x, y + 17, c + 5), (x, y + 9, c + 14), (x, y - 1, c + 17)]; [g.line(a, b, RIB, 1.1) for a, b in zip(p, p[1:])]
    g.hollow(6, y - 7, c - 6, 60, y + 4, c + 6, SLATE_WALL, floor='road_slab_stone'); g.where(7, y + 1, c - 5, 59, y + 3, c + 5, lambda X, Y, Z: abs(Z - c) > 6.4 - (Y - y), SLATE_WALL)
    g.box(0, y + 1, c - 2, 8, y + 4, c + 2, 'air'); g.box(1, y, c - 2, 8, y, c + 2, 'road_slab_stone')
    for k in range(7): g.box(7 + k, y - k, c - 2, 7 + k, y - k + 4, c + 2, 'air'); g.box(7 + k, y - k, c - 2, 7 + k, y - k, c + 2, 'road_slab_stone_stairs[facing=west]')
    for s in (-1, 1): g.line((4, y, c + s * 5), (1, y + 10, c + s * 4), 'old_rib', 1.4); g.line((1, y + 10, c + s * 4), (3, y + 15, c), 'old_rib', 1); g.set(2, y + 5, c + s * 3, 'amber_lamp')
    for x in range(20, 58, 7): [g.line((x, y - 6, c + s * 5), (x, y + 3, c + s * 3), 'old_rib', .7) for s in (-1, 1)]; g.set(x + 3, y + 3, c, 'amber_lamp' if x % 2 else 'amber_lamp_out')
    for x, s in ((26, -1), (40, 1)):                     # side rooms: what it carried, who carried on
        z0, z1 = (c - 15, c - 6) if s < 0 else (c + 6, c + 15); g.hollow(x, y - 7, z0, x + 10, y - 1, z1, SLATE_WALL, floor='spruce_planks'); z = c + s * 6; g.box(x + 4, y - 6, z, x + 6, y - 4, z, 'air'); g.set(x + 5, y - 2, (z0 + z1) // 2, 'amber_lamp'); crates(g, x + 3, y - 6, (z0 + z1) // 2 + s * 2, 7)
    g.mark('chest:luggage', 33, y - 6, c - 13); g.mark('mob:trunk_crab:2', 31, y - 6, c - 9); table(g, 43, y - 6, c + 11, 4, 1, 'spruce'); g.mark('mob:empty_boots:2', 45, y - 6, c + 9)
    g.sphere(56, y - 2, c, 4.4, HIDE_); g.box(50, y - 6, c - 1, 50, y - 6, c + 1, 'road_slab_stone'); g.sphere(51, y, c - 2, 1.2, 'amble_eye') if False else None; g.box(51, y - 6, c - 2, 51, y - 6, c + 2, 'candle[candles=3,lit=true]'); g.mark('chest:barrow', 50, y - 5, c); g.mark('mob:treadworm:2', 40, y - 6, c); g.mark('mob:treadworm:2', 24, y - 6, c)
    X, Z = field(g); g.tree(48, y + 15, c + 2, 'oak', 6)


@build('goat_hill', size=(25, 20, 25), base=(12, 2, 12))
def goat_hill(g):
    """A goat with opinions, and the best view for miles. She is not looking at it."""
    mound(g, 12, 2, 12, 11, 11, 7, 'dusk_grass', 'dirt'); g.box(10, 9, 9, 14, 9, 13, 'dusk_grass'); g.box(10, 10, 9, 14, 13, 13, 'air'); g.set(12, 10, 10, 'goat_grave'); [g.soft(x, 10, z, 'poppy' if (x + z) % 2 else 'oxeye_daisy') for x in range(10, 15) for z in (9, 11)]; g.box(11, 10, 13, 13, 10, 13, 'spruce_stairs[facing=north]'); g.tree(7, 8, 13, 'cherry', 6); g.mark('mob:bellwether:1', 16, 9, 12); g.lamp_post(16, 9, 9, 3, 'spruce_fence', 'amber_lamp', None, 'road_slate'); tie(g, 16, 8, 9, 'road_slate', -1)
    for k in range(7): g.box(11, 3 + k, 22 - k, 13, 3 + k, 22 - k, 'road_slate_stairs[facing=north]'); g.box(11, 4 + k, 22 - k, 13, 7 + k, 22 - k, 'air')


@build('sign_queue', size=(33, 12, 13), base=(16, 1, 6))
def sign_queue(g):
    """Fourteen signposts stand in a queue. The desk is closed."""
    y = 1; g.path([(1, y, 6), (32, y, 6)], GROUND, 5); g.box(2, y + 1, 4, 2, y + 1, 8, 'spruce_planks'); g.box(1, y + 1, 3, 1, y + 5, 9, 'board_bone'); g.box(0, y + 6, 2, 3, y + 6, 10, 'slate_shingle'); g.set(2, y + 2, 6, 'bell[facing=east]'); g.mark('sign:BACK SOON. Please keep your place.', 2, y + 3, 4) if False else None; g.mark('chest:roadside', 2, y + 1, 9)
    for i in range(14): x = 5 + i * 2; h = 3 + (i * 5) % 3; g.box(x, y + 1, 6, x, y + h, 6, 'spruce_fence'); m = ('board_red', 'board_bone', 'board_blue', 'board_ochre')[i % 4]; g.box(x, y + h, 7, x + (i % 2), y + h, 7, m + '_slab[type=top]'); i % 3 == 0 and g.set(x, y + h + 1, 6, 'red_carpet' if i % 2 else 'white_carpet')
    [g.box(x, y + 1, z, x + 1, y + 1, z, 'chain[axis=x]') if x % 6 else g.box(x, y + 1, z, x, y + 1, z, 'spruce_fence') for x in range(4, 32, 2) for z in (3, 9)]


@build('lookout', size=(19, 46, 19), base=(9, 1, 9))
def lookout(g):
    """Somebody climbed up here to see how far behind they were. Then they built a chair."""
    y, c = 1, 9; g.disc(c, y, c, 6, GROUND); g.cyl(c, y, c, 3, 3, WALL)
    for a, b in ((-3, -3), (3, -3), (-3, 3), (3, 3)): g.line((c + a * 1.6, y, c + b * 1.6), (c + a * .8, y + 31, c + b * .8), 'spruce_log')
    for h in (8, 16, 24): g.railing([(c - 3, y + h, c - 3), (c + 3, y + h, c - 3), (c + 3, y + h, c + 3), (c - 3, y + h, c + 3), (c - 3, y + h, c - 3)], 'rope_beam[axis=x]')
    g.box(c - 4, y + 32, c - 4, c + 4, y + 32, c + 4, 'spruce_planks'); g.railing([(c - 4, y + 33, c - 4), (c + 4, y + 33, c - 4), (c + 4, y + 33, c + 4), (c - 4, y + 33, c + 4), (c - 4, y + 33, c - 4)], 'spruce_fence'); [g.box(c + a, y + 33, c + b, c + a, y + 36, c + b, 'spruce_fence') for a in (-4, 4) for b in (-4, 4)]; g.pyramid(c, y + 37, c, 6, 4, 'red_felt'); g.box(c, y + 41, c, c, y + 43, c, 'spruce_fence')
    g.box(c, y + 3, c, c, y + 32, c, POST); g.ladder(c, y + 1, c + 1, 32, 'south'); g.box(c, y + 1, c, c, y + 2, c, POST); g.box(c, y + 1, c + 1, c, y + 4, c + 3, 'air'); g.ladder(c, y + 1, c + 1, 32, 'south'); g.set(c - 2, y + 33, c - 2, 'spruce_stairs[facing=south]'); g.set(c, y + 36, c, 'amber_lamp'); g.set(c, y + 33, c, 'spruce_fence'); g.set(c, y + 34, c, 'spruce_fence'); g.set(c, y + 35, c, 'spruce_fence'); g.mark('chest:yonder', c + 3, y + 33, c - 3); g.mark('mob:kite_thief:1', c + 6, y + 2, c)
    [g.box(c + 4 + i, y + 38 - i // 3, c, c + 4 + i, y + 40, c, 'kite_red') for i in range(1, 5)]


@build('tusk_gate', size=(37, 32, 13), base=(18, 1, 6))
def tusk_gate(g):
    """Two tusks, one lamp. Whoever they belonged to is not asking for them back."""
    y = 1; g.path([(18, y, 0), (18, y, 12)], GROUND, 6)
    for s in (-1, 1): p = [(18 + s * 11, y - 1, 6), (18 + s * 15, y + 9, 6), (18 + s * 13, y + 18, 6), (18 + s * 5, y + 26, 6)]; [g.line(a, b, 'old_rib', r) for (a, b), r in zip(zip(p, p[1:]), (2.8, 2.3, 1.6))]; g.cyl(18 + s * 11, y, 6, 4, 2, WALL); g.ring(18 + s * 15, y + 9, 6, 3, 'harness', axis='y')
    g.box(18, y + 17, 6, 18, y + 25, 6, 'chain'); g.box(13, y + 25, 6, 23, y + 25, 6, 'rope_beam[axis=x]'); g.sphere(18, y + 15, 6, 1.6, 'amber_lamp'); [g.box(18 + a, y + 21, 6, 18 + a, y + 24, 6, 'red_felt') for a in (-4, -3, 3, 4)]


repeat('wreck_field', 27, ['dry_shelf', 'long_grass', 'heel_country'], .6); repeat('kite_camp', 25, ['dry_shelf', 'long_grass', 'ford_country'], .55); repeat('buried_house', 31, ['dry_shelf'], .75); repeat('toe_hole', 33, ['heel_country', 'long_grass'], .65); repeat('beast_barrow', 35, ['ford_country', 'long_grass', 'heel_country'], .6)
repeat('goat_hill', 37, ['ford_country', 'heel_country'], .5); repeat('sign_queue', 35, chance=.5); repeat('lookout', 29, chance=.5); repeat('tusk_gate', 26, chance=.5)

# --- small things -------------------------------------------------------------------------------------------------------
@prefab('blank_signpost', (7, 7, 3), base=(3, 0, 1))
def blank_signpost(g): g.box(3, 1, 1, 3, 5, 1, 'spruce_fence'); g.box(3, 4, 0, 6, 4, 0, 'board_bone_slab[type=top]'); g.box(0, 5, 2, 3, 5, 2, 'board_bone_slab[type=bottom]')
@prefab('chalk_room', (9, 3, 8))
def chalk_room(g): g.walls(0, 0, 0, 8, 0, 7, 'blank_ground'); g.box(3, 0, 7, 4, 0, 7, 'heath_turf'); g.box(1, 0, 3, 3, 0, 3, 'blank_ground'); g.set(6, 0, 2, 'blank_ground')
@prefab('white_puddle', (9, 2, 9))
def white_puddle(g): g.where(0, 0, 0, 8, 0, 8, lambda X, Y, Z: np.hypot(X - 4, Z - 4) + 1.8 * g.noise(X * np.ones_like(Z), Z * np.ones_like(X), 3) < 3.4, 'blank_ground')
@prefab('sunk_doorstep', (5, 4, 4))
def sunk_doorstep(g): g.box(1, 0, 1, 3, 0, 2, 'road_slab_stone'); g.box(1, 1, 1, 3, 1, 1, 'road_slab_stone_slab[type=bottom]'); g.set(0, 1, 0, 'road_slate_wall')
@prefab('name_cairn', (5, 6, 5))
def name_cairn(g): g.cyl(2, 0, 2, 2, 1, 'road_slate'); g.cyl(2, 1, 2, 1.4, 1, 'cobblestone'); g.set(2, 2, 2, 'road_slate'); g.set(2, 3, 2, 'road_slate_wall'); g.set(2, 4, 2, 'road_slate_slab[type=bottom]')
@prefab('bent_willow', (17, 16, 17))
def bent_willow(g): g.tree(8, 1, 8, 'willow', 8, leaves='azalea_leaves')
@prefab('split_rock', (9, 7, 7), base=(4, 1, 3))
def split_rock(g): g.sphere(2, 2, 3, 2.6, WALL); g.sphere(6, 3, 3, 2.8, WALL); g.box(4, 1, 0, 4, 6, 6, 'air'); g.set(4, 1, 3, 'moss_block')
@prefab('reed_bank', (9, 5, 9))
def reed_bank(g):
    for n in range(18): x, z = (n * 7) % 9, (n * 5 + n // 3) % 9; g.set(x, 1, z, 'lantern_reed[half=lower]' if n % 2 else 'fern'); n % 2 and g.set(x, 2, z, 'lantern_reed[half=upper]')
@prefab('wheel_wreck', (9, 7, 5))
def wheel_wreck(g): g.ring(4, 3, 2, 3, 'rope_beam', axis='z'); g.box(4, 1, 2, 4, 5, 2, 'spruce_fence'); g.box(2, 3, 2, 6, 3, 2, 'spruce_fence'); g.set(4, 3, 2, 'harness'); g.box(7, 1, 3, 8, 1, 4, 'spruce_slab[type=bottom]')
@prefab('lantern_pole', (4, 8, 3))
def lantern_pole(g): g.box(1, 1, 1, 1, 6, 1, 'spruce_fence'); g.set(2, 6, 1, 'spruce_fence'); g.set(2, 5, 1, 'amber_lamp')
@prefab('shelf_pine', (13, 16, 13))
def shelf_pine(g): g.line((6, 1, 6), (9, 9, 6), 'acacia_log'); g._cloud(9, 10, 6, 4, 'acacia_leaves', .32); g._cloud(5, 7, 7, 2.6, 'acacia_leaves', .3); g.line((7, 4, 6), (5, 7, 7), 'acacia_log')
@prefab('shelf_table', (13, 9, 11), base=(6, 1, 5))
def shelf_table(g): g.cone(6, 0, 5, 3, 5, 'shelf_rock', 2); g.where(0, 5, 0, 12, 6, 10, lambda X, Y, Z: ((X - 6) / 6) ** 2 + ((Z - 5) / 5) ** 2 < 1, mix(('shelf_rock', 4), ('orange_terracotta', 1))); g.soft(5, 7, 5, 'dead_bush')
@prefab('rib_arch', (13, 12, 15), base=(6, 1, 7))
def rib_arch(g): [g.line(a, b, 'bone_block', .5) for x in (1, 6, 11) for p in ([(x, 0, 1), (x, 6, 1), (x, 10, 5), (x, 10, 9), (x, 6, 13), (x, 0, 13)],) for a, b in list(zip(p, p[1:]))[:5 if x != 11 else 3]]
@prefab('leaning_tree', (17, 15, 13))
def leaning_tree(g): g.line((4, 1, 6), (10, 8, 6), 'oak_log', .5); g._cloud(12, 9, 6, 4.4, 'oak_leaves', .5); g._cloud(8, 9, 5, 2.6, 'oak_leaves', .6); g.set(3, 1, 6, 'oak_log[axis=x]')
@prefab('slate_fang', (9, 15, 9), base=(4, 1, 4))
def slate_fang(g): g.line((4, 0, 4), (6, 12, 5), WALL, 1.5); g.line((3, 0, 3), (2, 6, 2), WALL, 1); g.cyl(4, 0, 4, 3, 2, WALL)
@prefab('ladder_stump', (5, 13, 5))
def ladder_stump(g): g.box(2, 1, 2, 2, 11, 2, 'spruce_planks'); g.ladder(2, 1, 3, 12, 'south'); g.set(1, 1, 2, 'cobblestone_wall'); g.set(3, 1, 2, 'cobblestone_wall')
@prefab('boot_tree', (13, 14, 13), base=(6, 1, 6))
def boot_tree(g): g.tree(6, 1, 6, 'dead', 9); [g.a[x, y + 1, z] > 1 and g.a[x, y, z] <= 1 and (x + y * 3 + z * 5) % 4 == 0 and g.set(x, y, z, 'chain') for x in range(13) for y in range(4, 12) for z in range(13)]; [g.set(x, y - 1, z, ('brown_wool', 'red_felt', 'harness')[(x + z) % 3]) for x, y, z in np.argwhere(g.a == g.id('chain')) if y > 3]
@prefab('best_seat', (7, 5, 5), base=(3, 1, 2))
def best_seat(g): g.box(2, 1, 2, 4, 1, 2, 'spruce_stairs[facing=north]'); g.set(1, 1, 2, 'spruce_fence'); g.set(1, 2, 2, 'amber_lamp'); g.set(5, 1, 2, 'potted_fern'); g.box(2, 0, 1, 4, 0, 3, 'road_slab_stone')
@prefab('dust_dune', (17, 6, 13), base=(8, 1, 6))
def dust_dune(g): g.where(0, 0, 0, 16, 5, 12, lambda X, Y, Z: Y < 4.4 * np.clip(1 - ((X - 8) / 8.) ** 2 - ((Z - 6 - (X - 8) * .15) / 6.) ** 2, 0, 1) ** .8, 'shelf_dust')
@prefab('line_kite', (15, 24, 11), base=(3, 1, 5))
def line_kite(g):
    g.box(3, 1, 5, 3, 3, 5, 'rope_beam[axis=y]'); g.line((3, 3, 5), (10, 17, 5), 'chain')
    for i in range(-3, 4): w = 3 - abs(i); g.box(11 - (i + 3) // 3, 19 + i, 5 - w, 11 - (i + 3) // 3, 19 + i, 5 + w, 'kite_red' if i % 2 else 'kite_blue')
    [g.set(12 + k % 2, 15 - k, 5, ('red_wool', 'yellow_wool')[k % 2]) for k in range(4)]
@prefab('goat_rest', (7, 5, 7), base=(3, 1, 3))
def goat_rest(g): g.disc(3, 0, 3, 2, 'dusk_grass'); g.set(3, 1, 3, 'goat_grave'); [g.set(a, 1, b, 'oxeye_daisy') for a, b in ((2, 2), (4, 2), (2, 4), (4, 4))]
@prefab('stair_to_nothing', (7, 17, 15), base=(3, 1, 7))
def stair_to_nothing(g): [(g.box(2, 1 + k, 1 + k, 4, 1 + k, 1 + k, 'road_slate_stairs[facing=south]'), k and g.box(2, 1 if k % 4 == 0 else k, 1 + k, 4, k, 1 + k, WALL)) for k in range(11)]; g.box(2, 11, 12, 4, 11, 13, 'road_slate'); g.set(3, 12, 13, 'spruce_door[half=lower,facing=south]'); g.set(3, 13, 13, 'spruce_door[half=upper,facing=south]')
