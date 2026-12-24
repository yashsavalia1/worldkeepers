#!/usr/bin/env python3
"""Every texture of the game: blocks, items, weapons, armour, creature skins. Same input, same picture.

Colour lists hold 1 to 4 '#rrggbb'; what is missing is derived. What the entries mean:
  bricks, tiles: body, joint     log: bark, wood       grass: grass, earth       ore: rock, ore
  lamp, lantern: frame, light    rust: metal, rust     flower: petal, leaf, eye  crop: leaf, fruit
  vine: leaf, flower             letters: paper, seal  weapons: body, second (grip, wood, cloth, baize), glow, detail
CUTOUT looks have holes, TRANSLUCENT looks are half transparent.

python3 tools/paint.py [part ...]   draws build/look/paint.png (parts: blocks items weapons armour mobs)
python3 tools/paint.py test|icon    checks every texture | draws the mod icon"""
import math, re, sys, zlib
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

CUTOUT = {"plant", "flower", "crop", "vine", "web", "leaves", "grate"}
TRANSLUCENT = {"glass"}


# ---------------------------------------------------------------- colour

def rgb(c):
    if not isinstance(c, str): return np.asarray(c, float)[:3]
    c = c.lstrip("#")
    return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float)


SHADE, LIGHT = rgb("#1b1444"), rgb("#fff3cc")


def mix(a, b, k): return rgb(a) + (rgb(b) - rgb(a)) * k


def ramp(c, k=1.0):
    """Six tones, dark to light. Tone 3 is the colour itself, shadows drift to violet, lights to warm yellow."""
    c = rgb(c)
    lum = c.mean() / 255
    out = [c + (mix(c * m, SHADE, s) - c) * k for m, s in ((.36, .30), (.56, .18), (.78, .08))] + [c]
    for m, s in ((1.12, .16 + .10 * lum), (1.25, .38 + .20 * lum)):
        out.append(c + (mix(np.minimum(c * m + 6, 255), LIGHT, s) - c) * k)
    return np.clip(np.array(out), 0, 255)


def glow(c):
    c = rgb(c)
    return np.clip(np.array([mix(c * .32, SHADE, .3), c * .55, c * .8, c, mix(c, "#fff2a8", .5), mix(c, "#fffbe6", .85)]), 0, 255)


def cols(colors, *more):
    """The given colours, then defaults: a hex, or a number that shades the first colour (-1 dark .. 1 light)."""
    got = [rgb(c) for c in ([colors] if isinstance(colors, str) else list(colors))] or [rgb("#888888")]
    for d in more[len(got) - 1:]:
        got.append(rgb(d) if isinstance(d, str) else mix(got[0], LIGHT if d > 0 else SHADE, abs(d)))
    return got


def rng(*key): return np.random.default_rng(zlib.crc32(repr(key).encode()))


# ---------------------------------------------------------------- canvas

def rim(m):
    """+1 where a shape catches the light (top left edge), -1 where it falls away."""
    p = np.pad(m, 1)
    return np.clip(1 * ~p[:-2, 1:-1] + ~p[1:-1, :-2] - ~p[2:, 1:-1] * 1 - ~p[1:-1, 2:] * 1, -1, 1) * m


def erode(m, k=1):
    for _ in range(k):
        p = np.pad(m, 1)
        m = m & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
    return m


class Art:
    """Canvas with hard pixels. U runs along the diagonal to the top right, V across it (negative = lit side)."""

    def __init__(s, w=32, h=None):
        s.w, s.h = w, h or w
        s.rgb, s.a = np.zeros((s.h, w, 3)), np.zeros((s.h, w))
        s.bare = np.zeros((s.h, w), bool)
        s.Y, s.X = np.mgrid[0:s.h, 0:w].astype(float)
        s.U, s.V = s.X + (s.h - 1 - s.Y), s.X - (s.h - 1 - s.Y)

    def P(s, u, v): return (u + v) / 2, s.h - 1 - (u - v) / 2

    def put(s, m, R, t, bare=False, alpha=255):
        t = np.clip(np.rint(np.broadcast_to(t, m.shape)), 0, 5).astype(int)
        s.rgb[m], s.a[m], s.bare[m] = R[t[m]], alpha, bare

    def fill(s, m, R, t=3, bev=1): s.put(m, R, t + bev * rim(m))

    def cut(s, m): s.a[m] = 0

    def dist(s, x, y): return np.hypot(s.X - x, s.Y - y)

    def disc(s, x, y, r): return s.dist(x, y) <= r

    def poly(s, pts):
        inside = np.zeros(s.a.shape, bool)
        for (x0, y0), (x1, y1) in zip(pts, pts[1:] + pts[:1]):
            if y0 == y1: continue
            hit = ((y0 > s.Y) != (y1 > s.Y)) & (s.X < (x1 - x0) * (s.Y - y0) / (y1 - y0) + x0)
            inside ^= hit
        return inside

    def stroke(s, pts, w0, w1=None):
        """Mask, position 0..1 along, signed distance across a curve of points with a half width that may change."""
        p = np.asarray(pts, float)
        if len(p) < 9: p = np.vstack([np.linspace(a, b, 24, endpoint=False) for a, b in zip(p, p[1:])] + [p[-1:]])
        n = len(p)
        w = np.asarray(w0, float) if np.ndim(w0) else np.linspace(w0, w0 if w1 is None else w1, n)
        dx, dy = s.X[..., None] - p[:, 0], s.Y[..., None] - p[:, 1]
        i = np.argmin(np.hypot(dx, dy) - w, axis=2)
        yy, xx = np.indices(i.shape)
        d = np.hypot(dx, dy)[yy, xx, i]
        tx, ty = np.gradient(p[:, 0])[i], np.gradient(p[:, 1])[i]
        side = (tx * dy[yy, xx, i] - ty * dx[yy, xx, i]) / (np.hypot(tx, ty) + 1e-6)
        return d <= w[i], i / (n - 1), side

    def line(s, p, q, R, t, bare=True, dash=0):
        n = int(max(abs(q[0] - p[0]), abs(q[1] - p[1])) + .5) + 1
        for k, (x, y) in enumerate(zip(np.linspace(p[0], q[0], n), np.linspace(p[1], q[1], n))):
            if not dash or k % (2 * dash) < dash: s.dot(x, y, R, t, bare)

    def dot(s, x, y, R, t, bare=False):
        x, y = int(math.floor(x + .5)), int(math.floor(y + .5))
        if 0 <= x < s.w and 0 <= y < s.h:
            s.rgb[y, x], s.a[y, x], s.bare[y, x] = R[int(np.clip(t, 0, 5))], 255, bare

    def outline(s, keep=None):
        """Dark selective outline in the colour of what it surrounds, softer on the lit side."""
        solid = (s.a > 0) & ~s.bare
        acc, n, lit = np.zeros_like(s.rgb), np.zeros(s.a.shape), np.zeros(s.a.shape, bool)
        for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
            m = np.zeros_like(solid)
            c = np.zeros_like(s.rgb)
            src = (slice(max(dy, 0), s.h + min(dy, 0)), slice(max(dx, 0), s.w + min(dx, 0)))
            dst = (slice(max(-dy, 0), s.h + min(-dy, 0)), slice(max(-dx, 0), s.w + min(-dx, 0)))
            m[dst], c[dst] = solid[src], s.rgb[src]
            acc += c * m[..., None]
            n += m
            if dy + dx > 0: lit |= m
            else: lit &= ~m
        e = (s.a == 0) & (n > 0)
        if keep is not None: e &= ~keep
        c = acc[e] / n[e][:, None]
        f = np.where(lit[e], .42, .26)[:, None]
        s.rgb[e], s.a[e] = c * f + (SHADE * .55 - c * f) * .35, 255
        return s

    def img(s):
        return Image.fromarray(np.dstack([s.rgb, s.a]).round().clip(0, 255).astype(np.uint8))


def bez(p0, p1, p2, n=48):
    t = np.linspace(0, 1, n)[:, None]
    p0, p1, p2 = (np.asarray(p, float) for p in (p0, p1, p2))
    return (1 - t) ** 2 * p0 + 2 * t * (1 - t) * p1 + t * t * p2


# ---------------------------------------------------------------- blocks

N = 16
YY, XX = np.mgrid[0:N, 0:N]


def noise(g, cx=4, cy=4, n=N):
    """Smooth noise that tiles; cells are cx wide and cy high."""
    v = g.random((n // cy, n // cx))
    y, x = (np.arange(n) + .5) / cy, (np.arange(n) + .5) / cx
    yi, xi = y.astype(int), x.astype(int)
    f = lambda q: q * q * (3 - 2 * q)
    fy, fx = f(y - yi)[:, None], f(x - xi)[None]
    a, b = v[yi], v[(yi + 1) % v.shape[0]]
    xj = (xi + 1) % v.shape[1]
    return (a[:, xi] * (1 - fx) + a[:, xj] * fx) * (1 - fy) + (b[:, xi] * (1 - fx) + b[:, xj] * fx) * fy


def bands(v, *cuts):
    """0,1,2.. by share of the area, so the balance of tones never depends on luck."""
    return sum((v > np.quantile(v, c)).astype(int) for c in cuts)


def cells(g, k, stretch=1.0):
    """Tiling Voronoi: cell number, distance to its centre, distance to the border, offset from the centre."""
    pts = [g.random(2) * N]
    wrap = lambda d: (d + N / 2) % N - N / 2
    while len(pts) < k:
        c = g.random((12, 2)) * N
        far = [min(np.hypot(*wrap(p - q)) for q in pts) for p in c]
        pts.append(c[int(np.argmax(far))])
    p = np.array(pts)
    dy, dx = wrap(YY[..., None] - p[:, 0]) * stretch, wrap(XX[..., None] - p[:, 1])
    d = np.hypot(dy, dx)
    i = np.argmin(d, axis=2)
    s = np.sort(d, axis=2)
    pick = lambda a: np.take_along_axis(a, i[..., None], 2)[..., 0]
    return i, s[..., 0], s[..., 1] - s[..., 0], pick(dx), pick(dy)


def wrim(i):
    """Light and shade between neighbouring areas of a tiling map."""
    d = lambda k, ax: (i != np.roll(i, k, ax)).astype(int)
    return np.clip(d(1, 0) + d(1, 1) - d(-1, 0) - d(-1, 1), -1, 1)


def tex(t, R, m=None, a=None):
    t = np.clip(np.rint(t), 0, 5).astype(int)
    m = np.zeros_like(t) if m is None else m.astype(int)
    a = np.full(t.shape, 255) if a is None else a
    return Image.fromarray(np.dstack([np.stack(R)[m, t], a]).round().clip(0, 255).astype(np.uint8))


def ramps(c, k): return [ramp(x, k) for x in c]


def rock(g):
    t = 2 + bands(noise(g, 4, 2) + .5 * noise(g, 8, 4) + .3 * noise(g, 2, 2), .18, .82)
    for _ in range(4):
        y, x, n = g.integers(0, 16, 2).tolist() + [int(g.integers(3, 6))]
        for i in range(n):
            t[(y + i // 3) % 16, (x + i) % 16] = 1 if 0 < i < n - 1 else 2
            t[(y + i // 3 + 1) % 16, (x + i) % 16] = 4
    return t


def b_stone(g, c):
    c = cols(c, -.15)
    t = rock(g)
    m = bands(noise(g, 8, 4), .86) if len(c) > 1 else None
    return tex(t, ramps(c, .55), m)


def b_smooth(g, c):
    t = frame(3 + 0 * XX, 4, 2)
    t[15, 15] = 1
    for _ in range(3):
        y, x = g.integers(3, 12, 2)
        t[y, x:x + 2] = 4
    for _ in range(2): t[tuple(g.integers(3, 13, 2))] = 2
    return tex(t, ramps(cols(c), .4))


def b_bricks(g, c):
    c = cols(c, -.42)
    t, m = np.zeros((16, 16)), np.zeros((16, 16))
    for r in range(4):
        for b in range(2):
            base = g.choice([2, 3, 3, 3, 4]) * .5 + 1.5
            for i in range(8):
                x = (b * 8 + i + 4 * (r % 2)) % 16
                for j in range(4):
                    joint = i == 7 or j == 3
                    t[r * 4 + j, x] = 3 if joint else base + (j == 0) + .5 * (i == 0) - (j == 2) * .7 - .5 * (i == 6)
                    m[r * 4 + j, x] = joint
            if g.random() < .4: t[r * 4 + 1, (b * 8 + 4 * (r % 2) + int(g.integers(1, 6))) % 16] -= 1
    return tex(t, ramps(c, .65), m)


def b_tiles(g, c):
    two = len(c) > 1
    c = cols(c, -.45)
    y, x = YY % 8, XX % 8
    t = 3 + ((y == 0) | (x == 0)) * 1 - ((y == 6) | (x == 6)) * 1
    tone = g.permutation([0, 0, .5, -.5])[(YY // 8) * 2 + XX // 8]
    t = t + tone + ((x + y == 4) & (x > 0) & (y > 0)) * 1
    m = ((y == 7) | (x == 7)).astype(int)
    if two:
        d = np.minimum(y, 7 - y) + np.minimum(x, 7 - x)
        inlay = np.abs((YY - 7 + 4) % 8 - 4) + np.abs((XX - 7 + 4) % 8 - 4) <= 1
        t, m = np.where(inlay, 3 + (y == 6), t), m | inlay
    else: t = np.where(m, 3, t)
    return tex(t, ramps(c, .55), m)


def boards(g, width=4):
    t = np.zeros((16, 16))
    for r in range(16 // width):
        base = 3 + g.choice([0, 0, -.5, .5])
        row = np.full((width, 16), base)
        for _ in range(3):
            j, x, n, d = int(g.integers(0, width - 1)), int(g.integers(16)), int(g.integers(3, 8)), g.choice([-1, -1, 1])
            for i in range(n): row[j, (x + i) % 16] = base + d
        row[0] = np.maximum(row[0], base + .5)
        row[width - 1] = 1
        e = (int(g.integers(2, 6)) + 8 * (r % 2)) % 16
        row[:, e] = 1
        row[0, (e + 1) % 16] = 5
        if width > 3: row[1, (e + 2) % 16] = row[1, (e - 2) % 16] = 1
        t[r * width:(r + 1) * width] = row
    return t


def b_planks(g, c): return tex(boards(g), ramps(cols(c), .65))


def b_log(g, c):
    c = cols(c, .35)
    R = ramps(c, .7)
    side, edges = np.full((16, 16), 3.0), [walk(g, .6, 0) + x for x in (0, 3.4, 6.2, 10, 13)]
    for n, w in enumerate(edges):
        for y in range(16):
            x = int(round(w[y]))
            broken = (y + n * 5) % 16 == 4
            side[y, x % 16] = 2 if broken else 1
            side[y, (x + 1) % 16] = 4 if not broken else 3
            side[y, (x - 1) % 16] = 2
        y = int(g.integers(16))
        side[y, int(round(w[y] + 1)) % 16:int(round(w[y] + 3)) % 16] = 1.6
    d = np.maximum(abs(XX - 7.5), abs(YY - 7.5)) * .55 + np.hypot(XX - 7.5, YY - 7.5) * .45
    top = np.where(np.floor(d + noise(g, 8, 8)) % 2 == 0, 3, 2) + (d < 1.6)
    top[(XX == YY) & (XX > 8) & (XX < 13)] = 1
    bark = (XX % 15 == 0) | (YY % 15 == 0)
    end = tex(np.where(bark, 2 + (XX == 0) + (YY == 0), top), R, 1 - bark)
    return {"side": tex(side, R), "top": end, "bottom": end, "end": end, "all": tex(side, R)}


def frame(t, hi=4, lo=2):
    t[0], t[:, 0], t[15, 1:], t[1:, 15] = hi, hi, lo, lo
    return t


def b_metal(g, c):
    t = 3 + 0 * XX
    for y in (3, 6, 11): t[y, 2:14] = 4
    for y in (4, 7, 12): t[y, 2:14] = 2
    s = (XX + YY) % 16
    t += ((s == 5) | (s == 6) | (s == 9)) & (t < 5) & (t > 1)
    return tex(frame(t, 5, 1), ramps(cols(c), .6))


def b_plate(g, c):
    c = cols(c, .12)
    t = 3 - bands(noise(g, 8, 4), .8)
    frame(t, 4, 1)
    t[2, 2:14], t[2:14, 2], t[13, 3:14], t[3:14, 13] = 2, 2, 4, 4
    x, y = g.integers(4, 9, 2)
    for i in range(4): t[y + i, x + i // 2] = 4
    m = 0 * XX
    for y in (3, 11):
        for x in (3, 11):
            m[y:y + 2, x:x + 2] = 1
            t[y:y + 2, x:x + 2] = [[5, 4], [3, 1]]
            t[y + 2, x:x + 2] = 1
    return tex(t, ramps(c, .7), m)


def b_grate(g, c):
    x, y = XX % 4, YY % 8
    hole = (x > 1) & (y > 1)
    t = 3 + (x == 0) - (y == 1) + (y == 0) * 1.0
    t[(x == 1) & (y > 1)] = 1.5
    t[(x == 0) & (y == 0)] = 5
    return tex(t, ramps(cols(c), .8), None, np.where(hole, 0, 255))


def b_cloth(g, c):
    c = cols(c)
    y, x = YY % 2, XX % 2
    over = (YY // 2 + XX // 2) % 2
    t = np.where(over, 3 + (y == 0) * .6 - (y == 1) * .6, 3 + (x == 0) * .6 - (x == 1) * .8)
    t = t + bands(noise(g, 8, 8), .3, .75) * .6 - .6
    m = bands(noise(g, 8, 8), .7) * over if len(c) > 1 else None
    return tex(t, ramps(c, .4), m)


def b_quilt(g, c):
    c = cols(c, .45, -.3) if len(c) < 3 else cols(c)
    y, x = YY % 8, XX % 8
    which = np.array([0, 1, 2 % len(c), 0])[(YY // 8) * 2 + XX // 8] if len(c) < 4 else ((YY // 8) * 2 + XX // 8)
    t = 3 + (x + y < 5) * 1.0 - (x + y > 10) * 1.0
    seam = (x == 0) | (y == 0)
    t[seam] = 1
    t[((y == 1) & (x % 2 == 0) | (x == 1) & (y % 2 == 0)) & ~seam] = 5
    m = which.copy()
    for q in range(4):
        oy, ox = 8 * (q // 2), 8 * (q % 2)
        motif = [((4, 4), (4, 5), (5, 4), (5, 5)), ((3, 4), (4, 3), (4, 5), (5, 4), (4, 4)), ((3, 3), (3, 6), (6, 3), (6, 6)), ((3, 5), (4, 4), (5, 3), (6, 4), (5, 5))][int(g.integers(4))]
        for j, i in motif: m[oy + j, ox + i], t[oy + j, ox + i] = (which[oy + 4, ox + 4] + 1) % len(c), 3.5
    return tex(t, ramps(c, .6), m)


def b_carpet(g, c):
    two = len(c) > 1
    c = cols(c, .3, .55)
    d, e = abs(XX - 7.5) + abs(YY - 7.5), 15 - abs(XX - 7.5) - abs(YY - 7.5)
    m = np.where((d > 6) & (d < 8), 1, np.where(d < 3, 2, np.where((e > 3) & (e < 5), 1, 0)))
    m = np.where((d >= 1.1) | (d > 3), m, 1)
    t = 3 + ((XX + YY) % 2) * .8 - .4 + (bands(noise(g, 4, 4), .75) if not two else 0) * .5
    return tex(t, ramps(c, .42 if two else .35), m)


def b_glass(g, c):
    lead = len(c) > 1
    c = cols(c, -.6)
    t, a, m = 3 + 0 * XX, np.full((16, 16), 104), 0 * XX
    s = XX + YY
    for k, w, lo, hi in ((9, 1, 2, 9), (12, 0, 2, 7), (22, 1, 8, 14)):
        hit = (s >= k) & (s <= k + w) & (YY >= lo) & (YY <= hi)
        t[hit], a[hit] = 5, 175
    edge = (XX % 15 == 0) | (YY % 15 == 0)
    t[edge], a[edge] = 4, 225
    t[15], t[:, 15] = 2, 2
    if lead:
        came = (abs(XX - 7.5) + abs(YY - 7.5) == 7) | (abs(XX - 7.5) + abs(YY - 7.5) == 8) & (XX + YY < 15) | edge
        m[came], a[came], t[came] = 1, 255, 3 + (rim(came)[came] > 0)
    return tex(t, ramps(c, .8), m, a)


def walk(g, amp=2.2, turns=1):
    """A line from top to bottom that meets itself again: x for every y."""
    p, q = g.random(2) * 6.3
    y = np.arange(16) * 2 * math.pi / 16
    return amp * np.sin(y + p) + amp * .5 * np.sin(2 * y + q) + turns * np.arange(16)


def b_ice(g, c):
    t = 3 + bands(noise(g, 8, 4) + .4 * noise(g, 4, 4), .6) * .7
    for k in range(5):
        y, x, n = g.integers(16), g.integers(16), int(g.integers(3, 7))
        for i in range(n): t[(y - i) % 16, (x + i) % 16] = 5
    y, x, w = g.integers(16), g.integers(16), walk(g, 1.2, 0)
    for i in range(9):
        q = int(round(x + w[i] + i * .7))
        t[(y + i) % 16, q % 16], t[(y + i) % 16, (q + 1) % 16] = 1.6, 4
    return tex(t, ramps(cols(c), .5))


def soil(g):
    i, *_ = cells(g, 34)
    t = g.choice([2, 2, 3, 3, 3, 4], 34)[i].astype(float)
    return t


def b_dirt(g, c):
    two = len(c) > 1
    c = cols(c, .2)
    t, m = soil(g), 0 * XX
    for _ in range(4):
        y, x = g.integers(0, 16, 2)
        for j, i, v in ((0, 0, 5), (0, 1, 4), (1, 0, 3), (1, 1, 2), (2, 0, 1), (2, 1, 1)):
            t[(y + j) % 16, (x + i) % 16] = v
            m[(y + j) % 16, (x + i) % 16] = two and j < 2
    return tex(t, ramps(c, .55), m)


def b_sand(g, c):
    q = (YY + np.rint(1.4 * np.sin(XX * 2 * math.pi / 16 + g.random() * 6))) % 8
    t = 3 + (q == 0) * 1 - (q == 1) * 1.0
    v = noise(g, 4, 2)
    t = np.where((v > np.quantile(v, .72)) & (q < 2), 3, t)
    for _ in range(9): t[tuple(g.integers(0, 16, 2))] += g.choice([-1, 1])
    return tex(t, ramps(cols(c), .4))


def b_gravel(g, c):
    c = cols(c, -.1, .15)
    i, d, b, dx, dy = cells(g, 20)
    t = g.choice([2, 3, 3, 4], 20)[i] - .6 * np.sign(dx + dy) * (abs(dx + dy) > 1.2)
    t[b < 1.0] = 1
    return tex(t, ramps(c, .65), g.integers(0, len(c), 20)[i])


def tufts(g, t, n):
    for _ in range(n):
        y, x, h = g.integers(16), g.integers(16), g.integers(2, 4)
        for j in range(h): t[(y - j) % 16, x] = 4 + (j == h - 1)
        t[(y + 1) % 16, x] = 1.6
        t[y, (x + 1) % 16] = 2
    return t


def b_grass(g, c):
    c = cols(c, "#7a5638")
    R = ramps(c, .55)
    top = tufts(g, 2.6 + bands(noise(g, 4, 4), .4) * .6, 20)
    s, m = soil(g), np.ones((16, 16))
    h = 3 + bands(noise(g, 2, 16)[0], .3, .6, .85)
    for x in range(16):
        s[:h[x], x], m[:h[x], x] = 3, 0
        s[0, x], s[h[x] - 1, x] = 4 + (x % 5 == 0), 2
        if h[x] > 4: s[1:3, x] = 4
        s[h[x], x] = 1
    dirt = tex(soil(g), [R[1]])
    return {"top": tex(top, R), "side": tex(s, R, m), "bottom": dirt, "all": tex(top, R)}


def b_moss(g, c):
    two = len(c) > 1
    c = cols(c, .4)
    i, d, b, dx, dy = cells(g, 15)
    t = 3 - .5 * (dx + dy) * .6
    t[b < .9] = 1.4
    m = 0 * XX
    for _ in range(9 if two else 6):
        y, x = g.integers(0, 16, 2)
        t[y, x], m[y, x] = 5 if not two else 4, two
    return tex(t, ramps(c, .6), m)


def b_paper(g, c):
    c = cols(c, "#7d9cc0")
    t, m = 3 + 0 * XX, 0 * XX
    for k in range(4):
        y0, x0 = [(1, 1), (6, 8), (10, 2), (13, 10)][k] + g.integers(-1, 2, 2)
        h, w, lift = int(g.integers(6, 9)), int(g.integers(9, 13)), g.choice([0, .5, 1])
        for j in range(h + 1):
            for i in range(w + 1):
                y, x = (y0 + j) % 16, (x0 + i) % 16
                m[y, x] = 0
                if j == h or i == w: t[y, x] = 2 if (j and i) else t[y, x]
                else: t[y, x] = 3 + lift * .5 + (j == 0 or i == 0)
        if k % 2 == 0:
            for j in range(2, h - 1, 2):
                for i in range(2, int(g.integers(5, w - 1))): m[(y0 + j) % 16, (x0 + i) % 16] = 1
    return tex(np.where(m, 4, t), ramps(c, .42), m)


def b_chalk(g, c):
    t = 2.4 + bands(noise(g, 4, 2) + .5 * noise(g, 2, 2), .2, .7) * .8
    for _ in range(4):
        y, x, n = g.integers(16), g.integers(16), g.integers(4, 8)
        for i in range(n): t[(y - i // 2) % 16, (x + i) % 16] = 5
    for _ in range(4): t[tuple(g.integers(0, 16, 2))] = 1.4
    return tex(t, ramps(cols(c), .3))


def b_blueprint(g, c):
    c = cols(c, "#dcebf7")
    a = Art(16)
    B, W = ramp(c[0], .55), ramp(c[1], .5)
    a.put(a.a == 0, B, 3 - bands(noise(g, 8, 8), .7) * .5)
    a.put((XX % 4 == 0) | (YY % 4 == 0), B, 3.6)
    a.put((XX % 8 == 0) | (YY % 8 == 0), B, 4.4)
    k = int(g.integers(5))
    if k == 0:
        r = a.dist(8, 8)
        a.put((r > 4.4) & (r < 5.5), W, 3)
        a.line((8, 1), (8, 15), W, 2, dash=2), a.line((1, 8), (15, 8), W, 2, dash=2)
    elif k == 1:
        for p, q in (((3, 13), (3, 7)), ((13, 13), (13, 7)), ((3, 13), (13, 13)), ((2, 7), (8, 2)), ((14, 7), (8, 2)), ((7, 13), (7, 10)), ((9, 13), (9, 10)), ((7, 10), (9, 10))): a.line(p, q, W, 3)
    elif k == 2:
        for p, q in (((2, 12), (13, 12)), ((13, 12), (13, 3)), ((2, 12), (13, 3)), ((11, 12), (11, 10)), ((11, 10), (13, 10))): a.line(p, q, W, 3)
    elif k == 3:
        a.line((3, 4), (13, 4), W, 3), a.line((3, 2), (3, 6), W, 3), a.line((13, 2), (13, 6), W, 3)
        m, t, _ = a.stroke(bez((2, 13), (8, 5), (14, 13)), .6)
        a.put(m, W, 3)
    else:
        for i in range(3): a.line((3, 11 + i * 2 - 2), (3 + int(g.integers(4, 9)), 11 + i * 2 - 2), W, 2)
        m = a.disc(11, 5, 3.2) & ~a.disc(11, 5, 2)
        a.put(m, W, 3)
    return a.img()


def b_letters(g, c):
    c = cols(c, "#b3392f", "#7a86a8")
    t, m = np.ones((16, 16)), np.zeros((16, 16))
    y = 0
    for r, h in enumerate((5, 5, 6)):
        off = int(g.integers(16))
        for b in range(2):
            lift, kind = g.choice([0, .4, .8]), int(g.integers(3))
            for j in range(h):
                for i in range(8):
                    Y, X = y + j, (off + b * 8 + i) % 16
                    v = 3 + lift + (j == 0) * .7 - (i == 6) * .5
                    if j == h - 1 or i == 7: v = 1
                    elif kind < 2 and min(i, 6 - i) == j and j < 3: v = 1.6
                    if kind == 2 and j in (1, 3) and 1 <= i < 5 + (j == 1): m[Y, X], v = 2, 3
                    if kind < 2 and i == 3 and j in (2, 3): m[Y, X], v = 1, 4 - (j == 3)
                    if kind == 2 and i == 6 and j == 0: m[Y, X], v = 1, 3
                    t[Y, X] = v
        y += h
    return tex(t, ramps(c, .5), m)


def b_bone(g, c):
    R = ramps(cols(c), .5)
    side = 3 + bands(noise(g, 4, 8), .35, .8) * .8 - .4
    for k in range(2):
        x0, w, a, n = g.integers(16), walk(g, 1, 0), int(g.integers(16)), int(g.integers(5, 11))
        for i in range(n):
            y = (a + i) % 16
            side[y, int(x0 + w[y]) % 16], side[y, int(x0 + w[y] + 1) % 16] = 1.6, 5
    d = np.hypot(XX - 7.5, YY - 7.5) + noise(g, 4, 4)
    top = np.where(d > 7.4, 3, np.where(d > 5.6, 4, 2.6))
    for q in (side, top):
        for _ in range(5):
            y, x = g.integers(2, 14, 2)
            q[y, x], q[y + 1, x] = 1, 4.4
    top[d < 2.2] = 1.4
    return {"side": tex(side, R), "top": tex(top, R), "bottom": tex(top, R), "all": tex(side, R)}


def b_crystal(g, c):
    c = cols(c, .35)
    i, d, b, dx, dy = cells(g, 8, .6)
    t = g.permutation([2, 2, 3, 3, 3, 4, 4, 2])[i] + np.where(dx > dy * .5, -.6, .6)
    t = t + wrim(i) * 1.2
    t[(b < .55) & (wrim(i) < 0)] = 1
    return tex(t, ramps(c, .85), (g.random(8) < .3)[i])


def b_ore(g, c, spots=((2, 3), (4, 11), (8, 6), (11, 13), (13, 3)), forms=(((0, 0), (0, 1), (1, 0), (1, 1), (1, 2)), ((0, 1), (1, 0), (1, 1), (2, 1), (2, 0)), ((0, 0), (0, 1), (1, 1)), ((0, 1), (0, 2), (1, 0), (1, 1), (1, 2), (2, 1)))):
    """The third colour is the glint on every piece."""
    c = cols(c, "#e0a040")
    t, m = rock(g), 0 * XX
    for y, x in spots:
        y, x = y + int(g.integers(-1, 2)), x + int(g.integers(-1, 2))
        f = forms[int(g.integers(len(forms)))]
        for j, i in f:
            for q in ((1, 0), (0, 1), (1, 1)):
                if not m[(y + j + q[0]) % 16, (x + i + q[1]) % 16]: t[(y + j + q[0]) % 16, (x + i + q[1]) % 16] = 1
        for n, (j, i) in enumerate(f): m[(y + j) % 16, (x + i) % 16], t[(y + j) % 16, (x + i) % 16] = 1 + (n == 0 and len(c) > 2), 5 if n == 0 else 2 if n == len(f) - 1 else 3.6
    R = ramps(c, .55)
    R[1:] = [ramp(x, .95) for x in c[1:]]
    return tex(t, R, m)


PIECES4 = ((1, 2), (3, 10), (9, 5), (11, 12))
def b_ore_gem(g, c): return b_ore(g, c, PIECES4, (((1, 1), (0, 1), (0, 2), (1, 0), (1, 2), (2, 1), (2, 0), (3, 1)), ((1, 1), (0, 1), (1, 0), (2, 0), (2, 1), (3, 0)), ((1, 1), (0, 2), (1, 2), (1, 3), (2, 1), (2, 2), (3, 2))))
def b_ore_round(g, c): return b_ore(g, c, PIECES4, (((1, 1), (0, 1), (0, 2), (1, 0), (1, 2), (1, 3), (2, 0), (2, 1), (2, 2), (3, 1), (3, 2), (2, 3)), ((1, 1), (0, 1), (1, 0), (1, 2), (2, 0), (2, 1), (2, 2))))


def b_pumpkin(g, c):
    c = cols(c, "#5f7a34")
    t = np.array([4, 4.6, 4, 3, 2, 3.6, 4.4, 4, 3, 2, 3.6, 4.4, 3.6, 3, 2, 3])[XX] - (YY > 12) * .8 + (noise(g, 2, 4) > .7) * .5
    d = np.hypot(XX - 7.5, YY - 7.5)
    top = 3 + np.cos(np.arctan2(YY - 7.5, XX - 7.5) * 8) * 1.1 - (d > 7) * .6
    return {"side": tex(t, ramps(c, .85)), "top": tex(np.where(d < 2.4, 3 + (XX < 8), top), ramps(c, .85), d < 2.4), "bottom": tex(top - .8, ramps(c, .85))}


def carved(name):
    """A framed stone with one sign let into it: all stones of the portals."""
    def f(g, c):
        c = cols(c, "#e0c060")
        t, m = rock(g) + .4, 0 * XX
        t[(XX == 0) | (YY == 0)], t[(XX == 15) | (YY == 15)] = 4.6, 1
        inner = (XX > 1) & (XX < 14) & (YY > 1) & (YY < 14)
        t[inner] -= .9
        t[inner & ((XX == 2) | (YY == 2))], t[inner & ((XX == 13) | (YY == 13))] = .6, 4.4
        for y, x in ((1, 1), (1, 14), (14, 1), (14, 14)): m[y, x], t[y, x] = 1, 4
        for j, row in enumerate(EMBLEMS[name]):
            for i, ch in enumerate(row):
                if ch == "#": m[j + 4, i + 4], t[j + 4, i + 4] = 1, 4 + (i + j < 5) - (i + j > 8); t[j + 5, i + 5] = t[j + 5, i + 5] if m[j + 5, i + 5] else .8
        R = ramps(c, .7)
        R[1] = ramp(c[1], .95)
        return tex(t, R, m)
    return f


def b_bone_soil(g, c):
    c = cols(c, "#e6dcc3")
    return b_ore(g, c + [mix(c[1], "#ffffff", .5)], ((1, 2), (4, 10), (9, 4), (12, 11)), (((0, 0), (1, 1), (2, 2), (2, 3), (3, 2), (0, 1), (1, 0)), ((1, 0), (1, 1), (1, 2), (0, 3), (2, 3), (0, 0)), ((0, 1), (1, 1), (2, 1), (3, 0), (3, 2))))


def b_harvester(g, c):
    """Side: a frame with a row of blades below a vent. Top: a grate."""
    c = cols(c, -.45, "#e8c458")
    t, m = np.full((16, 16), 3.), 0 * XX
    frame(t, 4.6, 1)
    top = t.copy(); hole = (XX > 2) & (XX < 13) & (YY > 2) & (YY < 13)
    top[hole] = np.where((XX % 3 == 0) | (YY % 3 == 0), 3.6, .6)[hole]
    vent = (XX > 3) & (XX < 12) & (YY > 1) & (YY < 6)
    t[vent] = np.where(YY % 2 == 0, .8, 3.8)[vent]
    belt = (YY > 6) & (YY < 15) & (XX > 0) & (XX < 15)
    m[belt], t[belt] = 1, 1
    for x in (1, 5, 9, 13):
        for k in range(6):
            for w in range(3 - k // 2):
                if x + w + k // 3 < 15: m[8 + k, x + w + k // 3], t[8 + k, x + w + k // 3] = 0, 5 - w * 1.2
    m[7, 1:15], t[7, 1:15] = 2, 3.4
    for y, x in ((1, 1), (1, 14), (14, 1), (14, 14)): m[y, x], t[y, x] = 2, 4
    return {"side": tex(t, ramps(c, .8), m), "top": tex(top, ramps(c, .8)), "bottom": tex(top, ramps(c, .8))}


def b_clock(g, c):
    c = cols(c, "#b08d4c", "#2b2a2e")
    d = np.hypot(XX - 7.5, YY - 7.5)
    m, t = np.where(d < 7.6, np.where(d < 5.8, 0, 1), 0), np.where(d < 5.8, 4.4, np.where(d < 7.6, 3.4 + (XX + YY < 13) - (XX + YY > 17), 2.4))
    for q in range(12):
        y, x = int(round(7.5 + 4.7 * math.sin(q * math.pi / 6))), int(round(7.5 + 4.7 * math.cos(q * math.pi / 6)))
        m[y, x], t[y, x] = 2, 3
    for y, x in ((7, 7), (6, 7), (5, 7), (4, 7), (8, 8), (9, 9), (8, 9)): m[y, x], t[y, x] = 2, 2
    return tex(t, ramps(c, .8), m)


def b_cog(g, c):
    c = cols(c, "#c9a04e", "#ffb347")
    t, m = 2.6 - bands(noise(g, 8, 4), .7) * .6, 0 * XX
    frame(t, 4, 1)
    d, ang = np.hypot(XX - 7.5, YY - 7.5), np.arctan2(YY - 7.5, XX - 7.5)
    k = d <= 5.4 + (np.cos(ang * 8) > .1) * 1.5
    m[k], t[k] = 1, (3.2 + wrim(k.astype(int)) * 1.2)[k]
    t[(d > 3.2) & (d < 4.2)] = 1.6
    m[d < 2.6] = 2
    t = np.where(d < 2.6, 4 + (d < 1.4), t)
    return tex(t, ramps(c, .8), m)


def b_keystone(g, c):
    c = cols(c, "#c9a04e", "#5ab4e8")
    t, m = rock(g) + .4, 0 * XX
    d = np.hypot(XX - 7.5, YY - 7.5)
    r = (d < 6.6) & (d > 4.4)
    m[r], t[r] = 1, np.where(XX + YY < 15, 4.4, 2.6)[r]
    t[d <= 4.4] = 1.6
    h = (np.hypot(XX - 7.5, YY - 6.2) < 1.9) | ((abs(XX - 7.5) < 1) & (YY > 6) & (YY < 11))
    t[h] = 0
    for y, x in ((1, 1), (1, 13), (13, 1), (13, 13)): m[y:y + 2, x:x + 2], t[y:y + 2, x:x + 2] = 2, [[5, 4], [4, 2]]
    return tex(t, ramps(c, .8), m)


def b_rust(g, c):
    c = cols(c, "#a5562c")
    t, m = 3 - bands(noise(g, 8, 4), .75), 0 * XX
    frame(t, 4, 1)
    v = noise(g, 4, 4) + .5 * noise(g, 2, 2)
    m = (v > np.quantile(v, .56)).astype(int)
    for _ in range(4):
        x, y = g.integers(1, 15), g.integers(2, 9)
        m[y:y + int(g.integers(4, 8)), x] = 1
    core = v > np.quantile(v, .85)
    t = np.where(m, 3 + (core * 1) + wrim(m) * .6 - (noise(g, 2, 2) > .7), t)
    for y in (2, 12):
        for x in (2, 12): t[y:y + 2, x:x + 2] = [[4, 3], [2, 1]]
    return tex(t, ramps(c, .65), m)


def b_baize(g, c):
    t = 3 + ((XX * 3 + YY * 5) % 16 == 0) * .8 - ((XX * 5 + YY * 3 + 7) % 16 == 0) * .8 + (bands(noise(g, 8, 8), .5) - .5) * .5
    return tex(t + ((XX + YY) % 2) * .3, ramps(cols(c), .28))


def b_parquet(g, c):
    c = cols(c)
    i, j = XX // 4, YY // 4
    k = (i - j) % 4
    flat = k < 2
    along = np.where(flat, (k * 4 + XX % 4), ((3 - k) * 4 + YY % 4))
    across = np.where(flat, YY % 4, XX % 4)
    ident = np.where(flat, ((i - k) % 4) * 7 + j * 31, i * 13 + ((j - (3 - k)) % 4) * 29 + 5)
    tone = g.choice([-.6, 0, 0, .6], 512)[ident]
    t = 3 + tone + (across == 0) * .7 - (across == 2) * .3
    grain = g.random((512, 8))[ident, along]
    t = t - ((across == 1) & (grain > .55)) * .9
    t[(across == 3) | (along == 7)] = 1.2
    return tex(t, ramps(c, .55), (ident % 3 == 0) & (len(c) > 1))


def b_marble(g, c):
    two = len(c) > 1
    c = cols(c, -.28)
    t, m = 3 + bands(noise(g, 8, 8), .55) * .6, 0 * XX
    x0 = int(g.integers(16))
    w = np.rint(walk(g, 1.8) + x0).astype(int)
    for y in range(16):
        nx = w[(y + 1) % 16] + (16 if y == 15 else 0)
        for x in range(min(w[y], nx - 1), max(w[y], nx - 1) + 1): m[y, x % 16], t[y, x % 16] = 1, 3 + (y % 6 == 0)
        t[y, (w[y] - 1) % 16] = max(t[y, (w[y] - 1) % 16], 4)
    for a, n, d in ((3, 6, -1), (11, 4, 1)):
        for i in range(1, n):
            for x in (w[a] - i,) if d < 0 else (w[a] + 2 * i, w[a] + 2 * i - 1): m[(a + i) % 16, x % 16], t[(a + i) % 16, x % 16] = 1, 4
    R = ramps(c, .4)
    if two: R[1] = ramp(c[1], .8)
    return tex(t, R, m)


def b_plaster(g, c):
    t = 2.6 + bands(noise(g, 8, 4) + .5 * noise(g, 4, 2), .3, .72) * .6
    for _ in range(4):
        y, x = g.integers(0, 16, 2)
        for i in range(5): t[int(y + round(1.4 * math.sin(i / 1.6))) % 16, (x + i) % 16] = 4.6
    y, x = g.integers(3, 12, 2)
    for j, i in ((0, 0), (1, 0), (2, 1), (3, 1), (3, 2)): t[(y + j) % 16, (x + i) % 16] = 1.5
    return tex(t, ramps(cols(c), .28))


def shingles(g, w, h, shape, c, k):
    c = cols(c, -.12)
    t, m = np.zeros((16, 16)), np.zeros((16, 16))
    for r in range(16 // h):
        for b in range(16 // w):
            base, mat = g.choice([-.5, 0, 0, .5]), g.random() < .3
            for i in range(w):
                x = (b * w + i + (r % 2) * w // 2) % 16
                for j in range(h):
                    y = r * h + j
                    e = min(i, w - 1 - i)
                    low = h - 1 - shape[min(e, len(shape) - 1)]
                    v = 3 + base + (i == 0) * .8 - (i == w - 1) * .8 + (j == 1) * .5
                    if j == 0: v = 1.6
                    if j == low: v = 2 + base
                    if j > low: v = .6
                    t[y, x], m[y, x] = v, mat
    return tex(t, ramps(c, k), m)


def b_roof(g, c): return shingles(g, 8, 4, (1, 0, 0), c, .62)


def b_scales(g, c):
    c = cols(c, .18)
    t, m = np.zeros((16, 16)), np.zeros((16, 16))
    lift, other = g.choice([-.4, 0, 0, .4], (4, 2)), g.random((4, 2)) < .3
    for r in range(4, -3, -1):
        for b in range(-1, 3):
            x, y = b * 8 + 3.5 + 4 * (r % 2), r * 4 - .5
            d = np.hypot(XX - x, (YY - y) * .72)
            on = (d <= 4.3) & (YY >= y)
            v = 3 + lift[r % 4, b % 2] + (XX < x - 1) * .8 - (XX > x + 1.6) * .8 - (YY - y < 2) * .9
            v = np.where(d > 3.5, .8, np.where((abs(XX - x + 1.5) < .6) & (YY - y > 2) & (YY - y < 5), 5, v))
            t[on], m[on] = v[on], other[r % 4, b % 2]
    return tex(t, ramps(c, .8), m)


def b_leaves(g, c):
    fruit = len(c) > 1
    c = cols(c, .5)
    t, m, a = np.full((16, 16), 1.0), 0 * XX, np.zeros((16, 16))
    forms = [((0, 1, 4), (1, 0, 4), (1, 1, 3), (1, 2, 2), (2, 1, 2)), ((0, 0, 5), (0, 1, 4), (1, 0, 3), (1, 1, 3), (1, 2, 2), (2, 2, 1)), ((0, 2, 4), (0, 1, 5), (1, 1, 3), (1, 0, 3), (2, 0, 2))]
    v = noise(g, 4, 4)
    a[v > np.quantile(v, .14)] = 255
    for off, dim in ((2, -.9), (0, .2)):
        for k in g.permutation(16):
            y, x = np.array([k // 4 * 4 + (k % 2) * 2, k % 4 * 4]) + off + g.integers(-1, 2, 2)
            lift = dim + g.choice([-.4, 0, .4])
            for j, i, q in forms[int(g.integers(3))]:
                t[(y + j) % 16, (x + i) % 16], a[(y + j) % 16, (x + i) % 16] = q + lift, 255
    v = noise(g, 4, 4)
    a[(v < np.quantile(v, .12)) & (t < 3)] = 0
    if fruit:
        for _ in range(4):
            y, x = g.integers(0, 16, 2)
            for j, i, q in ((0, 0, 5), (0, 1, 3), (1, 0, 3), (1, 1, 2)): m[(y + j) % 16, (x + i) % 16], t[(y + j) % 16, (x + i) % 16], a[(y + j) % 16, (x + i) % 16] = 1, q, 255
    return tex(t, ramps(c, .75), m, a)


def light2(c):
    c = [rgb(x) for x in c]
    return c if len(c) > 1 else [mix(c[0] * .28, SHADE, .3), c[0]]


def b_lamp(g, c):
    c = light2(c)
    d = np.maximum(abs(XX - 7.5), abs(YY - 7.5))
    r = np.hypot(XX - 6.5, YY - 6.5)
    t = np.where(r < 2.6, 5, np.where(r < 5.2, 4, 3))
    m = (d < 6).astype(int)
    t = np.where(m, t, 3 + rim(np.ones((16, 16), bool)))
    t[(d > 5) & (d < 6) & ((XX == 2) | (YY == 2))] = 2.4
    for k in (7, 8):
        bar = m.astype(bool) & (XX == k) | (m.astype(bool) & (YY == k))
        t[bar], m[bar] = 4 if k == 7 else 1, 0
    t[(d > 6) & (d < 7)] -= 1
    R = [ramp(c[0], .8), glow(c[1])]
    return tex(t, R, m)


def b_lantern(g, c):
    c = light2(c)
    R = [ramp(c[0], .8), glow(c[1])]
    t, m = 3 + 0 * XX, 0 * XX
    pane = (YY > 2) & (YY < 13) & (XX > 1) & (XX < 14) & (XX != 7) & (XX != 8)
    f = np.hypot((XX - 7.5) * 1.1, (YY - 9) * .8)
    t = np.where(pane, np.where(f < 3, 5, np.where(f < 5, 4, 3)), t)
    m = pane.astype(int)
    t[~pane] = 3 + rim(~pane)[~pane]
    t[0], t[15], t[2, 1:15], t[13, 1:15] = 4, 1, 1, 4
    cap = 3 + rim(np.ones((16, 16), bool))
    d = np.maximum(abs(XX - 7.5), abs(YY - 7.5))
    cap[(d > 4) & (d < 5)], cap[d < 2] = 1, 5
    return {"side": tex(t, R, m), "top": tex(cap, R), "bottom": tex(cap - (d < 5), R), "all": tex(t, R, m)}


def b_stripes(g, c):
    c = cols(c, .55)
    x = XX % 8
    m = (x >= 4).astype(int)
    m[x == 6] = 0
    t = 3 + (x == 0) * .8 - (x == 3) * .8 + (bands(noise(g, 8, 4), .7)) * .4
    return tex(t, ramps(c, .45), m)


def b_checker(g, c):
    c = cols(c, .6)
    y, x = YY % 8, XX % 8
    t = 3 + ((y == 0) | (x == 0)) * .9 - ((y == 7) | (x == 7)) * .9 + ((x + y == 5) & (x > 1) & (y > 1)) * .8
    return tex(t, ramps(c, .5), (YY // 8 + XX // 8) % 2)


def b_circuit(g, c):
    c = cols(c, "#ffc860", .25)
    t, m = 3 - bands(noise(g, 8, 8), .7) * .6, 0 * XX
    frame(t, 3.6, 2)
    y = int(g.integers(3, 6))
    path = [(y, x) for x in range(0, 7)] + [(q, 7) for q in range(y, 16)] + [(q, 7) for q in range(0, y)]
    path += [(y, x) for x in range(12, 16)] + [(11, x) for x in range(7, 13)] + [(q, 12) for q in range(y, 12)]
    for a, b in path: m[a, b], t[a, b] = 1, 3
    for a, b in ((y, 7), (11, 12), (11, 3), (3, 12)):
        m[a - 1:a + 2, b - 1:b + 2], t[a - 1:a + 2, b - 1:b + 2] = 2, [[4, 4, 3], [4, 3, 2], [3, 2, 1]]
        m[a, b], t[a, b] = 1, 5
    return tex(t, [ramp(c[0], .6), glow(c[1]), ramp(c[2], .8)], m)


def b_wax(g, c):
    c = cols(c)
    R = ramps(c, .5)
    side = 3 + 0 * XX
    side[:3] = 4
    x = 0
    for w in g.permutation([3, 3, 2, 3, 2, 3]):
        n = int(g.integers(5, 12))
        side[2:n, x:x + w] = 4
        side[2:n, x + w - 1] = 3 if w > 2 else 4
        side[n - 2, x] = 5
        side[n - 1, x], side[n - 1, x + w - 1] = 3, 2
        side[n, x:x + w] = 1.6
        if x + w < 16: side[2:n, x + w - 1] = 2
        x += w
    side[0] = 5
    r = np.hypot(XX - 7.5, YY - 7.5) + noise(g, 4, 4) * 2
    top = np.where(r > 7, 4, np.where(r > 6, 2.4, 3.2))
    top[(XX + YY == 9) & (XX > 2) & (XX < 7)] = 5
    return {"side": tex(side, R), "top": tex(top, R), "bottom": tex(3 - (r > 7), R), "all": tex(side, R)}


def b_gold(g, c):
    c = cols(c)
    t = 3 + 0 * XX
    s = (XX + YY)
    t[(s % 16 > 3) & (s % 16 < 7)] = 4
    t[(s % 16 == 9)] = 4
    frame(t, 5, 1)
    d = np.maximum(abs(XX - 7.5), abs(YY - 7.5))
    t[(d > 5) & (d < 6)] = 2
    t[((d > 4) & (d < 5)) & ((XX == 3) | (YY == 3))] = 5
    q = abs(XX - 7.5) + abs(YY - 7.5)
    t[(q > 2) & (q < 4)] = np.where(s < 15, 5, 1)[(q > 2) & (q < 4)]
    t[q < 2] = 4
    return tex(t, ramps(c, .75))


# --- cut-out plants, H = 16 or 32 pixels high

def leafy(a, R, x, y, d=1, t=3, n=3):
    for i in range(n):
        a.dot(x + d * (i + 1), y - (i > 0), R, t + (i > 0) * (1 if d < 0 else 0))
        if 0 < i < n - 1 or n < 3: a.dot(x + d * (i + 1), y - (i > 0) + 1, R, t - 1)


def stem(a, R, x0, x1, top, bend=0, t=2):
    pts = bez((x0, a.h - 1), (x0 + bend, (a.h + top) / 2), (x1, top), 60)
    for x, y in pts: a.dot(x, y, R, t)
    return pts


def stamp(a, x, y, rows, *R):
    """Digits: tones of the first ramp, a-f second, A-F third."""
    ox, oy = x - max(map(len, rows)) // 2, y - len(rows) // 2
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch in ". ": continue
            k = 0 if ch.isdigit() else 1 if ch.islower() else 2
            a.dot(ox + i, oy + j, R[min(k, len(R) - 1)], int(ch) if k == 0 else "abcdef".index(ch.lower()))


FLOWERS = {
    "tulip": ("5.4.3", "54433", "54432", "44332", ".332."),
    "daisy": ("..5..", ".5.4.", "5.e.4", ".5ed.3", ".4.3.", "..3.."),
    "bell": (".54.", "5443", "5443", "44332", "3.2.1"),
    "spike": (".5.", "543", ".43", "543", "54.", "443", ".32", "432"),
    "poppy": (".554.", "554443", "54dd32", "44dc32", ".3322."),
    "star": ("...5...", "5..5..4", ".55e44.", "..eed..", ".44d33.", "4..3..2", "...3..."),
    "thistle": ("5.5.4", ".544.", "54443", ".ddc.", ".dcb."),
}
FLOWERS["daisy"] = ("..55..", ".5445.", "54ee43", "44ed32", ".3432.", "..32..")


def p_plant(a, g, c, name):
    c = cols(c, "#c8a86a")
    L, Q = ramp(c[0], .85), ramp(c[1], .85)
    kinds = ("tuft", "fern", "reed", "bush", "sprout", "mushroom")
    k = next((v for p, v in ((r"_fire$", "fire"), (r"cap|shroom|fung", "mushroom"), (r"reed|rush|cat", "reed"), (r"fern", "fern"), (r"bush|berr|thyme|mint|hedge", "bush"), (r"grass|wort|sedge", "tuft"), (r"sprout|cress|sorrel", "sprout")) if re.search(p, name)), kinds[int(g.integers(5))])
    H = a.h
    if k == "fire":
        L, Q = glow(c[0]), glow(c[1])
        for x, h in ((3.4, 9), (12, 10), (7.5, 14.4)): flame(a, x, H - 1, h, L, Q)
    elif k == "tuft":
        for i, x1 in enumerate(g.permutation([1, 3, 5, 7, 9, 11, 13, 14])):
            top = H - g.integers(7, 14) * H / 16 + abs(x1 - 7.5) * .5
            pts = bez((5.5 + x1 / 4, H - 1), (6 + x1 / 5, (H + top) / 2 - 1), (x1, top), 50)
            for n, (x, y) in enumerate(pts): a.dot(x, y, L, 1.6 + 3.2 * n / 50 if i % 2 else 1 + 2.6 * n / 50)
    elif k == "fern":
        for x1, y1 in ((1, 6), (14, 5), (4, 2), (11, 1), (7, 0)):
            pts = bez((7.5, H - 1), (7.5, y1 + 2), (x1, y1 * H / 16 + 1), 40)
            for n, (x, y) in enumerate(pts):
                a.dot(x, y, L, 2)
                if n % 5 == 0 and n > 8:
                    w = 1 + (n < 32)
                    for q in range(1, w + 1): a.dot(x - q, y + q * .5, L, 4), a.dot(x + q, y + q * .5, L, 3)
    elif k == "reed":
        for x, top in ((4, 4), (8, 1), (11, 6)):
            stem(a, L, x, x, top * H / 16, 0, 3)
            y = int(top * H / 16)
            for j in range(5): a.dot(x, y + j, Q, 4 if j < 1 else 3), a.dot(x + 1, y + j, Q, 2 if 0 < j < 4 else 3)
            m, t, _ = a.stroke(bez((x, H - 1), (x + 1, H - 7), (x + (3 if x < 9 else -4), H - 9)), .5)
            a.put(m, L, 2 + 2 * t)
    elif k == "bush":
        for x, y, r in ((4, 11, 3.4), (11, 11, 3.6), (7.5, 7, 4)):
            m = a.disc(x, H - (16 - y) * (1 if H == 16 else 1.7), r * (1 if H == 16 else 1.25))
            a.fill(m, L, 2.6 + (noise(g, 2, 2, max(a.h, 16))[:a.h, :16] > .5))
        a.put((a.X > 6) & (a.X < 9) & (a.Y > H - 3), L, 1)
        for x, y in ((3, 10), (8, 5), (11, 9), (6, 12), (13, 12), (6, 8)): a.dot(x, H - 16 + y, Q, 4), a.dot(x + 1, H - 15 + y, Q, 2)
    elif k == "sprout":
        for x, top, d in ((4, 8, -1), (8, 3, 1), (12, 7, 1)):
            top = int(top * H / 16)
            stem(a, L, x, x, top, 0, 2)
            for n, y in enumerate(range(top, H - 3, 3)): leafy(a, L, x, y, -1, 3), leafy(a, L, x, y + 1, 1, 3)
            a.dot(x, top - 1, Q, 4), a.dot(x, top, Q, 3)
    else:
        for x, top, r in ((5, 6, 4), (11, 9, 3)):
            top = H - (16 - top) * H // 16
            a.fill((abs(a.X - x) <= 1 - (r < 4)) & (a.Y > top) , Q, 4)
            m = (np.hypot((a.X - x) / r, (a.Y - top - 1) / (r * .95)) <= 1.05) & (a.Y <= top + 1)
            a.fill(m, L, 3)
            a.put(m & (a.Y == top + 1), L, 1)
            a.dot(x - 1, top - 1, Q, 5), a.dot(x + 1, top - 2, Q, 4), a.dot(x + 2, top, Q, 4)


def p_flower(a, g, c, name):
    c = cols(c, "#5c8a45", "#f3cf62")
    R = [ramp(c[0], .9), glow(c[2]), ramp(c[1], .85)]
    k = next((v for p, v in ((r"bell", "bell"), (r"lav|lupin|spike|fox", "spike"), (r"tulip", "tulip"), (r"thist", "thistle"), (r"lily|star", "star"), (r"popp|rose", "poppy")) if re.search(p, name)), list(FLOWERS)[int(g.integers(7))])
    heads = ((8, 4, 0),) if k in ("star", "poppy") and g.random() < .5 else ((5, 4, 1), (11, 7, -1)) if k != "spike" else ((4, 7, 0), (8, 5, 0), (12, 8, 0))
    for n, (x, y, b) in enumerate(heads):
        y = round(y * a.h / 16) if a.h == 16 else y + 2 + n * 5
        for q in range(a.h // 16):
            if a.h > 16 and q: stamp(a, x + (3 if x < 8 else -3), y + 13, FLOWERS[k], *R)
        stem(a, R[2], 8 - b, x, y, b, 2)
        leafy(a, R[2], x + b * .5, a.h - 4 - n * 2, -1 if n % 2 else 1, 3)
        stamp(a, x, y, FLOWERS[k], *R)
    leafy(a, R[2], 8, a.h - 3, 1, 3), leafy(a, R[2], 7, a.h - 5, -1, 3)


def p_crop(a, g, c, name):
    c = cols(c, "#e8c458")
    L, Q = ramp(c[0], .85), ramp(c[1], .9)
    k = next((v for p, v in ((r"barley|wheat|grain|wort|rye|oat", 0), (r"bean|pea|berr", 1), (r"potato|root|beet|carrot|onion", 2)) if re.search(p, name)), int(g.integers(3)))
    H = a.h
    if H > 16 and k == 2: k = 1
    if k == 0:
        for n, x in enumerate((2, 5, 8, 11, 14)):
            top = 2 + (n % 2) * 2 + int(g.integers(0, 2))
            lean = int(g.integers(-1, 2))
            stem(a, L, x, x + lean, top + 4, 0, 2 + n % 2)
            for j in range(6):
                X = x + lean
                a.dot(X, top + j, Q, 4 - (j > 3)), a.dot(X + (1 if j % 2 else -1), top + j, Q, 5 if j % 2 == 0 else 2)
            a.dot(X, top - 1, Q, 5), a.dot(X + 1, top - 2, Q, 4)
            leafy(a, L, x, H - 5 + n % 3, 1 if n % 2 else -1, 3)
    elif k == 1:
        for x in (3, 8, 13):
            stem(a, L, x, x, 1, 0, 1)
            for y in range(1, H - 1, 4):
                d = 1 if (y // 4) % 2 else -1
                stamp(a, x + d, y + 1, (".4.", "443", ".32"), L)
                stamp(a, x - d, y + 3, ("5", "4", "3", "2"), Q)
    else:
        for x0 in (4, 11):
            for x1, y1 in ((-4, 6), (4, 6), (-2, 2), (2, 1), (0, 4)):
                m, t, _ = a.stroke(bez((x0, H - 3), (x0 + x1 * .3, H - 8), (x0 + x1, H - 16 + y1 + 2)), .4, 1.2)
                a.put(m, L, 1.6 + 2.6 * t)
            stamp(a, x0, H - 2, ("5443", "4332", ".32."), Q)


def p_vine(a, g, c, name):
    c = cols(c, .4)
    L, Q = ramp(c[0], .85), ramp(c[1], .9)
    flowers = g.random() < .6
    for n, x0 in enumerate((2, 6, 10, 14)):
        w = np.round(1.2 * np.sin(np.arange(16) * 2 * math.pi / 16 + n * 1.7)).astype(int)
        for y in range(a.h): a.dot((x0 + w[y % 16]) % 16, y, L, 1.6)
        for y in range(int(g.integers(0, 3)), a.h, 4):
            d = 1 if (y // 4 + n) % 2 else -1
            for i, j, t in ((1, 0, 4), (1, 1, 3), (2, 0, 3 + (d < 0)), (2, 1, 2), (1, 2, 2)): a.dot((x0 + w[y % 16] + d * i) % 16, (y + j) % a.h, L, t)
            if flowers and (y // 4 + n) % 3 == 0:
                X = x0 + w[y % 16] - d
                a.dot(X % 16, y, Q, 5), a.dot((X - d) % 16, y, Q, 3), a.dot(X % 16, (y + 1) % a.h, Q, 3)


def p_web(a, g, c, name):
    R = ramp(cols(c)[0], .5)
    corner = g.random() < .5
    x0, y0 = (0, 0) if corner else (7.5, a.h / 2 - .5)
    rays = [(15, 0), (15, 9), (9, 15), (0, 15)] if corner else [(1, 0), (14, 1), (15, 8), (13, 15), (2, 15), (0, 7)]
    for p, q in zip(rays, rays[1:] + ([] if corner else rays[:1])):
        for f in (.4, .8):
            P, Q = (np.array([x0 + (z[0] - x0) * f, y0 + (z[1] - y0) * f]) for z in (p, q))
            mid = (P + Q) / 2 + (np.array([x0, y0]) - (P + Q) / 2) * .3
            for x, y in bez(P, mid, Q, 24): a.dot(x, y, R, 2)
    for p in rays: a.line((x0, y0), p, R, 5)


PLANTS = {"plant": p_plant, "flower": p_flower, "crop": p_crop, "vine": p_vine, "web": p_web}
BLOCKS = {n[2:]: f for n, f in globals().items() if n.startswith("b_")}
BLOCKS["roof_tiles"] = BLOCKS.pop("roof")
LOOKS = "stone bricks tiles planks log metal plate grate cloth quilt carpet glass ice dirt sand gravel grass moss paper chalk blueprint letters bone crystal ore rust baize parquet marble plaster roof_tiles leaves lamp lantern plant flower crop vine web smooth stripes checker circuit scales wax gold".split() + "ore_gem ore_round pumpkin bone_soil harvester clock cog keystone".split()


def door(look, colors, seed, name):
    """Two halves of a framed door cut from the look, with a pane, a rail and a handle."""
    src = block(look, colors, seed, name)
    src = np.asarray(src.get("all", src.get("side")), float)
    d = np.vstack([src, src]).copy()
    d[..., 3] = 255
    y, x = np.mgrid[0:32, 0:16]
    k = np.ones((32, 16))
    for y0, y1 in ((3, 13), (17, 29)):
        inner = (x > 2) & (x < 13) & (y >= y0) & (y < y1)
        k[inner] = .86
        r = rim(inner)
        k[r > 0], k[r < 0] = .55, 1.2
    k *= 1 + .18 * rim(np.ones((32, 16), bool))
    d[..., :3] *= k[..., None]
    c = cols(colors, -.4, "#ffe2a0")
    pane = (x > 3) & (x < 12) & (y > 3) & (y < 12) & (x != 7) & (x != 8) & (y != 7)
    d[pane, :3] = glow(c[2])[np.where(x + y < 13, 4, 3)[pane]]
    h = ramp("#c79a45")
    for j, i, t in ((15, 12, 5), (16, 12, 3), (15, 13, 4), (16, 13, 2), (17, 13, 1)): d[j, i, :3] = h[t]
    d = Image.fromarray(d.clip(0, 255).astype(np.uint8))
    return {"top": d.crop((0, 0, 16, 16)), "bottom": d.crop((0, 16, 16, 32)), "all": d.crop((0, 0, 16, 16))}


def block(look, colors, seed=0, name=""):
    """Images by key. name (the block's id) helps plants pick a fitting species.
    'door:<look>' and 'tall:<plant look>' give the two halves top and bottom."""
    if look.startswith("door:"): return door(look[5:], colors, seed, name)
    g = rng(look.split(":")[-1], seed)
    if look.startswith("tall:"):
        a = Art(16, 32)
        PLANTS[look[5:]](a, g, colors, name)
        i = a.img()
        return {"top": i.crop((0, 0, 16, 16)), "bottom": i.crop((0, 16, 16, 32)), "all": i.crop((0, 0, 16, 16))}
    if look in PLANTS:
        a = Art(16)
        PLANTS[look](a, g, colors, name)
        return {"all": a.img()}
    r = BLOCKS[look](g, colors)
    return r if isinstance(r, dict) else {"all": r}


# ---------------------------------------------------------------- items
# Digits are tones of the first colour, a-f of the second, A-F of the third, ~ is glass, a space stays a hole.

ITEMS = {
    "ingot": ("...55555555..", "..5444444431.", ".54444444321.", "5555555553221", "4333333333221", "4333333332221", "4322222222221", ".22222222211."),
    "gem": ("..55554443..", ".5554444332.", "555444433322", "544455333221", ".4443533221.", "..44333221..", "...443321...", "....4321....", ".....21....."),
    "shard": ("........55...", ".......5542..", "......55432..", ".....554432..", "....5544321..", "...5544321...", "..55443321...", "..5443321.54.", ".54433214543.", ".443321.5432.", ".43321..4321.", "..321...321..", "...1.....1..."),
    "dust": (".........5....", "...5..........", "......54......", ".....5543..5..", "....554433....", "...55443343...", "..5544343322..", ".554434333221.", "35443333233212", ".32323222121.."),
    "coin": ("...555544...", "..53333334..", ".5344444332.", "534455443232", "534543333232", "534543323232", "434433323232", "434433333232", "433333332321", ".3322223321.", "..33333321..", "...222211..."),
    "button": ("....5555....", "..55444433..", ".5433333322.", ".4344444332.", "543404404321", "543404403321", "543444433321", "433404403321", "433404403221", ".3343333222.", ".3333333221.", "..22222211.."),
    "cloth": ("..5555ee555..", ".54444ed4443.", "544444dd44332", "555555dc43322", "333333dc32322", "222222cb21232", "444444dc43222", "333333dc32322", "222222cb21222", "444444dc43221", ".33333cb3221."),
    "thread": ("..eeeeeeed..", ".edddddddcc.", "..cbbbbbba..", "..54444432..", "..43333321..", "..54444432..", "..43333321..", "..54444432..", "..4333332144", "..54444432.3", ".eedddddcc.3", ".edddddddc4.", "..bbbbbbba.."),
    "feather": ("..........555.", "........55545.", ".......555e44.", "......555e443.", "....5554e4432.", "...5544e44332.", "...554e44332..", "..554e44332...", "..54e444.2....", "..4e44332.....", "..e443.2......", "..d32.........", ".d............", "d............."),
    "bone": ("........554...", "........5444..", "........544455", ".......5544443", "......5543.332", ".....5543..22.", "....5543......", "...5543.......", ".455443.......", "5444432.......", "344433........", ".333432.......", "..2332........", "...22........."),
    "tooth": ("..554..544..", ".5444554443.", "554444444432", "544444444332", "544444443332", "444444433322", ".4444433332.", ".4443333322.", ".444332232..", "..443..232..", "..43...222..", "..43....21..", "..3.....1..."),
    "letter": ("55555555555554", "52444444444423", "54244444444243", "54424444442443", "54442feed24443", "54444eddc44443", "544424dc42 443".replace(" ", "4"), "54424444442443", "54244444444243", "43333333333332"),
    "book": (".15555555554", "214444444443", "2144eeeee443", "2144ddddd443", "214444444443", "214444e44443", "21444edd4443", "2144eddcd443", "21444dcb4443", "214444b44443", "214333333332", "21FFFFFFFEE2", "21EEDEEDEED2", ".1111111111."),
    "key": ("........5554..", ".......544443.", "......544  432", "......54    32", "......54    32", "......544  332", ".....555444332", "....5543.3322.", "...5543.......", "..5543........", ".55443........", "554.43........", "43...3........", "3............."),
    "tag": ("....ee....", "...e  d...", "...e  d...", "..55ed44..", ".554  443.", "5544  4433", "5444444433", "54cccccc43", "5444444433", "54ccccc443", "5444444433", "54ccc44443", "5444444433", "4333333332"),
    "bottle": ("....edc.....", "....dcb.....", "...FEEDD....", "....F~D.....", "....F~D.....", "...F~~~D....", "..F~~~~~D...", ".FF5444433D.", ".F54444333D.", ".F54433333D.", ".F44333332D.", ".E43333322C.", "..D333322C..", "...DCCCCC..."),
    "jar": ("..deeeeedc..", "..cdddddcb..", "...FEEEED...", "..F~~~~~~D..", ".F~F~~~~~~D.", ".F~F~5~~~~D.", ".F~~544~~~D.", ".FF544443~D.", ".F54444433D.", ".F54444332D.", ".E44433322C.", ".D43333221C.", "..DCCCCCCB.."),
    "bell": (".....dd.....", "....d  c....", ".....55.....", "....5443....", "...544433...", "...544433...", "...544433...", "..55444332..", "..54444332..", ".5544443322.", ".5444444332.", "555555544432", "322222222221", ".....cb....."),
    "seed": (".......eee", "....eeeedc", "...ee.edc.", "....d.c...", "....c.....", "...5c43...", "..554433..", ".55444433.", ".54444433.", ".54444332.", ".44443332.", "..433322..", "...3221..."),
    "fruit": ("......bb.ee.", ".....b.eedc.", "..55.b4.cc..", ".5544b4443..", "555444444432", "5f5444444432".replace("f", "5"), "544444444332", "544444443332", "444444433322", ".4444333332.", ".3443333322.", "..33322221.."),
    "root": ("...e..e.....", "....ed.e....", "..e.dc.dd...", "...dcbdc....", "...55443....", "..5444433...", "..54424433..", "..44443332..", "...4422322..", "...34433221.", "....3322.21.", "...43.22..1.", "..43...21...", "..3.....1..."),
    "bread": ("....5555554...", "..555444e443..", ".5544e444e432.", "5544e444e44332", "544e444e443332", "54444ee4333322", "44444433333221", ".333333322221.", "..2222221111.."),
    "bowl": ("......5.......", "....455443....", "..e45e444533d.", ".ed4434e54432c", ".deeeeedddddcb", "..dddddddcccb.", "..cdddddcccbb.", "...cddccccbb..", "....bcccbbb...", ".....bbbaa...."),
    "meat": ("....55554.....", "..55444443....", ".5444444433...", ".5444454433...", "544444543332..", "544445433332..", "444443333322..", ".4443333322...", ".333333222e...", "..222222.eee..", "..........eded", "...........ddc", "...........dc."),
    "egg": ("...5544...", "..554443..", ".55444433.", ".54dd4433.", "554dc44332", "5444444d32", "54444443c2", "54d4443332", "44cc4d3322", "4444433322", ".33333322.", "..222211.."),
    "lamp": ("....444.....", "...4   3....", "...3   2....", "..5554443...", ".544443332..", "..3eeed2....".replace("d2.", "dd2"), "..3effed2...", "..3effee2...", "..3efeed2...", "..3eeddd2...", ".544443332..", ".433333221.."),
    "mask": ("..5555555544..", ".554444444433.", "55444444444332", "54422444422432", "54000444000332", "54000444000332", "54444454444332", "44444453443332", "44e44433433e32", ".440444433032.", ".440000000332.", "..4400003322..", "...44333322...", ".....3222....."),
    "map": ("55555.....5555", "54444444445444", "54c44333335444", "544c4333334444", "5444cc3334D4D4", "544443cc3c4D44", "54bb43333cD4D4", "54bbb333334444", "544b4333334443", "54444333334443", "33333333333333", ".....22222...."),
    "ticket": ("55555555255554", "5ddddd442444 3".replace(" ", "4"), "54444444244443", ".5dddd4424d42.", ".444444424d42.", "5dddddd4244443", "54444444244 43".replace(" ", "4"), "5444dd44244443", "43333333233332"),
    "stone": ("....55544...", "..554444433.", ".55444444332", "554444d44332", "54444dcd4332", "5444d444c322", "4444cd4dc322", "444444443322", ".3333333221.", "..22222211.."),
    "ring": (".....ef.....", "....eddc....", "....ddcb....", "...55cb44...", "..54    43..", ".54      32.", ".4        2.", ".4        2.", ".43      32.", "..33    22..", "...332222..."),
    "charm": ("....cddc....", "..dc    cc..", ".d        c.", ".d        c.", "..d      c..", "...d    c...", "....d55c....", "....5443....", "...544443...", "..54455433..", "..44454332..", "...443332...", "....3322...."),
    "hook": ("....55....", "...5  3...", "...4  3...", "....43....", "....43....", "....53....", "....43....", "5...43....", "54..43....", "443.43....", "4...33....", "43..32....", ".433322...", "..3222...."),
    "whistle": ("...........dc.", "..........d  c", "..555555554d.c", ".5444444444443", "54444000444433", "54433344333332", "5434443.......", "5434343.......", "4344432.......", ".433322.......", "..2222........"),
    "flask": (".....edc....", ".....dcb....", "....d554....", "...d.543....", "..d.55443...", "..d5444433..", "..55444443..", "..54444433c.", "..54444332c.", "..54443332c.", "..4443332c..", "...33332c...", "....222....."),
    "boots": (".5543..5543...", ".edcc..edcc...", ".5443..5443...", ".5443..5443...", ".5443..5443...", ".54433.54433..", ".5444335444433", ".5444445444443", ".4433334443332", ".aaaaa.aaaaaaa"),
    "pin": ("...5554...", "..555443..", ".55444433.", ".54444433.", ".44444332.", "..443322..", "...3322...", "....fe....", "....ed....", "....ed....", "....dc....", "....d.....", "....c....."),
    "seal": ("...55.544...", "..54444443..", ".5444444433.", "54433333432.", "543444444232", "54342424 232".replace(" ", "4"), "443422224232", ".43444442322", ".4432222332.", ".333333322..", "..ed33dcc...", "..ed..dcb...", "..dc..dcb...", "..d....c...."),
    "cup": (".5555555554.", "5edddddddcc3", "54444444443 ".replace(" ", "2"), ".5454444332.", ".5454444332.", ".4444443322.", "..44443322..", "...443322...", ".....42.....", ".....42.....", "....5432....", "...554432...", "...333221..."),
    "heart": (".5554..5443.", "555444544433", "555444444432", "554444444432", "544444444332", "544444443332", ".4444443332.", "..44443332..", "...443332...", "....4332....", ".....32....."),
    "leaf": (".........555", ".......55543", ".....5555c43", "...5555ec432", "..55554c4432", "..555ec44332", ".5554c4ec32.", ".54ec44c332.", ".55c44c3332.", ".5c4ec3322..", ".c444c322...", "c.44332.....", "b..........."),
    "flower": ("....554.....", "...55443....", ".55.543.443.", "5554fe544433", "5544eed44332", ".54.edd4332.", "..554443....", ".5544.4433..", ".5443E4332..", "..43.D.32...", "....ED.DE...", ".....DEE....", ".....D......"),
    "glider": ("....555544....", "..5555444433..", ".55544FF44333.", "5554FFFFFF3332", "554e443344e332", "54.e......e.32", "4...e....e...2", "....e....e....", ".....e..e.....", ".....dddd.....", ".....c..c....."),
    "tool": (".....555......", "...5544443....", "..554444443...", ".55444433443..", ".544433.33443.", "..44eed..3332.", "...eeddc..22..", "..eedc.d......", ".eedc.........", "eedc..........", "edc...........", ".c............"),
}
DEFAULT2 = {"cloth": ("#c9a24a",), "thread": ("#9a6b3f",), "feather": ("#f3ead2",), "letter": ("#b3392f",), "book": ("#d9b45a", "#efe3c4"), "tag": ("#8a5a3a",), "bottle": ("#a0713f", "#bfe0e6"), "jar": ("#a0713f", "#bfe0e6"),
            "bell": ("#7a5232",), "seed": ("#7fae4e",), "fruit": ("#6fa045",), "root": ("#7fae4e",), "bread": ("#f3dfae",), "bowl": ("#8a5a34",), "meat": ("#efe6cf",), "lamp": ("#ffc860",), "mask": ("#d06a6a",), "map": ("#6c8bb0", "#c8402f"),
            "ticket": ("#a8483a",), "stone": (-.55,), "ring": ("#5ab4d8",), "charm": ("#3f6fb8",), "whistle": ("#3f6fb8",), "flask": ("#7a5232",), "pin": ("#c9d2da",), "seal": ("#d9b45a",), "cup": ("#a8364a",), "leaf": (.35,), "flower": ("#f3cf62", "#5c8a45"),
            "tool": ("#8a5a34",), "boots": (-.3,), "egg": (-.3,), "compass": ("#f3e8cc", "#d0402f"), "horn": ("#d9b45a",)}


def sprite(rows, c, size=16):
    a = Art(size)
    R = [ramp(x) for x in c] + [ramp(c[-1])] * 3
    w, hole = max(map(len, rows)), np.zeros((size, size), bool)
    ox, oy = (size - w) // 2, (size - len(rows)) // 2
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            y, x = oy + j, ox + i
            if ch == " ": hole[y, x] = True
            elif ch == "~": a.rgb[y, x], a.a[y, x] = R[2][5], 120
            elif ch != ".":
                k = 0 if ch.isdigit() else 1 if ch.islower() else 2
                a.rgb[y, x], a.a[y, x] = R[k][int(ch) if k == 0 else "abcdef".index(ch.lower())], 255
    return a.outline(hole)


def gear(a, x, y, r, R, teeth=8, t=3, turn=0.0):
    ang = np.arctan2(a.Y - y, a.X - x)
    m = a.dist(x, y) <= r - .9 + (np.cos(ang * teeth + turn) > .1) * 1.5
    a.fill(m, R, t)
    return m


def cord(a, x, y, r, R, w=1.5, knot=1.0):
    """The knotted cord, sign of the Keepers: a twisted loop, a knot at the foot, two loose ends."""
    for q, (dx, dy) in enumerate(((-.55, .75), (.6, .62))):
        m, t, _ = a.stroke(bez((x, y + r), (x + dx * r * .9, y + r * 1.05), (x + dx * r * 1.25, y + r * (1 + dy))), w * .75)
        a.fill(m, R, 3 - q)
    ang = np.linspace(.5 * math.pi, 2.5 * math.pi, 200)
    m, t, c = a.stroke(np.c_[x + r * np.cos(ang), y + r * np.sin(ang)], w)
    twist = np.floor((t * 2 * math.pi * r * .55 + c * .35 / w)) % 2
    a.fill(m, R, 2.4 + twist * 1.3)
    k = w * 1.45 * knot
    a.fill(a.disc(x, y + r, k), R, 3)
    m, t, _ = a.stroke(bez((x - k, y + r + k * .5), (x, y + r - k * .9), (x + k, y + r + k * .3)), w * .45)
    a.put(m, R, 5 if w < 3 else 4.4)


def fish_art(kind, mark=''):
    """A fish from the side, looking left. kind: how it is built. mark: what is drawn on it with the third colour."""
    w, h = 15, 13; g = [['.'] * w for _ in range(h)]
    long, tall = dict(slim=(11, 4), fish=(10, 6), round=(9, 9), flat=(11, 7), stout=(10, 8), ray=(11, 11), eel=(14, 3), crab=(9, 6), two=(10, 6))[kind]
    mid = 6
    def put(x, y, c):
        if 0 <= x < w and 0 <= y < h: g[y][x] = c
    if kind == 'eel':
        for x in range(w):
            y = 6 + 3.2 * math.sin(x / 2.1); t = 1.6 if x < 11 else 1.1 if x < 13 else .6
            for d in (-1, 0, 1):
                if abs(d) <= t: put(x, round(y + d), '542'[d + 1] if d < 1 else 'c')
            if mark == 'stripes' and x % 3 == 1: put(x, round(y), 'E')
            if mark == 'dots' and x % 4 == 2: put(x, round(y), 'F')
        y = round(6 + 3.2 * math.sin(0)); put(0, y, '5'); put(1, y - 1, 'F' if mark == 'lamp' else '0')
        if mark == 'lamp': put(14, round(6 + 3.2 * math.sin(14 / 2.1)), 'F'); put(13, round(6 + 3.2 * math.sin(13 / 2.1)) - 1, 'F')
        return [''.join(r) for r in g]
    if kind == 'ray':
        for y in range(h):
            for x in range(w):
                d = abs(x - 6) / 6.2 + abs(y - 5) / 5.4
                if d <= 1: put(x, y, '5' if d > .86 and y < 5 else '4' if y < 4 else '3' if y < 7 else '2')
        for i in range(5): put(8 + i, 8 + i, 'd' if i < 4 else 'e')
        put(4, 3, 'F'); put(7, 2, 'F')
    else:
        cx = long / 2
        for y in range(h):
            for x in range(w):
                nx, ny = (x + .5 - cx) / (long / 2), (y + .5 - mid - .5) / (tall / 2)
                if nx * nx + abs(ny) ** 1.8 <= 1: put(x, y, 'e' if ny > .45 else '5' if ny < -.6 else '4' if ny < -.1 else '3')
        x0 = long - 1
        for i in range(4):
            for y in range(-i, i + 1): put(x0 + i, mid + y, 'd' if abs(y) == i else 'c')
        for i in range(max(2, long // 3)): put(long // 3 + i, mid - tall // 2 - (i % 2 == 0), 'd'); put(long // 3 + i, mid - tall // 2, 'c')
        put(long // 2, mid + tall // 2 + 1, 'c'); put(long // 2 + 1, mid + tall // 2 + 1, 'd')
        put(2, mid - 1, 'F'); put(2, mid, '0'); put(3, mid + 1, '2'); put(4, mid, '2'); put(4, mid - 1, '2')
        if kind == 'two':
            for y in range(h):
                for x in range(w):
                    if (x - 2.5) ** 2 / 7 + (y - 10) ** 2 / 4.6 <= 1 and g[y][x] == '.': put(x, y, '4' if y < 10 else 'e')
            put(1, 10, 'F'); put(1, 11, '0')
        if kind == 'crab':
            g = [['.'] * w for _ in range(h)]
            for y in range(h):
                for x in range(w):
                    if ((x - 7) / 5.4) ** 2 + ((y - 6.5) / 3.6) ** 2 <= 1: put(x, y, '5' if y < 5 else '4' if y < 7 else '2')
            for s in (-1, 1):
                for i in range(3): put(7 + s * (4 + i), 10 + i % 2, 'd')
                for a, b in ((6, 3), (7, 2), (6, 1), (7, 4)): put(7 + s * a, b, 'e')
                put(7 + s * 2, 2, 'F'); put(7 + s * 2, 3, 'c')
    body = [(x, y) for y in range(h) for x in range(w) if g[y][x] in '345']
    for x, y in body:
        if mark == 'stripes' and x % 3 == 2 and x > 3: g[y][x] = 'D'
        if mark == 'dots' and (x * 2 + y * 3) % 7 == 0 and x > 3: g[y][x] = 'E'
        if mark == 'scales' and (x + y) % 2 == 0 and x > 3: g[y][x] = '2'
        if mark == 'band' and x in (6, 7): g[y][x] = 'E'
        if mark == 'letters' and y % 2 == 0 and x > 4 and (x * y) % 5: g[y][x] = 'B'
        if mark == 'clock' and (x - 5.5) ** 2 + (y - 6) ** 2 < 7: g[y][x] = 'F'
        if mark == 'seal' and (x - 7) ** 2 + (y - 6) ** 2 < 4: g[y][x] = 'E' if (x + y) % 3 else 'C'
    if mark == 'clock':
        for q in ((5, 6), (5, 5), (6, 6), (7, 6)): put(*q, 'A')
    if mark == 'halo':
        for x in range(1, 6): put(x, 1, 'F')
        put(0, 2, 'E'); put(6, 2, 'E')
    if mark == 'crown':
        for x in range(1, 6): put(x, 3, 'E')
        for x in (1, 3, 5): put(x, 2, 'F')
    if mark == 'lamp':
        for q in ((1, 2), (2, 1), (0, 3)): put(*q, 'E')
        put(0, 4, 'F'); put(1, 4, 'F')
    return [''.join(r) for r in g]


for k in "rope_eel=eel stripes,early_herring=slim,tack_pike=slim stripes,wick_eel=eel lamp,boiler_carp=stout stripes,road_eel=eel stripes,pillow_puffer=round dots,rib_fish=fish stripes,ballast_cod=stout,kite_herring=slim stripes,trench_eel=eel,harp_ray=ray,tape_eel=eel,sealing_perch=fish seal".split(","):
    n, k = k.split("=")
    ITEMS["fish_" + n] = fish_art(*k.split())


# --- the things of the plan: i_<shape>(a, A, B, C), A B C are the ramps of the three colours

def bx(a, x0, y0, x1, y1): return (a.X >= x0) & (a.X <= x1) & (a.Y >= y0) & (a.Y <= y1)
def bar(a, p, q, w, w1=None): return a.stroke([p, q], w, w1)[0]
def ell(a, x, y, rx, ry): return ((a.X - x) / rx) ** 2 + ((a.Y - y) / ry) ** 2 <= 1
def ringm(a, x, y, r, w): d = a.dist(x, y); return (d <= r) & (d > r - w)
def soft(name): return noise(rng(name), 2, 2)
def heart(a, x=7.5, y=5): return a.disc(x - 2.8, y, 3.5) | a.disc(x + 2.8, y, 3.5) | a.poly([(x - 6, y + 1.2), (x + 6, y + 1.2), (x + .4, y + 8.6), (x - .4, y + 8.6)])
def shine(a, x, y, R, n=2):
    for i in range(n): a.dot(x + i, y - i, R, 5)
def spark(a, x, y, R):
    a.dot(x, y, R, 5, True)
    for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)): a.dot(x + i, y + j, R, 4, True)
def flame(a, x, y, h, B, C):
    """A flame that stands on (x, y), h high."""
    m = a.poly([(x - h * .34, y - h * .25), (x - h * .22, y - h * .6), (x - h * .08, y - h * .5), (x + h * .12, y - h - .5), (x + h * .36, y - h * .42), (x + h * .3, y - h * .1), (x + h * .1, y + .6), (x - h * .15, y + .6)])
    a.fill(m, B, 3)
    a.put(m & ell(a, x + .1, y - h * .2, max(h * .2, .8), max(h * .3, 1)), C, 5)


def lined(a):
    """The outline now, so that sparks drawn later get none."""
    a.outline()
    a.bare |= a.a > 0


EMBLEMS = {
    "sun": ("#..#..#", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "#..#..#"),
    "wheel": ("..###..", ".#.#.#.", "#..#..#", "#######", "#..#..#", ".#.#.#.", "..###.."),
    "dream": ("..##...", ".##..#.", "##..###", "##...#.", "##.....", ".##..#.", "..####."),
    "bone": (".#####.", "#######", "#..#..#", "#######", ".##.##.", ".#####.", ".#.#.#."),
    "moon": ("..###..", ".###...", "###....", "###....", "###....", ".###..#", "..####."),
    "war": ("#.....#", ".#...#.", "..#.#..", "...#...", "#.#.#.#", ".#...#.", "#.#.#.#"),
    "sky": ("#.....#", "##...##", "###.###", "#######", ".#####.", "..###..", "...#..."),
    "crown": (".......", "#..#..#", "#..#..#", "##.#.##", "#######", "#######", "......."),
    "clock": ("..###..", ".#...#.", "#..#..#", "#..##.#", "#.....#", ".#...#.", "..###.."),
    "gear": (".#.#.#.", "#######", ".##.##.", "##...##", ".##.##.", "#######", ".#.#.#."),
    "leaf": ("....###", "..#####", ".###.##", ".##.##.", "###.##.", ".###...", "#......"),
    "book": (".......", "###.###", "#..#..#", "#..#..#", "#..#..#", "###.###", "...#..."),
    "bell": ("...#...", "..###..", "..###..", ".#####.", ".#####.", "#######", "...#..."),
    "frame": ("#######", "#.....#", "#.#...#", "#...#.#", "#..####", "#.#####", "#######"),
    "vault": ("#######", "#.....#", "#.###.#", "#.#.#.#", "#.###.#", "#.....#", "#######"),
    "cloud": (".......", "..##...", ".####..", ".#####.", "#######", "#######", "......."),
    "path": ("...#...", "..#.#..", "..#.#..", ".#...#.", ".#.#.#.", "#..#..#", "#..#..#"),
    "star": ("...#...", "...#...", "..###..", "#######", "..###..", "...#...", "...#..."),
    "hammer": (".#####.", ".#####.", ".#####.", "...#...", "...#...", "...#...", "...#..."),
}


def emblem7(a, x, y, name, R, t=4):
    """One sign, 7 by 7, with its top left corner on (x, y)."""
    for j, row in enumerate(EMBLEMS[name]):
        for i, ch in enumerate(row):
            if ch == "#": a.dot(x + i, y + j, R, t + (i + j < 5) - (i + j > 8))


def keyed(name):
    def f(a, A, B, C):
        m = bar(a, (8, 7.5), (2.5, 13), .8)
        a.fill(m, A, 3)
        for x, y in ((4, 14), (5, 14), (2, 12), (1, 11), (6, 12), (7, 12)): a.dot(x, y, A, 3 - (x > 4))
        a.fill(a.disc(10, 5, 4.9), A, 3)
        a.put(a.disc(10, 5, 3.9), C, 1)
        emblem7(a, 7, 2, name, B)
    return f


def sealed(name):
    def f(a, A, B, C):
        d = a.dist(7.5, 7.5)
        ang = np.arctan2(a.Y - 7.5, a.X - 7.5)
        a.fill(d <= 6.7 + (np.cos(ang * 8) > .3) * .7, A, 3)
        a.put((d <= 5.4), C, 1.4 + (a.X + a.Y > 18))
        emblem7(a, 4, 4, name, B)
    return f


def marked(name):
    def f(a, A, B, C):
        a.fill(a.disc(7.5, 7.5, 6.4), A, 3)
        a.put(ringm(a, 7.5, 7.5, 5.4, 1), A, np.where(a.X + a.Y < 15, 2, 4))
        emblem7(a, 4, 4, name, B, 3)
    return f


def pips(a, A, C, n, of):
    a.put(bx(a, 0, 11, 15, 15), A, 0, True)
    w = 2 if of == 5 else 4
    for i in range(of):
        m = bx(a, 1 + i * (w + 1), 12, w + i * (w + 1), 14)
        a.put(m, C if i < n else A, np.where(a.Y == 12, 5, np.where(a.Y == 14, 3, 4)) if i < n else 1, True)


def weapon_up(n):
    def f(a, A, B, C):
        m, t, s = a.stroke([(5.5, 6.5), (12.6, .4)], 1.5, .8)
        a.put(m, A, np.where(s < -.3, 5, np.where(s > .6, 2, 3)))
        a.fill(bar(a, (3.4, 4.8), (7.4, 8.8), .8), B, 3)
        a.fill(bar(a, (4.4, 7.6), (2.4, 9.4), .7), B, 2)
        if n > 2: a.dot(5.4, 6.8, C, 5)
        if n > 3: a.line((7, 5), (11, 2), C, 4, False)
        pips(a, A, C, n, 5)
        lined(a)
        if n == 5: spark(a, 2, 2, C), spark(a, 13, 7, C)
    return f


def armor_up(n):
    def f(a, A, B, C):
        m = a.poly([(2.5, .5), (5.5, .5), (6.5, 2), (9, 2), (10, .5), (13, .5), (14, 3.6), (11.6, 5), (11.6, 9.6), (3.6, 9.6), (3.6, 5), (1.5, 3.6)])
        a.fill(m, A, 3)
        a.put(m & (a.Y == 7), B, 3), a.put(m & (abs(a.X - 7.5) < 1) & (a.Y > 2), B, np.where(a.X < 8, 4, 2))
        if n > 2: a.put(m & (a.Y < 3) & (abs(a.X - 7.5) > 3), B, 4)
        if n > 3: a.put(abs(a.X - 7.5) + abs(a.Y - 4.5) < 2, C, 4 + (a.X < 8))
        pips(a, A, C, n, 5)
        lined(a)
        if n == 5: spark(a, 1, 8, C), spark(a, 14, 8, C)
    return f


def tools_up(n):
    def f(a, A, B, C):
        a.fill(bar(a, (7.5, 2), (7.5, 9.4), .9), B, 3)
        m, t, s = a.stroke(bez((1.4, 5.4), (7.5, -2.4), (13.6, 5.4)), 1.25)
        a.fill(m, A, 3)
        if n > 1: a.put(m & (abs(t - .5) < .1), C, 4)
        if n > 2: a.put(m & ((t < .16) | (t > .84)), C, 4)
        pips(a, A, C, n, 3)
        lined(a)
        if n == 3: spark(a, 2, 8, C), spark(a, 13, 8, C)
    return f


def prism(a, x, y0, y1, w, lean, R):
    m = a.poly([(x + lean, y0), (x + lean * .7 + w, y0 + w), (x + w * .8, y1), (x - w * .8, y1), (x + lean * .7 - w, y0 + w)])
    mid = x + lean * (y1 - a.Y) / max(y1 - y0, 1)
    a.put(m, R, np.where(a.X < mid - w * .3, 4.4, np.where(a.X < mid + w * .3, 3.2, 2)) + (a.Y < y0 + w * .9) * .8)


def i_crystals(a, A, B, C):
    prism(a, 4.5, 5, 13, 1.9, -2, A), prism(a, 11, 4, 13, 1.9, 2, A), prism(a, 7.6, 1, 13, 2.5, 0, A)
    a.fill(ell(a, 7.5, 13, 6, 1.8), B, 2)


def i_rough(a, A, B, C):
    a.fill(a.poly([(1.5, 8), (3, 12.5), (7, 14.5), (12, 13.5), (14.5, 9), (12, 6), (3, 5.5)]), B, 2.4)
    m = a.poly([(3.6, 9), (4.6, 3.4), (8.6, 1), (12.4, 4), (12.4, 9), (8, 12)])
    a.fill(m, A, np.where(a.Y < 5 - (a.X - 8) * .2, 4.6, np.where(a.X < 7, 4, np.where(a.X + a.Y * .4 < 13, 3, 2))))
    a.dot(6, 5, C, 5), a.dot(7, 4, C, 5), a.dot(10, 8, A, 4)


def i_raw(a, A, B, C):
    m = a.disc(5, 6, 3.6) | a.disc(10, 5, 3.4) | a.disc(7.5, 10, 4) | a.disc(12, 10, 2.6) | a.disc(3.4, 10.4, 2.2)
    n = soft("raw")
    a.fill(m, A, 2.3 + (n > .35) + (n > .7) + (a.X + a.Y < 12) * .5)
    a.put(m & (n < .2), B, 2), a.put(m & (n > .84), C, 4)


def i_gears(a, A, B, C):
    for x, y, r, R in ((10.6, 10.6, 5, B), (5.4, 5.2, 5.8, A)):
        gear(a, x, y, r, R, 7)
        d = a.dist(x, y)
        a.put((d > 1.6) & (d < 2.6), R, np.where(a.X + a.Y < x + y, 1.6, 4))
        a.put(d <= 1.3, A, 0)


def i_cog(a, A, B, C):
    m = gear(a, 7.5, 7.5, 7.3, A, 6)
    d = a.dist(7.5, 7.5)
    a.cut((d < 4.4) & (d > 2.4) & (abs(a.X - 7.5) > 1) & (abs(a.Y - 7.5) > 1)), a.fill(d <= 2, B, 3)


def i_keys(a, A, B, C):
    for x, y, R in ((3.4, 13.6, B), (8, 14, A), (12.4, 11.6, C)):
        a.fill(bar(a, (6, 5), (x, y), .7), R, 3)
        a.dot(x + 1, y - .6, R, 2), a.dot(x + 1.2, y - 2.4, R, 2)
    a.fill(ringm(a, 6, 4.4, 3.9, 1.5), A, 4)


def i_root_heart(a, A, B, C):
    m = heart(a)
    a.fill(m, A, 3), a.put(m & (a.dist(7, 6.4) < 2.6), C, 3 + (a.dist(6.6, 6) < 1.3) * 2)
    for p in (((7, 13), (2, 9), (4, 2)), ((8, 13), (12.5, 9), (11, 2)), ((7.5, 12), (9, 7), (6.5, 1))):
        q, t, _ = a.stroke(bez(*p), .75, .4)
        a.put(q, B, 3 - (a.X > 9))


def i_rubble(a, A, B, C):
    n = soft("rubble")
    for x, y, r, s in ((10, 5, 3.9, 3.4), (4.6, 8, 3.7, 3.2), (9.6, 11.4, 4.4, 3)): a.fill(ell(a, x, y, r, s), A, 2.6 + (n > .55))
    a.line((8, 3), (10, 6), B, 1, False), a.line((3, 7), (5, 9), B, 1, False), a.line((10, 10), (12, 12), B, 1, False)


def i_worldmap(a, A, B, C):
    m = bx(a, 2, 2, 13, 13)
    a.put(m, A, 4)
    n = noise(rng("map", *B[3]), 4, 4)
    land = m & (a.X < 13) & (n + (7.5 - a.X) * .04 > .5)
    a.put(land, B, 3 + (n > .75)), a.put((a.X == 13) & m, A, 2)
    for x, y in ((3, 11), (5, 10), (6, 8), (8, 7), (9, 5)): a.dot(x, y, A, 0)
    for x, y in ((10, 3), (12, 3), (11, 4), (10, 5), (12, 5)): a.dot(x, y, C, 3)
    for y in (1, 13): a.fill(bx(a, 1, y, 14, y + 1), A, 3.4), a.put(bx(a, 1, y, 1, y + 1) | bx(a, 14, y, 14, y + 1), B, 2)


def pile(a): return a.poly([(1, 13.5), (3, 10), (5, 8.6), (7, 5), (8.6, 5), (10.6, 8.6), (12.6, 10), (14.6, 13.5)])
def i_mixdust(a, A, B, C):
    m, n = pile(a), rng("mix").random((16, 16))
    a.fill(m, A, 2.6 + n * 1.4), a.put(m & (n < .3), B, 3 + n * 4), a.put(m & (n > .86), C, 4)
    for x, y, R in ((3, 6, A), (12, 5, B), (9, 3, A)): a.dot(x, y, R, 4)


def i_crushed(a, A, B, C):
    for x, y, r in ((7.6, 5, 2.3), (4.6, 8.4, 2.5), (10.4, 8.4, 2.6), (3, 12, 2.2), (7.6, 12, 2.6), (12, 12, 2.3)):
        a.fill(a.poly([(x - r, y), (x - r * .4, y - r), (x + r * .7, y - r * .8), (x + r, y + r * .4), (x + r * .1, y + r), (x - r * .8, y + r * .7)]), A if int(x * 7) % 3 else B, 3)


def i_nuggets(a, A, B, C):
    for x, y, r in ((9.6, 4.4, 3), (4.8, 9, 3.4), (11, 11, 3.2)):
        a.fill(ell(a, x, y, r, r * .82), A, 3), a.dot(x - 1, y - 1, A, 5), a.dot(x, y - 1, C, 5)


def i_rope(a, A, B, C):
    d, ang = a.dist(7.5, 7), np.arctan2(a.Y - 7, a.X - 7.5)
    m = (d <= 6.4) & (d > 2.2)
    ring = np.floor(d / 1.45)
    a.put(m, A, 3 + ((np.floor(ang * 3.4 + d * 1.1)) % 2) * 1.2 - (ring % 2 == 0) * .7 - (a.X + a.Y > 18) * .8)
    a.fill(bar(a, (10, 12), (13.6, 14), .9), A, 3), a.fill(bx(a, 6, 9, 9, 14), B, 3)


def i_twine(a, A, B, C):
    m = ell(a, 4.6, 7.5, 3.4, 6.4) | ell(a, 10.4, 7.5, 3.4, 6.4)
    a.fill(m, A, 3 + ((a.X + np.floor(a.Y / 3)) % 2) * 1 - .4), a.cut(ell(a, 4.6, 7.5, .8, 2.6) | ell(a, 10.4, 7.5, .8, 2.6))
    a.fill(bx(a, 5, 6, 10, 9), B, 3)


def i_ropes(a, A, B, C):
    for x, d in ((4.5, 1), (10.5, -1)):
        m, t, s = a.stroke(bez((x, 1.5), (x + 4 * d, 6), (x, 11), 60), 1.25)
        a.fill(m, A, 2.6 + (np.floor(t * 11) % 2) * 1.4)
        a.fill(ringm(a, x, 12.6, 2.3, 1.2), B, 3), a.fill(bx(a, x - 1.5, 1, x + 1.5, 2), B, 3)


def i_hide(a, A, B, C):
    m = a.poly([(4.6, 1), (10.6, 1), (11, 3), (14.4, 2.4), (14.6, 5), (12.4, 6.4), (12.4, 9.6), (14.6, 11.6), (13, 14.4), (10, 12.6), (7.5, 14.6), (5, 12.6), (2, 14.4), (.6, 11.6), (2.8, 9.6), (2.8, 6.4), (.6, 5), (.8, 2.4), (4.2, 3)])
    a.fill(m, A, 3 - (soft("hide") > .7)), a.put(ell(a, 7.5, 7.4, 3, 4), B, 3 + (a.X + a.Y < 14))
    shine(a, 5, 5, C)


def i_strip(a, A, B, C):
    m, t, s = a.stroke(np.vstack([bez((3, 2), (15, 2.5), (8, 7.5), 40), bez((8, 7.5), (1, 12), (12.4, 13), 40)]), 1.9, 1.5)
    a.fill(m, A, 3 + (s < -.6)), a.put(m & (np.floor(t * 13) % 3 == 0) & (abs(s) < 1), B, 2), a.put(m & (abs(s) < .5) & (np.floor(t * 13) % 3 == 1), C, 4)


def sword(a, A, B, C, p=(12.8, 1.8), w=1.5):
    m, t, s = a.stroke([(5, 10), p], w, w * .6)
    a.put(m, A, np.where(s < -.3, 5, np.where(s > .5, 2, 3)))
    a.fill(bar(a, (2.8, 8.2), (7, 12.4), .9), B, 3), a.fill(bar(a, (3.6, 11.4), (2, 13), .8), C, 2), a.fill(a.disc(1.8, 13.4, 1.1), B, 4)
def i_sword(a, A, B, C): sword(a, A, B, C)
def i_brokensword(a, A, B, C):
    sword(a, A, B, C, (9.4, 5.4)), a.cut(a.disc(10, 6.4, 1.1))
    a.fill(a.poly([(11, 3.8), (13.6, .8), (14.4, 1), (13.6, 4), (11.8, 5.6)]), A, 3), a.dot(6, 9, B, 2), a.dot(8, 6, C, 2)
def i_iceblade(a, A, B, C):
    a.fill(a.poly([(5, 6), (9, 1.4), (14.4, 1), (14.4, 6), (9.4, 11)]), C, 3), sword(a, A, B, B)
    a.dot(13, 5, C, 5), a.dot(10, 8, C, 5), a.dot(7, 5, C, 5), a.dot(4, 6, C, 4), a.dot(8, 11, C, 4)
def i_weldedblade(a, A, B, C):
    m, t, s = a.stroke([(2.6, 12.6), (12.8, 1.8)], 1.9, 1.1)
    a.put(m, A, np.where(s < -.5, 5, np.where(s > .7, 2, 3)))
    for u in (.3, .62): a.put(m & (abs(t - u) < .06), C, 4)
    a.fill(bar(a, (1.6, 13.6), (3, 12.2), .7), B, 2)
def i_hookblade(a, A, B, C):
    m, t, s = a.stroke(bez((3, 13), (5, 6), (13, 2)), 1.7, .7)
    a.put(m, A, np.where(s < -.4, 5, np.where(s > .6, 2, 3)))
    a.fill(a.poly([(11, 3), (13.6, 2), (12.4, 8), (10.6, 5)]), A, 2), a.fill(ringm(a, 2.8, 12.8, 2, 1.2), B, 3)
def i_knife(a, A, B, C):
    m = a.poly([(6, 7.6), (12, 1.4), (14.2, 1), (13.8, 5), (9.4, 10.6)])
    a.fill(m, A, 3 + (a.X + a.Y < 13) * 1.2), a.put(m & (soft("knife") > .72), C, 3)
    a.fill(bar(a, (6.6, 9.4), (2.4, 13.2), 1.4), B, 3), a.dot(5, 11, A, 4), a.dot(3, 13, A, 4)


def i_purse(a, A, B, C):
    a.fill(a.poly([(4, 1.4), (7.5, 2.6), (11, 1.4), (10, 5), (5, 5)]), A, 3), a.fill(ell(a, 7.5, 9.6, 6.2, 4.9), A, 3)
    a.fill(bx(a, 4, 5, 11, 5), B, 4), a.fill(bar(a, (10, 5), (12.6, 8), .6), B, 3)
    a.fill(a.disc(7.5, 10, 2.7), C, 3), a.put((abs(a.X - 7.5) < 1) & (abs(a.Y - 10) < 1.6), C, 5)
def i_amulet(a, A, B, C):
    m, t, _ = a.stroke(bez((2, 1), (3, 8), (7.5, 8)), .6); n, u, _ = a.stroke(bez((13, 1), (12, 8), (7.5, 8)), .6)
    a.put(m, B, 3 + np.floor(t * 9) % 2), a.put(n, B, 2 + np.floor(u * 9) % 2)
    a.fill(a.disc(7.5, 10, 4), A, 3), a.put(ringm(a, 7.5, 10, 3, .9), A, 2), a.fill(a.disc(7.5, 10, 1.9), C, 4)
def i_coins(a, A, B, C):
    for x, y, R in ((5, 11, A), (10.4, 11.4, B), (8, 6, A)):
        a.fill(ell(a, x, y + 1.2, 3.9, 2.6), R, 2), a.fill(ell(a, x, y, 3.9, 2.6), R, 3), a.put(ell(a, x, y, 1.6, 1), R, 5)
def stone_sign(a, A): a.fill(ell(a, 7.5, 7.8, 6.2, 6.6), A, 3 - (soft("rune") > .72))
def i_rune(a, A, B, C):
    stone_sign(a, A)
    q = np.linspace(0, 3.7 * math.pi, 90)
    m, _, _ = a.stroke(np.c_[7.5 + (.4 + q * .36) * np.cos(q), 7.8 + (.4 + q * .36) * np.sin(q)], .62)
    a.put(m, B, 4 + (a.X + a.Y < 14))
def i_rune_star(a, A, B, C):
    stone_sign(a, A)
    dx, dy = abs(a.X - 7.5), abs(a.Y - 7.8)
    a.put((dx * 2.6 + dy < 5.4) | (dx + dy * 2.6 < 5.4), B, 3 + (dx + dy < 2) * 2), a.put(a.dist(7.5, 7.8) < 1.1, C, 5)
def i_windstone(a, A, B, C):
    stone_sign(a, A)
    for p in (((3, 6), (9, 7), (10, 4.6)), ((2.6, 8.6), (9, 9), (12, 7)), ((4, 11), (8, 11.6), (10, 10))): a.put(a.stroke(bez(*p), .6)[0], B, 4)
def i_waylamp(a, A, B, C):
    a.fill(bx(a, 3, 13, 12, 14), A, 2), a.fill(bx(a, 5, 11, 10, 12), A, 3), a.fill(bx(a, 7, 8, 8, 10), A, 3)
    a.fill(a.poly([(2.6, 3.6), (7.5, -.4), (12.4, 3.6)]), B, 3), a.fill(bx(a, 4, 4, 11, 8), B, 2), a.put(bx(a, 5, 4, 10, 7), C, 3 + (a.dist(7.5, 5.6) < 2) * 2)
def i_backpack(a, A, B, C):
    a.fill(ringm(a, 7.5, 2.6, 2.4, 1.1), A, 2), a.fill(bx(a, 1, 8, 3, 13) | bx(a, 12, 8, 14, 13), A, 2), a.fill(bx(a, 3, 3, 12, 14) | bx(a, 4, 2, 11, 3), A, 3)
    a.put(bx(a, 3, 7, 12, 7), A, 1), a.fill(bx(a, 5, 9, 10, 13), A, 3.6), a.fill(bx(a, 3, 5, 12, 6), B, 3.4)
    for x in (5, 10): a.fill(bx(a, x, 4, x, 8), B, 4)
    a.put(bx(a, 7, 10, 8, 11), C, 4)
def i_chest(a, A, B, C):
    a.fill(bx(a, 1, 3, 14, 7) & ~(bx(a, 1, 3, 1, 3) | bx(a, 14, 3, 14, 3)), A, 3.4), a.fill(bx(a, 1, 8, 14, 13), A, 3), a.put(bx(a, 1, 8, 14, 8), A, 0)
    for x in (1, 13): a.fill(bx(a, x, 3, x + 1, 13), B, 3)
    a.put(bx(a, 1, 13, 14, 13), B, 2), a.fill(bx(a, 6, 6, 9, 10), C, 3.4), a.put(bx(a, 7, 8, 8, 9), C, 0)


def i_watering_can(a, A, B, C):
    a.fill(ringm(a, 11, 7.6, 4, 1.2) & (a.X > 9.6), B, 3), a.fill(bar(a, (5.6, 10.6), (2, 5), .8), A, 3), a.fill(bar(a, (.6, 5.4), (3.6, 3.4), .9), B, 4)
    a.fill(bx(a, 5, 6, 11, 14), A, 3), a.put(bx(a, 5, 8, 11, 8) | bx(a, 5, 13, 11, 13), B, 3), a.fill(ell(a, 8, 6, 3.6, 1.2), C, 3)
def i_sprinkler(a, A, B, C):
    a.fill(bx(a, 4, 12, 11, 14), A, 3), a.fill(bx(a, 7, 6, 8, 12), B, 3), a.fill(bx(a, 2, 6, 13, 7), A, 3.4), a.fill(a.disc(7.5, 6, 1.9), B, 4)
    for x, y in ((2, 4), (13, 4), (1, 2), (14, 2), (4, 2), (11, 2), (1, 9), (14, 9)): a.dot(x, y, C, 4)
def i_tiller(a, A, B, C):
    a.fill(bar(a, (13, 1.6), (6.6, 8), .9), B, 3), a.fill(bar(a, (3, 6.4), (8.4, 11.4), 1.1), A, 3.4)
    for x, y in ((3, 6.6), (5.6, 9), (8.2, 11.4)): a.fill(a.stroke(bez((x, y), (x - 2.4, y + .6), (x - 2, y + 3.2)), .8, .4)[0], A, 3)
def i_sickle(a, A, B, C):
    m, t, s = a.stroke(np.c_[7 + 5.6 * np.cos(q := np.linspace(.6 * math.pi, -.75 * math.pi, 60)), 6.4 + 5 * np.sin(q)], 1.8, .4)
    a.put(m, A, np.where(s < -.2, 3, 5) - (a.X > 11)), a.fill(bar(a, (5.6, 10.6), (2, 14), 1.1), B, 3), a.dot(5, 11, C, 4)
def i_harvester(a, A, B, C):
    a.fill(bx(a, 3, 1, 12, 7), A, 3), a.put(bx(a, 4, 3, 11, 3) | bx(a, 4, 5, 11, 5), A, 1.4), a.fill(bx(a, 6, 2, 9, 6), C, 3), a.fill(bx(a, 1, 8, 14, 9), B, 3)
    for x in (3, 7.5, 12): gear(a, x, 12, 3, A, 6), a.put(a.dist(x, 12) < 1, A, 0)


def i_horn_body(a, A, B, C):
    m, t, s = a.stroke(bez((3, 3), (3, 13), (12, 10.5)), .8, 3.2)
    a.fill(m, A, 3), a.put(m & (np.floor(t * 9) % 3 == 0), B, 3), a.put(a.disc(13, 10, 1.4), A, 0)
def i_reed(a, A, B, C):
    a.fill(a.poly([(10, .8), (14.6, 5.4), (11, 8), (7.4, 4.4)]), A, 3), a.put(bar(a, (11.4, 1.8), (13.6, 4), .7), A, 0)
    a.fill(bar(a, (9, 6.4), (2.6, 12.8), 1.2), A, 3), a.fill(bar(a, (7, 6), (9.6, 8.6), .9), C, 3), a.fill(bar(a, (4.4, 8.8), (6.6, 11), .8), B, 3), a.put(bar(a, (2, 12), (3.4, 13.4), .8), B, 2)


def i_scrap(a, A, B, C):
    a.fill(a.poly([(1, 5), (6, 1), (9.6, 4), (6.6, 6), (4, 9.6)]), A, 3), a.fill(a.poly([(8, 7), (13, 3), (14.6, 7), (11.6, 11)]), A, 2.6), a.fill(a.poly([(2, 12), (6, 8.4), (11, 11), (9.6, 14.4), (4, 14.4)]), A, 3.4)
    for x, y in ((5, 4), (12, 6), (6, 12)): a.dot(x, y, B, 1), a.dot(x + 1, y, B, 3)
    a.dot(8, 13, C, 3), a.dot(3, 6, C, 3), a.dot(11, 9, C, 3)
def i_hull(a, A, B, C):
    a.fill(a.poly([(1, 3), (7, 1), (12, 2.4), (14.6, 1.6), (13.4, 7), (14.4, 11), (10, 13), (7.6, 11.6), (4, 14.4), (2.4, 9)]), A, 3 + (a.X + a.Y < 11) * .8), a.line((3, 9), (13, 5), A, 1, False), a.line((3, 10), (13, 6), A, 4, False)
    for x, y in ((3, 5), (6, 3), (10, 4), (4, 12), (11, 10), (8, 9)): a.dot(x, y, B, 4), a.dot(x + 1, y + 1, A, 1)
def i_clockhand(a, A, B, C):
    a.fill(bar(a, (4, 11.6), (10, 5), .9), A, 3), a.fill(a.poly([(8, 3.6), (14.6, .4), (11.6, 7)]), A, 3.4), a.fill(ringm(a, 3.8, 11.6, 3, 1.4), A, 3), a.fill(ringm(a, 8, 7.4, 2, 1), B, 3), a.dot(12, 3, B, 1)
def lens(a, A, B, C):
    a.fill(a.disc(7.5, 7.5, 6.9), B, 3), a.put(a.disc(7.5, 7.5, 5.2), A, 3.4 + (a.X + a.Y < 13) - (a.X + a.Y > 18) * .8)
    shine(a, 4, 7, A, 4), shine(a, 5, 8, A, 2)
def i_lens(a, A, B, C): lens(a, A, B, C), a.dot(10, 11, C, 5), a.dot(11, 10, C, 5)
def i_dirty_lens(a, A, B, C):
    lens(a, A, B, C), a.put(a.disc(7.5, 7.5, 5.2) & (soft("dirt") > .52), C, 2 + (soft("dirt2") > .5)), a.line((9, 4), (7, 8), A, 0, False), a.line((7, 8), (10, 11), A, 0, False)
def i_pane(a, A, B, C):
    m = ell(a, 7.5, 7.5, 6.6, 6.6)
    a.fill(m, A, 3), a.put(m & (abs(a.X + a.Y - 12) < 2), A, 4.6), a.put(m & (a.X + a.Y == 17), A, 4.6)
def i_glass(a, A, B, C):
    m = bx(a, 2, 2, 13, 13)
    a.fill(m, A, 3), a.put(m & (abs(a.X + a.Y - 11) < 1.6) & erode(m), A, 5), a.put(m & (a.X + a.Y == 17) & erode(m), A, 4.6), a.put(m & (a.Y == 13), B, 3)
def i_fireglass(a, A, B, C):
    a.fill(bx(a, 2, 1, 13, 14), A, 2.4), a.put(bx(a, 4, 3, 11, 12), A, 1), flame(a, 7.4, 11.6, 8.4, B, C), shine(a, 3, 5, C)
def i_frame(a, A, B, C):
    a.fill(bx(a, 1, 1, 14, 14), A, 3), a.put(bx(a, 3, 3, 12, 12), A, np.where((a.X == 3) | (a.Y == 3), 1, 4.6)), a.put(bx(a, 4, 4, 11, 11), B, 2 + (a.Y > 8) - (soft("pic") > .7))
    for x in (1, 13):
        for y in (1, 13): a.put(bx(a, x, y, x + 1, y + 1), A, 5 - (x + y) / 9)
    a.dot(9, 6, C, 5), a.dot(6, 9, C, 3), a.dot(7, 8, C, 3)


def i_sheet(a, A, B, C):
    m = a.poly([(.8, 8.8), (8.6, 1.4), (14.8, 5.6), (7, 13)]); low = np.roll(m, 1, 0) & ~m
    a.put(low, A, 1), a.fill(m, A, 3), a.put(erode(m) & (abs(a.X - a.Y * .1 - 6.6) < 1.1), A, 4.8), a.put(erode(m) & (abs(a.X - 10) < .6), A, 4)
def i_plate(a, A, B, C):
    m = bx(a, 1, 2, 14, 13)
    a.fill(m, A, 3), a.put(bx(a, 3, 4, 12, 11), A, np.where((a.X == 3) | (a.Y == 4), 1.6, np.where((a.X == 12) | (a.Y == 11), 4.4, 3.2))), a.line((5, 9), (8, 6), A, 5, False)
    for x in (2, 13):
        for y in (3, 12): a.dot(x, y, B, 5)
def i_layers(a, A, B, C):
    for y, R in ((11.4, A), (8, B), (4.6, A)):
        m = a.poly([(.6, y), (7.5, y - 3.4), (14.8, y), (7.5, y + 3.4)])
        a.put(np.roll(m, 2, 0), R, 0), a.put(np.roll(m, 1, 0), R, 1.6), a.fill(m, R, 3)
    for x, y in ((3, 5), (7, 3), (12, 5), (7, 7)): a.dot(x, y, C, 5)
def i_slab(a, A, B, C):
    m = a.poly([(.8, 6), (7.5, 2), (14.6, 6), (7.5, 10)])
    for k in range(4): a.put(np.roll(m, k + 1, 0), A, np.where(a.X < 7.5, 2.4, 1.4))
    a.fill(m, A, 4)
    for p, q in (((4, 6), (8, 4)), ((8, 8), (11, 6)), ((7, 6), (8, 8))): a.line(p, q, B, 3, False)
def i_gemplate(a, A, B, C):
    i_plate(a, A, A, C)
    m = abs(a.X - 7.5) + abs(a.Y - 7.5) < 4.4
    a.put(m, B, np.where(a.X + a.Y < 13, 5, np.where(a.X + a.Y < 17, 3.4, 2)))
def i_oilcan(a, A, B, C):
    a.fill(a.poly([(1.6, 14.4), (3, 8), (8, 6.4), (9.6, 14.4)]), A, 3), a.fill(bar(a, (7, 7.6), (13.4, 1.6), .7), A, 3.6), a.fill(bx(a, 4, 5, 7, 7), B, 3), a.put(bx(a, 3, 11, 8, 12), C, 4), a.dot(14, 4, C, 4), a.dot(14, 5, C, 3)
def i_tin(a, A, B, C):
    a.fill(bx(a, 1, 7, 14, 13), B, 3), a.fill(ell(a, 7.5, 7, 7, 3), B, 4), a.fill(ell(a, 7.5, 7, 5.6, 2), A, 3.4), a.put(a.stroke(bez((4, 7), (7, 4.8), (10, 7)), .6)[0], A, 5), a.put(bx(a, 3, 10, 12, 11), C, 3)
def i_pot(a, A, B, C):
    a.fill(bar(a, (9, 5), (13, .6), .8), C, 3), a.fill(bx(a, 2, 6, 12, 14) & ~(bx(a, 2, 14, 2, 14) | bx(a, 12, 14, 12, 14)), B, 3), a.fill(ell(a, 7, 6, 5.6, 1.9), A, 4)
    for x, n in ((4, 4), (5, 2), (9, 3)): a.put(bx(a, x, 7, x, 7 + n), A, 3.4)
def i_paper(a, A, B, C):
    m = a.poly([(2, 3), (11, 1), (14, 11), (5, 14.4)])
    a.fill(m, A, 3.4), a.put(m & (soft("wet") > .6), B, 3), a.fill(a.poly([(11, 1), (14, 11), (11, 9)]), A, 2), a.dot(4, 14, C, 4), a.dot(8, 14, C, 4)
def board(a, A, B, y=8.5):
    m = a.poly([(.6, y), (9.4, y - 6), (14.8, y - 3), (6, y + 3.4)])
    for k in range(3): a.put(np.roll(m, k + 1, 0), A, np.where(a.X < 6, 2, 1))
    a.fill(m, A, 3)
    for k in (0, 2.4): a.line((3 + k, y + k * .5), (10 + k, y - 4.4 + k * .5), A, 2, False)
def i_board(a, A, B, C): board(a, A, B), a.dot(5, 8, B, 4), a.dot(9, 7, B, 4), a.dot(8, 5, B, 4)
def i_cornerboard(a, A, B, C):
    board(a, A, B)
    for p in (((.8, 8.4), (3.4, 6.6), (3.6, 9.8)), ((9.4, 2.4), (12, 4), (8, 4)), ((14.6, 5.6), (12, 4.2), (12.4, 7)), ((6, 11.8), (4, 10.4), (7.6, 10.2))): a.fill(a.poly(list(p)), B, 4)


def hands(a, x, y, r, B, C, t=4):
    a.put(a.disc(x, y, r), B, t)
    for i, j in ((0, -1), (1, 0), (0, 1), (-1, 0)): a.dot(x + i * (r - 1), y + j * (r - 1), B, 0)
    a.line((x, y), (x, y - r + 1.6), C, 1, False), a.line((x, y), (x + r * .5, y + r * .3), C, 1, False)
def i_stopwatch(a, A, B, C):
    a.fill(bx(a, 6, 0, 9, 1), A, 4), a.fill(bx(a, 7, 1, 8, 3), A, 3), a.fill(bar(a, (12, 3), (13, 4), .9), A, 4), a.fill(a.disc(7.5, 8.6, 6), A, 3), hands(a, 7.5, 8.6, 4.5, B, C)
    a.put(a.disc(7.5, 8.6, 4.4) & (a.X > 7.5) & (a.Y < 8.6), C, 4)
def i_alarm(a, A, B, C):
    a.fill(bar(a, (4, 12), (2.4, 14.2), .8) | bar(a, (11, 12), (12.6, 14.2), .8), A, 2)
    for x in (3.6, 11.4): a.fill(a.disc(x, 3.4, 2.6), A, 4)
    a.fill(bx(a, 7, 0, 8, 2), A, 3), a.fill(a.disc(7.5, 8.4, 5.6), C, 3), hands(a, 7.5, 8.4, 4.2, B, A, 4)
def i_clockface(a, A, B, C):
    a.fill(a.disc(7.5, 7.5, 6.8), B, 3), a.put(a.disc(7.5, 7.5, 5.8), A, 4)
    for q in range(12): a.dot(7.5 + 4.6 * math.cos(q * math.pi / 6), 7.5 + 4.6 * math.sin(q * math.pi / 6), B, 1)
    a.line((7.5, 7.5), (7.5, 4), C, 2, False), a.line((7.5, 7.5), (10, 9), C, 2, False)
def i_clockcase(a, A, B, C):
    for x in (3.6, 11.4): a.fill(a.disc(x, 3, 2.4), A, 4)
    a.fill(bar(a, (4, 12), (2.4, 14.2), .8) | bar(a, (11, 12), (12.6, 14.2), .8), A, 2), a.fill(a.disc(7.5, 8.2, 5.9), A, 3), a.put(a.disc(7.5, 8.2, 4.2), B, np.where(a.X + a.Y < 15, 0, 1.4))
def i_works(a, A, B, C):
    a.fill(a.disc(7.5, 7.5, 6.9), B, 2)
    for x, y, r in ((5.4, 5.6, 4), (10.4, 9.6, 3.8)): gear(a, x, y, r, A, 7), a.put(a.dist(x, y) < 1.2, B, 0)
    a.fill(a.disc(10.6, 4, 1.2), C, 4), a.fill(a.disc(4.6, 11, 1.2), C, 4)
def i_toy(a, A, B, C):
    a.fill(bx(a, 4, 1, 10, 5), A, 3.4), a.dot(5.6, 3, C, 5), a.dot(8.6, 3, C, 1), a.line((6, 6), (8, 6), B, 4, False), a.line((6, 7), (8, 7), B, 2, False)
    a.fill(bx(a, 3, 8, 11, 12), A, 3), a.fill(bx(a, 6, 9, 8, 11), C, 3), a.fill(bx(a, 1, 8, 2, 11), B, 3), a.fill(bx(a, 4, 13, 5, 14), B, 3), a.fill(bar(a, (10.4, 14), (13.6, 13), .8), B, 3), a.fill(ringm(a, 13.4, 9, 1.9, 1), C, 3), a.line((11, 9), (12, 9), C, 2, False)
def i_fireheart(a, A, B, C):
    for x, y, h in ((3.4, 7, 6), (11.6, 7, 6), (7.4, 6, 6.4)): flame(a, x, y, h, B, C)
    m = heart(a, 7.5, 7)
    a.fill(m, A, 3), a.put(m & (a.dist(7, 8.4) < 3), B, 3.6), a.put(m & (a.dist(6.8, 8) < 1.7), C, 5)
def i_motor(a, A, B, C):
    a.fill(bx(a, 12, 7, 14, 8), B, 4), a.fill(bx(a, 2, 4, 11, 11), A, 3)
    for x in (4, 6, 8): a.put(bx(a, x, 5, x, 10), A, 1.4), a.put(bx(a, x + 1, 5, x + 1, 10), A, 4.4)
    a.fill(bx(a, 10, 3, 11, 12), B, 3), a.fill(bx(a, 3, 12, 9, 13), B, 2), a.fill(a.stroke(bez((3, 4), (3, .6), (7, 1.4)), .6)[0], C, 3)
def i_engine(a, A, B, C):
    for x in (2, 5, 8): a.fill(bx(a, x, 2, x + 1, 6), B, 3.4)
    a.fill(bx(a, 1, 6, 11, 12), A, 3), a.put(bx(a, 2, 9, 9, 9), A, 1.4), a.fill(bx(a, 3, 13, 9, 14), B, 2), a.fill(bx(a, 2, 7, 4, 8), C, 4)
    gear(a, 11, 9, 4.4, B, 7), a.put(a.dist(11, 9) < 1.3, A, 0), a.fill(bx(a, 11, 1, 12, 4), A, 2.4)


def paintpot(a, A, B):
    a.put(a.stroke(bez((2.6, 7), (7.5, -2.6), (12.4, 7)), .5)[0], B, 3), a.fill(bx(a, 2, 6, 13, 14), B, 3), a.fill(ell(a, 7.5, 6, 6, 2), A, 4)
    for x, n in ((3, 3), (4, 5), (5, 2), (9, 4), (10, 6), (11, 2)): a.put(bx(a, x, 7, x, 7 + n), A, 3.6 - (x > 9) * .6)
def i_paint(a, A, B, C): paintpot(a, A, B), a.put(ell(a, 9, 6, 2, .9), C, 4)
def i_livingpaint(a, A, B, C):
    paintpot(a, A, B), a.fill(a.disc(6, 4.4, 3.4) | a.disc(10, 5, 2.4), A, 3.4), a.put(a.disc(12.6, 1.6, 1.1), A, 4)
    for x in (4.6, 7.6): a.put(a.disc(x, 4, 1.1), C, 5), a.dot(x + .4, 4.4, C, 0)
def i_bucket(a, A, B, C):
    a.put(a.stroke(bez((2, 5), (7.5, -3), (13, 5)), .6)[0], B, 3), a.fill(a.poly([(1.4, 5), (13.8, 5), (11.8, 14.6), (3.4, 14.6)]), B, 3), a.fill(ell(a, 7.5, 5, 6, 1.9), A, 4), a.put(bx(a, 3, 11, 12, 11), B, 1.8)
def i_facebucket(a, A, B, C):
    a.fill(a.poly([(3.6, 2), (11.6, 2), (13.6, 13.4), (1.6, 13.4)]), A, 3), a.fill(bx(a, 1, 13, 14, 14), A, 4), a.put(bx(a, 4, 4, 11, 4), A, 1.8)
    for x in (4, 10): a.put(bx(a, x, 6, x + 1, 8), B, 1)
    a.line((5, 11), (10, 11), B, 1, False), a.dot(4, 10, B, 1), a.dot(11, 10, B, 1), a.dot(12, 7, C, 3), a.dot(12, 8, C, 2), a.dot(3, 12, C, 3)
def i_tacks(a, A, B, C):
    for x, y, d in ((4, 3, 1), (11, 2.6, -1), (3.4, 9, 1), (10.6, 9.4, 1)): a.fill(bar(a, (x, y), (x + d * 1.6, y + 4.6), .6, .3), A, 3), a.fill(ell(a, x, y, 2.4, 1.2), A, 4)
def i_wheel(a, A, B, C):
    for q in range(4): m = bar(a, (7.5 - 6 * math.cos(q * math.pi / 4), 7.5 - 6 * math.sin(q * math.pi / 4)), (7.5 + 6 * math.cos(q * math.pi / 4), 7.5 + 6 * math.sin(q * math.pi / 4)), .55); a.put(m, A, 3)
    a.fill(ringm(a, 7.5, 7.5, 7, 1.9), A, 3), a.put(ringm(a, 7.5, 7.5, 7.1, .9), B, 3 + (a.X + a.Y < 13) - (a.X + a.Y > 18)), a.fill(a.disc(7.5, 7.5, 1.9), B, 3)
def i_pulley(a, A, B, C):
    a.fill(bx(a, 6, 0, 9, 3), B, 3), a.put(a.stroke([(2, 14.6), (2, 8)], .8)[0] | a.stroke([(13, 14.6), (13, 8)], .8)[0], C, 3 + (a.Y % 2)), a.fill(a.disc(7.5, 8, 5.8), A, 3)
    a.put(ringm(a, 7.5, 8, 5, .9), A, 1.6), a.fill(bx(a, 7, 2, 8, 9), B, 3), a.fill(a.disc(7.5, 8, 1.6), B, 4)


def coilup(a, R, x, y0, y1, w0, w1, n, t=.8):
    for i in range(n):
        y = y1 - (y1 - y0) * i / (n - 1); w = w1 + (w0 - w1) * i / (n - 1); s = (y1 - y0) / (n - 1)
        if i < n - 1: a.put(bar(a, (x + w, y), (x - w, y - s * .6), t * .6), R, 1.6)
    for i in range(n):
        y = y1 - (y1 - y0) * i / (n - 1); w = w1 + (w0 - w1) * i / (n - 1)
        a.put(bar(a, (x - w, y), (x + w, y - 1), t), R, np.where(a.X < x, 4.6, 3))
def i_spring(a, A, B, C): coilup(a, A, 7.5, 2.6, 13, 3.8, 3.8, 4, .75)
def i_bigspring(a, A, B, C): coilup(a, A, 7.5, 3.6, 11.6, 5.2, 5.2, 3, 1), a.fill(bx(a, 1, 13, 14, 14), B, 3), a.fill(bx(a, 1, 0, 14, 1), B, 4)
def i_bedspring(a, A, B, C): coilup(a, A, 7.5, 2, 13.4, 5.8, 2, 5, .55)
def i_leafspring(a, A, B, C):
    for k, (y, w) in enumerate(((3.4, 6.4), (6.2, 5), (9, 3.6))): a.fill(a.stroke(bez((7.5 - w, y), (7.5, y + 5.6), (7.5 + w, y)), .95)[0], A, 3.4 - k * .3)
    a.fill(bx(a, 6, 5, 9, 13), B, 3), a.fill(a.disc(1.6, 3, 1.4) | a.disc(13.4, 3, 1.4), B, 4)
def i_springs(a, A, B, C):
    for x in (3.8, 11.2): coilup(a, A, x, 5.6, 11.6, 2, 2, 3, .6), a.fill(bx(a, x - 2.8, 1, x + 2.8, 3), B, 3), a.fill(bx(a, x - 2.8, 13, x + 2.8, 14), C, 3)
def i_rubber(a, A, B, C):
    m = bx(a, 2, 3, 13, 12) | bx(a, 3, 2, 12, 13)
    a.fill(m, A, 3), a.put(bx(a, 4, 4, 8, 5) | bx(a, 4, 6, 4, 7), A, 5), a.put(bx(a, 5, 11, 11, 11) | bx(a, 11, 8, 11, 10), A, 2)
def i_teeth(a, A, B, C):
    a.fill(a.stroke(bez((1.4, 6), (7.5, 1), (13.6, 6)), 1.9)[0], B, 3)
    for x, y, h in ((2, 8, 5), (4.8, 6.4, 6.4), (7.6, 5.8, 7.6), (10.4, 6.4, 6.4), (13, 8, 5)): a.fill(a.poly([(x - 1.4, y - 1), (x + 1.4, y - 1), (x + .2, y + h)]), A, 4)
def fang(a, A, B, C, pts, w, ring=True):
    m, t, s = a.stroke(bez(*pts), w, .4)
    a.put(m, A, np.where(s < -w * .3, 4.8, np.where(s > w * .4, 2.2, 3.4)))
    if ring: a.put(m & (t < .12), B, np.where(s < 0, 4, 3)), a.put(m & (t < .02) & (a.dist(*pts[0]) > w * .4), B, 2)
def i_fang(a, A, B, C): fang(a, A, B, C, ((5.4, 3.4), (11.6, 5), (9, 14.6)), 2.6)
def i_bigfang(a, A, B, C): fang(a, A, B, C, ((5, 3.4), (14, 6), (11, 14.4)), 4.4), a.line((6, 6), (9, 4), C, 2, False), a.line((8, 8), (11, 7), C, 2, False)
def i_tusk(a, A, B, C): fang(a, A, B, C, ((3, 12), (13.6, 14), (12.6, 1.4)), 2.5)
def i_claw(a, A, B, C):
    for p in (((6, 5), (2, 8), (2.4, 13.6)), ((8, 5), (8, 10), (7, 14.4)), ((10, 5), (14.4, 8), (12.4, 13.6))): fang(a, A, B, C, p, 1.7, False)
    a.fill(a.disc(8, 4, 3.4), B, 3), a.put(bx(a, 6, 3, 10, 3) | bx(a, 6, 5, 10, 5), B, 2)
def i_rod(a, A, B, C):
    m, t, s = a.stroke([(2.6, 12.4), (12.4, 2.6)], 1.7)
    a.put(m, A, np.where(s < -.4, 5, np.where(s > .7, 2, 3))), a.put(m & ((t < .1) | (t > .9)), B, np.where(s < 0, 4, 2))
def i_frostrod(a, A, B, C): i_rod(a, A, B, C), spark(a, 4, 4, C), spark(a, 12, 11, C)
def i_grapple(a, A, B, C):
    a.put(a.stroke(bez((1, 14), (8, 14.4), (7, 7)), .9)[0], B, 3 + (a.X + a.Y) % 2), a.fill(bar(a, (7, 8), (10, 4.4), 1), A, 3)
    for p in (((10, 4.4), (9, -.6), (4.4, 3)), ((10, 4.4), (15.6, 6), (12, 10.4)), ((10, 4.4), (14, 1), (14.2, 1))): a.fill(a.stroke(bez(*p), .9, .6)[0], A, 3.4)
def i_armplate(a, A, B, C):
    for k, (w, y) in enumerate(((5.6, 1.6), (5, 5.8), (4.4, 10))): m = a.poly([(7.5 - w, y), (7.5 + w, y), (7.5 + w - 1, y + 4.4), (7.5 - w + 1, y + 4.4)]); a.fill(m, A, 3.4 - k * .2), a.put(m & (abs(a.Y - y - 3) < .6), A, 1.8), a.dot(7.5 - w + 2, y + 1, B, 4), a.dot(7.5 + w - 2, y + 1, B, 3)
def i_arm(a, A, B, C):
    a.fill(bar(a, (4, 13.4), (8.4, 7), 2.1), A, 3), a.fill(bar(a, (3.4, 9), (8, 12), .8), B, 3), a.fill(a.disc(10, 5, 3.9), A, 3.2)
    for k in range(4): a.fill(bar(a, (7.2 + k * 1.7, 1.6 + k * .5), (8.4 + k * 1.6, 4.4 + k * .3), .7), A, 4)
    a.fill(bar(a, (6.4, 5.4), (10, 7.4), .8), A, 4), a.fill(a.disc(6.8, 9.4, 1.2), C, 4)


def chestm(a): return a.poly([(2.6, 1.6), (5.6, 1.6), (6.6, 3.4), (9, 3.4), (10, 1.6), (13, 1.6), (14.6, 5), (12.2, 7), (12, 13.6), (3.6, 13.6), (3.4, 7), (.8, 5)])
def i_oldarmor(a, A, B, C):
    m = chestm(a)
    a.fill(m, A, 3 - (soft("dent") > .7)), a.put(m & (soft("rusty") > .58), B, 3), a.cut(a.poly([(11, 9), (13, 8), (13, 14.6), (10, 14.6)])), a.put(a.disc(6, 8, 1.4), A, np.where(a.X + a.Y < 14, 0, 4)), a.line((8, 5), (9, 9), A, 0, False)
def i_breastplate(a, A, B, C):
    m = chestm(a)
    a.fill(m, A, 3), a.put(m & (abs(a.X - 7.5) < 1), A, np.where(a.X < 8, 5, 2)), a.fill(a.poly([(8, 8), (12, 7), (12, 12), (9, 12.4)]), B, 3.4), a.fill(bx(a, 3, 12, 12, 13), B, 3)
    for x, y in ((9, 9), (11, 8), (11, 11), (4, 5), (11, 4)): a.dot(x, y, C, 5)
def i_drill(a, A, B, C):
    m = a.poly([(1.6, 4), (13.4, 4), (8.2, 15), (6.8, 15)])
    a.fill(bx(a, 5, 0, 10, 3), B, 3), a.put(m, A, np.where((a.Y * 2 + a.X) % 6 < 2, 1.4, np.where(a.X < 6, 4.6, np.where(a.X < 9, 3.4, 2.4)))), a.fill(bx(a, 2, 3, 13, 4), C, 3)
def i_desklamp(a, A, B, C):
    a.fill(ell(a, 6, 13.4, 4.6, 1.4), A, 3), a.fill(bar(a, (6, 13), (3, 7.6), .7) | bar(a, (3, 7.6), (8, 3.6), .7), A, 3), a.fill(a.disc(3, 7.6, 1.1), B, 4), a.fill(a.poly([(7, 1), (10.4, .8), (14.8, 6), (7.6, 8.4)]), B, 3), a.fill(ell(a, 11.4, 7.4, 2.4, 1.2), C, 3)
def i_houselamp(a, A, B, C):
    a.fill(ringm(a, 7.5, 1.6, 1.8, .9), A, 3), a.fill(a.poly([(1.6, 6), (7.5, 1.6), (13.4, 6)]), B, 3), a.fill(bx(a, 3, 6, 12, 12), A, 2), a.put(bx(a, 4, 7, 11, 11), C, 3 + (a.dist(7.5, 9) < 2.4) + (a.dist(7.5, 9) < 1.4)), a.put(bx(a, 7, 7, 8, 11) & (a.X == 8) | bx(a, 4, 9, 11, 9), A, 2), a.fill(bx(a, 2, 13, 13, 14), B, 3)
def i_sunlamp(a, A, B, C):
    a.fill(ringm(a, 7.5, 2, 2.2, 1), A, 3), a.fill(bx(a, 5, 3, 10, 4), A, 4), a.fill(a.disc(7.5, 8.6, 5.2), B, 3), a.put(a.disc(7.5, 8.6, 3.4), C, 3 + (a.dist(7, 8) < 2.2) * 2)
    for x in (3, 12): a.fill(bx(a, x, 5, x, 12), A, 3)
    a.fill(bx(a, 4, 13, 11, 14), A, 3), shine(a, 5, 7, C)
def i_blueprint(a, A, B, C):
    m = bx(a, 1, 2, 14, 13)
    a.fill(m, A, 2.6), a.put(m & ((a.X % 4 == 2) | (a.Y % 4 == 1)), A, 3.4), a.fill(bx(a, 0, 1, 1, 14), A, 4)
    for x, y in ((8, 3), (7, 4), (9, 4), (6, 5), (10, 5), (6, 6), (10, 6), (6, 7), (10, 7), (5, 8), (11, 8), (4, 9), (12, 9), (4, 10), (5, 10), (6, 10), (7, 10), (8, 10), (9, 10), (10, 10), (11, 10), (12, 10), (8, 11), (8, 12)): a.dot(x, y, B, 5)
def i_strings(a, A, B, C):
    for r in (6.2, 4.6, 3): a.put(ringm(a, 7.5, 7, r, .8), A, np.where(a.X + a.Y < 14, 5, 3))
    a.put(bar(a, (10, 11), (14, 14), .5), A, 4), a.fill(bx(a, 6, 11, 9, 14), B, 3), a.fill(bx(a, 6, 0, 9, 2), B, 3)
def i_cocoon(a, A, B, C):
    m, t, s = a.stroke([(3.6, 11.4), (11.4, 3.6)], np.r_[np.linspace(1.6, 4, 12), np.linspace(4, 1.6, 13)])
    a.fill(m, A, 3 + (np.floor(t * 12 + s * .6) % 2) * 1), a.put(a.stroke(bez((3, 12), (1, 14), (5, 14)), .5)[0], B, 3)
def i_padding(a, A, B, C):
    m = bx(a, 2, 2, 13, 13)
    for i in range(1, 15, 2): a.line((i, 0 + i % 3), (i, 2), B, 3, False), a.line((i, 13), (i + 1, 15 - i % 2), B, 3, False)
    a.fill(m, A, 3), a.put(m & (((a.X + a.Y) % 5 == 0) | ((a.X - a.Y) % 5 == 0)), A, 1.8), a.put(m & ((a.X + a.Y) % 5 == 2) & ((a.X - a.Y) % 5 == 2), A, 5)


def i_wick(a, A, B, C):
    m, t, s = a.stroke(bez((5, 14), (11.6, 11), (7.4, 6)), 1.25)
    a.fill(m, A, 2.8 + (np.floor(t * 10) % 2) * 1.4), a.fill(bx(a, 3, 13, 8, 14), A, 3), flame(a, 7.4, 6.4, 6, B, C)
def i_candle(a, A, B, C):
    a.fill(ell(a, 7.5, 13, 6, 1.6), B, 3), a.fill(bx(a, 5, 6, 10, 12), A, 3.6), a.put(bx(a, 5, 6, 5, 9) | bx(a, 8, 6, 8, 8), A, 5), a.put(bx(a, 5, 10, 10, 10), B, 3), a.dot(7.5, 5, A, 0), flame(a, 7.4, 5, 5.4, C, C)
def bellm(a, x, y0, y1, w):
    h = y1 - y0; pts = [(x - w * .3, y0), (x + w * .3, y0), (x + w * .56, y0 + h * .22), (x + w * .64, y0 + h * .6), (x + w, y1), (x - w, y1), (x - w * .64, y0 + h * .6), (x - w * .56, y0 + h * .22)]
    return a.poly(pts)
def bell(a, A, B, C, x, y0, y1, w, clap=True):
    if clap: a.fill(a.disc(x, y1 + .8, 1.5), C, 3)
    m = bellm(a, x, y0, y1, w)
    a.fill(m, A, 3 + (a.X < x - w * .2) * .8 - (a.X > x + w * .3) * .8), a.fill(bx(a, x - w + .4, y1 - 1.4, x + w - .4, y1), A, 3.6), a.put(m & (a.Y == round(y0 + (y1 - y0) * .55)), B, 3)
def i_bellshell(a, A, B, C): bell(a, A, B, C, 7.5, 1.6, 12.6, 6.6, False), a.put(ell(a, 7.5, 13, 5.4, 1.4), A, 0)
def i_noonbell(a, A, B, C):
    a.fill(ringm(a, 7.5, 1.8, 2.2, 1.1), B, 3), bell(a, A, B, C, 7.5, 2.8, 12.6, 6.8), a.put(a.disc(7.5, 7.4, 2.1), C, 4 + (a.dist(7, 7) < 1.2))
    for x, y in ((7, 4), (8, 4), (4, 7), (11, 7), (5, 5), (10, 5), (5, 10), (10, 10)): a.dot(x, y, C, 5)
def i_grandbell(a, A, B, C):
    a.fill(bx(a, 0, 1, 15, 2), B, 3), a.fill(bx(a, 6, 2, 9, 4), B, 4), bell(a, A, C, C, 7.5, 3.6, 12.8, 6.8)
    for x, y in ((5, 7), (6, 6), (7, 7), (8, 7), (9, 6), (10, 7), (7, 8), (8, 8)): a.dot(x, y, C, 5)
def i_handbell(a, A, B, C): a.fill(bx(a, 6, 0, 9, 5), B, 3), a.put(bx(a, 6, 2, 9, 2), B, 1), bell(a, A, C, C, 7.5, 5.4, 12.6, 5.4)
def i_cowbell(a, A, B, C):
    a.fill(ringm(a, 7.5, 4, 3.6, 1.4) & (a.Y < 5), B, 3), a.fill(a.disc(7.5, 13, 1.6), C, 3), a.fill(a.poly([(4.4, 4.4), (10.6, 4.4), (13.4, 12.6), (1.6, 12.6)]), A, 3), a.put(bx(a, 2, 11, 13, 11), A, 1.8), shine(a, 5, 8, A, 3)
def i_clapper(a, A, B, C): a.fill(ringm(a, 7.5, 2.2, 2.2, 1.1), B, 3), a.fill(bx(a, 7, 4, 8, 9), A, 3), a.fill(a.disc(7.5, 11, 3.7), A, 3), shine(a, 5, 11, A), a.put(bx(a, 5, 13, 10, 13), B, 3)
def i_clapper_lit(a, A, B, C):
    flame(a, 7.5, 14, 11, B, C), a.fill(ringm(a, 7.5, 1.8, 1.8, 1), A, 3), a.fill(bx(a, 7, 3, 8, 8), A, 3), a.fill(a.disc(7.5, 10.8, 2.7), A, 2.4), a.put(a.dist(7.5, 10.8) < 1.6, C, 4)
def i_mallet(a, A, B, C):
    a.fill(bar(a, (3, 13), (9.6, 5.6), .9), B, 3), a.fill(a.poly([(5.4, 3.8), (9, .4), (14.6, 6), (11, 9.6)]), A, 3), a.put(bar(a, (7.4, 1.8), (13, 7.4), .5), A, 4.8), gear(a, 4, 11.6, 3.6, C, 6), a.put(a.dist(4, 11.6) < 1, C, 0)
def i_handle(a, A, B, C):
    m, t, _ = a.stroke(bez((2.4, 13), (7.5, -7), (12.6, 13), 60), 1.5)
    a.fill(m, A, 3), a.put(m & (abs(t - .5) < .2), B, 3 + np.floor(t * 40) % 2), a.fill(bx(a, 0, 12, 4, 14) | bx(a, 11, 12, 15, 14), C, 3)
def i_mold(a, A, B, C):
    a.fill(bx(a, 1, 1, 14, 14), A, 3), a.put(bx(a, 1, 1, 14, 14) & ~bx(a, 2, 2, 13, 13), A, np.where(a.X + a.Y < 15, 5, 2)), a.put(bellm(a, 7.5, 2.6, 12.6, 5.6), B, 3), a.put(bellm(a, 7.7, 3.8, 11.8, 4.2), A, 0)
def i_beam(a, A, B, C):
    a.fill(bx(a, 0, 4, 15, 8), A, 3), a.put(bx(a, 0, 6, 15, 6), A, 2.2)
    for x in (2, 12): a.fill(bx(a, x, 3, x + 1, 9), B, 3.4)
    a.fill(bx(a, 6, 3, 9, 9), C, 3.4), a.fill(ringm(a, 7.5, 11.6, 2.8, 1.2), C, 3)
def i_bellrope(a, A, B, C):
    a.fill(ringm(a, 7.5, 1.8, 1.9, 1), B, 3), a.fill(bx(a, 6, 3, 9, 9), A, 2.6 + ((a.X + a.Y) % 3 == 0) * 1.6), a.fill(bx(a, 5, 9, 10, 10), B, 3.6)
    a.fill(a.poly([(5, 11), (10, 11), (12, 15), (3, 15)]), C, 3 + (a.X % 2) * .9)
def i_wool(a, A, B, C):
    m = a.disc(5, 5.4, 3.6) | a.disc(10, 5, 3.6) | a.disc(4, 10, 3.2) | a.disc(8, 10.4, 4) | a.disc(12, 9.6, 2.8)
    n = soft("wool")
    a.fill(m, A, 3 + (n > .5) * .9 - (n < .25)), a.put(m & (n < .13), B, 3)
    for x, y in ((5, 5), (10, 5), (8, 10), (4, 10)): a.dot(x, y, A, 1.6), a.dot(x + 1, y - 1, A, 2), a.dot(x - 1, y - 1, A, 5)
def i_fur(a, A, B, C):
    m, t, s = a.stroke(bez((2.4, 5), (8, 12), (13, 4.6)), 3.2)
    a.fill(m | (a.disc(3, 10, 1.6) & (a.X % 2 == 0)), A, 3.6 + (soft("fur") > .5) * .8)
    for i in range(3, 14, 2): a.dot(i, 12 - abs(i - 8) * .5, A, 3)
    for x, y in ((4, 6), (7, 8), (10, 7), (12, 5), (8, 11)): a.dot(x, y, B, 1), a.dot(x, y + 1, B, 0)


def coat(a, A, B, C):
    a.fill(a.poly([(4.6, 1), (10.6, 1), (14.8, 5), (13.4, 9), (11.4, 8), (12, 14.6), (3, 14.6), (3.6, 8), (1.6, 9), (.4, 5)]), A, 3)
    a.fill(a.poly([(4.6, 1), (7.5, 5), (10.6, 1), (9, .4), (6, .4)]), B, 3), a.put(bx(a, 7, 5, 7, 14), A, 1)
    for y in (7, 9, 11): a.dot(9, y, C, 4)
def i_coat(a, A, B, C): coat(a, A, B, C), a.put(bx(a, 3, 14, 12, 14), B, 3)
def i_halfcoat(a, A, B, C):
    coat(a, A, B, C), a.cut((a.X > 10.5) & (a.Y > 2) & (a.X + a.Y > 15) & (a.Y < 10)), a.line((3, 12), (12, 12), C, 5, False, 1), a.line((9, 7), (14, 2), B, 5, False), a.dot(14, 1, B, 3), a.line((10, 7), (12, 10), C, 4, False)
def i_patch(a, A, B, C):
    m = a.poly([(1.6, 3), (12.6, 1.4), (14.4, 12), (3, 14.4)])
    a.fill(m, A, 3 + ((a.X + a.Y) % 4 == 0) * .8)
    for k in range(4): a.dot(3 + k * 3, 4 - k * .5, C, 5), a.dot(4 + k * 3, 12.4 - k * .5, C, 5), a.dot(3 + k * .4, 5 + k * 2.4, C, 5), a.dot(12 + k * .3, 3 + k * 2.4, C, 5)
    a.put(a.poly([(5, 6), (10, 5.4), (10.6, 9.6), (5.6, 10.4)]), B, 3)
def i_shears(a, A, B, C):
    for x, d in ((4, 1), (11, -1)): a.fill(a.stroke(bez((x + d * 4.4, .8), (x + d * 1.4, 6), (x + d * 3, 9)), 1.5, .8)[0], A, 3.6), a.fill(ringm(a, x, 11.6, 2.9, 1.2), B, 3)
    a.fill(a.disc(7.5, 8, 1.1), C, 4)
def i_leash(a, A, B, C):
    a.put(a.stroke(bez((8, 9), (15.6, 11), (13, 2)), .95)[0], A, 3 + (a.Y % 3 == 0)), a.fill(ringm(a, 13, 2.6, 2, 1), A, 3), a.fill(ringm(a, 5.6, 9, 5.2, 1.9), A, 3)
    for x, y in ((1.4, 9), (3, 5.4), (6, 4.2), (3, 12.8), (6, 13.6), (9, 12)): a.dot(x, y, B, 5)
    a.fill(bx(a, 8, 7, 11, 9), B, 3.4)
def i_folded(a, A, B, C):
    for k, y in enumerate((10, 6.6, 3.2)): a.fill(bx(a, 1 + k % 2, y, 14 - k % 2, y + 3), A, 3.2 + k * .3), a.put(bx(a, 13, y + 1, 13, y + 2), A, 1.6), a.put(bx(a, 2, y + 3, 14, y + 3), A, 1.4)
    a.put(bx(a, 4, 3, 5, 13), B, 3), a.dot(9, 4, C, 5), a.dot(11, 8, C, 5)
def i_bolt(a, A, B, C):
    a.fill(bx(a, 4, 6, 13, 13), A, 2.6 + (a.X % 3 == 0) * .9), a.put(bx(a, 4, 13, 13, 13), B, 4)
    a.fill(bx(a, 3, 2, 14, 7), A, 3.4), a.fill(ell(a, 3.4, 4.6, 2.4, 3), A, 2.4), a.put(ell(a, 3.4, 4.6, 1.5, 2) & ~ell(a, 3.4, 4.6, .8, 1.2), A, 4.4), a.dot(3.4, 4.6, C, 3), a.put(bx(a, 6, 3, 13, 3), A, 5)
def i_strap(a, A, B, C):
    m, t, s = a.stroke(bez((2, 12.6), (4, 1), (13, 5)), 1.9)
    a.fill(m, A, 3), a.put(m & (abs(s) < .8) & (np.floor(t * 22) % 2 == 0), B, 3), a.fill(ringm(a, 12.4, 5.4, 2.6, 1.3), C, 3)
def i_winch(a, A, B, C):
    a.fill(bx(a, 1, 3, 2, 14) | bx(a, 11, 3, 12, 14), A, 3), a.fill(bx(a, 3, 5, 10, 11), B, 3 + (a.X % 2)), a.fill(bx(a, 5, 11, 5, 14), B, 3), a.fill(bx(a, 0, 13, 13, 14), A, 2), a.fill(bx(a, 13, 7, 14, 8), C, 3), a.fill(bx(a, 14, 3, 14, 8), C, 3), a.fill(bx(a, 13, 2, 15, 3), C, 4)
def i_saddle(a, A, B, C):
    a.fill(a.poly([(1, 3), (4, 5.6), (10, 5.6), (12.6, 1.4), (14.6, 3), (13.4, 8), (12, 13), (4, 13), (2.4, 8)]), A, 3), a.put(bx(a, 3, 11, 12, 11), B, 3), a.fill(bx(a, 7, 8, 8, 13), B, 3), a.fill(ringm(a, 7.5, 13, 2, 1), C, 4), a.put(a.stroke(bez((2, 4), (7, 7.4), (13, 3)), .5)[0], A, 5)


def wheels(a, B, C, y=12.4, r=2.6):
    for x in (3.8, 11.2): a.fill(a.disc(x, y, r), B, 2.4), a.put(a.disc(x, y, 1.1), C, 4)
def i_cart(a, A, B, C): a.fill(bx(a, 1, 5, 14, 10), A, 3), a.put(bx(a, 1, 7, 14, 7), A, 1.8), a.fill(bx(a, 1, 3, 2, 10) | bx(a, 13, 3, 14, 10), A, 3.6), wheels(a, B, C)
def roof(a, A, y0, y1, w): m = a.poly([(7.5 - w, y1), (7.5 - w * .55, y0), (7.5 + w * .55, y0), (7.5 + w, y1)]); a.fill(m, A, 3), a.put(m & ((a.Y - y0) % 3 == 2), A, 1.8); return m
def i_roof(a, A, B, C): roof(a, A, 3, 13, 7.4), a.fill(bx(a, 3, 2, 12, 3), B, 3), a.fill(bx(a, 0, 13, 15, 14), B, 3)
def hut(a, A, B, C, y):
    a.fill(bx(a, 3, y + 5, 12, y + 10), A, 3), a.put(bx(a, 6, y + 7, 9, y + 10), A, 1), a.put(bx(a, 4, y + 6, 5, y + 7) | bx(a, 10, y + 6, 11, y + 7), C, 5), a.fill(bx(a, 10, y - 1, 11, y + 3), A, 2), a.fill(a.poly([(.4, y + 5.4), (7.5, y - 1.4), (14.8, y + 5.4)]), B, 3)
def i_house(a, A, B, C): hut(a, A, B, C, 3.6), a.put(bx(a, 6, 11, 9, 13), A, 1)
def i_wheelhouse(a, A, B, C): hut(a, A, B, C, 1), a.fill(bx(a, 0, 10, 15, 11), A, 2.4), wheels(a, B, C, 12.8, 2.2)
def i_needle(a, A, B, C):
    a.fill(bar(a, (2, 13.6), (12.4, 3.2), .5, 1.2), A, 4), a.dot(11.6, 4, A, 0), a.dot(12.4, 3, A, 0)
    a.put(a.stroke(bez((12, 3.6), (15, 9), (9, 9)), .5)[0] | a.stroke(bez((9, 9), (5, 9), (8.6, 14)), .5)[0], B, 3)
def i_crest(a, A, B, C):
    m = a.poly([(1.6, 1.6), (13.6, 1.6), (13.4, 8), (10.6, 12), (7.5, 14.8), (4.4, 12), (1.8, 8)])
    a.fill(m, A, 3), a.put(erode(m, 2), B, 2.4 + (a.X < 8)), emblem7(a, 4, 3, "crown", C, 4)
def i_mirror(a, A, B, C):
    a.fill(bx(a, 6, 10, 9, 14), B, 3), a.fill(ell(a, 7.5, 5.8, 5.6, 5.6), B, 3), a.put(ell(a, 7.5, 5.8, 4, 4.1), A, 3.4 + (a.X + a.Y < 11)), shine(a, 5, 7, C, 4), a.dot(9, 7, C, 5)
def i_puffbag(a, A, B, C):
    for q in range(10): a.fill(bar(a, (7.5, 9), (7.5 + 6.8 * math.cos(q * .628), 9 + 5.8 * math.sin(q * .628)), 1, .3), B, 3)
    a.fill(ell(a, 7.5, 9, 5.2, 4.6), A, 3), a.fill(a.poly([(5, .6), (10, .6), (8.6, 4.6), (6.4, 4.6)]), A, 3.4), a.fill(bx(a, 6, 4, 9, 4), C, 3), shine(a, 5, 8, A, 3)
def i_stuffing(a, A, B, C):
    i_wool(a, A, A, C)
    for p, q, R in (((3, 13), (6, 8), B), ((9, 12), (12, 7), C), ((8, 6), (11, 2), B)): a.line(p, q, R, 3, False), a.dot(q[0] - 1, q[1] + 1, R, 5), a.dot(q[0], q[1] + 1, R, 4)
def pillow(a): return a.poly([(1, 3.4), (4, 4), (11, 4), (14, 3.4), (13.4, 7.5), (14, 12.6), (11, 12), (4, 12), (1, 12.6), (1.6, 7.5)])
def i_pillowcase(a, A, B, C): a.fill(pillow(a), A, 3), a.put(bx(a, 11, 4, 12, 12), A, np.where(a.X == 11, 1, 2)), a.put(bx(a, 9, 4, 10, 12), B, 3), a.dot(5, 7, C, 4), a.dot(6, 9, C, 4), a.dot(4, 10, C, 4)
def i_border(a, A, B, C):
    m = bx(a, 2, 2, 13, 13) & ~bx(a, 4, 4, 11, 11)
    a.fill(m, A, 3 + (a.X + a.Y) % 2)
    for x in (2, 13):
        for y in (2, 13): a.fill(a.disc(x, y, 1.8), B, 4)
def i_pillow(a, A, B, C):
    m = pillow(a)
    a.fill(m, A, 3), a.put(m & ~erode(m), B, np.where(a.X + a.Y < 15, 4, 3))
    for x, y in ((1.4, 3.4), (13.6, 3.4), (1.4, 12.6), (13.6, 12.6)): a.fill(a.disc(x, y, 1.4), B, 4)
    emblem7(a, 4, 4, "crown", C, 4)
def i_cushion(a, A, B, C):
    m = pillow(a)
    a.fill(m, A, 3), a.put(m & (abs(a.X - a.Y * .87 - .6) < .5) | m & (abs(a.X + a.Y * .87 - 14.4) < .5), A, 1.8), a.put(ell(a, 5.6, 5.6, 2, .7), A, 5), a.fill(a.disc(7.5, 8, 1.5), B, 4)
    for x, y in ((1.6, 5), (13.4, 5), (1.6, 11.6), (13.4, 11.6)): a.fill(a.disc(x, y, 1.2), B, 4)


def i_pumpkin(a, A, B, C):
    a.fill(a.stroke(bez((7.4, 5), (7, 1), (10, 1)), 1)[0], B, 3)
    for x, r in ((2.8, 2.6), (12.2, 2.6), (5.2, 3), (9.8, 3), (7.5, 3)): a.fill(ell(a, x, 9, r, 5.4 - abs(x - 7.5) * .16), A, 3.4 - (x > 9) * .7 + (x < 6) * .4)
def i_shell(a, A, B, C):
    m = ell(a, 7.5, 8, 6.4, 6.6)
    a.fill(m, A, 3), a.put(m & (a.Y < 4), A, 1.8), a.put(m & ((abs(a.X - 7.5) < .6) | (a.Y == 4)), A, 0)
    for x in (4, 11):
        for y in (7, 10): a.put(a.disc(x, y, 1), B, 4 - (x > 8))
    shine(a, 3, 8, C, 3)
def i_peel(a, A, B, C):
    m, t, s = a.stroke(bez((2.4, 4), (5, 15), (13.4, 10.6)), 2.6)
    a.put(m, A, 3), a.put(m & (s > .4), B, np.where(s > 1.6, 5, 4)), a.put(m & (s < 0) & (np.floor(t * 14) % 3 == 0), A, 2), a.put(m & (s > -.5) & (s < .4), A, 2), a.put(m & (s < -1.8), A, 4.6)
def i_bunch(a, A, B, C):
    for x1, y1 in ((2, 13), (5, 14.4), (8, 14.6), (11, 14), (13.6, 12)):
        for x, y in bez((7.5, 4), (7.5 + (x1 - 7.5) * .5, 8), (x1, y1), 9)[2:]: a.dot(x, y, A, 3 - (x1 > 8)), a.dot(x + 1, y - .6, A, 4)
        a.dot(x1, y1, C, 4), a.dot(x1, y1 - 2, C, 3)
    for x in (6, 7.5, 9): a.fill(bar(a, (7.5, 5), (x, .8), .5), A, 2)
    a.fill(bx(a, 5, 4, 10, 5), B, 3)
def i_grower(a, A, B, C):
    a.fill(bar(a, (3.4, 12.4), (9.4, 6.4), 1.3), A, 4)
    for x, y in ((2.2, 11.6), (4, 13.8), (8.4, 5), (10.6, 7.4)): a.fill(a.disc(x, y, 1.7), A, 4)
    a.put(a.stroke(bez((10, 6), (10.4, 3), (13, 2)), .6)[0], B, 3), a.fill(ell(a, 13, 3.6, 1.8, 1.1) | ell(a, 10.4, 2, 1.9, 1.2), B, 4), a.dot(6, 9, C, 5), a.dot(7, 8, C, 5)
def i_beakmask(a, A, B, C):
    a.fill(a.poly([(1, 4), (4, 1), (9, 1.4), (10.4, 5), (14.8, 11.6), (13.6, 12.4), (7, 11), (3, 13.4), (1.4, 9)]), A, 3), a.fill(a.disc(6, 5.4, 2.3), B, 3), a.put(a.disc(6, 5.4, 1.3), C, 4), a.line((8, 9), (12, 11), A, 1, False), a.line((1, 5), (3, 6), B, 3, False), a.dot(10, 8, B, 5), a.dot(4, 11, B, 3)
def i_dish(a, A, B, C): a.fill(ell(a, 7.5, 7.5, 7, 6.6), A, 3.4), a.put(ell(a, 7.5, 7.5, 4.6, 4.2), A, np.where(a.X + a.Y < 13, 2, 4)), a.put(ell(a, 7.5, 7.5, 3.6, 3.2), A, 4), a.put((abs(np.hypot((a.X - 7.5) / 7, (a.Y - 7.5) / 6.6) - .8) < .06) & ((a.X + a.Y) % 3 == 0), B, 3)
def i_fork(a, A, B, C):
    a.fill(bar(a, (2.6, 13), (8, 7.4), 1), B, 3), a.fill(a.poly([(6.4, 6), (9, 3.6), (12, 6.4), (9.4, 9)]), A, 3)
    for x, y in ((7, 5.4), (8.7, 7), (10.4, 8.6)): a.fill(bar(a, (x + .6, y - .6), (x + 4, y - 4.4), .75, .5), A, 4)
def i_spoon(a, A, B, C): a.fill(bar(a, (2, 13.6), (9, 6.4), .8), A, 3), a.fill(a.disc(2.4, 13, 1.2), B, 4), a.fill(a.stroke([(9.6, 5.8), (11.6, 3.6)], 2.7)[0], A, 3), a.put(a.stroke([(9.9, 5.4), (11.3, 3.9)], 1.5)[0], A, np.where(a.X + a.Y < 15, 2, 4.8))
def i_stewpot(a, A, B, C):
    a.fill(a.disc(1.6, 8, 1.4) | a.disc(13.4, 8, 1.4), B, 2.4), a.fill(bx(a, 2, 6, 13, 12) | bx(a, 3, 13, 12, 14), B, 3), a.fill(ell(a, 7.5, 6, 6.2, 2.4), B, 4), a.fill(ell(a, 7.5, 6, 5, 1.7), A, 3), a.dot(5, 6, C, 4), a.dot(9, 5, C, 4), a.dot(8, 7, C, 3)
    for x in (5, 10): a.dot(x, 2, A, 5, True), a.dot(x + 1, 1, A, 5, True), a.dot(x, 0, A, 5, True)
def i_pie(a, A, B, C):
    a.fill(a.poly([(2, 9), (13, 9), (11.4, 13.6), (3.6, 13.6)]), C, 3), a.fill(ell(a, 7.5, 7.6, 7, 4), A, 3), a.put(ell(a, 7.5, 7, 5, 2.6), B, 3)
    for k in (-3, 0, 3): a.put(ell(a, 7.5, 7, 5, 2.6) & (abs(a.X - 7.5 - k) < .6), A, 4)
    a.put(ell(a, 7.5, 7, 5, 2.6) & (a.Y == 7), A, 4)
def i_feast(a, A, B, C):
    a.fill(ell(a, 7.5, 11, 7.2, 3.4), A, 3.4), a.put(ell(a, 7.5, 10.4, 5.4, 2.2), A, 2.4), a.fill(ell(a, 5.6, 8, 3.8, 3), B, 3), a.fill(ell(a, 5.6, 6.6, 2.4, 1), B, 4.6), a.fill(ell(a, 10.8, 8.6, 2.6, 2.2), C, 3), a.fill(bar(a, (13.4, 9), (13.4, 2), .6), A, 3), a.fill(bx(a, 12, 1, 14, 3) & (a.X != 13), A, 4)
    for x, y in ((4, 3), (5, 2), (4, 1), (9, 5), (10, 4), (9, 3)): a.dot(x, y, A, 5, True)


def i_orb(a, A, B, C): a.fill(a.disc(7.5, 7.5, 5.9), A, 3 + (a.dist(5.6, 5.6) < 3.4) - (a.dist(5.6, 5.6) > 7)), a.put(a.dist(5.4, 5.2) < 1.5, C, 5), a.put(ringm(a, 7.5, 7.5, 5, .9) & (a.X + a.Y > 18), C, 4)
def link(a, p, q, w, R, t=3):
    m, n = bar(a, p, q, w), bar(a, p, q, w - 1.4)
    a.fill(m & ~n, R, t)
def i_link(a, A, B, C): link(a, (5, 10), (10, 5), 4.2, A, 3.2), link(a, (5, 10), (10, 5), 3.4, A, 3.6), a.dot(3, 8, C, 3), a.dot(11, 10, C, 3)
def i_chain(a, A, B, C): link(a, (2.8, 12.2), (4.6, 10.4), 2.3, A), link(a, (10.4, 4.6), (12.2, 2.8), 2.3, A), link(a, (6.4, 8.6), (8.6, 6.4), 2.3, B, 3.6)
def i_staple(a, A, B, C):
    a.fill(bx(a, 1, 2, 14, 5), A, 3.4), a.fill(a.poly([(1, 5), (4.4, 5), (4.4, 11), (2.6, 14.8), (1, 11)]) | a.poly([(11, 5), (14.6, 5), (14.6, 11), (13, 14.8), (11, 11)]), A, 3), a.put(bx(a, 2, 3, 12, 3), A, 5)
    for x, y in ((3, 8), (12, 6), (8, 4), (13, 9)): a.dot(x, y, B, 3)
def i_staples(a, A, B, C):
    for k in range(3): x, y = 1 + k * 2, 8 - k * 3; a.fill(bx(a, x, y, x + 8, y + 1), A, 3.6), a.fill(bx(a, x, y, x + 1, y + 6) | bx(a, x + 7, y, x + 8, y + 6), A, 3)
def cube(a, T, L, x=7.5, y=1, w=7, h=7):
    top = a.poly([(x - w, y + w * .5), (x, y), (x + w, y + w * .5), (x, y + w)])
    side = (abs(a.X - x) <= w) & (a.Y >= y + w * .5) & (a.Y <= y + w + h - abs(a.X - x) * .5) & ~top
    a.put(side, L, np.where(a.X < x, 3, 2)), a.fill(top, T, 4); return top, side
def i_seacube(a, A, B, C): top, side = cube(a, A, A, h=6.6); a.put(top & ((a.X + a.Y * 2) % 5 < 1), C, 5), a.fill(ell(a, 5, 9.4, 2, 1.1), B, 4), a.dot(2.6, 9, B, 3), a.dot(10, 8, C, 5), a.dot(12, 9, C, 4), a.dot(10, 11, C, 4)
def i_farmslab(a, A, B, C):
    top, _ = cube(a, A, B, y=4.6, h=3)
    for x, y in ((4, 7), (7, 6), (10, 7), (7, 9)): a.put(bx(a, x, y - 3, x, y), A, 5), a.dot(x + 1, y - 3, C, 4), a.dot(x - 1, y - 2, C, 4)
def i_seaslab(a, A, B, C):
    top, _ = cube(a, A, B, y=4.6, h=3); a.put(top & ((a.X + a.Y * 2) % 6 < 1), A, 5), a.fill(ell(a, 8, 6, 2.6, 1.6), C, 3.6), a.fill(a.poly([(4, 3.6), (6.4, 6), (4, 8)]), C, 3), a.dot(9.4, 5.4, A, 0)
def i_globe(a, A, B, C):
    m = a.disc(7.5, 7, 5.8)
    a.fill(m, A, 3), a.put(m & (noise(rng("globe"), 4, 4) > .54), B, 3 + (a.X + a.Y < 13)), a.put(m & (a.dist(5.6, 5) > 7.6), A, 1.4), a.dot(5, 4, C, 5), a.fill(bx(a, 5, 13, 10, 14), C, 3)
    a.put(ringm(a, 7.5, 7, 7.4, .9) & (a.X + a.Y > 15) & (a.X - a.Y < 9), C, 3)
def i_pebble(a, A, B, C): a.fill(ell(a, 7.5, 8.6, 5.6, 4.8), A, 3), a.put(ell(a, 5.8, 6.8, 2, 1.2), A, 5), a.put(a.stroke(bez((4, 11), (8, 9), (12, 10)), .5)[0], B, 3)
def i_anchor(a, A, B, C):
    a.fill(ringm(a, 7.5, 2.4, 2.4, 1.2), A, 3.4), a.fill(bx(a, 7, 4, 8, 13), A, 3), a.fill(bx(a, 5, 5, 10, 5), B, 3.4), a.fill(a.stroke(bez((2, 10), (3, 14.6), (7.5, 13.6)), 1)[0] | a.stroke(bez((13, 10), (12, 14.6), (7.5, 13.6)), 1)[0], A, 3)
    a.fill(a.poly([(.4, 11.6), (1.4, 8), (4.4, 10.6)]) | a.poly([(14.8, 11.6), (13.8, 8), (10.8, 10.6)]), A, 4), a.dot(7, 9, B, 3), a.dot(5, 13, B, 3), a.dot(12, 12, B, 3)
def i_fin(a, A, B, C):
    m = a.poly([(1.6, 13.4), (4, 5), (13.4, 1), (11.4, 7), (12.4, 13.4)])
    a.fill(m, A, 3)
    for x, y in ((12, 3), (10, 7), (11, 12)): a.line((3, 12), (x, y), B, 4, False)
    a.fill(bx(a, 1, 13, 12, 14), C, 3)
def i_dough(a, A, B, C): a.fill(ell(a, 7.5, 8.4, 6.4, 5), A, 3.4), a.put(ell(a, 7.5, 7.4, 2.6, 1.6), B, 2), a.put(ell(a, 7.5, 7.8, 1.8, 1), C, 3), a.dot(4, 6, A, 5), a.dot(11, 10, B, 3), a.dot(4, 10, B, 3), a.dot(12, 7, B, 3)
def i_puller(a, A, B, C):
    a.fill(bar(a, (2.6, 13.4), (8.6, 7), 1) | bar(a, (6, 14.4), (9.6, 7), 1), B, 3), a.fill(a.disc(9.4, 6.4, 1.9), A, 3.4)
    a.fill(a.stroke(bez((8.4, 6), (5.6, 1), (11, 1)), 1.1, .7)[0] | a.stroke(bez((10.4, 6.6), (15.6, 6.6), (14.2, 2)), 1.1, .7)[0], A, 3), a.dot(9.4, 6.4, C, 5)


def i_cannon(a, A, B, C):
    m, t, s = a.stroke([(3, 11.6), (12.6, 3.4)], 3.4, 2.5)
    a.put(m, A, np.where(s < -1, 4.6, np.where(s > 1.2, 1.8, 3))), a.put(m & ((abs(t - .28) < .05) | (abs(t - .62) < .05) | (t > .93)), B, np.where(s < 0, 4, 2)), a.put(ell(a, 13, 3, 1.4, 1.6), A, 0), a.fill(a.disc(2, 13, 1.3), B, 3)
def i_flare(a, A, B, C):
    a.fill(bar(a, (3, 13), (8, 7.4), 1.7), A, 3), a.put(bar(a, (4, 10), (6.6, 12.4), .7), B, 4)
    for x, y in ((9, 2), (13, 2), (14, 6), (12, 10), (7, 3), (11, 0)): a.line((10.4, 5), (x, y), C, 4)
    a.put(a.disc(10.4, 5, 2.3), C, 4), a.put(a.disc(10.4, 5, 1.2), C, 5)
def i_drumsticks(a, A, B, C):
    for p, q in (((3, 13), (12, 3)), ((12, 13), (3, 3))): a.fill(bar(a, p, q, .9, .7), A, 3), a.fill(a.disc(*q, 1.9), B, 4), a.put(bar(a, p, (p[0] + (q[0] - p[0]) * .2, p[1] - 2), .9), C, 3)
def i_gearbox(a, A, B, C): a.fill(bx(a, 1, 3, 14, 13), A, 3), a.put(bx(a, 3, 5, 12, 11), A, 0), gear(a, 5.8, 8, 3.2, B, 6), gear(a, 10, 8.4, 2.8, C, 6), a.dot(6, 8, A, 0), a.dot(10, 8, A, 0), a.fill(bx(a, 6, 1, 9, 2), A, 3.4)
def keg(a, A, B): m = a.poly([(3, 1.4), (12, 1.4), (13.6, 8), (12, 14.6), (3, 14.6), (1.6, 8)]); a.fill(m, A, 3 - (a.X % 3 == 1) * .8), a.put(m & ((a.Y == 4) | (a.Y == 12)), B, 3 + (a.X < 6)); return m
def i_keg(a, A, B, C):
    keg(a, A, B), a.fill(a.disc(7.5, 8, 2.8), B, 1), emblem7(a, 4, 5, "bone", C, 4), a.put(a.stroke(bez((8, 2), (9, -1), (12, .6)), .5)[0], C, 4)
def i_banner(a, A, B, C):
    a.fill(bx(a, 2, 1, 3, 15), B, 3), a.fill(bx(a, 1, 1, 14, 2), B, 3.4), a.fill(a.poly([(4, 3), (13.6, 3), (13.6, 13.4), (8.8, 11), (4, 13.4)]), A, 3), a.fill(a.poly([(6, 4.4), (11.4, 4.4), (11, 8), (8.7, 10), (6.4, 8)]), C, 3.4), a.put(bx(a, 8, 5, 9, 9), C, 2)
def i_drumshell(a, A, B, C):
    a.fill(bx(a, 1, 4, 14, 13), A, 3), a.fill(ell(a, 7.5, 4, 7, 2.4), B, 4), a.put(ell(a, 7.5, 4, 5.6, 1.6), A, 0), a.fill(bx(a, 1, 12, 14, 13), B, 3)
    for x in (3, 7, 11): a.dot(x, 8, B, 5), a.dot(x + 1, 9, A, 1)
def i_drumhead(a, A, B, C): a.fill(ell(a, 7.5, 7.5, 7, 6), B, 3), a.put(ell(a, 7.5, 7.5, 5.6, 4.6), A, 3.4 + (a.X + a.Y < 13)), a.put(ell(a, 7.5, 7.5, 2, 1.6), A, 2.4), [a.dot(7.5 + 6.2 * math.cos(q * .785), 7.5 + 5.3 * math.sin(q * .785), C, 5) for q in range(8)]
def i_drum(a, A, B, C):
    a.fill(bx(a, 1, 5, 14, 13), A, 3), a.fill(bx(a, 1, 12, 14, 13), B, 3)
    for x in (1, 5, 9): a.line((x, 7), (x + 2, 12), C, 4, False), a.line((x + 2, 12), (x + 4, 7), C, 3, False)
    a.fill(ell(a, 7.5, 5, 7.2, 2.6), B, 3), a.put(ell(a, 7.5, 4.8, 5.8, 1.8), C, 5), a.fill(bar(a, (3, 0), (7, 4), .6) | bar(a, (13, 0), (9, 4), .6), B, 3)
def i_brokenkey(a, A, B, C):
    a.fill(ringm(a, 10.6, 4.4, 3.9, 1.6), A, 3), a.fill(bar(a, (8, 7), (6.6, 8.4), .8), A, 3), a.fill(bar(a, (4.4, 9.4), (2, 12.4), .8), A, 3), a.dot(4, 13, A, 3), a.dot(5, 12, A, 3), a.dot(6, 11, C, 3, True), a.dot(7, 10, C, 4, True), a.dot(4, 8, C, 4, True), a.dot(10.6, 4.4, B, 4)
def i_wings(a, A, B, C):
    for d in (-1, 1):
        for k, (x, y) in enumerate(((7, 1.6), (7.2, 5), (6.4, 8.4), (4.8, 11.4), (3, 13.6))): a.fill(a.stroke(bez((7.5 + d, 4 + k * .5), (7.5 + d * x * .8, y - 1), (7.5 + d * x, y)), 1.2, .6)[0], A, 4 - k * .3)
        a.put(a.stroke(bez((7.5 + d * .6, 4), (7.5 + d * 4, .4), (7.5 + d * 6.6, 1.4)), .7)[0], B, 4)
    a.fill(bx(a, 6, 3, 9, 8), B, 3), a.put(bx(a, 7, 4, 8, 5), C, 5)
def i_doorhandle(a, A, B, C): a.fill(ell(a, 3.6, 7.5, 2.6, 5.8), A, 3), a.fill(a.stroke(bez((4, 6), (9, 2), (13.6, 6.6)), 1.4, 1.1)[0], A, 3.4), a.fill(a.disc(13, 7.4, 1.7), A, 4), a.put(a.disc(3.6, 6, 1.2), B, 3), a.dot(3.6, 10.6, C, 1), a.dot(3.6, 11.6, C, 1)


def facets(a, m, R, x, y): a.fill(m, R, np.where(a.X - x + a.Y - y < -3, 4.6, np.where(a.X - x + a.Y - y > 3, 2, np.where(a.X - x > a.Y - y, 3, 3.6)))); shine(a, x - 2, y - 1, R)
def i_jewel_round(a, A, B, C): a.fill(a.disc(7.5, 7.5, 7), B, 3), facets(a, a.disc(7.5, 7.5, 5), A, 7.5, 7.5), spark(a, 10, 10, C)
def i_jewel_square(a, A, B, C): a.fill(bx(a, 1, 1, 14, 14), B, 3), facets(a, bx(a, 3, 3, 12, 12) & (abs(a.X - 7.5) + abs(a.Y - 7.5) < 8), A, 7.5, 7.5), a.put(bx(a, 6, 6, 9, 9), A, 4), a.dot(6, 6, C, 5)
def i_jewel_drop(a, A, B, C): a.fill(a.disc(7.5, 9.4, 5.6) | a.poly([(3.6, 6), (7.5, -.4), (11.4, 6)]), B, 3), facets(a, a.disc(7.5, 9.4, 3.8) | a.poly([(5, 7), (7.5, 2.4), (10, 7)]), A, 7.5, 9), a.dot(9, 11, C, 5)
def i_ruby(a, A, B, C):
    m = a.poly([(4, 1.6), (11, 1.6), (14.4, 5.6), (7.7, 14.6), (7.3, 14.6), (.8, 5.6)])
    a.fill(m, A, 3), a.put(m & (a.Y < 6), A, np.where(a.X < 5, 4, np.where(a.X < 10, 5, 3.4))), a.put(m & (a.Y >= 6), A, np.where(a.X < 6 - (a.Y - 6) * .1, 3.4, np.where(a.X < 9, 4, 2))), a.put(m & (a.Y == 6), A, 2), shine(a, 5, 4, C)
def i_chalk(a, A, B, C): a.fill(bar(a, (3, 9.6), (9, 2.6), 1.7), A, 3.4), a.fill(bar(a, (6.4, 13), (12.6, 5.6), 1.7), A, 3.4), a.fill(a.disc(9.2, 2.4, 1.3), A, 4.8), a.put(bar(a, (5.4, 11), (8.4, 14), .6) | bar(a, (2.4, 8), (5, 10.4), .6), B, 3), a.dot(3, 13, A, 4), a.dot(13, 12, A, 4)
def i_fish(a, A, B, C):
    m = ell(a, 6.6, 8, 5.4, 3.6)
    a.fill(a.poly([(10.6, 8), (14.8, 4), (14, 8), (14.8, 12.4)]), B, 3), a.fill(a.poly([(5, 5), (8, 2), (9.6, 5.4)]), B, 3), a.fill(m, A, 3), a.put(m & (a.Y > 9), C, 3.6), a.put(m & (a.X > 5) & ((a.X + a.Y % 2 * 2) % 4 == 0) & (a.Y < 10), A, 1.8), a.dot(3, 7, A, 0), a.dot(4, 9, A, 1)
def crownp(a, A, C, x, w, y0, y1): a.fill(a.poly([(x - w, y1), (x - w * .7, y0 + 4), (x, y0), (x + w * .7, y0 + 4), (x + w, y1)]), A, 3), a.fill(a.disc(x, y0 + 1, 1.5), C, 4)
def i_crownpoint(a, A, B, C): crownp(a, A, B, 7.5, 5, 2, 12), a.fill(bx(a, 2, 12, 13, 14), A, 3.4), a.fill(abs(a.X - 7.5) + abs(a.Y - 8.6) < 3, B, np.where(a.X + a.Y < 16, 5, 3)), a.put(bx(a, 3, 13, 12, 13) & (a.X % 3 == 0), C, 4)
def i_crownring(a, A, B, C): a.fill(ell(a, 7.5, 7.5, 7, 4.4), A, 3), a.cut(ell(a, 7.5, 6.6, 4.8, 2.4)), a.put(ell(a, 7.5, 7.5, 7, 4.4) & (a.Y == 10), B, 4), a.dot(7, 10, C, 5), a.dot(8, 10, C, 4), a.dot(3, 9, C, 4), a.dot(12, 9, C, 3)
def i_crown(a, A, B, C):
    a.fill(bx(a, 4, 5, 11, 9), B, 2.4), a.fill(bx(a, 1, 10, 14, 13), A, 3)
    for x, y in ((1.8, 4), (7.5, 1), (13.2, 4)): a.fill(a.poly([(x - 2.6, 10.4), (x, y), (x + 2.6, 10.4)]) & (a.X > .5) & (a.X < 14.5), A, 3.4), a.fill(a.disc(x, y, 1.2), C, 4)
    a.put(bx(a, 1, 13, 14, 13), A, 2)
    for x, R in ((4, B), (7.5, C), (11, B)): a.put(abs(a.X - x) + abs(a.Y - 11.4) < 1.2, R, 4)
def i_throne(a, A, B, C):
    a.fill(bx(a, 4, 1, 11, 9), A, 3), a.put(bx(a, 5, 3, 10, 8), B, 3), a.fill(bx(a, 2, 7, 3, 14) | bx(a, 12, 7, 13, 14), A, 3), a.fill(bx(a, 4, 9, 11, 11), B, 3.6), a.fill(bx(a, 4, 12, 11, 13), A, 2.4)
    for x in (4, 7.5, 11): a.fill(a.disc(x, 1 - (x == 7.5) * .4, 1.1), C, 4)
    for x in (2.5, 12.5): a.fill(a.disc(x, 6.6, 1.1), C, 4)
def i_ribbon(a, A, B, C):
    m, t, s = a.stroke(np.vstack([bez((2, 13), (13, 12), (8, 7), 30), bez((8, 7), (2, 2), (13.4, 2.4), 30)]), 1.6)
    a.fill(m, A, 3 + (np.floor(t * 5) % 2)), a.put(m & (abs(s) < .5), B, 4)
def i_sack(a, A, B, C):
    a.fill(a.poly([(5, 4), (10, 4), (13.6, 8), (13, 14.4), (2, 14.4), (1.4, 8)]), B, 3), a.fill(ell(a, 7.5, 3.4, 4, 2), A, 4), a.put(ell(a, 7.5, 2.6, 2.6, 1.2), A, 5), a.put(bx(a, 4, 5, 11, 5), C, 3), a.put(ell(a, 7.5, 10, 2.6, 2.4), A, 4), a.dot(13, 14, A, 5), a.dot(14, 14, A, 4)
def i_flame(a, A, B, C): flame(a, 7.5, 13.6, 13, A, C), a.put(ell(a, 7.5, 9.6, 2.4, 3.6) & ~ell(a, 7.5, 11, 1.6, 2.4), B, 4)
def i_starfish(a, A, B, C):
    ang = np.arctan2(a.Y - 8, a.X - 7.5)
    m = a.dist(7.5, 8) <= 4.7 - 2.9 * np.cos((ang + math.pi / 2) * 5 + math.pi)
    a.fill(m, A, 3 + (a.dist(7.5, 8) < 2.4)), a.put(a.dist(7.5, 8) < 1.2, B, 5)
    for q in range(5): a.dot(7.5 + 4 * math.cos(q * 1.2566 - math.pi / 2), 8 + 4 * math.sin(q * 1.2566 - math.pi / 2), B, 5)
def i_capsule(a, A, B, C):
    """Colours: lid, lower half, glint."""
    m = a.disc(7.5, 7.5, 6.6)
    a.fill(m, A, 3), a.put(m & (a.Y > 7), B, 3.4 - (a.X + a.Y > 19)), a.put(m & (a.Y == 7), A, 1), a.fill(bx(a, 6, 6, 9, 8), C, 4), shine(a, 4, 5, C, 2)
def cored(name):
    """The heart of a boss: a glowing ball in four claws. Colours: claws, sign, ball."""
    def f(a, A, B, C):
        for x, y in ((1.6, 1.6), (13.4, 1.6), (1.6, 13.4), (13.4, 13.4)): a.fill(bar(a, (x, y), (7.5 + (x - 7.5) * .55, 7.5 + (y - 7.5) * .55), 1.7, .8), A, 3 + (y < 7) - (x > 7) * .5)
        a.fill(a.disc(7.5, 7.5, 5.7), C, 2.4 + (a.X + a.Y < 13) * .8 - (a.X + a.Y > 19) * .8)
        emblem7(a, 4, 4, name, B)
        lined(a)
        for x, y in ((7.5, 0), (15, 7.5), (0, 7.5)): a.dot(x, y, B, 5, True)
    return f


def i_glove(a, A, B, C):
    a.fill(bx(a, 4, 6, 11, 11), A, 3)
    for x, y in ((4, 3), (6, 1), (8, 1), (10, 2)): a.fill(bx(a, x, y, x + 1, 7), A, 3.6)
    a.fill(bar(a, (3.4, 9), (1.6, 6.4), 1), A, 3), a.fill(bx(a, 4, 12, 11, 14), B, 3), a.dot(10, 13, C, 5)
def i_windkey(a, A, B, C):
    for d in (-1, 1): a.fill(ell(a, 7.5 + d * 3.7, 4.4, 3.4, 3.6), A, 3 - (d > 0) * .5), a.cut(ell(a, 7.5 + d * 3.9, 4.4, 1.3, 1.5))
    a.fill(bx(a, 6, 4, 9, 14), A, 3.4), a.put(bx(a, 7, 11, 8, 14), B, 1), a.fill(bx(a, 5, 8, 10, 9), B, 3), a.dot(7, 5, C, 5)
def i_grain(a, A, B, C):
    for x1, y1 in ((3, 3), (7.5, 1), (12, 3)):
        for n, (x, y) in enumerate(bez((7.5, 14), (7.5, 8), (x1, y1), 22)): a.dot(x, y, B if n < 11 else A, 3)
        for k in range(4): y = y1 + k * 1.9; x = x1 + (7.5 - x1) * k * .13; a.dot(x - 1, y, A, 4), a.dot(x + 1, y + .6, A, 2.6), a.dot(x, y, A, 5 - k % 2)
    a.fill(bx(a, 5, 10, 10, 11), C, 3), a.fill(a.poly([(5, 12), (10, 12), (11.6, 14.8), (3.4, 14.8)]), B, 3)
def i_corner(a, A, B, C):
    m = a.poly([(1.6, 1.6), (13.6, 1.6), (13.6, 5), (8.6, 6), (6, 8.6), (5, 13.6), (1.6, 13.6)])
    a.fill(m, A, 3.2)
    for x, y in ((3, 3), (11, 3), (3, 11)): a.put(a.disc(x, y, 1), B, 2), a.dot(x - .4, y - .4, C, 5)
def i_nail(a, A, B, C): a.fill(bar(a, (10.4, 4.6), (2.4, 13), 1.3, .4), A, 3.2), a.fill(bar(a, (8, 1.4), (13.6, 7), 1.4), A, 3.8), a.put(bar(a, (9, 7), (6, 10), .4), B, 5)
def i_tent(a, A, B, C):
    a.fill(a.poly([(.4, 13.6), (6.4, 2), (8.6, 2), (14.8, 13.6)]), A, 3 + (a.X < 6) - (a.X > 10)), a.put(a.poly([(4.4, 13.8), (7.5, 5.6), (10.8, 13.8)]), B, 0), a.fill(a.poly([(7.5, 5.6), (10.8, 13.8), (8.6, 13.8)]), A, 4.4)
    a.fill(bx(a, 7, 0, 8, 2), B, 3), a.fill(bx(a, 0, 13, 15, 14) & ((a.X < 4) | (a.X > 11)), B, 3), a.dot(9, 1, C, 4), a.dot(10, 1, C, 4), a.dot(9, 0, C, 5)
def i_peas(a, A, B, C):
    a.fill(a.stroke(bez((2.4, 4), (4, 13.4), (13.4, 12)), np.r_[np.linspace(1, 3.4, 24), np.linspace(3.4, 1, 24)])[0], A, 2.4)
    for x, y in ((4, 7), (6.4, 9.6), (9.6, 11)): a.fill(a.disc(x, y, 1.9), B, 3.4), a.dot(x - .6, y - .8, C, 5)
    a.put(bar(a, (2.4, 4), (3.4, 1), .6), A, 2)
def i_seeds(a, A, B, C):
    for x, y, q in ((4.4, 4.6, .5), (10.8, 4.4, -.6), (7.4, 10.8, .1)):
        dx, dy = a.X - x, a.Y - y; u, v = dx * math.cos(q) + dy * math.sin(q), dy * math.cos(q) - dx * math.sin(q)
        m = (u / (2.3 + v * .22)) ** 2 + (v / 3.6) ** 2 <= 1
        a.fill(m, A, 3.4), a.put(m & ~erode(m), B, 3), a.dot(x - .6, y, C, 5)
def i_spade(a, A, B, C):
    a.fill(bar(a, (12.4, 2.6), (6.4, 8.6), .8), B, 3), a.fill(bar(a, (10.8, 1.4), (13.8, 4.4), .9), B, 3.4), a.fill(a.poly([(5, 6), (9, 10), (6, 14), (1.4, 14.4), (1.4, 9.6)]), A, 3 + (a.X + a.Y < 15)), a.put(a.disc(3, 12, 1), C, 2), a.dot(6, 11, C, 2)
def i_robin(a, A, B, C):
    a.fill(a.poly([(9, 8), (14.8, 5), (14.4, 8), (10, 12)]), B, 2.4), a.fill(ell(a, 7.4, 8.4, 5, 4.4), B, 3), a.fill(a.disc(5.4, 4.6, 3.4), B, 3.4), a.put(ell(a, 5, 8.6, 3, 3.6), A, 3.4), a.put(ell(a, 7, 11, 3, 1.4), C, 4), a.dot(4.6, 4, B, 0), a.fill(a.poly([(2.6, 4), (.2, 5.4), (2.6, 6)]), C, 2)
    a.line((6, 13), (6, 15), C, 2, False), a.line((9, 13), (9, 15), C, 2, False)
def i_ear(a, A, B, C): a.fill(a.poly([(2, 13.6), (3, 5), (8.6, .8), (10.6, 5), (13.4, 13.6), (8, 14.8)]), A, 3), a.put(a.poly([(4.6, 12.6), (5.6, 6), (8, 3.4), (9, 7), (10.4, 12.6)]), B, 2.6 + (a.X < 7)), a.put(bx(a, 3, 13, 12, 14), A, 2)
def i_hat(a, A, B, C): a.fill(ell(a, 7.5, 11.4, 7.2, 2.6), A, 3), a.fill(a.poly([(3.6, 11), (4.4, 2.6), (7.5, 3.6), (10.6, 2.6), (11.4, 11)]), A, 3.2), a.fill(bx(a, 4, 8, 11, 9), B, 3.4), a.dot(5, 5, C, 4)
def i_plume(a, A, B, C):
    m, t, s = a.stroke(bez((4, 12), (5, 4), (13, 2)), np.r_[np.linspace(1, 3.2, 30), np.linspace(3, .6, 18)])
    a.fill(m, A, 3.4 + (np.floor(t * 16 + abs(s)) % 3 == 0) * -1), a.put(m & (abs(s) < .5), B, 5), a.put(bar(a, (1.6, 14), (4, 11), .5), B, 4), spark(a, 12, 10, C), a.dot(3, 4, C, 5, True)


BLOCKS |= {f"gate_{e}": carved(e) for e in EMBLEMS}
LOOKS += [f"gate_{e}" for e in EMBLEMS]
DRAW = {n[2:]: f for n, f in list(globals().items()) if n.startswith("i_")}
DRAW |= {k + e: f(e) for e in EMBLEMS for k, f in (("key_", keyed), ("seal_", sealed), ("mark_", marked), ("core_", cored))}
DRAW |= {f"weapon_up_{n}": weapon_up(n) for n in range(2, 6)} | {f"armor_up_{n}": armor_up(n) for n in range(2, 6)} | {f"tools_up_{n}": tools_up(n) for n in range(1, 4)}
WORN = {"helmet": "helmet", "chestplate": "chestplate", "leggings": "leggings", "greaves": "boots"}


SHAPES = list(ITEMS) + ["gear", "compass", "horn", "cord"] + list(DRAW) + list(WORN)


def item(shape, colors, seed=0):
    c = cols(colors, *DEFAULT2.get(shape, (-.2,)))
    if shape in ITEMS: return sprite(ITEMS[shape], c).img()
    if shape in WORN: return sprite(ICONS["heavy", WORN[shape]], cols(colors, -.35, "#d9b45a")).img()
    if shape in DRAW:
        a = Art(16)
        DRAW[shape](a, *(ramp(x) for x in cols(colors, -.35, "#f3e2a0")[:3]))
        return a.outline().img()
    a, R = Art(16), [ramp(x) for x in c]
    if shape == "gear":
        gear(a, 7.5, 7.5, 6.4, R[0], 8)
        d = a.dist(7.5, 7.5)
        a.put((d > 3) & (d < 4.2), R[0], np.where(a.X + a.Y < 15, 2, 4))
        a.cut(d < 1.6)
    elif shape == "compass":
        a.fill(a.disc(7.5, 8.5, 6), R[0], 3)
        a.fill((abs(a.X - 7.5) < 1) & (a.Y < 3), R[0], 4)
        a.put(a.disc(7.5, 8.5, 4.4), R[1], 4)
        a.put(a.disc(7.5, 8.5, 4.4) & ~a.disc(8.2, 9.2, 4.4), R[1], 2)
        for x, y in ((7.5, 5), (4, 8.5), (11, 8.5), (7.5, 12)): a.dot(x, y, R[1], 1)
        a.line((10, 6), (8, 8), R[2], 3, False), a.line((10, 7), (8, 9), R[2], 2, False)
        a.line((7, 9), (5, 11), R[1], 1, False)
    elif shape == "horn":
        m, t, s = a.stroke(bez((2.5, 3.5), (3, 13), (12, 10.5)), .7, 3.1)
        a.fill(m, R[0], 3)
        a.put(m & (np.floor(t * 13) % 3 == 0) & (t < .8), R[0], 2)
        a.fill(m & (t > .86), R[1], 3)
        a.fill(m & (t < .1), R[1], 4)
        a.put(a.disc(13, 10, 1.1), R[0], 0)
    elif shape == "cord": cord(a, 7.5, 6, 5, R[0], 1.05, 1.15)
    else: raise KeyError(f"unknown item shape {shape!r}")
    return a.outline().img()


# ---------------------------------------------------------------- weapons

STYLE = {
    "ember": ("#5b4d55", "#b07a4c", "#ff8f2a", "#332a35"), "felt": ("#b8493b", "#a3733f", "#f0b84e", "#dcc9a0"),
    "dream": ("#8d8fdc", "#f4e8c9", "#f2a3b8", "#5c5aa0"), "bone": ("#e9dfc2", "#8a4a34", "#74dcc2", "#6a5240"),
    "moon": ("#d3dcec", "#5a679a", "#fff0a8", "#39406a"), "plate": ("#83919e", "#6e4b34", "#e2632c", "#4a525e"),
    "seraph": ("#efe9df", "#e3b045", "#fff3b0", "#a89c8c"), "state": ("#e6b43a", "#2c7350", "#b6394a", "#7a5a20"),
    "clock": ("#cf9b41", "#5e3f2b", "#3d7397", "#f5ebd0"), "tack": ("#aab6c1", "#2f65ad", "#dc4336", "#eef5fb"),
    "plain": ("#b9c0c7", "#7d5433", "#caa24f", "#55504a"),
}
TYPES = "sword greatsword bow crossbow staff spellbook daggers throwing hammer spear shield catalyst totem".split()


class Style:
    def __init__(s, name, colors, seed):
        d = STYLE[name]
        c = [rgb(x) for x in colors] + [rgb(x) for x in d[len(colors):]]
        if name == "ember" and c[0].mean() > 115:  # cracks only glow in dark metal
            c[2], c[0] = c[0], c[1] if len(colors) > 1 and c[1].mean() < 100 else rgb(d[0])
            c[1] = rgb(d[1])
        s.name, s.g = name, rng(name, seed)
        s.r = [ramp(x) for x in c]
        s.glow = glow(c[2])


def scar(g, m, T, C, amp, seg=(3, 6)):
    """A jagged line along a shape, one pixel wide."""
    lo = math.floor(T[m].min())
    n = int(T[m].max() - lo) + 3
    w, x, d = [], 0, g.choice([-1, 1])
    while len(w) < n:
        for _ in range(int(g.integers(*seg))):
            w.append(x)
            x += d
            if abs(x) > amp: x, d = math.copysign(amp, x), -d
        d = -d
    k = np.clip(np.floor(T - lo), 0, n - 1).astype(int)
    q = C - np.array(w)[k]
    return m & (q >= -1) & (q < 1)


def hot(a, S, m, crack):
    """A glowing crack with a warm edge."""
    p = np.pad(crack, 1)
    near = (p[:-2, 1:-1] | p[2:, 1:-1] | p[1:-1, :-2] | p[1:-1, 2:]) & m & ~crack
    a.put(near, S.glow, 1.2)
    a.put(crack, S.glow, 3.6 + (S.g.random(m.shape) > .45))


def surf(a, S, m, T, C, cut=None, chip=False):
    """Paints a shape in the material of the style. T runs along it, C across it, in half diagonal pixels."""
    if not m.any(): return
    n, r, g = S.name, S.r, S.g
    wide, lo, hi = abs(C[m]).max(), T[m].min(), T[m].max()
    if n == "ember":
        a.fill(m, r[0], 2.6)
        a.put(m & (rim(m) == 0) & (np.floor(T / 3) % 3 == 0) & (C < 0), r[0], 3.2)
        core = erode(m) if wide > 3 and erode(m).any() else m
        k = scar(g, core, T, C, max(1, wide * .45))
        if wide > 4.5: hot(a, S, m, k)
        else: a.put(k & (np.floor(T / 4) % 3 != 2), S.glow, 3 + (np.floor(T / 4) % 3 == 1))
        if wide > 8:
            k = scar(g, erode(m), C, T - (lo + hi) / 2, (hi - lo) * .2)
            hot(a, S, m, k & ((C > 0) | (g.random() < .5)))
    elif n == "felt":
        a.fill(m, r[1], 3)
        a.put(m & (np.floor(C) % 4 == 1) & (np.floor(T / 5) % 3 != 0) & (rim(m) == 0), r[1], 2)
        q = (T + C * .6 - lo) % 17
        w = m & (q < 10)
        a.fill(w, r[0], 3)
        a.put(w & (q < 1.5), r[0], 4.6), a.put(w & (q >= 8.5), r[0], 1)
        a.put(w & (q >= 4) & (q < 5.4) & (np.floor(C / 2) % 2 == 0), r[2], 4)
    elif n == "dream":
        a.fill(m, r[0], 3)
        p, q = (T + C) % 12, (T - C) % 12
        a.put(m & (p >= 2) & (p < 4.1) & (q >= 2) & (q < 8), r[0], 4), a.put(m & (q >= 2) & (q < 4.1) & (p >= 2) & (p < 6), r[0], 4.6)
        a.put(m & ((p < 2) | (q < 2)), r[0], 1.6)
        a.put(m & (p < 2) & (q < 2), r[2], 4)
    elif n == "bone":
        a.fill(m, r[0], 3.6)
        a.put(m & (C > wide * .45), r[0], 2.4)
        k = scar(g, m, T, C, max(1, wide * .35), (5, 9))
        a.put(k & (np.floor(T / 7) % 3 != 1), r[0], 1.2)
        a.put(erode(m) & (g.random(m.shape) < .05), r[3], 2)
    elif n == "moon":
        k = m & ~erode(m)
        a.put(k, r[0], np.where(rim(m) > 0, 5, np.where(rim(m) < 0, 2.6, 4)))
        inner = erode(m, 2)
        a.cut(erode(m))
        a.put(inner & (g.random(m.shape) < .05), S.glow, 4, True)
    elif n == "plate":
        q = (T - lo) % 13
        a.fill(m, r[0], 3 - .7 * (np.floor((T - lo) / 13) % 2))
        a.put(m & (q < 1.5), r[0], .6), a.put(m & (q >= 1.5) & (q < 3), r[0], 4.6)
        if wide > 5.4:
            b = m & (abs(q - 7) <= 1) & (abs(abs(C) - wide + 3.5) <= 1)
            a.put(m & (abs(q - 6) <= 1) & (abs(abs(C - 1) - wide + 3.5) <= 1) & ~b, r[3], 1)
            a.put(b, r[0], 5)
        else:
            a.put(m & (abs(C) < 1) & (q > 3), r[0], 1.6)
            a.put(m & (C < 0) & (C >= -2) & (q > 3), r[0], 4.4)
    elif n == "seraph":
        a.fill(m, r[0], 3.8)
        a.put(scar(g, m, T, C, wide * .8, (6, 11)) & (np.floor(T / 6) % 4 != 0), r[0], 2.4)
        mid = m & (T > lo + (hi - lo) * .25) & (T < lo + (hi - lo) * .8)
        a.put(scar(g, mid, T, C, wide * .4, (2, 5)), r[1], 4)
        a.put(m & (rim(m) < 0), r[1], 2.6)
        if chip:
            t0 = lo + (hi - lo) * .70
            a.cut(m & (np.hypot((T - t0) * .8, C - wide) < wide * .72))
    elif n == "state":
        inner = erode(m, 2 if wide > 9 else 1)
        a.fill(m, r[0], 3, 2)
        a.fill(inner, r[1], 2.6, -1)
        a.put(inner & ((np.floor(T) + 2 * np.floor(C)) % 7 == 0), r[1], 3.4)
        a.put(inner & ((T - lo) % 12 < 2) & (abs(C) <= 1), r[0], 5)
    elif n == "clock":
        a.fill(m, r[0], 3)
        q = T - lo
        a.put(m & (abs(C) < 1) & (wide > 2), r[0], 1.6), a.put(m & (C >= -2) & (C <= -1) & (wide > 2), r[0], 4.6)
        a.put(m & (C > wide * .35) & (q % 6 < 1.1), r[1], 1), a.put(m & (C > 0) & (q % 18 < 1.1), r[1], 1)
    elif n == "tack":
        cut = lo + (hi - lo) * .52 if cut is None else cut
        jag = cut + 2 * (np.floor(C / 2) % 2)
        solid, plan = m & (T < jag), m & (T >= jag)
        a.fill(solid, r[0], 3)
        a.put(solid & (abs(C) < 1) & (wide > 2), r[0], 1.8)
        e = m & ~erode(m)
        a.put(plan, r[1], 2.6)
        a.put(plan & (((T - lo) % 6 < 1.1) | (abs(C) < .8)), r[1], 4)
        open_ = plan & (T > cut + (hi - cut) * .62)
        a.cut(open_ & ~e)
        a.put(plan & e, r[3], 4)
        a.bare |= open_ & e
    else:
        a.fill(m, r[0], 3)
        a.put(m & (abs(C) < 1) & (wide > 2) & (T < hi - 7), r[0], 1.8)
        a.put(m & (C < -1) & (C >= -3) & (wide > 4), r[0], 4.4)


def tack(a, S, x, y, r=1.6):
    a.fill(a.disc(x, y, r), S.r[2], 3)
    a.dot(x - .5, y - .5, S.r[2], 5)


def dial(a, S, x, y, r, teeth=True):
    if teeth: gear(a, x, y, r + .6, S.r[0], max(8, int(r * 1.6)))
    else: a.fill(a.disc(x, y, r), S.r[0], 3)
    f = a.disc(x, y, r - 1.4)
    a.put(f, S.r[3], 4)
    a.put(f & ~a.disc(x + .8, y + .8, r - 1.4), S.r[3], 2.4)
    if r > 5:
        for k in range(12):
            q = k * math.pi / 6
            a.dot(x + (r - 2.4) * math.sin(q), y - (r - 2.4) * math.cos(q), S.r[1], 1 if k % 3 == 0 else 3)
    L = r - 2.4
    if r > 9:
        ring = a.dist(x, y)
        a.put((ring <= r - 1.2) & (ring > r - 2.6), S.r[0], np.where(a.X + a.Y < x + y, 2, 4.4))
        for k in range(12):
            q = k * math.pi / 6
            for j in (3.6, 4.6) + ((5.6,) if k % 3 == 0 else ()): a.dot(x + (r - j) * math.sin(q), y - (r - j) * math.cos(q), S.r[1], 1 if k % 3 == 0 else 2.6)
        a.put((a.dist(x, y + 4.4) <= 2.6) & (a.dist(x, y + 4.4) > 1.5), S.r[0], 3), a.line((x, y + 4.4), (x + 1, y + 3.4), S.r[2], 2, False)
        L = r - 5.4
        a.line((x + 1, y), (x + 1 + L * .5, y - L * .75), S.r[2], 3, False), a.line((x, y + 1), (x - L * .6, y + 1 - L * .15), S.r[1], 2, False)
    a.line((x, y), (x + L * .5, y - L * .75), S.r[2], 2, False)
    a.line((x, y), (x - L * .6, y - L * .15), S.r[1], 0, False)
    a.dot(x, y, S.glow, 3)


def star(a, x, y, R, big=True):
    for i, j, t in ((0, 0, 5), (0, -1, 4), (-1, 0, 4), (1, 0, 3), (0, 1, 3)) + (((0, -2, 3), (0, 2, 2), (-2, 0, 3), (2, 0, 2)) if big else ()): a.dot(x + i, y + j, R, t)


def flag(a, S, x, y, n=9, w=4):
    """A strip of cloth with a forked end that hangs from a point."""
    x, y = round(x), round(y)
    r = a.Y - y
    q = a.X - x - (r > n * .5)
    m = (q >= 0) & (q < w) & (r >= 0) & (r <= n) & ~((r > n - 3) & (abs(q - (w - 1) / 2) < (r - n + 3) * .7))
    a.fill(m, S.r[2], 3)
    a.put(m & (r == 0), S.r[3], 2)
    a.put(m & (r == 3) & (q < w - 1), S.r[2], 5)


def ribbon(a, S, p, q, r, i=0, w=1.6):
    m, t, _ = a.stroke(bez(p, q, r), w, w * .5)
    a.fill(m, S.r[i], 3)
    a.put(m & (np.floor(t * 9) % 4 == 3), S.r[i], 2)


def feathers(a, S, base, tips, R=None, w=1.9):
    for (mx, my), (tx, ty) in tips:
        m, t, c = a.stroke(bez(base, (mx, my), (tx, ty)), np.interp(np.linspace(0, 1, 48), [0, .5, .85, 1], [.7, w, w * .9, .4]))
        a.fill(m, S.r[1] if R is None else R, 3.4)
        a.put(m & (abs(c) < .5) & (t < .85), S.r[1] if R is None else R, 2)


def emblem(a, S, x, y, r):
    """The sign of a family: head of staffs and catalysts, crest of books, shields and totems. Works from r=3 to r=11."""
    n, R, g = S.name, S.r, S.g
    d = a.dist(x, y)
    if n == "ember":
        for k in range(8 if r > 4 else 4):
            q = k * math.pi / (4 if r > 4 else 2) + (math.pi / 4 if r <= 4 else math.pi / 8)
            m, t, _ = a.stroke(np.linspace((x + r * .55 * math.cos(q), y + r * .55 * math.sin(q)), (x + r * 1.05 * math.cos(q), y + r * 1.05 * math.sin(q)), 12), max(.9, r * .17), .5)
            a.fill(m, R[0] if k % 2 else R[1], 3)
        ring = (d <= r * .82) & (d > r * .5)
        a.fill(ring, R[0], 2.8)
        core = d <= r * .55
        a.put(core, S.glow, 5.4 - 2.6 * a.dist(x - r * .12, y - r * .12) / (r * .55))
        if r > 6:
            for k in range(4):
                q = k * math.pi / 2 + .4
                m, *_ = a.stroke(np.linspace((x + r * .66 * math.cos(q), y + r * .66 * math.sin(q)), (x + r * .3 * math.cos(q + .5), y + r * .3 * math.sin(q + .5)), 10), .8, .4)
                a.put(m, R[3], 1.6)
            for k in range(8):
                q = k * math.pi / 4
                a.dot(x + r * .7 * math.cos(q), y + r * .7 * math.sin(q), S.glow, 3)
    elif n == "felt":
        w, top = r * .72, y - r * .15
        body = (abs(a.X - x) <= w * .82) & (a.Y >= top) & (a.Y <= y + r * .7)
        a.fill(body, R[1], 3)
        a.put(body & (np.floor(a.Y - y) % 3 == 0) & (rim(body) == 0), R[1], 2)
        roof = (a.Y <= top + .8) & (a.Y >= y - r) & (abs(a.X - x) <= (a.Y - (y - r)) / max(top + .8 - y + r, 1) * r * 1.05 + .6)
        a.fill(roof, R[0], 3)
        a.put(roof & (a.Y > top - .4) & (np.floor(a.X - x + 40) % 3 == 0), R[2], 4)
        s = max(1, round(r * .22))
        win = (abs(a.X - x) <= s) & (abs(a.Y - (y + r * .25)) <= s)
        a.put(win, S.glow, 4)
        if r > 5: a.put(win & ((abs(a.X - x) < .6) | (abs(a.Y - y - r * .25) < .6)), R[1], 1)
        if r > 5:
            for q in (-1, 1):
                m, *_ = a.stroke(np.linspace((x + q * w * .5, y + r * .7), (x + q * w * .75, y + r * 1.05), 8), 1.1)
                a.fill(m, R[3], 3)
            a.fill((abs(a.X - x - w * .4) <= 1) & (a.Y < y - r * .5) & (a.Y > y - r * 1.05), R[3], 2)
    elif n == "dream":
        m = (d <= r) & (a.dist(x + r * .42, y - r * .28) > r * .72)
        surf(a, S, m, (a.Y - y) * 1.41 + 40, (a.X - x) * 1.41)
        star(a, x + r * .42, y - r * .25, S.glow, r > 5)
    elif n == "bone":
        if r > 4.5:
            for q in (-1, 1):
                m, *_ = a.stroke(bez((x + q * r * .45, y - r * .35), (x + q * r * 1.25, y - r * .3), (x + q * r * .95, y - r * 1.1)), r * .17, .5)
                a.fill(m, R[1] if r < 8 else R[0], 3)
        skull = (np.hypot(a.X - x, (a.Y - y + r * .2) * 1.05) <= r * .72) | ((abs(a.X - x) <= r * .42) & (a.Y >= y) & (a.Y <= y + r * .82))
        a.fill(skull, R[0], 3.6)
        a.put(skull & (a.X > x + r * .4) & (rim(skull) == 0), R[0], 2.4)
        for q in (-1, 1):
            e = a.dist(x + q * r * .33, y - r * .08) <= max(.75, r * .22)
            a.put(e, R[3], 0)
            a.dot(x + q * r * .33, y - r * .08, S.glow, 3)
            if r > 7: a.dot(x + q * r * .33 + 1, y - r * .08, S.glow, 3), a.dot(x + q * r * .33, y - r * .08 - 1, S.glow, 4)
        if r > 4: a.put(skull & (a.Y > y + r * .5) & (np.floor(a.X - x + 40) % 2 == 0), R[3], 1)
        if r > 7: a.put(skull & (abs(a.X - x) < 1) & (abs(a.Y - y - r * .28) < 1), R[3], 1)
    elif n == "moon":
        q = np.arctan2(a.Y - y, a.X - x)
        a.put((abs(d - r) <= .62) & ~((q > -1.3) & (q < -.35)), R[0], np.where(a.X + a.Y < x + y, 5, 3))
        if r > 4: a.put((abs(d - r * .68) <= .6) & ~((q > 1.7) & (q < 2.8)), R[0], np.where(a.X + a.Y < x + y, 4, 2))
        s = max(1.2, r * .34)
        a.put(d <= s, S.glow, np.where(a.dist(x - s * .4, y - s * .4) < s * .8, 5, 3.6))
        a.dot(x + r * .72, y - r * .72, S.glow, 5)
        if s > 2: a.dot(x + 1, y + 1, S.glow, 2), a.dot(x - 1, y, S.glow, 3)
    elif n == "plate":
        q, w = (a.Y - y) / r, abs(a.X - x) / r
        m = (q >= -.95) & (q <= 1) & (w <= np.where(q < .1, .82, .82 * np.sqrt(np.clip(1 - ((q - .1) / .95) ** 2, 0, 1))))
        if r > 5: flag(a, S, x + r * .45, y - r * .2, int(r * 1.5), 5 if r > 7 else 3)
        a.fill(m, R[0], 3)
        a.put(m & (abs(a.X - x) < .6), R[0], 4.6)
        a.put(m & (abs(a.Y - y + r * .3) < .6), R[3], 2)
        for i in (-1, 1):
            for j in (-.65, .1): a.dot(x + i * r * .5, y + j * r, R[0], 5), a.dot(x + i * r * .5 + 1, y + j * r + 1, R[3], 1)
        chev = m & (abs((a.Y - y) - r * .35 + abs(a.X - x) * .8 - r * .1) < max(.8, r * .13))
        a.put(chev, R[2], 3.4)
    elif n == "seraph":
        for k, (mx, my, tx, ty) in enumerate(((-.9, -.6, -1.25, -1), (-.9, -.1, -1.3, -.35), (-.7, .4, -1.05, .3), (.9, -.6, 1.25, -1), (.9, -.1, 1.0, -.2))):
            feathers(a, S, (x + math.copysign(r * .2, mx), y + r * .25), [((x + mx * r, y + my * r), (x + tx * r, y + ty * r))], w=max(.9, r * .2))
        drop = np.hypot((a.X - x) / .42, np.where(a.Y > y, (a.Y - y) / .95, (a.Y - y) / .75)) <= r
        a.fill(drop, R[0], 3.8)
        k = scar(g, drop, (a.Y - y) + 40, a.X - x, max(1, r * .2), (2, 4))
        a.put(k & (r > 4), R[1], 4)
        e = np.hypot((a.X - x) / 1.0, (a.Y - (y - r * .98)) / .42)
        a.put((e <= max(2, r * .5)) & (e > max(2, r * .5) - 1.1), S.glow, 4)
    elif n == "state":
        a.fill(d <= r * .78, R[1], 3)
        a.put(d <= r * .22, R[1], 4)
        a.put(a.disc(x - r * .3, y - r * .3, r * .22), R[1], 5)
        a.fill((d <= r * .8) & (abs(a.Y - y - r * .1 - .02 * (a.X - x) ** 2 / max(r, 1)) <= max(.6, r * .13)), R[0], 3.6)
        a.fill((d <= r * .8) & (abs(a.X - x) <= max(.5, r * .1)) & (a.Y < y), R[0], 3.6)
        base = y - r * .7
        crown = (a.Y <= base) & (a.Y >= base - r * .55) & (abs(a.X - x) <= r * .62) & (a.Y >= base - r * .2 - r * .38 * abs(np.cos((a.X - x) / (r * .62) * math.pi)))
        a.fill(crown, R[0], 3.6)
        a.dot(x, base - r * .12, R[2], 4)
        if r > 6: a.dot(x - r * .4, base - r * .12, R[2], 4), a.dot(x + r * .4, base - r * .12, R[2], 3)
    elif n == "clock": dial(a, S, x, y, r)
    elif n == "tack":
        half = a.X - a.Y * .25 < x - y * .25
        a.fill((d <= r * .9) & half, R[0], 3)
        a.put((d <= r * .55) & half, R[0], 4)
        plan = (d <= r * .9) & ~half
        a.put(plan, R[1], 2.6), a.put(plan & ((np.floor(a.X) % 3 == 0) | (np.floor(a.Y) % 3 == 0)) & (r > 4), R[1], 3.6)
        a.put((abs(d - r * .9) <= .6) & ~half, R[3], 4)
        a.line((x, y), (x + r * 1.15, y - r * .6), R[3], 4)
        if r > 5: a.line((x + r * .3, y - r * 1.05), (x + r * .3, y + r * 1.05), R[3], 4, dash=2)
        tack(a, S, x - r * .05, y, max(1, r * .24))
    else:
        for q in (-1, 1):
            m, *_ = a.stroke(bez((x, y + r), (x + q * r * 1.5, y + r * .4), (x + q * r * .5, y - r * .8)), max(.8, r * .16), .7)
            a.fill(m, R[1], 3)
        m = abs(a.X - x) / .55 + abs(a.Y - y + r * .1) / .85 <= r
        a.fill(m, S.glow, 3)
        a.put(m & (a.X < x) & (a.Y < y), S.glow, 4)


# Half width of a blade on its lit and its dark side, for t = 0 (guard) .. 1 (tip)
TWINE = ramp("#cfc6b4")


def _p(*p): return lambda t: np.interp(t, p[::2], p[1::2])
def _eye(t): return 1.45 * np.sqrt(np.clip(1 - ((t - .56) / .15) ** 2, 0, 1))


BLADE = {
    "plain": (_p(0, 1, .84, 1, 1, .1),) * 2,
    "ember": (_p(0, .75, .2, .95, .21, .65, .5, 1, .51, .75, .8, 1.1, 1, .7), _p(0, .9, .3, 1.1, .31, 1.45, .38, .85, .62, 1.05, .63, 1.5, .72, .95, .94, 1.35, 1, .1)),
    "felt": (_p(0, .75, .75, 1.05, .94, .95, 1, .4),) * 2,
    "dream": (lambda t: (.72 + .45 * abs(np.sin(t * math.pi * 4)) ** .8) * np.sqrt(np.clip(1 - ((t - .88) / .125).clip(0) ** 2, 0, 1)),) * 2,
    "bone": (_p(0, .7, .5, 1.0, .85, .75, 1, .1), lambda t: np.where(t < .1, .8, np.where(t > .9, _p(.9, .7, 1, .0)(t), .55 + 1.0 * ((t * 5.6 + .2) % 1)))),
    "moon": (_p(0, .25, .2, .85, .55, 1.25, .85, .7, 1, 0),) * 2,
    "plate": (_p(0, 1.3, .3, 1.3, .301, .98, .6, .98, .601, .7, .86, .7, 1, 0), _p(0, 1.3, .22, 1.3, .221, .98, .5, .98, .501, .7, .86, .7, 1, 0)),
    "seraph": (_p(0, .55, .25, .6, .5, .9, .72, 1.2, 1, 0),) * 2,
    "state": (_p(0, .85, .1, .62, .66, .5, .69, .5, .81, 1.3, 1, 0),) * 2,
    "clock": (lambda t: np.maximum(np.maximum(_p(0, .55, .72, .4, .721, 0)(t), _eye(t)), _p(0, 0, .7, 0, .701, .45, .78, 1.25, 1, 0)(t)),) * 2,
    "tack": (_p(0, 1, .84, 1, 1, .1),) * 2,
}


def blade(a, S, u0, u1, w, v=0.0, chip=True, sharp=9.0):
    t = (a.U - u0) / (u1 - u0)
    bend = 1.6 * np.sin(np.clip(t, 0, 1) * math.pi) * (S.name == "bone") * (w > 2.5)
    C = a.V - v + np.rint(bend)
    leaf = S.name == "clock" and sharp < 5
    l, r = BLADE["seraph" if leaf else S.name]
    m = (t >= 0) & (t <= 1) & (C >= -l(t) * w) & (C <= r(t) * w) & (abs(a.V) <= 60 - a.U) & (abs(C) <= (u1 - a.U) * sharp + .5)
    if S.name == "clock" and not leaf: m &= ~(np.hypot((t - .56) * (u1 - u0), C) < w * .8)
    surf(a, S, m, a.U, C, chip=chip)
    if S.name == "moon" and w > 3:
        x, y = a.P(u0 + (u1 - u0) * .55, v)
        a.put(a.disc(x, y, 1.2), S.glow, 5, True)
    if S.name == "tack": tack(a, S, *a.P(u0 + (u1 - u0) * .5, v - w * .5), 1.2)
    if S.name == "ember" and w > 4:
        for t0 in (.12, .42): a.dot(*a.P(u0 + (u1 - u0) * t0, v - 1), S.r[1], 5)
    return m


def grip(a, S, u0, u1, w=1, v=0.0):
    n, r = S.name, S.r
    U, V = a.U, a.V - v
    m = (U >= u0) & (U <= u1) & (abs(V) <= w)
    q = np.floor(U + V * .5) % 6
    if n == "bone":
        m = (U >= u0) & (U <= u1) & (abs(V) <= w + (np.floor(U - u0) % 5 < 2))
        a.fill(m, r[1], 2.8), a.put(m & (np.floor(U - u0) % 5 < 1), r[0], 3)
    elif n == "seraph": a.fill(m, r[0], 3.4), a.put(m & (q < 2), r[1], 3.6)
    elif n == "state": a.fill(m, r[1], 3), a.put(m & (np.floor(U - u0) % 7 < 2), r[0], 4)
    elif n == "moon": a.fill(m, r[1], 3), a.put(m & (q < 2), r[0], 4)
    elif n == "felt": a.fill(m, r[3], 3), a.put(m & (q < 2), r[3], 1.4), a.put(m & (q >= 4), r[3], 4)
    elif n == "dream": a.fill(m, r[1], 3), a.put(m & (q < 2), r[2], 3)
    elif n == "ember": a.fill(m, r[3], 3), a.put(m & (q < 2), r[1], 3)
    else: a.fill(m, r[1], 3), a.put(m & (q < 2), r[1], 1.4), a.put(m & (q >= 3) & (q < 4) & (V < 0), r[1], 4.4)


def pommel(a, S, u, r=2.0, v=0.0):
    n, R = S.name, S.r
    x, y = a.P(u, v)
    if n == "bone":
        a.fill(a.disc(x - r * .7, y - .2, r * .8) | a.disc(x + .3, y + r * .8, r * .8), R[0], 3.4)
    elif n == "clock": gear(a, x, y, r + .4, R[0], 6), a.dot(x, y, R[1], 0)
    elif n == "moon": a.put((a.dist(x, y) <= r + .3) & (a.dist(x, y) > r - .8), R[0], 4)
    elif n == "dream":
        a.fill(a.disc(x, y, r), R[2], 3.4), a.dot(x - 1, y - 1, R[2], 5)
    elif n == "felt": a.fill(a.disc(x, y, r), R[3], 2.6), a.dot(x, y, R[0], 3)
    elif n == "seraph": a.fill(a.disc(x, y, r), R[1], 3.4), a.dot(x - .5, y - .5, S.glow, 5)
    elif n == "state": a.fill(a.disc(x, y, r), R[0], 3.4), a.dot(x, y, R[2], 4), a.dot(x - 1, y, R[2], 5)
    elif n == "ember": a.fill((abs(a.X - x) <= r) & (abs(a.Y - y) <= r), R[0], 3), a.dot(x, y, S.glow, 4), a.dot(x - 1, y, S.glow, 3)
    elif n == "tack": tack(a, S, x, y, r)
    elif n == "plate": a.fill((abs(a.X - x) + abs(a.Y - y) <= r + 1), R[0], 3), a.dot(x, y, R[3], 1)
    else: a.fill(a.disc(x, y, r), R[2], 3)


def guard(a, S, u, s, v=0.0):
    """The cross piece. s is its half length across the blade."""
    n, R, U, V = S.name, S.r, a.U, a.V - v
    at = lambda q, p: a.P(q, p + v)
    if n == "ember":
        surf(a, S, (abs(V) <= s) & (abs(U - u) <= 2), V + 40, U - u)
        a.fill((abs(V) >= s - 3) & (abs(V) <= s + 1) & (U >= u - 3) & (U <= u + 4), R[1], 3)
        for q in (-1, 1): a.dot(*at(u, q * (s - 1)), S.glow, 4)
    elif n == "felt":
        a.fill((abs(V) <= s) & (abs(U - u) <= 1.5), R[1], 3)
        ribbon(a, S, at(u, s - 2), at(u - 4, s + 6), at(u - (12 if s > 5 else 8), s + 4), 0, 1.6 if s > 5 else 1)
        if s > 5: ribbon(a, S, at(u, s - 2), at(u + 3, s + 4), at(u - 3, s + 9), 2, 1.1)
        m = (abs(V) <= 3) & (abs(U - u) <= 2)
        a.fill(m, R[3], 3), a.put(m & (np.floor(U + V) % 4 < 1.5), R[3], 1.4)
    elif n == "dream":
        r = s * .66
        x, y = at(u + 2, 0)
        X, Y = at(u + 2 + r * .95, 0)
        m = (a.dist(x, y) <= r) & (a.dist(X, Y) > r * .92)
        a.fill(m, R[1], 3.4)
        for q in (-1, 1): a.fill(a.disc(*at(u + 4 + r * .75, q * r * 1.18), 1.1), R[2], 4)
        a.fill(a.disc(*at(u - 1, 0), 1.2), R[2], 3)
    elif n == "bone":
        for q in (-1, 1):
            m, *_ = a.stroke(bez(at(u, 0), at(u - 3, q * s * 1.25), at(u + s * .95, q * s)), max(1.2, s * .16), .5)
            a.fill(m, R[0], 3.4)
            if s > 6:
                m, *_ = a.stroke(bez(at(u - 3, 0), at(u - 6, q * s * .8), at(u + 1, q * s * .85)), 1.1, .5)
                a.fill(m, R[0], 2.8)
        a.fill(a.disc(*at(u, 0), 1.7), R[1], 3)
    elif n == "moon":
        r = s * .72
        x, y = at(u - r * .9, 0)
        a.put((abs(a.dist(x, y) - r) <= .62) & (U > u - r * .8), R[0], np.where(V < 0, 5, 3))
        for q in (-1, 1): a.put(a.disc(*at(u - r * .75, q * (r * 1.4)), .8), S.glow, 5)
    elif n == "plate":
        if s > 5: flag(a, S, *at(u + 5, 5), 9, 4)
        m = (abs(V) <= s) & (abs(U - u) <= 3.4 - 1.8 * abs(V) / s)
        a.fill(m, R[0], 3), a.put(m & (abs(abs(V) - s * .5) <= 1), R[0], 1.2)
        for q in (-1, 1): a.dot(*at(u, q * (s - 2)), R[0], 5)
        a.dot(*at(u, 0), R[2], 4)
    elif n == "seraph":
        for q in (-1, 1):
            L = s * 1.5
            tips = [(at(u - 1 + L * .35 * math.cos(z + .5), q * L * .7 * math.sin(z + .5)), at(u + L * k * math.cos(z), q * L * k * math.sin(z))) for z, k in (((.62, 1.15), (1.08, 1), (1.6, .8)) if s > 5 else ((.9, 1),))]
            feathers(a, S, at(u - 1, q), tips[:2] if q > 0 and s > 5 else tips, w=1.0 + s * .045)
        a.fill(a.disc(*at(u, 0), 1.8), R[1], 3.6), a.dot(*at(u, -1), S.glow, 5)
    elif n == "state":
        a.fill((abs(V) <= s) & (abs(U - u) <= 1.5), R[0], 3.4)
        for q in (-1, -.5, .5, 1):
            h = 6 if abs(q) == 1 else 4
            a.fill((abs(V - q * s) <= (u + h - U) * .45 + .5) & (U > u) & (U <= u + h), R[0], 3.6)
        for q in (-1, 1): a.fill(a.disc(*at(u + 7, q * s), 1.1), R[2], 3.6)
        a.fill(a.disc(*at(u, 0), 1.3), R[2], 3.6)
    elif n == "clock": dial(a, S, *at(u, 0), max(3.2, s * .56))
    elif n == "tack":
        m = (abs(V) <= s) & (abs(U - u) <= 2)
        a.fill(m & (V <= 0), R[0], 3)
        p = m & (V > 0)
        a.put(p, R[1], 2.6), a.put(p & ~erode(m), R[3], 4)
        a.line(at(u, s), at(u, s + 5), R[3], 4)
        tack(a, S, *at(u, 0), 1.7)
    else: a.fill((abs(V) <= s) & (abs(U - u) <= 1.5), R[2], 3), a.fill(a.disc(*at(u, 0), 1.4), R[2], 3.6)


def shaft(a, S, u0, u1, w=1):
    n, R, U, V = S.name, S.r, a.U, a.V
    t = (U - u0) / (u1 - u0)
    on = (U >= u0) & (U <= u1)
    k = np.floor(U - u0)
    if n == "ember":
        m = on & (abs(V) <= w)
        a.fill(m, R[0], 2.8)
        a.put(m & (V == np.where(U % 2 == 0, 0, 1)) & (k % 13 > 5), S.glow, 3.4)
        a.fill(on & (abs(V) <= w + 1) & (k % 13 < 3), R[1], 3)
    elif n == "felt":
        c = np.rint(1.5 * np.sin(t * 7))
        m = on & (abs(V - c) <= w)
        a.fill(m, R[1], 3)
        a.fill(on & (abs(V - c) <= w + .5) & (k % 15 < 7), R[0], 3), a.put(m & (k % 15 == 3), R[2], 4)
    elif n == "dream":
        m = on & (abs(V) <= w + 1.2 * (abs(np.sin(k * math.pi / 9)) > .75))
        a.fill(m, R[1], 3), a.put(m & (k % 9 == 0), R[0], 2), a.put(on & (k % 18 > 12) & (abs(V) <= w), R[0], 3)
    elif n == "bone":
        m = on & (abs(V) <= w + 1.5 * (k % 7 < 3))
        a.fill(m, R[0], 3.4), a.put(m & (k % 7 == 3), R[0], 1.2), a.put(on & (abs(V) <= w) & (t < .35) & (k % 7 > 3), R[1], 3)
    elif n == "moon":
        for q in (0, math.pi):
            c = 2.4 * np.sin(t * 9.4 + q)
            m = on & (abs(V - c) <= 1)
            a.put(m, R[0], np.where(np.cos(t * 9.4 + q) > 0, 5, 3))
        a.fill(on & (t < .3) & (abs(V) <= w), R[1], 3)
    elif n == "plate":
        m = on & (abs(V) <= w)
        a.fill(m, R[1], 3), a.fill(on & (abs(V) <= w + 1) & ((k % 17 < 6)), R[0], 3), a.put(m & (k % 17 == 3), R[0], 5)
    elif n == "seraph":
        m = on & (abs(V) <= w)
        a.fill(m, R[0], 3.6), a.put(m & (np.floor(U + V) % 9 < 2), R[0], 2.4), a.fill(on & (abs(V) <= w + 1) & (k % 14 < 3), R[1], 3.4)
    elif n == "state":
        m = on & (abs(V) <= w)
        a.fill(m, R[0], 3.4), a.put(m & (t > .12) & (t < .42), R[1], 3 + rim(m)), a.fill(on & (abs(V) <= w + 1) & ((k % 12 == 0) | (k % 12 == 1)), R[0], 4)
    elif n == "clock":
        m = on & (abs(V) <= w)
        a.fill(m, R[0], 3), a.put(on & (V > w) & (V <= w + 2) & (k % 4 < 2) & (t > .3), R[0], 2), a.put(m & (t < .3), R[1], 3 + rim(m)), a.put(m & (k % 10 == 0), R[1], 1)
    elif n == "tack": surf(a, S, on & (abs(V) <= w), U, V, cut=u0 + (u1 - u0) * .6)
    else: a.fill(on & (abs(V) <= w), R[1], 3), a.put(on & (abs(V) <= w) & (np.floor(U + V) % 7 < 1.5), R[1], 1.6)


def w_sword(a, S):
    grip(a, S, 7, 17)
    blade(a, S, 19, 60, 3.3)
    guard(a, S, 19, 8)
    pommel(a, S, 5)


def w_greatsword(a, S):
    grip(a, S, 5, 17)
    blade(a, S, 17, 60, 5.6 if S.name not in ("clock", "state") else 6)
    guard(a, S, 18, 11)
    pommel(a, S, 4, 2.2)
    if S.name == "ember":
        m = (abs(a.V) <= 1.5) & (a.U > 26) & (a.U < 44)
        a.put(m, S.glow, 3.4 + (a.V < 0))


def w_daggers(a, S):
    for v, k in ((-10, 9), (9, 0)):
        grip(a, S, 11 + k, 19 + k, 1, v)
        blade(a, S, 21 + k, 44 + k, 2.6, v)
        guard(a, S, 21 + k, 4.5, v)
        pommel(a, S, 10 + k, 1.4, v)


def w_spear(a, S):
    shaft(a, S, 2, 40)
    blade(a, S, 37, 60, 5.2, sharp=.5)
    guard(a, S, 36, 5)


def w_staff(a, S):
    shaft(a, S, 2, 44)
    x, y = a.P(47, 0)
    if S.name == "felt":
        m, t, _ = a.stroke(bez(a.P(40, 0), a.P(60, -14), a.P(57, 6)), 1.5, 1)
        a.fill(m, S.r[1], 3)
        a.line(a.P(57, 6), (26.5, 9), S.r[3], 4, False)
        emblem(a, S, 25, 13, 5)
        ribbon(a, S, a.P(42, 0), a.P(38, 9), a.P(30, 8), 0)
    else: emblem(a, S, x + .5, y - .5, 6.4)


def w_catalyst(a, S):
    grip(a, S, 3, 20, 1.5 if S.name != "moon" else 1)
    pommel(a, S, 4)
    x, y = a.P(37, 0)
    a.fill((abs(a.V) <= 4) & (a.U >= 18) & (a.U <= 21), S.r[0], 3)
    emblem(a, S, x + .5, y - .5, 9 if S.name != "seraph" else 8.6)


HEAD = {
    "ember": lambda q: .72 + .42 * abs(q) ** 2.5, "felt": lambda q: 1.08 - .25 * q * q, "dream": lambda q: np.where(abs(q) > .74, .5 + .5 * (abs(q) > .84), 1.2 - .3 * abs(q / .74) ** 4),
    "bone": lambda q: np.where(abs(q) > .55, 1.12, .62), "plate": lambda q: np.where(abs(q) < .3, 1.2, np.where(abs(q) < .72, .85, 1.1)),
    "seraph": lambda q: np.interp(q, [-1, -.8, -.3, .4, .8, 1], [.3, .75, .85, .95, 1.25, 1.3]), "state": lambda q: np.where((abs(q) < .14) | (abs(q) > .84), 1.12, .84),
    "tack": lambda q: 0 * q + 1, "plain": lambda q: 0 * q + 1,
}


def w_hammer(a, S):
    n, u, s, th = S.name, 44, 12, 5.4
    shaft(a, S, 2, 42)
    q = a.V / s
    if n == "moon":
        x, y = a.P(41, 0)
        m = (a.dist(x, y) <= 9.6) & (a.dist(*a.P(33, 0)) > 8.4) & (a.U > 34)
        surf(a, S, m, a.V + 40, a.U - u)
        a.put(a.disc(*a.P(33, 0), 2.1), S.glow, np.where(a.V < 0, 5, 3.6))
        return
    if n == "clock":
        for k in (-1, 1): a.fill((abs(a.V - k * 11) <= 2) & (abs(a.U - u) <= 5), S.r[1], 3)
        a.fill((abs(a.V) <= 10) & (abs(a.U - u) <= 3), S.r[0], 2.6)
        dial(a, S, *a.P(u, 0), 6.4)
        return
    m = (abs(q) <= 1) & (abs(a.U - u) <= th * HEAD[n](q))
    if n == "bone": m &= ~((abs(q) > .8) & (abs(a.U - u) < 1.5))
    surf(a, S, m, a.V + 40, a.U - u, chip=True)
    if n == "ember":
        a.put(m & (abs(a.V) >= s - 1.5), S.glow, np.where(a.V < 0, 5, 3.4))
        for k in (-6, 6): a.fill(m & (abs(a.V - k) <= 1), S.r[1], 3)
    elif n == "dream":
        a.fill(m & (abs(abs(q) - .79) < .09), S.r[2], 3.4)
    elif n == "plate": flag(a, S, *a.P(u - 6, 1), 9, 4)
    elif n == "felt": ribbon(a, S, a.P(u - 5, 4), a.P(u - 10, 10), a.P(u - 18, 7), 0)
    elif n == "seraph":
        a.fill(a.disc(*a.P(u, s + 1.5), 1.6), S.r[1], 3)
        feathers(a, S, a.P(u, -9), [(a.P(u - 7, -12), a.P(u - 14, -11)), (a.P(u - 5, -9), a.P(u - 11, -7))], w=1.6)
    elif n == "state": a.fill(m & (abs(q) < .16), S.r[0], 3.6), a.fill(a.disc(*a.P(u, 0), 1.6), S.r[2], 3.6)
    elif n == "tack": tack(a, S, *a.P(u, 0), 1.8)
    elif n == "plain": a.fill(m & (abs(q) < .2), S.r[2], 3)
    elif n == "bone":
        for k in (-5, 0, 5):
            m, *_ = a.stroke([a.P(u + 3, k), a.P(u + 7.5, k + 1)], 1.3, .4)
            a.fill(m, S.r[0], 4)


LIMB = {  # half width along a bow, t = -1..1
    "ember": lambda t: 1.9 - .3 * np.floor(abs(t) * 3.4), "felt": lambda t: 1.9 - .7 * abs(t), "dream": lambda t: 3.6 * (1 - t * t) + .8 + .5 * abs(np.sin(t * 8)),
    "bone": lambda t: 1.3 + .9 * (abs((abs(t) * 3.2) % 1 - .1) < .16), "moon": lambda t: 3.4 * (1 - t * t) + .5, "plate": lambda t: 2.4 - .55 * np.floor(abs(t) * 3.6),
    "seraph": lambda t: 1.5 - .6 * abs(t), "state": lambda t: 1.3 + .7 * np.exp(-((abs(t) - .55) / .1) ** 2), "clock": lambda t: np.where(abs(abs(t) - .66) < .13, 2.4, 1.1),
    "tack": lambda t: 1.7 - .6 * abs(t), "plain": lambda t: 1.8 - .7 * abs(t),
}


def limbs(a, S, span, mid, end, curl=0.0, scale=1.0):
    if S.name == "seraph": mid, end, span = mid + 3.5, end + 1.5, span - 2
    t = np.linspace(-1, 1, 121)
    v = mid + (end - mid) * abs(t) ** 1.9 - curl * np.clip(abs(t) - .8, 0, 1) * 25
    pts = np.array([a.P(31 + span * q, w) for q, w in zip(t, v)])
    n = S.name
    if n == "seraph":
        for q in (-1, 1):
            for k, f in enumerate((.25, .45, .65, .83)):
                i = int((q * f + 1) * 60)
                p, e = pts[i], pts[min(120, max(0, i + q * 24))]
                out = np.array(a.P(31 + span * q * min(f + .34, 1.02), v[i] - (5.5 - 2 * f) * scale))
                if q > 0 and k == 2: continue
                feathers(a, S, p, [(((p + out) / 2 - np.array([1, 1])), out)], w=1.5 * scale)
    m, s, c = a.stroke(pts, LIMB[n](t) * scale)
    if n == "plain": a.fill(m, S.r[1], 3), a.put(m & (abs(s - .5) > .4), S.r[2], 3 + rim(m))
    else: surf(a, S, m, s * span * 2.3, c * 1.41, chip=False)
    if n == "clock":
        for q in (-1, 1): a.cut(a.disc(*pts[int((q * .66 + 1) * 60)], 1.0 * scale))
    if n == "bone":
        for f in (-.72, -.5, -.28, .28, .5, .72):
            i = int((f + 1) * 60)
            o = np.array(a.P(31 + span * f * 1.02, v[i] - 5 * scale))
            w, *_ = a.stroke([pts[i], o], 1.0, .4)
            a.fill(w, S.r[0], 4)
    if n == "ember":
        for f in (-.8, -.45, .45, .8): a.dot(*pts[int((f + 1) * 60)], S.r[1], 5)
    if n == "state":
        for i in (0, 120): a.fill(a.disc(*pts[i], 1.5), S.r[0], 3.6)
    return pts


def arrow(a, S, v0, v1):
    """Points to the top left, like vanilla."""
    a.fill((abs(a.U - 31) <= 1) & (a.V >= v0 + 4) & (a.V <= v1), S.r[1] if S.name != "tack" else S.r[3], 3)
    m = (a.V >= v0) & (a.V <= v0 + 6) & (abs(a.U - 31) <= (a.V - v0) * .6 + .6)
    a.fill(m, S.glow if S.name in ("ember", "moon", "bone") else S.r[0], 4)
    for q in (-1, 1): a.fill((abs(a.U - 31 - q * 2.5) <= 1.2) & (a.V > v1 - 6) & (a.V <= v1 - 1), S.r[2], 3)


def w_bow(a, S, pull=-1):
    p = max(pull, -0.5) + .5 if pull >= 0 else 0
    recurve = S.name in ("state", "plate", "felt", "plain", "tack")
    pts = limbs(a, S, 25 - p * 1.3, -15 + (S.name in ("dream", "moon")) * 1.5, 3 + p * 1.6, .5 if recurve else 0)
    nock = a.P(31, 3 + (0 if pull < 0 else 4 + 4.5 * pull))
    if pull < 0: nock = tuple((np.array(pts[0]) + pts[-1]) / 2)
    string, tone = {"ember": (S.glow, 3), "moon": (S.glow, 5), "tack": (S.r[3], 5), "seraph": (S.glow, 4), "bone": (S.r[1], 3), "state": (S.r[2], 3)}.get(S.name, (TWINE, 4))
    for e in (pts[1], pts[-2]): a.line(e, nock, string, tone, True, 2 if S.name == "tack" else 0)
    if pull >= 0: arrow(a, S, -30 + pull * 2.6, 3 + 4 + 4.5 * pull)
    c = pts[60]
    if S.name == "clock": dial(a, S, c[0], c[1], 4.2)
    elif S.name == "state": emblem(a, S, c[0], c[1], 4.4)
    elif S.name == "moon": a.put(a.disc(c[0], c[1], 1.6), S.glow, 5)
    elif S.name == "dream": star(a, c[0], c[1], S.glow)
    else:
        m, t, _ = a.stroke(pts[50:71], 2.1)
        a.fill(m, S.r[1] if S.name != "felt" else S.r[3], 3)
        a.put(m & (np.floor(a.U) % 3 == 0), S.r[1] if S.name != "felt" else S.r[3], 1.6)
    if S.name == "felt": ribbon(a, S, pts[112], pts[112] + (3, 5), pts[112] + (0, 10), 0)
    if S.name == "plate": flag(a, S, pts[104][0], pts[104][1] + 1, 8, 4)
    if S.name == "tack": tack(a, S, *pts[66])


def w_crossbow(a, S):
    n = S.name
    stock = (abs(a.U - 31) <= np.where(a.V > 17, 3.4, np.where(a.V > 12, 1.6, 2.6))) & (a.V >= -17) & (a.V <= 29)
    if n in ("moon", "tack"):
        a.fill(stock & (a.V > 4), S.r[1], 3)
        surf(a, S, stock & (a.V <= 6), 40 - a.V, a.U - 31)
    elif n in ("dream", "bone"): surf(a, S, stock, a.V + 40, a.U - 31)
    else:
        a.fill(stock, S.r[1], 3)
        a.put(stock & (abs(a.U - 31) <= .6) & (a.V < 12), S.r[0], 4)
        a.fill(stock & (abs(a.V - 13) <= 1.4), S.r[0], 3), a.fill(stock & (a.V > 26), S.r[0], 3)
    pts = limbs(a, S, 20, -19, -2, .3, .9)
    string = {"ember": S.glow, "moon": S.glow, "seraph": S.glow}.get(n, TWINE)
    for e in (pts[1], pts[-2]): a.line(e, a.P(31, 5), string, 4, True)
    if n == "clock": dial(a, S, *a.P(31, 9), 3.6)
    elif n == "plate": flag(a, S, *a.P(29, 10), 8, 4)
    elif n == "felt": ribbon(a, S, a.P(31, 14), a.P(24, 16), a.P(20, 9), 0)
    elif n == "tack": tack(a, S, *a.P(31, 7), 1.6)
    else: a.fill(a.disc(*a.P(31, 5), 1.5), S.glow if n in ("ember", "moon", "bone") else S.r[2], 4)
    m = (abs(a.V + 19) <= 4) & (abs(a.U - 31) <= 2)
    a.fill(m, S.r[0] if n not in ("dream",) else S.r[2], 3.4)


def w_spellbook(a, S):
    n, R = S.name, S.r
    x, y = a.X, a.Y
    a.fill((x >= 6) & (x <= 26) & (y >= 25) & (y <= 28), R[3] if n in ("clock", "tack", "felt") else ramp("#efe4c8"), 4)
    a.put((x >= 8) & (x <= 26) & (y >= 25) & (y <= 28) & (y % 2 == 0), ramp("#cdbd98"), 3)
    cover = (x >= 5) & (x <= 26) & (y >= 3) & (y <= 25)
    if n == "bone": cover &= ~((x > 25) & (np.floor(y) % 4 == 0))
    if n == "dream": cover = (x >= 5) & (x <= 26 - (np.floor(y) % 6 == 2)) & (y >= 3) & (y <= 25)
    if n == "moon":
        a.fill(cover, R[1], 2.6)
        a.put(cover & (S.g.random(cover.shape) < .035), S.glow, 4)
    elif n == "felt": a.fill(cover, R[0], 3), a.put(erode(cover, 2) & ~erode(cover, 3) & ((x + y) % 3 < 1), R[2], 4)
    elif n == "state": a.fill(cover, R[1], 3), a.put(erode(cover, 2) & ~erode(cover, 3), R[0], 3.6)
    elif n == "seraph": surf(a, S, cover, (28 - y) * 1.41, (x - 16) * 1.41, chip=False)
    else: surf(a, S, cover, (28 - y) * 1.41, (x - 16) * 1.41)
    a.put((x >= 4) & (x <= 7) & (y >= 3) & (y <= 28), R[1] if n not in ("felt", "moon", "state") else R[0], np.where(x < 5, 4, np.where(x < 7, 3, 1)))
    for q in (7, 14, 21): a.put((x >= 4) & (x <= 7) & (abs(y - q) <= .6), R[2] if n in ("plain", "dream", "state") else R[0], np.where(x < 6, 5, 3))
    if n not in ("moon", "tack", "dream"):
        for cx, cy, sx, sy in ((26, 3, -1, 1), (26, 25, -1, -1)):
            m = (abs(x - cx) + abs(y - cy) <= 4) & cover
            a.fill(m, R[1] if n in ("ember", "seraph") else R[0] if n in ("state", "clock", "plate") else R[2] if n == "plain" else R[3], 3.4)
    m = (x >= 20) & (x <= 22) & (y > 25) & (y <= 30 - (x == 21))
    a.fill(m, R[2], 3)
    if n in ("felt", "bone"): a.fill(a.disc(16.5, 14, 7.2), R[3] if n == "felt" else R[1], 2.6, -1)
    emblem(a, S, 16.5, 14 if n != "seraph" else 15, 5.6)


def w_throwing(a, S):
    n, R = S.name, S.r
    x = y = 15.5
    d, q = a.dist(x, y), np.arctan2(a.Y - y, a.X - x)
    if n == "ember":
        shaft(a, S, 6, 44)
        m = (a.dist(*a.P(39, 4)) <= 8.4) & (a.V >= 0) & (abs(a.U - 40) <= 4 + a.V * .55)
        surf(a, S, m, a.U, a.V - 7), a.put(m & (a.dist(*a.P(39, 4)) > 7), S.glow, 4), a.fill((a.V < 0) & (a.V > -8) & (abs(a.U - 40) < 5 + a.V * .5), R[0], 3)
    elif n == "felt":
        for px, py, r in ((8, 9, 5), (24, 12, 4.6), (13, 25, 4.6)):
            m, *_ = a.stroke(bez((16, 15), ((16 + px) / 2 + 2, (15 + py) / 2 - 3), (px, py)), .8)
            a.fill(m, R[3], 3)
            b = a.disc(px, py, r)
            a.fill(b, R[0], 3), a.put(b & (abs((a.X - px) + (a.Y - py) * .4) < .9), R[2], 4), a.put(b & (abs((a.Y - py) - (a.X - px) * .4) < .8), R[0], 1.4)
        a.fill(a.disc(16, 15, 2), R[3], 3)
    elif n == "dream":
        m = d <= 9.6 + 3.8 * np.cos(5 * (q + math.pi / 2))
        surf(a, S, m, (a.Y) * 1.41, (a.X - x) * 1.41), a.fill(a.disc(x, y, 2), R[2], 3.6)
    elif n == "bone":
        m, t, c = a.stroke(np.vstack([bez((3, 13), (10, 3), (22, 6), 40), bez((22, 6), (30, 9), (27, 27), 40)]), np.interp(np.linspace(0, 1, 80), [0, .5, 1], [1.6, 3.4, 1.4]))
        for f in np.linspace(.12, .88, 7):
            i = int(f * 79)
            p = np.vstack([bez((3, 13), (10, 3), (22, 6), 40), bez((22, 6), (30, 9), (27, 27), 40)])[i]
            v = np.array([13.0, 21.0]) - p
            z, *_ = a.stroke([p, p + v / np.hypot(*v) * 6.5], 1.5, .4)
            a.fill(z, R[0], 4)
        surf(a, S, m, t * 50, c * 1.41)
    elif n == "moon":
        for r0, off in ((12.5, 0), (8, 2.4)):
            a.put((abs(d - r0) <= .8) & (np.cos(q - off) > -.8), R[0], np.where(a.X + a.Y < 31, 5, 3))
        for k in range(3):
            z = k * 2.094 - .6
            m, *_ = a.stroke([(x + 12 * math.cos(z), y + 12 * math.sin(z)), (x + 14.6 * math.cos(z + .3), y + 14.6 * math.sin(z + .3))], 1.3, .4)
            a.fill(m, R[0], 4)
        a.put(d <= 3, S.glow, np.where(a.X + a.Y < 31, 5, 3.4))
    elif n == "plate":
        m = d <= 5 + 9 * np.abs(np.cos(2 * q)) ** 2.2
        a.fill(m, R[0], 3), a.put(m & ((abs(a.X - x) < .8) | (abs(a.Y - y) < .8)) & (d > 4), R[0], 4.8)
        a.put((d < 5) & (d > 3.4), R[2], 3), a.fill(d < 2, R[3], 2)
    elif n == "seraph":
        feathers(a, S, (6, 27), [((6, 12), (9, 3)), ((22, 26), (28, 21))], w=2.4), feathers(a, S, (6, 27), [((15, 16), (27, 4))], R[0], 3)
        a.fill(a.disc(6, 27, 2.4), R[1], 3.6)
    elif n == "state":
        for px in (10, 17): ribbon(a, S, (px + 2, 19), (px + 1, 25), (px + (-1 if px < 12 else 5), 30), 2, 2.2)
        y -= 3
        d = a.dist(x, y)
        m = d <= 10.6 + 1.2 * np.cos(12 * np.arctan2(a.Y - y, a.X - x))
        a.fill(m, R[0], 3), a.put((d <= 8.6) & (d > 7.4), R[0], np.where(a.X + a.Y < x + y, 1.4, 5)), a.fill(d <= 7.4, R[1], 2.8, -1)
        emblem(a, S, x, y + 1.6, 5.4)
    elif n == "clock":
        gear(a, x, y, 12.6, R[0], 10), a.put((d < 9) & (d > 7.4), R[0], np.where(a.X + a.Y < 31, 1.4, 4.6))
        for k in range(4): a.cut(a.disc(x + 5 * math.cos(k * 1.571 + .78), y + 5 * math.sin(k * 1.571 + .78), 1.7))
        dial(a, S, x, y, 4, False)
    elif n == "tack":
        a.fill((abs(a.V) <= .9) & (a.U >= 4) & (a.U <= 30), R[0], 4)
        a.fill((a.U > 28) & (a.U < 32) & (abs(a.V) <= 9), R[2], 3), a.fill((a.U >= 32) & (a.U < 42) & (abs(a.V) <= 5), R[2], 3.2)
        m = (a.U >= 42) & (a.U < 46) & (abs(a.V) <= 9)
        a.put(m, R[1], 2.6), a.put(m & ~erode(m), R[3], 4), a.line(a.P(44, 10), a.P(44, 16), R[3], 4), a.line(a.P(44, -10), a.P(44, -16), R[3], 4)
    else:
        for v, k in ((-13, 4), (0, 8), (13, 4)):
            a.fill((abs(a.V - v) <= 1) & (a.U >= 14 + k) & (a.U <= 24 + k), R[1], 3)
            blade(a, S, 25 + k, 44 + k, 2.4, v)


def w_shield(a, S):
    n, R, x, y = S.name, S.r, 15.5, 15.5
    X, Y, d = a.X - x, a.Y - y, a.dist(x, y)
    if n == "ember": m = np.maximum(abs(X), abs(Y) * .92) + np.minimum(abs(X), abs(Y)) * .42 <= 14.4
    elif n == "felt": m = (abs(X) <= 11.5) & (abs(Y) <= 14) & (np.hypot(X / 1.02, Y * .84) <= 13)
    elif n == "dream": m = np.hypot(X, Y * .92) <= 11.4 + 1.8 * abs(np.cos(4 * np.arctan2(Y, X)))
    elif n == "bone": m = (abs(X) <= np.interp(Y, [-14, -10, -2, 6, 14], [5, 11, 12.4, 9, 2.5])) & (abs(Y) <= 14)
    elif n == "moon": m = (d <= 13.6)
    elif n == "plate": m = (abs(X) <= np.interp(Y, [-14, -11.1, -11, 4, 4.1, 9, 14], [8, 8, 11.6, 11.6, 9.6, 9.6, 3])) & (abs(Y) <= 14)
    elif n == "seraph": m = (abs(X) <= np.interp(Y, [-13, -8, 4, 14], [6, 9.6, 8, .5])) & (Y >= -13) & (Y <= 14)
    elif n == "clock": m = d <= 13.4
    else: m = (abs(X) <= np.interp(Y, [-14, -13, 1, 8, 14], [10, 11.5, 11.5, 8, .5])) & (Y >= -13 - (abs(X) < 3) * (n == "state")) & (Y <= 14)
    T, C = (14.5 - Y) * 1.41, X * 1.41
    if n == "moon":
        for r, o in ((13.4, 0), (10.6, 1.6)): a.put((abs(d - r) <= .75) & (np.cos(np.arctan2(Y, X) - o) > -.86), R[0], np.where(X + Y < 0, 5, 3))
        c = (a.dist(x - .5, y) <= 8) & (a.dist(x + 3.5, y - 2) > 6.6)
        a.fill(c, R[0], 3.6)
        for px, py in ((20, 12), (18, 18), (23, 16)): a.dot(px, py, S.glow, 5, True)
        a.fill(a.disc(19, 14, 1.8), S.glow, 4)
        return
    if n == "clock": return dial(a, S, x, y, 13)
    if n == "seraph":
        for q in (-1, 1): feathers(a, S, (x + q * 5, y + 8), [((x + q * 14, y + 2 - 4 * k), (x + q * (14 - k * .8), y - 12 + 6.5 * k)) for k in range(3) if not (q > 0 and k == 1)], w=2.4)
    surf(a, S, m, T, C, cut=16, chip=True)
    if n == "ember":
        ring = m & ~erode(m, 3)
        a.fill(ring, R[0], 3)
        for k in range(8):
            px, py = x + 12 * math.cos(k * .785 + .39), y + 12 * math.sin(k * .785 + .39)
            a.fill(a.disc(px, py, 1.2), R[1], 3.6)
        g = (abs(X) <= 6) & (abs(Y) <= 5)
        a.fill(g, R[3], 2), a.put(erode(g) & (np.floor(X + 20) % 3 > 0), S.glow, 5 - (Y + 5) * .25)
    elif n == "felt":
        ring = m & ~erode(m, 2)
        a.fill(ring, R[3], 3), a.put(ring & (np.floor(a.X + a.Y) % 4 == 0), R[3], 1.4)
        a.fill(a.disc(x, y, 8), R[3], 3)
        emblem(a, S, x, y, 6.4)
        ribbon(a, S, (25, 22), (29, 25), (26, 30), 2, 1.1)
    elif n == "bone":
        a.fill((abs(X) <= 1.2) & m, R[0], 4)
        for k in range(4):
            for q in (-1, 1):
                z = bez((x, y - 10 + k * 5.5), (x + q * 9, y - 12 + k * 5.5), (x + q * (10.5 - k * 1.8), y - 5 + k * 5.2))
                e, *_ = a.stroke(z, 1.7, 1)
                sh, *_ = a.stroke(z + (0, 1.6), 1.7, 1)
                a.put(sh & m, R[3], 1.4), a.fill(e, R[0], 4)
        a.put(a.disc(x, y - 1, 2.4), S.glow, 5 - a.dist(x - 1, y - 2))
    elif n == "plate":
        flag(a, S, 5, 16, 12, 5)
        a.fill((abs(X) <= 2.4) & (abs(Y + 1) <= 5) & m, R[3], 3), a.put((abs(X) <= 1) & (abs(Y + 1) <= 3.4), R[2], 3.6)
    elif n == "state": emblem(a, S, x, y + 1, 6.4)
    elif n == "dream": a.fill(a.disc(x, y, 5.4) & (a.dist(x + 2.6, y - 1.6) > 4), R[1], 3.6), star(a, x + 2.5, y - 1.5, S.glow)
    elif n == "tack": tack(a, S, x - 6, y - 1, 1.8), tack(a, S, x + 6, y - 1, 1.8), a.line((x, 0), (x, 31), R[3], 4, dash=2)
    elif n == "plain":
        ring = m & ~erode(m, 2)
        a.fill(erode(m, 2), R[1], 3), a.put(erode(m, 2) & (np.floor(X + 20) % 4 == 0), R[1], 1.6), a.fill(ring, R[0], 3), a.fill(d < 3.2, R[2], 3.4)


def w_totem(a, S):
    n, R, x = S.name, S.r, 15.5
    X, Y = a.X - x, a.Y
    t = (Y - 11) / 17
    w = {"dream": 5 + .9 * abs(np.sin(t * 9)), "bone": 4 + 1.6 * (np.floor(Y) % 5 < 3), "felt": 4.5 + 1.5 * t, "ember": 5.5 - .8 * (abs(t - .5) < .25), "moon": 5.4 - 3 * abs(t - .5), "plate": np.where(t < .33, 6.4, np.where(t < .66, 5.2, 4.2)),
         "seraph": 4 + 1.6 * abs(2 * t - 1) ** 2, "state": 4 + 1.8 * (abs(t - .5) > .4), "clock": 4.6 + 1 * (abs(t - .5) > .42)}.get(n, 5 - 1 * t)
    m = (abs(X) <= w) & (Y >= 11) & (Y <= 28)
    if n in ("felt", "seraph", "bone"):
        for q in (-1, 1):
            if n == "seraph": feathers(a, S, (x + q * 3, 21), [((x + q * 9, 20), (x + q * 11, 12))], w=2)
            elif n == "bone":
                e, *_ = a.stroke(bez((x + q * 3, 23), (x + q * 11, 23), (x + q * 9, 15)), 1.6, .6)
                a.fill(e, R[0], 3.4)
            else: ribbon(a, S, (x + q * 4, 13), (x + q * 9, 16), (x + q * 8, 23), 0 if q < 0 else 2, 1.3)
    a.fill((abs(X) <= 3) & (Y >= 28) & (Y <= 30), R[3] if n != "tack" else R[1], 2)
    if n == "plain": a.fill(m, R[1], 3), a.put(m & (np.floor(Y) % 6 == 0), R[1], 1.4)
    else: surf(a, S, m, (30 - Y) * 1.41, X * 1.41)
    if n == "moon": a.put(a.disc(x, 20, 2), S.glow, 4)
    else:
        for q in (-1, 1):
            e = (abs(X - q * 2.5) <= 1) & (Y >= 16) & (Y <= 17.5 + (n in ("bone", "ember")))
            a.put(e, R[3] if n not in ("clock", "tack", "felt") else R[1], 0)
            a.dot(x + q * 2.5 - .5, 16.4, S.glow, 5 if n != "dream" else 3)
        a.put((abs(X) <= 2) & (Y >= 21) & (Y <= 21.5 + (n in ("ember", "bone"))), R[1] if n in ("clock", "tack") else R[3], 0)
        if n in ("bone", "plain"): a.dot(x - 1, 21, R[0], 5), a.dot(x + 1, 21, R[0], 5)
    emblem(a, S, x, 6.5 if n not in ("state", "seraph") else 7, 5.4 if n not in ("state", "seraph") else 4.8)


def weapon(style, type, colors=(), seed=0):
    """32x32. type also takes bow_0 bow_1 bow_2, the stages of a drawn bow."""
    a, S = Art(32), Style(style, [colors] if isinstance(colors, str) else colors, seed)
    if type.startswith("bow_"): w_bow(a, S, int(type[4]))
    else: globals()["w_" + type](a, S)
    return a.outline().img()


# ---------------------------------------------------------------- armour

ICONS = {
    ("heavy", "helmet"): ("......ED......", ".....EEDD.....", "...55ED4433...", "..555ED44333..", ".5554ED443332.", ".5444ED443332.", ".eeeeeedddddc.", ".540000000032.", ".544440444332.", ".544404043322.", ".544440443322.", "..4444333322..", "...33332222..."),
    ("heavy", "chestplate"): ("5553......5443", "55543....54433", "eeed555443dddc", "54435544433322", "5443544443332.".replace("2.", "22"), ".43.54DE4332.2".replace(".2", ".."), "....54ED4332..", "....44433332..", "....eeeddddc..", "....54443332..", "....44333322..", "....43322221.."),
    ("heavy", "leggings"): (".eeeeeddddddc.", ".55444DE43332.", ".54444ED33322.", ".5444333 3322.".replace(" ", "3"), ".5443...33322.", ".5443...33322.", ".eeed...dddcc.", ".edd.....ddcc.", ".5443...33322.", ".5443...33322.", ".4433...33222.", ".333.....222.."),
    ("heavy", "boots"): (".5543....5543.", ".eedd....eedd.", ".5443....5443.", ".5443....5443.", ".5443....5443.", ".54433..34443.", "5544433.344433", "55444433444433", "eeeedddeeedddc", ".1111...11111."),
    ("medium", "helmet"): ("....555444....", "..5554444433..", ".555444444333.", ".544444444333.", ".eeeeeeeddddc.", ".ed54.54.43dc.", ".dd4..54..3cc.", ".dd4..43..3cc.", ".ddd..32.dccc.", ".ddd.....dccc.", "..dd.....dcb.."),
    ("medium", "chestplate"): (".554......443.", "55443....54433", "5443e5dd4e3332", "ddcedd44dd3dcc", "ddc.5e4DE4.ddc", "dd..54DE43.dcc", ".d..eDE4e4.dc.", "....DE4443....", "....E4e4e3....", "....DDDDCC....", "....d44d33....", "....dd.ddc...."),
    ("medium", "leggings"): (".DDDDDEDDCCCC.", ".edddd..dddcc.", ".eddd....ddcc.", ".5543...55433.", ".5443...54433.", ".4433...44332.", ".eddd...dddcc.", ".eddd...dddcc.", ".eddd...dddcc.", ".dddd...ddccc.", ".dcc.....ccb.."),
    ("medium", "boots"): (".eeed....eeed.", ".eddc....eddc.", ".5443....5443.", ".5DDD....5DDD.", ".5443....5443.", ".54433...4443.", ".DDD443..DD443", ".5444443.44443", ".aaaaaaa.aaaaa"),
    ("light", "helmet"): ("......5554....", "....5554444...", "...555444443..", "..5554eeee443.", "..554e....d43.", ".554e......d43", ".544e......d33", ".544e......d32", ".544ed....dc32", "..444ed..dc33.", "..44443..3322.", "...443....32..", "...3.......2.."),
    ("light", "chestplate"): ("..554e..e443..", ".5544ee.d4433.", "55444eedd44332", "544445ed444332", "44d.544d443d32", "ed..5444433.dc", "....5444433...", "....DDEDDCC...", "....DDDEDCC...", "....544D4332..", "...5444DC432..", "...eeeedCddd.."),
    ("light", "leggings"): (".DDDDDDDCCCC..", "..544DE44332..", "..544DD.4332..", ".5444D..44332.", ".544....44332.", ".544....44332.", ".5443...44332.", ".5443...44332.", "..eed...ddc...", "..443...432...", "..dd.....cc..."),
    ("light", "boots"): ("..eed....eed..", "..e4d....e4d..", "..4e4....4e4..", "..e4d....e4d..", "..4e4....4e4..", "..544....544..", ".55443..55443.", ".544443.544443", ".ddddcc.ddddcc"),
}


def face_art(w, h, R, t=3):
    a = Art(w, h)
    a.fill(np.ones((h, w), bool), R, t)
    return a


def armour(colors, weight):
    """(layer_1, layer_2, icons). Colours: main, trim, accent."""
    c = cols(colors, -.35, "#d9b45a")
    M, Q, X = ramp(c[0]), ramp(c[1]), ramp(c[2])
    icons = {p: sprite(ICONS[weight, p], c).img() for p in ("helmet", "chestplate", "leggings", "boots")}
    L1, L2 = Image.new("RGBA", (64, 32)), Image.new("RGBA", (64, 32))

    def box(img, u, v, w, h, d, draw):
        spots = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}
        for f, (x, y, fw, fh) in spots.items():
            a = Art(fw, fh)
            draw(a, f, a.X, a.Y)
            img.paste(a.img(), (x, y))

    def heavy_head(a, f, x, y):
        a.fill(a.a == 0, M, 3)
        if f in ("top", "back"): a.put((x == 3) | (x == 4), Q, 3 + (x == 3))
        if f == "bottom": a.cut(a.a > 0)
        if f in ("front", "left", "right", "back"):
            a.put(y == 2, Q, 3 + (x < 4)), a.put(y == 7, M, 1.4)
        if f == "front":
            a.put((y == 4) & (x > 0) & (x < 7), M, 0), a.put((y == 5) & (x > 0) & (x < 7), M, 4.6)
            a.put(((x == 2) | (x == 5)) & (y == 6), M, 0), a.put(((x == 3) | (x == 4)) & (y != 4) & (y != 2), M, 4 - (x == 4))
        if f in ("left", "right"): a.put((abs(x - 3.5) < 1) & (abs(y - 4.5) < 1), X, 3 + (x + y < 8))

    def heavy_hat(a, f, x, y):
        mid = (x == 3) | (x == 4)
        if f == "top": a.put(mid, X, 3 + (y % 2) - (x == 4))
        if f == "front": a.put(mid & (y < 2), X, 4), a.put((y == 3), M, np.where(x < 4, 5, 3)), a.put((y >= 6) & (x > 1) & (x < 6), M, 3 - (x > 3))
        if f == "back": a.put(mid & (y < 5), X, 3 - (y > 2))
        if f in ("left", "right"): a.put(y == 3, M, 3)

    def heavy_body(a, f, x, y):
        a.fill(a.a == 0, M, 3)
        if f == "bottom": return
        if f == "top": a.cut((x > 1) & (x < 6) & (y > 0) & (y < 3)); return
        a.put(y == 0, Q, 4), a.put(y == 7, Q, 3), a.put(y == 9, M, 1.4), a.put(y == 10, M, 4), a.put(y == 11, M, 1.6)
        if f == "front":
            a.put((y == 5) & (x > 0) & (x < 7), M, 1.6), a.put((y == 1) & ((x == 1) | (x == 5)), M, 5), a.put((abs(x - 3.5) < 1) & (y > 1) & (y < 4), X, 4 - (x + y > 6))
            a.cut((y == 0) & (x > 2) & (x < 5)), a.put((abs(x - 3.5) < 1) & (y == 7), X, 4)
        if f == "back": a.put((abs(x - 3.5) < 1) & (y > 0) & (y < 7), M, 1.8), a.put((x == 2) & (y > 0) & (y < 7), M, 4)
        if f in ("left", "right"): a.put((y == 3) | (y == 5), Q, 2)

    def heavy_arm(a, f, x, y):
        a.fill(a.a == 0, M, 3.4)
        if f == "top": a.put((x == 0) | (y == 0), Q, 4); return
        if f == "bottom": a.put(a.a > 0, M, 1.6); return
        a.put(y == 2, M, 1.6), a.put(y == 4, Q, 4 - (x > 1)), a.put(y == 5, M, 1)
        a.cut((y == 6)), a.put(y == 7, Q, 4 - (x > 1)), a.put(y == 9, M, 4.6), a.put(y == 11, M, 1.6)

    def heavy_boot(a, f, x, y):
        if f == "top": return
        a.fill(np.ones(a.a.shape, bool), M, 2 if f == "bottom" else 3)
        if f == "bottom": return
        a.cut(y < 5), a.put(y == 5, Q, 4 - (x > 1)), a.put(y == 8, M, 1.4), a.put(y == 10, Q, 3), a.put(y == 11, M, 1)
        if f == "front": a.put(((x == 1) | (x == 2)) & (y > 5) & (y < 10), M, 4.6 - (y == 8) * 2)

    def heavy_leg(a, f, x, y):
        if f == "bottom": return
        a.fill(np.ones(a.a.shape, bool), M, 3)
        if f == "top": return
        a.put(y == 3, M, 1.6), a.put((y == 5) | (y == 6), Q, np.where(y == 5, 4.4, 3)), a.put(y == 7, M, 1.4), a.cut(y > 9)
        if f == "front": a.put((abs(x - 1.5) < 1) & (y == 5), X, 4)

    def belt(a, f, x, y, B=Q, K=X):
        if f in ("top", "bottom"): return
        m = y >= 7
        a.put(m, M, 3 - (y == 11)), a.put((y == 8) | (y == 9), B, np.where(y == 8, 4, 2.4)), a.cut(y < 7)
        if f == "front": a.put((abs(x - 3.5) < 1) & (abs(y - 8.5) < 1), K, 4 - (x + y > 12))

    def medium_head(a, f, x, y):
        a.fill(a.a == 0, M, 3)
        if f == "bottom": a.cut(a.a > 0); return
        if f == "top": a.put((x == 3) | (y == 4), M, 4.6), a.put((x == 4) | (y == 5), M, 1.8); return
        a.put(y == 3, Q, 4 - (x > 4))
        if f == "front":
            a.cut(y > 3), a.put(((x == 3) | (x == 4)) & (y > 3) & (y < 6), M, 4 - (x == 4) * 1.4), a.put((x % 7 == 0) & (y > 3), Q, 3)
        else: a.put(y > 3, Q, 3 - (y % 2) * .9 + (x == 0)), a.put((y == 1) & (x % 3 == 1), M, 5)

    def medium_hat(a, f, x, y):
        if f in ("left", "right", "back"): a.put((y > 4) & ((y < 7) | (x % 3 != 0)), Q, 3 + (x % 3 == 1) - (y == 7))
        if f in ("front", "left", "right"): a.put(y == 2, X, 3 + (x < 3))

    def medium_body(a, f, x, y):
        a.fill(a.a == 0, M, 3)
        if f == "bottom": return
        if f == "top": a.cut((x > 1) & (x < 6) & (y > 0) & (y < 3)); return
        a.put((x % 3 == 1) & (y % 3 == 1), M, 5), a.put((x % 3 == 2) & (y % 3 == 2), M, 1.4)
        a.put(y == 9, X, 3 + (x < 3)), a.put(y > 9, Q, 3 - (x % 3 == 2) * 1.4)
        if f == "front": a.put(abs((x - y) + 1) < 1, X, 4), a.put(abs((x - y) + 2) < 1, X, 2), a.cut((y == 0) & (x > 2) & (x < 5)), a.put((abs(x - 3.5) < 1) & (y == 9), Q, 5)
        if f == "back": a.put(abs((7 - x - y) + 1) < 1, X, 3)
        if f in ("left", "right"): a.put((y == 2) | (y == 6), Q, 3), a.put((x == 1) & (y < 9), Q, 2)

    def medium_arm(a, f, x, y):
        a.fill(a.a == 0, M, 3.4)
        if f == "bottom": a.cut(a.a > 0); return
        if f == "top": return
        a.put(y == 2, M, 1.8), a.put(y == 3, M, 4), a.put((y > 3) & (y < 8), Q, 3 - (y == 4) * 1.6 - (x == 3)), a.put(y > 7, M, 3 - (x == 3)), a.put((y == 8) | (y == 10), X, 3 + (x < 2)), a.cut(y == 11)

    def medium_boot(a, f, x, y):
        if f == "top": return
        a.fill(np.ones(a.a.shape, bool), M, 1.6 if f == "bottom" else 3)
        if f == "bottom": return
        a.cut(y < 4), a.put((y == 4) | (y == 5), Q, np.where(y == 4, 4, 2.6)), a.put(y == 8, X, 3 + (x < 2)), a.put(y == 11, M, .8)

    def medium_leg(a, f, x, y):
        if f == "bottom": return
        a.fill(np.ones(a.a.shape, bool), Q, 3)
        if f == "top": return
        a.put((x == 3) | (y == 8), Q, 1.8), a.put((y > 3) & (y < 7) & (f != "back"), M, np.where(y == 4, 4.6, 3 - (y == 6)))

    def light_head(a, f, x, y):
        a.fill(a.a == 0, M, 3)
        if f == "bottom": a.cut(a.a > 0); return
        if f == "front": a.cut((x > 0) & (x < 7) & (y > 1)), a.put((y == 1) & (x > 0) & (x < 7), Q, 3 + (x < 4)), a.put((x % 7 == 0) & (y > 0), Q, 4 - (x > 3) * 1.4); return
        a.put((x == 2) & (y > 1), M, 2), a.put((x == 5) & (y > 0), M, 4.4), a.put((x == 6) & (y > 2), M, 1.8)
        if f == "top": a.put((abs(x - 3.5) < 1), M, 4.6 - (x == 4) * 2)

    def light_hat(a, f, x, y):
        if f == "front": a.put((y == 0) | ((x % 7 == 0) & (y < 6)), M, 4 - (x > 4)), a.put((y == 1) & (x % 7 > 0), M, 1)
        elif f == "bottom": return
        elif f == "back": a.fill((y < 7 + (abs(x - 3.5) < 2)), M, 3), a.put((abs(x - 3.5) < 1) & (y > 2), M, 1.8), a.put((y == 7), Q, 3)
        else: a.fill(y < 7, M, 3), a.put((x + y) % 4 == 0, M, 2), a.cut(y >= 7), a.put(y == 6, Q, 3)

    def light_body(a, f, x, y):
        a.fill(a.a == 0, M, 3)
        if f == "bottom": return
        if f == "top": a.cut((x > 1) & (x < 6) & (y > 0) & (y < 3)); return
        a.put((x == 2) & (y > 8), M, 1.8), a.put((x == 5) & (y > 8), M, 4.4), a.put((x == 6) & (y < 6), M, 2), a.put((y == 6) | (y == 7), X, np.where(y == 6, 4, 2.6)), a.put(y == 11, Q, 4 - (x % 2))
        if f == "front":
            a.cut((y < 2) & (abs(x - 3.5) < 2 - y)), a.put(abs(abs(x - 3.5) - (2.5 - y)) < .7, Q, 4), a.put((x - y == 1) & (y < 6) & (y > 2), Q, 3)
            a.put((x == 5) & (y > 5) & (y < 11), X, 4 - (y > 8)), a.put((x == 4) & (y > 6) & (y < 10), X, 2)

    def light_arm(a, f, x, y):
        a.fill(a.a == 0, M, 3)
        if f in ("top", "bottom"): a.cut((a.a > 0) & (f == "bottom")); return
        a.put((x == 1) & (y > 1), M, 4.2), a.put((x == 2) & (y > 3), M, 1.8), a.put(y == 8, Q, 4 - (x > 1)), a.cut(y > 8), a.put((y > 9) & (y < 12) & ((x + y) % 2 == 0), X, 3)

    def light_boot(a, f, x, y):
        if f == "top": return
        a.fill(np.ones(a.a.shape, bool), M, 1.6 if f == "bottom" else 3)
        if f == "bottom": return
        a.cut(y < 6), a.put((y >= 6) & (y < 10) & ((x + y) % 4 < 2), Q, 4 - (x > 1)), a.put(y == 11, Q, 1.4)

    def light_leg(a, f, x, y):
        if f == "bottom": return
        a.fill(np.ones(a.a.shape, bool), M, 2.8)
        if f == "top": return
        a.put((x == 1) & (y > 1), M, 4), a.put((x == 2) & (y > 2), M, 1.6), a.put(y == 9, Q, 3 + (x < 2)), a.cut(y > 9)

    f = locals()
    get = lambda part: f[f"{weight}_{part}"]
    box(L1, 0, 0, 8, 8, 8, get("head")), box(L1, 32, 0, 8, 8, 8, get("hat"))
    box(L1, 16, 16, 8, 12, 4, get("body")), box(L1, 40, 16, 4, 12, 4, get("arm")), box(L1, 0, 16, 4, 12, 4, get("boot"))
    box(L2, 0, 16, 4, 12, 4, get("leg"))
    box(L2, 16, 16, 8, 12, 4, belt if weight == "heavy" else lambda a, f, x, y: belt(a, f, x, y, X, Q))
    return L1, L2, icons


# ---------------------------------------------------------------- creatures

PATTERNS = "plain fur feathers scales metal rust cloth bone wood stone paper chalk skin eyes stripes spots glow glass letters".split()
MOODS = "calm angry sleepy old none".split()


def eyes(a, w, h, mood, white, dark, brow):
    """Two mirrored eyes, a mouth on faces. Big faces get big eyes."""
    def both(x, y, R, t): a.dot(x, y, R, t), a.dot(w - 1 - x, y, R, t)
    s = 1 if w < 12 else round(w / 7)
    ey = int(round(h * .5)) - (s > 1)
    if w < 4:
        a.dot((w - 1) // 2, ey, dark, 0), a.dot((w - 1) // 2, ey - 1, white, 5)
        return
    gap = max(1, round(w * .12))
    x0 = int(math.ceil(w / 2 - gap - s - .01))
    tall = s + (s > 1) if mood in ("calm", "angry", "old") or s > 1 else 1 + (h > 7)
    for i in range(s):
        if mood == "sleepy":
            both(x0 + i, ey + tall - 1, dark, 1), both(x0 + i - s, ey + tall - 1, dark, 1)
            continue
        for j in range(tall):
            both(x0 + i, ey + j, dark, 0)
            if x0 - s >= 0: both(x0 + i - s, ey + j, white, 5 - (j == tall - 1 and tall > 1))
    if s > 1 and mood != "sleepy": a.dot(x0, ey, white, 5), a.dot(w - 1 - x0 - (s - 1), ey, white, 5)
    if mood == "creature": 
        if h > 5:
            for i in range(-s, s): both(x0 + i, ey - 1, brow, 1)
        return
    if h > 5:
        up = ey - 1 - (s > 1)
        for i in range(-s, s):
            lift = {"angry": 1 if i >= 0 and s > 1 else 0, "sleepy": 0, "old": 0}.get(mood, 0)
            if x0 + i >= 0 and mood != "sleepy": both(x0 + i, up + lift, brow, 5 if mood == "old" else 1)
        if mood == "angry" and s == 1: both(x0, ey - 1, brow, 0), both(x0 - 1, ey - 1, brow, 2)
    if h > 6:
        my, half = min(h - 2, ey + tall + max(1, round(h * .1))), max(1, round(w * .14))
        for x in range(half): both((w - 1) // 2 - x, my, brow, 1)
        if mood == "angry": both((w - 1) // 2 - half, my + 1, brow, 1)


def mob_face(pattern, w, h, colour, seed=0, face="front"):
    """One side of a model box, w x h pixels."""
    w, h = max(1, int(w)), max(1, int(h))
    pat, _, mood = pattern.partition(":")
    g = rng(pattern, w, h, colour, seed, face)
    a = Art(w, h)
    x, y = a.X, a.Y
    R = ramp(colour, .62)
    big = max(w, h, 16)
    big += -big % 16
    nz = lambda cx, cy: noise(g, cx, cy, big)[:h, :w]
    k = {"top": .8, "bottom": -1.3, "back": -.25}.get(face, 0)
    t = np.full((h, w), 3.0) + k
    if face not in ("top", "bottom"):
        t += np.interp(y, [0, max(h - 1, 1)], [.35, -.95]) if h > 2 else 0
        if h > 3: t[0] += .6; t[-1] -= .6
    if w > 3: t[:, 0] += .3; t[:, -1] -= .5
    A, m2 = 255, None
    if pat in ("plain", "eyes"): t += (nz(4, 4) > .66) * .7
    elif pat == "skin" or pat == "face": t = 3 + (t - 3) * .65 + (nz(8, 8) > .7) * .3
    elif pat == "fur":
        q = (y + np.floor(g.random(w) * 4)[None]) % 4
        t += np.where(q < 1, .9, np.where(q > 2, -.8, 0)) + (nz(4, 4) - .5) * 1.2
    elif pat in ("feathers", "scales"):
        cw, ch = (4, 4) if pat == "feathers" else (4, 3)
        i = (x + (np.floor(y / ch) % 2) * cw // 2) % cw
        j = y % ch
        e = np.minimum(i, cw - 1 - i)
        t += (j == 0) * -.7 + (i == 1) * .6 + ((j == ch - 1) & (e == 0)) * -1.6 + ((j == ch - 1) & (e > 0)) * (.8 if pat == "feathers" else -.5)
        if pat == "feathers": t += ((i == 2) & (j < ch - 1)) * -.5
        else: t += ((i == 1) & (j == 1)) * 1.0
    elif pat in ("metal", "rust"):
        s = (x + y) % 11
        t += (s < 2) * .9 + (s == 3) * .5
        if h > 7: t[h // 2] -= 1.4; t[h // 2 + 1] += .7
        if w > 5 and h > 5:
            for px, py in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)): t[py, px] = 5; t[min(py + 1, h - 1), px] = 1
        if pat == "rust":
            v = nz(4, 4) + .4 * nz(2, 2)
            m2 = v > np.quantile(v, .55)
            for px in g.integers(0, w, max(1, w // 5)): m2[h // 3:h // 3 + int(g.integers(2, 6)), px] = True
    elif pat == "cloth":
        fold = np.sin(x * 1.3 + g.random() * 6) + .6 * np.sin(x * .7 + 2)
        t += np.where(fold > .8, .7, np.where(fold < -.9, -.8, 0)) * (h > 4)
        if h > 5 and face not in ("top", "bottom"): t[h - 2] += .9 * (x[0] % 2 == 0)
    elif pat == "bone":
        t += .3 + (nz(4, 8) > .65) * .5
        for _ in range(max(1, w * h // 40)): t[int(g.integers(h)), int(g.integers(w))] -= 1.6
        if h > 5:
            px = int(g.integers(w))
            for j in range(h // 3, h // 3 + h // 3 + 1): t[min(j, h - 1), min(w - 1, max(0, px + (j // 2) % 2))] -= 1.4
    elif pat == "wood":
        along, c = (y, x) if h >= w else (x, y)
        v = g.random(64)[(c % 64).astype(int)]
        t += np.where(v > .7, -1, np.where(v < .25, .7, 0)) * (np.sin(along * .9 + v * 20) > -.5)
        if min(w, h) > 5: t[int(g.integers(2, h - 2)), int(g.integers(2, w - 2))] = .8
    elif pat == "stone":
        t += (bands(nz(4, 4) + .5 * nz(8, 2), .25, .75) - 1) * .8
        if h > 4 and w > 4:
            py, px = int(g.integers(1, h - 2)), int(g.integers(0, w - 3))
            for i in range(min(5, w - px)): t[min(h - 1, py + i // 2), px + i] = 1; t[min(h - 1, py + i // 2 + 1), px + i] += .8
    elif pat == "paper":
        R = ramp(colour, .5)
        t = 3 + (t - 3) * .6 + ((x == 0) | (y == 0)) * .6
        if w > 4 and h > 4: t += (abs((x + y) - (w + h) // 2) < .6) * -.8 + (abs((x + y) - (w + h) // 2 - 1) < .6) * .6
    elif pat == "chalk":
        R = ramp(colour, .5)
        t += (bands(nz(8, 2) + .4 * nz(2, 2), .3, .7) - 1) * .8
    elif pat == "stripes":
        q = ((y if h >= w else x) + np.rint(1.2 * np.sin((x if h >= w else y) * .8))) % 5
        t -= (q < 2) * 1.7
    elif pat == "spots":
        for _ in range(max(1, w * h // 26)):
            px, py, r = g.random() * w, g.random() * h, 1 + g.random() * .9
            t += (a.dist(px, py) <= r) * (1.4 if a.dist(px, py).min() < 9 else 0)
        t = np.minimum(t, 4.9)
    elif pat == "glow":
        R = glow(colour)
        r = np.hypot((x - (w - 1) / 2) / max(w, 1), (y - (h - 1) / 2) / max(h, 1)) * 2
        t = 5 - r * 1.9 + (nz(4, 4) > .7) * .5
    elif pat == "glass":
        t = 3 + ((x + y) % 9 < 2) * 1.5 + ((x == 0) | (y == 0)) * 1.4 - ((x == w - 1) | (y == h - 1)) * .8
        edge = (x == 0) | (y == 0) | (x == w - 1) | (y == h - 1)
        A = np.where(edge, 230, 150)
    elif pat == "letters":
        t = 3 + (t - 3) * .6
        ink = (y % 3 == 1) & (x > 0) & (x < w - 1) & (g.random((h, w)) > .22) & ((x < w * .7) | (np.floor(y / 3) % 3 != 2))
        m2 = ink if min(w, h) > 2 else None
    a.put(np.ones((h, w), bool), R, t)
    a.a[:] = A
    if m2 is not None: a.put(m2, ramp("#a5522a" if pat == "rust" else "#4a5680", .6), np.clip(t + .2, 1.6, 4) if pat == "rust" else 3)
    if face == "front":
        dark, white = ramp("#241a30"), ramp("#f4f1ea")
        if pat == "face" and mood != "none": eyes(a, w, h, mood or "calm", white, dark, ramp(mix(colour, "#2a1420", .35)) if mood != "old" else ramp("#d8d4cc"))
        if pat == "eyes": eyes(a, w, min(h, max(5, h)), "creature", white, dark, R)
    return a.img()


# ---------------------------------------------------------------- icon and sheet

SAMPLE = {
    "stone": ["#8c8a94"], "bricks": ["#c9b48a", "#8b7a5e"], "tiles": ["#7f9a94", "#d8b25a"], "planks": ["#b58a55"], "log": ["#6b4f38", "#c9a26a"], "metal": ["#a9b2ba"], "plate": ["#5d5a66", "#c08a4a"], "grate": ["#6a6472"], "cloth": ["#b8493b"],
    "quilt": ["#8d8fdc", "#f4e8c9", "#e59ab0"], "carpet": ["#8a2f42", "#d9b45a", "#f0dfb0"], "glass": ["#8fc6d6"], "ice": ["#9cc8e8"], "dirt": ["#7a5638"], "sand": ["#e2cf98"], "gravel": ["#8a8580"], "grass": ["#7fae4e", "#7a5638"], "moss": ["#6b8f45"],
    "paper": ["#ece2c8"], "chalk": ["#e8e6de"], "blueprint": ["#2f65ad"], "letters": ["#e6d8b4"], "bone": ["#e6dcc0"], "crystal": ["#8f6fd6"], "ore": ["#7d7a86", "#ff9a3a"], "rust": ["#7f8890"], "baize": ["#2c7350"], "parquet": ["#b07c46"], "marble": ["#ece8e2"],
    "plaster": ["#efc9a4"], "roof_tiles": ["#59657a"], "leaves": ["#5f9440"], "lamp": ["#4a4048", "#ffc45a"], "lantern": ["#8a6a3a", "#ffb84a"], "plant": ["#6fa34c", "#c8743a"], "flower": ["#d8607a", "#5c8a45", "#f3cf62"], "crop": ["#7f9f45", "#e8c458"],
    "vine": ["#4f8a48", "#e59ab0"], "web": ["#e8e8f0"], "smooth": ["#c8c2b4"], "stripes": ["#5f7fb8", "#f1e8d0"], "checker": ["#3d3a44", "#e8e0d0"], "circuit": ["#2f5a50", "#7dffb0"], "scales": ["#3f8a86"], "wax": ["#efdfae"], "gold": ["#e6b43a"]}


def icon():
    """The mod icon: an unfinished map, coloured in only inside the knotted cord."""
    a, x, y = Art(64), 31.5, 27
    X, Y, d = a.X, a.Y, a.dist(x, y)
    P, B, I = ramp("#ecdfbd", .8), ramp("#8fb0cf", .6), ramp("#5a6f96")
    sheet_ = (X >= 2) & (X <= 61) & (Y >= 2) & (Y <= 61) & (X + Y <= 108)
    a.fill(sheet_, P, 3.2)
    a.put(erode(sheet_, 2) & ((X % 8 == 5) | (Y % 8 == 5)), B, 3.6)
    for pts in (((3, 45), (13, 38), (11, 60)), ((46, 3), (52, 13), (61, 11)), ((3, 17), (9, 12), (12, 3)), ((40, 61), (44, 54), (54, 52))):
        m, *_ = a.stroke(bez(*pts), .6)
        a.put(m & erode(sheet_), I, 3)
    for q in range(4): a.dot(7 + q * 2, 53 - q * 2 + (q == 2), ramp("#c8402f"), 3)
    curl = (X + Y > 95) & (X + Y <= 108) & (X >= 47) & (Y >= 47) & sheet_
    a.fill(curl, P, 4), a.put(curl & (X + Y > 104), P, 1.6), a.put(sheet_ & (X + Y > 91) & (X + Y <= 95) & (X >= 45) & (Y >= 45), P, 1.8)
    sky, hill = ramp("#33407a"), ramp("#2f5a58")
    a.put(d <= 17, sky, np.where(d < 9, 3, np.where(d < 13, 2.4, 1.6)) + (Y > y + 2) * .6)
    for i, j in ((21, 20), (26, 14), (41, 18), (44, 26), (37, 13), (19, 28)): a.dot(i, j, ramp("#fff0c0"), 5)
    ground = (d <= 17) & (Y >= 35.5 - 3.4 * np.cos((X - x) / 11))
    a.fill(ground, hill, 2.4)
    wall, roof = (abs(X - x) <= 6) & (Y >= 25) & (Y <= 34), (Y >= 16) & (Y <= 25) & (abs(X - x) <= (Y - 15) * .95)
    a.fill((abs(X - 36) <= 1) & (Y >= 15) & (Y <= 22), ramp("#7a5a56"), 3)
    a.fill(wall, ramp("#6d5a6e"), 3), a.fill(roof, ramp("#8d3f42"), 3)
    a.put(roof & (Y % 3 == 0) & (rim(roof) == 0), ramp("#8d3f42"), 1.8)
    halo = (np.hypot(X - x, Y - 29) <= 5) & wall
    a.put(halo, ramp("#b98656"), 3)
    G = glow("#ffb63e")
    win = (abs(X - x) <= 2) & (Y >= 27) & (Y <= 32)
    a.put(win, G, np.where(X + Y < 61, 5, 4)), a.put(win & (Y == 29), G, 1), a.put((abs(X - x) <= 2.6) & (Y == 33), ramp("#6d5a6e"), 5)
    a.put((abs(X - x) <= (Y - 33) * .8 + 1) & (Y > 34) & (Y < 40) & ground, ramp("#c9a04c"), np.where(Y < 37, 3, 2))
    b = Art(64)
    cord(b, x, y, 18.5, ramp("#3f78c4"), 3.1)
    b.outline()
    on = b.a > 0
    drop = np.roll(on, (2, 2), (0, 1)) & ~on & sheet_ & (d > 18)
    a.rgb[drop] = a.rgb[drop] * .68 + SHADE * .06
    a.rgb[on], a.a[on] = b.rgb[on], 255
    out = Path(__file__).resolve().parents[1] / "src/main/resources/assets/worldkeepers/icon.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    a.outline().img().resize((128, 128), 0).save(out)
    return out


def test():
    """Every look, shape, style and pattern with short and long colour lists: right size, not empty, same twice."""
    C = ["#5b4d55", "#b07a4c", "#ff8f2a", "#332a35"]
    for look in LOOKS + ["door:planks", "tall:plant", "tall:flower", "tall:crop"]:
        for n in range(1, 5):
            for seed in range(6):
                for i in block(look, C[:n], seed).values(): assert i.size == (16, 16) and i.getbbox(), look
        assert block(look, C, 3)[(k := next(iter(block(look, C, 3))))].tobytes() == block(look, C, 3)[k].tobytes(), look
        if look in LOOKS and look not in CUTOUT | TRANSLUCENT: assert all(i.getextrema()[3] == (255, 255) for i in block(look, C, 1).values()), look
    for shape in SHAPES:
        for n in range(1, 5): assert item(shape, C[:n]).size == (16, 16)
    for st in STYLE:
        for t in TYPES + ["bow_0", "bow_1", "bow_2"]:
            for seed in range(4): assert weapon(st, t, C[:seed], seed).size == (32, 32)
    for w in ("heavy", "medium", "light"): assert armour(C[:1], w)[0].size == (64, 32)
    for p in PATTERNS + ["face:" + m for m in MOODS]:
        for w, h in ((1, 1), (2, 3), (4, 4), (5, 7), (8, 8), (13, 9), (24, 30), (48, 6)):
            for f in ("front", "back", "left", "right", "top", "bottom"): assert mob_face(p, w, h, "#a5714a", 1, f).size == (w, h)


def sheet(path=None, parts=()):
    """Everything on one picture: build/look/paint.png"""
    on = lambda p: not parts or p in parts
    out = Image.new("RGBA", (1720, 6000), "#6f7f8c")
    d = ImageDraw.Draw(out)
    pos = [8, 8, 0]

    def put(img, k, label=""):
        w, h = img.width * k, img.height * k
        if pos[0] + max(w, 40) > out.width - 8: pos[0], pos[1], pos[2] = 8, pos[1] + pos[2] + 16, 0
        i = img.resize((w, h), 0)
        out.paste(i, (pos[0], pos[1]), i)
        d.text((pos[0], pos[1] + h + 1), label, fill="#ffffff")
        pos[0] += max(w, 6 * len(label)) + 8
        pos[2] = max(pos[2], h)

    def row(): pos[0], pos[1], pos[2] = 8, pos[1] + pos[2] + 18, 0

    if on("blocks"):
        for l in LOOKS:
            b = block(l, SAMPLE.get(l, ["#a49a88", "#d9a441", "#7fd0e8"]), 1)
            if l in PLANTS:
                for s in range(1, 6): put(block(l, SAMPLE.get(l, ["#a49a88", "#d9a441", "#7fd0e8"]), s)["all"], 5, l if s == 1 else "")
                continue
            for key in ("all",) if "side" not in b else ("side", "top"):
                i = Image.new("RGBA", (32, 32))
                for y in (0, 16):
                    for x in (0, 16): i.paste(b[key], (x, y))
                put(i, 5, f"{l} {key}" if key != "all" else l)
        for l in ("planks", "plate"):
            b = block("door:" + l, SAMPLE.get(l, ["#a49a88", "#d9a441", "#7fd0e8"]), 1)
            i = Image.new("RGBA", (16, 32))
            i.paste(b["top"], (0, 0)), i.paste(b["bottom"], (0, 16)), put(i, 5, "door")
        for l in ("plant", "flower", "crop"):
            b = block("tall:" + l, SAMPLE.get(l, ["#a49a88", "#d9a441", "#7fd0e8"]), 3)
            i = Image.new("RGBA", (16, 32))
            i.paste(b["top"], (0, 0)), i.paste(b["bottom"], (0, 16)), put(i, 5, "tall")
        row()
    if on("items"):
        for n, s in enumerate(SHAPES):
            put(item(s, [["#d9a441", "#7fb4d8", "#c8563f", "#d8cfae", "#6fa34c", "#9a6fc8", "#c9d2da"][n % 7]] if s not in ("letter", "map", "bone", "tooth", "ticket", "tag", "cord") else ["#3f6fb8" if s == "cord" else "#e8dcb8"]), 5, s)
        row()
    if on("weapons"):
        for st in STYLE:
            for t in TYPES[:3] + ["bow_0", "bow_2"] + TYPES[3:]: put(weapon(st, t), 3, f"{st} {t}" if t == "sword" else t)
            row()
    if on("armour"):
        for n, c in enumerate((["#5b4d55", "#b07a4c", "#ff8f2a"], ["#efe9df", "#e3b045", "#8ab4d8"], ["#5f7fb8"])):
            for w in ("heavy", "medium", "light"):
                a, b, i = armour(c, w)
                put(dress(a, b), 5, w), put(a, 3), put(b, 3)
                for k, v in i.items(): put(v, 4, k)
                row()
    if on("mobs"):
        for n, p in enumerate(PATTERNS + ["face:" + m for m in MOODS]):
            c = {"face": "#d9a078", "skin": "#d9a078", "bone": "#e6dcc0", "paper": "#ece2c8", "letters": "#ece2c8", "chalk": "#e8e6de", "metal": "#8c98a4", "rust": "#8c98a4", "wood": "#a3733f", "stone": "#8c8a94", "fur": "#a5714a", "glow": "#ffb04a", "glass": "#8fc6d6"}.get(p.split(":")[0], "#6f8fa8")
            for w, h, f in ((8, 8, "front"), (12, 14, "front"), (16, 12, "left"), (8, 4, "top")): put(mob_face(p, w, h, c, 1, f), 5, p if w == 8 and h == 8 else "")
        row()
    path = Path(path or Path(__file__).resolve().parents[1] / "build/look/paint.png")
    path.parent.mkdir(parents=True, exist_ok=True)
    out.crop((0, 0, out.width, pos[1] + 8)).convert("RGB").save(path)
    return path


def dress(l1, l2):
    """Front and back view of worn armour, to judge the cut."""
    o = Image.new("RGBA", (40, 34), "#8a93a0")
    skin = "#c79a78"
    d = ImageDraw.Draw(o)
    for x0, back in ((1, 0), (21, 1)):
        for x, y, w, h in ((5, 1, 8, 8), (5, 9, 8, 12), (1, 9, 4, 12), (13, 9, 4, 12), (5, 21, 4, 12), (9, 21, 4, 12)): d.rectangle((x0 + x, y, x0 + x + w - 1, y + h - 1), fill=skin if y < 9 else "#8d7a6a")

        def lay(img, u, v, w, h, x, y, flip=False):
            i = img.crop((u, v, u + w, v + h))
            o.alpha_composite(i.transpose(Image.FLIP_LEFT_RIGHT) if flip else i, (x0 + x, y))
        b = 1 if back else 0
        lay(l2, 20 + 12 * b, 20, 8, 12, 5, 9)
        for x, f in ((5, False), (9, True)): lay(l2, 4 + 8 * b, 20, 4, 12, x, 21, f), lay(l1, 4 + 8 * b, 20, 4, 12, x, 21, f)
        lay(l1, 20 + 12 * b, 20, 8, 12, 5, 9)
        for x, f in ((1, False), (13, True)): lay(l1, 44 + 8 * b, 20, 4, 12, x, 9, f)
        lay(l1, 8 + 16 * b, 8, 8, 8, 5, 1), lay(l1, 40 + 16 * b, 8, 8, 8, 5, 1)
    return o


if __name__ == "__main__":
    if sys.argv[1:] == ["test"]: test()
    elif sys.argv[1:] == ["icon"]: print(icon())
    else: print(sheet(parts=sys.argv[1:]))
