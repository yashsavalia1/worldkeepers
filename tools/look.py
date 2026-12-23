"""Contact sheet of a world: buildings, creatures, items and blocks as they were generated. Also the plain stand-ins used while tools/paint.py is missing."""
import functools, math, re, sys, zlib
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont

np.seterr(all='ignore')  # Apple's matmul reports harmless overflows
ROOT = Path(__file__).resolve().parent.parent
GEN = ROOT / 'src/main/generated'
rgb = lambda c: tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))


# --- painting ---------------------------------------------------------------------------------------------------------
def noisy(w, h, c, seed, amount=.12):
    r = np.random.default_rng(seed).random((h, w, 1)) * 2 - 1; a = np.clip(np.array(rgb(c)) * (1 + r * amount), 0, 255); return Image.fromarray(np.dstack([a, np.full((h, w), 255)]).astype(np.uint8), 'RGBA')
def f_block(look, colors, seed, name=''): return {'all': noisy(16, 16, colors[0], seed)}
def f_item(shape, colors, seed):
    i = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(i); d.ellipse((3, 3, 12, 12), rgb(colors[0]), rgb(colors[-1])); return i
def f_weapon(style, type, colors, seed):
    i = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(i); d.line((2, 13, 13, 2), rgb(colors[0]), 2); d.line((3, 8, 7, 12), rgb(colors[-1]), 1); return i
def f_armour(colors, weight):
    l = Image.new('RGBA', (64, 32), rgb(colors[0]) + (255,)); return l, l, {p: noisy(16, 16, colors[0], 1) for p in ('helmet', 'chestplate', 'leggings', 'boots')}
def f_mob_face(pattern, w, h, colour, seed, face): return noisy(w, h, colour, seed, .08)


complaints = {}


@functools.cache
def painter(name):
    """paint.<name>, with a plain stand-in if it is missing or fails."""
    plain = globals()['f_' + name]
    try: import paint; real = getattr(paint, name)
    except (ImportError, AttributeError): return plain
    def f(*a):
        try: return real(*a)
        except Exception as e: complaints.setdefault(f'paint.{name}{a[:2]!r}: {type(e).__name__}: {e}', 1); return plain(*a)
    return f


# --- buildings --------------------------------------------------------------------------------------------------------
@functools.cache
def colour(state):
    """(top, side, alpha, form) of a block state. form: 0 cube, 1 slab, 2 flat, 3 thin."""
    import wk
    full, _, st = state.partition('['); ns, _, id = full.rpartition(':'); ns = ns or 'minecraft'
    form = 1 if id.endswith('_slab') and 'double' not in st else 2 if re.search(r'carpet|plate$|rail$|rug|petals|lily_pad', id) else 3 if re.search(r'fence|_wall$|lantern|chain|torch|candle|_pane|bars|rod|ladder|vine|grass$|fern|flower|poppy|tulip|daisy|bluet|cornflower|orchid|allium|rose|dandelion|sapling|pot|potted|door|cobweb|button|lever|sign|head|skull|cane|bamboo$', id) and id not in ('grass_block',) else 0
    if ns == 'minecraft':
        b = wk.vanilla()['blocks'].get(id)
        if not b: return (150, 150, 150), (150, 150, 150), 255, form
        return tuple(b['top'][:3]), tuple(b['side'][:3]), b['side'][3] if 'glass' in id or id == 'water' else 255, form
    base = re.sub(r'_(stairs|slab|wall)$', '', id); d = GEN / f'assets/{ns}/textures/block'; own = {b['id']: b for b in wk.loaded[ns].data['blocks']}.get(f'{ns}:{id}') if ns in wk.loaded else None
    if own: form = {'carpet': 2, 'plant': 3, 'tall_plant': 3, 'pane': 3, 'fence': 3, 'ladder': 3, 'door': 3, 'prop': 3}.get(own['shape'], 0)
    def mean(*names):
        for n in names:
            p = d / f'{n}.png'
            if p.exists(): a = np.asarray(Image.open(p).convert('RGBA'), float); w = a[..., 3:] / 255; return tuple(int(v) for v in (a[..., :3] * w).sum((0, 1)) / max(1, w.sum()))
        return (170, 120, 170)
    side = mean(f'{base}_side', base, f'{base}_top'); return mean(f'{base}_top', base), side, 130 if own and own['layer'] == 'translucent' else 255, form


def stencils(s):
    """Pixels of the three visible faces per form, relative to the cube's top corner."""
    out = []
    for form, (h0, h1, k) in enumerate(((0, 1, 1), (0, .5, 1), (0, .12, 1), (0, 1, .45))):
        faces = ([], [], []); m = max(1, round(s * k)); lo, hi = round(s * h0), max(1, round(s * h1))
        for px in range(-m, m):
            slope = (abs(px + .5)) / 2; dy = s - hi + (s - m) / 2
            for py in range(-1, 2 * s + 2):
                if slope <= py + .5 < m - slope + .01: faces[0].append((px, py + round(dy)))
                elif m - slope <= py + .5 < m - slope + hi: faces[1 if px < 0 else 2].append((px, py + round(dy)))
        out.append([np.array(f or [(0, round(dy))]) for f in faces])
    return out


def iso(a, names, limit=520, cut=None):
    """Picture of a grid from the south east; cut: only layers up to there."""
    if cut is not None: a = a[:, :cut]
    X, Y, Z = np.nonzero(a > 1)
    if not X.size: return Image.new('RGBA', (40, 40))
    lo = [X.min(), Y.min(), Z.min()]; a = a[lo[0]:X.max() + 1, lo[1]:Y.max() + 1, lo[2]:Z.max() + 1]; nx, ny, nz = a.shape; s = min(10, int(limit / max(nx + nz, (nx + nz) / 2 + ny))); s = max(1, s - s % 2)
    info = [((0,) * 3, (0,) * 3, 0, 0), ((0,) * 3, (0,) * 3, 0, 0)] + [colour(n) for n in names[1:]]; skip = np.array([True, True] + ['light[' in n or n.endswith(':light') for n in names[1:]]); top, side = np.array([i[0] for i in info], float), np.array([i[1] for i in info], float); clear = np.array([i[2] < 200 or i[3] > 0 for i in info]) | skip; form = np.array([i[3] for i in info])
    p = np.pad(a, 1); o = clear[p]; vis = ~skip[a]; see = [vis & o[1:-1, 2:, 1:-1], vis & o[1:-1, 1:-1, 2:], vis & o[2:, 1:-1, 1:-1]]; thin = vis & (form[a] > 0); st = stencils(s); W, H = (nx + nz) * s + 4, (nx + nz) * s // 2 + ny * s + 2 * s + 4; idx, col, dep = [], [], []
    for f in range(3):
        k = np.nonzero(see[f] | thin); v = a[k]; c = (top if f == 0 else side)[v] * (1.08, .86, .68)[f] * (.72 + .28 * (k[1] + 4) / (ny + 4))[:, None] * (1 + ((k[0] * 7 + k[1] * 13 + k[2] * 5) % 7 - 3)[:, None] * .012); cx, cy = (k[0] - k[2] + nz) * s + 2, (k[0] + k[2]) * s // 2 + (ny - 1 - k[1]) * s + 2; d = (k[0] + k[1] + k[2]) * 4 + (0, 1, 2)[f]; q = form[v]
        for t in range(4):
            m = q == t
            if m.any(): z = st[t][f]; px, py = cx[m][:, None] + z[None, :, 0], cy[m][:, None] + z[None, :, 1]; idx.append((np.clip(py, 0, H - 1) * W + np.clip(px, 0, W - 1)).ravel()); col.append(np.repeat(c[m], len(z), 0)); dep.append(np.repeat(d[m], len(z)))
    idx, col, dep = np.concatenate(idx), np.concatenate(col), np.concatenate(dep); r = np.argsort(dep, kind='stable'); img = np.zeros((W * H, 4), np.uint8); img[idx[r]] = np.column_stack([np.clip(col[r], 0, 255), np.full(len(r), 255)]); return Image.fromarray(img.reshape(H, W, 4), 'RGBA')


# --- creatures --------------------------------------------------------------------------------------------------------
def rotation(r):
    x, y, z = (math.radians(v) for v in r); c, s = math.cos, math.sin
    return np.array([[c(z), -s(z), 0], [s(z), c(z), 0], [0, 0, 1]]) @ np.array([[c(y), 0, s(y)], [0, 1, 0], [-s(y), 0, c(y)]]) @ np.array([[1, 0, 0], [0, c(x), -s(x)], [0, s(x), c(x)]])


def creature(m, tex, size=190, yaw=32, pitch=16):
    """Front three-quarter view with the real texture."""
    from model import faces
    t = np.asarray(tex.convert('RGBA'), float); parts = {p['name']: p for p in m['body']}; pts, cols, light = [], [], []; lo, hi = np.full(3, 1e9), np.full(3, -1e9)
    for p in m['body']:
        for b in p['boxes']: a = np.array(p['at']) + b['o']; lo = np.minimum(lo, a); hi = np.maximum(hi, a + b['s'])
    span = max(hi[1] - lo[1], (hi[0] - lo[0]) * .85 + (hi[2] - lo[2]) * .5, 4); sc = size * .8 / span; k = max(1, math.ceil(sc * 1.25))
    for p in m['body']:
        chain, q = [], p
        while q and len(chain) < 20: chain.append((np.array(q['at'], float), rotation(q['rot']))); q = parts.get(q['parent'])
        for b in p['boxes']:
            o, s = np.array(b['o'], float), np.array(b['s'], float)
            for f, (u, v, w, h) in faces(b).items():
                if w < 1 or h < 1: continue
                a, c = np.meshgrid((np.arange(w * k) + .5) / (w * k), (np.arange(h * k) + .5) / (h * k)); a, c = a.ravel(), c.ravel(); one, nil = np.ones_like(a), np.zeros_like(a)
                r = {'front': (a, 1 - c, nil), 'back': (1 - a, 1 - c, one), 'right': (nil, 1 - c, 1 - a), 'left': (one, 1 - c, a), 'top': (a, one, 1 - c), 'bottom': (a, nil, 1 - c)}[f]; P = np.stack(r, 1) * s + o
                for i, (at, R) in enumerate(chain): P = P @ R.T + at - (chain[i + 1][0] if i + 1 < len(chain) else 0)
                px = t[np.clip(b['uv'][1] + v + (c * h).astype(int), 0, t.shape[0] - 1), np.clip(b['uv'][0] + u + (a * w).astype(int), 0, t.shape[1] - 1)]; ok = px[:, 3] > 20; pts.append(P[ok]); cols.append(px[ok]); light.append(np.full(ok.sum(), 1.15 if b.get('glow') else {'top': 1.05, 'front': 1, 'left': .78, 'right': .78, 'back': .7, 'bottom': .5}[f]))
    if not pts: return Image.new('RGBA', (size, size))
    P, C, L = np.concatenate(pts), np.concatenate(cols), np.concatenate(light); a, b = math.radians(yaw), math.radians(pitch); x, z = P[:, 0] * math.cos(a) - P[:, 2] * math.sin(a), P[:, 0] * math.sin(a) + P[:, 2] * math.cos(a); y = P[:, 1]; sx, sy, d = x * sc, (-y * math.cos(b) - z * math.sin(b)) * sc, z * math.cos(b) - y * math.sin(b)
    sx, sy = np.floor(sx - sx.min()).astype(int) + 1, np.floor(sy - sy.min()).astype(int) + 1; W, H = sx.max() + 2, sy.max() + 2; r = np.argsort(-d, kind='stable'); img = np.zeros((W * H, 4), np.uint8); C[:, :3] = np.clip(C[:, :3] * L[:, None], 0, 255); C[:, 3] = 255; img[(sy * W + sx)[r]] = C[r]; return Image.fromarray(img.reshape(H, W, 4), 'RGBA')


# --- weapons ----------------------------------------------------------------------------------------------------------
def weapon(m, tex, how='gui', size=150):
    """An item model of model.hand_item() as the game shows it: 'gui' or 'firstperson_righthand' (then size is the height of the screen)."""
    from model import _turn, _xyz
    t = tex.convert('RGBA'); W, H = t.size; d = m['display'][how]; R = np.array(_xyz(*d['rotation'])); s = d['scale'][0]; first = how != 'gui'; quads = []
    def view(p):
        p = R @ ((np.array(p) - 8) * s) + d['translation']
        if not first: return p[0] * size / 17 + size / 2, size / 2 - p[1] * size / 17, p[2]
        p = p / 16 + (.56, -.52, -.72); f = size / 2 / math.tan(math.radians(35)) / max(.05, -p[2]); return size * 8 / 9 + p[0] * f, size / 2 - p[1] * f, -np.hypot(np.hypot(*p[:2]), p[2]) * 16
    for e in m['elements']:
        a, b = np.array(e['from'], float), np.array(e['to'], float); r = e.get('rotation'); T = np.array(_turn(r['axis'], r['angle'])) if r else None
        for f, face in e['faces'].items():
            u0, v0, u1, v1 = (round(v * k / 16) for v, k in zip(face['uv'], (W, H, W, H)))
            to3 = {'north': lambda x, y: (1 - x, 1 - y, 0), 'south': lambda x, y: (x, 1 - y, 1), 'west': lambda x, y: (0, 1 - y, x), 'east': lambda x, y: (1, 1 - y, 1 - x), 'up': lambda x, y: (x, 1, y), 'down': lambda x, y: (x, 0, 1 - y)}[f]
            def at(x, y):
                p = a + (b - a) * to3(x, y)
                return view(T @ (p - r['origin']) + r['origin'] if r else p)
            w, h = max(1, u1 - u0), max(1, v1 - v0); g = [[at(x / w, y / h) for x in range(w + 1)] for y in range(h + 1)]; q = (g[0][0], g[0][w], g[h][w])
            if (q[1][0] - q[0][0]) * (q[2][1] - q[0][1]) - (q[1][1] - q[0][1]) * (q[2][0] - q[0][0]) <= 0: continue
            l = 1.1 if 'tintindex' in face else {'up': 1.08, 'north': .98, 'south': .9, 'west': .8, 'east': .8, 'down': .62}[f]
            for y in range(h):
                for x in range(w):
                    c = t.getpixel((min(W - 1, u0 + x), min(H - 1, v0 + y)))
                    if c[3] > 20: p = (g[y][x], g[y][x + 1], g[y + 1][x + 1], g[y + 1][x]); quads.append((sum(k[2] for k in p), [k[:2] for k in p], tuple(min(255, int(v * l)) for v in c[:3])))
    out = Image.new('RGBA', (size * 16 // 9 if first else size, size)); dr = ImageDraw.Draw(out)
    for _, p, c in sorted(quads, key=lambda q: q[0]): dr.polygon(p, c)
    return out


# --- the sheet --------------------------------------------------------------------------------------------------------
def sheet(w, d, grids):
    """d: finished JSON of the world, grids: id -> (array, names)."""
    font, big = ImageFont.load_default(13), ImageFont.load_default(20); W = 1600; rows = []; ns = w.ns; A = GEN / f'assets/{ns}/textures'
    def flow(title, tiles, pad=10, cap=16):
        if tiles: rows.append((title, None, None, 34))
        line, x = [], 0
        for img, name in tiles:
            tw = max(img.width, min(150, int(font.getlength(name)))) + pad
            if x + tw > W - 20 and line: rows.append((None, line, None, max(i.height for i, _, _ in line) + cap + pad)); line, x = [], 0
            line.append((img, name, x)); x += tw
        if line: rows.append((None, line, None, max(i.height for i, _, _ in line) + cap + pad))
    T = []; n = sum(not b['prefab'] for b in d['builds']); L = 520 if n <= 6 else 400 if n <= 12 else 320
    for b in d['builds']:
        a, names = grids[b['id']]; n = b['id'].split(':')[1]; T.append((iso(a, names, min(200, L) if b['prefab'] else L), f'{n} {b["size"][0]}x{b["size"][1]}x{b["size"][2]}'))
        if b['base'][1] > 20: h = a.copy(); z = np.nonzero((a > 1).any((0, 1)))[0]; h[:, :, (z[0] + z[-1]) // 2 + 1:] = 0; T.append((iso(h, names, L), f'{n}, front half cut away'))
        elif not b['prefab'] and a.shape[1] > 9 + b['base'][1]: T.append((iso(a, names, int(L * .75), b['base'][1] + 5), f'{n}, cut at floor +5'))
    flow('Buildings', T)
    flow('Creatures', [(creature(m, Image.open(A / f'entity/{m["id"].split(":")[1]}.png'), 260 if m['kind'] == 'boss' else 190 if m['kind'] != 'npc' else 150), m['name']) for m in d['mobs'] + d['npcs']])
    def icon(p, s): i = Image.open(p).convert('RGBA'); return i.resize((s, s * i.height // i.width if i.height < i.width * 4 else s), Image.NEAREST)
    import json
    solid = [(json.loads(p.read_text()), Image.open(A / f'item/{p.stem}.png'), p.stem.replace('_', ' ')) for p in sorted((GEN / f'assets/{ns}/models/item').glob('*.json')) if (A / f'item/{p.stem}.png').exists() and '"elements"' in p.read_text()]
    flow('In the hand', [x for m, t, n in solid for x in ((weapon(m, t), n), (weapon(m, t, 'firstperson_righthand', 170), n + ', first person'))])
    flow('Items', [(icon(p, 48 if 'layer' not in p.stem else 64), p.stem.replace('_', ' ')) for p in sorted((A / 'item').glob('*.png')) if p.stem.replace('_', ' ') not in {n for _, _, n in solid}])
    flow('Blocks', [(icon(p, 64), p.stem.replace('_', ' ')) for p in sorted((A / 'block').glob('*.png'))])
    out = Image.new('RGB', (W, sum(r[3] for r in rows) + 20 or 40), '#d9d5cb'); dr = ImageDraw.Draw(out); y = 10
    for title, line, _, h in rows:
        if title: dr.text((12, y + 6), title, '#303040', big)
        else:
            bottom = max(i.height for i, _, _ in line)
            for img, name, x in line: out.paste(img, (12 + x, y + bottom - img.height), img); dr.text((12 + x, y + bottom + 2), name[:34], '#303040', font)
        y += h
    p = ROOT / f'build/look/{ns}.png'; p.parent.mkdir(parents=True, exist_ok=True); out.save(p); return p, out.size
