"""The Borrowed Moon: buildings. The hero is District One with the Weighing Hall and the scales that stand through its roof."""
import math
import numpy as np
from wk import *

IRON, PALE = 'staple_iron_plate', mix(('dust_brick', 6), ('calcite', 1), ('smooth_stone', 1))
LAYERS = ramp(0, 9, 'moon_core', 'cut_edge', 'cut_edge')
KITS = {'home': 'home', 'office': 'office'}
MEANT = [('cutting_yard', None, 'hangs:chain', 'slings run from the hook out to the corners of the load'), ('kite_camp', None, 'hangs:chain', 'the cord of a kite runs up in a slant'),
         ('district_one', None, 'edge:hawser', 'the back of a rope as thick as a road'), ('district_one', None, 'loose:brass', 'rings to fall through'), ('harbour', None, 'loose:brass', 'rings of the regatta')]


# --- parts ------------------------------------------------------------------------------------------------------------
def staple(g, x, z, y=0, w=17, h=20, along='x', t=3, m=IRON):
    """An iron arch that holds two countries together. Its legs go into the ground."""
    for a in (0, w - t):
        p = (x + a, z, x + a + t - 1, z + t - 1) if along == 'x' else (x, z + a, x + t - 1, z + a + t - 1)
        g.box(p[0], y - 4, p[1], p[2], y + h, p[3], m)
    q = (x, z, x + w - 1, z + t - 1) if along == 'x' else (x, z, x + t - 1, z + w - 1)
    g.box(q[0], y + h - t + 1, q[1], q[2], y + h, q[3], m)
    for a in (t, w - t - 1):  # haunches
        p = (x + a, z + 1) if along == 'x' else (x + 1, z + a)
        g.box(p[0], y + h - t - 1, p[1], p[0], y + h - t, p[1], 'girder')


def post_lamp(g, x, y, z, h=4): g.box(x, y, z, x, y + h - 1, z, 'girder'); g.set(x, y + h, z, 'moon_lamp'); g.set(x, y + h + 1, z, 'brass_slab[type=bottom]')
def mast(g, x, y, z, h=11, r=2):
    """The light of a whole square: four heads on one pole, to be seen from the next country."""
    g.cyl(x, y, z, 1, 1, 'staple_dark'); g.box(x, y, z, x, y + h, z, IRON); g.set(x, y + h + 1, z, 'moon_lamp')
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): g.box(x + a, y + h, z + b, x + a * r, y + h, z + b * r, IRON); g.box(x + a * r, y + h - 2, z + b * r, x + a * r, y + h - 1, z + b * r, 'moon_lamp'); g.set(x + a * r, y + h - 3, z + b * r, 'brass_slab[type=top]')
def garland(g, x0, x1, y, z, axis='x'):
    """A chain of lanterns from wall to wall."""
    for i, u in enumerate(range(min(x0, x1), max(x0, x1) + 1)):
        q = lambda v: (u, v, z) if axis == 'x' else (z, v, u)
        g.set(*q(y), f'chain[axis={axis}]'); i % 3 == 1 and g.set(*q(y - 1), 'lantern[hanging=true]')
def speaker(g, x, y, z, h=5): g.box(x, y, z, x, y + h - 1, z, 'girder'); g.set(x, y + h, z, 'loudspeaker')


def cabinet(g, x0, z0, x1, z1, y, floors, face, fh=5, out=(), wall='filing_drawer', door='spruce', roof='district_roof'):
    """A house like a filing cabinet. Drawers that stand open are its balconies. y is the floor block."""
    top = y + floors * fh; cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    g.hollow(x0, y, z0, x1, top, z1, wall, floor='dust_brick', roof=IRON)
    for k in range(1, floors): g.box(x0 + 1, y + k * fh, z0 + 1, x1 - 1, y + k * fh, z1 - 1, 'spruce_planks')
    for k in range(floors + 1): g.walls(x0, y + k * fh, z0, x1, y + k * fh, z1, IRON)
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, y, z, x, top, z, IRON)
    if min(x1 - x0, z1 - z0) > 4: g.hip(x0, top + 1, z0, x1, z1, roof, pitch=.75); g.chimney(x0 + 2, top + 1, z1 - 3, 5, 'bricks', smoke=floors % 2 == 0)
    side = {'east': (x1, cz), 'west': (x0, cz), 'south': (cx, z1), 'north': (cx, z0)}; half = ((z1 - z0) if face in ('east', 'west') else (x1 - x0)) // 2
    f = g._frame(side[face][0], y, side[face][1], face)
    for n, (a, b) in side.items() if min(x1 - x0, z1 - z0) > 7 else ():  # somebody lives under the roof as well
        e = g._frame(a, top, b, n); g.box(*e(-1, 1, -1), *e(1, 3, -1), IRON); g.box(*e(0, 2, -1), *e(0, 3, -1), 'lit_window'); g.box(*e(-1, 4, -1), *e(1, 4, 0), roof + '_slab[type=bottom]' if roof == 'district_roof' else roof)
    for k in range(floors):
        g.set(cx, y + (k + 1) * fh, cz, 'moon_lamp')
        if k and k in out:
            for i in range(-3, 4):
                for d in range(1, 4):
                    g.set(*f(i, k * fh, d), wall)
                    if abs(i) == 3 or d == 3: g.set(*f(i, k * fh + 1, d), wall if d < 3 or abs(i) > 1 else 'calcite')
            for i in (-1, 0, 1): g.set(*f(i, k * fh, 4), 'brass_slab[type=top]')
            for i in (-2, 2): g.set(*f(i, k * fh + 1, 2), 'flowering_azalea_leaves[persistent=true]')
            for j in (1, 2): g.set(*f(0, k * fh + j, 0), 'air')
        else:
            for i in ((-half // 2, half // 2 + 1) if half > 3 else (0,)):
                if k or i: g.fill([f(i + a, k * fh + 2 + b, 0) for a in (0, 1) for b in (0, 1)], 'lit_window')
            if k: g.set(*f(0, k * fh + 2, 0), 'calcite'); g.set(*f(0, k * fh + 1, 1), 'brass_slab[type=top]')
    for n, (a, b) in side.items():  # most people are at home
        if n == face: continue
        for t in range(-(half - 2) // 3 * 3, half - 1, 3):
            u, v = (a, b + t) if n in ('east', 'west') else (a + t, b)
            for k in range(floors): min(u - x0, x1 - u) + min(v - z0, z1 - v) > 1 and g.box(u, y + k * fh + 2, v, u, y + k * fh + 3, v, 'light_gray_stained_glass' if (u * 7 + v * 5 + k * 3) % 5 == 0 else 'lit_window')
    g.door(side[face][0], y + 1, side[face][1], door, face, frame='brass'); g.set(*f(0, 3, 0), 'moon_lamp')
    if floors > 1: g.ladder(x0 + 1, y + 1, z0 + 1, (floors - 1) * fh + 1, 'east')
    return f


def home(g, x0, z0, x1, z1, y, color='yellow', beds=1):
    """One furnished room between inner walls. y is the cell people stand in."""
    g.rug(x0 + 2, y, z0 + 2, x1 - 2, z1 - 2, color, 'white'); g.table(x0 + (x1 - x0) // 2, y, z0 + (z1 - z0) // 2, 2, 1, 'spruce')
    for i in range(beds): g.bed(x1 - i * 2, y, z0, 'south', color, 'spruce', side=False)
    g.set(x1, y, z1, 'barrel[facing=up]'); g.set(x1, y + 1, z1, 'potted_fern'); g.set(x1 - 1, y, z1, 'crafting_table'); g.set(x0, y, z1, 'bookshelf'); g.set(x0, y + 1, z1, 'lantern')


def boat(put, L=26, sail='white_wool', hull='spruce_planks', trim='yellow_wool'):
    """Hull along u, v up, w across. put(u, v, w, material) decides which way is up. Full blocks only, so that it can lie on its side."""
    for u in range(L):
        t = u / (L - 1); half = max(0, round(4.4 * math.sin(math.pi * min(1, .16 + t * .8)) ** .6)); keel = 0 if .15 < t < .9 else 1 if t > .06 else 2
        for v in range(keel, 5):
            r = max(0, half - (2 - v if v < 2 else 0))
            for w in range(-r, r + 1):
                if v == keel or abs(w) == r or v == 3: put(u, v, w, trim if v == 4 else hull)
    for w in (-1, 0, 1): put(L, 4, w, trim)
    for v in range(4, 20): put(L // 2, v, 0, 'stripped_spruce_log')
    for v in range(8, 19):
        q = 7 - abs(v - 13) // 3
        for w in range(-q, q + 1): put(L // 2 + 1, v, w, sail if (w + 20) % 4 else trim)
    put(L // 2, 20, 0, 'moon_lamp'); put(3, 4, 0, 'moon_lamp'); put(L - 3, 4, 0, 'moon_lamp')


def upright(g, x, y, z, side=1): return lambda u, v, w, m: g.set(x + side * u, y + v, z + w, m)
def country(g, x0, y, z0, x1, z1, h=9, top='grass_block', skin=True):
    """A square cut of somebody's land with its layers showing."""
    g.box(x0, y - h, z0, x1, y - 1, z1, mix(('dirt', 3), ('coarse_dirt', 1), ('stone', 1)))
    if skin: g.walls(x0, y - h, z0, x1, y - 1, z1, 'cut_edge')
    g.box(x0, y, z0, x1, y, z1, top)

def fringe(g, G, w=12, seed=0, above=2, holes=True):
    """Lets a site fray into the landscape: near its sides the floor gives way to what grows there."""
    nx, ny, nz = g.size; X, Z = np.meshgrid(np.arange(nx), np.arange(nz), indexing='ij'); d = np.minimum(np.minimum(X, nx - 1 - X), np.minimum(Z, nz - 1 - Z)); n = np.array(g.noise(X, Z, 11, seed)) * .65 + np.array(g.noise(X, Z, 4, seed + 1)) * .35
    k = d < w * (.55 + .75 * n); busy = (g.a[:, G + 1:G + 1 + above + 6] > 1).any(1); k &= ~busy
    if not holes: k &= ~((g.a[:, max(0, G - 6):G + 1] == 1).any(1))
    g.a[np.repeat(k[:, None, :], ny, 1)] = 0; return k


def rope(g, points, r=3, sag=0, m=('hawser', 'hawser_dark')):
    """Rope as thick as a tower, laid in strands along points (x, y, z)."""
    P_ = []
    for p, q in zip(points, points[1:]):
        L = max(2, int(math.dist(p, q) * 2)); t = np.linspace(0, 1, L, endpoint=False); s = np.stack([p[i] + (q[i] - p[i]) * t for i in range(3)], 1); s[:, 1] -= sag * 4 * t * (1 - t); P_.append(s)
    P_ = np.concatenate([*P_, [points[-1]]]).astype(float); T = np.gradient(P_, axis=0); T /= np.linalg.norm(T, axis=1, keepdims=True) + 1e-9; run = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P_, axis=0), axis=1))])
    k = math.ceil(r); o = np.array([(i, j, l) for i in range(-k, k + 1) for j in range(-k, k + 1) for l in range(-k, k + 1) if i * i + j * j + l * l <= r * r + .4], float)
    U = np.cross(T, [0.31, 1, .17]); U /= np.linalg.norm(U, axis=1, keepdims=True) + 1e-9; V = np.cross(T, U)
    along = np.einsum('aj,bj->ab', T, o); near = abs(along) < 1; a = np.arctan2(np.einsum('aj,bj->ab', V, o), np.einsum('aj,bj->ab', U, o)); lay = ((a / (2 * math.pi) * 3 + run[:, None] / (r * 3.2)) % 1) < .3; C = P_[:, None] + o[None]
    for sel, mat in ((near & ~lay, m[0]), (near & lay, m[1])): c = C[sel]; g.put(np.rint(c[:, 0]), np.rint(c[:, 1]), np.rint(c[:, 2]), mat)


def stitch(g, p, q, up=7, r=1.6, dive=4):
    """One sewing stitch: out of the ground at p, over, and back in at q."""
    m = [(a + b) / 2 for a, b in zip(p, q)]; pts = [(p[0], p[1] - dive, p[2])]
    for t in np.linspace(0, 1, 9): pts.append((p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t + up * math.sin(math.pi * t), p[2] + (q[2] - p[2]) * t))
    rope(g, pts + [(q[0], q[1] - dive, q[2])], r)


def canyon(g, G, cx, z0, z1, w=4, depth=14, seed=0, wild=1.6, lifts=()):
    """The Crack itself, running along z. lifts: where a down that points up brings people out again. It needs free sky above."""
    off = lambda Z: np.rint(wild * g.noise(np.zeros_like(Z), Z, 9, seed) * 1.2); hw = lambda Z: w + np.rint(wild * g.noise(np.zeros_like(Z) + 40, Z, 6, seed)); d = lambda X, Z: abs(X - cx - off(Z)) - hw(Z); x0, x1 = cx - w - 9, cx + w + 9; b = G - depth
    g.where(x0, b - 3, z0, x1, G, z1, lambda X, Y, Z: d(X, Z) - (G - Y) * .06 <= 2.5, mix(('moon_core', 5), ('crack_stone', 2)))
    g.where(x0, b, z0, x1, G + 1, z1, lambda X, Y, Z: d(X, Z) + (G - Y) * .1 <= 0, 'air'); g.where(x0, b - 1, z0, x1, b - 1, z1, lambda X, Y, Z: d(X, Z) + depth * .1 <= 2, 'crack')
    g.where(x0, b, z0, x1, G - 1, z1, lambda X, Y, Z: (d(X, Z) + (G - Y) * .1 > 0) & (d(X, Z) + (G - Y) * .1 <= 1.6) & (np.sin(Z * .9 + Y * .55 + seed) + np.sin(Z * .37 - Y * .8) > 1.05), 'crack')
    for z in lifts: g.set(cx + int(off(np.array([float(z)]))[0]), b - 1, z, 'down_up')


def guard(g, G, m, x0, z0, x1, z1, least=5):
    """A wall on the last cell before every drop at street level."""
    air = g.a == g.id('air'); free = air | (g.a == 0)
    def wider(m): o = m.copy(); o[1:] |= m[:-1]; o[:-1] |= m[1:]; o[:, 1:] |= m[:, :-1]; o[:, :-1] |= m[:, 1:]; return o
    void = air[:, G] & wider(air[:, G - least + 1:G + 1].all(1))  # with the one low step that a drop often begins with
    k = wider(void) & ~free[:, G] & free[:, G + 1] & free[:, G + 2]
    X, Z = np.nonzero(k); i = (X >= x0) & (X <= x1) & (Z >= z0) & (Z <= z1); g.put(X[i], np.full(i.sum(), G + 1), Z[i], m)


def drawer_roof(g, x0, y, z0, x1, z1, m='district_roof'): g.hip(x0, y, z0, x1, z1, m, pitch=.75)


def hill(g, G, cx, cz, r, h, top='sewn_turf', soil='sewn_soil', seed=0, ry=None):
    """A round hill with a rough outline."""
    ry = ry or r; e = lambda X, Z: np.hypot((X - cx) / r, (Z - cz) / ry) + .16 * g.noise(X, Z, 7, seed); H = lambda X, Z: np.rint(G + h * np.clip(1 - e(X, Z) ** 2, 0, 1) + 1.2 * g.noise(X, Z, 9, seed + 3) * np.clip(1 - e(X, Z), 0, 1) * 2)
    b = (cx - r * 1.2, 0, cz - ry * 1.2, cx + r * 1.2, 0, cz + ry * 1.2); g.where(b[0], G, b[2], b[3], G + h + 3, b[5], lambda X, Y, Z: (e(X, Z) < 1) & (Y < H(X, Z)), soil); g.where(b[0], G, b[2], b[3], G + h + 3, b[5], lambda X, Y, Z: (e(X, Z) < 1) & (Y == H(X, Z)), top)
    return lambda x, z: int(H(np.array(float(x)), np.array(float(z))))


def link(g, c, u, v, n, L=9, W=5, t=1.6, m=None):
    """One link of the great chain around c. u: along the chain, v: across, n: out of its face."""
    u, v, n = (np.array(a, float) / np.linalg.norm(a) for a in (u, v, n)); k = L + 3; lo = [math.floor(a - k) for a in c]; hi = [math.ceil(a + k) for a in c]
    def test(X, Y, Z):
        d = [X - c[0], Y - c[1], Z - c[2]]; a, b, e = (sum(d[i] * w[i] for i in range(3)) for w in (u, v, n)); q = np.maximum(abs(a) - (L - W), 0); return (abs(np.hypot(q, b) - W) <= t) & (abs(e) <= t)
    g.where(*lo, *hi, test, m or mix(('staple_dark', 3), (IRON, 3), ('staple_bright', 1)))


# --- the hero ---------------------------------------------------------------------------------------------------------
def weighing_hall(g, G):
    X0, X1, Z0, Z1, cx, cz = 37, 113, 12, 60, 75, 36
    e = lambda Y, Z: np.hypot((Z - cz) / 24.5, np.maximum(0, Y - G - 16) / 19.5)
    g.where(X0, G + 1, Z0, X1, G + 36, Z1, lambda X, Y, Z: e(Y, Z) <= 1, 'air')
    g.floor(X0, G, Z0, X1, Z1, 'dust_brick', border='brass', checker='calcite')
    skin = lambda Y, Z: (e(Y, Z) <= 1) & (e(Y, Z) > .945)
    g.where(X0, G + 1, Z0, X1, G + 36, Z1, lambda X, Y, Z: skin(Y, Z), 'hall_glass')
    g.where(X0, G + 1, Z0, X1, G + 36, Z1, lambda X, Y, Z: ((X == X0) | (X == X1)) & (e(Y, Z) <= 1), 'hall_glass')
    g.where(X0, G + 1, Z0, X1, G + 36, Z1, lambda X, Y, Z: ((X == X0) | (X == X1)) & (e(Y, Z) <= 1) & (((Z - cz) % 8 == 0) | ((Y - G) % 8 == 0)), IRON)
    g.where(X0, G + 1, Z0, X1, G + 36, Z1, lambda X, Y, Z: skin(Y, Z) & (((Y - G) % 8 == 0) | (Y - G < 3)), 'brass')
    for x in range(X0, X1 + 1, 4 + 4):  # ribs stand proud of the glass
        for x_ in (x, x + 1): g.where(x_, G + 1, Z0 - 2, x_, G + 38, Z1 + 2, lambda X, Y, Z: (np.hypot((Z - cz) / 26, np.maximum(0, Y - G - 16) / 21) <= 1) & (e(Y, Z) > .945), IRON) if x_ <= X1 else None
    g.box(X0, G + 36, cz, X1, G + 37, cz, 'brass')
    for x in range(X0 + 4, X1, 8):  # one lamp in every field of glass
        for a in range(-72, 73, 24): q = math.radians(a); g.set(x, round(G + 16 + 19 * math.cos(q)), round(cz + 24 * math.sin(q)), 'moon_lamp')
        for z in (Z0, Z1): g.set(x, G + 8, z, 'moon_lamp')
    # the last piece of the old moon, and the two pans in the floor
    g.disc(cx, G, cz, 20, 'moon_core'); g.ring(cx, G, cz, 21, 'brass', 1); g.ring(cx, G, cz, 14, 'moon_lamp', 1); g.ring(cx, G, cz, 13, 'moon_core', 1)
    for x in (54, 96): g.disc(x, G, cz, 9, 'office_tile'); g.ring(x, G, cz, 9, 'brass', 2); g.ring(x, G, cz, 5, 'brass', 1)
    g.box(53, G, 35, 55, G, 37, 'scale_five'); g.box(74, G, 45, 76, G, 47, 'scale_true')
    # the column carries the beam above the roof
    g.cyl(cx, G + 1, cz, 2, 56, 'brass'); g.cyl(cx, G + 1, cz, 4, 2, 'dust_brick'); g.ring(cx, G + 12, cz, 3, IRON, 1); g.ring(cx, G + 26, cz, 3, IRON, 1); g.cyl(cx, G + 37, cz, 4, 3, IRON)
    g.cone(cx, G + 40, cz, 4, 8, 'brass', r2=2)
    beam = lambda x: G + 57 - round((x - cx) * .05)
    for x in range(16, 135):
        b = beam(x); t = 2 if abs(x - cx) < 20 else 1
        g.box(x, b - t, cz - 1, x, b + (1 if abs(x - cx) < 20 else 0), cz + 1, 'brass')
        if abs(x - cx) < 34 and x % 3 == 0: g.set(x, b + 2 + (34 - abs(x - cx)) // 6, cz, 'brass'); g.line((x, b + 1, cz), (x, b + 1 + (34 - abs(x - cx)) // 6, cz), 'iron_bars')
    g.sphere(cx, G + 65, cz, 4, 'moon_lamp', squash=1); g.ring(cx, G + 65, cz, 5, 'brass', 1, axis='z'); g.ring(cx, G + 65, cz, 5, 'brass', 1, axis='x')
    for px, py in ((18, G + 27), (132, G + 12)):
        g.disc(px, py, cz, 12, 'brass'); g.ring(px, py + 1, cz, 12, 'brass', 1); g.disc(px, py - 1, cz, 9, IRON); g.disc(px, py - 2, cz, 4, 'brass')
        for a in range(4): q = math.pi / 4 + a * math.pi / 2; g.line((px, beam(px) - 2, cz), (px + math.cos(q) * 11.4, py + 1, cz + math.sin(q) * 11.4), 'iron_block' if a % 2 else IRON)
    # what is weighed: one square of somebody's country against a pile of brass
    y = G + 32; country(g, 11, y, 29, 25, 43, h=4); g.box(17, y, 30, 18, y, 42, 'dirt_path')
    g.hollow(12, y, 31, 16, y + 4, 36, 'birch_planks', floor='birch_planks'); g.gable(12, y + 5, 31, 16, 36, 'birch_planks', along='z', wall='birch_planks'); g.door(16, y + 1, 33, 'birch', 'east'); g.set(12, y + 2, 33, 'glass'); g.set(14, y + 1, 32, 'lantern'); g.bed(13, y + 1, 32, 'south', 'white', 'birch', side=False)
    g.tree(22, y + 1, 33, 'birch', 7); g.tree(21, y + 1, 40, 'birch', 6); g.garden(12, y, 38, 15, 42, soil='grass_block', plants=('poppy', 'short_grass')); g.mark('chest:vault', 23, y + 1, 41); g.set(24, y + 1, 30, 'hay_block')
    for a in range(4): q = a * math.pi / 2; g.line((18 + math.cos(q) * 6, G + 27, cz + math.sin(q) * 6), (18 + math.cos(q) * 6, y - 4, cz + math.sin(q) * 6), IRON)
    g.box(18, G + 1, 49, 18, G + 27, 49, 'girder'); g.ladder(18, G + 1, 50, 27, 'south'); g.box(18, G + 28, 47, 18, G + 28, 48, 'air'); g.stairs(18, G + 28, 46, 4, 'brass', 'north', w=1, fill=True)
    for x, z, r, h in ((132, 36, 5, 9), (126, 30, 3, 5), (138, 41, 3, 6), (126, 42, 2, 4)):
        g.cyl(x, G + 13, z, r, h, 'brass'); g.cyl(x, G + 13 + h, z, max(1, r - 2), 2, IRON); g.sphere(x, G + 16 + h, z, max(1, r - 2), 'brass')
    # furniture: a wall of drawers, the desk, the book, the five cords
    rnd = g.rng.random
    for x in range(41, 110):
        if x % 8 == 5: continue
        for j in range(1, 11): g.set(x, G + j, 14, 'air' if rnd() < .05 else 'filing_drawer'); g.set(x, G + j, 13, IRON)
        g.set(x, G + 11, 14, 'brass_slab[type=bottom]')
        if rnd() < .12: g.set(x, G + 1 + int(rnd() * 8), 15, 'filing_drawer')
    for i, x in enumerate((51, 63, 75, 87, 99)): g.box(x, G + 2, 19, x, G + 33 if abs(cz - 19) < 18 else G + 28, 19, 'district_cord'); g.where(x, G + 20, 19, x, G + 36, 19, lambda X, Y, Z: e(Y, Z) > .945, 'brass')
    g.box(73, G + 1, 25, 77, G + 1, 26, 'dust_brick'); g.set(75, G + 2, 26, 'hall_glass'); g.set(74, G + 2, 26, 'lectern[facing=south]'); g.set(76, G + 2, 26, 'moon_lamp'); g.mark('point:weigh_book', 75, G + 1, 28)
    g.box(86, G + 1, 26, 90, G + 1, 26, 'spruce_planks'); g.set(87, G + 2, 26, 'lantern'); g.set(89, G + 2, 26, 'potted_fern'); g.mark('point:hale_chair', 88, G + 1, 24)
    g.mark('boss:hale', 75, G + 1, 22); g.mark('rematch:hale', 104, G + 1, 52); g.mark('point:hall_floor', 75, G + 1, 52); g.mark('point:pans', 75, G + 1, 49); g.mark('sign:Heavy on this pan: extend the loans', 54, G + 1, 47); g.mark('sign:Exactly true, here: ask the lenders', 72, G + 1, 50); g.mark('sign:Pull all five: return everything', 81, G + 1, 21)
    for x in (43, 107):
        for z in (22, 50): post_lamp(g, x, G + 1, z, 5)
    # porch
    g.box(68, G + 1, 60, 82, G + 13, 62, 'dust_brick'); g.gable(68, G + 14, 60, 82, 62, 'brass', along='x', wall='dust_brick', pitch=1)
    g.arch(75, G + 1, 62, 7, 10, 'brass', 'south', deep=3); g.arch(75, G + 1, 61, 7, 10, None, 'south', deep=1, fill='hall_shutter'); g.box(74, G + 12, 63, 76, G + 12, 63, 'calcite')


def pask(g, G):
    """The statue sinks. Underground is the part nobody has read for a while."""
    s = mix(('calcite', 5), ('smooth_quartz', 2), ('dust_brick', 1)); x, z = 75, 87
    g.hollow(65, G - 16, 77, 85, G - 1, 97, 'moon_core', floor='dust_brick', roof='moon_core'); g.cyl(x, G, z, 11, 1, 'office_tile'); g.ring(x, G, z, 11, 'brass', 1); g.ring(x, G, z, 6, 'dust_brick', 1)
    for a in (71, 76): g.box(a, G - 15, 86, a + 3, G - 6, 88, s); g.box(a, G - 15, 84, a + 3, G - 14, 88, s)
    g.box(71, G - 5, 85, 79, G + 5, 89, s); g.box(71, G - 5, 84, 79, G - 5, 90, 'brass'); g.box(69, G - 2, 85, 70, G + 5, 88, s); g.box(80, G + 1, 80, 81, G + 5, 88, s); g.box(80, G - 1, 80, 81, G + 11, 81, 'brass')
    g.box(73, G + 6, 85, 77, G + 11, 89, s); g.box(74, G + 8, 84, 74, G + 8, 84, 'black_concrete'); g.box(76, G + 8, 84, 76, G + 8, 84, 'black_concrete'); g.box(70, G + 12, 82, 80, G + 12, 92, s); g.box(72, G + 13, 84, 78, G + 16, 90, s); g.box(72, G + 13, 84, 78, G + 13, 90, 'brass')
    g.ladder(75, G - 15, 96, 16, 'north'); g.set(75, G + 1, 97, 'brass_wall'); g.set(74, G + 1, 96, 'brass_slab[type=bottom]'); g.set(76, G + 1, 96, 'brass_slab[type=bottom]')
    g.mark('point:pask_foot', 73, G - 15, 82); g.mark('sign:Lender not at home. E. P.', 74, G - 15, 83); g.mark('chest:office', 67, G - 15, 95); g.mark('item:loan_slips', 83, G - 15, 79)
    for a in (67, 83): g.set(a, G - 15, 81, 'candle[candles=3,lit=true]'); g.set(a, G - 12, 78, 'moon_lamp'); g.set(a, G - 12, 96, 'moon_lamp')
    for a in range(5): g.set(66 + a * 4, G - 15, 78, 'dust_brick_wall')


def flip_x(o):
    """The same grid seen in a mirror, marks and all."""
    q = Grid(o.size, seed=o.seed); q.a = o.a[::-1].copy(); q.base = [o.size[0] - 1 - o.base[0], *o.base[1:]]; q._names(o, [o._turned(s, 0, 'x') for s in o.names]); q.marks = [{**m, 'p': [o.size[0] - 1 - m['p'][0], *m['p'][1:]]} for m in o.marks]; return q


def turned_over(o):
    """The same grid hanging from a ceiling. What cannot hang is left out."""
    def t(s):
        id, _, st = s.partition('[')
        if id.endswith(('_door', 'carpet', 'torch', '_bed', 'rail', 'pressure_plate', 'candle')) or id.startswith('potted') or id in ('short_grass', 'fern', 'poppy', 'cornflower', 'heather', 'campfire', 'dust_potato_plant'): return 'air'
        if id in ('lantern', 'soul_lantern'): return id if 'hanging=true' in st else id + '[hanging=true]'
        for x, y in (('type=bottom', 'type=top'), ('half=bottom', 'half=top')): st = st.replace(x, '#').replace(y, x).replace('#', y)
        return id + ('[' + st if st else '[half=top]' if id.endswith('_stairs') else '')
    q = Grid(o.size, seed=o.seed); q.a = o.a[:, ::-1].copy(); q.base = [o.base[0], o.size[1] - 1 - o.base[1], o.base[2]]; q._names(o, [t(s) if not s.endswith('_stairs]') and '_stairs[' not in s or 'half=' in s else t(s[:-1] + ',half=bottom]') for s in o.names]); q.marks = [{**m, 'p': [m['p'][0], o.size[1] - 1 - m['p'][1], m['p'][2]]} for m in o.marks]; return q


def slab_of(o, z0, z1):
    """The slice of a grid between two z."""
    q = Grid((o.size[0], o.size[1], z1 - z0 + 1), seed=o.seed); q.a = o.a[:, :, z0:z1 + 1].copy(); q.names, q.lines, q.index = list(o.names), list(o.lines), dict(o.index); q.base = [0, o.base[1], 0]; q.marks = [{**m, 'p': [m['p'][0], m['p'][1], m['p'][2] - z0]} for m in o.marks if z0 <= m['p'][2] <= z1]; return q


def old_town(g):
    """The streets between the statue and the quay."""
    G = 22
    g.floor(5, G, 61, 144, 116, mix(('dust_brick', 7), ('smooth_stone', 2), ('moon_dust', 2)))
    g.box(66, G, 61, 84, G, 116, 'office_tile'); g.box(69, G, 61, 69, G, 116, 'dust_brick'); g.box(81, G, 61, 81, G, 116, 'dust_brick')
    g.box(16, G, 82, 134, G, 90, 'office_tile'); g.box(16, G, 83, 134, G, 83, 'dust_brick'); g.box(16, G, 89, 134, G, 89, 'dust_brick')
    pask(g, G)
    for z in (66, 74, 100, 108): post_lamp(g, 68, G + 1, z); post_lamp(g, 82, G + 1, z)
    for x in (24, 40, 110, 126): post_lamp(g, x, G + 1, 81); post_lamp(g, x, G + 1, 91)
    for x, z in ((66, 93), (30, 95), (120, 78), (90, 63)): speaker(g, x, G + 1, z)
    for x, z in ((63, 80), (87, 80), (63, 97), (87, 96), (102, 86), (36, 86)): mast(g, x, G + 1, z)
    # Office of Returns: upstairs, no stairs
    f = cabinet(g, 52, 100, 66, 114, G, 2, 'east', fh=4); g.box(53, G + 1, 101, 53, G + 8, 101, 'air'); g.set(53, G + 4, 101, 'spruce_planks'); g.fill([f(i, 4 + j, 0) for i in (-1, 0, 1) for j in (1, 2)], 'air'); g.set(*f(0, 5, 0), 'spruce_slab[type=bottom]')
    g.set(*f(0, 1, 3), 'spruce_slab[type=top]'); g.set(*f(1, 1, 3), 'spruce_slab[type=top]'); g.set(*f(-2, 1, 3), 'anchor_post'); g.set(*f(2, 1, 3), 'loudspeaker'); g.mark('point:returns_bench', 70, G + 1, 107); g.mark('point:returns_post', *f(-2, 2, 3)); g.mark('sign:Returns: one floor up', 67, G + 1, 104)
    for a, b in ((55, 102), (55, 112), (60, 112)): g.shelf(a, G + 1, b, 3, 2, 'east' if a == 55 and b == 102 else 'south', 'filing_drawer'); g.crates(63, G + 1, 102, 3)
    y = G + 5; g.mark('npc:ines', 65, y, 107); g.mark('point:returns_office', 61, y, 107); g.set(58, y, 104, 'garden_gate'); g.mark('point:returns_gate', 58, y + 1, 104); g.mark('point:returns_desk', 59, y + 1, 109); g.set(57, y, 109, 'spruce_planks'); g.set(58, y, 109, 'spruce_planks'); g.set(58, y + 1, 109, 'lantern'); g.set(59, y, 109, 'anchor_post'); g.chair(57, y, 111, 'north', 'spruce'); g.rug(56, y, 105, 63, 108, 'yellow', 'white'); g.shelf(60, y, 113, 5, 3, 'north', 'filing_drawer'); g.shelf(56, y, 101, 5, 3, 'south', 'bookshelf'); g.mark('sign:Not stairs. A filing ladder. See form 12', 50, G + 1, 108); g.mark('chest:office', 54, y, 113)
    g.ladder(51, G + 1, 107, 4, 'west'); g.box(52, y, 107, 52, y + 1, 107, 'air'); g.set(51, G + 4, 107, 'ladder[facing=west]')

    # the Level Cup
    cabinet(g, 46, 63, 66, 77, G, 2, 'east', out=(1,)); y = G + 1; g.box(50, y, 66, 50, y, 74, 'spruce_planks'); g.set(50, y + 1, 68, 'lantern'); g.set(50, y + 1, 72, 'potted_red_tulip'); g.shelf(47, y, 70, 7, 3, 'east', mix(('bookshelf', 1), ('barrel[facing=east]', 2))); g.mark('npc:wick', 48, y, 70)
    for a, b in ((55, 66), (60, 66), (55, 73), (60, 73)): g.table(a, y, b, 2, 1, 'spruce')
    g.stove(63, y, 64, 'south', 'dust_brick', 4); g.mark('npc:fen', 57, y, 70); home(g, 53, 64, 65, 76, G + 6, 'orange', 2); g.mark('chest:home', 48, G + 6, 75); g.mark('item:loan_slips', 64, G + 6, 70)

    # the Registry, with the machine that prints
    cabinet(g, 84, 98, 108, 116, G, 3, 'west', out=(1, 2)); y = G + 1; g.box(90, y, 101, 90, y, 113, 'spruce_planks'); g.box(90, y, 106, 90, y, 108, 'air'); g.set(90, y + 1, 102, 'moon_lamp'); g.set(90, y + 1, 111, 'moon_lamp'); g.mark('npc:registrar', 95, y, 107); g.rug(86, y, 105, 94, 109, 'yellow', 'gray')
    g.box(98, y, 101, 102, y + 2, 104, IRON); g.box(99, y + 3, 102, 101, y + 3, 103, 'girder'); g.box(98, y + 1, 105, 102, y + 1, 105, 'brass'); g.set(100, y, 106, 'calcite'); g.set(100, y, 105, 'dispenser[facing=south]'); g.mark('item:next_slip', 100, y, 107); g.mark('point:printer', 99, y, 108); g.set(97, y + 3, 102, 'loudspeaker')
    g.box(100, y, 110, 107, y + 3, 110, 'filing_drawer'); g.door(103, y, 110, 'iron', 'north'); g.set(104, y, 113, 'spruce_planks'); g.set(105, y, 113, 'spruce_planks'); g.set(105, y + 1, 113, 'lantern'); g.bed(101, y, 112, 'south', 'gray', side=False); g.mark('point:hale_private', 103, y, 112)
    for k, c in ((1, 'gray'), (2, 'yellow')): home(g, 86, 100, 107, 115, G + 1 + 5 * k, c, 3); g.shelf(96, G + 1 + 5 * k, 99, 9, 3, 'south', 'filing_drawer')
    g.mark('chest:office', 106, G + 11, 107); g.mark('item:loan_slips', 88, G + 6, 113)

    # the filing tower: seven drawers, and people in them
    cabinet(g, 84, 63, 98, 77, G, 6, 'west', out=(1, 3, 5))
    for k, c in enumerate(('red', 'blue', 'green', 'pink', 'brown', 'cyan')): home(g, 86, 65, 97, 76, G + 1 + 5 * k, c, 1 + k % 2)
    g.mark('point:tower_flat', 90, G + 6, 74); g.mark('point:tower_flat_bed', 94, G + 6, 74); g.mark('point:hale_window', 87, G + 16, 70); g.mark('chest:home', 96, G + 26, 74); g.mark('item:loan_slips', 88, G + 21, 73)

    # homes along the cross street
    for i, (x0, z0, x1, z1, k, d) in enumerate(((18, 62, 32, 76, 3, 'south'), (18, 94, 32, 108, 2, 'north'), (106, 63, 118, 76, 4, 'south'), (46, 93, 50, 97, 1, 'east'), (112, 93, 124, 104, 2, 'north'), (36, 94, 48, 106, 3, 'north'))):
        if x1 - x0 < 8: continue
        cabinet(g, x0, z0, x1, z1, G, k, d, out=(1,) if k > 1 else ())
        for n in range(k): home(g, x0 + 2, z0 + 1, x1 - 1, z1 - 1, G + 1 + 5 * n, ('lime', 'orange', 'light_blue', 'purple')[(i + n) % 4], 1 + (i + n) % 2)
        g.mark('chest:home', x0 + 3, G + 1 + 5 * (k - 1), z1 - 2)

    for z in (65, 75, 103, 112): garland(g, 67, 83, G + 9, z)
    g.mark('npc:crane', 82, G + 1, 94)
    for x in range(70, 82, 3): g.box(x, G + 12, 70, x, G + 13, 70, 'gray_wool')
    g.line((67, G + 14, 70), (83, G + 14, 70), 'chain')


def great_staple(g, G, cx, cz, half=84, H=138, R=20, A=9, B_=8):
    """Staple Nought. A bent bar of iron: two legs, two round shoulders and a crown. Hollow: west leg a shaft that falls upward, east leg a stair, crown a gallery."""
    yc = G + H; S = half - R; sg = lambda X: np.where(X < cx, -1, 1); leg = lambda X, Y: abs(X - cx) - half
    def bar(X, Y):
        """(distance from the middle of the bar in its own plane, length along it)"""
        dx, dy = abs(X - cx) - S, Y - (yc - R); c = (dx > 0) & (dy > 0); a = np.where(dy <= 0, abs(X - cx) - half, np.where(dx <= 0, Y - yc, np.hypot(np.maximum(dx, 0), np.maximum(dy, 0)) - R)); u = np.where(dy <= 0, Y - G, np.where(dx <= 0, H - R + R * 1.571 + (S - abs(X - cx)), H - R + R * np.arctan2(np.maximum(dy, 0), np.maximum(dx, 1e-6)))); return a, u
    box = (cx - half - A - 5, G - 24, cz - B_ - 5, cx + half + A + 5, yc + A + 4, cz + B_ + 5); ok = lambda X, Y: (Y <= G + H + A + 4) & ((abs(X - cx) > S - 1) | (Y > yc - A - 5))
    def part(test, m): g.where(*box, lambda X, Y, Z: test(*bar(X, Y), abs(Z - cz), X, Y, Z) & ok(X, Y), m)
    iron = ramp(G, G + H, mix(('staple_dark', 4), ('staple_rust', 3)), mix(('staple_dark', 4), (IRON, 3), ('staple_rust', 1)), IRON, IRON, mix((IRON, 5), ('staple_bright', 1)), mix((IRON, 2), ('staple_bright', 2)))
    part(lambda a, u, b, X, Y, Z: (abs(a) <= A) & (b <= B_) & (abs(a) + b <= A + B_ - 3), iron)
    # panels sink in between the ribs, ribs stand proud, corners carry a bright edge
    part(lambda a, u, b, X, Y, Z: (abs(a) <= A - 4) & (b == B_) & (u % 14 > 3), 'air'); part(lambda a, u, b, X, Y, Z: (abs(a) == A) & (b <= B_ - 4) & (u % 14 > 3), 'air')
    part(lambda a, u, b, X, Y, Z: (abs(a) <= A - 4) & (b == B_ - 1) & (u % 14 > 3), mix(('staple_dark', 3), (IRON, 1))); part(lambda a, u, b, X, Y, Z: (abs(a) == A - 1) & (b <= B_ - 4) & (u % 14 > 3), mix(('staple_dark', 3), (IRON, 1)))
    part(lambda a, u, b, X, Y, Z: (abs(a) <= A + 1) & (b <= B_ + 1) & (abs(a) + b <= A + B_ - 2) & ((abs(a) > A - 1) | (b > B_ - 1)) & (u % 28 < 3), 'staple_bright')
    part(lambda a, u, b, X, Y, Z: (abs(a) <= 1) & (b == B_ - 1) & (u % 14 > 6) & (u % 14 < 12) & (u > 8), 'lit_window'); part(lambda a, u, b, X, Y, Z: (abs(abs(a) - 3) <= .5) & (b == B_ - 1) & (u % 14 == 9), 'moon_lamp')
    part(lambda a, u, b, X, Y, Z: (abs(a) <= A - 3) & (b <= B_ - 3), 'air')
    for s in (-1, 1):  # shoes: the iron goes into the moon, and the moon has not forgiven it
        x = cx + s * half
        for k in range(7): g.box(x - A - 7 + k, G + 1 + k, cz - B_ - 7 + k, x + A + 7 - k, G + 1 + k, cz + B_ + 7 - k, 'staple_rust' if k % 3 == 1 else 'staple_dark')
        g.box(x - 6, G + 1, cz - 5, x + 6, G + 8, cz + 5, 'air'); g.box(x - 6, G, cz - 5, x + 6, G, cz + 5, 'staple_dark')
        for a in range(0, 360, 24):
            q = math.radians(a + 7); r0, r1 = 15, 24 + (a * 7) % 13; p = [(x + math.cos(q + .12 * math.sin(t)) * (r0 + (r1 - r0) * t / 6), G, cz + math.sin(q + .12 * math.sin(t * 1.7)) * (r0 + (r1 - r0) * t / 6)) for t in range(7)]
            for i, (u, v) in enumerate(zip(p, p[1:])): g.line(u, v, 'crack' if i < 4 else 'crack_stone')
        for dx in (-13, 13):
            for dz in (-12, 12): g.cyl(x + dx, G + 1, cz + dz, 2, 3, 'staple_rust'); g.cyl(x + dx, G + 4, cz + dz, 1, 1, 'staple_bright'); g.set(x + dx, G + 5, cz + dz, 'moon_lamp')
    # up the outside of the west leg and over the shoulder: a wall for walking
    road = lambda w: lambda a, u, b, X, Y, Z: (X < cx - S) & (Y > G + 5) & (a > A - 2) & (a <= A + 1) & (b <= w)
    part(road(2), 'brass'); part(road(1), 'down_side'); g.mark('sign:Walk up. It is level if you believe it', cx - half - A - 9, G + 1, cz + 3)
    return yc


def staple_inside(g, G, cx, cz, half, yc):
    """What people have moved into it over 139 years."""
    lo = yc - 6; W, E = cx - half, cx + half; n = yc - G
    # west: the lift. Step in and fall up
    g.box(W + 7, G + 1, cz - 1, W + 17, G + 4, cz + 1, 'air'); g.arch(W + 13, G + 1, cz, 3, 5, 'brass', 'east', deep=3); g.box(W + 7, G, cz - 1, W + 17, G, cz + 1, 'office_tile')
    g.box(W - 1, G, cz - 1, W + 1, G, cz + 1, 'down_far'); g.ring(W, G, cz, 3, 'brass', 1); g.mark('sign:Up. Mind the top. Sneak to come down', W + 5, G + 1, cz + 2); g.mark('point:staple_lift', W + 4, G + 1, cz)
    for y in range(G + 12, lo - 4, 14): g.ring(W, y, cz, 5, 'brass', 1); g.set(W + 5, y + 1, cz, 'moon_lamp'); g.set(W - 5, y + 1, cz, 'moon_lamp')
    # east: the stair round the wall, with a room at every turn
    g.box(E - 17, G + 1, cz - 1, E - 7, G + 4, cz + 1, 'air'); g.arch(E - 13, G + 1, cz, 3, 5, 'brass', 'west', deep=3); g.box(E - 17, G, cz - 1, E - 7, G, cz + 1, 'office_tile')
    ring = [(x, -5) for x in range(-6, 6)] + [(6, z) for z in range(-5, 5)] + [(x, 5) for x in range(6, -6, -1)] + [(-6, z) for z in range(5, -5, -1)]; face = lambda i: 'east' if i < 12 else 'south' if i < 22 else 'west' if i < 34 else 'north'; N = len(ring); y, i, floors = G + 1, 6, []
    P = yc - 26  # above this the leg bends, and the stair gives way to rungs
    for i in range(N):
        yy, k = G + 1, i
        while yy <= P: yy += 0 if k % N in (0, 12, 22, 34) else 1; k += 1
        if (k - 1) % N == 37: break
    while y <= P:
        a, b = ring[i % N]; f = face(i % N); ax, az = (0, 1) if f in ('east', 'west') else (1, 0); sg = -1 if (f in ('west',) or f == 'south') else 1; corner = i % N in (0, 12, 22, 34)
        for w in (0, 1):
            X, Z = E + a + ax * w * sg, cz + b + az * w * sg
            g.set(X, y - (1 if corner else 0), Z, IRON if corner else f'staple_iron_plate_stairs[facing={f}]'); g.soft(X, y - 1, Z, 'staple_dark') if not corner else None
        if i % N == 34: floors.append(y - 1)
        y += 0 if corner else 1; i += 1
    for k, fy in enumerate(floors):
        if fy > P - 6: continue
        g.box(E - 4, fy, cz - 3, E + 4, fy, cz + 3, 'spruce_planks'); g.box(E - 5, fy, cz - 1, E - 4, fy, cz + 1, 'spruce_planks'); g.railing([(E + 4, fy + 1, cz - 3), (E + 4, fy + 1, cz + 3)], 'iron_bars'); g.set(E, fy + 5, cz, 'moon_lamp'); g.box(E, fy + 6, cz, E, fy + 7, cz, 'chain')
        if k % 3 == 0: g.table(E, fy + 1, cz, 2, 1, 'spruce'); g.stove(E + 2, fy + 1, cz - 2, 'south', 'bricks', 3); g.barrels(E + 2, fy + 1, cz + 2, 2); g.mark('chest:engine', E - 2, fy + 1, cz + 2)
        elif k % 3 == 1: g.bed(E + 2, fy + 1, cz - 2, 'south', 'yellow', 'spruce', side=False); g.bed(E, fy + 1, cz - 2, 'south', 'gray', 'spruce', side=False); g.shelf(E + 1, fy + 1, cz + 3, 5, 2, 'north', 'filing_drawer'); g.mark('chest:home', E - 2, fy + 1, cz + 2)
        else: g.crates(E, fy + 1, cz, 5); g.set(E + 3, fy + 1, cz - 2, 'anvil'); g.box(E + 3, fy + 1, cz + 1, E + 3, fy + 2, cz + 2, 'hawser'); g.mark('chest:engine', E - 2, fy + 1, cz - 2)
    g.box(E - 6, P, cz - 5, E + 6, P, cz + 1, 'spruce_planks'); g.railing([(E - 3, P + 1, cz + 1), (E + 6, P + 1, cz + 1)], 'iron_bars'); g.ladder(E - 3, P + 1, cz - 5, lo - P + 1, 'south'); g.crates(E + 3, P + 1, cz - 3, 4); g.set(E, P + 6, cz - 2, 'moon_lamp'); g.box(E, P + 7, cz - 2, E, P + 9, cz - 2, 'chain')
    # the crown: a gallery as long as a street, with a glass floor over the scales
    x0, x1 = cx - half + 6, cx + half - 7; g.box(x0, lo, cz - 5, x1, lo, cz + 5, mix(('spruce_planks', 5), ('dark_oak_planks', 1))); g.box(x0, lo + 1, cz - 5, x1, lo + 11, cz + 5, 'air')
    g.box(E - 7, lo, cz - 5, E - 4, lo, cz + 5, 'spruce_planks'); g.box(E - 7, lo + 1, cz - 5, E - 3, lo + 3, cz + 5, 'air'); g.railing([(E - 4, lo + 1, cz - 3), (E - 4, lo + 1, cz + 5)], 'iron_bars'); g.ladder(E - 3, P + 1, cz - 5, lo - P + 1, 'south')
    g.box(cx - 9, lo, cz - 3, cx + 9, lo, cz + 3, 'hall_glass'); g.box(cx - 9, lo - 3, cz - 3, cx + 9, lo - 1, cz + 3, 'air'); g.walls(cx - 10, lo, cz - 4, cx + 10, lo, cz + 4, 'brass')
    for x in range(x0 + 4, x1 - 2, 12):
        for z in (cz - 5, cz + 5): g.box(x, lo + 1, z, x, lo + 11, z, 'girder'); g.box(x + 1, lo + 1, z, x + 3, lo + 3 + (x * 7) % 4, z, 'filing_drawer') if abs(x - cx) > 14 else None
        g.box(x, lo + 11, cz - 5, x, lo + 11, cz + 5, 'girder'); g.set(x, lo + 9, cz, 'moon_lamp'); g.box(x, lo + 10, cz, x, lo + 10, cz, 'chain')
        for s in (-1, 1):
            for j in (3, 4, 5, 6): g.box(x + 5, lo + j, cz + s * 6, x + 8, lo + j, cz + s * 8, 'air'); g.box(x + 5, lo + j, cz + s * 6, x + 8, lo + j, cz + s * 6, 'light_gray_stained_glass')
    for s, u in ((-1, 'gray'), (1, 'yellow')): X = cx + s * 40; g.table(X, lo + 1, cz, 4, 1, 'spruce'); g.bed(X + 7, lo + 1, cz - 4, 'south', u, 'spruce', side=False); g.stove(X - 6, lo + 1, cz - 4, 'south', 'bricks', 5); g.barrels(X + 4, lo + 1, cz + 3, 4); g.rug(X - 3, lo + 1, cz - 2, X + 6, cz + 2, u, 'white')
    for X in (cx - 24, cx + 24): g.cyl(X, lo + 1, cz, 3, 2, 'staple_dark'); g.ring(X, lo + 4, cz, 3, 'brass', 1, axis='x'); g.cyl(X, lo + 3, cz, 1, 5, IRON)
    g.box(W - 1, lo + 1, cz - 2, W + 8, lo + 4, cz + 2, 'air'); g.box(W + 2, lo, cz - 2, W + 6, lo, cz + 2, 'spruce_planks')
    g.mark('chest:vault', cx - 58, lo + 1, cz + 3); g.mark('point:long_drawer', cx, lo + 1, cz); g.mark('item:loan_slips', cx + 52, lo + 1, cz - 3)
    # up through the roof to the deck
    top = yc + 9; g.stairs(cx + 12, lo + 1, cz + 3, top - lo + 1, IRON, 'east', 3, rail='iron_bars'); g.box(cx + 22, top - 3, cz + 2, cx + 29, top + 3, cz + 4, 'air')
    for k in range(top - lo + 1): g.box(cx + 12 + k, lo + 1 + k + 1, cz + 2, cx + 12 + k, lo + 1 + k + 3, cz + 4, 'air')
    g.box(cx - 60, top, cz - 5, cx + 60, top, cz + 5, mix((IRON, 4), ('staple_bright', 2))); g.box(cx + 21, top, cz + 2, cx + 27, top, cz + 4, 'air')
    for k in range(top - lo + 1): g.set(cx + 12 + k, lo + 1 + k, cz + 3, 'staple_iron_plate_stairs[facing=east]'); g.set(cx + 12 + k, lo + 1 + k, cz + 2, 'staple_iron_plate_stairs[facing=east]'); g.set(cx + 12 + k, lo + 1 + k, cz + 4, 'staple_iron_plate_stairs[facing=east]')
    for z in (cz - 6, cz + 6): g.box(cx - 60, top + 1, z, cx + 60, top + 1, z, 'iron_bars'); [post_lamp(g, x, top + 1, z, 2) for x in range(cx - 60, cx + 61, 15)]
    return lo, top


def chain_up(g, G, cx, top, cz):
    """The chain to the planet: five links that can be climbed, the rest of it hangs further up. Returns where it goes on."""
    for x in (cx - 15, cx + 15): g.box(x - 2, top + 1, cz - 3, x + 2, top + 5, cz + 3, 'staple_dark'); g.box(x - 1, top + 6, cz - 2, x + 1, top + 9, cz + 2, IRON)
    g.where(cx - 17, top + 1, cz - 3, cx + 17, top + 19, cz + 3, lambda X, Y, Z: (abs(np.hypot(X - cx, Y - top - 2) - 14) <= 2) & (abs(Z - cz) <= 2), mix(('staple_dark', 3), (IRON, 3), ('staple_bright', 1)))
    p, d = np.array([cx, top + 15., cz]), np.array([.17, .92, -.35]); goal = np.array([.5, .485, -.716]); ends = []
    for i in range(4):
        d = d / np.linalg.norm(d); c = p + d * 7.5; side = np.cross(d, [0, 1, .3]); side /= np.linalg.norm(side); nrm = np.cross(d, side)
        link(g, c, d, side if i % 2 else nrm, nrm if i % 2 else side, 10, 5, 1.7); ends.append((c, d, side, nrm)); p = p + d * 13.4; d = d * .86 + goal * .14
    return p, d, ends


@build('district_one', size=(256, 256, 270), front='north', base=(95, 40, 130))
def district_one(g):
    G, cx, cz = 40, 151, 50; rnd = g.rng.random; old = lambda: Grid((150, 96, 150), (75, 22, 75), seed=g.seed)
    # the ground: paved in the middle, fraying outward
    X, Z = np.meshgrid(np.arange(256), np.arange(270), indexing='ij'); n = np.array(g.noise(X, Z, 13, 2)); edge = np.minimum(np.minimum(X - 58, 246 - X), np.minimum(Z - 12, 250 - Z)); pave = (edge + 9 * n > 0) & ((abs(X - cx) < 82) | (Z < 78) | (Z > 128)); g.put(X[pave], np.full(pave.sum(), G), Z[pave], mix(('dust_brick', 7), ('smooth_stone', 2), ('moon_dust', 3)))
    g.box(60, G + 1, 14, 242, G + 100, 250, 'air')
    # the hall, on the last bit of the old moon
    h = old(); weighing_hall(h, 22); g.paste(slab_of(h, 0, 66), 76, G, 14)
    yc = great_staple(g, G, cx, cz); lo, top = staple_inside(g, G, cx, cz, 84, yc)
    # the scales hang from it
    for k in range(9): link(g, (cx, G + 74 + k * 6.6, cz), (0, 1, 0), (1, 0, 0) if k % 2 else (0, 0, 1), (0, 0, 1) if k % 2 else (1, 0, 0), 5, 2.6, .9, 'brass')
    p, d, ends = chain_up(g, G, cx, top, cz)
    # streets
    t = old(); old_town(t); g.paste(flip_x(slab_of(t, 61, 118)), 226, G, 135)
    canyon(g, G, cx, 0, 26, 5, 20, 1, lifts=(20,)); canyon(g, G, cx, 78, 135, 7, 22, 2, 2.4, lifts=(82, 93, 111, 130)); canyon(g, G, cx, 135, 147, 3, 16, 3, .6, lifts=(142,)); canyon(g, G, cx, 174, 192, 3, 16, 4, .6, lifts=(179,)); canyon(g, G, cx, 246, 269, 5, 20, 5, lifts=(250,))
    g.box(cx - 3, G, 27, cx + 3, G, 34, 'hall_glass'); g.box(cx - 3, G - 14, 27, cx + 3, G - 1, 34, 'air'); g.box(cx - 3, G - 15, 27, cx + 3, G - 15, 34, 'crack'); g.box(cx - 3, G, 66, cx + 3, G, 73, 'hall_glass'); g.box(cx - 3, G - 14, 66, cx + 3, G - 1, 77, 'air'); g.box(cx - 3, G - 15, 66, cx + 3, G - 15, 77, 'crack')
    for z in (88, 106, 124): g.bridge((cx - 13, G, z), (cx + 13, G, z), 'dust_brick', 5, 'brass_wall', sag=-1.6); [post_lamp(g, cx + s * 13, G + 1, z + q, 5) for s in (-1, 1) for q in (-3, 3)]
    for s in (-1, 1): g.box(cx + s * 11, G, 78, cx + s * 16, G, 134, 'office_tile'); g.box(cx + s * 17, G, 78, cx + s * 17, G, 134, 'brass')
    for z, h in ((97, 15), (115, 19)): staple(g, cx - 14, z, G, 29, h, 'x', 3, mix((IRON, 3), ('staple_rust', 1)))
    # right hand: market and a patch of somebody's orchard, sewn on
    hl = hill(g, G, 203, 104, 27, 7, seed=4)
    for x, z, k, q in ((192, 100, 'oak', 8), (205, 92, 'cherry', 8), (212, 108, 'oak', 9), (198, 116, 'birch', 9), (218, 98, 'birch', 8)): g.tree(x, hl(x, z) + 1, z, k, q)
    for _ in range(150): x, z = 178 + int(rnd() * 50), 82 + int(rnd() * 46); y = hl(x, z); y > G and g.get(x, y, z) == 'sewn_turf' and g.soft(x, y + 1, z, ('short_grass', 'fern', 'poppy', 'cornflower', 'oxeye_daisy')[int(rnd() * 5)])
    for a in range(20, 360, 34): q = math.radians(a); c, s = math.cos(q), math.sin(q); stitch(g, (203 + c * 31, G, 104 + s * 31), (203 + c * 21, G + 3, 104 + s * 21), 6, 1.3)
    y = hl(203, 104); g.chair(203, y + 1, 104, 'west', 'oak'); g.set(204, y + 1, 105, 'lantern'); g.mark('sign:One orchard. The bench was included', 202, y + 1, 106); g.mark('item:loan_slips', 206, hl(206, 102) + 1, 102)
    for i, (x, z) in enumerate(((172, 84), (172, 92), (172, 112), (172, 120))): g.market_stall(x, G + 1, z, 'west', (('yellow', 'white'), ('light_blue', 'white'), ('orange', 'white'), ('lime', 'white'))[i], 'spruce')
    # left hand: a rock arch, and the part of the city that would not fit
    ceiling_street(g, G)
    q = Grid((256, 100, 262), (0, G, 0), seed=g.seed); port(q, G, cx, old); g.paste(q, 0, G, 8)
    for x, z in ((166, 80), (166, 128), (136, 80), (136, 128), (186, 132), (206, 168), (84, 170), (226, 196), (104, 196), (196, 204)): mast(g, x, G + 1, z)
    for z in (88, 116): garland(g, 170, 178, G + 5, z)
    for a in range(0, 360, 60): q = math.radians(a + 20); post_lamp(g, round(203 + 24 * math.cos(q)), hl(203 + 24 * math.cos(q), 104 + 22 * math.sin(q)) + 1, round(104 + 22 * math.sin(q)), 3)
    for x, z in ((cx - 24, 88), (cx + 25, 128), (100, 170)): g.set(x, G + 1, z, 'copier'); g.set(x, G + 1, z + 1, 'barrel[facing=up]')
    g.mark('point:chain_end', cx, top + 20, cz); g.mark('point:crown', cx - 6, top + 1, cz); g.mark('npc:tam', cx + 6, top + 1, cz - 3); g.mark('point:drop_start', cx + 30, top + 1, cz + 8); g.mark('sign:The Long Drop. Twelve rings. Do not aim for the hall', cx + 26, top + 1, cz + 4)
    g.box(cx + 28, top, cz + 6, cx + 32, top, cz + 13, 'spruce_planks'); g.box(cx + 28, top + 1, cz + 6, cx + 32, top + 4, cz + 6, 'air'); g.set(cx + 28, top + 1, cz + 13, 'moon_lamp'); g.set(cx + 32, top + 1, cz + 13, 'moon_lamp')
    g.box(cx + 60, top + 1, cz - 5, cx + 60, top + 1, cz + 5, 'iron_bars')
    # a cabin for whoever greases the chain
    g.house(cx - 58, top, cz - 5, cx - 48, cz + 4, 4, 'light_gray_terracotta', 'stripped_spruce_log', 'district_roof', 'staple_dark', 'spruce_planks', 'east', glass='lit_window'); g.mark('chest:home', cx - 56, top + 1, cz - 3); g.chair(cx - 44, top + 1, cz + 4, 'south', 'spruce'); g.chair(cx - 42, top + 1, cz + 4, 'south', 'spruce'); g.lamp_post(cx - 40, top + 1, cz + 3)
    for i in range(1, 13):
        x, y, z = cx + 30 + round(10 * math.sin(i * .6)), top - 8 - i * 9, cz + 28 - round(10 * math.cos(i * .6)); g.ring(x, y, z, 5, 'brass', 1, axis='y'); g.mark(f'point:drop_{i}', x, y, z); [g.set(x + a, y, z + b, 'moon_lamp') for a, b in ((5, 0), (-5, 0), (0, 5), (0, -5))]
    # a rope end, just too far from the railing
    g.box(158, top + 2, 39, 158, 224, 39, 'hawser[axis=y]')
    # and two links up, where nobody is meant to go, somebody has been
    c = [int(round(v)) for v in ends[2][0]]; g.box(c[0] - 2, c[1] - 9, c[2] - 2, c[0] + 2, c[1] - 9, c[2] + 2, 'hawser'); g.mark('chest:chain_top', c[0], c[1] - 8, c[2]); g.mark('point:chain_top', c[0] + 1, c[1] - 8, c[2] + 1); g.set(c[0] - 2, c[1] - 8, c[2] - 2, 'moon_lamp')
    # the freight yard: what came with the land and fits no drawer
    for i, (x, z) in enumerate(((190, 142), (204, 150), (222, 146), (236, 160), (196, 180), (212, 190), (232, 184), (70, 144), (84, 196), (70, 184))):
        g.line((x - 9, G, z - 3), (x + 9, G, z + 4), 'crack'); staple(g, x - 4, z - 5, G, 11, 6 + i % 4 * 2, 'z', 2, ('staple_rust', IRON, 'staple_bright')[i % 3]); g.crates(x + 6, G + 1, z - 6, 7, spread=2); i % 2 and g.barrels(x - 7, G + 1, z + 6, 4); post_lamp(g, x + 9, G + 1, z + 7, 4)
    for x, z in ((214, 168), (190, 164), (240, 142)): g.cyl(x, G + 1, z, 3, 4, 'hawser'); g.cyl(x, G + 1, z, 4, 1, 'spruce_planks'); g.cyl(x, G + 5, z, 4, 1, 'spruce_planks'); g.set(x, G + 6, z, 'lantern')
    g.box(225, G + 1, 165, 231, G + 1, 171, 'sewn_turf'); g.tree(228, G + 2, 168, 'oak', 8); g.mark('sign:One oak. Return by: tomorrow, 139 years ago', 224, G + 1, 172); g.mark('item:loan_slips', 192, G + 1, 172)
    guard(g, G, 'brass_wall', 128, 0, 174, 246); guard(g, G, 'spruce_fence', 78, 200, 118, 240, 4); guard(g, G, 'spruce_fence', 184, 200, 224, 240, 4)
    fringe(g, G, 13, 6)


def port(g, G, cx, old):
    """The weighbridge stands up on its quay, so that whoever arrives sees all of it at once."""
    T = G + 18; g.box(cx - 32, G + 1, 203, cx + 32, T - 1, 236, 'moon_core'); g.floor(cx - 32, T, 203, cx + 32, 236, mix(('dust_brick', 5), ('office_tile', 2)), border='office_tile'); g.box(cx - 5, T, 203, cx + 5, T, 236, 'office_tile')
    for z in (203, 236): g.box(cx - 32, G + 1, z, cx + 32, T - 1, z, 'dust_brick')
    for x in (cx - 32, cx + 32): g.box(x, G + 1, 203, x, T - 1, 236, 'dust_brick')
    for x in range(cx - 28, cx + 30, 8):
        if abs(x - cx) > 9: g.arch(x + 2, G + 1, 203, 5, 11, 'brass', 'north', deep=3, fill='air'); g.set(x + 2, G + 6, 205, 'moon_lamp'); g.barrels(x + 2, G + 1, 205, 2)
        g.arch(x + 2, G + 1, 236, 5, 11, 'brass', 'south', deep=3, fill='air'); g.set(x + 2, G + 6, 234, 'moon_lamp')
    for z in range(207, 234, 7):
        for x, f in ((cx - 32, 'west'), (cx + 32, 'east')): g.buttress(x + (-1 if f == 'west' else 1), G + 1, z, 16, 'dust_brick', f, 2)
    g.stairs(cx, G + 1, 185, 18, 'dust_brick', 'south', 15)
    for x in (cx - 8, cx + 8):
        for k in range(18): g.box(x, G + 1, 185 + k, x, G + 2 + k, 185 + k, 'dust_brick'); g.set(x, G + 3 + k, 185 + k, 'brass_slab[type=bottom]')
        post_lamp(g, x, G + 3, 185, 4)
    g.walls(cx - 32, T + 1, 203, cx + 32, T + 1, 236, 'dust_brick_wall'); g.box(cx - 8, T + 1, 203, cx + 8, T + 1, 203, 'air')
    # weighbridge, gate, people
    g.cyl(cx, T, 214, 6, 1, 'brass'); g.ring(cx, T, 214, 6, IRON, 1); g.box(cx - 1, T, 213, cx + 1, T, 215, 'scale_true'); g.set(cx + 9, T, 218, 'scale_light'); g.mark('point:pale_start', cx + 9, T + 1, 218); g.mark('spawn', cx, T + 1, 205); g.mark('point:weighbridge', cx, T + 1, 214); g.mark('sign:Weighbridge. Pale plate: one stone or less', cx + 10, T + 1, 218)
    for x in (cx - 9, cx + 8): g.box(x, T + 1, 228, x + 1, T + 13, 229, 'staple_dark'); g.box(x, T + 1, 227, x + 1, T + 2, 230, 'staple_bright')
    g.box(cx - 9, T + 13, 228, cx + 9, T + 15, 229, IRON); g.box(cx - 3, T + 16, 228, cx + 3, T + 18, 229, 'brass'); g.set(cx, T + 17, 227, 'moon_lamp'); g.box(cx - 2, T + 1, 230, cx + 2, T + 6, 230, 'staple_dark'); g.mark('gate:workshop', cx, T + 1, 228)
    for x in (cx - 7, cx + 7): g.banner(x, T + 12, 227, 'yellow', 'north', 8, 1)
    x = cx - 19; g.hollow(x, T, 206, x + 8, T + 5, 212, 'dust_brick', floor='office_tile', roof=IRON); drawer_roof(g, x, T + 6, 206, x + 8, 212); g.box(x + 8, T + 2, 208, x + 8, T + 3, 210, 'air'); g.door(x + 4, T + 1, 212, 'spruce', 'south'); g.set(x + 6, T + 1, 209, 'spruce_planks'); g.set(x + 6, T + 2, 209, 'lantern'); g.set(x + 4, T + 5, 209, 'moon_lamp'); g.mark('npc:bell', cx - 8, T + 1, 211)
    g.mark('npc:pim', cx + 15, T + 1, 210); g.market_stall(cx + 20, T + 1, 209, 'west', ('lime', 'white'), 'spruce'); g.mark('npc:hob', cx + 15, T + 1, 220); g.market_stall(cx + 20, T + 1, 220, 'west', ('light_blue', 'white'), 'spruce')
    g.crates(cx - 24, T + 1, 220, 9, spread=2); g.crates(cx + 25, T + 1, 231, 8, spread=2); g.barrels(cx - 14, T + 1, 224, 4); g.mark('point:quay_cart', cx - 20, T + 1, 226); g.set(cx - 22, T + 1, 227, 'hay_block'); g.mark('point:quay_chair', cx + 22, T + 1, 234); g.chair(cx + 24, T + 1, 234, 'south', 'spruce')
    for x, z in ((cx - 12, 233), (cx + 12, 233), (cx - 28, 208), (cx + 28, 214)): g.set(x, T + 1, z, 'drift_crate')
    for x in (cx - 29, cx + 29):
        post_lamp(g, x, T + 1, 219, 4); [mast(g, x, T + 1, z, 9) for z in (206, 233)]
    for x in range(cx - 28, cx + 29, 8): [g.set(x, G + 14, z, 'moon_lamp') for z in (203, 236) if abs(x - cx) > 9 or z > 203]
    for z in range(207, 234, 7): [g.box(x, G + 7, z + 3, x, G + 9, z + 4, 'lit_window') for x in (cx - 32, cx + 32)]
    speaker(g, cx - 10, T + 1, 205, 6); speaker(g, cx + 10, T + 1, 205, 6)
    # docks on both sides: the ground is missing, the ships are not
    for s, sail, hull, trim in ((-1, 'white_wool', 'spruce_planks', 'yellow_wool'), (1, 'light_gray_wool', 'dark_oak_planks', 'light_blue_wool')):
        a, b = sorted((cx + s * 34, cx + s * 74)); g.where(a, G - 16, 204, b, G + 1, 238, lambda X, Y, Z: ((X - (a + b) / 2) / 21) ** 2 + ((Z - 221) / 16) ** 2 + ((G + 2 - Y) / 19) ** 2 < 1.05 + .2 * g.noise(X, Z, 6, 3), 'air')
        g.box((a + b) // 2 - 9, G - 17, 218, (a + b) // 2 + 9, G - 17, 224, 'crack_stone'); boat(upright(g, (a + b) // 2 - 16 if s > 0 else (a + b) // 2 + 16, G - 4, 221, s), 32, sail, hull, trim); m = (a + b) // 2
        g.box(m - 1, G, 203, m + 1, G, 217, 'spruce_planks'); g.box(m - 1, G + 1, 217, m + 1, G + 1, 217, 'spruce_slab[type=bottom]'); g.mark('chest:boat', m + 4, G, 221); g.box(m - 24 * s, G + 1, 221, m - 24 * s, G + 18, 222, IRON); g.line((m - 24 * s, G + 18, 221), (m, G + 22, 221), 'girder'); g.box(m - 6 * s, G + 8, 221, m - 6 * s, G + 20, 221, 'chain')
    # reserved for the next loan: a frame around nothing. The three endings fill it
    r = old(); H = 22
    r.walls(110, H + 1, 107, 128, H + 1, 121, 'iron_bars'); r.box(118, H + 1, 107, 120, H + 1, 107, 'air'); r.floor(111, H, 108, 127, 120, 'white_concrete', border='white_concrete'); r.walls(110, H, 107, 128, H, 121, IRON)
    for x in (110, 128):
        for z in (107, 121): r.box(x, H + 1, z, x, H + 7, z, IRON); r.set(x, H + 8, z, 'moon_lamp')
    for x in range(113, 127, 4):
        for z in (110, 114, 118): r.set(x, H + 1, z, 'white_shulker_box' if (x + z) % 8 == 3 else 'light_gray_wool'); r.soft(x + 1, H + 1, z + 1, 'light_gray_carpet')
    r.mark('sign:Reserved for the next loan', 117, H + 1, 106); r.mark('point:next_plot', 119, H + 1, 112); g.paste(slab_of(r, 105, 122), cx - 119 + 71, G, 150)


def ceiling_street(g, G):
    """A rock arch with a street hanging from it. Its people never asked which way was down, they asked what the rent was."""
    x0, x1, z0, z1, C = 6, 126, 82, 130, G + 46; mx, mz = 62, 106; rnd = g.rng.random
    n = lambda X, Z: g.noise(X, Z, 12, 8)
    prof = lambda X: 1 - ((X - mx) / 62.) ** 4
    top = lambda X, Z: C + 4 + 15 * np.sqrt(np.clip(prof(X), 0, 1)) + 3 * n(X, Z) - ((Z - mz) / 25.) ** 4 * 9
    low = lambda X, Z: np.where(abs(X - mx) < 41, C, C - (np.clip(abs(X - mx) - 41, 0, 99) ** 1.75) * .32 + 2 * g.noise(X, Z, 7, 9)); wide = lambda X, Y, Z: abs(Z - mz) < 24 + 2.5 * g.noise(X + Y, Y, 9, 4) - np.clip((C - Y) / 9., 0, 5)
    g.where(0, G - 6, z0 - 6, 132, C + 26, z1 + 6, lambda X, Y, Z: (Y <= top(X, Z)) & (Y >= low(X, Z)) & wide(X, Y, Z) & (abs(X - mx) < 61), mix(('moon_core', 7), ('crack_stone', 1), ('calcite', 1)))
    g.where(0, C + 1, z0 - 6, 132, C + 26, z1 + 6, lambda X, Y, Z: (Y <= top(X, Z)) & (Y > top(X, Z) - 4) & wide(X, Y, Z) & (abs(X - mx) < 54), 'sewn_soil'); g.where(0, C + 1, z0 - 6, 132, C + 26, z1 + 6, lambda X, Y, Z: (Y <= top(X, Z)) & (Y > top(X, Z) - 1) & wide(X, Y, Z) & (abs(X - mx) < 54), 'sewn_turf')
    ty = lambda x, z: int(math.floor(float(top(np.array(float(x)), np.array(float(z))))))
    # on top: a farmhouse, an oak and a flock of nothing, held down with rope
    y = ty(50, 104); g.box(41, y - 2, 97, 57, y, 110, 'sewn_soil'); g.box(41, y, 97, 57, y, 110, 'sewn_turf'); g.house(43, y, 98, 54, 107, 4, 'white_terracotta', 'dark_oak_log', 'spruce_planks', 'cobblestone', 'oak_planks', 'south', glass='lit_window'); g.mark('chest:farm', 45, y + 1, 100); g.mark('point:arch_top', 49, y + 1, 110)
    for x, z in ((36, 104), (66, 106), (88, 104)): post_lamp(g, x, ty(x, z) + 1, z, 5)
    for x in range(16, 112, 12): [g.box(x, C + 6, z, x + 1, C + 7, z, 'lit_window') for s in (-1, 1) for z in [next((z for z in (range(z1 + 6, mz, -1) if s > 0 else range(z0 - 6, mz)) if (g.get(x, C + 6, z) or 'air').split('[')[0] not in ('air', 'hawser', 'hawser_dark')), None)] if z]
    for x, z, k, h in ((74, 100, 'oak', 11), (84, 112, 'oak', 8), (30, 112, 'birch', 9), (64, 116, 'cherry', 8), (24, 102, 'oak', 8), (94, 104, 'birch', 8)): g.tree(x, ty(x, z) + 1, z, k, h)
    for _ in range(170): x, z = 14 + int(rnd() * 96), 84 + int(rnd() * 44); y = ty(x, z); g.get(x, y, z) == 'sewn_turf' and g.soft(x, y + 1, z, ('short_grass', 'fern', 'poppy', 'oxeye_daisy')[int(rnd() * 4)])
    for x in range(16, 112, 15):
        for s in (-1, 1): z = mz + s * 26; e = ty(x, mz + s * 15); stitch(g, (x, C + 4, z - s * 1), (x + 3, e, mz + s * 14), 5, 1.8, 3)
    zt = next(z for z in range(z1 + 6, mz, -1) if (g.get(mx, C + 2, z) or 'air') not in ('air', 'hawser', 'hawser_dark') and (g.get(mx, C + 2, z - 1) or 'air') != 'air'); yt = max(y for y in range(C, C + 28) if (g.get(mx, y, zt) or 'air') != 'air'); g.box(mx, G + 1, zt + 1, mx, yt + 1, zt + 1, 'hawser[axis=y]'); g.box(mx + 1, yt - 1, zt + 1, mx + 1, yt - 1, zt + 1, 'hawser[axis=x]'); g.box(mx - 1, yt + 1, zt - 3, mx + 1, yt + 6, zt + 2, 'air'); g.box(mx, G + 1, zt + 1, mx, yt, zt + 1, 'hawser[axis=y]'); g.set(mx + 2, G + 1, zt + 2, 'lantern')
    # underneath: the street, drawn the right way up and then turned over
    w, d = 78, 42; t = Grid((w, 34, d), (w // 2, 2, d // 2), seed=5); H = 2
    t.box(0, 0, 0, w - 1, H, d - 1, mix(('moon_core', 4), ('dust_brick', 1))); t.floor(2, H, 2, w - 3, d - 3, mix(('dust_brick', 6), ('smooth_stone', 2))); t.box(2, H, 18, w - 3, H, 24, 'office_tile'); t.box(2, H, 21, w - 3, H, 21, 'dust_brick')
    for i, (a, b, c, e, k, f) in enumerate(((3, 3, 14, 14, 4, 'south'), (18, 4, 28, 14, 3, 'south'), (32, 2, 43, 14, 5, 'south'), (48, 4, 58, 14, 3, 'south'), (62, 3, 74, 14, 4, 'south'), (3, 28, 15, 38, 3, 'north'), (20, 28, 30, 39, 4, 'north'), (50, 28, 61, 39, 5, 'north'), (65, 28, 75, 38, 3, 'north'))):
        cabinet(t, a, b, c, e, H, k, f, out=(1, 3) if k > 3 else (1,), wall=('filing_drawer', 'light_blue_terracotta', 'filing_drawer', 'orange_terracotta')[i % 4], roof='district_roof'); home(t, a + 2, b + 1, c - 1, e - 1, H + 1, ('yellow', 'orange', 'lime', 'light_blue')[i % 4], 0)
        t.set(c - 2, H + 1, b + 2, 'barrel[facing=down]'); t.mark('chest:home', c - 2, H + 1, b + 2) if i % 3 == 0 else None
    for x in range(8, w - 4, 14): post_lamp(t, x, H + 1, 17, 4); post_lamp(t, x + 6, H + 1, 25, 4)
    t.fountain(40, H + 1, 33, 3, 'dust_brick', 'crack'); t.tree(35, H + 1, 29, 'cherry', 7); t.tree(45, H + 1, 37, 'oak', 7); t.box(9, H, 20, 11, H, 22, 'down_over'); t.box(w - 12, H, 20, w - 10, H, 22, 'down_over')
    for x in (30, 60): t.line((x, H + 12, 14), (x, H + 12, 28), 'chain'); [t.box(x, H + 10, z, x, H + 11, z, ('red_wool', 'yellow_wool', 'white_wool', 'light_blue_wool')[z // 3 % 4]) for z in range(16, 27, 3)]
    o = turned_over(t); g.paste(o, mx, C - o.size[1] + 1 + o.base[1] + 2, mz); g.mark('point:ceiling_street', mx, C - 2, mz + 6)
    # the way up: a paved square under it, with a down that has been turned over
    g.disc(mx - 28, G, mz, 7, 'office_tile'); g.ring(mx - 28, G, mz, 7, 'brass', 1); g.box(mx - 29, G, mz - 1, mx - 27, G, mz + 1, 'down_over'); g.disc(mx + 28, G, mz, 7, 'office_tile'); g.ring(mx + 28, G, mz, 7, 'brass', 1); g.box(mx + 27, G, mz - 1, mx + 29, G, mz + 1, 'down_over'); g.mark('point:under_street', mx - 28, G + 1, mz + 5); g.mark('sign:Upper Lower Street. Please wipe your head', mx - 24, G + 1, mz + 4)
    for a, z in ((mx - 36, mz - 5), (mx - 20, mz - 5), (mx + 20, mz + 6), (mx + 36, mz + 6)): post_lamp(g, a, G + 1, z, 4)


def great_tree(g, x, y, z, h, log='oak_log', leaf='oak_leaves', hut=True, seed=0):
    """An old tree one can live in: roots, a stair of boards round the trunk, a hut in the fork."""
    rnd = g.rng.random; r0 = max(3, h // 11)
    for k in range(h * 3 // 4): r = r0 * (1 - k / h) + .6; g.disc(x + round(1.6 * math.sin(k * .13)), y + k, z + round(1.3 * math.cos(k * .11) - 1.3), r, log)
    for a in range(0, 360, 45): q = math.radians(a + 12); g.line((x, y + 4, z), (x + math.cos(q) * r0 * 3, y - 2, z + math.sin(q) * r0 * 3), log, 1.3)
    for i in range(9):
        q = i * 2.4; b = h * (.45 + .3 * rnd()); L = h * (.34 - .1 * (b / h - .45)); e = (x + math.cos(q) * L, y + b + L * .45, z + math.sin(q) * L); g.line((x, y + b, z), e, log, 1.1 if i < 5 else .8)
        R = h * (.13 + .05 * rnd()); g.where(e[0] - R - 2, e[1] - R, e[2] - R - 2, e[0] + R + 2, e[1] + R, e[2] + R + 2, lambda X, Y, Z: ((X - e[0]) ** 2 + (Z - e[2]) ** 2) / R ** 2 + ((Y - e[1]) / (R * .62)) ** 2 < 1 + .35 * g.noise(X + Y, Z - Y, 3, i) - .2 * (g.noise(X, Z + Y * 3, 2, i + 9) > .5), leaf)
        if i % 2: g.box(e[0], e[1] - R - 3, e[2], e[0], e[1] - 1, e[2], 'chain'); g.set(e[0], e[1] - R - 4, e[2], 'lantern[hanging=true]')
    R = h * .24; t = (x, y + h * .82, z); g.where(x - R - 2, t[1] - R, z - R - 2, x + R + 2, t[1] + R, z + R + 2, lambda X, Y, Z: ((X - x) ** 2 + (Z - z) ** 2) / R ** 2 + ((Y - t[1]) / (R * .7)) ** 2 < 1 + .35 * g.noise(X + Y, Z - Y, 3, 77), leaf)
    if not hut: return
    H = round(h * .4)
    for m in range(H * 4 + 2):
        a, k, rr = m * .1, m // 2, r0 + 2
        for d in (0, 1): g.set(x + round(math.cos(a) * (rr + d)), y + k // 2, z + round(math.sin(a) * (rr + d)), f'spruce_slab[type={"top" if k % 2 else "bottom"}]'); g.box(x + round(math.cos(a) * (rr + d)), y + k // 2 + 1, z + round(math.sin(a) * (rr + d)), x + round(math.cos(a) * (rr + d)), y + k // 2 + 3, z + round(math.sin(a) * (rr + d)), 'air')
    g.where(x - r0 - 7, y + H, z - r0 - 7, x + r0 + 7, y + H, z + r0 + 7, lambda X, Y, Z: (np.hypot(X - x, Z - z) < r0 + 6.4) & (np.hypot(X - x, Z - z) > r0 - .5) & ((np.arctan2(Z - z, X - x) - H * .4 + 1.5) % 6.283 > 1.5), 'spruce_planks')
    g.ring(x, y + H + 1, z, r0 + 6, 'spruce_fence', 1); a = H * .4 - .8; g.box(x + math.cos(a) * (r0 + 3) - 1, y + H + 1, z + math.sin(a) * (r0 + 3) - 1, x + math.cos(a) * (r0 + 3) + 1, y + H + 3, z + math.sin(a) * (r0 + 3) + 1, 'air')
    b = a + math.pi; c = (x + round(math.cos(b) * (r0 + 3)), z + round(math.sin(b) * (r0 + 3))); g.table(c[0], y + H + 1, c[1], 1, 1, 'spruce'); g.set(c[0] + 1, y + H + 1, c[1] + 1, 'lantern'); g.mark('chest:home', c[0] - 1, y + H + 1, c[1])


def sewn(g, G, x0, z0, x1, z1, every=22, up=9, r=2.4, out=9, inn=8):
    """Stitches as thick as towers, all the way round a piece that belongs somewhere else."""
    for x in range(x0 + every // 2, x1, every): stitch(g, (x, G, z0 - out), (x + 4, G, z0 + inn), up, r); stitch(g, (x + 4, G, z1 + out), (x, G, z1 - inn), up, r)
    for z in range(z0 + every // 2, z1, every): stitch(g, (x0 - out, G, z), (x0 + inn, G, z + 4), up, r); stitch(g, (x1 + out, G, z + 4), (x1 - inn, G, z), up, r)


def wide(f, size, base, m, seed):
    """The older, smaller site, frayed at its sides, to be set down in a larger one. m: how much fraying."""
    o = Grid(size, base, seed=seed); f(o); fringe(o, base[1], m, 7, holes=False); return o


def crane(g, x, G, z, h, reach, load, face=1):
    """A crane as tall as a church, with a load that somebody will miss."""
    for a in (-4, 4):
        for b in (-4, 4): g.line((x + a, G + 1, z + b), (x + a // 2, G + h, z + b // 2), 'staple_dark', .9)
    for y in range(G + 6, G + h, 8): k = 4 - 2 * (y - G) / h; g.walls(round(x - k), y, round(z - k), round(x + k), y, round(z + k), 'girder'); g.line((x - k, y, z - k), (x + k, y + 7, z - k), 'girder'); g.line((x + k, y, z + k), (x - k, y + 7, z + k), 'girder')
    g.box(x - 3, G + h, z - 3, x + 3, G + h, z + 3, IRON); g.hollow(x - 3, G + h + 1, z - 3, x + 3, G + h + 5, z + 3, 'staple_bright', floor=IRON, roof='staple_dark'); [g.box(x - 2, G + h + 2, z + a, x + 2, G + h + 3, z + a, 'lit_window') for a in (-3, 3)]; g.set(x, G + h + 4, z, 'moon_lamp')
    for d in range(-14, reach): g.box(x + face * d, G + h + 6, z - 1, x + face * d, G + h + 6, z + 1, 'girder'); d % 3 == 0 and g.box(x + face * d, G + h + 7, z, x + face * d, G + h + 9 - max(0, abs(d)) // 9, z, 'girder')
    for d in range(8, reach + 1, 8): g.set(x + face * d, G + h + 5, z, 'moon_lamp')
    m = x - face * 2; g.line((m, G + h + 14, z), (x + face * reach, G + h + 8, z), 'chain'); g.box(m, G + h + 7, z, m, G + h + 14, z, IRON); g.set(m, G + h + 15, z, 'moon_lamp'); g.box(x - face * 14 - 2, G + h + 2, z - 2, x - face * 14 + 2, G + h + 5, z + 2, 'staple_rust')
    g.box(x - 1, G + 1, z, x - 1, G + h, z, 'girder'); g.box(x - 1, G + h, z, x - 1, G + h + 6, z, 'girder'); g.box(x, G + 1, z, x, G + h + 6, z, 'ladder[facing=east]'); g.box(x, G + h + 7, z, x, G + h + 10, z, 'air'); g.mark('chest:engine', x + 2, G + h + 2, z - 2)
    X = x + face * (reach - 5); y = G + h - 6 - load[1]; g.box(X, y + load[1], z, X, G + h + 5, z, 'hawser[axis=y]')
    for a in (-1, 1):
        for b in (-1, 1): g.line((X, y + load[1] + 6, z), (X + a * load[0], y, z + b * load[0]), 'chain')
    n = load[0]; g.where(X - n, y - n, z - n, X + n, y, z + n, lambda A, B, C: (abs(A - X) + abs(C - z) < 2.2 * n - (y - B) * 1.6 + 2 * g.noise(A, C, 4, 3)), 'sewn_soil'); g.box(X - n, y, z - n, X + n, y, z + n, 'sewn_turf'); g.set(X + n - 1, y + 1, z, 'anchor_post'); return X, y


# --- District Two: the farm -------------------------------------------------------------------------------------------
def farm_(g):
    G = 14; g.box(2, G + 1, 2, 101, 40, 101, 'air'); country(g, 2, G, 2, 101, 101, h=12); g.box(0, 2, 0, 103, 40, 1, 'air'); g.box(0, 2, 102, 103, 40, 103, 'air')
    for x0, z0, x1, z1 in ((8, 60, 36, 94), (62, 66, 94, 94), (66, 8, 96, 26)):
        g.box(x0, G, z0, x1, G, z1, 'farmland[moisture=7]'); g.box(x0, G + 1, z0, x1, G + 1, z1, 'wheat[age=7]')
        for z in range(z0 + 5, z1, 9): g.box(x0, G, z, x1, G, z, 'water'); g.box(x0, G + 1, z, x1, G + 1, z, 'air')
        g.railing([(x0 - 1, G + 1, z0 - 1), (x1 + 1, G + 1, z0 - 1), (x1 + 1, G + 1, z1 + 1), (x0 - 1, G + 1, z1 + 1), (x0 - 1, G + 1, z0 - 1)], 'oak_fence'); g.set((x0 + x1) // 2, G + 1, z0 - 1, 'oak_fence_gate[facing=south,open=true]')
    # the lane: in from the west, past the house, and off the edge
    g.path([(2, G, 48), (30, G, 50), (60, G, 50), (101, G, 46)], mix(('dirt_path', 6), ('gravel', 2)), 5); g.box(99, G, 43, 101, G, 49, 'dirt_path')
    for x in range(10, 98, 8): g.bush(x, G + 1, 54 if x < 60 else 52, 'oak_leaves', 1.6); g.bush(x + 4, G + 1, 45 if x < 50 else 42, 'oak_leaves', 1.4)
    for x, z in ((14, 53), (32, 46), (60, 54), (82, 45), (40, 66), (58, 66)): post_lamp(g, x, G + 1, z)
    for x in (10, 30): [g.box(x, G + 4, z, x, G + 5, z + 1, 'lit_window') for z in (18, 24, 29)]
    for z in (43, 49): g.box(100, G + 1, z, 100, G + 4, z, 'oak_fence'); g.set(100, G + 5, z, 'dead_lamp')
    g.mark('point:lane_end', 99, G + 1, 46); g.mark('sign:Please shut the gate', 97, G + 1, 50); g.box(98, G + 1, 43, 98, G + 1, 49, 'oak_fence'); g.set(98, G + 1, 46, 'oak_fence_gate[facing=west,open=true]')
    # house, barn, dairy with a ladder
    g.house(42, G, 26, 56, 38, 5, 'white_terracotta', 'dark_oak_log', 'spruce_planks', 'cobblestone', 'oak_planks', 'south', glass='lit_window'); g.mark('npc:joss', 49, G + 1, 42); g.mark('npc:nan', 60, G + 1, 40); g.mark('chest:farm', 44, G + 1, 28); g.garden(42, G, 40, 47, 41); g.garden(51, G, 40, 56, 41); g.lamp_post(58, G + 1, 42)
    g.hollow(10, G, 14, 30, G + 9, 34, 'red_terracotta', floor='coarse_dirt'); g.gable(10, G + 10, 14, 30, 34, 'dark_oak_planks', along='z', wall='red_terracotta', overhang=2); g.arch(20, G + 1, 34, 5, 6, 'white_terracotta', 'south', style='flat'); g.set(18, G + 1, 35, 'oak_trapdoor[facing=south,half=bottom,open=false]'); g.set(22, G + 5, 34, 'dark_oak_planks')
    for x in (11, 12, 13, 27, 28, 29): g.box(x, G + 1, 15, x, G + 2 + x % 3, 18, 'hay_block')
    g.box(11, G + 6, 15, 29, G + 6, 22, 'spruce_planks'); g.ladder(29, G + 1, 23, 6, 'west'); g.box(12, G + 7, 16, 16, G + 8, 19, 'hay_block'); g.mark('chest:farm', 25, G + 7, 17); g.mark('item:loan_slips', 20, G + 7, 17); g.hanging_lamp(20, G + 9, 28, 1); g.hanging_lamp(15, G + 5, 18, 0); g.set(20, G + 10, 24, 'moon_lamp')
    for x in (62, 68): g.box(x, G + 1, 30, x, G + 7, 30, 'oak_log'); g.box(x, G + 1, 38, x, G + 7, 38, 'oak_log')
    g.box(61, G + 8, 29, 69, G + 8, 39, 'spruce_slab[type=bottom]'); g.ladder(62, G + 1, 31, 7, 'south'); g.mark('mob:stilt_cow:3', 65, G + 1, 34); g.mark('sign:Milk: up', 63, G + 1, 40)
    # hen-yard: the arena of a very large rooster
    g.cyl(82, G, 60, 1, 1, 'coarse_dirt'); g.box(66, G, 54, 98, G, 63, mix(('coarse_dirt', 3), ('grass_block', 1))); g.box(66, G, 30, 97, G, 41, mix(('coarse_dirt', 3), ('grass_block', 2), ('dirt_path', 1)))
    g.railing([(72, G + 1, 29), (98, G + 1, 29), (98, G + 1, 41), (72, G + 1, 41), (72, G + 1, 29)], 'spruce_fence'); g.box(72, G + 1, 34, 72, G + 1, 36, 'air'); g.mark('boss:reverend', 86, G + 1, 33); g.mark('rematch:reverend', 74, G + 1, 31); g.mark('point:hen_yard', 75, G + 1, 36)
    g.hollow(91, G + 1, 31, 96, G + 5, 36, 'spruce_planks', floor='spruce_planks'); g.gable(91, G + 6, 31, 96, 36, 'red_terracotta', along='z'); g.arch(91, G + 2, 34, 1, 2, None, 'west'); g.set(90, G + 1, 34, 'spruce_slab[type=bottom]'); g.set(94, G + 5, 33, 'moon_lamp'); g.box(92, G + 2, 32, 95, G + 2, 32, 'hay_block')
    g.mark('point:hen_house', 94, G + 1, 39); g.mark('item:hen_crate', 95, G + 1, 38)
    # a mill whose sails turn sideways, a pond that ends in a straight line
    g.tower(26, G + 1, 46 - 4, 4, 13, 'cobblestone', 'spruce_planks', floors=5, floor='oak_planks', door='south'); [g.line((26, G + 13, 47), (26 + a * 9, G + 13 + b * 9, 47), 'white_wool' if a * b > 0 else 'stripped_oak_log') for a, b in ((1, 1), (-1, 1), (1, -1), (-1, -1))]
    g.box(44, G - 2, 70, 56, G, 101, 'water'); g.box(44, G - 3, 70, 56, G - 3, 101, 'clay'); g.box(44, G - 2, 101, 56, G, 101, 'harbour_glass'); [g.set(a, G + 1, b, 'lily_pad') for a, b in ((46, 74), (52, 80), (49, 90), (55, 95))]
    for x, z, k in ((40, 74, 9), (60, 60, 8), (34, 10, 9), (54, 12, 7), (8, 40, 8), (60, 98, 7)): g.tree(x, G + 1, z, 'oak', k)
    staple(g, 0, 78, G, 14, 18); staple(g, 90, 4, G, 14, 18); g.scare = None
    for x, z in ((20, 78), (78, 82), (82, 16)): g.box(x, G + 1, z, x, G + 3, z, 'oak_fence'); g.set(x, G + 4, z, 'carved_pumpkin[facing=south]'); g.set(x - 1, G + 3, z, 'red_wool'); g.set(x + 1, G + 3, z, 'red_wool')


@build('farm', size=(152, 96, 152), base=(76, 14, 76))
def farm(g):
    G = 14; g.paste(wide(farm_, (104, 50, 104), (52, 14, 52), 9, g.seed), 76, G, 76); M = 24
    for x in (M + 20, M + 52, M + 84): g.ladder(x, 2, M + 1, G - 1, 'north'); g.ladder(x, 2, M + 102, G - 1, 'south')
    sewn(g, G, M, M, M + 103, M + 103); great_tree(g, M + 88, G + 1, M + 50, 52)
    for a, b in ((-9, 6), (-9, -6)): g.box(M + 88 + a, G + 9, M + 50 + b, M + 88 + a, G + 22, M + 50 + b, 'chain')
    g.box(M + 78, G + 3, M + 44, M + 80, G + 3, M + 56, 'spruce_planks'); g.mark('sign:One swing. Origin: a long summer', M + 76, G + 1, M + 46)
    # the big mill on its own hill, on its own rope
    hl = hill(g, G, 24, 118, 21, 9, seed=8); g.tower(24, G + 10, 118, 6, 26, 'cobblestone', 'district_roof', floors=6, floor='oak_planks', door='east', trim='white_terracotta'); g.mark('chest:farm', 26, G + 11, 116)
    for y in range(G + 14, G + 34, 5): [g.box(24 + a * 6, y, 118 + b * 6, 24 + a * 6, y + 1, 118 + b * 6, 'lit_window') for a, b in ((1, 0), (-1, 0), (0, 1))]
    for a, b in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        g.line((24, G + 31, 110), (24 + a * 19, G + 31 + b * 19, 110), 'stripped_oak_log')
        for k in range(5, 19): g.line((24 + a * k, G + 31 + b * k, 109), (24 + a * k - a * 4, G + 31 + b * k + b * 4, 109), 'white_wool')
    g.line((24, G + 31, 109), (24, G + 31, 114), 'stripped_oak_log', 1); stitch(g, (3, G, 124), (12, G + 5, 122), 8, 2); stitch(g, (30, G, 142), (28, G + 5, 130), 8, 2)
    staple(g, 60, 8, G, 34, 30, 'x', 4, mix((IRON, 3), ('staple_rust', 1))); staple(g, 138, 96, G, 34, 27, 'z', 4, mix((IRON, 3), ('staple_rust', 1)))


# --- District Four: the lamps -----------------------------------------------------------------------------------------
def glasshouse(g, x0, z0, x1, z1, G, kind):
    g.box(x0, G, z0, x1, G, z1, 'dust_brick'); g.box(x0 + 1, G, z0 + 1, x1 - 1, G, z1 - 1, mix(('podzol', 3), ('moss_block', 2), ('grass_block', 2))); g.walls(x0, G + 1, z0, x1, G + 6, z1, 'glass')
    g.gable(x0, G + 7, z0, x1, z1, 'glass', along='z', overhang=0, wall='glass'); c = (x0 + x1) // 2
    for z in range(z0, z1 + 1, 5): g.box(x0, G + 1, z, x0, G + 6, z, IRON); g.box(x1, G + 1, z, x1, G + 6, z, IRON); [g.set(x, G + 7 + min(x - x0, x1 - x), z, IRON) for x in range(x0, x1 + 1)]
    g.walls(x0, G + 6, z0, x1, G + 6, z1, IRON); g.box(c, G, z0 + 1, c + 1, G, z1 - 1, 'office_tile'); g.arch(c, G + 1, z1, 2, 3, IRON, 'south', style='flat'); g.arch(c, G + 1, z0, 2, 3, IRON, 'north', style='flat')
    for z in range(z0 + 4, z1 - 2, 7): g.tree(x0 + 3, G + 1, z, kind, 6); g.tree(x1 - 3, G + 1, z + 3, kind, 5); g.set(c, G + 6 + (c - x0), z, 'moon_lamp')
    for _ in range(26): a, b = x0 + 1 + int(g.rng.random() * (x1 - x0 - 2)), z0 + 1 + int(g.rng.random() * (z1 - z0 - 2)); a not in (c, c + 1) and g.soft(a, G + 1, b, ('fern', 'azalea', 'blue_orchid', 'flowering_azalea', 'pink_tulip')[int(g.rng.random() * 5)])


def lamps_(g):
    G = 18; g.box(2, G + 1, 2, 113, 62, 93, 'air'); g.box(2, 8, 2, 113, G - 1, 93, 'moon_core'); g.walls(2, 8, 2, 113, G - 1, 93, 'cut_edge'); g.floor(2, G, 2, 113, 93, mix(('bricks', 5), ('dust_brick', 3), ('granite', 1)), border=IRON)
    # the main: comes up out of nowhere, warm, and goes into the boiler hall
    pipe = lambda p, q, r=4: (g.line(p, q, 'prismarine_bricks', r), g.line(p, q, 'orange_stained_glass', r - 3))
    pipe((0, 26, 70), (62, 26, 70)); pipe((62, 26, 70), (62, 26, 44))
    for x in range(6, 60, 9): g.ring(x, 26, 70, 5, 'brass', 1, axis='x'); g.box(x, G + 1, 68, x, 21, 72, IRON)
    for z in (62, 54): g.ring(62, 26, z, 5, 'brass', 1, axis='z')
    g.sphere(62, 26, 70, 5, 'brass'); g.box(30, G + 1, 74, 33, G + 3, 75, IRON); g.set(31, G + 2, 76, 'main_hatch'); g.set(32, G + 2, 76, 'brass'); g.box(31, G + 1, 76, 32, G + 1, 76, 'brass'); g.mark('point:tap', 31, G + 1, 77); g.mark('sign:The Main. In service: always', 34, G + 1, 77); g.set(33, G + 4, 74, 'moon_lamp')
    # boiler hall: three chimneys, a hole in the row where Boiler Six was
    x0, z0, x1, z1 = 40, 8, 92, 44; g.hollow(x0, G, z0, x1, G + 15, z1, 'bricks', floor=IRON, roof=None); g.box(x0 + 1, G + 15, z0 + 1, x1 - 1, G + 15, z1 - 1, 'air')
    for x in range(x0, x1 + 1, 13):
        g.box(x, G, z1, x + (0 if x == x1 else 1), G + 16, z1 + 1, 'dust_brick'); g.box(x, G, z0 - 1, x, G + 16, z0, 'dust_brick')
        if x < x1: g.window(x + 7, G + 5, z1, 5, 7, 'south', 'lit_window', 'dust_brick', bars='iron_bars'); g.window(x + 7, G + 5, z0, 5, 7, 'north', 'lit_window', 'dust_brick', bars='iron_bars')
    g.gable(x0, G + 16, z0, x1, z1, IRON, along='x', pitch=.5, wall='bricks'); g.box(62 - 4, G + 4, z1, 66, G + 12, z1, 'bricks'); g.line((62, 26, 47), (62, 26, 38), 'prismarine_bricks', 4)
    g.arch(47, G + 1, z1 + 1, 5, 6, 'dust_brick', 'south', deep=2); g.arch(85, G + 1, z1 + 1, 5, 6, 'dust_brick', 'south', deep=2)
    for i, x in enumerate((44, 52, 60, 68, 76, 84)):
        if i == 5: g.cyl(x + 1, G, 13, 4, 1, 'coal_block'); g.set(x - 1, G + 1, 12, 'iron_bars'); g.set(x + 3, G + 1, 15, 'iron_bars'); continue
        g.cyl(x + 1, G + 1, 13, 3, 9, 'waxed_cut_copper'); g.ring(x + 1, G + 3, 13, 3, 'brass', 1); g.ring(x + 1, G + 8, 13, 3, 'brass', 1); g.dome(x + 1, G + 10, 13, 3, 'waxed_copper_block', inside=None); g.set(x + 1, G + 2, 16, 'blast_furnace[facing=south,lit=true]'); g.box(x + 1, G + 13, 13, x + 1, G + 20, 13, 'brass')
    for x in (50, 66, 82): g.tube(x, G + 14, 10, 3, 34, 'bricks', inside='air'); g.ring(x, G + 47, 10, 3, 'dust_brick', 1); g.ring(x, G + 40, 10, 3, 'dust_brick', 1); g.set(x, G + 46, 10, 'campfire[lit=true]'); g.disc(x, G + 45, 10, 2, 'bricks')
    for x in range(48, 90, 12): g.hanging_lamp(x, G + 16, 28, 3, 'moon_lamp')
    g.mark('boss:kettle', 72, G + 1, 28); g.mark('rematch:kettle', 88, G + 1, 40); g.mark('point:boiler_hall', 48, G + 1, 40); g.mark('chest:engine', 90, G + 1, 20); g.crates(43, G + 1, 24, 5)
    # under it: the filter
    g.hollow(44, G - 9, 26, 62, G - 1, 40, 'mossy_stone_bricks', floor='stone_bricks', roof=IRON); g.stairs(43 + 1, G, 36, 1, IRON, 'west', 1); g.box(46, G - 1, 38, 53, G, 39, 'air')
    for k in range(8): g.box(46 + k, G - 1 - k, 38, 46 + k, G + 2, 39, 'air'); g.box(46 + k, G - 1 - k, 38, 46 + k, G - 1 - k, 39, f'stone_brick_stairs[facing=west]'); g.box(46 + k, G - 8, 38, 46 + k, G - 2 - k, 39, 'stone_bricks') if k < 7 else None
    g.box(55, G - 8, 27, 55, G - 2, 37, 'iron_bars'); g.box(55, G - 8, 32, 55, G - 7, 33, 'air'); g.box(57, G - 8, 28, 61, G - 5, 30, 'prismarine_bricks'); g.box(58, G - 7, 30, 60, G - 6, 30, 'iron_bars'); g.mark('item:cloth_scrap', 59, G - 8, 32); g.mark('point:filter', 57, G - 8, 34); g.set(61, G - 4, 36, 'moon_lamp'); g.set(45, G - 4, 30, 'moon_lamp'); g.barrels(46, G - 8, 28, 3); g.set(56, G - 8, 36, 'white_wool')
    glasshouse(g, 6, 8, 20, 44, G, 'jungle'); glasshouse(g, 23, 8, 37, 44, G, 'cherry'); glasshouse(g, 97, 8, 111, 44, G, 'mangrove')
    # warm street: nobody owns a coat
    for x in range(8, 112, 12): post_lamp(g, x, G + 1, 50, 5); post_lamp(g, x, G + 1, 84, 5)
    for x in (38, 68, 104): mast(g, x, G + 1, 66, 13)
    for i, x in enumerate((8, 24, 74, 90)):
        z = 55 if i < 2 else 54; g.house(x, G, z if i > 1 else 78, x + 11, (z if i > 1 else 78) + 9, 4, ('orange_terracotta', 'yellow_terracotta', 'pink_terracotta', 'orange_terracotta')[i], 'stripped_spruce_log', 'bricks', 'dust_brick', 'spruce_planks', 'north' if i < 2 else 'south', glass='lit_window'); g.mark('chest:home', x + 2, G + 1, (z if i > 1 else 78) + 2)
    g.mark('npc:corr', 50, G + 1, 60); g.mark('npc:dot', 56, G + 1, 82); g.fountain(56, G + 1, 88, 3, 'dust_brick'); g.set(96, G + 1, 72, 'drift_crate'); g.set(44, G + 1, 80, 'drift_crate'); speaker(g, 70, G + 1, 80); g.mark('item:loan_slips', 104, G + 1, 40); g.mark('item:loan_slips', 12, G + 1, 60)
    for x in range(78, 110, 8): g.box(x, G + 1, 74, x + 3, G + 1, 75, 'dust_brick'); g.garden(x, G + 1, 74, x + 3, 75, soil='moss_block')
    staple(g, 0, 40, G, 12, 18); staple(g, 103, 60, G, 13, 18)


@build('lamps', size=(180, 96, 136), base=(78, 18, 70))
def lamps(g):
    G = 18; g.paste(wide(lamps_, (116, 74, 96), (58, 18, 48), 6, g.seed), 78, G, 70); cx, cz, R = 154, 74, 22
    # the Orangery: a garden under a glass sky, with its own weather
    g.where(cx - R - 4, G - 4, cz - R - 4, cx + R + 4, G, cz + R + 4, lambda X, Y, Z: np.hypot(X - cx, Z - cz) < R + 3.5, mix(('bricks', 4), ('dust_brick', 3))); g.cyl(cx, G + 1, cz, R + 1, 60, 'air')
    g.where(cx - R, G, cz - R, cx + R, G, cz + R, lambda X, Y, Z: np.hypot(X - cx, Z - cz) < R - 1, mix(('moss_block', 4), ('sewn_turf', 3), ('podzol', 2)))
    d = lambda X, Y, Z: np.sqrt((X - cx) ** 2 + (Z - cz) ** 2 + (np.maximum(0, Y - G - 9) * .86) ** 2); an = lambda X, Z: (np.arctan2(Z - cz, X - cx) / math.pi * 8) % 1
    g.where(cx - R - 1, G + 1, cz - R - 1, cx + R + 1, G + 38, cz + R + 1, lambda X, Y, Z: abs(d(X, Y, Z) - R) < .62, 'glass')
    g.where(cx - R - 1, G + 1, cz - R - 1, cx + R + 1, G + 38, cz + R + 1, lambda X, Y, Z: (abs(d(X, Y, Z) - R) < .75) & ((an(X, Z) < .07) | (an(X, Z) > .93) | ((Y - G) % 9 == 0)), IRON)
    g.where(cx - R - 1, G + 5, cz - R - 1, cx + R + 1, G + 38, cz + R + 1, lambda X, Y, Z: (abs(d(X, Y, Z) - R) < .75) & (abs(an(X, Z) - .5) < .06) & ((Y - G) % 9 == 0), 'moon_lamp')
    g.cyl(cx, G + 33, cz, 5, 2, 'brass'); g.tube(cx, G + 35, cz, 4, 4, 'lit_window', inside='air'); g.cone(cx, G + 39, cz, 5, 7, 'waxed_copper_block'); g.box(cx, G + 46, cz, cx, G + 52, cz, 'brass'); g.set(cx, G + 53, cz, 'moon_lamp')
    great_tree(g, cx, G + 1, cz + 2, 30, 'jungle_log', 'jungle_leaves', hut=False)
    for x in (cx - R, cx - R + 1): g.box(x, G + 1, cz - 2, x, G + 5, cz + 2, 'air')
    g.arch(cx - R - 1, G + 1, cz, 5, 7, 'brass', 'west', deep=3); g.path([(cx - R - 4, G, cz), (cx - 7, G, cz)], 'office_tile', 3); g.path([(cx - 34, G, cz), (cx - R - 3, G, cz)], mix(('bricks', 3), ('dust_brick', 2)), 5)
    for a in range(0, 360, 45): q = math.radians(a + 22); x, z = cx + math.cos(q) * 15, cz + math.sin(q) * 15; g.box(x, G + 1, z, x, G + 4, z, 'girder'); g.set(x, G + 5, z, 'moon_lamp'); g.bush(x + 2, G + 1, z + 2, 'flowering_azalea_leaves', 1.8)
    for _ in range(120): q, k = g.rng.random() * 6.28, 5 + g.rng.random() * 14; g.soft(cx + math.cos(q) * k, G + 1, cz + math.sin(q) * k, ('fern', 'blue_orchid', 'azalea', 'pink_tulip', 'large_fern[half=lower]')[int(g.rng.random() * 4)])
    g.bridge((cx - 13, G + 15, cz - 9), (cx + 13, G + 15, cz - 9), 'spruce_planks', 3, 'spruce_fence', sag=1); g.ladder(cx - 13, G + 1, cz - 10, 15, 'south'); g.box(cx - 13, G + 1, cz - 11, cx - 13, G + 15, cz - 11, 'girder'); g.mark('chest:home', cx + 12, G + 16, cz - 9); g.chair(cx - 4, G + 1, cz + 12, 'north', 'spruce'); g.chair(cx - 2, G + 1, cz + 12, 'north', 'spruce'); g.mark('sign:Rain at four. Bring nothing', cx - 6, G + 1, cz + 13); g.mark('mob:pocket_hare:3', cx + 8, G + 1, cz + 8)
    g.line((112, 26, 92), (cx - 12, 26, 92), 'prismarine_bricks', 3); [g.ring(x, 26, 92, 4, 'brass', 1, axis='x') for x in range(116, 142, 8)]; [g.box(x, G + 1, 91, x, 23, 93, IRON) for x in range(118, 142, 10)]
    for z in (40, 100): stitch(g, (8, G, z), (28, G, z + 3), 10, 2.4)
    for x in (44, 80, 112): stitch(g, (x, G, 130), (x + 3, G, 110), 10, 2.4); stitch(g, (x, G, 8), (x + 3, G, 28), 10, 2.4)


# --- District Three: the Unclaimed ------------------------------------------------------------------------------------
def unclaimed_(g):
    G = 16; stone = mix(('stone_bricks', 5), ('andesite', 3), ('mossy_stone_bricks', 1), ('tuff_bricks', 2)); g.box(2, G + 1, 2, 133, 60, 109, 'air'); g.box(2, 4, 2, 133, G - 1, 109, mix(('stone', 3), ('andesite', 1))); g.walls(2, 4, 2, 133, G - 1, 109, 'cut_edge'); g.floor(2, G, 2, 133, 109, mix(('grass_block', 6), ('coarse_dirt', 1), ('podzol', 1)))
    H = [G, G + 9, G + 18]
    for k, z in ((1, 72), (2, 36)):  # two walls make three terraces
        g.box(2, G + 1, 2, 133, H[k] - 1, z, mix(('stone', 3), ('andesite', 1))); g.box(2, G + 1, z, 133, H[k], z, stone); g.box(2, H[k], 2, 133, H[k], z - 1, mix(('grass_block', 5), ('coarse_dirt', 1), ('moss_block', 1))); g.box(2, H[k] + 1, z, 133, H[k] + 1, z, 'stone_brick_wall')
        for x in range(8, 132, 14): g.buttress(x, H[k] - 8, z + 1, 8, 'stone_bricks', 'south', 2)
    for k, z in ((0, 88), (1, 52), (2, 18)): g.path([(4, H[k], z), (132, H[k], z)], mix(('cobblestone', 4), ('andesite', 2), ('stone_bricks', 2)), 5)
    g.stairs(68, G + 1, 81, 9, 'stone_bricks', 'north', 7); g.box(65, H[1] + 1, 70, 71, H[1] + 3, 74, 'air'); g.path([(68, G, 109), (68, G, 82)], mix(('cobblestone', 4), ('andesite', 2)), 7); g.path([(68, H[1], 72), (68, H[1], 54)], 'cobblestone', 5)
    g.stairs(68, H[1] + 1, 45, 9, 'stone_bricks', 'north', 7); g.box(65, H[2] + 1, 34, 71, H[2] + 3, 38, 'air'); g.path([(68, H[2], 36), (68, H[2], 18)], 'cobblestone', 5); g.path([(68, H[1], 54), (68, H[1], 45)], 'cobblestone', 5)
    walls = ('terracotta', 'white_terracotta', 'light_gray_terracotta', 'packed_mud', 'mud_bricks')

    def locked(x, z, w, d, y, face, i, h=4):
        g.house(x, y, z, x + w, z + d, h, walls[i % 5], 'stripped_dark_oak_log', 'brown_terracotta' if i % 3 else 'deepslate_tiles', 'cobblestone', 'spruce_planks', face, smoke=False)
        dx = x + w // 2; dz = z + d if face == 'south' else z; o = 1 if face == 'south' else -1
        for a in range(dx - 2, dx + 3):  # find the door the house made, lock it, and carve the small stair above
            if '_door' in (g.get(a, y + 1, dz) or ''):
                st = f'facing={"north" if face == "south" else "south"}'; g.set(a, y + 1, dz, f'iron_door[{st},half=lower]'); g.set(a, y + 2, dz, f'iron_door[{st},half=upper]'); g.set(a, y + 3, dz, 'chiseled_stone_bricks'); g.set(a, y + 4, dz + o, 'stone_brick_stairs[facing=east]')
        g.set(x + w + 1, y + 1, dz + o, 'oak_fence'); g.set(x + w + 1, y + 2, dz + o, 'calcite')
    i = 0
    for k, z, d, face in ((0, 92, 9, 'north'), (0, 75, 8, 'south'), (1, 56, 9, 'north'), (1, 39, 8, 'south'), (2, 22, 9, 'north'), (2, 4, 9, 'south')):
        for x in range(6, 124, 15):
            if abs(x + 5 - 68) < 13 or (k, z, x) in ((0, 92, 96), (2, 22, 81)): continue
            locked(x, z, 9 + i % 3, d, H[k], face, i, 4 + i % 2); i += 1
    # Rafe's house is open, warm, and has one cup too many
    g.house(96, G, 92, 107, 102, 5, 'white_terracotta', 'oak_log', 'spruce_planks', 'cobblestone', 'oak_planks', 'north', glass='lit_window'); g.mark('npc:rafe', 102, G + 1, 89); g.lamp_post(94, G + 1, 90); g.mark('chest:home', 98, G + 1, 100)
    # the kitchen one can look into: laid, cold, the hooks empty
    y = H[2]; g.hollow(82, y, 23, 93, y + 5, 32, 'packed_mud', floor='spruce_planks', roof='spruce_planks'); g.gable(82, y + 6, 23, 93, 32, 'brown_terracotta', along='x', wall='packed_mud'); g.box(85, y + 2, 23, 90, y + 3, 23, 'glass_pane'); g.box(82, y + 1, 27, 82, y + 2, 27, 'air'); g.door(82, y + 1, 27, 'spruce', 'west'); g.set(81, y + 4, 27, 'stone_brick_stairs[facing=north]')
    g.table(86, y + 1, 27, 4, 1, 'spruce'); g.stove(90, y + 1, 31, 'north', 'bricks', 4); g.set(89, y + 1, 31, 'furnace[facing=north,lit=false]'); g.set(90, y + 1, 31, 'smoker[facing=north,lit=false]')
    for x in range(84, 89): g.set(x, y + 3, 31, 'tripwire_hook[facing=north]')
    g.set(92, y + 5, 25, 'moon_lamp'); g.mark('point:empty_kitchen', 80, y + 1, 26); g.mark('item:stair_knocker', 80, y + 1, 29); g.mark('item:loan_slips', 92, y + 1, 30); g.mark('chest:home', 84, y + 1, 31)
    g.mark('point:third_terrace', 68, y + 1, 24)
    for n, (x, k, z) in enumerate(((16, 0, 106), (34, 1, 66), (124, 2, 10))): y1 = H[k] + 1 + (n == 1); g.mark('point:pony_' + ('one', 'two', 'three')[n], x, y1, z); g.mark('mob:moor_pony:1', x + 1, y1, z + 1 if n < 2 else z)
    g.terrace(30, H[1] + 1, 62, 38, 70, 'stone_bricks', 1); g.mark('boss:waymark', 124, y + 1, 18); g.mark('rematch:waymark', 118, y + 1, 7)
    g.railing([(4, y + 1, 3), (110, y + 1, 3)], 'stone_brick_wall')
    # a square with a dry fountain and a bell that has no clapper
    g.fountain(48, H[1] + 1, 52, 3, 'stone_bricks', 'air', 'smooth_stone'); g.box(26, y + 1, 16, 27, y + 12, 17, 'stone_bricks'); g.box(30, y + 1, 16, 31, y + 12, 17, 'stone_bricks'); g.box(26, y + 12, 16, 31, y + 13, 17, 'stone_bricks'); g.set(28, y + 11, 16, 'bell[attachment=ceiling,facing=north]'); g.set(29, y + 11, 17, 'chain')
    for x, k, z in ((12, 0, 86), (54, 0, 92), (90, 0, 86), (120, 0, 90), (20, 1, 50), (80, 1, 50), (112, 1, 54), (50, 2, 20), (100, 2, 16)): post_lamp(g, x, H[k] + 1, z, 3)
    for x, k, z in ((58, 0, 104), (80, 0, 100), (126, 0, 100), (58, 1, 60), (128, 1, 46), (10, 2, 30), (56, 2, 8), (130, 2, 28)): g.tree(x, H[k] + 1, z, 'oak' if x % 3 else 'dead', 7)
    for _ in range(420):
        x, z = 4 + int(g.rng.random() * 128), 4 + int(g.rng.random() * 104); k = 0 if z > 73 else 1 if z > 37 else 2
        if (g.get(x, H[k], z) or '').startswith(('grass', 'podzol', 'moss')): g.soft(x, H[k] + 1, z, ('heather', 'short_grass', 'fern', 'heather')[int(g.rng.random() * 4)])
    staple(g, 0, 94, G, 14, 18); staple(g, 122, 60, H[1], 14, 16)


@build('unclaimed', size=(168, 112, 148), base=(84, 16, 74))
def unclaimed(g):
    G = 16; g.paste(wide(unclaimed_, (136, 74, 112), (68, 16, 56), 5, g.seed), 84, G, 74); T = G + 18; cx, cz = 84, 28
    # a church with a clock on every side and hands on none
    g.tower(cx, T + 1, cz, 7, 46, mix(('stone_bricks', 5), ('andesite', 2), ('mossy_stone_bricks', 1), ('tuff_bricks', 2)), 'deepslate_tiles', floors=8, trim='polished_andesite', floor='spruce_planks', door='south')
    for f, (a, b) in {'south': (0, 8), 'north': (0, -8), 'east': (8, 0), 'west': (-8, 0)}.items():
        ax = 'z' if a == 0 else 'x'; g.where(cx + a - 5, T + 32, cz + b - 5, cx + a + 5, T + 44, cz + b + 5, lambda X, Y, Z: (np.hypot((X - cx) if a == 0 else (Z - cz), Y - T - 38) < 4.6) & ((Z == cz + b) if a == 0 else (X == cx + a)), 'ochre_froglight[axis=y]'); g.ring(cx + a, T + 38, cz + b, 5, 'polished_andesite', 1, axis=ax); g.set(cx + a, T + 38, cz + b, 'gold_block')
        for q in range(0, 360, 90): u = round(3.6 * math.cos(math.radians(q))); v = round(3.6 * math.sin(math.radians(q))); g.set(cx + a + (u if a == 0 else 0), T + 38 + v, cz + b + (u if b == 0 else 0), 'gold_block')
    for a in range(0, 360, 45): q = math.radians(a + 22); g.buttress(cx + round(math.cos(q) * 8), T + 1, cz + round(math.sin(q) * 8), 16, 'stone_bricks', 'south' if math.sin(q) > 0 else 'north', 3)
    g.mark('chest:vault', cx + 2, T + 48, cz + 4); g.mark('sign:The time is on loan', cx + 5, T + 1, cz + 10)
    for x in range(48, 150, 26): stitch(g, (x, G, 142), (x + 3, G, 122), 11, 2.6)
    for z in (100, 122): stitch(g, (6, G, z), (24, G, z + 3), 10, 2.4); stitch(g, (162, G, z), (144, G, z + 3), 10, 2.4)
    for x, z in ((26, 70), (128, 44)): staple(g, x, z, G + 9, 26, 24, 'x', 4, mix((IRON, 3), ('staple_rust', 2)))


def harbour_hall(g, x0, z0, x1, z1, G):
    """Arrivals, departures and herring, under a roof like a ship that lies on its face."""
    cx, cz, R, top = (x0 + x1) // 2, (z0 + z1) / 2, (z1 - z0) / 2 + .5, G + 9; hull = lambda Y, Z: np.hypot(Z - cz, Y - top)
    g.hollow(x0, G, z0, x1, top, z1, 'bricks', floor='dust_brick', roof='bricks'); g.floor(x0 + 1, G, z0 + 1, x1 - 1, z1 - 1, 'dust_brick', border='brass', checker='calcite'); g.box(x0 + 1, G + 1, z0 + 1, x1 - 1, top + 12, z1 - 1, 'air')
    g.where(x0, top, z0 - 1, x1, top + 13, z1 + 1, lambda X, Y, Z: abs(hull(Y, Z) - R) < .75, 'district_roof'); g.where(x0, top, z0 - 1, x1, top + 13, z1 + 1, lambda X, Y, Z: (abs(hull(Y, Z) - R) < .75) & (abs(Z - cz) < 3) & ((X - x0) % 6 > 0), 'hall_glass')
    g.where(x0, top, z0, x1, top + 13, z1, lambda X, Y, Z: ((X == x0) | (X == x1)) & (hull(Y, Z) < R - .7), 'lit_window'); g.where(x0, top, z0, x1, top + 13, z1, lambda X, Y, Z: ((X == x0) | (X == x1)) & (hull(Y, Z) < R - .7) & (((Z - round(cz)) % 4 == 0) | ((Y - top) % 4 == 0)), IRON)
    for x in range(x0, x1 + 1, 6): g.where(x, G + 1, z0 - 2, x, top + 14, z1 + 2, lambda X, Y, Z: np.where(Y < top, (Z == z1 + 1) | (Z == z0 - 1), abs(hull(Y, Z) - R - 1) < .75), 'staple_dark'); g.hanging_lamp(x, top + 9, round(cz), 4, 'moon_lamp') if x0 < x < x1 else None
    for i, x in enumerate(range(x0 + 3, x1, 6)):
        if i % 2: g.arch(x, G + 1, z1, 5, 7, 'brass', 'south', deep=1); g.set(x, G + 9, z1, 'moon_lamp')
        else: g.box(x - 1, G + 3, z1, x + 1, G + 7, z1, 'lit_window'); g.box(x, G + 3, z1, x, G + 7, z1, IRON)
        g.box(x - 1, G + 5, z0, x + 1, G + 7, z0, 'lit_window')
    # a turret for a clock that goes by the tide
    y = top + round(R); g.box(cx - 3, y - 1, round(cz) - 3, cx + 3, y + 7, round(cz) + 3, 'bricks'); g.hip(cx - 3, y + 8, round(cz) - 3, cx + 3, round(cz) + 3, 'waxed_cut_copper', pitch=1.6); g.box(cx, y + 15, round(cz), cx, y + 18, round(cz), 'brass')
    for a, b in ((0, 1), (0, -1), (1, 0), (-1, 0)): g.where(cx - 4, y + 1, round(cz) - 4, cx + 4, y + 7, round(cz) + 4, lambda X, Y, Z: (np.hypot((X - cx) if b else (Z - round(cz)), Y - y - 4) < 2.6) & ((Z == round(cz) + 3 * b) if b else (X == cx + 3 * a)), 'ochre_froglight[axis=y]'); g.set(cx + 3 * a, y + 4, round(cz) + 3 * b, 'polished_blackstone'); g.set(cx + 3 * a, y + 5, round(cz) + 3 * b, 'polished_blackstone')
    # boats under the roof, fish under the boats
    for x in (x0 + 8, x1 - 8): g.box(x - 4, top + 1, round(cz) - 4, x + 4, top + 1, round(cz) - 3, 'spruce_planks'); [g.box(x - 4, top + 2, z, x + 4, top + 2, z, 'yellow_wool') for z in (round(cz) - 5, round(cz) - 2)]; [g.box(x + a, top + 2, round(cz) - 3, x + a, top + 7, round(cz) - 3, 'chain') for a in (-3, 3)]
    for i, x in enumerate((x0 + 6, x0 + 13, x0 + 20)): g.market_stall(x, G + 1, z0 + 7, 'south', (('light_blue', 'white'), ('yellow', 'white'), ('orange', 'white'))[i], 'spruce', goods=('barrel[facing=up]', 'dried_kelp_block', 'prismarine', 'barrel[facing=up]'))
    g.box(x1 - 5, G + 1, z0 + 2, x1 - 5, G + 1, z0 + 12, 'spruce_planks'); g.shelf(x1 - 1, G + 1, z0 + 7, 9, 4, 'west', 'filing_drawer'); g.set(x1 - 5, G + 2, z0 + 4, 'lantern'); g.set(x1 - 5, G + 2, z0 + 9, 'brass_weight'); g.crates(x0 + 3, G + 1, z0 + 3, 7); [g.chair(x, G + 1, round(cz) + 4, 'south', 'spruce') for x in range(cx - 4, cx + 6, 2)]
    g.box(cx - 4, G + 3, z0 + 1, cx + 4, G + 4, z0 + 1, 'black_concrete'); g.mark('sign:Arrivals: the tide. Departures: also the tide', cx, G + 1, z0 + 2); g.mark('chest:boat', x1 - 2, G + 1, z0 + 3); g.mark('chest:office', x0 + 2, G + 1, z1 - 2); g.mark('item:loan_slips', cx + 6, G + 1, z0 + 3)


def quay(g, G):
    """Two terraces of people who came for one summer, a hall, and the gate to the pier."""
    walls = ('light_blue_terracotta', 'orange_terracotta', 'white_terracotta', 'filing_drawer', 'pink_terracotta')
    for x0, x1, z1, h, sx in ((2, 22, 12, 3, 7), (61, 77, 13, 2, 69)):
        g.box(x0, G + 1, 2, x1, G + h, z1, 'moon_core'); g.floor(x0, G + h, 2, x1, z1, 'dust_brick', border='office_tile'); g.walls(x0, G + 1, 2, x1, G + h - 1, z1, 'stone_bricks'); g.box(x0, G + h + 1, z1, x1, G + h + 1, z1, 'dust_brick_wall'); g.box(sx - 2, G + h + 1, z1, sx + 2, G + h + 1, z1, 'air')
        for k in range(h): g.box(sx - 2, G + 1, z1 + h - k, sx + 2, G + k, z1 + h - k, 'dust_brick') if k else None; g.box(sx - 2, G + 1 + k, z1 + h - k, sx + 2, G + 1 + k, z1 + h - k, 'dust_brick_stairs[facing=north]')
        for x in range(x0 + 1, x1, 5): abs(x - sx) > 3 and g.set(x, G + 1, z1, 'moon_lamp')
    for i, (x0, x1, z1, h, k) in enumerate(((3, 11, 9, 3, 3), (13, 21, 9, 3, 4), (32, 42, 9, 0, 3), (62, 68, 10, 2, 4), (70, 76, 10, 2, 3))):
        cabinet(g, x0, 2, x1, z1, G + h, k, 'south', fh=4, wall=walls[i])
        for n in range(k): g.set(x1 - 1, G + h + 1 + 4 * n, 3, 'barrel[facing=up]'); g.bed(x1 - 1, G + h + 1 + 4 * n, 5, 'south', ('yellow', 'light_blue', 'red')[(i + n) % 3], 'spruce', side=False); g.set(x0 + 1, G + h + 1 + 4 * n, z1 - 1, 'crafting_table')
        if i in (1, 3): g.mark('chest:home', x0 + 3, G + h + 1 + 4 * (k - 1), 3)
    harbour_hall(g, 99, 3, 129, 24, G)
    for z in (16, 21): garland(g, 61, 77, G + 6, z)
    for x, z in ((16, 29), (46, 34), (78, 31), (98, 30), (61, 27)): mast(g, x, G + 1, z, 10)
    for x in (61, 71): g.box(x, G + 1, 34, x, G + 9, 35, 'staple_dark'); g.set(x, G + 10, 34, 'moon_lamp'); g.set(x, G + 10, 35, 'moon_lamp')
    g.box(61, G + 9, 34, 71, G + 9, 35, IRON); g.box(66, G + 10, 34, 66, G + 12, 35, 'brass'); g.set(66, G + 8, 34, 'bell[attachment=ceiling,facing=north]'); [g.set(x, G + 8, 35, 'lantern[hanging=true]') for x in (63, 65, 67, 69)]
    for x in range(8, 128, 12): x not in (68, 80) and (g.cyl(x, G + 1, 35, 1, 1, 'staple_dark'), g.set(x, G + 2, 35, 'staple_bright'), g.set(x + 1, G + 1, 35, 'hawser[axis=x]'))
    g.box(83, G - 5, 34, 88, G, 36, 'dust_brick')
    for k in range(2): g.box(83, G - k, 35 + k, 88, G, 35 + k, 'air'); g.box(83, G - 1 - k, 35 + k, 88, G - 1 - k, 35 + k, 'dust_brick_stairs[facing=north]')


# --- District Five: the upright harbour -------------------------------------------------------------------------------
def harbour_(g):
    G = 50; S = G - 2; edge = 104  # S: the sea's surface. At z = edge it bends down and hangs
    g.box(0, G + 1, 0, 131, 88, 131, 'air'); g.box(0, 2, edge + 3, 131, G, 131, 'air')
    g.box(2, 20, 2, 129, G - 1, 36, 'moon_core'); g.box(0, 6, 37, 131, S - 12, edge - 1, 'moon_core'); g.floor(2, G, 2, 129, 36, mix(('dust_brick', 4), ('spruce_planks', 1), ('smooth_stone', 2)), border=IRON); g.box(2, S - 11, 36, 129, G - 1, 36, IRON)
    g.box(0, S - 12, 37, 131, S - 12, edge - 1, mix(('sand', 4), ('gravel', 1), ('clay', 1))); g.box(0, S - 11, 37, 131, S, edge - 1, 'water'); g.box(0, S + 1, 37, 131, G, edge + 2, 'air')
    for x in (0, 131): g.box(x, S - 12, 37, x, S, edge, 'harbour_glass')
    # the bend and the hanging wall: glass skin over glass, ragged at its lower end
    n = lambda X: 5 * np.sin(X * .13) + 3 * np.sin(X * .31 + 2)
    g.where(0, 4, edge, 131, S, edge + 4, lambda X, Y, Z: (np.hypot(np.maximum(0, Y - S + 5), Z - edge) <= 5.2) & (Y > 12 + n(X) + (Z - edge) * 2), 'harbour_glass')
    g.where(0, 4, edge, 131, S, edge + 5, lambda X, Y, Z: ((X * 3 + Y * 7 + (X * Y) % 5) % 23 < 2) & (np.hypot(np.maximum(0, Y - S + 5), Z - edge) <= 5.2) & (Y > 14 + n(X)), 'sea_lantern')
    for x in range(3, 130, 7): g.box(x, 4 + (x * 5) % 9, edge + 1 + x % 3, x, 13 + int(n(x)), edge + 1 + x % 3, 'blue_stained_glass')
    for x, y, s, k in ((26, 34, 'white_wool', 24), (66, 26, 'orange_wool', 28), (106, 36, 'light_blue_wool', 22)):  # ships that sail down the wall: their masts point south
        boat(lambda u, v, w, m, x=x, y=y, k=k: g.set(x + w, y - u + k // 2, edge + 4 + v, m), k, s)
    # quay, piers, moored boats and planks: Old Fathom's arena
    g.bridge((66, G, 36), (66, G, 98), 'spruce_planks', 5, None); [g.box(x, S - 11, z, x, G - 1, z, 'spruce_log') for x in (64, 68) for z in range(42, 98, 8)]; [post_lamp(g, x, G + 1, z, 3) for x, z in ((63, 48), (69, 62), (63, 76), (69, 90))]
    g.box(56, G, 92, 76, G, 98, 'spruce_planks'); g.mark('point:sea_end', 66, G + 1, 95); g.mark('boss:fathom', 88, S + 3, 74); g.mark('rematch:fathom', 60, G + 1, 96)
    for x, z in ((82, 58), (96, 66), (94, 92), (106, 82), (48, 62), (38, 78), (52, 86), (30, 58)): g.box(x - 3, S + 1, z - 3, x + 3, S + 1, z + 3, 'spruce_slab[type=bottom]'); g.box(x - 1, S + 1, z - 1, x + 1, S + 1, z + 1, 'spruce_planks'); g.set(x + 3, S + 2, z + 3, 'lantern'); [g.box(x + a, S - 11, z + b, x + a, S, z + b, 'spruce_log') for a, b in ((-2, -2), (2, 2))]
    g.set(56, G + 1, 98, 'copier'); g.set(52, S + 2, 86, 'copier'); g.set(82, S + 2, 58, 'anchor_post'); g.set(48, S + 2, 62, 'anchor_post'); g.set(94, S + 2, 92, 'brass_weight'); g.set(62, G + 1, 94, 'anchor_post')
    for x, z, k, s in ((12, 48, 24, 'white_wool'), (96, 46, 26, 'red_wool')): boat(upright(g, x, S - 2, z), k, s); g.mark('chest:boat', x + 7, S + 2, z); [g.box(x + a, S - 11, z, x + a, S - 3, z, 'spruce_log') for a in (6, k - 7)]
    for x in (18, 108): g.bridge((x, G, 36), (x, G, 43), 'spruce_planks', 3, None)
    # the far shore, painted on a wall at the western end
    for z in range(44, 100):
        hill = 9 + round(3 * math.sin(z * .17) + 2 * math.sin(z * .41)); g.box(3, S - 11, z, 3, S, z, IRON)
        for y in range(S + 1, S + 27):
            h = y - S; m = 'light_blue_wool' if h > hill + 6 else 'white_wool' if h > hill + 4 and z % 9 < 5 else 'light_blue_wool' if h > hill else 'green_wool' if h > 4 else 'yellow_wool' if h > 2 else 'cyan_wool'; g.set(3, y, z, m)
        if z % 7 < 4 and h: [g.set(3, S + 5 + j, z, 'white_concrete' if j < 3 else 'red_wool') for j in range(4 if z % 7 in (1, 2) else 3)]
        if z % 7 == 1: g.set(3, S + 6, z, 'shroomlight')
        if z % 8 == 0: g.box(2, S + 1, z, 2, S + 26, z, 'spruce_log'); g.line((2, S + 20, z), (0, S + 1, z), 'spruce_log')
    g.set(3, S + 6, 72, 'orange_wool'); g.box(4, S + 1, 40, 8, S + 1, 100, 'spruce_planks'); g.bridge((8, S + 1, 42), (8, G, 36), 'spruce_planks', 3, None); g.box(5, S + 2, 36, 11, G + 3, 41, 'air'); g.box(5, S + 1, 37, 11, S + 1, 41, 'spruce_planks'); g.stairs(8, S + 2, 38, 1, 'spruce_planks', 'north', 3); g.mark('point:painted_shore', 6, S + 2, 70); g.mark('sign:Far shore. Please do not touch, it is wet', 6, S + 2, 60); [g.set(6, S + 2, z, 'lantern') for z in (48, 82, 96)]; g.mark('item:loan_slips', 5, S + 2, 98)
    # on the quay: a lighthouse that leans, the harbourmaster, net loft, cranes without hooks
    for k in range(30): r = 5 - k // 9; g.tube(24 + k // 5, G + 1 + k, 18, r, 1, 'white_concrete' if k // 5 % 2 else 'red_concrete', inside='air')
    g.disc(24, G, 18, 5, 'spruce_planks'); g.arch(24, G + 1, 23, 1, 3, 'dust_brick', 'south', deep=2); g.box(29, G + 31, 17, 31, G + 33, 19, 'moon_lamp'); g.disc(30, G + 30, 18, 4, IRON); g.cone(30, G + 34, 18, 3, 4, IRON); g.set(24, G + 1, 15, 'down_up'); g.set(24, G + 4, 21, 'moon_lamp'); g.mark('chest:boat', 22, G + 1, 17); [g.set(a, G + 31, b, 'iron_bars') for a, b in ((26, 18), (34, 18), (30, 14), (30, 22), (27, 15), (33, 15), (27, 21), (33, 21))]
    g.house(46, G, 10, 60, 22, 5, 'light_blue_terracotta', 'stripped_spruce_log', 'dark_prismarine', 'cobblestone', 'spruce_planks', 'south', glass='lit_window'); g.mark('npc:ster', 53, G + 1, 27); g.chair(55, G + 1, 27, 'south', 'spruce'); g.mark('chest:boat', 48, G + 1, 12)
    g.house(78, G, 8, 96, 22, 7, 'spruce_planks', 'stripped_oak_log', 'dark_oak_planks', 'cobblestone', 'spruce_planks', 'south', glass='lit_window'); g.mark('chest:home', 80, G + 1, 10); [g.box(x, G + 1, 28, x, G + 4, 28, 'spruce_fence') for x in (80, 88, 96)]; g.box(80, G + 4, 28, 96, G + 4, 28, 'spruce_fence'); g.box(81, G + 2, 28, 95, G + 3, 28, 'cobweb')
    for x in (40, 72, 118): g.box(x, G + 1, 30, x + 1, G + 16, 31, IRON); g.box(x, G + 16, 26, x + 1, G + 17, 48, IRON); g.line((x, G + 10, 32), (x, G + 16, 40), 'girder'); g.box(x, G + 8, 47, x, G + 15, 47, 'chain')
    for x, z in ((36, 33), (90, 33), (10, 20)): post_lamp(g, x, G + 1, z)
    speaker(g, 60, G + 1, 33); g.set(60, G, 30, 'scale_light'); g.mark('point:pale_end', 60, G + 1, 30); g.mark('sign:Pale plate: one stone or less', 60, G + 1, 28); g.crates(112, G + 1, 31, 8, spread=2); g.barrels(34, G + 1, 28, 5)
    quay(g, G)
    # what the sea keeps under the quay. Low tide opens it, stones on your feet do too
    g.box(28, S - 11, 30, 32, S - 8, 36, 'air'); g.box(28, S - 12, 28, 32, S - 12, 36, 'tide_mark'); g.box(26, S - 3, 8, 36, S, 21, 'air'); g.walls(25, S - 4, 7, 37, S + 1, 22, 'dust_brick'); g.floor(26, S - 4, 8, 36, 21, 'spruce_planks')
    g.box(28, S - 11, 22, 32, S, 31, 'air'); g.stairs(30, S - 11, 30, 8, 'dust_brick', 'north', 5); g.box(28, S - 3, 21, 32, S, 23, 'air'); g.box(28, S - 4, 21, 32, S - 4, 23, 'spruce_planks')
    g.chair(31, S - 3, 11, 'south', 'spruce'); g.set(33, S - 3, 11, 'lantern'); g.box(27, S - 1, 8, 35, S - 1, 8, 'cobweb'); g.box(27, S - 3, 9, 27, S - 2, 12, 'barrel'); g.mark('chest:vault', 34, S - 3, 18); g.mark('chest:boat', 27, S - 3, 18); g.set(30, S, 14, 'moon_lamp'); g.mark('point:low_room', 30, S - 3, 14); g.mark('sign:He was mending a net. He is still nearly done', 29, S - 3, 10); g.mark('item:loan_slips', 35, S - 3, 9)
    for x, z, h in ((20, 60, 6), (44, 74, 7), (100, 72, 6), (112, 60, 5), (74, 50, 5)): g.cone(x, S - 11, z, 5, h, mix(('prismarine', 3), ('moon_core', 2), ('tide_mark', 1))); x == 44 and g.mark('mob:staple_beetle:1', x + 6, S - 11, z)
    for x in range(8, 126, 6): z = 40 + (x * 7) % 60; g.box(x, S - 11, z, x, S - 9 + x % 3, z, 'kelp_plant'); g.set(x + 2, S - 11, z + 3, 'sea_pickle[pickles=3,waterlogged=true]')
    for x in (40, 100): g.ladder(x, S - 11, 37, 14, 'south')
    for x in (2, 129): g.box(x, S - 8, 37, x, S - 8, 103, 'tide_mark')
    g.mark('point:sea_a', 1, S, 37); g.mark('point:sea_b', 130, S, 103)
    # The engine lets floors fray where a building ends. These make the sea a part of it, or earth would grow on quay and rafts.
    for x in range(5, 130, 8): [g.soft(x, G + 1, z, 'light[level=8]') for z in range(41, 114, 8)]
    # the regatta: a jetty with crates, and eight rings over the sea and the drop
    g.bridge((122, G, 36), (122, G, 54), 'spruce_planks', 5, 'spruce_fence'); g.box(119, G + 1, 53, 125, G + 2, 56, 'air'); g.box(120, G, 55, 124, G, 56, 'spruce_planks'); g.set(121, G + 1, 55, 'drift_crate'); g.set(123, G + 1, 55, 'drift_crate'); g.mark('point:regatta', 122, G + 1, 50); g.mark('sign:Regatta. Eight rings, ninety seconds', 119, G + 1, 40)
    for i, (x, y, z, a) in enumerate(((112, G + 6, 74, 'z'), (92, G + 12, 96, 'x'), (70, G + 5, 112, 'x'), (50, G - 10, 118, 'x'), (32, G - 2, 122, 'x'), (18, G + 14, 108, 'z'), (34, G + 20, 84, 'x'), (66, G + 12, 66, 'x'))):
        g.ring(x, y, z, 5, 'brass', 1, axis=a); g.set(x, y + 5, z, 'moon_lamp'); g.mark(f'point:ring_{i + 1}', x, y, z)


@build('harbour', size=(190, 156, 150), base=(66, 50, 40))
def harbour(g):
    G = 50; o = Grid((132, 92, 132), (66, 50, 40), seed=g.seed); harbour_(o); g.paste(o, 66, G, 40); T = G + 9
    # the cliff: it leans out over the missing half of the sea, and on its lip stands the light
    g.box(132, 2, 92, 189, G, 149, 'air'); lip = lambda X, Z: 128 - ((X - 156) / 9.) ** 2 + 3 * g.noise(X, Z, 6, 2)
    g.where(130, 4, 30, 188, T, 140, lambda X, Y, Z: (Z < lip(X, Z) - np.clip(T - 4 - Y, 0, 99) ** 1.25 * .62) & (abs(X - 157) < 25 + 3 * g.noise(Y, Z, 7, 5)) & (Z > 38 + 3 * g.noise(X, Y, 8, 1)) & (Y <= T - np.clip(62 - Z, 0, 99) * .4), mix(('moon_core', 6), ('calcite', 2), ('andesite', 2), ('crack_stone', 1)))
    top = lambda x, z: next((y for y in range(T + 2, 4, -1) if g.get(x, y, z) not in (None, 'air', '')), G)
    g.where(130, G - 2, 30, 188, T, 140, lambda X, Y, Z: (Z < lip(X, Z) - np.clip(T - 4 - Y, 0, 99) ** 1.25 * .62) & (abs(X - 157) < 25 + 3 * g.noise(Y, Z, 7, 5)) & (Z > 38 + 3 * g.noise(X, Y, 8, 1)) & (Y > T - 1 - np.clip(62 - Z, 0, 99) * .4) & (Y <= T - np.clip(62 - Z, 0, 99) * .4), mix(('sewn_turf', 5), ('moss_block', 1), ('coarse_dirt', 1)))
    cx, cz = 157, 112
    for k in range(64):
        r = 7.4 - k * .05; y = T + 1 + k; g.tube(cx, y, cz, round(r), 1, ('white_concrete', 'white_concrete', 'white_terracotta')[k % 3] if k // 8 % 2 else ('red_concrete', 'red_concrete', 'red_terracotta')[k % 3], inside='air')
    for k in range(0, 64, 8): g.disc(cx, T + k, cz, 6 - k // 26, 'spruce_planks') if k else g.disc(cx, T, cz, 8, 'dust_brick'); g.set(cx + 3, T + k + 6, cz + 3, 'moon_lamp'); [g.box(cx + a, T + k + 3, cz + b, cx + a, T + k + 4, cz + b, 'light_blue_stained_glass') for a, b in ((7 - (k > 24), 0), (-7 + (k > 24), 0), (0, 7 - (k > 24)))] if k < 56 else None
    g.spiral(cx, T + 1, cz, 4, 63, 'spruce_planks', IRON); g.arch(cx, T + 1, cz - 7, 3, 4, 'dust_brick', 'north', deep=3); L = T + 64
    g.disc(cx, L, cz, 9, IRON); g.where(cx - 4, L, cz - 4, cx + 4, L, cz + 4, lambda X, Y, Z: (np.hypot(X - cx, Z - cz) < 4.3) & ((X - cx) * math.cos(63 * 2 * math.pi / 9) + (Z - cz) * math.sin(63 * 2 * math.pi / 9) > -1.5) & (np.hypot(X - cx, Z - cz) > .5), 'air'); g.ring(cx, L + 1, cz, 9, 'iron_bars', 1); g.tube(cx, L + 1, cz, 6, 6, 'yellow_stained_glass', inside='air'); [g.box(cx + a, L + 1, cz + b, cx + a, L + 6, cz + b, IRON) for a, b in ((6, 0), (-6, 0), (0, 6), (0, -6), (4, 4), (-4, 4), (4, -4), (-4, -4))]
    g.box(cx - 2, L + 1, cz - 6, cx + 2, L + 3, cz - 5, 'air'); g.sphere(cx, L + 4, cz + 3, 2, 'moon_lamp'); g.disc(cx, L + 7, cz, 8, 'staple_dark'); g.dome(cx, L + 8, cz, 6, 'red_terracotta', inside=None); g.box(cx, L + 14, cz, cx, L + 20, cz, 'brass'); g.mark('chest:vault', cx + 7, L + 1, cz + 3); g.mark('point:light', cx, L + 1, cz + 8); g.mark('sign:Keep it lit. Nobody can see it, but keep it lit', cx - 7, L + 1, cz + 3)
    # the keeper's house, half of it over the edge, and the way up from the quay
    g.house(cx - 20, T, 78, cx - 9, 88, 5, 'white_terracotta', 'stripped_spruce_log', 'district_roof', 'cobblestone', 'spruce_planks', 'east', glass='lit_window'); g.mark('chest:home', cx - 18, T + 1, 80); g.path([(cx - 8, T, 83), (cx, T, 90), (cx, T, 104)], mix(('dirt_path', 4), ('gravel', 2)), 3)
    g.box(130, G, 24, 162, G, 40, mix(('dust_brick', 4), ('spruce_planks', 1))); g.box(131, G + 1, 24, 160, G + 6, 40, 'air')
    for k in range(9): g.box(154, G + 1, 40 + k * 3, 160, G + 1 + k, 42 + k * 3, 'dust_brick'); g.box(154, G + 2 + k, 40 + k * 3, 160, G + 6 + k, 42 + k * 3, 'air'); g.box(154, G + 1 + k, 40 + k * 3, 160, G + 1 + k, 40 + k * 3, 'dust_brick_slab[type=bottom]') if k else None
    for x, z in ((150, 70), (168, 76), (172, 96), (142, 98), (166, 60)): g.tree(x, top(x, z) + 1, z, 'oak' if x % 2 else 'birch', 7)
    for _ in range(140): x, z = 134 + int(g.rng.random() * 46), 60 + int(g.rng.random() * 62); y = top(x, z); (g.get(x, y, z) or '').startswith(('sewn', 'moss')) and g.soft(x, y + 1, z, ('short_grass', 'fern', 'cornflower', 'heather')[int(g.rng.random() * 4)])
    g.box(cx - 2, T, 120, cx + 2, T, 134, 'spruce_planks'); g.railing([(cx - 2, T + 1, 121), (cx - 2, T + 1, 134)], 'spruce_fence'); g.railing([(cx + 2, T + 1, 121), (cx + 2, T + 1, 134)], 'spruce_fence'); g.railing([(cx - 1, T + 1, 134), (cx + 1, T + 1, 134)], 'spruce_fence'); g.set(cx, T + 1, 133, 'lantern'); g.mark('item:loan_slips', cx + 1, T + 1, 132)
    # what holds the cliff up: one rope, and it knows
    for x in (46, 86, 124): g.cone(x, 2, 113, 5, 4, 'moon_core'); g.set(x, 5, 113, 'down_up')
    rope(g, [(cx + 18, T + 4, 96), (cx + 24, G - 18, 122), (cx + 10, 6, 126)], 2.6, 0); staple(g, 176, 62, G - 2, 24, 30, 'z', 4, mix((IRON, 3), ('staple_rust', 1)))


# --- the Cutting Yard -------------------------------------------------------------------------------------------------
def yard_(g):
    G = 20; g.box(2, G + 1, 2, 121, 60, 121, 'air'); g.box(2, 2, 2, 121, G - 1, 121, 'moon_core'); g.floor(2, G, 2, 121, 121, mix(('moon_core', 8), ('moon_dust', 1)))
    for a in range(20, 105, 14): g.box(a, G, 20, a, G, 104, 'white_concrete'); g.box(20, G, a, 104, G, a, 'white_concrete')
    for r in (16, 17, 18): g.walls(r, G, r, 124 - r, G, 124 - r, 'office_tile')
    # square holes where countries were, each in its iron frame, with a down that points up to get out again
    for x0, z0, s in ((4, 34, 11), (4, 70, 11), (108, 26, 12), (108, 60, 12), (30, 3, 11), (74, 108, 12), (34, 108, 11)):
        g.box(x0, 4, z0, x0 + s, G, z0 + s, 'air'); g.walls(x0 - 1, 4, z0 - 1, x0 + s + 1, G, z0 + s + 1, 'cut_edge'); g.walls(x0 - 1, G, z0 - 1, x0 + s + 1, G + 1, z0 + s + 1, IRON); g.box(x0 + s // 2, G + 1, z0 - 1, x0 + s // 2 + 1, G + 1, z0 - 1, 'air'); g.box(x0, 3, z0, x0 + s, 3, z0 + s, 'moon_dust'); g.set(x0 + 1, 3, z0 + 1, 'down_up'); g.set(x0 + s - 1, 4, z0 + s - 1, 'moon_lamp')
    # slices of land, stacked like bread
    for x, z, n, t in ((86, 6, 4, 'grass_block'), (100, 6, 3, 'sand'), (6, 90, 4, 'grass_block'), (6, 104, 3, 'podzol'), (106, 90, 4, 'snow_block'), (106, 106, 3, 'grass_block')):
        for k in range(n): y = G + 1 + k * 4; j = k % 2; g.box(x + j, y, z + j, x + 10 + j, y + 1, z + 10 + j, 'cut_edge'); g.box(x + j, y + 2, z + j, x + 10 + j, y + 2, z + 10 + j, t); g.box(x + 2, y + 3, z + 2, x + 9, y + 3, z + 2, 'spruce_planks'); g.box(x + 2, y + 3, z + 9, x + 9, y + 3, z + 9, 'spruce_planks')
        g.tree(x + 6, G + n * 4, z + 6, 'oak' if t != 'sand' else 'palm', 5)
    # the shed the machine sleeps in, with rails, and the office where slips come out
    g.box(46, G + 1, 4, 78, G + 20, 5, IRON); g.box(46, G + 1, 4, 47, G + 20, 15, IRON); g.box(77, G + 1, 4, 78, G + 20, 15, IRON); g.gable(46, G + 21, 4, 78, 15, 'office_tile', along='x', pitch=.4, wall=IRON); g.box(48, G + 1, 6, 76, G + 19, 15, 'air')
    for x in (54, 70): g.box(x, G, 6, x, G, 40, 'iron_block')
    for x in range(50, 76, 6): g.set(x, G + 12, 6, 'moon_lamp'); g.ring(x, G + 6, 6, 3, 'iron_block', 1, axis='z')
    g.mark('boss:borrower', 62, G + 1, 58); g.mark('rematch:borrower', 26, G + 1, 24); g.mark('chest:engine', 74, G + 1, 8); g.mark('chest:vault', 50, G + 1, 8); g.mark('item:loan_slips', 62, G + 1, 8); g.mark('sign:Until told to stop', 58, G + 1, 18)
    for x, z in ((24, 24), (100, 24), (24, 100), (100, 100), (52, 104), (72, 104), (22, 62), (102, 62)): mast(g, x, G + 1, z, 13)
    for x, z in ((40, 34), (84, 34), (40, 90), (84, 90)): g.set(x, G + 1, z, 'anchor_post')
    for x, z in ((34, 62), (90, 62)): g.set(x, G + 1, z, 'brass_weight')
    for x, z in ((20, 6), (118, 50)): speaker(g, x, G + 1, z, 8)
    for x, z in ((12, 20), (112, 82)):  # gantries
        g.box(x, G + 1, z, x + 1, G + 24, z + 1, IRON); g.box(x - 6, G + 24, z, x + 8, G + 25, z + 1, 'girder'); g.box(x + 7, G + 12, z, x + 7, G + 23, z, 'chain'); g.box(x + 5, G + 9, z - 2, x + 9, G + 11, z + 2, 'cut_edge'); g.box(x + 5, G + 12, z - 2, x + 9, G + 12, z + 2, 'grass_block')
    staple(g, 0, 56, G, 14, 22); staple(g, 110, 40, G, 14, 22)


@build('cutting_yard', size=(176, 112, 176), base=(88, 20, 88))
def cutting_yard(g):
    G = 20; g.paste(wide(yard_, (124, 64, 124), (62, 20, 62), 9, g.seed), 88, G, 88); M = 26
    # three cranes, each with something in its hand
    X, y = crane(g, 21, G, 66, 56, 51, (9, 14)); g.house(X - 5, y, 61, X + 4, 70, 4, 'white_terracotta', 'dark_oak_log', 'spruce_planks', 'cobblestone', 'oak_planks', 'south', glass='lit_window'); g.mark('chest:home', X - 3, y + 1, 63)
    X, y = crane(g, 155, G, 96, 64, 47, (8, 16), -1); g.tree(X, y + 1, 96, 'oak', 9); g.set(X + 3, y + 1, 98, 'lantern'); g.mark('chest:farm', X - 4, y + 1, 94)
    X, y = crane(g, 118, G, 156, 48, 38, (7, 10), -1); g.tower(X, y + 1, 156, 3, 8, 'cobblestone', 'district_roof', floors=4, door='south'); g.mark('item:loan_slips', X + 5, y + 1, 152)
    # the loose square: a piece of the moon that one staple holds down
    cx, cz = 88, 126
    for x in range(cx - 9, cx + 10):
        for z in range(cz - 9, cz + 10):
            d = math.hypot(x - cx, z - cz)
            if d < 8.6: g.box(x, G - 14, z, x, G, z, 'air'); g.set(x, G - 15, z, 'crack')
            if 8.6 <= d < 9.8: g.box(x, G - 14, z, x, G - 1, z, mix(('moon_core', 3), ('crack_stone', 1))); g.set(x, G, z, 'cut_edge')
            if d < 7.5: n = piece_depth(d); g.set(x, G, z, 'moon_dust'); g.box(x, G - n + 1, z, x, G - 1, z, 'moon_core') if n > 1 else None; g.set(x, G - n, z, 'crack')
    for a in (-6, 6): g.set(cx + a, G - 15, cz + 5, 'down_up')  # beside the piece, or nobody gets out of its hole
    for x, z in ((52, 60), (124, 60), (52, 116), (124, 116)): g.set(x, G + 1, z, 'copier')
    g.mark('point:loose', cx, G + 1, cz); g.box(cx, G + 1, cz, cx, G + 1, cz, 'loose_staple'); g.mark('sign:Do not lean on the staple', cx + 11, G + 1, cz - 3); [g.bridge((cx + a * 10, G, cz + b * 10), (cx + a * 7, G, cz + b * 7), 'spruce_planks', 3, None) for a, b in ((0, -1),)]
    for a in (30, 80, 130):
        stitch(g, (a, G, 6), (a + 4, G, 26), 11, 2.6); stitch(g, (a + 6, G, 170), (a, G, 150), 11, 2.6); stitch(g, (6, G, a), (24, G, a + 4), 11, 2.6); stitch(g, (170, G, a + 10), (152, G, a + 6), 11, 2.6)


def piece_depth(d): return max(1, round(1 + (7.5 - d) * 1.1))


# --- smaller sites ----------------------------------------------------------------------------------------------------
def understaple_(g):
    """Below the quilt: girders, chains, dangling roots, and a red flag."""
    G = 54; g.box(8, 4, 8, 67, 70, 67, 'air'); g.walls(7, 4, 7, 68, G, 68, mix(('moon_core', 5), ('cut_edge', 3))); g.box(7, 2, 7, 68, 3, 68, 'moon_core'); g.walls(6, G, 6, 69, G, 69, IRON)
    for y in (G - 6, G - 22, G - 38):
        for a in range(12, 66, 13): g.box(a, y, 13, a + 1, y, 67, 'girder'); g.box(8, y + 1, a, 67, y + 1, a + 1, 'girder')
    for _ in range(46): x, z = 12 + 13 * int(g.rng.random() * 5) + int(g.rng.random() * 2), 13 + int(g.rng.random() * 54); h = 4 + int(g.rng.random() * 14); y = (G - 7, G - 23, G - 39)[int(g.rng.random() * 3)]; g.box(x, max(5, y - h), z, x, y, z, ('chain', 'chain', 'mangrove_roots')[int(g.rng.random() * 3)])
    # a stair of platforms down the north and west walls
    for i in range(6): y = G - 8 * i; g.ladder(12 + i * 9, y - 8 + 1, 8, 9, 'south'); g.box(10 + i * 9, y - 8, 8, 21 + i * 9, y - 8, 12, IRON); g.box(12 + i * 9, y - 8 + 1, 8, 12 + i * 9, y, 8, 'ladder[facing=south]'); g.set(16 + i * 9, y - 5, 8, 'moon_lamp')
    g.box(10, G, 8, 14, G, 12, IRON); g.set(12, G, 8, 'ladder[facing=south]'); g.set(12, G + 1, 8, 'air'); g.disc(38, 6, 40, 22, IRON); g.ring(38, 6, 40, 22, 'office_tile', 1); g.box(56, 6, 8, 66, 6, 30, IRON); g.cyl(38, 4, 40, 3, 2, 'moon_lamp')
    g.box(38, 7, 24, 39, 26, 25, IRON); g.box(39, 18, 26, 39, 24, 35, 'red_wool'); g.box(39, 20, 28, 39, 22, 33, 'white_wool'); g.mark('point:flag', 41, 7, 28); g.mark('sign:Fourth Expedition', 37, 7, 27); g.mark('boss:seamwright', 38, 7, 48); g.mark('rematch:seamwright', 54, 7, 40); g.mark('chest:vault', 24, 7, 48); g.mark('item:loan_slips', 28, 7, 28); g.set(54, 6, 46, 'down_up'); g.set(24, 7, 34, 'anchor_post'); g.set(50, 7, 28, 'brass_weight')
    for x, z in ((24, 26), (52, 26), (24, 54), (52, 54)): g.box(x, 7, z, x, 14, z, 'girder'); g.set(x, 15, z, 'moon_lamp')
    staple(g, 24, 2, G, 28, 16); staple(g, 24, 71, G, 28, 16); post_lamp(g, 16, G + 1, 5); g.mark('item:loan_slips', 5, G + 1, 20)


@build('understaple', size=(128, 136, 96), base=(64, 54, 48))
def understaple(g):
    G = 54; o = Grid((76, 72, 76), (38, 54, 38), seed=g.seed); understaple_(o)
    o.where(9, 3, 9, 66, 3, 66, lambda X, Y, Z: (abs(np.sin(X * .21 + 1.5 * np.sin(Z * .13))) < .13) | (abs(np.sin(Z * .17 + 1.2 * np.sin(X * .11))) < .1), 'crack'); g.paste(o, 64, G, 48)
    yc = great_staple(g, G, 64, 48, 43, 60, 15, 8, 7); lo = yc - 5
    for s in (-1, 1): x = 64 + s * 43; g.box(x - s * 5, G + 1, 47, x - s * 16, G + 3, 49, 'air'); g.box(x - s * 5, G, 47, x - s * 16, G, 49, 'office_tile')
    g.box(20, G, 47, 22, G, 49, 'down_far'); g.box(20, lo + 1, 46, 29, lo + 4, 50, 'air'); g.box(23, lo, 46, 29, lo, 50, 'spruce_planks'); g.box(28, lo, 44, 100, lo, 52, 'spruce_planks'); [g.set(x, yc + 5, 48, 'moon_lamp') for x in range(34, 98, 12)]; g.mark('chest:vault', 92, lo + 1, 50); g.crates(80, lo + 1, 46, 6); g.bed(70, lo + 1, 51, 'east', 'gray', 'spruce', side=False); g.table(62, lo + 1, 46, 2, 1, 'spruce'); g.mark('mob:staple_beetle:1', 76, lo + 1, 48); g.mark('point:under_crown', 64, lo + 1, 48)
    for x in (50, 78): g.box(x, G - 30, 48, x, yc - 8, 48, 'chain')
    fringe(g, G, 7, 3)


@build('bailiff_ring', size=(46, 26, 46), base=(23, 4, 23))
def bailiff_ring(g):
    G = 4; g.cyl(23, 0, 23, 22, 4, 'moon_core'); g.cyl(23, G + 1, 23, 22, 18, 'air'); g.cyl(23, G, 23, 21, 1, 'dust_brick'); g.ring(23, G, 23, 21, 'brass', 2); g.ring(23, G, 23, 12, 'office_tile', 1); g.disc(23, G, 23, 3, 'brass')
    for a in range(10): q = a * math.pi / 5; x, z = 23 + math.cos(q) * 19, 23 + math.sin(q) * 19; g.box(x, G + 1, z, x, G + 2 + a % 3, z, 'filing_drawer'); g.set(x, G + 3 + a % 3, z, 'moon_lamp' if a % 2 else 'brass_slab[type=bottom]')
    for a in range(20): q = (a + .5) * math.pi / 10; x, z = 23 + math.cos(q) * 21, 23 + math.sin(q) * 21; h = 7 + (a * 5) % 9; z < 40 and (g.box(x, G + 1, z, x, G + h, z, mix(('filing_drawer', 3), ('staple_iron_plate', 1))), g.set(x, G + h + 1, z, 'moon_lamp' if a % 3 == 0 else 'district_roof_slab[type=bottom]'))
    g.box(22, G + 1, 3, 24, G + 14, 4, IRON); g.box(12, G + 14, 3, 34, G + 15, 4, 'brass')
    for x, h in ((12, 6), (34, 9)): g.box(x, G + 15 - h, 3, x, G + 13, 3, 'chain'); g.disc(x, G + 14 - h, 4, 3, 'brass')
    g.mark('boss:bailiff', 23, G + 1, 23); g.mark('rematch:bailiff', 32, G + 1, 34); g.mark('point:bailiff_ring', 23, G + 1, 38); g.mark('sign:Name. District. Weight', 26, G + 1, 40); g.set(12, G + 1, 16, 'copier'); g.set(12, G + 1, 28, 'anchor_post'); g.set(34, G + 1, 28, 'brass_weight'); g.mark('chest:office', 23, G + 1, 7)


def seated(g, f, size, base, soil=None):
    """A small place sits in the ground with a ragged hem and a stitch on every side, not on it like a box."""
    o = Grid(size, base, seed=g.seed); f(o); bx, G, bz = g.base; hx, hz = g.size[0] / 2, g.size[2] / 2
    if soil: g.where(0, 0, 0, g.size[0], G, g.size[2], lambda X, Y, Z: ((abs(X - bx) / hx) ** 4 + (abs(Z - bz) / hz) ** 4) ** .25 + .22 * g.noise(X, Z, 6, 3) + (G - Y) * .05 < .84, soil)
    g.paste(o, bx, G, bz); top = G + 2 if not soil else G
    for a, b in ((1, 0), (-1, 0), (0, -1)): stitch(g, (bx + a * (hx - 2) + b * 5, G, bz + b * (hz - 2) + a * 5), (bx + a * (size[0] / 2 - 2.5) + b * 5, top, bz + b * (size[2] / 2 - 2.5) + a * 5), 4, 1.3, 3)


# --- repeats ----------------------------------------------------------------------------------------------------------
@build('scale_house', size=(37, 28, 41), base=(18, 5, 20))
def scale_house(g): seated(g, scale_house_, (23, 24, 27), (11, 5, 13), mix(('moon_dust', 6), ('moon_core', 1)))
def scale_house_(g):
    """Three rooms: be five, be one, be exactly three."""
    G = 5; g.box(1, 0, 1, 21, G - 1, 25, 'moon_core'); g.hollow(1, G, 1, 21, G + 8, 25, PALE, floor='office_tile', roof=IRON); g.gable(1, G + 9, 1, 21, 25, 'brass', along='z', pitch=.5, wall='dust_brick'); g.arch(11, G + 1, 25, 3, 4, 'brass', 'south')
    for z in (9, 17): g.box(2, G + 1, z, 20, G + 7, z, IRON); g.door(11, G + 1, z, 'iron_door', 'south', frame='brass'); g.window(6, G + 3, z, 2, 2, 'south', 'hall_glass', 'brass', style='flat', sill=False)
    g.set(8, G, 20, 'scale_five'); g.set(4, G + 1, 22, 'brass_weight'); g.set(18, G + 1, 22, 'brass_weight'); g.mark('sign:Five or more, please', 7, G + 1, 19); g.set(8, G, 12, 'scale_light'); g.set(17, G + 1, 12, 'anchor_post'); g.set(4, G + 1, 14, 'anchor_post'); g.mark('sign:One or less, please', 7, G + 1, 11)
    g.box(9, G + 1, 3, 13, G + 1, 5, 'dust_brick'); g.box(10, G + 1, 4, 12, G + 1, 4, 'scale_true'); g.set(11, G + 1, 6, 'dust_brick_slab[type=bottom]'); g.mark('sign:Three. Exactly', 8, G + 1, 6); g.mark('chest:scale', 18, G + 1, 4); g.set(4, G + 1, 4, 'anchor_post'); g.shelf(17, G + 1, 7, 3, 2, 'west', 'filing_drawer')
    for z in (5, 13, 21): g.set(6, G + 8, z, 'moon_lamp'); g.set(16, G + 8, z, 'moon_lamp'); [g.box(x, G + 4, z - 1, x, G + 6, z + 1, 'lit_window') for x in (1, 21)]
    for x in (8, 14): post_lamp(g, x, G + 1, 26, 3)
    g.ring(11, G + 9, 25, 2, 'brass', 1, axis='z'); g.set(11, G + 9, 25, 'moon_lamp')


@build('staple_arch', size=(106, 92, 60), base=(53, 26, 30))
def staple_arch(g):
    """A staple as big as a cathedral, and somebody lives in it."""
    G, cx, cz = 26, 53, 30; yc = great_staple(g, G, cx, cz, 34, 52, 13, 7, 6); lo = yc - 4; W, E = cx - 34, cx + 34
    canyon(g, G, cx, 0, 59, 5, 18, g.seed % 50, 2.2, lifts=(18, 41))
    for z in (12, 47): g.bridge((cx - 11, G, z), (cx + 11, G, z), 'spruce_planks', 3, 'spruce_fence', sag=-1)
    # west leg: falls up. East leg: rungs, for those who do not trust it
    for x, s in ((W, 1), (E, -1)): g.box(x + s * 5, G + 1, cz - 1, x + s * 15, G + 3, cz + 1, 'air'); g.box(x + s * 5, G, cz - 1, x + s * 15, G, cz + 1, 'office_tile')
    g.box(W - 1, G, cz - 1, W + 1, G, cz + 1, 'down_far'); 
    for y in range(G + 10, lo - 3, 11): g.set(W + 4, y, cz, 'moon_lamp'); g.set(E - 4, y, cz, 'moon_lamp')
    g.box(W - 1, lo + 1, cz - 1, W + 6, lo + 3, cz + 1, 'air'); g.box(W + 2, lo, cz - 1, W + 5, lo, cz + 1, 'spruce_planks')
    g.box(cx - 30, lo, cz - 3, cx + 30, lo, cz + 3, 'spruce_planks'); g.box(E - 4, lo, cz - 3, E + 1, lo, cz + 1, 'spruce_planks'); g.box(E - 4, lo + 1, cz - 3, E - 1, lo + 3, cz + 1, 'air'); g.ladder(E - 2, G + 1, cz - 3, lo - G + 1, 'south'); g.box(E - 2, G + 1, cz - 4, E - 2, lo, cz - 4, 'staple_dark')
    for x in range(cx - 26, cx + 27, 13): g.set(x, yc + 4, cz, 'moon_lamp'); g.crates(x + 4, lo + 1, cz + 2, 3); g.shelf(x, lo + 1, cz - 3, 3, 2, 'south', 'filing_drawer')
    g.table(cx, lo + 1, cz + 2, 2, 1, 'spruce'); g.bed(cx + 9, lo + 1, cz + 2, 'east', 'yellow', 'spruce', side=False); g.stove(cx - 8, lo + 1, cz - 3, 'south', 'bricks', 3); g.mark('chest:vault', cx - 14, lo + 1, cz + 2); g.mark('mob:staple_beetle:1', cx, G + 1, cz + 20); g.mark('mob:staple_beetle:1', cx - 20, lo + 1, cz)
    g.ladder(cx + 14, lo + 1, cz + 2, yc + 7 - lo, 'north'); g.box(cx + 14, lo + 1, cz + 3, cx + 14, yc + 7, cz + 3, IRON); g.set(cx + 14, yc + 7, cz + 2, 'ladder[facing=north]'); g.railing([(cx - 28, yc + 8, cz - 4), (cx + 28, yc + 8, cz - 4)], 'iron_bars'); g.railing([(cx - 28, yc + 8, cz + 4), (cx + 28, yc + 8, cz + 4)], 'iron_bars'); g.chair(cx - 3, yc + 8, cz, 'south', 'spruce'); g.set(cx - 4, yc + 8, cz, 'lantern'); g.mark('chest:engine', cx - 24, yc + 8, cz)
    for x in (cx - 16, cx + 16): g.box(x, lo - 14, cz, x, yc - 7, cz, 'chain'); g.box(x - 2, lo - 17, cz - 2, x + 2, lo - 15, cz + 2, 'sewn_soil'); g.box(x - 2, lo - 14, cz - 2, x + 2, lo - 14, cz + 2, 'sewn_turf'); g.tree(x, lo - 13, cz + 1, 'birch', 5) if x < cx else g.set(x + 1, lo - 13, cz, 'lantern')
    fringe(g, G, 6, 4)


@build('stray_plot', size=(39, 30, 39), base=(19, 8, 19))
def stray_plot(g): seated(g, stray_plot_, (27, 30, 27), (13, 8, 13))
def stray_plot_(g):
    """A garden and a chapel that were nobody's district."""
    G = 8; country(g, 2, G + 2, 2, 24, 24, h=9); g.box(2, G + 3, 2, 24, 28, 24, 'air'); y = G + 2; g.stairs(13, G + 1, 26, 1, 'dust_brick', 'north', 3); g.set(13, G + 1, 25, 'dust_brick')
    g.stairs(13, G + 1, 26, 2, 'dust_brick', 'north', 3); g.box(12, y + 1, 24, 14, y + 3, 24, 'air')
    g.hollow(8, y, 4, 18, y + 6, 14, 'cobblestone', floor='oak_planks'); g.gable(8, y + 7, 4, 18, 14, 'spruce_planks', along='z', wall='cobblestone'); g.arch(13, y + 1, 14, 1, 3, 'stone_bricks', 'south'); g.window(8, y + 2, 9, 1, 3, 'west', 'lit_window'); g.window(18, y + 2, 9, 1, 3, 'east', 'lit_window'); g.window(13, y + 7, 14, 1, 2, 'south', 'lit_window', None, sill=False); g.set(11, y + 2, 23, 'lantern'); g.set(13, y + 1, 5, 'moon_lamp'); g.box(10, y + 1, 9, 11, y + 1, 9, 'spruce_stairs[facing=south]'); g.box(15, y + 1, 9, 16, y + 1, 9, 'spruce_stairs[facing=south]'); g.mark('chest:home', 16, y + 1, 5); g.mark('item:loan_slips', 10, y + 1, 5)
    g.path([(13, y, 24), (13, y, 15)], 'dirt_path', 2); g.garden(4, y, 16, 10, 22); g.garden(16, y, 16, 22, 22); g.tree(5, y + 1, 6, 'oak', 6); g.tree(21, y + 1, 19, 'cherry', 6); g.railing([(3, y + 1, 3), (3, y + 1, 23), (11, y + 1, 23)], 'oak_fence'); g.mark('mob:pocket_hare:2', 18, y + 1, 17)


@build('snagged_boat', size=(39, 34, 21), base=(19, 6, 10))
def snagged_boat(g):
    G = 6
    for x in (8, 19, 30): g.line((x - 4, 0, 4), (x + 3, 14, 16), 'girder', 1); g.line((x + 4, 0, 16), (x - 3, 13, 4), 'girder', 1)
    boat(upright(g, 5, G + 4, 10), 28, 'light_gray_wool'); g.box(13, G + 8, 9, 15, G + 9, 11, 'air'); g.box(12, G + 7, 7, 16, G + 7, 13, 'spruce_planks'); g.ladder(16, G + 1, 5, 9, 'north'); g.box(16, G + 1, 6, 16, G + 9, 6, 'spruce_planks'); g.box(16, G + 9, 6, 16, G + 9, 8, 'spruce_planks')
    g.mark('chest:boat', 13, G + 8, 11); g.mark('mob:drifter:1', 24, G + 9, 10); g.mark('item:loan_slips', 14, G + 8, 9); g.set(12, G + 8, 9, 'drift_crate')


@build('tide_shelter', size=(29, 18, 27), base=(14, 3, 13))
def tide_shelter(g): seated(g, tide_shelter_, (17, 14, 15), (8, 3, 7), mix(('sand', 2), ('moon_dust', 3), ('sewn_turf', 1)))
def tide_shelter_(g):
    """Somewhere to sit out the tide. Everything is screwed down."""
    G = 3; g.box(1, 0, 1, 15, G - 1, 13, 'moon_core'); g.hollow(1, G, 1, 15, G + 6, 13, 'dust_brick', floor='spruce_planks', roof=IRON); g.hip(1, G + 7, 1, 15, 13, 'office_tile', pitch=.5); g.door(8, G + 1, 13, 'spruce', 'south', frame=IRON)
    for x in (4, 12): g.window(x, G + 2, 13, 2, 2, 'south', 'lit_window', IRON, style='flat')
    home(g, 3, 3, 13, 11, G + 1, 'yellow', 2); g.set(8, G + 6, 7, 'moon_lamp'); g.stove(4, G + 1, 2, 'south', 'bricks', 3); g.set(14, G + 1, 11, 'anchor_post'); speaker(g, 12, G + 8, 7, 3); g.mark('chest:home', 13, G + 1, 7); g.set(13, G + 1, 14, 'drift_crate'); post_lamp(g, 5, G + 1, 14, 3)


@build('empty_slot', size=(31, 30, 31), base=(15, 16, 15))
def empty_slot(g):
    """A frame where a country wore out."""
    G = 16; g.box(3, 3, 3, 27, 28, 27, 'air'); g.walls(2, 2, 2, 28, G + 1, 28, IRON); g.walls(2, 3, 2, 28, G - 1, 28, 'cut_edge'); g.box(3, 2, 3, 27, 2, 27, mix(('moon_dust', 4), ('white_concrete_powder', 1))); g.box(14, G + 1, 28, 16, G + 1, 28, 'air'); g.box(14, G + 1, 2, 16, G + 1, 2, 'air')
    g.bridge((15, G, 3), (15, G, 27), 'girder', 2, None); g.bridge((3, G, 15), (27, G, 15), 'girder', 2, None); g.ladder(27, 3, 15, G - 2, 'west'); g.set(5, 2, 5, 'down_up'); g.mark('mob:cutout:1', 15, 3, 10); g.mark('chest:engine', 6, 3, 24); g.set(24, 5, 27, 'moon_lamp'); g.set(6, 5, 3, 'moon_lamp'); g.mark('sign:Worn through. Year 61', 13, G + 1, 29)


@build('sewn_meadow', size=(48, 34, 48), base=(24, 4, 24))
def sewn_meadow(g):
    G = 4; hl = hill(g, G, 24, 24, 16, 6, seed=g.seed % 60)
    for a in range(0, 360, 40): q = math.radians(a); stitch(g, (24 + math.cos(q) * 21, G, 24 + math.sin(q) * 21), (24 + math.cos(q) * 12, G + 2, 24 + math.sin(q) * 12), 6, 1.6)
    y = hl(20, 22); g.house(16, y, 18, 24, 26, 4, 'white_terracotta', 'oak_log', 'spruce_planks', 'cobblestone', 'oak_planks', 'south', glass='lit_window'); g.erode(.03) if g.rng.random() < .5 else None; g.box(18, y + 1, 27, 22, y + 5, 33, 'air'); [g.box(18, y - k, 27 + k, 22, y - k, 28 + k, 'sewn_turf') for k in range(3)]; g.mark('chest:farm', 18, y + 1, 20); g.tree(31, hl(31, 22) + 1, 22, 'oak', 9); g.tree(28, hl(28, 32) + 1, 32, 'birch', 7)
    for _ in range(70): x, z = 11 + int(g.rng.random() * 26), 11 + int(g.rng.random() * 26); g.get(x, hl(x, z), z) == 'sewn_turf' and g.soft(x, hl(x, z) + 1, z, ('short_grass', 'poppy', 'cornflower', 'fern')[int(g.rng.random() * 4)])


@build('sunk_office', size=(33, 26, 41), base=(16, 18, 12))
def sunk_office(g):
    """A branch office that was filed too deep. Four rooms."""
    G = 18; g.hollow(11, G, 7, 21, G + 5, 17, 'filing_drawer', floor='dust_brick', roof=IRON); g.hip(11, G + 6, 7, 21, 17, 'district_roof', pitch=.7); g.door(16, G + 1, 17, 'spruce', 'south'); g.set(13, G + 1, 9, 'spruce_planks'); g.set(13, G + 2, 9, 'lantern'); g.mark('sign:Branch office. Enquiries below', 14, G + 1, 19); g.erode(.02)
    g.hollow(4, 2, 4, 28, 10, 20, 'dust_brick', floor='office_tile'); g.hollow(4, 2, 20, 16, 9, 37, 'filing_drawer', floor='spruce_planks'); g.hollow(16, 2, 20, 28, 9, 37, 'staple_iron_plate', floor='dust_brick')
    g.box(18, 10, 9, 20, G, 11, 'air'); g.box(19, 3, 8, 19, G, 8, 'girder'); g.ladder(19, 3, 9, G - 2, 'south'); g.box(18, 3, 9, 20, 9, 11, 'air'); g.ladder(19, 3, 9, G - 2, 'south'); g.box(19, 3, 8, 19, G, 8, 'girder')
    for x in (7, 11, 23): g.box(x, 3, 6, x, 7, 16, 'filing_drawer'); g.box(x, 3, 10, x, 5, 12, 'air')
    g.box(9, 3, 20, 11, 5, 20, 'air'); g.box(16, 3, 30, 16, 5, 32, 'air'); g.set(14, 9, 12, 'moon_lamp'); g.set(10, 8, 28, 'moon_lamp'); g.set(22, 8, 28, 'moon_lamp'); g.box(6, 3, 24, 6, 6, 35, 'filing_drawer'); g.table(11, 3, 27, 3, 1, 'spruce'); g.mark('chest:office', 13, 3, 35)
    g.box(22, 3, 26, 24, 3, 28, 'brass'); g.mark('mob:cornerman:1', 11, 3, 32); g.mark('mob:tare:1', 22, 3, 13); g.mark('mob:counterweights:1', 22, 4, 30); g.mark('chest:vault', 26, 3, 35); g.mark('item:loan_slips', 26, 3, 23); g.set(20, 3, 35, 'anchor_post')


@build('hung_house', size=(37, 42, 37), base=(18, 4, 18))
def hung_house(g):
    """One house, one rock, one opinion about down."""
    G = 4; g.where(2, G - 3, 2, 34, 40, 34, lambda X, Y, Z: (abs(np.hypot(X - 18, (Y - G) * .62) - 14.5) < 3 + g.noise(X + Y, Z, 6, 1)) & (abs(Z - 18) < 9 + 2 * g.noise(X, Y, 6, 2)), mix(('moon_core', 5), ('crack_stone', 1)))
    t = Grid((15, 14, 15), (7, 1, 7), seed=g.seed); t.floor(0, 1, 0, 14, 14, mix(('dust_brick', 3), ('moon_core', 1))); cabinet(t, 3, 3, 11, 11, 1, 2, 'south'); home(t, 5, 4, 10, 10, 2, 'orange', 0); t.box(6, 1, 13, 8, 1, 14, 'down_over'); t.mark('chest:vault', 9, 2, 5); t.mark('mob:drifter:1', 7, 2, 8); o = turned_over(t); g.paste(o, 18, 24 + o.base[1] - o.size[1] + 1, 18)
    g.box(17, G, 24, 19, G, 25, 'down_over'); g.disc(18, G, 22, 5, 'office_tile'); g.box(17, G, 24, 19, G, 25, 'down_over'); g.mark('sign:Visitors: please fall', 21, G + 1, 25); post_lamp(g, 14, G + 1, 24, 3)


@build('bollard', size=(27, 40, 27), base=(13, 4, 13))
def bollard(g):
    """Something enormous is moored here."""
    G = 4; g.cyl(13, 0, 13, 9, G, mix(('dust_brick', 3), ('moon_core', 2))); g.cyl(13, G, 13, 9, 1, 'dust_brick'); g.cyl(13, G + 1, 13, 5, 22, mix(('staple_dark', 3), (IRON, 2), ('staple_rust', 1))); g.cyl(13, G + 23, 13, 7, 2, 'staple_dark'); g.cyl(13, G + 25, 13, 6, 1, 'staple_bright')
    pts = [(13 + math.cos(a * .5) * 7, G + 3 + a * .42, 13 + math.sin(a * .5) * 7) for a in range(40)]; rope(g, pts, 1.7); rope(g, [pts[-1], (24, 8, 24), (26, 0, 26)], 1.7)
    g.box(12, G + 1, 2, 14, G + 3, 12, 'air'); g.box(13, G + 1, 12, 13, G + 25, 12, 'air'); g.ladder(13, G + 1, 12, 25, 'north'); g.set(12, G + 3, 11, 'moon_lamp')
    g.chair(13, G + 26, 15, 'south', 'spruce'); g.set(15, G + 26, 12, 'lantern'); g.mark('chest:engine', 11, G + 26, 12); g.mark('sign:Moored: everything', 13, G + 26, 16)


@build('nose_ship', size=(45, 58, 31), base=(22, 16, 15))
def nose_ship(g):
    """A ship that came in at the end of a tide, nose first. Three holds, one above the other."""
    G = 16; X, Z = 22, 15
    for k in range(46):
        r = 7.5 * math.sin(math.pi * min(1, .12 + k / 46 * .75)) ** .7; y = G - 12 + k; g.where(X - 9, y, Z - 9, X + 9, y, Z + 9, lambda A, B, C: ((A - X) / r) ** 2 + ((C - Z) / (r * .8)) ** 2 <= 1, mix(('spruce_planks', 5), ('dark_oak_planks', 2))); r > 2.5 and g.where(X - 9, y, Z - 9, X + 9, y, Z + 9, lambda A, B, C: ((A - X) / (r - 1.2)) ** 2 + ((C - Z) / (r * .8 - 1.2)) ** 2 <= 1, 'air')
    g.box(X - 9, G - 12, Z - 9, X - 5, G + 34, Z + 9, 'air'); g.where(X - 4, G - 12, Z - 9, X - 4, G + 33, Z + 9, lambda A, B, C: abs(C - Z) < 6.2 * np.sin(np.pi * np.clip(.12 + (B - G + 12) / 46 * .75, 0, 1)) ** .7 - .6, 'stripped_spruce_wood')
    g.where(X - 4, G - 12, Z - 9, X - 2, G + 33, Z + 9, lambda A, B, C: (abs(abs(C - Z) - 6 * np.sin(np.pi * np.clip(.12 + (B - G + 12) / 46 * .75, 0, 1)) ** .7) < .9), 'yellow_wool'); g.box(X + 5, G - 12, Z, X + 9, G + 30, Z, 'dark_oak_planks'); g.box(X - 7, G + 24, Z - 4, X - 4, G + 33, Z + 4, 'spruce_planks'); g.box(X - 7, G + 26, Z - 3, X - 7, G + 31, Z + 3, 'lit_window'); g.box(X - 5, G + 33, Z - 5, X + 6, G + 34, Z + 5, 'dark_oak_planks')
    for y in (G - 6, G + 5, G + 16, G + 27): g.where(X - 9, y, Z - 9, X + 9, y, Z + 9, lambda A, B, C: ((A - X) / 7) ** 2 + ((C - Z) / 5.4) ** 2 <= 1, 'spruce_planks'); g.box(X + 3, y, Z, X + 3, y, Z, 'air'); g.set(X - 3, y + 6, Z, 'moon_lamp')
    g.box(X + 4, G - 5, Z, X + 4, G + 28, Z, 'spruce_log'); g.box(X + 3, G - 5, Z, X + 3, G + 27, Z, 'ladder[facing=west]'); g.box(X - 1, G + 1, Z + 3, X + 1, G + 3, Z + 9, 'air'); g.box(X - 1, G, Z + 3, X + 1, G, Z + 8, 'spruce_planks'); g.box(X - 6, G, Z - 4, X + 2, G, Z + 4, 'spruce_planks'); g.box(X + 3, G, Z, X + 3, G, Z, 'ladder[facing=west]')
    for y, a in ((G + 8, 13), (G + 20, 10)): g.line((X - 4, y, Z), (X - 21, y + 2, Z), 'stripped_spruce_log', 1); g.line((X - 17, y, Z - a), (X - 17, y, Z + a), 'stripped_spruce_log'); g.where(X - 16, y - 3, Z - a, X - 8, y + 3, Z + a, lambda A, B, C: (B == y - 1 - np.rint(2 * np.cos((C - Z) / a * 1.5))) & (g.noise(A, C, 3, 5) < .55), 'white_wool')
    g.mark('chest:boat', X - 2, G - 5, Z + 1); g.mark('chest:vault', X - 3, G + 17, Z - 1); g.mark('mob:slosh:1', X - 2, G + 6, Z); g.mark('mob:sinker:1', X - 2, G + 17, Z + 2); g.mark('sign:Arrived', X + 3, G + 1, Z + 11); g.set(X, G + 28, Z, 'lantern')


@build('queue', size=(33, 9, 9), base=(16, 2, 4))
def queue(g):
    """The window has been closed for ninety years. The queue is polite about it."""
    g.box(1, 2, 3, 31, 2, 5, 'office_tile'); g.box(28, 3, 2, 31, 7, 6, 'dust_brick'); g.box(28, 4, 3, 28, 5, 5, 'iron_bars'); g.box(27, 8, 1, 32, 8, 7, 'district_roof_slab[type=bottom]'); g.set(28, 6, 4, 'moon_lamp'); g.mark('sign:Closed. Back in a minute', 27, 3, 6)
    for i, x in enumerate(range(3, 26, 3)): g.set(x, 3, 4, 'spruce_fence'); g.set(x, 4, 4, ('hay_block', 'gray_wool', 'brown_wool')[i % 3]); g.set(x, 5, 4, ('carved_pumpkin', 'skeleton_skull', 'carved_pumpkin')[i % 3] + ('[facing=east]' if i % 3 != 1 else '[rotation=4]')); i % 3 == 0 and g.set(x, 3, 5, 'brown_carpet')
    g.mark('item:loan_slips', 25, 3, 5)


@build('kite_camp', size=(23, 26, 23), base=(11, 3, 11))
def kite_camp(g):
    G = 3; g.disc(11, G, 11, 8, mix(('coarse_dirt', 3), ('moon_dust', 3))); g.set(11, G + 1, 11, 'campfire[lit=true]'); [g.box(x, G + 1, z, x + 1, G + 1, z, 'stripped_oak_log[axis=x]') for x, z in ((8, 8), (13, 14))]
    for k in range(4): g.box(4 + k, G + 1 + k, 4, 4 + k, G + 1 + k, 9, 'orange_wool'); g.box(10 - k, G + 1 + k, 4, 10 - k, G + 1 + k, 9, 'white_wool')
    g.bed(7, G + 1, 5, 'south', 'orange', 'spruce', side=False); g.mark('chest:home', 6, G + 1, 7); g.box(18, G + 1, 17, 18, G + 5, 17, 'spruce_fence'); g.line((18, G + 5, 17), (8, 23, 15), 'chain'); g.disc(8, 23, 15, 3, 'red_wool'); g.box(8, 23, 12, 8, 23, 18, 'white_wool'); g.mark('sign:It was a small kite when I left', 15, G + 1, 17)


# --- small things for the ground --------------------------------------------------------------------------------------
@prefab('wheat_patch', (9, 3, 9))
def wheat_patch(g): g.cyl(4, 0, 4, 4, 1, 'farmland[moisture=7]'); g.cyl(4, 1, 4, 4, 1, 'wheat[age=7]'); g.set(4, 0, 4, 'water'); g.set(4, 1, 4, 'air')
@prefab('apple_tree', (11, 14, 11))
def apple_tree(g): g.tree(5, 1, 5, 'oak', 7); g.set(6, 1, 6, 'poppy')
@prefab('hay_rick', (7, 6, 7))
def hay_rick(g): g.cyl(3, 1, 3, 2, 3, 'hay_block'); g.disc(3, 4, 3, 1, 'hay_block'); g.set(3, 5, 3, 'oak_fence'); g.set(6, 1, 3, 'hay_block')
@prefab('scarecrow', (3, 6, 3))
def scarecrow(g): g.box(1, 1, 1, 1, 3, 1, 'oak_fence'); g.set(0, 3, 1, 'oak_fence'); g.set(2, 3, 1, 'oak_fence'); g.set(1, 4, 1, 'carved_pumpkin[facing=south]')
@prefab('field_fence', (11, 3, 3))
def field_fence(g): g.box(0, 1, 1, 10, 1, 1, 'oak_fence'); g.set(4, 1, 1, 'air'); g.set(8, 2, 1, 'lantern'); g.set(2, 1, 2, 'cornflower')
@prefab('sand_rock', (9, 7, 9), base=(4, 1, 4))
def sand_rock(g): g.sphere(4, 1, 4, 3, mix(('sandstone', 3), ('smooth_sandstone', 1)), squash=.9); g.sphere(6, 1, 5, 2, 'sandstone')
@prefab('palm', (13, 12, 13))
def palm(g): g.tree(6, 1, 6, 'palm', 8)
@prefab('dry_well', (7, 8, 7), base=(3, 2, 3))
def dry_well(g): g.tube(3, 0, 3, 2, 4, 'sandstone', inside='air'); g.box(1, 4, 3, 1, 6, 3, 'oak_fence'); g.box(5, 4, 3, 5, 6, 3, 'oak_fence'); g.box(1, 7, 3, 5, 7, 3, 'spruce_slab[type=bottom]'); g.set(3, 0, 3, 'moon_dust')
@prefab('half_arch', (9, 9, 5))
def half_arch(g): g.box(1, 1, 1, 2, 7, 3, 'cut_sandstone'); g.box(3, 6, 1, 6, 7, 3, 'cut_sandstone'); g.set(7, 1, 2, 'chiseled_sandstone'); g.erode(.15)
@prefab('heath_wall', (13, 4, 3))
def heath_wall(g): g.box(0, 1, 1, 12, 1, 1, mix(('cobblestone', 2), ('mossy_cobblestone', 2), ('andesite', 1))); g.box(2, 2, 1, 7, 2, 1, 'mossy_cobblestone_wall'); g.set(9, 1, 1, 'air'); g.set(10, 1, 2, 'fern')
@prefab('thorn_tree', (11, 11, 11))
def thorn_tree(g): g.tree(5, 1, 5, 'dead', 7); g.bush(7, 6, 5, 'dark_oak_leaves', 1.7); g.bush(4, 7, 6, 'dark_oak_leaves', 1.4)
@prefab('blank_sign', (3, 5, 3))
def blank_sign(g): g.box(1, 1, 1, 1, 3, 1, 'oak_fence'); g.set(1, 4, 1, 'calcite'); g.set(2, 3, 1, 'birch_planks')
@prefab('peat_stack', (5, 4, 4))
def peat_stack(g): g.box(0, 1, 0, 4, 1, 3, 'packed_mud'); g.box(1, 2, 0, 3, 2, 2, 'packed_mud'); g.box(1, 3, 1, 2, 3, 1, 'mud_brick_slab[type=bottom]')
@prefab('standing_stone', (5, 8, 5), base=(2, 1, 2))
def standing_stone(g): g.box(1, 0, 2, 3, 6, 2, mix(('andesite', 2), ('stone', 2), ('mossy_cobblestone', 1))); g.set(1, 6, 2, 'air')
@prefab('tide_pool', (11, 4, 11), base=(5, 2, 5))
def tide_pool(g): g.cyl(5, 1, 5, 4, 1, 'sand'); g.cyl(5, 2, 5, 4, 1, 'water'); g.cyl(5, 0, 5, 5, 2, 'sandstone'); g.cyl(5, 1, 5, 3, 1, 'water'); g.set(4, 1, 4, 'sea_pickle[pickles=3,waterlogged=true]'); g.set(9, 3, 6, 'dead_bush')
@prefab('upturned_boat', (11, 5, 7))
def upturned_boat(g): g.box(1, 1, 1, 9, 1, 5, 'spruce_planks'); g.box(2, 1, 2, 8, 1, 4, 'air'); g.box(1, 2, 2, 9, 2, 4, 'spruce_planks'); g.box(2, 3, 3, 8, 3, 3, 'spruce_slab[type=bottom]'); g.box(5, 1, 5, 6, 1, 5, 'air')
@prefab('buoy', (5, 8, 5))
def buoy(g): g.cyl(2, 1, 2, 1, 2, 'red_concrete'); g.box(2, 3, 2, 2, 5, 2, 'iron_bars'); g.set(2, 6, 2, 'moon_lamp'); g.set(0, 1, 0, 'chain')
@prefab('net_rack', (9, 5, 3))
def net_rack(g): g.box(1, 1, 1, 1, 3, 1, 'spruce_fence'); g.box(7, 1, 1, 7, 3, 1, 'spruce_fence'); g.box(1, 4, 1, 7, 4, 1, 'spruce_fence'); g.box(2, 2, 1, 6, 3, 1, 'cobweb'); g.set(5, 1, 2, 'barrel[facing=up]')
@prefab('driftwood', (9, 4, 7))
def driftwood(g): g.line((1, 1, 3), (7, 1, 5), 'stripped_oak_log'); g.line((3, 1, 4), (4, 3, 1), 'stripped_oak_log'); g.set(6, 1, 2, 'cobblestone_slab[type=bottom]')
@prefab('shell_heap', (5, 3, 5))
def shell_heap(g): g.disc(2, 1, 2, 1, 'bone_block'); g.set(0, 1, 2, 'dead_brain_coral_block'); g.set(2, 2, 2, 'calcite'); g.set(4, 1, 3, 'quartz_slab[type=bottom]')
@prefab('moon_rock', (9, 7, 9), base=(4, 1, 4))
def moon_rock(g): g.sphere(4, 1, 4, 2.6, mix(('moon_core', 4), ('moon_dust', 1))); g.sphere(6, 1, 6, 1.6, 'moon_core'); g.set(1, 2, 5, 'moon_core')
@prefab('crater', (17, 5, 17), base=(8, 3, 8))
def crater(g): g.cyl(8, 3, 8, 7, 2, 'air'); g.cyl(8, 0, 8, 7, 3, 'moon_dust'); g.cyl(8, 2, 8, 5, 2, 'air'); g.cyl(8, 1, 8, 5, 1, 'moon_dust'); g.ring(8, 4, 8, 7, mix(('moon_core', 2), ('moon_dust', 2)), 1); g.set(8, 2, 8, 'staple_scrap'); g.set(9, 2, 8, 'moon_core')
@prefab('bent_girder', (13, 11, 5), base=(2, 2, 2))
def bent_girder(g): g.box(2, 0, 2, 2, 6, 2, 'girder'); g.line((2, 6, 2), (10, 9, 2), 'girder[axis=x]'); g.box(9, 3, 2, 9, 8, 2, 'chain'); g.set(9, 2, 2, 'moon_lamp')
@prefab('small_staple', (13, 9, 3), base=(6, 2, 1))
def small_staple(g): g.box(1, 0, 1, 2, 7, 1, IRON); g.box(10, 0, 1, 11, 7, 1, IRON); g.box(1, 7, 1, 11, 8, 1, IRON)
@prefab('lost_luggage', (5, 4, 5))
def lost_luggage(g): g.set(1, 1, 1, 'barrel[facing=up]'); g.set(2, 1, 1, 'brown_wool'); g.set(1, 2, 1, 'red_wool'); g.set(3, 1, 3, 'spruce_trapdoor[half=bottom]'); g.set(0, 1, 3, 'potted_cactus')
@prefab('crate_stack', (6, 6, 6))
def crate_stack(g): g.crates(2, 1, 2, 5); g.set(4, 1, 4, 'drift_crate')
@prefab('sea_lantern_post', (3, 8, 3), base=(1, 1, 1))
def sea_lantern_post(g): g.box(1, 0, 1, 1, 5, 1, 'girder'); g.set(1, 6, 1, 'moon_lamp'); g.set(1, 7, 1, 'brass_slab[type=bottom]')


@prefab('tide_grave', (7, 7, 7), base=(3, 1, 3))
def tide_grave(g): g.box(2, 1, 2, 4, 1, 5, 'sewn_soil'); g.box(2, 1, 1, 4, 3, 1, 'stone_bricks'); g.set(3, 4, 1, 'stone_brick_slab[type=bottom]'); g.set(2, 2, 4, 'poppy'); g.set(5, 1, 5, 'lantern'); g.mark('sign:Here lies the tide table. It was mostly right', 3, 2, 2)
@prefab('tethered_tree', (13, 22, 13), base=(6, 1, 6))
def tethered_tree(g): g.sphere(6, 11, 6, 2.4, 'sewn_soil'); g.tree(6, 13, 6, 'oak', 7); [g.line((6 + a, 10, 6 + b), (6 + a * 5, 1, 6 + b * 5), 'chain') for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]; [g.set(6 + a * 5, 1, 6 + b * 5, IRON) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
@prefab('crack_vent', (11, 9, 11), base=(5, 2, 5))
def crack_vent(g): g.line((1, 2, 4), (9, 2, 6), 'crack'); g.line((4, 2, 9), (6, 2, 1), 'crack'); g.line((1, 1, 4), (9, 1, 6), 'crack_stone', 1); [g.box(x, 2, z, x, 2 + h, z, 'crack_stone') for x, z, h in ((3, 3, 3), (7, 7, 2), (7, 3, 1))]; g.set(3, 6, 3, 'amethyst_cluster[facing=up]')
@prefab('needle', (7, 30, 7), base=(3, 4, 3))
def needle(g): g.line((3, 0, 3), (5, 26, 3), 'staple_bright', 1); g.box(5, 25, 3, 5, 28, 3, 'air'); g.box(4, 25, 3, 4, 28, 3, 'staple_bright'); g.box(6, 25, 3, 6, 28, 3, 'staple_bright'); g.box(4, 29, 3, 6, 29, 3, 'staple_bright'); g.box(5, 25, 4, 5, 26, 6, 'hawser')


# --- where it all goes ------------------------------------------------------------------------------------------------
site('district_one', 'District One', 0, 0, icon='tower', hint='Everything is weighed here, twice.', safe=True, known=True)
site('farm', 'The Farm, District Two', 390, 45, icon='house', hint='A lane that stops.', safe=False, known=True)
site('bailiff_ring', "The Bailiff's Ring", 235, 275, icon='skull', hint='Name. District. Weight.')
site('understaple', 'The Understaple', 430, 95, icon='cave', hint='Something red is caught in the girders.')
site('lamps', 'The Lamps, District Four', 560, 135, icon='house', hint='The only place where nobody wears a coat.', known=True)
site('unclaimed', 'The Unclaimed, District Three', 640, 270, icon='ruin', hint='Every door is locked.')
site('harbour', 'The Upright Harbour, District Five', 700, 180, icon='anchor', hint='A sea with one side.', known=True)
site('cutting_yard', 'The Cutting Yard', 860, 340, icon='skull', hint='A field of square holes.')
repeat('sewn_meadow', 12, None, .75)
repeat('sunk_office', 15, None, .7)
repeat('hung_house', 14, None, .7)
repeat('bollard', 13, None, .65)
repeat('nose_ship', 16, ['seam', 'strand', 'sands'], .8)
repeat('queue', 17, None, .6)
repeat('kite_camp', 12, None, .6)
repeat('scale_house', 13, None, .6)
repeat('staple_arch', 13, None, .75)
repeat('stray_plot', 12, ['seam', 'sands', 'heath'], .6)
repeat('snagged_boat', 13, ['seam', 'strand', 'sands'], .55)
repeat('tide_shelter', 10, None, .6)
repeat('empty_slot', 14, ['seam', 'fields', 'heath'], .5)


# --- repairs over the finished plans, relative to the base cell: rails at open edges, legs, chains and lamps (tools/holes.py, tools/light.py) ---
from patch import patch  # noqa: E402
from wk import cur  # noqa: E402

patch(cur, {
    'cutting_yard': {'chain': '55,13,21:55,23,21'},
    'district_one': {'spruce_fence': '-26,133,-82:-22,133,-82 -26,133,-81:-26,133,-78 -25,133,-78:-22,133,-78 -22,133,-85:-22,133,-83 -22,133,-77:-22,133,-75 -19,1,92:-19,1,98 -18,1,92 -18,1,100:-18,1,102 '
        '-11,1,111:-10,1,111 -10,1,112:-9,1,112 -6,33,-87:3,33,-87 -6,33,-73:-2,33,-73 0,33,-73:3,33,-73 7,1,114:12,1,114 18,0,97:18,0,101 91,6,33:92,6,33 92,6,31:94,6,31 92,6,32 '
        '94,0,97:94,0,101 94,1,111:94,1,112 94,6,30 95,1,112:95,1,113 96,1,113:96,1,114 96,6,30:96,6,31 96,6,37:98,6,37 96,6,38 97,1,114:98,1,114 97,6,31:98,6,31 98,6,32:98,6,33 '
        '98,6,35:99,6,35 98,6,36 99,6,33:99,6,34 104,1,115:115,1,115 119,1,113:120,1,113 120,1,112:121,1,112 130,1,92:131,1,92 130,1,100:130,1,106 131,1,93:131,1,98',
        'iron_bars': '51,165,-82:55,165,-82 51,165,-78:53,165,-78 58,165,-78:61,165,-78 59,165,-82:61,165,-82 84,148,-72:84,148,-68 85,148,-67:87,148,-67 88,148,-72:88,148,-68',
        'air': '-33,44,-37 -19,44,-36 -2,44,-12',
        'girder[axis=z]': '140,37,-85:140,37,-75 140,77,-85:140,77,-75',
        'chain': '140,122,-82:140,134,-82',
        'girder': '74,1,-42:74,5,-42 84,1,-42:84,5,-42'},
    'harbour': {'chain': '94,16,75'},
    'hung_house': {'air': '1,17,0'},
    'staple_arch': {'air': '-4,60,0:-3,60,0',
        'lantern': '-4,59,0',
        'spruce_stairs[facing=north]': '-3,59,0'},
    'tide_pool': {'air': '4,1,1'},
    'unclaimed': {'cobblestone': '-57,10,0:-57,11,0'},
})
