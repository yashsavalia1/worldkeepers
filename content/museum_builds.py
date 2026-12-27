"""The buildings of the Clock Museum: the Museum Hall, the Tea Garden, the Stranded Ferry, the Storage Yards, the Closed Wing, and what stands about on the land."""
import math
import numpy as np
from wk import *
from rooms import spread
from wk import PLAIN
from museum_rooms import dial, knight, CRATE, BOXES, heap, pic_at

MEANT = [('*', None, 'hangs:chain', 'ropes drawn aslant'), ('*', None, 'loose:leaves', 'a branch of a tree'), ('rotunda', None, 'loose:bone_block', 'the great skeleton'), ('rotunda', None, 'loose:smooth_quartz', 'the great skeleton'),
         ('*', None, 'loose:white_wool', 'steam, a sail'), ('rotunda', (-9, -40, -9, 9, -20, 9), 'table', 'steps of the free stair'),
         ('lighthouse_light_stairs', None, 'table', 'steps of the free stair'), ('lighthouse_store_stairs', None, 'table', 'steps of the free stair')]

CX, CZ, G = 64, 64, 40          # middle of the hall in its grid, and its floor
RSIZE, RBASE = (129, 182, 158), (CX, G, CZ)

COP = 'waxed_oxidized_cut_copper'
rnd = lambda X, Y, Z: np.abs(np.sin(X * 12.9898 + Y * 78.233 + Z * 37.719) * 43758.5453) % 1
def pol(k, r): a = math.radians(k * 30); return CX + r * math.sin(a), CZ - r * math.cos(a)
HR, LEVELS, SPRING, RISE = 46, (26, 38, 50), 64, 50
VAULT = G - 34
pr = lambda X, Z: np.hypot(X - CX, Z - CZ)
pa = lambda X, Z: np.degrees(np.arctan2(X - CX, CZ - Z)) % 360
off = lambda a, deg: np.abs((a - deg + 180) % 360 - 180)
def at_(deg, r): a = math.radians(deg); return round(CX + r * math.sin(a)), round(CZ - r * math.cos(a))
def band(g, r0, r1, y0, y1, m, test=None):
    """A round wall or floor between two radii, optional test(angle, Y, radius)."""
    g.where(CX - r1 - 1, y0, CZ - r1 - 1, CX + r1 + 1, y1, CZ + r1 + 1, lambda X, Y, Z: (pr(X, Z) >= r0) & (pr(X, Z) < r1) & (True if test is None else test(pa(X, Z), Y, pr(X, Z))), m)
def panel(g, deg, y0, y1, half, m, test=None, r0=46, r1=47.2):
    """A piece of the round inner wall, half blocks wide to each side of deg. test(u, v): u along the wall, v up from y0."""
    k = math.pi / 180 * r0; band(g, r0, r1, y0, y1, m, lambda a, Y, r: (np.abs((a - deg + 180) % 360 - 180) * k <= half + .3) & (True if test is None else test(((a - deg + 180) % 360 - 180) * k, Y - y0)))
# --- what hangs in the frames: colour of a point u -1..1, v 0..1 ---
PICTURES = {
    'sun': (('black_concrete', lambda u, v: True), ('orange_terracotta', lambda u, v: np.hypot(u, (v - .55) * 1.2) < .62), ('shroomlight', lambda u, v: np.hypot(u, (v - .55) * 1.2) < .36), ('brown_terracotta', lambda u, v: v < .18 + .1 * (np.sin(u * 14) > 0))),
    'road': (('blue_terracotta', lambda u, v: True), ('light_blue_terracotta', lambda u, v: v > .75), ('gray_concrete', lambda u, v: np.abs(u) < .55 * (1 - v)), ('ochre_froglight', lambda u, v: (np.abs(np.abs(u) - .62 * (1 - v)) < .1) & (np.floor(v * 7) % 2 == 0))),
    'bed': (('purple_terracotta', lambda u, v: True), ('white_concrete', lambda u, v: (np.abs(u) < .7) & (v < .42)), ('light_blue_concrete', lambda u, v: (u > -.25) & (u < .7) & (v < .5) & (v > .12)), ('yellow_concrete', lambda u, v: np.hypot(u - .55, (v - .82) * .8) < .16)),
    'hand': (('brown_concrete', lambda u, v: True), ('bone_block', lambda u, v: (np.abs(u) < .42) & (v < .45)), ('bone_block', lambda u, v: (v >= .4) & (v < .9 - np.abs(u) * .5) & (np.abs(u) < .5) & (np.floor((u + 1) * 7) % 2 == 0))),
    'moon': (('black_concrete', lambda u, v: True), ('light_gray_concrete', lambda u, v: np.hypot(u + .15, (v - .55) * .9) < .4), ('black_concrete', lambda u, v: np.abs(u + .15 - (v - .55) * .8) < .06), ('sea_lantern', lambda u, v: (np.sin(u * 40) * np.cos(v * 37) > .9))),
    'door': (('green_terracotta', lambda u, v: True), ('dark_oak_planks', lambda u, v: (np.abs(u) < .42) & (v < .86)), ('ochre_froglight', lambda u, v: (np.abs(u + .1) < .16) & (v < .7)), ('gold_block', lambda u, v: np.hypot(u - .28, (v - .4)) < .09)),
    'garden': (('light_blue_concrete', lambda u, v: True), ('white_concrete', lambda u, v: np.hypot(u * .6, v - .8) < .2), ('lime_concrete', lambda u, v: v < .4 + .1 * np.sin(u * 5)), ('red_concrete', lambda u, v: np.hypot(u - .3, v - .4) < .13)),
    'whale': (('cyan_terracotta', lambda u, v: True), ('light_gray_concrete', lambda u, v: np.hypot(u + .1, (v - .5) * 1.8) < .55), ('white_concrete', lambda u, v: (np.hypot(u + .1, (v - .42) * 1.8) < .45) & (v < .42)), ('light_gray_concrete', lambda u, v: (u > .4) & (np.abs(v - .5) < (u - .35) * .7) & (np.abs(v - .5) > (u - .55) * .5)), ('black_concrete', lambda u, v: np.hypot(u + .4, v - .55) < .06)),
}
def picture(g, deg, y, w, h, kind, r0=46, frame='gilded_panel'):
    panel(g, deg, y - 1, y + h, w / 2 + 1, frame, r0=r0)
    for m, f in PICTURES[kind]: panel(g, deg, y, y + h - 1, w / 2, m, lambda u, v, f=f: f(u / (w / 2), (v + .5) / h), r0=r0)
# --- the thing that hangs from the dome: 150 blocks from its teeth to its tail ---
def curve(points, n=700):
    p = [np.array(q, float) for q in points]; p = [2 * p[0] - p[1], *p, 2 * p[-1] - p[-2]]; out = []
    for t in np.linspace(0, len(points) - 1.0001, n): i = int(t); u = t - i; a, b, c, d = p[i:i + 4]; out.append(.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u * u + (3 * b - a - 3 * c + d) * u ** 3))
    return np.array(out)
def leviathan(g):
    way = curve([(0, 31, 7), (0, 35, -3), (-5, 40, -13), (-15, 45, -17), (-23, 50, -8), (-22, 54, 5), (-10, 58, 18), (8, 61, 22), (22, 66, 8), (22, 71, -9), (8, 76, -21), (-9, 81, -18), (-18, 86, -3), (-11, 91, 10), (2, 95, 10), (8, 98, 2)])
    d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(way, axis=0), axis=1))]; L = d[-1]; P = lambda s: np.array([np.interp(s, d, way[:, i]) for i in range(3)]); o = np.array([CX, G, CZ])
    for s in np.arange(5, L, .6): t = s / L; g.sphere(*(P(s) + o), .55 if t < .7 else .2, 'smooth_quartz')
    up = np.array([0, 1., 0])
    for i, s in enumerate(np.arange(8, L - 5, 5.6)):
        t = s / L; c = P(s); f = P(s + .5) - P(s - .5); f /= np.linalg.norm(f); side = np.cross(f, up); side /= np.linalg.norm(side); u = np.cross(side, f)
        g.sphere(*(c + o), 1.5 * (1 - t) + .55, 'bone_block'); h = 3.4 * (1 - t) ** .7 + .6; g.line(tuple(c + o + u), tuple(c + o + u * h - f * h * .5), 'smooth_quartz')
        big = 7.8 * math.sin(min(1, .24 + t * 3.1) * math.pi / 2) * (1 - max(0, t - .34) / .66) ** 1.3
        if big > 1.2 and t < .8:
            for q in (-1, 1): g.fill([tuple(np.floor(c + o + side * q * big * math.sin(a) * .95 + u * big * (math.cos(a) - .85) + f * (a * .7) + .5)) for a in np.linspace(.25, 2.75 if t < .5 else 2.2, int(big * 9))], 'smooth_quartz' if i % 3 else 'bone_block')
        if i % 4 == 2: x, y, z = (c + o + u * 2).astype(int); g.where(x, y + 1, z, x, G + SPRING + RISE, z, lambda X, Y, Z: ((X - CX) ** 2 + (Z - CZ) ** 2) / 46. ** 2 + ((Y - G - SPRING) / RISE) ** 2 < 1, 'chain')
    # flippers, five long fingers each
    for s, l in ((30, 17), (92, 9)):
        c = P(s) + o; f = P(s + 1) - P(s - 1); f /= np.linalg.norm(f); side = np.cross(f, up); side /= np.linalg.norm(side)
        for q in (-1, 1):
            e = c + side * q * l * .42 - up * l * .22; g.line(tuple(c + side * q * 2), tuple(e), 'bone_block', .9)
            for k in range(5): m = e + side * q * l * .32 - up * l * .3 + f * (k - 1.5) * l * .1; g.line(tuple(e), tuple(m), 'old_bone', .3); g.line(tuple(m), tuple(m + f * (k - 1) * l * .14 - up * l * .3 + side * q * l * .1), 'old_bone')
    # the skull looks at whoever comes in: long jaws, lamps in the eyes, teeth like fence posts
    x, y, z = CX, G + 31, CZ + 6; tilt = lambda Z: -(Z - z) * .22; e = lambda X, Y, Z, w, h, l, dy, dz: ((X - x) / w) ** 2 + ((Y - y - dy - tilt(Z)) / h) ** 2 + ((Z - z - dz) / l) ** 2
    g.where(x - 7, y - 5, z - 9, x + 7, y + 9, z + 9, lambda X, Y, Z: e(X, Y, Z, 5.6, 4.6, 6.6, 2, -2) < 1, 'bone_block'); g.where(x - 6, y - 8, z, x + 6, y + 6, z + 18, lambda X, Y, Z: (Y - y - tilt(Z) > -1.2) & (Y - y - tilt(Z) < 3.4 - (Z - z) * .1) & (np.abs(X - x) < 4.3 - (Z - z) * .17), 'smooth_quartz')
    g.where(x - 6, y - 8, z + 1, x + 6, y + 6, z + 18, lambda X, Y, Z: (Y - y - tilt(Z) > -1.2) & (Y - y - tilt(Z) < .6) & (np.abs(X - x) < 2.9 - (Z - z) * .15), 'black_concrete'); g.box(x, y + 3, z - 3, x, y + 7, z - 3, 'smooth_quartz')
    for a in (-1, 1):
        g.sphere(x + a * 4.2, y + 2.4, z + 3, 2.1, 'black_concrete'); g.sphere(x + a * 4.6, y + 2.6, z + 3.8, 1.1, 'ochre_froglight'); g.sphere(x + a * 1.3, y - 1.2, z + 15.6, .8, 'black_concrete')
        for i in range(0, 17): g.set(x + a * max(1, round(4.2 - i * .19)), y - 5 - round(i * .52), z + i, 'smooth_quartz'); g.set(x + a * max(1, round(4.2 - i * .19)), y - 4 - round(i * .52), z + i, 'bone_block')
        for i in range(3, 16, 2): w = round(4 - i * .17); g.box(x + a * w, round(y - 3 + tilt(z + i)), z + i, x + a * w, round(y - 1 + tilt(z + i)), z + i, 'quartz_pillar'); g.set(x + a * max(1, w), y - 3 - round(i * .52), z + i, 'quartz_pillar')
        g.box(x + a * 5, y - 5, z - 3, x + a * 5, y + 1, z - 2, 'bone_block')
    g.box(x - 1, y - 13, z + 16, x + 1, y - 13, z + 17, 'smooth_quartz')
    for a in (-3, 3): g.where(x + a, y + 5, z - 2, x + a, G + SPRING + RISE, z - 2, lambda X, Y, Z: ((X - CX) ** 2 + (Z - CZ) ** 2) / 46. ** 2 + ((Y - G - SPRING) / RISE) ** 2 < 1, 'chain')
def vault(g):
    """Deep under the hall: a black well, and at its north side a clock whose face is the door to the Night Shift."""
    F = VAULT; g.cyl(CX, F - 4, CZ, 24, G - F, 'night_marble'); g.cyl(CX, F + 1, CZ, 20, 30, 'air'); g.disc(CX, F, CZ, 20, 'black_glazed_terracotta'); g.disc(CX, F, CZ, 19, 'night_marble'); g.ring(CX, F, CZ, 16, 'brass'); g.ring(CX, F, CZ, 9, 'brass')
    band(g, 0, 19, F, F, 'star_pane', lambda a, Y, r: (np.floor(r * 3.3 + a * 1.7) % 23 == 0) & (np.floor(a / 7 + r) % 5 == 1))
    for k in range(24):
        deg = k * 15 + 7.5; x, z = at_(deg, 19.6); g.box(x, F + 1, z, x, F + 30, z, 'night_marble')
        if off(deg, 0) > 28: band(g, 20, 21.2, F + 1, F + 22, 'card_drawers', lambda a, Y, r: (off(a, k * 15) < 5.5) & ((Y - F) % 8 > 1))
    for y in (F + 9, F + 17, F + 25): band(g, 19.4, 20.8, y, y, 'brass')
    # 
    # the clock
    z, y = CZ - 17, F + 6; g.box(CX - 8, F + 1, CZ - 21, CX + 8, F + 15, z, 'night_marble'); d = lambda X, Y: np.hypot(X - CX, Y - y)
    g.where(CX - 9, F + 1, z - 1, CX + 9, F + 16, z + 1, lambda X, Y, Z: d(X, Y) < 7.4, 'gilded_panel'); g.where(CX - 9, F + 1, z - 1, CX + 9, F + 16, z + 1, lambda X, Y, Z: d(X, Y) < 6.4, 'marble'); g.where(CX - 9, F + 1, z - 2, CX + 9, F + 16, z + 1, lambda X, Y, Z: d(X, Y) < 4.4, 'air'); g.where(CX - 9, F + 1, z - 2, CX + 9, F + 16, z - 2, lambda X, Y, Z: d(X, Y) < 5.4, 'midnight_pane')
    for k in range(12): a = math.radians(k * 30); g.set(CX + round(5.6 * math.sin(a)), y + round(5.6 * math.cos(a)), z + 1, 'gallery_lamp' if k % 3 == 0 else 'brass')
    g.box(CX - 3, F + 1, z - 1, CX + 3, F + 1, z + 1, 'night_marble'); [g.set(CX + a, F + 1, z + 2, 'night_marble_stairs[facing=north]') for a in range(-3, 4)]
    g.mark('gate:night_shift', CX, F + 2, z)
    for s in (-1, 1): x = CX + s * 11; g.box(x - 1, F + 1, CZ - 15, x + 1, F + 2, CZ - 14, 'plinth_stone'); g.box(x, F + 3, CZ - 15, x, F + 6, CZ - 15, 'night_marble'); g.box(x - 1, F + 5, CZ - 15, x + 1, F + 5, CZ - 15, 'night_marble'); g.set(x, F + 7, CZ - 15, 'gallery_lamp'); g.box(x + s, F + 3, CZ - 14, x + s, F + 5, CZ - 14, 'brass_rail'); g.set(x + s, F + 6, CZ - 14, 'soul_lantern')
    for a in range(20, 340, 32): x, z = at_(a + 10, 14); g.set(x, F + 1, z, 'soul_lantern' if a % 64 else 'candle[candles=3,lit=true]')
    g.mark('point:night_door', CX, F + 1, CZ - 9); g.set(CX + 7, F + 1, CZ - 9, 'night_board'); g.mark('point:night_board', CX + 7, F + 1, CZ - 9); g.mark('sign:The Night Shift. Rounds of enemies, for fun.', CX - 7, F + 2, CZ - 12)
    # the free stair, down through the middle of the clock floor
    a, y, n = math.pi, G - 1.0, 0
    while y > F + .4:
        for r in np.arange(4.6, 7.7, .4): x, z = round(CX + r * math.sin(a)), round(CZ - r * math.cos(a)); q = math.ceil(y - .01); g.box(x, q + 1, z, x, min(q + 4, G - 1), z, 'air'); g.set(x, q, z, f'night_marble_slab[type={"bottom" if q - y > .3 else "top"}]')
        for r in (4.0, 8.2): x, z = round(CX + r * math.sin(a)), round(CZ - r * math.cos(a)); q = math.ceil(y - .01); g.free(x, q, z) and (g.set(x, q, z, 'brass'), g.soft(x, q + 1, z, 'brass_rail'))
        n % 14 == 7 and g.set(round(CX + 8.2 * math.sin(a)), math.ceil(y - .01) + 2, round(CZ - 8.2 * math.cos(a)), 'soul_lantern'); a += .5 / 6.2 / .5 * .5; y -= .25; n += 1
    g.cyl(CX, G - 3, CZ, 8, 3, 'night_marble')
def opening(g, x, y, z):
    """The middle of the clock floor, gone. y is the floor."""
    g.cyl(x, y - 3, z, 7.6, 4, 'air'); g.ring(x, y, z, 9, 'gilded_panel'); a, h = math.pi, y - 1.0
    while h > y - 4:
        for r in np.arange(4.6, 7.7, .4): X, Z = round(x + r * math.sin(a)), round(z - r * math.cos(a)); q = math.ceil(h - .01); g.set(X, q, Z, f'night_marble_slab[type={"bottom" if q - h > .3 else "top"}]')
        a += .25 / 6.2; h -= .125
    g.box(x + 5, y - 3, z, x + 7, y - 3, z, 'brass'); g.ring(x, y + 1, z, 9, 'brass_rail'); g.box(x - 3, y + 1, z + 7, x + 3, y + 1, z + 10, 'air'); [g.box(x + a, y + 1, z + 9, x + a, y + 2, z + 9, 'brass') for a in (-4, 4)]; [g.set(x + a, y + 3, z + 9, 'soul_lantern') for a in (-4, 4)]
@build('night_stair', size=(21, 9, 21), base=(10, 4, 10))
def night_stair(g): opening(g, 10, 4, 10)
change({'attendant': 'done'}, [put('rotunda', 'night_stair')])

def shell_outside(g):
    g.cyl(CX, G - 3, CZ, 57, 3, 'plinth_stone'); g.cyl(CX, G, CZ, 56, 1, 'plinth_stone'); g.cyl(CX, G + 1, CZ, 54, 19, 'marble'); g.cyl(CX, G + 20, CZ, 50, SPRING - 20, 'marble')
    for y, r, m in ((1, 55, 'plinth_stone'), (12, 55, 'brass'), (19, 56, 'plinth_stone'), (36, 51, 'plinth_stone'), (49, 51, 'brass'), (62, 52, 'plinth_stone'), (63, 53, 'marble'), (64, 53, 'plinth_stone')): g.ring(CX, G + y, CZ, r, m, t=3)
    g.ring(CX, G + 20, CZ, 55, 'marble', t=1); g.ring(CX, G + 21, CZ, 55, 'brass_rail'); g.ring(CX, G + 65, CZ, 53, 'brass_rail'); g.cyl(CX, G + 20, CZ, 53, 1, COP, t=3)
    for a in range(0, 360, 10):
        x, z = at_(a, 54.6); g.box(x, G + 1, z, x, G + 18, z, 'plinth_stone'); x, z = at_(a + 5, 54); g.box(x, G + 4, z, x, G + 9, z, 'skylight'); g.box(x, G + 14, z, x, G + 17, z, 'skylight'); x, z = at_(a + 5, 53); g.box(x, G + 5, z, x, G + 8, z, 'gallery_lamp'); g.box(x, G + 15, z, x, G + 16, z, 'gallery_lamp')
        x, z = at_(a, 51); g.box(x, G + 21, z, x, G + 61, z, 'plinth_stone')
    for k in range(12):
        for y0, y1 in ((23, 34), (38, 47), (51, 60)): band(g, 46, 51, G + y0, G + y1, 'skylight', lambda a, Y, r: (off(a, k * 30 + 0) * r * .01745 < 2.2 - np.maximum(0, Y - G - y1 + 2) * .8))
        for r in np.arange(51, 57, .5): x, z = at_(k * 30 + 15, r); h = 20 + (57 - r) * 6.2; g.box(x, G + 20, z, x, G + h, z, 'plinth_stone'); g.set(x, G + h + 1, z, COP)
        x, z = at_(k * 30 + 15, 53); g.box(x, G + 65, z, x, G + 68, z, 'plinth_stone'); g.set(x, G + 69, z, 'gallery_lamp')
    # towers, one an hour, each taller than the one before
    for k in (1, 2, 4, 5, 7, 8, 10, 11, 12):
        x, z = map(round, pol(k, 55)); h = 28 + k * 5; g.cyl(x, G - 3, z, 6, 4, 'plinth_stone'); g.cyl(x, G + 1, z, 5, h, 'marble')
        for y in range(6, h - 2, 7):
            g.ring(x, G + y, z, 5, 'plinth_stone' if y % 2 else 'brass')
            for dx, dz in DIRS_: g.box(x + dx * 5, G + y + 2, z + dz * 5, x + dx * 5, G + y + 4, z + dz * 5, 'skylight'); g.set(x + dx * 4, G + y + 3, z + dz * 4, 'gallery_lamp')
        g.ring(x, G + h + 1, z, 6, 'brass', t=3); g.ring(x, G + h + 2, z, 6, 'marble'); [g.box(*at_x(x, z, a, 5), G + h + 2, G + h + 6) for a in ()]
        for a in range(0, 360, 45): px, pz = x + 5 * math.cos(math.radians(a)), z + 5 * math.sin(math.radians(a)); g.box(px, G + h + 2, pz, px, G + h + 6, pz, 'marble')
        g.set(x, G + h + 3, z, 'gallery_lamp'); g.box(x, G + h + 4, z, x, G + h + 7, z, 'chain'); g.ring(x, G + h + 7, z, 6, 'brass', t=2); g.cone(x, G + h + 8, z, 6, 11, COP); g.box(x, G + h + 19, z, x, G + h + 21, z, 'brass'); g.set(x, G + h + 22, z, 'gallery_lamp')
DIRS_ = ((1, 0), (-1, 0), (0, 1), (0, -1))
def dome(g):
    s = RISE / HR; e = lambda X, Y, Z: np.sqrt((X - CX) ** 2 + (Z - CZ) ** 2 + ((Y - G - SPRING) / s) ** 2); box = (CX - 48, G + SPRING, CZ - 48, CX + 48, G + SPRING + RISE + 3, CZ + 48)
    out = lambda X, Y, Z: (e(X, Y, Z) >= HR) & (e(X, Y, Z) < HR + 1.7); h = lambda Y: Y - G - SPRING
    g.where(*box, out, 'midnight_pane'); g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (h(Y) + 3 * np.sin(pa(X, Z) / 17) + rnd(X, Y, Z) * 4 < 21), 'violet_pane'); g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (h(Y) + 3 * np.sin(pa(X, Z) / 23 + 1) + rnd(X, Y, Z) * 3 < 8), 'dusk_pane')
    g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (h(Y) > 9) & (rnd(X, Y, Z) > .975), 'star_pane')
    # two moons, one of them mended, and a shooting star that has not moved since it opened
    dirs = lambda deg, el: np.array([math.cos(el) * math.sin(math.radians(deg)), math.sin(el), -math.cos(el) * math.cos(math.radians(deg))])
    def moon(deg, el, r, m, crack=None):
        v = dirs(deg, math.radians(el)); f = lambda X, Y, Z: np.arccos(np.clip(((X - CX) * v[0] + h(Y) / s * v[1] + (Z - CZ) * v[2]) / np.maximum(1, e(X, Y, Z)), -1, 1)) * HR; g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (f(X, Y, Z) < r), m)
        if crack: g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (f(X, Y, Z) < r) & (np.abs(h(Y) - HR * s * v[1] - np.sin((X - CX) * 1.1) * 1.5) < .8), crack)
        else: g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (f(X, Y, Z) < r) & (rnd(np.floor(X / 2), np.floor(Y / 2), np.floor(Z / 2)) > .75), 'end_stone')
    moon(-22, 38, 8, 'sea_lantern'); moon(48, 30, 5, 'ochre_froglight', 'gilded_panel'); arcs = lambda deg, t, r=HR + .8: (CX + r * math.cos(t) * math.sin(math.radians(deg)), G + SPRING + r * s * math.sin(t), CZ - r * math.cos(t) * math.cos(math.radians(deg)))
    g.fill([arcs(-70 + 30 * q, .75 + .22 * q) for q in np.linspace(0, 1, 60)], 'star_pane')
    for k in range(12): g.fill([arcs(k * 30 + 15, t) for t in np.linspace(0, 1.45, 260)], 'brass')
    for t in (.36, .78, 1.1): g.fill([arcs(a, t) for a in np.arange(0, 360, .6)], 'brass')
    # outside: two hands, a quarter to closing, and they close at six
    for deg, t0, w in ((270, .08, 3.2), (172.5, .62, 4)):
        for o in np.linspace(-w, w, 11): g.fill([(lambda p: (p[0] + (o if 90 < deg < 200 else 0), p[1], p[2] + (0 if 90 < deg < 200 else o)))(arcs(deg, t, HR + 2.4)) for t in np.linspace(t0, 1.44, 260)], 'dark_oak_planks')
    # the lantern on top, one sees it from the snow
    y = G + SPRING + RISE; g.cyl(CX, y - 2, CZ, 12, 3, 'brass'); g.tube(CX, y + 1, CZ, 11, 9, 'skylight', t=1); g.cyl(CX, y + 1, CZ, 3, 5, 'gallery_lamp')
    for k in range(12): x, z = at_(k * 30, 11); g.box(x, y + 1, z, x, y + 9, z, 'marble')
    g.ring(CX, y + 10, CZ, 12, 'brass', t=2); g.dome(CX, y + 10, CZ, 11, COP, h=8, inside='air'); g.box(CX, y + 18, CZ, CX, y + 24, CZ, 'brass'); g.set(CX, y + 25, CZ, 'gallery_lamp'); g.ring(CX, y + 21, CZ, 2, 'brass')
def gear(g, x, y, z, r, axis, m='brass', teeth=None, hub='gilded_panel'):
    """A cogwheel. axis: the way its axle points."""
    n = teeth or int(r * 2.2); lo = {'x': (x - 1, y - r - 2, z - r - 2, x + 1, y + r + 2, z + r + 2), 'y': (x - r - 2, y - 1, z - r - 2, x + r + 2, y + 1, z + r + 2), 'z': (x - r - 2, y - r - 2, z - 1, x + r + 2, y + r + 2, z + 1)}[axis]
    def f(X, Y, Z):
        a, b, t = {'x': (Y - y, Z - z, X - x), 'y': (X - x, Z - z, Y - y), 'z': (X - x, Y - y, Z - z)}[axis]; d, w = np.hypot(a, b), np.arctan2(b, a); rim = (d <= r) & (d > r * .74); tooth = (d > r) & (d <= r + 1.8) & (np.cos(w * n) > 0); spoke = (d <= r) & (np.abs(np.sin(w * 2.5)) * d < 1); return (np.abs(t) < 1) & (rim | tooth | spoke)
    g.where(*lo, f, m); g.sphere(x, y, z, max(1.5, r * .22), hub)

# ======================================================================================================================
# What stands behind glass around the hall: a look at everything outside. A stage is 13 wide, 11 high, 13 deep, seen from the south (z=12).
# ======================================================================================================================
def stage(g, wall, floor): g.box(0, 0, 0, 12, 10, 12, 'air'); g.box(0, 0, 0, 12, 0, 12, floor); g.box(0, 1, 0, 12, 10, 0, wall); [g.light(x, 9, z, 14) for x, z in ((2, 10), (10, 10), (6, 5))]
def show_sea(g): stage(g, 'light_blue_concrete', 'dry_sand'); g.box(5, 1, 3, 7, 3, 5, 'red_terracotta'); g.box(5, 4, 3, 7, 6, 5, 'white_concrete'); g.box(5, 7, 3, 7, 7, 5, 'red_terracotta'); g.set(6, 8, 4, 'gallery_lamp'); g.rocks(2, 1, 8, 1.6, 'stone'); g.rocks(10, 1, 7, 1.6, 'andesite'); g.line((9, 1, 10), (10, 4, 10), 'dead_tube_coral_block')
def show_snow(g): stage(g, 'light_blue_concrete', 'snow_block'); g.tree(4, 1, 4, 'cherry', 6, log='spruce_log', leaves='cherry_leaves'); g.cone(9, 1, 4, 3, 4, 'snow_block'); g.set(9, 1, 9, 'snow[layers=3]'); g.set(3, 1, 9, 'snow[layers=2]')
def show_yard(g): stage(g, 'yellow_terracotta', 'packing_straw'); g.box(1, 1, 2, 4, 4, 5, CRATE); g.box(2, 5, 3, 3, 6, 4, CRATE); g.box(8, 1, 3, 11, 2, 6, CRATE); g.box(9, 3, 4, 10, 4, 5, CRATE); g.set(6, 1, 8, 'barrel[facing=up]')
def show_knight(g): stage(g, 'gallery_panel', 'parquet'); g.box(4, 1, 1, 8, 8, 1, 'red_wool'); [knight(g, x, 5) for x in (2, 6, 10)]
def show_clocks(g): stage(g, 'bricks', 'spruce_planks'); dial(g, 6, 6, 1, 4, 1, 3.4); dial(g, 2, 3, 1, 1, 0, 3); dial(g, 11, 8, 1, 1, 2, 5); [(g.box(x, 1, 5, x, 2, 5, 'dark_oak_planks'), g.set(x, 3, 5, 'old_clock')) for x in (2, 10)]
def show_ferry(g): stage(g, 'light_blue_concrete', 'clipped_lawn'); g.box(1, 1, 4, 11, 1, 6, 'dark_oak_planks'); g.box(2, 2, 3, 10, 3, 5, 'dark_oak_planks'); g.box(3, 4, 3, 9, 5, 4, 'dark_oak_planks'); g.box(6, 2, 6, 6, 2, 10, 'spruce_log[axis=z]'); g.box(4, 2, 9, 8, 2, 9, 'white_wool')
def show_garden(g): stage(g, 'light_blue_concrete', 'clipped_lawn'); g.garden(0, 0, 2, 12, 10, ('late_thyme_plant', 'late_thyme_plant', 'oxeye_daisy', 'short_grass'), 'clipped_lawn'); g.box(5, 1, 5, 7, 1, 7, 'buried_crate'); g.set(6, 2, 6, 'buried_crate')
def show_bones(g): stage(g, 'black_concrete', 'marble_floor'); g.line((2, 4, 5), (10, 5, 5), 'old_bone', .5); [(g.line((x, 5, 5), (x, 2, 3), 'old_bone'), g.line((x, 5, 5), (x, 2, 7), 'old_bone')) for x in (4, 6, 8)]; g.box(10, 5, 4, 12, 7, 6, 'smooth_quartz')
SHOWS = {1: show_sea, 2: show_knight, 4: show_ferry, 5: show_garden, 7: show_yard, 8: show_clocks, 10: show_snow, 11: show_bones}; TURNS = {11: 0, 1: 0, 2: 1, 4: 1, 5: 2, 7: 2, 8: 3, 10: 3}


# ======================================================================================================================
# The Museum Hall. Everything one needs stands under the dome, and one sees it all from the place where one arrives.
# ======================================================================================================================
@build('rotunda', size=RSIZE, base=RBASE)
def rotunda(g):
    shell_outside(g); vault(g); dome(g); g.cyl(CX, G + 1, CZ, 27, 14, 'air'); band(g, 0, HR, G + 13, G + SPRING + 1, 'air')
    g.disc(CX, G, CZ, 28, 'marble_floor'); g.ring(CX, G, CZ, 21, 'brass'); band(g, 21.4, 24.6, G, G, 'mosaic'); g.ring(CX, G, CZ, 9, 'brass'); g.disc(CX, G, CZ, 7, 'verde'); g.ring(CX, G, CZ, 4, 'brass')
    for k in range(12): a = math.radians(k * 30); g.line((CX + 5 * math.sin(a), G, CZ - 5 * math.cos(a)), (CX + 8 * math.sin(a), G, CZ - 8 * math.cos(a)), 'gilded_panel' if k % 3 == 0 else 'brass')
    band(g, 27.3, 28.8, G + 1, G + 10, 'gallery_panel'); band(g, 27.3, 28.8, G + 10, G + 11, 'gilded_panel')
    for k in range(12):
        x, z = pol(k + .5, 27); g.cyl(x, G + 1, z, 1, 10, 'marble'); g.cyl(x, G + 1, z, 1, 1, 'brass'); g.cyl(x, G + 10, z, 1, 1, 'brass')
        x, z = map(round, pol(k + .5, 41)); g.cyl(x, G + 13, z, 2, SPRING - 13, 'verde'); [g.cyl(x, G + y, z, 2.5, 1, 'gilded_panel') for y in (13, 14, 25, 37, 49, 61, 62)]; [g.box(x + dx * 2, G + 15, z + dz * 2, x + dx * 2, G + 60, z + dz * 2, 'plinth_stone') for dx, dz in DIRS_]
    # the galleries above. Nobody walks there, they carry the pictures
    band(g, 28, HR + .3, G + 12, G + 12, 'parquet'); band(g, 28, 29.2, G + 12, G + 12, 'brass'); band(g, 28, 29, G + 13, G + 13, 'brass_rail')
    for n, y in enumerate(LEVELS):
        m = ('gallery_panel', 'verde', 'gallery_panel')[n]; band(g, 40, HR + .3, G + y, G + y, 'parquet'); band(g, 40, 41.2, G + y, G + y, 'gilded_panel'); band(g, 40, 41, G + y + 1, G + y + 1, 'brass_rail'); band(g, 41, HR + .3, G + y - 1, G + y - 1, m); band(g, HR, HR + 1.2, G + y + 1, G + y + 11, m)
        band(g, 40, 41.4, G + y - 6, G + y - 1, m, lambda a, Y, r: ((Y - G - y + 6) / 5.2) ** 2 + (np.abs((a % 30) - 30 * ((a % 30) > 15)) * .7156 / 8.6) ** 2 > 1); band(g, 39.6, 40.4, G + y - 1, G + y - 1, 'gilded_panel')
        for k in range(36):
            if k % 3 != 1: x, z = at_(k * 10, 43.5); g.set(x, G + y - 1, z, 'gallery_lamp')
    band(g, 38.5, HR + .3, G + 63, G + 63, 'marble'); band(g, 38, 39.5, G + 62, G + 63, 'gilded_panel'); band(g, 38.4, 39.4, G + 64, G + 64, 'brass_rail'); band(g, 40, 41.4, G + 56, G + 62, 'plinth_stone', lambda a, Y, r: ((Y - G - 56) / 6.2) ** 2 + (np.abs((a % 30) - 30 * ((a % 30) > 15)) * .7156 / 8.6) ** 2 > 1); band(g, HR, HR + 1.2, G + 13, G + 25, 'gallery_panel'); band(g, HR, HR + 1.2, G + 62, G + 63, 'gilded_panel')
    for a in range(0, 360, 10): x, z = at_(a, 43); g.set(x, G + 62, z, 'gallery_lamp')
    kinds = list(PICTURES)
    for n, y in enumerate((13, *LEVELS)):
        for k in range(12):
            deg = k * 30; what = (k * 5 + n * 3) % 5
            for q in (-9, 9): panel(g, deg + q, G + y + (n > 0), G + y + 8, .6, 'plinth_stone'); x, z = at_(deg + q, 45.4); g.set(x, G + y + 7, z, 'gallery_lamp')
            if what in (0, 3): picture(g, deg, G + y + 3, 9, 6, kinds[(k + n * 4) % len(kinds)])
            elif what == 1: panel(g, deg, G + y + 1, G + y + 9, 6, 'bookshelf', lambda u, v: v % 3 != 2); panel(g, deg, G + y + 1, G + y + 9, 6, 'brass', lambda u, v: v % 3 == 2)
            elif what == 2: panel(g, deg, G + y + 1, G + y + 9, 5, 'skylight', lambda u, v: v < 11 - np.abs(u) * .9, r0=45.9)
            else: panel(g, deg, G + y + 1, G + y + 9, 5, 'verde', lambda u, v: np.hypot(u, v - 4) < 5); panel(g, deg, G + y + 1, G + y + 9, 4, 'marble', lambda u, v: np.hypot(u, v - 4) < 4); panel(g, deg, G + y + 5, G + y + 5, 3, 'black_concrete', lambda u, v: u > -.4, r0=45.6); panel(g, deg, G + y + 5, G + y + 8, .4, 'black_concrete', r0=45.6)
    y = G + 52
    for ax, r in (('x', 14), ('z', 13), ('y', 14)): g.ring(CX, y, CZ, r, 'brass', axis=ax)
    g.fill([(CX + 14 * math.cos(t) * .82, y + 14 * math.cos(t) * .57, CZ + 14 * math.sin(t)) for t in np.linspace(0, 6.3, 300)], 'gilded_panel'); g.box(CX, y + 14, CZ, CX, G + SPRING + RISE - 4, CZ, 'chain'); leviathan(g)
    # --- eight stages behind glass, three ways out ---
    for k in range(12):
        a = math.radians(k * 30); s, c = math.sin(a), -math.cos(a); al = lambda X, Z: (X - CX) * s + (Z - CZ) * c; ac = lambda X, Z: np.abs(-(X - CX) * c + (Z - CZ) * s); far = 58 if k in (3, 9) else 40
        if k in SHOWS:
            g.where(CX - 44, G + 1, CZ - 44, CX + 44, G + 8, CZ + 44, lambda X, Y, Z: (al(X, Z) > 25) & (al(X, Z) < 40) & (ac(X, Z) <= 4.6), 'air'); x, z = (round(CX + 42 * s), round(CZ + 42 * c)); g.box(x - 6, G + 1, z - 6, x + 6, G + 10, z + 6, 'air')
            t = Grid((13, 11, 13), base=(6, 0, 6)); SHOWS[k](t); g.paste(t.rotate(TURNS[k]), x, G, z)
            g.where(CX - 44, G + 1, CZ - 44, CX + 44, G + 9, CZ + 44, lambda X, Y, Z: (al(X, Z) > 28) & (al(X, Z) < 29.6) & (ac(X, Z) <= 5.2), 'glass'); g.where(CX - 44, G, CZ - 44, CX + 44, G, CZ + 44, lambda X, Y, Z: (al(X, Z) > 25) & (al(X, Z) < 38) & (ac(X, Z) <= 4.6), 'marble_floor')
            for o in (-3, 0, 3): g.set(round(CX + 27 * s + o * c), G + 1, round(CZ + 27 * c - o * s), 'brass_post')
        elif k in (3, 9):
            g.where(0, G + 1, CZ - 5, RSIZE[0] - 1, G + 7, CZ + 5, lambda X, Y, Z: (al(X, Z) > 25) & (al(X, Z) < far) & (ac(X, Z) <= 3.4), 'air'); g.where(0, G, CZ - 5, RSIZE[0] - 1, G, CZ + 5, lambda X, Y, Z: (al(X, Z) > 25) & (al(X, Z) < far) & (ac(X, Z) <= 3.4), 'marble_floor')
            q = 1 if k == 3 else -1; g.arch(CX + q * 57, G + 1, CZ, 5, 7, 'gilded_panel', 'east' if q > 0 else 'west', 3); g.box(CX + q * 56, G, CZ - 5, CX + q * 62, G, CZ + 5, 'plinth_stone')
            for r in (32, 41, 50): [g.set(CX + q * r, G + 5, CZ + o, 'gallery_lamp') for o in (-4, 4)]
            for o in (-6, 6): g.lamp_post(CX + q * 61, G + 1, CZ + (5 if o > 0 else -5), 4, 'brass_rail', 'lantern', foot='plinth_stone')
    # --- south: the way to the lawns, and the portico ---
    g.box(CX - 20, G - 3, CZ + 48, CX + 20, G, CZ + 73, 'plinth_stone'); g.box(CX - 18, G + 1, CZ + 48, CX + 18, G + 15, CZ + 64, 'marble'); g.box(CX - 16, G + 1, CZ + 50, CX + 16, G + 11, CZ + 62, 'air'); g.box(CX - 16, G, CZ + 50, CX + 16, G, CZ + 62, 'parquet')
    g.box(CX - 3, G + 1, CZ + 25, CX + 3, G + 7, CZ + 50, 'air'); g.box(CX - 3, G, CZ + 26, CX + 3, G, CZ + 62, 'gilded_panel'); g.box(CX - 2, G, CZ + 26, CX + 2, G, CZ + 62, 'red_wool')
    for z in (CZ + 30, CZ + 38, CZ + 46): [g.set(CX + dx, G + 5, z, 'gallery_lamp') for dx in (-4, 4)]
    for x in (CX - 12, CX - 4, CX + 4, CX + 12): [g.set(x, G + 12, z, 'gallery_lamp') for z in (CZ + 52, CZ + 59)]
    for s in (-1, 1): pic_at(g, CX + s * 10 - 4, G + 3, CZ + 50, 'boat' if s < 0 else 'house'); g.box(CX + s * 9, G + 1, CZ + 56, CX + s * 12, G + 1, CZ + 56, 'dark_oak_slab[type=bottom]'); [g.set(CX + s * 5, G + 1, z, 'brass_post') for z in (CZ + 53, CZ + 61)]
    g.arch(CX, G + 1, CZ + 64, 5, 7, 'plinth_stone', 'south', 3)
    for x in range(CX - 15, CX + 16, 6): g.cyl(x, G + 1, CZ + 70, 1, 13, 'marble') if abs(x - CX) > 2 else None; abs(x - CX) > 2 and (g.cyl(x, G + 13, CZ + 70, 1.6, 1, 'plinth_stone'), g.cyl(x, G + 1, CZ + 70, 1.6, 1, 'plinth_stone'))
    g.box(CX - 18, G + 14, CZ + 64, CX + 18, G + 15, CZ + 72, 'plinth_stone'); g.box(CX - 18, G + 16, CZ + 50, CX + 18, G + 16, CZ + 72, 'marble')
    g.where(CX - 18, G + 17, CZ + 50, CX + 18, G + 26, CZ + 72, lambda X, Y, Z: np.abs(X - CX) <= 18 - (Y - G - 17) * 2, COP); g.where(CX - 18, G + 17, CZ + 71, CX + 18, G + 25, CZ + 72, lambda X, Y, Z: np.abs(X - CX) <= 16 - (Y - G - 17) * 2, 'marble')
    for x in (CX - 12, CX - 6, CX + 6, CX + 12): g.set(x, G + 13, CZ + 67, 'gallery_lamp')
    # the clock tower over the door
    g.box(CX - 6, G + 17, CZ + 51, CX + 6, G + 60, CZ + 62, 'marble'); [g.box(CX + a, G + 17, CZ + b, CX + a, G + 60, CZ + b, 'plinth_stone') for a in (-6, 6) for b in (51, 62)]; g.box(CX - 7, G + 61, CZ + 50, CX + 7, G + 61, CZ + 63, 'brass'); g.pyramid(CX, G + 62, CZ + 56.5, 7, 13, COP); g.box(CX, G + 75, CZ + 56, CX, G + 79, CZ + 56, 'brass')
    for y in (30, 38): g.walls(CX - 6, G + y, CZ + 51, CX + 6, G + y, CZ + 62, 'brass'); g.box(CX - 1, G + y - 6, CZ + 62, CX + 1, G + y - 2, CZ + 62, 'skylight')
    z = CZ + 63; g.where(CX - 7, G + 43, z, CX + 7, G + 57, z, lambda X, Y, Z: np.hypot(X - CX, Y - G - 50) <= 7.2, 'gallery_lamp'); g.ring(CX, G + 50, z, 7, 'brass', axis='z'); g.box(CX - 1, G + 50, z, CX - 5, G + 50, z, 'black_concrete'); g.box(CX, G + 46, z, CX, G + 50, z, 'black_concrete')
    # the forecourt, with the big lamp
    g.box(CX - 20, G, CZ + 73, CX + 20, G, CZ + 92, 'clipped_lawn'); g.box(CX - 4, G, CZ + 73, CX + 4, G, CZ + 92, 'marble_floor'); g.box(CX + 5, G, CZ + 77, CX + 17, G, CZ + 87, 'plinth_stone'); g.mark('waystation', CX + 12, G + 1, CZ + 82)
    for z in (CZ + 78, CZ + 88): g.lamp_post(CX - 6, G + 1, z, 4, 'brass_rail', 'lantern', foot='plinth_stone')
    g.garden(CX - 18, G, CZ + 77, CX - 9, CZ + 81, ('red_tulip', 'white_tulip', 'regions_unexplored:pink_lupine', 'regions_unexplored:blue_lupine'), 'flowerbed_soil', density=.8); g.garden(CX - 18, G, CZ + 85, CX - 9, CZ + 89, ('late_thyme_plant', 'oxeye_daisy', 'late_thyme_plant'), 'flowerbed_soil', density=.8)
    # --- the town ---
    F = G + 1; g.mark('point:hall', CX, F, CZ); g.mark('spawn', CX, F, CZ + 18)
    if 'portal_back' in PLAIN: g.mark('portal_back', CX + 9, F, CZ + 21)
    tea_cart(g, CX - 10, F, CZ + 14); kitchen(g, CX - 19, F, CZ + 6); forge(g, CX - 19, F, CZ - 15); machines(g, CX + 11, F, CZ - 16)
    # north: the place for the portal, on a low step
    g.box(CX - 5, G + 1, CZ - 24, CX + 5, G + 1, CZ - 17, 'plinth_stone'); g.box(CX - 5, G + 1, CZ - 16, CX + 5, G + 1, CZ - 16, 'plinth_stone_stairs[facing=north]'); g.box(CX - 4, G + 1, CZ - 23, CX + 4, G + 1, CZ - 18, 'marble_floor'); g.mark('portal_place', CX, G + 2, CZ - 20)
    dial(g, CX, G + 6, CZ - 27, 4, 4.7, 5.5); [g.set(CX + a, G + 2, CZ - 23, 'gallery_lamp') for a in (-5, 5)]
    # east: table and anvil in a corner of books
    x, z = CX + 21, CZ + 7; g.box(x - 3, G, z - 3, x + 3, G, z + 3, 'parquet'); g.walls(x - 2, F, z - 2, x + 2, F + 1, z + 2, 'bookshelf'); g.box(x - 3, F, z - 1, x - 1, F + 1, z + 1, 'air'); g.set(x, F, z, 'enchanting_table'); g.mark('enchanting', x, F, z); g.set(CX + 17, F, CZ + 5, 'anvil[facing=north]'); g.mark('anvil', CX + 17, F, CZ + 5)
    for h in (6, 14, 22, 33, 44, 55, 66, 78, 90, 102):
        for x in range(CX - 40, CX + 41, 10):
            for z in range(CZ - 40, CZ + 41, 10):
                if math.hypot(x - CX, z - CZ) < (25 if h < 12 else 39 if h < 64 else HR * math.sqrt(max(0, 1 - ((h + 3 - SPRING) / RISE) ** 2)) - 3): g.light(x, G + h, z, 15)
    glow(g, CX - 24, G + 5, CZ - 24, CX + 24, CZ + 24); glow(g, CX - 2, G + 5, CZ + 26, CX + 2, CZ + 50); glow(g, CX - 16, G + 5, CZ + 50, CX + 16, CZ + 72); glow(g, CX - 60, G + 5, CZ - 2, CX - 26, CZ + 2); glow(g, CX + 26, G + 5, CZ - 2, CX + 62, CZ + 2)
    glow(g, CX - 18, G + 6, CZ + 74, CX + 18, CZ + 92, 6, 15); glow(g, CX - 16, VAULT + 5, CZ - 16, CX + 16, CZ + 16, 5, 12); glow(g, CX - 6, VAULT + 14, CZ - 6, CX + 6, CZ + 6, 6, 12); glow(g, CX - 6, VAULT + 23, CZ - 6, CX + 6, CZ + 6, 6, 12); [glow(g, CX - 29, G + 5, CZ + z, CX + 29, CZ + z, 58) for z in (-15, 15)]
    for k in SHOWS: a = math.radians(k * 30); x, z = round(CX + 26.5 * math.sin(a)), round(CZ - 26.5 * math.cos(a)); glow(g, x, G + 5, z, x, z)
    for q in LAMPS.split(): x, y, z = map(int, q.split(',')); g.free(CX + x, G + y, CZ + z) and g.light(CX + x, G + y, CZ + z, 15)
    g.mark('gacha:west', CX + 14, F, CZ + 14)

# Where the floor was still too dark by tools/light.py --lamps: unseen lamps, from the middle of the hall.
LAMPS = ('-2,-5,-5 -2,-30,-7 -11,-30,9 4,-14,1 -3,-30,3 -19,-31,2 14,-30,5 4,-30,-12 10,-30,-10 3,4,14 14,4,-5 14,4,3 -15,4,-2 -4,-22,-1 -14,4,3 -7,-30,11 10,4,57 -10,4,57 -2,4,15 7,4,11 '
         '6,4,-11 11,4,7 -9,4,-14 -1,-19,4 -12,-30,6 14,-30,-9 -10,-30,13 11,4,-9 -17,-30,-5 15,4,-2 -10,4,7 17,-30,4 -6,4,-11 11,-30,3 1,-7,-6 -3,-30,-12 -6,4,11 -11,-30,-7 15,4,6 6,4,15 '
         '0,-30,5 15,4,-9 -16,4,-6 -1,3,4 12,-30,7 11,-30,-6 -16,-30,4 -13,4,56 13,4,56 -7,4,56 -5,-29,-3 7,4,56 ')
def glow(g, x0, y, z0, x1, z1, step=4, level=14):
    """Unseen lamps, close enough that no corner of the floor is dark."""
    for x in range(x0, x1 + 1, step):
        for z in range(z0, z1 + 1, step): g.free(x, y, z) and g.light(x, y, z, level)
def tea_cart(g, x, y, z):
    """Five wide, open to the north and east: the first thing one sees."""
    g.box(x, y, z, x + 4, y, z + 1, 'dark_oak_planks'); g.box(x, y + 1, z, x + 4, y + 1, z, 'dark_oak_slab[type=bottom]'); [g.box(a, y + 1, z + 1, a, y + 3, z + 1, 'dark_oak_fence') for a in (x, x + 4)]
    for a in range(5): g.box(x + a, y + 4, z - 1, x + a, y + 4, z + 2, 'red_wool' if a % 2 else 'white_wool')
    g.set(x + 1, y + 1, z + 1, 'cake'); g.set(x + 2, y + 1, z + 1, 'lantern'); g.set(x + 3, y + 1, z + 1, 'flower_pot'); g.ring(x, y, z + 2, 1, 'dark_oak_trapdoor[facing=south,half=bottom,open=true]') if False else None
    g.mark('npc:winnie', x + 5, y, z + 1); g.table(x + 1, y, z + 4, 2, 1, 'dark_oak')
def kitchen(g, x, y, z):
    """The kitchen: stove, pot, cutting board, water."""
    g.box(x - 1, y - 1, z, x + 7, y - 1, z + 8, mix(('white_concrete', 1), ('marble_floor', 1)))
    g.box(x, y, z + 1, x, y, z + 7, 'dark_oak_planks'); g.set(x, y, z + 2, 'farmersdelight:stove[facing=east,lit=true]'); g.set(x, y + 1, z + 2, 'farmersdelight:cooking_pot[facing=east]'); g.set(x, y, z + 4, 'farmersdelight:stove[facing=east,lit=true]'); g.set(x, y + 1, z + 6, 'farmersdelight:cutting_board[facing=east]')
    g.set(x, y, z + 7, 'water_cauldron[level=3]'); g.set(x, y, z + 1, 'smoker[facing=east]'); g.table(x + 4, y, z + 3, 2, 1, 'dark_oak'); g.set(x + 1, y, z + 8, 'barrel[facing=up]'); g.set(x + 2, y, z + 8, 'crafting_table'); g.set(x + 1, y + 1, z + 8, 'lantern')
def forge(g, x, y, z):
    """Otto's forge, open to the middle of the hall."""
    g.box(x - 1, y - 1, z - 1, x + 7, y - 1, z + 8, 'stone_bricks'); g.box(x, y, z, x + 2, y, z + 2, 'bricks'); g.set(x + 1, y, z + 1, 'magma_block'); g.set(x + 2, y, z + 1, 'blast_furnace[facing=east,lit=true]'); g.box(x, y + 1, z, x, y + 3, z + 2, 'bricks'); g.box(x, y + 1, z, x + 2, y + 3, z, 'bricks'); g.box(x, y + 4, z, x + 2, y + 4, z + 2, 'bricks'); g.box(x + 1, y + 5, z + 1, x + 1, y + 7, z + 1, 'bricks'); g.set(x + 1, y + 8, z + 1, 'campfire[lit=true]')
    g.set(x + 4, y, z + 2, 'worldkeepers:forge'); g.set(x + 6, y, z + 1, 'smithing_table'); g.set(x, y, z + 5, 'furnace[facing=east]'); g.set(x, y, z + 6, 'crafting_table'); g.set(x, y + 1, z + 6, 'old_clock'); g.set(x, y, z + 4, 'grindstone[face=floor]'); dial(g, x + 5, y + 3, z - 1, 2, 1, 4) if False else None
    g.set(x + 6, y, z + 6, 'barrel[facing=up]'); g.set(x + 6, y + 1, z + 6, 'lantern'); g.mark('npc:otto', x + 4, y, z + 4)
def machines(g, x, y, z):
    """The press joins the two shafts. The fan goes on the far end."""
    S = 'create:shaft[axis=x]'; g.box(x - 1, y - 1, z - 1, x + 9, y - 1, z + 8, 'parquet')
    # the fall, behind glass: it drops past the wheel into a basin
    g.box(x - 1, y, z, x + 1, y + 4, z + 2, 'skylight'); g.box(x, y + 1, z + 1, x, y + 3, z + 1, 'water[level=8]'); g.set(x, y + 4, z + 1, 'water'); g.set(x, y, z + 1, 'water'); g.set(x, y, z + 2, 'plinth_stone'); g.set(x, y + 5, z + 1, 'brass'); g.box(x, y + 2, z + 2, x, y + 2, z + 2, 'create:water_wheel[facing=east]')
    g.box(x + 1, y + 2, z + 2, x + 2, y + 2, z + 2, S); g.set(x + 4, y + 2, z + 2, S)
    g.mark('point:fit_mechanical_press', x + 3, y + 2, z + 2); g.mark('point:fit_depot_press', x + 3, y, z + 2)
    g.mark('point:fit_encased_fan', x + 5, y + 2, z + 2); g.mark('point:fit_depot_fan', x + 7, y + 1, z + 2)
    g.mark('sign:Put your Press between the shafts. Set a Depot on the floor below it.', x + 2, y + 1, z + 3)
    g.mark('sign:Put your Fan on the end of the shaft. Aim it at the water.', x + 6, y + 1, z + 3)
    for a in (2, 4): g.box(x + a, y, z + 2, x + a, y + 1, z + 2, 'create:andesite_casing')
    g.set(x + 5, y + 1, z + 2, 'create:andesite_casing'); g.set(x + 5, y, z + 2, 'create:andesite_casing')
    g.set(x + 6, y + 1, z + 2, 'plinth_stone'); g.set(x + 6, y, z + 2, 'plinth_stone'); g.set(x + 6, y + 2, z + 2, 'iron_bars[waterlogged=true,east=true,west=true]'); [g.set(x + 6, y + 2, z + 2 + q, 'skylight') for q in (-1, 1)]; g.set(x + 7, y, z + 2, 'plinth_stone')
    for a, b in ((x + 1, z + 5), (x + 7, z + 5)): g.set(a, y, b, 'brass_post')
    g.box(x + 2, y, z + 5, x + 6, y, z + 5, 'rope_barrier'); g.set(x + 8, y, z + 6, 'cauldron'); g.mark('npc:dora', x + 4, y, z + 7)


# ======================================================================================================================
# Small places
# ======================================================================================================================
@build('tea_garden', size=(48, 34, 52), base=(24, 3, 26))
def tea_garden(g):
    """A teacup, upside down, is the roof. Beside it a pond full of fish and a water wheel."""
    B = 3; c, z0 = 24, 13; P = mix(('gravel', 5), ('coarse_dirt', 1)); g.cyl(c, 0, 25, 22, 3, 'coarse_dirt'); g.disc(c, B, 25, 22, 'clipped_lawn'); g.path([(c, B, 51), (c, B, 34), (c - 8, B, 27), (c - 2, B, 19)], P, 4); g.disc(c, B, z0, 8, 'parquet')
    g.where(c - 10, B + 1, z0 - 10, c + 10, B + 16, z0 + 10, lambda X, Y, Z: (np.abs(np.hypot(X - c, Z - z0) - (9 - (Y - B) * .32)) < .9) & (Y > B + 5), 'white_concrete'); g.ring(c, B + 6, z0, 7, 'light_blue_concrete', t=2); g.ring(c, B + 8, z0, 7, 'pink_concrete'); g.disc(c, B + 16, z0, 4, 'white_concrete'); g.ring(c, B + 17, z0, 3, 'light_blue_concrete', t=2); g.ring(c + 9, B + 11, z0, 3, 'white_concrete', axis='z')
    for a in range(0, 360, 45): x, z = c + 7 * math.cos(math.radians(a + 22)), z0 + 7 * math.sin(math.radians(a + 22)); g.box(x, B + 1, z, x, B + 5, z, 'birch_log')
    g.box(c - 6, B + 1, z0 - 5, c + 6, B + 4, z0 - 5, 'gallery_panel'); g.stove(c - 3, B + 1, z0 - 4, 'south', 'bricks', 4); g.shelf(c + 2, B + 1, z0 - 4, 3, 3, 'south', 'barrel[facing=south]'); g.table(c - 1, B + 1, z0 + 1, 3, 1, 'birch'); g.hanging_lamp(c, B + 15, z0, 6)
    # the pond, with a jetty to fish from
    g.where(c - 1, 1, 22, c + 20, B, 42, lambda X, Y, Z: ((X - c - 9) / 9.5) ** 2 + ((Z - 31) / 9) ** 2 < 1.25, 'dry_sand'); g.where(c - 1, 1, 22, c + 20, B, 42, lambda X, Y, Z: (((X - c - 9) / 9.5) ** 2 + ((Z - 31) / 9) ** 2 < 1) & ((Y > 1) | (((X - c - 9) / 7) ** 2 + ((Z - 31) / 6.5) ** 2 < 1)), 'water')
    g.box(c - 2, B + 1, 32, c + 7, B + 1, 34, 'spruce_slab[type=bottom]'); [g.box(x, 1, z, x, B, z, 'spruce_log') for x in (c + 2, c + 7) for z in (32, 34)]; g.set(c + 7, B + 2, 34, 'lantern'); g.set(c - 2, B + 1, 35, 'barrel[facing=up]')
    for x, z in ((c + 13, 27), (c + 5, 26), (c + 12, 36)): g.set(x, B + 1, z, 'lily_pad')
    # the wheel: water falls from the wall into the pond, the shaft waits on the bank for a machine
    x, z = c + 9, 21; g.box(x - 2, 1, z - 2, x + 2, B + 5, z - 1, 'mossy_stone_bricks'); g.box(x - 1, 1, z, x - 1, B + 5, z, 'mossy_stone_bricks'); g.box(x + 1, 1, z, x + 1, B + 5, z, 'mossy_stone_bricks'); g.set(x, B + 5, z, 'water'); g.box(x, B + 1, z, x, B + 4, z, 'water[level=8]'); g.box(x, 1, z, x, B, z + 2, 'water'); g.set(x, B + 5, z + 1, 'mossy_stone_brick_slab[type=bottom]')
    g.set(x, B + 2, z + 1, 'create:water_wheel[facing=east]'); g.box(x + 1, B + 2, z + 1, x + 5, B + 2, z + 1, 'create:shaft[axis=x]'); g.box(x + 3, B, z - 1, x + 8, B, z + 3, 'spruce_planks'); g.box(x + 3, 1, z - 1, x + 8, B - 1, z + 3, 'spruce_planks'); g.box(x + 3, B + 1, z + 1, x + 3, B + 1, z + 1, 'spruce_fence'); g.set(x + 8, B + 1, z - 1, 'spruce_fence'); g.set(x + 8, B + 2, z - 1, 'lantern')
    for x, z in ((c - 13, 20), (c - 12, 31), (c - 5, 38)): g.table(x, B + 1, z, 1, 1, 'birch'); g.box(x, B + 2, z, x, B + 5, z, 'birch_fence'); g.disc(x, B + 6, z, 2, 'pink_wool')
    for a in range(0, 360, 30): x, z = c + 21 * math.cos(math.radians(a)), 25 + 21 * math.sin(math.radians(a)); a != 90 and (g.box(x, B + 1, z, x, B + 4, z, 'birch_fence'), g.set(x, B + 5, z, 'lantern'))
    g.garden(6, B, 35, 13, 41, ('late_thyme_plant', 'late_thyme_plant', 'regions_unexplored:felicia_daisy'), 'flowerbed_soil'); g.box(c - 13, B, 42, c - 5, B, 50, 'plinth_stone'); g.box(c - 13, 0, 42, c - 5, B - 1, 50, 'coarse_dirt'); g.mark('waystation', c - 9, B + 1, 46)

def wreck(g, ox, oz, seed=0):
    """A ferry on its side: the deck is a wall now, the walls are floors. Five cabins, two floors, 44 long. The deck looks south."""
    L, yc = 22, 7; X0, zd = ox + L, oz + 12; hull = lambda X, Y, Z, d: ((Y - yc) / (9.4 - d) / np.maximum(.15, 1 - np.abs((X - X0) / (L + .5 - d)) ** 3) ** .7) ** 2 + ((Z - zd) / (12 - d)) ** 2 < 1
    box = (ox, 0, oz, ox + 2 * L, 17, zd); dark = mix(('dark_oak_planks', 6), ('spruce_planks', 2), ('mossy_cobblestone', 1))
    g.where(*box, lambda X, Y, Z: hull(X, Y, Z, 0) & (np.abs(X - X0) < L), lambda x, y, z: 'red_terracotta' if z < oz + 5 else 'white_concrete' if z == oz + 7 else 'dark_oak_planks'); g.where(*box, lambda X, Y, Z: hull(X, Y, Z, 1.2) & (np.abs(X - X0) < L - 1), 'air')
    g.where(ox, 1, zd, ox + 2 * L, 17, zd, lambda X, Y, Z: hull(X, Y, Z, 0) & (np.abs(X - X0) < L), dark)
    g.where(ox, 0, oz, ox + 2 * L, 1, zd, lambda X, Y, Z: hull(X, Y, Z, 0), 'spruce_planks'); g.where(ox + 3, 8, oz, ox + 2 * L - 3, 8, zd - 1, lambda X, Y, Z: hull(X, Y, Z, .4), mix(('spruce_planks', 5), ('oak_planks', 1)))
    for i, x in enumerate((ox + 9, ox + 18, ox + 27, ox + 36)):
        g.where(x, 2, oz, x, 16, zd - 1, lambda X, Y, Z: hull(X, Y, Z, .6), 'stripped_oak_wood'); g.box(x, 2, zd - 5, x, 4, zd - 3, 'air'); g.box(x, 9, zd - 5, x, 11, zd - 3, 'air') if i % 2 == 0 else None
    # ways up between the floors, and what the cabins hold, all of it hanging on the wrong wall
    for x in (ox + 13, ox + 31): g.box(x - 1, 8, zd - 4, x + 1, 8, zd - 2, 'air'); g.box(x + 1, 2, zd - 2, x + 1, 8, zd - 2, 'ladder[facing=north]'); g.box(x + 1, 2, zd - 1, x + 1, 8, zd - 1, 'spruce_planks')
    for x, y in ((ox + 6, 2), (ox + 14, 9), (ox + 22, 2), (ox + 23, 9), (ox + 32, 9), (ox + 39, 2)): g.set(x, y, zd - 7, 'lantern'); g.set(x - 1, y, zd - 7, 'barrel[facing=south]')
    for x, y in ((ox + 7, 5), (ox + 21, 12), (ox + 30, 5)): g.box(x, y, zd - 1, x + 1, y, zd - 1, 'white_wool'); g.set(x + 2, y, zd - 1, 'red_wool')
    # the deck: a door cut into it, a wheelhouse, a funnel, a mast that reaches the grass
    g.box(ox + 5, 1, zd, ox + 7, 3, zd, 'air'); g.box(ox + 37, 1, zd, ox + 39, 3, zd, 'air'); g.hollow(ox + 19, 4, zd, ox + 26, 11, zd + 5, 'white_concrete'); g.box(ox + 20, 6, zd + 5, ox + 25, 9, zd + 5, 'skylight'); g.box(ox + 20, 5, zd, ox + 25, 10, zd, 'air'); g.box(ox + 19, 1, zd + 1, ox + 19, 3, zd + 4, 'dark_oak_fence'); g.box(ox + 26, 1, zd + 1, ox + 26, 3, zd + 4, 'dark_oak_fence')
    g.where(ox + 9, 2, zd + 1, ox + 15, 9, zd + 8, lambda X, Y, Z: np.abs(np.hypot(X - ox - 12, Y - 6) - 2.4) < .7, lambda x, y, z: 'red_terracotta' if z > zd + 5 else 'black_concrete'); g.line((ox + 32, 8, zd + 1), (ox + 32, 5, zd + 17), 'stripped_spruce_log', .5); g.where(ox + 28, 1, zd + 9, ox + 36, 6, zd + 9, lambda X, Y, Z: (np.abs(X - ox - 32) < 4) & (Y < 7 - np.abs(X - ox - 32) * .4) & (rnd(X, Y, seed) > .2), 'white_wool')
    for p in ((ox + 14, 2, zd - 7), (ox + 24, 2, zd - 3), (ox + 11, 9, zd - 5), (ox + 33, 9, zd - 5)): g.set(*p, 'stopped_clock'); g.mark(*p, 'search')
    g.mark(ox + 22, 9, zd - 6, 'extra:museum:left_umbrella'); g.mark(ox + 5, 2, zd - 5, 'chest'); g.mark(ox + 40, 2, zd - 5, 'chest')
    for x, z in ((ox + 3, zd + 6), (ox + 40, zd + 6), (ox + 17, zd + 10)): g.lamp_post(x, 1, z, 3, 'oak_fence', 'lantern')

@prefab('ferry_wreck', (48, 20, 46), base=(24, 0, 22))
def ferry_wreck(g): g.where(0, 0, 0, 47, 0, 45, lambda X, Y, Z: ((X - 23.5) / 24) ** 2 + ((Z - 20) / 21) ** 2 < 1, mix(('clipped_lawn', 5), ('coarse_dirt', 2))); wreck(g, 2, 2, 3); g.box(9, 0, 32, 19, 0, 42, 'gravel'); g.mark('waystation', 14, 1, 37)
@build('ferry', size=(48, 20, 46), base=(24, 0, 22))
def ferry(g):
    ferry_wreck(g); g.table(34, 1, 34, 2, 1, 'spruce'); g.set(38, 1, 35, 'campfire[lit=true]'); g.box(30, 1, 36, 30, 1, 37, 'barrel[facing=up]'); g.mark('npc:lew', 36, 1, 37)

def yard(g, seed):
    """Stacks of crates to climb. A Broken Clock ticks on every one of them, and some of the crates have legs."""
    g.where(0, 0, 0, 44, 0, 50, lambda X, Y, Z: (X > 1) & (X < 43) & (Z > 1), mix(('packing_straw', 5), ('gravel', 2), ('coarse_dirt', 1)))
    for a, b in (((2, 1, 2), (42, 1, 2)), ((2, 1, 2), (2, 1, 40)), ((42, 1, 2), (42, 1, 40)), ((2, 1, 40), (18, 1, 40)), ((26, 1, 40), (42, 1, 40))): g.railing([a, b], 'dark_oak_fence', 'dark_oak_log', 6)
    for x in (18, 26): g.box(x, 1, 40, x, 7, 40, 'dark_oak_log'); g.set(x, 8, 40, 'lantern')
    g.box(17, 6, 40, 27, 6, 40, 'dark_oak_log[axis=x]'); g.box(19, 7, 40, 25, 7, 40, 'spruce_planks'); g.set(22, 5, 40, 'lantern[hanging=true]')
    for i, (x, z) in enumerate(((5, 5), (17, 5), (31, 5), (5, 17), (31, 17), (5, 29), (31, 29), (18, 19))):
        h = 3 + (i * 5 + seed) % 4; w = 5 + (i + seed) % 2                                            # a stack, and steps of single crates around it
        g.box(x, 1, z, x + w, h, z + w, CRATE); [g.box(x + a, 1, z + b, x + a, h, z + b, 'spruce_planks') for a in (0, w) for b in (0, w)]; g.box(x + w + 1, 1, z, x + w + 1, h, z + w, 'air')
        for s in range(h): q = z + min(s, w); g.box(x + w + 1, 1, q, x + w + 1, s + 1 if s <= w else h, q, CRATE)
        g.box(x + 1, h + 1, z + 1, x + 2, h + 2, z + 2, CRATE); g.set(x + 3, h + 1, z + 3, 'stopped_clock'); g.mark(x + 3, h + 1, z + 3, 'search'); g.set(x + 1, h + 3, z + 1, 'lantern')
    for x0, z0 in ((13, 14), (27, 26), (14, 33)): [g.box(x, 1, z0, x, 3, z0, 'stripped_oak_log') for x in (x0, x0 + 5)]; g.box(x0 + 1, 3, z0, x0 + 4, 3, z0, 'red_wool'); g.mark(x0 + 2, 1, z0 + 1, 'foe:rope_adder')
    for x, z in ((14, 10), (28, 14), (15, 27), (28, 36)): g.mark(x, 1, z, 'foe:not_yet'); g.set(x + 1, 1, z + 1, 'barrel[facing=up]')
    g.box(22, 1, 14, 22, 15, 14, 'yellow_concrete'); g.box(14, 15, 14, 36, 15, 14, 'yellow_concrete'); g.box(34, 12, 14, 34, 14, 14, 'chain'); g.box(33, 9, 13, 35, 11, 15, CRATE); g.set(22, 16, 14, 'gallery_lamp')
@prefab('yards_1', (45, 20, 51), base=(22, 0, 24))
def yards_1(g): yard(g, 0); g.box(27, 0, 42, 35, 0, 50, 'gravel'); g.mark('waystation', 31, 1, 46)
@prefab('yards_2', (45, 20, 51), base=(22, 0, 24))
def yards_2(g): yard(g, 3); g.box(27, 0, 42, 35, 0, 50, 'gravel'); g.mark('waystation', 31, 1, 46)
@build('yards', size=(45, 20, 51), base=(22, 0, 24))
def yards(g): yards_1(g); g.house(6, 0, 43, 14, 49, 4, wall='bricks', roof='dark_oak_planks', door='east', smoke=True); g.mark('npc:rob', 17, 1, 44)


# ======================================================================================================================
# The Closed Wing: the same hall a second time, broken, in the snow. The floor is a clock, in its middle the altar.
# ======================================================================================================================
@build('closed_wing', size=(88, 78, 112), base=(44, 0, 44))
def closed_wing(g):
    c = 44; ruin = weather('marble', 'plinth_stone', 'mossy_stone_bricks', .5); at = lambda deg, r: (round(c + r * math.sin(math.radians(deg))), round(c - r * math.cos(math.radians(deg))))
    g.cyl(c, 0, c, 41, 1, 'plinth_stone'); g.tube(c, 1, c, 39, 34, ruin, t=4)
    for y, m in ((12, 'plinth_stone'), (13, 'brass'), (24, 'plinth_stone'), (35, 'brass'), (36, 'plinth_stone')): g.ring(c, y, c, 40, m, t=2)
    for k in range(24):
        x, z = at(k * 15, 40.5); g.box(x, 1, z, x, 38, z, 'plinth_stone'); x, z = at(k * 15 + 7.5, 37.5)
        for y in (15, 26): g.sphere(x, y + 4, z, 3.2, 'air', squash=1.5); x2, z2 = at(k * 15 + 7.5, 39); any(not g.free(x2 + i, q, z2 + j) for q in (y - 1, y + 3, y + 8) for i, j in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))) and g.box(x2, y, z2, x2, y + 7, z2, 'skylight')
    # the inner colonnade carries a walk all round, broken in two places
    for k in range(24):
        x, z = at(k * 15, 33); g.cyl(x, 1, z, 1, 12, 'marble'); g.cyl(x, 12, z, 1.7, 1, 'brass'); k % 2 and g.box(x, 13, z, x, 22 + k % 5, z, ruin); k % 2 and k % 5 < 3 and g.set(x, 23 + k % 5, z, 'gallery_lamp')
    g.where(4, 13, 4, 84, 13, 84, lambda X, Y, Z: (np.abs(np.hypot(X - c, Z - c) - 34.5) < 3) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 65) > 9) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 290) > 12), 'gallery_panel')
    g.where(4, 14, 4, 84, 14, 84, lambda X, Y, Z: (np.hypot(X - c, Z - c) > 31.6) & (np.hypot(X - c, Z - c) < 32.6) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 65) > 11) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 290) > 14), 'brass_rail')
    for i in range(14):
        for v in (0, .8, 1.6):
            for r_ in (29, 30, 31): x, z = at(196 + i * 2.4 + v, r_); g.box(x, max(1, i - 1), z, x, i, z, 'marble')
    g.where(4, 14, 4, 84, 14, 84, lambda X, Y, Z: (np.hypot(X - c, Z - c) > 31) & (np.hypot(X - c, Z - c) < 33) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 228) < 4), 'air'); g.where(4, 13, 4, 84, 13, 84, lambda X, Y, Z: (np.hypot(X - c, Z - c) > 28.5) & (np.hypot(X - c, Z - c) < 32.5) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 229) < 3.5), 'gallery_panel')
    # what is left of the glass sky
    s = 34 / 38; g.where(4, 36, 4, 84, 72, 84, lambda X, Y, Z: (np.abs(np.sqrt((X - c) ** 2 + (Z - c) ** 2 + ((Y - 36) / s) ** 2) - 38) < .8), 'skylight')
    for k in range(12): g.fill([(c + 38 * math.cos(t) * math.sin(k * math.pi / 6), 36 + 34 * math.sin(t), c - 38 * math.cos(t) * math.cos(k * math.pi / 6)) for t in np.linspace(0, 1.5, 200)], 'brass')
    g.where(0, 20, 0, 87, 77, 87, lambda X, Y, Z: ((X - c) * .8 + (Z - c) * .5 + np.sin(Y * .8 + X) * 3 + np.sin(Z * .6) * 2 > 26 - (Y - 20) * .35), 'air')
    for q in ((49, 26, 83, 49, 33, 83), (51, 66, 59, 52, 68, 60), (56, 67, 47, 58, 68, 50), (78, 33, 33, 79, 34, 33)): g.box(*q, 'air')   # what the break left in the air
    # the floor is a clock: twelve numbers, a minute ring, a sunken middle of night glass
    g.disc(c, 0, c, 36, 'marble_floor'); g.disc(c, 0, c, 29, 'verde'); g.disc(c, 0, c, 25.5, 'marble_floor'); g.ring(c, 0, c, 25, 'brass'); g.ring(c, 0, c, 12, 'brass'); g.disc(c, 0, c, 6, 'midnight_pane'); g.ring(c, 0, c, 6, 'gilded_panel'); g.disc(c, 0, c, 1.5, 'gilded_panel')
    for k in range(60): x, z = at(k * 6, 27); g.set(x, 0, z, 'gallery_lamp' if k % 5 == 0 else 'brass')
    for k in range(12):
        x0, z0 = at(k * 30, 14); x1, z1 = at(k * 30, 24); g.line((x0, 0, z0), (x1, 0, z1), 'gilded_panel' if k % 3 == 0 else 'brass', .8 if k % 3 == 0 else 0)
        # shuttered cases, and under every sheet something that has not happened
        x, z = at(k * 30 + 15, 35.4); g.box(x - 1, 1, z - 1, x + 1, 1, z + 1, 'plinth_stone'); g.box(x - 1, 2, z - 1, x + 1, 4 + k % 3, z + 1, 'dust_sheet'); g.box(x, 5 + k % 3, z, x, 5 + k % 3, z, 'dust_sheet')
    # the works of the big clock have come through the walls
    gear(g, *(lambda q: (q[0], 22, q[1]))(at(270, 37)), 11, 'x'); gear(g, *(lambda q: (q[0], 11, q[1]))(at(255, 36)), 6, 'x', 'gilded_panel', hub='brass'); gear(g, *(lambda q: (q[0], 27, q[1]))(at(90, 37)), 9, 'x', 'gilded_panel'); gear(g, c + 17, 45, c - 22, 8, 'y'); gear(g, c, 40, c - 30, 10, 'z')
    g.line((c - 29, 3, c - 14), (c - 12, 34, c - 32), 'dark_oak_planks', 1); g.line((c - 12, 34, c - 32), (c - 8, 38, c - 34), 'gilded_panel', 1.6)
    # snow has come in where the glass is gone
    g.where(4, 1, 4, 84, 3, 84, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 38) & (np.hypot(X - c, Z - c) > 29.5) & ((X - c) * .8 + (Z - c) * .5 + np.sin(X * .5) * 4 + np.cos(Z * .4) * 4 > 14 + Y * 5), 'snow_block')
    for x, z, h in ((c + 27, c + 20, 10), (c + 33, c + 5, 8)): g.tree(x, 1, z, 'spruce', h)
    # the way in: a door for a much larger museum
    g.box(c - 3, 0, 76, c + 3, 0, 94, 'marble_floor'); g.box(c - 4, 1, 68, c + 4, 10, 95, 'air'); g.box(c - 8, 1, 82, c + 8, 17, 86, 'marble'); g.box(c - 9, 18, 81, c + 9, 18, 87, 'brass'); g.arch(c, 1, 86, 7, 12, 'gilded_panel', 'south', 17); [g.cyl(c + a, 1, 90, 1, 15, 'marble') for a in (-8, 8)]; [g.set(c + a, 17, 90, 'gallery_lamp') for a in (-8, 8)]; [g.box(c + a, 16, 90, c + a, 16, 90, 'brass') for a in (-8, 8)]
    for x in (c - 5, c + 5): g.lamp_post(x, 1, 92)
    for x in range(c - 30, c + 31, 10):
        for z in range(c - 30, c + 31, 10): math.hypot(x - c, z - c) < 31 and [g.light(x, y, z, 11) for y in (6, 20, 34)]
    # the altar on the axle of the clock, and shuttered cases to hide behind
    g.disc(c, 1, c, 2.4, 'plinth_stone'); g.disc(c, 0, c, 6, 'night_marble'); g.ring(c, 0, c, 6, 'gilded_panel'); g.ring(c, 1, c, 3, 'plinth_stone_slab[type=bottom]'); g.mark('altar', c, 2, c); g.mark('point:closed_mid', c, 1, c)
    g.box(c + 6, 0, 95, c + 16, 0, 105, 'plinth_stone'); g.box(c - 3, 0, 94, c + 3, 0, 111, 'marble_floor'); g.mark('waystation', c + 11, 1, 100)


# ======================================================================================================================
# What grows and lies about
# ======================================================================================================================
def small(id, size):
    def deco(f): prefab(id, size)(f); return f
    return deco
@small('topiary_ball', (5, 7, 5))
def f(g): g.box(2, 1, 2, 2, 2, 2, 'oak_log'); g.sphere(2, 4, 2, 2, 'azalea_leaves[persistent=true]')
@small('topiary_peacock', (11, 9, 5))
def f(g): g.box(3, 1, 2, 3, 2, 2, 'oak_log'); g.sphere(4, 3, 2, 1.7, 'azalea_leaves[persistent=true]'); g.box(2, 4, 2, 2, 6, 2, 'azalea_leaves[persistent=true]'); g.set(1, 6, 2, 'azalea_leaves[persistent=true]'); g.where(5, 3, 2, 10, 8, 2, lambda X, Y, Z: np.hypot(X - 5, Y - 3) < 5.2, 'regions_unexplored:blue_magnolia_leaves[persistent=true]')
def figure(g, m, foot='plinth_stone'): g.box(0, 1, 0, 2, 2, 2, foot); g.box(1, 3, 1, 1, 5, 1, m); g.box(0, 5, 1, 2, 5, 1, m + '_slab[type=top]' if m == 'marble' else m); g.set(1, 6, 1, 'empty_plinth')
@small('statue', (3, 8, 3))
def f(g): figure(g, 'marble')
@small('frozen_statue', (3, 8, 3))
def f(g): figure(g, 'packed_ice', 'snow_block')
@small('bench', (5, 3, 3))
def f(g): g.box(1, 1, 1, 3, 1, 1, 'dark_oak_stairs[facing=north]'); g.set(0, 1, 1, 'brass_post'); g.set(4, 1, 1, 'brass_post')
@small('tulips', (7, 3, 5))
def f(g): g.garden(0, 0, 0, 6, 4, ('red_tulip', 'white_tulip', 'pink_tulip', 'red_tulip'), 'flowerbed_soil', density=.8)
@small('clock_post', (3, 7, 3))
def f(g): g.box(1, 1, 1, 1, 4, 1, 'brass_rail'); g.set(1, 5, 1, 'old_clock'); g.set(1, 6, 1, 'gallery_lamp')
@small('rowing_boat', (9, 4, 5))
def f(g): g.box(1, 1, 1, 7, 1, 3, 'spruce_planks'); g.box(2, 1, 2, 6, 1, 2, 'spruce_slab[type=bottom]'); g.set(0, 1, 2, 'spruce_stairs[facing=east]'); g.set(8, 1, 2, 'spruce_stairs[facing=west]'); g.box(1, 2, 1, 7, 2, 1, 'spruce_trapdoor[facing=north,half=bottom,open=true]')
@small('coral_stand', (5, 6, 5))
def f(g): g.line((2, 0, 2), (1, 4, 1), 'dead_tube_coral_block'); g.line((2, 1, 2), (4, 5, 3), 'dead_horn_coral_block'); g.line((2, 1, 2), (1, 3, 4), 'dead_bubble_coral_block')
@small('anchor', (7, 9, 3))
def f(g): g.box(3, 0, 1, 3, 7, 1, 'iron_block'); g.box(1, 6, 1, 5, 6, 1, 'iron_block'); g.box(0, 1, 1, 6, 1, 1, 'iron_block'); g.set(0, 2, 1, 'iron_block'); g.set(6, 2, 1, 'iron_block'); g.set(3, 8, 1, 'chain')
@small('shell_rock', (7, 5, 7))
def f(g):
    """Grey rocks, and in some of them the orange lumps."""
    g.rocks(3, 1, 3, 2, mix(('andesite', 4), ('stone', 3), ('cloudy_amber_ore', 1)))
@small('ice_block', (4, 5, 4))
def f(g): g.box(0, 1, 0, 3, 4, 3, 'ice'); g.box(1, 1, 1, 2, 2, 2, 'spruce_planks')
@small('crates_small', (4, 4, 4))
def f(g): g.box(0, 1, 0, 1, 2, 1, 'packing_crate'); g.set(3, 1, 1, 'packing_crate'); g.set(2, 1, 3, 'barrel[facing=up]')
@small('crates_tall', (5, 9, 5))
def f(g): g.box(0, 1, 0, 3, 4, 3, 'packing_crate'); g.box(1, 5, 1, 3, 7, 3, 'packing_crate'); g.set(1, 8, 1, 'lantern')
@small('snow_pear', (11, 11, 11))
def f(g):
    """A pear tree in the snow. The pears hang low enough to pick."""
    g.tree(5, 1, 5, 'cherry', 7, log='spruce_log', leaves='cherry_leaves')
    spots = [(x, y, z) for x in range(1, 10) for z in range(1, 10) for y in range(3, 6) if g.free(x, y, z) and 'leaves' in str(g.get(x, y + 1, z))]
    for i in range(0, len(spots), max(1, len(spots) // 5)): g.set(*spots[i], 'hanging_pear')
@prefab('buried_box', (3, 5, 3), base=(1, 2, 1))
def f(g):
    """A crate that sank into the lawn. One corner always sticks out."""
    g.box(0, 0, 0, 1, 1, 1, 'buried_crate'); [g.set(*p, 'buried_crate') for p in ((1, 2, 1), (0, 2, 1), (1, 2, 0), (1, 3, 1))]
@small('rope_posts', (7, 5, 3))
def f(g): g.box(0, 1, 1, 0, 3, 1, 'stripped_oak_log'); g.box(6, 1, 1, 6, 3, 1, 'stripped_oak_log'); g.box(1, 3, 1, 5, 3, 1, 'red_wool')

# --- where it all stands. The dungeons, more wrecks and more yards stand on the grid, see museum_rooms.py ---
site('rotunda', 'The Museum Hall', 0, 0, icon='dome', pad=14, safe=True, known=True)
site('tea_garden', 'The Tea Garden', 125, 150, icon='cup', hint='A pond full of Herrings and a water wheel you may use.', safe=True, known=True)
site('ferry', 'The Stranded Ferry', 165, 215, icon='boat', hint='A ship on its side in the grass. 4 Broken Clocks hang in its cabins.')
site('yards', 'The Storage Yards', 215, 95, icon='crate', hint='Stacks of crates. 8 hold a Broken Clock, and some have legs.')
site('closed_wing', 'The Closed Wing', 420, 40, icon='skull', hint='The Museum Guard sleeps here. Put the Alarm Clock on the altar.')
spread('ferry', ['ferry_wreck'], zones=['lawns', 'lawns_far']); spread('yards', ['yards_1', 'yards_2'], zones=['yards'])
