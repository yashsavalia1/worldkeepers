#!/usr/bin/env python3
"""The King's House, Lull (Sleeping Kingdom): a palace shaped like a four-poster bed inside a walled castle. castle.py <dir>"""
import sys
from math import *
from grid import *
import numpy as np
M = 150; O = (-M, -8, -M); N = (2 * M, 112, 2 * M); P = 16; K = P + 6; F = K + 2; C = F + 33  # P courtyard, K terrace, F palace floor, C canopy
g = Grid(O, N); S = g.set; rnd = g.rng.random
BRICK = mix(('stone_bricks', 14), ('andesite', 2), ('cracked_stone_bricks', 1), ('polished_andesite', 1))
FOOT = mix(('cobblestone', 5), ('andesite', 3), ('mossy_cobblestone', 2), ('stone_bricks', 3))
WALL = ramp(P - 5, P + 14, FOOT, BRICK, BRICK, 'stone_bricks')
PALE = ramp(K - 2, K + 14, BRICK, mix(('polished_diorite', 3), ('stone_bricks', 1), ('andesite', 1)), mix(('calcite', 4), ('polished_diorite', 1)), 'calcite')
ROCK = mix(('stone', 5), ('andesite', 4), ('tuff', 2), ('cobblestone', 1))
TILE = ('deepslate_tiles', 'deepslate_tile_stairs', 'deepslate_tile_slab'); QUILT = lambda x, y, z, q: 'gold_block' if (x + z) % 8 == 0 and (x - z) % 8 == 0 else 'light_blue_terracotta' if (x + z) % 8 == 0 or (x - z) % 8 == 0 else 'blue_terracotta'
LEAF = lambda k: f'{k}_leaves[persistent=true]'
lerp = lambda a, b, t: a + (b - a) * max(0, min(1, t)); smooth = lambda t: (lambda t: t * t * (3 - 2 * t))(max(0, min(1, t)))

# --- land -------------------------------------------------------------------------------------------------------------
W = 2 * M; n1, n2, n3, n4 = noise((W, W), 23, 1), noise((W, W), 9, 2), noise((W, W), 5, 3), noise((W, W), 38, 4); n5 = noise((W, W), 2, 5); H = np.zeros((W, W))
def road(z): return lerp(P, 0, (z - 67) / 30)
def lake(x, z): return hypot((x + 98) / 27, (z - 4) / 46)
for i in range(W):
    for j in range(W):
        x, z = i - M, j - M; a = atan2(x, z); south = smooth((cos(a) - .72) / .2)
        r = hypot(x, z) - 63 - n1[i, j] * 5 - n2[i, j] * 2; fall = lerp(15, 34, south)
        h = P * (1 - smooth(r / fall)) + (n3[i, j] * 2.4 + n2[i, j] * 2.2 * south) * smooth(r / 4) * smooth((fall - r) / 5)
        far = smooth((hypot(x, z) - 92) / 34) * smooth((M - 2 - max(abs(x), abs(z))) / 22)
        h += far * max(0, 9 + n4[i, j] * 12 + n1[i, j] * 4) + (n2[i, j] + 1) * 1.2 * smooth((r - fall) / 9) * smooth((M - 4 - max(abs(x), abs(z))) / 12)
        h -= 11 * smooth((6.5 - abs(z - 59.5 + abs(x) * .12)) / 3) * smooth((46 - abs(x)) / 9)
        w = smooth((8 - abs(x - 6 * sin(max(0, z - 97) / 14))) / 4) if z > 65 else 0; h = lerp(h, road(z), w)
        h += n5[i, j] * .75 * smooth(r / 3) * (1 - w) * smooth((M - 4 - max(abs(x), abs(z))) / 8)
        q = lake(x, z) + n2[i, j] * .07; H[i, j] = h if q > 1.25 else lerp(min(h, -6.6 * smooth((1 - q) * 4) - .6 + n3[i, j] * .4) if q < 1 else -.6, h, (q - 1) / .25)
def ground(x, z): return H[int(x) + M, int(z) + M]
for i in range(W):
    for j in range(W):
        x, z = i - M, j - M; h = floor(H[i, j] + 1e-6); steep = max(abs(H[min(i + 1, W - 1), j] - H[max(i - 1, 0), j]), abs(H[i, min(j + 1, W - 1)] - H[i, max(j - 1, 0)])) / 2
        for y in range(max(-8, h - 12), h + 1): S(x, y, z, ROCK if y < h - 2 or steep > 1.05 + n3[i, j] * .25 else (mix(('sand', 3), ('gravel', 2), ('clay', 1)) if h < 0 else 'grass_block' if y == h else 'dirt'))
        if h < 0:
            for y in range(h + 1, 1): S(x, y, z, 'water' if y < 0 or lake(x, z) < 1.3 else 'air')
        elif steep < .8 and not (abs(x - 6 * sin(max(0, z - 97) / 14)) < 6 and z > 40):
            q = rnd()
            if q < .2: S(x, h + 1, z, 'short_grass')
            elif q < .225: S(x, h + 1, z, ('cornflower', 'white_tulip', 'azure_bluet', 'oxeye_daisy')[int(rnd() * 4)])
            elif q < .235 and h < 14: S(x, h + 1, z, LEAF('spruce'))

def spruce(x, z, t):
    y = floor(ground(x, z)) + 1
    for k in range(t): S(x, y + k, z, 'spruce_log')
    for k in range(3, t + 3):
        r = max(.3, (t + 3 - k) / t * 3.6 * (1 if k % 2 else .68))
        for a, b in disc(x, z, r):
            if g.air(a, y + k, b) and rnd() < .93: S(a, y + k, b, LEAF('spruce'))
def oak(x, z, y, t, r, kind='oak'):
    for k in range(t): S(x, y + k, z, f'{kind}_log')
    for a in range(-5, 6):
        for b in range(-5, 6):
            for c in range(-4, 5):
                if hypot(a, b, c * 1.25) < r + rnd() * .9 - .4 and g.air(x + a, y + t + c, z + b): S(x + a, y + t + c, z + b, LEAF(kind))

# --- castle parts -----------------------------------------------------------------------------------------------------
def tower(cx, cz, r, top, cone=None, mat=WALL, tiles=TILE, base=P - 7, slits=True):
    """Round tower: battered foot, string courses, corbelled head, then battlements or a flared cone."""
    for y in range(base, top + 1):
        foot = max(0, (P + 3 - y) * .28); R = r + foot
        for x, z in disc(cx, cz, R):
            d = hypot(x - cx, z - cz)
            if d > r - 1.3 or y <= P: S(x, y, z, 'polished_andesite' if y in (P + 9, top - 6) and d > r - .7 else mat)
            else: S(x, y, z, 'spruce_planks' if (y - P) % 6 == 0 else 'air')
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
        S(cx, top + 3, cz, 'lantern')
    else:
        for x, z in ring:
            up = (atan2(z - cz, x - cx) * 9 / pi) % 2 < 1.1
            S(x, top + 2, z, 'stone_bricks'); S(x, top + 3, z, 'stone_bricks' if up else 'air')
            if up: S(x, top + 4, z, 'stone_brick_slab')
    if slits:
        for y in range(P + 4, top - 3, 6):
            for k in range(8):
                a = k * pi / 4 + (y % 4) * .2; X, Z = cx + round(cos(a) * (r - .4)), cz + round(sin(a) * (r - .4))
                if hypot(X, Z) > hypot(cx, cz):
                    for q in (0, 1):
                        for d in (0, 1): S(X - round(cos(a)) * d, y + q, Z - round(sin(a)) * d, 'air')
                    S(X, y + 2, Z, 'polished_andesite')
    spiral(cx, cz, r - 1.4, P + 1, top + 1)

def spiral(cx, cz, r, y0, y1):
    """Walkable half-step stair round a central pole."""
    for k in range((y1 - y0) * 2 + 1):
        y, half = y0 + k // 2, 'bottom' if k % 2 == 0 else 'top'; a = k * pi / 9
        for x, z in disc(cx, cz, r):
            if (x, z) == (cx, cz): continue
            if abs((atan2(z - cz, x - cx) - a + pi) % (2 * pi) - pi) < pi / 11:
                for q in range(1, 4): S(x, y + q, z, 'air') if y + q <= y1 + 1 else None
                S(x, y, z, f'stone_brick_slab[type={half}]')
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
                if t % 4 < 2.2: S(x, top + 2, z, 'stone_bricks'); S(x, top + 3, z, 'stone_brick_slab')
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
    for i in range(n + 1): S(x + out[0] * i, y, z + out[1] * i, TRIM if y in (K + 2, C - 7) else CLOTH[2 - min(2, i)])
for y in range(K + 1, C):
    for s in range(ZB, ZF + 1):
        for sx in (-1, 1): pleat(sx * 18, s, (sx, 0), s, y)
    tie = K + 13; t = (y - tie) / (C - tie) if y > tie else (tie - y) / (tie - K)
    w = 13.5 - 12.5 * t ** .62 if y > tie else 13.5 - 3.5 * t
    for x in range(-19, 20):
        if abs(x) > w:
            u = (abs(x) - w) / (19.5 - w); d = round(1.3 * sin(2 * pi * 2.5 * u)) + 1
            for i in range(d + 1): S(x, y, ZF - 1 + i, TRIM if y in (tie, tie + 1, K + 2) else CLOTH[2 - min(2, i)])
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
                if hypot(x, y, z) < 4.3: S(cx + x, C + 11 + y, cz + z, 'smooth_quartz' if y != 0 else 'gold_block')
    S(cx, C + 16, cz, 'gold_block'); S(cx, C + 17, cz, 'lightning_rod')
    spiral(cx, cz, 2.9, K + 1, F + 25)
    for y in range(K + 8, C - 4, 7):
        for sx, sz in ((1, 0), (0, 1)):
            ox, oz = copysign(1, cx) * sx, copysign(1, cz + 14) * sz
            for d in range(2, 6):
                for q in (0, 1): S(cx + ox * d, y + q, cz + oz * d, 'air')
# canopy
x0, x1, z0, z1 = -26, 26, -42, 12; mz, hx, hz = -15, 26, 27
for x, z in rect(x0, z0, x1, z1):
    e = min(x - x0, x1 - x, z - z0, z1 - z); S(x, C, z, 'dark_oak_planks' if e > 1 else 'stripped_dark_oak_wood'); S(x, C + 1, z, 'smooth_quartz' if e == 0 else 'dark_oak_planks')
    if e == 0:
        s = x if z in (z0, z1) else z - mz; drop = 3 + round(2 * abs(cos(pi * s / 8.0)))
        for k in range(1, drop + 1): S(x, C - k, z, TRIM if k in (1, drop) else CLOTH[0])
        if drop == 5 and s % 8 == 0: S(x, C - 6, z, 'gold_block'); S(x, C - 7, z, 'chain')
    elif x % 6 == 0 or z % 6 == 0: S(x, C - 1, z, 'dark_oak_slab[type=top]')
roof(g, rect(x0, z0, x1, z1), lambda x, z: C + 2 + 19 * max(0, 1 - max(abs(x) / (hx + 1), abs(z - mz) / (hz + 1))) ** 1.5, QUILT)
for cx in (-PX, PX):
    for cz in (ZF, ZB): post(cx, cz)
for y in range(C + 17, C + 24):
    r = {C + 17: 3.2, C + 18: 2.9, C + 23: 2.9}.get(y, 2.4)
    for x, z in disc(0, mz, r): S(x, y, z, ('smooth_quartz' if y in (C + 17, C + 18, C + 23) or 2 in (abs(x), abs(z - mz)) and abs(x) != abs(z - mz) and abs(x) * abs(z - mz) else 'air'))
roof(g, disc(0, mz, 3.6), lambda x, z: C + 24 + 7 * max(0, 1 - hypot(x, z - mz) / 4.1) ** 1.3, QUILT); S(0, C + 31, mz, 'gold_block'); S(0, C + 32, mz, 'lightning_rod'); S(0, C + 19, mz, 'soul_lantern')
# front
DARK = 'gray_stained_glass_pane'; LIT = 'yellow_stained_glass_pane'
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
        S(sx * 6, F + 1, z + 3, 'polished_andesite'); S(sx * 6, F + 2, z + 3, 'andesite_wall'); S(sx * 6, F + 3, z + 3, 'candle[candles=4,lit=true]')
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
for sx in (-1, 1): S(sx * 3, F + 2, -31, 'candle[candles=3,lit=true]')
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
for cx in (-PX, PX):
    for y in (F, U):
        for d in range(2, 7):
            for q in (1, 2): S(cx - copysign(d, cx), y + q, 0 if False else -2, 'air')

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
for k in range(1500):
    x, z = int(rnd() * 288) - 144, int(rnd() * 288) - 144; y = floor(ground(x, z)); r = hypot(x, z)
    if r > 72 and abs(x) > 11 and lake(x, z) > 1.35 and (y < 7 or r > 100) and n2[x + M, z + M] + n1[x + M, z + M] > -.35 and g.get(x, y, z) == 'minecraft:grass_block': spruce(x, z, 7 + int(rnd() * 9))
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
spiral(-52, 6, 3.2, 1, P + 10)
for x in range(-56, -51): [S(x, y, 6, 'air') for y in (2, 3)] if x < -53 else None

# ivy
stone = {g.id(b) for b in ('stone_bricks', 'andesite', 'cracked_stone_bricks', 'cobblestone', 'mossy_cobblestone', 'polished_andesite')}
solid = np.isin(g.a, list(stone)); air = g.a == 0; nv = noise((2 * W, 120), 7, 9)
X, Y, Z = np.indices(g.a.shape); damp = nv[X + Z, Y] + (P + 8 - (Y + O[1])) * .03 > .52
for f, (dx, dz) in DIRS.items():
    m = air & damp & np.roll(solid, (-dx, -dz), (0, 2)) & (Y + O[1] > P - 5) & (np.maximum(abs(X - M), abs(Z - M + 14)) > 33); g.a[m] = g.id(f'vine[{f}=true]')

V = lambda n, a, b, **k: dict(name=n, at=a, to=b, **k)
g.save(sys.argv[1], [
    V('01-front', (40, 34, 112), (0, 38, 0), time=2500, fov=65), V('02-air', (92, 88, 96), (0, 30, 0), time=9000, fov=65), V('03-back', (-104, 40, -84), (0, 36, -6), time=9500, fov=65),
    V('04-gate', (13, 20, 76), (0, 28, 44), time=9000, fov=80), V('05-court', (30, 19, 39), (-6, 38, 0), time=9000, fov=85), V('06-front-door', (0, 24, 26), (0, 40, 0), time=9000, fov=90),
    V('07-hall', (0, 28, -2), (0, 31, -30), time=6000, fov=90), V('08-gallery', (-14, 41, -8.5), (6, 40, -3), time=6000, fov=90), V('09-queen', (-4.5, 42, -13), (-13, 39, -29), time=6000, fov=90),
    V('10-study', (4.5, 42, -13), (14, 40, -28), time=6000, fov=90), V('11-water-gate', (-104, 7, 26), (-66, 16, 2), time=9500, fov=80), V('13-chapel', (38, 20, 16), (38, 22, 31), time=9000, fov=90), V('14-kitchen', (-35.5, 19.5, 31), (-42, 19, 14), time=9000, fov=90), V('15-wall-walk', (28, 29.5, 45.5), (0, 40, 5), time=9000, fov=80), V('16-steps', (-14, 18.5, 30), (4, 36, 0), time=2500, fov=80), V('12-dusk', (-44, 30, 104), (0, 42, 0), time=12900, fov=60)])
