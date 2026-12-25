"""Buildings of the Overworld: the town, the Giant's Rest, the Old Farm and the small places. Houses are drawn in a local frame: x to the right seen from the street, z away from it, y=0 the floor."""
import math, random, re
import numpy as np
from wk import *
from grid import solid
from wk import cur

WAY = ['north', 'east', 'south', 'west']


VEC = [(0, -1), (1, 0), (0, 1), (-1, 0)]


COB = mix(('road_cobble', 9), ('cobblestone', 2), ('andesite', 1), ('mossy_cobblestone', 1))


RUBBLE = mix(('stone_bricks', 5), ('road_cobble', 5), ('cracked_stone_bricks', 1), ('mossy_stone_bricks', 2), ('andesite', 1))


PAVE = mix(('road_cobble', 12), ('andesite', 2), ('gravel', 1), ('stone', 1))


LANE = mix(('dirt_path', 6), ('coarse_dirt', 3), ('gravel', 2))


LAWN = mix(('grass_block', 20), ('moss_block', 1), ('coarse_dirt', 1))


FLOWERS = ['poppy', 'dandelion', 'cornflower', 'oxeye_daisy', 'azure_bluet', 'red_tulip', 'orange_tulip', 'allium', 'regions_unexplored:purple_lupine', 'regions_unexplored:pink_lupine', 'regions_unexplored:daisy', 'regions_unexplored:felicia_daisy', 'regions_unexplored:salmon_poppy_bush', 'regions_unexplored:orange_coneflower', 'short_grass', 'short_grass']


class F:
    """Local frame. In block states @in @out @left @right are directions, @w and @d axes."""
    def __init__(s, g, x, y, z, front='south'):
        i = WAY.index(front); s.g, s.o, s.front = g, (x, y, z), front
        s.r, s.i = VEC[(i + 3) % 4], VEC[(i + 2) % 4]; s.memo = {}
        s.names = {'out': WAY[i], 'in': WAY[(i + 2) % 4], 'right': WAY[(i + 3) % 4], 'left': WAY[(i + 1) % 4], 'w': 'xz'[i % 2], 'd': 'zx'[i % 2]}
    def at(s, x, y, z): return s.o[0] + x * s.r[0] + z * s.i[0], s.o[1] + y, s.o[2] + x * s.r[1] + z * s.i[1]
    def fit(s, m):
        if not isinstance(m, str) or '@' not in m: return m
        if m not in s.memo: s.memo[m] = re.sub(r'@(\w+)', lambda k: s.names[k[1]], m)
        return s.memo[m]
    def put(s, x, y, z, m): s.g.set(*s.at(x, y, z), s.fit(m))
    def box(s, x0, y0, z0, x1, y1, z1, m):
        (a, b, c), (d, e, h) = s.at(x0, y0, z0), s.at(x1, y1, z1); s.g.box(min(a, d), min(b, e), min(c, h), max(a, d), max(b, e), max(c, h), s.fit(m))
    def mark(s, name, x, y, z): s.g.mark(name, *s.at(x, y, z))
    def sub(s, x, y, z): return F(s.g, *s.at(x, y, z), s.front)


SLAB = 'spruce_slab[type=top]'


TABLE = 'table'


THINGS = {k: [(1, v)] for k, v in {
    'chest': 'chest[facing=%]', 'furnace': 'furnace[facing=%]', 'smoker': 'smoker[facing=%]', 'blast': 'blast_furnace[facing=%]', 'loom': 'loom[facing=%]', 'bench': 'crafting_table', 'wash': 'water_cauldron[level=3]',
    'lectern': 'lectern[facing=%]', 'chair': 'spruce_stairs[facing=^]', 'grind': 'grindstone[face=floor,facing=%]', 'anvil': 'anvil[facing=%]', 'maps': 'cartography_table', 'fletch': 'fletching_table', 'cutter': 'stonecutter[facing=%]',
    'compost': 'composter', 'hay': 'hay_block', 'jukebox': 'jukebox', 'note': 'note_block', 'pot': 'decorated_pot[facing=%]', 'barrel': 'barrel[facing=up]', 'books': 'bookshelf', 'pumpkin': 'pumpkin', 'bees': 'beehive[facing=%]', 'melon': 'melon'}.items()} | {
    'shelf': [(1, 'bookshelf'), (2, 'bookshelf')], 'barrels': [(1, 'barrel[facing=%]'), (2, 'barrel[facing=%]')], 'plant': [(1, TABLE), (2, 'regions_unexplored:potted_maple_sapling')], 'poppy': [(1, TABLE), (2, 'potted_poppy')], 'tulip': [(1, TABLE), (2, 'regions_unexplored:potted_pink_lupine')],
    'candles': [(1, TABLE), (2, 'candle[candles=3,lit=true]')], 'cake': [(1, TABLE), (2, 'cake')], 'brew': [(1, TABLE), (2, 'brewing_stand')], 'wool': [(1, 'white_wool'), (2, 'orange_wool')], 'yarn': [(1, 'light_blue_wool'), (2, 'white_carpet')],
    'cabinet': [(1, 'barrel[facing=%]'), (2, 'spruce_slab[type=bottom]')], 'clay': [(1, TABLE), (2, 'flower_pot')], 'wood': [(1, 'spruce_log[axis=@w]'), (2, 'spruce_log[axis=@w]')], 'eggs': [(1, 'hay_block'), (2, 'turtle_egg[eggs=3]')]}


BEDS = ['red', 'blue', 'green', 'yellow', 'white', 'brown', 'light_blue']


def furnish(f, x0, x1, z0, z1, y, things, keep=(), table=True, rug=None, bed='red', lamp=3):
    """Things stand with their backs to the walls, never in front of a door or a stair."""
    wall = [(x, z1, 'out') for x in range(x0, x1 + 1)] + [(x1, z, 'left') for z in range(z1 - 1, z0, -1)] + [(x, z0, 'in') for x in range(x1, x0 - 1, -1)] + [(x0, z, 'right') for z in range(z0 + 1, z1)]
    step = {'out': (0, -1), 'in': (0, 1), 'left': (-1, 0), 'right': (1, 0)}; other = {'out': 'in', 'in': 'out', 'left': 'right', 'right': 'left'}
    used = set(keep); free = [c for c in wall if c[:2] not in used]; n = len(things)
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    if rug and x1 - x0 > 2 and z1 - z0 > 2:
        for x in range(cx - 1, cx + 2):
            for z in range(cz - 1, cz + 2):
                if (x, z) not in used: f.put(x, y + 1, z, rug)
    for i, t in enumerate(things):
        for x, z, away in free[int(i * len(free) / n):] + free:
            if (x, z) in used: continue
            if t == 'bed':
                a, b = x + step[away][0], z + step[away][1]
                if (a, b) in used or not (x0 <= a <= x1 and z0 <= b <= z1): continue
                f.put(x, y + 1, z, f'{bed}_bed[facing=@{other[away]},part=head]'); f.put(a, y + 1, b, f'{bed}_bed[facing=@{other[away]},part=foot]'); used |= {(x, z), (a, b)}
            else:
                for dy, m in THINGS[t]: f.put(x, y + dy, z, m.replace('%', '@' + away).replace('^', '@' + other[away]))
                used.add((x, z))
            break
    if table and x1 - x0 >= 4 and z1 - z0 >= 4 and not {(cx, cz), (cx - 1, cz), (cx + 1, cz)} & used:
        f.put(cx, y + 1, cz, TABLE); f.put(cx, y + 2, cz, 'candle[candles=2,lit=true]'); f.put(cx - 1, y + 1, cz, 'spruce_stairs[facing=@left]'); f.put(cx + 1, y + 1, cz, 'spruce_stairs[facing=@right]')
    if lamp: f.put(cx, y + lamp, cz, 'lantern[hanging=true]')
    return used


def shell(f, w, d, n, base, wall, H=4, jetty=0, frame='oak_frame', floor='spruce_planks', first=None, deep=5):
    """Storeys with timber corners and beams. first: height of the ground floor."""
    f.box(0, -deep, 0, w - 1, -1, d - 1, COB); f.box(0, 0, 0, w - 1, 0, d - 1, floor); y = 0
    for k in range(n):
        h = first or H if k == 0 else H; z0 = -jetty if k else 0; up = -jetty if k < n - 1 else z0
        f.box(0, y + 1, z0, w - 1, y + h - 1, d - 1, wall if k else base); f.box(1, y + 1, z0 + 1, w - 2, y + h - 1, d - 2, 'air')
        for x in (0, w - 1):
            for z in (z0, d - 1): f.box(x, y + 1, z, x, y + h - 1, z, frame + '[axis=y]')
        f.box(0, y + h, up, w - 1, y + h, d - 1, floor if k < n - 1 else 'air')
        for z in (up, d - 1): f.box(0, y + h, z, w - 1, y + h, z, frame + '[axis=@w]')
        for x in (0, w - 1): f.box(x, y + h, up + 1, x, y + h, d - 2, frame + '[axis=@d]')
        if jetty and k == 0 and n > 1:
            for x in (0, w - 1): f.put(x, h - 1, -1, 'spruce_stairs[facing=@in,half=top]')
        y += h
    return y


def door(f, x, y, z, kind='spruce', to='in', hinge='left'):
    f.put(x, y + 1, z, f'{kind}_door[facing=@{to},half=lower,hinge={hinge}]'); f.put(x, y + 2, z, f'{kind}_door[facing=@{to},half=upper,hinge={hinge}]')


def window(f, side, p, y, w, d, z0=0, wide=2, tall=2, shutter=None, box=True, frame='oak_frame'):
    """side: front back left right. p: first cell along the wall."""
    ax = side in ('front', 'back'); at = (lambda i: (i, z0 if side == 'front' else d - 1)) if ax else (lambda i: (0 if side == 'left' else w - 1, i))
    out = {'front': (0, -1, 'out'), 'back': (0, 1, 'in'), 'left': (-1, 0, 'left'), 'right': (1, 0, 'right')}[side]
    pane = 'leaded_glass' if ax else 'leaded_glass'
    for i in range(p, p + wide):
        x, z = at(i)
        for j in range(tall): f.put(x, y + 2 + j, z, pane)
        if box: f.put(x + out[0], y + 1, z + out[1], 'window_box')
    if shutter:
        for i in (p - 1, p + wide):
            x, z = at(i)
            for j in range(tall): f.put(x + out[0], y + 2 + j, z + out[1], f'{shutter}_trapdoor[facing=@{out[2]},open=true]')


def bays(n, wide=2, every=4):
    """Evenly spread first cells of windows along a wall of n cells."""
    m = max(1, (n - 1) // every); return [int(1 + (i + .5) * (n - 2) / m - wide / 2 + .5) for i in range(m)]


def gable(f, x0, x1, z0, z1, y, ridge, roof, wall, frame='oak_frame', over=1, steep=False, ends=True):
    """Roof over the walls x0..x1, z0..z1 whose top beam is at y. ridge 'w' runs along the street, 'd' away from it."""
    a0, a1, b0, b1 = (z0, z1, x0, x1) if ridge == 'w' else (x0, x1, z0, z1); up, down = ('in', 'out') if ridge == 'w' else ('right', 'left')
    c = (lambda a, b, yy, m: f.put(b, yy, a, m)) if ridge == 'w' else (lambda a, b, yy, m: f.put(a, yy, b, m))
    lo, hi = a0 - over, a1 + over; k = 2 if steep else 1; top = y
    for a in range(lo, hi + 1):
        t = min(a - lo, hi - a); yy = y + t * k - (k - 1); mid = 2 * a == lo + hi; top = max(top, yy)
        for b in range(b0 - over, b1 + over + 1):
            if mid: c(a, b, yy, roof + '_slab[type=bottom]' if not steep else roof)
            else:
                if steep: c(a, b, yy, roof)
                c(a, b, yy + k - 1, f'{roof}_stairs[facing=@{up if a - lo < hi - a else down}]')
        if a0 <= a <= a1:
            for b in (b0, b1):
                if ends:
                    for j in range(y + 1, yy): c(a, b, j, frame + '[axis=y]' if mid or (a - a0) % 4 == 0 else wall)
            for b in range(b0 + 1, b1):
                for j in range(y + 1, yy): c(a, b, j, 'air')
    return top


def hip(f, x0, x1, z0, z1, y, roof, over=1, cap=99):
    """Four slopes. Returns the height of the top."""
    X0, X1, Z0, Z1 = x0 - over, x1 + over, z0 - over, z1 + over; top = y
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            l, r, o, i = x - X0, X1 - x, z - Z0, Z1 - z; t = min(l, r, o, i, cap); top = max(top, y + t)
            for j in range(y + 1, y + t): f.put(x, j, z, 'air')
            if t == cap: f.put(x, y + t - 1, z, roof); f.put(x, y + t, z, 'air'); continue
            s = [n for n, v in (('in', o), ('out', i), ('right', l), ('left', r)) if v == t]
            if len(s) > 2 or {'in', 'out'} <= set(s) or {'left', 'right'} <= set(s): m = roof + '_slab[type=bottom]'
            elif len(s) == 1: m = f'{roof}_stairs[facing=@{s[0]}]'
            else: m = f"{roof}_stairs[facing=@{s[0]},shape=outer_{'right' if (s[0] == 'in') == (s[1] == 'right') else 'left'}]"
            f.put(x, y + t, z, m)
    return top


def chimney(f, x, z, y0, y1, m='valley_brick', smoke=True):
    f.box(x, y0, z, x, y1, z, m)
    if smoke: f.put(x, y1 + 1, z, 'campfire[lit=true]')
    else: f.put(x, y1 + 1, z, m + '_slab[type=bottom]')


def flight(f, x, z, y, h, wood='spruce', way='in'):
    """A stair of h steps from floor y to floor y+h, one block wide, with headroom cut into the floor above."""
    s = 1 if way == 'in' else -1
    for i in range(h):
        f.put(x, y + 1 + i, z + s * i, f'{wood}_stairs[facing=@{way}]')
        if i < h - 1: f.put(x, y + h, z + s * i, 'air')
        if i > 0: f.put(x, y + i, z + s * i, f'{wood}_stairs[facing=@{"out" if way == "in" else "in"},half=top]')
    return {(x, z + s * i) for i in range(-1, h + 1)}


def dormer(f, x, y, z, roof, wall='limewash'):
    """A small window in the front slope. y, z: the cell of its sill."""
    f.box(x - 1, y, z, x + 1, y + 2, z + 2, wall); f.box(x, y, z + 1, x, y + 2, z + 3, 'air'); f.put(x, y, z, wall); f.put(x, y + 1, z, 'leaded_glass')
    for i in (-1, 1): f.box(x + i, y, z, x + i, y + 1, z, 'oak_frame[axis=y]')
    for j in range(-1, 4):
        f.put(x - 1, y + 2, z + j, roof + '_stairs[facing=@right]'); f.put(x + 1, y + 2, z + j, roof + '_stairs[facing=@left]'); f.put(x, y + 3, z + j, roof + '_slab[type=bottom]')


def ivy(f, w, y1, seed, z=-1):
    r = random.Random(seed)
    for x in range(w):
        for y in range(r.randint(1, 3), r.randint(2, y1 + 1)):
            if r.random() < .55: f.put(x, y, z, 'vine[@in=true]')


ROOMS = {  # role -> what stands on the ground floor, then the rug
    'baker': 'smoker smoker furnace bench barrels cake hay cake', 'cooper': 'barrels barrels wood bench barrels grind barrel', 'potter': 'pot clay furnace pot clay wash pot', 'weaver': 'loom yarn wool loom chest yarn loom', 'chandler': 'candles candles wash furnace candles chest bees',
    'binder': 'shelf books lectern shelf bench shelf lectern', 'herbs': 'brew plant wash plant shelf poppy tulip', 'cobbler': 'bench chair chest barrel loom chair', 'fiddler': 'jukebox note chair shelf chair plant', 'brewer': 'barrels wash brew barrels wash barrels',
    'tailor': 'loom wool chest yarn chair wool', 'widow': 'chair yarn chair furnace yarn chest chair', 'geese': 'eggs furnace bench hay wash chest', 'bees': 'bees candles furnace bench bees chest', 'post': 'chest barrels chest lectern shelf barrel chest', 'watch': 'furnace chest anvil barrel grind chair',
    'painter': 'plant pot bench chest tulip poppy wash', 'fish': 'barrels wash smoker barrel wash bench', 'joiner': 'cutter bench wood bench wood chest', 'plain': 'furnace bench chest wash shelf plant', 'poor': 'furnace barrel chair', 'rich': 'shelf tulip lectern jukebox candles shelf pot poppy', 'lodge': 'furnace smoker wash barrel bench chair chair'}


UPSTAIRS = ['bed chest shelf plant', 'bed bed chest candles', 'bed cabinet books poppy chair', 'bed chest lectern shelf tulip', 'bed bed bed chest']


LOFT = ['chest barrels hay books', 'bed barrel wood', 'shelf lectern chair chest', 'wool barrels bed']


def house(f, w, d, role='plain', n=2, base='road_cobble', wall='limewash', roof='slate_shingle', ridge='w', jetty=0, doors='spruce', shutter=None, dorm=0, awning=None, steep=False, balcony=False, green=False, frame='oak_frame', rug='red_carpet', bed='red', seed=0, chim=True, hipped=False, over=1):
    """A lived-in house of w by d. The door is at the front, a chimney stands against the back wall."""
    r = random.Random(f'{role}{w}{d}{seed}'); top = shell(f, w, d, n, base, wall, jetty=jetty if n > 1 else 0, frame=frame); dx = min(w - 3, max(2, w // 2 - (seed % 2))) if w > 6 else w // 2
    stair = 2 if d >= 8 else 1
    door(f, dx, 0, 0, doors); f.box(dx, 0, -1, dx, 0, -1, COB); f.box(dx, 1, -1, dx, 2, -1, 'air'); f.put(dx + 1 if dx + 1 < w - 1 else dx - 1, 3, -1, 'air')
    keep = {(dx, 1), (dx, 2), (dx - 1, 1)}; floors = []
    for k in range(n):
        y = 4 * k; z0 = -jetty if k and n > 1 else 0
        for p in bays(w, 2 if w > 7 else 1):
            wide = 2 if w > 7 else 1
            if k or not set(range(p - 1, p + wide + 1)) & {dx}: window(f, 'front', p, y, w, d, z0, wide, shutter=shutter, box=k > 0 or r.random() < .5)
        for side in ('left', 'right', 'back'):
            for p in bays(d if side != 'back' else w, 1, 5):
                if r.random() < .8 and not (side == 'back' and abs(p - w // 2) < 2) and not (side == 'right' and k < n - 1 and stair <= p <= stair + 4 and k % 2 == 0): window(f, side, p, y, w, d, 0, 1, box=False)
    for k in range(n):
        y = 4 * k; used = set(keep) if k == 0 else set(); z0 = 1 if k == 0 else 1 - jetty
        if k < n - 1:
            x = w - 2 if k % 2 == 0 else 1; run = {(x, z) for z in range(stair - 1, stair + 6)}; used |= run | {((x - 1) if x > 1 else 2, stair - 1), ((x - 1) if x > 1 else 2, stair)}
        if k: x = w - 2 if k % 2 else 1; used |= {(x, z) for z in range(stair - 1, stair + 6)}
        last = k == n - 1
        furnish(f, 1, w - 2, z0, d - 2, y, (ROOMS[role] if k == 0 else UPSTAIRS[(seed + k) % 5] if k == 1 else LOFT[seed % 4]).split(), used, table=k == 0, rug=rug if (seed + k) % 2 == 0 else None, bed=bed, lamp=3 if not last else 0)
        if last: f.box(1, y + 4, (z0 + d - 2) // 2, w - 2, y + 4, (z0 + d - 2) // 2, frame + '[axis=@w]'); f.put(w // 2, y + 3, (z0 + d - 2) // 2, 'lantern[hanging=true]')
        if n == 1: f.put(1, 1, d - 2, 'air'); furnish(f, 1, w - 2, max(1, d - 4), d - 2, 0, ['bed'], used, table=False, bed=bed, lamp=0)
    for k in range(n - 1): flight(f, w - 2 if k % 2 == 0 else 1, stair, 4 * k, 4)
    z0 = -jetty if n > 1 else 0
    peak = hip(f, 0, w - 1, z0, d - 1, top, roof) if hipped else gable(f, 0, w - 1, z0, d - 1, top, ridge, roof, wall, frame, over, steep)
    if chim: chimney(f, w // 2 + 1, d, -3, peak + 2)
    if dorm and ridge == 'w' and not hipped:
        for i in range(dorm): dormer(f, int((i + 1) * w / (dorm + 1)), top + 1, z0 + 1, roof, wall)
    if awning:
        for x in range(w):
            if x != dx or n > 1: f.put(x, 3, -1, f'{awning}_stairs[facing=@in]')
        f.put(1 if dx != 1 else w - 2, 1, -1, 'barrel[facing=up]'); f.put(w - 2, 1, -1, 'composter')
    if balcony and not jetty and n > 1:
        f.box(1, 4, -1, w - 2, 4, -1, SLAB); f.box(1, 5, -1, w - 2, 5, -1, 'spruce_fence'); door(f, dx, 4, 0, doors, 'out'); f.put(dx, 4, 0, frame + '[axis=@w]')
    if green: ivy(f, w, 4 * n - 1, seed, -1 - 0)
    return peak


class Plan:
    """Decides on paper where streets, houses and gardens go, before anything is drawn. World coordinates around 0,0."""
    def __init__(s, half, limit, seed=1):
        s.n = half; k = 2 * half + 1; s.street = np.zeros((k, k), bool); s.full = np.zeros((k, k), bool); s.rng = np.random.default_rng(seed); s.pads = []
        x, z = np.meshgrid(np.arange(-half, half + 1), np.arange(-half, half + 1), indexing='ij'); s.x, s.z = x, z; s.r = np.hypot(x, z); s.out = s.r > limit
    def way(s, pts, width):
        """A street through points, rounded a little."""
        p = np.array(pts, float); q = [p[0]]
        for a, b, c in zip(p[:-1], p[1:], np.vstack([p[2:], p[-1:]])):
            for t in np.linspace(0, 1, 24)[1:]: q.append(a * (1 - t) + b * t)
        q = np.array(q); q[2:-2] = (q[:-4] + q[1:-3] + q[2:-2] + q[3:-1] + q[4:]) / 5
        for x, z in q: s.street |= np.hypot(s.x - x, s.z - z) <= width / 2
        return [tuple(v) for v in q]
    def rect(s, x0, x1, z0, z1): return slice(x0 + s.n, x1 + s.n + 1), slice(z0 + s.n, z1 + s.n + 1)
    def reserve(s, x0, x1, z0, z1, level=None, m=1):
        s.full[s.rect(x0 - m, x1 + m, z0 - m, z1 + m)] = True
        if level is not None: s.pads.append((x0, x1, z0, z1, level))
    def _sum(s, a, x0, z0, w, d):
        """Sums of a over windows w by d that start at x0,z0 from every cell."""
        c = np.zeros((a.shape[0] + 1, a.shape[1] + 1), int); c[1:, 1:] = a.cumsum(0).cumsum(1); k = a.shape[0]; i = np.arange(k)
        lo, hi = np.clip(i + x0, 0, k), np.clip(i + x0 + w, 0, k); l2, h2 = np.clip(i + z0, 0, k), np.clip(i + z0 + d, 0, k)
        return c[np.ix_(hi, h2)] - c[np.ix_(lo, h2)] - c[np.ix_(hi, l2)] + c[np.ix_(lo, l2)]
    def place(s, w, d, near, fronts=WAY):
        """Best free plot close to a point with a street at most four steps from its door, and a paved way to it. Gives the front left corner."""
        best = None; bad = s.full | s.street | s.out; m = w // 2
        for front in fronts:
            W, D = (w, d) if front in ('north', 'south') else (d, w); l, r_, t, b = (front != 'west') * 1, (front != 'east') * 1, (front != 'north') * 1, (front != 'south') * 1
            yard = {'south': (0, D, W, 2), 'north': (0, -2, W, 2), 'east': (W, 0, 2, D), 'west': (-2, 0, 2, D)}[front]; way = {'south': (m, D, 1, 5), 'north': (m, -5, 1, 5), 'east': (W, m, 5, 1), 'west': (-5, m, 5, 1)}[front]
            ok = (s._sum(bad, -l, -t, W + l + r_, D + t + b) == 0) & (s._sum(s.full & ~s.street, *yard) == 0) & (s._sum(s.street, *way) > 0) & (s._sum(s.full & ~s.street, *way) == 0)
            score = np.where(ok, s._sum(s.street, *yard) / (2 * w) - .05 * np.hypot(s.x + W / 2 - near[0], s.z + D / 2 - near[1]) + s.rng.random(ok.shape) * .05, -99); i = np.unravel_index(score.argmax(), score.shape)
            if score[i] > -90 and (best is None or score[i] > best[0]): best = (score[i], int(s.x[i]), int(s.z[i]), W, D, front)
        if not best: return None
        _, x, z, W, D, front = best; s.full[s.rect(x - 1, x + W, z - 1, z + D)] = True; s.pads.append((x, x + W - 1, z, z + D - 1, None)); q = {'south': (x, z + D - 1), 'north': (x + W - 1, z), 'east': (x + W - 1, z + D - 1), 'west': (x, z)}[front]
        i = WAY.index(front); R, O = VEC[(i + 3) % 4], VEC[i]; at = lambda a, k: (q[0] + R[0] * a + O[0] * k + s.n, q[1] + R[1] * a + O[1] * k + s.n); lane = [k for k in range(1, 6) if s.street[at(m, k)]][0]
        for a in range(w): s.street[at(a, 1)] = True
        for k in range(1, lane + 1):
            for a in (m - 1, m, m + 1): s.street[at(a, k)] = True
        return q + (front, (x, z, W, D))
    def plot(s, w, d, near):
        """A free plot for a garden, no street needed."""
        ok = s._sum(s.full | s.street | s.out, -1, -1, w + 2, d + 2) == 0
        score = np.where(ok, -np.hypot(s.x - near[0], s.z - near[1]), -999); i = np.unravel_index(score.argmax(), score.shape)
        if score[i] < -30: return None
        x, z = int(s.x[i]), int(s.z[i]); s.full[s.rect(x, x + w - 1, z, z + d - 1)] = True; return x, z


def lamp_post(g, x, y, z, m='brass_lamp'):
    g.set(x, y + 1, z, 'road_cobble_wall'); g.set(x, y + 2, z, 'dark_oak_fence'); g.set(x, y + 3, z, 'dark_oak_fence'); g.set(x, y + 4, z, m)


def small_tree(g, x, y, z, h=5, leaf='oak', r=2.4, seed=0):
    n = random.Random(int(seed * 991 + x * 31 + z))
    for j in range(1, h + 1): g.set(x, y + j, z, f'{leaf}_log[axis=y]')
    k = int(r + 1)
    for i in range(-k, k + 1):
        for j in range(-k, k + 1):
            for l in range(-k, k + 1):
                if math.sqrt(i * i + 1.4 * j * j + l * l) < r + n.random() * .7 - .3 and (i or l or j > 0): g.set(x + i, y + h + j, z + l, f'{leaf}_leaves[persistent=true]')


def garden(g, x, y, z, w, d, kind, seed):
    """One plot behind the houses. y is its ground block."""
    r = random.Random(seed); cells = [(i, j) for i in range(w) for j in range(d)]; edge = lambda i, j: i in (0, w - 1) or j in (0, d - 1)
    for i, j in cells:
        g.set(x + i, y, z + j, 'grass_block')
        if edge(i, j) and kind not in ('wood', 'swing') and not (j == d - 1 and i == w // 2): g.set(x + i, y + 1, z + j, 'clipped_hedge' if seed % 3 else 'spruce_fence')
    inner = [(i, j) for i, j in cells if not edge(i, j)]
    if kind in ('veg', 'barley'):
        for i, j in inner:
            if i % 3 == 2 and kind == 'veg': g.set(x + i, y, z + j, 'dirt_path'); continue
            if (i, j) == (w // 2, d // 2): g.set(x + i, y, z + j, 'water'); continue
            g.set(x + i, y, z + j, 'farmland[moisture=7]'); g.set(x + i, y + 1, z + j, 'wheat[age=7]' if kind == 'barley' else r.choice(['carrots[age=7]', 'potatoes[age=7]', 'beetroots[age=3]', 'wheat[age=6]']) if i % 3 else 'carrots[age=5]')
    elif kind == 'flowers':
        for i, j in inner:
            if r.random() < .75: g.set(x + i, y + 1, z + j, r.choice(FLOWERS))
        g.set(x + w // 2, y + 1, z + d // 2, 'spruce_stairs[facing=north]')
    elif kind == 'orchard':
        small_tree(g, x + w // 2, y, z + d // 2, 4, r.choice(['oak', 'cherry', 'birch']), 2.2, seed); g.set(x + 1, y + 1, z + 1, 'hedge_plum_bush'); g.set(x + w - 2, y + 1, z + d - 2, 'barrel[facing=up]')
    elif kind == 'hens':
        g.set(x + 1, y + 1, z + 1, 'hay_block'); g.set(x + 2, y + 1, z + 1, 'spruce_slab[type=bottom]'); g.set(x + w - 2, y + 1, z + 1, 'composter')
        for i in range(1, 4): g.set(x + i, y + 2, z + 1, 'spruce_slab[type=bottom]')
        
    elif kind == 'laundry':
        for i in (1, w - 2): g.set(x + i, y + 1, z + d // 2, 'oak_fence'); g.set(x + i, y + 2, z + d // 2, 'oak_fence')
        for i in range(2, w - 2): g.set(x + i, y + 2, z + d // 2, r.choice(['white_wool', 'light_blue_wool', 'orange_wool', 'white_wool', 'air']))
    elif kind == 'bees':
        for i in range(1, w - 1, 2): g.set(x + i, y + 1, z + 1, 'bee_nest[facing=south]')
        for i, j in inner:
            if j > 1 and r.random() < .6: g.set(x + i, y + 1, z + j, r.choice(FLOWERS))
    elif kind == 'wood':
        for i in range(1, w - 1):
            for j in range(1, 3): g.set(x + i, y + j, z + 1, 'spruce_log[axis=z]')
        g.set(x + 2, y + 1, z + 3, 'oak_log[axis=y]'); g.set(x + 3, y + 1, z + 3, 'oak_slab[type=bottom]')
    elif kind == 'pond':
        for i, j in inner:
            g.set(x + i, y, z + j, 'water'); g.set(x + i, y - 1, z + j, 'clay')
            if r.random() < .25: g.set(x + i, y + 1, z + j, 'lily_pad')
        
    elif kind == 'swing':
        small_tree(g, x + 1, y, z + 2, 5, 'oak', 2.6, seed); g.box(x + 1, y + 5, z + 2, x + 4, y + 5, z + 2, 'oak_log[axis=x]'); g.set(x + 4, y + 4, z + 2, 'chain[axis=y]'); g.set(x + 4, y + 3, z + 2, 'chain[axis=y]'); g.set(x + 4, y + 2, z + 2, 'oak_slab[type=bottom]')


def stall(f, colour, goods, w=4):
    """Market stall: counter at z=1, awning above. goods: blocks on the counter."""
    for x in (0, w - 1):
        for z in (0, 2): f.box(x, 1, z, x, 3, z, 'stripped_oak_log[axis=y]')
    for x in range(-1, w + 1):
        f.put(x, 4, -1, f'{colour}_slab[type=bottom]'); f.put(x, 4, 0, colour); f.put(x, 4, 1, colour); f.put(x, 4, 2, colour); f.put(x, 4, 3, f'{colour}_slab[type=bottom]')
    for x in range(w): f.put(x, 1, 0, 'barrel[facing=@out]' if x % 2 else 'spruce_planks')
    for x, m in enumerate(goods[:w]): m and f.put(x, 2, 0, m)
    f.put(1, 1, 2, 'chest[facing=@out]'); f.put(w - 2, 3, 1, 'lantern[hanging=true]')


def narrow(f, w, d):
    """Three blocks wide, because of a bet."""
    top = shell(f, w, d, 4, 'valley_brick', 'limewash', H=4); door(f, 1, 0, 0, 'crimson'); f.put(1, 1, 1, 'air')
    for k in range(4):
        f.put(1, 4 * k + 2, 0 if k else d - 1, 'leaded_glass'); f.put(1, 4 * k + 3, 0 if k else d - 1, 'leaded_glass')
        f.put(1, 4 * k + 1, d - 2, ['furnace[facing=@out]', 'chest[facing=@out]', 'bookshelf', 'red_bed[facing=@in,part=head]'][k]); f.put(1, 4 * k + 3, 4, 'lantern[hanging=true]')
    f.put(1, 13, d - 3, 'red_bed[facing=@in,part=foot]')
    for y in range(1, 13): f.put(1, y, 2, 'ladder[facing=@right]')
    f.box(1, 1, 1, 1, 12, 1, 'air')
    for k in range(1, 4): f.put(1, 4 * k, 1, 'spruce_planks'); f.put(1, 4 * k + 1, 0, 'limewash')
    f.box(1, 16, 1, 1, 16, d - 2, 'spruce_planks'); f.put(1, 15, 4, 'lantern[hanging=true]')
    gable(f, 0, w - 1, 0, d - 1, top, 'd', 'slate_shingle', 'limewash', steep=True)


def crooked(f, w, d):
    """Every storey was built by a different brother."""
    s = [f, f.sub(1, 4, 0), f.sub(-1, 8, 1)]; walls = ['road_cobble', 'limewash', 'light_blue_terracotta']
    for k, q in enumerate(s): shell(q, w - 2, d - 2, 1, walls[k], walls[k], deep=5 if k == 0 else 0)
    for k, q in enumerate(s):
        for p in bays(w - 2, 2): k and window(q, 'front', p, 0, w - 2, d - 2, shutter='crimson' if k == 1 else 'warped')
        for side in ('left', 'right'): window(q, side, 3, 0, w - 2, d - 2, wide=1, box=False)
        furnish(q, 1, w - 4, 1, d - 4, 0, [ROOMS['plain'], 'bed chest shelf', 'bed bed barrels'][k].split(), {(2 - [0, 1, -1][k] + i, d - 4 - (k == 2) - j) for i in (-1, 0, 1) for j in (0, 1)} | {(w // 2 - 1, 1), (w // 2 - 1, 2)}, table=k == 0, lamp=3 if k < 2 else 0)
    door(f, w // 2 - 1, 0, 0, 'acacia')
    for y in range(1, 9): f.put(2, y, d - 4, 'ladder[facing=@out]')
    for y in (4, 8): f.put(2, y, d - 5, 'spruce_planks')
    s[2].put(w // 2, 3, 4, 'lantern[hanging=true]'); s[2].box(1, 4, 4, w - 4, 4, 4, 'oak_frame[axis=@w]')
    gable(s[2], 0, w - 3, 0, d - 3, 4, 'd', 'slate_shingle', 'limewash')


def gatehouse(f):
    """17 wide, 11 deep, front outside. The passage is 5 wide, stairs in the left tower lead to the wall."""
    f.box(0, -4, 0, 16, -1, 10, RUBBLE); f.box(0, 0, 0, 16, 13, 10, RUBBLE); f.box(6, 0, 0, 10, 0, 10, PAVE); f.box(6, 1, 0, 10, 5, 10, 'air'); f.box(7, 6, 0, 9, 6, 10, 'air')
    for z in (0, 10):
        for x, s in ((6, '@left'), (10, '@right')): f.put(x, 6, z, f'stone_brick_stairs[facing={s},half=top]')
    f.box(6, 5, 2, 10, 6, 2, 'iron_bars')
    for x0 in (1, 12): f.box(x0, 0, 1, x0 + 3, 0, 9, 'spruce_planks'); f.box(x0, 1, 1, x0 + 3, 7, 9, 'air')
    f.box(1, 8, 1, 15, 8, 9, 'spruce_planks'); f.box(1, 9, 1, 15, 12, 9, 'air')
    for x in (0, 16): f.box(x, 9, 5, x, 10, 5, 'air')
    for x in (3, 13): f.box(x, 1, 10, x, 2, 10, 'air'); f.box(x, 1, 11, x, 2, 11, 'air')
    for y in range(1, 9): f.put(1, y, 1, 'ladder[facing=@in]')
    f.put(1, 9, 1, 'air'); f.put(3, 7, 5, 'lantern[hanging=true]'); f.put(13, 7, 5, 'lantern[hanging=true]')
    for x in (4, 8, 12): f.box(x, 13, 1, x, 13, 9, 'oak_frame[axis=@d]'); f.put(x, 12, 5, 'lantern[hanging=true]')
    for x in (2, 6, 7, 9, 10, 14): f.box(x, 10, 0, x, 11, 0, 'air')
    for x in (4, 12): f.box(x, 10, 10, x, 11, 10, 'leaded_glass')
    furnish(f, 12, 15, 1, 9, 0, 'bed chest chair barrel grind bed'.split(), {(13, 9), (13, 8), (14, 9)}, False, bed='brown', lamp=0); furnish(f, 1, 4, 3, 7, 0, 'barrels hay fletch'.split(), {(3, 7)}, False, lamp=0)
    furnish(f, 6, 15, 1, 9, 8, 'chest barrel lectern chair barrels'.split(), {(15, 5), (15, 4), (15, 6)}, rug='red_carpet', lamp=0); f.box(7, 9, 2, 9, 9, 2, 'oak_frame[axis=@w]'); f.put(8, 10, 2, 'chain[axis=y]')
    for x0 in (0, 11): hip(f, x0, x0 + 5, 0, 10, 14, 'slate_shingle')
    gable(f, 6, 10, 1, 9, 13, 'd', 'slate_shingle', 'limewash', over=0)
    for x in (5, 11): f.put(x, 4, -1, 'brass_lamp'); f.put(x, 3, -1, 'stone_brick_stairs[facing=@in,half=top]'); f.put(x, 4, 11, 'brass_lamp'); f.put(x, 3, 11, 'stone_brick_stairs[facing=@out,half=top]')
    f.mark('npc:joan', 5, 1, 12)


def inn(f):
    """The Long Table. 25 by 15, three storeys, and the place at the end is yours."""
    W, D = 25, 15; top = shell(f, W, D, 3, 'valley_brick', 'limewash', first=5, jetty=1)
    f.box(17, 1, 1, 17, 4, 13, 'spruce_planks'); f.box(18, 1, 7, 23, 4, 7, 'spruce_planks'); f.box(17, 1, 3, 17, 2, 4, 'air'); f.box(17, 1, 11, 17, 2, 11, 'air'); door(f, 20, 0, 7); door(f, 21, 0, 14, to='out'); f.box(21, 1, 15, 21, 2, 16, 'air')
    for x, hinge in ((20, 'left'), (21, 'right')): door(f, x, 0, 0, 'dark_oak', hinge=hinge); f.box(x, 0, -1, x, 0, -1, COB)
    for x in (2, 5, 8, 12, 15): window(f, 'front', x, 0, W, D, 0, 2, box=False)
    # common room
    for x in range(3, 15): f.put(x, 1, 7, TABLE); f.put(x, 1, 6, 'spruce_stairs[facing=@out]'); f.put(x, 1, 8, 'spruce_stairs[facing=@in]')
    f.put(2, 1, 7, 'air'); f.put(15, 1, 7, 'spruce_stairs[facing=@right]')
    for i, m in enumerate(['candle[candles=3,lit=true]', 'cake', 'potted_poppy', None, 'candle[candles=2,lit=true]', 'flower_pot', 'cake', 'candle[candles=4,lit=true]', None, 'potted_fern', 'cake', 'candle[candles=1,lit=true]']): m and f.put(3 + i, 2, 7, m)
    f.box(-2, -4, 5, 0, 14 + 9, 9, 'valley_brick'); f.box(-1, 1, 6, 0, 3, 8, 'air'); f.box(-1, 1, 7, -1, 1, 7, 'campfire[lit=true]'); f.put(-1, 1, 6, 'spruce_log[axis=@d]'); f.put(-1, 1, 8, 'spruce_log[axis=@d]'); f.box(0, 1, 6, 0, 1, 8, 'iron_bars'); f.box(0, 4, 5, 0, 4, 9, 'oak_frame[axis=@d]'); f.box(1, 4, 5, 1, 4, 9, SLAB)
    for z, m in ((5, 'potted_oxeye_daisy'), (7, 'flower_jar_empty'), (9, 'candle[candles=2,lit=true]')): f.put(1, 5, z, 'spruce_planks')
    f.put(-1, 24, 7, 'campfire[lit=true]'); f.box(-1, 23, 7, -1, 23, 7, 'hay_block')
    for z in (4, 10): f.put(2, 1, z, 'spruce_stairs[facing=@left]'); f.put(2, 1, 5 if z == 4 else 9, 'brown_carpet')
    f.box(11, 1, 11, 16, 1, 11, 'barrel[facing=@out]'); f.put(16, 1, 11, 'air'); f.box(11, 2, 11, 11, 2, 11, 'lantern'); f.put(13, 2, 11, 'cake'); f.put(14, 2, 11, 'potted_dandelion')
    for x in range(11, 16): f.put(x, 1, 13, 'barrel[facing=@out]'); f.put(x, 3, 13, 'barrel[facing=@out]' if x % 2 else 'bookshelf')
    for x in (4, 8, 13): f.put(x, 4, 3, 'lantern[hanging=true]'); f.put(x, 4, 10, 'lantern[hanging=true]')
    f.put(3, 1, 12, 'jukebox'); f.put(4, 1, 13, 'note_block'); f.put(1, 1, 13, 'bookshelf'); f.put(1, 2, 13, 'bookshelf'); f.put(6, 1, 13, 'chest[facing=@out]'); f.put(8, 1, 13, 'spruce_stairs[facing=@in]'); f.put(1, 1, 1, 'decorated_pot'); f.put(14, 1, 1, 'potted_azalea_bush')
    for x in range(6, 12): f.put(x, 1, 3, 'red_carpet')
    f.mark('npc:bram', 13, 1, 12)
    # hall and kitchen
    f.put(21, 4, 4, 'lantern[hanging=true]'); f.put(20, 4, 10, 'lantern[hanging=true]'); f.put(18, 1, 6, 'potted_fern'); f.put(18, 1, 1, 'chest[facing=@in]')
    for x, m in ((18, 'smoker[facing=@out]'), (19, 'furnace[facing=@out]'), (20, 'smoker[facing=@out]')): f.put(x, 1, 13, m)
    for z, m in ((8, 'water_cauldron[level=3]'), (9, 'crafting_table'), (10, 'barrel[facing=up]')): f.put(23, 1, z, m)
    f.put(20, 1, 10, TABLE); f.put(21, 1, 10, TABLE); f.put(20, 2, 10, 'cake'); f.put(18, 1, 9, 'barrel[facing=@right]'); f.put(18, 2, 9, 'barrel[facing=@right]')
    # five guest rooms and the landing
    f.box(1, 6, 5, 16, 8, 5, 'limewash'); f.box(1, 6, 9, 23, 8, 9, 'limewash'); [f.box(x, 6, 0, x, 8, 4, 'limewash') for x in (8, 16)]; [f.box(x, 6, 10, x, 8, 13, 'limewash') for x in (8, 16)]
    for i, (x0, x1, z0, z1, dx, wz) in enumerate(((1, 7, 0, 4, 4, 5), (9, 15, 0, 4, 12, 5), (1, 7, 10, 13, 4, 9), (9, 15, 10, 13, 12, 9), (17, 23, 10, 13, 20, 9))):
        door(f, dx, 5, wz, ('oak', 'birch', 'warped', 'crimson', 'cherry')[i], to='out' if wz == 5 else 'in'); furnish(f, x0, x1, z0, z1, 5, ('bed chest plant chair', 'bed bed chest candles', 'bed books lectern chest', 'bed chest poppy wash', 'bed bed bed chest')[i].split(), {(dx, 4 if wz == 5 else 10), (dx, 3 if wz == 5 else 11), (dx + 1, 4 if wz == 5 else 10)}, False, rug=('red', 'blue', 'green', 'yellow', 'brown')[i] + '_carpet', bed=BEDS[i])
    
    for x in (4, 12, 20): f.put(x, 8, 7, 'lantern[hanging=true]')
    for x in range(1, 23): f.put(x, 6, 7, 'brown_carpet')
    for x in (3, 6, 11, 14, 19, 22): window(f, 'front', x - 1, 5, W, D, -1, 2, shutter='spruce'); window(f, 'front', x - 1, 9, W, D, -1, 2, shutter='spruce'); window(f, 'back', x - 1, 5, W, D, 0, 1, box=False); window(f, 'back', x - 1, 9, W, D, 0, 1, box=False)
    for p in (2, 7, 11): window(f, 'right', p, 9, W, D, 0, 1, box=False)
    window(f, 'right', 7, 5, W, D, 0, 1, box=False); window(f, 'right', 11, 5, W, D, 0, 1, box=False)
    # under the roof
    f.box(9, 10, 0, 9, 12, 13, 'spruce_planks'); f.box(17, 10, 0, 17, 12, 13, 'spruce_planks'); f.box(9, 10, 6, 9, 11, 6, 'air'); f.box(17, 10, 6, 17, 11, 6, 'air')
    furnish(f, 1, 8, 0, 13, 9, 'bed chest books chair candles chest wash'.split(), {(8, 5), (8, 6), (8, 7), (7, 6)}, rug='brown_carpet', bed='brown', lamp=0)
    f.box(10, 10, 13, 16, 12, 13, 'bookshelf'); f.box(11, 10, 12, 15, 10, 12, TABLE); f.put(10, 10, 1, 'yellow_bed[facing=@out,part=foot]'); f.put(10, 10, 0, 'yellow_bed[facing=@out,part=head]'); f.put(15, 10, 0, 'chest[facing=@in]'); f.put(16, 10, 2, 'lectern[facing=@left]')
    for x in range(12, 15):
        for z in range(4, 9): f.put(x, 10, z, 'light_blue_carpet')
    furnish(f, 18, 23, 6, 13, 9, 'barrels wool chest hay wood'.split(), {(18, 6), (18, 7)}, False, lamp=0)
    for x in (5, 13, 21): f.box(x, 13, 0, x, 13, 13, 'oak_frame[axis=@d]'); f.put(x, 12, 7, 'lantern[hanging=true]')
    flight(f, 23, 1, 0, 5); flight(f, 19, 1, 5, 4)
    gable(f, 0, W - 1, -1, D - 1, top, 'w', 'slate_shingle', 'limewash')
    f.box(-2, 14, 5, 0, 23, 9, 'valley_brick'); f.box(-1, 23, 7, -1, 23, 7, 'hay_block'); f.put(-1, 24, 7, 'campfire[lit=true]')
    for x in (5, 12, 19): dormer(f, x, top + 2, 1, 'slate_shingle')
    f.box(0, 0, -4, 24, 0, -1, 'road_cobble'); f.box(0, 1, -4, 24, 3, -1, 'air')
    for x in (18, 23): window(f, 'front', x, 0, W, D, wide=1)
    f.put(24, 4, -1, 'air')
    # porch, tables outside, the sign: a table with too many legs. The door is on the right, the tower and the pool are in front of the rest.
    for x in (17, 24): f.box(x, 1, -3, x, 3, -3, 'oak_frame[axis=y]')
    for x in range(17, 25): f.put(x, 4, -4, 'slate_shingle_stairs[facing=@in]'); f.put(x, 4, -3, 'oak_frame[axis=@w]'); f.put(x, 5, -3, 'slate_shingle_stairs[facing=@in]'); f.put(x, 5, -2, 'slate_shingle')
    f.put(19, 3, -3, 'brass_lamp'); f.put(22, 3, -3, 'brass_lamp')
    for x in (7, 13): f.put(x, 1, -3, TABLE); f.put(x - 1, 1, -3, 'spruce_stairs[facing=@left]'); f.put(x + 1, 1, -3, 'spruce_stairs[facing=@right]'); f.put(x, 2, -3, 'candle[candles=1,lit=true]')
    


def smithy(f):
    """Marta's yard. x 0..15 runs south, z 0..18 east."""
    W = 16; f.box(0, -5, 0, W - 1, -1, 18, COB); f.box(0, 0, 0, W - 1, 0, 9, 'smooth_stone'); f.box(0, 0, 10, W - 1, 0, 18, mix(('gravel', 4), ('coarse_dirt', 3), ('dirt_path', 2))); f.box(0, 1, 0, W - 1, 14, 18, 'air')
    for x in (0, 5, 9):
        for z in (0, 9): f.box(x, 1, z, x, 5, z, 'oak_frame[axis=y]')
    f.box(0, 1, 1, 0, 5, 8, 'valley_brick'); f.box(1, 1, 9, 2, 5, 9, 'valley_brick'); f.box(0, 6, 0, 9, 6, 0, 'oak_frame[axis=@w]'); f.box(0, 6, 9, 9, 6, 9, 'oak_frame[axis=@w]'); f.box(0, 6, 1, 0, 6, 8, 'oak_frame[axis=@d]')
    gable(f, 0, 9, 0, 9, 6, 'w', 'slate_shingle', 'valley_brick', ends=False)
    for z in range(0, 10):
        for y in range(7, 7 + min(z, 9 - z) + 1): f.put(0, y, z, 'valley_brick')
    f.box(1, 1, 5, 4, 9, 8, 'valley_brick'); f.box(2, 9, 6, 3, 15, 7, 'valley_brick'); f.box(2, 1, 5, 3, 3, 6, 'air'); f.box(2, 1, 7, 3, 1, 7, 'magma_block'); f.box(2, 2, 7, 3, 3, 7, 'orange_stained_glass'); f.put(2, 1, 6, 'blast_furnace[facing=@out,lit=true]'); f.put(3, 1, 6, 'blast_furnace[facing=@out,lit=true]'); f.put(1, 1, 4, 'lava_cauldron'); f.put(4, 1, 4, 'water_cauldron[level=3]')
    for x in (2, 3): f.put(x, 16, 6, 'campfire[lit=true]')
    f.put(3, 1, 2, 'anvil[facing=@in]'); f.put(6, 1, 4, 'anvil[facing=@left]'); f.put(1, 1, 1, 'grindstone[face=floor,facing=@in]'); f.put(8, 1, 8, 'crafting_table'); f.put(7, 1, 8, 'smithing_table'); f.put(8, 1, 7, 'furnace[facing=@left]'); f.put(8, 1, 6, 'furnace[facing=@left]'); f.put(8, 1, 5, 'stonecutter[facing=@left]'); f.put(8, 1, 2, 'order_book'); f.put(1, 1, 3, 'worldkeepers:forge')
    for x in (3, 7): f.box(x, 6, 1, x, 6, 8, 'oak_frame[axis=@d]'); f.put(x, 5, 3, 'lantern[hanging=true]')
    f.mark('npc:marta', 5, 1, 3); f.mark('point:smithy', 5, 1, 1)
    q = f.sub(10, 0, 0); shell(q, 6, 10, 2, 'valley_brick', 'limewash', jetty=1); door(q, 2, 0, 0, 'dark_oak')     # Marta's shop, and her flat above it
    furnish(q, 1, 4, 1, 8, 0, 'chest anvil barrel shelf cutter chest'.split(), {(2, 1), (2, 2), (4, 1), (4, 2), (4, 3), (4, 4), (4, 5), (4, 6), (3, 1), (3, 2)}, False); furnish(q, 1, 4, 0, 8, 4, 'bed books chest candles chair'.split(), {(4, 1), (4, 2), (4, 3), (4, 4), (4, 5), (4, 6), (4, 7)}, False, rug='gray_carpet', bed='brown', lamp=0)
    flight(q, 4, 2, 0, 4); window(q, 'front', 2, 4, 6, 10, -1, 2, shutter='dark_oak'); window(q, 'right', 7, 0, 6, 10, wide=1, box=False); window(q, 'back', 2, 4, 6, 10, wide=2, box=False); q.box(1, 8, 4, 4, 8, 4, 'oak_frame[axis=@w]'); q.put(2, 7, 4, 'lantern[hanging=true]'); gable(q, 0, 5, -1, 9, 8, 'd', 'slate_shingle', 'limewash')
    # the yard
    f.box(3, 1, 9, 8, 4, 9, 'air')
    for x in range(W):
        f.put(x, 1, 18, 'road_cobble'); f.put(x, 2, 18, 'clipped_hedge')
    for z in range(10, 19):
        for x in (0, W - 1): f.put(x, 1, z, 'road_cobble'); f.put(x, 2, z, 'clipped_hedge')
    f.box(W - 1, 1, 12, W - 1, 2, 12, 'air'); f.box(10, 1, 9, 10, 3, 9, 'valley_brick')
    for i, t in enumerate(('sword', 'bow', 'staff', 'daggers', 'hammer', 'catalyst')):
        x = 2 + 2 * i + i // 3; f.put(x, 1, 16, f'target_{t}[facing=@out]'); f.put(x, 0, 14, 'limewash'); f.put(x, 0, 15, 'hay_block' if i % 2 else 'coarse_dirt'); f.put(x, 1, 17, 'hay_block'); f.put(x, 2, 17, 'hay_block')
    f.mark('point:targets', 7, 1, 12)
    for x in (4, 11): lamp_post(f.g, *f.at(x, 0, 10))
    f.put(1, 1, 11, 'barrel[facing=up]'); f.put(1, 1, 12, 'chest[facing=@right]'); f.put(13, 1, 10, 'spruce_stairs[facing=@out]')


def map_shop(f):
    """The map shop. x 0..11 runs north to the corner of West Street, z 0..12 west."""
    W, D = 12, 12; top = shell(f, W, D, 2, 'limewash', 'limewash', jetty=1, frame='oak_frame'); door(f, 4, 0, 0, 'warped'); f.put(4, 0, -1, 'road_cobble')
    f.box(1, 2, 0, 2, 3, 0, 'leaded_glass'); f.box(6, 2, 0, 11, 3, 0, 'leaded_glass'); f.box(11, 2, 1, 11, 3, 4, 'leaded_glass'); f.box(11, 2, 0, 11, 3, 0, 'oak_frame[axis=y]')
    f.put(10, 1, 1, TABLE); f.put(10, 2, 1, 'flower_jar'); f.put(9, 1, 1, TABLE); f.put(9, 2, 1, 'potted_red_tulip'); f.put(10, 1, 2, TABLE); f.put(10, 2, 2, 'candle[candles=1,lit=true]')
    for x in (4, 5, 6, 7): f.put(x, 1, 5, 'cartography_table' if x in (5, 6) else 'spruce_planks'); f.put(x, 2, 5, {4: 'candle[candles=3,lit=true]', 5: 'white_carpet', 6: 'light_blue_carpet', 7: 'flower_pot'}[x])
    for x in range(2, 10): f.put(x, 1, 10, 'bookshelf' if x % 3 else 'barrel[facing=@out]'); f.put(x, 2, 10, 'barrel[facing=@out]' if x % 2 else 'bookshelf'); f.put(x, 3, 10, 'bookshelf')
    f.put(1, 1, 7, 'lectern[facing=@right]'); f.put(1, 1, 8, 'chest[facing=@right]'); f.put(10, 1, 7, 'barrel[facing=up]'); f.put(10, 2, 7, 'lantern'); f.box(3, 3, 8, 3, 3, 8, 'chain[axis=y]')
    for x in (3, 7): f.put(x, 3, 3, 'lantern[hanging=true]'); f.put(x, 3, 8, 'lantern[hanging=true]')
    for x in range(3, 8):
        for z in (2, 3): f.put(x, 1, z, 'cyan_carpet')
    f.box(1, 3, 9, 1, 3, 9, 'bookshelf'); f.mark('npc:tolly', 6, 1, 7)
    flight(f, 10, 4, 0, 4)
    furnish(f, 1, 10, 0, 10, 4, 'bed chest books lectern shelf plant chair candles shelf'.split(), {(10, z) for z in range(3, 10)} | {(9, 8), (4, 0), (5, 0)}, rug='cyan_carpet', bed='light_blue', lamp=0)
    for p in (2, 5, 8): window(f, 'front', p, 4, W, D, -1, 2, shutter='warped')
    for p in (3, 7): window(f, 'right', p, 4, W, D, wide=2, box=False); window(f, 'left', p, 4, W, D, wide=1, box=False); window(f, 'left', p, 0, W, D, wide=1, box=False)
    f.box(1, 8, 5, 10, 8, 5, 'oak_frame[axis=@w]'); f.put(4, 7, 5, 'lantern[hanging=true]'); f.put(8, 7, 5, 'lantern[hanging=true]'); peak = gable(f, 0, W - 1, -1, D - 1, top, 'd', 'slate_shingle', 'limewash'); chimney(f, 3, D, -3, peak + 2)
    f.box(4, peak - 1, 4, 7, peak + 3, 7, 'limewash'); f.box(5, peak - 2, 5, 6, peak + 3, 6, 'air'); hip(f, 4, 7, 4, 7, peak + 3, 'slate_shingle')
    for x, z in ((4, 5), (4, 6), (7, 5), (7, 6)): f.put(x, peak + 2, z, 'leaded_glass')
    for x, z in ((5, 4), (6, 4), (5, 7), (6, 7)): f.put(x, peak + 2, z, 'leaded_glass')
    q = f.sub(7, 0, -4); stall(q, 'awning_blue', [None, 'white_carpet', 'light_blue_carpet', None]); f.put(3, 1, -1, 'road_cobble_slab[type=bottom]')


def stables(f):
    """x 0..12 runs south, z 0..8 the boxes, behind them a paddock."""
    W = 13; f.box(0, -4, 0, W - 1, -1, 15, COB); f.box(0, 0, 0, W - 1, 0, 8, mix(('coarse_dirt', 3), ('dirt_path', 2), ('hay_block', 1))); f.box(0, 1, 0, W - 1, 12, 15, 'air'); f.box(0, 0, 9, W - 1, 0, 15, LAWN)
    for x in range(0, W, 4):
        f.box(x, 1, 0, x, 4, 0, 'oak_frame[axis=y]'); f.box(x, 1, 8, x, 4, 8, 'oak_frame[axis=y]'); f.box(x, 1, 5, x, 2, 7, 'spruce_planks')
    f.box(0, 1, 1, 0, 4, 7, 'spruce_planks'); f.box(W - 1, 1, 1, W - 1, 4, 7, 'spruce_planks')
    for z in (0, 8): f.box(0, 5, z, W - 1, 5, z, 'oak_frame[axis=@w]')
    for x in range(1, W - 1):
        if x % 4: f.put(x, 1, 8, 'spruce_planks'); f.put(x, 1, 7, 'hay_block' if x % 4 == 1 else 'air'); (x % 4 == 3) and f.put(x, 1, 7, 'water_cauldron[level=3]')
    f.box(4, 1, 8, 4, 1, 8, 'oak_frame[axis=y]'); f.box(6, 1, 8, 6, 3, 8, 'air')
    for x in (3, 9): f.put(x, 4, 3, 'lantern[hanging=true]'); f.box(x, 5, 1, x, 5, 7, 'oak_frame[axis=@d]')
    gable(f, 0, W - 1, 0, 8, 5, 'w', 'reed_thatch', 'spruce_planks')
    for x in range(W):
        for z in range(9, 16):
            if x in (0, W - 1) or z == 15: f.put(x, 1, z, 'spruce_fence')
    f.put(3, 1, 13, 'hay_block'); f.put(9, 0, 13, 'water'); f.put(8, 0, 13, 'water')


def tent(f, m):
    for z in (0, 1, 2):
        for x, s in ((-2, 'right'), (2, 'left')): f.put(x, 1, z, m)
        for x in (-1, 1): f.put(x, 2, z, m)
        f.put(0, 3, z, m)


def curve(pts, n=16):
    """The same points with round corners."""
    p = np.array([(a[0], a[-1]) for a in pts], float); q = np.vstack([p[:1]] + [p[i] + (p[i + 1] - p[i]) * np.linspace(0, 1, n)[1:, None] for i in range(len(p) - 1)])
    for _ in range(3): q[3:-3] = sum(q[3 + k:len(q) - 3 + k] for k in range(-3, 4)) / 7
    return q


def roadway(g, y, pts, far=0, clear=5):
    """The look of the big roads inside a place: wheel tracks between kerbs, the further out the more worn. Returns the distance to its middle."""
    q = curve(pts); X, Z = np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij'); s = np.min([np.hypot(X - a, Z - b) for a, b in q], 0)[:, None, :]; n = np.random.default_rng(len(q)).random(s.shape); S = (0, y, 0, g.size[0], y, g.size[2])
    lay = lambda k, m: g.where(*S, lambda X, Y, Z: k, m); wheel = abs(s - 1.25) < .55; g.where(0, y + 1, 0, g.size[0], y + clear, g.size[2], lambda X, Y, Z: np.broadcast_to(s < 3.1, (g.size[0], clear, g.size[2])), 'air')
    if far == 0: lay(s < 2.3, 'road_cobble'); lay(wheel, 'kept_road'); lay((s >= 2.3) & (s < 3.2), 'road_kerb')
    elif far == 1: lay(s < 2.3, mix(('gravel', 5), ('road_cobble', 2))); lay(wheel, 'rut'); lay((s >= 2.3) & (s < 3.2) & (n < .75), 'road_kerb'); lay((s >= 2.3) & (s < 3.2) & (n >= .75), 'coarse_dirt')
    else: lay(s < 2.6, mix(('dirt_path', 3), ('coarse_dirt', 2), ('road_cobble', 1))); lay(s < .7, mix(('grass_block', 4), ('coarse_dirt', 1))); lay(wheel, mix(('rut', 6), ('coarse_dirt', 1)))
    return s[:, 0, :]


def trim(g, y, keep=4, seed=0):
    """Gives the landscape back wherever nothing was built. Ground stays only close to paths, walls, trees and marks, so no place ends in a circle."""
    plain = {'grass_block', 'dirt', 'moss_block', 'coarse_dirt', 'podzol', 'rooted_dirt'}; soil = np.isin(g.a, [0, 1] + [i for i, n in enumerate(g.names, 1) if n.partition('[')[0] in plain]); near = ~soil.all(1)
    for m in g.marks: near[m['p'][0], m['p'][2]] = True
    d = np.where(near, 0., 99.)
    for _ in range(keep + 4):
        for ax in (0, 1):
            for k in (1, -1): e = np.roll(d, k, ax) + 1; e[(slice(None), 0 if k == 1 else -1) if ax else (0 if k == 1 else -1)] = 99; d = np.minimum(d, e)
    bed = g.a[:, y, :] == 0; g.where(0, y, 0, g.size[0], y, g.size[2], lambda X, Y, Z: (bed & (d < 3))[:, None, :], LAWN)          # nothing stands on air
    X, Z = np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij'); g.a[np.broadcast_to((d > keep + g.noise(X, Z, 5, seed) * 2.5)[:, None, :], g.a.shape)] = 0


BOARDS = mix(('spruce_planks', 5), ('dark_oak_planks', 1), ('regions_unexplored:maple_planks', 1))


def windmill(g, x, y, z):
    g.tower(x, y, z, 5, 15, 'limewash', roof='slate_shingle', floors=5, trim='valley_brick', door='south'); f = F(g, x, y + 12, z + 7, 'south')
    for i in range(1, 9):
        for a, b, m, n in ((i, i, 1, 0), (-i, i, 0, 1), (-i, -i, -1, 0), (i, -i, 0, -1)): f.put(a, b, 0, 'oak_frame[axis=@w]'); i > 1 and f.put(a + m, b + n, 0, 'white_wool' if (i + a) % 4 else 'spruce_fence')
    f.box(0, 0, -1, 0, 0, 2, 'oak_frame[axis=@d]')


def cart(f, load, cover=None):
    """A two-wheeled cart, five long."""
    f.box(-1, 2, 0, 1, 2, 4, 'spruce_slab[type=top]')
    for a in (-2, 2): f.put(a, 1, 1, 'spruce_trapdoor[facing=@right,open=true]' if a > 0 else 'spruce_trapdoor[facing=@left,open=true]'); f.put(a, 1, 3, 'spruce_trapdoor[facing=@right,open=true]' if a > 0 else 'spruce_trapdoor[facing=@left,open=true]'); f.put(a, 2, 2, 'oak_fence')
    for i, m in enumerate(load): f.put(i % 3 - 1, 3 + i // 9, i // 3 % 3 + 1, m)
    if cover: f.box(-1, 5, 0, 1, 5, 4, cover); [f.box(a, 3, b, a, 4, b, 'oak_fence') for a in (-1, 1) for b in (0, 4)]
    f.put(0, 2, -1, 'oak_fence'); f.put(0, 2, -2, 'oak_fence')


DARKSTONE = mix(('cobblestone', 4), ('stone_bricks', 5), ('mossy_stone_bricks', 3), ('cracked_stone_bricks', 2), ('mossy_cobblestone', 2))


ROCK = mix(('stone', 7), ('andesite', 3), ('cobblestone', 2), ('mossy_cobblestone', 1), ('tuff', 1))


TRODDEN = mix(('grass_block', 3), ('coarse_dirt', 2), ('dirt_path', 3))


def blob(g, x, y, z, r, m, seed=0, rough=.5, h=1):
    """A patch with a ragged rim."""
    rnd = random.Random(seed); w = [rnd.uniform(-1, 1) for _ in range(6)]
    g.where(x - r - 2, y, z - r - 2, x + r + 2, y + h - 1, z + r + 2, lambda X, Y, Z: np.hypot(X - x, Z - z) < r - 1 + rough * 2 * sum(w[k] * np.sin((k + 2) * np.arctan2(Z - z, X - x) + w[k] * 6) for k in range(6)) * .5, m)


# Where it was too dark by tools/light.py --lamps: the cell of the lamp from the base cell. p on a post, h under a ceiling, c on a chain, w on an arm from the wall, f let into the ground.
LIGHTS = {
    'barley_farm': (
        '-31,4,-1,p 6,4,-12,p -18,4,4,p 6,4,-27,p 7,4,31,p 5,4,15,p -36,4,-5,p -23,4,-1,p 20,4,8,p 6,4,2,p -12,4,19,p '),
    'town': (
        '4,8,-22,h 6,0,-5,f -6,0,5,f -7,0,-4,f 1,0,16,f -24,4,-23,p -12,0,0,f 11,0,0,f -11,4,-10,p 5,0,5,f -1,0,9,f 10,4,38,p 0,0,-14,f 10,4,-10,p '
        '6,4,14,p 0,0,28,f -8,12,-22,h -3,0,-9,f 16,4,5,p -9,4,11,p -8,4,38,p 0,0,60,f -2,0,-19,f 0,12,-22,h 1,5,48,c 0,0,-9,f -8,12,-34,h -6,5,46,c '
        '6,5,50,c 2,0,37,f -11,4,-20,h 3,0,10,f 14,4,-6,p -1,0,21,f 5,0,-11,f -17,4,26,h -5,5,50,c 8,12,-34,h -3,0,12,f -13,4,35,p 7,0,-1,f -2,0,-42,f '
        '19,0,41,f -29,4,10,h -14,4,-6,p 6,5,46,c -12,4,8,p -22,3,-19,w -4,4,-14,p 10,8,-21,h 3,4,-26,h -7,0,1,f 9,4,34,p 41,0,-19,f -41,0,-19,f 28,5,-7,c '
        '41,0,19,f 25,5,0,c -19,0,41,f 19,0,-41,f 21,4,11,h 20,5,-9,h 9,14,-23,c -1,4,51,h 3,14,-32,c -12,5,23,c 35,4,-7,p -12,12,-26,w -31,9,-5,c 8,4,17,p '
        '0,5,45,c -21,9,-5,c -3,14,-33,c -18,4,31,p 8,0,-35,f 13,4,40,p -29,4,15,h -21,4,11,h 32,4,0,p -18,5,-48,h 48,5,-18,h -44,5,22,h -21,9,-11,c -21,5,47,h '
        '18,5,48,h -48,5,20,h 5,4,-23,h -46,5,16,h -20,5,-42,h -23,4,26,p 47,5,17,h -48,5,-18,h 20,5,-48,h 47,5,21,h -16,5,-44,h -17,5,47,h -22,5,-46,h -42,5,18,h '
        '0,0,73,f -1,0,85,f 0,0,98,f -1,0,67,f 1,0,81,f 0,0,89,f -1,0,102,f 9,0,4,f -18,4,13,p 20,4,15,h '),
    'giants_rest': (
        '0,14,-6,f -7,5,59,p 0,14,-21,f -7,10,48,p '),
}


def lights(g, name, base):
    for q in LIGHTS[name].split():
        x, y, z, how = q.split(','); x, y, z = base[0] + int(x), base[1] + int(y), base[2] + int(z)
        if how == 'f': g.set(x, y, z, 'ochre_froglight[axis=y]'); continue
        if how == 'p': lamp_post(g, x, y - 4, z); continue
        g.set(x, y, z, 'lantern[hanging=true]')
        if how == 'w': g.set(x, y + 1, z, 'oak_frame[axis=x]')
        if how == 'c': [g.set(x, k, z, 'chain[axis=y]') for k in range(y + 1, next((k for k in range(y + 1, y + 8) if not g.free(x, k, z)), y + 1))]


def lit(name):
    """The lamps of a building come after the building itself."""
    draw, size, base, *rest = cur.draw[f'firstmark:{name}']
    def both(g): draw(g); lights(g, name, base)
    cur.draw[f'firstmark:{name}'] = (both, size, base, *rest)


MEANT = [('town', (-21, 26, -23, -18, 29, -21), 'edge', 'one jumps off the clock tower with the Paper Glider')]


# --- the town ---------------------------------------------------------------------------------------------------------
C, G = 62, 6                               # centre of the grid, and its ground level
SIZE = (2 * C + 1, 66, 2 * C + 41)
HOMES = [('plain', 9, 8, (30, -28), dict(n=2, jetty=1, doors='warped', shutter='warped', seed=1)), (crooked, 10, 10, (38, 12)), ('weaver', 8, 8, (-36, -28), dict(n=2, wall='orange_terracotta', roof='reed_thatch', doors='crimson', seed=2)),
         ('widow', 7, 7, (22, -38), dict(n=2, ridge='d', base='valley_brick', green=True, doors='cherry', seed=3)), ('joiner', 8, 8, (-40, 12), dict(n=2, doors='spruce', shutter='spruce', roof='reed_thatch', seed=4)), (narrow, 3, 9, (-24, -40)),
         ('brewer', 8, 8, (40, -20), dict(n=2, wall='valley_brick', base='valley_brick', doors='oak', seed=5)), ('poor', 7, 7, (-42, -8), dict(n=1, roof='reed_thatch', doors='birch', seed=6))]


def plan_town():
    """Everything one needs stands around one round square: inn, smithy, kitchen, map shop, stable. One street leads out of the gate."""
    p = Plan(C, 45, 5); p.square = p.r <= 18; p.street |= p.square
    p.way([(0, 16), (0, 30), (0, 60)], 5); a = np.linspace(0, 2 * math.pi, 40); p.way(list(zip(41 * np.cos(a), 41 * np.sin(a))), 3)
    for q in ([(15, 1.5), (28, 1.5), (41, 1.5)], [(-15, 1.5), (-28, 1.5), (-41, 1.5)], [(14, -13), (20, -18), (24, -24), (29, -29)], [(-13, -13), (-17.5, -18), (-17.5, -30), (-20, -36)], [(2, 19), (20, 18.6), (38, 18.6)], [(-2, 19), (-20, 18.6), (-38, 18.6)]): p.way(q, 2.6)
    for r in ((-15, 12, -36, -17), (21, 39, -16, -1), (21, 30, 4, 17), (-33, -21, -13, -2), (-36, -21, 5, 17), (13, 19, -26, -20), (-29, -20, -27, -18), (5, 15, 32, 42), (17, 31, 21, 33), (-33, -10, 21, 35), (-10, -4, 36, 41), (-9, 9, 42, 60)): p.street[p.rect(*r)] = False; p.reserve(*r, level=0, m=0)
    for x0, x1, z0, z1 in ((-3, 3, 40, 62), (-15, 12, -20, -15), (3, 6, 35, 39), (15, 20, -15, -2), (15, 20, 4, 16), (-20, -15, -13, -2), (-20, -15, 5, 17)): p.street[p.rect(x0, x1, z0, z1)] = True
    p.homes = []
    for role, w, d, near, *o in HOMES: q = p.place(w, d, near); q and p.homes.append((role, w, d, q, *o))
    p.gardens = []
    for i in range(16): t = i * 2.4; q = p.plot(7, 6, (36 * math.cos(t), 36 * math.sin(t))); q and p.gardens.append((*q, 7, 6, ('veg', 'flowers', 'orchard', 'laundry', 'bees', 'hens', 'flowers', 'swing')[i % 8], i))
    return p


@build('town', size=SIZE, base=(C, G, C))
def town(g):
    p = plan_town(); X = Z = lambda v: v + C; F_ = lambda x, z, front, y=0: F(g, X(x), G + y, Z(z), front); e = 2 * C; rnd = random.Random(3)
    r_ = p.r[:, None, :]; S, Q = p.street[:, None, :], p.square[:, None, :]; land = (r_ < 56) | S; ax = abs(p.x)[:, None, :]; stone = S & (Q | (ax < 4))
    g.where(0, G - 4, 0, e, G - 1, e, lambda *_: land, 'dirt'); g.where(0, G + 1, 0, e, G + 40, e, lambda *_: r_ < 50, 'air')
    for test, m in ((land & ~S, LAWN), (S & ~stone, LANE), (stone, PAVE)): g.where(0, G, 0, e, G, e, lambda *_, test=test: test, m)
    avenue(g); wall_ring(g); square(g, F_); inn(F_(-13, -21, 'south')); smithy(F_(21, -16, 'west')); kitchen(F_(21, 4, 'west')); map_shop(F_(-21, -2, 'east')); stables(F_(-21, 17, 'east')); clock_tower(F_(-20, -18, 'east')); fields(g, F_); mill(g, F_)
    for role, w, d, (x, z, front, _), *o in p.homes: house(F_(x, z, front), w, d, role, **o[0]) if isinstance(role, str) else role(F_(x, z, front), w, d)
    for x, z, w, d, kind, i in p.gardens: garden(g, X(x), G, Z(z), w, d, kind, i)
    # what is left over: lamps along the streets, trees, flowers
    lamps, trees = [], []; s = p.street; near = np.zeros_like(s); near[1:-1, 1:-1] = s[:-2, 1:-1] | s[2:, 1:-1] | s[1:-1, :-2] | s[1:-1, 2:]; free = ~s & ~p.full & (p.r < 44); order = list(zip(*np.nonzero(free))); rnd.shuffle(order)
    for i, j in order:
        if near[i, j] and all((i - a) ** 2 + (j - b) ** 2 > 60 for a, b in lamps): lamp_post(g, i, G, j); lamps.append((i, j)); continue
        if not near[i, j] and all((i - a) ** 2 + (j - b) ** 2 > 45 for a, b in trees) and free[i - 2:i + 3, j - 2:j + 3].all(): small_tree(g, i, G, j, rnd.randint(4, 7), rnd.choice(['oak', 'oak', 'birch', 'cherry']), 2.3 + rnd.random(), i); trees.append((i, j)); continue
        k = rnd.random()
        if k < .2: g.set(i, G + 1, j, rnd.choice(FLOWERS))
        elif k < .23 and not near[i, j]: g.set(i, G + 1, j, 'clipped_hedge')
    for i in range(e + 1):                     # outside of the wall the grass is not cut
        for j in range(e + 1):
            if 51 < p.r[i, j] < 56 and not s[i, j] and rnd.random() < .16 and g.free(i, G + 1, j): g.set(i, G + 1, j, rnd.choice(FLOWERS))
    for x, z in ((-14, 14), (14, 14), (-17, -4), (17, -4), (-17, 5), (6, 17), (-6, 17), (6, 24), (-6, 24), (6, 31), (-6, 31), (4, 40), (-4, 40), (-8, -16), (8, -16)): lamp_post(g, X(x), G, Z(z)) if g.free(X(x), G + 1, Z(z)) else None
    cane_garden(g)


def avenue(g):
    """A meadow in front of the gate that opens towards the hill, so that no tree stands before the Giant's Rest."""
    rnd = random.Random(8)
    for z in range(56, 103):
        w = round(8 + (z - 56) * .3)
        for x in range(-w, w + 1):
            i, j = x + C, z + C; way = abs(x) <= 2
            if j <= 2 * C and math.hypot(x, z) < 56: continue
            g.box(i, G - 4, j, i, G - 1, j, 'dirt'); g.set(i, G, j, PAVE if way else LAWN); g.box(i, G + 1, j, i, G + 16, j, 'air')
            if not way and rnd.random() < .14: g.set(i, G + 1, j, rnd.choice(FLOWERS))
    for z in (64, 78, 92):
        for x in (-4, 4): lamp_post(g, x + C, G, z + C)


def wall_ring(g):
    """A wall with a walk on top, eight towers and one gate."""
    for i in range(2 * C + 1):
        for j in range(2 * C + 1):
            x, z = i - C, j - C; r = math.hypot(x, z)
            if not 45.9 <= r < 50.1: continue
            t = math.degrees(math.atan2(z, x)) % 360; g.box(i, G - 4, j, i, G + 5, j, RUBBLE); g.set(i, G + 6, j, 'stone_bricks')
            if r >= 49: g.set(i, G + 7, j, 'road_cobble'); int(t * .9) % 3 and g.set(i, G + 8, j, 'road_cobble')
            elif r < 46.8: g.set(i, G + 7, j, 'road_cobble_wall')
            if r >= 49 and int(t * .9) % 9 > 3: g.set(i, G + 4, j, 'valley_brick')
    for k in range(8):
        t = math.radians(22.5 + 45 * k); cx, cz = round(48.5 * math.cos(t)) + C, round(48.5 * math.sin(t)) + C
        for i in range(-6, 7):
            for j in range(-6, 7):
                r = math.hypot(i, j); x, z = cx + i, cz + j; q = int((5.8 - r) * 1.7)
                if r <= 4.6:
                    g.box(x, G - 4, z, x, G + 12, z, RUBBLE if r > 3.5 else 'air'); g.box(x, G - 4, z, x, G, z, RUBBLE)
                    if r <= 3.5: g.set(x, G + 6, z, 'spruce_planks')
                    if r > 3.5 and 46.3 < math.hypot(x - C, z - C) < 48.9: g.box(x, G + 7, z, x, G + 9, z, 'air')
                if r <= 5.8: g.box(x, G + 13 + max(0, q - 3), z, x, G + 13 + q, z, 'slate_shingle')
        f = F(g, cx, G, cz, min(WAY, key=lambda w: VEC[WAY.index(w)][0] * math.cos(t) + VEC[WAY.index(w)][1] * math.sin(t)))
        f.box(0, 1, -4, 0, 2, -4, 'air'); f.box(0, 1, -5, 0, 2, -5, 'air')
        for y in range(1, 7): f.put(0, y, 3, 'ladder[facing=@out]')
        f.put(0, 5, 0, 'lantern[hanging=true]'); f.box(-3, 12, 0, 3, 12, 0, 'oak_frame[axis=@w]'); f.put(0, 11, 0, 'lantern[hanging=true]'); f.put(2, 1, 0, 'barrel[facing=up]'); f.put(-2, 7, 1, 'hay_block')
    gatehouse(F(g, C - 8, G, C + 53, 'south'))


def square(g, F_):
    """The Enchanting Table stands in the middle, under a small roof, with room for fifteen Bookshelves."""
    for i in range(-18, 19):
        for j in range(-18, 19):
            r = math.hypot(i, j); t = math.degrees(math.atan2(j, i)) % 30
            if r > 17.6: continue
            if r > 7 and (t < 50 / r or t > 30 - 50 / r): g.set(i + C, G, j + C, 'limewash')
            elif 7 <= r < 8 or r > 16.6: g.set(i + C, G, j + C, 'valley_brick')
            elif r < 7: g.set(i + C, G, j + C, 'stone_bricks')
    f = F_(0, 0, 'south'); f.box(-4, 1, -4, 4, 1, 4, 'stone_brick_slab[type=bottom]'); f.box(-3, 1, -3, 3, 1, 3, 'road_kerb'); f.box(-2, 1, -2, 2, 1, 2, 'smooth_quartz')
    for x in (-3, 3):
        for z in (-3, 3): f.box(x, 2, z, x, 6, z, 'oak_frame[axis=y]')
    for z in (-3, 3): f.box(-3, 7, z, 3, 7, z, 'oak_frame[axis=@w]'); f.box(z, 7, -2, z, 7, 2, 'oak_frame[axis=@d]'); f.put(0, 6, z, 'lantern[hanging=true]'); f.put(z, 6, 0, 'lantern[hanging=true]')
    hip(f, -3, 3, -3, 3, 7, 'slate_shingle'); f.mark('enchanting', 0, 2, 0); f.mark('anvil', 6, 1, -1); f.mark('point:first_stone', 0, 1, -6)
    for x in range(-2, 3):
        for z in range(-2, 3): max(abs(x), abs(z)) == 2 and (x, z) != (0, -2) and f.mark('bookshelf', x, 2, z)
    f.mark('spawn', 0, 1, -13); f.mark('point:inn', 7, 1, 17); f.mark('waystation', 10, 1, -37); f.mark('portal_back', -7, 1, -39); f.box(-10, 0, -41, -4, 0, -36, PAVE); f.box(-10, 1, -41, -4, 9, -36, 'air'); f.box(6, 0, -41, 14, 0, -33, PAVE); f.box(6, 1, -41, 14, 13, -33, 'air'); f.mark('gacha', 16, 1, 23)
    # the well
    f = F_(10, 9, 'south'); f.box(-2, -3, -2, 2, 0, 2, 'stone_bricks'); f.box(-1, -2, -1, 1, 0, 1, 'water')
    for i in range(-2, 3):
        for j in range(-2, 3): max(abs(i), abs(j)) == 2 and f.put(i, 1, j, 'road_cobble')
    for i in (-2, 2): f.box(i, 2, 0, i, 4, 0, 'oak_frame[axis=y]')
    f.box(-2, 5, 0, 2, 5, 0, 'oak_frame[axis=@w]'); f.put(0, 4, 0, 'chain[axis=y]'); f.put(0, 3, 0, 'lantern[hanging=true]'); hip(f, -2, 2, -1, 1, 5, 'slate_shingle', 0); f.mark('point:well', -5, 1, -2)
    for x, z, a in ((-13, 6, 'east'), (-13, -5, 'east'), (12, -8, 'west')): q = F_(x, z, a); [q.put(i, 1, 0, 'spruce_stairs[facing=@in]') for i in (-1, 0, 1)]; [q.put(i, 1, 0, 'potted_red_tulip') for i in (-2, 2)]
    for t, x, z in (('Inn', 5, -16), ('Smithy', 19, -9), ('Kitchen', 19, 5), ('Map Shop', -19, -7), ('Stable', -19, 12), ('Clock Tower. Climb up and fly down.', -19, -24), ('Town Gate', 4, 41)): g.mark(f'sign:{t}', x + C, G + 1, z + C)


def kitchen(f):
    """The kitchen of the town, open on all sides. Everybody may cook here."""
    f.box(0, -3, 0, 12, -1, 8, COB); f.box(0, 0, 0, 12, 0, 8, 'valley_brick'); f.box(0, 1, 0, 12, 12, 8, 'air')
    for x in (0, 4, 8, 12):
        for z in (0, 8): f.box(x, 1, z, x, 4, z, 'oak_frame[axis=y]'); f.put(x, 4, z + (1 if z == 0 else -1), f"spruce_stairs[facing=@{'out' if z == 0 else 'in'},half=top]")
    for z in (0, 8): f.box(0, 5, z, 12, 5, z, 'oak_frame[axis=@w]')
    for x in (0, 4, 8, 12): f.box(x, 5, 1, x, 5, 7, 'oak_frame[axis=@d]')
    f.box(1, 5, 4, 11, 5, 4, 'oak_frame[axis=@w]'); [f.put(x, 4, 4, 'lantern[hanging=true]') for x in (2, 6, 10)]; hip(f, 0, 12, 0, 8, 5, 'slate_shingle', cap=5); f.box(1, 1, 8, 11, 2, 8, 'valley_brick'); f.box(1, 3, 8, 11, 3, 8, 'valley_brick_slab[type=bottom]')
    for x, m in ((1, 'barrel[facing=@out]'), (2, 'farmersdelight:stove[facing=@out,lit=true]'), (3, 'spruce_planks'), (4, 'farmersdelight:stove[facing=@out,lit=true]'), (5, 'crafting_table'), (6, 'smoker[facing=@out,lit=true]'), (7, 'furnace[facing=@out]'), (8, 'spruce_planks'), (9, 'water_cauldron[level=3]'), (10, 'barrel[facing=up]'), (11, 'composter')): f.put(x, 1, 7, m)
    f.put(2, 2, 7, 'farmersdelight:cooking_pot[facing=@out]'); f.put(4, 2, 7, 'farmersdelight:cooking_pot[facing=@out]'); f.put(3, 2, 7, 'farmersdelight:cutting_board[facing=@out]'); f.put(8, 2, 7, 'farmersdelight:cutting_board[facing=@out]')
    for x in (4, 5, 6, 7, 8): f.put(x, 1, 3, TABLE); f.put(x, 1, 2, 'spruce_stairs[facing=@in]') if x % 2 else None; f.put(x, 1, 4, 'spruce_stairs[facing=@out]') if x % 2 else None
    f.put(5, 2, 3, 'cake'); f.put(7, 2, 3, 'candle[candles=3,lit=true]'); f.mark('point:kitchen', 6, 1, 5)


def clock_tower(f):
    """One sees it from far away, so one finds the way home."""
    f.box(0, -4, 0, 8, -1, 8, RUBBLE); f.box(0, 0, 0, 8, 14, 8, RUBBLE); f.box(0, 15, 0, 8, 26, 8, 'limewash'); f.box(1, 1, 1, 7, 26, 7, 'air'); f.box(1, 0, 1, 7, 0, 7, 'smooth_stone')
    for x in (0, 8):
        for z in (0, 8): f.box(x, 0, z, x, 35, z, 'stone_bricks')
    for y in (14, 26): f.box(-1, y, -1, 9, y, 9, 'valley_brick_slab[type=top]'); f.box(0, y, 0, 8, y, 8, 'stone_bricks')
    f.box(3, 1, 0, 5, 3, 0, 'air'); f.box(1, 14, 1, 7, 14, 7, 'spruce_planks'); f.box(1, 26, 1, 7, 26, 7, 'spruce_planks')
    for y in range(1, 28): f.put(7, y, 7, 'ladder[facing=@out]')
    f.box(7, 1, 8, 7, 26, 8, RUBBLE); f.box(7, 15, 8, 7, 26, 8, 'limewash')
    for x, z, s in ((4, -1, 0), (4, 9, 0), (-1, 4, 1), (9, 4, 1)):              # four faces, both hands up
        for a in range(-2, 3):
            for b in range(-2, 3):
                if abs(a) + abs(b) < 4: f.put(x + (0 if s else a), 20 + b, z + (a if s else 0), 'dark_oak_planks' if a == 0 and b >= 0 or b == 0 and a == 1 else 'smooth_quartz')
    for y in (6, 11): [f.box(x, y, z, x, y + 1, z, 'leaded_glass') for x, z in ((4, 0), (4, 8), (0, 4), (8, 4))]
    for x, z in ((4, 4),): f.put(x, 13, z, 'lantern[hanging=true]'); f.put(x, 25, z, 'lantern[hanging=true]'); f.put(x, 33, z, 'lantern[hanging=true]')
    f.box(1, 27, 1, 7, 33, 7, 'air'); f.box(0, 34, 0, 8, 34, 8, 'stone_bricks'); f.box(1, 34, 1, 7, 34, 7, 'oak_frame[axis=@w]'); f.put(4, 33, 4, 'bell[attachment=ceiling,facing=@out]'); [f.put(x, 33, z, 'lantern[hanging=true]') for x, z in ((2, 2), (6, 6))]
    for x, z in ((0, 4), (8, 4), (4, 0), (4, 8)):
        for i in range(-3, 4): (x, z, i) != (4, 0, 0) and f.put(*((x, 27, z + i) if z == 4 else (x + i, 27, z)), 'road_cobble_wall')
    for t in range(6): f.box(-1 + t, 35 + 3 * t, -1 + t, 9 - t, 37 + 3 * t, 9 - t, 'slate_shingle'); t < 4 and f.box(t + 1, 35 + 3 * t, t + 1, 7 - t, 37 + 3 * t, 7 - t, 'air')
    f.box(4, 53, 4, 4, 55, 4, 'road_cobble_wall'); f.put(4, 56, 4, 'brass_lamp'); [f.put(x, 1, z, m) for x, z, m in ((1, 7, 'barrel[facing=up]'), (2, 7, 'hay_block'), (1, 1, 'spruce_stairs[facing=@left]'))]


def fields(g, F_):
    """Three beds with water in the middle. Whoever needs wheat takes it and plants again."""
    f = F_(17, 33, 'south')
    for x in range(0, 15):
        for z in range(0, 13):
            if x in (0, 14) or z in (0, 12): f.put(x, 1, z, 'spruce_fence' if not (z == 12 and x in (6, 7, 8)) else 'air'); continue
            if x % 5 == 0: f.put(x, 0, z, 'dirt_path'); continue
            if x % 5 == 2 and z in (3, 9): f.put(x, 0, z, 'water'); f.put(x, 1, z, 'lily_pad'); continue
            f.put(x, 0, z, 'farmland[moisture=7]'); f.put(x, 1, z, ('wheat[age=7]', 'carrots[age=7]', 'wheat[age=5]')[x // 5])
    for x in (0, 14): f.put(x, 2, 0, 'lantern'); f.put(x, 2, 12, 'lantern')
    f.put(7, 1, 12, 'spruce_fence_gate[facing=@out]'); f.put(6, 1, 12, 'spruce_fence'); f.put(8, 1, 12, 'spruce_fence'); f.mark('sign:Everybody may harvest here.', 9, 1, 13)


def mill(g, F_):
    """A stream falls onto a water wheel. The shaft beside it points up: whoever has a Millstone puts it on top."""
    f = F_(-33, 35, 'south'); f.box(0, -4, 0, 23, -1, 14, 'dirt'); f.box(0, 0, 0, 23, 0, 14, LAWN)
    f.box(0, 0, 4, 5, 8, 9, 'stone_bricks'); f.box(0, 6, 5, 6, 8, 8, 'stone_bricks'); f.box(0, 7, 6, 6, 8, 7, 'water'); f.box(0, 8, 6, 6, 8, 7, 'air'); f.box(0, 8, 5, 6, 8, 5, 'road_cobble_wall'); f.box(0, 8, 8, 6, 8, 8, 'road_cobble_wall')
    for x, y, z in ((1, 9, 5), (3, 9, 8)): f.put(x, y, z, 'lantern')
    f.box(6, -3, 4, 16, 0, 9, 'stone_bricks'); f.box(7, -2, 5, 15, 0, 8, 'water'); f.box(7, 0, 5, 15, 0, 8, 'air'); f.box(7, -1, 5, 15, -1, 8, 'water')
    f.box(7, 0, 6, 7, 7, 7, 'water[level=8]')
    # the wheel turns on an axle that runs towards the way, there a gearbox leads it upwards
    f.put(8, 2, 6, 'create:water_wheel[facing=@out]'); f.box(8, 2, 4, 8, 2, 5, 'create:shaft[axis=@d]'); f.put(8, 2, 3, 'create:gearbox[axis=@w]'); f.put(8, 1, 3, 'stone_bricks'); f.put(8, 1, 4, 'oak_fence')
    f.box(6, 1, 1, 10, 1, 3, 'spruce_slab[type=bottom]'); f.put(8, 1, 3, 'stone_bricks'); f.put(6, 1, 4, 'lantern'); f.mark('sign:Put your Millstone on top of this box.', 10, 1, 4); f.mark('point:mill', 8, 1, 0)
    f.box(17, 0, 3, 23, 0, 11, 'spruce_planks'); f.box(17, 1, 3, 23, 4, 11, 'limewash'); f.box(18, 1, 4, 22, 4, 10, 'air')
    for x in (17, 23):
        for z in (3, 11): f.box(x, 1, z, x, 4, z, 'oak_frame[axis=y]')
    f.box(17, 5, 3, 23, 5, 3, 'oak_frame[axis=@w]'); f.box(17, 5, 11, 23, 5, 11, 'oak_frame[axis=@w]'); f.box(19, 1, 3, 21, 3, 3, 'air'); gable(f, 17, 23, 3, 11, 5, 'd', 'reed_thatch', 'limewash'); f.put(20, 4, 7, 'lantern[hanging=true]'); f.box(18, 5, 7, 22, 5, 7, 'oak_frame[axis=@w]')
    f.box(22, 1, 8, 22, 2, 9, 'barrel[facing=@left]'); f.put(22, 1, 5, 'hay_block'); f.put(22, 1, 10, 'chest[facing=@out]'); f.box(18, 1, 10, 19, 1, 10, 'hay_block')


def cane_garden(g):
    """Two rows of Sugar Cane along a ditch on the lawn by the mill. Drawn last: in worlds that stand already only these cells are new. The lowest pieces come back, see Changes.regrow."""
    for i in range(6):
        x = i - 23 + C; g.set(x, G - 1, 23 + C, 'dirt'); g.set(x, G, 23 + C, 'water')
        for z in (22, 24): g.box(x, G + 1, z + C, x, G + 2 + (i * 5 + z) % 3 // 2, z + C, 'sugar_cane'); g.mark('find:sugar_cane', x, G + 1, z + C)
    g.mark('point:cane_garden', C - 21, G + 1, C + 21); g.mark('sign:Sugar Cane. Take what you need, it grows back.', C - 17, G + 1, C + 21)


# --- the building of the boss -----------------------------------------------------------------------------------------
@build('giants_rest', (131, 92, 131), front='north', base=(65, 4, 65))
def giants_rest(g):
    """A round square of old road stones on top of a hill. One sees its stones from the town."""
    c, y0, top = 65, 4, 18; X, Z = np.meshgrid(np.arange(131), np.arange(131), indexing='ij'); d = np.hypot(X - c, Z - c); t = np.clip((62 + g.noise(X, Z, 13, 2) * 4 - d) / 30, 0, 1); h = np.floor(y0 + (top - y0) * t * t * (3 - 2 * t) + .5); h[d < 33] = top; H = h[:, None, :]; D = d[:, None, :]; on = D < 63
    g.where(0, 0, 0, 130, top, 130, lambda A, Y, B: on & (Y < H), 'dirt'); g.where(0, 0, 0, 130, top, 130, lambda A, Y, B: on & (Y == H), LAWN); g.where(0, y0 + 1, 0, 130, top + 24, 130, lambda A, Y, B: (D < 62) & (Y > H), 'air')
    rocky = (g.noise(X, Z, 6, 9) > .45)[:, None, :]; g.where(0, y0, 0, 130, top, 130, lambda A, Y, B: on & rocky & (Y == H) & (D > 34) & (H > y0), ROCK)
    # the square: rings of kerb and cobble, and the tracks of a thousand carts
    g.disc(c, top, c, 28, PAVE); [g.ring(c, top, c, r, m, t=w) for r, m, w in ((28, 'road_kerb', 1.4), (21, 'kept_road', 1), (18, 'kept_road', 1), (12, 'valley_brick', 1), (7, 'road_kerb', 1))]
    for a in range(0, 360, 40):
        for r in range(8, 27): x, z = c + round(r * math.cos(math.radians(a + 10))), c + round(r * math.sin(math.radians(a + 10))); g.set(x, top, z, 'limewash')
    g.disc(c, top, c, 5, 'stone_bricks'); g.disc(c, top + 1, c, 3, 'stone_brick_slab[type=bottom]'); g.disc(c, top + 1, c, 1.6, 'road_kerb'); g.mark('altar', c, top + 2, c)
    for k, a in enumerate((20, 52, 128, 160, 200, 232, 308, 340)):                # standing stones, each a milestone as high as a house
        x, z = c + round(31 * math.cos(math.radians(a))), c + round(31 * math.sin(math.radians(a))); n = 12 + k * 5 % 9; w = 2 if k % 2 else 3
        for j in range(-3, n): r = w - (j > n - 3) - .3; g.box(round(x - r), top + j, round(z - 1.4), round(x + r), top + j, round(z + 1.4), RUBBLE)
        g.box(x - 1, top + n - 4, z - 2, x + 1, top + n - 4, z - 2, 'limewash'); g.set(x, top + n, z, 'campfire[lit=true]') if k % 2 else g.box(x - 1, top + n, z - 1, x + 1, top + n, z + 1, 'moss_carpet')
    # behind it the old portal. One side still stands, the other has come down. One sees it from the town
    pz = c + 36
    for y in range(top - 3, top + 57):
        w = 4 if y < top + 3 or y % 14 < 2 else 3; g.box(c - 13 - w, y, pz - w, c - 13 + w, y, pz + w, 'road_kerb' if y % 14 < 2 and y > top + 3 else RUBBLE)
        if y < top + 31 - g.rng.random() * 2: g.box(c + 13 - w, y, pz - w, c + 13 + w, y, pz + w, 'road_kerb' if y % 14 < 2 and y > top + 3 else RUBBLE)
    for t in range(0, 82, 2):                                                       # what is left of the arch
        a = math.radians(180 - t); x, y = c + round(13 * math.cos(a)), top + 54 + round(11 * math.sin(a)); g.box(x - 2, y - 2, pz - 3, x + 2, y + 2, pz + 3, RUBBLE); g.box(x, y + 3, pz - 1, x, y + 3, pz + 1, 'moss_block') if t % 6 == 0 else None
    g.set(c - 13, top + 57, pz, 'campfire[lit=true]')
    for x, z, r in ((c + 6, pz - 7, 2.6), (c + 19, pz - 6, 2), (c + 21, pz + 1, 2.4), (c + 7, pz + 7, 2.2)): g.rocks(x, top + 1, z, r, RUBBLE)
    for x in (c - 7, c + 7): g.set(x, top + 1, pz - 2, 'road_cobble_wall'); g.set(x, top + 2, pz - 2, 'lantern')
    g.box(c - 6, top, pz - 3, c + 6, top, pz + 3, 'stone_bricks'); g.box(c - 5, top + 1, pz - 3, c + 5, top + 8, pz + 3, 'air'); g.mark('portal_place', c, top + 1, pz)
    # the way up, from the town side
    steps = [(k, y0 + min(top - y0, max(0, (k - 4) * .5))) for k in range(0, 38)]
    for k, y in steps:
        q = math.floor(y); g.box(c - 4, y0 - 2, k, c + 4, q - 1, k, COB); g.box(c - 3, q, k, c + 3, q, k, PAVE); g.box(c - 4, q + 1, k, c + 4, top + 8, k, 'air'); [g.set(x, q, k, 'road_kerb') for x in (c - 4, c + 4)]
        if y % 1: g.box(c - 3, q + 1, k, c + 3, q + 1, k, 'road_cobble_slab[type=bottom]')
        for s in (-1, 1):
            x = c + s * 5; z = k
            if k % 7 == 3: g.box(x, y0 - 2, z, x, q + 2, z, 'stone_bricks'); g.set(x, q + 3, z, 'brass_lamp')
    for a in (75, 105, 255, 285): x, z = c + round(25 * math.cos(math.radians(a))), c + round(25 * math.sin(math.radians(a))); lamp_post(g, x, top, z)
    for a in (0, 180): x, z = c + round(27 * math.cos(math.radians(a))), c; lamp_post(g, x, top, z)
    for x, z, k, n in ((24, 40, 'oak', 9), (104, 36, 'oak', 10), (18, 84, 'birch', 9), (110, 88, 'oak', 11), (40, 112, 'oak', 9), (92, 114, 'birch', 9)): g.tree(x, int(h[x, z]) + 1, z, k, n)


# --- the small places -------------------------------------------------------------------------------------------------
@build('barley_farm', (79, 40, 69), base=(39, 6, 34))
def barley_farm(g):
    """Hettie's farm: a house, a barn, a windmill and a lot of wheat."""
    y = 6; g.where(0, 2, 0, 78, 5, 68, lambda X, Y, Z: np.hypot((X - 39) / 1.14, Z - 34) < 33, 'dirt'); g.where(0, y, 0, 78, y, 68, lambda X, Y, Z: np.hypot((X - 39) / 1.14, Z - 34) < 33, LAWN); g.where(0, y + 1, 0, 78, y + 30, 68, lambda X, Y, Z: np.hypot((X - 39) / 1.14, Z - 34) < 33, 'air')
    g.path([(39, y, 68), (39, y, 36), (24, y, 30)], LANE, 3); g.path([(39, y, 36), (56, y, 30)], LANE, 3); g.path([(39, y, 36), (39, y, 22)], LANE, 3)
    house(F(g, 34, y, 20, 'south'), 11, 9, 'plain', n=2, roof='reed_thatch', doors='warped', shutter='warped', seed=20, bed='yellow'); g.mark('npc:hettie', 41, y + 1, 24)
    windmill(g, 62, y, 18)
    for x0, z0, w, d in ((8, 34, 20, 14), (46, 38, 22, 14), (14, 51, 20, 9)):       # the fields
        for x in range(x0, x0 + w):
            for z in range(z0, z0 + d):
                if x in (x0, x0 + w - 1) or z in (z0, z0 + d - 1): g.soft(x, y + 1, z, 'spruce_fence') if g.get(x, y, z) not in ('dirt_path', 'coarse_dirt', 'gravel') else None; continue
                if (x - x0) % 9 == 4: g.set(x, y, z, 'water'); continue
                g.set(x, y, z, 'farmland[moisture=7]'); g.set(x, y + 1, z, 'wheat[age=7]' if (x * 7 + z * 3) % 11 else 'wheat[age=4]')
        g.box(x0 + w // 2 - 1, y + 1, z0, x0 + w // 2, y + 1, z0, 'air')
    x0, z0 = 47, 54; [g.set(x, y + 1, z, 'spruce_fence') for x in range(x0, x0 + 11) for z in range(z0, z0 + 8) if x in (x0, x0 + 10) or z in (z0, z0 + 7)]; g.box(x0 + 1, y, z0 + 1, x0 + 9, y, z0 + 6, 'farmland[moisture=7]'); g.box(x0 + 5, y, z0 + 1, x0 + 5, y, z0 + 6, 'water'); g.set(x0, y + 1, z0 + 3, 'spruce_fence_gate[facing=west]'); g.mark('sign:Your field.', x0 - 1, y + 1, z0 + 5)
    f = F(g, 9, y, 28, 'south'); f.box(0, 0, 0, 13, 0, 9, 'road_cobble'); f.box(0, 1, 0, 13, 7, 9, BOARDS); f.box(1, 1, 1, 12, 7, 8, 'air'); f.box(5, 1, 0, 8, 5, 0, 'air'); [f.box(a, 1, b, a, 7, b, 'oak_frame[axis=y]') for a in (0, 4, 9, 13) for b in (0, 9)]; gable(f, 0, 13, 0, 9, 7, 'w', 'reed_thatch', BOARDS, steep=True)
    for a, b, k in ((1, 8, 5), (3, 8, 4), (11, 8, 5), (12, 6, 3), (1, 5, 2)): f.box(a, 1, b, a, k, b, 'hay_block[axis=y]')
    f.put(6, 1, 8, 'chest[facing=@out]'); f.mark('extra:events:tenth_sack', 6, 1, 8); [f.put(a, 6, 4, 'lantern[hanging=true]') for a in (4, 9)]; f.box(1, 7, 4, 12, 7, 4, 'oak_frame[axis=@w]')
    for x, z in ((18, 41), (57, 45), (24, 55)): g.set(x, y + 1, z, 'spruce_fence'); g.set(x, y + 2, z, 'hay_block'); g.set(x, y + 3, z, 'carved_pumpkin[facing=south]'); g.set(x - 1, y + 2, z, 'spruce_fence'); g.set(x + 1, y + 2, z, 'spruce_fence'); g.set(x, y, z, 'dirt')
    for x, z in ((36, 34), (42, 42), (36, 52), (42, 60), (28, 26), (52, 28)): lamp_post(g, x, y, z, 'lantern')
    for x, z in ((30, 14), (52, 12), (71, 32), (6, 30)): g.tree(x, y + 1, z, 'oak', 9)
    for x, z in ((44, 32), (47, 30)): g.cone(x, y + 1, z, 1.6, 3, 'hay_block')
    for x, z in ((16, 38), (22, 44), (52, 42), (62, 46), (44, 36), (28, 54)): g.mark('foe:tattler', x, y + 1, z)
    g.mark('foe:scarecrow', 60, y + 1, 42); trim(g, y, 6, 4)


@prefab('pond', (47, 24, 47), base=(23, 6, 23))
def pond(g):
    """A pond as square as a table. Nobody knows who dug it."""
    y = 6; g.where(0, 1, 0, 46, y, 46, lambda X, Y, Z: np.maximum(abs(X - 23), abs(Z - 23)) < 16, 'dirt'); g.where(0, y, 0, 46, y, 46, lambda X, Y, Z: np.maximum(abs(X - 23), abs(Z - 23)) < 16, LAWN); g.box(6, y + 1, 6, 40, y + 14, 40, 'air')
    g.box(11, 1, 11, 35, y, 35, 'road_kerb'); g.box(12, 2, 12, 34, y - 1, 34, 'water'); g.box(12, y, 12, 34, y, 34, 'air'); g.box(12, 1, 12, 34, 1, 34, mix(('gravel', 3), ('clay', 2), ('sand', 1)))
    for k in range(14): x, z = 13 + k * 7 % 21, 13 + k * 11 % 21; g.set(x, y, z, 'lily_pad') if k % 3 else g.box(x, 2, z, x, 3 + k % 2, z, 'kelp_plant')
    g.box(21, y, 27, 25, y, 40, 'spruce_planks'); [g.box(x, 2, z, x, y, z, 'spruce_log[axis=y]') for x in (21, 25) for z in (27, 33)]; [g.set(x, y + 1, 27, 'spruce_fence') for x in (21, 25)]; [g.set(x, y + 2, 27, 'lantern') for x in (21, 25)]
    g.set(22, y + 1, 31, 'barrel[facing=up]'); g.set(24, y + 1, 28, 'spruce_stairs[facing=south]'); g.set(22, y + 1, 28, 'spruce_stairs[facing=south]'); g.set(25, y + 1, 32, 'chest[facing=west]'); g.mark('chest', 25, y + 1, 32)
    for x, z in ((8, 13), (8, 15), (9, 30), (37, 12), (38, 14), (36, 9), (13, 9), (31, 9)): g.box(x, y + 1, z, x, y + 2 + (x + z) % 2, z, 'sugar_cane')
    for x, z in ((10, 14), (10, 13), (10, 15), (10, 30)): g.set(x, y, z, 'water')
    for x, z, k, n in ((8, 36, 'willow', 11), (38, 36, 'willow', 10), (38, 22, 'oak', 8), (9, 22, 'birch', 9)): g.tree(x, y + 1, z, k, n)
    g.mark('foe:reed_heron', 32, y + 1, 9); g.mark('foe:reed_heron', 15, y + 1, 9); trim(g, y, 3, 2); g.box(19, y, 41, 27, y, 46, 'dirt_path')


def ruin(g, c, y, r, top, seed, slope):
    """The upper end of a tower that has lost a corner."""
    n = np.random.default_rng(seed).random((2 * c + 1, 2 * c + 1)) * 3; g.where(0, y, 0, 2 * c, top, 2 * c, lambda X, Y, Z: (np.hypot(X - c, Z - c) > r) & (Y > top - np.maximum(0, (X - c) * slope[0] + (Z - c) * slope[1]) - n[:, None, :]), 'air')


def tower_ground(g, c, y, seed):
    blob(g, c, y, c, 11, TRODDEN, seed); [g.rocks(c + round(9 * math.cos(a)), y + 1, c + round(9 * math.sin(a)), 1.6, RUBBLE) for a in (.4, 2.2, 3.9)]


@prefab('watchtower_1', (29, 40, 29), base=(14, 4, 14))
def watchtower_1(g):
    """Broken at the top. The ladder inside still holds."""
    c, y = 14, 4; tower_ground(g, c, y, 7); g.tube(c, 1, c, 5, 27, RUBBLE); g.disc(c, y, c, 4, 'cobblestone'); ruin(g, c, 14, 3.9, 30, 3, (1.1, .5)); [g.ring(c, k, c, 5.2, 'valley_brick', t=.9) for k in (12,)]
    g.box(c - 1, y + 1, c + 4, c + 1, y + 3, c + 5, 'air'); [g.disc(c, y + k, c, 4, 'spruce_planks') for k in (9, 18)]; [g.set(c, y + k, c - 3, 'ladder[facing=south]') for k in range(1, 19)]; g.box(c, y + 1, c - 4, c, y + 18, c - 4, 'stone_bricks'); g.set(c + 2, y + 1, c - 1, 'lantern'); g.set(c + 2, y + 10, c + 1, 'lantern')
    g.mark('extra:firstmark:wrong_turn', c - 2, y + 19, c - 2)


@prefab('watchtower_2', (33, 48, 33), base=(16, 4, 16))
def watchtower_2(g):
    """Made of wood on a foot of stone. One side has burnt."""
    c, y = 16, 4; tower_ground(g, c, y, 5); g.box(c - 4, 1, c - 4, c + 4, y + 8, c + 4, RUBBLE); g.box(c - 3, y + 1, c - 3, c + 3, y + 8, c + 3, 'air'); g.box(c - 3, y, c - 3, c + 3, y, c + 3, 'cobblestone'); g.box(c - 1, y + 1, c + 4, c + 1, y + 3, c + 4, 'air')
    for x in (c - 4, c + 4):
        for z in (c - 4, c + 4): g.box(x, y + 9, z, x, y + 21, z, 'spruce_log[axis=y]')
    for k in (8, 15, 21): g.box(c - 5, y + k, c - 5, c + 5, y + k, c + 5, 'spruce_planks'); g.walls(c - 5, y + k + 1, c - 5, c + 5, y + k + 1, c + 5, 'spruce_fence')
    for k in range(1, 22): g.set(c + 3, y + k, c - 3, 'ladder[facing=south]'); g.set(c + 3, y + k, c - 4, 'spruce_log[axis=y]')
    g.box(c + 3, y + 22, c - 3, c + 3, y + 22, c - 3, 'air'); g.where(c - 6, y + 20, c - 6, c + 6, y + 24, c + 6, lambda X, Y, Z: (X - c) + (Z - c) > 6, 'air'); [g.box(x, y + 22, z, x, y + 25, z, 'spruce_log[axis=y]') for x, z in ((c - 5, c - 5), (c + 5, c - 5), (c - 5, c + 5))]
    for k in range(3): g.box(c - 6 + k, y + 26 + k, c - 6 + k, c + 6 - k, y + 26 + k, c - 6 + k, 'reed_thatch'); g.box(c - 6 + k, y + 26 + k, c - 6 + k, c - 6 + k, y + 26 + k, c + 4 - 2 * k, 'reed_thatch')
    g.set(c, y + 7, c, 'lantern[hanging=true]'); g.set(c - 3, y + 1, c - 3, 'hay_block'); g.set(c - 4, y + 9, c + 2, 'barrel[facing=up]'); g.mark('extra:firstmark:wrong_turn', c - 3, y + 22, c - 2)


@prefab('watchtower_3', (33, 50, 33), base=(16, 4, 16))
def watchtower_3(g):
    """Half of it has fallen down the hill. The other half has a very good view."""
    c, y = 16, 4; tower_ground(g, c, y, 3); g.tube(c, 1, c, 6, 35, RUBBLE); g.disc(c, y, c, 5, 'cobblestone')
    for k in (10, 20, 30): g.disc(c, y + k - 1, c, 5, 'spruce_planks')
    ruin(g, c, y + 11, 4.9, y + 40, 5, (0, 1.9)); g.where(0, y + 12, 0, 32, y + 36, 32, lambda X, Y, Z: (Z - c) * 2.4 + (Y - y - 12) > 13, 'air')
    for k in range(1, 31): g.set(c, y + k, c - 5, 'ladder[facing=south]')
    g.box(c - 1, y + 1, c + 5, c + 1, y + 3, c + 6, 'air'); [g.box(x, y + 1, c + 6, x, y + 4, c + 6, 'stone_bricks') for x in (c - 2, c + 2)]; [g.set(c + 2, y + k, c - 3, 'lantern') for k in (1, 10, 20)]; g.set(c - 3, y + 10, c - 2, 'barrel[facing=up]'); g.set(c - 3, y + 20, c - 2, 'hay_block'); g.cone(c + 2, y + 1, c + 11, 3, 3, RUBBLE); g.mark('extra:firstmark:wrong_turn', c - 3, y + 30, c - 3)


for name in LIGHTS: lit(name)
