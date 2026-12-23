#!/usr/bin/env python3
"""eye.py <ns>:<build> x,y,z,yaw,pitch [more views] [--was <version>] [-o out.png]   what one sees inside a building, drawn from its .wkb without the game
x,y,z: the eye, relative to the base cell (one stands on y=1, the eye is at 2.6). yaw 0 looks south, 90 west, 180 north, 270 east; pitch above 0 looks down. x,y,z alone: that cell from the best place near it.
--night: as dark as the game makes it at night, from tools/light.py
--was 0.2.1 puts the released building beside the present one (dev/former/<version>/<ns>/<build>.wkb). Default: build/look/eye.png"""
import gzip, json, math, re, struct, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / 'tools'))


def read(p):
    b = gzip.open(p).read(); n = struct.unpack('>i', b[:4])[0]; h = json.loads(b[4:4 + n]); sx, sy, sz = h['size']
    return np.frombuffer(b[4 + n:], '<u2').reshape(sy, sz, sx).transpose(2, 0, 1).copy(), h
def props():
    """The boxes of our own models by block id."""
    out = {}
    for q in (ROOT / 'src/main/generated/wk').glob('*.json'):
        d = json.loads(q.read_text()); isinstance(d, dict) and out.update({b['id']: b['model'] for b in d.get('blocks', []) if b.get('model')})
    return out


PROPS = props()


def boxes(n):
    full, _, st = n.partition('['); id = full.split(':')[-1]; s = dict(q.split('=') for q in st.rstrip(']').split(',') if '=' in q)
    F = [(0, 0, 0, 1, 1, 1)]
    if full in PROPS: return [tuple(v / 16 for v in (*b['o'], *(p + q for p, q in zip(b['o'], b['s'])))) for b in PROPS[full]][:12]
    if re.search(r'air$|^light$|short_grass|fern$|vine$', id): return []
    if id.endswith('_slab'): t = s.get('type', 'bottom'); return F if t == 'double' else [(0, .5, 0, 1, 1, 1)] if t == 'top' else [(0, 0, 0, 1, .5, 1)]
    if id.endswith('_stairs'):
        up = s.get('half') == 'top'; f = s.get('facing', 'north'); base = (0, .5, 0, 1, 1, 1) if up else (0, 0, 0, 1, .5, 1); y0, y1 = (0, .5) if up else (.5, 1); sh = s.get('shape', 'straight')
        half = {'north': (0, 0, 1, .5), 'south': (0, .5, 1, 1), 'west': (0, 0, .5, 1), 'east': (.5, 0, 1, 1)}; L = {'north': 'west', 'west': 'south', 'south': 'east', 'east': 'north'}; R = {v: k for k, v in L.items()}
        a = half[f]; o = half[(L if 'left' in sh else R)[f]]; bx = lambda q: (q[0], y0, q[1], q[2], y1, q[3])
        if sh == 'straight': return [base, bx(a)]
        if 'inner' in sh: return [base, bx(a), bx(o)]
        return [base, bx((max(a[0], o[0]), max(a[1], o[1]), min(a[2], o[2]), min(a[3], o[3])))]
    if id.endswith('_wall') or 'fence' in id and 'gate' not in id or 'pane' in id or 'bars' in id:
        w, h = (.25, 1) if id.endswith('_wall') else (.125, 1) if 'fence' in id else (.06, 1); out = [(.5 - w, 0, .5 - w, .5 + w, h, .5 + w)] if s.get('up') != 'false' else []; k = w * .75; q = .87 if id.endswith('_wall') else 1
        for d, b in (('north', (.5 - k, 0, 0, .5 + k, q, .5)), ('south', (.5 - k, 0, .5, .5 + k, q, 1)), ('west', (0, 0, .5 - k, .5, q, .5 + k)), ('east', (.5, 0, .5 - k, 1, q, .5 + k))):
            if s.get(d, 'false') not in ('false', 'none'): out.append(b)
        return out
    if 'trapdoor' in id:
        if s.get('open') == 'true': return {'north': [(0, 0, .81, 1, 1, 1)], 'south': [(0, 0, 0, 1, 1, .19)], 'west': [(.81, 0, 0, 1, 1, 1)], 'east': [(0, 0, 0, .19, 1, 1)]}[s.get('facing', 'north')]
        return [(0, .81, 0, 1, 1, 1)] if s.get('half') == 'top' else [(0, 0, 0, 1, .19, 1)]
    if id.endswith('_door'): return {'north': [(0, 0, .81, 1, 1, 1)], 'south': [(0, 0, 0, 1, 1, .19)], 'west': [(.81, 0, 0, 1, 1, 1)], 'east': [(0, 0, 0, .19, 1, 1)]}[s.get('facing', 'north')]
    if re.search(r'carpet|pressure_plate|rail$|lily_pad|petals', id): return [(0, 0, 0, 1, .07, 1)]
    if 'candle' in id: return [(.42, 0, .42, .58, .5, .58)]
    if 'lantern' in id: return [(.3, 0 if s.get('hanging') != 'true' else .1, .3, .7, .6, .7)]
    if 'chain' in id or id == 'lightning_rod' or 'torch' in id: return [(.42, 0, .42, .58, 1, .58)]
    if re.search(r'ladder', id): return {'north': [(0, 0, .85, 1, 1, 1)], 'south': [(0, 0, 0, 1, 1, .15)], 'west': [(.85, 0, 0, 1, 1, 1)], 'east': [(0, 0, 0, .15, 1, 1)]}[s.get('facing', 'north')]
    if 'potted' in id: return [(.3, 0, .3, .7, .4, .7), (.38, .4, .38, .62, .95, .62)]
    if id.endswith('_bed'): return [(0, .15, 0, 1, .56, 1)]
    if re.search(r'tulip|poppy|daisy|bluet|cornflower|allium|dandelion|orchid|mint|barley|wheat|carrots|potatoes|bush$|sapling|sugar_cane|reed|bell$', id): return [(.35, 0, .35, .65, .75, .65)]
    if 'button' in id or 'sign' in id or 'banner' in id: return [(.3, .3, .3, .7, .7, .7)]
    return F


_col = {}
def colour(n):
    import look, wk
    ns = n.split(':')[0]
    if ns != 'minecraft' and ns not in wk.loaded: wk.load(ns)
    if n not in _col: c = look.colour(n); _col[n] = (c[0], c[1])
    return _col[n]


class Scene:
    lit = None  # brightness (red, green, blue) of every cell, set for --night
    def __init__(s, path):
        s.a, s.h = read(path); s.base = s.h['base']; names = s.h['palette']; s.names = names; bs = [[]] + [boxes(n) for n in names]; s.k = max(1, max(map(len, bs)))
        s.box = np.zeros((len(bs), s.k, 6), np.float32); s.box[:, :, 0] = 9
        for i, b in enumerate(bs):
            for j, q in enumerate(b): s.box[i, j] = q
        s.top = np.zeros((len(bs), 3), np.float32); s.side = s.top.copy(); s.any = np.array([bool(b) for b in bs]); s.whole = np.array([b == [(0, 0, 0, 1, 1, 1)] for b in bs])
        for i, n in enumerate(names, 1):
            if s.any[i]: s.top[i], s.side[i] = colour(n)
    def clear(s, p, q):
        """Nothing between two points."""
        p, q = np.array(p, float), np.array(q, float); n = int(np.linalg.norm(q - p) * 5) + 1; c = np.floor(p + (q - p) * np.linspace(0, .93, n)[:, None]).astype(int); c = c[(c != np.floor(q)).any(1)]; ok = ((c >= 0) & (c < s.a.shape)).all(1); return not s.any[s.a[tuple(c[ok].T)]].any()
    def spot(s, x, y, z, W=420, H=270):
        """That cell from wherever near by one sees it best, with a cross on it."""
        t = np.array([x, y, z], float) + s.base + .5; best = None
        for far in (8, 6, 4, 2.5):
            for up in (1.5, 3, 0, -1.5, 5):
                for a in range(0, 360, 30):
                    p = t + (math.sin(math.radians(a)) * far, up, -math.cos(math.radians(a)) * far)
                    if s.clear(p, t) and s.clear(p, p + (0, .5, 0)): best = p, a, up, far; break
                if best: break
            if best: break
        p, a, up, far = best or (t + (0, 5, -5), 0, 5, 5); im = s.view(*(p - s.base), a, math.degrees(math.atan2(up, far)), W, H, terrain=y >= 0); d = ImageDraw.Draw(im)
        for q in ((W / 2 - 14, H / 2, W / 2 - 6, H / 2), (W / 2 + 6, H / 2, W / 2 + 14, H / 2), (W / 2, H / 2 - 14, W / 2, H / 2 - 6), (W / 2, H / 2 + 6, W / 2, H / 2 + 14)): d.line(q, fill=(255, 0, 255), width=2)
        return im
    def view(s, x, y, z, yaw, pitch=0, W=420, H=270, far=170, fov=.95, terrain=True):
        a = s.a; X, Y, Z = a.shape; o = np.array([x + s.base[0], y + s.base[1], z + s.base[2]], np.float64); yr, pr = math.radians(yaw), math.radians(pitch)
        f = np.array([-math.sin(yr) * math.cos(pr), -math.sin(pr), math.cos(yr) * math.cos(pr)]); r = np.array([-math.cos(yr), 0, -math.sin(yr)]); u = np.cross(r, f)
        i, j = np.meshgrid((np.arange(W) + .5 - W / 2) / (W / 2) * fov, -(np.arange(H) + .5 - H / 2) / (W / 2) * fov); d = (f + i[..., None] * r + j[..., None] * u).reshape(-1, 3); d /= np.linalg.norm(d, axis=1)[:, None]; d[abs(d) < 1e-7] = 1e-7
        N = len(d); img = np.zeros((N, 3)); sky = np.clip(d[:, 1:2] * 1.5, 0, 1); img[:] = (1 - sky) * (205, 222, 240) + sky * (110, 160, 225)
        if s.lit is not None: img *= (.05, .07, .13)
        c = np.floor(np.broadcast_to(o, (N, 3))).astype(int).copy(); st = np.sign(d).astype(int); inv = 1 / d; tm = (c + (st > 0) - o) * inv; td = abs(inv); live = np.arange(N); t0 = np.zeros(N); by = s.base[1]
        for _ in range(int(far * 1.8)):
            if not len(live): break
            q = c[live]; ins = ((q >= 0) & (q < (X, Y, Z))).all(1); v = np.zeros(len(live), int); v[ins] = a[q[ins, 0], q[ins, 1], q[ins, 2]]; hit = np.zeros(len(live), bool)
            k = np.nonzero(s.any[v])[0]
            if len(k):
                L = live[k]; b = s.box[v[k]]; oo = (o - c[L])[:, None]; iv = inv[L][:, None]; ta, tb = (b[..., :3] - oo) * iv, (b[..., 3:] - oo) * iv; near = np.minimum(ta, tb); tn = near.max(2); tf = np.maximum(ta, tb).min(2); ok = (tn <= tf) & (tf > 1e-4) & (b[..., 0] < 5); tn = np.where(ok, np.maximum(tn, 0), 1e9); m = tn.argmin(1); R = np.arange(len(k)); best = tn[R, m]; g = best < 1e8
                if g.any():
                    kk, LL, mm, tt = k[g], L[g], m[g], best[g]; ax = near[np.nonzero(g)[0], mm].argmax(1); p = o + d[LL] * tt[:, None] + d[LL] * 1e-4; fr = p - np.floor(p); vv = v[kk]
                    col = np.where((ax == 1)[:, None], s.top[vv], s.side[vv]); shade = np.where(ax == 1, np.where(d[LL, 1] < 0, 1.06, .55), np.where(ax == 0, .86, .7)); e = np.ones(len(LL))
                    for w in range(3): e = np.where((ax != w) & (np.minimum(fr[:, w], 1 - fr[:, w]) < np.clip(.0016 * tt, .03, .2) * (tt < 45)), .8, e)
                    cc = c[LL]; nz = 1 + ((cc[:, 0] * 7 + cc[:, 1] * 13 + cc[:, 2] * 5) % 7 - 3) * .018; fog = np.clip((tt - 60) / 160, 0, .6)[:, None]
                    img[LL] = np.clip(col * (shade * e * nz)[:, None], 0, 255) * (1 - fog) + np.array((205, 222, 240)) * (fog if s.lit is None else 0); hit[kk] = True
                    if s.lit is not None: img[LL] *= s.lit[tuple(np.floor(o + d[LL] * (tt - .002)[:, None]).astype(int).clip(0, np.array(a.shape) - 1).T)]
            if terrain:   # outside the plan the land lies level with the base cell
                w = np.nonzero(~hit & (v == 0) & (q[:, 1] <= by) & ~(ins & False))[0]
                if len(w): L = live[w]; img[L] = np.array((112, 150, 78)) * .9 * (1 if s.lit is None else s.lit[tuple((c[L] + (0, 1, 0)).clip(0, np.array(a.shape) - 1).T)]); hit[w] = True
            live = live[~hit]; ax = tm[live].argmin(1); t = tm[live, ax]; tm[live, ax] += td[live, ax]; c[live, ax] += st[live, ax]; live = live[(t < far)]
        return Image.fromarray(img.reshape(H, W, 3).astype(np.uint8))


def paste(ims, out, cols=4):
    """ims: (label, picture)."""
    W, H = ims[0][1].size if ims else (420, 270); S = Image.new('RGB', (min(cols, max(1, len(ims))) * W, max(1, -(-len(ims) // cols)) * H))
    for i, (l, im) in enumerate(ims): ImageDraw.Draw(im).text((4, 3), l, fill=(255, 255, 0), stroke_width=2, stroke_fill=(0, 0, 0)); S.paste(im, (i % cols * W, i // cols * H))
    S.save(out); print(out, S.size)


def main(a):
    out = ROOT / 'build/look/eye.png'; was = None; night = '--night' in a; a = [x for x in a if x != '--night']; views = []; build = None
    while a:
        x = a.pop(0)
        if x == '-o': out = Path(a.pop(0))
        elif x == '--was': was = a.pop(0)
        elif re.fullmatch(r'-?[\d.]+(,-?[\d.]+){2,4}', x): views.append([float(v) for v in x.split(',')])
        elif re.fullmatch(r'\w+:\w+', x) and not build: build = x
        else: sys.exit(f'{x!r}? {__doc__}')
    if not build or not views: sys.exit(__doc__)
    ns, n = build.split(':'); scenes = [('', Scene(ROOT / f'src/main/generated/wk/builds/{ns}/{n}.wkb'))]
    if was:
        old = ROOT / f'dev/former/{was}/{ns}/{n}.wkb'
        if not old.exists(): sys.exit(f'{old} is missing, there are: ' + ', '.join(sorted(p.name for p in (ROOT / 'dev/former').glob('*'))))
        scenes.insert(0, (f'{was} ', Scene(old)))
    if night:
        import light
        scenes[-1][1].lit = light.Place(build).seen()
    out.parent.mkdir(parents=True, exist_ok=True)
    paste([(l + ','.join(f'{q:g}' for q in v), s.spot(*v) if len(v) == 3 else s.view(*(v + [0])[:5])) for v in views for l, s in scenes], out, 4 if len(views) * len(scenes) != 6 else 2)


if __name__ == '__main__': main(sys.argv[1:])
