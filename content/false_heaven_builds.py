"""Buildings of the False Heaven. Everwell first: a city in its own hole in the ground, on eight open hands."""
from math import cos, sin, pi, radians, hypot, ceil as math_ceil
import numpy as np
from wk import *

M, CB, AP, SL, BR = 'everwell_marble', 'chalk_brick', 'apricot_plaster', 'pale_slate', 'bell_bronze'
ROCK = mix(('everwell_limestone', 6), ('calcite', 2), ('chalk_brick', 1))
PAVE = mix((M, 7), (CB, 2), ('calcite', 1))
WALL = mix((M, 8), ('calcite', 2), (CB, 1))
LAWN = 'grass_block'
FLESH = mix(('white_pillar', 12), (M, 1))
CRACK = mix(('white_concrete', 3), ('light_blue_concrete', 1), ('blue_concrete', 1), ('smooth_quartz', 3))
HEDGE = 'clipped_hedge'
MEANT = [('*', None, 'hangs:hung_bird', 'birds that stopped in the air when the bell did'),
         ('everwell', (-67, -40, -67, 4, 60, 2), 'loose', 'the Fall: a quarter that has not finished falling'), ('everwell', (-67, -40, -67, -20, 30, -20), 'edge', 'the broken floors of the Falling Tower, an arena one falls through'), ('everwell', (-17, -28, 8, -8, -26, 18), 'edge', 'the well: the quest says step off'),
         ('everwell', (-75, -40, -67, 4, 60, 2), 'loose hangs:chain', 'the Fall: stones and washing lines that stopped on their way'), ('everwell', None, 'loose:cracked_gilt', 'pieces of the broken ring round the crown'), ('everwell', (24, 4, 70, 24, 4, 70), 'loose:cherry_leaves', 'the one leaf that is still falling'),
         ('everwell', (-8, 9, -56, -8, 9, -56), 'hangs:flower_pot', 'it fell off the ladder of the man who waits, and stopped too'), ('*', None, 'loose:cloud loose:hung_bird', 'clouds, and birds that stopped'), ('fall_shared', None, 'loose hangs:chain', 'the part of the Fall that still hangs there'),
         ('stopped_picnic', None, 'loose:hanging_stone', 'a stone that stopped over the picnic'), ('gilders_cellar', None, 'loose:everwell_marble_stairs loose:apricot_plaster_slab', 'rubble that stopped on its way down'), ('loose_stair', None, 'loose edge', 'the stones of the Loose Stair hang free and have no rail, that is the climb'), ('fall_kept', None, 'loose', 'what is left of the Fall'),
         ('everwell', None, 'loose:stained_glass_pane', 'washing on its lines'), ('everwell', None, 'loose:halo_gold', 'rings of light in the glass shaft'), ('garden_fives', None, 'loose:clamp loose:hanging_stone', 'three clamps wait to fall on the Hand, and a stone'),
         ('house_of_audit', None, 'loose:smooth_quartz_slab', 'forms that flew up and stayed'), ('the_view', None, 'loose:hanging_stone', 'stones that wait')]
LAUNDRY = ('white_stained_glass_pane', 'pink_stained_glass_pane', 'light_blue_stained_glass_pane', 'orange_stained_glass_pane')
GS, GQ, GR, GT, GB = 'gilt_street', 'gilt_quorum', 'gilt_rim', 'gilt_terrace', 'gilt_bell'  # each loses its gold at its own time
RISE, SAINT, BIRD, CANDLE = 'rising_water', 'waiting_saint', 'hung_bird', 'still_candle'
FLOWERS = ('everwell_rose', 'still_daisy', 'white_tulip', 'pink_tulip')


def lamp(g, x, y, z, h=3):
    """White post with a lamp that never needed lighting."""
    g.box(x, y, z, x, y + h - 1, z, f'{M}_wall'); g.set(x, y + h, z, 'morning_lamp'); g.set(x, y + h + 1, z, f'{SL}_slab[type=bottom]')
def bench(g, x, y, z, facing='south', m='founders_bench'): g.set(x, y, z, f'{m}[facing={facing}]')
def cottage(g, x0, y, z0, x1, z1, h=4, door='south', wall=AP, roof=SL, **k): g.house(x0, y, z0, x1, z1, h=h, wall=wall, frame=CB, roof=roof, base=CB, floor='birch_planks', door=door, wood='birch', **k)
def beds(g, cells, y, plants=FLOWERS):
    for i, (x, z) in enumerate(cells): g.set(x, y, z, LAWN); g.soft(x, y + 1, z, plants[(i * 7 + x + z) % len(plants)])
def rockball(g, x, y, z, r, depth, top=PAVE, seed=0):
    """A piece of town with the ground still under it."""
    g.where(x - r - 2, y - depth, z - r - 2, x + r + 2, y, z + r + 2, lambda X, Y, Z: np.hypot(X - x, Z - z) <= r * np.maximum(0, 1 - ((y - Y) / depth) ** 1.5) + g.noise(X + Y * 2, Z - Y, 4, seed) * 1.1, ROCK)
    g.where(x - r - 2, y, z - r - 2, x + r + 2, y, z + r + 2, lambda X, Y, Z: np.hypot(X - x, Z - z) <= r + g.noise(X + y * 2, Z - y, 4, seed) * 1.1, top)
    g.where(x - r - 2, y - depth - 3, z - r - 2, x + r + 2, y - depth // 2, z + r + 2, lambda X, Y, Z: (np.hypot(X - x, Z - z) < r * .6) & (g.noise(X * 3 + Y, Z * 3, 3, seed + 9) > .72), CRACK)
def debris(g, x, y, z, spread, n, seed=1, mats=(f'{M}_stairs[facing=north]', f'{M}_slab[type=bottom]', M, f'{SL}_stairs[facing=east]', SL, CB, 'hanging_stone', f'{AP}_slab[type=top]')):
    rng = np.random.default_rng(seed)
    for _ in range(n):
        a, b, c = rng.normal(0, spread, 3); m = mats[rng.integers(len(mats))]; X, Y, Z = x + a, y + b * .8, z + c
        if all(g.free(X + i, Y + j, Z + k) for i, j, k in ((0, 0, 0), (0, -1, 0), (0, 1, 0), (1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 2, 0), (0, -2, 0))): g.soft(X, Y, Z, m); g.rng.random() < .35 and g.soft(X + 1, Y, Z, m)
def headroom(g, x0, y0, z0, x1, y1, z1):
    """Washing and rubble hang where they fell, but not in the face of somebody who walks over the planks."""
    drop = [g.index[m] for m in (*LAUNDRY, M, SL, CB, 'hanging_stone', f'{M}_slab[type=bottom]', f'{AP}_slab[type=top]', f'{M}_stairs[facing=north]', f'{SL}_stairs[facing=east]', 'chain[axis=x]', 'chain[axis=z]') if m in g.index]; plank = [i for m, i in g.index.items() if m.startswith('birch_plank') or m.startswith('birch_slab')]
    for x, y, z in np.argwhere(np.isin(g.a[x0:x1, y0:y1, z0:z1], plank)) + (x0, y0, z0):
        for k in (1, 2, 3):
            if g.a[x, y + k, z] in drop: g.a[x, y + k, z] = 1  # air, so that worlds built before lose it too
def rope(g, inner=0):
    """A fence where the city ends in nothing. Open at planks. inner: a layer over the city does not see the ground nearer than this."""
    has = lambda *p: np.array([False, False] + [any(q in m for q in p) for m in g.names[1:]])[g.a]; full = g.a > 1; thin = has('_wall', 'fence', 'pane', 'lamp', 'chain', 'carpet', 'cloud', 'leaves', 'hedge', 'water', '_bed', 'saint', 'pillar_flesh', 'ladder'); plank = has('birch_planks', 'birch_slab')
    X, Z = np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij'); D = np.hypot(X - C, Z - C); torn = (X < C) & (Z < C) & (D > 24); town = ((D < 57.5) | (np.hypot(X - 65, Z - 19) < 9) | (np.hypot(X - 24, Z - 62) < 14)) & (np.hypot(X - 28, Z - 28) > 17) & (D > inner); around = lambda a, r: sum(np.roll(a, (p, q), (0, 1)).astype(int) for p in range(-r, r + 1) for q in range(-r, r + 1))
    for y in range(G - 1, G + 12):
        stand = full[:, y] & ~thin[:, y] & ~full[:, y + 1] & ~full[:, y + 2] & town; empty = ~full[:, y - 4:y + 2].any(1) & (torn | ~full[:, G - 8:y + 2].any(1)); mouth = around(plank[:, y - 1:y + 2].any(1), 1) > 0
        rim = stand & ~mouth & (around(stand, 2) > 9) & np.any([np.roll(empty, d, k) for d in (1, -1) for k in (0, 1)], 0)
        for x, z in np.argwhere(rim): g.set(x, y + 1, z, 'birch_fence')
def washing(g, p, q, seed=0):
    """A line between two stones, with somebody's washing."""
    n = int(max(abs(q[0] - p[0]), abs(q[2] - p[2]))); ax = 'x' if abs(q[0] - p[0]) > abs(q[2] - p[2]) else 'z'
    for i in range(n + 1):
        x, y, z = (round(a + (b - a) * i / n) for a, b in zip(p, q)); y = round(p[1] + (q[1] - p[1]) * i / n - 6 * (i / n) * (1 - i / n)); g.soft(x, y, z, f'chain[axis={ax}]')
        if i % 3 and 1 < i < n - 1: g.soft(x, y - 1, z, LAUNDRY[(i // 3 + seed) % 4]); i % 4 == 0 and g.soft(x, y - 2, z, LAUNDRY[(i // 3 + seed) % 4])


def cards(g, *spots):
    """Last Sentences, left where somebody meant to say them."""
    for s in spots: g.mark('item:last_sentence', *s)


# --- the hands --------------------------------------------------------------------------------------------------------
def hand(g, cx, cz, deg, G, R, flip=1, foot=4, collar=True, thumb=True, nails=True):
    """An arm out of the cloud, an open palm under the town and five fingers over its edge. From above they pass for pillars."""
    t = radians(deg); at = lambda r, y, off=0: (cx + cos(t) * r - sin(t) * off * flip, y, cz + sin(t) * r + cos(t) * off * flip)
    g.line(at(R - 15, foot), at(R - 24, G - 44), FLESH, 6.3); g.line(at(R - 24, G - 44), at(R - 25, G - 38), FLESH, 5.6)
    for i in range(9): o = -14 + i * 3.6; g.line(at(R - 25, G - 38, o * .28), at(R - 1, G - 15, o), FLESH, 3.7)
    tips = [(-14, 11), (-6.8, 15), (.4, 16), (7.6, 13)] + ([(19, 7)] if thumb else [])
    if thumb: g.line(at(R - 24, G - 36, 3), at(R - 4, G - 16, 19), FLESH, 3.6)
    for off, h in tips:
        r = 2.4 if off < 19 else 2.7; pts = [at(R, G - 15, off), at(R + 2.5, G - 3, off), at(R + 2.2, G + h * .5, off), at(R + 1, G + h, off)]
        for p, q in zip(pts, pts[1:]): g.line(p, q, FLESH, r)
        for k in (.18, .58): p = at(R + 2.3, G + round(h * k), off); g.cyl(round(p[0]), round(p[1]), round(p[2]), r + .3, 1, M, t=1.2)
        if nails:
            for j in range(-4, 2):
                for w in (-1, 0, 1):
                    for d in (5, 4.5, 4, 3.5, 3, 2.5, 2, 1.5, 1):
                        p = at(R + d, G + h + j, off + w)
                        if not g.free(*(round(v) for v in p)): g.set(*(round(v) for v in p), 'pillar_cap' if j < 1 else 'coarse_dirt'); break
    if collar:
        p = at(R - 16.6, 0); x, z = round(p[0]), round(p[2]); g.cyl(x, 20, z, 8.6, 4, BR, t=2.2); g.cyl(x, 21, z, 9.2, 2, 'great_lock', t=1); g.cyl(x, 19, z, 7.6, 1, f'{BR}_slab[type=top]', t=1.4)
    return at


# --- Everwell ---------------------------------------------------------------------------------------------------------
C, G, R = 75, 118, 57
LV = lambda r: np.where(r < 30, 4, np.where(r < 31.4, 3, np.where(r < 44, 2, np.where(r < 45.4, 1, 0))))
TOWER = [(27, G + 18, 27), (28, G + 10, 28), (28, G + 2, 28), (29, G - 6, 29), (30, G - 14, 30)]
ARMS = [22.5 + 45 * k for k in range(8)]


def ground(g):
    D = lambda X, Z: np.hypot(X - C, Z - C)
    g.where(0, 8, 0, 150, G + 4, 150, lambda X, Y, Z: (D(X, Z) < 72.5 + g.noise(X + Y * .6, Z - Y * .6, 14, 3) * 2.4) | (np.hypot(X - 27, Z - 27) < 19 + g.noise(X + Y, Z, 9, 5) * 1.5), 'air')
    g.where(0, 2, 0, 150, 7, 150, lambda X, Y, Z: ((D(X, Z) < 74) | (np.hypot(X - 27, Z - 27) < 20)) & (Y <= 6 + g.noise(X, Z, 11, 8) * 1.6), 'cloud')
    rim = lambda X, Y, Z: R + g.noise(X, Z, 8, 11) * 1.6 - ((X < 74) & (Z < 74)) * np.maximum(0, R - 27 - g.noise(X + Y, Z - Y, 5, 4) * 2.2)
    g.where(C - 62, G - 40, C - 62, C + 62, G + 4, C + 62, lambda X, Y, Z: (D(X, Z) <= rim(X, Y, Z) * np.clip(1 - ((G - Y).clip(0) / 38) ** 1.7, 0, 1) ** .75) & (Y <= G + LV(D(X, Z))), ROCK)
    top = lambda test: (lambda X, Y, Z: (D(X, Z) <= rim(X, Y, Z)) & (Y == G + LV(D(X, Z))) & test(X, Z))
    g.where(C - 62, G, C - 62, C + 62, G + 4, C + 62, top(lambda X, Z: True), LAWN)
    street = lambda X, Z: (abs(D(X, Z) - 28) < 3.6) | (abs(D(X, Z) - 44.7) < 2.4) | (abs(X - C) < 3.4) | (abs(Z - C) < 3.4) | (D(X, Z) > 53.4) | (D(X, Z) < 20)
    g.where(C - 62, G, C - 62, C + 62, G + 4, C + 62, top(street), PAVE)
    # broken paper and blueprint where the quarter tore off
    g.where(C - 34, G - 30, C - 34, C, G + 3, C, lambda X, Y, Z: (D(X, Z) > 24.5) & (D(X, Z) <= rim(X, Y, Z)) & (g.noise(X * 2 + Y, Z * 2 - Y, 5, 21) > .25), CRACK)
    for k in range(720):  # balustrade on the Rim, open at the bridges
        a = 2 * pi * k / 720; x, z = round(C + cos(a) * (R - 2.4)), round(C + sin(a) * (R - 2.4))
        if min(abs(x - C), abs(z - C)) > 5 and not (x < 76 and z < 76) and not g.free(x, G, z): g.set(x, G + 1, z, f'{M}_wall'); k % 40 == 0 and g.set(x, G + 2, z, f'{M}_slab[type=bottom]')


def quorum(g):
    """The founders' hall: the curtain, the cloakroom, the way down, and the Great Bell on the roof."""
    y = G + 4; x0, x1, z0, z1 = C - 13, C + 13, C - 12, C + 11
    g.hollow(x0, y, z0, x1, y + 13, z1, WALL, floor='polished_diorite'); g.floor(x0 + 1, y, z0 + 1, x1 - 1, z1 - 1, M, checker='polished_diorite', border=CB)
    for x in range(x0, x1 + 1, 4): g.column(x, y + 1, z1 + 3, 11, M, cap=GQ); g.set(x, y, z1 + 3, CB)
    g.box(x0 - 1, y + 12, z1 + 1, x1 + 1, y + 12, z1 + 4, M); g.box(x0 - 1, y + 13, z1 + 1, x1 + 1, y + 13, z1 + 4, GQ); g.gable(x0 - 1, y + 14, z1 - 1, x1 + 1, z1 + 4, GQ, 'z', pitch=.5, wall=AP); g.floor(x0, y, z1 + 1, x1, z1 + 4, PAVE)
    g.arch(C, y + 1, z1, 5, 8, CB, 'south', deep=1)
    for x in (C - 9, C + 9): g.window(x, y + 3, z1, 3, 7, 'south', 'chapel_glass', CB)
    for z in range(z0 + 4, z1, 6): g.window(x0, y + 3, z, 3, 7, 'west', 'chapel_glass', CB); g.window(x1, y + 3, z, 3, 7, 'east', 'chapel_glass', CB)
    # the curtain, and what is behind it
    g.box(C - 5, y + 1, z0 + 4, C + 5, y + 9, z0 + 4, 'founders_curtain'); g.box(C - 6, y + 1, z0 + 1, C - 6, y + 10, z0 + 4, M); g.box(C + 6, y + 1, z0 + 1, C + 6, y + 10, z0 + 4, M); g.box(C - 6, y + 10, z0 + 1, C + 6, y + 10, z0 + 4, M)
    g.box(C - 5, y + 1, z0 + 1, C + 5, y + 9, z0 + 3, 'air'); g.box(C - 2, y + 2, z0 + 1, C + 2, y + 7, z0 + 1, 'the_page'); g.box(C - 3, y + 1, z0 + 1, C + 3, y + 1, z0 + 1, BR); g.set(C - 4, y + 9, z0 + 2, 'morning_lamp'); g.set(C + 4, y + 9, z0 + 2, 'morning_lamp')
    g.mark('point:curtain', C, y + 1, z0 + 6); g.mark('point:founder_chair', C + 4, y + 1, z0 + 7); g.mark('point:crane_quorum', C - 4, y + 1, z0 + 8)
    for i in range(3):  # two hundred seats, eleven of them warm
        for x in (*range(x0 + 4, C - 2), *range(C + 3, x1 - 3)): g.set(x, y + 1, C - 1 + i * 3, 'birch_stairs[facing=south]')
    g.rug(C - 1, y + 1, z0 + 6, C + 1, z1 - 1, 'red')
    for x, z in ((C - 8, C - 3), (C + 8, C - 3), (C - 8, C + 6), (C + 8, C + 6), (C, C + 2)): g.hanging_lamp(x, y + 12, z, 3, 'morning_lamp')
    g.shelf(x0 + 1, y + 1, z0 + 6, 5, 4, 'east'); g.set(x0 + 1, y + 1, z1 - 2, 'chest[facing=east]'); g.mark('chest:founders_chest', x0 + 1, y + 1, z1 - 2)
    for z in range(z1 - 7, z1 - 3): g.set(x0 + 1, y + 2, z, 'tripwire_hook[facing=east]')
    # down to the gallery, up to the bell
    g.spiral(x1 - 4, y - 31, C + 7, 3, 31, CB, pole=M); g.box(x1 - 7, y + 1, C + 7, x1 - 7, y + 1, C + 7, 'air')
    for a in range(0, 31, 6): g.set(x1 - 4, y - a - 2, C + 7, 'morning_lamp')
    g.box(x0 - 5, y, C - 5, x0 - 1, y + 14, C - 1, WALL); g.box(x0 - 4, y + 1, C - 4, x0 - 2, y + 15, C - 2, 'air'); g.arch(x0 - 3, y + 1, C - 1, 1, 3, None, 'south'); g.set(x0 - 4, y + 5, C - 1, 'morning_lamp')
    r = y + 14; g.floor(x0, r - 1, z0, x1, z1, PAVE); g.box(x0 - 5, r, C - 5, x0 - 1, r, C - 1, GQ); g.box(x0 - 4, r, C - 4, x0 - 2, r + 2, C - 2, 'air'); g.box(x0 - 4, r - 1, C - 4, x0 - 2, r - 1, C - 2, PAVE); g.ladder(x0 - 3, y + 1, C - 4, 14, 'south'); g.battlement(x0, r, z0, x1, z1 - 2, M, every=3); g.box(x0 - 1, r, C - 4, x0, r + 2, C - 2, 'air')
    for z in range(z0, z1 + 1, 6):
        for x, f in ((x0 - 1, 'west'), (x1 + 1, 'east')): x0 - 6 < x < x0 and C - 6 < z < C or (g.box(x, y + 1, z, x, y + 12, z, CB), g.set(x, y + 13, z, GQ))
    g.box(x0 - 1, y + 13, z0 - 1, x1 + 1, y + 13, z0 - 1, GQ); [g.box(x, y + 1, z0 - 1, x, y + 12, z0 - 1, CB) for x in range(x0, x1 + 1, 4)]
    for x in range(x0, x1 + 1, 8): g.set(x, y + 14, z1 + 1, SAINT + '[facing=south]') if g.free(x, y + 14, z1 + 1) else None


def gallery(g):
    """Under the hall: a round room with eight screws in its walls. The ninth hole has no thread."""
    y = G - 27; g.cyl(C, y, C, 25, 14, CB); g.cyl(C, y + 1, C, 23, 12, 'air'); g.cyl(C, y, C, 23, 1, M); g.ring(C, y, C, 21, BR); g.ring(C, y, C, 11, BR); g.cyl(C, y, C, 4, 1, 'polished_diorite')
    for k in range(16): a = k * pi / 8; g.line((C + cos(a) * 12, y, C + sin(a) * 12), (C + cos(a) * 20, y, C + sin(a) * 20), CB)
    for d in ARMS:
        a = radians(d); x, z = C + cos(a) * 22.5, C + sin(a) * 22.5
        for i in range(7): b = i * pi / 3.5; g.line((x + cos(a) * 1, y + 6 + sin(b) * 3, z + sin(a) * 1), (x + cos(a) * 1 - sin(a) * cos(b) * 3, y + 6 + sin(b) * 3, z + sin(a) * 1 + cos(a) * cos(b) * 3), BR)
        g.sphere(x, y + 6, z, 2.3, 'great_lock'); g.line((x, y + 6, z), (x - cos(a) * 3, y + 6, z - sin(a) * 3), BR, .8); g.line((x, y + 9, z), (x, y + 13, z), BR, .6)
        q = a + radians(22.5); g.set(C + cos(q) * 22, y + 4, C + sin(q) * 22, 'morning_lamp'); g.box(C + cos(q) * 22, y + 1, C + sin(q) * 22, C + cos(q) * 22, y + 3, C + sin(q) * 22, f'{M}_wall')
    for r, ring_ in ((19, 0), (17, 1)): g.where(C - 22, y + 11, C - 22, C + 22, y + 11, C + 22, lambda X, Y, Z: abs(np.hypot(X - C, Z - C) - r) < .7, f'{BR}_slab[type=top]')
    for a in (45, 135, 225, 315): g.set(round(C + cos(radians(a)) * 16), y + 1, round(C + sin(radians(a)) * 16), 'bell_stand')
    g.mark('point:screw_gallery', C, y + 1, C + 12); g.mark('point:frame_spot', C, y + 1, C); g.mark('rematch:iron_frame', C + 13, y + 1, C + 3)
    # the well: step off. Beside it the water that brings you back
    wx, wz = C - 14, C + 14; g.cyl(wx, 9, wz, 4, y - 8, 'air')
    g.cyl(wx, y - 14, wz, 4.6, 16, M, t=1); g.cyl(wx, y - 14, wz, 3.5, 16, 'air'); g.box(wx + 3, y + 1, wz - 4, wx + 5, y + 3, wz - 1, 'air'); g.box(wx - 1, y + 1, wz - 6, wx + 2, y + 3, wz - 3, 'air')
    g.set(wx - 3, y + 1, wz, M); g.box(wx - 1, 4, wz, wx - 1, y, wz, 'water'); g.set(wx - 1, 3, wz, 'soul_sand'); g.set(wx - 2, 3, wz, M)
    for h in range(4, y + 1):
        for a, b in ((-3, 0), (-2, 1), (-1, 1), (-2, -1), (-1, -1)): g.set(wx + a, h, wz + b, 'chapel_glass')
        g.set(wx, h, wz, 'chapel_glass' if h not in (8, 9, y) else 'air')
    g.floor(wx - 1, y, wz - 4, wx + 3, wz - 2, M); g.ladder(wx - 2, 8, wz, y - 6, 'east'); g.set(wx - 2, y + 1, wz - 1, 'air'); g.set(wx - 2, y, wz - 1, M); g.set(wx - 1, y, wz - 1, M); g.set(wx, y, wz - 1, M); g.set(wx + 1, y, wz - 2, M)
    g.mark('sign:Step off. It is only falling. The water brings you back.', wx + 2, y + 1, wz - 3); g.mark('point:well', wx + 1, y + 1, wz); g.mark('point:water_shaft', wx, 8, wz)


def under(g):
    """Cloud for a floor, eight arms for walls. The drum in the middle holds the nine rooms."""
    y = 8; g.cyl(C, 2, C, 32, 6, 'cloud'); g.ring(C, y - 1, C, 31, M, t=4); g.cyl(C, y - 1, C, 15, 1, PAVE); g.tube(C, y, C, 13, 15, WALL, t=1.5); g.cyl(C, y + 15, C, 14.4, 1, M); g.cone(C, y + 16, C, 13, 7, SL, r2=2); g.cyl(C, y + 23, C, 2, G - 64 - y, M)
    for a in range(0, 360, 90): b = radians(a); g.path([(C + cos(b) * 14, y - 1, C + sin(b) * 14), (C + cos(b) * 30, y - 1, C + sin(b) * 30)], M, 4)
    wx, wz = C - 14, C + 14; g.cyl(wx, y - 1, wz, 5, 1, PAVE); g.box(wx + 1, y, wz - 1, wx + 1, y + 1, wz + 1, 'air'); g.path([(wx, y - 1, wz), (wx - 7, y - 1, wz + 7)], M, 4); g.set(wx - 1, y - 1, wz, 'water'); g.set(wx - 2, y - 1, wz, M); g.box(wx - 2, y, wz - 1, wx - 2, y + 1, wz - 1, 'air'); g.set(wx, y - 1, wz, M)
    for k in range(9):  # eight white doors, and one that was measured and never hung
        b = radians(40 * k + 20); x, z = C + cos(b) * 13, C + sin(b) * 13; m = 'great_lock' if k else 'smooth_quartz'
        for w in (-1.4, 0, 1.4): g.line((x - sin(b) * w, y, z + cos(b) * w), (x - sin(b) * w, y + 5, z + cos(b) * w), 'smooth_quartz' if k else CRACK, .5)
        g.line((x + cos(b), y + 7, z + sin(b)), (x + cos(b), y + 8, z + sin(b)), m, .8); g.set(round(C + cos(b + .33) * 14.6), y + 3, round(C + sin(b + .33) * 14.6), 'morning_lamp'); g.box(round(C + cos(b + .33) * 14.6), y, round(C + sin(b + .33) * 14.6), round(C + cos(b + .33) * 14.6), y + 2, round(C + sin(b + .33) * 14.6), f'{M}_wall')
    for d in ARMS:
        b = radians(d); x, z = round(C + cos(b) * 30.5), round(C + sin(b) * 30.5); lamp(g, round(C + cos(b + .2) * 29), y, round(C + sin(b + .2) * 29), 2); d in (112.5, 292.5) and bench(g, x, y, z)
    for d in ARMS:   # daylight between the arms, or nobody sees that they are arms
        for turn, r, low, high in ((0, 22, 14, G - 50), (0, 58, 14, G - 8), (22.5, 46, 14, G - 40), (11, 30, G - 52, G - 40)):
            b = radians(d + turn); [g.light(round(C + cos(b) * r), h, round(C + sin(b) * r), 15) for h in range(low, high, 8)]
    a = radians(ARMS[1]); g.mark('point:the_palm', C + cos(a) * 29, y, C + sin(a) * 29); g.mark('point:crane_under', C + cos(a) * 31, y, C + sin(a) * 31 - 2); g.mark('sign:Nine rooms. C. Pugh, mason. The ninth was measured and is elsewhere.', C + cos(.35) * 16, y, C + sin(.35) * 16)
    # the hole in the arm of Weight. 140 years old and still wet
    a = radians(ARMS[6]); x, yy, z = C + cos(a) * 38, 34, C + sin(a) * 38; g.line((x + cos(a) * 9, yy, z + sin(a) * 9), (x - cos(a) * 9, yy, z - sin(a) * 9), 'honeycomb_block', 2.6); g.line((x + cos(a) * 9, yy, z + sin(a) * 9), (x - cos(a) * 9, yy, z - sin(a) * 9), 'air', 1.6)
    for h in range(8, yy - 1): g.set(round(x - cos(a) * 7), h, round(z - sin(a) * 7), 'honey_block')
    g.mark('sign:Do not put your hand in it. It is somebody\'s.', C + cos(a) * 28, y, C + sin(a) * 28); g.mark('chest:masons_box', C + 17, y, C + 3); g.set(C + 17, y, C + 3, 'chest[facing=east]')


def town(g):
    y2, y4 = G + 2, G + 4
    for x0, z0, x1, z1, lvl, door, h, wall, gilt, tall in (
        (C + 9, C + 33, C + 17, C + 40, y2, 'west', 5, AP, GS, 1), (C - 17, C + 33, C - 9, C + 40, y2, 'east', 4, WALL, GS, 2), (C + 21, C + 25, C + 29, C + 32, y2, 'south', 4, WALL, GS, 3), (C - 30, C + 24, C - 22, C + 31, y2, 'south', 5, AP, GS, 2),
        (C + 32, C + 8, C + 40, C + 16, y2, 'north', 4, AP, GT, 4), (C + 32, C - 17, C + 40, C - 9, y2, 'south', 5, WALL, GT, 2), (C + 24, C - 32, C + 32, C - 24, y2, 'south', 4, AP, GT, 3), (C + 8, C - 41, C + 16, C - 33, y2, 'west', 4, WALL, GT, 2),
        (C - 41, C + 8, C - 33, C + 16, y2, 'north', 4, WALL, GS, 3)):
        g.box(x0 - 1, lvl - 3, z0 - 1, x1 + 1, lvl, z1 + 1, PAVE); g.box(x0 - 2, lvl + 1, z0 - 2, x1 + 2, lvl + 14, z1 + 2, 'air'); cottage(g, x0, lvl, z0, x1, z1, h, door, wall, gilt); upper(g, x0, lvl + h + 1, z0, x1, z1, tall, wall, gilt)
    # stairs out of the way of the doors are not needed: every terrace has a low step all round. Hedges, lamps, benches
    for a in range(-80, 181, 13):
        b = radians(a); on = lambda r: (round(C + cos(b) * r), round(C + sin(b) * r))
        if min(abs(on(28)[0] - C), abs(on(28)[1] - C)) > 5: x, z = on(24.6); lamp(g, x, y4 + 1, z)
        if min(abs(on(50)[0] - C), abs(on(50)[1] - C)) > 6: x, z = on(50); g.free(x, G + 1, z) and (g.bush(x, G + 1, z, HEDGE, 1.6) if a % 2 else beds(g, [(x + i, z + j) for i in (-1, 0, 1) for j in (-1, 0, 1)], G))
    for a, r, f in ((10, 53, 'west'), (35, 53, 'west'), (60, 53, 'north'), (100, 53, 'north'), (125, 53, 'east'), (150, 53, 'east'), (-20, 53, 'west'), (-50, 53, 'south'), (-75, 53, 'south')): b = radians(a); bench(g, round(C + cos(b) * r), G + 1, round(C + sin(b) * r), f)
    for (a, r), k in zip(((85, 47), (50, 47), (12, 47), (-30, 47), (-78, 47), (118, 47), (165, 47)), range(1, 8)):
        b = radians(a); x, z = round(C + cos(b) * r), round(C + sin(b) * r); g.box(x, G - 1, z, x, G, z, PAVE); g.box(x, G + 1, z, x, G + 3, z, 'air'); g.set(x, G + 1, z, 'street_bell'); g.mark(f'point:bell_{k}', x + (1 if x < C else -1), G + 1, z)
    # south square: the carp's fountain, the baker, the mason's yard
    g.cyl(C, y4, C + 25, 5, 1, M); g.fountain(C, y4 + 1, C + 25, 4, M, lamp='morning_lamp'); g.mark('npc:carp', C, y4 + 2, C + 22); g.mark('mob:fountain_carp:2', C + 2, y4 + 1, C + 26); g.mark('point:fountain', C, y4 + 1, C + 31); g.set(C + 5, y4 + 1, C + 25, 'wishing_rim'); g.mark('point:wishing', C + 5, y4 + 2, C + 25)
    g.market_stall(C + 13, y4 + 1, C + 25, 'west', ('white', 'orange'), 'birch'); g.mark('npc:remember', C + 11, y4 + 1, C + 25); g.set(C + 15, y4 + 1, C + 23, 'furnace[facing=west,lit=true]'); g.mark('point:oven', C + 13, y4 + 1, C + 22)
    g.mark('npc:increase', C - 12, y4 + 1, C + 26); bench(g, C - 14, y4 + 1, C + 26, 'east'); g.mark('point:increase_bench', C - 13, y4 + 1, C + 25)
    x, z = C - 24, C + 16; g.floor(x - 3, y4, z - 3, x + 3, z + 3, CB); g.crates(x - 2, y4 + 1, z - 2, 5, mix((M, 2), (CB, 1), ('hanging_stone', 1))); g.set(x + 2, y4 + 1, z - 2, 'stonecutter[facing=south]'); g.set(x + 2, y4 + 1, z - 1, 'anvil[facing=south]'); g.mark('npc:clement', x, y4 + 1, z + 1); g.mark('chest:masons_box', x - 3, y4 + 1, z + 2); g.set(x - 3, y4 + 1, z + 2, 'chest[facing=east]')
    g.mark('npc:hopestill', C + 13, y2 + 1, C + 37); g.mark('chest:town_cupboard', C + 25, y2 + 1, C + 28); g.mark('chest:town_cupboard', C - 13, y2 + 1, C + 36); g.mark('chest:town_cupboard', C + 36, y2 + 1, C - 13); g.mark('point:attic', C + 13, y2 + 1, C + 36)
    for x, z in ((C + 25, C + 28), (C - 13, C + 36), (C + 36, C - 13)): g.set(x, y2 + 1, z, 'chest[facing=south]')
    # Quorum garden, north east: hedges and the Peacock
    px, pz = C + 19, C - 17; g.cyl(px, y4, pz, 7, 1, LAWN); g.ring(px, y4 + 1, pz, 7, HEDGE); g.box(px - 8, y4 + 1, pz + 5, px - 3, y4 + 3, pz + 8, 'air'); beds(g, [(px + round(cos(a) * 5), pz + round(sin(a) * 5)) for a in np.linspace(0, 6, 12)], y4); g.mark('boss:peacock', px, y4 + 1, pz); g.mark('rematch:peacock', px - 5, y4 + 1, pz + 6)
    # half-done things: a pergola with one beam missing, a stair one step short
    for i in range(4):
        for s in (-2, 2): g.box(C + 40 + i * 3, G + 1, C + 26 + s, C + 40 + i * 3, G + 3, C + 26 + s, f'{M}_wall') if hypot(40 + i * 3, 26 + s) < 54 else None
    # Bell Street: the west axis ends at the edge of the Fall. One bench looks at it
    bench(g, C - 33, G + 3, C - 1, 'north', 'crane_bench'); g.box(C - 34, G + 2, C - 2, C - 32, G + 2, C + 1, PAVE); g.box(C - 34, G + 3, C, C - 32, G + 5, C + 1, 'air'); g.mark('point:crane_bench', C - 33, G + 3, C); g.mark('point:bell_street', C - 30, G + 4, C + 2); lamp(g, C - 36, G + 3, C + 4)
    # gates and bridges over the gulf
    for f, dx, dz in (('south', 0, 1), ('east', 1, 0), ('west', -1, 0)):
        p, q = (C + dx * 55, G, C + dz * 55), (C + dx * 74, G, C + dz * 74)
        if f != 'west': g.bridge(p, q, M, 5, f'{M}_wall', lamps='morning_lamp'); [g.line((C + dx * r, G - 1, C + dz * r), (C + dx * 55, G - 11, C + dz * 55), CB, .8) for r in (62, 66)]
        else: g.bridge(p, (C - 64, G, C), M, 5, f'{M}_wall'); g.bridge((C - 69, G, C), (1, G, C), M, 5, f'{M}_wall'); [g.set(C - 65 - i, G, C + j, 'hanging_stone') for i in range(4) for j in (-1, 0, 1) if (i + j) % 3]
        for s in (-4, 4): x, z = C + dx * 53 + dz * s, C + dz * 53 + dx * s; g.box(x - 1, G + 1, z - 1, x + 1, G + 12, z + 1, WALL); g.spire(x, G + 10, z, 2.4, 9, GR); g.set(x - dx * 2, G + 5, z - dz * 2, 'morning_lamp')
        a, b = (C + dx * 53 - dz * 3, C + dz * 53 - dx * 3), (C + dx * 53 + dz * 3, C + dz * 53 + dx * 3); g.box(a[0], G + 7, a[1], b[0], G + 8, b[1], M); g.box(a[0], G + 9, a[1], b[0], G + 9, b[1], GR); g.set(C + dx * 53, G + 10, C + dz * 53, SAINT + f'[facing={f}]')
    g.mark('npc:experience', C + 5, G + 1, C + 50); g.mark('sign:EVERWELL. Mind the view.', C - 5, G + 1, C + 50); g.mark('point:south_gate', C, G + 1, C + 50); g.mark('point:crane_square', C + 6, y4 + 1, C + 20); g.mark('point:founder_square', C - 6, y4 + 1, C + 18)
    for k, d in enumerate(ARMS):
        b = radians(d); fall = 180 < d < 270; r = 50 if not fall else 0
        if not fall: g.mark(f'point:five_{k + 1}', C + cos(b) * r, G + 1, C + sin(b) * r)


def upper(g, x0, y, z0, x1, z1, n, wall, gilt):
    """More floors on a cottage, each with somebody's room in it, and a gold cap. y is the floor of the first one."""
    g.box(x0 - 1, y, z0 - 1, x1 + 1, y + 16, z1 + 1, 'air'); mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
    for i in range(n):
        Y = y + i * 5; g.box(x0 - 1, Y, z0 - 1, x1 + 1, Y, z1 + 1, f'{gilt}_slab[type=top]'); g.hollow(x0, Y, z0, x1, Y + 5, z1, wall if i % 2 else (WALL if wall is AP else AP), floor='birch_planks')
        for x, z in ((x0, z0), (x0, z1), (x1, z0), (x1, z1)): g.box(x, Y + 1, z, x, Y + 5, z, CB)
        for f, x, z in (('south', mx, z1), ('north', mx, z0), ('west', x0, mz), ('east', x1, mz)): g.window(x, Y + 2, z, 3 if i % 2 else 1, 2, f, 'chapel_glass', CB if i % 2 else None, style='flat')
        g.bed(x0 + 1, Y + 1, z0 + 1, 'south', ('white', 'pink', 'light_blue', 'orange')[i % 4]); g.table(mx, Y + 1, mz, 1, 1, 'birch'); g.set(mx, Y + 2, mz, CANDLE); g.shelf(x1 - 2, Y + 1, z0 + 1, 2, 3, 'south')
    Y = y + n * 5; g.ladder(x1 - 1, y - 4, z1 - 1, n * 5, 'north'); g.box(x0 - 1, Y, z0 - 1, x1 + 1, Y, z1 + 1, gilt)
    if n > 2: g.cyl(mx, Y + 1, mz, 3.4, 3, wall); g.cyl(mx, Y + 1, mz, 2.4, 3, 'air'); g.cyl(mx, Y + 4, mz, 4, 1, gilt); g.dome(mx, Y + 5, mz, 3.6, gilt, h=5); g.spire(mx, Y + 9, mz, 1, 5, gilt)
    else: g.hip(x0, Y + 1, z0, x1, z1, gilt, pitch=1.4); g.set(mx, next(q for q in range(Y + 14, Y, -1) if not g.free(mx, q, mz)) + 1, mz, 'lightning_rod')


def exploded(g, x, y, z, seed=0):
    """A house in the act of coming apart: floor, four walls and a roof, each on its own."""
    g.box(x - 4, y, z - 4, x + 4, y, z + 4, 'birch_planks'); g.table(x - 1, y + 1, z, 2, 1, 'birch'); g.bed(x + 3, y + 1, z - 3, 'south', 'pink'); g.set(x - 3, y + 1, z - 3, 'furnace[facing=south]'); g.set(x - 3, y + 2, z - 3, 'flower_pot')
    for f, dx, dz, lift in (('north', 0, -7, 2), ('west', -7, 0, 3), ('east', 7, 0, 1)):
        a, b = (x + dx - (4 if dz else 0), z + dz - (4 if dx else 0)), (x + dx + (4 if dz else 0), z + dz + (4 if dx else 0)); g.box(a[0], y + lift, a[1], b[0], y + lift + 4, b[1], AP)
        g.window(x + dx, y + lift + 1, z + dz, 3, 3, f, 'chapel_glass', CB); g.rng.random(); [g.set(a[0] + (i if dz else 0), y + lift + 5, a[1] + (i if dx else 0), f'{AP}_slab[type=bottom]') for i in range(0, 9, 2)]
    g.gable(x - 5, y + 10, z - 4, x + 5, z + 4, SL, 'x', wall=AP); g.box(x + 3, y + 17, z - 2, x + 3, y + 19, z - 2, CB); debris(g, x, y + 7, z, 5, 26, seed + 3); g.set(x, y + 8, z, 'morning_lamp')


def the_fall(g):
    y = G + 5; tx, ty, tz = TOWER[0]
    for i, p in enumerate(((50, y, 49, 7, 13), (36, y + 2, 53, 6, 11), (24, y - 3, 62, 11, 16), (52, y + 3, 31, 8, 14), (65, y, 19, 6, 11), (41, y + 6, 38, 5, 9))): rockball(g, *p, seed=i)
    for x, yy, z, r in ((60, y + 14, 34, 3), (33, y + 13, 46, 3), (17, y + 10, 48, 3), (58, y - 14, 40, 4), (40, y - 18, 56, 4), (12, y - 12, 42, 3), (70, y + 12, 26, 2), (44, y + 21, 40, 3)): rockball(g, x, yy, z, r, r * 2, seed=x)
    # The Even Keel: a café on one of the stones
    for x, z in ((47, 46), (52, 46), (47, 51)): g.set(x, y + 1, z, 'birch_fence'); g.set(x, y + 2, z, 'white_carpet'); g.set(x + 1, y + 1, z, 'birch_stairs[facing=east]'); g.set(x - 1, y + 1, z, 'birch_stairs[facing=west]'); g.box(x, y + 3, z, x, y + 3, z, 'chain[axis=y]'); g.box(x - 1, y + 4, z - 1, x + 1, y + 4, z + 1, 'orange_wool' if z == 46 else 'white_wool')
    g.box(52, y + 1, 51, 54, y + 1, 51, 'birch_planks'); g.set(52, y + 2, 51, 'flower_pot'); g.set(54, y + 2, 51, 'cake'); g.set(54, y + 1, 52, 'smoker[facing=north,lit=true]'); g.mark('npc:temperance', 53, y + 1, 49); g.mark('point:cafe', 50, y + 1, 49); g.mark('sign:THE EVEN KEEL. Please do not ring for service.', 48, y + 1, 54); lamp(g, 55, y + 1, 47, 2)
    # half a bedroom, a house in pieces, a man on his way down from a ladder
    for i in range(-4, 5): g.box(36 + i, y + 3, 49, 36 + i, y + 3 + max(0, 4 - abs(i - 1)), 49, AP); g.box(32, y + 3, 53 + i, 32, y + 3 + max(0, 3 - abs(i)), 53 + i, WALL) if abs(i) < 4 else None
    g.bed(34, y + 3, 50, 'south', 'light_blue'); g.box(38, y + 3, 49, 39, y + 5, 49, 'air'); g.set(36, y + 5, 49, 'chapel_glass'); g.mark('chest:fallen_trunk', 39, y + 3, 53); g.set(39, y + 3, 53, 'chest[facing=west]'); debris(g, 34, y + 11, 52, 4, 18, 5)
    exploded(g, 52, y + 3, 31, 2); exploded(g, 24, y + 14, 62, 6)
    g.box(65, y + 1, 16, 65, y + 9, 16, WALL); g.ladder(65, y + 1, 17, 8, 'south'); g.set(65, y + 4, 20, 'barrier'); g.mark('npc:wait', 65, y + 5, 20); g.mark('point:ladder', 66, y + 1, 21); g.set(63, y + 1, 21, 'cauldron'); g.set(67, y + 4, 19, 'flower_pot')
    # the bell clapper, loose on its chain
    g.mark('boss:clapper', 24, y - 2, 62); g.mark('rematch:clapper', 32, y - 2, 65); debris(g, 24, y + 6, 62, 7, 14, 8)
    # ways people have built since, and two that hold only while nobody rings
    B = lambda p, q, **k: g.bridge(p, q, 'birch_planks', 2, 'birch_fence', **k)
    g.box(51, G + 1, 57, 60, G + 4, 62, PAVE); g.box(51, G + 5, 57, 60, G + 8, 62, 'air'); B((52, G + 4, 58), (51, y, 54)); B((45, y, 50), (41, y + 2, 52)); B((32, y + 2, 57), (28, y - 3, 60)); B((50, y, 43), (52, y + 3, 38)); B((56, y + 3, 27), (61, y, 22)); B((38, y + 2, 48), (41, y + 5, 42))
    for i in range(7): g.box(41, y + 7 + i, 34 - i, 42, y + 7 + i, 34 - i, 'hanging_stone' if i % 3 == 0 else 'loose_stone')
    g.box(39, y + 13, 26, 42, y + 13, 27, M)
    washing(g, (50, y + 6, 42), (52, y + 8, 36)); washing(g, (42, y + 10, 42), (36, y + 8, 49), 1); washing(g, (60, y + 9, 31), (64, y + 10, 22), 2); washing(g, (30, y + 8, 55), (33, y + 7, 53), 3)
    for x, yy, z, s, n, k in ((44, y + 10, 46, 8, 60, 11), (30, y + 4, 40, 8, 40, 12), (60, y + 6, 40, 6, 30, 13), (40, y - 12, 42, 10, 50, 14), (15, y + 4, 40, 5, 20, 15)): debris(g, x, yy, z, s, n, k)
    headroom(g, 28, G - 4, 18, 64, G + 14, 64)
    for i in range(7):
        for x in (40, 43): g.set(x, y + 7 + i, 34 - i, 'hanging_stone'); g.set(x, y + 8 + i, 34 - i, 'birch_fence')
    g.mark('sign:TO THE FALLING TOWER. Over the planks, past the café, through half a bedroom, up the loose steps.', 54, G + 5, 60); g.mark('sign:Tower: over these planks, please.', 45, y + 1, 48); g.mark('sign:Tower: through the doorway. It used to be the bathroom.', 37, y + 3, 51)
    g.set(37, y + 24, 34, 'iron_bars'); g.set(37, y + 23, 34, 'lightning_rod[facing=down]'); g.box(37, y + 14, 34, 37, y + 22, 34, 'chain[axis=y]')  # the hook of the Sixth
    g.mark('sign:A climbing hook, stamped VI. It has not come down yet.', 40, y + 7, 38); g.mark('point:fall_room', 39, y + 4, 48); g.mark('point:fall_hook', 41, y + 7, 38); g.mark('point:five_5', 22, y - 2, 66); g.mark('point:five_6', 62, y + 1, 22); g.mark('point:fall_edge', 57, G + 5, 58)
    tower(g)
    for i in range(7): g.box(41, y + 8 + i, 34 - i, 42, y + 11 + i, 34 - i, 'air')
    g.box(39, y + 14, 26, 42, y + 17, 28, 'air')


def tower(g):
    """Five floors of a bell tower, pulled apart. Each ring in here lets one of them go."""
    for i, (x, y, z) in enumerate(TOWER):
        last = i == 4
        if last: rockball(g, x, y, z, 14, 18, seed=33)
        else: g.cyl(x, y - 1, z, 12, 1, 'tower_floor'); g.cyl(x, y, z, 13, 1, 'tower_floor')
        g.where(x - 15, y + 1, z - 15, x + 15, y + 5, z + 15, lambda X, Y, Z: (abs(np.hypot(X - x, Z - z) - 14.3) < .8) & (Y - y < 1.6 + 3.4 * abs(np.sin(np.arctan2(Z - z, X - x) * 2.5 + i * 1.3))), WALL)
        for k in range(4): a = k * pi / 2 + .5 + i * .22; q = (round(x + cos(a) * 14.3), round(z + sin(a) * 14.3)); g.box(q[0], y - 2, q[1], q[0], y + 5, q[1], CB); g.set(q[0], y + 6, q[1], 'morning_lamp')
        debris(g, x, y + 5, z, 9, 12, 40 + i, mats=(CB, f'{CB}_slab[type=top]', 'hanging_stone', BR)) if i else None
    x, y, z = TOWER[0]
    g.box(x + 11, y + 1, z - 4, x + 15, y + 4, z + 1, 'air'); g.dome(x, y + 14, z, 11, SL, h=8, inside=None); g.box(x, y + 11, z, x, y + 20, z, 'chain[axis=y]'); g.box(x - 6, y + 13, z, x + 6, y + 13, z, 'birch_log[axis=x]')
    g.mark('boss:bellkeeper', x, y + 1, z); g.mark('point:bell_floor', x, y + 1, z); g.mark('point:falling_tower', x + 9, y + 1, z - 2); g.mark('rematch:bellkeeper', 44, G + 12, 39); g.mark('point:bell_stone', 44, G + 13, 39); g.mark('point:tower_core', x, y + 1, z)
    x, y, z = TOWER[4]; g.mark('point:rudd_seat', x + 4, y + 1, z + 5); g.mark('chest:fallen_trunk', x - 6, y + 1, z + 4); g.set(x - 6, y + 1, z + 4, 'chest[facing=east]'); g.box(x + 9, y + 1, z + 7, x + 13, y + 4, z + 11, 'air')
    rockball(g, 52, G - 9, 49, 5, 8, seed=44); g.bridge((41, G - 14, 38), (49, G - 9, 46), 'birch_planks', 2, 'birch_fence'); g.box(54, G - 9, 51, 57, G + 5, 54, WALL); g.box(55, G - 8, 52, 56, G + 7, 53, 'air'); g.ladder(56, G - 8, 53, 13, 'west'); g.arch(54, G - 8, 52, 1, 2, None, 'west'); g.set(54, G - 5, 52, 'morning_lamp'); g.box(55, G + 5, 54, 57, G + 7, 57, 'air'); g.box(55, G + 4, 54, 57, G + 4, 57, PAVE); g.set(56, G + 4, 53, 'ladder[facing=west]')


# --- what makes it heaven at first sight ------------------------------------------------------------------------------
STAIR = 222                     # middle of the arrival lawn, on the long axis of the city
ROOF, BF = G + 18, G + 86       # foot of the tower on the roof of Quorum House, floor of the bell chamber
CT = BF + 34                    # the crown: the highest garden


def cloud(g, x, y, z, r, seed=0, n=6, m='cloud'):
    """A heap of cloud with a flat foot. Never covers what stands there."""
    rng = np.random.default_rng(seed + int(x) * 31 + int(z)); S = [(x, y, z, r)] + [(x + rng.normal(0, r * .7), y + rng.random() * r * .3, z + rng.normal(0, r * .7), r * (.45 + rng.random() * .35)) for _ in range(n)]; k = int(r * 2.4)
    lo = [max(0, int(v)) for v in (x - k, y - r * .4, z - k)]; hi = [min(a, int(v) + 1) for a, v in zip(g.size, (x + k, y + r * 1.4, z + k))]
    if any(a >= b for a, b in zip(lo, hi)): return
    a = g.a[lo[0]:hi[0], lo[1]:hi[1], lo[2]:hi[2]].copy() if False else g.a[lo[0]:hi[0], lo[1]:hi[1], lo[2]:hi[2]]; X, Y, Z = np.meshgrid(*(np.arange(p, q) for p, q in zip(lo, hi)), indexing='ij', sparse=True); hit = np.zeros(a.shape, bool)
    for sx, sy, sz, q in S: hit |= (X - sx) ** 2 + ((Y - sy) / .72) ** 2 + (Z - sz) ** 2 < q * q
    a[hit & (a <= 1)] = g.id(m)


def rise(g, x, z, y0, y1, w=1, m=RISE):
    """Water on its way up. Whoever steps in goes with it."""
    g.box(x - w, y0, z - w, x + w, y1, z + w, m)
def birds(g, x, y, z, n, seed, spread=6):
    """A flock that stopped."""
    rng = np.random.default_rng(seed); f = ('north', 'east', 'south', 'west')[seed % 4]
    for i in range(n): g.soft(x + rng.normal(0, spread), y + rng.normal(0, spread * .35), z + rng.normal(0, spread), f'{BIRD}[facing={f}]')


def ramp_up(g, x, z, r0, r1, y0, y1, turn, m, rail=None, a0=0., low=0):
    """A winding ramp of half steps that needs no jump. Clears its own headroom, turn: height gained per round."""
    sl = f'{m}_slab'; k = math_ceil(r1) + 1; X, Z = np.meshgrid(np.arange(x - k, x + k + 1), np.arange(z - k, z + k + 1), indexing='ij'); D = np.hypot(X - x, Z - z); A = (np.arctan2(Z - z, X - x) - a0) % (2 * pi) / (2 * pi); ok = (D >= r0) & (D <= r1 + .3); edge = (D > r1 + .3) & (D <= r1 + 1.3)
    for t in range(int((y1 - y0) / turn) + 2):
        H = y0 + (A + t) * turn; q = ok & (H <= y1); F = np.floor(H * 2) / 2; Y = np.floor(F).astype(int); half = F % 1 > .25
        for d in range(1, 5): g.put(X[q], Y[q] + d, Z[q], 'air')
        u = q & half; g.put(X[u], Y[u], Z[u], f'{sl}[type=double]'); u = q & ~half; g.put(X[u], Y[u], Z[u], f'{sl}[type=bottom]')
        if rail: u = edge & (H <= y1); g.put(X[u], Y[u] + 1, Z[u], rail)
        # the open middle: a rail with a lamp here and there, from a man's height above the foot (low) on
        u = (D < r0) & (D >= r0 - 1.05) & (H >= low + 1.5) & (H <= y1 - .5); g.put(X[u], Y[u] + 1, Z[u], f'{M}_wall'); u &= (X * 3 + Z) % 7 == 0; g.put(X[u], Y[u] + 2, Z[u], 'morning_lamp')


def spire(g):
    """The Everwell. A shaft on the roof of the hall, a bell as big as a house, a stair around it, and the highest garden."""
    lit = [i * pi / 4 for i in range(8)]; piers = [pi / 8 + i * pi / 4 for i in range(8)]; at = lambda a, r: (round(C + cos(a) * r), round(C + sin(a) * r)); g.box(C - 12, ROOF, C - 12, C + 12, G + 170, C + 12, 'air')
    D = lambda X, Z: np.hypot(X - C, Z - C); T = lambda X, Z: np.arctan2(Z - C, X - C)
    out = lambda Y: 10.4 + 8.4 * (((Y - (BF - 20)).clip(0) / 20.) ** 1.7) + 2.6 * (((ROOF + 7 - Y).clip(0)) / 7.)
    flute = lambda X, Z: .9 * (np.cos(T(X, Z) * 16) > 0) + .7 * (np.cos(T(X, Z) * 8 - pi) > .72)
    body = Shade([(ROOF, CB), (ROOF + 12, WALL), (ROOF + 36, M), (BF - 14, mix((M, 5), ('gold_seam', 1))), (BF - 4, mix((M, 2), ('gold_seam', 1)))])
    g.where(C - 20, ROOF, C - 20, C + 20, BF - 1, C + 20, lambda X, Y, Z: (D(X, Z) <= out(Y) + flute(X, Z)) & (D(X, Z) > 8.6), body)
    g.where(C - 20, ROOF, C - 20, C + 20, BF - 16, C + 20, lambda X, Y, Z: (D(X, Z) <= out(Y) - .2) & (D(X, Z) > out(Y) - 1.2) & (np.cos(T(X, Z) * 16) <= 0), AP)
    for i, y in enumerate(range(ROOF + 13, BF - 14, 13)):  # string courses with somebody on every one of them
        R = 12.6; g.cyl(C, y, C, R, 1, GB, t=3); g.cyl(C, y + 1, C, R + .9, 1, f'{GB}_slab[type=bottom]', t=4); g.cyl(C, y - 1, C, R - .8, 1, GB, t=1.4)
        for k, a in enumerate(lit): x, z = at(a, 12.4); (k + i) % 2 == 0 and g.set(x, y + 2, z, f'{SAINT}[facing={("east", "south", "west", "north")[round(a / (pi / 2)) % 4]}]')
    for y in range(ROOF + 3, BF - 18, 13):
        for a in piers:
            for w in (-1, 0, 1):
                x, z = C + cos(a) * 10.4 - sin(a) * w, C + sin(a) * 10.4 + cos(a) * w
                for h in range(8 if w == 0 else 7):
                    for r in (-2, -1.4, -.7, 0, .7, 1.4): X, Z = round(x + cos(a) * r), round(z + sin(a) * r); hypot(X - C, Z - C) > 8.6 and g.set(X, y + h, Z, 'chapel_glass' if r == -1.4 or r == -2 else 'air')
    for a in piers:  # ribs under the bell chamber, like a flower holding it
        for y in range(BF - 20, BF): r = float(out(np.array(float(y)))) + 1; g.line((C + cos(a) * (r - .5), y, C + sin(a) * (r - .5)), (C + cos(a) * r, y, C + sin(a) * r), GB, .7)
    g.cyl(C, BF - 1, C, 20.4, 1, GB, t=3); g.cyl(C, ROOF, C, 8.6, 1, M); g.ring(C, ROOF, C, 8, GB); g.ring(C, ROOF, C, 4, GB)
    # in through the roof, on two sides
    for z, f in ((C + 11, 'south'), (C - 11, 'north')): g.arch(C, ROOF + 1, z, 3, 5, GB, f, deep=5)
    ramp_up(g, C, C, 4.6, 8.4, ROOF, BF, 17, M, a0=.6, low=ROOF)
    g.tube(C, ROOF + 1, C, 2.2, BF - ROOF - 1, 'chapel_glass', t=.8, inside='air'); [g.box(C, y, C, C, y + 1, C, 'halo_gold') for y in range(ROOF + 4, BF - 3, 8)]  # a pillar of light up the middle
    # --- the bell chamber
    g.cyl(C, BF, C, 20, 1, M); g.where(C - 20, BF, C - 20, C + 20, BF, C + 20, lambda X, Y, Z: (D(X, Z) < 16) & ((X + Z) % 2 == 0), 'polished_diorite'); g.ring(C, BF, C, 19, GB); g.ring(C, BF, C, 11, GB); g.ring(C, BF, C, 10, GB); g.cyl(C, BF, C, 3, 1, GB)
    ramp_up(g, C, C, 4.6, 8.4, BF - 8, BF, 17, M, a0=.6 + 2 * pi * ((BF - 8 - ROOF) / 17 % 1), low=BF - 8)
    g.where(C - 21, BF + 1, C - 21, C + 21, BF + 31, C + 21, lambda X, Y, Z: (abs(D(X, Z) - 18.2) < 1.3) & (Y > BF + 20 + 8 * np.sqrt(np.maximum(0, 1 - (((T(X, Z) / (pi / 4) - .5) % 1 - .5) / .5) ** 2 * 1.35))), mix((M, 4), ('gold_seam', 1)))
    for a in piers: x, z = C + cos(a) * 18, C + sin(a) * 18; g.cyl(x, BF + 1, z, 1.7, 30, M); g.cyl(x, BF + 1, z, 2.5, 2, GB); [g.cyl(x, y, z, 2.3, 1, GB) for y in (BF + 11, BF + 21)]
    for i in range(240): a = i * pi / 120; x, z = at(a, 19); g.free(x, BF + 1, z) and (g.set(x, BF + 1, z, f'{M}_wall'), i % 15 == 0 and g.set(x, BF + 2, z, CANDLE))
    g.box(C - 17, BF + 29, C - 1, C + 17, BF + 31, C + 1, 'stripped_birch_log[axis=x]'); g.box(C - 1, BF + 29, C - 17, C + 1, BF + 31, C + 17, 'stripped_birch_log[axis=z]')
    bell = (10.2, 9.6, 9, 8.5, 8.1, 7.8, 7.6, 7.4, 7.3, 7.2, 7.1, 7, 6.9, 6.7, 6.5, 6.2, 5.8, 5.2, 4.3, 3, 1.6)
    for k, r in enumerate(bell): g.cyl(C, BF + 6 + k, C, r, 1, 'great_bell' if k == 0 else 'halo_gold' if k == 3 else GB if k in (2, 4, 12, 13) else BR, t=0 if k > 16 else 1.5)
    g.cyl(C, BF + 27, C, 1.4, 3, BR); g.box(C, BF + 8, C, C, BF + 22, C, 'chain[axis=y]'); g.box(C - 1, BF + 5, C - 1, C + 1, BF + 5, C + 1, 'great_bell'); g.box(C, BF + 6, C, C, BF + 7, C, 'chain[axis=y]')
    ramp_up(g, C, C, 12.4, 15.4, BF, CT, 27, M, f'{M}_wall', a0=pi / 8, low=BF)
    g.mark('point:great_bell', C, BF + 1, C + 3); g.mark('point:crane_roof', C - 4, BF + 1, C + 5); g.mark('point:bell_chamber', C, BF + 1, C + 8)
    # --- the crown
    keep = g.a.copy(); g.cyl(C, BF + 32, C, 20, 1, GB); g.cyl(C, BF + 33, C, 21, 1, M); g.cyl(C, CT, C, 21.4, 1, LAWN); g.ring(C, CT, C, 21.4, GB); g.cyl(C, CT, C, 16.4, 1, PAVE, t=5); g.cyl(C, CT, C, 10, 1, M); ramp_up(g, C, C, 12.4, 15.4, BF + 27, CT, 27, M, f'{M}_wall', a0=pi / 8, low=BF + 27)
    for i in range(56): a = i * pi / 28; x, z = at(a, 21.3); g.set(x, CT + 1, z, f'{M}_wall'); i % 7 == 0 and g.set(x, CT + 2, z, 'morning_lamp')
    for i, a in enumerate(lit): x, z = at(a + .2, 18.6); g.bush(x, CT + 1, z, HEDGE, 1.5) if i % 2 else beds(g, [(x + p, z + q) for p in (-1, 0, 1) for q in (-1, 0, 1)], CT)
    for a in piers: x, z = at(a, 8); g.column(x, CT + 1, z, 9, M, cap=GB)
    g.cyl(C, CT + 10, C, 9.4, 2, GB); g.cyl(C, CT + 10, C, 7.4, 2, 'air'); g.dome(C, CT + 12, C, 9, GB, h=9); g.dome(C, CT + 12, C, 8, AP, h=8, inside='air')
    g.cyl(C, CT + 21, C, 3, 6, 'chapel_glass', t=1); g.cyl(C, CT + 21, C, 1, 6, 'halo_gold'); g.cyl(C, CT + 27, C, 4, 1, GB); g.cone(C, CT + 28, C, 3.4, 15, GB); g.set(C, CT + 43, C, 'lightning_rod')
    # a table for two, laid four hundred years ago
    g.table(C - 1, CT + 1, C, 2, 1, 'birch'); g.set(C - 1, CT + 2, C, CANDLE); g.set(C, CT + 2, C, 'cake'); g.hanging_lamp(C, CT + 19, C, 5, 'morning_lamp'); g.mark('chest:crown_chest', C, CT + 1, C - 6); g.set(C, CT + 1, C - 6, 'chest[facing=south]'); g.mark('point:everwell_top', C, CT + 1, C + 6)
    g.mark('sign:Step 412. Somebody told you that there are ninety-one. He owes you a drink.', C + 5, CT + 1, C + 9); g.mark('sign:Laid for two. They said they would be up in a minute.', C + 3, CT + 1, C + 3)
    # the halo, with a piece missing
    for i in range(320):
        a = i * pi / 160
        if 3.9 < a < 4.6: continue
        g.sphere(C + cos(a) * 28, CT + 24 + sin(a - .9) * 5, C + sin(a) * 28, 1.2, 'halo_gold')
    for i, a in enumerate((4.0, 4.14, 4.3, 4.45)): g.sphere(C + cos(a) * (28 + i % 2 * 2), CT + 24 + sin(a - .9) * 5 - 3 - i * 3 % 7, C + sin(a) * 28, 1, 'cracked_gilt')
    for sx in (-16, 16):  # two falls that go up: the quick way, outside the walls
        g.mark(f'point:rising_{1 if sx < 0 else 2}', C + sx, G + 6, C + 4); g.cyl(C + sx, G + 4, C + 4, 3, 1, GB); g.box(C + sx - 1, G + 5, C + 3, C + sx + 1, BF + 1, C + 5, 'air'); rise(g, C + sx, C + 4, G + 5, BF)
        for y in range(G + 30, BF - 16, 13): g.box(C + sx - 2, y, C + 2, C + sx + 2, y, C + 2, GB); g.box(C + sx - 2, y, C + 6, C + sx + 2, y, C + 6, GB)
    for a in (pi / 4, 3 * pi / 4, 5 * pi / 4, 7 * pi / 4): x, z = at(a, 18); rise(g, x, z, CT + 1, g.size[1] - 1, 0); g.cyl(x, CT, z, 1.6, 1, GB)  # and four that never found out where the sky ends
    for a, r in ((.9, 17), (2.2, 18), (3.7, 17), (5.2, 18)): x, z = at(a, r); cloud(g, x, ROOF + 34, z, 5, int(a * 10), 4)
    birds(g, C, BF + 40, C, 14, 3, 14); birds(g, C + 14, BF - 20, C + 18, 9, 1, 5)


class Shade:
    """Materials that change with the height: [(from y, material), ...]."""
    def __new__(cls, steps):
        from grid import Mat, choose
        def pick(g, x, y, z, r):
            which = np.zeros(np.shape(y), int)
            for i, (y0, _) in enumerate(steps): which = np.where(y + (r - .5) * 5 >= y0, i, which)
            return choose([m for _, m in steps], which, g, x, y, z, r)
        return Mat(pick, steps[0][1] if isinstance(steps[0][1], str) else M)


def turrets(g):
    """Slim towers between the houses, all of them a little too clean, and arches from the great one to some of them."""
    for i, (a, r, h, R_, gilt, door) in enumerate(((40, 50.5, 34, 4, GR, 'north'), (68, 40, 26, 3.4, GS, 'west'), (172, 50.5, 30, 3.4, GS, 'east'), (139, 50.5, 42, 4.2, GR, 'north'), (160, 38, 24, 3.4, GS, 'east'), (-12, 50, 38, 4, GR, 'west'), (-46, 50.5, 48, 4.2, GR, 'south'), (-60, 38, 28, 3.4, GT, 'south'), (22, 33, 30, 3.2, GT, 'west'))):
        b = radians(a); x, z = round(C + cos(b) * r), round(C + sin(b) * r); y = G + (0 if r > 45.4 else 2); g.box(x - 7, y + 1, z - 7, x + 7, y + 3, z + 7, 'air') if False else None
        g.tower(x, y, z, R_, h, WALL, roof=gilt, floors=7, trim=gilt, floor='birch_planks', door=door); [g.window(x + o[0] * round(R_), y + k, z + o[1] * round(R_), 1, 3, f, 'chapel_glass', None) for k in range(9, h - 6, 14) for f, o in (('south', (0, 1)), ('north', (0, -1)), ('east', (1, 0)), ('west', (-1, 0)))]
        g.set(x, y + h + round(R_ * 2.3) + 5, z, 'halo_gold')
        if i == 4: g.box(x - 1, y + 1, z - 4, x - 1, y + 2, z - 3, 'air')  # the door of the house in front leads into the tower
        if i in (0, 3, 6): g.rail(x - 3, y + h, z - 3, x + 3, y + h, z + 3, f'{M}_wall'); g.mark('chest:town_cupboard', x + 2, y + h + 1, z); g.set(x + 2, y + h + 1, z, 'chest[facing=west]')
        if i in (0, 3, 5, 6):  # a flying arch
            n = 60; top = (C + cos(b) * 11.5, ROOF + 42, C + sin(b) * 11.5); end = (x - cos(b) * 5, y + h - 1, z - sin(b) * 5)
            for k in range(n + 1):
                t = k / n
                if i == 6 and .42 < t < .6: k % 3 == 0 and g.soft(*(p + (q - p) * t for p, q in zip(top, end)), 'hanging_stone'); continue
                X, Y, Z = (p + (q - p) * t for p, q in zip(top, end)); Y += 9 * 4 * t * (1 - t) * .55; g.sphere(X, Y, Z, 1.1, M); g.soft(X, Y + 2, Z, f'{gilt}_slab[type=bottom]')
                if k % 10 == 5: g.box(X, Y - 5, Z, X, Y - 2, Z, 'chain[axis=y]'); g.soft(X, Y - 6, Z, 'morning_lamp')


def pavilions(g):
    """Three round gardens on clouds of their own, each at the upper end of a fall."""
    for i, (a, y) in enumerate(((45, G + 30), (135, G + 44), (-45, G + 60))):
        b = radians(a); x, z = round(C + cos(b) * 64), round(C + sin(b) * 64); fx, fz = round(C + cos(b) * 57.5), round(C + sin(b) * 57.5)
        g.box(fx - 1, G + 1, fz - 1, fx + 1, y + 3, fz + 1, 'air'); cloud(g, x, y - 5, z, 8.5, i, 8); g.cyl(x, y - 1, z, 7.4, 1, M); g.cyl(x, y, z, 7.4, 1, LAWN); g.cyl(x, y, z, 5, 1, PAVE); g.ring(x, y, z, 7.4, GT)
        for k in range(10): q = k * pi / 5; X, Z = round(x + cos(q) * 5), round(z + sin(q) * 5); hypot(X - fx, Z - fz) > 3.4 and g.column(X, y + 1, Z, 7, M, cap=GT)
        g.cyl(x, y + 8, z, 6.4, 1, GT); g.dome(x, y + 9, z, 6, GT, h=6); g.spire(x, y + 15, z, 1, 5, GT); g.hanging_lamp(x, y + 13, z, 4, 'morning_lamp')
        for k in range(18): q = k * pi / 9; X, Z = round(x + cos(q) * 7.4), round(z + sin(q) * 7.4); hypot(X - fx, Z - fz) > 3 and g.set(X, y + 1, Z, f'{M}_wall')
        if i == 0: g.where(fx - 6, G, fz - 6, fx + 6, G, fz + 6, lambda X, Y, Z: (np.hypot(X - fx, Z - fz) < 5.4) & (np.hypot(X - C, Z - C) > 50), GT)
        g.box(fx - 1, G - 14, fz - 1, fx + 1, y + 8, fz + 1, 'air'); rise(g, fx, fz, G - 14, y); g.box(fx - 1, y + 1, fz - 1, fx + 1, y + 7, fz + 1, 'air')
        rise(g, round(x + cos(b) * 9), round(z + sin(b) * 9), y - 2, y + 40 + i * 20, 0); birds(g, x, y + 19, z, 5, i + 5, 4)
        if i == 0: g.set(x + 2, y + 1, z + 2, 'bell_stand'); bench(g, x + 3, y + 1, z - 1, 'west'); g.mark('point:loft_bell', x, y + 1, z); g.mark('chest:town_cupboard', x - 1, y + 1, z + 3); g.set(x - 1, y + 1, z + 3, 'chest[facing=north]')
        if i == 1: g.set(x, y + 1, z, 'old_dog'); g.set(x + 1, y + 1, z + 2, 'flower_pot'); g.set(x - 2, y + 1, z + 1, 'water_cauldron[level=2]'); bench(g, x - 3, y + 1, z + 2, 'east'); g.mark('point:old_dog', x, y + 1, z + 2); g.mark('sign:This is where the last evening of every old dog used to be. He is the last one who came.', x + 2, y + 1, z + 3)
        if i == 2: g.mark('mob:chorister:5', x, y + 1, z); g.mark('point:choir', x + 2, y + 1, z + 2); g.mark('sign:CHOIR. Rehearsal. Please wait for the end of the note.', x + 3, y + 1, z + 2)


def fallen_gold(g):
    """Over the Fall: a dome that came off, half an arch, and flakes of gold that stopped on the way down."""
    g.sphere(44, G + 34, 40, 7, GR, t=1.2); g.where(36, G + 26, 32, 52, G + 42, 48, lambda X, Y, Z: ((X - 44) * .5 + (Y - (G + 34)) * .8 + (Z - 40) * .2 > 1.5) & ((X - 44) ** 2 + (Y - G - 34) ** 2 + (Z - 40) ** 2 < 70), 'air')
    rng = np.random.default_rng(12)
    for _ in range(150): x, y, z = rng.normal(44, 13), rng.normal(G + 26, 13), rng.normal(42, 13); g.soft(x, y, z, ('cracked_gilt', 'cracked_grey', f'{GR}_slab[type=bottom]', f'{GR}_stairs[facing=east]')[rng.integers(4)])


def avenue(g):
    """The first ten seconds: a white road over a cloud, between statues that have had their arms up for a long time."""
    z0, z1 = 148, 200; g.box(C - 6, G, z0, C + 6, G, z1, PAVE); [g.box(C + s, G, z0, C + s, G, z1, GR) for s in (-7, 7)]; g.box(C, G, z0, C, G, z1, 'gold_seam')
    for i, z in enumerate(range(z0 + 4, z1 - 6, 11)):
        for s in (-1, 1):
            x = C + s * 9; g.box(x - 1, G, z - 1, x + 1, G + 1, z + 1, CB); g.set(x, G + 2, z, GR); g.set(x, G + 3, z, f'{SAINT}[facing={"east" if s < 0 else "west"}]'); lamp(g, C + s * 8, G + 1, z + 5, 3)
            g.box(C + s * 13 - 2, G, z + 2, C + s * 13 + 2, G, z + 8, LAWN); g.box(C + s * 13 - 2, G + 1, z + 2, C + s * 13 + 2, G + 1, z + 8, HEDGE); g.box(C + s * 13 - 1, G + 1, z + 3, C + s * 13 + 1, G + 1, z + 7, 'air'); beds(g, [(C + s * 13 + a, z + b) for a in (-1, 0, 1) for b in range(3, 8)], G)
    for x, z, r in ((C - 27, 172, 8), (C + 28, 188, 7)): stopped_fountain(g, x, z, r)
    # the same lunch, since the founding
    X, Z = C + 25, 162; g.cyl(X, G, Z, 10, 1, PAVE); g.box(X - 6, G + 1, Z, X + 6, G + 1, Z, 'birch_slab[type=top]'); [g.set(X + k, G + 2, Z, ('cake', CANDLE, 'flower_pot')[k % 3]) for k in range(-6, 7, 2)]
    for k in range(-5, 6, 2): g.chair(X + k, G + 1, Z + 1, 'north', 'birch'); g.chair(X + k, G + 1, Z - 1, 'south', 'birch')
    [g.mark('mob:luncher', X + k, G + 2, Z + s) for k, s in ((-5, -1), (-1, 1), (1, -1), (3, 1), (5, -1))]; g.mark('point:lunch', X, G + 1, Z + 4); g.mark('sign:Lunch. Please be seated. We shall begin when everybody is finished.', X - 8, G + 1, Z + 3)
    for s, z in ((-1, 154), (1, 202), (-1, 194)): g.tree(C + s * 22, G + 1, z, 'cherry', 9)
    # a goodbye, a leaf and a photograph, none of them quite finished
    for x, z, w, d in ((C - 23, 156, 5, 4), (C + 24, 146, 4, 4), (C - 24, 186, 5, 5)): g.box(x - w, G, z - d, x + w, G, z + d, PAVE); g.box(x - w, G + 1, z - d, x + w, G + 5, z + d, 'air')
    g.mark('mob:waver', C - 26, G + 1, 156); g.mark('mob:waver', C - 20, G + 1, 156); g.set(C - 23, G + 1, 153, 'bell_stand'); g.mark('point:goodbye', C - 23, G + 1, 158); bench(g, C - 25, G + 1, 153)
    g.mark('mob:sweeper', C + 24, G + 1, 147); g.set(C + 24, G + 4, 145, 'cherry_leaves[persistent=true]'); g.mark('point:one_leaf', C + 24, G + 1, 149); [g.set(C + 21 + a, G + 1, 143 + b, 'pink_petals[flower_amount=4]') for a in (0, 1) for b in (0, 1)]
    [g.mark('mob:sitter', C - 26 + k, G + 1, 183) for k in (0, 2, 4)]; g.box(C - 27, G + 1, 182, C - 21, G + 1, 182, HEDGE); g.mark('mob:photographer', C - 24, G + 1, 188); g.mark('point:photograph', C - 22, G + 1, 189)
    rng = np.random.default_rng(7)
    for i in range(46):  # a bank of cloud on both sides, higher towards the edge, so that nothing ends in a line
        s = -1 if i % 2 else 1; z = rng.integers(140, 242); e = rng.random(); x = C + s * (38 + e * 27); cloud(g, x, G + 1, z, 4 + e * 5, i, 5)
    for i in range(9): a = pi * (i + .5) / 9; cloud(g, C + cos(a) * 34, G + 1, STAIR + sin(a) * 22 + 2, 5, 70 + i, 4)
    for x, y, z, n, k in ((C - 9, G + 12, 180, 9, 1), (C + 12, G + 17, 164, 11, 2), (C - 16, G + 22, 150, 9, 3), (C + 5, G + 8, 196, 6, 4)): birds(g, x, y, z, n, k)


def crack(g, share=.035):
    """One gold stone in thirty has something grey in it. More where one looks twice, near the ground."""
    ids = [g.index[m] for m in (GS, GQ, GR, GT, GB) if m in g.index]; X, Y, Z = np.nonzero(np.isin(g.a, ids)); k = g.noise(X + Y * 2, Z - Y, 3, 77) > 1 - share * 14; g.put(X[k], Y[k], Z[k], 'cracked_gilt')


def stopped_fountain(g, x, z, r):
    """Eight jets, between one moment and the next. They hold a person, and there is something at the top."""
    g.cyl(x, G, z, r, 1, M); g.cyl(x, G + 1, z, r, 1, M, t=1.4); g.cyl(x, G + 1, z, r - 1.4, 1, 'stopped_water'); g.ring(x, G + 1, z, r, GR)
    for k in range(4):
        a = k * pi / 2 + .5
        for i in range(60): t = i / 59; R = r * .8 * (1 - t); g.sphere(x + cos(a + t * 2.6) * (R + 1.5), G + 2 + 13 * sin(t * pi / 2), z + sin(a + t * 2.6) * (R + 1.5), .9 - t * .3, 'stopped_water')
    g.cyl(x, G + 15, z, 3, 1, 'stopped_water'); g.ring(x, G + 16, z, 3, 'light_blue_stained_glass_pane'); rng = np.random.default_rng(int(x)); [g.soft(x + rng.normal(0, r * .7), G + 6 + rng.random() * 13, z + rng.normal(0, r * .7), 'light_blue_stained_glass_pane') for _ in range(26)]
    g.mark('chest:picnic_basket', x, G + 16, z); g.set(x, G + 16, z, 'chest[facing=south]')


def lights(g):
    """Glowing stones in the wide floors that lie in the dark. No posts, people fight here."""
    for x, y, z in ((-2, -26, 3), (6, -26, -6), (-8, -26, -5), (0, -26, 12), (-12, -26, 8), (-3, -26, -15), (12, -26, -2), (2, 5, 6), (-10, 5, 3), (4, 19, 4), (3, 19, -6), (-9, 18, 11), (4, 87, -3), (-4, 87, 4), (-10, 87, -7), (8, 87, 9), (-1, -110, 24), (-23, -110, 16), (27, -110, 5)):
        if g.free(C + x, G + y, C + z) and not g.free(C + x, G + y - 1, C + z): g.set(C + x, G + y - 1, C + z, 'morning_lamp')
    for x, y, z in ((-2, 7, -7), (12, 7, -6), (-8, 28, -3), (-3, 41, 8)): g.soft(C + x, G + y, C + z, 'morning_lamp')
@build('everwell', size=(151, 292, 250), base=(75, G, 75), front='north')
def everwell(g):
    for i, d in enumerate(ARMS): hand(g, C, C, d, G, R, flip=1 if i % 2 else -1)
    keep = g.a.copy(); ground(g); fl = keep > 0; g.a[fl] = keep[fl]  # the hands stay in front of the rock
    town(g); gallery(g); under(g); quorum(g); spire(g); turrets(g); the_fall(g); fallen_gold(g); pavilions(g); avenue(g)
    h = Grid((49, 34, 49), base=(24, 14, 24)); white_stair(h); g.paste(h, C, G, STAIR, 2)
    g.parapet(C + 9, G - 27, C + 7, 3, 31, (G - 27, G + 4), CB); g.box(C + 15, G + 5, C - 33, C + 15, G + 6, C - 33, AP)
    g.rail(C + 2, BF, C - 7, C + 5, BF, C - 2, f'{M}_wall'); g.rail(C - 12, CT, C + 9, C + 10, CT, C + 17, f'{M}_wall')
    crack(g); rope(g); lights(g); [g.set(x, G + 1, z, f'{M}_wall') for x, z in [(x, 148) for x in (68, 69, 70, 71, 79, 80, 81, 82)] + [(x, 142) for x in range(95, 104)]]
    for i in range(15):  # the city lies in cloud up to its knees
        a = radians(i * 24 + 7); r = 63 + (i % 3) * 3
        if min(abs(((i * 24 + 7) - q + 180) % 360 - 180) for q in (45, 90, 135, 315)) > 9: cloud(g, C + cos(a) * r, G - 17 - (i % 4) * 3, C + sin(a) * r, 7 + i % 3, i, 6)
    cards(g, (C + 26, G + 3, C + 29), (C - 12, G + 3, C + 37), (C + 36, G + 3, C - 12), (C + 9, CT + 1, C + 1), (C - 8, G + 5, C + 8), (C - 10, G - 26, C - 8), (C + 20, 8, C), (49, G + 6, 50), (36, G + 8, 54), (54, G + 9, 32), (20, G + 3, 60), (33, G - 13, 27), (63, G + 6, 18), (C - 8, G + 1, C + 52))


# What the choice does to the Fall, laid over the city.
def scaffold(g, x, y0, y1, z, w=3):
    for sx in (-w, w):
        for sz in (-w, w): g.where(x + sx, y0, z + sz, x + sx, y1, z + sz, lambda X, Y, Z: True, 'stripped_oak_log[axis=y]')
    for y in range(y0 + 4, y1, 5): g.walls(x - w, y, z - w, x + w, y, z + w, 'oak_fence')
@build('clapper_hung', size=(5, 7, 5), base=(2, G - BF - 1, 2))
def clapper_hung(g): g.sphere(2, 2, 2, 1.6, BR); g.box(2, 4, 2, 2, 6, 2, 'chain[axis=y]'); g.cyl(2, 0, 2, 1, 1, 'halo_gold')
@build('fall_kept', size=(151, 208, 151), base=(75, G, 75))
def fall_kept(g):
    for x, y, z in ((50, G - 8, 49), (36, G - 4, 53), (52, G - 6, 31), (65, G - 6, 19), (41, G + 2, 38)): scaffold(g, x, 9, y, z); g.box(x - 4, y + 1, z - 4, x + 4, y + 1, z + 4, 'oak_planks')
    for a in ARMS: b = radians(a); x, z = round(C + cos(b) * 40.4), round(C + sin(b) * 40.4); g.cyl(x, 26, z, 9.4, 3, BR, t=2.4); g.cyl(x, 32, z, 9.4, 3, BR, t=2.4)
    for i, (dx, dz) in enumerate(((-20, 30), (22, 30), (34, -5))): g.box(C + dx, G + 14, C + dz, C + dx, G + 14, C + dz, 'oak_fence')
    r = G + 18; g.box(C - 2, r + 4, C - 3, C + 2, r + 4, C + 1, 'oak_planks'); [g.box(C + s, r, C - 1, C + s, r + 3, C - 1, 'oak_log[axis=y]') for s in (-2, 2)]
# what would still hang in the air once the quarter has come down: x,y,z(,how many along x), relative to the base
SHARDS = '-62,9,-39 -57,8,-26 -57,9,-26 -58,10,-27,2 -57,10,-26 -59,11,-28,3 -59,11,-27,3 -59,11,-26,3 -59,12,-28,3 -60,12,-27,4 -60,12,-26,4 -59,12,-25,2 -59,13,-28,3 -59,13,-27,3 -60,13,-26,4 -59,13,-25 -58,14,-29 -60,14,-28,4 -60,14,-27,4 -60,14,-26,4 -58,14,-25 -59,15,-29,3 -60,15,-28,5 -60,15,-27,5 -60,15,-26,4 -59,15,-25,2 -59,22,-47 -57,9,-11,2 -53,21,-21,2 -55,21,-20,3 -55,22,-20,3 -55,23,-20,3 -55,24,-20,3 -55,25,-20,3 -55,26,-20 -53,26,-20 -52,-35,-41,2 -52,-34,-41,2 -52,-33,-41,2 -52,-32,-41 -52,-31,-41 -52,-30,-41 -52,-28,-49 -54,11,-2 -52,11,-2 -53,12,-2 -50,6,-55,2 -47,-35,-53 -47,-34,-53 -47,-33,-53 -46,-16,-9 -45,-34,-37 -44,-34,-46 -44,6,-46 -44,10,-28 -40,-32,-45 -40,-32,-44 -40,-31,-45 -40,-31,-44 -40,13,-44 -40,6,-49,2 -38,-7,-24 -38,-7,-23 -39,-7,-22 -35,2,-35 -29,-16,-26 -24,-14,-30 -24,-13,-30 -22,-7,-47 -22,-7,-46 -16,-16,-37 -17,-16,-35,2 -18,-15,-36,3 -18,-15,-35,3 -18,-15,-34,3 -14,9,-26,2 -10,-7,-54 -10,-7,-53 -10,-6,-54 -64,9,-40 -59,12,-31,2 -57,13,-31,2 -56,26,-22 -55,19,-17,2 -55,19,-16,2 -55,19,-15,2 -55,19,-14 -55,19,-13 -55,19,-12 -55,19,-11 -54,20,-16 -54,21,-16 -52,-34,-47 -47,-28,-37 -46,-35,-40 -46,-34,-40 -40,-7,-20 -39,-35,-45 -39,-35,-44 -39,-34,-45 -39,-34,-44 -38,-28,-47 -24,-8,-46 -24,-7,-47 -24,-7,-46 -23,-4,-40 -63,9,-34,2 -61,10,-34,2 -59,14,-33,2 -58,8,-28 -51,-31,-49 -46,-31,-37 -41,-7,-23 -37,-31,-47 -22,-7,-40 -61,15,-34 -60,9,-30 -56,8,-28 -53,-31,-47 -50,-34,-49 -21,-4,-40 -22,-7,-42'
@build('fall_freed', size=(151, 208, 151), base=(75, G, 75))
def fall_freed(g):
    """It lies on the cloud like snow. What people still climb to they have propped up: the tower, and the stones on the way."""
    g.where(8, 20, 8, 72, G + 45, 72, lambda X, Y, Z: (np.hypot(X - C, Z - C) > 30) & (np.hypot(X - C, Z - C) < 56 - (Y < G - 14) * 34) | (np.hypot(X - 28, Z - 28) < 17), 'air'); rng = np.random.default_rng(4)
    for _ in range(46):
        x, z = rng.integers(14, 66, 2)
        if 32 < hypot(x - C, z - C) < 66: r = int(rng.integers(2, 5)); g.where(x - r, 6, z - r, x + r, 6 + r, z + r, lambda X, Y, Z: np.hypot(X - x, Z - z) + (Y - 6) * 1.2 + g.noise(X * 3, Z * 3, 3, x) < r, mix((M, 4), (SL, 2), (AP, 2), (CB, 2), ('snow_block', 3)))
    rockball(g, 50, G - 1, 49, 7, 13); beds(g, [(x, z) for x in range(46, 55) for z in range(45, 54) if (x * 3 + z * 5) % 4 == 0], G - 1); bench(g, 50, G, 49)
    y = G + 5; B = lambda p, q: g.bridge(p, q, 'birch_planks', 2, 'birch_fence')
    for x, yy, z in ((36, G - 4, 53), (41, G + 2, 38), (24, G - 14, 62), (52, G - 6, 31), (65, G - 6, 19), (30, G - 32, 30)): scaffold(g, x, 9, yy, z)
    for i, p in ((1, (36, y + 2, 53, 6, 11)), (2, (24, y - 3, 62, 11, 16)), (3, (52, y + 3, 31, 8, 14)), (4, (65, y, 19, 6, 11)), (5, (41, y + 6, 38, 5, 9))): rockball(g, *p, seed=i)
    tower(g); g.path([(41, G - 14, 38), (49, G - 9, 46), (50, G - 9, 51), (53, G - 9, 52)], M, 3, clear=3); B((41, G - 14, 38), (49, G - 9, 46))
    g.box(54, G, 52, 54, G + 1, 53, 'air')  # the ladder of the tower passes the café: a door on its floor
    for p in ((50, G + 5, 57, 52, G + 8, 60), (40, y + 3, 52, 42, y + 6, 56)): g.box(*p, 'air')
    B((52, G + 4, 59), (41, y + 2, 54)); B((32, y + 2, 57), (28, y - 3, 60)); B((38, y + 2, 48), (41, y + 5, 42)); B((45, y + 6, 39), (52, y + 3, 36)); B((56, y + 3, 27), (61, y, 22))
    for i in range(7): g.box(41, y + 7 + i, 34 - i, 42, y + 7 + i, 34 - i, 'loose_stone'); g.box(41, y + 8 + i, 34 - i, 42, y + 11 + i, 34 - i, 'air'); [(g.set(x, y + 7 + i, 34 - i, 'hanging_stone'), g.set(x, y + 8 + i, 34 - i, 'birch_fence')) for x in (40, 43)]
    g.box(39, y + 13, 26, 42, y + 13, 27, M); g.box(39, y + 14, 26, 42, y + 17, 28, 'air')
    for x, z in ((18, 18), (18, 38), (38, 18), (38, 38)): [g.soft(x, h, z, 'stripped_oak_log[axis=y]') for h in range(G - 14, G + 18)]
    for x, yy, z in ((42, y + 6, 40), (39, y + 6, 36), (34, y + 2, 55), (38, y + 2, 51), (20, y - 3, 58), (28, y - 3, 66), (30, y - 3, 60), (20, y - 3, 66), (52, y + 3, 31), (65, y, 21)): g.set(x, yy, z, 'morning_lamp')
    rope(g, 31)
    g.mark('point:rudd_free', 48, G, 47); g.mark('point:temperance_free', 52, G, 51)
    for q in SHARDS.split(): x, y, z, n = (*map(int, q.split(',')), 1)[:4]; g.box(C + x, G + y, C + z, C + x + n - 1, G + y, C + z, 'air')

@build('fall_shared', size=(151, 208, 151), base=(75, G, 75))
def fall_shared(g):
    """One street of it is back in its place, with the mortar still wet."""
    g.cyl(49, G + 3, 49, 7.6, 14, 'air')  # the stone of the café makes room for the street
    for (x, z), w in (((49, 49), AP), ((38, 59), WALL), ((59, 38), AP)):
        rockball(g, x, G + 2, z, 9, 20, seed=x); g.box(x - 4, G + 3, z - 4, x + 4, G + 16, z + 4, 'air'); cottage(g, x - 3, G + 2, z - 3, x + 3, z + 3, 4, 'south', w); g.box(x - 5, G + 3, z + 5, x - 5, G + 6, z + 5, 'oak_fence'); g.crates(x + 5, G + 3, z + 5, 3, mix((M, 1), (CB, 1)))
    g.bridge((57, G + 4, 57), (52, G + 2, 54), M, 3, f'{M}_wall'); g.bridge((46, G + 2, 54), (42, G + 2, 57), M, 3, f'{M}_wall'); g.bridge((53, G + 2, 46), (56, G + 2, 42), M, 3, f'{M}_wall')
    g.mark('point:temperance_shared', 55, G + 3, 49)
    x, z = 53, 58; g.box(x, G + 2, z, x + 1, G + 4, z, PAVE); g.set(x, G + 5, z, 'bell_stand')


# --- arrival ----------------------------------------------------------------------------------------------------------
def white_stair(g):
    """Up out of cloud, onto a lawn, beside a picnic."""
    y = 14; g.cyl(24, y - 3, 24, 23, 3, 'dirt'); g.cyl(24, y, 24, 23, 1, LAWN); g.box(20, 2, 8, 28, y + 4, 26, 'air'); g.box(19, 1, 7, 29, y, 27, ROCK); g.box(20, 3, 8, 28, y + 3, 26, 'air'); g.box(20, 2, 8, 28, 2, 26, 'cloud'); g.cyl(24, 2, 15, 6, 1, PAVE)
    g.stairs(24, 3, 14, y - 2, M, 'south', w=5); g.floor(21, y, 25, 27, 28, PAVE); g.box(22, y + 1, 25, 26, y + 4, 27, 'air')
    for s in (-3, 3): g.box(24 + s, 3, 9, 24 + s, 9, 9, M); g.set(24 + s, 5, 10, 'morning_lamp')
    g.box(21, 9, 9, 27, 10, 9, M); g.mark('gate:workshop', 24, 3, 9); g.mark('spawn', 24, y + 1, 28); g.mark('point:first_sight', 24, y + 1, 29)
    g.walls(19, y + 1, 7, 29, y + 1, 27, f'{M}_wall'); g.box(22, y + 1, 26, 26, y + 1, 28, 'air')
    g.path([(24, y, 28), (24, y, 47)], PAVE, 5); g.rocks(14, y + 1, 30, 1); g.box(14, y + 1, 30, 14, y + 4, 30, CB); g.set(14, y + 3, 31, 'smooth_quartz'); g.mark('sign:A stone for travellers. Everything worth seeing is within a thousand steps.', 15, y + 1, 32)
    # Patience and her roses, and the wheelbarrow
    beds(g, [(x, z) for x in range(30, 38) for z in range(32, 37) if z % 2 == 0], y, ('everwell_rose',)); g.set(32, y + 1, 38, 'barrow'); g.mark('point:barrow', 32, y + 1, 39); g.mark('npc:patience', 30, y + 1, 38); g.set(36, y + 1, 38, 'water_cauldron[level=3]')
    # the picnic
    g.rug(9, y + 1, 36, 14, 41, 'white', 'red'); g.set(11, y + 1, 38, 'stopped_kettle'); g.set(13, y + 1, 40, 'cake'); g.set(10, y + 1, 40, 'chest[facing=east]'); g.mark('chest:picnic_basket', 10, y + 1, 40); g.set(12, y + 1, 37, 'flower_pot'); g.tree(6, y + 1, 34, 'cherry', 7)
    g.mark('npc:crane', 26, y + 1, 41); g.mark('point:crane_gate', 26, y + 1, 41); g.tree(41, y + 1, 26, 'cherry', 8); g.tree(38, y + 1, 14, 'cherry', 7); g.tree(9, y + 1, 18, 'cherry', 8); bench(g, 28, y + 1, 44, 'west'); bench(g, 20, y + 1, 44, 'east'); lamp(g, 21, y + 1, 30); lamp(g, 27, y + 1, 30); lamp(g, 21, y + 1, 46); lamp(g, 27, y + 1, 46)
    debris(g, 24, 9, 17, 3, 9, 3, ('cloud',))
def overlay(id):
    """Drawn like the stair, which looks south, and laid over it where it stands in the city, looking north."""
    def deco(f):
        def turned(g): h = Grid((49, 34, 49), base=(24, 14, 24)); f(h); g.paste(h, 24, 14, 24, 2)
        return build(id, size=(49, 34, 49), base=(24, 14, 24 - STAIR + C))(turned)
    return deco
@overlay('stair_kept')
def stair_kept(g):
    y = 15
    for x, z in ((19, 24), (29, 24), (19, 8), (29, 8)): g.box(x, y + 1, z, x, y + 9, z, 'stripped_oak_log[axis=y]')
    for k in (4, 8): g.walls(19, y + k, 8, 29, y + k, 24, 'oak_fence'); g.box(20, y + k + 1, 24, 28, y + k + 1, 24, 'oak_slab[type=bottom]')
    g.box(33, y, 42, 38, y, 42, BR); g.set(34, y + 1, 42, 'great_lock'); g.set(37, y + 1, 42, 'great_lock'); g.mark('sign:Maintenance. Thank you for your patience. We have a great deal of it.', 23, y, 45)
@overlay('stair_freed')
def stair_freed(g):
    y = 15; rng = np.random.default_rng(2)
    for _ in range(170): x, z = rng.integers(3, 46, 2); hypot(x - 24, z - 24) < 21 and not (19 <= x <= 29 and 7 <= z <= 27) and g.set(x, y, z, 'pink_petals[flower_amount=%d,facing=north]' % rng.integers(1, 5))
    for x, z in ((21, 30), (27, 30), (21, 46), (27, 46)): g.set(x, y, z, 'lantern')
    g.set(34, y, 42, 'waitfruit_bush'); g.set(28, y, 44, 'founders_bench[facing=west]'); g.set(26, y, 44, 'white_carpet'); g.mark('sign:Everwell. It gets dark here now. Bring a coat.', 23, y, 45)
@overlay('stair_shared')
def stair_shared(g):
    y = 15; g.set(33, y, 42, 'bell_stand'); g.box(18, y, 40, 18, y + 3, 40, 'birch_log[axis=y]'); g.box(18, y, 44, 18, y + 3, 44, 'birch_log[axis=y]'); g.box(18, y + 2, 41, 18, y + 3, 43, 'the_page'); beds(g, [(34, 44), (35, 44), (36, 44)], y - 1); g.mark('sign:The list, with days. Names in ink have been asked twice.', 20, y, 42)


# --- the House of Audit -----------------------------------------------------------------------------------------------
def drawer(g, x, y, z, f, out):
    """A drawer as big as a cart, pulled out and never pushed back."""
    dx, dz = {'south': (0, 1), 'north': (0, -1), 'east': (1, 0), 'west': (-1, 0)}[f]; sx, sz = abs(dz), abs(dx)
    for k in range(out):
        X, Z = x + dx * k, z + dz * k
        for w in range(-4, 5):
            for h in range(5): g.set(X + sx * w, y + h, Z + sz * w, CB if h == 0 or abs(w) == 4 else 'audit_drawer' if k == out - 1 else 'air')
            if abs(w) < 4 and k < out - 1: g.set(X + sx * w, y + 1 + (w * 5 + k * 3) % 3, Z + sz * w, 'white_concrete' if (w + k) % 2 else 'calcite'); g.set(X + sx * w, y + 1, Z + sz * w, 'white_concrete')
    X, Z = x + dx * out, z + dz * out
    for w in (-1, 0, 1): g.set(X + sx * w, y + 2, Z + sz * w, GS)
    g.box(x + dx * (out - 1) - sx * 2, y + 4, z + dz * (out - 1) - sz * 2, x + dx * (out - 1) + sx * 2, y + 4, z + dz * (out - 1) + sz * 2, 'black_concrete')
def audit_outside(g, y, x0, x1, z0, z1):
    for x, h, o in ((14, 6, 5), (50, 17, 7), (18, 19, 4), (47, 7, 3)): drawer(g, x, y + h, z1 + 1, 'south', o)
    for z, h, o in ((18, 8, 5), (32, 18, 6), (46, 9, 4)): drawer(g, x0 - 1, y + h, z, 'west', o); drawer(g, x1 + 1, y + 26 - h, z + 3, 'east', o)
    for x, h, o in ((18, 15, 5), (32, 7, 6), (47, 18, 4)): drawer(g, x, y + h, z0 - 1, 'north', o)
    # a second house on the first, around the skylight, because the files did not fit
    r = y + 30; g.box(x0 - 2, r, z0 - 2, x1 + 2, r, z1 + 2, GS); g.box(x0, r, z0, x1, r, z1, 'air'); g.hollow(14, r, 14, 50, r + 11, 52, WALL, t=2); g.box(22, r, 22, 42, r + 14, 44, 'air'); g.box(13, r + 11, 13, 51, r + 11, 53, GS); g.box(22, r + 11, 22, 42, r + 11, 44, 'air')
    for x in range(17, 49, 5): g.box(x, r + 2, 53, x, r + 8, 53, CB); g.box(x, r + 2, 13, x, r + 8, 13, CB); g.box(x + 2, r + 3, 51, x + 2, r + 8, 52, 'chapel_glass')
    for x, h, o in ((24, 3, 5), (42, 5, 4)): drawer(g, x, r + h, 54, 'south', o)
    # ledgers, left lying
    k = r + 12
    for i, (a, b, w, d, c) in enumerate(((16, 16, 13, 10, 'red_wool'), (17, 17, 11, 9, 'blue_wool'), (16, 18, 12, 8, 'green_wool'))): h = k + i * 4; g.box(a, h, b, a + w, h + 3, b + d, c); g.box(a + 1, h + 1, b + 1, a + w, h + 2, b + d, 'white_concrete'); g.box(a, h, b, a, h + 3, b + d, c); g.box(a + 2, h + 3, b + 2, a + 5, h + 3, b + 5, GS)
    # the inkwell, and the quill of the first auditor
    g.cyl(44, k, 48, 5, 7, 'black_concrete'); g.cyl(44, k + 7, 48, 5.4, 1, GS); g.cyl(44, k + 7, 48, 3.6, 1, 'blue_concrete')
    for i in range(47):
        f = i / 46; X, Y, Z = 44 - f * f * 17, k + 6 + i, 48 - f * 13; g.box(X, Y, Z, X, Y, Z + (i < 30), GS if i < 14 else 'white_concrete')
        if i > 13: w = 5.4 * sin(min(1, (i - 13) / 32) * pi) ** .7; [g.set(X + s * j, Y - j * .7 - o, Z, 'white_wool' if (i + j) % 5 else 'light_gray_wool') for o in (0, 1) for s in (-1, 1) for j in range(1, int(w) + 1) if not (i % 9 == 0 and j > 2)]
    rng = np.random.default_rng(4)
    for _ in range(46): a = rng.random() * 2 * pi; g.soft(32 + cos(a) * rng.uniform(12, 31), y + rng.uniform(20, 72), 36 + sin(a) * rng.uniform(12, 34), 'smooth_quartz_slab[type=top]')


@build('house_of_audit', size=(65, 100, 73), base=(32, 4, 36))
def house_of_audit(g):
    """A white block with a million drawers. Roads are closed here, on paper."""
    y = 4; x0, x1, z0, z1 = 8, 56, 8, 58; g.box(x0 - 3, y - 3, z0 - 3, x1 + 3, y, z1 + 3, CB); g.floor(x0 - 3, y, z0 - 3, x1 + 3, z1 + 3, PAVE); g.hollow(x0, y, z0, x1, y + 28, z1, WALL, t=2); g.box(x0 + 2, y + 1, z0 + 2, x1 - 2, y + 1, z1 - 2, 'air'); g.floor(x0 + 2, y, z0 + 2, x1 - 2, z1 - 2, M, checker='polished_diorite')
    for x in range(x0 + 4, x1, 8):  # narrow windows like the lines of a form
        for z, f in ((z1, 'south'), (z0, 'north')):
            if abs(x - 32) > 5: g.box(x, y + 4, z - 1 if f == 'south' else z, x, y + 23, z if f == 'south' else z + 1, 'chapel_glass')
        g.box(x - 4, y + (19 if x == 36 else 1), z1 + 1, x - 4, y + 27, z1 + 1, CB); g.box(x - 4, y + 1, z0 - 1, x - 4, y + 27, z0 - 1, CB)
    for z in range(z0 + 4, z1, 8): g.box(x0 - 1, y + 1, z - 4, x0 - 1, y + 27, z - 4, CB); g.box(x1 + 1, y + 1, z - 4, x1 + 1, y + 27, z - 4, CB); g.box(x0, y + 14, z, x0 + 1, y + 23, z, 'chapel_glass'); g.box(x1 - 1, y + 14, z, x1, y + 23, z, 'chapel_glass')
    g.box(x0 - 2, y + 28, z0 - 2, x1 + 2, y + 29, z1 + 2, M); g.battlement(x0 - 2, y + 30, z0 - 2, x1 + 2, z1 + 2, M, every=6); g.box(24, y + 28, 24, 40, y + 30, 42, 'air'); g.hip(24, y + 30, 24, 40, 42, 'chapel_glass', pitch=.6, overhang=0); g.walls(23, y + 28, 23, 41, y + 30, 43, M)
    g.arch(32, y + 1, z1, 7, 11, BR, 'south', deep=2); g.box(26, y + 14, z1 + 1, 38, y + 18, z1 + 1, 'black_concrete'); g.box(27, y + 15, z1 + 1, 37, y + 17, z1 + 1, PAVE)  # the name of the building has been struck out
    g.box(27, y + 16, z1 + 1, 37, y + 16, z1 + 1, 'black_concrete'); [lamp(g, x, y + 1, z1 + 3) for x in (26, 38)]
    audit_outside(g, y, x0, x1, z0, z1)
    # walls of drawers with a gallery half way
    for sx, a, b in ((1, x0 + 2, x0 + 4), (-1, x1 - 4, x1 - 2)):
        g.box(a, y + 1, z0 + 2, b, y + 11, z1 - 2, 'audit_drawer'); g.box(a, y + 14, z0 + 2, b, y + 13 + 11, z1 - 2, 'audit_drawer')
        for z in range(z0 + 6, z1 - 4, 9): g.box(a, y + 1, z, b, y + 9, z + 2, 'air'); g.set(a if sx > 0 else b, y + 8, z + 1, 'morning_lamp'); g.table(a + (sx > 0), y + 1, z + 1, 1, 1, 'birch', chairs=False)
        X = x0 + 5 if sx > 0 else x1 - 5; g.box(X, y + 12, z0 + 2, X + sx * 2, y + 12, z1 - 2, 'birch_planks'); g.box(X + sx * 2, y + 13, z0 + 2, X + sx * 2, y + 13, z1 - 2, f'{M}_wall'); g.box(a, y + 12, z0 + 2, b, y + 12, z1 - 2, 'birch_planks')
        [g.set(X + sx * 2, y + 14, z, 'morning_lamp') for z in range(z0 + 6, z1 - 3, 8) if sx < 0 or not z1 - 18 <= z <= z1 - 4]
    g.box(x0 + 5, y + 12, z0 + 2, x1 - 5, y + 12, z0 + 5, 'birch_planks'); g.box(x0 + 8, y + 13, z0 + 5, x1 - 8, y + 13, z0 + 5, f'{M}_wall'); g.stairs(x0 + 6, y + 1, z1 - 6, 12, 'birch_planks', 'north', w=2); g.box(x0 + 5, y + 13, z1 - 18, x0 + 7, y + 13, z1 - 4, 'air'); g.box(x0 + 5, y + 12, z1 - 15, x0 + 7, y + 12, z1 - 3, 'air'); g.stairs(x0 + 6, y + 1, z1 - 6, 12, 'birch_planks', 'north', w=2); [g.box(x0 + 8, y + 1 + k, z1 - 6 - k, x0 + 8, y + 2 + k, z1 - 6 - k, 'birch_fence') for k in range(12)]
    for x, z in ((20, 16), (44, 16), (20, 50), (44, 50), (32, 18), (32, 48)): g.hanging_lamp(x, y + 27, z, 9, 'morning_lamp')
    # the queue, the desk, the back room
    for z in range(40, 54, 3):
        for x in (28, 36): g.set(x, y + 1, z, 'birch_fence')
    g.mark('npc:silence', 24, y + 1, 48); g.box(22, y + 1, 50, 26, y + 1, 50, 'birch_planks'); g.set(23, y + 2, 50, 'bell[attachment=floor,facing=north]'); g.mark('boss:strake', 32, y + 1, 28); g.mark('rematch:strake', 40, y + 1, 40); g.mark('point:crane_audit', 35, y + 1, 14); g.ring(32, y, 28, 12, BR)
    g.box(24, y + 1, z0 + 2, 40, y + 7, z0 + 2, 'audit_drawer'); g.box(28, y + 1, z0 + 2, 36, y + 5, z0 + 2, 'black_concrete'); g.box(31, y + 2, z0 + 2, 33, y + 3, z0 + 2, 'struck_drawer'); g.mark('point:struck_drawer', 32, y + 1, z0 + 4); g.set(27, y + 1, z0 + 3, 'morning_lamp'); g.set(37, y + 1, z0 + 3, 'morning_lamp')
    for i, (x, yy, z) in enumerate(((13, y + 13, 14), (51, y + 13, 14), (51, y + 13, 50), (12, y + 1, 16))): g.mark('item:map_quarter', x, yy, z)
    g.mark('chest:audit_files', 45, y + 1, 12); g.set(45, y + 1, 12, 'chest[facing=south]'); g.mark('chest:audit_files', 51, y + 13, 30); g.set(51, y + 13, 30, 'chest[facing=west]'); g.mark('mob:warder', 32, y + 1, 50); g.mark('mob:strikeout', 20, y + 1, 30); g.mark('mob:tally_heron', 44, y + 1, 34); g.mark('point:audit_gallery', 32, y + 13, 12); cards(g, (32, 17, 11), (46, 5, 20))
    for x in (22, 42): g.tree(x, y + 1, z1 + 8, 'cherry', 6); g.floor(x - 2, y, z1 + 6, x + 2, z1 + 10, LAWN)
    g.floor(28, y, z1 + 3, 36, 72, PAVE)


# --- the Quiet Quarter ------------------------------------------------------------------------------------------------
def quiet_tree(g, x, y, z):
    """The oldest thing here that is still allowed to grow. It has not."""
    for k in range(17): r = 2.4 - k * .06; g.cyl(x + sin(k * .25) * 1.2, y + k, z + cos(k * .3) - 1, r, 1, 'cherry_wood')
    for i in range(9):
        a = i * 2 * pi / 9 + .2; L = 9 + i % 3 * 2; h = y + 12 + i % 4 * 2; X, Z = x + cos(a) * L, z + sin(a) * L; g.line((x, h, z), (X, h + 6, Z), 'cherry_wood'); g.sphere(X, h + 7, Z, 4.4 + i % 2, 'cherry_leaves[persistent=true]')
        for d in (0, 2): g.box(X + d, h - 1 + d, Z, X + d, h + 3, Z, 'chain[axis=y]'); g.set(X + d, h - 2 + d, Z, 'morning_lamp')
    g.sphere(x, y + 23, z, 8, 'cherry_leaves[persistent=true]')
    for i in range(6): a = i * pi / 3; g.line((x, y + 2, z), (x + cos(a) * 5, y, z + sin(a) * 5), 'cherry_wood')
@build('quiet_quarter', size=(83, 52, 83), base=(41, 3, 41))
def quiet_quarter(g):
    """Ramps, wide doors, and curtains that are never drawn. For those who should have died."""
    y = 3; g.cyl(41, y - 2, 41, 40, 2, 'dirt'); g.cyl(41, y, 41, 40, 1, LAWN); g.ring(41, y, 41, 23, PAVE, t=4); g.path([(41, y, 82), (41, y, 60)], PAVE, 5); g.path([(41, y, 60), (41, y, 24)], PAVE, 3); g.path([(22, y, 41), (60, y, 41)], PAVE, 3)
    spots = [(41, 11, 'south'), (62, 17, 'west'), (71, 38, 'west'), (62, 61, 'west'), (20, 61, 'east'), (11, 38, 'east'), (20, 17, 'east')]
    for i, (x, z, f) in enumerate(spots):
        w, d = (6, 4) if f == 'south' else (4, 6); wall = (AP, WALL, 'calcite')[i % 3]; g.box(x - w - 1, y, z - d - 1, x + w + 1, y, z + d + 1, PAVE); g.hollow(x - w, y, z - d, x + w, y + 5, z + d, wall, floor='birch_planks'); g.hip(x - w, y + 6, z - d, x + w, z + d, SL, pitch=.6)
        dx, dz = {'south': (0, d), 'west': (-w, 0), 'east': (w, 0)}[f]; g.arch(x + dx, y + 1, z + dz, 3, 4, CB, f)
        for s in (-1, 1): g.window(x + dx + (s * 4 if not dx else 0), y + 2, z + dz + (s * 4 if dx else 0), 1, 2, f, 'chapel_glass', None)
        bx = x + (w - 1 if f == 'east' else -w + 1 if f != 'south' else -4); bx = x - (w - 1) if f == 'east' else x + (w - 1) if f == 'west' else x - 4
        for k in (-3, 3) if f != 'south' else (0,): g.bed(bx, y + 1, z + k if f != 'south' else z - 3, {'east': 'east', 'west': 'west', 'south': 'south'}[f], 'white')
        g.box(x - 1, y + 9, z - 1, x + 1, y + 10, z + 1, wall); g.dome(x, y + 11, z, 2, GS, h=3); g.box(x + 3, y + 6, z - 3, x + 3, y + 11, z - 3, CB); [g.sphere(x + 3 + k * .8, y + 13 + k * 3, z - 3 - k * .5, 1 + k * .45, 'cloud') for k in range(3)]
        g.set(x, y + 5, z, 'morning_lamp'); g.rug(x - 1, y + 1, z - 1, x + 1, z + 1, ('pink', 'light_blue', 'white')[i % 3]); g.shelf(x + (0 if f == 'south' else 0), y + 1, z - d + 1, 3, 2, 'south') if f != 'south' else g.shelf(x + 3, y + 1, z - d + 1, 3, 2, 'south')
        o = {'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}[f]; bench(g, x + dx + o[0] * 2 + (3 if not dx else 0), y + 1, z + dz + o[1] * 2 + (3 if dx else 0), f)
    # the middle: a lamp for each of the 236 would be too many, so there is one tree and a book
    g.cyl(41, y, 41, 9, 1, PAVE); g.cyl(41, y, 41, 5, 1, LAWN); quiet_tree(g, 41, y + 1, 41); [bench(g, 41 + a, y + 1, 41 + b, f) for a, b, f in ((0, 8, 'south'), (0, -8, 'north'), (8, 0, 'east'), (-8, 0, 'west'))]; [lamp(g, 41 + a, y + 1, 41 + b) for a in (-7, 7) for b in (-7, 7)]
    g.mark('npc:comfort', 41, y + 1, 11); g.mark('point:comfort_bed', 39, y + 1, 12); g.mark('point:rudd_home', 44, y + 1, 12); g.set(62, y + 1, 58, 'closed_book'); g.box(61, y + 1, 56, 63, y + 1, 56, 'air'); g.mark('point:hopestill_quiet', 60, y + 1, 60); g.mark('point:crane_quiet', 57, y + 1, 63); g.mark('point:closed_book', 61, y + 1, 58); g.mark('point:founder_quiet', 20, y + 1, 41); g.mark('point:cradle', 20, y + 1, 58)
    g.mark('chest:quiet_room', 74, y + 1, 36); g.set(74, y + 1, 36, 'chest[facing=west]'); g.mark('chest:quiet_room', 8, y + 1, 40); g.set(8, y + 1, 40, 'chest[facing=east]'); g.mark('point:increase_quiet', 44, y + 1, 50); g.mark('mob:still_lamb:3', 30, y + 1, 32)
    for a in range(0, 360, 15): b = radians(a + 7); x, z = round(41 + cos(b) * 37), round(41 + sin(b) * 37); abs(x - 41) > 4 and g.free(x, y + 1, z) and g.bush(x, y + 1, z, HEDGE, 1.5)
    g.garden(29, y, 48, 36, 54, FLOWERS); g.garden(46, y, 26, 53, 33, FLOWERS); cards(g, (63, 4, 19), (20, 4, 19), (72, 4, 40), (41, 4, 52)); g.mark('sign:The Quiet Quarter. Do come in. Nobody here is in a hurry.', 44, y + 1, 72)


# --- the Garden Fives -------------------------------------------------------------------------------------------------
def fives_court(g, cx, y, cz):
    """Where they have been playing since the founding. High walls, two gold arches, and stands full of people who are waiting for the end."""
    x0, x1, z0, z1 = cx - 32, cx + 32, cz - 16, cz + 16
    g.where(x0 - 6, y - 3, z0 - 14, x1 + 6, y, z1 + 16, lambda X, Y, Z: np.hypot((X - cx) / 1.12, Z - cz) < 35 + g.noise(X, Z, 7, 4) * 2, ROCK); g.where(x0 - 6, y, z0 - 14, x1 + 6, y, z1 + 16, lambda X, Y, Z: np.hypot((X - cx) / 1.12, Z - cz) < 35 + g.noise(X, Z, 7, 4) * 2, LAWN)
    g.box(x0, y + 1, z0 - 2, x1, y + 30, z1 + 2, 'air'); g.floor(x0, y, z0, x1, z1, 'lime_wool', border=M); g.where(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, lambda X, Y, Z: ((X - x0) // 6) % 2 == 0, 'green_wool'); g.box(cx, y, z0, cx, y, z1, 'white_wool'); g.ring(cx, y, cz, 6, 'white_wool')
    for z, s, f in ((z0 - 1, -1, 'south'), (z1 + 1, 1, 'north')):  # long walls, stands on top of them
        g.box(x0 - 1, y, z - (s < 0) * 1, x1 + 1, y + 5, z + (s > 0) * 1, WALL); g.box(x0 - 1, y + 6, z, x1 + 1, y + 6, z, GT)
        for i in range(4): g.box(x0 + 4, y, z + s * (2 + i * 2), x1 - 4, y + 5 + i, z + s * (3 + i * 2), CB); [g.set(x, y + 6 + i, z + s * (3 + i * 2), f'{M}_stairs[facing={"north" if s < 0 else "south"}]') for x in range(x0 + 5, x1 - 4)]
        for x in range(x0 + 6, x1 - 4, 9): lamp(g, x, y + 10, z + s * 10, 4); g.box(x, y, z + s * 10, x, y + 9, z + s * 10, CB)
        for i, x in enumerate(range(x0 + 8, x1 - 6, 7)): x != 36 and g.mark('mob:luncher', x, y + 7 + i % 3, z + s * (3 + i % 3 * 2))  # 36 is the wall of the way through
    for x, s, f in ((x0 - 1, -1, 'west'), (x1 + 1, 1, 'east')):  # short walls with a goal in each: a hand's breadth of a giant
        g.box(x, y, z0 - 1, x + s, y + 9, z1 + 1, WALL); g.box(x, y + 10, z0 - 1, x + s, y + 10, z1 + 1, GT); g.box(x, y + 1, cz - 4, x + s, y + 6, cz + 4, 'air'); g.box(x + s * 2, y, cz - 6, x + s * 5, y + 8, cz + 6, HEDGE); g.box(x + s * 2, y + 1, cz - 4, x + s * 4, y + 6, cz + 4, 'white_stained_glass_pane'); g.box(x + s * 2, y + 1, cz - 4, x + s * 3, y + 6, cz + 4, 'air')
        for w in (-5, 5): g.cyl(x, y + 1, cz + w, 1.3, 12, FLESH); g.cyl(x, y + 13, cz + w, 1, 1, 'pillar_cap')
        g.box(x, y + 7, cz - 4, x, y + 8, cz + 4, GT); g.set(x, y + 9, cz, f'{SAINT}[facing={"east" if s < 0 else "west"}]'); g.box(x - s, y, cz - 4, x - s, y, cz + 4, 'white_wool')
    for z, s in ((z0 - 1, -1), (z1 + 1, 1)): g.stairs(cx + 6, y + 1, z + s * 12, 8, M, 'east', 3); g.box(cx + 13, y + 8, z + s * 9, cx + 15, y + 8, z + s * 13, M); g.box(cx + 13, y + 9, z + s * 9, cx + 15, y + 12, z + s * 13, 'air'); g.rail(cx + 12, y + 8, z + s * 11 - 3, cx + 16, y + 8, z + s * 11 + 3, f'{M}_wall')
    # ways in: from the road, and on to the garden
    for z in (z0 - 2, z0 - 1, z1 + 1, z1 + 2): g.box(cx - 2, y + 1, z, cx + 2, y + 4, z, 'air')
    for s, z in ((-1, z0 - 1), (1, z1 + 1)): g.box(cx - 2, y + 1, z + s * 2, cx + 2, y + 12, z + s * 9, 'air'); g.box(cx - 2, y, z, cx + 2, y, z + s * 12, PAVE); [g.box(cx + q, y + 1, z + s * 2, cx + q, y + 8, z + s * 9, WALL) for q in (-3, 3)]; g.box(cx - 3, y + 5, z, cx + 3, y + 5, z, GT)
    # the umpire, up a ladder, and the score, which has not changed
    ux, uz = cx + 9, z1 + 1; g.box(ux - 1, y + 6, uz, ux + 1, y + 6, uz + 1, 'birch_planks'); g.set(cx - 8, y + 1, z1 - 1, 'birch_fence'); g.box(cx - 9, y + 1, z1, cx - 7, y + 1, z1, 'birch_planks'); g.mark('npc:verity', cx + 6, y + 1, z1 - 1); bench(g, cx + 8, y + 1, z1, 'north')
    g.box(cx - 8, y + 12, z0 - 11, cx + 8, y + 19, z0 - 11, 'black_concrete'); g.walls(cx - 9, y + 11, z0 - 11, cx + 9, y + 20, z0 - 11, GT); [g.box(cx + q, y, z0 - 11, cx + q, y + 11, z0 - 11, CB) for q in (-9, 9)]
    four = ((0, 0), (0, 1), (0, 2), (1, 2), (2, 2), (3, 2), (2, 0), (2, 1), (2, 3), (2, 4), (3, 2))
    for o in (-6, 3): [g.set(cx + o + a, y + 18 - b, z0 - 10, 'white_concrete') for a, b in ((0, 0), (0, 1), (0, 2), (0, 3), (1, 3), (2, 3), (3, 3), (2, 2), (2, 4), (2, 5))]
    [g.set(cx, y + b, z0 - 10, 'white_concrete') for b in (14, 16)]
    g.mark('point:court_theirs', x1, y + 1, cz); g.mark('point:court_ours', x0, y + 1, cz); g.mark('point:court_mid', cx, y + 1, cz); g.mark('sign:FIRST TO FIVE. Present score: four all. Present players: tired.', cx + 4, y + 1, z1 + 14); birds(g, cx, y + 24, cz, 10, 6, 12); g.set(cx - 3, y + 14, cz + 2, 'hanging_stone')


@build('garden_fives', size=(79, 60, 150), base=(39, 6, 74))
def garden_fives(g):
    """A walled garden between five pillars, with a dead pear tree. The bed is tired."""
    y = 6; c = 39; g.cyl(c, y - 3, c, 37, 3, 'dirt'); g.cyl(c, y, c, 37, 1, LAWN); g.where(0, y, 0, 78, y, 78, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 27) & (g.noise(X, Z, 6, 2) > .1), 'podzol'); g.tube(c, y + 1, c, 31, 4, WALL, inside='air'); g.cyl(c, y + 5, c, 31, 1, f'{M}_slab[type=bottom]', t=1)
    for a in range(0, 360, 20): b = radians(a); lamp(g, round(c + cos(b) * 28.5), y + 1, round(c + sin(b) * 28.5), 2) if a % 40 == 0 else g.bush(round(c + cos(b) * 28), y + 1, round(c + sin(b) * 28), HEDGE, 1.7)
    for a, h, r in ((198, 17, 3.6), (234, 23, 4), (270, 25, 4.2), (306, 22, 4), (350, 13, 4.4)):  # one hand, larger than the others, just behind the wall
        b = radians(a); p = lambda k, yy: (c + cos(b) * k, yy, c + sin(b) * k); g.line(p(35, y - 4), p(35, y + h * .5), FLESH, r); g.line(p(35, y + h * .5), p(32.5, y + h), FLESH, r - .3)
        for k in (.3, .66): q = p(34.6, y + round(h * k)); g.cyl(round(q[0]), q[1], round(q[2]), r + .4, 1, M, t=1.4)
        for j in range(-6, 3):
            for w in np.arange(-2, 2.1, .7):
                for d in np.arange(41, 30, -.4):
                    q = (round(c + cos(b) * d - sin(b) * w), round(y + h + j), round(c + sin(b) * d + cos(b) * w))
                    if not g.free(*q): g.set(*q, 'pillar_cap' if j < 2 else 'coarse_dirt'); break
    g.arch(c, y + 1, c + 31, 7, 7, CB, 'south', deep=2); g.box(c - 3, y + 1, c + 28, c + 3, y + 5, c + 33, 'air'); g.path([(c, y, c + 12), (c, y, 80)], PAVE, 5)
    g.line((c, y + 1, c - 8), (c, y + 6, c - 8), 'stripped_oak_wood', .8)
    for a in range(0, 360, 45): b = radians(a); g.line((c, y + 6, c - 8), (c + cos(b) * 5, y + 9 + a % 3, c - 8 + sin(b) * 5), 'stripped_oak_wood'); g.line((c + cos(b) * 5, y + 9 + a % 3, c - 8 + sin(b) * 5), (c + cos(b + .4) * 7, y + 12, c - 8 + sin(b + .4) * 7), 'oak_fence')
    for i in (1, 2, 3):  # clamps that hang open and are waiting to fall
        b = radians(90 + 120 * i); x, z = round(c + cos(b) * 15), round(c + sin(b) * 15); clamp(g, x, y + 17, z); g.mark(f'point:clamp_{i}', x, y + 1, z); g.ring(x, y, z, 3, BR)
    beds(g, [(c + a, c + b) for a in range(-24, 25, 3) for b in range(-20, 25, 4) if hypot(a, b) > 17 and hypot(a, b) < 26 and abs(a) > 4], y, ('dead_bush', 'everwell_rose', 'dead_bush', 'still_daisy'))
    g.mark('point:garden_bed', c, y + 1, c); g.mark('rematch:hand_of_renewal', c + 5, y + 1, c + 26); g.mark('point:crane_wall', c + 8, y + 1, c + 27); cards(g, (c, 7, c + 21)); g.mark('point:five_garden', c, y + 1, c + 24); g.mark('chest:picnic_basket', c - 26, y + 1, c + 4); g.set(c - 26, y + 1, c + 4, 'chest[facing=east]'); g.mark('sign:The Garden Fives. Please keep off the bed. It is resting.', c - 5, y + 1, c + 34)
    fives_court(g, c, y, 112)

def clamp(g, x, y, z):
    """An open jaw of bronze, five wide."""
    for s in (-3, 3): g.box(x + s, y - 2, z - 1, x + s, y + 2, z + 1, 'clamp'); g.box(x + s - (s // 3), y - 3, z - 1, x + s - (s // 3), y - 3, z + 1, 'clamp')
    g.box(x - 3, y + 2, z - 1, x + 3, y + 3, z + 1, 'clamp'); g.box(x, y + 4, z, x, y + 5, z, 'clamp')


# --- the View, and the room under it ----------------------------------------------------------------------------------
@build('the_view', size=(121, 90, 171), base=(60, 26, 140))
def the_view(g):
    X, Y, Z = np.meshgrid(*(np.arange(n) for n in g.size), indexing='ij', sparse=True); wide = 22 + (134 - Z) * .28 + g.noise(Z, Y, 9, 6) * 3
    g.a[(Z < 134) & (abs(X - 60) < wide) & (Y > 20 - (134 - Z) * .3)] = g.id('air')  # nothing stands in the way of a view
    h = Grid((61, 58, 61), base=(30, 26, 30)); headland(h); g.paste(h, 60, 26, 140)
def headland(g):
    """The best view in the city, a gap where a ninth group of pillars would fit, and the room that was built for somebody."""
    y, c = 26, 30; g.where(0, 0, 0, 60, y + 6, 60, lambda X, Y, Z: (Z < 24 + g.noise(X, Y, 9, 2) * 1.6), 'air'); g.where(0, y - 4, 24, 60, y, 60, lambda X, Y, Z: True, ROCK); g.floor(0, y, 24, 60, 60, LAWN)
    for x in (*range(4, 21, 2), *range(40, 57, 2)): g.set(x, y + 1, 25, f'{M}_wall'); x % 4 == 0 and g.set(x, y + 2, 25, f'{M}_slab[type=bottom]')
    for i in range(5): x = 22 + i * 4; g.cyl(x, y, 24, 1.6, 1, 'smooth_quartz'); g.ring(x, y, 24, 2, CB)  # five clean sockets
    g.cyl(c, y, 34, 11, 1, PAVE); g.ring(c, y, 34, 11, CB); g.path([(c, y, 44), (c, y, 60)], PAVE, 5); [lamp(g, c + s, y + 1, z) for s in (-9, 9) for z in (30, 40)]; [bench(g, c + s, y + 1, 31, 'north') for s in (-5, 5)]; g.tree(10, y + 1, 44, 'cherry', 9); g.tree(50, y + 1, 46, 'cherry', 8)
    for s in (-1, 1): g.column(c + s * 7, y + 1, 46, 9, M, r=1, cap=M)
    g.box(c - 9, y + 10, 45, c + 9, y + 11, 47, M); g.gable(c - 9, y + 12, 45, c + 9, 47, SL, 'z', pitch=.4, wall=M); g.mark('point:the_view', c, y + 1, 30); g.mark('point:clement_view', c + 4, y + 1, 37)
    X, Y, Z = np.meshgrid(*(np.arange(n) for n in g.size), indexing='ij'); edge = np.hypot((X - c) / 29, np.maximum(0, 38 - Z) / 15) + np.maximum(0, Z - 46) / 60 + g.noise(X, Z, 8, 5) * .09 + np.maximum(0, y - Y) * .05
    g.a[(edge > 1) & (Y > y - 5) & (g.a > 1)] = 0; g.rail(c - 12, y, 20, c + 12, y, 27, f'{M}_wall')
    for s in (-1, 1):  # an arch that would have been the ninth
        for k in range(26): a = k / 25 * pi * .42; g.cyl(c + s * (17 * cos(a) + 2), y + 1 + 25 * sin(a), 27, 2.2 - k * .03, 2, FLESH)
        g.cyl(c + s * 19, y + 1, 27, 3, 3, GS)
    g.set(c - 4, y + 23, 27, 'hanging_stone'); g.set(c + 1, y + 27, 27, 'hanging_stone'); g.set(c + 4, y + 21, 28, 'hanging_stone'); birds(g, c, y + 20, 20, 9, 3, 6); g.box(c + 7, y + 1, 29, c + 7, y + 2, 29, CB); g.line((c + 7, y + 3, 30), (c + 7, y + 4, 27), GS)
    # down: a stair she measured herself
    g.box(c - 12, 6, 30, c + 14, y - 1, 58, ROCK); g.stairs(c + 10, y - 11, 34, 12, M, 'south', w=3); g.box(c + 9, y - 10, 34, c + 11, y + 3, 45, 'air'); g.stairs(c + 10, y - 11, 34, 12, M, 'south', w=3); g.walls(c + 8, y + 1, 33, c + 12, y + 1, 45, f'{M}_wall'); g.box(c + 9, y + 1, 45, c + 11, y + 1, 46, 'air')
    g.hollow(c - 8, y - 12, 32, c + 12, y - 5, 44, WALL, floor=M); g.box(c + 9, y - 11, 33, c + 11, y - 5, 43, 'air'); g.stairs(c + 10, y - 11, 34, 12, M, 'south', w=3); g.box(c - 1, y - 11, 33, c - 1, y - 11, 33, 'air')
    g.box(c + 5, y - 11, 33, c + 5, y - 6, 43, WALL); g.arch(c + 5, y - 11, 36, 3, 4, CB, 'west'); g.set(c - 7, y - 8, 38, 'tripwire_hook[facing=east]'); g.set(c - 4, y - 11, 34, 'potted_oxeye_daisy'); g.box(c - 5, y - 12, 33, c - 3, y - 12, 35, LAWN); beds(g, [(c - 5, 33), (c - 3, 34), (c - 4, 35), (c - 3, 33)], y - 12, ('everwell_rose',))
    [g.set(x, y - 6, z, 'morning_lamp') for x, z in ((c - 6, 42), (c + 3, 42), (c - 6, 34), (c + 3, 34), (c + 7, 42))]; bench(g, c + 3, y - 11, 42, 'north')
    g.mark('point:ninth_room', c - 1, y - 11, 37); cards(g, (c - 3, 15, 40)); g.mark('sign:Room 9. Measured with a cord, 41 years ago last spring, a second time. It was never used.', c - 6, y - 11, 40)
    # the door they had not planned: a balcony over nothing, and the stair to the throne
    g.arch(c - 1, y - 11, 32, 3, 5, CB, 'north', deep=1); g.box(c - 6, y - 12, 14, c + 4, y - 12, 31, M); g.box(c - 6, y - 14, 20, c + 4, y - 13, 31, CB); g.walls(c - 6, y - 11, 14, c + 4, y - 11, 31, f'{M}_wall'); g.box(c - 2, y - 11, 31, c, y - 9, 32, 'air'); g.box(c - 5, y - 11, 19, c + 3, y - 6, 31, 'air')
    for i in range(6): g.box(c - 3 + i % 2, y - 13 - i, 13 - i, c + 1, y - 13 - i, 13 - i, CRACK)
    for s in (-3, 3): g.box(c - 1 + s, y - 11, 17, c - 1 + s, y - 5, 17, M); g.set(c - 1 + s, y - 4, 17, 'morning_lamp')
    g.box(c - 4, y - 5, 17, c + 2, y - 5, 17, M); g.box(c + 9, y + 1, 40, c + 9, y + 5, 40, 'air'); g.box(c + 9, y + 1, 40, c + 9, y + 5, 40, 'air'); g.box(c + 9, y + 1, 40, c + 9, y + 5, 40, 'air'); g.box(c + 9, y + 1, 40, c + 9, y + 5, 40, 'air'); g.box(c + 9, y + 1, 40, c + 9, y + 5, 40, 'air'); g.mark('gate:empty_throne', c - 1, y - 11, 17); g.mark('point:throne_door', c - 1, y - 11, 19); g.mark('chest:founders_chest', c + 3, y - 11, 34); g.set(c + 3, y - 11, 34, 'chest[facing=south]')


# --- the banquet and the gilded house ---------------------------------------------------------------------------------
def cake(g, x, y, z):
    """One layer for every hundred years. Nobody has cut it, because then it would be over."""
    for i, (r, h, c, ice) in enumerate(((8, 5, 'pink_concrete', 'white_wool'), (6.3, 5, 'white_concrete', 'pink_wool'), (4.6, 5, 'yellow_concrete', 'white_wool'), (3, 5, 'pink_concrete', 'white_wool'))):
        Y = y + i * 5; g.cyl(x, Y, z, r, h, c); g.cyl(x, Y + h - 1, z, r + .5, 1, ice)
        for k in range(int(r * 5)): a = k * 2 * pi / int(r * 5); k % 2 and g.set(x + cos(a) * (r + .4), Y + h - 2, z + sin(a) * (r + .4), ice); k % 5 == 0 and g.set(x + cos(a) * (r + .4), Y + 1, z + sin(a) * (r + .4), GS)
        for k in range(8): a = k * pi / 4 + i * .4; g.soft(x + cos(a) * (r - .7), Y + h, z + sin(a) * (r - .7), 'still_candle')
    a = 0
    for i in range(20):
        r = (9.2, 7.5, 5.8, 4.2)[i // 5]; a += (1.3 if i % 5 else .7) / r; X, Z = x + cos(a) * r, z + sin(a) * r; g.box(X, y + i, Z, X + 1, y + i, Z + 1, 'white_concrete'); g.box(X, y + i + 1, Z, X + 1, y + i + 3, Z + 1, 'air')
    g.set(x, y + 20, z, 'halo_gold'); g.set(x + 1, y + 20, z, 'chest[facing=south]'); g.mark('chest:founders_chest', x + 1, y + 20, z); g.mark('sign:400 today.', x, y + 20, z + 1); g.mark('point:cake_top', x - 1, y + 20, z)
@build('stopped_banquet', size=(47, 44, 47), base=(23, 2, 23))
def stopped_banquet(g):
    y, c = 2, 23; g.cyl(c, y, c, 22, 1, LAWN); g.cyl(c, y, c, 13, 1, PAVE); g.ring(c, y, c, 13, CB)
    for s in (-15, 15):
        for z in range(c - 9, c + 10): g.box(c + s, y + 1, z, c + s + 1, y + 1, z, 'birch_slab[type=top]'); z % 2 and (g.chair(c + s - 1, y + 1, z, 'east', 'birch'), g.chair(c + s + 2, y + 1, z, 'west', 'birch')); (z * 7 + s) % 5 == 0 and g.set(c + s, y + 2, z, 'candle[candles=3,lit=true]'); (z * 3 + s) % 7 == 0 and g.set(c + s + 1, y + 2, z, 'cake')
    for a in range(0, 360, 30):
        b = radians(a); x, z = round(c + cos(b) * 13), round(c + sin(b) * 13); g.box(x, y + 1, z, x, y + 7, z, f'{M}_wall'); b2 = radians(a + 30); x2, z2 = round(c + cos(b2) * 13), round(c + sin(b2) * 13)
        for i in range(9): t = i / 8; X, Z = x + (x2 - x) * t, z + (z2 - z) * t; g.set(X, y + 8 - round(4 * t * (1 - t) * 2), Z, 'pink_wool' if a % 60 else 'white_wool')
        g.set(x, y + 7, z, 'morning_lamp')
    g.mark('boss:host', c, y + 1, c); g.mark('rematch:host', c, y + 1, c + 16); g.mark('chest:picnic_basket', c - 16, y + 1, c + 11); g.set(c - 16, y + 1, c + 11, 'chest[facing=south]'); g.mark('mob:banquet_hound', c + 8, y + 1, c + 17); g.mark('point:banquet', c, y + 1, c + 15); cards(g, (33, 3, 39)); g.mark('sign:Do take a seat. He has nearly finished.', c - 4, y + 1, c + 18); [g.tree(c + a, y + 1, c + b, 'cherry', 7) for a, b in ((-18, -12), (18, -13))]
    cake(g, c, y + 1, 10)
    for a in range(15, 375, 30): b = radians(a - 15); x, z = round(c + cos(b) * 13), round(c + sin(b) * 13); g.set(x, y + 8, z, GS); g.set(x, y + 9, z, 'halo_gold')
@build('gilded_house', size=(37, 38, 37), base=(18, 2, 18))
def gilded_house(g):
    """Every crack was filled with gold. The gold did not hold either."""
    y = 2; g.cyl(18, y, 18, 18, 1, PAVE); g.hollow(3, y, 3, 33, y + 12, 33, AP, floor=M); g.hip(3, y + 13, 3, 33, 33, SL, pitch=.7); rng = np.random.default_rng(9)
    for x0, z0, dx, dz in ((3, 3, 1, 0), (3, 33, 1, 0), (3, 3, 0, 1), (33, 3, 0, 1)):
        for k in range(4):
            u, v = rng.integers(3, 28), y + 12
            while v > y + 1: g.set(x0 + dx * u, v, z0 + dz * u, 'gold_block' if rng.random() < .4 else 'gold_seam'); v -= 1; u = int(np.clip(u + rng.integers(-1, 2), 1, 29))
        for u in (6, 12, 24): f = {(3, 0): 'north', (33, 0): 'south'}.get((z0, dz)) if dx else ('west' if x0 == 3 else 'east'); g.window(x0 + dx * u, y + 3, z0 + dz * u, 3, 6, f, 'chapel_glass', CB)
    g.arch(18, y + 1, 33, 5, 7, 'gold_seam', 'south'); g.floor(4, y, 4, 32, 32, M, checker='gold_seam'); g.cyl(18, y, 18, 12, 1, M); [g.box(x, y + 1, z, x, y + 12, z, 'gold_seam') for x in (8, 28) for z in (8, 28)]; [g.hanging_lamp(x, y + 12, z, 3, 'morning_lamp') for x in (12, 24) for z in (12, 24)]
    for x in (3, 33):
        for z in (3, 33): g.cyl(x, y + 1, z, 3, 17, AP); g.cyl(x, y + 9, z, 3.4, 1, 'gold_seam'); g.cyl(x, y + 17, z, 3.6, 1, GS); g.dome(x, y + 18, z, 3, GS, h=5); g.box(x, y + 23, z, x, y + 25, z, CB); g.cyl(x, y + 1, z, 1.6, 8, 'air')
    g.cyl(18, y + 21, 18, 6, 3, AP); g.cyl(18, y + 23, 18, 6.6, 1, GS); g.dome(18, y + 24, 18, 6, GS, h=5); [g.box(x, y + 1, 35, x, y + 9, 35, CB) for x in (13, 23)]; g.box(12, y + 10, 34, 24, y + 10, 36, GS)
    g.box(4, y + 7, 4, 32, y + 7, 32, M); g.box(8, y + 7, 8, 28, y + 7, 28, 'air'); g.walls(8, y + 8, 8, 28, y + 8, 28, f'{M}_wall'); g.box(17, y + 8, 28, 19, y + 8, 28, 'air'); g.stairs(18, y + 1, 21, 7, M, 'south', 3)
    for i in range(7): X = 10 + i * 8 // 3; g.line((X, y + 12, 5), (30 - i * 2, y + 8, 31), 'gold_seam')
    for z in (4, 32): [g.box(x, y + 8, z, x + 2, y + 11, z, c) for x, c in ((8, 'white_wool'), (13, 'yellow_wool'), (21, 'orange_wool'), (26, 'white_wool'))]
    for i, (x, z) in enumerate(((6, 6), (30, 6), (6, 30))): g.crates(x, y + 1, z, 4, mix(('white_wool', 2), ('yellow_wool', 1), ('orange_wool', 1))); g.set(x + (2 if x < 18 else -2), y + 1, z, 'loom[facing=south]')
    g.mark('boss:seamstress', 18, y + 1, 16); g.mark('rematch:seamstress', 24, y + 1, 30); g.mark('chest:fallen_trunk', 30, y + 1, 5); g.set(30, y + 1, 5, 'chest[facing=south]'); g.mark('point:gilded_house', 18, y + 1, 30); cards(g, (26, 3, 10)); g.mark('mob:gold_mender', 10, y + 1, 26)


# --- anywhere ---------------------------------------------------------------------------------------------------------
@build('stopped_picnic', size=(13, 9, 13), base=(6, 1, 6))
def stopped_picnic(g):
    g.cyl(6, 1, 6, 6, 1, LAWN); g.rug(3, 2, 4, 9, 9, 'light_blue', 'white'); g.set(6, 2, 6, 'stopped_kettle'); g.set(8, 2, 5, 'cake'); g.set(4, 2, 8, 'chest[facing=east]'); g.mark('chest:picnic_basket', 4, 2, 8); g.set(9, 2, 9, 'flower_pot'); [g.chair(x, 2, z, f, 'birch') for x, z, f in ((2, 6, 'east'), (10, 7, 'west'), (6, 3, 'south'), (6, 10, 'north'))]; g.set(6, 6, 7, 'hanging_stone'); g.mark('mob:banquet_hound', 10, 2, 3); g.mark('point:picnic', 6, 2, 11)
@build('lamb_fold', size=(19, 10, 19), base=(9, 1, 9))
def lamb_fold(g):
    g.cyl(9, 1, 9, 9, 1, LAWN); g.cyl(9, 2, 9, 8, 1, f'{M}_wall', t=1); g.box(8, 2, 16, 10, 2, 18, 'air'); g.box(3, 2, 5, 8, 5, 5, WALL); g.box(3, 2, 5, 3, 4, 9, WALL); g.gable(3, 5, 5, 8, 9, SL, 'x', overhang=0); g.box(8, 2, 9, 8, 4, 9, 'birch_log[axis=y]'); g.set(5, 4, 6, 'morning_lamp'); [g.set(x, 2, 6, 'hay_block[axis=x]') for x in (4, 5)]; g.mark('mob:still_lamb:5', 10, 2, 11); g.mark('chest:quiet_room', 7, 2, 6); g.set(7, 2, 6, 'chest[facing=south]'); g.set(12, 2, 6, 'water_cauldron[level=3]')
@build('gatehouse', size=(17, 22, 15), base=(8, 1, 7))
def gatehouse(g):
    g.floor(0, 1, 0, 16, 14, PAVE); g.hollow(1, 1, 3, 6, 9, 10, WALL, floor=M); g.hip(1, 10, 3, 6, 10, SL); g.box(12, 2, 4, 14, 10, 9, WALL); g.battlement(12, 11, 4, 14, 9, M, every=2); g.box(7, 8, 6, 11, 9, 7, M); g.box(7, 2, 6, 11, 7, 6, 'iron_bars'); g.box(9, 2, 6, 9, 4, 6, 'air'); g.door(4, 2, 10, 'birch', 'south'); g.window(4, 4, 3, 1, 3, 'north', 'chapel_glass', None)
    g.table(2, 2, 5, 1, 2, 'birch'); g.shelf(5, 2, 5, 1, 3, 'west', 'audit_drawer'); g.set(4, 8, 6, 'morning_lamp'); g.mark('chest:audit_files', 2, 2, 9); g.set(2, 2, 9, 'chest[facing=east]'); g.mark('mob:warder', 9, 2, 10); g.box(7, 1, 0, 11, 1, 5, 'black_concrete'); g.mark('sign:ROAD CLOSED. It used to go somewhere.', 8, 2, 8); lamp(g, 16, 2, 12)
@build('gilded_chapel', size=(17, 26, 23), base=(8, 1, 11))
def gilded_chapel(g):
    g.floor(0, 1, 0, 16, 22, PAVE); g.hollow(2, 1, 2, 14, 10, 18, WALL, floor=M); g.gable(2, 11, 2, 14, 18, SL, 'z', wall=WALL); g.arch(8, 2, 18, 3, 5, 'gold_seam', 'south'); [g.window(x, 4, z, 1, 4, f, 'chapel_glass', 'gold_seam') for z in (6, 10, 14) for x, f in ((2, 'west'), (14, 'east'))]; g.window(8, 4, 2, 5, 5, 'north', 'chapel_glass', 'gold_seam')
    [g.set(x, 2, z, 'birch_stairs[facing=south]') for z in (8, 11, 14) for x in (4, 5, 6, 10, 11, 12)]; g.set(8, 2, 5, 'bell_stand'); g.hanging_lamp(8, 13, 10, 3, 'morning_lamp'); g.hanging_lamp(8, 13, 15, 3, 'morning_lamp'); [g.set(2, y, z, 'gold_seam') for y, z in ((3, 4), (4, 4), (5, 5), (6, 5), (7, 4), (8, 4))]; g.mark('chest:town_cupboard', 12, 2, 4); g.set(12, 2, 4, 'chest[facing=south]'); g.mark('mob:gold_mender', 8, 2, 12); g.mark('mob:halo', 5, 2, 20); g.mark('point:chapel', 8, 2, 7)
@build('loose_stair', size=(15, 30, 15), base=(7, 1, 7))
def loose_stair(g):
    g.cyl(7, 1, 7, 4, 1, PAVE)
    for k in range(38): a = k * .3; x, z = 7 + cos(a) * 5, 7 + sin(a) * 5; [g.set(x + i, 2 + k // 2, z + j, ('loose_stone' if k % 5 else 'hanging_stone') if k % 2 else f'{M}_slab[type=bottom]') for i in (0, 1) for j in (0, 1)]
    rockball(g, 7, 20, 7, 4, 6, seed=3); g.set(7, 21, 6, 'chest[facing=south]'); g.mark('chest:fallen_trunk', 7, 21, 6); lamp(g, 5, 21, 8, 1); g.mark('point:stair_top', 8, 21, 8); g.rail(2, 20, 2, 12, 20, 12, f'{M}_wall')


def cellar(g, x0, y0, z0, x1, y1, z1, wall='chalk_brick', floor=M): g.box(x0 - 1, y0 - 1, z0 - 1, x1 + 1, y1 + 1, z1 + 1, wall); g.box(x0, y0 - 1, z0, x1, y0 - 1, z1, floor); g.box(x0, y0, z0, x1, y1, z1, 'air')
@build('dogs_yard', size=(27, 32, 27), base=(13, 14, 13))
def dogs_yard(g):
    """A kennel with a hole in it. He had four hundred years and nothing else to do."""
    y = 14; g.cyl(13, y, 13, 12, 1, LAWN); g.cyl(13, y + 1, 13, 12, 1, f'{M}_wall', t=1); g.box(11, y + 1, 24, 15, y + 1, 26, 'air'); g.path([(13, y, 26), (13, y, 16)], PAVE, 2)
    g.hollow(8, y, 4, 18, y + 5, 12, AP, floor=M); g.gable(8, y + 6, 4, 18, 12, GS, 'z', wall=AP); g.arch(13, y + 1, 12, 5, 5, 'gold_seam', 'south'); g.set(17, y + 1, 11, 'bone_block'); g.mark('sign:BISHOP. Good dog. Does not bite. Does not stop, either.', 17, y + 1, 14); [g.set(x, y + 1, z, m) for x, z, m in ((5, 18, 'bone_block'), (20, 20, 'coarse_dirt'), (7, 21, 'coarse_dirt'), (21, 15, 'bone_block'))]
    cellar(g, 9, 6, 5, 17, 10, 11); g.ladder(10, 6, 5, y - 4, 'south'); cellar(g, 9, 5, 14, 17, 9, 21); g.box(12, 6, 12, 14, 8, 13, 'air'); cellar(g, 3, 5, 15, 5, 8, 19); g.box(6, 5, 16, 8, 7, 18, 'air')
    [g.set(x, 6, z, 'bone_block') for x, z in ((16, 6), (15, 10), (9, 10))]; [g.set(x, 5, z, m) for x, z, m in ((9, 20, 'bone_block'), (17, 15, 'bone_block'), (16, 20, 'coarse_dirt'), (10, 15, 'dogs_basket[facing=south]'))]; [g.hanging_lamp(x, h, z, 1, 'morning_lamp') for x, h, z in ((13, 10, 8), (13, 9, 17), (4, 8, 17))]
    g.mark('mob:banquet_hound', 13, 6, 9); g.mark('mob:banquet_hound', 13, 5, 18); g.set(3, 5, 17, 'chest[facing=east]'); g.mark('chest:dog_chest', 3, 5, 17); g.mark('point:dogs_yard', 13, y + 1, 20)
@build('gilders_cellar', size=(29, 34, 29), base=(14, 14, 14))
def gilders_cellar(g):
    """They ran out of cracks to fill, so they made more."""
    y = 14; g.cyl(14, y, 14, 13, 1, PAVE); g.hollow(6, y, 6, 22, y + 7, 20, AP, floor=M); g.hip(6, y + 8, 6, 22, 20, GS, pitch=.7); g.sphere(21, y + 8, 7, 5, 'air'); g.arch(14, y + 1, 20, 3, 5, 'gold_seam', 'south'); [g.window(x, y + 3, 20, 1, 3, 'south', 'chapel_glass', CB) for x in (9, 19)]; debris(g, 22, y + 1, 5, 4, 12, seed=4)
    for x, z in ((6, 6), (6, 20), (22, 20)): g.box(x, y, z, x, y + 9, z, CB); g.set(x, y + 10, z, 'morning_lamp')
    g.crates(8, y + 1, 8, 3, mix(('gold_seam', 1), ('yellow_wool', 1), ('barrel', 2))); cellar(g, 8, 6, 8, 20, 10, 13, AP); g.box(18, 6, 11, 18, y + 1, 11, AP); g.ladder(18, 6, 10, y - 4, 'north'); cellar(g, 8, 5, 16, 13, 9, 22, AP, GS); g.box(10, 6, 14, 11, 8, 15, 'air'); cellar(g, 17, 5, 16, 22, 9, 22, AP, GS); g.box(14, 5, 19, 16, 7, 20, 'air')
    [g.box(x, 6, 7, x, 10, 7, 'cracked_gilt') for x in (9, 13, 15)]; [g.box(x, 5, 23, x, 9, 23, 'cracked_gilt') for x in (9, 12, 18, 21)]
    [g.hanging_lamp(x, h, z, 1, 'morning_lamp') for x, h, z in ((13, 10, 10), (10, 9, 19), (20, 9, 19))]; g.mark('mob:gilder', 12, 6, 11); g.mark('mob:gold_mender', 18, 5, 18); g.set(21, 5, 21, 'chest[facing=north]'); g.mark('chest:dog_chest', 21, 5, 21); g.mark('point:gilders_cellar', 14, y + 1, 23)
@build('cloud_house', size=(31, 46, 31), base=(15, 1, 15))
def cloud_house(g):
    """Somebody lives in a cloud. Somebody is out."""
    g.cyl(15, 1, 15, 6, 1, PAVE); lamp(g, 11, 1, 11); lamp(g, 19, 1, 19); cloud(g, 15, 32, 14, 11, seed=11); g.cyl(15, 32, 14, 9, 1, M); g.cyl(15, 33, 14, 8, 6, 'air'); rise(g, 15, 15, 2, 33, 1)
    g.hollow(8, 32, 6, 22, 37, 11, WALL, floor=M); g.gable(8, 38, 6, 22, 11, GS, 'x', wall=WALL); g.arch(12, 33, 11, 3, 4, 'gold_seam', 'south'); g.box(16, 33, 6, 16, 36, 11, WALL); g.box(16, 33, 8, 16, 34, 8, 'air'); g.table(9, 33, 8, 2, 1, 'birch'); g.set(21, 33, 7, 'founders_bench[facing=west]'); g.hanging_lamp(12, 37, 8, 1, 'morning_lamp'); g.hanging_lamp(19, 37, 8, 1, 'morning_lamp')
    g.mark('sign:Back in a minute.', 14, 33, 13); g.mark('mob:chipped_cherub', 11, 33, 15); g.mark('mob:halo', 19, 34, 15); g.set(20, 33, 10, 'chest[facing=west]'); g.mark('chest:founders_chest', 20, 33, 10); g.mark('point:cloud_house', 15, 2, 20); birds(g, 15, 42, 14, 8, 4)
@build('last_dance', size=(23, 20, 23), base=(11, 1, 11))
def last_dance(g):
    g.cyl(11, 1, 11, 11, 1, PAVE); g.cyl(11, 1, 11, 8, 1, GS); g.cyl(11, 1, 11, 4, 1, M)
    for k in range(8): a = k * pi / 4; x, z = 11 + cos(a) * 9.4, 11 + sin(a) * 9.4; g.box(round(x), 2, round(z), round(x), 9, round(z), CB)
    g.cyl(11, 10, 11, 10.6, 1, GS); g.dome(11, 11, 11, 9, GS, h=6); g.hanging_lamp(11, 15, 11, 5, 'morning_lamp')
    for k in range(5): a = k * pi * 2 / 5; x, z = 11 + cos(a) * 5.5, 11 + sin(a) * 5.5; g.set(round(x), 2, round(z), f'{SAINT}[facing=east]'); g.set(round(x) + 1, 2, round(z), f'{SAINT}[facing=west]')
    g.mark('sign:The Last Dance. Number four hundred thousand and six.', 11, 2, 21); g.mark('mob:chorister:2', 11, 2, 13); g.mark('point:last_dance', 11, 2, 11)
@build('one_grave', size=(15, 12, 15), base=(7, 1, 7))
def one_grave(g):
    """The only grave in the city. It is a reservation."""
    g.cyl(7, 1, 7, 7, 1, LAWN); g.tree(4, 1, 4, 'cherry', 6); g.box(7, 1, 7, 8, 1, 10, 'coarse_dirt'); g.box(7, 2, 6, 8, 3, 6, M); g.set(7, 4, 6, f'{M}_slab[type=bottom]'); g.set(8, 4, 6, f'{M}_slab[type=bottom]'); [g.set(x, 2, z, 'everwell_rose') for x, z in ((5, 9), (10, 8), (10, 10), (5, 7))]; bench(g, 11, 2, 9, 'west'); g.mark('sign:RESERVED. Party of one. Whenever convenient.', 6, 2, 11); g.set(9, 2, 6, 'spent_candle')
@build('endless_fall', size=(25, 44, 21), base=(12, 1, 10))
def endless_fall(g):
    """A waterfall somebody asked to hold still. It is still holding."""
    g.cyl(12, 1, 11, 10, 1, PAVE); g.cyl(12, 1, 12, 7, 1, 'stopped_water'); [g.box(x, 1, 3, x + 2, 34, 6, WALL) for x in (4, 18)]; g.box(3, 34, 2, 21, 37, 7, M); g.box(3, 38, 2, 21, 38, 7, GS); g.box(7, 36, 4, 17, 38, 7, 'stopped_water'); g.box(8, 2, 6, 16, 36, 6, 'stopped_water')
    for h in range(2, 39):
        n = (h - 2) // 9; k = (h - 2) % 9; X = 8 + k if n % 2 == 0 else 16 - k; Z = 8 if n % 2 == 0 else 10
        g.box(X, h, Z, X + 1, h, Z + 1, 'stopped_water'); g.box(X, h + 1, Z, X + 1, h + 3, Z + 1, 'air')
        if k == 8: X = 16 if n % 2 == 0 else 8; g.box(X, h, 8, X + 1, h, 11, 'stopped_water')
    g.box(7, 38, 8, 17, 38, 9, GS)
    g.set(4, 39, 5, 'chest[facing=east]'); g.mark('chest:fallen_trunk', 4, 39, 5); bench(g, 19, 39, 5, 'south'); g.mark('mob:fountain_carp', 12, 3, 13); g.mark('point:endless_fall', 12, 39, 5); birds(g, 12, 40, 12, 9, 8, 6)


@build('warm_chimney', size=(19, 32, 19), base=(9, 1, 9))
def warm_chimney(g):
    """The house sank into a cloud. The kettle is still on. Gliders love it."""
    g.cyl(9, 1, 9, 7, 1, PAVE); g.hollow(4, 1, 5, 12, 5, 13, AP, floor='birch_planks'); g.gable(4, 6, 5, 12, 13, SL, 'z', wall=AP); g.arch(8, 2, 13, 3, 3, CB, 'south'); g.set(5, 2, 7, 'stopped_kettle'); bench(g, 11, 2, 10, 'west'); g.set(8, 5, 9, 'morning_lamp')
    for x, y, z, r, s in ((3, 1, 4, 4, 1), (14, 1, 14, 3.4, 2), (15, 2, 4, 3.6, 3), (3, 1, 15, 2.6, 4)): cloud(g, x, y, z, r, s, 3)
    g.box(13, 1, 8, 15, 21, 10, CB); [g.box(12, y, 7, 16, y, 11, GS) for y in (9, 19)]; g.box(11, 22, 6, 17, 22, 12, M); g.walls(11, 23, 6, 17, 23, 12, f'{M}_wall'); g.set(14, 21, 9, 'hay_block'); g.set(14, 22, 9, 'campfire[lit=true,signal_fire=true]'); g.box(14, 23, 9, 14, 31, 9, 'air')
    g.ladder(14, 2, 11, 21, 'south'); g.set(14, 23, 11, 'air'); g.box(14, 24, 11, 14, 25, 12, 'air'); g.box(14, 1, 12, 14, 4, 14, 'air'); g.box(14, 1, 11, 14, 1, 15, PAVE); g.mark('sign:Mind the heat. It is going up anyway.', 12, 23, 9); g.mark('point:warm_chimney', 14, 2, 13); g.mark('mob:long_dove:2', 16, 23, 7)
@build('hanging_hearth', size=(17, 44, 17), base=(8, 1, 8))
def hanging_hearth(g):
    """A kitchen floor that never came down."""
    rockball(g, 8, 26, 8, 5, 9, seed=7); cloud(g, 13, 22, 12, 3, 5, 4); cloud(g, 3, 20, 5, 2.6, 6, 3); g.set(8, 26, 8, 'hay_block'); g.set(8, 27, 8, 'campfire[lit=true,signal_fire=true]'); bench(g, 6, 27, 9, 'east'); g.set(11, 27, 6, 'chest[facing=south]'); g.mark('chest:picnic_basket', 11, 27, 6)
    rise(g, 8, 12, 2, 26, 0); g.box(8, 27, 12, 8, 30, 12, 'air'); g.cyl(8, 1, 12, 2, 1, PAVE); g.set(8, 1, 12, 'halo_gold'); g.mark('point:hanging_hearth', 8, 2, 15)
    g.rail(0, 24, 0, g.size[0] - 1, 27, g.size[2] - 1, f'{M}_wall'); g.set(8, 27, 11, 'air')  # where the water sets one down


# --- small things for the landscape -----------------------------------------------------------------------------------
@prefab('blossom_tree', (11, 13, 11))
def blossom_tree(g): g.tree(5, 0, 5, 'cherry', 8)
@prefab('fruit_tree', (9, 10, 9))
def fruit_tree(g):
    g.tree(4, 0, 4, 'birch', 6, leaves=HEDGE)
    for x, y, z in ((2, 3, 4), (6, 3, 3), (4, 3, 6), (5, 3, 2)): g.soft(x, y, z, 'waitfruit_bush')
@prefab('topiary_ball', (5, 7, 5))
def topiary_ball(g): g.box(2, 0, 2, 2, 2, 2, 'birch_log[axis=y]'); g.sphere(2, 4, 2, 2, HEDGE)
@prefab('topiary_spiral', (5, 9, 5))
def topiary_spiral(g): g.box(2, 0, 2, 2, 8, 2, HEDGE); [g.set(2 + round(cos(k * .9) * (1.9 - k * .1)), k * .55, 2 + round(sin(k * .9) * (1.9 - k * .1)), HEDGE) for k in range(15)]; g.cyl(2, 0, 2, 2, 1, HEDGE)
@prefab('white_bench', (3, 2, 2))
def white_bench(g): g.set(0, 0, 0, 'founders_bench[facing=south]'); g.set(1, 0, 0, 'founders_bench[facing=south]')
@prefab('white_boulder', (6, 4, 6))
def white_boulder(g): g.sphere(3, 0, 3, 2.4, ROCK, squash=.8); g.sphere(1, 0, 4, 1.3, ROCK)
@prefab('leaning_column', (7, 10, 5))
def leaning_column(g): g.box(0, 0, 1, 2, 0, 3, CB); g.line((1, 1, 2), (4, 8, 2), M, .6); g.set(5, 9, 2, f'{M}_stairs[facing=west,half=top]'); g.set(5, 0, 3, f'{M}_slab[type=bottom]')
@prefab('hanging_rock', (9, 16, 9))
def hanging_rock(g): rockball(g, 4, 13, 4, 3, 6, top=LAWN, seed=2); g.set(4, 14, 4, 'everwell_rose'); g.set(3, 14, 5, 'short_grass'); g.set(7, 5, 2, 'hanging_stone'); g.set(1, 8, 6, 'hanging_stone')
@prefab('loose_steps', (4, 9, 13))
def loose_steps(g): [g.box(0, k, 12 - k * 3 // 2, 2, k, 12 - k * 3 // 2, 'loose_stone' if k % 3 else 'hanging_stone') for k in range(8)]
@prefab('thank_you_statue', (5, 9, 5))
def thank_you_statue(g):
    g.box(1, 0, 1, 3, 1, 3, CB); g.box(2, 2, 2, 2, 5, 2, M); g.box(1, 4, 2, 3, 5, 2, M); g.set(2, 6, 2, 'smooth_quartz'); g.set(1, 6, 2, f'{M}_wall'); g.set(1, 7, 2, f'{M}_wall'); g.set(2, 2, 3, f'{M}_stairs[facing=north]'); g.set(4, 0, 3, 'everwell_rose')
@prefab('birdbath', (3, 3, 3))
def birdbath(g): g.box(1, 0, 1, 1, 0, 1, f'{M}_wall'); g.box(0, 1, 0, 2, 1, 2, f'{M}_slab[type=top]'); g.set(1, 1, 1, 'water_cauldron[level=3]')
@prefab('standing_shower', (11, 12, 11))
def standing_shower(g):
    """A shower that never came down."""
    for _ in range(46): x, z = g.rng.integers(0, 11, 2); g.set(x, 3 + g.rng.integers(0, 9), z, 'light_blue_stained_glass_pane')
@prefab('rim_rail', (11, 3, 2))
def rim_rail(g): [g.set(x, 0, 0, f'{M}_wall') for x in range(11) if x not in (4, 7)]; [g.set(x, 1, 0, f'{M}_slab[type=bottom]') for x in (0, 1, 2, 9, 10)]
@prefab('orchard_ladder', (3, 6, 3))
def orchard_ladder(g): g.box(1, 0, 0, 1, 4, 0, 'birch_log[axis=y]'); g.ladder(1, 0, 1, 5, 'south'); g.set(2, 0, 1, 'composter')
@prefab('paper_crack', (9, 3, 9))
def paper_crack(g): [g.set(x, 0, 4 + round(g.noise(x, 3, 3) * 3) + j, CRACK) for x in range(9) for j in (0, 1)]; g.set(6, 1, 4, 'stone_gap'); g.set(2, 2, 5, 'stone_gap')


site('everwell', 'Everwell', 0, pad=26, icon='city', hint='A golden city on a cloud. The locals say that it rests on eight carved pillars.', safe=True, known=True)
site('stopped_banquet', 'The Stopped Banquet', 330, 78, icon='table', hint='Somebody has been about to say something for a very long time.')
site('house_of_audit', 'The House of Audit', 520, 135, icon='book', hint='Where roads are closed, on paper.')
site('gilded_house', 'The Gilded House', 560, 188, icon='house', hint='Every crack in it was filled with gold.')
site('quiet_quarter', 'The Quiet Quarter', 430, 232, icon='house', hint='Ramps, wide doors, and people who should have died.', safe=True)
site('garden_fives', 'The Garden Fives', 640, 285, icon='garden', hint='Five pillars around a tired garden.')
site('the_view', 'The View', 1000, 0, icon='gate', hint='A gap in the balustrade. The best view there is.')
repeat('warm_chimney', every=11, chance=.75)
repeat('hanging_hearth', every=9, chance=.8, zones=['rim', 'loose_acre'])
repeat('stopped_picnic', every=9, chance=.6)
repeat('lamb_fold', every=13, chance=.55, zones=['lawns', 'orchards'])
repeat('gatehouse', every=16, chance=.6)
repeat('gilded_chapel', every=17, chance=.6)
repeat('loose_stair', every=14, chance=.6, zones=['loose_acre', 'rim', 'lawns'])
repeat('dogs_yard', every=18, chance=.6, zones=['lawns', 'orchards'])
repeat('gilders_cellar', every=18, chance=.6)
repeat('cloud_house', every=16, chance=.6)
repeat('last_dance', every=17, chance=.6)
repeat('one_grave', every=15, chance=.6, zones=['lawns', 'orchards'])
repeat('endless_fall', every=16, chance=.6)
