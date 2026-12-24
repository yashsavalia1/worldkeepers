#!/usr/bin/env python3
"""light.py [ns | ns:build ...]   where it is too dark at night, from the finished plans: rooms, streets, squares and the ways to every mark
light.py --lamps ...            also lamps that would lift it, the most useful first, each calculated. Positions are relative to the base cell, as in the content files
light.py --test                 fails when a place marked safe is darker than light_limits.json allows. Runs with every game test
light.py selftest
What counts is what one sees: the block light, and the light a world has by itself (sky(light=...), in the darkest state the story can give it). Aims in AIM, dark on purpose in DARK."""
import functools, gzip, hashlib, json, math, os, re, struct, sys, time
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parent.parent; GEN = ROOT / 'src/main/generated/wk'
# What every block of 1.21.1 gives and stops, read from the game: id -> [states that matter, their usual values, {values: [light, dimming, quarters of its faces that stop light, height]}] or the id of a block just like it.
TABLE = Path(__file__).with_name('light_blocks.json')
OWNER = ROOT / '.owner'; MAIN = Path(OWNER.read_text().splitlines()[0]) if OWNER.exists() else ROOT; CACHE = MAIN / 'build/light'
FILE = Path(__file__).with_name('light_limits.json'); LIMITS = json.loads(FILE.read_text()) if FILE.exists() else {}
DIRS = ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))
# Dark on purpose: (build, where, why, and what guides the player there). where: None for all of it, a box relative to the base cell, 'off the way', or kinds like 'room square' that may be dark off the way to the marks.
DARK = [
    ('bone_orchard:mem_kitchen', None, 'a memory he only knows by feet and voices; a ring of light moves along the way, the bar says when one leaves it'),
    ('bone_orchard:mem_crossroads', None, 'the same'),
    ('bone_orchard:mem_holding', None, 'the same'),
    ('last_migration:bide', 'off the way', 'the town went out thirty years ago and lights up with the ending; stones that glow in the floor are the one short way down'),
    *((f'buried_sun:stoke{x}', 'room square', 'back corners of private houses and the far edges of the squares; every street, stair and door has a lamp') for x in ('', '_open', '_keep', '_free', '_share', '_breach')),
    ('seventh_expedition:coupling', 'off the way', 'after "free" the Line is let go and its big lights go out with it; lanterns people hung along every way'),
    ('museum:last_1', 'street room', 'the last exhibit while it is only a drawing; the one lit window of the map stall is what one is meant to see'),
]
OPEN = re.compile(r'(_door|_gate|trapdoor)$')
CLIMB = re.compile(r'ladder|vine|scaffolding|water$|rope')


def read(p):
    """Head, cells as x, y, z (0: the ground stays as it is), names."""
    with gzip.open(p) as f: raw = f.read()
    n = struct.unpack('>i', raw[:4])[0]; h = json.loads(raw[4:4 + n]); x, y, z = h['size']
    return h, np.frombuffer(raw, '<u2', offset=4 + n).reshape(y, z, x).transpose(2, 0, 1), h['palette']


@functools.cache
def world(ns): f = GEN / f'{ns}.json'; return json.loads(f.read_text()) if f.exists() else {'blocks': []}  # none for the blocks of other mods
@functools.cache
def vanilla(): return json.loads(TABLE.read_text())
@functools.cache
def own(ns): return {b['id']: b for b in world(ns)['blocks']}


@functools.cache
def block(name):
    """(emission, dimming, faces, height of its top or 0 if one walks through)"""
    id, _, st = name.partition('['); id = id if ':' in id else 'minecraft:' + id; st = dict(x.split('=') for x in st.rstrip(']').split(',') if '=' in x) if st else {}; ns = id.split(':')[0]
    if ns != 'minecraft':
        b = own(ns).get(id); part = None
        if not b: id, _, part = id.rpartition('_'); b = own(ns).get(id)
        if not b: return 0, 0, '', 1  # registered in Java
        if part == 'wall': return b['light'], 0, '', 1.5
        if part: return (b['light'], *block(f'minecraft:oak_{part}[{",".join(f"{k}={v}" for k, v in st.items())}]')[1:])
        s = b['shape']; clear = not b['solid'] or b['layer'] != 'solid' or s in ('plant', 'tall_plant', 'pane', 'carpet', 'leaves', 'ladder', 'fence', 'door', 'prop')
        return b['light'], 0 if clear else 15, '', 0 if not b['solid'] or s in ('plant', 'tall_plant', 'ladder', 'door') else .06 if s == 'carpet' else 1
    v = vanilla()[id[10:]]; keys, usual, v = vanilla()[v] if isinstance(v, str) else v; return tuple(v[','.join(st.get(k, d) for k, d in zip(keys, usual))])


def cells(a, names, gy):
    """The build with a rim that lets nothing out: emission, dimming, faces that stop light."""
    info = [block(n) for n in names]; k = np.pad(a, 1); Y = np.arange(-1, k.shape[1] - 1)[None, :, None]
    dim = np.maximum(1, np.array([0] + [i[1] for i in info])[k]).astype(np.int8); dim[(k == 0) & np.broadcast_to(Y <= gy, k.shape)] = 15
    for s in (0, -1): dim[s] = 99; dim[:, s] = 99; dim[:, :, s] = 99
    face = np.zeros((len(names) + 1, 6), np.uint8)
    for i, t in enumerate(info, 1):
        if t[2]: face[i] = [int(c, 16) for c in t[2]]
    return np.array([0] + [i[0] for i in info], np.int8)[k], dim, face, k


def flood(c, L):
    """Spreads the light in L (changed in place) as the game's BlockLightEngine does."""
    _, dim, face, a = c; shape = a.shape; L = L.ravel(); dim = dim.ravel(); a = a.ravel(); shaped = face.any(1); step = [x * shape[1] * shape[2] + y * shape[2] + z for x, y, z in DIRS]; wait = [[] for _ in range(16)]; lit = np.nonzero(L > 1)[0]
    for v in range(2, 16): wait[v].append(lit[L[lit] == v])
    for v in range(15, 1, -1):
        at = np.unique(np.concatenate(wait[v])); at = at[L[at] == v]
        for d in range(6):
            to = at + step[d]; k = (to >= 0) & (to < L.size); o = at[k]; to = to[k]; new = v - dim[to]; k = new > L[to]; o = o[k]; to = to[k]; new = new[k]; s = shaped[a[o]] | shaped[a[to]]
            if s.any(): k = ~(s & ((face[a[o], d] | face[a[to], d ^ 1]) == 15)); to = to[k]; new = new[k]
            L[to] = new
            for w in np.unique(new): w > 1 and wait[w].append(to[new == w])
    return L.reshape(shape)


def sky(c):
    """Daylight: 15 under the open sky, one less for every step below a roof."""
    _, dim, face, a = c; stops = (dim > 1) | (face[:, 2] == 15)[a] | (face[:, 3] == 15)[a]; stops[:, -1] = False; open_ = np.flip(np.cumsum(np.flip(stops, 1), 1), 1) == 0; L = np.where(open_, 15, 0).astype(np.int8); L[dim == 99] = 0
    return flood(c, L)


class Walk:
    """Where one can put the feet, coming in from outside or from a mark, and the shortest way there."""
    def __init__(s, a, names, gy, marks):
        info = [block(n) for n in names]; ids = [n.partition('[')[0] for n in names]; Y = np.arange(a.shape[1])[None, :, None]
        top = np.array([0.] + [0 if OPEN.search(n) else i[3] for n, i in zip(ids, info)])[a]; top[(a == 0) & (Y <= gy)] = 1
        climb = np.array([False] + [bool(CLIMB.search(n)) for n in ids])[a]; wet = np.array([False] + [n.endswith(('water', 'lava')) for n in ids])[a]; low = top <= .5; head = np.zeros(a.shape, bool); head[:, :-1] = top[:, 1:] == 0; under = np.zeros(a.shape); under[:, 1:] = top[:, :-1]
        stand = low & head & ((under >= 1) & (under <= 1) | (top > 0) | climb | np.roll(climb, 1, 1)); stand[:, [0, -1]] = False; rim = ((1, 1), (4, 4), (1, 1)); p = np.pad(stand, rim); s.shape = nx, ny, nz = p.shape; s.st = p.ravel(); cl = np.pad(climb, rim).ravel(); f = np.pad(low, rim).ravel(); s.top = top; n = s.st.size
        s.came = np.full(n, -1, np.int64); seen = np.zeros(n, bool); q = np.zeros(p.shape, bool); g = q[1:-1, 4:-4, 1:-1]; y0 = max(0, gy - 1); door = [m['p'] for m in marks if m['k'].split(':')[-1] == 'spawn']
        if door:
            for x, y, z in door: g[max(0, x - 1):x + 2, max(0, y - 1):y + 2, max(0, z - 1):z + 2] = True
        else: g[[0, -1], y0:gy + 4] = True; g[:, y0:gy + 4, [0, -1]] = True
        for turn in range(2):  # first from the door, then from marks the walk above did not reach
            at = np.nonzero(q.ravel() & s.st & ~seen)[0]; seen[at] = True
            while at.size:
                to, of = [], []
                def go(b, o): k = s.st[b] & ~seen[b]; to.append(b[k]); of.append(o[k])
                o = at[cl[at]]; go(o + nz, o); o = at[cl[at - nz]]; go(o - nz, o)
                for d in (ny * nz, -ny * nz, 1, -1):
                    b = at + d; go(b, at); k = f[at + 2 * nz]; go(b[k] + nz, at[k]); k = f[b] & ~s.st[b]; go(b[k] - nz, at[k])  # one step down: whoever falls further does not walk
                to = np.concatenate(to); at, i = np.unique(to, return_index=True); s.came[at] = np.concatenate(of)[i]; seen[at] = True
            q[:] = False
            for m in marks: x, y, z = m['p']; g[max(0, x - 1):x + 2, max(0, y - 1):y + 2, max(0, z - 1):z + 2] = True
        s.seen = seen; s.feet = seen.reshape(p.shape)[1:-1, 4:-4, 1:-1] & ~wet

    def way(s, marks):
        """The cells of the shortest ways to all marks."""
        out = np.zeros(s.seen.size, bool); nx, ny, nz = s.shape
        for m in marks:
            x, y, z = m['p']; near = [((a + 1) * ny + b + 4) * nz + c + 1 for _, a, b, c in sorted((abs(i) + abs(j) + abs(k), x + i, y + j, z + k) for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1)) if 0 <= a < nx - 2 and 0 <= b < ny - 8 and 0 <= c < nz - 2]; i = next((i for i in near if s.seen[i]), -1)
            while i >= 0 and not out[i]: out[i] = True; i = s.came[i]
        return out.reshape(s.shape)[1:-1, 4:-4, 1:-1] & s.feet


# --- what is dark -----------------------------------------------------------------------------------------------------
AIM = dict(square=10, street=8, room=8, way=8, deep=5)  # deep: the way to every mark where it is not marked safe
STREET = re.compile(r'(cobble|paving|path|road|street|brick|planks|polished|smooth_|flagstone|marble|limewash|parquet|carpet)'); ROOF = re.compile(r'shingle|roof|thatch|leaves|(slate|deepslate|copper).*tiles?')
WILD = re.compile(r':(.*_)?(grass|grass_block|dirt|moss|moss_block|mud|sand|gravel|loam|leaves|podzol|snow|snow_block|clay|farmland|roots|mycelium|stone|leaves|cap|log|wood|stem)(\[|$)')
bright = lambda l: l / (60 - 3 * l)  # of a light level, as in LightTexture


@functools.cache
def jobs():
    """build -> (safe, the build it is another state of, how it gets into the world)"""
    out = {}
    for ns in json.loads((GEN / 'index.json').read_text()):
        d = world(ns); B = {b['id']: b for b in d['builds']}; sites = {s['id']: s for s in d['sites']}; arrival = (d.get('world') or {}).get('arrival')
        for b in B: out[b] = [b == arrival, None, 'arrival' if b == arrival else 'prefab' if B[b]['prefab'] else 'java']
        for s in d['sites'] + d['repeats']:
            for b in (s['build'], s.get('mirror')):
                if b: out[b] = [out.get(b, [False])[0] or bool(s.get('safe')), None, 'site']
        for c in d['changes']:
            for o in c['ops']:
                on = (sites.get(o.get('site'), {}).get('build') or (arrival if o.get('site') in ('arrival', arrival, ns) else None)) if o['op'] == 'put' else None
                if on and o['build'] in B and out[o['build']][2] == 'java': out[o['build']] = [out[on][0], on, 'change']
    return out


@functools.cache
def looks(ns):
    """Every state the sky of a world can have, as client/world/Sky.java shows it: (light everything has by itself, how much of the daylight reaches the ground at the darkest hour). In the first city the game's own night."""
    W = world(ns).get('world') or {}
    if ns == 'firstmark' or not W.get('gen'): return ((0, 0),)
    out = set()
    for k in [W['sky'], W.get('mirror_sky')] + [o['sky'] for c in world(ns)['changes'] for o in c['ops'] if o['op'] == 'skylook']:
        if not k: continue
        t = k.get('time') if k.get('time') is not None else None if k.get('day', True) else 18000; light = max(.1, k.get('light') or .1); night = t is not None and t > 12500; q = ((t or 0) / 24000 - .25) % 1; q = (q * 2 + .5 - math.cos(q * math.pi) / 2) / 3
        out.add((max(light, .3) if night else light, 0 if t is None or W['gen']['kind'] == 'cavern' else max(.72 if night else 0, min(1, max(0, math.cos(q * 2 * math.pi) * 2 + .2)) * .8 + .2)))
    return tuple(sorted(out))


class Place:
    def __init__(s, id, extra=(), swap=None):
        """extra: blocks to try, (x, y, z, id) relative to the base cell. swap: what the story exchanges, see swaps."""
        ns, _, b = id.partition(':'); s.id = id; s.h, a, s.names = read(GEN / f'builds/{ns}/{b}.wkb'); s.base = s.h['base']; s.safe, s.like, s.how = jobs().get(id, (False, None, 'java')); s.box = None; change = lambda names: [swap[0].get(n, swap[0].get(n.partition('[')[0], n)) for n in names]
        if s.like:
            on, A, more = read(GEN / f"builds/{s.like.replace(':', '/')}.wkb"); more = change(more) if swap else more
            if on['size'] != s.h['size']:  # a small building laid over a large one
                off = [q - p for p, q in zip(s.base, on['base'])]; to = tuple(slice(max(0, o), max(0, o + k)) for o, k in zip(off, a.shape)); A = A.copy(); part = a[tuple(slice(max(0, -o), max(0, min(k, n - o))) for o, k, n in zip(off, a.shape, A.shape))]; A[to] = np.where(part > 0, part + len(more), A[to]); a, s.names, s.box, s.base = A, more + s.names, to, on['base']; s.h['marks'] = [dict(m, p=[v + o for v, o in zip(m['p'], off)]) for m in s.h['marks']] + [m for m in on['marks'] if m['k'].split(':')[-1] == 'spawn']
        if swap and swap[1]: s.names = change(s.names)
        if swap: s.box = None  # the lamps go out in all of the place, not only under the new layer
        gy = s.base[1]
        if extra: a = a.copy()
        for x, y, z, m in extra: s.names = s.names + [m]; a[x + s.base[0], y + gy, z + s.base[2]] = len(s.names)
        s.a = a; s.c = cells(a, s.names, gy); s.L = flood(s.c, s.c[0].copy())[1:-1, 1:-1, 1:-1]; s.walk = Walk(a, s.names, gy, s.h['marks']); feet = s.walk.feet; least = lambda aim, amb, k, none: next((l for l in range(16) if amb + (1 - amb) * bright(l) * k >= bright(aim) - 1e-6), none); s.need = {}; open_ = any(day for _, day in looks(ns)) and sky(s.c)[1:-1, 1:-1, 1:-1]
        for k, v in AIM.items(): t = np.array([max(least(v, amb, 1, 15) if d < least(v, amb, day, 99) else 0 for amb, day in looks(ns)) for d in range(16)], np.int8); s.need[k] = np.broadcast_to(t[0], a.shape) if open_ is False else t[open_]  # block light every cell needs, by the daylight it gets
        s.solid = np.array([False] + [i[1] >= 15 or bool(i[2]) or i[3] >= 1 and i[1] != 1 for i in map(block, s.names)])[a] | (a == 0) & (np.arange(a.shape[1])[None, :, None] <= gy)
        s.up = np.full(a.shape, 99, np.int16)  # cells from here to the ceiling
        for y in range(a.shape[1] - 2, -1, -1): s.up[:, y] = np.where(s.solid[:, y + 1], 1, np.minimum(99, s.up[:, y + 1] + 1))
        s.kind = {}
        if s.how != 'prefab' or s.h['marks']:
            way = s.walk.way(s.h['marks'])
            for m in s.h['marks']: q = tuple(slice(max(0, v - 1), v + 2) for v in m['p']); way[q] |= feet[q]
            if s.safe:
                roof = [bool(ROOF.search(n)) for n in s.names]; paved = np.array([False] + [bool(STREET.search(n)) and not r for n, r in zip(s.names, roof)]); f = np.where(s.walk.top > 0, a, np.concatenate([a[:, :1] * 0, a[:, :-1]], 1)); wild = np.array([True] + [bool(WILD.search(n)) or r for n, r in zip(s.names, roof)]); room = feet & (s.up <= 9) & ~wild[f]; street = feet & ~room & paved[f]
                # A square: paved for nearly seven blocks in both directions.
                x = np.pad(np.pad(street.any(1), 3).astype(np.int32).cumsum(0).cumsum(1), ((1, 0), (1, 0))); wide = ((x[7:, 7:] - x[:-7, 7:] - x[7:, :-7] + x[:-7, :-7]) >= 44)[:, None, :]; s.kind = dict(square=street & wide, street=street & ~wide, room=room, way=way & ~street & ~room)
            else: s.kind = dict(deep=way)
            if s.box:
                for k in s.kind.values(): q = k[s.box].copy(); k[:] = False; k[s.box] = q
        for who, box, _ in DARK:
            if who == id:
                if isinstance(box, str):
                    for k, q in s.kind.items():
                        if k in box or box == 'off the way': q &= way
                else:
                    for k in s.kind.values(): k[(slice(None),) * 3 if box is None else tuple(slice(max(0, box[i] + s.base[i]), box[i + 3] + s.base[i] + 1) for i in range(3))] = False

    def dark(s, L=None):
        """Every spot with too little light: x, y, z, the light it needs."""
        L = s.L if L is None else L; out = [np.zeros((0, 4), int)]
        for k, m in s.kind.items():
            x = np.nonzero(m & (L < s.need[k])); out.append(np.stack([*x, s.need[k][x]], 1))
        return np.concatenate(out)

    def mount(s, x, y, z):
        """Where a lamp could hang over a spot: (its height, how)."""
        h = int(s.up[x, y, z])
        if 3 <= h <= 9: t = min(h - 1, 4); return y + t, 'hang' if t == h - 1 else f'chain {h - 1 - t}'
        if h <= 2: return y - 1, 'floor'
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= x + dx < s.a.shape[0] and 0 <= z + dz < s.a.shape[2] and s.solid[x + dx, y + 2, z + dz]: return y + 2, 'wall'
        return y + 3, 'post'

    def plan(s, most=60, least=3):
        """Lamps that would lift the dark spots, the most useful first, each calculated: (x, y, z, how, spots lifted, the darkest of them), and what stays dark."""
        L = np.pad(s.L, 1); inner = L[1:-1, 1:-1, 1:-1]; todo = s.dark(inner); out = []; r = np.random.default_rng(1)
        while len(todo) and len(out) < most:
            best = (0,)
            for p in todo[r.choice(len(todo), min(len(todo), 160), replace=False)]:
                y, how = s.mount(*p[:3]); n = int((15 - np.abs(todo[:, :3] - (p[0], y, p[2])).sum(1) >= todo[:, 3]).sum())
                if n > best[0]: best = (n, p, y, how)
            if best[0] < least: break
            _, p, y, how = best; at = np.array([p[0], y, p[2]]) + 1; lo = np.maximum(0, at - 16); q = tuple(slice(l, t + 17) for l, t in zip(lo, at)); dim = s.c[1][q].copy()
            for e in (0, -1): dim[e] = 99; dim[:, e] = 99; dim[:, :, e] = 99
            one = np.zeros(dim.shape, np.int8); one[tuple(at - lo)] = 15; flood((None, dim, s.c[2], s.c[3][q]), one); was = {tuple(v[:3]): int(inner[tuple(v[:3])]) for v in todo}; L[q] = np.maximum(L[q], one); rest = s.dark(inner); left = {tuple(v[:3]) for v in rest}; up = [v for k, v in was.items() if k not in left]
            if not up: todo = np.array([v for v in todo if tuple(v[:3]) != tuple(p[:3])]).reshape(-1, 4); continue
            todo = rest; out.append((int(p[0] - s.base[0]), int(y - s.base[1]), int(p[2] - s.base[2]), how, len(up), min(up)))
        return out, todo

    def seen(s):
        """Brightness (red, green, blue) of every cell at night as LightTexture mixes it, with the brightness option in the middle."""
        ns = s.id.split(':')[0]; amb, day = looks(ns)[0]; at = lambda L: amb + (1 - amb) * bright(L.astype(np.float32)); v = at(s.L) * 1.5; dark = max(day, .2); g = at(sky(s.c)[1:-1, 1:-1, 1:-1]) * dark * .95 + .05
        if ns == 'buried_sun': g = np.float32(.05)
        rgb = np.stack([v + g * (.35 + .65 * dark), v * ((v * .6 + .4) * .6 + .4) + g * (.35 + .65 * dark), v * (v * v * .6 + .4) + g], -1).clip(0, 1); rgb = rgb * .96 + .03; return (rgb + 1 - (1 - rgb) ** 4) / 2

    def near(s, x, y, z):
        """The mark next to a place, to find it."""
        m = min(s.h['marks'], key=lambda m: sum(abs(a - b - c) for a, b, c in zip(m['p'], s.base, (x, y, z))), default=None); return m['k'] if m else ''


@functools.cache
def swaps(id):
    """Exchanges of the story that put out lamps here: (block -> block, True when they come after this layer is laid and not before)."""
    d = world(id.split(':')[0]); out = []
    for c in d['changes']:
        for x in d['sites']:
            ops = [o for o in c['ops'] if o['op'] in ('put', 'swap') and o.get('site') == x['id']]; puts = [o['build'] for o in ops if o['op'] == 'put']
            if id not in (puts or [x['build']]): continue
            at = next((i for i, o in enumerate(ops) if o.get('build') == id), -1)
            out += [(o['map'], i > at) for i, o in enumerate(ops) if o['op'] == 'swap' and any(block(k)[0] > block(v)[0] for k, v in o['map'].items())]
    return out


def worst(id):
    """The building in the state with the most dark spots."""
    return max((Place(id, swap=m) for m in [None, *swaps(id)]), key=lambda p: len(p.dark()))


def one(id):
    """(spots that count, dark ones, the worst lack of light, number of them by kind), kept by content: only a changed building is calculated again."""
    ns, _, b = id.partition(':'); safe, like, how = jobs()[id]; f = GEN / f'builds/{ns}/{b}.wkb'
    if how == 'prefab' and not next(x for x in world(ns)['builds'] if x['id'] == id).get('marks', 1): return id, [0, 0, 0, {}]
    made = [Path(__file__), TABLE, f] + ([GEN / f"builds/{like.replace(':', '/')}.wkb"] if like else [])
    key = hashlib.sha1(b''.join(p.read_bytes() for p in made) + repr((looks(ns), swaps(id), safe, like, how, sorted((i, x['light'], x['shape'], x['layer'], x['solid']) for i, x in own(ns).items()))).encode()).hexdigest()[:20]; c = CACHE / f'{ns}.{b}.json'
    if c.exists():
        try: k, v = json.loads(c.read_text())
        except ValueError: k = ''
        if k == key: return id, v
    p = worst(id); d = p.dark(); kinds = {k: int((q & (p.L < p.need[k])).sum()) for k, q in p.kind.items()}; v = [sum(int(k.sum()) for k in p.kind.values()), len(d), int((d[:, 3] - p.L[tuple(d[:, :3].T)]).max()) if len(d) else 0, {k: n for k, n in kinds.items() if n}]
    CACHE.mkdir(parents=True, exist_ok=True); t = c.with_suffix(f'.{os.getpid()}'); t.write_text(json.dumps([key, v])); t.replace(c); return id, v


def lamps(id):
    p = worst(id); d = p.dark(); out, left = p.plan(); return id, len(d), [(*l, p.near(*l[:3])) for l in out], len(left)


def main(a):
    if a == ['selftest']: return selftest()
    test, plan = '--test' in a, '--lamps' in a; only = [x for x in a if not x.startswith('--')]; t = time.time(); os.nice(5); ids = [b for b in jobs() if not only or b in only or b.split(':')[0] in only]
    if only and not ids: sys.exit(f'{only}: no such world or building. {__doc__}')
    with ProcessPoolExecutor(4) as pool:
        got = dict(pool.map(one, sorted(ids, key=lambda b: -(GEN / f"builds/{b.replace(':', '/')}.wkb").stat().st_size), chunksize=1)); bad = {}
        for b, (n, dark, lack, _) in got.items():  # a corner that lacks a step or two of light is no fault
            if dark > n * .02 + 2 or lack > 3: bad[b] = dark
        if test: over = [f'{b}: {n} of {got[b][0]} spots too dark, allowed {LIMITS.get(b, 0)}' for b, n in bad.items() if jobs()[b][0] and n > LIMITS.get(b, 0)]; print(f'LIGHT {len(ids)} buildings, {len(bad)} with dark spots, {sum(bad.values())} spots, {time.time() - t:.0f} s'); return over and sys.exit('LIGHT FAILED, look with python3 tools/light.py <building> --lamps\n' + '\n'.join(over[:20]))
        if '--limits' in a: new = {b: min(n, bad.get(b, 0)) if b in got else n for b, n in LIMITS.items()}; FILE.write_text(json.dumps({b: n for b, n in new.items() if n}, indent=0, sort_keys=True)); return print('lowered', sum(LIMITS.values()), 'to', sum(new.values()), FILE)  # never raised: a place that got darker has to be repaired
        for b, n in sorted(bad.items(), key=lambda x: -x[1]):
            if not plan: print(f'{b}{" (safe)" if jobs()[b][0] else ""}: {n} of {got[b][0]} spots too dark: {", ".join(f"{v} {k}" for k, v in got[b][3].items())}')
        for b, n, out, left in pool.map(lamps, sorted(bad, key=lambda b: -bad[b])) if plan else ():
            print(f'{b}{" (safe)" if jobs()[b][0] else ""}: {n} spots too dark, {len(out)} lamps would leave {left}')
            for x, y, z, how, up, low, near in out: print(f'    {x:4}{y:4}{z:4}  {how:8} lights {up:3} spots, now {low}{", near " + near if near else ""}')
    print(f'{len(ids)} buildings, {len(bad)} with dark spots, {sum(bad.values())} spots, {time.time() - t:.0f} s')


def selftest():
    """A closed room with one lantern, a wall with a slab, a stair: numbers counted by hand. LightTests compares whole buildings with the game."""
    names = ['minecraft:air', 'minecraft:stone', 'minecraft:lantern[hanging=true]', 'minecraft:oak_slab[type=bottom]', 'minecraft:oak_leaves']; a = np.full((9, 6, 9), 2, np.uint16); a[1:8, 1:5, 1:8] = 1; a[4, 4, 4] = 3; c = cells(a, names, 0); L = flood(c, c[0].copy())[1:-1, 1:-1, 1:-1]
    assert L[4, 1, 4] == 12 and L[1, 1, 1] == 6 and L[0, 1, 4] == 0, L[:, 1]
    a[1:8, 3, 1:8] = 4; c = cells(a, names, 0); assert flood(c, c[0].copy())[5, 2, 5] == 0  # half slabs close a floor for light
    a[1:8, 3, 1:8] = 5; c = cells(a, names, 0); assert flood(c, c[0].copy())[5, 2, 5] == 12
    w = Walk(a, names, 0, []); assert not w.feet.any(); w = Walk(a, names, 0, [dict(k='npc:x', p=[2, 1, 2])]); assert w.feet.sum() == 49, w.feet.sum(); print('selftest ok')


if __name__ == '__main__': main(sys.argv[1:])
