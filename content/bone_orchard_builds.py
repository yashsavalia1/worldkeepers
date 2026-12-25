"""Places of the Giant's Bones: Rib Village and its gardens, the Giant's Hand, the small places, and what grows on the land. The rooms of the dungeons: bone_orchard_rooms.py."""
import math
import numpy as np
from wk import *
from rooms import spread

BONES = mix(('weathered_bone', 8), ('long_bone', 3))
OLD = weather('weathered_bone', 'long_bone', 'mossy_vertebra', .4)
LOAM = mix(('black_loam', 6), ('coarse_dirt', 1), ('podzol', 1))
TURF = mix(('grass_block', 8), ('moss_block', 2), ('podzol', 1))
ROAD = mix(('marl_brick', 6), ('marl', 3), ('tooth_tile', 1))
WALL = weather('marl_brick', 'marl', 'mossy_cobblestone')
LAMP = 'rib_lamp'
AMBER = mix(('amber_glass', 5), ('honey_glass', 3), ('ember_glass', 2))
AUTUMN = mix(('rust_leaves', 3), ('ember_leaves', 4), ('gold_leaves', 3))
FIELD = 'farmland[moisture=7]'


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


SOFT = {'air', 'poppy', 'rosemary', 'fern', 'oxeye_daisy', 'regions_unexplored:orange_coneflower', 'short_grass', 'leaf_litter', 'heap_cap', 'lantern', LAMP, 'chain', 'light', 'jaw_lantern', 'spruce_door', 'ribwood_door'}


def posts(g, *at):
    """Lamp posts by the way, at x and z from the base cell."""
    for x, z in at:
        x, z = x + g.base[0], z + g.base[2]; y = next((y for y in range(g.base[1] + 6, 0, -1) if not g.free(x, y, z) and g.get(x, y, z) not in SOFT), None); y and all(g.free(x, y + k, z) for k in range(1, 5)) and (g.box(x, y + 1, z, x, y + 3, z, 'ribwood_wall'), g.set(x, y + 4, z, LAMP))


def teeth(g, x, y, z, half, up=True, m='tooth_tile'):
    for i, a in enumerate(range(-half, half + 1, 2)):
        h = 2 + (i % 2); g.box(x, y if up else y - h + 1, z + a, x, y + h - 1 if up else y, z + a, m)


def bone_tree_at(g, x, y, z, h, leaves):
    """A white tree: a shin for a trunk, ribs for branches."""
    limb(g, [(x, y, z), (x, y + h, z)], [.6, .4], 'long_bone'); g.sphere(x, y, z, 1.2, 'weathered_bone', squash=.7)
    for i in range(4):
        a = i * 1.7 + h; k = h * (.55 + .12 * i); e = (round(x + math.cos(a) * h * .34), round(y + k + 2), round(z + math.sin(a) * h * .34)); g.line((x, y + round(k) - 1, z), e, 'long_bone'); cloud(g, *e, 2.4, leaves, seed=i)
    cloud(g, x, y + h, z, 3, leaves, seed=9)


def hang(g, x, y, z, l, what=LAMP):
    """Something on a chain; y is the ceiling."""
    g.box(x, y - l + 1, z, x, y, z, 'chain'); g.set(x, y - l, z, what)


def strung(g, a, b, things, every=3, sag=2):
    """A line between two high points with something bright hanging from it."""
    n = int(max(abs(b[0] - a[0]), abs(b[2] - a[2]))); along = 'x' if abs(b[0] - a[0]) >= abs(b[2] - a[2]) else 'z'
    for i in range(n + 1):
        q = y if i else None; t = i / n; x, z = round(a[0] + (b[0] - a[0]) * t), round(a[2] + (b[2] - a[2]) * t); y = round(a[1] + (b[1] - a[1]) * t - sag * 4 * t * (1 - t)); g.set(x, y, z, f'chain[axis={along}]')
        if i and abs(y - q) > 1: g.box(x, min(y, q) + 1, z, x, max(y, q) - 1, z, 'chain')
        if i % every == every // 2: g.set(x, y - 1, z, things[i // every % len(things)])


def tall_tree_at(g, x, y, z, h, leaves):
    """An old one: a thigh for a trunk and clouds of leaves in storeys."""
    limb(g, [(x, y - 1, z), (x + 1, y + h * .5, z), (x, y + h, z + 1)], [2.1, 1.4, 1], OLD); g.sphere(x, y, z, 2.8, OLD, squash=.6)
    for i in range(7):
        a = i * 2.4 + h; k = .42 + i * .09; r = h * (.42 - .025 * i); e = (x + math.cos(a) * r, y + h * k + 2, z + math.sin(a) * r); limb(g, [(x, y + h * k - 1, z), e], [.9, .6], 'long_bone'); cloud(g, round(e[0]), round(e[1]) + 1, round(e[2]), 3.6, leaves, flat=.55, seed=i + h)
    cloud(g, x, y + h + 1, z, 4.6, leaves, flat=.6, seed=h)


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


def medlar_at(g, x, y, z, h):
    """The orchard's own tree: ribs for branches, golden leaves, and brown fruit under every one."""
    limb(g, [(x, y, z), (x, y + h, z)], [.7, .5], 'long_bone')
    for i in range(5):
        a = i * 1.257 + h; e = (round(x + math.cos(a) * 3.4), y + h - 1 + i % 2, round(z + math.sin(a) * 3.4)); g.line((x, y + h - 2, z), e, 'long_bone'); cloud(g, e[0], e[1] + 1, e[2], 2.1, 'gold_leaves' if i % 2 else 'ember_leaves', seed=i + h)
        for d, k in ((0, 0), (1, 0), (0, 1)): next((g.set(e[0] + d, q, e[2] + k, 'medlar_fruit') for q in range(e[1] + 1, y + 1, -1) if g.free(e[0] + d, q, e[2] + k) and not g.free(e[0] + d, q + 1, e[2] + k)), None)
    cloud(g, x, y + h + 1, z, 2.6, 'gold_leaves', seed=h)


def well_lit(g, y, step=11, inside=lambda x, z: True):
    """A lamp post wherever a wide floor at y has none near."""
    for x in range(step // 2, g.size[0], step):
        for z in range(step // 2, g.size[2], step):
            if inside(x, z) and not g.free(x, y, z) and all(g.free(x, y + k, z) for k in range(1, 6)): g.box(x, y + 1, z, x, y + 3, z, 'ribwood_wall'); g.set(x, y + 4, z, LAMP)


def beds(g, x0, y, z0, x1, z1, plants, soil=FIELD, rim='ribwood_slab[type=bottom]'):
    """A garden bed with a wooden rim. plants: one for each row."""
    g.walls(x0 - 1, y + 1, z0 - 1, x1 + 1, y + 1, z1 + 1, rim); g.box(x0, y, z0, x1, y, z1, soil)
    for z in range(z0, z1 + 1): g.box(x0, y + 1, z, x1, y + 1, z, plants[(z - z0) % len(plants)])


def tomatoes(g, x0, x1, y, z):
    """They climb up ropes that hang from a beam."""
    g.box(x0, y, z, x1, y, z, FIELD); g.box(x0, y + 4, z, x1, y + 4, z, 'ribwood_log[axis=x]'); [g.box(x, y + 1, z, x, y + 3, z, 'ribwood_log[axis=y]') for x in (x0 - 1, x1 + 1)]; g.set(x0 - 1, y + 4, z, 'ribwood_log[axis=x]'); g.set(x1 + 1, y + 4, z, 'ribwood_log[axis=x]')
    for x in range(x0, x1 + 1): g.set(x, y + 1, z, f'farmersdelight:tomatoes[age={3 - x % 3 // 2}]'); g.box(x, y + 2, z, x, y + 3, z, f'farmersdelight:tomatoes_on_rope[age={3 - x % 2}]')


# --- Rib Village: a street that is a backbone, and houses between the ribs ------------------------------------------------
@build('village', size=(216, 66, 118), base=(108, 14, 56))
def village(g):
    G = 14; Y = G + 1; oval = lambda X, Z: ((X - 108) / 107) ** 2 + ((Z - 56) / 55) ** 2 < 1; land(g, lambda X, Z: np.where(oval(X, Z) | (abs(X - 50) < 9) & (Z > 80), G, np.nan), deep=5, clear=16)
    # legs, hips, ribs
    for z0, z1, z2 in ((44, 39, 34), (68, 73, 80)): limb(g, [(70, G + 2, z0), (40, G + 4, z1), (12, G - 1, z2)], [6, 4.6, 4], OLD); g.sphere(40, G + 2, z1, 6.5, OLD, squash=.8); g.sphere(12, G + 2, z2, 6, OLD, squash=.8)
    for x in (62, 88): rib(g, x, G, 56, 30, 27, 3.4, OLD, a1=66)
    for i in range(9): rib(g, 94 + i * 8, G, 56, 29, 38, 2.2, OLD, lean=2)
    for i in range(9): [cloud(g, 94 + i * 8, G + 27 + i % 3 * 3, 56 + s * (20 - i % 3 * 3), 4.5, AUTUMN, seed=i) for s in (-1, 1)]
    g.box(6, G, 53, 176, G, 59, ROAD); g.box(6, G, 52, 176, G, 52, 'tooth_tile'); g.box(6, G, 60, 176, G, 60, 'tooth_tile')
    for x in range(10, 172, 8):
        for z in (51, 61):
            if z == 51 and 111 < x < 136 or z == 61 and 68 < x < 84 or x in (106, 130): continue
            g.set(x, Y, z, 'mossy_vertebra'); g.set(x, Y + 1, z, LAMP); g.set(x, Y + 2, z, 'weathered_bone_slab[type=bottom]')
    for x in range(12, 178, 8): g.set(x, G, 56, LAMP)   # street lamps let into the ground
    # homes with a free bed in each, on both sides
    look = [(WALL, 'leaf_thatch'), ('tooth_tile', 'bone_shingle'), ('ribwood', 'leaf_thatch'), ('marl_brick', 'bone_shingle')]
    for i, (a, b, north) in enumerate(((91, 100, True), (102, 111, True), (147, 157, True), (91, 100, False), (102, 111, False), (113, 123, False), (125, 134, False), (136, 145, False), (147, 157, False))):
        w, r = look[(i * 3 + 1) % 4]; z0, z1 = (40, 49) if north else (63, 72); g.house(a, G, z0, b, z1, h=4 + i % 2 * 3, wall=w, frame='ribwood_log', roof=r, base='marl_brick', floor='ribwood', door='south' if north else 'north', wood='spruce')
    # the forge in the middle, open to the street
    x0, x1, z0, z1 = 113, 134, 38, 49; g.floor(x0, G, z0, x1, z1, 'marl_brick', border='tooth_tile'); g.box(x0, Y, z0, x1, Y + 4, z0, WALL); [g.box(x, Y, z0, x, Y + 4, z0 + 4, WALL) for x in (x0, x1)]; [g.box(x, Y, z, x, Y + 5, z, 'long_bone') for x in (x0, 120, 127, x1) for z in (z0, z1)]; g.box(x0, Y + 6, z1, x1, Y + 6, z1, 'ribwood_log[axis=x]'); g.gable(x0, Y + 6, z0, x1, z1, 'bone_shingle', 'x', .6, 1, wall='ribwood')
    g.box(121, Y, z0 + 1, 126, Y + 4, z0 + 2, 'marl_brick'); g.box(122, Y, z0 + 2, 125, Y, z0 + 2, 'campfire[lit=true]'); g.box(122, Y + 1, z0 + 2, 125, Y + 2, z0 + 2, 'air'); g.box(123, Y + 5, z0 + 1, 124, Y + 15, z0 + 1, 'marl_brick'); g.box(123, Y + 16, z0 + 1, 124, Y + 16, z0 + 1, 'campfire[lit=true]')
    g.set(124, Y, z0 + 6, 'worldkeepers:forge'); g.set(119, Y, z0 + 6, 'anvil[facing=east]'); g.mark('anvil', 119, Y, z0 + 6); g.mark('point:forge', 124, Y, z0 + 8); g.mark('npc:quince', 121, Y, z0 + 5)
    for x, m in ((114, 'grindstone[face=floor,facing=south]'), (115, 'smithing_table'), (116, 'crafting_table'), (117, 'stonecutter[facing=south]'), (118, 'blast_furnace[facing=south]'), (119, 'furnace[facing=south]'), (128, 'barrel[facing=up]'), (129, 'barrel[facing=up]'), (130, 'giantiron_block'), (131, 'giantiron_block'), (132, 'water_cauldron[level=3]')): g.set(x, Y, z0 + 1, m)
    g.set(129, Y + 1, z0 + 1, 'giantiron_block_slab[type=bottom]'); g.box(131, Y, z0 + 4, 131, Y + 2, z0 + 6, 'create:andesite_casing'); g.set(131, Y + 1, z0 + 5, 'air'); g.set(131, Y, z0 + 5, 'create:depot'); g.set(131, Y + 2, z0 + 5, 'create:mechanical_press[facing=east]'); [g.hanging_lamp(x, Y + 6, z0 + 7, 2, LAMP) for x in (116, 124, 131)]
    # Tansy's shop: yellow windows on every side
    g.house(136, G, 40, 145, 49, h=6, wall='tooth_tile', frame='ribwood_log', roof='bone_shingle', base='marl_brick', floor='ribwood', door='south', wood='spruce', furnish=False, glass='amber_glass'); g.box(137, Y + 2, 40, 144, Y + 4, 40, 'honey_glass')
    for x, m in ((137, 'amber_glass'), (138, 'honey_glass'), (143, 'ember_glass'), (144, 'amber_glass')): g.set(x, Y, 41, 'ribwood'); g.set(x, Y + 1, 41, m); g.set(x, Y + 2, 41, LAMP) if x % 2 else None
    g.box(139, Y, 45, 142, Y, 45, 'ribwood_slab[type=top]'); g.set(140, Y + 1, 45, 'amber_glass'); g.set(142, Y + 1, 45, 'candle[candles=2,lit=true]'); g.set(144, Y, 44, 'furnace[facing=west,lit=true]'); g.mark('npc:tansy', 140, Y, 43); g.mark('mob:robin', 139, Y, 51)
    # the kitchen in the hips: a table for nine, two chairs too big for anybody
    g.house(64, G, 30, 86, 48, h=7, wall='tooth_tile', frame='ribwood_log', roof='leaf_thatch', base='marl_brick', floor='ribwood', door='south', wood='spruce', furnish=False); g.table(68, Y, 41, 14, 2, 'ribwood')
    for i, m in enumerate(('farmersdelight:stove[facing=south,lit=true]', 'smoker[facing=south]', 'farmersdelight:stove[facing=south,lit=true]', 'farmersdelight:stove[facing=south,lit=true]', 'ribwood', 'ribwood', 'water_cauldron[level=3]', 'barrel[facing=up]')): g.set(71 + i, Y, 32, m)
    for x, m in ((71, 'farmersdelight:cooking_pot[facing=south]'), (73, 'farmersdelight:cooking_pot[facing=south]'), (74, 'farmersdelight:skillet[facing=south]'), (75, 'farmersdelight:cutting_board[facing=south]'), (76, 'cake')): g.set(x, Y + 1, 32, m)
    g.box(71, Y + 5, 31, 74, Y + 6, 32, 'marl_brick'); g.box(81, Y, 31, 85, Y + 1, 31, 'farmersdelight:onion_crate'); g.box(83, Y, 32, 85, Y, 32, 'farmersdelight:tomato_crate'); g.set(84, Y + 1, 32, 'pumpkin'); g.set(75, Y, 34, 'barrel[facing=up]'); g.mark('npc:teasel', 73, Y, 34); g.mark('point:kitchen', 74, Y, 36)
    for i in range(3): g.bed(66, Y, 32 + i * 3, 'east', ('white', 'yellow', 'orange')[i], side=False)
    for x, z in ((70, 36), (80, 36), (70, 44), (80, 44)): y = next(y for y in range(G + 8, G + 30) if not g.free(x, y, z)) - 1; g.hanging_lamp(x, y, z, y - G - 5, LAMP)
    # washing and lamps between the ribs
    for i in range(8):
        x = 94 + i * 8; h = 20 + i % 3 * 4; y = G + h; w = round(29 * math.cos(math.asin((h - 8.4) / 29.6))); [g.soft(x, y, z, 'chain[axis=z]') for z in range(56 - w, 57 + w)]
        for j, z in enumerate(range(42, 72, 4)):
            if (i + j) % 2: g.set(x, y - 1, z, LAMP)
            else: g.box(x, y - 2, z, x, y - 1, z, ('white_wool', 'light_gray_wool', 'orange_wool', 'brown_wool', 'white_wool')[(i * 3 + j) % 5])
    # the skull at the end of the street: the table for spells stands in it
    head(g, 192, G, 56, 17, 'west', (0,), eyes=AMBER, floor='tooth_tile'); g.box(168, G, 54, 182, G, 58, ROAD); g.disc(193, G, 56, 4, 'ribwood'); g.set(193, Y, 56, 'enchanting_table'); g.mark('enchanting', 193, Y, 56)
    for z in (51, 53, 59, 61): g.box(200, Y, z, 200, Y + 2, z, 'bookshelf')
    for x, z in ((187, 48), (187, 64), (198, 47), (198, 65)): g.box(x, Y, z, x, Y + 1, z, 'long_bone'); g.set(x, Y + 2, z, LAMP)
    hang(g, 193, G + 24, 56, 9, 'jaw_lantern')
    # the square with the pump, and market stalls
    g.disc(76, G, 72, 9, ROAD); g.fountain(76, Y, 72, 3, 'marl_brick', lamp=LAMP); g.path([(76, G, 60), (76, G, 84), (54, G, 92)], ROAD, 5, clear=6); g.market_stall(66, Y, 86, 'south', ('orange', 'white')); g.market_stall(90, Y, 88, 'south', ('yellow', 'white'))
    # where one arrives: a round place, the gardens right behind it
    g.disc(54, G, 93, 7, ROAD); g.ring(54, G, 93, 7, 'tooth_tile'); g.path([(54, G, 93), (50, G, 104), (50, G, 117)], ROAD, 5); g.path([(54, G, 93), (76, G, 92), (108, G, 94)], ROAD, 4); g.mark('spawn', 54, Y, 93); [g.set(54 + i, G, 93 + k, LAMP) for i in (-3, 3) for k in (-3, 3)]; g.mark('portal_back', 36, Y, 92); g.box(30, G, 90, 42, G, 95, ROAD)
    for x in (45, 55): limb(g, [(x, G, 107), (x, G + 7, 107), (50 + (x - 50) * .5, G + 11, 107)], [1.3, 1, .8], BONES)
    g.box(47, G + 12, 107, 53, G + 12, 107, 'ribwood_log[axis=x]'); hang(g, 50, G + 11, 107, 4); g.mark('npc:vetch', 48, Y, 102)
    g.box(72, G, 94, 82, G, 104, TURF); g.mark('waystation', 77, Y, 99); g.mark('gacha:north', 106, Y, 99)
    for x, z in ((30, 48), (22, 62), (60, 24), (100, 26), (120, 24), (36, 22), (150, 92), (166, 84), (140, 100), (176, 30), (128, 88)): (medlar_at if x % 4 else bone_tree_at)(g, x, Y, z, *((7,) if x % 4 else (9, AUTUMN)))
    well_lit(g, G, 13, lambda x, z: oval(x, z) and not (66 < x < 88 and 88 < z < 110) and not (96 < x < 116 and 88 < z < 110) and not (30 <= x <= 42 and 86 < z < 98) and math.hypot(x - 54, z - 93) > 6 and abs(z - 56) > 4)


# --- the Village Gardens --------------------------------------------------------------------------------------------------
@build('gardens', size=(76, 32, 74), base=(38, 6, 37), front='north')
def gardens(g):
    """Right behind the place where one arrives. Four beds that need water, Barney's barn, and tomatoes on ropes."""
    G = 6; Y = G + 1; land(g, lambda X, Z: np.where((((X - 38) / 37.5) ** 2 + ((Z - 37) / 36.5) ** 2 < 1) | (abs(X - 38) < 9) & (Z < 20), G, np.nan), deep=3, clear=16); g.path([(38, G, 0), (38, G, 66)], ROAD, 4); g.path([(38, G, 24), (54, G, 24)], ROAD, 3); g.path([(18, G, 36), (58, G, 36)], ROAD, 3)
    for x0, z0, x1, z1 in ((10, 12, 34, 12), (42, 12, 66, 12), (10, 12, 10, 62), (66, 12, 66, 62), (10, 62, 66, 62)): g.box(x0, G - 1, z0, x1, G + 2, z1, WALL); g.box(x0, G + 3, z0, x1, G + 3, z1, 'bone_shingle_slab[type=bottom]')
    for x in (34, 42): g.box(x, Y, 12, x, G + 5, 12, 'long_bone'); g.set(x, G + 6, 12, LAMP)
    # four beds that want water: rosemary, onions, a few peas, cabbages
    for (x0, z0), plants, soil in (((14, 27), ('rosemary',), 'black_loam'), ((24, 27), ('farmersdelight:onions[age=7]', 'farmersdelight:onions[age=5]'), FIELD), ((14, 40), ('marrowfat_peas_crop[age=7]', 'marrowfat_peas_crop[age=4]'), 'bone_soil'), ((24, 40), ('farmersdelight:cabbages[age=7]', 'farmersdelight:cabbages[age=4]'), FIELD)):
        beds(g, x0, G, z0, x0 + 6, z0 + 5, plants, soil); g.mark('find:garden_bed', x0 + 3, Y, z0 + 7)
    for z in (16, 19, 22): tomatoes(g, 14, 29, G, z)
    # two empty beds anybody may use
    for z in (42, 50): beds(g, 46, G, z, 58, z + 4, ('air',)); g.set(45, G, z + 2, 'water')
    g.mark('sign:Free beds. Plant what you like.', 44, Y, 47); beds(g, 14, G, 50, 30, 56, ('rosemary', 'air', 'wheat[age=7]', 'wheat[age=6]'), 'farmland[moisture=7]'); g.replace('rosemary', 'wheat[age=7]', 14, Y, 50, 30, Y, 56)
    # Barney's barn, a pumpkin for show, bees, a scarecrow
    g.house(47, G, 15, 62, 24, h=5, wall='red_terracotta', frame='ribwood_log', roof='leaf_thatch', base='marl_brick', floor='ribwood', door='south', wood='spruce', furnish=False, smoke=False); g.box(53, Y, 24, 56, Y + 3, 24, 'air'); g.box(48, Y, 16, 51, Y + 2, 17, 'hay_block'); g.box(58, Y, 16, 61, Y, 18, 'hay_block'); g.crates(59, Y, 21, 3, spread=0); g.set(52, Y, 16, 'barrel[facing=up]'); g.hanging_lamp(50, G + 6, 20, 1, LAMP); g.hanging_lamp(59, G + 6, 20, 1, LAMP); g.mark('npc:barley', 54, Y, 27)
    g.set(62, Y, 30, 'giant_pumpkin'); g.box(60, G, 28, 64, G, 32, 'bone_soil'); g.box(13, Y, 58, 15, Y, 58, 'ribwood'); [g.set(x, Y + 1, 58, 'beehive[facing=north,honey_level=5]') for x in (13, 15)]; g.box(34, Y, 52, 34, Y + 1, 52, 'spruce_fence'); g.set(34, Y + 2, 52, 'hay_block'); g.set(34, Y + 3, 52, 'carved_pumpkin[facing=south]'); g.set(33, Y + 2, 52, 'red_wool'); g.set(35, Y + 2, 52, 'red_wool')
    g.box(43, Y, 38, 44, Y, 39, 'water_cauldron[level=3]'); [medlar_at(g, x, Y, z, 7) for x, z in ((20, 68), (56, 68), (70, 44))]; bone_tree_at(g, 5, Y, 34, 8, AUTUMN)
    [g.soft(x, Y, z, m) for x, z, m in ((36, 16, 'poppy'), (41, 18, 'regions_unexplored:orange_coneflower'), (35, 30, 'poppy'), (41, 31, 'rosemary'), (35, 45, 'regions_unexplored:orange_coneflower'), (42, 55, 'rosemary'), (36, 58, 'poppy'))]; [g.mark('foe:marrow_grub', x, Y, z) for x, z in ((30, 66), (46, 66), (38, 70))]
    posts(g, (3, -20), (-3, -10), (3, 4), (-3, 16), (3, 24), (-16, 0), (16, 2), (24, 16), (-26, 22), (-6, 31), (8, 31), (-20, -9), (0, 27))


@prefab('gardens_wild', size=(47, 24, 41), base=(23, 4, 20))
def gardens_wild(g):
    """A garden somebody left. It goes on growing all the same."""
    G = 4; Y = 5; land(g, lambda X, Z: np.where(((X - 23) / 22.5) ** 2 + ((Z - 20) / 19.5) ** 2 < 1, G, np.nan), deep=3, clear=10); g.path([(23, G, 40), (23, G, 3)], ROAD, 3)
    for x0, z0, x1, z1 in ((6, 8, 19, 8), (27, 8, 40, 8), (6, 8, 6, 24), (40, 14, 40, 32), (6, 32, 16, 32), (30, 32, 40, 32)): g.box(x0, G - 1, z0, x1, G + 1 + (x0 + z0) % 2, z1, WALL)
    beds(g, 9, G, 11, 18, 15, ('rosemary', 'rosemary', 'air'), 'black_loam'); beds(g, 9, G, 20, 18, 24, ('farmersdelight:onions[age=7]', 'air'), FIELD); beds(g, 28, G, 20, 37, 24, ('marrowfat_peas_crop[age=7]', 'air', 'air'), 'bone_soil'); tomatoes(g, 28, 36, G, 12); tomatoes(g, 28, 36, G, 15)
    [medlar_at(g, x, Y, z, 7) for x, z in ((10, 29), (34, 28))]; g.set(30, Y, 10, 'chest[facing=south]'); g.mark('chest', 30, Y, 10); g.set(8, Y, 17, 'chest[facing=east]'); g.mark('chest', 8, Y, 17)
    [g.mark('foe:marrow_grub', x, Y, z) for x, z in ((23, 14), (14, 18), (32, 18), (23, 28))]; posts(g, (-3, -8), (3, 6), (-14, 6), (15, -10), (-10, -3), (12, 8))


# --- the Giant's Hand -----------------------------------------------------------------------------------------------------
HX, HZ, HG = 60, 74, 10


@build('giants_hand', size=(121, 170, 130), base=(60, 10, 65))
def giants_hand(g):
    """An arm of bone as high as a mountain. At its foot a stone table for somebody very big, and a floor where the dust shows his lanes."""
    G, Y = HG, HG + 1; X, Z = np.meshgrid(np.arange(121), np.arange(130), indexing='ij'); land(g, lambda X, Z: np.where(np.hypot((X - 60) / 60, (Z - 65) / 64.5) < 1, G, np.nan), deep=6, clear=30)
    # the floor: five lanes of trampled earth between rows of tooth stones
    g.where(0, G, 0, 120, G, 129, lambda X, Y_, Z: np.hypot(X - HX, Z - HZ) < 30, mix(('marl', 5), ('coarse_dirt', 2), ('tooth_tile', 1))); g.where(0, G, 0, 120, G, 129, lambda X, Y_, Z: abs(np.hypot(X - HX, Z - HZ) - 30) < .7, 'tooth_tile')
    for i in range(5):
        x = HX + (i - 2) * 8; h = math.sqrt(28 ** 2 - ((i - 2) * 8) ** 2); g.where(x - 2, G, HZ - h, x + 2, G, HZ + h, lambda X, Y_, Z: True, mix(('packed_mud', 4), ('coarse_dirt', 2))); g.mark(f'point:lane{i}_0', x, Y, round(HZ - h)); g.mark(f'point:lane{i}_1', x, Y, round(HZ + h))
    for i in range(12): a = i * math.pi / 6; g.mark(f'point:round{i}', round(HX + 25 * math.cos(a)), Y, round(HZ + 25 * math.sin(a)))
    g.mark('point:hand_mid', HX, Y, HZ); g.mark('boss:anniversary', HX, Y, HZ - 8)
    # ribs around it, a lamp on each
    for i in range(14):
        a = i * math.pi / 7 + .224; c, s = math.cos(a), math.sin(a)
        if s < -.75 or s > .9: continue
        limb(g, [(HX + c * 34, G - 1, HZ + s * 34), (HX + c * 38, G + 9, HZ + s * 38), (HX + c * 34, G + 17, HZ + s * 34), (HX + c * 28, G + 21, HZ + s * 28)], [2.4, 2.1, 1.5, .8], OLD); hang(g, HX + c * 30, G + 18, HZ + s * 30, 5)
    # the arm and the hand, open to the sky
    arm = [(60, G - 3, 18), (60, G + 28, 15), (57, G + 62, 13), (60, G + 96, 15), (60, G + 118, 16)]; limb(g, arm, [11, 8.6, 10.4, 7.6, 7.4], OLD); y = G + 118; g.where(42, y - 4, 0, 78, y + 2, 36, lambda X, Y_, Z: np.hypot((X - 60) * .9, Z - 17) <= 11 + (Y_ - y) * .8, OLD)
    for a, l in ((-160, 20), (-118, 27), (-82, 30), (-46, 26), (30, 19)): c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); limb(g, [(60 + c * 11, y, 17 + s * 7), (60 + c * 17, y + l * .55, 17 + s * 10), (60 + c * 13, y + l, 17 + s * 9)], [3, 2.5, 1.5], OLD); g.set(60 + c * 13, y + l + 2, 17 + s * 9, LAMP)
    for k, yy in enumerate(range(G + 14, G + 116, 15)): cloud(g, 60 + (9 if k % 2 else -9), yy, 20, 5, AUTUMN, seed=k)
    # the table: stone, as long as a house, with steps up to it. The dinner belongs in the middle
    T = G + 6; g.box(47, T, 33, 73, T, 43, 'smooth_stone'); g.box(47, T - 1, 33, 73, T - 1, 43, mix(('stone', 3), ('marl', 1))); [g.box(x, Y, z, x + 2, T - 2, z + 2, mix(('stone_bricks', 3), ('mossy_stone_bricks', 1))) for x in (48, 70) for z in (34, 40)]
    g.stairs(60, Y, 49, 6, 'marl_brick', 'north', 5); g.box(57, T + 1, 40, 63, T + 4, 43, 'air'); g.box(58, T, 43, 62, T, 43, 'smooth_stone'); g.cyl(60, T + 1, 37, 3, 1, 'tooth_tile_slab[type=bottom]'); g.set(60, T + 1, 37, 'stone_table'); g.mark('altar', 60, T + 1, 37)
    for x in (50, 70): g.set(x, T + 1, 38, 'marl_brick_wall'); g.set(x, T + 2, 38, LAMP)
    g.cyl(69, T + 1, 35, 1, 3, 'marl_brick', t=.6); g.where(50, T + 1, 34, 54, T + 1, 36, lambda X, Y_, Z: X % 2 == 0, 'giantiron_block_slab[type=bottom]'); g.box(50, T + 1, 36, 54, T + 1, 36, 'giantiron_block_slab[type=bottom]'); g.box(52, T + 1, 37, 52, T + 1, 41, 'giantiron_block_slab[type=bottom]')
    # the way in, the stop, trees
    g.path([(60, G, 129), (60, G, 104)], ROAD, 5); g.mark('waystation', 74, Y, 116); [(tall_tree_at)(g, x, Y, z, 15 + x % 4, AUTUMN) for x, z in ((12, 50), (108, 52), (14, 88), (106, 90), (30, 24), (92, 24))]
    for x, z in ((55, 110), (65, 110), (55, 122), (65, 124), (40, 112), (30, 30), (90, 32)): g.free(x, Y, z) and (g.box(x, Y, z, x, Y + 2, z, 'ribwood_wall'), g.set(x, Y + 3, z, LAMP))
    [g.mark('foe:skull_choir', x, Y, z) for x, z in ((48, 118), (24, 104), (98, 104))]


# --- the Autumn Orchard ---------------------------------------------------------------------------------------------------
@prefab('orchard_rows', size=(61, 30, 53), base=(30, 4, 26))
def orchard_rows(g):
    """Medlar trees in rows between two pairs of ribs, and in the middle a skull that hums."""
    G = 4; Y = 5; land(g, lambda X, Z: np.where(((X - 30) / 30) ** 2 + ((Z - 26) / 26) ** 2 < 1, G, np.nan), deep=3, clear=14); [g.path([(30, G, 52), (30, G, 36)], ROAD, 3)]
    for x in (12, 48): rib(g, x, G - 1, 26, 20, 24, 1.8, OLD)
    for x, z in ((12, 14), (21, 8), (39, 8), (48, 14), (9, 28), (51, 28), (14, 40), (23, 45), (38, 45), (47, 39)): medlar_at(g, x, Y, z, 7 + x % 2)
    head(g, 30, G, 24, 9, 'south', (0,), eyes=AMBER, floor='moss_block'); [g.box(x, G + 11, z, x, G + 12, z, 'honeycomb_block') for x, z in ((27, 22), (33, 24), (30, 19))]; g.set(26, Y, 26, 'beehive[facing=east,honey_level=5]'); g.set(33, Y, 20, 'chest[facing=west]'); g.mark('chest', 33, Y, 20); hang(g, 30, G + 13, 24, 3, 'jaw_lantern')
    g.set(18, Y, 24, 'chest[facing=east]'); g.mark('chest', 18, Y, 24); [g.soft(x, Y, z, 'leaf_litter') for x in range(5, 56, 2) for z in range(5, 48, 3) if (x * 7 + z * 5) % 5 < 3 and not g.free(x, G, z)]
    for m, x, z in (('skull_bees', 30, 34), ('skull_bees', 24, 32), ('bindweed', 16, 20), ('bindweed', 44, 20), ('bindweed', 42, 34), ('root_boar', 18, 34), ('root_boar', 34, 41)): g.mark(f'foe:{m}', x, Y, z)
    posts(g, (3, 14), (-3, 24), (-16, -4), (16, -4), (-8, -14), (8, -14), (-14, 16), (12, 14))


# --- the Footprint Pond ---------------------------------------------------------------------------------------------------
@prefab('footprint_pond', size=(71, 26, 49), base=(35, 9, 24))
def footprint_pond(g):
    """From above it is a foot with five toes. Ribfish like the heel."""
    G = 9; X, Z = np.meshgrid(np.arange(71), np.arange(49), indexing='ij'); e = lambda a, b, p, q: ((X - a) / p) ** 2 + ((Z - b) / q) ** 2; foot = np.minimum.reduce([e(17, 24, 11, 10), e(28, 26, 14, 8), e(41, 24, 11, 12)]); toes = [e(56, 13, 4.5, 4.4), e(58, 21, 3.4, 3.4), e(57, 28, 3.1, 3), e(55, 34, 2.8, 2.8), e(51, 39, 2.5, 2.5)]; q = np.minimum.reduce([foot, *toes]); wet = q < 1; shore = (((X - 35) / 34.5) ** 2 + ((Z - 24) / 24) ** 2 < 1) & ~wet
    land(g, lambda A, B: np.where(shore, G, np.nan), deep=5, clear=8); depth = np.where(wet, np.round(5 * np.sqrt(np.maximum(0, 1 - q))) + 1, 0).astype(int)
    for d in range(9): g.where(0, G - d, 0, 70, G - d, 48, lambda *_: (wet & (d <= depth))[:, None, :], 'water'); g.where(0, G - d, 0, 70, G - d, 48, lambda *_: (wet & (d > depth) & (d < depth + 3))[:, None, :], mix(('clay', 2), ('marl', 2)))
    g.where(0, G + 1, 0, 70, G + 8, 48, lambda *_: wet[:, None, :], 'air'); g.box(12, G, 36, 14, G, 40, 'ribwood'); g.box(12, G, 27, 14, G, 36, 'ribwood'); [g.box(x, G - 3, 28, x, G + 1, 28, 'ribwood_wall') for x in (11, 15)]; [g.set(x, G + 2, 28, LAMP) for x in (11, 15)]
    [g.set(x, G + 1, z, 'lily_pad') for x, z in ((22, 20), (30, 29), (40, 18), (44, 28))]; [g.soft(x, G + 1, z, 'fern') for x, z in ((6, 12), (20, 40), (36, 42), (48, 6), (62, 40), (30, 10), (8, 34))]
    bone_tree_at(g, 34, G + 1, 6, 9, AUTUMN); bone_tree_at(g, 26, G + 1, 42, 8, 'gold_leaves'); g.set(17, G + 1, 40, 'chest[facing=north]'); g.mark('chest', 17, G + 1, 40)
    [g.mark('foe:echo_heron', x, G + 1, z) for x, z in ((31, 38), (47, 42), (30, 12))]; posts(g, (-25, 13), (-10, 19), (8, 17), (18, -16), (-6, -14), (30, 0))


# --- the Giant's Coat -----------------------------------------------------------------------------------------------------
TWEED = mix(('coat_cloth', 7), ('coat_cloth_dark', 2))


@prefab('giants_coat', size=(79, 44, 67), base=(39, 4, 33))
def giants_coat(g):
    """Thrown over a hill like a tent. One climbs its buttons, looks into six pockets, and there is a cave under it."""
    G, c, m = 4, 39, 33; X, Z = np.meshgrid(np.arange(79), np.arange(67), indexing='ij'); u, v = (X - c) / 32., (Z - m) / 25.; n = g.noise(X * 1., Z * 1., 6, 4); q = np.hypot(u, v); top = np.where(q < 1, G + 24 * np.sqrt(np.maximum(0, 1 - q ** 2.2)) + n * 1.2 * (q < .9) - 2.2 * (abs(X - c) < 1.2) * (Z > m), 0); H = np.floor(top).astype(int)
    land(g, lambda A, B: np.where(np.hypot((A - c) / 39., (B - m) / 33.) < 1, G, np.nan), deep=3, clear=6)
    for y in range(G, G + 27): g.where(0, y, 0, 78, y, 66, lambda *_: ((H >= y) & (H < y + 3) & (H > G))[:, None, :], TWEED); g.where(0, y, 0, 78, y, 66, lambda *_: ((H - 3 >= y) & (y > G))[:, None, :], 'air')
    skirt = (q >= 1) & (q < 1.13 + n * .06); g.where(0, G + 1, 0, 78, G + 1, 66, lambda *_: skirt[:, None, :], TWEED)
    # sleeves, collar, a checked lining
    for s in (-1, 1): limb(g, [(c + s * 24, G + 9, m - 8), (c + s * 32, G + 4, m + 8), (c + s * 30, G + 2, m + 24)], [5, 4.4, 4.2], TWEED); limb(g, [(c + s * 31, G + 3, m + 20), (c + s * 30, G + 2, m + 25)], [4.8, 4.6], 'coat_cloth_dark')
    for s in (-1, 1): limb(g, [(c + s * 2, G + 24, m - 2), (c + s * 9, G + 25, m - 7), (c + s * 7, G + 24, m - 13), (c, G + 24, m - 15)], [2, 2.6, 2.2, 1.8], 'coat_cloth_dark')
    at = lambda x, z: int(H[x, z])
    # the row of buttons is a stair: each one is a step or a landing
    for k, z in enumerate(range(m + 24, m - 1, -1)):
        y = at(c, z); y1 = at(c, max(0, z - 1))
        for x in range(c - 2, c + 3): g.box(x, max(G + 1, y - 3), z, x, y, z, TWEED) if y > G else None; g.box(x, y + 1, z, x, y + 5, z, 'air')
    y = G
    for z in range(m + 25, m - 3, -1):
        want = max(at(c, z), G)
        if want > y: y += 1; [g.set(x, y, z, 'coat_button_stairs[facing=north]') for x in (c - 1, c, c + 1)]
        else: [g.set(x, y, z, 'coat_button') for x in (c - 1, c, c + 1)] if y > G else None
        for x in (c - 1, c, c + 1): g.box(x, y + 1, z, x, y + 4, z, 'air'); g.box(x, max(G + 1, y - 3), z, x, y - 1, z, TWEED) if y > G + 1 else None
    # six pockets: a flap, a floor of lint, and something huge in each
    for i, (x, z, f) in enumerate(((c - 11, m + 17, 1), (c + 11, m + 17, 1), (c - 13, m + 7, 1), (c + 13, m + 7, 1), (c - 9, m - 8, 1), (c + 9, m - 8, 1))):
        y = at(x, z); w = 3; g.box(x - w - 1, y - 3, z - 2, x + w + 1, y, z + 3, 'coat_cloth_dark'); g.box(x - w, y - 2, z - 1, x + w, y + 5, z + 2, 'air'); g.box(x - w, y - 3, z - 1, x + w, y - 3, z + 2, 'white_wool'); g.box(x - w - 1, y + 1, z - 2, x + w + 1, y + 1, z - 2, 'coat_cloth_dark')
        sx = 1 if x < c else -1; g.set(x + sx * w, y - 2, z + 2, 'coat_button'); g.set(x + sx * (w - 1), y - 2, z + 2, 'coat_button_slab[type=bottom]'); g.set(x + sx * w, y - 1, z + 2, 'coat_button_slab[type=bottom]')
        g.set(x, y - 2, z, 'hook_heap'); g.mark('search', x, y - 2, z)
        a = x - sx * 2
        if i in (0, 5): g.cyl(a, y - 2, z + 1, 1, 1, 'gold_block'); g.set(a, y - 1, z + 1, 'gold_block')
        elif i in (1, 4): g.box(a - 1, y - 2, z - 1, a + 1, y - 2, z - 1, 'tooth_tile'); [g.set(a + k, y - 1, z - 1, 'tooth_tile_wall') for k in (-1, 0, 1)]
        else: g.set(a, y - 2, z - 1, 'copper_block'); g.set(a, y - 1, z - 1, 'copper_block')
        g.set(x - w, y - 2, z - 1, LAMP)
        # seams lead from the buttons to every pocket
        step = 1 if x > c else -1
        for xx in range(c + step * 2, x - step * (w + 1), step):
            hh = at(xx, z + 1); [g.set(xx, hh, zz, 'coat_cloth_dark') for zz in (z, z + 1, z + 2)]; [g.box(xx, hh + 1, zz, xx, hh + 3, zz, 'air') for zz in (z, z + 1, z + 2)]; [g.box(xx, max(G + 1, hh - 3), zz, xx, hh - 1, zz, TWEED) for zz in (z, z + 1, z + 2)]
        if i == 3: g.set(x + 2, y - 2, z - 1, 'chest[facing=south]'); g.mark('extra:bone_orchard:pointing_finger', x + 2, y - 2, z - 1)
    # under the coat: posts of bone, somebody's umbrella, two ways in
    for x, z in ((c - 14, m - 4), (c + 14, m - 4), (c - 12, m + 6), (c + 12, m + 6), (c, m - 10)): t = at(x, z) - 3; t > G + 3 and (g.box(x, G + 1, z, x, t, z, 'long_bone'), hang(g, x + 1, t, z, max(1, t - G - 5)))
    for s in (-1, 1): g.box(c + s * 20, G + 1, m - 3, c + s * 34, G + 4, m + 1, 'air'); g.box(c + s * 20, G, m - 3, c + s * 34, G, m + 1, ROAD)
    g.box(c - 20, G, m - 2, c + 20, G, m, ROAD); limb(g, [(c - 6, G + 1, m - 13), (c + 10, G + 6, m - 13)], [.8, .5], 'ribwood_log'); [g.mark(f'foe:{k}', x, G + 1, z) for k, x, z in (('mite', c - 8, m - 6), ('mite', c + 8, m - 6), ('mite', c + 2, m - 3), ('mite', c - 4, m - 9))]
    for x, z in ((c - 4, m + 27), (c + 4, m + 27)): g.box(x, G + 1, z, x, G + 3, z, 'ribwood_wall'); g.set(x, G + 4, z, LAMP)
    [g.mark('foe:pickbone', x, at(x, z) + 2, z) for x, z in ((c - 18, m + 4), (c + 18, m + 4), (c, m - 8))]; g.path([(c, G, 66), (c, G, m + 26)], ROAD, 3)


# --- the Rib Hills --------------------------------------------------------------------------------------------------------
@prefab('rib_hills_ribs', size=(75, 58, 61), base=(37, 7, 30))
def rib_hills_ribs(g):
    """The biggest ribs of all. Yellow stones glow in them, and three chests are buried between them."""
    G = 7; h = lambda X, Z: G + np.maximum(0, 6 - np.hypot((X - 37) * .5, Z - 30) * .34) + 1.4 * g.noise(X, Z, 9, 2); land(g, lambda X, Z: np.where(np.hypot((X - 37) / 37, (Z - 30) / 30) < 1, np.maximum(G - 1, h(X, Z)), np.nan), deep=6, clear=3); at = lambda x, z: next(y for y in range(G + 12, 0, -1) if g.get(x, y, z) not in (None, 'air'))
    for i, x in enumerate((12, 25, 38, 51, 63)):
        rib(g, x, G - 2, 30, 25 - abs(i - 2) * 2, 48 - abs(i - 2) * 6, 3, OLD, lean=3)
        for s in (-1, 1):
            for k, a in enumerate((-12, 4, 22)): b = math.radians(a); w = 25 - abs(i - 2) * 2; hh = 48 - abs(i - 2) * 6; q = (x, G - 2 + hh * .22 + hh * .78 * math.sin(b), 30 + s * w * math.cos(b)); g.where(q[0] - 3, q[1] - 2, q[2] - 3, q[0] + 3, q[1] + 2, q[2] + 3, lambda X, Y, Z, q=q, k=k: (np.hypot(np.hypot(X - q[0], Y - q[1]), Z - q[2] - s * -.6) < 2.3) & ((X * 3 + Y * 5 + Z * 7 + k) % 4 < 2), lambda X, Y, Z: None if g.free(X, Y, Z) else 'bone_amber_ore')
    limb(g, [(4, G + 1, 30), (37, G + 5, 30), (70, G + 1, 30)], [2.4, 3, 2.4], 'mossy_vertebra')
    # three hidden chests: under a stone, behind a root, in a bone
    for x, z, f in ((18, 18, 'south'), (44, 43, 'north'), (57, 21, 'west')):
        y = at(x, z); g.box(x - 1, y - 2, z - 1, x + 1, y, z + 1, 'air'); g.box(x - 1, y - 3, z - 1, x + 1, y - 3, z + 1, 'marl'); g.walls(x - 2, y - 2, z - 2, x + 2, y - 1, z + 2, 'marl'); g.set(x, y - 2, z, f'chest[facing={f}]'); g.mark('chest', x, y - 2, z); d = {'south': (0, 1), 'north': (0, -1), 'west': (-1, 0)}[f]; g.set(x + d[0], y - 2, z + d[1], 'marl_brick_slab[type=bottom]'); g.set(x + d[0], y - 1, z + d[1], 'air')
        g.box(x - 1, y, z - 1, x + 1, y, z + 1, 'giant_hide'); g.box(x + d[0], y, z + d[1], x + d[0], y, z + d[1], 'air'); g.set(x + d[0] * 2, y - 1, z + d[1] * 2, 'marl_brick_slab[type=bottom]'); g.set(x + d[0] * 2, y, z + d[1] * 2, 'air'); g.sphere(x - d[0] * 2, y + 1, z - d[1] * 2, 1.6, OLD); g.soft(x - d[0], y + 1, z - d[1], 'fern')
        for k in range(1, 8):   # the land rises towards the middle: steps down to the chest, cut into it
            X, Z = x + d[0] * k, z + d[1] * k; top = at(X, Z)
            if k > 2 and top < y - 3 + k: break
            g.box(X, y - 2 + k, Z, X, max(top, y + 1), Z, 'air'); g.set(X, y - 3 + k, Z, 'marl_brick_slab[type=bottom]')
    for m, x, z in (('wrong_bone', 31, 22), ('wrong_bone', 46, 34), ('wrong_bone', 20, 36), ('ribwalker', 33, 42), ('ribwalker', 52, 24)): g.mark(f'foe:{m}', x, at(x, z) + 1, z)
    for x, z in ((30, 14), (44, 14), (10, 40), (64, 40), (31, 50)): y = at(x, z); g.box(x, y + 1, z, x, y + 3, z, 'ribwood_wall'); g.set(x, y + 4, z, LAMP)


# --- what the land grows ----------------------------------------------------------------------------------------------
@prefab('bone_tree', (13, 18, 13))
def bone_tree(g): bone_tree_at(g, 6, 1, 6, 11, mix(('rust_leaves', 5), ('leaf_thatch', 1)))
@prefab('bone_tree_green', (11, 15, 11))
def bone_tree_green(g): bone_tree_at(g, 5, 1, 5, 8, 'moss_leaves')
@prefab('bone_tree_gold', (13, 19, 13))
def bone_tree_gold(g): bone_tree_at(g, 6, 1, 6, 12, mix(('gold_leaves', 5), ('ember_leaves', 2)))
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
@prefab('heap_mushroom', (9, 11, 9))
def heap_mushroom(g): g.box(4, 0, 4, 4, 6, 4, 'mushroom_stem'); g.dome(4, 6, 4, 4, 'red_mushroom_block', h=3, inside=None); g.disc(4, 6, 4, 3, 'air'); g.set(4, 6, 4, 'shroomlight')
@prefab('steam_vent', (7, 4, 7))
def steam_vent(g): g.sphere(3, 0, 3, 3, LOAM, squash=.6); g.set(3, 1, 3, 'hay_block'); g.set(3, 2, 3, 'campfire[lit=true]')
@prefab('beetle_husk', (9, 5, 7))
def beetle_husk(g): g.sphere(4, 0, 3, 3.4, mix(('black_terracotta', 5), ('orange_terracotta', 1)), t=1, squash=.8, inside='air'); g.box(4, 0, 0, 4, 3, 1, 'air')
@prefab('wheat_clump', (5, 2, 5))
def wheat_clump(g): g.disc(2, 0, 2, 2, 'farmland[moisture=7]'); g.disc(2, 1, 2, 2, mix(('wheat[age=7]', 3), ('wheat[age=5]', 2)))
@prefab('medlar_tree', (11, 14, 11))
def medlar_tree(g): medlar_at(g, 5, 1, 5, 8)
@prefab('pumpkin_patch', (7, 3, 7))
def pumpkin_patch(g): [g.set(x, 1, z, 'pumpkin') for x, z in ((1, 2), (4, 1), (5, 4), (2, 5))]; g.disc(3, 0, 3, 2, 'coarse_dirt')
@prefab('jaw_rock', (9, 7, 9))
def jaw_rock(g): limb(g, [(1, 0, 1), (4, 1, 7), (7, 0, 1)], [1.3, 1.5, 1.3], OLD); [g.box(x, 1, z, x, 3, z, 'tooth_tile') for x, z in ((2, 4), (6, 4), (4, 7), (1, 2), (7, 2))]


# lamps where tools/light.py found it too dark, from the base cell
LIGHT = {'village': '73,1,-1,p -33,1,19,p -71,1,36,p -33,1,37,p -16,1,37,p -31,1,9,p -24,1,38,p -59,1,58,p -32,5,-25,h4 -40,1,43,p 70,5,4,h2 -28,1,24,p -46,0,20,p -8,1,36,p 81,1,0,p -60,1,48,p -45,11,-11,h0 -77,1,38,p 21,5,-7,h0 -32,1,44,p -42,1,36,p 10,5,-7,h0 21,6,31,h2 70,5,-7,h1 -23,6,-24,h4 13,6,-31,h1 10,5,15,h4 94,12,-10,h3 -40,5,-25,h4 -53,1,24,p -9,6,-31,h2 32,5,15,h4 96,12,8,h3 -29,1,34,p 67,5,1,h2 32,6,45,h1 25,5,-16,h1 -71,6,-34,h1 6,6,-17,h0 -32,5,-25,h4 70,5,4,h2 -45,10,-10,h0 20,5,-7,h0 21,6,31,h2 10,5,-7,h0 -25,6,-24,h4 72,5,-7,h1 13,5,15,h4 12,6,-31,h1 -39,5,-25,h4 -8,6,-31,h0 96,12,8,h3 32,5,15,h4 94,12,-10,h3 6,6,-17,h0 -71,6,-33,h2 67,5,1,h2 33,6,44,h1 24,6,-17,h0 -34,5,-25,h0 70,5,4,h2 -45,10,-10,h0 18,5,-7,h0 21,6,31,h2 11,5,-7,h0 -23,7,-25,h2 72,5,-7,h1 13,5,15,h4 12,6,-31,h1 35,5,15,h4 96,12,-8,h3 96,12,8,h3 -40,5,-25,h4 33,6,45,h1 7,6,-17,h0 -72,6,-33,h1 24,6,-17,h0 67,5,1,h2 -34,5,-25,h0 70,5,4,h2 -45,10,-10,h0 18,5,-7,h0 21,6,31,h2 11,5,-7,h0 -23,7,-25,h2 72,5,-7,h1 13,5,15,h4 12,6,-31,h1 35,5,15,h4 96,12,-8,h3 96,12,8,h3 -40,5,-25,h4 33,6,45,h1 7,6,-17,h0 -72,6,-33,h1 24,6,-17,h0 67,5,1,h2 -66,1,34,p -56,1,53,p -38,1,21,p -31,1,29,p'}


# --- where everything lies --------------------------------------------------------------------------------------------
site('village', 'Rib Village', 0, icon='house', known=True, safe=True, pad=12, hint='Safe. Forge, kitchen, shops and beds between giant ribs.')
site('gardens', 'The Village Gardens', 0, at=(-58, 99), icon='tree', known=True, pad=4, hint='Rosemary, onions, tomatoes and a few peas.')
site('giants_hand', "The Giant's Hand", 370, 200, icon='skull', known=True, pad=16, hint='The bone arm you can see from everywhere. The altar is the stone table at its foot.')
spread('gardens', ['gardens_wild'], zones=['gardens'])
spread('orchard', ['orchard_rows'], zones=['orchard'])
spread('footprint_pond', ['footprint_pond'], zones=['pond_meadows'], pad=8)
spread('giants_coat', ['giants_coat'], zones=['pond_meadows', 'orchard'], pad=8)
spread('rib_hills', ['rib_hills_ribs'], zones=['rib_hills'], pad=8)

from patch import patch  # noqa: E402
from wk import cur  # noqa: E402

ROOMS = {'village': '-34,5,-25 70,5,4 -45,10,-10 18,5,-7 21,6,31 11,5,-7 -23,7,-25 72,5,-7 13,5,15 12,6,-31 35,5,15 96,12,-8 96,12,8 -40,5,-25 33,6,45 7,6,-17 -72,6,-33 24,6,-17 67,5,1 74,5,5 -30,5,-25 21,5,-7 -25,6,-24 -43,5,-9 94,12,-10 98,12,-5 1,5,15 72,5,7 98,12,4 25,5,14 94,12,10 -33,4,-21 76,5,3 70,5,-5 9,5,15 19,6,33 6,5,-7 78,12,12 -34,3,13 -21,6,-25 78,12,-12 48,5,14 -45,12,-16'}   # indoors, unseen
patch(cur, {k: {'lamps lantern ribwood_wall': v, 'light[level=13]': ROOMS[k]} for k, v in LIGHT.items()})
