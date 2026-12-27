"""The town, the small places and the castle, each drawn twice: awake (dusk, holes, beds) and in the dream (butter, whole, bright)."""
import importlib.util
from math import atan2, ceil, copysign, cos, floor, hypot, pi, sin, sqrt
from types import SimpleNamespace

import numpy as np
from grid import DIRS, OPP, Mat, choose, value_noise
from wk import *
from wk import ROOT

AWAKE = SimpleNamespace(dream=False, wall=mix(('ticking_plaster', 5), ('whitewashed_board', 1)), plain='ticking_plaster', stone=mix(('stone_bricks', 5), ('andesite', 2), ('chalkstone', 2), ('mossy_cobblestone', 1)), base='cobblestone', brick='lavender_brick', roof='nightcap_tile',
                        floor='whitewashed_board', frame='dustwood', wood='spruce', quilt='night_quilt', turf='quilted_turf', hedge='seam_hedge', way=mix(('gravel', 3), ('coarse_dirt', 2), ('cobblestone', 2)), cloth='sheet', plants=('lavender', 'nettle', 'short_grass', 'fern'), dye='blue')
DREAM = SimpleNamespace(dream=True, wall='butter_plaster', plain='butter_plaster', stone=mix(('lavender_brick', 6), ('candlewax_stone', 1)), base='lavender_brick', brick='candlewax_stone', roof='tearose_tile',
                        floor='birch_planks', frame='stripped_cherry_log', wood='cherry', quilt='tea_quilt', turf='sewn_lawn', hedge='dream_hedge', way=mix(('smooth_sandstone', 3), ('candlewax_stone', 1)), cloth='white_wool', plants=('dream_poppy', 'pink_tulip', 'lavender', 'oxeye_daisy', 'allium'), dye='pink')


DRESS = {}


BULBS = ('nightlight', 'lantern', 'lantern[hanging=true]')
MEANT = [('pine', None, 'table:spruce_slab', 'the first steps of the stair around the trunk'), ('*', None, 'loose:cloudstuff', 'small clouds'), ('star_on_string', None, 'loose:moonrock', 'a star')]


def mend(g, low):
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
    if True:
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
            def whole(g): f(g); mend(g, low[1])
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


def two(id, size, base=None, front='south'):
    """One drawing, two buildings: <id> and <id>_dream."""
    def deco(f):
        def whole(g, p): f(g, p); id in DRESS and DRESS[id](g, p)
        build(id, size, front, base)(lambda g: whole(g, AWAKE)); build(id + '_dream', size, front, base)(lambda g: whole(g, DREAM)); return f
    return deco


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


# --- Lull Village -----------------------------------------------------------------------------------------------------------
SQUARE = (65, 98)


def stove_stop(g, p, x, y, z):
    """The kitchen, open to the square: two stoves, a pot, a cutting board, water. x, z: its north-west corner, 11 by 8."""
    g.floor(x, y - 1, z, x + 10, z + 7, 'bricks', border=p.base); [g.box(a, y, b, a, y + 4, b, p.frame + '[axis=y]') for a in (x, x + 10) for b in (z, z + 7)]; g.hip(x, y + 5, z, x + 10, z + 7, p.roof, .6)
    for i, a in enumerate(range(x + 2, x + 9)): g.set(a, y, z + 6, ('farmersdelight:stove[facing=north,lit=true]', 'smoker[facing=north]', 'farmersdelight:stove[facing=north,lit=true]', f'{p.wood}_planks', f'{p.wood}_planks', 'water_cauldron[level=3]', 'barrel[facing=up]')[i])
    g.set(x + 2, y + 1, z + 6, 'farmersdelight:cooking_pot[facing=north]'); g.set(x + 5, y + 1, z + 6, 'farmersdelight:cutting_board[facing=north]'); g.set(x + 6, y + 1, z + 6, 'farmersdelight:cutting_board[facing=north]'); g.set(x + 8, y + 1, z + 6, 'lantern'); g.table(x + 4, y, z + 2, 3, 1, p.wood); g.hanging_lamp(x + 5, y + 6, z + 4, 2); g.mark('point:kitchen', x + 5, y, z + 4)


def smithy(g, p, x, y, z):
    """The forge, 12 by 10, open to the south."""
    g.floor(x, y - 1, z, x + 11, z + 9, 'stone_bricks', border=p.base); [g.box(a, y, b, a, y + 5, b, p.frame + '[axis=y]') for a in (x, x + 11) for b in (z, z + 9)]; g.hip(x, y + 6, z, x + 11, z + 9, p.roof, .6); g.box(x + 1, y, z, x + 10, y + 3, z, p.stone)
    g.box(x + 4, y, z + 1, x + 7, y + 3, z + 2, 'bricks'); g.box(x + 5, y, z + 2, x + 6, y, z + 2, 'campfire[lit=true]'); g.box(x + 5, y + 1, z + 2, x + 6, y + 1, z + 2, 'air'); g.box(x + 5, y + 4, z + 1, x + 6, y + 11, z + 1, 'bricks'); g.set(x + 5, y + 12, z + 1, 'campfire[lit=true]')
    g.set(x + 6, y, z + 5, 'worldkeepers:forge'); g.set(x + 3, y, z + 5, 'anvil[facing=east]'); g.mark('anvil', x + 3, y, z + 5); g.set(x + 9, y, z + 2, 'smithing_table'); g.set(x + 10, y, z + 2, 'furnace[facing=south]'); g.set(x + 1, y, z + 2, 'grindstone[face=floor,facing=south]'); g.set(x + 2, y, z + 2, 'crafting_table'); g.set(x + 10, y, z + 6, 'water_cauldron[level=3]'); g.crates(x + 1, y, z + 7, 3)
    g.hanging_lamp(x + 3, y + 7, z + 5, 2); g.hanging_lamp(x + 8, y + 7, z + 5, 2); g.mark('point:forge', x + 6, y, z + 7)


def weaving_shop(g, p, x, y, z):
    """Barnaby's workshop beside the forge: looms and a place for a fan. 14 by 10, open to the south."""
    q = ('rose_quilt', 'sky_quilt', 'mint_quilt', 'plum_quilt') if p.dream else ('dusty_rose_quilt', 'dusty_blue_quilt', 'night_quilt', 'dusty_grey_quilt'); g.floor(x, y - 1, z, x + 13, z + 9, p.floor, border=p.base); [g.box(a, y, b, a, y + 5, b, p.frame + '[axis=y]') for a in (x, x + 13) for b in (z, z + 9)]; g.box(x, y, z, x + 13, y + 5, z, p.plain); g.hip(x, y + 6, z, x + 13, z + 9, p.roof, .6)
    for i, a in enumerate((x + 1, x + 3, x + 5)): g.set(a, y, z + 1, 'loom[facing=south]'); g.box(a, y + 2, z + 1, a, y + 4, z + 1, q[i])
    g.set(x + 1, y, z + 3, 'thread_peg'); g.set(x + 1, y, z + 5, 'chest[facing=east]'); g.set(x + 1, y, z + 6, 'crafting_table'); g.table(x + 3, y, z + 5, 2, 1, p.wood); g.set(x + 1, y, z + 7, 'white_wool'); g.set(x + 1, y + 1, z + 7, 'light_blue_wool')
    # the fan: a wheel under falling water turns it, a depot lies in its wind
    g.box(x + 8, y, z + 1, x + 10, y + 4, z + 3, 'light_blue_stained_glass'); g.box(x + 9, y + 1, z + 2, x + 9, y + 3, z + 2, 'water[level=8]'); g.set(x + 9, y + 4, z + 2, 'water'); g.set(x + 9, y, z + 2, 'water'); g.set(x + 9, y + 5, z + 2, p.brick); g.set(x + 9, y, z + 3, p.brick); g.set(x + 9, y + 2, z + 3, 'create:water_wheel[facing=east]')
    g.set(x + 10, y + 2, z + 3, 'create:shaft[axis=x]'); g.set(x + 11, y + 2, z + 3, 'create:gearbox[axis=y]'); g.mark('point:fit_encased_fan', x + 11, y + 2, z + 4)
    g.mark('sign:Put your Fan on the gearbox. Aim it at the Depot.', x + 10, y + 1, z + 5)
    g.box(x + 11, y, z + 4, x + 11, y + 1, z + 4, 'create:andesite_casing'); g.set(x + 11, y + 1, z + 6, 'create:depot'); g.set(x + 11, y, z + 6, p.brick); g.set(x + 11, y + 1, z + 5, 'air'); g.set(x + 11, y, z + 5, p.brick)
    g.set(x + 4, y + 5, z + 4, 'lantern[hanging=true]'); g.set(x + 6, y + 5, z + 7, 'lantern[hanging=true]'); g.box(x + 1, y + 6, z + 4, x + 12, y + 6, z + 4, p.frame + '[axis=x]'); g.box(x + 1, y + 6, z + 7, x + 12, y + 6, z + 7, p.frame + '[axis=x]'); g.mark('npc:barnaby', x + 6, y, z + 4)


@two('lull', (130, 80, 126), (65, 16, 60))
def lull(g, p):
    G = 16; M_, U = G + 4, G + 9; d = p.dream; Y = G + 1
    g.box(6, Y, 6, 123, M_, 77, 'dirt'); g.walls(6, G - 1, 6, 123, M_, 77, p.stone); g.box(7, M_, 7, 122, M_, 76, p.turf); g.box(10, M_ + 1, 8, 119, U, 43, 'dirt'); g.walls(10, M_, 8, 119, U, 43, p.stone); g.box(11, U, 9, 118, U, 42, p.turf); g.where(6, G, 78, 123, G, 123, lambda X, _, Z: True, p.turf)
    way = lambda x0, y, z0, x1, z1: g.where(x0, y, z0, x1, y, z1, lambda X, _, Z: value_noise(X, Z, 3, 8) > -.75, p.way)
    way(60, G, 78, 70, 125); way(14, G, 96, 116, 101); way(8, M_, 62, 122, 70); way(60, M_, 49, 70, 76); way(30, U, 35, 100, 41)
    g.stairs(65, Y, 82, 4, p.base, 'north', 11); g.box(60, M_, 78, 70, M_, 78, p.base); g.stairs(65, M_ + 1, 48, 5, p.base, 'north', 11); g.box(60, U, 43, 70, U, 43, p.base)
    for x0, z, x1, y in ((7, 77, 59, M_), (71, 77, 122, M_), (11, 43, 59, U), (71, 43, 118, U)): g.railing(((x0, y + 1, z), (x1, y + 1, z)), f'{p.wood}_fence', p.frame + '[axis=y]', 8)
    for x0, z0, x1, z1, y in ((6, 6, 123, 77, M_), (10, 8, 119, 43, U)): g.railing(((x0, y + 1, z1), (x0, y + 1, z0), (x1, y + 1, z0), (x1, y + 1, z1)), f'{p.wood}_fence', p.frame + '[axis=y]', 8)
    # the square, and all one needs around it
    cx, cz = SQUARE; g.cyl(cx, G, cz, 13, 1, p.way); g.fountain(cx, Y, cz, 4, p.base, 'water', 'nightlight'); g.box(cx, G + 5, cz, cx, G + 8, cz, p.brick); g.set(cx, G + 9, cz, 'mantel_clock[facing=south]')
    smithy(g, p, 100, Y, 83); weaving_shop(g, p, 83, Y, 83); stove_stop(g, p, 92, Y, 104)
    g.box(78, G, 103, 88, G, 113, p.way); g.mark('waystation', 83, Y, 108); g.box(42, G, 103, 50, G, 111, p.way); g.mark('gacha:north', 46, Y, 107)
    # table and books under a roof of its own
    g.floor(28, G, 104, 38, 113, p.floor, border=p.base); [g.box(x, Y, z, x, Y + 4, z, p.frame + '[axis=y]') for x in (28, 38) for z in (104, 113)]; g.hip(28, Y + 5, 104, 38, 113, p.roof, .6); g.set(33, Y, 109, 'enchanting_table'); g.mark('enchanting', 33, Y, 109)
    for x, z in [(a, 111) for a in range(31, 36)] + [(31, 110), (35, 110), (31, 109), (35, 109)]: g.box(x, Y, z, x, Y + 1, z, 'bookshelf')
    g.hanging_lamp(30, Y + 6, 107, 3); g.hanging_lamp(36, Y + 6, 107, 3)
    # Tibby's watchtower
    g.tower(47, G, 88, 4, 20, p.brick if d else 'stone_bricks', p.roof, 'cone', 6, door='south'); g.set(47, G + 23, 88, 'nightlight'); g.set(47, G + 22, 88, 'nightlight'); g.mark('npc:tibby', 51, Y, 95)
    # the village gate, where one arrives and where Mabel stands guard
    for x in (57, 73): g.tower(x, G, 119, 3, 9, p.brick if d else 'stone_bricks', p.roof, 'cone', 9, door='north', stair=False)
    g.box(60, Y, 118, 70, G + 9, 120, p.stone); g.arch(65, Y, 120, 5, 6, p.brick, 'south', 4); g.battlement(60, G + 10, 118, 70, 120, p.base); [g.set(x, Y, 116, 'standing_candle') for x in (61, 69)]; g.mark('npc:mabel', 61, Y, 113); g.disc(65, G, 110, 2, p.brick); g.set(65, G, 110, 'nightlight'); d or g.mark('spawn', 65, Y, 110)
    for z0, x0, x1 in ((119, 8, 53), (119, 77, 121)): g.railing(((x0, Y, z0), (x1, Y, z0)), f'{p.wood}_fence', p.frame + '[axis=y]', 6)
    # houses with a free bed in each
    lots = [(10, 84, 22, 93), (27, 85, 38, 93), (10, 104, 22, 113), (107, 104, 118, 113)]
    for i, (x0, z0, x1, z1) in enumerate(lots):
        f = 'south' if z0 < 95 else 'north'; cot(g, p, x0, G, z0, x1, z1, 4 + i % 3, f); c = (x0 + x1) // 2; z = z1 + 3 if f == 'south' else z0 - 3
        g.garden(x0, G, z1 + 1 if f == 'south' else z0 - 2, x0 + 3, z1 + 2 if f == 'south' else z0 - 1, p.plants, p.turf); g.bed(c + 4, Y, z, OPP[f], ('light_blue', 'yellow', 'pink', 'white')[i], p.wood)
    # the middle terrace: a wardrobe three storeys high, a nursery, houses, a row of beds along the street
    x0, z0, x1, z1 = 44, 52, 55, 59; g.hollow(x0, M_, z0, x1, M_ + 15, z1, p.frame + '[axis=y]', floor=p.floor); g.box(x0 - 1, M_ + 15, z0 - 1, x1 + 1, M_ + 16, z1 + 1, p.brick); g.box(x0, M_ + 17, z0, x1, M_ + 17, z1, p.brick)
    for a, b in ((x0 + 1, x0 + 5), (x0 + 6, x1 - 1)): g.box(a, M_ + 4, z1, b, M_ + 13, z1, p.floor); g.box(a + 1, M_ + 6, z1, b - 1, M_ + 11, z1, p.quilt)
    g.set(x0 + 5, M_ + 8, z1 + 1, 'gold_block'); g.set(x0 + 6, M_ + 8, z1 + 1, 'gold_block'); g.arch(50, M_ + 1, z1, 2, 3, None, 'south', 1, 'flat')
    for x in range(x0 + 2, x1, 2): g.box(x, M_ + 1, z0 + 1, x, M_ + 5, z0 + 1, ('blue_wool', 'white_wool', 'yellow_wool', 'light_blue_wool')[x % 4])
    [g.set(x, M_ + 5, z0 + 4, 'lantern[hanging=true]') or g.box(x, M_ + 6, z0 + 4, x, M_ + 14, z0 + 4, 'chain') for x in (x0 + 3, x1 - 3)]
    cot(g, p, 88, M_, 49, 101, 58, 6, 'south', furnish=False); [g.bed(x, M_ + 1, 50, 'south', c, p.wood, side=False) for x, c in ((90, 'yellow'), (92, 'light_blue'), (97, 'pink'), (99, 'white'))]; g.rug(91, M_ + 1, 54, 98, 56, 'yellow' if d else 'light_gray', 'pink' if d else 'gray'); g.hanging_lamp(95, M_ + 6, 54, 2)
    cot(g, p, 12, M_, 50, 24, 59, 5, 'south'); cot(g, p, 28, M_, 50, 39, 59, 4, 'south'); cot(g, p, 106, M_, 49, 118, 58, 5, 'south')
    for i, x in enumerate(range(14, 120, 9)):
        if 57 < x < 73: continue
        g.lamp_post(x, M_, 73, 4, f'{p.wood}_fence', 'lantern', 'north')
        if d or i % 2: g.bed(x + 4, M_ + 1, 73, 'north', ('light_blue', 'pink', 'yellow', 'white')[i % 4], p.wood, side=False)
        else: sleeper(g, x + 3, M_ + 1, 73, 'south'); sleeper(g, x + 6, M_ + 1, 73, 'south')
    # the Great Dormitory: a roof like a turned-down blanket, half of its beds are free
    x0, z0, x1, z1 = 32, 11, 96, 34; F = U; g.box(x0, F, z0, x1, F, z1, p.floor); g.walls(x0, F, z0, x1, F + 2, z1, p.base); g.walls(x0, F + 3, z0, x1, F + 9, z1, p.plain); g.box(x0 + 1, F + 1, z0 + 1, x1 - 1, F + 16, z1 - 1, 'air')
    for x in range(x0, x1 + 1, 8):
        for z in (z0, z1): g.box(x, F + 1, z, x, F + 9, z, p.frame + '[axis=y]')
        g.box(x, F + 10, z0 + 1, x, F + 10, z1 - 1, p.frame + '[axis=z]')
    for x in range(x0 + 4, x1 - 2, 8):
        for z, f in ((z0, 'north'), (z1, 'south')): x == 60 and z == z1 or x == 68 and z == z1 or g.window(x, F + 3, z, 3, 5, f, 'light_blue_stained_glass_pane' if not d else 'yellow_stained_glass_pane', p.brick, style='pointed')
        for z in (17, 28): g.hanging_lamp(x, F + 9, z, 2)
    g.gable(x0, F + 10, z0, x1, z1, p.quilt, 'x', .8, 2, wall=p.plain); g.where(x0 - 2, F + 8, z0 - 3, x0 + 9, F + 24, z1 + 3, lambda X, Y, Z: X < x0 + 9, None); linen = 'sheet' if not d else 'white_wool'
    g.replace(p.quilt, linen, x0 - 2, F + 8, z0 - 3, x0 + 8, F + 24, z1 + 3); [g.replace(f'{p.quilt}_stairs[facing={f}]', linen, x0 - 2, F + 8, z0 - 3, x0 + 8, F + 24, z1 + 3) for f in ('north', 'south')]
    g.box(x0 - 3, F + 10, z0 + 3, x0 - 1, F + 17, z1 - 3, 'white_wool'); g.arch(64, F + 1, z1, 5, 6, p.brick, 'south', 1, 'pointed'); g.set(61, F + 4, z1 + 1, 'lantern'); g.set(68, F + 4, z1 + 1, 'lantern'); g.rug(60, F + 1, 14, 68, 32, 'yellow' if d else 'gray', 'pink' if d else 'light_gray')
    for z, f in ((13, 'north'), (18, 'south'), (27, 'north'), (32, 'south')):
        for i, x in enumerate(range(36, 94, 3)):
            if 59 <= x <= 69: continue
            if d or (i + z) % 2: g.bed(x, F + 1, z, OPP[f], ('light_blue', 'pink', 'yellow', 'white')[(i + z) % 4] if d else ('light_blue', 'light_gray')[i % 2], p.wood, side=False)
            else: sleeper(g, x, F + 1, z, f)
    if d:
        for x, z in ((74, 104), (56, 90)): tea(g, p, x, Y, z, 3)
    for x, z in ((54, 104), (76, 92), (40, 98), (100, 98)): g.lamp_post(x, G, z, 4, f'{p.wood}_fence', 'lantern')


@dress('lull')
def roof_cat(g, p):
    """A cat as long as the dormitory sleeps on its roof, on both sides."""
    street_lamps(g, p, 9); d = p.dream; fur, belly, ear = ('orange_wool', 'white_wool', 'pink_wool') if d else ('gray_wool', 'sheet', 'dusty_rose_quilt'); bands = 'butter_plaster' if d else 'dusty_grey_quilt'; z = 23
    tube_along(g, [(48, 45, z), (58, 48, z), (72, 48, z), (84, 46, z)], 7, 6, fur, bands, 6); g.sphere(48, 46, z, 8.5, fur); tube_along(g, curve((42, 44, z), (32, 40, z + 10), (46, 34, z + 17), 10), 3, 2, fur, bands, 4)
    g.sphere(91, 46, z + 3, 7.6, fur); g.sphere(94, 43.5, z + 8, 3.8, belly); g.sphere(94, 45.5, z + 11, 1.2, ear)
    for e in (-1, 1): g.cone(91 + e * 4.6, 52, z + 1, 2.6, 5, fur, 0); g.sphere(91 + e * 4.6, 53, z + 2.6, 1.2, ear); g.line((91.5 + e * 2.2, 48, z + 10), (91.5 + e * 5, 47.4, z + 9), 'black_concrete', 1); g.line((94 + e * 3, 44, z + 10), (94 + e * 9, 45, z + 9), 'white_wool')
    for x in (66, 82): tube_along(g, [(x, 44, z + 5), (x + 2, 40, z + 10), (x + 6, 39, z + 12)], 2.8, 2.4, fur)


# --- the Tall Pine ----------------------------------------------------------------------------------------------------------
@two('pine', (60, 94, 60), (30, 4, 30))
def pine(g, p):
    """Its stair around the trunk is only there in the dream. Awake there are only the first steps and the nest, far up."""
    G, c, T = 4, 30, 66; d = p.dream; g.disc(c, G, c, 24, p.turf)
    g.cone(c, G + 1, c, 5, T + 8, p.frame + '[axis=y]', r2=2)
    for k, y in enumerate(range(18, 86, 5)):
        r = (1 - (y - 10) / 84) * 19 + 2; g.where(c - r, y - 2, c - r, c + r, y + 2, c + r, lambda X, Y, Z: ((h := np.hypot(X - c, Z - c)) <= r * (1 - abs(Y - y + .5) * .24) + value_noise(X, Z, 3, k)) & ((h > (9.8 if d else 4)) | (Y > T + 9)), 'candyfloss_blue' if d and k % 3 == 1 else p.hedge)
    for a in range(6): b = a * pi / 3; g.line((c, G + 2, c), (c + cos(b) * 10, G, c + sin(b) * 10), p.frame + '[axis=y]', 1)
    n = (T - G) * 2; ring_ = sorted((round((atan2(z - c, x - c) - pi / 2) % (2 * pi) / (pi / 21)) % 42, x, z) for x in range(c - 10, c + 11) for z in range(c - 10, c + 11) if 6.5 < hypot(x - c, z - c) < 9.7)
    steps = [(k0 + 42 * m, x, z) for m in range(n // 42 + 1) for k0, x, z in ring_ if k0 + 42 * m <= n]
    for k, x, z in steps:
        y = G + 1 + k // 2; g.box(x, y + 1, z, x, y + 3, z, 'air')
        if d or k < 7: g.set(x, y, z, f'{p.wood}_slab[type={"top" if k % 2 else "bottom"}]')
    if d:
        for k in range(0, n, 10): a = k * pi / 21 + pi / 2; x, z = round(c + cos(a) * 10.6), round(c + sin(a) * 10.6); y = G + 1 + k // 2; g.set(x, y, z, p.frame + '[axis=y]'); g.set(x, y + 1, z, 'lantern')
    # the nest
    g.disc(c, T + 1, c, 11, p.floor); g.ring(c, T + 1, c, 11, p.frame + '[axis=x]', t=1.4); g.ring(c, T + 2, c, 11, f'{p.wood}_fence', t=1); g.cyl(c, T + 2, c, 9, 7, 'air'); g.box(c - 1, T + 2, c - 1, c + 1, T + 9, c + 1, p.frame + '[axis=y]')
    [g.set(x, T + 1, z, 'air') for k, x, z in steps if n - 8 < k < n] if d else None
    [g.set(c + a, T + 2, c + b, 'lantern') for a, b in ((8, 5), (-8, 5), (-8, -5), (8, -5))]
    for a, b in ((5, -3), (6, -4), (5, -5), (4, -4)): g.set(c + a, T + 2, c + b, 'hay_block'); g.set(c + 5, T + 2, c - 4, 'white_wool')
    if d: g.mark('extra:sleeping_kingdom:champions_pillow', c - 5, T + 2, c - 4); g.mark('chest', c - 4, T + 2, c - 6)
    else: g.set(c - 5, T + 2, c - 4, 'barrel[facing=up]'); g.set(c - 4, T + 2, c - 6, 'barrel[facing=up]')
    # the first step shines, a stop with a flat square beside it
    g.box(c + 13, G, c + 12, c + 21, G, c + 20, p.base); g.mark('waystation', c + 17, G + 1, c + 16); g.path([(c, G, c + 24), (c, G, c + 11)], p.way, 3)
    for x, z in ((c - 4, c + 15), (c + 4, c + 15)): g.lamp_post(x, G, z, 3, f'{p.wood}_fence', 'lantern', None)
    [g.mark('foe:eider', x, G + 1, z) for x, z in ((c - 14, c + 6), (c - 16, c + 8), (c + 14, c - 6), (c - 8, c - 17))]; street_lamps(g, p, 9)


# --- the Hedge Maze ---------------------------------------------------------------------------------------------------------
@two('maze', (54, 36, 68), (27, 1, 27))
def maze(g, p):
    """Awake its hedges are closed: one sees over the gate and cannot get in. In the dream there are gaps."""
    G = 1; n = 12; rng = np.random.default_rng(5); seen = {(0, 0)}; stack = [(0, 0)]; doors = set(); d = p.dream; g.box(2, G, 2, 51, G, 51, p.turf); g.box(2, G + 1, 2, 51, G + 4, 51, p.hedge)
    while stack:
        a, b = stack[-1]; free = [(a + i, b + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= a + i < n and 0 <= b + j < n and (a + i, b + j) not in seen]
        if not free: stack.pop(); continue
        q = free[int(rng.random() * len(free))]; seen.add(q); doors.add(((a, b), q)); stack.append(q)
    at = lambda i: 4 + i * 4
    if d:
        for a in range(n):
            for b in range(n): g.box(at(a), G + 1, at(b), at(a) + 1, G + 5, at(b) + 1, 'air'); g.box(at(a), G, at(b), at(a) + 1, G, at(b) + 1, p.way)
        for (a, b), (c, e) in doors: g.box(min(at(a), at(c)), G + 1, min(at(b), at(e)), max(at(a), at(c)) + 1, G + 5, max(at(b), at(e)) + 1, 'air'); g.box(min(at(a), at(c)), G, min(at(b), at(e)), max(at(a), at(c)) + 1, G, max(at(b), at(e)) + 1, p.way)
        for x0, z0, x1, z1 in ((12, 8, 13, 43), (40, 8, 41, 43), (16, 16, 37, 17), (16, 36, 37, 37)): g.box(x0, G + 1, z0, x1, G + 5, z1, 'air'); g.box(x0, G, z0, x1, G, z1, p.way)
        g.box(26, G + 1, 46, 29, G + 5, 53, 'air')
    else: g.box(26, G + 1, 50, 29, G + 5, 53, 'air'); g.box(26, G, 50, 29, G, 51, p.way)
    if d: g.cyl(27, G + 1, 27, 7, 6, 'air'); g.disc(27, G, 27, 7, p.turf); g.ring(27, G, 27, 7, p.brick); [g.lamp_post(x, G, z, 4, f'{p.wood}_fence', 'lantern', None) for x, z in ((22, 22), (32, 22), (22, 32), (32, 32))]; g.mark('chest', 27, G + 1, 25); g.mark('chest', 48, G + 1, 5)
    for x in (24, 31): g.box(x, G + 1, 51, x, G + 6, 51, p.hedge); g.set(x, G + 7, 51, 'nightlight')
    g.box(2, G, 52, 51, G, 66, p.turf); g.path([(27, G, 51), (27, G, 67)], p.way, 4); g.path([(27, G, 59), (40, G, 59)], p.way, 3); g.box(36, G, 55, 44, G, 63, p.base); g.mark('waystation', 40, G + 1, 59)
    if d: [g.mark('foe:mare', x, G + 1, z) for x, z in ((12, 20), (40, 30), (27, 32), (20, 16), (32, 36))]


@dress('maze')
def topiary(g, p):
    leaf = ('candyfloss', 'candyfloss_blue', 'candyfloss_gold') if p.dream else ('oak_leaves[persistent=true]', 'spruce_leaves[persistent=true]', 'oak_leaves[persistent=true]'); y = 5; teddy(g, 9, y, 8, 1.15, leaf[0], leaf[2 if p.dream else 1], leaf[1]); teddy(g, 45, y, 44, 1.15, leaf[1 if p.dream else 0], leaf[2 if p.dream else 1], leaf[0])
    for x in range(3, 53, 7):
        for z in (1, 27, 52): h = next((yy for yy in range(y + 8, y - 1, -1) if not g.free(x, yy, z)), y); h > y and g.set(x, h + 1, z, 'nightlight')
    for x, z, m in ((45, 9, leaf[2]), (9, 45, leaf[0])):  # a duck, and another duck
        g.sphere(x, y + 4, z, 6, m, squash=.8); g.sphere(x, y + 12, z + 2, 3.8, m); g.sphere(x, y + 11.5, z + 6, 1.7, 'orange_wool' if p.dream else leaf[1], squash=.6); g.cone(x, y + 6, z - 6, 2, 5, m, 0)


# --- the Lavender Fields: a farmhouse and its rows ----------------------------------------------------------------------------
@two('lavender_farm', (65, 28, 61), (32, 3, 30))
def lavender_farm(g, p):
    """Augusta's farm: a house, a barn full of lavender, rows as far as one sees."""
    G, d = 3, p.dream; g.where(0, G, 0, 64, G, 60, lambda X, _, Z: np.hypot((X - 32) / 32., (Z - 30) / 30.) + value_noise(X, Z, 7, 3) * .05 < 1, p.turf); g.where(3, 0, 3, 61, G - 1, 57, lambda X, _, Z: np.hypot((X - 32) / 29., (Z - 30) / 27.) < 1, 'dirt')
    for x in range(5, 60):
        for z in range(22, 58): z % 4 in (1, 2) and abs(x - 32) > 3 and np.hypot((x - 32) / 30., (z - 30) / 28.) < .97 and g.set(x, G + 1, z, 'lavender')
    g.path([(32, G, 60), (32, G, 19)], p.way, 4); g.path([(32, G, 19), (46, G, 18)], p.way, 3); g.path([(32, G, 19), (20, G, 18)], p.way, 3)
    cot(g, p, 24, G, 5, 39, 16, 5, 'south'); g.mark('npc:augusta', 34, G + 1, 19)
    # the barn, open in front, bunches hang from its beams
    g.hollow(46, G, 5, 58, G + 6, 15, f'{p.wood}_planks', floor=p.way); g.gable(46, G + 7, 5, 58, 15, p.roof, 'x', .8, 1, wall=f'{p.wood}_planks'); g.box(48, G + 1, 15, 56, G + 5, 15, 'air')
    for x in range(48, 57, 2): g.box(x, G + 6, 6, x, G + 6, 14, p.frame + '[axis=z]'); g.set(x, G + 5, 9, 'chain'); g.set(x, G + 4, 9, 'purple_wool')
    g.box(47, G + 1, 6, 50, G + 2, 7, 'hay_block'); g.crates(55, G + 1, 8, 6); g.set(52, G + 4, 12, 'lantern[hanging=true]'); g.set(52, G + 5, 12, 'chain'); g.mark('point:lavender_barn', 52, G + 1, 12)
    # a stop, a well, lamps between the rows
    g.box(8, G, 9, 16, G, 17, p.base); g.mark('waystation', 12, G + 1, 13); g.fountain(20, G + 1, 24, 2, p.base, 'water', 'nightlight')
    for x, z in ((27, 24), (37, 24), (27, 38), (37, 38), (27, 52), (37, 52), (14, 32), (50, 32), (14, 46), (50, 46)): g.lamp_post(x, G, z, 3, f'{p.wood}_fence', 'lantern', None)
    for x, z in ((8, 28), (54, 28), (20, 50), (44, 50)): g.box(x, G + 1, z, x, G + 3, z, f'{p.wood}_fence'); g.set(x, G + 4, z, 'pumpkin' if d else 'hay_block'); g.set(x - 1, G + 3, z, f'{p.wood}_fence'); g.set(x + 1, G + 3, z, f'{p.wood}_fence')
    for m, x, z in ((('drape', 18, 40), ('drape', 46, 40)) if d else (('drape', 18, 40), ('linen_moth', 46, 36), ('linen_moth', 14, 48))): g.mark(f'foe:{m}', x, G + 1, z)


# --- small things for the fields -----------------------------------------------------------------------------------------------
@prefab('sheet_pine', (11, 22, 11))
def sheet_pine(g):
    h = 13 + int(g.rng.random() * 4); g.tree(5, 0, 5, 'spruce', h, 'dustwood[axis=y]', 'seam_hedge'); [g.box(5 + a * 3, y, 5 + b * 3, 5 + a * 3, y + 3, 5 + b * 3 + (1 if a else 0), 'sheet') for a, b, y in ((1, 0, 5), (-1, 0, 8), (0, 1, 4))]
@prefab('tall_pine', (11, 26, 11))
def tall_pine(g): g.tree(5, 0, 5, 'spruce', 18, 'dustwood[axis=y]', 'seam_hedge')
@prefab('washing_line', (14, 7, 5))
def washing_line(g): hang(g, AWAKE, 1, 12, 0, 2)
@prefab('washing_line_dream', (14, 7, 5))
def washing_line_dream(g): hang(g, DREAM, 1, 12, 0, 2)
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


QUILTS = ('sky_quilt', 'rose_quilt', 'mint_quilt', 'plum_quilt')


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
@prefab('pillow_rock', (13, 7, 11))
def pillow_rock(g): m = QUILTS[int(g.rng.random() * 4)]; g.where(0, 0, 0, 12, 6, 10, lambda X, Y, Z: (abs(X - 6) / 5.6) ** 2.6 + (abs(Y - 2) / 2.8) ** 2.6 + (abs(Z - 5) / 4.4) ** 2.6 <= 1, Mat(lambda g_, x, y, z, r: choose(('white_wool', m), ((x + z) // 3 % 2).astype(int), g_, x, y, z, r), m))
@prefab('star_on_string', (5, 34, 5))
def star_on_string(g): y = 13 + int(g.rng.random() * 16); g.set(2, y, 2, 'moonrock'); [g.set(2 + a, y + b, 2 + c, f'end_rod[facing={f}]') for a, b, c, f in ((1, 0, 0, 'east'), (-1, 0, 0, 'west'), (0, 1, 0, 'up'), (0, -1, 0, 'down'), (0, 0, 1, 'south'), (0, 0, -1, 'north'))]
@prefab('under_a_sheet', (9, 12, 9))
def under_a_sheet(g):
    """Something with a dust sheet over it. Nobody remembers what."""
    r = g.rng.random(); h = 5 + int(r * 5); R = lambda Y: (1.5 if Y > h - 2 else 2.2) + max(0, 2.5 - Y) * .7
    for y in range(h + 1): g.where(0, y, 0, 8, y, 8, lambda X, Y, Z: np.hypot(X - 4, Z - 4) <= R(y) + .5 * np.sin(np.arctan2(Z - 4, X - 4) * 6) * (y < 4), 'sheet')
    if r > .5: g.box(6, h - 4, 4, 7, h - 3, 4, 'sheet')
@prefab('bare_giant', (17, 22, 17))
def bare_giant(g): g.tree(8, 0, 8, 'dead', 14, 'dustwood[axis=y]'); [g.set(8 + a, 9 + b, 8 + c, 'lantern[hanging=true]') for a, b, c in ((3, 0, 1), (-3, 1, -2)) if not g.free(8 + a, 10 + b, 8 + c)]
@prefab('chalk_rock', (9, 8, 9))
def chalk_rock(g): g.rocks(4, 0, 4, 2 + g.rng.random() * 1.5, mix(('chalkstone', 4), ('andesite', 1), ('mossy_cobblestone', 1)))


# --- the King's Castle: a palace like a four-poster bed ----------------------------------------------------------------------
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
    Q = ('blue_wool', 'cornflower', 'white_tulip', 'pink_tulip', 'regions_unexplored:purple_lupine', 'regions_unexplored:pink_snowbelle')  # a garden sewn like a quilt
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
        for q, half in ((0, 'lower'), (1, 'upper')): S(x, y + q, z, 'air' if p.dream else f'iron_door[facing={facing},half={half},open=true]')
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
    for q in (1, 2): S(13, K + q, -36, 'air' if p.dream else f'iron_door[facing=south,half={"lower" if q == 1 else "upper"},open=true]')
    G0 = lambda x, y, z: (x + M, y + 8, z + M); mark = lambda name, x, y, z: g0.mark(name, *G0(x, y, z))
    for x in (-10, -4, 4, 10): g0.shelf(*G0(x, 10, -30), 3, 4, 'south', mixed(('barrel[facing=south]', 4), ('hay_block', 1), ('white_wool', 1))); g0.hanging_lamp(*G0(x, 14, -19), 1)
    S(0, 10, -30, 'barrel[facing=up]'); [S(x, 13, -28, 'lantern[hanging=true]') for x in (-2, 2)]; [S(x, 14, -28, 'chain') for x in (-2, 2)]; g0.table(*G0(-3, 10, -22), 6, 2, 'spruce'); g0.crates(*G0(9, 10, -11), 7); g0.crates(*G0(-9, 10, -25), 5)
    # the hall: the King's Bed is the altar, open floor around it, and enough doors for both sides
    for x in range(-16, 17):
        for z in range(-32, -1):
            for y in range(F + 1, F + 9):
                if abs(x) < 16 and not (abs(x) == 9 and z in (-28, -22, -16, -10, -4)) and not (abs(x) <= 4 and z <= -28) and not (x == -16 and -19 <= z <= -13) and g.get(x, y, z).partition('[')[0].split(':')[-1] in ('dark_oak_slab', 'dark_oak_planks', 'candle', 'flower_pot', 'cake', 'spruce_stairs', 'andesite_wall', 'standing_candle', 'polished_andesite', 'candlewax_stone') and y < F + 5: S(x, y, z, 'air')
    for z in range(-20, -14): [S(x, F + 1, z, 'kings_bed') for x in range(-2, 3)]
    for x in range(-2, 3): S(x, F + 2, -20, 'white_wool'); S(x, F + 1, -21, 'dark_oak_planks'); [S(x, F + q, -21, 'gold_block' if abs(x) == 2 or q == 4 else 'dark_oak_planks') for q in (2, 3, 4)]
    for x, z in ((-3, -21), (3, -21), (-3, -14), (3, -14)): [S(x, F + q, z, 'gold_block' if q in (1, 5) else 'dark_oak_fence') for q in range(1, 6)]; S(x, F + 6, z, 'nightlight')
    if not p.dream: mark('altar', 0, F + 1, -15); mark('boss:osbert', 0, F + 1, -7); mark('point:hall', 0, F + 1, -10)
    for sx in (-1, 1):
        for z in (-25, -19, -7): S(sx * 14, F + 1, z, 'standing_candle')
    # chapel, kitchen and yard, lit and lived in
    for x, z in ((35, 17), (41, 17), (35, 29), (41, 29)): S(x, P + 1, z, 'standing_candle'); S(x, P + 6, z, 'lantern')
    [S(38, P + 1, z, 'blue_carpet') for z in range(15, 30)]; [S(x, P + 2, 31, 'potted_blue_orchid') for x in (36, 40)]; S(36, P + 1, 31, 'smooth_quartz'); S(40, P + 1, 31, 'smooth_quartz')
    g0.stove(*G0(-42, P + 1, 14), 'east', 'bricks', 7); g0.table(*G0(-40, P + 1, 18), 3, 1, 'spruce'); g0.table(*G0(-40, P + 1, 25), 3, 1, 'spruce'); g0.shelf(*G0(-39, P + 1, 31), 5, 3, 'north', mixed(('barrel[facing=north]', 3), ('hay_block', 1))); [S(x, P + 5, z, 'lantern') for x in (-43, -35) for z in (18, 26)]
    yard = [(-8, 24), (-14, 30), (-20, 34), (12, 40), (-24, 28), (4, 40)]
    for i, (x, z) in enumerate(yard): tea(g0, p, *G0(x, P + 1, z), 3) if p.dream else sleeper(g0, *G0(x, P + 1, z), 'north')
    hang(g0, p, -30 + M, -18 + M, P + 9, 22 + M); g0.market_stall(*G0(-12, P + 1, 38), 'north', (p.dye, 'white'), 'spruce' if not p.dream else 'cherry'); g0.crates(*G0(26, P + 1, 40), 6); g0.crates(*G0(-30, P + 1, 36), 5)
    # a stop in the yard, and who lives in the halls: upstairs, in the cellar and behind the house
    g0.box(M - 21, P + 9, M + 21, M - 13, P + 22, M + 29, 'air'); near = g0.a[M - 34:M + 2, P + 8:P + 26, M + 12:M + 50]; near[np.isin(near, [i for i, n in enumerate(g0.names, 1) if 'leaves' in n or n.startswith(('oak_log', 'cherry_log')) or n in ('seam_hedge', 'dream_hedge')])] = 1; g0.box(M - 21, P + 8, M + 21, M - 13, P + 8, M + 29, 'stone_bricks' if not p.dream else 'lavender_brick'); mark('waystation', -17, P + 1, 25)
    for m, x, y, z in (('yawn', -10, F + 15, -6), ('yawn', 10, F + 15, -6), ('big_teddy', 9, F + 15, -26), ('big_teddy', 0, 10, -16), ('yawn', -8, 10, -20), ('big_teddy', 20, P + 1, -46)): mark(f'mob:{m}', x, y, z)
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


# --- where everything lies ---------------------------------------------------------------------------------------------------
site('lull', 'Lull Village', 0, 0, icon='town', hint='Safe, awake and in the dream', mirror='lull_dream', safe=True, known=True, pad=14)
site('kings_house', "The King's Castle", 330, 300, icon='castle', hint="The altar is the King's Bed", mirror='kings_house_dream', known=True, pad=14)
from rooms import spread  # noqa: E402
spread('pine', ['pine'], zones=['pine_wood']); spread('maze', ['maze'], zones=['hedge_land']); spread('lavender_fields', ['lavender_farm'], zones=['lavender_fields'])
