"""The rooms of the Floating Farm, the Staple Tunnels and the High Harbour, and what one sees of them from outside."""
import math
import numpy as np
from wk import *
from rooms import *
from borrowed_moon_builds import boat, girder_lamp, link, rope, staple, upright

LAMP = 'yellow_lamp'


def sides(g, doors):
    X, _, Z = g.size; return doors.split() if any(c.isdigit() for c in doors) else [s + str(i) for s in doors for i in range((X if s in 'NS' else Z) // 15)]


def frames(g, doors, post, beam, lamp=LAMP, high=0):
    """Two posts, a beam and a lamp around every place where a door may come. beam is given without its axis."""
    X, _, Z = g.size; ax = lambda ns: f"{beam}[axis={'x' if ns else 'z'}]" if beam.split(':')[-1].endswith(('log', 'girder', 'rope')) else beam
    for s in sides(g, doors):
        a, i = s[0], int(s[1:]) * 15; ns = a in 'NS'; q = 0 if a in 'NW' else (Z if ns else X) - 1; n = 1 if q == 0 else -1
        at = (lambda u, v, d=0: (i + u, high + v, q + d * n)) if ns else (lambda u, v, d=0: (q + d * n, high + v, i + u))
        for u in (5, 9): [g.set(*at(u, v), post) for v in range(1, 6)]
        for u in (6, 7, 8): g.set(*at(u, 4), ax(ns)); g.set(*at(u, 5), ax(ns))
        g.set(*at(7, 5), lamp)


def foes(g, *at):
    for name, x, z, *y in at: g.mark(f'foe:{name}', x, y[0] if y else 1, z)


def chest(g, x, z, facing='south', y=1): g.set(x, y, z, f'chest[facing={facing}]'); g.mark('chest', x, y, z)


# === The Floating Farm: hedges, red barns and fields on a piece of the Earth =============================================
GRASS = mix(('sewn_turf', 8), ('grass_block', 2), ('coarse_dirt', .5)); SOIL = mix(('coarse_dirt', 3), ('dirt', 2), ('dirt_path', 1)); STRAW = mix(('hay_block', 3), ('coarse_dirt', 2), ('dirt_path', 1))
HEDGE = mix(('oak_leaves[persistent=true]', 6), ('azalea_leaves[persistent=true]', 2), ('flowering_azalea_leaves[persistent=true]', 1)); STONES = mix(('cobblestone', 4), ('mossy_cobblestone', 2), ('stone', 1))
POST, RAIL = 'oak_log[axis=y]', 'oak_fence'


def yard(g, doors='NESW', ground=GRASS, high=5):
    """Open sky, a hedge on a low stone wall around it, gate posts with lamps."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground)
    for x in range(X):
        for z in range(Z):
            if x in (0, X - 1) or z in (0, Z - 1): g.box(x, 0, z, x, 1, z, STONES); g.box(x, 2, z, x, high + (x * 5 + z * 11) % 7 // 5, z, HEDGE)
    frames(g, doors, POST, 'stripped_oak_log')


def shed(g, doors='NESW', wall='red_terracotta', roof='spruce', ground='oak_planks', along='x'):
    """A red barn that is one room big. Its roof climbs half a block for every step."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground); g.walls(0, 1, 0, X - 1, 4, Z - 1, wall); g.walls(0, 1, 0, X - 1, 1, Z - 1, STONES)
    for x in range(0, X, 7): [g.box(x, 1, z, x, 4, z, 'white_terracotta') for z in (0, Z - 1)]
    for z in range(0, Z, 7): [g.box(x, 1, z, x, 4, z, 'white_terracotta') for x in (0, X - 1)]
    W, L = (Z, X) if along == 'x' else (X, Z); put = (lambda a, y, b, m: g.set(b, y, a, m)) if along == 'x' else (lambda a, y, b, m: g.set(a, y, b, m))
    for a in range(W):
        t = min(a, W - 1 - a, 5); y = 5 + t // 2
        for b in range(L): put(a, y, b, f"{roof}_slab[type={'top' if t % 2 else 'bottom'}]")
        for b in (0, L - 1): [put(a, j, b, wall) for j in range(5, y)]
    for b in range(0, L, 7):
        for a in range(1, W - 1): put(a, 5 if min(a, W - 1 - a) > 1 else 4, b, f"stripped_oak_log[axis={'z' if along == 'x' else 'x'}]")
        if 0 < b < L - 1: put(W // 2, 4, b, LAMP)
    frames(g, doors, POST, 'stripped_oak_log')


def post(g, x, z, h=3): g.box(x, 1, z, x, h, z, RAIL); g.set(x, h + 1, z, LAMP)
def fence(g, x0, z0, x1, z1): g.box(x0, 1, z0, x1, 1, z1, RAIL)
def bales(g, *at):
    for x, z, h in at: g.box(x, 1, z, x + 1, h, z + 1, 'hay_block')


def field(g, x0, z0, x1, z1, crop): g.box(x0, 0, z0, x1, 0, z1, 'farmland[moisture=7]'); g.box(x0, 1, z0, x1, 1, z1, crop)


def scare(g, x, z, c='red'): g.box(x, 1, z, x, 2, z, RAIL); g.set(x, 3, z, f'{c}_wool'); g.set(x - 1, 3, z, RAIL); g.set(x + 1, 3, z, RAIL); g.set(x, 4, z, 'carved_pumpkin[facing=south]')


@room('farm', 'farm_gate', kind='entrance')
def farm_gate(g):
    """Milk cans, a trough and a sign post. The chain ends right outside."""
    yard(g, ground=SOIL); g.box(1, 1, 1, 3, 1, 1, 'water_cauldron[level=3]'); g.set(12, 1, 2, 'barrel[facing=up]'); g.set(13, 1, 2, 'barrel[facing=up]'); g.set(13, 2, 2, 'lantern'); bales(g, (1, 11, 2), (12, 12, 1)); post(g, 3, 3); post(g, 11, 11); g.soft(12, 1, 4, 'poppy'); foes(g, ('tare', 10, 4), ('tare', 4, 10))


@room('farm', 'wheat_field')
def wheat_field(g):
    """Ripe wheat, two paths, a scarecrow. Something moves in it."""
    yard(g); field(g, 2, 2, 12, 12, 'wheat[age=7]')
    for a, b in ((7, 1), (1, 7)): g.box(6 if a == 7 else 1, 1, 6 if a == 1 else 1, 8 if a == 7 else 13, 1, 8 if a == 1 else 13, 'air'); g.box(6 if a == 7 else 1, 0, 6 if a == 1 else 1, 8 if a == 7 else 13, 0, 8 if a == 1 else 13, 'dirt_path')
    scare(g, 4, 4); post(g, 10, 10); foes(g, ('tare', 3, 10), ('tare', 11, 3), ('tare', 7, 7), ('cornerman', 10, 4))


@room('farm', 'apple_orchard', cells=(2, 1), tall=True)
def apple_orchard(g):
    """Old apple trees in two rows with ladders in them."""
    yard(g)
    for x, z, h in ((4, 4, 7), (12, 10, 8), (18, 4, 8), (25, 10, 7)): g.tree(x, 1, z, 'oak', h); g.soft(x + 1, 1, z + 1, 'red_carpet'); g.soft(x - 1, 1, z + 1, 'red_carpet')
    for x, z in ((4, 11), (24, 3)): g.set(x, 1, z, 'barrel[facing=up]'); g.set(x + 1, 1, z, 'composter')
    post(g, 15, 13); post(g, 14, 1); chest(g, 28, 1, 'south'); foes(g, ('cornerman', 8, 7), ('cornerman', 21, 8), ('tare', 14, 6), ('tare', 27, 5))


@room('farm', 'pumpkin_patch')
def pumpkin_patch(g):
    """Rows of pumpkins. Some of them have faces and shine."""
    yard(g, ground=SOIL)
    for x, z in ((2, 2), (4, 3), (3, 5), (11, 2), (12, 4), (10, 4), (2, 11), (4, 10), (3, 12), (11, 11), (12, 9), (10, 12)): lit = (x * 3 + z) % 4 == 0; g.set(x, 1, z, 'jack_o_lantern[facing=south]' if lit else 'pumpkin'); g.soft(x + 1, 1, z, 'oak_leaves[persistent=true]') if x % 3 == 1 else None
    g.sphere(4, 1, 11, 1.5, 'pumpkin'); scare(g, 11, 6, 'orange'); foes(g, ('tare', 7, 4), ('tare', 7, 11), ('cornerman', 5, 7))


@room('farm', 'duck_pond')
def duck_pond(g):
    """A round pond with a jetty. The ducks have flown away."""
    yard(g); g.where(2, 0, 2, 12, 0, 12, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < 5.3, STONES); g.where(2, 0, 2, 12, 0, 12, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < 4.4, 'water'); g.box(6, 0, 1, 8, 0, 13, 'oak_planks'); g.box(1, 0, 6, 13, 0, 8, 'oak_planks')
    [g.soft(x, 1, z, 'lily_pad') for x, z in ((5, 5), (10, 9), (9, 4))]; [g.set(x, 1, z, 'fern') for x, z in ((2, 5), (12, 9), (10, 12))]; post(g, 2, 2); post(g, 12, 12); foes(g, ('tare', 3, 12), ('cornerman', 12, 3), ('tare', 7, 7))


@room('farm', 'cow_shed', cells=(2, 1), kind='treasure')
def cow_shed(g):
    """Eight empty stalls. The farmer took the cows along when the rooster grew."""
    shed(g, ground=STRAW)
    for x in (3, 11, 18, 26):
        for z0, z1 in ((1, 4), (10, 13)): fence(g, x, z0, x, z1)
        g.set(x + 1, 1, 1, 'water_cauldron[level=3]'); g.set(x - 1, 1, 13, 'hay_block'); g.set(x + 1, 1, 13, 'hay_block')
    g.box(14, 1, 1, 15, 2, 2, 'hay_block'); g.box(14, 1, 12, 15, 1, 13, 'hay_block'); chest(g, 1, 1, 'south'); chest(g, 28, 13, 'north'); chest(g, 28, 1, 'south'); foes(g, ('tare', 7, 7), ('tare', 22, 7), ('cornerman', 14, 7), ('tare', 26, 8))


@room('farm', 'hen_house', kind='treasure', doors='NSE')
def hen_house(g):
    """Nests along the wall. One egg in here is as big as a barrel."""
    shed(g, 'NSE', wall='yellow_terracotta', roof='dark_oak', ground=STRAW, along='z')
    for z in (2, 5, 9, 12): g.box(1, 1, z - 1, 2, 1, z + 1, 'spruce_planks'); g.box(1, 2, z - 1, 2, 2, z + 1, 'hay_block'); g.set(2, 2, z, 'air'); g.set(2, 2, z, 'white_carpet')
    g.disc(11, 1, 11, 2, 'hay_block'); g.sphere(11, 3, 11, 1.5, 'calcite'); g.set(11, 5, 11, 'calcite'); chest(g, 4, 1, 'south'); chest(g, 13, 2, 'west'); chest(g, 4, 13, 'north'); foes(g, ('tare', 7, 5), ('tare', 8, 10))


@room('farm', 'hay_yard', kind='trap', tall=True)
def hay_yard(g):
    """Bales higher than a head. White dust flies up between them: whoever is light goes up to the men on the poles."""
    yard(g, ground=STRAW); bales(g, (2, 2, 2), (4, 2, 3), (2, 4, 3), (11, 2, 3), (11, 4, 2), (2, 11, 3), (4, 11, 2), (11, 11, 3), (9, 11, 2), (11, 9, 2))
    for x, z in ((4, 7), (10, 7), (7, 4), (7, 10)): g.set(x, 0, z, 'lift_stone')
    for x, z in ((3, 3), (12, 12)): g.box(x, 4, z, x, 9, z, 'oak_log[axis=y]'); g.box(x - 1, 10, z - 1, x + 1, 10, z + 1, 'oak_planks'); g.set(x, 11, z, LAMP)
    chest(g, 12, 7, 'west'); foes(g, ('cornerman', 7, 7), ('cornerman', 2, 9), ('tare', 9, 2))


@room('farm', 'windmill', cells=(2, 2), tall=True)
def windmill_yard(g):
    """The mill of the farm. Its sails still turn a little, nobody knows from what wind."""
    yard(g); c = 14; g.cone(c, 1, c, 4.6, 11, mix(('calcite', 9), ('white_terracotta', 1)), 3); g.cyl(c, 1, c, 3, 9, 'air'); g.cyl(c, 0, c, 4, 1, 'oak_planks'); g.cone(c, 12, c, 3.8, 4, 'red_terracotta'); [g.box(c - 1, 1, z, c + 1, 3, z + 1, 'air') for z in (c - 5, c + 3)]
    g.box(c - 3, 6, c - 3, c + 3, 6, c + 3, 'air'); g.where(c - 4, 6, c - 4, c + 4, 6, c + 4, lambda X, Y, Z: np.hypot(X - c, Z - c) < 3.4, 'oak_planks'); g.ladder(c + 2, 1, c, 6, 'west'); g.set(c + 3, 1, c, 'calcite'); g.box(c + 3, 1, c, c + 3, 7, c, 'calcite'); g.set(c, 5, c, LAMP); g.set(c, 11, c, LAMP); g.box(c, 1, c, c, 2, c, 'grindstone[face=floor,facing=north]'); g.set(c, 2, c, 'air')
    for q in range(4):
        a = .5 + q * math.pi / 2; ux, uy = math.cos(a), math.sin(a); g.line((c, 9, c + 5), (c + ux * 6, 9 + uy * 6, c + 5), 'stripped_oak_log[axis=y]'); [g.set(round(c + ux * i - uy * w), round(9 + uy * i + ux * w), c + 5, 'white_wool') for i in range(2, 7) for w in (1, 2)]
    g.set(c, 9, c + 4, 'stripped_oak_log[axis=z]'); g.set(c, 9, c + 5, 'stripped_oak_log[axis=z]'); chest(g, c - 2, c, 'east', 7)
    for x0, z0 in ((2, 2), (20, 2), (2, 20), (20, 20)): field(g, x0, z0, x0 + 7, z0 + 7, 'wheat[age=7]'); g.box(x0 + 3, 0, z0, x0 + 4, 0, z0 + 7, 'dirt_path'); g.box(x0 + 3, 1, z0, x0 + 4, 1, z0 + 7, 'air'); post(g, x0 + 3, z0 + 3)
    foes(g, ('tare', 6, 14), ('tare', 23, 14), ('cornerman', 14, 5), ('cornerman', 20, 18), ('tare', 9, 22), ('tare', 12, 12))


@room('farm', 'kitchen_garden', kind='trap')
def kitchen_garden(g):
    """Beds of carrots, beets and potatoes between boards. Berry bushes scratch whoever leaves the path."""
    yard(g, ground='dirt_path')
    for x0, z0, c in ((1, 1, 'carrots[age=7]'), (10, 1, 'beetroots[age=3]'), (1, 10, 'potatoes[age=7]'), (10, 10, 'carrots[age=7]')): field(g, x0, z0, x0 + 3, z0 + 3, c)
    for x, z in ((4, 5), (5, 4), (10, 5), (9, 4), (4, 9), (5, 10), (10, 9), (9, 10), (5, 5), (9, 9), (5, 9), (9, 5)): g.set(x, 1, z, 'sweet_berry_bush[age=3]')
    post(g, 5, 2); post(g, 9, 12); g.set(7, 1, 7, 'composter[level=6]'); chest(g, 13, 5, 'west'); foes(g, ('tare', 6, 7), ('cornerman', 8, 11), ('tare', 7, 3))


@room('farm', 'bee_garden')
def bee_garden(g):
    """Flowers up to the knee and four bee houses."""
    yard(g); [g.soft(x, 1, z, ('poppy', 'cornflower', 'oxeye_daisy', 'dandelion', 'allium', 'azure_bluet')[(x * 7 + z * 3) % 6]) for x in range(1, 14) for z in range(1, 14) if (x * 5 + z * 9) % 3 and not (6 <= x <= 8 or 6 <= z <= 8)]
    for x, z in ((3, 3), (11, 3), (3, 11), (11, 11)): g.set(x, 1, z, RAIL); g.set(x, 2, z, 'beehive[facing=south,honey_level=5]'); g.set(x, 3, z, 'spruce_slab[type=bottom]')
    post(g, 7, 7); foes(g, ('cornerman', 4, 7), ('cornerman', 10, 8), ('tare', 7, 11))


@room('farm', 'farm_house', kind='rest')
def farm_house(g):
    """Joss's own kitchen. The soup is still on the stove."""
    shed(g, wall='white_terracotta', roof='spruce', ground='spruce_planks'); g.bed(2, 1, 2, 'south', 'yellow', side=False); g.bed(4, 1, 2, 'south', 'yellow', side=False); g.table(3, 1, 11, 2, 1, 'oak'); g.rug(5, 1, 6, 9, 9, 'yellow', 'white')
    g.set(11, 1, 1, 'farmersdelight:stove[facing=south,lit=true]'); g.set(11, 2, 1, 'farmersdelight:cooking_pot[facing=south]'); g.set(12, 1, 1, 'crafting_table'); g.set(10, 1, 1, 'farmersdelight:cutting_board[facing=south]'); g.set(13, 1, 1, 'water_cauldron[level=3]'); g.set(13, 1, 3, 'barrel[facing=up]'); g.set(13, 2, 3, 'potted_fern'); g.shelf(1, 1, 10, 3, 2, 'east'); chest(g, 13, 12, 'west')


@room('farm', 'tool_shed', kind='treasure', doors='NW')
def tool_shed(g):
    """Rakes, a cart with one wheel, and the spare parts of the chains."""
    shed(g, 'NW', wall='red_terracotta', roof='dark_oak', ground='coarse_dirt'); g.box(8, 1, 9, 12, 1, 11, 'spruce_slab[type=top]'); g.ring(9, 2, 12, 1, 'dark_oak_planks', axis='z'); g.set(10, 2, 10, 'hay_block'); g.set(11, 2, 10, 'barrel[facing=up]')
    for k in range(3): g.ring(13, 2 + k % 2, 3 + k * 2, 1, 'staple_dark', axis='x')
    g.box(1, 1, 13, 1, 4, 13, 'chain'); g.box(2, 1, 13, 2, 3, 13, 'chain'); g.set(3, 1, 13, 'grindstone[face=floor,facing=south]'); g.set(4, 1, 13, 'smithing_table'); chest(g, 12, 13, 'north'); chest(g, 13, 1, 'west'); chest(g, 1, 11, 'east'); foes(g, ('tare', 7, 7), ('cornerman', 10, 6))


@room('farm', 'washing_yard')
def washing_yard(g):
    """Shirts and sheets on six lines. It is hard to see who stands behind them."""
    yard(g)
    for z in (3, 5, 9, 11):
        for x in (1, 5, 9, 13): g.box(x, 1, z, x, 4, z, RAIL)
        for x in range(2, 13): x % 4 != 1 and g.set(x, 4, z, 'chain[axis=x]')
        for x in (2, 3, 10, 12) if z % 4 == 1 else (3, 4, 11): c = ('white', 'light_blue', 'red', 'yellow')[(x + z) % 4]; g.box(x, 2, z, x, 3, z, f'{c}_wool')
    g.set(7, 1, 1, 'air'); post(g, 7, 7); foes(g, ('cornerman', 3, 7), ('cornerman', 11, 7), ('tare', 7, 4), ('tare', 7, 10))


@room('farm', 'old_lane', cells=(1, 2))
def old_lane(g):
    """The lane to the village. It used to go on behind the hedge."""
    yard(g); g.path([(7, 0, 1), (6, 0, 10), (8, 0, 19), (7, 0, 28)], mix(('dirt_path', 5), ('gravel', 1)), 4); g.box(1, 0, 6, 13, 0, 8, 'dirt_path'); g.box(1, 0, 21, 13, 0, 23, 'dirt_path')
    for x, z in ((2, 3), (12, 12), (2, 17), (12, 26)): post(g, x, z, 4)
    for x, z in ((3, 11), (11, 17), (11, 3), (3, 26)): g.bush(x, 1, z, 'oak_leaves', 1.6)
    g.box(10, 1, 19, 12, 1, 19, 'spruce_slab[type=top]'); g.ring(12, 2, 18, 1, 'dark_oak_planks', axis='z'); g.set(11, 2, 19, 'hay_block'); chest(g, 2, 14, 'east'); foes(g, ('tare', 7, 6), ('cornerman', 9, 14), ('tare', 5, 18), ('tare', 8, 25))


@room('farm', 'big_barn', cells=(3, 3), kind='miniboss', tall=True)
def big_barn(g):
    """The biggest barn of the farm, and it is still too small for him."""
    X = 44; g.box(0, 0, 0, X, 0, X, SOIL); g.where(1, 0, 1, 43, 0, 43, lambda A, B, C: np.hypot(A - 22, C - 22) < 15 + 1.5 * g.noise(A * 1. + 0 * C, C * 1. + 0 * A, 5), STRAW); g.walls(0, 1, 0, X, 9, X, 'red_terracotta'); g.walls(0, 1, 0, X, 1, X, STONES)
    for q in range(0, 45, 11):
        for a, b in ((q, 0), (q, X), (0, q), (X, q)): g.box(a, 1, b, a, 9, b, 'white_terracotta')
    for x in range(45):   # the roof: a wide saddle, one block for every four
        y = 10 + min(x, X - x) // 5; g.box(x, y, 0, x, y, X, 'dark_oak_planks'); [g.box(x, 10, z, x, y - 1, z, 'red_terracotta') for z in (0, X) if y > 10]
    for z in range(6, 42, 8): g.box(1, 9, z, 43, 9, z, 'stripped_oak_log[axis=x]'); [g.set(x, 8, z, LAMP) for x in (8, 22, 36)]
    for x in (8, 36):
        for z in (6, 14, 30, 38): g.box(x, 1, z, x, 8, z, POST)
    for x0, x1 in ((1, 4), (40, 43)):   # the lofts on both sides, open at the front
        for z0, z1 in ((1, 4), (11, 19), (26, 33), (40, 43)): g.box(x0, 1, z0, x1, 1 + (z0 % 3), z1, 'hay_block')
    for x, z in ((14, 2), (28, 2), (14, 42), (28, 42)): g.box(x - 1, 1, z, x + 1, 1, z, 'spruce_slab[type=top]'); g.set(x, 2, z, 'hay_block')
    for x, z in ((20, 24), (25, 19), (18, 18)): g.set(x, 1, z, 'white_carpet')
    frames(g, 'NESW', POST, 'stripped_oak_log'); g.mark('miniboss', 22, 1, 22)


@prefab('farm_lump', (27, 14, 27), base=(13, 14, 13))
def farm_lump(g):
    """What the farm was torn out of the ground with: earth, stones and roots."""
    n = lambda X, Z: g.noise(X * 1., Z * 1., 6, 3); g.where(0, 0, 0, 26, 13, 26, lambda X, Y, Z: np.maximum(abs(X - 13), abs(Z - 13)) + .35 * np.hypot(X - 13, Z - 13) + 1.6 * n(X + Y * .5, Z - Y * .5) < 12.6 - (13 - Y) * .85, mix(('dirt', 5), ('coarse_dirt', 3), ('stone', 2), ('cut_edge', 1)))
    g.where(5, 11, 5, 21, 13, 21, lambda X, Y, Z: True, mix(('dirt', 4), ('coarse_dirt', 1)))
    for x, z, h in ((9, 10, 5), (17, 15, 4), (12, 18, 3)): y = next((y for y in range(14) if not g.free(x, y, z)), 13); g.box(x, max(0, y - h), z, x, y - 1, z, 'hanging_roots' if h < 4 else 'chain')


FARM_UP = 30


@prefab('farm_chains', (91, 48, 60), base=(45, 8, 0))
def farm_chains(g):
    """A green terrace high in the air and four chains that keep the farm from flying away. The two in the middle are wide enough to walk on."""
    c, G, F = 45, 8, 8 + FARM_UP; lump = mix(('dirt', 5), ('coarse_dirt', 3), ('stone', 2), ('cut_edge', 1))
    g.where(c - 24, F - 12, 0, c + 24, F, 13, lambda X, Y, Z: (abs(X - c) / 23.) ** 3 + (Z / 12.) ** 3 + ((F - Y) / 13.) ** 2 < 1 + .12 * g.noise(X * 1. + Y, Z * 1. - Y, 6, 4), lump); g.where(c - 24, F, 0, c + 24, F, 13, lambda X, Y, Z: (abs(X - c) / 23.) ** 3 + (Z / 12.) ** 3 < 1 + .12 * g.noise(X * 1. + Y, Z * 1. - Y, 6, 4), GRASS)
    g.box(c - 1, F, 0, c + 1, F, 8, 'dirt_path')
    for x in (c - 4, c + 4): g.box(x, F + 1, 2, x, F + 4, 2, POST); g.set(x, F + 5, 2, LAMP)
    g.box(c - 4, F + 6, 2, c + 4, F + 6, 2, 'stripped_oak_log[axis=x]'); g.box(c - 2, F + 5, 2, c + 2, F + 5, 2, 'white_terracotta')
    for x, z in ((c - 14, 5), (c + 15, 4)): g.tree(x, F + 1, z, 'oak', 6)
    for x, z in ((c - 9, 7), (c + 9, 8), (c - 18, 3), (c + 19, 3)): g.bush(x, F + 1, z, 'azalea_leaves', 1.5)
    iron = mix(('staple_dark', 3), ('staple_iron_plate', 3), ('staple_bright', 1))
    # the two chains to walk on: links that lie flat and links that stand, with a plate on each so that every step is half a block
    for s in (-1, 1):
        p, q = np.array((c + s * 7., F - .2, 11.)), np.array((c + s * 14., G + .2, 55.)); L = math.dist(p, q); u = (q - p) / L; n = int(L // 7)
        for k in range(n + 1): m = p + u * (k * 7 + 1); side = np.cross(u, (0, 1, 0)); side /= np.linalg.norm(side); up = np.cross(side, u); link(g, m, u, side if k % 2 else up, up if k % 2 else side, 5, 2.4, .8, iron)
        [chainstep(g, p + (q - p) * k / 44) for k in range(45)]
        x = round(p[0]); g.box(x - 2, F + 1, 3, x + 2, F + 5, 11, 'air'); g.box(x - 2, F, 6, x + 2, F, 11, GRASS); x = round(q[0]); g.box(x - 1, G + 1, 55, x + 1, G + 4, 59, 'air')   # both ends stay open
        post_at = q + (0, 0, 2); staple(g, round(post_at[0]) - 4, 55, G, 9, 7, 'x', 2, iron); girder_lamp(g, round(q[0]) + s * 5, G + 1, 52, 4)
        a, b = (c + s * 20, F - 4, 6), (c + s * 41, G, 34); d = np.array(b) - a; w = d / np.linalg.norm(d); N = int(np.linalg.norm(d) // 7)
        for k in range(N + 1): m = a + w * (k * 7 + 1); side = np.cross(w, (0, 1, 0)); side /= np.linalg.norm(side); up = np.cross(side, w); link(g, m, w, side if k % 2 else up, up if k % 2 else side, 5, 2.4, .8, iron)
        staple(g, b[0] - 4, b[2], G, 8, 5, 'x', 2, iron)
    g.box(c - 5, G, 48, c + 5, G, 58, mix(('moon_dust', 3), ('dust_brick', 2))); g.box(c - 5, G + 1, 48, c + 5, G + 15, 58, 'air'); g.mark('waystation:farm', c, G + 1, 53); g.mark('door', c, F + 1, 0)


def chainstep(g, p):
    """One step of the way on a chain: three wide. p[1] is the height of its top, taken to the nearest half block."""
    x, h, z = round(p[0]), round(p[1] * 2 + 2) / 2, round(p[2]); Y = math.ceil(h) - 1; g.box(x - 1, Y + 1, z, x + 1, Y + 4, z, 'air'); g.box(x - 1, Y, z, x + 1, Y, z, 'staple_bright' if h % 1 == 0 else 'staple_bright_slab[type=bottom]')


dungeon('farm', rooms=(9, 12), floors=(1, 1), depth=FARM_UP, outside='farm_chains', under='farm_lump', wall='coarse_dirt', stairs=None, zones=['grey_fields'], boss='reverend')


# === The Staple Tunnels: rock, iron ribs and staples as big as doors =====================================================
ROCK = mix(('moon_core', 14), ('crack_stone', 1), ('staple_rust', .5)); GROUND = mix(('moon_dust', 5), ('moon_core', 3), ('gravel', .5)); STEEL = mix(('staple_iron_plate', 5), ('staple_dark', 2)); GIRD = 'girder[axis=y]'


def cave(g, doors='NESW', ground=GROUND, top=7, ribs=True):
    """Rough moon rock. Iron ribs hold the roof, a lamp hangs from each."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, top, Z - 1, ROCK); x, z = np.meshgrid(np.arange(X), np.arange(Z), indexing='ij'); n = g.noise(x * 1., z * 1., 5, X + 2 * Z); edge = np.minimum.reduce([x, z, X - 1 - x, Z - 1 - z]); near = np.zeros(x.shape, bool)
    for s in sides(g, doors): i = int(s[1:]) * 15; a = (slice(i + 5, i + 10), slice(0, 5) if s[0] == 'N' else slice(Z - 5, Z)) if s[0] in 'NS' else (slice(0, 5) if s[0] == 'W' else slice(X - 5, X), slice(i + 5, i + 10)); near[a] = True
    free = (edge >= 1) & ((edge > 1 + (n > .25)) | near); g.where(0, 1, 0, X - 1, top - 1, Z - 1, lambda *_: np.broadcast_to(free[:, None, :], (X, top - 1, Z)), 'air'); g.where(0, 0, 0, X - 1, 0, Z - 1, lambda *_: free[:, None, :], ground); rough = free & (n > .1) & (edge > 0) & ~near
    g.where(0, top - 1, 0, X - 1, top - 1, Z - 1, lambda *_: rough[:, None, :], ROCK)
    if ribs:
        for cx in range(0, X, 15):
            for cz in range(0, Z, 15):
                for a, b in ((3, 3), (11, 3), (3, 11), (11, 11)): g.box(cx + a, 1, cz + b, cx + a, top - 1, cz + b, GIRD); g.set(cx + a, top - 2, cz + b + (1 if b == 3 else -1), LAMP); g.set(cx + a, top - 1, cz + b + (1 if b == 3 else -1), 'chain')
    frames(g, doors, 'staple_dark', 'staple_bright')


def hang(g, *at, top=6):
    for x, z in at: g.set(x, top, z, 'chain'); g.set(x, top - 1, z, LAMP)


def door_staple_(g, x, y, z, axis='x', w=3, h=3, m='staple_scrap'):
    """A staple as big as a door, standing on its two legs."""
    a = (1, 0) if axis == 'x' else (0, 1); g.box(x, y, z, x, y + h - 1, z, m); g.box(x + a[0] * (w - 1), y, z + a[1] * (w - 1), x + a[0] * (w - 1), y + h - 1, z + a[1] * (w - 1), m); g.box(x, y + h - 1, z, x + a[0] * (w - 1), y + h - 1, z + a[1] * (w - 1), m)


def coil(g, x, y, z, r=1.5, h=4, m='staple_bright'):
    """A spring that stands on its end."""
    for k in range(h * 6): a = k * math.pi / 3; g.set(round(x + r * math.cos(a)), y + k // 6, round(z + r * math.sin(a)), m if k % 6 < 5 else 'air')


@room('tunnels', 'staple_door', kind='entrance')
def staple_door(g):
    """Four doors, each held by a staple that goes deep into the rock."""
    g.box(0, 0, 0, 14, 7, 14, ROCK); g.box(1, 1, 1, 13, 6, 13, 'air'); g.box(1, 0, 1, 13, 0, 13, STEEL); g.walls(3, 0, 3, 11, 0, 11, 'office_tile')
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)): g.box(x, 1, z, x, 6, z, GIRD); g.set(x, 4, z, LAMP)
    for x in (3, 11): g.set(x, 1, 1, 'barrel[facing=up]'); g.set(x, 1, 13, 'crafting_table' if x == 3 else 'barrel[facing=up]')
    frames(g, 'NESW', 'staple_dark', 'staple_bright')
    for q in (0, 14): [g.box(a, 6, q, a, 6, q, 'staple_scrap') for a in range(4, 11)]; [g.box(q, 6, a, q, 6, a, 'staple_scrap') for a in range(4, 11)]; [(g.box(a, 2, q, a, 6, q, 'staple_scrap'), g.box(q, 2, a, q, 6, a, 'staple_scrap')) for a in (4, 10)]


@room('tunnels', 'girder_hall', cells=(2, 1))
def girder_hall(g):
    """Two rows of girders carry the whole hill."""
    cave(g, ribs=False)
    for x in (4, 11, 18, 25):
        for z in (4, 10): g.box(x, 1, z, x, 6, z, GIRD); g.set(x, 1, z, 'staple_dark'); g.set(x, 3, z + (1 if z == 4 else -1), LAMP)
        g.box(x, 6, 4, x, 6, 10, 'girder[axis=z]')
    chest(g, 26, 12, 'north'); foes(g, ('staple_beetle', 7, 7), ('staple_beetle', 21, 7), ('sinker', 14, 7), ('staple_beetle', 14, 11))


@room('tunnels', 'beetle_nest')
def beetle_nest(g):
    """Heaps of staples that the beetles have carried here. They sleep in them."""
    cave(g, ribs=False); rng = np.random.default_rng(4)
    for x, z, r in ((3, 3, 2.4), (11, 4, 2), (4, 11, 2), (11, 11, 2.6)): g.sphere(x, 1, z, r, mix(('staple_scrap', 3), ('staple_rust', 2), ('moon_dust', 1)), squash=.8)
    for x, z in rng.integers(2, 13, (9, 2)): g.soft(x, 1, z, 'iron_bars') if (x < 5 or x > 9) and (z < 5 or z > 9) else None
    hang(g, (7, 7), (7, 3), (7, 11)); foes(g, ('staple_beetle', 7, 5), ('staple_beetle', 5, 8), ('staple_beetle', 9, 9))


@room('tunnels', 'sinker_sand', kind='trap')
def sinker_sand(g):
    """Fine sand, and fins that stick out of it. They only feel heavy steps."""
    cave(g, ground='pale_sand', ribs=False)
    for x, z in ((3, 7), (11, 7), (7, 3), (7, 11)): g.soft(x, 1, z, 'andesite_wall')
    hang(g, (4, 4), (10, 10), (10, 4), (4, 10)); chest(g, 11, 2, 'south'); chest(g, 2, 11, 'east'); foes(g, ('sinker', 5, 6), ('sinker', 9, 8), ('sinker', 6, 10), ('sinker', 9, 4))


@room('tunnels', 'spring_store', kind='treasure', doors='NES')
def spring_store(g):
    """Springs of every size. Some of them still jump when one looks at them."""
    cave(g, 'NES'); [coil(g, x, 1, z, 1.4, h) for x, z, h in ((2.6, 7, 5), (5, 12, 3), (12, 12, 3))]; coil(g, 11, 1, 2.6, 1, 2); g.box(1, 1, 5, 1, 3, 5, 'filing_drawer'); g.box(1, 1, 9, 1, 3, 9, 'filing_drawer'); chest(g, 5, 2, 'south'); chest(g, 4, 6, 'east'); chest(g, 4, 9, 'east'); foes(g, ('staple_beetle', 8, 6), ('staple_beetle', 9, 10))


@room('tunnels', 'staple_rows', cells=(2, 1))
def staple_rows(g):
    """New staples in a long row, ready to be shot into the ground. One walks through under them."""
    cave(g, ground=STEEL, ribs=False)
    for x in range(3, 27, 2): x not in (5, 7, 9, 21, 23) and door_staple_(g, x, 1, 5, 'z', 5, 4, 'staple_bright' if x % 4 == 1 else 'staple_iron_plate')
    hang(g, *((x, z) for x in (4, 12, 20, 26) for z in (3, 11))); chest(g, 15, 2, 'south'); foes(g, ('staple_beetle', 7, 7), ('staple_beetle', 22, 7), ('staple_beetle', 14, 11), ('sinker', 6, 11))


@room('tunnels', 'bright_cracks')
def bright_cracks(g):
    """Light comes out of the moon here, and crystals grow in it."""
    cave(g, ribs=False); [g.line(p, q, 'crack') for p, q in (((2, 0, 3), (12, 0, 5)), ((3, 0, 12), (6, 0, 2)), ((5, 0, 9), (12, 0, 12)))]; [g.box(x, 1, z, x, h, z, 'crack_stone') for x, z, h in ((3, 3, 3), (4, 3, 2), (11, 11, 3), (11, 10, 1), (3, 11, 2), (11, 3, 4), (12, 3, 2))]
    for x, z in ((4, 11), (10, 3), (12, 10)): g.soft(x, 1, z, 'moonstone_ore')
    foes(g, ('sinker', 7, 5), ('staple_beetle', 6, 9), ('sinker', 9, 7))


@room('tunnels', 'lift_shaft', kind='trap', tall=True)
def lift_shaft(g):
    """White dust flies up through a hole in the roof. Light people land upstairs, where a chest stands and beetles wait."""
    cave(g, top=15, ribs=False); g.where(1, 8, 1, 13, 8, 13, lambda X, Y, Z: ~((abs(X - 7) < 2.5) & (abs(Z - 7) < 2.5)), STEEL); g.box(6, 0, 6, 8, 0, 8, 'lift_stone'); g.walls(5, 0, 5, 9, 0, 9, 'office_tile')
    for a in (4, 10): [g.set(x, 9, z, 'iron_bars') for x, z in ((a, 4), (a, 10))]
    hang(g, (4, 4), (10, 10), top=7); hang(g, (4, 10), (10, 4), top=14); g.box(2, 1, 11, 2, 14, 11, ROCK); g.box(3, 1, 12, 3, 8, 12, 'ladder[facing=north]'); g.box(3, 1, 13, 3, 9, 13, ROCK); g.set(3, 9, 12, 'air'); chest(g, 12, 7, 'west', 9); foes(g, ('staple_beetle', 7, 11, 9), ('staple_beetle', 11, 4, 9), ('sinker', 4, 7))


@room('tunnels', 'workers_room', kind='rest')
def workers_room(g):
    """Beds, a stove and a card game. The workers went home when the machine began to staple by itself."""
    g.hollow(0, 0, 0, 14, 7, 14, 'filing_drawer', floor='spruce_planks', roof='staple_dark'); [g.box(x, 1, z, x, 6, z, GIRD) for x in (0, 14) for z in (0, 14)]; frames(g, 'NESW', 'staple_dark', 'staple_bright')
    for x in (1, 3): g.bed(x, 1, 2, 'south', 'orange', side=False)
    g.bed(1, 1, 12, 'north', 'orange', side=False); g.table(10, 1, 11, 2, 1, 'spruce'); g.set(12, 1, 1, 'furnace[facing=south,lit=true]'); g.set(13, 1, 1, 'smoker[facing=south]'); g.box(12, 2, 1, 12, 6, 1, 'bricks'); g.set(11, 1, 1, 'crafting_table'); g.rug(5, 1, 5, 9, 9, 'orange', 'yellow'); hang(g, (4, 7), (10, 7)); chest(g, 13, 4, 'west')


@room('tunnels', 'bolt_cave')
def bolt_cave(g):
    """Nuts and bolts as big as tables."""
    cave(g)
    for x, z in ((4, 7), (10, 5), (11, 11)): g.where(x - 2, 1, z - 2, x + 2, 1, z + 2, lambda X, Y, Z: (np.maximum(abs(X - x), abs(Z - z) * .87 + abs(X - x) * .5) < 2.1), 'staple_iron_plate'); g.set(x, 1, z, 'air')
    g.box(3, 1, 11, 3, 3, 11, 'staple_bright'); g.box(2, 4, 10, 4, 4, 12, 'staple_dark'); foes(g, ('staple_beetle', 7, 3), ('staple_beetle', 5, 11), ('sinker', 8, 7))


@room('tunnels', 'big_pipe', cells=(1, 2))
def big_pipe(g):
    """A round pipe with ribs. One hears hammering at its other end."""
    X, Z = 15, 30; g.box(0, 0, 0, 14, 7, 29, ROCK); round_ = lambda r: lambda X, Y, Z: ((X - 7) / r) ** 2 + (np.maximum(0, Y - 1.4) / (r - .4)) ** 2 < 1; g.where(1, 1, 1, 13, 7, 28, round_(5.6), STEEL); g.where(1, 1, 1, 13, 6, 28, round_(4.6), 'air')
    for s in sides(g, 'NESW'): i = int(s[1:]) * 15 + 7; g.box(*{'N': (6, 1, 1, 8, 3, 5), 'S': (6, 1, 24, 8, 3, 28), 'W': (1, 1, i - 1, 7, 3, i + 1), 'E': (7, 1, i - 1, 13, 3, i + 1)}[s[0]], 'air')
    f = g.a[:, 1, :] == g.id('air'); g.where(0, 0, 0, 14, 0, 29, lambda *_: f[:, None, :], STEEL)
    for z in range(2, 29, 4): z in (6, 22) or [g.set(x, y, z, 'staple_dark') for x, y in ((3, 4), (11, 4), (4, 5), (10, 5))]; g.set(7, 5, z, LAMP)
    frames(g, 'NESW', 'staple_dark', 'staple_bright'); foes(g, ('staple_beetle', 7, 5), ('sinker', 7, 14), ('staple_beetle', 7, 25))


@room('tunnels', 'iron_store', kind='treasure', doors='SW')
def iron_store(g):
    """Bars and plates in shelves, and a scale to weigh them."""
    g.hollow(0, 0, 0, 14, 7, 14, STEEL, floor='dust_brick', roof='staple_dark'); frames(g, 'SW', 'staple_dark', 'staple_bright')
    for z in (3, 7, 11): g.box(9, 1, z, 12, 1, z, 'staple_bright'); g.box(9, 3, z, 12, 3, z, 'staple_iron_plate_slab[type=top]'); [g.box(x, 1, z, x, 3, z, GIRD) for x in (8, 13)]; g.set(10, 2, z, 'staple_bright_slab[type=bottom]')
    g.set(4, 1, 3, 'anvil[facing=north]'); g.set(2, 1, 2, 'smithing_table'); hang(g, (4, 5), (4, 10), (11, 5), (11, 9)); chest(g, 11, 13, 'north'); chest(g, 11, 1, 'south'); chest(g, 1, 1, 'south'); foes(g, ('staple_beetle', 6, 6), ('staple_beetle', 7, 10))


@room('tunnels', 'land_seam')
def land_seam(g):
    """Here a piece of the Earth lies on the moon, and a row of staples holds the two together."""
    cave(g, ground=GROUND, ribs=False); g.box(8, 0, 1, 13, 0, 13, GRASS); g.where(9, 1, 1, 13, 6, 13, lambda X, Y, Z: (g.a[9:14, 1:7, 1:14] > 1) & (X > 9), 'cut_edge')
    for z in (2, 4, 10, 12): door_staple_(g, 6, 1, z, 'x', 4, 3)
    [g.soft(x, 1, z, p) for x, z, p in ((10, 3, 'poppy'), (11, 9, 'oxeye_daisy'), (10, 11, 'short_grass'), (11, 4, 'short_grass'))]; hang(g, (4, 7), (10, 7)); foes(g, ('staple_beetle', 4, 4), ('staple_beetle', 4, 10), ('staple_beetle', 11, 7))


@room('tunnels', 'iron_stairs', kind='stair')
def iron_stairs(g):
    """Iron steps down to the lower tunnels."""
    cave(g, top=15, ribs=False); g.box(1, 8, 1, 13, 8, 13, STEEL); g.box(3, 8, 9, 10, 8, 11, 'air'); g.stairs(3, 1, 10, 8, 'staple_bright', 'east', 3); g.box(2, 9, 8, 10, 9, 8, 'iron_bars'); g.box(2, 9, 9, 2, 9, 12, 'iron_bars'); g.box(2, 9, 12, 10, 9, 12, 'iron_bars')
    for x in (3, 11): g.box(x, 1, 3, x, 14, 3, GIRD); [(g.set(x, y, 4, 'chain'), g.set(x, y - 1, 4, LAMP)) for y in (6, 14)]
    frames(g, 'NESW', 'staple_dark', 'staple_bright'); frames(g, 'NESW', 'staple_dark', 'staple_bright', high=8); foes(g, ('staple_beetle', 7, 4))


@room('tunnels', 'stapler_hall', cells=(3, 2), kind='miniboss', tall=True)
def stapler_hall(g):
    """The end of the tunnels. Here the machine shoots its staples into the rock, one after the other."""
    cave(g, top=15, ribs=False); g.where(1, 0, 1, 43, 0, 28, lambda X, Y, Z: ((X - 22) / 19.) ** 2 + ((Z - 14.5) / 11.5) ** 2 < 1, STEEL); g.where(1, 0, 1, 43, 0, 28, lambda X, Y, Z: abs(((X - 22) / 19.) ** 2 + ((Z - 14.5) / 11.5) ** 2 - .8) < .06, 'office_tile')
    for x, z in ((4, 4), (40, 4), (4, 25), (40, 25), (22, 2), (22, 27)): g.box(x, 1, z, x, 13, z, GIRD); g.set(x, 6, z, LAMP); g.set(x, 11, z, LAMP)
    for x in (9, 16, 28, 35): g.box(x, 13, 2, x, 13, 27, 'girder[axis=z]'); g.box(x, 9, 14, x, 12, 14, 'chain'); g.set(x, 8, 14, LAMP)
    for x, z, a in ((11, 2, 'x'), (31, 2, 'x'), (11, 27, 'x'), (31, 27, 'x')): door_staple_(g, x, 1, z, a, 4, 4, 'staple_bright')
    for z in (3, 26): g.box(17, 1, z, 19, 2, z, 'staple_scrap'); g.box(25, 1, z, 27, 2, z, 'staple_scrap')
    g.mark('miniboss', 22, 1, 14)


@prefab('staple_gate', (73, 62, 41), base=(36, 12, 20))
def staple_gate(g):
    """The biggest staple of the moon. Between its legs a stair goes down."""
    c, z0, G = 36, 20, 12; iron = mix(('staple_iron_plate', 6), ('staple_dark', 3), ('staple_rust', 1)); X, Z = np.meshgrid(np.arange(73), np.arange(41), indexing='ij'); q = np.hypot((X - c) / 36., (Z - z0) / 20.) + .14 * g.noise(X * 1., Z * 1., 9, 5) < .92
    g.put(X[q], np.full(q.sum(), G), Z[q], mix(('moon_dust', 5), ('dust_brick', 2), ('gravel', 1))); [g.put(X[q], np.full(q.sum(), G - k), Z[q], 'moon_core') for k in (1, 2)]; g.where(0, G + 1, 0, 72, 61, 40, lambda A, B, C: np.hypot((A - c) / 36., (C - z0) / 20.) < .92, 'air')
    for s in (-1, 1):   # two legs as thick as houses, bent over at the top
        x = c + s * 23; g.box(x - 5, 0, z0 - 5, x + 5, G + 38, z0 + 5, iron)
        for y in range(G + 6, G + 38, 8): g.walls(x - 6, y, z0 - 6, x + 6, y, z0 + 6, 'staple_bright'); [g.box(x + a * 5, y + 3, z0 + b, x + a * 5, y + 4, z0 + b, 'lit_window') for a in (-1, 1) for b in (-2, 2)]
        g.box(x - 7, G + 1, z0 - 7, x + 7, G + 2, z0 + 7, 'staple_dark'); g.box(x - 5, G + 1, z0 - 5, x + 5, G + 2, z0 + 5, iron)
    g.box(c - 28, G + 38, z0 - 5, c + 28, G + 48, z0 + 5, iron)
    for x in range(c - 24, c + 25, 8): g.walls(x, G + 37, z0 - 6, x, G + 49, z0 + 6, 'staple_bright'); g.set(x, G + 36, z0, LAMP) if abs(x - c) < 16 else None
    g.box(c - 28, G + 49, z0 - 5, c + 28, G + 49, z0 + 5, 'staple_dark')
    # a big sign, the hole with its stair, a rail around it
    g.hollow(c - 5, G, z0 - 5, c + 5, G + 7, z0 + 5, STEEL, floor=STEEL, roof='staple_dark'); g.box(c - 3, G, z0 - 3, c + 3, G, z0 + 3, 'air'); g.box(c - 3, G + 1, z0 + 5, c + 3, G + 5, z0 + 5, 'air'); g.box(c - 3, G + 1, z0 - 5, c + 3, G + 5, z0 - 5, 'air'); g.hip(c - 5, G + 8, z0 - 5, c + 5, z0 + 5, 'office_tile', .5); g.mark('down', c, G + 1, z0)
    for x, z in ((c - 4, z0 + 4), (c + 4, z0 + 4), (c - 4, z0 - 4), (c + 4, z0 - 4)): g.set(x, G + 5, z, LAMP)
    for s in (-1, 1): girder_lamp(g, c + s * 9, G + 1, z0 + 13, 5); girder_lamp(g, c + s * 13, G + 1, z0 - 12, 5); door_staple_(g, c + s * 15, G + 1, z0 + 9, 'x', 4, 4)
    for x, z in ((c - 13, z0 + 14), (c + 12, z0 - 14)): g.crates(x, G + 1, z, 5)
    g.box(c - 5, G, z0 + 9, c + 5, G, z0 + 19, 'dust_brick'); g.box(c - 5, G + 1, z0 + 9, c + 5, G + 15, z0 + 19, 'air'); g.mark('waystation:tunnels', c, G + 1, z0 + 14)


dungeon('tunnels', rooms=(9, 12), floors=(1, 2), depth=-20, outside='staple_gate', wall='moon_core', stairs='staple_bright', zones=['crack'], boss='seamwright')


# === The High Harbour: ships and houses on top of the sea that stands up =================================================
DECK = mix(('spruce_planks', 6), ('oak_planks', 1), ('stripped_spruce_log[axis=x]', 1)); QUAY = mix(('dust_brick', 5), ('smooth_stone', 1), ('calcite', 1)); MAST = 'stripped_spruce_log[axis=y]'
HARBOUR_UP = 25


def quay(g, doors='NESW', ground=QUAY, high=6, wall='dust_brick'):
    """A place on the quay: sea walls with a blue stripe, open sky."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground); g.walls(0, 1, 0, X - 1, high, Z - 1, wall); g.walls(0, 2, 0, X - 1, 2, Z - 1, 'sea_stripes'); g.walls(0, high + 1, 0, X - 1, high + 1, Z - 1, 'dust_brick_slab[type=bottom]')
    for x in range(0, X, 7): [g.box(x, 1, z, x, high + 1, z, 'spruce_log[axis=y]') for z in (0, Z - 1)]
    for z in range(0, Z, 7): [g.box(x, 1, z, x, high + 1, z, 'spruce_log[axis=y]') for x in (0, X - 1)]
    frames(g, doors, 'spruce_log[axis=y]', 'stripped_spruce_log')


def house(g, doors='NESW', wall='light_blue_terracotta', floor=DECK, roof='district_roof', along='x'):
    """The inside of a harbour house, beams and all."""
    shed(g, doors, wall, roof, floor, along); g.replace('white_terracotta', 'spruce_log[axis=y]'); X, _, Z = g.size; g.walls(0, 1, 0, X - 1, 1, Z - 1, 'dust_brick'); frames(g, doors, 'spruce_log[axis=y]', 'stripped_spruce_log')


def pole(g, x, z, h=4): g.box(x, 1, z, x, h, z, 'spruce_fence'); g.set(x, h + 1, z, LAMP)
def bollard(g, x, z): g.set(x, 1, z, 'staple_dark'); g.set(x, 2, z, 'staple_dark_slab[type=bottom]')
def coilrope(g, x, z, h=1): g.where(x - 1, 1, z - 1, x + 1, h, z + 1, lambda X, Y, Z: (X != x) | (Z != z), 'big_rope[axis=y]')


@room('harbour', 'quay_gate', kind='entrance')
def quay_gate(g):
    """Where the ships were tied up. The bell still hangs."""
    quay(g); bollard(g, 2, 2); bollard(g, 12, 2); coilrope(g, 3, 11); g.set(11, 1, 11, 'spruce_fence'); g.set(11, 2, 11, 'spruce_fence'); g.set(11, 3, 11, 'bell[attachment=floor]'); pole(g, 2, 5); pole(g, 12, 9); g.crates(12, 1, 12, 3); foes(g, ('slosh', 5, 4), ('slosh', 10, 8))


@room('harbour', 'fish_market')
def fish_market(g):
    """Four stalls. The fish have gone back to the sea, it is right here."""
    quay(g)
    for x, z, f, c in ((3, 3, 'south', ('light_blue', 'white')), (11, 3, 'south', ('red', 'white')), (3, 11, 'north', ('yellow', 'white')), (11, 11, 'north', ('lime', 'white'))): g.market_stall(x, 1, z, f, c, 'spruce')
    pole(g, 7, 7); foes(g, ('slosh', 7, 4), ('slosh', 5, 7), ('cornerman', 10, 8))


@room('harbour', 'net_store', kind='treasure', doors='NES')
def net_store(g):
    """Nets from wall to wall, floats in all colors."""
    house(g, 'NES', wall='cyan_terracotta', along='z')
    for z in (3, 6, 9, 12): g.box(1, 4, z, 4, 4, z, 'chain[axis=x]'); g.box(1, 2, z, 3, 3, z, 'iron_bars'); g.set(2, 1, z, ('red_wool', 'yellow_wool', 'white_wool', 'orange_wool')[z // 3 - 1])
    g.set(13, 1, 4, 'loom'); coilrope(g, 11, 11, 2); chest(g, 13, 2, 'west'); chest(g, 5, 1, 'south'); chest(g, 5, 13, 'north'); foes(g, ('slosh', 7, 5), ('cornerman', 8, 10))


@room('harbour', 'ship_deck', cells=(2, 1), tall=True)
def ship_deck(g):
    """The deck of a ship that lies on top of the sea. One goes from board to board."""
    quay(g, ground='standing_water', high=4, wall='spruce_planks'); half = lambda X: 5.6 * np.sin(np.pi * np.clip(.12 + (X - 1) / 27. * .8, 0, 1)) ** .5
    g.where(1, 0, 1, 28, 0, 13, lambda X, Y, Z: abs(Z - 7) <= half(X), DECK); g.box(1, 0, 6, 28, 0, 8, DECK); [g.box(a, 0, z0, a + 2, 0, z1, DECK) for a in (6, 21) for z0, z1 in ((1, 7), (7, 13))]
    for x in (10, 19): g.box(x, 1, 7, x, 15, 7, MAST); g.box(x, 12, 3, x, 12, 11, 'stripped_spruce_log[axis=z]'); g.where(x, 7, 3, x, 11, 11, lambda X, Y, Z: abs(Z - 7) < 4.5, 'white_wool'); g.box(x, 9, 3, x, 9, 11, 'yellow_wool'); g.set(x, 15, 7, LAMP); g.set(x, 5, 8, LAMP); g.set(x, 6, 8, 'chain'); g.box(x, 7, 8, x, 7, 8, 'white_wool')
    g.box(13, 1, 5, 16, 1, 6, 'spruce_slab[type=top]'); g.set(14, 1, 9, 'barrel[facing=up]'); g.set(15, 1, 10, 'barrel[facing=up]'); bollard(g, 25, 4); chest(g, 26, 10, 'west'); foes(g, ('slosh', 7, 6), ('cornerman', 14, 7), ('slosh', 22, 8), ('slosh', 12, 10))


@room('harbour', 'boat_yard', cells=(2, 1))
def boat_yard(g):
    """A new boat, only its ribs are done."""
    quay(g, ground=DECK); g.box(5, 1, 7, 24, 1, 7, 'stripped_oak_log[axis=x]'); g.box(6, 1, 7, 8, 1, 7, 'air'); g.box(21, 1, 7, 23, 1, 7, 'air')
    for x in (5, 9, 12, 15, 18, 20, 24):
        r = 3 if 9 <= x <= 20 else 2
        for s in (-1, 1): g.set(x, 1, 7 + s, 'stripped_oak_log[axis=z]'); g.set(x, 2, 7 + s * r, 'stripped_oak_log[axis=y]'); g.set(x, 3, 7 + s * r, 'stripped_oak_log[axis=y]'); r == 3 and g.set(x, 1, 7 + s * 2, 'stripped_oak_log[axis=z]')
    g.crates(3, 1, 3, 4, 'oak_planks'); g.set(26, 1, 2, 'stonecutter[facing=south]'); g.set(27, 1, 2, 'crafting_table'); pole(g, 14, 1); pole(g, 15, 13); pole(g, 2, 12); pole(g, 27, 11); chest(g, 1, 13, 'east'); foes(g, ('cornerman', 7, 4), ('slosh', 14, 11), ('slosh', 22, 4), ('cornerman', 22, 11))


@room('harbour', 'glass_floor')
def glass_floor(g):
    """The floor is the sea itself. One sees down to the beach."""
    quay(g, ground='standing_water'); g.walls(1, 0, 1, 13, 0, 13, DECK); [g.box(a, 0, b, c, 0, d, DECK) for a, b, c, d in ((6, 1, 8, 3), (6, 11, 8, 13), (1, 6, 3, 8), (11, 6, 13, 8))]; pole(g, 2, 2); pole(g, 12, 12); bollard(g, 12, 2); foes(g, ('slosh', 5, 5), ('slosh', 9, 9), ('slosh', 5, 10), ('slosh', 10, 5))


@room('harbour', 'light_tower', tall=True, kind='treasure')
def light_tower(g):
    """The lamp of the harbour burns on top of a round stair."""
    quay(g); c = 7; g.cone(c, 1, c, 4.4, 10, 'white_terracotta', 3.6); [g.cyl(c, y, c, 4.4 - y * .08, 2, 'red_terracotta') for y in (3, 7)]; g.cyl(c, 1, c, 3, 10, 'air'); [g.box(*b, 'air') for b in ((6, 1, 2, 8, 3, 4), (6, 1, 10, 8, 3, 12), (2, 1, 6, 4, 3, 8), (10, 1, 6, 12, 3, 8))]
    g.disc(c, 10, c, 4.6, 'spruce_planks'); g.spiral(c, 1, c, 2, 9, 'spruce_planks', 'spruce_log[axis=y]'); g.ring(c, 11, c, 4, 'spruce_fence'); g.box(c, 11, c, c, 13, c, LAMP); [g.box(c + a, 11, c + b, c + a, 13, c + b, 'staple_dark') for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3))]; g.disc(c, 14, c, 4, 'red_terracotta'); g.disc(c, 15, c, 2, 'red_terracotta')
    g.set(c + 3, 3, c + 2, LAMP); chest(g, 1, 1, 'south'); chest(g, 13, 13, 'north'); chest(g, c - 3, c - 2, 'south', 11); foes(g, ('cornerman', 3, 12), ('slosh', 12, 3))


@room('harbour', 'harbour_office', kind='treasure', doors='SW')
def harbour_office(g):
    """A desk, a map and three hundred drawers."""
    house(g, 'SW', wall='filing_drawer', floor='office_tile'); g.table(8, 1, 5, 3, 1, 'spruce'); g.set(9, 2, 5, 'lantern'); g.box(5, 2, 0, 9, 3, 0, 'light_blue_concrete'); g.set(7, 3, 0, 'green_concrete'); g.shelf(13, 1, 4, 4, 3, 'west', 'filing_drawer'); g.shelf(13, 1, 9, 4, 3, 'west', 'filing_drawer'); g.rug(4, 1, 7, 10, 11, 'blue', 'light_blue')
    g.set(1, 1, 1, 'cartography_table'); chest(g, 12, 13, 'north'); chest(g, 3, 1, 'south'); chest(g, 11, 1, 'south'); foes(g, ('cornerman', 6, 7), ('cornerman', 9, 10))


@room('harbour', 'sailors_inn', kind='rest')
def sailors_inn(g):
    """Hammocks, a stove, and soup for whoever comes in."""
    house(g, wall='orange_terracotta'); [g.bed(x, 1, 12, 'north', c, side=False) for x, c in ((1, 'light_blue'), (3, 'white'), (11, 'light_blue'), (13, 'white'))]; g.table(3, 1, 4, 2, 1, 'spruce'); g.table(10, 1, 4, 2, 1, 'spruce'); g.set(1, 1, 1, 'farmersdelight:stove[facing=south,lit=true]'); g.set(1, 2, 1, 'farmersdelight:cooking_pot[facing=south]'); g.set(2, 1, 1, 'crafting_table')
    g.barrels(12, 1, 2, 3); g.rug(5, 1, 6, 9, 9, 'blue', 'white'); chest(g, 13, 5, 'west')


@room('harbour', 'rope_yard', cells=(1, 2))
def rope_yard(g):
    """Ropes as thick as a leg, rolled up like snails."""
    quay(g, ground=DECK)
    for x, z, h in ((4, 4, 3), (11, 10, 2), (3, 13, 2), (11, 17, 3), (4, 20, 2), (10, 26, 2)): coilrope(g, x, z, h)
    for z in (9, 18): g.box(2, 5, z, 12, 5, z, 'big_rope[axis=x]'); [g.box(x, 1, z, x, 5, z, 'spruce_fence') for x in (2, 12)]; g.set(7, 5, z, LAMP)
    pole(g, 12, 4); pole(g, 2, 26); chest(g, 1, 16, 'east'); foes(g, ('slosh', 7, 5), ('cornerman', 6, 12), ('slosh', 8, 20), ('cornerman', 5, 25))


@room('harbour', 'salt_store', kind='treasure', doors='NE')
def salt_store(g):
    """White heaps up to the roof, and a shovel."""
    house(g, 'NE', wall='calcite'); [g.sphere(x, 0, z, r, 'calcite', squash=1.1) for x, z, r in ((3, 10, 3), (9, 12, 2), (2, 4, 2))]; g.box(0, 0, 0, 14, 0, 14, DECK)
    chest(g, 6, 10, 'north'); chest(g, 1, 1, 'south'); chest(g, 13, 13, 'west'); foes(g, ('slosh', 8, 6), ('cornerman', 11, 9))


@room('harbour', 'crane_dock')
def crane_dock(g):
    """A small crane and what it was lifting last: a bath tub."""
    quay(g); g.box(3, 1, 3, 4, 1, 4, 'staple_dark'); g.box(3, 2, 3, 3, 6, 3, 'girder[axis=y]'); g.line((3, 7, 3), (10, 7, 10), 'girder[axis=x]'); g.box(10, 4, 10, 10, 6, 10, 'chain'); g.box(9, 2, 10, 11, 3, 10, 'white_concrete'); g.set(10, 3, 10, 'water_cauldron[level=3]'); g.crates(11, 1, 3, 5); g.crates(3, 1, 11, 4); pole(g, 12, 6); foes(g, ('slosh', 7, 5), ('slosh', 6, 9), ('cornerman', 11, 7))


@room('harbour', 'wet_street', cells=(1, 2), kind='trap')
def wet_street(g):
    """A narrow street between two rows of houses. The boards are wet, one slides, and drawers fall from above."""
    quay(g, ground='wet_boards')
    for x0, x1, zs in ((1, 3, (1, 10, 25)), (11, 13, (1, 10, 25))):
        for k, z in enumerate(zs): e = (5, 19, 28)[k]; g.box(x0, 1, z, x1, 6, e, ('light_blue_terracotta', 'yellow_terracotta', 'orange_terracotta')[(k + x0) % 3]); fx = x1 if x0 == 1 else x0; [g.box(fx, 2, q, fx, 3, q, 'lit_window') for q in range(z + 1, e, 3)]; g.box(x0, 7, z, x1, 7, e, 'district_roof_slab[type=bottom]')
    g.box(4, 1, 13, 4, 1, 14, 'barrel[facing=up]'); [g.box(4, 6, z, 10, 6, z, 'chain[axis=x]') for z in (4, 14, 26)]; [g.set(7, 5, z, LAMP) for z in (4, 14, 26)]; chest(g, 10, 14, 'west'); foes(g, ('cornerman', 6, 7), ('cornerman', 8, 16), ('cornerman', 7, 24))


@room('harbour', 'anchor_store')
def anchor_store(g):
    """Old anchors, each higher than a man."""
    quay(g, ground=DECK)
    for x, z in ((3, 4), (11, 4), (3, 11), (11, 11)): g.box(x, 1, z, x, 5, z, 'staple_dark'); g.box(x - 1, 5, z, x + 1, 5, z, 'staple_dark'); g.box(x - 2, 1, z, x + 2, 1, z, 'staple_dark'); [g.set(x + a, 2, z, 'staple_dark') for a in (-2, 2)]
    pole(g, 7, 7); foes(g, ('slosh', 7, 4), ('slosh', 4, 7), ('slosh', 10, 8))


@room('harbour', 'whale_basin', cells=(3, 3), kind='miniboss', tall=True)
def whale_basin(g):
    """A wide round basin on top of the sea. She swims over it, and four broken chains hang in the water."""
    quay(g, ground=QUAY, high=8); c = 22; g.where(1, 0, 1, 43, 0, 43, lambda X, Y, Z: np.hypot(X - c, Z - c) < 18.4, DECK); g.where(1, 0, 1, 43, 0, 43, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 17) & (np.minimum(abs(X - c), abs(Z - c)) > 2.5) & (np.hypot(X - c, Z - c) > 6), 'standing_water')
    for a in range(0, 360, 45): x, z = round(c + 19.5 * math.cos(math.radians(a + 22))), round(c + 19.5 * math.sin(math.radians(a + 22))); g.box(x, 1, z, x, 9, z, MAST); g.set(x, 10, z, LAMP); g.set(x, 5, z + (1 if z < c else -1), LAMP)
    for x, z in ((3, 3), (41, 3), (3, 41), (41, 41)): g.box(x - 1, 1, z - 1, x + 1, 12, z + 1, 'dust_brick'); g.box(x - 1, 13, z - 1, x + 1, 13, z + 1, LAMP); g.box(x - 1, 14, z - 1, x + 1, 14, z + 1, 'district_roof')
    for x, z in ((12, 3), (32, 41), (3, 32), (41, 12)): g.crates(x, 1, z, 3)
    g.mark('miniboss', c, 1, c)


@prefab('sea_block', (15, 34, 15), base=(7, 34, 7))
def sea_block(g):
    """What carries the harbour: the sea, standing up. Water inside, a skin outside that nobody can break."""
    g.box(0, 0, 0, 14, 33, 14, 'standing_water'); g.box(1, 1, 1, 13, 32, 13, 'water'); g.box(0, 33, 0, 14, 33, 14, 'standing_water')


@prefab('harbour_climb', (91, 62, 50), base=(45, 8, 0))
def harbour_climb(g):
    """The sea stands up like a wall. Three ships hang in it, one above the other, and the harbour lies on top."""
    c, G, T = 45, 8, 8 + HARBOUR_UP; wave = lambda X, Y: 4 + 2.2 * np.sin(X / 7. + Y / 9.) + 1.6 * np.sin(X / 3.3 - Y / 5.)
    g.where(0, 1, 0, 90, T, 14, lambda X, Y, Z: Z < wave(X, Y) + 3 - np.maximum(0, abs(X - c) - 36) * .9, 'standing_water'); g.where(0, 2, 0, 90, T - 1, 14, lambda X, Y, Z: (Z < wave(X, Y) + 1.4 - np.maximum(0, abs(X - c) - 36) * .9) & (abs(X - c) < 43), 'water'); g.box(0, T, 0, 90, T, 0, 'standing_water')
    X, Z = np.meshgrid(np.arange(91), np.arange(50), indexing='ij'); beach = (np.hypot((X - c) / 45., Z / 48.) + .1 * g.noise(X * 1., Z * 1., 8, 2) < .96) & (Z > 3); lo = (beach & (g.a[:, G, :] == 0)); g.put(X[lo], np.full(lo.sum(), G), Z[lo], mix(('pale_sand', 6), ('gravel', 1))); [g.put(X[lo], np.full(lo.sum(), G - k), Z[lo], 'moon_core') for k in (1, 2, 3)]; g.where(0, G + 1, 14, 90, 61, 49, lambda A, B, C: np.hypot((A - c) / 45., C / 48.) < .93, 'air')
    # surf: a strip of open water at the foot, one may fish here
    g.where(4, G, 6, 86, G, 14, lambda A, B, C: (g.a[4:87, G:G + 1, 6:15] != g.id('standing_water')) & (C < wave(A, G) + 6.5), 'water'); g.where(4, G - 1, 6, 86, G - 1, 15, lambda A, B, C: (g.a[4:87, G - 1:G, 6:16] != g.id('standing_water')), 'clay')
    # the ships: decks 8 and 16 blocks over the beach, the pier 25: each one a jump with Moon Springs higher
    for x, y, L, s, sail in ((c + 4, G + 5, 28, 1, 'white_wool'), (c + 1, G + 13, 26, -1, 'light_blue_wool')):
        g.box(min(x, x + s * L) - 1, y + 5, 7, max(x, x + s * L) + 1, y + 24, 20, 'air'); boat(upright(g, x, y, 13, s), L, sail, 'spruce_planks', 'yellow_wool')
    # the last step: a wooden pier before the door of the harbour, held by poles
    g.box(c - 9, T, 0, c + 9, T, 13, DECK); g.box(c - 9, T + 1, 0, c + 9, T + 8, 13, 'air'); g.railing([(c - 4, T + 1, 13), (c + 9, T + 1, 13), (c + 9, T + 1, 1)], 'spruce_fence')
    for x in (c - 9, c + 9): g.box(x, T + 1, 13, x, T + 4, 13, 'spruce_log[axis=y]'); g.set(x, T + 5, 13, LAMP); g.box(x, T + 1, 1, x, T + 9, 1, 'spruce_log[axis=y]'); g.set(x, T + 10, 1, LAMP)
    # what one sees from far away: houses and masts on the edge
    for x0, h, w in ((c - 32, 9, 'light_blue_terracotta'), (c - 22, 6, 'yellow_terracotta'), (c + 14, 7, 'orange_terracotta'), (c + 25, 10, 'light_blue_terracotta')): g.box(x0, T, 0, x0 + 8, T, 7, 'spruce_planks'); g.hollow(x0, T, 0, x0 + 8, T + h, 7, w, floor='spruce_planks'); g.hip(x0, T + h + 1, 0, x0 + 8, 7, 'district_roof'); [g.box(x, y, 7, x, y + 1, 7, 'lit_window') for x in (x0 + 2, x0 + 6) for y in range(T + 2, T + h - 1, 4)]
    g.box(c + 38, T, 1, c + 42, T, 5, 'dust_brick'); g.cone(c + 40, T + 1, 3, 2.4, 14, 'white_terracotta', 1.6); [g.cyl(c + 40, T + y, 3, 2.2, 3, 'red_terracotta') for y in (4, 10)]; g.box(c + 39, T + 15, 2, c + 41, T + 17, 4, LAMP); g.box(c + 38, T + 18, 1, c + 42, T + 18, 5, 'red_terracotta')
    for s in (-1, 1): girder_lamp(g, c + s * 12, G + 1, 30, 5); girder_lamp(g, c + s * 26, G + 1, 24, 5)
    g.box(c - 28, G, 28, c - 20, G, 36, 'spruce_planks'); g.box(c - 28, G + 1, 28, c - 20, G + 14, 36, 'air'); g.mark('waystation:harbour', c - 24, G + 1, 32); g.mark('door', c, T + 1, 0); g.mark('own:jump', c + 12, G + 1, 24)


dungeon('harbour', rooms=(9, 12), floors=(1, 1), depth=HARBOUR_UP, outside='harbour_climb', under='sea_block', wall='spruce_planks', stairs=None, zones=['standing_sea'], boss='fathom')
