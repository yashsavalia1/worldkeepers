"""The rooms of the Training Fort, the Crane Yard and the Rope Fort. Everything else that stands in this world is in seventh_expedition_builds.py."""
import math
import numpy as np
from wk import *
from rooms import *

LAMP = 'line_lamp'


def sides(g, doors):
    X, _, Z = g.size; return doors.split() if any(c.isdigit() for c in doors) else [s + str(i) for s in doors for i in range((X if s in 'NS' else Z) // 15)]


def frames(g, doors, post, beam=None, lamp=LAMP):
    """Two posts, a beam and a lamp around every place where a door may come."""
    X, _, Z = g.size
    for s in sides(g, doors):
        a, i = s[0], int(s[1:]) * 15; ns = a in 'NS'; q = 0 if a in 'NW' else (Z if ns else X) - 1; n = 1 if q == 0 else -1
        at = (lambda u, v, d=0: (i + u, v, q + d * n)) if ns else (lambda u, v, d=0: (q + d * n, v, i + u))
        for u in (5, 9):
            for v in range(1, 5): g.set(*at(u, v), post)
        for u in range(5, 10): g.set(*at(u, 4), beam or post); g.set(*at(u, 5), beam or post)
        if lamp: g.set(*at(7, 5), lamp)


def foes(g, *at):
    for name, x, z, *y in at: g.mark(x, y[0] if y else 1, z, f'foe:{name}')


def chest(g, x, z, facing='south', y=1): g.set(x, y, z, f'chest[facing={facing}]'); g.mark(x, y, z, 'chest')
def hung(g, *at, top=6):
    for x, z in at: g.set(x, top, z, 'chain'); g.set(x, top - 1, z, LAMP)
def pole(g, x, z, h=3, m='spruce_fence'): g.box(x, 1, z, x, h, z, m); g.set(x, h + 1, z, LAMP)


# === The Training Fort: red brick, gravel yards, straw, and a lot of red coats ============================================
BRICK = mix(('fort_brick', 12), ('bricks', 2), ('granite', 1))
GRAVEL = mix(('parade_gravel', 8), ('coarse_dirt', 1), ('gravel', 1))
OAK, ASH = 'dark_oak_log', 'polished_andesite'


def yard(g, doors='NESW', ground=GRAVEL, high=5):
    """A yard under the open sky. Brick walls with teeth, and buttresses that carry the lamps."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground); g.walls(0, 0, 0, X - 1, high, Z - 1, BRICK); g.walls(0, high + 1, 0, X - 1, high + 1, Z - 1, 'polished_andesite_slab[type=bottom]')
    for x in range(X):
        for z in range(Z):
            if (x in (0, X - 1) or z in (0, Z - 1)) and (x + z) % 4 < 2: g.set(x, high + 1, z, BRICK)
    for x in range(0, X, 15):
        for z in (1, Z - 2): [(g.box(x + d, 1, z, x + d, 3, z, BRICK), g.set(x + d, 4, z, LAMP)) for d in (3, 11)]
    for z in range(0, Z, 15):
        for x in (1, X - 2): [(g.box(x, 1, z + d, x, 3, z + d, BRICK), g.set(x, 4, z + d, LAMP)) for d in (3, 11)]
    frames(g, doors, ASH)


def casemate(g, doors='NESW', floor='spruce_planks', lamps=True):
    """A long low room inside the wall: brick below, dark beams above."""
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, 7, Z - 1, BRICK, floor=floor, roof='dark_oak_planks'); g.walls(0, 1, 0, X - 1, 1, Z - 1, 'stone_bricks')
    for x in range(0, X, 15):
        for d in (2, 12): [g.box(x + d, 1, z, x + d, 6, z, OAK) for z in (0, Z - 1)]; g.box(x + d, 6, 1, x + d, 6, Z - 2, 'dark_oak_log[axis=z]')
    if lamps: hung(g, *[(x + a, z + b) for x in range(0, X, 15) for z in range(0, Z, 15) for a, b in ((4, 4), (10, 10))])
    frames(g, doors, ASH)


def straw(g, x, z, hat='carved_pumpkin[facing=south]'):
    """One of the dummies that never moved."""
    g.set(x, 1, z, 'dark_oak_fence'); g.set(x, 2, z, 'hay_block'); g.set(x, 3, z, hat)


def gun(g, x, z, facing='north'):
    """A cannon on a wooden cradle, five long."""
    dx, dz = dict(north=(0, -1), south=(0, 1), east=(1, 0), west=(-1, 0))[facing]
    for k in (-1, 0, 1): g.set(x + dx * k, 1, z + dz * k, 'dark_oak_planks')
    for k in (-1, 0, 1, 2): g.set(x + dx * k, 2, z + dz * k, 'black_plate')
    for s in (-1, 1): g.set(x + dz * s, 1, z + dx * s, 'dark_oak_trapdoor[open=true,facing=%s]' % (('west' if s < 0 else 'east') if dz else ('north' if s < 0 else 'south')))


def bucket_rack(g, x, z, n=3):
    for k in range(n): g.set(x + k, 1, z, 'cauldron')


@room('training_fort', 'fort_door', kind='entrance')
def fort_door(g):
    """Behind the gate: two guard boxes and a very tidy heap of cannonballs."""
    yard(g)
    for x, z in ((2, 2), (12, 2)): g.box(x - 1, 1, z - 1, x + 1, 3, z + 1, BRICK); g.box(x, 1, z, x, 2, z + 1, 'air'); g.box(x - 1, 4, z - 1, x + 1, 4, z + 1, 'dark_oak_planks'); g.set(x, 3, z, LAMP)
    for x, y, z in ((2, 1, 12), (3, 1, 12), (2, 1, 11), (3, 1, 11), (2, 2, 11)): g.set(x, y, z, 'black_plate')
    g.box(11, 1, 12, 12, 1, 12, 'sandbags'); g.set(12, 2, 12, 'sandbags'); foes(g, ('straw_recruit', 5, 11), ('straw_recruit', 9, 11))


@room('training_fort', 'first_yard', cells=(2, 1), always=True)
def first_yard(g):
    """The first yard: two straight rows of dummies. Half of them are only straw."""
    yard(g); g.box(3, 0, 4, 26, 0, 4, 'chalk_bed'); g.box(3, 0, 10, 26, 0, 10, 'chalk_bed')
    for x in (4, 12, 17, 25): straw(g, x, 4)
    for x in (10, 19): straw(g, x, 10, 'cauldron')
    foes(g, *[('straw_recruit', x, z) for x, z in ((8, 4), (21, 4), (4, 10), (14, 10), (24, 10))], ('soldier_3', 15, 7))


@room('training_fort', 'second_yard', cells=(2, 2), always=True)
def second_yard(g):
    """The second yard: a chalk square, a stand for the officers, and guns that shoot straw."""
    yard(g); g.walls(6, 0, 6, 23, 0, 23, 'chalk_bed'); g.line((6, 0, 6), (23, 0, 23), 'chalk_bed'); g.line((6, 0, 23), (23, 0, 6), 'chalk_bed'); g.box(12, 0, 12, 17, 0, 17, ASH)
    g.box(13, 1, 13, 16, 1, 16, 'dark_oak_planks'); g.box(13, 2, 13, 16, 2, 13, 'dark_oak_fence'); g.box(14, 2, 14, 14, 6, 14, 'stripped_birch_log'); g.box(15, 5, 14, 18, 6, 14, 'red_wool'); g.set(14, 7, 14, LAMP); g.set(15, 1, 17, 'dark_oak_stairs[facing=north]'); g.set(14, 1, 17, 'dark_oak_stairs[facing=north]')
    gun(g, 4, 17, 'east'); gun(g, 25, 12, 'west'); [straw(g, x, z) for x, z in ((3, 3), (26, 3), (3, 26), (26, 26))]; [pole(g, x, z, 3, 'dark_oak_fence') for x, z in ((10, 10), (19, 19), (10, 19), (19, 10))]
    foes(g, *[('straw_recruit', x, z) for x, z in ((8, 13), (21, 15), (9, 22), (21, 22))], ('soldier_3', 11, 7), ('soldier_3', 18, 7), ('empty_coat', 15, 21)); chest(g, 16, 14, 'east', 2)


@room('training_fort', 'third_yard', cells=(1, 2), always=True)
def third_yard(g):
    """The third yard: a climbing wall, a ditch with planks, and no way around."""
    yard(g)
    for z in (9, 20):
        g.box(1, 1, z, 5, 2, z, 'spruce_planks'); g.box(9, 1, z, 13, 2, z, 'spruce_planks'); g.box(1, 3, z, 5, 3, z, 'spruce_fence'); g.box(9, 3, z, 13, 3, z, 'spruce_fence')
    g.box(1, 0, 13, 13, 0, 16, 'mud'); g.box(6, 0, 13, 8, 0, 16, 'spruce_planks'); [g.set(x, 1, z, 'sandbags') for x, z in ((2, 12), (3, 12), (11, 17), (12, 17))]; straw(g, 3, 4); straw(g, 11, 25, 'cauldron')
    foes(g, *[('straw_recruit', x, z) for x, z in ((4, 6), (10, 12), (4, 17), (10, 23))], ('empty_coat', 7, 19), ('soldier_3', 7, 25))


@room('training_fort', 'barracks', cells=(2, 1), kind='treasure')
def barracks(g):
    """Ten beds, made with a ruler. Nobody has slept in them for years."""
    casemate(g)
    for x in (2, 11, 17, 26):
        g.bed(x, 1, 1, 'north', 'red', 'dark_oak', side=False); g.bed(x + 1, 1, 1, 'north', 'red', 'dark_oak', side=False); g.set(x - 1, 1, 1, 'barrel[facing=up]')
        g.bed(x, 1, 13, 'south', 'red', 'dark_oak', side=False); g.set(x + 1, 1, 13, 'barrel[facing=up]')
    g.box(13, 1, 6, 16, 1, 8, 'dark_oak_slab[type=top]'); g.set(14, 2, 7, 'candle[candles=3,lit=true]'); chest(g, 28, 4, 'west'); chest(g, 1, 11, 'east'); foes(g, ('empty_coat', 9, 7), ('empty_coat', 20, 8), ('soldier_3', 24, 6))


@room('training_fort', 'mess_hall', kind='rest')
def mess_hall(g):
    """Long tables, twelve plates. The soup is still warm."""
    casemate(g)
    for z in (4, 10): g.box(3, 1, z, 5, 1, z, 'dark_oak_slab[type=top]'); g.box(9, 1, z, 11, 1, z, 'dark_oak_slab[type=top]'); [g.set(x, 2, z, 'worn_cup') for x in (3, 5, 9, 11)]; [g.set(x, 1, z + s, f"dark_oak_stairs[facing={'south' if s > 0 else 'north'}]") for x in (3, 4, 10, 11) for s in (-1, 1)]
    g.box(12, 1, 1, 13, 3, 2, 'bricks'); g.set(12, 1, 2, 'smoker[facing=south,lit=true]'); g.set(13, 1, 3, 'water_cauldron[level=3]'); g.set(1, 1, 1, 'barrel[facing=up]'); g.set(1, 1, 2, 'hay_block'); chest(g, 1, 13, 'east')


@room('training_fort', 'coat_room')
def coat_room(g):
    """Red coats on pegs, row behind row. Some of them get down when somebody comes in."""
    casemate(g, floor=mix(('spruce_planks', 5), ('red_wool', 1)))
    for z in (3, 11):
        for x0 in (2, 10): g.box(x0, 4, z, x0 + 2, 4, z, 'dark_oak_fence'); [(g.set(x, 3, z, 'red_wool'), g.set(x, 2, z, 'red_wool')) for x in (x0, x0 + 2)]; g.set(x0 + 1, 3, z, 'red_wool'); g.box(x0 + 1, 5, z, x0 + 1, 6, z, 'dark_oak_fence')
    g.box(1, 1, 7, 1, 1, 7, 'loom'); foes(g, ('empty_coat', 4, 6), ('empty_coat', 10, 6), ('empty_coat', 4, 9), ('empty_coat', 10, 9))


@room('training_fort', 'gun_room', kind='treasure', doors='NSW')
def gun_room(g):
    """Two cannons look out through the wall. Behind them lies everything one needs to build a third."""
    casemate(g, 'NSW', floor='stone_bricks'); gun(g, 11, 4, 'east'); gun(g, 11, 10, 'east'); [g.box(14, 2, z, 14, 3, z, 'iron_bars') for z in (4, 10)]
    for x, y, z in ((2, 1, 2), (3, 1, 2), (2, 1, 3), (3, 1, 3), (2, 2, 2)): g.set(x, y, z, 'black_plate')
    g.box(1, 1, 11, 2, 1, 13, 'barrel[facing=up]'); g.set(1, 2, 12, 'barrel[facing=up]'); chest(g, 12, 13, 'north'); chest(g, 12, 1, 'south'); chest(g, 4, 13, 'north'); foes(g, ('soldier_3', 6, 5), ('soldier_3', 6, 9))


@room('training_fort', 'wire_lane', kind='trap')
def wire_lane(g):
    """An exercise lane full of thorns. The way through is crooked, and a coat waits at the bend."""
    yard(g, ground=mix(('mud', 3), ('coarse_dirt', 3), ('parade_gravel', 1))); way = np.zeros((15, 15), bool)
    for ax in (0, 1):
        for t in np.linspace(0, 1, 90): u = 1 + 12 * t; v = 7 + math.sin(t * math.pi * 2) * 2.6; x, z = (u, v) if ax else (v, u); way[max(1, int(x) - 1):int(x) + 2, max(1, int(z) - 1):int(z) + 2] = True
    for x in range(1, 14):
        for z in range(1, 14):
            if not way[x, z] and g.free(x, 1, z): g.set(x, 1, z, 'sweet_berry_bush[age=3]' if (x * 3 + z * 5) % 3 else 'dark_oak_fence')
            if not way[x, z] and g.get(x, 1, z) == 'sweet_berry_bush[age=3]': g.set(x, 0, z, 'coarse_dirt')
    g.box(1, 1, 1, 4, 1, 4, 'air'); g.box(1, 0, 1, 4, 0, 4, 'spruce_planks'); chest(g, 1, 1, 'south'); foes(g, ('empty_coat', 7, 7), ('straw_recruit', 9, 5), ('straw_recruit', 5, 9))


@room('training_fort', 'powder_store', kind='trap')
def powder_store(g):
    """Barrels of powder, and a floor that somebody has set on fire. Step from stone to stone."""
    casemate(g, floor='stone_bricks'); g.where(3, 0, 3, 11, 0, 11, lambda X, Y, Z: (X * 2 + Z * 3) % 5 < 2, 'magma_block'); g.box(7, 0, 1, 7, 0, 13, 'stone_bricks'); g.box(1, 0, 7, 13, 0, 7, 'stone_bricks')
    for x, z in ((1, 1), (2, 1), (1, 2), (12, 13), (13, 13), (13, 12), (13, 1), (1, 13)): g.set(x, 1, z, 'barrel[facing=up]')
    g.set(1, 2, 1, 'barrel[facing=south]'); g.set(13, 2, 13, 'barrel[facing=north]'); chest(g, 12, 2, 'west'); foes(g, ('soldier_3', 4, 10), ('empty_coat', 10, 4))


@room('training_fort', 'drill_office', kind='treasure', doors='SW')
def drill_office(g):
    """The office of the drill sergeant. On the board: 73,048 days without an attack."""
    casemate(g, 'SW'); g.rug(4, 1, 5, 10, 9, 'red', 'yellow'); g.box(6, 1, 3, 8, 1, 3, 'dark_oak_slab[type=top]'); g.set(7, 2, 3, 'candle[candles=4,lit=true]'); g.set(7, 1, 2, 'dark_oak_stairs[facing=north]'); g.box(4, 3, 0, 10, 5, 0, 'black_concrete'); g.box(5, 4, 0, 9, 4, 0, 'white_concrete')
    g.shelf(13, 1, 7, 5, 3, 'west', trim='dark_oak_planks'); g.box(1, 1, 1, 1, 2, 2, 'red_wool'); chest(g, 12, 13, 'north'); chest(g, 2, 1, 'south'); foes(g, ('soldier_3', 6, 11), ('soldier_3', 10, 11))


@room('training_fort', 'flag_court')
def flag_court(g):
    """A small court with a flag as big as the court."""
    yard(g, ground=mix(('stone_bricks', 5), ('parade_gravel', 2))); g.cyl(7, 1, 7, 1.5, 1, ASH); g.box(7, 2, 7, 7, 7, 7, 'stripped_birch_log'); g.box(8, 5, 7, 11, 7, 7, 'red_wool'); g.box(8, 6, 7, 11, 6, 7, 'white_wool')
    for x, z in ((3, 11), (11, 11), (3, 3), (11, 3)): g.set(x, 1, z, 'sandbags'); g.set(x + (1 if x < 7 else -1), 1, z, 'sandbags')
    foes(g, ('soldier_3', 4, 7), ('soldier_3', 10, 7), ('straw_recruit', 7, 11), ('straw_recruit', 7, 3))


@room('training_fort', 'shooting_range', cells=(2, 1))
def shooting_range(g):
    """Targets at one end, sandbags at the other. They are still practising."""
    yard(g, ground=mix(('grass_block', 4), ('coarse_dirt', 1))); [(g.set(x, 1, z, 'dark_oak_fence'), g.set(x, 2, z, 'target')) for x, z in ((27, 2), (27, 4), (27, 10), (27, 12))]; [(g.box(x, 1, z, x, 2, z, 'hay_block')) for x, z in ((28, 2), (28, 4), (28, 10), (28, 12))]
    for z in (2, 3, 11, 12): g.box(5, 1, z, 5, 1, z, 'sandbags')
    g.box(12, 1, 3, 13, 1, 3, 'hay_block'); g.box(17, 1, 11, 18, 1, 11, 'hay_block'); [g.box(x, 0, 1, x, 0, 13, 'chalk_bed') for x in (7, 14, 21)]; foes(g, ('soldier_3', 4, 5), ('soldier_3', 4, 9), ('straw_recruit', 15, 7), ('straw_recruit', 22, 5), ('straw_recruit', 22, 10))


@room('training_fort', 'drill_square', cells=(3, 3), kind='miniboss', tall=True)
def drill_square(g):
    """The biggest yard of all. In the middle of the ring stands the dummy that everybody hit, every day."""
    yard(g, high=8); c = 22; g.cyl(c, 0, c, 19, 1, mix(('sand', 4), ('parade_gravel', 2))); g.ring(c, 0, c, 19, ASH, t=2); g.ring(c, 0, c, 11, 'chalk_bed'); g.ring(c, 0, c, 3, 'chalk_bed'); [g.line((c + 3 * math.cos(a), 0, c + 3 * math.sin(a)), (c + 11 * math.cos(a), 0, c + 11 * math.sin(a)), 'chalk_bed') for a in np.arange(0, 6.2, math.pi / 3)]
    for x, z in ((4, 4), (40, 4), (4, 40), (40, 40)): g.box(x - 2, 1, z - 2, x + 2, 9, z + 2, BRICK); g.box(x - 3, 10, z - 3, x + 3, 10, z + 3, ASH); g.pyramid(x, 11, z, 3, 4, 'dark_oak_planks'); g.set(x + (3 if x < c else -3), 6, z, LAMP); g.set(x, 6, z + (3 if z < c else -3), LAMP)
    for s in (-1, 1):
        for a, b in ((12, 17), (27, 32)):
            [g.box(a, 1 + k, c + s * (18 + k) + s, b, 1 + k, c + s * (18 + k) + s, f"dark_oak_stairs[facing={'north' if s < 0 else 'south'}]") for k in range(2)]; [g.box(c + s * (18 + k) + s, 1 + k, a, c + s * (18 + k) + s, 1 + k, b, f"dark_oak_stairs[facing={'west' if s < 0 else 'east'}]") for k in range(2)]
            g.box(a, 1, c + s * 20, b, 1, c + s * 20, 'dark_oak_planks'); g.box(c + s * 20, 1, a, c + s * 20, 1, b, 'dark_oak_planks')
    for a in range(0, 360, 45): x, z = c + 17 * math.cos(math.radians(a + 22)), c + 17 * math.sin(math.radians(a + 22)); g.set(x, 0, z, LAMP)
    for x, z in ((9, 9), (35, 9), (9, 35), (35, 35)): straw(g, x, z)
    g.mark(c, 1, c, 'miniboss')


@prefab('training_fort_gate', (75, 52, 46), base=(37, 5, 0))
def training_fort_gate(g):
    """Two points of a brick star with a gate between them, a ditch in front, and flags that one sees from hill to hill."""
    c, y = 37, 5; X, Z = np.meshgrid(np.arange(75), np.arange(46), indexing='ij'); far = np.maximum(np.abs(X - c) - 26, 0) * .9 + Z * .72 + 2 * g.noise(X * 1., Z * 1., 7); land = far < 30
    g.where(0, y - 1, 0, 74, y, 45, lambda *_: land[:, None, :], mix(('grass_block', 6), ('coarse_dirt', 1), ('moss_block', 1))); g.where(0, y + 1, 0, 74, y + 24, 45, lambda *_: land[:, None, :], 'air')
    star = lambda q: ((np.abs(X - c) < 34 + q) & (Z < 9 + q)) & ((Z < 4 + q) | (np.abs(np.abs(X - c) - 20) < (9 + q - Z) * 0 + 14 + q - (np.maximum(Z, 0) * .2))) | ((np.abs(np.abs(X - c) - 20) + Z * .72 < 17 + q))   # two arrow heads
    solid = star(0) & (np.abs(X - c) > 3); ditch = star(5) & ~star(1) & (np.abs(X - c) > 3)
    g.where(0, y - 3, 0, 74, y, 45, lambda *_: ditch[:, None, :], 'air'); g.where(0, y - 4, 0, 74, y - 4, 45, lambda *_: star(5)[:, None, :], 'mud'); g.where(0, y - 3, 0, 74, y - 3, 45, lambda *_: ditch[:, None, :], 'water')
    g.where(0, y - 3, 0, 74, y + 10, 45, lambda *_: solid[:, None, :], BRICK); g.where(0, y + 11, 0, 74, y + 11, 45, lambda *_: star(1)[:, None, :] & (np.abs(X - c) > 3)[:, None, :], ASH)
    rim = star(1) & ~star(-1) & (np.abs(X - c) > 3); g.where(0, y + 12, 0, 74, y + 12, 45, lambda *_: rim[:, None, :], BRICK); g.where(0, y + 13, 0, 74, y + 13, 45, lambda *_: (rim & ((X + Z) % 4 < 2))[:, None, :], BRICK)
    for s in (-1, 1):   # a gun and a tower on each point
        x = c + s * 20; g.line((x, y + 13, 10), (x, y + 14, 19), 'black_plate', .9); g.box(x - 1, y + 12, 9, x + 1, y + 12, 12, 'dark_oak_planks'); g.tower(x, y + 11, 4, 4, 14, 'fort_brick', 'dark_oak_planks', 'cone', trim=ASH, stair=False, door=None)
        g.box(x, y + 31, 4, x, y + 38, 4, 'stripped_birch_log'); g.box(x + s, y + 34, 4, x + s * 6, y + 37, 4, 'red_wool'); g.box(x + s, y + 35, 4, x + s * 6, y + 35, 4, 'white_wool'); g.box(x - 1, y + 3, 17, x + 1, y + 8, 17, 'air')
        g.box(c + s * 4, y, 0, c + s * 6, y + 15, 8, BRICK); g.box(c + s * 4, y + 16, 0, c + s * 6, y + 16, 8, ASH); g.set(c + s * 5, y + 17, 8, LAMP); g.set(c + s * 4, y + 4, 9, LAMP); g.box(c + s * 5, y + 7, 9, c + s * 5, y + 13, 9, 'red_wool')
    g.box(c - 3, y + 6, 0, c + 3, y + 14, 7, BRICK); g.box(c - 3, y + 15, 0, c + 3, y + 15, 7, ASH); g.box(c - 2, y + 9, 8, c + 2, y + 12, 8, 'black_plate'); g.box(c - 1, y + 10, 8, c + 1, y + 11, 8, 'white_concrete')
    g.box(c - 3, y - 4, 0, c + 3, y, 24, 'stone_bricks'); g.box(c - 2, y, 0, c + 2, y, 32, 'spruce_planks'); g.box(c - 3, y + 1, 0, c + 3, y + 5, 7, 'air'); [g.set(c + d, y + 5, 7, 'iron_bars') for d in range(-3, 4)]; g.set(c, y + 5, 3, LAMP)
    for s in (-1, 1): [g.set(c + s * 3, y + 1, z, 'fort_brick_wall') for z in range(9, 25)]; [g.set(c + s * 3, y + 2, z, LAMP) for z in (11, 17, 24)]
    for x, z in ((c - 9, 27), (c + 9, 26), (c - 12, 31)): straw(g, x, z) if False else (g.set(x, y + 1, z, 'dark_oak_fence'), g.set(x, y + 2, z, 'hay_block'), g.set(x, y + 3, z, 'carved_pumpkin[facing=south]'))
    g.mark('npc:nibbs', c + 5, y + 1, 27); g.mark('door', c, y + 1, 0); g.box(c - 23, y - 1, 26, c - 13, y, 36, mix(('stone_bricks', 4), ('parade_gravel', 1))); g.box(c - 23, y + 1, 26, c - 13, y + 15, 36, 'air'); g.mark('waystation:training_fort', c - 18, y + 1, 31)


dungeon('training_fort', rooms=(9, 12), floors=(1, 1), depth=0, outside='training_fort_gate', wall='fort_brick', stairs='stone_bricks', zones=['parade'], boss='dummy')


# === The Crane Yard: soot, iron, rails, and loads that hang in the air ======================================================
SOOT = mix(('soot_brick', 10), ('polished_blackstone_bricks', 2), ('black_plate', 1))
SLAG = mix(('slag', 6), ('coarse_dirt', 2), ('gravel', 1))
IRON = 'black_plate'


def shed(g, doors='NESW', floor=mix(('polished_blackstone_bricks', 5), ('slag', 2)), wall=SOOT, top=7):
    """Black brick, iron ribs, a tin roof."""
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, wall, floor=floor, roof='corrugated')
    for x in range(0, X, 15):
        for d in (0, 3, 11, 14): [g.box(x + d, 1, z, x + d, top, z, IRON) for z in (0, Z - 1)]
        for d in (3, 11): g.box(x + d, top - 1, 1, x + d, top - 1, Z - 2, 'line_pipe[axis=z]')
    for z in range(0, Z, 15):
        for d in (0, 3, 11, 14): [g.box(x, 1, z + d, x, top, z + d, IRON) for x in (0, X - 1)]
    [(g.set(x + a, y, z + b, 'chain') if y > top - 3 else None) for x in range(0, X, 15) for z in range(0, Z, 15) for a, b in ((4, 4), (10, 10)) for y in (top - 1, top - 2)]
    for x in range(0, X, 15):
        for z in range(0, Z, 15): [g.set(x + a, top - 3, z + b, LAMP) for a, b in ((4, 4), (10, 10))]
    frames(g, doors, 'cast_stone', 'orange_concrete')


def lot(g, doors='NESW', ground=SLAG, high=6):
    """A yard with an iron fence on a brick foot."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground); g.walls(0, 0, 0, X - 1, high - 2, Z - 1, SOOT); g.walls(0, high - 1, 0, X - 1, high, Z - 1, 'iron_bars')
    for x in range(0, X, 15):
        for d in (0, 4, 10, 14): [g.box(x + d, 1, z, x + d, high + 1, z, IRON) for z in (0, Z - 1)]; d in (4, 10) and [g.set(x + d, 3, z, LAMP) for z in (1, Z - 2)]
    for z in range(0, Z, 15):
        for d in (0, 4, 10, 14): [g.box(x, 1, z + d, x, high + 1, z + d, IRON) for x in (0, X - 1)]; d in (4, 10) and [g.set(x, 3, z + d, LAMP) for x in (1, X - 2)]
    frames(g, doors, 'cast_stone', 'orange_concrete')


def heap(g, x, z, r=2, m=mix(('slag', 5), ('raw_iron_block', 1), ('corrugated', 1), ('line_pipe', 1))): g.cone(x, 1, z, r, r + 1, m)
def wagon(g, x, z, long='x', load='coal_block'):
    dx, dz = (1, 0) if long == 'x' else (0, 1)
    for k in range(-2, 3): g.box(x + dx * k - dz, 1, z + dz * k - dx, x + dx * k + dz, 1, z + dz * k + dx, IRON); g.box(x + dx * k - dz, 2, z + dz * k - dx, x + dx * k + dz, 2, z + dz * k + dx, load if abs(k) < 2 else IRON)
def gears(g, x, y, z, r, axis='x'): g.ring(x, y, z, r, 'line_pipe', axis=axis); g.sphere(x, y, z, 1, 'orange_concrete')


@room('crane_yard', 'yard_door', kind='entrance')
def yard_door(g):
    """Behind the blown up gate: a barrier, a clock for the shifts, and rubble."""
    lot(g); [g.box(x, 1, z, x, 1 + (x + z) % 2, z, SOOT) for x, z in ((3, 12), (4, 12), (11, 12), (12, 11))]; g.box(1, 1, 1, 2, 3, 3, 'cast_stone'); g.set(2, 2, 2, 'orange_stained_glass'); g.box(1, 4, 1, 2, 4, 3, 'corrugated'); g.box(11, 1, 2, 13, 1, 2, 'orange_concrete'); foes(g, ('rivetjack', 4, 6), ('soldier_5', 10, 9))


@room('crane_yard', 'scrap_rows', cells=(2, 1))
def scrap_rows(g):
    """Four heaps of scrap, sorted by nothing."""
    lot(g); [heap(g, x, z, r) for x, z, r in ((4, 3, 2), (12, 11, 2), (18, 3, 2), (25, 11, 2))]; gears(g, 11, 4, 2, 2, 'z'); gears(g, 20, 4, 12, 2, 'z'); g.box(3, 1, 12, 5, 1, 12, 'line_pipe[axis=x]'); foes(g, ('rivetjack', 8, 8), ('rivetjack', 21, 6), ('soldier_4', 15, 7), ('soldier_4', 26, 6)); chest(g, 28, 1, 'west')


@room('crane_yard', 'wheel_store', kind='treasure')
def wheel_store(g):
    """Gears on the walls, from as big as a plate to as big as a cow."""
    shed(g); [gears(g, 1, y, z, r) for y, z, r in ((4, 2, 1), (3, 12, 1))]; [gears(g, 13, y, z, r) for y, z, r in ((3, 2, 1), (4, 12, 1))]; g.box(2, 1, 12, 3, 1, 13, 'line_pipe[axis=y]'); g.set(2, 2, 12, 'orange_concrete'); chest(g, 12, 13, 'north'); chest(g, 2, 1, 'south'); foes(g, ('soldier_5', 5, 9), ('soldier_5', 9, 5), ('rivetjack', 9, 10))


@room('crane_yard', 'high_wall', cells=(2, 3), tall=True, always=True, doors='N0 N1 E0 W0 S0 S1 E2 W2', walk='loads')
def high_wall(g):
    """A wall as high as a house, right through the middle. Two loads swing over it, back and forth, all day."""
    lot(g); X, Z = 30, 45; g.box(1, 1, 21, 28, 10, 23, mix(('polished_blackstone', 3), ('cast_stone', 2), ('black_plate', 1))); g.box(1, 11, 21, 28, 11, 23, 'orange_concrete'); g.box(1, 12, 22, 28, 12, 22, 'iron_bars'); [g.set(x, 5, z, LAMP) for x in (4, 14, 15, 25) for z in (20, 24)]
    for x in (8, 21):   # the rails up there, and the pads on the ground
        g.box(x, 15, 4, x, 15, 40, 'line_pipe[axis=z]'); [g.box(x + d, 1, z, x + d, 15, z, IRON) for d in (-3, 3) for z in (4, 40)]; [g.box(x - 3, 15, z, x + 3, 15, z, 'orange_concrete') for z in (4, 40)]; g.box(x, 13, 22, x, 14, 22, 'air')
        for z in (10, 34): g.box(x - 2, 0, z - 2, x + 2, 0, z + 2, 'orange_concrete'); g.box(x - 1, 0, z - 1, x + 1, 0, z + 1, IRON); [g.set(x + a, 0, z + b, LAMP) for a in (-2, 2) for b in (-2, 2)]
    g.box(7, 11, 21, 9, 12, 23, 'air'); g.box(20, 11, 21, 22, 12, 23, 'air'); g.mark(8, 1, 10, 'own:load_a_0'); g.mark(8, 1, 34, 'own:load_b_0'); g.mark(21, 1, 34, 'own:load_a_1'); g.mark(21, 1, 10, 'own:load_b_1')
    heap(g, 3, 17, 2); heap(g, 26, 28, 2); wagon(g, 14, 16); wagon(g, 15, 29); foes(g, ('soldier_4', 14, 8), ('rivetjack', 4, 12), ('soldier_5', 25, 9), ('soldier_4', 14, 36), ('rivetjack', 25, 33), ('soldier_5', 4, 36))


@room('crane_yard', 'furnace_hall', cells=(2, 1), doors='ESW')
def furnace_hall(g):
    """Two furnaces that nobody can turn off, and hammers beside them."""
    shed(g, 'ESW')
    for x in (4, 25): g.box(x - 2, 1, 1, x + 2, 5, 3, 'soot_brick'); g.box(x - 1, 1, 2, x + 1, 2, 3, 'magma_block'); g.box(x - 1, 1, 3, x + 1, 2, 3, 'iron_bars'); g.box(x, 6, 2, x, 6, 2, 'line_pipe')
    g.box(12, 0, 11, 17, 0, 12, 'magma_block'); g.box(12, 1, 11, 17, 1, 12, 'iron_bars'); [g.set(x, 1, z, 'anvil[facing=north]') for x, z in ((10, 4), (19, 4), (4, 11), (25, 11))]; g.set(11, 1, 4, 'water_cauldron[level=3]'); foes(g, ('soldier_4', 9, 8), ('soldier_4', 20, 8), ('soldier_4', 15, 5), ('rivetjack', 26, 7))


@room('crane_yard', 'olgas_kitchen', kind='rest')
def olgas_kitchen(g):
    """Olga's old kitchen. Her best pots still hang here."""
    shed(g, floor=mix(('white_concrete', 1), ('light_gray_concrete', 1))); g.box(1, 1, 1, 3, 1, 1, 'smooth_stone'); g.set(1, 1, 2, 'smoker[facing=east,lit=true]'); g.set(1, 1, 3, 'smoker[facing=east,lit=true]'); [g.set(x, 2, 1, 'cauldron') for x in (1, 3)]; g.set(2, 2, 1, 'worn_cup')
    [(g.set(x, 5, 11, 'chain'), g.set(x, 4, 11, 'cauldron')) for x in (3, 5)]; g.table(9, 1, 10, 3, 1, 'oak'); g.box(12, 1, 1, 13, 1, 2, 'barrel[facing=up]'); g.set(13, 2, 1, 'hay_block'); chest(g, 13, 13, 'west')


@room('crane_yard', 'rail_shed', cells=(1, 2))
def rail_shed(g):
    """A track with two wagons that will never leave."""
    shed(g); g.box(4, 0, 1, 4, 0, 28, 'spruce_planks'); g.box(4, 1, 1, 4, 1, 28, 'rail[shape=north_south]'); wagon(g, 3, 4, 'z'); wagon(g, 3, 25, 'z', 'raw_iron_block'); g.box(12, 1, 11, 13, 2, 11, 'sandbags'); g.box(11, 1, 18, 13, 1, 18, 'sandbags'); g.set(12, 1, 2, 'barrel[facing=up]'); foes(g, ('soldier_5', 7, 6), ('soldier_5', 9, 6), ('soldier_5', 7, 21), ('soldier_5', 9, 23), ('soldier_4', 10, 14))


@room('crane_yard', 'crate_yard', cells=(2, 2), tall=True)
def crate_yard(g):
    """Crates as big as rooms. One can climb them, and up there lies the best."""
    lot(g); box = lambda x, z, w, d, h, m: (g.box(x, 1, z, x + w - 1, h, z + d - 1, m), g.walls(x, h, z, x + w - 1, h, z + d - 1, 'stripped_spruce_log'))
    box(11, 11, 5, 5, 3, 'spruce_planks'); box(17, 12, 4, 4, 5, 'oak_planks'); box(3, 3, 3, 3, 2, 'spruce_planks'); box(23, 23, 4, 4, 3, 'corrugated'); box(3, 22, 4, 4, 2, 'oak_planks'); box(24, 3, 3, 3, 2, 'spruce_planks')
    g.stairs(9, 1, 13, 3, 'spruce_planks', 'east', 2); g.set(16, 4, 13, 'oak_planks'); g.set(16, 4, 14, 'oak_planks'); g.box(16, 1, 13, 16, 3, 14, 'oak_planks'); g.set(16, 5, 14, 'oak_slab[type=bottom]'); g.set(18, 9, 14, 'chain') if False else None; chest(g, 19, 13, 'west', 6); chest(g, 28, 28, 'west')
    foes(g, ('soldier_4', 8, 8), ('soldier_5', 21, 9), ('soldier_5', 23, 11), ('rivetjack', 9, 21), ('soldier_4', 20, 20), ('rivetjack', 13, 13, 4))


@room('crane_yard', 'steam_pipes', kind='trap')
def steam_pipes(g):
    """Pipes along and across. Some of the floor grates are glowing hot."""
    shed(g, floor=mix(('polished_blackstone_bricks', 3), ('iron_block', .2)))
    for z in (3, 11): g.box(1, 1, z, 4, 1, z, 'line_pipe[axis=x]'); g.box(10, 1, z, 13, 1, z, 'line_pipe[axis=x]'); g.box(1, 3, z, 13, 3, z, 'line_pipe[axis=x]')
    g.where(2, 0, 4, 12, 0, 10, lambda X, Y, Z: ((X + 2 * Z) % 5 == 0) & (np.abs(X - 7) > 1), 'magma_block'); g.where(4, 0, 2, 10, 0, 12, lambda X, Y, Z: ((X * 2 + Z) % 7 == 0) & (np.abs(Z - 7) > 1), 'magma_block'); g.set(2, 1, 6, 'campfire[lit=true,signal_fire=false]'); g.set(12, 1, 8, 'campfire[lit=true]'); chest(g, 13, 1, 'west'); foes(g, ('rivetjack', 5, 8), ('rivetjack', 10, 5))


@room('crane_yard', 'shift_office', kind='treasure', doors='NE')
def shift_office(g):
    """Two desks, back to back. Each has its own calendar."""
    shed(g, 'NE', floor='spruce_planks', wall='cast_stone'); g.box(5, 1, 7, 6, 1, 8, 'dark_oak_slab[type=top]'); g.box(8, 1, 7, 9, 1, 8, 'oak_slab[type=top]'); g.box(7, 1, 6, 7, 3, 9, 'cast_stone'); g.set(5, 2, 7, LAMP); g.set(9, 2, 8, LAMP); g.shelf(1, 1, 11, 5, 3, 'east'); g.box(2, 3, 0, 4, 5, 0, 'white_concrete'); g.box(2, 5, 0, 4, 5, 0, 'red_concrete'); chest(g, 2, 13, 'north'); chest(g, 12, 13, 'north'); foes(g, ('soldier_4', 4, 5), ('soldier_5', 10, 11))


@room('crane_yard', 'chain_store', kind='treasure', doors='NSW')
def chain_store(g):
    """Chains from the ceiling to the floor, like a forest."""
    shed(g, 'NSW'); [g.box(x, 1, z, x, 6, z, 'chain') for x, z in ((3, 3), (4, 5), (5, 10), (3, 11), (10, 3), (11, 5), (12, 7), (10, 11), (11, 9), (12, 3))]; g.cyl(12, 1, 12, 1, 2, 'line_pipe'); chest(g, 13, 10, 'west'); chest(g, 1, 1, 'south'); chest(g, 13, 4, 'west'); foes(g, ('rivetjack', 7, 9), ('soldier_4', 8, 5))


@room('crane_yard', 'sorting_table')
def sorting_table(g):
    """A long belt. Whoever stands still gets sorted."""
    shed(g); g.box(3, 1, 6, 5, 1, 8, 'black_concrete'); g.box(9, 1, 6, 11, 1, 8, 'black_concrete'); [g.set(x, 2, z, m) for x, z, m in ((3, 6, 'raw_iron_block'), (5, 8, 'corrugated_slab'), (10, 7, 'raw_copper_block'), (11, 6, 'line_pipe'))]; heap(g, 2, 12, 1); heap(g, 12, 2, 1); foes(g, ('soldier_5', 7, 4), ('soldier_5', 7, 10), ('soldier_5', 4, 10), ('soldier_5', 10, 4))


@room('crane_yard', 'both_sides', cells=(3, 3), kind='miniboss', tall=True)
def both_sides(g):
    """The wall fell down where the two cranes met. One brake left, one brake right."""
    lot(g, ground=mix(('slag', 3), ('cast_stone', 2), ('gravel', 2)), high=8); c = 22; g.cyl(c, 0, c, 18, 1, mix(('slag', 2), ('cast_stone', 3), ('gravel', 1))); g.ring(c, 0, c, 18, 'orange_concrete'); g.where(1, 0, 1, 21, 0, 43, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 17) & ((X + Z) % 9 == 0), IRON)
    for z0, z1 in ((1, 4), (40, 43)):
        for x in range(13, 32):
            if abs(x % 15 - 7) > 2: g.box(x, 1, z0 if z0 > 9 else z0, x, 2 + (x * 7) % 5, z1, mix(('polished_blackstone', 2), ('cast_stone', 2), ('black_plate', 1)))
    for x, m, n in ((4, 'black_plate', 'fort_brick'), (40, 'cast_stone', 'orange_concrete')):   # the feet of the old towers, one people on each side
        for z in (5, 39): g.box(x - 1, 1, z - 1, x + 1, 13, z + 1, m); [g.box(x - 2, h, z - 2, x + 2, h, z + 2, n) for h in (5, 10)]; g.box(x - 1, 14, z - 1, x + 1, 14, z + 1, LAMP); g.set(x + (2 if x < c else -2), 3, z, LAMP)
    for s in (-1, 1): x, z = c + s * 14, c - s * 6; g.box(x - 1, 0, z - 1, x + 1, 0, z + 1, 'orange_concrete'); g.set(x, 1, z, 'brake'); [g.set(x + a, 0, z + b, LAMP) for a, b in ((-2, 0), (2, 0), (0, -2), (0, 2))]
    for a in range(0, 360, 45): g.set(c + 16.5 * math.cos(math.radians(a)), 0, c + 16.5 * math.sin(math.radians(a)), LAMP)
    heap(g, 8, 13, 2); heap(g, 36, 31, 2); wagon(g, 5, 28, 'z'); wagon(g, 39, 14, 'z'); g.mark(c, 1, c, 'miniboss')


@prefab('crane_yard_gate', (57, 58, 40), base=(28, 3, 0))
def crane_yard_gate(g):
    """A black wall with a cracked gate, three chimneys, and a crane as tall as a church."""
    c, y = 28, 3; X, Z = np.meshgrid(np.arange(57), np.arange(40), indexing='ij'); land = np.hypot((X - c) * .8, Z * .78) < 23 + 2 * g.noise(X * 1., Z * 1., 6); g.where(0, y - 1, 0, 56, y, 39, lambda *_: land[:, None, :], SLAG); g.where(0, y + 1, 0, 56, y + 20, 39, lambda *_: land[:, None, :], 'air')
    g.box(4, y - 2, 0, 52, y + 9, 3, SOOT); [g.box(x, y, 4, x + 1, y + 11, 4, IRON) for x in range(4, 53, 8) if abs(x - c) > 5]; g.box(4, y + 10, 0, 52, y + 10, 4, 'orange_concrete'); g.box(4, y + 11, 3, 52, y + 11, 3, 'iron_bars')
    for s in (-1, 1): g.box(c + s * 5, y, 0, c + s * 8, y + 14, 6, 'cast_stone'); g.box(c + s * 5, y + 15, 0, c + s * 8, y + 15, 6, IRON); g.set(c + s * 6, y + 16, 5, LAMP); g.set(c + s * 5, y + 5, 7, LAMP)
    g.box(c - 4, y + 7, 0, c + 4, y + 12, 5, 'cast_stone'); g.box(c - 4, y + 1, 0, c + 4, y + 6, 6, 'air'); g.box(c - 4, y, 0, c + 4, y, 6, IRON)
    keg = ('.ooo.', 'obbbo', 'orrro', 'obbbo', '.ooo.')   # the painted picture of the Powder Keg over the gate
    for j, row in enumerate(keg):
        for i, k in enumerate(row): g.set(c - 2 + i, y + 12 - j, 6, dict(o='black_concrete', b='brown_concrete', r='red_concrete').get(k, 'white_concrete'))
    [g.set(c + 3, y + 12 - k, 6, m) for k, m in ((0, 'orange_concrete'), (1, 'yellow_concrete'))]; [g.set(c + d, y + h, 1, 'cracked_polished_blackstone_bricks') for d, h in ((-4, 4), (-4, 5), (4, 2), (4, 5), (-3, 6), (3, 6))]
    for x, h in ((9, 30), (15, 24), (47, 34)): g.cone(x, y + 1, 9, 4, 4, 'soot_brick', r2=3); g.tube(x, y + 1, 9, 3, h, 'soot_brick'); [g.ring(x, y + k, 9, 4, IRON) for k in (10, h - 2)]; g.ring(x, y + h, 9, 4, 'fort_brick'); g.cyl(x, y + h - 2, 9, 2, 1, 'hay_block'); g.set(x, y + h - 1, 9, 'campfire[lit=true,signal_fire=true]')
    x, h = 40, 40   # the crane
    for a in (-2, 2):
        for b in (-2, 2): g.box(x + a, y + 1, 14 + b, x + a, y + h, 14 + b, IRON)
    for k in range(3, h, 6): g.walls(x - 2, y + k, 12, x + 2, y + k, 16, 'orange_concrete')
    g.box(x - 3, y + h, 11, x + 3, y + h + 4, 17, 'orange_concrete'); g.box(x - 2, y + h + 1, 17, x + 2, y + h + 3, 17, 'orange_stained_glass'); g.line((x, y + h + 5, 14), (8, y + h + 7, 22), IRON, 1); g.line((x, y + h + 5, 14), (52, y + h + 5, 10), IRON, 1); g.box(50, y + h, 8, 54, y + h + 4, 12, 'polished_blackstone'); g.line((x, y + h + 13, 14), (12, y + h + 8, 21), 'line_pipe'); g.box(x, y + h + 5, 14, x, y + h + 13, 14, IRON); g.set(x, y + h + 14, 14, LAMP); g.box(10, y + 18, 21, 10, y + h + 6, 21, 'chain'); g.box(8, y + 14, 19, 12, y + 17, 23, 'spruce_planks'); g.walls(8, y + 15, 19, 12, y + 15, 23, IRON)
    heap2 = lambda a, b, r: g.cone(a, y + 1, b, r, r, SLAG); heap2(15, 17, 3); heap2(46, 24, 3); g.box(c - 2, y, 7, c + 2, y, 30, mix(('polished_blackstone_bricks', 3), ('slag', 1))); [g.lamp_post(c + a, y + 1, b, 4, 'black_plate_wall', LAMP, None, 'cast_stone') for a, b in ((-5, 12), (5, 20), (-5, 27))]
    g.mark('door', c, y + 1, 0); g.box(14, y - 1, 24, 22, y, 32, SLAG); g.box(14, y + 1, 24, 22, y + 11, 32, 'air'); g.mark('waystation:crane_yard', 18, y + 1, 28)


dungeon('crane_yard', rooms=(9, 12), floors=(1, 1), depth=0, outside='crane_yard_gate', wall='soot_brick', stairs='polished_blackstone_bricks', zones=['scrap_land'], boss='argument')


# === The Rope Fort: rock, orange tents, bridges of rope =====================================================================
ROCK = mix(('stone', 4), ('andesite', 3), ('yard_rock', 3), ('tuff', 1))
TOP = mix(('coarse_dirt', 4), ('grass_block', 4), ('stone', 2), ('podzol', 1))
POST = 'stripped_spruce_log'
WOOL = ['orange_wool', 'white_wool', 'light_blue_wool', 'red_wool', 'yellow_wool']


def crag(g, doors='NESW', ground=TOP, high=6):
    """A hollow between rocks, open to the sky. Stakes and nets on the rim."""
    X, H, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, ground); x, z = np.meshgrid(np.arange(X), np.arange(Z), indexing='ij'); n = g.noise(x * 1., z * 1., 5, X + 2 * Z); edge = np.minimum.reduce([x, z, X - 1 - x, Z - 1 - z]); near = np.zeros(x.shape, bool)
    for s in sides(g, doors): i = int(s[1:]) * 15; a = (slice(i + 5, i + 10), slice(0, 4) if s[0] == 'N' else slice(Z - 4, Z)) if s[0] in 'NS' else (slice(0, 4) if s[0] == 'W' else slice(X - 4, X), slice(i + 5, i + 10)); near[a] = True
    top = np.where(edge == 0, high + np.round(n * 1.4), np.where((edge == 1) & (n > .05) & ~near, 2 + np.round(n * 4), 0))
    g.where(0, 1, 0, X - 1, H - 1, Z - 1, lambda A, B, C: B <= top[:, None, :], ROCK)
    for k in range(3, X - 2, 5): [g.box(k, 1, q, k, min(H - 1, high + 2), q, POST) for q in (0, Z - 1)]
    for k in range(3, Z - 2, 5): [g.box(q, 1, k, q, min(H - 1, high + 2), k, POST) for q in (0, X - 1)]
    frames(g, doors, POST, 'stripped_spruce_log[axis=x]')


def tent(g, x, z, w=2, l=5, m='orange_canvas', along='z', y=1):
    """A ridge tent, open at both ends, a lamp inside."""
    put = (lambda a, h, b, k: g.set(x + a, y + h, z + b, k)) if along == 'z' else (lambda a, h, b, k: g.set(x + b, y + h, z + a, k))
    for b in range(l):
        for a in range(-w, w + 1): h = w + 1 - abs(a); put(a, h, b, m); abs(a) == w and put(a, 0, b, m)
    put(0, w, l // 2, LAMP)


def pennants(g, p, q, sag=1.5):
    n = int(max(abs(a - b) for a, b in zip(p, q))); at = lambda t: (p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t - sag * 4 * t * (1 - t), p[2] + (q[2] - p[2]) * t); old = None
    for i in range(n + 1):   # no gaps: every step touches the one before
        x, y, z = (int(round(v)) for v in at(i / n))
        if old: [g.soft(a, b, c, 'spruce_fence') for a, b, c in ((x, old[1], old[2]), (x, y, old[2]))]
        g.soft(x, y, z, WOOL[i // 2 % 5] if i % 2 == 0 else 'spruce_fence'); old = (x, y, z)


@room('rope_fort', 'foot', kind='entrance')
def rope_foot(g):
    """A hollow behind the last trench. Everybody who came this far left a mark on the post."""
    crag(g); pole(g, 2, 3, 4); pole(g, 12, 11, 4); g.box(2, 1, 11, 3, 1, 12, 'sandbags'); g.set(2, 2, 12, 'sandbags'); g.set(12, 1, 3, 'barrel[facing=up]'); g.set(12, 1, 2, 'hay_block'); foes(g, ('soldier_6', 4, 6), ('soldier_6', 11, 8))


@room('rope_fort', 'tent_row', cells=(2, 1))
def tent_row(g):
    """Orange tents in a row, all tied to one rope."""
    crag(g); tent(g, 4, 2, 2, 3); tent(g, 12, 2, 2, 3, 'white_wool'); tent(g, 18, 2, 2, 3); tent(g, 25, 10, 2, 3, 'white_wool'); tent(g, 4, 10, 2, 3); pennants(g, (1, 6, 8), (28, 6, 8), 1); g.set(15, 1, 10, 'campfire[lit=true]'); [g.set(x, 1, 10, 'stripped_spruce_log[axis=z]') for x in (13, 17)]; foes(g, ('soldier_6', 8, 8), ('soldier_6', 15, 7), ('soldier_6', 22, 8), ('linewalker', 25, 7))


@room('rope_fort', 'four_needles', cells=(2, 2), tall=True, always=True)
def four_needles(g):
    """Four needles of rock with rope bridges from one to the next. The stairs go round the first."""
    crag(g, high=8); Y = 7; T = {}
    for k, (x, z) in enumerate(((8, 8), (21, 8), (21, 21), (8, 21))):
        for h in range(1, Y): g.cyl(x, h, z, 3.4 - .8 * abs(h - 3) / 3, 1, ROCK)
        g.cyl(x, Y, z, 3, 1, 'spruce_planks'); g.ring(x, Y, z, 3, POST); T[k] = (x, z)
    for a, b in ((0, 1), (1, 2), (2, 3)): (x0, z0), (x1, z1) = T[a], T[b]; dx, dz = np.sign(x1 - x0), np.sign(z1 - z0); g.bridge((x0 + 3 * dx, Y, z0 + 3 * dz), (x1 - 3 * dx, Y, z1 - 3 * dz), 'spruce_planks', 3, 'spruce_fence')
    x, z = T[0]; steps = [(4, 12), (4, 11), (4, 10), (4, 9), (4, 8), (4, 7), (4, 6), (4, 5), (4, 4), (5, 4), (6, 4), (7, 4), (8, 4)]
    for i, (a, b) in enumerate(steps):
        h = 1 + i / 2; t = int(h); g.box(a, 1, b, a, t - 1, b, ROCK) if t > 1 else None; g.set(a, t, b, f"spruce_slab[type={'top' if h % 1 else 'bottom'}]"); g.box(a, t + 1, b, a, t + 3, b, 'air')
        if a == 4 and b > 4: g.box(3, 1, b, 3, t - 1, b, ROCK) if t > 1 else None; g.set(3, t, b, f"spruce_slab[type={'top' if h % 1 else 'bottom'}]"); g.box(3, t + 1, b, 3, t + 3, b, 'air')
    g.box(8, 1, 4, 8, 6, 4, ROCK); g.set(8, 7, 4, 'spruce_planks'); g.set(8, 7, 5, 'spruce_planks'); [g.box(q, Y + 1, w, q, Y + 1, w, 'spruce_fence') for q, w in ((21 + 3, 8), (21 + 3, 9), (21, 24), (22, 24), (5, 21), (5, 22), (8, 24))]
    pole(g, 13, 14, 5); pole(g, 16, 15, 5); [g.set(a, 3, b, LAMP) for a, b in ((12, 8), (17, 8), (21, 12), (21, 17), (12, 21))]; chest(g, 7, 21, 'east', Y + 1); foes(g, ('soldier_6', 21, 7, Y + 1), ('soldier_6', 21, 22, Y + 1), ('linewalker', 14, 18), ('soldier_6', 14, 6), ('soldier_6', 15, 24))


@room('rope_fort', 'lantern_rock', kind='treasure')
def lantern_rock(g):
    """One rock, and on it a lantern as big as a hut, so that nobody misses the way home."""
    crag(g); g.cone(7, 1, 7, 2, 2, ROCK, r2=2); g.sphere(7, 5, 7, 2.4, lambda x, y, z: 'orange_canvas' if (x + z) % 3 == 0 else 'orange_stained_glass'); g.set(7, 5, 7, 'shroomlight'); chest(g, 2, 2, 'south'); chest(g, 12, 12, 'north'); foes(g, ('soldier_6', 4, 10), ('soldier_6', 10, 4), ('linewalker', 11, 10))


@room('rope_fort', 'archers_post')
def archers_post(g):
    """Stakes, sandbags and a lot of arrows, stuck in everything."""
    crag(g); [(g.box(x, 1, z, x + 1, 1, z, 'sandbags')) for x, z in ((3, 4), (10, 4), (3, 10), (10, 10))]; [(g.set(x, 1, z, 'spruce_fence'), g.set(x, 2, z, 'target')) for x, z in ((2, 7), (12, 7))] if False else None; g.box(2, 1, 2, 2, 2, 2, 'hay_block'); g.set(12, 1, 12, 'target'); g.set(12, 2, 12, 'target'); g.set(2, 1, 12, 'fletching_table'); pole(g, 12, 2, 4); foes(g, ('soldier_6', 5, 5), ('soldier_6', 9, 5), ('soldier_6', 5, 9), ('soldier_6', 9, 9))


@room('rope_fort', 'home_fire', kind='rest')
def home_fire(g):
    """A fire, four logs, tea. Nobody shoots in here."""
    crag(g); g.cyl(7, 0, 7, 3, 1, 'stone_bricks'); g.set(7, 1, 7, 'campfire[lit=true]'); g.box(4, 1, 6, 4, 1, 8, 'stripped_spruce_log[axis=z]'); g.box(10, 1, 6, 10, 1, 8, 'stripped_spruce_log[axis=z]'); tent(g, 3, 10, 1, 3); tent(g, 11, 2, 1, 3, 'white_wool'); g.set(11, 1, 11, 'water_cauldron[level=3]'); g.set(12, 1, 11, 'barrel[facing=up]'); pennants(g, (1, 6, 8), (13, 6, 8), 1); chest(g, 2, 2, 'south')


@room('rope_fort', 'flare_store', kind='treasure', doors='ESW')
def flare_store(g):
    """A big tent full of flares. Please do not make a fire in here."""
    crag(g, 'ESW', ground=mix(('spruce_planks', 3), ('coarse_dirt', 1))); g.gable(1, 5, 1, 13, 13, 'orange_canvas', 'x', .34, 0); [g.box(x, 1, z, x, 5, z, POST) for x in (3, 11) for z in (3, 11)]; [g.set(x, 5, 7, LAMP) for x in (4, 10)]
    for x, z in ((2, 2), (3, 2), (2, 3), (12, 2), (12, 3), (11, 2)): g.set(x, 1, z, 'red_concrete'); g.set(x, 2, z, 'candle[candles=1]')
    chest(g, 12, 12, 'west'); chest(g, 7, 2, 'south'); chest(g, 2, 12, 'east'); foes(g, ('soldier_6', 6, 6), ('soldier_6', 9, 9))


@room('rope_fort', 'net_pit', kind='trap')
def net_pit(g):
    """Nets on the ground. Whoever hurries gets stuck, and something with long arms is waiting for that."""
    crag(g); net = [(x, z) for x in range(2, 13) for z in range(2, 13) if (x * 2 + z * 3) % 7 < 2 and abs(x - 7) > 1 and abs(z - 7) > 1]; [g.set(x, 1, z, 'cobweb') for x, z in net]; [g.set(x, 1, z, 'cobweb') for x, z in ((6, 5), (8, 9), (5, 8), (9, 6))]
    for x, z in ((4, 4), (10, 4), (4, 10), (10, 10)): g.box(x, 1, z, x, 5, z, POST); g.set(x, 6, z, LAMP)
    g.box(4, 5, 5, 4, 5, 9, 'spruce_fence'); g.box(10, 5, 5, 10, 5, 9, 'spruce_fence'); chest(g, 12, 2, 'west'); foes(g, ('linewalker', 7, 10), ('soldier_6', 10, 7))


@room('rope_fort', 'swaying_bridge', cells=(1, 2), tall=True)
def swaying_bridge(g):
    """A crack in the rock and a bridge over it. Down there it is only wet, and there is a way out."""
    crag(g, high=7, ground=ROCK); g.box(1, 1, 1, 13, 3, 28, ROCK); g.box(1, 4, 1, 13, 4, 28, TOP); n = 0
    for z0, s in ((1, 1), (28, -1)): [g.box(5, k, z0 + s * (k * 1 + 1), 9, 4, z0 + s * (k + 1), 'air') for k in range(1, 5)]; g.box(5, 1, min(z0, z0 + s), 9, 4, max(z0, z0 + s), 'air'); [g.box(5, k, z0 + s * (k + 1), 9, k, z0 + s * (k + 1), f"stone_stairs[facing={'south' if s > 0 else 'north'}]") for k in range(1, 5)]
    for x0, x1, s in ((1, 1, 1), (13, 13, -1)):
        for b in (0, 15): [g.box(x0 + s * (k + 0), k + (0 if k else 1), b + 5, x0 + s * k, 4, b + 9, 'air') for k in range(0, 5)]; [g.box(x0 + s * k, k, b + 5, x0 + s * k, k, b + 9, f"stone_stairs[facing={'east' if s > 0 else 'west'}]") for k in range(1, 5)]
    pennants(g, (1, 9, 3), (13, 9, 28), 1); pole2 = lambda x, z: (g.box(x, 5, z, x, 8, z, POST), g.set(x, 9, z, LAMP)); pole2(2, 14); pole2(12, 15); g.box(2, 5, 12, 2, 5, 13, 'sandbags'); g.box(11, 5, 13, 12, 5, 13, 'sandbags')
    foes(g, ('soldier_6', 7, 12, 5), ('soldier_6', 8, 17, 5), ('linewalker', 9, 14, 5)); chest(g, 2, 27, 'north', 5) if False else None


@room('rope_fort', 'sail_loft', kind='treasure', doors='NW')
def sail_loft(g):
    """Here they sew the tents. A whole wall is orange cloth."""
    crag(g, 'NW', ground='spruce_planks'); g.gable(1, 5, 1, 13, 13, 'white_wool', 'z', .34, 0); g.box(13, 1, 4, 13, 4, 11, 'orange_canvas'); g.box(5, 1, 11, 9, 1, 12, 'orange_canvas'); g.set(3, 1, 12, 'loom'); g.set(12, 1, 2, 'loom'); [g.box(x, 1, z, x, 5, z, POST) for x, z in ((4, 4), (10, 4), (10, 9))]; [g.set(7, 5, z, LAMP) for z in (4, 10)]; chest(g, 11, 12, 'north'); chest(g, 12, 3, 'west'); foes(g, ('soldier_6', 6, 8), ('linewalker', 8, 5))


@room('rope_fort', 'winch_yard')
def winch_yard(g):
    """A winch with a crank for four. It pulls everything up that they need."""
    crag(g); g.cyl(7, 1, 7, 1, 1, 'stone_bricks'); g.box(7, 2, 7, 7, 4, 7, POST); g.ring(7, 3, 7, 2, 'spruce_fence'); [g.box(x, 1, z, x, 5, z, POST) for x, z in ((3, 3), (3, 11))]; g.box(3, 6, 3, 3, 6, 11, 'stripped_spruce_log[axis=z]'); g.box(3, 2, 7, 3, 5, 7, 'chain'); g.set(3, 1, 7, 'barrel[facing=up]') if False else None; g.set(12, 1, 3, 'barrel[facing=up]'); g.set(12, 1, 2, 'barrel[facing=up]'); pole(g, 12, 12, 4); foes(g, ('soldier_6', 10, 5), ('soldier_6', 10, 10), ('soldier_6', 5, 9))


@room('rope_fort', 'gun_ledge')
def gun_ledge(g):
    """One of the cannons that fire at the path. It is still hot."""
    crag(g); gun(g, 11, 4, 'north'); g.box(9, 1, 11, 12, 1, 12, 'sandbags'); g.box(10, 2, 12, 12, 2, 12, 'sandbags')
    for x, y, z in ((2, 1, 2), (3, 1, 2), (2, 1, 3), (3, 1, 3), (2, 2, 2)): g.set(x, y, z, 'black_plate')
    pole(g, 2, 12, 4); g.set(4, 1, 12, 'campfire[lit=true]'); foes(g, ('soldier_6', 7, 4), ('soldier_6', 5, 9), ('soldier_6', 10, 9))


@room('rope_fort', 'hask_deck', cells=(3, 3), kind='miniboss', tall=True)
def hask_deck(g):
    """A round deck of planks under a flag. Her archers stand on the rocks all around."""
    crag(g, high=10); c = 22; g.cyl(c, 0, c, 18, 1, 'spruce_planks'); [g.ring(c, 0, c, r, 'stripped_spruce_wood') for r in (6, 12)]; g.ring(c, 0, c, 18, POST, t=1)
    for x, z in ((5, 5), (39, 5), (5, 39), (39, 39)):
        for h in range(1, 9): g.cyl(x, h, z, 3.4 - h * .16, 1, ROCK)
        g.cyl(x, 9, z, 3, 1, 'spruce_planks'); g.ring(x, 10, z, 3, 'spruce_fence'); g.box(x, 10, z, x, 14, z, POST); g.set(x, 15, z, LAMP); g.set(x + (3 if x < c else -3), 5, z, LAMP); g.box(x + 1, 13, z, x + 4 if x < 40 else 43, 14, z, 'orange_wool')
    for a in range(0, 360, 45): x, z = c + 16.5 * math.cos(math.radians(a + 22)), c + 16.5 * math.sin(math.radians(a + 22)); g.box(x, 1, z, x, 2, z, POST); g.set(x, 3, z, LAMP)
    for p, q in (((5, 12, 5), (39, 12, 5)), ((5, 12, 39), (39, 12, 39)), ((5, 12, 5), (5, 12, 39)), ((39, 12, 5), (39, 12, 39))): pennants(g, p, q, 2)
    tent(g, 13, 2, 2, 3); tent(g, 29, 40, 2, 3); tent(g, 2, 13, 2, 3, 'white_wool', 'x'); g.box(40, 1, 28, 41, 1, 30, 'sandbags'); g.mark(c, 1, c, 'miniboss')


@build('rope_fort_path', size=(61, 64, 86), base=(30, 8, 0))
def rope_fort_path(g):
    """High rocks with tents and bridges, four cannons, and in front of them the only path: open ground, a trench, open ground, a trench."""
    c, y = 30, 8; X, Z = np.meshgrid(np.arange(61), np.arange(86), indexing='ij'); n = g.noise(X * 1., Z * 1., 8, 3); wide = np.where(Z < 16, 29, 13 + 9 * np.exp(-((Z - 73) / 9.) ** 2)); land = np.abs(X - c) < wide + 2 * n; MUD = mix(('coarse_dirt', 4), ('mud', 2), ('grass_block', 2), ('gravel', 1))
    g.where(0, y - 4, 0, 60, y, 85, lambda *_: land[:, None, :], MUD); g.where(0, y + 1, 0, 60, y + 14, 85, lambda *_: land[:, None, :], 'air')
    rocks = [(c - 12, 5, 9, 30), (c + 12, 5, 9, 34), (c - 23, 7, 6.5, 22), (c + 24, 8, 6, 25)]; tops = []
    for k, (x, z, r, h) in enumerate(rocks):
        for j in range(-3, h): g.where(x - 14, y + j, 0, x + 14, y + j, 24, lambda A, B, D: np.hypot(A - x, D - z) < r * (1.15 - .5 * max(j, 0) / h) + 1.1 * math.sin(j * .7 + k), ROCK)
        t = y + h; q = r * .62; g.cyl(x, t, z, q + 2, 1, 'spruce_planks'); g.ring(x, t, z, q + 2, POST); g.ring(x, t + 1, z, q + 2, 'spruce_fence'); g.dome(x, t + 1, z, max(3, int(q)), 'orange_canvas' if k % 2 == 0 else 'white_wool', h=max(3, int(q)), inside=None); g.box(x, t + 1, z, x, t + 10, z, POST); g.set(x, t + 11, z, LAMP); g.box(x + 1, t + 7, z, x + 6 if x < 50 else 60, t + 9, z, 'orange_wool'); tops.append((x, t, z, q + 2))
    for a, b in ((0, 1), (0, 2), (1, 3)):
        p, q = tops[a], tops[b]; s = 1 if q[0] > p[0] else -1; g.bridge((p[0] + s * int(p[3]), p[1], p[2]), (q[0] - s * int(q[3]), q[1], q[2]), 'spruce_planks', 3, 'spruce_fence', 2); pennants(g, (p[0], p[1] + 8, p[2]), (q[0], q[1] + 8, q[2]), 3)
    g.box(c - 4, y + 1, 0, c + 4, y + 7, 14, 'air'); g.box(c - 3, y, 0, c + 3, y, 14, mix(('coarse_dirt', 3), ('gravel', 2))); [g.box(c + s * 4, y + 1, 12, c + s * 4, y + 7, 12, POST) for s in (-1, 1)]; g.box(c - 4, y + 8, 12, c + 4, y + 8, 12, 'stripped_spruce_log[axis=x]'); g.box(c - 2, y + 9, 12, c + 2, y + 11, 12, 'orange_canvas'); g.set(c - 4, y + 5, 13, LAMP); g.set(c + 4, y + 5, 13, LAMP)
    for k, (x, z, h) in enumerate(((c - 11, 14, 12), (c + 11, 14, 12), (c - 20, 15, 6), (c + 20, 15, 6))):   # the guns that fire at the path
        g.box(x - 2, y + h, z - 5, x + 2, y + h, z, 'spruce_planks'); g.line((x, y + h - 5, z - 4), (x, y + h - 1, z - 1), POST); g.box(x - 2, y + h + 1, z - 5, x + 2, y + h + 4, z, 'air'); g.box(x - 2, y + h + 1, z, x - 1, y + h + 1, z, 'sandbags'); g.box(x + 1, y + h + 1, z, x + 2, y + h + 1, z, 'sandbags'); g.box(x, y + h + 1, z - 3, x, y + h + 1, z - 1, 'dark_oak_planks'); g.box(x, y + h + 2, z - 3, x, y + h + 2, z + 1, 'black_plate'); g.set(x + 2, y + h + 1, z - 4, LAMP); g.mark(f'own:gun_{k}', x, y + h + 2, z + 2)
    for t, z0 in enumerate((28, 42, 56)):   # the trenches one rests in: two deep, boarded, steps on both sides
        g.box(c - 12, y - 2, z0 - 1, c + 12, y, z0 + 1, 'spruce_planks'); g.box(c - 11, y - 1, z0, c + 11, y, z0, 'air'); g.box(c - 11, y - 1, z0 - 1, c + 11, y, z0 + 1, 'spruce_planks'); g.box(c - 11, y - 1, z0, c + 11, y + 1, z0, 'air')
        for x in range(c - 11, c + 12):
            if abs(x - c) > 2: g.set(x, y + 1, z0 - 1, 'sandbags')
        for x in (c - 1, c, c + 1): g.set(x, y, z0 - 1, 'spruce_stairs[facing=north]'); g.set(x, y, z0 + 1, 'spruce_stairs[facing=south]'); g.set(x, y + 1, z0 - 1, 'air')
        [g.set(c + d, y - 2, z0, LAMP) for d in (-10, -5, 5, 10)]; g.mark(f'own:trench_{t}', c - 6, y - 1, z0)
    rng = np.random.default_rng(3)
    for i in range(26):   # what the cannonballs left
        x, z, r = int(c - 9 + rng.random() * 18), int(18 + rng.random() * 46), 1.4 + rng.random() * 1.3
        if min(abs(z - q) for q in (28, 42, 56)) > 4: g.sphere(x, y + 1, z, r, 'air', squash=.7); g.set(x, y - 1, z, 'coal_block' if i % 3 else 'magma_block') if i % 2 else None
    for x, z in ((c - 9, 21), (c + 9, 35), (c - 9, 49), (c + 8, 63), (c + 9, 21), (c - 8, 63)): g.line((x, y + 1, z), (x + 1, y + 3, z), 'dark_oak_log'); g.set(x, y + 1, z + 1, 'campfire[lit=true,signal_fire=true]')
    g.mark('own:path_from', c, y + 1, 64); g.mark('own:path_to', c, y + 1, 17); [g.lamp_post(c + s * 4, y + 1, 66, 4, 'spruce_fence', LAMP, None, 'cobblestone') for s in (-1, 1)]; g.box(c - 9, y + 1, 65, c - 5, y + 1, 65, 'sandbags'); g.box(c + 5, y + 1, 65, c + 9, y + 1, 65, 'sandbags')
    g.box(c + 8, y - 1, 69, c + 16, y, 77, MUD); g.box(c + 8, y + 1, 69, c + 16, y + 14, 77, 'air'); g.mark('waystation:rope_fort', c + 12, y + 1, 73); g.mark('door', c, y + 1, 0)


dungeon('rope_fort', rooms=(9, 12), floors=(1, 1), depth=0, outside='rope_fort_path', wall='stone', stairs='stone_bricks', zones=['rope_hills'], boss='ilse')

# What the plan only says in words: a chest of War Steel in every camp, wheat at the farm.
goods('army_camps', chests={'proofsteel': 12, 'slate_ear': 6, 'fort_biscuit': 6}, heaps={'dented_armor': 12})
goods('army_farm', chests={'minecraft:honey_bottle': 8})
goods('no_mans_land', chests={'battle_sulfur': 6}, heaps={'broken_weapon': 16})
