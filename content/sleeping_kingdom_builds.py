"""Every building of Eider, drawn twice: once awake (dusk, holes, beds) and once dreamed (butter, whole, guests)."""
import importlib.util
from math import atan2, ceil, copysign, cos, floor, hypot, pi, sin, sqrt
from types import SimpleNamespace

import numpy as np
from grid import DIRS, OPP, value_noise
from wk import *
from wk import ROOT

AWAKE = SimpleNamespace(dream=False, wall=mix(('ticking_plaster', 5), ('whitewashed_board', 1)), plain='ticking_plaster', stone=mix(('stone_bricks', 5), ('andesite', 2), ('chalkstone', 2), ('mossy_cobblestone', 1)), base='cobblestone', brick='lavender_brick', roof='nightcap_tile',
                        floor='whitewashed_board', frame='dustwood', wood='spruce', quilt='night_quilt', turf='quilted_turf', hedge='seam_hedge', way=mix(('gravel', 3), ('coarse_dirt', 2), ('cobblestone', 2)), cloth='sheet', plants=('lavender', 'nettle', 'short_grass', 'fern'), dye='blue')
DREAM = SimpleNamespace(dream=True, wall='butter_plaster', plain='butter_plaster', stone=mix(('lavender_brick', 6), ('candlewax_stone', 1)), base='lavender_brick', brick='candlewax_stone', roof='tearose_tile',
                        floor='birch_planks', frame='stripped_cherry_log', wood='cherry', quilt='tea_quilt', turf='sewn_lawn', hedge='dream_hedge', way=mix(('smooth_sandstone', 3), ('candlewax_stone', 1)), cloth='white_wool', plants=('dream_poppy', 'pink_tulip', 'lavender', 'oxeye_daisy', 'allium'), dye='pink')


DRESS = {}
LAID = ('morning_', 'lull_keep', 'lull_free', 'lull_share', 'way_', 'gate_open', 'mill_flood', 'maze_wild', 'viaduct_down')  # drawn over another build, whose ceilings they do not see


BULBS = ('nightlight', 'lantern', 'lantern[hanging=true]')
MEANT = [('pine', None, 'table:spruce_slab', 'the first steps of the stair around the trunk'), ('mill_flood', None, 'loose:low_bed', 'the flood has lifted a bed'),
         ('nightgate_dream', None, 'hangs:chain', 'the rope of the balloon runs down in a slant'), ('pillow_house_dream', None, 'hangs:chain', 'ropes that lead from post to post over a corner'),
         ('*', None, 'loose:nightlight', 'stars under the canopy and in the sky'), ('*', None, 'loose:cloudstuff', 'small clouds'), ('kings_bed_dream', None, 'loose:moonrock', 'crumbs of the moon he dreams of'), ('star_on_string', None, 'loose:moonrock', 'a star'),
         ('kings_bed', None, 'hangs:chain', 'garlands that run diagonally, their links meet at the corners'),
         ('kings_bed_dream', None, 'hangs:chain', 'garlands that run diagonally, their links meet at the corners'),
         ('morning_keep', None, 'hangs:chain', 'garlands that run diagonally, their links meet at the corners'),
         ('morning_free', None, 'hangs:chain', 'garlands that run diagonally, their links meet at the corners'),
         ('morning_share', None, 'hangs:chain', 'garlands that run diagonally, their links meet at the corners'),
         ('lull_keep', None, 'hangs:chain', 'garlands that run diagonally, their links meet at the corners'),
         ('lull_free', None, 'hangs:chain', 'garlands that run diagonally, their links meet at the corners'),
         ('lull_share', None, 'hangs:chain', 'garlands that run diagonally, their links meet at the corners')]


def mend(g, laid, low):
    """Last pass over every build: ropes run along their line, lamps reach their ceiling, table tops get ends to stand on, nothing lies on air. low: the ground's own height."""
    a, (W, H, L) = g.a, g.a.shape; kinds = lambda test: np.isin(a, [i for i, n in enumerate(g.names, 1) if test(n)]); at = lambda test: [tuple(int(v) for v in c) for c in np.argwhere(kinds(test))]
    name = lambda x, y, z: (g.get(x, y, z) or '') if 0 <= x < W and 0 <= y < H and 0 <= z < L else ''; string = lambda *c: name(*c).startswith('chain') or name(*c) in BULBS
    firm = lambda *c: name(*c) not in ('', 'air') and not any(k in name(*c) for k in ('chain', 'light[', 'lantern', 'carpet', 'water', 'vine')); plain = ('chain', 'chain[axis=y]'); flat = ((1, 0), (-1, 0), (0, 1), (0, -1)); beside = lambda x, y, z: [d for d in flat for q in (0, 1, -1) if string(x + d[0], y + q, z + d[1])]
    line = [c for c in at(lambda n: n in plain) if beside(*c) and not any(name(c[0], c[1] + q, c[2]).startswith('chain') or firm(c[0], c[1] + q, c[2]) for q in (1, -1))]
    for x, y, z in line: g.set(x, y, z, f'chain[axis={"x" if beside(x, y, z)[0][0] else "z"}]')
    for x, y, z in line:
        for dx, dz in flat:
            if string(x + dx, y, z + dz): continue
            if string(x + dx, y - 1, z + dz) and not string(x, y - 1, z): g.soft(x + dx, y, z + dz, 'chain')
            elif string(x + dx, y + 1, z + dz) and not string(x, y + 1, z): g.soft(x, y + 1, z, 'chain')
    def post(x, y, z):
        """A lamp with nothing above it stands on a fence, except in front of a door."""
        down = next((k for k in range(1, 5) if firm(x, y - k, z) or y - k <= low and g.get(x, y - k, z) is None), 0); door = any('door' in name(x + i, y - down + 1, z + k) for i in range(-2, 3) for k in range(-2, 3))
        g.set(x, y, z, 'lantern' if down and (down == 1 or not door) else 'air')
        if not door: [g.set(x, y - k, z, 'spruce_fence') for k in range(1, down)]
    if not laid:
        for x, y, z in at(lambda n: n in plain or n.startswith('lantern')):
            hung = 'hanging=true' in name(x, y, z) or name(x, y, z) in plain; up = y + 1
            if (x, y, z) in line or (x, y, z) in g.__dict__.get('cords', ()) or not g.free(x, up if hung else y - 1, z) or name(x, y, z) in plain and beside(x, y, z) or not hung and (y - 1 <= low and g.get(x, y - 1, z) is None or not g.free(x, up, z)): continue
            while up < min(H, y + 14) and g.free(x, up, z) and not (up <= low and g.get(x, up, z) is None): up += 1
            if up < H and (firm(x, up, z) or up <= low): [g.set(x, k, z, 'chain') for k in range(y + 1, up)]; 'lantern' in name(x, y, z) and g.set(x, y, z, 'lantern[hanging=true]')
            elif name(x, y, z) in plain:
                # No ceiling at all: the chain goes, and the lamp on it stands on a post.
                while name(x, y, z) in plain: g.set(x, y, z, 'air'); y -= 1
                if 'lantern' in name(x, y, z): post(x, y, z)
            elif g.get(x, y, z): post(x, y, z)
        for x, y, z in at(lambda n: n in ('gravel', 'sand')):
            if y and (name(x, y - 1, z) == 'air' or g.get(x, y - 1, z) is None and y - 1 > low): g.set(x, y, z, 'cobblestone')
        for x, y, z in at(lambda n: n.startswith(('flower_pot', 'potted_', 'cake')) or n.endswith('_carpet')):
            if y - 1 > low and g.free(x, y - 1, z): g.set(x, y, z, 'air')
        lone = lambda x, y, z: y > low + 1 and (a[max(0, x - 1):x + 2, max(0, y - 1):y + 2, max(0, z - 1):z + 2] > 1).sum() < 3
        for c in [c for c in at(lambda n: any(k in n for k in ('_leaves', '_hedge', '_stairs', '_slab', '_log', '_fence', '_glass', 'copper'))) if lone(*c)]:
            if all(lone(*q) for q in np.ndindex(3, 3, 3) for q in [tuple(int(c[t] + q[t] - 1) for t in range(3))] if name(*q) not in ('', 'air')): g.set(*c, 'air')
    from scipy import ndimage
    tops = kinds(lambda n: n.endswith('_slab[type=top]')); under = np.zeros_like(tops); under[:, 1:] = (a[:, :-1] > 0) & ~kinds(lambda n: n in ('air', 'water') or n.startswith('light['))[:, :-1]; over = np.ones_like(tops); over[:, :-1] = ~kinds(lambda n: not n.startswith(('air', 'light[', 'potted', 'lantern', 'cake')) and 'candle' not in n and 'carpet' not in n)[:, 1:]
    lab, n = ndimage.label(tops & under & over)
    for k, box in enumerate(ndimage.find_objects(lab), 1):
        c = np.argwhere(lab[box] == k) + [b.start for b in box]
        if len(c) > 40: continue
        ax = 0 if np.ptp(c[:, 0]) >= np.ptp(c[:, 2]) else 2; lo, hi = c[:, ax].min(), c[:, ax].max()
        for q in c[(c[:, ax] == lo) | (c[:, ax] == hi)]: g.set(*q, g.get(*q).replace('_slab[type=top]', f'_stairs[facing={(("west", "east"), ("north", "south"))[ax // 2][int(q[ax] == hi)]},half=top]'))


def mended(kind):
    def made(id, *size, **k):
        def deco(f):
            low = (size[2] if len(size) > 2 else k.get('base')) or (0, 0, 0)
            def whole(g): f(g); mend(g, id.startswith(LAID), low[1])
            kind(id, *size, **k)(whole); return f
        return deco
    return made


build, prefab = mended(build), mended(prefab)


def fairy(g, a, b, sag=6, step=4, bulb='nightlight', cord='chain'):
    """A string of lights that hangs between two points."""
    n = int(max(abs(b[i] - a[i]) for i in (0, 2))) or 1
    cords = g.__dict__.setdefault('cords', set()); last = None
    for i in range(n + 1):
        t = i / n; x, y, z = (a[k] + (b[k] - a[k]) * t for k in range(3)); x, y, z = round(x), round(y - sag * 4 * t * (1 - t)), round(z)
        for h in range(min(y, last or y), max(y, last or y) + 1): g.soft(x, h, z, bulb if h == y and i % step == step // 2 else cord); cords.add((x, h, z))   # where it is steep, down to the last link
        last = y


def street_lamps(g, p, step):
    """Small lamps on lawns and paths, clear of everything that has a mark."""
    kinds = lambda words, *but: [i + 1 for i, n in enumerate(g.names) if any(k in n for k in words) and not any(k in n for k in but)]
    soft = kinds(('grass', 'fern', 'lavender', 'nettle', 'poppy', 'daisy', 'tulip', 'allium', 'dandelion', 'lily', 'bush'), 'block', 'brick'); ground = kinds(('turf', 'lawn', 'litter', 'gravel', 'dirt', 'cobblestone', 'sandstone', 'candlewax_stone'), 'wall', 'slab', 'stairs')
    solid = (g.a > 1) & ~np.isin(g.a, soft); w, h, l = solid.shape; top = np.where(solid.any(1), h - 1 - solid[:, ::-1].argmax(1), -1)
    for i, x in enumerate(range(4, w - 3, step)):
        for z in range(4 + i % 2 * (step // 2), l - 3, step):
            y = int(top[x, z])
            if y < 0 or y > h - 8 or g.a[x, y, z] not in ground or (top[x - 1:x + 2, z - 1:z + 2] != y).any() or any(abs(m['p'][0] - x) < 3 and abs(m['p'][2] - z) < 3 for m in g.marks): continue
            g.box(x, y + 1, z, x, y + 3, z, f'{p.wood}_fence'); g.set(x, y + 4, z, 'nightlight')


def dress(id):
    """One big idea on top of an older place, drawn last and in both layers."""
    def deco(f): DRESS[id] = f; return f
    return deco


def two(id, size, base=None, front='south', points=()):
    """One drawing, two buildings: <id> and <id>_dream. points: marks of the dream that the awake one repeats, because only awake points can be looked up."""
    def deco(f):
        def whole(g, p): f(g, p); id in DRESS and DRESS[id](g, p)
        def awake(g):
            whole(g, AWAKE)
            if points: ghost = type(g)(size, base or (size[0] // 2, 0, size[2] // 2)); ghost.mark = lambda name, *at, **k: name in points and g.mark(name, *at); f(ghost, DREAM)
        build(id, size, front, base)(awake); build(id + '_dream', size, front, base)(lambda g: whole(g, DREAM)); return f
    return deco


def slipper(g, n, x, y, z): g.mark(f'point:sleeping_kingdom:odd_slippers:{n}', x, y, z)


def sleeper(g, x, y, z, f='north', kind=None):
    """Headboard towards f, head cell at (x, y, z)."""
    kind = kind or ('sleeper_a' if g.rng.random() < .55 else 'sleeper_b'); d = DIRS[f]
    g.set(x, y, z, f'{kind}_head[facing={f}]'); g.set(x - d[0], y, z - d[1], f'{kind}_foot[facing={f}]')


def ruin(g, p, x0, y0, z0, x1, y1, z1, amount=.4, seed=0):
    """Two hundred years of weather. Only outside the dream."""
    if not p.dream: g.where(x0, y0, z0, x1, y1, z1, lambda X, Y, Z: value_noise(X + Y * .9, Z - Y * .6, 4, seed + 3) < amount * 2 - 1.1, 'air')


def cot(g, p, x0, y, z0, x1, z1, h, door, holes=0, seed=0, furnish=True):
    g.house(x0, y, z0, x1, z1, h, p.plain, p.frame, p.roof, p.base, p.floor, door, wood=p.wood, furnish=furnish, smoke=p.dream or not holes)
    if holes: ruin(g, p, x0 - 1, y + h + 2, z0 - 1, x1 + 1, y + h + 14, z1 + 1, holes, seed)


def canvas(g, p, x0, y, z0, x1, z1, h=4):
    """Cloth on posts, higher in the middle."""
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, y, z, x, y + h, z, p.frame + '[axis=y]')
    c = (z0 + z1) / 2; w = (z1 - z0) / 2 + .5
    g.where(x0 - 1, y + h, z0 - 1, x1 + 1, y + h + 3, z1 + 1, lambda X, Y, Z: Y - y - h == np.round(2 * np.maximum(0, 1 - abs(Z - c) / w)), p.quilt if p.dream else 'sheet')
    for x in range(x0 + 2, x1, 5): g.set(x, y + h + 1, round(c), 'chain'); g.set(x, y + h, round(c), 'lantern[hanging=true]')


def tea(g, p, x, y, z, w=4):
    """A table laid for a very long afternoon, or what is left of one."""
    if p.dream:
        g.box(x, y, z, x + w - 1, y, z + 1, 'cherry_slab[type=top]'); g.rug(x, y + 1, z, x + w - 1, z + 1, 'white')
        for i in range(w): g.chair(x + i, y, z - 1, 'south', 'cherry'); g.chair(x + i, y, z + 2, 'north', 'cherry')
        for i in range(0, w, 2): g.set(x + i, y + 1, z, ('cake', 'candle[candles=3,lit=true]', 'potted_pink_tulip')[(x + i) // 2 % 3]); g.set(x + i + 1, y + 1, z + 1, ('flower_pot', 'cake')[(x + i) % 2])
    else: g.box(x, y, z, x + w - 1, y, z + 1, 'spruce_slab[type=top]'); g.set(x, y + 1, z, 'candle[candles=2,lit=true]'); g.chair(x + 1, y, z - 1, 'south', 'spruce'); g.chair(x + w - 1, y, z + 2, 'north', 'spruce')


def ward(g, p, x, y, z, n, step=3, f='north', roof=True):
    """A row of beds under cloth. In the dream: a row of guests' tables."""
    roof and canvas(g, p, x - 2, y, z - 2, x + (n - 1) * step + 2, z + 3)
    if p.dream: [tea(g, p, x + i * 5, y, z, 4) for i in range(max(1, (n * step) // 5))]
    else:
        for i in range(n): sleeper(g, x + i * step, y, z if f == 'north' else z + 1, f)


def hang(g, p, a, b, y, z, axis='x'):
    """A line with sheets on it, between two posts."""
    for c in (a, b): X, Z = (c, z) if axis == 'x' else (z, c); g.box(X, y, Z, X, y + 4, Z, p.frame + '[axis=y]')
    for c in range(a + 1, b):
        X, Z = (c, z) if axis == 'x' else (z, c); g.set(X, y + 4, Z, f'chain[axis={axis}]')
        if (c - a) % 5 not in (0,): g.box(X, y + 3 - (c - a) // 5 % 2, Z, X, y + 3, Z, 'sheet' if not p.dream or c % 2 else 'pink_wool')


def peg(g, x, y, z, base=None): base and g.set(x, y - 1, z, base); g.set(x, y, z, 'thread_peg')


# --- arrival ----------------------------------------------------------------------------------------------------------
@two('nightgate', (68, 86, 66), (33, 10, 33))
def nightgate(g, p):
    G = 10; Y = G + 1
    g.where(15, G, 21, 60, G, 62, lambda X, _, Z: value_noise(X, Z, 7, 4) > -.55, p.way); g.where(15, G, 21, 60, G, 62, lambda X, _, Z: value_noise(X, Z, 7, 4) <= -.55, p.turf)
    # the ditch, and what crosses it
    g.box(8, G - 4, 2, 12, G + 4, 63, 'air'); g.box(7, G - 5, 2, 13, G - 4, 63, 'mud' if not p.dream else p.stone); g.box(8, G - 3, 2, 12, G - 2, 63, 'water')
    for x in (7, 13): g.box(x, G - 4, 2, x, G - 1, 63, p.stone); g.box(x, G, 2, x, G, 63, p.base)
    g.box(6, G, 30, 7, G, 36, p.base); g.box(13, G, 30, 14, G, 36, p.base)
    for x in (6, 14):
        for z in (31, 35): g.set(x, Y, z, p.base + '_wall' if not p.dream else 'lavender_brick_wall'); g.set(x, Y + 1, z, 'lantern')
    if p.dream: g.box(8, G, 32, 12, G, 34, 'hearsay'); g.mark('point:far_side', 4, Y, 33)
    else: g.mark('point:far_side', 4, Y, 33); g.mark('point:footbridge', 14, Y, 33); g.mark('point:guests_spot', 24, Y, 37); g.mark('sign:The bridge is a manner of speaking. Mind the ditch.', 14, Y + 1, 30)
    g.box(1, G, 31, 6, G, 35, p.way); g.tree(3, Y, 27, 'oak' if not p.dream else 'cherry', 7); g.set(3, Y, 38, 'barrel[facing=up]'); g.set(4, Y, 38, 'spruce_stairs[facing=south]'); slipper(g, 13 if p.dream else 1, 3, Y, 41)
    # the house: kitchen, stove, one spare bed
    cot(g, p, 17, G, 6, 35, 19, 5, 'south', furnish=False); g.box(18, Y, 7, 34, Y + 4, 18, 'air')
    g.stove(20, Y, 7, 'south', 'bricks', 6); g.shelf(25, Y, 7, 3, 3, 'south'); g.box(21, Y, 12, 29, Y, 13, f'{p.wood}_slab[type=top]')
    for x in range(21, 30, 2): g.chair(x, Y, 11, 'south', p.wood); g.chair(x + 1 if x < 29 else x, Y, 14, 'north', p.wood); g.set(x, Y + 1, 12, ('candle[candles=3,lit=true]', 'flower_pot', 'cake')[x % 3])
    g.rug(20, Y, 16, 30, 17, 'blue'); g.bed(33, Y, 8, 'south', 'light_blue', side=False); g.set(32, Y, 8, 'bedside_table[facing=south]'); g.set(33, Y, 14, 'loom[facing=west]'); g.set(33, Y, 15, 'chest[facing=west]'); g.set(33, Y, 16, 'barrel[facing=up]')
    for x in (20, 26, 32): g.hanging_lamp(x, Y + 4, 13, 1)
    g.set(18, Y, 17, 'mantel_clock[facing=east]'); g.set(18, Y - 0, 16, 'barrel[facing=up]')
    # tower with the lit window
    g.tower(47, G, 13, 5, 18, p.brick if p.dream else 'stone_bricks', p.roof, 'cone', 6, door='south'); g.set(47, G + 22, 13, 'nightlight'); g.set(47, G + 21, 13, 'chain')
    # gate arch to the workshop
    g.box(36, G, 11, 41, G + 9, 15, p.stone); g.arch(39, Y, 15, 3, 6, p.brick, 'south', 5); g.box(35, G + 10, 10, 42, G + 10, 16, p.brick); g.battlement(36, G + 11, 11, 41, 15, p.base)
    # yard wall, open to the south and to the bridge
    for q in (((15, Y, 21), (15, Y, 61)), ((15, Y, 61), (61, Y, 61)), ((61, Y, 61), (61, Y, 16)), ((52, Y, 14), (61, Y, 14)), ((61, Y, 14), (61, Y, 16))): g.railing(q, f'{p.wood}_fence', p.frame + '[axis=y]', 6)
    g.box(30, Y, 61, 36, Y + 2, 61, 'air'); g.box(15, Y, 32, 15, Y + 2, 34, 'air')
    for x in (29, 37): g.box(x, Y, 61, x, Y + 4, 61, p.frame + '[axis=y]')
    g.box(29, Y + 5, 61, 37, Y + 5, 61, p.frame + '[axis=x]'); g.box(32, Y + 3, 61, 34, Y + 4, 61, p.quilt)
    # the Mark, where travellers arrive
    g.disc(33, G, 41, 3, p.brick); g.set(33, G, 41, 'nightlight'); g.mark('spawn', 33, Y, 41)
    for z in (46, 50, 54, 58):
        for x, f in ((29, 'west'), (37, 'east')):
            if p.dream: g.table(x, Y, z, 1, 1, 'cherry')
            else: sleeper(g, x, Y, z, f); g.set(x, Y, z - 1, 'standing_candle' if z % 4 else 'bedside_table[facing=south]')
    for z in (27, 38, 49): ward(g, p, 44, Y, z, 5)
    # Nothing stands between the Mark and the King's Bed.
    ward(g, p, 20, Y, 52, 4, roof=False); g.lamp_post(27, G, 30, 5, f'{p.wood}_fence', 'lantern'); g.lamp_post(40, G, 50, 5, f'{p.wood}_fence', 'lantern', 'west'); hang(g, p, 18, 27, Y, 45)
    g.garden(17, G, 47, 28, 49, p.plants, p.turf); g.set(22, Y, 24, 'loom[facing=south]'); g.crates(18, Y, 24, 4); g.bed(41, Y, 21, 'south', 'light_blue', side=False); g.mark('point:spare_bed', 41, Y, 23) if not p.dream else None
    for i, (x, z) in enumerate(((22, 15), (25, 15), (28, 15), (24, 10), (29, 10))): g.mark(f'point:kitchen_{i + 1}', x, Y, z) if not p.dream else None
    if p.dream:
        for m, x, z in (('npc:augusta', 30, 31), ('mob:guest:3', 24, 37), ('mob:guest:2', 38, 33), ('npc:duke_nothing', 22, 41), ('mob:house_cat', 38, 46), ('mob:eider:3', 19, 34)): g.mark(m, x, Y, z)
        # the room at a hundred Comfort. Nobody walks in: you are seated there.
        g.hollow(50, 1, 2, 60, 8, 12, 'butter_plaster', floor='birch_planks', roof='white_wool'); g.box(50, G - 1, 2, 60, G - 1, 12, 'dirt'); g.rug(52, 2, 4, 58, 10, 'pink', 'yellow'); g.chair(55, 2, 8, 'north', 'cherry')
        for x, z in ((51, 3), (59, 3), (51, 11), (59, 11)): g.set(x, 7, z, 'lantern[hanging=true]')
        g.window(55, 4, 2, 3, 3, 'north', 'yellow_stained_glass', 'white_wool', sill=False); g.set(55, 2, 6, 'cherry_slab[type=top]'); g.set(55, 3, 6, 'cake')
        for i, (x, z, f) in enumerate(((52, 3, 'south'), (58, 3, 'south'), (51, 6, 'east'), (59, 6, 'west'), (59, 9, 'west'))): g.set(x, 2, z, 'barrel[facing=up]'); g.set(x, 3, z, ('mantel_clock', 'china_vase', 'portrait')[i % 3] + f'[facing={f}]')
    else:
        g.mark('gate:workshop', 39, Y, 13)
        for m, x, z in (('npc:mabel', 31, 33), ('npc:barnaby', 23, 26), ('npc:tibby', 47, 21), ('npc:crane', 55, 34), ('mob:bolster_hound', 37, 38), ('chest:nightstand', 34, 17), ('mob:house_cat', 28, 23), ('point:breakfast_table', 33, 53)): g.mark(m, x, Y, z)
        g.mark('sign:Bed 41. Soaked again.', 44, Y + 1, 26); g.set(45, Y, 30, 'water_cauldron[level=3]')


DAY = {'nightcap_tile': 'tearose_tile', 'ticking_plaster': 'butter_plaster', 'whitewashed_board': 'butter_plaster', 'quilted_turf': 'sewn_lawn', 'seam_hedge': 'dream_hedge', 'night_quilt': 'tea_quilt', 'nettle': 'oxeye_daisy', 'gravel': 'sewn_lawn', 'coarse_dirt': 'sewn_lawn'}
FLAGS, LAMPS = ('yellow_wool', 'pink_wool', 'white_wool', 'light_blue_wool'), ('nightlight',)


def again(g, f, base):
    """The awake drawing once more, to look things up in."""
    ghost = type(g)(tuple(g.size), base); ghost.mark = lambda *a, **k: None; f(ghost, AWAKE); return ghost


def sunny(g, ghost, x0):
    """East of x0 everything turns from dusk to butter and green."""
    side = np.arange(g.size[0])[:, None, None] > x0
    for i, name in enumerate(list(ghost.names), 1):
        id, k, st = name.partition('[')
        for old, new in DAY.items():
            if id == old or id.startswith(old + '_') and id[len(old):] in ('_stairs', '_slab', '_wall'):
                at = (ghost.a == i) & side
                if at.any(): g.a[at] = g.id(new + id[len(old):] + k + st)


def festoon(g, a, b, things, every=3, sag=2):
    """A line between two high points with something bright hanging from it."""
    n = int(max(abs(b[0] - a[0]), abs(b[2] - a[2]))); along = 'x' if abs(b[0] - a[0]) >= abs(b[2] - a[2]) else 'z'
    for i in range(n + 1):
        t = i / n; x, z = round(a[0] + (b[0] - a[0]) * t), round(a[2] + (b[2] - a[2]) * t); y = round(a[1] + (b[1] - a[1]) * t - sag * 4 * t * (1 - t)); g.set(x, y, z, f'chain[axis={along}]')
        if i % every == every // 2: g.set(x, y - 1, z, things[i // every % len(things)])


def pole(g, x, y, z, h, top='nightlight'): g.box(x, y, z, x, y + h, z, 'dustwood[axis=y]'); g.set(x, y + h + 1, z, top)


def meadow(g, ghost, x0, y, z0, x1, z1, flowers=('dream_poppy', 'oxeye_daisy', 'pink_tulip', 'dandelion')):
    """Flowers wherever nothing stands on the lawn."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if ghost.free(x, y, z) and (ghost.get(x, y - 1, z) or '') in ('gravel', 'coarse_dirt', 'quilted_turf') and abs(x - 33) > 3 and g.rng.random() < .34: g.set(x, y, z, flowers[int(g.rng.random() * len(flowers))])


def yard(g, west, east):
    """Eight tall poles round the Nightgate, and lines between them."""
    top = 22
    for x, z in ((16, 22), (38, 23), (60, 22), (16, 41), (60, 41), (16, 60), (38, 60), (60, 60)): pole(g, x, 11, z, 11)
    for a, b in (((16, 22), (38, 23)), ((16, 41), (38, 41)), ((16, 60), (38, 60)), ((16, 22), (16, 60)), ((16, 22), (38, 41)), ((38, 41), (16, 60))): festoon(g, (a[0], top, a[1]), (b[0], top, b[1]), west)
    for a, b in (((38, 23), (60, 22)), ((38, 41), (60, 41)), ((38, 60), (60, 60)), ((60, 22), (60, 60)), ((60, 22), (38, 41)), ((38, 41), (60, 60)), ((38, 23), (38, 60))): festoon(g, (a[0], top, a[1]), (b[0], top, b[1]), east)


@build('morning_free', (68, 40, 66), 'south', (33, 10, 33))
def morning_free(g):
    """Everybody up: the canvas is off, one long table through the yard, flags, flowers and dukes."""
    ghost = again(g, nightgate, (33, 10, 33)); meadow(g, ghost, 16, 11, 22, 60, 60)
    for z in (27, 38, 49): g.box(41, 15, z - 3, 59, 18, z + 4, 'air')
    yard(g, FLAGS, FLAGS)
    for x in (31, 35):
        for z in range(24, 35, 2): g.set(x, 11, z, f'spruce_stairs[facing={"west" if x == 31 else "east"}]')
    g.box(32, 11, 23, 34, 11, 35, 'spruce_slab[type=top]')
    for z in range(23, 36): g.set(33, 12, z, ('cake', 'candle[candles=2,lit=true]', 'flower_pot', 'potted_dandelion', 'cake')[z % 5])
    for x, z in ((19, 36), (40, 55), (57, 34)): g.tree(x, 11, z, 'cherry', 7)
    g.mark('sign:Breakfast. Bring a chair if you have one.', 36, 12, 38)
    for x, z, m in ((28, 30, 'guest:4'), (38, 34, 'guest:4'), (40, 47, 'courtier:3'), (24, 41, 'guest:3'), (33, 57, 'eider:4')): g.mark('mob:' + m, x, 11, z)


@build('morning_keep', (68, 40, 66), 'south', (33, 10, 33))
def morning_keep(g):
    """The night stays, and is looked after: lamps over everything, every bed made, a watch that walks."""
    yard(g, LAMPS, LAMPS)
    for x, z in ((28, 40), (38, 40), (28, 44), (38, 44), (31, 25), (35, 25), (20, 30), (24, 36), (20, 40)): g.set(x, 11, z, 'standing_candle')
    for x in (20, 23, 26): sleeper(g, x, 11, 32)
    for x in (22, 25): sleeper(g, x, 11, 38)
    g.box(30, 11, 61, 36, 13, 61, 'sheet'); g.box(33, 11, 61, 33, 12, 61, 'air'); g.mark('sign:Quiet, please. All 1,140 present.', 35, 12, 38)
    for x, z in ((33, 48), (40, 34), (24, 26)): g.mark('mob:watchman', x, 11, z)
    g.mark('mob:house_cat:2', 30, 11, 30)


@build('morning_share', (68, 40, 66), 'south', (33, 10, 33))
def morning_share(g):
    """East of the lane it is morning, west of it the night shift sleeps. Bells in the middle, and a rota as big as a barn door."""
    ghost = again(g, nightgate, (33, 10, 33)); sunny(g, ghost, 33); meadow(g, ghost, 37, 11, 22, 60, 60); yard(g, LAMPS, FLAGS)
    for z in (27, 49): g.box(41, 15, z - 3, 59, 18, z + 4, 'air')
    g.box(27, 11, 24, 27, 16, 24, 'dustwood[axis=y]'); g.box(35, 11, 24, 35, 16, 24, 'dustwood[axis=y]'); g.box(28, 13, 24, 34, 17, 24, 'whitewashed_board'); g.box(27, 18, 24, 35, 18, 24, 'nightcap_tile_slab[type=bottom]')
    for x in range(28, 35):
        for y in (13, 15, 17): (x + y) % 3 == 0 and g.set(x, y, 25, 'yellow_wall_banner[facing=south]' if (x + y) % 2 else 'blue_wall_banner[facing=south]')
    g.mark('sign:ROTA. Odd beds up at dawn, even beds at dusk. Dukes included. DUKES INCLUDED.', 31, 12, 26)
    for x in (28, 38): g.box(x, 11, 42, x, 19, 42, 'dustwood[axis=y]')
    g.box(27, 20, 42, 39, 20, 42, 'dustwood[axis=x]'); g.box(27, 21, 42, 33, 21, 42, 'night_quilt'); g.box(34, 21, 42, 39, 21, 42, 'tea_quilt')
    for x in (30, 33, 36): g.set(x, 19, 42, 'watch_bell')
    for m, x, z in (('guest:3', 40, 36), ('guest:3', 41, 46), ('watchman', 26, 34), ('watchman', 24, 44)): g.mark('mob:' + m, x, 11, z)


# --- Lull -------------------------------------------------------------------------------------------------------------
@two('lull', (130, 80, 120), (65, 16, 60))
def lull(g, p):
    G = 16; M_, U = G + 4, G + 9; d = p.dream
    g.box(6, G + 1, 6, 123, M_, 77, 'dirt'); g.walls(6, G - 1, 6, 123, M_, 77, p.stone); g.box(7, M_, 7, 122, M_, 76, p.turf); g.box(10, M_ + 1, 8, 119, U, 43, 'dirt'); g.walls(10, M_, 8, 119, U, 43, p.stone); g.box(11, U, 9, 118, U, 42, p.turf)
    way = lambda x0, y, z0, x1, z1: g.where(x0, y, z0, x1, y, z1, lambda X, _, Z: value_noise(X, Z, 3, 8) > -.75, p.way)
    way(60, G, 78, 70, 119); way(8, G, 96, 122, 101); way(8, M_, 62, 122, 70); way(60, M_, 49, 70, 76); way(30, U, 35, 100, 41); way(98, U, 27, 104, 41)
    g.stairs(65, G + 1, 82, 4, p.base, 'north', 11); g.box(60, M_, 78, 70, M_, 78, p.base); g.stairs(65, M_ + 1, 48, 5, p.base, 'north', 11); g.box(60, U, 43, 70, U, 43, p.base)
    for x0, z, x1, y in ((7, 77, 59, M_), (71, 77, 122, M_), (11, 43, 59, U), (71, 43, 118, U)): g.railing(((x0, y + 1, z), (x1, y + 1, z)), f'{p.wood}_fence', p.frame + '[axis=y]', 8)
    # the square
    g.cyl(65, G, 98, 13, 1, p.way); g.fountain(65, G + 1, 98, 4, p.base, 'water', 'nightlight'); g.box(65, G + 5, 98, 65, G + 8, 98, p.brick); g.set(65, G + 9, 98, 'mantel_clock[facing=south]')
    lots = [(10, 84, 22, 93), (27, 85, 39, 93), (88, 84, 100, 93), (12, 104, 24, 113), (30, 104, 41, 113), (86, 104, 98, 113), (104, 104, 117, 113)]
    for i, (x0, z0, x1, z1) in enumerate(lots):
        f = 'south' if z0 < 95 else 'north'; cot(g, p, x0, G, z0, x1, z1, 4 + i % 3, f, .34 + .07 * (i % 3), i); cx = (x0 + x1) // 2; z = z1 + 3 if f == 'south' else z0 - 3
        if d: tea(g, p, cx - 4, G + 1, z, 3) if i % 2 else g.garden(x0, G, z1 + 1 if f == 'south' else z0 - 2, x0 + 3, z1 + 2 if f == 'south' else z0 - 1, p.plants, p.turf)
        else: sleeper(g, cx + 3, G + 1, z, OPP[f]); i % 2 and sleeper(g, cx - 3, G + 1, z, OPP[f]); i % 3 == 0 and sleeper(g, x0 + 3, G + 1, z1 - 2, 'north')
    # the forge, where somebody is dancing
    g.floor(104, G, 82, 118, 94, 'stone_bricks', border=p.base); [g.box(x, G + 1, z, x, G + 6, z, p.frame + '[axis=y]') for x in (104, 118) for z in (82, 94)]; g.hip(104, G + 7, 82, 118, 94, p.roof, .6); ruin(g, p, 103, G + 7, 81, 119, G + 14, 95, .3, 5)
    g.box(108, G + 1, 82, 112, G + 4, 83, 'bricks'); g.set(110, G + 1, 83, 'campfire[lit=true]'); g.set(110, G + 2, 83, 'air'); g.set(106, G + 1, 86, 'anvil[facing=east]'); g.set(115, G + 1, 84, 'water_cauldron[level=3]'); g.crates(116, G + 1, 91, 4); g.set(105, G + 5, 93, 'lantern'); g.hanging_lamp(111, G + 8, 88, 2)
    if not d: g.mark('boss:waltzing_smith', 111, G + 1, 89); g.mark('rematch:waltzing_smith', 105, G + 1, 91)
    # bins
    for x in (43, 46): g.set(x, G + 1, 90, 'bins[facing=south]')
    g.mark('point:bins', 44, G + 1, 92); g.box(42, G, 91, 48, G, 93, p.stone)
    if not d: g.box(43, G, 92, 47, G, 92, 'water'); g.set(48, G + 1, 91, 'mud'); g.mark('sign:Drain. Blocked from the inside.', 49, G + 2, 90)
    # mid level: the Linen Press, a wardrobe three storeys high
    x0, z0, x1, z1 = 44, 52, 55, 59; g.hollow(x0, M_, z0, x1, M_ + 15, z1, p.frame + '[axis=y]', floor=p.floor); g.box(x0 - 1, M_ + 15, z0 - 1, x1 + 1, M_ + 16, z1 + 1, p.brick); g.box(x0, M_ + 17, z0, x1, M_ + 17, z1, p.brick)
    for a, b in ((x0 + 1, x0 + 5), (x0 + 6, x1 - 1)): g.box(a, M_ + 4, z1, b, M_ + 13, z1, p.floor); g.box(a + 1, M_ + 6, z1, b - 1, M_ + 11, z1, p.quilt)
    g.set(x0 + 5, M_ + 8, z1 + 1, 'gold_block'); g.set(x0 + 6, M_ + 8, z1 + 1, 'gold_block'); g.arch(50, M_ + 1, z1, 2, 3, None, 'south', 1, 'flat'); g.box(x0 + 1, M_ + 6, z0 + 1, x1 - 1, M_ + 6, z1 - 1, p.floor); g.ladder(x0 + 1, M_ + 1, z0 + 2, 6, 'south'); g.box(x0 + 1, M_ + 1, z0 + 1, x0 + 1, M_ + 7, z0 + 1, p.floor)
    for y in (M_ + 1, M_ + 7):
        for x in range(x0 + 3, x1, 2): g.box(x, y, z0 + 1, x, y + 2, z0 + 1, ('blue_wool', 'white_wool', 'yellow_wool', 'light_blue_wool')[(x + y) % 4]); g.set(x + 1, y, z0 + 1, 'barrel[facing=south]')
        g.set(x1 - 1, y, z0 + 3, 'loom[facing=west]'); g.set(x1 - 2, y + 4, z0 + 4, 'lantern[hanging=true]'); g.set(x0 + 4, y + 4, z0 + 4, 'lantern[hanging=true]')
    g.mark('chest:linen_press' if not d else 'chest:dream_cache', x1 - 3, M_ + 7, z0 + 3); slipper(g, 14 if d else 2, x0 + 6, M_ + 7, z0 + 5)
    # the lamplighter's tower
    g.tower(80, M_, 55, 4, 17, 'lavender_brick' if d else 'stone_bricks', p.roof, 'cone', 6, door='south'); g.set(80, M_ + 20, 55, 'nightlight'); g.set(80, M_ + 19, 55, 'nightlight')
    # nursery, two houses, the row of beds along the main street
    cot(g, p, 88, M_, 49, 101, 58, 6, 'south', .2, 9, furnish=False)
    for i, x in enumerate((90, 92, 97, 99)): g.set(x, M_ + 1, 50, 'white_bed[facing=north,part=head]'); g.set(x, M_ + 1, 51, 'white_bed[facing=north,part=foot]')
    g.set(94, M_ + 1, 53, 'door_frame[facing=south]'); g.set(94, M_ + 2, 53, 'door_frame[facing=south]'); g.rug(91, M_ + 1, 54, 98, 56, 'yellow' if d else 'light_gray', 'pink' if d else 'gray'); g.set(100, M_ + 1, 55, 'bookshelf'); g.set(100, M_ + 1, 56, 'cherry_stairs[facing=east]')
    g.hanging_lamp(95, M_ + 6, 54, 2); g.mark('point:nursery', 95, M_ + 1, 55); slipper(g, 15 if d else 3, 99, M_ + 1, 53)
    cot(g, p, 12, M_, 50, 24, 59, 5, 'south', .42, 11); cot(g, p, 28, M_, 50, 39, 59, 4, 'south', .3, 12); cot(g, p, 106, M_, 49, 118, 58, 5, 'south', .45, 13)
    for i, x in enumerate(range(14, 120, 9)):
        if 57 < x < 73: continue
        g.lamp_post(x, M_, 73, 4, f'{p.wood}_fence', 'lantern', 'north')
        if d: g.set(x + 4, M_ + 1, 73, 'potted_pink_tulip'); g.set(x + 3, M_ + 1, 73, 'cherry_stairs[facing=south]')
        else: sleeper(g, x + 3, M_ + 1, 73, 'south'); i % 2 and sleeper(g, x + 6, M_ + 1, 73, 'south')
    # the Great Dormitory: a roof like a turned-down blanket
    x0, z0, x1, z1 = 32, 11, 96, 34; F = U; g.box(x0, F, z0, x1, F, z1, p.floor); g.walls(x0, F, z0, x1, F + 2, z1, p.base); g.walls(x0, F + 3, z0, x1, F + 9, z1, p.plain); g.box(x0 + 1, F + 1, z0 + 1, x1 - 1, F + 16, z1 - 1, 'air')
    for x in range(x0, x1 + 1, 8):
        for z in (z0, z1): g.box(x, F + 1, z, x, F + 9, z, p.frame + '[axis=y]')
        g.box(x, F + 10, z0 + 1, x, F + 10, z1 - 1, p.frame + '[axis=z]')
    for x in range(x0 + 4, x1 - 2, 8):
        for z, f in ((z0, 'north'), (z1, 'south')): x == 60 and z == z1 or x == 68 and z == z1 or g.window(x, F + 3, z, 3, 5, f, 'light_blue_stained_glass_pane' if not d else 'yellow_stained_glass_pane', p.brick, style='pointed')
        for z in (17, 28): g.hanging_lamp(x, F + 9, z, 2)
    g.gable(x0, F + 10, z0, x1, z1, p.quilt, 'x', .8, 2, wall=p.plain); g.where(x0 - 2, F + 8, z0 - 3, x0 + 9, F + 24, z1 + 3, lambda X, Y, Z: X < x0 + 9, None)
    g.replace(p.quilt, 'sheet' if not d else 'white_wool', x0 - 2, F + 8, z0 - 3, x0 + 8, F + 24, z1 + 3); [g.replace(f'{p.quilt}_stairs[facing={f}]', 'sheet' if not d else 'white_wool', x0 - 2, F + 8, z0 - 3, x0 + 8, F + 24, z1 + 3) for f in ('north', 'south')]
    g.box(x0 - 3, F + 10, z0 + 3, x0 - 1, F + 17, z1 - 3, 'white_wool'); ruin(g, p, 60, F + 12, z0 - 2, x1 + 2, F + 24, z1 + 2, .32, 21); g.arch(64, F + 1, z1, 5, 6, p.brick, 'south', 1, 'pointed'); g.set(61, F + 4, z1 + 1, 'lantern'); g.set(68, F + 4, z1 + 1, 'lantern')
    if d:
        g.floor(x0 + 1, F, z0 + 1, x1 - 1, z1 - 1, 'birch_planks', checker='smooth_sandstone'); [tea(g, p, x, F + 1, z, 6) for x in (38, 50, 76, 86) for z in (15, 28)]; g.rug(60, F + 1, 14, 68, 32, 'yellow', 'pink')
        for m, x, z in (('mob:guest:4', 56, 22), ('mob:guest:3', 74, 23), ('npc:enoch', 70, 38), ('mob:host', 90, 22)): g.mark(m, x, F + 1, z)
        g.mark('chest:dream_cache', 94, F + 1, 13)
    else:
        n = 0
        for z, f in ((13, 'north'), (18, 'south'), (27, 'north'), (32, 'south')):
            for x in range(36, 94, 3):
                if 59 <= x <= 69: continue
                sleeper(g, x, F + 1, z, f); n += 1
        for i, x in enumerate((59, 61, 63, 65, 67, 69)): sleeper(g, x, F + 1, 13, 'north', 'snorer'); g.mark(f'point:snore_{i + 1}', x, F + 1, 15)
        g.mark('mob:mare', 80, F + 1, 22); g.mark('sign:Bed 1 to 100. Do not run. Do not hum the seventh.', 64, F + 2, 30)
    for x, m in ((34, 'tray_start'), (94, 'tray_end')): g.set(x, F + 1, 22, 'glass_tray[facing=east]'); g.mark(f'point:{m}', x + (1 if x < 60 else -1), F + 1, 23)
    slipper(g, 16 if d else 4, 38, F + 1, 22)
    # the way down to the Under
    g.cyl(103, F, 22, 5, 7, p.stone, t=1); g.cyl(103, F, 22, 4, 1, p.stone); g.cyl(103, F + 1, 22, 4, 6, 'air'); g.spire(103, F + 7, 22, 6, 7, p.roof); g.arch(103, F + 1, 27, 3, 4, None, 'south', 2); g.set(103, F + 5, 22, 'lantern[hanging=true]')
    if d: tea(g, p, 102, F + 1, 21, 3); g.mark('sign:Down? There is no down, dear. Have some cake.', 103, F + 2, 24)
    else:
        g.cyl(103, 4, 22, 4, F - 3, p.stone); g.cyl(103, 5, 22, 3, F - 5, 'air'); g.spiral(103, 5, 22, 3, F - 5, 'stone_bricks'); g.hollow(38, 4, 10, 99, 11, 35, p.stone, floor='chalkstone'); g.box(96, 5, 21, 101, 7, 23, 'air')
        for x in range(44, 98, 9):
            for z in (15, 22, 29): g.box(x, 5, z, x, 10, z, 'stone_bricks'); g.set(x + 1, 8, z, 'lantern') if (x + z) % 2 else g.set(x - 1, 8, z, 'lantern')
        for x in range(52, 96, 5): g.shelf(x, 5, 11, 3, 3, 'south', mix(('white_wool', 3), ('blue_wool', 2), ('barrel[facing=south]', 2))); g.shelf(x, 5, 34, 3, 3, 'north', mix(('white_wool', 3), ('light_blue_wool', 2), ('barrel[facing=north]', 2)))
        for i in range(8): sleeper(g, 56 + 5 * i, 5, 18 if i % 2 else 26, 'north')
        g.set(70, 5, 22, 'complaints_box[facing=south]'); g.mark('point:complaints', 70, 5, 24); g.mark('sign:Complaints. One at a time. 1,140 received.', 70, 6, 23); g.mark('chest:under_shelf', 92, 5, 13); g.mark('chest:under_shelf', 60, 5, 32); g.mark('item:bell_clapper', 40, 5, 33)
        g.mark('boss:under_bed_nine', 44, 5, 23); g.mark('rematch:under_bed_nine', 40, 5, 13); [sleeper(g, 40 + i * 4, 5, 14, 'north', 'rumpled') for i in range(1, 3)]; slipper(g, 5, 97, 5, 30)
    if d:
        for m, x, y, z in (('mob:guest:4', 70, G + 1, 104), ('mob:guest:3', 40, M_ + 1, 66), ('mob:guest:3', 88, M_ + 1, 66), ('mob:eider:3', 62, G + 1, 90), ('mob:house_cat', 50, M_ + 1, 64)): g.mark(m, x, y, z)
        slipper(g, 17, 34, G + 1, 98); g.box(68, G + 1, 86, 74, G + 1, 89, 'cherry_planks'); [g.set(x, G + 2, 87, 'note_block') for x in (69, 71, 73)]; canvas(g, p, 67, G + 1, 85, 75, 90, 6)
    else:
        g.mark('npc:enoch_bed', 76, M_ + 1, 60); g.mark('mob:overtired', 40, M_ + 1, 66); g.mark('mob:crumb', 100, G + 1, 99); g.set(74, M_ + 1, 60, 'bedside_table[facing=south]')
        hang(g, p, 20, 30, G + 1, 99); hang(g, p, 88, 98, G + 1, 99); g.set(57, U + 1, 39, 'watch_bell[facing=south]'); g.set(57, U, 39, 'stone_bricks')


# --- the Old Belfry: a candlestick ---------------------------------------------------------------------------------------
@two('belfry', (46, 78, 46), (23, 2, 23))
def belfry(g, p):
    G, c, T = 2, 23, 38; brick = 'lavender_brick' if p.dream else 'stone_bricks'
    g.disc(c, G, c, 13, p.way); g.cone(c, G + 1, c, 11, 5, p.stone, r2=7); g.tube(c, G + 1, c, 7, T - G - 1, p.stone, t=2)
    for y in (12, 22, 32): g.ring(c, y, c, 8, brick, t=1.4)
    g.cone(c, T - 5, c, 7, 5, p.stone, r2=15, t=3); g.disc(c, T, c, 16, p.floor); g.ring(c, T, c, 16, brick, t=1.5); g.ring(c, T + 1, c, 16, brick, t=1); g.where(c - 16, T + 2, c - 16, c + 16, T + 2, c + 16, lambda X, Y, Z: (abs(np.hypot(X - c, Z - c) - 15.8) < .55) & ((X + Z) % 3 == 0), 'lantern')
    g.cyl(c, G + 1, c, 5, T - G - 1, 'air'); g.disc(c, G, c, 6, 'stone_bricks'); g.spiral(c, G + 1, c, 3, T - G - 1, 'stone_bricks'); g.arch(c, G + 1, c + 10, 3, 4, None, 'south', 7)
    for y in range(8, T - 6, 7):
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): g.box(c + a * 5, y, c + b * 5, c + a * 8, y + 1, c + b * 8, 'air'); g.set(c + a * 5, y + 3, c + b * 5, 'air')
        g.set(c - 4, y, c + 3, 'lantern'); g.set(c - 4, y - 1, c + 3, brick)
    for k in range(8):
        a = k * pi / 4 + pi / 8; x, z = round(c + cos(a) * 14), round(c + sin(a) * 14); g.box(x, T + 1, z, x, T + 15, z, p.frame + '[axis=y]')
    g.ring(c, T + 13, c, 10, p.frame + '[axis=y]', t=1); g.ring(c, T + 16, c, 15, brick, t=2)
    for k in range(7):
        a = k * 2 * pi / 7 - pi / 2; x, z = round(c + cos(a) * 10), round(c + sin(a) * 10); g.set(x, T + 12, z, 'chain'); g.set(x, T + 11, z, 'chain'); g.set(x, T + 10, z, ('dumb_bell' if k == 6 else 'watch_bell') + '[facing=south]'); g.set(x, T + 3, z, 'air')
        g.line((c, T + 13, c), (x, T + 13, z), p.frame + '[axis=x]')
    g.spire(c, T + 17, c, 17, 15, p.roof, 1.5, None); g.sphere(c, T + 34, c, 2, 'nightlight', squash=1.5); g.set(c, T + 38, c, 'lightning_rod'); ruin(g, p, 6, T + 17, 6, 40, T + 31, 40, .28, 4); [g.set(c + a, T + 12, c + b, 'lantern[hanging=true]') for a, b in ((4, 4), (-4, 4), (4, -4), (-4, -4))]
    g.where(c - 4, T + 1, c - 4, c + 4, T + 1, c + 4, lambda X, Y, Z: (np.maximum(abs(X - c), abs(Z - c)) == 4) & (abs(X - c) > 1), f'{p.wood}_fence')
    for y in (1, 2): g.set(c + 13, T + y, c, 'tied_cupboard[facing=west]')
    g.set(c + 12, T + 1, c + 2, 'bedside_table[facing=west]'); g.mark('point:cupboard', c + 11, T + 1, c); g.bed(c - 12, T + 1, c + 3, 'east', 'light_blue', side=False); g.bed(c - 12, T + 1, c - 4, 'east', 'light_blue', side=False)
    if p.dream: g.mark('boss:knocker_up', c, T + 1, c - 9); g.mark('rematch:knocker_up', c + 6, T + 1, c + 11); slipper(g, 18, c - 9, T + 1, c + 9); [g.set(x, G + 1, c + 12, 'potted_pink_tulip') for x in (c - 3, c + 3)]; g.mark('mob:guest:3', c + 9, G + 1, c + 14)
    else: g.mark('point:belfry_top', c - 10, T + 1, c); slipper(g, 6, c - 9, T + 1, c + 9); g.mark('sign:Not yet.', c + 11, T + 2, c + 1); g.mark('chest:nightstand', c + 9, T + 1, c - 8)
    g.mark('point:elias_stool', c + 8, T + 1, c + 4) if not p.dream else None


# --- the Weir Mill ----------------------------------------------------------------------------------------------------------
def channel(g, m, y0, y1): g.where(0, y0, 0, 79, y1, 63, lambda X, Y, Z: abs(Z - 37 - 4 * np.sin(X / 13)) < 6.2 - (y1 - Y) * .25, m)


@two('mill', (80, 60, 64), (40, 10, 32))
def mill(g, p):
    G = 10; d = p.dream; channel(g, 'air', G - 5, G + 6); channel(g, mix(('mud', 3), ('gravel', 2), ('clay', 1)) if not d else 'sand', G - 6, G - 6)
    channel(g, 'water', G - 5, G - 1) if d else g.where(0, G - 5, 0, 79, G - 5, 63, lambda X, Y, Z: (abs(Z - 37 - 4 * np.sin(X / 13)) < 5) & (value_noise(X, Z, 5, 2) > .1), 'water')
    g.where(0, G, 0, 79, G, 63, lambda X, Y, Z: (abs(Z - 37 - 4 * np.sin(X / 13)) >= 6.2) & (abs(Z - 37 - 4 * np.sin(X / 13)) < 9), p.way)
    cot(g, p, 26, G, 10, 48, 26, 8, 'east', .22, 2, furnish=False); g.box(27, G + 5, 11, 47, G + 5, 25, p.floor); g.box(27, G + 1, 11, 47, G + 4, 25, 'air'); g.box(27, G + 6, 11, 47, G + 8, 25, 'air')
    g.stairs(28, G + 1, 24, 5, f'{p.wood}_planks', 'north', 2); g.box(28, G + 5, 20, 29, G + 5, 24, 'air'); g.box(28, G + 5, 19, 29, G + 5, 19, p.floor); g.cyl(39, G + 1, 17, 3, 1, 'smooth_stone'); g.cyl(39, G + 2, 17, 2, 1, 'polished_andesite'); g.box(39, G + 3, 17, 39, G + 4, 17, p.frame + '[axis=y]'); g.crates(45, G + 1, 13, 7); g.crates(31, G + 1, 13, 5)
    for x, y, z in ((33, G + 4, 20), (43, G + 4, 21), (33, G + 9, 15), (43, G + 9, 15)): g.set(x, y, z, 'lantern[hanging=true]')
    # the wheel, turning in no water
    g.ring(37, G + 3, 29, 8, p.frame + '[axis=x]', 1, 'z'); g.ring(37, G + 3, 30, 8, p.frame + '[axis=x]', 1, 'z'); g.ring(37, G + 3, 29, 4, p.frame + '[axis=x]', 1, 'z')
    for k in range(8): a = k * pi / 4; g.line((37, G + 3, 29), (37 + 8 * cos(a), G + 3 + 8 * sin(a), 29), f'{p.wood}_planks'); g.box(37 + 9 * cos(a), G + 3 + 9 * sin(a), 28, 37 + 9 * cos(a), G + 3 + 9 * sin(a), 31, f'{p.wood}_slab[type=bottom]')
    g.box(37, G + 3, 26, 37, G + 3, 31, p.brick)
    # upstairs: two pillows
    b = 'light_blue_bed'; g.set(46, G + 6, 14, 'bedside_table[facing=west]'); g.rug(41, G + 6, 14, 45, 18, 'yellow' if d else 'gray'); g.mark('point:millers_pillow', 44, G + 6, 14); g.mark('point:second_bed', 44, G + 6, 17); g.shelf(36, G + 6, 11, 5, 2, 'south')
    if d:
        tea(g, p, 34, G + 6, 16, 4);
        # HMS Dab: a gunboat four blocks wide
        g.where(50, G - 1, 32, 72, G + 2, 44, lambda X, Y, Z: (d_ := abs(Z - 34.5)) <= 3.2 * np.sqrt(np.maximum(0, 1 - ((X - 61) / 11) ** 2)) + (Y - G) * .4, 'cherry_planks'); g.where(52, G + 1, 32, 70, G + 6, 44, lambda X, Y, Z: abs(Z - 34.5) <= 2.4 * np.sqrt(np.maximum(0, 1 - ((X - 61) / 10) ** 2)), 'air'); g.box(61, G + 1, 34, 61, G + 13, 34, p.frame + '[axis=y]')
        g.box(61, G + 6, 31, 61, G + 11, 38, 'white_wool'); g.box(61, G + 12, 34, 61, G + 13, 36, 'pink_wool'); g.bridge((61, G, 27), (61, G + 1, 31), f'{p.wood}_planks', 3, None); g.mark('npc:cuthbert', 63, G + 1, 28); g.mark('npc:ivy', 52, G + 1, 22); g.mark('boss:commodores_pike', 22, G + 1, 46); g.mark('rematch:commodores_pike', 30, G + 1, 50); g.mark('mob:eider:4', 56, G + 1, 25); g.mark('mob:guest:3', 50, G + 1, 28)
        slipper(g, 19, 57, G + 1, 24); g.garden(52, G, 12, 70, 20, p.plants, p.turf, None); g.set(17, G + 1, 50, 'cherry_stairs[facing=south]')
    else:
        g.mark('point:gunboat', 63, G + 1, 28); g.mark('npc:cuthbert_bed', 46, G + 6, 17); slipper(g, 7, 34, G + 6, 24); g.mark('chest:nightstand', 34, G + 1, 24); g.set(46, G + 6, 20, 'water_cauldron[level=3]'); g.mark('mob:overtired', 60, G + 1, 24)
        # the low field, and the slope the beds have to go up
        g.box(14, G + 1, 4, 24, G + 2, 9, 'dirt'); g.box(13, G + 2, 3, 24, G + 2, 9, p.turf); g.box(13, G + 1, 10, 24, G + 1, 12, p.turf); g.mark('point:uphill', 18, G + 3, 6)
        for i in range(4): sleeper(g, 13 + 3 * i, G + 1, 26, 'north', 'low_bed')
        g.mark('point:low_field', 18, G + 1, 23); g.mark('sign:Sixty beds. Up the bank, please. They squeak.', 23, G + 2, 24)


@build('mill_flood', (80, 40, 64), 'south', (40, 10, 32))
def mill_flood(g):
    """The Dab takes its old bed back."""
    channel(g, 'water', 5, 9); g.where(8, 10, 24, 26, 10, 31, lambda X, Y, Z: value_noise(X, Z, 4, 6) > -.1, 'water'); g.box(46, 16, 17, 46, 16, 18, 'air')
    for x, z in ((52, 36), (66, 33)): g.set(x, 10, z, 'lily_pad')


# --- the Lighthouse Pine --------------------------------------------------------------------------------------------------
@two('pine', (60, 94, 60), (30, 4, 30))
def pine(g, p):
    G, c, T = 4, 30, 66; d = p.dream
    if d:
        g.cone(c, G + 1, c, 7, T - G - 1, 'white_wool', r2=5)
        for k in range(0, T - G - 6, 12): g.where(c - 7, G + 1 + k, c - 7, c + 7, G + 6 + k, c + 7, lambda X, Y, Z: np.hypot(X - c, Z - c) <= 7.3 - 2 * (Y - G) / (T - G), 'tearose_tile')
        g.where(0, G, 0, 59, G, 59, lambda X, _, Z: np.hypot(X - c, Z - c) > 17, 'water'); g.where(0, G - 3, 0, 59, G - 1, 59, lambda X, _, Z: np.hypot(X - c, Z - c) > 18, 'water'); g.disc(c, G, c, 15, p.way); g.ring(c, G, c, 17, 'lavender_brick', t=2)
        for a in (.3, 1.5, 2.9, 4.1, 5.3): x, z = c + cos(a) * 24, c + sin(a) * 24; g.line((c + cos(a) * 16, G, c + sin(a) * 16), (x, G, z), 'cherry_planks', 1); g.box(x, G + 1, z, x, G + 14, z, p.frame + '[axis=y]'); g.box(x, G + 5, z - 3, x, G + 12, z + 3, 'white_wool'); g.set(x, G + 1, z + 1, 'barrel[facing=up]')
        g.box(28, G, 44, 32, G, 59, 'cherry_planks')
    else:
        g.cone(c, G + 1, c, 5, T + 8, 'dustwood[axis=y]', r2=2)
        for k, y in enumerate(range(18, 86, 5)):
            r = (1 - (y - 10) / 84) * 19 + 2; g.where(c - r, y - 2, c - r, c + r, y + 2, c + r, lambda X, Y, Z: ((h := np.hypot(X - c, Z - c)) <= r * (1 - abs(Y - y + .5) * .24) + value_noise(X, Z, 3, k)) & ((h > 9.5) | (Y > T + 9)), 'seam_hedge')
        for a in range(6): b = a * pi / 3; g.line((c, G + 2, c), (c + cos(b) * 10, G, c + sin(b) * 10), 'dustwood[axis=y]', 1)
    # the stair goes round the outside in both layers
    R = 7.6; n = (T - G) * 2; ring_ = sorted((round((atan2(z - c, x - c) - pi / 2) % (2 * pi) / (pi / 21)) % 42, x, z) for x in range(c - 10, c + 11) for z in range(c - 10, c + 11) if 6.5 < hypot(x - c, z - c) < 9.7)
    steps = [(k0 + 42 * m, x, z) for m in range(n // 42 + 1) for k0, x, z in ring_ if k0 + 42 * m <= n]
    for k, x, z in steps: y = G + 1 + k // 2; g.box(x, y + 1, z, x, y + 3, z, 'air'); g.set(x, y, z, f'{p.wood}_slab[type={"top" if k % 2 else "bottom"}]')
    for k in range(0, n, 10): a = k * pi / 21 + pi / 2; x, z = round(c + cos(a) * 10.6), round(c + sin(a) * 10.6); y = G + 1 + k // 2; g.set(x, y, z, p.frame + '[axis=y]'); g.set(x, y + 1, z, 'lantern')
    # the nest
    g.disc(c, T + 1, c, 11, p.floor); g.ring(c, T + 1, c, 11, p.frame + '[axis=x]', t=1.4); g.ring(c, T + 2, c, 11, f'{p.wood}_fence', t=1); g.cyl(c, T + 2, c, 9, 7, 'air')
    [g.set(x, T + 1, z, 'air') for k, x, z in steps if n - 8 < k < n]
    if d: g.tube(c, T + 2, c, 4, 7, 'yellow_stained_glass', 1); g.cyl(c, T + 2, c, 1, 6, 'nightlight'); g.spire(c, T + 9, c, 6, 8, p.roof); g.arch(c, T + 2, c + 5, 3, 4, None, 'south', 3)
    else: g.box(c - 1, T + 2, c - 1, c + 1, T + 9, c + 1, 'dustwood[axis=y]')
    g.set(c + 6, T + 2, c - 3, 'bedside_table[facing=west]'); g.mark('point:percy_table', c + 5, T + 2, c - 3); g.rug(c + 4, T + 2, c - 1, c + 8, c + 2, 'yellow'); g.crates(c - 7, T + 2, c + 3, 3); [g.set(c + a, T + 2, c + b, 'lantern') for a, b in ((8, 5), (-8, 5), (-8, -5), (8, -5))]
    if d:
        for m, x, y, z in (('npc:percy', c + 6, T + 2, c), ('npc:winifred', c - 9, G + 1, c + 13), ('mob:guest:3', c + 8, G + 1, c + 13), ('mob:eider:3', c + 12, G + 1, c + 4), ('chest:dream_cache', c - 6, T + 2, c - 6)): g.mark(m, x, y, z)
        slipper(g, 20, c, T + 2, c - 8); tea(g, p, c - 12, G + 1, c + 8, 3)
    else:
        for m, x, y, z in (('npc:percy_cradle', c + 6, T + 2, c), ('npc:winifred_bed', c - 8, G + 1, c + 13), ('mob:linen_moth', c + 12, G + 1, c + 12)): g.mark(m, x, y, z)
        slipper(g, 8, c, T + 2, c - 8); g.set(c - 11, G + 1, c + 12, 'bedside_table[facing=south]'); hang(g, p, c + 10, c + 22, G + 1, c + 14); hang(g, p, c + 10, c + 22, G + 1, c + 20); g.mark('sign:III. (Washed and ironed.)', c + 16, G + 2, c + 15); g.mark('item:odd_bobbin', c - 12, G + 1, c + 18)
        for i, (x, z) in enumerate(((c - 16, c + 20), (c - 6, c + 24), (c + 4, c + 20), (c + 4, c + 26))): peg(g, x, G + 1, z); g.mark(f'point:peg_{i + 1}', x, G + 1, z)
        g.mark('point:thread_wood', c - 6, G + 1, c + 21)


# --- the Shut Gate -----------------------------------------------------------------------------------------------------------
@two('shut_gate', (80, 62, 64), (40, 2, 34))
def shut_gate(g, p):
    G = 2; Y = G + 1; d = p.dream; g.box(0, G, 14, 79, G + 15, 20, p.stone); g.box(0, G + 16, 13, 79, G + 16, 21, p.brick); g.battlement(0, G + 17, 13, 79, 21, p.base)
    for x in (24, 56): g.tower(x, G, 19, 7, 23, 'lavender_brick' if d else 'stone_bricks', p.roof, 'cone', 6, door='south')
    g.arch(40, Y, 20, 11, 13, p.brick, 'south', 7, 'pointed'); g.where(34, Y, 16, 46, G + 13, 18, lambda X, Y_, Z: True, None)
    gate = np.array([(x, y, 17) for x in range(35, 46) for y in range(Y, Y + 13)]); [g.set(x, y, z, 'gate_leaf') for x, y, z in gate if g.get(x, y, z) == 'air']; [g.set(x, y, 18, 'chain') for x in (39, 41) for y in range(Y + 3, Y + 9) if g.get(x, y, 18) == 'air']
    g.where(6, G, 22, 73, G, 60, lambda X, _, Z: value_noise(X, Z, 6, 5) > -.5, p.way); g.box(34, G, 0, 46, G, 60, p.way)
    for x in (33, 47): g.set(x, G + 8, 21, 'lantern[hanging=true]'); g.set(x, G + 9, 21, p.brick)
    for x in (10, 70): g.lamp_post(x, G, 46, 5, f'{p.wood}_fence', 'lantern'); g.tree(x, Y, 55, 'dead' if not d else 'cherry', 8)
    if d:
        g.where(33, Y, 22, 47, G + 15, 24, lambda X, Y_, Z: (Z == 22 + (np.sin(X * 1.1) > .2)) & (Y_ < G + 14 - abs(X - 40) * .3), 'dust_sheet'); tea(g, p, 36, Y, 28, 8); [canvas(g, p, x, Y, 32, x + 12, 38) for x in (10, 56)]; [tea(g, p, x, Y, 34, 5) for x in (13, 59)]
        for m, x, z in (('mob:guest:4', 40, 33), ('mob:guest:3', 28, 40), ('mob:host', 60, 44)): g.mark(m, x, Y, z)
        slipper(g, 21, 12, Y, 26); g.mark('point:sheeted_gate', 40, Y, 26)
    else:
        for x in (8, 13, 64, 69): g.bed(x, Y, 23, 'south', 'light_blue', side=False)
        for x in (30, 50): g.bed(x, Y, 26, 'south', 'light_gray', side=False)
        g.mark('boss:long_queue', 40, Y, 38); g.mark('rematch:long_queue', 22, Y, 50); g.mark('point:shut_gate_leaf', 40, Y, 20); slipper(g, 9, 12, Y, 28); g.mark('chest:nightstand', 66, Y, 26)
        for i in range(24): a = i * .5; r = 9 + i * .45; x, z = round(40 + cos(a) * r), round(40 + sin(a) * r * .8); g.set(x, G, z, 'coarse_dirt'); i % 5 == 0 and g.soft(x, Y, z, 'candle[candles=1,lit=true]')
        g.mark('sign:ONE AT A TIME. Keep your place. You will be called.', 34, G + 2, 23); g.crates(72, Y, 34, 5)


@build('gate_open', (80, 40, 64), 'south', (40, 2, 34))
def gate_open(g):
    """The leaves stand open, and there is a bed for everybody."""
    g.box(38, 3, 17, 42, 10, 18, 'air')
    for i in range(20): sleeper(g, 9 + (i % 10) * 6 + (6 if i % 10 > 4 else 0), 3, 30 if i < 10 else 45, 'north')
    g.set(40, 3, 21, 'lantern')


# --- Ambrose's viaduct: no pillars -------------------------------------------------------------------------------------------
@two('viaduct', (112, 88, 24), (56, 1, 12))
def viaduct(g, p):
    G, D = 1, 24; brick = p.stone; span = 17
    g.where(4, D - 10, 7, 107, D - 1, 16, lambda X, Y, Z: (Y > D - 10 + 8 * np.sqrt(np.maximum(0, 1 - ((((X - 13) % span) - 8) / 7.2) ** 2))) & (Y > D - 10 + abs(((X - 13 + 8) % span) - 8) * -.6 + 0), brick)
    g.box(2, D, 6, 109, D, 17, p.way); g.box(2, D, 6, 109, D, 6, p.brick); g.box(2, D, 17, 109, D, 17, p.brick)
    for z in (6, 17): g.where(2, D + 1, z, 109, D + 1, z, lambda X, Y, Z: True, p.base + '_wall' if not p.dream else 'lavender_brick_wall'); [g.set(x, D + 2, z, 'lantern') for x in range(8, 108, 10)]
    for x in (6, 105): g.tower(x, G, 12, 5, D - G + 6, 'lavender_brick' if p.dream else 'stone_bricks', p.roof, 'cone', 23, door='south'); o = 1 if x < 50 else -1; g.box(x + 3 * o, D + 1, 11, x + 7 * o, D + 3, 13, 'air'); g.disc(x, D, 12, 3, p.floor); g.spiral(x, G + 1, 12, 3, D - G - 1, 'stone_bricks')
    if p.dream: [tea(g, p, x, D + 1, 8, 4) for x in (30, 74)]; g.mark('npc:ambrose', 54, D + 1, 12); g.mark('mob:guest:3', 62, D + 1, 12); slipper(g, 22, 90, D + 1, 8); g.mark('chest:dream_cache', 22, D + 1, 15)
    else: canvas(g, p, 50, D + 1, 8, 60, 15); g.mark('npc:ambrose_bed', 55, D + 1, 11); g.set(57, D + 1, 11, 'bedside_table[facing=west]'); slipper(g, 10, 90, D + 1, 8); g.mark('sign:There are no piers. Please do not mention it.', 14, D + 2, 12); g.mark('mob:folding_bed', 36, D + 1, 10); sleeper(g, 40, D + 1, 9); sleeper(g, 72, D + 1, 9)


@build('viaduct_down', (112, 36, 24), 'south', (56, 1, 12))
def viaduct_down(g):
    """It came down in a tidy row."""
    g.box(13, 14, 6, 98, 32, 17, 'air')
    for i in range(12): x = 16 + i * 7; g.box(x, 2, 8, x + 4, 3 + i % 2, 13, AWAKE.stone); g.box(x, 4 + i % 2, 9, x + 3, 4 + i % 2, 12, 'chalkstone_slab[type=bottom]')
    g.mark('sign:Stones 1 to 12. For the causeway. A. Tull, Mason.', 14, 3, 15)


# --- the Clipped Mile: a hedge maze with a bishop in the middle -------------------------------------------------------------
@two('maze', (54, 36, 54), (27, 1, 27))
def maze(g, p):
    G = 1; n = 12; rng = np.random.default_rng(5); seen = {(0, 0)}; stack = [(0, 0)]; doors = set(); g.box(2, G, 2, 51, G, 51, p.turf); g.box(2, G + 1, 2, 51, G + 4, 51, p.hedge)
    while stack:
        a, b = stack[-1]; free = [(a + i, b + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= a + i < n and 0 <= b + j < n and (a + i, b + j) not in seen]
        if not free: stack.pop(); continue
        q = free[int(rng.random() * len(free))]; seen.add(q); doors.add(((a, b), q)); stack.append(q)
    at = lambda i: 4 + i * 4
    for a in range(n):
        for b in range(n): g.box(at(a), G + 1, at(b), at(a) + 1, G + 5, at(b) + 1, 'air'); g.box(at(a), G, at(b), at(a) + 1, G, at(b) + 1, p.way)
    for (a, b), (c, d) in doors: g.box(min(at(a), at(c)), G + 1, min(at(b), at(d)), max(at(a), at(c)) + 1, G + 5, max(at(b), at(d)) + 1, 'air'); g.box(min(at(a), at(c)), G, min(at(b), at(d)), max(at(a), at(c)) + 1, G, max(at(b), at(d)) + 1, p.way)
    g.box(26, G + 1, 46, 29, G + 5, 53, 'air'); g.cyl(27, G + 1, 27, 7, 6, 'air'); g.disc(27, G, 27, 7, p.turf); g.ring(27, G, 27, 7, p.brick)
    for x, z in ((22, 22), (32, 22), (22, 32), (32, 32)): g.lamp_post(x, G, z, 4, f'{p.wood}_fence', 'lantern', None)
    for x in (24, 31): g.box(x, G + 1, 51, x, G + 6, 51, p.hedge); g.set(x, G + 7, 51, 'lantern')
    if p.dream: g.mark('npc:maud', 27, G + 1, 25); tea(g, p, 25, G + 1, 29, 4); g.mark('mob:guest:3', 30, G + 1, 27); slipper(g, 23, 5, G + 1, 5); g.mark('chest:dream_cache', 48, G + 1, 5)
    else: g.mark('npc:maud_bed', 27, G + 1, 26); g.set(29, G + 1, 26, 'bedside_table[facing=west]'); slipper(g, 11, 5, G + 1, 5); g.mark('chest:blanket_box', 48, G + 1, 5); g.mark('mob:yawn', 27, G + 1, 40)


@build('maze_wild', (54, 14, 54), 'south', (27, 1, 27))
def maze_wild(g):
    """The hedges do what they like. There are pears."""
    g.where(2, 4, 2, 51, 5, 51, lambda X, Y, Z: value_noise(X, Z, 5, 3) > .15, 'air'); g.where(3, 2, 3, 50, 5, 50, lambda X, Y, Z: value_noise(X, Z, 7, 9) > .42, 'air')
    for x, z in ((12, 14), (40, 12), (14, 40), (42, 38)): g.tree(x, 2, z, 'cherry', 6, 'dustwood[axis=y]', 'seam_hedge'); g.set(x + 1, 6, z, 'candlewax_stone_wall')


# --- Noon -------------------------------------------------------------------------------------------------------------------
@two('noon', (60, 44, 60), (30, 1, 30), points=('point:noon_gate', 'point:noon_heart'))
def noon(g, p):
    G, c = 1, 30; d = p.dream; wall = 'candlewax_stone' if d else 'chalkstone'; g.disc(c, G, c, 26, p.turf); g.tube(c, G, c, 27, 13 if d else 5, wall, 2, None)
    for k in range(24):
        a = k * pi / 12; g.box(c + cos(a) * 27, G + 1, c + sin(a) * 27, c + cos(a) * 27, G + (15 if d else 4 + k % 3), c + sin(a) * 27, 'gold_block' if d and k % 2 else wall)
    g.where(c - 25, G + 1, c - 25, c + 25, G + 5, c + 25, lambda X, Y, Z: (h := np.hypot(X - c, Z - c)) < 24.6, 'air'); g.arch(c, G + 1, c + 28, 5, 7, 'candlewax_stone', 'south', 4, 'pointed')
    if d:
        g.arch(c, G + 1, c + 26, 5, 7, None, 'south', 1, 'pointed', 'hearsay'); g.mark('point:noon_gate', c, G + 1, c + 29)
        g.sphere(c, G + 22, c, 7, 'nightlight'); g.sphere(c, G + 22, c, 6, 'candlewax_stone'); [g.set(c + a, G + 23, c + 7, 'black_concrete') for a in (-2, 2)]
        for k in range(16): a = k * pi / 8; r = 10 + 2 * (k % 2); g.line((c + cos(a) * 9, G + 22, c + sin(a) * 9), (c + cos(a) * r, G + 22, c + sin(a) * r), 'yellow_stained_glass')
        for r, m in ((8, 'gold_block'), (16, 'candlewax_stone')): g.ring(c, G, c, r, m)
        for k in range(12): a = k * pi / 6; g.box(c + cos(a) * 16, G, c + sin(a) * 16, c + cos(a) * 16, G, c + sin(a) * 16, 'gold_block'); g.tree(round(c + cos(a) * 20), G + 1, round(c + sin(a) * 20), 'cherry', 5, None, 'dream_hedge') if k % 3 else None
        g.garden(c - 13, G, c - 13, c + 13, c + 13, ('dream_poppy', 'dream_poppy', 'oxeye_daisy', 'dandelion', 'lavender'), 'sewn_lawn', density=.5); g.cyl(c, G + 1, c, 3, 3, 'air'); g.cyl(c, G, c, 3, 1, 'candlewax_stone')
        g.box(c - 2, G + 1, c - 14, c + 2, G + 4, c - 14, 'whitewashed_board'); g.mark('sign:Crayon. A yellow egg with a face, and somebody small beside it, holding its hand.', c, G + 2, c - 12); g.mark('chest:dream_cache', c + 10, G + 1, c); slipper(g, 24, c - 10, G + 1, c); g.mark('point:noon_heart', c, G + 1, c); g.mark('mob:house_cat', c + 4, G + 1, c + 6)
    else: g.where(c - 24, G + 1, c - 24, c + 24, G + 1, c + 24, lambda X, Y, Z: (value_noise(X, Z, 4, 7) > .35) & (np.hypot(X - c, Z - c) < 23), 'dead_bush'); g.ring(c, G, c, 8, 'chalkstone'); g.ring(c, G, c, 16, 'chalkstone'); slipper(g, 12, c - 10, G + 1, c); g.mark('sign:There was something round here. The grass still leans towards it.', c, G + 2, c + 4); g.box(c + 6, G + 1, c, c + 6, G + 1, c + 1, 'air'); g.bed(c + 6, G + 1, c, 'south', 'yellow', side=False)


# --- anywhere ----------------------------------------------------------------------------------------------------------------
@build('ward_tent', (16, 9, 12))
def ward_tent(g):
    g.box(2, 0, 2, 13, 0, 9, AWAKE.way); ward(g, AWAKE, 4, 1, 4, 3); g.stove(12, 1, 3, 'west', 'bricks', 3); g.mark('chest:nightstand', 3, 1, 7); g.lamp_post(14, 0, 9, 3, 'spruce_fence', 'lantern')


@build('summer_house', (16, 12, 16))
def summer_house(g):
    p = DREAM; g.disc(8, 0, 8, 6, p.brick); [g.box(8 + 6 * a, 1, 8 + 6 * b, 8 + 6 * a, 4, 8 + 6 * b, p.frame + '[axis=y]') for a, b in ((.7, .7), (-.7, .7), (.7, -.7), (-.7, -.7), (1, 0), (-1, 0))]; g.hip(3, 5, 3, 13, 13, p.roof, .7); g.hanging_lamp(8, 7, 8, 1); tea(g, p, 7, 1, 7, 3); g.mark('mob:host', 8, 1, 12); g.mark('mob:guest:2', 5, 1, 11); g.mark('chest:dream_cache', 11, 1, 5)


@build('banquet', (30, 14, 24), 'south')
def banquet(g):
    p = DREAM; g.box(3, 0, 3, 26, 0, 20, p.way); canvas(g, p, 4, 1, 4, 25, 11, 6); tea(g, p, 11, 1, 7, 8); g.garden(4, 0, 17, 25, 19, p.plants, p.turf); [g.lamp_post(x, 0, 14, 4, 'cherry_fence', 'lantern') for x in (4, 25)]; g.mark('boss:head_of_table', 15, 1, 14); g.mark('rematch:head_of_table', 5, 1, 12); g.mark('chest:dream_cache', 23, 1, 6)


@two('washhouse', (22, 14, 20))
def washhouse(g, p):
    cot(g, p, 4, 0, 3, 15, 10, 4, 'south', .3, 6, furnish=False); g.box(6, 1, 5, 12, 1, 6, p.base); g.box(7, 1, 5, 11, 1, 5, 'water_cauldron[level=3]'); g.set(14, 1, 5, 'barrel[facing=up]'); g.set(5, 1, 9, 'white_wool'); hang(g, p, 3, 14, 1, 14); hang(g, p, 3, 14, 1, 17)
    if p.dream: g.mark('mob:guest:3', 17, 1, 13); g.mark('mob:drape', 8, 1, 16)
    else: [peg(g, x, 1, z) for x, z in ((18, 4), (18, 10), (18, 16))]; g.mark('chest:nightstand', 13, 1, 8); g.bed(5, 1, 6, 'south', 'light_blue', side=False)


@two('outfield_farm', (30, 18, 26))
def outfield_farm(g, p):
    cot(g, p, 5, 0, 4, 17, 13, 5, 'south', .4, 8); g.garden(5, 0, 17, 25, 22, p.plants, p.turf, f'{p.wood}_fence'); g.box(14, 1, 17, 16, 1, 17, 'air'); g.hollow(20, 0, 5, 27, 5, 12, p.floor, floor='coarse_dirt'); g.gable(20, 6, 5, 27, 12, p.roof, 'x'); g.arch(23, 1, 12, 3, 3, None, 'south'); g.box(21, 1, 6, 26, 2, 7, 'hay_block'); g.set(23, 4, 9, 'lantern'); g.mark('chest:nightstand' if not p.dream else 'chest:dream_cache', 25, 1, 10)
    if not p.dream: ruin(g, p, 19, 6, 4, 28, 12, 13, .4, 3); g.mark('mob:overtired', 18, 1, 15); g.mark('sign:Gone to the gate. Back when they let us in.', 11, 2, 15)
    else: g.mark('mob:guest:2', 18, 1, 15)


@build('blanket_chest', (9, 6, 9), base=(4, 3, 4))
def blanket_chest(g):
    g.box(2, 0, 2, 6, 3, 6, AWAKE.stone); g.box(3, 1, 3, 5, 5, 5, 'air'); g.ladder(3, 1, 4, 3, 'east'); g.box(2, 4, 2, 6, 4, 2, 'dustwood[axis=x]'); g.set(2, 5, 2, 'lantern'); g.set(5, 2, 3, 'lantern'); g.mark('chest:blanket_box', 5, 1, 5)


@build('sheep_stile', (16, 7, 12))
def sheep_stile(g):
    g.railing(((0, 1, 6), (15, 1, 6)), 'spruce_fence', 'dustwood[axis=y]', 5); g.box(7, 1, 6, 8, 1, 6, 'spruce_slab[type=top]'); g.set(7, 1, 7, 'spruce_stairs[facing=north]'); g.set(8, 1, 7, 'spruce_stairs[facing=north]'); g.set(7, 1, 5, 'spruce_stairs[facing=south]'); g.set(8, 1, 5, 'spruce_stairs[facing=south]'); g.box(7, 2, 6, 8, 2, 6, 'air')
    g.mark('mob:counting_sheep:5', 7, 1, 9); g.mark('sign:Please count quietly.', 10, 2, 7); g.lamp_post(4, 0, 9, 3, 'spruce_fence', 'lantern')


# --- small things for the fields -----------------------------------------------------------------------------------------------
@prefab('sheet_pine', (11, 22, 11))
def sheet_pine(g):
    h = 13 + int(g.rng.random() * 4); g.tree(5, 0, 5, 'spruce', h, 'dustwood[axis=y]', 'seam_hedge'); [g.box(5 + a * 3, y, 5 + b * 3, 5 + a * 3, y + 3, 5 + b * 3 + (1 if a else 0), 'sheet') for a, b, y in ((1, 0, 5), (-1, 0, 8), (0, 1, 4))]
@prefab('tall_pine', (11, 26, 11))
def tall_pine(g): g.tree(5, 0, 5, 'spruce', 18, 'dustwood[axis=y]', 'seam_hedge')
@prefab('washing_line', (14, 7, 5))
def washing_line(g): hang(g, AWAKE, 1, 12, 0, 2)
@prefab('basket_clump', (5, 3, 5))
def basket_clump(g): g.crates(2, 0, 2, 4, mix(('barrel[facing=up]', 2), ('white_wool', 2), ('light_blue_wool', 1)))
@prefab('lone_bed', (5, 4, 5))
def lone_bed(g): sleeper(g, 2, 0, 1); g.set(3, 0, 1, 'bedside_table[facing=west]' if g.rng.random() < .6 else 'barrel[facing=up]'); g.set(3, 1, 1, 'candle[candles=1,lit=true]')
@prefab('seam_hedge_row', (18, 4, 5))
def seam_hedge_row(g): [g.box(x, 0, 2 + round(sin(x / 4)), x, 1 + (x % 5 > 0), 2 + round(sin(x / 4)), 'seam_hedge') for x in range(18) if x % 9 != 4]
@prefab('haystack', (6, 5, 6))
def haystack(g): g.cone(2, 0, 2, 2, 4, 'hay_block', r2=0)
@prefab('field_lamp', (5, 7, 5))
def field_lamp(g): g.lamp_post(2, 0, 2, 5, 'spruce_fence', 'lantern')
@prefab('old_oak', (15, 15, 15))
def old_oak(g): g.tree(7, 0, 7, 'oak', 8, 'dustwood[axis=y]', 'seam_hedge')
@prefab('fallen_wall', (12, 5, 5))
def fallen_wall(g): [g.box(x, 0, 2, x, max(0, int(3 * abs(sin(x * .9 + 1)))), 2, AWAKE.stone) for x in range(12)]; g.set(4, 0, 3, 'cobblestone'); g.set(8, 0, 1, 'mossy_cobblestone')
@prefab('picnic', (7, 4, 7))
def picnic(g): g.rug(1, 0, 1, 5, 5, 'pink', 'yellow'); g.set(3, 0, 3, 'cake'); g.set(2, 0, 4, 'potted_pink_tulip'); g.set(4, 0, 2, 'barrel[facing=up]')
@prefab('parasol_tree', (11, 14, 11))
def parasol_tree(g): g.tree(5, 0, 5, 'cherry', 7, None, 'dream_hedge' if g.rng.random() < .5 else None)
@prefab('bunting', (16, 8, 5))
def bunting(g):
    for x in (1, 14): g.box(x, 0, 2, x, 5, 2, 'cherry_fence')
    for x in range(2, 14): y = 5 - round(1.6 * sin((x - 1) / 13 * pi)); g.set(x, y, 2, 'chain[axis=x]'); x % 2 and g.set(x, y - 1, 2, ('pink_wool', 'yellow_wool', 'white_wool')[x // 2 % 3])
@prefab('clipped_hedge', (7, 7, 7))
def clipped_hedge(g):
    r = g.rng.random(); g.box(2, 0, 2, 4, 0, 4, 'dream_hedge'); g.sphere(3, 3, 3, 2, 'dream_hedge') if r < .5 else g.cone(3, 1, 3, 2, 5, 'dream_hedge')
@prefab('mast_pine', (13, 22, 13))
def mast_pine(g): g.box(6, 0, 6, 6, 19, 6, 'stripped_cherry_log[axis=y]'); g.box(1, 15, 6, 11, 15, 6, 'stripped_cherry_log[axis=x]'); g.where(1, 5, 6, 11, 14, 7, lambda X, Y, Z: Z == 6 + (abs(Y - 10) < 3), 'white_wool'); g.box(7, 18, 6, 9, 19, 6, 'pink_wool')
@prefab('row_boat', (6, 3, 10))
def row_boat(g): g.where(0, 0, 0, 5, 1, 9, lambda X, Y, Z: (abs(X - 2.5) <= 2.6 * np.sqrt(np.maximum(0, 1 - ((Z - 4.5) / 5) ** 2))) & ((Y == 0) | (abs(X - 2.5) > 1.6 * np.sqrt(np.maximum(0, 1 - ((Z - 4.5) / 4) ** 2)))), 'cherry_planks')
@prefab('crate_pile', (5, 4, 5))
def crate_pile(g): g.crates(2, 0, 2, 6)
@prefab('duke_statue', (5, 9, 5))
def duke_statue(g): g.box(1, 0, 1, 3, 1, 3, 'candlewax_stone'); g.box(2, 2, 2, 2, 4, 2, 'butter_plaster_wall'); g.set(2, 5, 2, 'butter_plaster'); g.set(2, 6, 2, 'butter_plaster_slab[type=bottom]'); g.set(1, 4, 2, 'butter_plaster_wall'); g.set(3, 4, 2, 'butter_plaster_wall')


# --- the King's House: a palace like a four-poster bed ----------------------------------------------------------------------
_spec = importlib.util.spec_from_file_location('castle_grid', ROOT / 'tools/build/grid.py'); old = importlib.util.module_from_spec(_spec); _spec.loader.exec_module(old)
PALACE = {False: {'deepslate_tiles': 'nightcap_tile', 'deepslate_tile_stairs': 'nightcap_tile_stairs', 'deepslate_tile_slab': 'nightcap_tile_slab', 'mushroom_stem': 'ticking_plaster', 'blue_terracotta': 'night_quilt', 'grass_block': 'quilted_turf', 'oak_leaves': 'seam_hedge'},
          True: {'deepslate_tiles': 'tearose_tile', 'deepslate_tile_stairs': 'tearose_tile_stairs', 'deepslate_tile_slab': 'tearose_tile_slab', 'mushroom_stem': 'butter_plaster', 'blue_terracotta': 'tea_quilt', 'light_blue_terracotta': 'white_terracotta', 'cyan_terracotta': 'pink_terracotta', 'gray_terracotta': 'magenta_terracotta', 'grass_block': 'sewn_lawn', 'oak_leaves': 'dream_hedge',
                 'stone_bricks': 'lavender_brick', 'stone_brick_stairs': 'lavender_brick_stairs', 'stone_brick_slab': 'lavender_brick_slab', 'stone_brick_wall': 'lavender_brick_wall', 'cracked_stone_bricks': 'lavender_brick', 'andesite': 'lavender_brick', 'cobblestone': 'lavender_brick', 'mossy_cobblestone': 'lavender_brick', 'polished_andesite': 'candlewax_stone', 'calcite': 'butter_plaster', 'polished_diorite': 'candlewax_stone', 'blue_wool': 'yellow_wool', 'dark_oak_log': 'stripped_cherry_log', 'gray_stained_glass_pane': 'pink_stained_glass_pane'}}


class Moved:
    """The canvas castle.py was written for, on top of a Grid: centre at 0, y 0 is the ground."""
    def __init__(o, g, m, names): o.g, o.m, o.names, o.rng = g, m, names, np.random.default_rng(7)
    def set(o, x, y, z, b):
        x, y, z = floor(x), floor(y), floor(z)
        if callable(b): b = b(x, y, z, o.rng.random())
        if b: id, k, st = b.partition('['); o.g.set(x + o.m, y + 8, z + o.m, o.names.get(id, id) + k + st)
    def get(o, x, y, z): return o.g.get(x + o.m, y + 8, z + o.m) or 'air'
    def air(o, x, y, z): return o.get(x, y, z) == 'air'


@two('kings_house', (256, 102, 256), (128, 8, 128))
def kings_house(g0, p):
    mix, ramp, roof, disc, rect, arch, window, toward, noise = old.mix, old.ramp, old.roof, old.disc, old.rect, old.arch, old.window, old.toward, old.noise
    M = 128; P = 16; K = P + 6; F = K + 2; C = F + 33  # P courtyard, K terrace, F palace floor, C canopy
    g = Moved(g0, M, PALACE[p.dream]); S = g.set; rnd = g.rng.random
    BRICK = mix(('stone_bricks', 14), ('andesite', 2), ('cracked_stone_bricks', 1), ('polished_andesite', 1)); FOOT = mix(('cobblestone', 5), ('andesite', 3), ('mossy_cobblestone', 2), ('stone_bricks', 3))
    WALL = ramp(P - 5, P + 14, FOOT, BRICK, BRICK, 'stone_bricks'); PALE = ramp(K - 2, K + 14, BRICK, mix(('polished_diorite', 3), ('stone_bricks', 1), ('andesite', 1)), mix(('calcite', 4), ('polished_diorite', 1)), 'calcite')
    TILE = ('deepslate_tiles', 'deepslate_tile_stairs', 'deepslate_tile_slab'); QUILT = lambda x, y, z, q: ('gold_block' if p.dream else 'nightlight') if (x + z) % 8 == 0 and (x - z) % 8 == 0 else 'light_blue_terracotta' if (x + z) % 8 == 0 or (x - z) % 8 == 0 else 'blue_terracotta'
    GLOW = 'yellow_terracotta' if p.dream else 'nightlight'
    LEAF = lambda k: f'{k}_leaves[persistent=true]' if k != 'oak' else 'oak_leaves'; lerp = lambda a, b, t: a + (b - a) * max(0, min(1, t)); smooth = lambda t: (lambda t: t * t * (3 - 2 * t))(max(0, min(1, t)))
    # land: a hill, a moat, a lake in the west, woods round it
    W = 2 * M; n1, n2, n3, n4, n5 = (noise((W, W), c, i + 1) for i, c in enumerate((23, 9, 5, 38, 2))); X, Z = np.meshgrid(np.arange(W) - M, np.arange(W) - M, indexing='ij'); sm = lambda t: (t := np.clip(t, 0, 1)) * t * (3 - 2 * t); lp = lambda a, b, t: a + (b - a) * np.clip(t, 0, 1)
    R, side = np.hypot(X, Z), np.maximum(abs(X), abs(Z)); south = sm((np.cos(np.arctan2(X, Z)) - .72) / .2); r = R - 63 - n1 * 5 - n2 * 2; fall = lp(15, 34, south)
    H = P * (1 - sm(r / fall)) + (n3 * 2.4 + n2 * 2.2 * south) * sm(r / 4) * sm((fall - r) / 5) + sm((R - 92) / 34) * sm((M - 2 - side) / 22) * np.maximum(0, 6 + n4 * 9 + n1 * 3) + (n2 + 1) * 1.2 * sm((r - fall) / 9) * sm((M - 4 - side) / 12)
    H -= 11 * sm((6.5 - abs(Z - 59.5 + abs(X) * .12)) / 3) * sm((46 - abs(X)) / 9); bend = 6 * np.sin(np.maximum(0, Z - 97) / 14); w = sm((8 - abs(X - bend)) / 4) * (Z > 65); H = lp(H, lp(P, 0, (Z - 67) / 30), w) + n5 * .75 * sm(r / 3) * (1 - w) * sm((M - 4 - side) / 8)
    lake = lambda x, z: np.hypot((x + 96) / 25, (z - 4) / 46); q = lake(X, Z) + n2 * .07; H = np.where(q > 1.25, H, np.where(q < 1, np.minimum(H, -6 * sm((1 - q) * 4) - .6 + n3 * .4), lp(-.6, H, (q - 1) / .25))); h = np.floor(H + 1e-6).astype(int); steep = np.hypot(*np.gradient(H)) > 1.05 + n3 * .25
    from wk import mix as mixed
    for y in range(-8, int(h.max()) + 1):
        top = (y == h) & (h >= 0) & ~steep; soil = (y < h) & (y >= h - 2) & (h >= 0) & ~steep; rock = (y <= h) & (y >= np.minimum(h - 12, -2)) & ~top & ~soil
        for sel, m in ((rock, mixed(('chalkstone', 6), ('andesite', 3), ('stone', 2)) if y >= 0 else 'chalkstone'), (soil, 'dirt'), (top, p.turf)): g0.put(X[sel] + M, y + 8, Z[sel] + M, m)
        wet = (y > h) & (y <= 0) & (h < 0); g0.put(X[wet] + M, y + 8, Z[wet] + M, 'water' if y < 0 else 'air')
    grow = (h > 0) & ~steep & (w < .1) & (g0.rng.random(X.shape) < .22); g0.put(X[grow] + M, h[grow] + 9, Z[grow] + M, mixed(('short_grass', 9), *((q, 1) for q in p.plants)))
    def ground(x, z): return H[int(x) + M, int(z) + M]
    def road(z): return lerp(P, 0, (z - 67) / 30)
    def spruce(x, z, t): g0.tree(x + M, floor(ground(x, z)) + 9, z + M, 'spruce' if not p.dream else 'cherry', t if not p.dream else 6)
    def oak(x, z, y, t, r, kind='oak'): g0.tree(x + M, y + 8, z + M, 'dead' if not p.dream and kind == 'birch' else 'cherry' if p.dream else 'oak', t + 1)
    # --- castle parts -----------------------------------------------------------------------------------------------------
    def tower(cx, cz, r, top, cone=None, mat=WALL, tiles=TILE, base=P - 7, slits=True):
        """Round tower: battered foot, string courses, corbelled head, then battlements or a flared cone."""
        for y in range(base, top + 1):
            foot = max(0, (P + 3 - y) * .28); R = r + foot
            for x, z in disc(cx, cz, R):
                d = hypot(x - cx, z - cz)
                if d > r - 1.3 or y <= P: S(x, y, z, 'polished_andesite' if y in (P + 9, top - 6) and d > r - .7 else mat)
                else: S(x, y, z, 'spruce_planks' if y == P + 10 else 'air')
        for y, grow in ((top - 1, 1), (top, 1)):
            for x, z in disc(cx, cz, r + grow):
                d = hypot(x - cx, z - cz)
                if d > r - .2: S(x, y, z, f'stone_brick_stairs[facing={toward(cx - x, cz - z)},half=top]' if y < top else 'stone_bricks')
        for x, z in disc(cx, cz, r + 1): S(x, top + 1, z, 'stone_bricks')
        ring = [(x, z) for x, z in disc(cx, cz, r + 1) if hypot(x - cx, z - cz) > r + .1]
        if cone:
            for x, z in ring:
                a = atan2(z - cz, x - cx); post = (a * 8 / pi) % 2 < 1
                for y in range(top + 2, top + 5): S(x, y, z, 'dark_oak_log' if post else 'mushroom_stem' if y == top + 2 else 'air')
                S(x, top + 5, z, 'stripped_dark_oak_wood')
            R = r + 2.6; roof(g, disc(cx, cz, R), lambda x, z: top + 5 + cone * max(0, 1 - hypot(x - cx, z - cz) / (R + .5)) ** 1.35, *tiles)
            for k in range(3): S(cx, top + 5 + cone + k, cz, 'stone_brick_wall' if k < 1 else 'lightning_rod')
            for q in (3, 4): S(cx, top + q, cz, 'nightlight')
        else:
            for x, z in ring:
                up = (atan2(z - cz, x - cx) * 9 / pi) % 2 < 1.1
                S(x, top + 2, z, 'stone_bricks'); S(x, top + 3, z, 'stone_bricks' if up else 'air')
                if up: S(x, top + 4, z, GLOW if not p.dream and (x * 3 + z) % 5 == 0 else 'stone_brick_slab')
        if slits:
            for y in range(P + 4, top - 3, 6):
                for k in range(8):
                    a = k * pi / 4 + (y % 4) * .2; X, Z = cx + round(cos(a) * (r - .4)), cz + round(sin(a) * (r - .4))
                    if hypot(X, Z) > hypot(cx, cz):
                        for q in (0, 1):
                            for d in (0, 1): S(X - round(cos(a)) * d, y + q, Z - round(sin(a)) * d, 'nightlight' if d and not p.dream else 'air')
                        S(X, y + 2, Z, 'polished_andesite')
        spiral(cx, cz, 2.6, P + 1, top + 1)
        for d in range(int(r) - 2, int(r) + 4):  # a door towards the courtyard
            L = hypot(cx, cz - 20); X, Z = round(cx - cx / L * d), round(cz - (cz - 20) / L * d)
            for q in (1, 2, 3): S(X, P + q, Z, 'air'); S(X, P + q, Z + 1, 'air') if q < 3 else None

    def spiral(cx, cz, r, y0, y1, a0=0.):
        """Half-step stair round a pole, seven blocks a turn."""
        for k in range((y1 - y0) * 2 + 2):
            y = y0 + k // 2; a = a0 + k * pi / 7
            for x, z in disc(cx, cz, r):
                if (x, z) != (cx, cz) and abs((atan2(z - cz, x - cx) - a + pi) % (2 * pi) - pi) < .28:
                    for q in range(1, 4): S(x, y + q, z, 'air')
                    S(x, y, z, f'stone_brick_slab[type={"top" if k % 2 else "bottom"}]')
        for y in range(y0, y1 + 2): S(cx, y, cz, 'polished_andesite' if (y - y0) % 4 else 'chiseled_stone_bricks')

    def wall(p, q, h=10):
        """Curtain wall between two points at any angle, with buttresses, slits, corbels and battlements."""
        L = hypot(q[0] - p[0], q[1] - p[1]); ux, uz = (q[0] - p[0]) / L, (q[1] - p[1]) / L; nx, nz = uz, -ux
        if nx * p[0] + nz * p[1] < 0: nx, nz = -nx, -nz
        inward = toward(-nx, -nz); top = P + h
        for x in range(min(p[0], q[0]) - 6, max(p[0], q[0]) + 7):
            for z in range(min(p[1], q[1]) - 6, max(p[1], q[1]) + 7):
                t = (x - p[0]) * ux + (z - p[1]) * uz; d = (x - p[0]) * nx + (z - p[1]) * nz
                if not 0 <= t <= L or not -2 <= d <= 4.6: continue
                k = t % 9; butt = k < 2.2
                for y in range(P - 7, top + 1):
                    out = 1.5 + max(0, (P + 2 - y) * .3) + (1.6 * smooth((top - 3 - y) / 5) if butt else 0)
                    if d <= out: S(x, y, z, 'polished_andesite' if y == P + 6 and d > .5 and not butt else WALL)
                if 1.5 < d <= 2.6:
                    S(x, top - 1, z, f'stone_brick_stairs[facing={inward},half=top]'); S(x, top, z, 'stone_bricks'); S(x, top + 1, z, 'stone_bricks')
                    if t % 4 < 2.2: S(x, top + 2, z, 'stone_bricks'); S(x, top + 3, z, 'nightlight' if floor(t) % 8 == 0 and GLOW == 'nightlight' else 'stone_brick_slab')
                if d <= 1.5: S(x, top, z, mix(('stone_bricks', 3), ('andesite', 2), ('cobblestone', 1)))
                if d < -1.2: S(x, top + 1, z, 'spruce_fence' if t % 9 > 1 else 'stone_brick_wall')
                if 5.4 < k < 6.4 and -.5 < d < 2:
                    for y in (P + 3, P + 4, P + 5): S(x, y, z, 'air')
    def passage(p, q, y, ends):
        L = hypot(q[0] - p[0], q[1] - p[1]); ux, uz = (q[0] - p[0]) / L, (q[1] - p[1]) / L
        for x in range(min(p[0], q[0]) - 2, max(p[0], q[0]) + 3):
            for z in range(min(p[1], q[1]) - 2, max(p[1], q[1]) + 3):
                t = (x - p[0]) * ux + (z - p[1]) * uz; d = abs((x - p[0]) * uz - (z - p[1]) * ux)
                if d < .75 and (2 < t < ends + 1 or 2 < L - t < ends + 1):
                    for k in (1, 2, 3): S(x, y + k, z, 'air')
                    if g.air(x, y, z): S(x, y, z, 'stone_bricks')

    def house(x0, z0, x1, z1, h, along, timber=True, pitch=1.15, tiles=TILE):
        """Gabled building, inner floor at P. Stone below, timber frame above, smoking chimney."""
        for x, z in rect(x0, z0, x1, z1):
            edge = x in (x0, x1) or z in (z0, z1); corner = x in (x0, x1) and z in (z0, z1); S(x, P, z, mix(('spruce_planks', 1)) if not edge else 'cobblestone')
            for y in range(P + 1, P + h + 1):
                if not edge: S(x, y, z, 'air'); continue
                up = y > P + 4 and timber; s = (x - x0) if z in (z0, z1) else (z - z0); n = (x1 - x0) if z in (z0, z1) else (z1 - z0)
                beam = corner or up and (y in (P + 5, P + h) or s % 4 == 0 or min(s, n - s) in (1, 2) and y - P - 5 == min(s, n - s))
                ax = 'y' if corner or s % 4 == 0 and y != P + 5 and y != P + h else ('x' if z in (z0, z1) else 'z')
                S(x, y, z, f'dark_oak_log[axis={ax}]' if beam and timber else ('mushroom_stem' if up else WALL))
        mid = (x0 + x1) / 2 if along == 'z' else (z0 + z1) / 2; half = ((x1 - x0) if along == 'z' else (z1 - z0)) / 2 + 1
        f = lambda x, z: P + h + .6 + pitch * (half - abs((x if along == 'z' else z) - mid)) ** 1.03
        for x, z in rect(x0, z0, x1, z1):
            if (z in (z0, z1) if along == 'z' else x in (x0, x1)):
                for y in range(P + h, floor(f(x, z))): S(x, y, z, 'mushroom_stem' if timber else WALL)
        roof(g, rect(x0 - 1, z0 - 1, x1 + 1, z1 + 1), f, *tiles)

    def door(x, y, z, facing, kind='spruce'):
        S(x, y, z, f'{kind}_door[facing={facing},half=lower]'); S(x, y + 1, z, f'{kind}_door[facing={facing},half=upper]')

    # --- curtain wall and gate ---------------------------------------------------------------------------------------------
    RING = [(9, 48), (40, 43), (52, 6), (42, -44), (0, -60), (-42, -44), (-52, 6), (-40, 43), (-9, 48)]
    for a, b in zip(RING, RING[1:]): wall(a, b)
    SIZES = {(40, 43): (5.5, P + 14, 13), (52, 6): (6.5, P + 13, None), (42, -44): (5.5, P + 17, 15), (0, -60): (5, P + 14, 12), (-42, -44): (7, P + 20, 17), (-52, 6): (5.5, P + 15, 12), (-40, 43): (6.5, P + 14, None)}
    for (x, z), (r, t, c) in SIZES.items(): tower(x, z, r, t, c)
    for x, z in rect(-7, 42, 7, 51):
        for y in range(P - 7, P + 16):
            d = abs(x); inside = 43 <= z <= 50 and d <= 6
            if y > P and d <= 2 and y - P <= arch(d, 2, 4): S(x, y, z, 'air')
            elif P + 9 < y < P + 15 and inside: S(x, y, z, 'air')
            else: S(x, y, z, 'polished_andesite' if y == P + 8 and not inside else WALL)
        if z in (42, 51) or x in (-7, 7):
            S(x, P + 16, z, 'stone_bricks')
            if (x + z) % 4 < 2: S(x, P + 17, z, 'stone_bricks'); S(x, P + 18, z, 'stone_brick_slab')
    for sx in (-9, 9): tower(sx, 49, 5, P + 13, 11)
    for x in range(-2, 3):
        for y in range(P + 5, P + 9): S(x, y, 50, 'iron_bars')
        for z in range(42, 52): S(x, P, z, mix(('cobblestone', 2), ('andesite', 1)))
    for x in (-4, 4): window(g, x, P + 11, 51, 'south', 0, 2, 'iron_bars', 'polished_andesite')
    for x in (-1, 0, 1):
        for y in range(P + 10, P + 15): S(x, y, 52, 'blue_wool' if y > P + 10 or x == 0 else 'air')
    for y in (P + 12, P + 13): S(0, y, 52, 'yellow_wool')
    for sx in (-1, 1): S(sx * 3, P + 3, 52, 'polished_andesite'); S(sx * 3, P + 2, 52, 'lantern[hanging=true]')
    for a, b in zip(RING, RING[1:]): passage(a, b, P + 10, 8)
    passage((-9, 48), (9, 48), P + 10, 8); passage((-9, 47), (9, 47), P + 10, 8)
    # bridge and road
    for z in range(52, 68):
        crown = P - 2 - 8 * (1 - sqrt(max(0, 1 - ((z - 59.5) / 5.2) ** 2))) if abs(z - 59.5) < 5.2 else -99
        for x in range(-4, 5):
            for y in range(max(P - 13, ceil(crown)), P + 1): S(x, y, z, WALL if abs(x) > 3 or y < P else mix(('cobblestone', 2), ('andesite', 1), ('gravel', 1)))
            for y in range(P + 1, P + 5): S(x, y, z, 'air')
            if abs(x) == 4: S(x, P + 1, z, 'stone_bricks' if z % 5 else 'chiseled_stone_bricks'); S(x, P + 2, z, 'stone_brick_slab' if z % 5 else 'lantern')
    for z in range(68, M):
        t = road(z) if z < 98 else 0; bend = round(6 * sin(max(0, z - 97) / 14))
        for x in range(bend - 3, bend + 4):
            if abs(x - bend) == 3 and rnd() < .4: continue
            y = floor(t); S(x, y, z, mix(('gravel', 2), ('cobblestone', 2), ('andesite', 2), ('coarse_dirt', 1))); S(x, y + 1, z, 'cobblestone_slab' if t % 1 >= .5 else 'air')

    for z in range(70, M - 3, 7):  # lamps up the road
        bend = round(6 * sin(max(0, z - 97) / 14))
        for x in (bend - 5, bend + 5): y = floor(ground(x, z)); [S(x, y + q, z, 'spruce_fence') for q in (1, 2, 3)]; S(x, y + 4, z, GLOW)
    # --- terrace ------------------------------------------------------------------------------------------------------------------
    for x, z in rect(-31, -43, 31, 13):
        e = min(x + 31, 31 - x, z + 43, 13 - z)
        for y in range(P - 2, K + 1): S(x, y, z, 'polished_andesite' if y == K and e < 2 else WALL if e < 2 else mix(('polished_andesite', 3), ('andesite', 3), ('stone_bricks', 2)) if y == K else 'dirt')
        for y in range(K + 1, K + 5): S(x, y, z, 'air')
        if e == 0 and not (abs(x) < 8 and z == 13):
            s_ = x if z in (-43, 13) else z; S(x, K + 1, z, 'stone_bricks' if s_ % 6 == 0 else 'stone_brick_wall'); S(x, K + 2, z, ('lantern' if s_ % 12 == 0 else 'stone_brick_slab') if s_ % 6 == 0 else 'air')
    for z in range(-43, 14):
        for sx in (-32, 32):
            if z % 6 == 0:
                for y in range(P - 2, K): S(sx, y, z, WALL)
                S(sx, K, z, f"stone_brick_stairs[facing={'east' if sx < 0 else 'west'}]")
    for k in range(6):
        for x in range(-9, 10):
            for y in range(P - 1, K - k): S(x, y, 14 + k, WALL)
            S(x, K - k, 14 + k, 'smooth_quartz_stairs[facing=north]' if abs(x) < 8 else 'stone_bricks')
        for sx in (-9, 9): S(sx, K - k + 1, 14 + k, 'stone_bricks' if k in (0, 5) else 'stone_brick_wall')
    for sx in (-9, 9): S(sx, K + 2, 14, 'lantern'); S(sx, P + 3, 19, 'lantern')
    # --- the King's House: a four-poster bed ---------------------------------------------------------------------------------
    PX, ZF, ZB = 20, 6, -35
    CLOTH = ('light_blue_terracotta', 'cyan_terracotta', 'gray_terracotta'); TRIM = 'yellow_terracotta'
    for x, z in rect(-17, -34, 17, 1):
        edge = abs(x) == 17 or z in (-34, -33, 0, 1)
        for y in range(K - 2, C + 1):
            fl = {F: 'polished_andesite', F + 14: 'spruce_planks', F + 25: 'spruce_planks'}.get(y)
            S(x, y, z, PALE if edge or y < F else fl or 'air')
    def pleat(x, z, out, s, y, k=5.0):
        d = 1.25 * sin(2 * pi * s / k) + .35 * sin(s * .7); n = round(d) + 1
        for i in range(n + 1): S(x + out[0] * i, y, z + out[1] * i, (GLOW if (x + z) % 2 else TRIM) if y in (K + 2, C - 7) else CLOTH[2 - min(2, i)])
    for y in range(K + 1, C):
        for s in range(ZB, ZF + 1):
            for sx in (-1, 1): pleat(sx * 18, s, (sx, 0), s, y)
        tie = K + 13; t = (y - tie) / (C - tie) if y > tie else (tie - y) / (tie - K)
        w = 13.5 - 12.5 * t ** .62 if y > tie else 13.5 - 3.5 * t
        for x in range(-19, 20):
            if abs(x) > w:
                u = (abs(x) - w) / (19.5 - w); d = round(1.3 * sin(2 * pi * 2.5 * u)) + 1
                for i in range(d + 1): S(x, y, ZF - 1 + i, (GLOW if (x + z) % 2 else TRIM) if y in (tie, tie + 1, K + 2) else CLOTH[2 - min(2, i)])
    def post(cx, cz):
        prof = [(0, 6.4), (3, 6.4), (4, 5.4), (6, 4.7), (13, 4.4), (14, 5.6), (16, 5.6), (17, 4.5), (28, 4.2), (29, 5.4), (30, 5.4), (31, 4.6), (C - K + 3, 4.6), (C - K + 4, 5.4), (C - K + 5, 3.4), (C - K + 7, 2.6)]
        for y in range(K - 6, C + 8):
            k = y - K; r = 6.6 if k < 0 else next(lerp(a[1], b[1], (k - a[0]) / (b[0] - a[0])) for a, b in zip(prof, prof[1:]) if a[0] <= k <= b[0])
            for x, z in disc(cx, cz, r):
                d = hypot(x - cx, z - cz)
                if d > 2.9 or k < 1 or k > C - K - 1: S(x, y, z, 'smooth_quartz' if r > 5.3 and k > 6 else PALE)
                else: S(x, y, z, 'air')
        for x in range(-5, 6):
            for y in range(-5, 6):
                for z in range(-5, 6):
                    if hypot(x, y, z) < 4.3: S(cx + x, C + 11 + y, cz + z, 'smooth_quartz' if y != 0 else GLOW)
        S(cx, C + 16, cz, 'gold_block'); S(cx, C + 17, cz, 'lightning_rod')
        y0 = F - 14 if cx < 0 and cz < 0 else F - 1; spiral(cx, cz, 2.9, y0, F + 25, atan2(-1 if cz > 0 else 1, -copysign(1, cx)) - (2 * (F - y0) + 1) * pi / 7)
        for y in range(K + 8, C - 4, 7):
            for sx, sz in ((1, 0), (0, 1)):
                ox, oz = copysign(1, cx) * sx, copysign(1, cz + 14) * sz
                for d in range(2, 6):
                    for q in (0, 1): S(cx + ox * d, y + q, cz + oz * d, 'air')
    # canopy
    x0, x1, z0, z1 = -26, 26, -42, 12; mz, hx, hz = -15, 26, 27
    for x, z in rect(x0, z0, x1, z1):
        e = min(x - x0, x1 - x, z - z0, z1 - z); S(x, C, z, 'dark_oak_planks' if e > 1 else 'stripped_dark_oak_wood'); S(x, C + 1, z, (GLOW if (x + z) % 4 == 0 else 'smooth_quartz') if e == 0 else 'dark_oak_planks')
        if e == 0:
            s = x if z in (z0, z1) else z - mz; drop = 3 + round(2 * abs(cos(pi * s / 8.0)))
            for k in range(1, drop + 1): S(x, C - k, z, TRIM if k in (1, drop) else CLOTH[0])
            if drop == 5 and s % 8 == 0: S(x, C - 6, z, 'gold_block'); S(x, C - 7, z, GLOW)
        elif x % 6 == 0 or z % 6 == 0: S(x, C - 1, z, 'dark_oak_slab[type=top]')
    roof(g, rect(x0, z0, x1, z1), lambda x, z: C + 2 + 19 * max(0, 1 - max(abs(x) / (hx + 1), abs(z - mz) / (hz + 1))) ** 1.5, QUILT)
    for cx in (-PX, PX):
        for cz in (ZF, ZB): post(cx, cz)
    for y in range(C + 17, C + 24):
        r = {C + 17: 3.2, C + 18: 2.9, C + 23: 2.9}.get(y, 2.4)
        for x, z in disc(0, mz, r): S(x, y, z, ('smooth_quartz' if y in (C + 17, C + 18, C + 23) or 2 in (abs(x), abs(z - mz)) and abs(x) != abs(z - mz) and abs(x) * abs(z - mz) else 'air'))
    roof(g, disc(0, mz, 3.6), lambda x, z: C + 24 + 7 * max(0, 1 - hypot(x, z - mz) / 4.1) ** 1.3, QUILT); S(0, C + 31, mz, 'gold_block'); S(0, C + 32, mz, 'lightning_rod'); S(0, C + 19, mz, 'soul_lantern')
    # front
    DARK = 'gray_stained_glass_pane' if p.dream else 'yellow_stained_glass_pane'; LIT = 'yellow_stained_glass_pane'
    window(g, 0, F + 1, 1, 'south', 2, 5, 'air', 'smooth_quartz', deep=2)
    for x in range(-2, 3): S(x, F + 7, 0, 'dark_oak_trapdoor[facing=south,open=true]') if abs(x) < 2 else None
    SILLQ = 'smooth_quartz'
    window(g, 0, F + 16, 1, 'south', 3, 7, LIT, SILLQ, mullion='quartz_pillar')
    for x in (-9, 9):
        window(g, x, F + 3, 1, 'south', 1, 6, DARK, SILLQ); window(g, x, F + 17, 1, 'south', 1, 5, DARK, SILLQ)
    for x in range(-5, 6):
        for z in (2, 3, 4): S(x, F + 14, z, 'smooth_quartz'); S(x, F + 13, z, 'quartz_stairs[facing=north,half=top]') if z == 4 or abs(x) in (4, 5) else None
        S(x, F + 15, 4, 'polished_diorite' if abs(x) == 5 else 'diorite_wall')
    for z in (2, 3): S(-5, F + 15, z, 'diorite_wall'); S(5, F + 15, z, 'diorite_wall')
    for x in range(-17, 18):
        for z in range(2, 8):
            for y in range(K, F + 1): S(x, y, z, 'polished_andesite' if y == F else PALE)
    for k in range(3):
        for x in range(-9 + 0, 10): S(x, F - k, 8 + k, 'smooth_quartz_stairs[facing=north]'); [S(x, y, 8 + k, 'stone_bricks') for y in range(K - 1, F - k)]
    for sx in (-1, 1):
        for y in range(F + 1, F + 4): S(sx * 5, y, 6, 'polished_andesite' if y < F + 3 else 'lantern')
    # sides and headboard
    for sx, out in ((-17, 'west'), (17, 'east')):
        for z in (-28, -20, -12, -4):
            for y0, h in ((F + 4, 5), (F + 17, 3)):
                for i in range(-2, 3):
                    for y in range(y0 - 1, y0 + h + 3):
                        for d in range(1, 5): S(sx + copysign(d, sx), y, z + i, 'air')
                for i in (-3, 3):
                    for y in range(y0 - 2, y0 + h + 4): S(sx + copysign(1, sx), y, z + i, 'smooth_quartz')
                for i in range(-3, 4): S(sx + copysign(1, sx), y0 - 2, z + i, 'smooth_quartz'); S(sx + copysign(1, sx), y0 + h + 3, z + i, 'smooth_quartz'); S(sx + copysign(2, sx), y0 + h + 3, z + i, f'quartz_stairs[facing={OPP[out]},half=top]')
                window(g, sx, y0, z, out, 1, h, DARK, SILLQ)
    for x in range(-19, 20):
        top = C - 6 - round(9 * (x / 19) ** 2) + (3 if abs(x) < 7 else 0)
        for y in range(K - 6, top + 1):
            rib = abs(x) % 6 == 0; S(x, y, -35, PALE)
            if rib or y > top - 2 or y < K + 3: S(x, y, -36, 'smooth_quartz' if y > K + 6 else PALE)
            if y > top - 1: S(x, y, -37, 'gold_block' if x % 4 == 0 else 'smooth_quartz')
    window(g, 0, F + 3, -35, 'north', 2, 8, DARK, SILLQ, deep=3, mullion='quartz_pillar')
    for x in (-9, 9): window(g, x, F + 4, -35, 'north', 1, 6, DARK, SILLQ, deep=3); window(g, x, F + 17, -35, 'north', 1, 3, DARK, SILLQ, deep=3)
    for a in range(-5, 6):
        for b in range(-5, 6):
            d = hypot(a, b)
            if d < 5.3:
                for z in (-36, -35, -34, -33): S(a, F + 20 + b, z, 'air')
                S(a, F + 20 + b, -36 if d > 4.2 else -35, 'smooth_quartz' if d > 4.2 or d < 1 else ('quartz_pillar' if a == 0 or b == 0 else ('light_blue_stained_glass_pane' if (a + b) % 2 else 'blue_stained_glass_pane')))
    # rooms of the King's House
    for x, z in rect(-16, -32, 16, -1):
        S(x, F, z, ('polished_diorite' if (x // 2 + z // 2) % 2 else 'polished_andesite') if abs(x) > 2 else ('blue_wool' if abs(x) < 2 else 'yellow_terracotta'))
    for sx in (-1, 1):
        for z in (-28, -22, -16, -10, -4):
            for y in range(F + 1, F + 14): S(sx * 9, y, z, 'chiseled_quartz_block' if y in (F + 1, F + 10) else 'quartz_pillar')
            for dx, dz, f in ((1, 0, 'west'), (-1, 0, 'east'), (0, 1, 'north'), (0, -1, 'south')): S(sx * 9 + dx, F + 10, z + dz, f'quartz_stairs[facing={f},half=top]')
            S(sx * 6, F + 1, z + 3, 'polished_andesite'); S(sx * 6, F + 2, z + 3, 'andesite_wall'); S(sx * 6, F + 3, z + 3, 'standing_candle')
    for z in (-28, -22, -16, -10, -4):
        for x in range(-16, 17):
            drop = 0 if abs(x) > 9 else round(3 * (x / 9) ** 4); S(x, F + 13, z, 'dark_oak_log[axis=x]')
            for k in range(1, drop + 1): S(x, F + 13 - k, z, 'dark_oak_planks')
    for z in (-25, -13):
        for k in range(4): S(0, F + 13 - k, z, 'chain')
        for x, q in disc(0, z, 2.4):
            if hypot(x, q - z) > 1.6: S(x, F + 9, q, 'dark_oak_fence'); S(x, F + 10, q, 'candle[candles=3,lit=true]')
            elif x == 0 or q == z: S(x, F + 9, q, 'dark_oak_fence')
    for x, z in rect(-4, -32, 4, -29): S(x, F + 1, z, 'polished_diorite')
    for x in range(-4, 5): S(x, F + 1, -28, 'polished_diorite_stairs[facing=north]')
    S(0, F + 2, -30, 'dark_oak_stairs[facing=south]'); S(-1, F + 2, -30, 'dark_oak_trapdoor[facing=west,open=true]'); S(1, F + 2, -30, 'dark_oak_trapdoor[facing=east,open=true]')
    for sx in (-1, 1): S(sx * 3, F + 2, -31, 'standing_candle')
    for z in range(-24, -7):
        for x in (12, 13): S(x, F + 1, z, 'dark_oak_slab[type=top]' if z % 5 else 'dark_oak_planks'); S(x, F + 2, z, ('candle[lit=false]', 'flower_pot', 'air', 'cake', 'air')[(z * 3 + x) % 5])
        if z % 2 == 0: S(11, F + 1, z, 'spruce_stairs[facing=west]'); S(14, F + 1, z, 'spruce_stairs[facing=east]')
    for z in range(-19, -12):
        for y in range(F + 1, F + 14): S(-16, y, z, 'polished_andesite' if y < F + 6 else 'stone_bricks')
        if -18 <= z <= -14:
            for y in range(F + 1, F + 5): S(-16, y, z, 'air'); S(-17, y, z, 'deepslate_bricks')
            S(-16, F + 1, z, 'campfire[lit=true]' if z in (-17, -16, -15) else 'polished_deepslate')
        S(-15, F + 6, z, 'smooth_quartz_slab[type=top]')
    S(-13, F + 1, -16, 'spruce_stairs[facing=east]')
    U = F + 14  # upper floor: gallery at the front, queen west, study east
    for x in range(-16, 17):
        for y in range(U + 1, U + 11):
            S(x, y, -11, 'calcite' if y > U + 3 and (x + z) % 6 else 'stripped_spruce_log' if y > U + 3 else 'spruce_planks')
    for z in range(-32, -11):
        for y in range(U + 1, U + 11):
            for x in (-3, 3): S(x, y, z, 'calcite' if y > U + 3 and (x + z) % 6 else 'stripped_spruce_log' if y > U + 3 else 'spruce_planks')
    for x, z in ((-10, -11), (10, -11), (0, -11)):
        for y in (1, 2, 3): [S(x + i, U + y, z, 'air') for i in ((0,) if x else (-1, 0, 1))]
    for sx in (-3, 3): S(sx, U + 1, -26, 'air'); S(sx, U + 2, -26, 'air')
    for x, z in rect(-15, -9, 15, -2): S(x, U, z, 'blue_wool' if abs(z + 5.5) < 2 else ('dark_oak_planks'))
    S(0, U + 1, -3, 'dark_oak_stairs[facing=north]'); S(2, U + 1, -3, 'spruce_fence'); S(2, U + 2, -3, 'lantern'); S(-2, U + 1, -3, 'blue_wool')
    for x in range(-3, 4):
        for y in range(U + 2, U + 10):
            if not g.air(x, y, 0): S(x, y, -1, 'light[level=15]')
    for x in range(-14, 15, 7): S(x, U + 10, -6, 'chain'); S(x, U + 9, -6, 'lantern[hanging=true]')
    # study
    for z in range(-32, -11):
        for y in range(U + 1, U + 8):
            if z % 8 not in (3, 4, 5): S(16, y, z, 'dark_oak_log' if z % 8 == 2 else 'bookshelf')
    for x in range(5, 16):
        for y in range(U + 1, U + 8): S(x, y, -32, 'dark_oak_log' if x % 4 == 0 else 'bookshelf')
    for x, z in rect(8, -24, 11, -20): S(x, U, z, 'red_wool')
    for z in (-23, -22, -21): S(9, U + 1, z, 'dark_oak_slab[type=top]')
    S(9, U + 2, -22, 'candle[candles=3,lit=true]'); S(9, U + 2, -21, 'lectern[facing=east]'); S(10, U + 1, -22, 'spruce_stairs[facing=east]')
    # queen's room, kept as she left it
    for x, z in rect(-14, -29, -8, -22): S(x, U, z, 'white_wool')
    for dx in (0, 1):
        S(-12 + dx, U + 1, -29, 'light_blue_bed[facing=north,part=head]'); S(-12 + dx, U + 1, -28, 'light_blue_bed[facing=north,part=foot]')
    for px, pz in ((-13, -30), (-10, -30), (-13, -27), (-10, -27)):
        for y in range(U + 1, U + 5): S(px, y, pz, 'dark_oak_fence')
    for x, z in rect(-13, -30, -10, -27): S(x, U + 5, z, 'blue_wool')
    for z in (-30, -27): S(-14, U + 1, z, 'barrel[facing=up]'); S(-14, U + 2, z, 'candle[lit=true]' if z == -30 else 'potted_blue_orchid')
    S(-5, U + 1, -20, 'loom[facing=west]'); S(-5, U + 1, -19, 'chest[facing=west]'); S(-9, U + 10, -24, 'chain'); S(-9, U + 9, -24, 'lantern[hanging=true]')
    for x in range(-14, 15, 7):
        for z in range(-30, 0, 6):
            for y in (F + 5, U + 5):
                if g.air(x, y, z): S(x, y, z, f'light[level={13 if y > U else 11}]')
    for z in range(-32, 0):  # ceiling beams and wall ribs upstairs, hangings in the hall
        for x in range(-16, 17):
            if z % 5 == 0 and g.air(x, U + 10, z): S(x, U + 10, z, 'stripped_dark_oak_log[axis=x]')
    for sx, face in ((-16, 'east'), (16, 'west')):
        for z in (-24, -16, -8):
            if sx < 0 and z == -16: continue
            for y in range(F + 4, F + 12):
                for d in (-1, 0, 1):
                    if y > F + 4 or d == 0: S(sx, y, z + d, 'yellow_terracotta' if y in (F + 5, F + 11) else ('blue_wool' if d else 'cyan_wool'))
    for x in (-15, -8, 8, 15): S(x, U + 1, -10, 'polished_andesite'); S(x, U + 2, -10, 'potted_blue_orchid' if x % 2 else 'candle[candles=3,lit=true]')
    for z in (-18, -16, -14): S(-15, U + 1, z, 'chest[facing=east]' if z != -16 else 'barrel[facing=up]')
    for x in (-14, -12, -10): S(x, U + 1, -12, 'bookshelf'); S(x, U + 2, -12, 'bookshelf')
    S(-15, U + 1, -20, 'white_wool'); S(-15, U + 1, -21, 'spruce_stairs[facing=west]'); S(-6, U + 1, -31, 'spruce_stairs[facing=north]'); S(-5, U + 1, -31, 'dark_oak_slab[type=top]'); S(-5, U + 2, -31, 'candle[lit=true]')
    for x, z in ((6, -14), (7, -14), (6, -15), (13, -14)): S(x, U + 1, z, 'chiseled_bookshelf[facing=south]'); S(x, U + 2, z, 'lantern' if x == 13 else 'bookshelf')
    for x, z in rect(6, -30, 14, -28): S(x, U, z, 'cyan_wool')
    S(10, U + 1, -29, 'cartography_table'); S(12, U + 1, -29, 'spruce_stairs[facing=east]')
    for s in (-1, 1):  # from hall and gallery into the bedposts
        for y in (F, U):
            for x in range(15, 20):
                for z in range(0, 6):
                    for q in range(0, 5): S(s * x, y + q, z, PALE) if hypot(x - 20, z - 6) > 2.9 else None
            for x, z in rect(16, -1, 18, 5): [S(s * x, y + q, z, 'air') for q in (1, 2, 3)]
            for x, z in ((19, -32), (19, -31), (18, -30), (17, -30)): [S(s * x, y + q, z, PALE) for q in range(5)]
            for x, z in rect(16, -33, 18, -31): S(s * x, y, z, PALE); [S(s * x, y + q, z, 'air') for q in (1, 2, 3)]

    # --- courtyard ----------------------------------------------------------------------------------------------------------
    for x, z in rect(-46, 14, 46, 46):
        if floor(ground(x, z)) == P and hypot(x, z) < 60 and g.air(x, P + 2, z):
            d = min(abs(x) - 2.6, abs(hypot(x, z - 27) - 8) - 1.5, max(abs(z - 21) - 1.6, abs(x) - 32)) + n3[x + M, z + M]
            if d < .4: S(x, P, z, mix(('gravel', 3), ('cobblestone', 2), ('andesite', 2), ('coarse_dirt', 1))); S(x, P + 1, z, 'air')
    for x, z in disc(0, 27, 4):
        d = hypot(x, z - 27); S(x, P, z, 'stone_bricks'); S(x, P + 1, z, 'stone_brick_stairs[facing=%s]' % toward(-x, 27 - z) if d > 3.3 else 'water')
    for y in range(P + 1, P + 5): S(0, y, 27, 'chiseled_stone_bricks' if y == P + 1 else 'stone_brick_wall')
    S(0, P + 5, 27, 'polished_andesite'); S(0, P + 6, 27, 'lantern')
    house(-44, 12, -34, 32, 8, 'z')  # kitchen and stable
    for z in (16, 28): door(-34, P + 1, z, 'west')
    for z in (14, 20, 24, 30):
        for y in (P + 6, P + 7): S(-34, y, z, 'glass_pane')
        if z in (20, 24): S(-34, P + 2, z, 'glass_pane'); S(-34, P + 3, z, 'glass_pane')
    for z in range(13, 32): S(-43, P + 1, z, ('smoker[facing=east]', 'barrel[facing=east]', 'crafting_table', 'furnace[facing=east]', 'cauldron')[z % 5]) if z < 23 else S(-43, P + 1, z, 'hay_block')
    for z in (15, 21, 27): S(-39, P + 8, z, 'chain'); S(-39, P + 7, z, 'lantern[hanging=true]')
    for y in range(P + 8, P + 21): [S(x, y, z, FOOT) for x in (-43, -42) for z in (17, 18)]
    S(-43, P + 21, 17, 'campfire[lit=true]')
    house(33, 14, 43, 32, 9, 'z', timber=False, pitch=1.6)  # chapel
    for z in (18, 23, 28): window(g, 33, P + 3, z, 'west', 1, 3, 'light_blue_stained_glass_pane', 'polished_andesite')
    window(g, 38, P + 9, 32, 'south', 1, 3, 'blue_stained_glass_pane', 'polished_andesite'); door(38, P + 1, 14, 'south', 'dark_oak'); S(38, P + 3, 14, 'polished_andesite')
    for z in range(18, 28, 2): [S(x, P + 1, z, 'spruce_stairs[facing=north]') for x in (35, 36, 37, 39, 40, 41)]
    for x in range(36, 41): S(x, P + 1, 30, 'smooth_quartz'); S(x, P + 2, 30, 'candle[candles=2,lit=true]' if x % 2 else 'air')
    for z in (17, 23, 29): S(38, P + 12, z, 'lantern[hanging=true]')
    Q = ('blue_wool', 'cornflower', 'white_tulip', 'pink_tulip', 'azure_bluet', 'allium')  # a garden sewn like a quilt
    for x, z in rect(11, 23, 29, 35):
        if (x - 11) % 6 == 0 or (z - 23) % 6 == 0: S(x, P + 1, z, LEAF('oak') if not ((x - 14) % 6 == 0 or (z - 26) % 6 == 0) else 'air')
        else: S(x, P, z, 'grass_block'); S(x, P + 1, z, Q[1 + ((x - 11) // 6 + (z - 23) // 6 * 2) % 5])
    oak(-20, 24, P + 1, 6, 4.3); oak(-24, 37, P + 1, 5, 3.6, 'birch'); oak(22, -49, P + 1, 5, 3.4); oak(-38, -20, P + 1, 6, 3.8, 'birch'); oak(39, -24, P + 1, 6, 4)
    for x, z in ((-16, 18), (16, 18), (-8, 38), (8, 38), (-27, 18), (28, 18)):
        for y in (1, 2, 3): S(x, P + y, z, 'spruce_fence')
        S(x, P + 4, z, 'lantern')
    for k in range(700):
        x, z = int(rnd() * 236) - 118, int(rnd() * 236) - 118; y = floor(ground(x, z)); r = hypot(x, z)
        if r > 72 and abs(x) > 11 and lake(x, z) > 1.35 and (y < 7 or r > 100) and n2[x + M, z + M] + n1[x + M, z + M] > -.35 and hypot(x, z) > 72: spruce(x, z, 7 + int(rnd() * 9))
    # stairs to the wall walk
    for k in range(10):
        for z in (40, 41): S(14 + k, P + 1 + k, z, 'stone_brick_stairs[facing=east]'); [S(14 + k, y, z, WALL) for y in range(P + 1, P + 1 + k)]; [S(14 + k, P + 2 + k + q, z, 'air') for q in range(3)]

    # water gate: from the lake through the cliff to the west tower
    for x in range(-88, -47):
        for dz in range(-4, 5):
            z = 6 + dz; roof_ = 2 + sqrt(max(0, 9 - dz * dz)) if abs(dz) <= 3 else 0; cliff = ground(x, z) > 1
            for y in range(-4, 8):
                if not cliff and x < -72: continue
                if abs(dz) <= 2 and y <= roof_ and x < -50: S(x, y, z, 'water' if y < 0 and x < -58 else 'air' if y >= 1 or x < -58 else 'cobblestone')
                elif abs(dz) <= 3 and y <= roof_ + 1 or y < 1: S(x, y, z, FOOT)
            if x % 7 == 0 and cliff and x < -50: S(x, 4, z, 'lantern[hanging=true]') if dz == 0 else None
    mouth = next(x for x in range(-90, -50) if ground(x, 6) > 1)
    for dz in range(-4, 5):
        for y in range(-4, 9):
            inside = abs(dz) <= 2 and y <= 2 + sqrt(9 - dz * dz)
            if not inside: S(mouth, y, 6 + dz, 'stone_bricks' if y < 8 or dz % 2 == 0 else 'air'); S(mouth + 1, y, 6 + dz, 'stone_bricks')
            elif y >= 3: S(mouth + 1, y, 6 + dz, 'iron_bars')
    for y in range(1, P + 4):
        for x, z in disc(-52, 6, 3.2): S(x, y, z, 'air')
    spiral(-52, 6, 2.6, 1, P + 1)
    for x in range(-56, -51): [S(x, y, 6, 'air') for y in (2, 3)] if x < -53 else None
    # --- below: cellar, pantry, and three ways in that somebody has to open ---
    def tunnel(points):
        line = [tuple(round(a[i] + (b[i] - a[i]) * k / n) for i in range(3)) for a, b in zip(points, points[1:]) for n in [int(max(abs(b[0] - a[0]), abs(b[2] - a[2])))] for k in range(n + 1)]
        for x, y, z in line:
            for i in range(-2, 3):
                for j in range(-2, 3): [S(x + i, y + q, z + j, FOOT) for q in range(-1, 4)]
        for n, (x, y, z) in enumerate(line):
            for i in (-1, 0, 1):
                for j in (-1, 0, 1): [S(x + i, y + q, z + j, 'air') for q in range(3)]
            if n % 7 == 3: S(x, y + 3, z, 'lantern[hanging=true]')
    def bolt(x, y, z, facing):
        for t in (-1, 0, 1): [S(x + (0 if facing in ('east', 'west') else t), y + q, z + (t if facing in ('east', 'west') else 0), 'stone_bricks') for q in (0, 1, 2)]
        for q, half in ((0, 'lower'), (1, 'upper')): S(x, y + q, z, 'air' if p.dream else f'iron_door[facing={facing},half={half}]')
    g0.hollow(M - 14, 17, M - 31, M + 14, 23, M - 7, 'stone_bricks' if not p.dream else 'lavender_brick', floor='spruce_planks'); S(-14, 9, -31, 'stone_bricks')
    tunnel([(-46, 1, 6), (-39, 1, 6), (-24, 10, 6), (-24, 10, -12), (-13, 10, -12)]); y0 = floor(ground(84, -20)) + 1; tunnel([(82, y0, -20), (68, 1 if y0 < 2 else y0, -20), (54, 10, -20), (13, 10, -20)]); bolt(-44, 1, 6, 'east'); bolt(36, 10, -20, 'west')
    g0.box(M - 13, 18, M - 30, M + 13, 22, M - 8, 'air'); [S(x, y, 6, 'air') for x in (-49, -48) for y in (1, 2, 3)]
    for x in range(82, 98):
        for z in (-21, -20, -19): yy = floor(ground(x, -20)) + 1; S(x, yy - 1, z, 'cobblestone'); [S(x, yy + q, z, 'air') for q in range(4)]
    for x, y, z in ((-14, 10, -30), (-15, 10, -31), (-16, 10, -31), (-16, 10, -32), (-17, 10, -32), (-17, 10, -33), (-18, 10, -33), (-15, 10, -30), (-14, 10, -29), (-13, 10, -30)):
        S(x, y - 1, z, 'stone_bricks'); [S(x, y + q, z, 'air') for q in (0, 1, 2)]
    S(-18, 10, -33, 'stone_brick_slab[type=top]')
    for z in (-37, -36, -35, -34, -33):
        for q in range(1, 5): S(13, K + q, z, 'air')
    S(13, K + 1, -35, 'smooth_quartz_stairs[facing=south]'); S(13, F - 1, -34, 'smooth_quartz'); S(13, F, -34, 'smooth_quartz_stairs[facing=south]'); S(13, F, -33, 'smooth_quartz')
    for q in (1, 2): S(13, K + q, -36, 'air' if p.dream else f'iron_door[facing=south,half={"lower" if q == 1 else "upper"}]')
    G0 = lambda x, y, z: (x + M, y + 8, z + M); mark = lambda name, x, y, z: g0.mark(name, *G0(x, y, z))
    for x in (-10, -4, 4, 10): g0.shelf(*G0(x, 10, -30), 3, 4, 'south', mixed(('barrel[facing=south]', 4), ('hay_block', 1), ('white_wool', 1))); g0.hanging_lamp(*G0(x, 14, -19), 1)
    S(0, 10, -30, 'barrel[facing=up]'); S(0, 11, -30, 'ledger_shelf[facing=south]'); [S(x, 13, -28, 'lantern[hanging=true]') for x in (-2, 2)]; [S(x, 14, -28, 'chain') for x in (-2, 2)]; g0.table(*G0(-3, 10, -22), 6, 2, 'spruce'); g0.crates(*G0(9, 10, -11), 7); g0.crates(*G0(-9, 10, -25), 5)
    # hall: the closed curtain, the lamp, the table for two
    if p.dream:
        for x in range(-3, 4):
            for z in range(-20, -12): S(x, F + 1 + (2 if abs(x) < 3 else 0), z, 'dust_sheet'); [S(x, F + 1 + q, z, 'dust_sheet') for q in range(2) if abs(x) == 3 or z in (-20, -13)]
        mark('point:court_sheet', 0, F + 1, -11); mark('mob:courtier:5', -6, F + 1, -16); mark('mob:courtier:4', 6, F + 1, -16)
    else:
        for x in range(-2, 3): [S(x, y, 0, ('cyan_terracotta', 'gray_terracotta')[x % 2]) for y in range(F + 1, F + 9)]
        mark('boss:osbert', 0, F + 1, -24); mark('rematch:osbert', -13, F + 1, -29); mark('chest:kings_chest', 13, F + 1, -29); g0.table(*G0(-13, F + 1, -6), 2, 1, 'dark_oak')
    S(3, F + 1, -3, 'barrel[facing=up]'); S(3, F + 2, -3, 'queens_lamp'); S(0, F + 1, -3, 'dark_oak_stairs[facing=north]'); mark('point:queens_lamp', 2, F + 1, -4); mark('point:hall', 0, F + 1, -8) if not p.dream else None; S(-3, F + 1, -3, 'bed_knob[facing=south]') if not p.dream else None
    # chapel, kitchen and yard, lit and lived in
    for x, z in ((35, 17), (41, 17), (35, 29), (41, 29)): S(x, P + 1, z, 'standing_candle'); S(x, P + 6, z, 'lantern')
    [S(38, P + 1, z, 'blue_carpet') for z in range(15, 30)]; [S(x, P + 2, 31, 'potted_blue_orchid') for x in (36, 40)]; S(36, P + 1, 31, 'smooth_quartz'); S(40, P + 1, 31, 'smooth_quartz')
    g0.stove(*G0(-42, P + 1, 14), 'east', 'bricks', 7); g0.table(*G0(-40, P + 1, 18), 3, 1, 'spruce'); g0.table(*G0(-40, P + 1, 25), 3, 1, 'spruce'); g0.shelf(*G0(-39, P + 1, 31), 5, 3, 'north', mixed(('barrel[facing=north]', 3), ('hay_block', 1))); [S(x, P + 5, z, 'lantern') for x in (-43, -35) for z in (18, 26)]
    yard = [(-8, 24), (-14, 30), (-20, 34), (12, 40), (-24, 28), (4, 40)]
    for i, (x, z) in enumerate(yard): tea(g0, p, *G0(x, P + 1, z), 3) if p.dream else sleeper(g0, *G0(x, P + 1, z), 'north')
    hang(g0, p, -30 + M, -18 + M, P + 9, 22 + M); g0.market_stall(*G0(-12, P + 1, 38), 'north', (p.dye, 'white'), 'spruce' if not p.dream else 'cherry'); g0.crates(*G0(26, P + 1, 40), 6); g0.crates(*G0(-30, P + 1, 36), 5)
    for m, x, y, z in ((('mob:guest:4', 6, P + 1, 30), ('mob:guest:3', -6, P + 1, 33), ('mob:eider:3', 10, P + 1, 21), ('mob:host', 10, F + 1, -24)) if p.dream else (('mob:eider:3', 8, P + 1, 30), ('mob:bolster_hound', -10, P + 1, 28), ('mob:house_cat', 38, P + 1, 20), ('mob:overtired', -10, F + 15, -6), ('point:palace_cellar', 0, 10, -14), ('point:pantry', 0, 10, -28), ('point:stairs_below', -17, 10, -32), ('point:stairs_above', -17, F + 1, -32), ('chest:pantry', 10, 10, -26), ('chest:pantry', -39, P + 1, 29), ('chest:nightstand', 38, P + 1, 28), ('point:way_water', -71, 1, 5), ('point:way_cellar', 70, 1, -20), ('point:way_back', 13, F, -41), ('point:kings_chair', 0, F + 1, -5), ('point:window_chair', 4, F + 1, -6), ('chest:nightstand', -10, F + 15, -26), ('chest:kings_chest', 9, F + 15, -25), ('mob:mare', 0, P + 1, 36))): mark(m, x, y, z)
    mark('sign:Gone to bed. Please knock quietly, or not at all.', 0, F + 1, 9)
    if p.dream: return
    # invisible light washes curtains and windows, so that the bed reads from far away
    for y in (K + 5, K + 14, K + 23, C - 4):
        for z in range(-36, 10, 5): [S(x, y, z, 'light[level=15]') for x in (-24, 24) if g.air(x, y, z)]
        for x in range(-16, 17, 4): [S(x, y, z, 'light[level=15]') for z in (11, -41) if g.air(x, y, z)]
    panes = np.isin(g0.a, [i for i, n in enumerate(g0.names, 1) if n.startswith('yellow_stained_glass_pane')]); lit = g0.id('light[level=15]')
    for dx, dz in DIRS.values(): near = np.roll(panes, (dx, dz), (0, 2)) & np.isin(g0.a, [0, g0.id('air')]); g0.a[near] = lit
    # ivy, only under the open sky
    a = g0.a; solid = a > 1; open_ = ~np.maximum.accumulate(solid[:, ::-1], axis=1)[:, ::-1]; stone = np.isin(a, [g0.id(b) for b in ('stone_bricks', 'andesite', 'cracked_stone_bricks', 'cobblestone', 'mossy_cobblestone', 'polished_andesite')]); XX, YY, ZZ = np.indices(a.shape, sparse=True)
    damp = (value_noise(XX + ZZ, YY * 1., 7, 9) + (P + 16 - YY) * .02 > .42) & (YY > P + 3) & (YY < P + 24) & (np.maximum(abs(XX - M), abs(ZZ - M + 14)) > 33)
    for f, (dx, dz) in DIRS.items(): i = np.nonzero(open_ & damp & np.roll(stone, (-dx, -dz), (0, 2))); g0.put(*i, f'vine[{f}=true]')


def way(id, x, y, z, facing):
    """A palace door that somebody has opened. Coordinates of the palace."""
    @build(id, (1, 2, 1), 'south', (-x, -y, -z))
    def door(g): [g.set(0, q, 0, f'iron_door[facing={facing},half={half},open=true]') for q, half in ((0, 'lower'), (1, 'upper'))]


way('way_water', -44, 1, 6, 'east'); way('way_cellar', 36, 10, -20, 'west'); way('way_back', 13, 23, -36, 'south')


@build('way_front', (5, 7, 1), 'south', (2, -25, 0))
def way_front(g): g.box(0, 0, 0, 4, 6, 0, 'air'); g.box(0, 6, 0, 4, 6, 0, 'cyan_terracotta'); g.set(2, 5, 0, 'lantern[hanging=true]')


# --- Lull after the vote ------------------------------------------------------------------------------------------------
def street(g, things):
    """Lines over the square, the main street and the walk in front of the dormitory. things: what hangs at this x."""
    g.box(65, 26, 98, 65, 31, 98, 'dustwood[axis=y]'); g.set(65, 32, 98, 'nightlight')
    for k in range(10): a = k * pi / 5; x, z = round(65 + cos(a) * 16), round(98 + sin(a) * 14); pole(g, x, 17, z, 7); festoon(g, (x, 24, z), (65, 31, 98), things(x), sag=1)
    for x in range(13, 122, 9):
        if 57 < x < 73: continue
        for z in (61, 76): pole(g, x, 21, z, 9)
        festoon(g, (x, 30, 61), (x, 30, 76), things(x))
    for x in range(30, 100, 14): pole(g, x, 26, 39, 9); festoon(g, (x, 35, 39), (x + 14, 35, 39), things(x)) if x < 86 else None


LULL = (130, 66, 120), 'south', (65, 16, 60)


@build('lull_keep', *LULL)
def lull_keep(g):
    street(g, lambda x: LAMPS)
    for x, y, z in ((60, 17, 104), (40, 21, 66), (92, 21, 66), (70, 26, 38)): g.mark('mob:watchman', x, y, z)


@build('lull_free', *LULL)
def lull_free(g):
    street(g, lambda x: FLAGS); ghost = again(g, lull, (65, 16, 60)); meadow(g, ghost, 8, 17, 79, 122, 118); meadow(g, ghost, 8, 21, 61, 122, 76)
    for x, y, z, m in ((60, 17, 104, 'guest:4'), (72, 17, 92, 'courtier:3'), (40, 21, 66, 'guest:4'), (92, 21, 66, 'guest:4'), (70, 26, 38, 'guest:3')): g.mark('mob:' + m, x, y, z)


@build('lull_share', *LULL)
def lull_share(g):
    sunny(g, again(g, lull, (65, 16, 60)), 65); street(g, lambda x: FLAGS if x > 65 else LAMPS)
    for x, y, z, m in ((74, 17, 104, 'guest:4'), (40, 21, 66, 'watchman'), (92, 21, 66, 'guest:4')): g.mark('mob:' + m, x, y, z)


# --- the King's bed -----------------------------------------------------------------------------------------------------------
from grid import Mat, choose  # noqa: E402


def patchwork(mats, cell=7, seam=None, seed=0):
    """Square patches with a seam. On walls the pattern runs on from the top."""
    def pick(g, x, y, z, r):
        u, v = x, z + y; a, b = u // cell, v // cell; k = ((a * 7 + b * 13 + seed + (a * b) % 5) % len(mats)).astype(int); out = choose(mats, k, g, x, y, z, r)
        if seam: m = (u % cell == 0) | (v % cell == 0); out[m] = g.id(seam)
        return out
    return Mat(pick, mats[0])


SLEEPY, WAKING = SimpleNamespace(quilts=('rose_quilt', 'sky_quilt', 'mint_quilt', 'plum_quilt', 'tea_quilt'), seam='white_wool', skin='cheek', rosy='rosy_cheek', hair='beard', cap=('plum_quilt', 'butter_plaster'), shirt=('white_wool', 'sky_quilt'), pillow=('white_wool', 'cloudstuff'), post=ramp(64, 170, 'stripped_cherry_log[axis=y]', 'candlewax_stone', 'butter_plaster'), trim='gold_block',
                                 folds=('magenta_wool', 'rose_quilt', 'pink_wool'), slat='cherry_planks', frame='stripped_cherry_log', star='nightlight', matt=('butter_plaster', 'white_wool')), \
                 SimpleNamespace(quilts=('dusty_blue_quilt', 'dusty_rose_quilt', 'dusty_grey_quilt', 'night_quilt'), seam='sheet', skin='sacking', rosy='dusty_rose_quilt', hair='mop_rope', cap=('dusty_blue_quilt', 'dusty_grey_quilt'), shirt=('sheet', 'ticking_plaster'), pillow=('sheet', 'ticking_plaster'), post=ramp(64, 170, 'dustwood[axis=y]', mix(('dustwood[axis=y]', 5), ('spruce_planks', 1)), 'stripped_spruce_log[axis=y]'), trim='weathered_copper',
                                 folds=('gray_wool', 'dusty_blue_quilt', 'light_gray_wool'), slat='spruce_planks', frame='dustwood', star='lantern[hanging=true]', matt=('ticking_plaster', 'sheet'))


def tube_along(g, pts, r0, r1, m, bands=None, every=5):
    """A thick, bent sausage through a list of points. bands: a second material that alternates along it."""
    P_ = np.array(pts, float); seg = np.linalg.norm(np.diff(P_, axis=0), axis=1); S = np.concatenate([[0], np.cumsum(seg)]); n = int(S[-1] / 1.2) + 2
    for i in range(n):
        t = i / (n - 1); s = t * S[-1]; c = [np.interp(s, S, P_[:, k]) for k in range(3)]; g.sphere(*c, r0 + (r1 - r0) * t, bands if bands and int(s) // every % 2 else m)


def curve(a, b, c, n=14): return [tuple((1 - t) ** 2 * p + 2 * t * (1 - t) * q + t * t * r for p, q, r in zip(a, b, c)) for t in np.linspace(0, 1, n)]


def teddy(g, x, y, z, s, fur, pad, eye='black_concrete', one_eye=False):
    """Sits, facing south."""
    b = lambda dx, dy, dz, r, m, q=1: g.sphere(x + dx * s, y + dy * s, z + dz * s, r * s, m, squash=q)
    for e in (-1, 1): b(e * 4.6, 2.6, 5, 2.9, fur); b(e * 4.6, 2.6, 7.6, 1.9, pad); b(e * 5.6, 8.6, 1.5, 2.3, fur); b(e * 6.6, 6.4, 3, 2.1, fur); b(e * 3.7, 19, -.4, 1.9, fur); b(e * 3.7, 19, .6, 1.1, pad)
    b(0, 6, 0, 5.4, fur, 1.1); b(0, 6, 2.2, 3.9, pad); b(0, 15, 0, 4.7, fur); b(0, 13.8, 3.6, 2.3, pad); b(0, 14.7, 5.4, .8, eye)
    for e in (-1, 1): one_eye and e > 0 or b(e * 1.9, 16.4, 4.1, .75, eye)


def slipper_big(g, x, y, z, m, lining, fluff, L=24):
    """A slipper somebody left, toe to the south."""
    g.where(x - 7, y, z, x + 7, y + 1, z + L, lambda X, Y, Z: ((X - x) / 6.4) ** 2 + ((Z - z - L / 2) / (L / 2)) ** 4 <= 1, 'toy_red' if fluff == 'cloudstuff' else 'dark_oak_planks')
    top = lambda Z: 9 * np.sqrt(np.clip((Z - z - 1) / (L * .8), 0, 1)) * np.sqrt(np.clip((z + L + .5 - Z) / 5, 0, 1)); shell = lambda X, Y, Z, k: ((X - x) / (6.6 - k)) ** 2 + ((Z - z - L / 2) / (L / 2 - k)) ** 4 <= 1
    g.where(x - 7, y + 2, z, x + 7, y + 12, z + L, lambda X, Y, Z: shell(X, Y, Z, 0) & (Y - y - 1 <= np.maximum(top(Z) * np.sqrt(np.clip(1 - ((X - x) / 8) ** 2, 0, 1)), 3)), m)
    g.where(x - 7, y + 2, z, x + 7, y + 10, z + L, lambda X, Y, Z: shell(X, Y, Z, 1.6) & (Y - y - 1 <= np.maximum(top(Z) * np.sqrt(np.clip(1 - ((X - x) / 8) ** 2, 0, 1)) - 1.8, 9 * (Z < z + L * .42))), 'air')
    g.where(x - 6, y + 2, z + 1, x + 6, y + 2, z + L - 1, lambda X, Y, Z: shell(X, Y, Z, 1.6), lining); g.sphere(x, y + 11, z + L * .62, 2.6, fluff)


def toy_block(g, x, y, z, s, m, face='toy_letters'):
    """An alphabet block with a letter on every side."""
    g.box(x, y, z, x + s - 1, y + s - 1, z + s - 1, m); g.hollow(x + 1, y + 1, z, x + s - 2, y + s - 2, z + s - 1, face, inside=face); g.box(x, y + 1, z + 1, x + s - 1, y + s - 2, z + s - 2, face)


KB = (184, 226, 144); KX, KG, KC = 90, 64, 66


@two('kings_bed', KB, (KX, KG, KC), points=('point:kings_dream', 'point:moon_door', 'point:moon_room', 'point:head_door', 'point:pillow_ring'))
def kings_bed(g, p):
    d, q = p.dream, SLEEPY if p.dream else WAKING; G, C = KG, KC; A = lambda y: G + y; rng = np.random.default_rng(11)
    quilt = patchwork(q.quilts, 8, q.seam, 3); stripes = lambda a, b, n=3: Mat(lambda g_, x, y, z, r: choose((a, b), ((x + z) // n % 2).astype(int), g_, x, y, z, r), a)
    # the ground it stands on
    g.where(0, G, 0, 183, G, 143, lambda X, _, Z: (np.hypot((X - KX) / 1.35, Z - C) < 62 + value_noise(X, Z, 9, 4) * 7), p.turf)
    g.where(0, G, 0, 183, G, 143, lambda X, _, Z: (value_noise(X, Z, 6, 8) > .25) & (np.hypot((X - KX) / 1.35, Z - C) < 60), p.way); g.path([(92, G, 143), (90, G, 130), (46, G, 122)], p.way, 6); g.path([(90, G, 130), (127, G, 120), (127, G, 96)], p.way, 5)
    # mattress and slats
    sup = lambda x, y, z, a, b, c, e=3.2: (lambda X, Y, Z: (abs(X - x) / a) ** e + (abs(Y - y) / b) ** e + (abs(Z - z) / c) ** e <= 1)
    g.where(12, A(17), C - 42, 165, A(31), C + 42, sup(88.5, A(24), C, 77, 7.4, 42, 7), stripes(*q.matt, 4)); [g.box(x, A(15), C - 41, x + 2, A(16), C + 41, q.slat) for x in range(16, 162, 7)]
    for z in (C - 42, C + 42): g.box(10, A(13), z - 1, 168, A(17), z + 1, q.frame + '[axis=x]')
    # pillows
    for (x, y, a, b, c), m in zip(((31, 38, 24, 9.5, 38), (25, 51, 16, 8.5, 31)), (stripes(*q.pillow[::-1], 5), stripes(q.pillow[0], q.pillow[0]))): g.where(x - a, A(y - b), C - c, x + a, A(y + b), C + c, sup(x, A(y), C, a, b, c, 2.7), m)
    # shoulders, and everything under the blanket as one landscape
    g.where(38, A(26), C - 31, 72, A(52), C + 31, lambda X, Y, Z: ((X - 55) / 17) ** 2 + ((Y - A(36)) / 14) ** 2 + (abs(Z - C) / 30) ** 2.6 <= 1, stripes(*q.shirt, 2))
    X, Z = np.meshgrid(np.arange(184), np.arange(144), indexing='ij'); hill = lambda x, z, rx, rz, h, e=1: h * np.cos(np.clip(np.hypot((X - x) / rx, (Z - z) / rz), 0, 1) * pi / 2) ** 2 ** e
    H = 31.5 + hill(102, C, 40, 38, 25) + hill(70, C, 26, 34, 13) + 1.1 * value_noise(X, Z, 9, 2) + .8 * np.sin((X + Z * .6) / 4.2)
    for s, lift in ((-1, 0), (1, 5)): H = np.maximum(H, 31.5 + (14 + lift * np.exp(-((X - 134) / 9) ** 2)) * np.exp(-((Z - C - s * 13) / 8.) ** 2) * np.clip((X - 104) / 22, 0, 1) + .6 * np.sin(X / 3.))
    edge = np.clip((41 - abs(Z - C)) / 7, 0, 1); H = 30 + (H - 30) * np.sqrt(edge); on = (X >= 58) & (X <= 163) & (abs(Z - C) <= 41); top = np.where(on, np.floor(G + H), 0).astype(int)
    for y in range(A(30), int(top.max()) + 1): i = np.nonzero(on & (y <= top)); g.put(i[0], np.full(i[0].size, y), i[1], quilt if y > A(29) else 'white_wool')
    fold = on & (X <= 66); [g.put(*(lambda i: (i[0], top[i] + k, i[1]))(np.nonzero(fold)), 'white_wool' if d else 'sheet') for k in (0, 1)]
    over = lambda x, z: int(top[int(x), int(z)])
    # the blanket hangs down to the ground, in folds. In front it is lifted where the way goes under
    out = lambda Y, S: 42 + 7.5 * np.clip((A(31) - Y) / 30, 0, 1) ** 1.4 + 1.7 * np.sin(S / 2.7 + .5 * np.sin(S / 11)) * np.clip((A(33) - Y) / 14, 0, 1)
    lifted = lambda X, Y: (Y < A(16 - ((X - 127) / 11) ** 2 * 16)); torn = lambda X, Y: ~d & (Y < A(3 + 9 * np.clip(value_noise(X * 1., Y * 0. + 3, 5, 6), 0, 1)))
    for s in (-1, 1): g.where(58, A(1), C - 52, 164, A(31), C + 52, lambda X, Y, Z: (Z - C) * s > 0) if False else g.where(58, A(1), C + (0 if s > 0 else -52), 164, A(31), C + (52 if s > 0 else 0), lambda X, Y, Z: ((o := out(Y, X + (s < 0) * 9)) >= (Z - C) * s) & ((Z - C) * s > o - 2.4) & ~lifted(X, Y) & ~torn(X, Y), quilt)
    g.where(160, A(1), C - 46, 174, A(30), C + 46, lambda X, Y, Z: ((o := out(Y, Z) + 121.5) >= X) & (X > o - 2.4) & (abs(Z - C) < 43 + (A(30) - Y) * .1) & ~torn(Z, Y), quilt)
    # the hem as a stair: a fold that runs up along the front
    for x in range(40, 99):
        k = (x - 40) / 2; y = A(1) + int(k); o = int(C + out(np.float64(y), np.float64(x)))
        for z in range(o + 1, o + 5): g.set(x, y - 1, z, q.seam); g.set(x, y, z, ('butter_plaster' if d else 'ticking_plaster') + f'_slab[type={"top" if k % 1 else "bottom"}]') if z < o + 4 else (g.set(x, y, z, q.quilts[0]), x % 6 == 0 and (g.set(x, y + 1, z, 'candlewax_stone_wall'), g.set(x, y + 2, z, 'nightlight' if d else 'lantern'))); [g.set(x, y + j, z, 'air') for j in (1, 2, 3) if z < o + 4]
        for j in range(2, 5): g.box(x, y - j, o + 1, x, y - j, o + 5 - j, q.quilts[x // 8 % 2])
    g.box(99, A(29), C + 38, 104, A(30), C + 47, quilt); g.box(99, A(31), C + 38, 104, A(35), C + 47, 'air'); peak = over(101, C + 8)
    for z in range(C + 38, C + 7, -1):  # and from the hem up over the hip
        y = round(A(30) + (peak - A(30)) * (C + 38 - z) / 30); g.box(99, y - 2, z, 103, y, z, q.quilts[0]); g.box(99, y + 1, z, 103, y + 5, z, 'air'); z % 6 == 0 and [g.set(x, y + 1, z, 'nightlight' if d else 'lantern') for x in (99, 103)]
    # head: f is where the face looks, n is up for the face
    hx, hy = 40, A(62); f, n = (.8, .6), (-.6, .8); loc = lambda X, Y, Z: ((X - hx) * f[0] + (Y - hy) * f[1], (X - hx) * n[0] + (Y - hy) * n[1], Z - C); at = lambda u, v, w: (hx + u * f[0] + v * n[0], hy + u * f[1] + v * n[1], C + w); R = 15.5
    box = (hx - 19, hy - 19, C - 19, hx + 19, hy + 19, C + 19); g.where(*box, lambda X, Y, Z: ((X - hx) ** 2 + (Y - hy) ** 2 + (Z - C) ** 2) <= (R + .3) ** 2, q.skin)
    face = lambda test, m: g.where(*box, lambda X, Y, Z: (lambda u, v, w: (u > 5) & (u * u + v * v + w * w > (R - 2) ** 2) & (u * u + v * v + w * w <= (R + .3) ** 2) & test(u, v, w))(*loc(X, Y, Z)), m)
    for s in (-1, 1): face(lambda u, v, w: (v + 3) ** 2 + (w - s * 8.5) ** 2 < 11, q.rosy)
    dark = 'black_concrete' if d else 'black_wool'
    for s in (-1, 1):
        if d: face(lambda u, v, w: (abs(w - s * 5.8) < 3.9) & (abs(v - 2.2 + .16 * (w - s * 5.8) ** 2 * -1 + 1.6) < .95), dark)
        else: g.sphere(*at(14.6, 2.6, s * 5.8), 2.6, 'black_concrete'); g.line(at(17.4, 1.4, s * 5.8 - 1), at(17.4, 3.6, s * 5.8 + 1), 'white_wool')
        tube_along(g, [at(15, 6.4, s * 3.4), at(15, 7.8, s * 6.4), at(13.4, 6.8, s * 9.4)], 1.1, .8, q.hair)
    g.sphere(*at(16.6, -.6, 0), 4.3, q.rosy); g.sphere(*at(17.6, -1.3, 0), 3.7, q.rosy)
    if not d:  # sewn, not grown
        for s in range(-9, 10, 3): g.line(at(11.6, 9.6, s), at(11.6, 11.6, s + 1), 'red_wool')
    ex, ey, ez = at(-1, 0, 15); g.sphere(ex, ey, ez, 4.6, q.rosy); g.sphere(ex, ey, ez + 2.4, 2.9, q.skin); g.sphere(ex, ey, ez + 4, 1.7, 'air'); g.sphere(*at(-1, 0, -15), 4.6, q.rosy)
    # nightcap
    tube_along(g, [at(-1, 10.4, 0), at(-2, 14, 0), at(-3, 18, 2)], 13, 10.5, *q.cap, 4); tube_along(g, curve(at(-3, 18, 2), (14, A(90), C + 10), (11, A(68), C + 34)) + curve((11, A(68), C + 34), (9, A(56), C + 43), (13, A(46), C + 48))[1:], 10.5, 3, *q.cap, 5)
    pom = (15, A(39), C + 50); g.sphere(*pom, 6, 'moonrock' if d else 'sheet'); ring_ = [at(.6 + 12.4 * cos(a), 9.8, 14.2 * sin(a)) for a in np.linspace(0, 2 * pi, 40)]; [g.sphere(*c, 2.5, 'cloudstuff' if d else 'feather_fill') for c in ring_]
    # beard: a wood of hair from the chin to the belly, with a way through it
    way_ = lambda x: C + 4.5 * np.sin((x - 54) / 6.5); wide = lambda x: np.interp(x, [44, 54, 70, 84, 96, 104], [13, 16.5, 17, 13, 7, 2]); chin = at(9, -9, 0)[1]; Hb = np.maximum(top, A(42))
    for x in range(46, 105):
        for z in range(C - 18, C + 19):
            w = abs(z - C) / wide(x)
            if w > 1: continue
            t = float(np.interp(x, [46, 56, 72, 90, 104], [A(58), A(57), A(56), A(55), A(55)])) + (1 - w * w) * np.interp(x, [46, 60, 104], [2, 5, 1.5]) + 1.1 * sin(z * 1.25 + 2.2 * sin(x / 8.)) + .5 * value_noise(x * 1., z * 1., 6, 5); b = max(int(Hb[x, z]) - 1, A(40))
            if t <= b: t = b + 1.6 * (1 - w)
            tip = int(w > .72 and rng.random() < .3); g.box(x, b, z, x, int(t) + tip, z, q.hair)
    for s in (-1, 1): tube_along(g, [at(15.5, -4.6, s * 1), at(15.4, -6.4, s * 7), at(11, -5, s * 14), at(9, -1, s * 17)], 2.7, 1.2, q.hair)
    floor_ = lambda x: int(round(np.interp(x, [30, 54, 60, 92, 100], [A(54), A(54), A(54), over(92, C), over(100, C)])))
    for x in range(48, 101):
        for z in range(int(way_(x)) - 1, int(way_(x)) + 3): y = max(floor_(x), 0); g.box(x, y + 1, z, x, y + 5, z, 'air'); x < 92 and (g.box(x, y - 2, z, x, y, z, 'white_wool' if d else 'coarse_dirt'))
        if x % 7 == 3: z = int(way_(x)) + (3 if x % 2 else -2); g.set(x, floor_(x) + 1, z, 'nightlight' if d else 'lantern'); g.set(x, floor_(x) + 2, z, 'air')
    # inside the head
    g.sphere(hx, hy, C, R - 3, 'starfield' if d else 'feather_fill'); g.sphere(hx, hy, C, R - 4.3, 'air'); g.where(hx - 12, A(48), C - 12, hx + 12, A(54), C + 12, lambda X, Y, Z: (X - hx) ** 2 + (Y - hy) ** 2 + (Z - C) ** 2 <= (R - 3.6) ** 2, 'plum_quilt' if d else 'hay_block'); mouth = lambda x: (g.box(x, A(55), C - 2, x, A(58), C + 2, 'air'), g.box(x, A(54), C - 2, x, A(54), C + 2, 'pink_wool' if d else 'red_wool'))
    for x in range(46, 57): mouth(x)
    for z in (C - 2, C + 2): g.set(55, A(58), z, 'white_concrete' if d else 'bone_block'); g.set(55, A(55), z, 'white_concrete' if d else 'bone_block')
    g.mark('point:kings_mouth', 58, A(55), C); g.rug(34, A(55), C - 3, 44, C + 3, 'yellow' if d else 'gray')
    if d: g.set(30, A(55), C, 'dream_door[facing=east]'); g.set(30, A(56), C, 'dream_door[facing=east]'); g.mark('point:head_door', 32, A(55), C); [g.set(hx + a, A(60 + (a * b) % 5), C + b, 'chain') or g.set(hx + a, A(59 + (a * b) % 5), C + b, 'nightlight') for a, b in ((-6, 5), (4, -6), (0, 7), (-4, -7))]; g.mark('sign:KNOCK. HE IS DREAMING.', 32, A(56), C - 3)
    else: g.crates(34, A(55), C - 4, 5); g.mark('chest:kings_head', 33, A(55), C + 3); g.set(36, A(55), C + 5, 'lantern'); g.set(42, A(55), C - 6, 'lantern'); g.mark('sign:Pillows. Nine hundred of them. If you have found this, please put it back and say nothing. O.', 33, A(56), C - 1)
    # an arm on top of the blanket
    a0, a1, a2 = (58, A(43), C + 29), (80, A(50), C + 33), (100, A(57), C + 22); tube_along(g, curve(a0, a1, a2), 7.4, 5.6, *q.shirt, 3); g.sphere(101, A(57), C + 21, 6.4, q.quilts[1]); g.sphere(107, A(58), C + 18, 5.6, q.skin, squash=.8)
    for i in range(4): tube_along(g, [(109, A(59), C + 21 - i * 3.4), (114, A(59.5), C + 20 - i * 3.6), (117, A(58), C + 19 - i * 3.6)], 1.9, 1.4, q.skin)
    # the feet stick out. They always do
    for s in (-1, 1):
        z = C + s * 13; sock = s > 0; m = ('toy_red' if d else 'dusty_rose_quilt', 'white_wool' if d else 'sheet') if sock else (q.skin,); y0 = A(44)
        g.where(157, A(30), z - 9, 174, A(62), z + 9, lambda X, Y, Z: ((X - 165 - (Y - y0) * .12) / 5.2) ** 2 + ((Y - y0) / 14.5) ** 2 + ((Z - z) / (6.6 + (Y - y0) * .09)) ** 2 <= 1, Mat(lambda g_, x, y, z_, r: choose(m, y // 3 % len(m), g_, x, y, z_, r), m[0]))
        for i in range(5):
            r = (2.7, 2.2, 2, 1.8, 1.6)[i]; tz = z - s * (6 - i * 3.0); ty = y0 + 14.5 - i * .9; bare_ = not sock or i == 0
            g.sphere(167, ty, tz, r, q.rosy if bare_ else m[0])
        if not sock: [g.sphere(169.4, y0 + dy, z + dz, r, q.rosy) for dy, dz, r in ((7, -2, 3), (7, 3, 2.6), (-8, 0, 3.6))]
    # four posts, a frame, and a crown that holds the cloth
    prof = [(0, 7.4), (3, 7.4), (5, 6), (9, 5.4), (12, 6.6), (15, 5.2), (44, 4.9), (46, 6.4), (49, 6.4), (51, 4.9), (84, 4.7), (87, 6.6), (90, 6.6), (93, 5.4), (100, 5.4)]
    corners = [(x, z) for x in (9, 172) for z in (C - 47, C + 47)]
    for px, pz in corners:
        for y in range(0, 101): r = float(np.interp(y, *zip(*prof))); g.cyl(px, A(y), pz, r, 1, q.trim if y in (4, 45, 88, 100) else q.post)
        broken = not d and (px, pz) == (172, C - 47)
        g.sphere(px, A(107), pz, 6.2, 'moonrock' if d else 'candlewax_stone') if not broken else g.rocks(px + 1, A(101), pz, 3, 'dustwood[axis=y]'); g.ring(px, A(101), pz, 7, q.trim, 2)
    for z in (C - 47, C + 47): g.box(9, A(93), z - 2, 172, A(96), z + 2, q.frame + '[axis=x]'); g.box(9, A(97), z - 3, 172, A(97), z + 3, q.slat)
    for x in (9, 172): g.box(x - 2, A(93), C - 47, x + 2, A(96), C + 47, q.frame + '[axis=z]'); g.box(x - 3, A(97), C - 47, x + 3, A(97), C + 47, q.slat)
    scallop = lambda s: 4 + np.round(4 * abs(np.cos(pi * s / 11.)))
    for z in (C - 50, C + 50): g.where(13, A(80), z, 168, A(94), z, lambda X, Y, Z: (Y > A(94) - scallop(X - 2)) & (d | (value_noise(X, X * 0. + z, 4, 2) > -.35)), Mat(lambda g_, x, y, z_, r: choose((q.trim, q.quilts[0], q.quilts[2]), np.where(y == A(94) - scallop(x - 2) + 1, 0, 1 + (x // 11 % 2)).astype(int), g_, x, y, z_, r), q.quilts[0]))
    for x in (6, 175): g.where(x, A(80), C - 44, x, A(94), C + 44, lambda X, Y, Z: Y > A(94) - scallop(Z), Mat(lambda g_, x, y, z_, r: choose((q.trim, q.quilts[0], q.quilts[2]), np.where(y == A(94) - scallop(z_) + 1, 0, 1 + (z_ // 11 % 2)).astype(int), g_, x, y, z_, r), q.quilts[0]))
    cr = (KX, A(126), C); g.cyl(cr[0], cr[1] - 2, cr[2], 10, 2, q.slat); g.ring(cr[0], cr[1], cr[2], 11, q.trim, 2); g.ring(cr[0], cr[1] + 1, cr[2], 11, q.trim, 1); g.ring(cr[0], cr[1] - 1, cr[2], 11, q.trim, 2); g.cone(cr[0], cr[1] - 8, cr[2], 3, 6, q.post, 9)
    for k in range(12):
        a = k * pi / 6 + pi / 12; x, z = cr[0] + 11 * cos(a), cr[2] + 11 * sin(a); g.box(x, cr[1] + 1, z, x, cr[1] + (7 if k % 2 else 4), z, q.trim); g.set(x, cr[1] + (8 if k % 2 else 5), z, 'moonrock' if d and k % 2 else 'nightlight')
    for px, pz in corners:  # four bands of cloth from the posts to the crown: that is the way up
        if not d and (px, pz) == (172, C - 47): continue
        N = 170; ux, uz = cr[0] - px, cr[2] - pz; L = hypot(ux, uz); vx, vz = -uz / L, ux / L
        for i in range(N):
            t = i / (N - 1); x, z = px + ux * t * (1 - 9 / L), pz + uz * t * (1 - 9 / L); y = A(98) + 28 * t ** 1.7; hw = 3.4 - t * 1.2; ry = floor(y); half = y - ry < .5
            for w in np.arange(-hw, hw + .1, .5): X_, Z_ = x + vx * w, z + vz * w; g.set(X_, ry - 1, Z_, q.quilts[(i // 12) % 2]); g.set(X_, ry, Z_, (q.quilts[2] if abs(w) < hw - .9 else q.quilts[3]) + ('_slab[type=bottom]' if half and abs(w) < hw - .9 else ''))
            if i % 17 == 8:
                for s in (-1, 1): X_, Z_ = x + vx * (hw) * s, z + vz * (hw) * s; g.set(X_, ry + 1, Z_, 'nightlight' if d else 'lantern')
        for k in range(1, 9): x, z = px + ux * k / 10, pz + uz * k / 10; y = floor(A(98) + 28 * (k / 10 / (1 - 9 / L)) ** 1.7) - 2; g.box(x, y - 2 - k % 3 * 3, z, x, y, z, 'chain'); g.sphere(x, y - 3 - k % 3 * 3, z, 1 if d else 0, 'nightlight' if d else 'lantern[hanging=true]')
        for i in range(6, 15): x, z = cr[0] - ux / L * i, cr[2] - uz / L * i; g.box(x - 1, cr[1], z - 1, x + 1, cr[1] + 4, z + 1, 'air'); 9 < i < 12 and g.box(x - 1, cr[1] - 1, z - 1, x + 1, cr[1] - 1, z + 1, q.slat)
    # curtains, tied back at the posts
    def drape(px, pz, dx, dz, L=20, seed=0):
        for y in range(1, 93):
            tie = 38; w = L - (L - 6) * (1 - abs(y - tie) / 54) ** 2.4 if y > tie else 6 + (L - 7) * ((tie - y) / tie) ** .9
            if not d and y < 4 + 16 * max(0, value_noise(seed * 9. + y * 0, seed * 1., 3, 1)): continue
            for s in range(int(5 + w) + 1):
                if s < 3: continue
                if not d and value_noise(s * 1. + seed * 31, y * 1., 5, 9) > .55: continue
                k = 5.0 * w / L + 1; o = round(1.5 * sin(2 * pi * s / k + .35 * sin(y / 9)))
                for j in range(-1, o + 1): g.set(px + dx * s + (dz and j * (1 if px > KX else -1)), A(y), pz + dz * s + (dx and j * (1 if pz > C else -1)), q.trim if tie - 1 <= y <= tie + 1 else q.folds[min(2, j + 1)])
    for i, (px, pz) in enumerate(corners): drape(px, pz, 1 if px < KX else -1, 0, 22, i); drape(px, pz, 0, 1 if pz < C else -1, 18, i + 4)
    # lit for whoever comes through the gate: globes on the posts, windows in them, lights strung from the crown
    for px, pz in corners:
        if d or (px, pz) != (172, C - 47): g.sphere(px, A(107), pz, 6.2, 'nightlight'); g.sphere(px, A(107), pz, 4.6, 'air')
        for y in range(10, 84, 12):
            for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                for w in (-1, 0, 1): e = 5 if y != 46 else 6; [g.set(px + a * e + b * w, A(y + j), pz + b * e + a * w, 'nightlight') for j in range(4 if w == 0 else 3) if d or value_noise(px * 1., y * 1. + a * 3 + b * 7, 1, 4) < .75]
    for x in range(20, 168, 6): [(g.set(x, A(98), z, 'nightlight'), g.set(x, A(84 - x % 4), z + (4 if z > C else -4), 'nightlight') if x % 12 == 8 else None) for z in (C - 48, C + 48)]
    for z in range(C - 40, C + 41, 6): g.set(8, A(98), z, 'nightlight'); g.set(173, A(98), z, 'nightlight')
    for tx, tz in ((38, C - 47), (38, C + 47), (90, C - 47), (90, C + 47), (142, C - 47), (142, C + 47), (9, C), (172, C)): L = hypot(tx - cr[0], tz - cr[2]); fairy(g, (cr[0] + (tx - cr[0]) * 12 / L, cr[1] - 3, cr[2] + (tz - cr[2]) * 12 / L), (tx, A(96), tz), 9, 3)
    # headboard and footboard
    arc = lambda Z: A(72) + 20 * np.cos((Z - C) / 46 * pi / 2); g.where(3, A(4), C - 44, 7, A(93), C + 44, lambda X, Y, Z: Y <= arc(Z), q.slat); g.where(2, A(4), C - 45, 8, A(94), C + 45, lambda X, Y, Z: (Y <= arc(Z) + 1) & (Y > arc(Z) - 2), q.trim)
    g.where(8, A(30), C - 40, 8, A(90), C + 40, lambda X, Y, Z: Y <= arc(Z) - 5, patchwork(q.quilts[3:4] * 2, 9, q.quilts[3], 1)); g.where(9, A(34), C - 38, 9, A(88), C + 38, lambda X, Y, Z: (Y <= arc(Z) - 7) & ((Y + Z) % 10 == 0) & ((Y - Z) % 10 == 0), q.trim); g.where(2, A(6), C - 40, 2, A(86), C + 40, lambda X, Y, Z: (Y <= arc(Z) - 6) & (((Y + Z) % 12 == 0) | ((Y - Z) % 12 == 0)), q.trim)
    g.where(176, A(2), C - 42, 178, A(26), C + 42, lambda X, Y, Z: Y <= A(18) + 8 * np.cos((Z - C) / 42 * pi / 2) * (abs(Z - C) > 4), q.slat); g.where(175, A(2), C - 42, 179, A(27), C + 42, lambda X, Y, Z: (abs(Y - A(19) - 8 * np.cos((Z - C) / 42 * pi / 2)) < 1), q.trim)
    for i, (z, h) in enumerate(((C - 30, 9), (C - 20, 12), (C - 10, 14), (C, 17), (C + 10, 14), (C + 20, 12), (C + 30, 9))):
        for x, face in ((2, -1), (3, -1), (176, 1), (178, 1)): top_ = A(60) + h if x < 9 else A(12) + h // 3; low = A(60) if x < 9 else A(8); g.where(x, low, z - 3, x, top_, z + 3, lambda X, Y, Z: (abs(Z - z) <= 2) & ((Y < top_ - 2) | (np.hypot(Z - z, Y - top_ + 2) < 2.4)), 'nightlight'); g.box(x + (face if x in (2, 178) else 0), low, z, x + (face if x in (2, 178) else 0), top_ - 1, z, q.slat) if x in (2, 178) else None
    # a stair inside the front post, for those who want the crown
    px, pz = 172, C + 47; g.cyl(px, A(1), pz, 3, 97, 'air'); g.spiral(px, A(1), pz, 3, 97, 'spruce_planks' if not d else 'cherry_planks'); g.arch(px, A(1), pz + 7, 3, 4, None, 'south', 6); g.set(px, A(7), pz + 8, q.trim); g.set(px - 2, A(3), pz + 8, 'lantern'); g.box(px - 6, A(98), pz - 1, px - 3, A(100), pz + 1, 'air'); g.cyl(px, A(98), pz, 3, 3, 'air'); [g.set(px - 3, A(y), pz, 'nightlight') for y in range(8, 96, 9)]
    g.box(px - 1, A(98), pz - 6, px + 1, A(101), pz - 3, 'air')
    # under the bed
    lamps = [(30, C - 20), (52, C + 16), (78, C - 26), (100, C + 10), (120, C - 14), (146, C + 18), (150, C - 24)]
    for x, z in lamps: g.box(x, A(9), z, x, A(14), z, 'chain'); g.set(x, A(8), z, 'nightlight' if d else 'lantern[hanging=true]')
    g.where(14, A(0), C - 40, 164, A(0), C + 40, lambda X, Y, Z: value_noise(X, Z, 5, 3) > -.7, mix(('dustwood', 3), ('spruce_planks', 4), ('feather_fill', 1)) if not d else mix(('birch_planks', 5), ('cherry_planks', 2)))
    slipper_big(g, 44, A(1), C - 14, 'plum_quilt' if d else 'dusty_blue_quilt', 'rose_quilt' if d else 'sheet', 'cloudstuff' if d else 'feather_fill'); g.box(43, A(3), C - 14, 45, A(7), C - 11, 'air'); [g.box(43, A(1), C - 17 + i, 45, A(i), C - 17 + i, q.quilts[i]) for i in (1, 2)]; g.mark('chest:blanket_box' if not d else 'chest:dream_cache', 44, A(3), C + 6)
    for i, (x, z, s) in enumerate(((70, C - 34, 7), (77, C - 32, 5), (72, C - 25, 5), (146, C - 38, 8), (138, C - 34, 5))): toy_block(g, x, A(1), z, s, ('toy_red', 'toy_blue', 'toy_yellow', 'toy_green')[i % 4] if d else ('dusty_rose_quilt', 'dusty_blue_quilt', 'dusty_grey_quilt')[i % 3])
    for x, z in ((88, C + 24), (60, C + 30), (110, C - 30), (24, C + 26), (152, C + 2)): g.sphere(x, A(2), z, 3, 'cloudstuff' if d else 'feather_fill', squash=.7)
    [g.mark(m, x, A(1), z) for m, x, z in ((('mob:guest:3', 100, C + 4), ('mob:drape', 60, C - 4)) if d else (('mob:crumb', 96, C - 6), ('mob:dust_bunny', 64, C + 10), ('mob:dust_bunny', 136, C - 10), ('mob:overtired', 30, C + 8)))]
    toys = ('toy_red', 'toy_blue', 'toy_yellow', 'toy_green') if d else ('dusty_rose_quilt', 'dusty_blue_quilt', 'dusty_grey_quilt', 'mossy_cobblestone'); tx, tz = 108, C + 2; ell = lambda a, e=0: (tx + (34 + e) * cos(a), tz + (25 + e) * sin(a))
    for k in range(190):  # a railway that goes round and round
        a = k * 2 * pi / 190; [g.set(*(lambda q: (q[0], A(1), q[1]))(ell(a, e)), 'polished_deepslate_slab[type=bottom]' if d else 'weathered_cut_copper_slab[type=bottom]') for e in (-1.4, 1.4)]; k % 3 or [g.set(*(lambda q: (q[0], A(0), q[1]))(ell(a, e)), 'dark_oak_planks') for e in np.arange(-2.4, 2.5, .6)]
    for i in range(4):
        x, z = ell(1.9 + i * .33); m = toys[i]; fallen = not d and i == 3; y = A(2)
        if fallen: x += 3; z += 5; y = A(1)
        g.box(x - 3, y, z - 2, x + 3, y + 1, z + 2, m); g.box(x - 2, y + 2, z - 2, x + 2, y + 3, z + 2, m if i else 'gold_block' if d else 'weathered_copper'); g.box(x - 1, y + 2, z - 1, x + 1, y + 3, z + 1, 'air')
        if i == 0: g.cyl(x - 2, y + 2, z, 1.4, 4, toys[1]); g.box(x + 1, y + 2, z - 2, x + 3, y + 5, z + 2, toys[2]); g.box(x + 1, y + 6, z - 3, x + 4, y + 6, z + 3, toys[0]); [g.sphere(x - 2 - k, y + 8 + k * 1.6, z, 1 + k * .3, 'cloudstuff' if d else 'feather_fill') for k in range(3)]
        g.set(x, y + 4, z, 'nightlight' if d else 'lantern')
    tube_along(g, [(30, A(3), C + 33), (62, A(3), C + 26)], 1.9, 1.9, toys[2]); tube_along(g, [(62, A(3), C + 26), (68, A(3), C + 24.6)], 1.8, .6, 'birch_planks'); g.sphere(68, A(3), C + 24.6, .8, 'black_concrete'); g.sphere(29, A(3), C + 33.2, 2.1, 'pink_wool' if d else 'red_wool')
    for x, z, r, m in ((84, C - 12, 3, 'light_blue_stained_glass'), (120, C + 10, 2.4, 'pink_stained_glass'), (98, C + 14, 3.6, 'lime_stained_glass'), (56, C - 24, 2.4, 'yellow_stained_glass')): g.where(x - 5, A(1), z - 5, x + 5, A(9), z + 5, lambda X, Y, Z: (X - x) ** 2 + (Y - A(1) - r) ** 2 + (Z - z) ** 2 <= (r + .4) ** 2, m if d else 'gray_stained_glass'); g.sphere(x, A(1) + r, z, max(1, r - 1.6), 'nightlight' if d else 'cobweb')
    for i, x in enumerate((104, 110, 116)):  # a house of cards. Nobody breathes near it
        if not d and i == 1: continue
        for k in range(7): [g.box(x + s * (3 - k // 2), A(1 + k), C - 4, x + s * (3 - k // 2), A(1 + k), C + 1, 'white_concrete' if (k + x) % 3 else ('red_concrete' if d else 'gray_concrete')) for s in (-1, 1)]
    d and g.box(103, A(8), C - 4, 117, A(8), C + 1, 'white_concrete')
    # beside the bed
    teddy(g, 30, A(1), C + 62, 1.35, 'teddy_fur' if d else 'sacking', 'butter_plaster' if d else 'sheet', one_eye=not d); slipper_big(g, 146, A(1), C + 50, 'plum_quilt' if d else 'dusty_blue_quilt', 'rose_quilt' if d else 'sheet', 'cloudstuff' if d else 'feather_fill', 22)
    for i, (x, y, z, s) in enumerate(((56, 1, C + 58, 9), (66, 1, C + 62, 7), (58, 10, C + 59, 6))): toy_block(g, x, A(y), z, s, ('toy_blue', 'toy_red', 'toy_yellow')[i] if d else ('dusty_blue_quilt', 'dusty_rose_quilt', 'dusty_grey_quilt')[i])
    for x, z, k in ((12, 122, 0), (112, 132, 1), (164, 134, 2), (176, 20, 0), (14, 12, 1), (60, 8, 2), (120, 10, 0)): g.tree(x, A(1), z, 'cherry' if d else 'dead', 9, None, ('candyfloss', 'candyfloss_blue', 'candyfloss_gold')[k] if d else None)
    ring__ = [(round(KX + 79 * cos(a)), round(C + 59 * sin(a))) for a in np.linspace(0, 2 * pi, 23)[:-1]]
    for (x, z), (x2, z2) in zip(ring__, ring__[1:] + ring__[:1]):
        if g.free(x, A(2), z) and g.free(x, A(9), z): g.box(x, A(0), z, x, A(8), z, p.frame + '[axis=y]'); g.set(x, A(9), z, 'nightlight')
        fairy(g, (x, A(8), z), (x2, A(8), z2), 2, 4)
    g.mark('point:belly', 104, over(104, C) + 1, C); g.mark('point:bed_hem', 40, A(2), C + 53); g.mark('point:bed_crown', KX, A(126), C); g.mark('sign:Please wipe your feet. That is a duvet.' if d else 'sign:His Majesty has retired. (It is pillows. Do not tell the dukes.)', 88, A(2), 134)
    if not d: g.mark('chest:bed_crown', KX, A(126), C - 6); g.mark('mob:linen_moth', KX + 4, A(126), C + 3); g.mark('mob:mare', 90, over(90, C + 34) + 1, C + 34); [sleeper(g, x, over(x, z) + 1, z, 'north') for x, z in ((126, C), (120, C - 26))]; return
    # --- only dreamed: the moon, the stair to it, and what the king is dreaming
    g.mark('chest:dream_cache', KX, A(126), C + 6); mx, my, mz = 134, A(144), C - 4; g.sphere(mx, my, mz, 13, 'moonrock'); g.sphere(mx, my, mz, 9.4, 'air'); g.where(mx - 10, my - 10, mz - 10, mx + 10, my - 3, mz + 10, lambda X, Y, Z: (X - mx) ** 2 + (Y - my) ** 2 + (Z - mz) ** 2 <= 98, 'white_wool')
    for cx, cy, r in ((-6, 8, 2.2), (8, 6, 1.6), (-9, -3, 1.6), (6, -9, 2.2)): g.where(mx - 13, my - 13, mz, mx + 13, my + 13, mz + 14, lambda X, Y, Z: ((X - mx - cx) ** 2 + (Y - my - cy) ** 2 < r * r) & ((X - mx) ** 2 + (Y - my) ** 2 + (Z - mz) ** 2 > 140) & ((X - mx) ** 2 + (Y - my) ** 2 + (Z - mz) ** 2 < 178), 'candlewax_stone')
    skin = lambda test, m: g.where(mx - 13, my - 13, mz, mx + 13, my + 13, mz + 14, lambda X, Y, Z: ((r2 := (X - mx) ** 2 + (Y - my) ** 2 + (Z - mz) ** 2) > 144) & (r2 < 178) & test(X - mx, Y - my), m)
    for s in (-1, 1): skin(lambda a, b: (abs(a - s * 5) < 2.8) & (abs(b - 1.6 - .28 * (a - s * 5) ** 2 * .6 + .4) < .8), 'black_concrete'); skin(lambda a, b: (a - s * 7.4) ** 2 + (b + 3) ** 2 < 4.4, 'rosy_cheek')
    skin(lambda a, b: (abs(a) < 4) & (abs(b + 5.6 - .16 * a * a) < .8), 'black_concrete')
    for k, a in enumerate(np.linspace(0, 1, 15)):
        x, z, y = 102 + (118 - 102) * a, C + 2 - 6 * a, A(127) + 14.5 * a; half = y % 1 < .5; g.box(x - 1, floor(y), z - 2, x + 1, floor(y), z + 2, ('sky_quilt', 'rose_quilt', 'mint_quilt', 'plum_quilt')[k // 2 % 4] + ('_slab[type=bottom]' if half else '')); k % 3 == 0 and g.set(x, floor(y) - 1, z, 'nightlight')
    g.box(98, A(126), C, 103, A(126), C + 4, 'plum_quilt'); g.box(117, A(141), mz - 2, 121, A(141), mz + 2, 'plum_quilt'); g.box(118, A(142), mz - 2, 120, A(146), mz + 2, 'air')
    for x in range(121, 127): g.box(x, A(142), mz - 1, x, A(144), mz + 1, 'air')
    g.box(122, A(142), mz - 1, 122, A(144), mz + 1, 'moonrock'); g.box(121, A(141), mz - 2, 127, A(141), mz + 2, 'white_wool'); g.set(121, A(143), mz, 'moon_knocker[facing=west]'); g.mark('point:moon_door', 119, A(142), mz); g.set(123, A(143), mz, 'moon_knocker[facing=east]')
    g.bed(136, A(142), mz - 5, 'north', 'yellow', side=False); g.rug(129, A(142), mz - 3, 138, mz + 3, 'yellow', 'white'); g.table(133, A(142), mz + 4, 2, 1, 'cherry'); g.set(140, A(142), mz, 'bookshelf'); g.set(140, A(143), mz, 'bookshelf'); g.mark('chest:moon', 139, A(142), mz + 4); g.mark('point:moon_room', 130, A(142), mz); g.mark('mob:house_cat', 134, A(142), mz)
    # the king's dream: a night as big as a night
    sx, sy, sz, r = KX, 31, C, 27; g.sphere(sx, sy, sz, r + 1.5, 'starfield'); g.sphere(sx, sy, sz, r, 'air'); I = 20; g.cone(sx, I - 9, sz, 4, 9, mix(('cloudstuff', 4), ('white_wool', 1)), r2=15); g.disc(sx, I, sz, 15.5, 'sewn_lawn'); g.path([(sx, I, sz + 14), (sx, I, sz - 4)], 'candlewax_stone', 3)
    for k in range(46):
        a, b = rng.random() * 2 * pi, rng.random() * 1.2 + .15; h = (r - 1.5 - rng.random() * 5); x, y, z = sx + h * cos(a) * cos(b), sy + h * sin(b), sz + h * sin(a) * cos(b); g.soft(x, y, z, 'moonrock' if k % 3 else 'nightlight')
    g.garden(sx - 13, I, sz - 2, sx - 3, sz + 9, ('dream_poppy', 'lavender', 'white_tulip', 'lily_of_the_valley'), 'sewn_lawn', density=.5); g.garden(sx + 3, I, sz - 2, sx + 12, sz + 9, ('dream_poppy', 'lavender', 'white_tulip', 'lily_of_the_valley'), 'sewn_lawn', density=.5)
    g.house(sx - 5, I, sz - 13, sx + 5, sz - 6, 4, 'butter_plaster', 'stripped_cherry_log', 'tearose_tile', 'lavender_brick', 'birch_planks', 'south', wood='cherry', furnish=False); g.box(sx - 4, I + 1, sz - 12, sx + 4, I + 3, sz - 7, 'air'); g.table(sx - 1, I + 1, sz - 10, 2, 1, 'cherry'); g.set(sx + 3, I + 1, sz - 12, 'queens_lamp[facing=south]'); g.bed(sx - 4, I + 1, sz - 12, 'south', 'light_blue', side=False)
    g.tree(sx + 10, I + 1, sz - 4, 'cherry', 7, None, 'candyfloss_gold'); g.set(sx, I + 1, sz + 13, 'dream_door[facing=north]'); g.set(sx, I + 2, sz + 13, 'dream_door[facing=north]'); g.mark('point:kings_dream', sx, I + 1, sz + 10); g.mark('mob:ruth_dreamed', sx + 3, I + 1, sz + 1); g.mark('chest:kings_dream', sx + 4, I + 1, sz - 8); g.mark('sign:Gone to see about it. Don\'t wait up. R.', sx - 3, I + 2, sz + 4)
    g.mark('npc:tournament_duke', 116, over(116, C - 12) + 1, C - 12); g.set(98, over(98, C + 12), C + 12, 'white_wool'); g.set(98, over(98, C + 12) + 1, C + 12, 'teacup_bell[facing=south]'); g.mark('point:pillow_ring', 104, over(104, C) + 1, C)
    for m, x, z in (('mob:guest:3', 122, 128), ('mob:guest:3', 74, 130), ('mob:eider:4', 100, 124), ('mob:house_cat', 60, 124)): g.mark(m, x, A(1), z)


# --- the castle, asleep ---------------------------------------------------------------------------------------------------------
SKY = (96, 128, 104), 'south', (48, 40, 52)
AIRBORNE = {'point:sky_hall': (48, 42, 44), 'point:sky_yard': (48, 40, 76), **{f'point:knob_{i + 1}': (48 + a * 29, 40, z) for i, (a, z) in enumerate(((-1, 74), (1, 74), (-1, 22), (1, 22)))}}


@build('sky_castle', *SKY)
def sky_castle(g):
    """Awake there is only the outline of it, in lights, as if somebody had joined up the stars. The marks are for looking places up."""
    ghost = type(g)((256, 102, 256), (128, 8, 128)); ghost.mark = lambda *a, **k: None; kings_house(ghost, AWAKE); cut = ghost.a[128 - 34:128 + 35, 26:102, 128 - 46:128 + 24] > 0
    for flat, o, put in ((2, 14, lambda i, y: (14 + i, y, 50)), (0, 12, lambda i, y: (48, y, 12 + i))):  # one drawing from the front, one from the side
        seen = cut.any(flat) if flat == 2 else cut.any(0).T; tall = np.where(seen.any(1), 75 - seen[:, ::-1].argmax(1), 0); n = len(tall); half = n / 2
        for i in range(n):
            lo, hi = sorted((int(tall[i]), int(tall[max(0, i - 1)]))); [g.set(*put(i, 35 + y), 'nightlight') for y in range(lo, hi + 1) if (i + y) % 3 == 0]
            i % 2 or g.set(*put(i, 35 - round(26 * max(0, 1 - ((i - half) / half) ** 2) ** .7)), 'nightlight')
    [g.mark(k, *at) for k, at in AIRBORNE.items()]


@build('sky_castle_dream', *SKY)
def sky_castle_dream(g):
    """The palace of the King's House, torn off below the terrace, on a heap of pillows."""
    ghost = type(g)((256, 102, 256), (128, 8, 128)); ghost.mark = lambda *a, **k: None; kings_house(ghost, AWAKE)
    cut = ghost.a[128 - 34:128 + 35, 26:102, 128 - 46:128 + 24]; lut = np.array([0] + [g.id(n) for n in ghost.names], np.uint16); at = tuple(slice(o, o + n) for o, n in zip((14, 35, 12), cut.shape)); keep = cut > 0; g.a[at][keep] = lut[cut[keep]]
    X, Z = np.meshgrid(np.arange(96), np.arange(104), indexing='ij'); r = np.maximum(abs(X - 48) / 34., abs(Z - 45) / 36.) ** 1 + value_noise(X, Z, 7, 3) * .06
    for y in range(0, 36): k = np.nonzero(r < 1 - ((35 - y) / 35) ** 1.5 * .95 + value_noise(X, Z, 4, y // 5) * .05); g.put(k[0], np.full(k[0].size, y), k[1], mix(('chalkstone', 7), ('andesite', 3), ('feather_fill', 2)) if y < 31 else mix(('dirt', 3), ('chalkstone', 2)))
    sup = lambda x, y, z, a, b, c, m: g.where(x - a, y - b, z - c, x + a, y + b, z + c, lambda X, Y, Z: (abs(X - x) / a) ** 2.7 + (abs(Y - y) / b) ** 2.7 + (abs(Z - z) / c) ** 2.7 <= 1, m); st = Mat(lambda g_, x, y, z, r: choose(('white_wool', 'sky_quilt'), ((x + z) // 5 % 2).astype(int), g_, x, y, z, r), 'white_wool')
    for x, z, m in ((22, 22, st), (74, 22, 'cloudstuff'), (22, 70, 'cloudstuff'), (74, 70, st)): sup(x, 22, z, 21, 8, 19, m)
    sup(48, 12, 46, 26, 8, 24, 'white_wool')
    for x, z in ((30, 40), (66, 52), (48, 24), (40, 66), (58, 70)): g.box(x, 2, z, x, 20, z, 'chain'); g.set(x, 1, z, 'nightlight')
    for i in range(4):
        x, y, z = AIRBORNE[f'point:knob_{i + 1}']; g.box(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, 'polished_andesite'); g.box(x - 1, y, z - 1, x + 1, y + 3, z + 1, 'air'); g.set(x, y, z, 'chiseled_stone_bricks'); g.set(x, y + 1, z, 'bed_knob[facing=south]')
    g.box(38, 35, 75, 58, 38, 90, 'chalkstone'); g.box(36, 39, 74, 60, 39, 92, AWAKE.way); g.box(36, 40, 74, 60, 46, 92, 'air'); g.railing(((36, 40, 78), (36, 40, 92), (60, 40, 92), (60, 40, 78)), 'spruce_fence', 'dustwood[axis=y]', 5); sup(48, 30, 84, 17, 6, 12, 'cloudstuff')
    for x in (39, 43, 53, 57): sleeper(g, x, 40, 82, 'north'); sleeper(g, x, 40, 88, 'north')
    for x, z in ((36, 92), (60, 92)): g.set(x, 41, z, 'lantern')
    for k, at_ in AIRBORNE.items(): g.mark(k, *at_)
    g.mark('chest:dream_cache', 48, 40, 90)


def chimney(g, p, x, z, y0, y1, r=2.4):
    """Somebody is still keeping it warm. A glider rises over the pot."""
    for y in range(y0, y1): lean = round(1.3 * sin((y - y0) / 9.)) * (y > y0 + 4); g.cyl(x + lean, y, z, r + .9 * (y < y0 + 3) + .9 * (y > y1 - 3), 1, p.brick if y % 9 else ('gold_block' if p.dream else 'weathered_copper'))
    lean = round(1.3 * sin((y1 - 1 - y0) / 9.)); g.box(x + lean - 1, y1 - 1, z - 1, x + lean + 1, y1 - 1, z + 1, 'air'); g.set(x + lean, y1 - 1, z, 'campfire[lit=true]'); [g.set(x + lean + a, y1 - 1, z + b, 'nightlight') for a, b in ((1, 1), (1, -1), (-1, 1), (-1, -1))]
    return x + lean


@two('chimneys', (46, 104, 46), (23, 3, 23))
def chimneys(g, p):
    """Four houses went up to the castle. Their chimneys stayed, and are lit every evening."""
    d, G = p.dream, 3; g.disc(23, G, 23, 21, p.turf); g.path([(23, G, 45), (23, G, 26), (12, G, 20)], p.way, 4)
    for i, (x, z, h) in enumerate(((10, 14, 12), (34, 11, 34), (35, 35, 56), (12, 35, 78))):
        q = chimney(g, p, x, z, G + 1, G + h); g.box(x - 6, G, z - 5, x + 6, G, z + 5, p.floor)
        for a, b in ((-6, -5), (6, -5), (-6, 5), (6, 5)): g.box(x + a, G + 1, z + b, x + a, G + 1 + (i + a + b) % 3, z + b, p.frame + '[axis=y]')
        g.box(x - 1, G + 1, z + 3, x + 1, G + 2, z + 3, 'air'); g.set(x, G + 1, z + 3, 'campfire[lit=true]'); d and h > 20 and [g.sphere(q + 4 * a, G + h - 6 - 9 * k, z + 2 * k, 2.2, 'cloudstuff', squash=.6) for k, a in enumerate((1, -1))]
    g.ladder(10, G + 1, 10, 11, 'north'); g.lamp_post(20, G, 40, 5, f'{p.wood}_fence', 'lantern'); g.lamp_post(26, G, 40, 5, f'{p.wood}_fence', 'lantern')
    g.mark('sign:To the castle: up. Bring something with wings. Mind the pots, they are hot.', 20, G + 1, 41); g.mark('point:chimneys', 23, G + 1, 30); g.mark('mob:eider:3', 25, G + 1, 24)


# --- the Blanket Sea --------------------------------------------------------------------------------------------------------------
@two('blanket_sea', (170, 66, 140), (85, 6, 70))
def blanket_sea(g, p):
    """The great wave, in quilts. Awake it is what is left of the biggest wash day there ever was."""
    G, d = 6, p.dream; X, Z = np.meshgrid(np.arange(170), np.arange(140), indexing='ij'); R = np.hypot((X - 85) / 82., (Z - 70) / 67.) + value_noise(X, Z, 14, 3) * .1; fade = np.clip((1 - R) / .22, 0, 1); k_ = 1. if d else .55
    H = G + fade * (3.4 + k_ * (2.6 * np.sin(X / 7.5 + Z / 17) + 1.9 * np.sin(Z / 8.5 - X / 23) + 1.1 * np.sin(X / 3.7 + 2 * np.sin(Z / 11)))); on = R < 1; top = np.where(on, np.floor(np.maximum(H, G)), 0).astype(int)
    blues = ('sky_quilt', 'night_quilt', 'mint_quilt', 'plum_quilt', 'sky_quilt') if d else ('dusty_blue_quilt', 'dusty_grey_quilt', 'night_quilt', 'dusty_rose_quilt', 'sheet'); foam = 'cloudstuff' if d else 'feather_fill'
    cloth = Mat(lambda g_, x, y, z, r: choose((*blues, 'white_wool' if d else 'sheet'), np.where((x + z // 3) % 11 == 0, 5, ((x + z // 3) // 11 + (z // 13)) % 5).astype(int), g_, x, y, z, r), blues[0])
    for y in range(G - 1, int(top.max()) + 1): i = np.nonzero(on & (y <= top)); g.put(i[0], np.full(i[0].size, y), i[1], cloth)
    crest = on & (H - np.floor(H) > .0) & (H > G + (6.6 if d else 5.6)) & (value_noise(X, Z, 3, 9) > -.2); i = np.nonzero(crest); g.put(i[0], top[i], i[1], foam)
    # the wave itself: a slope behind, a round back, and the hollow it breaks into
    xc = 62; amp = lambda z: (46 if d else 25) * np.exp(-((z - 64) / 31.) ** 2) + 1e-3
    for z in range(4, 134):
        a = float(amp(z) * (1 + .06 * sin(z / 5.)))
        if a < 6: continue
        lean = 4 * sin(z / 14.); x, y = np.meshgrid(np.arange(0, 170), np.arange(0, 60), indexing='ij'); u = x - xc - lean; slope = (u <= 0) & (u > -1.25 * a) & (y <= a * np.clip(1 + u / (1.25 * a), 0, 9) ** 1.35); back = (u + 0 - .1 * a) ** 2 + (y - .5 * a) ** 2 <= (.5 * a) ** 2
        hollow = (u - .45 * a) ** 2 + ((y - .43 * a) / 1.02) ** 2 <= (.44 * a) ** 2; body = (slope | back | ((u > 0) & (u < .5 * a) & (y < .16 * a))) & ~hollow
        if not d: body &= ~((value_noise(x * 1. + z, y * 1., 6, 4) > .62) & (y > 8))
        i = np.nonzero(body); depth = np.hypot(i[0] - xc - lean - .1 * a, i[1] - .5 * a) / (.5 * a); band = np.where(i[0] - xc - lean < -.25 * a, ((i[1] + i[0] // 2) // 5) % 5, (depth * 6).astype(int) % 5); [g.put(i[0][band == b], i[1][band == b] + G, np.full((band == b).sum(), z), ('night_quilt', 'sky_quilt', 'white_wool', 'plum_quilt', 'sky_quilt')[b] if d else blues[b]) for b in range(5)]
        if z % 2 == 0:  # foam along the lip, with fingers
            for t in np.linspace(-.2, 1.15, 16 if a > 25 else 8): fx, fy = xc + lean + .1 * a + .5 * a * sin(t * 1.35), G + .5 * a + .5 * a * cos(t * 1.35); t > .1 and g.sphere(fx, fy, z, 1.2 + 1.7 * abs(sin(z * .7 + t * 9)), foam)
            fx, fy = xc + lean + .1 * a + .5 * a, G + .5 * a; n = 2 + int(5 * abs(sin(z * 1.1))); [g.sphere(fx + 1 + j * .4, fy - j * 1.5 + 2, z + sin(j + z), max(.7, 1.9 - j * .25), foam) for j in range(n)]
        if d and z % 5 == 0: g.set(xc + lean + .62 * a, G + .9 * a, z, foam); g.set(xc + lean + .75 * a, G + .72 * a, z + 1, foam)
    for z in range(12, 128, 3):
        a = float(amp(z))
        if a > 8: x = xc + 4 * sin(z / 14.) + .1 * a; y = next((yy for yy in range(G + 58, G, -1) if not g.free(round(x), yy, z)), G); g.set(round(x), y + 1, z, 'nightlight'); z % 9 == 0 and [g.set(round(x) - k * 7, next((yy for yy in range(G + 58, G, -1) if not g.free(round(x) - k * 7, yy, z)), G) + 1, z, 'nightlight') for k in (1, 2, 3, 4)]
    for k in range(26): a = k * 2 * pi / 26; x, z = round(85 + 74 * cos(a)), round(70 + 60 * sin(a)); y = int(top[x, z]) or G; g.free(x, y + 1, z) and (g.box(x, y + 1, z, x, y + 3, z, f'{p.wood}_fence'), g.set(x, y + 4, z, 'nightlight'))
    # three beds at sea
    def boat(x, y, z, tilt, sail):
        for i in range(-8, 9):
            yy = y + round(i * tilt); w = 4 - (abs(i) > 6) - (abs(i) > 7); g.box(x + i, yy, z - w, x + i, yy, z + w, f'{p.wood}_planks'); [g.box(x + i, yy + 1, z + s * w, x + i, yy + 1, z + s * w, f'{p.wood}_planks') for s in (-1, 1)]; abs(i) < 7 and g.box(x + i, yy + 1, z - w + 1, x + i, yy + 1 + (i < 4), z + w - 1, sail if i < 4 else 'white_wool'); g.box(x + i, yy + 2 + (i < 4), z - w + 1, x + i, yy + 6, z + w - 1, 'air')
        for e, h in ((8, 7), (-8, 4)): yy = y + round(e * tilt); g.box(x + e, yy, z - 3, x + e, yy + h, z + 3, p.frame + '[axis=y]'); g.set(x + e, yy + h + 1, z, 'nightlight' if d else 'lantern')
        if d or tilt == 0:
            yy = y + 2; g.box(x, yy, z, x, yy + 15, z, p.frame + '[axis=y]')
            for q in range(4, 15): w = 5 - abs(q - 9) // 3; g.box(x + 1 + (2 - abs(q - 9) // 3 if d else 0), yy + q, z - w, x + 1 + (2 - abs(q - 9) // 3 if d else 0), yy + q, z + w, sail if d else 'sheet') if d or q > 8 else None
            g.box(x, yy + 16, z, x, yy + 17, z + 2, 'pink_wool' if d else 'gray_wool')
    boat(108, G + 9, 64, .36, 'rose_quilt' if d else 'dusty_rose_quilt'); boat(122, G + 6, 100, -.12 if d else 0, 'tea_quilt' if d else 'dusty_grey_quilt'); boat(130, G + 6, 32, .1, 'mint_quilt' if d else 'dusty_blue_quilt')
    # a stair of folded sheets up the back, a look-out on the crest
    lx, ly = xc + 2, G + int(amp(64)); g.box(lx - 3, ly - 1, 61, lx + 3, ly, 67, 'white_wool' if d else 'sheet'); g.box(lx - 3, ly + 1, 61, lx + 3, ly + 6, 67, 'air'); g.railing(((lx - 3, ly + 1, 61), (lx + 3, ly + 1, 61), (lx + 3, ly + 1, 67), (lx - 3, ly + 1, 67)), f'{p.wood}_fence', p.frame + '[axis=y]', 3); a = float(amp(64)); n = int(1.25 * a)
    for i in range(n + 4): x = lx - 3 - n + i; y = G + int(a * max(0, (i / n)) ** 1.0) if i <= n else ly; g.box(x, y - 3, 62, x, y, 66, 'white_wool' if d else 'sheet'); g.box(x, y + 1, 62, x, y + 5, 66, 'air'); i % 8 == 4 and [g.set(x, y + 1, z, 'nightlight' if d else 'lantern') for z in (62, 66)]
    g.box(lx - 3, ly + 1, 62, lx - 3, ly + 3, 66, 'air'); g.mark('point:wave_top', lx, ly + 1, 64)
    # under the covers: a den with a lamp, for reading after bedtime
    g.sphere(40, G + 4, 64, 11, None) if False else None; cx, cz = 47, 64; g.where(cx - 13, G, cz - 11, cx + 9, G + 8, cz + 11, lambda X_, Y, Z_: ((X_ - cx) / 11.) ** 2 + ((Y - G) / 8.) ** 2 + ((Z_ - cz) / 10.) ** 2 <= 1, 'air'); g.where(cx - 11, G, cz - 9, cx + 9, G, cz + 9, lambda X_, Y, Z_: ((X_ - cx) / 11.) ** 2 + ((Z_ - cz) / 10.) ** 2 <= 1, 'tea_quilt' if d else 'dusty_rose_quilt')
    for i in range(34): z = cz + 9 + i; x = cx + round(3 * sin(i / 6)); g.box(x - 1, G, z, x + 1, G, z, 'white_wool' if d else 'sheet'); g.box(x - 1, G + 1, z, x + 1, G + 3, z, 'air'); g.set(x, G + 3, z, 'light[level=9]')
    for x, z in ((cx - 5, cz + 5), (cx + 5, cz - 5)): g.box(x, G, z, x, G + 5, z, p.frame + '[axis=y]')
    g.shelf(cx - 4, G + 1, cz - 8, 5, 2, 'south'); g.set(cx, G + 1, cz, 'nightlight'); g.set(cx - 7, G + 1, cz - 3, 'nightlight'); [g.sphere(cx + a, G + 1, cz + b, 1.8, m, squash=.6) for a, b, m in ((4, 4, 'rose_quilt' if d else 'sheet'), (-4, 3, 'sky_quilt' if d else 'dusty_blue_quilt'), (5, 0, 'white_wool'))]
    g.mark('chest:sea_chest' if d else 'chest:dungeon', cx - 1, G + 1, cz - 5); g.mark('mob:drape' if d else 'mob:folding_bed', cx + 3, G + 1, cz - 3); g.mark('mob:drape' if d else 'mob:dust_bunny', cx - 3, G + 1, cz + 3); g.mark('point:under_covers', cx, G + 1, cz + 7); g.mark('sign:Lights out! (Not really. Bring a book.)', cx + 2, G + 2, cz + 8)
    [g.mark(f'point:surf_{n}', x, int(top[x, 114]) + 1, 114) for n, x in (('from', 28), ('to', 142))]; g.mark('point:sea_middle', 104, int(top[104, 78]) + 1, 78); [g.mark(m, x, int(top[x, z]) + 1, z) for m, x, z in ((('mob:eider:4', 112, 80), ('mob:guest:2', 92, 104), ('mob:drape', 96, 44)) if d else (('mob:linen_moth', 104, 78), ('mob:overtired', 92, 104)))]
    if not d: [hang(g, p, 14 + 20 * i, 30 + 20 * i, G + 1, 128) for i in range(3)]; g.mark('sign:Wash day. Everybody\'s. It got away from us.', 60, G + 2, 132)
    else: g.mark('sign:The Blanket Sea. Shoes off. Swell from the west.', 60, G + 2, 134)


# --- one big idea for each of the older places ------------------------------------------------------------------------------------
@dress('nightgate')
def balloon_bed(g, p):
    """Somebody tied three balloons to a bed. Awake they have come down over the ward roof."""
    for x in range(42, 47): g.set(x, 29, 13, f'{p.wood}_fence')  # the open side of the stair in the tower
    d, x, y, z = p.dream, 57, 48, 32
    if not d: g.where(44, 17, 24, 63, 25, 42, lambda X, Y, Z: (Y - 17 < 5 * np.exp(-((X - 54) / 6.) ** 2 - ((Z - 33) / 6.) ** 2) + value_noise(X, Z, 3, 4)) & (np.hypot(X - 54, Z - 33) < 8.6), patchwork(('dusty_rose_quilt', 'sheet'), 4)); g.line((54, 22, 40), (54, 11, 45), 'chain'); return
    g.box(x - 4, y, z - 6, x + 4, y, z + 6, 'cherry_planks'); g.box(x - 4, y + 1, z - 5, x + 4, y + 2, z + 4, 'white_wool'); g.box(x - 4, y + 3, z - 1, x + 4, y + 3, z + 5, 'rose_quilt'); g.box(x - 3, y + 3, z - 5, x + 3, y + 3, z - 3, 'cloudstuff'); g.box(x - 4, y, z - 7, x + 4, y + 6, z - 7, 'stripped_cherry_log[axis=x]'); g.box(x - 4, y, z + 7, x + 4, y + 4, z + 7, 'stripped_cherry_log[axis=x]')
    for a, b, h, m, n in ((-5, -4, 74, 'toy_red', 'white_wool'), (5, 0, 77, 'sky_quilt', 'white_wool'), (-3, 7, 70, 'butter_plaster', 'rose_quilt')):
        cx, cz = min(x + a, 60), z + b; g.where(cx - 8, h - 9, cz - 8, cx + 8, h + 8, cz + 8, lambda X, Y, Z: (X - cx) ** 2 + ((Y - h) * .88) ** 2 + (Z - cz) ** 2 < 50, Mat(lambda g_, X, Y, Z, r: choose((m, n), (((np.arctan2(Z - cz, X - cx) + pi) / (pi / 5)).astype(int) % 2), g_, X, Y, Z, r), m)); g.line((cx, h - 9, cz), (x, y + 6, z), 'chain'); g.set(cx, h - 9, cz, 'gold_block')
    g.line((x, y, z + 7), (x - 2, 11, z + 16), 'chain'); [g.set(x + e * 4, y + 5, z + 7, 'nightlight') for e in (-1, 1)]


@dress('lull')
def roof_cat(g, p):
    """The dormitory has a cat. In both layers it is asleep: it is a cat."""
    street_lamps(g, p, 9); d = p.dream; fur, belly, ear = ('orange_wool', 'white_wool', 'rosy_cheek') if d else ('sacking', 'sheet', 'dusty_rose_quilt'); bands = 'butter_plaster' if d else 'dusty_grey_quilt'; z = 23
    tube_along(g, [(48, 45, z), (58, 48, z), (72, 48, z), (84, 46, z)], 7, 6, fur, bands, 6); g.sphere(48, 46, z, 8.5, fur); tube_along(g, curve((42, 44, z), (32, 40, z + 10), (46, 34, z + 17), 10), 3, 2, fur, bands, 4)
    g.sphere(91, 46, z + 3, 7.6, fur); g.sphere(94, 43.5, z + 8, 3.8, belly); g.sphere(94, 45.5, z + 11, 1.2, ear)
    for e in (-1, 1): g.cone(91 + e * 4.6, 52, z + 1, 2.6, 5, fur, 0); g.sphere(91 + e * 4.6, 53, z + 2.6, 1.2, ear); g.line((91.5 + e * 2.2, 48, z + 10), (91.5 + e * 5, 47.4, z + 9), 'black_concrete', 1); g.line((94 + e * 3, 44, z + 10), (94 + e * 9, 45, z + 9), 'white_wool')
    for x in (66, 82): tube_along(g, [(x, 44, z + 5), (x + 2, 40, z + 10), (x + 6, 39, z + 12)], 2.8, 2.4, fur)
    if d: [g.sphere(100 + i * 3, 56 + i * 5, z + i, 1 + i * .5, 'cloudstuff') for i in range(4)]


@dress('mill')
def bed_wheel(g, p):
    """The other wheel: eight beds, one turn an afternoon. There is something up at the hub."""
    street_lamps(g, p, 7); d, cx, cy, z, R = p.dream, 22, 33, 5, 17; m = ('rose_quilt', 'butter_plaster', 'mint_quilt', 'sky_quilt') if d else ('dustwood', 'spruce_planks', 'weathered_copper', 'dustwood'); gone = lambda a: not d and value_noise(a * 3., 1., 1, 7) > .35
    for zz in (z - 2, z + 2):
        for a in np.arange(0, 2 * pi, .03):
            if gone(a): continue
            for r in (R, R - 1, 7): g.set(cx + r * cos(a), cy + r * sin(a), zz, m[int(a * 8 / pi) % 4])
        for k in range(8): a = k * pi / 4; gone(a) or g.line((cx, cy, zz), (cx + R * cos(a), cy + R * sin(a), zz), p.frame + '[axis=y]')
    for k in range(8):
        a = k * pi / 4; x, y = round(cx + R * cos(a)), round(cy + R * sin(a))
        if gone(a): continue
        g.box(x, y, z - 2, x, y, z + 2, p.frame + '[axis=z]'); g.box(x, y - 2, z, x, y - 1, z, 'chain'); g.box(x - 2, y - 4, z - 1, x + 2, y - 4, z + 1, f'{p.wood}_planks'); g.box(x - 1, y - 3, z - 1, x + 2, y - 3, z + 1, m[k % 4] if d else 'dusty_blue_quilt'); g.box(x - 2, y - 3, z - 1, x - 2, y - 2, z + 1, 'white_wool' if d else 'sheet'); g.set(x + 2, y - 2, z, 'nightlight' if d else 'lantern')
    for s in (-1, 1): [g.line((cx + s * 9, 9, zz), (cx, cy, zz), p.frame + '[axis=y]', 1) for zz in (z - 4, z + 4)]
    g.box(cx - 2, cy, z - 4, cx + 2, cy, z + 5, f'{p.wood}_planks'); g.box(cx - 2, cy + 1, z - 4, cx + 2, cy + 4, z + 5, 'air'); g.box(cx, 9, z + 6, cx, cy, z + 6, f'{p.wood}_planks'); g.ladder(cx, 10, z + 7, cy - 9, 'south'); g.box(cx - 1, cy, z + 6, cx + 1, cy, z + 8, f'{p.wood}_planks'); g.set(cx, cy, z + 7, 'ladder[facing=south]'); g.set(cx + 2, cy + 1, z + 5, 'lantern'); g.mark('chest:dream_cache' if d else 'chest:nightstand', cx, cy + 1, z - 3)


@dress('shut_gate')
def gate_ends(g, p):
    d = p.dream
    for x in (5, 74): g.tube(x, 1, 18, 5, 27, p.stone, t=1.5, inside='air'); g.disc(x, 19, 18, 4, f'{p.wood}_planks'); g.ring(x, 27, 18, 6.2, p.brick, t=1.6); [g.set(x + round(6 * cos(k * pi / 6)), 28, 18 + round(6 * sin(k * pi / 6)), p.brick) for k in range(0, 12, 2)]; g.cone(x, 28, 18, 5, 11, p.roof, 0); g.sphere(x, 40, 18, 1.4, 'moonrock' if d else 'candlewax_stone'); [g.set(x + a, 14, 23, 'nightlight' if d else 'lantern') for a in (-2, 2)]
    # somebody has put a nightcap on the right one
    tube_along(g, curve((56, 38, 18), (55, 62, 18), (40, 46, 26), 14), 7.4, 2, *(('plum_quilt', 'butter_plaster') if d else ('dusty_blue_quilt', 'dusty_grey_quilt')), 4); g.sphere(39, 44, 27, 3.6, 'cloudstuff' if d else 'feather_fill'); [g.sphere(56 + 7.6 * cos(a), 36, 18 + 7.6 * sin(a), 1.9, 'cloudstuff' if d else 'feather_fill') for a in np.arange(0, 6.2, .32)]


@dress('viaduct')
def rainbow(g, p):
    """Awake only the two ends are left, and they have gone grey."""
    bands = ('toy_red', 'orange_wool', 'toy_yellow', 'mint_quilt', 'sky_quilt', 'plum_quilt') if p.dream else ('dusty_rose_quilt', 'sheet', 'dusty_grey_quilt', 'dusty_blue_quilt', 'dusty_grey_quilt', 'dusty_blue_quilt')
    for i, m in enumerate(bands): g.where(0, 30, 11, 111, 87, 13, lambda X, Y, Z: (abs(np.hypot((X - 56) / 50., (Y - 30) / 52.) * 50 - (50 - i * 1.7)) < .95) & (p.dream | (Y < 44 + 7 * value_noise(X, Z * 9., 3, 5))), m)
    for x in (7, 105): g.sphere(x, 36, 12, 4.5, 'cloudstuff' if p.dream else 'feather_fill', squash=.6)
    for x in (16, 95): chimney(g, p, x, 20, 1, 30, 1.8)


@dress('maze')
def topiary(g, p):
    leaf = ('candyfloss', 'candyfloss_blue', 'candyfloss_gold', 'candyfloss') if p.dream else ('oak_leaves[persistent=true]',) * 4; y = 5
    if p.dream: teddy(g, 9, y, 8, 1.15, leaf[0], leaf[2], leaf[1]); teddy(g, 45, y, 44, 1.15, leaf[1], leaf[2], leaf[0])
    else: teddy(g, 9, y, 8, 1.15, leaf[0], 'spruce_leaves[persistent=true]', one_eye=True); g.where(36, y, 34, 53, y + 24, 53, lambda X, Y, Z: ((X - 45) ** 2 + (Y - y - 4) ** 2 + (Z - 44) ** 2 < 52) & (value_noise(X + Y * 1., Z * 1., 3, 2) < .4), leaf[0])
    for x in range(3, 53, 7):
        for z in (1, 27, 52): h = next((yy for yy in range(y + 8, y - 1, -1) if not g.free(x, yy, z)), y); h > y and g.set(x, h + 1, z, 'nightlight')
    for a, b in (((9, 30, 8), (45, 22, 9)), ((45, 22, 9), (45, 30, 44)), ((45, 30, 44), (9, 22, 45)), ((9, 22, 45), (9, 30, 8))): fairy(g, a, b, 7, 3)
    for x, z, m in ((45, 9, leaf[2]), (9, 45, leaf[0])):  # a duck, and another duck
        g.sphere(x, y + 4, z, 6, m, squash=.8); g.sphere(x, y + 12, z + 2, 3.8, m); g.sphere(x, y + 11.5, z + 6, 1.7, 'orange_wool' if p.dream else 'spruce_leaves[persistent=true]', squash=.6); g.cone(x, y + 6, z - 6, 2, 5, m, 0)


@dress('pine')
def pool_edge(g, p):
    """A pond, not a tank."""
    g.where(0, 4, 0, 59, 4, 59, lambda X, Y, Z: np.hypot(X - 29.5, Z - 29.5) > 27.5 + 2.5 * value_noise(X, Z, 6, 3), p.turf); g.where(0, 0, 0, 59, 3, 59, lambda X, Y, Z: np.hypot(X - 29.5, Z - 29.5) > 27.5 + 2.5 * value_noise(X, Z, 6, 3), 'dirt')
    street_lamps(g, p, 7); rng = np.random.default_rng(5)
    for a in np.arange(0, 6.28, .3): x, z = 29.5 + 28.6 * cos(a), 29.5 + 28.6 * sin(a); g.free(round(x), 5, round(z)) and g.set(round(x), 5, round(z), ('dream_poppy', 'oxeye_daisy', 'lavender')[rng.integers(3)] if p.dream else 'short_grass')


# --- between the places -------------------------------------------------------------------------------------------------------------
QUILTS = ('sky_quilt', 'rose_quilt', 'mint_quilt', 'plum_quilt')


def cellar(g, x0, z0, x1, z1, y, p, chest='chest:dungeon', mobs=('mob:crumb', 'mob:folding_bed')):
    """Two rooms and a passage under the ground, reached by a ladder in the first. y: floor."""
    m = (x0 + x1) // 2; g.hollow(x0, y, z0, m - 2, y + 5, z1, p.stone, floor='chalkstone' if not p.dream else 'birch_planks'); g.hollow(m + 1, y, z0, x1, y + 5, z1, p.stone, floor='chalkstone' if not p.dream else 'birch_planks'); c = (z0 + z1) // 2; g.box(m - 2, y + 1, c, m + 1, y + 2, c, 'air'); g.box(m - 1, y, c, m, y, c, p.base); g.box(m - 1, y + 3, c, m, y + 3, c, p.base)
    for z in (c - 1, c + 1): g.box(m - 1, y + 1, z, m, y + 2, z, p.base)
    g.set(x0 + 1, y + 4, z1 - 1, 'lantern[hanging=true]'); g.set(x1 - 1, y + 4, z0 + 1, 'lantern[hanging=true]'); g.shelf(m + 3, y + 1, z0 + 1, max(2, x1 - m - 5), 3, 'south', mix(('white_wool', 2), ('barrel[facing=south]', 3), ('bookshelf', 2))); g.crates(x0 + 2, y + 1, z1 - 2, 4); sleeper(g, m + 3, y + 1, z1 - 2, 'south', 'rumpled')
    g.mark(mobs[0], (x0 + m) // 2, y + 1, c); g.mark(mobs[1], (m + x1) // 2, y + 1, c); g.mark(chest, x1 - 1, y + 1, c)


@two('stairway', (52, 86, 52), (26, 1, 26))
def stairway(g, p):
    """A staircase into the sky. Awake it stops where people stopped believing in it."""
    d, c = p.dream, 26; g.disc(c, 1, c, 8, p.way); g.ring(c, 1, c, 9, p.brick, t=1.4); g.where(16, 1, 16, 36, 1, 36, lambda X, Y, Z: (value_noise(X, Z, 3, 2) > .2) & (np.hypot(X - c, Z - c) < 7.5), p.turf); n = 116 if d else 13
    for k in range(n):
        a = k * .14 + pi / 2; r = 12 + 5 * sin(k / 18.); x, z = c + cos(a) * r, c + sin(a) * r; y = 1 + k // 2; half = '_slab[type=bottom]' if k % 2 else ''; m = QUILTS[k // 6 % 4] if d else 'chalkstone'
        for w, da in ((w, da) for w in np.arange(-2.4, 2.5, .5) for da in (0, .05, .1)): X, Z = c + cos(a + da) * (r + w), c + sin(a + da) * (r + w); g.set(X, y + (0 if not half else 1), Z, m + half); d or g.box(X, 1, Z, X, y, Z, p.stone)
        if k % 9 == 4 and d: g.set(c + cos(a) * (r + 3), y + 1, c + sin(a) * (r + 3), 'nightlight'); g.set(c + cos(a) * (r + 3), y, c + sin(a) * (r + 3), 'chain')
    if d:
        a = n * .14 + pi / 2; r = 12 + 5 * sin(n / 18.); x, z = round(c + cos(a) * r), round(c + sin(a) * r); y = 1 + n // 2; g.sphere(c, y, c, 9.4, 'cloudstuff', squash=.4); g.where(c - 9, y + 1, c - 9, c + 9, y + 6, c + 9, lambda *q: True, 'air'); g.disc(c, y, c, 8, 'sewn_lawn'); g.line((x, y, z), (c, y, c), 'cloudstuff', 2); g.box(min(x, c) - 1, y + 1, min(z, c) - 1, max(x, c) + 1, y + 5, max(z, c) + 1, 'air')
        g.arch(c, y + 1, c - 4, 3, 5, 'candlewax_stone', 'south', 1, 'pointed', 'elsewhere'); g.tree(c - 6, y + 1, c + 2, 'cherry', 8, None, 'candyfloss'); g.garden(c + 2, y, c + 2, c + 6, c + 5, ('dream_poppy', 'pink_tulip'), 'sewn_lawn'); g.mark('chest:dream_cache', c + 4, y + 1, c - 2); g.mark('sign:Down is through the arch. Down is always through the arch.', c + 3, y + 2, c - 4); tea(g, p, c - 3, y + 1, c + 1, 3); g.mark('mob:guest:2', c, y + 1, c + 4)
        [g.sphere(c + 17 * cos(b), 14 + 9 * i, c + 17 * sin(b), 3.4, 'cloudstuff', squash=.5) for i, b in enumerate((.4, 2.1, 3.9, 5.4, 1.2))]
    else: a = n * .14 + pi / 2; g.rocks(c + 14 * cos(a + .3), 2, c + 14 * sin(a + .3), 2, AWAKE.stone); g.mark('sign:Mind the step after the last one.', c, 3, c + 9); g.lamp_post(c + 5, 1, c + 5, 4, 'spruce_fence', 'lantern'); g.mark('mob:yawn', c, 2, c - 4)


@two('pillow_house', (40, 66, 40), (20, 14, 20))
def pillow_house(g, p):
    """A house that floats on its own pillow. Awake: the hole it left, and the cellar it could not take along."""
    G, c, d = 14, 20, p.dream
    if d:
        y = G + 26; g.where(4, y - 5, 5, 36, y + 5, 35, lambda X, Y, Z: (abs(X - c) / 15.5) ** 2.8 + (abs(Y - y) / 5.) ** 2.8 + (abs(Z - c) / 14.) ** 2.8 <= 1, Mat(lambda g_, x, y_, z, r: choose(('white_wool', 'rose_quilt'), ((x + z) // 4 % 2).astype(int), g_, x, y_, z, r), 'white_wool')); [g.sphere(c + a * 14, y, c + b * 12.5, 2.2, 'plum_quilt') for a in (-1, 1) for b in (-1, 1)]
        g.house(13, y + 5, 13, 26, 24, 5, 'butter_plaster', 'stripped_cherry_log', 'tearose_tile', 'lavender_brick', 'birch_planks', 'south', wood='cherry'); tube_along(g, curve((20, y + 19, 18), (30, y + 25, 18), (34, y + 13, 20), 8), 4.6, 1.8, 'plum_quilt', 'butter_plaster', 3); g.sphere(34, y + 11, 20, 2.4, 'moonrock'); g.mark('chest:dream_cache', 24, y + 6, 15); g.mark('mob:guest:2', 20, y + 6, 27)
        g.box(c, G + 1, 31, c, y + 4, 31, 'cherry_planks'); g.ladder(c, G + 1, 32, y + 4 - G, 'south'); g.set(c, y + 5, 32, 'air'); g.disc(c, G, c, 9, 'sewn_lawn'); g.garden(12, G, 12, 28, 26, p.plants, 'sewn_lawn', density=.5); [g.line((c + a * 9, G + 1, c + b * 9), (c + a * 13, y - 3, c + b * 11), 'chain[axis=y]') for a, b in ((-1, -1), (1, -1), (-1, 1))]; g.mark('sign:Out. (Up.)', c + 2, G + 2, 32)
    else:
        g.box(12, G - 1, 12, 27, G + 3, 25, 'air'); g.box(12, G - 2, 12, 27, G - 2, 25, p.way); g.walls(11, G - 2, 11, 28, G, 26, p.stone); g.where(11, G + 1, 11, 28, G + 3, 26, lambda X, Y, Z: ((X < 12) | (X > 27) | (Z < 12) | (Z > 25)) & (value_noise(X + Z * 1., Y * 0., 3, 4) * 3 + 1 > Y - G), p.stone); g.stairs(19, G - 1, 25, 2, p.base, 'south', 3) ; g.stove(14, G - 1, 13, 'south', 'bricks', 4); sleeper(g, 24, G - 1, 14, 'north'); g.box(25, G - 2, 21, 25, G - 2, 21, 'air'); g.ladder(25, G - 9, 21, 7, 'north'); g.box(25, G - 9, 22, 25, G - 3, 22, p.stone); cellar(g, 8, 13, 30, 23, G - 10, p); g.ladder(25, G - 9, 21, 7, 'north'); g.box(25, G - 2, 22, 25, G - 1, 22, p.stone); g.box(25, G - 5, 21, 25, G - 1, 21, 'ladder[facing=north]'); g.mark('sign:Gone up. Rent paid until Thursday.', 18, G + 1, 28); g.mark('mob:overtired', 20, G - 1, 20)


@two('toy_corner', (56, 40, 48), (28, 2, 24))
def toy_corner(g, p):
    """What a nursery floor looks like if you are small. In the dream you are."""
    G, d = 2, p.dream; red, blue, yellow, green = ('toy_red', 'toy_blue', 'toy_yellow', 'toy_green') if d else ('dusty_rose_quilt', 'dusty_blue_quilt', 'dusty_grey_quilt', 'mossy_cobblestone')
    g.where(2, G, 2, 53, G, 45, lambda X, Y, Z: np.hypot((X - 28) / 25., (Z - 24) / 21.) + value_noise(X, Z, 5, 2) * .12 < 1, patchwork((blue, yellow, red, green), 6, 'white_wool' if d else 'sheet'))
    # a castle of blocks, hollow, with a door
    for x, z in ((8, 8), (22, 8), (8, 20), (22, 20)): [toy_block(g, x, G + 1 + 6 * i, z, 6, (red, blue, yellow, green)[(x + z + i) % 4]) for i in range(2 + (x == 8) + (z == 8))]
    g.box(13, G + 1, 9, 22, G + 11, 12, yellow); g.box(13, G + 1, 21, 22, G + 11, 24, red); g.box(9, G + 1, 13, 12, G + 11, 20, green); g.box(23, G + 1, 13, 26, G + 11, 20, blue); g.box(12, G + 1, 12, 23, G + 9, 21, 'air'); g.box(12, G + 10, 12, 23, G + 10, 21, 'white_wool' if d else 'sheet'); g.arch(18, G + 1, 24, 4, 6, None, 'south', 4); [g.set(x, G + 9, z, 'nightlight' if d else 'lantern[hanging=true]') for x in (14, 21) for z in (14, 19)]
    g.cone(18, G + 11, 17, 6, 9, red, 0); g.sphere(18, G + 21, 17, 1.6, 'nightlight' if d else yellow); g.mark('chest:toy_chest', 14, G + 1, 14); g.mark('mob:big_teddy' if d else 'mob:folding_bed', 19, G + 1, 16); g.mark('mob:alarm_clock' if d else 'mob:crumb', 15, G + 1, 19)
    # rocking horse
    x, z = 41, 16; coat = 'white_wool' if d else 'sacking'
    for s in (-1, 1): tube_along(g, [(x - 11, G + 4, z + s * 4), (x - 6, G + 1.4, z + s * 4), (x, G + 1, z + s * 4), (x + 6, G + 1.4, z + s * 4), (x + 11, G + 4, z + s * 4)], 1, 1, red); [g.line((x + e * 6, G + 2, z + s * 4), (x + e * 4, G + 11, z + s * 2), coat, 1.3) for e in (-1, 1)]
    if d: tube_along(g, [(x - 6, G + 13, z), (x + 6, G + 13, z)], 4, 4.2, coat); tube_along(g, [(x + 6, G + 14, z), (x + 10, G + 21, z)], 3, 2.4, coat); tube_along(g, [(x + 9, G + 22, z), (x + 15, G + 20, z)], 2.6, 1.9, coat); tube_along(g, [(x + 5, G + 17, z), (x + 8, G + 24, z)], 1.3, 1.3, red); g.set(x + 12, G + 23, z + 2, 'black_concrete'); g.set(x + 12, G + 23, z - 2, 'black_concrete'); tube_along(g, [(x - 9, G + 15, z), (x - 14, G + 10, z)], 1.6, .8, red); g.box(x - 3, G + 17, z - 3, x + 2, G + 17, z + 3, blue)
    else: tube_along(g, [(x - 6, G + 10, z), (x + 6, G + 13, z)], 4, 3, coat); g.sphere(x + 14, G + 2, z + 8, 3, coat); g.sphere(x + 17, G + 2, z + 9, 2, coat); [g.sphere(x - 2 + i * 2, G + 14, z, 1.3, 'feather_fill') for i in range(3)]
    # ball, top, and a teddy that has seen things
    g.where(28, G + 1, 31, 41, G + 13, 44, lambda X, Y, Z: (X - 34) ** 2 + (Y - G - 6) ** 2 + (Z - 37) ** 2 <= 33, Mat(lambda g_, x_, y, z_, r: choose((red, 'white_wool' if d else 'sheet', blue, yellow), ((np.arctan2(z_ - 37, x_ - 34) + pi) / (pi / 4)).astype(int) % 4, g_, x_, y, z_, r), red)); teddy(g, 14, G + 1, 34, .9, 'teddy_fur' if d else 'sacking', 'butter_plaster' if d else 'sheet', one_eye=not d)
    g.cone(48, G + 1, 34, 0, 5, yellow, 4); g.cone(48, G + 6, 34, 4, 3, red, 1); g.box(48, G + 9, 34, 48, G + 12, 34, 'gold_block' if d else 'dustwood[axis=y]')
    g.mark('sign:TIDY UP. (Last warning. Two hundred years of last warnings.)', 28, G + 2, 44); g.mark('mob:guest:2' if d else 'mob:dust_bunny', 28, G + 1, 28)


@two('upwell', (34, 86, 34), (17, 26, 17))
def upwell(g, p):
    """A well. In the dream you fall the other way."""
    G, c, d = 26, 17, p.dream; g.disc(c, G, c, 6, p.way); g.tube(c, 3, c, 3, G - 1, p.stone, t=1); g.cyl(c, 4, c, 2, G + 1, 'air'); g.disc(c, 3, c, 3, p.stone); g.ring(c, G + 1, c, 3, p.brick, t=1); g.box(c, G + 1, c + 3, c, G + 1, c + 3, f'{p.wood}_slab[type=bottom]')
    for s in (-1, 1): g.box(c + s * 3, G + 2, c, c + s * 3, G + 5, c, p.frame + '[axis=y]')
    if d:
        T = G + 46; g.cyl(c, 4, c, 2, T - 3, 'updraught'); g.cone(c, T - 9, c, 3, 9, mix(('cloudstuff', 4), ('white_wool', 1)), r2=12); g.disc(c, T, c, 12.5, 'sewn_lawn'); g.cyl(c, T - 9, c, 2, 10, 'updraught'); g.ring(c, T, c, 3, 'candlewax_stone', t=1); g.tree(c - 7, T + 1, c - 4, 'cherry', 9, None, 'candyfloss_blue'); g.tree(c + 6, T + 1, c + 6, 'cherry', 7, None, 'candyfloss'); tea(g, p, c + 5, T + 1, c - 5, 3); g.mark('chest:dream_cache', c - 5, T + 1, c + 6); g.mark('mob:guest:2', c + 4, T + 1, c + 1); g.mark('mob:eider:2', c - 4, T + 1, c); g.garden(c - 9, T, c + 2, c - 6, c + 5, p.plants, 'sewn_lawn')
        g.mark('sign:WELL. Down is up. Please mind your hat.', c + 1, G + 2, c + 5); [g.set(c + round(12 * cos(a)), T - 1 - i % 3, c + round(12 * sin(a)), 'nightlight') for i, a in enumerate(np.arange(0, 6.2, .52))]; g.box(c + 3, T - 0, c, c + 3, T, c, 'candlewax_stone')
        g.arch(c, T + 1, c - 9, 3, 4, 'candlewax_stone', 'south', 1, 'pointed', 'elsewhere')
    else:
        g.hip(c - 4, G + 6, c - 4, c + 4, c + 4, p.roof, .8); g.box(c - 2, G + 5, c, c + 2, G + 5, c, p.frame + '[axis=x]'); g.ladder(c, 4, c - 2, G - 1, 'south'); g.set(c, G + 2, c - 3, p.stone); [g.set(c + e, G + 1, c - 2, f'{p.wood}_planks') for e in (-1, 1)]; g.box(c, 4, c - 3, c, G, c - 3, p.stone); g.box(c + 1, 4, c + 1, c + 1, 4, c + 1, 'lantern'); g.hollow(2, 3, 5, 12, 9, 15, p.stone, floor='chalkstone'); g.hollow(20, 3, 18, 32, 9, 31, p.stone, floor='chalkstone'); g.hollow(3, 3, 20, 14, 9, 31, p.stone, floor='chalkstone')
        g.box(12, 4, c - 1 - 2, c - 2, 6, c - 2, 'air'); g.box(c - 3, 3, c - 3, c - 2, 3, c - 2, 'chalkstone'); g.box(c + 2, 4, c, 26, 6, c + 1, 'air'); g.box(c + 2, 3, c, 26, 3, c + 1, 'chalkstone'); g.box(24, 4, c + 1, 26, 6, 18, 'air'); g.box(14, 4, 25, 20, 6, 26, 'air'); g.box(14, 3, 25, 20, 3, 26, 'chalkstone')
        for x, z in ((3, 6), (11, 6), (21, 30), (31, 19), (4, 30), (13, 21)): g.set(x, 4, z, 'lantern')
        for i in range(3): sleeper(g, 23 + 3 * i, 4, 29, 'south', 'rumpled')
        g.shelf(4, 4, 6, 6, 3, 'south'); g.mark('mob:folding_bed', 26, 4, 24); g.mark('mob:crumb', 7, 4, 11); g.mark('mob:linen_moth', 8, 4, 25); g.mark('chest:dungeon', 4, 4, 22); g.mark('chest:under_shelf', 31, 4, 30); g.mark('sign:Dry since the Year Awake. We looked.', c + 1, G + 2, c + 5)


@two('clock_graves', (36, 26, 32), (18, 2, 16))
def clock_graves(g, p):
    G, d = 2, p.dream; g.where(1, G, 1, 34, G, 30, lambda X, Y, Z: np.hypot((X - 18) / 16., (Z - 16) / 14.) + value_noise(X, Z, 4, 5) * .15 < 1, p.turf)
    if d:  # one watch, half sunk, still going
        for y in range(0, 22):
            for x in range(4, 33):
                q = hypot(x - 18, y - 9)
                if q <= 11.4: z = 12 + (y - 9) // 5; g.box(x, G + y, z, x, G + y, z + 3, 'gold_block' if q > 9.6 else 'butter_plaster'); q <= 9.6 and g.set(x, G + y, z + 3, 'white_concrete')
        f = lambda y: 15 + (y - 9) // 5
        for a in range(12): x, y = 18 + 8.3 * cos(a * pi / 6), 9 + 8.3 * sin(a * pi / 6); g.set(round(x), G + round(y), f(round(y)) + 1, 'nightlight')
        for a, L in ((pi / 2 - 4.17 * pi / 6, 5), (pi / 2 - pi / 3, 7)): [g.set(round(18 + t * cos(a)), G + round(9 + t * sin(a)), f(round(9 + t * sin(a))) + 1, 'black_concrete') for t in np.arange(0, L, .5)]
        g.ring(18, G + 23, 16, 2, 'gold_block', 1, 'z'); g.mark('mob:alarm_clock', 18, G + 1, 25); g.mark('chest:dream_cache', 18, G + 1, 10); g.mark('sign:Ten past four. Do not wind.', 12, G + 2, 24)
    else:
        g.railing(((3, G + 1, 4), (33, G + 1, 4), (33, G + 1, 28), (20, G + 1, 28)), 'iron_bars', 'cobblestone_wall', 5); g.railing(((3, G + 1, 4), (3, G + 1, 28), (15, G + 1, 28)), 'iron_bars', 'cobblestone_wall', 5)
        for i in range(14): x, z = 6 + (i % 5) * 6, 8 + (i // 5) * 7; g.set(x, G + 1, z, 'chalkstone'); g.set(x, G + 2, z, 'mantel_clock[facing=south]'); g.box(x, G, z + 1, x, G, z + 2, 'coarse_dirt'); i % 3 or g.set(x, G + 1, z + 1, 'candle[candles=2,lit=true]')
        for i, t in enumerate(('RRRING. Beloved by nobody. 5.45 to the end.', 'Here lies Snooze. Nine more minutes.', 'Stopped by a slipper, thrown in anger.')): g.mark(f'sign:{t}', 6 + i * 12, G + 1, 10 + i * 7)
        g.tree(30, G + 1, 24, 'dead', 9); g.mark('mob:mare', 18, G + 1, 18); g.mark('chest:nightstand', 31, G + 1, 7)


@two('great_tea', (52, 44, 44), (26, 3, 22))
def great_tea(g, p):
    """A teapot as big as a chapel. It has been pouring since ten past four."""
    G, d = 3, p.dream; china, trim = ('white_concrete', 'rosy_cheek') if d else ('calcite', 'dusty_rose_quilt'); tea_ = 'orange_stained_glass'
    cup = lambda x, z, r, h, m: (g.cone(x, G + 1, z, r * .6, h, m, r2=r), g.cone(x, G + 3, z, r * .62 - 1.6, h - 2, 'air', r2=r - 1.6), g.ring(x, G + h, z, r, trim, t=1.5), g.ring(x + r + 1, G + 1 + h // 2, z, 4, m, 1.4, 'z'), g.where(x - r + 1, G + 1, z - r + 1, x + r - 1, G + h, z + r - 1, lambda X, Y, Z: np.hypot(X - x, Z - z) < r * .6 + (r * .4) * (Y - G - 1) / h - 1.6, None))
    g.disc(17, G, 25, 15, china); g.ring(17, G, 25, 15.5, trim, t=1.6); g.ring(17, G + 1, 25, 16, china, t=1); cup(17, 25, 11, 11, china); g.cone(17, G + 3, 25, 5, 6, 'water', r2=8)
    if d:
        g.sphere(38, G + 24, 15, 10, china, t=2, squash=.85, inside='air'); g.where(28, G + 23, 5, 48, G + 25, 25, lambda X, Y, Z: (np.hypot(X - 38, Z - 15) > 9.2) & (np.hypot(X - 38, Z - 15) < 11), trim); g.cone(38, G + 32, 15, 5, 3, trim, r2=1); g.sphere(38, G + 36, 15, 1.8, 'gold_block'); tube_along(g, [(30, G + 22, 18), (25, G + 26, 21), (20, G + 30, 24)], 3, 1.7, china); tube_along(g, [(46, G + 20, 11), (51, G + 25, 9), (46, G + 30, 11)], 1.6, 1.6, china); g.box(17, G + 9, 25, 18, G + 29, 26, tea_); g.line((20, G + 30, 24), (17, G + 29, 25), tea_, 1)
        for i in range(4): g.box(37 + (i % 2) * 2, G + 1, 13 + (i // 2) * 4, 37 + (i % 2) * 2, G + 14, 13 + (i // 2) * 4, 'candlewax_stone')
        g.stairs(47, G + 1, 35, 13, 'cherry_planks', 'north', 3); g.box(44, G + 13, 15, 48, G + 13, 22, 'cherry_planks'); g.where(29, G + 19, 6, 47, G + 19, 24, lambda X, Y, Z: np.hypot(X - 38, Z - 15) < 7.2, 'birch_planks'); g.box(42, G + 20, 14, 48, G + 23, 16, 'air'); g.box(43, G + 19, 14, 48, G + 19, 16, 'cherry_planks')
        for zz in range(21, 16, -1): g.box(46, G + 14, zz, 48, G + 35 - zz, zz, 'cherry_planks'); g.box(46, G + 36 - zz, zz, 48, G + 39 - zz, zz, 'air')
        g.box(46, G + 14, 14, 48, G + 18, 16, 'cherry_planks'); g.mark('chest:dream_cache', 36, G + 20, 12); g.mark('mob:host', 40, G + 20, 17); g.mark('mob:guest:3', 30, G + 1, 36); g.set(38, G + 20, 10, 'nightlight'); g.set(38, G + 20, 20, 'nightlight')
        for x, z, m in ((36, 36, 'white_concrete'), (40, 38, 'smooth_quartz'), (37, 39, 'white_concrete')): g.box(x, G + 1, z, x + 2, G + 3, z + 2, m)
    else:
        g.where(4, G + 3, 12, 14, G + 13, 24, lambda X, Y, Z: (X + Y + Z) % 23 < 9, 'air'); g.sphere(40, G + 4, 16, 9, china, t=2, squash=.8, inside='air'); g.where(30, G + 7, 6, 50, G + 14, 26, lambda X, Y, Z: value_noise(X * 1., Z * 1., 4, 2) * 4 + 8 < Y - G + 3, 'air'); g.box(39, G + 1, 23, 41, G + 4, 26, 'air'); g.mark('chest:nightstand', 38, G + 2, 13); g.mark('mob:drape' if d else 'mob:folding_bed', 41, G + 2, 17); sleeper(g, 42, G + 1, 30, 'north'); g.mark('sign:Do not lick.', 30, G + 2, 36)
        g.where(33, G + 1, 9, 47, G + 1, 23, lambda X, Y, Z: np.hypot(X - 40, Z - 16) < 6.5, 'coarse_dirt')


@two('lone_door', (18, 14, 14), (9, 1, 7))
def lone_door(g, p):
    """A door with nothing on either side of it. Both layers have it, and it goes between them."""
    d = p.dream; g.disc(9, 1, 7, 5, p.way); g.ring(9, 1, 7, 5.5, p.brick, t=1); g.arch(9, 2, 7, 3, 6, 'candlewax_stone' if d else 'chalkstone', 'south', 1, 'pointed', 'elsewhere'); [g.box(x, 2, 7, x, 5, 7, p.frame + '[axis=y]') for x in (6, 12)]; [g.set(x, 6, 7, 'nightlight' if d else 'lantern') for x in (6, 12)]; g.tree(3, 2, 4, 'cherry' if d else 'dead', 8, None, 'candyfloss_gold' if d else None); g.mark('sign:PULL. (It says pull on the other side as well.)', 12, 3, 10); g.set(4, 2, 10, 'spruce_stairs[facing=south]' if not d else 'cherry_stairs[facing=south]')


# --- the air of the dream, and dust sheets for the waking side --------------------------------------------------------------------
def fluffy(name, leaf, h):
    @prefab(name, (15, h + 9, 15))
    def t(g):
        n = h + int(g.rng.random() * 3); g.box(7, 0, 7, 7, n, 7, 'stripped_cherry_log[axis=y]'); g.line((7, n - 4, 7), (10, n - 1, 8), 'stripped_cherry_log[axis=y]'); g.line((7, n - 5, 7), (4, n - 2, 6), 'stripped_cherry_log[axis=y]')
        for x, y, z, r in ((7, n + 1, 7, 4.2), (10, n - 1, 8, 3.2), (4, n - 2, 6, 3), (8, n + 4, 6, 2.8), (6, n - 1, 10, 2.6)): g.sphere(x, y, z, r, leaf, squash=.8)
    return t


fluffy('floss_pink', 'candyfloss', 9); fluffy('floss_blue', 'candyfloss_blue', 11); fluffy('floss_gold', 'candyfloss_gold', 8)


@prefab('low_cloud', (15, 34, 13))
def low_cloud(g):
    y = 24 + int(g.rng.random() * 6)
    for x, z, r in ((7, 6, 4), (4, 6, 2.8), (11, 7, 3), (8, 4, 2.6)): g.sphere(x, y + (r > 3.5), z, r, 'cloudstuff', squash=.55)
@prefab('stray_steps', (13, 22, 7))
def stray_steps(g):
    for k in range(10): g.box(1 + k, k * 2 // 2, 2, 1 + k, k * 2 // 2, 4, QUILTS[k // 3 % 4] + '_slab[type=top]')
    g.set(10, 10, 3, 'nightlight'); g.sphere(11, 9, 3, 1.4, 'cloudstuff')
@prefab('pillow_rock', (13, 7, 11))
def pillow_rock(g): m = QUILTS[int(g.rng.random() * 4)]; g.where(0, 0, 0, 12, 6, 10, lambda X, Y, Z: (abs(X - 6) / 5.6) ** 2.6 + (abs(Y - 2) / 2.8) ** 2.6 + (abs(Z - 5) / 4.4) ** 2.6 <= 1, Mat(lambda g_, x, y, z, r: choose(('white_wool', m), ((x + z) // 3 % 2).astype(int), g_, x, y, z, r), m))
@prefab('star_on_string', (5, 34, 5))
def star_on_string(g): y = 13 + int(g.rng.random() * 16); g.set(2, y, 2, 'moonrock'); [g.set(2 + a, y + b, 2 + c, f'end_rod[facing={f}]') for a, b, c, f in ((1, 0, 0, 'east'), (-1, 0, 0, 'west'), (0, 1, 0, 'up'), (0, -1, 0, 'down'), (0, 0, 1, 'south'), (0, 0, -1, 'north'))]
@prefab('toy_litter', (9, 8, 9))
def toy_litter(g): r = g.rng.random(); toy_block(g, 1, 0, 1, 4, ('toy_red', 'toy_blue', 'toy_yellow', 'toy_green')[int(r * 4)]); r > .4 and toy_block(g, 5, 0, 4, 3, 'toy_yellow' if r < .7 else 'toy_blue'); r > .7 and toy_block(g, 2, 4, 2, 3, 'toy_red')
@prefab('under_a_sheet', (9, 12, 9))
def under_a_sheet(g):
    """Something with a dust sheet over it. Nobody remembers what."""
    r = g.rng.random(); h = 5 + int(r * 5); R = lambda Y: (1.5 if Y > h - 2 else 2.2) + max(0, 2.5 - Y) * .7
    for y in range(h + 1): g.where(0, y, 0, 8, y, 8, lambda X, Y, Z: np.hypot(X - 4, Z - 4) <= R(y) + .5 * np.sin(np.arctan2(Z - 4, X - 4) * 6) * (y < 4), 'sheet')
    if r > .5: g.box(6, h - 4, 4, 7, h - 3, 4, 'sheet')
@prefab('bare_giant', (17, 22, 17))
def bare_giant(g): g.tree(8, 0, 8, 'dead', 14, 'dustwood[axis=y]'); [g.set(8 + a, 9 + b, 8 + c, 'lantern[hanging=true]') for a, b, c in ((3, 0, 1), (-3, 1, -2)) if not g.free(8 + a, 10 + b, 8 + c)]


# --- where everything lies ---------------------------------------------------------------------------------------------------
for b, name, dist, deg, icon, hint in (('nightgate', 'The Nightgate', 0, 0, 'house', 'The watch, a stove and one spare bed'), ('lull', 'Lull', 320, 0, 'town', 'Terraces, a dormitory, a wardrobe three storeys high'), ('mill', 'The Weir Mill', 480, 180, 'mill', 'A wheel turning in no water'), ('belfry', 'The Old Belfry', 560, 248, 'tower', 'Seven bells on a candlestick'),
                                      ('pine', 'The Lighthouse Pine', 640, 67, 'tree', 'A cradle at the top of the tallest tree'), ('shut_gate', 'The Shut Gate', 780, 135, 'gate', 'Bolted from the inside'), ('viaduct', 'The Viaduct', 700, 345, 'bridge', 'Do not ask about the piers'), ('maze', 'The Clipped Mile', 340, 100, 'garden', 'Two miles of hedge, folded up'),
                                      ('noon', 'The Round Garden', 820, 32, 'garden', 'The grass still leans towards it'), ('kings_bed', 'The King\'s Bed', 132, 62, 'castle', 'A bed as big as a hill, and somebody in it'), ('kings_house', 'The King\'s House', 190, 300, 'castle', 'A palace like a four-poster bed, and nobody has put the lights out')):
    site(b, name, dist, deg, icon=icon, hint=hint, mirror=b + '_dream', safe=b == 'nightgate', known=b in ('nightgate', 'lull'), pad=14)
repeat('ward_tent', 11, ['counterpane', 'low_fields', 'lavender_rows'], .6, mirror='summer_house'); repeat('washhouse', 15, None, .55, mirror='washhouse_dream'); repeat('outfield_farm', 16, ['counterpane', 'low_fields', 'lavender_rows'], .6, mirror='outfield_farm_dream')
repeat('blanket_chest', 13, None, .5); repeat('sheep_stile', 14, None, .5, mirror='banquet')
site('sky_castle', 'Castles in the Air', 960, 290, y=150, icon='castle', hint='Look up. No, further', mirror='sky_castle_dream')
site('chimneys', 'The Four Chimneys', 872, 290, icon='house', hint='The houses have gone up. The fires are still lit', mirror='chimneys_dream', pad=10)
site('blanket_sea', 'The Blanket Sea', 360, 205, icon='boat', hint='Wash day got out of hand', mirror='blanket_sea_dream', pad=14)
repeat('stairway', 13, None, .7, mirror='stairway_dream'); repeat('pillow_house', 12, None, .7, mirror='pillow_house_dream'); repeat('toy_corner', 14, None, .65, mirror='toy_corner_dream'); repeat('upwell', 13, None, .65, mirror='upwell_dream')
repeat('clock_graves', 15, None, .6, mirror='clock_graves_dream'); repeat('great_tea', 15, None, .6, mirror='great_tea_dream'); repeat('lone_door', 9, None, .6, mirror='lone_door_dream')


# --- repairs over the finished plans, relative to the base cell: rails at open edges, legs, chains and lamps (tools/holes.py, tools/light.py) ---
from patch import patch  # noqa: E402
from wk import cur  # noqa: E402

patch(cur, {
    'chimneys': {'lavender_brick': '-13,4,-12:-13,9,-12'},
    'chimneys_dream': {'candlewax_stone': '-13,4,-12:-13,9,-12'},
    'kings_bed_dream': {'air': '82,7,55'},
    'lull_free': {'spruce_fence': '-7,1,34 -7,1,43 2,1,47 2,5,2'},
    'lull_share': {'air': '54,15,-7:54,15,-6'},
    'maze_wild': {'air': '4,5,24:4,7,24',
        'spruce_fence': '-5,1,-5:-5,4,-5 5,1,-5:5,4,-5'},
    'morning_free': {'spruce_stairs[facing=north,half=top]': '-1,1,-10:1,1,-10',
        'spruce_stairs[facing=south,half=top]': '-1,1,2:1,1,2'},
    'nightgate': {'air': '21,1,12:21,2,12 21,2,11:21,4,11 21,4,10:21,6,10 21,6,9:21,8,9 21,9,8:21,10,8'},
    'pillow_house': {'spruce_log[axis=y]': '5,-9,2:5,-6,2'},
    'pine': {'air': '-11,6,1 -6,48,-8:-6,49,-8 -5,48,-9:-5,49,-9 -4,48,-9:-4,49,-9 -3,48,-10:0,48,-10 -3,49,-10:0,49,-10 4,48,9:4,49,9 5,48,9:5,49,9 6,48,8:6,49,8 7,48,7:7,49,7 8,48,6:8,49,6',
        'lantern[hanging=true]': '-11,7,1',
        'chain': '-11,8,1:-11,11,1'},
    'pine_dream': {'air': '-29,1,4 -11,7,1 -5,32,-10 2,1,-29 23,1,16 27,1,-8'},
    'sky_castle_dream': {'air': '-34,12,-38:-34,20,-38 -34,18,-34:-34,18,-33 -34,19,-40:-34,19,-39 -34,19,-37:-34,19,-35 -33,18,-40:-33,18,-35 34,15,-39:34,15,-37'},
})
