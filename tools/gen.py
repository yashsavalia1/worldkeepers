#!/usr/bin/env python3
"""gen.py [ns ...]     check content/<ns>.py and write everything the mod loads (all worlds without a name)
gen.py --stale       only worlds whose content or tools changed
gen.py <ns> look     also draw build/look/<ns>.png: buildings, creatures, items, blocks
gen.py <ns> walk     also say which marks cannot be reached on foot
gen.py help [word]   signatures of everything a content file can call
gen.py former <version> <jar>   remember the buildings of a version players have, so that their worlds get later repairs"""
import gzip, hashlib, json, os, re, struct, subprocess, sys, time
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parent.parent; TOOLS = ROOT / 'tools'; CONTENT = ROOT / 'content'; GEN = ROOT / 'src/main/generated'; FORMER = ROOT / 'dev/former'
sys.path.insert(0, str(TOOLS)); sys.dont_write_bytecode = False
from wk import ORDER  # noqa: E402
TAGS = ['mineable/axe', 'mineable/hoe', 'mineable/pickaxe', 'mineable/shovel', 'needs_stone_tool', 'slabs', 'stairs', 'walls', 'fences', 'wooden_fences', 'leaves', 'climbable', 'doors', 'wooden_doors']


def sha(files): h = hashlib.sha1(); [h.update(p.read_bytes()) for p in files if p.exists()]; return h.hexdigest()[:12]
TOOL = sha([*(TOOLS / f'{t}.py' for t in ('wk', 'wk_gear', 'wk_sets', 'gen', 'grid', 'model', 'paint', 'rooms', 'bridge', 'bridge_look', 'plan_export', 'boss_drops')), ROOT / 'src/main/java/dev/worldkeepers/boss/Bosses.java', *sorted((ROOT / 'design').glob('*.py')), *sorted((ROOT / 'design/worlds').glob('*.py'))])  # everything all worlds are made with
def stamp(ns): return sha(sorted(CONTENT.glob(f'{ns}*.py'))) + '-' + TOOL + ''.join(sorted(f'.{p.parent.name}' for p in FORMER.glob(f'*/{ns}')))


def stale():
    """In a work copy other people's worlds only count when their content changed, not for a newer tool."""
    own = ROOT / '.owner'; mine = own.read_text() if own.exists() else None; out = []
    for ns in ORDER:
        f = GEN / f'wk/{ns}.json'
        if not (CONTENT / f'{ns}.py').exists(): continue
        s = stamp(ns); have = ''
        if f.exists():
            with open(f) as h: have = (re.match(r'\{"stamp": ?"([^"]+)"', h.read(80)) or ['', ''])[1]
        if have != s if mine is None or f'wk/{ns}.json' in mine else have.split('-')[0] != s.split('-')[0]: out.append(ns)
    return out


def write(p, data):
    """Only when it changed, so that copies stay quick."""
    data = data.encode() if isinstance(data, str) else data; p.parent.mkdir(parents=True, exist_ok=True)
    if not p.exists() or p.read_bytes() != data: p.write_bytes(data)


def common():
    """Index and the tags of the game that point at every world's own tags."""
    import bridge
    if (ROOT / 'design').exists():
        import plan_export
        write(GEN / 'wk/plan.json', plan_export.text())
        if (TOOLS / 'bridge_quests.py').exists(): import bridge_quests; bridge_quests.patch(GEN, write)
        for f, c in bridge.shared().items(): write(GEN / f, c)
    for top in ('wk/links.json', 'assets/links', 'data/links', 'wk/builds/links'):  # a former namespace, gone since the new system
        for p in [GEN / top, *(GEN / top).rglob('*')]: p.is_file() and p.unlink()
    write(GEN / 'wk/index.json', json.dumps([ns for ns in ORDER if (GEN / f'wk/{ns}.json').exists()]))
    for t in TAGS: write(GEN / f'data/minecraft/tags/block/{t}.json', json.dumps({'replace': False, 'values': [{'id': i, 'required': False} for i in [*(f'#{ns}:{t}' for ns in ORDER), *(bridge.ELSEWHERE['reinfchest'][0] if t == 'mineable/axe' else [])]]}))


def draw(w):
    """Runs the building functions. Returns id -> (Grid, names)."""
    import grid, wk
    out = {}; wk.cur = w
    for b in w.data['blocks']:
        grid.OWN[b['id']] = b['solid']
        if b['shape'] == 'set': grid.OWN.update({b['id'] + s: True for s in ('_stairs', '_slab', '_wall')})
    for fid, (f, size, base, front, line) in w.draw.items():
        t = time.time(); g = grid.Grid(size, base, seed=wk.seed(fid))
        try: f(g)
        except Exception as e:
            import traceback
            at = next((x for x in reversed(traceback.extract_tb(e.__traceback__)) if x.filename.startswith(str(CONTENT))), None); w.errors.append(f'content/{Path(at.filename).name}:{at.lineno}: in building {fid.split(":")[1]}: {type(e).__name__}: {e}' if at else f'{line}: {fid}: {type(e).__name__}: {e}'); continue
        if g.outside: w.warnings.append(f'{line}: note: building {fid.split(":")[1]}: {g.outside} cells fell outside its size {tuple(size)}')
        if not (g.a > 1).any() and not g.marks: w.errors.append(f'{line}: building {fid.split(":")[1]} is empty')
        grid.connect(g); out[fid] = g
        if time.time() - t > 15: w.warnings.append(f'{line}: note: building {fid.split(":")[1]} took {time.time() - t:.0f} s, use box/fill/where instead of loops over set')
    return out


def names_of(w, g):
    import wk
    names = []
    for n, l in zip(g.names, g.lines):
        r = wk.Ref(n, 'block'); r.line = l
        try: names.append(wk.resolve(w, r))
        except wk.Gone as e: w.warnings.append(str(e)); names.append('minecraft:air')
    return names


def generate(ns, look=False, walk=False):
    import grid, wk
    t0 = time.time(); files = {}; made_from = stamp(ns)  # before reading: an edit while this runs has to count as newer
    if ns != 'worldkeepers' and (CONTENT / 'worldkeepers.py').exists(): wk.load('worldkeepers')
    w = wk.load(ns); wk.cur = w; W = w.data['world']
    if W and W['arrival']: w.ids.setdefault('site', {}).setdefault(str(W['arrival']), 'arrival')
    grids = draw(w); names = {}
    for b in w.data['builds']:
        if b['id'] in grids: g = grids[b['id']]; names[b['id']] = names_of(w, g); b['marks'] = [{'k': m['k'], 'p': m['p']} for m in g.marks]
    d = wk.finish(w, w.data)
    for z in (d['world'] or {}).get('zones', []) if d['world'] else []:
        for s in z['scatter']: x = s.pop('what'); pre = x.partition(':')[2] in (w if x.startswith(ns + ':') else wk.load(x.partition(':')[0])).ids.get('prefab', {}) if not x.startswith('minecraft:') else False; s.update(block=None if pre else x, prefab=x if pre else None)
    for r in d['recipes']: r.pop('key')
    d['loot'] = {k: v for k, v in d['loot'].items()}; w.data = d; w.errors.sort(key=lambda e: [int(x) if x.isdigit() else x for x in re.split(r'(\d+)', e)])
    if not w.errors: wk.check(w)
    for n in dict.fromkeys(w.warnings): print(n)
    if w.errors:
        e = list(dict.fromkeys(w.errors)); print('\n'.join(e[:60])); print(f'{ns}: {len(e)} errors, nothing written'); return False
    for b in d['builds']:
        f = f'wk/builds/{ns}/{b["id"].split(":")[1]}'; files[f + '.wkb'] = grid.encode(grids[b['id']], names[b['id']], b['marks'], b['front'])
        m = mend(ns, b['id'].split(':')[1], files[f + '.wkb'])
        if m: files[f + '.mend'] = gzip.compress(m, 9, mtime=0); b['mend'] = hashlib.sha1(m).hexdigest()[:10]
    assets(w, d, files); data(w, d, files)
    import bridge; bridge.files(w, d, files)
    for f, c in files.items(): write(GEN / f, c)
    for top in (f'wk/builds/{ns}', f'assets/{ns}', f'data/{ns}'):
        for p in list((GEN / top).rglob('*')):
            if p.is_file() and str(p.relative_to(GEN)) not in files: p.unlink()
    if d['world'] is None: d.pop('world')
    write(GEN / f'wk/{ns}.json', json.dumps({'stamp': made_from, 'ns': ns, **d}, ensure_ascii=False, separators=(',', ':')))
    if 'WK_PART' not in os.environ: common()  # it rewrites the texts of every world: only once, after all of them
    import look as L
    for c in list(L.complaints)[:8]: print('note:', c)
    print(f'{ns}: ' + ', '.join(f'{len(d[k])} {k}' for k in wk.SECTIONS if d.get(k)) + f' ({time.time() - t0:.1f} s)')
    if walk:
        for i, g in grids.items():
            if not g.marks: continue
            bad, n = grid.walk(g, names[i]); print(f'{i}: {n} places to stand, ' + ('all marks reachable' if not bad else 'CANNOT REACH ' + '; '.join(bad)))
    if look: p, size = L.sheet(w, d, {i: (g.a, names[i]) for i, g in grids.items()}); print(f'{p.relative_to(ROOT)} {size[0]}x{size[1]} ({time.time() - t0:.1f} s)')
    return True


# --- repairs of buildings that stand already ---------------------------------------------------------------------------
def opened(data):
    raw = gzip.decompress(data); n = struct.unpack('>i', raw[:4])[0]; head = json.loads(raw[4:4 + n]); x, y, z = head['size']; return head, np.frombuffer(raw[4 + n:], '<u2').reshape(y, z, x)


def mend(ns, name, new):
    """Every cell in which a former plan of this building differs, with what stood there and what belongs there now. None when players have no other. See Mend.java."""
    if not FORMER.exists(): f = GEN / f'wk/builds/{ns}/{name}.mend'; return gzip.decompress(f.read_bytes()) if f.exists() else None
    plans = [opened(d) for d in dict.fromkeys([new, *(p.read_bytes() for p in sorted(FORMER.glob(f'*/{ns}/{name}.wkb')))])]
    if len(plans) < 2: return None
    corner = lambda h: [-v for v in h['base']]; lo = np.min([corner(h) for h, _ in plans], 0); hi = np.max([np.add(corner(h), h['size']) for h, _ in plans], 0); ids = {}; rows = []
    for h, a in plans:   # all on one grid around the base cell, blocks as numbers they share
        full = np.zeros([hi[1] - lo[1], hi[2] - lo[2], hi[0] - lo[0]], np.uint16); x, y, z = np.subtract(corner(h), lo); full[y:y + a.shape[0], z:z + a.shape[1], x:x + a.shape[2]] = np.array([0, *(ids.setdefault(n, len(ids) + 1) for n in h['palette'])], np.uint16)[a]; rows.append(full)
    differs = np.logical_or.reduce([r != rows[0] for r in rows[1:]]); cells = np.nonzero(differs); moved = []
    at = lambda h: {(m['k'], *np.subtract(m['p'], h['base']).tolist()) for m in h['marks']}; now = at(plans[0][0])
    for h, _ in plans[1:]:
        gone, come = sorted(at(h) - now), sorted(now - at(h))
        for k, *p in gone:
            q = next((c for c in come if c[0] == k), None)
            if q: come.remove(q); moved.append([k, p, list(q[1:])])
    if not len(cells[0]) and not moved: return None
    kinds, which = np.unique(np.sort(np.stack([r[cells] for r in rows[1:]]), 0).T, axis=0, return_inverse=True); to = rows[0][cells]; used = sorted({*kinds.ravel().tolist(), *to.tolist()} - {0}); short = np.zeros(len(ids) + 1, '<u2'); short[used] = np.arange(1, len(used) + 1); names = [None, *ids]
    head = json.dumps(dict(palette=[names[i] for i in used], sets=[sorted({int(short[i]) for i in k}) for k in kinds], moved=moved, n=len(to))).encode(); y, z, x = (c + o for c, o in zip(cells, (lo[1], lo[2], lo[0])))
    return struct.pack('>i', len(head)) + head + b''.join(np.asarray(c).astype(t).tobytes() for c, t in ((x, '<i2'), (y, '<i2'), (z, '<i2'), (which.ravel(), '<u2'), (short[to], '<u2')))


def former(version, jar):
    """Keeps the plans of a released version, only those no older version has as well."""
    import zipfile
    n = 0; (FORMER / version).mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(jar) as z:
        for f in z.namelist():
            m = re.fullmatch(r'wk/builds/(\w+)/(\w+)\.wkb', f)
            if not m: continue
            data = z.read(f)
            if all(p.read_bytes() != data for p in FORMER.glob(f'*/{m[1]}/{m[2]}.wkb')): write(FORMER / version / m[1] / f'{m[2]}.wkb', data); n += 1
    print(f'{version}: {n} buildings kept')


# --- assets -----------------------------------------------------------------------------------------------------------
def png(img):
    import io
    b = io.BytesIO(); img.save(b, 'PNG'); return b.getvalue()


def assets(w, d, files):
    import model, wk
    from look import painter
    ns = w.ns; lang = {}; A = f'assets/{ns}'; V = wk.vanilla()['templates']; short = lambda i: i.split(':')[1]
    js = lambda p, o: files.__setitem__(f'{A}/{p}.json', json.dumps(o, separators=(',', ':'))); tex = lambda p, i: files.__setitem__(f'{A}/textures/{p}.png', png(i))
    def swap(name, own, more=()):
        """A blockstate of the game with our models."""
        s = V[name]
        for a, b in more: s = s.replace(a, b)
        return json.loads(s.replace(f'minecraft:block/{name}', f'{ns}:block/{own}'))
    for b in d['blocks']:
        id, shape, look = short(b['id']), b['shape'], b['look']; m = f'{ns}:block/{id}'; lang[f'block.{ns}.{id}'] = b['name']; parent = lambda p, **t: {'parent': f'minecraft:block/{p}', 'textures': t}; flat = {'parent': 'minecraft:item/generated', 'textures': {'layer0': m}}
        if shape == 'prop':
            el, img = model.prop(w.look[b['id']], id, w.errors.append); tex(f'block/{id}', img); js(f'models/block/{id}', {'parent': 'minecraft:block/block', 'textures': {'t': m, 'particle': m}, 'elements': el}); js(f'blockstates/{id}', {'variants': {f'facing={f}': {'model': m, 'y': y} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}}); js(f'models/item/{id}', {'parent': m}); b['model'] = [{'o': x['o'], 's': x['s']} for x in w.look[b['id']]]; continue
        im = dict(painter('block')({'door': 'door:', 'tall_plant': 'tall:'}.get(shape, '') * (shape == 'door' or look in ('plant', 'flower', 'crop')) + look, b['colors'], wk.seed(b['id']) % 100000, id)); first = im.get('all') or im.get('side') or next(iter(im.values())); im.setdefault('all', first)
        if shape == 'crop':
            from PIL import Image
            grown = im['all'].convert('RGBA'); box = grown.getbbox() or (0, 0, 16, 16)
            for i, part in enumerate((.3, .55, .8, 1)):
                h = max(3, round((16 - box[1]) * part)); young = grown.crop((0, box[1], 16, 16)).resize((16, h), 0); pic = Image.new('RGBA', (16, 16)); pic.paste(young, (0, 16 - h)); tex(f'block/{id}_{i}', pic); js(f'models/block/{id}_{i}', parent('crop', crop=f'{m}_{i}'))
            js(f'blockstates/{id}', {'variants': {f'age={a}': {'model': f'{m}_{(0, 0, 1, 1, 2, 2, 2, 3)[a]}'} for a in range(8)}}); continue
        if b.get('stamp'):
            pic = painter('item')(*b['icon'], wk.seed(b['id']) % 100000).convert('RGBA').crop((0, 0, 16, 16))
            for k in im: im[k] = im[k].convert('RGBA').copy(); im[k].alpha_composite(pic)
        if shape == 'giant':
            for k in ('side', 'top'): tex(f'block/{id}_{k}', im.get(k, first))
            show = lambda q, r: {'rotation': r, 'translation': [0, 0, 0], 'scale': [q] * 3}; js(f'models/block/{id}', {'parent': 'minecraft:block/block', 'textures': {'side': f'{m}_side', 'top': f'{m}_top', 'particle': f'{m}_side'}, 'elements': [{'from': [-15, 0, -15], 'to': [31, 30, 31], 'faces': {f: {'uv': [0, 0, 16, 16], 'texture': '#top' if f in ('up', 'down') else '#side'} for f in ('north', 'south', 'east', 'west', 'up', 'down')}}],
                'display': {'gui': show(.21, [30, 225, 0]), 'ground': show(.1, [0, 0, 0]), 'fixed': show(.17, [0, 0, 0]), 'thirdperson_righthand': show(.13, [75, 45, 0]), 'firstperson_righthand': show(.14, [0, 45, 0]), 'firstperson_lefthand': show(.14, [0, 225, 0])}}); js(f'blockstates/{id}', {'variants': {'': {'model': m}}}); js(f'models/item/{id}', {'parent': m}); continue
        if shape == 'door' and not {'top', 'bottom'} <= set(im): im = door_faces(first)
        if shape in ('ladder', 'plant', 'tall_plant') and look not in ('plant', 'flower', 'crop', 'vine', 'web', 'grate', 'leaves'): im = {k: cut(i, shape) for k, i in im.items()}
        ends = {k: im[k] for k in ('top', 'side', 'bottom') if k in im} if shape not in ('door', 'tall_plant') else {}; T = lambda k: f'{m}_{k}' if k in ends else m if k != 'bottom' or 'top' not in ends else f'{m}_top'
        for k, i in im.items():
            if k == 'end' or k == 'all' and ({'top', 'side'} <= set(im) and shape in ('cube', 'pillar', 'set', 'falling') or {'top', 'bottom'} <= set(im) and shape in ('door', 'tall_plant')): continue
            tex(f'block/{id}' if k == 'all' else f'block/{id}_{k}', i)
        solid_ = parent('cube_bottom_top', top=T('top'), bottom=T('bottom'), side=T('side')) if ends else parent('cube_all', all=m); js(f'models/item/{id}', {'parent': m})
        if shape in ('cube', 'falling', 'set', 'soil'):
            js(f'models/block/{id}', solid_); turn = look in ('dirt', 'sand', 'gravel', 'grass', 'moss'); js(f'blockstates/{id}', {'variants': {'': [{'model': m, 'y': y} for y in (0, 90, 180, 270)] if turn else {'model': m}}})
        if shape == 'set':
            t3 = dict(bottom=T('bottom'), top=T('top'), side=T('side'))
            for s, base in (('stairs', 'stairs'), ('stairs_inner', 'inner_stairs'), ('stairs_outer', 'outer_stairs'), ('slab', 'slab'), ('slab_top', 'slab_top')): js(f'models/block/{id}_{s}', parent(base, **t3))
            for s, base in (('wall_post', 'template_wall_post'), ('wall_side', 'template_wall_side'), ('wall_side_tall', 'template_wall_side_tall'), ('wall_inventory', 'wall_inventory')): js(f'models/block/{id}_{s}', parent(base, wall=T('side')))
            js(f'blockstates/{id}_stairs', swap('oak_stairs', f'{id}_stairs')); js(f'blockstates/{id}_slab', swap('oak_slab', f'{id}_slab', [('minecraft:block/oak_planks', m)])); js(f'blockstates/{id}_wall', swap('cobblestone_wall', f'{id}_wall'))
            stem = re.sub(r'(?<=[a-z]{3})s$', '', b['name']) if not b['name'].endswith('ss') else b['name']
            for s in ('stairs', 'slab', 'wall'): lang[f'block.{ns}.{id}_{s}'] = f'{stem} {s.capitalize()}'; js(f'models/item/{id}_{s}', {'parent': f'{m}_{s}' if s != 'wall' else f'{m}_wall_inventory'})
        if shape == 'pillar':
            js(f'models/block/{id}', parent('cube_column', end=T('top'), side=T('side'))); js(f'models/block/{id}_horizontal', parent('cube_column_horizontal', end=T('top'), side=T('side'))); js(f'blockstates/{id}', {'variants': {'axis=x': {'model': m + '_horizontal', 'x': 90, 'y': 90}, 'axis=y': {'model': m}, 'axis=z': {'model': m + '_horizontal', 'x': 90}}})
        if shape == 'plant': js(f'models/block/{id}', parent('cross', cross=m)); js(f'blockstates/{id}', {'variants': {'': {'model': m}}}); js(f'models/item/{id}', flat)
        if shape == 'tall_plant':
            for h, k in (('lower', 'bottom'), ('upper', 'top')): js(f'models/block/{id}_{h}', parent('cross', cross=f'{m}_{k}' if k in im else m))
            js(f'blockstates/{id}', {'variants': {f'half={h}': {'model': f'{m}_{h}'} for h in ('lower', 'upper')}}); flat['textures']['layer0'] = f'{m}_top' if 'top' in im else m; js(f'models/item/{id}', flat)
        if shape == 'pane':
            for s in ('post', 'side', 'side_alt', 'noside', 'noside_alt'): js(f'models/block/{id}_{s}', parent(f'template_glass_pane_{s}', pane=m, edge=T('top')))
            js(f'blockstates/{id}', swap('glass_pane', id)); js(f'models/item/{id}', flat)
        if shape == 'carpet': js(f'models/block/{id}', parent('carpet', wool=m)); js(f'blockstates/{id}', {'variants': {'': {'model': m}}})
        if shape == 'leaves': js(f'models/block/{id}', parent('leaves', all=m)); js(f'blockstates/{id}', {'variants': {'': {'model': m}}})
        if shape == 'ladder': js(f'models/block/{id}', parent('ladder', texture=m, particle=m)); js(f'blockstates/{id}', swap('ladder', id)); js(f'models/item/{id}', flat)
        if shape == 'fence':
            for s in ('post', 'side', 'inventory'): js(f'models/block/{id}_{s}', parent(f'fence_{s}', texture=m))
            js(f'blockstates/{id}', swap('oak_fence', id)); js(f'models/item/{id}', {'parent': f'{m}_inventory'})
        if shape == 'door':
            for half in ('bottom', 'top'):
                for s in ('left', 'left_open', 'right', 'right_open'): js(f'models/block/{id}_{half}_{s}', parent(f'door_{half}_{s}', bottom=f'{m}_bottom', top=f'{m}_top'))
            js(f'blockstates/{id}', swap('oak_door', id)); i = im['bottom'].__class__; from PIL import Image; icon = Image.new('RGBA', (16, 16)); pair = Image.new('RGBA', (16, 32)); pair.paste(im['top'], (0, 0)); pair.paste(im['bottom'], (0, 16)); icon.paste(pair.resize((8, 16), 0), (4, 0)); tex(f'item/{id}', icon); js(f'models/item/{id}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ns}:item/{id}'}})
    for b in d['blocks']:
        if b.get('icon'): s = short(b['id']); tex(f'item/{s}', painter('item')(*b['icon'], wk.seed(b['id']) % 100000)); js(f'models/item/{s}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ns}:item/{s}'}})
    def thing(id, name, img, parent='item/generated', **more): s = short(id); tex(f'item/{s}', img); js(f'models/item/{s}', {'parent': f'minecraft:{parent}', 'textures': {'layer0': f'{ns}:item/{s}'}, **more}); lang[f'item.{ns}.{s}'] = name
    for i in d['items'] + d['accessories']: thing(i['id'], i['name'], painter('item')(i['shape'], i['colors'], wk.seed(i['id']) % 100000), 'item/handheld' if i['shape'] in ('tool', 'key', 'bone') else 'item/generated')
    for f in d['families']:
        for x in f['weapons']:
            w.look[x['item']] = w.look.get(x['item']) or model.stock(x['type'], f['colors'], f['style'])
            if w.look.get(x['item']):
                q = short(x['item']); img, m = model.hand_item(f'{ns}:item/{q}', w.look[x['item']], x['type'], w.errors.append); tex(f'item/{q}', img); js(f'models/item/{q}', m); lang[f'item.{ns}.{q}'] = x['name']; continue
            if x['type'] == 'bow':
                q = short(x['item'])
                for i in range(3): tex(f'item/{q}_{i}', painter('weapon')(f['style'], f'bow_{i}', f['colors'], wk.seed(x['item']) % 100000)); js(f'models/item/{q}_{i}', {'parent': 'minecraft:item/bow', 'textures': {'layer0': f'{ns}:item/{q}_{i}'}})
            thing(x['item'], x['name'], painter('weapon')(f['style'], x['type'], f['colors'], wk.seed(x['item']) % 100000), 'item/bow' if x['type'] in ('bow', 'crossbow') else 'item/generated' if x['type'] in ('catalyst', 'totem', 'spellbook', 'throwing') else 'item/handheld', **({'overrides': [{'predicate': {'pulling': 1, **({'pull': n} if n else {})}, 'model': f'{ns}:item/{short(x["item"])}_{i}'} for i, n in enumerate((0, .65, .9))]} if x['type'] == 'bow' else big(x['type'])))
    import wk_gear; wk_gear.emit(d, thing, tex, js, lang)
    for a in d['armours']:
        for weight, pieces in a['items'].items():
            l1, l2, icons = painter('armour')(a['colors'], weight); s = f'{short(a["id"])}_{weight}'
            for n, l in ((1, l1), (2, l2)): tex(f'models/armor/{s}_layer_{n}', l)
            for p, item in pieces.items(): thing(item, f'{a[weight]} {p.capitalize()}', icons[p])
    for m in d['mobs'] + d['npcs']:
        img, glow = model.paint(w.look[m['id']], m['tex'], short(m['id'])); s = short(m['id']); tex(f'entity/{s}', img); lang[f'entity.{ns}.{s}'] = m['name']
        if m['kind'] != 'npc': js(f'models/item/{s}_spawn_egg', {'parent': 'minecraft:item/template_spawn_egg'}); lang[f'item.{ns}.{s}_spawn_egg'] = f'{m["name"]} Spawn Egg'
        if glow: tex(f'entity/{s}_glow', glow)
    if d['world']: lang[f'world.{ns}'] = d['world']['name']; lang.update({f'biome.{ns}.{short(z["id"])}': z['name'] for z in d['world']['zones']})
    # Registered in Java, so no content file names them.
    if ns == 'worldkeepers': lang.update({'block.worldkeepers.gate': 'Gateway', **{f'entity.worldkeepers.{k}': v for k, v in {'combat_shot': 'Shot', 'shot': 'Shot', 'knife': 'Thrown Knife', 'combat_helper': 'Helper', 'helper': 'Helper', 'mount': 'Mount'}.items()}})
    for k in d['loot']: lang[f'emi_loot.chest.{ns}:chests/{short(k)}'] = short(k).replace('_', ' ').title() + ' Chest'
    import bridge, rooms
    if hasattr(rooms, 'tables'): t, l = rooms.tables(ns, bridge.plan(), *[d.get('goods', [])][:rooms.tables.__code__.co_argcount - 2]); files.update(t); lang.update(l)  # what the chests of the places hold, for EMI Loot
    js('lang/en_us', lang)


def cut(img, shape):
    """A ladder or a crystal-like sprig out of a full texture."""
    from PIL import Image, ImageDraw
    k = Image.new('L', (16, 16)); d = ImageDraw.Draw(k)
    if shape == 'ladder': [d.rectangle(r, 255) for r in ((2, 0, 3, 15), (12, 0, 13, 15), *[(1, y, 14, y + 1) for y in (1, 5, 9, 13)])]
    else: [d.polygon(p, 255) for p in (((7, 1), (10, 6), (9, 15), (6, 15), (5, 6)), ((2, 7), (5, 10), (6, 15), (3, 15), (1, 10)), ((13, 5), (15, 9), (12, 15), (9, 15), (11, 9)))]
    out = Image.new('RGBA', (16, 16)); out.paste(img.convert('RGBA').crop((0, 0, 16, 16)), (0, 0), k); return out


def big(kind):
    """Heavy weapons are held larger."""
    s = {'greatsword': 1.45, 'hammer': 1.35, 'staff': 1.35, 'spear': 1.5}.get(kind)
    if not s: return {}
    t = lambda r, p, q: {'rotation': r, 'translation': p, 'scale': [q] * 3}
    return {'display': {'thirdperson_righthand': t([0, -90, 55], [0, 4 * s + 1, .5], .85 * s), 'thirdperson_lefthand': t([0, 90, -55], [0, 4 * s + 1, .5], .85 * s), 'firstperson_righthand': t([0, -90, 25], [1.13, 3.2 * s, 1.13], .68 * s), 'firstperson_lefthand': t([0, 90, -25], [1.13, 3.2 * s, 1.13], .68 * s)}}


def door_faces(img):
    """Two door halves with frame and handle out of a flat texture."""
    from PIL import ImageDraw, ImageEnhance
    dark = lambda f: ImageEnhance.Brightness(img.convert('RGB')).enhance(f).convert('RGBA').resize((16, 16), 0); out = {}
    for k in ('top', 'bottom'):
        i = dark(.72); p = dark(1.05)
        for x in (2, 9): i.paste(p.crop((0, 0, 5, 12)), (x, 2 if k == 'top' else 1))
        d = ImageDraw.Draw(i); d.rectangle((13, 13, 14, 14), '#e0b84a') if k == 'top' else None; out[k] = i
    return out


# --- data -------------------------------------------------------------------------------------------------------------
def data(w, d, files):
    ns = w.ns; js = lambda p, o: files.__setitem__(f'data/{ns}/{p}.json', json.dumps(o, separators=(',', ':'))); tags = {t: [] for t in TAGS}; safe = [{'condition': 'minecraft:survives_explosion'}]
    def drop(block, item, fn=None, cond=()): js(f'loot_table/blocks/{block.split(":")[1]}', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, **({'functions': fn} if fn else {})}], 'conditions': [*safe, *cond]}] if item else []})
    prop = lambda b, k, v: {'condition': 'minecraft:block_state_property', 'block': b, 'properties': {k: v}}
    for b in d['blocks']:
        if b['shape'] == 'crop':
            more = {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': b['drops'], 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}}, {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:binomial_with_bonus_count', 'parameters': {'extra': 0, 'probability': .57}}]}], 'conditions': [prop(b['id'], 'age', '7')]}
            js(f'loot_table/blocks/{b["id"].split(":")[1]}', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': b['drops']}], 'conditions': safe}, more]}); continue
        if b['id'] == 'bone_orchard:giant_pumpkin': js('loot_table/blocks/giant_pumpkin', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': i, **({'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}}]} if i != b['id'] else {})}], 'conditions': safe} for i in (b['id'], 'bone_orchard:giants_seed')]}); tags['mineable/axe'].append(b['id']); continue
        id, sh = b['id'], b['shape']; mine = [id]; drop(id, id if b['drops'] == 'self' else b['drops'], cond=[prop(id, 'half', 'lower')] if sh in ('door', 'tall_plant') else ())
        if sh == 'set':
            mine += [f'{id}_{s}' for s in ('stairs', 'slab', 'wall')]; [tags[t].append(f'{id}_{s}') for s, t in (('stairs', 'stairs'), ('slab', 'slabs'), ('wall', 'walls'))]; drop(f'{id}_stairs', f'{id}_stairs'); drop(f'{id}_wall', f'{id}_wall')
            drop(f'{id}_slab', f'{id}_slab', [{'function': 'minecraft:set_count', 'count': 2, 'add': False, 'conditions': [prop(f'{id}_slab', 'type', 'double')]}])
        if b['tool']: tags[f'mineable/{b["tool"]}'] += mine
        if b['tool'] == 'pickaxe' and b['hard'] >= 3: tags['needs_stone_tool'] += mine
        if sh == 'fence': tags['fences'].append(id); b['tool'] == 'axe' and tags['wooden_fences'].append(id)
        if sh == 'door': tags['doors'].append(id); b['tool'] == 'axe' and tags['wooden_doors'].append(id)
        if sh == 'leaves': tags['leaves'].append(id)
        if b['climb']: tags['climbable'].append(id)
    for t, v in tags.items(): v and js(f'tags/block/{t}', {'values': v})
    # EMI Loot shows these. Our creatures and chests give their things by their own code, nothing is dropped out of these tables.
    seen = lambda kind, rows: {'type': f'minecraft:{kind}', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': i, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}]}], 'conditions': [{'condition': 'minecraft:random_chance', 'chance': c}] if c < 1 else []} for i, a, b, c in rows]}
    bosses = {}
    if (TOOLS / 'boss_drops.py').exists(): import boss_drops, bridge; bosses = boss_drops.drops(bridge.plan())
    for m in d['mobs']:
        rows = [(i, n, n, 1) for i, n in bosses[m['id']]] if m['id'] in bosses else m.get('drops')
        if rows: js(f'loot_table/entities/{m["id"].split(":")[1]}', seen('entity', rows))
    for k, rows in d['loot'].items(): js(f'loot_table/chests/{k.split(":")[1]}', seen('chest', rows))
    W = d['world']
    if not W or ns == 'firstmark' or not W['gen']: return
    g, s = W['gen'], W['sky']; num = lambda c, o: int((c or o)[1:], 16)
    js('dimension/world', {'type': f'{ns}:world', 'generator': {'type': 'worldkeepers:world', 'ns': ns, 'biome_source': {'type': 'worldkeepers:zones', 'ns': ns}}})
    js('dimension_type/world', {'ultrawarm': False, 'natural': False, 'piglin_safe': True, 'respawn_anchor_works': False, 'bed_works': True, 'has_raids': False, 'has_skylight': g['kind'] != 'cavern', 'has_ceiling': False, 'coordinate_scale': 1, 'ambient_light': max(s['light'], .1), 'min_y': g['min_y'], 'height': g['height'], 'logical_height': g['height'],
        'infiniburn': '#minecraft:infiniburn_overworld', 'effects': f'{ns}:world', 'monster_spawn_light_level': {'type': 'minecraft:uniform', 'min_inclusive': 0, 'max_inclusive': 7}, 'monster_spawn_block_light_limit': 0, **({'fixed_time': int(s['time'])} if s['time'] is not None else {})})
    for z in W['zones']:
        ef = {'fog_color': num(s['fog'], ''), 'sky_color': num(s['sky'], ''), 'water_color': num(z['water'], '#3f76e4'), 'water_fog_color': num(z['water'], '#050533')}
        if z['grass']: ef['grass_color'] = ef['foliage_color'] = num(z['grass'], '')
        if z['particles']: p = z['particles'] if isinstance(z['particles'], list) else [z['particles'], .008]; ef['particle'] = {'options': {'type': p[0] if ':' in p[0] else 'minecraft:' + p[0]}, 'probability': p[1]}
        js(f'worldgen/biome/{z["id"].split(":")[1]}', {'has_precipitation': False, 'temperature': .8, 'downfall': .4, 'effects': ef, 'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': []})


def helptext(word=''):
    import inspect, grid, model, wk
    show = lambda n, f, pre='': print(f'{pre}{n}{str(inspect.signature(f)).replace("(g, ", "(").replace("(g)", "()")}' + (f'   # {f.__doc__.strip().splitlines()[0]}' if f.__doc__ else ''))
    for n in wk.__all__:
        if word in n and callable(getattr(wk, n)) and n != 'Grid': show(n, getattr(wk, n))
    for n, f in vars(grid.Grid).items():
        if not n.startswith('_') and word in n and callable(f): show(n, f, 'g.')
    if not word: print('hats:', ' '.join(model.HATS), '\nsounds:', ' '.join(sorted(wk.SOUNDS)), '\nlooks:', ' '.join(sorted(wk.LOOKS)), '\nitem shapes:', ' '.join(sorted(wk.ITEMS)))


def selftest():
    """Typos must be found with their line, joins and corners must match the game."""
    import tempfile, grid, wk
    global FORMER
    wk.CONTENT = Path(tempfile.mkdtemp()); (wk.CONTENT / 'worldkeepers.py').write_text('''from wk import *
block('paper', 'Blank Paper', 'paper', ['#efe9da'])
'''); (wk.CONTENT / 'buried_sun.py').write_text('''from wk import *
item('a', 'A', 'coin', ['red'])
block('b', 'B', 'stone', ['#112233'], shap='set')
mob('m', 'M', body=blob(), traits=['splits:q:2'], attacks=[atk('charge', arc=3)])
npc('n', 'N', look=person(), talk=[node(text=['x'], ask=[opt('y', do=['star:q'], goto='z')])])
zone('z', 'Z', None, 'stone', 'stone', particles='mist')
zone('y', 'Y', None, 'stone', 'stone', particles='sparkels')
quest('q', 'Q', steps=[step('s', 'S', 'bring:a*2>n'), step('t', 'T', 'kill:museum:x')], reward=['a*3', 'xp:5', 'flag:ability_vent', 'flag:met'], needs={'flag:ability_vent': True})
recipe('a', 1, 'paper*2')
recipe('a', 1, 'worldkeepers:paper')
loot('l', [('minecraft:paper', 1, 1, 1)])
mob('p', 'P', body=blob(), traits=['heals_in:paper'], attacks=[atk('shoot', look='paper')])
''')
    w = wk.load('buried_sun'); wk.cur = w; d = wk.finish(w, w.data); q = d['quests'][0]; e = '\n'.join(w.errors)
    for need in (':2: colors', "'shap', did you mean 'shape'", "no mob called 'q'", "has no 'arc'", "unknown verb 'star'", "goto 'z'", 'may name another world', "particle 'sparkels' is unknown"): assert need in e, (need, e)
    assert q['steps'][0]['goal'] == 'bring:buried_sun:a*2>buried_sun:n' and q['reward'] == ['buried_sun:a*3', 'xp:5', 'flag:ability_vent', 'flag:buried_sun:met'] and q['needs'] == {'flag:ability_vent': True}, q
    p = d['mobs'][1]; assert [x for x in w.errors if 'can be two things' in x] == ["content/buried_sun.py:9: item 'paper' can be two things, write 'minecraft:paper' or 'worldkeepers:paper'"], e
    assert [r['in'] for r in d['recipes']] == [['minecraft:paper*2'], ['worldkeepers:paper*1']] and d['loot']['buried_sun:l'][0][0] == 'minecraft:paper' and p['traits'] == ['heals_in:worldkeepers:paper'] and p['attacks'][0]['look'] == 'worldkeepers:paper', (d['recipes'], d['loot'], p)
    g = grid.Grid((7, 4, 7)); g.box(1, 0, 1, 3, 0, 1, 'oak_fence'); g.set(4, 0, 1, 'stone'); g.set(1, 0, 4, 'oak_stairs[facing=east]'); g.set(1, 0, 5, 'oak_stairs[facing=north]'); g.set(5, 0, 5, 'oak_stairs[facing=west]'); grid.connect(g)
    assert g.get(3, 0, 1) == 'oak_fence[north=false,east=true,south=false,west=true]' and g.get(1, 0, 1).startswith('oak_fence[north=false,east=true,south=false,west=false'), g.get(3, 0, 1)
    h = grid.Grid((3, 1, 3)); h.set(1, 0, 1, 'oak_stairs[facing=north]'); h.set(1, 0, 0, 'oak_stairs[facing=east]'); grid.connect(h); assert h.get(1, 0, 1).endswith('shape=outer_right]'), h.get(1, 0, 1)
    r = grid.Grid((3, 2, 5)); r.set(0, 0, 4, 'oak_stairs[facing=south]'); r = r.rotate(1); assert r.size == (5, 2, 3) and r.get(0, 0, 0) == 'oak_stairs[facing=west]', r.names
    FORMER = Path(tempfile.mkdtemp()); a = grid.Grid((3, 2, 3)); a.box(0, 0, 0, 2, 0, 2, 'minecraft:stone'); old = grid.encode(a, a.names, [{'k': 'sign:x', 'p': [0, 1, 0]}], 'south'); write(FORMER / '1/t/a.wkb', old)
    a = grid.Grid((5, 2, 3)); a.box(1, 0, 0, 3, 0, 2, 'minecraft:stone'); a.set(4, 0, 1, 'minecraft:dirt'); a.set(2, 0, 1, 'minecraft:glass'); assert mend('t', 'a', old) is None; m = mend('t', 'a', grid.encode(a, a.names, [{'k': 'sign:x', 'p': [2, 1, 1]}], 'south')); n = struct.unpack('>i', m[:4])[0]; h = json.loads(m[4:4 + n])
    assert h['n'] == 2 and h['moved'] == [['sign:x', [-1, 1, -1], [0, 1, 0]]] and np.frombuffer(m[4 + n:4 + n + 4], '<i2').tolist() == [0, 2], h
    print('selftest ok')


def main(a):
    if a[:1] == ['selftest']: return selftest()
    if a[:1] == ['help']: return helptext(*a[1:2])
    if a[:1] == ['former']: return former(*a[1:3])
    extra = [x for x in a if x in ('look', 'walk')]; only = [x for x in a if x in ORDER]; bad = [x for x in a if x not in extra + only + ['--stale']]
    if bad: sys.exit(f'{bad[0]!r}: no such world. {__doc__}')
    todo = stale() if '--stale' in a else only or [ns for ns in ORDER if (CONTENT / f'{ns}.py').exists()]
    for ns in todo:
        if not (CONTENT / f'{ns}.py').exists(): sys.exit(f'content/{ns}.py does not exist')
    if not todo: return common()
    if len(todo) == 1: sys.exit(0 if generate(todo[0], 'look' in extra, 'walk' in extra) else 1)
    ok, run = True, []
    for ns in todo + [None] * 4:
        while run and (len(run) >= 4 or ns is None):
            n, p = run.pop(0); out = p.communicate()[0]; print(out, end=''); ok &= p.returncode == 0
            if ns is None and not run: break
        if ns: run.append((ns, subprocess.Popen([sys.executable, __file__, ns, *extra], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, env={**os.environ, 'WK_PART': '1'})))
    common(); import bridge; bridge.missing(GEN); sys.exit(0 if ok else 1)


if __name__ == '__main__': main(sys.argv[1:])
