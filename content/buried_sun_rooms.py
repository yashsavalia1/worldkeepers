"""The rooms of the three dungeons: the Royal Mines, the Locked Library, the King's Stair."""
import math
import numpy as np
from wk import *
from rooms import *

BRASS, LAMP = 'brass_plate', 'stoke_lantern'
CORNERS = ((2, 2), (12, 2), (2, 12), (12, 12))


def cells(g): return [(x, z) for x in range(0, g.size[0], 15) for z in range(0, g.size[2], 15)]
def around_(cx, cz, r, n, a0=0.): return [(round(cx + r * math.cos(a0 + i * math.tau / n)), round(cz + r * math.sin(a0 + i * math.tau / n))) for i in range(n)]
def foes(g, *who):
    for n, x, z in who: g.mark(f'foe:{n}', x, 1, z)
def lanes(g, y=1):
    """Frees the way behind every possible door of a round room."""
    X, _, Z = g.size
    for x, z in cells(g):
        g.box(x + 6, y, 1, x + 8, y + 2, 4, 'air'); g.box(x + 6, y, Z - 5, x + 8, y + 2, Z - 2, 'air'); g.box(1, y, z + 6, 4, y + 2, z + 8, 'air'); g.box(X - 5, y, z + 6, X - 2, y + 2, z + 8, 'air')


# === The Royal Mines: black rock, wooden frames, rails, glowing ore ====================================================
ROCK = mix(('slagstone', 7), ('blackstone', 2), ('basalt', 1), ('deepslate', 1))
MUCK = mix(('slagstone', 4), ('gravel', 3), ('ash', 2))
BEAM, PLATE = 'dark_oak_log', 'embersteel_plate'
STONE = mix(('soot_brick', 6), ('slagstone', 2), ('polished_blackstone_bricks', 1))


def drift(g, floor=MUCK, top=7, frames=True, wall=ROCK):
    """A tunnel cut into rock: lumps in the corners, a frame of beams every few steps, a lamp on every frame."""
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, wall, floor=floor)
    for x in (1, X - 2):
        for z in (1, Z - 2): g.sphere(x, 1, z, 2.2, wall); g.sphere(x, top - 1, z, 2.4, wall)
    if not frames: return
    for x, _z in cells(g):
        if _z: continue
        for a in (4, 10):
            g.box(x + a, top - 1, 1, x + a, top - 1, Z - 2, f'{BEAM}[axis=z]')
            for z in (1, Z - 2): g.box(x + a, 1, z, x + a, top - 2, z, BEAM)
    for x, z in cells(g): g.set(x + 4, top - 2, z + 4, LAMP); g.set(x + 10, top - 2, z + 10, LAMP)


def rails(g, x0, z0, x1, z1): g.box(x0, 1, z0, x1, 1, z1, f'rail[shape={"east_west" if z0 == z1 else "north_south"}]')
def lost_cart(g, x, z):
    """One to search, with its coal beside it."""
    g.set(x, 1, z, 'tipped_cart'); g.mark('search', x, 1, z)
def full_cart(g, x, z, m='coal_block'): g.box(x, 1, z, x + 2, 1, z + 1, PLATE); g.walls(x, 2, z, x + 2, 2, z + 1, PLATE); g.box(x + 1, 2, z, x + 1, 2, z + 1, m)
def heap(g, x, z, r=2, m=None): g.cone(x, 1, z, r, r, m or mix(('slagstone', 3), ('gravel', 2), ('coal_ore', 1)))
def vein(g, x, y, z, n=9, r=2.2):
    """Glowing ore in the walls, never in the air."""
    for _ in range(n):
        p = [int(v + g.rng.integers(-2, 3)) for v in (x, y, z)]
        if all(0 <= q < s for q, s in zip(p, g.size)) and p[1] > 0 and g.get(*p) not in (None, 'air') and 'log' not in g.get(*p): g.set(*p, 'embersteel_ore')
def ores(g, *at): [vein(g, *p) for p in at]


@room('mines', 'shaft_foot', kind='entrance')
def shaft_foot(g):
    """The foot of the shaft: a lamp in every corner, crates and the miners' shovels."""
    drift(g, floor=STONE, frames=False)
    for a, b in ((3, 3), (11, 3), (3, 11), (11, 11)): g.box(a, 1, b, a, 6, b, BEAM); g.set(a, 4, b + (1 if b < 7 else -1), LAMP)
    g.box(3, 6, 4, 3, 6, 10, f'{BEAM}[axis=z]'); g.box(11, 6, 4, 11, 6, 10, f'{BEAM}[axis=z]')
    g.set(1, 1, 4, 'barrel[facing=up]'); g.set(1, 1, 5, 'barrel[facing=east]'); g.set(13, 1, 10, 'crafting_table'); g.set(13, 1, 9, 'barrel[facing=up]'); g.set(12, 1, 4, 'coal_block')


@room('mines', 'cart_tunnel', cells=(2, 1), kind='search', always=True)
def cart_tunnel(g):
    drift(g); rails(g, 3, 7, 26, 7); lost_cart(g, 9, 4); lost_cart(g, 16, 11); lost_cart(g, 20, 4); full_cart(g, 11, 6)
    heap(g, 14, 2, 1); heap(g, 13, 12, 1, 'coal_block'); ores(g, (12, 4, 0), (24, 3, 14), (3, 4, 14), (18, 7, 7)); foes(g, ('cinderling', 7, 10), ('cinderling', 23, 10))


@room('mines', 'crossing', kind='search', always=True)
def crossing(g):
    """Two tracks cross. Three carts did not see each other."""
    drift(g); rails(g, 3, 7, 11, 7); rails(g, 7, 3, 7, 6); rails(g, 7, 8, 7, 11); g.set(7, 0, 7, PLATE); g.set(7, 1, 7, 'air')
    lost_cart(g, 5, 5); lost_cart(g, 9, 4); lost_cart(g, 10, 10); g.set(4, 1, 10, 'dark_oak_fence'); g.set(4, 2, 10, LAMP); ores(g, (0, 4, 3), (14, 3, 12)); foes(g, ('cinderling', 5, 10))


@room('mines', 'siding', cells=(1, 2), kind='search', always=True)
def siding(g):
    """Where the carts slept. Two of them fell over."""
    drift(g); rails(g, 4, 3, 4, 26); rails(g, 10, 3, 10, 26); full_cart(g, 9, 12); full_cart(g, 9, 17, 'raw_iron_block'); full_cart(g, 3, 10, 'embersteel_ore')
    lost_cart(g, 5, 18); lost_cart(g, 11, 5); g.box(6, 1, 28, 8, 1, 28, 'air'); heap(g, 12, 26, 1); ores(g, (0, 3, 14), (14, 4, 26)); foes(g, ('cinderling', 7, 14), ('gimbal', 7, 20))


def guardroom(g):
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, 7, Z - 1, STONE, floor=mix(('dark_oak_planks', 4), ('spruce_planks', 1))); g.walls(1, 6, 1, X - 2, 6, Z - 2, f'{PLATE}')
    for a, b in CORNERS: g.set(a, 5, b, LAMP)
    for x, z in ((3, 0), (11, 0), (3, 14), (11, 14)): g.banner(x, 5, z + (1 if z == 0 else -1), color='orange', facing='south' if z == 0 else 'north', h=3, w=0, trim='yellow')
def rack(g, x, z): g.set(x, 1, z, 'armor_rack'); g.mark('search', x, 1, z)


@room('mines', 'guard_bunks', kind='search', always=True)
def guard_bunks(g):
    guardroom(g)
    for x in (2, 4, 10, 12):
        for y in (1, 3): g.set(x, y, 12, 'red_bed[facing=south,part=head]'); g.set(x, y, 11, 'red_bed[facing=south,part=foot]')
        g.box(x, 2, 11, x, 2, 12, 'spruce_slab[type=top]'); g.set(x, 1, 10, 'barrel[facing=up]')
    rack(g, 2, 3); rack(g, 12, 3); g.rug(4, 1, 4, 10, 8, 'red', 'orange'); foes(g, ('stoker', 7, 6))


@room('mines', 'guard_table', kind='search', always=True, doors='NEW')
def guard_table(g):
    """They were playing cards when the king went away."""
    guardroom(g); g.table(6, 1, 8, 3, 1, 'spruce'); g.box(3, 1, 12, 11, 3, 12, mix(('bookshelf', 2), ('barrel[facing=north]', 3), ('spruce_planks', 1))); g.set(7, 2, 12, 'furnace[facing=north,lit=true]')
    rack(g, 2, 10); rack(g, 12, 10); g.set(2, 1, 3, 'cauldron'); g.set(12, 1, 3, 'barrel[facing=up]'); foes(g, ('cinderling', 4, 5), ('cinderling', 10, 5))


@room('mines', 'guard_armory', kind='search', always=True)
def guard_armory(g):
    guardroom(g)
    for x in (1, 13):
        for z in (3, 5, 9, 11): g.set(x, 2, z, 'iron_bars'); g.set(x, 1, z, PLATE); g.set(x, 3, z, 'iron_bars')
    g.set(4, 1, 4, 'grindstone[face=floor]'); g.set(10, 1, 10, 'anvil[facing=west]'); g.set(4, 1, 10, PLATE); rack(g, 10, 4); rack(g, 4, 11); foes(g, ('gimbal', 7, 7))


@room('mines', 'bright_vein')
def bright_vein(g):
    """The best vein of the mine, and a scaffold to reach it."""
    drift(g, frames=False)
    for x, y, z in ((0, 3, 3), (0, 4, 11), (14, 3, 4), (14, 5, 11), (3, 7, 7), (11, 7, 6), (3, 3, 14), (11, 4, 0)): vein(g, x, y, z, 14)
    g.sphere(12, 1, 12, 2.6, mix(('slagstone', 3), ('embersteel_ore', 2))); g.sphere(2, 1, 11, 2, mix(('slagstone', 3), ('embersteel_ore', 2)))
    for x, z in ((3, 1), (5, 1), (3, 4), (5, 4)): g.box(x, 1, z, x, 3, z, 'dark_oak_fence')
    g.box(3, 4, 1, 5, 4, 4, 'dark_oak_slab[type=bottom]'); g.set(10, 6, 4, LAMP); g.set(4, 6, 9, LAMP); foes(g, ('cinderling', 7, 4), ('cinderling', 10, 8), ('stoker', 5, 9))


@room('mines', 'slag_channel', cells=(2, 1), kind='trap')
def slag_channel(g):
    """Burning slag runs through the hall. Two iron bridges lead over it."""
    drift(g, floor=STONE); g.box(11, 1, 1, 18, 1, 13, STONE); g.box(12, 1, 1, 17, 1, 13, 'lava')
    for z in (4, 10): g.box(11, 2, z - 1, 18, 2, z + 1, 'embersteel_grate'); g.box(10, 1, z - 1, 10, 1, z + 1, 'soot_brick_stairs[facing=east]'); g.box(19, 1, z - 1, 19, 1, z + 1, 'soot_brick_stairs[facing=west]')
    for z in (0, 14): g.box(13, 3, z, 16, 5, z, 'riveted_pipe[axis=x]'); g.box(14, 2, z, 15, 2, z, 'magma_block')
    foes(g, ('gimbal', 7, 10), ('gimbal', 23, 4), ('cinderling', 24, 10))


@room('mines', 'pump_hall', cells=(2, 2), tall=True)
def pump_hall(g):
    """The great pump. It stands still, it only drips a little fire."""
    drift(g, floor=mix(('embersteel_grate', 4), (PLATE, 2)), top=15, frames=False); g.walls(1, 1, 1, 28, 1, 28, STONE); lanes(g)
    g.cyl(14, 1, 14, 4, 9, 'riveted_pipe[axis=y]'); g.cyl(14, 3, 14, 4.6, 1, PLATE); g.cyl(14, 7, 14, 4.6, 1, PLATE); g.ring(14, 5, 14, 4.5, 'warm_window', t=1); g.cone(14, 10, 14, 4, 5, 'cut_copper', r2=1)
    for x, z in around_(14, 14, 11, 4, math.pi / 4): g.cyl(x, 1, z, 1.4, 13, 'riveted_pipe[axis=y]'); g.set(x, 5, z + (2 if z < 14 else -2), LAMP); g.line((x, 12, z), (14, 12, 14), 'riveted_pipe[axis=x]')
    for x, z in ((3, 14), (26, 14), (14, 3), (14, 26)): g.box(x, 12, z, x, 14, z, 'chain'); g.set(x, 11, z, LAMP)
    foes(g, ('stoker', 8, 14), ('stoker', 21, 14), ('gimbal', 14, 7), ('gimbal', 14, 22), ('cinderling', 7, 22)); g.mark('chest', 26, 1, 4); g.mark('chest', 3, 1, 25)


@room('mines', 'ring_store', kind='treasure', doors='NEW')
def ring_store(g):
    """Brass for the king's carriage, stacked and forgotten."""
    guardroom(g); g.box(2, 1, 11, 12, 1, 12, 'spruce_slab[type=bottom]')
    for x in (3, 7, 11): g.ring(x, 4, 13, 1, BRASS, axis='z')
    for x, z, n in ((2, 3, 3), (12, 3, 2), (12, 5, 1)): g.box(x, 1, z, x, n, z, BRASS)
    for x in (4, 7, 10): g.mark('chest', x, 1, 10)
    foes(g, ('gimbal', 7, 5))


@room('mines', 'canteen', kind='rest')
def canteen(g):
    """Nine mugs. Eight have been washed."""
    drift(g, floor=STONE, frames=False)
    for a, b in CORNERS: g.set(a, 1, b, LAMP)
    for z in (4, 10): g.box(4, 1, z, 10, 1, z, 'spruce_slab[type=top]'); g.box(4, 1, z - 1, 10, 1, z - 1, 'spruce_stairs[facing=south]'); g.box(4, 1, z + 1, 10, 1, z + 1, 'spruce_stairs[facing=north]')
    for z in (4, 10): g.box(6, 1, z - 1, 8, 1, z + 1, 'air')
    for x in (4, 5, 9, 10): g.set(x, 2, 4, 'candle[candles=2,lit=true]' if x % 2 else 'flower_pot'); g.set(x, 2, 10, 'flower_pot')
    g.set(12, 1, 7, 'air'); g.box(12, 1, 10, 13, 1, 10, 'smoker[facing=west,lit=true]'); g.mark('chest', 2, 1, 10)


@room('mines', 'sorting_belt', cells=(1, 2), kind='treasure')
def sorting_belt(g):
    """A long belt with ore on it, and hoppers above."""
    drift(g, floor=STONE); g.box(10, 1, 4, 11, 1, 25, 'polished_blackstone'); g.box(10, 2, 4, 11, 2, 25, 'black_carpet'); g.box(9, 1, 21, 11, 2, 23, 'air'); g.box(9, 1, 6, 11, 2, 8, 'air')
    for z in range(10, 20, 3): g.set(10, 2, z, 'embersteel_ore' if z % 2 else 'coal_block'); g.box(10, 5, z, 11, 5, z, 'hopper[facing=down]')
    g.box(12, 1, 11, 12, 3, 18, 'embersteel_grate'); g.box(2, 1, 12, 2, 1, 17, 'barrel[facing=east]'); ores(g, (0, 4, 4), (0, 4, 25))
    g.mark('chest', 3, 1, 4); g.mark('chest', 12, 1, 26); foes(g, ('stoker', 6, 15), ('cinderling', 7, 9), ('cinderling', 6, 22))


@room('mines', 'fallen_roof', kind='trap')
def fallen_roof(g):
    """The roof came down. Between the stones it still glows, and glowing stones burn."""
    drift(g, frames=False)
    for x, z, r in ((4, 4, 2.2), (11, 4, 1.3), (4, 10, 1.8), (11, 11, 2)): g.sphere(x, 1, z, r, ROCK)
    for x, z in ((6, 4), (8, 5), (6, 9), (8, 10), (5, 7), (9, 7), (7, 5), (8, 8), (10, 8), (4, 7)): g.set(x, 0, z, 'magma_block')
    for x, z in ((3, 8), (9, 3)): g.line((x, 1, z), (x + 1, 6, z - 2), BEAM)
    g.set(7, 6, 2, LAMP); g.set(7, 6, 12, LAMP); g.mark('chest', 13, 1, 10); foes(g, ('cinderling', 7, 12), ('cinderling', 9, 3))


@room('mines', 'rail_end', cells=(2, 2), kind='miniboss', tall=True)
def rail_end(g):
    """The end of the rails. Four pillars and thick walls: whoever drills into them is stuck."""
    drift(g, floor=MUCK, top=15, frames=False); g.walls(1, 1, 1, 28, 2, 28, STONE); lanes(g)
    for x, z in ((9, 9), (20, 9), (9, 20), (20, 20)): g.box(x - 1, 1, z - 1, x + 1, 15, z + 1, ROCK); g.walls(x - 1, 3, z - 1, x + 1, 3, z + 1, PLATE); g.set(x, 5, z + (2 if z < 14 else -2), LAMP); g.set(x + (2 if x < 14 else -2), 5, z, LAMP)
    for x in (14, 15): rails(g, x, 6, x, 23)
    for x in (6, 23): g.box(x, 13, 1, x, 13, 28, f'{BEAM}[axis=z]')
    for x, y, z in ((0, 6, 14), (29, 6, 15), (14, 7, 0), (15, 7, 29), (0, 9, 4), (29, 10, 25)): vein(g, x, y, z, 12)
    for x, z in ((14, 4), (14, 25)): g.box(x, 10, z, x, 14, z, 'chain'); g.set(x, 9, z, LAMP)
    g.mark('miniboss', 14, 1, 14)


# === The Locked Library: pale wood, books to the ceiling, roots =========================================================
BOOKS = mix(('bookshelf', 9), ('chiseled_bookshelf', 1))
PARK = mix(('lampwood_planks', 5), ('birch_planks', 1))
LOG = 'lampwood_log'


def stacks(g, top=7, floor=PARK, wall=BOOKS, lamps=True):
    """Shelves for walls, with trunks between them and a frame around every door."""
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, 'lampwood_planks', floor=floor); g.walls(0, 1, 0, X - 1, top - 1, Z - 1, wall)
    for x, z in cells(g):
        for a in (0, 5, 9, 14):
            for q in (0, Z - 1): g.box(x + a, 1, q, x + a, top, q, LOG)
            for q in (0, X - 1): g.box(q, 1, z + a, q, top, z + a, LOG)
        for f in range(4, top, 8):
            for q in (0, Z - 1): g.box(x + 5, f, q, x + 9, f, q, f'{LOG}[axis=x]')
            for q in (0, X - 1): g.box(q, f, z + 5, q, f, z + 9, f'{LOG}[axis=z]')
        if lamps:
            for a, b in CORNERS: g.set(x + a, top - 1, z + b, LAMP)


def desk(g, x, z, book='lectern'): g.box(x, 1, z, x + 1, 1, z, 'lampwood_planks_slab[type=top]'); g.set(x, 2, z, 'candle[candles=2,lit=true]'); g.set(x + 1, 1, z + 1, 'spruce_stairs[facing=south]')
def case(g, x0, z0, x1, z1, h=4): g.box(x0, 1, z0, x1, h, z1, BOOKS); g.box(x0, h + 1, z0, x1, h + 1, z1, 'lampwood_planks_slab[type=bottom]')


@room('library', 'front_desk', kind='entrance')
def front_desk(g):
    stacks(g); g.box(1, 1, 3, 3, 1, 3, 'lampwood_planks'); g.set(1, 2, 3, 'candle[candles=3,lit=true]'); g.set(2, 1, 2, 'spruce_stairs[facing=north]'); g.box(12, 1, 11, 13, 1, 12, 'barrel[facing=up]'); g.set(12, 2, 11, LAMP); g.set(2, 1, 11, 'potted_fern'); g.set(12, 1, 2, 'lectern[facing=west]')


@room('library', 'narrow_aisles')
def narrow_aisles(g):
    stacks(g)
    for z in (3, 5, 9, 11): case(g, 3, z, 5, z); case(g, 9, z, 11, z)
    foes(g, ('unlit', 7, 4), ('snuffer', 7, 10), ('snuffer', 4, 7))


@room('library', 'reading_hall', cells=(2, 1))
def reading_hall(g):
    """Long tables, a lamp on each. The moths have been at most of them."""
    stacks(g); g.rug(3, 1, 6, 26, 8, 'red', 'orange')
    for x in (10, 17):
        for z in (3, 10): g.box(x, 1, z, x + 3, 1, z + 1, 'lampwood_planks_slab[type=top]'); g.set(x + 1, 2, z, LAMP if x == 10 else 'dead_lantern'); g.box(x, 1, z + 2, x + 3, 1, z + 2, 'spruce_stairs[facing=south]'); g.set(x + 3, 2, z + 1, 'candle[candles=1,lit=true]')
    foes(g, ('snuffer', 7, 7), ('snuffer', 23, 7), ('unlit', 15, 7), ('unlit', 23, 11))


@room('library', 'map_room', kind='treasure', doors='NEW')
def map_room(g):
    """A globe and a table with the whole cave on it."""
    stacks(g); g.box(4, 1, 6, 6, 1, 9, 'lampwood_planks_slab[type=top]')
    for i, c in enumerate(('orange', 'white', 'light_blue', 'gray', 'orange', 'yellow', 'gray', 'white', 'light_blue', 'gray', 'orange', 'white')): g.set(4 + i % 3, 2, 6 + i // 3, f'{c}_carpet')
    g.set(10, 1, 9, 'dark_oak_fence'); g.sphere(10, 3, 9, 1.5, mix(('light_blue_terracotta', 3), ('green_terracotta', 2)))
    g.mark('chest', 3, 1, 12); g.mark('chest', 7, 1, 13); g.mark('chest', 11, 1, 12); foes(g, ('unlit', 8, 4))


@room('library', 'moth_nest')
def moth_nest(g):
    """White silk from wall to wall."""
    stacks(g, lamps=False)
    for x, y, z, r in ((3, 6, 3, 2.4), (11, 6, 11, 2.8), (11, 1, 3, 1.8), (3, 1, 11, 2.2)): g.sphere(x, y, z, r, mix(('white_wool', 4), ('cobweb', 1)))
    g.line((3, 6, 3), (11, 6, 11), 'white_wool'); g.set(2, 1, 4, LAMP); g.set(12, 1, 10, LAMP); g.set(7, 6, 3, 'dead_lantern'); g.set(4, 6, 10, 'dead_lantern')
    foes(g, ('snuffer', 5, 5), ('snuffer', 9, 9), ('snuffer', 7, 12))


@room('library', 'lamp_store', kind='treasure')
def lamp_store(g):
    """Where the reading lamps are kept. Hardly any still burns."""
    stacks(g, lamps=False)
    for x in (3, 11):
        for z in (2, 9):
            for y in (2, 4): g.box(x, y, z, x, y, z + 3, 'lampwood_planks_slab[type=top]'); [g.set(x, y + 1, z + i, LAMP if (x + y + z + i) % 5 == 0 else 'dead_lantern') for i in range(4)]
            for i in (0, 3): g.set(x, 1, z + i, 'dark_oak_fence')
            g.box(x, 1, z + 1, x, 1, z + 2, 'barrel[facing=up]')
    g.set(7, 6, 7, LAMP); g.mark('chest', 5, 1, 12); g.mark('chest', 9, 1, 2); g.mark('chest', 9, 1, 12); foes(g, ('snuffer', 7, 4), ('gimbal', 7, 10))


@room('library', 'copy_room')
def copy_room(g):
    """Here every book was written twice, to be sure."""
    stacks(g)
    for x in (2, 11):
        for z in (3, 10): desk(g, x, z)
    g.box(4, 0, 4, 10, 0, 10, 'palestone'); g.set(5, 1, 5, 'black_ink'); g.set(6, 1, 5, 'black_ink'); g.set(9, 1, 9, 'black_ink'); g.mark('chest', 7, 1, 7); foes(g, ('gimbal', 5, 7), ('unlit', 9, 6), ('unlit', 9, 11))


@room('library', 'root_hole', cells=(1, 2))
def root_hole(g):
    """The tree has grown in here and reads along."""
    stacks(g, floor=mix(('pale_moss', 4), ('lampwood_planks', 2), ('rooted_dirt', 1))); L = f'{LOG}[axis=z]'
    for p, q, r in (((1, 6, 12), (12, 1, 18), 1.2), ((13, 6, 20), (4, 1, 11), 1), ((1, 1, 26), (5, 6, 18), .8), ((13, 1, 3), (10, 6, 12), .8)): g.line(p, q, L, r)
    for x, z in ((3, 4), (11, 25), (4, 20), (10, 13), (3, 14), (11, 10)): g.soft(x, 1, z, 'brown_mushroom' if x % 2 else 'lampwood_sprout')
    lanes(g); foes(g, ('snuffer', 7, 5), ('gimbal', 7, 22), ('unlit', 6, 15), ('snuffer', 11, 22)); g.mark('chest', 2, 1, 17)


@room('library', 'ink_flood', kind='trap')
def ink_flood(g):
    """A barrel of ink ran out. Whoever steps in it gets slow. The planks stayed dry."""
    stacks(g)
    for x in range(2, 13):
        for z in range(2, 13):
            if (x - 7) ** 2 + (z - 7) ** 2 < 34 and not (x == 5 and z < 11 or z == 10 and 5 <= x or z == 4 and x > 4): g.set(x, 1, z, 'black_ink')
    g.set(3, 1, 3, 'barrel[facing=east]'); g.set(3, 2, 3, 'barrel[facing=south]'); g.set(2, 1, 11, 'barrel[facing=up]'); g.mark('chest', 12, 1, 12); foes(g, ('unlit', 10, 10), ('gimbal', 9, 5))


@room('library', 'picture_books', kind='rest', doors='NES')
def picture_books(g):
    """The corner for the small ones: cushions and wooden blocks."""
    stacks(g); g.rug(3, 1, 3, 11, 11, 'yellow', 'orange')
    for x, z, c in ((2, 5, 'red'), (2, 9, 'light_blue'), (4, 12, 'lime'), (10, 12, 'magenta'), (12, 3, 'red')): g.set(x, 1, z, f'{c}_wool')
    g.box(2, 1, 11, 3, 1, 12, 'orange_wool'); g.set(2, 2, 12, 'light_blue_wool'); g.set(12, 1, 11, 'lantern'); g.mark('chest', 12, 1, 12)


@room('library', 'bindery')
def bindery(g):
    """Presses and leather. Books get their coats here."""
    stacks(g)
    for x in (3, 11): g.box(x - 1, 1, 6, x + 1, 1, 8, 'air'); g.box(x - 1, 1, 3, x + 1, 1, 4, 'lampwood_planks'); g.box(x - 1, 2, 3, x - 1, 4, 3, PLATE); g.box(x + 1, 2, 3, x + 1, 4, 3, PLATE); g.box(x - 1, 5, 3, x + 1, 5, 3, PLATE); g.set(x, 4, 3, 'iron_block'); g.set(x, 2, 3, 'red_carpet')
    for i, c in enumerate(('brown', 'red', 'green', 'blue')): g.box(2 + i * 3 - (i > 1), 1, 11, 2 + i * 3 - (i > 1), 2, 12, f'{c}_wool') if i not in (2,) else None
    g.set(12, 1, 11, 'loom[facing=west]'); foes(g, ('gimbal', 7, 6), ('gimbal', 5, 9), ('snuffer', 9, 8))


@room('library', 'well_of_books', cells=(2, 2), tall=True)
def well_of_books(g):
    """Two floors of shelves around a hole full of light. Ladders lead to the gallery."""
    stacks(g, top=15); g.where(1, 1, 1, 28, 14, 28, lambda X, Y, Z: np.hypot(X - 14.5, Z - 14.5) > 14.2, BOOKS); lanes(g)
    g.where(1, 8, 1, 28, 8, 28, lambda X, Y, Z: (np.hypot(X - 14.5, Z - 14.5) > 9.6) & (np.hypot(X - 14.5, Z - 14.5) <= 14.2), 'lampwood_planks'); g.where(1, 9, 1, 28, 9, 28, lambda X, Y, Z: (abs(np.hypot(X - 14.5, Z - 14.5) - 10.1) < .55), 'dark_oak_fence')
    for x, z, f in ((14, 4, 'south'), (14, 25, 'north')): s = 1 if f == 'south' else -1; g.box(x, 1, z, x, 7, z, LOG); g.ladder(x, 1, z + s, 8, f); g.set(x, 8, z + s, f'ladder[facing={f}]'); g.box(x, 9, z + s, x, 9, z + 2 * s, 'air')
    g.disc(14, 0, 14, 5, 'palestone'); g.ring(14, 0, 14, 5, BRASS); g.box(14, 10, 14, 14, 14, 14, 'chain'); g.sphere(14, 9, 14, 1.6, 'warm_window'); g.set(14, 9, 14, 'lamp_core')
    for x, z in around_(14, 14, 12, 8, .4): g.soft(x, 7, z, LAMP); g.soft(x, 14, z, LAMP)
    foes(g, ('snuffer', 9, 14), ('snuffer', 20, 14), ('unlit', 14, 9), ('gimbal', 14, 20)); g.mark('foe:unlit', 4, 9, 14); g.mark('chest', 25, 9, 14); g.mark('chest', 5, 9, 9)


@room('library', 'trunk_stair', kind='stair')
def trunk_stair(g):
    """Steps around the trunk of the tree."""
    stacks(g, top=15); g.box(1, 8, 1, 13, 8, 13, PARK); g.box(2, 8, 2, 11, 8, 4, 'air'); g.stairs(3, 1, 3, 8, 'lampwood_planks', 'east', 3); g.box(9, 1, 9, 12, 7, 12, LOG); g.box(9, 9, 9, 12, 14, 12, LOG)
    g.railing([(2, 9, 5), (10, 9, 5)], 'dark_oak_fence'); g.box(1, 9, 2, 1, 9, 4, 'dark_oak_fence'); g.set(8, 5, 10, LAMP); g.set(8, 13, 10, LAMP); g.set(2, 7, 12, LAMP); foes(g, ('snuffer', 5, 9)); g.mark('foe:unlit', 5, 9, 10)


@room('library', 'last_shelf', cells=(2, 2), kind='miniboss', tall=True)
def last_shelf(g):
    """The very bottom. Shelves up into the dark, a round floor, and one bookcase that breathes."""
    stacks(g, top=15, floor='lampwood_planks', lamps=False); g.where(1, 1, 1, 28, 14, 28, lambda X, Y, Z: np.hypot(X - 14.5, Z - 14.5) > 14.4, BOOKS); lanes(g)
    g.disc(14, 0, 14, 11, 'palestone'); g.ring(14, 0, 14, 11, BRASS); g.ring(14, 0, 14, 6, BRASS); g.disc(14, 0, 14, 2, 'warm_window')
    for i, (x, z) in enumerate(around_(14, 14, 13, 8, math.pi / 8)): g.box(x, 1, z, x, 14, z, LOG); g.set(x, 5, z, LAMP); g.set(x, 11, z, LAMP)
    for x, z in around_(14, 14, 7, 4): g.box(x, 11, z, x, 14, z, 'chain'); g.set(x, 10, z, LAMP)
    for x, z in ((5, 11), (23, 18), (11, 24)): g.box(x, 1, z, x + 1, 1, z + 1, ('red_terracotta', 'blue_terracotta', 'green_terracotta')[x % 3]); g.box(x, 2, z, x + 1, 2, z + 1, 'bone_block')
    g.mark('miniboss', 14, 1, 14)


# === The King's Stair: white bricks, blue glass, snow on the floor ======================================================
WHITE = mix(('rime_brick', 11), ('packed_ice', 1))
FLOOR = mix(('palestone_brick', 5), ('rime_brick', 3), ('snow_block', 1))
COLD, PANE = 'soul_lantern[hanging=true]', 'rime_glass'
ICE = mix(('packed_ice', 5), ('blue_ice', 1))


def frozen(g, top=7, floor=FLOOR, panes=True, lamps=True):
    """White walls with blue windows, snow in the corners, icicles."""
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, WHITE, floor=floor)
    for y in range(0, top + 1, 8): g.walls(0, y, 0, X - 1, y, Z - 1, 'palestone_brick')
    g.walls(0, top, 0, X - 1, top, Z - 1, 'palestone_brick'); [g.box(x, 0, z, x, top, z, 'palestone_brick') for x in (0, X - 1) for z in (0, Z - 1)]
    for x, z in cells(g):
        for f in range(0, top, 8):
            for a in (2, 11) if panes else ():
                for q in (0, Z - 1): g.box(x + a, f + 2, q, x + a + 1, f + 5, q, PANE)
                for q in (0, X - 1): g.box(q, f + 2, z + a, q, f + 5, z + a + 1, PANE)
        if lamps:
            for a, b in ((3, 3), (11, 3), (3, 11), (11, 11)): g.set(x + a, top - 1, z + b, COLD)
        for a, b, h in ((1, 1, 3), (13, 2, 2), (1, 12, 1), (12, 13, 3), (6, 1, 1), (13, 9, 1)): g.box(x + a, top - h, z + b, x + a, top - 1, z + b, 'packed_ice') if g.free(x + a, top - 1, z + b) else None
        for a, b in ((1, 1), (13, 1), (1, 13), (13, 13)): g.soft(x + a, 1, z + b, 'snow_block')


def statue(g, x, z, c='blue', y=1):
    """Somebody in the ice, still in the king's colours."""
    g.set(x, y, z, 'blue_ice'); g.set(x, y + 1, z, f'{c}_wool'); g.set(x, y + 2, z, 'ice')


@room('kings_stair', 'lower_gate', kind='entrance')
def lower_gate(g):
    frozen(g); g.box(6, 0, 1, 8, 0, 13, 'palestone')
    for x in (3, 11):
        for z in (4, 10): g.box(x, 1, z, x, 6, z, 'palestone_brick')
    statue(g, 2, 3, 'red'); statue(g, 12, 11, 'blue')


@room('kings_stair', 'guard_of_honor')
def guard_of_honor(g):
    """Eight guards in two rows. They never got the order to go home."""
    frozen(g)
    for i, z in enumerate((2, 5, 9, 12)):
        for x in (4, 10): statue(g, x, z, ('blue', 'red', 'gray', 'green')[i])
    foes(g, ('rime_crab', 7, 5), ('rime_crab', 7, 10), ('unlit', 2, 7))


@room('kings_stair', 'icicle_gallery', cells=(2, 1))
def icicle_gallery(g):
    """Not every icicle is one. Some have legs."""
    frozen(g)
    for i in range(16): x, z, h = int(g.rng.integers(3, 27)), int(g.rng.integers(2, 13)), int(g.rng.integers(1, 4)); g.box(x, 7 - h, z, x, 6, z, 'packed_ice') if g.free(x, 6, z) else None
    for x, z in ((12, 4), (17, 10)): g.cone(x, 1, z, 1.6, 4, ICE)
    foes(g, ('dripper', 7, 7), ('dripper', 15, 7), ('dripper', 22, 7), ('unlit', 22, 11))


@room('kings_stair', 'blade_store', kind='treasure')
def blade_store(g):
    """Swords in racks, frozen to the wall."""
    frozen(g, panes=False)
    for z in (2, 4, 10, 12):
        for x in (1, 13): g.set(x, 1, z, 'palestone_brick'); g.set(x, 2, z, 'iron_bars'); g.set(x, 3, z, 'iron_bars'); g.set(x, 4, z, 'packed_ice')
    g.box(5, 1, 5, 9, 1, 5, 'palestone_brick_slab[type=bottom]'); g.set(5, 1, 10, 'anvil[facing=west]'); g.mark('chest', 4, 1, 12); g.mark('chest', 10, 1, 12); g.mark('chest', 10, 1, 3); foes(g, ('rime_crab', 7, 8))


@room('kings_stair', 'cold_kitchen')
def cold_kitchen(g):
    """Dinner is served. It has been for two hundred years."""
    frozen(g); g.box(4, 1, 6, 10, 1, 8, 'spruce_planks'); g.box(6, 1, 6, 8, 1, 8, 'spruce_planks'); [g.set(x, 2, z, m) for x, z, m in ((5, 7, 'cake'), (7, 6, 'packed_ice'), (8, 8, 'candle[candles=3]'), (10, 7, 'packed_ice'), (4, 8, 'flower_pot'))]
    for x in (3, 4, 10, 11): g.set(x, 1, 1, 'furnace[facing=south]'); g.set(x, 2, 1, 'packed_ice')
    g.set(2, 1, 12, 'cauldron'); g.set(12, 1, 12, 'barrel[facing=up]'); g.mark('chest', 12, 1, 4); foes(g, ('rime_crab', 7, 3), ('dripper', 7, 11), ('dripper', 3, 10))


@room('kings_stair', 'dance_floor', cells=(2, 1))
def dance_floor(g):
    """The last ball. Everybody is still here."""
    frozen(g, floor=None); g.floor(0, 0, 0, 29, 14, 'rime_brick', checker='palestone_brick')
    for i, (x, z) in enumerate(((11, 4), (12, 4), (18, 5), (19, 5), (14, 10), (15, 10), (25, 11), (26, 11), (4, 11), (5, 11))): statue(g, x, z, ('red', 'white', 'light_blue', 'yellow', 'purple')[i // 2])
    g.box(15, 5, 7, 15, 6, 7, 'chain'); g.ring(15, 4, 7, 2, BRASS); g.set(15, 4, 7, PANE); foes(g, ('unlit', 9, 7), ('unlit', 21, 7), ('rime_crab', 15, 7))


@room('kings_stair', 'thin_ice', kind='trap')
def thin_ice(g):
    """Soft snow lies in the middle: one sinks in and gets cold. Around it goes a dry edge."""
    frozen(g); g.box(3, 1, 3, 11, 1, 11, 'palestone_brick'); g.box(4, 1, 4, 10, 1, 10, 'powder_snow'); g.box(7, 1, 4, 7, 1, 10, 'packed_ice')
    for x, z, f in ((7, 2, 'south'), (7, 12, 'north'), (2, 7, 'east'), (12, 7, 'west')): a, b = (1, 0) if f in ('south', 'north') else (0, 1); g.box(x - a, 1, z - b, x + a, 1, z + b, f'palestone_brick_stairs[facing={f}]')
    g.mark('chest', 7, 2, 7); foes(g, ('dripper', 2, 3), ('dripper', 12, 11))


@room('kings_stair', 'stove_room', kind='rest', doors='NEW')
def stove_room(g):
    """The only warm corner. One guard was clever."""
    frozen(g, floor='spruce_planks', panes=False); g.rug(4, 1, 6, 10, 10, 'red', 'orange'); g.box(6, 1, 13, 8, 4, 13, 'bricks'); g.set(7, 1, 12, 'campfire[lit=true]'); g.set(7, 5, 13, 'bricks'); g.set(7, 6, 13, 'bricks')
    for x, f in ((4, 'west'), (10, 'east')): g.set(x, 1, 11, f'spruce_stairs[facing={f}]')
    g.set(2, 1, 3, 'red_bed[facing=north,part=foot]'); g.set(2, 1, 2, 'red_bed[facing=north,part=head]'); g.set(12, 1, 12, LAMP); g.set(2, 1, 12, LAMP); g.mark('chest', 12, 1, 3)


@room('kings_stair', 'crown_room', kind='treasure', doors='NES')
def crown_room(g):
    """Where the crown lay. The cushion is empty."""
    frozen(g); g.cyl(7, 1, 7, 2, 1, 'palestone_brick'); g.set(7, 2, 7, 'red_wool'); g.box(2, 1, 3, 2, 1, 4, BRASS); g.set(2, 2, 3, 'gold_block'); g.mark('chest', 3, 1, 7); g.mark('chest', 2, 1, 11); g.mark('chest', 12, 1, 11); foes(g, ('unlit', 10, 5), ('rime_crab', 5, 11))


@room('kings_stair', 'blue_chapel', tall=True)
def blue_chapel(g):
    """A tall window with a sun of glass. It faces the wrong way."""
    frozen(g, top=15, panes=False)
    for q in (0, 14): g.where(1, 5, q, 13, 14, q, lambda X, Y, Z: np.hypot(X - 7, Y - 9.5) < 4.6, PANE); g.where(1, 5, q, 13, 14, q, lambda X, Y, Z: np.hypot(X - 7, Y - 9.5) < 1.9, 'warm_window')
    for x in (3, 11):
        for z in (4, 7, 10): g.box(x - 1, 1, z, x + 1, 1, z, 'palestone_brick_stairs[facing=south]') if z != 7 else None
    for x, z in ((3, 2), (11, 2), (3, 12), (11, 12)): g.box(x, 1, z, x, 14, z, 'palestone_brick'); g.set(x + (1 if x < 7 else -1), 5, z, LAMP)
    foes(g, ('dripper', 7, 4), ('unlit', 7, 10), ('unlit', 3, 7))


@room('kings_stair', 'frozen_fall', kind='fight')
def frozen_fall(g):
    """Water came through the wall and stopped halfway."""
    frozen(g)
    for x, z in ((2, 2), (4, 1), (12, 12), (10, 13), (2, 11)): g.line((x, 6, z), (x + (1 if x < 7 else -1), 1, z + (1 if z < 7 else -1)), ICE, 1)
    g.disc(7, 0, 7, 4, 'blue_ice'); foes(g, ('dripper', 5, 6), ('dripper', 9, 8), ('rime_crab', 7, 10)); g.mark('chest', 12, 1, 3)


def cave(g):
    """The hollow under the upper floor, where the guards hid things."""
    g.box(2, 1, 1, 12, 4, 8, 'air'); g.set(3, 4, 2, 'soul_lantern[hanging=true]'); g.set(11, 4, 7, 'soul_lantern[hanging=true]'); g.set(4, 1, 2, 'blue_ice'); g.set(4, 2, 2, 'packed_ice'); g.mark('chest', 10, 1, 2)


@room('kings_stair', 'great_flight', cells=(1, 2), kind='stair', doors='S0 E1 W1', up='N0 E0 W0')
def great_flight(g):
    """The stair itself, seven wide and white."""
    frozen(g, top=15); g.box(1, 1, 1, 13, 7, 9, ICE); g.box(1, 8, 1, 13, 8, 9, 'palestone_brick'); g.box(1, 1, 10, 2, 9, 19, ICE); g.box(12, 1, 10, 13, 9, 19, ICE)
    for k in range(16): z, y = 25 - k, 1 + k // 2; g.box(3, 1, z, 11, y, z, ICE); g.box(3, y, z, 11, y, z, 'palestone_brick' if k % 2 else 'palestone_brick_slab[type=bottom]')
    for x in (2, 12): [g.box(x, 9, z, x, 9, z, 'palestone_brick_wall') for z in range(10, 20)]
    for z in (11, 17): [(g.set(x, 10, z, 'palestone_brick'), g.set(x, 11, z, 'soul_lantern')) for x in (2, 12)]
    g.set(7, 0, 27, 'palestone'); g.mark('foe:rime_crab', 7, 1, 27); g.mark('foe:dripper', 4, 9, 4); g.mark('foe:unlit', 10, 9, 5)
    cave(g); g.box(12, 1, 9, 13, 3, 20, 'air'); g.set(13, 3, 14, 'soul_lantern[hanging=true]')


@room('kings_stair', 'broken_flight', cells=(1, 2), kind='stair', doors='S0 E1 W1', up='N0 E0 W0')
def broken_flight(g):
    """Here the stair broke, and ice filled the hole. On both sides stand the old kings."""
    frozen(g, top=15); g.box(1, 1, 1, 13, 7, 9, ICE); g.box(1, 8, 1, 13, 8, 9, 'rime_brick')
    for k in range(16): z, y = 25 - k, 1 + k // 2; m = 'rime_brick' if 6 < k < 10 else 'palestone_brick'; g.box(5, 1, z, 9, y, z, ICE); g.box(5, y, z, 9, y, z, m if k % 2 else f'{m}_slab[type=bottom]')
    cave(g); g.box(3, 1, 9, 3, 3, 9, 'air'); g.box(11, 1, 9, 11, 3, 9, 'air')
    for z in (12, 17):
        for x in (2, 12): g.box(min(x, x // 12 * 13 or 1), 1, z - 1, max(x, x // 12 * 13), 6, z + 1, WHITE); g.box(x, 7, z, x, 9, z, 'palestone'); g.set(x, 10, z, 'palestone'); g.set(x, 11, z, 'gold_block')
    for z in (10, 14, 19): [g.box(x, 1, z, x, 1 + (25 - z) // 2, z, ICE) for x in (4, 10)]
    g.box(3, 9, 9, 4, 9, 9, 'palestone_brick_wall'); g.box(10, 9, 9, 11, 9, 9, 'palestone_brick_wall'); g.set(1, 9, 9, 'palestone_brick_wall'); g.set(2, 9, 9, 'palestone_brick_wall'); g.box(12, 9, 9, 13, 9, 9, 'palestone_brick_wall')
    g.mark('foe:dripper', 7, 1, 27); g.mark('foe:rime_crab', 4, 9, 4); g.mark('foe:unlit', 10, 9, 5)


@room('kings_stair', 'shut_hall', cells=(2, 2), kind='miniboss', tall=True)
def shut_hall(g):
    """The king's hall. Four thick pillars to hide behind when the wind howls."""
    frozen(g, top=15, floor=None, lamps=False); g.floor(0, 0, 0, 29, 29, 'rime_brick', border='palestone_brick', checker='palestone'); g.box(13, 0, 3, 16, 0, 26, 'blue_ice')
    for x, z in ((9, 9), (20, 9), (9, 20), (20, 20)): g.box(x - 1, 1, z - 1, x + 1, 14, z + 1, 'palestone_brick'); g.walls(x - 1, 1, z - 1, x + 1, 1, z + 1, ICE); g.set(x + (2 if x < 14 else -2), 5, z, LAMP)
    for x, z in ((14, 9), (15, 20), (9, 14), (20, 15), (4, 4), (25, 4), (4, 25), (25, 25)): g.box(x, 12, z, x, 14, z, 'chain'); g.set(x, 11, z, COLD)
    for x, z, c in ((4, 11, 'blue'), (4, 18, 'red'), (25, 11, 'green'), (25, 18, 'gray')): statue(g, x, z, c)
    for x in (11, 18): g.box(x, 1, 1, x, 7, 1, 'palestone_brick'); g.set(x, 8, 1, 'gold_block')
    g.box(12, 9, 1, 17, 12, 1, 'light_blue_wool'); g.box(14, 10, 1, 15, 11, 1, 'yellow_wool'); g.mark('miniboss', 14, 1, 14)


# === What one sees from afar ============================================================================================
@prefab('mines_headframe', (55, 44, 55), base=(27, 4, 27))
def mines_headframe(g):
    """A black yard with the tower of the old hoist. Its wheel still turns a little in the wind."""
    c, G = 27, 4; yard = lambda X, Y, Z: np.hypot(X - c, Z - c) < 24 + 2.5 * g.noise(X, Z, 9, 3); g.where(0, 0, 0, 54, 3, 54, yard, ROCK); g.where(0, G, 0, 54, G, 54, yard, mix(('ash', 4), ('slagstone', 3), ('gravel', 2)))
    g.disc(c, G, c, 7, STONE); g.box(c - 3, G, c - 3, c + 3, G, c + 3, 'air')
    for a, b in ((-1, -1), (1, -1), (-1, 1), (1, 1)): g.line((c + 7 * a, G + 1, c + 7 * b), (c + 2 * a, G + 27, c + 2 * b), PLATE, .7); g.set(c + 6 * a, G + 5, c + 6 * b, LAMP)
    for y, r in ((8, 6), (15, 5), (22, 4)): g.walls(c - r, G + y, c - r, c + r, G + y, c + r, PLATE)
    g.box(c - 3, G + 27, c - 3, c + 3, G + 27, c + 3, 'dark_oak_planks'); g.ring(c, G + 32, c, 4, BRASS, axis='z'); g.line((c - 4, G + 32, c), (c + 4, G + 32, c), BRASS); g.line((c, G + 28, c), (c, G + 36, c), BRASS); g.box(c, G + 18, c, c, G + 27, c, 'chain')
    for x in (c - 3, c + 3): g.box(x, G + 28, c - 1, x, G + 32, c - 1, BEAM); g.box(x, G + 28, c + 1, x, G + 32, c + 1, BEAM)
    g.railing([(c - 4, G + 1, c + 4), (c - 4, G + 1, c - 4), (c + 4, G + 1, c - 4), (c + 4, G + 1, c + 4)], 'dark_oak_fence')
    g.path([(c, G, c + 5), (c, G, c + 24)], STONE, 3); [g.lamp_post(x, G + 1, z, 4, 'dark_oak_fence', LAMP, None) for x, z in ((c - 3, c + 12), (c + 3, c + 18))]
    g.cone(c - 15, G + 1, c - 9, 3.4, 20, STONE, r2=2); g.cyl(c - 15, G + 21, c - 9, 2.6, 1, 'palestone_brick'); g.set(c - 15, G + 22, c - 9, 'campfire[lit=true,signal_fire=true]')
    g.cone(c + 14, G + 1, c - 10, 7, 7, mix(('slagstone', 4), ('gravel', 2), ('coal_ore', 1), ('embersteel_ore', 1)), r2=1); g.cone(c + 5, G + 1, c - 17, 4, 4, mix(('slagstone', 4), ('gravel', 2), ('embersteel_ore', 1)), r2=1)
    [g.set(x, G + 1, c - 1, 'rail[shape=east_west]') for x in range(c + 6, c + 18)]; g.box(c + 10, G + 1, c, c + 12, G + 2, c + 1, PLATE); g.box(c + 11, G + 3, c, c + 11, G + 3, c + 1, 'coal_block')
    g.house(c - 19, G, c + 3, c - 12, c + 9, h=3, wall='soot_brick', roof='cut_copper', base='slagstone', wood='spruce', frame=BEAM, door='east', glass='warm_window')
    g.set(c - 6, G + 1, c + 12, 'campfire[lit=true]'); g.set(c - 8, G + 1, c + 12, 'spruce_stairs[facing=west]'); g.set(c - 6, G + 1, c + 14, 'spruce_stairs[facing=south]')
    g.mark('npc:lodd', c - 5, G + 1, c + 10); g.mark('down', c, G + 1, c); g.disc(c + 13, G, c + 12, 7, mix(('ash', 3), ('slagstone', 2))); g.mark('waystation', c + 13, G + 1, c + 12)


@prefab('library_tree', (89, 96, 89), base=(44, 6, 44))
def library_tree(g):
    """A white tree as thick as a house. Its trunk is hollow, and shelves look out of its windows."""
    c, G = 44, 6; ang = lambda X, Z: np.arctan2(Z - c, X - c); far = lambda X, Z: np.hypot(X - c, Z - c); BARK = mix((LOG, 9), ('bookshelf', 1))
    R = lambda Y: 8.5 + 7 * np.exp(-(Y - G) / 5.) + 5 * np.exp((Y - G - 62) / 8.); trunk = lambda X, Y, Z: far(X, Z) + 1.1 * np.sin(ang(X, Z) * 7 + Y * .07) < R(Y)
    g.where(c - 24, 0, c - 24, c + 24, G, c + 24, lambda X, Y, Z: far(X, Z) < 21 + 3 * g.noise(X, Z, 8, 2), mix(('pale_moss', 6), ('ash', 1))); g.where(c - 24, G + 1, c - 24, c + 24, G + 64, c + 24, trunk, BARK)
    for i in range(9):
        a = i * math.tau / 9 + .35 + math.pi / 2
        if math.sin(a) > .93: continue
        p = lambda r, y, w=0.: (c + r * math.cos(a + w), G + y, c + r * math.sin(a + w)); [g.line(p(*u), p(*v), LOG, r) for u, v, r in (((9, 12), (17, 5, .1), 2.2), ((17, 5, .1), (26, 1, .2), 1.6), ((26, 1, .2), (37, 0, .3 + i % 2 * .15), 1))]
    g.cyl(c, G + 1, c, 6, 40, 'air'); g.cyl(c, G, c, 6, 1, 'lampwood_planks'); g.box(c - 3, G, c - 3, c + 3, G, c + 3, 'air'); g.where(c - 8, G + 4, c - 8, c + 8, G + 40, c + 8, lambda X, Y, Z: (far(X, Z) > 5.6) & (far(X, Z) < 7.2) & (Y % 9 != 0), BOOKS)
    for y in (12, 21, 30, 39): g.ring(c, G + y, c, 5, LOG); g.box(c, G + y - 3, c, c, G + y, c, 'chain'); g.set(c, G + y - 4, c, LAMP); g.line((c - 5, G + y, c), (c + 5, G + y, c), f'{LOG}[axis=x]')
    g.where(c - 14, G + 8, c - 14, c + 14, G + 46, c + 14, lambda X, Y, Z: trunk(X, Y, Z) & (far(X, Z) > 7) & (abs(np.sin(ang(X, Z) * 3)) < .13) & ((Y - G) % 13 < 5) & ((Y - G) % 13 > 1), 'warm_window')
    g.box(c - 2, G + 1, c + 4, c + 2, G + 5, c + 21, 'air'); g.arch(c, G + 1, c + 16, 5, 6, LOG, 'south', deep=9) ; g.box(c - 2, G, c + 5, c + 2, G, c + 27, mix(('palestone_brick', 4), ('pale_moss', 1))); [g.set(x, G + 4, c + 18, LAMP) for x in (c - 3, c + 3)]
    for i in range(8):
        a = i * 2.4 + .5; y = G + 36 + i * 4; L = 28 - i * 1.4; e = (c + L * math.cos(a), y + 13, c + L * math.sin(a)); m = (c + L * .5 * math.cos(a - .15), y + 5, c + L * .5 * math.sin(a - .15)); g.line((c + 6 * math.cos(a), y, c + 6 * math.sin(a)), m, LOG, 2); g.line(m, e, LOG, 1.2)
        g._cloud(round(e[0]), round(e[1]) + 2, round(e[2]), 9, 'lampwood_leaves', .6); b = a + .7; g._cloud(round(c + L * .8 * math.cos(b)), round(e[1]) + 3, round(c + L * .8 * math.sin(b)), 7, 'lampwood_leaves', .55)
        q = [round(v) for v in m]; g.box(q[0], q[1] - 6, q[2], q[0], q[1] - 1, q[2], 'chain'); g.set(q[0], q[1] - 7, q[2], LAMP)
    for i in range(9): a = i * math.tau / 9; g._cloud(round(c + 13 * math.cos(a)), G + 74 + i % 3 * 3, round(c + 13 * math.sin(a)), 9, 'lampwood_leaves', .55)
    g._cloud(c, G + 78, c, 12, 'lampwood_leaves', .6)
    for i, (x, z) in enumerate(((c - 17, c + 24), (c + 26, c + 6), (c - 26, c - 12), (c + 15, c - 25))): m = ('red_terracotta', 'blue_terracotta', 'green_terracotta', 'brown_terracotta')[i]; g.box(x - 2, G + 1, z - 1, x + 2, G + 1, z + 2, m); g.box(x - 2, G + 2, z - 1, x + 2, G + 2, z + 1, 'bone_block'); g.box(x - 2, G + 3, z - 1, x + 2, G + 3, z + 2, m)
    g.mark('down', c, G + 1, c); g.disc(c + 14, G, c + 27, 7, mix(('pale_moss', 5), ('palestone_brick', 1))); g.box(c + 8, G + 1, c + 21, c + 20, G + 14, c + 33, 'air'); g.mark('waystation', c + 14, G + 1, c + 27)


@prefab('stair_front', (55, 48, 33), base=(27, 2, 0))
def stair_front(g):
    """Two blue towers and a gate under the snow. Behind it the stair begins."""
    c, G = 27, 2; g.where(0, 0, 0, 54, G, 32, lambda X, Y, Z: ((X - c) / 26.5) ** 2 + (Z / 32.) ** 2 < 1 + .12 * g.noise(X, Z, 7, 4), mix(('snow_block', 6), ('packed_ice', 1))); g.box(c - 2, G, 0, c + 2, G, 31, mix(('palestone_brick', 5), ('snow_block', 1)))
    for s in (-1, 1):
        x = c + 13 * s; g.tube(x, G, 8, 6, 26, WHITE, t=2, inside=ICE); g.where(x - 7, G + 5, 1, x + 7, G + 22, 15, lambda X, Y, Z: (np.hypot(X - x, Z - 8) > 4.4) & (np.hypot(X - x, Z - 8) < 6.4) & (abs(np.sin(np.arctan2(Z - 8, X - x) * 3)) < .3) & ((Y - G) % 8 > 2), PANE)
        for y in (9, 18, 26): g.ring(x, G + y, 8, 7, 'palestone_brick')
        g.cone(x, G + 27, 8, 8, 16, 'oster_tiles'); g.box(x, G + 43, 8, x, G + 45, 8, 'blue_ice')
    g.box(c - 8, G + 1, 6, c + 8, G + 11, 9, WHITE); g.battlement(c - 8, G + 12, 6, c + 8, 9, 'palestone_brick'); g.arch(c, G + 1, 9, 5, 7, 'palestone_brick', 'south', deep=4); g.box(c - 2, G + 1, 0, c + 2, G + 5, 5, 'air')
    for s in (-1, 1): g.box(c + 3 * s, G + 1, 1, c + 3 * s, G + 4, 5, WHITE); g.set(c + 3 * s, G + 5, 3, 'soul_lantern'); g.set(c + 4 * s, G + 6, 10, LAMP)
    g.box(c - 3, G + 1, 0, c - 3, G + 4, 0, WHITE); g.box(c + 3, G + 1, 0, c + 3, G + 4, 0, WHITE)
    for s in (-1, 1):
        for z in (14, 20, 26): x = c + 5 * s; g.box(x, G + 1, z, x, G + 2, z, 'palestone_brick'); g.set(x, G + 3, z, 'soul_lantern')
    for x, z, h in ((c - 20, 18, 9), (c - 14, 25, 6), (c + 22, 5, 11), (c - 23, 6, 12)): g.cone(x, G + 1, z, 1 + h * .22, h, ICE, r2=.3)
    statue(g, c - 9, 14, 'red', G + 1); statue(g, c - 9, 19, 'blue', G + 1); g.mark('door', c, G + 1, 0); g.disc(c + 14, G, 22, 7, mix(('snow_block', 4), ('palestone_brick', 1))); g.box(c + 9, G + 1, 17, c + 19, G + 14, 27, 'air'); g.mark('waystation', c + 14, G + 1, 22)


@prefab('stair_roof', (15, 17, 15), base=(7, 0, 7))
def stair_roof(g):
    g.box(0, 0, 0, 14, 0, 14, 'palestone_brick'); g.pyramid(7, 1, 7, 7, 8, 'oster_tiles', t=1); g.box(7, 8, 7, 7, 11, 7, 'blue_ice'); g.set(7, 12, 7, PANE)
    for x in (0, 14):
        for z in (0, 14): g.box(x, 1, z, x, 2, z, 'packed_ice'); g.set(x, 3, z, 'blue_ice')


dungeon('mines', rooms=(11, 12), floors=(1, 1), depth=-18, outside='mines_headframe', zones=['slag_fields'], wall='slagstone', stairs='soot_brick', boss='old_grist')
dungeon('library', rooms=(9, 11), floors=(2, 2), depth=-18, outside='library_tree', zones=['pale_forest'], wall='lampwood_planks', stairs='lampwood_planks', boss='the_index')
dungeon('kings_stair', rooms=(8, 10), floors=(3, 4), depth=0, outside='stair_front', roof='stair_roof', zones=['ice_edge'], wall='rime_brick', stairs='palestone_brick', boss='king_upstairs', gate='ice_door')
