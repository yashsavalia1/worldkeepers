"""The rooms of the Sheepfold and the Wheel Quarry. Heel Lake is one open piece of land and stands in last_migration_builds.py."""
import math
import numpy as np
from wk import *
from rooms import *
from last_migration_builds import tie, windmill, POST

LAMP = 'amber_lamp'


def sides(g, doors):
    X, _, Z = g.size; return doors.split() if any(c.isdigit() for c in doors) else [s + str(i) for s in doors for i in range((X if s in 'NS' else Z) // 15)]


def frames(g, doors, post=POST, lamp=LAMP, high=0):
    """Two posts, a beam and a lamp around every place where a door may come."""
    X, _, Z = g.size
    for s in sides(g, doors):
        a, i = s[0], int(s[1:]) * 15; ns = a in 'NS'; q = 0 if a in 'NW' else (Z if ns else X) - 1; n = 1 if q == 0 else -1
        at = (lambda u, v, d=0: (i + u, high + v, q + d * n)) if ns else (lambda u, v, d=0: (q + d * n, high + v, i + u))
        for u in (5, 9):
            for v in range(1, 5): g.set(*at(u, v), post)
        for u in range(5, 10): g.set(*at(u, 5), f"rope_beam[axis={'x' if ns else 'z'}]")
        for u in (6, 7, 8): g.set(*at(u, 4), f"rope_beam[axis={'x' if ns else 'z'}]")
        if lamp: g.set(*at(7, 5), lamp)


def foes(g, *at):
    for name, x, z, *y in at: g.mark(x, y[0] if y else 1, z, f'foe:{name}')


def chest(g, x, z, facing='south', y=1): g.set(x, y, z, f'chest[facing={facing}]'); g.mark(x, y, z, 'chest')


# === The Sheepfold: dry stone walls under the open sky, hurdles, wool and hay ==========================================
STONE = mix(('road_slate', 5), ('cobblestone', 3), ('stone', 2), ('mossy_cobblestone', 2))
TURF = mix(('dusk_grass', 6), ('coarse_dirt', 2), ('grass_block', 2), ('road_earth', 1))
MUDDY = mix(('road_earth', 4), ('coarse_dirt', 3), ('packed_mud', 2), ('dusk_grass', 1))
RAIL = 'spruce_fence'


def fold(g, doors='NESW', ground=TURF, high=4):
    """Grass inside a dry stone wall. The top stones are uneven, as they are out in the hills."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground)
    for x in range(X):
        for z in range(Z):
            if x in (0, X - 1) or z in (0, Z - 1): h = high + (x * 5 + z * 11) % 7 // 5; g.box(x, 0, z, x, h, z, STONE); (x * 3 + z * 7) % 4 and g.set(x, h + 1, z, 'cobblestone_wall' if (x + z) % 3 else 'road_slate_slab[type=bottom]')
    frames(g, doors)


def barn(g, doors='NESW', wall='board_red', roof='slate_shingle', ground='spruce_planks', along='x'):
    """A low barn. The roof climbs half a block for every step and stays inside the room."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground); g.walls(0, 1, 0, X - 1, 4, Z - 1, wall); g.walls(0, 1, 0, X - 1, 1, Z - 1, STONE)
    for x in range(0, X, 7): [g.box(x, 1, z, x, 4, z, POST) for z in (0, Z - 1)]
    for z in range(0, Z, 7): [g.box(x, 1, z, x, 4, z, POST) for x in (0, X - 1)]
    W, L = (Z, X) if along == 'x' else (X, Z); put = (lambda a, y, b, m: g.set(b, y, a, m)) if along == 'x' else (lambda a, y, b, m: g.set(a, y, b, m))
    for a in range(W):
        t = min(a, W - 1 - a, 5); y = 5 + t // 2
        for b in range(L): put(a, y, b, f"{roof}_slab[type={'top' if t % 2 else 'bottom'}]")
        for b in (0, L - 1): [put(a, j, b, wall) for j in range(5, y)]
    for b in range(0, L, 7):
        for a in range(1, W - 1): put(a, 5 if min(a, W - 1 - a) > 1 else 4, b, f"rope_beam[axis={'z' if along == 'x' else 'x'}]")
        if 0 < b < L - 1: put(W // 2, 4, b, LAMP)
    frames(g, doors)


def post(g, x, z, h=3): g.box(x, 1, z, x, h, z, RAIL); g.set(x, h + 1, z, LAMP)


def hurdle(g, x0, z0, x1, z1): g.box(x0, 1, z0, x1, 1, z1, RAIL)


def wool(g, x, z, c='white'): g.set(x, 1, z, f'{c}_wool')


@room('sheepfold', 'fold_gate', kind='entrance')
def fold_gate(g):
    """The gate where the sheep were counted in the evening."""
    fold(g, ground=MUDDY)
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): g.box(x - 1, 1, z - 1, x + 1, 1, z + 1, STONE); g.set(x, 2, z, STONE); g.set(x, 3, z, LAMP)
    hurdle(g, 4, 2, 4, 4); hurdle(g, 10, 10, 10, 12); g.box(11, 1, 4, 12, 1, 4, 'hay_block'); g.set(3, 1, 10, 'barrel[facing=up]'); foes(g, ('bellwether', 5, 11), ('heeler', 9, 3))


@room('sheepfold', 'round_pen')
def round_pen(g):
    """A round pen with four gaps and a hay stack in the middle."""
    fold(g); g.disc(7, 0, 7, 5, MUDDY); g.where(1, 1, 1, 13, 1, 13, lambda X, Y, Z: (abs(np.hypot(X - 7, Z - 7) - 5) < .6) & (abs(X - 7) > 1) & (abs(Z - 7) > 1), RAIL)
    g.disc(7, 1, 7, 1, 'hay_block'); g.set(7, 2, 7, 'hay_block'); [post(g, x, z) for x, z in ((1, 1), (13, 13))]; foes(g, ('heeler', 4, 7), ('heeler', 10, 7), ('heeler', 7, 11), ('bellwether', 7, 4))


@room('sheepfold', 'lamb_pens')
def lamb_pens(g):
    """Four small pens for the lambs and a cross of ways between them."""
    fold(g)
    for x0, z0, c in ((1, 1, 'white'), (10, 1, 'light_gray'), (1, 10, 'brown'), (10, 10, 'white')):
        g.box(x0, 0, z0, x0 + 3, 0, z0 + 3, 'hay_block' if c == 'brown' else MUDDY); x = 4 if x0 == 1 else 10; z = 4 if z0 == 1 else 10; hurdle(g, x, z0, x, z0 + 3); hurdle(g, x0, z, x0 + 3, z); g.set(x, 1, z0 + (1 if z0 == 1 else 2), 'spruce_fence_gate[facing=east,open=true]'); g.set(1 if x0 == 1 else 13, 1, 1 if z0 == 1 else 13, 'water_cauldron[level=3]'); wool(g, 2 if x0 == 1 else 12, 1 if z0 == 1 else 13, c)
    [g.set(x, 2, z, LAMP) for x, z in ((4, 4), (10, 10))]; foes(g, ('bellwether', 2, 2), ('bellwether', 12, 12), ('heeler', 7, 7), ('heeler', 7, 3))


@room('sheepfold', 'shearing_barn', cells=(2, 1))
def shearing_barn(g):
    """Six places to shear a sheep, and the wool of the last day still lies there."""
    barn(g, wall='board_red')
    for x in (3, 11, 18, 26):
        g.box(x - 1, 0, 2, x + 1, 0, 4, 'stripped_oak_log[axis=x]'); g.box(x - 1, 0, 10, x + 1, 0, 12, 'stripped_oak_log[axis=x]')
        for z in (1, 13): wool(g, x, z, ('white', 'light_gray', 'white', 'brown')[x % 4]); g.set(x + 1, 1, z, 'white_wool')
        g.set(x, 1, 3, 'white_carpet'); g.set(x, 1, 11, 'white_carpet')
    g.box(14, 1, 1, 15, 2, 2, 'white_wool'); g.box(14, 1, 12, 15, 1, 13, 'light_gray_wool'); g.box(12, 1, 6, 12, 1, 8, 'grindstone[face=floor,facing=east]'); g.set(12, 1, 7, 'air'); g.set(17, 1, 6, 'loom'); chest(g, 28, 13, 'west')
    foes(g, ('heeler', 6, 7), ('heeler', 15, 9), ('heeler', 23, 6), ('bellwether', 26, 9))


@room('sheepfold', 'wool_store', kind='treasure', doors='NSE')
def wool_store(g):
    """Bales up to the roof, sorted by colour. The dogs did the sorting."""
    barn(g, 'NSE', wall='board_blue', roof='tread_felt', along='z')
    for z, c, h in ((1, 'white', 3), (3, 'light_gray', 3), (5, 'gray', 2), (9, 'brown', 3), (11, 'red', 2), (13, 'black', 3)): g.box(1, 1, z, 3, h, z, f'{c}_wool'); g.set(1, h + 1, z, 'harness') if h == 2 else None
    g.box(12, 1, 1, 13, 2, 3, 'white_wool'); g.box(12, 1, 12, 13, 1, 13, 'red_wool'); g.set(12, 2, 13, 'yellow_wool'); chest(g, 4, 7, 'east'); chest(g, 13, 11, 'west'); chest(g, 11, 2, 'south'); foes(g, ('heeler', 7, 8), ('heeler', 9, 11))


@room('sheepfold', 'bramble_lane', kind='trap')
def bramble_lane(g):
    """Thorn hedges with a crooked way through them. A dog waits at the bend."""
    fold(g, ground=mix(('dusk_grass', 5), ('podzol', 2), ('coarse_dirt', 1))); way = np.zeros((15, 15), bool)
    for ax in (0, 1):
        for t in np.linspace(0, 1, 80): u = 1 + 12 * t; v = 7 + math.sin(t * math.pi * 2) * 2.4; x, z = (u, v) if ax else (v, u); way[max(1, int(x) - 1):int(x) + 2, max(1, int(z) - 1):int(z) + 2] = True
    for x in range(1, 14):
        for z in range(1, 14): way[x, z] or g.set(x, 1, z, 'sweet_berry_bush[age=3]' if (x * 3 + z * 5) % 3 else 'azalea_leaves[persistent=true]')
    g.box(1, 1, 1, 2, 1, 1, 'air'); g.box(1, 1, 2, 3, 1, 3, 'air'); g.box(3, 1, 3, 5, 1, 4, 'air'); chest(g, 1, 1, 'south'); [post(g, x, z) for x, z in ((13, 1), (1, 13))]; foes(g, ('heeler', 7, 7), ('heeler', 9, 5))


@room('sheepfold', 'hurdle_maze', kind='trap')
def hurdle_maze(g):
    """Narrow stalls for counting. Whoever is in there meets every dog one by one."""
    fold(g, ground=MUDDY)
    for z in (3, 5, 9, 11): hurdle(g, 1, z, 13, z)
    for x in (4, 10): g.box(x, 1, 1, x, 1, 13, 'air'); hurdle(g, x, 1, x, 13)
    for x, z in ((2, 3), (7, 3), (12, 5), (7, 5), (2, 9), (7, 9), (12, 11), (7, 11), (4, 7), (10, 7), (4, 2), (10, 12), (4, 12), (10, 2), (4, 4), (10, 10), (4, 10), (10, 4)): g.set(x, 1, z, 'air')
    for x, z in ((4, 5), (10, 9), (4, 9), (10, 5)): g.set(x, 2, z, LAMP)
    chest(g, 13, 1, 'west'); foes(g, ('heeler', 2, 7), ('heeler', 12, 7), ('heeler', 7, 4), ('heeler', 7, 10))


@room('sheepfold', 'shepherds_hut', kind='rest')
def shepherds_hut(g):
    """Somebody slept here every spring. The stove is still warm."""
    barn(g, wall='board_green', roof='red_felt'); g.bed(2, 1, 2, 'south', 'green', side=False); g.set(4, 1, 1, 'barrel[facing=up]'); g.set(4, 2, 1, 'candle[candles=3,lit=true]')
    g.box(11, 1, 1, 13, 3, 1, 'bricks'); g.set(12, 1, 2, 'campfire[lit=true]'); g.set(12, 2, 1, 'air'); g.box(12, 4, 1, 12, 5, 1, 'bricks'); g.set(10, 1, 1, 'water_cauldron[level=3]'); g.table(3, 1, 11, 2, 1, 'spruce'); g.rug(5, 1, 6, 9, 9, 'green', 'white'); g.set(13, 1, 12, 'loom'); g.set(13, 1, 11, 'white_wool'); [g.set(1, 1, z, 'potted_fern') for z in (5, 10)]; chest(g, 13, 13, 'west')


@room('sheepfold', 'dog_kennels')
def dog_kennels(g):
    """A row of kennels, a heap of bones. Nobody is asleep."""
    fold(g, ground=MUDDY)
    for k, (x, z) in enumerate(((2, 2), (11, 2), (2, 11), (11, 11))):
        f = 1 if z == 2 else -1; g.box(x - 1, 1, z - 1, x + 1, 2, z + 1, ('board_red', 'board_blue', 'board_ochre', 'board_green')[k]); g.box(x, 1, z, x, 1, z + f, 'air'); g.set(x, 2, z + f, 'board_bone'); [g.set(x + i, 3, z + j, f"slate_shingle_stairs[facing={'east' if i < 0 else 'west'}]" if i else 'slate_shingle') for i in (-1, 0, 1) for j in (-1, 0, 1)]
    g.set(7, 1, 7, 'bone_block[axis=x]'); g.set(8, 1, 7, 'bone_block[axis=z]'); g.set(7, 1, 8, 'bone_block[axis=y]'); g.set(5, 1, 9, 'water_cauldron[level=3]'); g.set(5, 1, 5, RAIL); g.set(5, 2, 5, LAMP); g.set(9, 1, 10, RAIL); g.set(9, 2, 10, LAMP)
    foes(g, ('heeler', 2, 4), ('heeler', 11, 4), ('heeler', 2, 9), ('heeler', 11, 9))


@room('sheepfold', 'old_oak', cells=(2, 2), tall=True)
def old_oak(g):
    """The tree all the sheep stood under when it rained."""
    fold(g); g.tree(14, 1, 14, 'oak', 11); g.cone(14, 1, 14, 2, 3, 'oak_wood', 1)
    for a in range(12): x, z = 14 + 5.6 * math.cos(a * .524), 14 + 5.6 * math.sin(a * .524); a % 3 and g.set(round(x), 1, round(z), f"spruce_stairs[facing={'west' if x < 14 and abs(x - 14) > abs(z - 14) else 'east' if abs(x - 14) > abs(z - 14) else 'north' if z < 14 else 'south'}]")
    for x, z in ((4, 4), (24, 5), (5, 24), (24, 24)): post(g, x, z, 4)
    g.box(2, 1, 12, 3, 2, 14, 'hay_block'); g.box(25, 1, 15, 26, 1, 17, 'hay_block'); g.rocks(23, 1, 9, 2, STONE); [g.soft(x, 1, z, 'poppy' if (x + z) % 2 else 'oxeye_daisy') for x in range(4, 26, 3) for z in range(3, 27, 5) if (x * z) % 3 and x not in (6, 7, 8, 21, 22, 23)]
    chest(g, 2, 27, 'north'); foes(g, ('heeler', 7, 10), ('heeler', 20, 9), ('heeler', 9, 20), ('heeler', 21, 19), ('bellwether', 18, 22), ('bellwether', 10, 7))


@room('sheepfold', 'well_yard')
def well_yard(g):
    """The well in the middle, troughs along the wall."""
    fold(g, ground=mix(('road_slab_stone', 4), ('road_earth', 2), ('dusk_grass', 1))); g.box(6, 1, 6, 8, 1, 8, STONE); g.set(7, 1, 7, 'water'); [g.box(x, 2, 7, x, 4, 7, RAIL) for x in (6, 8)]; g.box(5, 5, 6, 9, 5, 8, 'slate_shingle_slab[type=bottom]'); g.set(7, 4, 7, LAMP)
    for z in (2, 4, 10, 12): g.set(1, 1, z, 'water_cauldron[level=3]'); g.set(13, 1, z, 'hay_block' if z % 4 else 'water_cauldron[level=3]')
    chest(g, 2, 13, 'north'); foes(g, ('heeler', 3, 7), ('heeler', 11, 7), ('bellwether', 7, 11))


@room('sheepfold', 'hay_barn', cells=(1, 2), kind='treasure')
def hay_barn(g):
    """Hay to the rafters, and something hidden behind it."""
    barn(g, wall='board_ochre', roof='slate_shingle', along='z', ground=mix(('spruce_planks', 4), ('hay_block', 1)))
    for x0, z0, x1, z1, h in ((1, 1, 3, 4, 3), (11, 1, 13, 3, 2), (1, 11, 3, 13, 2), (11, 10, 13, 13, 3), (1, 17, 2, 19, 3), (11, 16, 13, 18, 2), (1, 25, 3, 28, 2), (12, 25, 13, 28, 3)): g.box(x0, 1, z0, x1, h, z1, 'hay_block'); g.set(x0 + 1, h + 1, z0 + 1, 'hay_block')
    chest(g, 13, 14, 'west'); chest(g, 1, 14, 'east'); chest(g, 4, 28, 'north'); foes(g, ('heeler', 7, 9), ('heeler', 7, 18), ('heeler', 8, 25))


@room('sheepfold', 'cheese_house', kind='treasure', doors='NW')
def cheese_house(g):
    """Round cheeses on long boards. One has been bitten by something very big."""
    barn(g, 'NW', wall='bone_plaster', roof='red_felt', ground='road_slab_stone')
    for z in (3, 11):
        g.box(4, 1, z, 11, 1, z, 'spruce_slab[type=top]'); [g.set(x, 2, z, 'yellow_carpet' if x % 3 == 0 else 'candle_cake[lit=true]' if x % 5 == 0 else 'cake') for x in range(4, 12, 1) if x % 2]
    g.box(13, 1, 5, 13, 1, 9, 'yellow_concrete'); g.box(13, 2, 6, 13, 2, 8, 'yellow_concrete'); g.set(13, 1, 7, 'air'); g.set(13, 2, 7, 'yellow_concrete'); g.set(1, 1, 13, 'water_cauldron[level=3]'); g.set(2, 1, 13, 'barrel[facing=up]'); chest(g, 12, 13, 'north'); chest(g, 13, 1, 'west'); foes(g, ('heeler', 8, 7))


@room('sheepfold', 'feeding_yard', cells=(2, 1))
def feeding_yard(g):
    """Long racks of hay. Everybody has a place, says the dog."""
    fold(g, ground=MUDDY)
    for z in (4, 10):
        for x0 in (3, 18): g.box(x0, 1, z, x0 + 8, 1, z, 'hay_block'); [g.set(x, 2, z, RAIL) for x in (x0, x0 + 4, x0 + 8)]; g.set(x0 + 4, 3, z, LAMP)
    g.box(14, 1, 2, 15, 1, 3, STONE); g.set(14, 2, 2, STONE); g.set(15, 1, 12, 'water_cauldron[level=3]'); g.set(14, 1, 12, 'water_cauldron[level=3]'); chest(g, 28, 1, 'west')
    foes(g, ('heeler', 7, 7), ('heeler', 14, 7), ('heeler', 22, 7), ('bellwether', 5, 2), ('bellwether', 24, 12), ('bellwether', 20, 2))


@room('sheepfold', 'three_walls', cells=(3, 3), kind='miniboss', tall=True)
def three_walls(g):
    """Three round walls, one inside the other, each with one gap. The dog lies in the middle."""
    fold(g, ground=TURF); c = 22; ang = lambda X, Z: np.degrees(np.arctan2(Z - c, X - c)) % 360
    for r, gap, h in ((20, 0, 3), (16, 140, 3), (12, 280, 4)):
        wall = lambda X, Y, Z, r=r, gap=gap: (abs(np.hypot(X - c, Z - c) - r) < .75) & (abs((ang(X, Z) - gap + 180) % 360 - 180) > 130 / r)
        g.where(2, 1, 2, 42, h, 42, wall, STONE); g.where(2, h + 1, 2, 42, h + 1, 42, lambda X, Y, Z, w=wall: w(X, Y, Z) & ((X * 3 + Z * 5) % 4 > 0), 'cobblestone_wall')
        for s in (-1, 1): a = math.radians(gap + s * (130 / r + 3)); x, z = round(c + r * math.cos(a)), round(c + r * math.sin(a)); g.box(x, 1, z, x, h + 1, z, POST); g.set(x, h + 2, z, LAMP)
    g.where(1, 0, 1, 43, 0, 43, lambda X, Y, Z: np.hypot(X - c, Z - c) < 11.3, MUDDY); g.where(1, 0, 1, 43, 0, 43, lambda X, Y, Z: np.hypot(X - c, Z - c) < 3, 'hay_block')
    for x, z in ((3, 3), (41, 3), (3, 41), (41, 41)): g.rocks(x, 1, z, 1.6, STONE); g.box(x, 1, z, x, 2, z, STONE); g.set(x, 3, z, LAMP)
    for a in (40, 160, 280): x, z = round(c + 10 * math.cos(math.radians(a))), round(c + 10 * math.sin(math.radians(a))); g.set(x, 1, z, RAIL); g.set(x, 2, z, RAIL); g.set(x, 3, z, LAMP)
    foes(g, ('heeler', 40, 14), ('heeler', 4, 25), ('heeler', 22, 36)); g.mark(c, 1, c, 'miniboss')


@prefab('sheepfold_gate', (43, 40, 27), base=(21, 3, 0))
def sheepfold_gate(g):
    """Two round stone towers, a windmill and a flock of lamps: one sees it from hill to hill."""
    c, y = 21, 3; g.where(0, y, 0, 42, y, 26, lambda X, Y, Z: np.hypot((X - c) * .75, Z) < 20 + 2 * g.noise(X * 1. + 0 * Z, Z * 1. + 0 * X, 6), TURF); g.box(c - 1, y, 0, c + 1, y, 26, mix(('road_earth', 5), ('gravel', 1)))
    for x in (c - 7, c + 7): g.cone(x, y - 2, 4, 3.4, 12, STONE, 2.6); g.cyl(x, y + 10, 4, 3, 1, 'rope_beam[axis=x]'); g.cone(x, y + 11, 4, 3.6, 5, 'red_felt'); g.box(x, y + 6, 7, x, y + 7, 7, LAMP); g.set(x, y + 9, 4, LAMP)
    for x0, x1 in ((2, c - 11), (c + 11, 40)):
        for x in range(x0, x1 + 1): h = 2 + (x * 5) % 3 // 2; g.box(x, y - 1, 5, x, y + h, 5, STONE); g.set(x, y + h + 1, 5, 'cobblestone_wall')
    windmill(g, 6, y + 1, 14, 20, 'sail_cloth', 'south', .4)
    for x, z in ((c - 4, 9), (c + 4, 9), (c - 4, 17), (c + 4, 17)): g.box(x, y + 1, z, x, y + 3, z, RAIL); g.set(x, y + 4, z, LAMP)
    for z in range(10, 17): z % 3 and (g.set(c - 4, y + 1, z, RAIL), g.set(c + 4, y + 1, z, RAIL))
    g.mark('mob:bellwether:3', c - 8, y + 1, 18); g.mark('door', c, y + 1, 0); g.disc(c + 13, y, 17, 6, TURF); g.box(c + 9, y, 13, c + 17, y, 21, TURF); g.mark('waystation:sheepfold', c + 13, y + 1, 17)


dungeon('sheepfold', rooms=(9, 12), floors=(1, 1), depth=0, outside='sheepfold_gate', wall='road_slate', stairs='road_slate', boss='drover')


# === The Wheel Quarry: orange rock, wooden props, and carts, carts, carts ===============================================
ROCK = mix(('shelf_rock', 16), ('orange_terracotta', 1), ('shelf_earth', 1))
DIRT = mix(('shelf_earth', 5), ('road_earth', 2), ('gravel', 1), ('coarse_dirt', 1))
WHEEL = 'rope_beam'


def pit(g, doors='NESW', ground=DIRT, top=7, props=True):
    """Rough orange rock, wooden props in the corners, a lamp on each."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, top, Z - 1, ROCK); x, z = np.meshgrid(np.arange(X), np.arange(Z), indexing='ij'); n = g.noise(x * 1., z * 1., 5, X + Z); edge = np.minimum.reduce([x, z, X - 1 - x, Z - 1 - z]); near = np.zeros(x.shape, bool)
    for s in sides(g, doors): i = int(s[1:]) * 15; a = (slice(i + 5, i + 10), slice(0, 5) if s[0] == 'N' else slice(Z - 5, Z)) if s[0] in 'NS' else (slice(0, 5) if s[0] == 'W' else slice(X - 5, X), slice(i + 5, i + 10)); near[a] = True
    free = (edge >= 1) & ((edge > 1 + (n > .25)) | near); g.where(0, 1, 0, X - 1, top - 1, Z - 1, lambda *_: np.broadcast_to(free[:, None, :], (X, top - 1, Z)), 'air'); g.where(0, 0, 0, X - 1, 0, Z - 1, lambda *_: free[:, None, :], ground); rough = free & (n > .1) & (edge > 0)
    g.where(0, top - 1, 0, X - 1, top - 1, Z - 1, lambda *_: rough[:, None, :], ROCK)
    if props:
        for cx in range(0, X, 15):
            for cz in range(0, Z, 15):
                for a, b in ((3, 3), (11, 3), (3, 11), (11, 11)): g.box(cx + a, 1, cz + b, cx + a, top - 1, cz + b, POST); g.set(cx + a, top - 2, cz + b + (1 if b == 3 else -1), LAMP); g.set(cx + a, top - 1, cz + b + (1 if b == 3 else -1), 'chain')
    frames(g, doors)


def wheel(g, x, y, z, axis='z', r=2):
    """A cart wheel with spokes, standing or leaning against something."""
    g.ring(x, y, z, r, 'rope_beam', axis=axis); d = (1, 0) if axis == 'z' else (0, 1)
    for k in range(-r + 1, r): g.set(x + d[0] * k, y, z + d[1] * k, 'spruce_fence'); g.set(x, y + k, z, 'spruce_fence')
    g.set(x, y, z, 'harness')


def wreck(g, x, z, long='x', loot=True):
    """A cart without its wheels, five long. One may look into the box on it."""
    dx, dz = (1, 0) if long == 'x' else (0, 1); sx, sz = dz, dx
    for k in range(-2, 3):
        for s in (-1, 0, 1): g.set(x + dx * k + sx * s, 1, z + dz * k + sz * s, 'spruce_slab[type=top]' if s == 0 else f"spruce_stairs[facing={'south' if long == 'x' and s < 0 else 'north' if long == 'x' else 'east' if s < 0 else 'west'},half=top]")
    g.set(x - dx * 2, 2, z - dz * 2, 'packing_crate[axis=y]'); g.set(x + dx * 2, 2, z + dz * 2, 'spruce_fence'); g.set(x + dx * 2 + sx, 2, z + dz * 2 + sz, 'spruce_fence')
    if loot: g.set(x, 2, z, 'broken_cart'); g.mark(x, 2, z, 'chest')


@room('quarry', 'lift_foot', kind='entrance')
def lift_foot(g):
    """Where the lift sets one down. Guide rails, a bell and a heap of broken spokes."""
    g.box(0, 0, 0, 14, 7, 14, ROCK); g.box(1, 1, 1, 13, 6, 13, 'air'); g.box(1, 0, 1, 13, 0, 13, DIRT); g.box(4, 0, 4, 10, 0, 10, 'spruce_planks'); g.walls(4, 0, 4, 10, 0, 10, 'rope_beam[axis=x]'); frames(g, 'NESW')
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): g.box(x, 1, z, x, 6, z, POST); g.set(x, 5, z + (1 if z == 2 else -1), LAMP); g.set(x, 6, z + (1 if z == 2 else -1), 'chain')
    g.set(3, 1, 3, 'lift_crank'); g.set(3, 1, 12, 'bell[attachment=floor]'); g.set(12, 1, 11, 'packing_crate[axis=y]'); g.set(11, 1, 12, 'packing_crate[axis=x]'); g.set(12, 2, 11, 'spruce_fence'); g.mark(7, 1, 7, 'own:lift_foot')


@room('quarry', 'cart_heap', kind='treasure')
def cart_heap(g):
    """Four carts thrown on a heap. Something has bitten the wheels off, but not all."""
    pit(g, props=False); wreck(g, 4, 3); wreck(g, 11, 11, 'x'); wreck(g, 3, 11, 'z'); wheel(g, 12, 3, 2)
    [(g.set(x, 6, z, 'chain'), g.set(x, 5, z, LAMP)) for x, z in ((4, 5), (10, 9), (7, 7))]; foes(g, ('treadworm', 7, 5), ('strap_cutter', 7, 11))


@room('quarry', 'wheel_store', kind='treasure', doors='NES')
def wheel_store(g):
    """Wheels of every size along the walls, chalk numbers above them."""
    pit(g, 'NES'); [g.box(1, y, 1, 1, y, 13, 'board_ochre') for y in range(1, 6)]
    for z in (3, 7, 11): wheel(g, 2, 3, z, 'x')
    g.box(5, 1, 13, 5, 1, 13, 'packing_crate[axis=y]'); chest(g, 12, 2, 'south'); chest(g, 12, 12, 'north'); chest(g, 4, 2, 'south'); foes(g, ('strap_cutter', 8, 5), ('strap_cutter', 8, 10))


@room('quarry', 'saw_yard')
def saw_yard(g):
    """A block of stone, half cut, and the saw is still in it."""
    pit(g); g.box(5, 1, 6, 9, 3, 8, 'road_slab_stone'); g.box(7, 2, 5, 7, 5, 9, 'iron_bars'); g.box(7, 5, 5, 7, 5, 9, 'rope_beam[axis=z]'); g.set(5, 1, 10, 'road_slab_stone_slab[type=bottom]'); g.set(9, 1, 4, 'gravel'); g.set(2, 1, 6, 'stonecutter[facing=east]'); g.box(12, 1, 6, 12, 2, 8, 'road_slab_stone')
    foes(g, ('treadworm', 4, 7), ('treadworm', 10, 11), ('strap_cutter', 10, 4))


@room('quarry', 'cart_road', cells=(2, 1))
def cart_road(g):
    """The road on which the carts went up. It stopped being used in one evening."""
    pit(g); [g.box(x, 0, 6, x, 0, 8, 'spruce_planks') for x in range(1, 29, 2)]; g.box(1, 0, 6, 28, 0, 6, 'packed_mud'); g.box(1, 0, 8, 28, 0, 8, 'packed_mud')
    wreck(g, 8, 3); wreck(g, 20, 11); wheel(g, 15, 3, 13); g.set(25, 1, 3, 'packing_crate[axis=y]'); g.set(26, 1, 3, 'packing_crate[axis=x]'); g.set(26, 2, 3, 'packing_crate[axis=y]')
    foes(g, ('strap_cutter', 13, 7), ('treadworm', 20, 7), ('strap_cutter', 25, 8), ('treadworm', 6, 9))


@room('quarry', 'worm_tunnel', cells=(1, 2))
def worm_tunnel(g):
    """Round as a pipe and polished smooth: something big goes through here every day."""
    X, Z = 15, 30; g.box(0, 0, 0, 14, 7, 29, ROCK); g.where(1, 1, 1, 13, 6, 28, lambda X, Y, Z: ((X - 7 - 2 * np.sin(Z / 4.5)) / 4.4) ** 2 + (np.maximum(0, Y - 1.5) / 5) ** 2 < 1, 'air')
    for s in sides(g, 'NESW'): i = int(s[1:]) * 15 + 7; g.box(*{'N': (6, 1, 1, 8, 3, 5), 'S': (6, 1, 24, 8, 3, 28), 'W': (1, 1, i - 1, 7, 3, i + 1), 'E': (7, 1, i - 1, 13, 3, i + 1)}[s[0]], 'air')
    f = g.a[:, 1, :] == g.id('air'); g.where(0, 0, 0, 14, 0, 29, lambda *_: f[:, None, :], mix(('packed_mud', 4), ('shelf_earth', 2)))
    for z in range(3, 28, 6): x = round(7 + 2 * math.sin(z / 4.5)); y = max(y for y in range(1, 7) if g.free(x, y, z)); g.set(x, y, z, LAMP)
    for z in (6, 18, 24): x = round(7 + 2 * math.sin(z / 4.5)); g.soft(x - 3, 1, z, 'bone_block[axis=z]'); g.soft(x + 3, 1, z + 1, 'spruce_fence')
    frames(g, 'NESW', lamp=None); foes(g, ('treadworm', 8, 5), ('treadworm', 6, 14), ('treadworm', 7, 25))


@room('quarry', 'wheel_forge', kind='rest')
def wheel_forge(g):
    """A smithy for iron tyres. It is warm, and it is quiet for once."""
    pit(g); g.box(5, 1, 1, 9, 1, 2, 'bricks'); [g.set(x, 2, 1, 'bricks') for x in (5, 9)]
    g.box(1, 1, 5, 2, 3, 5, 'bricks'); g.box(1, 1, 9, 2, 3, 9, 'bricks'); g.box(1, 4, 5, 2, 4, 9, 'bricks'); g.box(1, 1, 6, 1, 3, 8, 'magma_block'); g.box(5, 1, 1, 9, 2, 2, 'air')
    g.set(5, 1, 7, 'anvil[facing=north]'); g.set(5, 1, 10, 'water_cauldron[level=3]'); g.set(12, 1, 6, 'smithing_table'); g.set(12, 1, 7, 'grindstone[face=floor,facing=west]'); wheel(g, 11, 3, 12); g.set(12, 1, 9, 'spruce_stairs[facing=east]'); chest(g, 12, 4, 'west')


@room('quarry', 'grease_floor', kind='trap')
def grease_floor(g):
    """Somebody has spilled a whole barrel of wheel grease. One slides, the others do not."""
    pit(g, ground=DIRT); g.where(1, 0, 1, 13, 0, 13, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < 5.2 + g.noise(X * 1. + 0 * Z, Z * 1. + 0 * X, 4), 'spilled_grease')
    for x, z in ((5, 5), (9, 9)): g.set(x, 1, z, 'barrel[facing=up]')
    g.set(9, 1, 5, 'barrel[facing=east]'); chest(g, 12, 2, 'south'); foes(g, ('strap_cutter', 5, 9), ('strap_cutter', 10, 7), ('treadworm', 7, 3))


@room('quarry', 'block_rows')
def block_rows(g):
    """Cut stones in rows, higher than a head. One hears the worms before one sees them."""
    pit(g, props=False)
    for x, z, h in ((3, 3, 3), (3, 5, 2), (5, 3, 2), (10, 2, 3), (11, 4, 2), (9, 4, 2), (3, 10, 2), (4, 12, 3), (11, 10, 3), (10, 12, 2), (12, 12, 2), (5, 10, 2)): g.box(x, 1, z, x + 1, h, z, 'road_slab_stone'); g.set(x, h + 1, z, 'road_slab_stone_slab[type=bottom]') if h == 2 else None
    [(g.set(x, 6, z, 'chain'), g.set(x, 5, z, LAMP)) for x, z in ((7, 7), (7, 3), (3, 7), (11, 7), (7, 11))]; foes(g, ('treadworm', 7, 5), ('treadworm', 8, 9), ('strap_cutter', 5, 7))


@room('quarry', 'crane_hall', cells=(2, 2), tall=True)
def crane_hall(g):
    """A crane as tall as a house. Its hook still holds the last stone, and the Strap Cutters like it up there."""
    pit(g, top=15, props=False); c = 14
    for x, z in ((11, 11), (17, 11), (11, 17), (17, 17)): g.line((x, 1, z), (c + (x - c) // 3, 13, c + (z - c) // 3), POST, .4)
    g.box(4, 13, c, 25, 13, c, 'rope_beam[axis=x]'); g.box(6, 7, c, 6, 12, c, 'chain'); g.box(5, 5, c - 1, 7, 6, c + 1, 'road_slab_stone'); g.box(23, 10, c, 23, 12, c, 'chain'); g.set(23, 9, c, LAMP); g.set(6, 4, c, LAMP)
    for x, z in ((3, 3), (25, 4), (4, 25), (25, 25)): g.box(x, 1, z, x, 6, z, POST); g.set(x, 7, z, LAMP)
    g.box(16, 1, 3, 19, 3, 3, 'road_slab_stone'); g.box(3, 1, 16, 3, 2, 19, 'road_slab_stone'); wreck(g, 22, 22); wreck(g, 5, 9, 'z'); wheel(g, 10, 3, 26)
    foes(g, ('strap_cutter', 9, 7), ('strap_cutter', 20, 9), ('strap_cutter', 9, 20), ('treadworm', 20, 16), ('treadworm', 14, 22))


@room('quarry', 'walker_stable', kind='rest')
def walker_stable(g):
    """The Walkers that pulled the carts slept here. Their straw is still soft."""
    pit(g, ground=mix(('shelf_earth', 3), ('hay_block', 1))); [g.box(x, 1, z, x + 1, 1, z, 'hay_block') for x, z in ((2, 4), (11, 4), (2, 10), (11, 10))]; [g.set(x, 1, z, 'water_cauldron[level=3]') for x, z in ((2, 6), (12, 6))]
    g.set(7, 1, 7, 'campfire[lit=true]'); g.set(5, 1, 7, 'stripped_oak_log[axis=z]'); g.set(9, 1, 7, 'stripped_oak_log[axis=z]'); g.box(2, 1, 8, 2, 3, 8, 'harness'); chest(g, 12, 8, 'west')


@room('quarry', 'gnawed_hall', cells=(2, 1))
def gnawed_hall(g):
    """Carts with bite marks as wide as a door."""
    pit(g, props=False); wreck(g, 5, 10); wreck(g, 14, 3); wreck(g, 24, 11, loot=False); wheel(g, 25, 3, 2); g.sphere(24, 2, 11, 1.4, 'air')
    [(g.set(x, 6, z, 'chain'), g.set(x, 5, z, LAMP)) for x in (4, 11, 18, 25) for z in (5, 9)]; [g.set(x, 1, z, 'bone_block[axis=x]') for x, z in ((10, 11), (18, 10), (20, 3))]
    foes(g, ('treadworm', 7, 6), ('treadworm', 13, 8), ('treadworm', 22, 6), ('strap_cutter', 17, 6))


@room('quarry', 'foremans_office', kind='treasure', doors='SW')
def foremans_office(g):
    """A wooden office in the rock. The board says: 0 days since a cart was eaten."""
    g.hollow(0, 0, 0, 14, 7, 14, 'board_ochre', floor='spruce_planks', roof='spruce_planks'); [g.box(x, 1, z, x, 6, z, POST) for x in (0, 7, 14) for z in (0, 7, 14) if x in (0, 14) or z in (0, 14)]; frames(g, 'SW')
    g.table(5, 1, 3, 4, 2, 'spruce'); g.set(6, 2, 3, 'candle[candles=4,lit=true]'); g.box(4, 3, 0, 10, 5, 0, 'black_concrete'); g.box(5, 4, 0, 6, 4, 0, 'white_concrete'); g.shelf(13, 1, 4, 4, 3, 'west'); g.rug(4, 1, 6, 10, 10, 'orange', 'yellow'); g.hanging_lamp(4, 6, 10, 1, LAMP); g.hanging_lamp(10, 6, 5, 1, LAMP); g.set(1, 1, 1, 'barrel[facing=up]'); g.set(1, 1, 2, 'barrel[facing=east]')
    chest(g, 12, 12, 'north'); chest(g, 2, 1, 'south'); foes(g, ('strap_cutter', 8, 8), ('strap_cutter', 11, 9))


@room('quarry', 'cart_ramp', kind='stair')
def cart_ramp(g):
    """A wooden ramp down to the lower part of the quarry."""
    pit(g, top=15, props=False); g.box(1, 8, 1, 13, 8, 13, 'spruce_planks'); g.walls(1, 8, 1, 13, 8, 13, 'rope_beam[axis=x]'); g.box(3, 8, 9, 10, 8, 11, 'air'); g.stairs(3, 1, 10, 8, 'spruce_planks', 'east', 3); g.box(2, 9, 8, 10, 9, 8, 'spruce_fence'); g.box(2, 9, 9, 2, 9, 12, 'spruce_fence'); g.box(2, 9, 12, 10, 9, 12, 'spruce_fence')
    for x, z in ((2, 2), (12, 2)): g.box(x, 1, z, x, 14, z, POST); [(g.set(x, y, z + 1, 'chain'), g.set(x, y - 1, z + 1, LAMP)) for y in (6, 14)]
    frames(g, 'NESW'); frames(g, 'NESW', high=8); g.set(12, 9, 4, 'packing_crate[axis=y]'); foes(g, ('strap_cutter', 8, 4))


@room('quarry', 'worm_den', cells=(3, 2), kind='miniboss', tall=True)
def worm_den(g):
    """A cave as wide as a market. The floor is soft, so the worm gets stuck where it bites."""
    pit(g, top=15, props=False); g.where(1, 0, 1, 43, 0, 28, lambda X, Y, Z: ((X - 22) / 17.) ** 2 + ((Z - 14.5) / 10.) ** 2 < 1, mix(('packed_mud', 3), ('coarse_dirt', 2), ('shelf_earth', 2)))
    for x, z in ((4, 4), (40, 4), (4, 25), (40, 25), (22, 3), (22, 26)): g.box(x, 1, z, x, 13, z, POST); g.set(x, 6, z, LAMP); g.set(x, 11, z, LAMP)
    for x, z, a in ((9, 26, 'z'), (34, 2, 'z'), (31, 26, 'z'), (13, 2, 'z')): wheel(g, x, 3, z, a)
    for x in (13, 31): g.sphere(x, 13, 14, 3, ROCK); g.box(x, 8, 14, x, 10, 14, 'chain'); g.set(x, 7, 14, LAMP)
    for x, z in ((3, 12), (41, 18)): g.set(x, 1, z, 'bone_block[axis=x]'); g.set(x, 1, z + 1, 'packing_crate[axis=y]')
    g.mark(22, 1, 14, 'miniboss')


@prefab('quarry_pit', (57, 42, 57), base=(28, 14, 28))
def quarry_pit(g):
    """An orange pit in steps, a crane over it, and in the middle a shaft with a lift."""
    y, c = 14, 28; X, Z = np.meshgrid(np.arange(57), np.arange(57), indexing='ij'); g.cyl(c, y + 1, c, 27, 14, 'air')
    for n in range(4): h = 26 - n * 4; g.box(c - h, y - n * 3 - 3, c - h, c + h, y - n * 3, c + h, ROCK); g.box(c - h + 4, y - n * 3 - 2, c - h + 4, c + h - 4, y - n * 3, c + h - 4, 'air')
    g.box(c - 10, y - 12, c - 10, c + 10, y - 12, c + 10, DIRT); f = y - 12
    for n in range(4): g.stairs(c - 23 + n * 4, y - n * 3 - 2, c + 18 - n * 4, 3, 'shelf_rock', 'west', 3)
    # the shaft and its lift house
    g.box(c - 3, f, c - 3, c + 3, f, c + 3, 'air'); g.walls(c - 4, f, c - 4, c + 4, f, c + 4, 'rope_beam[axis=x]')
    for x in (c - 4, c + 4):
        for z in (c - 4, c + 4): g.box(x, f + 1, z, x, f + 9, z, POST); g.set(x, f + 10, z, LAMP)
    g.walls(c - 4, f + 9, c - 4, c + 4, f + 9, c + 4, 'rope_beam[axis=x]'); g.box(c - 4, f + 9, c, c + 4, f + 9, c, 'rope_beam[axis=x]'); g.box(c, f + 6, c, c, f + 8, c, 'chain'); g.walls(c - 4, f + 1, c - 4, c + 4, f + 1, c + 4, 'spruce_fence')
    [g.set(x, f + 1, z, POST) for x in (c - 4, c + 4) for z in (c - 4, c + 4)]; g.set(c + 3, f + 1, c + 6, 'lift_crank'); g.mark('own:lift_crank', c + 3, f + 1, c + 6)
    g.mark('down', c, f + 1, c)
    # wrecks on the steps, the great crane that one sees from the plain
    for x, z in ((c - 7, c - 8), (c + 7, c - 7), (c - 8, c + 6)): g.ring(x, f + 3, z, 2, 'rope_beam', axis='z'); g.set(x, f + 3, z, 'harness')
    for z in (6, 12): g.line((4, y, z), (9, y + 22, 9), POST, .6)
    g.line((9, y + 22, 9), (25, y + 26, 21), 'rope_beam[axis=x]', .7); g.line((9, y + 22, 9), (2, y + 17, 4), 'rope_beam[axis=x]', .7); g.box(25, y + 6, 21, 25, y + 25, 21, 'chain'); g.box(23, y, 20, 27, y + 5, 22, 'road_slab_stone'); g.box(1, y + 14, 3, 4, y + 17, 6, 'road_slate'); g.box(9, y + 23, 9, 9, y + 25, 9, LAMP)
    [g.lamp_post(c + a, f + 1, c + b, 3, 'spruce_fence', LAMP, None, 'road_slate') for a, b in ((-8, 0), (8, 2), (0, -8))]; [g.lamp_post(x, y + 1, z, 4, 'spruce_fence', LAMP, None, 'road_slate') for x, z in ((3, 50), (50, 3))]
    g.rails('15,0,-20,15,0,15', 'spruce_fence'); g.box(44, y, 44, 56, y, 56, mix(('shelf_earth', 3), ('road_earth', 2))); g.box(44, y - 3, 44, 56, y - 1, 56, ROCK); g.mark('waystation:quarry', 51, y + 1, 51)


dungeon('quarry', rooms=(9, 12), floors=(1, 2), depth=-34, outside='quarry_pit', wall='shelf_rock', stairs=None, boss='cartbreaker')
