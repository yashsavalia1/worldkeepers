import math
import re
import numpy as np
from scipy import ndimage
from wk import *

TAU = 2 * math.pi
SOOTY = mix(('soot_brick', 7), ('slagstone', 2), ('polished_blackstone_bricks', 1))
ROCK = mix(('slagstone', 6), ('blackstone', 1), ('basalt', 1), ('deepslate', 1))
PALEW = mix(('palestone_brick', 6), ('palestone', 3), ('smooth_sandstone', 1))
PLATE = mix(('embersteel_plate', 6), ('embersteel_grate', 1), ('cut_copper', 1))
WASH = ('washing', 'washing_red', 'washing_blue', 'washing')


# --- nothing hangs in the air -----------------------------------------------------------------------------------------
MEANT = [('royal_mines', None, 'hangs:chain', 'the hoist cable runs down in a slant'),
         ('stoke', None, 'table:spruce_slab', 'the first half step of a loft stair'),
         ('stoke', None, 'hangs:chain', 'washing lines sag from pole to pole')]
LAYERS = re.compile('(stoke|hall|temple|yard|gorge)_')   # drawn over another build, which holds them


def build(id, _build=build, **k):
    def deco(f):
        def drawn(g): f(g); LAYERS.match(id) or settle(g)
        _build(id, **k)(drawn); return f
    return deco


NEXT = ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0), (0, -1, 0))


def hang(g, full, P):
    """The nearest hold: a wall close by, the ceiling, the floor, a wall further away."""
    hi, held = max(q[1] for q in P), False; row = [q for q in P if q[1] == hi]; low = min(P, key=lambda q: q[1])
    for x, y, z in (row[0], row[-1]) if len(row) > 4 else (row[len(row) // 2],):
        side = lambda n: [([(x + a * k, y, z + c * k) for k in range(1, n)], 'chain[axis=x]' if a else 'chain[axis=z]') for a, _, c in NEXT[:4]]
        up = lambda n: ([(x, y + k, z) for k in range(1, n)], 'chain')
        for way, m in (up(4), *side(4), up(26), ([(low[0], low[1] - k, low[2]) for k in range(1, 7)], 'iron_bars'), *side(8)):
            end = next((k for k, q in enumerate(way) if full(*q)), None)
            if end is not None and way[end] not in P: [g.set(*q, m) for q in way[:end]]; held = True; break
    return held


def settle(g):
    """Lamps get a chain, loose things fall down, tables get legs."""
    full = lambda x, y, z: (n := g.get(x, y, z)) not in (None, 'air') and not re.search('lantern|chain|washing|light', n)
    kind = lambda rx: np.array([bool(re.search(rx, n)) for n in ('', *g.names)])[g.a]
    for x, y, z in np.argwhere(kind(r'^(barrel|decorated_pot|composter)')):
        n = g.get(x, y, z); d = 0
        while d < 6 and y - d > 0 and g.free(x, y - d - 1, z): d += 1
        if d: g.set(x, y, z, 'air'); d < 6 and y - d > 0 and g.set(x, y - d, z, n)
    some = np.pad(kind(r'^(?!air$|light\[).'), 1); low = g.base[1] + 2; some[:, :low] |= np.pad(g.a == 0, 1, constant_values=True)[:, :low]; some[:, 0] = True
    L, n = ndimage.label(some, np.ones((3, 3, 3))); size = np.bincount(L.ravel())
    for i, at_ in enumerate(ndimage.find_objects(L), 1):
        if i == L[0, 0, 0] or size[i] > 40: continue
        P = [tuple(int(a + s.start - 1) for a, s in zip(q, at_)) for q in np.argwhere(L[at_] == i)]; has = ' '.join(g.get(*q) for q in P)
        if re.search('washing|chain.axis=[xz]', has):   # a line runs on to the next wall
            for x, y, z in P:
                if 'chain[axis=' not in (n := g.get(x, y, z)): continue
                for s in (1, -1):
                    way = [(x + s * k * ('=x' in n), y, z + s * k * ('=z' in n)) for k in range(1, 7)]; end = next((k for k, q in enumerate(way) if not g.free(*q)), None)
                    if end: [g.set(*q, n) for q in way[:end]]
        elif not (re.search('lantern|chain|magma', has) or len(P) > 8) or not hang(g, full, P) and len(P) < 9: [g.set(*q, 'air') for q in P]
    lamps = kind('lantern|chain') & ~kind('[(]'); L, n = ndimage.label(lamps)
    for i, at_ in enumerate(ndimage.find_objects(L), 1):
        P = [tuple(int(a + s.start) for a, s in zip(q, at_)) for q in np.argwhere(L[at_] == i)]; own = set(P)
        if any(full(x + a, y + b, z + c) for x, y, z in P for a, b, c in NEXT) or 'chain' in g.get(*P[0]) and any('chain' in (g.get(x + a, y + b, z + c) or '') for x, y, z in P for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1) if (x + a, y + b, z + c) not in own): continue
        hang(g, full, P)
    for x, y, z in np.argwhere(kind(r'^(soul_)?lantern($|\[)')):   # one that stands on nothing hangs from what is above
        if full(x, y - 1, z): continue
        for d in (1, -1):   # over a bracket from the wall, or on one
            wall = next((a for a, _, c in NEXT[:4] if full(x + a, y + d, z + c)), None)
            if g.free(x, y + 1, z) and g.free(x, y - 1, z) and wall is not None: g.set(x, y + d, z, 'chain[axis=x]' if wall else 'chain[axis=z]')
        if not g.free(x, y + 1, z): g.set(x, y, z, g.get(x, y, z).split('[')[0] + '[hanging=true]')
        elif g.free(x, y - 1, z):   # held from the side only: down it goes, on a hook
            wall = next((a for a, _, c in NEXT[:4] if not g.free(x + a, y, z + c)), None); g.set(x, y - 1, z, g.get(x, y, z).split('[')[0] + '[hanging=true]'); g.set(x, y, z, 'chain[axis=x]' if wall else 'chain[axis=z]')
    seen = set()
    for t in map(tuple, np.argwhere(kind(r'^spruce_slab\[type=top')).tolist()):
        if t in seen: continue
        run, todo = [], [t]
        while todo:
            q = todo.pop()
            if q in seen or not (g.get(*q) or '').startswith('spruce_slab[type=top'): continue
            seen.add(q); run.append(q); todo += [(q[0] + a, q[1], q[2] + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        beside = {(q[0] + a, q[1] + c, q[2] + b) for q in run for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) for c in (0, 1)} - set(run)
        if len(run) > 13 or any(not full(q[0], q[1] - 1, q[2]) for q in run) or any(full(*q) and not re.search('stairs|fence|barrel|carpet', g.get(*q)) or 'type=bottom' in (g.get(*q) or '') for q in beside if q[1] == run[0][1] or 'slab' in (g.get(*q) or '')): continue
        X, Z = [q[0] for q in run], [q[2] for q in run]; ax = 0 if max(X) - min(X) >= max(Z) - min(Z) else 2; lo, hi = min(q[ax] for q in run), max(q[ax] for q in run)
        for q in run:
            if lo == hi:   # a desk for one: its back is where the chair is not
                chair = next((w for w, a, b in (('west', 1, 0), ('east', -1, 0), ('north', 0, 1), ('south', 0, -1)) if 'stairs' in (g.get(q[0] + a, q[1], q[2] + b) or '')), 'north'); g.set(*q, f'spruce_stairs[half=top,facing={chair}]')
            elif q[ax] in (lo, hi): g.set(*q, f'spruce_stairs[half=top,facing={(("west", "east"), None, ("north", "south"))[ax][q[ax] == hi]}]')


# --- helpers ----------------------------------------------------------------------------------------------------------
def pol(g, cx, cz, r0, r1, y0, y1, m, test=None):
    """A ring (r0 <= r < r1), or the part of it where test(r, angle, Y) holds. Angle 0 is east, a quarter is south."""
    g.where(cx - r1, y0, cz - r1, cx + r1, y1, cz + r1, lambda X, Y, Z: ((d := np.hypot(X - cx, Z - cz)) >= r0) & (d < r1) & (test(d, np.arctan2(Z - cz, X - cx), Y) if test else True), m)


def off(a, a0): return (a - a0 + math.pi) % TAU - math.pi
def at(cx, cz, r, a): return round(cx + r * math.cos(a)), round(cz + r * math.sin(a))


def helix(g, cx, cz, r0, r1, y0, rise, turns, a0, m, flat=.07, clear=3):
    """A winding way in half steps, `rise` blocks per turn. It leaves and arrives at angle a0."""
    H = int(rise * 2)
    for n in range(turns):
        for h in range(H + 1):
            y = y0 + n * rise + (h + 1) // 2 if h % 2 else y0 + n * rise + h // 2
            t = lambda d, a, Y, h=h: np.rint(np.clip((((a - a0) / TAU) % 1 - flat) / (1 - flat), 0, 1) * H) == h
            pol(g, cx, cz, r0, r1, y + 1, y + clear, 'air', t); pol(g, cx, cz, r0, r1, y, y, f'{m}_slab[type={"bottom" if h % 2 else "top"}]', t)


def stair_tower(g, cx, cz, y0, turns, a0, m='soot_brick', cage='embersteel_grate', rib='soot_brick', rise=14, doors=None, r=5):
    top = y0 + rise * turns
    pol(g, cx, cz, 0, r + .3, y0 + 1, top + 4, 'air'); pol(g, cx, cz, 0, r + 1.4, y0, y0, m)
    pol(g, cx, cz, r + .3, r + 1.4, y0 + 1, top + 4, cage); pol(g, cx, cz, r + .3, r + 1.4, y0 + 1, top + 4, rib, lambda d, a, Y: (abs(off(a * 4, 0)) < .75) | (Y % rise == (y0 - 1) % rise))
    helix(g, cx, cz, 1.4, r + .3, y0, rise, turns, a0, m); pol(g, cx, cz, 0, 1.4, y0, top + 4, 'embersteel_plate')
    for n in range(turns + 1):
        if doors is None or n in doors: pol(g, cx, cz, r - .5, r + 2, y0 + n * rise + 1, y0 + n * rise + 3, 'air', lambda d, a, Y: abs(off(a, a0)) < .42)
        for h in (4, 11): pol(g, cx, cz, .9, 1.5, y0 + n * rise + h, y0 + n * rise + h, 'stoke_lantern') if n < turns or h == 4 else None
    pol(g, cx, cz, 0, r + 1.4, top + 5, top + 5, 'embersteel_plate'); g.cone(cx, top + 6, cz, r + 1, 5, 'riveted_pipe')


def chain(g, x, y0, y1, z, m='embersteel_plate', w=1):
    """Big links, every other one turned."""
    for y in range(y0, y1 + 1):
        k, o = y % 6, (y // 6) % 2
        for s in ((-w, w) if 0 < k < 5 else range(-w, w + 1) if k in (0,) else range(-w, w + 1)):
            g.set(x + (s if o else 0), y, z + (0 if o else s), m)


def pipe(g, p, q, r=1, m='riveted_pipe'):
    ax = max(range(3), key=lambda i: abs(q[i] - p[i])); g.line(p, q, f'{m}[axis={"xyz"[ax]}]', r)


def fire(g, x, y, z): g.set(x, y, z, 'soot_brick'); g.set(x, y + 1, z, 'campfire[lit=true]')


class Room:
    """Boxes seen from the middle of the shaft: u to the right, y up from the street, d outwards."""
    def __init__(s, g, face, cx, cz, y): s.g, s.f, s.cx, s.cz, s.y = g, face, cx, cz, y; s.to = {'east': 'west', 'west': 'east', 'south': 'north', 'north': 'south'}[face]
    def p(s, u, d): return {'east': (s.cx + d, s.cz + u), 'west': (s.cx - d, s.cz - u), 'south': (s.cx - u, s.cz + d), 'north': (s.cx + u, s.cz - d)}[s.f]
    def box(s, u0, y0, d0, u1, y1, d1, m): (a, b), (c, d) = s.p(u0, d0), s.p(u1, d1); s.g.box(a, s.y + y0, b, c, s.y + y1, d, m)
    def set(s, u, y, d, m): x, z = s.p(u, d); s.g.set(x, s.y + y, z, m)
    def mark(s, n, u, y, d): x, z = s.p(u, d); s.g.mark(n, x, s.y + y, z)
    def side(s, k): return {'in': s.to, 'out': s.f, 'right': {'east': 'south', 'west': 'north', 'south': 'west', 'north': 'east'}[s.f], 'left': {'east': 'north', 'west': 'south', 'south': 'east', 'north': 'west'}[s.f]}[k]
    def shell(s, w, d0, d1, h, wall, floor, ceil, glass='warm_window', door=2, trim='embersteel_plate', step=4):
        s.box(-w, 0, d0, w, h, d1, wall); s.box(-w + 1, 1, d0 + 1, w - 1, h - 1, d1 - 1, 'air'); s.box(-w + 1, 0, d0, w - 1, 0, d1 - 1, floor); s.box(-w + 1, h, d0 + 1, w - 1, h, d1 - 1, ceil)
        for u in range(-w + 2, w - 1, step):
            if abs(u + 1) > door + 1:
                for y0, y1 in ((2, 4), (7, 9)):
                    if y1 < h: s.box(u, y0, d0, u + 1, y1, d0, glass); s.box(u - 1, y1 + 1, d0, u + 2, y1 + 1, d0, trim)
        for u in range(-w, w + 1, w): s.box(u, 1, d0 - 1, u, h, d0 - 1, trim) if u else None
        s.box(-w, h, d0 - 1, w, h, d0 - 1, trim); s.box(-door, 1, d0, door, 4, d0, 'air'); s.box(-door - 1, 5, d0, door + 1, 5, d0, trim); s.box(-door - 1, 1, d0, -door - 1, 5, d0, trim); s.box(door + 1, 1, d0, door + 1, 5, d0, trim)
    def lamp(s, u, d, h, n=2): [s.set(u, h - 1 - i, d, 'chain') for i in range(n)]; s.set(u, h - 1 - n, d, 'stoke_lantern')
    def bed(s, u, d, col='red', y=1): f = s.side('out'); s.set(u, y, d, f'{col}_bed[facing={f},part=head]'); s.set(u, y, d - 1, f'{col}_bed[facing={f},part=foot]')
    def table(s, u, d, y=1, m='lampwood_planks'):
        s.set(u, y, d, 'spruce_fence'); s.set(u, y + 1, d, 'spruce_pressure_plate')
        for k, e in (('left', 1), ('right', -1)): s.set(u + e, y, d, f'spruce_stairs[facing={s.side("right" if e > 0 else "left")}]')
    def shelf(s, u0, u1, d, h=3, y=1): s.box(u0, y, d, u1, y + h - 1, d, mix(('bookshelf', 5), ('barrel', 1), ('chiseled_bookshelf', 1)))


# --- the city ---------------------------------------------------------------------------------------------------------
C, G = 72, 104
STREET = [90, 76, 62, 48, 34, 20]
SUMP = 6
LAMP = (C, G + 72, C)
LR = 62
NORTH = 130   # the forecourt, the gorge and the bridge in front of the city
CITY, BASE = (145, 264, 145), (C, G, C)
SIZE, BASE0 = (145, 264, 145 + NORTH), (C, G, C + NORTH)
NEST = G + 28   # the floor inside the sun, and the Reach in front of its door
STAIRS = (math.radians(45), math.radians(225))
LIFT = (84, 36)
RESERVED = {(0, s) for s in (9, 10, 11, 19, 0, 1)} | {(1, 0), (1, 5), (1, 10)} | {(2, s) for s in (0, 4, 5, 6)} | {(3, s) for s in (19, 0, 1)} | {(4, s) for s in (9, 10, 11)} | {(5, s) for s in (19, 0, 1)}
TRIM = ['palestone_brick', 'lampwood_planks', 'embersteel_plate', 'soot_brick', 'soot_brick', 'soot_brick']
STYLES_ = [[('palestone_brick', 'palestone', 'dark_oak_log'), ('palestone', 'white_terracotta', 'lampwood_log'), ('soot_brick', 'palestone_brick', 'dark_oak_log')],
           [('palestone_brick', 'lampwood_planks', 'dark_oak_log'), ('soot_brick', 'white_terracotta', 'spruce_log'), ('lampwood_planks', 'palestone_brick', 'spruce_log')],
           [('soot_brick', 'orange_terracotta', 'dark_oak_log'), ('embersteel_plate', 'soot_brick', 'riveted_pipe'), ('soot_brick', 'lampwood_planks', 'spruce_log')],
           [('soot_brick', 'light_blue_terracotta', 'spruce_log'), ('soot_brick', 'terracotta', 'dark_oak_log'), ('bricks', 'white_terracotta', 'spruce_log')],
           [('soot_brick', 'brown_terracotta', 'dark_oak_log'), ('bricks', 'soot_brick', 'dark_oak_log'), ('soot_brick', 'red_terracotta', 'spruce_log')],
           [('soot_brick', 'gray_terracotta', 'spruce_log'), ('slagstone', 'soot_brick', 'dark_oak_log'), ('soot_brick', 'spruce_planks', 'dark_oak_log')]]
ROOMS = ('home', 'home', 'shop', 'home', 'work', 'home', 'store', 'nursery')


def house(g, k, i):
    """One of the twenty houses of a street."""
    fl, a0, rng = STREET[k], i * TAU / 20, g.rng; low, up, beam = STYLES_[k][rng.integers(3)]; kind = ROOMS[rng.integers(len(ROOMS))]
    west = k >= 3 and 7 <= i <= 13; glass = 'dark_window' if k == 5 else 'cold_window' if west else 'warm_window'; lit = 'dead_lantern' if k == 5 and i % 2 or west else 'stoke_lantern'
    jut = float(rng.integers(0, 3)) if i % 5 else 0; mx, mz = at(C, C, 53, a0)
    def w(y0, y1, m, test):
        g.where(mx - 14, fl + y0, mz - 14, mx + 14, fl + y1, mz + 14, lambda X, Y, Z: (abs(t := (d := np.hypot(X - C, Z - C)) * off(np.arctan2(Z - C, X - C), a0)) <= d * TAU / 40 + .3) & (d < 61.5) & test(d, t, Y - fl), m)
    P2 = lambda r, t: at(C, C, r, a0 + t / r)
    side = lambda d, t: abs(t) > d * TAU / 40 - .75
    w(1, 12, 'soot_brick', lambda d, t, y: (d >= 45) & (side(d, t) | (d >= 60.2)))
    w(1, 5, low, lambda d, t, y: (d >= 45) & (d < 46.2)); w(6, 6, beam, lambda d, t, y: (d >= 45 - jut) & (d < 46.2)); w(6, 6, 'spruce_planks', lambda d, t, y: (d >= 46.2) & (d < 60.2) & ~side(d, t))
    w(7, 12, up, lambda d, t, y: (d >= 45 - jut) & (d < 46.2 - jut)); w(7, 12, 'spruce_planks', lambda d, t, y: (d >= 45 - jut) & (d < 60.2) & side(d, t)) if jut else None
    if jut: w(6, 6, 'spruce_planks', lambda d, t, y: (d >= 46.2 - jut) & (d < 46.2)); w(7, 11, 'air', lambda d, t, y: (d >= 46.2 - jut) & (d < 60.2) & ~side(d, t))
    w(12, 12, beam, lambda d, t, y: (d >= 44 - jut) & (d < 46.2 - jut)); w(1, 12, beam, lambda d, t, y: (d >= 45 - (jut if False else 0)) & (d < 46.2) & side(d, t))
    w(0, 0, 'spruce_planks' if kind != 'work' else 'embersteel_plate', lambda d, t, y: (d >= 46.2) & (d < 60.2))
    # openings
    w(2, 4, glass, lambda d, t, y: (d >= 45) & (d < 46.2) & (abs(abs(t) - 4) < 1.1)); w(1, 3, 'air', lambda d, t, y: (d >= 44.5) & (d < 46.4) & (abs(t) < 1.05))
    n = rng.integers(3); w(8, 10, glass, lambda d, t, y: (d >= 45 - jut) & (d < 46.2 - jut) & ((abs(abs(t) - 4.2) < .9) | (abs(t) < 1.1) if n else abs(t) % 2.6 < 1.3))
    if kind == 'shop': col = ('red', 'orange', 'green', 'blue', 'yellow')[rng.integers(5)]; w(4, 4, f'{col}_wool', lambda d, t, y: (d >= 42.6) & (d < 45) & (abs(t) < 6) & (np.floor(t / 1.5) % 2 == 0)); w(4, 4, 'white_wool', lambda d, t, y: (d >= 42.6) & (d < 45) & (abs(t) < 6) & (np.floor(t / 1.5) % 2 == 1))
    elif not jut and rng.random() < .7:
        w(6, 6, 'spruce_slab[type=top]', lambda d, t, y: (d >= 42.3) & (d < 45) & (abs(t) < 4.2)); w(7, 7, 'spruce_fence', lambda d, t, y: (d >= 42.3) & (d < 45) & (abs(t) < 4.2) & ((d < 43.3) | (abs(t) > 3.3))); w(7, 9, 'air', lambda d, t, y: (d >= 44.7) & (d < 46.4) & (abs(t) < .8))
        for t in (-2.6, 2.6): x, z = P2(43.7, t); g.set(x, fl + 7, z, ('potted_red_tulip', 'potted_fern', 'potted_cornflower')[rng.integers(3)])
    # the stair along the back wall
    w(6, 6, 'air', lambda d, t, y: (d >= 58) & (d < 60.2) & (t > -3) & (t < 5))
    for h in range(1, 13): w((h + 1) // 2 if h % 2 else h // 2, (h + 1) // 2 if h % 2 else h // 2, f'spruce_slab[type={"bottom" if h % 2 else "top"}]', lambda d, t, y, h=h: (d >= 58) & (d < 60.2) & (np.rint((t + 6) * 1.1) == h) & (t < 5.2))
    w(7, 7, 'spruce_fence', lambda d, t, y: (d >= 56.8) & (d < 60.2) & (t > -4) & (t < 3.6) & ((d < 58) | (t <= -3)))
    # light and things
    for y, r in ((5, 52), (12, 53)): x, z = P2(r, 0); g.set(x, fl + y - (y == 12), z, lit)
    fx = toward_(a0); back = {'west': 'east', 'east': 'west', 'north': 'south', 'south': 'north'}[fx]
    def put(r, t, y, *m):
        for j, b in enumerate(m): x, z = P2(r, t); g.soft(x, fl + y + j, z, b)
    if kind in ('home', 'nursery'):
        put(53, -5, 1, f'smoker[facing={fx},lit=true]', 'flower_pot'); put(51.5, -5, 1, 'cauldron'); put(54.6, -5, 1, 'barrel[facing=up]', 'candle[candles=2,lit=true]')
        put(50, 2, 1, 'spruce_fence', 'spruce_pressure_plate'); put(50, 3.4, 1, 'spruce_stairs[facing=' + back + ']'); put(50, .7, 1, 'spruce_stairs[facing=' + fx + ']'); put(55, 5, 1, 'bookshelf', 'bookshelf', 'lantern')
        for t in ((-5, -2.5, 4.5) if kind == 'nursery' else (-4.5,)):
            (x, z), dz = P2(51, t), {'east': (1, 0), 'west': (-1, 0), 'north': (0, -1), 'south': (0, 1)}[back]
            if g.free(x + dz[0], fl + 7, z + dz[1]) and g.free(x, fl + 7, z): c = ('red', 'blue', 'green', 'yellow', 'white')[rng.integers(5)]; g.set(x, fl + 7, z, f'{c}_bed[facing={back},part=foot]'); g.set(x + dz[0], fl + 7, z + dz[1], f'{c}_bed[facing={back},part=head]')
        put(49, 4.6, 7, 'chest[facing=' + fx + ']'); put(55, -5, 7, 'bookshelf', 'bookshelf'); put(53, 1, 7, 'red_carpet'); put(54, 1, 7, 'red_carpet'); put(53, 2, 7, 'red_carpet'); put(54, 2, 7, 'red_carpet')
    elif kind in ('shop', 'store'):
        for t in (-4.5, -3, 3, 4.5): put(50, t, 1, 'barrel[facing=up]', ('melon', 'pumpkin', 'hay_block', 'flower_pot')[rng.integers(4)] if kind == 'shop' else 'barrel[facing=up]')
        for t in (-5, -3.5, 3.5, 5): put(56, t, 1, 'bookshelf', 'barrel', 'lantern')
        for t in (-4, 0, 4): put(51, t, 7, 'barrel[facing=up]'); put(55, t, 7, 'hay_block')
    else:
        put(52, -4.5, 1, 'anvil'); put(54, -4.5, 1, f'blast_furnace[facing={fx},lit=true]', 'riveted_pipe', 'riveted_pipe', 'riveted_pipe'); put(52, 4.5, 1, 'smithing_table'); put(54, 4.5, 1, 'grindstone[face=floor]'); put(50, 5, 1, 'crafting_table', 'lantern'); put(52, 3, 7, 'loom'); put(53, -4, 7, 'barrel[facing=up]', 'embersteel_plate')


def toward_(a): return {0: 'west', 1: 'north', 2: 'east', 3: 'south'}[round(a / (TAU / 4)) % 4]


# --- the sun ----------------------------------------------------------------------------------------------------------
def round_(h): return math.sqrt(max(0., LR * LR - h * h))   # how wide the sun is, h above its middle
def far(X, Y, Z): return np.sqrt((X - LAMP[0]) ** 2 + (Y - LAMP[1]) ** 2 + (Z - LAMP[2]) ** 2)
def boil(g, X, Y, Z, k=1.): return g.noise((X + Y * .9) * k, (Z - Y * .7) * k, 15, 2) * .62 + g.noise((X - Y * .6) * k + 90, (Z + Y * .8) * k, 6, 4) * .38
def ball(g, test, m, r=LR + 1): x, y, z = LAMP; g.where(x - r, y - r, z - r, x + r, y + r, z + r, test, m)


def sun(g):
    """An egg as big as a hill. Its skin boils, its inside is one golden room, and somebody is asleep in it."""
    x, y, z = LAMP; skin = lambda X, Y, Z: ((d := far(X, Y, Z)) <= LR + .3) & (d > LR - 2.6)
    ball(g, lambda X, Y, Z: far(X, Y, Z) <= LR - 2.6, 'air'); ball(g, lambda X, Y, Z: (far(X, Y, Z) <= LR - 2.6) & (Y <= NEST), 'lamp_vein'); ball(g, skin, 'lamp_shell')
    ball(g, lambda X, Y, Z: skin(X, Y, Z) & (boil(g, X, Y, Z) > .2), 'lamp_core'); ball(g, lambda X, Y, Z: skin(X, Y, Z) & (abs(boil(g, X, Y, Z) + .18) < .085), 'lamp_vein')
    ball(g, lambda X, Y, Z: skin(X, Y, Z) & (g.noise(X + Y * .8, Z - Y * .9, 27, 7) > .5), 'lamp_vein'); ball(g, lambda X, Y, Z: skin(X, Y, Z) & (g.noise(X + Y * .8, Z - Y * .9, 27, 7) > .6), 'lamp_spot')
    # inside: a lake of light, an island, and the sleeper
    pol(g, x, z, 0, round_(NEST - y) - 1.5, NEST, NEST, 'sunstream'); pol(g, x, z, 0, 31, NEST, NEST, mix(('palestone', 4), ('light_down', 2), ('palestone_brick', 1)), lambda d, a, Y: d < 27 + 3 * np.sin(a * 5) + 2 * np.sin(a * 11)); g.box(x - 48, NEST, z - 2, x - 24, NEST, z + 2, 'palestone_brick')
    e = lambda cx, cy, cz, rx, ry, rz: lambda X, Y, Z: ((X - cx) / rx) ** 2 + ((Y - cy) / ry) ** 2 + ((Z - cz) / rz) ** 2 <= 1
    def egg(c, r, m): g.where(*(c[i] - r[i] for i in range(3)), *(c[i] + r[i] for i in range(3)), e(*c, *r), m)
    DOWN = mix(('light_down', 6), ('lamp_shell', 1)); n = NEST
    egg((x + 5, n + 15, z), (23, 15, 18), DOWN)
    for i in range(5):   # the folded wing, feather over feather
        egg((x + 4 + i * 4.5, n + 21 - i * 3.4, z + 9 + i * .8), (15 - i * 1.2, 5.5, 9), 'lamp_shell' if i % 2 else 'light_down')
    for i in range(7): a = math.radians(-34 + i * 11); g.line((x + 24, n + 8, z), (x + 41 * math.cos(a), n + 3 + i % 2 * 2, z + 41 * math.sin(a)), ('lamp_vein', 'light_down')[i % 2], 1.6)
    pts = [(x - 12, n + 22, z - 6), (x - 20, n + 27, z - 9), (x - 27, n + 25, z - 6), (x - 30, n + 17, z - 1), (x - 29, n + 10, z + 4)]
    for p, q in zip(pts, pts[1:]): g.line(p, q, DOWN, 4.4)
    egg((x - 29, n + 7, z + 9), (9, 7, 8), DOWN); g.line((x - 37, n + 5, z + 11), (x - 43, n + 3, z + 13), 'lamp_vein', 1.7); g.line((x - 34, n + 10, z + 1), (x - 26, n + 9, z + 1), 'lamp_spot'); g.line((x - 33, n + 9, z + 1), (x - 27, n + 8, z + 1), 'lamp_spot')
    for i in range(3): g.line((x - 26 + i * 2, n + 13, z + 9), (x - 19 + i * 4, n + 21 - i * 2, z + 12 + i), 'lamp_vein', .8)
    for s in (-1, 1): g.line((x + 4, n + 5, z + 17 * s), (x - 16, n + 1, z + 21 * s), 'lamp_vein', 1.2); g.line((x - 16, n + 1, z + 21 * s), (x - 2, n + 1, z + 24 * s), 'lamp_vein', 1.2); [g.line((x - 2, n + 1, z + 24 * s), (x + 3, n + 1, z + (24 + t) * s), 'lamp_spot', .6) for t in (-3, 0, 3)]
    for i in range(26):   # threads of light that hold it
        a = i * 2.4; h = -18 + 66 * (i / 26); q = round_(h) - 2; g.line((x + 5 + 14 * math.cos(a), n + 22 + i % 5, z + 11 * math.sin(a)), (x + q * math.cos(a), y + h, z + q * math.sin(a)), 'lamp_vein' if i % 3 else 'light_down')
    g.mark('point:sleeper', x - 40, n + 1, z); g.mark('chest:sun', x - 6, n + 1, z - 21); g.mark("sign:It breathes in. The whole room gets a little larger. It breathes out.", x - 38, n + 1, z - 3)


WALKS = (-20, 0, 20, 40); CHUTE = math.radians(2.5)   # where the slide leaves the Crown
CROWN = LR + 3
def cage(g):
    """Twelve ribs, ten hoops, four walks around it, and a stair that goes back and forth on the east side."""
    x, y, z = LAMP; r = LR + 9; ang = lambda X, Z: np.arctan2(Z - z, X - x)
    ball(g, lambda X, Y, Z: ((d := far(X, Y, Z)) > LR + 1.5) & (d <= LR + 4.6) & (abs(off(ang(X, Z) * 12, math.pi)) / 12 * np.hypot(X - x, Z - z) < 1.7) & (Y > G + 17) & (Y < y + 61), mix(('embersteel_plate', 7), ('soot_brick', 1), ('cut_copper', 1)), r)
    ball(g, lambda X, Y, Z: ((d := far(X, Y, Z)) > LR + 1.5) & (d <= LR + 2.7) & (abs(off(ang(X, Z) * 12, 0)) / 12 * np.hypot(X - x, Z - z) < .8) & (Y > G + 24) & (Y < y + 58), 'riveted_pipe', r)
    for h in (-46, -34, -10, 10, 30, 50): R = round_(h); pol(g, x, z, R + 1, R + 3.6, y + h - 1, y + h + 1, 'embersteel_plate'); pol(g, x, z, R + 1.4, R + 4.6, y + h, y + h, 'riveted_pipe[axis=x]')
    for i in range(12):   # the ribs stand on the plaza
        a = (i + .5) * TAU / 12
        if abs(off(a, math.radians(270))) < .3 or min(abs(off(a, s)) for s in STAIRS) < .2: continue
        px, pz = at(x, z, 41.5, a); g.cyl(px, G + 1, pz, 1.4, 25, 'embersteel_plate'); g.cyl(px, G + 1, pz, 2.4, 2, 'soot_brick'); g.cyl(px, G + 12, pz, 2, 1, 'cut_copper')
    for h in WALKS:
        R = round_(h); b = 2 if h == 0 else 1; pol(g, x, z, R + 1.3, R + 4, y + h - 1 - b, y + h - 1, 'embersteel_plate'); pol(g, x, z, R + .4, R + 6.5, y + h, y + h, mix(('embersteel_grate', 5), ('embersteel_plate', 1))); pol(g, x, z, R + 5.6, R + 6.6, y + h, y + h, 'embersteel_plate')
        pol(g, x, z, R + 5.5, R + 6.6, y + h + 1, y + h + 1, 'iron_bars'); pol(g, x, z, R + 1.6, R + 6.6, y + h + 1, y + h + 3, 'air', lambda d, a, Y: d < R + 5.5)
        for i in range(24): px, pz = at(x, z, R + 6.1, (i + .5) * TAU / 24); g.box(px, y + h + 1, pz, px, y + h + 2, pz, 'embersteel_plate'); g.set(px, y + h + 3, pz, 'stoke_lantern')
        for i in range(12):   # what draws the heat off: copper throats against the skin
            a = i * TAU / 12
            if h in (0, 20) and abs(off(a, math.radians(50))) > .6 and i % 2 == (h > 0):
                p, q = at(x, z, R + 1, a), at(x, z, R + 4.4, a); g.line((p[0], y + h + 7, p[1]), (q[0], y + h + 7, q[1]), 'cut_copper', 3); g.line((p[0], y + h + 7, p[1]), (q[0], y + h + 7, q[1]), 'lamp_core', 1.2); q2 = at(x, z, R + 4.8, a); g.box(q2[0] - 1, y + h + 4, q2[1] - 1, q2[0] + 1, y + h + 10, q2[1] + 1, 'riveted_pipe[axis=y]')
    # the stair: four flights inside the hoops, one long one over the shoulder
    def flight(h0, h1, a0, way, rad):
        n = int((h1 - h0) * 2); a = a0
        for k in range(n + 1):
            h = h0 + k / 2; R = rad(k / n); Y = y + math.ceil(h) if k % 2 else y + int(h); t = lambda d, b, Y_, a=a: abs(off(b, a)) * d < 1.05
            pol(g, x, z, R - 1.7, R + 1.7, Y + 1, Y + 4, 'air', t); pol(g, x, z, R - 1.7, R + 1.7, Y, Y, f'soot_brick_slab[type={"bottom" if k % 2 else "top"}]', t); pol(g, x, z, R + 1.6, R + 2.6, Y, Y + 1, 'iron_bars', t); a += way * 1.02 / max(8, R)
        return a
    low, high = math.radians(28), math.radians(72)
    a = flight(-42, -20, high, -1, lambda t: 65.5 + (62.2 - 65.5) * t)
    a = flight(-20, 0, low, 1, lambda t: round_(-20 + 20 * t) + 3.4); a = flight(0, 20, high, -1, lambda t: round_(20 * t) + 3.4); a = flight(20, 40, low, 1, lambda t: round_(20 + 20 * t) + 3.4); flight(40, CROWN, low - .15, -1, lambda t: max(11.5, round_(40 + (CROWN - 40) * t) + 3.4))   # away from the chute, which starts on the other side
    for h in WALKS[1:-1]:   # steam that throws you from one walk to the next
        for w in (180, 250, 320): px, pz = at(x, z, round_(h) + 5, math.radians(w + h)); g.set(px, y + h, pz, 'geyser')
    # the Crown: where the chain takes hold
    Y = y + CROWN; g.cyl(x, Y - 2, z, 12, 2, 'embersteel_plate'); g.cyl(x, Y, z, 13, 1, mix(('palestone_brick', 5), ('sun_tile', 1), ('embersteel_plate', 1))); pol(g, x, z, 12.4, 13.4, Y + 1, Y + 1, 'iron_bars', lambda d, a, Y_: (abs(off(a, CHUTE)) > .3) & (abs(off(a, math.radians(272))) > .2))
    for i in range(1, 8): px, pz = at(x, z, 12.6, (i + .5) * TAU / 8); g.box(px, Y + 1, pz, px, Y + 4, pz, 'embersteel_plate')   # none in the way of the slide; g.set(px, Y + 5, pz, 'stoke_lantern')
    for i in range(4): a = i * TAU / 4 + .4; px, pz = at(x, z, 7, a); g.line((px, Y, pz), (x, Y + 11, z), 'embersteel_plate', 1)
    g.cyl(x, Y + 9, z, 4, 3, 'cut_copper'); g.cyl(x, Y + 12, z, 3, 1, 'embersteel_plate'); chain(g, x, Y + 13, 263, z, 'embersteel_plate', 2); g.line((x, Y + 14, z), (x, 262, 144), 'embersteel_plate', 1); [g.line((x + s, Y + 14, z), (x + s, 262, 144), 'cut_copper') for s in (-2, 2)]
    g.house(x - 10, Y, z - 4, x - 5, z + 3, h=3, wall='soot_brick', roof='cut_copper', base='soot_brick', wood='spruce', frame='embersteel_plate', door='south', glass='warm_window', smoke=False)
    for s in range(4):   # and the four great chains to the roof
        px, pz = at(x, z, 50, math.radians(45 + 90 * s)); chain(g, px, y + 41, 263, pz, mix(('embersteel_plate', 5), ('cut_copper', 1)), 2); g.cyl(px, y + 39, pz, 3, 2, 'cut_copper')
    g.mark('point:crown', x, Y + 1, z + 9); g.mark('chest:sun', x + 8, Y + 1, z - 5); g.mark('npc:fenna', x + 8, Y + 1, z + 4); g.mark('point:long_way', x + 10, Y + 1, z); g.mark("sign:THE CROWN. It is 138 paces to the plaza. There is a quick way. It is glowing.", x + 10, Y + 1, z + 4)


def organ(g):
    """Pipes as thick as trees from the walls of the bowl up to the first walk, like an organ around the sun."""
    x, y, z = LAMP
    for i in range(40):
        a = i * TAU / 40
        if not bowl(a, .05) or abs(off(a, math.radians(50))) < .55: continue
        r = 1 + (i * 7 % 3 == 0) * .9; px, pz = at(x, z, 69.4 - r, a); top = y - 26 + (i * 5 % 7) * 3; g.cyl(px, G + 28, pz, r, top - G - 28, 'riveted_pipe[axis=y]'); q = at(x, z, round_(top - y) + 2, a)
        g.line((px, top, pz), (q[0], top, q[1]), 'riveted_pipe[axis=x]', r)
        for h in range(G + 34, top, 11): g.cyl(px, h, pz, r + .8, 1, 'cut_copper' if h % 2 else 'embersteel_plate')
        if i % 4 == 1: g.cyl(px, top, pz, r + .5, 2, 'embersteel_plate'); g.set(px, top + 2, pz, 'campfire[lit=true,signal_fire=true]')


def chute_r(h):
    """How far out the slide runs, h above the middle of the sun. BuriedSunExtra.chute is the same curve."""
    return 13 + 31.66 * (CROWN - h) / 15 if h > 50 else round_(h) + 8 if h > -20 else 66.7 + (48 - 66.7) * (-20 - h) / 24 if h > -44 else 48 + (42 - 48) * min(1, (-44 - h) / 14)
def chute_steps():
    """One step a block along: angle, height, radius. It drops slower where it has to run outwards, or nobody could follow it."""
    a, h, steps = CHUTE, CROWN, []
    while h > -71.5: R = chute_r(h); steps.append((a, h, R)); a += 1. / max(R, 9); h -= min(.5, .04 / max(1e-3, abs(chute_r(h + .05) - chute_r(h - .05))))
    return steps
def chute(g):
    """The quick way down: one river of light from the Crown to the plaza, once and a half around everything."""
    x, y, z = LAMP; steps = chute_steps()
    for a, h, R in steps:
        h = round(h * 2) / 2; Y = y + math.ceil(h - .01); half = h % 1 > .2; t = lambda d, b, Y_, a=a: abs(off(b, a)) * d < 1.05
        pol(g, x, z, R - 2.7, R + 2.7, Y + 1, Y + 4, 'air', t); pol(g, x, z, R - 2.7, R + 2.7, Y - 1, Y - 1, 'embersteel_plate', t); pol(g, x, z, R - 1.7, R + 1.7, Y, Y, f'sunstream_slab[type={"bottom" if half else "top"}]', t)
        pol(g, x, z, R + 1.6, R + 2.7, Y, Y + 1, 'cut_copper', t); pol(g, x, z, R - 2.7, R - 1.6, Y, Y, 'cut_copper', t)
    a, h, R = steps[-1]; px, pz = at(x, z, 42, a + .1); g.mark('point:long_way_end', px, G + 1, pz)


def reach(g):
    """A tower in the west gap, a bridge to the skin, and one bright patch at the height of a hand."""
    stair_tower(g, C - 60, C, G, 2, 0, doors=(0, 2)); x0, x1 = C - 55, C - 45
    g.box(x0, NEST, C - 4, x1, NEST, C + 4, 'embersteel_grate'); g.box(x0, NEST + 1, C - 4, x1 + 1, NEST + 5, C + 4, 'air')
    for s in (-4, 4): g.box(x0, NEST, C + s, x1, NEST, C + s, 'embersteel_plate'); g.box(x0, NEST + 1, C + s, x1, NEST + 1, C + s, 'iron_bars'); [(g.box(x, NEST + 1, C + s, x, NEST + 2, C + s, 'embersteel_plate'), g.set(x, NEST + 3, C + s, 'stoke_lantern')) for x in (x0, x0 + 5, x1)]; g.line((x0 + 1, NEST - 9, C + s), (x1, NEST - 1, C + s), 'embersteel_plate', 1)
    for h in (NEST - 14, NEST): g.cyl(C - 60, h - 1, C, 7, 1, 'embersteel_plate', t=2)
    g.box(C - 46, NEST + 1, C - 4, C - 45, NEST + 7, C + 4, 'lamp_shell'); g.where(C - 47, NEST + 1, C - 5, C - 44, NEST + 8, C + 5, lambda X, Y, Z: (far(X, Y, Z) > LR + .3) & ((abs(Z - C) > 3) | (Y > NEST + 6)), 'embersteel_plate')
    g.mark('point:the_reach', C - 49, NEST + 1, C); g.mark('point:nest_rail', C - 51, NEST + 1, C - 2); g.mark("sign:The shell is warm. Somebody has worn a small bright patch into it, at the height of a hand.", C - 48, NEST + 1, C + 3)


def main_(g):
    """A glass main, twice around the shaft. Most of the time there is nothing in it. BuriedSunExtra knows the same curve."""
    P = [(C + 22 * math.cos(a), y, C + 22 * math.sin(a)) for y, a in ((12 + k / 4, math.radians(-58.6 + k / 4 * 8.372)) for k in range(4 * 86 + 1))]
    for p in P: g.sphere(*map(round, p), 3, 'main_glass')
    for p in P: g.sphere(*map(round, p), 2, 'air')
    for p in P[::29]: g.sphere(*map(round, p), 4, 'embersteel_plate', t=1) if False else g.cyl(round(p[0]), round(p[1]) - 4, round(p[2]), 1.5, 1, 'embersteel_plate')
    for p in (P[0], P[-1]): g.sphere(*map(round, p), 4, 'riveted_pipe[axis=y]'); g.sphere(*map(round, p), 2, 'lamp_vein')


def sunfall(g):
    """What the sun spills runs down the middle of the city. Whoever steps in is carried."""
    pol(g, C, C, 0, 4.4, SUMP + 1, G + 14, 'sunfall'); pol(g, C, C, 0, 1.3, SUMP + 1, G + 14, 'lamp_core')
    for y in [*STREET, G]:
        pol(g, C, C, 5, 6.4, y - 1, y - 1, 'embersteel_plate'); pol(g, C, C, 5, 6, y, y, 'cut_copper')
        for k in range(4): p, q = at(C, C, 6, k * TAU / 4 + TAU / 8), at(C, C, 35.5, k * TAU / 4 + TAU / 8 + .2); g.line((p[0], y - 1, p[1]), (q[0], y - 3, q[1]), 'riveted_pipe[axis=x]')


# the bowl above the rim: three more terraces of houses, open to the Landing in the north and to the cold in the west
TIERS = [(G, 49, 22), (G + 10, 56, 26), (G + 20, 63, 30)]
GATES = [math.radians(d) for d in (18, 45, 135)]
STEPS = (0, math.pi / 2)
def bowl(a, m=0): return (abs(off(a, math.radians(270))) > math.radians(36) + m) & (abs(off(a, math.radians(169))) > math.radians(23) + m)
def loft(g, t, fl, r0, a0, half):
    rng = g.rng; low, up, beam = STYLES_[(t + rng.integers(3)) % 4][rng.integers(3)]; mx, mz = at(C, C, r0 + 3, a0); near = lambda a, w: abs(off(a0, a)) * r0 < w
    plain = t < 2 and any(near(a, 9 if t == 0 else 18) for a in STEPS)
    def w(y0, y1, m, test):
        g.where(max(0, mx - 13), fl + y0, max(0, mz - 13), min(144, mx + 13), fl + y1, min(144, mz + 13), lambda X, Y, Z: (abs(u := (d := np.hypot(X - C, Z - C)) * off(np.arctan2(Z - C, X - C), a0)) <= d * half) & (d < r0 + 8) & test(d, u, Y - fl), m)
    side = lambda d, u: abs(u) > d * half - .8
    front = lambda d: (d >= r0) & (d < r0 + 1.2); room = lambda d, u: (d >= r0 + 1.2) & (d < r0 + 6.5) & ~side(d, u)
    w(1, 4, low, lambda d, u, y: front(d)); w(5, 5, beam, lambda d, u, y: front(d)); w(6, 9, up, lambda d, u, y: front(d)); w(1, 9, beam, lambda d, u, y: front(d) & side(d, u))
    w(0, 9, 'air', lambda d, u, y: room(d, u)); w(0, 0, 'spruce_planks', lambda d, u, y: room(d, u)); w(5, 5, 'spruce_planks', lambda d, u, y: room(d, u))
    w(2, 3, 'warm_window', lambda d, u, y: front(d) & (abs(abs(u) - 3.4) < 1.1)); w(1, 3, 'air', lambda d, u, y: (d >= r0 - .5) & (d < r0 + 1.4) & (abs(u) < 1.05))
    n = rng.integers(3); w(7, 8, 'warm_window', lambda d, u, y: front(d) & ((abs(abs(u) - 3.8) < 1.1) | (abs(u) < 1.1) if n else abs(u) % 2.4 < 1.3) & ~side(d, u))
    if not plain and rng.random() < .45:
        c = ('red', 'orange', 'green', 'blue', 'yellow')[rng.integers(5)]
        for k, m in enumerate((f'{c}_wool', 'white_wool')): w(4, 4, m, lambda d, u, y, k=k: (d >= r0 - 2) & (d < r0) & (abs(u) < 5) & (np.floor(u / 1.5) % 2 == k))
    elif not plain:
        w(5, 5, 'spruce_slab[type=top]', lambda d, u, y: (d >= r0 - 2.2) & (d < r0) & (abs(u) < 4.2)); w(6, 6, 'spruce_fence', lambda d, u, y: (d >= r0 - 2.2) & (d < r0) & (abs(u) < 4.2) & ((d < r0 - 1.2) | (abs(u) > 3.3))); w(6, 8, 'air', lambda d, u, y: (d >= r0 - .5) & (d < r0 + 1.4) & (abs(u) < .8))
    spot = lambda r, u: at(C, C, r, a0 + u / r)
    for y, r in ((4, r0 + 3.5), (9, r0 + 3.5)): x, z = spot(r, 0); g.set(x, fl + y, z, 'stoke_lantern')
    fx = toward_(a0)
    for r, u, y, *m in ((r0 + 5, -4, 1, f'smoker[facing={fx},lit=true]', 'flower_pot'), (r0 + 5, 4, 1, 'bookshelf', 'bookshelf', 'lantern'), (r0 + 3, 4, 1, 'spruce_fence', 'spruce_pressure_plate'), (r0 + 5, -3.5, 6, 'barrel[facing=up]', 'candle[candles=2,lit=true]'), (r0 + 4, 3.5, 6, 'hay_block', 'red_carpet')):
        x, z = spot(r, u); [g.soft(x, fl + y + k, z, b) for k, b in enumerate(m)]
    if t == 2 and rng.random() < .62 and not near(math.radians(50), 34):   # a taller house on the roofs
        e = 11 + int(rng.integers(4, 12)); cap = ('cut_copper', 'soot_brick', 'riveted_pipe', 'spruce_planks')[rng.integers(4)]; inn = lambda d, u, j: (abs(u) <= d * half - .4 - j) & (d >= r0 + .4 + j * .5) & (d < r0 + 7.6 - j * .5)
        w(11, e, up, lambda d, u, y: inn(d, u, 0)); w(11, e, beam, lambda d, u, y: inn(d, u, 0) & ~inn(d, u, .9) & side(d, u)); w(e, e, beam, lambda d, u, y: inn(d, u, -.4))
        w(12, e - 1, 'warm_window', lambda d, u, y: inn(d, u, 0) & ~inn(d, u, 1.1) & (abs(abs(u) - 2.6) < 1.1) & (y % 4 < 2))
        for j in range(5): w(e + 1 + j, e + 1 + j, cap, lambda d, u, y, j=j: inn(d, u, j * 1.3))


def crown(g):
    rng = g.rng
    for t, (fl, r0, n) in enumerate(TIERS):
        pol(g, C, C, r0, 71.3, fl + 1, fl + 10, SOOTY, lambda d, a, Y: bowl(a)); pol(g, C, C, r0 - 1, 71.3, fl + 10, fl + 10, mix(('palestone_brick', 3), ('soot_brick', 3), ('slagstone', 1)), lambda d, a, Y: bowl(a)); pol(g, C, C, r0 - 1, r0, fl + 10, fl + 10, 'embersteel_plate', lambda d, a, Y: bowl(a))
        for e in (234, 306, 146, 192):   # windows in the end walls
            pol(g, C, C, r0 + 1, 70, fl + 2, fl + 9, 'warm_window', lambda d, a, Y, e=e: bowl(a) & (abs(off(a, math.radians(e))) * d < 1.6) & (d % 5 < 2) & ((Y - fl) % 5 > 2))
        pol(g, C, C, 70.2, 71.4, fl + 2, fl + 9, 'warm_window', lambda d, a, Y: bowl(a) & (a * 13 % 1 < .22) & ((Y - fl) % 5 > 2))
        for i in range(n):
            a = i * TAU / n; half = TAU / n / 2
            if bowl(a, half) and not (t == 0 and any(abs(off(a, b)) * r0 < 9 for b in GATES)): loft(g, t, fl, r0, a, half)
        pol(g, C, C, r0 - 1, r0, fl + 11, fl + 11, 'iron_bars', lambda d, a, Y: bowl(a))
        for i in range(48):
            a = i * TAU / 48
            if bowl(a, .02): x, z = at(C, C, r0 - .5, a); g.box(x, fl + 11, z, x, fl + 12, z, 'embersteel_plate'); g.set(x, fl + 13, z, 'stoke_lantern')
    for a in GATES:   # ways out below the houses
        pol(g, C, C, 48, 50.2, G + 1, G + 8, 'palestone_brick', lambda d, b, Y: abs(off(b, a)) * d < 4.6); pol(g, C, C, 47.5, 71.5, G + 1, G + 6, 'air', lambda d, b, Y: (abs(off(b, a)) * d < 2.7) & (abs(off(b, a)) * d + (Y - G) < 7.5)); pol(g, C, C, 47.5, 71.5, G, G, PALEW, lambda d, b, Y: abs(off(b, a)) * d < 2.7)
        for r in range(52, 71, 6):
            for u in (-3.3, 3.3): x, z = at(C, C, r, a + u / r); g.set(x, G + 3, z, 'stoke_lantern')
    for a in STEPS:   # up from the plaza, then along the wall to the next terrace
        P = (lambda u, d: (C + d, C + u)) if a == 0 else (lambda u, d: (C + u, C + d)); out, on = ('east', 'south') if a == 0 else ('south', 'east')
        def flight(u, d, y, face):
            x, z = P(u, d); g.box(x, y - 3, z, x, y - 1, z, 'soot_brick'); g.set(x, y, z, f'spruce_stairs[facing={face}]'); g.box(x, y + 1, z, x, y + 4, z, 'air')
        for h in range(10):
            for u in (-1, 0, 1): flight(u, 39 + h, G + 1 + h, out); x, z = P(u, 39 + h); g.box(x, G + 1, z, x, G + h, z, 'soot_brick') if h else None
            for d in (53, 54): flight(4 + h, d, G + 11 + h, on); x, z = P(4 + h, d); g.box(x, G + 11, z, x, G + 10 + h, z, 'soot_brick') if h else None
        for u in range(-1, 2):
            for d in range(47, 52): x, z = P(u, d); g.box(x, G + 11, z, x, G + 13, z, 'air')
        for u in range(12, 17):
            for d in range(53, 59): x, z = P(u, d); g.set(x, G + 20, z, 'palestone_brick') if d < 57 and u > 13 else None; g.box(x, G + 21, z, x, G + 23, z, 'air')
    for i in range(14): x, z = at(C, C, 46.5, (i + .5) * TAU / 14); g.free(x, G + 1, z) and (g.box(x, G + 1, z, x, G + 3, z, 'spruce_fence'), g.set(x, G + 4, z, 'stoke_lantern'))
    for u, c in ((-14, 'red'), (-7, 'yellow'), (7, 'blue'), (22, 'green')): stall(g, C + u, G + 1, C + 42 - (u > 20) * 4, 1 if u > 0 else -1, c)


def city(g):
    rng = g.rng
    # rock, shaft, streets
    pol(g, C, C, 0, 71, G + 1, G + 34, 'air'); pol(g, C, C, 0, 66, 0, G, ROCK); pol(g, C, C, 0, 36, SUMP, G, 'air')
    pol(g, C, C, 66, 71, G - 6, G, ROCK, lambda d, a, Y: d < 71 - (G - Y))
    for k, fl in enumerate(STREET):
        pol(g, C, C, 36, 61, fl + 1, fl + 12, 'air'); pave = [PALEW, mix(('palestone_brick', 3), ('soot_brick', 2)), mix(('soot_brick', 3), ('embersteel_plate', 1)), SOOTY, SOOTY, ROCK][k]
        pol(g, C, C, 36, 45, fl, fl, pave); pol(g, C, C, 36, 37.3, fl, fl, 'embersteel_plate'); pol(g, C, C, 36, 61, fl - 1, fl - 1, 'soot_brick'); pol(g, C, C, 35, 36, fl - 1, fl, 'embersteel_plate')
        pol(g, C, C, 36, 37, fl + 1, fl + 1, 'iron_bars'); pol(g, C, C, 36, 37, fl + 1, fl + 2, 'embersteel_plate', lambda d, a, Y: abs(off(a * 20, math.pi)) < .55); pol(g, C, C, 36, 37, fl + 3, fl + 3, 'stoke_lantern' if k < 5 else 'dead_lantern', lambda d, a, Y: abs(off(a * 10, math.pi)) < .22)
        pol(g, C, C, 37, 38.2, fl + 11, fl + 11, 'riveted_pipe[axis=x]', lambda d, a, Y: abs(np.sin(a)) > .7); pol(g, C, C, 37, 38.2, fl + 11, fl + 11, 'riveted_pipe[axis=z]', lambda d, a, Y: abs(np.sin(a)) <= .7)
        for i in range(20):
            if (k, i) not in RESERVED: house(g, k, i)
    # the plain above
    ground(g)
    # pipes down the wall of the shaft, thick ones to the great collar
    for n in range(14):
        a = (n + .5) * TAU / 14
        if min(abs(off(a, s)) for s in (*STAIRS, math.radians(288), math.radians(270))) > .2:
            x, z = at(C, C, 34.6, a); g.cyl(x, SUMP, z, 1, G + 4 - SUMP, 'riveted_pipe[axis=y]')
            for fl in STREET: g.cyl(x, fl - 1, z, 2, 1, 'embersteel_plate')
    sunfall(g); sun(g); cage(g); organ(g); chute(g); reach(g)
    main_(g)
    # stairs and lift
    for a in STAIRS: x, z = at(C, C, 31, a); stair_tower(g, x, z, SUMP, 7, a)
    for fl in [SUMP, *STREET, G + 4]:
        x, z = LIFT; g.box(x, fl + 1, z, x, fl + 1, z, 'embersteel_plate'); g.set(x, fl + 2, z, 'lift_down'); g.set(x, fl + 3, z, 'lift_up'); g.set(x, fl + 4, z, 'stoke_lantern')
    for dx, dz in ((-3, -1), (3, -1), (-3, 5), (3, 5)): g.box(LIFT[0] + dx - 1, SUMP + 1, LIFT[1] + dz + 2, LIFT[0] + dx - 1, G + 12, LIFT[1] + dz + 2, 'iron_bars')
    # bridges: a market on Third, a working one on Fifth, a crooked footbridge on Second
    span(g, STREET[2], 'z', 4, 'lampwood_planks'); [g.set(C + a, STREET[2] + 1, C + b, 'spruce_fence') for a in (-5, 5) for b in (-8, 8)]; span(g, STREET[4], 'x', 2, 'embersteel_grate')
    for fl, m in ((STREET[2], 'lampwood_planks'), (STREET[4], 'embersteel_grate')):   # the bridges go round the fall
        pol(g, C, C, 0, 9.5, fl, fl + 3, 'air', lambda d, a, Y: (Y > fl) | (d < 5)); pol(g, C, C, 5, 9.5, fl, fl, m); pol(g, C, C, 5, 5.9, fl + 1, fl + 1, 'iron_bars'); pol(g, C, C, 8.7, 9.7, fl + 1, fl + 1, 'iron_bars', lambda d, a, Y, w=5 if fl == STREET[2] else 3: abs(d * (np.cos(a) if fl == STREET[2] else np.sin(a))) > w); pol(g, C, C, 0, 4.4, fl, fl + 3, 'sunfall')
    for z in (46, 55, 88, 97):
        for s in (-1, 1): stall(g, C + 3 * s, STREET[2] + 1, z, s, ('red', 'blue', 'yellow', 'green')[(z + s) % 4])
    washing_lines(g)
    sump(g); rooms(g); people_marks(g)


def span(g, fl, axis, w, m):
    """A bridge straight across the shaft with trusses below."""
    for s in range(-37, 38):
        for u in range(-w, w + 1):
            x, z = (C + s, C + u) if axis == 'x' else (C + u, C + s)
            if abs(s) <= 37: g.set(x, fl, z, m)
            if abs(u) == w and abs(s) < 36: g.set(x, fl, z, 'embersteel_plate'); g.set(x, fl + 1, z, 'spruce_fence' if m != 'embersteel_grate' else 'iron_bars'); g.set(x, fl - 1 - round(4 * (abs(s) / 36) ** 2), z, 'embersteel_plate')
            if abs(u) == w and s % 9 == 0 and abs(s) < 36: g.box(x, fl - 4, z, x, fl - 1, z, 'embersteel_plate'); g.set(x, fl + 1, z, 'embersteel_plate'); g.set(x, fl + 2, z, 'stoke_lantern')
    for s in (-37, -36, 36, 37):
        for u in range(-w + 1, w): x, z = (C + s, C + u) if axis == 'x' else (C + u, C + s); g.box(x, fl + 1, z, x, fl + 3, z, 'air'); g.set(x, fl, z, 'embersteel_plate')


def stall(g, x, y, z, s, col):
    for dz in (-2, 2): g.box(x, y, z + dz, x, y + 2, z + dz, 'spruce_fence')
    for dz in range(-2, 3): g.set(x, y + 3, z + dz, f'{col}_wool' if dz % 2 else 'white_wool'); g.set(x - s, y + 3, z + dz, f'{"white" if dz % 2 else col}_wool'); g.set(x, y, z + dz, 'barrel[facing=up]' if abs(dz) < 2 else 'spruce_fence')
    for dz, b in zip((-1, 0, 1), ('flower_pot', 'lantern', 'melon' if col != 'blue' else 'cake')): g.set(x, y + 1, z + dz, b)


def washing_lines(g):
    rng = g.rng
    for k, fl in enumerate(STREET):
        for n in range(3 + 3 * (k > 2)):
            a = rng.random() * TAU; b = a + .55 + rng.random() * .4
            if min(abs(off(v, s)) for v in (a, b, (a + b) / 2) for s in (*STAIRS, math.radians(285), *((0, math.pi) if k == 4 else (math.pi / 2, -math.pi / 2) if k == 2 else ()))) < .3: continue
            (x0, z0), (x1, z1) = at(C, C, 36, a), at(C, C, 36, b); L = max(abs(x1 - x0), abs(z1 - z0)); y = fl + 7
            for x, z in ((x0, z0), (x1, z1)): g.box(x, fl + 1, z, x, y, z, 'spruce_fence')
            for i in range(1, L):
                x, z = round(x0 + (x1 - x0) * i / L), round(z0 + (z1 - z0) * i / L); d = round(1.6 * math.sin(math.pi * i / L)); g.soft(x, y - d, z, 'chain[axis=x]' if abs(x1 - x0) > abs(z1 - z0) else 'chain[axis=z]')
                if i % 4: c = WASH[(i // 4 + n) % 4]; g.soft(x, y - d - 1, z, c); g.soft(x, y - d - 2, z, c) if i // 4 % 2 else None


def ground(g):
    """The rim: plaza, chimneys, the Landing, the Reach, the west line. Snow on whatever faces up."""
    rng = g.rng; pol(g, C, C, 36, 66, G, G, mix(('soot_brick', 5), ('palestone_brick', 2), ('slagstone', 3))); pol(g, C, C, 44, 45.2, G, G, 'palestone_brick'); pol(g, C, C, 36, 37.3, G, G, 'embersteel_plate')
    pol(g, C, C, 60, 71, G, G, 'ash', lambda d, a, Y: d + 3 * np.sin(a * 9) + 2 * np.sin(a * 23) > 65)
    pol(g, C, C, 36, 37, G + 1, G + 1, 'iron_bars'); pol(g, C, C, 36, 37, G + 1, G + 2, 'embersteel_plate', lambda d, a, Y: abs(off(a * 24, math.pi)) < .6)
    crown(g)
    for i in range(16):   # chimneys of the streets below
        a = (i + .5) * TAU / 16
        if abs(off(a, math.radians(270))) < .45: continue
        up = bowl(a); x, z = at(C, C, 67 if up else 59 + i % 3, a); Y0 = G + 30 * up; h = (12, 15, 10, 16, 9, 14, 11)[i % 7] if up else (16, 13, 11, 15, 12)[i % 5]; r = 3 if i % 2 else 2
        g.cone(x, Y0 + 1, z, r + 1.5, h, ramp(Y0, Y0 + h, 'soot_brick', 'bricks', 'soot_brick'), r2=r - .3); g.cyl(x, Y0 + h, z, r + .6, 2, 'embersteel_plate'); g.cyl(x, Y0 + h, z, max(1, r - 1), 2, 'magma_block'); g.set(x, Y0 + h + 2, z, 'campfire[lit=true,signal_fire=true]')
        for j in range(3): x2, z2 = at(x, z, r + 2, a + j * 2); g.soft(x2, Y0 + 1, z2, 'barrel[facing=up]')
    # water tank and crane on the east side
    x, z = at(C, C, 42, math.radians(-28)); [g.box(x + i, G + 1, z + j, x + i, G + 9, z + j, 'embersteel_plate') for i in (-3, 3) for j in (-3, 3)]; g.cyl(x, G + 10, z, 5, 8, 'riveted_pipe[axis=y]'); g.cone(x, G + 18, z, 5.5, 4, 'cut_copper'); g.cyl(x, G + 13, z, 5.4, 1, 'embersteel_plate')
    # the Landing
    y = G + 4; g.box(61, y, 20, 87, y, 44, 'embersteel_grate'); g.box(60, y - 1, 19, 88, y - 1, 45, 'embersteel_plate'); g.box(62, y - 1, 21, 86, y - 1, 43, 'air'); g.box(66, y, 22, 78, y, 44, PALEW); g.walls(60, y, 19, 88, y, 45, 'embersteel_plate')
    for x in (62, 72, 86):
        for z in (21, 32): g.box(x, G, z, x, y - 1, z, 'embersteel_plate')
        g.line((x, y - 1, 45), (x, G - 6, 36), 'embersteel_plate', 1)
    g.box(60, y + 1, 45, 88, y + 1, 45, 'iron_bars'); g.box(60, y + 1, 19, 60, y + 1, 45, 'iron_bars'); g.box(88, y + 1, 19, 88, y + 1, 45, 'iron_bars'); g.box(60, y + 1, 19, 63, y + 1, 19, 'iron_bars'); g.box(81, y + 1, 19, 88, y + 1, 19, 'iron_bars')
    for x in (60, 65, 83, 88): g.box(x, y + 1, 45, x, y + 3, 45, 'embersteel_plate'); g.set(x, y + 4, 45, 'stoke_lantern')
    for x in (61, 87): g.stairs(x + (8 if x > 80 else -8), G + 1, 27, 4, 'soot_brick', 'west' if x > 80 else 'east', w=3); g.box(60 if x < 80 else 88, y + 1, 26, 60 if x < 80 else 88, y + 1, 28, 'air')
    for i, x in ((0, 60), (1, 88)): x0, x1 = (x - 5, x - 1) if i == 0 else (x + 1, x + 5); g.box(x0, y, 25, x1, y, 29, 'embersteel_plate'); [g.box(x0, y + 1, z, x1, y + 1, z, 'iron_bars') for z in (25, 29)]
    # boiler with its brass cup
    g.cyl(64, y + 1, 36, 3, 7, 'riveted_pipe[axis=y]'); g.cyl(64, y + 4, 36, 3.4, 1, 'embersteel_plate'); g.cone(64, y + 8, 36, 3, 3, 'cut_copper'); pipe(g, (64, y + 10, 36), (64, y + 12, 36)); pipe(g, (64, y + 12, 36), (58, y + 12, 36)); pipe(g, (58, y + 12, 36), (58, G + 1, 36)); g.box(66, y + 1, 35, 67, y + 3, 37, 'magma_block'); g.set(67, y + 2, 36, 'heat_socket'); g.box(67, y + 1, 34, 67, y + 1, 38, 'embersteel_plate'); g.set(67, y + 1, 36, 'embersteel_plate')
    g.set(68, y + 1, 33, 'campfire[lit=true]'); g.crates(82, y + 1, 24, 6, m='barrel'); g.set(78, y + 1, 26, 'spruce_stairs[facing=north]'); g.set(79, y + 1, 26, 'spruce_stairs[facing=north]')
    g.mark('point:lift_engine', 69, y + 1, 36); g.mark('point:landing', 72, y + 1, 40); g.mark('point:lift_stop', LIFT[0], y + 1, LIFT[1] + 2); g.mark('npc:oda', 70, y + 1, 42); g.mark('npc:crane', 63, y + 1, 24); g.mark('npc:joss', 86, y + 1, 25)
    g.mark("sign:STOKE. Six streets. Mind the gap.", 81, y + 1, 43)
    # the west line, broken, and the seam beside it
    pipe(g, (0, G + 3, C + 10), (30, G + 3, C + 10), 2); pipe(g, (30, G + 3, C + 10), (30, G - 2, C + 10), 2)
    for x in (4, 24): g.box(x, G + 1, C + 8, x + 1, G + 5, C + 12, 'embersteel_plate')
    g.box(12, G + 1, C + 8, 16, G + 5, C + 12, 'air'); g.box(12, G + 3, C + 10, 16, G + 3, C + 10, 'riveted_pipe[axis=x]'); g.set(14, G + 3, C + 10, 'west_line'); g.set(14, G + 2, C + 10, 'embersteel_plate'); g.set(14, G + 1, C + 10, 'embersteel_plate'); g.mark('point:west_break', 14, G + 1, C + 8)
    for i in range(240):
        x, y, z = 10 + rng.normal() * 3, G + 1 + 0 * rng.normal(), C + 30 + rng.normal() * 4   # the third draw keeps the rest of the city where it was
        while not g.free(x, y, z): y += 1
        g.set(x, y, z, mix(('slagstone', 6), ('embersteel_ore', 3), ('coal_ore', 1)))
    for i, (x, z) in enumerate(((10, C + 25), (15, C + 30), (12, C + 35))): g.box(x, G + 1, z, x, G + 2, z, 'embersteel_ore'); g.set(x + 1, G + 1, z, 'slag_glass')
    g.mark('point:west_seam', 16, G + 1, C + 27)


def sump(g):
    """The bottom: a lake of heat, the great collar, a ring walk."""
    pol(g, C, C, 0, 62, 1, SUMP - 1, ROCK); pol(g, C, C, 36, 52, SUMP + 1, SUMP + 12, 'air'); pol(g, C, C, 28, 52, SUMP, SUMP, SOOTY); pol(g, C, C, 0, 28, SUMP - 3, SUMP, 'lava'); pol(g, C, C, 0, 30, SUMP - 4, SUMP - 4, 'magma_block')
    pol(g, C, C, 27, 28.2, SUMP, SUMP, 'embersteel_plate'); pol(g, C, C, 27, 28.2, SUMP + 1, SUMP + 1, 'iron_bars'); pol(g, C, C, 51, 54, SUMP + 1, SUMP + 12, SOOTY)
    for r, y, m in ((17, SUMP + 1, 'embersteel_plate'), (16, SUMP + 4, 'riveted_pipe[axis=x]'), (17, SUMP + 7, 'embersteel_plate'), (12, SUMP + 10, 'riveted_pipe[axis=z]')): g.ring(C, y, C, r, m, t=2); g.ring(C, y + 1, C, r - .5, m, t=1)
    pol(g, C, C, 0, 9, SUMP - 2, SUMP, 'sunstream'); g.ring(C, SUMP, C, 9, 'embersteel_plate', t=1)
    for i in range(8): a = (i + .5) * TAU / 8; p = at(C, C, 17, a); q = at(C, C, 27, a); g.box(p[0], SUMP - 2, p[1], p[0], SUMP + 11, p[1], 'embersteel_plate'); g.line((p[0], SUMP + 7, p[1]), (q[0], SUMP + 7, q[1]), 'riveted_pipe[axis=x]', 1); g.line((q[0], SUMP + 7, q[1]), (q[0], SUMP + 1, q[1]), 'riveted_pipe[axis=y]', 1)
    for d, u in (('x', 0), ('z', 0)): g.box(*((C + 9, SUMP, C - 1, C + 27, SUMP, C + 1) if d == 'x' else (C - 1, SUMP, C + 9, C + 1, SUMP, C + 27)), 'embersteel_grate')
    g.box(C + 27, SUMP + 1, C - 1, C + 28, SUMP + 2, C + 1, 'air'); g.box(C - 1, SUMP + 1, C + 27, C + 1, SUMP + 2, C + 28, 'air')
    # yard of the Shut-off Man
    g.box(C - 15, SUMP, C + 36, C + 15, SUMP, C + 62, 'embersteel_plate'); g.box(C - 15, SUMP + 1, C + 37, C + 15, SUMP + 10, C + 62, 'air'); g.walls(C - 16, SUMP + 1, C + 50, C + 16, SUMP + 11, C + 63, SOOTY); g.box(C - 14, SUMP + 1, C + 48, C + 14, SUMP + 10, C + 53, 'air')
    for x in range(C - 14, C + 15, 7): g.box(x, SUMP + 1, C + 61, x + 1, SUMP + 9, C + 62, 'riveted_pipe[axis=y]'); g.set(x, SUMP + 4, C + 60, 'heat_socket'); g.set(x + 3, SUMP + 7, C + 62, 'dead_lantern')
    for x in (C - 12, C + 12): fire(g, x, SUMP + 1, C + 42)
    g.mark('boss:shut_off_man', C, SUMP + 1, C + 54); g.mark('rematch:shut_off_man', C - 9, SUMP + 1, C + 58); g.mark('point:sump', C, SUMP + 1, C + 40); g.mark('chest:works', C + 11, SUMP + 1, C + 58)


def rooms(g):
    R = lambda face, k: Room(g, face, C, C, STREET[k])
    # First Street, west: the Works
    r = R('west', 0); r.shell(20, 45, 65, 12, SOOTY, mix(('embersteel_plate', 3), ('soot_brick', 2)), 'soot_brick', step=5)
    for u in (-14, -7, 7, 14): r.box(u, 1, 62, u + 1, 11, 63, 'riveted_pipe[axis=y]'); r.box(u - 1, 4, 61, u + 2, 4, 63, 'embersteel_plate'); r.set(u, 3, 61, 'heat_socket_full')
    r.box(-3, 2, 64, 3, 9, 64, 'embersteel_plate'); r.box(-1, 3, 63, 1, 8, 63, 'slag_glass'); r.box(-1, 3, 64, 1, 6, 64, 'warm_window'); r.set(0, 9, 63, 'stoke_lantern')
    for u in (-12, -4, 4, 12): r.lamp(u, 53, 12); r.box(u - 1, 1, 54, u + 1, 1, 54, 'spruce_slab[type=top]'); r.set(u, 2, 54, 'lantern'); r.set(u, 1, 56, f'spruce_stairs[facing={r.side("out")}]')
    r.shelf(-19, -16, 60, 4); r.shelf(16, 19, 60, 4); r.box(-18, 1, 48, -18, 2, 52, 'barrel'); r.mark('npc:tove', 0, 1, 58); r.mark('chest:works', 17, 1, 50); r.mark("sign:DAYS WITHOUT A LEAK: 0. The 0 is painted on.", 4, 1, 47)
    # First Street, east: the Kettle
    r = R('east', 0); r.shell(20, 45, 64, 12, mix(('lampwood_planks', 5), ('palestone_brick', 1)), 'spruce_planks', 'dark_oak_planks', trim='dark_oak_log', step=5)
    r.box(-19, 6, 56, 19, 6, 63, 'spruce_planks'); r.box(-19, 7, 56, 19, 7, 56, 'spruce_fence')
    r.box(-3, 1, 60, 5, 1, 60, 'dark_oak_planks'); r.box(-3, 1, 61, -3, 1, 63, 'dark_oak_planks'); r.set(1, 2, 60, 'lantern'); r.set(4, 2, 60, 'cake'); r.shelf(-2, 5, 63, 4)
    for u in (-14, -8, 9, 15):
        for d in (49, 53): r.table(u, d)
        r.lamp(u, 51, 12, 4)
    r.box(-19, 1, 58, -16, 5, 63, 'bricks'); r.box(-16, 1, 60, -16, 2, 61, 'campfire[lit=true]'); r.box(-18, 7, 60, -17, 11, 61, 'bricks')
    for i, u in enumerate((-13, -7, 7, 13)): r.bed(u, 62, ('red', 'orange', 'yellow', 'green')[i], 7); r.set(u + 1, 7, 62, 'barrel[facing=up]'); r.set(u + 1, 8, 62, 'candle[candles=3,lit=true]'); r.box(u + 3, 7, 59, u + 3, 9, 63, 'spruce_planks')
    for h in range(6): r.set(18, 1 + h, 48 + h + 2, f'spruce_stairs[facing={r.side("out")}]'); r.set(17, 1 + h, 50 + h, f'spruce_stairs[facing={r.side("out")}]'); r.box(17, 1, 50 + h, 18, h, 50 + h, 'spruce_planks') if h else None
    r.box(17, 7, 55, 18, 8, 56, 'air'); r.mark('npc:marn', 1, 1, 61); r.mark('point:kettle_corner', -10, 1, 58); r.mark('mob:pipe_cat', -14, 1, 58); r.mark('chest:homes', 10, 7, 62)
    # First Street, south: the four mirrors, and stalls along the rail
    for n, a in enumerate((62, 82, 98, 118)):
        x, z = at(C, C, 38.5, math.radians(a)); g.box(x, STREET[0] + 1, z, x, STREET[0] + 2, z, 'spruce_fence'); g.set(x, STREET[0] + 3, z, 'mirror_plate'); x, z = at(C, C, 40.5, math.radians(a)); g.mark(f'point:mirror_{n + 1}', x, STREET[0] + 1, z)
    # Second Street: reading room, school, the Upstairs Society
    r = R('east', 1); r.shell(8, 45, 62, 12, 'palestone_brick', 'dark_oak_planks', 'spruce_planks', trim='dark_oak_log', step=9, door=1)
    for u in (-7, 7): r.box(u, 1, 47, u, 8, 60, 'bookshelf')
    r.shelf(-6, 6, 61, 9); r.box(-2, 1, 57, 2, 1, 57, 'dark_oak_planks'); r.set(-1, 2, 57, 'lantern'); r.set(1, 2, 57, 'flower_pot'); r.table(-3, 50); r.table(4, 53); r.lamp(0, 53, 12, 4); r.mark('npc:tam', 0, 1, 59); r.mark('chest:archive', 5, 1, 59)
    r = R('south', 1); r.shell(8, 45, 62, 12, mix(('white_terracotta', 3), ('palestone_brick', 1)), 'spruce_planks', 'spruce_planks', trim='spruce_log', step=9, door=1)
    for d in (50, 53, 56): [(r.set(u, 1, d, 'spruce_slab[type=top]'), r.set(u, 1, d - 1, f'spruce_stairs[facing={r.side("in")}]')) for u in (-5, -3, 3, 5)]
    r.box(-4, 2, 61, 4, 5, 61, 'green_terracotta'); r.set(3, 1, 59, 'lectern[facing=' + r.to + ']'); r.lamp(0, 52, 12, 3); r.lamp(0, 58, 12, 3); r.mark('npc:ida', 0, 1, 59); r.mark("sign:TODAY: the nine-day winter. TOMORROW: fractions, sorry.", -3, 1, 60)
    r = R('west', 1); r.shell(6, 45, 58, 7, 'lampwood_planks', 'spruce_planks', 'spruce_planks', trim='lampwood_log', step=9, door=1)
    for i, (u, d) in enumerate(((-4, 49), (-2, 49), (2, 49), (4, 49), (-4, 51), (-2, 51), (2, 51), (4, 51), (-3, 53), (3, 53))): r.set(u, 1, d, f'oak_stairs[facing={r.side("in")}]')
    r.box(-4, 2, 57, 4, 5, 57, 'light_blue_wool'); r.box(-3, 4, 57, 3, 5, 57, 'white_wool'); r.lamp(0, 51, 7, 1); r.mark('npc:wim', 0, 1, 55); r.mark("sign:THE UPSTAIRS SOCIETY. Members: 11. Doors tried: 0.", -4, 1, 47)
    # Third Street: the smithy, the proving yard
    r = R('east', 2); r.shell(8, 45, 62, 12, SOOTY, 'embersteel_plate', 'soot_brick', step=9, door=3); r.box(-6, 1, 58, 6, 6, 61, 'soot_brick'); r.box(-3, 1, 58, 3, 3, 59, 'air'); r.box(-3, 1, 60, 3, 1, 60, 'magma_block'); r.box(-3, 2, 60, 3, 2, 60, 'campfire[lit=true]'); r.box(-2, 7, 59, 2, 11, 61, 'bricks')
    r.set(-3, 1, 52, 'anvil'); r.set(3, 1, 52, 'smithing_table'); r.set(5, 1, 53, 'grindstone[face=floor]'); r.set(-6, 1, 50, 'blast_furnace[facing=' + r.side('right') + ',lit=true]'); r.set(-6, 1, 51, 'furnace[facing=' + r.side('right') + ',lit=true]'); r.lamp(0, 50, 12, 4); r.mark('npc:ruth', 0, 1, 54); r.mark('chest:works', 6, 1, 55)
    r = R('south', 2); r.box(-20, 1, 45, 20, 12, 63, 'air'); r.box(-20, 0, 45, 20, 0, 63, mix(('soot_brick', 3), ('embersteel_plate', 1))); r.box(-21, 1, 45, -21, 12, 64, SOOTY); r.box(21, 1, 45, 21, 12, 64, SOOTY); r.box(-20, 1, 64, 20, 12, 65, SOOTY); r.box(-20, 13, 45, 20, 13, 63, 'soot_brick')
    for u in range(-18, 19, 6): r.box(u, 1, 45, u, 12, 45, 'embersteel_plate'); r.set(u, 5, 46, 'stoke_lantern')
    r.box(-3, 1, 57, 3, 1, 63, 'embersteel_plate'); r.box(-1, 2, 60, 1, 5, 60, 'proving_target'); r.box(-2, 1, 62, 2, 8, 63, 'riveted_pipe[axis=y]')
    for u, d in ((-8, 52), (8, 52), (-12, 58), (12, 58)): r.box(u, 0, d, u + 1, 0, d + 1, 'steam_grate')
    for u in (-17, 17): r.box(u, 1, 60, u, 3, 62, 'barrel'); r.lamp(u // 2, 56, 13, 3)
    r.mark('point:proving_stand', 0, 2, 58); r.mark('point:proving_grate', 8, 1, 52)
    # Fourth Street: the baths
    r = R('east', 3); r.shell(20, 45, 65, 12, mix(('palestone_brick', 4), ('light_blue_terracotta', 1)), PALEW, 'soot_brick', step=5); r.box(-14, -1, 49, 14, 0, 60, 'palestone'); r.box(-13, 0, 50, 13, 0, 59, 'water'); r.box(-2, 0, 50, 2, 0, 59, 'palestone_brick')
    for u in (-14, -7, 7, 14): r.box(u, 1, 48, u, 11, 48, 'palestone'); r.box(u, 1, 61, u, 11, 61, 'palestone'); r.set(u, 6, 47, 'stoke_lantern'); r.set(u, 6, 62, 'stoke_lantern')
    r.box(-18, 1, 64, 18, 3, 64, 'riveted_pipe[axis=z]'); r.lamp(0, 54, 12, 3); r.mark('npc:ansel', 0, 1, 55); r.mark('mob:pipe_cat:2', 16, 1, 62); r.mark('chest:homes', -18, 1, 48); r.box(17, 1, 50, 17, 1, 56, 'spruce_slab[type=top]')
    # Fifth Street: the west furnace, and the Brenns' two rooms beside it
    r = R('west', 4); r.shell(20, 45, 65, 13, SOOTY, 'embersteel_plate', 'soot_brick', glass='cold_window', step=5)
    r.box(-9, 1, 58, 5, 11, 64, 'riveted_pipe[axis=y]'); r.box(-10, 3, 57, 6, 3, 64, 'embersteel_plate'); r.box(-10, 8, 57, 6, 8, 64, 'embersteel_plate'); r.box(-4, 1, 57, 0, 6, 57, 'soot_brick'); r.box(-3, 1, 57, -1, 4, 58, 'cold_window'); r.set(-2, 2, 56, 'pilot_light'); r.set(-2, 1, 56, 'embersteel_plate')
    for u in (-13, -15): r.box(u, 1, 47, u, 1, 49, 'warm_stone_full')
    r.box(-18, 1, 60, -14, 2, 64, 'coal_block'); r.box(-14, 1, 58, -13, 1, 59, 'coal_block'); r.set(-12, 1, 54, 'barrel'); r.lamp(-6, 51, 13, 4)
    r.box(8, 1, 46, 8, 12, 64, 'lampwood_planks'); r.box(8, 1, 50, 8, 3, 51, 'air'); r.box(9, 0, 46, 19, 0, 64, 'spruce_planks'); r.box(9, 6, 54, 19, 6, 64, 'spruce_planks'); r.box(9, 7, 54, 19, 7, 54, 'spruce_fence')
    r.table(15, 49); r.set(18, 1, 47, 'smoker[facing=' + r.side('left') + ']'); r.shelf(16, 19, 63, 3); r.bed(11, 62, 'orange'); r.box(12, 1, 56, 14, 1, 58, 'red_carpet'); r.set(10, 1, 57, 'campfire[lit=true]'); r.lamp(14, 50, 13, 5); r.set(14, 5, 59, 'stoke_lantern')
    for h in range(6): r.set(18, 1 + h, 49 + h, f'spruce_stairs[facing={r.side("out")}]'); r.box(18, 1, 49 + h, 18, h, 49 + h, 'spruce_planks') if h else None
    r.box(18, 7, 54, 18, 8, 55, 'air'); r.set(18, 6, 54, f'spruce_stairs[facing={r.side("out")}]'); r.bed(11, 63, 'yellow', 7); r.set(12, 7, 63, 'barrel[facing=up]'); r.set(12, 8, 63, 'flower_pot'); r.box(13, 7, 58, 15, 7, 60, 'blue_carpet'); r.set(16, 7, 63, 'chest[facing=' + r.to + ']'); r.set(14, 11, 59, 'stoke_lantern'); r.box(9, 8, 58, 9, 9, 60, 'riveted_pipe[axis=y]')
    r.mark('point:west_furnace', 4, 1, 50); r.mark('point:pilot', -2, 1, 54); r.mark('point:warm_stones', -14, 1, 48); r.mark('point:oda_home', 5, 1, 53); r.mark('npc:pell', 14, 7, 61); r.mark('chest:homes', 19, 1, 58); r.mark('mob:pipe_cat', 12, 1, 59); r.mark("sign:PELL'S ROOM. Knock three times.", 17, 7, 57)
    # Sixth Street: the laundry, with the Listeners behind the mangle
    r = R('east', 5); r.shell(20, 45, 65, 12, mix(('soot_brick', 3), ('spruce_planks', 1)), SOOTY, 'soot_brick', glass='dark_window', step=5)
    for u in (-14, -8, 8, 14): r.box(u - 1, 1, 50, u + 1, 1, 52, 'spruce_planks'); r.set(u, 1, 51, 'water_cauldron[level=3]'); r.box(u - 2, 6, 55, u + 2, 6, 55, 'chain[axis=' + ('z' if r.f in ('east', 'west') else 'x') + ']'); [r.box(u + e, 4, 55, u + e, 5, 55, WASH[(u + e) % 4]) for e in (-2, -1, 1, 2)]; r.lamp(u, 53, 12, 4)
    r.box(-19, 1, 58, 19, 5, 58, 'spruce_planks'); r.box(4, 1, 58, 5, 3, 58, 'air'); r.box(-4, 1, 56, 0, 3, 57, 'embersteel_plate'); r.box(-3, 2, 56, -1, 2, 56, 'stripped_oak_log[axis=z]')
    for u in (-9, -6, 6, 9): r.set(u, 1, 61, f'spruce_stairs[facing={r.side("in")}]')
    r.box(-2, 1, 64, 2, 8, 64, 'riveted_pipe[axis=y]'); r.set(0, 5, 63, 'lamp_vein'); r.box(-15, 1, 63, -12, 1, 63, 'spruce_slab[type=top]'); r.set(-14, 2, 63, 'lantern'); r.set(12, 5, 61, 'stoke_lantern'); r.set(-10, 5, 61, 'stoke_lantern')
    r.mark('npc:nan', 2, 1, 53); r.mark('npc:dell', 1, 1, 61); r.mark("sign:A circle, scratched into the pipe, with a crack in it. It is worn smooth from ears.", 3, 1, 62); r.mark('chest:homes', -17, 1, 62)
    r = R('south', 5); r.mark('point:coal_stairs', 3, 1, 40)


def people_marks(g):
    for a, (fl, r0, n) in ((62, TIERS[0]), (110, TIERS[1]), (330, TIERS[0])): x, z = at(C, C, r0 + 3, math.radians(a)); g.mark('mob:pipe_cat', x, fl + 11, z)
    P2 = lambda k, a, r=40.5: (*(lambda p: (p[0], STREET[k] + 1, p[1]))(at(C, C, r, math.radians(a))),)
    for n, (k, a) in enumerate(((0, 30), (0, 152), (1, 118), (1, 330), (2, 20), (2, 200), (3, 60), (3, 130), (4, 100), (4, 330), (5, 70), (5, 160))): g.mark(f'npc:citizen_{n + 1}', *P2(k, a))
    for k, a in ((1, 60), (3, 100), (3, 300), (4, 200), (5, 110)): g.mark('mob:pipe_cat', *P2(k, a))
    for k, a in ((5, 130), (4, 60)): g.mark('mob:soot_hen:3', *P2(k, a))
    for k, a in ((0, 135), (1, 200), (2, 330), (3, 160), (4, 20), (5, 300)): g.mark(f'point:corner_{k + 1}', *P2(k, a))
    for k, i in ((0, 3), (0, 13), (1, 3), (1, 17), (2, 13), (2, 8), (3, 3), (3, 13), (4, 3), (4, 17), (5, 7), (5, 13)): g.mark('item:coat_button', *P2(k, i * 18, 48))
    g.mark('item:coat_button', 84, G + 5, 28); g.mark('item:coat_button', C - 12, SUMP + 1, C + 46)


# --- in front of the city: outer wall, forecourt, gorge, bridge ---------------------------------------------------------
YARD = (72, G + 4, 28)   # middle of the forecourt in the large picture. The Behemoth's arena, r 26


def yard_floor(g, cx, y, cz, stage=1):
    """The floor of the forecourt. It breaks a little more in every part of the fight."""
    pol(g, cx, cz, 0, 27.5, y, y, mix(('soot_brick', 5), ('palestone_brick', 2), ('slagstone', 2))); pol(g, cx, cz, 0, 27.5, y, y, 'palestone_brick', lambda d, a, Y: (abs(off(a * 16, 0)) < .5) & (d > 9)); pol(g, cx, cz, 0, 27.5, y, y, 'brass_plate', lambda d, a, Y: (d % 9 < 1.05) & (d > 6)); pol(g, cx, cz, 0, 6, y, y, 'sun_tile')
    for i in range(5): px, pz = at(cx, cz, 14, i * TAU / 5 + .3); g.box(px - 1, y, pz - 1, px + 1, y, pz + 1, 'embersteel_plate'); g.set(px, y, pz, 'geyser')
    if stage > 1:
        crack = lambda d, a, Y: (abs(np.sin(a * 3.5 + np.sin(d * .35) * .9)) * d < 2.2) & (d > 5); pol(g, cx, cz, 0, 27.5, y, y, 'soot_brick', lambda d, a, Y: abs(np.sin(a * 3.5 + np.sin(d * .35) * .9)) * d < 4); pol(g, cx, cz, 0, 27.5, y, y, 'sun_tile_hot', crack)
    if stage > 2: pol(g, cx, cz, 18, 27.5, y, y, 'sunstream'); pol(g, cx, cz, 17.2, 18.2, y, y, 'brass_plate'); [g.set(*(lambda p: (p[0], y, p[1]))(at(cx, cz, 16, i * TAU / 8)), 'geyser') for i in range(8)]


@build('yard_1', size=(56, 5, 56), base=(28, 0, C + NORTH - YARD[2] + 28))
def yard_1(g): yard_floor(g, 28, 4, 28, 1)
@build('yard_2', size=(56, 5, 56), base=(28, 0, C + NORTH - YARD[2] + 28))
def yard_2(g): yard_floor(g, 28, 4, 28, 2)
@build('yard_3', size=(56, 5, 56), base=(28, 0, C + NORTH - YARD[2] + 28))
def yard_3(g): yard_floor(g, 28, 4, 28, 3)


def forecourt(g):
    cx, y, cz = YARD; rng = g.rng; WALL = mix(('soot_brick', 6), ('slagstone', 2), ('polished_blackstone_bricks', 2), ('palestone_brick', 1))
    pol(g, cx, cz, 0, 30, G - 3, y, SOOTY); pol(g, cx, cz, 30, 33, G - 2, y, SOOTY, lambda d, a, Y: d < 30 + (y - Y) * .8); g.box(0, y + 1, 7, 144, y + 34, 70, 'air'); yard_floor(g, cx, y, cz)
    # the outer wall, with a tower every thirty paces and houses that lean on it
    g.box(0, G - 2, 0, 144, G + 27, 6, WALL); g.box(0, G + 26, 0, 144, G + 27, 7, 'palestone_brick'); g.battlement(0, G + 28, 0, 144, 7, 'soot_brick', 3)
    for x in range(3, 143, 6): g.box(x, G + 1, 7, x + 1, G + 22, 7, 'embersteel_plate'); g.line((x, G + 22, 7), (x, G + 25, 8), 'palestone_brick')
    for x in range(6, 141, 6): h = int(rng.integers(8, 20)); g.box(x, G + h, 7, x + 1, G + h + 2, 7, 'warm_window') if not 40 < x < 104 else None
    for x, r, h in ((7, 7, 40), (37, 6, 46), (107, 6, 46), (137, 7, 40)):
        g.cyl(x, G - 2, 6, r, h, WALL); g.cyl(x, G + h - 6, 6, r + 1, 2, 'palestone_brick'); g.cyl(x, G + h - 4, 6, r + .6, 3, 'warm_window'); g.cyl(x, G + h - 1, 6, r + 1, 1, 'palestone_brick'); g.cone(x, G + h, 6, r + 1.4, 11, 'soot_tiles'); g.box(x, G + h + 10, 6, x, G + h + 15, 6, 'lightning_rod')
        for q in range(G + 8, G + h - 8, 7): pol(g, x, 6, r - .6, r + .5, q, q + 2, 'warm_window', lambda d, a, Y: abs(off(a * 5, 1)) < .5)
    # low walls round the court, open to the plain on both sides and to the bridge
    pol(g, cx, cz, 28, 30.4, y + 1, y + 5, WALL, lambda d, a, Y: (abs(off(a, math.pi / 2)) > .42) & (abs(off(a, 0)) > .13) & (abs(off(a, math.pi)) > .13)); pol(g, cx, cz, 27.6, 30.8, y + 6, y + 6, 'palestone_brick', lambda d, a, Y: (abs(off(a, math.pi / 2)) > .42) & (abs(off(a, 0)) > .13) & (abs(off(a, math.pi)) > .13))
    for i in range(18):
        a = (i + .5) * TAU / 18; px, pz = at(cx, cz, 29, a)
        if abs(off(a, math.pi / 2)) > .45 and pz > 9 and min(abs(off(a, 0)), abs(off(a, math.pi))) > .16: g.box(px - 1, y + 1, pz - 1, px + 1, y + 8, pz + 1, 'soot_brick'); g.box(px - 1, y + 9, pz - 1, px + 1, y + 9, pz + 1, 'brass_plate'); g.set(px, y + 10, pz, 'magma_block'); g.set(px, y + 11, pz, 'campfire[lit=true]')
    for s in (-1, 1): g.box(cx + 26 * s, y, cz - 2, cx + 32 * s, y, cz + 2, 'palestone_brick'); g.stairs(cx + 33 * s + (3 if s > 0 else -3), G + 1, cz, 4, 'soot_brick', 'west' if s > 0 else 'east', w=5)
    # the four cold pipes. Every good boiler yard has them
    for i in range(4):
        a = i * TAU / 4 + TAU / 8; px, pz = at(cx, cz, 25.5, a); g.set(px, y + 1, pz, 'embersteel_plate'); g.set(px, y + 2, pz, 'heat_socket'); g.box(px, y + 3, pz, px, y + 12, pz, 'riveted_pipe[axis=y]'); g.sphere(px, y + 14, pz, 2.4, 'riveted_pipe[axis=y]'); g.set(px, y + 12, pz, 'packed_ice')
    # the Mark: the arch travellers come through, with the sun in it
    z = 46; g.ring(72, y + 7, z, 8, 'palestone_brick', t=2, axis='z'); g.ring(72, y + 7, z - 1, 8, 'brass_plate', t=1, axis='z'); g.box(63, y, z - 2, 81, y, z + 1, 'palestone_brick'); g.box(68, y + 1, z - 1, 76, y + 1, z, 'air'); g.where(66, y + 1, z - 1, 78, y + 4, z, lambda X, Y, Z: np.hypot(X - 72, Y - y - 7) < 6.2, 'air')
    for x in (62, 82): g.box(x - 1, y + 1, z - 1, x + 1, y + 9, z, 'palestone_brick'); g.cyl(x, y + 10, z, 2, 1, 'brass_plate'); g.set(x, y + 11, z, 'magma_block'); g.set(x, y + 12, z, 'campfire[lit=true,signal_fire=true]')
    g.mark('spawn', 72, y + 1, 50); g.mark('gate:workshop', 72, y + 2, z); g.mark('point:forecourt', 72, y + 1, 52); g.mark('npc:nils', 80, y + 1, 65); g.mark('rematch:molten_behemoth', 52, y + 1, 40); g.mark('point:yard', cx, y + 1, cz - 4)
    g.mark("sign:STOKE, straight on. Step on the light. Lean. Do not fight it.", 65, y + 1, 62); g.mark("sign:SHIFT BELL. Ring it and something comes to work.", 54, y + 1, 42)
    # Stoke North: the end of the line, a hole in the wall and a buffer
    g.box(47, y, 0, 53, y, 21, 'embersteel_plate'); g.box(47, y + 1, 0, 53, y + 7, 7, 'air'); g.arch(50, y + 1, 7, 7, 8, 'palestone_brick', 'south'); g.box(47, y + 1, 0, 53, y + 7, 0, 'black_concrete'); g.box(49, y + 1, 1, 49, y + 1, 20, 'rail[shape=north_south]'); g.box(51, y + 1, 1, 51, y + 1, 20, 'rail[shape=north_south]'); g.box(48, y + 1, 22, 52, y + 2, 22, 'dark_oak_log[axis=x]'); g.set(50, y + 3, 22, 'stoke_lantern')
    g.box(55, y + 1, 9, 58, y + 1, 19, 'palestone_brick_slab[type=bottom]'); g.set(57, y + 1, 14, 'embersteel_plate'); g.set(57, y + 2, 14, 'ticket_bell'); g.mark('point:station_stoke', 57, y + 2, 17); g.mark('point:north_track', 50, y + 1, 2); g.mark('point:north_track_end', 50, y + 1, 18); g.mark("sign:THE KETTLE LINE. Ring for a train. It goes where you say, mostly.", 57, y + 2, 11)
    for x, z_ in ((57, 9), (57, 19)): g.box(x, y + 2, z_, x, y + 5, z_, 'dark_oak_fence'); g.set(x, y + 6, z_, 'stoke_lantern')
    # what stands about in a yard
    for x, z_, c in ((88, 12, 'orange'), (95, 18, 'red')): g.market_stall(x, y + 1, z_, 'south', (c, 'white'))
    g.crates(63, y + 1, 11, 7, m='barrel'); g.crates(82, y + 1, 10, 6, m='barrel'); g.barrels(92, y + 1, 39, 4)


MOUTHS = (0, 35, 145, 180, 215, 325)
def gorge_floor(g, stage):
    """The river while something swims through it, and while it is angry."""
    for x in range(145):
        for z in range(24, 80):
            Z = z + 49; r = math.hypot((x - 72) / 67, (Z - 101) / 35)
            if r > .66: continue
            d = abs(Z - 101 - 7 * math.sin(x / 17.)); arm = stage > 1 and (abs(Z - 101 - 20 * math.sin(x / 11.)) < 2.6)
            if d < 6.5 or arm: g.set(x, 0, z, 'sunstream')
            elif d < 8.5: g.set(x, 0, z, 'palestone')
            else: g.set(x, 0, z, ('scorched_slag', 'deepslate', 'slagstone')[(x * 7 + z * 3) % 3])
@build('gorge_1', size=(145, 1, 80), base=(72, 42, C + NORTH - 49))
def gorge_1(g): gorge_floor(g, 1)
@build('gorge_2', size=(145, 1, 80), base=(72, 42, C + NORTH - 49))
def gorge_2(g): gorge_floor(g, 2)


def gorge(g):
    """A crack forty deep in front of the city, with a river of light at the bottom."""
    cx, cz = 72, 101; D = 42; rng = g.rng
    R = lambda X, Z: np.sqrt(((X - cx) / 67) ** 2 + ((Z - cz) / 35) ** 2) + .07 * g.noise(X, Z, 9, 3) + .05 * g.noise(X, Z, 4, 8)
    k = lambda Y: 1 - .30 * ((G - Y) / D) ** 1.5 + .025 * np.sin(Y * .8)
    BANK = ramp(G - D, G, 'deepslate', 'scorched_slag', 'slagstone', 'basalt', 'slagstone'); box = (0, G - D - 3, 64, 144, G, 139)
    g.where(*box, lambda X, Y, Z: R(X, Z) < k(np.maximum(Y, G - D)) + .045, BANK); g.where(0, G - D + 1, 64, 144, G + 40, 139, lambda X, Y, Z: R(X, Z) < k(np.minimum(Y, G)), 'air')
    flow = lambda X, Z: abs(Z - cz - 7 * np.sin(X / 17.)); g.where(*box, lambda X, Y, Z: (Y == G - D) & (R(X, Z) < .72) & (flow(X, Z) < 8.5), 'palestone'); g.where(*box, lambda X, Y, Z: (Y == G - D) & (R(X, Z) < .74) & (flow(X, Z) < 6.5), 'sunstream')
    for i in range(420):   # ore and lights in the walls
        x, y, z = int(rng.integers(6, 139)), int(rng.integers(G - D + 3, G - 3)), int(rng.integers(66, 137))
        if (g.get(x, y, z) or 'air') != 'air' and any((g.get(x + a, y, z + b) or '') == 'air' for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): g.set(x, y, z, ('embersteel_ore', 'magma_block', 'coal_ore', 'slag_glass')[i % 4])
    for x, z in ((47, 100), (97, 104), (112, 96), (31, 95)): g.cyl(x, G - D, z, 3, 1, 'slagstone'); g.ring(x, G - D + 1, z, 3, 'basalt', t=1); g.box(x - 1, G - D, z - 1, x + 1, G - D, z + 1, 'magma_block'); g.set(x, G - D, z, 'geyser'); g.box(x - 3, G - D + 1, z, x - 2, G - D + 1, z, 'air')
    # what the city lets go: three mouths in the cliff
    for x, w in ((48, 2), (72, 3), (96, 2)): z = 137 - (w == 3); g.cyl(x, G - 14, z, w + 2, 1, 'palestone_brick'); g.where(x - w - 2, G - 19, z - 3, x + w + 2, G - 11, z + 8, lambda X, Y, Z: (d := np.hypot(X - x, Y - G + 15)) <= w + 1.4, 'embersteel_plate'); g.where(x - w, G - 19, z - 3, x + w, G - 11, z + 7, lambda X, Y, Z: np.hypot(X - x, Y - G + 15) <= w + .2, 'sunfall'); g.box(x - w, G - D + 1, z - 5, x + w, G - 15, z - 4, 'sunfall'); g.box(x - w, G - D, z - 7, x + w, G - D, z, 'sunstream'); g.box(x - w, G - 16, z - 5, x + w, G - 13, z - 3, 'sunfall')
    # a door somebody forgot, behind the middle fall
    g.box(66, G - D + 1, 136, 78, G - D + 7, 142, BANK); g.box(67, G - D, 137, 77, G - D, 150, 'soot_brick'); g.box(67, G - D + 1, 137, 77, G - D + 6, 150, BANK); g.box(68, G - D + 1, 138, 76, G - D + 5, 149, 'air'); g.box(71, G - D + 1, 131, 73, G - D + 3, 138, 'air'); g.box(70, G - D + 1, 132, 74, G - D + 6, 133, 'sunfall')
    g.box(68, G - D + 1, 149, 76, G - D + 3, 149, 'bookshelf'); g.box(70, G - D + 1, 147, 74, G - D + 1, 147, 'lampwood_planks'); g.set(72, G - D + 2, 147, 'match_case'); g.set(69, G - D + 4, 139, 'stoke_lantern'); g.set(75, G - D + 4, 148, 'stoke_lantern'); g.box(69, G - D + 1, 143, 70, G - D + 1, 144, 'orange_carpet'); g.set(75, G - D + 1, 141, 'spruce_stairs[facing=east]'); g.set(75, G - D + 1, 143, 'barrel[facing=up]'); g.set(75, G - D + 2, 143, 'candle[candles=3,lit=true]')
    g.mark('point:behind_the_fall', 72, G - D + 1, 142); g.mark("sign:To whoever fell down here: well done. Take it. I only ever needed the one. H. Oster, aged nine.", 73, G - D + 1, 145); g.mark('item:coat_button', 69, G - D + 1, 147)
    # where Old Forty comes out of the mains to stretch
    f = G - D
    for i, deg in enumerate(MOUTHS):
        a = math.radians(deg); ex, ez = math.cos(a), math.sin(a); p = (cx + 50 * ex, f + 4, cz + 25 * ez); n = math.hypot(ex * 25, ez * 50); ox, oz = ex * 25 / n, ez * 50 / n; q = (p[0] + ox * 15, f + 4, p[2] + oz * 15)
        g.line(p, q, 'riveted_pipe[axis=y]', 5); g.line(p, (p[0] + ox * 1.5, f + 4, p[2] + oz * 1.5), 'brass_plate', 5.6); g.line((p[0] - ox * 4, f + 4, p[2] - oz * 4), q, 'air', 3.6); g.line((p[0] + ox * 11, f + 4, p[2] + oz * 11), q, 'lamp_vein', 3.6); g.box(p[0] - ox * 6 - 5, f + 1, p[2] - oz * 6 - 5, p[0] - ox * 6 + 5, f + 8, p[2] - oz * 6 + 5, 'air')
        sx, sz = round(p[0] - oz * 7.5 - ox * 3), round(p[2] + ox * 7.5 - oz * 3); g.box(sx, f, sz, sx, f + 1, sz, 'embersteel_plate'); g.set(sx, f + 2, sz, 'heat_socket'); g.mark(f'point:mouth_{i + 1}', round(p[0] - ox * 3), f + 4, round(p[2] - oz * 3))
    # the washerwomen's stair, down to where things land
    x, z = 46, 78; g.tube(x, f + 1, z, 6, D, SOOTY, t=2); g.cyl(x, f, z, 6, 1, 'slagstone'); g.spiral(x, f + 1, z, 4, D - 1, 'soot_brick', 'embersteel_plate')
    for q in range(f + 6, G - 4, 9): g.ring(x, q, z, 6, 'warm_window', t=1); g.ring(x, q - 1, z, 7, 'embersteel_plate', t=1)
    g.box(x - 2, G, z - 13, x + 2, G, z - 5, 'palestone_brick'); g.box(x - 2, G + 1, z - 13, x + 2, G + 4, z - 5, 'air'); g.box(x - 1, f + 1, z + 4, x + 1, f + 4, z + 13, 'air'); g.box(x - 1, f, z + 4, x + 1, f, z + 13, 'palestone_brick')
    g.cyl(x, G, z, 7, 1, 'palestone_brick', 3); pol(g, x, z, 6.3, 7.5, G + 1, G + 1, 'iron_bars', lambda d, a, Y: abs(off(a, -math.pi / 2)) > .45)
    for a in range(8): px, pz = at(x, z, 7, (a + .5) * TAU / 8); g.box(px, G + 1, pz, px, G + 4, pz, 'embersteel_plate')
    g.cone(x, G + 5, z, 8, 7, 'soot_tiles'); g.set(x, G + 4, z, 'stoke_lantern'); g.mark('sign:LOST WASHING. Down here. Mind the owner.', x + 3, G + 1, z - 9)
    g.mark('boss:old_forty', cx, f + 1, 97); g.mark('rematch:old_forty', 90, f + 1, 120); g.mark('point:gorge', cx, f + 1, 97); g.mark("sign:DO NOT WHISTLE. It thinks that is its name.", 88, f + 1, 122)


def bridge_(g):
    """Two footways and a river of light between them, 92 long, on one arch: something large swims underneath."""
    y = G + 4
    for x in range(61, 84):
        g.box(x, y, 55, x, y, 149, 'palestone_brick' if x in (61, 83, 69, 75) else 'sunstream' if 69 < x < 75 else PALEW)
        g.where(x, y - 40, 62, x, y - 1, 148, lambda X, Y, Z: (y - Y) < 2.4 + 34 * (abs(np.clip(Z, 66, 132) - 99) / 33.) ** 2.8, mix(('soot_brick', 5), ('palestone_brick', 2), ('slagstone', 2)))
    g.box(61, y + 1, 58, 61, y + 1, 148, 'palestone_brick_wall'); g.box(83, y + 1, 58, 83, y + 1, 148, 'palestone_brick_wall'); g.cyl(72, y, 55, 4, 1, 'sunstream'); g.ring(72, y, 55, 5, 'brass_plate', t=1)
    for z in (66, 88, 110, 132):
        for s in (-1, 1):
            x = 72 + 13 * s; low = G - 45 if z in (66, 132) else y - 5; g.box(x - 2, low, z - 2, x + 2, y + 1, z + 2, SOOTY); g.line((x, low, z), (x - 4 * s, low - 5, z), 'soot_brick', 1.6) if low > G - 45 else None; g.box(x - 1, y + 2, z - 1, x + 1, y + 17, z + 1, mix(('soot_brick', 4), ('palestone_brick', 1))); g.box(x - 2, y + 18, z - 2, x + 2, y + 18, z + 2, 'palestone_brick'); g.cone(x, y + 19, z, 2, 4, 'brass_plate'); g.sphere(x, y + 25, z, 2, 'warm_window'); g.set(x, y + 25, z, 'lamp_core')
            g.box(x - 6 * s, low, z - 1, x - 2 * s, y - 3, z + 1, mix(('soot_brick', 5), ('slagstone', 2))); g.box(x - 2 * s, y + 6, z - 1, x - 2 * s, y + 14, z + 1, ('red_wool', 'orange_wool', 'yellow_wool', 'red_wool')[z // 22 % 4]); g.set(x - 2 * s, y + 10, z, 'brass_plate')
    for z0 in (66, 88, 110):
        for s in (-1, 1):
            for i in range(23): t = i / 22; h = y + 18 - round(9 * math.sin(math.pi * t)); g.set(72 + 13 * s, h, z0 + i, 'embersteel_plate'); g.box(72 + 13 * s, y + 2, z0 + i, 72 + 13 * s, h - 1, z0 + i, 'chain') if i % 5 == 3 else None; g.set(72 + 13 * s, h - 1, z0 + i, 'stoke_lantern') if i % 5 == 1 else None
    for z in range(60, 148, 8):
        for x in (61, 83): g.set(x, y + 2, z, 'stoke_lantern')


# The same for the endings, laid over the city: (x, y, z, how).
LATE = {'stoke_free': [(25, 132, -13, 'post'), (4, 141, -10, 'post'), (38, 107, 43, 'post'), (2, -66, 39, 'post'), (33, 83, 57, 'post'), (-1, -10, 40, 'post'),
            (32, 130, -10, 'post'), (-34, 3, -54, 'wall'), (3, -52, 39, 'post'), (29, 3, -47, 'wall')],
        'stoke_share': [(15, 32, 12, 'post'), (-11, 32, 17, 'post'), (12, 32, -16, 'post'), (-9, 32, -17, 'post'), (-21, 32, 1, 'post'), (24, 32, -2, 'post'),
            (3, 32, 22, 'post'), (-21, 32, -12, 'post'), (6, 32, -26, 'post'), (-26, 32, 9, 'post'), (-13, 32, -26, 'post'), (-4, 32, 33, 'post'),
            (26, 32, 11, 'post'), (13, 136, -13, 'post'), (22, 32, -18, 'post'), (38, 107, 43, 'post'), (-17, 32, 23, 'post'), (15, 32, 24, 'post'),
            (10, 32, -6, 'post'), (-12, 32, -3, 'post'), (32, 83, 56, 'post'), (1, 141, -7, 'post'), (25, 132, -12, 'post'), (1, 32, -14, 'post')]}


def late(g, id):
    for x, y, z, how in LATE[id]:
        x, y, z = BASE[0] + x, BASE[1] + y, BASE[2] + z; n = {'post': 3, 'wall': 1}.get(how, 0); up = int(how[6:]) if how.startswith('chain') else 0
        if n: g.box(x, y - n, z, x, y - 1, z, 'spruce_fence')
        if up: g.box(x, y + 1, z, x, y + up, z, 'chain')
        g.set(x, y, z, 'lantern' if n or how == 'floor' else 'lantern[hanging=true]')


# Hand lanterns people hung up where the big ones went out: from tools/light.py --lamps, relative to the base cell. settle() finds each a hook.
LANTERNS = [(-28, -59, 42), (-30, -59, -42), (-44, -73, -24), (-51, -73, -10), (0, -74, -53), (-39, -73, 28), (-40, -59, -29), (-51, -73, 5), (-42, -45, 28),
            (-42, -45, -24), (-31, -73, 44), (-50, -46, 16), (-35, -73, -41), (-58, -47, -1), (-36, -66, 23), (-24, -18, -123), (-46, -45, -16), (-32, -45, -42),
            (24, -79, -38), (25, 5, -156), (-42, -81, 16), (-51, 4, 23), (0, -81, 46), (15, 8, -161), (-22, 8, -161), (-50, -73, 17), (30, -73, -42),
            (-28, -37, -127), (-37, -94, -22), (28, -73, 38), (36, -94, -22), (6, 3, -44), (21, 4, -53), (-32, -45, 40), (8, -94, -46), (-30, -94, -30),
            (-21, 4, -55), (35, -94, 24), (-43, 0, 8), (1, 8, -178), (-39, -59, 35), (0, -72, 51), (31, 5, -167), (-10, -94, -44), (27, -94, 35),
            (-25, -94, 35), (10, -38, 57), (-43, -79, -12), (-27, -73, -44), (-32, 1, -175), (-14, -38, 58), (23, -94, -39), (-37, -73, -31), (-43, -94, 6),
            (-50, -73, -23), (-24, -94, -35), (-34, -94, 25), (-41, -52, 6), (-54, -73, -5), (-45, 4, 1), (50, -80, -1), (32, -94, -28), (50, -10, 0),
            (-40, -66, -1), (-16, -79, 40), (-7, 8, -164), (-40, -94, -14), (-32, 4, -182), (-31, -52, 26), (45, -94, 9), (10, -38, -82), (-40, 4, 16),
            (37, 4, -6), (40, -94, 17), (-41, -94, 14), (-1, -94, -41), (-2, 7, -194), (-11, 0, -37), (-35, -52, -21), (38, 4, 18), (27, 4, -35),
            (-15, -94, -38), (43, -94, -12), (-3, -24, 54), (54, -10, 11), (41, -94, 2), (25, -94, -32), (42, -52, 0), (46, -81, 10), (-40, -24, -1),
            (-37, 4, -15), (-46, -94, -6), (-50, 0, 8), (35, -79, -27), (-5, -38, 54), (-41, -45, -35), (22, -94, 40), (-24, 4, 34), (-38, -94, 0),
            (-32, -66, -25), (-32, -94, 33), (40, -38, 0), (-12, -38, -80), (-40, -52, -3), (7, -25, 55), (47, -94, -5), (32, -94, 32), (17, -94, -36),
            (41, 3, 2), (-9, -94, 54), (15, -38, 38), (39, -24, 0), (23, -81, 38), (-26, 4, -31), (-13, 3, -39), (-6, -94, -37), (-14, -24, -37),
            (50, -80, -16), (-51, 0, 8), (-26, 4, -154), (57, -81, 3), (28, 5, -190), (-41, -94, 22), (-33, -24, 21), (-38, -66, -19), (29, -25, 24),
            (33, -24, -21), (32, 4, -24), (15, -24, 37), (-5, -38, -39), (31, -94, -37), (3, -38, 53), (-40, -10, 0), (38, -94, -6), (-14, -38, 38),
            (41, -10, -2), (-31, -24, -24), (-30, -66, 28), (-43, -66, 7), (-15, -24, 37), (-44, -67, -8), (-8, -81, -42), (-23, 9, -198), (4, -94, -38),
            (-33, 4, 24), (55, -52, 1), (-51, -59, 28), (54, -10, -5), (-27, -94, 28), (-22, -28, -124), (54, -25, 6), (56, -81, -5), (-35, -94, -15),
            (4, 8, -36), (-22, -94, 40), (-22, -94, -43), (15, -66, 37), (-10, -52, -39), (-33, -38, -24), (-15, -66, 37), (-33, -38, 24), (-36, -52, 20),
            (-39, -45, 37), (51, -52, -17), (33, -66, -21), (-15, -38, -37), (-32, 4, -26), (-29, -52, -29), (37, -94, -17), (15, -10, 37), (-50, -95, 1),
            (-39, -38, 1), (-39, 4, 2), (15, -52, 38), (-13, -52, 38), (31, -52, 25), (-38, -94, -7), (-40, -66, 16), (-43, 4, 22), (-9, -66, -39),
            (-52, 4, 6), (-38, -59, 44), (-34, -94, 18), (2, -38, -39), (38, -52, -18), (33, -66, 21), (46, -81, -9), (-26, -5, -128), (-46, -67, -13),
            (39, -66, 3), (-34, -10, 22), (16, -38, 53), (32, 4, 24), (33, -38, -23), (-29, -24, 28), (48, -94, 3), (1, -24, 49), (20, 8, -171),
            (-32, -10, -26), (35, -24, 18), (-5, -24, -39), (57, 24, 15), (28, -39, 25), (-23, 4, -36), (35, -10, -18), (5, -38, 41), (47, -95, -19),
            (27, -94, 26), (-36, -24, -19), (-49, 4, -5), (55, -80, 13), (-46, -94, -13), (-36, -73, 38), (-50, -59, -28), (-50, -45, -27), (34, -94, 14),
            (52, -10, -18), (-47, 3, 13), (-9, -10, -40), (-44, -73, 40), (52, -80, 16), (-53, -45, -10), (-35, -10, -18), (-17, -66, -36), (49, -24, -3),
            (-28, -45, -50), (-5, -38, 42), (-32, -94, -25), (-37, -94, 28), (55, -11, 16), (-13, -10, 37), (34, -38, 19), (6, -24, -41), (41, -38, 5),
            (28, 4, 30), (54, -52, 16), (36, -52, 18), (52, -10, 4), (11, -94, -41), (20, -94, 36), (-29, 4, 33), (29, -24, -28), (-1, -24, 41),
            (4, 3, -39), (-36, -80, 18), (16, -80, 40), (-2, 8, -193), (0, -81, 44), (-69, 4, -60), (-69, 3, -95), (-14, 4, -39), (-32, 1, -132),
            (-46, -67, -10), (41, 4, 4), (-6, -80, -37), (56, -80, 5), (32, -24, 26), (69, 4, -56), (-41, -66, -7), (22, 4, -150), (-49, 1, -120),
            (48, -95, -17), (-29, -6, -121), (55, -25, 6), (-71, 4, -78), (39, 2, -129), (-47, 4, 14), (9, 3, -47), (58, 0, -120), (61, -9, 16),
            (69, 4, -100), (-36, 4, -21), (-19, -52, -36), (21, 4, -35), (8, 8, -173), (8, 3, -44), (1, -81, 45), (4, -24, 55), (-71, 4, -62),
            (70, 4, -54), (47, -80, 8), (-50, -95, 0), (-46, -67, -12), (57, -81, -11), (52, -25, 6), (47, -95, -18), (37, -10, 17), (-68, 4, -76),
            (29, -10, 25), (-39, -24, 5), (39, -52, -6), (45, -94, 16), (30, -10, -25), (70, 4, -77), (-65, 1, -107), (-71, 4, 0), (-68, 4, -62),
            (70, 4, -58), (-68, 4, -79), (70, 4, -79), (-71, 4, -45), (36, -80, 10), (-32, 4, -168), (14, -94, 54), (-3, -80, 39), (-36, -79, -7),
            (20, 2, -132), (70, 4, -42), (-18, 4, -147), (-55, 4, -58), (-59, 4, 19), (-14, 8, -154), (65, 4, -113), (58, 4, -58), (20, -39, 62),
            (-10, 8, -177), (-2, -38, -83), (-54, -66, -4), (32, 4, -181), (-1, -94, 39), (25, -80, 36), (-34, -80, -17), (-71, 4, -68), (70, 4, -81),
            (-63, 4, -58), (-68, 4, -77), (70, 4, -43), (53, 4, -58), (18, -39, 63)]


@build('stoke', size=SIZE, front='south', base=BASE0)
def stoke(g):
    draw_stoke(g)
    for x, y, z in LANTERNS:
        x, y, z = BASE0[0] + x, BASE0[1] + y, BASE0[2] + z; room = next((k for k in range(1, 4) if not g.free(x, y - k, z)), 4)
        if g.get(x, G, z) is None and y - G in (3, 4): g.box(x, G + 1, z, x, y - 1, z, 'spruce_fence'); room = 1   # on the bare ground outside
        if room in (1, 4): g.soft(x, y, z, 'lantern')   # never at the height of a head


def draw_stoke(g):
    town = Grid(CITY, BASE, seed=g.seed); city(town); gorge(g); forecourt(g); g.paste(town, C, G, C + NORTH); bridge_(g); g.outside += town.outside
    g.box(64, G + 4, 146, 80, G + 4, 150, 'palestone_brick'); g.box(70, G + 4, 140, 74, G + 4, 150, 'sunstream'); g.box(64, G + 5, 148, 80, G + 8, 152, 'air')


@build('stoke_breach', size=(57, 48, 40), base=(28, 0, C + NORTH))
def stoke_breach(g):
    """Something walked in without using the door."""
    cx, rng = 28, g.rng; hole = lambda X, Y: np.hypot((X - cx) * .95, (Y - 11) * .9) + 2.2 * np.sin(np.arctan2(Y - 11, X - cx) * 7) + 1.3 * np.sin(np.arctan2(Y - 11, X - cx) * 13)
    g.where(6, 5, 0, 50, 34, 9, lambda X, Y, Z: hole(X, Y) < 15.5, 'air'); g.where(6, 5, 0, 50, 34, 7, lambda X, Y, Z: (hole(X, Y) >= 15.5) & (hole(X, Y) < 17), mix(('scorched_slag', 3), ('magma_block', 1), ('soot_brick', 3)))
    for i in range(60):
        a = rng.random() * math.pi; r = 5 + 19 * rng.random() ** .6; x, z = cx + r * math.cos(a), 7 + r * math.sin(a) * .75; q = .7 + 1.9 * rng.random() * (1 - r / 30); g.sphere(round(x), 5 + round(q * .4), round(z), q, ('soot_brick', 'slagstone', 'palestone_brick', 'embersteel_plate', 'scorched_slag')[i % 5])
    g.box(cx - 4, 5, 0, cx + 4, 10, 30, 'air')
    for x, z in ((cx - 11, 12), (cx + 12, 15)): g.line((x, 5, z), (x + 5, 16, z - 4), 'embersteel_plate', 1); g.set(x, 5, z, 'magma_block')
    for z in (6, 15, 24, 34):   # the watch hung lanterns along the way through
        for x in (cx - 5, cx + 5): g.box(x, 5, z, x, 7, z, 'spruce_fence'); g.set(x, 8, z, 'lantern')


@build('stoke_open', size=CITY, front='south', base=BASE)
def stoke_open(g):
    """The door the shell makes, once it has knocked back."""
    g.where(C - 48, NEST + 1, C - 3, C - 36, NEST + 6, C + 3, lambda X, Y, Z: (abs(Z - C) + np.maximum(0, Y - NEST - 3.5) * .9 < 3.2), 'air'); g.where(C - 47, NEST + 1, C - 5, C - 45, NEST + 8, C + 5, lambda X, Y, Z: (abs(Z - C) + np.maximum(0, Y - NEST - 3.5) * .9 >= 3.2) & (abs(Z - C) + np.maximum(0, Y - NEST - 3.5) * .9 < 4.4), 'lamp_core'); g.box(C - 47, NEST, C - 2, C - 38, NEST, C + 2, 'palestone_brick')


# --- the three endings, drawn over the city ---------------------------------------------------------------------------
@build('stoke_keep', size=CITY, front='south', base=BASE)
def stoke_keep(g):
    """Three iron bands, new clamps, and the crack."""
    x, y, z = LAMP; skin = lambda X, Y, Z: ((d := far(X, Y, Z)) > LR - .4) & (d <= LR + 1.5)
    ball(g, lambda X, Y, Z: skin(X, Y, Z) & ((abs(X - x - 24) <= 2) | (abs(X - x + 24) <= 2) | (abs(Y - y + 26) <= 2)) & ~((X < x - 40) & (Y < NEST + 9) & (abs(Z - z) < 7)), 'embersteel_plate'); ball(g, lambda X, Y, Z: skin(X, Y, Z) & (abs(abs(X - x) - 24) <= 1) & (Y % 6 < 2), 'cut_copper')
    zig = lambda Y: 9 * np.sin((Y - y) * .21) + 4 * np.sin((Y - y) * .67)
    front = lambda X, Y, Z, w: ((d := far(X, Y, Z)) > LR - 1.4) & (d <= LR + .4) & (abs(X - x - zig(Y)) <= w) & (Z < z) & (Y > y - 24)
    ball(g, lambda X, Y, Z: front(X, Y, Z, 3), 'lamp_spot'); ball(g, lambda X, Y, Z: front(X, Y, Z, 1.4), 'soot_brick')
    for i in range(8):
        a = (i + .5) * TAU / 8; p, q = at(x, z, round_(-46) + 5, a), at(x, z, 40, a)
        if abs(off(a, math.pi)) > .3 and abs(off(a, math.radians(270))) > .3: g.line((p[0], y - 46, p[1]), (q[0], G + 3, q[1]), 'riveted_pipe[axis=y]', 1.4)


@build('stoke_free', size=CITY, front='south', base=BASE)
def stoke_free(g):
    """The lower half of a shell, an empty cage, a hole in the roof, snow, and a hundred small fires."""
    x, y, z = LAMP; rng = g.rng; rim = lambda X, Y, Z: y - 16 + 9 * np.sin(np.arctan2(Z - z, X - x) * 5) + 6 * np.sin(np.arctan2(Z - z, X - x) * 11)
    ball(g, lambda X, Y, Z: (far(X, Y, Z) <= LR + .4) & (Y > NEST), 'air'); ball(g, lambda X, Y, Z: ((d := far(X, Y, Z)) <= LR + .3) & (d > LR - 2.6) & (Y < rim(X, Y, Z)), mix(('palestone', 7), ('smooth_quartz', 1), ('lamp_shell', 1))); g.box(C - 48, NEST + 1, C - 3, C - 36, NEST + 6, C + 3, 'air')
    ball(g, lambda X, Y, Z: (Y == NEST) & (far(X, Y, Z) < LR - 2.6), mix(('snow_block', 5), ('palestone', 3), ('packed_ice', 1))); ball(g, lambda X, Y, Z: (Y < NEST) & (far(X, Y, Z) <= LR - 2.6), 'palestone')
    for i in range(9): a = i * 2.4; p = at(x, z, 8 + 3 * i, a); g.sphere(p[0], NEST + 1, p[1], 1.5 + i % 3, ('palestone', 'light_down', 'smooth_quartz')[i % 3])
    pol(g, C, C, 0, 4.4, SUMP + 1, G + 14, 'air'); pol(g, C, C, 0, 6, G + 6, G + 12, 'palestone')
    hole = lambda Y, a: 15 + 2 * np.sin(a * 3 + Y * .1) + 1.3 * np.sin(a * 7); pol(g, C, C, 13.5, 21, 251, 263, mix(('packed_ice', 3), ('snow_block', 3), ('rime_ice', 2)), lambda d, a, Y: (d >= hole(Y, a)) & (d < hole(Y, a) + 3))
    for yy in range(142, 244, 7): pol(g, C, C, 6, 7, yy, yy, 'light[level=13]', lambda d, a, Y: abs(off(a * 4, 0)) < .5)
    for k, fl in enumerate(STREET):
        for i in range(20):
            a = (i + .5) * TAU / 20
            if min(abs(off(a, s)) for s in (*STAIRS, math.radians(285), math.pi / 2, -math.pi / 2, 0, math.pi)) < .17: continue
            px, pz = at(C, C, 39, a); fire(g, px, fl + 1, pz); qx, qz = at(C, C, 39, a + .05); g.set(qx, fl + 1, qz, 'spruce_stairs[facing=north]')
        for i in range(260 >> k): px, pz = at(C, C, 38 + rng.random() * 5, rng.random() * TAU); g.a[px, fl + 1, pz] or g.set(px, fl + 1, pz, f'snow[layers={rng.integers(1, 5 - k // 2)}]')
    for t, (fl, r0, n) in enumerate(TIERS):
        for i in range(30):
            a = i * TAU / 30 + t * .05
            if bowl(a, .04) and min(abs(off(a, b)) for b in STEPS) > .3 and t < 2: px, pz = at(C, C, r0 + 2.5, a); fire(g, px, fl + 11, pz)
        for i in range(900): a = rng.random() * TAU; px, pz = at(C, C, r0 + .8 + rng.random() * 5, a); bowl(a, .03) and t < 2 and (g.a[px, fl + 11, pz] or g.set(px, fl + 11, pz, f'snow[layers={rng.integers(1, 5)}]'))
    for i in range(9):
        a = math.radians(300 + i * 34 + 20); px, pz = at(C, C, 44, a)
        if abs(off(a, math.radians(270))) > .4 and abs(off(a, math.pi)) > .2: fire(g, px, G + 1, pz)
    for i in range(1800): px, pz = at(C, C, 38 + rng.random() * 30, rng.random() * TAU); g.a[px, G + 1, pz] or (px > 58 and px < 90 and pz < 48) or bowl(math.atan2(pz - C, px - C)) and math.hypot(px - C, pz - C) > 47 or g.set(px, G, pz, 'snow_block')
    late(g, 'stoke_free')


@build('stoke_share', size=CITY, front='south', base=BASE)
def stoke_share(g):
    """An empty cage with a hook in it, and slates on every corner."""
    x, y, z = LAMP; ball(g, lambda X, Y, Z: (far(X, Y, Z) <= LR + .4) & (Y > NEST), 'air'); ball(g, lambda X, Y, Z: (Y == NEST) & (far(X, Y, Z) < LR + .3), mix(('palestone_brick', 4), ('embersteel_plate', 1), ('sun_tile', 1))); ball(g, lambda X, Y, Z: (Y < NEST) & (far(X, Y, Z) <= LR + .3), 'soot_brick'); pol(g, x, z, 41, 44.5, NEST + 1, NEST + 1, 'iron_bars', lambda d, a, Y: (d > 43.4) & (abs(off(a, math.pi)) > .1))
    m = mix(('brass_plate', 5), ('waxed_cut_copper', 2)); Y0 = y + 26; g.box(x - 3, Y0 + 12, z - 3, x + 3, y + CROWN - 3, z + 3, m); g.where(x - 26, Y0 - 24, z - 3, x + 26, Y0 + 20, z + 3, lambda X, Y, Z: ((d := np.hypot(X - x, Y - Y0)) >= 14) & (d <= 21) & ~((X < x - 3) & (Y > Y0)), m); g.where(x - 24, Y0, z - 3, x - 10, Y0 + 14, z + 3, lambda X, Y, Z: np.hypot(X - x + 17.5, Z - z) <= 3.6 - (Y - Y0) * .26, m)
    g.cyl(x, NEST + 1, z, 11, 2, 'lampwood_planks', t=2); g.cyl(x, NEST + 1, z, 9, 1, mix(('orange_wool', 3), ('white_wool', 3), ('hay_block', 2)))   # the nest they are building, in case it stays the night
    pol(g, C, C, 0, 4.4, G + 1, G + 14, 'air')
    for k, fl in enumerate(STREET + [G]):
        for i in range(10):
            a = (i + .25) * TAU / 10
            if min(abs(off(a, s)) for s in (*STAIRS, math.radians(285))) < .24 or k == 6 and abs(off(a, math.radians(270))) < .5: continue
            px, pz = at(C, C, 39 if k < 6 else 44, a); g.box(px, fl + 1, pz, px, fl + 1, pz, 'spruce_fence'); g.box(px, fl + 2, pz, px, fl + 3, pz, 'shift_slate')
            if i % 2 or k == 6: qx, qz = at(C, C, 39 if k < 6 else 44, a + .12); g.set(qx, fl + 1, qz, 'soot_brick'); g.set(qx, fl + 2, qz, 'magma_block'); g.set(qx, fl + 3, qz, 'campfire[lit=true]')
    for i in range(6):   # the shift boilers on the rim
        a = math.radians(322 + i * 38); px, pz = at(C, C, 45, a)
        if abs(off(a, math.pi)) < .25 or abs(off(a, math.radians(270))) < .5: continue
        g.cyl(px, G + 1, pz, 2, 5, 'riveted_pipe[axis=y]'); g.cyl(px, G + 3, pz, 2.4, 1, 'warm_window'); g.cone(px, G + 6, pz, 2, 3, 'cut_copper'); g.set(px, G + 9, pz, 'campfire[lit=true]')
    for i in range(48):   # everybody hung up a lamp of their own where the big one was
        a = (i * 5 % 12 + .5) * TAU / 12; h = -30 + 84 * i / 48; px, pz = at(x, z, min(round_(h), round_(h + 9)) - 3, a); X, Z = at(x, z, round_(h + 9) + 2, a); g.line((px, round(y + h) + 9, pz), (X, round(y + h) + 9, Z), 'embersteel_plate'); g.sphere(px, round(y + h), pz, 2.3, 'warm_window'); g.set(px, round(y + h), pz, 'lamp_core'); g.box(px, round(y + h) + 3, pz, px, round(y + h) + 8, pz, 'chain')
    late(g, 'stoke_share')


# --- the temple: a white egg on a chain -------------------------------------------------------------------------------
def temple(g):
    c, fl, cy, a, b = 48, 42, 56, 40, 34
    q = lambda X, Y, Z, k=0.: np.sqrt(((X - c) ** 2 + (Z - c) ** 2) / (a - k) ** 2 + ((Y - cy) / (b - k)) ** 2)
    g.where(c - a, cy - b, c - a, c + a, cy + b, c + a, lambda X, Y, Z: q(X, Y, Z) <= 1, mix(('palestone', 5), ('palestone_brick', 2))); g.where(c - a, fl + 1, c - a, c + a, cy + b, c + a, lambda X, Y, Z: q(X, Y, Z, 2.2) <= 1, 'air')
    for r0, r1, m in ((0, 9, 'sun_tile'), (9, 10, 'embersteel_plate'), (10, 18, 'sun_tile'), (18, 19, 'embersteel_plate'), (19, 27, 'sun_tile'), (27, 28, 'embersteel_plate'), (28, 36, 'palestone_brick')): pol(g, c, c, r0, r1, fl, fl, m)
    pol(g, c, c, 0, 3, fl, fl, 'warm_window')
    # shutters: tall slits of light all around, ribs between them
    g.where(c - a, fl + 5, c - a, c + a, fl + 24, c + a, lambda X, Y, Z: (q(X, Y, Z) <= 1) & (q(X, Y, Z, 2.2) > 1) & (abs(off(np.arctan2(Z - c, X - c) * 16, 0)) < .8), 'slag_glass')
    g.where(c - a - 1, cy - b, c - a - 1, c + a + 1, cy + b, c + a + 1, lambda X, Y, Z: (q(X, Y, Z) > 1) & (q(X, Y, Z, -1.4) <= 1) & (abs(off(np.arctan2(Z - c, X - c) * 8, math.pi)) < .3), 'embersteel_plate')
    g.ring(c, cy, c, 41, 'embersteel_plate', t=2)
    for i in range(8):
        an = (i + .5) * TAU / 8; x, z = at(c, c, 31, an); g.cyl(x, fl + 1, z, 1.6, 17, 'palestone'); g.cyl(x, fl + 1, z, 2.4, 1, 'palestone_brick'); g.cyl(x, fl + 17, z, 2.4, 1, 'embersteel_plate'); x, z = at(c, c, 29, an); g.set(x, fl + 2, z, 'heat_socket'); g.set(x, fl + 1, z, 'palestone_brick'); g.set(x, fl + 6, z, 'stoke_lantern')
    # her window: what she could see against the light, drawn line by line
    z = c + 35; cx, cyw = c, fl + 16
    g.where(c - 14, cyw - 14, z - 4, c + 14, cyw + 14, z + 3, lambda X, Y, Z: np.hypot(X - cx, Y - cyw) <= 13.4, 'air'); g.where(c - 15, cyw - 15, z - 1, c + 15, cyw + 15, z, lambda X, Y, Z: ((d := np.hypot(X - cx, Y - cyw)) > 12.4) & (d <= 14.4), 'embersteel_plate'); g.where(c - 13, cyw - 13, z, c + 13, cyw + 13, z, lambda X, Y, Z: np.hypot(X - cx, Y - cyw) <= 12.6, 'sunkeeper_glass')
    e = lambda X, Y, x0, y0, rx, ry: ((X - cx - x0) / rx) ** 2 + ((Y - cyw - y0) / ry) ** 2 <= 1
    bird_ = lambda X, Y, Z: (e(X, Y, -1, -3, 8.4, 6.4) & ~e(X, Y, 2.5, 1, 3.2, 2.2)) | e(X, Y, 4.5, 3, 3.6, 3.2) | e(X, Y, 1, 5, 3, 1.4) | ((abs(X - cx - 8.4) <= 1) & (abs(Y - cyw - 1.5) <= .8)) | ((abs(Y - cyw + 9.5) <= .8) & (X > cx - 5) & (X < cx + 7)) | ((abs(X - cx - 6 - (Y - cyw + 6) * .4) <= 1) & (Y < cyw - 3) & (Y > cyw - 10))
    g.where(c - 13, cyw - 13, z - 1, c + 13, cyw + 13, z - 1, bird_, 'dark_oak_log'); g.set(cx + 5, cyw + 4, z - 1, 'sunkeeper_glass')
    # her corner: a chair, a cot, a kettle, two hundred and fifty years of knitting
    g.box(c - 5, fl + 1, c + 30, c + 5, fl + 1, c + 33, 'palestone_brick'); g.box(c - 4, fl + 1, c + 29, c + 4, fl + 1, c + 29, 'palestone_brick_slab'); g.set(c - 3, fl + 2, c + 32, 'spruce_stairs[facing=south]'); g.set(c + 3, fl + 2, c + 32, 'barrel[facing=up]'); g.set(c + 3, fl + 3, c + 32, 'lantern'); g.box(c, fl + 2, c + 32, c + 1, fl + 2, c + 32, 'white_wool'); g.set(c - 5, fl + 2, c + 32, 'orange_wool'); g.set(c - 5, fl + 3, c + 32, 'red_carpet')
    # the drum: the other end of the chain that holds the Lamp
    g.where(c - 11, fl + 30, c - 5, c + 11, fl + 42, c + 5, lambda X, Y, Z: np.hypot(Y - fl - 35, Z - c) <= 4.4, 'embersteel_plate'); g.where(c - 8, fl + 28, c - 7, c + 8, fl + 42, c + 7, lambda X, Y, Z: (np.hypot(Y - fl - 35, Z - c) <= 5.6) & (abs(X - c) % 3 < 2), 'cut_copper'); g.line((c, fl + 36, c - 5), (c, fl + 40, 4), 'embersteel_plate', 1)
    chain(g, c, 90, 115, c, 'embersteel_plate', 2); [chain(g, c + i, 86, 115, c + j, 'embersteel_plate') for i, j in ((-14, 0), (14, 0), (0, -14), (0, 14))]
    # what hangs over a cradle, and what is left lying around one
    y = fl + 24; g.ring(c, y, c, 17, 'brass_plate', t=1); g.ring(c, y + 1, c, 8, 'brass_plate', t=1)
    for i in range(6): p, q = at(c, c, 17, i * TAU / 6); g.line((p, y, q), (c, y + 5, c), 'brass_plate')
    for i in range(12):
        x, z = at(c, c, 17 if i % 3 else 8, (i + .3) * TAU / 12); n = 3 + i % 3 * 2; v = y - n - 2; g.box(x, v, z, x, y, z, 'chain'); k = i % 4
        if k == 0: g.sphere(x, v, z, 2, 'lamp_core')
        elif k == 1: g.sphere(x, v, z, 2.3, 'palestone'); g.sphere(x + 1, v + 1, z, 1.7, 'air'); g.set(x, v + 2, z, 'chain')
        elif k == 2: g.box(x - 2, v, z, x + 2, v, z, 'brass_plate'); g.box(x, v - 2, z, x, v + 2, z, 'brass_plate'); g.box(x, v, z - 2, x, v, z + 2, 'brass_plate'); g.box(x - 1, v - 1, z, x + 1, v + 1, z, 'brass_plate')
        else: g.box(x - 1, v - 1, z, x + 2, v, z, 'light_blue_wool'); g.box(x, v + 1, z - 2, x + 1, v + 1, z + 2, 'blue_wool'); g.set(x + 3, v, z, 'orange_wool')
    for i, m in enumerate(('red_wool', 'yellow_wool', 'light_blue_wool', 'orange_wool', 'lime_wool')):
        x, z = at(c, c, 33, math.radians((150, 180, 210, 330, 0)[i])); g.box(x - 1, fl + 1, z - 1, x, fl + 2, z, m); g.box(x + 1, fl + 1, z, x + 2, fl + 2, z + 1, ('white_wool', 'orange_wool', 'red_wool', 'lime_wool', 'yellow_wool')[i]); g.box(x, fl + 3, z, x + 1, fl + 4, z + 1, ('light_blue_wool', 'red_wool', 'yellow_wool', 'white_wool', 'orange_wool')[i])
    # the way up: a stair tower and the seventh lift, on a paved court
    g.cyl(c, 0, c, 30, 1, mix(('palestone_brick', 4), ('soot_brick', 1))); g.box(c - 5, 0, 0, c + 5, 0, 26, 'palestone_brick'); g.cyl(c, 0, c, 6, 1, 'warm_window'); g.cyl(c, 1, c, 60, 12, None)
    for i in range(10): x, z = at(c, c, 26, i * TAU / 10); g.box(x, 1, z, x, 4 + i % 3, z, 'palestone_brick'); g.set(x, 5 + i % 3, z, 'stoke_lantern')
    stair_tower(g, c, 8, 0, 3, math.pi / 2, m='palestone_brick', rib='palestone_brick', doors=(0, 3)); g.box(c - 1, 1, 13, c + 1, 3, 17, 'air')
    g.box(c - 2, fl, 13, c + 2, fl, 18, 'palestone_brick'); g.box(c - 2, fl + 1, 12, c + 2, fl + 5, 20, 'air'); g.box(c - 3, fl, 12, c - 3, fl + 5, 14, 'palestone_brick'); g.box(c + 3, fl, 12, c + 3, fl + 5, 14, 'palestone_brick'); g.box(c - 3, fl + 6, 12, c + 3, fl + 6, 16, 'palestone_brick')
    for y in (0, fl): g.set(c + 5, y, 19, 'palestone_brick'); g.set(c + 5, y + 1, 19, 'embersteel_plate'); g.set(c + 5, y + 2, 19, 'lift_down'); g.set(c + 5, y + 3, 19, 'lift_up'); g.set(c + 5, y + 4, 19, 'stoke_lantern')
    for x in (c - 9, c + 9): g.box(x, 0, 18, x, cy - b + 6, 18, 'iron_bars')
    g.mark('boss:sunkeeper', c, fl + 1, c + 10); g.mark('rematch:sunkeeper', c - 12, fl + 1, c + 24); g.mark('point:cradle', c, fl + 2, c + 31); g.mark('chest:temple', c + 14, fl + 1, c + 29); g.mark('chest:temple', c - 14, fl + 1, c + 29); g.mark('point:temple_court', c, 1, 20); g.mark('item:coat_button', c - 18, fl + 1, c + 18); g.mark('sign:SEVENTH LIFT. Night nurse only. Knock.', c + 3, 1, 21); g.mark('sign:A picture of a bird, asleep. The glass behind it moves, very slightly, in and out.', c + 6, fl + 1, c + 27)
    for i in range(12): x, z = at(c, c, 33, (i + .5) * TAU / 12); g.light(x, fl + 9, z, 13)


# --- the royal mines --------------------------------------------------------------------------------------------------
def mines(g):
    c, gy, fl = 50, 46, 4; hz = 60; rng = g.rng
    # pump hall
    pol(g, c, hz, 0, 36, 0, 30, ROCK); g.dome(c, fl, hz, 30, ROCK, t=1, h=24); pol(g, c, hz, 0, 30, fl + 1, fl + 11, 'air'); pol(g, c, hz, 0, 30, 1, fl - 1, 'lava'); pol(g, c, hz, 0, 31, fl, fl, mix(('embersteel_grate', 5), ('embersteel_plate', 2))); pol(g, c, hz, 0, 31, fl, fl, 'embersteel_plate', lambda d, a, Y: (d % 9 < 1.1) | (abs(off(a * 8, 0)) < .5))
    for i in range(12): a = (i + .5) * TAU / 12; x, z = at(c, hz, 30, a); g.box(x - 1, fl, z - 1, x + 1, fl + 12, z + 1, 'embersteel_plate'); x, z = at(c, hz, 28, a); g.set(x, fl + 6, z, 'stoke_lantern')
    g.cyl(c, fl + 1, hz, 4, 9, 'riveted_pipe[axis=y]'); g.cyl(c, fl + 3, hz, 4.5, 1, 'embersteel_plate'); g.cyl(c, fl + 8, hz, 4.5, 1, 'embersteel_plate'); g.ring(c, fl + 5, hz, 4.4, 'warm_window', t=1); g.cone(c, fl + 10, hz, 4, 5, 'cut_copper', r2=1); g.cyl(c, fl + 14, hz, 1, 12, 'riveted_pipe[axis=y]')
    for i in range(4):
        a = i * TAU / 4 + TAU / 8; x, z = at(c, hz, 28, a); g.set(x, fl + 1, z, 'embersteel_plate'); g.set(x, fl + 2, z, 'heat_socket'); g.box(x, fl + 3, z, x, fl + 11, z, 'riveted_pipe[axis=y]'); g.set(x, fl + 12, z, 'packed_ice'); x2, z2 = at(c, hz, 25, a); g.mark(f'point:cold_valve_{i + 1}', x2, fl + 1, z2)
    # winding stair, entry tunnel, the drift where Old Grist works
    g.box(c - 24, 32, 22, c + 24, 43, 56, ROCK); g.box(c - 22, 33, 24, c + 22, 40, 54, 'air'); g.box(c - 22, 32, 24, c + 22, 32, 54, mix(('slagstone', 4), ('gravel', 2), ('ash', 2)))
    for x in range(c - 20, c + 21, 8):
        for z in (26, 52): g.box(x, 33, z, x, 40, z, 'dark_oak_log'); g.set(x, 37, z + (1 if z < 40 else -1), 'stoke_lantern')
        g.box(x, 40, 26, x, 40, 52, 'dark_oak_log[axis=z]')
    for z, s in ((32, 1), (46, 1)): g.box(c - 20, 33, z, c + 20, 33, z, 'rail[shape=east_west]')
    for i in range(70): x, y, z = c + rng.integers(-22, 23), 33 + rng.integers(0, 7), 23 if i % 2 else 55; g.set(x, y, z, 'embersteel_ore' if i % 3 else 'coal_ore')
    # the face they were cutting on Monday, and what they had for lunch
    g.line((c - 22, 36, 39), (c - 15, 36, 39), 'riveted_pipe[axis=x]', 2.4); g.line((c - 22, 36, 39), (c - 21, 36, 39), 'brass_plate', 3.4); g.line((c - 15, 36, 39), (c - 13, 36, 39), 'embersteel_plate', 1.4); g.box(c - 20, 33, 37, c - 16, 33, 41, 'embersteel_grate'); g.set(c - 17, 39, 39, 'stoke_lantern')
    for x, z, r in ((c - 19, 27, 3), (c + 19, 27, 3.4), (c - 19, 51, 2.6), (c + 6, 53, 2), (c - 7, 25, 2)): g.sphere(x, 33, z, r, mix(('slagstone', 3), ('gravel', 2), ('embersteel_ore', 1), ('coal_ore', 1)), squash=.7)
    for x, z, m in ((c - 11, 32, 'coal_block'), (c - 8, 32, 'embersteel_ore'), (c + 12, 46, 'coal_block')): g.box(x, 33, z - 1, x + 1, 34, z + 1, 'embersteel_plate'); g.box(x, 34, z, x + 1, 34, z, m)
    g.box(c + 11, 33, 27, c + 16, 33, 28, 'spruce_slab[type=top]'); g.box(c + 11, 33, 26, c + 16, 33, 26, 'spruce_stairs[facing=north]'); g.box(c + 11, 33, 29, c + 16, 33, 29, 'spruce_stairs[facing=south]'); [g.set(c + 11 + i, 34, 27 + i % 2, ('candle[candles=1]', 'flower_pot', 'decorated_pot', 'candle[candles=3]', 'flower_pot', 'stoke_lantern')[i]) for i in range(6)]; g.mark('sign:Nine mugs. Eight have been washed.', c + 13, 33, 30)
    for x in range(c - 4, c + 5, 2): g.box(x, 33, 54, x, 34, 54, 'soot_brick'); g.set(x, 35, 54, ('stoke_lantern', 'chain', 'embersteel_plate')[(x - c) % 3])
    g.crates(c + 18, 33, 38, 6, m='barrel'); g.mark('boss:old_grist', c, 33, 40); g.mark('rematch:old_grist', c - 18, 33, 50); g.mark('chest:mines', c + 20, 33, 51)
    g.cyl(c, gy, 14, 14, 1, mix(('ash', 3), ('slagstone', 3), ('soot_brick', 2))); g.box(c - 2, gy, 19, c + 2, gy, 34, 'soot_brick')
    pol(g, c, 14, 0, 7.6, 2, gy - 1, ROCK); g.box(c - 3, 32, 18, c + 3, 38, 25, ROCK); g.box(c - 3, 2, 18, c + 3, 11, 34, ROCK); stair_tower(g, c, 14, fl, 3, math.pi / 2, doors=(0, 2, 3)); g.box(c - 2, 32, 19, c + 2, 32, 25, 'embersteel_plate'); g.box(c - 2, 33, 19, c + 2, 37, 25, 'air')
    g.box(c - 2, fl, 19, c + 2, fl, 34, 'embersteel_plate'); g.box(c - 2, fl + 1, 19, c + 2, fl + 6, 36, 'air'); g.set(c - 2, fl + 5, 24, 'stoke_lantern'); g.set(c + 2, fl + 5, 30, 'stoke_lantern')
    g.cyl(c, gy, hz, 8, 1, 'embersteel_grate'); g.ring(c, gy + 1, hz, 8, 'iron_bars', t=1); g.cyl(c, 30, hz, 2, 16, 'riveted_pipe[axis=y]'); g.cyl(c, gy + 1, hz, 3, 10, 'riveted_pipe[axis=y]'); g.cyl(c, gy + 11, hz, 3.6, 2, 'magma_block'); g.set(c, gy + 13, hz, 'campfire[lit=true,signal_fire=true]')
    g.mark('npc:lodd', c + 5, gy + 1, 26); g.mark('npc:calf', c - 6, gy + 1, 24); fire(g, c - 9, gy + 1, 22); g.mark('boss:molten_behemoth', c, fl + 1, hz - 13); g.mark('point:pump_nest', c, fl + 1, hz - 13); g.mark('rematch:molten_behemoth', c - 20, fl + 1, hz + 14); g.mark('chest:mines', c + 3, fl + 1, hz + 27); g.mark('sign:SHIFT 9 IN. SHIFT 9 OUT: ______', c + 3, gy + 1, 21); g.mark('chest:mines', c - 4, gy + 1, 30); g.mark('item:coat_button', c - 20, fl + 1, hz + 10); g.mark('item:coat_button', c - 18, 33, 44); g.mark('item:coat_button', c + 9, gy + 1, 20)


# --- the forbidden archives -------------------------------------------------------------------------------------------
def archives(g):
    c, gy, fl = 32, 46, 4; rng = g.rng
    pol(g, c, c, 0, 27, 0, gy - 1, ROCK); pol(g, c, c, 0, 22.3, fl + 1, gy + 1, 'air'); pol(g, c, c, 0, 23, fl, fl, 'dark_oak_planks'); pol(g, c, c, 22.3, 24.3, fl + 1, gy - 1, mix(('bookshelf', 8), ('chiseled_bookshelf', 1), ('barrel', 1)))
    pol(g, c, c, 22.3, 24.3, fl + 1, gy, 'dark_oak_log', lambda d, a, Y: (abs(off(a * 12, 0)) < .75) | (Y % 7 == 3)); pol(g, c, c, 22.3, 23.2, fl + 1, gy - 1, 'warm_window', lambda d, a, Y: (abs(off(a * 12, math.pi)) < .4) & (Y % 7 == 0))
    for r, m in ((21, 'red_carpet'), (12, 'orange_carpet')): g.ring(c, fl + 1, c, r, m, t=1)
    pol(g, c, c, 0, 5, fl, fl, 'palestone'); pol(g, c, c, 3, 4, fl, fl, 'soot_brick'); g.line((c, fl, c - 4), (c + 1, fl, c + 4), 'soot_brick')
    # a gallery that winds down the wall, twice around
    helix(g, c, c, 17.4, 22.3, fl, 21, 2, math.pi, 'spruce'); rail_r = 17
    for n in range(2):
        for h in range(43):
            y = fl + n * 21 + h // 2; pol(g, c, c, rail_r, rail_r + .9, y + 1, y + 1, 'spruce_fence', lambda d, a, Y, h=h: (np.rint(np.clip((((a - math.pi) / TAU) % 1 - .07) / .93, 0, 1) * 42) == h) & ((((a - math.pi) / TAU) % 1 > .05) | (n == 1)))
    for i, y in enumerate((16, 24, 30, 36)): x, z = at(c, c, 7, i * 1.7); g.box(x, y + 1, z, x, gy, z, 'chain'); g.cyl(x, y, z, 1.4, 1, 'embersteel_plate'); g.set(x, y - 1, z, 'stoke_lantern')
    # the sealed reading room behind the desk
    g.box(c + 14, fl, c - 7, c + 31, fl + 9, c + 7, SOOTY); g.box(c + 18, fl + 1, c - 5, c + 29, fl + 7, c + 5, 'air'); g.box(c + 18, fl, c - 5, c + 29, fl, c + 5, 'palestone_brick'); g.box(c + 14, fl + 1, c - 1, c + 18, fl + 3, c + 1, 'air')
    g.box(c + 29, fl + 2, c - 4, c + 29, fl + 5, c + 4, mix(('blue_terracotta', 2), ('chiseled_bookshelf', 1))); g.box(c + 25, fl + 1, c - 3, c + 26, fl + 1, c + 3, 'dark_oak_planks'); [g.set(c + 25, fl + 2, z, 'lantern') for z in (c - 3, c + 3)]; g.set(c + 22, fl + 6, c, 'stoke_lantern'); g.set(c + 27, fl + 6, c - 4, 'stoke_lantern')
    g.mark('item:heartbeat_charts', c + 24, fl + 1, c); g.mark('point:charts_desk', c + 22, fl + 1, c); g.mark('item:kings_order', c + 24, fl + 1, c - 3); g.mark('item:lift_diagram', c + 24, fl + 1, c + 3); g.mark('chest:archive', c + 20, fl + 1, c + 4); g.mark('chest:archive', c + 20, fl + 1, c - 4)
    # rotunda and the tree that grew over it
    g.cyl(c, gy, c, 27, 1, mix(('pale_moss', 3), ('palestone_brick', 2))); pol(g, c, c, 0, 17, gy, gy, 'air'); pol(g, c, c, 16, 17.2, gy, gy, 'palestone_brick'); pol(g, c, c, 16, 17.2, gy + 1, gy + 1, 'palestone_brick_wall'); g.dome(c, gy + 1, c, 25, PALEW, t=2, h=17, inside=None); pol(g, c, c, 0, 25, gy + 1, gy + 15, 'air', lambda d, a, Y: (abs(off(a, math.pi)) < .16) & (Y < gy + 7) & (d > 17.5)); pol(g, c, c, 22, 26, gy + 2, gy + 9, 'air', lambda d, a, Y: (abs(off(a * 7, 0)) < .9) & (abs(off(a, math.pi)) > .3))
    pol(g, c, c, 17.4, 22.3, gy, gy, 'air', lambda d, a, Y: (((a - math.pi) / TAU) % 1 > .62) & (((a - math.pi) / TAU) % 1 < .96)); g.box(c - 23, gy, c - 2, c - 17, gy, c + 1, 'palestone_brick')
    for i in range(30): x, z = at(c, c, 25.6, math.pi + (rng.random() - .5) * .5); g.box(x, gy + 6 - rng.integers(1, 4), z, x, gy + 7, z, 'hanging_roots') if i % 2 else None
    for s in (-1, 1): g.set(c - 24, gy + 1, c + 5 * s, 'palestone_brick'); g.set(c - 24, gy + 2, c + 5 * s, 'stoke_lantern')
    g.mark('boss:the_index', c + 4, fl + 1, c); g.mark('rematch:the_index', c, fl + 1, c + 14); g.mark('sign:NO FLAMES. NO FOOD. NO HUMMING.', c - 21, gy + 1, c + 1); g.mark('mob:snuffer', c - 8, fl + 1, c + 6); g.mark('item:coat_button', c + 27, fl + 1, c + 2); g.mark('item:coat_button', c, fl + 1, c - 14)


# --- the King's Stair -------------------------------------------------------------------------------------------------
def stair_(g):
    c, top = 32, 68; ICE = mix(('packed_ice', 4), ('rime_ice', 2), ('snow_block', 3)); WALL = mix(('palestone_brick', 5), ('packed_ice', 2), ('light_gray_concrete', 1), ('stone_bricks', 2)); rng = g.rng
    f = lambda Z: np.clip(136 - Z, 0, 68)   # the height of the flight at each z
    g.where(c - 7, 0, 58, c + 7, top, 137, lambda X, Y, Z: (Y <= f(Z)) & ~((abs((Z - 62) % 14 - 7) < 4.6) & (Y < f(Z) - 5 - ((Z - 62) % 14 - 7) ** 2 * .22) & (Y > 0)), WALL)
    for z in range(68, 137): y = 136 - z; g.box(c - 5, y, z, c + 5, y, z, 'palestone_brick_stairs[facing=north]'); g.box(c - 5, y + 1, z, c + 5, y + 7, z, 'air')
    for z in range(68, 137, 2): y = 136 - z; [g.box(c + s * 7, y, z, c + s * 7, y + 2, z + 1, WALL) for s in (-1, 1)]; [g.box(c + s * 6, y, z, c + s * 6, y + 1, z + 1, WALL) for s in (-1, 1)]
    for z in range(72, 134, 10): [(g.box(c + s * 7, 136 - z, z, c + s * 7, 140 - z, z, 'palestone_brick'), g.set(c + s * 7, 141 - z, z, 'soul_lantern')) for s in (-1, 1)]
    g.box(c - 8, 0, 134, c + 8, 0, 140, 'palestone_brick'); g.mark('point:stair_foot', c, 1, 138); g.mark("sign:FOUR HUNDRED STEPS. SHUT IT AFTER YOU.", c + 5, 1, 138)
    # halfway: the royal armory in a frozen tower
    ay, az = 36, 100; g.box(c + 6, ay, az - 1, c + 14, ay, az + 1, 'palestone_brick'); g.box(c + 6, ay + 1, az - 1, c + 12, ay + 6, az + 1, 'air'); g.tube(c + 20, 0, az, 11, 56, WALL, t=2, inside=None); g.cyl(c + 20, 1, az, 9, ay - 1, ICE); g.cyl(c + 20, ay, az, 9, 1, 'dark_oak_planks'); g.cyl(c + 20, ay + 1, az, 9, 12, 'air'); g.cyl(c + 20, ay + 13, az, 9, 1, 'dark_oak_planks'); g.spire(c + 20, 56, az, 11, 20, 'palestone_brick'); g.box(c + 8, ay + 1, az - 1, c + 12, ay + 4, az, 'air')
    for i in range(7): a = (i - 3) * .7; x, z = at(c + 20, az, 7.5, a); g.set(x, ay + 1, z, 'spruce_fence'); g.set(x, ay + 2, z, ('embersteel_plate', 'iron_bars', 'rime_ice')[i % 3]); g.set(x, ay + 3, z, 'iron_bars')
    for i in range(12):
        if i in (5, 6, 7): continue
        x, z = at(c + 20, az, 8.6, i * TAU / 12); g.box(x, ay + 1, z, x, ay + 9, z, 'palestone_brick'); x, z = at(c + 20, az, 8, (i + .5) * TAU / 12); g.set(x, ay + 5, z, 'soul_lantern'); g.box(x, ay + 7, z, x, ay + 9, z, ('red_wool', 'blue_wool')[i % 2])
    for x, z in ((c + 17, az + 2), (c + 23, az - 3), (c + 15, az - 4)): g.box(x, ay + 1, z, x, ay + 2, z, 'packed_ice'); g.set(x, ay + 3, z, 'carved_pumpkin[facing=west]') if x == c + 23 else g.set(x, ay + 3, z, 'embersteel_plate'); g.set(x, ay + 4, z, 'rime_ice')
    g.box(c + 19, ay + 1, az - 7, c + 21, ay + 1, az - 7, 'anvil[facing=west]'); g.cyl(c + 20, ay, az, 5, 1, 'oster_tiles'); g.cyl(c + 20, ay, az, 3, 1, 'palestone')
    g.cyl(c + 20, ay + 1, az, 1.5, 1, 'packed_ice'); g.set(c + 20, ay + 9, az, 'stoke_lantern'); g.set(c + 20, ay + 10, az, 'chain'); g.box(c + 20, ay + 11, az, c + 20, ay + 12, az, 'chain'); g.mark('chest:armoury', c + 24, ay + 1, az); g.mark('chest:cold', c + 20, ay + 1, az + 6); g.mark('mob:rime_crab', c + 18, ay + 1, az - 5); g.mark("sign:Rack 9. The ice has the shape of a sword as tall as a door.", c + 25, ay + 1, az + 3)
    # the Shut Hall
    g.hollow(c - 26, top, 1, c + 26, top + 24, 66, WALL, floor=None); g.box(c - 24, top, 3, c + 24, top, 64, mix(('rime_ice', 3), ('packed_ice', 4), ('palestone', 2))); g.box(c - 3, top, 3, c + 3, top, 67, mix(('blue_ice', 2), ('palestone_brick', 3)))
    for z in range(10, 64, 9):
        for s in (-1, 1): x = c + 18 * s; g.box(x - 1, top + 1, z - 1, x + 1, top + 20, z + 1, 'palestone_brick'); g.box(x - 1, top + 1, z - 1, x + 1, top + 2, z + 1, ICE); g.line((x, top + 20, z), (c + 6 * s, top + 23, z), 'palestone_brick', 1); g.box(c + 26 * s, top + 6, z + 3, c + 26 * s, top + 16, z + 5, 'light_blue_stained_glass')
        for s in (-1, 1): x = c + 14 * s; g.set(x, top + 1, z + 4, 'soot_brick'); g.set(x, top + 2, z + 4, 'heat_socket')
    for z in range(16, 56, 6):   # the court, still standing where he sent them back from
        for s in (-1, 1): x = c + 8 * s; g.set(x, top + 1, z, 'blue_ice'); g.set(x, top + 2, z, ('blue_wool', 'red_wool', 'gray_wool', 'green_wool')[z // 6 % 4]); g.set(x, top + 3, z, 'packed_ice'); g.set(x, top + 4, z, 'ice') if z % 4 else None
    g.box(c + 8, top + 1, 40, c + 8, top + 5, 40, 'spruce_fence'); g.box(c + 9, top + 4, 40, c + 10, top + 5, 40, 'red_wool'); g.mark("sign:A survey flag, frozen stiff. It says II.", c + 10, top + 1, 41)
    g.box(c - 5, top + 1, 66, c + 5, top + 9, 67, 'air'); g.box(c - 5, top, 66, c + 5, top, 68, 'palestone_brick'); g.arch(c, top + 1, 66, 9, 9, 'palestone_brick', 'south')
    # the door, and what is behind it
    g.box(c - 5, top + 1, 1, c + 5, top + 12, 2, 'palestone_brick'); g.box(c - 4, top + 1, 1, c + 4, top + 10, 2, 'shut_door'); g.box(c - 3, top + 1, 0, c + 3, top + 9, 0, 'sunkeeper_glass'); g.box(c - 6, top + 1, 3, c - 5, top + 12, 4, 'palestone_brick'); g.box(c + 5, top + 1, 3, c + 6, top + 12, 4, 'palestone_brick'); g.box(c - 2, top, 0, c + 2, top, 2, 'snow_block')
    for x in range(c - 20, c + 21, 10):
        for z in (14, 32, 50): g.box(x, top + 20, z, x, top + 23, z, 'chain'); g.set(x, top + 19, z, 'soul_lantern'); g.light(x, top + 10, z, 9)
    for i in range(120): x, z, h = rng.integers(c - 24, c + 25), rng.integers(4, 64), rng.integers(1, 5); g.box(x, top + 23 - h, z, x, top + 23, z, 'packed_ice') if g.free(x, top + 22, z) else None
    g.where(c - 32, 0, 0, c + 32, top - 1, 72, lambda X, Y, Z: (abs(X - c) < 24 + 6 * np.sin(Y * .23) * (Y < top - 6) + (Y > top - 8) * 3) & (Z < 62 + 5 * np.sin(X * .3 + Y * .2)) & (Y > 0), ICE)
    g.mark('boss:king_upstairs', c, top + 1, 14); g.mark('rematch:king_upstairs', c - 20, top + 1, 8); g.mark('point:shut_door_p', c, top + 1, 9); g.mark('point:upstairs', c + 3, top + 1, 7); g.mark('point:stair_top', c, top + 1, 63); g.mark('chest:cold', c + 21, top + 1, 8); g.mark('item:coat_button', c + 21, top + 1, 30); g.mark('item:coat_button', c + 17, ay + 1, az + 4)


# --- the First Furnace ------------------------------------------------------------------------------------------------
def furnace(g):
    c, fl = 30, 2
    pol(g, c, c, 0, 26, 0, fl, SOOTY); g.dome(c, fl + 1, c, 23, mix(('soot_brick', 5), ('bricks', 2), ('slagstone', 1)), t=3, h=17); pol(g, c, c, 0, 20, fl, fl, mix(('soot_brick', 3), ('embersteel_plate', 1), ('coal_block', 1))); pol(g, c, c, 19, 20.2, fl, fl, 'palestone_brick')
    g.cone(c, fl + 14, c, 11, 82, ramp(16, 98, 'soot_brick', 'bricks', 'soot_brick', mix(('soot_brick', 4), ('packed_ice', 1))), r2=6, t=2); g.cyl(c, fl + 14, c, 8.6, 6, 'air')
    for y in (20, 38, 56, 74, 92): r = 11 - 5 * (y - 16) / 82; g.ring(c, y, c, r + 1, 'embersteel_plate', t=1)
    for i in range(8): x, z = at(c, c, 24, (i + .5) * TAU / 8); g.box(x - 1, fl + 1, z - 1, x + 1, fl + 9, z + 1, 'soot_brick'); g.set(x, fl + 10, z, 'cut_copper')
    g.box(c + 14, fl + 1, c - 2, c + 27, fl + 5, c + 2, 'air'); g.box(c + 21, fl, c - 3, c + 29, fl, c + 3, 'palestone_brick'); [g.box(c + 24, fl + 1, z, c + 24, fl + 7, z, 'palestone_brick') for z in (c - 3, c + 3)]; g.box(c + 24, fl + 6, c - 3, c + 24, fl + 7, c + 3, 'palestone_brick'); g.set(c + 25, fl + 5, c + 3, 'stoke_lantern'); g.set(c + 25, fl + 5, c - 3, 'stoke_lantern')
    for i, (deg, r, col) in enumerate(((120, 2, 'light_blue_terracotta'), (180, 3, 'yellow_terracotta'), (240, 4, 'red_terracotta'))):
        a = math.radians(deg); x, z = at(c, c, 17, a); g.cyl(x, fl + 1, z, r, 6, 'riveted_pipe[axis=y]'); g.cyl(x, fl + 7, z, r - 1, 2, 'cut_copper'); g.cyl(x, fl + 3, z, r + .4, 1, col); p = at(c, c, 17 - r - 1, a); g.set(p[0], fl + 1, p[1], 'embersteel_plate'); g.set(p[0], fl + 2, p[1], 'chamber_gauge'); g.set(p[0], fl + 3, p[1], col); m = at(c, c, 17 - r - 3, a); g.mark(f'point:chamber_{i + 1}', m[0], fl + 1, m[1])
        w = at(c, c, 10, a + .35); g.set(w[0], fl + 1, w[1], 'warm_stone_full')
    for i in range(6): x, z = at(c, c, 18, i * TAU / 6 + .5); g.light(x, fl + 6, z, 11)
    for a in (.7, -.7): x, z = at(c, c, 16, a); fire(g, x, fl + 1, z)
    g.crates(c + 27, fl + 1, c + 10, 6, m='barrel'); g.mark('boss:mother_soot', c, fl + 1, c); g.mark('rematch:mother_soot', c + 8, fl + 1, c + 13); g.mark('chest:furnace', c - 4, fl + 1, c + 17); g.mark('item:coat_button', c + 9, fl + 1, c - 12); g.mark('npc:egon', c + 27, fl + 1, c + 6); g.mark("sign:LIT IN THE FIRST WINTER. Blue: cool. Gold: steady. Red: hot. All three at once.", c + 26, fl + 1, c - 4)
    fire(g, c + 28, fl + 1, c + 8)


# --- the Tap ----------------------------------------------------------------------------------------------------------
def tap(g):
    c, fl = 26, 6; F = mix(('foreign_metal', 8), ('light_gray_concrete', 1))
    pol(g, c, c, 0, 25, 0, fl - 1, 'palestone'); pol(g, c, c, 0, 24, fl, fl, mix(('palestone', 4), ('light_gray_concrete_powder', 3), ('white_concrete_powder', 1))); pol(g, c, c, 0, 24, fl + 1, fl + 16, 'air')
    g.cyl(c, 0, c, 5, 112, F, t=2)
    for y in range(fl + 4, 112, 13): g.cyl(c, y, c, 6.4, 2, F, t=3); [g.set(*(lambda p: (p[0], y, p[1]))(at(c, c, 7, i * TAU / 8)), 'foreign_metal') for i in range(8)]
    g.cyl(c, fl + 1, c, 8, 3, F, t=4); g.box(c - 2, fl + 1, c + 8, c + 2, fl + 4, c + 9, 'foreign_metal'); g.set(c, fl + 3, c + 10, 'tap_spindle'); g.ring(c, fl + 3, c + 10, 2, 'iron_bars', t=1, axis='z'); g.set(c, fl + 3, c + 10, 'tap_spindle')
    for i in range(7):
        a = i * TAU / 7 + .4; x, z = at(c, c, 21, a); g.box(x - 1, fl + 1, z - 1, x + 1, fl + 5 + i * 2 % 7, z + 1, F); g.set(x, fl + 6 + i * 2 % 7, z, 'sea_lantern' if i % 2 else 'redstone_lamp'); x2, z2 = at(c, c, 13 + i % 3 * 2, a + .5); g.set(x2, fl + 4 + i % 4 * 2, z2, 'palestone'); g.set(x2 + 1, fl + 4 + i % 4 * 2, z2, 'palestone')
    pipe(g, (c + 6, fl + 2, c), (52, fl + 2, c), 2); pipe(g, (c + 6, fl + 2, c), (c + 6, fl + 9, c), 1); g.box(c + 21, fl + 1, c - 3, c + 22, fl + 5, c + 3, 'embersteel_plate'); g.set(c + 20, fl + 6, c, 'stoke_lantern')
    for i in range(5): x, z = at(c, c, 17, 1.2 + i * .15); g.light(x, fl + 4, z, 12)
    g.mark('boss:the_lodger', c, fl + 1, c - 15); g.mark('rematch:the_lodger', c - 14, fl + 1, c + 10); g.mark('chest:cold', c + 12, fl + 1, c - 14); g.mark('sign:DISTRICT FOUR · INTAKE', c + 3, fl + 1, c + 11); g.mark('point:foreign_pipe', c, fl + 1, c + 13); g.mark('item:coat_button', c + 14, fl + 1, c + 8)


# --- floors that change with every part of a fight --------------------------------------------------------------------
def hall_floor(g, stage):
    """The Shut Hall. The thaw comes up from below, one crack at a time."""
    c, y = 24, 68; g.box(0, y, 0, 48, y, 61, mix(('rime_ice', 3), ('packed_ice', 4), ('palestone', 2))); g.box(c - 3, y, 0, c + 3, y, 61, mix(('blue_ice', 2), ('palestone_brick', 3))); cr = lambda X, Z, w: abs(np.sin((X - c) * .16 + np.sin(Z * .22) * 1.3)) * 6 < w
    if stage > 1: g.where(0, y, 6, 48, y, 58, lambda X, Y, Z: cr(X, Z, 1.7), 'blue_ice'); g.where(0, y, 6, 48, y, 58, lambda X, Y, Z: cr(X, Z, .7), 'sun_tile_hot')
    if stage > 2: g.where(2, y, 6, 46, y, 58, lambda X, Y, Z: cr(X, Z, 1.4), 'sunstream'); [g.set(c + 11 * a, y, z, 'geyser') for a in (-1, 1) for z in (14, 30, 46)]
def temple_floor(g, stage):
    """Her floor. The rings of tiles open like a flower, from the outside in."""
    c, y = 36, 42
    for r0, r1, m in ((3, 9, 'sun_tile'), (9, 10, 'embersteel_plate'), (10, 18, 'sun_tile'), (18, 19, 'embersteel_plate'), (19, 27, 'sun_tile'), (27, 28, 'embersteel_plate')): pol(g, c, c, r0, r1, y, y, m)
    if stage > 1: pol(g, c, c, 20, 26, y, y, 'sunstream'); [g.box(p[0] - 1, y, p[1] - 1, p[0] + 1, y, p[1] + 1, 'palestone_brick') for p in (at(c, c, 23, i * TAU / 8) for i in range(8))]
    if stage > 2: pol(g, c, c, 11, 17, y, y, 'lamp_vein', lambda d, a, Y: abs(np.sin(a * 6 + d * .5)) < .35); [g.set(*(lambda p: (p[0], y, p[1]))(at(c, c, 14, (i + .5) * TAU / 6)), 'geyser') for i in range(6)]
@build('hall_1', size=(49, 69, 62), base=(24, 0, 117))
def hall_1(g): hall_floor(g, 1)
@build('hall_2', size=(49, 69, 62), base=(24, 0, 117))
def hall_2(g): hall_floor(g, 2)
@build('hall_3', size=(49, 69, 62), base=(24, 0, 117))
def hall_3(g): hall_floor(g, 3)
@build('temple_1', size=(73, 43, 73), base=(36, 0, 36))
def temple_1(g): temple_floor(g, 1)
@build('temple_2', size=(73, 43, 73), base=(36, 0, 36))
def temple_2(g): temple_floor(g, 2)
@build('temple_3', size=(73, 43, 73), base=(36, 0, 36))
def temple_3(g): temple_floor(g, 3)


def kiosk(g, x, y, z, name, says, dx=1):
    """A stop of the Kettle Line: a roof, a bench, a bell. dx: which side the bench is on."""
    g.box(x - 3, y, z - 3, x + 3, y, z + 3, 'palestone_brick'); g.box(x - 3, y + 1, z - 3, x + 3, y + 5, z + 3, 'air'); [g.box(x + p, y + 1, z + q, x + p, y + 4, z + q, 'embersteel_plate') for p in (-3, 3) for q in (-3, 3)]; g.gable(x - 4, y + 5, z - 4, x + 4, z + 4, 'cut_copper', 'z', 1); g.set(x, y + 4, z, 'stoke_lantern'); g.set(x, y + 5, z, 'chain')
    g.box(x + 2 * dx, y + 1, z - 2, x + 2 * dx, y + 1, z, 'spruce_slab[type=bottom]'); g.set(x + 2 * dx, y + 1, z + 2, 'embersteel_plate'); g.set(x + 2 * dx, y + 2, z + 2, 'ticket_bell'); g.mark(f'point:station_{name}', x, y + 1, z + 1); g.mark(f'sign:{says}', x - 2 * dx, y + 1, z + 2)


# --- the larger pictures ----------------------------------------------------------------------------------------------
def inner(g, f, size, base, *pos): t = Grid(size, base, seed=g.seed); f(t); g.paste(t, *pos); g.outside += t.outside
def smoke(g, x, y, z): g.set(x, y, z, 'soot_brick'); g.set(x, y + 1, z, 'campfire[lit=true,signal_fire=true]')
def stack(g, x, y, z, r, h, m, band='palestone_brick'):
    """A factory chimney: tapered, banded, smoking."""
    g.cone(x, y, z, r, h, m, r2=r * .62); [g.cyl(x, y + int(h * t), z, r * (1 - .38 * t) + 1, 2, band) for t in (.02, .33, .66, .93)]; g.cyl(x, y + h, z, r * .62 + 1, 1, band); g.cyl(x, y + h, z, 1, 1, 'soot_brick'); g.set(x, y + h + 1, z, 'campfire[lit=true,signal_fire=true]')
def hall(g, x0, y, z0, x1, z1, h, wall, roof, along, glass='warm_window', trim='embersteel_plate', floor='soot_brick', step=6):
    """A works hall: pillars, tall windows, steep roof, light inside."""
    g.box(x0, y, z0, x1, y, z1, floor); g.box(x0, y + 1, z0, x1, y + h, z1, 'air'); g.walls(x0, y + 1, z0, x1, y + h, z1, wall)
    for x in range(x0 + 3, x1 - 2, step):
        for z in (z0, z1): g.box(x, y + 3, z, x + 1, y + h - 3, z, glass); g.box(x - 2, y + 1, z + (1 if z == z1 else -1), x - 2, y + h - 1, z + (1 if z == z1 else -1), trim)
    for z in range(z0 + 3, z1 - 2, step):
        for x in (x0, x1): g.box(x, y + 3, z, x, y + h - 3, z + 1, glass); g.box(x + (1 if x == x1 else -1), y + 1, z - 2, x + (1 if x == x1 else -1), y + h - 1, z - 2, trim)
    g.gable(x0, y + h + 1, z0, x1, z1, roof, along, 1, wall=wall)
    for x in range(x0 + 4, x1 - 2, 8):
        for z in range(z0 + 4, z1 - 2, 8): g.box(x, y + h - 2, z, x, y + h, z, 'chain'); g.set(x, y + h - 3, z, 'stoke_lantern')


@build('royal_mines', size=(171, 156, 171), front='north', base=(85, 46, 85))
def royal_mines(g):
    c, gy, rng = 85, 46, g.rng; sx, sz = 85, 49; hz = 95
    d = lambda X, Z: np.hypot(X - c, Z - c) + 4 * g.noise(X, Z, 14, 2)
    g.where(0, gy, 0, 170, gy, 170, lambda X, Y, Z: d(X, Z) < 80, mix(('ash', 4), ('slagstone', 4), ('gravel', 2), ('scorched_slag', 1), ('coal_block', .3)))
    # heaps as high as houses, still warm inside
    for x, z, r, h in ((30, 122, 30, 46), (140, 132, 28, 38), (143, 38, 22, 27), (24, 52, 17, 19)):
        g.where(x - r - 4, gy + 1, z - r - 4, x + r + 4, gy + h, z + r + 4, lambda X, Y, Z: np.hypot(X - x, Z - z) + 2.6 * g.noise(X, Z, 7, 4) < r * (1 - ((Y - gy) / h) ** .82) + 1.5, ramp(gy, gy + h, 'slagstone', 'scorched_slag', 'slagstone', 'blackstone'))
        crack = lambda X, Y, Z: (abs(np.sin(np.arctan2(Z - z, X - x) * 2.5 + (Y - gy) * .11 + g.noise(X, Z, 9, 6))) < .07) & (np.hypot(X - x, Z - z) + 2.6 * g.noise(X, Z, 7, 4) < r * (1 - ((Y - gy) / h) ** .82) + 1.5); g.where(x - r - 4, gy + 1, z - r - 4, x + r + 4, gy + h, z + r + 4, crack, 'magma_block'); smoke(g, x, gy + h, z)
    # the headframe
    for a, b in ((-1, -1), (1, -1), (1, 1), (-1, 1)): g.line((sx + 15 * a, gy + 1, sz + 15 * b), (sx + 5 * a, gy + 76, sz + 5 * b), mix(('embersteel_plate', 5), ('cut_copper', 1)), 1.6); g.cyl(sx + 15 * a, gy, sz + 15 * b, 3, 3, 'palestone_brick')
    for k in range(6):
        y, y2 = 12 * k + 3, 12 * k + 15; p, q = 15 - y / 7.5, 15 - y2 / 7.5
        for (a, b), (e, f) in (((-1, -1), (1, -1)), ((1, -1), (1, 1)), ((1, 1), (-1, 1)), ((-1, 1), (-1, -1))): g.line((sx + a * q, gy + y2, sz + b * q), (sx + e * q, gy + y2, sz + f * q), 'embersteel_plate', .7); g.line((sx + a * p, gy + y, sz + b * p), (sx + e * q, gy + y2, sz + f * q), 'embersteel_plate'); g.line((sx + e * p, gy + y, sz + f * p), (sx + a * q, gy + y2, sz + b * q), 'embersteel_plate')
        for a, b in ((-1, -1), (1, 1)): g.set(sx + a * q, gy + y2 + 2, sz + b * q, 'stoke_lantern')
    top = gy + 76; g.box(sx - 9, top, sz - 9, sx + 9, top, sz + 9, 'embersteel_grate'); g.walls(sx - 9, top + 1, sz - 9, sx + 9, top + 1, sz + 9, 'iron_bars'); g.box(sx - 9, top, sz - 9, sx + 9, top, sz - 9, 'embersteel_plate'); g.box(sx - 9, top, sz + 9, sx + 9, top, sz + 9, 'embersteel_plate')
    for z in (sz - 4, sz + 4): g.ring(sx, top + 13, z, 10, 'embersteel_plate', t=2, axis='z'); g.ring(sx, top + 13, z, 3, 'brass_plate', t=2, axis='z'); [g.line((sx, top + 13, z), (sx + 9 * math.cos(i * TAU / 8), top + 13 + 9 * math.sin(i * TAU / 8), z), 'cut_copper') for i in range(8)]; g.box(sx, gy + 12, z, sx, top + 3, z, 'chain'); g.line((sx + 9, top + 17, z), (121, gy + 16, z + 40), 'chain')
    for a in (-1, 1): g.box(sx - 8, top + 1, sz + 8 * a, sx - 8, top + 12, sz + 8 * a, 'embersteel_plate'); g.box(sx + 8, top + 1, sz + 8 * a, sx + 8, top + 12, sz + 8 * a, 'embersteel_plate')
    g.gable(sx - 11, top + 21, sz - 10, sx + 11, sz + 10, 'cut_copper', 'z', 1); [g.line((sx + 8 * a, top + 12, sz + 8 * b), (sx + 8 * a, top + 24, sz + 8 * b), 'embersteel_plate') for a in (-1, 1) for b in (-1, 1)]
    stair_tower(g, sx - 21, sz, gy, 5, 0, doors=(0, 5)); g.box(sx - 15, gy + 70, sz - 1, sx - 8, gy + 70, sz + 1, 'embersteel_grate'); g.box(sx - 16, gy + 71, sz - 1, sx - 8, gy + 74, sz + 1, 'air'); [g.set(sx - 9 + i, gy + 71 + i, sz + 1, 'soot_brick_stairs[facing=east]') for i in range(5)]; g.box(sx - 9, top, sz + 1, sx - 5, top + 4, sz + 1, 'air'); [g.box(sx - 9 + i, gy + 72 + i, sz + 1, sx - 9 + i, gy + 75 + i, sz + 1, 'air') for i in range(5)]
    g.mark('chest:mines', sx + 7, top + 1, sz - 7); g.mark('point:headframe', sx, top + 1, sz + 6); g.mark("sign:You can see the Lamp from here. Shift Nine used to wave.", sx + 7, top + 1, sz - 3)
    # engine house and boiler house, with their chimneys
    hall(g, 106, gy, 74, 134, 100, 14, 'soot_brick', 'soot_tiles', 'x'); hall(g, 112, gy, 101, 130, 120, 10, mix(('soot_brick', 4), ('bricks', 2)), 'soot_tiles', 'z')
    for x, h in ((138, 58), (138, 50), (138, 64)): z = {58: 78, 50: 88, 64: 98}[h]; stack(g, x, gy, z, 5, h, mix(('bricks', 4), ('soot_brick', 4)))
    g.box(119, gy + 1, 100, 122, gy + 5, 101, 'air'); g.box(106, gy + 1, 85, 106, gy + 6, 89, 'air'); g.ring(120, gy + 7, 87, 6, 'brass_plate', t=1, axis='z'); g.ring(120, gy + 7, 88, 6, 'embersteel_plate', t=1, axis='z'); g.box(114, gy + 1, 86, 126, gy + 2, 89, 'soot_brick'); [g.cyl(x, gy + 1, 110, 3, 6, 'riveted_pipe[axis=y]') or g.cyl(x, gy + 7, 110, 2, 1, 'cut_copper') for x in (117, 125)]; g.set(117, gy + 2, 106, 'heat_socket'); g.set(125, gy + 2, 106, 'heat_socket')
    g.mark('chest:works', 129, gy + 1, 96); g.mark('mob:stoker', 121, gy + 1, 94); g.mark('chest:mines', 128, gy + 1, 117); g.mark('mob:gimbal', 121, gy + 1, 104)
    # the viaduct of the Kettle line, and a station on it
    y = gy + 18
    for x in range(0, 171): g.box(x, y, 12, x, y, 18, 'palestone_brick' if x % 2 else 'soot_brick'); g.where(x, gy - 2, 13, x, y - 1, 17, lambda X, Y, Z: (y - Y) < 2 + 17 * (abs(((X + 2) % 19) - 9.5) / 9.5) ** 3, mix(('soot_brick', 5), ('slagstone', 2), ('palestone_brick', 1)))
    for z in (12, 18): g.box(0, y + 1, z, 170, y + 1, z, 'iron_bars')
    g.box(0, y + 1, 14, 170, y + 1, 14, 'rail[shape=east_west]'); g.box(0, y + 1, 16, 170, y + 1, 16, 'rail[shape=east_west]')
    g.box(58, y, 19, 100, y, 25, 'palestone_brick'); g.box(70, y + 1, 18, 100, y + 1, 18, 'air'); [g.box(x, gy, 20, x + 1, y - 1, 24, SOOTY) for x in (71, 84, 98)]; g.gable(70, y + 6, 18, 100, 26, 'cut_copper', 'x', 1); [g.box(x, y + 1, z, x, y + 5, z, 'embersteel_plate') for x in (70, 80, 90, 100) for z in (19, 25)]; [g.set(x, y + 4, 22, 'stoke_lantern') for x in (75, 85, 95)]
    [g.box(59, y - i, 26 + i, 63, y - i, 26 + i, 'soot_brick_stairs[facing=north]') for i in range(18)]; [g.box(59, gy, 26 + i, 63, y - i - 1, 26 + i, SOOTY) for i in range(18)]
    g.set(78, y + 1, 21, 'embersteel_plate'); g.set(78, y + 2, 21, 'ticket_bell'); g.mark('point:station_royal_mines', 80, y + 1, 21); g.mark("sign:ROYAL MINES. Change here for the past.", 76, y + 1, 24)
    # huts, cranes, a tub that never got emptied
    for i, (x, z) in enumerate(((44, 66), (42, 78), (45, 90), (56, 102), (60, 60))): g.house(x, gy, z, x + 9, z + 7, h=4 + i % 2, wall=('soot_brick', 'spruce_planks')[i % 2], roof=('cut_copper', 'soot_tiles')[i % 2], base='slagstone', wood='spruce', frame='embersteel_plate', door='east', glass='warm_window')
    for x, z, a in ((112, 58, .5), (66, 118, 3.6)): g.cyl(x, gy, z, 3, 3, 'embersteel_plate'); g.line((x, gy + 3, z), (x, gy + 24, z), 'embersteel_plate', 1); p = (x + 22 * math.cos(a), gy + 34, z + 22 * math.sin(a)); g.line((x, gy + 12, z), p, 'embersteel_plate', .8); g.line((x, gy + 24, z), p, 'chain'); g.box(p[0], gy + 20, p[2], p[0], gy + 33, p[2], 'chain'); g.box(p[0] - 2, gy + 17, p[2] - 2, p[0] + 2, gy + 19, p[2] + 2, 'embersteel_plate'); g.box(p[0] - 1, gy + 19, p[2] - 1, p[0] + 1, gy + 20, p[2] + 1, 'magma_block')
    g.mark('mob:cinderling', 60, gy + 1, 128)
    inner(g, mines, (101, 84, 101), (50, gy, 50), c, gy, c)
    pol(g, c, hz, 8, 13, gy, gy, 'palestone_brick'); g.dome(c, gy + 1, hz, 12, 'warm_window', t=1, inside=None, h=9); pol(g, c, hz, 11, 12.4, gy + 1, gy + 4, 'air', lambda d, a, Y: abs(off(a, -math.pi / 2)) < .25); g.cyl(c, gy + 1, hz, 3, 24, 'riveted_pipe[axis=y]'); g.cyl(c, gy + 24, hz, 4, 2, 'magma_block'); smoke(g, c, gy + 26, hz)
    # the cold engine of Shift Nine, in the pump hall: heat it and it goes
    fl = 4; X = c + 17; g.box(X - 2, fl + 1, hz + 13, X + 2, fl + 1, hz + 28, 'embersteel_plate'); g.box(X - 1, fl + 2, hz + 15, X + 1, fl + 5, hz + 19, 'embersteel_plate'); g.box(X - 1, fl + 2, hz + 20, X + 1, fl + 3, hz + 24, 'riveted_pipe[axis=z]'); g.set(X, fl + 4, hz + 24, 'cut_copper'); g.set(X, fl + 5, hz + 24, 'stoke_lantern'); g.set(X, fl + 4, hz + 21, 'brass_plate')
    g.set(X - 3, fl + 1, hz + 18, 'embersteel_plate'); g.set(X - 3, fl + 2, hz + 18, 'engine_cup'); g.mark('point:engine', X - 5, fl + 1, hz + 17); g.mark("sign:ENGINE OF SHIFT NINE. Cold since Monday. It only needs one good Vent, and somewhere to go.", X - 5, fl + 1, hz + 20)


@build('forbidden_archives', size=(141, 176, 141), front='west', base=(70, 46, 70))
def forbidden_archives(g):
    """A library that a tree moved into. The tree has read most of it."""
    c, gy, rng = 70, 46, g.rng; BARK = mix(('lampwood_log', 8), ('bookshelf', 1), ('stripped_oak_wood', .3)); T = gy + 17
    R = lambda Y: 9 + 9 * np.exp(-(Y - T) / 7.) + 4 * np.exp((Y - gy - 88) / 9.)
    g.where(c - 30, T - 6, c - 30, c + 30, gy + 90, c + 30, lambda X, Y, Z: (np.hypot(X - c, Z - c) + 1.3 * np.sin(np.arctan2(Z - c, X - c) * 7 + Y * .06) < R(Y)) & (Y > gy + 15), BARK)
    pol(g, c, c, 0, 6.6, gy + 14, gy + 88, 'air'); pol(g, c, c, 6.4, 7.4, gy + 17, gy + 86, mix(('bookshelf', 8), ('chiseled_bookshelf', 1), ('lampwood_planks', 2)), lambda d, a, Y: Y % 9 < 7); pol(g, c, c, 6, 7.4, gy + 17, gy + 88, 'warm_window', lambda d, a, Y: (Y % 9 == 8) & (abs(off(a * 6, 0)) < .8))
    # roots that hold the dome like a hand
    for i in range(11):
        a = i * TAU / 11 + .15
        if abs(off(a, math.pi)) < .3: continue
        pts = [(c + math.cos(a + w) * r, gy + y, c + math.sin(a + w) * r) for r, y, w in ((8, 30, 0), (17, 21, .06), (26, 10, .12), (34, 3, .2), (46, 0, .3 + .2 * (i % 2)), (56, -2, .36))]; [g.line(p, q, 'lampwood_log', 2.6 - j * .45) for j, (p, q) in enumerate(zip(pts, pts[1:]))]
    # boughs, each with a reading balcony, a lamp and a crown of leaves
    for i in range(9):
        a = i * 2.4 + .4; y = gy + 40 + i * 6; L = 40 - i * 2.2; e = (c + L * math.cos(a), y + 16, c + L * math.sin(a)); m = (c + L * .55 * math.cos(a - .12), y + 6, c + L * .55 * math.sin(a - .12)); g.line((c + 7 * math.cos(a), y, c + 7 * math.sin(a)), m, 'lampwood_log', 2.2); g.line(m, e, 'lampwood_log', 1.4)
        for k in range(3): b = a + (k - 1) * .6; f = (e[0] + 11 * math.cos(b), e[1] + 5 + k, e[2] + 11 * math.sin(b)); g.line(e, f, 'lampwood_log', .7); g._cloud(*map(round, f), 7, 'lampwood_leaves', .5)
        g._cloud(round(e[0]), round(e[1]) + 5, round(e[2]), 9, 'lampwood_leaves', .55)
        bx, bz = round(c + 13.5 * math.cos(a)), round(c + 13.5 * math.sin(a)); y0 = gy + 32 + i * 6; g.cyl(bx, y0, bz, 5, 1, 'lampwood_planks'); pol(g, bx, bz, 4.4, 5.4, y0 + 1, y0 + 1, 'spruce_fence'); g.cyl(bx, y0 - 2, bz, 2, 2, 'lampwood_log'); g.set(bx, y0 + 1, bz, 'lectern'); g.set(bx, y0 + 4, bz, 'stoke_lantern'); g.box(bx, y0 + 5, bz, bx, y0 + 8, bz, 'chain')
        for t in range(6, 13): x, z = c + t * math.cos(a), c + t * math.sin(a); g.box(x - 1, y0, z - 1, x + 1, y0, z + 1, 'lampwood_planks'); g.box(x - .6, y0 + 1, z - .6, x + .6, y0 + 3, z + .6, 'air')
    for i in range(12): a = i * TAU / 12; g._cloud(round(c + 17 * math.cos(a)), gy + 100 + i % 4 * 3, round(c + 17 * math.sin(a)), 10, 'lampwood_leaves', .5)
    g._cloud(c, gy + 112, c, 14, 'lampwood_leaves', .5)
    g.cyl(c, gy + 88, c, 12, 1, 'lampwood_planks'); g.cyl(c, gy + 89, c, 9, 7, 'air'); [g.set(*(lambda p: (p[0], gy + 91, p[1]))(at(c, c, 8, i * TAU / 6)), 'stoke_lantern') for i in range(6)]; helix(g, c, c, 1.6, 6.4, gy + 28, 10, 6, math.atan2(32, 20), 'spruce', flat=.12); g.cyl(c, gy + 14, c, 1.5, 75, 'lampwood_log')
    for i in range(6): a = i * TAU / 6 + .3; x, z = at(c, c, 10, a); g.box(x, gy + 89, z, x, gy + 97, z, 'lampwood_log')
    g.box(c - 3, gy + 89, c - 8, c + 3, gy + 91, c - 8, 'bookshelf'); g.mark('chest:archive', c + 6, gy + 89, c + 5); g.mark('point:tree_top', c - 5, gy + 89, c + 6); g.mark("sign:The last shelf. One book. It is called What The Tree Thinks, and all the pages are leaves.", c + 2, gy + 89, c - 7); g.mark('mob:snuffer', c + 8, gy + 89, c - 1)
    # fallen books around it, as large as doors, and paths of cracked circles
    for i in range(16): a = rng.random() * TAU; x, z = at(c, c, 36 + rng.random() * 26, a); g.box(x - 2, gy + 1, z - 1, x + 2, gy + 1, z + 2, ('red_terracotta', 'blue_terracotta', 'green_terracotta', 'brown_terracotta')[i % 4]); g.box(x - 2, gy + 2, z - 1, x + 2, gy + 2, z + 1, 'bone_block'); g.box(x - 2, gy + 3, z - 1, x + 2, gy + 3, z + 2, ('red_terracotta', 'blue_terracotta', 'green_terracotta', 'brown_terracotta')[i % 4])
    for i in range(7): x = c - 32 - i * 6; g.cyl(x, gy, c, 2, 1, 'palestone_brick'); g.set(x, gy, c, 'stoke_lantern' if i % 2 else 'soot_brick'); g.box(x, gy + 1, c + 4 * (i % 2 * 2 - 1), x, gy + 3, c + 4 * (i % 2 * 2 - 1), 'palestone_brick'); g.set(x, gy + 4, c + 4 * (i % 2 * 2 - 1), 'stoke_lantern')
    inner(g, archives, (65, 84, 65), (32, gy, 32), c, gy, c); kiosk(g, c - 52, gy, c + 12, 'forbidden_archives', 'THE ARCHIVES. Quiet carriage from here.')
    pol(g, c, c, 0, 7, gy + 10, gy + 22, 'air'); g.cyl(c, gy + 10, c, 1.5, 14, 'lampwood_log')
    # the way up into the tree: a tower outside, and a walk to the trunk
    A = math.atan2(32, 20); stair_tower(g, c + 20, c + 32, gy, 2, A + math.pi, m='palestone_brick', rib='lampwood_log', cage='lampwood_leaves', doors=(2,)); pol(g, c + 20, c + 32, 4.5, 7.5, gy + 1, gy + 3, 'air', lambda d, a, Y: abs(off(a, A)) < .42)
    way = [(c + 16.8 - .53 * t, c + 26.9 - .85 * t) for t in range(29)]; [g.box(p - 1, gy + 28, q - 1, p + 1, gy + 28, q + 1, 'lampwood_planks') for p, q in way]; [g.box(p - 1, gy + 29, q - 1, p + 1, gy + 32, q + 1, 'air') for p, q in way]; helix(g, c, c, 1.6, 6.4, gy + 28, 10, 1, A, 'spruce', flat=.12); g.cyl(c, gy + 14, c, 1.5, 75, 'lampwood_log')


@build('kings_stair', size=(125, 176, 141), front='south', base=(62, 0, 120))
def kings_stair(g):
    c, top = 62, 68; GL = mix(('rime_brick', 6), ('packed_ice', 2), ('palestone_brick', 1)); rng = g.rng
    inner(g, stair_, (65, 104, 141), (32, 0, 120), c, 0, 120)
    kiosk(g, c + 16, 0, 136, 'kings_stair', "THE KING'S STAIR. Mind the gap. Mind the other four hundred.", 1)
    # the palace on the ice: a steep blue roof over the hall, and eight spires
    for k in range(29): g.box(c - 28 + k, top + 25 + k, 0, c - 28 + k, top + 26 + k, 67, 'oster_tiles'); g.box(c + 28 - k, top + 25 + k, 0, c + 28 - k, top + 26 + k, 67, 'oster_tiles')
    for z in (1, 66): g.where(c - 27, top + 25, z, c + 27, top + 53, z, lambda X, Y, Z: abs(X - c) < 28 - (Y - top - 25), GL); g.where(c - 9, top + 27, z, c + 9, top + 44, z, lambda X, Y, Z: np.hypot(X - c, Y - top - 34) < 7.4, 'rime_glass')
    for z in range(3, 67, 9): g.box(c, top + 54, z, c, top + 57 + z % 2 * 2, z, 'blue_ice')
    for s in (-1, 1):
        for z, r, h in ((4, 6, 34), (34, 5, 26), (63, 7, 42)):
            x = c + 33 * s; y0 = 6; g.cone(x, y0 - 6, z, r + 6, top - 4, mix(('packed_ice', 4), ('snow_block', 2), ('blue_ice', 1)), r2=r); g.cyl(x, top - 10, z, r, h + 10, GL, t=2); g.cyl(x, top - 10, z, r - 2, h + 9, 'air')
            for yy in range(top + 2, top + h - 5, 8): pol(g, x, z, r - 1.5, r + .5, yy, yy + 4, 'rime_glass', lambda d, a, Y: abs(off(a * 4, 0)) < 1.1)
            for yy in (top - 1, top + h // 2, top + h - 2): pol(g, x, z, r - .5, r + 1.6, yy, yy, 'palestone_brick'); g.cyl(x, top, z, r - 2, 1, 'rime_brick'); g.light(x, top + 6, z, 12)
            g.cone(x, top + h, z, r + 2, 26, 'oster_tiles'); g.box(x, top + h + 24, z, x, top + h + 30, z, 'blue_ice'); g.box(x, top + h + 27, z, x + 3, top + h + 29, z, 'light_blue_wool')
    for s in (-1, 1): g.box(min(c + 24 * s, c + 29 * s), top + 1, 62, max(c + 24 * s, c + 29 * s), top + 4, 64, 'air'); g.box(min(c + 24 * s, c + 31 * s), top, 62, max(c + 24 * s, c + 31 * s), top, 64, 'rime_brick')
    g.mark('chest:cold', c + 34, top + 1, 62); g.mark('chest:royal', c - 34, top + 1, 62); g.mark('mob:rime_crab', c - 32, top + 1, 65)
    # what fell down the hill and stayed: frozen falls on both sides of the stair
    for i in range(26):
        x = c + (12 + i * 1.7) * (1 if i % 2 else -1); h = top - 8 - i * 1.6 + rng.integers(-5, 6); z = 70 + abs(x - c) * .2; g.line((x, h, z - 5), (x + rng.integers(-2, 3), 0, z + 9 + rng.integers(0, 9)), ('packed_ice', 'blue_ice', 'rime_glass')[i % 3], 1.6 + (i % 3) * .5)
    for i in range(14): x = c + (22 + i * 2.6) * (1 if i % 2 else -1); z = 84 + rng.integers(0, 40); h = 9 + rng.integers(0, 17); g.line((x, 0, z), (x + 3 * (1 if i % 2 else -1), h, z + 2), 'packed_ice', 1.4); g.cone(x, 0, z, 4, h * .6, mix(('packed_ice', 3), ('rime_glass', 1)), r2=1)
    for z in (76, 96, 116, 134):
        for s in (-1, 1): x = c + 11 * s; y = max(0, 136 - z); g.box(x - 1, 0, z - 1, x + 1, y + 9, z + 1, GL) if s < 0 or not 88 < z < 112 else None; g.cone(x, y + 10, z, 2, 6, 'oster_tiles') if s < 0 or not 88 < z < 112 else None


@build('first_furnace', size=(141, 132, 141), front='east', base=(70, 2, 70))
def first_furnace(g):
    c, fl, rng = 70, 2, g.rng; KB = mix(('bricks', 5), ('soot_brick', 3), ('slagstone', 1))
    pol(g, c, c, 0, 62, fl, fl, mix(('ash', 4), ('soot_brick', 2), ('slagstone', 2), ('gravel', 1)), lambda d, a, Y: d < 57 + 4 * np.sin(a * 5) + 2 * np.sin(a * 13))
    inner(g, furnace, (61, 100, 61), (30, 2, 30), c, fl, c)
    kiosk(g, c + 56, fl, c - 12, 'first_furnace', 'THE FIRST FURNACE. Request stop. Nobody has.')
    # six bottle kilns around it, a walk from shoulder to shoulder
    for i in range(6):
        a = (i + .5) * TAU / 6; x, z = at(c, c, 45, a); h = 30 + (i * 5) % 9
        g.where(x - 13, fl, z - 13, x + 13, fl + h, z + 13, lambda X, Y, Z: (np.hypot(X - x, Z - z) <= 3.4 + 8.6 * (.5 + .5 * np.cos(math.pi * np.clip((Y - fl) / (h * .85), 0, 1)))), KB); g.where(x - 13, fl + 1, z - 13, x + 13, fl + h, z + 13, lambda X, Y, Z: (np.hypot(X - x, Z - z) <= 1.2 + 8.6 * (.5 + .5 * np.cos(math.pi * np.clip((Y - fl) / (h * .85), 0, 1)))), 'air')
        for yy in (4, 12, 20): r = 3.4 + 8.6 * (.5 + .5 * math.cos(math.pi * min(1, yy / (h * .85)))); pol(g, x, z, r - .4, r + .9, fl + yy, fl + yy, 'brass_plate' if yy == 12 else 'embersteel_plate')
        g.cyl(x, fl + h, z, 4.4, 2, 'palestone_brick', t=2); d = math.atan2(c - z, c - x); pol(g, x, z, 7, 13.5, fl + 1, fl + 4, 'air', lambda q, b, Y: abs(off(b, d)) < .17); lit = i in (1, 4)
        g.cyl(x, fl, z, 9, 1, 'soot_brick'); g.cyl(x, fl + 1, z, 2, 1, 'magma_block' if lit else 'coal_block'); g.set(x, fl + 2, z, 'campfire[lit=true]' if lit else 'campfire[lit=false]'); pol(g, x, z, 4.5, 7, fl + 1, fl + 2, mix(('decorated_pot', 1), ('bricks', 2), ('barrel', 1), ('air', 5)), lambda q, b, Y: abs(off(b, d)) > .6)
        if i % 2: g.mark('chest:furnace', x - round(5 * math.cos(d)), fl + 1, z - round(5 * math.sin(d))); g.mark('mob:cinderling', x + round(4 * math.cos(d)), fl + 1, z + round(4 * math.sin(d)))
        x2, z2 = at(c, c, 45, a + TAU / 6); g.line((x, fl + 21, z), (x2, fl + 21, z2), 'embersteel_plate', 1); [g.box(p[0], fl + 14, p[1], p[0], fl + 20, p[1], 'chain') for p in [(round(x + (x2 - x) * t), round(z + (z2 - z) * t)) for t in (.35, .5, .65)]]
        p, q = at(c, c, 24, a), at(c, c, 35, a); g.line((p[0], fl + 11, p[1]), (q[0], fl + 9, q[1]), 'riveted_pipe[axis=x]', 1.6)
    # up the outside of the chimney
    g.cyl(c, fl + 90, c, 13, 1, 'embersteel_grate', t=7); pol(g, c, c, 12, 13.3, fl + 91, fl + 91, 'iron_bars'); [g.set(*(lambda p: (p[0], fl + 91, p[1]))(at(c, c, 11, i * TAU / 6 + .2)), 'stoke_lantern') for i in range(6)]
    x, z = at(c, c, 24, .45); stair_tower(g, x + 6, z + 4, fl, 1, math.pi * 1.1, doors=(0, 1)); g.line((x + 4, fl + 14, z + 2), (c + 12, fl + 14, c + 4), 'soot_brick', 1.6); [g.box(x + 3 - t, fl + 16, z + 1 - t * .45, x + 4 - t, fl + 19, z + 3 - t * .45, 'air') for t in range(14)]
    H = 74
    for k in range(H * 2):
        yy = fl + 16 + k / 2; r = 11.5 - 5 * (yy - 16) / 82 + 1.2; a = .34 + k * .5 / r; t = lambda d, b, Y, a=a, r=r: abs(off(b, a)) * d < .95; Y0 = math.ceil(yy) if k % 2 else int(yy); pol(g, c, c, r - .6, r + 2.4, Y0 + 1, Y0 + 3, 'air', t); pol(g, c, c, r - .6, r + 2.4, Y0, Y0, f'soot_brick_slab[type={"bottom" if k % 2 else "top"}]', t); pol(g, c, c, r + 2, r + 3, Y0 + 1, Y0 + 1, 'iron_bars', lambda d, b, Y, a=a, t=t: t(d, b, Y))
    g.mark('chest:furnace', c - 10, fl + 91, c + 2); g.mark('point:chimney_top', c + 10, fl + 91, c)


@build('the_tap', size=(111, 172, 111), front='south', base=(55, 6, 55))
def the_tap(g):
    """Straight, clean, and wrong. Everything Stoke builds leans a little. This does not."""
    c, fl, rng = 55, 6, g.rng; F = mix(('foreign_metal', 8), ('light_gray_concrete', 1))
    pol(g, c, c, 24, 52, fl, fl, mix(('palestone', 5), ('light_gray_concrete_powder', 3), ('white_concrete_powder', 2)), lambda d, a, Y: d < 46 + 5 * np.sin(a * 3))
    inner(g, tap, (53, 112, 53), (26, fl, 26), c, fl, c); g.cyl(c, 100, c, 5, 72, F, t=2)
    for y in range(fl + 17, 170, 26): g.cyl(c, y, c, 9, 3, F, t=6); pol(g, c, c, 8.2, 9.2, y + 1, y + 1, 'sea_lantern')
    kiosk(g, c + 8, fl, c + 46, 'the_tap', 'THE TAP. We did not name it. It had a plate.')
    # a gantry of three legs, taller than anything needs to be
    for i in range(3):
        a = i * TAU / 3 + .5; x, z = at(c, c, 42, a); g.line((x, fl, z), (c + 9 * math.cos(a), fl + 76, c + 9 * math.sin(a)), F, 2.4); g.cyl(x, fl, z, 5, 3, F); g.cyl(x, fl + 3, z, 3, 1, 'sea_lantern')
        for h in (18, 36, 54): r = 42 - 33 * h / 76; r2 = 42 - 33 * h / 76; b = a + TAU / 3; g.line((c + r * math.cos(a), fl + h, c + r * math.sin(a)), (c + r2 * math.cos(b), fl + h, c + r2 * math.sin(b)), 'foreign_metal', .8)
    for h in (18, 36, 54): g.ring(c, fl + h, c, 12, 'foreign_metal', t=1); [g.line((c + 12 * math.cos(t), fl + h, c + 12 * math.sin(t)), (c + 6 * math.cos(t), fl + h, c + 6 * math.sin(t)), 'foreign_metal') for t in (0, TAU / 4, TAU / 2, -TAU / 4)]
    # what it drinks: a glass ring with heat running round in it
    for r, y in ((30, fl + 9),): g.ring(c, y, c, r, 'main_glass', t=2); g.ring(c, y + 1, c, r, 'main_glass', t=2); [g.box(p[0], fl + 1, p[1], p[0], y - 1, p[1], 'foreign_metal') for p in (at(c, c, r - 1, i * TAU / 9 + .2) for i in range(9))]
    # it comes in under the floor from all sides and goes up the middle
    for i in range(6):
        a = (i + .5) * TAU / 6
        for r in range(9, 45): x, z = at(c, c, r, a); [g.set(x + u, fl, z + v, 'foreign_metal') for u in (-1, 0, 1) for v in (-1, 0, 1) if g.get(x + u, fl, z + v) != 'buried_sun:main_glass']; g.set(x, fl, z, 'main_glass'); g.set(x, fl - 1, z, 'lamp_vein')
    for y in range(fl + 9, 96, 26): g.cyl(c, y, c, 5, 7, 'main_glass', t=1); g.cyl(c, y, c, 4, 7, 'lamp_vein'); g.ring(c, y - 1, c, 6, 'foreign_metal', t=2); g.ring(c, y + 7, c, 6, 'foreign_metal', t=2)
    for i in range(7): a = i * TAU / 7 + .4; x, z = at(c, c, 19.4, a); g.box(x, fl + 2, z, x, fl + 3, z, ('sea_lantern', 'redstone_lamp[lit=true]')[i % 2])
    for i in range(9): a = i * TAU / 9 + .37; x, z = at(c, c, 37 + i % 3 * 3, a); g.box(x - 1, fl + 1, z - 1, x + 1, fl + 2, z + 1, F); g.box(x, fl + 3, z, x, fl + 7 + i % 4 * 4, z, 'foreign_metal'); g.set(x, fl + 8 + i % 4 * 4, z, 'redstone_lamp')
    for i in range(5): a = 2 + i * .42; x, z = at(c, c, 34, a); g.box(x - 2, fl + 1, z - 2, x + 2, fl + 3, z + 2, ('light_gray_concrete', 'white_concrete', 'foreign_metal')[i % 3]); g.set(x, fl + 4, z, 'lever[face=floor]')
    g.mark('chest:cold', c - 26, fl + 1, c + 32); g.mark('chest:works', c + 30, fl + 1, c - 20); g.mark('mob:gimbal', c - 26, fl + 1, c + 24)


@build('sunkeepers_temple', size=(145, 170, 145), front='north', base=(72, 0, 72))
def sunkeepers_temple(g):
    c, fl = 72, 42; rng = g.rng
    pol(g, c, c, 0, 66, 0, 0, mix(('palestone', 5), ('palestone_brick', 3), ('smooth_sandstone', 1)), lambda d, a, Y: d < 60 + 4 * np.sin(a * 7)); inner(g, temple, (97, 116, 97), (48, 0, 48), c, 0, c)
    kiosk(g, c + 14, 0, 10, 'sunkeepers_temple', 'SEVENTH LIFT. Last stop. Please do not ring twice, she is asleep.')
    # rings that turned with the sun once, and four small eggs for the four seasons
    for r, y, t in ((52, 56, .35), (57, 64, -.28)): n = 260; [g.box(c + r * math.cos(i * TAU / n), y + r * t * math.sin(i * TAU / n + 1), c + r * math.sin(i * TAU / n), c + r * math.cos(i * TAU / n), y + 1 + r * t * math.sin(i * TAU / n + 1), c + r * math.sin(i * TAU / n), 'brass_plate') for i in range(n)]
    for i in range(4):
        a = i * TAU / 4 + TAU / 8; x, z = at(c, c, 56, a); y = 60; g.where(x - 9, y - 11, z - 9, x + 9, y + 11, z + 9, lambda X, Y, Z: (d := np.sqrt(((X - x) / 8.5) ** 2 + ((Y - y) / 10.5) ** 2 + ((Z - z) / 8.5) ** 2)) <= 1, mix(('palestone', 5), ('palestone_brick', 1))); g.where(x - 9, y - 11, z - 9, x + 9, y + 11, z + 9, lambda X, Y, Z: (np.sqrt(((X - x) / 6.9) ** 2 + ((Y - y) / 8.9) ** 2 + ((Z - z) / 6.9) ** 2) <= 1) & (Y > y - 6), 'air')
        g.where(x - 9, y - 4, z - 9, x + 9, y + 6, z + 9, lambda X, Y, Z: (np.sqrt(((X - x) / 8.5) ** 2 + ((Y - y) / 10.5) ** 2 + ((Z - z) / 8.5) ** 2) <= 1) & (np.sqrt(((X - x) / 6.9) ** 2 + ((Y - y) / 8.9) ** 2 + ((Z - z) / 6.9) ** 2) > 1) & (abs(off(np.arctan2(Z - z, X - x) * 6, .5)) < .7), ('light_blue_stained_glass', 'lime_stained_glass', 'yellow_stained_glass', 'orange_stained_glass')[i]); g.set(x, y + 5, z, 'stoke_lantern'); chain(g, x, y + 11, 169, z, 'embersteel_plate', 1)
        w = math.atan2(c - z, c - x); [g.box(x + t * math.cos(w) - 1, y - 6 + (fl + 13 - y + 6) * max(0, t - 7) / 14., z + t * math.sin(w) - 1, x + t * math.cos(w) + 1, y - 6 + (fl + 13 - y + 6) * max(0, t - 7) / 14., z + t * math.sin(w) + 1, 'embersteel_grate') for t in range(6, 17)] if False else None
        g.where(x - 2, 40, z - 2, x + 2, y - 6, z + 2, lambda X, Y, Z: np.hypot(X - x, Z - z) < 2.3, 'air'); g.cyl(x, 0, z, 3, 1, 'palestone_brick'); g.set(x, 0, z, 'geyser'); g.box(x + 3, y - 6, z - 3, x + 4, y - 6, z + 3, 'palestone_brick'); g.mark(('chest:temple', 'chest:cold', 'chest:temple', 'chest:works')[i], x + 4, y - 5, z); g.mark('sign:A chest is up there, in the stone egg. Step on the grate, it throws you in. To come down: drop through the hole and hold Shift.', x + (4 if x < c else -4), 1, z)
    chain(g, c, 110, 169, c, 'embersteel_plate', 2); [chain(g, c + i, 110, 169, c + j, 'embersteel_plate') for i, j in ((-14, 0), (14, 0), (0, -14), (0, 14))]
    # the light it lets down on the court
    for i in range(12):
        a = i * TAU / 12; x, z = at(c, c, 38, a); g.box(x - 1, 1, z - 1, x + 1, 15 + i % 3 * 3, z + 1, PALEW) if abs(off(a, -math.pi / 2)) > .2 else None; g.sphere(x, 18 + i % 3 * 3, z, 2, 'warm_window') if abs(off(a, -math.pi / 2)) > .2 else None
    for i in range(60): a = rng.random() * TAU; x, z = at(c, c, 30 + rng.random() * 26, a); g.set(x, 1, z, ('shell_flakes' if False else 'white_carpet'))


# --- the Winter Garden ------------------------------------------------------------------------------------------------
@build('winter_garden', size=(121, 96, 121), front='south', base=(60, 12, 60))
def winter_garden(g):
    """A glass house for roses, built the year before the snow. The roses never found out."""
    c, gy, rng = 60, 12, g.rng; W = mix(('rime_brick', 6), ('palestone_brick', 2), ('packed_ice', 1)); LAKE = lambda d, a: d < 55 + 3 * np.sin(a * 5) + 2 * np.sin(a * 9 + 1)
    pol(g, c, c, 0, 60, gy, gy, mix(('blue_ice', 1), ('packed_ice', 3), ('ice', 1)), lambda d, a, Y: LAKE(d, a)); pol(g, c, c, 0, 60, gy, gy, 'snow_block', lambda d, a, Y: LAKE(d, a) & (g.noise(d * np.cos(a), d * np.sin(a), 9, 3) > .25)); pol(g, c, c, 0, 27, gy, gy, 'rime_brick'); g.box(c - 3, gy, c, c + 3, gy, 120, mix(('palestone_brick', 3), ('snow_block', 1)))
    # the great dome of glass, ribs of white brick
    g.dome(c, gy + 9, c, 24, 'rime_glass', t=1, h=30, inside='air'); g.where(c - 25, gy + 9, c - 25, c + 25, gy + 41, c + 25, lambda X, Y, Z: (abs(np.sqrt((X - c) ** 2 + ((Y - gy - 9) / 1.25) ** 2 + (Z - c) ** 2) - 24.3) < .9) & ((abs(off(np.arctan2(Z - c, X - c) * 12, 0)) < .55) | ((Y - gy) % 9 == 0)), W)
    pol(g, c, c, 0, 23, gy + 1, gy + 9, 'air'); pol(g, c, c, 23, 25.2, gy + 1, gy + 9, 'rime_glass'); pol(g, c, c, 22.6, 25.8, gy + 1, gy + 9, W, lambda d, a, Y: (abs(off(a * 12, 0)) < .8) | (Y == gy + 1) | (Y == gy + 9)); g.cyl(c, gy + 38, c, 6, 2, W); g.cyl(c, gy + 40, c, 4, 6, 'rime_glass', t=1); g.cone(c, gy + 46, c, 6, 20, 'oster_tiles'); g.box(c, gy + 65, c, c, gy + 71, c, 'blue_ice')
    # five towers, a door, a stair of ice
    for i in range(5):
        a = -math.pi / 2 + (i - 2) * .82 + (math.pi if False else 0); x, z = at(c, c, 33, a); h = 34 + (i % 2) * 14; g.cyl(x, gy, z, 6, h, W, t=2); g.cyl(x, gy + 1, z, 4, h - 1, 'air'); [pol(g, x, z, 4, 6.5, yy, yy + 5, 'rime_glass', lambda d, b, Y: abs(off(b * 4, 0)) < 1) for yy in range(gy + 4, gy + h - 6, 9)]; [pol(g, x, z, 5, 7.4, yy, yy, 'palestone_brick') for yy in range(gy + 11, gy + h, 9)]; g.cone(x, gy + h, z, 8, 24, 'oster_tiles'); g.box(x, gy + h + 23, z, x, gy + h + 28, z, 'blue_ice'); g.light(x, gy + 5, z, 12); g.light(x, gy + 20, z, 12)
        p = at(c, c, 27, a); g.line((p[0], gy + 1, p[1]), (x, gy + 1, z), 'air', 1.6); g.line((p[0], gy, p[1]), (x, gy, z), 'rime_brick', 1.4) ; g.line((p[0], gy + 2, p[1]), (x, gy + 2, z), 'air', 1.4)
        if i in (0, 4): g.mark('chest:cold', x, gy + 1, z)
        if i == 2: g.cyl(x, gy + 27, z, 4.3, 1, 'rime_brick'); helix(g, x, z, 1.2, 4.3, gy, 9, 3, math.pi / 2, 'rime_brick', flat=.1); g.cyl(x, gy, z, 1, 28, W); g.mark('chest:royal', x - 3, gy + 28, z - 1)
    g.arch(c, gy + 1, c + 24, 7, 8, 'palestone_brick', 'south', deep=3); g.box(c - 2, gy + 1, c + 20, c + 2, gy + 6, c + 28, 'air')
    # inside: roses, a frozen fountain in the middle of a jump, a table laid for two
    for i in range(8):
        a = (i + .5) * TAU / 8; x, z = at(c, c, 16, a); g.cyl(x, gy, z, 3, 2, 'palestone_brick'); g.cyl(x, gy + 1, z, 2, 1, 'pale_moss'); g.line((x, gy + 2, z), (x + (i % 3 - 1) * 2, gy + 7 + i % 3, z), 'lampwood_log'); g._cloud(x + (i % 3 - 1) * 2, gy + 9 + i % 3, z, 3, ('cherry_leaves', 'flowering_azalea_leaves')[i % 2], .6); [g.set(x + p, gy + 2, z + q, 'rose_bush[half=lower]') or g.set(x + p, gy + 3, z + q, 'rose_bush[half=upper]') for p, q in ((1, 1), (-1, 1), (1, -1), (-1, -1))]
    g.cyl(c, gy, c, 7, 2, 'palestone_brick', t=1); g.cyl(c, gy + 1, c, 6, 1, 'blue_ice'); g.cyl(c, gy + 2, c, 1, 7, 'packed_ice')
    for i in range(10): a = i * TAU / 10; pts = [(c + r * math.cos(a), gy + 9 + y, c + r * math.sin(a)) for r, y in ((0, 0), (2, 4), (4, 4), (5, 0), (5.4, -6))]; [g.line(p, q, 'rime_glass') for p, q in zip(pts, pts[1:])]
    for i in range(6): x, z = at(c, c, 10, i * TAU / 6); g.box(x, gy + 1, z, x, gy + 3, z, 'palestone_brick_wall'); g.set(x, gy + 4, z, 'soul_lantern')
    g.box(c + 9, gy + 1, c + 11, c + 11, gy + 1, c + 12, 'spruce_slab[type=top]'); g.set(c + 10, gy + 2, c + 11, 'candle[candles=3,lit=true]'); g.set(c + 8, gy + 1, c + 11, 'spruce_stairs[facing=west]'); g.set(c + 12, gy + 1, c + 11, 'spruce_stairs[facing=east]')
    g.mark("sign:Dinner at eight. H. asked for the window seat. He did say he might be late.", c + 10, gy + 1, c + 14); g.mark('mob:lantern_snail:2', c - 8, gy + 1, c + 8); g.mark('mob:rime_crab', c + 30, gy + 1, c + 34); g.mark('mob:dripper', c - 32, gy + 1, c + 32); g.mark('npc:roos', c - 3, gy + 1, c + 11); g.mark('point:window_seat', c + 10, gy + 1, c + 12); g.mark('item:coat_button', c + 12, gy + 1, c - 12)
    kiosk(g, c + 12, gy, c + 48, 'winter_garden', 'THE WINTER GARDEN. Wipe your feet.')
    # the cellar where the heat used to come from
    g.box(c - 16, 0, c - 14, c + 16, gy - 1, c + 14, ROCK); g.box(c - 14, 2, c - 4, c - 4, 8, c + 6, 'air'); g.box(c - 3, 2, c - 1, c + 3, 5, c + 1, 'air'); g.box(c + 4, 2, c - 10, c + 14, 9, c + 8, 'air'); g.box(c - 14, 1, c - 10, c + 14, 1, c + 8, 'rime_brick'); g.box(c + 4, 1, c - 10, c + 14, 1, c + 8, 'packed_ice')
    for i in range(10): g.set(c - 14 + i, 2 + i, c + 6, 'palestone_brick_stairs[facing=east]') ; g.box(c - 14 + i, 3 + i, c + 6, c - 14 + i, 6 + i, c + 6, 'air'); g.box(c - 14 + i, 1, c + 6, c - 14 + i, 1 + i, c + 6, 'rime_brick')
    g.box(c - 6, gy, c + 6, c - 3, gy, c + 6, 'air'); [g.set(x, 6, z, 'soul_lantern') for x, z in ((c - 9, c + 1), (c + 9, c - 6), (c + 9, c + 4))]; g.cyl(c + 9, 2, c - 7, 2, 5, 'riveted_pipe[axis=y]'); g.set(c + 9, 3, c - 4, 'heat_socket'); g.set(c + 9, 2, c - 4, 'embersteel_plate'); g.mark('chest:royal', c + 13, 2, c + 6); g.mark('mob:rime_crab', c + 8, 2, c + 2); g.mark('mob:snuffer', c - 10, 2, c)
    for i in range(44):   # the lake: cracks, spikes, a rowing boat that did not get home
        a = rng.random() * TAU; r = 36 + rng.random() * 18; x, z = at(c, c, r, a); h = int(2 + rng.random() ** 3 * 13)
        if abs(off(a, math.pi / 2)) > .25: g.cone(x, gy + 1, z, 1 + h * .13, h, ('packed_ice', 'blue_ice', 'rime_glass')[i % 3], r2=.3)
    g.box(c + 34, gy + 1, c + 18, c + 40, gy + 1, c + 20, 'spruce_planks'); g.box(c + 35, gy + 1, c + 19, c + 39, gy + 1, c + 19, 'air'); g.walls(c + 34, gy + 2, c + 18, c + 40, gy + 2, c + 20, 'spruce_slab[type=bottom]'); g.mark('point:rowing_boat', c + 37, gy + 1, c + 22)


# --- the Long Drift ---------------------------------------------------------------------------------------------------
DRIFT = (17, 53, 89)   # x of the middle track of the three legs. z runs from 390 down to 6, BuriedSun knows this too
@build('long_drift', size=(107, 46, 398), front='north', base=(53, 0, 199))
def long_drift(g):
    """Three tunnels, four hundred long. Beams, pillars and boilers stand on the rails, and Java only asks if the way is free."""
    rng = g.rng; n = [g.noise(np.arange(400), k * 40, 26, k) for k in range(3)]; Zs = np.arange(400)
    def rows(cx, f, step, kinds, first=40):
        """Things on the tracks: never on all three."""
        for i, z in enumerate(range(396 - first, 16, -step)):
            free = int(rng.integers(0, 3)); two = i % 3 == 2
            for lane in range(3):
                if lane == free or (not two and lane != (free + 1 + i % 2) % 3): continue
                kinds[i % len(kinds)](cx + (lane - 1) * 4, z)
            [g.set(cx + (lane - 1) * 4, f + 9, z + 1, 'magma_block') if lane != free else g.set(cx + (lane - 1) * 4, f + 9, z + 1, 'sea_lantern') for lane in range(3)]; g.box(cx - 6, f + 10, z + 1, cx + 6, f + 10, z + 1, 'embersteel_plate')
    def tracks(cx, f, bed):
        for l in (-4, 0, 4): g.box(cx + l - 1, f, 0, cx + l + 1, f, 397, bed); g.box(cx + l, f + 1, 0, cx + l, f + 1, 397, 'rail[shape=north_south]')
    # one: the old timber drift
    cx, f = DRIFT[0], 8; W = 11 + np.rint(2.4 * n[0]); H = 15 + np.rint(2 * n[1]); g.where(0, 2, 0, 35, 34, 397, lambda X, Y, Z: True, ROCK); g.where(2, f + 1, 0, 32, 30, 397, lambda X, Y, Z: ((X - cx) / W[Z]) ** 2 + (np.maximum(0, Y - f - 4) / (H[Z] - 4)) ** 2 < 1, 'air'); g.box(cx - 9, f, 0, cx + 9, f, 397, mix(('slagstone', 3), ('gravel', 3), ('ash', 2)))
    for i in range(700): x, y, z = int(rng.integers(3, 32)), int(rng.integers(f + 1, 28)), int(rng.integers(0, 398)); g.set(x, y, z, ('embersteel_ore', 'coal_ore', 'slag_glass', 'magma_block')[i % 4]) if not g.free(x, y, z) and any(g.free(x + a, y, z) for a in (-1, 1)) else None
    tracks(cx, f, 'dark_oak_planks')
    for z in range(4, 397, 12): g.box(cx - 8, f + 1, z, cx - 8, f + 12, z, 'dark_oak_log'); g.box(cx + 8, f + 1, z, cx + 8, f + 12, z, 'dark_oak_log'); g.box(cx - 9, f + 12, z, cx + 9, f + 12, z, 'dark_oak_log[axis=x]'); g.line((cx - 8, f + 9, z), (cx - 5, f + 12, z), 'dark_oak_log'); g.line((cx + 8, f + 9, z), (cx + 5, f + 12, z), 'dark_oak_log'); [g.set(cx + s * 7, f + 8, z, 'stoke_lantern') for s in (-1, 1)]
    for z in range(10, 392, 24):   # what they were after
        for s in (-1, 1): m = ('slag_glass', 'orange_stained_glass')[z // 24 % 2]; g.line((cx + s * 11, f + 1, z + 6 * s), (cx + s * 7.5, f + 7, z + 6 * s + 2), m, .9); g.line((cx + s * 11, f + 2, z + 6 * s), (cx + s * 8.5, f + 4, z + 6 * s - 3), m, .7); g.sphere(cx + s * 11, f + 1, z + 6 * s, 1.6, 'magma_block')
    def tub(x, z): g.box(x - 1, f + 1, z - 2, x + 1, f + 3, z + 2, 'embersteel_plate'); g.box(x - 1, f + 4, z - 1, x + 1, f + 4, z + 1, 'coal_block')
    def beams(x, z): g.box(x - 1, f + 1, z, x + 1, f + 5, z, 'dark_oak_planks'); g.line((x - 1, f + 1, z - 1), (x + 1, f + 5, z - 1), 'spruce_log')
    def rock(x, z): g.sphere(x, f + 3, z, 2, mix(('slagstone', 3), ('scorched_slag', 1)))
    rows(cx, f, 23, (tub, beams, rock))
    # two: the trestle over the river of light
    cx, f = DRIFT[1], 20; g.box(36, 2, 0, 70, 45, 397, ROCK); w = np.rint(15 + 2 * n[2]); g.where(37, 5, 0, 69, 43, 397, lambda X, Y, Z: ((X - cx) / w[Z]) ** 2 + ((Y - 23) / 19.) ** 4 < 1, 'air'); g.where(37, 4, 0, 69, 5, 397, lambda X, Y, Z: abs(X - cx) < w[Z] - 1, 'sunstream'); tracks(cx, f, 'embersteel_grate')
    for z in range(6, 397, 16): [g.line((cx + s * 7, 5, z), (cx + s * 4, f - 1, z), 'dark_oak_log', .7) for s in (-1, 1)]; g.box(cx - 6, f - 1, z, cx + 6, f - 1, z, 'dark_oak_log[axis=x]'); g.line((cx - 6, 8, z), (cx + 5, f - 2, z), 'dark_oak_log'); g.line((cx + 6, 8, z), (cx - 5, f - 2, z), 'dark_oak_log'); [g.box(cx + s * 7, f, z, cx + s * 7, f + 3, z, 'embersteel_plate') or g.set(cx + s * 7, f + 4, z, 'stoke_lantern') for s in (-1, 1)]
    for i in range(50): x, z = cx + int(rng.integers(-13, 14)), int(rng.integers(0, 398)); h = int(rng.integers(3, 12)) if abs(x - cx) > 6 else 4; g.cone(x, 42 - h, z, .3, h + 1, 'slagstone', r2=1.8)
    for z in range(20, 397, 44): g.box(cx - 13, 5, z, cx - 11, 41, z + 2, 'sunfall') ; g.box(cx + 11, 5, z + 20, cx + 13, 41, z + 22, 'sunfall')
    def bucket(x, z): g.box(x - 1, f + 2, z - 1, x + 1, f + 4, z + 1, 'embersteel_plate'); g.box(x, f + 5, z, x, 41, z, 'chain'); g.set(x, f + 4, z, 'magma_block')
    def gate(x, z): g.box(x - 1, f + 1, z, x + 1, f + 5, z, 'iron_bars'); g.box(x - 1, f + 6, z, x + 1, f + 6, z, 'embersteel_plate')
    rows(cx, f, 20, (bucket, gate, bucket))
    # three: the melting hall of the kings, and at the end of it a wall
    cx, f = DRIFT[2], 8; g.box(72, 2, 0, 106, 45, 397, SOOTY); g.box(74, f + 1, 0, 104, 42, 397, 'air'); g.box(74, f, 0, 104, f, 397, mix(('soot_brick', 5), ('embersteel_plate', 1), ('magma_block', .4))); tracks(cx, f, 'embersteel_plate'); g.box(75, f, 0, 77, f, 397, 'sunstream'); g.box(101, f, 0, 103, f, 397, 'sunstream')
    for z in range(8, 397, 18):
        for s in (-1, 1): x = cx + 10 * s; g.box(x - 1, f + 1, z - 1, x + 1, 41, z + 1, 'soot_brick'); g.box(x - 1, f + 16, z - 1, x + 1, f + 17, z + 1, 'brass_plate'); g.line((x, 34, z), (cx + 3 * s, 42, z), 'embersteel_plate', 1); g.set(x - 2 * s, f + 7, z, 'stoke_lantern'); g.set(x - s, f + 7, z, 'embersteel_plate')
        x = 75 if z // 18 % 2 else 103; g.box(x - 1, f + 14, z + 7, x + 1, 42, z + 10, 'sunfall'); g.cyl(min(max(x, 76), 102), f + 12, z + 8, 3, 3, 'cut_copper', t=1)
    def press(x, z): g.box(x - 1, f + 1, z - 1, x + 1, f + 2, z + 1, 'embersteel_plate'); g.box(x - 1, f + 3, z - 1, x + 1, f + 5, z + 1, 'magma_block'); g.box(x, f + 6, z, x, 41, z, 'riveted_pipe[axis=y]')
    def boiler(x, z): g.box(x - 1, f + 1, z - 3, x + 1, f + 4, z + 3, 'riveted_pipe[axis=z]'); g.box(x - 1, f + 2, z - 1, x + 1, f + 5, z - 1, 'brass_plate')
    rows(cx, f, 18, (press, boiler, rock))
    for k, f in enumerate((8, 20, 8)): g.mark(f'point:drift_{k + 1}', DRIFT[k], f + 2, 388); g.mark(f'point:drift_{k + 1}_end', DRIFT[k], f + 2, 8); g.box(DRIFT[k] - 6, f + 1, 0, DRIFT[k] + 6, f + 8, 4, 'black_concrete'); g.box(DRIFT[k] - 6, f + 1, 393, DRIFT[k] + 6, f + 8, 397, 'black_concrete')


# --- smaller things that stand anywhere -------------------------------------------------------------------------------
@build('pump_house', size=(19, 22, 19), front='south')
def pump_house(g):
    c = 9; g.cyl(c, 0, c, 9, 1, SOOTY); g.tube(c, 1, c, 7, 7, SOOTY); g.dome(c, 8, c, 7, 'cut_copper', t=1, h=5); g.arch(c, 1, c + 7, 3, 4, 'palestone_brick', 'south', deep=2); g.cyl(c, 1, c, 2, 5, 'riveted_pipe[axis=y]'); g.cyl(c, 13, c, 1, 7, 'riveted_pipe[axis=y]'); g.set(c, 2, c + 3, 'heat_socket'); g.set(c, 1, c + 3, 'embersteel_plate'); g.set(c, 6, c, 'stoke_lantern')
    for x, z in ((c - 6, c), (c + 6, c)): g.set(x, 4, z, 'stoke_lantern')
    for i in (-1, 1): g.set(c + 5 * i, 1, c - 3, 'warm_stone'); g.set(c + 7 * i, 3, c, 'warm_window'); pipe(g, (c + 7 * i, 2, c), (c + 9 * i, 2, c))
    g.mark('chest:works', c, 1, c - 5); g.mark('mob:stoker', c - 4, 1, c + 1); g.mark('mob:cinderling', c + 4, 1, c + 2)


@build('mining_camp', size=(25, 14, 25), front='south')
def mining_camp(g):
    c = 12; g.where(0, 0, 0, 24, 0, 24, lambda X, Y, Z: np.hypot(X - c, Z - c) < 11.5 + np.sin(X * 1.3) + np.sin(Z * 1.7), mix(('ash', 4), ('slagstone', 2), ('gravel', 1)))
    for x, col in ((5, 'orange'), (18, 'brown')):
        for k in range(4): [g.box(x + s * k, 4 - k, 5, x + s * k, 4 - k, 10, f'{col}_wool') for s in (-1, 1)]
        g.box(x, 1, 5, x, 4, 5, 'spruce_fence'); g.set(x, 1, 7, 'red_bed[facing=north,part=head]'); g.set(x, 1, 8, 'red_bed[facing=north,part=foot]'); g.set(x + 1, 1, 9, 'lantern')
    g.set(c, 1, c, 'campfire[lit=true]'); [g.set(c + i, 1, c + j, 'stripped_spruce_log[axis=x]' if j else 'stripped_spruce_log[axis=z]') for i, j in ((-2, 0), (2, 0), (0, 2))]
    for i in range(40): x, z = 19 + g.rng.normal() * 2, 18 + g.rng.normal() * 2; g.set(x, 1 + abs(g.rng.normal()) * 1.6, z, mix(('slagstone', 4), ('embersteel_ore', 3)))
    g.market_stall(6, 1, 18, 'south', ('orange', 'white')); g.lamp_post(c + 4, 1, 4, lamp='stoke_lantern'); g.crates(4, 1, 13, 4, m='barrel'); g.mark('npc:ola', 6, 1, 16); g.mark('chest:mines', 16, 1, 14)


@build('warm_room', size=(15, 13, 13), front='south')
def warm_room(g):
    g.house(2, 0, 2, 12, 9, h=4, wall='soot_brick', roof='embersteel_plate', base='soot_brick', wood='spruce', frame='riveted_pipe', door='south', furnish=False, glass='warm_window'); g.box(3, 1, 3, 4, 1, 3, 'warm_stone_full'); g.set(10, 1, 3, 'smoker[facing=south,lit=true]'); g.box(5, 1, 4, 9, 1, 6, 'orange_carpet'); g.set(7, 1, 3, 'campfire[lit=true]'); g.set(11, 1, 7, 'red_bed[facing=north,part=head]'); g.set(11, 1, 8, 'red_bed[facing=north,part=foot]'); g.set(7, 4, 5, 'stoke_lantern'); g.set(3, 1, 7, 'barrel[facing=up]')
    g.mark('chest:homes', 3, 1, 8); g.mark('sign:PUBLIC WARM ROOM. Sit, thaw, put the lid back on the soup.', 9, 1, 8)


@build('listening_post', size=(13, 16, 13), front='south')
def listening_post(g):
    c = 6; g.cyl(c, 0, c, 5, 1, mix(('ash', 3), ('soot_brick', 2))); pipe(g, (c, 0, c - 2), (c, 11, c - 2)); g.ring(c, 8, c - 2, 3, 'embersteel_plate', t=1, axis='z'); g.line((c, 5, c - 2), (c + 1, 11, c - 2), 'embersteel_plate'); g.box(c - 1, 1, c + 1, c + 1, 1, c + 1, 'spruce_slab[type=bottom]'); g.set(c, 1, c - 1, 'orange_carpet'); g.lamp_post(c + 4, 1, c, lamp='stoke_lantern', arm='west'); g.set(c - 3, 1, c, 'barrel[facing=up]'); g.set(c - 3, 2, c, 'candle[candles=3,lit=true]')
    g.mark('sign:Somebody has worn a hollow in this pipe with their ear. Scratched underneath: 61 a minute. Then: 62.', c + 2, 1, c + 2); g.mark('chest:homes', c - 3, 1, c + 2); g.mark('point:listening_post', c, 1, c + 3)


@build('broken_lift', size=(17, 58, 17), front='south', base=(8, 40, 8))
def broken_lift(g):
    c, gy = 8, 40; g.box(1, 0, 1, 15, gy, 15, ROCK); g.box(5, 3, 5, 11, gy, 11, 'air'); g.box(5, 2, 5, 11, 2, 11, 'embersteel_plate')
    for x, z in ((4, 4), (12, 4), (4, 12), (12, 12)): g.box(x, 2, z, x, gy + 14, z, 'embersteel_plate')
    for y in range(6, gy, 8): g.set(4, y, 8, 'stoke_lantern'); g.box(5, y - 1, 5, 6 + y % 3, y - 1, 6, 'embersteel_grate')
    g.box(12, 3, 7, 12, gy, 9, 'soot_brick'); g.ladder(11, 3, 8, gy - 1, 'west'); g.box(12, gy + 1, 8, 12, gy + 3, 8, 'embersteel_plate'); g.set(11, gy + 3, 8, 'embersteel_plate'); g.box(9, gy, 5, 10, gy, 8, 'spruce_planks'); g.box(3, gy + 14, 3, 13, gy + 14, 13, 'embersteel_plate'); g.box(c, 18, c, c, gy + 13, c, 'chain'); g.box(6, 15, 6, 9, 15, 10, 'spruce_planks'); g.box(5, 3, 9, 7, 3, 11, 'cobweb'); g.cyl(c, gy + 15, c, 2, 2, 'cut_copper'); g.box(5, gy + 1, 12, 11, gy + 1, 12, 'iron_bars'); g.box(5, gy, 4, 12, gy, 4, 'soot_brick')
    g.mark('chest:mines', 6, 3, 6); g.mark('chest:works', 9, 3, 6); g.mark('mob:gimbal', 8, 3, 9); g.mark('sign:OUT OF ORDER. So is Harald.', 13, gy + 1, 13)


# --- scatter ----------------------------------------------------------------------------------------------------------
@prefab('trestle', size=(25, 14, 5))
def trestle(g):
    pipe(g, (0, 10, 2), (24, 10, 2))
    for x in (3, 12, 21): g.line((x, 0, 0), (x, 9, 1), 'dark_oak_log'); g.line((x, 0, 4), (x, 9, 3), 'dark_oak_log'); g.box(x, 5, 1, x, 5, 3, 'dark_oak_log[axis=z]'); g.box(x, 9, 1, x, 9, 3, 'embersteel_plate')
    g.set(12, 12, 2, 'stoke_lantern')


@prefab('slag_heap', size=(13, 8, 13))
def slag_heap(g): g.cone(6, 0, 6, 6, 7, mix(('slagstone', 5), ('scorched_slag', 3), ('slag_glass', 2), ('embersteel_ore', 1)), r2=1); g.erode(.25, 4)


@prefab('steam_vent', size=(7, 5, 7), base=(3, 0, 3))
def steam_vent(g): g.cyl(3, 0, 3, 3, 1, ROCK); g.ring(3, 1, 3, 2, 'slagstone', t=1); g.cyl(3, 0, 3, 1, 1, 'steam_grate'); g.set(1, 1, 3, 'magma_block'); g.set(3, 1, 1, 'air')


@prefab('icicle', size=(5, 16, 5), base=(2, 15, 2))
def icicle(g): h = 8 + int(g.rng.integers(0, 7)); g.cone(2, 15 - h, 2, .4, h + 1, mix(('packed_ice', 3), ('rime_ice', 2)), r2=2.2)


@prefab('old_cart', size=(9, 6, 7))
def old_cart(g): g.box(0, 0, 3, 8, 0, 3, 'rail[shape=east_west]'); g.box(2, 1, 1, 6, 3, 5, 'embersteel_plate'); g.box(3, 2, 2, 5, 4, 4, mix(('coal_block', 3), ('raw_iron_block', 1), ('slagstone', 1))); g.erode(.1, 3, above=2)


@prefab('chain_stump', size=(9, 12, 9))
def chain_stump(g): g.cyl(4, 0, 4, 3, 2, 'soot_brick'); chain(g, 4, 2, 10, 4, 'embersteel_plate', 1); g.box(6, 0, 4, 8, 1, 5, 'embersteel_plate')


@prefab('ember_spire', size=(9, 20, 9))
def ember_spire(g): g.cone(4, 0, 4, 4, 18, ramp(0, 18, 'slagstone', 'blackstone', 'magma_block', 'scorched_slag'), r2=.4); g.set(4, 18, 4, 'magma_block')


@prefab('basalt_organ', size=(11, 16, 9))
def basalt_organ(g):
    for x in range(1, 10):
        for z in range(1, 8): h = int(3 + 10 * max(0, 1 - ((x - 5) / 5.5) ** 2 - ((z - 4) / 5) ** 2) + g.rng.integers(0, 3)); g.box(x, 0, z, x, h, z, 'basalt[axis=y]') if (x - 5) ** 2 / 22 + (z - 4) ** 2 / 13 < 1 else None


@prefab('ice_spike', size=(9, 22, 9))
def ice_spike(g): g.line((4, 0, 4), (6, 19, 5), 'packed_ice', 1.2); g.cone(4, 0, 4, 3.4, 9, mix(('packed_ice', 3), ('blue_ice', 1), ('rime_ice', 1)), r2=1.5)


@prefab('frozen_cart', size=(9, 7, 7))
def frozen_cart(g): g.box(2, 1, 1, 6, 3, 5, 'spruce_planks'); g.box(3, 2, 2, 5, 3, 4, 'white_wool'); g.box(1, 0, 0, 7, 1, 6, 'snow_block'); g.box(3, 4, 2, 5, 4, 4, 'packed_ice'); g.set(4, 5, 3, 'packed_ice'); g.set(7, 2, 3, 'spruce_fence')


@prefab('buried_house', size=(13, 11, 11))
def buried_house(g): g.house(2, 0, 2, 10, 8, h=2, wall='white_terracotta', roof='spruce_planks', base='stone_bricks', smoke=False, furnish=False); g.where(0, 0, 0, 12, 4, 10, lambda X, Y, Z: Y < 1 + 2.4 * abs(np.sin(X * .6)) + 1.5 * (Z < 4), 'snow_block')


@prefab('waymark', size=(3, 6, 3))
def waymark(g): g.box(1, 0, 1, 1, 3, 1, 'palestone_brick_wall'); g.set(1, 4, 1, 'stoke_lantern'); g.set(1, 0, 1, 'palestone_brick')


@prefab('lampwood_tree', size=(13, 17, 11), base=(4, 0, 5))
def lampwood_tree(g):
    h = 8 + int(g.rng.integers(0, 4)); g.line((4, 0, 5), (7, h, 5), 'lampwood_log', .7); g.line((5, h - 3, 5), (9, h, 7), 'lampwood_log'); g.line((6, h - 2, 5), (8, h + 1, 3), 'lampwood_log')
    for x, y, z, r in ((8, h + 1, 5, 3.6), (9, h, 7, 2.6), (8, h + 2, 3, 2.6)): g._cloud(x, y, z, r, 'lampwood_leaves', .55)


@prefab('lampwood_giant', size=(25, 32, 23), base=(8, 0, 11))
def lampwood_giant(g):
    g.line((8, 0, 11), (13, 22, 11), 'lampwood_log', 2); [g.line((8, 1, 11), (8 + 6 * math.cos(a), 0, 11 + 6 * math.sin(a)), 'lampwood_log', .8) for a in (.5, 1.9, 3.2, 4.4, 5.6)]
    for a, y, l in ((.4, 15, 8), (2.4, 17, 6), (4.0, 18, 7), (5.5, 14, 8)): x, z = 12 + l * math.cos(a), 11 + l * math.sin(a); g.line((11, y, 11), (x, y + 5, z), 'lampwood_log', .8); g._cloud(x, y + 6, z, 5, 'lampwood_leaves', .5)
    g._cloud(14, 25, 11, 7, 'lampwood_leaves', .5)


@prefab('lampwood_fallen', size=(15, 5, 7))
def lampwood_fallen(g): g.line((1, 1, 2), (13, 1, 4), 'lampwood_log[axis=x]', 1); g.set(4, 3, 3, 'pale_moss'); g.set(8, 3, 3, 'brown_mushroom'); g._cloud(12, 2, 4, 2, 'lampwood_leaves', .8)


@prefab('lamp_shrine', size=(7, 7, 7))
def lamp_shrine(g): g.cyl(3, 0, 3, 3, 1, 'palestone_brick'); g.ring(3, 3, 3, 2, 'embersteel_plate', t=1, axis='z'); g.set(3, 3, 3, 'lamp_vein'); g.box(3, 1, 3, 3, 1, 3, 'palestone_brick'); [g.set(x, 1, 5, 'candle[candles=2,lit=true]') for x in (1, 3, 5)]


@prefab('shell_arch', size=(23, 17, 13), base=(11, 0, 6))
def shell_arch(g): g.where(0, 0, 0, 22, 16, 12, lambda X, Y, Z: ((d := np.sqrt((X - 11) ** 2 + (Y * 1.05) ** 2 + ((Z - 6) * 1.1) ** 2)) <= 11.2) & (d > 9.4) & (abs(Z - 6 - np.sin(X * .5)) < 3.4 + .5 * np.sin(Y * 1.3)), mix(('palestone', 6), ('smooth_quartz', 1)))


@prefab('shell_half', size=(19, 13, 19), base=(9, 1, 9))
def shell_half(g): g.where(0, 0, 0, 18, 12, 18, lambda X, Y, Z: ((d := np.sqrt((X - 9) ** 2 + (Y - 9) ** 2 * .9 + (Z - 9) ** 2)) <= 9.2) & (d > 7.6) & (Y < 6.5 + 2.6 * np.sin(np.arctan2(Z - 9, X - 9) * 5) + 1.4 * np.sin(np.arctan2(Z - 9, X - 9) * 9)), mix(('palestone', 6), ('smooth_quartz', 1)))


# --- between the places -----------------------------------------------------------------------------------------------
@build('great_pillar', size=(45, 150, 45), front='south', base=(22, 6, 22))
def great_pillar(g):
    """What holds the roof up. Nobody has ever asked it to."""
    c, rng = 22, g.rng; H = 149; r = lambda Y: 6.5 + 13 * np.exp(-Y / 11.) + 13 * np.exp((Y - H) / 13.); wob = lambda X, Y, Z: 1.8 * g.noise(X + Y * .5, Z - Y * .5, 8, 3) + 1.1 * np.sin(np.arctan2(Z - c, X - c) * 6 + Y * .07)
    g.where(0, 0, 0, 44, H, 44, lambda X, Y, Z: np.hypot(X - c, Z - c) + wob(X, Y, Z) < r(Y), ramp(0, H, 'slagstone', 'basalt', 'slagstone', 'blackstone', 'deepslate')); vein = lambda X, Y, Z: (np.hypot(X - c, Z - c) + wob(X, Y, Z) < r(Y)) & (np.hypot(X - c, Z - c) + wob(X, Y, Z) > r(Y) - 1.6) & (abs(np.sin(np.arctan2(Z - c, X - c) * 1.5 + Y * .045 + g.noise(X, Z, 9, 8))) < .06); g.where(0, 0, 0, 44, H, 44, vein, 'sunstream')
    y0 = 6   # a ledge walk with somebody's hut on it
    for k in range(96): a = k * .13; h = y0 + k // 3; R = float(r(h)) + .6; x, z = c + R * math.cos(a), c + R * math.sin(a); g.box(x - 1, h, z - 1, x + 1, h, z + 1, 'spruce_planks'); g.box(x - 1, h + 1, z - 1, x + 1, h + 3, z + 1, 'air'); g.set(c + (R + 2) * math.cos(a), h + 1, c + (R + 2) * math.sin(a), 'spruce_fence') if k % 2 else None; g.set(c + (R - 1) * math.cos(a), h + 3, c + (R - 1) * math.sin(a), 'stoke_lantern') if k % 9 == 4 else None
    a = 96 * .13; h = y0 + 32; x, z = round(c + 12 * math.cos(a)), round(c + 12 * math.sin(a)); g.cyl(x, h, z, 5, 1, 'spruce_planks'); pol(g, x, z, 4.4, 5.4, h + 1, h + 1, 'spruce_fence'); g.cyl(x, h + 1, z, 4, 3, 'air'); g.cone(x, h + 5, z, 6, 5, 'cut_copper'); [g.box(x + p, h + 1, z + q, x + p, h + 4, z + q, 'spruce_log') for p, q in ((4, 0), (-4, 0), (0, 4), (0, -4))]; g.set(x, h + 4, z, 'stoke_lantern'); g.mark('chest:works', x + 2, h + 1, z + 2); g.mark("sign:Look back. That is home, the bright thing.", x - 2, h + 1, z + 2)


@build('hanging_house', size=(27, 60, 27), front='south', base=(13, 59, 13))
def hanging_house(g):
    """Somebody wanted to live nearer to the roof, and further from the neighbours."""
    c, fl = 13, 12; g.cone(c, 50, c, 3, 10, 'slagstone', r2=9); chain(g, c, fl + 16, 52, c, 'embersteel_plate', 1); g.cyl(c, fl, c, 9, 1, 'lampwood_planks'); g.cone(c, fl - 7, c, 1, 7, mix(('soot_brick', 3), ('slagstone', 2)), r2=8.5); pol(g, c, c, 8.4, 9.4, fl + 1, fl + 1, 'spruce_fence'); g.house(c - 6, fl, c - 5, c + 5, c + 4, h=4, wall=('white_terracotta', 'orange_terracotta', 'lampwood_planks')[int(g.rng.integers(0, 3))], roof='cut_copper', base='soot_brick', wood='spruce', frame='dark_oak_log', door='south', glass='warm_window'); g.cyl(c, fl + 13, c, 2, 3, 'embersteel_plate')
    for i in range(6): x, z = at(c, c, 8, i * TAU / 6 + .5); g.box(x, fl - 5 - i % 3 * 2, z, x, fl - 1, z, 'chain'); g.set(x, fl - 6 - i % 3 * 2, z, 'stoke_lantern')
    g.sphere(c, fl - 9, c, 2, 'warm_window'); g.set(c, fl - 9, c, 'lamp_core'); g.mark('chest:homes', c + 2, fl + 1, c - 2); g.mark('mob:pipe_cat', c, fl + 1, c + 1)


@build('geyser_field', size=(37, 14, 37), front='south', base=(18, 3, 18))
def geyser_field(g):
    c, gy = 18, 3; pol(g, c, c, 0, 18, gy, gy, mix(('scorched_slag', 3), ('smooth_sandstone', 2), ('slagstone', 2), ('ash', 1)), lambda d, a, Y: d < 15 + 2 * np.sin(a * 5))
    for i, (x, z, r) in enumerate(((c, c, 4), (8, 11, 3), (27, 9, 3), (11, 28, 3), (28, 27, 3))): [g.ring(x, gy + 1 + k, z, r - k * .8, ('smooth_sandstone', 'orange_terracotta', 'yellow_terracotta')[(i + k) % 3], t=1) for k in range(2)]; g.cyl(x, gy, z, r - 1, 1, 'sunstream'); g.cyl(x, gy, z, 1, 1, 'geyser'); g.box(x - 1, gy + 1, z + r - 1, x + 1, gy + 2, z + r + 1, 'air')
    for i in range(7): x, z = at(c, c, 12, i * .9 + .2); g.cone(x, gy + 1, z, 1.6, 3 + i % 3 * 2, 'smooth_sandstone', r2=.4)


@build('sun_spring', size=(33, 26, 33), front='south', base=(16, 4, 16))
def sun_spring(g):
    c, gy = 16, 4; pol(g, c, c, 0, 15, gy, gy, 'pale_moss', lambda d, a, Y: d < 13 + 2 * np.sin(a * 4)); pol(g, c, c, 0, 7, gy, gy, 'sunstream', lambda d, a, Y: d < 5 + np.sin(a * 3)); g.where(6, gy, c, 26, gy, 32, lambda X, Y, Z: abs(X - c - 3 * np.sin(Z * .35)) < 1.6, 'sunstream')
    for i in range(3): a = i * 2.1 + .3; x, z = at(c, c, 9, a); g.line((x, gy + 1, z), (x + 2 * math.cos(a), gy + 12 + i * 2, z + 2 * math.sin(a)), 'lampwood_log', 1); g._cloud(round(x + 2 * math.cos(a)), gy + 14 + i * 2, round(z + 2 * math.sin(a)), 5, 'lampwood_leaves', .5)
    g.sphere(c - 1, gy + 1, c - 5, 3, 'palestone'); g.box(c - 2, gy + 1, c - 3, c, gy + 3, c - 1, 'sunfall'); [g.set(*(lambda p: (p[0], gy + 1, p[1]))(at(c, c, 8 + i % 4, i * .7)), ('glow_lichen_x' if False else ('sunwort_x' if False else ('dandelion', 'orange_tulip', 'allium', 'white_tulip')[i % 4]))) for i in range(22) if g.free(*(lambda p: (p[0], gy + 1, p[1]))(at(c, c, 8 + i % 4, i * .7)))]
    g.mark('mob:lantern_snail:2', c + 8, gy + 1, c + 3); g.box(c + 6, gy + 1, c + 7, c + 9, gy + 1, c + 7, 'spruce_slab[type=bottom]')


@build('stone_hand', size=(31, 40, 25), front='south', base=(15, 5, 12))
def stone_hand(g):
    """A hand out of the ground, open, holding a lamp. The rest of the king is further down."""
    c, z = 15, 12; ST = mix(('palestone_brick', 4), ('palestone', 4), ('light_gray_concrete', 1)); g.cone(c, 0, z, 8, 8, ST, r2=6); g.where(c - 9, 6, z - 5, c + 9, 20, z + 5, lambda X, Y, Z: ((X - c) / 8.5) ** 2 + ((Z - z) / 3.6) ** 2 < 1, ST)
    for i, (x, h, t) in enumerate(((-7, 12, -3), (-2.5, 16, -1), (2.5, 15, 1), (7, 11, 3))): g.line((c + x, 19, z), (c + x + t, 19 + h * .55, z), ST, 1.9); g.line((c + x + t, 19 + h * .55, z), (c + x + t * 1.3, 19 + h, z + 4), ST, 1.6)
    g.line((c + 8, 10, z), (c + 13, 18, z + 2), ST, 2); g.line((c + 13, 18, z + 2), (c + 13, 23, z + 4), ST, 1.6); g.sphere(c, 22, z + 5, 3, 'warm_window'); g.sphere(c, 22, z + 5, 1, 'lamp_core'); g.box(c - 3, 18, z + 2, c + 3, 18, z + 7, ST)
    g.box(c - 6, 18, z + 3, c - 3, 18, z + 6, ST); g.box(c - 4, 5, z + 6, c - 4, 18, z + 6, ST); g.box(c - 4, 6, z + 7, c - 4, 18, z + 7, 'ladder[facing=south]')
    g.mark("sign:H. OSTER THE FIRST. He asked for a large one.", c + 6, 6, z + 7); g.mark('chest:royal', c - 5, 19, z + 4); g.set(c - 9, 5, z + 6, 'geyser')


def cellar(g, x, y, z, wall, floor, light, w=9, l=9, h=6):
    """One room under the ground, lit."""
    g.hollow(x, y, z, x + w + 1, y + h + 1, z + l + 1, wall, floor=floor); g.box(x + 1, y + 1, z + 1, x + w, y + h, z + l, 'air'); [g.set(x + p, y + h - 1, z + q, light) for p, q in ((2, 2), (w - 1, l - 1))]; [g.set(x + p, y + h, z + q, 'chain') for p, q in ((2, 2), (w - 1, l - 1))]


def stuffed(g, x0, y, z0, x1, z1, things, tall='brass_plate'):
    """Things along the walls, a pillar in each corner, the middle and every way in left free."""
    solid = lambda x, z: not g.free(x, y, z); keep = [m['p'] for m in g.marks]
    for n, (x, z) in enumerate([(x, z) for x in range(x0, x1 + 1) for z in (z0, z1)] + [(x, z) for z in range(z0 + 1, z1) for x in (x0, x1)]):
        dx, dz = (x == x1) - (x == x0), (z == z1) - (z == z0)
        if solid(x, z) or (dx and not solid(x + dx, z)) or (dz and not solid(x, z + dz)) or any(abs(x - a) + abs(z - c) < 2 and b == y for a, b, c in keep): continue
        if dx and dz: g.box(x, y, z, x, y + 3, z, tall); g.soft(x, y + 4, z, 'stoke_lantern'); continue
        if n % 3 == 2: continue
        t = things[n % len(things)]; g.set(x, y, z, t); g.set(x, y + 1, z, things[(n // 3) % len(things)]) if n % 4 == 1 else None


@build('dead_boiler', size=(43, 38, 33), front='south', base=(21, 16, 16))
def dead_boiler(g):
    """A boiler the size of a church that rolled down here. Its firebox has a cellar, and somebody stokes it."""
    gy = 16; c = 21; g.where(6, gy, 4, 36, gy + 18, 28, lambda X, Y, Z: (np.hypot(Y - gy - 6, Z - 16) <= 9.2) & (Y > gy), mix(('embersteel_plate', 5), ('riveted_pipe[axis=x]', 3), ('cut_copper', 1))); g.where(8, gy + 1, 6, 34, gy + 16, 26, lambda X, Y, Z: (np.hypot(Y - gy - 6, Z - 16) <= 7.6) & (Y > gy), 'air'); g.box(6, gy, 6, 36, gy, 26, 'embersteel_grate')
    for x in range(6, 37, 6): g.ring(x, gy + 6, 16, 10, 'brass_plate', t=1, axis='x'); 
    g.box(5, gy, 5, 37, gy, 27, None) if False else None; g.cone(12, gy + 14, 16, 3, 14, 'riveted_pipe[axis=y]', r2=2); smoke(g, 12, gy + 28, 16); g.box(19, gy + 1, 22, 23, gy + 4, 28, 'air'); g.arch(21, gy + 1, 25, 5, 5, 'soot_brick', 'south'); [g.set(x, gy + 11, 16, 'stoke_lantern') for x in (12, 21, 30)]; g.box(30, gy + 1, 11, 33, gy + 3, 20, mix(('coal_block', 3), ('barrel', 1)))
    # below: three rooms, one after the other
    W = mix(('soot_brick', 5), ('slagstone', 2)); g.box(2, 0, 2, 40, gy - 1, 30, ROCK); cellar(g, 5, 2, 11, W, 'soot_brick', 'stoke_lantern'); cellar(g, 17, 2, 6, W, 'embersteel_grate', 'stoke_lantern', 9, 17, 9); cellar(g, 29, 2, 11, W, 'brass_plate', 'stoke_lantern', 8, 8, 6); g.box(15, 3, 15, 18, 5, 16, 'air'); g.box(26, 3, 15, 30, 5, 16, 'air')
    [g.set(9, 3 + i, 12, 'x') if False else None for i in range(2)]; g.box(8, 3, 13, 8, gy, 13, 'air'); g.box(7, 3, 13, 7, gy + 2, 13, W); g.ladder(8, 3, 13, gy, 'east'); g.box(19, 2, 9, 25, 2, 21, 'embersteel_grate'); [g.box(x, 3, z, x, 8, z, 'riveted_pipe[axis=y]') for x in (19, 25) for z in (9, 21)]; g.box(21, 3, 22, 23, 6, 23, 'magma_block'); g.set(22, 3, 21, 'heat_socket')
    g.mark('mob:cinderling', 10, 3, 17); g.mark('mob:stoker', 22, 3, 14); g.mark('mob:gimbal', 22, 3, 18); g.mark('chest:works', 36, 3, 18); g.mark('chest:royal', 36, 3, 14); g.mark("sign:Warm all winter. Do not tell the Works.", 32, 3, 18)
    stuffed(g, 30, 3, 12, 37, 19, ('brass_plate', 'barrel[facing=up]', 'cut_copper', 'barrel[facing=south]', 'chamber_gauge', 'raw_gold_block')); stuffed(g, 6, 3, 12, 14, 20, ('coal_block', 'barrel[facing=up]', 'slagstone', 'embersteel_ore', 'coal_block'), 'riveted_pipe[axis=y]')


@build('ice_cellar', size=(41, 40, 33), front='south', base=(20, 18, 16))
def ice_cellar(g):
    """A house of the old kingdom, buried to the chimney, and what lies under it."""
    gy = 18; W = mix(('rime_brick', 5), ('packed_ice', 2)); g.box(2, 0, 2, 38, gy - 1, 30, mix(('packed_ice', 3), ('snow_block', 2), ('stone', 2))); g.house(12, gy, 8, 28, 20, h=5, wall='white_terracotta', roof='oster_tiles', base='rime_brick', wood='spruce', frame='dark_oak_log', door='south', glass='rime_glass', smoke=False)
    g.where(0, gy, 0, 40, gy + 7, 32, lambda X, Y, Z: (Y - gy < 1.5 + 4.5 * np.clip((Z * -1 + 13) / 12., 0, 1) + 1.6 * np.sin(X * .5)) & (Z < 9), 'snow_block'); [g.cone(x, gy + 1, z, 2, 9 + x % 5, 'packed_ice', r2=.4) for x, z in ((5, 24), (35, 22), (33, 6))]
    cellar(g, 4, 3, 10, W, 'rime_brick', 'soul_lantern'); cellar(g, 16, 1, 5, W, 'packed_ice', 'soul_lantern', 9, 19, 10); cellar(g, 28, 3, 10, W, 'rime_brick', 'soul_lantern', 8, 8); g.box(14, 4, 14, 17, 6, 15, 'air'); g.box(14, 3, 14, 18, 3, 15, 'rime_brick'); g.box(25, 4, 14, 29, 6, 15, 'air'); g.box(24, 3, 14, 28, 3, 15, 'rime_brick'); [g.box(x, 2, z, x, 2, z, 'rime_brick') for x in (18, 24) for z in (13, 16)]
    g.box(18, 2, 14, 18, 2, 15, 'rime_brick_slab[type=bottom]'); g.box(24, 2, 14, 24, 2, 15, 'rime_brick_slab[type=bottom]'); g.box(13, 4, 12, 13, gy, 12, 'air'); g.box(14, 4, 12, 14, gy + 2, 12, W); g.ladder(13, 4, 12, gy - 1, 'west'); [g.cone(x, 2, z, 1, h, 'blue_ice', r2=.3) for x, z, h in ((18, 8, 5), (24, 21, 6), (19, 22, 4))]
    g.box(20, 2, 7, 22, 4, 8, 'blue_ice'); g.set(21, 5, 7, 'red_wool'); g.mark('mob:dripper', 9, 4, 17); g.mark('mob:rime_crab', 21, 2, 18); g.mark('mob:snuffer', 21, 2, 12); g.mark('chest:cold', 35, 4, 18); g.mark('chest:royal', 35, 4, 13); g.mark("sign:They put the good plates down here in case. Nobody has ever come back for the good plates.", 31, 4, 18)
    stuffed(g, 29, 4, 11, 36, 18, ('decorated_pot', 'barrel[facing=up]', 'oster_tiles', 'decorated_pot', 'chiseled_bookshelf', 'blue_ice'), 'blue_ice'); stuffed(g, 5, 4, 11, 13, 19, ('barrel[facing=up]', 'packed_ice', 'barrel[facing=south]', 'decorated_pot', 'snow_block'), 'rime_brick')


@build('moth_chapel', size=(39, 44, 41), front='south', base=(19, 18, 20))
def moth_chapel(g):
    """The Listeners had a chapel once. The moths have it now, and are more regular."""
    gy = 18; c = 19; W = mix(('palestone_brick', 6), ('palestone', 2), ('pale_moss', 1)); hall(g, 11, gy, 10, 27, 32, 9, W, 'soot_tiles', 'z', glass='orange_stained_glass', trim='palestone', floor='palestone_brick'); g.box(17, gy + 1, 32, 21, gy + 6, 32, 'air'); g.arch(c, gy + 1, 32, 5, 6, 'palestone', 'south'); g.ring(c, gy + 11, 33, 3, 'brass_plate', t=1, axis='z'); g.cyl(c, gy + 11, 9, 0, 1, 'palestone')
    g.cyl(c, gy, 8, 4, 26, W, t=1); g.cyl(c, gy + 1, 8, 3, 24, 'air'); g.cone(c, gy + 26, 8, 5, 11, 'soot_tiles'); g.sphere(c, gy + 20, 8, 2, 'lamp_vein'); [g.box(x, gy + 1, z, x + 3, gy + 1, z, 'spruce_stairs[facing=south]') for x in (13, 22) for z in (18, 21, 24, 27)]; g.box(c - 2, gy + 1, 12, c + 2, gy + 1, 13, 'palestone_brick'); g.set(c, gy + 2, 12, 'candle[candles=4,lit=true]')
    g.box(2, 0, 4, 36, gy - 1, 36, ROCK); M = mix(('palestone_brick', 4), ('bookshelf', 1), ('palestone', 2)); cellar(g, 4, 3, 14, M, 'palestone', 'stoke_lantern'); cellar(g, 15, 2, 12, M, 'pale_moss', 'stoke_lantern', 9, 16, 9); cellar(g, 26, 3, 16, M, 'palestone_brick', 'stoke_lantern', 8, 8); g.box(13, 4, 18, 16, 6, 19, 'air'); g.box(13, 3, 18, 16, 3, 19, 'palestone'); g.box(24, 4, 20, 27, 6, 21, 'air'); g.box(23, 3, 20, 27, 3, 21, 'palestone'); g.box(17, 3, 18, 17, 3, 19, 'palestone_brick_slab[type=bottom]')
    g.box(12, 4, 15, 12, gy, 15, 'air'); g.box(13, 4, 15, 13, gy + 2, 15, M); g.ladder(12, 4, 15, gy - 1, 'west'); g.sphere(20, 8, 20, 2, 'white_wool'); [g.sphere(x, y, z, 1, 'white_wool') for x, y, z in ((17, 9, 15), (23, 9, 26), (18, 10, 25))]; g.mark('mob:snuffer', 8, 4, 19); g.mark('mob:snuffer', 20, 3, 24); g.mark('chest:archive', 32, 4, 23); g.mark('chest:temple', 32, 4, 19); g.mark("sign:Four notes. Then they stop, and wait, and look up.", 28, 4, 23)
    stuffed(g, 27, 4, 17, 34, 24, ('bookshelf', 'candle[candles=3,lit=true]', 'decorated_pot', 'white_wool', 'bookshelf', 'yellow_wool'), 'palestone'); stuffed(g, 5, 4, 15, 13, 23, ('white_wool', 'bookshelf', 'candle[candles=2,lit=true]', 'barrel[facing=up]', 'palestone'), 'bookshelf')


@prefab('light_lily', size=(9, 13, 9), base=(4, 0, 4))
def light_lily(g): g.line((4, 0, 4), (5, 8, 4), 'lampwood_log'); [g.line((5, 8, 4), (5 + 3 * math.cos(a), 11, 4 + 3 * math.sin(a)), 'warm_window') for a in (0, 1.05, 2.1, 3.14, 4.2, 5.25)]; g.set(5, 9, 4, 'lamp_core')
@prefab('ember_crystal', size=(11, 15, 11), base=(5, 0, 5))
def ember_crystal(g): [g.line((5, 0, 5), (5 + r * math.cos(a), h, 5 + r * math.sin(a)), m, w) for a, r, h, m, w in ((0, 1, 13, 'slag_glass', 1.3), (1.5, 4, 8, 'orange_stained_glass', .8), (3.4, 4, 9, 'slag_glass', .8), (5, 4, 6, 'red_stained_glass', .8))]; g.sphere(5, 0, 5, 2, 'magma_block')
@prefab('little_geyser', size=(5, 4, 5), base=(2, 1, 2))
def little_geyser(g): g.cyl(2, 1, 2, 2, 1, 'smooth_sandstone'); g.set(2, 1, 2, 'geyser'); g.ring(2, 2, 2, 2, 'orange_terracotta', t=1); g.set(2, 2, 4, 'air')


# --- where everything stands ------------------------------------------------------------------------------------------
site('stoke', 'Stoke', 0, 0, y=112, pad=14, icon='city', hint='Six streets down, one lamp.', safe=True, known=True)
site('royal_mines', 'The Royal Mines', 480, 306, y=112, pad=16, icon='mine', hint='Follow the smoke north-west. Something down there coughs.')
site('first_furnace', 'The First Furnace', 560, 248, y=112, pad=14, icon='tower', hint='A chimney a hundred paces high, and cold.')
site('forbidden_archives', 'The Forbidden Archives', 620, 97, y=112, pad=14, icon='book', hint='Cracked circles mark the way through the pale wood.')
site('the_tap', 'The Tap', 690, 148, y=112, pad=12, icon='pipe', hint='A pipe nobody in Stoke built.')
site('kings_stair', "The King's Stair", 720, 22, y=117, pad=14, icon='stairs', hint='Four hundred steps and a door.')
site('sunkeepers_temple', "The Sunkeeper's Temple", 850, 184, y=112, pad=16, icon='sun', hint='The chain goes south. Somebody holds the other end.')

site('winter_garden', 'The Winter Garden', 430, 356, y=112, pad=14, icon='flower', hint='Blue glass in the cold north. Somebody kept the roses.')
site('long_drift', 'The Long Drift', 300, 278, y=34, pad=0, icon='mine', hint='Shift Nine drove it. Nobody drove it back.')

repeat('great_pillar', every=17, zones=['hollow', 'glow', 'shells', 'slagmoor', 'rime', 'lampwood'], chance=.75)
repeat('hanging_house', every=15, zones=['hollow', 'glow', 'shells', 'slagmoor', 'lampwood'], chance=.6, y='roof')
repeat('geyser_field', every=13, zones=['hollow', 'glow', 'slagmoor', 'shells'], chance=.7)
repeat('sun_spring', every=16, zones=['lampwood', 'shells', 'slagmoor'], chance=.6)
repeat('stone_hand', every=26, zones=['shells', 'slagmoor', 'lampwood'], chance=.6)
repeat('dead_boiler', every=19, zones=['hollow', 'glow', 'slagmoor'], chance=.65)
repeat('ice_cellar', every=15, zones=['rime'], chance=.7)
repeat('moth_chapel', every=18, zones=['lampwood', 'shells'], chance=.65)
repeat('pump_house', every=16, zones=['hollow', 'glow', 'shells', 'slagmoor'], chance=.6)
repeat('mining_camp', every=18, zones=['hollow', 'glow', 'slagmoor'], chance=.55)
repeat('warm_room', every=15, zones=['rime', 'lampwood', 'slagmoor', 'hollow'], chance=.6)
repeat('listening_post', every=17, zones=['lampwood', 'shells', 'hollow'], chance=.55)
repeat('broken_lift', every=20, zones=['glow', 'shells', 'slagmoor', 'rime'], chance=.5)


# --- repairs over the finished plans, relative to the base cell: rails at open edges, legs, chains and lamps (tools/holes.py, tools/light.py) ---
from patch import patch  # noqa: E402
from wk import cur  # noqa: E402

patch(cur, {
    'first_furnace': {'soot_brick_slab[type=double]': '27,1,11:27,1,12'},
    'forbidden_archives': {'spruce_slab[type=double]': '-4,69,4:-3,69,4 -3,69,3',
        'palestone_brick': '-26,8,-2:-24,8,-2 -26,8,-1:-24,8,-1 -26,8,1:-24,8,1 -25,8,-6:-23,8,-6 -25,8,-5:-23,8,-5 -25,8,2:-24,8,2 -25,8,3:-23,8,3 -25,8,5:-23,8,5 -25,8,6:-23,8,6'},
    'hanging_house': {'air': '0,-46,9',
        'riveted_pipe[axis=y]': '0,-59,11:0,-45,11',
        'ladder[facing=north]': '0,-59,10:0,-46,10',
        'stoke_lantern': '0,-44,11'},
    'moth_chapel': {'chain': '1,-7,0'},
    'royal_mines': {'soot_brick_slab[type=double]': '-19,1,-34 -2,-41,-34',
        'soot_brick': '-16,1,-22:-16,2,-22'},
    'stoke': {'iron_bars': '-57,28,0:-57,29,0 -56,29,0:-56,29,3 -56,30,0:-56,30,3 -51,21,35:-50,21,35 -50,21,34:-48,21,34 -48,21,33:-47,21,33 -47,21,32:-46,21,32 -46,116,-22:-46,116,-20 '
        '-46,117,-22:-46,117,-18 -46,118,-19:-46,118,-17 -46,119,-17 -45,11,31:-44,11,31 -44,11,30:-42,11,30 -44,111,-34:-44,112,-34 -44,111,-33:-44,112,-33 -44,122,-6:-44,122,-4 '
        '-44,123,-6:-44,123,-4 -43,110,-36:-43,111,-36 -43,110,-35:-43,111,-35 -43,122,-4:-43,123,-4 -43,122,-3:-43,123,-3 -43,123,-2:-43,124,-2 -43,123,-1:-43,124,-1 -42,11,29 '
        '-42,109,-38:-42,110,-38 -42,109,-37:-42,110,-37 -42,123,-1:-42,124,-1 -41,108,-39:-41,109,-39 -29,1,-127:-29,2,-127 -28,1,-134:-28,1,-131 -28,1,-128:-24,1,-128 '
        '-28,1,-127:-28,1,-125 -28,2,-128:-24,2,-128 -28,2,-127:-28,2,-125 -28,133,-6:-25,133,-6 -28,133,6:-25,133,6 -27,0,-125:-27,2,-125 -27,133,-9:-24,133,-9 '
        '-27,133,9:-24,133,9 -25,1,-26:-24,1,-26 -25,1,-25 -25,5,-194:-25,5,-192 -25,133,-5:-23,133,-5 -25,133,5:-23,133,5 -24,1,-134:-24,1,-131 -24,1,-127:-24,2,-127 '
        '-24,1,-27:-23,1,-27 -24,133,-8:-22,133,-8 -24,133,8:-22,133,8 -23,1,-127:-23,2,-127 -13,84,-62:-9,84,-62 -13,84,-61 -13,88,-65:-11,88,-65 -13,89,-65 -12,87,-65:-11,87,-65 '
        '-11,87,-66:-9,87,-66 -10,86,-66:-9,86,-66 -8,133,-27:-8,133,-24 -7,133,-24:-7,133,-22 -6,133,-29:-6,133,-28 -5,84,-67:-3,84,-67 -5,84,-63:-1,84,-63 -5,84,-62 -5,85,-67 '
        '-5,133,-28:-5,133,-25 -4,83,-67:-1,83,-67 -4,133,-25:-4,133,-23 -2,82,-67:1,82,-67 0,81,-67:3,81,-67 1,84,-63:5,84,-63 2,80,-67:5,80,-67 4,79,-67:5,79,-67 5,84,-62 '
        '5,133,-25:5,133,-23 6,133,-28:6,133,-25 7,77,-67:10,77,-67 7,78,-67:8,78,-67 8,133,-24:8,133,-22 9,76,-67:10,76,-67 9,84,-62:13,84,-62 9,133,-27:9,133,-24 '
        '10,136,11:10,136,13 10,137,11:10,137,13 11,136,10:11,137,10 11,136,11:11,137,11 11,137,9:11,138,9 13,84,-61 13,138,-2:13,138,0 14,21,53:16,21,53 14,138,0 '
        '15,133,-18:16,133,-18 16,133,-19:17,133,-19 17,133,-20:18,133,-20 18,133,-21 19,31,68:21,31,68 20,73,-64:20,73,-63 21,31,67:24,31,67 21,70,-64:23,70,-64 '
        '21,71,-64:22,71,-64 21,73,-63:23,73,-63 22,133,-7:24,133,-7 22,133,7:24,133,7 23,1,27:24,1,27 23,10,32:23,11,32 23,69,-64:24,69,-64 23,73,-62:24,73,-62 '
        '23,133,-4:25,133,-4 23,133,4:25,133,4 24,1,26:25,1,26 24,10,32:24,11,32 24,31,66:26,31,66 24,68,-63:24,69,-63 24,133,-8:27,133,-8 24,133,8:27,133,8 25,1,25 '
        '25,11,31:25,12,31 25,11,32 25,35,58:25,36,58 25,68,-63:25,69,-63 25,76,58:25,77,58 25,113,44:27,113,44 25,113,45 25,133,-5:28,133,-5 25,133,5:28,133,5 26,12,30:26,13,30 '
        '26,12,31 26,31,65:29,31,65 26,35,57:26,36,57 26,35,58:26,36,58 26,67,-62:26,68,-62 26,77,58:26,78,58 27,36,57:27,37,57 27,64,-56 27,67,-62:27,68,-62 27,78,57:27,79,57 '
        '28,37,56:28,38,56 28,66,-61:28,67,-61 28,78,56:28,79,56 28,78,57:28,79,57 28,133,-6:29,133,-6 28,133,6:29,133,6 29,31,64:31,31,64 29,37,55:29,38,55 29,37,56:29,38,56 '
        '29,64,-55 29,66,-61:29,67,-61 29,79,56:29,80,56 30,11,-41:31,11,-41 30,11,-40 30,38,55:30,39,55 30,64,-59:30,65,-59 30,79,55:30,80,55 30,79,56:30,80,56 '
        '31,11,-42:32,11,-42 31,31,63:33,31,63 31,39,54:31,40,54 32,11,-44:33,11,-44 32,11,-43 32,39,53:32,40,53 32,39,54:32,40,54 32,63,-58:32,65,-58 32,64,-53 32,64,53 33,11,-45 '
        '33,31,62:35,31,62 33,40,53:33,41,53 33,63,-58:33,64,-58 33,63,-57:33,64,-57 34,21,-46:35,21,-46 34,40,52:34,41,52 34,40,53:34,41,53 34,64,-52 34,64,52 35,21,-48:36,21,-48 '
        '35,21,-47 35,31,61:36,31,61 35,41,51:35,42,51 36,21,-49:37,21,-49 36,31,60:38,31,60 36,41,50:36,42,50 36,41,51:36,42,51 36,69,53:36,70,53 36,73,53:37,73,53 37,21,-50 '
        '37,42,50:37,43,50 37,68,52:37,69,52 37,73,54:37,73,55 38,43,49:38,44,49 38,67,51:38,68,51 38,68,52 38,85,49:38,86,49 39,44,48:39,45,48 39,86,48:39,87,48 40,44,47:40,45,47 '
        '40,44,48:40,45,48 40,86,47:40,87,47 40,86,48:40,87,48 41,45,46:41,46,46 41,87,46:41,88,46 42,46,45:42,47,45 42,88,45:42,89,45 44,93,41:44,93,44 45,93,40:46,93,40 45,93,41 '
        '47,98,34:47,99,34 48,53,-39:48,53,-36 48,97,34:48,99,34 50,47,-33:50,48,-33 50,47,-32:50,48,-32 50,48,-35:50,49,-35 50,48,-34:50,49,-34 50,53,-34:52,53,-34 '
        '50,96,32:50,97,32 51,43,-25:51,44,-25 51,44,-27:51,45,-27 51,44,-26:51,45,-26 52,53,-35 52,63,-40:53,63,-40 52,64,-34 53,21,14:53,21,16 53,63,-41:54,63,-41 53,64,-32 '
        '55,55,32:55,56,32 56,54,30:56,55,30 56,54,31:56,55,31 56,55,32',
        'embersteel_plate': '-57,27,0 -56,28,0:-56,28,3 -29,0,-127:-28,0,-127 -28,0,-126 -27,-1,-125 -27,0,-128:-25,0,-128 -27,132,-9:-24,132,-9 -27,132,9:-24,132,9 -25,0,-26:-24,0,-26 -25,0,-25 '
        '-24,0,-127:-23,0,-127 -23,0,-27 -23,132,-8:-22,132,-8 -23,132,8:-22,132,8 -6,132,-29 -5,132,-28:-5,132,-26 -4,132,-25:-4,132,-23 8,132,-23:8,132,-22 9,132,-27:9,132,-24 '
        '15,132,-18 16,132,-19 17,132,-20 18,132,-21 23,0,27 23,132,-4:25,132,-4 23,132,4:25,132,4 24,0,26:25,0,26 25,0,25 25,33,58:25,34,58 25,75,58 26,34,57:27,34,57 26,76,58 '
        '26,132,-5:28,132,-5 26,132,5:28,132,5 27,35,57 27,63,-56 27,76,57:27,77,57 28,35,56:28,36,56 28,77,56 29,36,55:30,36,55 29,63,-55 29,78,56 29,132,-6 29,132,6 30,37,55 '
        '30,63,-59 30,78,55 31,37,54:31,38,54 32,38,53:33,38,53 32,62,-58 32,63,-53 32,63,53 33,39,53 33,62,-57 34,39,52 34,63,-52 34,63,52 35,39,51:35,40,51 36,40,50:37,40,50 '
        '36,72,53 37,41,50 37,72,54:37,72,55 38,41,49:38,42,49 38,83,49:38,84,49 39,42,48:39,43,48 39,84,48:39,85,48 40,43,47 40,85,47 41,43,46:41,44,46 41,85,46:41,86,46 '
        '42,44,45:42,45,45 42,86,45:42,87,45 47,97,34 48,96,34 50,95,32 52,63,-34 53,63,-32',
        'soot_brick_slab[type=double]': '-58,1,2',
        'lamps lantern spruce_fence': '-35,-83,31,we 16,-41,63,h7 30,1,-54,ws -39,-97,-32,h7 -30,1,-192,ww -40,-83,4,h7 -16,1,-136,we 49,-2,-124,p 3,138,-3,h0 16,-97,-47,h7 37,-83,2,h5 -30,-55,37,h0 '
        '-7,-97,-50,h7 -28,-83,31,h7 55,-27,6,ws 18,-97,46,h7 -1,5,-29,h7 59,-83,-2,ww -9,-55,40,h7 51,-13,-10,h6 17,-27,-37,h7 -10,-69,40,h7 8,-13,40,h7 -21,-97,46,ws '
        '17,-55,-36,h7 45,-55,0,h0 -30,-55,31,h6 -48,-13,-2,h6 -41,1,8,p -1,138,6,p -9,-13,40,h7 -22,-13,36,h7 23,-55,35,h7 43,-13,2,h7 17,-69,-37,h7 -31,-97,39,h7 22,-69,34,h7 '
        '-38,-41,19,h7 -1,11,55,ws -22,-27,-35,h7 -31,-13,29,h6 22,-13,35,h7 -39,-27,-16,h7 -25,-69,-34,h7 27,-41,26,h5 36,-41,14,h7 21,-97,31,h7 36,-69,14,h7 -27,-55,-37,h0 '
        '-38,1,9,p 31,1,-31,p -23,-27,36,h0 -28,-13,-33,h0 47,-27,5,h6 -39,-13,17,h7 14,-41,58,h7 33,-41,-20,h7 44,1,18,we 32,-13,19,h5 -39,-27,17,h7 -40,-41,-17,h0 57,-27,4,h6 '
        '22,-41,34,h7 3,-41,56,h7 -32,-97,23,h7 4,-69,-37,h5 3,-55,-37,h5 22,-27,34,h7 6,1,-41,h0 25,-77,52,h1 25,-63,52,h1 -26,-35,-53,h1 53,-35,-26,h1 10,-63,58,h1 8,-77,-58,h1 '
        '-26,-21,-53,h1 25,-77,-52,h1 25,-63,-52,h1 -48,-97,1,h7 52,-35,25,h1 25,-49,-52,h1 -53,-49,26,h1 -26,-63,-54,h1 -57,-49,8,h1 27,-35,-51,h1 10,-63,-58,h1 -8,-77,-58,h1 '
        '27,-49,50,h1 50,-63,-28,h1 -26,-21,53,h1 52,-21,-25,h1 -51,-35,27,h1 -10,-63,-57,h1 10,-49,52,h1 -8,-63,57,h1 10,-49,-58,h1 27,-77,50,h1 -10,-49,-58,h1 28,-21,-53,h1 '
        '-58,-35,10,h1 -53,-49,-26,h1 -51,-35,-27,h1 -46,-77,26,h1 49,-21,28,h1 59,-63,-4,h1 -58,-35,-8,h1 -17,-41,51,h7 -42,-77,-40,h1 -40,-27,-5,h7 40,-69,-5,h7 -4,-35,-58,h0 '
        '0,-41,-35,h7 -28,-21,-53,h1 -8,-49,56,h1 -26,-49,-53,h1 33,-55,-23,h7 28,-21,53,h1 39,-27,6,h7 -29,-77,-50,h1 25,-49,52,h1 -29,-69,-30,h7 29,-69,27,h7 -53,-35,26,h1 '
        '-26,-7,-54,h1 -51,-21,-27,h1 40,-27,-5,h7 -26,-69,37,h0 24,-7,51,h1 52,-63,-25,h1 -44,-63,-41,h1 6,-63,57,h1 27,-55,-28,h7 -19,-97,35,h7 -12,-21,56,h1 55,-35,-11,h1 '
        '-16,-13,-37,h7 38,-97,9,h7 53,-83,-18,h6',
        'spruce_fence': '4,5,-44:4,7,-44 -37,1,19:-37,3,19 13,5,-180:13,7,-180 5,5,-164:5,7,-164',
        'lantern': '4,8,-44 -37,4,19 13,8,-180 5,8,-164',
        'light[level=9]': '-39,-68,-14 -39,-54,14 -33,-68,-18 -29,2,-35 -29,2,-34 -28,-40,-25 -25,-40,-33 -25,-26,-33 -17,-96,48 -10,-40,-36 -10,2,37 0,6,-34 1,6,-32 17,-40,-34 23,-96,45 28,-68,25 '
        '32,2,35 35,2,-15 38,2,-1 46,-82,2 46,-12,-3 54,-12,-13 -13,2,-51 28,2,-157'},
    'sunkeepers_temple': {'palestone_brick_slab[type=double]': '-2,1,-38'},
    'stoke_share': {'lamps lantern spruce_fence': '-19,29,-34,p 19,29,-34,p -31,29,-13,p 28,29,26,p 32,29,-24,p 39,29,-8,p -30,29,-24,p -31,29,20,p -23,29,31,p -5,29,-38,p 11,29,36,p 34,29,16,p 2,29,-33,p 22,29,31,p '
        '-37,29,-8,p 36,29,-17,p 36,29,0,p 8,29,-39,p -11,29,38,p 22,29,-27,p -33,29,0,p -36,29,9,p -36,29,-19,p -11,29,-36,p -24,29,-29,p 1,29,41,p 29,29,-14,p 36,29,9,p '
        '-29,29,26,p -6,29,-30,p 4,29,30,p -18,29,35,p 14,29,-30,p 34,29,21,p 23,29,21,p -31,29,15,p 17,29,36,p 26,29,-30,p 33,29,-9,p -41,29,-14,p -22,29,23,p 1,29,-41,p '
        '-37,29,20,p 14,29,-38,p 44,88,44,h0 -10,29,9,p -30,29,-6,p 7,29,42,p 9,29,-37,p -28,29,-23,p 29,29,-8,p 45,62,45,h0'},
    'stoke_free': {'lamps lantern spruce_fence': '44,88,44,h0 -36,128,-8,p -12,122,43,p'},
})
