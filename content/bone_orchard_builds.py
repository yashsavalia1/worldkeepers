"""Places of the Bone Orchard: the garden, the giants, their beds, and the memories you walk into."""
import math
import random
import numpy as np
from wk import *
from grid import bare

BONES = mix(('weathered_bone', 9), ('bone_block', 1), ('long_bone', 1))
OLD = weather('weathered_bone', 'bone_block', 'mossy_vertebra', .4)
LOAM = mix(('black_loam', 6), ('coarse_dirt', 1), ('podzol', 1))
TURF = mix(('grass_block', 8), ('moss_block', 2), ('podzol', 1))
ROAD = mix(('marl_brick', 6), ('marl', 2), ('gravel', 1), ('tooth_tile', 1))
WALL = weather('marl_brick', 'marl', 'mossy_cobblestone')
LAMP = 'rib_lamp'
AMBER = mix(('amber_glass', 5), ('honey_glass', 3), ('ember_glass', 2))
AUTUMN = mix(('rust_leaves', 3), ('ember_leaves', 4), ('gold_leaves', 3))
HIDE = mix(('giant_hide', 6), ('giant_hide_pale', 2), ('moss_block', 2))
rng = random.Random(31)
MEANT = [('marl_eyes', None, 'loose:rib_lamp', 'the eyes lie in the sockets of the skull, which stands in the plan under this one'), ('mem_kitchen', None, 'loose edge', 'crumbs of paint; whoever steps off a memory is back at the bed, unhurt'), ('mem_crossroads', None, 'loose edge', 'as in the kitchen'), ('mem_holding', None, 'loose edge', 'as in the kitchen'),
         ('mem_market', None, 'loose', 'dabs of paint'), ('mem_square', None, 'loose', 'stones that have come off the mosaic'), ('nursery_keep', None, 'hangs:chain', 'strings of lights'), ('nursery_free', None, 'hangs:chain', 'strings of lights'), ('nursery_share', None, 'hangs:chain', 'strings of lights'), ('lantern_head', None, 'hangs:chain', 'strings of lights'), ('alley', None, 'hangs:chain', 'strings of flags')]


# --- drawing helpers --------------------------------------------------------------------------------------------------
def limb(g, pts, rs, m, ymin=0):
    """A bone through points, with one radius per point."""
    for (p, q), (r0, r1) in zip(zip(pts, pts[1:]), zip(rs, rs[1:])):
        d = [b - a for a, b in zip(p, q)]; L = sum(c * c for c in d) or 1; R = max(r0, r1) + 1

        def test(X, Y, Z):
            t = np.clip(((X - p[0]) * d[0] + (Y - p[1]) * d[1] + (Z - p[2]) * d[2]) / L, 0, 1)
            return ((X - p[0] - t * d[0]) ** 2 + (Y - p[1] - t * d[1]) ** 2 + (Z - p[2] - t * d[2]) ** 2 <= (r0 + (r1 - r0) * t) ** 2 + .3) & (Y >= ymin)
        lo, hi = [min(a, b) - R for a, b in zip(p, q)], [max(a, b) + R for a, b in zip(p, q)]; g.where(*lo, *hi, test, m)


def rib(g, x, y, z, half, h, r, m, a0=-28, a1=74, sides=(-1, 1), lean=0, cut=None):
    """One pair of ribs that rises out of the ground and nearly closes overhead."""
    for s in sides:
        n = 9; pts = [(x + lean * (i / n) ** 2, y + h * .22 + h * .78 * math.sin(math.radians(a0 + (a1 - a0) * i / n)), z + s * half * math.cos(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]
        if cut and s == cut[0]: pts = pts[:cut[1]]
        limb(g, pts, [r * (1.25 - .5 * i / n) for i in range(len(pts))], m)


def cloud(g, x, y, z, r, m, flat=.75, seed=0):
    """A ragged ball of leaves. Drawn with 'air' it removes exactly what it would have added."""
    if m == 'air': return g.where(x - r, y - r, z - r, x + r, y + r, z + r, lambda X, Y, Z: (X - x) ** 2 + ((Y - y) / flat) ** 2 + (Z - z) ** 2 <= (r + 1) ** 2, 'air')
    h = lambda X, Y, Z: ((X * 73 + Y * 151 + Z * 283 + seed * 37) * 2654435761 % 4294967296) / 4294967296
    k = g.a.copy(); g.where(x - r, y - r, z - r, x + r, y + r, z + r, lambda X, Y, Z: np.sqrt((X - x) ** 2 + ((Y - y) / flat) ** 2 + (Z - z) ** 2) < r - .6 + h(X, Y, Z) * 1.1, m); g.a = np.where(k > 1, k, g.a)


def land(g, height, top=TURF, under=LOAM, deep=4, clear=0):
    """Ground from a height function of X and Z; nan leaves the landscape alone."""
    X, Z = np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij'); H = np.asarray(height(X.astype(float), Z.astype(float)), float) * np.ones(X.shape); k = ~np.isnan(H); X, Z, H = X[k], Z[k], np.floor(H[k])
    for d in range(1, deep + 1): g.put(X, H - d, Z, under)
    g.put(X, H, Z, top)
    for c in range(1, clear + 1): g.put(X, H + c, Z, 'air')


SOFT = {'air', 'poppy', 'rosemary', 'fern', 'oxeye_daisy', 'short_grass', 'leaf_litter', 'heap_cap', 'lantern', LAMP, 'chain', 'light', 'jaw_lantern', 'spruce_door', 'ribwood_door'}


def rails(g, box=None, floors=('ribwood', 'marl_brick', 'tooth_tile', 'moss_block'), m=None, drop=4):
    """Call it last: a low wall on every made floor that people can walk to and fall off, with a lamp now and then."""
    nx, ny, nz = g.size; names = [bare(n) for n in g.names]; Y = np.arange(ny)[None, :, None]; x0, y0, z0, x1, y1, z1 = box or (0, 0, 0, nx, ny, nz)
    free = np.array([True] + [n in SOFT or n.endswith('_carpet') for n in names])[g.a] & ~((g.a == 0) & (Y <= g.base[1])); stand = free.copy(); stand[:, 0] = False; stand[:, 1:] &= ~free[:, :-1]; stand[:, :-1] &= free[:, 1:]
    todo = [tuple(c['p']) for c in g.marks] + [(x, g.base[1] + 1, z) for x in range(nx) for z in range(nz) if x in (0, nx - 1) or z in (0, nz - 1)]; todo = [p for p in todo if stand[p]]; seen, out = set(todo), []
    while todo:
        x, y, z = todo.pop(); edge = False
        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            u, w = x + a, z + b
            if not (0 <= u < nx and 0 <= w < nz): edge |= g.base[1] == 0; continue  # in the sky nothing comes after the border
            edge |= bool(free[u, max(0, y - drop):y + 2, w].all())
            for d in (1, 0, -1, -2, -3):
                if 0 < y + d < ny - 1 and stand[u, y + d, w]:
                    if (u, y + d, w) not in seen and (free[x, y + 2, z] if d > 0 and y + 2 < ny else free[u, y + d:y + 2, w].all()): seen.add((u, y + d, w)); todo.append((u, y + d, w))
                    break
        n = names[g.a[x, y - 1, z] - 1] if g.a[x, y - 1, z] else ''
        if edge and n.startswith(floors) and x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1: out.append((x, y, z, n))
    for x, y, z, n in out:
        if n.endswith('_slab'): g.set(x, y - 1, z, n + '[type=double]')
        h = max(q for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)) for q in range(y, y + 4) if (x + a, q, z + b) in seen)  # as high as the ground beside it, or one steps over
        g.box(x, y, z, x, h, z, m or ('ribwood_wall' if n.startswith('ribwood') else 'marl_brick_wall' if n.startswith('marl') else 'weathered_bone_wall'))
    lit = []
    for x, y, z, _ in sorted(out):
        if m != f"{hue('rust')[0]}_wall" and all((x - a) ** 2 + (y - b) ** 2 + (z - c) ** 2 > 60 for a, b, c in lit) and g.free(x, y + 1, z): lit.append((x, y, z)); g.set(x, y + 1, z, LAMP)


def posts(g, *at):
    """Lamp posts by the way, at x and z from the base cell."""
    for x, z in at:
        x, z = x + g.base[0], z + g.base[2]; y = next((y for y in range(g.base[1] + 6, 0, -1) if not g.free(x, y, z) and g.get(x, y, z) not in SOFT), None); y and all(g.free(x, y + k, z) for k in range(1, 5)) and (g.box(x, y + 1, z, x, y + 3, z, 'ribwood_wall'), g.set(x, y + 4, z, LAMP))


# Along the ways and streets, from the base cell: (x, z) a post, (x, y, z) a lamp let into the floor, (x, y, z, l) one on a chain of l. Worked out with tools/light.py.
WAYS = dict(
    nursery=[(-1, 0, 7), (-15, 0, 24), (-25, 0, -12), (1, 0, 34), (4, 20), (14, 1, 30)],
    long_room=[(3, 27), (-2, 0, -17), (2, 1), (2, 0, -8), (4, 1, -27), (-2, 18), (-2, 0, 9)],
    marl=[(64, -51), (89, 0, 2), (-9, 0, -17), (15, 0, -29), (-11, 0, 17), (15, -46), (-41, 43), (-53, 48), (64, 19), (30, 0, -17), (64, 49), (-10, -31), (38, -51), (-12, 54), (-105, 9), (77, 0, 3), (-24, -22), (-43, 24), (64, -22), (-10, -52), (-106, 0), (-33, 1, 51), (30, -55), (61, -36), (64, 30), (-41, 51), (-27, 13), (30, 0, -34), (15, -18), (-33, 20), (0, 0, 0), (59, -11), (82, 0, -11), (15, -56), (-11, 0, 27), (-33, 1, 36), (15, -38), (26, 0, 0), (-53, 41), (6, 0, -50), (54, 0, -23), (62, 0, 49), (54, 0, -50), (4, 0, -14), (64, 0, -52), (-51, 0, 50), (30, 0, -51), (-13, 2, 45), (54, 0, -31)],
    mulch=[(-51, 0, 1), (-49, 54), (-48, 0, 18), (0, 67), (0, 0, 44), (49, 0, 20), (-1, 0, -1), (-25, 0), (-38, 0), (50, 0, 3), (-12, 0), (-48, 0, -13), (40, 0, -30), (-42, 0, 35), (-29, 0, -41), (-1, 0, 7), (42, 0, 37), (30, 0, -40), (16, 0, 57), (-2, 0, 58), (-60, 54), (0, 0, 31), (49, 0, -12), (0, 0, 18), (-39, 0, -30), (-30, 0, 50), (-60, 0), (32, 0, 48), (17, 0, -48), (0, 0, 74), (70, 43), (-43, 0, 46), (0, 0, -51), (38, 70), (-18, 0, -49), (58, 0, 38), (53, 0, 48), (0, 0, -7), (-49, 0, 54), (-61, 0, 54), (69, 0, 43), (-58, 0, -1), (38, 0, 72)],
    lantern_head=[(-8, 7), (0, 0, 56), (3, 0, 29), (-23, 0, 30), (9, 52), (0, 13, 10), (-18, 13, 12), (-17, 55), (-25, 55), (-9, 56), (-3, 0, 25), (4, 47), (19, 0, 27), (4, 60), (-9, 0, 32), (26, 0, 21), (-25, 45), (23, 9, 18), (-3, 4), (-5, 0, 10), (-14, 0, 7), (-11, 0, 49), (-19, 0, 48), (10, 0, 60)],
    mulch_3=[(-6, 30, -16), (6, 30, -30), (-11, 0, -19), (-45, -19), (-26, -19), (-58, -19), (2, 30, -17), (-37, -19), (-44, 0, -19), (-30, 0, -19), (-58, 0, -19), (-20, 0, -19)],
    mulch_4=[(2, 85, -7), (-3, 85, -7), (13, 85, -16), (6, 85, -4), (-12, 85, -15)],
    marl_free=[(54, -33), (37, 0, -40), (41, -33), (37, -50), (54, 0, -33), (44, 0, -33), (37, 0, -52)],
    marl_share=[(54, -33), (37, 0, -40), (-40, 0, 22), (-32, 0, 16), (44, -33), (-24, 0, 21), (37, -50), (-35, 0, 32), (-25, 0, 29), (54, 0, -33), (44, 0, -33), (37, 0, -52)])


def ways(g, name):
    for at in WAYS[name]:
        if len(at) == 2: posts(g, at); continue
        x, y, z = (a + b for a, b in zip(at, g.base)); hang(g, x, y + at[3], z, at[3]) if len(at) == 4 else g.set(x, y, z, LAMP)


def glow(g, x0, y, z0, x1, z1, step=8, up=4, m='jaw_lantern'):
    """Lamps on chains over the floor at y, wherever there is a ceiling to hang them from."""
    for i, x in enumerate(range(x0, x1 + 1, step)):
        for z in range(z0 + i % 2 * step // 2, z1 + 1, step):
            t = next((q for q in range(y + up, min(g.size[1], y + up + 14)) if not g.free(x, q, z)), 0)
            if t > y + up and not g.free(x, y, z) and all(g.free(x, q, z) for q in range(y + 1, t)): hang(g, x, t - 1, z, t - 1 - y - up, m)


def stairwell(g, x, z, y0, y1, wall=BONES, door='south', r=4):
    """A round stair from the floor block y0 up to a deck at y1."""
    g.tube(x, y0 + 1, z, r, y1 - y0, wall, t=1.2); g.disc(x, y0, z, r, 'tooth_tile'); g.spiral(x, y0 + 1, z, r - 1.2, y1 - y0, 'ribwood', pole='long_bone')
    d = {'south': (0, r), 'north': (0, -r), 'east': (r, 0), 'west': (-r, 0)}[door]; g.arch(x + d[0], y0 + 1, z + d[1], 1, 3, None, door, deep=2, style='flat')
    for k in range(y0 + 4, y1 - 2, 7): g.set(x + r, k, z, LAMP); g.set(x - r, k + 3, z, LAMP)


def bed_plot(g, x, y, z, name, label=True):
    """The place where a giant is tended: rich soil, a frame, the bed block in the middle."""
    g.disc(x, y, z, 3, 'black_loam'); g.cyl(x, y + 1, z, 3, 1, 'ribwood_slab[type=bottom]', t=1); g.arch(x, y + 1, z + 3, 1, 1, None, 'south', style='flat'); g.set(x, y + 1, z, 'bone_bed')
    for a, b in ((-1, -1), (1, -1), (-1, 1), (1, 1)): g.set(x + a, y + 1, z + b, 'rosemary')
    if label: g.set(x + 2, y + 1, z + 4, 'plant_label')
    g.mark(f'point:bed_{name}', x, y + 1, z + 4)


def skull(g, x, y, z, rx, ry, rz, m=OLD, t=3, floor='tooth_tile', eyes=None, inside='air'):
    """Hollow skull, face towards the west, floor at y."""
    c = y + ry * .55; d = lambda X, Y, Z, k=0: ((X - x) / (rx - k)) ** 2 + ((Y - c) / (ry - k)) ** 2 + ((Z - z) / (rz - k)) ** 2
    g.where(x - rx, y - 4, z - rz, x + rx, c + ry, z + rz, lambda *a: d(*a) <= 1.02, m)
    if inside: g.where(x - rx, y + 1, z - rz, x + rx, c + ry, z + rz, lambda *a: d(*a, t) <= 1, inside)
    if inside: g.where(x - rx, y, z - rz, x + rx, y, z + rz, lambda *a: d(*a, t) <= 1, floor)
    for s in (-1, 1):
        g.where(x - rx, c, z + s * rz * .42 - 4, x - rx * .45, c + ry * .6, z + s * rz * .42 + 4, lambda X, Y, Z: (Y - c - ry * .28) ** 2 + (Z - z - s * rz * .42) ** 2 <= (rz * .22) ** 2, eyes or 'air')


def teeth(g, x, y, z, half, up=True, m='tooth_tile'):
    for i, a in enumerate(range(-half, half + 1, 2)):
        h = 2 + (i % 2); g.box(x, y if up else y - h + 1, z + a, x, y + h - 1 if up else y, z + a, m)


def bone_tree_at(g, x, y, z, h, leaves):
    """A white tree: a shin for a trunk, ribs for branches."""
    limb(g, [(x, y, z), (x, y + h, z)], [.6, .4], 'long_bone'); g.sphere(x, y, z, 1.2, 'weathered_bone', squash=.7)
    for i in range(4):
        a = i * 1.7 + h; k = h * (.55 + .12 * i); e = (round(x + math.cos(a) * h * .34), round(y + k + 2), round(z + math.sin(a) * h * .34)); g.line((x, y + round(k) - 1, z), e, 'long_bone'); cloud(g, *e, 2.4, leaves, seed=i)
    cloud(g, x, y + h, z, 3, leaves, seed=9)


def open_palm(g, x, G, z):
    """Everybody arrives in somebody's hand."""
    limb(g, [(x, G - 2, z), (x, G + 5, z), (x, G + 9, z)], [2.6, 2.6, 4.6], OLD); g.where(x - 7, G + 8, z - 7, x + 7, G + 11, z + 7, lambda X, Y, Z: np.hypot(X - x, Z - z) <= 5.4 - (G + 11 - Y) * .7, OLD); g.disc(x, G + 11, z, 4, 'moss_block'); g.box(x - 6, G + 12, z - 6, x + 6, G + 18, z + 6, 'air'); g.box(x - 6, G + 12, z - 6, x + 6, G + 18, z + 6, 'air')
    for a, l in ((200, 8), (245, 10), (285, 10), (325, 9), (120, 7)):
        c, t = math.cos(math.radians(a)), math.sin(math.radians(a)); limb(g, [(x + c * 5, G + 10, z + t * 5), (x + c * l, G + 10.5, z + t * l), (x + c * (l + 2.4), G + 12.4, z + t * (l + 2.4))], [1.3, 1.15, .8], OLD); g.set(x + c * (l + 2.6), G + 14, z + t * (l + 2.6), LAMP)
    g.stairs(x + 14, G + 1, z, 10, 'marl_brick', 'west', 5); g.box(x + 4, G + 11, z - 2, x + 5, G + 11, z + 2, 'marl_brick'); g.box(x + 3, G + 12, z - 2, x + 8, G + 14, z + 2, 'air')
    g.where(x - 4, G + 12, z - 4, x + 4, G + 12, z + 4, lambda X, Y, Z: ((q := np.hypot(X - x, Z - z)) > 3.5) & (q < 4.4) & ~((X > x) & (abs(Z - z) < 2)), 'marl_brick_wall')
    for s in (-2, 2): g.box(x + 4, G + 12, z + s, x + 5, G + 12, z + s, 'marl_brick_wall')
    g.mark('spawn', x, G + 12, z); g.set(x - 2, G + 12, z + 2, 'rosemary'); g.set(x + 1, G + 12, z + 3, 'poppy')


# --- arrival: Medlar's garden -----------------------------------------------------------------------------------------
def garden_(g):
    G = 6; land(g, lambda X, Z: np.where(((X - 38) / 38) ** 2 + ((Z - 36) / 36) ** 2 < 1, G, np.nan), deep=3, clear=18)
    g.path([(38, G, 70), (38, G, 44), (38, G, 30), (24, G, 22)], ROAD, 3); g.path([(38, G, 44), (58, G, 44)], ROAD, 3)
    for x0, z0, x1, z1 in ((12, 12, 62, 12), (12, 12, 12, 54), (62, 12, 62, 54), (12, 54, 35, 54), (41, 54, 62, 54)):
        g.box(x0, G - 1, z0, x1, G + 3, z1, WALL); g.box(x0, G + 4, z0, x1, G + 4, z1, 'bone_shingle_slab[type=bottom]')
    for x in (35, 41): limb(g, [(x, G, 54), (x, G + 6, 54), (38 + (x - 38) * .4, G + 10, 54)], [1.2, 1, .8], BONES)
    g.set(38, G + 9, 54, 'chain'); g.set(38, G + 8, 54, LAMP)
    # the cottage, with two cups on the shelf
    g.house(15, G, 15, 29, 24, h=4, wall=WALL, frame='ribwood_log', roof='leaf_thatch', base='marl_brick', floor='ribwood', door='south', wood='spruce')
    g.table(19, G + 1, 19, 2, 1, 'ribwood', set_=False); g.set(19, G + 2, 19, 'flower_pot'); g.set(20, G + 2, 19, 'flower_pot'); g.shelf(24, G + 1, 16, 5, 3, 'south'); g.mark('chest:pantry', 17, G + 1, 22); g.mark('sign:Two cups on the shelf. One has its handle on the left.', 21, G + 1, 17)
    # beans, and the heel
    for z in range(28, 41, 3):
        g.box(16, G, z, 31, G, z, 'black_loam')
        for x in range(16, 32):
            if (x + z) % 5: g.set(x, G + 1, z, 'bean_row[half=lower]'); g.set(x, G + 2, z, 'bean_row[half=upper]')
    g.sphere(24, G, 35, 8, LOAM, squash=.3); limb(g, [(22, G - 1, 35), (25, G + 4, 35), (26, G + 7, 35)], [6, 5.4, 3.4], OLD); cloud(g, 26, G + 10, 35, 2.6, 'moss_leaves'); g.mark('point:heel', 33, G + 1, 35)
    # the small bed by the wall, the water butt, the glass
    bed_plot(g, 50, G, 34, 'pippin'); g.box(56, G + 1, 22, 57, G + 2, 23, 'barrel[facing=up]'); g.set(58, G + 1, 22, 'water_cauldron[level=3]')
    g.box(44, G, 15, 59, G, 21, 'black_loam'); g.walls(44, G + 1, 15, 59, G + 4, 21, 'glass'); g.box(44, G + 5, 15, 59, G + 5, 21, 'glass')
    for x in (44, 49, 54, 59): g.box(x, G + 1, 21, x, G + 5, 21, 'long_bone'); g.box(x, G + 5, 15, x, G + 5, 21, 'long_bone')
    g.arch(52, G + 1, 21, 2, 3, None, 'south', style='flat')
    for x in range(46, 58, 2):
        for z in (16, 17, 19): g.set(x, G + 1, z, ('rosemary', 'fern', 'bean_row[half=lower]', 'poppy')[(x // 2 + z) % 4])
    g.replace('bean_row[half=lower]', 'rosemary', 45, G + 1, 15, 58, G + 1, 20); [g.hanging_lamp(x, G + 4, 18, 1, LAMP) for x in (47, 56)]; g.mark('chest:shed', 57, G + 1, 17)
    g.tree(56, G + 1, 48, 'oak', 6, 'ribwood_log', 'rust_leaves'); g.crates(53, G + 1, 50, 4); g.garden(14, G, 44, 32, 51, ('rosemary', 'fern', 'oxeye_daisy', 'poppy'), 'black_loam')
    # the Measure, the way home, the worm
    limb(g, [(56, G, 65), (56, G + 6, 65)], [2.2, 1.3], mix(('marl', 3), ('tooth_tile', 1))); g.disc(24, G, 62, 4, ROAD); open_palm(g, 38, G, 64)
    for s in (-3, 3): limb(g, [(24 + s, G, 62), (24 + s * 1.2, G + 5, 62), (24 + s * .3, G + 8, 62)], [1.2, 1, .7], BONES)
    g.mark('gate:workshop', 24, G + 1, 62); g.sphere(64, G, 60, 4, LOAM, squash=.6); g.mark('npc:long_tom', 60, G + 1, 60); g.mark('npc:medlar', 35, G + 1, 37); g.mark('mob:robin:2', 44, G + 1, 40); g.mark('mob:calfling', 46, G + 1, 47)
    g.lamp_post(41, G + 1, 47, 3, 'ribwood_wall', LAMP, None, 'marl_brick_wall'); g.lamp_post(33, G + 1, 58, 3, 'ribwood_wall', LAMP, None, 'marl_brick_wall'); g.mark('item:small_row', 13, G + 1, 25); rails(g, (28, 0, 54, 60, 40, 72)); posts(g, (2, 3), (2, -9), (11, 5), (10, 24), (-9, 25), (19, 6), (-3, 20), (3, 16), (-5, -3), (-15, 31), (-7, -13), (17, 24), (9, 12)); [g.set(43, G + 13, z, LAMP) for z in (62, 66)]
    g.mark("sign:BEANS. Not yours. If it is a heel, leave it alone, I have written to somebody.", 34, G + 1, 41)


NURSERY = dict(size=(76, 40, 72), base=(38, 6, 36), front='north')


@build('nursery', **NURSERY)
def nursery(g): garden_(g); ways(g, 'nursery')


def strewn(g, things, share, x0=2, z0=2, x1=73, z1=70):
    """Things lying or growing wherever the garden has open ground."""
    ghost = type(g)((76, 40, 72), (38, 6, 36)); ghost.mark = lambda *a, **k: None; garden_(ghost)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if ((x - 38) / 38) ** 2 + ((z - 36) / 36) ** 2 < .92 and ghost.free(x, 7, z) and not ghost.free(x, 6, z) and abs(x - 38) > 1 and g.rng.random() < share: g.set(x, 7, z, things[int(g.rng.random() * len(things))])


def strung(g, a, b, things, every=3, sag=2):
    """A line between two high points with something bright hanging from it."""
    n = int(max(abs(b[0] - a[0]), abs(b[2] - a[2]))); along = 'x' if abs(b[0] - a[0]) >= abs(b[2] - a[2]) else 'z'
    for i in range(n + 1):
        q = y if i else None; t = i / n; x, z = round(a[0] + (b[0] - a[0]) * t), round(a[2] + (b[2] - a[2]) * t); y = round(a[1] + (b[1] - a[1]) * t - sag * 4 * t * (1 - t)); g.set(x, y, z, f'chain[axis={along}]')
        if i and abs(y - q) > 1: g.box(x, min(y, q) + 1, z, x, max(y, q) - 1, z, 'chain')
        if i % every == every // 2: g.set(x, y - 1, z, things[i // every % len(things)])


def ropes(g, things):
    """Tall rib posts at the garden wall, lines from each to the arch."""
    for x, z in ((12, 12), (12, 33), (12, 54), (62, 12), (62, 33), (62, 54), (38, 12)):
        limb(g, [(x, 10, z), (x, 20, z)], [1, .7], BONES); strung(g, (x, 19, z), (38, 17, 54), things)


def heel_gone(g):
    G = 6; g.where(14, G + 1, 26, 34, G + 16, 43, lambda X, Y, Z: True, 'air'); g.box(15, G, 27, 32, G, 42, 'black_loam')


@build('nursery_keep', **NURSERY)
def nursery_keep(g):
    G = 6; strewn(g, ('leaf_litter',), .55); ropes(g, (LAMP,))
    for x, z in ((6, 44), (70, 44), (30, 66), (50, 67), (20, 60)): g.tree(x, G + 1, z, 'oak', 9, 'ribwood_log', 'rust_leaves'); t = next((y for y in range(G + 6, G + 16) if not g.free(x + 2, y, z)), 0); t and hang(g, x + 2, t - 1, z, max(1, t - G - 6), LAMP)
    for x, y, z, r in ((25, 15, 35, 5), (21, 13, 32, 4), (29, 13, 38, 4), (50, 12, 34, 3), (36, 16, 54, 3), (40, 15, 54, 3)): cloud(g, x, y, z, r, 'rust_leaves')
    g.crates(33, G + 1, 47, 3); g.lamp_post(30, G + 1, 47, 3, 'ribwood_wall', LAMP, None)


@build('nursery_free', **NURSERY)
def nursery_free(g):
    G = 6; strewn(g, ('poppy', 'oxeye_daisy', 'cornflower', 'dandelion', 'short_grass'), .5); ropes(g, ('yellow_wool', 'white_wool', 'light_blue_wool', 'pink_wool'))
    for x, z in ((6, 44), (70, 44), (30, 66), (50, 67), (20, 60)): g.tree(x, G + 1, z, 'cherry', 8)
    heel_gone(g); g.box(15, G, 27, 32, G, 42, 'farmland[moisture=7]'); g.box(15, G + 1, 27, 32, G + 1, 42, 'wheat[age=7]'); g.box(23, G, 27, 24, G, 42, 'black_loam'); g.box(23, G + 1, 27, 24, G + 1, 42, 'air')
    for x, z in ((17, 46), (24, 49), (30, 46)): g.tree(x, G + 1, z, 'oak', 5, 'ribwood_log', 'moss_leaves')
    g.box(33, G + 1, 40, 34, G + 2, 41, 'hay_block')


@build('nursery_share', **NURSERY)
def nursery_share(g):
    G = 6; strewn(g, ('wheat[age=7]', 'poppy', 'rosemary'), .3); ropes(g, (LAMP, 'yellow_wool', LAMP, 'orange_wool'))
    for x0 in (42, 52): g.table(x0, G + 1, 26, 7, 2, 'spruce', chairs=False, set_=False); [g.set(x0 + i, G + 2, 26 + i % 2, ('cake', 'candle[candles=3,lit=true]', 'flower_pot')[i % 3]) for i in range(7)]
    heel_gone(g); g.disc(24, G, 35, 6, ROAD); g.set(24, G + 1, 35, 'campfire[lit=true]')
    for i in range(8): a = i * math.pi / 4; g.chair(round(24 + math.cos(a) * 4), G + 1, round(35 + math.sin(a) * 4), 'west' if math.cos(a) > .5 else 'east' if math.cos(a) < -.5 else 'north' if math.sin(a) > 0 else 'south', 'ribwood')
    for x, z in ((17, 29), (31, 29), (17, 41), (31, 41)): g.lamp_post(x, G + 1, z, 2, 'ribwood_wall', LAMP, None)
    for x in range(15, 33): g.soft(x, G + 1, 27, 'rosemary'); g.soft(x, G + 1, 42, 'poppy')


# --- Marl: two hundred blocks of giant with a village in his ribs -----------------------------------------------------
MARL = dict(size=(216, 124, 112), base=(108, 14, 56)); MG = 14; ARM = [(146, MG - 2, 25), (146, MG + 20, 23), (143, MG + 46, 21), (146, MG + 70, 22), (146, MG + 88, 22)]


def arm(g, m, ymin=0):
    """The arm that holds nothing: a stair inside, an open hand on top."""
    limb(g, ARM, [8, 6.6, 7.4, 5.8, 5.6], m, ymin); y = MG + 88; g.where(134, y - 3, 10, 158, y, 34, lambda X, Y, Z: np.hypot(X - 146, Z - 22) <= 9 + (Y - y) * .8, m)
    for a, l in ((-150, 15), (-112, 18), (-75, 17), (-38, 14), (60, 12)):
        c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); limb(g, [(146 + c * 8, y, 22 + s * 8), (146 + c * 11, y + l * .55, 22 + s * 11), (146 + c * 9, y + l, 22 + s * 9)], [2, 1.7, 1.2], m)


def marl_leaves(g, m, arm_=True, ribs=True):
    if ribs:
        for i in range(9):
            for s in (-1, 1): cloud(g, 94 + i * 8, MG + 27 + i % 3 * 3, 56 + s * (20 - i % 3 * 3), 4.5, m, seed=i)
        for i in range(6): cloud(g, 60 - i * 9, MG + 9 - i, 45 - i * 1.6, 4, m, seed=i); cloud(g, 60 - i * 9, MG + 9 - i, 68 + i * 2, 4, m, seed=i + 7)
    if arm_:
        for x, y, z, r in ((146, 30, 17, 6), (138, 45, 20, 6), (150, 58, 27, 7), (135, 64, 16, 7), (152, 80, 18, 6), (139, 88, 26, 6), (146, 100, 12, 5), (156, 108, 24, 5), (136, 110, 16, 4), (147, 116, 13, 4)): cloud(g, x, y, z, r, m, seed=x)
        if m != 'air':  # the stair inside the arm and the palm stay open
            ghost = type(g)(MARL['size'], MARL['base']); limb(ghost, ARM, [8, 6.6, 7.4, 5.8, 5.6], 'stone'); ghost.cyl(146, MG + 89, 22, 9, 4, 'stone'); g.a[ghost.a > 1] = 0


def room(g, kind, x0, y, z0, x1, z1, back):
    """What makes a house somebody's. back: the z of the wall opposite the door."""
    d = 1 if back < (z0 + z1) / 2 else -1; f = 'south' if d > 0 else 'north'; c = (x0 + x1) // 2; k = back + d
    if kind == 'bones': g.shelf(c, y, k, 5, 3, f, mix(('bone_block', 3), ('long_bone', 2), ('skeleton_skull', 1), ('barrel[facing=up]', 1))); g.set(c - 1, y, k + 2 * d, 'stonecutter'); g.set(c, y, k + 2 * d, 'smithing_table'); g.set(c + 1, y, k + 2 * d, 'grindstone[face=floor]')
    if kind == 'records': g.shelf(c, y, k, 7, 4, f); g.table(c, y, k + 3 * d, 2, 1, 'ribwood'); g.set(x1 - 1, y, k + 2 * d, 'lectern[facing=west]')
    if kind == 'grafts':
        for i in range(x0 + 1, x1, 2): g.set(i, y, k, 'moss_block'); g.set(i, y + 1, k, ('oak_sapling', 'cherry_sapling', 'rosemary', 'fern')[i % 4])
        g.table(c, y, k + 3 * d, 2, 1, 'ribwood', chairs=False)
    if kind == 'pairs': g.bed(x0 + 1, y, k, f, 'white', side=False); g.bed(x0 + 3, y, k, f, 'pink', side=False); g.table(c + 1, y, k + 3 * d, 2, 1, 'ribwood')
    if kind == 'empty': g.set(c, y, k + 2 * d, 'cobweb'); g.set(x0 + 1, y, k + d, 'cobweb'); g.table(c, y, k + 3 * d, 1, 1, 'ribwood', set_=False)
    if kind == 'mirror': g.bed(x0 + 1, y, k, f, 'red', side=False); g.box(c + 1, y, k, c + 2, y + 2, k, 'glass'); g.rug(c - 1, y, k + 2 * d, c + 1, k + 3 * d, 'red', 'yellow'); g.set(x1 - 1, y, k + d, 'jukebox')


@build('marl', **MARL)
def marl(g):
    G = MG; H = lambda X, Z: G + np.maximum(0, 5 - abs(Z - 56 - (X - 70) * .16 + 10) * .7) * (X < 66) * (X > 8) + np.maximum(0, 5 - abs(Z - 56 - (X - 70) * -.2 - 10) * .7) * (X < 66) * (X > 8)
    land(g, lambda X, Z: np.where(((X - 108) / 107) ** 2 + ((Z - 56) / 55) ** 2 < 1, H(X, Z), np.nan), deep=5, clear=14)
    # legs, pelvis, spine
    limb(g, [(70, G + 2, 44), (40, G + 4, 39), (12, G - 1, 34)], [6, 4.6, 4], OLD); limb(g, [(70, G + 2, 68), (40, G + 4, 73), (12, G - 1, 80)], [6, 4.6, 4], OLD)
    for x, z, r in ((40, 39, 6.5), (40, 73, 6.5), (12, 34, 6), (12, 80, 6)): g.sphere(x, G + 2, z, r, OLD, squash=.8)
    for x in (62, 88): rib(g, x, G, 56, 30, 27, 3.4, OLD, a1=66)
    # ribs and the street that is his spine
    for i in range(9): rib(g, 94 + i * 8, G, 56, 29, 38, 2.2, OLD, lean=2)
    g.box(6, G, 53, 176, G, 59, ROAD); g.box(6, G, 52, 176, G, 52, 'tooth_tile'); g.box(6, G, 60, 176, G, 60, 'tooth_tile')
    for x in range(10, 172, 8):
        for z in (51, 61):
            if (x, z) in ((106, 51), (130, 51), (106, 61), (130, 61)): continue  # doors
            g.set(x, G + 1, z, 'mossy_vertebra'); g.set(x, G + 2, z, LAMP); g.set(x, G + 3, z, 'weathered_bone_slab[type=bottom]')
    # houses in the rib bays: north side opens south, south side opens north
    lots = [(91, 100), (102, 111), (113, 123), (125, 134), (136, 145), (147, 157)]; looks = [(WALL, 'leaf_thatch'), ('tooth_tile', 'bone_shingle'), ('ribwood', 'leaf_thatch'), ('marl_brick', 'bone_shingle')]
    north, south = ['bones', 'records', 'grafts', 'empty', 'pairs', 'empty'], ['mirror', 'empty', 'orrin', 'empty', 'store', 'empty']
    for i, (a, b) in enumerate(lots):
        w, r = looks[i % 4]; g.house(a, G, 40, b, 49, h=4 + i % 2 * 4, wall=w, frame='ribwood_log', roof=r, base='marl_brick', floor='ribwood', door='south', wood='spruce', furnish=north[i] == 'empty', smoke=north[i] != 'grafts'); room(g, north[i], a, G + 1, 40, b, 49, 40)
        w, r = looks[(i + 2) % 4]; g.house(a, G, 63, b, 72, h=4 + (i + 1) % 2 * 4, wall=w, frame='ribwood_log', roof=r, base='marl_brick', floor='ribwood', door='north', wood='spruce', furnish=south[i] in ('empty', 'orrin', 'store')); room(g, south[i], a, G + 1, 63, b, 72, 72)
    g.mark('npc:quince', 95, G + 1, 47); g.mark('npc:frost', 106, G + 1, 47); g.mark('npc:vetch', 118, G + 1, 47); g.mark('npc:lammas', 95, G + 1, 61); g.mark('point:orrin_home', 118, G + 1, 65); g.mark('point:orrin_table', 116, G + 1, 66); g.mark('point:candlemas_home', 141, G + 1, 47); g.mark('chest:pantry', 141, G + 1, 65); g.mark('item:frost_notes', 109, G + 1, 47); g.mark('chest:shed', 121, G + 1, 47)
    # lamps and washing between the ribs
    for i in range(8):
        x = 94 + i * 8; h = 20 + i % 3 * 4; y = G + h; w = round(29 * math.cos(math.asin((h - 8.4) / 29.6))); [g.soft(x, y, z, 'chain[axis=z]') for z in range(56 - w, 57 + w)]
        for j, z in enumerate(range(42, 72, 4)):
            if (i + j) % 2: g.set(x, y - 1, z, LAMP)
            else: g.box(x, y - 2, z, x, y - 1, z, ('white_wool', 'light_gray_wool', 'orange_wool', 'brown_wool', 'white_wool')[(i * 3 + j) % 5])
    # the market on the breastbone
    D = G + 39; g.box(92, D, 50, 160, D, 62, 'ribwood'); g.box(92, D - 1, 55, 160, D - 1, 57, 'long_bone[axis=x]'); g.walls(92, D + 1, 50, 160, D + 1, 62, 'ribwood_wall')
    for i, x in enumerate(range(98, 158, 9)):
        g.market_stall(x, D + 1, 53, 'south', (('orange', 'white'), ('brown', 'white'), ('green', 'white'))[i % 3]); i % 3 == 1 or g.market_stall(x, D + 1, 59, 'north', (('green', 'white'), ('orange', 'white'), ('brown', 'white'))[i % 3])
    for x in range(92, 161, 17):
        for z in (50, 62): (x, z) in ((92, 62), (160, 50)) or (g.box(x, D + 1, z, x, D + 4, z, 'ribwood_wall'), g.set(x, D + 5, z, LAMP))  # the stairs arrive at those two
    for x, z, door in ((87, 74, 'north'), (165, 40, 'south')):
        stairwell(g, x, z, G, D, door=door); lo, hi = sorted((z, 62 if z > 56 else 50)); X0, X1 = sorted((x, 92 if x < 92 else 160)); g.where(x - 6, D, z - 6, x + 6, D, z + 6, lambda X, Y, Z: ((q := np.hypot(X - x, Z - z)) > 3.2) & (q < 6.3), 'ribwood'); g.where(X0 - 3, D, lo - 3, X1 + 3, D, hi + 3, lambda X, Y, Z: (np.hypot(X - x, Z - z) > 3.2) & (abs((X - x) * (hi - lo) * (1 if (z < 56) else -1) * (1 if x < 92 else -1) + (Z - z) * (X1 - X0) * -1) < 34) | False, 'ribwood')
        g.path([(x, D, z + (5 if z < 56 else -5)), (92 if x < 92 else 160, D, 52 if z < 56 else 60)], 'ribwood', 3); g.box(90 if x < 92 else 159, D + 1, 50 if z < 56 else 58, 93 if x < 92 else 162, D + 2, 54 if z < 56 else 62, 'air')
    g.mark('npc:sloe', 116, D + 1, 56); g.mark('item:doorknob', 158, D + 1, 56); g.mark('item:small_row', 93, D + 1, 56)
    # the Short Table, in the hips
    g.house(64, G, 30, 86, 48, h=7, wall='tooth_tile', frame='ribwood_log', roof='leaf_thatch', base='marl_brick', floor='ribwood', door='south', wood='spruce', furnish=False); g.table(68, G + 1, 39, 14, 2, 'ribwood')
    for x in (66, 84): g.box(x, G + 1, 39, x, G + 2, 40, 'ribwood'); g.set(x, G + 1, 38, 'ribwood_stairs[facing=south]')
    g.stove(75, G + 1, 32, 'south', 'marl_brick', 8); g.box(78, G + 1, 33, 78, G + 1, 33, 'barrel[facing=up]'); g.shelf(82, G + 1, 31, 3, 3, 'south', 'barrel[facing=south]')
    for i in range(5): g.bed(66 + i * 2, G + 1, 31, 'south', ('white', 'yellow', 'orange', 'white', 'brown')[i], side=False) if i < 3 else None
    for x in (70, 80): y = next(y for y in range(G + 8, G + 30) if not g.free(x, y, 40)) - 1; g.hanging_lamp(x, y, 40, y - G - 5, LAMP)
    g.mark('npc:teasel', 77, G + 1, 34); g.mark('npc:moth', 70, G + 1, 43); g.mark('npc:wick', 80, G + 1, 43); g.mark('point:supper', 75, G + 1, 45); g.mark('chest:pantry', 84, G + 1, 34)
    # the square: a pump, and the stones of people who have been finished with
    g.fountain(76, G + 1, 66, 3, 'marl_brick', lamp=LAMP); g.mark('point:pump', 76, G + 1, 71)
    for i in range(9): x, z = 46 + i % 5 * 4, 47 + i // 5 * 4 if i < 5 else 64; y = int(H(x, z)); g.set(x, y + 1, z, 'tooth_tile_wall'); g.set(x, y, z, 'moss_block')
    g.mark('sign:CORIN PELL, HATTER. Everybody forgot him at the same time. Sorry, Corin.', 54, int(H(54, 65)) + 1, 65); g.mark('mob:headstone_snail', 50, G + 1, 62); g.mark('mob:calfling:2', 34, G + 1, 56)
    for x, z in ((30, 48), (22, 62), (34, 90), (60, 92), (100, 88), (120, 92), (36, 22), (70, 18), (110, 22)): bone_tree_at(g, x, G + 1, z, 8 + x % 4, 'rust_leaves' if x % 3 else 'moss_leaves')
    # the skull at the end of the street: Marl's bed, and somebody on a folding chair
    skull(g, 190, G, 56, 20, 17, 18, floor=ROAD); g.arch(172, G + 1, 56, 7, 9, 'long_bone', 'west', deep=6); g.box(168, G, 53, 180, G, 59, ROAD)
    for z in (50, 62): g.where(188, G + 20, z - 3, 194, G + 30, z + 3, lambda X, Y, Z: np.hypot(X - 191, Z - z) <= 3, 'air')
    bed_plot(g, 192, G, 56, 'marl'); limb(g, [(199, G, 56), (201, G + 6, 55), (198, G + 11, 57)], [2, 1.4, .8], 'ribwood_log'); g.line((200, G + 7, 55), (202, G + 9, 51), 'ribwood_log'); g.set(202, G + 9, 50, 'ribwood_wall')  # point:bed_marl
    g.mark('sign:The branch his hand should grow from ends in a clean old cut. Old twine, knotted at even lengths.', 198, G + 1, 52); g.mark('item:old_twine', 200, G + 1, 50); g.mark('npc:crane', 184, G + 1, 63); g.chair(184, G + 1, 65, 'north', 'birch'); g.disc(184, G, 64, 1, 'salted_soil'); g.mark('point:marl_ear', 183, G + 1, 48)
    for x, z in ((182, 46), (198, 46), (198, 66), (180, 66)): g.box(x, G + 1, z, x, G + 2, z, 'long_bone'); g.set(x, G + 3, z, LAMP)
    teeth(g, 173, G + 11, 56, 6, False); posts(g, (81, -4), (81, 7), (70, 4), (-12, 35), (62, -42), (63, -29), (-52, 33), (-42, 30), (75, -4), (93, -4), (-32, 43), (-32, 28), (5, -36), (29, -28), (53, -38), (63, 37), (-9, -43), (12, 37), (29, -45), (5, -24), (-23, 17), (62, -51))
    # the arm, and the other hand lying in the grass
    arm(g, OLD); stairwell(g, 146, 23, G, G + 88, door='north'); g.box(142, G + 89, 17, 150, G + 93, 27, 'air'); g.box(145, G + 1, 12, 147, G + 3, 19, 'air'); g.box(145, G, 12, 147, G, 19, ROAD); g.set(148, G + 3, 17, LAMP)
    g.mark('point:palm', 141, G + 89, 18); g.chair(140, G + 89, 22, 'west', 'ribwood'); g.set(152, G + 89, 24, LAMP); g.mark('chest:grave', 151, G + 89, 20); g.mark('item:small_row', 146, G + 89, 28)
    limb(g, [(152, G + 6, 88), (122, G + 3, 99), (98, G, 101)], [6.4, 5, 4], OLD); g.sphere(92, G, 101, 6, OLD, squash=.5)
    for i, z in enumerate((93, 97, 101, 105)): limb(g, [(88, G + 1, z), (80 - i % 2 * 2, G + 2, z - 1 + i * .6), (75, G, z - 1 + i)], [1.8, 1.6, 1.2], OLD)
    g.mark('boss:little_finger', 56, G + 1, 88); g.mark('point:finger_at', 56, G + 1, 84); g.mark('rematch:little_finger', 64, G + 1, 80); g.mark('chest:grave', 98, G + 1, 94)
    rails(g, (76, D, 28, 176, D + 3, 84)); rails(g, (130, G + 88, 6, 162, G + 92, 38), ('weathered_bone', 'bone_block', 'mossy_vertebra', 'ribwood', 'tooth_tile'), 'weathered_bone_wall')
    ways(g, 'marl')


@build('marl_ears', **MARL)
def marl_ears(g): marl_leaves(g, 'moss_leaves')


@build('marl_eyes', **MARL)
def marl_eyes(g):
    marl_leaves(g, mix(('moss_leaves', 3), ('rust_leaves', 2)))
    for z in (50, 62): g.where(186, MG + 22, z - 4, 196, MG + 29, z + 4, lambda X, Y, Z: (np.hypot(X - 191, Z - z) <= 4) & (Y == MG + 23), LAMP)


def arm_down(g):
    marl_leaves(g, 'air', ribs=False); arm(g, 'air', MG + 13); g.box(128, MG + 86, 2, 166, MG + 109, 40, 'air'); g.box(149, 64, 26, 149, 67, 26, 'air'); land(g, lambda X, Z: np.where(np.hypot(X - 146, Z - 23) < 7, MG + 12, np.nan), top='grave_moss', under=OLD, deep=1)
    limb(g, [(150, MG + 3, 16), (186, MG + 2, 14)], [5, 4], OLD); g.sphere(166, MG + 2, 15, 6, OLD, squash=.8)
    for i in range(4): limb(g, [(188, MG + 1, 10 + i * 3), (196, MG + 1, 9 + i * 4)], [1.7, 1.2], OLD)


@build('marl_keep', **MARL)
def marl_keep(g):
    marl_leaves(g, mix(('rust_leaves', 4), ('moss_leaves', 1)))
    for x in range(20, 170, 16): g.set(x, MG + 1, 56, 'leaf_litter')
    g.crates(72, MG + 1, 50, 5)


@build('marl_free', **MARL)
def marl_free(g):
    G = MG; arm_down(g); marl_leaves(g, 'air', arm_=False); g.mark('point:palm_down', 166, MG + 1, 23)
    for x0, z0, x1, z1 in ((22, 84, 50, 98), (100, 78, 140, 88), (20, 16, 32, 28), (84, 14, 130, 26)):
        g.box(x0, G, z0, x1, G, z1, 'farmland[moisture=7]'); g.where(x0, G + 1, z0, x1, G + 1, z1, lambda X, Y, Z: True, 'wheat[age=7]'); g.walls(x0 - 1, G + 1, z0 - 1, x1 + 1, G + 1, z1 + 1, 'ribwood_wall')
    for x, z in ((60, 82), (72, 80), (84, 84), (52, 24), (62, 20)): g.tree(x, G + 1, z, 'oak', 6, 'ribwood_log', 'moss_leaves')
    ways(g, 'marl_free')


@build('marl_share', **MARL)
def marl_share(g):
    G = MG; arm_down(g); g.mark('point:palm_down', 166, MG + 1, 23); g.disc(76, G, 80, 9, ROAD); g.set(76, G + 1, 80, 'campfire[lit=true]'); g.box(75, G, 79, 77, G, 81, 'hay_block'); g.set(76, G + 1, 80, 'campfire[lit=true]')
    for r, n in ((5, 8), (8, 14)):
        for i in range(n): a = i * 2 * math.pi / n; c, s = math.cos(a), math.sin(a); g.chair(round(76 + c * r), G + 1, round(80 + s * r), 'west' if c > .7 else 'east' if c < -.7 else 'north' if s > 0 else 'south', 'ribwood')
    for x in range(64, 90, 6): g.lamp_post(x, G + 1, 91, 3, 'ribwood_wall', LAMP, None)
    for i in range(9): x = 94 + i * 8; g.soft(x, G + 1, 80, 'oak_sapling'); g.soft(x, G + 1, 34, 'cherry_sapling')
    ways(g, 'marl_share')


# --- Winnow: seven ribs, one broken, six notes ------------------------------------------------------------------------
WINNOW = dict(size=(92, 66, 72), base=(46, 8, 36)); WG = 8


@build('winnow', **WINNOW)
def winnow(g):
    H = lambda X, Z: WG + 7 * np.clip(1.25 - np.hypot((X - 46) / 40, (Z - 36) / 32), 0, 1); land(g, lambda X, Z: np.where(((X - 46) / 45) ** 2 + ((Z - 36) / 35) ** 2 < 1, H(X, Z), np.nan), deep=8, clear=8); T = WG + 7
    for i in range(7): rib(g, 16 + i * 10, T - 4, 36, 26, 44, 2.1, OLD, lean=3, cut=(1, 5) if i == 4 else None)
    g.path([(1, WG, 36), (10, WG + 2, 36), (18, T - 1, 36), (30, T, 36), (84, T - 1, 36)], mix(('marl_brick', 6), ('marl', 3), ('tooth_tile', 1)), 5, clear=4)  # no gravel, the slope falls away under it
    for x in range(20, 80, 5): g.sphere(x, int(H(x, 43)), 43, 1.6, 'mossy_vertebra')
    # wind chimes: what makes the notes
    for i in range(6):
        x = 18 + i * 10; [g.soft(x, T + 36, z, 'long_bone[axis=z]') for z in range(24, 49)]
        for j, z in enumerate((31, 34, 38, 41)): n = 4 + (i * 3 + j * 5) % 9; g.box(x, T + 36 - n, z, x, T + 35, z, 'chain'); g.set(x, T + 35 - n, z, ('bell[attachment=ceiling]', 'long_bone', 'skeleton_skull', LAMP)[(i + j) % 4])
    # the walk along the breastbone, and a nest full of other people's things
    D = T + 40; g.box(14, D, 35, 80, D, 37, 'ribwood'); g.walls(14, D + 1, 34, 80, D + 1, 38, 'ribwood_wall'); g.box(14, D, 34, 80, D, 34, 'ribwood'); g.box(14, D, 38, 80, D, 38, 'ribwood'); stairwell(g, 82, 36, T - 1, D, door='west'); g.box(77, D + 1, 35, 82, D + 3, 37, 'air'); g.where(76, D, 31, 88, D, 41, lambda X, Y, Z: ((q := np.hypot(X - 82, Z - 36)) > 3.2) & (q < 5.4), 'ribwood')
    g.spiral(82, T, 36, 2.8, D - T + 1, 'ribwood', pole='long_bone'); g.dome(20, D + 1, 36, 4, mix(('ribwood_log', 2), ('rust_leaves', 1), ('hay_block', 2)), h=3, inside='air'); g.box(20, D + 1, 34, 25, D + 2, 38, 'air'); g.disc(20, D, 36, 4, 'hay_block'); g.mark('chest:nest', 18, D + 1, 36); g.mark('mob:pickbone', 30, D + 1, 36); g.mark('item:childs_shoe', 19, D + 1, 38); g.mark('item:small_row', 52, D + 1, 36)
    bed_plot(g, 46, T, 36, 'winnow')
    for r in range(3):
        for i in range(5): g.chair(38 + i * 4, int(H(38 + i * 4, 45 + r * 3)) + 1, 45 + r * 3, 'north', 'ribwood')
    g.mark('npc:candlemas', 40, T + 1, 41); g.mark('point:winnow_chairs', 52, int(H(52, 43)) + 1, 43); g.mark('chest:grave', 70, T - 2, 40)
    for x in (30, 62): g.lamp_post(x, int(H(x, 41)) + 1, 41, 3, 'ribwood_wall', LAMP, None)
    # he was a market: awnings between the ribs, and stalls that are getting ready for it again
    for i in range(6):
        for s in (-1, 1):
            if (i, s) in ((3, 1), (4, 1)): continue
            c = ('orange_wool', 'yellow_wool', 'white_wool', 'red_wool')[(i + (s > 0)) % 4]
            for k in range(1, 10):
                sag = round(5 * (1 - ((k - 5) / 5) ** 2))
                for d in range(9): a = math.asin(min(1, (30 - sag * .5 - d * .8) / 44)); g.soft(16 + i * 10 + k, T - 4 + round(44 * math.sin(a)), round(36 + s * (26 * math.cos(a) - .5)), c if d % 4 else 'white_wool')
    for x, z, c in ((22, 48, 'orange'), (60, 50, 'yellow'), (26, 25, 'red'), (44, 23, 'orange'), (62, 25, 'white')):
        y = T
        while g.free(x, y, z): y -= 1
        while not g.free(x, y + 1, z): y += 1
        for a, b in ((-2, -2), (2, -2), (-2, 2), (2, 2)): g.box(x + a, y - 2, z + b, x + a, y + 3, z + b, 'ribwood_wall')
        for a in range(-3, 4): g.box(x + a, y + 4, z - 3, x + a, y + 4, z + 3, 'white_wool' if a % 2 else f'{c}_wool')
        g.box(x - 1, y - 1, z, x + 1, y, z, 'ribwood'); g.box(x - 1, y + 1, z, x + 1, y + 1, z, 'ribwood'); g.set(x - 1, y + 2, z, 'shin_fruit' if c == 'red' else 'potted_orange_tulip'); g.set(x + 1, y + 2, z, 'bell[attachment=floor]' if c == 'yellow' else 'cake'); g.set(x, y + 3, z + 2, LAMP); g.set(x + 1, y + 1, z + 2, 'barrel[facing=up]')
    for i, (x, z) in enumerate(((8, 24), (10, 52), (30, 64), (62, 65), (84, 50), (84, 20), (56, 7), (32, 8))): h = int(H(x, z)); (fruit_at if i % 2 else tall_tree_at)(g, x, h + 1, z, *((9,) if i % 2 else (16, AUTUMN)))
    rails(g, (12, D, 28, 90, D + 3, 44), ('ribwood', 'hay_block'))


@build('winnow_ears', **WINNOW)
def winnow_ears(g):
    for i in range(7):
        for s in (-1, 1):
            if (i, s) != (4, 1): cloud(g, 18 + i * 10, WG + 26 + i % 2 * 6, 36 + s * 22, 4.6, 'moss_leaves', seed=i)
    skull(g, 9, WG + 3, 20, 9, 9, 8, inside=None)


@build('winnow_eyes', **WINNOW)
def winnow_eyes(g):
    winnow_ears(g); skull(g, 9, WG + 3, 20, 9, 9, 8, inside=None, eyes=LAMP)
    for i in range(12): cloud(g, 14 + i * 6, WG + 40, 36 + (12 if i % 2 else -12), 4, mix(('rust_leaves', 2), ('moss_leaves', 1)), seed=i)


# --- the Long Room ----------------------------------------------------------------------------------------------------
@build('long_room', size=(48, 28, 84), base=(24, 6, 42))
def long_room(g):
    G = 6; land(g, lambda X, Z: np.where(((X - 24) / 24) ** 4 + ((Z - 42) / 42) ** 4 < 1, G, np.nan), deep=3, clear=16)
    g.box(9, G, 8, 39, G, 76, 'tooth_tile'); g.box(22, G, 8, 26, G, 76, ROAD); g.walls(9, G + 1, 8, 39, G + 2, 76, WALL); g.walls(9, G + 3, 8, 39, G + 8, 76, 'glass')
    g.where(9, G + 9, 8, 39, G + 21, 76, lambda X, Y, Z: (abs(np.hypot((X - 24) / 15.4, (Y - G - 8) / 11.5) - 1) < .055) | (((Z == 8) | (Z == 76)) & (np.hypot((X - 24) / 15.4, (Y - G - 8) / 11.5) < 1)), lambda x, y, z: ('glass', 'amber_glass', 'honey_glass', 'ember_glass')[int(math.hypot(x - 24, (y - G - 8) * 1.3) // 3) % 4] if z in (8, 76) else 'glass' if y < G + 15 else ('amber_glass', 'honey_glass')[z // 8 % 2])
    for z in range(8, 77, 8.5.__trunc__()):
        g.where(8, G + 1, z, 40, G + 22, z, lambda X, Y, Z: ((Y <= G + 8) & ((abs(X - 24) == 15) | (abs(X - 24) == 16))) | ((Y > G + 8) & (abs(np.hypot((X - 24) / 16, (Y - G - 8) / 12) - 1) < .06)), 'long_bone')
    g.arch(24, G + 1, 76, 5, 5, 'long_bone', 'south', deep=2)
    posts(g, (-3, 38), (4, 38), (20, 21), (9, -32))
    # sixty chairs around one root
    limb(g, [(24, G, 13), (25, G + 6, 14), (22, G + 12, 13), (24, G + 17, 15)], [3, 2, 1.6, 1], 'ribwood_log'); g.sphere(24, G, 13, 5, LOAM, squash=.4)
    for i in range(5): a = i * 1.26; limb(g, [(24, G + 2, 13), (24 + math.cos(a) * 7, G + 1, 14 + math.sin(a) * 5)], [1, .6], 'ribwood_log')
    for i in range(6): cloud(g, 18 + i % 3 * 6, G + 13 + i % 2 * 3, 12 + i // 3 * 4, 3, 'moss_leaves', seed=i)
    for r in range(10):
        for c in (12, 15, 18, 30, 33, 36): g.chair(c, G + 1, 24 + r * 4, 'north', 'ribwood'); (r * 7 + c) % 5 or g.set(c, G + 1, 25 + r * 4, 'candle[candles=2,lit=true]')
    for z in range(20, 76, 9):
        for x in (14, 24, 34): t = next(y for y in range(G + 9, g.size[1]) if not g.free(x, y, z)); hang(g, x, t - 1, z, t - G - 6)
    for x in range(11, 38, 3): g.soft(x, G + 1, 9, ('fern', 'rosemary', 'heap_cap')[x % 3])
    # two cups, laid every evening by nobody
    g.box(29, G + 1, 71, 30, G + 1, 71, 'ribwood'); g.chair(28, G + 1, 71, 'east', 'ribwood'); g.chair(31, G + 1, 71, 'west', 'ribwood'); g.set(29, G + 2, 71, 'flower_pot'); g.set(30, G + 2, 71, 'flower_pot'); g.set(29, G + 1, 73, 'candle[candles=1,lit=true]')
    g.mark('point:two_cups', 30, G + 1, 69); g.mark('sign:Two cups, still warm. The handle of one points left.', 32, G + 1, 73); g.mark('npc:hobb', 19, G + 1, 28); g.mark('item:sitters_card', 34, G + 1, 40); g.mark('point:card_at', 34, G + 1, 41); g.mark('chest:pantry', 12, G + 1, 73); g.mark('item:small_row', 37, G + 1, 10); g.mark('mob:robin', 24, G + 1, 60)
    g.crates(14, G + 1, 71, 5); g.box(42, G + 1, 60, 44, G + 1, 61, 'ribwood_slab[type=top]'); g.set(45, G + 1, 60, 'mossy_vertebra'); g.mark('sign:A wheelbarrow and a spade, worn on its left side. Nobody here is left-handed.', 43, G + 1, 63); g.mark('point:wheelbarrow', 43, G + 1, 64); g.mark('item:nearly_note', 43, G + 1, 62)
    ways(g, 'long_room')


# --- the Heap Pit -----------------------------------------------------------------------------------------------------
@build('heap_pit', size=(84, 66, 84), base=(42, 22, 42))
def heap_pit(g):
    G = 22; R = lambda X, Z: np.hypot(X - 42, Z - 42); n = lambda X, Z: g.noise(X, Z, 9, 3)
    land(g, lambda X, Z: np.where(R(X, Z) < 41, np.where(R(X, Z) < 23, G - 13, np.minimum(G + 2, G - 13 + (R(X, Z) - 23) * .95) - np.maximum(0, (R(X, Z) - 39)) * 1), np.nan), top=mix(('black_loam', 8), ('podzol', 1), ('soul_soil', 1)), deep=9, clear=16)
    for r, y in ((23, G - 13), (30, G - 7), (36, G - 1)): g.where(0, y, 0, 83, y, 83, lambda X, Y, Z: (abs(R(X, Z) - r) < .6) & ((X + Z) % 3 > 0), 'ribwood_log')
    for i in range(7):
        a = i * .9 + .3; x, z = 42 + math.cos(a) * 27, 42 + math.sin(a) * 27; limb(g, [(x, G - 11, z), (x + math.cos(a) * 2, G - 3, z + math.sin(a) * 2), (x - math.cos(a) * 4, G + 5, z - math.sin(a) * 4)], [1.8, 1.5, .9], OLD)
    for i in range(46):
        a, r = rng.random() * 6.28, 24 + rng.random() * 14; x, z = round(42 + math.cos(a) * r), round(42 + math.sin(a) * r); y = next((y for y in range(G + 3, G - 14, -1) if g.get(x, y, z) not in (None, 'air')), None)
        if y: g.soft(x, y + 1, z, rng.choice(['heap_cap', 'brown_mushroom', 'red_mushroom', 'heap_cap', 'fern']))
    for a in (0, 1.6, 3.1, 4.7): x, z = round(42 + math.cos(a) * 19), round(42 + math.sin(a) * 19); g.set(x, G - 13, z, 'hay_block'); g.set(x, G - 12, z, 'campfire[lit=true]')
    # the spade it has not put away, and somebody's hand still holding on to the edge
    limb(g, [(12, G - 4, 26), (15, G + 32, 23)], [1.5, 1.2], 'ribwood_log'); limb(g, [(11, G + 34, 17), (15, G + 32, 23), (19, G + 34, 29)], [1.1, 1.3, 1.1], 'ribwood_log'); limb(g, [(11, G + 34, 17), (12, G + 40, 21), (16, G + 40, 26), (19, G + 34, 29)], [1.1, 1, 1, 1.1], 'ribwood_log'); g.where(4, G - 14, 16, 18, G + 4, 38, lambda X, Y, Z: (abs(X - 11.6 - (Y - G) * .06) < 1.2) & (abs(Z - 27) < 8 - np.maximum(0, G - 8 - Y) * 1.1), 'giantiron_block')
    for k, y in enumerate((6, 13, 20, 27)): g.set(int(13.4 + 3 * (y + 4) / 36) + 1, G + y, round(26 - 3 * (y + 4) / 36), LAMP)
    for i in range(5):
        a = -.55 + i * .2; c, t = math.cos(a), math.sin(a); limb(g, [(42 + c * 41, G + 1, 42 + t * 41), (42 + c * 38, G + 7 + i % 3, 42 + t * 38), (42 + c * 31, G + 5, 42 + t * 31), (42 + c * 28, G - 4, 42 + t * 28)], [2.2, 2.1, 1.7, 1.2], OLD)
    for i in range(20):
        a = i * math.pi / 10 + .16; x, z = 42 + math.cos(a) * 39, 42 + math.sin(a) * 39
        if i % 5 and z < 72 and g.free(x, G + 3, z): g.box(x, G + 1, z, x, G + 3 + i % 2, z, 'bone_shingle'); g.soft(x, G + 4 + i % 2, z, 'rib_lamp' if i % 4 == 1 else 'moss_carpet')
    # what it keeps, in the wall
    g.box(39, G - 12, 6, 45, G - 8, 20, 'air'); g.hollow(33, G - 13, 2, 51, G - 7, 10, LOAM, floor='tooth_tile'); g.box(40, G - 12, 9, 44, G - 9, 20, 'air'); g.box(40, G - 13, 9, 44, G - 13, 20, 'black_loam'); g.box(34, G - 8, 3, 50, G - 8, 9, 'air')
    for x in range(35, 50, 2): g.box(x, G - 12, 3, x, G - 11 + x % 3, 3, 'long_bone'); g.soft(x, G - 12, 4, 'skeleton_skull')
    g.set(37, G - 8, 6, LAMP); g.set(47, G - 8, 6, LAMP); g.mark('chest:sexton_store', 42, G - 12, 5); g.mark('item:small_row', 48, G - 12, 6)
    g.mark('point:pit_mid', 42, G - 12, 42); g.mark('boss:sexton', 42, G - 12, 38); g.mark('rematch:sexton', 42, G - 12, 60); g.mark('npc:barley', 42, G + 2, 80); g.mark('point:rim', 45, G + 2, 80); g.lamp_post(39, G + 2, 80, 3, 'ribwood_wall', LAMP, None); g.crates(49, G + 2, 79, 3)


# --- the Split --------------------------------------------------------------------------------------------------------
@build('split', size=(132, 60, 72), base=(66, 34, 32))
def split(g):
    G, F = 34, 11; mid = lambda X: 32 + 3 * np.sin(X / 13)

    def height(X, Z):
        d = abs(Z - mid(X)); w = np.where(X > 74, 10 + np.minimum(12, (X - 74) * .9), 8 + 1.5 * np.sin(X / 5)); floor = np.maximum(F, G - np.maximum(0, X - 6) * .9)
        ledge = np.where(d < w, floor, np.where(d < w + 3, np.maximum(floor, G - 9), np.where(d < w + 5, np.maximum(floor, G - 4), G))); return np.where((X > 2 + (d / 12) ** 2 * 3) & (X < 124 - (d / (w + 7)) ** 3 * 14) & (d < w + 5.6 + 1.4 * np.sin(X / 3.1 + (Z > 32) * 2)), ledge, np.nan)
    land(g, height, top=mix(('marl', 5), ('coarse_dirt', 2), ('moss_block', 2)), under=mix(('marl', 9), ('giantiron_ore', 1)), deep=12, clear=26); g.where(0, G + 1, 0, 131, 59, 63, lambda X, Y, Z: Y > G, 'air')
    # graves on both sides
    for i, x in enumerate(range(26, 74, 9)):
        s = 1 if i % 2 else -1; z = round(32 + 3 * math.sin(x / 13)) + s * 11; y = F + 1; g.box(x, y - 1, z - 1, x + 5, y + 3, z + s * 3, 'air'); g.box(x, y - 1, z - 2, x + 5, y - 1, z + s * 4, 'tooth_tile'); g.box(x, y, z + s * 3, x + 5, y + 3, z + s * 3, WALL); g.box(x + 1, y, z + s * 2, x + 4, y, z + s * 2, 'ribwood_slab[type=top]'); g.set(x, y, z + s * 2, 'skeleton_skull'); g.set(x + 5, y + 2, z + s * 2, LAMP)
        g.box(x + 1, y, z - s * 7, x + 4, y + 3, z, 'air'); g.box(x + 1, y - 1, z - s * 6, x + 4, y - 1, z, 'marl')
        if i in (0, 2, 3): g.mark('chest:grave', x + 3, y, z)
        if i == 4: g.mark('item:boot_heel', x + 2, y, z); g.mark('sign:Somebody stood here in good boots on a spring morning, and then there was no here.', x + 4, y, z)
        if i == 1: g.mark('item:small_row', x + 2, y, z)
    for x in (34, 58): z0, z1 = 16, 48; g.bridge((x, G + 1, z0), (x, G + 1, z1), 'ribwood', 3, 'ribwood_wall', sag=-2); rib(g, x, G - 6, 32, 17, 9, 1.3, OLD, a0=-10)
    # a skull with a bad tooth
    skull(g, 98, F, 34, 24, 19, 21, floor=mix(('marl', 3), ('tooth_tile', 2), ('black_loam', 1))); g.arch(74, F + 1, 34, 11, 9, None, 'west', deep=9); g.box(66, F, 29, 84, F, 39, 'marl'); teeth(g, 78, F + 9, 34, 6, False); teeth(g, 77, F + 1, 29, 0); teeth(g, 77, F + 1, 39, 0)
    for i in (0, 1, 2, 4, 5): a = i * 1.05; g.set(round(98 + math.cos(a) * 20), F + 5, round(34 + math.sin(a) * 17), LAMP)
    # an old wound that healed over: water, hanging leaves, trees that hold on to the edge, somebody's laundry
    for i, x in enumerate(range(14, 118, 8)):
        for s in (-1, 1):
            w = 10 + min(12, (x - 74) * .9) if x > 74 else 8 + 1.5 * math.sin(x / 5); z = round(32 + 3 * math.sin(x / 13) + s * (w + 5.5))
            if (i + (s > 0)) % 2: (fruit_at if i % 4 == 1 else bone_tree_at)(g, x, G + 1, z, *((7,) if i % 4 == 1 else (8 + i % 3, AUTUMN)))
            else: cloud(g, x, G, z - s, 3, AUTUMN, seed=i); [g.soft(x + k, G - 1 - j, z - s * 3, 'gold_leaves' if (j + k) % 3 else 'ember_leaves') for k in range(-1, 2) for j in range(4 + (i * 5 + k * 3) % 6)]
    for x in range(24, 72): z = round(float(mid(np.float64(x))) + 4 * math.sin(x / 6)); g.box(x, F, z, x, F, z + 1, 'water'); g.box(x, F - 1, z, x, F - 1, z + 1, 'marl')
    for i, x in enumerate((22, 42, 50, 68)): z = round(float(mid(np.float64(x)))); strung(g, (x, G - 2, z - 13), (x + 3, G - 2, z + 13), [LAMP, 'orange_wool', 'white_wool', 'jaw_lantern', 'yellow_wool'], sag=3)
    limb(g, [(12, G - 6, 20), (20, G + 6, 26), (24, G + 14, 32), (20, G + 6, 38), (12, G - 6, 44)], [2.4, 2.1, 1.7, 2.1, 2.4], OLD); hang(g, 23, G + 12, 32, 4)
    g.mark('boss:toothache', 102, F + 1, 34); g.mark('point:tooth_at', 100, F + 1, 34); g.mark('rematch:toothache', 86, F + 1, 40); g.mark('chest:skull', 113, F + 1, 34); g.mark('mob:marrow_grub', 50, F + 1, 33); g.mark('mob:skull_bees', 70, F + 2, 33); g.mark('point:split_edge', 6, G + 1, 32)


# --- the Furrow: the lead bell and the bed of the one in front --------------------------------------------------------
FURROW = dict(size=(208, 50, 72), base=(104, 8, 36)); FG = 8


@build('furrow', **FURROW)
def furrow(g):
    G = FG; land(g, lambda X, Z: np.where((abs(Z - 36) < 14 + 3 * np.sin(X / 9)) | (np.hypot(X - 170, Z - 36) < 34), G, np.nan), deep=4, clear=14); g.box(0, G, 29, 160, G, 43, ROAD); g.box(0, G, 28, 160, G, 28, 'tooth_tile'); g.box(0, G, 44, 160, G, 44, 'tooth_tile')
    # his footprints are ponds now
    for i, x in enumerate(range(36, 140, 17)):
        z = 23 if i % 2 else 49; g.where(x - 7, G - 1, z - 4, x + 7, G, z + 4, lambda X, Y, Z: ((X - x) / 6.5) ** 2 + ((Z - z) / (3.6 - (X - x) * .12)) ** 2 < 1, 'water'); g.where(x - 7, G - 2, z - 4, x + 7, G - 2, z + 4, lambda X, Y, Z: True, 'clay')
        for t in range(4): g.set(x + 8, G, z - 3 + t * 2, 'water')
    g.mark('chest:pond', 53, G + 1, 28); g.mark('item:little_bell', 104, G + 1, 28); g.mark('item:small_row', 121, G + 1, 45)
    # the arch with the lead bell, the signpost where the roads used to meet
    for z in (25, 47): limb(g, [(20, G - 1, z), (20, G + 12, z), (20, G + 21, 36 + (z - 36) * .45)], [2.6, 2.1, 1.6], OLD)
    limb(g, [(20, G + 21, 31), (20, G + 23, 36), (20, G + 21, 41)], [1.6, 1.8, 1.6], OLD); g.box(20, G + 4, 36, 20, G + 21, 36, 'chain'); g.set(20, G + 3, 36, 'lead_bell_block'); g.set(20, G + 1, 36, 'marl_brick_wall'); g.set(20, G + 2, 36, 'marl_brick_slab[type=bottom]'); g.mark('point:lead_bell', 22, G + 1, 36)
    g.box(8, G + 1, 33, 8, G + 6, 33, 'ribwood_log'); [g.box(8 + a * 2, G + 3 + k, 33 + b * 2, 8 + a, G + 3 + k, 33 + b, 'ribwood_wall') for k, (a, b) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1)))]; g.mark('sign:Four arms, no names. Somebody has planed them off, very neatly.', 10, G + 1, 34)
    for x in range(30, 160, 26): g.lamp_post(x, G + 1, 27, 4, 'ribwood_wall', LAMP, None); g.set(x + 6, G + 1, 45, 'tooth_tile_wall')
    for i in range(9): x = 38 + i * 13; rib(g, x, G - 2, 36, 17, 25 - abs(i - 4), 1.5, OLD, a1=62 + i % 3 * 5); hang(g, x, G + 17, 27 + i % 2 * 18, 5, 'jaw_lantern' if i % 2 else LAMP)
    for x, z in ((46, 22), (78, 50), (112, 22), (140, 52), (196, 12), (196, 60)): tall_tree_at(g, x, G + 1, z, 14 + x % 5, AUTUMN)
    # the bed, and the fires the Sitters lit
    bed_plot(g, 158, G, 36, 'bellwether'); g.disc(178, G, 36, 22, LOAM)
    for i in range(8): a = i * math.pi / 4 + .4; x, z = round(178 + math.cos(a) * 25), round(36 + math.sin(a) * 25); g.cyl(x, G + 1, z, 1, 1, 'marl_brick'); g.set(x, G + 2, z, 'campfire[lit=true]')
    limb(g, [(196, G, 30), (199, G + 1, 36), (196, G, 42)], [1.5, 1.5, 1.5], OLD); g.mark('boss:bellwether', 132, G + 1, 36); g.mark('point:bellwether_at', 130, G + 1, 36); g.mark('rematch:bellwether', 40, G + 1, 40); g.mark('mob:root_boar', 80, G + 1, 40); g.mark('mob:echo_heron', 60, G + 1, 52); g.mark('point:furrow_fires', 152, G + 1, 40)


def lying(g, stage):
    G = FG
    for z in (28, 44): limb(g, [(172, G + 1, z), (166, G + 3, z), (164, G + 7, z)], [3, 2.6, 1.6], OLD); limb(g, [(172, G + 1, z), (182, G + 5, z), (190, G + 2, z)], [2.4, 2.6, 2.6], OLD); cloud(g, 180, G + 9, z, 4, 'moss_leaves', seed=z)
    if stage > 0:
        for i in range(4): rib(g, 187 + i * 4, G, 36, 10, 13, 1.1, OLD, a1=70)
        for i in range(4): cloud(g, 186 + i * 4, G + 13, 36 + (4 if i % 2 else -4), 3, 'moss_leaves', seed=i)


@build('bell_feet', **FURROW)
def bell_feet(g): lying(g, 0)


@build('bell_ears', **FURROW)
def bell_ears(g): lying(g, 1)


@build('bell_eyes', **FURROW)
def bell_eyes(g):
    lying(g, 1); g.sphere(202, FG + 3, 36, 5, OLD)
    for z in (34, 38): g.set(202, FG + 8, z, LAMP)
    for i in range(8): cloud(g, 172 + i * 4, FG + 8, 36 + (6 if i % 2 else -6), 3, mix(('rust_leaves', 1), ('moss_leaves', 1)), seed=i)


# --- memories: one colour each, high up, reached only through a bed ---------------------------------------------------
def hue(h): return f'{h}_memory', f'{h}_mark', f'{h}_light'


# Every memory is painted by whoever it belongs to: a dog's crayons, dabs of light, a woodblock print, a mosaic, oil and one lamp.
from grid import Mat, choose, value_noise


def painter(mats, f): return Mat(lambda g, x, y, z, r: choose(mats, f(x, y, z, r).astype(int).clip(0, len(mats) - 1), g, x, y, z, r), mats[0])


PAINTERS = {
    'kitchen': (painter(('crayon_yellow', 'crayon_paper', 'crayon_blue'), lambda x, y, z, r: np.where(y < 6, np.where((x + z * 2) % 7 < 1, 1, np.where(((x // 9) + (z // 9)) % 2, 2, 0)), np.where((x + z + y * 2) % 9 < 2, 1, np.where((x + z + y * 2) % 9 < 7, 2, 0)))), 'crayon_line'),
    'market': (painter(('dab_gold', 'dab_rose', 'dab_green', 'dab_sky'), lambda x, y, z, r: np.searchsorted((.5, .72, .86), r + value_noise(x + y, z - y, 9, 4) * .22)), painter(('dab_sky', 'dab_rose', 'dab_green'), lambda x, y, z, r: r * 3)),
    'cross': (painter(('print_white', 'print_blue', 'print_line'), lambda x, y, z, r: np.where((k := (z + 3.2 * np.sin(x / 6.5) + y * 1.4) % 9) < 1, 2, np.where(k < 4, 1, 0))), painter(('print_deep', 'print_line'), lambda x, y, z, r: (x + y * 2 + z) % 5 < 1)),
    'square': (painter(('mosaic_gold', 'mosaic_ruby', 'mosaic_night', 'mosaic_lead'), lambda x, y, z, r: np.where(((k := np.hypot(x - 38, z - 38) + y * .7) % 7 < 1) | (abs((np.arctan2(z - 38, x - 38) * 16 / np.pi) % 2 - 1) * k < 1.1), 3, np.where((k // 7 + (np.arctan2(z - 38, x - 38) * 8 / np.pi + 8) // 1) % 3 == 0, 0, np.where((k // 7) % 2 < 1, 1, np.where(r < .5, 2, 0))))), painter(('mosaic_gold', 'mosaic_lead'), lambda x, y, z, r: r < .12)),
    'holding': (painter(('oil_dark', 'oil_ember', 'oil_light'), lambda x, y, z, r: 2.55 - y / 32 + value_noise(x + y * 2.2, z - y * 1.6, 13, 8) * 1.1 + (r - .5) * .22), painter(('oil_dark', 'oil_ember', 'oil_light'), lambda x, y, z, r: 1.6 - y / 40 + value_noise(x - y * 1.7, z + y * 2, 8, 3) * 1.6)),
}


def paint(g, hue_, who): g.replace(f'{hue_}_memory', PAINTERS[who][0]); g.replace(f'{hue_}_mark', PAINTERS[who][1])


# From outside every memory is a picture: the scene is drawn first, then set into whatever it was painted on.
def nest(g, scene, size, base, x, y, z):
    """Puts a whole memory into a bigger grid, its cell (0, 0, 0) at x, y, z."""
    o = type(g)(size, base); scene(o); g.paste(o, x + base[0], y + base[1], z + base[2])


def rag(x, y, seed=0): return value_noise(x, y, 11, seed) * .6 + value_noise(x, y, 4, seed + 3) * .4


def canvas(g, x0, y0, x1, y1, z, m, ragged=16, t=1):
    """A painted sheet that stands behind a scene. Its edge frays into single strokes."""
    def test(X, Y, Z):
        e = np.minimum(np.minimum(X - x0, x1 - X) * .8, np.minimum(Y - y0, y1 - Y)); lane = (Y + X * .22 + 3 * np.sin(X / 17)) // 3
        return e / ragged + rag(X * .35 + lane * 37, lane * 53, 4) * .75 > .42
    g.where(x0, y0, z, x1, y1, z + t - 1, test, m)


def bone_frame(g, x0, y0, x1, y1, z, r=3):
    """Four long bones, tied at the corners. That is how the village hangs a picture."""
    M = OLD
    for a, b in (((x0 - 9, y0, z), (x1 + 9, y0, z)), ((x0 - 9, y1, z), (x1 + 9, y1, z)), ((x0, y0 - 9, z), (x0, y1 + 9, z)), ((x1, y0 - 9, z), (x1, y1 + 9, z))):
        limb(g, [a, tuple((p + q) / 2 for p, q in zip(a, b)), b], [r, r * .72, r], M); v = (0, 1) if a[1] == b[1] else (1, 0)
        for e in (a, b):
            for s in (-1, 1): g.sphere(e[0] + v[0] * s * r * .8, e[1] + v[1] * s * r * .8, z, r * 1.25, M)
    for x in (x0, x1):
        for y in (y0, y1):
            for d in (-1, 0, 1): g.where(x - r - 2, y - r - 2, z - r - 1, x + r + 2, y + r + 2, z + r + 1, lambda X, Y, Z: (abs((X - x) - (Y - y) - d * 3) < 1) & (np.maximum(np.minimum(np.hypot(X - x, Z - z), np.hypot(Y - y, Z - z)), 0) <= r + 1) & (np.minimum(np.hypot(X - x, Z - z), np.hypot(Y - y, Z - z)) > r - .4), 'brown_wool' if d else 'hay_block')


def drift(g, x0, y0, z0, x1, y1, z1, m, share=.012, cx=None, cz=None, reach=1.0):
    """Crumbs of paint that have come loose, fewer the further out."""
    cx, cz = (x0 + x1) / 2 if cx is None else cx, (z0 + z1) / 2 if cz is None else cz; k = g.a.copy()
    def test(X, Y, Z):
        d = np.hypot((X - cx) / (x1 - x0) * 2, (Z - cz) / (z1 - z0) * 2); h = np.sin(X // 2 * 12.9898 + Y // 2 * 78.233 + Z // 2 * 37.719) * 43758.5453 % 1
        return h < share * np.clip(1.6 * reach - d, 0, 1) * (d > .62)
    g.where(x0, y0, z0, x1, y1, z1, test, m); g.a = np.where(k > 0, k, g.a)


def bank(g, x0, x1, y, z, w, h, m, seed=0, gap=.1):
    """A long cloud under a far road, so that a giant has something to walk on. y is the road."""
    def test(X, Y, Z):
        n = value_noise(X, Z, 13, seed) * .5 + value_noise(X, Y * 2, 7, seed + 1) * .4; end = np.clip(np.minimum(X - x0, x1 - X) / 26, 0, 1); d = (y - 1 - Y) / h
        return (d >= 0) & (abs(Z - z) / w < np.sqrt(np.clip(1 - d, 0, 1)) * (.75 + n) * end) & (n > gap - 1 + (1 - end))
    k = g.a.copy(); g.where(x0, y - 1 - h, z - w * 1.6, x1, y - 1, z + w * 1.6, test, m); g.a = np.where(k > 0, k, g.a)


def mhouse(g, x0, y, z0, x1, z1, h, k, door='south'):
    """A remembered house: the shape, the warm windows, the open door. Nobody remembered the furniture."""
    S, M, L = hue(k); g.hollow(x0, y, z0, x1, y + h + 1, z1, S, floor=M); g.gable(x0, y + h + 2, z0, x1, z1, S, 'x' if x1 - x0 >= z1 - z0 else 'z', 1, 1, wall=S); cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    for X in (x0, x1):
        for Z in (z0, z1): g.box(X, y, Z, X, y + h + 1, Z, M)
    for f, (X, Z) in dict(south=(cx, z1), north=(cx, z0), east=(x1, cz), west=(x0, cz)).items():
        if f == door: g.box(X, y + 1, Z, X, y + 2, Z, 'air'); continue
        for t in (-2, 2): g.box(X + (t if f in ('south', 'north') else 0), y + 2, Z + (t if f in ('east', 'west') else 0), X + (t if f in ('south', 'north') else 0), y + 3, Z + (t if f in ('east', 'west') else 0), L)
    g.set(cx, y + h, cz, L); g.set(cx + 1, y + 1, cz, S)


def tiny_giant(g, x, y, z, k):
    """A giant a long way off, with a town on his back. y is the road under his feet."""
    S, M, L = hue(k); g.box(x - 2, y + 1, z, x - 1, y + 5, z + 1, M); g.box(x + 1, y + 1, z, x + 2, y + 5, z + 1, M); g.box(x - 2, y + 6, z - 1, x + 2, y + 9, z + 1, M); g.box(x + 3, y + 8, z, x + 4, y + 10, z + 1, M)
    for i in (-2, 0, 2): g.set(x + i, y + 10, z, S); g.set(x + i, y + 11, z, L)


def far_road(g, y, z, k, name, giant=None):
    S, M, L = hue(k); n = g.size[0] - 1; g.box(0, y, z, n, y, z + 1, M)
    for x in range(2, n, 5): g.set(x, y + 1, z, L)
    g.mark(f'point:{name}a', 2, y + 1, z); g.mark(f'point:{name}b', 2 + (n - 3) // 5 * 5, y + 1, z)
    if giant: tiny_giant(g, giant, y, z, k); g.mark(f'point:{name}g', giant, y + 6, z)


def trail(g, name, pts):
    for i, p in enumerate(pts): g.mark(f'point:{name}{i}', *p)


def way_out(g, x, y, z, k):
    S, M, L = hue(k); g.set(x, y, z, 'way_out'); g.set(x, y + 1, z, f'{S}_slab[type=bottom]')


def kitchen_(g):
    """Medlar's kitchen, forty-one years ago, from the height of a small dog."""
    S, M, L = hue('amber'); F = 2; g.hollow(1, F, 1, 58, 40, 58, S, floor=S, t=1); g.where(2, F, 2, 57, F, 57, lambda X, Y, Z: (X % 9 == 0), M); g.box(2, 40, 2, 57, 40, 57, M)
    g.box(2, F + 1, 2, 57, F + 3, 2, M); g.box(2, F + 1, 57, 57, F + 3, 57, M); g.box(2, F + 1, 2, 2, F + 3, 57, M)
    for x in (18, 40):
        for z in (22, 36): g.box(x, F + 1, z, x + 2, F + 20, z + 2, M)
    g.box(14, F + 21, 18, 46, F + 22, 42, S); g.box(14, F + 21, 18, 46, F + 21, 42, M)
    for x in (26, 34): g.cyl(x, F + 23, 28, 2, 5, S, t=1); g.box(x - 4 if x < 30 else x - 4, F + 24, 28, x - 3, F + 26, 28, M)
    # her chair and her shoes, his boots across the table: mud on the left one
    for x in (6, 14):
        for z in (24, 34): g.box(x, F + 1, z, x + 1, F + 11, z + 1, M)
    g.box(5, F + 12, 23, 16, F + 13, 36, S); g.box(5, F + 14, 23, 6, F + 30, 36, S)
    for z in (27, 32): g.sphere(11, F + 2, z, 2.6, M, squash=.7); g.box(8, F + 1, z - 1, 10, F + 3, z + 1, M)
    for i, z in enumerate((26, 33)): g.box(48, F + 1, z, 52, F + 11, z + 3, S); g.box(43, F + 1, z, 48, F + 4, z + 3, S); g.box(43, F + 1, z, 52, F + 1, z + 3, M); i or g.fill([(43 + a, F + 1 + b, z + 3) for a in range(9) for b in range(4) if (a * 3 + b) % 4 < 2], M)
    # the fire, the bowl, the paw prints, a mouse hole
    g.box(24, F + 1, 2, 36, F + 14, 5, M); g.box(27, F + 1, 4, 33, F + 8, 6, 'air'); g.box(28, F + 1, 4, 32, F + 2, 4, L); g.cyl(46, F + 1, 50, 4, 2, M, t=1); g.cyl(46, F + 1, 50, 3, 1, S)
    for i in range(40): a = i * math.pi / 20; r = 24 + (i % 2) * .8; g.set(30 + math.cos(a) * r * .95, F, 30 + math.sin(a) * r * .82, M)
    g.box(56, F + 1, 12, 58, F + 2, 13, 'air'); g.box(56, F + 1, 11, 57, F + 2, 14, 'air'); g.mark('item:small_row', 57, F + 1, 12)
    way_out(g, 8, F + 1, 52, 'amber'); g.disc(12, F, 52, 5, M); g.cyl(12, F + 1, 52, 5, 1, f'{S}_slab[type=bottom]', t=1); g.box(15, F + 1, 50, 18, F + 1, 54, 'air')
    for x, z in ((8, 8), (50, 8), (50, 54)): g.set(x, F + 30, z, L); g.box(x, F + 31, z, x, 39, z, M)
    g.mark('spawn', 16, F + 1, 52); g.mark('point:kitchen_in', 16, F + 1, 52); trail(g, 'kitchen_a', [(16, F + 1, 52), (12, F + 1, 38), (12, F + 1, 20), (30, F + 1, 12), (46, F + 1, 24), (42, F + 1, 38), (40, F + 1, 50)]); trail(g, 'kitchen_feet', [(11, F + 3, 29), (46, F + 3, 29), (30, F + 1, 11)])
    [g.light(x, y, z, 13) for x in (10, 30, 50) for z in (10, 30, 50) for y in (F + 12, F + 30)]
    paint(g, 'amber', 'kitchen')


@build('mem_kitchen', size=(124, 96, 116), base=(62, 18, 58))
def mem_kitchen(g):
    """From outside: a drawing of a house on a page torn out of an exercise book."""
    Y, B_, P_, K = 'crayon_yellow', 'crayon_blue', 'crayon_paper', 'crayon_line'; ox, oy, oz = 32, 16, 28; X0, X1, Z0, Z1, T = ox + 1, ox + 58, oz + 1, oz + 58, oy + 41
    # the page, ruled, torn along one side, one corner curling up
    page = lambda X, Z: 11 + np.clip(X - Z - 58, 0, 99) ** 2 / 46 + np.clip(Z - X - 74, 0, 99) ** 2 / 90; A, C = np.meshgrid(np.arange(124.), np.arange(116.), indexing='ij'); edge = np.minimum(np.minimum(A - 1, 122 - A), np.minimum((C - 1) * 1.0, (114 - C) * .8)); k = edge > 2.2 + 2.2 * rag(A, C, 7) + np.where(C > 100, 3 * (A // 3 % 2), 0)
    A, C = A[k], C[k]; H = np.floor(page(A, C)).astype(int)
    for d in (0, 1): g.put(A, H - d, C, P_ if d == 0 else Mat(lambda q, x, y, z, r: choose((P_, B_, Y), np.where(x == 12, 2, np.where(z % 7 == 0, 1, 0)), q, x, y, z, r), P_))
    on = lambda pts, m, r=.6: [g.sphere(x, round(float(page(np.float64(x), np.float64(z)))), z, r, m) for (xa, za), (xb, zb) in zip(pts, pts[1:]) for t in np.linspace(0, 1, int(max(abs(xb - xa), abs(zb - za)) * 1.5) + 2) for x, z in ((round(xa + (xb - xa) * t), round(za + (zb - za) * t)),)]
    # a sun in the corner, grass, a woman, a small dog, and the way they went
    sx, sz = 15, 16; g.where(3, 9, 3, 30, 13, 30, lambda X, Y_, Z: (np.hypot(X - sx, Z - sz) < 7.5) & (Y_ == 11) & ((X + Z) % 5 > 0), Y); [on([(sx + math.cos(a) * 10, sz + math.sin(a) * 10), (sx + math.cos(a) * 15, sz + math.sin(a) * 15)], Y) for a in np.arange(0, 6.2, .7)]
    for x in range(6, 118, 5): on([(x, 98), (x + 1, 92 - x * 7 % 5), (x + 3, 97)], Y if x % 2 else B_)
    on([(18, 84), (18, 68)], K); on([(18, 78), (11, 72)], K); on([(18, 78), (26, 73)], K); on([(18, 84), (13, 91)], K); on([(18, 84), (24, 91)], K); on([(18 + math.cos(a) * 5, 62 + math.sin(a) * 5) for a in np.arange(0, 6.6, .5)], K); on([(12, 60), (10, 68)], Y, 1); on([(24, 60), (27, 68)], Y, 1)
    on([(98, 84), (110, 84), (112, 78), (116, 80)], B_, 1); [on([(x, 84), (x, 90)], B_) for x in (99, 103, 108)]; on([(98, 84), (94, 79)], B_)
    for i in range(9): x, z = 28 + i * 8, 103 + i % 2 * 3; g.sphere(x, 11, z, 1.4, K, squash=.4); [g.set(x + 2, 11, z + a, K) for a in (-2, 0, 2)]
    nest(g, kitchen_, (60, 44, 60), (30, 2, 30), ox, oy, oz); g.where(ox - 3, 9, oz - 3, ox + 62, oy + 1, oz + 62, lambda X, Y_, Z: (Y_ > 11) & ((X * 3 + Z * 5 + Y_) % 11 < 9), P_)
    # roof, chimney, a scribble of smoke
    for i in range(34): h = T + 1 + round(i * .92); g.box(X0 - 4, h, Z0 - 4 + i, X1 + 4, h + 1, Z0 - 4 + i, Mat(lambda q, x, y, z, r: choose((B_, P_, K), np.where(x < X0 - 2 + z % 3, 2, np.where((x + z * 2) % 11 < 2, 1, 0)), q, x, y, z, r), B_)); g.box(X0 - 4, h, Z1 + 4 - i, X1 + 4, h + 1, Z1 + 4 - i, Mat(lambda q, x, y, z, r: choose((B_, P_, K), np.where(x > X1 + 1 - z % 3, 2, np.where((x + z * 2) % 11 < 2, 1, 0)), q, x, y, z, r), B_))
    for X in (X0 + 1, X1 - 1): g.where(X, T, Z0, X, T + 32, Z1, lambda X_, Y_, Z: (Y_ - T) < 31 - abs(Z - (Z0 + Z1) / 2) * .95, Mat(lambda q, x, y, z, r: choose((P_, Y), np.where((y + z) % 5 < 3, 1, 0), q, x, y, z, r), P_)); g.sphere(X, T + 13, (Z0 + Z1) // 2, 5, B_); g.sphere(X, T + 13, (Z0 + Z1) // 2, 3, Y)
    g.box(X1 - 14, T + 12, Z0 + 10, X1 - 8, T + 32, Z0 + 16, Y); g.walls(X1 - 15, T + 31, Z0 + 9, X1 - 7, T + 32, Z0 + 17, K)
    for i in range(90): t = i / 90; g.sphere(X1 - 11 - t * 40 + math.sin(t * 22) * (2 + t * 5), T + 33 + t * 1.5 + abs(math.cos(t * 22)) * 3, Z0 + 13 + math.cos(t * 22) * (2 + t * 5), .8, K)
    # windows and a door, drawn from memory, and outlines that run past every corner
    for z, s in ((Z0 - 1, -1), (Z1 + 1, 1)):
        for x in (X0 + 9, X1 - 19): g.box(x, oy + 18, z, x + 11, oy + 30, z, Y); [g.box(x - 1, y, z, x + 12, y, z, K) for y in (oy + 18, oy + 24, oy + 30)]; [g.box(a, oy + 17, z, a, oy + 31, z, K) for a in (x, x + 5, x + 11)]
    g.box(X0 + 23, oy + 3, Z1 + 1, X0 + 33, oy + 22, Z1 + 1, B_); [g.box(x, oy + 3, Z1 + 1, x, oy + 22, Z1 + 1, K) for x in (X0 + 22, X0 + 34)]; g.box(X0 + 22, oy + 23, Z1 + 1, X0 + 34, oy + 23, Z1 + 1, K); g.sphere(X0 + 31, oy + 12, Z1 + 1, 1.3, Y)
    for x in (X0 - 1, X1 + 1):
        for z in (Z0 - 1, Z1 + 1): g.line((x + (x > 60) - .5, 12, z), (x - (x > 60) * 2 + 1, T + 7, z + 1), K, .9)
    for z in (Z0 - 1, Z1 + 1): g.line((X0 - 9, oy + 3, z), (X1 + 7, oy + 1, z), K, .8); g.line((X0 - 7, T, z), (X1 + 10, T + 1, z), K, .8)
    for x in (X0 - 1, X1 + 1): g.line((x, oy + 2, Z0 - 8), (x, oy + 3, Z1 + 8), K, .8); g.line((x, T + 1, Z0 - 6), (x, T, Z1 + 9), K, .8)
    drift(g, 0, 2, 0, 123, 60, 115, mix((Y, 2), (B_, 2), (P_, 3)), .002, reach=.9)


def market_(g):
    """A market day on Winnow's back, while he walks."""
    S, M, L = hue('amber'); F = 26; E = lambda X, Z: ((X - 60) / 52) ** 2 + ((Z - 54) / 34) ** 2
    g.where(6, 4, 18, 114, F, 90, lambda X, Y, Z: E(X, Z) < np.clip((Y - 2) / (F - 4), 0, 1) ** .6, M); g.where(6, F, 18, 114, F, 90, lambda X, Y, Z: E(X, Z) < .97, S); g.where(6, F, 18, 114, F, 90, lambda X, Y, Z: (E(X, Z) < .97) & (((X // 3 + Z // 3) % 2) == 0), M)
    g.where(6, F + 1, 18, 114, F + 1, 90, lambda X, Y, Z: abs(E(X, Z) - .95) < .035, f'{S}_wall')
    limb(g, [(108, F - 6, 54), (118, F + 2, 54), (124, F + 8, 54)], [8, 6, 7], M); g.sphere(125, F + 10, 54, 6.5, M); g.set(130, F + 11, 50, L); g.set(130, F + 11, 58, L)
    for s in (-1, 1): limb(g, [(96, F - 8, 54 + s * 22), (92, F - 20, 54 + s * 26)], [6, 5], M)
    for x0, z0, x1, z1, h, d in ((30, 27, 39, 34, 5, 'south'), (43, 24, 52, 32, 8, 'south'), (56, 23, 66, 31, 5, 'south'), (70, 24, 78, 32, 9, 'south'), (82, 28, 91, 36, 5, 'south'), (34, 76, 43, 83, 6, 'north'), (48, 78, 58, 85, 9, 'north'), (63, 78, 73, 85, 5, 'north'), (78, 75, 87, 82, 7, 'north')): mhouse(g, x0, F, z0, x1, z1, h, 'amber', d)
    # the bell, the pump, the dancing, the stalls
    g.box(95, F + 1, 50, 99, F + 20, 54, S); g.box(96, F + 1, 51, 98, F + 19, 53, 'air'); g.box(95, F + 15, 50, 99, F + 18, 54, 'air'); [g.box(x, F + 15, z, x, F + 18, z, M) for x in (95, 99) for z in (50, 54)]; g.pyramid(97, F + 21, 52, 3, 4, S); g.set(97, F + 17, 52, L); g.box(97, F + 1, 54, 97, F + 2, 54, 'air')
    g.fountain(62, F + 1, 54, 3, S, lamp=L); g.disc(50, F, 60, 6, S); g.ring(50, F, 60, 6, M)
    for i in range(8): a = i * math.pi / 4; X, Z = round(50 + math.cos(a) * 7), round(60 + math.sin(a) * 7); i % 2 or (g.box(X, F + 1, Z, X, F + 4, Z, f'{S}_wall'), g.set(X, F + 5, Z, L))
    for i, (x, z, d) in enumerate(((44, 42, 'south'), (54, 40, 'south'), (66, 40, 'south'), (78, 44, 'south'), (74, 68, 'north'), (62, 70, 'north'), (84, 60, 'north'))):
        g.market_stall(x, F + 1, z, d, (S, M), S, (f'{S}_slab[type=bottom]', L, f'{S}_wall'))
    for n in ('chain', 'spruce_fence', 'barrel[facing=up]', 'potted_cornflower', 'lantern[hanging=true]', 'barrel[facing=south]', 'barrel[facing=east]', 'composter', 'spruce_slab[type=top]'): g.replace(n, {'lantern[hanging=true]': L}.get(n, f'{S}_wall' if n in ('spruce_fence', 'chain', 'potted_cornflower') else S))
    # one place everybody walks round
    g.disc(24, F, 54, 6, S); g.mark('boss:unnamed', 18, F + 1, 54); g.mark('rematch:unnamed', 24, F + 1, 62)
    far_road(g, 40, 4, 'amber', 'market_far0', 50); far_road(g, 14, 96, 'amber', 'market_far1', 90); far_road(g, 58, 10, 'amber', 'market_far2')
    # a neighbour, near enough to shout across
    limb(g, [(20, 8, 8), (56, 10, 8), (70, 18, 8)], [6, 7, 4], M); g.box(18, 16, 4, 58, 17, 12, S); [mhouse(g, x, 17, 5, x + 7, 11, 3, 'amber', 'south') for x in (20, 32, 44)]
    way_out(g, 90, F + 1, 66, 'amber'); g.mark('spawn', 86, F + 1, 64); g.mark('point:market_in', 86, F + 1, 64)
    trail(g, 'market_a', [(84, F + 1, 62), (76, F + 1, 54), (66, F + 1, 47), (54, F + 1, 48), (46, F + 1, 54), (52, F + 1, 66), (66, F + 1, 62), (80, F + 1, 55)])
    trail(g, 'market_w0_', [(88, F + 1, 50), (70, F + 1, 47), (56, F + 1, 48), (40, F + 1, 54), (36, F + 1, 66)]); trail(g, 'market_w1_', [(36, F + 1, 46), (52, F + 1, 52), (57, F + 1, 60), (70, F + 1, 62), (88, F + 1, 58)]); trail(g, 'market_w2_', [(50, F + 1, 72), (60, F + 1, 64), (70, F + 1, 56), (72, F + 1, 48), (84, F + 1, 50)]); trail(g, 'market_d', [(47, F + 1, 60), (50, F + 1, 57), (53, F + 1, 60), (50, F + 1, 63)])
    trail(g, 'market_feet', [(70, F + 1, 50), (54, F + 1, 45), (50, F + 1, 60)]); trail(g, 'market_ears', [(62, F + 3, 54), (97, F + 15, 52), (74, F + 3, 33)]); trail(g, 'market_eyes', [(44, 26 + 18, 12), (50, 42, 6), (54, F + 2, 43)])
    g.mark('point:market_doorknob', 74, F + 1, 35); g.mark('point:market_childs_shoe', 54, F + 1, 44); g.mark('point:market_little_bell', 92, F + 1, 54); g.mark('npc:linnet', 65, F + 1, 45); g.mark('npc:ash', 47, F + 1, 64); g.mark('point:market_folk0', 65, F + 1, 45); g.mark('point:market_folk1', 47, F + 1, 64); g.mark('item:small_row', 35, F + 1, 31); g.mark('item:snowdrop_ribbon', 38, F + 1, 80); g.mark('point:market_ribbon', 38, F + 1, 79)
    paint(g, 'amber', 'market')


@build('mem_market', size=(180, 112, 150), base=(90, 22, 78))
def mem_market(g):
    """From outside: dabs of a morning that hang in the air, thinner and thinner, in a frame of bone."""
    ox, oy, oz = 24, 20, 28; W = ('dab_gold', 'dab_rose', 'dab_green', 'dab_sky')
    sky = Mat(lambda q, x, y, z, r: choose(W, np.where(np.hypot(x - 128, (y - 58) * 1.1) < 15 + r * 4, 0, np.where(r < .12, 1, np.select([(k := y + value_noise(x, y, 15, 6) * 12 + r * 12) < 30, k < 56, k < 74], [2, 0, 1], 3))), q, x, y, z, r), 'dab_sky')
    canvas(g, 8, 10, 172, 102, 6, sky, 20, 2); bone_frame(g, 11, 11, 168, 101, 6)
    for y, z, a, b in ((oy + 40, oz + 4, 10, 170), (oy + 14, oz + 96, 6, 166), (oy + 58, oz + 10, 30, 174)): bank(g, a, b, y, z, 7, 9, mix(('dab_sky', 4), ('dab_rose', 2), ('dab_gold', 1)), seed=y)
    # a pond with nobody in it, far below
    g.where(4, 0, 8, 175, 7, 140, lambda X, Y, Z: (Y == 4 + np.round(value_noise(X, Z, 20, 2) * 2)) & (np.hypot((X - 86) / 86, (Z - 74) / 66) + rag(X, Z, 9) * .5 < .8) & ((X * 5 + Z * 3) % 7 < 6), Mat(lambda q, x, y, z, r: choose(('dab_sky', 'dab_green', 'dab_rose', 'dab_gold'), np.where((n := value_noise(x, z, 9, 12)) > .35, np.where(r < .12, 2, 1), np.where(r < .1, 3, 0)), q, x, y, z, r), 'dab_sky'))
    nest(g, market_, (132, 66, 100), (66, 2, 50), ox, oy, oz); drift(g, 0, 8, 6, 179, 90, 140, mix(('dab_gold', 3), ('dab_rose', 2), ('dab_sky', 2), ('dab_green', 1)), .0016)


def crossroads_(g):
    """The last evening. Two roads in the sky, a white frame alone on one of them."""
    S, M, L = hue('slate'); F = 24
    for x0, z0, x1, z1 in ((0, 58, 135, 70), (62, 0, 74, 127)): g.box(x0, F - 2, z0, x1, F, z1, M); g.box(x0, F, z0, x1, F, z1, S)
    g.cyl(68, F - 3, 64, 21, 4, M); g.disc(68, F, 64, 20, S); g.ring(68, F, 64, 14, M); g.where(0, F + 1, 0, 135, F + 1, 127, lambda X, Y, Z: (((Z == 58) | (Z == 70)) & (abs(X - 68) > 20) | ((X == 62) | (X == 74)) & (abs(Z - 64) > 20)) & ((X + Z) % 3 == 0), f'{S}_wall')
    for i in range(12): a = i * math.pi / 6 + .26; X, Z = round(68 + math.cos(a) * 18), round(64 + math.sin(a) * 18); g.box(X, F + 1, Z, X, F + 4, Z, f'{S}_wall'); g.set(X, F + 5, Z, L)
    # the frame: too small for what goes in
    g.box(64, F + 1, 18, 72, F + 11, 19, 'white_door'); g.box(65, F + 1, 18, 71, F + 10, 19, 'air'); g.box(65, F + 1, 18, 71, F + 10, 18, L); g.mark('point:cross_leaf0', 65, F + 1, 19); g.mark('point:cross_leaf1', 71, F + 10, 19); g.mark('point:cross_door', 68, F + 1, 21)
    # Bellwether, in front as always: you stand on his shoulder
    limb(g, [(100, 2, 100), (102, 18, 96), (100, 30, 94)], [8, 10, 9], M); g.cyl(98, 36, 92, 9, 3, M); g.disc(98, 38, 92, 9, S); limb(g, [(108, 38, 98), (112, 46, 98)], [5, 4], M); g.sphere(112, 50, 98, 7, M); g.set(105, 51, 95, L); g.set(106, 51, 101, L)
    g.stairs(82, F + 1, 88, 14, S, 'east', 5); g.box(78, F - 1, 82, 83, F, 92, S); g.path([(72, F, 80), (80, F, 87)], S, 7); g.box(96, 39, 86, 96, 39, 98, 'air')
    for x, z in ((104, 84), (92, 100)): g.set(x, 39, z, f'{S}_wall'); g.set(x, 40, z, L)
    for x0, z0, x1, z1, d in ((84, 48, 92, 55, 'west'), (44, 72, 52, 79, 'east'), (86, 72, 94, 79, 'west')): g.box(x0 - 1, F - 2, z0 - 1, x1 + 1, F, z1 + 1, M); mhouse(g, x0, F, z0, x1, z1, 5, 'slate', d)
    far_road(g, 44, 6, 'slate', 'cross_far0', 30); far_road(g, 12, 122, 'slate', 'cross_far1', 40); far_road(g, 50, 112, 'slate', 'cross_far2', 24)
    way_out(g, 104, 39, 90, 'slate'); g.mark('spawn', 98, 39, 92); g.mark('point:cross_in', 98, 39, 92); trail(g, 'cross_a', [(96, 39, 91), (88, 32, 88), (78, F + 1, 82), (68, F + 1, 66), (68, F + 1, 50), (68, F + 1, 34), (68, F + 1, 28)]); trail(g, 'cross_t', [(68, F + 1, 124), (68, F + 1, 20)])
    trail(g, 'cross_w0_', [(66, F + 1, 22), (66, F + 1, 44), (58, F + 1, 60), (30, F + 1, 62), (4, F + 1, 64)]); trail(g, 'cross_w1_', [(70, F + 1, 22), (70, F + 1, 46), (78, F + 1, 62), (110, F + 1, 64), (132, F + 1, 66)]); trail(g, 'cross_w2_', [(67, F + 1, 22), (64, F + 1, 50), (66, F + 1, 80), (68, F + 1, 122)])
    trail(g, 'cross_feet', [(68, F + 1, 60), (74, F + 1, 40), (66, F + 1, 24)]); trail(g, 'cross_ears', [(68, F + 2, 24), (72, F + 2, 30), (60, F + 2, 66)]); trail(g, 'cross_eyes', [(68, F + 6, 19), (71, F + 3, 21), (30, 50, 8)])
    g.mark('point:cross_doorknob', 68, F + 1, 27); g.mark('point:cross_childs_shoe', 66, F + 1, 46); g.mark('point:cross_little_bell', 60, F + 1, 72); g.mark('item:small_row', 48, F + 1, 75)
    paint(g, 'slate', 'cross')


def great_wave(g, x, z0, z1, y, R, face, seed=0):
    """A printed wave: a back that climbs, a lip that hangs over, foam like fingers. It breaks towards face (1 or -1) along x."""
    mid, half = (z0 + z1) / 2, (z1 - z0) / 2 + 1; D, B_, W, K = 'print_deep', 'print_blue', 'print_white', 'print_line'
    def parts(X, Y, Z):
        k = np.sqrt(np.clip(1 - ((Z - mid) / half) ** 2, .02, 1)) * (.86 + .14 * np.sin(Z / 5 + seed)); u = (X - x) * face / (R * k); v = (Y - y) / (R * k); hole = np.hypot(u - .78, v - .52); ball = np.hypot(u - .42, v - .72)
        body = ((v < 1.18 * np.exp(-((u + .02) / .62) ** 2)) & (u < .5)) | (ball < .58); return u, v, hole, body & (hole > .47) & (np.hypot((X - 98) / 95, (Z - 94) / 83) + rag(X, Z, 3) * .16 + np.clip(9 - Y, 0, 9) * .03 < .98), ball
    def wave(X, Y, Z): return parts(X, Y, Z)[3]
    def ink(q, a, b, c, r):
        u, v, hole, _, ball = parts(a, b, c); s = (hole * 9 + np.sin(c / 7) * .5) % 2; foam = (ball > .5) & (v > .95) & (u > .1) | (u > .82) & (v > .55)
        return choose((D, B_, W, K), np.where(foam, np.where(r < .05, 1, 2), np.where(s < .35, 2, np.where(s < 1.15, 1, np.where(s > 1.8, 3, 0)))), q, a, b, c, r)
    g.where(x - R * 2.4, y - R, z0, x + R * 2.4, y + R * 1.6, z1, wave, Mat(ink, D))
    for i in range(int(half * 1.5)):
        Z = z0 + 2 + (i * 7 + seed * 3) % max(1, int(z1 - z0) - 3); k = math.sqrt(max(.02, 1 - ((Z - mid) / half) ** 2)); t = i % 3 * .16
        if k > .4: a = (x + face * R * k * (.98 + t * .3), y + R * k * (.86 - t), Z); g.line(a, (a[0] + face * R * .16, a[1] - R * (.12 + i % 4 * .04), Z + i % 3 - 1), W, .8); i % 2 or g.sphere(a[0] + face * (3 + i % 5), a[1] + 2 + i % 4, Z, .7, W)


def mist(g, x, y, z, l, w):
    """Flat printed cloud: a bar with round ends."""
    k = g.a.copy(); f = lambda e: lambda X, Y, Z: np.hypot(np.clip(abs(X - x) - l / 2, 0, None), (Z - z) / 1.0) < w - e
    g.where(x - l, y, z - w, x + l, y + 1, z + w, f(0), 'print_blue'); g.where(x - l, y, z - w, x + l, y + 1, z + w, f(1.2), 'print_white'); g.a = np.where(k > 0, k, g.a)


@build('mem_crossroads', size=(196, 116, 180), base=(98, 30, 92))
def mem_crossroads(g):
    """From outside: a woodblock print. The sea comes up to the two roads, and the sun goes down behind the door."""
    ox, oy, oz = 30, 28, 28; D, B_, W, K = 'print_deep', 'print_blue', 'print_white', 'print_line'
    # the sun, with bars of cloud across it
    g.where(60, 44, 5, 136, 114, 7, lambda X, Y, Z: (np.hypot(X - 98, Y - 78) < 33) & ~((Y < 72) & (((Y - 46) % 7) < (72 - Y) / 6)), mix(('mosaic_ruby', 9), ('mosaic_gold', 1))); canvas(g, 8, 26, 188, 112, 2, Mat(lambda q, x, y, z, r: choose((W, B_, D), np.where(y + 3 * np.sin(x / 19) > 101, 2, np.where(y + 3 * np.sin(x / 19) > 93 - r * 5, 1, 0)), q, x, y, z, r), W), 14, 2)
    for a, b in ((5, 114), (5, 26)): limb(g, [(4, b, 3), (98, b, 3), (192, b, 3)], [2.6, 2.2, 2.6], 'ribwood_log'); [g.sphere(x, b, 3, 3.6, 'mosaic_gold') for x in (3, 193)]
    # the sea in between
    swell = lambda X, Z: 11 + 4 * np.sin((X + Z * .45) / 10) + 3 * np.sin((Z - X * .3) / 13) + 5 * np.clip(np.hypot((X - 98) / 98, (Z - 92) / 88) - .55, 0, 1)
    g.where(2, 0, 10, 193, 24, 178, lambda X, Y, Z: (Y <= swell(X, Z)) & (Y > swell(X, Z) - 3 - 7 * np.clip(1 - np.hypot((X - 98) / 96, (Z - 94) / 84), 0, 1)) & (np.hypot((X - 98) / 96, (Z - 94) / 84) + rag(X, Z, 3) * .22 < .95), Mat(lambda q, x, y, z, r: choose((D, B_, W, K), np.where((d := swell(x, z) - y) < 1, np.where((c := (np.sin((x + z * .45) / 10) * 4 + z / 9 + 40) % 3) < .5, 2, np.where(c < 1.7, 1, 0)), np.where((y % 4) == 0, 3, 0)), q, x, y, z, r), D))
    great_wave(g, 46, 20, 82, 12, 44, 1, 1); great_wave(g, 160, 26, 78, 12, 34, -1, 2); great_wave(g, 40, 118, 168, 10, 34, 1, 4); great_wave(g, 166, 122, 172, 10, 27, -1, 5)
    for x, y, z, l, w in ((30, 74, 60, 34, 6), (168, 84, 70, 40, 6), (22, 62, 150, 26, 5), (176, 60, 140, 24, 5), (120, 92, 30, 46, 5), (60, 98, 36, 30, 4), (98, 20, 172, 50, 5)): mist(g, x, y, z, l, w); mist(g, x + 9, y + 2, z + 3, l * .6, w * .7)
    # the far roads stand in the water on long legs
    for y, z in ((oy + 44, oz + 6), (oy + 12, oz + 122), (oy + 50, oz + 112)):
        for i, x in enumerate(range(ox + 4, ox + 134, 14)): g.where(x - 1, 8, z - 1, x + 2, y, z + 2, lambda X, Y, Z: (abs(X - x - .5) < 1 + (Y - y + 6).clip(0, 6) * .3), K); g.box(x - 1, y - 1, z, x + 14, y - 1, z + 1, K)
        for s, e in ((-1, ox), (1, ox + 135)): [g.box(e + s * (3 + i * 5), y - i % 2, z, e + s * (3 + i * 5 + 2 - i // 2), y - i % 2, z + 1, K) for i in range(4)]
    nest(g, crossroads_, (136, 60, 128), (68, 2, 64), ox, oy, oz)
    g.where(ox + 88, 6, oz + 88, ox + 112, oy + 4, oz + 112, lambda X, Y, Z: np.hypot(X - ox - 100, Z - oz - 100) < 8 + np.sin(Y / 3), D)


def square_(g):
    """The town square on Marl's back. The road ahead has broken; it has been started ninety times."""
    S, M, L = hue('rust'); F = 6; D = lambda X, Z: np.hypot(X - 38, Z - 38); g.where(0, 0, 0, 75, F, 75, lambda X, Y, Z: D(X, Z) < 30 + Y * 1.2, M); g.disc(38, F, 38, 35, S); g.ring(38, F, 38, 24, M); g.ring(38, F, 38, 12, M)
    for i in range(5): z = 22 + i * 8; g.box(15, F, z, 61, F, z, M); trail(g, f'square_l{i}_', [(16, F + 1, z), (60, F + 1, z)])
    for i in range(10):
        a = (i + .5) * math.pi / 5; x, z = 38 + math.cos(a) * 30, 38 + math.sin(a) * 30
        if x > 62: continue
        x, z = round(x), round(z); mhouse(g, x - 4, F, z - 4, x + 4, z + 4, 5 + i % 3 * 2, 'rust', 'west' if x > 48 else 'east' if x < 28 else 'south' if z < 38 else 'north')
    for i in range(12): a = i * math.pi / 6; X, Z = round(38 + math.cos(a) * 25), round(38 + math.sin(a) * 25); g.free(X, F + 1, Z) and (g.box(X, F + 1, Z, X, F + 4, Z, f'{S}_wall'), g.set(X, F + 5, Z, L)); g.mark(f'point:square_r{i}', round(38 + math.cos(a) * 21), F + 1, round(38 + math.sin(a) * 21))
    g.where(64, 0, 28, 75, F + 4, 48, lambda X, Y, Z: X + (Z * 7 + Y * 3) % 5 > 70, 'air'); g.box(66, F + 1, 30, 66, F + 1, 46, f'{S}_wall')
    way_out(g, 38, F + 1, 66, 'rust'); g.mark('spawn', 38, F + 1, 58); g.mark('point:square_in', 38, F + 1, 58); g.mark('point:square_mid', 38, F + 1, 38); g.mark('boss:anniversary', 38, F + 1, 30); g.mark('rematch:anniversary', 20, F + 1, 50)
    paint(g, 'rust', 'square')
    drift(g, 0, 0, 0, 75, 18, 75, mix(('mosaic_gold', 4), ('mosaic_ruby', 2), ('mosaic_night', 2)), .012, reach=.95)


@build('mem_square', size=(76, 48, 76), base=(38, 0, 38))
def mem_square(g):
    # Blocks within two of the base would grow down to the treetops as a foundation.
    nest(g, square_, (76, 44, 76), (38, 6, 38), 0, 4, 0); rails(g, floors='', m=f"{hue('rust')[0]}_wall")


def holding_(g):
    """The holding. He has one end of the road in each hand."""
    S, M, L = hue('rust'); R = 76
    # the wet meadow, with one heel in it
    g.where(52, 0, 4, 148, 4, 96, lambda X, Y, Z: np.hypot((X - 100) / 47, (Z - 48) / 45) < .72 + Y * .07, M); g.where(52, 4, 4, 148, 4, 96, lambda X, Y, Z: np.hypot((X - 100) / 47, (Z - 48) / 45) < .98, S); g.where(104, 3, 40, 134, 4, 60, lambda X, Y, Z: ((X - 119) / 13) ** 2 + ((Z - 50) / (6.5 - (X - 119) * .16)) ** 2 < 1, 'water')
    # Marl: heels, knees, hips, ribs, both arms up
    limb(g, [(84, 5, 50), (85, 18, 50), (91, 32, 49)], [6, 6, 7.5], M); limb(g, [(117, 3, 50), (114, 17, 50), (108, 32, 49)], [6, 6, 7.5], M); g.box(78, 5, 50, 90, 7, 61, M); g.sphere(100, 34, 48, 11, M, squash=.6)
    limb(g, [(100, 34, 48), (100, 46, 48), (100, 53, 48)], [10, 12, 11], M); limb(g, [(84, 55, 48), (116, 55, 48)], [5.5, 5.5], M)
    for y in (40, 44, 48): g.ring(100, y, 48, 12.6, S)
    for s in (-1, 1):
        limb(g, [(100 + s * 17, 55, 48), (100 + s * 29, 66, 48), (100 + s * 37, 73, 48)], [5, 4.2, 4.6], M); g.sphere(100 + s * 38, 73, 48, 5.4, M, squash=.5)
        for i in range(4):
            for f in (-1, 1): limb(g, [(100 + s * (34 + i * 3), 72, 48 + f * 5), (100 + s * (34 + i * 3), 77, 48 + f * 7), (100 + s * (34 + i * 3), 79, 48 + f * 6)], [1.2, 1.1, .9], M)
    limb(g, [(100, 58, 48), (100, 63, 50)], [4.5, 4], M); g.sphere(100, 67, 51, 7, M); g.box(94, 60, 53, 106, 63, 57, M); g.set(97, 68, 58, L); g.set(103, 68, 58, L); cloud(g, 100, 74, 50, 4, f'{S}', seed=4)
    # the road: two ends and the piece that will not be there
    g.box(0, R - 2, 43, 199, R, 53, M); g.box(0, R, 43, 199, R, 53, S); g.where(0, R, 43, 199, R, 53, lambda X, Y, Z: (X % 7 == 0), M); g.where(0, R + 1, 43, 199, R + 1, 53, lambda X, Y, Z: ((Z == 43) | (Z == 53)) & (X % 4 == 0) & ((X < 68) | (X > 132)), f'{S}_wall')
    for x in list(range(6, 60, 12)) + list(range(142, 180, 12)): g.box(x, R + 1, 43, x, R + 4, 43, f'{S}_wall'); g.set(x, R + 5, 43, L)
    # three towns, still lit
    for i, x in enumerate((3, 14, 26, 38)):
        for z0, d in ((54, 'north'), (34, 'south')): g.box(x, R - 2, z0, x + 9, R, z0 + 8, M); mhouse(g, x + 1, R, z0 + 1, x + 8, z0 + 7, 3 + (i + (z0 > 50)) % 3, 'rust', d)
    # down his arm, over his shoulder, down his back
    for i in range(18): g.box(65 + i, R - 1 - i, 46, 65 + i, R - 1 - i, 50, f'{S}_stairs[facing=west]'); g.box(65 + i, R - i, 46, 65 + i, R + 3 - i, 50, 'air')
    g.box(62, R, 45, 64, R, 51, S); g.box(82, 57, 42, 95, 58, 54, S); g.box(82, 59, 42, 95, 62, 54, 'air'); g.box(83, 58, 38, 90, 58, 42, S); g.box(83, 59, 38, 90, 61, 42, 'air'); g.box(105, 57, 44, 114, 58, 52, S)
    for i in range(26): g.box(87 + i, 57 - i, 35, 87 + i, 57 - i, 37, f'{S}_stairs[facing=west]'); g.box(87 + i, 58 - i, 35, 87 + i, 61 - i, 37, 'air'); i % 5 or g.line((87 + i, 56 - i, 37), (100, 54 - i, 42), M)
    g.box(83, 58, 35, 86, 58, 38, S); g.box(113, 31, 30, 117, 31, 37, S); g.box(113, 32, 30, 117, 35, 37, 'air'); g.line((115, 30, 34), (108, 30, 44), M, 1)
    for i in range(26): g.box(112 - i, 31 - i, 30, 112 - i, 31 - i, 32, f'{S}_stairs[facing=east]'); g.box(112 - i, 32 - i, 30, 112 - i, 35 - i, 32, 'air'); i % 6 or i > 20 or g.line((112 - i, 30 - i, 32), (108 - i * .6, 28 - i, 44), M)
    for x, y, z in ((84, 60, 42), (115, 33, 31), (86, 7, 34)): g.set(x, y - 1, z, f'{S}_wall') if y < 60 else None; g.set(x, y, z, L)
    # the door, a long way along
    g.box(184, R + 1, 44, 185, R + 10, 52, 'white_door'); g.box(184, R + 1, 45, 185, R + 9, 51, 'air'); g.box(185, R + 1, 45, 185, R + 9, 51, 'white_door'); g.mark('point:hold_leaf0', 184, R + 1, 45); g.mark('point:hold_leaf1', 184, R + 9, 51); g.mark('point:hold_door', 182, R + 1, 48)
    far_road(g, 46, 1, 'rust', 'hold_far0', 60); far_road(g, 62, 97, 'rust', 'hold_far1', 130); far_road(g, 28, 98, 'rust', 'hold_far2', 40); far_road(g, 84, 3, 'rust', 'hold_far3')
    g.mark('point:hold_mid0', 67, R - 2, 43); g.mark('point:hold_mid1', 133, R, 53); trail(g, 'hold_t', [(44, R + 1, 48), (180, R + 1, 48)]); g.mark('spawn', 92, R + 1, 51); g.mark('point:hold_in', 92, R + 1, 51); g.mark('point:hold_shoulder', 91, 59, 51); g.mark('point:hold_look', 60, 82, 48); g.mark('point:hold_head', 97, 70, 58); g.mark('point:hold_child', 88, 59, 49); g.mark('point:hold_heel', 119, 5, 50)
    trail(g, 'hold_c', [(20, R + 1, 48), (62, R + 1, 48), (82, 59, 48), (86, 59, 40), (87, 58, 36), (112, 33, 36), (114, 32, 31), (87, 6, 31), (76, 5, 40)]); trail(g, 'hold_g', [(76, 5, 40), (62, 5, 56), (92, 5, 78)]); way_out(g, 94, 59, 43, 'rust'); g.set(94, 60, 43, 'way_out')
    # a gap no wider than a window, days later: the only colours in here
    g.where(140, 0, 6, 199, 58, 90, lambda X, Y, Z: ((X - 175) / 36) ** 2 + ((Z - 48) / 42) ** 2 + (Y / (57 + 3 * np.sin(X / 4) + 2 * np.sin(Z / 3))) ** 2 < 1, M); g.box(150, 6, 20, 199, 44, 76, M); g.box(151, 24, 44, 157, 28, 52, 'air'); g.box(158, 24, 47, 158, 26, 49, 'air'); g.box(159, 10, 21, 198, 43, 75, 'air'); g.box(159, 9, 21, 198, 10, 75, 'grass_block'); g.box(198, 11, 21, 198, 43, 75, 'light_blue_concrete'); g.box(159, 43, 21, 198, 43, 75, 'sea_lantern'); g.box(159, 11, 21, 197, 43, 21, 'light_blue_concrete'); g.box(159, 11, 75, 197, 43, 75, 'light_blue_concrete')
    g.where(162, 10, 26, 196, 10, 70, lambda X, Y, Z: ((X - 178) / 13) ** 2 + ((Z - 46) / (9 - (X - 178) * .25)) ** 2 < 1, 'water'); g.box(186, 11, 57, 190, 19, 61, 'smooth_sandstone'); g.box(187, 20, 58, 189, 21, 60, 'air'); g.box(186, 20, 57, 187, 22, 58, 'smooth_sandstone')
    for x, z in ((184, 56), (192, 56), (192, 62), (184, 62)): g.box(x, 11, z, x, 23, z, 'oak_fence')
    g.box(184, 18, 56, 192, 18, 56, 'oak_slab[type=bottom]'); [g.tree(x, 11, z, 'oak', 5) for x, z in ((192, 32), (170, 66), (194, 68))]; [g.set(x, 11, z, 'white_tulip' if x % 2 else 'cornflower') for x, z in ((170, 30), (173, 34), (166, 40), (168, 58), (176, 62), (181, 64), (190, 40), (186, 34))]
    [g.light(x, y, z, 15) for x in range(162, 198, 7) for y in (15, 24, 33) for z in range(24, 74, 8)]; g.mark('point:hold_window', 156, 24, 48); g.mark('point:hold_lake', 180, 14, 50); trail(g, 'hold_b', [(182, 11, 60), (183, 11, 64), (194, 11, 60), (180, 11, 62)])
    paint(g, 'rust', 'holding')


@build('mem_holding', size=(260, 136, 160), base=(130, 16, 88))
def mem_holding(g):
    """From outside: a very large oil painting of somebody who will not let go. The sky in it still turns."""
    ox, oy, oz = 30, 14, 38; C = ('oil_dark', 'oil_ember', 'oil_light')
    def turning(q, x, y, z, r):
        """Every stroke runs round the nearest of five eyes."""
        eyes = [(58, 96, 1.0), (132, 112, .8), (206, 88, 1.1), (100, 44, .9), (180, 36, .8)]; d = np.stack([np.hypot(x - a, (y - b) * 1.15) / k for a, b, k in eyes]); n = d.argmin(0); near = d.min(0); a = np.choose(n, [np.arctan2(y - b, x - c) for c, b, _ in eyes])
        band = np.floor(near / 2.7 + a * np.where(n % 2, .8, -.8)); seg = np.floor(a * near / 10 + band * .37); h = np.sin(band * 12.9898 + seg * 78.233 + n * 37.719) * 43758.5453 % 1; return choose(C, np.where(near < 5, 2, np.where(h < .06 + .6 * np.exp(-near / 15), 2, np.where(h < .55, 1, 0))), q, x, y, z, r)
    canvas(g, 13, 12, 247, 124, 6, Mat(turning, 'oil_dark'), 18, 3); bone_frame(g, 14, 14, 246, 122, 7, 4)
    glow = Mat(lambda q, x, y, z, r: choose(C, (1.35 + value_noise(x + y * 2.4, z * 1.6 - y, 10, 8) * 1.6 + (r - .5) * .3).clip(0, 2).astype(int), q, x, y, z, r), 'oil_dark')
    for y, z, h in ((oy + 46, oz + 1, 12), (oy + 62, oz + 97, 16), (oy + 28, oz + 98, 14), (oy + 84, oz + 3, 10)): bank(g, 4, 256, y, z, 8, h if z < 60 else 5, glow, seed=y, gap=.1 if z < 60 else .75)
    # what the meadow hangs from is only paint
    g.where(60, 0, 34, 206, oy, 142, lambda X, Y, Z: np.hypot((X - 130) / 50, (Z - 86) / 46) + rag(X, Z, 5) * .2 < .35 + Y / (oy + 3) * .6, glow)
    nest(g, holding_, (200, 90, 100), (100, 2, 50), ox, oy, oz); drift(g, 0, 30, 8, 259, 126, 40, mix(('oil_dark', 3), ('oil_ember', 3), ('oil_light', 2)), .003)


@build('sow_field', size=(52, 34, 52), base=(26, 3, 26))
def sow_field(g):
    """Rows of planted shins, and somebody who has been at them."""
    G = 3; land(g, lambda X, Z: np.where(np.hypot(X - 26, Z - 26) < 25, G, np.nan), top=mix(('black_loam', 4), ('coarse_dirt', 2), ('grass_block', 2)), deep=3, clear=9)
    for x in range(6, 47, 8):
        for z in range(6, 47, 8):
            if 17 < math.hypot(x - 26, z - 26) < 24: limb(g, [(x, G, z), (x, G + 6, z)], [.9, .6], OLD); cloud(g, x, G + 8, z, 2.6, AUTUMN, seed=x + z)
    for i in range(10):
        a = i * math.pi / 5 + .16; c, t = math.cos(a), math.sin(a)
        limb(g, [(26 + c * 23, G - 1, 26 + t * 23), (26 + c * 26, G + 9, 26 + t * 26), (26 + c * 21, G + 18, 26 + t * 21), (26 + c * 14, G + 23 + i % 2 * 3, 26 + t * 14)], [2.3, 2, 1.4, .7], mix(('long_bone', 4), ('weathered_bone', 1))); hang(g, 26 + c * 19, G + 17, 26 + t * 19, 4 + i % 3, 'jaw_lantern' if i % 2 else LAMP)
    g.box(24, G + 1, 1, 24, G + 4, 1, 'ribwood_wall'); g.box(28, G + 1, 1, 28, G + 4, 1, 'ribwood_wall'); g.set(24, G + 5, 1, LAMP); g.set(28, G + 5, 1, LAMP); g.mark('boss:old_sow', 26, G + 1, 28); g.mark('rematch:old_sow', 38, G + 1, 26); g.mark('chest:shed', 26, G + 1, 44)




# --- heads, naves and other architecture ------------------------------------------------------------------------------
WAY = {'south': (0, 1), 'north': (0, -1), 'east': (1, 0), 'west': (-1, 0)}


def head(g, x, y, z, r, facing='south', floors=(0,), m=OLD, eyes=None, t=3, jaw=True, floor='ribwood'):
    """A skull you can live in, on the ground at y. floors: heights above y."""
    fx, fz = WAY[facing]; U, V = lambda X, Z: (X - x) * fx + (Z - z) * fz, lambda X, Z: (X - x) * fz - (Z - z) * fx; h = r * .95; c = y + h * .72; R = math.ceil(r * 1.35)
    e = lambda X, Y, Z, k=0: (V(X, Z) / (r - k)) ** 2 + ((Y - c) / (h - k)) ** 2 + (U(X, Z) / (r * 1.1 - k)) ** 2; b = (x - R, y - 3, z - R, x + R, c + h + 1, z + R)
    g.where(*b, lambda X, Y, Z: (e(X, Y, Z) <= 1) | (abs(U(X, Z) - r * .55) <= r * .42) & (abs(V(X, Z)) <= r * .62) & (Y >= y - 2) & (Y <= c), m)
    g.where(*b, lambda X, Y, Z: (e(X, Y, Z, t) <= 1) & (Y > y), 'air'); g.where(*b, lambda X, Y, Z: (abs(U(X, Z) - r * .45) <= r * .42) & (abs(V(X, Z)) <= r * .62 - t) & (Y > y) & (Y <= c), 'air')
    for f in floors: g.where(*b, lambda X, Y, Z: (Y == y + f) & ((e(X, Y, Z, t - .6) <= 1) | (f == 0) & (abs(U(X, Z) - r * .45) <= r * .42) & (abs(V(X, Z)) <= r * .62 - t)), floor)
    q = r * .25
    for s in (-1, 1):
        k = lambda X, Y, Z: np.hypot(V(X, Z) - s * r * .42, Y - c - h * .08)
        g.where(*b, lambda X, Y, Z: (U(X, Z) > r * .35) & (k(X, Y, Z) <= q), 'air'); g.where(*b, lambda X, Y, Z: (e(X, Y, Z, -.9) <= 1) & (U(X, Z) > r * .4) & (abs(k(X, Y, Z) - q - .9) < .9), 'long_bone')
        if eyes: g.where(*b, lambda X, Y, Z: (e(X, Y, Z) <= 1) & (e(X, Y, Z, 1.2) > 1) & (U(X, Z) > r * .4) & (k(X, Y, Z) <= q), eyes)
    g.where(*b, lambda X, Y, Z: (U(X, Z) > r * .5) & (abs(V(X, Z)) <= (c - h * .12 - Y) * .45) & (Y > c - h * .42) & (Y < c - h * .1), 'air')
    # mouth: a door between the teeth
    g.where(*b, lambda X, Y, Z: (U(X, Z) > r * .5) & (abs(V(X, Z)) <= max(1.5, r * .16)) & (Y > y) & (Y <= y + max(3, r * .3)), 'air')
    for i in range(-int(r * .5), int(r * .5) + 1, 2):
        if abs(i) > r * .16 + .6:
            X, Z = round(x + fx * r * .98 + fz * i), round(z + fz * r * .98 - fx * i); g.box(X, y + 1 + round(r * .3), Z, X, y + 2 + round(r * .3), Z, 'tooth_tile'); g.box(X, y + 1, Z, X, y + 1 + (i % 4 == 0), Z, 'tooth_tile')


def nave_rib(g, x, y, z, half, h, r, m, a0=-28, a1=74, lean=0):
    for s in (-1, 1):
        n = 10; A = [math.radians(a0 + (a1 - a0) * i / n) for i in range(n + 1)]; limb(g, [(x + s * half * math.cos(a), y + h * .22 + h * .78 * math.sin(a), z + lean * (i / n) ** 2) for i, a in enumerate(A)], [r * (1.3 - .5 * i / n) for i in range(n + 1)], m)


def shaft(g, x, z, floor, top, r, m='ribwood', pole='long_bone', ring=True):
    """An open round stair from one floor block to another, cut through whatever is there. Leave at the bottom to the west, north or south."""
    g.where(x - r - 1, floor + 1, z - r - 1, x + r + 1, top + 3, z + r + 1, lambda X, Y, Z: np.hypot(X - x, Z - z) <= r + .4, 'air')
    if ring: g.where(x - r - 2, top, z - r - 2, x + r + 2, top, z + r + 2, lambda X, Y, Z: abs(np.hypot(X - x, Z - z) - r - 1) <= .7, lambda X, Y, Z: m if g.free(X, Y, Z) else None)
    g.spiral(x, floor + 1, z, r, top - floor - 1, m, pole=pole)
    for k in range(floor + 5, top, 7): g.set(x, k, z, LAMP)


def wind(g, x, z, floor, top, r0, r1, m='ribwood'):
    """Steps round the outside of something thick."""
    d = 1.25 / r1
    for k in range((top - floor) * 2 - 1):
        Y, a = floor + 1 + k // 2, k * d; q = lambda X, _, Z: (np.hypot(X - x, Z - z) >= r0) & (np.hypot(X - x, Z - z) <= r1) & (abs((np.arctan2(Z - z, X - x) - a + math.pi) % (2 * math.pi) - math.pi) < d * .8); b = (x - r1 - 1, z - r1 - 1, x + r1 + 1, z + r1 + 1)
        g.where(b[0], Y + 1, b[1], b[2], Y + 3, b[3], q, 'air'); g.where(b[0], Y, b[1], b[2], Y, b[3], q, f'{m}_slab[type={"top" if k % 2 else "bottom"}]')


def hang(g, x, y, z, l, what=LAMP):
    """Something on a chain; y is the ceiling."""
    g.box(x, y - l + 1, z, x, y, z, 'chain'); g.set(x, y - l, z, what)


# --- the Long Back: a cathedral of ribs across a gorge ------------------------------------------------------------------
BACK = dict(size=(168, 112, 170), base=(84, 44, 85)); BG = 44


@build('long_back', **BACK)
def long_back(g):
    G = BG; F = G - 36; mid = lambda X: 66 + 7 * np.sin(X / 24); edge = lambda X, Z: ((X - 84) / 83) ** 4 + ((Z - 85) / 84) ** 4
    X, Z = np.meshgrid(np.arange(168.), np.arange(170.), indexing='ij'); d = np.abs(Z - mid(X)) + g.noise(X, Z, 7, 2) * 1.6; low = F + np.maximum(0, 26 - np.minimum(X, 167 - X)) * 1.25
    H = np.where(d < 9, low, np.where(d < 20, low + np.floor((d - 9) / 2.2) * 5.4 + 2, G)); H = np.minimum(H, G); H = np.where(edge(X, Z) < 1, np.floor(H), np.nan)
    land(g, lambda x, z: H, top=mix(('grass_block', 6), ('moss_block', 2), ('marl', 1)), under=mix(('marl', 5), ('deep_marl', 2), ('giantiron_ore', .15)), deep=9)
    K = np.nan_to_num(H, nan=999)[:, None, :]; g.where(0, 0, 0, 167, 111, 169, lambda X, Y, Z: (Y > K) & (Y <= G + 14), 'air')
    g.where(26, F, 40, 141, F, 95, lambda X, Y, Z: np.abs(Z - mid(X)) < 3.6, 'water'); g.where(26, F - 1, 40, 141, F - 1, 95, lambda X, Y, Z: np.abs(Z - mid(X)) < 4.6, 'clay')
    # ledges: an orchard on the way down
    for i in range(22):
        x = 26 + i * 5.4; s = 1 if i % 2 else -1; k = 13 + i % 3 * 2.2; z = float(mid(x)) + s * k; y = next((q for q in range(G + 1, F - 1, -1) if not g.free(x, q, z)), None)
        if y and y < G - 3: fruit_at(g, round(x), y + 1, round(z), 6 + i % 3); i % 3 or g.soft(x + 2, y + 1, z, 'heap_cap')
    for x in range(30, 140, 9): z = float(mid(x)); g.soft(x, F + 1, round(z + 6), 'fern'); g.soft(x + 3, F + 1, round(z - 6), 'heap_cap')
    # the spine: a road over the gorge
    for z in range(8, 134, 6):
        limb(g, [(84, G - 1, z), (84, G - 1, z + 4)], [5.2, 5.2], OLD); limb(g, [(84, G - 6, z + 2), (84, G - 11, z + 1)], [2, .9], OLD)
        for s in (-1, 1): limb(g, [(84 + s * 5, G - 1, z + 2), (84 + s * 10, G + 2, z + 2)], [2, 1.1], OLD)
    limb(g, [(84, G - 2, 6), (84, G - 2, 134)], [3.4, 3.4], OLD); g.box(81, G, 4, 87, G, 136, ROAD); g.box(80, G, 4, 80, G, 136, 'tooth_tile'); g.box(88, G, 4, 88, G, 136, 'tooth_tile'); g.box(80, G + 1, 4, 88, G + 14, 136, 'air')
    for z in range(42, 94, 6):
        for x in (80, 88): g.set(x, G + 1, z, 'mossy_vertebra'); g.set(x, G + 2, z, LAMP if z % 12 == 6 else 'weathered_bone_wall')
        for x in (79, 89): g.box(x, G + 1, z + 1, x, G + 1, z + 5, 'weathered_bone_wall') if False else None
    for x in (80, 88): g.where(x, G + 1, 42, x, G + 1, 94, lambda X, Y, Z: Z % 6 != 0, 'weathered_bone_wall')
    # ribs with amber between them
    half, h, y0 = 36, 56, G + 56 * .22
    for i in range(12): nave_rib(g, 84, G - 1, 22 + i * 8, half - (2 if i in (0, 11) else 0), h, 2.3, OLD, lean=2)
    def pane(x, y, z):
        u = (z - 22) % 8 - 4; v = (y - G) % 12 - 6; k = abs(u) + abs(v) * .7; return 'long_bone' if y % 12 == 2 else 'ember_glass' if k < 2 else 'honey_glass' if k < 3.6 else 'amber_glass' if k < 5.4 else 'honey_glass' if (y // 12 + z // 8) % 2 else 'ember_glass'
    q = lambda X, Y: np.hypot((X - 84) / half, (Y - y0) / (h * .78)); g.where(46, G + 15, 23, 122, G + 57, 110, lambda X, Y, Z: (abs(q(X, Y) - .985) < .02) & (abs(X - 84) > 10.5), pane)
    limb(g, [(84, G + 55, 20), (84, G + 57, 66), (84, G + 55, 112)], [3.4, 3.8, 3.4], OLD); g.box(81, G + 60, 20, 87, G + 60, 112, 'ribwood'); g.where(81, G + 61, 23, 87, G + 61, 112, lambda X, Y, Z: (X == 81) | (X == 87), 'ribwood_wall')
    for z in range(24, 112, 12): g.set(81, G + 62, z, LAMP); g.set(87, G + 62, z, LAMP)
    # light in the nave
    for i in range(11):
        z = 26 + i * 8
        for x, l in ((72, 18 + i % 3 * 5), (96, 22 - i % 3 * 5)): hang(g, x, G + 51, z, l + 3, 'jaw_lantern' if i % 2 else LAMP)
        i % 2 or hang(g, 84, G + 52, z, 26, 'heartwood')
    # pews at the near end, the bone organ at the far end
    for r in range(4):
        for s in (-1, 1):
            for i in range(6): g.set(84 + s * (7 + i), G + 1, 100 + r * 3, 'ribwood_stairs[facing=south]')
    for i in range(-8, 9):
        l = 8 + round(12 * math.cos(i / 6)) + (i % 2) * 3; g.box(84 + i * 2, G + 1, 12 - abs(i) // 3, 84 + i * 2, G + l, 12 - abs(i) // 3, 'long_bone'); g.set(84 + i * 2, G + l + 1, 12 - abs(i) // 3, 'candle[candles=3,lit=true]')
    g.box(80, G + 1, 15, 88, G + 2, 16, 'ribwood'); g.box(80, G + 2, 17, 88, G + 2, 17, 'ribwood_slab[type=top]'); g.set(84, G + 1, 19, 'ribwood_stairs[facing=north]'); g.set(84, G + 1, 22, 'lectern[facing=south]')
    for x in (70, 98): stairwell(g, x, 14, G, G + 60, door='south'); g.where(x - 6, G + 60, 8, x + 6, G + 60, 20, lambda X, Y, Z: ((q := np.hypot(X - x, Z - 14)) > 3.2) & (q < 5.6), 'ribwood'); g.path([(x, G + 60, 18), (84, G + 60, 21)], 'ribwood', 3)
    g.box(69, G + 61, 17, 71, G + 63, 19, 'air'); g.box(97, G + 61, 17, 99, G + 63, 19, 'air')
    # the head at the near end: you go in through the mouth
    head(g, 84, G, 142, 19, 'south', (0,), eyes='amber_glass', floor='tooth_tile'); g.where(76, G + 1, 118, 92, G + 9, 134, lambda X, Y, Z: ((X - 84) / 7) ** 2 + ((Y - G) / 9) ** 2 < 1, 'air'); g.path([(84, G, 169), (84, G, 134)], ROAD, 5, clear=3)
    for s in (-1, 1): g.crates(84 + s * 9, G + 1, 138, 3); hang(g, 84 + s * 6, G + 26, 140, 10)
    # down: a stair in the rock, a landing by the water, the undercroft
    stairwell(g, 58, 92, F + 2, G, wall='deep_marl', door='north'); g.where(52, F + 1, 72, 64, F + 6, 88, lambda X, Y, Z: (abs(X - 58) < 2) & (Y > F + 2), 'air'); g.box(57, F + 2, 72, 59, F + 2, 88, 'tooth_tile')
    for a, (x0, z0, x1, z1) in enumerate(((102, 84, 114, 94), (118, 86, 130, 98), (102, 98, 116, 110))): g.hollow(x0, F + 1, z0, x1, F + 8, z1, weather('marl_brick', 'marl', 'mossy_cobblestone'), floor='tooth_tile'); hang(g, (x0 + x1) // 2, F + 7, (z0 + z1) // 2, 2); g.soft(x0 + 1, F + 2, z0 + 1, 'heap_cap'); g.soft(x1 - 1, F + 2, z1 - 1, 'cobweb')
    g.box(106, F + 2, 62, 108, F + 4, 84, 'air'); g.box(106, F + 1, 64, 108, F + 1, 84, 'tooth_tile'); g.box(114, F + 2, 89, 118, F + 4, 91, 'air'); g.box(114, F + 1, 89, 118, F + 1, 91, 'tooth_tile'); g.box(108, F + 2, 94, 110, F + 4, 98, 'air'); g.box(108, F + 1, 94, 110, F + 1, 98, 'tooth_tile')
    for i in range(5): g.box(103 + i * 3, F + 2, 109, 103 + i * 3, F + 3 + i % 2, 109, 'long_bone'); g.soft(103 + i * 3, F + 4 + i % 2, 109, 'skeleton_skull')
    g.mark('mob:skull_choir', 124, F + 2, 92); g.mark('mob:marrow_grub', 108, F + 2, 90); g.mark('mob:ribwalker', 109, F + 2, 104); g.mark('chest:undercroft', 128, F + 2, 96); g.mark('chest:grave', 104, F + 2, 107); g.mark('item:small_row', 113, F + 2, 108)
    g.mark('npc:advent', 84, G + 1, 24); g.mark('point:back_nave', 84, G + 1, 60); g.mark('point:back_top', 84, G + 61, 66); g.mark('chest:skull', 84, G + 61, 24); g.mark('mob:pickbone', 84, G + 61, 80); g.mark('mob:calfling', 70, G + 1, 104)
    for x, z in ((14, 130), (30, 146), (140, 136), (150, 116), (20, 24), (146, 20), (40, 118), (128, 150)): tall_tree_at(g, x, G + 1, z, 15 + x % 7, AUTUMN)
    for x, z in ((24, 112), (52, 140), (118, 128), (132, 30), (36, 36)): fruit_at(g, x, G + 1, z, 8)
    g.box(82, G + 61, 112, 86, G + 61, 112, 'ribwood_wall')
    rails(g, (60, G + 59, 6, 108, G + 63, 116), ('ribwood', 'weathered_bone', 'bone_block', 'long_bone'), 'ribwood_wall')


def fruit_at(g, x, y, z, h):
    """The orchard's own tree: ribs for branches, and something ripe on every one."""
    limb(g, [(x, y, z), (x, y + h, z)], [.7, .5], 'long_bone')
    for i in range(5):
        a = i * 1.257 + h; e = (round(x + math.cos(a) * 3.4), y + h - 1 + i % 2, round(z + math.sin(a) * 3.4)); g.line((x, y + h - 2, z), e, 'long_bone'); cloud(g, e[0], e[1] + 1, e[2], 2.1, 'gold_leaves' if i % 2 else 'ember_leaves', seed=i + h)
        for k in (2, 1, 0): g.soft(e[0], e[1] - 1, e[2], 'shin_fruit' if (i + h) % 3 else 'hand_fruit')
    cloud(g, x, y + h + 1, z, 2.6, 'gold_leaves', seed=h)


def tall_tree_at(g, x, y, z, h, leaves):
    """An old one: a thigh for a trunk and clouds of leaves in storeys."""
    limb(g, [(x, y - 1, z), (x + 1, y + h * .5, z), (x, y + h, z + 1)], [2.1, 1.4, 1], OLD); g.sphere(x, y, z, 2.8, OLD, squash=.6)
    for i in range(7):
        a = i * 2.4 + h; k = .42 + i * .09; r = h * (.42 - .025 * i); e = (x + math.cos(a) * r, y + h * k + 2, z + math.sin(a) * r); limb(g, [(x, y + h * k - 1, z), e], [.9, .6], 'long_bone'); cloud(g, round(e[0]), round(e[1]) + 1, round(e[2]), 3.6, leaves, flat=.55, seed=i + h)
    cloud(g, x, y + h + 1, z, 4.6, leaves, flat=.6, seed=h)


# --- Lantern Head: three skulls, one town -------------------------------------------------------------------------------
LANTERN = dict(size=(124, 122, 124), base=(62, 12, 62)); LG = 12; WICKS = ((43, 13, 74), (65, 13, 74), (63, 53, 48), (63, 53, 64), (49, 72, 62), (59, 72, 62))


@build('lantern_head', **LANTERN)
def lantern_head(g):
    G = LG; land(g, lambda X, Z: np.where(((X - 62) / 61) ** 2 + ((Z - 62) / 61) ** 2 + g.noise(X, Z, 14, 1) * .08 < .94, G, np.nan), deep=6, clear=16); g.path([(62, G, 123), (60, G, 100), (56, G, 84)], ROAD, 5); g.disc(58, G, 92, 11, ROAD); g.path([(66, G, 92), (96, G, 82)], ROAD, 3); g.path([(50, G, 94), (22, G, 86)], ROAD, 3)
    A, B, C = (54, G, 58, 26), (58, G + 41, 56, 18), (54, G + 71, 58, 12)
    head(g, *A, 'south', (0, 12, 24), eyes='dark_eye'); head(g, *B, 'east', (0, 11), eyes='dark_eye'); head(g, *C, 'south', (0,), eyes='dark_eye')
    for y, r in ((G + 39, 13), (G + 69, 9)): g.cyl(56, y, 57, r, 3, OLD)
    # one winding stair through everybody's thoughts
    # verandas, and houses hung on them like lanterns
    for (x, y, z, r), k in ((A, 12), (B, 0), (C, 0)):
        R = r + 7; g.where(x - R, y + k, z - R, x + R, y + k, z + R, lambda X, Y, Z: (np.hypot(X - x, Z - z) < R) & (np.hypot(X - x, Z - z) > r * .8) & (g.noise(X, Z, 11, 4) > -.75), lambda X, Y, Z: 'ribwood' if g.free(X, Y, Z) else None); g.where(x - R, y + k + 1, z - R, x + R, y + k + 1, z + R, lambda X, Y, Z: abs(np.hypot(X - x, Z - z) - R + 1) < .55, lambda X, Y, Z: 'ribwood_wall' if g.free(X, Y, Z) and not g.free(X, Y - 1, Z) else None)
        for i in range(24):
            q = r + (1 if i % 2 else 5); a = i * math.pi / 12; X, Z, d = round(x + math.cos(a) * q), round(z + math.sin(a) * q), 1 + i // 2 % 2  # lanterns under the floor
            if g.get(X, y + k, Z) == 'ribwood' and g.free(X, y + k - 1, Z): hang(g, X, y + k - 1, Z, d if all(g.free(X, y + k - n, Z) for n in range(1, d + 4)) else 0, 'jaw_lantern')
        for i in range(12):
            a = i * math.pi / 6 + .2; X, Z = x + math.cos(a) * (R - 1), z + math.sin(a) * (R - 1); g.soft(X, y + k + 2, Z, LAMP) if not g.free(X, y + k + 1, Z) else None; limb(g, [(x + math.cos(a) * r * .75, y + k - 7, z + math.sin(a) * r * .75), (X, y + k - 1, Z)], [1, .7], 'long_bone') if i % 2 else None
    g.box(82, G + 12, 71, 89, G + 12, 73, 'ribwood')
    for x0, y, z0, w, d in ((20, G + 12, 50, 8, 8), (82, G + 12, 62, 7, 8), (78, G + 41, 50, 7, 7), (32, G + 41, 46, 7, 8), (68, G + 71, 54, 6, 6)):
        g.house(x0, y, z0, x0 + w, z0 + d, h=4, wall=('ribwood', WALL, 'tooth_tile')[x0 % 3], frame='ribwood_log', roof=('leaf_thatch', 'bone_shingle')[y % 2], base='marl_brick', floor='ribwood', door='south', wood='spruce'); limb(g, [(x0 + w / 2, y - 1, z0 + d / 2), (56 + (x0 - 56) * .4, y - 11, 56 + (z0 - 56) * .4)], [2.6, 1.2], OLD)
    g.box(24, G + 13, 57, 38, G + 15, 59, 'air'); g.box(24, G + 12, 57, 38, G + 12, 59, 'ribwood'); shaft(g, 54, 50, G, G + 71, 4)
    for y in (G + 12, G + 24, G + 41, G + 52): g.where(48, y, 44, 60, y, 56, lambda X, Y, Z: (abs(np.hypot(X - 54, Z - 50) - 5) < .7), 'ribwood')
    # outside stair from the square to the first veranda
    g.stairs(84, G + 1, 88, 12, 'marl_brick', 'north', 4); g.path([(84, G + 12, 76), (80, G + 12, 70)], 'ribwood', 4)
    # inside: a common room, a sleeping floor, a workshop, a lamp room
    for x, z in ((40, 60), (40, 68), (66, 66), (68, 58)): g.table(x, G + 1, z, 3, 1, 'ribwood')
    g.stove(63, G + 1, 47, 'south', 'marl_brick', 6); g.shelf(44, G + 1, 50, 3, 3, 'east'); g.box(48, G + 1, 66, 60, G + 1, 72, 'orange_carpet')
    for x in (40, 44, 64, 68): g.bed(x, G + 13, 62, 'south', ('orange', 'yellow', 'white', 'brown')[x // 4 % 4], side=False)
    for x in (42, 50, 58, 66): g.shelf(x, G + 25, 48 if x in (42, 66) else 68, 3, 2, 'south')
    g.table(64, G + 42, 60, 3, 1, 'ribwood'); g.crates(50, G + 42, 64, 4); g.set(60, G + 42, 64, 'loom[facing=north]'); g.chair(54, G + 72, 64, 'south', 'ribwood'); g.set(57, G + 72, 62, 'lectern[facing=north]')
    for (x, y, z, r) in (A, B, C):
        for s in (-1, 1): hang(g, x + s * round(r * .45), y + round(r * 1.45), z, round(r * .4) + 2, 'jaw_lantern')
    # the wicks: one behind each eye
    for i, (x, y, z) in enumerate(WICKS): g.set(x, G + y, z, 'eye_wick'); g.mark(f'point:wick{i}', x, G + y, z - 1)
    # two small skulls that wanted to be houses, one that is a well
    head(g, 24, G, 82, 9, 'east', (0,), eyes='amber_glass'); head(g, 100, G, 78, 10, 'west', (0,), eyes='amber_glass'); g.bed(22, G + 1, 80, 'east', 'red', side=False); g.table(101, G + 1, 80, 2, 1, 'ribwood'); g.crates(103, G + 1, 74, 3)
    head(g, 58, G - 3, 94, 5, 'south', (), eyes=LAMP); g.cyl(58, G + 5, 94, 4, 2, 'air'); g.disc(58, G + 4, 94, 3, 'water')
    # strings of lights over the square
    for (a, b, c), (p, q, r) in (((30, G + 13, 78), (58, G + 18, 116)), ((84, G + 13, 84), (58, G + 18, 116)), ((34, G + 43, 74), (26, G + 14, 100)), ((74, G + 43, 74), (92, G + 14, 100)), ((44, G + 73, 70), (84, G + 43, 60))): strung(g, (a, b, c), (p, q, r), ('jaw_lantern', LAMP, 'orange_wool', LAMP), 4, 3)
    for x, z in ((58, 116), (26, 100), (92, 100)): limb(g, [(x, G, z), (x, G + (19 if x == 58 else 15), z)], [1.5, .8], OLD)
    for i, x in enumerate((40, 48, 68, 76)): g.market_stall(x, G + 1, 102 + i % 2 * 2, 'south', (('orange', 'white'), ('yellow', 'white'), ('red', 'white'))[i % 3])
    for x, z, h in ((14, 60, 17), (24, 34, 20), (100, 40, 19), (112, 66, 15), (84, 22, 22), (52, 14, 16), (100, 104, 14), (20, 104, 13)): tall_tree_at(g, x, G + 1, z, h, AUTUMN)
    g.mark('npc:bryony', 60, G + 1, 100); g.mark('npc:tansy', 48, G + 1, 100); g.mark('npc:dock', 62, G + 1, 60); g.mark('point:lantern_top', 54, G + 72, 60); g.mark('chest:lantern', 50, G + 72, 54); g.mark('chest:pantry', 65, G + 1, 55); g.mark('item:small_row', 60, G + 42, 48); g.mark('item:doorknob', 24, G + 13, 60); g.mark('mob:calfling', 70, G + 1, 98); g.mark('mob:robin:2', 40, G + 1, 98)
    g.mark('sign:LANTERN HEAD. Upper, Middle, and Uncle. Please do not knock on Uncle.', 66, G + 1, 106)
    for y in (0, 12, 24, 41, 52, 71): glow(g, 20, G + y, 24, 96, 98, 6)
    for x, y, z in WICKS: glow(g, x - 3, G + y - 1, z - 5, x + 3, z - 1, 3, 3)  # one sees where the wicks are
    glow(g, 97, G, 75, 103, 81, 6); glow(g, 21, G, 79, 27, 85, 6)
    posts(g, (-14, 28), (10, 26), (-4, 48), (24, 26), (-30, 30), (30, 14), (-10, 40), (10, 40)); rails(g)
    ways(g, 'lantern_head')


# --- the Alley: giant skittles ------------------------------------------------------------------------------------------
ALLEY = dict(size=(52, 34, 132), base=(26, 4, 66)); AG = 4


@build('alley', **ALLEY)
def alley(g):
    G = AG; land(g, lambda X, Z: np.where(((X - 26) / 25.5) ** 6 + ((Z - 66) / 65.5) ** 8 + g.noise(X, Z, 9, 6) * .1 < .95, G, np.nan), deep=4, clear=20)
    g.box(18, G, 12, 34, G, 112, 'ribwood'); g.where(18, G, 12, 34, G, 112, lambda X, Y, Z: (X - 18) % 4 == 0, 'ribwood_log[axis=z]'); g.box(18, G, 100, 34, G, 100, 'giantiron_block')
    for x0, x1 in ((15, 17), (35, 37)): g.box(x0, G - 1, 12, x1, G - 1, 112, 'black_loam'); g.box(x0, G, 12, x1, G, 112, 'air')
    for x in (14, 38): g.box(x, G, 12, x, G + 1, 112, 'marl_brick'); g.box(x, G + 2, 12, x, G + 2, 112, 'bone_shingle_slab[type=bottom]')
    for i in range(9): z = 20 + i * 10; nave_rib(g, 26, G - 1, z, 16, 22, 1.3, OLD, a1=60, lean=1); hang(g, 26, G + 21, z, 4, 'jaw_lantern' if i % 2 else LAMP); strung(g, (18, G + 19, z), (34, G + 19, z), ('orange_wool', 'yellow_wool', 'white_wool', 'red_wool'), 2, 1)
    # what catches the ball: somebody's open jaw
    head(g, 26, G, 6, 12, 'south', (), eyes=LAMP); g.box(18, G + 1, 10, 34, G + 11, 13, 'air'); g.where(14, G + 1, 0, 38, G + 9, 14, lambda X, Y, Z: ((X - 26) / 8) ** 2 + ((Y - G) / 9) ** 2 < 1, 'air'); g.box(18, G, 1, 34, G, 12, 'black_loam')
    # the crowd's side, the scoreboard, the rack
    for s in (0, 1):
        x = 7 if s else 41
        for r in range(3): g.box(x + (r if not s else 2 - r) , G + 1, 40, x + (r if not s else 2 - r), G + 1 + r, 84, 'ribwood')
        for z in range(42, 84, 5): bone_tree_at(g, 3 if s else 48, G + 1, z, 8 + z % 4, AUTUMN) if z % 10 == 2 else None
    g.box(9, G + 1, 104, 9, G + 9, 104, 'ribwood_log'); g.box(9, G + 1, 114, 9, G + 9, 114, 'ribwood_log'); g.box(9, G + 5, 104, 9, G + 10, 114, 'tooth_tile'); g.box(9, G + 11, 103, 9, G + 11, 115, 'leaf_thatch')
    for z, y in ((106, 9), (108, 9), (110, 9), (112, 9), (106, 7), (108, 7), (110, 7)): g.set(10, G + y, z, 'skeleton_wall_skull[facing=east]')
    for i, z in enumerate((106, 109, 112)): g.sphere(43, G + 2, z, 1.6, OLD); g.set(41, G + 2, z, 'jaw_lantern')
    g.house(40, G, 114, 49, 122, h=4, wall='ribwood', frame='ribwood_log', roof='leaf_thatch', base='marl_brick', floor='ribwood', door='west', wood='spruce'); g.set(26, G + 1, 113, 'marl_brick_wall'); g.set(26, G + 2, 113, 'skittle_bell')
    for x in (20, 32): g.lamp_post(x, G + 1, 114, 3, 'ribwood_wall', LAMP, None)
    for x, z in ((8, 24), (45, 20), (6, 122), (30, 128)): tall_tree_at(g, x, G + 1, z, 14 + x % 5, AUTUMN)
    g.mark('point:alley_throw', 26, G + 1, 104); g.mark('point:alley_line', 26, G + 1, 98); g.mark('point:alley_back', 26, G + 1, 12); g.mark('npc:michaelmas', 21, G + 1, 110); g.mark('point:alley_seat', 42, G + 3, 65); g.mark('chest:pantry', 47, G + 1, 116); g.mark('item:small_row', 26, G + 1, 4)
    k = 0
    for r in range(4):
        for i in range(r + 1): g.mark(f'point:alley_pin{k}', 26 - r * 2 + i * 4, G + 1, 30 - r * 4); k += 1


# --- Mulch: the only one here who was never dead. He grows with the story, sitting, arms round his knees ----------------
MULCH = dict(size=(136, 172, 150), base=(64, 10, 74)); UG = 10; UX = 64
M_FOOT = lambda s: ([(UX + s * 20, UG + 5, 110), (UX + s * 20, UG + 4, 124), (UX + s * 21, UG + 3, 134)], [7, 6.6, 5.4])
M_SHIN = lambda s: ([(UX + s * 20, UG + 8, 109), (UX + s * 22, UG + 34, 101), (UX + s * 24, UG + 60, 92)], [5.4, 4.6, 7.2])
M_THIGH = lambda s: ([(UX + s * 24, UG + 60, 92), (UX + s * 21, UG + 36, 70), (UX + s * 16, UG + 14, 48)], [7, 5.6, 8.4])
M_ARM = lambda s: ([(UX + s * 33, UG + 70, 46), (UX + s * 38, UG + 56, 68), (UX + s * 39, UG + 43, 88), (UX + s * 27, UG + 46, 106), (UX + s * 11, UG + 48, 112)], [6.4, 4.8, 5.2, 4.2, 4.6])
M_SPINE = ([(UX, UG + 9, 40), (UX, UG + 40, 36), (UX, UG + 74, 42)], [8, 7, 6.4])
M_HEAD = (UX, UG + 99, 62, 26, 24, 25)


def shell(g, pts, rs, m, extra=1.8, bare=.22, seed=0):
    """Skin over a bone that is already there: only what lies outside it, with gaps where the bone shows."""
    for (p, q), (r0, r1) in zip(zip(pts, pts[1:]), zip(rs, rs[1:])):
        d = [b - a for a, b in zip(p, q)]; L = sum(c * c for c in d) or 1; R = max(r0, r1) + extra + 1

        def test(X, Y, Z):
            t = np.clip(((X - p[0]) * d[0] + (Y - p[1]) * d[1] + (Z - p[2]) * d[2]) / L, 0, 1)
            k = np.sqrt((X - p[0] - t * d[0]) ** 2 + (Y - p[1] - t * d[1]) ** 2 + (Z - p[2] - t * d[2]) ** 2) - (r0 + (r1 - r0) * t)
            return (k > .1) & (k <= extra) & (g.noise(X + Y * 1.7 + seed, Z - Y * 1.3, 9, 5) > bare * 2 - 1)
        lo, hi = [min(a, b) - R for a, b in zip(p, q)], [max(a, b) + R for a, b in zip(p, q)]; g.where(*lo, *hi, test, m)


@build('mulch', **MULCH)
def mulch(g):
    """An enormous bed for a very small seed, and a growth chart by children who believe in him."""
    G = UG; e = lambda X, Z: ((X - 64) / 64) ** 2 + ((Z - 78) / 70) ** 2; land(g, lambda X, Z: np.where(e(X, Z) < 1, G + np.where(e(X, Z) > .82, 1, 0), np.nan), deep=5, clear=12)
    g.where(0, G, 0, 135, G, 149, lambda X, Y, Z: (e(X, Z) < .6), LOAM); g.where(0, G, 0, 135, G, 149, lambda X, Y, Z: abs(e(X, Z) - .63) < .03, ROAD)
    g.where(0, G + 1, 0, 135, G + 1, 149, lambda X, Y, Z: (e(X, Z) > .66) & (e(X, Z) < .95) & ((X * 7 + Z * 13) % 5 < 2), mix(('rosemary', 3), ('oxeye_daisy', 2), ('poppy', 2), ('short_grass', 6), ('leaf_litter', 5)))
    g.path([(64, G, 149), (64, G, 140), (64, G, 132)], ROAD, 5, clear=3); g.path([(64, G, 131), (64, G, 60)], ROAD, 3)
    bed_plot(g, 64, G, 126, 'mulch'); g.box(63, G + 1, 129, 65, G + 1, 130, 'air')
    # half-buried rib fence with lanterns
    for i in range(26):
        a = i * math.pi / 13 + .12; x, z = 64 + math.cos(a) * 59, 78 + math.sin(a) * 64
        if abs(x - 64) < 8 and z > 100: continue
        limb(g, [(x, G - 1, z), (x + math.cos(a) * 1.5, G + 5, z + math.sin(a) * 1.5), (x - math.cos(a) * 1.5, G + 9 + i % 3, z - math.sin(a) * 1.5)], [1.4, 1.1, .7], OLD); g.set(x - math.cos(a) * 1.5, G + 10 + i % 3, z - math.sin(a) * 1.5, LAMP)
    # the growth chart
    x, z = 118, 116; g.cyl(x, G, z, 6, 1, ROAD); g.spiral(x, G + 1, z, 4, 126, 'ribwood', pole='ribwood_log')
    for i, y in enumerate(range(14, 127, 16)):
        c = ('white', 'yellow', 'orange', 'red', 'orange', 'yellow', 'white', 'light_blue')[i % 8]; g.where(x - 6, G + y, z - 6, x + 6, G + y, z + 6, lambda X, Y, Z: (np.hypot(X - x, Z - z) > 3.6) & (np.hypot(X - x, Z - z) < 6.3), 'ribwood'); g.where(x - 6, G + y + 1, z - 6, x + 6, G + y + 1, z + 6, lambda X, Y, Z: abs(np.hypot(X - x, Z - z) - 6) < .5, 'ribwood_wall'); g.where(x - 1, G + y + 2, z - 1, x + 1, G + y + 2, z + 1, lambda X, Y, Z: (X == x) & (Z == z), f'{c}_wool')
        for a, b in ((-5, -3), (5, 3)): g.box(x + a, G + y + 2, z + b, x + a, G + y + 3, z + b, 'ribwood_wall'); g.set(x + a, G + y + 4, z + b, LAMP)
        for a in range(4): g.box(x + (6 if a == 0 else -6 if a == 1 else 0), G + y - 4, z + (6 if a == 2 else -6 if a == 3 else 0), x + (6 if a == 0 else -6 if a == 1 else 0), G + y - 1, z + (6 if a == 2 else -6 if a == 3 else 0), f'{c}_wool')
        g.mark('sign:' + ('Moth says: this big.', 'Wick says: bigger.', 'Moth says: no, bigger than that.', 'Teasel says: nobody goes higher than this without a grown-up.', 'Wick says: HERE. Wick was not allowed up here.', 'Vetch says: do not laugh, some of them were.', 'Frost says: tallest on record is 131. I looked it up twice.', 'Nobody has said anything up here yet.')[i], x - 3, G + y + (1 if i < 7 else 2), z + (-4 if i < 7 else 3))
    g.disc(x, G + 127, z, 6, 'ribwood'); g.where(x - 6, G + 128, z - 6, x + 6, G + 128, z + 6, lambda X, Y, Z: abs(np.hypot(X - x, Z - z) - 6) < .5, 'ribwood_wall'); g.spiral(x, G + 1, z, 4, 126, 'ribwood', pole='ribwood_log'); [g.set(x, k, z, LAMP) for k in range(G + 5, G + 126, 7)]; g.mark('point:chart_top', x - 3, G + 128, z + 2); g.mark('chest:growth_chart', x - 4, G + 128, z); g.mark('item:small_row', x - 1, G + 128, z + 4)
    # the bell at his foot, a place for people who wait
    for a in (-1, 1): limb(g, [(20 + a * 4, G, 124), (20 + a * 4, G + 7, 124), (20 + a, G + 10, 124)], [1.2, 1, .8], OLD)
    g.box(20, G + 6, 124, 20, G + 9, 124, 'chain'); g.set(20, G + 5, 124, 'walk_bell'); g.disc(20, G, 124, 4, ROAD); g.mark('point:mulch_bell', 20, G + 1, 128); g.mark('point:mulch_front', 64, G + 1, 142); g.mark('point:mulch_mid', 64, G + 1, 74)
    for i in range(5): g.chair(48 + i * 2 - 10, G + 1, 141, 'north', 'ribwood'); g.chair(80 + i * 2, G + 1, 141, 'north', 'ribwood')
    g.crates(92, G + 1, 132, 5); g.house(98, G, 128, 106, 135, h=3, wall='ribwood', frame='ribwood_log', roof='leaf_thatch', base='marl_brick', floor='ribwood', wood='spruce', furnish=False); room(g, 'grafts', 98, G + 1, 128, 106, 135, 128); g.mark('chest:shed', 105, G + 1, 133); posts(g, (3, 60), (-3, 70), (-3, 37), (3, 26), (-3, 14), (3, 2), (-3, -11), (-13, 58), *((round(49 * math.cos(i * math.pi / 10 + .16)), round(3 + 54 * math.sin(i * math.pi / 10 + .16))) for i in range(20)), (59, 45), (24, 52)); rails(g, (108, 0, 106, 128, 171, 126))
    ways(g, 'mulch')


@build('mulch_1', **MULCH)
def mulch_1(g):
    """Feet. Ten toes, like asparagus."""
    G = UG
    for s in (-1, 1):
        p, r = M_FOOT(s); limb(g, p, r, OLD, G - 2); g.sphere(UX + s * 20, G + 6, 108, 7.6, OLD)
        for i in range(5): t = UX + s * (13 + i * 4); limb(g, [(t, G + 2, 135), (t, G + 3 + (i == 0), 140 - abs(i - 1) * .8)], [2.6 if i == 0 else 1.9, 2.4 if i == 0 else 1.7], OLD, G - 1); g.set(t, G + 5 + (i == 0) * 2, 140 - abs(i - 1), 'tooth_tile_slab[type=bottom]')
        p, r = M_SHIN(s); limb(g, [p[0], (UX + s * 21, G + 20, 105)], [5.4, 3.6], OLD); cloud(g, UX + s * 21, G + 24, 105, 5, AUTUMN, seed=s + 3); cloud(g, UX + s * 24, G + 20, 100, 3, 'moss_leaves', seed=s)


@build('mulch_2', **MULCH)
def mulch_2(g):
    """Shins, knees, thighs: an arch on either side of the path."""
    G = UG
    for s in (-1, 1):
        cloud(g, UX + s * 21, G + 24, 105, 5, 'air'); cloud(g, UX + s * 24, G + 20, 100, 3, 'air'); p, r = M_SHIN(s); limb(g, p, r, OLD); p, r = M_THIGH(s); limb(g, p, r, OLD); g.sphere(UX + s * 24, G + 60, 92, 8.6, OLD); limb(g, [(UX + s * 20, G + 10, 104), (UX + s * 26, G + 34, 96), (UX + s * 28, G + 54, 90)], [2, 1.6, 2.2], OLD)
        for y in (G + 26, G + 44): cloud(g, UX + s * 26, y, 101 - (y - G) * .1, 3.4, AUTUMN, seed=y + s)
        cloud(g, UX + s * 25, G + 70, 92, 6, AUTUMN, seed=s + 9); cloud(g, UX + s * 19, G + 28, 60, 4, 'moss_leaves', seed=s + 5)
    # you may sit on his knee
    g.bridge((111, G + 62, 114), (91, G + 69, 95), 'ribwood', 3, 'ribwood_wall'); g.box(109, G + 62, 112, 113, G + 62, 117, 'ribwood')
    for t in range(21): k = t / 20; X, Y, Z = 111 - 20 * k, round(G + 62 + 7 * k), 114 - 19 * k; g.box(X - 1, Y + 2, Z - 1, X + 1, Y + 4, Z + 1, 'air')
    g.disc(88, G + 69, 92, 5, 'moss_block'); g.where(82, G + 70, 86, 94, G + 74, 98, lambda X, Y, Z: np.hypot(X - 88, Z - 92) < 5.8, 'air'); g.box(110, G + 63, 112, 113, G + 65, 116, 'air'); g.where(82, G + 70, 86, 94, G + 70, 98, lambda X, Y, Z: (abs(np.hypot(X - 88, Z - 92) - 4.8) < .55) & (X + Z < 185), 'ribwood_wall'); g.chair(86, G + 70, 92, 'east', 'ribwood'); g.set(86, G + 70, 89, LAMP)
    g.mark('point:mulch_knee', 88, G + 70, 90); g.mark('chest:grave', 85, G + 70, 94)


@build('mulch_3', **MULCH)
def mulch_3(g):
    """Hips, spine and ribs: a cathedral with somebody's home in it."""
    G = UG; F = G + 30
    g.sphere(UX, G + 11, 44, 20, OLD, squash=.62); g.where(UX - 16, G + 1, 40, UX + 16, G + 12, 74, lambda X, Y, Z: ((X - UX) / 9.5) ** 2 + ((Y - G) / 9.5) ** 2 < 1, 'air'); g.where(UX - 9, G, 40, UX + 9, G, 72, lambda X, Y, Z: abs(X - UX) < 9, 'tooth_tile')
    for s in (-1, 1): g.sphere(UX + s * 17, G + 14, 46, 9, OLD, squash=1.1); limb(g, [(UX + s * 12, G + 14, 38), (UX + s * 24, G + 24, 34)], [5, 3], OLD)
    limb(g, *M_SPINE, OLD)
    for i in range(9): y = G + 14 + i * 7; limb(g, [(UX, y, 32), (UX, y - 2, 25 + abs(i - 4) * .5)], [2.6, 1], OLD); limb(g, [(UX - 9, y, 36), (UX + 9, y, 36)], [1.4, 1.4], 'mossy_vertebra')
    # amber between the ribs, ribs, breastbone
    W = lambda Y: 21 + 5 * np.sin(np.clip((Y - F + 2) / 40, 0, 1) * math.pi); D = lambda Y: 19 + 3 * np.sin(np.clip((Y - F + 2) / 40, 0, 1) * math.pi); R = lambda X, Y, Z: ((X - UX) / W(Y)) ** 2 + ((Z - 54) / D(Y)) ** 2
    g.where(30, F, 28, 98, F + 41, 84, lambda X, Y, Z: R(X, Y, Z) < .82, 'air'); g.where(30, F, 28, 98, F, 84, lambda X, Y, Z: R(X, Y, Z) < 1, mix(('ribwood', 5), ('ribwood_log', 1)))
    g.where(30, F + 1, 28, 98, F + 38, 84, lambda X, Y, Z: (R(X, Y, Z) >= .82) & (R(X, Y, Z) < .98), lambda x, y, z: ('amber_glass', 'honey_glass', 'ember_glass', 'amber_glass', 'honey_glass')[(abs(x - UX) // 3 + (y - F) // 4 * 2 + z // 5) % 5])
    g.where(30, F + 39, 28, 98, F + 41, 84, lambda X, Y, Z: R(X, Y, Z) < .9 - (Y - F - 39) * .22, OLD)
    for i in range(7):
        y = F + 1 + i * 6.2; w, d = float(W(y)), float(D(y))
        for s in (-1, 1): limb(g, [(UX + s * math.sin(t) * w, y + 3 - 7 * t / 3.1, 54 - math.cos(t) * d) for t in (0.1, .5, .95, 1.4, 1.85, 2.3, 2.75, 3.1)], [2.2, 2.1, 2, 2, 1.9, 1.8, 1.6, 1.5], OLD)
    limb(g, [(UX, F - 1, 74), (UX, F + 20, 77), (UX, F + 37, 73)], [2.4, 2.8, 2.4], OLD); g.box(UX - 3, F + 1, 68, UX + 3, F + 1, 73, 'ribwood')
    # up the spine, then up his throat
    stairwell(g, UX, 38, G, F, door='south'); g.box(UX - 1, G + 1, 42, UX + 1, G + 3, 50, 'air'); g.box(UX - 1, G + 1, 42, UX + 1, G + 3, 50, 'air'); g.where(UX - 4, F + 1, 33, UX + 4, F + 6, 43, lambda X, Y, Z: np.hypot(X - UX, Z - 38) < 4, 'air'); g.arch(UX, F + 1, 42, 5, 5, 'long_bone', 'south', deep=2)
    g.spiral(UX, F + 1, 50, 3.4, 52, 'ribwood', pole='long_bone'); g.where(UX - 5, F + 39, 45, UX + 5, F + 52, 55, lambda X, Y, Z: (np.hypot(X - UX, Z - 50) > 4) & (np.hypot(X - UX, Z - 50) < 5.6), OLD); g.where(UX - 5, F + 39, 45, UX + 5, F + 41, 55, lambda X, Y, Z: np.hypot(X - UX, Z - 50) <= 4, 'air'); g.spiral(UX, F + 1, 50, 3.4, 52, 'ribwood', pole='long_bone')
    # his heart, and the house below it
    g.sphere(UX, F + 24, 63, 4.4, mix(('heartwood', 3), ('ember_glass', 2))); g.sphere(UX - 3, F + 27, 63, 2.8, 'heartwood'); g.sphere(UX + 3, F + 27, 63, 2.8, 'heartwood'); limb(g, [(UX, F + 28, 63), (UX + 2, F + 38, 58)], [1.3, .8], 'ribwood_log'); limb(g, [(UX - 3, F + 26, 62), (UX - 14, F + 32, 58)], [.9, .6], 'ribwood_log'); limb(g, [(UX + 4, F + 22, 62), (UX + 15, F + 16, 60)], [.9, .6], 'ribwood_log')
    g.bed(UX - 14, F + 1, 60, 'south', 'orange', side=False); g.bed(UX - 12, F + 1, 60, 'south', 'yellow', side=False); g.box(UX - 9, F + 1, 58, UX - 5, F + 1, 63, 'orange_carpet')
    for i, b in enumerate(('crafting_table', 'smithing_table', 'barrel[facing=up]', 'barrel[facing=up]', 'furnace[facing=west]', 'smoker[facing=west]')): g.set(UX + 15 - (i > 3), F + 1, 50 + i * 2, b)
    g.table(UX + 8, F + 1, 62, 2, 2, 'ribwood'); g.shelf(UX + 9, F + 1, 40, 5, 3, 'south'); g.set(UX - 12, F + 1, 46, 'bone_bed'); g.set(UX - 15, F + 1, 50, 'enchanting_table')
    for a, b in ((-13, 48), (13, 47), (-9, 66), (9, 67)): g.box(UX + a, F + 6, b, UX + a, F + 38, b, 'chain'); g.set(UX + a, F + 5, b, 'jaw_lantern')
    for a, b in ((-16, 54), (17, 58)): g.set(UX + a, F + 1, b, 'potted_oak_sapling')
    g.mark('point:mulch_ribs', UX, F + 1, 58); g.mark('chest:pantry', UX + 10, F + 1, 44); g.mark('sign:Whoever sleeps here: he likes it if you say goodnight. Teasel', UX - 10, F + 1, 57)
    for i in range(8): a = i * .8; cloud(g, UX + math.cos(a) * 24, F + 4 + i * 4, 50 + math.sin(a) * 18, 3, AUTUMN, seed=i) if math.sin(a) < .3 else None
    glow(g, UX - 5, G, 47, UX + 5, 72, 5)
    rails(g, (58, F + 6, 44, 70, F + 38, 56))
    ways(g, 'mulch_3')


def face(g, m, k=0):
    x, y, z, rx, ry, rz = M_HEAD; return lambda X, Y, Z: ((X - x) / (rx + k)) ** 2 + ((Y - y) / (ry + k)) ** 2 + ((Z - z) / (rz + k)) ** 2


@build('mulch_4', **MULCH)
def mulch_4(g):
    """Shoulders, arms round his knees, and a head to rest on them."""
    G = UG; x, y, z, rx, ry, rz = M_HEAD; d = face(g, None)
    for s in (-1, 1):
        limb(g, [(UX, G + 71, 44), (UX + s * 18, G + 74, 48), (UX + s * 33, G + 70, 46)], [4, 3.4, 5], OLD); g.sphere(UX + s * 33, G + 70, 46, 7.6, OLD); p, r = M_ARM(s); limb(g, p, r, OLD); g.sphere(*p[2], 6.4, OLD)
        for i in range(4): limb(g, [(UX + s * 11, G + 51 - i * 3.4, 113), (UX + s * 3, G + 51 - i * 3.4, 115.5), (UX - s * 5, G + 50 - i * 3.4, 114)], [1.9, 1.7, 1.4], OLD)
        limb(g, [(UX + s * 40, G + 40, 88), (UX + s * 34, G + 38, 100), (UX + s * 24, G + 41, 107)], [1.8, 1.6, 1.8], OLD); cloud(g, UX + s * 34, G + 79, 44, 6, AUTUMN, seed=s + 21); cloud(g, UX + s * 41, G + 50, 84, 4, AUTUMN, seed=s + 25)
    g.where(x - rx, y - ry, z - rz, x + rx, y + ry, z + rz, lambda *a: d(*a) <= 1.01, OLD)
    limb(g, [(x - 13, y - 17, z + 14), (x, y - 20, z + 22), (x + 13, y - 17, z + 14)], [6, 6, 6], OLD); limb(g, [(x - 20, y + 5, z + 15), (x, y + 8, z + 24), (x + 20, y + 5, z + 15)], [3, 2.6, 3], OLD)
    c = lambda X, Y, Z, k=0: ((X - x) / (rx - 3)) ** 2 + ((Y - y) / (ry - 3)) ** 2 + ((Z - z) / (rz - 3)) ** 2; F = y - 14
    g.where(x - rx, F + 1, z - rz, x + rx, y + ry, z + rz, lambda *a: c(*a) <= 1, 'air'); g.where(x - rx, F, z - rz, x + rx, F, z + rz, lambda *a: c(*a) <= 1, mix(('ribwood', 4), ('moss_block', 1)))
    for s in (-1, 1): g.where(x + s * 11 - 8, y - 9, z + 12, x + s * 11 + 8, y + 7, z + 30, lambda X, Y, Z: (X - x - s * 11) ** 2 + (Y - y + 1) ** 2 <= 47, 'air'); g.ring(x + s * 11, y - 1, z + 19, 7.6, 'long_bone', axis='z')
    g.where(x - 3, y - 11, z + 16, x + 3, y - 5, z + 30, lambda X, Y, Z: (abs(X - x) <= (Y - y + 11) * -.5 + 3), 'air'); [g.box(x + t, y - 18 + abs(t) // 5, z + 24 - abs(t) // 3, x + t + 1, y - 15 + abs(t) // 5, z + 26 - abs(t) // 3, 'tooth_tile') for t in range(-12, 12, 3)]
    # inside: the throat stair goes on, up to the crown
    shaft(g, x, 50, G + 30, y + ry, 3.4)
    for s in (-1, 1): g.chair(x + s * 9, F + 1, z + 12, 'south', 'ribwood'); g.chair(x + s * 13, F + 1, z + 12, 'south', 'ribwood'); [hang(g, x + a, t := int(y + 21 * math.sqrt(1 - (a / 23) ** 2 - (b / 22) ** 2)), z + b, t - F - 5, 'jaw_lantern') for a, b in ((s * 11, -8), (s * 11, 6), (-2, 9) if s < 0 else (6, -3))]; g.shelf(x + s * 17, F + 1, z - 8, 3, 3, 'south')
    g.box(x - 6, F + 1, z + 2, x + 6, F + 1, z + 8, 'yellow_carpet'); g.set(x, F + 2, z + 5, 'air'); g.mark('point:mulch_skull', x, F + 1, z + 6); g.mark('chest:mulch_head', x - 12, F + 1, z - 4); g.mark('item:small_row', x + 14, F + 1, z - 4); g.mark('sign:He has not thought anything yet. It is very peaceful in here.', x + 4, F + 1, z + 10)
    # the crown: a clearing on top of somebody's head, with one small tree
    T = y + ry; g.where(x - 14, T - 5, z - 14, x + 14, T, z + 14, lambda X, Y, Z: (np.hypot(X - x, Z - z) < 13.4) & (np.hypot(X - x, Z - 50) > 3.8), mix(('moss_block', 3), ('grass_block', 2))); g.where(x - 14, T + 1, z - 14, x + 14, T + 5, z + 14, lambda X, Y, Z: np.hypot(X - x, Z - z) < 12, 'air')
    limb(g, [(x + 3, T, z + 1), (x + 3, T + 9, z), (x + 1, T + 14, z - 1)], [1.6, 1.1, .7], 'ribwood_log')
    for a, b, h, r in ((3, 0, 17, 7), (-4, 3, 14, 5), (9, -4, 14, 5), (5, 6, 13, 4)): cloud(g, x + a, T + h, z + b, r, AUTUMN, seed=a + 40)
    for i in range(30): a, r = i * 2.4, 4 + i % 8; g.free(X := math.floor(x + math.cos(a) * r), T, Z := math.floor(z + math.sin(a) * r)) or g.soft(X, T + 1, Z, ('oxeye_daisy', 'poppy', 'rosemary', 'leaf_litter', 'short_grass')[i % 5])
    g.chair(x - 6, T + 1, z + 7, 'south', 'ribwood'); g.set(x - 8, T + 1, z + 7, LAMP); g.mark('point:mulch_crown', x - 5, T + 1, z + 5); g.mark('chest:mulch_crown', x + 8, T + 1, z - 3)
    rails(g, (x - 14, G + 36, z - 28, x + 14, T + 1, z + 14), ('ribwood', 'moss_block', 'grass_block'))
    ways(g, 'mulch_4')


@build('mulch_5', **MULCH)
def mulch_5(g):
    """Awake: hide, hair, cheeks, and two eyes that have never seen anything before."""
    G = UG; x, y, z, rx, ry, rz = M_HEAD; d0, d1 = face(g, None), face(g, None, 2.2)
    for s in (-1, 1):
        for i, f in enumerate((M_FOOT, M_SHIN, M_THIGH, M_ARM)): shell(g, *f(s), HIDE, seed=s * 7 + i * 13)
        for i in range(5): t = UX + s * (13 + i * 4); g.disc(t, G + 6 + (i == 0), 138, 1, 'giant_hide_pale')
    eye = lambda X, Y, s: np.hypot(X - x - s * 11, Y - y + 1); front = lambda X, Y, Z: Z > z + 6
    g.where(x - 30, y - 28, z - 29, x + 30, y + 27, z + 29, lambda X, Y, Z: (d0(X, Y, Z) > 1.01) & (d1(X, Y, Z) <= 1) & (Y < y + ry - 3) & (np.hypot(X - x, Z - 50) > 3.9) & ~(front(X, Y, Z) & ((eye(X, Y, 1) < 7.4) | (eye(X, Y, -1) < 7.4))) & ~(front(X, Y, Z) & (abs(X - x) < 12) & (abs(Y - y + 17 - ((X - x) / 7) ** 2 * .9) < 1.6)), HIDE)
    limb(g, [(x - 13, y - 21, z + 15), (x, y - 24, z + 23), (x + 13, y - 21, z + 15)], [4, 4, 4], HIDE); g.sphere(x, y - 7, z + 27, 3.4, 'giant_cheek'); g.sphere(x, y - 6, z + 28, 2, 'giant_hide_pale')
    for s in (-1, 1):
        g.where(x + s * 11 - 8, y - 9, z + 10, x + s * 11 + 8, y + 7, z + 30, lambda X, Y, Z: ((X - x - s * 11) ** 2 + (Y - y + 1) ** 2 + ((Z - z - 14) * 1.05) ** 2 <= 50) & ((X - x - s * 11) ** 2 + (Y - y + 1) ** 2 + ((Z - z - 14) * 1.05) ** 2 > 30), lambda X, Y, Z: 'black_stained_glass' if (r := math.hypot(X - x - s * 10, Y - y + 1.4)) < 2.3 else 'ember_glass' if r < 3.4 else 'amber_glass' if r < 5 else 'tooth_tile')
        g.set(x + s * 10 + 2, y + 1, z + 21, 'sea_lantern'); g.set(x + s * 10 + 1, y + 1, z + 21, 'sea_lantern'); g.sphere(x + s * 19, y - 9, z + 15, 4, 'giant_cheek'); limb(g, [(x + s * 5, y + 8, z + 25), (x + s * 12, y + 10, z + 23), (x + s * 19, y + 7, z + 17)], [1.7, 2, 1.4], 'rust_leaves')
        limb(g, [(x + s * 25, y - 6, z - 2), (x + s * 30, y, z - 3), (x + s * 27, y + 7, z - 2)], [3, 3.4, 2.2], HIDE)
    for i in range(26):
        a = i * 2.39996; r = 13 + i % 5 * 2.6; X, Z = x + math.cos(a) * r, z - 3 + math.sin(a) * r * .95
        if math.sin(a) > .75 and i % 2 or math.hypot(X - x, Z - 50) < 10: continue
        cloud(g, X, y + ry - 2 - (r - 13) * .75, Z, 4 + i % 3, AUTUMN, seed=i + 60)
    for i in range(6): cloud(g, x + (i - 2.5) * 7, y + 6 - abs(i - 2.5) * 3, z - 25, 4.6, AUTUMN, seed=i + 90)
    T = y + ry; g.where(x - 13, T + 1, z - 13, x + 13, T + 4, z + 12, lambda X, Y, Z: (np.hypot(X - x, Z - z) < 9.5) & (np.hypot(X - x - 3, Z - z) > 2.4), 'air'); g.mark('point:mulch_awake', x - 5, T + 1, z + 5)


# --- small places, anywhere -------------------------------------------------------------------------------------------
@build('fossil_bed', size=(22, 16, 18), base=(11, 5, 9))
def fossil_bed(g):
    land(g, lambda X, Z: np.where(np.hypot((X - 11) / 10.5, (Z - 9) / 8.5) < 1, 5 - 3 * np.clip(1.3 - np.hypot((X - 11) / 9, (Z - 9) / 7) * 1.3, 0, .99), np.nan), top=mix(('marl', 3), ('black_loam', 2), ('gravel', 1)), deep=2, clear=6)
    for i in range(4): rib(g, 6 + i * 3, 2, 9, 5, 7, .7, OLD)
    g.sphere(17, 4, 9, 2.4, OLD); g.lamp_post(3, 6, 15, 2, 'ribwood_wall', LAMP, None); g.set(11, 3, 9, 'bone_bed'); g.crates(4, 6, 3, 3); g.mark('chest:grave', 14, 4, 12); g.mark('mob:wrong_bone', 8, 4, 6)


@build('potting_shed', size=(17, 15, 15), base=(8, 2, 7))
def potting_shed(g):
    g.house(3, 2, 3, 12, 10, h=3, wall='ribwood', frame='ribwood_log', roof='leaf_thatch', base='marl_brick', floor='ribwood', wood='spruce', furnish=False); room(g, 'grafts', 3, 3, 3, 12, 10, 3); g.crates(4, 3, 8, 3, spread=0); g.garden(13, 2, 2, 16, 12, ('rosemary', 'fern', 'poppy'), 'black_loam'); g.set(1, 3, 6, 'bone_bed'); g.set(1, 2, 6, 'black_loam'); g.mark('chest:shed', 10, 3, 5); g.mark('mob:robin', 6, 3, 13)


@build('overgrown_shrine', size=(17, 18, 17), base=(8, 2, 8))
def overgrown_shrine(g):
    g.disc(8, 2, 8, 7, mix(('tooth_tile', 3), ('moss_block', 2), ('marl', 2)))
    for i in range(6): a = i * math.pi / 3; x, z = 8 + math.cos(a) * 6, 8 + math.sin(a) * 6; limb(g, [(x, 2, z), (x, 8 + i % 3, z)], [.9, .6], OLD); i % 2 or cloud(g, round(x), 10, round(z), 2.4, 'rust_leaves', seed=i)
    skull(g, 9, 2, 8, 4, 4, 4, inside=None, eyes=LAMP); g.set(4, 3, 8, 'tooth_tile_wall'); g.set(4, 4, 8, 'candle[candles=3,lit=true]'); g.mark('chest:grave', 3, 3, 10); g.mark('sign:He carried a town called Little Haste for eleven hundred miles and complained about it once.', 4, 3, 6); g.mark('mob:hollow', 13, 3, 13)


@build('footprint_pond', size=(24, 8, 14), base=(12, 4, 7))
def footprint_pond(g):
    land(g, lambda X, Z: np.where(((X - 12) / 11.5) ** 2 + ((Z - 7) / 6.6) ** 2 < 1, 4, np.nan), deep=3, clear=2); g.where(3, 2, 2, 19, 4, 12, lambda X, Y, Z: ((X - 11) / 7.5) ** 2 + ((Z - 7) / (4.2 + (X - 11) * .1)) ** 2 < 1, 'water'); g.where(3, 1, 2, 19, 1, 12, lambda X, Y, Z: True, 'clay')
    for i in range(5): g.disc(20, 4, 3 + i * 2, .6 + (i == 0), 'water')
    for x, z in ((2, 7), (6, 12), (15, 1), (8, 1)): g.soft(x, 5, z, 'fern')
    g.set(9, 5, 6, 'lily_pad'); g.mark('chest:pond', 12, 5, 12); g.mark('mob:echo_heron', 21, 5, 1)


@build('beetle_mound', size=(18, 14, 18), base=(9, 3, 9))
def beetle_mound(g):
    g.dome(9, 3, 9, 7, LOAM, t=2, h=8); g.disc(9, 3, 9, 7, 'black_loam'); g.arch(9, 4, 16, 3, 3, 'ribwood_log', 'south', deep=4); g.set(9, 9, 9, LAMP)
    for a in range(6): g.soft(round(9 + math.cos(a) * 4), 4, round(9 + math.sin(a) * 4), ('heap_cap', 'brown_mushroom', 'skeleton_skull')[a % 3])
    g.mark('chest:grave', 9, 4, 5); g.mark('mob:mite', 9, 4, 9); g.mark('mob:marrow_grub', 7, 4, 10)


@build('skull_hive', size=(20, 18, 18), base=(10, 3, 9))
def skull_hive(g):
    skull(g, 11, 3, 9, 8, 8, 7.5, t=2, floor='moss_block'); g.arch(3, 4, 9, 3, 4, None, 'west', deep=4); g.box(1, 3, 8, 5, 3, 10, 'moss_block')
    for x, z in ((11, 6), (14, 10), (9, 12)): g.box(x, 11, z, x, 13, z, 'honeycomb_block')
    g.set(11, next(y for y in range(6, 20) if not g.free(11, y, 9)) - 1, 9, LAMP); g.mark('chest:skull', 15, 4, 9); g.mark('mob:skull_bees', 11, 5, 9); g.soft(13, 4, 6, 'heap_cap')


# --- small places with something under them -----------------------------------------------------------------------------
def crypt(g, rooms, y, wall=None, m='tooth_tile'):
    """Rooms (x0, z0, x1, z1) at floor y, each joined to the next by a short passage."""
    wall = wall or weather('marl_brick', 'marl', 'mossy_cobblestone')
    for x0, z0, x1, z1 in rooms: g.hollow(x0, y, z0, x1, y + 6, z1, wall, floor=m, roof=wall)
    for (a, b, c, d), (p, q, r, s) in zip(rooms, rooms[1:]):
        x, z, X, Z = (a + c) // 2, (b + d) // 2, (p + r) // 2, (q + s) // 2
        for (u, v), (w, t) in (((x, z), (X, z)), ((X, z), (X, Z))):
            u, w, v, t = min(u, w), max(u, w), min(v, t), max(v, t); g.where(u - 2, y, v - 2, w + 2, y + 4, t + 2, lambda A, B, C: True, lambda A, B, C: wall if g.get(A, B, C) is None else None) if False else None
            for A in range(u - 2, w + 3):
                for C in range(v - 2, t + 3):
                    for B in range(y, y + 5):
                        if g.get(A, B, C) is None: g.set(A, B, C, wall)
            g.box(u - 1, y + 1, v - 1, w + 1, y + 3, t + 1, 'air'); g.box(u - 1, y, v - 1, w + 1, y, t + 1, m)
    for x0, z0, x1, z1 in rooms: g.set((x0 + x1) // 2, y + 5, (z0 + z1) // 2, 'jaw_lantern'); g.soft(x0 + 1, y + 1, z0 + 1, 'heap_cap'); g.soft(x1 - 1, y + 1, z0 + 1, 'cobweb')


@build('lantern_jaw', size=(34, 34, 40), base=(16, 16, 12))
def lantern_jaw(g):
    """A head that is only out to the nose. The rest of its thoughts are downstairs."""
    G = 16; land(g, lambda X, Z: np.where(((X - 16) / 15.5) ** 2 + ((Z - 13) / 12.5) ** 2 < 1, G, np.nan), deep=4, clear=3); head(g, 16, G - 3, 13, 10, 'north', (3,), eyes='amber_glass'); g.box(14, G + 1, 1, 18, G + 3, 5, 'air'); g.box(14, G, 0, 18, G, 9, 'tooth_tile')
    crypt(g, [(3, 26, 13, 35), (18, 26, 30, 36)], 3); g.where(12, 3, 13, 20, 16, 21, lambda X, Y, Z: abs(np.hypot(X - 16, Z - 17) - 3.9) < .6, 'marl_brick'); g.box(15, 4, 20, 17, 6, 26, 'air'); g.box(14, 3, 20, 18, 3, 26, 'tooth_tile'); g.box(13, 4, 24, 15, 6, 30, 'air'); g.box(12, 3, 24, 16, 3, 30, 'tooth_tile'); g.box(12, 7, 20, 18, 7, 30, 'marl_brick'); g.box(14, 4, 20, 14, 6, 23, 'marl_brick'); g.box(18, 4, 20, 18, 6, 25, 'marl_brick'); shaft(g, 16, 17, 3, G, 3)
    g.mark('mob:wrong_bone', 8, 4, 30); g.mark('mob:skull_choir', 24, 4, 31); g.mark('chest:undercroft', 28, 4, 34); g.mark('chest:grave', 5, 4, 33); g.mark('sign:Mind your head. We minded ours.', 12, G + 1, 2); bone_tree_at(g, 27, G + 1, 12, 7, 'ember_leaves')


@build('root_cellar', size=(38, 30, 34), base=(12, 17, 12))
def root_cellar(g):
    """A well that has given up on water."""
    G = 17; land(g, lambda X, Z: np.where(np.hypot(X - 12, Z - 12) < 11, G, np.nan), deep=3, clear=6); g.cyl(12, G, 12, 4, 3, 'marl_brick', t=1); g.disc(12, G, 12, 3, 'air')
    for x, z in ((9, 9), (15, 9), (9, 15), (15, 15)): g.box(x, G + 3, z, x, G + 6, z, 'ribwood_log')
    g.gable(8, G + 7, 9, 16, 15, 'leaf_thatch', 'x'); g.cyl(12, 3, 12, 4, 15, 'marl_brick', t=1); g.cyl(12, 4, 12, 3, 14, 'air'); g.disc(12, 3, 12, 3, 'black_loam'); g.box(8, G + 1, 11, 9, G + 3, 13, 'air')
    crypt(g, [(7, 7, 17, 17), (22, 6, 34, 15), (22, 20, 33, 31), (6, 21, 17, 31)], 3); shaft(g, 12, 12, 3, G, 2.6, ring=False); g.box(8, G, 11, 9, G, 13, 'marl_brick')
    for x in range(23, 34, 3): g.box(x, 4, 7, x, 6, 7, 'barrel[facing=up]'); g.soft(x, 4, 30, 'hay_block')
    for x, z in ((28, 26), (11, 27), (26, 10)): limb(g, [(x, 8, z), (x + 1, 6, z), (x + 3, 4, z + 1)], [1.2, .9, .6], 'ribwood_log')
    g.mark('mob:bindweed', 28, 4, 11); g.mark('mob:puffcap', 28, 4, 24); g.mark('mob:marrow_grub', 12, 4, 25); g.mark('chest:undercroft', 8, 4, 29); g.mark('chest:shed', 32, 4, 13); g.mark('sign:TURNIPS. Then, under it: they were not turnips.', 24, 4, 14); g.mark('item:doorknob', 31, 4, 29)


@build('choir_crypt', size=(36, 40, 44), base=(18, 16, 14))
def choir_crypt(g):
    """A chapel no bigger than a cart shed, with a very large cellar."""
    G = 16; land(g, lambda X, Z: np.where(((X - 18) / 13) ** 2 + ((Z - 14) / 13.5) ** 2 < 1, G, np.nan), deep=3, clear=5); g.box(13, G, 5, 23, G, 23, 'tooth_tile')
    for i in range(5): nave_rib(g, 18, G - 1, 5 + i * 4, 7, 17, 1, OLD, a1=80)
    q = lambda X, Y: np.hypot((X - 18) / 7, (Y - G - 2.8) / 13.2); g.where(9, G + 4, 6, 27, G + 17, 21, lambda X, Y, Z: abs(q(X, Y) - 1) < .075, lambda x, y, z: ('amber_glass', 'honey_glass', 'ember_glass')[(x + y + z // 2) % 3])
    g.box(15, G + 1, 4, 21, G + 2, 4, 'ribwood'); g.set(18, G + 3, 4, 'candle[candles=4,lit=true]'); g.set(16, G + 3, 4, 'skeleton_skull'); g.set(20, G + 3, 4, 'skeleton_skull'); hang(g, 18, G + 15, 12, 7, 'jaw_lantern')
    for z in (12, 15): [g.set(x, G + 1, z, 'ribwood_stairs[facing=north]') for x in (13, 14, 22, 23)]
    crypt(g, [(13, 14, 23, 24), (4, 28, 14, 40), (20, 28, 32, 41)], 3); g.cyl(18, 9, 19, 3, 7, 'marl_brick', t=1); shaft(g, 18, 19, 3, G, 2.6)
    for x in range(21, 32, 2): g.box(x, 4, 40, x, 5 + x % 3, 40, 'long_bone')
    g.mark('mob:skull_choir', 26, 4, 34); g.mark('mob:hollow', 9, 4, 34); g.mark('chest:undercroft', 30, 4, 36); g.mark('chest:grave', 6, 4, 38); g.mark('sign:Choir practice Tuesdays. The basses are downstairs and prefer to be asked.', 14, G + 1, 25)


@build('tooth_henge', size=(30, 16, 30), base=(15, 3, 15))
def tooth_henge(g):
    G = 3; land(g, lambda X, Z: np.where(np.hypot(X - 15, Z - 15) < 14.5, G, np.nan), deep=3, clear=8)
    for i in range(9):
        a = i * math.pi * 2 / 9; x, z = 15 + math.cos(a) * 11, 15 + math.sin(a) * 11; h = 6 + i % 3
        if i == 6: limb(g, [(x, G + 1, z), (x - math.cos(a) * 6, G + 1, z - math.sin(a) * 6)], [2, 1.4], mix(('tooth_tile', 4), ('weathered_bone', 1))); continue
        limb(g, [(x, G, z), (x, G + h, z)], [2, 1.7], mix(('tooth_tile', 5), ('weathered_bone', 1))); g.set(x, G + h + 2, z, 'moss_block')
    g.disc(15, G, 15, 4, ROAD); g.set(15, G + 1, 15, 'campfire[lit=true]'); g.mark('sign:Scholars agree that it measures the sun, the seasons, or somebody\'s smile.', 17, G + 1, 13); g.mark('chest:skull', 15, G + 1, 19); g.mark('mob:skullet', 12, G + 1, 12)


@build('giants_picnic', size=(44, 26, 36), base=(22, 2, 18))
def giants_picnic(g):
    """Laid for one. He never came back to it. Neither did the pudding."""
    G = 2; T = G + 12; g.box(4, T, 5, 40, T + 1, 31, 'ribwood')
    for x, z in ((7, 8), (37, 8), (7, 28), (37, 28)): limb(g, [(x, G - 1, z), (x, T, z)], [2, 1.5], 'ribwood_log')
    g.box(10, T + 2, 5, 34, T + 2, 31, 'white_carpet'); g.where(10, T + 2, 5, 34, T + 2, 31, lambda X, Y, Z: (X // 3 + Z // 3) % 2 == 0, 'orange_carpet'); g.cyl(22, T + 2, 18, 8, 1, 'tooth_tile'); g.cyl(22, T + 3, 18, 8, 1, 'tooth_tile_slab[type=bottom]', t=1); g.sphere(22, T + 3, 18, 4.6, mix(('brown_mushroom_block', 3), ('hay_block', 1)), squash=.7); g.set(22, T + 7, 18, 'red_mushroom_block')
    for i, z in enumerate((10, 26)): g.box(33 - i, T + 3, 11 if i else 9, 33 - i, T + 3, 24, 'giantiron_block_slab[type=bottom]') if i else [g.box(11, T + 3, 10, 11, T + 3, 25, 'giantiron_block_slab[type=bottom]'), [g.box(9 + k, T + 3, 6, 9 + k, T + 3, 9, 'giantiron_block_slab[type=bottom]') for k in (0, 2, 4)]]
    g.cyl(36, T + 2, 10, 3, 6, 'marl_brick', t=1); g.disc(36, T + 6, 10, 2, 'water'); g.box(39, T + 4, 10, 40, T + 6, 10, 'marl_brick'); shaft(g, 5, 18, G, T + 1, 2.6, pole='ribwood_log')
    g.mark('chest:pantry', 14, T + 3, 25); g.mark('mob:mite', 28, T + 3, 14); g.mark('sign:You are late, says the note. It has been six hundred years. It is still a bit true.', 14, T + 3, 28); g.mark('mob:robin:2', 16, T + 3, 12)


@build('holding_hand', size=(32, 44, 32), base=(16, 4, 16))
def holding_hand(g):
    """An arm out of a hill, with somebody's cottage in the palm. The door still works."""
    G = 4; g.sphere(16, G - 3, 16, 9, TURF, squash=.6); limb(g, [(16, G - 2, 16), (17, G + 10, 16), (16, G + 20, 16)], [5, 4, 4.6], OLD); g.where(4, G + 18, 4, 28, G + 23, 28, lambda X, Y, Z: np.hypot(X - 16, Z - 16) < 8.4 - (G + 23 - Y) * .8, OLD); g.disc(16, G + 23, 16, 8, 'moss_block'); g.box(8, G + 24, 8, 24, G + 30, 24, 'air')
    for a, l in ((200, 13), (235, 16), (270, 17), (305, 15), (90, 9)): c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); limb(g, [(16 + c * 8, G + 22, 16 + s * 8), (16 + c * 12, G + 22 + l * .5, 16 + s * 12), (16 + c * 10, G + 22 + l, 16 + s * 10)], [1.9, 1.6, 1.1], OLD)
    g.house(12, G + 23, 8, 19, 13, h=3, wall='tooth_tile', frame='ribwood_log', roof='leaf_thatch', base='marl_brick', floor='ribwood', door='south', wood='spruce'); shaft(g, 16, 17, G + 1, G + 23, 2.4); g.box(6, G + 2, 16, 13, G + 4, 18, 'air'); g.set(14, G + 4, 15, 'jaw_lantern')
    g.mark('chest:skull', 17, G + 24, 10); g.mark('sign:BACK SOON. It is the date that is worrying.', 18, G + 24, 14); cloud(g, 8, G + 34, 8, 3, AUTUMN, seed=2); cloud(g, 24, G + 30, 9, 3, AUTUMN, seed=3)


@build('kite_tree', size=(26, 44, 26), base=(13, 2, 13))
def kite_tree(g):
    """The tallest tree for a mile, and what the wind put in it."""
    G = 2; tall_tree_at(g, 13, G, 13, 26, AUTUMN); g.fill([(20 + a, G + 24 + b, 13) for a in range(-3, 4) for b in range(-4, 5) if abs(a) / 3.2 + abs(b) / 4.4 <= 1], lambda x, y, z: 'red_wool' if (x > 20) == (y > G + 24) else 'white_wool'); g.box(20, G + 12, 13, 20, G + 19, 13, 'chain')
    g.disc(13, G + 27, 13, 5, 'ribwood'); g.where(8, G + 28, 8, 18, G + 31, 18, lambda X, Y, Z: np.hypot(X - 13, Z - 13) < 5.4, 'air'); wind(g, 13, 13, G, G + 27, 2.2, 4); g.mark('chest:nest', 15, G + 28, 13); g.mark('mob:pickbone', 12, G + 28, 12); g.mark('sign:Wick\'s kite. Do not tell Teasel how high.', 5, G + 1, 5); g.set(5, G, 5, 'moss_block')


# --- what the land grows ----------------------------------------------------------------------------------------------
@prefab('bone_tree', (13, 18, 13))
def bone_tree(g): bone_tree_at(g, 6, 1, 6, 11, mix(('rust_leaves', 5), ('leaf_thatch', 1)))
@prefab('bone_tree_green', (11, 15, 11))
def bone_tree_green(g): bone_tree_at(g, 5, 1, 5, 8, 'moss_leaves')
@prefab('bone_tree_gold', (13, 19, 13))
def bone_tree_gold(g): bone_tree_at(g, 6, 1, 6, 12, mix(('gold_leaves', 5), ('ember_leaves', 2)))
@prefab('fruit_tree', (11, 14, 11))
def fruit_tree(g): fruit_at(g, 5, 1, 5, 8)
@prefab('tall_bone_tree', (25, 32, 25))
def tall_bone_tree(g): tall_tree_at(g, 12, 1, 12, 21, AUTUMN)
@prefab('shin_post', (7, 16, 7))
def shin_post(g): limb(g, [(3, 0, 3), (3, 5, 3), (3, 10, 3)], [1.6, .9, 1.5], OLD); cloud(g, 3, 12, 3, 3, 'rust_leaves')
@prefab('rib_arch', (5, 14, 19))
def rib_arch(g): rib(g, 2, 0, 9, 7, 12, 1.1, OLD); cloud(g, 2, 11, 5, 2, 'moss_leaves')
@prefab('dead_rib', (5, 10, 7))
def dead_rib(g): limb(g, [(2, 0, 1), (2, 5, 2), (2, 8, 5)], [1.1, .9, .5], OLD)
@prefab('hand_up', (13, 14, 9))
def hand_up(g):
    limb(g, [(6, 0, 4), (6, 5, 4)], [1.8, 2.4], OLD)
    for i, (x, l) in enumerate(((2, 4), (4, 7), (6, 8), (8, 7), (11, 3))): limb(g, [(6 + (x - 6) * .5, 6, 4), (x, 6 + l * .6, 4 - i % 2), (x, 5 + l, 5)], [.9, .8, .6], OLD)
@prefab('vertebra_rock', (9, 6, 7))
def vertebra_rock(g): g.sphere(4, 1, 3, 2.6, 'mossy_vertebra', squash=.9); limb(g, [(1, 1, 3), (7, 1, 3)], [1, 1], OLD); limb(g, [(4, 2, 3), (4, 4, 3)], [1, .6], OLD)
@prefab('seedling_bone', (5, 7, 5))
def seedling_bone(g): g.disc(2, 0, 2, 1, 'black_loam'); g.box(2, 1, 2, 2, 2, 2, 'long_bone'); g.set(2, 3, 2, 'weathered_bone_wall'); cloud(g, 2, 4, 2, 1.8, 'moss_leaves')
@prefab('garden_wall', (13, 5, 5))
def garden_wall(g): g.box(0, 0, 2, 12, 2, 2, WALL); g.box(0, 3, 2, 12, 3, 2, 'bone_shingle_slab[type=bottom]'); g.box(5, 1, 2, 7, 4, 2, 'air'); g.box(1, 0, 3, 11, 0, 4, 'black_loam'); [g.set(x, 1, 3, 'rosemary' if x % 3 else 'fern') for x in range(1, 12, 2)]
@prefab('cabbage_row', (9, 3, 5))
def cabbage_row(g): [(g.box(0, 0, z, 8, 0, z, 'farmland[moisture=7]'), [g.set(x, 1, z, 'potatoes[age=7]' if z else 'carrots[age=7]') for x in range(9)]) for z in (0, 2, 4)]
@prefab('heap_mushroom', (9, 11, 9))
def heap_mushroom(g): g.box(4, 0, 4, 4, 6, 4, 'mushroom_stem'); g.dome(4, 6, 4, 4, 'red_mushroom_block', h=3, inside=None); g.disc(4, 6, 4, 3, 'air'); g.set(4, 6, 4, 'shroomlight')
@prefab('steam_vent', (7, 4, 7))
def steam_vent(g): g.sphere(3, 0, 3, 3, LOAM, squash=.6); g.set(3, 1, 3, 'hay_block'); g.set(3, 2, 3, 'campfire[lit=true]')
@prefab('beetle_husk', (9, 5, 7))
def beetle_husk(g): g.sphere(4, 0, 3, 3.4, mix(('black_terracotta', 5), ('orange_terracotta', 1)), t=1, squash=.8, inside='air'); g.box(4, 0, 0, 4, 3, 1, 'air')
@prefab('milestone', (3, 4, 3))
def milestone(g): g.box(1, 0, 1, 1, 1, 1, 'tooth_tile'); g.set(1, 2, 1, 'tooth_tile_slab[type=bottom]'); g.set(0, 1, 1, 'grave_moss')
@prefab('old_harness', (9, 6, 5))
def old_harness(g): limb(g, [(0, 0, 2), (4, 3, 2), (8, 0, 2)], [.6, .8, .6], 'ribwood_log'); g.set(4, 2, 2, 'air'); g.set(4, 1, 2, 'chain'); g.set(4, 0, 2, 'iron_block')
@prefab('wheat_clump', (5, 2, 5))
def wheat_clump(g): g.disc(2, 0, 2, 2, 'farmland[moisture=7]'); g.disc(2, 1, 2, 2, mix(('wheat[age=7]', 3), ('wheat[age=5]', 2)))


# --- where everything lies --------------------------------------------------------------------------------------------
site('marl', 'Overwinter, in the ribs of Marl', 190, 170, icon='tower', known=True, safe=True, hint='A village in a ribcage, under an arm that holds nothing. You can see the arm from everywhere.')
site('mulch', 'The Biggest Bed', 150, 100, icon='tree', known=True, safe=True, hint='An enormous bed for a very small seed. There is a growth chart beside it, and it is optimistic.')
site('lantern_head', 'Lantern Head', 330, 225, icon='house', safe=True, hint='Three skulls on top of each other, and a town in all of them. Somebody should light the eyes.')
site('long_back', 'The Long Back', 430, 132, icon='tower', hint='A giant fell across a gorge and stayed. People walk over his spine and look up at the light in his ribs.')
site('alley', 'The Alley', 370, 55, icon='star', hint='Skittles. The pins are shins and the ball used to have opinions.')
site('winnow', 'Winnow', 330, 350, icon='tree', hint='Seven ribs on a hill, one broken. When there is wind he plays six notes.')
site('long_room', 'The Long Room', 470, 290, pad=44, icon='house', safe=True, hint='A glasshouse with sixty chairs in rows, all facing one root.')
site('heap_pit', 'The Heap Pit', 520, 250, icon='skull', hint='A bowl of soft black earth. Something hums under it.')
site('split', 'The Split', 740, 30, icon='skull', hint='The Fifth went wrong here, on a spring morning. Open graves on both sides, and a skull with a bad tooth.')
site('sow_field', 'The Planted Field', 620, 325, icon='skull', hint='Somebody plants it every week. Somebody else digs it up.')
site('furrow', "The Furrow and Bellwether's Bed", 700, 95, icon='tower', hint='A dead straight road. The ponds beside it are footprints.')
for i, (b, n) in enumerate((('mem_kitchen', 'A Kitchen, from Below'), ('mem_market', "Winnow's Market Day"), ('mem_crossroads', 'The Crossroads'), ('mem_square', 'The Evening on the Square'), ('mem_holding', 'The Holding'))):
    site(b, n, 1000, 130 + i * 58, y=162, pad=0, icon='memory', hint='', safe=b in ('mem_kitchen', 'mem_crossroads', 'mem_holding'))
for b, z, every in (('fossil_bed', ['standing_rows', 'the_shoulder', 'the_furrow'], 13), ('potting_shed', ['nursery', 'standing_rows', 'the_shoulder'], 15), ('overgrown_shrine', ['standing_rows', 'the_shoulder', 'the_heap'], 16), ('footprint_pond', ['the_furrow', 'standing_rows'], 14), ('beetle_mound', ['the_heap', 'standing_rows'], 14), ('skull_hive', ['standing_rows', 'the_furrow'], 17), ('lantern_jaw', ['standing_rows', 'the_shoulder', 'the_heap'], 19), ('root_cellar', ['standing_rows', 'the_furrow', 'the_heap'], 19), ('choir_crypt', ['standing_rows', 'the_shoulder', 'the_furrow'], 20), ('tooth_henge', ['standing_rows', 'the_furrow'], 18), ('giants_picnic', ['standing_rows', 'the_furrow'], 20), ('holding_hand', ['standing_rows', 'the_shoulder', 'the_heap'], 19), ('kite_tree', ['standing_rows', 'the_furrow', 'the_shoulder'], 18)): repeat(b, every, z, .6)


# --- repairs over the finished plans, relative to the base cell: rails at open edges, legs, chains and lamps (tools/holes.py, tools/light.py) ---
from patch import patch  # noqa: E402
from wk import cur  # noqa: E402

patch(cur, {
    'lantern_head': {'ribwood_wall': '-9,72,-7:-7,72,-7 -6,42,-8:-4,42,-8 -5,1,40:-3,1,40 -4,42,-9',
        'lamps lantern spruce_fence': '8,4,4,h3 -26,5,-5,h2 -11,45,4,h2 -25,6,6,h1 3,42,8,h0 -15,5,-23,h2 7,5,-15,h2 -5,6,-25,h1 -24,5,-14,h2 10,5,-5,h2 -42,2,21,h4 12,63,-3,h3 -17,67,-6,h0 -10,42,-21,h0 '
        '-18,46,-4,h1 -5,45,6,h2 -26,13,10,h0 -10,13,19,h6 -14,47,-16,h0 4,28,11,h0 3,61,9,h5 -20,59,-15,h4 -12,53,6,ws 6,9,13,h0 -39,2,42,ww -28,25,-8,h0 38,3,44,h0 9,25,-13,h1 '
        '4,9,-23,h0 -20,62,0,h0 -5,13,20,we -14,16,18,h4 50,3,6,wn -33,1,21,h0 10,13,10,h0 -19,53,-12,h0 9,42,-12,h2 -23,9,12,h0 0,76,-6,we -2,63,-21,h3 -12,3,-49,h0 -2,16,18,h4 '
        '-48,3,0,wn -21,28,10,h0 -24,16,14,h3 8,42,2,ws -11,25,18,h0 8,16,11,h3 22,3,-38,wn -16,72,-13,h0 -10,60,10,h2 -14,62,-19,h4 -16,45,-1,h2 -24,3,-3,h4 -44,3,41,h3 9,25,1,h2 '
        '-48,2,-5,h1 -2,46,-18,h1 31,6,11,h0 -31,6,18,h0 38,3,-24,ws 2,65,-18,h1 -18,25,-24,h0 -12,72,5,h0 -22,3,-13,h4 50,2,1,h2 -14,77,-11,h0 -32,1,27,h0 45,6,19,h0 -32,13,7,we '
        '7,42,6,h0 -10,43,2,h4 -18,53,1,h0 22,3,-42,ws -19,72,-2,h0'},
    'marl': {'ribwood_wall': '-31,4,49:-29,4,49 -26,4,40:-24,4,40 -20,40,15:-18,40,15 -18,40,16:-18,40,17 58,40,-19:60,40,-19 60,40,-18:60,40,-17',
        'lamps lantern spruce_fence': '12,2,35,h0 -43,1,-12,ww -23,1,17,ww 52,1,-16,we -45,9,-13,we -75,2,33,h0 -73,2,-34,h0 36,1,-34,ww -39,2,-39,h0 55,1,-18,ww 66,1,-2,h3 44,1,25,ws -49,2,36,h0 -42,1,-9,ws '
        '95,5,8,h5 -9,2,32,h0 -43,1,-24,ww -2,1,15,ws 46,1,15,ws -13,1,15,ws 23,1,15,ws 25,1,-12,we 4,1,-31,ww 33,1,-15,wn'},
    'mulch': {'ribwood_wall': '50,128,39:50,128,40 51,128,40:51,128,41 52,128,41:52,128,42 53,128,42',
        'lamps lantern spruce_fence': '-56,1,-21,ws 40,2,51,ws -42,1,50,we -55,3,26,h0 26,2,62,we 58,3,12,h0 -28,3,60,h0 -48,3,-33,h0 -39,2,51,h0 -13,2,66,h1 -28,3,-52,h0 58,2,-3,h1 55,3,-20,ws -58,3,12,h0 '
        '47,1,39,h5 -40,2,-43,wn 53,1,26,h4 -14,1,-57,h1 38,2,-44,h1 13,1,64,h6 13,1,-57,h4'},
    'mulch_3': {'ribwood_wall': '-4,31,-36:-4,31,-35 -3,31,-35:-3,31,-34 -3,35,-21:-3,36,-21 -2,31,-33:-1,31,-33 -2,35,-21:-2,36,-21 -2,35,-20:0,35,-20 -2,36,-20:-1,36,-20 -1,31,-34 0,34,-20',
        'ribwood': '-3,34,-21 -2,34,-20:-1,34,-20 0,33,-20',
        'lamps lantern spruce_fence': '-5,1,-32,h0 5,1,-32,h0 -3,71,-23,ww 0,31,-25,ws -2,1,-38,ww 3,31,-38,we -9,36,-37,h0 -2,31,-32,h0 11,36,-36,we -15,35,-33,ww'},
    'mulch_4': {'ribwood_wall': '-3,35,-21:-3,36,-21 -2,35,-21:-2,36,-21 -2,35,-20:1,35,-20 -2,36,-20:-1,36,-20 -1,53,40:1,53,40 0,34,-20:2,34,-20 2,33,-21:2,34,-21 2,33,-20 3,33,-22:3,34,-22 '
        '3,33,-21:3,34,-21 4,32,-23:4,33,-23 4,33,-22:4,34,-22',
        'ribwood': '-3,34,-21 -2,34,-20:-1,34,-20 0,33,-20:1,33,-20 2,32,-20 3,32,-21 4,31,-23 4,32,-22',
        'lamps lantern spruce_fence': '-11,75,-24,h1 11,75,-24,h1 -6,76,-30,h3 5,76,-30,h2 2,88,8,ws 17,95,4,h2 -6,94,7,h4 -17,95,3,ww 5,95,9,h4 -3,75,-32,h5 16,75,-23,h4 -16,75,-23,h4 -5,90,7,h0',
        'lantern[hanging=true]': '35,76,-35 -39,78,-27',
        'rib_lamp': '-37,74,-33 38,75,-26 -29,76,-27',
        'light[level=9]': '-44,48,12 -31,76,-34 -30,76,-34 28,77,-30 44,48,12 7,125,-14'},
    'mulch_5': {'air': '-14,7,64:-12,7,64 -13,7,63 -13,7,65 12,7,64:14,7,64 13,7,63 13,7,65',
        'lamps lantern spruce_fence': '-16,1,39,f -15,1,53,f -25,1,37,f -26,1,56,f -25,1,47,f -19,2,56,f -15,2,44,f -18,1,60,f -27,1,64,f'},
    'nursery_free': {'weathered_bone': '-27,0,-3:-27,2,-3'},
    'nursery_share': {'weathered_bone': '-27,0,-3:-27,2,-3'},
    'nursery_keep': {'lamps lantern spruce_fence': '-19,1,24,we 31,1,8,we -33,1,8,we -4,1,18,h3 -10,1,29,h1 -7,1,7,h3 5,1,18,h3 10,1,32,h2 10,1,1,h3 -28,1,18,we -27,1,-4,we 22,1,-3,we 22,1,-24,we 33,1,6,h3 22,1,18,we '
        '-16,1,18,h3 3,1,13,h3',
        'lantern[hanging=true]': '13,3,-2'},
    'nursery': {'lamps lantern spruce_fence': '-3,1,25,h3 -11,1,-20,wn'},
    'marl_free': {'lamps lantern spruce_fence': '40,7,-37,h0'},
    'marl_share': {'lamps lantern spruce_fence': '40,7,-37,h0'},
})
