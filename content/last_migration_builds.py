"""Buildings of the Walking Town: the town on the big beast, the Sunken Town, Heel Lake and the small places on the plains. The rooms of the dungeons are in last_migration_rooms.py."""
import math, re
import numpy as np
from wk import *
from rooms import *
from grid import solid

MEANT = [('heel_lake', None, 'loose:spruce_planks', 'rafts on the water'), ('yonder', (-12, 3, 4, 3, 3, 26), 'edge', 'the feet of the beast, three high')]

BOARDS, ROOFS = dict(school='board_bone', lamp='board_red'), dict(school='red_felt', lamp='board_ochre')
GROUND = mix(('road_earth', 6), ('coarse_dirt', 2), ('gravel', 1))
WALL = mix(('road_slate', 5), ('stone', 1), ('cobblestone', 2)); SLATE_WALL = mix(('road_slate', 6), ('stone', 2), ('cobblestone', 1), ('tuff', 1))
SHELF = mix(('shelf_rock', 7), ('orange_terracotta', 1), ('terracotta', 1))
POST = 'rope_beam[axis=y]'


def span(g, X, Z, y0, y1, m):
    """Fills columns from y0 to y1, each with its own heights."""
    y0, y1 = np.broadcast_to(y0, X.shape), np.broadcast_to(y1, X.shape)
    if X.size:
        for y in range(int(y0.min()), int(y1.max()) + 1): k = (y0 <= y) & (y <= y1); g.put(X[k], np.full(int(k.sum()), y), Z[k], m)


def stair_sign(g, x, y, z, facing):
    """The small painted stair on every house of Overmorrow."""
    f = g._frame(x, y, z, facing)
    g.fill([f(i, j) for i in range(-1, 2) for j in range(3)], 'board_bone'); g.fill([f(-1, 0), f(0, 0), f(1, 0), f(0, 1), f(1, 1), f(1, 2)], 'red_felt')


def table(g, x, y, z, w=2, d=1, m='spruce', **k): g.table(x, y, z, w, d, m, **k); g.box(x, y, z, x + w - 1, y, z + d - 1, 'camp_table')


def tie(g, x, y, z, m, d=1, most=30):
    """From here up (d=1) or down (d=-1) to whatever comes first, so that nothing hangs in the air."""
    n = 0
    while n < most and g.free(x, y + d * n, z): n += 1
    if 0 < n < most: g.box(x, y, z, x, y + d * (n - 1), z, m)


def guard(g, x0, y0, z0, x1, y1, z1, fall=4, m='spruce_planks', rail='spruce_fence'):
    """Wherever one could walk off a made floor in this box and fall: a board beside it and a rail on the board."""
    base = g.base[1]; hard = lambda x, y, z: (g.get(x, y, z) is None and y <= base) or not g.free(x, y, z) and solid(g.get(x, y, z)); add = set()
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(y0, y1 + 1):
                f = g.get(x, y - 1, z)
                if not f or not re.search('planks|stairs|slab|beam|board_|road_|felt', f) or hard(x, y, z) or hard(x, y + 1, z): continue
                for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if all(g.free(x + a, y + k, z + b) and not hard(x + a, y + k, z + b) for k in range(-fall, 2)): add.add((x + a, y, z + b))
    for x, y, z in add: g.set(x, y - 1, z + 0, m)
    for x, y, z in add: g.set(x, y, z, rail)


def fallen(g):
    """Takes away what holes and weather have cut off from the ground."""
    from scipy import ndimage
    lab, n = ndimage.label(g.a > 1, np.ones((3, 3, 3))); held = np.zeros(n + 1, bool); held[np.unique(lab[:, :g.base[1] + 2])] = True; g.a[(lab > 0) & ~held[lab]] = 1


def hut(g, x0, y, z0, x1, z1, wall, roof, door='south', h=5, along='x', lamp='amber_lamp', doorx=None):
    """A painted house: y is its floor. Everything Overmorrow builds looks like this, on a beast or off it."""
    g.box(x0, y, z0, x1, y, z1, 'spruce_planks'); g.box(x0 + 1, y + 1, z0 + 1, x1 - 1, y + h + 1, z1 - 1, 'air'); g.walls(x0, y + 1, z0, x1, y + h, z1, wall)
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, y + 1, z, x, y + h, z, POST)
    g.walls(x0, y + h, z0, x1, y + h, z1, 'rope_beam[axis=x]')
    g.gable(x0, y + h + 1, z0, x1, z1, roof, along, 1, 1, wall=wall)
    cx, cz = doorx or (x0 + x1) // 2, (z0 + z1) // 2; dx, dz = {'south': (cx, z1), 'north': (cx, z0), 'east': (x1, cz), 'west': (x0, cz)}[door]
    for f, n, fixed in (('south', x1 - x0, z1), ('north', x1 - x0, z0), ('east', z1 - z0, x1), ('west', z1 - z0, x0)):
        for t in range(3, n - 1, 5):
            x, z = (x0 + t, fixed) if f in ('south', 'north') else (fixed, z0 + t)
            if f == door and abs(x - dx) + abs(z - dz) < 4: continue
            g.window(x, y + 2, z, 2, 2, f, 'glass_pane', None, style='flat', sill=False, shutters='spruce')
    g.door(dx, y + 1, dz, 'spruce', door, frame=POST); f = g._frame(dx, y + 1, dz, door); g.set(*f(2, 2, 1), lamp)
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2; tie(g, mx, y + h + 1, mz, 'chain'); g.set(mx, y + h, mz, lamp)
    return dx, dz


def hearth(g, x, y, z, facing='south', pipe=9):
    """A stove without a container in it, so that nothing can be lost when the house is packed."""
    f = g._frame(x, y, z, facing); g.fill([f(i, j) for i in (-1, 0, 1) for j in (0, 1)], 'bricks'); g.set(*f(0, 0), 'campfire[lit=true]'); g.set(*f(-1, 1), 'water_cauldron[level=3]'); g.set(*f(1, 1), 'cauldron'); g.set(*f(0, 1), 'iron_trapdoor[half=bottom,open=false]'); g.fill([f(0, j, -1) for j in range(pipe)], 'bricks')


def crates(g, x, y, z, n=5): g.crates(x, y, z, n, mix(('packing_crate[axis=y]', 3), ('packing_crate[axis=x]', 2), ('hay_block', 1)))


def books(g, x, y, z, w, h, facing): g.shelf(x, y, z, w, h, facing, m=mix(('bookshelf', 1)))


def field(g): return np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij')


def hills(g, y, where, high, top, under, cell=17, seed=3, sharp=1.0):
    """Rolling ground from y up where the test holds; it fades out at the edge of the grid, so no site ends in a line."""
    X, Z = field(g); n = g.noise(X * 1., Z * 1., cell, seed) * .65 + g.noise(X * 1., Z * 1., cell / 2.6, seed + 1) * .35; edge = np.minimum.reduce([X, Z, g.size[0] - 1 - X, g.size[2] - 1 - Z]); w = where(X, Z)
    h = np.round(np.clip((n * .5 + .5) ** sharp * high * np.clip(w, 0, 1) * np.clip(edge / 9, 0, 1), 0, 99)).astype(int); q = h > 0
    span(g, X[q], Z[q], y + 1, y + h[q], under); span(g, X[q], Z[q], y + h[q], y + h[q], top); return h


def windmill(g, x, y, z, h, color='sail_cloth', facing='south', turn=.4):
    """A tall mast tower with four real sails."""
    g.cone(x, y, z, 4, h, mix(('board_ochre', 3), ('spruce_planks', 2)), 2.2); g.cyl(x, y + h, z, 3.4, 1, 'rope_beam[axis=y]'); g.cone(x, y + h + 1, z, 3.4, 5, 'red_felt'); g.box(x - 1, y, z + 3, x + 1, y + 2, z + 5, 'air'); s = 1 if facing == 'south' else -1; f = z + s * 4; o = (x, y + h - 3, f); g.line((x, o[1], z), o, 'rope_beam[axis=z]')
    for q in range(4):
        a = turn + q * math.pi / 2; ux, uy = math.cos(a), math.sin(a); L = h * .62; g.line(o, (x + ux * L, o[1] + uy * L, f), 'stripped_spruce_log')
        for i in range(4, int(L)): [g.set(round(x + ux * i - uy * w), round(o[1] + uy * i + ux * w), f, color if (i + w) % 5 else 'spruce_fence') for w in range(1, 5)]


def lights(g, p, q, sag=4, every=5):
    """A string of lamps that never tears: where its height changes, the chain runs down as well."""
    n = int(math.dist(p, q)); run = f'chain[axis={"x" if abs(p[0] - q[0]) > abs(p[2] - q[2]) else "z"}]'; last = None
    for i in range(n + 1):
        t = i / max(1, n); x, y, z = (round(a + (b - a) * t) for a, b in zip(p, q)); y -= round(sag * 4 * t * (1 - t))
        if last:
            u, v, w = last; hi = max(v, y); k = (u, w) if y > v else (x, z)
            if x != u and z != w: g.soft(x, hi, w, run)
            for h in range(min(v, y), hi + 1): g.soft(k[0], h, k[1], 'chain' if h > min(v, y) else run)
        g.soft(x, y, z, run); last = (x, y, z); every and i % every == 2 and g.soft(x, y - 1, z, 'amber_lamp')


def blob3(g, c, r, m, p=2.0, lo=None):
    """A rounded body part: centre, half axes."""
    (x, y, z), (a, b, d) = c, r; g.where(x - a, max(1, y - b if lo is None else lo), z - d, x + a, y + b, z + d, lambda X, Y, Z: abs((X - x) / a) ** p + abs((Y - y) / b) ** p + abs((Z - z) / d) ** p <= 1, m)


def wind(g, x, y, z, r0, r1, h, m='spruce_planks', rail='spruce_fence', start=0.):
    """A stair of half steps round something thick. Rises half a block for every block walked."""
    R = (r0 + r1) / 2; n = int(h * 2); step = 1.0 / R; X, Z = np.meshgrid(np.arange(math.floor(x - r1) - 1, math.ceil(x + r1) + 2), np.arange(math.floor(z - r1) - 1, math.ceil(z + r1) + 2), indexing='ij'); D = np.hypot(X - x, Z - z); A = np.arctan2(Z - z, X - x); band = (D >= r0) & (D <= r1); last = None
    for k in range(n + 1):
        a = start + k * step; q = band & (abs((A - a + math.pi) % (2 * math.pi) - math.pi) <= step * .8); Y = y + k // 2; xs, zs = X[q], Z[q]
        for j in range(1, 4): g.put(xs, np.full(xs.shape, Y + j), zs, 'air')
        g.put(xs, np.full(xs.shape, Y), zs, f'spruce_slab[type={"top" if k % 2 else "bottom"}]'); e = q & (D > r1 - 1)
        if k % 2 == 0: g.put(X[e], np.full(int(e.sum()), Y + 1), Z[e], rail)
        last = (x + R * math.cos(a), Y, z + R * math.sin(a), a)
        if k % 14 == 7: g.set(x + (r1 + .2) * math.cos(a), Y + 2, z + (r1 + .2) * math.sin(a), 'amber_lamp')
    return last


def storey(g, x0, y, z0, x1, z1, wall, m='spruce_planks', h=6, seed=0):
    """One floor of the Stack: posts, windows that glow, a ledge all round. Floor at y, next floor at y+h."""
    g.box(x0 - 2, y, z0 - 2, x1 + 2, y, z1 + 2, m); g.box(x0, y + 1, z0, x1, y + h - 1, z1, 'air'); g.walls(x0, y + 1, z0, x1, y + h - 1, z1, wall); g.walls(x0, y + h - 1, z0, x1, y + h - 1, z1, 'rope_beam[axis=x]')
    for x in range(x0, x1 + 1):
        for z in ((z0, z1) if x not in (x0, x1) else range(z0, z1 + 1)):
            t = (x - x0) + (z - z0)
            if x in (x0, x1) and z in (z0, z1) or t % 6 == 0: g.box(x, y + 1, z, x, y + h - 1, z, POST)
            elif t % 6 in (2, 3, 4) and h > 4: g.box(x, y + 2, z, x, y + 3, z, 'glass_pane' if (t // 6 + seed) % 3 else 'amber_lamp')
    for i, x in enumerate(range(x0 - 2, x1 + 3, 3)): [g.set(x, y - 1, z, 'spruce_stairs[facing=%s,half=top]' % f) for z, f in ((z0 - 2, 'south'), (z1 + 2, 'north'))]
    g.railing([(x0 - 2, y + 1, z0 - 2), (x1 + 2, y + 1, z0 - 2), (x1 + 2, y + 1, z1 + 2), (x0 - 2, y + 1, z1 + 2), (x0 - 2, y + 1, z0 - 2)], 'spruce_fence')
    for x in (x0 - 2, x1 + 2):
        for z in (z0 - 2, z1 + 2): g.set(x, y + 2, z, 'amber_lamp')


def flight(g, x, y, z, h, facing, w=2):
    """A stair through the floor above, with room for heads."""
    o = DIRS[facing]; s = DIRS[OPP[facing]]
    for k in range(h):
        X, Z = x + o[0] * k, z + o[1] * k; a = (0, 1) if o[0] else (1, 0)
        for i in range(w): px, pz = X + a[0] * i, Z + a[1] * i; g.box(px, y + k + 1, pz, px, y + k + 4, pz, 'air'); g.set(px, y + k, pz, f'spruce_stairs[facing={facing}]'); k and g.set(px, y + k - 1, pz, f'spruce_stairs[facing={OPP[facing]},half=top]')


def cart(g, x, y, z, turn=0, wheels=(1, 1, 1, 1), load=4):
    """A cart as the road left it: some wheels, some load."""
    g.box(x - 4, y + 2, z - 2, x + 4, y + 2, z + 2, 'spruce_planks'); g.walls(x - 4, y + 3, z - 2, x + 4, y + 3, z + 2, 'spruce_fence'); g.box(x - 4, y + 3, z - 2, x - 4, y + 4, z + 2, 'spruce_planks')
    for on, (a, b) in zip(wheels, ((-3, 3), (3, 3), (-3, -3), (3, -3))): on and g.ring(x + a, y + 2, z + b, 2, 'rope_beam', axis='z')
    crates(g, x, y + 3, z, load)


def fix_reeds(g):
    for name in ('lantern_reed', 'hat_high_grass'):
        for q in np.argwhere(g.a == g.id(f'{name}[half=lower]')):
            if q[1] + 1 < g.size[1] and g.free(q[0], q[1] + 1, q[2]): g.set(q[0], q[1] + 1, q[2], f'{name}[half=upper]')



def furnish(g, k, x0, y, z0, x1, z1):
    """Inside of the two houses on the smaller beasts, y is the cell above the floor. The door is in the south wall."""
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2; bed = lambda x, z, c: g.bed(x, y, z, 'south', c, side=False)
    g.rug(mx - 3, y, mz - 2, mx + 3, mz + 2, 'green' if k == 'school' else 'yellow')
    if k == 'school':
        [g.chair(x, y, z, 'north', 'spruce') for x in range(x0 + 3, x1 - 2, 2) for z in (mz, mz + 2, mz + 4)]; g.box(mx - 3, y + 1, z0 + 1, mx + 3, y + 3, z0 + 1, 'green_terracotta'); g.box(mx - 3, y, z0 + 1, mx + 3, y, z0 + 1, 'spruce_slab[type=top]'); books(g, x0 + 1, y, mz, 5, 3, 'east'); g.set(x1 - 1, y, z0 + 1, 'cartography_table')
    if k == 'lamp':
        bed(x0 + 1, z0 + 1, 'yellow'); g.box(mx, y, z0 + 2, mx, y + 10, z0 + 2, 'rope_beam[axis=y]'); g.ladder(mx, y, z0 + 3, 11, 'south'); [g.set(x1 - 1, y + j, z, 'amber_lamp' if (j + z) % 2 else 'glass') for j in (0, 1, 2) for z in range(z0 + 2, mz + 2)]; table(g, x0 + 3, y, mz + 3, 2, 1, 'spruce')


_beasts = {}


def beast(kind):
    """A kneeling amble, nose to the east, with a whole house strapped to its back. 48 long."""
    if kind in _beasts: return _beasts[kind]
    g = Grid((48, 46, 30), (24, 0, 13), seed=len(kind) * 7 + ord(kind[0])); z0 = 13; hide = mix(('amble_hide', 9), ('brown_terracotta', 1))
    body = lambda X, Y, Z: abs((X - 18.5) / 16.5) ** 3 + abs((Z - z0) / 8.8) ** 2.6 + abs((Y - 6) / 6.9) ** 3 <= 1
    g.where(1, 1, 2, 36, 12, 24, body, hide); g.where(1, 1, 2, 36, 3, 24, body, 'amble_belly')
    for x in (9, 28): g.where(x - 9, 1, 2, x + 9, 12, 24, lambda X, Y, Z: ((X - x) / 7.5) ** 2 + ((Z - z0) / 10.2) ** 2 + ((Y - 6) / 6.4) ** 2 <= 1, hide)
    for x in (8, 18, 28):                                # six folded legs, toes forward
        for s in (-1, 1) if x > 8 else (-1,):           # the hind leg beside the stair is tucked in
            q = z0 + s * 9; g.sphere(x, 3, q, 3.4, hide, squash=.95); g.box(x + 2, 1, q - 1, x + 5, 2, q + 1, 'amble_hide'); g.box(x + 5, 1, q - 2, x + 6, 2, q + 2, 'amble_toe'); [g.set(x + 7, 1, q + i, 'amble_toe_stairs[facing=west]') for i in (-2, 0, 2)]
    for x in (13, 25): g.where(x, 1, 2, x + 1, 12, 24, lambda X, Y, Z: body(X, Y, Z) & ~(abs((Z - z0) / 7.6) ** 2.6 + abs((Y - 6) / 5.8) ** 3 <= .93), 'harness')
    g.line((32, 9, z0), (40, 5, z0), hide, 3.6); g.line((33, 12, z0), (39, 8, z0), 'amble_belly', 1)
    g.where(35, 1, 6, 47, 10, 20, lambda X, Y, Z: ((X - 41) / 5) ** 2 + ((Y - 4.8) / 4.2) ** 2 + ((Z - z0) / 4.2) ** 2 <= 1, hide); g.where(42, 1, 8, 47, 5, 18, lambda X, Y, Z: ((X - 43.5) / 3.2) ** 2 + ((Y - 3.2) / 2.6) ** 2 + ((Z - z0) / 3.3) ** 2 <= 1, 'amble_belly')
    for s in (-1, 1): g.box(42, 6, z0 + s * 4, 43, 6, z0 + s * 4, 'amble_eye'); g.set(46, 4, z0 + s, 'black_terracotta'); g.box(38, 5, z0 + s * 5, 40, 7, z0 + s * 5, hide); g.box(37, 3, z0 + s * 6, 39, 6, z0 + s * 6, 'amble_hide')
    g.box(40, 2, z0 - 1, 40, 9, z0 + 1, 'harness'); g.set(41, 1, z0, 'gold_block'); g.line((3, 9, z0), (0, 2, z0), hide, 1); g.sphere(1, 2, z0, 1.5, 'amble_belly')
    # the deck
    for z in (5, 13, 21): g.box(7, 12, z, 32, 12, z, 'rope_beam[axis=x]')
    g.box(7, 13, 4, 32, 13, 22, 'spruce_planks'); g.walls(7, 13, 4, 32, 13, 22, 'rope_beam[axis=x]'); g.railing([(7, 14, 22), (7, 14, 4), (32, 14, 4), (32, 14, 22), (24, 14, 22)], 'spruce_fence')
    g.stairs(6, 1, 23, 13, BOARDS[kind], 'east', 2); g.box(19, 13, 23, 23, 13, 24, 'spruce_planks'); g.box(7, 14, 22, 18, 14, 22, 'spruce_fence'); g.box(19, 14, 22, 23, 15, 22, 'air'); g.box(24, 14, 23, 24, 14, 24, 'spruce_fence'); [g.box(x, 1, 24, x, 12, 24, POST) for x in (20, 23)]
    for x, z in ((7, 4), (32, 4), (32, 22), (7, 22)): g.box(x, 14, z, x, 16, z, 'spruce_fence'); g.set(x, 17, z, 'amber_lamp')
    for x in (10, 22, 30): g.box(x, 8, 2, x + 2, 10, 3, 'packing_crate[axis=x]'); g.box(x, 11, 3, x, 13, 3, 'chain')   # what hangs on the outer flank
    g.box(14, 8, 2, 19, 9, 3, 'red_felt'); [g.box(x, 10, 3, x, 13, 3, 'chain') for x in (14, 19)]
    hut(g, 12, 13, 6, 28, 20, BOARDS[kind], ROOFS[kind], 'south', 5, 'x', doorx=21); furnish(g, kind, 12, 14, 6, 28, 20); stair_sign(g, 15, 16, 21, 'south'); g.set(21, 14, 21, 'air')
    if kind == 'school': [(g.box(x, 27, z, x, 32, z, POST), tie(g, x, 26, z, POST, -1)) for x in (18, 22) for z in (11, 15)]; g.hip(18, 33, 11, 22, 15, 'red_felt'); g.set(20, 31, 13, 'bell[attachment=ceiling]'); g.box(18, 32, 11, 22, 32, 15, 'spruce_planks')
    if kind == 'lamp': g.box(20, 27, 13, 20, 33, 13, POST); tie(g, 20, 26, 13, POST, -1); g.box(17, 33, 10, 23, 33, 16, 'spruce_planks'); g.box(18, 34, 11, 22, 38, 15, 'amber_lamp'); [g.box(x, 34, z, x, 39, z, 'harness') for x in (17, 23) for z in (10, 16)]; g.hip(17, 40, 10, 23, 16, 'slate_shingle'); g.railing([(17, 34, 11), (17, 34, 15)], 'spruce_fence')
    guard(g, 5, 2, 22, 24, 15, 24); guard(g, 33, 14, 8, 36, 14, 18)
    _beasts[kind] = g; return g


# --- the town ----------------------------------------------------------------------------------------------------------
HIDE_ = mix(('amble_hide', 8), ('brown_terracotta', 1), ('yonder_moss', 1)); DECK = 67
YCOL = dict(red=('board_red', 'slate_shingle'), ochre=('board_ochre', 'red_felt'), blue=('board_blue', 'tread_felt'), green=('board_green', 'slate_shingle'), bone=('board_bone', 'red_felt'))
YLAMPS = '-43,1,1,l 26,1,9,l -58,1,-3,l 18,1,2,l 38,1,3,l -32,1,3,l 6,1,20,l -27,1,-19,l 4,29,22,l -21,1,18,l 39,1,-6,l 17,1,-4,l -2,1,-6,l -42,2,-7,l 9,1,3,l 3,1,-20,l -16,1,2,l 46,1,4,l -2,66,6,h0 1,22,7,h0 -14,66,-6,h0 20,1,8,l -16,78,-5,l -9,16,5,h4 -16,1,21,l -36,1,16,l -60,1,7,l 25,1,-8,l -19,72,-4,h0 -39,1,-17,l -37,1,6,l 9,1,15,l 32,1,7,l -61,1,-10,l -25,1,21,l'                 # more lamps where it was too dark (tools/light.py)


def big_beast(g):
    """The biggest of them: six legs as thick as towers, a deck on her back and six floors of houses on the deck."""
    cz, y0 = 38, 2
    # legs first: six of them, one in the air
    feet = [(38, -15), (36, 15), (78, -15), (82, 15), (118, -15), (124, 15)]; lifted = 5
    for i, (x, s) in enumerate(feet):
        z, up = cz + s, 11 if i == lifted else 0; top = (x + (4 if x < 60 else 0 if x < 100 else -6), 44, cz + s * .8); knee = (x + (3 if i != lifted else 7), 24 + up * .6, z); foot = (x, 5 + up, z)
        g.line(top, knee, HIDE_, 8.4); g.line(knee, foot, HIDE_, 6.4); g.sphere(knee[0] + 2, knee[1], z, 7.4, HIDE_); g.cyl(x + 1, max(1, 1 + up), z, 8.4, 5, HIDE_); g.cyl(x + 1, 1 + up, z, 8, 1, 'amble_belly')
        for k in (-5, 0, 5): g.sphere(x + 8.4, 2.4 + up, z + k, 3, 'amble_toe', squash=.9)
        for dy in (0, 1, 2): g.ring(knee[0] - 1, 34 + dy, cz + s * .87, 9, 'harness' if dy == 1 else 'red_felt', 1.6) if i in (0, 3, 4) else None
    # body, humps, neck, head
    blob3(g, (80, 46, cz), (60, 17.5, 20), HIDE_, 2.5); blob3(g, (42, 48, cz), (24, 19, 22), HIDE_, 2.3); blob3(g, (118, 49, cz), (24, 19.5, 22.5), HIDE_, 2.3); blob3(g, (80, 40, cz), (56, 13, 17), 'amble_belly', 2.4)
    for a, b, r in (((132, 52, cz), (150, 62, cz), 10.5), ((148, 61, cz), (158, 63, cz), 9)): g.line(a, b, HIDE_, r)
    blob3(g, (160, 62, cz), (13, 10.5, 10.5), HIDE_, 2.3); blob3(g, (169, 57, cz), (8, 7.5, 8), 'amble_belly', 2.2); [g.sphere(176, 58, cz + s * 3, 1.2, 'black_terracotta') for s in (-1, 1)]
    for s in (-1, 1):
        g.sphere(164, 65, cz + s * 9.6, 2.2, 'amble_eye'); g.line((163, 69, cz + s * 8), (168, 68, cz + s * 9), HIDE_, 1.4)
        g.where(140, 60, cz - 38, 162, 92, cz + 38, lambda X, Y, Z: (abs((X - 151) - (Y - 72) * -.18) < 1.4) & (((Y - 73) / 11.) ** 2 + ((Z - cz - s * 17) / 9.) ** 2 < 1), HIDE_); g.where(140, 60, cz - 38, 162, 92, cz + 38, lambda X, Y, Z: (abs((X - 152.6) - (Y - 72) * -.18) < 1) & (((Y - 73) / 8.) ** 2 + ((Z - cz - s * 17) / 6.) ** 2 < 1), 'amble_belly'); g.sphere(151, 67, cz + s * 11, 4, HIDE_)
        g.line((168, 52, cz + s * 8), (175, 44, cz + s * 11), 'amble_toe', 2); g.line((175, 44, cz + s * 11), (177, 50, cz + s * 13), 'amble_toe', 1.2); g.box(175, 38, cz + s * 11, 175, 42, cz + s * 11, 'chain'); g.sphere(175, 36, cz + s * 11, 1.6, 'amber_lamp')
    g.line((18, 50, cz), (8, 34, cz), HIDE_, 3); g.line((8, 34, cz), (5, 18, cz + 3), HIDE_, 1.6); g.sphere(5, 15, cz + 3, 3.4, 'yonder_moss')
    # the meadow on her: moss, grass, small trees where nobody has built
    P_ = np.argwhere((g.a[:, 1:, :] <= 1) & (g.a[:, :-1, :] > 1)); rng = g.rng
    ids = {g.id(n) for n in ('amble_hide', 'brown_terracotta', 'yonder_moss')}
    for x, y, z in P_:
        if y > 44 and g.a[x, y, z] in ids and g.noise(x * 1., z * 1., 9, 3) > -.1: g.a[x, y, z] = g.id('yonder_moss'); rng.random() < .3 and y + 1 < 120 and g.set(x, y + 1, z, ('short_grass', 'fern', 'regions_unexplored:orange_coneflower', 'short_grass')[int(rng.integers(4))])
    # harness: three girdles and the deck
    for x in (52, 80, 106): g.where(x - 1, 22, 8, x + 1, 68, 68, lambda X, Y, Z: (abs((Y - 46) / 19.) ** 2.5 + abs((Z - cz) / 21.8) ** 2.5 <= 1.06) & (abs((Y - 46) / 17.5) ** 2.5 + abs((Z - cz) / 20.) ** 2.5 > .97), 'harness')
    d0, d1, e0, e1 = 24, 132, cz - 25, cz + 25; Y = DECK; oval = lambda X, Z: abs((X - 78) / 55.) ** 5 + abs((Z - cz) / 25.6) ** 5
    g.where(d0 - 2, Y + 1, e0 - 2, d1 + 2, 121, e1 + 2, lambda X, Y_, Z: oval(X, Z) <= 1.02, 'air'); g.where(d0 - 2, Y, e0 - 2, d1 + 2, Y, e1 + 2, lambda X, Y_, Z: oval(X, Z) <= 1, mix(('spruce_planks', 6), ('regions_unexplored:maple_planks', 1), ('stripped_spruce_log[axis=x]', 1))); g.where(d0 - 2, Y - 1, e0 - 2, d1 + 2, Y - 1, e1 + 2, lambda X, Y_, Z: (oval(X, Z) <= .98) & ((X % 9 == 0) | (abs(Z - cz) % 12 == 0)), 'rope_beam[axis=z]')
    g.where(d0 - 2, Y, e0 - 2, d1 + 2, Y, e1 + 2, lambda X, Y_, Z: (oval(X, Z) <= 1) & (oval(X, Z) > .88), 'rope_beam[axis=x]'); g.where(d0 - 2, Y + 1, e0 - 2, d1 + 2, Y + 1, e1 + 2, lambda X, Y_, Z: (oval(X, Z) <= 1) & (oval(X, Z) > .887), 'spruce_fence')
    for x in range(30, 130, 9):                          # brackets, lamps and long cloths over the side
        for s in (-1, 1):
            g.line((x, Y - 1, cz + s * 24), (x, Y - 9, cz + s * 19), 'rope_beam[axis=y]')
            if g.free(x, Y, cz + s * 25): continue   # the deck is an oval
            g.box(x, Y + 1, cz + s * 25, x, Y + 4, cz + s * 25, 'spruce_fence'); g.set(x, Y + 5, cz + s * 25, 'amber_lamp')
            if x % 2: g.box(x + 3, Y - 15, cz + s * 26, x + 6, Y, cz + s * 26, ('red_felt', 'kite_blue', 'kite_red')[x // 9 % 3]); g.box(x + 4, Y - 17, cz + s * 26, x + 5, Y - 16, cz + s * 26, ('red_felt', 'kite_blue', 'kite_red')[x // 9 % 3])
    # the way up: round the middle leg on the south side, then along her flank
    lx, lz = 82, cz + 15; end = wind(g, lx + 1, 3, lz, 9.4, 12.2, 27, start=1.6); ex, ey, ez = round(end[0]), end[1], round(end[2])
    fz = cz + 29; g.box(min(ex, 72) - 1, 30, fz - 2, max(ex, 96) + 1, 30, fz + 1, 'spruce_planks'); g.box(min(ex, 72) - 1, 31, fz - 2, max(ex, 96) + 1, 34, fz + 1, 'air'); g.line((ex, 30, ez), (ex, 30, fz), 'spruce_planks', 1.4); g.where(ex - 2, 31, min(ez, fz) - 1, ex + 2, 33, max(ez, fz) + 1, lambda X, Y_, Z: True, 'air')
    for k in range(18): x = 92 - k; g.box(x, 31 + k + 1, fz, x, 31 + k + 4, fz + 1, 'air'); [g.set(x, 31 + k, fz + i, 'spruce_stairs[facing=west]') for i in (0, 1)]; [g.set(x, 30 + k, fz + i, 'spruce_stairs[facing=east,half=top]') for i in (0, 1)]; g.set(x, 32 + k, fz + 2, 'spruce_fence'); g.set(x, 31 + k, fz + 2, 'rope_beam[axis=x]')
    g.box(70, 48, fz - 1, 74, 48, fz + 2, 'spruce_planks'); g.box(70, 49, fz - 1, 74, 53, fz + 2, 'air'); g.railing([(70, 49, fz - 1), (70, 49, fz + 2), (73, 49, fz + 2)], 'spruce_fence')
    for k in range(19): x = 74 + k; g.box(x, 49 + k + 1, fz - 2, x, 49 + k + 4, fz - 1, 'air'); [g.set(x, 49 + k, fz - 2 + i, 'spruce_stairs[facing=east]') for i in (0, 1)]; [g.set(x, 48 + k, fz - 2 + i, 'spruce_stairs[facing=west,half=top]') for i in (0, 1)]
    g.box(93, Y, fz - 6, 96, Y, fz, 'spruce_planks'); g.box(93, Y + 1, fz - 8, 95, Y + 5, fz - 1, 'air'); g.railing([(93, Y + 1, fz), (96, Y + 1, fz), (96, Y + 1, fz - 4)], 'spruce_fence'); [g.box(x, 31, fz + 2, x, 47, fz + 2, POST) for x in (72,)]
    for x in (74, 92): g.line((x, 48 if x == 74 else 31, fz + 1), (x, 38 if x == 74 else 24, cz + 18), 'rope_beam[axis=y]')
    guard(g, 56, 5, 40, 100, 72, 72)
    # the Stack: six storeys, none of them straight above the last
    S = [(62, 92, 26, 50, 'board_red'), (66, 92, 28, 48, 'board_ochre'), (64, 86, 30, 50, 'board_blue'), (68, 88, 28, 44, 'board_bone'), (68, 84, 31, 45, 'board_green'), (71, 83, 32, 43, 'board_red')]; h = 6
    for n, (x0, x1, z0, z1, w) in enumerate(S): storey(g, x0, Y + n * h, z0, x1, z1, w, seed=n)
    x0, x1, z0, z1, _ = S[-1]; t = Y + len(S) * h; g.box(x0 - 2, t, z0 - 2, x1 + 2, t, z1 + 2, 'spruce_planks')
    x0, x1, z0, z1, _ = S[0]; [g.box((x0 + x1) // 2 - 1, Y + 1, z, (x0 + x1) // 2 + 2, Y + 2, z, 'air') for z in (z0 - 2, z1 + 2)]
    # storeys are joined by stairs inside, east and west by turns
    for n in range(len(S)):
        x0, x1, z0, z1, w = S[n]; nx = S[n + 1] if n + 1 < len(S) else (72, 82, 33, 42); y = Y + n * h; a = max(x0, nx[0]) + 2; b = min(x1, nx[1]) - 2
        zz = max(z0, nx[2]) + 1 if n % 2 == 0 else min(z1, nx[3]) - 2; flight(g, b if n % 2 else a, y + 1, zz, h, 'west' if n % 2 else 'east', 2)
        dz = z1; g.box((x0 + x1) // 2, y + 1, z1, (x0 + x1) // 2 + 1, y + 3, z1, 'air'); g.box((x0 + x1) // 2, y + 1, z0, (x0 + x1) // 2 + 1, y + 3, z0, 'air'); n and g.hanging_lamp((x0 + x1) // 2, y + h - 1, (z0 + z1) // 2, 1, 'amber_lamp'); g.light((x0 + x1) // 2 - 6, y + 3, (z0 + z1) // 2, 13); g.light((x0 + x1) // 2 + 6, y + 3, (z0 + z1) // 2, 13)
    # what is on the floors
    y = Y + 1; table(g, 80, y, 34, 7, 2, 'spruce'); table(g, 80, y, 41, 7, 2, 'spruce'); hearth(g, 64, y, 44, 'east', 5); g.rug(72, y, 34, 78, 44, 'red', 'yellow'); [g.barrels(90, y, z, 4) for z in (30, 46)]; g.hanging_lamp(76, Y + 5, 39, 1, 'amber_lamp')
    y += h; [g.bed(x, y, 46, 'north', c, side=False) for x, c in ((70, 'red'), (73, 'blue'), (76, 'yellow'), (79, 'green'), (82, 'red'), (85, 'blue'))]; g.rug(72, y, 36, 86, 41, 'orange'); g.set(90, y, 30, 'loom'); books(g, 91, y, 36, 5, 3, 'west')
    y += h; g.set(70, y, 34, 'cartography_table'); [g.chair(x, y, z, 'west', 'spruce') for x in (76, 79, 82) for z in (36, 39, 42)]; books(g, 74, y, 31, 9, 3, 'south'); g.box(65, y + 1, 36, 65, y + 3, 44, 'green_terracotta'); g.rug(72, y, 45, 82, 48, 'light_blue'); [g.set(x, y, z, 'air') for x in range(72, 83) for z in range(45, 49) if g.free(x, y - 1, z)]
    y += h; [g.crates(x, y, z, 6, mix(('packing_crate[axis=y]', 3), ('packing_crate[axis=x]', 2), ('hay_block', 1))) for x, z in ((72, 41), (80, 41), (85, 40))]; g.set(74, y, 30, 'smithing_table'); g.set(75, y, 30, 'grindstone[face=floor,facing=south]'); g.ring(78, y + 2, 43, 2, 'rope_beam', axis='z')
    y += h; g.bed(82, y, 33, 'south', 'purple', side=False); g.set(80, y, 33, 'chest[facing=south]'); table(g, 75, y, 41, 3, 1, 'spruce'); hearth(g, 81, y, 43, 'north', 6); g.rug(74, y, 35, 80, 39, 'purple', 'yellow'); books(g, 72, y, 32, 4, 3, 'south')
    y += h; [g.set(x, y, 33, 'potted_fern') for x in (73, 77, 81) if not g.free(x, y - 1, 33)]; g.set(76, y, 41, 'cartography_table'); g.rug(74, y, 36, 80, 39, 'white')
    # on the roof: the great lamp and the bell that can be heard in five camps
    g.box(70, t, 31, 84, t, 44, 'spruce_planks'); flight(g, 80, Y + 31, 40, 6, 'west', 2); g.railing([(69, t + 1, 30), (85, t + 1, 30), (85, t + 1, 45), (69, t + 1, 45), (69, t + 1, 30)], 'spruce_fence'); [g.box(x, t + 1, z, x, t + 7, z, 'rope_beam[axis=y]') for x in (72, 82) for z in (33, 42)]
    g.box(74, t + 4, 35, 80, t + 8, 40, 'amber_lamp'); [g.box(x, t + 3, z, x, t + 9, z, 'harness') for x in (73, 81) for z in (34, 41)]; g.box(73, t + 3, 34, 81, t + 3, 41, 'rope_beam[axis=x]'); g.hip(72, t + 9, 33, 82, 42, 'red_felt', 1); g.box(77, t + 14, 37, 77, 121, 37, 'spruce_fence'); stair_sign(g, 77, Y + 3, 51, 'south')
    # fore: a windmill over the shoulders and small houses; aft: gardens
    windmill(g, 116, Y + 1, cz, 24, 'kite_red', 'south', .5); g.box(115, Y + 1, cz + 3, 117, Y + 3, cz + 6, 'air')
    for a, b in (((69, t + 6, 31), (30, Y + 6, 14)), ((69, t + 6, 44), (30, Y + 6, 62)), ((85, t + 6, 31), (127, Y + 6, 14)), ((85, t + 6, 44), (127, Y + 6, 62)), ((69, t + 6, 38), (26, Y + 8, 38))): lights(g, a, b, 3)
    for a, b, col, w in ((27, 24, 'kite_red', 11), (27, 52, 'kite_blue', 11), (128, 22, 'kite_blue', 8), (128, 54, 'kite_red', 8)):   # flags that point backwards: she is always on her way
        g.box(a, Y + 1, b, a, Y + 19, b, POST); g.set(a, Y + 20, b, 'amber_lamp')
        for i in range(1, w + 1): o = round(1.4 * math.sin(i * .8)); g.box(a - i, Y + 14, b + o, a - i, Y + 18 - i // 4, b + o, col)
    guard(g, 24, Y + 1, 10, 132, Y + 1, 66)
    [g.set(88 + a, 66, cz + b, 'amber_lamp') for a, b in ((-1, 0), (12, 7), (-5, 8), (20, 15), (20, -17))]   # under the deck
    # the bridge along her neck, and the seat between her ears
    g.box(130, Y, cz - 2, 134, Y, cz + 2, 'spruce_planks'); g.box(130, Y + 1, cz - 1, 134, Y + 3, cz + 1, 'air'); g.bridge((133, Y, cz), (150, Y + 6, cz), 'spruce_planks', 3, 'spruce_fence', 1); g.box(149, Y + 6, cz - 4, 160, Y + 6, cz + 4, 'spruce_planks'); g.box(149, Y + 7, cz - 4, 160, Y + 12, cz + 4, 'air'); [g.box(x, Y + 1, z, x, Y + 5, z, POST) for x in (150, 159) for z in (cz - 3, cz + 3)]; g.railing([(151, Y + 7, cz - 4), (160, Y + 7, cz - 4), (160, Y + 7, cz + 4), (151, Y + 7, cz + 4)], 'spruce_fence'); [g.box(x, Y + 7, z, x, Y + 11, z, 'spruce_fence') for x in (151, 160) for z in (cz - 4, cz + 4)]; g.pyramid(155, Y + 12, cz, 6, 4, 'red_felt'); g.set(155, Y + 11, cz, 'amber_lamp'); g.set(157, Y + 7, cz, 'spruce_stairs[facing=west]'); g.rug(152, Y + 7, cz - 2, 156, cz + 2, 'red')
    # ground: prints, a camp in her shadow, and the sign under the foot that has not come down yet
    X, Z = field(g); n = g.noise(X * 1., Z * 1., 12, 6); r = np.hypot((X - 82) / 74, (Z - cz) / 34) + .16 * n; q = r < .96; span(g, X[q], Z[q], 2, 2, mix(('road_earth', 4), ('coarse_dirt', 3), ('packed_mud', 1), ('dusk_grass', 2)))
    [g.lamp_post(88 + a, 3, cz + b, 2, 'spruce_fence', 'amber_lamp', None, 'road_slate') for a, b in ((6, -5), (-53, 2), (-8, -1), (-32, -4), (-18, 8), (-19, -8), (44, -2), (27, 1), (-39, 8), (-32, -14), (7, -16), (62, -1), (4, 6), (17, -10), (18, 13), (-28, 14)) if g.free(88 + a, 3, cz + b)]
    for a, b, c in ((14, cz - 26, 'red_felt'), (56, cz - 32, 'sail_cloth'), (102, cz - 31, 'kite_blue')):
        for i in range(5): [g.box(a - 3, 3 + i, b + s * (4 - i), a + 3, 3 + i, b + s * (4 - i), c) for s in (-1, 1)]
        g.set(a, 6, b, 'amber_lamp'); g.rug(a - 2, 3, b - 2, a + 2, b + 2, 'brown')


YS, YB = (178, 122, 78), (88, 2, 38)                      # the big beast alone; she looks east
NORTH = 34                                                # room for two smaller beasts beside her
SOUTH = 80                                                # the way in from where one arrives
TOWN = dict(size=(178, 122, 78 + NORTH + SOUTH), base=(88, 2, 38 + NORTH))


def workshop(g, x0, z0, y):
    """Lina's forge on the square: a roof on posts, open to all sides, so that one sees it from the stair."""
    g.box(x0, y, z0, x0 + 11, y, z0 + 8, 'road_slab_stone'); [g.box(x, y + 1, z, x, y + 5, z, POST) for x in (x0, x0 + 11) for z in (z0, z0 + 8)]; g.hip(x0, y + 6, z0, x0 + 11, z0 + 8, 'tread_felt', .6, 1)
    g.walls(x0, y + 5, z0, x0 + 11, y + 5, z0 + 8, 'rope_beam[axis=x]'); g.box(x0 + 1, y + 1, z0 + 8, x0 + 10, y + 3, z0 + 8, 'board_green'); g.set(x0 + 5, y + 1, z0 + 6, 'worldkeepers:forge'); g.set(x0 + 3, y + 1, z0 + 6, 'smithing_table'); g.set(x0 + 2, y + 1, z0 + 6, 'crafting_table')
    g.set(x0 + 9, y + 1, z0 + 7, 'blast_furnace[facing=north]'); g.set(x0 + 10, y + 1, z0 + 7, 'furnace[facing=north]'); g.set(x0 + 10, y + 1, z0 + 4, 'water_cauldron[level=3]'); g.set(x0 + 10, y + 1, z0 + 2, 'grindstone[face=floor,facing=west]'); g.ring(x0 + 1, y + 3, z0 + 3, 2, 'rope_beam', axis='x'); g.set(x0 + 1, y + 3, z0 + 3, 'harness')
    [g.hanging_lamp(x, y + 5, z0 + 4, 1, 'amber_lamp') for x in (x0 + 3, x0 + 8)]; g.mark('anvil', x0 + 7, y + 1, z0 + 6); g.mark('npc:ottoline', x0 + 5, y + 1, z0 + 4)


def cookhouse(g, x0, z0, y):
    """Dob's kitchen: the same roof, a long counter and two fires."""
    g.box(x0, y, z0, x0 + 11, y, z0 + 8, 'spruce_planks'); [g.box(x, y + 1, z, x, y + 5, z, POST) for x in (x0, x0 + 11) for z in (z0, z0 + 8)]; g.hip(x0, y + 6, z0, x0 + 11, z0 + 8, 'red_felt', .6, 1); g.walls(x0, y + 5, z0, x0 + 11, y + 5, z0 + 8, 'rope_beam[axis=x]'); g.box(x0 + 1, y + 1, z0, x0 + 10, y + 3, z0, 'board_ochre')
    g.box(x0 + 2, y + 1, z0 + 6, x0 + 8, y + 1, z0 + 6, 'spruce_slab[type=top]'); g.set(x0 + 3, y + 2, z0 + 6, 'cake'); g.set(x0 + 5, y + 2, z0 + 6, 'candle[candles=3,lit=true]'); g.set(x0 + 7, y + 2, z0 + 6, 'potted_fern'); g.set(x0 + 2, y + 1, z0 + 1, 'smoker[facing=south,lit=true]'); g.set(x0 + 3, y + 1, z0 + 1, 'campfire[lit=true]'); g.set(x0 + 5, y + 1, z0 + 1, 'crafting_table')
    g.set(x0 + 9, y + 1, z0 + 1, 'water_cauldron[level=3]'); g.set(x0 + 10, y + 1, z0 + 1, 'barrel[facing=up]'); g.set(x0 + 10, y + 1, z0 + 2, 'barrel[facing=west]'); [g.hanging_lamp(x, y + 5, z0 + 4, 1, 'amber_lamp') for x in (x0 + 3, x0 + 8)]; g.mark('npc:dob', x0 + 6, y + 1, z0 + 4)


def stable(g, x0, z0, y):
    """At the foot of the big stair. Wen sits here and waits for a house."""
    g.box(x0, y, z0, x0 + 13, y, z0 + 9, mix(('road_earth', 3), ('hay_block', 1))); [g.box(x, y + 1, z, x, y + 5, z, POST) for x in (x0, x0 + 7, x0 + 13) for z in (z0, z0 + 9)]; g.box(x0, y + 1, z0, x0 + 13, y + 5, z0, 'board_red'); g.box(x0, y + 1, z0, x0, y + 5, z0 + 9, 'board_red'); [g.box(x, y + 1, z0 + 9, x, y + 5, z0 + 9, POST) for x in (x0, x0 + 7, x0 + 13)]
    g.roof(x0 - 1, y + 6, z0 - 1, x0 + 14, z0 + 10, lambda X, Z: (z0 + 10 - Z) * .35, 'slate_shingle'); g.box(x0 + 1, y + 1, z0 + 1, x0 + 3, y + 2, z0 + 2, 'hay_block'); g.set(x0 + 4, y + 1, z0 + 1, 'hay_block'); [g.set(x0 + 1, y + 1, z, 'water_cauldron[level=3]') for z in (z0 + 5, z0 + 6)]; g.box(x0 + 7, y + 1, z0 + 1, x0 + 7, y + 2, z0 + 4, 'spruce_fence')
    g.box(x0 + 9, y + 2, z0 + 1, x0 + 12, y + 3, z0 + 1, 'harness'); g.set(x0 + 10, y + 1, z0 + 2, 'spruce_stairs[facing=north]'); g.hanging_lamp(x0 + 4, y + 6, z0 + 5, 2, 'amber_lamp'); g.hanging_lamp(x0 + 10, y + 6, z0 + 5, 2, 'amber_lamp'); g.mark('npc:wen', x0 + 10, y + 1, z0 + 5)


@build('yonder', **TOWN)
def yonder(g):
    """The town: the big beast with the square on her back, two smaller ones with a house each beside her."""
    b = Grid(YS, YB, seed=5); big_beast(b); Y, cz = DECK, 38; y = Y + 1
    # the square lies between the houses and the windmill, right where the big stair ends
    b.box(95, y, 14, 111, y + 14, 60, 'air'); b.box(96, Y, 25, 111, Y, 52, 'road_slab_stone'); b.walls(96, Y, 25, 111, Y, 52, 'road_slate'); workshop(b, 99, 53, Y); cookhouse(b, 99, 14, Y)
    b.mark('waystation:big', 104, y, 32); b.mark('npc:gerda', 99, y, 46); [(b.box(x, y, z, x, y + 2, z, 'spruce_fence'), b.set(x, y + 3, z, 'amber_lamp')) for x, z in ((96, 25), (111, 25), (96, 52), (111, 52))]; b.box(107, y, 46, 109, y, 46, 'spruce_stairs[facing=south]'); b.box(107, y, 49, 109, y, 49, 'spruce_stairs[facing=north]'); b.mark('own:rolf', 97, y, 59)
    # a house for the Enchanting Table, open to the square's way east
    hut(b, 114, Y, 15, 123, 23, 'board_blue', 'tread_felt', 'south', 4, 'x'); b.rug(116, y, 17, 121, 21, 'purple', 'blue'); b.mark('enchanting', 118, y, 18); books(b, 115, y, 16, 2, 2, 'south'); books(b, 121, y, 16, 2, 2, 'south')
    for a, z, k, door in ((114, 53, 'red', 'north'), (32, 17, 'bone', 'south'), (44, 15, 'red', 'south'), (45, 54, 'blue', 'north'), (33, 53, 'green', 'north')):
        w, r = YCOL[k]; hut(b, a, Y, z, a + 9, z + 7, w, r, door, 4, 'x'); b.bed(a + 2, y, z + 2, 'south', ('red', 'blue', 'yellow')[a % 3], side=False); table(b, a + 6, y, z + 4, 2, 1, 'spruce'); b.rug(a + 3, y, z + 3, a + 5, z + 5, 'brown')
    b.box(39, y, 31, 49, y + 11, 45, 'air'); b.box(40, Y, 33, 48, Y, 43, 'road_slab_stone'); b.mark('gacha:east', 44, y, 38); b.garden(27, Y, 34, 35, 41, ('shelf_barley', 'kneeroot', 'poppy', 'regions_unexplored:salmon_poppy_bush'), 'coarse_dirt', density=.8); [b.market_stall(54, y, z, 'east', c) for z, c in ((24, ('red', 'white')), (52, ('blue', 'yellow')))]
    guard(b, 24, y, 10, 132, y, 66)
    # the ground on the south side, right before the big stair
    b.box(66, 2, 66, 100, 2, 77, GROUND); b.box(66, 3, 69, 100, 12, 77, 'air'); [(b.box(x, 3, 70, x, 5, 70, 'spruce_fence'), b.set(x, 6, 70, 'amber_lamp')) for x in (78, 90)]; stable(b, 50, 66, 2)
    b.lamps(YLAMPS, 'spruce_fence', 'amber_lamp'); g.paste(b, 88, 2, 38 + NORTH)
    for x, k in ((44, 'lamp'), (122, 'school')): g.box(x - 25, 3, 0, x + 24, 47, 30, 'air'); g.paste(beast(k), x, 2, 14)
    arrival(g)


def arrival(g):
    """One arrives far out on the south side, sees all of her at once and follows the lamps to the stair."""
    Z0 = 38 + NORTH; end = Z0 + 106
    g.box(68, 0, Z0 + 40, 98, 1, end + 10, 'dirt'); g.box(68, 2, Z0 + 40, 98, 2, end + 10, mix(('dusk_grass', 1))); g.box(68, 3, Z0 + 40, 98, 16, end + 10, 'air')
    g.box(81, 2, Z0 + 28, 85, 2, end, GROUND); g.disc(83, 2, end, 8, GROUND); g.disc(95, 2, end - 1, 5, GROUND)
    for z in range(Z0 + 40, end - 3, 8): [g.lamp_post(x, 3, z, 2, 'spruce_fence', 'amber_lamp', None, 'road_slate') for x in (79, 87)]
    [g.lamp_post(x, 3, z, 2, 'spruce_fence', 'amber_lamp', None, 'road_slate') for x, z in ((76, end - 3), (90, end - 6), (77, end + 6), (90, end + 6))]
    g.mark('spawn', 83, 3, end); g.mark('npc:rolf', 87, 3, end - 3); g.mark('portal_back', 95, 3, end - 1)


@build('yonder_rest', **TOWN)
def yonder_rest(g):
    """Where the town stood, or will stand: the prints of six feet, as big as ponds."""
    g.box(0, 3, 0, 177, 121, 77 + NORTH, 'air'); g.box(68, 3, 78 + NORTH, 98, 16, g.size[2] - 1, 'air'); X, Z = field(g); cz = 38 + NORTH; n = g.noise(X * 1., Z * 1., 12, 6); r = np.hypot((X - 82) / 74, (Z - cz) / 34) + .16 * n; q = r < .96; span(g, X[q], Z[q], 2, 2, mix(('road_earth', 4), ('coarse_dirt', 3), ('packed_mud', 1), ('dusk_grass', 2)))
    for i, (x, s) in enumerate([(38, -15), (36, 15), (78, -15), (82, 15), (118, -15), (124, 15)]):
        z = cz + s; g.disc(x + 1, 2, z, 8, 'air'); [g.disc(x + 9, 2, z + k, 2, 'air') for k in (-5, 0, 5)]; g.disc(x + 1, 1, z, 9, 'packed_mud'); [g.disc(x + 9, 1, z + k, 3, 'packed_mud') for k in (-5, 0, 5)]; g.disc(x + 1, 1, z, 6, 'water' if i % 2 else 'air'); g.disc(x + 1, 0, z, 7, 'packed_mud')
        for a in range(16): b = a * math.pi / 8; g.soft(x + 1 + 10 * math.cos(b), 3, z + 10 * math.sin(b), 'coarse_dirt' if a % 3 else 'air')
    for x in (20, 83, 150): g.lamp_post(x, 3, cz + 33, 5, 'spruce_fence', 'amber_lamp', None, 'road_slate')
    rng = np.random.default_rng(6)
    for x, z in rng.integers(4, 74, (90, 2)): x = int(x * 2.3); g.get(x, 2, z + NORTH) in ('dusk_grass', None) and g.soft(x, 3, z + NORTH, 'short_grass')


site('yonder', 'The Walking Town', 0, 0, pad=6, icon='tower', hint='As tall as a hill and full of lamps. Forge, kitchen and beds are up on the deck.', safe=True, known=True)
site('yonder_rest', 'The Quarry Stop', 430, 118, pad=14, icon='camp', hint='The town walks here when you beat the Giant Sheepdog.', id='yonder_shelf', safe=True)
site('yonder_rest', 'The Lake Stop', 430, 242, pad=14, icon='camp', hint='The town walks here when you beat the Giant Worm.', id='yonder_lake', safe=True)


# --- the Sunken Town ------------------------------------------------------------------------------------------------------
M, GY = 72, 66                                            # middle, surface row
DROP, PITCH, RIM = 21.8, 12, 68                           # per turn: blocks down, blocks inward
END = 2.75                                                # turns until the street reaches the square


def street(deg, v=9.4):
    """Middle of the street, deg counted from its beginning at the rim."""
    t = deg / 360; r = RIM - PITCH * t - v; a = math.radians(deg + 75); return M + r * math.cos(a), min(GY - 1, GY - DROP * t), M + r * math.sin(a)


@build('bide', size=(145, 92, 145), base=(M, GY, M))
def bide(g):
    """A round town in a hole as deep as a tower. One street winds down to the square, and on the square stands the altar."""
    X, Z = field(g); dx, dz = X - M, Z - M; r = np.hypot(dx, dz); th = (np.degrees(np.arctan2(dz, dx)) - 75) % 360
    k = np.floor((RIM - r) / PITCH - th / 360); t = k + th / 360; v = RIM - PITCH * t - r; bowl = (r <= RIM) & (t >= 0)
    square = bowl & (t > END); town = bowl & ~square; yf = np.where(square, 6., GY - DROP * t); fl = np.minimum(np.floor(yf), GY - 1).astype(int); rock = mix(('road_slate', 6), ('stone', 1), ('cobblestone', 1), ('tuff', 1))
    pave = mix(('road_slab_stone', 6), ('road_slate', 1), ('gravel', .4)); put = lambda q, y0, y1, m: span(g, X[q], Z[q], y0[q] if np.ndim(y0) else y0, y1[q] if np.ndim(y1) else y1, m)
    put(bowl, fl + 1, 80, 'air'); put(town & (v >= 9), np.maximum(0, fl - 23), fl - 1, rock); put(town & (v < 9), np.maximum(0, fl - 4), fl - 1, rock); put(town, fl, fl, pave); put(square, 2, 5, rock); put(square, 6, 6, pave)
    for q in (10, 20, 30): put(square & (abs(r - q) < .7), 6, 6, 'road_slate')
    put(square & (r < 34) & ((abs(dx) < 1) | (abs(dz) < 1)), 6, 6, 'road_slate'); half = town & (yf - np.floor(yf) >= .5) & (fl < 62) & (v >= 7); put(half, fl + 1, fl + 1, 'road_slab_stone_slab[type=bottom]')
    # houses: every ten blocks along the inner wall
    edges = [.055]
    while edges[-1] < END: edges.append(edges[-1] + 10 / (2 * math.pi * (RIM - PITCH * edges[-1] - 3.5)))
    edges = np.array(edges); i = np.clip(np.searchsorted(edges, t, side='right') - 1, 0, len(edges) - 2); u = (t - edges[i]) * 2 * math.pi * r; no = np.zeros(X.shape, bool)
    for a, b in ((-1, .055), (1.17, 1.4), (2.47, 9)): no |= (t >= a) & (t < b)
    home = town & (v < 7) & ~no; mid = (edges[:-1] + edges[1:]) / 2; floors = np.round(GY - DROP * mid).astype(int); tall = np.array([5 if n % 3 == 1 or floors[n] > 55 else 9 for n in range(len(mid))]); hf, H = floors[i], tall[i]; wall = home & ((u < 1) | (v < 1) | (v >= 6)); face = home & (v >= 6)
    put(home, hf, hf, 'spruce_planks'); put(home & (hf > fl), fl, hf - 1, rock); put(home, hf + 1, hf + H + 1, 'air')
    paint = ['bone_plaster', 'board_ochre', 'bone_plaster', 'board_blue', 'bone_plaster', 'board_red', 'board_green']; tiles = ['slate_shingle', 'red_felt', 'slate_shingle', 'road_slate', 'tread_felt']
    for n in range(len(mid)):
        q = home & (i == n)
        if not q.any(): continue
        p, f, h = paint[n % 7], floors[n], tall[n]; W = lambda s, a, b, m: span(g, X[s], Z[s], a, b, m); W(q & wall, f + 1, f + h, p); W(q & face & ((u < 1.2) | (u > 9)), f + 1, f + h, POST); W(q, f + 5, f + 5, 'spruce_planks'); W(q & wall & (u < 1), f + 1, f + h, 'dark_oak_log[axis=y]' if n % 2 else rock)
        shed = np.round((6.9 - v) * .55).astype(int) if n % 3 else np.round(np.maximum(0, 4 - abs(u - 5))).astype(int); s = q; span(g, X[s], Z[s], np.full(s.sum(), f + h + 1), f + h + shed[s], p); span(g, X[s], Z[s], f + h + 1 + shed[s], f + h + 1 + shed[s], tiles[n % 5])
        W(q & face & (u >= 4) & (u < 6), f + 1, f + 3, 'air'); W(q & face & ((u >= 1.8) & (u < 3.4) | (u >= 7) & (u < 8.4)), f + 2, f + 3, 'glass'); w = 'amber_lamp' if n % 3 == 0 else 'dark_window'
        if h > 6: W(q & face & ((u >= 2) & (u < 4) | (u >= 6) & (u < 8)), f + 7, f + 8, w)
        else: W(q & face & (u >= 4.4) & (u < 5.6), f + 4, f + 4, w)
        def at(U, V): T = edges[n] + U / (2 * math.pi * (RIM - PITCH * mid[n] - V)); R = RIM - PITCH * T - V; a = math.radians(T * 360 + 75); return round(M + R * math.cos(a)), round(M + R * math.sin(a))
        for U, V, m in ((2.4, 2, 'red_felt_slab[type=bottom]'), (3.2, 2, 'board_bone_slab[type=bottom]'), (7.6, 2, ('bookshelf', 'loom', 'crafting_table', 'cauldron', 'packing_crate', 'composter')[n % 6]), (7.4, 3.4, 'spruce_fence'), (5, 1.8, ('potted_dead_bush', 'cake', 'candle[candles=3]', 'flower_pot')[n % 4])):
            x, z = at(U, V)
            if not g.free(x, f, z): g.soft(x, f + 1, z, m)
        x, z = at(7.4, 3.4); g.soft(x, f + 2, z, 'spruce_pressure_plate'); x, z = at(5, 4); g.light(x, f + 4, z, 11)
        if n % 5 == 2: x, z = at(8, 1.6); g.box(x, f + h + 1, z, x, f + h + 5, z, 'bricks'); g.set(x, f + h + 6, z, 'bricks')
        if n % 4 == 3: x, y, z = street((edges[n] + .02) * 360); g.mark('foe:gleaner', x, math.floor(y) + 1, z)
    par = town & (v >= 11.1); put(par, fl + 1, fl + 1, 'road_slate_wall'); put(par & (np.round(t * 360) % 18 == 0), fl + 2, fl + 2, 'amber_lamp')
    # two short cuts: the Bread Stair in the west, the High Shelf in the north
    for n in range(24):
        z, xc, y = M + 25 - n, M + round(-44.6 - 4.8 * n / 23), 61 - n; g.box(xc - 1, 36, z, xc + 2, y - 1, z, 'road_slab_stone'); g.box(xc - 1, y + 1, z, xc + 2, y + 5, z, 'air'); [g.set(xc + w, y, z, 'road_slab_stone_stairs[facing=south]') for w in range(-1, 3)]; g.box(xc + 3, max(36, y - 4), z, xc + 3, y + 1, z, 'bone_plaster'); n % 6 == 3 and g.set(xc + 3, y + 2, z, 'amber_lamp')
    g.box(M - 52, 61, M + 26, M - 43, 61, M + 29, 'road_slab_stone'); g.box(M - 50, 62, M + 26, M - 42, 65, M + 29, 'air'); g.box(M - 53, 38, M - 2, M - 46, 38, M + 2, 'road_slab_stone')
    for n in range(24):
        x, zc, y = M - 10 + n, M + round(-35 + 4 * n / 23), 33 - n; g.box(x, 8, zc - 1, x, y - 1, zc + 2, 'road_slab_stone'); g.box(x, y + 1, zc - 1, x, y + 4, zc + 2, 'air'); [g.set(x, y, zc + w, 'road_slab_stone_stairs[facing=west]') for w in range(-1, 3)]; g.box(x, max(8, y - 4), zc + 3, x, y + 1, zc + 3, 'bone_plaster'); n % 6 == 3 and g.set(x, y + 2, zc + 3, 'amber_lamp')
    g.box(M - 14, 33, M - 40, M - 11, 33, M - 33, 'road_slab_stone'); g.box(M - 14, 34, M - 40, M - 11, 37, M - 33, 'air')
    # the square: wide and empty, so that there is room to step off a red line. The altar in its middle
    g.disc(M, 6, M, 5, 'road_slate'); g.disc(M, 7, M, 2.6, 'road_slab_stone_slab[type=bottom]'); g.disc(M, 7, M, 1.4, 'road_slab_stone'); g.mark('altar', M, 8, M)
    for a in range(8): x, z = M + 31 * math.cos(math.radians(a * 45 + 20)), M + 31 * math.sin(math.radians(a * 45 + 20)); g.free(x, 7, z) and g.free(x, 8, z) and (g.box(x, 7, z, x, 11, z, 'spruce_fence'), g.set(x, 12, z, 'amber_lamp'))
    # what one sees from the plains: four masts with flags, and the gate where the street begins
    for a, c in ((20, 'kite_red'), (110, 'kite_blue'), (200, 'kite_red'), (290, 'kite_blue')):
        x, z = round(M + 70 * math.cos(math.radians(a))), round(M + 70 * math.sin(math.radians(a))); g.box(x, GY, z, x, GY + 20, z, POST); g.set(x, GY + 21, z, 'amber_lamp'); s = -1 if x > M else 1; [g.box(x + s * i, GY + 13, z, x + s * i, GY + 18 - i // 3, z, c) for i in range(1, 9)]
    x, y, z = street(4); g.arch(round(x), GY + 1, 140, 5, 6, 'road_slate', 'south', 2); g.box(round(x) - 2, GY, 134, round(x) + 2, GY, 144, pave); g.box(round(x) - 2, GY + 1, 134, round(x) + 2, GY + 5, 143, 'air'); g.box(round(x) + 8, GY, 134, round(x) + 18, GY, 144, GROUND); g.box(round(x) + 8, GY + 1, 134, round(x) + 18, GY + 16, 144, 'air'); g.mark('waystation', round(x) + 13, GY + 1, 139)


site('bide', 'The Sunken Town', 560, 0, pad=14, icon='skull', hint='A round town in a hole. The Giant Walker comes when the Bait House stands on the altar at the bottom.')


# --- Heel Lake: one open dungeon. A road runs round the water, and on the road runs a house --------------------------------
LAPS = 20
def lap(n, k=1.0): a = n * 2 * math.pi / LAPS; return 70 + 58 * k * math.cos(a), 56 + 42 * k * math.sin(a)


def lost_box(g, x, y, z, turn=0):
    """A box that fell off the house, with a few things around it."""
    g.set(x, y, z, 'lost_box'); g.mark('chest', x, y, z)
    for i, (a, b, m) in enumerate(((1, 0, 'packing_crate[axis=x]'), (0, 1, 'red_carpet'), (-1, 1, 'spruce_trapdoor[half=bottom,open=false]'), (1, -1, 'white_carpet'))): (i + turn) % 3 and g.soft(x + a, y, z + b, m)


@build('heel_lake', size=(141, 46, 113), base=(70, 9, 56))
def heel_lake(g):
    """From high up it is the print of a bare foot."""
    y = 9; g.box(0, y + 1, 0, 140, 45, 112, 'air'); X, Z = field(g); e = lambda a, b, p, q: ((X - a) / p) ** 2 + ((Z - b) / q) ** 2
    foot = np.minimum.reduce([e(38, 56, 21, 19), e(62, 60, 26, 15), e(82, 57, 20, 22)]); toes = [e(109, 36, 6, 7), e(114, 49, 4.8, 5), e(115, 60, 4.4, 4.6), e(112, 70, 4, 4.2), e(107, 78, 3.6, 3.8)]; q = np.minimum.reduce([foot, *toes]); wet = q < 1
    shore = (((X - 70) / 69) ** 2 + ((Z - 56) / 55) ** 2 < 1) & ~wet; span(g, X[shore], Z[shore], y, y, mix(('dusk_grass', 6), ('road_slate', 1), ('grass_block', 2))); near = (q >= 1) & (q < 1.25); span(g, X[near], Z[near], y, y, mix(('road_slate', 3), ('gravel', 2)))
    depth = np.round(6.5 * np.sqrt(np.maximum(0, 1 - q))).astype(int) + 1; span(g, X[wet], Z[wet], y - depth[wet] - 1, y - 1, mix(('road_slate', 5), ('clay', 1), ('gravel', 1))); span(g, X[wet], Z[wet], y - depth[wet] + 1, y - 1, 'water'); span(g, X[wet], Z[wet], y, y, 'air')
    road = [(*lap(n), 0) for n in range(LAPS + 1)]; g.path([(a, y, b) for a, b, _ in road], GROUND, 11, 'gravel'); g.path([(a, y + 1, b) for a, b, _ in road], 'air', 13, clear=9); g.path([(a, y, b) for a, b, _ in road], GROUND, 10)
    for n in range(LAPS): x, z = lap(n); g.mark(f'own:lap_{n}', x, y + 1, z); xo, zo = lap(n, 1.15); 1 < xo < 139 and 1 < zo < 111 and (g.box(xo, y + 1, zo, xo, y + 3, zo, 'spruce_fence'), g.set(xo, y + 4, zo, 'amber_lamp'))
    x, z = lap(5); g.mark('miniboss', x, y + 1, z)
    # the boxes it loses: eight, along the road and on the shore. Everybody finds their own things in them
    for n, (a, k) in enumerate(((0.6, .87), (3.4, 1.11), (6.3, .86), (8.5, 1.1), (11.4, .87), (13.6, 1.1), (16.2, .87), (18.3, 1.1))): x, z = lap(a, k); x, z = round(x), round(z); g.set(x, y, z, 'coarse_dirt'); g.box(x - 1, y + 1, z - 1, x + 1, y + 2, z + 1, 'air'); lost_box(g, x, y + 1, z, n)
    for n in (2, 7, 12, 17): x, z = lap(n + .5, .84); g.mark('foe:' + ('empty_boots' if n % 2 else 'burr'), x, y + 1, z); x, z = lap(n + 1.5, 1.1); g.mark('foe:' + ('burr' if n % 2 else 'empty_boots'), x, y + 1, z)
    # a stone arch over the northwest corner, with a look over the whole lake
    for x in (8, 20): g.line((x, y - 2, 10), (x + (6 if x == 8 else -1), y + 20, 7), WALL, 3)
    g.line((13, y + 21, 7), (19, y + 21, 7), WALL, 3.2); g.box(14, y + 1, 11, 14, y + 23, 11, 'spruce_planks'); g.box(14, y + 1, 12, 14, y + 25, 12, 'air'); g.ladder(14, y + 1, 12, 24, 'south'); g.box(11, y + 24, 5, 19, y + 24, 11, 'road_slate'); g.box(11, y + 25, 5, 19, y + 29, 11, 'air'); g.set(18, y + 25, 6, 'amber_lamp'); g.set(12, y + 25, 6, 'spruce_stairs[facing=north]'); guard(g, 9, y + 24, 4, 20, y + 27, 13)
    g.box(60, y - 1, 78, 60, y, 82, 'spruce_planks'); g.box(61, y, 74, 61, y, 82, 'spruce_planks')
    for a, b in ((44, 52), (70, 66), (84, 52)):            # rafts with lamps
        g.box(a - 2, y, b - 2, a + 2, y, b + 2, 'spruce_planks'); g.box(a, y + 1, b, a, y + 5, b, 'spruce_fence'); g.set(a, y + 6, b, 'amber_lamp'); g.box(a + 1, y + 3, b, a + 3, y + 5, b, 'kite_blue'); g.set(a - 2, y + 1, b + 1, 'packing_crate')
    for a, b, h in ((4, 104, 11), (136, 6, 12), (136, 106, 10), (4, 6, 9)): g.tree(a, y + 1, b, 'spruce', h)
    for a, b in ((100, 32), (103, 86), (28, 80), (50, 38)): g.rocks(a, y, b, 1.6, WALL)
    g.box(116, y, 0, 124, y, 8, GROUND); g.mark('waystation:heel_lake', 120, y + 1, 4); wet_ = np.isin(g.a[:, :-1], [1, g.id('water')]) & (g.a[:, 1:] == g.id('gravel')); g.a[:, 1:][wet_] = g.id('coarse_dirt')   # gravel would fall into the lake


spread('heel_lake', ['heel_lake'], pad=12)


# --- the River Crossing ----------------------------------------------------------------------------------------------------
@build('river_crossing', size=(97, 34, 65), base=(48, 6, 32))
def river_crossing(g):
    """A river, stepping stones, and a stone kettle as big as a house that somebody very tall has left there."""
    y = 6; X, Z = field(g); mid = 30 + 6 * np.sin(X / 15.); w = 8.5 * np.clip(np.minimum(X, 96 - X) / 12, 0, 1) ** .6; d = abs(Z - mid); wet = d < w; g.where(0, y + 1, 0, 96, 33, 64, lambda A, B, C: ((A - 48) / 48.) ** 2 + ((C - 32) / 32.) ** 2 < 1, 'air')
    deep = np.round(4.4 * np.sqrt(np.clip(1 - (d / np.maximum(w, .1)) ** 2, 0, 1))).astype(int) + 1; span(g, X[wet], Z[wet], y - deep[wet] - 1, y - 1, mix(('road_slate', 4), ('gravel', 2), ('clay', 1))); span(g, X[wet], Z[wet], y - deep[wet] + 1, y - 1, 'water'); span(g, X[wet], Z[wet], y, y, 'air')
    bank = (d >= w) & (d < w + 2.5) & (w > 1); span(g, X[bank], Z[bank], y, y, mix(('dusk_grass', 3), ('mud', 1), ('coarse_dirt', 1)))
    rng = np.random.default_rng(3)
    for x, z in np.argwhere(bank): rng.random() < .3 and g.free(x, y + 1, z) and g.set(x, y + 1, z, 'lantern_reed[half=lower]')
    cx = 46; g.path([(cx, y, 0), (cx, y, 18)], GROUND, 5); g.path([(cx, y, 44), (cx, y, 64)], GROUND, 5)   # the long road, and flat stones where it meets the water
    for z in range(15, 47, 3): x = cx + (z // 3) % 2; g.box(x - 1, y - 6, z, x + 1, y - 1, z + 1, 'road_slab_stone'); g.box(x - 1, y, z, x + 1, y, z + 1, 'road_slab_stone')
    g.box(cx - 1, y, 14, cx + 2, y, 47, 'road_slab_stone')
    # the kettle: belly, spout, handle, and the fire below it is out for good
    kx, kz = 72, 12; g.disc(kx, y, kz, 11, mix(('road_slate', 3), ('cobblestone', 1), ('coarse_dirt', 1))); [g.box(kx + a - 1, y + 1, kz + b - 1, kx + a + 1, y + 3, kz + b + 1, WALL) for a, b in ((-6, -4), (6, -4), (0, 6))]
    g.sphere(kx, y + 10, kz, 8.4, SLATE_WALL, t=1.6, squash=.86, inside='air'); g.disc(kx, y + 16, kz, 5, SLATE_WALL); g.sphere(kx, y + 18, kz, 1.6, 'road_slab_stone'); g.line((kx - 7, y + 9, kz + 2), (kx - 14, y + 15, kz + 6), SLATE_WALL, 1.6); g.line((kx + 7, y + 13, kz), (kx + 11, y + 10, kz), SLATE_WALL, 1); g.line((kx + 11, y + 10, kz), (kx + 8, y + 6, kz), SLATE_WALL, 1)
    for a in range(12): b = a / 11 * math.pi; g.sphere(kx + 7 * math.cos(b), y + 16 + 9 * math.sin(b), kz, .9, 'rope_beam[axis=y]')
    g.set(kx, y + 24, kz, 'amber_lamp'); g.box(kx - 1, y + 1, kz, kx + 1, y + 1, kz, 'spruce_log[axis=x]'); g.set(kx, y + 2, kz, 'campfire[lit=true]')
    # a jetty to fish from, racks, a bench
    g.box(26, y, 10, 28, y, 34, 'spruce_planks'); [g.box(x, y - 5, z, x, y - 1, z, POST) for x in (26, 28) for z in (22, 28, 34)]; g.box(24, y, 32, 30, y, 36, 'spruce_planks'); [(g.box(x, y + 1, 36, x, y + 3, 36, 'spruce_fence'), g.set(x, y + 4, 36, 'amber_lamp')) for x in (24, 30)]; g.set(25, y + 1, 33, 'barrel[facing=up]'); g.set(29, y + 1, 33, 'spruce_stairs[facing=north]')
    for x in (12, 60): g.box(x, y + 1, 52, x, y + 4, 52, 'spruce_fence'); g.box(x + 6, y + 1, 52, x + 6, y + 4, 52, 'spruce_fence'); g.box(x, y + 5, 52, x + 6, y + 5, 52, 'rope_beam[axis=x]'); [g.box(x + i, y + 3, 52, x + i, y + 4, 52, 'dried_kelp_block' if i % 2 else 'net_ladder[facing=south]') for i in range(1, 6)]
    [g.lamp_post(x, y + 1, z, 4, 'spruce_fence', 'amber_lamp', None, 'road_slate') for x, z in ((cx - 4, 12), (cx + 6, 50), (cx - 4, 50), (cx + 6, 12))]; [g.tree(x, y + 1, z, 'willow', 7, leaves='azalea_leaves') for x, z in ((14, 48), (82, 46))]; [g.mark('foe:burr', x, y + 1, z) for x, z in ((40, 10), (52, 52), (34, 50), (60, 48), (18, 12), (76, 48))]
    g.box(32, y, 52, 40, y, 60, GROUND); g.mark('waystation:kettle_ford', 36, y + 1, 56); fix_reeds(g)


spread('kettle_ford', ['river_crossing'], pad=8)


# --- the Lost Luggage Yard --------------------------------------------------------------------------------------------------
COVERS = ('packing_crate[axis=y]', 'board_ochre', 'packing_crate[axis=x]', 'board_blue', 'spruce_planks', 'tread_felt', 'packing_crate[axis=y]', 'board_green', 'bone_plaster', 'dark_oak_planks', 'harness')


def CASES(x, y, z):
    """Suitcases three blocks long and two high, each in one colour, with a strap round some of them."""
    r = y // 2; a, b = (x + r) // 3, (z + r * 2) // 2; h = (a * 73 + b * 151 + r * 37 + a * b * 11) % 97
    return 'harness' if h % 5 == 0 and (x + r) % 3 == 1 else COVERS[h % len(COVERS)]



def suitcase_hill(g, y, a, b, r, h, along):
    """A hill of old luggage with a tunnel through it, three wide, lamps in its roof."""
    g.where(a - r - 2, y + 1, b - r - 2, a + r + 2, y + h, b + r + 2, lambda X, Y, Z: np.hypot(X - a, Z - b) + 1.8 * g.noise(X * np.ones_like(Z) + Y, Z * np.ones_like(X) - Y, 3, 5) < r * np.clip(1 - (Y - y) / (h + 1.), 0, 1) ** .7, CASES)
    if along == 'x': g.box(a - r - 2, y + 1, b - 1, a + r + 2, y + 3, b + 1, 'air'); [g.box(a + i, y + 1, b - 2, a + i, y + 3, b - 2, POST) and None or (g.box(a + i, y + 1, b + 2, a + i, y + 3, b + 2, POST), g.box(a + i, y + 4, b - 2, a + i, y + 4, b + 2, 'rope_beam[axis=z]'), g.set(a + i, y + 4, b, 'amber_lamp')) for i in range(-r + 2, r - 1, 4)]
    else: g.box(a - 1, y + 1, b - r - 2, a + 1, y + 3, b + r + 2, 'air'); [g.box(a - 2, y + 1, b + i, a - 2, y + 3, b + i, POST) and None or (g.box(a + 2, y + 1, b + i, a + 2, y + 3, b + i, POST), g.box(a - 2, y + 4, b + i, a + 2, y + 4, b + i, 'rope_beam[axis=x]'), g.set(a, y + 4, b + i, 'amber_lamp')) for i in range(-r + 2, r - 1, 4)]


def luggage_yard(g, home):
    y = 2; X, Z = field(g); q = np.hypot(X - 34, Z - 34) + 3 * g.noise(X * 1., Z * 1., 6, 5) < 32; g.where(0, y + 1, 0, 68, 37, 68, lambda A, B, C: np.hypot(A - 34, C - 34) < 33, 'air'); span(g, X[q], Z[q], y, y, GROUND)
    suitcase_hill(g, y, 20, 20, 11, 17, 'x'); suitcase_hill(g, y, 48, 24, 12, 22, 'z'); suitcase_hill(g, y, 24, 48, 10, 13, 'z'); suitcase_hill(g, y, 48, 50, 8, 10, 'x')
    top = max(k for k in range(37) if not g.free(48, k, 24)); g.box(48, top + 1, 24, 48, top + 5, 24, 'spruce_fence'); [g.box(48 - w, top + 6 + k, 24 - w, 48 + w, top + 6 + k, 24 + w, 'red_felt') for k, w in ((0, 3), (1, 2), (2, 1))]; g.set(48, top + 5, 24, 'amber_lamp')   # an umbrella on the highest one: one sees it from far away
    # the red ones: seven that lie still. The eighth has legs
    for x, z, f in ((17, 20, 'east'), (24, 19, 'west'), (47, 19, 'south'), (49, 28, 'north'), (25, 45, 'north'), (45, 51, 'east'), (36, 38, 'south')): g.set(x, y + 1, z, 'red_suitcase'); g.mark('search', x, y + 1, z)
    g.mark('foe:red_trunk', 36, y + 1, 24); [g.mark('foe:trunk_crab', x, y + 1, z) for x, z in ((20, 21), (48, 24), (24, 49), (48, 49), (36, 44), (34, 14))]
    for x, z, n in ((34, 20, 4), (38, 34, 3), (14, 34, 5), (56, 38, 4), (36, 54, 4)): g.crates(x, y + 1, z, n, CASES)
    [g.lamp_post(x, y + 1, z, 4, 'spruce_fence', 'amber_lamp', None, 'road_slate') for x, z in ((34, 28), (10, 28), (58, 14), (36, 48), (30, 34))]
    if home: hut(g, 28, y, 58, 38, 65, 'board_blue', 'red_felt', 'north', 4, 'x'); g.bed(30, y + 1, 63, 'north', 'blue', side=False); g.shelf(34, y + 1, 64, 3, 3, 'north', m='bookshelf'); g.set(37, y + 1, 60, 'old_suitcase'); g.set(37, y + 2, 60, 'blue_suitcase'); g.mark('npc:perrin', 33, y + 1, 55)
    g.box(6, y, 40, 14, y, 48, GROUND); g.box(6, y + 1, 40, 14, y + 14, 48, 'air'); g.mark('waystation:lost_property', 10, y + 1, 44)
    for x, z in g.rng.integers(4, 64, (260, 2)):   # small ones lie on top and all around
        t = next((k for k in range(36, y, -1) if not g.free(x, k, z)), 0); t and math.hypot(x - 34, z - 34) < 29 and g.get(x, t, z).split('[')[0] in ('packing_crate', 'board_ochre', 'board_blue', 'spruce_planks', 'tread_felt', 'board_green', 'bone_plaster', 'dark_oak_planks', 'harness', 'road_earth') and g.free(x, t + 1, z) and max(abs(x - 10), abs(z - 44)) > 5 and g.set(x, t + 1, z, ('old_suitcase', 'blue_suitcase', 'old_suitcase')[(x + z) % 3])


@build('luggage_home', size=(69, 38, 69), base=(34, 2, 34))
def luggage_home(g): luggage_yard(g, True)
@build('luggage_wild', size=(69, 38, 69), base=(34, 2, 34))
def luggage_wild(g): luggage_yard(g, False)


site('luggage_home', 'The Lost Luggage Yard', 250, 205, pad=10, icon='crate', hint='Hills of suitcases. The red ones hold coats, and some have legs.', id='lost_property'); spread('lost_property', ['luggage_wild'])


# --- the Toll House ---------------------------------------------------------------------------------------------------------
@build('toll_house', size=(52, 42, 46), base=(26, 8, 23))
def toll_house(g):
    """A big house across the road. The keeper is gone, his boots still do the rounds."""
    y = 8; stone = mix(('road_slab_stone', 6), ('road_slate', 1), ('stone', 1)); g.box(0, y + 1, 0, 51, 41, 45, 'air'); g.box(0, y, 18, 51, y, 28, GROUND)
    for z0, z1 in ((3, 16), (30, 42)): g.hollow(12, y, z0, 40, y + 7, z1, stone, floor='spruce_planks')
    g.hollow(12, y + 7, 3, 40, y + 14, 42, stone, floor='spruce_planks'); g.box(12, y + 1, 17, 40, y + 6, 29, 'air'); g.box(13, y + 7, 17, 39, y + 7, 29, 'dark_oak_planks')
    for x in (12, 40): g.arch(x, y + 1, 23, 11, 6, 'road_slate', 'west' if x == 12 else 'east', 1); [g.column(x, y + 1, z, 6, 'road_slate') for z in (17, 29)]
    g.gable(12, y + 15, 3, 40, 42, 'slate_shingle', 'z', .7, 1, wall='board_red')
    for x in range(16, 38, 5): [g.window(x, y + 3, z, 2, 2, f, 'glass_pane', 'road_slate', style='flat', shutters='spruce') for z, f in ((3, 'north'), (42, 'south'))]; [g.window(x, y + 10, z, 2, 3, f, 'glass_pane', 'road_slate', style='flat', shutters='spruce') for z, f in ((3, 'north'), (42, 'south'))]
    for z in range(8, 40, 6): [g.window(x, y + 10, z, 2, 3, f, 'glass_pane', 'road_slate', style='flat', shutters='spruce') for x, f in ((12, 'west'), (40, 'east'))]
    # the toll gate stands open
    g.box(10, y + 1, 18, 10, y + 4, 18, 'road_slate'); g.line((10, y + 5, 18), (10, y + 12, 21), 'red_felt'); g.set(10, y + 1, 28, 'cobblestone_wall'); g.rocks(8, y + 1, 29, 1.6, WALL)
    # office
    g.door(24, y + 1, 16, 'spruce', 'south', frame='road_slate'); table(g, 18, y + 1, 7, 4, 2, 'spruce'); books(g, 15, y + 1, 4, 4, 4, 'south'); books(g, 35, y + 1, 4, 5, 4, 'south'); g.rug(23, y + 1, 7, 31, 12, 'red', 'yellow'); [g.hanging_lamp(x, y + 6, z, 1, 'amber_lamp') for x, z in ((26, 10), (17, 11), (36, 11))]
    g.stairs(38, y + 1, 13, 7, 'spruce_planks', 'west', 2); g.box(30, y + 7, 13, 37, y + 7, 14, 'air'); g.box(31, y + 8, 13, 31, y + 10, 14, 'air')
    # stable
    g.door(24, y + 1, 30, 'spruce', 'north', frame='road_slate'); [g.box(x, y + 1, 35, x, y + 3, 41, 'spruce_fence') for x in (19, 26, 33)]; [g.box(x, y + 1, 40, x + 1, y + 1, 41, 'hay_block') for x in (15, 22, 29, 36)]; g.hanging_lamp(20, y + 6, 32, 1, 'amber_lamp'); g.hanging_lamp(32, y + 6, 32, 1, 'amber_lamp')
    # the long hall upstairs, with the chest of the toll keeper at its end
    table(g, 20, y + 8, 21, 12, 3, 'spruce'); [g.hanging_lamp(x, y + 13, z, 1, 'amber_lamp') for x in (18, 34) for z in (9, 22, 36)]; books(g, 28, y + 8, 41, 9, 4, 'north'); g.bed(37, y + 8, 38, 'west', 'red', side=False); g.banner(13, y + 13, 30, 'red', 'east', 5); g.box(17, y + 8, 37, 21, y + 8, 40, 'red_carpet')
    for x, y1, z, m, f in ((19, y + 8, 40, 'extra:last_migration:toll_bar', 'north'), (38, y + 1, 5, 'chest', 'west'), (14, y + 8, 5, 'chest', 'east')): g.set(x, y1, z, f'chest[facing={f}]'); g.mark(m, x, y1, z)
    for who, x, y1, z in (('empty_boots', 28, y + 1, 10), ('empty_boots', 26, y + 1, 23), ('empty_boots', 16, y + 1, 33), ('empty_boots', 26, y + 8, 14), ('empty_boots', 26, y + 8, 30), ('strap_cutter', 34, y + 8, 30), ('strap_cutter', 30, y + 1, 33)): g.mark(f'foe:{who}', x, y1, z)
    [g.lamp_post(x, y + 1, z, 5, 'spruce_fence', 'amber_lamp', 'south' if z < 23 else 'north', 'road_slate') for x in (4, 47) for z in (17, 29)]
    # the lantern on the roof
    g.box(24, y + 22, 20, 28, y + 27, 26, 'board_bone'); [g.box(a, y + 23, b, a, y + 26, b, 'amber_lamp') for a in (24, 28) for b in (22, 23, 24)]; g.hip(23, y + 28, 19, 29, 27, 'slate_shingle', 1.2); g.tree(5, y + 1, 8, 'oak', 8); cart(g, 6, y, 38, load=6); g.rocks(46, y + 1, 7, 2, WALL)
    g.box(42, y, 32, 50, y, 40, GROUND); g.mark('waystation', 46, y + 1, 36); g.rails('-11,0,-11,-7,0,-10 -10,0,-8,-7,0,-8 3,7,-12,12,7,-8', 'spruce_fence')


spread('toll_house', ['toll_house'], pad=8)


# --- what grows and lies around on the plains --------------------------------------------------------------------------------
@prefab('bent_willow', (17, 16, 17))
def bent_willow(g): g.tree(8, 1, 8, 'willow', 8, leaves='azalea_leaves')
@prefab('split_rock', (9, 7, 7), base=(4, 1, 3))
def split_rock(g): g.sphere(2, 2, 3, 2.6, WALL); g.sphere(6, 3, 3, 2.8, WALL); g.box(4, 1, 0, 4, 6, 6, 'air'); g.set(4, 1, 3, 'moss_block')
@prefab('reed_bank', (9, 5, 9))
def reed_bank(g):
    for n in range(18): x, z = (n * 7) % 9, (n * 5 + n // 3) % 9; g.set(x, 1, z, 'lantern_reed[half=lower]' if n % 2 else 'fern'); n % 2 and g.set(x, 2, z, 'lantern_reed[half=upper]')
@prefab('wheel_wreck', (9, 7, 5))
def wheel_wreck(g): g.ring(4, 3, 2, 3, 'rope_beam', axis='z'); g.box(4, 1, 2, 4, 5, 2, 'spruce_fence'); g.box(2, 3, 2, 6, 3, 2, 'spruce_fence'); g.set(4, 3, 2, 'harness'); g.box(7, 1, 3, 8, 1, 4, 'spruce_slab[type=bottom]')
@prefab('lantern_pole', (4, 8, 3))
def lantern_pole(g): g.box(1, 1, 1, 1, 6, 1, 'spruce_fence'); g.set(2, 6, 1, 'spruce_fence'); g.set(2, 5, 1, 'amber_lamp')
@prefab('shelf_pine', (13, 16, 13))
def shelf_pine(g): g.line((6, 1, 6), (9, 9, 6), 'acacia_log'); g._cloud(9, 10, 6, 4, 'acacia_leaves', .32); g._cloud(5, 7, 7, 2.6, 'acacia_leaves', .3); g.line((7, 4, 6), (5, 7, 7), 'acacia_log')
@prefab('shelf_table', (13, 9, 11), base=(6, 1, 5))
def shelf_table(g): g.cone(6, 0, 5, 3, 5, 'shelf_rock', 2); g.where(0, 5, 0, 12, 6, 10, lambda X, Y, Z: ((X - 6) / 6) ** 2 + ((Z - 5) / 5) ** 2 < 1, mix(('shelf_rock', 4), ('orange_terracotta', 1))); g.soft(5, 7, 5, 'dead_bush')
@prefab('leaning_tree', (17, 15, 13))
def leaning_tree(g): g.line((4, 1, 6), (10, 8, 6), 'oak_log', .5); g._cloud(12, 9, 6, 4.4, 'oak_leaves', .5); g._cloud(8, 9, 5, 2.6, 'oak_leaves', .6); g.set(3, 1, 6, 'oak_log[axis=x]')
@prefab('slate_fang', (9, 15, 9), base=(4, 1, 4))
def slate_fang(g): g.line((4, 0, 4), (6, 12, 5), WALL, 1.5); g.line((3, 0, 3), (2, 6, 2), WALL, 1); g.cyl(4, 0, 4, 3, 2, WALL)
@prefab('line_kite', (15, 24, 11), base=(3, 1, 5))
def line_kite(g):
    g.box(3, 1, 5, 3, 3, 5, 'rope_beam[axis=y]'); g.line((3, 3, 5), (10, 17, 5), 'chain')
    for i in range(-3, 4): w = 3 - abs(i); g.box(11 - (i + 3) // 3, 19 + i, 5 - w, 11 - (i + 3) // 3, 19 + i, 5 + w, 'kite_red' if i % 2 else 'kite_blue')
    [g.set(12 + k % 2, 15 - k, 5, ('red_wool', 'yellow_wool')[k % 2]) for k in range(4)]
@prefab('wool_rock', (9, 7, 8), base=(4, 1, 4))
def wool_rock(g):
    """A rock with a grey stripe of wool in it, open to the day: that is how one learns where to dig."""
    g.sphere(3, 2, 4, 3, WALL); g.sphere(6, 1, 4, 2.4, WALL); g.where(0, 0, 0, 8, 6, 7, lambda X, Y, Z: (g.a > 1) & ((Y == 2) | (Y == 3)), 'trodden_seam')
