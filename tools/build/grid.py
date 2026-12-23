"""Voxel canvas for buildings. World coordinates, x east, y up, z south. Stairs climb toward `facing`, so inward facing suits both roofs and corbels."""
import json, math
import numpy as np
from pathlib import Path
DIRS = {'north': (0, -1), 'south': (0, 1), 'west': (-1, 0), 'east': (1, 0)}
OPP = {'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}

def noise(shape, cell, seed):
    r = np.random.default_rng(seed); a, b = shape; g = r.random((a // cell + 3, b // cell + 3))
    x, z = np.meshgrid(np.arange(a) / cell, np.arange(b) / cell, indexing='ij'); i, j = x.astype(int), z.astype(int); u, v = x - i, z - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return ((g[i, j] * (1 - u) + g[i + 1, j] * u) * (1 - v) + (g[i, j + 1] * (1 - u) + g[i + 1, j + 1] * u) * v) * 2 - 1

def toward(dx, dz):
    """Facing name of the main axis of a vector."""
    return ('east' if dx > 0 else 'west') if abs(dx) > abs(dz) else ('south' if dz > 0 else 'north')

class Grid:
    def __init__(s, origin, size):
        s.o, s.n = origin, size; s.a = np.zeros(size, np.uint16); s.pal = {'minecraft:air': 0}; s.commands = []; s.rng = np.random.default_rng(7); s.h = s.rng.random(size, np.float32)
    def id(s, b):
        if ':' not in b: b = 'minecraft:' + b
        return s.pal.setdefault(b, len(s.pal))
    def inside(s, x, y, z): return all(0 <= c - o < n for c, o, n in zip((x, y, z), s.o, s.n))
    def set(s, x, y, z, b):
        x, y, z = int(math.floor(x)), int(math.floor(y)), int(math.floor(z))
        if not s.inside(x, y, z): return
        i = (x - s.o[0], y - s.o[1], z - s.o[2])
        if callable(b): b = b(x, y, z, s.h[i])
        if b: s.a[i] = s.id(b)
    def get(s, x, y, z):
        if not s.inside(x, y, z): return 'minecraft:air'
        if not hasattr(s, 'names') or len(s.names) != len(s.pal): s.names = list(s.pal)
        return s.names[s.a[x - s.o[0], y - s.o[1], z - s.o[2]]]
    def air(s, x, y, z): return s.get(int(x), int(y), int(z)) == 'minecraft:air'
    def box(s, x0, y0, z0, x1, y1, z1, b):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): s.set(x, y, z, b)
    def save(s, d, shots):
        d = Path(d); d.mkdir(parents=True, exist_ok=True)
        (d / 'build.bin').write_bytes(s.a.transpose(1, 2, 0).astype('<u2').tobytes())
        (d / 'build.json').write_text(json.dumps(dict(origin=s.o, size=s.n, palette=list(s.pal), commands=s.commands, shots=shots)))
        print('blocks', int((s.a > 0).sum()), 'kinds', len(s.pal))

def mix(*pairs):
    """Random texture: mix(('stone_bricks', 6), ('andesite', 2))"""
    names = [p[0] for p in pairs]; c = np.cumsum([p[1] for p in pairs], dtype=float); c /= c[-1]
    return lambda x, y, z, r: names[int(np.searchsorted(c, r))]

def ramp(y0, y1, *mats):
    """Vertical gradient between materials, with ragged borders."""
    def f(x, y, z, r):
        t = (y - y0) / max(1, y1 - y0) * (len(mats) - 1) + (r - .5) * .9
        m = mats[max(0, min(len(mats) - 1, round(t)))]
        return m(x, y, z, (r * 7.13) % 1) if callable(m) else m
    return f

def roof(g, cells, f, block, stair=None, slab=None):
    """Covers cells with the height field f(x, z): stairs climb uphill, slabs close flat tops. Hollow underneath."""
    cells = set(cells)
    for x, z in cells:
        t = f(x, z); top = math.floor(t); v = lambda a, b: f(a, b) if (a, b) in cells else t - 1
        gx, gz = v(x + 1, z) - v(x - 1, z), v(x, z + 1) - v(x, z - 1)
        low = math.floor(min(v(x + 1, z), v(x - 1, z), v(x, z + 1), v(x, z - 1)))
        for y in range(min(low, top - 1) + (0 if low < top - 1 else 1), top): g.set(x, y, z, block)
        if not stair: g.set(x, top, z, block)
        elif max(abs(gx), abs(gz)) < .45: g.set(x, top, z, f'{slab}[type=bottom]' if t % 1 < .5 else block)
        else: g.set(x, top, z, f'{stair}[facing={toward(gx, gz)}]')

def disc(cx, cz, r):
    n = int(r) + 1
    return [(cx + i, cz + j) for i in range(-n, n + 1) for j in range(-n, n + 1) if i * i + j * j <= r * r + .3]

def rect(x0, z0, x1, z1): return [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)]

def arch(i, w, h):
    """Top of a pointed arch opening of half width w at offset i."""
    return h + math.sqrt(max(0, (2 * w + 1) ** 2 - (abs(i) + w + .5) ** 2)) * .8

def window(g, x, y, z, out, w, h, glass, trim, deep=2, mullion=None):
    """Pointed window centred on a wall cell. out is the facing of the outside."""
    ax = (1, 0) if out in ('north', 'south') else (0, 1); o = DIRS[out]
    for i in range(-w - 1, w + 2):
        top = math.ceil(arch(i, w, h)) if abs(i) <= w else h
        for j in range(-1, top + 2):
            X, Z = x + ax[0] * i, z + ax[1] * i
            if abs(i) <= w and 0 <= j < top:
                for d in range(deep): g.set(X - o[0] * d, y + j, Z - o[1] * d, 'air')
                bar = mullion and (i == 0 and w > 0 or w > 2 and abs(i) == 2 or j in (h // 2, h))
                g.set(X - o[0], y + j, Z - o[1], mullion if bar else glass)
            else: g.set(X, y + j, Z, trim)
    for i in range(-w - 1, w + 2): g.set(x + ax[0] * i + o[0], y - 1, z + ax[1] * i + o[1], None if not trim else SILL.format(OPP[out]))
SILL = 'stone_brick_stairs[facing={},half=top]'
