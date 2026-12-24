#!/usr/bin/env python3
"""holes.py [ns | ns:build ...] [--draw]   what hangs in the air and where one falls: edges, hanging, doors, paths. Positions are relative to the base cell, as in the content files with base=(x, y, z)
holes.py --all ...     also edges in places not marked safe (listed, never counted)
holes.py --test        one line for all worlds, fails when a building has more than its limit. Runs with every game test
holes.py selftest"""
import ast, functools, gzip, hashlib, json, math, os, re, struct, sys, time
from collections import Counter, defaultdict
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np

ROOT = Path(__file__).resolve().parent.parent; GEN = ROOT / 'src/main/generated/wk'
OWNER = ROOT / '.owner'; MAIN = Path(OWNER.read_text().splitlines()[0]) if OWNER.exists() else ROOT
CACHE = MAIN / 'build/holes'  # by content, shared by all copies
# What is meant to hang or to be open stands in content/<ns>_builds.py: MEANT = [('build or *', None or (x0, y0, z0, x1, y1, z1), 'loose:nightlight hangs', 'why'), ...], relative to the base cell.
# Every world: a build may not have more than stands in holes_limits.json (`holes.py --limits ns` writes today's numbers), one that is not named there none.
STRICT = tuple(sorted(p.stem for p in GEN.glob('*.json') if p.stem not in ('plan', 'index'))); FILE = Path(__file__).with_name('holes_limits.json'); LIMITS = json.loads(FILE.read_text()) if FILE.exists() else {}
KINDS = ('edge', 'table', 'hangs', 'loose', 'falls', 'door', 'path')
SAY = dict(edge='one steps off and falls', table='a table without legs', hangs='nothing holds it', loose='hangs in the air', falls='it drops as soon as something beside it changes', door='a door that leads nowhere', path='a path that ends at a wall')


# --- what a block is --------------------------------------------------------------------------------------------------
PASS = re.compile(r'^(air|cave_air|void_air|light|structure_void|barrier|short_grass|tall_grass|fern|large_fern|vine|cave_vines.*|weeping_vines.*|twisting_vines.*|glow_lichen|.*_carpet|moss_carpet|.*torch|.*_button|lever|.*pressure_plate|.*sign|.*banner|.*tulip|poppy|dandelion|blue_orchid|allium|azure_bluet|oxeye_daisy|cornflower|lily_of_the_valley|wither_rose|torchflower.*|pitcher_.*|sunflower|lilac|rose_bush|peony|wheat|carrots|potatoes|beetroots|.*_stem|nether_wart|sweet_berry_bush|.*mushroom|.*fungus|.*_roots|nether_sprouts|.*sapling|mangrove_propagule|pink_petals|dead_bush|sugar_cane|.*rail|ladder|.*_door|.*fence_gate|.*_coral.*|cobweb|tripwire.*|redstone_wire|redstone_torch|repeater|comparator|fire|soul_fire|seagrass|tall_seagrass|kelp.*|bubble_column|snow|frogspawn|hanging_roots|spore_blossom|.*amethyst_bud|amethyst_cluster|small_dripleaf|big_dripleaf.*|sculk_vein|.*portal|end_gateway)$')
CLIMB = re.compile(r'^(ladder|.*vine.*|scaffolding|water|bubble_column|kelp.*)$')
THIN = re.compile(r'(fence$|_wall$|_pane$|iron_bars|chain$|lantern$|lightning_rod|end_rod|candle|^potted_|flower_pot|_head$|_skull$|_egg$|sea_pickle|pointed_dripstone|bamboo$|cactus|bell$|decorated_pot|conduit|brewing_stand|_trapdoor$|grindstone|anvil$|cocoa|chorus)')
FURNITURE = re.compile(r'(barrel|chest|furnace|smoker|lectern|crafting_table|cartography_table|fletching_table|smithing_table|loom$|stonecutter|bookshelf|jukebox|note_block|composter|cauldron|hopper|_bed$|cake|campfire|enchanting_table|beacon$|beehive|bee_nest|hay_block|pumpkin|melon$|jack_o|shulker_box|dispenser|dropper|observer|crafter|_wool$|tnt$|target$|bell_brass$|lamp)')
ROOF = re.compile(r'(shingle|_tiles?(_|$)|roof|thatch)')
GROUND = re.compile(r'^(grass_block|dirt|coarse_dirt|rooted_dirt|podzol|mycelium|moss_block|mud|packed_mud|clay|gravel|.*sand|sandstone|red_sandstone|snow_block|powder_snow|farmland|dirt_path|stone|andesite|diorite|granite|tuff|calcite|deepslate|netherrack|.*nylium|end_stone|ice|packed_ice|blue_ice|soul_soil|soul_sand|cobblestone|mossy_cobblestone|terracotta|.*_terracotta|basalt|blackstone)$')
FALLS = re.compile(r'^(sand|red_sand|suspicious_sand|suspicious_gravel|gravel|.*_concrete_powder|(chipped_|damaged_)?anvil|dragon_egg)$')
PATHS = re.compile(r'(^dirt_path$|^gravel$|_path$|path_|paving|road)')
PLANT = re.compile(r'^(short_grass|tall_grass|fern|large_fern|.*tulip|poppy|dandelion|blue_orchid|allium|azure_bluet|oxeye_daisy|cornflower|lily_of_the_valley|wither_rose|torchflower|sunflower|lilac|rose_bush|peony|wheat|carrots|potatoes|beetroots|sweet_berry_bush|brown_mushroom|red_mushroom|.*_fungus|crimson_roots|warped_roots|.*sapling|pink_petals|dead_bush|azalea|flowering_azalea|nether_wart)$')
BELOW = re.compile(r'^(.*candle|torch|soul_torch|redstone_torch|.*carpet|.*pressure_plate|.*rail|snow|cake|.*candle_cake|potted_.*|flower_pot|redstone_wire|repeater|comparator|turtle_egg|sea_pickle|.*_bed|lectern|brewing_stand|decorated_pot)$')
BACK = re.compile(r'(^ladder$|wall_torch$|wall_sign$|wall_banner$|_wall_fan$|^tripwire_hook$|wall_head$|wall_skull$)')
STEP = {'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}; D4 = tuple(STEP.values())


@functools.cache
def worlds():
    """All generated worlds, and every block of our own by id."""
    w = {}; own = {}
    for f in sorted(GEN.glob('*.json')):
        d = json.loads(f.read_text())
        if isinstance(d, dict) and 'ns' in d: w[d['ns']] = d; own.update({b['id']: b for b in d.get('blocks', [])})
    return w, own


def block(name, own):
    """top and low: how high the solid part of the cell reaches, in sixteenths, 0 0 for nothing. foot: one stands on it. need: what has to hold it."""
    full, _, st = name.partition('['); ns, _, id = full.rpartition(':'); s = dict(q.split('=') for q in st.rstrip(']').split(',') if '=' in q); b = own.get(full); base = re.sub(r'_(stairs|slab|wall)$', '', full)
    o = dict(id=id, top=16, low=0, foot=True, thin=False, climb=False, need='', dir=None, kind='cube', roof=bool(ROOF.search(id)), ground=False, s=s, plant=False, fluid=id in ('water', 'lava'), air=id in ('air', 'cave_air', 'void_air', 'light', 'structure_void'), path=bool(PATHS.search(id)), furniture=bool(FURNITURE.search(id)), falls=bool(FALLS.search(id)) or (b or {}).get('shape') == 'falling')
    if own.get(base, {}).get('look') == 'roof_tiles': o['roof'] = True
    if b is None and full != base and base in own: b = {'shape': 'stairs' if id.endswith('_stairs') else 'slab' if id.endswith('_slab') else 'wall', 'solid': True}
    if id == 'leaves' or id.endswith('_leaves') or b and b.get('shape') == 'leaves': return o | dict(kind='leaves', plant=False, foot=False)
    if id.endswith('_stairs'): return o | dict(kind='stairs', up=s.get('half') == 'top')
    if id.endswith('_slab'): t = s.get('type', 'bottom'); return o | dict(kind='slab', top=8 if t == 'bottom' else 16, low=8 if t == 'top' else 0)
    if b and 'shape' in b and b['shape'] not in ('cube', 'set', 'pillar', 'falling', 'stairs', 'slab'):
        k = b['shape']; o['ground'] = False
        if k in ('plant', 'tall_plant'): return o | dict(kind='plant', top=0, foot=False, plant=True, need='' if s.get('half') == 'upper' else 'below')
        if k == 'carpet': return o | dict(kind='carpet', top=0, foot=False, need='below')
        if k == 'ladder': return o | dict(kind='ladder', top=0, foot=False, climb=True, need='back', dir=STEP.get(s.get('facing', 'north')))
        if k in ('pane', 'fence', 'wall'): return o | dict(kind=k, top=24 if k != 'pane' else 16, foot=False, thin=True)
        if k == 'door': return o | dict(kind='door', top=0, foot=False)
        if k == 'prop':
            m = b.get('model') or []; hi = max([q['o'][1] + q['s'][1] for q in m] or [16]); wide = max([q['s'][0] * q['s'][2] for q in m if q['o'][1] + q['s'][1] > hi - 1.5] or [256]); touch = any(q['o'][1] <= .1 for q in m)
            return o | dict(kind='prop', top=min(24, round(hi)) if b.get('solid', True) else 0, foot=wide >= 140 and b.get('solid', True), thin=wide < 140, furniture=True, need='any')
    if b: return o | dict(climb=bool(b.get('climb')), ground=b.get('look') in ('grass', 'dirt', 'sand', 'gravel', 'moss', 'stone', 'snow', 'mud'))
    if o['air']: return o | dict(kind='air', top=0, foot=False)
    if o['fluid']: return o | dict(kind='fluid', top=0, foot=False, climb=id == 'water')
    if id.endswith('_door'): return o | dict(kind='door', top=0, foot=False, need='below' if s.get('half') != 'upper' else '')
    if id.endswith('_trapdoor'): op = s.get('open') == 'true'; return o | dict(kind='trapdoor', top=16 if op or s.get('half') == 'top' else 3, low=0 if op or s.get('half') != 'top' else 13, foot=not op, thin=op)
    if id in ('lantern', 'soul_lantern'): return o | dict(kind='lantern', top=9, foot=False, thin=True, need='above' if s.get('hanging') == 'true' else 'below')
    if id == 'chain': return o | dict(kind='chain', foot=False, thin=True, need='pole' if s.get('axis', 'y') == 'y' else 'any')
    if BACK.search(id): return o | dict(kind='back', top=0, foot=False, climb=id == 'ladder', need='back', dir=STEP.get(s.get('facing', 'north')))
    if 'azalea' in id and 'leaves' not in id: return o | dict(kind='low', foot=False, need='below')
    if PLANT.search(id): return o | dict(kind='plant', top=0, foot=False, plant=True, need='' if s.get('half') == 'upper' else 'below')
    if BELOW.search(id): return o | dict(kind='low', top=0 if PASS.search(id) else 9 if id.endswith('_bed') else 8, foot=id.endswith('_bed'), thin=not id.endswith('_bed'), need='below')
    if id == 'lily_pad': return o | dict(kind='low', top=0, foot=False, need='water')
    if id in ('spore_blossom', 'hanging_roots') or id.endswith('hanging_sign') and 'wall' not in id: return o | dict(kind='above', top=0, foot=False, need='above')
    if PASS.search(id): return o | dict(kind='soft', top=0, foot=False, climb=bool(CLIMB.search(id)), need='any' if id in ('vine', 'glow_lichen') else '')
    if THIN.search(id): return o | dict(kind='thin', top=24 if re.search(r'fence$|_wall$', id) else 16, foot=False, thin=True)
    if id == 'campfire' or id == 'soul_campfire': return o | dict(top=7)
    return o | dict(ground=bool(GROUND.search(id)), climb=id == 'scaffolding')


def read(p):
    b = gzip.open(p).read(); n = struct.unpack('>i', b[:4])[0]; h = json.loads(b[4:4 + n]); sx, sy, sz = h['size']
    return np.frombuffer(b[4 + n:], '<u2').reshape(sy, sz, sx).transpose(2, 0, 1), h


PAD = 6


def groups(at, reach=1.8):
    """Cells that touch each other, as a list of arrays."""
    from scipy.sparse.csgraph import connected_components
    from scipy.spatial import cKDTree
    if not len(at): return []
    n, lab = connected_components(cKDTree(at).sparse_distance_matrix(cKDTree(at), reach, output_type='coo_matrix')) if len(at) > 1 else (1, np.zeros(1, int)); o = np.argsort(lab, kind='stable'); return np.split(at[o], np.cumsum(np.bincount(lab))[:-1])


class Look:
    """One building with empty cells around it. land: below its base cell lies ground where the plan is empty. alone: it is laid over something this file does not know, so its outside counts as solid."""
    def __init__(s, a, h, land=True, alone=False, own=None):
        own = worlds()[1] if own is None else own; s.h, s.land, s.alone = h, land, alone; names = h['palette']; base = h['base']
        s.t = T = [block('air', own) | dict(kind='none'), *(block(n, own) for n in names), block('stone', own) | dict(id='earth', kind='earth', ground=True)]; E = len(T) - 1
        full = np.array([not t['air'] for t in T])[a]; box = [np.flatnonzero(full.any(tuple(q for q in range(3) if q != k))) for k in range(3)]; lo = [int(b[0]) if len(b) else 0 for b in box]; hi = [int(b[-1]) + 1 if len(b) else 1 for b in box]
        s.lo = [l - PAD for l in lo]; s.base = [b - l for b, l in zip(base, s.lo)]; by = s.base[1]; a = np.pad(a[tuple(slice(p, q) for p, q in zip(lo, hi))], PAD).astype(np.uint16)
        if land: low = a[:, :max(0, by + 1)]; low[low == 0] = E
        if alone: a[a == 0] = E
        s.a, s.A, s.E = a, a.ravel(), E; X, Y, Z = a.shape; s.o = np.array([Y * Z, Z, 1]); s.N = a.size; s.lut = {k: np.array([bool(t[k]) for t in T]) for k in ('foot', 'climb', 'roof', 'furniture', 'ground', 'fluid', 'path', 'thin')}; s.top = np.array([t['top'] for t in T]); s.low = np.array([t['low'] for t in T]); s.pas = s.top == 0
        s.carry = np.array([not t['air'] and not t['fluid'] and t['need'] != 'water' and not (t['plant'] and t['s'].get('half') != 'lower') for t in T])

    def off(s, dx, dy, dz): return int(dx * s.o[0] + dy * s.o[1] + dz)
    def is_(s, test): return np.array([bool(test(t)) for t in s.t])
    def find(s, lut): return np.flatnonzero(lut[s.A])
    def at(s, i): return np.stack(np.unravel_index(i, s.a.shape), 1)
    def near(s, i, dx, dy, dz): return s.A[np.clip(i + s.off(dx, dy, dz), 0, s.N - 1)]
    def rel(s, p): return tuple(int(v - b) for v, b in zip(p, s.base))
    def id(s, p): return s.t[s.a[tuple(p)]]['id']
    def add(s, out, kind, cells, reach=1.8, least=1, say=None):
        for c in groups(cells, reach):
            if len(c) >= least: c = c[np.lexsort(c.T)]; m = c[len(c) // 2]; out.append((kind, *s.rel(m), len(c), say(c) if say else Counter(s.id(q) for q in c).most_common(1)[0][0]))

    # --- where one walks ---
    def walk(s):
        from scipy import sparse
        from scipy.sparse import csgraph
        A, pas, top, L, near = s.A, s.pas, s.top, s.lut, s.near; Z = s.a.shape[2]; Y = s.a.shape[1]; i = s.find(L['foot']); i = i[(i % (Y * Z) // Z > 0) & (i % (Y * Z) // Z < Y - 3)]
        i = i[pas[near(i, 0, 1, 0)] & (pas[near(i, 0, 2, 0)] | (top[A[i]] <= 8) & (s.low[near(i, 0, 2, 0)] >= 8))]; i = i[~(L['roof'] | s.is_(lambda t: t['kind'] == 'leaves'))[A[i]]]; v = A[i]; s.i = i; s.H = H = (i % (Y * Z) // Z) * 16 + top[v]; n0 = len(i)
        c = s.find(L['climb'] & pas); num = np.zeros(s.N, np.int32); num[i] = np.arange(1, n0 + 1); num[c] = np.arange(n0 + 1, n0 + 1 + len(c)); n = n0 + len(c) + 1; Hn = np.concatenate([[-9999], H]); to = lambda k, *d: num[np.clip(k + s.off(*d), 0, s.N - 1)]
        leaf = s.is_(lambda t: t['kind'] == 'leaves'); bad = (L['roof'] | leaf | L['furniture'])[v]; good = np.concatenate([[False], ~bad, np.zeros(len(c), bool)]); flat = lambda q: (q > 0) & (q <= n0)
        def level(dx, dz):
            m = np.zeros(n0, bool)
            for dy in (-1, 0, 1): q = to(i, dx, dy, dz); q[~flat(q)] = 0; m |= good[q] & (abs(Hn[q] - H) <= 8)
            return m
        S = {(x, z): level(x, z) for x in (-1, 0, 1) for z in (-1, 0, 1) if x or z}; wide = np.zeros(n0, bool)
        for x in (1, -1):
            for z in (1, -1): wide |= S[x, 0] & S[0, z] & S[x, z]
        # Floors only: two wide, or a ledge along a wall that leads to one; sixteen blocks in one piece, no steps and no tops of things.
        s.wide = wide & ~bad & ~s.is_(lambda t: t['kind'] == 'stairs')[v]; me = np.arange(1, n0 + 1); wall = lambda dx, dz: ~pas[near(i, dx, 1, dz)] & ~pas[near(i, dx, 2, dz)]; plain = ~bad & ~s.is_(lambda t: t['kind'] == 'stairs')[v]
        ledge = plain & ~s.wide & ((wall(1, 0) ^ wall(-1, 0)) | (wall(0, 1) ^ wall(0, -1))); ok = np.concatenate([[False], s.wide | ledge, np.zeros(len(c), bool)]); fr, tt = [], []
        for dx, dz in ((1, 0), (0, 1)):
            for dy in (-1, 0, 1): q = to(i, dx, dy, dz); q[~flat(q)] = 0; k = ok[q] & (s.wide | ledge) & (abs(Hn[q] - H) <= 8); fr.append(me[k]); tt.append(q[k])
        lab = csgraph.connected_components(sparse.csr_matrix((np.ones(sum(map(len, fr)), np.int8), (np.concatenate(fr), np.concatenate(tt))), shape=(n, n)), directed=False)[1]; s.floor = (s.wide | ledge) & (np.bincount(lab[1:n0 + 1], s.wide, minlength=lab.max() + 1)[lab[1:n0 + 1]] >= 16); steps = s.is_(lambda t: t['kind'] == 'stairs' and not t.get('up') and not t['roof'])
        easy = np.concatenate([[False], (L['ground'][v] | s.wide | steps[v]) & ~leaf[v], np.zeros(len(c), bool)]); fr, tt = [], []; me = np.arange(1, n0 + 1); mc = np.arange(n0 + 1, n)
        def link(a_, b_, ok): fr.append(a_[ok]); tt.append(b_[ok])
        for dx, _, dz in D4:
            for dy in (1, 0, -1, -2, -3, -4):
                q = to(i, dx, dy, dz); ok = flat(q); D = np.where(ok, Hn[np.where(ok, q, 0)] - H, 99); ok &= (D <= 20) & (D >= -56) & ((D <= 9) | easy[q])
                for k in range(dy + 1, 3): ok &= pas[near(i, dx, k, dz)]                        # room to step down or over
                if dy == 1: ok &= pas[near(i, 0, 3, 0)]
                link(me, q, ok); q = to(i, dx, dy, dz)
                if -2 < dy: link(me, q, q > n0); w = to(c, dx, dy, dz); link(mc, w, flat(w))
        trap = s.is_(lambda t: t['kind'] == 'trapdoor')
        for dy in (1, -1): w = to(c, 0, dy, 0); link(mc, w, w > 0); w = to(i, 0, dy, 0); link(me, w, w > n0)
        start = np.zeros(n, bool); marks = s.h.get('marks', [])
        for m in marks:
            if not m['k'].startswith(('spawn', 'npc:', 'point:', 'chest:', 'gate:', 'boss:', 'sign:')): continue
            p = [q - l for q, l in zip(m['p'], s.lo)]
            for y in (p[1] - 1, p[1], p[1] - 2):
                if 0 < y < Y and 0 <= p[0] < s.a.shape[0] and 0 <= p[2] < Z and flat(q := num[p[0] * Y * Z + y * Z + p[2]]): start[q] = True; break
        start[1:n0 + 1] |= v == s.E                                                 # one walks in from the land around it
        w = np.flatnonzero(start); fr.append(np.zeros(len(w), int)); tt.append(w); fr, tt = np.concatenate(fr), np.concatenate(tt); seen = np.zeros(n, bool); seen[csgraph.breadth_first_order(sparse.csr_matrix((np.ones(len(fr), np.int8), (fr, tt)), shape=(n, n)), 0, return_predecessors=False)] = True
        s.seen = seen[1:n0 + 1] & (v != s.E); return s

    def edges(s):
        """Floors with an open side of three blocks or more. Stops at anything one cannot walk through, ends softly in water."""
        from scipy.spatial import cKDTree
        A, pas, near = s.A, s.pas, s.near; use = s.seen & s.floor; wild = s.lut['ground'][A[s.i]] & ~s.lut['path'][A[s.i]]; made = use & ~wild; j = np.flatnonzero(use & wild)
        if len(j): use[j] = cKDTree(s.at(s.i[made])).query(s.at(s.i[j]), distance_upper_bound=5)[0] < 5 if made.any() else False        # a cliff in the wild is a cliff, one beside a way is a trap
        i, H = s.i[use], s.H[use]; oy = s.off(0, 1, 0); climb, wet = s.lut['climb'], s.lut['fluid']; stairs = s.is_(lambda t: t['kind'] == 'stairs'); half = s.is_(lambda t: t['kind'] == 'slab' and t['top'] == 8); cells, deep, stair = [], [], []; Y, Z = s.a.shape[1:]
        thin = s.lut['thin'] & (s.top > 8); reach = lambda k: s.top[A[k]] + (k % (Y * Z) // Z) * 16
        def fall(k, h):
            """How deep one falls down a column that starts at the cells k, and the block that ends it."""
            y = k % (Y * Z) // Z; live = np.ones(len(k), bool)
            while live.any(): live = live & (y > 0) & pas[A[k]] & ~wet[A[k]]; k = np.where(live, k - oy, k); y = np.where(live, y - 1, y)
            end = A[k]; none = pas[end] & ~wet[end]; return np.where(wet[end], 0, np.where(none, 1600, h - y * 16 - s.top[end])), end, k
        for dx, _, dz in D4:
            o = s.off(dx, 0, dz); ok = pas[near(i, dx, 2, dz)] & pas[near(i, dx, 1, dz)] & ~climb[near(i, dx, 0, dz)] & ~climb[near(i, dx, -1, dz)] & ~climb[near(i, dx, 1, dz)]; me, h = i[ok], H[ok]; d, end, k = fall(me + o, h)
            # The top of a fence or wall that stands lower than this floor holds nobody: half a step up at most, and over.
            over = np.flatnonzero(thin[end] & (reach(k) - h <= 9) & (d <= 40) & (d > -10)); m2 = me[over] + 2 * o
            if len(over): free = np.all([pas[A[np.clip(m2 + q * oy, 0, s.N - 1)]] & ~climb[A[np.clip(m2 + q * oy, 0, s.N - 1)]] for q in (1, 2)], 0); d2, e2, _ = fall(m2, h[over]); d[over] = np.where(free, d2, 0); end = end.copy(); end[over] = e2
            bad = d > 40; cells.append(me[bad]); deep.append(d[bad]); stair.append(stairs[end[bad]] | half[end[bad]] & half[A[me[bad]]])
        cells = np.concatenate(cells); out = []
        if not len(cells): return out
        far = dict(); on = Counter()
        for c, d, q in zip(cells, np.concatenate(deep), np.concatenate(stair)): far[c] = max(far.get(c, 0), int(d)); on[c] += bool(q)
        key = lambda q: int(q[0] * Y * Z + q[1] * Z + q[2])
        for c in groups(s.at(np.unique(cells))):
            if len(c) < 3 or sum(on[key(q)] > 0 for q in c) >= .4 * len(c): continue                    # the opening above a stair is no trap
            m = c[len(c) // 2]; d = max(far[key(q)] for q in c) // 16; out.append(('edge', *s.rel(m), len(c), f'{d if d < 90 else "no end"} deep, floor {s.id(m)}'))
        return out

    # --- what holds what ---
    def held(s):
        from scipy import ndimage
        near, carry, out = s.near, s.carry, []; need = lambda *k: s.find(s.is_(lambda t: t['need'] in k)); wet = s.lut['fluid']; bad = []
        side = lambda i: np.any([carry[near(i, *d)] for d in D4], 0); i = need('below'); bad.append(i[~carry[near(i, 0, -1, 0)]]); i = need('water'); bad.append(i[~wet[near(i, 0, -1, 0)] & ~carry[near(i, 0, -1, 0)]]); i = need('above'); bad.append(i[~carry[near(i, 0, 1, 0)]])
        i = need('any'); bad.append(i[~(side(i) | carry[near(i, 0, 1, 0)] | carry[near(i, 0, -1, 0)])])
        chain = s.is_(lambda t: t['kind'] == 'chain' and t['need'] == 'pole'); hung = chain | s.is_(lambda t: t['need'] == 'above'); real = carry & ~hung
        i = s.find(chain); i = i[~hung[near(i, 0, 1, 0)]]; bad.append(i[~real[near(i, 0, 1, 0)] & ~real[near(i, 0, -1, 0)] & ~side(i)])             # the upper end of a chain
        for f, d in STEP.items():
            i = s.find(s.is_(lambda t: t['need'] == 'back' and t['dir'] == d)); no = ~carry[near(i, *(-v for v in d))]; i = i[no]; net = s.is_(lambda t: t['kind'] == 'ladder')[s.A[i]]; k = i.copy()
            for _ in range(60): up = net & (s.near(k, 0, 1, 0) == s.A[i]); k = np.where(up, k + s.off(0, 1, 0), k)
            bad.append(i[~(net & (carry[near(k, 0, 1, 0)] | carry[near(k, *(-v for v in d))]))])                                    # a net of our own may hang from its upper end
        bad = np.unique(np.concatenate(bad)); s.add(out, 'hangs', s.at(bad), 3.5)     # a rope of many chains counts once
        i = s.find(s.is_(lambda t: t.get('falls'))); u = near(i, 0, -1, 0); s.add(out, 'falls', s.at(i[s.is_(lambda t: t['air'] or t['fluid'] or t['kind'] in ('none', 'plant'))[u]]), 4)
        # a table: a thin top right above a floor, and nothing beside it that reaches down
        slab = s.is_(lambda t: t['kind'] == 'slab' and t['low'] == 8); i = s.find(slab); table = i[~s.pas[near(i, 0, -1, 0)] & (s.top[near(i, 0, -1, 0)] >= 14) & s.pas[near(i, 0, 1, 0)] | s.is_(lambda t: t['thin'])[near(i, 0, 1, 0)] & (s.top[near(i, 0, -1, 0)] >= 14)]
        leg = s.is_(lambda t: t['top'] >= 14 and t['low'] == 0 and t['kind'] not in ('leaves', 'trapdoor', 'none') and not (t['kind'] == 'stairs' and not t.get('up'))); is_table = np.zeros(s.N, bool); is_table[table] = True
        for c in groups(s.at(table), 1.1):
            j = np.ravel_multi_index(tuple(c.T), s.a.shape)
            if not any((leg[near(j, *d)] | slab[near(j, *d)] & ~is_table[j + s.off(*d)]).any() for d in D4): out.append(('table', *s.rel(c[0]), len(c), s.id(c[0])))
        # groups that touch nothing, not even with an edge
        lab, n = ndimage.label(carry[s.a], np.ones((3, 3, 3)))
        if n > 1:
            size = np.bincount(lab.ravel()); loose = size <= 80; loose[0] = False
            if s.land or s.alone: loose[lab[0, 0, 0]] = False
            for ax, p in s.h.get('cut', ()):                                           # it goes on in the part that was cut away
                if 0 <= p - s.lo[ax] < lab.shape[ax]: loose[np.unique(lab.take(p - s.lo[ax], ax))] = False
            loose[np.unique(lab.ravel()[bad])] = False; loose[size.argmax()] &= size.argmax() != 0 and False; k = np.flatnonzero(loose[lab.ravel()])
            if len(k): s.add(out, 'loose', s.at(k), 4)                              # a flock counts once
        return out

    # --- doors and paths ---
    def doors(s):
        out = []; a = s.a
        for x, y, z in s.at(s.find(s.is_(lambda t: t['kind'] == 'door' and t['s'].get('half') != 'upper'))):
            d = STEP.get(s.t[a[x, y, z]]['s'].get('facing', 'north')); say = []
            for q in (1, -1):
                u, w = x + d[0] * q, z + d[2] * q; free = lambda k: s.pas[a[u, k, w]]
                if s.alone and a[u, y, w] == s.E or s.land and a[u, y, w] == 0 and y <= s.base[1] + 2: continue
                if not free(y + 1) or not free(y) and not (free(y + 2) or s.top[a[u, y, w]] <= 9): say.append(f'{s.id((u, y + (not free(y + 1)), w))} behind it'); continue
                k = y - 1
                while k > 0 and free(k) and not s.t[a[u, k, w]]['climb'] and not s.t[a[u, k, w]]['fluid']: k -= 1
                if y - 1 - k >= 3: say.append(f'{y - 1 - k} deep behind it')
            if say: out.append(('door', *s.rel((x, y, z)), 1, ' and '.join(say)))
        return out

    def paths(s):
        """A path three to six wide that runs at least six straight and head on into a wall."""
        way = np.zeros(s.N, bool); i = s.i[s.seen]; i = i[s.lut['path'][s.A[i]] & ~s.lut['fluid'][s.near(i, 0, 1, 0)]]; way[i] = True; wall = ~s.pas & ~s.is_(lambda t: t['kind'] == 'leaves'); out = []; W = lambda k, dx, dz: np.any([way[np.clip(k + s.off(dx, q, dz), 0, s.N - 1)] for q in (-1, 0, 1)], 0)
        for dx, _, dz in D4:
            m = i[~W(i, dx, dz) & np.all([wall[s.near(i, dx, k, dz)] for k in (1, 2, 3)], 0)]
            for k in range(1, 6): p = s.at(m); ok = (p[:, 0] - dx * k >= 0) & (p[:, 0] - dx * k < s.a.shape[0]) & (p[:, 2] - dz * k >= 0) & (p[:, 2] - dz * k < s.a.shape[2]); m = m[ok & W(m, -dx * k, -dz * k)]
            for c in groups(s.at(m), 1.1):
                ax = 0 if dz else 2; c = c[np.argsort(c[:, ax])]
                if not 3 <= len(c) <= 6: continue
                ends = [np.ravel_multi_index(tuple(q + (e if k == ax else 0) for k, q in enumerate(p)), s.a.shape) for p, e in ((c[0], -1), (c[-1], 1))]
                if any(W(np.array([e]), 0, 0)[0] for e in ends): continue                                               # it goes on to the side
                q = c[len(c) // 2]
                if not s.pas[s.a[q[0], q[1] + 1:, q[2]]].all(): continue                                                  # a floor inside a house
                if any(all(abs(v - l + 1 - w) <= 5 for v, l, w in zip(m_['p'], s.lo, q)) for m_ in s.h.get('marks', [])): continue   # it leads to somebody or something
                out.append(('path', *s.rel(q), len(c), s.id((q[0] + dx, q[1] + 1, q[2] + dz)) + ' ahead'))
        return out

    def all(s, edges=True):
        o = s.held() + s.doors()
        if edges: s.walk(); o += s.paths() + s.edges()
        return o


# --- which buildings, and how they stand ------------------------------------------------------------------------------
def jobs(only=()):
    """build -> (does it stand on land, None when nobody knows where it stands; safe; laid over this build; another state of this build)."""
    out = {}
    for ns, d in worlds()[0].items():
        B = {b['id']: b for b in d.get('builds', [])}; sites = {s['id']: s for s in d.get('sites', [])}; arrival = (d.get('world') or {}).get('arrival')
        if arrival in B: out[arrival] = (True, True, None, None)
        for s in d.get('sites', []) + d.get('repeats', []):
            for b in (s['build'], s.get('mirror')):
                if b: out[b] = (s.get('y') == 'surface' or bool(s.get('pad')), out.get(b, (0, False))[1] or bool(s.get('safe')) or b == arrival, None, None)
        for c in d.get('changes', []):
            for o in c['ops']:
                if o['op'] != 'put' or o['build'] not in B: continue
                on = sites.get(o['site'], {}).get('build') or (arrival if o['site'] in ('arrival', arrival, ns) else None)
                if on and o['build'] not in out: same = B[on]['size'] == B[o['build']]['size']; out[o['build']] = (*out[on][:2], *((None, on) if same else (on, None)))
        for b in B: out.setdefault(b, (None, False, None, None))
    return {b: j for b, j in out.items() if not only or b in only or b.split(':')[0] in only}


@functools.cache
def meant(ns):
    out = []
    for f in sorted((ROOT / 'content').glob(f'{ns}*_builds.py')):
        for n in ast.parse(f.read_text()).body:
            if isinstance(n, ast.Assign) and getattr(n.targets[0], 'id', '') == 'MEANT': out += ast.literal_eval(n.value)
    return out


def spared(b, x):
    """x: (kind, x, y, z, how many, what)."""
    for who, box, kinds, _ in meant(b.split(':')[0]):
        if who in ('*', b.split(':')[1]) and any(k.partition(':')[0] == x[0] and k.partition(':')[2] in x[5] for k in kinds.split()) and (box is None or all(box[k] <= x[1 + k] <= box[3 + k] for k in range(3))): return True


def path_of(b): ns, _, n = b.partition(':'); return GEN / f'builds/{ns}/{n}.wkb'


def laid(over, on):
    """A small building put over a large one: the part of the large one around it in its full height, with and without."""
    a, h = read(path_of(over)); A, H = read(path_of(on)); off = [q - p for p, q in zip(h['base'], H['base'])]; lo = [max(0, o - 4) for o in off]; hi = [min(n, o + s + 4) for n, o, s in zip(A.shape, off, a.shape)]
    lo[1], hi[1] = (0, A.shape[1]) if hi[1] > lo[1] else (0, 0)
    if any(q <= p for p, q in zip(lo, hi)): return None
    cut = [(k, 0) for k in (0, 2) if lo[k] > 0] + [(k, hi[k] - lo[k] - 1) for k in (0, 2) if hi[k] < A.shape[k]]
    was = A[tuple(slice(p, q) for p, q in zip(lo, hi))].copy(); now = was.astype(np.int64); shift = len(H['palette']); s = [slice(max(0, o - l), max(0, o - l) + min(n, o + k) - max(0, o)) for o, l, n, k in zip(off, lo, A.shape, a.shape)]; t = [slice(max(0, -o), max(0, -o) + min(n, o + k) - max(0, o)) for o, n, k in zip(off, A.shape, a.shape)]
    part = a[tuple(t)].astype(np.int64); now[tuple(s)] = np.where(part > 0, part + shift, now[tuple(s)]); base = [q - l for q, l in zip(H['base'], lo)]
    return was, now, dict(size=now.shape, base=base, palette=H['palette'] + h['palette'], marks=[], cut=cut)


def added(b, on, land):
    """What hangs or leads nowhere only since b was put over the other building."""
    got = laid(b, on)
    if not got: return []
    was, now, h = got
    def inner(a): q = Look(a, h, land=land); return {tuple(x) for x in q.held() + q.doors() if all(2 <= x[1 + k] + h['base'][k] < now.shape[k] - 2 or now.shape[k] < 8 for k in range(3))}
    return sorted(inner(now) - inner(was))


def one(job):
    """Everything found in one building, from the cache when neither it nor this file changed."""
    b, (land, safe, on, like) = job; key = hashlib.sha1(b''.join(p.read_bytes() for p in [Path(__file__), path_of(b)] + [path_of(q) for q in (on, like) if q]) + repr((land, on, sorted((i, json.dumps(v.get('model')), v['shape'], v.get('solid')) for i, v in worlds()[1].items()))).encode()).hexdigest()[:24]; f = CACHE / f'{b.replace(":", ".")}.{key}.json'
    if f.exists(): return b, json.loads(f.read_text())
    try:
        if on:
            found = added(b, on, bool(land))
        else:
            a, h = read(path_of(b)); h['marks'] = h['marks'] + (read(path_of(like))[1]['marks'] if like else []); found = Look(a, h, land=bool(land), alone=land is None).all(edges=land is not None)
    except Exception as e: import traceback; raise RuntimeError(f'{b}: {traceback.format_exc()[-900:]}') from e
    out = [list(x) for x in found]
    CACHE.mkdir(parents=True, exist_ok=True); tmp = f.with_suffix(f'.{os.getpid()}'); tmp.write_text(json.dumps(out)); tmp.replace(f)
    for old in CACHE.glob(f'{b.replace(":", ".")}.*.json'):
        if old != f and time.time() - old.stat().st_mtime > 86400: old.unlink(missing_ok=True)
    return b, out


def find(only=()):
    todo = jobs(only); vol = lambda b: path_of(b).stat().st_size
    with ProcessPoolExecutor(3) as pool: got = dict(pool.map(one, sorted(todo.items(), key=lambda j: -vol(j[0])), chunksize=1))
    return {b: [tuple(x) for x in got[b] if not spared(b, x)] for b in todo}, todo


def counted(b, found, todo): return [x for x in found if x[0] != 'edge' or todo[b][1]]


def main(a):
    if a == ['selftest']: return selftest()
    draw, every, test = ('--draw' in a, '--all' in a, '--test' in a); only = tuple(x for x in a if not x.startswith('--')); t = time.time(); os.nice(5)
    unknown = [x for x in only if not any(b == x or b.startswith(x + ':') for b in jobs())]
    if unknown: sys.exit(f'{unknown[0]!r}: no such world or building. {__doc__}')
    got, todo = find(only); per = defaultdict(Counter); over = []
    for b, found in got.items():
        c = counted(b, found, todo); ns = b.split(':')[0]; per[ns]['more'] += len(found) - len(c); per[ns].update(x[0] for x in c); per[ns]['all'] += len(c)
        if ns in STRICT and len(c) > LIMITS.get(b, 0): over.append(f'{b}: {len(c)}, allowed {LIMITS.get(b, 0)}')
        if test or '--limits' in a: continue
        show = found if every else c
        if show: print(f'{b}  {len(c)}' + (f'  (laid over {todo[b][2]})' if todo[b][2] else ''))
        for x in show: print(f'    {x[0]:6}{x[1]:5}{x[2]:5}{x[3]:5}  {f"x{x[4]}":6}{SAY[x[0]]}: {x[5]}' + ('' if x in c else '  (not marked safe)'))
    if '--limits' in a:
        FILE.write_text(json.dumps({**{b: n for b, n in LIMITS.items() if b not in got}, **{b: n for b in got if b.split(':')[0] in STRICT and (n := len(counted(b, got[b], todo)))}}, indent=0, sort_keys=True)); return print('written', FILE)
    if test: print('HOLES ' + ', '.join(f'{ns} {c["all"]}' for ns, c in per.items() if c['all']))
    else:
        for ns, c in per.items(): print(f'HOLES {ns}: {c["all"]}' + (' (' + ', '.join(f'{c[k]} {k}' for k in KINDS if c[k]) + ')' if c['all'] else '') + (f', and {c["more"]} edges in places not marked safe, see --all' if c['more'] and not every else ''))
        print(f'{len(got)} buildings, {time.time() - t:.0f} s')
    if draw: picture(got, todo, only)
    if test and over: sys.exit('HOLES FAILED, look with python3 tools/holes.py <building> --draw\n' + '\n'.join(over[:20]))


def picture(got, todo, only, n=32):
    """The worst spots of each building, seen from where one would stand to look at them."""
    import eye
    spots = [(b, x) for b, f in got.items() for x in counted(b, f, todo) if not todo[b][2]]; step = max(1, len(spots) / n); pick = [spots[int(i * step)] for i in range(min(n, len(spots)))]; ims = []; last = (None, None)
    for b, x in pick:
        if last[0] != b: last = (b, eye.Scene(path_of(b)))
        ims.append((f'{b.split(":")[1]} {x[0]} {x[1]},{x[2]},{x[3]}', last[1].spot(*x[1:4])))
    out = ROOT / 'build/look' / f'holes_{"_".join(only).replace(":", ".") or "all"}.png'; out.parent.mkdir(parents=True, exist_ok=True); eye.paste(ims, out)


def selftest():
    """One fault of each kind and its harmless twin."""
    import grid
    def run(f, size=(15, 14, 15), land=True):
        g = grid.Grid(size, (7, 2, 7)); g.box(0, 0, 0, 14, 2, 14, 'stone'); g.box(0, 3, 0, 14, 13, 14, 'air'); f(g); g.mark('spawn', 1, 3, 1); names = ['minecraft:' + n if ':' not in n else n for n in g.names]
        h = dict(size=g.size, base=g.base, palette=names, marks=[{'k': m['k'], 'p': m['p']} for m in g.marks]); return Counter(x[0] for x in Look(g.a, h, land=land, own={}).all())
    def pit(g): g.box(6, 0, 6, 9, 2, 9, 'air')
    def deck(rail):
        def f(g):
            for k in range(5): g.box(3 + k, 3, 1, 3 + k, 3 + k, 3, 'stone')
            g.box(8, 7, 1, 13, 7, 8, 'oak_planks')
            if rail: [g.box(8, 8, z, 13, 8, z, 'oak_fence') for z in (1, 8)]; [g.box(x, 8, z0, x, 8, 8, 'oak_fence') for x, z0 in ((8, 4), (13, 1))]
        return f
    def many(*cells): return lambda g: [g.set(*c) for c in cells]
    cases = [('nothing', lambda g: None, lambda g: None), ('edge', deck(False), deck(True)), ('table', many((7, 3, 7, 'oak_slab[type=top]')), many((7, 3, 7, 'oak_slab[type=top]'), (8, 3, 7, 'oak_stairs[facing=west,half=top]'))),
             ('falls', many((7, 5, 6, 'stone'), (7, 4, 6, 'stone'), (7, 3, 6, 'stone'), (7, 5, 7, 'sand')), many((7, 3, 7, 'sand'), (7, 4, 7, 'sand'))),
             ('hangs', many((7, 5, 7, 'lantern[hanging=true]')), many((7, 5, 7, 'lantern[hanging=true]'), (7, 6, 7, 'chain[axis=y]'), (7, 7, 7, 'stone'), (7, 7, 6, 'stone'), *((7, y, 5, 'stone') for y in range(3, 8)))),
             ('hangs', many((7, 4, 7, 'ladder[facing=south]')), many((7, 4, 7, 'ladder[facing=south]'), (7, 4, 6, 'stone'), (7, 3, 6, 'stone'))), ('hangs', many((7, 4, 7, 'poppy')), many((7, 3, 7, 'poppy'))), ('loose', many((7, 8, 7, 'stone')), many(*((7, y, 7, 'stone') for y in range(3, 9)))),
             ('hangs', many((7, 6, 7, 'chain[axis=y]'), (7, 5, 7, 'lantern[hanging=true]')), many((7, 3, 7, 'azalea'), (7, 4, 7, 'azalea'))),
             ('door', lambda g: (g.box(0, 3, 9, 14, 6, 10, 'stone'), g.set(7, 3, 9, 'oak_door[half=lower,facing=south]'), g.set(7, 4, 9, 'oak_door[half=upper,facing=south]')), lambda g: (g.box(0, 3, 9, 14, 6, 9, 'stone'), g.set(7, 3, 9, 'oak_door[half=lower,facing=south]'), g.set(7, 4, 9, 'oak_door[half=upper,facing=south]'))),
             ('path', lambda g: (g.box(6, 2, 0, 8, 2, 9, 'gravel'), g.box(0, 3, 10, 14, 7, 11, 'stone')), lambda g: (g.box(6, 2, 0, 8, 2, 9, 'gravel'), g.box(0, 3, 10, 14, 7, 11, 'stone'), g.box(6, 3, 10, 8, 5, 11, 'air')))]
    for kind, bad, good in cases:
        b, g = run(bad), run(good); assert not g, (kind, 'harmless twin', g)
        if kind != 'nothing': assert b[kind] == 1 and sum(b.values()) == 1, (kind, b)
    assert not run(lambda g: (deck(False)(g), g.box(0, 2, 0, 14, 2, 14, 'water'), g.box(0, 2, 0, 2, 2, 4, 'stone')))['edge'], 'water breaks a fall'
    def low(tall):                                                              # a rail that stands one lower than the floor
        def f(g): deck(False)(g); [g.box(x0, 6, z0, x1, 6 + tall, z1, 'oak_fence') for x0, z0, x1, z1 in ((8, 9, 14, 9), (14, 0, 14, 9), (8, 0, 14, 0), (7, 4, 7, 9))]; g.box(7, 7, 4, 7, 7 + tall, 9, 'oak_fence')
        return f
    assert run(low(1))['edge'] and not run(low(2))['edge'], ('a rail one steps over', run(low(1)), run(low(2)))
    planks = lambda g: g.box(0, 2, 0, 14, 2, 14, 'oak_planks'); assert run(planks, land=False)['edge'] == 1 and not run(planks)['edge'], 'a floor that ends with the plan, over nothing'
    def over(base, at, what):                                                      # one block laid over a post with its foot far below, or over a beam held far away
        global read, path_of
        g = grid.Grid((15, 30, 15), (7, 2, 7)); g.box(0, 0, 0, 14, 2, 14, 'stone'); g.box(0, 3, 0, 14, 29, 14, 'air'); base(g); o = grid.Grid((1, 1, 1), tuple(q - p for p, q in zip(at, (7, 2, 7)))); o.set(0, 0, 0, what); keep = read, path_of
        read = {k: (v.a, dict(size=v.size, base=v.base, palette=['minecraft:' + n for n in v.names], marks=[])) for k, v in (('over', o), ('on', g))}.get; path_of = str
        try: return [x[0] for x in added('over', 'on', True)]
        finally: read, path_of = keep
    post = lambda g: (g.box(7, 3, 7, 7, 20, 7, 'oak_log'), g.box(10, 3, 6, 11, 24, 8, 'oak_log')); beam = lambda g: (g.box(0, 3, 7, 0, 15, 7, 'oak_log'), g.box(1, 15, 7, 12, 15, 7, 'oak_log'))
    assert over(post, (8, 20, 7), 'oak_planks') == [] and over(post, (7, 10, 7), 'air') == ['loose'], ('an arm on a post, a post cut through', over(post, (8, 20, 7), 'oak_planks'), over(post, (7, 10, 7), 'air'))
    assert over(beam, (9, 16, 7), 'oak_planks') == [] and over(beam, (9, 15, 7), 'air') == ['loose'], ('a block on a beam, a beam cut through', over(beam, (9, 16, 7), 'oak_planks'), over(beam, (9, 15, 7), 'air'))
    print('selftest ok')


if __name__ == '__main__': main(sys.argv[1:])
