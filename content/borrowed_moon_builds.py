"""The Moon: Yellow Town, the Tall Office and the small places. The rooms of the dungeons are in borrowed_moon_rooms.py."""
import math
import numpy as np
from wk import *
from rooms import *

IRON = 'staple_iron_plate'
YELLOW = mix(('office_tile', 9), ('yellow_terracotta', 1)); PAVE = mix(('dust_brick', 7), ('smooth_stone', 2), ('calcite', 1)); DUSTY = mix(('moon_dust', 7), ('moon_core', 1), ('gravel', .5))
MEANT = [('standing_sea_home', None, 'loose:spruce_planks', 'a jetty over the surf'), ('standing_sea_wild', None, 'loose:spruce_planks', 'a jetty over the surf'), ('lamp_street', None, 'loose:yellow_lamp', 'lamps that hang between the houses')]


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


def girder_lamp(g, x, y, z, h=4): g.box(x, y, z, x, y + h - 1, z, 'girder'); g.set(x, y + h, z, 'yellow_lamp'); g.set(x, y + h + 1, z, 'brass_slab[type=bottom]')


def mast(g, x, y, z, h=11, r=2):
    """The light of a whole square: four heads on one pole, to be seen from the next country."""
    g.cyl(x, y, z, 1, 1, 'staple_dark'); g.box(x, y, z, x, y + h, z, IRON); g.set(x, y + h + 1, z, 'yellow_lamp')
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): g.box(x + a, y + h, z + b, x + a * r, y + h, z + b * r, IRON); g.box(x + a * r, y + h - 2, z + b * r, x + a * r, y + h - 1, z + b * r, 'yellow_lamp'); g.set(x + a * r, y + h - 3, z + b * r, 'brass_slab[type=top]')


def garland(g, x0, x1, y, z, axis='x'):
    """A chain of lanterns from wall to wall."""
    for i, u in enumerate(range(min(x0, x1), max(x0, x1) + 1)):
        q = lambda v: (u, v, z) if axis == 'x' else (z, v, u)
        g.set(*q(y), f'chain[axis={axis}]'); i % 3 == 1 and g.set(*q(y - 1), 'lantern[hanging=true]')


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
        g.set(cx, y + (k + 1) * fh, cz, 'yellow_lamp')
        if k and k in out:
            for i in range(-3, 4):
                for d in range(1, 4):
                    g.set(*f(i, k * fh, d), wall)
                    if abs(i) == 3 or d == 3: g.set(*f(i, k * fh + 1, d), wall if d < 3 or abs(i) > 1 else 'calcite')
            for i in (-1, 0, 1): g.set(*f(i, k * fh, 4), 'brass_slab[type=top]')
            for i in (-2, 2): g.set(*f(i, k * fh + 1, 2), 'regions_unexplored:white_magnolia_leaves[persistent=true]')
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
    g.door(side[face][0], y + 1, side[face][1], door, face, frame='brass'); g.set(*f(0, 3, 0), 'yellow_lamp')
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
    put(L // 2, 20, 0, 'yellow_lamp'); put(3, 4, 0, 'yellow_lamp'); put(L - 3, 4, 0, 'yellow_lamp')


def upright(g, x, y, z, side=1): return lambda u, v, w, m: g.set(x + side * u, y + v, z + w, m)


def rope(g, points, r=3, sag=0, m=('big_rope', 'big_rope_dark')):
    """Rope as thick as a tower, laid in strands along points (x, y, z)."""
    P_ = []
    for p, q in zip(points, points[1:]):
        L = max(2, int(math.dist(p, q) * 2)); t = np.linspace(0, 1, L, endpoint=False); s = np.stack([p[i] + (q[i] - p[i]) * t for i in range(3)], 1); s[:, 1] -= sag * 4 * t * (1 - t); P_.append(s)
    P_ = np.concatenate([*P_, [points[-1]]]).astype(float); T = np.gradient(P_, axis=0); T /= np.linalg.norm(T, axis=1, keepdims=True) + 1e-9; run = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P_, axis=0), axis=1))])
    k = math.ceil(r); o = np.array([(i, j, l) for i in range(-k, k + 1) for j in range(-k, k + 1) for l in range(-k, k + 1) if i * i + j * j + l * l <= r * r + .4], float)
    U = np.cross(T, [0.31, 1, .17]); U /= np.linalg.norm(U, axis=1, keepdims=True) + 1e-9; V = np.cross(T, U)
    along = np.einsum('aj,bj->ab', T, o); near = abs(along) < 1; a = np.arctan2(np.einsum('aj,bj->ab', V, o), np.einsum('aj,bj->ab', U, o)); lay = ((a / (2 * math.pi) * 3 + run[:, None] / (r * 3.2)) % 1) < .3; C = P_[:, None] + o[None]
    for sel, mat in ((near & ~lay, m[0]), (near & lay, m[1])): c = C[sel]; g.put(np.rint(c[:, 0]), np.rint(c[:, 1]), np.rint(c[:, 2]), mat)


def guard(g, G, m, x0, z0, x1, z1, least=5):
    """A wall on the last cell before every drop at street level."""
    air = g.a == g.id('air'); free = air | (g.a == 0)
    def wider(m): o = m.copy(); o[1:] |= m[:-1]; o[:-1] |= m[1:]; o[:, 1:] |= m[:, :-1]; o[:, :-1] |= m[:, 1:]; return o
    void = air[:, G] & wider(air[:, G - least + 1:G + 1].all(1))  # with the one low step that a drop often begins with
    k = wider(void) & ~free[:, G] & free[:, G + 1] & free[:, G + 2]
    X, Z = np.nonzero(k); i = (X >= x0) & (X <= x1) & (Z >= z0) & (Z <= z1); g.put(X[i], np.full(i.sum(), G + 1), Z[i], m)


def hill(g, G, cx, cz, r, h, top='sewn_turf', soil='cut_edge', seed=0, ry=None):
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


def field(g): return np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij')


def ground(g, y, q, top, under='moon_core', deep=3):
    """Lays a floor where the test holds and rock under it."""
    X, Z = field(g); g.put(X[q], np.full(int(q.sum()), y), Z[q], top); [g.put(X[q], np.full(int(q.sum()), y - k), Z[q], under) for k in range(1, deep + 1)]


def yellow_house(g, x0, z0, x1, z1, F, door, color='yellow', h=4, roof='district_roof', furnish=True):
    """One small yellow house with a bed, a table and somebody's light in the window. F is its floor."""
    g.hollow(x0, F, z0, x1, F + h + 1, z1, YELLOW, floor='spruce_planks', roof='spruce_planks'); g.walls(x0, F + 1, z0, x1, F + 1, z1, 'dust_brick'); g.walls(x0, F + h + 1, z0, x1, F + h + 1, z1, IRON)
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, F + 1, z, x, F + h, z, IRON)
    g.hip(x0, F + h + 2, z0, x1, z1, roof, .75); cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    for f, (a, b) in dict(south=(cx, z1), north=(cx, z0), east=(x1, cz), west=(x0, cz)).items():
        if f == door: g.door(a, F + 1, b, 'spruce', f, frame=IRON); q = g._frame(a, F + 1, b, f); g.set(*q(0, 2, 1), 'yellow_lamp'); continue
        along = f in ('south', 'north'); [g.box(a + (s * 2 if along else 0), F + 2, b + (0 if along else s * 2), a + (s * 2 if along else 0), F + 3, b + (0 if along else s * 2), 'lit_window') for s in (-1, 1)]
    g.set(cx, F + h, cz, 'yellow_lamp'); g.chimney(x0 + 1, F + h + 2, z0 + 1, 4, 'dust_brick')
    if furnish: g.bed(x0 + 1, F + 1, z0 + 1, 'south', color, side=False); g.table(x1 - 2, F + 1, z1 - 2, 1, 1, 'spruce'); g.set(x1 - 1, F + 1, z0 + 1, 'barrel[facing=up]'); g.set(x1 - 1, F + 2, z0 + 1, 'potted_fern'); g.rug(cx - 1, F + 1, cz - 1, cx + 1, cz + 1, color, 'white')


def open_roof(g, x0, z0, x1, z1, F, back, h=5):
    """A roof on iron posts, open on three sides, so that one sees from the square what is under it."""
    g.box(x0, F, z0, x1, F, z1, 'dust_brick'); g.walls(x0, F, z0, x1, F, z1, 'office_tile'); [g.box(x, F + 1, z, x, F + h, z, IRON) for x in (x0, x1) for z in (z0, z1)]; g.walls(x0, F + h, z0, x1, F + h, z1, IRON); g.hip(x0, F + h + 1, z0, x1, z1, 'district_roof', .6, 1)
    b = dict(north=(x0, z0, x1, z0), south=(x0, z1, x1, z1), west=(x0, z0, x0, z1), east=(x1, z0, x1, z1))[back]; g.box(b[0], F + 1, b[1], b[2], F + h - 1, b[3], YELLOW)


def smithy(g, x0, z0, F):
    """Corr's forge, 13 by 10, open to the square in the west. Beside the anvil the mixer that everybody may use: the burner below it turns blue when one feeds it Blaze Cake."""
    x1, z1 = x0 + 13, z0 + 10; open_roof(g, x0, z0, x1, z1, F, 'north', 7); y = F + 1
    g.set(x0 + 3, y, z0 + 5, 'worldkeepers:forge'); g.set(x0 + 5, y, z0 + 2, 'smithing_table'); g.set(x0 + 6, y, z0 + 2, 'crafting_table'); g.mark('anvil', x0 + 5, y, z0 + 7); g.set(x0 + 1, y, z0 + 1, 'blast_furnace[facing=south]'); g.set(x0 + 2, y, z0 + 1, 'furnace[facing=south]'); g.set(x0 + 3, y, z0 + 1, 'water_cauldron[level=3]'); g.set(x0 + 1, y, z0 + 8, 'grindstone[face=floor,facing=east]')
    g.box(x0 + 4, y + 2, z0 + 1, x0 + 7, y + 2, z0 + 1, 'filing_drawer'); g.mark('npc:corr', x0 + 1, y, z0 + 5); [g.hanging_lamp(x, F + 6, z0 + 5, 1, 'yellow_lamp') for x in (x0 + 3, x0 + 7)]
    # burner, basin, mixer; wheels that make eight turns a minute into thirty-two
    b, q = x0 + 9, z0 + 6; g.set(b, y, q, 'create:blaze_burner[blaze=smouldering]'); g.set(b, y + 1, q, 'create:basin'); g.set(b, y + 3, q, 'create:mechanical_mixer'); g.box(b - 1, F, q - 1, b + 1, F, q + 1, 'office_tile')
    g.set(b + 1, y + 3, q, 'create:cogwheel[axis=y]'); g.set(b + 1, y + 4, q, 'create:gearbox[axis=z]'); g.set(b + 2, y + 4, q, 'create:cogwheel[axis=x]'); g.set(b + 2, y + 3, q - 1, 'create:large_cogwheel[axis=x]'); g.set(b + 3, y + 3, q - 1, 'create:cogwheel[axis=x]'); g.set(b + 3, y + 2, q - 2, 'create:large_cogwheel[axis=x]')
    # a little water falls through a glass pipe outside the east side and turns the wheel
    w = b + 6; g.box(b + 4, y + 2, q - 2, w - 1, y + 2, q - 2, 'create:shaft[axis=x]'); g.box(w - 1, F, q - 4, w + 1, y + 4, q - 2, 'light_blue_stained_glass'); g.box(w - 1, F - 1, q - 4, w + 1, F, q - 2, 'dust_brick'); g.box(w, y + 1, q - 2, w, y + 3, q - 2, 'air'); g.box(w - 1, y + 1, q - 2, w + 1, y + 3, q - 2, 'air')
    g.set(w - 1, y + 2, q - 2, 'create:shaft[axis=x]'); g.set(w, y + 2, q - 2, 'create:water_wheel[facing=east]'); g.box(w, y + 1, q - 3, w, y + 3, q - 3, 'water[level=8]'); g.set(w, y + 4, q - 3, 'water'); g.set(w, y, q - 3, 'water'); g.set(w, y + 5, q - 3, 'staple_dark'); g.box(x1, F + 1, q - 2, x1, F + 6, q - 2, 'air'); g.set(x1, y + 2, q - 2, 'create:shaft[axis=x]')
    g.mark('sign:The mixer. Feed a Blaze Cake to the burner and the fire turns blue', x0 + 8, y, z0 + 8)


def kitchen(g, x0, z0, F):
    """Everybody may cook here. 11 by 8, open to the east."""
    x1, z1 = x0 + 11, z0 + 8; open_roof(g, x0, z0, x1, z1, F, 'west', 5); y = F + 1; g.set(x0 + 1, y, z0 + 2, 'farmersdelight:stove[facing=east,lit=true]'); g.set(x0 + 1, y + 1, z0 + 2, 'farmersdelight:cooking_pot[facing=east]'); g.set(x0 + 1, y, z0 + 4, 'spruce_planks'); g.set(x0 + 1, y + 1, z0 + 4, 'farmersdelight:cutting_board[facing=east]')
    g.set(x0 + 1, y, z0 + 5, 'smoker[facing=east]'); g.set(x0 + 1, y, z0 + 6, 'crafting_table'); g.set(x0 + 1, y, z0 + 3, 'water_cauldron[level=3]'); g.set(x0 + 1, y, z0 + 1, 'barrel[facing=up]'); g.table(x0 + 6, y, z0 + 4, 2, 1, 'spruce'); [g.hanging_lamp(x, F + 4, z0 + 4, 0, 'yellow_lamp') for x in (x0 + 3, x0 + 8)]


TX, TZ = 70, 66


@build('town', size=(141, 54, 133), base=(TX, 8, TZ), front='north')
def town(g):
    """Yellow Town: a round square with everything one needs around it, one street in each direction, and yellow houses."""
    F, c, m = 8, TX, TZ; X, Z = field(g); r = np.hypot((X - c) / 70., (Z - m) / 66.) + .1 * g.noise(X * 1., Z * 1., 13, 2); ground(g, F, r < .97, DUSTY); g.where(0, F + 1, 0, 140, 53, 132, lambda A, B, C: np.hypot((A - c) / 70., (C - m) / 66.) < .97, 'air')
    street = (abs(X - c) < 4) & (Z > 1) & (Z < 126) | (abs(Z - m) < 4) & (X > 6) & (X < 134); g.put(X[street], np.full(int(street.sum()), F), Z[street], PAVE); d = np.hypot(X - c, Z - m); q = d < 20.4; g.put(X[q], np.full(int(q.sum()), F), Z[q], PAVE)
    for a, b in ((19.5, 20.5), (9.5, 10.5)): q = (d > a) & (d < b); g.put(X[q], np.full(int(q.sum()), F), Z[q], 'office_tile')
    # in the middle of the square a globe that hangs on a chain: the Earth, as everybody here remembers it
    g.cyl(c, F + 1, m, 2, 1, 'dust_brick'); g.box(c, F + 2, m, c, F + 3, m, IRON); g.sphere(c, F + 7, m, 3, mix(('blue_concrete', 5), ('lime_concrete', 3), ('white_concrete', 1))); g.ring(c, F + 7, m, 5, 'brass', 1, axis='z'); g.box(c, F + 2, m, c, F + 3, m, IRON); [g.set(c + a, F + 2, m + b, 'yellow_lamp') for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2))]
    # where one arrives: south of the globe, the office straight ahead in the north
    g.mark('spawn', c, F + 1, m + 13); g.box(c - 1, F, m + 12, c + 1, F, m + 14, 'office_tile'); g.mark('npc:pim', c + 4, F + 1, m + 10)
    g.mark('waystation:big', c - 13, F + 1, m + 13); g.mark('portal_back', c + 14, F + 1, m + 14)
    smithy(g, c + 21, m - 16, F); kitchen(g, c - 33, m - 15, F)
    # the house of the Enchanting Table, open to the square
    x0, z0 = c - 33, m + 7; g.box(x0, F, z0, x0 + 11, F, z0 + 9, 'spruce_planks'); g.box(x0, F + 1, z0, x0 + 11, F + 6, z0 + 9, YELLOW); g.box(x0 + 1, F + 1, z0 + 1, x0 + 10, F + 5, z0 + 8, 'air'); g.box(x0 + 11, F + 1, z0 + 3, x0 + 11, F + 4, z0 + 6, 'air'); g.hip(x0, F + 7, z0, x0 + 11, z0 + 9, 'district_roof', .75); g.rug(x0 + 2, F + 1, z0 + 2, x0 + 9, z0 + 7, 'purple', 'blue'); g.mark('enchanting', x0 + 5, F + 1, z0 + 5)
    g.shelf(x0 + 1, F + 1, z0 + 2, 2, 3, 'east'); g.shelf(x0 + 1, F + 1, z0 + 7, 2, 3, 'east'); [g.set(x, F + 5, z0 + 5, 'yellow_lamp') for x in (x0 + 3, x0 + 8)]; g.box(x0 + 1, F + 6, z0 + 1, x0 + 10, F + 6, z0 + 8, 'spruce_planks'); g.set(x0 + 9, F + 1, z0 + 1, 'lectern[facing=south]')
    # Pim's house: a flat roof nine blocks up, too high for legs alone
    x0, z0 = c + 24, m + 6; g.hollow(x0, F, z0, x0 + 8, F + 7, z0 + 8, YELLOW, floor='spruce_planks', roof='spruce_planks'); [g.box(x, F, z, x, F + 7, z, IRON) for x in (x0, x0 + 8) for z in (z0, z0 + 8)]; g.walls(x0, F + 7, z0, x0 + 8, F + 7, z0 + 8, IRON); g.door(x0, F + 1, z0 + 4, 'spruce', 'west', frame=IRON); g.set(x0 - 1, F + 3, z0 + 4, 'yellow_lamp')
    [g.box(x0 + a, F + b, z, x0 + a, F + b + 1, z, 'lit_window') for a in (2, 6) for b in (2, 5) for z in (z0, z0 + 8)]; g.bed(x0 + 1, F + 1, z0 + 1, 'south', 'lime', side=False); g.table(x0 + 5, F + 1, z0 + 5, 1, 1, 'spruce'); g.set(x0 + 4, F + 6, z0 + 4, 'yellow_lamp'); g.set(x0 + 7, F + 1, z0 + 1, 'barrel[facing=up]')
    g.mark('find:pims_roof', x0 + 4, F + 8, z0 + 4); g.set(x0 + 6, F + 8, z0 + 6, 'red_wool'); g.set(x0 + 2, F + 8, z0 + 6, 'spruce_stairs[facing=south]'); [g.set(x0 + a, F + 8, z0 + b, 'yellow_lamp') for a, b in ((0, 0), (8, 0), (0, 8), (8, 8))]
    # houses along the streets, each with its door to the street
    for x0, z0, w, l, f, col, h in ((c - 14, m - 34, 9, 8, 'east', 'yellow', 4), (c + 6, m - 35, 9, 8, 'west', 'light_blue', 8), (c - 15, m - 48, 10, 8, 'east', 'orange', 8), (c + 6, m - 49, 9, 9, 'west', 'white', 4), (c - 15, m + 26, 10, 8, 'east', 'red', 4), (c + 6, m + 25, 9, 9, 'west', 'yellow', 8),
                                 (c - 14, m + 39, 9, 8, 'east', 'lime', 8), (c + 6, m + 39, 9, 8, 'west', 'orange', 4), (c - 46, m - 13, 9, 8, 'south', 'light_blue', 8), (c - 46, m + 6, 9, 8, 'north', 'yellow', 4), (c - 59, m - 13, 9, 8, 'south', 'red', 4), (c + 40, m + 6, 9, 8, 'north', 'white', 8), (c + 53, m - 13, 9, 8, 'south', 'lime', 4)):
        yellow_house(g, x0, z0, x0 + w - 1, z0 + l - 1, F, f, col, h)
        if h > 5: g.box(x0 + 1, F + 5, z0 + 1, x0 + w - 2, F + 5, z0 + l - 2, 'spruce_planks'); g.box(x0 + w - 2, F + 1, z0 + l - 2, x0 + w - 2, F + 6, z0 + l - 2, 'ladder[facing=north]'); g.bed(x0 + 1, F + 6, z0 + 1, 'south', col, side=False); g.set(x0 + w // 2, F + 4, z0 + l // 2, 'yellow_lamp'); [g.box(x, F + 7, z0 + l // 2, x, F + 8, z0 + l // 2, 'lit_window') for x in (x0, x0 + w - 1)]
    # the capsule machine, two stalls, crates; Joss at the end of the town, where the fields begin
    g.mark('gacha:east', c - 40, F + 1, m + 27); g.box(c - 45, F, m + 22, c - 35, F, m + 32, PAVE); g.path([(c - 35, F, m + 27), (c - 24, F, m + 20), (c - 16, F, m + 12)], PAVE, 4)
    [g.market_stall(x, F + 1, z, f, cols, 'spruce') for x, z, f, cols in ((c - 10, m - 14, 'south', ('yellow', 'white')), (c + 10, m - 14, 'south', ('light_blue', 'white')))]; [g.crates(x, F + 1, z, 5) for x, z in ((c + 38, m - 9), (c - 20, m - 24), (c + 18, m + 24))]
    x0, z0 = c + 48, m + 26; g.house(x0, F, z0, x0 + 7, z0 + 6, 3, 'yellow_terracotta', 'dark_oak_log', 'spruce_planks', 'dust_brick', 'spruce_planks', 'west'); g.path([(x0 - 1, F, z0 + 3), (x0 - 10, F, z0 - 6), (c + 34, F, m + 2)], mix(('gravel', 2), ('moon_dust', 3)), 3); g.mark('npc:joss', x0 - 3, F + 1, z0 + 5)
    g.box(x0 - 14, F, z0 + 8, x0 - 3, F, z0 + 14, 'moon_dust'); [g.set(x, F + 1, z, 'dust_potato_crop[age=7]') for x in range(x0 - 14, x0 - 2) for z in range(z0 + 8, z0 + 15) if (x - x0) % 4]; g.railing([(x0 - 15, F + 1, z0 + 7), (x0 - 2, F + 1, z0 + 7), (x0 - 2, F + 1, z0 + 15), (x0 - 15, F + 1, z0 + 15), (x0 - 15, F + 1, z0 + 7)], 'oak_fence'); g.set(x0 - 6, F + 1, z0 + 7, 'oak_fence_gate[facing=south,open=true]')
    # light
    for x, z in ((c - 8, m - 22), (c + 8, m + 22), (c - 22, m + 3), (c + 21, m - 4), (c, m - 54), (c - 50, m + 2), (c + 46, m - 3)): mast(g, x, F + 1, z, 9)
    for x, z in ((c - 5, m - 36), (c + 5, m - 44), (c - 5, m + 34), (c + 5, m + 48), (c - 36, m - 5), (c + 36, m + 5), (c - 62, m + 5), (c + 62, m - 5), (c + 44, m + 38), (c + 30, m + 34), (c - 28, m + 34), (c - 46, m + 34), (c + 26, m - 26), (c - 26, m - 26), (c - 20, m + 46), (c + 20, m + 48), (c - 30, m - 38), (c + 28, m - 40)): girder_lamp(g, x, F + 1, z, 4)
    for z in (m - 30, m + 31): garland(g, c - 5, c + 5, F + 6, z)


# --- the Tall Office ------------------------------------------------------------------------------------------------------
@build('tall_office', size=(65, 124, 69), base=(32, 8, 32))
def tall_office(g):
    """The tallest yellow building. A white wind carries light people up through its middle, everybody else takes the stairs."""
    F, c, H, T = 8, 32, 7, 8 + 7 * 9; X, Z = field(g); q = np.hypot((X - c) / 32., (Z - 34) / 34.) < .98; ground(g, F, q, PAVE); g.where(0, F + 1, 0, 64, 123, 68, lambda A, B, C: np.hypot((A - c) / 32., (C - 34) / 34.) < .98, 'air')
    lo, hi = c - 17, c + 17; g.hollow(lo, F, lo, hi, T, hi, YELLOW, floor='dust_brick', roof=IRON)
    for x in range(lo, hi + 1): (x - lo) % 34 == 0 or (x - lo) % 6 != 0 or [(g.box(x, F, z, x, T, z, IRON), g.box(z, F, x, z, T, x, IRON)) for z in (lo, hi)]
    for x in (lo, hi): [g.box(x, F, z, x, T, z, IRON) for z in (lo, hi)]
    for n in range(9):   # floors, windows
        y = F + n * H
        if n: g.box(lo + 1, y, lo + 1, hi - 1, y, hi - 1, mix(('spruce_planks', 5), ('office_tile', 1)))
        for a in range(lo + 2, hi - 1): (a - lo) % 6 in (2, 3, 4) and (n or abs(a - c) > 5) and [(g.box(a, y + 2, b, a, y + 4, b, 'lit_window' if (a // 6 * 7 + n * 3 + b) % 4 else 'light_gray_stained_glass'), g.box(b, y + 2, a, b, y + 4, a, 'lit_window' if (a // 6 * 5 + n * 3 + b) % 4 else 'light_gray_stained_glass')) for b in (lo, hi)]
        g.walls(lo, y, lo, hi, y, hi, 'brass')
    # the wind: lift stones on the ground floor and an open shaft up to the hall
    g.box(c - 2, F + 1, c - 2, c + 2, T, c + 2, 'air'); g.box(c - 2, F, c - 2, c + 2, F, c + 2, 'wind_stone'); g.mark('own:wind_top', c, T + 1, c); g.mark('sign:Stand in the white wind and it carries you up. Sneak to sink', c + 4, F + 1, c + 4); g.rug(c - 1, F + 1, c + 4, c + 1, hi - 1, 'red', 'yellow')
    for n in range(1, 9): y = F + n * H; g.walls(c - 3, y, c - 3, c + 3, y, c + 3, 'office_tile'); [g.set(c + a, y + 1, c + b, 'yellow_lamp') for a, b in ((3, 3), (-3, 3), (3, -3), (-3, -3))]
    # the stairs: along the west wall and the east wall by turns, half the way north, half the way back
    for n in range(9):
        y = F + n * H; x = lo + 2 if n % 2 == 0 else hi - 2; z = c + 8
        g.box(x - 1, y + H, c + 1, x + 1, y + H, c + 8, 'air'); g.stairs(x, y + 1, z, H, 'spruce_planks', 'north', 3); g.box(x + (2 if n % 2 == 0 else -2), y + H + 1, c + 1, x + (2 if n % 2 == 0 else -2), y + H + 1, c + 8, 'spruce_fence'); g.box(x - 1, y + H + 1, c + 9, x + 1, y + H + 1, c + 9, 'spruce_fence'); g.set(x, y + 5, c + 12, 'yellow_lamp'); g.box(x, y + 6, c + 12, x, y + 6, c + 12, 'chain')
    # what stands on the floors: desks in rows, drawers, plants. On every second floor somebody is still working
    for n in range(9):
        y = F + n * H + 1
        for k, (x, z) in enumerate(((c - 10, c - 10), (c + 7, c - 10), (c - 10, c + 11), (c + 7, c + 11))):
            if n == 0 and z > c: continue
            if (n + k) % 3 == 0: g.box(x, y, z, x + 3, y + 3, z + 1, 'filing_drawer')
            elif (n + k) % 3 == 1: g.table(x, y, z, 3, 1, 'spruce'); g.set(x + 1, y + 1, z, 'lantern')
            else: g.crates(x + 1, y, z + 1, 4); g.set(x + 3, y, z, 'potted_fern')
        [g.set(c + s * 9, y + 4, c + t * 9, 'yellow_lamp') for s in (-1, 1) for t in (-1, 1)]; [g.set(c + s * 9, y + 5, c + t * 9, 'chain') for s in (-1, 1) for t in (-1, 1)]
        if n: g.mark('foe:' + ('counterweights' if n % 2 else 'cornerman'), c + (9 if n % 4 < 2 else -9), y, c - 6); n > 2 and g.mark('foe:' + ('cornerman' if n % 2 else 'counterweights'), c - 7, y, c + 7)
    # the way in, and Ines beside the door
    g.box(c - 2, F + 1, hi, c + 2, F + 5, hi, 'air'); g.arch(c, F + 1, hi, 5, 6, 'brass', 'south', 1); [g.box(c + s * 5, F + 1, hi + 2, c + s * 5, F + 6, hi + 2, IRON) for s in (-1, 1)]; g.box(c - 6, F + 7, hi + 1, c + 6, F + 7, hi + 3, IRON); [g.set(c + s * 5, F + 5, hi + 3, 'yellow_lamp') for s in (-1, 1)]; g.mark('npc:ines', c + 4, F + 1, hi + 4)
    g.box(c - 3, F, hi + 1, c + 3, F, 67, 'office_tile'); g.box(c - 22, F, hi + 5, c - 14, F, hi + 13, 'dust_brick'); g.mark('waystation', c - 18, F + 1, hi + 9); [mast(g, c + s * 12, F + 1, hi + 13, 9) for s in (-1, 1)]
    # the top floor: a hall wider than the tower, with a floor of brass and glass that hangs like a scale
    a, b = c - 27, c + 27; g.where(a, T - 8, a, b, T - 1, b, lambda A, B, C: (np.maximum(abs(A - c), abs(C - c)) <= 18 + (B - T + 8) * 1.3) & (np.maximum(abs(A - c), abs(C - c)) > 17), IRON)
    g.box(a, T, a, b, T, b, mix(('dust_brick', 5), ('calcite', 1))); g.walls(a, T, a, b, T, b, 'brass'); [g.walls(c - r, T, c - r, c + r, T, c + r, 'brass' if r % 2 else 'office_tile') for r in (6, 13, 20)]; g.box(c - 2, T, c - 2, c + 2, T, c + 2, 'air'); g.box(a + 1, T + 1, a + 1, b - 1, T + 20, b - 1, 'air')
    g.walls(a, T + 1, a, b, T + 16, b, YELLOW)
    for x in range(a, b + 1):
        k = (x - a) % 9
        if k == 0: [(g.box(x, T + 1, z, x, T + 17, z, IRON), g.box(z, T + 1, x, z, T + 17, x, IRON)) for z in (a, b)]
        elif 2 <= k <= 7: [(g.box(x, T + 3, z, x, T + 13, z, 'hall_glass'), g.box(z, T + 3, x, z, T + 13, x, 'hall_glass')) for z in (a, b)]
    g.walls(a, T + 17, a, b, T + 17, b, 'brass'); g.box(a, T + 18, a, b, T + 18, b, 'district_roof'); [g.walls(a - 2 + k * 3, T + 19 + k, a - 2 + k * 3, b + 2 - k * 3, T + 19 + k, b + 2 - k * 3, 'office_tile') or g.box(a - 1 + k * 3, T + 19 + k, a - 1 + k * 3, b + 1 - k * 3, T + 19 + k, b + 1 - k * 3, 'district_roof') for k in range(5)]
    for x, z in ((c - 14, c - 14), (c + 14, c - 14), (c - 14, c + 14), (c + 14, c + 14), (c, c - 18), (c, c + 18)): g.box(x, T + 13, z, x, T + 17, z, 'chain'); g.box(x - 1, T + 12, z - 1, x + 1, T + 12, z + 1, 'yellow_lamp')
    # the stairs end here as well. A cover for the shaft: glass, so that nobody falls back down in the fight
    g.box(c - 2, T, c - 2, c + 2, T, c + 2, 'hall_glass'); g.box(c - 2, T - 1, c - 2, c + 2, T - 1, c + 2, 'air')
    x = lo + 2; g.box(x - 1, T, c + 2, x + 1, T, c + 8, 'air'); [g.set(x + i, T, c + 1, 'spruce_stairs[facing=north]') for i in (-1, 0, 1)]; g.box(x - 1, T + 1, c + 1, x + 1, T + 4, c + 8, 'air'); g.box(x + 2, T + 1, c + 1, x + 2, T + 1, c + 9, 'brass_wall'); g.box(x - 2, T + 1, c + 1, x - 2, T + 1, c + 9, 'brass_wall'); g.box(x - 1, T + 1, c + 9, x + 1, T + 1, c + 9, 'brass_wall')   # the last flight comes out here
    # the altar, and behind it five red cords from floor to roof
    g.box(c - 3, T + 1, c - 12, c + 3, T + 1, c - 8, 'office_tile'); g.box(c - 3, T + 1, c - 7, c + 3, T + 1, c - 7, 'office_tile_slab[type=bottom]'); g.mark('altar', c, T + 2, c - 10)
    for x in (c - 16, c - 8, c, c + 8, c + 16): g.box(x, T + 1, c - 21, x, T + 17, c - 21, 'red_cord[axis=y]'); g.set(x, T, c - 21, 'staple_dark')
    for s in (-1, 1): g.box(c + s * 24 - 1, T + 1, c - 12, c + s * 24 + 1, T + 5, c + 12, 'filing_drawer'); [g.set(c + s * 22, T + 4, z, 'yellow_lamp') for z in (c - 12, c, c + 12)]
    # on the roof: a hook and a chain that goes up into the black sky
    g.box(c - 3, T + 23, c - 3, c + 3, T + 25, c + 3, 'staple_dark'); [link(g, (c, T + 30 + k * 7, c), (0, 1, 0), (1, 0, 0) if k % 2 else (0, 0, 1), (0, 0, 1) if k % 2 else (1, 0, 0), 5, 2.6, .9, mix(('staple_dark', 3), (IRON, 3), ('staple_bright', 1))) for k in range(3)]


# --- the Standing Sea ------------------------------------------------------------------------------------------------------
def sea_wall(g, home):
    """A sea that stands up like a wall, forty blocks high. At its foot lies a strip of open water: a rod thrown at the wall ends up there."""
    G, W = 8, g.size[0]; c = W // 2; top = lambda X: 34 + 5 * np.sin(X / 11.) + 3 * np.sin(X / 4.3) - np.maximum(0, abs(X - c) - c + 16) ** 1.5 * .45; face = lambda X, Y: 14 + 2.6 * np.sin(X / 8. + Y / 7.) + 1.5 * np.sin(X / 3.1 - Y / 4.) - np.maximum(0, Y - 26) * .2
    X, Z = field(g); beach = np.hypot((X - c) / (c + .1), (Z - 14) / 44.) + .08 * g.noise(X * 1., Z * 1., 9, 3) < .98; beach &= Z > 8; ground(g, G, beach, mix(('pale_sand', 7), ('gravel', .7), ('moon_dust', 1))); g.where(0, G + 1, 9, W - 1, g.size[1] - 1, g.size[2] - 1, lambda A, B, C: np.hypot((A - c) / (c + .1), (C - 14) / 44.) < .96, 'air')
    body = lambda A, B, C, d=0: (C < face(A, B) - d) & (C >= 1 + d) & (B < G + top(A) - d) & (abs(A - c) < c - 3 - d); g.where(0, G - 6, 0, W - 1, g.size[1] - 1, 24, lambda A, B, C: body(A, B, C), 'standing_water'); g.where(0, G - 5, 0, W - 1, g.size[1] - 1, 24, lambda A, B, C: body(A, B, C, 1.6), 'water')
    foam = lambda A, B, C: body(A, B, C) & (B >= G + top(A) - 1.6) & (g.noise(A * 1. + C, B * 1., 4, 2) > -.1); g.where(0, G + 10, 0, W - 1, g.size[1] - 1, 24, foam, 'white_stained_glass')
    surf = lambda A, C: (C < face(A, G) + 7.5) & (C >= face(A, G)) & (abs(A - c) < c - 8); g.where(0, G - 3, 0, W - 1, G - 3, 30, lambda A, B, C: surf(A, C), 'pale_sand'); g.where(0, G - 2, 0, W - 1, G, 30, lambda A, B, C: surf(A, C), 'water')
    edge = np.array([[bool(surf(float(x), float(z))) for z in range(min(31, g.size[2]))] for x in range(W)]); [g.set(x, y, z, 'pale_sand') for x in range(1, W - 1) for z in range(1, 30) if not edge[x, z] and (edge[x - 1, z] or edge[x + 1, z] or edge[x, z - 1] or edge[x, z + 1]) for y in (G - 2, G - 1, G) if g.get(x, y, z) in (None, 'air')]
    # a jetty, boats, nets, and lamps along the beach
    g.box(c - 2, G, 18, c + 2, G, 32, 'spruce_planks'); g.box(c - 4, G, 18, c + 4, G, 21, 'spruce_planks'); [(g.box(x, G - 2, z, x, G - 1, z, 'spruce_log[axis=y]')) for x in (c - 2, c + 2) for z in (20, 25)]; [(g.box(x, G + 1, 18, x, G + 3, 18, 'spruce_fence'), g.set(x, G + 4, 18, 'yellow_lamp')) for x in (c - 4, c + 4)]
    for x, z in ((c - 22, 30), (c + 20, 32), (c - 9, 40), (c + 34, 28), (c - 36, 28)): girder_lamp(g, x, G + 1, z, 4)
    boat(upright(g, c + 9, G + 13, 14, 1), 22, 'white_wool', 'dark_oak_planks', 'light_blue_wool')
    g.box(c - 30, G, 32, c - 22, G, 40, 'spruce_planks'); g.mark('waystation:standing_sea', c - 26, G + 1, 36)
    for x, z in ((c - 14, 36), (c + 26, 38), (c + 10, 44)): g.mark('foe:slosh', x, G + 1, z)
    if home: g.house(c + 10, G, 34, c + 18, 41, 4, 'light_blue_terracotta', 'spruce_log', 'district_roof', 'dust_brick', 'spruce_planks', 'west'); g.mark('npc:ster', c + 5, G + 1, 33); g.box(c + 7, G + 1, 31, c + 7, G + 1, 31, 'barrel[facing=up]'); g.set(c + 4, G + 1, 35, 'spruce_stairs[facing=south]')


@build('standing_sea_home', size=(97, 58, 59), base=(48, 8, 30))
def standing_sea_home(g): sea_wall(g, True)
@build('standing_sea_wild', size=(97, 58, 59), base=(48, 8, 30))
def standing_sea_wild(g): sea_wall(g, False)


# --- the Ship Graveyard ----------------------------------------------------------------------------------------------------
def plate(g, x, y, z): g.set(x, y, z, 'loose_plate'); g.mark('search', x, y, z)


def hull(g, x, y, z, L, axis='x', side=1, tilt=0, broken=(), m='spruce_planks', trim='staple_rust', deck=True):
    """A big ship, 13 wide and hollow, so that one can walk through it. broken: parts of its length (from, to) that are gone. Returns (u, v, w) -> cell."""
    at = (lambda u, v, w: (x + side * u, y + v + round(w * tilt), z + w)) if axis == 'x' else (lambda u, v, w: (x + w, y + v + round(w * tilt), z + side * u))
    for u in range(L):
        t = u / (L - 1); half = 6.4 * math.sin(math.pi * min(1, .14 + t * .8)) ** .55
        if any(a <= u <= b for a, b in broken): continue
        for v in range(8):
            r = max(0, round(half - max(0, 3 - v) ** 1.5 * .8))
            for w in range(-r, r + 1):
                skin = abs(w) == r or v == 0 or abs(w) > round(half - max(0, 4 - v) ** 1.5 * .8); inner = v == 5 and deck
                g.set(*at(u, v, w), trim if v == 7 and abs(w) == r else m if skin and v < 8 and (v < 7 or abs(w) == r) else 'dark_oak_planks' if inner else 'air')
    return at


@build('ship_graveyard', size=(121, 50, 101), base=(60, 8, 50))
def ship_graveyard(g):
    """Six wrecks in the dust. Each has two loose plates: one shines from far, one wants to be found."""
    G, c, m = 8, 60, 50; X, Z = field(g); q = np.hypot((X - c) / 60., (Z - m) / 50.) + .1 * g.noise(X * 1., Z * 1., 12, 4) < .97; ground(g, G, q, mix(('moon_dust', 5), ('pale_sand', 3), ('gravel', .5))); g.where(0, G + 1, 0, 120, 49, 100, lambda A, B, C: np.hypot((A - c) / 60., (C - m) / 50.) < .95, 'air')
    mast_ = lambda x, y, z, h, s=0: (g.line((x, y, z), (x + s, y + h, z), 'stripped_spruce_log[axis=y]'), g.set(x + s, y + h + 1, z, 'yellow_lamp'))
    hole = lambda at, u, w0, w1, v0=1, v1=3: [g.set(*at(u + k, v, w), 'air') for k in (-1, 0, 1) for v in range(v0, v1 + 1) for w in range(w0, w1 + 1)]
    # 1: whole, upright. A hole in its side, a ladder to the deck, the mast with a basket on top
    a = hull(g, 14, G + 1, 24, 32); hole(a, 14, 4, 7); hole(a, 15, -7, -4); x, y, z = a(16, 0, 0); mast_(x, y + 1, z, 24); [g.set(x + 1, y + k, z, 'ladder[facing=east]') for k in range(1, 22)]; g.set(x + 1, y + 5, z, 'ladder[facing=east]'); g.where(x - 3, y + 22, z - 3, x + 3, y + 22, z + 3, lambda A, B, C: np.hypot(A - x, C - z) < 3.4, 'spruce_planks'); g.set(x, y + 22, z, 'stripped_spruce_log[axis=y]'); g.set(x + 1, y + 22, z, 'ladder[facing=east]'); g.ring(x, y + 23, z, 3, 'spruce_fence'); plate(g, x - 2, y + 23, z); plate(g, *a(27, 1, 1)); g.set(*a(8, 4, 0), 'yellow_lamp'); g.set(*a(22, 4, 0), 'yellow_lamp')
    # 2: broken in the middle, one half further on
    a = hull(g, 62, G + 1, 18, 34, broken=((14, 20),)); g.set(*a(6, 4, 0), 'yellow_lamp'); g.set(*a(27, 4, 0), 'yellow_lamp'); plate(g, *a(10, 6, 2)); plate(g, *a(30, 1, 0)); x, y, z = a(9, 6, 0); mast_(x, y, z, 12, 3); [g.set(*a(19 - v, v, 0), 'spruce_stairs[facing=west]') for v in range(6)]
    # 3: on its side, one crawls in through the hatch
    a = hull(g, 100, G + 1, 40, 30, 'z', 1, tilt=.35); hole(a, 6, -7, -4, 1, 4); hole(a, 20, -7, -4, 1, 4); g.set(*a(12, 4, 0), 'yellow_lamp'); plate(g, *a(3, 1, 0)); plate(g, *a(24, 1, -1)); x, y, z = a(15, 6, 3); g.line((x, y, z), (x + 14, y + 12, z), 'stripped_spruce_log[axis=y]')
    # 4: only the bow, standing up like a tower. Ledges inside lead to the tip
    for v in range(20):
        r = 5.6 * (1 - (v / 21) ** 2) ** .5; g.where(28, G + 1 + v, 56, 44, G + 1 + v, 72, lambda A, B, C: (abs(A - 36) + abs(C - 64) * .75 <= r + 1), 'dark_oak_planks'); r > 2 and g.where(28, G + 1 + v, 56, 44, G + 1 + v, 72, lambda A, B, C: (abs(A - 36) + abs(C - 64) * .75 <= r - .2), 'air')
    for k in range(6): g.box(34 if k % 2 else 37, G + 3 + k * 3, 63, 35 if k % 2 else 38, G + 3 + k * 3, 65, 'spruce_planks')
    g.box(36, G + 1, 64, 36, G + 18, 64, 'stripped_spruce_log[axis=y]'); g.box(35, G + 1, 68, 37, G + 4, 74, 'air'); g.set(36, G + 1, 60, 'yellow_lamp'); g.set(36, G + 14, 61, 'yellow_lamp'); plate(g, 34, G + 19, 64); g.box(34, G + 18, 63, 35, G + 18, 65, 'spruce_planks'); plate(g, 39, G + 1, 64)
    # 5: buried up to its deck. The plate is in the cabin, the other one under the sand floor of the hold
    a = hull(g, 56, G - 4, 74, 30); X_, Y_, Z_ = a(4, 6, -3); g.hollow(X_, Y_ - 1, Z_, X_ + 6, Y_ + 4, Z_ + 6, 'spruce_planks', floor='dark_oak_planks'); g.box(X_ + 6, Y_, Z_ + 2, X_ + 6, Y_ + 2, Z_ + 4, 'air'); plate(g, X_ + 1, Y_, Z_ + 5); g.set(X_ + 3, Y_ + 3, Z_ + 3, 'yellow_lamp'); [g.set(*a(18 + i, 5, j), 'air') for i in (0, 1, 2) for j in (-1, 0, 1)]; [g.set(*a(21, v, 0), 'ladder[facing=west]') for v in range(1, 6)]; [g.set(*a(22, v, 0), 'spruce_planks') for v in range(1, 5)]; g.set(*a(14, 4, 0), 'yellow_lamp'); plate(g, *a(8, 1, 0)); x, y, z = a(15, 6, 0); mast_(x, y, z, 14, -4)
    # 6: only ribs are left, like a fish somebody has eaten
    for k in range(9):
        r = 6 - abs(k - 4) * .7
        for s in (-1, 1): g.line((84 + k * 3, G + 1, 80), (84 + k * 3, G + 3, 80 + s * r), 'stripped_oak_log[axis=y]'); g.line((84 + k * 3, G + 3, 80 + s * r), (84 + k * 3, G + 8 - abs(k - 4) // 2, 80 + s * (r - 1)), 'stripped_oak_log[axis=y]')
    g.box(82, G + 1, 80, 110, G + 1, 80, 'stripped_oak_log[axis=x]'); plate(g, 96, G + 2, 80); g.rocks(106, G + 1, 84, 2, 'moon_core'); plate(g, 104, G + 1, 82)
    for x, z in ((52, 32), (54, 54), (80, 60), (26, 48), (92, 70), (44, 86), (60, 6)): girder_lamp(g, x, G + 1, z, 4)
    for w, x, z in (('squatter', 50, 44), ('tare', 70, 50), ('tare', 30, 44), ('squatter', 84, 34), ('tare', 76, 66), ('squatter', 48, 80), ('tare', 28, 25)): g.mark(f'foe:{w}', x, G + 1, z)
    for x, z in ((58, 40), (72, 36), (40, 48), (66, 60)): g.rocks(x, G + 1, z, 1.6, 'moon_core')
    g.box(50, G, 88, 58, G, 96, 'spruce_planks'); g.box(50, G + 1, 88, 58, G + 14, 96, 'air'); g.mark('waystation:ship_graveyard', 54, G + 1, 92)


# --- the Lamp Street ---------------------------------------------------------------------------------------------------------
@build('lamp_street', size=(97, 40, 45), base=(48, 7, 22))
def lamp_street(g):
    """A street from the Earth with its houses, torn out as one piece. Every lamp burns, and some of them have teeth."""
    G, c, m = 7, 48, 22; X, Z = field(g); q = (np.maximum(abs(X - c) / 48., abs(Z - m) / 22.) + .1 * g.noise(X * 1., Z * 1., 9, 6) < .92); ground(g, G, q, mix(('stone_bricks', 5), ('cobblestone', 2), ('andesite', 1)), 'cut_edge'); g.where(0, G + 1, 0, 96, 39, 44, lambda A, B, C: np.maximum(abs(A - c) / 48., abs(C - m) / 22.) < .93, 'air')
    g.box(5, G, m - 3, 91, G, m + 3, mix(('stone_bricks', 3), ('smooth_stone', 2))); g.box(5, G, m, 91, G, m, 'cobblestone')
    for k, (x0, w, h, n) in enumerate(((8, 11, 9, 1), (20, 9, 13, 1), (30, 12, 9, 1), (56, 10, 13, 1), (67, 11, 9, 1), (79, 10, 11, 1), (8, 10, 12, 0), (19, 12, 9, 0), (44, 11, 13, 0), (56, 11, 9, 0), (68, 9, 12, 0), (78, 11, 9, 0))):
        z0, z1 = (m - 16, m - 6) if n else (m + 6, m + 16); f = 'south' if n else 'north'; wall = ('white_terracotta', 'red_terracotta', 'light_gray_terracotta', 'orange_terracotta', 'bricks')[k % 5]; x1 = x0 + w - 1; zf = z1 if n else z0; cx = (x0 + x1) // 2
        g.hollow(x0, G, z0, x1, G + h, z1, wall, floor='oak_planks', roof='oak_planks'); [g.box(x, G + 1, z, x, G + h, z, 'dark_oak_log[axis=y]') for x in (x0, x1) for z in (z0, z1)]; g.gable(x0, G + h + 1, z0, x1, z1, ('deepslate_tiles', 'dark_oak_planks', 'brick' + 's')[k % 3], 'z', 1, 1, wall=wall); g.box(x0 + 1, G + 5, z0 + 1, x1 - 1, G + 5, z1 - 1, 'oak_planks')
        for y in range(G + 2, G + h - 1, 4): [g.box(x, y, zf, x + 1, y + 1, zf, 'lit_window') for x in (x0 + 2, x1 - 3) if y > G + 3 or abs(x + .5 - cx) > 1.6]
        if k in (1, 3, 8, 10): g.door(cx, G + 1, zf, 'dark_oak', f, frame='dark_oak_log[axis=y]'); g.table(cx - 1, G + 1, (z0 + z1) // 2, 2, 1, 'oak'); g.set(cx, G + 4, (z0 + z1) // 2, 'yellow_lamp'); g.bed(x0 + 1, G + 1, z0 + 1, 'south', 'red', side=False); g.set(x1 - 1, G + 1, z0 + 1, 'chest[facing=south]' if k in (3, 8) else 'barrel[facing=up]'); k in (3, 8) and g.mark('chest', x1 - 1, G + 1, z0 + 1)
        else: g.door(cx, G + 1, zf, 'dark_oak', f, frame='dark_oak_log[axis=y]'); g.set(cx, G + 4, (z0 + z1) // 2, 'yellow_lamp'); g.crates(cx, G + 1, (z0 + z1) // 2, 3)
    for x in range(10, 90, 10):   # lamps of every kind: posts on both sides, strings over the street
        for z in (m - 4, m + 4): g.lamp_post(x + (z > m) * 4, G + 1, z, 5, 'dark_oak_fence', 'yellow_lamp', 'south' if z < m else 'north', 'stone_bricks')
    for x in range(14, 88, 12): garland(g, m - 5, m + 5, G + 9, x, axis='z')
    g.fountain(46, G + 1, m - 11, 3, 'stone_bricks'); g.tree(38, G + 1, m + 11, 'oak', 8); [g.chair(x, G + 1, m + 8, 'north', 'oak') for x in (34, 36, 40)]
    for w, x, z in (('lamplighter', 16, m), ('lamplighter', 34, m - 1), ('lamplighter', 52, m + 1), ('lamplighter', 70, m), ('lamplighter', 84, m + 1), ('squatter', 46, m + 1), ('squatter', 24, m + 2), ('lamplighter', 46, m - 7)): g.mark(f'foe:{w}', x, G + 1, z)
    g.box(86, G, m - 4, 94, G, m + 4, 'stone_bricks'); g.box(85, G + 1, m - 5, 95, G + 14, m + 5, 'air'); g.mark('waystation:lamp_street', 90, G + 1, m)


# --- the Crack -----------------------------------------------------------------------------------------------------------------
@build('crack', size=(49, 80, 113), base=(24, 66, 56))
def crack(g):
    """A gap in the moon, fifty blocks deep. One falls slowly. Ledges on both walls lead up again, four blocks from one to the next."""
    G, c = 66, 24; X, Z = field(g); off = lambda C: 3.4 * np.sin(C / 13.) + 1.6 * np.sin(C / 5.2); half = lambda C: np.maximum(0, 8.6 * (1 - (abs(C - 56) / 53.) ** 2.6)); D = lambda A, B, C: abs(A - c - off(C)) - half(C) * (.62 + .38 * np.clip((B - 14) / 52., 0, 1)) - 1.1 * np.sin(B / 3.7 + C / 6.)
    rim = (np.hypot((X - c) / 24., (Z - 56) / 56.) + .08 * g.noise(X * 1., Z * 1., 9, 2)) < .98; ground(g, G, rim, mix(('moon_core', 5), ('moon_dust', 3), ('crack_stone', .5))); g.where(0, G + 1, 0, 48, 79, 112, lambda A, B, C: np.hypot((A - c) / 24., (C - 56) / 56.) < .96, 'air')
    g.where(0, 10, 0, 48, G - 1, 112, lambda A, B, C: (D(A, B, C) < 5) & (half(C) > .4), mix(('moon_core', 12), ('crack_stone', 1))); g.where(0, 13, 0, 48, G, 112, lambda A, B, C: (D(A, B, C) < 0) & (half(C) > .4), 'air'); g.where(0, 12, 0, 48, 12, 112, lambda A, B, C: (D(A, B, C) < 1) & (half(C) > .4), mix(('moon_dust', 4), ('crack', 1), ('moon_core', 2)))
    wall = np.argwhere(g.a == g.id('moon_core')); air = g.id('air'); rng = g.rng   # Moonstone sits in the skin of the walls
    for x, y, z in wall[rng.permutation(len(wall))[:9000]]:
        if 13 < y < G - 1 and 1 < x < 47 and (g.a[x - 1, y, z] == air or g.a[x + 1, y, z] == air) and g.noise(z * 1. + y, y * 1.4 - z, 4, 9) > .3 and rng.random() < .5: g.set(x, y, z, 'moonstone_ore')
    # ledges: a zigzag along both walls, one side and then the other
    n = 0
    for y in range(16, G + 1, 4):
        z = 56 + round(30 * math.sin(n * .75)); s = 1 if n % 2 else -1; x = c + off(z) + s * (half(z) * (.62 + .38 * min(1, max(0, (y - 14) / 52))) - 1); g.where(x - 3, y - 1, z - 3, x + 3, y - 1, z + 3, lambda A, B, C: ((A - x) / 3.) ** 2 + ((C - z) / 3.4) ** 2 < 1, 'dust_brick'); g.set(round(x), y - 1, round(z), 'yellow_lamp'); n += 1
    # an iron pole with steps on arms for the way up: each three higher than the last, a light jump
    g.box(round(c + off(56)), 13, 56, round(c + off(56)), G + 5, 56, 'girder[axis=y]'); g.set(round(c + off(56)), G + 6, 56, 'yellow_lamp')
    for k in range(18):
        y = 14 + k * 3; a = k * .9; x, z = c + off(56) + 3.6 * math.sin(a), 56 + 8 * math.cos(a); g.line((c + off(56), y, 56), (x, y, z), 'staple_dark'); g.where(x - 2, y, z - 2, x + 2, y, z + 2, lambda A, B, C: np.hypot(A - x, C - z) < 2.2, mix(('dust_brick', 3), ('staple_iron_plate', 1))); k % 3 == 0 and g.set(round(x), y, round(z), 'yellow_lamp')
    x, z = round(c + off(30)), 30; g.box(x - 2, 13, z - 2, x + 2, 16, z + 2, 'air'); g.box(x - 2, 12, z - 2, x + 2, 12, z + 2, 'staple_iron_plate'); g.set(x, 13, z, 'chest[facing=south]'); g.mark('extra:borrowed_moon:pocket_moon', x, 13, z); [g.set(x + i, 13, z - 2, 'yellow_lamp') for i in (-2, 2)]
    for w, z in (('staple_beetle', 44), ('staple_beetle', 70), ('cutout', 60), ('staple_beetle', 36), ('cutout', 78)): g.mark(f'foe:{w}', round(c + off(z)), 13, z)
    for z in (22, 90): door = round(c + off(z)); staple(g, door - 12, z - 1, G, 25, 9, 'x', 3, mix((IRON, 3), ('staple_rust', 1)))
    for x, z in ((6, 40), (42, 70), (8, 78), (40, 34)): girder_lamp(g, x, G + 1, z, 5)
    g.box(36, G, 50, 46, G, 60, 'dust_brick'); g.box(36, G + 1, 50, 46, G + 13, 60, 'air'); g.mark('waystation:crack', 42, G + 1, 55)


# --- the Grey Fields ---------------------------------------------------------------------------------------------------------
@build('grey_fields', size=(73, 40, 73), base=(36, 5, 36))
def grey_fields(g):
    """Long rows of Moon Potatoes in the dust, a barn that floats a little over the ground, and Drifters over everything."""
    G, c = 5, 36; X, Z = field(g); q = np.hypot(X - c, Z - c) / 36. + .1 * g.noise(X * 1., Z * 1., 11, 8) < .96; ground(g, G, q, 'moon_dust'); g.where(0, G + 1, 0, 72, 39, 72, lambda A, B, C: np.hypot(A - c, C - c) < 34, 'air')
    for x0, z0, x1, z1 in ((8, 14, 28, 30), (44, 12, 62, 28), (12, 44, 30, 60)):
        [g.set(x, G + 1, z, 'dust_potato_plant') for x in range(x0, x1) for z in range(z0, z1) if z % 3 and (x * 7 + z * 3) % 5 and math.hypot(x - c, z - c) < 32]; g.railing([(x0 - 1, G + 1, z0 - 1), (x1, G + 1, z0 - 1), (x1, G + 1, z1)], 'oak_fence')
    # a small piece of the Earth with a barn on it, on one chain
    g.where(42, G + 4, 42, 62, G + 11, 62, lambda A, B, C: np.hypot(A - 52, C - 52) < 9.4 - (G + 11 - B) * 1.1 + g.noise(A * 1., C * 1., 5, 1), mix(('dirt', 5), ('coarse_dirt', 2), ('stone', 1))); g.where(42, G + 11, 42, 62, G + 11, 62, lambda A, B, C: np.hypot(A - 52, C - 52) < 9.4 + g.noise(A * 1., C * 1., 5, 1), 'sewn_turf'); g.house(48, G + 11, 48, 55, 55, 4, 'red_terracotta', 'white_terracotta', 'dark_oak_planks', 'cobblestone', 'oak_planks', 'south'); g.tree(58, G + 12, 56, 'oak', 5)
    g.box(52, G, 52, 52, G + 6, 52, 'chain'); g.box(51, G, 51, 53, G, 53, IRON); g.mark('chest', 53, G + 12, 49); g.set(53, G + 12, 49, 'chest[facing=south]')
    g.box(46, G, 60, 48, G, 62, 'lift_stone'); g.walls(45, G, 59, 49, G, 63, 'office_tile')
    for x, z in ((36, 20), (18, 38), (58, 36), (36, 58), (30, 40)): girder_lamp(g, x, G + 1, z, 4)
    for w, x, z in (('drifter', 20, 22), ('drifter', 52, 20), ('drifter', 22, 52), ('drifter', 40, 44), ('tare', 30, 34), ('tare', 44, 34), ('drifter', 10, 40)): g.mark(f'foe:{w}', x, G + 2, z)
    [scare_(g, x, z, G) for x, z in ((18, 20), (52, 18), (20, 50))]; g.box(32, G, 32, 40, G, 40, 'dust_brick'); g.mark('waystation:grey_fields', 36, G + 1, 36)


def scare_(g, x, z, G): g.box(x, G + 1, z, x, G + 3, z, 'oak_fence'); g.set(x - 1, G + 3, z, 'oak_fence'); g.set(x + 1, G + 3, z, 'oak_fence'); g.set(x, G + 4, z, 'carved_pumpkin[facing=south]')


# --- what grows and lies around ---------------------------------------------------------------------------------------------

@prefab('hay_rick', (7, 6, 7))
def hay_rick(g): g.cyl(3, 1, 3, 2, 3, 'hay_block'); g.disc(3, 4, 3, 1, 'hay_block'); g.set(3, 5, 3, 'oak_fence'); g.set(6, 1, 3, 'hay_block')
@prefab('scarecrow', (3, 6, 3))
def scarecrow(g): g.box(1, 1, 1, 1, 3, 1, 'oak_fence'); g.set(0, 3, 1, 'oak_fence'); g.set(2, 3, 1, 'oak_fence'); g.set(1, 4, 1, 'carved_pumpkin[facing=south]')
@prefab('field_fence', (11, 3, 3))
def field_fence(g): g.box(0, 1, 1, 10, 1, 1, 'oak_fence'); g.set(4, 1, 1, 'air'); g.set(8, 2, 1, 'lantern'); g.set(2, 1, 2, 'regions_unexplored:blue_lupine')
@prefab('tide_pool', (11, 4, 11), base=(5, 2, 5))
def tide_pool(g): g.cyl(5, 1, 5, 4, 1, 'sand'); g.cyl(5, 2, 5, 4, 1, 'water'); g.cyl(5, 0, 5, 5, 2, 'sandstone'); g.cyl(5, 1, 5, 3, 1, 'water'); g.set(4, 1, 4, 'sea_pickle[pickles=3,waterlogged=true]')
@prefab('upturned_boat', (11, 5, 7))
def upturned_boat(g): g.box(1, 1, 1, 9, 1, 5, 'spruce_planks'); g.box(2, 1, 2, 8, 1, 4, 'air'); g.box(1, 2, 2, 9, 2, 4, 'spruce_planks'); g.box(2, 3, 3, 8, 3, 3, 'spruce_slab[type=bottom]'); g.box(5, 1, 5, 6, 1, 5, 'air')
@prefab('buoy', (5, 8, 5))
def buoy(g): g.cyl(2, 1, 2, 1, 2, 'red_concrete'); g.box(2, 3, 2, 2, 5, 2, 'iron_bars'); g.set(2, 6, 2, 'yellow_lamp'); g.set(0, 1, 0, 'chain')
@prefab('net_rack', (9, 5, 3))
def net_rack(g): g.box(1, 1, 1, 1, 3, 1, 'spruce_fence'); g.box(7, 1, 1, 7, 3, 1, 'spruce_fence'); g.box(1, 4, 1, 7, 4, 1, 'spruce_fence'); g.box(2, 2, 1, 6, 3, 1, 'cobweb'); g.set(5, 1, 2, 'barrel[facing=up]')
@prefab('driftwood', (9, 4, 7))
def driftwood(g): g.line((1, 1, 3), (7, 1, 5), 'stripped_oak_log'); g.line((3, 1, 4), (4, 3, 1), 'stripped_oak_log'); g.set(6, 1, 2, 'cobblestone_slab[type=bottom]')
@prefab('shell_heap', (5, 3, 5))
def shell_heap(g): g.disc(2, 1, 2, 1, 'bone_block'); g.set(0, 1, 2, 'dead_brain_coral_block'); g.set(2, 2, 2, 'calcite'); g.set(4, 1, 3, 'quartz_slab[type=bottom]')
@prefab('moon_rock', (9, 7, 9), base=(4, 1, 4))
def moon_rock(g): g.sphere(4, 1, 4, 2.6, mix(('moon_core', 4), ('moon_dust', 1))); g.sphere(6, 1, 6, 1.6, 'moon_core'); g.set(1, 2, 5, 'moon_core')
@prefab('bent_girder', (13, 11, 5), base=(2, 2, 2))
def bent_girder(g): g.box(2, 0, 2, 2, 6, 2, 'girder'); g.line((2, 6, 2), (10, 9, 2), 'girder[axis=x]'); g.box(9, 3, 2, 9, 8, 2, 'chain'); g.set(9, 2, 2, 'yellow_lamp')
@prefab('crate_stack', (6, 6, 6))
def crate_stack(g): g.crates(2, 1, 2, 5); g.set(4, 1, 4, 'barrel[facing=up]')
@prefab('tethered_tree', (13, 22, 13), base=(6, 1, 6))
def tethered_tree(g): g.sphere(6, 11, 6, 2.4, 'cut_edge'); g.tree(6, 13, 6, 'oak', 7); [g.line((6 + a, 10, 6 + b), (6 + a * 5, 1, 6 + b * 5), 'chain') for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]; [g.set(6 + a * 5, 1, 6 + b * 5, IRON) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
@prefab('crack_vent', (11, 9, 11), base=(5, 2, 5))
def crack_vent(g): g.line((1, 2, 4), (9, 2, 6), 'crack'); g.line((4, 2, 9), (6, 2, 1), 'crack'); g.line((1, 1, 4), (9, 1, 6), 'crack_stone', 1); [g.box(x, 2, z, x, 2 + h, z, 'crack_stone') for x, z, h in ((3, 3, 3), (7, 7, 2), (7, 3, 1))]; g.set(3, 6, 3, 'amethyst_cluster[facing=up]')
@prefab('needle', (7, 30, 7), base=(3, 4, 3))
def needle(g): g.line((3, 0, 3), (5, 26, 3), 'staple_bright', 1); g.box(5, 25, 3, 5, 28, 3, 'air'); g.box(4, 25, 3, 4, 28, 3, 'staple_bright'); g.box(6, 25, 3, 6, 28, 3, 'staple_bright'); g.box(4, 29, 3, 6, 29, 3, 'staple_bright'); g.box(5, 25, 4, 5, 26, 6, 'big_rope')
@prefab('crater', (17, 5, 17), base=(8, 3, 8))
def crater(g): g.cyl(8, 3, 8, 7, 2, 'air'); g.cyl(8, 0, 8, 7, 3, 'moon_dust'); g.cyl(8, 2, 8, 5, 2, 'air'); g.cyl(8, 1, 8, 5, 1, 'moon_dust'); g.ring(8, 4, 8, 7, mix(('moon_core', 2), ('moon_dust', 2)), 1); g.box(7, 2, 8, 9, 2, 8, 'staple_scrap')
@prefab('door_staple', (5, 5, 3), base=(2, 1, 1))
def door_staple(g):
    """A staple as big as a door that sticks in the ground."""
    g.box(1, 0, 1, 1, 3, 1, 'staple_scrap'); g.box(3, 0, 1, 3, 3, 1, 'staple_scrap'); g.box(1, 3, 1, 3, 3, 1, 'staple_scrap')
@prefab('small_staple', (13, 9, 3), base=(6, 2, 1))
def small_staple(g): g.box(1, 0, 1, 2, 7, 1, 'staple_scrap'); g.box(10, 0, 1, 11, 7, 1, 'staple_scrap'); g.box(1, 7, 1, 11, 8, 1, 'staple_scrap')
@prefab('lift_hole', (7, 4, 7), base=(3, 1, 3))
def lift_hole(g): g.cyl(3, 0, 3, 3, 2, 'moon_core'); g.cyl(3, 1, 3, 2, 1, 'lift_stone'); g.ring(3, 1, 3, 3, 'crack_stone')
@prefab('lost_lamp', (3, 8, 4), base=(1, 1, 1))
def lost_lamp(g): g.box(1, 0, 1, 1, 5, 1, 'dark_oak_fence'); g.set(1, 6, 1, 'dark_oak_fence'); g.set(1, 6, 2, 'dark_oak_fence'); g.set(1, 5, 2, 'yellow_lamp'); g.set(1, 1, 1, 'stone_bricks')
@prefab('lost_chair', (3, 3, 3))
def lost_chair(g): g.set(1, 1, 1, 'oak_stairs[facing=north]'); g.set(2, 1, 1, 'barrel[facing=up]')
@prefab('piece_of_earth', (23, 36, 23), base=(11, 1, 11))
def piece_of_earth(g):
    """A small piece of the Earth high up on a chain, with a tree on it."""
    g.where(0, 20, 0, 22, 27, 22, lambda X, Y, Z: np.hypot(X - 11, Z - 11) < 8.6 - (27 - Y) * 1.05 + g.noise(X * 1., Z * 1., 5, 2), mix(('dirt', 5), ('coarse_dirt', 2), ('stone', 1))); g.where(0, 27, 0, 22, 27, 22, lambda X, Y, Z: np.hypot(X - 11, Z - 11) < 8.6 + g.noise(X * 1., Z * 1., 5, 2), 'sewn_turf'); g.tree(11, 28, 11, 'oak', 6); g.box(11, 1, 11, 11, 20, 11, 'chain'); g.box(10, 0, 10, 12, 1, 12, IRON)


site('town', 'Yellow Town', 0, 0, icon='town', hint='Safe. Forge, kitchen, mixer and your way home.', safe=True, known=True)
site('tall_office', 'The Tall Office', 0, at=(0, -112), rise=0, pad=8, icon='boss', known=True, hint='The Moon Thief lives on the top floor. Put the Little Earth on the altar.')
site('standing_sea_home', 'The Standing Sea', 250, 105, pad=12, icon='anchor', known=True, hint='A sea like a wall. Throw your fishing rod at it from the beach.', id='standing_sea')
site('ship_graveyard', 'The Ship Graveyard', 330, 128, pad=12, icon='boat', known=True, hint='Six broken ships. Each one has two loose plates.')
spread('standing_sea', ['standing_sea_wild'], zones=['standing_sea'], pad=8); spread('ship_graveyard', ['ship_graveyard'], zones=['standing_sea'], pad=8); spread('lamp_street', ['lamp_street'], zones=['lamp_street'], pad=8); spread('crack', ['crack'], zones=['crack'], pad=8); spread('grey_fields', ['grey_fields'], zones=['grey_fields'], pad=8)
