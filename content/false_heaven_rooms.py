"""The three dungeons of the Sky City, room by room: the Banquet Hall, the Gold Vault, the Bell Tower."""
import math
import numpy as np
from wk import *
from rooms import *

M, CB, AP, SL, BR, GT, VP = 'everwell_marble', 'chalk_brick', 'apricot_plaster', 'pale_slate', 'bell_bronze', 'gold_tile', 'vault_plate'
LAMP, GLASS, HEDGE, SHINE = 'city_lamp', 'chapel_glass', 'clipped_hedge', 'halo_gold'
WHITE = mix((M, 8), ('calcite', 2), (CB, 1))
rnd = lambda X, Y, Z: np.abs(np.sin(X * 12.9898 + Y * 78.233 + Z * 37.719) * 43758.5453) % 1


def cells(g): X, _, Z = g.size; return [(x, z) for x in range(0, X, 15) for z in range(0, Z, 15)]


def sides(g):
    """Every 15 blocks of outer wall: a function (u, y, k) -> cell, u along the wall, k blocks into the room."""
    X, _, Z = g.size
    for x in range(0, X, 15): yield (lambda u, y, k, x=x: (x + u, y, k)); yield (lambda u, y, k, x=x: (x + u, y, Z - 1 - k))
    for z in range(0, Z, 15): yield (lambda u, y, k, z=z: (k, y, z + u)); yield (lambda u, y, k, z=z: (X - 1 - k, y, z + u))


def wall_box(g, s, u0, y0, u1, y1, m, k=0): a, b = s(u0, y0, k), s(u1, y1, k); g.box(*map(min, a, b), *map(max, a, b), m)


def shell(g, wall, floor, post, frame, y1=7, low=None, band=None, glass=None, panes=(2, 11), roof=None, up=False):
    """Floor, closed walls, posts, a frame around every place where a door may come, and a ceiling."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, floor); g.walls(0, 1, 0, X - 1, y1, Z - 1, wall)
    if low: g.walls(0, 1, 0, X - 1, 1, Z - 1, low)
    if band: g.walls(0, y1 - 1, 0, X - 1, y1 - 1, Z - 1, band)
    if roof: g.box(1, y1, 1, X - 2, y1, Z - 2, roof)
    for s in sides(g):
        for u in (0, 14): wall_box(g, s, u, 1, u, y1, post)
        for f in ((0, 8) if up else (0,)): wall_box(g, s, 5, f + 1, 9, f + 4, frame); wall_box(g, s, 6, f + 1, 8, f + 3, wall)
        if glass:
            for f in range(0, y1 - 6, 8):
                for u in panes: wall_box(g, s, u, f + 3, u + 1, f + 5, glass)


def foes(g, *at):
    for name, x, z, *y in at: g.mark(x, y[0] if y else 1, z, f'foe:{name}')


def chest(g, x, z, facing='south', y=1): g.set(x, y, z, f'chest[facing={facing}]'); g.mark(x, y, z, 'chest')


def hang(g, x, z, y=6, drop=1, lamp=LAMP):
    for d in range(drop): g.set(x, y - d, z, 'chain[axis=y]')
    g.set(x, y - drop, z, lamp)


# ======================================================================================================================
# The Banquet Hall: marble, apricot walls, red cloth, and tables one can look under.
# ======================================================================================================================
def salon(g, y1=7, up=False, lamps=True, floor=None):
    X, _, Z = g.size; shell(g, AP, M, M, GT, y1, low=M, band=GT, glass=GLASS, roof=M, up=up); g.floor(1, 0, 1, X - 2, Z - 2, M, checker=floor or 'polished_diorite')
    for x, z in cells(g):
        g.box(x + 1, y1, z + 7, x + 13, y1, z + 7, 'stripped_birch_log[axis=x]'); g.box(x + 7, y1, z + 1, x + 7, y1, z + 13, 'stripped_birch_log[axis=z]')
        if lamps: [hang(g, x + a, z + b, y1 - 1, 0) for a, b in ((4, 4), (10, 10))]


def board(g, x0, z0, x1, z1, under=(), chairs=True, seed=0):
    """A long party table. The chests stand under it."""
    along = x1 - x0 >= z1 - z0; g.box(x0, 2, z0, x1, 2, z1, 'smooth_quartz_slab[type=bottom]')
    for x in {x0, x1} if not along else set(range(x0, x1 + 1, 5)) | {x1}:
        for z in {z0, z1} if along else set(range(z0, z1 + 1, 5)) | {z1}: g.set(x, 1, z, 'birch_fence')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            k = (x * 3 + z * 5 + seed) % 7
            if k < 5: g.set(x, 3, z, ('table_pie', 'table_cups', 'table_lights', 'table_pie', 'table_cups')[k] + '[facing=%s]' % ('north', 'east', 'south', 'west')[(x + z) % 4])
    if chairs and along: [(g.set(x, 1, z0 - 1, 'birch_stairs[facing=north]'), g.set(x, 1, z1 + 1, 'birch_stairs[facing=south]')) for x in range(x0 + 1, x1, 3)]
    elif chairs: [(g.set(x0 - 1, 1, z, 'birch_stairs[facing=west]'), g.set(x1 + 1, 1, z, 'birch_stairs[facing=east]')) for z in range(z0 + 1, z1, 3)]
    for x, z, f in under: chest(g, x, z, f)


def garland(g, x0, z0, x1, z1, y=6):
    n = max(abs(x1 - x0), abs(z1 - z0))
    for i in range(n + 1): t = i / n; g.soft(x0 + (x1 - x0) * t, y - round(4 * t * (1 - t) * 1.4), z0 + (z1 - z0) * t, ('pink_wool', 'yellow_wool', 'light_blue_wool')[i % 3])


@room('banquet', 'cloakroom', kind='entrance')
def cloakroom(g):
    """Coats of guests who came long ago."""
    salon(g); g.rug(6, 1, 1, 8, 13, 'red', 'yellow')
    for x, z in ((2, 2), (4, 2), (2, 12), (4, 12), (12, 12)): g.set(x, 1, z, 'coat_stand')
    g.box(11, 1, 3, 13, 1, 3, 'birch_planks'); g.box(11, 1, 1, 11, 1, 2, 'birch_planks'); g.set(12, 2, 3, 'bell[attachment=floor]'); g.set(11, 2, 3, 'still_candle'); g.set(12, 1, 10, 'founders_bench[facing=south]'); foes(g, ('banquet_guest', 11, 7))


@room('banquet', 'long_table', cells=(2, 1))
def long_table(g):
    """One table from door to door. Everybody sits down when somebody comes in."""
    salon(g); g.rug(3, 1, 5, 26, 9, 'red'); g.box(4, 1, 6, 25, 1, 8, 'air'); board(g, 5, 6, 24, 8, ((10, 6, 'north'), (20, 8, 'south')))
    for x in (2, 27): g.set(x, 1, 2, 'white_statue'); g.set(x, 1, 12, 'white_statue[facing=north]')
    garland(g, 1, 1, 28, 1); garland(g, 1, 13, 28, 13); foes(g, ('banquet_guest', 8, 3), ('banquet_guest', 14, 11), ('banquet_guest', 21, 3), ('banquet_hound', 26, 11))


@room('banquet', 'feast_hall', cells=(2, 2))
def feast_hall(g):
    """Three tables side by side and four columns."""
    salon(g, lamps=False)
    for x, s in ((6, 0), (14, 3), (22, 5)): board(g, x, 7, x + 1, 22, ((x, 11 + s, 'west'),), seed=x)
    for x in (10, 19):
        for z in (4, 25): g.column(x, 1, z, 6, M, cap=GT)
        for z in (9, 14, 19): hang(g, x, z, 6, 1)
    for x, z in ((2, 2), (27, 2), (2, 27), (27, 27)): g.set(x, 1, z, LAMP); g.set(x, 2, z, 'still_candle')
    garland(g, 1, 14, 28, 14); foes(g, ('banquet_guest', 10, 12), ('banquet_guest', 18, 18), ('banquet_guest', 11, 22), ('banquet_guest', 26, 13), ('banquet_hound', 3, 15), ('banquet_hound', 18, 6))


@room('banquet', 'kitchen')
def kitchen(g):
    """Everything is still on the fire."""
    salon(g, floor='bricks')
    for x, f in ((2, 'furnace[facing=south,lit=true]'), (3, 'smoker[facing=south,lit=true]'), (4, 'furnace[facing=south,lit=true]'), (10, 'smoker[facing=south,lit=true]'), (11, 'furnace[facing=south,lit=true]')): g.set(x, 1, 1, f); g.set(x, 2, 1, ('water_cauldron[level=3]', 'decorated_pot', 'lava_cauldron')[x % 3] if x % 3 != 2 else 'decorated_pot')
    board(g, 5, 7, 9, 7, ((7, 7, 'south'),), chairs=False, seed=2)
    for x, z in ((12, 11), (13, 11), (13, 12), (12, 13), (1, 11), (1, 12)): g.set(x, 1, z, 'barrel[facing=up]')
    g.set(13, 2, 12, 'pumpkin'); g.set(1, 2, 12, 'melon'); g.set(3, 1, 13, 'hay_block'); [g.set(x, 5, 4, 'chain[axis=y]') for x in (3, 5, 9, 11)]; foes(g, ('banquet_guest', 4, 5), ('banquet_hound', 10, 11), ('banquet_hound', 4, 10))


@room('banquet', 'dance_floor', cells=(2, 2), tall=True)
def dance_floor(g):
    """A round golden floor under a lamp as big as a cart."""
    salon(g, 15, lamps=False); c = 14.5
    g.where(1, 0, 1, 28, 0, 28, lambda X, Y, Z: np.hypot(X - c, Z - c) < 10.4, GT); g.where(1, 0, 1, 28, 0, 28, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 9) & ((X // 2 + Z // 2) % 2 == 0), M); g.where(1, 0, 1, 28, 0, 28, lambda X, Y, Z: np.hypot(X - c, Z - c) < 2.6, SHINE)
    for x, z in ((4, 4), (25, 4), (4, 25), (25, 25), (4, 11), (4, 18), (25, 11), (25, 18), (11, 25), (18, 25)): g.column(x, 1, z, 14, M, cap=GT)
    for x, z in ((4, 11), (4, 18), (25, 11), (25, 18)): g.set(x, 6, z, LAMP)
    g.box(14, 11, 14, 15, 15, 15, 'chain[axis=y]'); g.where(6, 8, 6, 23, 11, 23, lambda X, Y, Z: abs(np.hypot(X - c, Z - c) - 5 + (Y - 8) * 1.2) < .7, GT); g.where(6, 9, 6, 23, 9, 23, lambda X, Y, Z: (abs(np.hypot(X - c, Z - c) - 5) < .7) & ((X + Z) % 2 == 0), LAMP); g.box(13, 7, 13, 16, 8, 16, SHINE)
    g.box(11, 1, 2, 18, 1, 5, 'birch_planks'); g.box(12, 2, 3, 13, 2, 3, 'black_concrete'); g.set(12, 3, 3, 'smooth_quartz_slab[type=bottom]'); g.set(16, 2, 3, 'note_block'); g.set(17, 2, 4, 'jukebox'); g.set(14, 2, 2, 'white_statue'); chest(g, 18, 2, 'south', 2)
    foes(g, ('banquet_guest', 11, 12), ('banquet_guest', 18, 12), ('banquet_guest', 11, 18), ('banquet_guest', 18, 18), ('banquet_hound', 14, 21))


@room('banquet', 'cake_room', kind='trap')
def cake_room(g):
    """The biggest cake in the city. More cakes come from the ceiling, a ring on the floor shows where."""
    salon(g, lamps=False)
    for y, r, c, ice in ((1, 3.4, 'pink_concrete', 'white_wool'), (3, 2.3, 'white_concrete', 'pink_wool'), (5, 1.2, 'yellow_concrete', 'white_wool')): g.cyl(7, y, 7, r, 1, c); g.cyl(7, y + 1, 7, r + .3, 1, ice)
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): g.set(x, 7, z, LAMP); g.mark(x, 1, z, 'own:cake')
    for x, z in ((7, 2), (7, 12), (2, 7), (12, 7)): g.mark(x, 1, z, 'own:cake'); g.set(x, 7, z, 'pink_wool')
    chest(g, 1, 5, 'east'); chest(g, 13, 9, 'west'); foes(g, ('banquet_hound', 12, 11))


@room('banquet', 'gift_room', kind='treasure', doors='NSE')
def gift_room(g):
    """Presents nobody has opened."""
    salon(g)
    for x, z, w, h, a, b in ((1, 1, 3, 3, 'red', 'yellow'), (1, 5, 2, 2, 'light_blue', 'white'), (1, 9, 4, 3, 'lime', 'pink'), (11, 1, 3, 2, 'purple', 'yellow'), (11, 11, 3, 3, 'orange', 'white'), (10, 10, 1, 1, 'magenta', 'white')):
        g.box(x, 1, z, x + w - 1, h, z + w - 1, f'{a}_wool'); m = w // 2; g.box(x + m, 1, z, x + m, h, z + w - 1, f'{b}_wool'); g.box(x, 1, z + m, x + w - 1, h, z + m, f'{b}_wool'); g.set(x + m, h + 1, z + m, f'{b}_carpet')
    chest(g, 4, 2, 'east'); chest(g, 5, 12, 'east'); chest(g, 12, 10, 'north'); foes(g, ('banquet_guest', 8, 6), ('banquet_guest', 9, 8))


@room('banquet', 'music_room')
def music_room(g):
    """A grand piano, a harp and a drum. The dogs do not like music."""
    salon(g); g.cyl(7, 0, 7, 5.4, 1, 'red_wool'); g.box(5, 1, 6, 9, 1, 8, 'black_concrete'); g.box(6, 1, 9, 8, 1, 9, 'black_concrete'); g.box(5, 2, 5, 9, 2, 5, 'smooth_quartz_slab[type=bottom]'); g.box(5, 1, 5, 9, 1, 5, 'black_concrete'); g.set(9, 2, 8, 'black_concrete'); g.set(9, 3, 7, 'black_concrete'); g.set(7, 1, 3, 'birch_stairs[facing=north]')
    g.box(2, 1, 11, 2, 5, 11, GT); g.line((2, 5, 11), (5, 2, 11), GT); [g.box(x, 2, 11, x, 6 - x, 11, 'chain[axis=y]') for x in (3, 4)]; g.box(2, 1, 11, 5, 1, 11, GT); g.cyl(12, 1, 11, 1.3, 2, 'red_concrete'); g.cyl(12, 3, 11, 1.3, 1, 'white_wool')
    for x, z in ((2, 2), (3, 2), (12, 2), (12, 3)): g.set(x, 1, z, 'note_block')
    foes(g, ('banquet_hound', 3, 7), ('banquet_hound', 11, 8), ('banquet_guest', 7, 11))


@room('banquet', 'small_tables')
def small_tables(g):
    """Four little tables for the children. The children went home long ago."""
    salon(g)
    for i, (x, z) in enumerate(((3, 3), (10, 3), (3, 10), (10, 10))): c = ('pink', 'light_blue', 'yellow', 'lime')[i]; g.box(x, 0, z, x + 1, 0, z + 1, f'{c}_wool'); board(g, x, z, x + 1, z + 1, chairs=False, seed=i); [g.set(*p, m) for p, m in (((x - 1, 1, z), 'birch_stairs[facing=west]'), ((x + 2, 1, z + 1), 'birch_stairs[facing=east]'))]; g.box(x, 4, z, x, 5, z, 'chain[axis=y]'); g.set(x, 6, z, f'{c}_wool')
    chest(g, 3, 4, 'south'); chest(g, 11, 10, 'north'); garland(g, 1, 7, 13, 7); foes(g, ('banquet_guest', 7, 4), ('banquet_guest', 7, 10), ('banquet_hound', 12, 7))


@room('banquet', 'barrel_store', cells=(1, 2), doors='N0 S0')
def barrel_store(g):
    """Juice for four hundred guests, in barrels as tall as a man."""
    salon(g, floor='spruce_planks')
    for z in (3, 9, 18, 24):
        for x, s in ((2, 1), (12, -1)): g.where(x - 1, 1, z - 1, x + 1, 4, z + 1, lambda X, Y, Z: (Z - z) ** 2 + (Y - 2.5) ** 2 < 3.2, 'spruce_planks'); g.box(x + s, 2, z, x + s, 3, z, 'dark_oak_planks'); g.set(x + s * 2 if s > 0 else x - 2, 2, z, 'lever[face=wall,facing=%s]' % ('east' if s > 0 else 'west')); g.box(x - 1, 1, z - 1, x + 1, 1, z + 1, 'dark_oak_slab[type=bottom]')
    board(g, 7, 12, 7, 17, ((7, 14, 'east'),), seed=1); g.set(3, 1, 14, 'barrel[facing=up]'); g.set(3, 2, 14, 'still_candle'); foes(g, ('banquet_guest', 7, 5), ('banquet_guest', 5, 15), ('banquet_hound', 9, 21))


@room('banquet', 'fireside', kind='rest', doors='NEW')
def fireside(g):
    """Two sofas and a fire. Here nobody shouts."""
    salon(g); g.box(5, 1, 13, 9, 5, 13, 'bricks'); g.box(6, 1, 13, 8, 2, 13, 'air'); g.set(7, 1, 13, 'campfire[lit=true]'); g.set(6, 1, 13, 'campfire[lit=true]'); g.set(8, 1, 13, 'campfire[lit=true]'); g.box(5, 4, 12, 9, 4, 12, f'{M}_slab[type=bottom]'); g.set(5, 5, 12, 'still_candle'); g.set(9, 5, 12, 'still_candle')
    g.rug(4, 1, 6, 10, 10, 'orange', 'white'); [g.set(2, 1, z, 'birch_stairs[facing=west]') for z in (9, 10, 11)]; [g.set(12, 1, z, 'birch_stairs[facing=east]') for z in (9, 10, 11)]; g.shelf(12, 1, 1, 3, 3, 'south'); g.set(2, 1, 1, LAMP); g.bed(1, 1, 3, 'south', 'pink', side=False); chest(g, 1, 5, 'east')


@room('banquet', 'washing_up', kind='trap')
def washing_up(g):
    """Four hundred years of dirty plates, and soap all over the floor. It is slippery."""
    salon(g); g.where(1, 0, 1, 13, 0, 13, lambda X, Y, Z: np.hypot((X - 7) * .9, Z - 7) < 5.6, 'packed_ice'); g.where(1, 0, 1, 13, 0, 13, lambda X, Y, Z: rnd(X, 1, Z) > .86, 'blue_ice')
    for x, z, h in ((1, 1, 4), (2, 1, 3), (1, 2, 2), (13, 1, 3), (12, 1, 4), (1, 13, 3), (13, 13, 4), (13, 12, 2), (4, 5, 2), (10, 9, 2)): [g.set(x, y, z, 'smooth_quartz_slab[type=double]' if y < h else 'smooth_quartz_slab[type=bottom]') for y in range(1, h + 1)]
    g.box(4, 1, 13, 10, 1, 13, 'water_cauldron[level=3]'); g.box(6, 1, 13, 8, 1, 13, 'air'); chest(g, 2, 13, 'north'); foes(g, ('banquet_hound', 5, 9), ('banquet_hound', 9, 5), ('banquet_hound', 10, 11))


@room('banquet', 'grand_stair', kind='stair')
def grand_stair(g):
    salon(g, 15, True, lamps=False); g.box(1, 8, 1, 13, 8, 13, M); g.box(3, 8, 5, 10, 8, 9, 'air'); g.stairs(3, 1, 7, 8, M, 'east', 5); g.box(3, 1, 7, 10, 1, 7, M)
    for i in range(8): g.set(3 + i, 2 + i, 7, 'red_carpet')
    for i in range(8): [g.set(3 + i, 2 + i, z, f'{M}_wall') for z in (5, 9)]
    g.rail(2, 8, 4, 11, 9, 10, f'{M}_wall'); [g.set(x, 1, z, 'white_statue') for x, z in ((2, 2), (12, 2))]; [hang(g, x, z, 14, 2) for x, z in ((4, 7), (10, 3), (10, 11))]; [g.set(x, 7, z, LAMP) for x, z in ((3, 3), (3, 11), (12, 7))]; foes(g, ('banquet_guest', 11, 3))


@room('banquet', 'back_stair', kind='stair')
def back_stair(g):
    salon(g, 15, True, lamps=False, floor='spruce_planks'); g.box(1, 8, 1, 13, 8, 13, 'birch_planks'); g.box(3, 8, 6, 10, 8, 8, 'air'); g.stairs(3, 1, 7, 8, 'birch_planks', 'east', 3); g.rail(2, 8, 5, 11, 9, 9, 'birch_fence')
    for x, z in ((2, 2), (3, 2), (12, 12), (12, 11), (2, 12)): g.set(x, 1, z, 'barrel[facing=up]')
    g.set(2, 2, 2, 'table_cups'); [g.set(x, 7, z, LAMP) for x, z in ((3, 3), (3, 11), (12, 7))]; [hang(g, x, z, 14, 1) for x, z in ((4, 3), (10, 11))]; chest(g, 12, 2, 'west', 9); foes(g, ('banquet_hound', 11, 3))


@room('banquet', 'head_table', cells=(2, 2), kind='miniboss', tall=True)
def head_table(g):
    """The Party Host stands before his golden chair and has been talking for years. His guests listen."""
    salon(g, 15, lamps=False); g.box(1, 0, 1, 28, 0, 28, 'red_wool'); g.floor(4, 0, 4, 25, 25, M, border=GT, checker='polished_diorite')
    for z in (10, 19):
        for x in (1, 28): g.set(x, 1, z, 'white_statue[facing=%s]' % ('east' if x == 1 else 'west'))
    for x, z in ((3, 3), (26, 3), (3, 26), (26, 26)): g.column(x, 1, z, 14, M, cap=GT); g.set(x, 7, z, LAMP)
    # the golden chair hangs on the wall over the four corners' reach, so that every door stays free
    for x in (11, 18): g.banner(x, 13, 1, 'red', 'south', 8)
    g.box(13, 6, 1, 16, 12, 1, GT); g.box(14, 7, 1, 15, 11, 1, 'red_wool')
    for x, z in ((10, 10), (19, 10), (10, 19), (19, 19)): hang(g, x, z, 14, 4, SHINE)
    for a, b in ((2, 6), (2, 21), (26, 6), (26, 21)): board(g, a, b, a + 1, b + 2, chairs=False, seed=a + b)
    garland(g, 1, 14, 28, 14, 13); garland(g, 14, 1, 14, 28, 13); g.mark(14, 1, 14, 'miniboss')


@prefab('banquet_roof', (15, 12, 15), base=(7, 0, 7))
def banquet_roof(g):
    g.box(0, 0, 0, 14, 0, 14, GT); g.box(1, 1, 1, 13, 1, 13, SL); g.where(1, 1, 1, 13, 7, 13, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < np.sqrt(np.maximum(0, 44 - (Y - 1) ** 2 * 1.2)), GT); g.set(7, 8, 7, SHINE); g.set(7, 9, 7, 'lightning_rod')
    for x in (0, 14):
        for z in (0, 14): g.box(x, 1, z, x, 2, z, M); g.set(x, 3, z, LAMP)


def big_cake(g, x, y, z):
    for i, (r, c, ice) in enumerate(((5.4, 'pink_concrete', 'white_wool'), (4.6, 'white_concrete', 'pink_wool'), (3, 'yellow_concrete', 'white_wool'))):
        Y = y + i * 5; g.cyl(x, Y, z, r, 5, c); g.cyl(x, Y + 4, z, r + .5, 1, ice)
        for k in range(int(r * 5)): a = k * 2 * math.pi / int(r * 5); k % 2 and g.set(x + math.cos(a) * (r + .4), Y + 3, z + math.sin(a) * (r + .4), ice); k % 5 == 0 and g.set(x + math.cos(a) * (r + .4), Y + 1, z + math.sin(a) * (r + .4), GT)
    for k in range(5): a = k * 2 * math.pi / 5; X, Z = x + round(math.cos(a) * 2), z + round(math.sin(a) * 2); g.box(X, y + 15, Z, X, y + 17, Z, 'white_concrete'); g.set(X, y + 18, Z, SHINE)


@prefab('banquet_front', (47, 34, 32), base=(23, 2, 14))
def banquet_front(g):
    """A white front with red banners, and on each side a cake as tall as a house."""
    G = 2; g.box(9, G, 0, 37, G, 31, WHITE); g.box(0, 0, 3, 46, G - 1, 26, 'dirt'); g.box(0, G, 3, 8, G, 26, 'grass_block'); g.box(38, G, 3, 46, G, 26, 'grass_block'); g.box(20, G, 0, 26, G, 31, 'red_wool')
    g.box(12, G + 1, 0, 34, G + 11, 1, AP); g.box(12, G + 1, 0, 34, G + 2, 1, M); g.box(20, G + 1, 0, 26, G + 8, 1, GT); g.arch(23, G + 1, 1, 5, 7, M, 'south', deep=2); g.box(21, G + 1, 0, 25, G + 7, 0, 'red_wool'); g.box(22, G + 1, 0, 24, G + 3, 0, 'air')
    for x in (12, 17, 29, 34): g.column(x, G + 1, 4, 10, M, cap=GT)
    g.box(11, G + 11, 0, 35, G + 11, 5, M); g.box(11, G + 12, 0, 35, G + 12, 5, GT); g.gable(11, G + 13, 0, 35, 5, GT, 'z', pitch=.5, wall=M); [g.banner(x, G + 10, 2, 'red', 'south', 7) for x in (15, 31)]
    big_cake(g, 7, G + 1, 12); big_cake(g, 39, G + 1, 12)
    for z in (9, 16, 23):
        for x in (18, 28): g.box(x, G + 1, z, x, G + 3, z, f'{M}_wall'); g.set(x, G + 4, z, LAMP)
    g.mark(23, G + 1, 0, 'door'); g.mark(33, G + 1, 24, 'waystation')


dungeon('banquet', rooms=(8, 11), floors=(1, 2), depth=0, outside='banquet_front', roof='banquet_roof', zones=['party_lawns'], wall=M, stairs=M, boss='host')


# ======================================================================================================================
# The Gold Vault: under the ground, golden walls, heavy doors and many chests.
# ======================================================================================================================
def vault(g, y1=7, up=False, light=True, floor=M):
    X, _, Z = g.size; shell(g, VP, floor, CB, GT, y1, low=CB, band=CB, roof=CB, up=up); g.walls(1, 0, 1, X - 2, 0, Z - 2, GT)
    for s in sides(g):
        for u in (2, 11): wall_box(g, s, u, 3, u + 1, 4, SHINE)
    if light: [g.set(x + a, y1, z + b, LAMP) for x, z in cells(g) for a, b in ((4, 4), (10, 4), (4, 10), (10, 10))]


def coins(g, x, z, r, h, seed=0): g.where(x - r, 1, z - r, x + r, h, z + r, lambda X, Y, Z: Y <= (1 - np.hypot(X - x, Z - z) / (r + .6)) * h * 1.35 + rnd(X, seed, Z) * .5, 'coin_heap')
def bars(g, x, z, h, along='x'): [g.set(x, y, z, 'gold_tile' if (x + y + z) % 2 else 'halo_gold' if (x * 3 + y + z) % 7 == 0 else 'gold_tile_slab[type=double]') for y in range(1, h + 1)]
def safe(g, x, z, f):
    """A little safe as high as the wall, its door open, a chest in it."""
    dx, dz = {'south': (1, 0), 'north': (1, 0), 'east': (0, 1), 'west': (0, 1)}[f]; g.box(x - dx, 1, z - dz, x + dx, 4, z + dz, 'iron_block'); g.box(x - dx, 5, z - dz, x + dx, 5, z + dz, GT); g.box(x, 1, z, x, 2, z, 'air'); chest(g, x, z, f)


@room('vault', 'counter', kind='entrance')
def counter(g):
    """The counter. Nobody has been served since the Queen came."""
    vault(g, light=False)
    for x, z in ((1, 1), (12, 1), (1, 12), (12, 12)): g.box(x, 1, z, x + 1, 1, z + 1, 'gold_drawer'); g.set(x, 2, z, LAMP); g.set(x + 1, 2, z + 1, 'iron_bars')
    for x, z in ((3, 1), (11, 13)): g.set(x, 1, z, 'gold_drawer')


@room('vault', 'coin_hall', cells=(2, 1))
def coin_hall(g):
    """Coins up to the knees. Something round and bright rolls over them."""
    vault(g); coins(g, 3, 3, 2, 3, 1); coins(g, 14, 11, 3, 3, 2); coins(g, 26, 3, 2, 4, 3); coins(g, 15, 3, 3, 2, 4); coins(g, 3, 12, 2, 2, 5); coins(g, 26, 12, 2, 2, 6)
    for x in (10, 19): g.column(x, 1, 7, 6, CB, cap=GT)
    chest(g, 15, 8, 'north'); foes(g, ('warder', 8, 9), ('warder', 21, 8), ('halo', 14, 6))


@room('vault', 'safe_room', kind='treasure', doors='NS')
def safe_room(g):
    """Six safes in two rows. Three are open."""
    vault(g)
    for z, o in ((3, 1), (7, 0), (11, 1)): safe(g, 1, z, 'east') if o else g.box(1, 1, z - 1, 1, 4, z + 1, 'iron_block')
    safe(g, 13, 7, 'west'); [g.box(13, 1, z - 1, 13, 4, z + 1, 'iron_block') for z in (3, 11)]; [g.set(x, 3, z, GT) for x, z in ((1, 7), (13, 3), (13, 11))]; g.rug(6, 1, 3, 8, 11, 'yellow', 'white'); foes(g, ('warder', 7, 5), ('halo', 7, 10))


@room('vault', 'big_drawers', kind='treasure', doors='SE', tall=True)
def big_drawers(g):
    """A wall of drawers as big as carts. They are pulled out like steps."""
    vault(g, 15, light=False); g.box(1, 1, 1, 13, 14, 1, 'gold_drawer'); g.box(1, 1, 1, 1, 14, 13, 'gold_drawer')
    for x0, z0, x1, z1, d in ((1, 11, 4, 13, 1), (1, 8, 4, 10, 2), (1, 5, 4, 7, 3), (1, 1, 4, 4, 4), (5, 1, 7, 4, 5), (8, 1, 10, 4, 6), (11, 1, 13, 4, 7)):
        g.box(x0, d + 1, z0, x1, 14, z1, 'air'); g.box(x0, 1 if d < 3 else 3 if d == 3 else d - 1, z0, x1, d, z1, 'gold_drawer'); g.box(x0, d, z0, x1, d, z1, GT)
    chest(g, 12, 2, 'west', 8); chest(g, 2, 2, 'south', 5); chest(g, 12, 12, 'west'); hang(g, 7, 7, 14, 3); hang(g, 4, 10, 14, 6); hang(g, 10, 4, 14, 2); [g.set(x, 5, z, LAMP) for x, z in ((13, 10), (10, 13))]; coins(g, 9, 11, 1, 2); foes(g, ('halo', 9, 7), ('warder', 7, 8))


@room('vault', 'stamp_press', cells=(1, 2), kind='trap')
def stamp_press(g):
    """Big stamps come down from the ceiling. A red ring shows where."""
    vault(g, light=False)
    for z in (4, 10, 14, 19, 25):
        for x in (4, 10) if z in (4, 14, 25) else (7,): g.box(x - 1, 0, z - 1, x + 1, 0, z + 1, 'red_concrete'); g.mark(x, 1, z, 'own:stamp'); g.box(x - 1, 7, z - 1, x + 1, 7, z + 1, 'red_wool'); g.set(x, 6, z, 'dark_oak_log[axis=y]')
    [g.set(x, y, z, LAMP) for x in (1, 13) for y in (5,) for z in (7, 14, 15, 22)]; g.box(1, 1, 14, 2, 1, 15, 'gold_drawer'); chest(g, 1, 16, 'east'); chest(g, 13, 13, 'west'); foes(g, ('warder', 12, 21))


@room('vault', 'scales')
def scales(g):
    """A pair of scales as high as the room. On one side lies gold, on the other a feather."""
    vault(g); g.cyl(7, 1, 7, 1.5, 1, M); g.box(7, 2, 7, 7, 5, 7, GT); g.line((3, 6, 7), (11, 5, 7), GT)
    for x, y in ((3, 3), (11, 2)): g.box(x, y, 7, x, 5, 7, 'chain[axis=y]'); g.box(x - 1, y - 1, 6, x + 1, y - 1, 8, f'{GT}_slab[type=bottom]')
    g.set(11, 2, 7, 'coin_heap'); g.set(3, 3, 7, 'white_carpet'); coins(g, 12, 12, 1, 2); coins(g, 2, 2, 1, 2); foes(g, ('warder', 7, 11), ('warder', 4, 4), ('halo', 10, 3))


@room('vault', 'ledger_room')
def ledger_room(g):
    """Shelves full of books that say who owes the Queen what. Everybody owes her."""
    vault(g)
    for z in (3, 11):
        for x0, x1 in ((2, 4), (10, 12)): g.box(x0, 1, z, x1, 4, z, 'bookshelf'); g.box(x0, 5, z, x1, 5, z, GT)
    g.box(6, 1, 7, 8, 1, 7, 'birch_planks'); g.set(6, 2, 7, 'still_candle'); g.set(8, 2, 7, 'lectern[facing=south]'); g.set(7, 1, 7, 'chest[facing=south]'); g.mark(7, 1, 7, 'chest'); foes(g, ('warder', 7, 10), ('halo', 3, 7))


@room('vault', 'ring_hall', cells=(2, 2), tall=True)
def ring_hall(g):
    """Rings of light hang in a round shaft. Some of them are not decoration."""
    vault(g, 15, light=False); c = 14.5; g.where(1, 1, 1, 28, 14, 28, lambda X, Y, Z: (np.hypot(X - c, Z - c) > 16.4), CB)
    for y, r in ((5, 11), (8, 9), (11, 6.5), (14, 4)): g.where(1, y, 1, 28, y, 28, lambda X, Y, Z: abs(np.hypot(X - c, Z - c) - r) < .7, SHINE)
    for x, z in ((3, 14), (26, 15), (14, 3), (15, 26)): g.box(x, 5, z, x, 5, z, GT)
    for x, z in ((9, 9), (20, 9), (9, 20), (20, 20)): g.box(x, 8, z, x, 14, z, 'chain[axis=y]')
    g.where(1, 0, 1, 28, 0, 28, lambda X, Y, Z: np.hypot(X - c, Z - c) < 5, GT); g.cyl(14.5, 1, 14.5, 2.4, 1, M); g.box(14, 2, 14, 15, 2, 15, SHINE); chest(g, 14, 12, 'north', 1); g.set(14, 1, 12, 'chest[facing=north]')
    foes(g, ('halo', 8, 14), ('halo', 21, 15), ('warder', 14, 8), ('warder', 15, 21), ('halo', 10, 21))


@room('vault', 'guard_room', kind='rest', doors='SEW')
def guard_room(g):
    """Beds and warm tea for the Warders. Nobody is here just now."""
    vault(g); g.bed(1, 1, 1, 'south', 'white', side=False); g.bed(3, 1, 1, 'south', 'yellow', side=False); g.bed(11, 1, 1, 'south', 'white', side=False); g.table(9, 1, 11, 3, 1, 'birch')
    g.set(7, 1, 1, 'smoker[facing=south,lit=true]'); g.set(7, 2, 1, 'water_cauldron[level=3]'); [g.set(x, 1, 13, 'coat_stand') for x in (2, 4)]; g.rug(5, 1, 5, 9, 9, 'light_blue', 'white'); chest(g, 13, 1, 'south')


@room('vault', 'bar_store', kind='treasure', doors='NEW')
def bar_store(g):
    """Golden bars in high stacks, like a wood shed for a king."""
    vault(g)
    for x, z0, z1, h in ((2, 10, 13, 4), (4, 9, 12, 3), (10, 10, 13, 4), (12, 8, 13, 5), (3, 3, 4, 2), (11, 3, 4, 3)): [bars(g, x, z, h - (z == z0)) for z in range(z0, z1 + 1)]
    chest(g, 3, 13, 'north'); chest(g, 7, 13, 'north'); foes(g, ('warder', 6, 9), ('halo', 9, 6))


@room('vault', 'crown_room')
def crown_room(g):
    """Glass cases with the Queen's crowns. She has one for every day."""
    vault(g)
    for x, z in ((4, 4), (10, 4), (4, 10), (10, 10)): g.set(x, 1, z, M); g.box(x, 2, z, x, 2, z, 'gold_tile'); g.set(x, 3, z, 'chapel_glass')
    g.cyl(7, 1, 7, 1.4, 1, 'red_wool'); g.box(7, 2, 7, 7, 2, 7, SHINE); foes(g, ('warder', 7, 4), ('warder', 7, 11), ('halo', 3, 7))


@room('vault', 'mint')
def mint(g):
    """The machine that makes coins. It still turns when nobody looks."""
    vault(g, floor='polished_andesite'); g.box(5, 1, 6, 9, 1, 8, 'iron_block'); g.box(5, 2, 6, 5, 5, 6, BR); g.box(9, 2, 6, 9, 5, 6, BR); g.box(5, 2, 8, 5, 5, 8, BR); g.box(9, 2, 8, 9, 5, 8, BR); g.box(5, 5, 6, 9, 5, 8, BR); g.box(6, 4, 7, 8, 4, 7, 'iron_block'); g.set(7, 3, 7, 'piston[facing=down,extended=false]'); g.set(7, 2, 7, 'coin_heap')
    g.ring(3, 4, 10, 2, GT, axis='z'); g.set(3, 4, 10, BR); g.box(3, 1, 10, 3, 1, 10, BR); g.ring(11, 4, 4, 2, GT, axis='z'); g.set(11, 4, 4, BR); g.box(11, 1, 4, 11, 1, 4, BR); coins(g, 12, 12, 1, 2, 3); chest(g, 2, 13, 'east'); foes(g, ('warder', 4, 5), ('warder', 11, 9))


@room('vault', 'shutter_walk', cells=(2, 1), kind='trap')
def shutter_walk(g):
    """Four shutters, each open on another side. Halos roll through the gaps."""
    vault(g)
    for x, a, b in ((4, 4, 13), (11, 1, 10), (18, 4, 13), (25, 1, 10)): g.box(x, 1, a, x, 6, b, 'vault_shutter'); g.box(x, 0, 1, x, 0, 13, GT); g.box(x, 6, 1, x, 6, 13, GT)
    chest(g, 17, 12, 'west'); chest(g, 24, 2, 'west'); foes(g, ('halo', 8, 12), ('halo', 21, 3), ('warder', 14, 6))


@room('vault', 'gold_stair', kind='stair')
def gold_stair(g):
    vault(g, 15, True, light=False); g.box(1, 8, 1, 13, 8, 13, CB); g.box(3, 8, 6, 10, 8, 8, 'air'); g.stairs(3, 1, 7, 8, GT, 'east', 3); g.rail(2, 8, 5, 11, 9, 9, f'{CB}_wall'); coins(g, 12, 2, 1, 2); coins(g, 2, 12, 1, 2, 4)
    [g.set(x, y, z, LAMP) for x, z in ((3, 3), (11, 11), (3, 11), (12, 7)) for y in (7, 15)]; foes(g, ('halo', 11, 11))


@room('vault', 'cage_stair', kind='stair', doors='NEW', up='NEW')
def cage_stair(g):
    """Two flights around a cage full of gold nobody can reach."""
    vault(g, 15, True, light=False); g.box(1, 8, 1, 13, 8, 13, CB); g.box(3, 8, 10, 10, 8, 12, 'air'); g.stairs(3, 1, 11, 8, CB, 'east', 3); g.rail(2, 8, 9, 11, 9, 13, f'{CB}_wall'); g.box(5, 1, 4, 9, 4, 8, 'iron_bars'); g.box(6, 1, 5, 8, 3, 7, 'coin_heap')
    [g.set(x, y, z, LAMP) for x, z in ((3, 3), (11, 3), (3, 8), (12, 8)) for y in (7, 15)]; chest(g, 12, 2, 'west', 9); foes(g, ('warder', 11, 8))


@room('vault', 'great_safe', cells=(2, 2), kind='miniboss', tall=True)
def great_safe(g):
    """The round door of the great safe, and before it the Vault Keeper at the desk. Much room to run away from the stamp."""
    vault(g, 15, light=False); g.floor(3, 0, 3, 26, 26, M, border=GT, checker='polished_diorite'); c = 14.5; g.where(1, 0, 1, 28, 0, 28, lambda X, Y, Z: abs(np.hypot(X - c, Z - c) - 9) < .7, 'red_concrete')
    for s in list(sides(g)):  # a round safe door high on every wall
        for u in range(3, 12):
            for y in range(6, 15):
                r = math.hypot(u - 7, y - 10)
                if r < 4.6: g.set(*s(u, y, 0), GT if r > 3.4 else 'iron_block' if r > 1.4 else SHINE)
    for x, z in ((3, 3), (26, 3), (3, 26), (26, 26)): coins(g, x, z, 2, 4, x); g.set(x, 7, z, LAMP); g.box(x, 8, z, x, 14, z, 'chain[axis=y]')
    for x, z in ((9, 9), (20, 9), (9, 20), (20, 20)): g.set(x, 15, z, LAMP); hang(g, x, z, 14, 3)
    g.mark(14, 1, 14, 'miniboss')


@prefab('vault_house', (45, 40, 47), base=(22, 2, 20))
def vault_house(g):
    """A white block full of golden drawers, some pulled out, and a round safe door that stands open. Behind it goes the stair."""
    G, c = 2, 22; g.box(4, 0, 2, 40, G, 38, WHITE); g.hollow(7, G, 5, 37, G + 22, 32, WHITE, floor=M, t=2); g.box(9, G + 1, 7, 35, G + 20, 30, 'air'); g.floor(9, G, 7, 35, 30, M, checker='polished_diorite', border=GT)
    for x in range(11, 36, 4): g.box(x, G + 4, 5, x + 1, G + 18, 5, GLASS) if x != 23 else None
    for z in range(9, 30, 4): g.box(7, G + 4, z, 8, G + 18, z, GLASS); g.box(36, G + 4, z, 37, G + 18, z, GLASS)
    # the front with the round door
    for x in range(c - 7, c + 8):
        for y in range(G, G + 15):
            r = math.hypot(x - c, y - G - 6)
            if r < 7.4: g.box(x, y, 31, x, y, 32, GT if r > 6 else 'air')
    g.box(c - 7, 0, 31, c + 7, G, 33, WHITE)
    for a in range(-6, 7):
        for b in range(-6, 7):
            if math.hypot(a, b) < 6.4: g.box(c + 8, G + 6 + b, 34 + a + 6, c + 9, G + 6 + b, 34 + a + 6, 'iron_block' if math.hypot(a, b) < 4.6 else GT)
    g.ring(c + 7, G + 6, 40, 2, GT, axis='x'); g.set(c + 7, G + 6, 40, SHINE); g.box(c + 8, G, 33, c + 9, G, 46, WHITE)
    # drawers as big as carts
    for x, y, f, o in ((12, 14, 's', 4), (32, 9, 's', 3), (31, 17, 's', 5), (12, 5, 'n', 3), (30, 12, 'n', 4)):
        z0, z1 = (33, 32 + o) if f == 's' else (5 - o, 4); g.box(x - 3, G + y, max(0, z0), x + 3, G + y + 3, z1, 'gold_drawer'); g.box(x - 2, G + y + 1, max(0, z0) + (f == 'n'), x + 2, G + y + 3, z1 - (f == 's'), 'white_concrete'); g.box(x - 1, G + y + 2, min(46, z1 + 1) if f == 's' else max(0, z0 - 1), x + 1, G + y + 2, min(46, z1 + 1) if f == 's' else max(0, z0 - 1), GT)
    g.box(6, G + 23, 4, 38, G + 23, 33, GT); g.box(9, G + 23, 7, 35, G + 23, 30, M); g.battlement(6, G + 24, 4, 38, 33, M, every=3); g.dome(c, G + 24, 18, 9, GT, h=9, inside='air'); g.box(c, G + 33, 18, c, G + 35, 18, SHINE)
    # the hole of the stair, with a rail
    g.box(c - 3, 0, 15, c + 3, G, 21, 'air'); g.walls(c - 4, G + 1, 14, c + 4, G + 1, 22, f'{M}_wall'); g.box(c - 1, G + 1, 22, c + 1, G + 1, 22, 'air'); [g.set(x, G + 2, z, LAMP) for x in (c - 4, c + 4) for z in (14, 22)]
    for x in (11, 33): g.where(x - 2, G + 1, 25, x + 2, G + 3, 29, lambda X, Y, Z: Y - G <= (1 - np.hypot(X - x, Z - 27) / 2.6) * 4, 'coin_heap')
    for x, z in ((12, 10), (32, 10), (12, 20), (32, 20), (22, 10)): hang(g, x, z, G + 20, 6)
    g.mark(c, G + 1, 18, 'down'); g.box(4, 0, 33, 14, G, 46, WHITE); g.box(15, 0, 33, 40, G, 46, WHITE); g.mark(9, G + 1, 41, 'waystation')


dungeon('vault', rooms=(9, 12), floors=(1, 2), depth=-22, outside='vault_house', zones=['gold_fields'], wall=CB, stairs=M, boss='strake')


# ======================================================================================================================
# The Bell Tower: white bricks, bronze and wind, on a cloud of its own.
# ======================================================================================================================
def ribbon(g, x, y, z, to): g.set(x, y, z, f'wind_ribbon[facing={to}]'); g.mark(x, y, z, 'own:wind')


def belfry(g, y1=7, up=False, light=True, floor=None):
    X, _, Z = g.size; shell(g, mix((CB, 7), (M, 2), ('calcite', 1)), floor or mix((M, 5), (CB, 2)), M, BR, y1, band=BR, roof=CB, up=up)
    for s in sides(g):
        for f in range(0, y1 - 6, 8): [wall_box(g, s, u, f + 3, u, f + 5, 'iron_bars') for u in (2, 12)]; [wall_box(g, s, u, f + 3, u, f + 5, GLASS) for u in (3, 11)]
    for x, z in cells(g):
        g.box(x + 1, y1, z + 4, x + 13, y1, z + 4, 'stripped_oak_log[axis=x]'); g.box(x + 1, y1, z + 10, x + 13, y1, z + 10, 'stripped_oak_log[axis=x]')
        if light: [hang(g, x + a, z + b, y1 - 1, 0) for a, b in ((4, 4), (10, 10))]


def bell(g, x, y, z, r=1, m=BR):
    """A bell that hangs, y is its rim."""
    if r < 1.5: g.box(x - 1, y, z - 1, x + 1, y, z + 1, m); g.set(x, y, z, 'air'); g.box(x - 1, y + 1, z, x + 1, y + 1, z, m); g.box(x, y + 1, z - 1, x, y + 1, z + 1, m); g.set(x, y + 2, z, m); return
    for k in range(int(r * 2)): t = k / (r * 2); g.cyl(x, y + k, z, r * (1 - .55 * t * t), 1, GT if k == 0 else m, t=1)
    g.cyl(x, y + int(r * 2), z, r * .45, 1, m); g.set(x, y, z, BR); g.box(x, y + 1, z, x, y + int(r * 2) - 1, z, 'chain[axis=y]')


@room('bell_tower', 'porch', kind='entrance')
def porch(g):
    """The wind comes in with you."""
    belfry(g); g.cyl(7, 0, 7, 4.4, 1, BR); g.cyl(7, 0, 7, 3.4, 1, M)
    for x, z in ((2, 2), (12, 2), (2, 12), (12, 12)): g.set(x, 1, z, 'small_bell')
    foes(g, ('chipped_cherub', 7, 9))


@room('bell_tower', 'rope_room')
def rope_room(g):
    """Ropes hang down from bells one cannot see. Do not pull, the statues hear it."""
    belfry(g)
    for i, (x, z) in enumerate(((3, 4), (7, 4), (11, 4), (3, 10), (7, 10), (11, 10))): h = 2 + i % 3; g.box(x, h, z, x, 6, z, 'chain[axis=y]'); g.set(x, h - 1, z, 'red_wool') if h > 2 else g.set(x, 2, z, 'red_wool')
    g.cyl(2, 1, 13, .6, 1, 'hay_block'); g.set(13, 1, 13, 'barrel[facing=up]'); foes(g, ('chipped_cherub', 5, 7), ('chipped_cherub', 9, 7), ('faller', 7, 11))


@room('bell_tower', 'bell_store', kind='treasure', doors='NSW')
def bell_store(g):
    """Bells the Queen took down from every house. Some are cracked, all are quiet."""
    belfry(g); bell(g, 11, 1, 3, 2); bell(g, 11, 1, 11, 2, 'copper_block'); bell(g, 3, 1, 12, 1); bell(g, 3, 1, 2, 1, 'gold_tile'); g.set(11, 1, 7, 'small_bell'); g.set(12, 1, 7, 'small_bell')
    chest(g, 13, 7, 'west'); chest(g, 2, 5, 'east'); chest(g, 5, 13, 'north'); foes(g, ('chipped_cherub', 6, 5), ('halo', 6, 10))


@room('bell_tower', 'small_bells')
def small_bells(g):
    """Three long beams with little bells, sorted by tone."""
    belfry(g)
    for z in (3, 11):
        for x in (2, 4, 10, 12): g.set(x, 1, z, 'small_bell')
        g.box(1, 5, z, 13, 5, z, 'stripped_oak_log[axis=x]'); [g.set(x, 4, z, 'bell[attachment=ceiling]') for x in range(2, 13, 2)]
    g.table(6, 1, 7, 3, 1, 'birch', chairs=False); foes(g, ('chipped_cherub', 4, 7), ('chipped_cherub', 10, 7), ('halo', 7, 5))


@room('bell_tower', 'wind_hall', cells=(2, 1))
def wind_hall(g):
    """Holes in both walls. The wind blows right through, the white ribbons show where to."""
    belfry(g); [g.box(x, 3, z, x + 2, 6, z, 'iron_bars') for x in (2, 10, 17, 25) for z in (0, 14)]
    for x, z, to in ((4, 2, 'south'), (11, 12, 'north'), (18, 2, 'south'), (25, 12, 'north')): ribbon(g, x, 1, z, to)
    for x in (8, 15, 22): g.box(x, 1, 4, x, 2, 5, CB); g.box(x, 1, 9, x, 2, 10, CB)
    chest(g, 15, 7, 'east'); foes(g, ('chipped_cherub', 7, 7), ('chipped_cherub', 20, 7), ('faller', 13, 7), ('halo', 25, 6))


@room('bell_tower', 'loose_gallery', cells=(2, 1), kind='trap', tall=True, doors='N1 S0 S1 E0 W0')
def loose_gallery(g):
    """Loose stones lead up to the chests. Keep moving. Below lies a cloud, so a fall is soft."""
    belfry(g, 15); g.where(4, 0, 3, 25, 0, 11, lambda X, Y, Z: rnd(X, 2, Z) > .15, 'cloud')
    g.stairs(4, 1, 2, 4, M, 'east', 2); g.box(8, 4, 1, 9, 4, 3, M); g.box(8, 1, 1, 9, 3, 3, CB)
    for x0, x1, y, z in ((10, 13, 5, 2), (14, 17, 6, 2), (18, 21, 7, 2)): g.box(x0, y, z, x1, y, z + 1, 'loose_stone')
    g.box(22, 8, 1, 28, 8, 4, M); g.box(27, 7, 1, 28, 7, 4, CB)
    for z0, z1, y in ((5, 7, 8), (8, 10, 9)): g.box(25, y, z0, 26, y, z1, 'loose_stone')
    g.box(22, 9, 11, 28, 9, 13, M); g.box(27, 8, 11, 28, 8, 13, CB); chest(g, 27, 2, 'west', 9); chest(g, 27, 12, 'west', 10); g.set(28, 9, 1, LAMP); g.set(28, 10, 13, LAMP)
    foes(g, ('chipped_cherub', 14, 11), ('chipped_cherub', 20, 9), ('faller', 8, 9))


@room('bell_tower', 'falling_bells', kind='trap')
def falling_bells(g):
    """Every few seconds one of the bells comes down. A ring on the floor shows which."""
    belfry(g, light=False)
    for x, z in ((3, 3), (7, 5), (11, 3), (3, 11), (7, 9), (11, 11)): g.mark(x, 1, z, 'own:bell'); g.set(x, 7, z, BR); g.set(x, 6, z, 'bell[attachment=ceiling]'); g.cyl(x, 0, z, 1.2, 1, BR)
    [g.set(x, 5, z, LAMP) for x, z in ((1, 7), (13, 7), (7, 1), (7, 13))]; chest(g, 1, 13, 'east'); chest(g, 13, 1, 'west'); foes(g, ('chipped_cherub', 7, 7))


@room('bell_tower', 'drum_room')
def drum_room(g):
    """A drum as big as a cart with pins on it. It played a tune every hour."""
    belfry(g); g.where(4, 1, 4, 10, 6, 10, lambda X, Y, Z: (Y - 3.5) ** 2 + (Z - 7) ** 2 < 7.2, BR); g.where(4, 1, 4, 10, 6, 10, lambda X, Y, Z: ((Y - 3.5) ** 2 + (Z - 7) ** 2 > 4.6) & ((Y - 3.5) ** 2 + (Z - 7) ** 2 < 7.2) & (rnd(X, Y, Z) > .75), GT)
    for x in (3, 11): g.box(x, 1, 7, x, 3, 7, 'dark_oak_log[axis=y]'); g.set(x, 4, 7, GT)
    [g.set(x, 1, 1, 'note_block') for x in (3, 4, 10, 11)]; foes(g, ('chipped_cherub', 3, 11), ('halo', 11, 11), ('chipped_cherub', 11, 3))


@room('bell_tower', 'keepers_room', kind='rest', doors='NSE')
def keepers_room(g):
    """His bed, his stove, and a table for two. Comfort used to bring him soup up here."""
    belfry(g); g.bed(1, 1, 3, 'east', 'orange'); g.table(4, 1, 10, 2, 1, 'birch'); g.set(1, 1, 12, 'smoker[facing=east,lit=true]'); g.set(1, 1, 11, 'water_cauldron[level=3]'); g.shelf(3, 1, 1, 3, 3, 'south'); g.rug(5, 1, 5, 9, 8, 'orange', 'white'); g.set(12, 1, 2, 'small_bell'); g.set(12, 1, 12, 'coat_stand'); chest(g, 1, 9, 'east')


@room('bell_tower', 'statue_row')
def statue_row(g):
    """Eight white statues. Two of the places are empty."""
    belfry(g)
    for x, z, f in ((2, 3, 'south'), (4, 3, 'south'), (10, 3, 'south'), (2, 11, 'north'), (10, 11, 'north'), (12, 11, 'north')): g.set(x, 1, z, CB); g.set(x, 2, z, f'white_statue[facing={f}]')
    for x, z in ((12, 3), (4, 11)): g.set(x, 1, z, CB)
    foes(g, ('chipped_cherub', 12, 3, 2), ('chipped_cherub', 4, 11, 2), ('faller', 7, 7))


@room('bell_tower', 'round_stair', kind='stair')
def round_stair(g):
    belfry(g, 15, True, light=False); g.box(1, 8, 1, 13, 8, 13, CB); g.box(3, 8, 6, 10, 8, 8, 'air'); g.stairs(3, 1, 7, 8, M, 'east', 3); g.rail(2, 8, 5, 11, 9, 9, f'{M}_wall'); [g.set(x, 7, z, LAMP) for x, z in ((3, 3), (11, 11), (3, 11))]; [hang(g, x, z, 14, 1) for x, z in ((4, 3), (10, 11))]; g.set(12, 1, 12, 'small_bell'); foes(g, ('chipped_cherub', 11, 3))


@room('bell_tower', 'plank_stair', kind='stair', doors='NEW', up='NEW')
def plank_stair(g):
    """The marble steps fell down, somebody put planks there."""
    belfry(g, 15, True, light=False); g.box(1, 8, 1, 13, 8, 13, 'spruce_planks'); g.box(3, 8, 10, 10, 8, 12, 'air'); g.stairs(3, 1, 11, 8, 'spruce_planks', 'east', 3); g.rail(2, 8, 9, 11, 9, 13, 'spruce_fence'); [g.set(x, 7, z, LAMP) for x, z in ((3, 3), (11, 3), (3, 8))]; [hang(g, x, z, 14, 1) for x, z in ((4, 3), (10, 6))]
    g.rocks(4, 1, 4, 1.4, WHITE); chest(g, 12, 2, 'west', 9); foes(g, ('faller', 10, 5))


@room('bell_tower', 'bell_chamber', cells=(2, 2), kind='miniboss', tall=True, doors='S0 S1')
def bell_chamber(g):
    """Two floors hang over the lowest one. The fight begins on top, at two thirds and one third of his health a floor breaks. The marble stair on the north side never breaks, so everybody finds the fight."""
    X, _, Z = g.size; shell(g, mix((CB, 7), (M, 2)), M, M, BR, 15); g.floor(1, 0, 1, 28, 28, M, checker='polished_diorite', border=BR)
    for s in sides(g):
        for y0, y1 in ((6, 9), (12, 15)): wall_box(g, s, 3, y0, 11, y1, 'iron_bars'); wall_box(g, s, 7, y0, 7, y1, M)
        wall_box(g, s, 0, 5, 14, 5, BR); wall_box(g, s, 0, 10, 14, 10, BR)
    for y in (5, 10): g.box(1, y, 1, 28, y, 28, 'tower_floor')
    # the stair: two flights and two landings of marble
    g.box(1, 5, 1, 28, 5, 3, M); g.box(1, 10, 1, 28, 10, 3, M); g.box(20, 5, 1, 24, 5, 3, 'air'); g.box(7, 10, 1, 11, 10, 3, 'air')
    for i in range(5): g.box(24 - i, 1, 1, 24 - i, i, 3, CB) if i else None; g.box(24 - i, 1 + i, 1, 24 - i, 1 + i, 3, f'{M}_stairs[facing=west]')
    for i in range(5): g.box(11 - i, 6 + i, 1, 11 - i, 6 + i, 3, f'{M}_stairs[facing=west]'); g.box(11 - i, 6, 1, 11 - i, 5 + i, 3, CB) if i else None
    for y, x0, x1 in ((5, 20, 24), (10, 7, 11)): g.box(x0 - 1, y + 1, 4, x1 + 1, y + 1, 4, f'{M}_wall'); g.box(x1 + 1, y + 1, 1, x1 + 1, y + 1, 3, f'{M}_wall')
    for x, z in ((9, 10), (19, 10), (9, 20), (19, 20)): g.box(x, 1, z, x + 1, 15, z + 1, M); [g.box(x, y, z, x + 1, y, z + 1, BR) for y in (1, 6, 11, 15)]
    for y in (4, 9): [g.set(x, y, z, LAMP) for x in (5, 14, 24) for z in (7, 15, 25)]
    for x, z in ((3, 26), (26, 26), (3, 6), (26, 6)): [g.set(x, y, z, 'small_bell') for y in (1,)]
    for y in (3, 8, 13): [g.set(x, y, z, LAMP) for x, z in ((0, 0), (29, 0), (0, 29), (29, 29))]
    g.box(1, 15, 14, 28, 15, 15, 'stripped_oak_log[axis=x]'); g.box(14, 15, 1, 15, 15, 28, 'stripped_oak_log[axis=z]'); [g.set(x, 14, z, LAMP) for x, z in ((5, 14), (24, 14), (14, 6), (14, 24))]
    g.mark(14, 11, 15, 'miniboss')


@prefab('bell_roof', (15, 22, 15), base=(7, 0, 7))
def bell_roof(g):
    g.walls(0, 0, 0, 14, 0, 14, BR); g.walls(0, 1, 0, 14, 1, 14, f'{M}_wall'); g.where(0, 0, 0, 14, 16, 14, lambda X, Y, Z: (np.maximum(abs(X - 7), abs(Z - 7)) <= 6.4 * (1 - Y / 17) ** 1.25) & (np.maximum(abs(X - 7), abs(Z - 7)) > 6.4 * (1 - Y / 17) ** 1.25 - 1.6), SL); g.box(7, 15, 7, 7, 17, 7, GT); g.set(7, 18, 7, SHINE)
    for x in (0, 14):
        for z in (0, 14): g.set(x, 2, z, LAMP)


@prefab('bell_cloud', (29, 14, 29), base=(14, 13, 14))
def bell_cloud(g):
    g.where(0, 0, 0, 28, 13, 28, lambda X, Y, Z: ((X - 14) / 14.) ** 2 + ((Z - 14) / 14.) ** 2 + ((13 - Y) / 13.5) ** 2 + g.noise(X + Y, Z - Y, 7, 3) * .16 < .93, 'cloud')


D = 52
@prefab('bell_tower_ledge', (45, D + 12, 40), base=(22, 1, 14))
def bell_tower_ledge(g):
    """Up there a ledge of cloud before the door. Down here a stop with a lamp and ribbons. No bridge leads up."""
    y, c = D + 1, 22  # the ledge lies as high as the floor of the hall
    g.where(6, y - 11, 0, 38, y, 18, lambda X, Y, Z: ((X - c) / 13.5) ** 2 + ((Z - 2) / 14.) ** 2 + ((y - Y) / 11.) ** 2 + g.noise(X + Y, Z - Y, 6, 5) * .15 < .95, 'cloud'); g.box(c - 2, y, 0, c + 2, y, 9, WHITE); g.box(c - 3, y, 0, c - 3, y, 9, BR); g.box(c + 3, y, 0, c + 3, y, 9, BR)
    for x in (c - 5, c + 5): g.set(x, y, 4, M); g.box(x, y + 1, 4, x, y + 3, 4, f'{M}_wall'); g.set(x, y + 4, 4, LAMP)
    g.set(c + 6, y, 7, M); ribbon(g, c + 6, y + 1, 7, 'east'); g.mark(c, y + 1, 0, 'door')
    # on the ground
    g.box(17, 0, 20, 39, 1, 39, WHITE); g.box(14, 0, 22, 16, 1, 37, 'grass_block'); g.floor(17, 1, 20, 39, 39, M, border=BR, checker=CB); [g.set(x, 2, z, 'small_bell') for x in (18, 38) for z in (21, 38)]; g.set(20, 2, 21, 'wind_ribbon[facing=north]'); g.mark(31, 2, 30, 'waystation')


dungeon('bell_tower', rooms=(8, 9), floors=(3, 4), depth=D, outside='bell_tower_ledge', under='bell_cloud', roof='bell_roof', zones=['loose_acre'], wall=CB, stairs=M, boss='bellkeeper')
