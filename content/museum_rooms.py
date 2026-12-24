"""The three dungeons of the Clock Museum, room by room: the Storehouse, the Drowned Lighthouse, the Shuttered Gallery."""
import math
import numpy as np
from wk import *
from rooms import *

rnd = lambda X, Y, Z: np.abs(np.sin(X * 12.9898 + Y * 78.233 + Z * 37.719) * 43758.5453) % 1
CORNERS = ((3, 3), (11, 3), (3, 11), (11, 11))


def cells(g): X, _, Z = g.size; return [(x, z) for x in range(0, X, 15) for z in range(0, Z, 15)]


def sides(g):
    """Every 15 blocks of outer wall: a function (u, y, k) -> cell, u along the wall, k blocks into the room."""
    X, _, Z = g.size
    for x in range(0, X, 15): yield (lambda u, y, k, x=x: (x + u, y, k)); yield (lambda u, y, k, x=x: (x + u, y, Z - 1 - k))
    for z in range(0, Z, 15): yield (lambda u, y, k, z=z: (k, y, z + u)); yield (lambda u, y, k, z=z: (X - 1 - k, y, z + u))


def wall_box(g, s, u0, y0, u1, y1, m, k=0): a, b = s(u0, y0, k), s(u1, y1, k); g.box(*map(min, a, b), *map(max, a, b), m)


def shell(g, wall, floor, post, frame, y1=7, glass=None, up=False):
    """Floor, closed walls, posts, and a frame around every place where a door may come."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, floor); g.walls(0, 1, 0, X - 1, y1, Z - 1, wall)
    for s in sides(g):
        for u in (0, 14): wall_box(g, s, u, 1, u, y1, post)
        for f in ((0, 8) if up else (0,)): wall_box(g, s, 5, f + 1, 9, f + 4, frame); wall_box(g, s, 6, f + 1, 8, f + 3, wall)
        if glass:
            for f in range(0, y1 - 6, 8):
                for u in (2, 11): wall_box(g, s, u, f + 3, u + 1, f + 5, glass)


def beams(g, m, y=7, lamp='lantern[hanging=true]', at=(4, 10), every=1, drop=0):
    """Beams under the ceiling, lamps below them."""
    X, _, Z = g.size
    for x, z in cells(g):
        for a in at: g.box(x, y, z + a, x + 14, y, z + a, f'{m}[axis=x]')
        for i, (a, b) in enumerate((a, b) for b in at for a in (4, 10)):
            if i % every == 0:
                for d in range(drop): g.set(x + a, y - 1 - d, z + b, 'chain')
                g.set(x + a, y - 1 - drop, z + b, lamp)


def heap(g, x, y, z, w, d, h, m, seed=0):
    """Stacked things, each column its own height."""
    g.where(x, y, z, x + w - 1, y + h - 1, z + d - 1, lambda X, Y, Z: Y - y < 1 + np.floor(rnd(X, 3 + seed, Z) * h), m)


# ======================================================================================================================
# The Storehouse: brick halls full of crates and old clocks.
# ======================================================================================================================
CRATE = 'packing_crate'
BOXES = mix((CRATE, 6), ('barrel[facing=up]', 1), ('spruce_planks', 1))
def barn(g, y1=7, up=False, every=2, light=True):
    shell(g, mix(('bricks', 7), ('mud_bricks', 1)), mix(('spruce_planks', 6), ('stripped_spruce_log[axis=x]', 1)), 'dark_oak_log', 'dark_oak_planks', y1, 'skylight', up)
    if light: beams(g, 'dark_oak_log', y1, every=every)
def tall_clock(g, x, z, h=3): g.box(x, 1, z, x, h - 1, z, 'dark_oak_planks'); g.set(x, h, z, 'old_clock'); g.set(x, h + 1, z, 'dark_oak_slab[type=bottom]')
def dial(g, x, y, z, r, a, b, axis='z', into=1):
    """A clock face on a wall, its hands one block in front of it."""
    P = (lambda u, v, k: (x + u, y + v, z + k)) if axis == 'z' else (lambda u, v, k: (x + k, y + v, z + u)); n = range(-r - 1, r + 2)
    for u in n:
        for v in n:
            q = math.hypot(u, v)
            if q <= r + .3: g.set(*P(u, v, 0), 'brass' if q > r - .7 else 'gallery_lamp' if u * v == 0 and q > r - 1.7 else 'marble')
    for w, l in ((a, .75), (b, .45)): g.line(P(0, 0, into), P(round(r * l * math.sin(w)), round(r * l * math.cos(w)), into), 'black_concrete')
def rack(g, x0, z0, x1, z1, levels=(3, 6), seed=0):
    """Shelves with crates on them. One walks under the first board."""
    for y in levels:
        g.box(x0, y, z0, x1, y, z1, 'spruce_slab[type=top]'); g.where(x0, y + 1, z0, x1, y + 1, z1, lambda X, Y, Z: rnd(X, y + seed, Z) > .35, BOXES)
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, 1, z, x, levels[-1], z, 'dark_oak_fence')


@room('stores', 'gate_hall', kind='entrance')
def f(g):
    barn(g, every=1); g.box(10, 1, 3, 12, 1, 3, 'dark_oak_planks'); g.set(10, 2, 3, 'bell[attachment=floor]'); g.set(12, 2, 3, 'lantern'); g.box(12, 1, 1, 13, 3, 1, 'card_drawers')
    heap(g, 2, 1, 2, 3, 3, 3, BOXES); g.box(2, 1, 11, 4, 1, 12, 'spruce_slab[type=top]'); g.box(2, 2, 11, 3, 3, 12, CRATE); tall_clock(g, 12, 12)

@room('stores', 'crate_alleys', cells=(2, 1))
def f(g):
    barn(g)
    for i, x in enumerate((3, 10, 18, 25)):
        for z in (3, 10): h = 2 + (i * 3 + z) % 3; g.box(x, 1, z, x + 1, h, z + 1, CRATE); g.set(x, h + 1, z, CRATE); g.set(x + (2 if i % 2 else -1), 1, z + 1, 'barrel[facing=up]')
    for x, z in ((14, 4), (15, 10)): g.box(x, 1, z, x, 3, z, CRATE)
    for p in ((7, 1, 7), (22, 1, 7), (14, 1, 7)): g.mark(*p, 'foe:not_yet')

@room('stores', 'crate_mountain', kind='treasure')
def f(g):
    barn(g, light=False); g.where(3, 1, 3, 11, 4, 11, lambda X, Y, Z: np.maximum(np.abs(X - 7), np.abs(Z - 7)) <= 5 - Y, CRATE)
    for x, y, z in ((4, 2, 4), (10, 2, 10), (6, 4, 9), (9, 3, 6)): g.set(x, y, z, 'barrel[facing=up]')
    for x, z in CORNERS: g.box(x, 7, z, x, 7, z, 'dark_oak_planks'); g.set(x, 6, z, 'lantern[hanging=true]')
    g.box(0, 7, 3, 14, 7, 3, 'dark_oak_log[axis=x]'); g.box(0, 7, 11, 14, 7, 11, 'dark_oak_log[axis=x]'); g.mark(7, 5, 7, 'chest'); g.mark(12, 1, 12, 'chest'); g.mark(2, 1, 7, 'foe:not_yet')

@room('stores', 'ticking_room')
def f(g):
    barn(g, every=3)
    for x, z in ((1, 1), (2, 1), (1, 3), (13, 1), (12, 1), (13, 3), (1, 13), (2, 13), (1, 11), (13, 13), (12, 13), (13, 11)): tall_clock(g, x, z, 3 + (x + z) % 2)
    g.disc(7, 0, 7, 4, 'marble_floor'); g.ring(7, 0, 7, 4, 'brass'); g.box(7, 7, 4, 7, 7, 10, 'dark_oak_log[axis=z]'); g.box(7, 5, 7, 7, 6, 7, 'chain'); g.box(6, 3, 7, 8, 4, 7, 'brass'); g.set(7, 3, 7, 'gilded_panel')
    g.mark(5, 1, 10, 'foe:second_hand'); g.mark(9, 1, 4, 'foe:second_hand')

@room('stores', 'label_office')
def f(g):
    barn(g)
    for z in (4, 7, 10):
        for x in (3, 9): g.box(x, 1, z, x + 2, 2 + (x + z) % 2, z, 'card_drawers'); g.set(x + 1, 3 + (x + z) % 2, z, 'white_carpet')
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)): g.box(x, 1, z, x, 4, z, 'card_drawers')
    for x, z in ((7, 5), (6, 9), (8, 12), (2, 3), (12, 6)): g.set(x, 1, z, 'white_carpet')
    for p in ((7, 1, 5), (7, 1, 9), (4, 1, 12)): g.mark(*p, 'foe:label_moth')

@room('stores', 'falling_crates', cells=(1, 2), kind='trap')
def f(g):
    barn(g)
    for z in (3, 11, 18, 25): rack(g, 1, z, 4, z + 1, (3,), z); rack(g, 10, z, 13, z + 1, (3,), z + 5)
    for z in (4, 9, 14, 19, 24): g.box(6, 0, z, 8, 0, z + 1, 'yellow_terracotta'); g.mark(7, 1, z, 'own:drop'); g.set(7, 7, z, CRATE)
    g.box(12, 1, 14, 13, 1, 15, CRATE); g.mark(2, 1, 14, 'chest'); g.mark(12, 2, 14, 'chest')

@room('stores', 'open_crates', kind='search')
def f(g):
    barn(g)
    for x, z in ((2, 2), (10, 2), (2, 10), (10, 10)): g.walls(x, 1, z, x + 2, 1, z + 2, CRATE); g.set(x + 1, 1, z + 1, 'packing_straw'); g.set(x + (2 if x < 7 else 0), 1, z + 1, 'air')
    g.where(4, 1, 4, 10, 1, 10, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < 2.2, 'packing_straw')
    for p in ((3, 2, 3), (11, 2, 11), (7, 2, 7)): g.set(*p, 'barrel[facing=up]'); g.mark(*p, 'search')
    g.mark(11, 2, 3, 'foe:label_moth')

@room('stores', 'watch_room', kind='rest')
def f(g):
    barn(g, every=1); g.stove(3, 1, 1, 'south', 'bricks', 6); g.table(10, 1, 3, 2, 1, 'spruce'); g.bed(12, 1, 11, 'south', 'red', side=False); g.rug(5, 1, 6, 9, 8, 'red'); g.shelf(3, 1, 13, 3, 3, 'north'); g.mark(1, 1, 11, 'chest'); g.set(12, 1, 10, 'barrel[facing=up]'); g.set(12, 2, 10, 'lantern')

@room('stores', 'great_racks', cells=(2, 1), kind='treasure', tall=True)
def f(g):
    barn(g, 15); W = 'spruce_planks'
    g.box(7, 4, 5, 25, 4, 9, W); g.box(18, 8, 5, 25, 8, 9, W)
    for x in (7, 13, 19, 25):
        for z in (5, 9): g.box(x, 1, z, x, 8 if x > 18 else 5, z, 'dark_oak_log')
    g.stairs(3, 1, 7, 4, W, 'east', 3); g.stairs(14, 5, 6, 4, W, 'east', 1); g.stairs(14, 5, 7, 4, W, 'east', 1)
    g.where(8, 5, 5, 25, 6, 5, lambda X, Y, Z: rnd(X, Y, 3) > .4, BOXES); g.where(20, 9, 5, 24, 10, 5, lambda X, Y, Z: rnd(X, Y, 8) > .4, BOXES); g.box(8, 1, 6, 10, 2, 8, CRATE); g.box(21, 1, 6, 24, 3, 6, CRATE)
    for x in range(8, 25, 4): g.set(x, 3, 7, 'lantern[hanging=true]')
    g.mark(24, 9, 7, 'chest'); g.mark(20, 5, 8, 'chest'); g.mark(27, 1, 12, 'chest'); g.mark(16, 1, 12, 'foe:not_yet'); g.mark(10, 1, 3, 'foe:second_hand'); g.mark(20, 9, 8, 'foe:label_moth')

@room('stores', 'straw_store')
def f(g):
    barn(g)
    for x, z, r in ((3, 3, 2.6), (11, 4, 2), (4, 11, 2), (11, 11, 2.8)): g.cone(x, 1, z, r, round(r + 1), 'packing_straw')
    g.box(3, 4, 3, 3, 5, 3, 'marble'); g.set(3, 6, 3, 'empty_plinth'); g.line((11, 3, 11), (12, 5, 12), 'marble'); g.box(11, 1, 4, 11, 4, 4, 'brass'); g.set(7, 1, 7, 'hay_block')
    g.mark(7, 1, 4, 'foe:not_yet'); g.mark(7, 1, 11, 'foe:label_moth'); g.mark(4, 1, 7, 'foe:label_moth')

@room('stores', 'spring_shop', kind='treasure', doors='NES')
def f(g):
    barn(g, every=1)
    for z, r in ((4, 3), (10, 2)): g.ring(1, 4, z, r, 'brass', axis='x'); g.set(1, 4, z, 'gilded_panel')
    g.box(3, 1, 4, 3, 1, 10, 'spruce_slab[type=top]'); g.set(3, 1, 4, 'spruce_planks'); g.set(3, 1, 10, 'spruce_planks'); g.set(3, 2, 5, 'old_clock'); g.set(3, 2, 7, 'lantern'); g.set(3, 2, 9, 'old_clock')
    g.set(12, 1, 2, 'grindstone[face=floor]'); g.set(12, 1, 12, 'smithing_table'); g.set(11, 1, 12, 'crafting_table'); g.mark(2, 1, 12, 'chest'); g.mark(2, 1, 2, 'chest'); g.mark(8, 1, 7, 'foe:second_hand')

@room('stores', 'curtain_store')
def f(g):
    barn(g)
    for i, z in enumerate((3, 6, 9, 12)):
        g.box(1, 6, z, 13, 6, z, 'dark_oak_log[axis=x]'); g.where(2, 2 + i % 2, z, 12, 5, z, lambda X, Y, Z: (X + i) % 4 != 3, 'red_wool')
    for x, z in ((1, 1), (13, 13)): g.box(x, 1, z, x, 3, z, 'red_wool')
    g.box(11, 1, 1, 13, 1, 1, 'red_wool'); g.box(1, 1, 13, 3, 1, 13, 'red_wool'); g.mark(7, 1, 5, 'foe:second_hand'); g.mark(4, 1, 8, 'foe:label_moth'); g.mark(10, 1, 10, 'foe:label_moth')

@room('stores', 'crate_stairs', kind='stair')
def f(g):
    barn(g, 15, True); W = 'spruce_planks'; g.box(1, 8, 1, 13, 8, 13, W); g.box(3, 8, 6, 10, 8, 8, 'air'); g.stairs(3, 1, 7, 8, W, 'east', 3)
    g.rail(2, 8, 5, 11, 9, 9, 'dark_oak_fence'); g.box(2, 1, 2, 3, 2, 3, CRATE); g.box(11, 1, 11, 12, 3, 12, CRATE); g.box(11, 9, 2, 12, 10, 3, CRATE); tall_clock(g, 12, 2)
    for x, z in ((3, 11), (11, 3)): g.set(x, 7, z, 'lantern[hanging=true]')

@room('stores', 'clock_hall', cells=(2, 2), kind='miniboss', tall=True)
def f(g):
    """At the back: all the clocks nobody wanted, and one that got up."""
    barn(g, 15, every=3); g.disc(15, 0, 15, 13, 'marble_floor'); g.ring(15, 0, 15, 13, 'brass'); g.ring(15, 0, 15, 7, 'brass')
    for k in range(12): a = math.radians(k * 30); g.line((15 + 9 * math.sin(a), 0, 15 - 9 * math.cos(a)), (15 + 11.5 * math.sin(a), 0, 15 - 11.5 * math.cos(a)), 'gilded_panel' if k % 3 == 0 else 'brass')
    for u, r, y, a in ((7, 4, 9, 1), (15, 2, 12, 4), (22, 4, 9, 2.5)):
        dial(g, u, y, 1, r, a, a * 2.3); dial(g, u, y, 28, r, a + 1, a * 1.7, into=-1); dial(g, 1, y, u, r, a + 2, a * 1.3, 'x'); dial(g, 28, y, u, r, a + 3, a * 2, 'x', -1)
    for x, z in ((2, 2), (4, 2), (2, 4), (27, 2), (25, 2), (27, 4), (2, 27), (4, 27), (2, 25), (27, 27), (25, 27), (27, 25)): tall_clock(g, x, z, 3 + (x * z) % 3)
    for x, z in ((8, 8), (21, 8), (8, 21), (21, 21)): g.box(x, 1, z, x, 15, z, 'dark_oak_log'); g.set(x, 5, z + 1, 'lantern'); g.set(x, 4, z + 1, 'dark_oak_slab[type=top]')
    g.mark(15, 1, 13, 'miniboss')

@prefab('stores_roof', (15, 8, 15), base=(7, 0, 7))
def f(g):
    g.box(0, 0, 0, 14, 0, 14, 'dark_oak_planks')
    for z in range(15): h = 1 + min(z, 14 - z) // 2 * 1; g.box(0, 1, z, 14, h, z, 'bricks'); g.box(1, 1, z, 13, h, z, 'air') if h > 1 else None; g.box(0, h, z, 14, h, z, 'waxed_oxidized_cut_copper'); z in (4, 5) and g.box(3, h, z, 11, h, z, 'skylight')

@prefab('stores_gate', (31, 32, 23), base=(14, 0, 0))
def f(g):
    """The loading gate, with a clock tower over it that one sees from the other end of the yards."""
    B = mix(('bricks', 7), ('mud_bricks', 1)); g.box(4, 0, 0, 24, 0, 12, 'spruce_planks')
    g.box(9, 1, 0, 19, 24, 6, B); g.box(10, 7, 1, 18, 23, 5, 'air'); g.box(12, 1, 0, 16, 5, 6, 'air')
    for x in (9, 19):
        for z in (0, 6): g.box(x, 1, z, x, 25, z, 'dark_oak_log')
    g.box(9, 6, 0, 19, 6, 6, 'dark_oak_planks'); g.box(9, 24, 0, 19, 24, 6, 'dark_oak_planks'); g.pyramid(14, 25, 3, 6, 6, 'waxed_oxidized_cut_copper'); g.set(14, 31, 3, 'gallery_lamp')
    dial(g, 14, 16, 6, 5, 4.7, 5.5); g.box(9, 11, 6, 19, 11, 6, 'brass')
    g.box(7, 7, 7, 21, 7, 11, 'dark_oak_slab[type=bottom]'); [(g.box(x, 1, 11, x, 6, 11, 'dark_oak_fence'), g.set(x, 6, 10, 'lantern[hanging=true]')) for x in (8, 20)]
    heap(g, 4, 1, 4, 4, 4, 5, BOXES, 1); heap(g, 21, 1, 2, 4, 5, 4, BOXES, 2); g.box(24, 1, 10, 24, 9, 10, 'yellow_concrete'); g.box(20, 9, 10, 27, 9, 10, 'yellow_concrete'); g.box(20, 6, 10, 20, 8, 10, 'chain'); g.set(20, 5, 10, CRATE)
    g.box(9, 0, 13, 19, 0, 22, 'packing_straw'); g.box(20, 0, 13, 30, 0, 22, 'spruce_planks'); g.mark(14, 1, 0, 'door'); g.mark(25, 1, 18, 'waystation')

dungeon('stores', rooms=(9, 12), floors=(1, 2), depth=0, outside='stores_gate', roof='stores_roof', zones=['yards'], wall='bricks', stairs='bricks', boss='quarter_to')


# ======================================================================================================================
# The Drowned Lighthouse: a tower, striped outside, and what the sea left on every floor.
# ======================================================================================================================
STRIPE = lambda x, y, z: 'red_terracotta' if y % 8 < 3 else 'white_concrete'
DECK = mix(('stone_bricks', 6), ('prismarine_bricks', 2), ('mossy_stone_bricks', 1))
CORAL = ('dead_tube_coral_block', 'dead_horn_coral_block', 'dead_bubble_coral_block', 'dead_fire_coral_block')
def deck(g, y1=7, up=False, every=2, light=True, floor=DECK, glass='yellow_stained_glass'):
    shell(g, STRIPE, floor, STRIPE, STRIPE, y1, glass, up)
    if light: beams(g, 'stripped_spruce_log', y1, every=every)
def coral(g, x, z, h, i=0): g.line((x, 1, z), (x + (i % 3) - 1, h, z + (i % 2)), CORAL[i % 4]); g.set(x, 1, z, CORAL[(i + 1) % 4])
def posts(g, x0, z0, x1, z1, h=3):
    """Two posts, a rope between them. Some of these ropes bite."""
    for x, z in ((x0, z0), (x1, z1)): g.box(x, 1, z, x, h, z, 'stripped_oak_log')
    g.box(min(x0, x1) + (x0 != x1), h, min(z0, z1) + (z0 != z1), max(x0, x1) - (x0 != x1), h, max(z0, z1) - (z0 != z1), 'red_wool')
def rowing(g, x, y, z, m='spruce_planks'):
    """A boat, nine long, lying along x."""
    g.box(x, y, z, x + 8, y, z + 2, m); g.box(x + 1, y + 1, z - 1, x + 7, y + 1, z + 3, m); g.box(x + 1, y + 1, z, x + 7, y + 1, z + 2, 'air'); g.set(x, y + 1, z + 1, m); g.set(x + 8, y + 1, z + 1, m); g.box(x + 4, y + 1, z, x + 4, y + 1, z + 2, m)


@room('lighthouse', 'sea_door', kind='entrance')
def f(g):
    deck(g, every=1, floor=mix(('dry_sand', 4), ('stone_bricks', 3), ('gravel', 1)))
    for i, (x, z) in enumerate(((2, 2), (12, 3), (3, 12))): coral(g, x, z, 3 + i % 2, i)
    g.box(11, 1, 11, 12, 1, 12, 'barrel[facing=up]'); g.set(11, 2, 11, 'barrel[facing=up]'); g.set(12, 1, 10, 'lantern'); [g.set(x, 1, z, 'standing_kelp') for x, z in ((3, 3), (12, 2), (2, 11), (4, 4)) if g.get(x, 0, z).endswith('dry_sand')]
    for x, z in ((4, 1), (10, 13)): g.ring(x if x == 4 else 11, 5, z, 1, mix(('red_wool', 1), ('white_wool', 1)), axis='z')

@room('lighthouse', 'net_store')
def f(g):
    deck(g); posts(g, 4, 4, 10, 4); posts(g, 4, 10, 10, 10); posts(g, 3, 6, 3, 9, 4)
    for x, z in ((2, 2), (3, 2), (2, 3), (11, 12), (12, 11), (12, 12), (12, 2), (2, 12)): g.box(x, 6, z, x, 7, z, 'cobweb'); g.set(x, 1, z, 'barrel[facing=up]')
    g.box(11, 2, 12, 12, 2, 12, 'dried_kelp_block'); g.box(12, 1, 3, 12, 2, 3, 'dried_kelp_block'); g.mark(7, 1, 5, 'foe:rope_adder'); g.mark(7, 1, 11, 'foe:rope_adder')

@room('lighthouse', 'bird_nests')
def f(g):
    deck(g)
    for i, (x, z) in enumerate(((3, 3), (11, 11), (11, 3), (3, 11))):
        g.box(x, 1, z, x, 1 + i % 2, z, 'stripped_spruce_log'); y = 2 + i % 2; g.disc(x, y, z, 1.5, 'hay_block'); g.ring(x, y + 1, z, 2, 'hay_block'); g.set(x, y + 1, z, 'white_concrete_powder' if i % 2 else 'bone_block')
    for x, z in ((6, 6), (10, 7), (8, 9), (7, 4), (4, 8)): g.set(x, 1, z, 'white_carpet')
    g.mark(7, 1, 5, 'foe:early_bird'); g.mark(7, 1, 10, 'foe:early_bird')

@room('lighthouse', 'oil_room', kind='treasure')
def f(g):
    deck(g, every=1)
    for x, z in CORNERS: g.box(x - 1, 1, z, x + 1, 1, z, 'barrel[facing=south]'); g.set(x, 2, z, 'barrel[facing=south]'); g.set(x, 1, z + (1 if z < 7 else -1), 'cauldron')
    g.set(7, 1, 7, 'lantern'); g.mark(1, 1, 1, 'chest'); g.mark(13, 1, 13, 'chest'); g.mark(4, 1, 7, 'foe:rope_adder')

@room('lighthouse', 'bunk_room', kind='rest')
def f(g):
    deck(g, every=1); g.bed(2, 1, 2, 'east', 'blue', side=False); g.bed(2, 1, 12, 'east', 'white', side=False); g.stove(11, 1, 1, 'south', 'bricks', 6); g.table(10, 1, 11, 2, 1, 'spruce'); g.rug(5, 1, 6, 9, 8, 'blue'); g.box(1, 1, 3, 1, 1, 4, 'barrel[facing=up]'); g.set(1, 2, 3, 'lantern'); g.mark(1, 1, 10, 'chest')

@room('lighthouse', 'lens_shop', kind='treasure')
def f(g):
    deck(g)
    for x, z in ((4, 4), (10, 10)): g.where(x - 3, 1, z, x + 3, 6, z, lambda X, Y, Z: np.hypot(X - x, Y - 3) <= 2.3, 'skylight'); g.where(x - 3, 1, z, x + 3, 6, z, lambda X, Y, Z: np.abs(np.hypot(X - x, Y - 3) - 2.3) < .55, 'brass'); g.box(x - 1, 1, z, x + 1, 1, z, 'brass')
    g.box(11, 1, 3, 12, 1, 3, 'spruce_planks'); g.set(11, 2, 3, 'lantern'); g.set(12, 2, 3, 'skylight'); g.mark(4, 1, 2, 'chest'); g.mark(11, 1, 12, 'chest'); g.mark(3, 1, 11, 'chest'); g.mark(7, 1, 7, 'foe:rope_adder')

@room('lighthouse', 'coral_room')
def f(g):
    deck(g, light=False, floor=mix(('dry_sand', 5), ('dead_brain_coral_block', 2), ('stone_bricks', 2)))
    for i, (x, z, h) in enumerate(((2, 2, 5), (4, 3, 3), (12, 2, 4), (11, 4, 2), (2, 12, 3), (4, 11, 5), (12, 12, 6), (10, 11, 3), (4, 7, 2), (10, 7, 3))): coral(g, x, z, h, i)
    for x, z in ((3, 2), (12, 3), (2, 11), (11, 12)): g.set(x, 1, z, 'sea_lantern')
    g.mark(7, 1, 5, 'foe:rope_adder'); g.mark(7, 1, 10, 'foe:early_bird')

@room('lighthouse', 'chart_room', kind='search')
def f(g):
    deck(g, every=1); g.shelf(3, 1, 1, 3, 4, 'south'); g.shelf(11, 1, 1, 3, 4, 'south'); g.box(5, 1, 6, 9, 1, 8, 'spruce_planks'); g.box(5, 2, 6, 9, 2, 8, 'light_blue_carpet'); g.box(6, 2, 7, 7, 2, 7, 'lime_carpet'); g.set(9, 2, 6, 'lantern')
    g.sphere(3, 3, 11, 1.3, mix(('blue_concrete', 2), ('green_concrete', 1))); g.set(3, 1, 11, 'brass'); g.set(12, 1, 12, 'cartography_table'); g.set(11, 1, 12, 'barrel[facing=up]'); g.mark(11, 1, 12, 'search'); g.set(1, 1, 3, 'barrel[facing=up]'); g.mark(1, 1, 3, 'search'); g.mark(10, 1, 10, 'foe:rope_adder')

@room('lighthouse', 'boat_room')
def f(g):
    deck(g); rowing(g, 3, 1, 6); g.box(7, 2, 7, 7, 6, 7, 'stripped_spruce_log'); g.where(8, 3, 7, 11, 6, 7, lambda X, Y, Z: X - 7 <= 7 - Y, 'orange_wool')
    g.box(2, 1, 12, 5, 1, 12, 'spruce_planks'); g.box(2, 2, 12, 4, 2, 12, 'spruce_slab[type=bottom]'); g.crates(11, 1, 3, 4); posts(g, 9, 12, 12, 12)
    g.mark(4, 1, 4, 'foe:rope_adder'); g.mark(10, 1, 11, 'foe:rope_adder')

@room('lighthouse', 'anchor_room', kind='trap')
def f(g):
    deck(g)
    for x, z in ((4, 4), (10, 4), (4, 10), (10, 10), (7, 7)): g.disc(x, 0, z, 1, 'yellow_terracotta'); g.mark(x, 1, z, 'own:drop'); g.box(x, 6, z, x, 7, z, 'iron_block'); g.box(x - 1, 6, z, x + 1, 6, z, 'iron_block')
    g.mark(1, 1, 13, 'chest'); g.mark(13, 1, 1, 'chest')

@room('lighthouse', 'flag_room')
def f(g):
    deck(g); c = ('red', 'yellow', 'blue', 'white', 'green', 'orange')
    for i, z in enumerate((3, 5, 9, 11)):
        g.box(1, 6, z, 13, 6, z, 'oak_fence')
        for x in range(2 + i % 2, 13, 3): g.box(x, 4, z, x + 1, 5, z, f'{c[(x + i) % 6]}_wool')
    g.box(2, 1, 11, 4, 1, 12, 'spruce_planks'); g.box(2, 2, 12, 4, 2, 12, 'red_wool'); g.box(11, 1, 2, 12, 1, 3, 'barrel[facing=up]'); g.mark(7, 1, 4, 'foe:early_bird'); g.mark(8, 1, 10, 'foe:early_bird')

def light_stair(g, way):
    """A round stair without a rail, and in its middle the light that throws people off it."""
    deck(g, 15, True, light=False); W = 'spruce_planks'; g.where(1, 8, 1, 13, 8, 13, lambda X, Y, Z: True, W)
    for x in range(1, 14):
        for z in range(1, 14):
            r = math.hypot(x - 7, z - 7); i = int((math.degrees(math.atan2((x - 7) * way, z - 7)) + 20) % 360 / 17.5)
            if r < 1.5: g.box(x, 8, z, x, 8, z, 'air'); continue
            if r > 4.7 or i > 15: continue
            g.set(x, 8, z, 'air'); g.set(x, 1 + i // 2, z, f'prismarine_brick_slab[type={"top" if i % 2 else "bottom"}]')
    g.box(7, 1, 7, 7, 14, 7, 'brass'); [g.box(7, y, 7, 7, y + 1, 7, 'gallery_lamp') for y in (3, 6, 11)]; g.mark(7, 1, 7, 'own:beam')
    for x, z in ((1, 1), (13, 13), (1, 13), (13, 1)): g.set(x, 1, z, 'sea_lantern'); g.set(x, 9, z, 'lantern')
@room('lighthouse', 'light_stairs', kind='stair')
def f(g): light_stair(g, 1); coral(g, 2, 3, 4, 1); coral(g, 12, 11, 3, 2)
@room('lighthouse', 'store_stairs', kind='stair')
def f(g): light_stair(g, -1); g.box(12, 1, 2, 13, 2, 3, 'barrel[facing=up]'); g.box(1, 1, 11, 2, 1, 12, 'barrel[facing=up]'); g.box(1, 9, 11, 2, 10, 12, 'dried_kelp_block')

@room('lighthouse', 'lamp_room', cells=(2, 2), kind='miniboss', tall=True)
def f(g):
    """Glass on all sides and the big lamp in the middle. He never leaves it."""
    deck(g, 15, light=False, glass=None); c = 15
    for s in sides(g): wall_box(g, s, 1, 6, 13, 13, 'skylight'); [wall_box(g, s, u, 6, u, 13, 'brass') for u in (4, 10)]; wall_box(g, s, 1, 14, 13, 15, 'red_terracotta')
    g.disc(c, 0, c, 13, 'stone_bricks'); g.ring(c, 0, c, 13, 'brass'); g.ring(c, 0, c, 9, 'brass'); g.ring(c, 0, c, 5, 'brass')
    g.cyl(c, 1, c, 1.5, 6, 'plinth_stone'); g.sphere(c, 10, c, 3, 'gallery_lamp'); [g.ring(c, y, c, 4, 'brass') for y in (7, 13)]; g.box(c, 13, c, c, 15, c, 'brass'); g.box(1, 15, c, 28, 15, c, 'stripped_spruce_log[axis=x]'); g.box(c, 15, 1, c, 15, 28, 'stripped_spruce_log[axis=z]')
    for x, z in ((2, 2), (27, 2), (2, 27), (27, 27)): g.set(x, 1, z, 'gallery_lamp'); g.box(x - 1 if x > 9 else x + 1, 1, z, x - 1 if x > 9 else x + 1, 2, z, 'barrel[facing=up]')
    g.mark(c, 1, 9, 'miniboss'); [g.mark(c + a, 1, c + b, 'own:lamp') for a in (-5, 5) for b in (-5, 5)]

@prefab('lighthouse_roof', (15, 8, 15), base=(7, 0, 7))
def f(g): g.box(0, 0, 0, 14, 0, 14, 'plinth_stone'); g.pyramid(7, 1, 7, 7, 6, 'red_terracotta'); g.set(7, 6, 7, 'gallery_lamp'); g.set(7, 7, 7, 'lightning_rod')

@prefab('lighthouse_rocks', (45, 24, 38), base=(22, 0, 0))
def f(g):
    """Rocks, a jetty to the door, and boats that still hang where the water was."""
    rock = mix(('stone', 4), ('andesite', 3), ('dead_brain_coral_block', 1), ('tuff', 1))
    for x, z, h in ((5, 5, 13), (39, 6, 17), (12, 16, 6), (33, 18, 8), (3, 19, 9), (42, 20, 5)): g.where(x - 7, 0, z - 7, x + 7, h, z + 7, lambda X, Y, Z: (np.hypot(X - x, Z - z) < (h - Y) * .32 + 1.3 + np.sin(Y * 1.3 + x) * .7) & (np.abs(X - 22) > 5), rock)
    g.box(20, 0, 0, 24, 0, 37, 'spruce_planks'); [(g.box(x, 1, z, x, 4, z, 'stripped_spruce_log'), g.set(x, 5, z, 'gallery_lamp')) for x in (19, 25) for z in (3, 12, 21)]
    for x, y, z, m in ((3, 13, 9, 'blue_terracotta'), (33, 17, 3, 'red_terracotta')): rowing(g, x, y, z, m); g.box(x + 4, y + 2, z + 1, x + 4, y + 5, z + 1, 'stripped_spruce_log'); g.box(x + 5, y + 3, z + 1, x + 7, y + 4, z + 1, 'white_wool'); g.box(x + 4, 1, z + 1, x + 4, y - 1, z + 1, 'chain'); g.set(x + 4, 0, z + 1, 'iron_block')
    for i, (x, z) in enumerate(((16, 8), (28, 9), (15, 20), (29, 23), (9, 23), (36, 12))): coral(g, x, z, 3 + i % 3, i)
    rowing(g, 27, 1, 15); g.box(26, 0, 27, 36, 0, 37, 'sandstone'); g.mark(22, 1, 0, 'door'); g.mark(31, 1, 32, 'waystation')

dungeon('lighthouse', rooms=(8, 8), floors=(5, 5), depth=0, outside='lighthouse_rocks', roof='lighthouse_roof', zones=['dry_sea'], wall='white_concrete', stairs='stone_bricks', boss='light_man')


# ======================================================================================================================
# The Shuttered Gallery: green walls, golden frames, steel shutters.
# ======================================================================================================================
GREENS = lambda x, y, z: 'plinth_stone' if y % 8 < 2 else 'brass' if y % 8 == 6 else 'gallery_panel'
DYE = dict(b='light_blue', B='blue', g='green', G='lime', y='yellow', o='orange', r='red', w='white', k='black', n='brown', p='pink', s='gray', u='purple')
PICS = dict(sun='bbbyybbb bbyyyybb oyyyyyyo ggggGggg', boat='bbbwbbbb bbbwwbbb bnnnnnnb BBBBBBBB', cat='rrrrkrkr rkrrkkkr rkkkkkrr rrkrkrrr', apple='wwwwgwww wwrrnrww wwrrrrww nnnrrnnn', hill='bbbbwbbb bwbwwwbb bssssssb ssssssss',
            house='bbbrrbbb bbrrrrbb bbwkwwbb ggggnggg', moon='kkkkwkkk kwkyykkk kkkyykkw uukkkkuu', flower='wwwpwwww wwpypwww wwwpwgww wwwggwww')
def pic(g, s, u, y, name):
    """A picture of eight by four in a golden frame, one block in front of the wall."""
    rows = PICS[name].split(); wall_box(g, s, u - 1, y - 1, u + 8, y + 4, 'gilded_panel', 1)
    for j, row in enumerate(rows):
        for i, c in enumerate(row): g.set(*s(u + i, y + 3 - j, 1), f'{DYE[c]}_concrete')
def pic_at(g, x, y, z, name): pic(g, lambda u, v, k: (x + u, v, z), 0, y, name)
def hall(g, y1=7, up=False, runner=None):
    X, _, Z = g.size; shell(g, GREENS, 'parquet', 'plinth_stone', 'gilded_panel', y1, 'shutter', up); g.box(1, y1, 1, X - 2, y1, Z - 2, 'marble')
    for x, z in cells(g):
        for a, b in CORNERS: g.set(x + a, y1, z + b, 'gallery_lamp')
        g.set(x + 7, y1, z + 7, 'gallery_lamp')
    if runner == 'x': g.box(1, 0, 5, X - 2, 0, 9, 'gilded_panel'); g.box(1, 0, 6, X - 2, 0, 8, 'red_wool')
    if runner == 'z': g.box(5, 0, 1, 9, 0, Z - 2, 'gilded_panel'); g.box(6, 0, 1, 8, 0, Z - 2, 'red_wool')
def knight(g, x, z, facing=1):
    """A suit of armor on a stand. This one is only for looking at."""
    g.set(x, 1, z, 'plinth_stone'); g.box(x, 2, z, x, 3, z, 'iron_block'); g.set(x, 4, z, 'polished_andesite'); g.set(x, 5, z, 'red_carpet'); g.set(x + facing, 1, z, 'plinth_stone'); g.box(x + facing, 2, z, x + facing, 4, z, 'lightning_rod')
def seat(g, x, z): g.box(x, 1, z, x + 2, 1, z, 'dark_oak_slab[type=bottom]')


@room('gallery_88', 'ticket_hall', kind='entrance')
def f(g):
    hall(g, runner='z'); g.box(11, 1, 3, 12, 1, 3, 'dark_oak_planks'); g.set(11, 2, 3, 'lantern'); g.box(12, 1, 1, 13, 3, 1, 'card_drawers')
    for x in (4, 10): g.set(x, 1, 10, 'brass_post'); g.set(x, 1, 12, 'brass_post'); g.set(x, 1, 11, 'rope_barrier')
    knight(g, 2, 3); knight(g, 2, 12); g.box(12, 1, 11, 12, 4, 12, 'dark_oak_planks')

@room('gallery_88', 'long_gallery', cells=(3, 1))
def f(g):
    hall(g, runner='x'); S = list(sides(g)); n = list(PICS)
    for i in range(4): s = S[i]; pic(g, s, 11, 2, n[i]) if i < 4 else None                        # both walls of the first two joints
    for x in (13, 29): seat(g, x, 5); seat(g, x, 9)
    knight(g, 3, 3); knight(g, 41, 11, -1); g.mark(10, 1, 7, 'foe:second_hand'); g.mark(22, 1, 7, 'foe:fire_drill'); g.mark(34, 1, 7, 'foe:second_hand'); g.mark(41, 1, 4, 'foe:label_moth')

@room('gallery_88', 'armor_hall', cells=(2, 1))
def f(g):
    hall(g, runner='x')
    for x in (3, 11, 18, 26): knight(g, x, 3, 1 if x < 15 else -1); knight(g, x, 11, 1 if x < 15 else -1)
    g.box(14, 1, 1, 15, 5, 1, 'red_wool'); g.box(14, 1, 13, 15, 5, 13, 'red_wool'); g.mark(8, 1, 7, 'foe:second_hand'); g.mark(21, 1, 7, 'foe:second_hand')

@room('gallery_88', 'statue_court')
def f(g):
    hall(g); g.disc(7, 0, 7, 5, 'marble_floor'); g.ring(7, 0, 7, 5, 'mosaic')
    for i, (x, z) in enumerate(CORNERS): g.box(x - 1, 1, z - 1, x + 1, 1, z + 1, 'plinth_stone'); g.box(x, 2, z, x, 4, z, 'marble'); g.box(x - 1, 4, z, x + 1, 4, z, 'marble'); i != 2 and g.set(x, 5, z, 'smooth_quartz'); g.set(x + (1 if i % 2 else -1), 5, z, 'marble')
    g.mark(7, 1, 7, 'foe:fire_drill'); g.mark(7, 1, 11, 'foe:second_hand')

@room('gallery_88', 'frame_store', kind='treasure')
def f(g):
    hall(g)
    for x, z, w, h in ((2, 3, 3, 5), (2, 11, 3, 4), (10, 11, 3, 5), (10, 3, 3, 4)): g.box(x, 1, z, x + w, h, z, 'gilded_panel'); g.box(x + 1, 2, z, x + w - 1, h - 1, z, 'air')
    g.box(12, 1, 12, 13, 2, 13, 'gold_block'); g.mark(2, 1, 1, 'chest'); g.mark(11, 1, 13, 'chest'); g.mark(12, 1, 1, 'chest'); g.mark(7, 1, 7, 'foe:label_moth'); g.mark(4, 1, 7, 'foe:label_moth')

@room('gallery_88', 'moth_library')
def f(g):
    hall(g)
    for x in (3, 10): [g.box(x, 1, z, x + 1, 4, z + 1, 'bookshelf') for z in (3, 10)]
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)): g.box(x, 1, z, x, 5, z, 'card_drawers')
    g.set(7, 1, 7, 'lectern[facing=south]'); [g.set(x, 1, z, 'white_carpet') for x, z in ((5, 5), (8, 5), (6, 9), (9, 8), (4, 7), (11, 7))]
    for p in ((7, 1, 5), (5, 1, 8), (9, 1, 9), (7, 1, 11)): g.mark(*p, 'foe:label_moth')

@room('gallery_88', 'sword_walk', cells=(2, 1), kind='trap')
def f(g):
    hall(g)
    for x in (5, 9, 13, 17, 21, 25): g.box(x, 0, 4, x, 0, 10, 'red_terracotta'); g.mark(x, 1, 7, 'own:drop'); g.box(x, 5, 7, x, 6, 7, 'iron_block'); g.set(x, 4, 7, 'pointed_dripstone[vertical_direction=down,thickness=tip]')
    for x in (3, 11, 18, 26): knight(g, x, 2); knight(g, x, 12)
    g.mark(14, 1, 13, 'chest'); g.mark(15, 1, 1, 'chest')

@room('gallery_88', 'paint_shop', kind='treasure')
def f(g):
    hall(g); c = ('red', 'blue', 'yellow', 'lime')
    for i, (x, z) in enumerate(((3, 3), (11, 3), (3, 11), (11, 11))): g.set(x, 1, z, 'spruce_fence'); g.box(x - 1, 2, z, x + 1, 4, z, 'white_concrete'); g.set(x, 3, z, f'{c[i]}_concrete'); g.set(x + 1, 4, z, f'{c[(i + 1) % 4]}_concrete'); g.set(x - 1, 2, z, f'{c[(i + 2) % 4]}_concrete')
    for x, z, k in ((5, 6, 'red'), (9, 9, 'blue'), (6, 10, 'yellow'), (10, 6, 'lime')): g.set(x, 1, z, f'{k}_carpet')
    g.set(7, 1, 7, 'crafting_table'); g.set(7, 2, 7, 'flower_pot'); g.mark(2, 1, 1, 'chest'); g.mark(12, 1, 13, 'chest'); g.mark(11, 1, 7, 'foe:second_hand')

@room('gallery_88', 'crown_room', kind='treasure', doors='NS')
def f(g):
    hall(g); g.disc(7, 0, 7, 4, 'marble_floor'); g.box(6, 1, 6, 8, 1, 8, 'plinth_stone'); g.box(6, 2, 6, 8, 4, 8, 'skylight'); g.box(7, 2, 7, 7, 3, 7, 'gold_block'); [pic(g, s, 3, 2, n) for s, n in zip(list(sides(g))[2:], ('apple', 'flower'))]
    for x, z in ((4, 4), (10, 4), (4, 10), (10, 10)): g.set(x, 1, z, 'brass_post')
    g.mark(3, 1, 13, 'chest'); g.mark(11, 1, 1, 'chest'); g.mark(4, 1, 7, 'foe:fire_drill')

@room('gallery_88', 'tea_corner', kind='rest')
def f(g): hall(g); g.stove(3, 1, 1, 'south', 'bricks', 5); g.table(10, 1, 3, 2, 1, 'dark_oak'); g.table(3, 1, 11, 2, 1, 'dark_oak'); g.rug(5, 1, 5, 9, 9, 'green'); g.box(11, 1, 11, 12, 1, 11, 'dark_oak_planks'); g.set(11, 2, 11, 'cake'); g.set(12, 2, 11, 'lantern'); g.mark(13, 1, 13, 'chest')

@room('gallery_88', 'packed_pictures', kind='search')
def f(g):
    hall(g)
    for x, z in ((2, 2), (11, 2), (2, 11)): g.box(x, 1, z, x + 1, 2, z + 1, CRATE); g.box(x + 2, 1, z, x + 2, 3, z + 1, 'gilded_panel')
    g.box(5, 1, 6, 5, 3, 8, 'gilded_panel'); g.box(5, 2, 7, 5, 2, 7, 'orange_concrete')
    for p in ((2, 1, 4), (11, 1, 11), (8, 1, 8)): g.set(*p, 'barrel[facing=up]'); g.mark(*p, 'search')
    g.mark(10, 1, 6, 'foe:label_moth')

@room('gallery_88', 'bone_hall', cells=(2, 2), tall=True)
def f(g):
    """The biggest thing in the gallery, and the oldest."""
    hall(g, 15); g.disc(15, 0, 15, 11, 'marble_floor'); g.ring(15, 0, 15, 11, 'mosaic'); B = 'old_bone'
    for a, b, r in (((5, 5, 15), (10, 8, 15), .5), ((10, 8, 15), (18, 9, 15), .8), ((18, 9, 15), (22, 12, 15), .5), ((2, 4, 14), (5, 5, 15), 0)): g.line(a, b, B, r)
    for x in (11, 13, 15, 17):
        for q in (-1, 1): g.line((x, 8, 15 + q), (x, 6, 15 + 3 * q), B); g.line((x, 6, 15 + 3 * q), (x, 4, 15 + 2 * q), B)
    for x in (10, 18):
        for q in (-1, 1): g.line((x, 7, 15 + 2 * q), (x + 1, 4, 15 + 3 * q), B); g.line((x + 1, 4, 15 + 3 * q), (x, 1, 15 + 3 * q), B)
    g.box(21, 11, 13, 25, 13, 17, 'smooth_quartz'); g.box(22, 10, 14, 26, 10, 16, 'smooth_quartz'); g.box(23, 11, 14, 25, 11, 16, 'air'); [g.set(25, 13, z, 'ochre_froglight') for z in (13, 17)]
    for x, z in ((6, 6), (23, 6), (6, 23), (23, 23)): g.set(x, 1, z, 'brass_post'); g.box(x, 15, z, x, 15, z, 'gallery_lamp')
    g.mark(8, 1, 8, 'foe:second_hand'); g.mark(22, 1, 22, 'foe:second_hand'); g.mark(22, 1, 8, 'foe:fire_drill'); g.mark(8, 1, 22, 'foe:label_moth')

@room('gallery_88', 'mirror_walk', cells=(1, 2))
def f(g):
    hall(g)
    for z, x0, x1 in ((4, 1, 8), (9, 6, 13), (14, 1, 8), (19, 6, 13), (25, 1, 8)): g.box(x0, 1, z, x1, 4, z, 'skylight'); g.box(x0, 5, z, x1, 5, z, 'gilded_panel'); [g.box(x, 1, z, x, 5, z, 'gilded_panel') for x in (x0, x1)]
    for z in (4, 14, 25): g.box(6, 1, z, 8, 5, z, 'air')
    for z in (9, 19): g.box(6, 1, z, 8, 5, z, 'air')
    g.mark(10, 1, 6, 'foe:second_hand'); g.mark(4, 1, 12, 'foe:second_hand'); g.mark(10, 1, 23, 'foe:fire_drill')

@room('gallery_88', 'marble_stairs', kind='stair')
def f(g):
    hall(g, 15, True); g.box(1, 8, 1, 13, 8, 13, 'parquet'); g.box(3, 8, 6, 10, 8, 8, 'air'); g.stairs(3, 1, 7, 8, 'marble', 'east', 3); g.rail(2, 8, 5, 11, 9, 9, 'brass_rail'); knight(g, 2, 2); knight(g, 12, 12, -1); g.box(12, 9, 2, 12, 11, 2, 'marble'); g.set(3, 7, 11, 'gallery_lamp'); g.set(3, 7, 3, 'gallery_lamp'); g.set(12, 1, 3, 'gallery_lamp')

def sitting(g, x, z, f):
    """A stone knight as tall as a house, asleep on his chair. f: 1 looks south, -1 north."""
    S = mix(('polished_andesite', 4), ('stone', 1)); g.box(x - 3, 1, z - f, x + 3, 4, z + f, 'plinth_stone'); g.box(x - 3, 5, z - f, x + 3, 9, z - f, 'plinth_stone'); g.box(x - 2, 5, z, x + 2, 9, z, S); g.box(x - 1, 10, z, x + 1, 12, z, S); g.box(x - 1, 11, z + f, x + 1, 11, z + f, 'black_concrete'); g.box(x, 13, z, x, 13, z, 'red_wool')
    for q in (-2, 2): g.box(x + q, 4, z + f, x + q, 5, z + 2 * f, S); g.box(x + q, 1, z + 2 * f, x + q, 4, z + 2 * f, S)
    g.box(x + 3, 2, z + 2 * f, x + 3, 9, z + 2 * f, 'iron_block'); g.box(x + 2, 7, z + 2 * f, x + 3, 7, z + 2 * f, 'gilded_panel')

@room('gallery_88', 'knights_hall', cells=(2, 2), kind='miniboss', tall=True, doors='S0 S1 E0 E1 W0 W1')
def f(g):
    """Two big ones sleep on their chairs. The small one in the middle does not."""
    hall(g, 15); g.box(4, 0, 8, 25, 0, 21, 'marble_floor'); g.walls(4, 0, 8, 25, 0, 21, 'mosaic'); g.box(13, 0, 4, 16, 0, 26, 'red_wool')
    for x in (11, 19): sitting(g, x, 2, 1)
    g.box(15, 3, 1, 15, 13, 1, 'red_wool'); g.box(4, 3, 1, 6, 13, 1, 'red_wool'); g.box(24, 3, 1, 26, 13, 1, 'red_wool')
    for x in (1, 28):
        for z in (12, 17): g.box(x, 5, z, x, 12, z, 'red_wool')
    for x, z in ((4, 23), (25, 23), (10, 25), (19, 25)): knight(g, x, z)
    g.mark(15, 1, 12, 'miniboss')

@prefab('gallery_88_roof', (15, 9, 15), base=(7, 0, 7))
def f(g):
    g.box(0, 0, 0, 14, 0, 14, 'plinth_stone'); COPPER = 'waxed_oxidized_cut_copper'
    for x in range(15): h = 1 + min(x, 14 - x); m = 'skylight' if h in (4, 5) else COPPER; g.box(x, max(1, h - 1), 0, x, h, 14, m); g.box(x, 1, 0, x, h, 0, 'gallery_panel'); g.box(x, 1, 14, x, h, 14, 'gallery_panel')
    g.box(6, 8, 0, 8, 8, 14, 'snow_block'); g.set(7, 1, 7, 'gallery_lamp')

@prefab('gallery_88_gate', (35, 28, 27), base=(17, 0, 0))
def f(g):
    """Steel shutters between marble columns, and over them a golden picture one sees across the snow."""
    g.box(3, 0, 0, 31, 0, 14, 'plinth_stone'); g.box(4, 1, 0, 30, 9, 3, 'gallery_panel'); g.box(5, 1, 3, 29, 8, 3, 'shutter'); g.box(14, 1, 0, 20, 6, 3, 'gilded_panel'); g.box(15, 1, 0, 19, 5, 3, 'air')
    for x in (4, 10, 24, 30): g.cyl(x, 1, 7, 1, 9, 'marble'); g.cyl(x, 1, 7, 1.6, 1, 'plinth_stone'); g.cyl(x, 9, 7, 1.6, 1, 'plinth_stone')
    g.box(2, 10, 0, 32, 11, 9, 'plinth_stone'); g.box(2, 12, 0, 32, 12, 9, 'snow[layers=3]'); g.box(9, 12, 1, 25, 26, 3, 'gilded_panel')
    art = ('bbbbbrrbbbbbb', 'bbbbrrrbbbbbb', 'bbbbsssssbbbb', 'bbbsssssssbbb', 'bbbsssssssbbb', 'bbbskkkkksbbb', 'bbbsssssssbbb', 'bbbsskskssbbb', 'bbbbsssssbbbb', 'bbbssssssssbb', 'bbssssssssssb')
    for j, row in enumerate(art):
        for i, c in enumerate(row): g.set(11 + i, 24 - j, 3, f'{DYE[c]}_concrete')
    for x in (12, 17, 22): g.set(x, 13, 4, 'gallery_lamp')
    for x in (13, 21): g.lamp_post(x, 1, 12, 4, 'brass_rail', 'lantern', foot='plinth_stone')
    for x in range(4, 31, 3): x not in (16, 19) and g.set(x, 1, 14, 'snow[layers=2]')
    for i in range(1): g.box(12, 0, 15, 22, 0, 15, 'plinth_stone_stairs[facing=north]')
    for x in (13, 21): g.set(x, 9, 6, 'gallery_lamp')
    g.box(14, 0, 16, 20, 0, 26, 'marble_floor'); g.box(22, 0, 16, 32, 0, 26, 'plinth_stone'); g.mark(17, 1, 0, 'door'); g.mark(27, 1, 21, 'waystation')

dungeon('gallery_88', rooms=(9, 12), floors=(1, 2), depth=0, outside='gallery_88_gate', roof='gallery_88_roof', zones=['winter', 'winter_far'], wall='gallery_panel', stairs='marble', boss='exhibit_88')

# The plan says this in words: 4 Broken Clocks in the cabins, gold and potatoes in the chests.
goods('ferry', chests={'minecraft:gold_ingot': 4, 'minecraft:potato': 8}, heaps={'museum:stopped_clock': 4})
