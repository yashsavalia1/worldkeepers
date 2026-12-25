"""Buildings of the Sky City: the town on its island over the clouds, the White Dome, the places that repeat, and the small things of the land."""
from math import cos, sin, pi, radians, hypot, ceil as math_ceil
import numpy as np
from wk import *
from rooms import spread, goods

M, CB, AP, SL, BR, GT = 'everwell_marble', 'chalk_brick', 'apricot_plaster', 'pale_slate', 'bell_bronze', 'gold_tile'
ROCK = mix(('everwell_limestone', 7), ('calcite', 2))
PAVE = mix((M, 7), (CB, 2), ('calcite', 1))
WALL = mix((M, 8), ('calcite', 2), (CB, 1))
LAWN, HEDGE, LAMP, GLASS, SHINE, CANDLE = 'grass_block', 'clipped_hedge', 'city_lamp', 'chapel_glass', 'halo_gold', 'still_candle'
FLOWERS = ('everwell_rose', 'still_daisy', 'white_tulip', 'pink_tulip', 'regions_unexplored:white_snowbelle', 'regions_unexplored:pink_lupine')
MEANT = [('broken_stairs', None, 'loose:everwell_limestone', 'a broken piece of the stairs that floats'), ('*', None, 'loose:cloud loose:storm_cloud', 'clouds'), ('*', None, 'loose:hanging_stone loose:loose_stone', 'white rocks that float'), ('*', None, 'hangs:wind_ribbon', 'ribbons in the wind'),
         ('broken_stairs', None, 'edge loose:grass_block', 'a cliff with a stair that has no rail, that is the climb'), ('white_dome', None, 'loose:gold_tile', 'the crown over the open roof stands on slim columns'),
         ('bell_tower_ledge', None, 'loose edge', 'a ledge on a cloud, one comes there with wings'), ('bell_cloud', None, 'loose', 'the cloud below the tower')]


def lamp(g, x, y, z, h=3): g.box(x, y, z, x, y + h - 1, z, f'{M}_wall'); g.set(x, y + h, z, LAMP); g.set(x, y + h + 1, z, f'{SL}_slab[type=bottom]')
def bench(g, x, y, z, facing='south'): g.set(x, y, z, f'founders_bench[facing={facing}]')
def cottage(g, x0, y, z0, x1, z1, h=4, door='south', wall=AP, roof=SL, **k): g.house(x0, y, z0, x1, z1, h=h, wall=wall, frame=CB, roof=roof, base=CB, floor='birch_planks', door=door, wood='birch', **k)
def beds(g, cells, y, plants=FLOWERS):
    for i, (x, z) in enumerate(cells): g.set(x, y, z, LAWN); g.soft(x, y + 1, z, plants[(i * 7 + x + z) % len(plants)])
def rockball(g, x, y, z, r, depth, top=PAVE, seed=0):
    """A piece of land with the ground still under it."""
    g.where(x - r - 2, y - depth, z - r - 2, x + r + 2, y, z + r + 2, lambda X, Y, Z: np.hypot(X - x, Z - z) <= r * np.maximum(0, 1 - ((y - Y) / depth) ** 1.5) + g.noise(X + Y * 2, Z - Y, 4, seed) * 1.1, ROCK)
    g.where(x - r - 2, y, z - r - 2, x + r + 2, y, z + r + 2, lambda X, Y, Z: np.hypot(X - x, Z - z) <= r + g.noise(X + y * 2, Z - y, 4, seed) * 1.1, top)
def cloud(g, x, y, z, r, seed=0, n=6, m='cloud'):
    """A heap of cloud with a flat foot. Never covers what stands there."""
    rng = np.random.default_rng(seed + int(x) * 31 + int(z)); S = [(x, y, z, r)] + [(x + rng.normal(0, r * .7), y + rng.random() * r * .3, z + rng.normal(0, r * .7), r * (.45 + rng.random() * .35)) for _ in range(n)]; k = int(r * 2.4)
    lo = [max(0, int(v)) for v in (x - k, y - r * .4, z - k)]; hi = [min(a, int(v) + 1) for a, v in zip(g.size, (x + k, y + r * 1.4, z + k))]
    if any(a >= b for a, b in zip(lo, hi)): return
    a = g.a[lo[0]:hi[0], lo[1]:hi[1], lo[2]:hi[2]]; X, Y, Z = np.meshgrid(*(np.arange(p, q) for p, q in zip(lo, hi)), indexing='ij', sparse=True); hit = np.zeros(a.shape, bool)
    for sx, sy, sz, q in S: hit |= (X - sx) ** 2 + ((Y - sy) / .72) ** 2 + (Z - sz) ** 2 < q * q
    a[hit & (a <= 1)] = g.id(m)
def ramp(g, x, z, r0, r1, y0, y1, turn, m, a0=0., clear=5):
    """A winding way of half steps that needs no jump. turn: height gained per round. Clears its own headroom."""
    sl = f'{m}_slab'; k = math_ceil(r1) + 1; X, Z = np.meshgrid(np.arange(x - k, x + k + 1), np.arange(z - k, z + k + 1), indexing='ij'); D = np.hypot(X - x, Z - z); A = (np.arctan2(Z - z, X - x) - a0) % (2 * pi) / (2 * pi); ok = (D >= r0) & (D <= r1 + .3)
    for t in range(int((y1 - y0) / turn) + 2):
        H = y0 + (A + t) * turn; q = ok & (H <= y1); F = np.floor(H * 2) / 2; Y = np.floor(F).astype(int); half = F % 1 > .25
        for d in range(1, clear): g.put(X[q], Y[q] + d, Z[q], 'air')
        u = q & half; g.put(X[u], Y[u], Z[u], f'{sl}[type=double]'); u = q & ~half; g.put(X[u], Y[u], Z[u], f'{sl}[type=bottom]')
def ribbon(g, x, y, z, to, h=0):
    """A pole with a white ribbon. It blows where the ribbon points to."""
    if h: g.box(x, y, z, x, y + h - 1, z, f'{M}_wall')
    g.set(x, y + h, z, f'wind_ribbon[facing={to}]'); g.mark('own:wind', x, y + h, z)
def colonnade(g, x, y, z, r, h, n, cap=GT, m=M, a0=0.):
    for k in range(n): a = a0 + k * 2 * pi / n; g.column(round(x + cos(a) * r), y, round(z + sin(a) * r), h, m, cap=cap)
def gazebo(g, x, y, z, r=5, h=6, roof=GT):
    g.cyl(x, y - 1, z, r + 1.4, 1, PAVE); g.ring(x, y - 1, z, r + 1.4, GT); colonnade(g, x, y, z, r, h, 8, a0=pi / 8); g.cyl(x, y + h, z, r + 1.2, 1, M); g.dome(x, y + h + 1, z, r + .6, roof, h=r); g.spire(x, y + h + 1 + r, z, 1, 4, GT); g.hanging_lamp(x, y + h, z, 1, LAMP)


# --- the town ---------------------------------------------------------------------------------------------------------
C, G, R = 75, 58, 57
LV = lambda r: np.where(r < 30, 4, np.where(r < 31.4, 3, np.where(r < 44, 2, np.where(r < 45.4, 1, 0))))


def ground(g):
    """A round hole in the land, clouds on its floor, and in the middle a piece of rock that floats, with a city on it."""
    D = lambda X, Z: np.hypot(X - C, Z - C)
    g.where(0, 8, 0, 150, G + 4, 150, lambda X, Y, Z: D(X, Z) < 72.5 + g.noise(X + Y * .6, Z - Y * .6, 14, 3) * 2.4, 'air')
    g.where(0, 2, 0, 150, 7, 150, lambda X, Y, Z: (D(X, Z) < 74) & (Y <= 6 + g.noise(X, Z, 11, 8) * 1.6), 'storm_cloud')
    rim = lambda X, Y, Z: R + g.noise(X, Z, 8, 11) * 1.6
    g.where(C - 62, G - 40, C - 62, C + 62, G + 4, C + 62, lambda X, Y, Z: (D(X, Z) <= rim(X, Y, Z) * np.clip(1 - ((G - Y).clip(0) / 38) ** 1.7, 0, 1) ** .75) & (Y <= G + LV(D(X, Z))), ROCK)
    top = lambda test: (lambda X, Y, Z: (D(X, Z) <= rim(X, Y, Z)) & (Y == G + LV(D(X, Z))) & test(X, Z)); g.where(C - 62, G, C - 62, C + 62, G + 4, C + 62, top(lambda X, Z: True), LAWN)
    street = lambda X, Z: (D(X, Z) < 13) | (abs(D(X, Z) - 26) < 2.6) | (abs(D(X, Z) - 44.7) < 2.4) | (abs(X - C) < 3.4) | (abs(Z - C) < 3.4) | (D(X, Z) > 53.4)
    g.where(C - 62, G, C - 62, C + 62, G + 4, C + 62, top(street), PAVE); g.where(C - 62, G, C - 62, C + 62, G + 4, C + 62, top(lambda X, Z: (abs(D(X, Z) - 13) < .6) | ((X == C) & (D(X, Z) > 13))), GT)
    for k in range(720):
        a = 2 * pi * k / 720; x, z = round(C + cos(a) * (R - 2.4)), round(C + sin(a) * (R - 2.4))
        if abs(x - C) > 4 and not g.free(x, G, z): g.set(x, G + 1, z, f'{M}_wall'); k % 40 == 0 and g.set(x, G + 2, z, LAMP)
    for i in range(15): a = radians(i * 24 + 7); abs(cos(a)) > .24 and cloud(g, C + cos(a) * 64, G - 22 - (i % 4) * 3, C + sin(a) * 64, 6 + i % 3, i, 6)


def flat(g, x0, z0, x1, z1, top=G + 4, m=PAVE):
    """A level piece for something that needs one, with a wall below it."""
    g.box(x0, G - 2, z0, x1, top - 1, z1, WALL); g.box(x0, top, z0, x1, top, z1, m); g.box(x0, top + 1, z0, x1, top + 15, z1, 'air')


def upper(g, x0, y, z0, x1, z1, n, wall):
    """More floors on a cottage, each with somebody's room in it, and a golden cap. y is the floor of the first one."""
    g.box(x0 - 1, y, z0 - 1, x1 + 1, y + 16, z1 + 1, 'air'); mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
    for i in range(n):
        Y = y + i * 5; g.box(x0 - 1, Y, z0 - 1, x1 + 1, Y, z1 + 1, f'{GT}_slab[type=top]'); g.hollow(x0, Y, z0, x1, Y + 5, z1, wall if i % 2 else (WALL if wall is AP else AP), floor='regions_unexplored:magnolia_planks')
        for x, z in ((x0, z0), (x0, z1), (x1, z0), (x1, z1)): g.box(x, Y + 1, z, x, Y + 5, z, CB)
        for f, x, z in (('south', mx, z1), ('north', mx, z0), ('west', x0, mz), ('east', x1, mz)): g.window(x, Y + 2, z, 3 if i % 2 else 1, 2, f, GLASS, CB if i % 2 else None, style='flat')
        g.bed(x0 + 1, Y + 1, z0 + 1, 'south', ('white', 'pink', 'light_blue', 'orange')[i % 4]); g.table(mx, Y + 1, mz, 1, 1, 'birch'); g.set(mx, Y + 2, mz, CANDLE); g.shelf(x1 - 2, Y + 1, z0 + 1, 2, 3, 'south')
    Y = y + n * 5; g.ladder(x1 - 1, y - 4, z1 - 1, n * 5, 'north'); g.box(x0 - 1, Y, z0 - 1, x1 + 1, Y, z1 + 1, GT)
    if n > 2: g.cyl(mx, Y + 1, mz, 3.4, 3, wall); g.cyl(mx, Y + 1, mz, 2.4, 3, 'air'); g.cyl(mx, Y + 4, mz, 4, 1, GT); g.dome(mx, Y + 5, mz, 3.6, GT, h=5); g.spire(mx, Y + 9, mz, 1, 5, GT)
    else: g.hip(x0, Y + 1, z0, x1, z1, GT, pitch=1.4); g.set(mx, next(q for q in range(Y + 14, Y, -1) if not g.free(mx, q, mz)) + 1, mz, 'lightning_rod')


def square(g):
    y = G + 4; S = C
    # the fountain
    g.cyl(S, y, S, 6, 1, M); g.fountain(S, y + 1, S, 5, M, lamp=LAMP); [bench(g, S + a, y + 1, S + b, f) for a, b, f in ((-8, 0, 'east'), (8, 0, 'west'))]
    for a in range(0, 360, 45): b = radians(a + 22.5); lamp(g, round(S + cos(b) * 12), y + 1, round(S + sin(b) * 12))
    # the forge, open to the square, and the practice yard behind it
    x0, x1, z0, z1 = S + 13, S + 23, S - 7, S + 3; flat(g, x0 - 1, z0 - 1, x1 + 1, z1 + 1); g.floor(x0, y, z0, x1, z1, 'smooth_stone', border=CB)
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, y + 1, z, x, y + 5, z, CB)
    g.box(x1, y + 1, z0, x1, y + 5, z1, WALL); g.box(x0, y + 1, z0, x1, y + 5, z0, WALL); g.box(x1, y + 1, S + 1, x1, y + 3, S + 2, 'air'); g.hip(x0, y + 6, z0, x1, z1, GT, pitch=.7); g.chimney(x1 - 2, y + 6, z0 + 2, 8, CB)
    g.set(x0 + 4, y + 1, S - 2, 'worldkeepers:forge'); g.box(x1 - 3, y + 1, z0 + 1, x1 - 1, y + 3, z0 + 2, 'bricks'); g.set(x1 - 2, y + 1, z0 + 2, 'campfire[lit=true]'); g.set(x1 - 2, y + 2, z0 + 2, 'air'); g.set(x1 - 3, y + 1, z0 + 3, 'blast_furnace[facing=south,lit=true]'); g.set(x0 + 2, y + 1, z0 + 1, 'grindstone[face=floor,facing=south]'); g.set(x0 + 4, y + 1, z0 + 1, 'smithing_table'); g.set(x0 + 5, y + 1, z0 + 1, 'crafting_table'); g.set(x0 + 7, y + 1, z0 + 1, 'stonecutter[facing=south]')
    g.set(x1 - 1, y + 1, S - 1, 'barrel[facing=up]'); [g.hanging_lamp(x, y + 6, S - 2, 1, LAMP) for x in (x0 + 2, x1 - 3)]; g.mark('npc:clement', x0 + 3, y + 1, S)
    a0, a1, b0, b1 = S + 25, S + 39, S - 8, S + 6; flat(g, a0, b0, a1, b1, m='sand'); g.walls(a0, y + 1, b0, a1, y + 1, b1, f'{CB}_wall'); g.box(a0, y + 1, S + 1, a0, y + 1, S + 2, 'air'); g.box(S + 24, y, S + 1, S + 24, y, S + 2, PAVE)
    for x, z in ((a1 - 2, b0 + 2), (a1 - 2, b0 + 6), (a1 - 2, b1 - 3)): g.box(x, y + 1, z, x, y + 2, z, 'hay_block'); g.set(x, y + 3, z, 'carved_pumpkin[facing=west]'); g.set(x - 1, y + 2, z, 'target') if z == b0 + 6 else None
    g.box(a0 + 2, y + 1, b0 + 1, a0 + 5, y + 1, b0 + 1, 'spruce_slab[type=top]'); g.ring(a0 + 6, y, S - 1, 3, 'red_sand'); g.mark('npc:verity', a0 + 3, y + 1, S - 1); [lamp(g, x, y + 1, z, 2) for x, z in ((a0 + 1, b1 - 1), (a1 - 1, b0 + 1))]
    # the bakery with the kitchen everybody may use
    x0, x1, z0, z1 = S - 23, S - 13, S - 7, S + 3; flat(g, x0 - 1, z0 - 1, x1 + 1, z1 + 1); g.hollow(x0, y, z0, x1, y + 5, z1, AP, floor='birch_planks'); [g.box(x, y + 1, z, x, y + 5, z, CB) for x in (x0, x1) for z in (z0, z1)]; g.hip(x0, y + 6, z0, x1, z1, SL, pitch=.7); g.chimney(x0 + 2, y + 6, z0 + 2, 8, 'bricks'); g.arch(x1, y + 1, S - 2, 3, 4, CB, 'east')
    for z in (z0 + 2, z1 - 1): g.window(x1, y + 2, z, 1, 3, 'east', GLASS, CB)
    g.set(x0 + 1, y + 1, S - 4, 'farmersdelight:stove[facing=east,lit=true]'); g.set(x0 + 1, y + 1, S - 3, 'farmersdelight:stove[facing=east,lit=true]'); g.set(x0 + 1, y + 2, S - 4, 'farmersdelight:cooking_pot[facing=east]'); g.set(x0 + 1, y + 2, S - 3, 'farmersdelight:skillet[facing=east]'); g.set(x0 + 1, y + 1, S - 2, 'birch_planks'); g.set(x0 + 1, y + 2, S - 2, 'farmersdelight:cutting_board[facing=east]'); g.set(x0 + 1, y + 1, S - 1, 'water_cauldron[level=3]')
    g.box(x0 + 5, y + 1, z0 + 1, x0 + 5, y + 1, z0 + 3, 'birch_planks'); g.set(x0 + 5, y + 2, z0 + 1, 'cake'); g.set(x0 + 5, y + 2, z0 + 3, CANDLE); g.set(x0 + 3, y + 1, z0 + 1, 'smoker[facing=south,lit=true]'); g.crates(x1 - 2, y + 1, z1 - 2, 4, mix(('hay_block', 1), ('barrel[facing=up]', 2))); g.hanging_lamp(S - 18, y + 5, S - 2, 1, LAMP); g.mark('npc:remember', S - 16, y + 1, S - 1)
    # Comfort's house: the yellow door
    x0, x1, z0, z1 = S - 20, S - 12, S + 9, S + 17; flat(g, x0 - 1, z0 - 1, x1 + 1, z1 + 1); cottage(g, x0, y, z0, x1, z1, 4, 'east', WALL, GT); [g.set(x1, y + k, S + 13, f'bamboo_door[facing=west,half={h},hinge=left,open=false]') for k, h in ((1, 'lower'), (2, 'upper'))]
    g.box(x1, y + 1, S + 12, x1, y + 3, S + 12, 'yellow_wool'); g.box(x1, y + 1, S + 14, x1, y + 3, S + 14, 'yellow_wool'); g.set(x1, y + 3, S + 13, 'yellow_wool'); g.mark('npc:comfort', S - 10, y + 1, S + 15); bench(g, S - 10, y + 1, S + 11, 'east'); beds(g, [(x1 + 1, z) for z in (S + 10, S + 16, S + 17)], y)
    # table and anvil under a golden roof
    gx, gz = S + 17, S + 13; flat(g, gx - 6, gz - 6, gx + 6, gz + 6); gazebo(g, gx, y + 1, gz, 5, 6); g.mark('enchanting', gx, y + 1, gz); g.mark('anvil', gx + 3, y + 1, gz); g.set(gx - 3, y + 1, gz, 'lectern[facing=west]')
    # the capsule machine and the big lamp
    flat(g, S - 20, S - 21, S - 12, S - 13); g.mark('gacha', S - 16, y + 1, S - 17); flat(g, S + 7, S - 23, S + 15, S - 15); g.mark('waystation', S + 11, y + 1, S - 19)


def town(g):
    y2 = G + 2
    for x0, z0, x1, z1, door, h, wall, tall in ((C + 9, C + 33, C + 17, C + 40, 'west', 5, AP, 1), (C - 17, C + 33, C - 9, C + 40, 'east', 4, WALL, 2), (C + 23, C + 25, C + 31, C + 32, 'south', 4, WALL, 3), (C - 32, C + 24, C - 24, C + 31, 'south', 5, AP, 2),
                                                (C + 24, C - 32, C + 32, C - 24, 'south', 4, AP, 3), (C + 8, C - 41, C + 16, C - 33, 'west', 4, WALL, 2), (C - 41, C + 8, C - 33, C + 16, 'north', 4, WALL, 3), (C - 34, C - 31, C - 26, C - 24, 'south', 4, AP, 3), (C - 42, C - 14, C - 34, C - 6, 'east', 4, WALL, 2)):
        g.box(x0 - 1, y2 - 3, z0 - 1, x1 + 1, y2, z1 + 1, PAVE); g.box(x0 - 2, y2 + 1, z0 - 2, x1 + 2, y2 + 14, z1 + 2, 'air'); cottage(g, x0, y2, z0, x1, z1, h, door, wall, GT); upper(g, x0, y2 + h + 1, z0, x1, z1, tall, wall)
    for a in range(0, 360, 15):
        b = radians(a + 4); x, z = round(C + cos(b) * 50), round(C + sin(b) * 50)
        if abs(x - C) > 6: g.bush(x, G + 1, z, HEDGE, 1.6) if a % 2 else a % 45 == 0 and lamp(g, x, G + 1, z) or a % 45 and beds(g, [(x + i, z + j) for i in (-1, 0, 1) for j in (-1, 0, 1)], G)
    for i, (a, r, h, R_, door) in enumerate(((40, 50.5, 34, 4, 'north'), (139, 50.5, 42, 4.2, 'north'), (178, 50.5, 30, 3.4, 'east'), (-46, 50.5, 44, 4.2, 'south'), (-136, 50.5, 38, 4, 'south'), (4, 50.5, 28, 3.4, 'west'))):
        b = radians(a); x, z = round(C + cos(b) * r), round(C + sin(b) * r); g.tower(x, G, z, R_, h, WALL, roof=GT, floors=7, trim=GT, floor='birch_planks', door=door); g.set(x, G + h + round(R_ * 2.3) + 5, z, SHINE)
        [g.window(x + o[0] * round(R_), G + k, z + o[1] * round(R_), 1, 3, f, GLASS, None) for k in range(9, h - 6, 14) for f, o in (('south', (0, 1)), ('north', (0, -1)), ('east', (1, 0)), ('west', (-1, 0)))]
    # garden beds: farmland and water, for everybody
    x0, z0 = C + 4, C + 46; [g.box(x, G, z0, x + 1, G, z0 + 5, 'farmland[moisture=7]') for x in (C + 6, C + 9)]; g.box(C + 8, G, z0, C + 8, G, z0 + 5, 'water'); g.box(C + 5, G, z0 - 1, C + 11, G, z0 - 1, CB); g.box(C + 5, G, z0 + 6, C + 11, G, z0 + 6, CB); g.box(C + 5, G, z0, C + 5, G, z0 + 5, CB); g.box(C + 11, G, z0, C + 11, G, z0 + 5, CB)
    [g.set(x, G + 1, z, 'wheat[age=7]') for x in (C + 6, C + 7) for z in range(z0, z0 + 3)]; [g.set(x, G + 1, z, 'carrots[age=7]') for x in (C + 9, C + 10) for z in range(z0 + 3, z0 + 6)]; g.set(C + 12, G + 1, z0 + 2, 'composter')
    # the place for the Palace Portal, seven wide and seven high
    flat(g, C - 22, C - 45, C - 10, C - 36, G + 2); g.box(C - 20, G + 2, C - 41, C - 12, G + 2, C - 41, GT); [lamp(g, x, G + 3, z) for x in (C - 21, C - 11) for z in (C - 44, C - 37)]; g.mark('portal_place', C - 16, G + 3, C - 41); g.mark('sign:Free place for a portal, seven wide and seven high', C - 13, G + 3, C - 37)
    # bridges, to the gate in the south and to the White Dome in the north
    for dz, f in ((1, 'south'), (-1, 'north')):
        g.bridge((C, G, C + dz * 54), (C, G, C + dz * 75), M, 7, f'{M}_wall', lamps=LAMP); [g.line((C + s * 3, G - 1, C + dz * 72), (C + s * 3, G - 13, C + dz * 55), CB, .8) for s in (-1, 1)]
        for s in (-6, 6): x, z = C + s, C + dz * 54; g.box(x - 1, G + 1, z - 1, x + 1, G + 12, z + 1, WALL); g.spire(x, G + 12, z, 2.4, 9, GT); g.set(x, G + 6, z + dz * 2, LAMP)
        z = C + dz * 54; g.box(C - 5, G + 8, z, C + 5, G + 9, z, M); g.box(C - 5, G + 10, z, C + 5, G + 10, z, GT); g.set(C, G + 11, z, f'white_statue[facing={f}]')


def gardens_in_the_air(g):
    """Four round gardens on clouds of their own. Nobody gets there without wings."""
    for i, (a, y) in enumerate(((52, G + 24), (128, G + 34), (-52, G + 40), (-128, G + 28))):
        b = radians(a); x, z = round(C + cos(b) * 66), round(C + sin(b) * 66); cloud(g, x, y - 5, z, 8.5, i, 8); g.cyl(x, y - 1, z, 7.4, 1, M); g.cyl(x, y, z, 7.4, 1, LAWN); g.ring(x, y, z, 7.4, GT); gazebo(g, x, y + 1, z, 4, 5); [g.soft(round(x + cos(k) * 6.4), y + 1, round(z + sin(k) * 6.4), FLOWERS[k % 4]) for k in range(12)]


def gate(g):
    """Where one arrives: Patience's roses, the frame that leads back, and the bridge into the city."""
    z0, z1 = 148, 192; g.box(C - 16, G, z0, C + 16, G, z1, LAWN); g.box(C - 16, G - 3, z0, C + 16, G - 1, z1, 'dirt'); g.box(C - 5, G, z0, C + 5, G, z1 - 8, PAVE); g.box(C, G, z0, C, G, z1 - 8, GT); g.cyl(C, G, 174, 9, 1, PAVE); g.ring(C, G, 174, 9, GT)
    for s in (-1, 1):
        for z in (152, 160): x = C + s * 8; g.box(x - 1, G + 1, z - 1, x + 1, G + 2, z + 1, CB); g.set(x, G + 3, z, f'white_statue[facing={"east" if s < 0 else "west"}]')
        lamp(g, C + s * 6, G + 1, 156); lamp(g, C + s * 6, G + 1, 166); lamp(g, C + s * 10, G + 1, 180)
    [g.box(x0, G + 1, 148, x1, G + 1, 148, f'{M}_wall') for x0, x1 in ((C - 16, C - 5), (C + 5, C + 16))]
    # the roses, and the hedge around them
    g.box(C + 9, G + 1, 163, C + 15, G + 1, 173, HEDGE); g.box(C + 10, G + 1, 164, C + 14, G + 1, 172, 'air'); g.box(C + 9, G + 1, 167, C + 9, G + 1, 169, 'air'); beds(g, [(x, z) for x in (C + 11, C + 13) for z in range(164, 173)], G, ('everwell_rose', 'everwell_rose', 'white_tulip')); g.set(C + 12, G + 1, 172, 'water_cauldron[level=3]'); g.mark('npc:patience', C + 6, G + 1, 169)
    [g.set(C - 14 + k % 3 * 2, G + 1, 164 + k // 3 * 2, 'waitfruit_bush') for k in range(6)]; bench(g, C - 9, G + 1, 172, 'east'); g.tree(C - 13, G + 1, 178, 'cherry', 8); g.tree(C + 14, G + 1, 180, 'cherry', 7)
    g.mark('spawn', C, G + 1, 172); g.mark('point:first_sight', C, G + 1, 172); g.mark('portal_back', C, G + 1, 183); g.box(C - 5, G, 180, C + 5, G, 187, PAVE)
    # a cliff beside the gate with brown veins one sees at once
    g.where(C - 34, G - 3, 150, C - 17, G + 9, 168, lambda X, Y, Z: ((X - C + 26) / 8.) ** 2 + ((Z - 159) / 9.) ** 2 + ((Y - G) / 8.) ** 2 + g.noise(X + Y, Z - Y, 5, 9) * .25 < 1, ROCK)
    rng = np.random.default_rng(5); A = np.argwhere(g.a[C - 34:C - 16, G + 1:G + 6, 150:169] > 1) + (C - 34, G + 1, 150); open_ = [p for p in A if any(g.free(p[0] + d, p[1], p[2] + e) for d, e in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for p in rng.permutation(len(open_))[:44]: g.set(*(int(v) for v in open_[p]), 'bell_vein')


@build('sky_town', size=(151, 140, 198), base=(75, G, 75), front='north')
def sky_town(g):
    ground(g); town(g); square(g); gardens_in_the_air(g); gate(g)
    g.rail(C - 60, G, C - 60, C + 60, G + 5, C + 60, f'{M}_wall', deep=5)


# --- the White Dome ---------------------------------------------------------------------------------------------------
@build('white_dome', size=(97, 126, 113), base=(48, 4, 48), front='south')
def white_dome(g):
    """The highest building of the city. A round hall with nothing in it but light, an altar and room to fight. The roof is open."""
    c, y = 48, 4; D = lambda X, Z: np.hypot(X - c, Z - c); T = lambda X, Z: np.arctan2(Z - c, X - c)
    g.cyl(c, y - 3, c, 47, 3, ROCK); g.cyl(c, y, c, 47, 1, PAVE); g.ring(c, y, c, 47, GT)
    for i in range(6): g.cyl(c, y + 1 + i, c, 42 - i * 1.5, 1, M if i % 2 else CB)
    f = y + 6; g.cyl(c, f, c, 34.5, 1, PAVE); g.cyl(c, f + 1, c, 34.5, 100, 'air')
    # the drum: sixteen arches, golden glass above them
    g.where(c - 32, f + 1, c - 32, c + 32, f + 30, c + 32, lambda X, Y, Z: abs(D(X, Z) - 29) < 1.8, WALL)
    for k in range(16):
        a = k * pi / 8; q = lambda r, w: (round(c + cos(a) * r - sin(a) * w), round(c + sin(a) * r + cos(a) * w))
        for r in (27, 28, 29, 30, 31):
            for w in range(-3, 4):
                x, z = q(r, w * .8); top = 11 - (abs(w) == 3) * 2 - (abs(w) == 2)
                g.box(x, f + 1, z, x, f + top, z, 'air') if k % 4 == 0 else g.box(x, f + 3, z, x, f + top, z, GLASS if r == 29 else 'air'); g.box(x, f + 15, z, x, f + 26 - abs(w), z, GLASS if r == 29 else 'air')
    for k in range(16): a = (k + .5) * pi / 8; x, z = c + cos(a) * 32.4, c + sin(a) * 32.4; g.cyl(x, f + 1, z, 1.5, 29, M); g.cyl(x, f + 1, z, 2, 2, GT); g.cyl(x, f + 29, z, 2, 2, GT)
    for h in (13, 28): g.where(c - 34, f + h, c - 34, c + 34, f + h, c + 34, lambda X, Y, Z: abs(D(X, Z) - 29) < 2.8, GT)
    # the dome with the hole in its middle
    g.cyl(c, f + 31, c, 35, 2, M, t=8); g.where(c - 36, f + 33, c - 36, c + 36, f + 72, c + 36, lambda X, Y, Z: (abs(np.sqrt(D(X, Z) ** 2 + ((Y - f - 33) * .86) ** 2) - 31.4) < 1.5) & (D(X, Z) > 9.6), mix((M, 9), ('calcite', 2)))
    g.where(c - 36, f + 33, c - 36, c + 36, f + 72, c + 36, lambda X, Y, Z: (np.sqrt(D(X, Z) ** 2 + ((Y - f - 33) * .86) ** 2) > 31.6) & (np.sqrt(D(X, Z) ** 2 + ((Y - f - 33) * .86) ** 2) < 33.4) & (D(X, Z) > 9.6) & (abs((T(X, Z) / (pi / 8) + .5) % 1 - .5) * D(X, Z) * pi / 8 < 1.1), GT)
    top = next(h for h in range(f + 72, f + 33, -1) if not g.free(c + 11, h, c)); g.cyl(c, top, c, 12, 3, GT, t=2.4); colonnade(g, c, top + 2, c, 11, 9, 12); g.cyl(c, top + 10, c, 12.4, 2, GT, t=3); [g.spire(round(c + cos(k * pi / 6) * 11), top + 12, round(c + sin(k * pi / 6) * 11), 1.4, 9 if k % 3 else 14, GT) for k in range(12)]
    # the floor
    g.cyl(c, f, c, 27, 1, M); g.where(c - 27, f, c - 27, c + 27, f, c + 27, lambda X, Y, Z: (D(X, Z) < 26) & ((X // 2 + Z // 2) % 2 == 0), 'polished_diorite')
    for r in (26, 17, 8): g.ring(c, f, c, r, GT)
    g.where(c - 27, f, c - 27, c + 27, f, c + 27, lambda X, Y, Z: (D(X, Z) < 26) & (D(X, Z) > 8) & (abs((T(X, Z) / (pi / 4) + .5) % 1 - .5) * D(X, Z) * pi / 4 < .6), GT); [g.set(round(c + cos(a) * 21), f, round(c + sin(a) * 21), LAMP) for a in np.arange(0, 2 * pi, pi / 8)]; [g.set(round(c + cos(a) * 12), f, round(c + sin(a) * 12), LAMP) for a in np.arange(pi / 8, 2 * pi, pi / 4)]
    g.cyl(c, f + 1, c, 2.4, 1, M); g.ring(c, f + 1, c, 2.4, GT); g.mark('altar', c, f + 2, c); g.mark('boss:iron_frame', c, f + 1, c - 12)
    for k in range(4): a = k * pi / 2 + pi / 4; x, z = round(c + cos(a) * 25), round(c + sin(a) * 25); g.cyl(x, f + 1, z, 1, 1, CB); g.set(x, f + 2, z, 'white_statue')
    # four slim towers, the big stair to the south, warders on it
    for k in range(4): a = k * pi / 2 + pi / 4; x, z = round(c + cos(a) * 41), round(c + sin(a) * 41); g.cyl(x, y + 1, z, 3.4, 52, WALL); g.cyl(x, y + 1, z, 4.4, 3, CB); [g.cyl(x, h, z, 4, 1, GT) for h in (y + 18, y + 35, y + 52)]; g.spire(x, y + 53, z, 3.6, 16, GT); [g.box(x + d, y + 8, z + e, x + d, y + 48, z + e, GLASS) for d, e in ((3, 0), (-3, 0), (0, 3), (0, -3))]
    g.box(c - 6, y + 1, c + 28, c + 6, y + 14, c + 46, 'air'); g.stairs(c, y + 1, c + 41, 6, M, 'north', 11); g.box(c - 5, y + 1, c + 27, c + 5, f, c + 35, M); g.box(c - 4, f + 1, c + 24, c + 4, f + 9, c + 35, 'air'); g.box(c, f, c + 26, c, f, c + 35, GT)
    for s in (-7, 7): g.box(c + s, y + 1, c + 30, c + s, y + 7, c + 41, WALL); [lamp(g, c + s, y + 8, z, 2) for z in (c + 32, c + 40)]
    g.box(c - 6, y, c + 42, c + 6, y, c + 64, PAVE); g.box(c, y, c + 42, c, y, c + 64, GT); [lamp(g, c + s, y + 1, z) for s in (-6, 6) for z in (c + 49, c + 58)]
    [g.mark('foe:warder', c + s, y + 1, c + 50) for s in (-3, 3)]; g.box(c + 10, y - 2, c + 50, c + 22, y, c + 62, PAVE); g.mark('waystation', c + 16, y + 1, c + 56)
    for k in range(8): a = k * pi / 4 + .39; cloud(g, c + cos(a) * 37, y + 62, c + sin(a) * 37, 5, k, 4)


# --- the Sewing House -------------------------------------------------------------------------------------------------
@build('sewing_house', size=(45, 48, 45), base=(22, 2, 20))
def sewing_house(g):
    """Three floors of cloth, thread and coats that were never finished. The attic has no stair: one climbs over the roof."""
    y = 2; x0, x1, z0, z1 = 7, 37, 7, 29; F = (y, y + 7, y + 14); top = y + 20; g.box(3, y, 3, 41, y, 33, PAVE); g.box(3, 0, 3, 41, y - 1, 33, 'dirt')
    for i, f in enumerate(F):
        g.hollow(x0, f, z0, x1, f + 6, z1, (WALL, AP, WALL)[i], floor='regions_unexplored:magnolia_planks'); [g.box(x, f + 1, z, x, f + 6, z, CB) for x in (x0, 17, 27, x1) for z in (z0, z1)]; [g.box(x, f + 1, z, x, f + 6, z, CB) for x in (x0, x1) for z in (18,)]
        g.box(x0 - 1, f + 6, z0 - 1, x1 + 1, f + 6, z1 + 1, GT); g.box(x0 + 1, f + 6, z0 + 1, x1 - 1, f + 6, z1 - 1, 'birch_planks')
        for x in (12, 22, 32): [g.window(x, f + 2, z, 3, 3, s, GLASS, CB) for z, s in ((z0, 'north'), (z1, 'south')) if not (i == 0 and x == 22 and z == z1)]
        for z in (12, 24): [g.window(x, f + 2, z, 3, 3, s, GLASS, CB) for x, s in ((x0, 'west'), (x1, 'east'))]
        for x in (13, 22, 31): [g.set(x, f + 5, z, LAMP) for z in (12, 24)]
    g.arch(22, y + 1, z1, 3, 4, GT, 'south'); g.box(16, y + 5, z1 + 1, 28, y + 5, z1 + 3, SL); [g.column(x, y + 1, z1 + 3, 4, M, cap=GT) for x in (17, 27)]
    # stairs from floor to floor, one at each end
    g.stairs(30, y + 1, 10, 7, 'birch_planks', 'west', 3); g.box(24, F[1], 9, 30, F[1], 11, 'air'); g.stairs(30, y + 1, 10, 7, 'birch_planks', 'west', 3); g.rail(22, F[1], 8, 32, F[1], 13, 'birch_fence')
    g.stairs(14, F[1] + 1, 26, 7, 'birch_planks', 'east', 3); g.box(14, F[2], 25, 20, F[2], 27, 'air'); g.stairs(14, F[1] + 1, 26, 7, 'birch_planks', 'east', 3); g.rail(12, F[2], 23, 22, F[2], 28, 'birch_fence')
    # what one searches: seven here, one in the attic
    for x, f, z, m in ((10, F[0], 26, 'coat_stand'), (34, F[0], 25, 'coat_basket'), (10, F[0], 10, 'coat_basket'), (34, F[1], 12, 'coat_stand'), (10, F[1], 11, 'coat_basket'), (34, F[2], 26, 'coat_stand'), (10, F[2], 10, 'coat_basket')): g.set(x, f + 1, z, m); g.mark('search', x, f + 1, z)
    # ground floor: looms and bales. First floor: long tables. Second: thread
    for x, z in ((16, 12), (16, 22), (28, 18), (28, 25)): g.set(x, y + 1, z, 'loom[facing=south]'); g.set(x + 1, y + 1, z, ('white', 'yellow', 'light_blue', 'pink')[(x + z) % 4] + '_wool')
    for x, z, c in ((8, 15, 'white'), (8, 16, 'orange'), (36, 17, 'white'), (36, 18, 'light_blue'), (36, 19, 'pink'), (13, 8, 'yellow')): g.box(x, y + 1, z, x, y + 1 + (x + z) % 2, z, f'{c}_wool')
    f = F[1]; [(g.box(x, f + 1, 15, x + 6, f + 1, 16, 'birch_slab[type=top]'), g.set(x + 1, f + 2, 15, CANDLE), g.box(x + 3, f + 2, 15, x + 5, f + 2, 16, 'white_carpet'), [g.chair(x + k, f + 1, 17, 'north', 'birch') for k in (1, 4)]) for x in (13, 25)]; [g.box(33, f + 1, z, 35, f + 4, z, 'bookshelf') for z in (28,)]
    f = F[2]
    for x, z, c in ((14, 11, 'yellow'), (20, 11, 'white'), (26, 11, 'light_blue'), (32, 11, 'pink'), (26, 19, 'yellow'), (32, 19, 'white')): g.cyl(x, f + 1, z, 1.3, 1, 'birch_planks'); g.cyl(x, f + 2, z, .8, 2, f'{c}_wool'); g.cyl(x, f + 4, z, 1.3, 1, 'birch_slab[type=bottom]')
    # over the roof: a door in the north wall, a balcony, a ladder, then up the steps of the roof to the window
    g.box(21, f + 1, z0, 23, f + 3, z0, 'air'); g.box(19, f, z0 - 4, 25, f, z0 - 1, M); g.railing([(19, f + 1, z0 - 1), (19, f + 1, z0 - 4), (25, f + 1, z0 - 4), (25, f + 1, z0 - 1)], f'{M}_wall')
    g.gable(x0, top + 1, z0, x1, z1, SL, 'x', wall=AP); g.box(x0, top, z0, x1, top, z1, 'birch_planks')
    inside = lambda X, Y, Z: (Y - top - 1 < np.minimum(Z - z0, z1 - Z)) & (X > x0) & (X < x1); g.where(x0, top + 1, z0, x1, top + 13, z1, inside, 'air')
    g.box(24, f + 1, z0 - 1, 24, f + 6, z0 - 1, 'ladder[facing=north]'); g.box(24, f + 6, z0 - 1, 24, f + 6, z0 - 1, 'ladder[facing=north]'); g.box(23, f + 7, z0 - 1, 25, f + 10, z0 - 1, 'air'); g.set(24, f + 7, z0 - 1, 'ladder[facing=north]')
    g.set(24, top + 1, z0, SL)  # holds the ladder
    g.box(20, top + 5, z0 + 3, 24, top + 9, z0 + 7, AP); g.gable(20, top + 10, z0 + 3, 24, z0 + 7, GT, 'z', wall=AP); g.box(21, top + 5, z0 + 3, 23, top + 8, z0 + 8, 'air'); g.box(21, top + 4, z0 + 3, 23, top + 4, z0 + 4, SL)
    [g.box(21, top + 4 - k, z0 + 5 + k, 23, top + 4 - k, z0 + 5 + k, 'birch_stairs[facing=north]') for k in range(4)]; [g.box(21, top + 5 - k, z0 + 5 + k, 23, top + 8, z0 + 5 + k, 'air') for k in range(4)]
    g.set(14, top + 1, 18, 'chest[facing=east]'); g.mark('extra:false_heaven:running_stitch', 14, top + 1, 18); g.mark('find:attic_chest', 14, top + 1, 18); g.set(30, top + 1, 18, 'coat_stand'); g.mark('search', 30, top + 1, 18); [g.set(x, top + 7, 18, LAMP) for x in (12, 22, 32)]; [g.box(x, top + 8, 18, x, top + 10, 18, 'chain[axis=y]') for x in (12, 22, 32)]
    g.crates(18, top + 1, 21, 4, mix(('white_wool', 2), ('barrel[facing=up]', 1))); g.crates(27, top + 1, 14, 3, mix(('yellow_wool', 1), ('white_wool', 1)))
    for who, x, h, z in (('gold_mender', 22, F[0], 20), ('gold_mender', 14, F[0], 16), ('gold_mender', 22, F[1], 20), ('gold_mender', 30, F[1], 22), ('gold_mender', 17, F[2], 17), ('gilder', 29, F[2], 23)): g.mark(f'foe:{who}', x, h + 1, z)
    # a needle and thread over the door, as tall as a house, so that one knows the house from afar
    g.line((40, y + 1, 32), (40, y + 34, 32), GT, .8); g.ring(40, y + 37, 32, 3, GT, axis='z'); g.line((40, y + 37, 32), (34, top + 8, 24), 'yellow_wool'); g.box(40, y, 32, 40, y + 1, 32, CB); g.cyl(40, y, 32, 2, 2, CB)
    g.box(4, y, 34, 40, y, 44, PAVE); g.box(4, 0, 34, 40, y - 1, 44, 'dirt'); g.mark('waystation', 10, y + 1, 39); [lamp(g, x, y + 1, 36) for x in (19, 25)]; beds(g, [(x, 32) for x in range(5, 16)] + [(x, 32) for x in range(29, 38)], y)


# --- the White Gardens ------------------------------------------------------------------------------------------------
def topiary(g, x, y, z, r=2): g.box(x, y, z, x, y + 2, z, 'birch_log[axis=y]'); g.sphere(x, y + 2 + r, z, r, HEDGE)
def garden(g, seed):
    y, c = 1, 30; rng = np.random.default_rng(seed); g.cyl(c, 0, c, 29, 1, 'dirt'); g.cyl(c, y, c, 29, 1, LAWN); g.path([(c, y, 2), (c, y, 58)], PAVE, 3); g.path([(2, y, c), (58, y, c)], PAVE, 3); g.ring(c, y, c, 17, PAVE, t=2.4)
    for k in range(96):  # a hedge around it with four gates
        a = k * pi / 48; x, z = round(c + cos(a) * 28), round(c + sin(a) * 28); min(abs(x - c), abs(z - c)) > 3 and g.box(x, y + 1, z, x, y + 2, z, HEDGE)
    for a in (0, 90, 180, 270): b = radians(a); [g.box(round(c + cos(b) * 28 - sin(b) * s), y + 1, round(c + sin(b) * 28 + cos(b) * s), round(c + cos(b) * 28 - sin(b) * s), y + 3, round(c + sin(b) * 28 + cos(b) * s), M) or g.set(round(c + cos(b) * 28 - sin(b) * s), y + 4, round(c + sin(b) * 28 + cos(b) * s), LAMP) for s in (-3, 3)]
    gazebo(g, c, y + 1, c, 5, 6, SL if seed % 2 else GT)
    for i, a in enumerate((45, 135, 225, 315)):
        b = radians(a); x, z = round(c + cos(b) * 11), round(c + sin(b) * 11); beds(g, [(x + p, z + q) for p in range(-2, 3) for q in range(-2, 3) if (p + q) % 2 == 0], y); X, Z = round(c + cos(b) * 22), round(c + sin(b) * 22)
        if (i + seed) % 2: [g.set(X + p, y + 1, Z + q, 'waitfruit_bush') for p in (-3, -1, 1, 3) for q in (-3, -1, 1, 3) if hypot(X + p - c, Z + q - c) < 26]
        else: topiary(g, X - 2, y + 1, Z + 2); topiary(g, X + 3, y + 1, Z - 2, 1); g.mark('foe:topiary_lion', X + 1, y + 1, Z + 1); [g.set(X + p, y + 1, Z + q, 'waitfruit_bush') for p, q in ((-3, -3), (0, -3), (3, 2), (0, 3))]
    [g.mark('mob:still_lamb:3', c + s * 9, y + 1, c - 14) for s in (-1, 1)]; [bench(g, c + a, y + 1, c + b, f) for a, b, f in ((3, 12, 'west'), (-3, -12, 'east'), (12, -3, 'south'), (-12, 3, 'north'))]
    for x, z, f in ((c - 14, c - 7, 'east'), (c + 14, c + 8, 'west')): g.set(x, y + 1, z, f'chest[facing={f}]'); g.mark('chest', x, y + 1, z)
    g.box(c + 4, y, 59, c + 14, y, 69, PAVE); g.box(c + 4, 0, 59, c + 14, 0, 69, 'dirt'); g.mark('waystation', c + 9, y + 1, 64); g.path([(c, y, 58), (c, y, 68)], PAVE, 3)
@build('gardens_1', size=(61, 24, 70), base=(30, 1, 35))
def gardens_1(g): garden(g, 1)
@build('gardens_2', size=(61, 24, 70), base=(30, 1, 35))
def gardens_2(g): garden(g, 2)


# --- the Wishing Fountain ---------------------------------------------------------------------------------------------
def wishing(g, home):
    """A round basin as big as a lake. In its middle three golden bowls, one over the other."""
    y, c = 8, 33; g.cyl(c, 0, c, 31, y, ROCK); g.cyl(c, y, c, 32, 1, PAVE); g.where(0, 1, 0, 66, y, 66, lambda X, Y, Z: np.hypot(X - c, Z - c) < 27 - (y - Y) * 1.1, 'water'); g.where(0, 1, 0, 66, 7, 66, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 28 - (y - Y) * 1.1) & (np.hypot(X - c, Z - c) >= 27 - (y - Y) * 1.1), M)
    g.where(0, y, 0, 66, y + 1, 66, lambda X, Y, Z: abs(np.hypot(X - c, Z - c) - 28) < 1, M); g.where(0, y + 1, 0, 66, y + 1, 66, lambda X, Y, Z: abs(np.hypot(X - c, Z - c) - 28) < .5, GT); g.box(0, y + 1, 0, 66, y + 1, 66, None)
    for h, r in ((0, 5), (7, 3.6), (13, 2.2)): g.cyl(c, y + h, c, r, 1, M); g.cyl(c, y + h + 1, c, r, 1, GT, t=1); g.cyl(c, y + h + 1, c, r - 1, 1, 'water')
    g.cyl(c, 1, c, 2, y, M); g.cyl(c, y, c, 1.2, 16, M); g.set(c, y + 17, c, 'white_statue'); g.set(c, y + 16, c, GT)
    for k in range(8): a = k * pi / 4; x, z = round(c + cos(a) * 30.5), round(c + sin(a) * 30.5); lamp(g, x, y + 1, z) if k % 2 else None; g.set(round(c + cos(a) * 14), 0, round(c + sin(a) * 14), 'sea_lantern')
    # a jetty for people with rods, south
    g.box(c - 2, y + 1, c + 12, c + 2, y + 1, c + 30, 'birch_slab[type=bottom]'); g.box(c - 2, y + 1, c + 27, c + 2, y + 1, c + 29, 'birch_slab[type=bottom]'); [g.box(x, 2, z, x, y, z, 'stripped_birch_log[axis=y]') for x in (c - 2, c + 2) for z in (c + 12, c + 18)]; [g.set(x, y + 2, z, 'birch_fence') for x in (c - 2, c + 2) for z in (c + 12, c + 18, c + 24)]; [g.set(x, y + 3, c + 12, LAMP) for x in (c - 2, c + 2)]
    g.set(c + 1, y + 2, c + 21, 'barrel[facing=up]') if home else None; [g.mark('mob:fountain_carp:2', c + a, y - 3, c + b) for a, b in ((-14, 4), (13, -8))]
    g.set(c - 31, y + 1, c, 'chest[facing=east]'); g.mark('chest', c - 31, y + 1, c); g.set(c, y + 1, c - 31, 'chest[facing=south]'); g.mark('chest', c, y + 1, c - 31); [bench(g, c + a, y + 1, c + b, f) for a, b, f in ((-6, 30, 'north'), (6, 30, 'north'))]
    g.box(c + 10, y, c + 31, c + 20, y, c + 41, PAVE); g.box(c + 10, y - 3, c + 31, c + 20, y - 1, c + 41, 'dirt'); g.box(c - 3, y, c + 31, c + 10, y, c + 36, PAVE); g.box(c - 3, y - 2, c + 31, c + 10, y - 1, c + 36, 'dirt'); g.mark('waystation', c + 15, y + 1, c + 36)
    if home: g.mark('npc:increase', c, y + 2, c + 15); g.set(c + 1, y + 2, c + 15, 'founders_bench[facing=west]')
@build('fountain_home', size=(67, 34, 75), base=(33, 8, 37))
def fountain_home(g): wishing(g, True)
@build('fountain_wild', size=(67, 34, 75), base=(33, 8, 37))
def fountain_wild(g): wishing(g, False)


# --- the Broken Stairs ------------------------------------------------------------------------------------------------
@build('broken_stairs', size=(67, 82, 77), base=(33, 56, 33))
def broken_stairs(g):
    """A hole in the land, as deep as a tower is high. The stair winds down its wall, and at the bottom the Sky Gold shines between clouds."""
    c, y = 33, 56; D = lambda X, Z: np.hypot(X - c, Z - c); g.where(0, 0, 0, 66, y, 66, lambda X, Y, Z: D(X, Z) < 32.5, ROCK); g.where(0, 5, 0, 66, y + 6, 66, lambda X, Y, Z: D(X, Z) < 23.4 + g.noise(X + Y, Z - Y, 9, 4) * .9, 'air')
    g.where(0, 2, 0, 66, 5, 66, lambda X, Y, Z: D(X, Z) < 23, 'storm_cloud'); turn = 34; ramp(g, c, c, 19.4, 23.4, 6, y, turn, M, a0=pi / 2, clear=6)
    # where the steps fell down lie loose stones
    for h0, h1 in ((13, 17), (24, 28), (35, 39), (45, 48)):
        for h in np.arange(h0, h1, .25):
            t = ((h - 6) / turn) % 1; a = pi / 2 + t * 2 * pi
            for r in np.arange(19.4, 23.8, .5):
                x, z = round(c + cos(a) * r), round(c + sin(a) * r)
                if abs(D(np.array(x), np.array(z)) - 21.4) < 2.4: g.box(x, int(h) - 1, z, x, int(h) + 1, z, 'air')
        for h in range(h0, h1):
            a = pi / 2 + ((h + .45 - 6) / turn % 1) * 2 * pi
            for r in np.arange(19.8, 23.4, .5): [g.set(round(c + cos(a + d) * r), h, round(c + sin(a + d) * r), 'loose_stone') for d in np.arange(-.09, .091, .02)]
    # white rocks beside the stair, near enough to mine
    for i in range(11): h = 11 + i * 4; a = pi / 2 + ((h - 5) / turn % 1) * 2 * pi; x, z = c + cos(a) * 16, c + sin(a) * 16; g.sphere(x, h + 1, z, 1.9 + i % 3 * .4, 'hanging_stone'); i % 3 == 0 and g.set(round(x), h + 4, round(z), 'still_daisy') if not g.free(round(x), h + 3, round(z)) else None
    for x, h, z in ((c, 20, c + 3), (c - 4, 34, c - 2), (c + 5, 45, c + 1)): rockball(g, x, h, z, 3, 5, LAWN, seed=h); g.set(x, h + 1, z, 'everwell_rose')
    # wind
    for h in (20, 31, 42, 52): a = pi / 2 + ((h - 6) / turn % 1) * 2 * pi; x, z = round(c + cos(a) * 23), round(c + sin(a) * 23); to = {0: 'east', 1: 'south', 2: 'west', 3: 'north'}[round(((a + pi) % (2 * pi)) / (pi / 2)) % 4]; Y = next((v for v in range(h - 2, h + 5) if g.free(x, v, z) or 'air' in (g.get(x, v, z) or 'air')), h); ribbon(g, x, Y, z, to)
    # the bottom: a ring of rock with gold in it
    g.where(0, 5, 0, 66, 6, 66, lambda X, Y, Z: (D(X, Z) > 13.5) & (D(X, Z) < 25), ROCK); rng = np.random.default_rng(3)
    for k in range(9): a = k * 2 * pi / 9 + .3; r = 17 if k % 2 else 15.5; x, z = c + cos(a) * r, c + sin(a) * r; hypot(x - c, z - c - 21) > 8 and g.sphere(x, 7, z, 1.8, ROCK); [g.set(round(x + rng.integers(-1, 2)), 7 + int(rng.integers(0, 2)), round(z + rng.integers(-1, 2)), 'raw_sky_gold_ore') for _ in range(5)] if hypot(x - c, z - c - 21) > 8 else None
    [g.set(round(c + cos(a) * 24), h, round(c + sin(a) * 24), 'raw_sky_gold_ore') for a in np.arange(0, 2 * pi, .5) for h in (8, 9) if (int(a * 2) + h) % 2]; [g.set(round(c + cos(a) * 18), 6, round(c + sin(a) * 18), LAMP) for a in np.arange(.2, 2 * pi, pi / 4)]
    x, z = c - 17, c; g.set(x, 7, z, 'chest[facing=east]'); g.mark('chest', x, 7, z); x, z = c + 17, c - 1; g.set(x, 7, z, 'chest[facing=west]'); g.mark('chest', x, 7, z)
    for who, a, r, h in (('chipped_cherub', 0, 10, 40), ('chipped_cherub', 2, 10, 30), ('chipped_cherub', 4, 10, 18), ('chipped_cherub', 5, 8, 48), ('faller', 1, 21, 38), ('faller', 3.4, 21, 24)): g.mark(f'foe:{who}', round(c + cos(a) * r), h, round(c + sin(a) * r))
    # the rim, the gate of the stair and the waystation
    g.where(0, y, 0, 66, y, 66, lambda X, Y, Z: (D(X, Z) >= 23) & (D(X, Z) < 32.5), LAWN); g.where(0, y, 0, 66, y, 66, lambda X, Y, Z: (D(X, Z) >= 23) & (D(X, Z) < 25), M)
    e = ((y - 6) / turn % 1) * 2 * pi + pi / 2
    for k in range(120):
        a = k * pi / 60; d = abs((a - e + pi) % (2 * pi) - pi)
        if d > .34: x, z = round(c + cos(a) * 24.4), round(c + sin(a) * 24.4); g.set(x, y + 1, z, f'{M}_wall')
    for d in (-.36, .36): x, z = round(c + cos(e + d) * 25.4), round(c + sin(e + d) * 25.4); g.box(x, y + 1, z, x, y + 7, z, M); g.set(x, y + 8, z, LAMP); g.set(x, y + 9, z, GT)
    x, z = round(c + cos(e) * 27), round(c + sin(e) * 27); ribbon(g, round(c + cos(e + .5) * 27), y + 1, round(c + sin(e + .5) * 27), 'west', 3); g.mark('sign:The Broken Stairs. Loose stones have gold cracks. Keep moving.', x, y + 1, z)
    g.box(c - 5, y, 66, c + 5, y, 76, PAVE); g.box(c - 5, y - 3, 66, c + 5, y - 1, 76, ROCK); g.box(c - 2, y, 57, c + 2, y, 66, PAVE); g.mark('waystation', c, y + 1, 71)
    for a, r in ((.6, 29), (2.4, 28), (3.7, 29)): g.column(round(c + cos(a) * r), y + 1, round(c + sin(a) * r), 5 + int(a), M, cap=CB)


# --- small things for the landscape -----------------------------------------------------------------------------------
@prefab('blossom_tree', (11, 13, 11))
def blossom_tree(g): g.tree(5, 0, 5, 'cherry', 8)
@prefab('topiary_ball', (5, 7, 5))
def topiary_ball(g): g.box(2, 0, 2, 2, 2, 2, 'birch_log[axis=y]'); g.sphere(2, 4, 2, 2, HEDGE)
@prefab('topiary_spiral', (5, 9, 5))
def topiary_spiral(g): g.box(2, 0, 2, 2, 8, 2, HEDGE); [g.set(2 + round(cos(k * .9) * (1.9 - k * .1)), k * .55, 2 + round(sin(k * .9) * (1.9 - k * .1)), HEDGE) for k in range(15)]; g.cyl(2, 0, 2, 2, 1, HEDGE)
@prefab('white_bench', (3, 2, 2))
def white_bench(g): g.set(0, 0, 0, 'founders_bench[facing=south]'); g.set(1, 0, 0, 'founders_bench[facing=south]')
@prefab('white_boulder', (6, 4, 6))
def white_boulder(g): g.sphere(3, 0, 3, 2.4, ROCK, squash=.8); g.sphere(1, 0, 4, 1.3, ROCK)
@prefab('bell_boulder', (7, 5, 7))
def bell_boulder(g): g.sphere(3, 0, 3, 3, ROCK, squash=.9); [g.set(*p, 'bell_vein') for p in ((1, 1, 2), (5, 1, 3), (3, 2, 1), (4, 1, 5), (2, 2, 4), (3, 1, 0))]
@prefab('gold_boulder', (7, 5, 7))
def gold_boulder(g): g.sphere(3, 0, 3, 2.8, ROCK, squash=.9); [g.set(*p, 'coin_heap') for p in ((1, 0, 1), (5, 0, 4), (6, 0, 3), (3, 2, 3), (2, 0, 6))]
@prefab('leaning_column', (7, 10, 5))
def leaning_column(g): g.box(0, 0, 1, 2, 0, 3, CB); g.line((1, 1, 2), (4, 8, 2), M, .6); g.set(5, 9, 2, f'{M}_stairs[facing=west,half=top]'); g.set(5, 0, 3, f'{M}_slab[type=bottom]')
@prefab('floating_rock', (9, 24, 9))
def floating_rock(g): rockball(g, 4, 20, 4, 3, 6, top=LAWN, seed=2); g.set(4, 21, 4, 'everwell_rose'); g.set(3, 21, 5, 'short_grass'); [g.set(*p, 'hanging_stone') for p in ((7, 13, 2), (7, 14, 2), (1, 12, 6), (6, 15, 7), (4, 3, 4), (4, 4, 4), (5, 3, 4))]
@prefab('white_statue_tall', (5, 9, 5))
def white_statue_tall(g): g.box(1, 0, 1, 3, 2, 3, CB); g.box(1, 2, 1, 3, 2, 3, GT); g.set(2, 3, 2, 'white_statue[facing=south]')
@prefab('birdbath', (3, 3, 3))
def birdbath(g): g.box(1, 0, 1, 1, 0, 1, f'{M}_wall'); g.box(0, 1, 0, 2, 1, 2, f'{M}_slab[type=top]'); g.set(1, 1, 1, 'water_cauldron[level=3]')
@prefab('party_table', (7, 4, 5))
def party_table(g): g.box(1, 0, 2, 1, 0, 2, 'birch_fence'); g.box(5, 0, 2, 5, 0, 2, 'birch_fence'); g.box(1, 1, 2, 5, 1, 2, 'smooth_quartz_slab[type=bottom]'); [g.set(x, 2, 2, m) for x, m in ((1, 'table_cups'), (3, 'table_pie'), (5, 'table_lights'))]; g.set(2, 0, 1, 'birch_stairs[facing=north]'); g.set(4, 0, 3, 'birch_stairs[facing=south]')
@prefab('garland', (11, 6, 3))
def garland(g):
    for x in (0, 10): g.box(x, 0, 1, x, 4, 1, 'birch_fence'); g.set(x, 5, 1, LAMP)
    [g.set(x, 4 - round(4 * (x / 10) * (1 - x / 10) * 1.6), 1, ('pink_wool', 'yellow_wool', 'light_blue_wool')[x % 3]) for x in range(1, 10)]
@prefab('ribbon_pole', (3, 7, 3))
def ribbon_pole(g): g.box(1, 0, 1, 1, 3, 1, f'{M}_wall'); g.set(1, 4, 1, 'wind_ribbon[facing=west]')


site('sky_town', 'Sky City Town', 0, 0, pad=20, id='town', icon='city', safe=True, known=True, hint='Safe. Everything you need stands around the square.')
site('white_dome', 'The White Dome', 215, 0, pad=8, icon='boss', known=True, hint='The highest building of the city. Ring the Sky Bell at the altar.')
site('fountain_home', 'The Wishing Fountain', 230, 118, pad=8, id='fountain', icon='drop', known=True, hint='A fountain as big as a lake. Harp Rays swim here.')
spread('gardens', ['gardens_1', 'gardens_2'], zones=['garden_land'], pad=8)
spread('fountain', ['fountain_wild'], zones=['garden_land'], pad=8)
spread('sewing_house', ['sewing_house'], zones=['garden_land'], pad=8)
spread('broken_stairs', ['broken_stairs'], zones=['loose_acre'], pad=8)
goods('sewing_house', heaps={'unfinished_coat': 8})
