"""The Bandit Fort and the Root Cellar room by room, and the small places of the land."""
import math
import numpy as np
import grid
from wk import *
from rooms import *
from firstmark_builds import F, tent, cart, TABLE

# --- the Bandit Fort: a wooden fort, open yards and huts --------------------------------------------------------------
YARD = mix(('coarse_dirt', 6), ('packed_mud', 3), ('dirt_path', 3), ('gravel', 1), ('rooted_dirt', 1))
BASE = mix(('cobblestone', 4), ('stone_bricks', 5), ('mossy_stone_bricks', 3), ('cracked_stone_bricks', 2), ('mossy_cobblestone', 2))
PLANK = mix(('spruce_planks', 9), ('dark_oak_planks', 1), ('stripped_spruce_wood', 1))
LOGS = ('spruce_log[axis=y]', 'stripped_spruce_log[axis=y]', 'dark_oak_log[axis=y]')
SIDES = {'N': ('z', 0), 'S': ('z', -1), 'W': ('x', 0), 'E': ('x', -1)}
FACE = {'N': 'south', 'S': 'north', 'W': 'east', 'E': 'west'}


def _doors(g, sides):
    X, _, Z = g.size; return sides.split() if any(c.isdigit() for c in sides) else [s + str(i) for s in sides for i in range((X if s in 'NS' else Z) // 15)]


def doorways(g, sides, post='stripped_dark_oak_log', torch=True, high=0):
    """Posts and a beam around every place where a door may come. sides: 'NESW', or 'N0 E1' in bigger rooms."""
    X, _, Z = g.size
    for s in _doors(g, sides):
        a, i = s[0], int(s[1:]) * 15; ax, q = SIDES[a]; q = q if q == 0 else (Z if ax == 'z' else X) - 1; n = 1 if q == 0 else -1; y = high
        at = (lambda u, v, d=0: (i + u, y + v, q + d * n)) if ax == 'z' else (lambda u, v, d=0: (q + d * n, y + v, i + u))
        for u in (5, 9):
            for v in (1, 2, 3, 4): g.set(*at(u, v), post + '[axis=y]')
        for u in range(5, 10): g.set(*at(u, 5), post + f"[axis={'x' if ax == 'z' else 'z'}]")
        for u in (6, 7, 8): g.set(*at(u, 4), post + f"[axis={'x' if ax == 'z' else 'z'}]")
        if torch:
            for u in (4, 10): g.set(*at(u, 3, 1), f'wall_torch[facing={FACE[a]}]')


def yard(g, doors='NESW', y1=5):
    """Trodden ground inside a palisade, open to the sky."""
    X, H, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, YARD)
    for x in range(X):
        for z in range(Z):
            if x in (0, X - 1) or z in (0, Z - 1):
                h = min(y1 + (x * 7 + z * 13) % 3, H - 2); g.box(x, 0, z, x, h, z, LOGS[(x * 3 + z) % 3]); g.set(x, h + 1, z, 'spruce_fence')
    doorways(g, doors)


def hut(g, doors='NESW', wall=PLANK, roof='reed_thatch', floor='spruce_planks', along='x'):
    """A long low house. The roof climbs half a block for every step and stays inside the eight blocks of the room."""
    X, _, Z = g.size; g.box(0, 0, 0, X - 1, 0, Z - 1, floor); g.walls(0, 1, 0, X - 1, 4, Z - 1, wall); g.walls(0, 1, 0, X - 1, 1, Z - 1, BASE)
    for x in range(0, X, 7):
        for z in (0, Z - 1): g.box(x, 1, z, x, 4, z, 'spruce_log[axis=y]')
    for z in range(0, Z, 7):
        for x in (0, X - 1): g.box(x, 1, z, x, 4, z, 'spruce_log[axis=y]')
    W, L = (Z, X) if along == 'x' else (X, Z); put = (lambda a, y, b, m: g.set(b, y, a, m)) if along == 'x' else (lambda a, y, b, m: g.set(a, y, b, m))
    for a in range(W):
        t = min(a, W - 1 - a, 5); y = 5 + t // 2; m = roof + ('_slab[type=top]' if t % 2 else '_slab[type=bottom]')
        for b in range(L): put(a, y, b, m)
        for b in (0, L - 1):
            for j in range(5, y): put(a, j, b, wall)
    for b in range(0, L, 7):
        for a in range(1, W - 1): put(a, 5 if min(a, W - 1 - a) > 1 else 4, b, f"spruce_log[axis={'z' if along == 'x' else 'x'}]")
        if 0 < b < L - 1: put(W // 2, 4, b, 'lantern[hanging=true]')
    doorways(g, doors)


def crates(g, *at):
    for i, (x, z, h) in enumerate(at):
        for y in range(1, h + 1): g.set(x, y, z, ('barrel[facing=up]', 'stripped_spruce_wood', 'barrel[facing=south]', 'spruce_planks')[(i + y) % 4])


def flag(g, x, z, h=6):
    g.box(x, 1, z, x, h, z, 'spruce_fence'); g.set(x, h + 1, z, 'spruce_fence')
    for i, m in ((1, 'black_wool'), (2, 'red_wool')): g.box(x + i, h - 1, z, x + i, h, z, m)


def bandits(g, *at):
    """x, z, one letter: b bandit, a archer, f footpad. y if they stand higher."""
    for x, z, k, *y in at: g.mark(x, y[0] if y else 1, z, 'foe:' + {'b': 'bandit', 'a': 'bandit_archer', 'f': 'footpad'}[k])


def gate(g, line, lever_a, lever_b):
    """A palisade across the yard with a gate in it, and a lever on each side."""
    x0, z0, x1, z1 = line; along = x0 == x1
    for q in range(z0 if along else x0, (z1 if along else x1) + 1):
        x, z = (x0, q) if along else (q, z0); h = 5 + q % 2; g.box(x, 0, z, x, h, z, LOGS[q % 3]); g.set(x, h + 1, z, 'spruce_fence')
    m = (z0 + z1) // 2 if along else (x0 + x1) // 2
    for q in range(m - 2, m + 3):
        x, z = (x0, q) if along else (q, z0)
        g.box(x, 1, z, x, 4, z, 'stripped_dark_oak_log[axis=y]' if abs(q - m) == 2 else f"fort_gate[facing={'east' if along else 'north'}]"); g.set(x, 5, z, f"stripped_dark_oak_log[axis={'z' if along else 'x'}]"); g.set(x, 6, z, 'spruce_fence' if q % 2 else 'air')
    for x, y, z, f in (lever_a, lever_b): g.set(x, y, z, f'gate_lever[facing={f}]')


@room('fort', 'gatehouse', kind='entrance')
def gatehouse(g):
    """Four stone towers and a cross of ways between them."""
    g.box(0, 0, 0, 14, 0, 14, YARD); g.walls(0, 1, 0, 14, 5, 14, PLANK)
    for x in (0, 11):
        for z in (0, 11): g.box(x, 0, z, x + 3, 6, z + 3, BASE); [g.set(x + i, 7, z + j, 'stone_brick_wall') for i in (0, 3) for j in (0, 3)]; g.set(x + 1 + (x == 0), 7, z + 1 + (z == 0), 'campfire[lit=true]')
    for q in (3, 7, 11): g.box(1, 6, q, 13, 6, q, 'spruce_log[axis=x]'); g.box(q, 6, 1, q, 6, 13, 'spruce_log[axis=z]')
    doorways(g, 'NESW', torch=False); g.set(7, 5, 7, 'lantern[hanging=true]')
    for x, z, f in ((4, 2, 'east'), (10, 2, 'west'), (4, 12, 'east'), (10, 12, 'west')): g.set(x, 3, z, f'wall_torch[facing={f}]')
    g.set(4, 1, 11, 'barrel[facing=up]'); g.set(4, 2, 11, 'candle[candles=3,lit=true]'); g.set(10, 1, 3, 'barrel[facing=up]'); g.set(10, 1, 4, 'barrel[facing=west]'); g.set(4, 1, 4, 'spruce_stairs[facing=west]'); bandits(g, (7, 7, 'b'))


@room('fort', 'first_yard', cells=(2, 1), always=True)
def first_yard(g):
    """Tents and a fire on one side, the store of the watch on the other, a gate between them."""
    yard(g); gate(g, (15, 1, 15, 13), (13, 1, 2, 'west'), (17, 1, 12, 'east'))
    tent(F(g, 3, 0, 3, 'east'), 'brown_wool'); tent(F(g, 3, 0, 12, 'east'), 'gray_wool'); g.set(8, 1, 7, 'campfire[lit=true]')
    for x, z, a in ((8, 4, 'x'), (11, 7, 'z')): g.box(x - (a == 'x'), 1, z - (a == 'z'), x + (a == 'x'), 1, z + (a == 'z'), f'stripped_spruce_log[axis={a}]')
    flag(g, 11, 12); crates(g, (12, 13, 2), (13, 13, 1), (13, 12, 1), (27, 2, 3), (28, 2, 2), (28, 3, 2), (28, 4, 1), (26, 2, 1)); g.box(19, 1, 2, 21, 2, 3, 'hay_block'); g.set(20, 3, 2, 'hay_block')
    g.box(25, 1, 10, 28, 1, 13, 'spruce_slab[type=top]'); g.set(24, 1, 12, 'spruce_stairs[facing=east]'); [g.box(x, 2, z, x, 4, z, 'spruce_fence') for x in (25, 28) for z in (10, 13)]; g.box(25, 5, 10, 28, 5, 13, 'awning_red_slab[type=bottom]'); g.set(27, 2, 13, 'chest[facing=north]'); g.mark(27, 2, 13, 'chest'); g.set(26, 4, 12, 'lantern[hanging=true]')
    bandits(g, (6, 8, 'b'), (10, 9, 'b'), (20, 7, 'b'), (24, 6, 'f'), (26, 11, 'a', 2))


@room('fort', 'second_yard', cells=(1, 2), always=True)
def second_yard(g):
    """Where they practise. The lever stands on a scaffold, above the archer's head."""
    yard(g); gate(g, (1, 15, 13, 15), (3, 5, 11, 'south'), (11, 1, 17, 'north'))
    g.box(1, 4, 9, 4, 4, 12, 'spruce_planks'); [g.box(x, 1, z, x, 3, z, 'spruce_log[axis=y]') for x in (1, 4) for z in (9, 12)]; g.box(4, 1, 10, 4, 4, 10, 'air'); g.box(4, 1, 11, 4, 3, 11, 'spruce_log[axis=y]'); g.box(4, 1, 10, 4, 4, 10, 'ladder[facing=north]'); g.set(4, 5, 12, 'spruce_fence'); g.set(4, 6, 12, 'lantern'); g.set(4, 5, 9, 'spruce_fence'); [g.set(x, 5, 9, 'spruce_fence') for x in (1, 2, 3)]
    for x in (3, 7, 11): g.set(x, 1, 2, 'oak_fence'); g.set(x, 2, 2, 'target'); g.set(x, 3, 2, 'hay_block')
    g.box(5, 1, 6, 9, 1, 6, 'stripped_spruce_log[axis=x]'); crates(g, (12, 12, 2), (13, 12, 1), (13, 13, 2), (12, 13, 1)); flag(g, 11, 9)
    for x, z in ((3, 19), (3, 23), (11, 21), (11, 25)): g.set(x, 1, z, 'spruce_fence'); g.set(x, 2, z, 'hay_block'); g.set(x, 3, z, 'carved_pumpkin[facing=south]'); g.set(x - 1, 2, z, 'spruce_fence'); g.set(x + 1, 2, z, 'spruce_fence')
    g.disc(7, 0, 22, 4, 'gravel'); g.box(1, 1, 27, 2, 2, 28, 'hay_block'); g.set(12, 1, 27, 'water_cauldron[level=3]'); g.mark(13, 1, 28, 'chest')
    bandits(g, (7, 9, 'b'), (10, 5, 'b'), (2, 10, 'a', 5), (7, 22, 'b'), (5, 26, 'b'), (10, 18, 'f'))


@room('fort', 'bunkhouse')
def bunkhouse(g):
    hut(g, along='z')
    for x, f in ((2, 'west'), (12, 'east')):
        for k, z in enumerate((2, 4, 10, 12)):
            c = ('red', 'green', 'brown', 'blue')[(k + x) % 4]; s = 1 if f == 'west' else -1
            g.set(x - s, 1, z, f'{c}_bed[facing={f},part=head]'); g.set(x, 1, z, f'{c}_bed[facing={f},part=foot]')
        for z in (3, 11): g.set(1 if x == 2 else 13, 1, z, 'barrel[facing=up]'); g.set(1 if x == 2 else 13, 2, z, 'candle[candles=2,lit=true]')
    g.box(6, 1, 5, 8, 1, 9, 'red_carpet'); g.set(7, 1, 7, TABLE); g.set(7, 2, 7, 'cake'); g.set(5, 1, 7, 'spruce_stairs[facing=west]'); g.set(9, 1, 7, 'spruce_stairs[facing=east]'); g.mark(4, 1, 13, 'chest')
    bandits(g, (4, 5, 'b'), (10, 9, 'b'), (10, 4, 'f'))


@room('fort', 'mess_hall', cells=(2, 1))
def mess_hall(g):
    """Two long tables, and a hearth that has not gone out for years."""
    hut(g, floor='dark_oak_planks')
    for x0 in (4, 15):
        for z in (4, 10):
            for x in range(x0, x0 + 7): g.set(x, 1, z, 'spruce_slab[type=top]'); g.set(x, 1, z - 1, 'spruce_stairs[facing=south]') if x % 2 == x0 % 2 else None; g.set(x, 1, z + 1, 'spruce_stairs[facing=north]') if x % 2 == x0 % 2 else None
            for x, m in ((x0 + 1, 'cake'), (x0 + 3, 'candle[candles=3,lit=true]'), (x0 + 5, 'flower_pot')): g.set(x, 2, z, m)
    g.box(27, 1, 3, 28, 5, 5, 'bricks'); g.set(27, 1, 4, 'campfire[lit=true]'); g.set(27, 2, 4, 'air'); g.set(27, 3, 4, 'air'); g.set(28, 1, 10, 'smoker[facing=west,lit=true]'); g.set(28, 1, 11, 'water_cauldron[level=3]'); g.box(28, 1, 12, 28, 2, 13, 'barrel[facing=west]')
    for z in (1, 2, 12, 13): g.set(1, 1, z, 'barrel[facing=east]'); g.set(1, 2, z, 'barrel[facing=east]') if z % 2 else None
    g.mark(25, 1, 13, 'chest'); bandits(g, (7, 7, 'b'), (18, 7, 'b'), (24, 8, 'b'), (13, 12, 'f'), (13, 2, 'a'))


@room('fort', 'loot_store', kind='treasure')
def loot_store(g):
    """Everything they took from the road, in no order at all."""
    hut(g, wall=BASE, roof='slate_shingle', floor=mix(('stone_bricks', 3), ('cobblestone', 1))); cart(F(g, 3, 0, 9, 'north'), ['barrel[facing=up]', 'hay_block', 'orange_wool', 'white_wool', 'barrel[facing=up]', 'melon'])
    crates(g, (1, 1, 3), (2, 1, 2), (3, 1, 3), (1, 2, 2), (1, 3, 1), (13, 1, 3), (12, 1, 3), (11, 1, 1), (13, 2, 2), (13, 3, 1), (13, 12, 2), (12, 13, 1)); [g.set(x, 1, z, m) for x, z, m in ((10, 11, 'decorated_pot'), (11, 12, 'blue_wool'), (11, 13, 'red_wool'), (4, 3, 'decorated_pot'))]; g.set(11, 2, 13, 'yellow_carpet'); g.set(11, 2, 1, 'bell_brass'); g.box(10, 1, 3, 11, 1, 3, 'gold_block'); g.set(10, 2, 3, 'lantern')
    for x, z, f in ((13, 5, 'west'), (13, 10, 'west'), (4, 1, 'south')): g.set(x, 1, z, f'chest[facing={f}]'); g.mark(x, 1, z, 'chest')
    bandits(g, (9, 9, 'f'), (6, 5, 'f'))


@room('fort', 'stable')
def stable(g):
    hut(g, floor=mix(('coarse_dirt', 4), ('packed_mud', 2), ('hay_block', .4)))
    for z0, z1, y in ((1, 4, 3), (10, 13, 11)):
        for x in (1, 4, 10, 13):
            if x in (4, 10): g.box(x, 1, z0, x, 1, z1, 'spruce_fence'); g.box(x, 1, z0 if z0 == 1 else z1, x, 4, z0 if z0 == 1 else z1, 'spruce_log[axis=y]')
        g.set(1, 1, y, 'hay_block'); g.set(13, 1, y, 'hay_block'); g.set(2, 1, 1 if z0 == 1 else 13, 'water_cauldron[level=3]'); g.set(12, 1, 1 if z0 == 1 else 13, 'hay_block'); g.set(12, 2, 1 if z0 == 1 else 13, 'hay_block')
    [g.set(x, 1, z, 'hay_block') for x, z in ((1, 9), (1, 5), (13, 5))]; g.mark(13, 1, 9, 'chest'); bandits(g, (3, 3, 'f'), (11, 11, 'f'), (7, 7, 'b'))


@room('fort', 'lookout', tall=True)
def lookout(g):
    """A scaffold tower. The archers are up there, and so is the chest."""
    yard(g); g.box(4, 0, 4, 10, 0, 10, 'packed_mud')
    for x in (4, 10):
        for z in (4, 10): g.box(x, 1, z, x, 14, z, 'spruce_log[axis=y]')
    for y in (5, 10): g.box(4, y, 4, 10, y, 10, 'spruce_planks'); g.walls(4, y + 1, 4, 10, y + 1, 10, 'spruce_fence'); [g.set(x, y + j, z, 'spruce_log[axis=y]') for x in (4, 10) for z in (4, 10) for j in (0, 1)]
    for z in (4, 10): g.line((5, 1, z), (9, 4, z), 'spruce_log[axis=x]'); g.line((5, 9, z), (9, 6, z), 'spruce_log[axis=x]')
    g.box(9, 1, 8, 9, 10, 8, 'spruce_log[axis=y]'); g.box(9, 1, 7, 9, 10, 7, 'ladder[facing=north]'); g.box(8, 1, 7, 8, 4, 8, 'air'); [g.set(9, y, 7, 'ladder[facing=north]') for y in (5, 10)]
    g.hip(4, 14, 4, 10, 10, 'reed_thatch', pitch=.5, overhang=1, top=1); g.set(7, 13, 7, 'lantern[hanging=true]'); g.set(5, 6, 9, 'lantern'); g.set(5, 11, 5, 'chest[facing=south]'); g.mark(5, 11, 5, 'chest'); crates(g, (12, 2, 2), (13, 2, 1), (2, 12, 1), (1, 12, 2), (12, 12, 1)); g.box(1, 1, 2, 2, 1, 3, 'hay_block')
    bandits(g, (3, 8, 'b'), (12, 9, 'b'), (6, 6, 'a', 6), (7, 9, 'a', 11))


@room('fort', 'snare_yard', kind='trap')
def snare_yard(g):
    """Ropes lie on the ground. Who steps into one stands still, and the archer has time."""
    yard(g)
    for x, z in ((4, 5), (6, 9), (9, 4), (10, 8), (4, 11), (8, 12), (11, 11), (3, 8), (7, 6)): g.set(x, 1, z, 'rope_snare')
    for x, z in ((2, 2), (12, 2), (2, 12)): g.box(x, 1, z, x, 4, z, 'spruce_log[axis=y]'); g.set(x, 5, z, 'lantern')
    g.box(11, 3, 12, 13, 3, 13, 'spruce_planks'); g.box(11, 1, 12, 11, 2, 12, 'spruce_log[axis=y]'); g.set(10, 1, 13, 'spruce_stairs[facing=east]'); g.box(11, 1, 13, 11, 2, 13, 'spruce_planks'); g.set(11, 4, 12, 'spruce_fence'); g.set(12, 1, 12, 'barrel[facing=north]'); g.set(10, 2, 13, 'air')
    g.box(9, 1, 13, 9, 1, 13, 'air'); g.set(10, 1, 13, 'spruce_planks'); g.set(9, 1, 13, 'spruce_stairs[facing=east]'); g.set(10, 2, 13, 'spruce_stairs[facing=east]'); g.set(11, 3, 13, 'spruce_planks')
    g.mark(1, 1, 13, 'chest'); bandits(g, (12, 13, 'a', 4), (4, 3, 'b'))


@room('fort', 'thorn_lane', kind='trap')
def thorn_lane(g):
    """Thorn bushes on both sides of a crooked way."""
    yard(g); way = np.zeros((15, 15), bool)
    for a, b in (((7, 1), (7, 13)), ((1, 7), (13, 7))):
        for t in np.linspace(0, 1, 60): x = a[0] + (b[0] - a[0]) * t; z = a[1] + (b[1] - a[1]) * t; w = math.sin(t * math.pi * 2) * 2.2; x, z = (x + w, z) if a[0] == b[0] else (x, z + w); way[max(1, int(x) - 1):int(x) + 2, max(1, int(z) - 1):int(z) + 2] = True
    way[5:10, 1:4] = way[5:10, 11:14] = way[1:4, 5:10] = way[11:14, 5:10] = True
    for x in range(1, 14):
        for z in range(1, 14):
            if not way[x, z]: g.set(x, 0, z, 'grass_block'); g.set(x, 1, z, 'sweet_berry_bush[age=3]')
            else: g.set(x, 0, z, 'dirt_path')
    way[12:, 12:] = True; g.set(12, 1, 12, 'air'); g.set(13, 1, 12, 'air'); g.mark(13, 1, 13, 'chest'); g.set(13, 0, 13, 'dirt_path'); g.set(12, 1, 13, 'air')
    for x, z in ((2, 2), (12, 2), (2, 12)): g.box(x, 1, z, x, 3, z, 'spruce_fence'); g.set(x, 4, z, 'lantern')
    bandits(g, (7, 7, 'f'), (4, 7, 'b'))


@room('fort', 'lockup', kind='rest')
def lockup(g):
    """Nobody is in the cells today."""
    hut(g, wall=BASE, roof='slate_shingle', floor='stone_bricks', along='z')
    for x0, x1, xb in ((1, 3, 4), (11, 13, 10)):
        for z0, z1 in ((1, 4), (10, 13)): g.box(xb, 1, z0, xb, 4, z1, 'iron_bars'); g.box(x0, 1, z1 if z0 == 1 else z0, x1, 4, z1 if z0 == 1 else z0, BASE); g.set(xb, 1, (z0 + z1) // 2, 'air'); g.set(xb, 2, (z0 + z1) // 2, 'air'); g.set(x0 if x0 == 1 else x1, 1, z0 + (z0 > 1), 'hay_block')
    g.set(1, 1, 3, 'decorated_pot'); g.set(13, 1, 12, 'water_cauldron[level=2]'); g.mark(12, 1, 1, 'chest'); g.set(7, 1, 7, TABLE); g.set(7, 2, 7, 'candle[candles=3,lit=true]'); g.set(8, 1, 7, 'spruce_stairs[facing=east]'); g.set(6, 1, 7, 'spruce_stairs[facing=west]')


@room('fort', 'armoury', kind='treasure')
def armoury(g):
    """Stolen swords get a new edge here."""
    hut(g, wall=BASE, roof='slate_shingle', floor='smooth_stone')
    g.box(1, 1, 1, 3, 4, 2, 'bricks'); g.set(2, 1, 2, 'blast_furnace[facing=south,lit=true]'); g.set(1, 1, 3, 'lava_cauldron'); g.set(4, 1, 4, 'anvil[facing=north]'); g.set(12, 1, 3, 'grindstone[face=floor,facing=west]'); g.set(13, 1, 1, 'smithing_table'); g.set(12, 1, 1, 'barrel[facing=south]')
    for z in (11, 12): g.set(1, 1, z, 'spruce_planks'); g.set(1, 2, z, 'lightning_rod[facing=up]'); g.set(13, 1, z, 'spruce_planks'); g.set(13, 2, z, 'lightning_rod[facing=up]')
    g.box(3, 1, 13, 4, 1, 13, 'iron_block'); g.set(3, 2, 13, 'iron_trapdoor'); g.set(10, 1, 13, 'chest[facing=north]'); g.mark(10, 1, 13, 'chest'); g.set(4, 1, 1, 'chest[facing=south]'); g.mark(4, 1, 1, 'chest'); bandits(g, (7, 7, 'b'), (10, 10, 'a'))


@room('fort', 'catapult_yard', cells=(2, 1))
def catapult_yard(g):
    """They built one big machine. It throws stones over the wall and nobody knows at whom."""
    yard(g); c = 14
    for z in (5, 9): g.box(8, 1, z, 19, 1, z, 'dark_oak_log[axis=x]'); g.line((11, 2, z), (c, 5, z), 'spruce_log[axis=y]'); g.line((17, 2, z), (c, 5, z), 'spruce_log[axis=y]')
    for x in (8, 19): g.box(x, 1, 5, x, 1, 9, 'dark_oak_log[axis=z]')
    g.box(c, 5, 4, c, 5, 10, 'stripped_dark_oak_log[axis=z]'); g.line((9, 2, 7), (18, 7, 7), 'stripped_spruce_log[axis=x]'); g.box(8, 2, 6, 10, 2, 8, 'hay_block'); g.box(9, 3, 7, 9, 3, 7, 'cobblestone')
    for x, z in ((10, 4), (10, 10), (17, 4), (17, 10)): g.set(x, 1, z, 'spruce_trapdoor[facing=north,open=true]' if z == 10 else 'spruce_trapdoor[facing=south,open=true]')
    g.cone(25, 1, 11, 2, 3, mix(('cobblestone', 3), ('andesite', 1))); g.set(23, 1, 12, 'cobblestone'); g.set(27, 1, 9, 'cobblestone'); crates(g, (2, 2, 2), (3, 2, 1), (2, 3, 1), (2, 12, 3), (3, 12, 1), (27, 2, 2), (26, 2, 1)); flag(g, 25, 3); g.mark(3, 1, 11, 'chest'); g.set(12, 1, 12, 'campfire[lit=true]')
    bandits(g, (5, 7, 'b'), (22, 7, 'b'), (14, 12, 'b'), (14, 2, 'a'), (24, 5, 'a'))


@room('fort', 'last_yard', cells=(2, 2), kind='miniboss', tall=True, doors='S0 S1')
def last_yard(g):
    """The chief sits under his own roof and looks down on the yard."""
    yard(g, 'S0 S1', 8); g.box(1, 0, 26, 28, 0, 28, 'dirt_path')
    for x in range(1, 29):   # the third gate
        h = 6 + x % 2; g.box(x, 0, 25, x, h, 25, LOGS[x % 3]); g.set(x, h + 1, 25, 'spruce_fence')
    for x in range(11, 19): g.box(x, 1, 25, x, 5, 25, 'stripped_dark_oak_log[axis=y]' if x in (11, 18) else 'fort_gate[facing=north]'); g.set(x, 6, 25, 'stripped_dark_oak_log[axis=x]'); g.set(x, 7, 25, 'black_wool' if x % 2 else 'red_wool'); g.set(x, 8, 25, 'air')
    g.set(14, 1, 28, 'gate_lever[facing=north]'); g.set(15, 1, 28, 'lantern'); g.set(13, 1, 28, 'lantern')
    g.disc(14, 0, 16, 7, 'gravel'); g.disc(14, 0, 16, 5, YARD); g.ring(14, 0, 16, 7, 'cobblestone')
    # his seat: three steps up, a roof, gold on both sides
    g.box(7, 1, 1, 22, 2, 6, PLANK); g.box(12, 1, 7, 17, 1, 7, 'spruce_stairs[facing=north]'); g.box(12, 1, 6, 17, 1, 6, 'spruce_planks'); g.box(12, 2, 6, 17, 2, 6, 'spruce_stairs[facing=north]'); g.box(7, 2, 6, 11, 2, 6, 'spruce_planks')
    for x in (7, 22): g.box(x, 1, 6, x, 9, 6, 'spruce_log[axis=y]'); g.box(x, 1, 1, x, 9, 1, 'spruce_log[axis=y]')
    g.box(7, 9, 1, 22, 9, 1, 'spruce_log[axis=x]'); g.box(7, 9, 6, 22, 9, 6, 'spruce_log[axis=x]'); g.box(7, 3, 1, 22, 8, 1, PLANK)
    for z in range(0, 9): t = min(z, 8 - z); g.box(6, 10 + t // 2, z, 23, 10 + t // 2, z, 'reed_thatch_slab[type=top]' if t % 2 else 'reed_thatch_slab[type=bottom]')
    g.box(14, 3, 2, 15, 3, 3, 'dark_oak_planks'); g.box(14, 4, 2, 15, 7, 2, 'dark_oak_planks'); [g.set(x, 4, 3, 'dark_oak_stairs[facing=north]') for x in (14, 15)]; g.box(14, 3, 4, 15, 3, 4, 'dark_oak_stairs[facing=north]'); [g.set(x, 8, 2, 'gold_block') for x in (14, 15)]
    for x in (9, 19): g.box(x, 3, 2, x + 2, 7, 2, 'red_wool'); g.box(x + 1, 3, 2, x + 1, 7, 2, 'black_wool')
    for x, h in ((12, 2), (17, 1), (18, 2), (11, 1)): g.box(x, 3, 3, x, 2 + h, 3, 'gold_block')
    g.box(14, 3, 5, 15, 3, 5, 'red_carpet'); [g.set(x, 8, 4, 'lantern[hanging=true]') for x in (10, 14, 19)]; g.set(8, 3, 3, 'chest[facing=south]'); g.set(21, 3, 3, 'chest[facing=south]'); g.mark(8, 3, 3, 'chest'); g.mark(21, 3, 3, 'chest')
    for x, z in ((3, 10), (26, 10), (3, 21), (26, 21)): g.box(x, 1, z, x, 5, z, 'spruce_log[axis=y]'); g.set(x, 6, z, 'campfire[lit=true]')
    crates(g, (2, 14, 2), (2, 15, 3), (3, 15, 1), (27, 16, 3), (27, 17, 2), (26, 17, 1), (2, 23, 1), (27, 13, 1)); g.box(25, 1, 23, 27, 1, 24, 'hay_block'); g.set(27, 2, 24, 'hay_block'); flag(g, 3, 6, 8); flag(g, 25, 6, 8)
    g.mark(14, 1, 15, 'miniboss')


@prefab('fort_front', (31, 22, 17), base=(15, 4, 0))
def fort_front(g):
    """What one sees of it from far away: two towers, flags, a road."""
    c = 15; g.where(0, 4, 0, 30, 4, 16, lambda X, Y, Z: np.hypot((X - c) * .8, Z) < 14 + g.noise(X, Z, 5, 3) * 2, YARD); g.box(c - 1, 4, 0, c + 1, 4, 16, 'dirt_path')
    for x in (c - 8, c + 8):
        g.box(x - 2, 2, 1, x + 2, 11, 5, BASE); g.box(x - 3, 12, 0, x + 3, 12, 6, 'spruce_planks'); g.walls(x - 3, 13, 0, x + 3, 13, 6, 'spruce_fence'); [g.box(x + i, 13, 3 + j, x + i, 15, 3 + j, 'spruce_log[axis=y]') for i in (-3, 3) for j in (-3, 3)]; g.hip(x - 3, 16, 0, x + 3, 6, 'reed_thatch', overhang=0); g.set(x, 13, 3, 'campfire[lit=true]')
        g.banner(x, 11, 6, 'black', 'south', 6, 2, 'red'); g.set(x - 2, 6, 6, 'wall_torch[facing=south]'); g.set(x + 2, 6, 6, 'wall_torch[facing=south]')
    for x in [*range(c - 13, c - 9), *range(c + 10, c + 14)]: g.box(x, 3, 3, x, 8 + x % 3, 3, LOGS[x % 3]); g.set(x, 9 + x % 3, 3, 'spruce_fence')
    for x in (c - 4, c + 4): g.box(x, 4, 10, x, 6, 10, 'spruce_fence'); g.set(x, 7, 10, 'lantern')
    for x, z in ((c - 6, 11), (c - 9, 9), (c - 7, 14), (c - 11, 12)): g.line((x, 5, z), (x, 6, z + 1), 'spruce_log[axis=z]'); g.set(x, 7, z + 2, 'spruce_fence')
    g.mark('door', c, 5, 0); g.box(c + 6, 4, 8, c + 14, 4, 16, YARD); g.mark('waystation', c + 10, 5, 12)


dungeon('fort', rooms=(8, 11), floors=(1, 1), depth=0, outside='fort_front', opens=['fort_gate'], wall='spruce_planks', zones=['bandit_hills'])


# --- the Root Cellar: dark tunnels under a giant tree -----------------------------------------------------------------
ROOTY = mix(('rooted_dirt', 6), ('dirt', 5), ('coarse_dirt', 2), ('packed_mud', 2), ('muddy_mangrove_roots', 1), ('mossy_cobblestone', .5))
MUD = mix(('packed_mud', 4), ('rooted_dirt', 3), ('coarse_dirt', 2), ('dirt_path', 2))
STONE = mix(('stone_bricks', 6), ('mossy_stone_bricks', 3), ('cracked_stone_bricks', 1), ('cobblestone', 1))
ROOT, BARK = 'mangrove_roots', 'mangrove_wood'


def dig(g, doors='NESW', caves=(), h=4.6, r=2.4, floor=MUD, wall=ROOTY, to=None, seed=0):
    """Solid earth, a tunnel from every door to the middle and round caves: (x, z, radius x, radius z, height)."""
    X, H, Z = g.size; g.box(0, 0, 0, X - 1, H - 1, Z - 1, wall); x, y, z = np.mgrid[0:X, 0:H, 0:Z].astype(float); rough = g.noise(x, z, 5, seed) * .3 + g.noise(x + y * 3, z, 3, seed + 1) * .15; free = np.zeros(g.size, bool)
    for cx, cz, rx, rz, top in caves: free |= np.hypot((x - cx) / rx, (z - cz) / rz) ** 2 + (np.maximum(0, y - 1) / top) ** 2.6 < 1 + rough
    for s in _doors(g, doors):
        i = int(s[1:]) * 15 + 7; a = {'N': (i, 0), 'S': (i, Z - 1), 'W': (0, i), 'E': (X - 1, i)}[s[0]]; b = min(to or [(X // 2, Z // 2)], key=lambda p: math.dist(a, p)); u = (b[0] - a[0], b[1] - a[1]); n = u[0] ** 2 + u[1] ** 2 or 1
        t = np.clip(((x - a[0]) * u[0] + (z - a[1]) * u[1]) / n, 0, 1); d = np.hypot(x - a[0] - t * u[0], z - a[1] - t * u[1]); free |= (d / r) ** 2 + (np.maximum(0, y - 1) / h) ** 3 < 1 + rough * .8
        if s[0] in 'NS': free[i - 1:i + 2, 1:4, :4 if s[0] == 'N' else Z] |= s[0] == 'N'; free[i - 1:i + 2, 1:4, Z - 4:] |= s[0] == 'S'
        else: free[:4 if s[0] == 'W' else X, 1:4, i - 1:i + 2] |= s[0] == 'W'; free[X - 4:, 1:4, i - 1:i + 2] |= s[0] == 'E'
    free[[0, -1]] = False; free[:, [0, -1]] = False; free[:, :, [0, -1]] = False
    g.where(0, 0, 0, X - 1, H - 1, Z - 1, lambda *_: free, 'air'); g.where(0, 0, 0, X - 1, 0, Z - 1, lambda *_: free[:, 1:2], floor)
    for s in _doors(g, doors): a, i = s[0], int(s[1:]) * 15; q = 0 if a in 'NW' else (Z if a == 'S' else X) - 1; [g.box(*((i + 6, y, q, i + 8, y + 3, q) if a in 'NS' else (q, y, i + 6, q, y + 3, i + 8)), 'rooted_dirt') for y in range(0, H, 8)]   # the check takes blocks named roots for plants
    doorways(g, doors, post='oak_frame', torch=False)
    for s in _doors(g, doors):   # props of the tunnel, two blocks in
        i = int(s[1:]) * 15 + 7; k = 3
        for u in (-2, 2):
            p = {'N': (i + u, k), 'S': (i + u, Z - 1 - k), 'W': (k, i + u), 'E': (X - 1 - k, i + u)}[s[0]]; g.box(p[0], 1, p[1], p[0], 4, p[1], 'oak_frame[axis=y]')
        p, q, a = {'N': ((i - 2, k), (i + 2, k), 'x'), 'S': ((i - 2, Z - 1 - k), (i + 2, Z - 1 - k), 'x'), 'W': ((k, i - 2), (k, i + 2), 'z'), 'E': ((X - 1 - k, i - 2), (X - 1 - k, i + 2), 'z')}[s[0]]; g.box(p[0], 4, p[1], q[0], 4, q[1], f'oak_frame[axis={a}]')
        if s[0] in 'NW': g.set((p[0] + q[0]) // 2, 3, (p[1] + q[1]) // 2, 'lantern[hanging=true]')
    return free


def vault(g, doors='NESW', wall=STONE, floor=STONE, beams=True):
    """A cellar somebody built: brick walls, corner pillars, beams."""
    X, H, Z = g.size; g.hollow(0, 0, 0, X - 1, H - 1, Z - 1, wall, floor=floor); doorways(g, doors, post='oak_frame', torch=False)
    for x in range(0, X, 15):
        for z in range(0, Z, 15):
            if beams: [g.box(x + q, 6, z + 1, x + q, 6, z + 13, 'oak_frame[axis=z]') for q in (4, 10)]


def hang(g, n=.12, m='hanging_roots', seed=1):
    """Roots from the ceiling, wherever there is room for them."""
    a = g.a; X, H, Z = a.shape; r = np.random.default_rng(seed); names = [None, *g.names]; ok = lambda i: i and names[i] and grid.solid(names[i]) and not any(w in names[i] for w in ('slab', 'stairs', 'fence', 'frame'))
    for x in range(1, X - 1):
        for z in range(1, Z - 1):
            for y in range(H - 2, 3, -1):
                if a[x, y, z] and names[a[x, y, z]] == 'air' and ok(a[x, y + 1, z]) and r.random() < n: g.set(x, y, z, m); break


def vein(g, free, wide=.09, seed=0):
    """Glowing bands along the walls and the ceiling of a cave."""
    near = np.zeros_like(free)
    for ax in range(3):
        for k in (1, -1): near |= np.roll(free, k, ax)
    x, y, z = np.mgrid[tuple(slice(0, n) for n in g.size)].astype(float); band = abs(g.noise(x + y * .8, z - y * .6, 7, seed)) < wide; X, H, Z = g.size
    inner = np.zeros_like(free); inner[1:-1, 1:-1, 1:-1] = True; hit = near & ~free & band & inner
    for a, b, c in zip(*np.nonzero(hit)):
        if g.get(a, b, c) and grid.solid(g.get(a, b, c)) and 'oak_frame' not in g.get(a, b, c): g.set(a, b, c, 'glow_root_wood[axis=y]')


def lanterns(g, *at, low=0):
    """x, z: a lantern under the ceiling, low blocks deeper on a chain."""
    for x, z in at:
        y = next(k for k in range(2, g.size[1]) if grid.solid(g.get(x, k, z) or 'air')) - 1; [g.set(x, k, z, 'chain[axis=y]') for k in range(y - low + 1, y + 1)]; g.set(x, y - low, z, 'lantern[hanging=true]')


def lamp(g, *at):
    for x, y, z in at: g.set(x, y, z, 'cellar_lamp_off')


def creep(g, where, share=.6, seed=2):
    """Roots on the ground. They hold whoever walks through them until a lamp near them burns."""
    r = np.random.default_rng(seed)
    for x0, z0, x1, z1 in where:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if r.random() < share and g.get(x, 1, z) in (None, 'air') and grid.solid(g.get(x, 0, z) or 'air'): g.set(x, 1, z, 'grasping_root')


def diggers(g, *at):
    for x, z, k, *y in at: g.mark(x, y[0] if y else 1, z, 'foe:' + {'d': 'ditcher', 'c': 'candlesnipe'}[k])


def roots(g, *lines, r=0, m=BARK):
    for p, q in lines: g.line(p, q, m, r)


@room('cellar', 'way_in', kind='entrance')
def way_in(g):
    """The last place somebody built. One lamp burns, the next one is yours."""
    vault(g, beams=False); [g.box(x, 1, z, x, 5, z, STONE) for x in (1, 13) for z in (1, 13)]
    g.set(2, 1, 2, 'cellar_lamp'); g.set(12, 1, 12, 'cellar_lamp'); lamp(g, (12, 1, 2)); g.box(1, 1, 11, 1, 2, 12, 'barrel[facing=east]'); g.set(2, 1, 12, 'barrel[facing=up]'); g.set(2, 2, 12, 'potted_fern'); roots(g, ((13, 6, 2), (12, 4, 1)), ((13, 5, 3), (13, 1, 3)), ((11, 6, 1), (11, 3, 1))); creep(g, [(11, 3, 13, 4)], .8); hang(g, .06)


@room('cellar', 'crossing')
def crossing(g):
    """Four narrow tunnels and one lamp where they meet."""
    dig(g, r=2.1, h=4); lamp(g, (9, 1, 9)); g.set(5, 1, 5, 'cellar_lamp'); creep(g, [(6, 1, 8, 4), (10, 6, 13, 8)], .5); roots(g, ((2, 6, 5), (6, 4, 4)), ((9, 5, 10), (12, 4, 11))); hang(g, .2); diggers(g, (7, 7, 'd'), (3, 7, 'd'))


@room('cellar', 'potato_store', kind='treasure')
def potato_store(g):
    """Winter food for a whole town, in wooden bins."""
    vault(g, wall=mix(('packed_mud', 3), ('rooted_dirt', 3), ('cobblestone', 2)), floor=MUD)
    for x0, z0, m in ((1, 1, 'potatoes'), (10, 1, 'beets'), (1, 10, 'beets'), (10, 10, 'potatoes')):
        g.walls(x0, 1, z0, x0 + 3, 1, z0 + 3, 'spruce_planks'); g.box(x0 + 1, 1, z0 + 1, x0 + 2, 1, z0 + 2, 'brown_wool' if m == 'potatoes' else 'red_terracotta'); g.set(x0 + 1, 2, z0 + 1, 'brown_wool' if m == 'potatoes' else 'red_terracotta'); [g.box(x, 1, z, x, 5, z, 'oak_frame[axis=y]') for x, z in ((x0 if x0 > 1 else x0 + 3, z0 if z0 > 1 else z0 + 3),)]
    for x, z, f in ((13, 5, 'west'), (1, 9, 'east')): g.set(x, 1, z, f'chest[facing={f}]'); g.mark(x, 1, z, 'chest')
    g.set(7, 5, 7, 'lantern[hanging=true]'); g.box(9, 1, 13, 9, 2, 13, 'barrel[facing=north]'); g.set(5, 1, 1, 'barrel[facing=south]'); hang(g, .05); diggers(g, (9, 5, 'd'), (5, 9, 'd'))
    lanterns(g, (3, 7), (11, 7), (7, 12))


@room('cellar', 'mushroom_hall', cells=(2, 1))
def mushroom_hall(g):
    """Mushrooms as big as trees. They shine a little."""
    dig(g, caves=[(9, 7, 9, 6.4, 5.6), (20, 7, 9, 6.4, 5.6)], to=[(9, 7), (20, 7)], floor=mix(('mycelium', 4), ('podzol', 2), ('rooted_dirt', 2)), seed=4)
    for x, z, h, m in ((4, 4, 3, 'red_mushroom_block'), (11, 11, 4, 'brown_mushroom_block'), (18, 3, 4, 'red_mushroom_block'), (25, 10, 3, 'brown_mushroom_block'), (15, 10, 2, 'red_mushroom_block')):
        g.box(x, 1, z, x, h, z, 'mushroom_stem'); g.disc(x, h + 1, z, 1.5, m); g.set(x, h + 1, z, 'shroomlight')
    for x, z in ((7, 3), (13, 4), (22, 11), (9, 9), (26, 5), (17, 12)): g.set(x, 1, z, 'red_mushroom' if x % 2 else 'brown_mushroom') if g.get(x, 1, z) == 'air' else None
    lamp(g, (3, 1, 9), (26, 1, 4)); creep(g, [(5, 8, 9, 11), (20, 3, 24, 5)], .5); hang(g, .1); g.mark(13, 1, 12, 'chest') if g.get(13, 1, 12) == 'air' else g.mark(13, 1, 10, 'chest'); diggers(g, (8, 6, 'd'), (15, 6, 'd'), (22, 8, 'd'), (20, 5, 'c'))


@room('cellar', 'strangled_hall', cells=(1, 2))
def strangled_hall(g):
    """The roots came through the roof and took the pillars."""
    vault(g); g.box(1, 0, 1, 13, 0, 28, mix(('stone_bricks', 3), ('mossy_stone_bricks', 3), ('rooted_dirt', 3)))
    for k, z in enumerate((4, 10, 19, 25)):
        for x in (3, 11): g.box(x, 1, z, x, 6, z, STONE); g.line((x + (1 if x == 3 else -1), 6, z), (x, 1, z + (1 if k % 2 else -1)), BARK)
    roots(g, ((1, 6, 8), (6, 2, 13)), ((13, 6, 21), (9, 1, 17)), ((13, 5, 6), (10, 1, 9)), ((1, 5, 24), (4, 1, 21))); creep(g, [(2, 7, 12, 12), (2, 17, 12, 22)], .6)
    lamp(g, (3, 1, 8), (11, 1, 14), (3, 1, 21)); g.set(11, 1, 27, 'cellar_lamp'); g.set(11, 1, 2, 'cellar_lamp'); [g.set(7, 6, z, 'lantern[hanging=true]') for z in (7, 15, 22)]; hang(g, .1); g.mark(1, 1, 15, 'chest'); diggers(g, (7, 9, 'd'), (7, 20, 'd'), (9, 15, 'c'), (5, 25, 'd'))


@room('cellar', 'snatching_tunnel', kind='trap', doors='NESW')
def snatching_tunnel(g):
    """The ground holds on to your feet. Each lamp makes a piece of the way safe."""
    dig(g, caves=[(7, 7, 6.5, 6.5, 4)], h=3.8, seed=7); g.cyl(7, 1, 7, 1.6, 6, BARK); roots(g, ((7, 5, 7), (2, 2, 4)), ((7, 5, 7), (12, 2, 10)), ((7, 5, 7), (10, 2, 2)), ((7, 5, 7), (4, 2, 12)))
    creep(g, [(2, 2, 12, 12)], .75); lamp(g, (4, 1, 5), (10, 1, 9)); hang(g, .25); g.mark(11, 1, 4, 'chest'); diggers(g, (10, 6, 'd'), (4, 9, 'd'))


@room('cellar', 'old_kitchen', kind='rest')
def old_kitchen(g):
    """Somebody still cooks here. The soup is warm."""
    vault(g, floor='spruce_planks'); g.box(1, 1, 1, 4, 5, 2, 'bricks'); g.set(2, 1, 2, 'campfire[lit=true]'); g.set(2, 2, 2, 'air'); g.set(3, 1, 2, 'smoker[facing=south,lit=true]'); g.box(1, 1, 3, 1, 1, 4, 'spruce_slab[type=top]'); g.set(1, 2, 3, 'cake'); g.set(1, 2, 4, 'potted_red_mushroom'); g.set(1, 1, 5, 'water_cauldron[level=3]')
    g.table(9, 1, 10, 3, 1, top=TABLE); g.set(7, 5, 7, 'lantern[hanging=true]'); g.set(10, 5, 11, 'lantern[hanging=true]'); g.box(13, 1, 1, 13, 3, 4, 'barrel[facing=west]'); g.set(13, 3, 1, 'air'); g.box(11, 4, 1, 11, 4, 1, 'spruce_slab[type=top]'); g.bed(1, 1, 12, 'east', 'green'); g.mark(4, 1, 13, 'chest')
    for x in (10, 11, 12): g.set(x, 1, 1, 'barrel[facing=south]'); g.set(x, 3, 1, 'spruce_slab[type=top]'); g.set(x, 4, 1, ('decorated_pot', 'flower_pot', 'potted_fern')[x - 10])


@room('cellar', 'wine_cellar', cells=(2, 1))
def wine_cellar(g):
    """Barrels as high as a house, in two rows."""
    vault(g, wall=mix(('bricks', 5), ('stone_bricks', 2), ('mossy_stone_bricks', 1)), floor='smooth_stone')
    for x in (3, 11, 18, 26):
        for z0, z1, zf in ((1, 3, 4), (11, 13, 10)):
            if x in (3, 26) or z0: g.where(x - 2, 1, z0, x + 2, 5, z1, lambda X, Y, Z, x=x: np.hypot(X - x, Y - 3) < 2.5, 'spruce_wood'); g.where(x - 2, 1, zf - (1 if zf == 4 else -1), x + 2, 5, zf - (1 if zf == 4 else -1), lambda X, Y, Z, x=x: np.hypot(X - x, Y - 3) < 2.5, 'stripped_spruce_wood'); g.set(x, 2, zf, f"lever[face=wall,facing={'south' if zf == 4 else 'north'}]") if False else g.set(x, 2, zf, f"tripwire_hook[facing={'south' if zf == 4 else 'north'}]")
    g.set(7, 5, 7, 'lantern[hanging=true]'); g.set(22, 5, 7, 'lantern[hanging=true]'); lamp(g, (14, 1, 7)); creep(g, [(11, 5, 13, 9), (15, 5, 18, 9)], .5); hang(g, .04); g.mark(15, 1, 13, 'chest'); diggers(g, (9, 7, 'c'), (19, 7, 'c'), (24, 7, 'd'), (14, 4, 'd'))
    lanterns(g, (14, 2), (14, 12), (2, 7), (27, 7))


@room('cellar', 'guest_rooms', kind='treasure')
def guest_rooms(g):
    """The Root Monster used to let rooms. The roots keep what the guests left."""
    vault(g, wall=mix(('spruce_planks', 5), ('stripped_spruce_wood', 1), ('rooted_dirt', 1)), floor='spruce_planks')
    for x0, z0 in ((1, 1), (10, 1), (1, 10), (10, 10)):
        x1, z1 = x0 + 3, z0 + 3; xi, zi = (x1 if x0 == 1 else x0), (z1 if z0 == 1 else z0); g.box(xi, 1, z0, xi, 6, z1, 'spruce_planks'); g.box(x0, 1, zi, x1, 6, zi, 'spruce_planks'); d = (z0 + z1) // 2 + (z0 > 1)
        g.box(xi, 1, d, xi, 2, d, 'root_wall'); c = ('red', 'blue', 'yellow', 'green')[(x0 > 1) * 2 + (z0 > 1)]; bx = x0 if x0 == 1 else x1; bz = z0 if z0 == 1 else z1; s = 1 if x0 == 1 else -1
        g.set(bx, 1, bz, f"{c}_bed[facing={'west' if s > 0 else 'east'},part=head]"); g.set(bx + s, 1, bz, f"{c}_bed[facing={'west' if s > 0 else 'east'},part=foot]"); g.set(bx, 3, bz + (1 if z0 == 1 else -1), f"wall_torch[facing={'east' if s > 0 else 'west'}]")
    for x, z, f in ((1, 3, 'north'), (13, 11, 'south')): g.set(x, 1, z, f'chest[facing={f}]'); g.mark(x, 1, z, 'chest')
    lamp(g, (6, 1, 5), (8, 1, 9)); g.set(7, 5, 7, 'lantern[hanging=true]'); g.box(5, 1, 7, 9, 1, 7, 'green_carpet'); g.box(7, 1, 5, 7, 1, 9, 'green_carpet'); roots(g, ((5, 6, 2), (5, 1, 4)), ((9, 6, 12), (9, 1, 10))); diggers(g, (7, 3, 'd'), (11, 7, 'c'))
    lanterns(g, (7, 2), (7, 12), (3, 7), (11, 7))


@room('cellar', 'jar_room', kind='treasure')
def jar_room(g):
    """Shelves full of jars. Something in the honey is moving."""
    vault(g, floor='dark_oak_planks')
    for x in (3, 11):
        for z0 in (1, 10):
            for z in range(z0, z0 + 4):
                g.set(x, 1, z, 'dark_oak_planks'); g.set(x, 3, z, 'dark_oak_planks'); g.set(x, 2, z, ('honey_block', 'decorated_pot', 'orange_stained_glass', 'flower_pot')[(x + z) % 4]); g.set(x, 4, z, ('candle[candles=2,lit=true]', 'flower_pot', 'potted_brown_mushroom', 'red_stained_glass')[(x + z * 3) % 4])
    for x, z, f in ((1, 1, 'south'), (13, 13, 'north')): g.set(x, 1, z, f'chest[facing={f}]'); g.mark(x, 1, z, 'chest')
    g.set(7, 5, 7, 'lantern[hanging=true]'); g.set(1, 1, 13, 'beehive[facing=north]'); g.set(1, 2, 13, 'bee_nest[facing=north]'); g.set(13, 1, 1, 'barrel[facing=south]'); hang(g, .06); diggers(g, (7, 5, 'c'), (7, 9, 'c'))
    lanterns(g, (7, 2), (7, 12))


@room('cellar', 'snipe_roost')
def snipe_roost(g):
    """They carry every lamp here and put it out. Look at the heap."""
    dig(g, caves=[(7, 7, 6.6, 6.6, 6)], seed=11)
    for x, z, y in ((3, 3, 2), (11, 3, 3), (3, 11, 3), (11, 11, 1)): g.cyl(x, 1, z, 1.4, y, ROOTY); g.disc(x, y + 1, z, 1.6, 'hay_block'); g.set(x, y + 1, z, 'white_wool'); g.set(x, y + 2, z, 'turtle_egg[eggs=2]')
    for x, z in ((7, 7), (6, 7), (7, 6), (8, 7), (7, 8)): g.set(x, 1, z, 'brass_lamp_off')
    g.set(7, 2, 7, 'brass_lamp_off'); lamp(g, (9, 1, 5)); g.set(5, 1, 9, 'cellar_lamp'); hang(g, .12); g.mark(9, 1, 9, 'chest'); diggers(g, (5, 5, 'c'), (10, 7, 'c'), (7, 10, 'c'))


@room('cellar', 'dig_site', cells=(2, 1))
def dig_site(g):
    """The Ditchers dig here day and night. Nobody told them where to."""
    dig(g, caves=[(8, 7, 8, 5.6, 5.4), (21, 7, 8.5, 6.2, 5.8)], to=[(8, 7), (21, 7)], floor=mix(('gravel', 3), ('coarse_dirt', 3), ('packed_mud', 2)), wall=mix(('dirt', 4), ('coarse_dirt', 3), ('stone', 3), ('andesite', 1), ('tuff', 1)), seed=13)
    for x in range(2, 28): g.set(x, 1, 7, 'rail[shape=east_west]') if g.get(x, 1, 7) == 'air' else None
    for x in (9, 15, 20): g.box(x, 1, 4, x, 5, 4, 'oak_frame[axis=y]'); g.box(x, 1, 10, x, 5, 10, 'oak_frame[axis=y]'); g.box(x, 5, 4, x, 5, 10, 'oak_frame[axis=z]'); g.set(x, 4, 7, 'lantern[hanging=true]') if x != 15 else None
    g.cone(25, 1, 4, 2, 2, mix(('gravel', 2), ('coarse_dirt', 2))); g.cone(3, 1, 11, 2, 2, mix(('gravel', 2), ('coarse_dirt', 2))); [g.set(x, 1, z, 'barrel[facing=up]') for x, z in ((23, 11), (24, 11))]; g.set(12, 1, 4, 'crafting_table'); lamp(g, (13, 1, 10)); creep(g, [(11, 8, 17, 11)], .5); hang(g, .05); g.mark(24, 1, 9, 'chest'); diggers(g, (6, 5, 'd'), (12, 9, 'd'), (19, 5, 'd'), (23, 8, 'd'))


@room('cellar', 'glow_vein', kind='treasure')
def glow_vein(g):
    """Here the roots shine. This is what you came for."""
    free = dig(g, caves=[(7, 7, 6.8, 6.8, 5.8)], seed=17); g.disc(10, 0, 10, 2.2, 'moss_block'); g.ring(10, 0, 10, 3.2, 'mossy_cobblestone')
    vein(g, free, .13, 3)
    for x, z, f in ((3, 4, 'east'), (11, 6, 'west'), (4, 11, 'north')): g.set(x, 1, z, f'chest[facing={f}]'); g.mark(x, 1, z, 'chest')
    hang(g, .2); diggers(g, (7, 4, 'd'), (6, 9, 'c'))


@room('cellar', 'root_stair', kind='stair')
def root_stair(g):
    """Steps around a root as thick as a tower."""
    dig(g, 'NESW', caves=[(7, 7, 6.9, 6.9, 30)], r=2.4, h=4.6, seed=19); g.box(1, 8, 1, 13, 8, 13, 'air'); X = Z = 15; x, y, z = np.mgrid[0:15, 0:16, 0:15]; d = np.hypot(x - 7, z - 7); a = (np.degrees(np.arctan2(z - 7, x - 7)) + 360) % 360
    g.where(0, 1, 0, 14, 14, 14, lambda *_: (d < 6.6)[:, 1:15], 'air'); g.cyl(7, 0, 7, 2.3, 15, BARK); step = np.floor(a / 360 * 16) / 2 + .5
    for h2 in range(1, 17): k = (h2 - 1) / 16 * 360; full = h2 % 2 == 0; yy = (h2 + 1) // 2; g.where(0, yy, 0, 14, yy, 14, lambda *_, k=k, yy=yy: ((d < 5) & (d > 2.2) & (a >= k) & (a < k + 22.6))[:, yy:yy + 1], 'spruce_planks' if full else 'spruce_slab[type=bottom]')
    ring = (d >= 5) & (d < 6.7); g.where(0, 8, 0, 14, 8, 14, lambda *_: (ring | (d >= 6.6))[:, 8:9], MUD); g.where(0, 9, 0, 14, 14, 14, lambda *_: ((d >= 2.3) & (d < 6.6))[:, 9:15], 'air')
    for s in 'NESW':
        for u in (-1, 0, 1):
            for k in range(1, 4):
                p = {'N': (7 + u, k), 'S': (7 + u, 14 - k), 'W': (k, 7 + u), 'E': (14 - k, 7 + u)}[s]; g.box(p[0], 9, p[1], p[0], 11, p[1], 'air'); g.set(p[0], 8, p[1], MUD) if d[p[0], 0, p[1]] >= 5 else None
    doorways(g, 'NESW', post='oak_frame', torch=False, high=8); [g.set(x, y, z, 'lantern[hanging=true]') for x, y, z in ((3, 14, 3), (11, 14, 11))]; g.set(11, 1, 3, 'cellar_lamp'); hang(g, .1)
    [g.cyl(7, y, 7, 2.3, 1, 'glow_root_wood[axis=y]') for y in (3, 6, 11)]


@room('cellar', 'heart_chamber', cells=(2, 2), kind='miniboss', tall=True)
def heart_chamber(g):
    """The middle of the tree hangs from the roof, and it beats."""
    free = dig(g, caves=[(14.5, 14.5, 13.6, 13.6, 13)], r=2.6, h=5, seed=23, floor=mix(('packed_mud', 3), ('rooted_dirt', 3), ('mossy_cobblestone', 1), ('podzol', 1)))
    g.disc(14, 0, 14, 7, mix(('stone_bricks', 3), ('mossy_stone_bricks', 3), ('packed_mud', 1))); g.ring(14, 0, 14, 8, 'mossy_cobblestone')
    g.sphere(14.5, 13, 14.5, 4, BARK); g.sphere(14.5, 11, 14.5, 2.2, 'glow_root_wood[axis=y]')
    for k in range(9):
        a = math.radians(k * 40 + 15); p = lambda r, y: (round(14.5 + r * math.cos(a)), y, round(14.5 + r * math.sin(a))); g.line(p(3, 13), p(9, 12), BARK, 1); g.line(p(9, 12), p(12.6, 6), BARK, 1); g.line(p(12.6, 6), p(12.9, 1), BARK, .5)
        if k % 3 == 0: g.line(p(4, 12), p(10, 11), 'glow_root_wood[axis=y]')
    vein(g, free, .1, 5)
    for s in 'NESW':
        for i in (7, 22):
            q = {'N': (i, 1), 'S': (i, 28), 'W': (1, i), 'E': (28, i)}[s]
            for u in (-1, 0, 1):
                for k in range(0, 6): x, z = {'N': (i + u, 1 + k), 'S': (i + u, 28 - k), 'W': (1 + k, i + u), 'E': (28 - k, i + u)}[s]; g.box(x, 1, z, x, 3, z, 'air')
    for x, z in ((8, 8), (21, 8), (8, 21), (21, 21)): g.set(x, 1, z, 'cobblestone'); g.set(x, 2, z, 'cellar_lamp_off')
    creep(g, [(4, 12, 7, 17), (22, 12, 25, 17), (12, 3, 17, 5), (12, 24, 17, 26)], .5); hang(g, .1); g.mark(14, 1, 14, 'miniboss')
    lanterns(g, *((round(14.5 + 8 * math.cos(math.radians(a))), round(14.5 + 8 * math.sin(math.radians(a)))) for a in range(20, 360, 45)), low=6)


@prefab('cellar_entrance', (61, 46, 61), base=(30, 4, 30))
def cellar_entrance(g):
    """The biggest tree of the land, with a door between its roots."""
    c = 30; g.where(0, 4, 0, 60, 4, 60, lambda X, Y, Z: np.hypot(X - c, Z - c) < 17 + g.noise(X, Z, 7, 5) * 3, mix(('podzol', 3), ('grass_block', 3), ('rooted_dirt', 2), ('moss_block', 1)))
    g.tree(c, 5, c, 'oak', 30); g.cone(c, 2, c, 8, 16, 'oak_wood', r2=4.4); g.cyl(c, 17, c, 4, 12, 'oak_wood')
    for t in range(0, 360, 36): a = math.radians(t + 9); p = lambda r, y: (round(c + r * math.cos(a)), y, round(c + r * math.sin(a))); g.line(p(5, 11), p(9, 7), 'oak_wood', 1); g.line(p(9, 7), p(15, 4), 'oak_wood', .7)
    for t in (30, 100, 170, 240, 310): a = math.radians(t); p = lambda r, y: (round(c + r * math.cos(a)), y, round(c + r * math.sin(a))); g.line(p(3, 25), p(11, 31), 'oak_wood', 1); g.sphere(*p(12, 33), 6.5, 'oak_leaves', squash=.7); g.set(*p(12, 28), 'lantern[hanging=true]')
    g.cyl(c, 5, c, 4.9, 6, 'air'); g.disc(c, 4, c, 5.6, 'packed_mud'); g.box(c - 3, 4, c - 3, c + 3, 4, c + 3, 'air'); g.box(c - 1, 5, c + 4, c + 1, 8, c + 12, 'air'); g.box(c - 1, 4, c + 4, c + 1, 4, c + 16, 'dirt_path')
    for z in (c + 6, c + 9): g.box(c - 2, 5, z, c - 2, 8, z, 'oak_frame[axis=y]'); g.box(c + 2, 5, z, c + 2, 8, z, 'oak_frame[axis=y]'); g.box(c - 2, 9, z, c + 2, 9, z, 'oak_frame[axis=x]')
    g.set(c, 8, c + 9, 'lantern[hanging=true]'); g.set(c - 4, 5, c, 'cellar_lamp'); g.set(c + 4, 5, c, 'cellar_lamp'); [g.box(x, 5, c + 14, x, 6, c + 14, 'oak_fence') for x in (c - 3, c + 3)]; [g.set(x, 7, c + 14, 'lantern') for x in (c - 3, c + 3)]
    for x, z in ((c - 9, c + 12), (c + 11, c + 9), (c - 13, c - 4), (c + 6, c - 14)): g.set(x, 5, z, 'red_mushroom' if x % 2 else 'fern')
    g.mark('down', c, 5, c); g.disc(c + 11, 4, c + 18, 7, 'grass_block'); g.mark('waystation', c + 11, 5, c + 18)


dungeon('cellar', rooms=(8, 11), floors=(1, 2), depth=-20, outside='cellar_entrance', opens=['root_wall'], wall='rooted_dirt', stairs='stone_brick_slab', zones=['old_woods'])


# --- the small places -------------------------------------------------------------------------------------------------
spread('watchtower', ['watchtower_1', 'watchtower_2', 'watchtower_3'], zones=['bandit_hills'])
spread('pond', ['pond'])
goods('barley_farm', chests={'minecraft:wheat_seeds': 16, 'minecraft:carrot': 4, 'minecraft:potato': 4})
