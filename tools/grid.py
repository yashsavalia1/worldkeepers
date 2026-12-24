"""The canvas for buildings. x east, y up, z south, counted from the grid's corner. y of base (0 by default) is the ground's surface block, people stand on y+1.
`facing` is where the front of a thing looks; walls have their outside there. Flat areas are (x0, y, z0, x1, z1), both ends included."""
import functools, gzip, json, math, re, struct, zlib
from collections import deque
import numpy as np
__all__ = ['Grid', 'mix', 'ramp', 'weather', 'toward', 'DIRS', 'OPP']
DIRS = {'north': (0, -1), 'east': (1, 0), 'south': (0, 1), 'west': (-1, 0)}; NAMES = list(DIRS); OPP = dict(zip(NAMES, NAMES[2:] + NAMES[:2]))
WOODS = 'oak spruce birch jungle acacia dark_oak mangrove cherry bamboo crimson warped'.split()
right = lambda f: NAMES[(NAMES.index(f) + 1) % 4]


# --- materials --------------------------------------------------------------------------------------------------------
class Mat:
    def __init__(s, f, main): s.pick, s.main = f, main


def picked(g, m, x, y, z, r):
    """Palette numbers for a material at many cells. 0 keeps what is there."""
    if m is None or m == '': return np.zeros(x.shape, np.uint16)
    if isinstance(m, str): return np.full(x.shape, g.id(m), np.uint16)
    if isinstance(m, Mat): return m.pick(g, x, y, z, r)
    if callable(m): return np.array([g.id(v) if (v := m(int(a), int(b), int(c))) else 0 for a, b, c in zip(x, y, z)], np.uint16)
    raise TypeError(f'{m!r} is not a material: use an id, mix(), ramp(), weather() or a function (x, y, z) -> id')


def choose(mats, which, g, x, y, z, r):
    out = np.zeros(x.shape, np.uint16)
    for i, m in enumerate(mats):
        k = which == i
        if k.any(): out[k] = picked(g, m, x[k], y[k], z[k], (r[k] * 7.13) % 1)
    return out


def mix(*pairs):
    """Random texture: mix(('stone_bricks', 6), ('andesite', 2))"""
    pairs = [p if isinstance(p, tuple) else (p, 1) for p in pairs]; mats = [p[0] for p in pairs]; c = np.cumsum([p[1] for p in pairs], dtype=float); c /= c[-1]
    return Mat(lambda g, x, y, z, r: choose(mats, np.searchsorted(c, r).clip(0, len(mats) - 1), g, x, y, z, r), mats[0])


def ramp(y0, y1, *mats):
    """Changes from the first to the last material between two heights, with ragged borders."""
    return Mat(lambda g, x, y, z, r: choose(mats, np.rint((y - y0) / max(1, y1 - y0) * (len(mats) - 1) + (r - .5) * .9).clip(0, len(mats) - 1).astype(int), g, x, y, z, r), mats[len(mats) // 2])


def weather(clean, cracked, moss, amount=.35):
    """Worn walls: patches of cracks, moss near the ground."""
    def f(g, x, y, z, r):
        n = value_noise(x + y * .7, z + y * .7, 6, 3); low = np.clip(1 - (y - g.base[1]) / 9, 0, 1); k = np.zeros(x.shape, int)
        k[(n > .15) & (r < amount)] = 1; k[(n < .1) & (r < amount * (.15 + 1.3 * low))] = 2; return choose((clean, cracked, moss), k, g, x, y, z, r)
    return Mat(f, clean)


def value_noise(x, z, cell, seed):
    """Smooth noise from -1 to 1."""
    x, z = np.asarray(x, float) / cell, np.asarray(z, float) / cell; i, j = np.floor(x).astype(np.int64), np.floor(z).astype(np.int64); u, v = x - i, z - j; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    def h(a, b): n = (a * 374761393 + b * 668265263 + seed * 144665) & 0xffffffff; n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff; return ((n ^ (n >> 16)) & 0xffff) / 32767.5 - 1
    return (h(i, j) * (1 - u) + h(i + 1, j) * u) * (1 - v) + (h(i, j + 1) * (1 - u) + h(i + 1, j + 1) * u) * v


def bare(m):
    """The plain id behind any material."""
    while isinstance(m, Mat): m = m.main
    return m.partition('[')[0] if isinstance(m, str) else 'stone_bricks'


def exists(id):
    import wk
    if ':' in id: ns, _, i = id.partition(':'); return i in wk.vanilla()['blocks'] if ns == 'minecraft' else ns in wk.loaded and i in wk.loaded[ns].ids.get('block', {})
    return id in wk.cur.ids.get('block', {}) or 'worldkeepers' in wk.loaded and id in wk.loaded['worldkeepers'].ids.get('block', {}) or id in wk.vanilla()['blocks']


@functools.cache
def fam_(id, ns):
    stems = [id, id.removesuffix('s'), id.removesuffix('_planks'), id.removesuffix('_block'), id.replace('tiles', 'tile').replace('bricks', 'brick'), id.removesuffix('_log'), id.removesuffix('_wood')]
    return {k: next((s + '_' + k for s in stems if exists(s + '_' + k)), None) for k in ('stairs', 'slab', 'wall', 'fence', 'trapdoor', 'door', 'planks', 'log')}


def fam(m, kind, default=None):
    """The matching stairs, slab, wall, fence ... of a material, if there is one."""
    import wk
    if isinstance(m, str) and m in WOODS: m += '_planks'
    return fam_(bare(m), wk.cur.ns)[kind] or default
def plank(m): return m + '_planks' if m in WOODS else m


def toward(dx, dz): return ('east' if dx > 0 else 'west') if abs(dx) > abs(dz) else ('south' if dz > 0 else 'north')


class Grid:
    def __init__(g, size, base=None, seed=1):
        """Grid((9, 12, 9)) also makes a helper grid for paste()."""
        g.size = tuple(int(v) for v in size); g.base = list(base) if base else [g.size[0] // 2, 0, g.size[2] // 2]; g.a = np.zeros(g.size, np.uint16); g.names = ['air']; g.index = {'air': 1, 'minecraft:air': 1}; g.lines = ['']
        g.marks = []; g.rng = np.random.default_rng(seed); g.seed = seed; g.outside = 0; g._r = None

    # --- cells ---
    def id(g, name):
        i = g.index.get(name)
        if i is None:
            if name in WOODS and name != 'bamboo': return g.id(name + '_planks')
            import wk; g.names.append(name); g.lines.append(wk.where()); i = g.index[name] = len(g.names)
        return i

    def put(g, x, y, z, m):
        """Sets many cells from three arrays."""
        x, y, z = (np.floor(v).astype(int).ravel() for v in np.broadcast_arrays(x, y, z)); n = g.size; ok = (x >= 0) & (x < n[0]) & (y >= 0) & (y < n[1]) & (z >= 0) & (z < n[2])
        if not ok.all(): g.outside += int((~ok).sum()); x, y, z = x[ok], y[ok], z[ok]
        if not x.size: return
        if isinstance(m, str): g.a[x, y, z] = g.id(m); return
        if g._r is None: g._r = np.random.default_rng(g.seed).random(n, np.float32)
        v = picked(g, m, x, y, z, g._r[x, y, z]); k = v > 0; g.a[x[k], y[k], z[k]] = v[k]

    def set(g, x, y, z, m):
        """One cell."""
        x, y, z = math.floor(x), math.floor(y), math.floor(z)
        if not (0 <= x < g.size[0] and 0 <= y < g.size[1] and 0 <= z < g.size[2]): g.outside += 1
        elif isinstance(m, str) and m: g.a[x, y, z] = g.id(m)
        else: g.put(np.array([x]), np.array([y]), np.array([z]), m)

    def get(g, x, y, z):
        """Id with states, None where nothing was drawn."""
        x, y, z = math.floor(x), math.floor(y), math.floor(z)
        if not (0 <= x < g.size[0] and 0 <= y < g.size[1] and 0 <= z < g.size[2]): return None
        v = g.a[x, y, z]; return g.names[v - 1] if v else None

    def free(g, x, y, z): return g.get(x, y, z) in (None, 'air')
    def soft(g, x, y, z, m):
        """Like set, but only where nothing stands."""
        if g.free(x, y, z): g.set(x, y, z, m)

    def fill(g, cells, m):
        """cells: list of (x, y, z)."""
        c = np.array(list(cells)); c.size and g.put(c[:, 0], c[:, 1], c[:, 2], m)

    def where(g, x0, y0, z0, x1, y1, z1, test, m):
        """Fills the cells of a box for which test(X, Y, Z) is true. Arrays, so use numpy inside."""
        lo = [max(0, math.floor(min(a, b))) for a, b in ((x0, x1), (y0, y1), (z0, z1))]; hi = [min(n, math.ceil(max(a, b)) + 1) for a, b, n in ((x0, x1, g.size[0]), (y0, y1, g.size[1]), (z0, z1, g.size[2]))]
        if any(a >= b for a, b in zip(lo, hi)): return
        X, Y, Z = np.meshgrid(*(np.arange(a, b) for a, b in zip(lo, hi)), indexing='ij', sparse=True); k = np.broadcast_to(test(X, Y, Z), [b - a for a, b in zip(lo, hi)]); i = np.nonzero(k); g.put(i[0] + lo[0], i[1] + lo[1], i[2] + lo[2], m)

    def replace(g, old, new, x0=0, y0=0, z0=0, x1=None, y1=None, z1=None):
        """Swaps one material for another, everywhere or in a box."""
        ids = [i for i, n in enumerate(g.names, 1) if n == old or n.partition('[')[0] == old]; s = (slice(x0, None if x1 is None else x1 + 1), slice(y0, None if y1 is None else y1 + 1), slice(z0, None if z1 is None else z1 + 1)); i = np.nonzero(np.isin(g.a[s], ids)); g.put(i[0] + x0, i[1] + y0, i[2] + z0, new)

    # --- shapes ---
    def box(g, x0, y0, z0, x1, y1, z1, m): g.where(x0, y0, z0, x1, y1, z1, lambda X, Y, Z: True, m)
    def hollow(g, x0, y0, z0, x1, y1, z1, m, inside='air', floor=None, roof=None, t=1):
        """A room: walls, floor and ceiling of m, empty inside."""
        x0, x1, y0, y1, z0, z1 = *sorted((x0, x1)), *sorted((y0, y1)), *sorted((z0, z1)); g.box(x0, y0, z0, x1, y1, z1, m); g.box(x0 + t, y0 + t, z0 + t, x1 - t, y1 - t, z1 - t, inside)
        if floor: g.box(x0 + t, y0, z0 + t, x1 - t, y0, z1 - t, floor)
        if roof: g.box(x0 + t, y1, z0 + t, x1 - t, y1, z1 - t, roof)
    def walls(g, x0, y0, z0, x1, y1, z1, m, t=1):
        """Only the four sides."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); g.where(x0, y0, z0, x1, y1, z1, lambda X, Y, Z: (X < x0 + t) | (X > x1 - t) | (Z < z0 + t) | (Z > z1 - t), m)
    def floor(g, x0, y, z0, x1, z1, m, border=None, checker=None):
        """A flat area, with a border and a second material for a chequered pattern."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); g.box(x0, y, z0, x1, y, z1, m)
        if checker: g.where(x0, y, z0, x1, y, z1, lambda X, Y, Z: (X + Z) % 2 == 0, checker)
        if border: g.walls(x0, y, z0, x1, y, z1, border)
    def cyl(g, x, y, z, r, h=1, m='stone', t=0):
        """Upright cylinder from y up. t > 0: only a wall that thick."""
        g.where(x - r, y, z - r, x + r, y + h - 1, z + r, lambda X, Y, Z: ((d := np.hypot(X - x, Z - z)) <= r + .3) & (d > r - t + .3 if t else True), m)
    def tube(g, x, y, z, r, h, m, t=1, inside='air'):
        """A round tower wall, empty inside."""
        if inside: g.cyl(x, y, z, r, h, inside)
        g.cyl(x, y, z, r, h, m, t)
    def disc(g, x, y, z, r, m): g.cyl(x, y, z, r, 1, m)
    def ring(g, x, y, z, r, m, t=1, axis='y'):
        """A flat ring. axis='x' or 'z' stands it up like a wheel, centred on (x, y, z)."""
        if axis == 'y': return g.cyl(x, y, z, r, 1, m, t)
        a = (lambda X, Z: Z - z) if axis == 'x' else (lambda X, Z: X - x); q = (0, r) if axis == 'x' else (r, 0); g.where(x - q[0], y - r, z - q[1], x + q[0], y + r, z + q[1], lambda X, Y, Z: ((d := np.hypot(a(X, Z), Y - y)) <= r + .3) & (d > r - t + .3), m)
    def sphere(g, x, y, z, r, m, t=0, squash=1, inside=None):
        """Ball around a centre. t: thickness of a shell, squash < 1 flattens it."""
        d = lambda X, Y, Z: np.sqrt((X - x) ** 2 + ((Y - y) / squash) ** 2 + (Z - z) ** 2); box = (x - r, y - r * squash, z - r, x + r, y + r * squash, z + r)
        if inside: g.where(*box, lambda *c: d(*c) <= r - t + .3, inside)
        g.where(*box, lambda *c: ((q := d(*c)) <= r + .3) & (q > r - t + .3 if t else True), m)
    def dome(g, x, y, z, r, m, t=1, h=None, inside='air'):
        """Upper half of a shell on y, h: height if it is not round."""
        s = (h or r) / r; d = lambda X, Y, Z: np.sqrt((X - x) ** 2 + ((Y - y) / s) ** 2 + (Z - z) ** 2); box = (x - r, y, z - r, x + r, y + r * s, z + r)
        if inside: g.where(*box, lambda *c: d(*c) <= r - t + .3, inside)
        g.where(*box, lambda X, Y, Z: ((q := d(X, Y, Z)) <= r + .3) & ((q > r - t + .3) | (d(X, Y + 1, Z) > r + .3)), m)
    def cone(g, x, y, z, r, h, m, r2=0, t=0):
        """From radius r at y to r2 at the top."""
        R = lambda Y: r + (r2 - r) * (Y - y) / max(1, h - 1); q = max(r, r2); g.where(x - q, y, z - q, x + q, y + h - 1, z + q, lambda X, Y, Z: ((d := np.hypot(X - x, Z - z)) <= R(Y) + .3) & (d > R(Y) - t + .3 if t else True), m)
    def pyramid(g, x, y, z, r, h, m, t=0):
        """Square base with half side r."""
        R = lambda Y: r * (1 - (Y - y) / max(1, h)); g.where(x - r, y, z - r, x + r, y + h - 1, z + r, lambda X, Y, Z: ((d := np.maximum(abs(X - x), abs(Z - z))) <= R(Y) + .3) & (d > R(Y) - t + .3 if t else True), m)
    def line(g, p, q, m, r=0):
        """Straight line between two points, r: thickness as a radius."""
        n = int(max(abs(b - a) for a, b in zip(p, q))) * 2 + 1; c = np.rint([np.linspace(a, b, n) for a, b in zip(p, q)])
        if r <= 0: return g.put(*c, m)
        k = math.ceil(r); o = np.array([(i, j, l) for i in range(-k, k + 1) for j in range(-k, k + 1) for l in range(-k, k + 1) if i * i + j * j + l * l <= r * r + .3]); c = np.unique((c.T[:, None] + o[None]).reshape(-1, 3), axis=0); g.put(*c.T, m)
    def path(g, points, m, w=3, edge=None, clear=0):
        """A way through points (x, y, z), w wide, optional edge stones, clear: headroom to empty above it."""
        for p, q in zip(points, points[1:]):
            n = int(max(abs(q[0] - p[0]), abs(q[2] - p[2]), 1)) * 2 + 1; R = w / 2 + (1 if edge else 0); k = math.ceil(R); o = np.array([(i, j) for i in range(-k, k + 1) for j in range(-k, k + 1) if math.hypot(i, j) <= R]); t = np.linspace(0, 1, n)
            X, Y, Z = (np.rint(a + (b - a) * t) for a, b in zip(p, q)); inner = np.hypot(*o.T) <= w / 2
            for sel, mat in ((~inner, edge), (inner, m)):
                if mat and sel.any(): u = o[sel]; g.put(X[:, None] + u[None, :, 0], Y[:, None], Z[:, None] + u[None, :, 1], mat)
            for c in range(1, clear + 1): u = o[inner]; g.put(X[:, None] + u[None, :, 0], Y[:, None] + c, Z[:, None] + u[None, :, 1], 'air')

    # --- parts ---
    def _frame(g, x, y, z, facing):
        """(side, up, out) -> cell. side runs to the right for somebody looking at the front."""
        o, s = DIRS[facing], DIRS[OPP[right(facing)]]; return lambda i, j, k=0: (x + s[0] * i + o[0] * k, y + j, z + s[1] * i + o[1] * k)
    @staticmethod
    def _opening(w, h, style):
        cells = set(); a, b = -((w - 1) // 2), w // 2
        for i in range(a, b + 1):
            u = abs(i - (a + b) / 2)
            top = h if style == 'flat' or w < 2 else h - w / 2 + math.sqrt(max(0, (w / 2) ** 2 - u * u)) if style == 'round' else h - .85 * w * (1 - math.sqrt(max(0, (2 * w) ** 2 - (u + 1.5 * w) ** 2)) / (1.33 * w))
            cells |= {(i, j) for j in range(max(1, round(top)))}
        return cells
    def arch(g, x, y, z, w=3, h=4, m=None, facing='south', deep=1, style='round', fill='air'):
        """A doorway w wide and h high through a wall, deep blocks inwards; m: the stones around it. style round, pointed or flat."""
        f = g._frame(x, y, z, facing); c = g._opening(w, h, style)
        for k in range(deep):
            g.fill([f(i, j, -k) for i, j in c], fill)
        if m: g.fill([f(i + a, j + b, -k) for i, j in c for a, b in ((1, 0), (-1, 0), (0, 1), (1, 1), (-1, 1)) if (i + a, j + b) not in c for k in range(deep)], m)
    def window(g, x, y, z, w=1, h=3, facing='south', glass='glass_pane', frame='stone_bricks', deep=1, style='round', bars=None, sill=True, shutters=None):
        """Glass with a frame in a wall cell, y is its lowest pane. bars: material of the crossbars, shutters: a trapdoor or wood."""
        f = g._frame(x, y, z, facing); c = g._opening(w, h, style); lo, hi = min(i for i, _ in c), max(i for i, _ in c); mid = (lo + hi) / 2
        if frame: g.fill([f(i + a, j + b) for i, j in c for a in (-1, 0, 1) for b in (-1, 0, 1) if (i + a, j + b) not in c], frame)
        for i, j in c:
            for k in range(deep): g.set(*f(i, j, -k), 'air')
            g.set(*f(i, j, -(deep // 2)), bars if bars and (w > 2 and i == round(mid) or j == h // 2) else glass)
        st = fam(frame, 'stairs') if frame else None
        if sill and st:
            for i in range(lo - (w > 1), hi + 1 + (w > 1)): g.soft(*f(i, -1, 1), f'{st}[facing={OPP[facing]},half=top]')
        if shutters:
            t = fam(shutters, 'trapdoor', shutters)
            for i in (lo - 1, hi + 1):
                for j in range(h if style == 'flat' or w < 2 else max(1, h - w // 2)): g.soft(*f(i, j, 1), f'{t}[facing={facing},half=bottom,open=true]')
    def door(g, x, y, z, kind='oak', facing='south', double=False, frame=None):
        """A door that opens from the side `facing`. kind: a wood or a door block."""
        f = g._frame(x, y, z, facing); d = kind if exists(kind) and kind.endswith('door') else fam(kind, 'door', kind); n = (0, 1) if double else (0,)
        if frame: g.fill([f(i, j) for i in range(-1, len(n) + 1) for j in range(3) if not (i in n and j < 2)], frame)
        for i in n:
            for j, half in ((0, 'lower'), (1, 'upper')): g.set(*f(i, j), f'{d}[facing={OPP[facing]},half={half},hinge={"left" if i == 0 else "right"}]')
        g.soft(*f(0, 0, 1), 'air'); g.soft(*f(0, 1, 1), 'air')
    def roof(g, x0, y, z0, x1, z1, height, m, hollow=True):
        """Covers a rectangle with the height field height(X, Z) (numpy arrays, blocks above y, below 0 = no roof). Stairs climb it, slabs close flat parts."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); X, Z = np.meshgrid(np.arange(x0 - 1, x1 + 2), np.arange(z0 - 1, z1 + 2), indexing='ij'); H = np.asarray(height(X.astype(float), Z.astype(float)), float) * np.ones(X.shape); H[[0, -1]] = -1; H[:, [0, -1]] = -1
        ok = H >= 0; pad = lambda A, dx, dz: np.where(np.roll(ok, (dx, dz), (0, 1)), np.roll(H, (dx, dz), (0, 1)), H - 1); e, w_, s, n = pad(H, -1, 0), pad(H, 1, 0), pad(H, 0, -1), pad(H, 0, 1)
        gx, gz = e - w_, s - n; top = np.floor(H).astype(int); low = np.floor(np.minimum(np.minimum(e, w_), np.minimum(s, n))).astype(int); start = np.minimum(low, top - 1) + np.where(low < top - 1, 0, 1); start = np.maximum(start, 0) if hollow else np.zeros_like(top); i = np.nonzero(ok)
        for k in range(int(top[i].max()) + 1 if len(i[0]) else 0): q = ok & (start <= k) & (k < top); g.put(X[q], np.full(q.sum(), y + k), Z[q], m)
        st, sl = fam(m, 'stairs'), fam(m, 'slab'); flat = ok & (np.maximum(abs(gx), abs(gz)) < .45); T = y + top
        if not st: g.put(X[ok], T[ok], Z[ok], m); return
        half = flat & (H % 1 < .5); g.put(X[half], T[half], Z[half], f'{sl}[type=bottom]' if sl else m); q = flat & ~half; g.put(X[q], T[q], Z[q], m); ax = abs(gx) > abs(gz)
        for d, q in (('east', ax & (gx > 0)), ('west', ax & (gx <= 0)), ('south', ~ax & (gz > 0)), ('north', ~ax & (gz <= 0))): q = q & ok & ~flat; g.put(X[q], T[q], Z[q], f'{st}[facing={d}]')
    def gable(g, x0, y, z0, x1, z1, m='oak_planks', along='x', pitch=1, overhang=1, wall=None):
        """Saddle roof over the walls of a rectangle, y is the first layer above them. The ridge runs along x or z. wall: fills the two triangles."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); o = overhang; c = (z0 + z1) / 2 if along == 'x' else (x0 + x1) / 2; half = ((z1 - z0) if along == 'x' else (x1 - x0)) / 2 + o
        H = lambda X, Z: pitch * (half - abs((Z if along == 'x' else X) - c))
        if wall:
            q = lambda X, Y, Z: (Y - y + o * pitch < H(X, Z) + .01) & ((X == x0) | (X == x1) if along == 'x' else (Z == z0) | (Z == z1)); g.where(x0, y, z0, x1, y + half * pitch + 1, z1, q, wall)
        g.roof(x0 - o, round(y - o * pitch), z0 - o, x1 + o, z1 + o, H, m)
    def hip(g, x0, y, z0, x1, z1, m='oak_planks', pitch=1, overhang=1, top=99):
        """Roof that slopes on all four sides, top: cut it flat at that height."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); o = overhang; g.roof(x0 - o, round(y - o * pitch), z0 - o, x1 + o, z1 + o, lambda X, Z: np.minimum(top, pitch * np.minimum(np.minimum(X - x0, x1 - X), np.minimum(Z - z0, z1 - Z)) + o * pitch), m)
    def spire(g, x, y, z, r, h, m='deepslate_tiles', flare=1.35, tip='lightning_rod'):
        """Pointed round roof, flare > 1 bends it outwards at the eaves."""
        R = math.ceil(r); g.roof(x - R, y, z - R, x + R, z + R, lambda X, Z: np.where((d := np.hypot(X - x, Z - z)) <= r + .3, h * np.maximum(0, 1 - d / (r + .8)) ** flare, -1), m)
        if tip: g.set(x, y + round(h) + 1 if g.get(x, y + round(h), z) not in (None, 'air') else y + round(h), z, tip)
    def battlement(g, x0, y, z0, x1, z1, m='stone_bricks', every=4):
        """Merlons on top of a rectangle of walls."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); edge = lambda X, Z: (X == x0) | (X == x1) | (Z == z0) | (Z == z1); up = lambda X, Z: ((np.where((Z == z0) | (Z == z1), X - x0, Z - z0)) % every < every / 2) | (((X == x0) | (X == x1)) & ((Z == z0) | (Z == z1)))
        g.where(x0, y, z0, x1, y, z1, lambda X, Y, Z: edge(X, Z), m); g.where(x0, y + 1, z0, x1, y + 1, z1, lambda X, Y, Z: edge(X, Z) & up(X, Z), m); s = fam(m, 'slab')
        if s: g.where(x0, y + 2, z0, x1, y + 2, z1, lambda X, Y, Z: edge(X, Z) & up(X, Z), f'{s}[type=bottom]')
    def column(g, x, y, z, h, m='quartz_pillar', r=0, cap='same'):
        """r=0: one block thick. cap: material of foot and head, None for none."""
        cap = m if cap == 'same' else cap; g.cyl(x, y, z, r, h, m) if r else g.box(x, y, z, x, y + h - 1, z, m); st = fam(cap, 'stairs') if cap else None; R = r + 1
        if not cap: return
        if st:
            for f, (a, b) in DIRS.items():
                for t in range(-math.ceil(r * .6), math.ceil(r * .6) + 1): X, Z = x + a * R + b * t, z + b * R + a * t; g.soft(X, y, Z, f'{st}[facing={OPP[f]}]'); g.soft(X, y + h - 1, Z, f'{st}[facing={OPP[f]},half=top]')
        elif r: g.cyl(x, y, z, R, 1, cap); g.cyl(x, y + h - 1, z, R, 1, cap)
    def buttress(g, x, y, z, h, m='stone_bricks', facing='south', d=3):
        """Stepped support in front of a wall, (x, z) is the first cell outside."""
        f = g._frame(x, y, z, facing); st = fam(m, 'stairs')
        for k in range(d):
            top = round(h * (1 - k / d)); g.fill([f(0, j, k) for j in range(top)], m)
            if st: g.set(*f(0, top, k), f'{st}[facing={OPP[facing]}]')
    def stairs(g, x, y, z, h, m='stone_bricks', facing='north', w=3, fill=True, rail=None):
        """Walk from (x, y, z) towards `facing` and climb h blocks. y is the first step's own height, w the width."""
        o, s = DIRS[facing], DIRS[right(facing)]; st = fam(m, 'stairs'); a, b = -((w - 1) // 2), w // 2
        for k in range(h):
            for i in range(a, b + 1):
                X, Z = x + o[0] * k + s[0] * i, z + o[1] * k + s[1] * i
                if fill and k: g.box(X, y, Z, X, y + k - 1, Z, m)
                g.set(X, y + k, Z, f'{st}[facing={facing}]' if st else m); g.box(X, y + k + 1, Z, X, y + k + 3, Z, 'air')
                if rail and i in (a, b) and w > 2: g.set(X, y + k + 1, Z, fam(rail, 'fence', rail))
    def spiral(g, x, y, z, r, h, m='stone_bricks', pole=None):
        """Winding stair with half steps around a pole. Leaves its landing at y+h."""
        sl = fam(m, 'slab')
        for k in range(h * 2 + 1):
            Y, a = y + k // 2, k * math.pi / 9; test = lambda X, _, Z: (np.hypot(X - x, Z - z) <= r + .3) & (abs((np.arctan2(Z - z, X - x) - a + math.pi) % (2 * math.pi) - math.pi) < math.pi / 10) & ((X != x) | (Z != z)); box = (x - r, 0, z - r, x + r, 0, z + r)
            g.where(box[0], Y + 1, box[2], box[3], Y + 3, box[5], test, 'air'); g.where(box[0], Y, box[2], box[3], Y, box[5], test, f'{sl}[type={"top" if k % 2 else "bottom"}]' if sl else m)
        g.box(x, y, z, x, y + h + 1, z, pole or m)
    def parapet(g, x, y, z, r, h, floors, m='cast_stone', on='', rail=None):
        """The outer rail of a winding stair (g.spiral) through open rooms, with a gap at each floor, and one round the hole in each floor."""
        rail = rail or fam(m, 'wall')
        for k in range(h * 2 + 1):
            Y, a = y + k // 2, k * math.pi / 9
            for i in range(-r - 2, r + 3):
                for j in range(-r - 2, r + 3):
                    if r + .3 < np.hypot(i, j) <= r + 1.3 and abs((np.arctan2(j, i) - a + math.pi) % (2 * math.pi) - math.pi) < math.pi / 10 and all(Y - f not in (0, 1) for f in floors): g.soft(x + i, Y, z + j, m); g.soft(x + i, Y + 1, z + j, rail)
            if k % 2 and Y - 1 in floors: g.where(x - r, Y, z - r, x + r, Y, z + r, lambda X, _, Q: g.a[X, Y, Q] == g.id(fam(m, 'slab') + '[type=top]'), fam(m, 'slab') + '[type=double]')
        for f in floors: g.rail(x - r - 2, f, z - r - 2, x + r + 2, f, z + r + 2, rail, on=on)
    def ladder(g, x, y, z, h, facing='south', m='ladder'):
        """In the cell in front of a wall, facing away from it."""
        g.box(x, y, z, x, y + h - 1, z, f'{m}[facing={facing}]')
    def bridge(g, p, q, m='oak_planks', w=3, rail='oak_fence', sag=0, lamps=None):
        """From p to q. sag > 0 hangs, sag < 0 is a humpback. lamps: put one on every sixth post."""
        L = math.hypot(q[0] - p[0], q[2] - p[2]); ux, uz = (q[0] - p[0]) / L, (q[2] - p[2]) / L; sl = fam(m, 'slab'); R = w / 2 + (1 if rail else 0); T = lambda X, Z: (X - p[0]) * ux + (Z - p[2]) * uz; D = lambda X, Z: (X - p[0]) * uz - (Z - p[2]) * ux; X, Z = np.meshgrid(np.arange(min(p[0], q[0]) - w, max(p[0], q[0]) + w + 1), np.arange(min(p[2], q[2]) - w, max(p[2], q[2]) + w + 1), indexing='ij')
        t, d = T(X, Z) / L, D(X, Z); ok = (t >= -.001) & (t <= 1.001) & (abs(d) <= R - .4); H = p[1] + (q[1] - p[1]) * t - sag * 4 * t * (1 - t); Y = np.floor(H + .5).astype(int); half = (H + .5) % 1 < .5; edge = abs(d) > w / 2 - .1
        k = ok & ~(half & bool(sl)); g.put(X[k], Y[k], Z[k], m)
        if sl: k = ok & half; g.put(X[k], Y[k], Z[k], f'{sl}[type=bottom]'); g.put(X[k], Y[k] - 1, Z[k], f'{sl}[type=top]')
        if rail:
            k = ok & edge; g.put(X[k], Y[k] + 1, Z[k], fam(rail, 'fence', rail) if bare(rail) in WOODS else rail)
            if lamps: k = k & (np.rint(t * L) % 6 == 0); g.put(X[k], Y[k] + 2, Z[k], lamps)
    def balcony(g, x, y, z, w=5, d=3, facing='south', m='stone_bricks', rail=None):
        """Floor at y that sticks out of a wall; (x, z) is the first cell outside."""
        f = g._frame(x, y, z, facing); a, b = -((w - 1) // 2), w // 2; st = fam(m, 'stairs'); rail = rail or fam(m, 'wall') or fam(m, 'fence') or 'oak_fence'
        g.fill([f(i, 0, k) for i in range(a, b + 1) for k in range(d)], m)
        for i in range(a, b + 1):
            if st and i % 2 == a % 2: g.set(*f(i, -1, 0), f'{st}[facing={OPP[facing]},half=top]')
        g.fill([f(i, 1, k) for i in range(a, b + 1) for k in range(d) if i in (a, b) or k == d - 1], rail)
    def railing(g, points, m='oak_fence', post=None, every=4):
        """A fence or wall along points (x, y, z)."""
        if m in WOODS: m += '_fence'
        for p, q in zip(points, points[1:]):
            n = int(max(abs(b - a) for a, b in zip(p, q)))
            for i in range(n + 1):
                c = [round(a + (b - a) * i / max(1, n)) for a, b in zip(p, q)]; g.set(*c, m)
                if post and i % every == 0: g.set(*c, post); g.soft(c[0], c[1] + 1, c[2], 'lantern')
    def rail(g, x0, y0, z0, x1, y1, z1, m, beside=None, on='', deep=3):
        """Closes the open edges of all floors in a box: where one could step off and fall deep blocks, m stands on the edge, or next to it on a block of its own (beside). on: only floors with this in their name."""
        full = np.array([False, *[solid(n) or 'ladder' in n for n in g.names]]); floor = np.array([False, *[solid(n) and on in n for n in g.names]]); a = g.a; out = set()
        for x, y, z in np.argwhere(floor[a[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1]]) + (x0, y0, z0):
            if y + 2 >= g.size[1] or full[a[x, y + 1:y + 3, z]].any(): continue
            for i, j in D4:
                u, w = x + i, z + j
                if 0 <= u < g.size[0] and 0 <= w < g.size[2] and y >= deep and not full[a[u, y - deep + 1:y + 3, w]].any(): out.add((u, y, w) if beside else (x, y, z))
        for x, y, z in out:
            if beside: g.set(x, y, z, beside)
            g.set(x, y + 1, z, m)
    def rails(g, where, m, **k):
        """rail for a table of boxes, 'x0,y0,z0,x1,y1,z1 ...', relative to the base."""
        for q in where.split(): g.rail(*(int(v) + b for v, b in zip(q.split(','), (*g.base, *g.base))), m, **k)
    def chimney(g, x, y, z, h=5, m='bricks', smoke=True):
        """Stack with a cap and real smoke."""
        g.box(x, y, z, x, y + h - 1, z, m); st = fam(m, 'stairs')
        if st: [g.soft(x + a, y + h - 1, z + b, f'{st}[facing={OPP[f]},half=top]') for f, (a, b) in DIRS.items()]
        g.set(x, y + h, z, 'campfire[lit=true]' if smoke else fam(m, 'wall', m))
    def terrace(g, x0, y, z0, x1, z1, m='stone_bricks', h=2, top=None, rail=None):
        """Raised platform from y to y+h-1 with a paved top."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); g.box(x0, y, z0, x1, y + h - 1, z1, m); g.floor(x0, y + h - 1, z0, x1, z1, top or m, border=m)
        if rail: g.walls(x0, y + h, z0, x1, y + h, z1, rail)
    def tower(g, x, y, z, r, h, m='stone_bricks', roof='deepslate_tiles', top='cone', floors=6, trim=None, floor='spruce_planks', slits=True, stair=True, door='south'):
        """A whole round tower: wide foot, string courses, corbelled head, floors, winding stair, door. top: cone, battlement or flat."""
        trim = trim or m; st = fam(trim, 'stairs'); g.cone(x, y, z, r + 1.6, 4, m, r2=r); g.tube(x, y, z, r, h, m, t=1.4); g.disc(x, y, z, r - 1.2, floor)
        for k in range(floors, h - 2, floors): g.disc(x, y + k, z, r - 1.2, floor)
        for k in (h // 2, h - 4): g.cyl(x, y + k, z, r, 1, trim, t=1)
        if slits:
            for i, k in enumerate(range(3, h - 4, floors)):
                for n in range(4): a = n * math.pi / 2 + (math.pi / 4 if i % 2 else 0); [g.box(X, y + k, Z, X, y + k + 1, Z, 'air') for X, Z in {(round(x + math.cos(a) * q), round(z + math.sin(a) * q)) for q in (r - 1, r - .4, r + .2)}]
        X, Z = np.meshgrid(np.arange(x - math.ceil(r) - 2, x + math.ceil(r) + 3), np.arange(z - math.ceil(r) - 2, z + math.ceil(r) + 3), indexing='ij'); D = np.hypot(X - x, Z - z); k = (D > r + .3) & (D <= r + 1.3)
        for X_, Z_ in zip(X[k], Z[k]): g.set(X_, y + h - 1, Z_, f'{st}[facing={toward(x - X_, z - Z_)},half=top]' if st else trim)
        g.disc(x, y + h, z, r + 1, m); Y = y + h + 1
        if top == 'cone':
            for X_, Z_ in zip(X[k], Z[k]):
                post = (math.atan2(Z_ - z, X_ - x) * 8 / math.pi) % 2 < 1; g.set(X_, Y, Z_, trim); g.box(X_, Y + 1, Z_, X_, Y + 2, Z_, trim if post else 'air'); g.set(X_, Y + 3, Z_, trim)
            g.spire(x, Y + 4, z, r + 2.4, round(r * 2.3), roof); g.hanging_lamp(x, Y + 3, z, 0)
        elif top == 'battlement':
            for X_, Z_ in zip(X[k], Z[k]):
                g.set(X_, Y, Z_, m)
                if (math.atan2(Z_ - z, X_ - x) * 8 / math.pi) % 2 < 1.1: g.set(X_, Y + 1, Z_, m); fam(m, 'slab') and g.set(X_, Y + 2, Z_, f'{fam(m, "slab")}[type=bottom]')
        if stair and r >= 3: g.spiral(x, y + 1, z, r - 1.5, h - 1, m)
        if door: o = DIRS[door]; g.arch(x + o[0] * round(r + 1), y + 1, z + o[1] * round(r + 1), 1, 3, None, door, deep=4)
    def house(g, x0, y, z0, x1, z1, h=4, wall='white_terracotta', frame='dark_oak_log', roof='spruce_planks', base='cobblestone', floor='oak_planks', door='south', along=None, wood='oak', furnish=True, smoke=True, pitch=1, glass='glass_pane'):
        """A whole cottage: stone foot, timber frame, framed windows, roof with overhang, chimney, furniture. y is the floor block."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); w, d = x1 - x0, z1 - z0; along = along or ('x' if w >= d else 'z'); top = y + h + 1
        g.box(x0, y, z0, x1, y, z1, floor); g.walls(x0, y, z0, x1, y + 1, z1, base); g.walls(x0, y + 2, z0, x1, top, z1, wall); g.box(x0 + 1, y + 1, z0 + 1, x1 - 1, top, z1 - 1, 'air'); lg = frame if exists(bare(frame)) else 'dark_oak_log'; ax = (lambda a: f'{lg}[axis={a}]') if lg.endswith(('log', 'wood', 'stem')) else (lambda a: lg)
        for X in (x0, x1): g.box(X, y + 1, z0, X, top, z0, ax('y')); g.box(X, y + 1, z1, X, top, z1, ax('y')); g.box(X, top, z0 + 1, X, top, z1 - 1, ax('z'))
        for Z in (z0, z1): g.box(x0 + 1, top, Z, x1 - 1, top, Z, ax('x'))
        cx, cz = (x0 + x1) // 2, (z0 + z1) // 2; g.gable(x0, top + 1, z0, x1, z1, roof, along, pitch, wall=wall)
        dx, dz = {'south': (cx, z1), 'north': (cx, z0), 'east': (x1, cz), 'west': (x0, cz)}[door]
        for f in NAMES:
            n = w if f in ('north', 'south') else d
            for t in range(3, n - 1, 4):
                X, Z = (x0 + t, z1 if f == 'south' else z0) if f in ('north', 'south') else (x1 if f == 'east' else x0, z0 + t)
                if abs(X - dx) + abs(Z - dz) < 3 and f == door: continue
                g.window(X, y + 2, Z, 1, 2, f, glass, None, sill=False, shutters=wood); o = DIRS[f]; g.soft(X + o[0], y + 1, Z + o[1], f'{fam(wood, "trapdoor", "oak_trapdoor")}[facing={f},half=top,open=false]')
        g.door(dx, y + 1, dz, wood, door, frame=ax('y')); o = DIRS[door]; st = fam(base, 'stairs'); st and g.soft(dx + o[0], y, dz + o[1], f'{st}[facing={OPP[door]}]'); a, b = dx + o[0], dz + o[1]
        if g.free(a, y + 3, b):
            if g.free(a, y + 4, b) and g.free(a, y + 5, b): g.set(a, y + 4, b, ax('x' if o[0] else 'z'))
            g.hanging_lamp(a, y + 3, b, 0)
        if smoke: X, Z = (x0 + 1, z0 + 1); g.box(X, y + 1, Z, X, top, Z, base); g.chimney(X, top + 1, Z, max(3, round((d if along == 'x' else w) / 2 * pitch) + 1), base)
        g.hanging_lamp(cx, top, cz, 1)
        if furnish and min(w, d) >= 5:
            back = OPP[door]; g.rug(cx - 1, y + 1, cz - 1, cx + 1, cz + 1, 'red'); inner = lambda a, b: (min(max(a, x0 + 1), x1 - 1), min(max(b, z0 + 1), z1 - 1))
            bx, bz = {'south': (x1 - 1, z0 + 1), 'north': (x0 + 1, z1 - 1), 'east': (x0 + 1, z1 - 1), 'west': (x1 - 1, z1 - 1)}[door]; g.bed(bx, y + 1, bz, door, 'white', side=False)
            tx, tz = {'south': (x1 - 2, z1 - 2), 'north': (x1 - 2, z0 + 2), 'east': (x1 - 2, z0 + 2), 'west': (x0 + 2, z0 + 2)}[door]; g.table(tx, y + 1, tz, 1, 1, wood)
            sx, sz = {'south': (x0 + 1, z0 + 3), 'north': (x0 + 1, z0 + 3), 'east': (x0 + 3, z0 + 1), 'west': (x0 + 3, z0 + 1)}[door]; g.set(sx, y + 1, sz, f'furnace[facing={"east" if door in ("south", "north") else "south"},lit=true]'); g.soft(sx, y + 2, sz, 'flower_pot')
            qx, qz = inner(x0 + 1, z1 - 1) if door != 'north' else inner(x1 - 1, z1 - 1); g.crates(qx, y + 1, qz, 2, spread=0)

    # --- life ---
    def table(g, x, y, z, w=2, d=1, m='oak', chairs=True, set_=True, top=None):
        """w along x, d along z, with chairs and things on it. top: a block with legs of its own."""
        p = plank(m); sl = fam(m, 'slab', p); g.box(x, y, z, x + w - 1, y, z + d - 1, top or (f'{sl}[type=top]' if sl != p else p))
        st = fam(m, 'stairs')                                                    # turned upside down they are the ends of a table and stand on the floor
        for f, a, b, a1, b1 in ((('west', x, z, x, z + d - 1), ('east', x + w - 1, z, x + w - 1, z + d - 1)) if w >= d else (('north', x, z, x + w - 1, z), ('south', x, z + d - 1, x + w - 1, z + d - 1))): top or st and g.box(a, y, b, a1, y, b1, f'{st}[facing={f},half=top]')
        if chairs:
            for i in range(0, w, 2): g._chair(x + i, y, z - 1, 'south', m); g._chair(x + i, y, z + d, 'north', m)
        if set_:
            for i in range(w):
                for j in range(d):
                    q = g.rng.random(); t = 'candle[candles=2,lit=true]' if q < .3 else 'flower_pot' if q < .42 else 'potted_dandelion' if q < .52 else 'cake' if q < .58 else None
                    if t: g.soft(x + i, y + 1, z + j, t)
    def _chair(g, x, y, z, facing, m):
        if g.free(x, y, z): g.chair(x, y, z, facing, m)
    def chair(g, x, y, z, facing='south', m='oak'): g.set(x, y, z, f'{fam(m, "stairs", "oak_stairs")}[facing={OPP[facing]}]')
    def bed(g, x, y, z, facing='south', color='red', m='oak', side=True):
        """The pillow is at (x, y, z), the foot looks to `facing`. side: a night table with a candle."""
        f = g._frame(x, y, z, facing); b = f'{color}_bed' if exists(f'{color}_bed') else 'red_bed'; g.set(*f(0, 0, 0), f'{b}[facing={OPP[facing]},part=head]'); g.set(*f(0, 0, 1), f'{b}[facing={OPP[facing]},part=foot]')
        if side and g.free(*f(1, 0)): g.set(*f(1, 0), 'barrel[facing=up]'); g.soft(*f(1, 1), 'candle[candles=1,lit=true]')
    def shelf(g, x, y, z, w=3, h=3, facing='south', m='bookshelf', trim='oak_planks'):
        """A wall of shelves, centred on x or z."""
        f = g._frame(x, y, z, facing); a, b = -((w - 1) // 2), w // 2; books = mix((m, 7), (f'chiseled_bookshelf[facing={facing},slot_0_occupied=true,slot_3_occupied=true]', 1), (f'barrel[facing={facing}]', 1)) if m == 'bookshelf' else m; g.fill([f(i, j) for i in range(a, b + 1) for j in range(h)], books); s = fam(trim, 'slab')
        if s: g.fill([f(i, h) for i in range(a, b + 1) if g.free(*f(i, h))], f'{s}[type=bottom]')
    def stove(g, x, y, z, facing='south', m='bricks', h=6):
        """Three wide: fire in the middle, pots on top, a pipe h high."""
        f = g._frame(x, y, z, facing); g.set(*f(-1, 0), m); g.set(*f(0, 0), f'blast_furnace[facing={facing},lit=true]'); g.set(*f(1, 0), f'smoker[facing={facing},lit=true]'); g.set(*f(-1, 1), 'water_cauldron[level=3]'); g.set(*f(0, 1), m); g.fill([f(0, j) for j in range(2, h)], fam(m, 'wall', m)); g.soft(*f(1, 1), 'flower_pot')
    def lamp_post(g, x, y, z, h=4, m='oak_fence', lamp='lantern', arm='south', foot='cobblestone_wall'):
        """A post with an arm; lamp hangs from it. arm=None puts it on top."""
        g.set(x, y, z, foot or m); g.box(x, y + 1, z, x, y + h, z, m)
        if arm: a, b = DIRS[arm]; g.set(x + a, y + h, z + b, m); g.set(x + a, y + h - 1, z + b, g._hang(lamp))
        else: g.set(x, y + h + 1, z, lamp)
    @staticmethod
    def _hang(lamp): return lamp + '[hanging=true]' if lamp in ('lantern', 'soul_lantern') else lamp
    def hanging_lamp(g, x, y, z, drop=2, lamp='lantern', chain='chain'):
        """From the ceiling cell at y downwards."""
        for k in range(drop): g.set(x, y - k, z, chain)
        g.set(x, y - drop, z, g._hang(lamp)); up = next((k for k in range(1, 25) if not g.free(x, y + k, z)), 0)
        if up > 1: g.box(x, y + 1, z, x, y + up - 1, z, chain)
    def lamps(g, where, post='oak_fence', lamp='lantern', floor=None):
        """A table of lamps, 'x,y,z,how ...', relative to the base, y is where one stands. how: p on a post, l on a low one, hN under N chains from the ceiling, wn we ws ww on the wall there, f let into the floor."""
        for q in where.split():
            *at, how = q.split(','); x, y, z = (int(v) + b for v, b in zip(at, g.base))
            if how in 'pl': n = 3 if how == 'p' else 1; g.box(x, y, z, x, y + n - 1, z, post); g.set(x, y + n, z, lamp)
            elif how == 'f': g.set(x, y - 1, z, floor or lamp)
            elif how[0] == 'w': g.set(x, y + 2, z, g._hang(lamp))
            else: n = int(how[1:]); up = next((k for k in range(2, 14) if not g.free(x, y + k, z)), n + 3); g.box(x, y + up - 1 - n, z, x, y + up - 1, z, 'chain'); g.set(x, y + up - 1 - n, z, g._hang(lamp))
    def crates(g, x, y, z, n=5, m=None, spread=1):
        """A loose pile."""
        m = m or mix(('barrel[facing=up]', 3), ('barrel[facing=south]', 2), ('barrel[facing=east]', 2), ('composter', 1)); spots = [(0, 0), (1, 0), (0, 1), (-1, 0), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)][:1 if not spread else 9]; k = 0
        for j in range(3):
            for a, b in spots[:max(1, (n + 1) // 2 + 1 - j * 2)] if spread else spots:
                if k < n and g.free(x + a, y + j, z + b) and (j == 0 or not g.free(x + a, y + j - 1, z + b)): g.set(x + a, y + j, z + b, m); k += 1
    def barrels(g, x, y, z, n=4): g.crates(x, y, z, n, mix(('barrel[facing=up]', 4), ('barrel[facing=south]', 1)))
    def rug(g, x0, y, z0, x1, z1, color='red', border=None):
        """Carpet on the floor, y is the cell above it. color: a dye, a carpet or any thin block."""
        n = lambda c: f'{c}_carpet' if exists(f'{c}_carpet') else c; x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); b = border and n(border)
        for X in range(x0, x1 + 1):
            for Z in range(z0, z1 + 1): g.soft(X, y, Z, b if b and (X in (x0, x1) or Z in (z0, z1)) else n(color))
    def banner(g, x, y, z, color='red', facing='south', h=5, w=1, trim='yellow'):
        """Long cloth on a wall; y is its upper edge, (x, z) the first cell outside. w: half width."""
        f = g._frame(x, y, z, facing); n = lambda c: f'{c}_wool' if exists(f'{c}_wool') else c
        for i in range(-w, w + 1):
            for j in range(h - (abs(i) == w and w > 0)): g.set(*f(i, -j), n(trim) if j in (0, h - 2) else n(color))
        g.fill([f(i, 1) for i in range(-w, w + 1)], 'oak_slab[type=bottom]')
    def fountain(g, x, y, z, r=3, m='stone_bricks', fluid='water', lamp='sea_lantern'):
        """Basin on y with a two-storey middle. y is the first layer above the ground."""
        g.disc(x, y - 1, z, r, m); g.cyl(x, y, z, r, 1, m, t=1); g.cyl(x, y, z, r - 1, 1, fluid); sl, wl = fam(m, 'slab'), fam(m, 'wall', m); g.box(x, y, z, x, y + 1, z, m); g.set(x, y + 2, z, lamp); st = fam(m, 'stairs')
        if st and r > 2: [g.set(x + a, y + 1, z + b, f'{st}[facing={OPP[f]},half=top]') for f, (a, b) in DIRS.items()]
        g.set(x, y + 3, z, f'{sl}[type=bottom]' if sl else wl)
        if r > 3: [g.set(x + a * (r), y + 1, z + b * (r), 'lantern') for a, b in DIRS.values()]
    def market_stall(g, x, y, z, facing='south', colors=('red', 'white'), m='spruce', goods=None):
        """Five wide, three deep, striped awning; the seller stands behind the counter."""
        f = g._frame(x, y, z, facing); fence = fam(m, 'fence', 'spruce_fence'); goods = goods or ('melon', 'pumpkin', 'hay_block', 'flower_pot', 'potted_red_tulip', 'cake', 'barrel[facing=up]'); wool = [f'{c}_wool' if exists(f'{c}_wool') else c for c in colors]; sl = fam(m, 'slab', 'spruce_slab')
        for i in (-2, 2):
            for k in (1, -1): g.fill([f(i, j, k) for j in range(3 if k > 0 else 4)], fence)
        for i in range(-2, 3):
            for k, j in ((2, 2), (1, 3), (0, 3), (-1, 4), (-2, 4)): g.set(*f(i, j, k), wool[i % 2])
            if abs(i) < 2: g.set(*f(i, 0, 1), f'{sl}[type=top]' if i else 'barrel[facing=up]'); g.soft(*f(i, 1, 1), goods[(i + 1 + x + z) % len(goods)] if goods[(i + 1 + x + z) % len(goods)] not in ('hay_block', 'melon', 'pumpkin') else 'potted_cornflower')
        g.crates(*f(-1, 0, -1), 2, spread=0); g.set(*f(1, 0, -1), goods[(x + z) % 3]); g.set(*f(0, 2, 0), 'lantern[hanging=true]')
    def garden(g, x0, y, z0, x1, z1, plants=('poppy', 'cornflower', 'oxeye_daisy', 'short_grass', 'azure_bluet'), soil='grass_block', fence=None, density=.6):
        """Bed whose soil is at y, plants above it."""
        x0, x1, z0, z1 = *sorted((x0, x1)), *sorted((z0, z1)); g.box(x0, y, z0, x1, y, z1, soil)
        if fence: g.walls(x0, y + 1, z0, x1, y + 1, z1, fence)
        k = 1 if fence else 0
        for X in range(x0 + k, x1 + 1 - k):
            for Z in range(z0 + k, z1 + 1 - k):
                if g.rng.random() < density: g.soft(X, y + 1, Z, plants[int(g.rng.random() * len(plants))])
    def _leaf(g, k): return k if not isinstance(k, str) or exists(k) else f'{k}_leaves'
    def _cloud(g, x, y, z, r, m, flat=.8):
        k = math.ceil(r); c = [(x + a, y + b, z + d) for a in range(-k, k + 1) for b in range(-k, k + 1) for d in range(-k, k + 1) if math.hypot(a, b / flat, d) < r - .5 + g.rng.random() * .9 and g.free(x + a, y + b, z + d)]; g.fill(c, m)
    def tree(g, x, y, z, kind='oak', h=7, log=None, leaves=None):
        """y is the first cell above the ground. kind: oak birch spruce willow poplar palm dead cherry jungle acacia dark_oak mangrove; log and leaves take own blocks."""
        wood = {'willow': 'oak', 'poplar': 'birch', 'palm': 'jungle', 'dead': 'spruce'}.get(kind, kind)
        if wood not in WOODS: raise ValueError(f'tree kind {kind!r}: oak birch spruce willow poplar palm dead cherry jungle acacia dark_oak mangrove')
        log = log or f'{wood}_log'; lf = g._leaf(leaves or wood); r = lambda a, b: a + g.rng.random() * (b - a); c = lambda X, Y, Z: g.set(X, Y, Z, log)
        if kind == 'spruce':
            for k in range(2, h + 3):
                q = max(.4, (h + 3 - k) / h * (1.6 + h * .22) * (1 if k % 2 else .68)); n = math.ceil(q); g.fill([(x + a, y + k, z + b) for a in range(-n, n + 1) for b in range(-n, n + 1) if a * a + b * b <= q * q + .3 and g.rng.random() < .94 and g.free(x + a, y + k, z + b)], lf)
            g.box(x, y, z, x, y + h, z, log); return
        if kind == 'palm':
            a = r(0, 6.3); X, Z = x, z
            for k in range(h): b = (k / h) ** 2 * h * .3; X, Z = round(x + math.cos(a) * b), round(z + math.sin(a) * b); c(X, y + k, Z)
            for i in range(8):
                q = i * math.pi / 4; [g.soft(X + round(math.cos(q) * k), y + h - (0 if k < 3 else k - 2), Z + round(math.sin(q) * k), lf) for k in range(0 if i == 0 else 1, 5)]
            return
        if kind == 'dead':
            g.box(x, y, z, x, y + h - 1, z, log)
            for i in range(4 + h // 4): a, k, l = r(0, 6.3), round(r(h * .45, h)), r(1.5, h * .45); g.line((x, y + k - 1, z), (x + math.cos(a) * l, y + k - 1 + l * .7, z + math.sin(a) * l), log)
            return
        big = h > 9; g.box(x, y, z, x, y + h - 1, z, log)
        if big: [g.box(x + a, y, z + b, x + a, y + round(r(1, 3)), z + b, log) for a, b in DIRS.values()]
        if kind in ('poplar', 'birch') : [g._cloud(x, y + round(h * t), z, q * (1.5 + h * .09), lf, 1) for t, q in ((.55, .9), (.75, 1), (.98, .7))]; return
        R = 1.7 + h * .17; g._cloud(x, y + h, z, R, lf, .3 if kind == 'acacia' else .75)
        for i in range(3 + h // 4):
            a = i * 2.4 + r(0, 1); l = R * r(.75, 1.15); k = round(h * r(.62, .9)); e = (round(x + math.cos(a) * l), y + k + round(l * .35), round(z + math.sin(a) * l)); g.line((x, y + k - 1, z), e, log); g._cloud(*e, R * r(.6, .85), lf, .35 if kind == 'acacia' else .75)
        if kind in ('willow', 'mangrove'):
            n = math.ceil(R * 2)
            for a in range(-n, n + 1):
                for b in range(-n, n + 1):
                    if g.rng.random() < .42:
                        Y = next((k for k in range(y + h + 5, y + 2, -1) if not g.free(x + a, k, z + b)), 0); low = next((k for k in range(Y, y, -1) if g.free(x + a, k, z + b)), 0) if Y else 0; math.hypot(a, b) > R * .7 and low and [g.soft(x + a, k, z + b, lf) for k in range(low, max(y + 1, low - round(r(2, h * .5))), -1)]
    def bush(g, x, y, z, m='oak_leaves', r=1.4): g._cloud(x, y, z, r, g._leaf(m), .8)
    def rocks(g, x, y, z, r=2, m=None):
        """A few boulders half in the ground."""
        m = m or mix(('stone', 3), ('andesite', 2), ('cobblestone', 2), ('mossy_cobblestone', 1))
        for i in range(3): a = g.rng.random() * 6.3; q = r * (1, .65, .45)[i]; d = 0 if i == 0 else r * 1.2; g.sphere(round(x + math.cos(a) * d), y + round(q * .25) - 1, round(z + math.sin(a) * d), q, m, squash=.8)

    # --- marks, whole-grid tools ---
    def mark(g, name, x, y, z):
        """See Marks in docs/CONTENT.md. The cell a person's feet are in."""
        import wk; line = wk.where()
        if not isinstance(name, str): name, x, y, z = z, name, x, y
        kind, _, side = name.partition(':'); own = kind in ('gacha', 'waystation') and side in ('', *DIRS) and wk.load('worldkeepers').draw.get(f'worldkeepers:{kind}_{wk.cur.ns}')
        if own: o = Grid(own[1], own[2]); own[0](o); g.paste(o, x, y - 1, z, (NAMES.index(side or 'south') - 2) % 4); return
        if not (0 <= x < g.size[0] and 0 <= y < g.size[1] and 0 <= z < g.size[2]): wk.err(f'mark {name!r} at {x},{y},{z} is outside the grid {g.size}', line)
        g.marks.append(dict(k=wk.mark_id(name, line), p=[math.floor(x), math.floor(y), math.floor(z)], raw=name))
    def light(g, x, y, z, level=14): g.soft(x, y, z, f'light[level={level}]')
    def noise(g, x, z, scale=12, seed=0): """Smooth noise from -1 to 1 at a place, numbers or arrays."""; n = value_noise(x, z, scale, seed + 5); return float(n) if np.ndim(n) == 0 else n
    def erode(g, amount=.3, scale=5, seed=0, above=None):
        """Ruins: bites out of everything above a height, more at the top."""
        lo = g.base[1] + 1 if above is None else above; solid = g.a > 1; X, Y, Z = np.nonzero(solid); k = Y >= lo; X, Y, Z = X[k], Y[k], Z[k]
        if not X.size: return
        top = max(1, Y.max() - lo); n = value_noise(X + Y * .9, Z - Y * .6, scale, seed + 9) * .5 + .5; k = n < amount * (.4 + 1.2 * (Y - lo) / top); g.a[X[k], Y[k], Z[k]] = 1
    def _turned(g, name, turns, mirror=None):
        id, _, st = name.partition('[')
        if not st: return name
        kv = dict(p.split('=') for p in st.rstrip(']').split(','))
        def d(f):
            if f not in DIRS: return f
            if mirror == 'x' and f in ('east', 'west') or mirror == 'z' and f in ('north', 'south'): f = OPP[f]
            return NAMES[(NAMES.index(f) + turns) % 4]
        out = {}
        for k, v in kv.items():
            if k in DIRS: k = d(k)
            elif k == 'facing': v = d(v)
            elif k == 'axis' and turns % 2 and v in 'xz': v = 'z' if v == 'x' else 'x'
            elif k == 'hinge' and mirror: v = 'left' if v == 'right' else 'right'
            elif k == 'rotation': v = str((int(v) + 4 * turns) % 16)
            out[k] = v
        return id + '[' + ','.join(f'{k}={v}' for k, v in out.items()) + ']'
    def rotate(g, turns=1):
        """A new grid, turned clockwise by quarter turns (south becomes west), for paste()."""
        turns %= 4; n = g.size if turns % 2 == 0 else (g.size[2], g.size[1], g.size[0]); o = Grid(n, seed=g.seed); at = lambda x, z: ((x, z), (g.size[2] - 1 - z, x), (g.size[0] - 1 - x, g.size[2] - 1 - z), (z, g.size[0] - 1 - x))[turns]; o.a = np.rot90(g.a, -turns, (0, 2)).copy()
        o.a = {0: g.a, 1: g.a[:, :, ::-1].transpose(2, 1, 0), 2: g.a[::-1, :, ::-1], 3: g.a[::-1].transpose(2, 1, 0)}[turns].copy(); b = at(g.base[0], g.base[2]); o.base = [b[0], g.base[1], b[1]]; o._names(g, [g._turned(s, turns) for s in g.names])
        o.marks = [{**m, 'p': [(q := at(m['p'][0], m['p'][2]))[0], m['p'][1], q[1]]} for m in g.marks]; return o
    def _names(o, g, names):
        lut = np.zeros(len(names) + 1, np.uint16)
        for i, (s, l) in enumerate(zip(names, g.lines), 1):
            if s not in o.index: o.names.append(s); o.lines.append(l); o.index[s] = len(o.names)
            lut[i] = o.index[s]
        o.a = lut[o.a]
    def mirror(g, axis='x'):
        """Copies the half with the lower x (or z) onto the other half, so draw only one side. Marks stay single."""
        ax = 0 if axis == 'x' else 2; f = np.flip(g.a, ax); tmp = Grid(g.size); tmp.a = f.copy(); names = [g._turned(s, 0, axis) for s in g.names]; tmp.names, tmp.lines, tmp.index = list(g.names), list(g.lines), dict(g.index); tmp._names(g, names); g.names, g.lines, g.index = tmp.names, tmp.lines, tmp.index
        n = g.size[ax]; sl = [slice(None)] * 3; sl[ax] = slice(n - n // 2, None); sl = tuple(sl); g.a[sl] = np.where(tmp.a[sl] > 0, tmp.a[sl], g.a[sl])
    def paste(g, other, x, y, z, turns=0):
        """Puts another grid here; its base (the middle of its floor unless given) lands on (x, y, z). Untouched cells keep what is there, marks come along."""
        o = other.rotate(turns); X, Y, Z = np.nonzero(o.a); v = o.a[X, Y, Z]; lut = np.array([0] + [g.id(s) for s in o.names], np.uint16); d = [math.floor(a) - b for a, b in zip((x, y, z), o.base)]; P_ = [X + d[0], Y + d[1], Z + d[2]]; ok = np.logical_and.reduce([(c >= 0) & (c < n) for c, n in zip(P_, g.size)]); g.outside += int((~ok).sum()); g.a[tuple(c[ok] for c in P_)] = lut[v[ok]]
        g.marks += [{**m, 'p': [a + b for a, b in zip(m['p'], d)]} for m in o.marks]


# --- saving -----------------------------------------------------------------------------------------------------------
OPEN = re.compile(r'(^|_)(air|water|lava|stairs|slab|fence|fence_gate|wall|pane|bars|door|trapdoor|carpet|torch|lantern|chain|rod|candle|cake|bed|pot|potted_\w+|ladder|vines?|button|plate|sign|banner|head|skull|rail|lever|grass|fern|flower|sapling|poppy|dandelion|orchid|allium|bluet|tulip|daisy|cornflower|rose|lily|bush|mushroom|roots|sprouts|coral|fan|seagrass|kelp|cluster|bud|dripstone|dripleaf|lichen|vein|web|cobweb|campfire|chest|anvil|bell|lectern|stonecutter|grindstone|brewing_stand|cauldron|hopper|composter|conduit|scaffolding|snow|light|structure_void|fire|crop|wheat|carrots|potatoes|beetroots|stem|cane|bamboo|cactus|leaves|petals|egg|frogspawn|shrieker|sensor|repeater|comparator|wire|tripwire|hook|daylight_detector|enchanting_table|end_portal_frame|pointed_dripstone|azalea|barrier)$|^(torchflower|wither_rose|sunflower|lilac|peony|oxeye_daisy|sweet_berry_bush|cocoa|heavy_core|decorated_pot|moss_carpet|big_dripleaf|spore_blossom|hanging_roots|nether_wart|pitcher_plant|water_cauldron)$')


def kinds(g):
    """Per palette entry: what it joins with, and whether its sides are full."""
    import wk; out = []
    for s in g.names:
        id = s.partition('[')[0]; own = id.partition(':')[2] or id; w = wk.loaded.get(id.partition(':')[0]) if ':' in id else next((q for q in (wk.cur, wk.loaded.get('worldkeepers')) if q and own in q.ids.get('block', {})), None)
        b = next((b for b in w.data['blocks'] if b['id'] == f'{w.ns}:{own}'), None) if w else None; sh = b and b['shape']
        if w and not b: sh = next((k for k in ('stairs', 'slab', 'wall') if own.endswith('_' + k)), None)
        kind = sh if w else next((k for k in ('fence_gate', 'fence', 'stairs', 'wall', 'pane') if own.endswith('_' + k)), 'pane' if own == 'iron_bars' else None)
        if kind == 'wall' and own.endswith(('wall_torch', 'wall_sign', 'wall_banner')): kind = None
        full = sh in ('cube', 'pillar', 'set', 'falling') if w else own != 'air' and not OPEN.search(own); out.append((kind if '[' not in s or 'north=' not in s and 'east=' not in s else 'fixed', full, 'leaves' if (sh == 'leaves' if w else own.endswith('_leaves')) else None))
    return out


def hang(g, reach=12):
    """A lantern or chain with nothing right above it gets a chain up to the first block there, else an arm from the wall beside it. A lantern that stands on something stays."""
    full = np.array([False, *[solid(n) and not re.search(r'slab\[.*type=top|_bed|leaves', n) for n in g.names]]); leaf = np.array([False, *['leaves' in n for n in g.names]]); lamp = np.array([False, *[bool(re.search(r'(^|:)(soul_)?lantern\b|(^|:)chain($|\[axis=y)', n)) for n in g.names]])
    a = g.a; NX, ny, NZ = g.size; foot = full | np.array([False, *['_rail' in n for n in g.names]])
    for x, y, z in np.argwhere(lamp[a]):
        up = a[x, y + 1:y + 2 + reach, z]; n = g.names[a[x, y, z] - 1]; light = 'chain' not in n; bare_ = n.partition('[')[0]
        if light and 'hanging=true' not in n and y and (foot[a[x, y - 1, z]] or a[x, y - 1, z] == 0 and y <= g.base[1] + 1) or not up.size: continue
        if lamp[up[0]] or full[up[0]]:
            if light: g.set(x, y, z, bare_ + '[hanging=true]')
            continue
        k = next((k for k, v in enumerate(up) if v > 1), None)
        if k and (full[up[k]] or lamp[up[k]] or leaf[up[k]]): g.box(x, y + 1, z, x, y + k, z, 'chain[axis=y]')
        elif light and g.free(x, y + 1, z) and any(0 <= x + i < NX and 0 <= z + j < NZ and full[a[x + i, y + 1, z + j]] for i, j in D4): g.set(x, y + 1, z, 'dark_oak_fence')
        else: continue
        if light: g.set(x, y, z, bare_ + '[hanging=true]')


def legs(g):
    """A board of top slabs that floats half a block over a floor, with nothing beside it that carries it, stands on its ends: stairs turned upside down."""
    top = np.array([False, *['_slab[' in n and 'type=top' in n for n in g.names]]); full = np.array([False, *[solid(n) for n in g.names]]); a = g.a; todo = {(x, y, z) for x, y, z in map(tuple, np.argwhere(top[a]).tolist()) if y and full[a[x, y - 1, z]]}
    while todo:
        c = todo.pop(); group = [c]
        for x, y, z in group:
            for i, j in D4:
                q = (x + i, y, z + j)
                if q in todo: todo.remove(q); group.append(q)
        beside = {(x + i, y, z + j) for x, y, z in group for i, j in D4} - set(group)
        if len(group) > 60 or any(0 <= x < g.size[0] and 0 <= z < g.size[2] and full[a[x, y, z]] and not re.search(r'_stairs(\[(?!.*half=top)|$)', g.names[a[x, y, z] - 1]) for x, y, z in beside): continue
        xs, zs = [q[0] for q in group], [q[2] for q in group]; k = 0 if max(xs) - min(xs) >= max(zs) - min(zs) else 2; lo, hi = min(q[k] for q in group), max(q[k] for q in group)
        for q in group:
            n = g.names[a[q] - 1].partition('[')[0].replace('_slab', '_stairs')
            if q[k] in (lo, hi) and exists(n): g.set(*q, f"{n}[facing={('west', 'east') [q[k] == hi] if k == 0 else ('north', 'south')[q[k] == hi]},half=top]")


def connect(g):
    """Joins fences, panes, walls and corner stairs the way the game would."""
    legs(g); hang(g)
    K = kinds(g); a = np.pad(g.a, 1); kind = np.array([''] + [k[0] or '' for k in K]); full = np.array([False] + [k[1] for k in K]); of = lambda A: kind[A]
    for i, (k, _, leaf) in enumerate(K):
        if leaf and 'persistent' not in g.names[i]: s = g.names[i]; g.names[i] = s[:-1] + ',persistent=true]' if s.endswith(']') else s + '[persistent=true]'
    g.index = {}
    for i, s in enumerate(g.names, 1): g.index.setdefault(s, i)
    def variant(i, extra):
        s = g.names[i - 1]; s = (s[:-1] + ',' if s.endswith(']') else s + '[') + extra + ']'
        if s not in g.index: g.names.append(s); g.lines.append(g.lines[i - 1]); g.index[s] = len(g.names)
        return g.index[s]
    D = [(0, -1), (1, 0), (0, 1), (-1, 0)]; new = {}
    for name, joins in (('fence', ('fence', 'fence_gate')), ('pane', ('pane', 'wall')), ('wall', ('wall', 'pane', 'fence_gate'))):
        P_ = np.nonzero(of(a) == name)
        if not P_[0].size: continue
        code = np.zeros(P_[0].size, int); near = []
        for n, (dx, dz) in enumerate(D): q = a[P_[0] + dx, P_[1], P_[2] + dz]; j = full[q] | np.isin(kind[q], joins); near.append(j); code |= j.astype(int) << n
        if name == 'wall':
            above = a[P_[0], P_[1] + 1, P_[2]]; tall = full[above] | (kind[above] == 'wall'); line = (near[0] & near[2] & ~near[1] & ~near[3]) | (near[1] & near[3] & ~near[0] & ~near[2]); up = ~line | (above > 1) & ~full[above]; code |= tall.astype(int) << 4 | up.astype(int) << 5
        ids = a[P_]; key = ids.astype(np.int64) << 8 | code
        for v in np.unique(key):
            c = int(v & 255); word = lambda n: ('tall' if c & 16 else 'low') if c >> n & 1 and name == 'wall' else 'none' if name == 'wall' else str(bool(c >> n & 1)).lower(); m = variant(int(v >> 8), ','.join(f'{NAMES[n]}={word(n)}' for n in range(4)) + (f',up={str(bool(c & 32)).lower()}' if name == 'wall' else '')); new.setdefault('at', []).append((tuple(p[key == v] for p in P_), m))
    st = [(i, dict(p.split('=') for p in s.partition('[')[2].rstrip(']').split(',') if '=' in p)) for i, s in enumerate(g.names, 1) if i <= len(K) and K[i - 1][0] == 'stairs']
    if st:
        face = np.full(len(g.names) + 1, -1); half = np.zeros(len(g.names) + 1, int)
        for i, p in st: face[i] = NAMES.index(p.get('facing', 'north')); half[i] = p.get('half') == 'top'
        P_ = np.nonzero(face[np.minimum(a, len(face) - 1)] >= 0); ids = a[P_]; f, h = face[ids], half[ids]; dx, dz = np.array([d[0] for d in D]), np.array([d[1] for d in D]); at = lambda d: a[P_[0] + dx[d], P_[1], P_[2] + dz[d]]
        def take(d): q = at(d); return ~((face[q] == f) & (half[q] == h))
        out = np.zeros(f.size, int); q = at((f + 2) % 4); f3 = face[q]; k = (f3 >= 0) & (half[q] == h) & ((f3 - f) % 2 == 1) & take(np.maximum(f3, 0)); out[k] = np.where(f3 == (f + 3) % 4, 1, 2)[k]
        q = at(f); f2 = face[q]; k = (f2 >= 0) & (half[q] == h) & ((f2 - f) % 2 == 1) & take((np.maximum(f2, 0) + 2) % 4); out[k] = np.where(f2 == (f + 3) % 4, 3, 4)[k]; key = ids.astype(np.int64) << 8 | out
        for v in np.unique(key[out > 0]):
            if 'shape=' in g.names[int(v >> 8) - 1]: continue
            new.setdefault('at', []).append((tuple(p[key == v] for p in P_), variant(int(v >> 8), 'shape=' + ('', 'inner_left', 'inner_right', 'outer_left', 'outer_right')[int(v & 255)])))
    for where, m in new.get('at', []): a[where] = m
    g.a = a[1:-1, 1:-1, 1:-1]


def encode(g, names, marks, front):
    """The .wkb file of docs/ENGINE.md, with only the used palette."""
    used = np.unique(g.a); used = used[used > 0]; lut = np.zeros(len(g.names) + 1, '<u2'); lut[used] = np.arange(1, used.size + 1)
    head = json.dumps(dict(size=list(g.size), base=g.base, front=front, palette=[names[i - 1] for i in used], marks=marks)).encode()
    return gzip.compress(struct.pack('>i', len(head)) + head + lut[g.a].transpose(1, 2, 0).astype('<u2').tobytes(), 5, mtime=0)


def walk(g, names):
    """Marks nobody can reach on foot from the arrival mark, or from the ground around the building."""
    soft = np.array([False, *[not solid(n) for n in names]]); wet = np.array([False, *['water' in n for n in names]]); a = g.a; gy = g.base[1]; Y = np.arange(g.size[1])[None, :, None]; free = np.where(a == 0, Y > gy, soft[a]); climb = np.array([False, *['ladder' in n or 'vine' in n or 'water' in n or 'rope' in n for n in names]])[a]; stand = np.zeros(a.shape, bool)
    trap = np.array([False, *['trapdoor' in n for n in names]])[a]
    stand[:, 1:-1] = free[:, 1:-1] & free[:, 2:] & (~free[:, :-2] | climb[:, :-2] | climb[:, 1:-1]); nx, ny, nz = g.size; q = deque(); seen = np.zeros(a.shape, bool); starts = [m['p'] for m in g.marks if m['raw'] == 'spawn'] or [(x, y, z) for x in range(nx) for z in range(nz) if x in (0, nx - 1) or z in (0, nz - 1) for y in range(max(1, gy - 2), min(ny - 1, gy + 4))]
    for x, y, z in starts:
        for y in (y, y - 1, y + 1):
            if 0 <= y < ny and stand[x, y, z] and not seen[x, y, z]: seen[x, y, z] = True; q.append((x, y, z)); break
    while q:
        x, y, z = q.popleft(); nxt = []
        for d in (1, -1):
            # A trapdoor opens. From the top one steps onto a ladder below.
            t = y + d * (1 + bool(0 < y + d < ny - 1 and trap[x, y + d, z]))
            if 0 < t < ny - 1 and free[x, t, z] and (climb[x, y, z] or d < 0 and climb[x, t, z]): nxt.append((x, t, z))
        for dx, dz in D4:
            X, Z = x + dx, z + dz
            if not (0 <= X < nx and 0 <= Z < nz): continue
            for dy in (1, 0, -1, -2, -3):
                if 0 < y + dy < ny - 1 and stand[X, y + dy, Z]:
                    if dy == 1 and not (y + 2 < ny and free[x, y + 2, z]) or dy < 0 and not free[X, y + dy:y + 2, Z].all(): continue
                    nxt.append((X, y + dy, Z)); break
        for p in nxt:
            if not seen[p]: seen[p] = True; q.append(p)
    bad = []
    for m in g.marks:
        x, y, z = m['p']; s = seen[max(0, x - 1):x + 2, max(0, y - 1):y + 2, max(0, z - 1):z + 2]
        if not s.any() and m['raw'] != 'spawn': bad.append(f'{m["raw"]} at {x},{y},{z}')
    return bad, int(seen.sum())
D4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
def solid(n):
    id = n.partition('[')[0].partition(':')[2] or n.partition('[')[0]
    return not (id == 'air' or re.search(r'(_door|carpet|torch|candle|vine|rail|button|pressure_plate|sign|banner|light|water|web|grass|fern|flower|tulip|daisy|bluet|cornflower|poppy|orchid|allium|rose|dandelion|lily|mushroom|sapling|roots|crop|wheat|ladder|lantern|chain|bush|rope|rug)$', id)) if not (n.startswith(tuple(OWN)) and OWN) else OWN[n.partition('[')[0]]
OWN = {}  # own blocks: solid or not, filled by gen.py
