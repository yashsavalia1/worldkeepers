"""The Weaving Mill, the Clock Tower and the Haunted Gatehouse room by room, each room drawn awake and in the dream."""
from math import atan2, cos, pi, sin
import numpy as np
from wk import *
from rooms import *
from sleeping_kingdom_builds import AWAKE, DREAM, sleeper, tea, value_noise

CELLS = lambda g: [(x, z) for x in range(0, g.size[0], 15) for z in range(0, g.size[2], 15)]
CORNERS = ((2, 2), (12, 2), (2, 12), (12, 12))
FACE = {'N': 'south', 'S': 'north', 'W': 'east', 'E': 'west'}


def both(dungeon, name, kind='fight', **k):
    """One drawing f(g, p), two rooms. p.dream tells them apart. Chests, heaps and the miniboss are marked on one side only."""
    up = k.get('up') or ('NESW' if kind == 'stair' else ''); tall = kind == 'stair' or k.get('tall', False); k = {a: b for a, b in k.items() if a not in ('up', 'tall')}
    def deco(f):
        room(dungeon, name, kind=kind, tall=tall, up=up, **k)(lambda g: f(g, AWAKE)); room(dungeon, name, kind='rest', half='dream', tall=tall, up=up, **{a: b for a, b in k.items() if a not in ('always', 'floor')})(lambda g: f(g, DREAM)); return f
    return deco


def foes(g, p, awake='', dream=''):
    """'crumb 7 1 4, dust_bunny 7 1 10' for each side."""
    for q in (dream if p.dream else awake).split(','):
        if q.strip(): id, *at = q.split(); g.mark(f'foe:{id}', *map(int, at))


def chests(g, p, *at, dream=False):
    """In a room on one side only, as a box on the other."""
    for x, y, z in at: g.mark(x, y, z, 'chest') if p.dream == dream else g.set(x, y, z, 'barrel[facing=up]')


def panes(g, m, ys, at=(2, 12)):
    """Lit windows left and right of every door place."""
    X, _, Z = g.size
    for a in at:
        for y in ys:
            for x in range(0, X, 15): [g.set(x + a, y, q, m) for q in (0, Z - 1)]
            for z in range(0, Z, 15): [g.set(q, y, z + a, m) for q in (0, X - 1)]


def frames(g, post, high=(0,)):
    """Posts and a beam around every place where a door may come."""
    X, _, Z = g.size
    for i, (L, W) in enumerate(((X, Z), (Z, X))):
        for c in range(0, L, 15):
            for q in (0, W - 1):
                for h in high:
                    put = (lambda u, y: (c + u, h + y, q)) if i == 0 else (lambda u, y: (q, h + y, c + u))
                    for y in (1, 2, 3, 4): g.set(*put(5, y), post + '[axis=y]'); g.set(*put(9, y), post + '[axis=y]')
                    for u in (6, 7, 8): g.set(*put(u, 4), post + f'[axis={"x" if i == 0 else "z"}]')


def lamps(g, top, every=CORNERS, lamp='lantern[hanging=true]'):
    for x, z in CELLS(g): [g.free(x + a, top - 1, z + b) and g.set(x + a, top - 1, z + b, lamp) for a, b in every]


def gear(g, x, y, z, r, m, hub, axis='z'):
    """A cogwheel that stands upright."""
    g.ring(x, y, z, r, m, 1, axis); g.ring(x, y, z, 1, hub, 1, axis); put = (lambda a, b: (x + a, y + b, z)) if axis == 'z' else (lambda a, b: (x, y + b, z + a))
    for k in range(4): a = k * pi / 4; g.line(put(-r * cos(a), -r * sin(a)), put(r * cos(a), r * sin(a)), m)
    for k in range(12): a = k * pi / 6; g.set(*put(round((r + 1) * cos(a)), round((r + 1) * sin(a))), hub)


# === The Weaving Mill: wood, white cloth, wool and old machines =======================================================
def mill(g, p, top=7, floor=None, light=True):
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, p.wall, floor=floor or p.floor, roof=f'{p.wood}_planks'); g.walls(0, 1, 0, X - 1, 1, Z - 1, p.stone); post = p.frame + '[axis=y]'
    for x, z in CELLS(g):
        for a, b in ((0, 0), (14, 0), (0, 14), (14, 14)): x + a in (0, X - 1) and z + b in (0, Z - 1) and g.box(x + a, 1, z + b, x + a, top - 1, z + b, post)
        for b in (3, 11): g.box(x or 1, top - 1, z + b, min(x + 14, X - 2), top - 1, z + b, p.frame + '[axis=x]')
        if light: [g.set(x + a, top - 2, z + b, 'lantern[hanging=true]') for a in (3, 11) for b in (3, 11)]
    frames(g, p.frame, (0, 8) if top > 8 else (0,)); panes(g, 'nightlight', (3, 4, *((11, 12) if top > 8 else ())))


def roll(g, x, y, z, L, m, axis='x', r=1):
    """A bale of cloth lying down."""
    for a in range(L): g.sphere(*((x + a, y + r, z) if axis == 'x' else (x, y + r, z + a)), r, m) if r > 1 else [g.set(*((x + a, y + i, z + j) if axis == 'x' else (x + j, y + i, z + a)), m) for i in (0, 1) for j in (0, 1)]


def colors(p): return ('rose_quilt', 'sky_quilt', 'mint_quilt', 'plum_quilt') if p.dream else ('dusty_rose_quilt', 'dusty_blue_quilt', 'dusty_grey_quilt', 'night_quilt')
def lever(g, x, y, z, f): g.set(x, y, z, f'mill_lever[facing={f}]'); g.mark(x, y, z, 'own:lever')


@both('mill', 'cloth_door', kind='entrance')
def cloth_door(g, p):
    mill(g, p); q = colors(p)
    for i, (x, z) in enumerate(((2, 2), (12, 2), (2, 12), (12, 12))): g.box(x, 1, z, x, 5, z, q[i]); g.box(x + (1 if x < 7 else -1), 1, z, x + (1 if x < 7 else -1), 2, z, 'white_wool' if p.dream else 'sheet')
    g.rug(6, 1, 1, 8, 13, 'light_blue', 'white'); g.set(1, 1, 5, 'loom[facing=east]'); g.set(1, 1, 9, 'loom[facing=east]'); g.table(12, 1, 5, 1, 1, p.wood, chairs=False); foes(g, p, 'crumb 4 1 10, crumb 10 1 4')


LOOMS = ((4, 7), (8, 3), (12, 7), (8, 11), (18, 8), (22, 4), (26, 8), (22, 12))


@both('mill', 'loom_hall', cells=(2, 1), kind='search', always=True, floor=0)
def loom_hall(g, p):
    """The ground floor: two heaps of old looms to climb over. A knife glints in every loom. In the dream they are new."""
    mill(g, p, light=False); junk = mix((p.frame + '[axis=x]', 3), (p.frame + '[axis=y]', 2), (f'{p.wood}_planks', 4), ('white_wool' if p.dream else 'sheet', 2)); tall = {}
    for cx, cz in ((8, 7), (22, 8)):
        for x in range(cx - 5, cx + 6):
            for z in range(3, 12):
                h = int(min(3, max(0, 4.4 - np.hypot(x - cx, (z - cz) * 1.15) * .85))); tall[x, z] = max(h, tall.get((x, z), 0)); h and g.box(x, 1, z, x, h, z, junk)
    for i, (x, z) in enumerate(LOOMS):
        y = tall.get((x, z), 0) + 1; g.box(x, y, z, x, 5, z, 'air'); g.set(x, y, z, f'old_loom[facing={"north" if i % 2 else "south"}]' if not p.dream else f'loom[facing={"north" if i % 2 else "south"}]')
        for s in (-1, 1): g.free(x + s, y, z) and g.box(x + s, y, z, x + s, min(y + 1, 5), z, f'{p.wood}_fence')
        p.dream or g.mark(x, y, z, 'search')
    for x in (2, 14, 15, 27): g.set(x, 5, 2, 'lantern[hanging=true]'); g.set(x, 5, 12, 'lantern[hanging=true]'); g.set(x, 6, 2, 'chain'); g.set(x, 6, 12, 'chain')
    [g.set(x, 5, 7, 'lantern[hanging=true]') or g.set(x, 6, 7, 'chain') for x in (2, 15, 27)]; lever(g, 15, 1, 2, 'south'); foes(g, p, 'dust_bunny 15 1 6, crumb 3 1 12, crumb 26 1 2, crumb 15 1 11', 'dust_bunny 15 1 10')


@both('mill', 'spinning_room', always=True, floor=1)
def spinning_room(g, p):
    """Four spinning wheels as tall as a door."""
    mill(g, p)
    for x, z in ((3, 3), (11, 3), (3, 10), (11, 10)): g.ring(x, 3, z, 2, p.frame + '[axis=x]', 1, 'x'); g.set(x, 3, z, p.brick); g.box(x, 1, z, x, 1, z, f'{p.wood}_planks'); g.box(x + (1 if x < 7 else -1), 1, z, x + (1 if x < 7 else -1), 1, z + 1, 'white_wool')
    lever(g, 13, 1, 7 - 2, 'west'); g.set(1, 1, 5, 'thread_peg'); g.set(1, 1, 9, 'thread_peg'); foes(g, p, 'crumb 7 1 4, crumb 7 1 10, dust_bunny 9 1 7', 'dust_bunny 5 1 7')


@both('mill', 'dye_works', always=True, floor=2)
def dye_works(g, p):
    """Vats full of colour, and what was dyed hangs over them."""
    mill(g, p, floor=mix((p.floor, 5), ('light_blue_terracotta', 1), ('purple_terracotta', 1)))
    for i, (x, z) in enumerate(((3, 3), (11, 3), (3, 11), (11, 11))): c = ('magenta', 'light_blue', 'yellow', 'purple')[i]; g.cyl(x, 1, z, 2, 2, f'{p.wood}_planks', t=1); g.cyl(x, 1, z, 1, 1, f'{c}_concrete_powder'); g.cyl(x, 2, z, 1, 1, f'{c}_stained_glass'); g.box(x - 1, 4, z, x + 1, 5, z, f'{c}_wool')
    lever(g, 13, 1, 9, 'west'); foes(g, p, 'dust_bunny 7 1 4, dust_bunny 7 1 10, crumb 10 1 7', 'crumb 4 1 7, crumb 7 1 7')


@both('mill', 'cloth_lanes', cells=(1, 2), doors='N0 S0 E0 W1')
def cloth_lanes(g, p):
    """Bed sheets on lines, and somebody behind each."""
    mill(g, p); q = colors(p)
    for i, z in enumerate((4, 9, 14, 19, 24)):
        a = 1 if i % 2 else 5; g.box(1, 5, z, 13, 5, z, 'chain[axis=x]')
        for x in range(a, a + 9): x % 4 == 3 or g.box(x, 2 if x % 2 else 1, z, x, 4, z, ('white_wool', q[i % 4])[x // 4 % 2] if p.dream else 'sheet')
    foes(g, p, 'dust_bunny 7 1 6, dust_bunny 5 1 16, crumb 9 1 11, crumb 7 1 21, crumb 4 1 27', 'dust_bunny 7 1 11, crumb 9 1 21')


@both('mill', 'wool_store', kind='treasure', doors='NES')
def wool_store(g, p):
    """Wool up to the ceiling."""
    mill(g, p); wool = mix(('white_wool', 4), ('light_gray_wool' if not p.dream else 'pink_wool', 2), ('light_blue_wool', 1), ('yellow_wool', 1))
    g.box(1, 1, 1, 2, 5, 13, wool); g.box(3, 1, 1, 3, 3, 4, wool); g.box(3, 1, 10, 3, 3, 13, wool); g.box(4, 1, 12, 4, 2, 13, wool); g.box(11, 1, 11, 13, 2, 13, wool); g.box(12, 3, 12, 13, 3, 13, wool)
    chests(g, p, (3, 1, 7), (4, 1, 2)); foes(g, p, 'dust_bunny 8 1 7, crumb 10 1 4', 'crumb 7 1 6')


@both('mill', 'needle_shop', kind='treasure', doors='NSW')
def needle_shop(g, p):
    """Work benches under a rack of needles as long as an arm."""
    mill(g, p)
    for z in (3, 7, 11): g.table(10, 1, z, 3, 1, p.wood, chairs=False, set_=False); g.set(9, 1, z, f'{p.wood}_stairs[facing=west]'); g.set(10, 2, z, 'candle[candles=2,lit=true]')
    for z in range(2, 13, 2): g.box(13, 3, z, 13, 4 + z // 2 % 2, z, 'end_rod[facing=up]')
    g.set(11, 2, 3, 'thread_peg'); g.set(12, 2, 11, 'thread_peg'); chests(g, p, (12, 2, 7), (2, 1, 2)); foes(g, p, 'crumb 5 1 4, crumb 5 1 10, crumb 4 1 7', 'dust_bunny 5 1 7')


@both('mill', 'fluff_room', kind='trap')
def fluff_room(g, p):
    """Lint lies knee-deep and holds on to one's feet. The boards in the middle are clean."""
    mill(g, p, floor=mix((p.floor, 3), ('feather_fill' if not p.dream else 'cloudstuff', 1)))
    for x in range(1, 14):
        for z in range(1, 14): x not in (6, 7, 8) and z not in (6, 7, 8) and value_noise(x, z, 3, 4) > -.35 and g.set(x, 1, z, 'cobweb')
    for x, z in CORNERS: g.sphere(x, 1, z, 1.4, 'feather_fill' if not p.dream else 'cloudstuff')
    chests(g, p, (12, 1, 10)); foes(g, p, 'dust_bunny 4 1 4, dust_bunny 10 1 10, dust_bunny 10 1 4', 'crumb 7 1 7')


@both('mill', 'millers_bed', kind='rest', doors='NEW')
def millers_bed(g, p):
    """Two beds, a stove and breakfast."""
    mill(g, p); g.stove(3, 1, 13, 'north', 'bricks', 6); g.bed(12, 1, 13, 'north', 'light_blue', p.wood, side=False); g.bed(10, 1, 13, 'north', 'yellow' if p.dream else 'light_gray', p.wood, side=False); g.set(11, 1, 13, 'bedside_table[facing=north]')
    g.rug(5, 1, 5, 9, 9, 'yellow' if p.dream else 'gray', 'white'); g.table(6, 1, 7, 3, 1, p.wood); g.set(13, 1, 3, 'mantel_clock[facing=west]'); g.shelf(1, 1, 11, 2, 2, 'east'); chests(g, p, (13, 1, 11))


@both('mill', 'cog_room')
def cog_room(g, p):
    """The wheel outside turns these. They stand still, and one walks through between them."""
    mill(g, p); m, hub = (f'{p.wood}_planks', 'gold_block' if p.dream else 'weathered_copper')
    gear(g, 3, 3, 4, 2, m, hub); gear(g, 11, 3, 4, 2, m, hub); gear(g, 3, 3, 10, 2, m, hub); gear(g, 11, 3, 10, 2, m, hub)
    for x in (3, 11): g.line((x, 3, 5), (x, 3, 9), p.frame + '[axis=z]')
    foes(g, p, 'dust_bunny 7 1 7, crumb 7 1 3, crumb 7 1 11', 'crumb 7 1 5, crumb 7 1 9')


@both('mill', 'bale_run', cells=(2, 1), doors='N1 S0 E0 W0')
def bale_run(g, p):
    """Bales of cloth lie across. One climbs over or goes around."""
    mill(g, p); q = colors(p)
    for i, x in enumerate((4, 10, 17, 23)): z0 = 1 if i in (1, 2) else 5; roll(g, x, 1, z0, 9, q[i], 'z'); g.box(x - 1, 1, z0 + 2, x - 1, 1, z0 + 4, 'white_wool' if p.dream else 'sheet'); g.set(x, 3, z0 + 6, 'candle[candles=3,lit=true]')
    foes(g, p, 'dust_bunny 7 1 7, dust_bunny 20 1 7, crumb 14 1 4, crumb 14 1 10, crumb 26 1 11', 'dust_bunny 14 1 7, crumb 20 1 4')


@both('mill', 'grind_stones')
def grind_stones(g, p):
    """Before cloth it was flour: two round stones and sacks."""
    mill(g, p, floor=mix((p.floor, 4), ('white_concrete_powder', 1)))
    for x, z in ((4, 4), (10, 10)): g.cyl(x, 1, z, 2, 1, 'smooth_stone'); g.cyl(x, 2, z, 2, 1, 'polished_andesite' if not p.dream else 'candlewax_stone'); g.box(x, 3, z, x, 5, z, p.frame + '[axis=y]')
    for x, z, h in ((10, 3, 2), (11, 3, 1), (12, 4, 2), (3, 11, 2), (4, 12, 1), (2, 10, 1)): g.box(x, 1, z, x, h, z, 'white_terracotta' if not p.dream else 'butter_plaster')
    foes(g, p, 'crumb 7 1 4, crumb 7 1 10, crumb 5 1 8, crumb 10 1 6', 'dust_bunny 7 1 7')


@both('mill', 'crumb_kitchen')
def crumb_kitchen(g, p):
    """A bread as long as a cart lies on the table. That is where they come from."""
    mill(g, p, floor=mix((p.floor, 3), ('smooth_sandstone', 2)))
    for x, z in ((3, 5), (11, 5), (3, 9), (11, 9)): g.set(x, 1, z, f'{p.wood}_fence')
    g.box(3, 2, 5, 11, 2, 9, f'{p.wood}_slab[type=bottom]'); g.box(4, 3, 6, 10, 3, 8, 'smooth_sandstone' if p.dream else 'cut_sandstone'); g.box(4, 4, 7, 10, 4, 7, 'orange_terracotta'); g.box(12, 1, 12, 13, 1, 12, 'furnace[facing=north,lit=true]'); g.crates(2, 1, 12, 4)
    foes(g, p, 'crumb 2 1 3, crumb 12 1 3, crumb 7 1 11, crumb 12 1 10, crumb 2 1 10', 'dust_bunny 7 1 11')


@both('mill', 'bobbin_stairs', kind='stair', doors='NSE', up='NSE')
def bobbin_stairs(g, p):
    """Up around a bobbin as thick as a tower."""
    mill(g, p, 15); q = colors(p); g.box(1, 8, 1, 13, 8, 13, p.floor); g.box(1, 8, 3, 4, 8, 11, 'air'); g.stairs(3, 1, 11, 8, f'{p.wood}_planks', 'north', 2)
    g.cyl(9, 1, 4 + 1, 1, 5, q[0]); g.cyl(9, 6, 5, 2, 1, f'{p.wood}_planks'); g.cyl(9, 1, 5, 2, 1, f'{p.wood}_planks'); g.box(5, 9, 3, 5, 9, 11, f'{p.wood}_fence'); g.box(2, 9, 12, 4, 9, 12, f'{p.wood}_fence')
    [g.set(x, 7, z, 'lantern[hanging=true]') for x, z in ((8, 12), (12, 2), (6, 2))]; foes(g, p, 'crumb 7 1 11, crumb 8 9 7', 'dust_bunny 8 9 7')


@both('mill', 'sack_stairs', kind='stair', doors='SEW', up='SEW')
def sack_stairs(g, p):
    """A ramp of sacks with a rope hoist beside it."""
    mill(g, p, 15); sack = mix(('white_terracotta', 3), ('terracotta', 1), (f'{p.wood}_planks', 1)) if not p.dream else mix(('butter_plaster', 3), ('rose_quilt', 1), ('white_wool', 1)); g.box(1, 8, 1, 13, 8, 13, p.floor); g.box(3, 8, 1, 11, 8, 2, 'air')
    for k in range(8): g.box(10 - k, 1, 1, 10 - k, 1 + k, 2, sack); g.box(10 - k, 2 + k, 1, 10 - k, 5 + k, 2, 'air')
    g.box(1, 1, 1, 2, 8, 2, sack); g.box(3, 9, 3, 11, 9, 3, f'{p.wood}_fence'); g.set(12, 9, 2, f'{p.wood}_fence'); g.box(12, 9, 1, 12, 14, 1, 'chain'); foes(g, p, 'crumb 7 1 8, crumb 7 9 9', 'crumb 7 9 9')


@both('mill', 'wheel_pool', cells=(2, 2), kind='miniboss', tall=True, doors='S0', floor=0)
def wheel_pool(g, p):
    """A round pool one block deep under the great wheel, stones to stand on, a dry way around it."""
    mill(g, p, 15, floor=p.stone, light=False); c = 14.5; X = 29
    g.where(3, 1, 3, 26, 1, 26, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 11.6) & (np.hypot(X - c, Z - c) >= 10.4), p.base); g.cyl(c, 1, c, 10, 1, 'water')
    for k in range(8): a = k * pi / 4 + .2; g.cyl(round(c + cos(a) * 6.5), 1, round(c + sin(a) * 6.5), 1.4, 1, 'smooth_stone' if not p.dream else 'candlewax_stone')
    g.cyl(c, 1, c, 2, 1, p.brick)
    for a in range(4): x, z = round(c + cos(a * pi / 2) * 11), round(c + sin(a * pi / 2) * 11); g.box(x - 1, 1, z - 1, x + 1, 1, z + 1, 'smooth_stone_slab[type=bottom]')
    for z in (2, 3): g.ring(15, 9, z, 6, p.frame + '[axis=x]', 1, 'z'); g.ring(15, 9, z, 3, p.frame + '[axis=x]', 1, 'z')
    for k in range(8): a = k * pi / 4; g.line((15, 9, 2), (15 + 6 * cos(a), 9 + 6 * sin(a), 2), f'{p.wood}_planks'); g.box(15 + 7 * cos(a), 9 + 7 * sin(a), 1, 15 + 7 * cos(a), 9 + 7 * sin(a), 4, colors(p)[k % 4])
    for x, z in ((3, 3), (26, 3), (3, 26), (26, 26), (3, 15), (26, 15)): g.box(x, 1, z, x, 14, z, p.frame + '[axis=y]'); g.set(x, 5, z + (1 if z < 15 else -1), 'lantern'); g.set(x, 4, z + (1 if z < 15 else -1), f'{p.wood}_planks')
    for x, z in ((10, 10), (19, 10), (10, 19), (19, 19)): g.hanging_lamp(x, 14, z, 5)
    for x in (4, 11, 18, 25): g.window(x, 9, 29, 3, 4, 'south', 'light_blue_stained_glass' if not p.dream else 'yellow_stained_glass', p.brick, bars=None, sill=False)
    p.dream or g.mark(15, 2, 15, 'miniboss')


# === The Clock Tower: brick and brass, wheels, springs and bells ======================================================
BRASS = {False: 'weathered_cut_copper', True: 'cut_copper'}


def tower(g, p, top=7, floor=None, light=True):
    X, _, Z = g.size; b = BRASS[p.dream]; g.hollow(0, 0, 0, X - 1, top, Z - 1, mix(('stone_bricks', 5), ('andesite', 1), ('chalkstone', 1)) if not p.dream else mix(('lavender_brick', 6), ('candlewax_stone', 1)), floor=floor or (mix(('polished_andesite', 3), ('smooth_stone', 1)) if not p.dream else mix(('smooth_sandstone', 3), ('candlewax_stone', 1))), roof=f'{p.wood}_planks')
    for y in (1, top - 1, *((8,) if top > 8 else ())): g.walls(0, y, 0, X - 1, y, Z - 1, b)
    if light: lamps(g, top)
    frames(g, p.frame, (0, 8) if top > 8 else (0,)); panes(g, 'nightlight', (4, *((12,) if top > 8 else ())), (3, 11))


def dial(g, x, y, z, r, p, at=4.17, axis='z'):
    """An upright clock face. at: the hour the short hand points to."""
    put = (lambda a, b: (x + a, y + b, z)) if axis == 'z' else (lambda a, b: (x, y + b, z + a)); face, rim = ('white_concrete', 'gold_block') if p.dream else ('calcite', 'weathered_copper')
    for a in range(-r, r + 1):
        for b in range(-r, r + 1):
            q = np.hypot(a, b)
            if q <= r + .3: g.set(*put(a, b), rim if q > r - .7 else face)
    for h, L in ((at, r * .5), (at % 1 * 12, r * .75)): t = pi / 2 - h * pi / 6; [g.set(*put(round(u * cos(t)), round(u * sin(t))), 'black_concrete') for u in np.arange(0, L, .5)]


@both('belfry', 'pendulum_door', kind='entrance')
def pendulum_door(g, p):
    tower(g, p); g.rug(6, 1, 1, 8, 13, 'blue', 'yellow')
    for x in (2, 12):
        for z in (2, 12): g.box(x, 1, z, x, 6, z, p.frame + '[axis=y]')
        g.set(x, 1, 5, 'mantel_clock[facing=south]'); g.set(x, 1, 9, 'mantel_clock[facing=north]'); g.box(x, 5, 7, x, 6, 7, 'chain'); g.set(x, 4, 7, 'gold_block' if p.dream else 'weathered_copper')
    foes(g, p, 'alarm_clock 4 1 4', 'alarm_clock 10 1 10')


@both('belfry', 'gear_room')
def gear_room(g, p):
    """Cogwheels up to the ceiling."""
    tower(g, p); b, h = ('cut_copper', 'gold_block') if p.dream else ('weathered_copper', 'oxidized_copper'); gear(g, 3, 4, 3, 2, b, h); gear(g, 11, 4, 3, 2, b, h); gear(g, 3, 4, 11, 2, b, h); gear(g, 11, 4, 11, 2, b, h)
    for x in (3, 11): g.box(x, 4, 4, x, 4, 10, p.frame + '[axis=z]')
    foes(g, p, 'alarm_clock 7 1 4, alarm_clock 7 1 10', 'alarm_clock 5 1 7, night_light 9 1 7')


@both('belfry', 'clock_shop')
def clock_shop(g, p):
    """Clocks on every shelf. One of them has legs."""
    tower(g, p)
    for x in (3, 11):
        for z in (3, 9): g.box(x, 1, z, x, 4, z + 2, 'bookshelf' if not p.dream else 'cherry_planks'); [g.set(x + s, y, z + k, f'mantel_clock[facing={"east" if s > 0 else "west"}]') for s in (-1, 1) for y in (1, 3) for k in (0, 2)]; [g.set(x + s, 2, z + k, f'{p.wood}_slab[type=top]') for s in (-1, 1) for k in (0, 1, 2)]
    foes(g, p, 'alarm_clock 7 1 5, alarm_clock 7 1 11', 'alarm_clock 7 1 7, night_light 7 1 10')


def coil(g, x, y, z, h, m):
    """A spring that stands upright."""
    for k in range(h * 8): a = k * pi / 4; g.set(round(x + 1.4 * cos(a)), y + k // 8, round(z + 1.4 * sin(a)), m) if k % 8 not in (6, 7) or k // 8 % 2 else None


@both('belfry', 'spring_store', kind='treasure', doors='NES')
def spring_store(g, p):
    tower(g, p); m = 'gold_block' if p.dream else 'weathered_copper'
    for x, z, h in ((3, 3, 4), (3, 11, 3), (11, 11, 5), (3, 7, 2)): coil(g, x, 1, z, h, m); g.cyl(x, 1 + h, z, 1, 1, f'{p.wood}_slab[type=bottom]')
    chests(g, p, (11, 1, 3), (1, 1, 9)); foes(g, p, 'alarm_clock 7 1 7', 'night_light 8 1 10')


@both('belfry', 'pendulum_hall', cells=(1, 2), doors='N0 S0 W0 E1')
def pendulum_hall(g, p):
    """Three pendulums hang over the way. Each has worn a path."""
    tower(g, p); m = 'gold_block' if p.dream else 'weathered_copper'
    for z, s in ((6, -3), (14, 3), (23, -2)): g.line((7, 6, z), (7 + s, 3, z), 'chain'); g.sphere(7 + s, 2.4, z, 1.6, m); g.box(1, 0, z, 13, 0, z, 'cobblestone' if not p.dream else 'gold_block')
    for z in (3, 10, 19, 27): g.set(1, 1, z, 'mantel_clock[facing=east]'); g.set(13, 1, z, 'mantel_clock[facing=west]')
    foes(g, p, 'alarm_clock 7 1 10, alarm_clock 10 1 18, night_light 4 1 25', 'alarm_clock 4 1 10, alarm_clock 9 1 26')


@both('belfry', 'dial_floor')
def dial_floor(g, p):
    """The floor is a clock face, a candle on every hour."""
    tower(g, p); face, rim = ('white_concrete', 'gold_block') if p.dream else ('calcite', 'weathered_copper'); g.disc(7, 0, 7, 6, rim); g.disc(7, 0, 7, 5, face)
    for h in range(12): a = h * pi / 6; g.set(round(7 + 4.4 * cos(a)), 0, round(7 + 4.4 * sin(a)), 'black_concrete')
    g.line((7, 0, 7), (9, 0, 9), 'black_concrete'); g.line((7, 0, 7), (10, 0, 5), 'black_concrete'); g.set(7, 0, 7, rim)
    for x, z in ((3, 3), (11, 3), (3, 11), (11, 11)): g.set(x, 1, z, 'standing_candle')
    foes(g, p, 'alarm_clock 7 1 5, alarm_clock 9 1 9, alarm_clock 4 1 8', 'night_light 7 1 7')


@both('belfry', 'bell_store', kind='treasure', doors='NSW')
def bell_store(g, p):
    """Small bells on a frame, and one that fell down."""
    tower(g, p); g.box(10, 5, 2, 10, 5, 12, p.frame + '[axis=z]'); [g.box(10, 1, z, 10, 4, z, p.frame + '[axis=y]') for z in (2, 12)]; [g.set(10, 4, z, 'watch_bell[facing=west]') for z in (4, 6, 8, 10)]
    g.cone(4, 1, 11, 2, 3, 'gold_block' if p.dream else 'weathered_copper', r2=1); g.set(4, 4, 11, 'chain'); chests(g, p, (12, 1, 4), (12, 1, 10)); foes(g, p, 'alarm_clock 5 1 6', 'alarm_clock 6 1 8')


@both('belfry', 'winding_room')
def winding_room(g, p):
    """The key that winds the tower up sticks out of the floor."""
    tower(g, p); m = 'gold_block' if p.dream else 'weathered_copper'; g.cyl(7, 1, 7, 1, 1, p.brick); g.box(7, 2, 7, 7, 3, 7, m)
    for s in (-1, 1): g.ring(7 + s * 2, 5, 7, 1, m, 1, 'z')
    for x, z in CORNERS: g.box(x, 1, z, x, 3, z, p.brick); g.set(x, 4, z, 'standing_candle')
    foes(g, p, 'alarm_clock 4 1 4, alarm_clock 10 1 10', 'night_light 4 1 10, alarm_clock 10 1 4')


@both('belfry', 'night_shift', kind='rest', doors='NEW')
def night_shift(g, p):
    """Three hammocks for those who ring at night."""
    tower(g, p, floor=p.floor)
    for i, x in enumerate((3, 7, 11)): c = ('light_blue', 'yellow', 'pink')[i] if p.dream else ('blue', 'light_gray', 'cyan')[i]; g.box(x, 1, 9, x, 3, 9, f'{p.wood}_fence'); g.box(x, 1, 13, x, 3, 13, f'{p.wood}_fence'); g.box(x, 2, 10, x, 2, 12, f'{c}_wool')
    g.set(3, 1, 4, 'campfire[lit=true]'); g.chair(3, 1, 2, 'south', p.wood); g.chair(1, 1, 4, 'east', p.wood); g.shelf(11, 1, 1, 3, 2, 'south'); chests(g, p, (13, 1, 9))


@both('belfry', 'weight_shaft')
def weight_shaft(g, p):
    """The weights that pull the clock hang low. One walks between them."""
    tower(g, p); m = ('gold_block', 'candlewax_stone') if p.dream else ('oxidized_copper', 'polished_andesite')
    for i, (x, z, h) in enumerate(((3, 4, 2), (6, 10, 3), (10, 5, 2), (11, 11, 4), (3, 9, 4), (12, 3, 3))): g.box(x, h + 2, z, x, 6, z, 'chain'); g.cyl(x, h, z, 1, 2, m[i % 2])
    foes(g, p, 'alarm_clock 7 1 4, alarm_clock 8 1 8', 'alarm_clock 5 1 7')


@both('belfry', 'cuckoo_house')
def cuckoo_house(g, p):
    """A cuckoo clock one can walk into."""
    tower(g, p); g.hollow(4, 1, 4, 10, 4, 10, f'{p.wood}_planks', floor=p.floor); g.box(5, 1, 5, 9, 1, 9, 'air'); g.gable(4, 4, 4, 10, 10, p.roof, 'x', .5, 0)
    for z in (4, 10): g.box(6, 1, z, 8, 3, z, 'air')
    for x in (4, 10): g.box(x, 1, 6, x, 3, 8, 'air')
    g.set(7, 3, 7, 'yellow_wool'); g.box(7, 4, 7, 7, 5, 7, 'chain'); foes(g, p, 'alarm_clock 7 1 2, alarm_clock 2 1 11, alarm_clock 12 1 7', 'alarm_clock 2 1 3, night_light 12 1 12')


@both('belfry', 'sand_glass', cells=(2, 1), doors='N0 S1 E0 W0')
def sand_glass(g, p):
    """Two hourglasses. In the dream the sand falls up."""
    tower(g, p); sand = 'smooth_sandstone' if not p.dream else 'pink_concrete'
    for x in (8, 21): g.cyl(x, 1, 7, 3, 1, p.brick); g.cone(x, 2, 7, 2, 2, 'light_blue_stained_glass', r2=1); g.cone(x, 4, 7, 1, 2, 'light_blue_stained_glass', r2=2); g.set(x, 2 if not p.dream else 5, 7, sand); g.cyl(x, 6, 7, 3, 1, p.brick); [g.box(x + a, 2, 7 + b, x + a, 5, 7 + b, p.frame + '[axis=y]') for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3))]
    foes(g, p, 'alarm_clock 14 1 4, alarm_clock 15 1 11, night_light 4 1 12', 'alarm_clock 14 1 7, night_light 26 1 11')


def deck(g, p, hole):
    """The upper floor of a stair room, open over hole = x0, z0, x1, z1."""
    X, _, Z = g.size; f = 'polished_andesite' if not p.dream else 'smooth_sandstone'; g.box(1, 8, 1, 13, 8, 13, f); x0, z0, x1, z1 = hole; g.box(x0, 8, z0, x1, 8, z1, 'air')


def flight(g, p, on, steps, m=None):
    """steps: x0, z0, x1, z1, y of each step. Those of the other side leave a thin rail of light in the air."""
    m = m or (p.brick if p.dream else 'stone_bricks')
    for x0, z0, x1, z1, y in steps:
        if on is None or on == p.dream: g.box(x0, y, z0, x1, y, z1, m)


@both('belfry', 'half_stairs', kind='stair', doors='NSE', up='NSE', walk='dream')
def half_stairs(g, p):
    """The lower half is only there while one is awake, the upper half only in the dream. On the landing one changes."""
    tower(g, p, 15); deck(g, p, (1, 3, 7, 11)); flight(g, p, False, [(1, 11 - k, 3, 11 - k, 1 + k) for k in range(4)]); flight(g, p, None, [(1, 4, 3, 7, 4)], 'gold_block' if p.dream else 'cut_copper')
    flight(g, p, True, [(4 + k, 4, 4 + k, 6, 5 + k) for k in range(4)]); g.box(8, 9, 7, 8, 9, 11, f'{p.wood}_fence'); g.box(1, 9, 12, 5, 9, 12, f'{p.wood}_fence'); g.box(1, 9, 2, 5, 9, 2, f'{p.wood}_fence'); g.set(3, 5, 7, 'nightlight'); g.set(10, 7, 10, 'lantern[hanging=true]'); g.set(10, 7, 4, 'lantern[hanging=true]')
    foes(g, p, 'alarm_clock 9 1 8', 'alarm_clock 11 9 7')


@both('belfry', 'quarter_stairs', kind='stair', doors='NSW', up='NSW', walk='dream')
def quarter_stairs(g, p):
    """Four short flights: awake, dream, awake, dream. A lamp stands on every landing."""
    tower(g, p, 15); deck(g, p, (5, 3, 13, 11)); land = 'gold_block' if p.dream else 'cut_copper'
    flight(g, p, False, [(11, 11 - k, 13, 11 - k, 1 + k) for k in range(2)]); flight(g, p, None, [(11, 8, 13, 9, 2)], land); flight(g, p, True, [(11, 7 - k, 13, 7 - k, 3 + k) for k in range(2)]); flight(g, p, None, [(11, 3, 13, 5, 4)], land)
    flight(g, p, False, [(10 - k, 3, 10 - k, 5, 5 + k) for k in range(2)]); flight(g, p, None, [(7, 3, 8, 5, 6)], land); flight(g, p, True, [(6 - k, 3, 6 - k, 5, 7 + k) for k in range(2)])
    g.set(13, 3, 9, 'nightlight'); g.set(13, 5, 3, 'nightlight'); g.set(8, 7, 3, 'nightlight'); g.box(4, 9, 7, 4, 9, 11, f'{p.wood}_fence'); g.box(9, 9, 2, 13, 9, 2, f'{p.wood}_fence'); g.box(5, 9, 12, 5, 9, 12, f'{p.wood}_fence'); g.box(9, 9, 12, 13, 9, 12, f'{p.wood}_fence'); g.set(3, 7, 4, 'lantern[hanging=true]'); g.set(3, 7, 10, 'lantern[hanging=true]')
    foes(g, p, 'alarm_clock 4 1 7', 'alarm_clock 3 9 7')


@both('belfry', 'round_stairs', kind='stair', walk='dream')
def round_stairs(g, p):
    """Once around the rope of the big bell. Every quarter belongs to the other side."""
    tower(g, p, 15); g.box(1, 8, 1, 13, 8, 13, 'polished_andesite' if not p.dream else 'smooth_sandstone'); g.cyl(7, 8, 7, 4.5, 1, 'air'); g.cyl(7, 1, 7, 1, 14, p.brick)
    for k in range(17):
        mine = k % 4 == 0 or (k // 4 % 2 == 1) == p.dream; a = pi / 4 + k * 2 * pi / 17; y = 1 + k // 2; m = ('gold_block' if p.dream else 'cut_copper') if k % 4 == 0 else p.brick if p.dream else 'stone_bricks'
        if mine: g.where(2, y, 2, 12, y, 12, lambda X, Y, Z: (np.hypot(X - 7, Z - 7) <= 4.4) & (np.hypot(X - 7, Z - 7) > 1.3) & (abs((np.arctan2(Z - 7, X - 7) - a + pi) % (2 * pi) - pi) <= pi / 17 + .06), m)
    [g.set(x, 7, z, 'lantern[hanging=true]') for x, z in CORNERS]; foes(g, p, 'alarm_clock 2 1 7', 'night_light 12 9 12')


@both('belfry', 'bell_chamber', cells=(2, 2), kind='miniboss', tall=True)
def bell_chamber(g, p):
    """The top of the tower: an even floor, a bell as big as a house over it, dials in all four walls."""
    tower(g, p, 15, light=False); c = 14.5; m, hub = ('gold_block', 'candlewax_stone') if p.dream else ('weathered_copper', 'polished_andesite')
    for r, q in ((12, m), (8, hub), (4, m)): g.ring(c, 0, c, r, q)
    g.cone(c, 9, c, 5, 4, m, r2=2.5, t=1); g.ring(c, 8, c, 5.6, hub, t=1.6); g.box(14, 6, 14, 15, 8, 15, 'chain'); g.box(14, 5, 14, 15, 5, 15, hub); g.box(1, 13, 14, 28, 13, 15, p.frame + '[axis=x]')
    for a, b in ((3, 3), (26, 3), (3, 26), (26, 26), (3, 11), (3, 18), (26, 11), (26, 18), (11, 3), (18, 3), (11, 26), (18, 26)): g.box(a, 1, b, a, 13, b, p.frame + '[axis=y]'); g.set(a, 7, b, 'nightlight'); g.set(a, 1, b, p.brick)
    for z in (0, 29): dial(g, 7, 10, z, 3, p); dial(g, 22, 10, z, 3, p)
    for x in (0, 29): dial(g, x, 10, 7, 3, p, axis='x'); dial(g, x, 10, 22, 3, p, axis='x')
    for x, z in ((6, 6), (23, 6), (6, 23), (23, 23)): g.hanging_lamp(x, 14, z, 3)
    p.dream or g.mark(15, 1, 9, 'miniboss')


# === The Haunted Gatehouse: grey stone, iron, red velvet. In the dream a feast that never ended =======================
def gate(g, p, top=7, floor=None, light=True):
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, mix(('stone_bricks', 6), ('cracked_stone_bricks', 2), ('mossy_stone_bricks', 1), ('andesite', 1)) if not p.dream else mix(('candlewax_stone', 5), ('butter_plaster', 1)), floor=floor or (mix(('polished_deepslate', 3), ('deepslate_tiles', 2)) if not p.dream else 'cherry_planks'), roof='deepslate_tiles' if not p.dream else 'cherry_planks')
    g.walls(0, 1, 0, X - 1, 1, Z - 1, 'polished_deepslate' if not p.dream else 'lavender_brick')
    for x, z in CELLS(g):   # velvet left and right of the doors, thin from below
        for a in (2, 12):
            for q in (0, Z - 1): (z == 0 or q) and g.box(x + a, 3, q, x + a, top - 1, q, 'red_wool')
            for q in (0, X - 1): g.box(q, 3, z + a, q, top - 1, z + a, 'red_wool')
    if light: lamps(g, top, ((3, 3), (11, 3), (3, 11), (11, 11)))
    frames(g, 'polished_basalt' if not p.dream else p.frame, (0, 8) if top > 8 else (0,))


def iron_wall(g, p, at, axis='x', doors=(7,), holes=()):
    """A wall across the room. Its iron doors stand open while one is awake, its holes are only there in the dream."""
    X, _, Z = g.size; wall = mix(('stone_bricks', 4), ('cracked_stone_bricks', 1)) if not p.dream else 'candlewax_stone'
    put = (lambda u, y: (u, y, at)) if axis == 'x' else (lambda u, y: (at, y, u)); n = X if axis == 'x' else Z; f = ('south', 'east') if axis == 'x' else ('east', 'south')
    for u in range(1, n - 1): [g.set(*put(u, y), wall) for y in range(1, 7)]
    for d in doors:
        for u in (d - 1, d, d + 1): [g.set(*put(u, y), 'iron_bars' if p.dream else 'air') for y in (1, 2, 3)]
        for u in (d - 2, d + 2): [g.set(*put(u, y), 'iron_block' if y == 2 else 'polished_basalt[axis=y]') for y in (1, 2, 3, 4)]
        [g.set(*put(u, 4), 'iron_block') for u in (d - 1, d, d + 1)]; g.set(*put(d, 5), 'nightlight')
        if not p.dream: [g.set(*((d + s * 2, y, at + 1) if axis == 'x' else (at + 1, y, d + s * 2)), f'iron_bars') for s in (-1, 1) for y in (1, 2, 3)]
    for h in holes:
        if p.dream: [g.set(*put(h + a, y), 'air') for a in (-1, 0, 1) for y in (1, 2, 3) if (a, y) not in ((-1, 3),)]; [g.soft(*put(h + a, y), 'cloudstuff') for a, y in ((-2, 1), (2, 3), (-1, 3))]; g.set(*put(h, 5), 'nightlight')
        else: [g.set(*put(h + a, y), 'mossy_stone_bricks') for a in (-1, 0, 1) for y in (1, 2, 3)]


@both('shut_gate', 'porters_room', kind='entrance')
def porters_room(g, p):
    gate(g, p); g.rug(6, 1, 1, 8, 13, 'red', 'yellow'); g.box(11, 1, 5, 11, 1, 9, f'{p.wood}_slab[type=top]'); g.set(11, 2, 7, 'watch_bell[facing=west]'); g.set(11, 2, 5, 'candle[candles=3,lit=true]'); g.shelf(13, 1, 11, 2, 3, 'west')
    for z in (4, 10): g.set(3, 1, z, f'{p.wood}_stairs[facing=west]'); g.set(2, 1, z, 'potted_fern')
    foes(g, p, 'host 4 1 7')


@both('shut_gate', 'iron_hall', walk='dream')
def iron_hall(g, p):
    """One wall, one iron door. It only stands open while one is awake."""
    gate(g, p); iron_wall(g, p, 5); g.box(2, 1, 11, 4, 1, 11, f'{p.wood}_slab[type=top]'); g.set(3, 2, 11, 'candle[candles=2,lit=true]'); [g.set(x, 1, 12, 'barrel[facing=up]') for x in (11, 12)]
    foes(g, p, 'host 7 1 8, folding_bed 11 1 9', 'host 4 1 8')


@both('shut_gate', 'hole_hall', walk='dream')
def hole_hall(g, p):
    """A wall without a door. In the dream somebody has walked through it."""
    gate(g, p); iron_wall(g, p, 9, doors=(), holes=(7,)); g.box(2, 1, 2, 2, 3, 2, 'bookshelf'); g.box(11, 1, 12, 12, 2, 12, 'bookshelf'); g.set(3, 1, 12, 'standing_candle'); g.set(11, 1, 3, 'standing_candle')
    foes(g, p, 'folding_bed 4 1 5, folding_bed 10 1 6', 'host 7 1 4, host 4 1 11')


@both('shut_gate', 'both_walls', cells=(1, 2), doors='N0 S0', walk='dream')
def both_walls(g, p):
    """First an iron door, then a hole, then a door again. One changes sides on the way."""
    gate(g, p); iron_wall(g, p, 7, doors=(4,)); iron_wall(g, p, 14, doors=(), holes=(10,)); iron_wall(g, p, 21, doors=(7,))
    for z in (10, 18): g.set(2, 1, z, 'standing_candle'); g.set(12, 1, z, 'standing_candle')
    foes(g, p, 'host 7 1 11, folding_bed 7 1 25', 'host 7 1 17, host 5 1 11')


@both('shut_gate', 'waiting_room')
def waiting_room(g, p):
    """Benches for people who were told to wait."""
    gate(g, p)
    for z in (3, 5, 9, 11): [g.set(x, 1, z, f'{p.wood}_stairs[facing=south]') for x in (2, 3, 4, 10, 11, 12)]
    for x in (5, 9): g.box(x, 1, 3, x, 1, 5, 'red_wool' if p.dream else f'{p.wood}_fence') if p.dream else None
    g.set(1, 3, 7, 'nightlight'); foes(g, p, 'host 7 1 4, host 7 1 10, folding_bed 3 1 7', 'host 4 1 7, host 10 1 7')


@both('shut_gate', 'bed_ward', cells=(2, 1))
def bed_ward(g, p):
    """Two rows of beds. The too tidy ones bite."""
    gate(g, p)
    for i, x in enumerate((3, 11, 13, 16, 18, 26)):
        if p.dream: g.bed(x, 1, 2, 'south', ('pink', 'yellow', 'light_blue')[i % 3], 'cherry', side=False); g.bed(x, 1, 12, 'north', ('light_blue', 'pink', 'yellow')[i % 3], 'cherry', side=False)
        else: sleeper(g, x, 1, 2, 'north', 'rumpled'); sleeper(g, x, 1, 12, 'south', 'rumpled')
    for x in (4, 12, 17, 25): g.set(x, 1, 2, 'bedside_table[facing=south]'); g.set(x, 1, 12, 'bedside_table[facing=north]')
    foes(g, p, 'folding_bed 5 1 7, folding_bed 15 1 5, folding_bed 24 1 7, folding_bed 15 1 10', 'host 10 1 7, host 20 1 7')


@both('shut_gate', 'long_table', cells=(1, 2), doors='N0 S0 E0 W1')
def long_table(g, p):
    """Awake the plates are broken. In the dream dinner is ready, and one may not leave."""
    gate(g, p); g.box(6, 1, 6, 8, 1, 23, f'{p.wood}_slab[type=top]'); [g.set(x, 1, z, f'{p.wood}_stairs[facing={f}]') for z in range(7, 23, 2) for x, f in ((5, 'west'), (9, 'east'))]
    for z in range(6, 24): t = z % 5; g.soft(7, 2, z, ('candle[candles=3,lit=true]', 'cake', 'flower_pot', None, 'potted_pink_tulip')[t] or 'air') if p.dream or t in (0, 2) else None
    g.rug(6, 2, 12, 6, 17, 'red'); foes(g, p, 'host 3 1 9, folding_bed 11 1 15, host 11 1 25', 'host 3 1 20, host 11 1 8, host 3 1 12')


@both('shut_gate', 'velvet_store', kind='treasure', doors='NEW')
def velvet_store(g, p):
    """Rolls of red velvet, the best thing in here."""
    gate(g, p); g.box(1, 1, 12, 13, 1, 13, 'red_wool'); g.box(2, 2, 13, 12, 2, 13, 'red_wool'); g.box(4, 3, 13, 10, 3, 13, 'red_wool'); g.box(2, 1, 3, 3, 3, 3, 'red_wool'); g.box(11, 1, 3, 12, 3, 3, 'red_wool'); g.set(2, 4, 3, 'nightlight'); g.set(12, 4, 3, 'nightlight')
    chests(g, p, (5, 1, 11), (9, 1, 11)); foes(g, p, 'host 7 1 8', 'host 4 1 6')


@both('shut_gate', 'cells', kind='treasure', doors='NSE', walk='dream')
def cells(g, p):
    """Three cells behind iron. One opens awake, one only in the dream, and there the wall is gone."""
    gate(g, p); g.box(5, 1, 1, 5, 6, 13, 'iron_bars'); [g.box(1, 1, z, 4, 6, z, 'stone_bricks' if not p.dream else 'candlewax_stone') for z in (5, 9)]; g.box(5, 5, 1, 5, 6, 13, 'polished_basalt[axis=z]' if not p.dream else 'gold_block')
    g.box(5, 1, 2, 5, 3, 3, 'air' if not p.dream else 'iron_bars'); g.box(5, 1, 7, 5, 3, 7, 'iron_bars' if not p.dream else 'air'); g.box(5, 1, 11, 5, 3, 12, 'air' if not p.dream else 'iron_bars')
    for z in (2, 12): g.set(1, 1, z, 'red_carpet')
    chests(g, p, (2, 1, 3), (2, 1, 11)); g.mark(2, 1, 7, 'chest') if p.dream else None; foes(g, p, 'host 9 1 4, folding_bed 10 1 11', 'host 9 1 7')


@both('shut_gate', 'falling_grates', kind='trap', walk='dream')
def falling_grates(g, p):
    """Awake two iron grates stand across. In the dream there is only a pattern on the floor, but thorns between."""
    gate(g, p)
    for z in (4, 10): g.box(1, 1, z, 13, 4, z, 'iron_bars') if not p.dream else g.box(1, 0, z, 13, 0, z, 'gold_block'); g.box(1, 5, z, 13, 5, z, 'polished_basalt[axis=x]' if not p.dream else p.frame + '[axis=x]')
    if not p.dream: [g.box(x, 1, z, x + 1, 3, z, 'air') for x, z in ((2, 4), (11, 10))]
    else: [g.set(x, 1, z, 'sweet_berry_bush[age=2]') for x in range(2, 13) for z in (6, 7, 8) if x not in (3, 4, 10, 11)]
    g.set(2, 1, 12, 'standing_candle'); chests(g, p, (12, 1, 12)); foes(g, p, 'host 7 1 7, folding_bed 7 1 12', 'host 7 1 2')


@both('shut_gate', 'coat_room')
def coat_room(g, p):
    """Coats of sixty guests. Some coats are guests."""
    gate(g, p)
    for i, (x, z) in enumerate(((3, 4), (3, 10), (11, 4), (11, 10))):
        g.box(x, 4, z - 2, x, 4, z + 2, p.frame + '[axis=z]'); [g.box(x, 1, z + s, x, 3, z + s, f'{p.wood}_fence') for s in (-2, 2)]
        for k in (-1, 0, 1): g.box(x, 2, z + k, x, 3, z + k, ('black_wool', 'gray_wool', 'red_wool')[(i + k) % 3] if not p.dream else ('pink_wool', 'light_blue_wool', 'yellow_wool')[(i + k) % 3])
    foes(g, p, 'host 7 1 4, host 5 1 7, host 9 1 11', 'host 7 1 7, host 9 1 4')


@both('shut_gate', 'candle_room', kind='rest', doors='NEW')
def candle_room(g, p):
    """Quiet, and a hundred candles."""
    gate(g, p); [g.box(1 + a, 1, 13 - a, 13 - a, 3 - a, 13 - a, p.brick) for a in (2, 1, 0)]
    for x in range(2, 13): g.free(x, 4, 13) and g.set(x, 4, 13, f'candle[candles={1 + x % 4},lit=true]'); 2 <= x <= 12 and g.free(x, 3, 12) and g.set(x, 3, 12, f'candle[candles={1 + x * 3 % 4},lit=true]')
    for x in (3, 4, 10, 11): g.set(x, 1, 7, f'{p.wood}_stairs[facing=north]')
    g.set(2, 1, 3, 'campfire[lit=true]'); chests(g, p, (12, 1, 3))


@both('shut_gate', 'guard_stairs', kind='stair', doors='NSE', up='NSE')
def guard_stairs(g, p):
    """Broad steps under old shields."""
    gate(g, p, 15); g.box(1, 8, 1, 13, 8, 13, 'polished_deepslate' if not p.dream else 'cherry_planks'); g.box(1, 8, 3, 3, 8, 11, 'air'); g.stairs(2, 1, 11, 8, 'stone_bricks' if not p.dream else 'lavender_brick', 'north', 3); g.box(4, 9, 4, 4, 9, 11, 'iron_bars'); g.box(1, 9, 12, 3, 9, 12, 'iron_bars')
    for z in (4, 8): g.box(5, 1, z, 5, 7, z, 'polished_basalt[axis=y]' if not p.dream else p.frame + '[axis=y]')
    [g.set(x, 7, z, 'lantern[hanging=true]') for x, z in ((8, 3), (8, 11), (12, 7))]; foes(g, p, 'host 9 1 7, folding_bed 8 9 8', 'host 9 9 7')


@both('shut_gate', 'waiting_yard', cells=(2, 2), kind='miniboss', tall=True)
def waiting_yard(g, p):
    """The hall behind the great gate, ropes for a queue along the walls and nothing in the middle."""
    gate(g, p, 15, light=False); iron = 'iron_bars' if not p.dream else p.frame + '[axis=y]'
    for x in range(9, 21): h = 12 - abs(x - 14.5) * .5; g.box(x, 5, 1, x, int(h), 1, 'dark_oak_planks' if not p.dream else 'pink_wool'); x % 3 == 0 and g.box(x, 5, 2, x, int(h) - 1, 2, 'iron_bars' if not p.dream else 'gold_block')
    for z in (9, 20):
        for x in (4, 25): g.box(x, 1, z - 3, x, 1, z + 3, f'{p.wood}_fence'); g.box(x, 1, z, x, 12, z, p.brick); g.box(x, 6, z - 1, x, 10, z + 1, 'red_wool'); g.set(x, 13, z, 'nightlight')
    for x, z in ((8, 8), (21, 8), (8, 21), (21, 21), (14, 14)): g.hanging_lamp(x, 14, z, 4)
    g.rug(12, 1, 3, 17, 26, 'red', 'yellow'); [g.window(x, 8, 29, 3, 5, 'south', 'red_stained_glass' if not p.dream else 'yellow_stained_glass', p.brick, sill=False, style='pointed') for x in (6, 14, 22)]
    p.dream or g.mark(15, 1, 12, 'miniboss')


# === what one sees from afar ==========================================================================================
def twice(id, size, base):
    """A building outside, awake and in the dream."""
    def deco(f): prefab(id, size, base=base)(lambda g: f(g, AWAKE)); prefab(id + '_dream', size, base=base)(lambda g: f(g, DREAM)); return f
    return deco


@twice('mill_roof', (15, 12, 15), (7, 0, 7))
def mill_roof(g, p):
    g.gable(0, 0, 0, 14, 14, p.roof, 'x', .8, 0, wall=p.plain); g.box(6, 6, 6, 8, 9, 8, p.brick); g.set(7, 10, 7, 'campfire[lit=true]')
    for x in (0, 14): g.set(x, 3, 7, 'nightlight')


@twice('mill_front', (71, 34, 43), (35, 5, 0))
def mill_front(g, p):
    """A yard, the great wheel at the end of a stream, and the round pond where Percy fishes."""
    c, G = 35, 5; way = lambda x0, z0, x1, z1: g.where(x0, G, z0, x1, G, z1, lambda X, Y, Z: value_noise(X, Z, 3, 8) > -.6, p.way)
    g.where(0, G, 0, 70, G, 42, lambda X, Y, Z: ((X - c) / 35.) ** 2 + (Z / 42.) ** 2 < 1 + value_noise(X, Z, 6, 2) * .06, p.turf); g.where(3, 0, 0, 67, G - 1, 38, lambda X, Y, Z: ((X - c) / 32.) ** 2 + (Z / 38.) ** 2 < 1, 'dirt'); way(c - 3, 0, c + 3, 42); way(c - 6, 10, c + 22, 14)
    # the pond, three deep, with a jetty
    d = lambda X, Z: np.hypot(X - 14, (Z - 22) * 1.05) + value_noise(X, Z, 5, 4) * 1.2
    g.where(1, G, 8, 28, G, 36, lambda X, Y, Z: d(X, Z) < 12.4, mix(('coarse_dirt', 3), ('clay', 2))); g.where(2, G - 3, 9, 27, G - 1, 35, lambda X, Y, Z: d(X, Z) < 11.5 - (G - 1 - Y) * 1.6, 'water'); g.where(2, G, 9, 27, G, 35, lambda X, Y, Z: d(X, Z) < 11, 'water'); g.where(2, G - 4, 9, 27, G - 4, 35, lambda X, Y, Z: d(X, Z) < 9, 'clay')
    g.box(19, G + 1, 21, 27, G + 1, 23, f'{p.wood}_slab[type=bottom]'); [g.box(x, G - 3, z, x, G + 2, z, p.frame + '[axis=y]') for x in (19, 24) for z in (20, 24)]; [g.set(x, G + 3, z, 'lantern') for x in (19, 24) for z in (20, 24)]; g.box(25, G, 21, 27, G, 23, p.base); g.set(26, G + 1, 25, 'barrel[facing=up]'); g.mark('point:pond', 28, G + 1, 24); g.mark('npc:percy', 29, G + 1, 22) if not p.dream else g.mark('point:percy_dream', 29, G + 1, 22)
    for x, z in ((8, 17), (18, 29), (10, 27), (13, 16)): g.set(x, G + 1, z, 'lily_pad')
    # the great wheel stands beside the door, eight beds hang from it
    x0, y0, z0, R = 57, G + 13, 5, 11; q = colors(p)
    for z in (z0, z0 + 3): g.ring(x0, y0, z, R, p.frame + '[axis=x]', 1, 'z'); g.ring(x0, y0, z, R - 4, p.frame + '[axis=x]', 1, 'z'); [g.line((x0, y0, z), (x0 + R * cos(k * pi / 4), y0 + R * sin(k * pi / 4), z), f'{p.wood}_planks') for k in range(8)]
    for k in range(8): a = k * pi / 4 + .39; x, y = round(x0 + R * cos(a)), round(y0 + R * sin(a)); g.box(x - 1, y - 1, z0 + 1, x + 1, y - 1, z0 + 2, q[k % 4]); g.set(x - 1, y, z0 + 1, 'white_wool' if p.dream else 'sheet'); g.set(x + 1, y, z0 + 2, 'nightlight')
    for s in (-1, 1): [g.line((x0 + s * 7, G + 1, z), (x0, y0, z), p.frame + '[axis=y]') for z in (z0 - 1, z0 + 4)]
    g.box(x0, y0, z0 - 1, x0, y0, z0 + 4, p.brick); g.box(46, G, z0, 68, G, z0 + 3, 'water'); g.box(46, G - 1, z0, 68, G - 1, z0 + 3, p.stone); g.walls(45, G, z0 - 1, 69, G, z0 + 4, p.base)
    # cloth to dry, and lamps along the way
    for z in (24, 30, 36):
        for x in (42, 56): g.box(x, G + 1, z, x, G + 5, z, p.frame + '[axis=y]')
        for x in range(43, 56): g.set(x, G + 5, z, 'chain[axis=x]'); x % 5 and g.box(x, G + 3, z, x, G + 4, z, q[(x // 5 + z) % 4] if p.dream or x // 5 % 3 == 0 else 'sheet')
    for x, z in ((c - 5, 6), (c + 5, 6), (c - 5, 18), (c + 5, 18), (c - 5, 30), (c + 5, 30)): g.lamp_post(x, G, z, 4, f'{p.wood}_fence', 'lantern', 'east' if x < c else 'west')
    g.box(c + 14, G, 12, c + 22, G, 20, p.base); g.mark('waystation', c + 18, G + 1, 16); g.mark('door', c, G + 1, 0)


@twice('belfry_roof', (15, 17, 15), (7, 0, 7))
def belfry_roof(g, p):
    g.walls(0, 0, 0, 14, 0, 14, BRASS[p.dream]); g.box(1, 0, 1, 13, 0, 13, p.floor); g.battlement(0, 1, 0, 14, 14, 'stone_bricks' if not p.dream else 'lavender_brick'); g.spire(7, 1, 7, 6, 13, p.roof); [g.set(x, 2, z, 'nightlight') for x, z in ((1, 1), (13, 1), (1, 13), (13, 13))]


@twice('belfry_front', (45, 44, 27), (22, 2, 0))
def belfry_front(g, p):
    """Two pillars with a clock face as big as a house between them, right over the door."""
    c, G = 22, 2; g.where(0, G, 0, 44, G, 26, lambda X, Y, Z: ((X - c) / 22.) ** 2 + (Z / 26.) ** 2 < 1 + value_noise(X, Z, 5, 3) * .08, p.way); g.box(3, 0, 0, 41, G - 1, 18, 'dirt')
    for x in (c - 11, c + 11): g.box(x - 2, 1, 1, x + 2, 33, 5, mix(('stone_bricks', 5), ('andesite', 1)) if not p.dream else 'lavender_brick'); [g.walls(x - 3, y, 0, x + 3, y, 6, BRASS[p.dream]) for y in (3, 13, 23, 33)]; g.spire(x, 34, 3, 3, 8, p.roof); [g.set(x, y, 6, 'nightlight') for y in (8, 18, 28)]
    g.box(c - 8, 14, 2, c + 8, 14, 4, p.frame + '[axis=x]'); g.box(c - 8, 33, 2, c + 8, 33, 4, p.frame + '[axis=x]'); dial(g, c, 24, 4, 9, p); g.where(c - 10, 14, 3, c + 10, 34, 3, lambda X, Y, Z: np.hypot(X - c, Y - 24) < 9, p.brick)
    for h in range(12): a = h * pi / 6; g.set(round(c + 7.4 * cos(a)), round(24 + 7.4 * sin(a)), 5, 'nightlight')
    for x in (c - 4, c + 4): g.box(x, 13, 3, x, 13, 3, 'chain'); g.set(x, 12, 3, 'watch_bell[facing=south]')
    for x, z in ((c - 5, 10), (c + 5, 10), (c - 5, 19), (c + 5, 19)): g.set(x, G + 1, z, p.brick); g.set(x, G + 2, z, 'mantel_clock[facing=south]')
    for x, z in ((c - 8, 14), (c - 8, 21)): g.lamp_post(x, G, z, 4, f'{p.wood}_fence', 'lantern', 'east')
    g.box(c + 7, G, 10, c + 15, G, 18, p.base); g.mark('waystation', c + 11, G + 1, 14); g.mark('door', c, G + 1, 0)


@twice('shut_gate_roof', (15, 7, 15), (7, 0, 7))
def shut_gate_roof(g, p):
    g.box(0, 0, 0, 14, 0, 14, 'deepslate_tiles' if not p.dream else 'cherry_planks'); g.battlement(0, 1, 0, 14, 14, 'stone_bricks' if not p.dream else 'candlewax_stone'); g.box(6, 1, 6, 8, 3, 8, p.brick); g.set(7, 4, 7, 'nightlight')


@twice('shut_gate_front', (61, 42, 29), (30, 2, 0))
def shut_gate_front(g, p):
    """A gatehouse with two round towers and a gate as high as a house. One goes in by the small door in the middle of it."""
    c, G = 30, 2; stone = mix(('stone_bricks', 6), ('cracked_stone_bricks', 2), ('mossy_stone_bricks', 2)) if not p.dream else 'candlewax_stone'; g.where(0, G, 0, 60, G, 28, lambda X, Y, Z: ((X - c) / 30.) ** 2 + (Z / 28.) ** 2 < 1 + value_noise(X, Z, 5, 3) * .08, p.way); g.box(3, 0, 0, 57, G - 1, 18, 'dirt')
    for x in (c - 13, c + 13): g.cyl(x, 0, 6, 6, 26, stone); g.cyl(x, 26, 6, 7, 2, p.brick); [g.set(round(x + 7 * cos(a * pi / 6)), 28, round(6 + 7 * sin(a * pi / 6)), p.brick) for a in range(0, 12, 2)]; g.cone(x, 28, 6, 6, 12, p.roof, 0); [g.box(x, y, 12, x, y + 2, 12, 'nightlight') for y in (8, 16)]; g.box(x - 1, 14, 13, x + 1, 24, 13, 'red_wool'); g.set(x, 13, 13, 'red_wool')
    g.box(c - 7, G + 1, 2, c + 7, 24, 5, stone); g.battlement(c - 7, 25, 2, c + 7, 5, 'stone_bricks' if not p.dream else 'candlewax_stone'); g.where(c - 5, G + 1, 4, c + 5, 19, 5, lambda X, Y, Z: Y - G < 11 + np.sqrt(np.maximum(0, 36 - (X - c) ** 2)), 'air'); g.where(c - 5, G + 1, 3, c + 5, 19, 3, lambda X, Y, Z: Y - G < 11 + np.sqrt(np.maximum(0, 36 - (X - c) ** 2)), 'dark_oak_planks' if not p.dream else 'pink_wool')
    for y in (6, 11, 15): g.box(c - 5, y + 1, 4, c + 5, y + 1, 4, 'iron_bars' if not p.dream else 'gold_block')
    g.box(c - 1, G + 1, 0, c + 1, G + 3, 5, 'air'); g.box(c - 2, G + 1, 0, c - 2, G + 4, 4, 'polished_basalt[axis=y]' if not p.dream else p.frame + '[axis=y]'); g.box(c + 2, G + 1, 0, c + 2, G + 4, 4, 'polished_basalt[axis=y]' if not p.dream else p.frame + '[axis=y]'); g.box(c - 1, G + 4, 0, c + 1, G + 4, 4, 'polished_basalt[axis=x]' if not p.dream else p.frame + '[axis=x]'); g.set(c, G + 4, 5, 'watch_bell[facing=south]')
    for x in (c - 5, c + 5): g.set(x, G + 1, 8, 'standing_candle'); g.lamp_post(x, G, 15, 4, f'{p.wood}_fence', 'lantern', 'west' if x > c else 'east')
    if p.dream: tea(g, p, c - 12, G + 1, 16, 5)
    else: [sleeper(g, x, G + 1, 17, 'north', 'rumpled') for x in (c - 14, c - 11)]
    g.box(c + 8, G, 14, c + 16, G, 22, p.base); g.mark('waystation', c + 12, G + 1, 18); g.mark('door', c, G + 1, 0)


dungeon('mill', rooms=(9, 11), floors=(3, 3), depth=0, outside='mill_front', roof='mill_roof', zones=['mill_meadows'], wall='whitewashed_board', stairs='stone_bricks', boss='commodores_pike', gate='mill_sluice')
dungeon('belfry', rooms=(8, 9), floors=(4, 4), depth=0, outside='belfry_front', roof='belfry_roof', zones=['clock_hills'], wall='stone_bricks', stairs='stone_bricks', boss='knocker_up')
dungeon('shut_gate', rooms=(8, 11), floors=(1, 2), depth=0, outside='shut_gate_front', roof='shut_gate_roof', zones=['pale_wood'], wall='stone_bricks', stairs='stone_bricks', boss='long_queue')
