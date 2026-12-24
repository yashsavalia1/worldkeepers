#!/usr/bin/env python3
"""Our three bigger chests (design/storage.py, CHESTS): pictures for single, left and right, and the small files each one needs.
python3 tools/chests.py [preview.png]"""
import json, sys
from pathlib import Path
import numpy as np
from PIL import Image
sys.path.insert(0, str(Path(__file__).parent))
from paint import mix, ramp, rgb, rng
R = Path(__file__).resolve().parent.parent
OUT = R / 'src/main/resources'
# wood, metal, what stands out
LOOKS = dict(steel=('#a5814e', '#8a94a0', '#d0d8e0'), brass=('#6b3a2c', '#cfa55a', '#f7ecd0'), tack=('#dcb97e', '#74828f', '#cf4436'))


def wood(w, h, color, key):
    """Boards lying down, four pixels high, seen from the side or from above."""
    r, tones = rng('chest', key), ramp(color)
    a = np.zeros((h, w, 3))
    for y in range(h):
        grain = np.clip(np.cumsum(r.integers(-1, 2, w)), -1, 1)
        for x in range(w): a[y, x] = tones[1] if y % 4 == 3 else mix(tones[3], tones[4 if grain[x] > 0 else 2], .55 * abs(grain[x]))
        if y % 4 == 3: joint = int(r.integers(2, w - 2)); a[max(0, y - 3):y, joint] = tones[2]
    return a


def frame(a, metal, lid=None):
    """Metal along the edges, light from above. lid: the row where the lid ends."""
    t = ramp(metal); h, w = a.shape[:2]
    a[:, 0], a[:, -1], a[0], a[-1] = t[3], t[2], t[4], t[1]
    a[0, 0] = a[0, -1] = t[5]
    if lid: a[lid] = t[1]; a[lid - 1, 1:-1] = t[3]
    return a


def spots(a, at, picture, colors):
    for x0, y0 in at:
        for y, row in enumerate(picture):
            for x, c in enumerate(row):
                if c != '.' and 0 <= y0 + y < a.shape[0] and 0 <= x0 + x < a.shape[1]: a[y0 + y, x0 + x] = colors[c]


DIAL = ['.mmmm.', 'mwdwwm', 'mwdwwm', 'mwdddm', 'mwwwwm', '.mmmm.']
GEAR = ['..m..m..', '.mmmmmm.', 'mmh..mmm', '.m....m.', '.m....m.', 'mmm..hmm', '.mmmmmm.', '..m..m..']
PIN = ['.rr.', 'rhrr', 'rrrd', '.dd.']


def colors(name):
    w, m, s = LOOKS[name]; t = ramp(m); p = ramp(s)
    return dict(m=t[3], h=t[5], d=ramp(w)[0] if name == 'brass' else p[1], w=rgb(s), r=p[3], l=t[4], k=t[0]) | (dict(h=mix(p[4], '#ffffff', .5)) if name == 'tack' else {})


def side(name, w, front):
    """The whole height of 14 pixels, upright. The lid is row 0 to 4, the box row 4 to 13."""
    a = frame(wood(w, 14, LOOKS[name][0], (name, w, front)), LOOKS[name][1], 4); c = colors(name); t = ramp(LOOKS[name][1])
    if name == 'steel':
        for x in ((3, w - 4) if w < 20 else (3, w // 2 - 4, w // 2 + 3, w - 4)): a[:, x] = t[3]; a[:, x + (1 if x < w / 2 else -1)] = t[2]; a[2, x] = a[7, x] = a[11, x] = t[5]
    if name == 'brass':
        for x, y, dx, dy in ((1, 12, 1, -1), (w - 2, 12, -1, -1), (1, 5, 1, 1), (w - 2, 5, -1, 1)): a[y, x] = a[y + dy, x] = a[y, x + dx] = t[4]
        if front: spots(a, [(2, 6), (w - 8, 6)] if w > 20 else [(4, 7)], DIAL, c)
    if name == 'tack': spots(a, [(1, 8), (w - 5, 8)] if w < 20 else [(1, 8), (w // 2 - 6, 8), (w // 2 + 2, 8), (w - 5, 8)], PIN, c)
    return a


def top(name, w):
    a = frame(wood(w, 14, LOOKS[name][0], (name, w, 'top')), LOOKS[name][1]); c = colors(name); t = ramp(LOOKS[name][1])
    if name == 'steel':
        for x in ((3, w - 4) if w < 20 else (3, w // 2 - 4, w // 2 + 3, w - 4)): a[:, x] = t[3]; a[:, x + (1 if x < w / 2 else -1)] = t[2]; a[2, x] = a[11, x] = t[5]
    if name == 'brass': spots(a, [((w - 8) // 2, 3)], GEAR, c)
    if name == 'tack': spots(a, [(1, 1), (w - 5, 1), (1, 9), (w - 5, 9)], PIN, c)
    return a


def box(img, u, v, dx, dy, dz, faces):
    """One box of the model. Pictures come upright, the model wants its sides standing on their heads and the top from behind."""
    def put(a, x, y): img[y:y + a.shape[0], x:x + a.shape[1], :3] = a; img[y:y + a.shape[0], x:x + a.shape[1], 3] = 255
    down, up, west, north, east, south = faces
    put(down[::-1], u + dz, v); put(up[::-1], u + dz + dx, v)
    for a, x in ((west, u), (north, u + dz), (east, u + dz + dx), (south, u + 2 * dz + dx)): put(a[::-1, ::-1], x, v + dz)


def picture(name, kind):
    img = np.zeros((64, 64, 4)); full = 14 if kind == 'single' else 30; metal = ramp(LOOKS[name][1]); dark = ramp(LOOKS[name][0])
    # From the front the right half stands on the left hand. From behind it is the other way round.
    cut, back = {'single': (slice(0, 14), slice(0, 14)), 'right': (slice(0, 15), slice(15, 30)), 'left': (slice(15, 30), slice(0, 15))}[kind]
    front, behind, end, lid = side(name, full, True)[:, cut], side(name, full, False)[:, back], side(name, 14, False), top(name, full)[:, cut]
    w = front.shape[1]; inside = np.tile(dark[1], (14, w, 1)); inside[1:-1, 1 if kind != 'left' else 0:w - (1 if kind != 'right' else 0)] = dark[0]; under = wood(w, 14, LOOKS[name][0], (name, 'under'))
    seam = end * .6
    for v, h, rows, d, u in ((0, 5, slice(0, 5), inside, lid), (19, 10, slice(4, 14), under, inside)):
        box(img, 0, v, w, h, 14, (d, u, (seam if kind == 'left' else end)[rows], behind[rows], (seam if kind == 'right' else end)[rows], front[rows]))
    full = np.array([[metal[5], metal[4]], [metal[4], metal[3]], [dark[0], dark[0]], [metal[3], metal[1]]])
    if name == 'brass': full[2] = ramp('#3a2a20')[2]
    lock = full if kind == 'single' else full[:, :1] if kind == 'right' else full[:, 1:]
    n = lock.shape[1]; edge = full[:, 1:]
    box(img, 0, 0, n, 4, 1, (np.tile(metal[1], (1, n, 1)), np.tile(metal[5], (1, n, 1)), edge, lock, edge, lock))
    return Image.fromarray(np.clip(img, 0, 255).astype('uint8'), 'RGBA')


def files():
    import importlib.util
    spec = importlib.util.spec_from_file_location('plan_storage', R / 'design/storage.py'); plan = importlib.util.module_from_spec(spec); spec.loader.exec_module(plan)
    def put(path, data): p = OUT / path; p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(data, indent=2) + '\n')
    for ns, id, _, _ in plan.CHESTS:
        name = id.replace('_chest', ''); d = OUT / f'assets/{ns}/textures/entity/reinforced_chest/{name}'; d.mkdir(parents=True, exist_ok=True)
        for kind in ('single', 'left', 'right'): picture(name, kind).save(d / f'{kind}.png')
        put(f'assets/{ns}/blockstates/{id}.json', dict(variants={'': dict(model=f'{ns}:block/{id}')}))
        put(f'assets/{ns}/models/block/{id}.json', dict(textures=dict(particle='minecraft:block/oak_planks')))
        put(f'assets/{ns}/models/item/{id}.json', dict(parent='minecraft:item/chest'))
        put(f'data/{ns}/loot_table/blocks/{id}.json', dict(type='minecraft:block', pools=[dict(rolls=1, entries=[dict(type='minecraft:item', name=f'{ns}:{id}', functions=[dict(function='minecraft:copy_components', source='block_entity', include=['minecraft:custom_name'])])], conditions=[dict(condition='minecraft:survives_explosion')])]))
    put('assets/minecraft/atlases/chests.json', dict(sources=[dict(type='directory', source=f'entity/reinforced_chest/{id[:-6]}', prefix=f'entity/reinforced_chest/{id[:-6]}/') for _, id, _, _ in plan.CHESTS]))


def preview(path):
    """Front, side and top as the game shows them, read back out of the finished pictures."""
    def cutout(a, x, y, w, h, flip): c = a[y:y + h, x:x + w]; return c[::-1, ::-1] if flip else c[::-1]
    out = np.zeros((3 * 34, 100, 4)); out[..., 3] = 255; out[..., :3] = 90
    for i, name in enumerate(LOOKS):
        y = i * 34 + 2; a = {k: np.array(picture(name, k)).astype(float) for k in ('single', 'left', 'right')}
        def front(k, x, w):
            z = 14; lid, body = cutout(a[k], 2 * z + w, z, w, 5, True), cutout(a[k], 2 * z + w, 19 + z, w, 10, True)
            out[y + 15:y + 20, x:x + w] = lid; out[y + 19:y + 29, x:x + w] = body; out[y:y + 14, x:x + w] = cutout(a[k], z + w, 0, w, 14, False)
        front('single', 2, 14); front('right', 40, 15); front('left', 55, 15)
        n = cutout(a['single'], 4, 1, 2, 4, True); out[y + 18:y + 22, 8:10] = n
        out[y + 18:y + 22, 54:55] = cutout(a['right'], 3, 1, 1, 4, True); out[y + 18:y + 22, 55:56] = cutout(a['left'], 3, 1, 1, 4, True)
        out[y + 15:y + 20, 20:34] = cutout(a['single'], 0, 14, 14, 5, True); out[y + 19:y + 29, 20:34] = cutout(a['single'], 0, 33, 14, 10, True)
    Image.fromarray(out.astype('uint8'), 'RGBA').resize((1000, 1020), Image.NEAREST).save(path)


if __name__ == '__main__':
    files()
    if len(sys.argv) > 1: preview(sys.argv[1])
