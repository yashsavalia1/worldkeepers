"""The rooms of the Boar Farm, the Giant's Skull and the Compost Pit, and what stands over them."""
import math
import numpy as np
from wk import *
from rooms import *
from bone_orchard_builds import AMBER, AUTUMN, BONES, LAMP, LOAM, OLD, ROAD, TURF, WALL, bone_tree_at, cloud, hang, head, land, limb, medlar_at, tall_tree_at, teeth

POST = 'long_bone'


def sides(g, doors):
    X, _, Z = g.size; return doors.split() if any(c.isdigit() for c in doors) else [s + str(i) for s in doors for i in range((X if s in 'NS' else Z) // 15)]


def frames(g, doors, post=POST, beam='ribwood_log[axis=@]', lamp=LAMP, high=0):
    """Two posts, a beam and a lamp around every place where a door may come."""
    X, _, Z = g.size
    for s in sides(g, doors):
        a, i = s[0], int(s[1:]) * 15; ns = a in 'NS'; q = 0 if a in 'NW' else (Z if ns else X) - 1; b = beam.replace('@', 'x' if ns else 'z')
        at = (lambda u, v: (i + u, high + v, q)) if ns else (lambda u, v: (q, high + v, i + u))
        for u in (5, 9):
            for v in range(1, 5): g.set(*at(u, v), post)
        for u in range(5, 10): g.set(*at(u, 5), b)
        for u in (6, 7, 8): g.set(*at(u, 4), b)
        if lamp: g.set(*at(7, 5), lamp)


def foes(g, *at):
    for name, x, z, *y in at: g.mark(x, y[0] if y else 1, z, f'foe:{name}')


def chest(g, x, z, facing='south', y=1): g.set(x, y, z, f'chest[facing={facing}]'); g.mark(x, y, z, 'chest')


def post(g, x, z, h=3, y=1): g.box(x, y, z, x, y + h - 1, z, 'ribwood_wall'); g.set(x, y + h, z, LAMP)


# === The Boar Farm: high walls of bone under the open sky, mud, pumpkins and barns =====================================
MUD = mix(('packed_mud', 4), ('black_loam', 3), ('coarse_dirt', 3), ('mud', 1))
FIELD = mix(('black_loam', 5), ('coarse_dirt', 2), ('rooted_dirt', 1))
GRASS = mix(('grass_block', 6), ('coarse_dirt', 2), ('moss_block', 1), ('podzol', 1))
FENCE = 'spruce_fence'


def yard(g, doors='NESW', ground=MUD, high=6):
    """A yard inside a wall of bones, higher than anybody jumps. Ribs lean over it."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground)
    for x in range(X):
        for z in range(Z):
            if x in (0, X - 1) or z in (0, Z - 1): h = high - (x * 5 + z * 11) % 7 // 5; g.box(x, 0, z, x, h, z, OLD); (x * 3 + z * 7) % 3 == 0 and g.set(x, h + 1, z, 'weathered_bone_wall')
    for x in range(0, X, 15):
        for a in (2, 12):
            for q, d in ((0, 1), (Z - 1, -1)): limb(g, [(x + a, high - 2, q), (x + a, high, q + d), (x + a, high + 1, q + 3 * d)], [.7, .6, .4], OLD)
    frames(g, doors)


def barn(g, doors='NESW', wall='ribwood', roof='leaf_thatch', ground='ribwood', along='x'):
    """A low barn. The roof climbs half a block for every step and stays inside the room."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground); g.walls(0, 1, 0, X - 1, 4, Z - 1, wall); g.walls(0, 1, 0, X - 1, 1, Z - 1, OLD)
    for x in range(0, X, 7): [g.box(x, 1, z, x, 4, z, POST) for z in (0, Z - 1)]
    for z in range(0, Z, 7): [g.box(x, 1, z, x, 4, z, POST) for x in (0, X - 1)]
    W, L = (Z, X) if along == 'x' else (X, Z); put = (lambda a, y, b, m: g.set(b, y, a, m)) if along == 'x' else (lambda a, y, b, m: g.set(a, y, b, m))
    for a in range(W):
        t = min(a, W - 1 - a, 5); y = 5 + t // 2
        for b in range(L): put(a, y, b, f"{roof}_slab[type={'top' if t % 2 else 'bottom'}]")
        for b in (0, L - 1): [put(a, j, b, wall) for j in range(5, y)]
    for b in range(0, L, 7):
        for a in range(1, W - 1): put(a, 5 if min(a, W - 1 - a) > 1 else 4, b, f"ribwood_log[axis={'z' if along == 'x' else 'x'}]")
        if 0 < b < L - 1: put(W // 2, 4, b, LAMP)
    frames(g, doors)


def rail(g, x0, z0, x1, z1): g.box(x0, 1, z0, x1, 1, z1, FENCE)


def pumpkins(g, *at):
    """(x, z) a small one, (x, z, 2) a heap."""
    for x, z, *n in at:
        g.set(x, 1, z, 'pumpkin')
        if n: g.set(x + 1, 1, z, 'pumpkin'); g.set(x, 1, z + 1, 'pumpkin'); g.set(x, 2, z, 'pumpkin')


def big_pumpkin(g, x, y, z, r, inside='air'):
    """As big as a house, with ribs, a stalk and leaves."""
    k = lambda X, Y, Z: np.hypot(np.hypot(X - x, Z - z) * (1 + .07 * np.cos(np.arctan2(Z - z, X - x) * 9)), (Y - y - r * .45) * 1.32)
    b = (x - r - 1, y, z - r - 1, x + r + 1, y + 2 * r, z + r + 1); g.where(*b, lambda X, Y, Z: k(X, Y, Z) <= r, mix(('orange_terracotta', 5), ('orange_wool', 3), ('pumpkin', 2))); g.where(*b, lambda X, Y, Z: (k(X, Y, Z) <= r) & (abs(np.sin(np.arctan2(Z - z, X - x) * 4.5)) < .22), 'orange_concrete')
    if inside: g.where(b[0], y + 1, b[2], *b[3:], lambda X, Y, Z: k(X, Y, Z) <= r - 1.6, inside)
    top = y + round(r * 1.18); limb(g, [(x, top, z), (x + 1, top + 2, z), (x + 3, top + 3, z + 1)], [1.3, .9, .6], 'ribwood_log')


def scarecrow(g, x, z, face='south', coat='red'):
    g.box(x, 1, z, x, 2, z, FENCE); g.set(x, 3, z, 'hay_block'); [g.set(x + d, 3, z, f'{coat}_wool') for d in (-1, 1)]; g.set(x, 4, z, f'carved_pumpkin[facing={face}]')


@room('boar_farm', 'farm_gate', kind='entrance')
def farm_gate(g):
    """Where the carts stood in autumn. One of them never left."""
    yard(g); g.disc(7, 0, 7, 3, ROAD); g.box(6, 0, 0, 8, 0, 14, ROAD); [post(g, x, z) for x, z in ((3, 3), (11, 3), (3, 11), (11, 11))]
    g.box(1, 1, 1, 3, 1, 1, 'hay_block'); g.set(1, 2, 1, 'hay_block'); pumpkins(g, (12, 1, 2), (1, 12), (2, 13)); g.set(12, 1, 12, 'barrel[facing=up]'); foes(g, ('pickbone', 5, 11), ('root_boar', 10, 5))


@room('boar_farm', 'pumpkin_rows')
def pumpkin_rows(g):
    """Four rows, and something has eaten a bite out of every second one."""
    yard(g, ground=FIELD)
    for z in (2, 4, 10, 12):
        g.box(2, 0, z, 12, 0, z, 'farmland[moisture=7]'); [g.set(x, 1, z, ('pumpkin', 'pumpkin_stem[age=7]', 'carved_pumpkin[facing=south]', 'pumpkin_stem[age=5]')[(x + z) % 4]) for x in range(2, 13) if x not in (6, 7, 8)]
    [post(g, x, 7, 2) for x in (4, 10)]; foes(g, ('root_boar', 7, 4), ('root_boar', 7, 10), ('pickbone', 11, 7))


@room('boar_farm', 'boar_barn', cells=(2, 1))
def boar_barn(g):
    """Six stalls with straw. The owners are at home."""
    barn(g, wall='red_terracotta', ground=mix(('ribwood', 4), ('hay_block', 1)))
    for z0, z1, zf in ((1, 3, 4), (11, 13, 10)):
        for x in (4, 11, 18, 25): rail(g, x, z0, x, z1); g.box(x, 1, zf, x, 2, zf, POST); g.set(x, 3, zf, LAMP)
        for x in (2, 13, 16, 27): g.set(x, 1, z0 if z0 == 1 else z1, 'hay_block'); g.set(x + 1, 1, z0 if z0 == 1 else z1, 'composter[level=6]')
        for x in range(1, 29): x not in (4, 11, 18, 25) and g.box(x, 0, z0, x, 0, z1, 'hay_block') if (x + z0) % 3 else None
    g.box(14, 1, 7, 15, 1, 7, 'water_cauldron[level=3]'); foes(g, ('root_boar', 13, 3), ('root_boar', 16, 12), ('root_boar', 26, 3), ('pickbone', 9, 7), ('pickbone', 21, 7))


@room('boar_farm', 'seed_store', kind='treasure', doors='NSE')
def seed_store(g):
    """Sacks up to the ceiling. The seeds are as big as a plate."""
    barn(g, 'NSE', wall='white_terracotta', roof='bone_shingle', along='z')
    for z, h in ((1, 3), (3, 2), (5, 3), (9, 3), (11, 2), (13, 3)): g.box(1, 1, z, 2, h, z, mix(('light_gray_wool', 3), ('brown_wool', 1))); g.set(3, 1, z, 'light_gray_wool') if h == 3 else g.set(1, h + 1, z, 'pumpkin')
    g.shelf(11, 1, 1, 3, 3, 'south', 'barrel[facing=south]'); g.table(9, 1, 12, 2, 1, 'ribwood', chairs=False, set_=False); g.set(9, 2, 12, 'candle[candles=3,lit=true]'); chest(g, 4, 7, 'east'); chest(g, 12, 12, 'west'); foes(g, ('pickbone', 7, 4), ('pickbone', 8, 10))


@room('boar_farm', 'spade_shed', kind='treasure', doors='NW')
def spade_shed(g):
    """One spade for every year. The old ones were better."""
    barn(g, 'NW', wall='ribwood', roof='bone_shingle', ground='marl_brick')
    for z in (2, 4, 10, 12): g.box(13, 2, z, 13, 3, z, 'ribwood_wall'); g.set(13, 1, z, 'iron_block' if z % 4 else 'giantiron_block'); g.set(13, 4, z, 'ribwood_wall')
    for x in (3, 11): g.box(x, 2, 13, x, 3, 13, 'ribwood_wall'); g.set(x, 1, 13, 'giantiron_block_slab[type=top]')
    g.set(5, 1, 13, 'grindstone[face=floor,facing=north]'); g.set(7, 1, 13, 'smithing_table'); g.set(9, 1, 13, 'anvil[facing=east]'); g.set(12, 1, 1, 'barrel[facing=up]'); chest(g, 12, 7, 'west'); chest(g, 2, 12, 'east'); foes(g, ('root_boar', 6, 7), ('pickbone', 9, 10))


@room('boar_farm', 'mud_bath', kind='trap')
def mud_bath(g):
    """The best bath on the farm. One sinks in a little and gets slow, the boars do not mind."""
    yard(g); g.where(1, 0, 1, 13, 0, 13, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < 5 + g.noise(X * 1. + 0 * Z, Z * 1. + 0 * X, 4), 'deep_mud')
    for x, z in ((3, 7), (7, 7), (11, 7), (7, 4), (7, 10)): g.set(x, 0, z, 'ribwood')
    [post(g, x, z, 2) for x, z in ((1, 1), (13, 13), (13, 1))]; chest(g, 1, 13, 'east'); foes(g, ('root_boar', 5, 5), ('root_boar', 9, 9))


@room('boar_farm', 'scarecrows')
def scarecrows(g):
    """Four scarecrows stand in the wheat. The crows sit on them."""
    yard(g, ground=FIELD); g.where(1, 0, 1, 13, 0, 13, lambda X, Y, Z: (abs(X - 7) > 1) & (abs(Z - 7) > 1), 'farmland[moisture=7]'); g.where(1, 1, 1, 13, 1, 13, lambda X, Y, Z: (abs(X - 7) > 1) & (abs(Z - 7) > 1), mix(('wheat[age=7]', 4), ('wheat[age=5]', 1)))
    for x, z, f, c in ((4, 4, 'south', 'red'), (10, 4, 'south', 'blue'), (4, 10, 'north', 'orange'), (10, 10, 'north', 'purple')): scarecrow(g, x, z, f, c)
    [post(g, x, z, 2) for x, z in ((2, 7), (12, 7))]; foes(g, ('pickbone', 7, 3), ('pickbone', 7, 11), ('pickbone', 3, 7))


@room('boar_farm', 'hollow_pumpkin', cells=(2, 2), tall=True)
def hollow_pumpkin(g):
    """The biggest pumpkin of the farm. Somebody has cut a door into it."""
    yard(g, ground=GRASS); big_pumpkin(g, 14, 0, 14, 9); g.box(13, 1, 19, 15, 3, 24, 'air'); g.box(13, 1, 4, 15, 3, 9, 'air'); g.disc(14, 0, 14, 7, 'orange_terracotta'); g.box(13, 0, 1, 15, 0, 28, ROAD)
    hang(g, 14, 9, 14, 4); chest(g, 9, 14, 'east'); chest(g, 19, 14, 'west'); g.set(10, 1, 11, 'barrel[facing=up]'); g.set(18, 1, 17, 'melon')
    for x, z in ((3, 3), (25, 3), (3, 25), (25, 25)): post(g, x, z, 4)
    pumpkins(g, (4, 20, 2), (23, 5, 2), (25, 20), (3, 9)); scarecrow(g, 24, 11, 'west', 'green'); foes(g, ('root_boar', 5, 14), ('root_boar', 24, 16), ('pickbone', 14, 26), ('pickbone', 14, 16), ('root_boar', 8, 25))


@room('boar_farm', 'farmhouse', kind='rest')
def farmhouse(g):
    """Barney's old kitchen. The soup has been on the stove since the boars came."""
    barn(g, wall='white_terracotta', ground='ribwood'); g.bed(2, 1, 2, 'south', 'orange', side=False); g.set(4, 1, 1, 'barrel[facing=up]'); g.set(4, 2, 1, 'candle[candles=3,lit=true]'); g.box(10, 1, 1, 13, 3, 1, 'bricks'); g.set(11, 1, 2, 'farmersdelight:stove[facing=south,lit=true]'); g.set(11, 2, 2, 'farmersdelight:cooking_pot[facing=south]'); g.set(12, 1, 2, 'farmersdelight:stove[facing=south,lit=true]'); g.set(13, 1, 2, 'water_cauldron[level=3]')
    g.table(3, 1, 11, 3, 1, 'ribwood'); g.rug(5, 1, 6, 9, 9, 'orange', 'brown'); g.shelf(13, 1, 11, 3, 3, 'west', 'barrel[facing=west]'); chest(g, 11, 13, 'north')


@room('boar_farm', 'trough_yard')
def trough_yard(g):
    """Two long troughs, a well, and a queue."""
    yard(g)
    for x in (3, 11): g.box(x, 1, 2, x, 1, 4, 'water_cauldron[level=3]'); g.box(x, 1, 10, x, 1, 12, 'hay_block')
    g.box(6, 1, 6, 8, 1, 8, WALL); g.set(7, 1, 7, 'water'); [g.box(x, 2, 7, x, 4, 7, FENCE) for x in (6, 8)]; g.box(5, 5, 6, 9, 5, 8, 'leaf_thatch_slab[type=bottom]'); g.set(7, 4, 7, LAMP); foes(g, ('root_boar', 5, 4), ('root_boar', 9, 11), ('pickbone', 12, 7))


@room('boar_farm', 'hay_loft', cells=(1, 2), kind='treasure')
def hay_loft(g):
    """Hay to the rafters, and something hidden behind it."""
    barn(g, wall='red_terracotta', along='z', ground=mix(('ribwood', 4), ('hay_block', 1)))
    for x0, z0, x1, z1, h in ((1, 1, 3, 4, 3), (11, 1, 13, 3, 2), (1, 11, 3, 13, 2), (11, 10, 13, 13, 3), (1, 17, 2, 19, 3), (11, 16, 13, 18, 2), (1, 25, 3, 28, 2), (12, 25, 13, 28, 3)): g.box(x0, 1, z0, x1, h, z1, 'hay_block')
    chest(g, 13, 14, 'west'); chest(g, 4, 28, 'north'); pumpkins(g, (1, 14), (12, 21)); foes(g, ('root_boar', 7, 9), ('root_boar', 7, 18), ('pickbone', 8, 25))


@room('boar_farm', 'boar_run', cells=(2, 1), kind='trap')
def boar_run(g):
    """The boars race here in the evening. Niches in the walls are for whoever does not race."""
    yard(g); g.box(1, 1, 4, 28, 3, 4, BONES); g.box(1, 1, 10, 28, 3, 10, BONES); g.box(1, 0, 5, 28, 0, 9, MUD)
    for x in (7, 22): g.box(x - 1, 1, 1, x + 1, 3, 13, 'air'); g.box(x - 1, 0, 1, x + 1, 0, 13, ROAD)
    for x in (3, 13, 17, 26): g.box(x, 1, 4, x, 3, 4, 'air'); g.box(x, 1, 10, x, 3, 10, 'air')
    for x in (10, 14, 18): g.set(x, 4, 4, LAMP); g.set(x, 4, 10, LAMP)
    chest(g, 14, 2, 'south'); foes(g, ('root_boar', 3, 7), ('root_boar', 26, 7), ('root_boar', 14, 7))


@room('boar_farm', 'magpie_tree')
def magpie_tree(g):
    """The Pickbones sit in the old tree and look for something that shines."""
    yard(g, ground=GRASS); limb(g, [(7, 0, 7), (7, 4, 7), (8, 7, 7)], [1.6, 1.1, .7], OLD); [limb(g, [(7, 4, 7), (7 + a, 6, 7 + b)], [.8, .5], POST) for a, b in ((4, 2), (-4, 1), (1, -4), (-2, 4))]
    for a, b in ((4, 2), (-4, 1), (1, -4)): g.where(7 + a - 2, 6, 7 + b - 2, 7 + a + 2, 7, 7 + b + 2, lambda X, Y, Z: (np.hypot(X - 7 - a, Z - 7 - b) < 2.3) & (np.hypot(X - 7 - a, Z - 7 - b) > (Y - 6) * 1.4), 'hay_block')
    [g.set(x, 1, z, m) for x, z, m in ((3, 4, 'gold_block'), (11, 10, 'bell[attachment=floor]'), (10, 3, 'copper_block'))]; [post(g, x, z, 2) for x, z in ((2, 2), (12, 12), (12, 2))]; foes(g, ('pickbone', 4, 7), ('pickbone', 10, 6), ('pickbone', 7, 11), ('pickbone', 4, 11))


@room('boar_farm', 'queens_yard', cells=(3, 3), kind='miniboss', tall=True)
def queens_yard(g):
    """Walls on all sides and four thick bones in the middle: plenty of things to run into."""
    yard(g, ground=mix(('packed_mud', 4), ('black_loam', 4), ('coarse_dirt', 3)), high=9)
    for x, z in ((14, 14), (30, 14), (14, 30), (30, 30)): limb(g, [(x, 0, z), (x, 5, z), (x, 8, z)], [2.1, 1.4, 1.9], OLD); g.set(x, 10, z, LAMP)
    for a in range(12): x, z = 22 + 20 * math.cos(a * .5236 + .26), 22 + 20 * math.sin(a * .5236 + .26); limb(g, [(x, 8, z), (22 + (x - 22) * .86, 13, 22 + (z - 22) * .86), (22 + (x - 22) * .66, 15, 22 + (z - 22) * .66)], [1.2, .9, .5], OLD); hang(g, 22 + (x - 22) * .8, 11, 22 + (z - 22) * .8, 3)
    g.where(16, 0, 16, 28, 0, 28, lambda X, Y, Z: np.hypot(X - 22, Z - 22) < 5, 'hay_block'); pumpkins(g, (2, 2, 2), (41, 2), (2, 41), (40, 40, 2), (3, 20), (41, 27)); g.mark(22, 1, 22, 'miniboss')
    drops_(g, (14, 14), (30, 14), (14, 30), (30, 30), l=9)
    [g.set(x, 0, z, 'shroomlight') for x in (7, 17, 27, 37) for z in (7, 17, 27, 37) if g.free(x, 1, z)]


@prefab('boar_farm_gate', (61, 34, 31), base=(30, 3, 0))
def boar_farm_gate(g):
    """A pumpkin as big as a house beside a gate of tusks: one sees it from hill to hill."""
    c, y = 30, 3; g.where(0, y, 0, 60, y, 30, lambda X, Y, Z: np.hypot((X - c) * .62, Z) < 20 + 2 * g.noise(X * 1. + 0 * Z, Z * 1. + 0 * X, 6), GRASS); g.box(c - 1, y, 0, c + 1, y, 30, ROAD)
    for s in (-1, 1): limb(g, [(c + s * 5, y - 2, 4), (c + s * 7, y + 7, 4), (c + s * 6, y + 14, 4), (c + s * 2.5, y + 19, 4)], [2.6, 2.3, 1.7, .8], OLD); g.set(c + s * 5, y + 5, 7, LAMP); g.box(c + s * 5, y + 6, 7, c + s * 5, y + 6, 6, 'ribwood_wall')
    hang(g, c, y + 18, 4, 7); g.box(c - 3, y + 18, 4, c + 3, y + 18, 4, 'ribwood_log[axis=x]')
    for x0, x1 in ((3, c - 9), (c + 9, 57)):
        for x in range(x0, x1 + 1): h = 4 + (x * 5) % 3 // 2; g.box(x, y - 1, 2, x, y + h, 2, OLD); x % 3 == 0 and g.set(x, y + h + 1, 2, 'weathered_bone_wall')
    big_pumpkin(g, 13, y, 13, 9, inside=None); g.where(4, y + 4, 19, 22, y + 12, 24, lambda X, Y, Z: ((abs(X - 9.5) + (Y - y - 8) * .8 < 2.4) & (Y >= y + 8)) | ((abs(X - 16.5) + (Y - y - 8) * .8 < 2.4) & (Y >= y + 8)) | ((abs(X - 13) < 6) & (abs(Y - y - 5 - abs(X - 13) * .25) < 1.1)), 'jack_o_lantern[facing=south]')
    g.replace('jack_o_lantern', 'shroomlight', 4, y + 4, 0, 22, y + 14, 30); [post(g, x, z, 3, y + 1) for x, z in ((c - 4, 12), (c + 4, 12), (c - 4, 22), (c + 4, 22))]; scarecrow_(g, 24, y, 24)
    g.mark('mob:root_boar', 38, y + 1, 24); g.mark('door', c, y + 1, 0); g.box(43, y, 12, 51, y, 20, GRASS); g.mark('waystation', 47, y + 1, 16)


def scarecrow_(g, x, y, z): g.box(x, y + 1, z, x, y + 2, z, FENCE); g.set(x, y + 3, z, 'hay_block'); [g.set(x + d, y + 3, z, 'red_wool') for d in (-1, 1)]; g.set(x, y + 4, z, 'carved_pumpkin[facing=south]')


dungeon('boar_farm', rooms=(9, 12), floors=(1, 1), depth=0, outside='boar_farm_gate', zones=['pumpkin_fields'], wall='weathered_bone', stairs='marl_brick', boss='old_sow')


# === The Giant's Skull: tunnels in bone and gum ========================================================================
GUM = mix(('gum', 6), ('gum_dark', 2))
INNER = mix(('weathered_bone', 7), ('long_bone', 2), ('mossy_vertebra', 1))
FLOOR = mix(('weathered_bone', 4), ('tooth_tile', 2), ('marl', 1))


def hole(g, doors='NESW', rock=INNER, ground=FLOOR, top=7, rough=.2, seed=0, drip=True):
    """A cave with uneven walls. What it returns says where one can walk."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, top, Z - 1, rock); x, z = np.meshgrid(np.arange(X), np.arange(Z), indexing='ij'); n = g.noise(x * 1., z * 1., 5, X + Z + seed); edge = np.minimum.reduce([x, z, X - 1 - x, Z - 1 - z]); near = np.zeros(x.shape, bool)
    for s in sides(g, doors): i = int(s[1:]) * 15; near[(slice(i + 5, i + 10), slice(0, 5) if s[0] == 'N' else slice(Z - 5, Z)) if s[0] in 'NS' else (slice(0, 5) if s[0] == 'W' else slice(X - 5, X), slice(i + 5, i + 10))] = True
    free = (edge >= 1) & ((edge > 1 + (n > rough)) | near); g.where(0, 1, 0, X - 1, top - 1, Z - 1, lambda *_: np.broadcast_to(free[:, None, :], (X, top - 1, Z)), 'air'); g.where(0, 0, 0, X - 1, 0, Z - 1, lambda *_: free[:, None, :], ground)
    if drip: g.where(0, top - 1, 0, X - 1, top - 1, Z - 1, lambda *_: (free & (n > .1))[:, None, :], rock)
    frames(g, doors); return free


def drops_(g, *at, l=2, lamp='jaw_lantern'):
    """Lamps on chains under the ceiling."""
    for x, z in at:
        y = next((y for y in range(4, g.size[1]) if not g.free(x, y, z)), 7) - 1; hang(g, x, y, z, min(l, y - 4), lamp)


def tooth(g, x, z, h, up=True, r=1, y=1):
    """One tooth with two points."""
    for d in range(h): q = y + d if up else y - d; g.box(x - (r if d < h - 1 else 0), q, z, x + (r if d < h - 1 else 0), q, z + (1 if d < h - 1 else 0), 'tooth_tile')


@room('skull', 'gullet', kind='entrance')
def gullet(g):
    """Round and pink. It goes down here, as in every throat."""
    hole(g, rough=2, ground=mix(('gum', 3), ('tooth_tile', 1)), drip=False)
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): g.sphere(x, 1, z, 2, GUM); g.box(x, 1, z, x, 6, z, POST); g.set(x, 4, z + (1 if z == 2 else -1), 'jaw_lantern')
    g.where(1, 5, 1, 13, 6, 13, lambda X, Y, Z: np.hypot(X - 7, Z - 7) > 10.8 - Y, GUM)


@room('skull', 'tooth_row', cells=(2, 1))
def tooth_row(g):
    """One walks between the teeth. Some of them have holes, and somebody lives in the holes."""
    hole(g, rough=2); g.box(1, 0, 2, 28, 0, 3, GUM); g.box(1, 0, 11, 28, 0, 12, GUM); g.box(1, 6, 2, 28, 6, 3, GUM); g.box(1, 6, 11, 28, 6, 12, GUM)
    for x in (3, 11, 14, 17, 25):
        for z in (2, 11): x in (14,) and z == 2 or tooth(g, x, z, 2 + x % 2); tooth(g, x + 1, z, 2, False, y=5)
    drops_(g, (7, 7), (14, 7), (22, 7)); chest(g, 27, 12, 'west'); foes(g, ('marrow_grub', 9, 5), ('marrow_grub', 20, 9), ('skullet', 14, 8), ('skullet', 5, 9))


@room('skull', 'ear_canal', cells=(1, 2))
def ear_canal(g):
    """A round tunnel that hums. One hears one's own steps twice."""
    g.box(0, 0, 0, 14, 7, 29, INNER); g.where(1, 1, 1, 13, 6, 28, lambda X, Y, Z: ((X - 7 - 2 * np.sin(Z / 4.5)) / 4.6) ** 2 + (np.maximum(0, Y - 1.5) / 5) ** 2 < 1, 'air')
    for s in sides(g, 'NESW'): i = int(s[1:]) * 15 + 7; g.box(*{'N': (6, 1, 1, 8, 3, 5), 'S': (6, 1, 24, 8, 3, 28), 'W': (1, 1, i - 1, 7, 3, i + 1), 'E': (7, 1, i - 1, 13, 3, i + 1)}[s[0]], 'air')
    f = g.a[:, 1, :] == g.id('air'); g.where(0, 0, 0, 14, 0, 29, lambda *_: f[:, None, :], mix(('honeycomb_block', 1), ('giant_hide_pale', 3), ('weathered_bone', 3)))
    for z in range(3, 28, 5): x = round(7 + 2 * math.sin(z / 4.5)); y = max(y for y in range(1, 7) if g.free(x, y, z)); g.set(x, y, z, LAMP); [g.soft(x + d, y - 1, z + 1, 'giant_hide') for d in (-2, 2)]
    frames(g, 'NESW'); foes(g, ('skullet', 8, 5), ('marrow_grub', 6, 14), ('skullet', 7, 22), ('skullet', 8, 26))


@room('skull', 'eye_room', kind='treasure', doors='NEW')
def eye_room(g):
    """The back of an eye. It still looks out, and sometimes in."""
    hole(g, 'NEW', rough=2, rock=mix(('gum_dark', 3), ('gum', 2))); g.sphere(7, 5, 12, 2.9, 'white_concrete'); g.where(5, 3, 10, 9, 6, 10, lambda X, Y, Z: (X - 7) ** 2 + (Y - 5) ** 2 < 3.4, AMBER); g.set(7, 5, 9, 'black_concrete'); g.set(7, 5, 11, 'shroomlight')
    [g.line((7, 5, 13), (7 + a, 1, 12), 'gum_dark') for a in (-5, 5)]; drops_(g, (3, 4), (11, 4)); chest(g, 3, 9, 'east'); chest(g, 11, 9, 'west'); chest(g, 12, 2, 'south'); foes(g, ('skullet', 5, 4), ('snapjaw', 9, 4))


@room('skull', 'brain_hall', cells=(2, 2), tall=True)
def brain_hall(g):
    """Folds upon folds. Whatever he thought last is still going round in here."""
    hole(g, top=15, rough=2, ground=mix(('gum_dark', 3), ('gum', 2))); X, Z = np.meshgrid(np.arange(30), np.arange(30), indexing='ij'); fold = np.sin(X * .8 + 2 * np.sin(Z * .35)) + np.sin(Z * .7 + 1.5 * np.sin(X * .3)); r = np.hypot(X - 14.5, Z - 14.5)
    for h, k in ((1, .55), (2, 1.05)): m = (fold > k) & (r < 12); g.where(1, h, 1, 28, h, 28, lambda *_: m[1:29, None, 1:29], GUM)
    for a in range(5): x, z = 14.5 + 9 * math.cos(a * 1.257), 14.5 + 9 * math.sin(a * 1.257); limb(g, [(x, 13, z), (14.5 + (x - 14.5) * .8, 10, 14.5 + (z - 14.5) * .8), (14.5 + (x - 14.5) * .5, 9, 14.5 + (z - 14.5) * .5)], [1.4, 1, .6], GUM)
    g.sphere(14.5, 14, 14.5, 4.4, GUM); [hang(g, x, 14, z, 5) for x, z in ((4, 14), (25, 14), (14, 4), (14, 25))]; hang(g, 14, 9, 14, 3, 'heartwood')
    chest(g, 27, 27, 'north'); foes(g, ('skullet', 6, 6), ('skullet', 22, 7), ('skullet', 7, 23), ('marrow_grub', 23, 21), ('marrow_grub', 3, 14))


@room('skull', 'tear_well', kind='rest')
def tear_well(g):
    """Every tear ran together here. The water is warm, and it is quiet."""
    hole(g, rough=.3); g.cyl(7, 0, 7, 3, 1, 'water'); g.ring(7, 1, 7, 4, 'weathered_bone_slab[type=bottom]', t=1); [g.box(x, 1, z, x, 1, z, 'air') for x, z in ((7, 3), (7, 11), (3, 7), (11, 7))]; g.box(7, 4, 7, 7, 6, 7, 'gum'); g.set(7, 3, 7, 'pointed_dripstone[vertical_direction=down,thickness=tip]')
    [g.set(x, 1, z, 'candle[candles=3,lit=true]') for x, z in ((3, 3), (11, 3), (3, 11), (11, 11))]; drops_(g, (4, 7), (10, 7)); chest(g, 2, 4, 'east')


@room('skull', 'tooth_jars', kind='treasure', doors='NW')
def tooth_jars(g):
    """His milk teeth. His mother kept every single one."""
    hole(g, 'NW', rough=2); g.shelf(8, 1, 13, 5, 4, 'north', mix(('barrel[facing=north]', 2), ('tooth_tile', 2), ('bone_block', 1))); g.shelf(13, 1, 4, 5, 4, 'west', mix(('barrel[facing=west]', 2), ('tooth_tile', 2)))
    for x, z, h in ((11, 11, 3), (4, 11, 2), (10, 3, 2)): tooth(g, x, z, h)
    drops_(g, (7, 7), (4, 5)); chest(g, 3, 12, 'east'); chest(g, 12, 8, 'west'); chest(g, 8, 2, 'south'); foes(g, ('skullet', 6, 9), ('skullet', 9, 6), ('marrow_grub', 7, 10))


@room('skull', 'grub_nursery', cells=(2, 1))
def grub_nursery(g):
    """Eggs in rows, silk over them. Please do not wake anybody."""
    hole(g, rough=.25)
    for x, z in ((4, 4), (4, 10), (11, 3), (11, 11), (18, 4), (18, 10), (25, 4), (25, 10)): g.where(x - 2, 0, z - 2, x + 2, 0, z + 2, lambda X, Y, Z, x=x, z=z: np.hypot(X - x, Z - z) < 2.3, 'white_wool'); g.sphere(x, 1, z, 1.3, mix(('bone_block', 2), ('white_wool', 2))); g.set(x, 3, z, 'cobweb')
    drops_(g, (7, 7), (14, 7), (22, 7)); [g.soft(x, 5, z, 'cobweb') for x, z in ((3, 7), (9, 4), (16, 11), (27, 7))]; chest(g, 14, 12, 'north'); foes(g, ('marrow_grub', 8, 5), ('marrow_grub', 15, 9), ('marrow_grub', 21, 6), ('marrow_grub', 7, 10))


@room('skull', 'tongue', cells=(1, 2), kind='trap')
def tongue(g):
    """A long wet tongue. It is slippery and slow, and something under it snaps."""
    hole(g, rough=2, ground=mix(('gum_dark', 2), ('gum', 2))); g.where(3, 0, 3, 11, 0, 26, lambda X, Y, Z: abs(X - 7 - 1.2 * np.sin(Z / 5)) < 3, 'drool'); g.where(3, 0, 3, 11, 0, 26, lambda X, Y, Z: abs(X - 7 - 1.2 * np.sin(Z / 5)) < .6, 'gum_dark')
    for z in (4, 11, 18, 25): tooth(g, 2, z, 2); tooth(g, 12, z, 2)
    drops_(g, (7, 5), (7, 12), (7, 19), (7, 25)); chest(g, 12, 27, 'north'); foes(g, ('snapjaw', 7, 9), ('snapjaw', 8, 20), ('skullet', 6, 15))


@room('skull', 'thought_shelves', kind='treasure', doors='NES')
def thought_shelves(g):
    """What a giant remembers takes a lot of shelves. Most of it is about dinner."""
    hole(g, 'NES', rough=2, ground='ribwood')
    for z in (3, 11): g.shelf(3, 1, z, 3, 4, 'south' if z == 3 else 'north')
    g.shelf(1, 1, 7, 9, 5, 'east', mix(('bookshelf', 4), ('bone_block', 1))); g.table(10, 1, 11, 2, 1, 'ribwood'); g.set(10, 2, 11, 'candle[candles=4,lit=true]'); g.set(11, 1, 3, 'lectern[facing=south]'); [g.set(x, 1, z, 'skeleton_skull') for x, z in ((12, 2), (5, 7))]
    drops_(g, (6, 5), (9, 9)); chest(g, 4, 5, 'south'); chest(g, 3, 9, 'east'); foes(g, ('skullet', 9, 4), ('skullet', 6, 10))


@room('skull', 'jaw_joint')
def jaw_joint(g):
    """The hinge of the jaw. It creaks when he dreams of food."""
    hole(g, rough=.2); [g.sphere(x, 2, z, 2.4, OLD) for x, z in ((3, 3), (11, 11))]; limb(g, [(3, 3, 3), (3, 6, 6)], [1.4, 1], OLD); limb(g, [(11, 3, 11), (11, 6, 8)], [1.4, 1], OLD); g.box(6, 5, 3, 8, 6, 11, 'giantiron_block'); g.set(12, 1, 3, 'grave_moss'); drops_(g, (4, 9), (10, 5)); foes(g, ('snapjaw', 7, 10), ('skullet', 10, 5), ('marrow_grub', 4, 9))


@room('skull', 'marrow_holes')
def marrow_holes(g):
    """Holes in the walls, just as wide as a grub."""
    hole(g, rough=2, ground=mix(('gum', 1), ('weathered_bone', 3), ('honey_glass', 1)))
    for x, z in ((3, 1), (11, 1), (3, 13), (11, 13)): g.box(x - 1, 1, z, x + 1, 2, z, 'air'); g.box(x - 2, 1, z, x - 2, 3, z, GUM); g.box(x + 2, 1, z, x + 2, 3, z, GUM); g.box(x - 1, 3, z, x + 1, 3, z, GUM)
    for x, z in ((4, 5), (10, 9)): g.box(x, 1, z, x, 6, z, 'mossy_vertebra'); g.set(x, 4, z + 1, 'jaw_lantern')
    drops_(g, (7, 7)); chest(g, 13, 11, 'west'); foes(g, ('marrow_grub', 3, 3), ('marrow_grub', 11, 3), ('marrow_grub', 5, 11), ('skullet', 9, 6))


@room('skull', 'neck_bones', kind='stair')
def neck_bones(g):
    """Seven neck bones, one above the other, with steps around them."""
    hole(g, top=15, rough=2); g.box(1, 8, 1, 13, 8, 13, 'weathered_bone'); g.cyl(7, 8, 7, 3, 1, 'air'); g.spiral(7, 1, 7, 3, 7, 'tooth_tile', pole='mossy_vertebra'); g.box(7, 1, 7, 7, 14, 7, 'mossy_vertebra')
    for y in range(2, 15, 4): [g.set(7 + a, y, 7 + b, 'weathered_bone_wall') for a, b in ((1, 0), (-1, 0))] if y > 9 else None
    g.where(1, 9, 1, 13, 9, 13, lambda X, Y, Z: (np.hypot(X - 7, Z - 7) > 3.7) & (np.hypot(X - 7, Z - 7) < 4.6) & ~((Z < 7) & (abs(X - 7) < 2)), 'weathered_bone_wall'); g.box(6, 8, 1, 8, 8, 3, 'weathered_bone')
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): g.set(x, 5, z, LAMP); g.set(x, 13, z, LAMP); g.box(x, 14, z, x, 14, z, 'chain'); g.box(x, 6, z, x, 7, z, 'chain')
    frames(g, 'NESW'); frames(g, 'NESW', high=8); foes(g, ('skullet', 12, 7))


@room('skull', 'molar_ring', cells=(3, 3), kind='miniboss', tall=True)
def molar_ring(g):
    """Inside the closed mouth. Teeth all around, above and below, and one of them is not a tooth."""
    hole(g, top=15, rough=2, ground=mix(('gum', 4), ('gum_dark', 2), ('tooth_tile', 1)))
    for a in range(26):
        x, z = 22 + 19 * math.cos(a * .2417), 22 + 19 * math.sin(a * .2417); door = min(abs((a * .2417) % (math.pi / 2)), abs((a * .2417) % (math.pi / 2) - math.pi / 2)) < .16
        if not door: g.sphere(x, 1, z, 2, GUM); limb(g, [(x, 1, z), (x, 4 + a % 3, z)], [1.7, .9], 'tooth_tile')
        limb(g, [(x, 14, z), (x, 11 - a % 3, z)], [1.7, .9], 'tooth_tile')
    g.where(1, 13, 1, 43, 14, 43, lambda X, Y, Z: np.hypot(X - 22, Z - 22) > 30 - Y, GUM); [hang(g, 22 + 12 * math.cos(a * 1.0472), 14, 22 + 12 * math.sin(a * 1.0472), 5) for a in range(6)]; g.where(1, 0, 1, 43, 0, 43, lambda X, Y, Z: abs(np.hypot(X - 22, Z - 22) - 10) < .6, 'tooth_tile'); g.mark(22, 1, 22, 'miniboss')
    drops_(g, (14, 14), (30, 14), (14, 30), (30, 30), l=9)
    [g.set(x, 0, z, 'shroomlight') for x in (7, 17, 27, 37) for z in (7, 17, 27, 37) if g.free(x, 1, z)]


@prefab('skull_gap', (93, 72, 93), base=(46, 36, 46))
def skull_gap(g):
    """A skull as big as a hill on a rock of its own, and a black gap all around it. Two glowing posts show where the bridge belongs."""
    G, c, F = 36, 46, 4; X, Z = np.meshgrid(np.arange(93), np.arange(93), indexing='ij'); r = np.hypot(X - c, Z - c); n = g.noise(X * 1., Z * 1., 7, 3)
    out, rock = (r < 45) & (r >= 36), r < 21
    for y in range(F, G + 1): g.where(0, y, 0, 92, y, 92, lambda *_: ((r >= 21 + (y < G - 3) * 1.2) & (r < 36 + (y < G - 2) * -1.5))[:, None, :], 'air'); g.where(0, y, 0, 92, y, 92, lambda *_: ((r >= 34) & (r < 39.5) & (r >= 36 + (y < G - 2) * -1.5) if y < G else out)[:, None, :], TURF if y == G else SMOOTH)
    g.where(0, F - 2, 0, 92, F, 92, lambda *_: (r < 38)[:, None, :], SMOOTH); g.where(0, F + 1, 0, 92, G - 1, 92, lambda *_: (r < 20 - (n > .3))[:, None, :], SMOOTH); g.where(0, G - 3, 0, 92, G, 92, lambda *_: rock[:, None, :], SMOOTH); g.where(0, G, 0, 92, G, 92, lambda *_: rock[:, None, :], TURF)
    g.where(0, G + 1, 0, 92, G + 20, 92, lambda *_: (r < 45)[:, None, :], 'air')
    # the skull: one walks in through the mouth, to the south
    head(g, c, G, c - 2, 17, 'south', (0,), eyes='jaw_glow', floor=mix(('weathered_bone', 3), ('tooth_tile', 1))); g.box(c - 3, G - 1, c - 5, c + 3, G, c + 1, 'air'); g.walls(c - 4, G, c - 6, c + 4, G, c + 2, 'gum'); g.mark('down', c, G + 1, c - 2)
    [hang(g, c + a, G + 24, c - 2 + b, 14) for a, b in ((-9, 0), (9, 0))]; [cloud(g, c + a, G + h, c + b, 4, AUTUMN, seed=a) for a, h, b in ((-10, 24, -8), (9, 26, -6), (-2, 29, -10), (14, 16, -10))]
    # the way out of the gap for whoever has fallen: a stair up the outer wall, on the far side
    for k in range((G - F) * 2 + 1):
        a = -math.pi / 2 + k * .062; y = F + 1 + k // 2; q = lambda X_, _, Z_: (np.hypot(X_ - c, Z_ - c) > 31.5) & (np.hypot(X_ - c, Z_ - c) < 34.6) & (abs((np.arctan2(Z_ - c, X_ - c) - a + math.pi) % (2 * math.pi) - math.pi) < .045)
        g.where(0, y + 1, 0, 92, y + 3, 92, q, 'air'); g.where(0, y, 0, 92, y, 92, q, f'marl_brick_slab[type={"top" if k % 2 else "bottom"}]')
    e = -math.pi / 2 + (G - F) * 2 * .062; g.where(0, G, 0, 92, G, 92, lambda X_, _, Z_: (np.hypot(X_ - c, Z_ - c) > 31.5) & (np.hypot(X_ - c, Z_ - c) < 39) & (abs(np.arctan2(Z_ - c, X_ - c) - e) < .07), 'marl_brick')
    for k in range(6): a = k * 1.047; x, z = c + 27 * math.cos(a), c + 27 * math.sin(a); g.set(x, F + 1, z, 'marl_brick_wall'); g.set(x, F + 2, z, LAMP); g.sphere(x + 3, F, z + 2, 1.8, OLD)
    # two posts, a picture between them, the stop beside the way
    for s in (-3, 3): limb(g, [(c + s, G, c + 38), (c + s, G + 5, c + 38), (c + s * .7, G + 7, c + 38)], [.9, .7, .5], POST); g.set(c + s, G + 4, c + 39, LAMP); g.set(round(c + s * .7), G + 8, c + 38, LAMP)
    g.box(c - 1, G, c + 36, c + 1, G, 92, ROAD); g.mark('own:bridge', c, G + 1, c + 38); g.mark('own:island', c, G + 1, c); g.set(c - 2, G + 1, c + 37, 'weathered_bone_wall'); g.set(c + 2, G + 1, c + 37, 'weathered_bone_wall')
    for a, h in ((.5, 9), (2.9, 8), (3.9, 10), (5.6, 9)): x, z = round(c + 41 * math.cos(a)), round(c + 41 * math.sin(a)); bone_tree_at(g, x, G + 1, z, h, AUTUMN)
    g.where(0, G, 0, 92, G, 92, lambda X, Y, Z: (abs(X - c - 14) < 5.5) & (abs(Z - c - 41) < 5.5), TURF); g.mark('waystation', c + 14, G + 1, c + 41)


SMOOTH = mix(('marl', 5), ('deep_marl', 2))
dungeon('skull', rooms=(9, 12), floors=(1, 2), depth=-44, outside='skull_gap', zones=['skull_land'], wall='weathered_bone', stairs='tooth_tile', boss='toothache', lock=True)   # nobody digs his way in past the gap; the door itself opens with a click


# === The Compost Pit: warm black earth, mushrooms, roots and husks =====================================================
EARTH = mix(('black_loam', 9), ('rooted_dirt', 1), ('podzol', 1), ('coarse_dirt', 1))
SOFT = mix(('black_loam', 5), ('podzol', 2), ('moss_block', 1), ('coarse_dirt', 1))
HUSK = mix(('black_terracotta', 5), ('orange_terracotta', 1))
SHROOM = ('red_mushroom_block', 'brown_mushroom_block')


def den(g, doors='NESW', ground=SOFT, top=7, rough=.2, props=True, seed=0, drip=True):
    """A hole in the heap, held up by roots."""
    free = hole(g, doors, EARTH, ground, top, rough, seed, drip); X, _, Z = g.size
    if props:
        for cx in range(0, X, 15):
            for cz in range(0, Z, 15):
                for a, b in ((3, 3), (11, 11)): limb(g, [(cx + a, 1, cz + b), (cx + a + (1 if a < 7 else -1), top - 1, cz + b)], [.7, .5], 'ribwood_log'); g.set(cx + a, top - 2, cz + b + (1 if b == 3 else -1), LAMP); g.set(cx + a, top - 1, cz + b + (1 if b == 3 else -1), 'chain')
    return free


def cap(g, x, z, h, r, m=0, y=1):
    """A mushroom one could sit under."""
    g.box(x, y, z, x, y + h - 1, z, 'mushroom_stem'); g.dome(x, y + h - 1, z, r, SHROOM[m], h=max(2, r - 1), inside=None); r > 1 and g.disc(x, y + h - 1, z, r - 1, 'air'); g.set(x, y + h - 1, z, 'shroomlight')


def husk(g, x, z, r=2.6):
    """Half a beetle, empty."""
    g.sphere(x, 1, z, r, HUSK, t=1, squash=.8, inside='air'); g.disc(x, 0, z, r, SOFT); g.box(x, 1, z + 1, x, 2, z + math.ceil(r), 'air')


@room('compost_pit', 'warm_shaft', kind='entrance')
def warm_shaft(g):
    """The air is warm and yellow down here. Without a mask nobody stays long."""
    den(g, rough=2, props=False, drip=False)
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): g.box(x, 1, z, x, 6, z, 'ribwood_log'); g.set(x, 5, z + (1 if z == 2 else -1), LAMP); g.set(x, 6, z + (1 if z == 2 else -1), 'chain'); g.set(x, 1, z + (1 if z == 2 else -1), 'heap_cap')
    g.set(2, 1, 7, 'composter[level=7]'); g.set(12, 1, 6, 'hay_block')


@room('compost_pit', 'mushroom_hall', cells=(2, 2), tall=True)
def mushroom_hall(g):
    """A wood under the ground. The trees in it are mushrooms, and some of them walk."""
    den(g, top=15, rough=.1, props=False)
    for x, z, h, r, m in ((6, 7, 7, 4, 0), (22, 6, 9, 4, 1), (8, 22, 10, 4, 1), (22, 22, 6, 4, 0), (14, 14, 11, 3, 0), (15, 5, 3, 2, 1), (4, 15, 3, 2, 0), (25, 14, 3, 2, 1), (14, 24, 4, 2, 0)): cap(g, x, z, h, r, m)
    [g.soft(x, 1, z, ('heap_cap', 'brown_mushroom', 'red_mushroom')[(x + z) % 3]) for x in range(3, 27, 3) for z in range(4, 27, 5)]; chest(g, 26, 3, 'west'); drops_(g, (12, 9), (6, 15), (22, 14), l=7); [g.set(x, 0, z, 'shroomlight') for x in (5, 12, 19, 25) for z in (5, 12, 19, 25) if g.free(x, 2, z)]; foes(g, ('puffcap', 10, 11), ('puffcap', 19, 11), ('puffcap', 12, 19), ('mite', 20, 18), ('mite', 7, 14), ('mite', 24, 10))


@room('compost_pit', 'leaf_heap')
def leaf_heap(g):
    """All the leaves of last autumn. They rustle, although there is no wind."""
    den(g, ground=mix(('podzol', 2), ('black_loam', 2)))
    for x, z, r in ((3, 7, 2.4), (11, 6, 2.2), (6, 12, 2)): g.where(x - 3, 1, z - 3, x + 3, 3, z + 3, lambda X, Y, Z, x=x, z=z, r=r: np.hypot(X - x, Z - z) < r - (Y - 1) * .9, AUTUMN)
    g.box(6, 1, 1, 8, 3, 3, 'air'); [g.soft(x, 1, z, 'leaf_litter') for x in range(2, 13) for z in range(2, 13) if (x * 3 + z) % 4]; g.box(1, 1, 6, 2, 3, 8, 'air'); g.box(12, 1, 6, 13, 3, 8, 'air'); g.box(6, 1, 12, 8, 3, 13, 'air'); chest(g, 12, 12, 'north'); foes(g, ('mite', 7, 5), ('mite', 8, 9), ('marrow_grub', 9, 3), ('mite', 4, 4))


@room('compost_pit', 'beetle_tunnels', cells=(1, 2))
def beetle_tunnels(g):
    """Dug by something with six legs, and smooth from its shell."""
    g.box(0, 0, 0, 14, 7, 29, EARTH); way = lambda X, Y, Z, s: ((X - 7 - s * 3.2 * np.sin(Z / 29 * np.pi * 2)) / 2.6) ** 2 + (np.maximum(0, Y - 1.5) / 4) ** 2 < 1
    g.where(1, 1, 1, 13, 5, 28, lambda X, Y, Z: way(X, Y, Z, 1) | way(X, Y, Z, -1), 'air')
    for s in sides(g, 'NESW'): i = int(s[1:]) * 15 + 7; g.box(*{'N': (6, 1, 1, 8, 3, 4), 'S': (6, 1, 25, 8, 3, 28), 'W': (1, 1, i - 1, 7, 3, i + 1), 'E': (7, 1, i - 1, 13, 3, i + 1)}[s[0]], 'air')
    f = g.a[:, 1, :] == g.id('air'); g.where(0, 0, 0, 14, 0, 29, lambda *_: f[:, None, :], mix(('packed_mud', 3), ('black_loam', 3)))
    for x, z in ((7, 3), (9, 8), (4, 8), (7, 14), (5, 21), (10, 21), (7, 26)): y = next((y for y in range(6, 0, -1) if g.free(x, y, z)), None); y and g.set(x, y, z, LAMP)
    frames(g, 'NESW'); foes(g, ('mite', 9, 6), ('mite', 4, 10), ('marrow_grub', 7, 15), ('mite', 10, 23), ('puffcap', 5, 22))


@room('compost_pit', 'husk_store', kind='treasure', doors='NSW')
def husk_store(g):
    """Old shells, put away neatly. A beetle grows, and its coat does not."""
    den(g, 'NSW', rough=2, props=False); [husk(g, x, z, 2.4) for x, z in ((11, 3), (11, 9), (3, 3))]; drops_(g, (7, 5), (7, 10)); g.shelf(3, 1, 13, 3, 3, 'north', 'barrel[facing=north]'); chest(g, 11, 3, 'south'); chest(g, 11, 9, 'south'); chest(g, 2, 11, 'east'); foes(g, ('mite', 7, 7), ('mite', 6, 10), ('puffcap', 8, 4))


@room('compost_pit', 'moss_garden', kind='treasure', doors='NE')
def moss_garden(g):
    """Warm Moss grows on everything that lies still for a day."""
    den(g, 'NE', ground=mix(('moss_block', 5), ('black_loam', 2)), rough=.1); [g.sphere(x, 1, z, r, mix(('moss_block', 3), ('mossy_vertebra', 2)), squash=.8) for x, z, r in ((3, 11, 2), (10, 10, 1.6), (3, 4, 1.4))]
    [g.soft(x, next((y for y in range(1, 5) if g.free(x, y, z)), 1), z, 'grave_moss') for x in range(2, 13) for z in range(2, 13) if (x * 5 + z * 3) % 4 < 2]
    drops_(g, (7, 7)); drops_(g, (4, 6), l=3); [g.set(x, 0, z, 'shroomlight') for x, z in ((5, 9), (10, 5))]; chest(g, 2, 7, 'east'); chest(g, 7, 12, 'north'); chest(g, 12, 12, 'west'); foes(g, ('puffcap', 6, 5), ('puffcap', 9, 8))


@room('compost_pit', 'steam_floor', kind='trap')
def steam_floor(g):
    """Hot steam comes out of the ground in rows. There is a way around each one."""
    den(g, rough=2)
    for z in (4, 10):
        for x in range(2, 13): x not in (((3, 4, 7) if z == 4 else (10, 11, 7))) and (g.set(x, 0, z, 'hay_block'), g.set(x, 1, z, 'campfire[lit=true]'))
    g.set(7, 0, 4, 'magma_block'); g.set(7, 0, 10, 'magma_block'); chest(g, 2, 13, 'north'); foes(g, ('puffcap', 7, 7), ('mite', 4, 7), ('mite', 10, 7))


@room('compost_pit', 'root_cellar', kind='rest')
def root_cellar(g):
    """The gardeners kept their turnips here. The air is a little better."""
    hole(g, rock=EARTH, ground='marl_brick', rough=2); g.walls(1, 1, 1, 13, 2, 13, 'ribwood'); [g.box(*b, 'air') for b in ((5, 1, 1, 9, 2, 1), (5, 1, 13, 9, 2, 13), (1, 1, 5, 1, 2, 9), (13, 1, 5, 13, 2, 9))]
    for x, z in ((3, 3), (11, 3), (11, 11)): g.box(x - 1, 1, z, x + 1, 1, z, 'composter[level=4]'); g.set(x, 2, z, 'pumpkin') if x == 3 else None
    g.table(3, 1, 11, 2, 1, 'ribwood'); g.set(4, 2, 11, 'candle[candles=2,lit=true]'); drops_(g, (4, 7), (10, 7)); chest(g, 11, 9, 'west')


@room('compost_pit', 'iron_vein', kind='treasure', doors='ESW')
def iron_vein(g):
    """A red vein of Giant Iron runs through the heap, with amber in it."""
    hole(g, 'ESW', mix(('marl', 4), ('deep_marl', 3), ('black_loam', 1)), mix(('marl', 3), ('coarse_dirt', 2)), rough=.1)
    g.where(0, 1, 0, 14, 6, 14, lambda X, Y, Z: (abs(X - Z * .7 - Y * .6 - 2) < 1.1), lambda x, y, z: None if g.free(x, y, z) else 'giantiron_ore' if (x + y * 2 + z) % 4 else 'bone_amber_ore'); limb(g, [(2, 1, 3), (4, 5, 2)], [1, .6], OLD); g.set(10, 1, 3, 'giantiron_ore'); g.set(11, 1, 3, 'giantiron_ore'); g.set(10, 2, 3, 'bone_amber_ore')
    drops_(g, (7, 7), (4, 10), (10, 6)); chest(g, 3, 5, 'south'); chest(g, 11, 11, 'west'); foes(g, ('marrow_grub', 7, 5), ('mite', 9, 9), ('mite', 5, 9))


@room('compost_pit', 'rotten_harvest', cells=(2, 1))
def rotten_harvest(g):
    """Everything nobody ate ends up here. The grubs think it is a feast."""
    den(g, rough=.3); [g.where(x - 3, 1, z - 3, x + 3, 3, z + 3, lambda X, Y, Z, x=x, z=z, r=r: np.hypot(X - x, Z - z) < r - (Y - 1) * .8, mix(('hay_block', 2), ('pumpkin', 2), ('melon', 1), ('podzol', 2))) for x, z, r in ((10, 3, 2.4), (18, 11, 2.6), (25, 4, 2), (4, 11, 2))]
    g.box(5, 1, 12, 9, 3, 13, 'air'); g.box(20, 1, 12, 24, 3, 13, 'air'); g.box(1, 1, 5, 2, 3, 9, 'air'); drops_(g, (7, 7), (14, 7), (22, 7)); chest(g, 14, 2, 'south'); foes(g, ('marrow_grub', 8, 7), ('marrow_grub', 15, 8), ('marrow_grub', 23, 8), ('puffcap', 19, 5))


@room('compost_pit', 'bubble_pool', kind='trap')
def bubble_pool(g):
    """Green soup that nobody cooked. Do not stand in it."""
    den(g, rough=2); g.where(1, 0, 1, 13, 0, 13, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < 5 + g.noise(X * 1. + 0 * Z, Z * 1. + 0 * X, 4), 'bad_soup')
    for x, z in ((7, 3), (7, 5), (6, 7), (7, 9), (7, 11), (4, 7), (2, 7), (9, 7), (11, 7), (12, 7)): g.set(x, 0, z, 'mushroom_stem')
    drops_(g, (4, 4), (10, 10)); chest(g, 12, 12, 'north'); foes(g, ('puffcap', 4, 10), ('mite', 10, 4))


@room('compost_pit', 'mite_nests')
def mite_nests(g):
    """Little holes, little eggs, a lot of little feet."""
    den(g, rough=.1); [(g.sphere(x, 1, z, 1.5, mix(('mud_bricks', 2), ('packed_mud', 2))), g.set(x, 1, z, 'cobweb')) for x, z in ((4, 9), (10, 4), (10, 10))]; [g.soft(x, 1, z, 'cobweb') for x, z in ((2, 3), (12, 7), (5, 12))]; foes(g, ('mite', 5, 6), ('mite', 8, 6), ('mite', 7, 10), ('mite', 9, 8), ('mite', 6, 3))


@room('compost_pit', 'broken_spade')
def broken_spade(g):
    """The blade of a giant's spade has come through the ceiling and got stuck."""
    den(g, rough=2, props=False); g.where(4, 1, 2, 10, 6, 12, lambda X, Y, Z: (abs(X - 7 - (Y - 3) * .5) < .8) & (abs(Z - 7) < Y * .8 + .4), 'giantiron_block'); g.sphere(9, 6, 7, 1.6, 'ribwood_log')
    [g.set(x, 1, z, 'heap_cap') for x, z in ((3, 4), (11, 11), (3, 11))]; drops_(g, (3, 7), (11, 5), (7, 12)); foes(g, ('puffcap', 3, 9), ('marrow_grub', 11, 8), ('mite', 6, 12))


@room('compost_pit', 'root_stair', kind='stair')
def root_stair(g):
    """A root as thick as a tree, with steps cut into it."""
    hole(g, rock=EARTH, ground=SOFT, top=15, rough=2); g.box(1, 8, 1, 13, 8, 13, 'ribwood'); g.cyl(7, 8, 7, 3, 1, 'air'); g.spiral(7, 1, 7, 3, 7, 'ribwood', pole='ribwood_log'); g.box(7, 1, 7, 7, 14, 7, 'ribwood_log')
    g.where(1, 9, 1, 13, 9, 13, lambda X, Y, Z: (np.hypot(X - 7, Z - 7) > 3.7) & (np.hypot(X - 7, Z - 7) < 4.6) & ~((Z < 7) & (abs(X - 7) < 2)), 'ribwood_wall'); g.box(6, 8, 1, 8, 8, 3, 'ribwood')
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): g.set(x, 5, z, LAMP); g.set(x, 13, z, LAMP); g.box(x, 14, z, x, 14, z, 'chain'); g.box(x, 6, z, x, 7, z, 'chain')
    frames(g, 'NESW'); frames(g, 'NESW', high=8); foes(g, ('mite', 12, 7))


@room('compost_pit', 'drum_floor', cells=(3, 3), kind='miniboss', tall=True)
def drum_floor(g):
    """A wide floor of trampled earth. The ring in the middle is the only place that never sinks."""
    hole(g, rock=EARTH, ground=SOFT, top=15, rough=2); g.where(1, 0, 1, 43, 0, 43, lambda X, Y, Z: np.hypot(X - 22, Z - 22) < 12.5, mix(('packed_mud', 5), ('coarse_dirt', 2))); g.where(1, 0, 1, 43, 0, 43, lambda X, Y, Z: abs(np.hypot(X - 22, Z - 22) - 12) < .7, 'weathered_bone')
    for a in range(8):
        x, z = 22 + 18.5 * math.cos(a * .7854 + .39), 22 + 18.5 * math.sin(a * .7854 + .39); limb(g, [(x, 0, z), (22 + (x - 22) * .95, 8, 22 + (z - 22) * .95), (22 + (x - 22) * .6, 13, 22 + (z - 22) * .6)], [1.5, 1.2, .7], OLD if a % 2 else 'ribwood_log'); hang(g, 22 + (x - 22) * .7, 13, 22 + (z - 22) * .7, 5)
    for x, z, h, r, m in ((4, 4, 7, 3, 0), (40, 5, 6, 3, 1), (5, 39, 6, 3, 1), (39, 39, 8, 3, 0)): cap(g, x, z, h, r, m)
    [husk(g, x, z, 2.4) for x, z in ((4, 14), (40, 29))]; g.mark(22, 1, 22, 'miniboss')
    drops_(g, (14, 14), (30, 14), (14, 30), (30, 30), l=9)
    [g.set(x, 0, z, 'shroomlight') for x in (7, 17, 27, 37) for z in (7, 17, 27, 37) if g.free(x, 1, z)]


@prefab('compost_crater', (85, 68, 93), base=(42, 22, 42))
def compost_crater(g):
    """A bowl of black earth with a spade in it that is higher than a tower. Yellow smoke lies over it."""
    G, c = 22, 42; R = lambda X, Z: np.hypot(X - c, Z - c); land(g, lambda X, Z: np.where(R(X, Z) < 41, np.where(R(X, Z) < 16, G - 13, np.minimum(G, G - 13 + (R(X, Z) - 16) * .72)), np.where((abs(X - c - 12) < 6) & (Z > c + 30), G, np.nan)), top=mix(('black_loam', 8), ('podzol', 1), ('soul_soil', 1)), deep=7, clear=16); r = np.random.default_rng(7)
    g.stairs(c, G - 12, c + 17, 13, 'ribwood', 'south', 5); g.box(c - 2, G, c + 30, c + 2, G, 92, ROAD); g.where(0, G - 13, 0, 84, G - 13, 60, lambda X, Y, Z: abs(R(X, Z) - 15) < .6, 'ribwood_log')
    for i in range(7):
        a = i * .9 - 2.9; x, z = c + math.cos(a) * 30, c + math.sin(a) * 30
        if abs(x - c) > 8 or z < c: limb(g, [(x, G - 9, z), (x + math.cos(a) * 2, G, z + math.sin(a) * 2), (x - math.cos(a) * 4, G + 8, z - math.sin(a) * 4)], [1.8, 1.5, .9], OLD)
    for _ in range(60):
        a, q = r.random() * 6.28, 17 + r.random() * 22; x, z = round(c + math.cos(a) * q), round(c + math.sin(a) * q); y = next((y for y in range(G + 3, G - 14, -1) if g.get(x, y, z) not in (None, 'air')), None); y and abs(x - c) > 3 and (g.get(x, y, z) or '').split(':')[-1] in ('black_loam', 'podzol', 'soul_soil') and g.soft(x, y + 1, z, ('heap_cap', 'brown_mushroom', 'red_mushroom', 'heap_cap', 'fern')[int(r.random() * 5)])
    for a in (.6, 2.2, 3.8, 5.4): x, z = round(c + math.cos(a) * 12), round(c + math.sin(a) * 12); g.set(x, G - 13, z, 'hay_block'); g.set(x, G - 12, z, 'campfire[lit=true,signal_fire=true]')
    limb(g, [(12, G - 4, 26), (15, G + 32, 23)], [1.6, 1.3], 'ribwood_log'); limb(g, [(11, G + 34, 17), (15, G + 32, 23), (19, G + 34, 29)], [1.2, 1.4, 1.2], 'ribwood_log'); limb(g, [(11, G + 34, 17), (12, G + 41, 21), (16, G + 41, 26), (19, G + 34, 29)], [1.2, 1.1, 1.1, 1.2], 'ribwood_log'); g.where(4, G - 14, 16, 18, G + 5, 38, lambda X, Y, Z: (abs(X - 11.6 - (Y - G) * .06) < 1.3) & (abs(Z - 27) < 8 - np.maximum(0, G - 8 - Y) * 1.1), 'giantiron_block')
    g.box(c - 3, G - 13, c - 3, c + 3, G - 13, c + 3, 'air'); g.walls(c - 4, G - 13, c - 4, c + 4, G - 13, c + 4, 'weathered_bone'); g.mark('down', c, G - 12, c)
    for x, z in ((c - 4, c - 4), (c + 4, c - 4), (c - 4, c + 4), (c + 4, c + 4)): g.box(x, G - 12, z, x, G - 10, z, 'ribwood_wall'); g.set(x, G - 9, z, LAMP)
    for x, z in ((c - 4, c + 34), (c + 4, c + 34), (c - 4, c + 44), (c + 4, c + 44)): y = next((y for y in range(G + 3, 0, -1) if g.get(x, y, z) not in (None, 'air')), G); g.set(x, y, z, 'marl_brick'); g.box(x, y + 1, z, x, y + 3, z, 'ribwood_wall'); g.set(x, y + 4, z, LAMP)
    for x, z in ((c - 3, c + 19), (c + 3, c + 27)): g.box(x, G - 12, z, x, G + 1, z, 'ribwood_log'); g.set(x, G + 2, z, LAMP)
    g.mark('own:smoke', c, G - 11, c + 1); g.box(c + 8, G, c + 41, c + 16, G, c + 49, GRASS); g.mark('waystation', c + 12, G + 1, c + 45)


dungeon('compost_pit', rooms=(9, 12), floors=(1, 2), depth=-32, outside='compost_crater', zones=['compost_land'], wall='black_loam', stairs='ribwood', boss='sexton')
