"""Buildings of Firstmark and the land around it. Houses are drawn in a local frame: x to the right seen from the street, z away from it, y=0 the floor."""
import math, random, re
import numpy as np
from wk import *
from grid import solid
from wk import cur

LOST = 'inn_table guest_room inn_cellar nettie smithy map_shop market stables belfry half_done arch gate_marker gate_reed gate_west tower_1 tower_3 tower_5 tower_7 turnaround camp crossing nethercote waystation pond'.split()
def lost(place): return f'point:firstmark:lost_things:{LOST.index(place)}' if place in LOST else f'point:hidden_{place}'


WAY = ['north', 'east', 'south', 'west']
VEC = [(0, -1), (1, 0), (0, 1), (-1, 0)]
COB = mix(('road_cobble', 9), ('cobblestone', 2), ('andesite', 1), ('mossy_cobblestone', 1))
RUBBLE = mix(('stone_bricks', 5), ('road_cobble', 5), ('cracked_stone_bricks', 1), ('mossy_stone_bricks', 2), ('andesite', 1))
PAVE = mix(('road_cobble', 12), ('andesite', 2), ('gravel', 1), ('stone', 1))
LANE = mix(('dirt_path', 6), ('coarse_dirt', 3), ('gravel', 2))
LAWN = mix(('grass_block', 20), ('moss_block', 1), ('coarse_dirt', 1))
FLOWERS = ['poppy', 'dandelion', 'cornflower', 'oxeye_daisy', 'azure_bluet', 'red_tulip', 'orange_tulip', 'allium', 'short_grass', 'short_grass', 'reedmint']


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


# --- the house kit ----------------------------------------------------------------------------------------------------
MEANT = [('sunken_chapel', None, 'table', 'a step of the spiral stair'), ('museum_porch', None, 'loose:leaves', 'a branch of a tree'),
         ('nethercote', None, 'loose:wool', 'the ribbons of the maypole'), ('nethercote', (20, 14, -26, 34, 16, -10), 'edge', 'stair opening of the mill'), ('beanstalk', None, 'table', 'leaves one climbs on'),
         ('reed_crossing', None, 'loose:spruce_slab', 'a boat on the water'), ('square_pond', None, 'loose:spruce_slab', 'a boat on the water'), ('aqueduct_ruin', None, 'loose', 'broken ends'),
         ('city', (-24, 97, -24, 24, 122, 24), 'edge', 'the nine arms are there to walk out on, and to jump from into the pool; inside, the stair openings lie three blocks above the steps'),
         ('city', (-4, 66, -4, 4, 90, 4), 'edge', 'stair openings, three blocks above the steps'), ('city', (28, 66, -4, 34, 66, 4), 'edge', 'stair opening of the turret'), ('city', (74, 14, -84, 86, 16, -72), 'edge', 'stair opening of the mill')]
SLAB = 'spruce_slab[type=top]'
TABLE = 'table'
THINGS = {k: [(1, v)] for k, v in {
    'chest': 'chest[facing=%]', 'furnace': 'furnace[facing=%]', 'smoker': 'smoker[facing=%]', 'blast': 'blast_furnace[facing=%]', 'loom': 'loom[facing=%]', 'bench': 'crafting_table', 'wash': 'water_cauldron[level=3]',
    'lectern': 'lectern[facing=%]', 'chair': 'spruce_stairs[facing=^]', 'grind': 'grindstone[face=floor,facing=%]', 'anvil': 'anvil[facing=%]', 'maps': 'cartography_table', 'fletch': 'fletching_table', 'cutter': 'stonecutter[facing=%]',
    'compost': 'composter', 'hay': 'hay_block', 'jukebox': 'jukebox', 'note': 'note_block', 'pot': 'decorated_pot[facing=%]', 'barrel': 'barrel[facing=up]', 'books': 'bookshelf', 'pumpkin': 'pumpkin', 'bees': 'beehive[facing=%]', 'melon': 'melon'}.items()} | {
    'shelf': [(1, 'bookshelf'), (2, 'bookshelf')], 'barrels': [(1, 'barrel[facing=%]'), (2, 'barrel[facing=%]')], 'plant': [(1, TABLE), (2, 'potted_fern')], 'poppy': [(1, TABLE), (2, 'potted_poppy')], 'tulip': [(1, TABLE), (2, 'potted_orange_tulip')],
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


def house(f, w, d, role='plain', n=2, base='road_cobble', wall='limewash', roof='slate_shingle', ridge='w', jetty=0, doors='spruce', shutter=None, dorm=0, awning=None, steep=False, balcony=False, green=False, frame='oak_frame', rug='red_carpet', bed='red', who=None, seed=0, chim=True, hipped=False, over=1):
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
    if who: f.mark(f'npc:{who}', dx - 1, 1, 2)
    return peak


# --- streets and plots ------------------------------------------------------------------------------------------------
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


def level(h, y): return int(math.floor(h * 2 + .5)) / 2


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
            g.set(x + i, y, z + j, 'farmland[moisture=7]'); g.set(x + i, y + 1, z + j, 'barley' if kind == 'barley' else r.choice(['carrots[age=7]', 'potatoes[age=7]', 'beetroots[age=3]', 'wheat[age=6]']) if i % 3 else 'carrots[age=5]')
    elif kind == 'flowers':
        for i, j in inner:
            if r.random() < .75: g.set(x + i, y + 1, z + j, r.choice(FLOWERS))
        g.set(x + w // 2, y + 1, z + d // 2, 'spruce_stairs[facing=north]')
    elif kind == 'orchard':
        small_tree(g, x + w // 2, y, z + d // 2, 4, r.choice(['oak', 'cherry', 'birch']), 2.2, seed); g.set(x + 1, y + 1, z + 1, 'hedge_plum_bush'); g.set(x + w - 2, y + 1, z + d - 2, 'barrel[facing=up]')
    elif kind == 'hens':
        g.set(x + 1, y + 1, z + 1, 'hay_block'); g.set(x + 2, y + 1, z + 1, 'spruce_slab[type=bottom]'); g.set(x + w - 2, y + 1, z + 1, 'composter')
        for i in range(1, 4): g.set(x + i, y + 2, z + 1, 'spruce_slab[type=bottom]')
        g.mark('mob:gate_goose:2', x + w // 2, y + 1, z + d // 2)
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
        g.mark('mob:gate_goose:2', x + w // 2, y + 1, z)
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


# --- the city ---------------------------------------------------------------------------------------------------------
C, G = 88, 16                              # centre of the grid, and its ground level
T = 14                                     # the square stands this high above the gates
SIZE = (2 * C + 1, 178, 2 * C + 1)
SLOTS = {w: (round(16.5 * math.cos(math.radians(a))), round(16.5 * math.sin(math.radians(a)))) for w, a in dict(false_heaven=22, last_migration=45, borrowed_moon=68, seventh_expedition=112, bone_orchard=135, sleeping_kingdom=158, buried_sun=195, museum=238, gateway=297, workshop=319, oak=341).items()}


def rise(x, z):
    """A hill with the square on top. The market has its own terrace half way down, Bell Rise in the north is the highest part."""
    r = math.hypot(x, z); clamp = lambda v: max(0, min(1, v)); h = T * clamp((72 - r) / 42) + 2 * clamp((-z - 16) / 22) * clamp((70 - r) / 24)
    w = clamp(1 - max(0, math.hypot((x + 2) / 1.5, z - 40) - 8) / 12); return h * (1 - w) + 9.5 * w


HOUSES = [  # role, w, d, near (x, z), then what makes it itself
    ('baker', 9, 9, (-14, 44), dict(base='valley_brick', awning='awning_red', dorm=1, who='pru')),
    ('cooper', 9, 10, (34, 20), dict(base='valley_brick', wall='valley_brick', roof='slate_shingle', ridge='d', doors='oak')),
    ('potter', 8, 8, (52, 14), dict(base='valley_brick', wall='orange_terracotta', roof='reed_thatch', doors='acacia', rug='orange_carpet')),
    ('weaver', 9, 9, (28, 30), dict(jetty=1, doors='warped', shutter='warped', rug='light_blue_carpet', dorm=2)),
    ('chandler', 7, 9, (54, -12), dict(ridge='d', jetty=1, doors='mangrove', shutter='mangrove', rug='yellow_carpet')),
    ('binder', 8, 10, (-36, -12), dict(n=3, jetty=1, ridge='d', base='stone_bricks', doors='dark_oak', shutter='dark_oak', bed='green')),
    ('herbs', 8, 8, (-40, 18), dict(roof='reed_thatch', green=True, doors='jungle', rug='green_carpet', bed='green')),
    ('cobbler', 7, 8, (-28, 26), dict(n=2, jetty=1, ridge='d', doors='crimson', shutter='crimson')),
    ('fiddler', 8, 8, (20, -42), dict(dorm=1, doors='cherry', shutter='cherry', rug='pink_carpet', bed='blue')),
    ('brewer', 10, 9, (24, 44), dict(base='valley_brick', wall='limewash', hipped=True, doors='oak', who=None)),
    ('tailor', 8, 9, (-26, 38), dict(n=3, jetty=1, awning='awning_blue', doors='birch', rug='magenta_carpet')),
    ('widow', 7, 7, (-54, 26), dict(n=1, roof='reed_thatch', green=True, doors='warped', rug='yellow_carpet', who='mrs_lark')),
    ('geese', 9, 7, (-40, 46), dict(n=1, roof='reed_thatch', wall='limewash', base='limewash', doors='oak', who='peg')),
    ('bees', 7, 7, (-24, 58), dict(n=1, base='limewash', roof='reed_thatch', doors='birch', rug='yellow_carpet', bed='yellow')),
    ('post', 10, 8, (12, -54), dict(base='valley_brick', hipped=True, doors='spruce', who='wilf')),
    ('watch', 8, 8, (-12, -56), dict(base='stone_bricks', wall='stone_bricks', roof='slate_shingle', n=2, doors='dark_oak', bed='brown')),
    ('painter', 8, 8, (40, -30), dict(wall=mix(('yellow_terracotta', 3), ('pink_terracotta', 2), ('light_blue_terracotta', 2), ('limewash', 2)), base='limewash', balcony=True, doors='crimson', shutter='warped', bed='light_blue', rug='cyan_carpet')),
    ('fish', 8, 7, (14, 58), dict(wall='light_blue_terracotta', base='road_cobble', doors='warped', awning='awning_blue', n=2)),
    ('joiner', 9, 9, (56, 28), dict(wall='spruce_planks', base='road_cobble', roof='slate_shingle', doors='oak', frame='oak_frame')),
    ('rich', 11, 10, (30, -46), dict(n=3, base='valley_brick', wall='valley_brick', hipped=True, doors='dark_oak', balcony=True, rug='purple_carpet', bed='blue')),
    ('lodge', 11, 9, (44, 40), dict(n=3, jetty=1, base='road_cobble', dorm=3, doors='spruce', bed='brown')),
    ('plain', 7, 8, (-56, 8), dict(ridge='d', steep=True, doors='mangrove', shutter='mangrove')),
    ('plain', 7, 8, (-56, -14), dict(ridge='d', steep=True, doors='warped', shutter='warped', seed=1)),
    ('plain', 8, 8, (-48, -34), dict(jetty=1, dorm=1, doors='birch', wall='yellow_terracotta', seed=2)),
    ('poor', 7, 7, (-34, -50), dict(n=1, base='limewash', roof='reed_thatch', doors='oak', seed=3)),
    ('plain', 9, 8, (0, 62), dict(base='valley_brick', wall='pink_terracotta', dorm=2, doors='cherry', seed=4)),
    ('poor', 6, 8, (60, -26), dict(n=2, ridge='d', wall='spruce_planks', roof='slate_shingle', doors='spruce', seed=5)),
    ('rich', 9, 9, (-24, -44), dict(n=2, balcony=True, base='stone_bricks', steep=True, ridge='d', doors='dark_oak', green=True, seed=6)),
    ('fiddler', 7, 8, (48, -44), dict(n=2, jetty=1, ridge='d', doors='acacia', wall='orange_terracotta', seed=7)),
]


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
    gable(f, 0, w - 1, 0, d - 1, top, 'd', 'slate_shingle', 'limewash', steep=True); f.mark('npc:osk', 1, 1, 5)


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


def school(f, w, d):
    """One room, twelve desks, and a roof that somebody should look at."""
    shell(f, w, d, 1, 'valley_brick', 'limewash', H=5); door(f, w // 2, 0, 0, 'oak')
    for p in bays(d, 2): window(f, 'left', p, 0, w, d, box=False); window(f, 'right', p, 0, w, d, box=False)
    for p in (1, w - 3): window(f, 'front', p, 0, w, d)
    for z in range(3, d - 4, 2):
        for x in [i for i in range(2, w - 2) if i != w // 2 and i % 2 == 0]: f.put(x, 1, z + 1, TABLE); f.put(x, 1, z, 'spruce_stairs[facing=@out]')
    f.box(2, 2, d - 1, w - 3, 3, d - 1, 'black_concrete'); f.put(w // 2, 1, d - 2, 'lectern[facing=@out]'); f.put(1, 1, d - 2, 'bookshelf'); f.put(1, 2, d - 2, 'bookshelf'); f.put(w - 2, 1, d - 2, 'potted_oak_sapling')
    for z in (4, d - 5): f.box(1, 5, z, w - 2, 5, z, 'oak_frame[axis=@w]'); f.put(w // 2, 4, z, 'lantern[hanging=true]')
    top = gable(f, 0, w - 1, 0, d - 1, 5, 'd', 'slate_shingle', 'limewash'); f.box(w // 2 - 1, top, 1, w // 2 + 1, top + 1, 3, 'limewash'); f.box(w // 2, top + 2, 2, w // 2, top + 2, 2, 'slate_shingle')
    f.mark('npc:miss_aldous', w // 2 - 1, 1, d - 3); f.mark('point:school', w // 2, 1, 2)


def quiet_house(f, w, d):
    """The dead of Firstmark, whose stones are getting hard to read."""
    c = 9; shell(f, c, 12, 1, 'road_cobble', 'limewash', H=6); door(f, 4, 0, 0, 'dark_oak')
    for z in (3, 6, 9):
        for x in (0, c - 1): f.box(x, 2, z, x, 4, z, 'leaded_glass')
    for z in range(3, 9, 2):
        for x in (1, 2, 6, 7): f.put(x, 1, z, 'dark_oak_stairs[facing=@out]')
    f.box(3, 1, 10, 5, 1, 10, TABLE); f.put(4, 2, 10, 'candle[candles=4,lit=true]'); f.put(3, 2, 10, 'potted_oxeye_daisy'); f.put(5, 2, 10, 'potted_oxeye_daisy'); f.box(3, 2, 11, 5, 4, 11, 'leaded_glass')
    f.box(1, 6, 5, 7, 6, 5, 'oak_frame[axis=@w]'); f.put(4, 5, 5, 'lantern[hanging=true]'); gable(f, 0, c - 1, 0, 11, 6, 'd', 'slate_shingle', 'limewash', steep=True)
    f.box(c, -4, 0, w - 1, -1, d - 1, 'dirt'); f.box(c, 0, 0, w - 1, 0, d - 1, LAWN); f.box(c, 1, 0, w - 1, 9, d - 1, 'air')
    for i, (x, z) in enumerate([(x, z) for z in range(2, d - 1, 3) for x in range(c + 1, w - 1, 2)]): f.put(x, 1, z, 'grave_worn'); f.put(x, 0, z - 1, 'coarse_dirt'); (i % 3 == 0) and f.put(x, 1, z - 1, 'poppy')
    for x in range(c, w): f.put(x, 1, d - 1, 'clipped_hedge'); (x != c + 2) and f.put(x, 1, 0, 'clipped_hedge')
    for z in range(d): f.put(w - 1, 1, z, 'clipped_hedge')
    f.mark('npc:old_tobit', c + 2, 1, 1); f.mark('point:graves', c + 2, 1, 1)


def baths(f, w, d):
    shell(f, w, d, 1, 'valley_brick', 'valley_brick', H=5, floor='smooth_stone'); door(f, w // 2, 0, 0, 'warped')
    f.box(3, 0, 4, w - 4, 0, d - 4, 'smooth_quartz'); f.box(3, -1, 4, w - 4, -1, d - 4, 'cyan_terracotta'); f.box(3, 0, 4, w - 4, 0, d - 4, 'water')
    for x in (2, w - 3):
        for z in (3, d - 3): f.box(x, 1, z, x, 4, z, 'limewash')
    for p in bays(d, 1, 3): window(f, 'left', p, 1, w, d, wide=1, box=False); window(f, 'right', p, 1, w, d, wide=1, box=False)
    for x in range(1, w - 1, 2): f.put(x, 1, d - 2, 'spruce_stairs[facing=@in]')
    f.put(1, 1, 1, 'white_wool'); f.put(w - 2, 1, 1, 'water_cauldron[level=3]'); f.box(1, 5, d // 2, w - 2, 5, d // 2, 'oak_frame[axis=@w]'); f.put(w // 2, 4, d // 2, 'lantern[hanging=true]'); f.put(2, 4, 2, 'air')
    hip(f, 0, w - 1, 0, d - 1, 5, 'slate_shingle'); chimney(f, w - 3, d, -2, 11)


def half_done(f, w, d):
    """Left for the smith. Nobody knows which smith."""
    f.box(0, -5, 0, w - 1, -1, d - 1, COB); f.box(0, 0, 0, w - 1, 0, d - 1, 'spruce_planks'); f.box(0, 1, 0, w - 1, 12, d - 1, 'air')
    for x in (0, w // 2, w - 1):
        for z in (0, d - 1): f.box(x, 1, z, x, 7, z, 'oak_frame[axis=y]')
    for z in (0, d - 1): f.box(0, 4, z, w - 1, 4, z, 'oak_frame[axis=@w]')
    f.box(0, 8, d - 1, w - 1, 8, d - 1, 'oak_frame[axis=@w]'); f.box(1, 1, d - 1, w - 2, 3, d - 1, 'valley_brick'); f.box(0, 1, 1, 0, 2, d - 2, 'valley_brick'); f.box(w - 1, 1, 3, w - 1, 1, d - 2, 'valley_brick')
    for x in range(1, w - 1): f.put(x, 4, d - 2, 'spruce_planks')
    for y in (1, 2, 3, 4, 5, 6): f.put(w - 2, y, 1, 'scaffolding[distance=0]')
    f.put(2, 1, 2, 'crafting_table'); f.put(3, 1, 2, 'valley_brick'); f.put(3, 2, 2, 'valley_brick_slab[type=bottom]'); f.put(4, 1, 4, 'stonecutter[facing=@out]'); f.put(1, 1, d - 2, 'barrel[facing=up]'); f.put(w // 2, 1, 3, 'lantern'); f.mark(lost('half_done'), 5, 1, 2)


def paper_wall_house(f, w, d):
    house(f, w, d, 'plain', 2, 'road_cobble', 'limewash', 'slate_shingle', 'd', doors='oak', seed=9, bed='white'); f.mark('npc:una_reed', w // 2 + 1, 1, -1)


SPECIAL = [(quiet_house, 16, 13, (48, -40)), (narrow, 3, 9, (-24, 30)), (crooked, 10, 10, (44, 26)), (school, 11, 13, (36, -52)), (baths, 11, 11, (-46, 34)), (half_done, 9, 9, (58, 4)), (paper_wall_house, 8, 8, (-62, 8))]


def plan_city():
    p = Plan(C, 70, 5); p.square = p.r <= 20 + 1.2 * np.sin(4 * np.arctan2(p.z, p.x)); p.street |= p.square
    p.way([(0, -18), (0, -32), (2, -40), (5, -52), (0, -64), (0, -84)], 5); p.way([(0, 18), (0, 32), (-2, 40), (3, 50), (0, 64), (0, 84)], 5)
    p.way([(-18, 0), (-32, 0), (-40, 2), (-52, -2), (-64, 0), (-84, 0)], 5); p.way([(17, 8), (26, 12), (40, 10), (52, 4), (62, 0), (74, 0)], 3.4)
    a = np.linspace(0, 2 * math.pi, 40); rr = 51 + 1.6 * np.sin(3 * a) + 1.2 * np.sin(5 * a + 1); p.way(list(zip(rr * np.cos(a), rr * np.sin(a))), 4)
    for deg, r0, r1, bend in ((-51, 19, 50, 0), (130, 19, 50, -5), (38, 24, 50, 4), (205, 40, 50, 0), (24, 51, 70, 3), (66, 51, 70, -3), (112, 51, 70, 3), (155, 51, 70, 3), (208, 51, 70, -3), (246, 51, 70, 3), (296, 51, 70, -2), (335, 51, 70, 3)):
        t = math.radians(deg); q = [(r * math.cos(t) - math.sin(t) * bend * math.sin((r - r0) / (r1 - r0) * math.pi), r * math.sin(t) + math.cos(t) * bend * math.sin((r - r0) / (r1 - r0) * math.pi)) for r in np.linspace(r0, r1, 6)]; p.way(q, 2.6)
    p.street |= np.hypot((p.x + 2) / 1.5, p.z - 40) <= 9                      # market place
    for x0, x1, z0, z1 in ((-32, -8, -24, -18), (-23, -18, 8, 21), (18, 23, -26, 4)): p.street[p.rect(x0, x1, z0, z1)] = True
    for x0, x1, z0, z1 in ((-7, 7, -31, -22), (-7, 7, 22, 31), (-31, -22, -7, 7)): p.full[p.rect(x0, x1, z0, z1)] = True          # the feet of the First Mark, streets run through them
    p.full[p.rect(-88, -14, -17, -9)] = True; p.street[p.rect(-66, -30, -14, -12)] = True                                   # under the aqueduct
    # hand-placed: inn, smithy, map shop, bell, stables, gatehouses, arch
    for r in ((-33, -7, -36, -22, T + 1), (24, 43, -26, -9, T), (-36, -24, 9, 20, T), (11, 19, -34, -26, T + 2), (17, 33, 22, 34, T - 1), (21, 37, -8, 8, T), (-9, 9, -88, -69, 0), (-9, 9, 69, 88, 0), (-88, -69, -9, 9, 0), (69, 88, -7, 7, 0)): p.street[p.rect(*r[:4])] &= (r[4] == 0); p.reserve(*r)
    p.homes = []
    for fn, w, d, near in SPECIAL: q = p.place(w, d, near); q and p.homes.append((fn, w, d, q, None))
    for i, (role, w, d, near, o) in enumerate(HOUSES): q = p.place(w, d, near); q and p.homes.append((role, w, d, q, dict(seed=i) | o))
    kinds = ['veg', 'flowers', 'orchard', 'laundry', 'barley', 'bees', 'swing', 'hens', 'veg', 'pond', 'wood', 'flowers']; p.gardens = []
    for i in range(46):
        t = i * 2.4; q = p.plot(8 - i % 2, 7 - i % 3 % 2, ((36 if i % 4 == 0 else 61) * math.cos(t), (36 if i % 4 == 0 else 61) * math.sin(t))); q and (p.gardens.append((*q, 8 - i % 2, 7 - i % 3 % 2, kinds[i % 12], i)), p.pads.append((q[0], q[0] + 7 - i % 2, q[1], q[1] + 6 - i % 3 % 2, round(rise(q[0] + 4, q[1] + 3)))))
    return p


def ground_of(p, rise):
    """Heights of the ground: slopes in steps of half a block on streets, whole blocks elsewhere, flat under houses."""
    h = np.vectorize(rise)(p.x, p.z).astype(float); base = h.copy()
    for k, (x0, x1, z0, z1, lv) in enumerate(p.pads):
        if lv is None:
            q = next(q for q in p.homes if q[3][3][:2] == (x0, z0)); f = q[3]; i = WAY.index(f[2]); R, O = VEC[(i + 3) % 4], VEC[i]; m = q[1] // 2; lv = round(rise(f[0] + R[0] * m + O[0], f[1] + R[1] * m + O[1])); p.pads[k] = (x0, x1, z0, z1, lv)
        dist = np.maximum(np.maximum(x0 - p.x, p.x - x1), np.maximum(z0 - p.z, p.z - z1)).clip(0); t = (dist / 4).clip(0, 1); h = np.where((dist < 4) & ~p.street, lv * (1 - t) + h * t, h)
    return np.where(p.street, np.floor(base * 2 + .5) / 2, np.floor(h + .5))


CITY = {}


@build('city', size=SIZE, base=(C, G, C))
def city(g):
    p = plan_city(); h = ground_of(p, rise); CITY.update(plan=p, h=h, g=g); X = Z = lambda v: v + C; rnd = random.Random(3)
    lv = lambda x, z: int(h[x + C, z + C])                                     # the block one stands on
    F_ = lambda x, y, z, front: F(g, X(x), G + y, Z(z), front)
    H = np.where(p.r < 80, np.floor(h), 0)[:, None, :]; S, Q = p.street[:, None, :], p.square[:, None, :]; half = ((h % 1 > 0) & (p.r < 80))[:, None, :]; r_, ax, az = p.r[:, None, :], abs(p.x)[:, None, :], abs(p.z)[:, None, :]; e = 2 * C
    low = np.floor(np.where(p.r < 80, h, 0)); low = np.minimum.reduce([low, *(np.roll(low, d, a) for d in (-1, 1) for a in (0, 1))])[:, None, :]; drop = H - low
    solid = (r_ <= 80) | S; stone = S & (Q | half | (ax < 12) | (az < 14) | (r_ > 48) & (r_ < 55)); every = (0, G - 4, 0, e, G + 34, e)
    g.where(*every, lambda X, Y, Z: solid & (Y < G + H), 'dirt'); g.where(*every, lambda X, Y, Z: solid & (drop > 1) & (Y < G + H) & (Y >= G + low), RUBBLE); g.where(0, G - 4, 0, e, G + 60, e, lambda X, Y, Z: (r_ <= 84) & (Y > G + H), 'air')
    for test, m in ((solid & ~S, LAWN), (S & ~stone, LANE), (stone, PAVE)): g.where(*every, lambda X, Y, Z: test & (Y == G + H), m)
    g.where(*every, lambda X, Y, Z: solid & ~S & (drop > 1) & (Y == G + H), 'stone_bricks')
    g.where(*every, lambda X, Y, Z: half & (Y == G + H + 1), 'road_cobble_slab[type=bottom]')
    outside(g, p); wall_ring(g, F_); square(g, F_, lv, p); inn(F_(-32, T + 1, -22, 'south')); smithy(F_(24, T, -25, 'west')); map_shop(F_(-24, T, 20, 'east')); bell_tower(F_(11, T + 2, -34, 'west')); market(g, F_, lv); stables(F_(17, T - 1, 22, 'west'))
    for fn, w, d, (x, z, front, rect), o in p.homes:
        y = next(q[4] for q in p.pads if q[:2] == (rect[0], rect[0] + rect[2] - 1) and q[2] == rect[1]); f = F_(x, y, z, front)
        house(f, w, d, fn, **o) if isinstance(fn, str) else fn(f, w, d)
    for x, z, w, d, kind, i in p.gardens: garden(g, X(x), G + lv(x + w // 2, z + d // 2), Z(z), w, d, kind, i)
    aqueduct(g, lv); first_mark(g)
    # what is left over: lamps along the streets, trees, barrels, flowers
    lamps, trees = [], []; near = np.zeros_like(p.street); s = p.street
    near[1:-1, 1:-1] = s[:-2, 1:-1] | s[2:, 1:-1] | s[1:-1, :-2] | s[1:-1, 2:]; free = ~s & ~p.full & (p.r < 70); order = list(zip(*np.nonzero(free))); rnd.shuffle(order)
    for i, j in order:
        x, z = i - C, j - C; y = G + lv(x, z)
        if near[i, j] and all((i - a) ** 2 + (j - b) ** 2 > 90 for a, b in lamps): lamp_post(g, i, y, j); lamps.append((i, j)); continue
        if not near[i, j] and all((i - a) ** 2 + (j - b) ** 2 > 60 for a, b in trees) and free[i - 2:i + 3, j - 2:j + 3].all(): small_tree(g, i, y, j, rnd.randint(4, 7), rnd.choice(['oak', 'oak', 'birch', 'cherry', 'spruce']), 2.3 + rnd.random(), i); trees.append((i, j)); continue
        k = rnd.random()
        if near[i, j] and k < .07: g.set(i, y + 1, j, rnd.choice(['barrel[facing=up]', 'composter', 'hay_block', 'barrel[facing=up]', 'spruce_slab[type=bottom]', 'water_cauldron[level=3]']))
        elif k < .24: g.set(i, y + 1, j, rnd.choice(FLOWERS))
        elif k < .26 and not near[i, j]: g.set(i, y + 1, j, 'clipped_hedge')
    path(g, h, [(x, 13 + (x + 27) / 2) for x in range(-27, -38, -1)], lambda x: ((x, -39), (x, -38))); rails(g, p, h)
    for i in range(1, 25):                                                      # places where lost and returned things turn up
        t = i * 2.39996; r = 24 + (i * 7) % 42; x, z = min(((a - C, b - C) for a, b in order[i::40]), key=lambda c: math.hypot(c[0] - r * math.cos(t), c[1] - r * math.sin(t))); g.mark(f'point:returned_{i}', X(x), G + lv(x, z) + 1, Z(z))
    square_lights(g); lights(g, 'city'); inn_front(F_(-32, T + 1, -22, 'south'))


def square_lights(g):
    """The middle of the square at night: lanterns on the First Stone and the signpost, eight lamps on chains from the crown of the First Mark, a lantern at every flower bed."""
    y = G + T; at = lambda x, h, z, m: g.set(C + x, y + h, C + z, m)
    for i, j in ((-1, -1), (-1, 1), (1, -1), (1, 1)): at(i, 2, j, 'lantern')
    for x, z, axis in ((6, 0, 'x'), (5, -1, 'z')): at(x, 4, z, f'oak_frame[axis={axis}]'); at(x, 3, z, 'lantern[hanging=true]')
    for x, z in ((-4, -4), (-4, 4), (4, -4), (4, 4), (-9, 0), (9, 0), (0, -9), (0, 9)):
        top = next((k for k in range(7, 60) if not g.free(C + x, y + k, C + z)), None)
        if top: at(x, 6, z, 'museum:gallery_lamp'); g.box(C + x, y + 7, C + z, C + x, y + top - 1, C + z, 'chain[axis=y]')
    for w, (x, z) in SLOTS.items():
        if w not in ('gateway', 'oak'): i, j = x - (2 if x > 0 else -2), z - (2 if z > 0 else -2); at(i, 1, j, 'road_cobble_wall'); at(i, 2, j, 'lantern')


# Where it was too dark by tools/light.py: the cell of the feet from the base cell, and what holds the lamp. h2: a lantern on two chains from the ceiling, n e s w: on an arm from that wall, p: a lamp post, i: glass set into the paving.
LIGHTS = {
    'bandit_fort': ('13,-8,4,h0 5,1,-20,wn'),
    'hamlet': ('6,1,-15,p -6,1,-7,ww -1,1,-19,p'),
    'wayside_inn': ('-2,1,2,wn 10,1,9,wn'),
    'circus': ('-2,1,4,p -24,1,-16,p 22,1,23,ww'),
    'giant_chess': ('2,2,-16,wn 5,1,22,p 22,1,-3,p'),
    'signal_tower': ('0,22,1,wn 0,1,5,h0 2,29,3,we 0,8,-1,ws 10,1,2,p'),
    'square_pond': ('-25,1,1,p'),
    'hermit': ('2,34,-5,ws 5,1,7,p 3,12,3,h4 -5,26,3,h3'),
    'museum_porch': ('-24,1,-7,wn -2,1,0,wn 6,1,10,h0 -6,1,15,h0 23,1,12,h2'),
    'ilses_camp': ('1,1,9,p 14,1,4,h0 4,1,21,p -9,1,-1,we'),
    'coach_halt': ('22,1,2,ws 11,1,-6,ww 21,1,-6,ww 9,1,1,p 0,1,20,p 1,1,6,p'),
    'toll_bridge': ('-16,1,-2,wn 18,1,-4,ww -23,1,2,p 29,1,-2,p 0,1,2,p'),
    'survey_marker': ('2,1,3,p 15,1,6,wn 5,1,-14,we 4,1,-3,ws -2,1,17,p 0,1,25,p -3,1,9,p'),
    'reed_crossing': ('2,1,10,p 10,1,20,we 2,1,-14,p 3,1,18,wn -1,1,-20,p 1,1,-34,p -3,1,24,p 10,1,28,we 2,1,13,p -19,0,14,ws -3,1,-13,p -20,1,19,we 0,1,-7,p -1,1,31,p -3,1,-29,p -24,1,25,p '
        '-2,1,7,p -1,1,19,p'),
    'old_waystation': ('4,1,0,h0 -4,1,0,h0 11,1,1,p 1,1,0,h0 16,1,11,h2 -15,1,5,p -9,1,5,p 15,1,6,p -2,1,7,p 7,1,6,p 3,1,-11,p 3,1,11,p -18,1,6,p'),
    'turnaround': ('32,1,-8,we -12,1,-9,h3 -29,1,13,p 1,1,38,we 6,20,33,p -19,1,-9,h7 39,1,-7,ww 17,19,34,p -42,1,13,p -32,1,-10,p 19,1,-10,p 0,1,5,p -30,1,-30,p 34,13,-2,p -7,5,-34,p '
        '31,11,-17,p'),
    'nethercote': ('27,1,-23,h0 -38,1,21,h0 29,10,-23,h0 34,1,-15,h0 26,13,-19,h6 25,1,-23,h0 -35,1,27,we 27,2,3,h3 27,2,-1,h3 26,8,-25,h2 -42,1,26,ww -38,1,18,h0 -41,1,16,ws 10,1,32,ww '
        '21,2,-22,we 27,16,-27,wn 13,1,26,p 27,1,-17,h0 -33,1,19,ww 25,3,-27,we -1,1,-29,ww 32,1,-26,p 30,16,-23,h3 -34,1,-3,ws -9,1,-28,we 23,16,-24,h1 24,2,1,h2 -40,1,-6,p '
        '30,2,1,h2 -42,6,18,h0 0,1,-1,p 13,1,17,p 27,13,-15,wn 35,1,10,h3 -21,2,15,we 10,1,22,p -9,1,-8,p -1,1,-17,p 25,1,22,p -2,1,-6,p 10,1,38,p -9,1,-19,p 34,1,22,p '
        '-9,1,-37,p 32,1,8,h3 24,7,-24,h0'),
    'city': ('19,1,84,p -7,15,-5,i 2,15,-9,i -7,15,3,i 9,15,-1,i 5,15,5,i 6,15,-8,i -3,15,-7,i 3,15,9,i -10,15,-1,i 14,15,0,i 4,15,-15,i -8,15,8,i 15,17,-30,i -2,11,-40,wn 83,1,0,i '
        '73,1,-3,we 53,7,-9,h0 79,9,0,i -39,6,38,ws -46,8,-25,wn -7,10,32,wn 26,67,0,h0 75,9,12,p 21,15,7,we 0,11,30,h7 35,11,20,we 40,11,11,ws 15,9,76,p -17,9,-74,p '
        '75,9,-12,p -76,9,15,p 15,9,-76,p -15,9,76,p 54,9,-53,p -53,9,54,p 30,15,0,we 35,8,35,ww -53,9,-54,p 40,9,-64,p -26,9,-46,wn 64,9,-40,p -82,0,-8,we 40,9,64,p '
        '53,6,-14,we -45,9,-63,p -64,9,-40,p -73,9,-19,p -31,7,44,h0 -53,35,-14,p 65,9,42,p 73,9,-20,p 42,9,1,wn 54,7,6,we 73,9,20,p -75,35,-14,p -66,9,37,p -54,7,9,we '
        '-35,35,-14,p 19,15,-25,wn -39,9,65,p -22,15,3,ws -50,6,26,ws -59,9,47,p -40,11,7,p 32,7,42,we -47,9,59,p -58,9,-49,p 69,3,-14,p 76,9,-5,p 48,6,29,ws 47,9,-59,p '
        '-37,9,-66,p 58,9,49,p 47,9,59,p -14,10,45,h0 -47,8,11,ws -35,6,-46,wn 7,10,-48,we 76,9,5,p 10,9,51,ws 16,14,-35,ws 11,8,-53,wn -27,15,-16,h0 13,15,-18,p 20,9,-73,p '
        '-32,14,-7,we -21,9,73,p 20,9,73,p -10,12,-39,p -73,9,20,p -62,6,6,ws 28,8,-46,we -26,8,44,ww 44,9,-18,ww -11,15,-7,i -36,4,-59,p -82,35,-12,p -9,10,-49,ws 60,9,-46,p '
        '17,8,51,ws -58,7,15,h0 19,67,-1,p -1,13,24,h5 -32,14,4,we 39,10,-27,ws -12,15,17,p -78,1,-15,we -85,1,3,p -12,5,62,p -48,8,19,we 19,15,-13,p 36,11,28,p 52,9,55,p '
        '21,15,-7,we 46,8,21,p -70,1,-36,we 70,1,-36,ww 36,1,70,ww 25,15,8,wn -63,1,-47,we -36,1,70,we 70,1,36,ww -43,6,38,ws -13,1,-78,ws 79,1,-9,ww 63,1,47,ww 54,6,10,we '
        '38,1,-69,ww 3,10,36,h0 -60,35,-12,p -64,9,43,p -9,9,-75,we 19,5,-68,p 77,1,-17,ww -22,1,-76,ws 77,1,17,ww -76,1,-23,we -7,10,44,h0 79,1,8,ww 24,15,-21,ws -26,10,34,wn '
        '-19,15,-37,ws 54,4,29,ws -26,5,-59,p 68,9,37,p -50,9,-59,p 35,9,67,p 70,1,-3,p 35,9,-67,p -13,1,78,wn -71,1,35,we 20,1,77,wn -36,1,-70,we -2,4,-63,ww -65,3,-13,h7 '
        '-22,1,76,wn -2,10,36,h0 14,1,-78,ws 34,15,2,we -76,1,21,we -42,1,-67,we -2,10,44,h0 47,1,63,ww 21,1,-76,ww -45,1,65,we 49,8,-2,h0 -78,1,12,we 45,1,-65,ww -3,1,85,p '
        '-3,1,-85,p -68,9,-37,p 12,1,78,wn -66,4,15,p -85,1,-14,we 27,12,-35,p -63,9,-45,p -47,8,-14,ww 67,9,-35,p -25,9,-73,h0 63,1,-47,ww -28,1,-66,wn -67,1,-42,we '
        '-66,1,43,we -49,1,-62,we 67,1,42,ww 67,1,-42,ww 10,5,-68,p -62,1,49,we 42,1,67,ww 39,9,-33,wn 66,4,13,p 0,67,-1,ws 1,120,0,ww -15,21,-23,h0 16,37,-28,h0 31,21,1,wn '
        '-27,29,-14,h0 1,75,0,ww 30,41,0,we 30,58,1,h3 -1,98,0,we -6,122,0,h0 14,37,-29,h0 -27,25,-24,h0 1,111,0,ww -26,17,-12,wn 31,30,1,wn -16,10,-25,h0 -1,89,0,we '
        '31,48,1,wn -78,1,2,ws 2,1,78,we 2,1,-77,we -29,1,-70,h2 -70,1,29,h2 29,1,70,h2 -29,1,70,h2 69,1,-31,ww -70,1,-29,h2 29,1,-70,h2 69,1,31,ww -4,1,75,we -28,15,0,h3 '
        '-47,8,-13,ww 1,15,-24,h3 -75,1,-4,ws -19,25,-24,h0 -14,10,-33,h0 -79,1,5,h2 18,43,-34,we 5,1,79,h2 6,1,-74,h2 -26,10,-33,h0 -11,10,-26,h0 -27,25,-34,h0 -1,122,-7,h0 '
        '-1,122,7,h0 -31,12,-54,h0 13,37,-29,h0 -74,1,6,h2 5,1,-79,h2 5,1,73,h2 72,1,27,h2 18,43,-26,we 33,64,1,h4 72,1,-27,h2 31,16,-3,wn -75,9,-13,h0 1,13,24,h5 -3,10,36,h0 '
        '-20,10,-27,h0 -80,1,-6,h2 18,27,-27,h4 -3,107,0,h0 -6,1,79,h2 -73,1,-1,h1 -11,25,-34,h0 -2,1,73,ww -29,1,-72,h2 31,9,69,we -7,10,44,h0 69,9,-32,h0 69,9,31,ww '
        '-29,1,72,h2 -72,1,-29,h2 31,9,-69,we -72,1,29,h2 -32,9,69,h0 -69,9,-32,h0 27,1,-72,h2 -58,5,-13,ww -32,9,-69,h0 39,11,12,h0 27,1,72,h2 6,9,-76,h0 -69,9,31,we '
        '-31,8,-48,h0 -9,10,-32,we -80,10,3,h0 3,10,36,h0 -1,16,-28,h2 -1,1,-73,h1 -3,10,-80,h0 4,9,79,h0 1,10,44,h0 3,89,-2,i 10,8,-53,wn -6,9,75,h0 -3,12,27,ww '
        '-4,78,-1,i -20,10,-35,h0 -31,35,-14,we 49,8,-4,h0 18,8,-65,we -31,14,0,h4 13,9,51,ws -27,8,-54,h0 -5,9,-72,h0 -19,25,-33,h0 -23,15,3,ws -12,9,60,ww 30,7,-50,h0 '
        '-34,13,-11,h0 -73,9,4,h0 -24,19,17,we 3,122,-6,h0 12,43,-34,ww 6,9,75,h0 -50,7,-26,h0 -75,9,-6,h0 4,100,1,i 71,9,-25,h0 71,9,25,h0 34,37,1,we -73,9,-27,ww 3,122,5,h0 '
        '-26,9,-72,h2 -27,9,73,we 16,8,61,wn -34,12,-51,h0 -73,9,25,h0 10,8,-63,ww -12,21,-23,h0 24,9,-72,we 24,15,25,h0 -5,9,80,h0 35,7,45,h0 22,15,-11,we 56,7,-11,ws '
        '-8,10,38,h0 25,9,72,h0 0,9,72,h0 -34,19,15,ww -27,15,-3,wn -32,7,44,h0 -54,7,12,we 12,22,-28,h3 -16,16,-26,h0 -12,10,52,h0 -4,111,3,h5 30,1,-72,h2 58,7,-17,wn '
        '34,55,1,we 17,43,-31,h2 1,11,29,h7 -24,24,-12,we 30,1,71,h2 -27,10,-26,h0 11,9,55,h0 -28,16,-51,h0 -51,1,60,we 59,1,-52,ww 33,15,-17,ws 51,1,-60,ww 63,4,-1,p '
        '16,5,63,p -3,10,-49,ws 37,9,-40,p 60,9,46,p -45,9,63,p 25,6,52,p 59,1,52,ww 17,15,1,i -19,6,60,p 25,14,21,ws 76,1,22,ww 75,1,-24,ww -59,1,-52,we -2,6,-59,ww '
        '37,6,41,ws -1,15,-13,i 7,7,62,p -22,15,19,ww 42,10,12,h0 47,8,-23,wn -20,5,-56,wn 46,8,-29,we 52,1,59,ww -39,9,12,ww 4,10,39,h0 17,42,-20,p -37,10,-32,p 8,15,-37,p '
        '-85,1,-3,p -14,122,1,i 11,100,3,i 30,1,-66,wn -1,111,12,i -22,15,-8,ws 49,6,27,p -42,1,67,we 25,14,28,h0 1,15,-22,h3 17,14,28,h0 -57,9,50,p -72,2,-11,wn '
        '25,11,-38,ww -25,15,-21,wn 57,9,-50,p 3,1,-85,p -56,1,56,we 3,1,85,p 50,9,-57,p -20,15,9,h0 68,3,-21,p 46,9,-12,p -8,14,23,we 9,15,-15,wn -48,8,14,we 34,1,-73,ww '
        '41,4,54,p -34,9,-40,p -55,1,-57,we -9,9,75,we -47,9,6,we -2,100,-7,h0 3,129,0,h4 6,111,-2,h0 -5,100,4,h0 9,67,0,h0 -3,133,-6,wn -5,111,-3,h0 4,133,7,ww -7,133,2,ws '
        '-7,133,-4,ws -4,133,7,we 2,133,-7,we 7,133,4,wn 7,133,-4,ws 0,67,10,wn -6,67,1,ww -5,89,-2,ww -1,67,-6,wn -3,122,-4,h0 -1,67,6,ws 0,67,-10,ws 6,67,2,we -10,67,0,we '
        '4,133,-7,ww -2,133,7,ww 3,111,4,ws -7,133,4,wn -2,89,-5,wn -4,89,4,ww -3,133,-8,ws -8,100,-2,we 5,67,-4,we -1,78,6,ws -7,133,-2,wn 2,133,7,we 2,89,5,ws -1,111,6,h0 '
        '25,42,-7,p 0,133,-10,p 0,133,10,p -10,133,0,p -5,67,-4,ww 4,67,5,ws -2,122,4,h0 8,100,-1,ww 2,100,-4,h5 4,78,5,ws -2,78,-6,ww 10,133,-1,p 15,67,1,p 3,78,-5,wn '
        '-8,100,2,we 2,100,-8,ws -5,100,-3,ww -5,67,4,ww 4,67,-1,h5 2,67,-5,h5 3,111,-4,wn 0,100,5,ws 5,89,3,we -4,133,-3,h4 4,67,-8,ws 5,67,7,ww 0,133,-5,h4 -7,111,-3,we '
        '-4,133,3,h4 8,67,4,ww -6,133,-7,h4 -5,67,7,we 8,133,3,ww 7,67,-5,ww 11,43,-25,h3 -5,67,-7,we -1,111,-5,wn -8,67,-4,we 0,133,5,h4 -8,67,4,we 16,31,-32,h0 -45,7,-29,ww '
        '20,7,-58,ww -61,3,-27,p -75,9,7,h0 8,15,18,we 31,15,1,wn 34,27,-2,we -7,10,51,ww -48,7,-32,h0 -41,9,25,we -28,15,-21,wn 9,9,75,ww 28,5,-54,we 3,9,-72,h0 -52,7,-15,h4 '
        '22,14,31,h0'),
}


def lights(g, name, base=None):
    """base: the base cell of the building when it is not the city. Nethercote's brass lamps go cold in one of the endings, the lanterns on its posts do not."""
    X, Y, Z = base or (C, G, C)
    for q in LIGHTS[name].split():
        x, y, z, how = q.split(','); x, y, z = X + int(x), Y + int(y), Z + int(z)
        if how[0] == 'h':
            n = int(how[1:]); up = next((k for k in range(2, 14) if not g.free(x, y + k, z)), 0)
            if up > n + 2: g.set(x, y + up - 1 - n, z, 'lantern[hanging=true]'); [g.set(x, y + up - k, z, 'chain[axis=y]') for k in range(1, n + 1)]
        elif how == 'i': g.set(x, y - 1, z, 'museum:gallery_lamp')
        elif g.free(x, y + 3, z) and g.free(x, y + 4, z): lamp_post(g, x, y - 1, z, 'lantern' if name == 'nethercote' else 'brass_lamp') if how == 'p' else (g.set(x, y + 4, z, f"oak_frame[axis={'x' if how in 'ew' else 'z'}]"), g.set(x, y + 3, z, 'lantern[hanging=true]'))


def path(g, h, steps, cells):
    """A way down in half steps, cut into the hill or built up from it."""
    for k, y in steps:
        for x, z in cells(k):
            i, j, f = x + C, z + C, G + math.floor(y); g.box(i, min(f, G + int(h[i, j])) - 3, j, i, f - 1, j, RUBBLE); g.set(i, f, j, COB); g.box(i, f + 1, j, i, f + 4, j, 'air'); h[i, j] = y
            if y % 1: g.set(i, f + 1, j, 'road_cobble_slab[type=bottom]')


def rails(g, p, h):
    """A low wall wherever one could step off a terrace and fall more than two blocks."""
    full = np.array([False, *[solid(n) for n in g.names]]); on = {}
    for i, j in zip(*np.nonzero((p.r < 74) & ~p.street)):
        y = G + int(h[i, j]) + 1
        if full[g.a[i, y:y + 2, j]].any() or not full[g.a[i, y - 1, j]]: continue
        for dx, dz in VEC:
            q = g.a[i + dx, :, j + dz]
            if full[q[y:y + 2]].any(): continue
            d = next(k for k in range(60) if q[y - 1 - k] == 0 or full[q[y - 1 - k]] or 'water' in g.names[q[y - 1 - k] - 1]); on[i, j] = max(d, on.get((i, j), 0))
    todo = [c for c, d in on.items() if d > 2]; rail = set(todo)
    while todo:
        i, j = todo.pop()
        for c in ((i + a, j + b) for a in (-1, 0, 1) for b in (-1, 0, 1)):
            if on.get(c, 0) == 2 and c not in rail: rail.add(c); todo.append(c)
    for i, j in rail: g.set(i, G + int(h[i, j]) + 1, j, 'road_cobble_wall')


FLOORS = (52, 63, 74, 85, 96, 107, 118)     # of the First Mark, counted from the square
POOL = (-18, -13)                          # the end of the aqueduct. Whoever jumps from the right arm lands in it
MARKSTONE = mix(('stone_bricks', 9), ('road_cobble', 2), ('andesite', 1), ('cracked_stone_bricks', 1))


COURSES = (11, 19, 30, 41)                  # level rows of stone around the legs. Below the first stands the plinth, above it white and red change like on the shaft


def legs(g, b):
    """Two arches that cross: a stone plinth, stone corners, and level bands of colour between them that lie one block deeper."""
    c = C; e = 2 * c; root = lambda v: np.sqrt(np.clip(v, 0, None)); u, y = np.meshgrid(np.arange(-34, 35), np.arange(-7, 54), indexing='ij'); a = abs(u)
    outer = np.where(y <= 26, 31, 31 * root(1 - ((y - 26) / 26.) ** 2)); inner = np.where(y <= 20, 22, 22 * root(1 - ((y - 20) / 23.) ** 2)) * (y <= 43)
    whole = (a <= outer) & (a >= inner); whole[:, y[0] >= 51] = abs(u[:, :1]) < 14
    near = lambda m, d, k: np.roll(m, k, d); shrink = lambda m: m & near(m, 0, 1) & near(m, 0, -1) & (near(m, 1, 1) | (y < -5)) & near(m, 1, -1); deep = shrink(whole); core = shrink(deep)
    course = np.isin(y, COURSES) | (y <= COURSES[0]); half = lambda v: np.where(v <= COURSES[0], 7, np.where(v <= COURSES[2], 6, 5))
    band = lambda x, Y, z: 'stone_bricks' if Y - b <= COURSES[0] or Y - b in COURSES else ('limewash', 'valley_brick')[sum(Y - b > k for k in COURSES) % 2 == 0]
    edge = lambda x, Y, z: 'stone_bricks'
    floor = {w: g.a[c + x0:c + x1 + 1, b - 5:b + 4, c + z0:c + z1 + 1].copy() for w, x0, x1, z0, z1 in ((1, -3, 3, 22, 31), (2, -31, -22, -3, 3), (3, -3, 3, -31, -22))}
    for ax in 'xz':
        turn = (lambda X, Z: (X - c, abs(Z - c))) if ax == 'x' else (lambda X, Z: (Z - c, abs(X - c)))
        def part(kind):
            def test(X, Y, Z):
                U, v = turn(X, Z); at = (np.clip(U, -34, 34) + 34, np.clip(Y - b, -7, 53) + 7); w = half(Y - b); all_ = whole[at] & (v <= w); rib = all_ & ~core[at] & (v >= w - 1) | all_ & course[at]
                if kind == 'body': return rib | deep[at] & (v < w)
                if kind == 'rib': return rib & (~deep[at] | (v == w)) & (Y - b > COURSES[0])
                if kind == 'band': return deep[at] & (v < w) & ~rib & (~core[at] | (v == w - 1))
            return test
        box = (0, b - 6, 0, e, b + 51, e); g.where(*box, part('body'), MARKSTONE); g.where(*box, part('band'), band); g.where(*box, part('rib'), edge)
    # half steps where the curves leave the straight, so that no single block sticks out
    for i, dx, dz in ((0, 1, 0), (1, 0, 1), (2, -1, 0), (3, 0, -1)):
        away, home = ('east', 'south', 'west', 'north')[i], ('west', 'north', 'east', 'south')[i]
        for m, reach in ((whole, lambda w: (w - 1, w)), (deep, lambda w: range(0, w - 1))):
            for k in range(1, 33):
                for h in range(12, 51):
                    q, r = k + 34, h + 7
                    if m[q, r] or h in COURSES or whole[q, r] and m is whole: continue
                    up = m[q - 1, r] and m[q, r - 1]; down = m[q + 1, r] and m[q, r + 1]
                    if not (up or down): continue
                    stone = 'stone_brick' if m is whole or course[q, r] else band(0, b + h, 0)
                    for v in {s * n for n in reach(int(half(h))) for s in (-1, 1)}: g.soft(c + dx * k + dz * v, b + h, c + dz * k + dx * v, f'{stone}_stairs[facing={home if up else away},half={"bottom" if up else "top"}]')
    # the streets go through three of the feet under an arch of dressed stone
    tall = {0: 8, 1: 8, 2: 7, 3: 6}
    for i, dx, dz in ((1, 0, 1), (2, -1, 0), (3, 0, -1)):
        at = lambda k, h, v: (c + dx * k + dz * v, b + h, c + dz * k + dx * v); side = lambda v: ('east' if v * dz > 0 else 'west') if dz else ('south' if v * dx > 0 else 'north')
        for k in range(22, 32):
            for v in range(-3, 4):
                for h in range(-4, tall[abs(v)] + 1): g.set(*at(k, h, v), 'air')
            for v in (-3, -2, 2, 3): g.set(*at(k, tall[abs(v)], v), f'stone_brick_stairs[facing={side(v)},half=top]')
        x0, z0 = (c - 3, c + 22 if dz > 0 else c - 31) if dz else (c - 31, c - 3); old = floor[i]; new = g.a[x0:x0 + old.shape[0], b - 5:b + 4, z0:z0 + old.shape[2]]; m = old[3:4] if dz else old[:, :, 3:4]; new[:] = np.where(m > 1, m, new)     # the street keeps its slope
        for k in (22, 31):
            for v in range(-5, 6):
                for h in range(1, 11):
                    if abs(v) <= 3 and h <= tall[abs(v)]: continue
                    if abs(v) == 4 and h <= 6 or abs(v) in (3, 4) and h == 7 or abs(v) in (2, 3) and h == 8 or abs(v) <= 2 and h == 9: g.set(*at(k, h, v), 'smooth_stone')
            g.set(*at(k, 9, 0), 'chiseled_stone_bricks'); g.set(*at(k, 10, 0), 'chiseled_stone_bricks')
        for k in (24, 29): g.set(*at(k, 8, 0), 'lantern[hanging=true]')
        for v in (-7, 7):
            for k in (24, 29): g.set(*at(k, 4, v), 'brass_lamp')


def first_mark(g):
    """A surveyor's rod for giants: four legs astride the four streets, a red and white shaft, nine arms, a lamp. Everything was measured from the plumb line under it."""
    b = G + T; c = C
    legs(g, b)
    # crown and first gallery
    g.cone(c, b + 43, c, 7, 9, MARKSTONE, r2=13); g.disc(c, b + 52, c, 13, mix(('smooth_stone', 5), ('road_cobble', 1))); g.ring(c, b + 52, c, 13, 'valley_brick'); g.ring(c, b + 53, c, 13, 'road_cobble_wall')
    for t in range(0, 360, 45): x, z = c + round(12.6 * math.cos(math.radians(t + 22))), c + round(12.6 * math.sin(math.radians(t + 22))); g.set(x, b + 53, z, 'stone_bricks'); g.set(x, b + 54, z, 'brass_lamp')
    # the shaft: red and white like a ranging rod
    R = lambda y: 8 - 1.5 * (y - 52) / 66.; white, red = mix(('limewash', 9), ('calcite', 1)), mix(('valley_brick', 9), ('bricks', 1))
    for k, y0 in enumerate(range(52, 118, 11)):
        def wall(X, Y, Z, rib=False):
            y = Y - b; r = np.hypot(X - c, Z - c); a = np.degrees(np.arctan2(Z - c, X - c)); near = abs((a + 382.5) % 45 - 22.5) * np.pi / 180 * r; return (r <= R(y) + 1.2) & (r > R(y) - 1.2) & (near < .75) if rib else (r <= R(y) + .3) & (r > R(y) - 1.2)
        box_ = (c - 11, b + y0 + 1, c - 11, c + 11, b + y0 + 11, c + 11); g.where(*box_, lambda X, Y, Z: np.hypot(X - c, Z - c) < R(Y - b), 'air'); g.where(*box_, wall, red if k % 2 else white); g.where(*box_, lambda X, Y, Z: wall(X, Y, Z, True), 'stone_bricks')
        g.ring(c, b + y0 + 11, c, R(y0 + 11) + 1.6, 'stone_bricks', t=2.6); g.where(c - 7, b + y0, c - 7, c + 7, b + y0, c + 7, lambda X, Y, Z: (np.hypot(X - c, Z - c) < R(y0) - 1), 'spruce_planks')
        for t in range(0, 360, 45):
            q = R(y0 + 5); x, z = c + q * math.cos(math.radians(t)), c + q * math.sin(math.radians(t))
            for j in (3, 4, 5, 6): g.set(round(x), b + y0 + j, round(z), 'leaded_glass'); (k % 2 == 0) and g.set(round(c + (q - 1) * math.cos(math.radians(t))), b + y0 + j, round(c + (q - 1) * math.sin(math.radians(t))), 'air')
    arms(g, b, R)
    # belvedere, lamp and spire
    g.cone(c, b + 112, c, 7, 7, MARKSTONE, r2=11, t=3); g.disc(c, b + 118, c, 11, 'smooth_stone'); g.ring(c, b + 118, c, 11, 'valley_brick'); g.ring(c, b + 119, c, 11, 'road_cobble_wall')
    for t in range(0, 360, 45):
        x, z = c + round(8 * math.cos(math.radians(t + 22.5))), c + round(8 * math.sin(math.radians(t + 22.5))); g.box(x, b + 119, z, x, b + 127, z, 'oak_frame[axis=y]'); g.set(x, b + 119, z, 'stone_bricks'); g.set(x, b + 126, z, 'bell_brass')
    g.disc(c, b + 128, c, 10, 'stone_bricks'); g.disc(c, b + 128, c, 7, 'oak_frame[axis=x]'); g.spire(c, b + 129, c, 10, 13, 'slate_shingle', tip=None); g.box(c, b + 140, c, c, b + 145, c, 'bell_brass_wall'); g.set(c, b + 146, c, 'brass_lamp')
    g.sphere(c, b + 124, c, 2.2, 'shroomlight'); g.ring(c, b + 124, c, 3.4, 'bell_brass'); g.box(c, b + 127, c, c, b + 127, c, 'chain[axis=y]')
    g.spiral(c, b + 52, c, 3, 66, 'stone_bricks'); g.set(c, b + 119, c, 'stone_bricks'); g.set(c, b + 120, c, 'air')
    g.box(c + 3, b + 53, c - 1, c + 12, b + 56, c + 1, 'air'); g.box(c + 12, b + 52, c - 1, c + 14, b + 52, c + 1, 'smooth_stone')
    turret(g, b)
    # rooms in the shaft, all with their backs to the wall. Bars around the open stair, high enough to walk under
    for y0 in FLOORS[:-1]: g.where(c - 5, b + y0 + 4, c - 5, c + 5, b + y0 + 10, c + 5, lambda X, Y, Z: (abs(np.hypot(X - c, Z - c) - 3.9) < .55) & (g.a[c - 5:c + 6, b + y0 + 4:b + y0 + 11, c - 5:c + 6] == 1), 'iron_bars')
    put = lambda y, deg, q, m: g.set(round(c + q * math.cos(math.radians(deg))), b + y, round(c + q * math.sin(math.radians(deg))), m)
    for y, things in zip(FLOORS[1:], (['bookshelf', 'lectern[facing=east]', 'bookshelf', 'cartography_table', 'bookshelf', 'barrel[facing=up]', 'bookshelf'], ['chest[facing=north]', 'loom[facing=south]', 'white_wool', 'barrel[facing=up]', 'brown_wool', 'loom[facing=north]', 'white_wool'],
                                      ['red_bed[facing=east,part=foot]', 'furnace[facing=south]', 'crafting_table', 'potted_fern', 'barrel[facing=up]', 'bookshelf', 'jukebox'], ['barrel[facing=up]', 'stonecutter[facing=south]', 'hay_block', 'grindstone[face=floor,facing=south]', 'barrel[facing=up]', 'composter', 'hay_block'], ['bookshelf', 'brewing_stand', 'cartography_table', 'lectern[facing=west]', 'bookshelf', 'potted_dandelion', 'barrel[facing=up]'])):
        for i, m in enumerate(things): put(y + 1, 24 + 50 * i, 5.2, 'air' if 'bed' in m else m)
        for t in (10, 100, 190, 280): put(y + 4, t, 4.6, 'lantern[hanging=true]'); [put(y + j, t, 4.6, 'chain[axis=y]') for j in (5, 6, 7, 8)]
    M = lambda name, x, y, z: g.mark(name, c + x, b + y, c + z)
    g.set(c, b + 43, c, 'museum:gallery_lamp')   # the plumb bob takes its light from the cell it hangs in
    M('npc:ada_plumb', 5, 119, 3); M('point:mark_top', 6, 119, 0); g.set(c - 6, b + 119, c, 'theodolite'); M('point:theodolite', -5, 119, 1); M('point:mark_gallery', 10, 53, 3); M('chest:mark_office', 4, 64, 3); M('chest:mark_wool', 4, 75, 3); M('npc:rod_clerk', -4, 64, -3); M('point:plumb', 0, 43, 0); M('point:basket_top', -8, 53, -6); M('point:basket', -11, 1, -8)
    g.box(c - 12, b, c - 9, c - 10, b, c - 7, 'spruce_planks'); g.set(c - 12, b + 1, c - 9, 'basket_bell'); g.box(c - 11, b + 53, c - 8, c - 9, b + 55, c - 6, 'air'); g.set(c - 6, b + 53, c - 11, 'basket_bell'); g.box(c - 11, b + 52, c - 8, c - 9, b + 52, c - 6, 'spruce_planks'); g.box(c - 11, b + 53, c - 8, c - 11, b + 53, c - 6, 'spruce_fence'); g.box(c - 11, b + 53, c - 8, c - 9, b + 53, c - 8, 'spruce_fence')
    g.mark('sign:THE FIRST MARK. 146 up. The basket is quicker. The stairs are honest. They begin in the east foot.', c - 13, b + 1, c - 6)


def arms(g, b, R):
    """Nine arms like the nine-armed sign on the square. One may walk on them, at one's own risk."""
    c = C; d0 = math.degrees(math.atan2(POOL[1], POOL[0]))
    for k in range(9):
        y = b + (96, 85, 107)[k % 3]; t = math.radians(d0 + 40 * k); ux, uz = math.cos(t), math.sin(t); r0 = R(y - b)
        for q in np.arange(r0 - 1.4, 21.6, .5):
            x, z = round(c + ux * q), round(c + uz * q)
            if q < r0 + 1.6: g.box(x, y + 1, z, x, y + 3, z, 'air'); g.set(x, y, z, 'stone_bricks'); continue
            g.set(x, y, z, 'dark_oak_planks'); g.box(x, y - (3 if q < 18 else 2 if q < 20 else 1), z, x, y - 1, z, 'limewash' if q < 17 else ('valley_brick' if k else 'light_blue_terracotta'))
        x, z = round(c + ux * 19), round(c + uz * 19); g.set(x, y - 4, z, 'chain[axis=y]'); g.set(x, y - 5, z, 'lantern[hanging=true]')


def turret(g, b):
    """The stairs: a round turret on the east foot, a bridge over the back of the arch at the top."""
    c = C; x = c + 31; g.tube(x, b - 6, c, 5, 66, MARKSTONE, t=1.5); g.disc(x, b, c, 4, 'smooth_stone')
    for y in (12, 25, 38, 51): g.ring(x, b + y, c, 5.7, 'valley_brick', t=1.6)
    for y in range(4, 58, 6):
        for t in ((0, 180) if y % 12 == 4 else (90, 270)): X, Z = round(x + 5 * math.cos(math.radians(t))), round(c + 5 * math.sin(math.radians(t))); (t != 180 or y > 34) and g.box(X, b + y, Z, X, b + y + 1, Z, 'leaded_glass')
    g.spiral(x, b - 5, c, 3.5, 57, 'stone_bricks'); g.cyl(x, b - 6, c, 3, 6, MARKSTONE); g.disc(x, b, c, 3, 'smooth_stone'); g.disc(x, b + 52, c, 3.5, 'spruce_planks'); g.set(x, b + 53, c, 'air')
    for q in range(7): a = math.radians(57 * 40 - 20 * q); [g.set(round(x + r * math.cos(a)), b + 52, round(c + r * math.sin(a)), 'air') for r in (1.5, 2.2, 3)] if q > 0 else None
    g.box(c + 14, b + 48, c - 2, x - 4, b + 52, c + 2, MARKSTONE); g.box(c + 14, b + 52, c - 1, x - 3, b + 52, c + 1, 'smooth_stone'); g.box(c + 12, b + 53, c - 1, x - 3, b + 55, c + 1, 'air')
    for i in range(c + 14, x - 5):
        for z in (-2, 2): g.set(i, b + 53, c + z, 'road_cobble_wall')
    g.spire(x, b + 60, c, 6, 12, 'slate_shingle', tip='lightning_rod'); g.disc(x, b + 59, c, 5, 'spruce_planks'); g.set(x + 2, b + 58, c, 'lantern[hanging=true]')
    g.box(x - 1, b + 1, c + 4, x + 1, b + 3, c + 6, 'air'); g.box(x - 1, b, c + 4, x + 1, b, c + 8, 'smooth_stone'); g.set(x - 2, b + 3, c + 6, 'brass_lamp'); g.set(x + 2, b + 3, c + 6, 'brass_lamp'); g.box(x + 2, b + 1, c + 6, x + 2, b + 2, c + 6, 'road_cobble_wall')
    # a rope bridge from the belfry comes in half way up
    X, Z = round(x + 5 * math.cos(math.radians(238))), round(c + 5 * math.sin(math.radians(238))); g.bridge((c + 16, b + 28, c - 24), (X, b + 28, Z), 'spruce_planks', w=3, rail='spruce_fence', sag=1.5); g.box(c + 14, b + 29, c - 26, c + 16, b + 31, c - 24, 'air'); [g.set(c + i, b + 29, c - 25, 'spruce_fence') for i in (14, 15, 17, 18)]
    for q in (3.4, 4, 4.7, 5.4, 6): X, Z = x + q * math.cos(math.radians(238)), c + q * math.sin(math.radians(238)); [(g.box(round(X + i), b + 29, round(Z + j), round(X + i), b + 31, round(Z + j), 'air'), g.set(round(X + i), b + 28, round(Z + j), 'spruce_planks')) for i in (0, .6) for j in (0, .6) if math.hypot(X + i - x, Z + j - c) > 3.3]
    g.mark('sign:Stairs. 318 of them. Somebody has counted twice and got 319.', x + 3, b + 1, c + 7)


def aqueduct(g, lv):
    """Water from the downs, over the wall and the roofs, into the pool on the square. One can walk beside it."""
    c = C; z = POOL[1]; top = G + T + 20; x0, x1 = -87, -27; stone = mix(('stone_bricks', 6), ('road_cobble', 5), ('mossy_stone_bricks', 2), ('andesite', 1))
    def arches(X, Y, Z):
        u = (X - c - x1 + 1100) % 11 - 5.; d = top - 3 - Y; low = top - 17; upper = (Y > low) & (np.hypot(u, np.minimum(0, 1) + np.maximum(0, Y - (top - 7))) <= 3.6); lower = (Y < low - 1) & (np.hypot(u, np.maximum(0, Y - (low - 6))) <= 3.6); return ~(upper | lower)
    ground = lambda x: G + lv(x, z) if x > -80 else G
    for x in range(x0, x1 + 1):
        g.where(c + x, ground(x) - 4, c + z - 2, c + x, top - 1, c + z + 2, lambda X, Y, Z: arches(X, Y, Z) & ((abs(Z - c - z) < 1.5) | (Y > top - 4) | (abs(Y - top + 17) < 2) | (Y < G + 2)), stone)
        g.box(c + x, top, c + z - 2, c + x, top, c + z + 2, 'stone_bricks'); g.set(c + x, top, c + z, 'water'); g.set(c + x, top - 1, c + z, 'stone_bricks'); g.box(c + x, top + 1, c + z - 2, c + x, top + 4, c + z + 2, 'air')
        for i in (-2, 2): g.set(c + x, top + 1, c + z + i, 'stone_bricks' if x % 11 == 0 else 'road_cobble_wall'); x % 22 == 0 and g.set(c + x, top + 2, c + z + i, 'brass_lamp')
    for x, cut in ((-87, 15), (-86, 11), (-85, 8), (-84, 5), (-83, 2)): g.box(c + x, top - cut, c + z - 2, c + x, top + 2, c + z + 2, 'air')           # it is broken off outside the wall
    g.box(c - 82, top, c + z, c - 82, top + 1, c + z, 'stone_bricks')
    # the water tower at its end: a stair inside, a spout, the pool
    x = c - 26; y0 = G + T; g.tube(x, y0 - 6, c + z, 4, 33, stone, t=1.4); g.disc(x, y0, c + z, 3, 'smooth_stone'); g.spiral(x, y0, c + z, 2.6, 20, 'stone_bricks'); g.disc(x, top + 6, c + z, 5, 'stone_bricks'); g.spire(x, top + 7, c + z, 5, 7, 'slate_shingle', tip='lightning_rod')
    for i in range(-4, 5): g.box(x + i, top + 1, c + z - 1, x + i, top + 3, c + z + 1, 'air') if i < -2 else None
    g.where(x - 4, top, c + z - 3, x, top, c + z + 2, lambda X, Y, Z: (np.hypot(X - x, Z - c - z) < 3.4) & (g.a[x - 4:x + 1, top:top + 1, c + z - 3:c + z + 3] == 1), 'spruce_planks'); g.box(x, top + 1, c + z - 2, x, top + 1, c + z - 1, 'spruce_fence')
    g.box(x - 1, y0 + 1, c + z - 5, x + 1, y0 + 3, c + z - 2, 'air'); g.box(x - 1, y0, c + z - 5, x + 1, y0, c + z - 3, 'smooth_stone'); g.box(x + 3, top - 2, c + z, x + 5, top - 2, c + z, 'stone_bricks'); g.set(x + 4, top - 1, c + z, 'water'); g.set(x + 3, top - 1, c + z, 'water')
    for i in (-1, 1): g.box(x + 4, top - 1, c + z + i, x + 5, top - 1, c + z + i, 'stone_bricks')
    px, pz = c + POOL[0], c + POOL[1]; g.cyl(px, y0 - 5, pz, 5, 6, 'stone_bricks'); g.cyl(px, y0 - 4, pz, 4, 5, 'water'); g.ring(px, y0 + 1, pz, 5, 'valley_brick_slab[type=bottom]')
    for y in range(y0 + 1, top): g.set(x + 5, y, c + z, 'water[level=8]')
    g.set(x + 5, top - 1, c + z, 'water[level=1]'); g.mark('point:pool', POOL[0] + c, y0 + 1, POOL[1] + c + 6)
    g.bridge((x, top, c + z - 4), (x, y0 + 18, c - 27), 'spruce_planks', w=1, rail='spruce_fence', sag=1); g.box(x, top + 1, c + z - 4, x, top + 2, c + z - 2, 'air')
    for q in range(-83, -79): [g.set(c + q, top + 1, c + z + i, 'air') for i in (-2, 2)]                                    # a gap for people who jump
    for n, (q, y, k) in enumerate(((-30, top + 1, z), (-56, top + 1, z), (-79, top + 1, z), (-82, G - 1, z + 6), (-70, G + 1, 0), (0, y0 + 1, 5)), 1): g.mark(f'point:run_{n}', c + q, y, c + k)
    g.mark('npc:fitch', c - 21, y0 + 1, c - 6)
    g.mark('sign:THE ARCHES. Water from the downs. It has been late since spring.', c - 31, G + lv(-31, z + 5) + 1, c + z + 5)


def outside(g, p):
    """A moat, and beyond it what a city keeps outside: a mill, an orchard, geese, sheep."""
    c = C; r_ = p.r[:, None, :]; ax, az = abs(p.x)[:, None, :], abs(p.z)[:, None, :]; gate = (ax < 5) | (az < 5); e = 2 * c; rnd = random.Random(12)
    g.where(0, G - 4, 0, e, G, e, lambda X, Y, Z: (r_ > 79.4) & (r_ < 86.4), mix(('stone_bricks', 3), ('road_cobble', 3), ('mossy_cobblestone', 1))); g.where(0, G - 3, 0, e, G - 1, e, lambda X, Y, Z: (r_ > 80.6) & (r_ < 85.2) & ~gate, 'water'); g.where(0, G, 0, e, G, e, lambda X, Y, Z: (r_ > 80.6) & (r_ < 85.2) & ~gate, 'air')
    for q in (-4, 4):
        for k in range(80, 87):
            for s in (-1, 1): g.set(c + q, G + 1, c + s * k, 'road_cobble_wall'); g.set(c + s * k, G + 1, c + q, 'road_cobble_wall')
    for i in range(e + 1):
        for j in range(e + 1):
            r = math.hypot(i - c, j - c)
            if 80.6 < r < 85.2 and g.get(i, G - 1, j) == 'water' and rnd.random() < .06: g.set(i, G, j, 'lily_pad')
    corner = lambda sx, sz: (c + sx * 74, c + sz * 74)
    x, z = corner(1, -1); g.box(x - 9, G, z - 13, x + 13, G, z + 9, LAWN); windmill(g, x + 5, G, z - 5)
    for i in range(x - 12, x + 15):
        for j in range(z - 14, z + 13):
            if math.hypot(i - c, j - c) > 88 and math.hypot(i - x - 5, j - z + 5) > 8: g.set(i, G, j, 'farmland[moisture=7]' if (i + 1) % 9 else 'dirt_path'); (i + 1) % 9 and g.set(i, G + 1, j, 'barley')
    x, z = corner(1, 1)
    for i in range(-10, 15, 6):
        for j in range(-10, 15, 6):
            if math.hypot(x + i - c, z + j - c) > 91 and x + i < e - 2 and z + j < e - 2: small_tree(g, x + i, G, z + j, 4, rnd.choice(['oak', 'cherry', 'cherry']), 2.2, i * j + i); g.set(x + i + 2, G + 1, z + j, rnd.choice(['barrel[facing=up]', 'bee_nest[facing=south]', 'hedge_plum_bush', 'hedge_plum_bush']))
    x, z = corner(-1, 1); g.where(x - 14, G - 2, z - 6, x + 8, G, z + 14, lambda X, Y, Z: np.hypot((X - x + 3) / 1.3, Z - z - 5) < 7.4 + (Y - G) * .8, 'mud'); g.where(x - 14, G - 2, z - 6, x + 8, G, z + 14, lambda X, Y, Z: np.hypot((X - x + 3) / 1.3, Z - z - 5) < 6 + (Y - G) * .8, 'water'); g.box(x - 4, G, z - 4, x - 3, G, z + 3, 'spruce_planks'); g.mark('mob:gate_goose:4', x - 2, G + 1, z - 5); g.mark('mob:reed_heron:1', x - 12, G + 1, z + 2)
    x, z = corner(-1, -1)
    for i in range(-12, 9):
        for j in (-12, 4): math.hypot(x + i - c, z + j - c) > 88 and g.set(x + i, G + 1, z + j, 'spruce_fence')
    for j in range(-12, 5): g.set(x - 12, G + 1, z + j, 'spruce_fence'); math.hypot(x + 8 - c, z + j - c) > 88 and g.set(x + 8, G + 1, z + j, 'spruce_fence')
    for i, j in ((-9, -9), (-8, -9), (-9, -8), (-3, -10)): g.set(x + i, G + 1, z + j, 'hay_block')
    g.box(x - 9, G + 2, z - 9, x - 9, G + 2, z - 9, 'hay_block'); g.mark('mob:post_pony:2', x - 5, G + 1, z - 5)


def wall_ring(g, F_):
    """Wall with a walk on top, eight towers, three gates and the arch nobody can explain."""
    for i in range(2 * C + 1):
        for j in range(2 * C + 1):
            x, z = i - C, j - C; r = math.hypot(x, z)
            if not 74.4 <= r < 78.6: continue
            t = math.degrees(math.atan2(z, x)) % 360; g.box(i, G - 4, j, i, G + 7, j, RUBBLE); g.set(i, G + 8, j, 'stone_bricks'); g.box(i, G + 9, j, i, G + 13, j, 'air')
            if r >= 77.5: g.set(i, G + 9, j, 'road_cobble'); int(t * 1.36) % 3 and g.set(i, G + 10, j, 'road_cobble')
            elif r < 75.3: g.set(i, G + 9, j, 'road_cobble_wall')
            if r >= 77.5 and 3 < y_band(t): g.set(i, G + 5, j, 'valley_brick')
    for k in range(8):
        t = math.radians(22.5 + 45 * k); cx, cz = round(77 * math.cos(t)) + C, round(77 * math.sin(t)) + C
        for i in range(-6, 7):
            for j in range(-6, 7):
                r = math.hypot(i, j); x, z = cx + i, cz + j
                if r <= 4.6:
                    g.box(x, G - 4, z, x, G + 14, z, RUBBLE if r > 3.5 else 'air'); g.set(x, G, z, 'stone_bricks'); g.box(x, G - 4, z, x, G - 1, z, RUBBLE)
                    if r <= 3.5: g.set(x, G + 8, z, 'spruce_planks')
                    if r > 3.5 and 74.8 < math.hypot(x - C, z - C) < 77.4: g.box(x, G + 9, z, x, G + 11, z, 'air')
                if r <= 5.8: g.set(x, G + 15 + int((5.8 - r) * 1.7), z, 'slate_shingle'); g.box(x, G + 15, z, x, G + 14 + int((5.8 - r) * 1.7), z, 'slate_shingle' if r > 4.2 else 'air'); g.box(x, G + 15 + max(0, int((5.8 - r) * 1.7) - 3), z, x, G + 15 + int((5.8 - r) * 1.7), z, 'slate_shingle')
        f = F(g, cx, G, cz, min(WAY, key=lambda w: -(VEC[WAY.index(w)][0] * -math.cos(t) + VEC[WAY.index(w)][1] * -math.sin(t))))
        f.box(0, 1, -4, 0, 2, -4, 'air'); f.box(0, 1, -5, 0, 2, -5, 'air')
        for y in range(1, 9): f.put(0, y, 3, 'ladder[facing=@out]')
        f.put(0, 7, 0, 'lantern[hanging=true]'); f.box(-3, 14, 0, 3, 14, 0, 'oak_frame[axis=@w]'); f.put(0, 13, 0, 'lantern[hanging=true]')
        for a, things in enumerate((['chest', 'barrel'], ['bench', 'hay'], ['fletch', 'barrel'], ['chair', 'books'], ['hay', 'eggs'], ['barrel', 'barrel'], ['furnace', 'chest'], ['shelf', 'maps'])[k]):
            for dy, m in THINGS[things]: f.put(2 - 4 * a, dy, 0, m.replace('%', '@left' if a == 0 else '@right').replace('^', '@out').replace('@w', '@w'))
        f.put(2, 9, 0, 'barrel[facing=up]'); f.put(-2, 9, 1, 'hay_block'); f.mark(lost(f'tower_{k + 1}'), -2, 9, 0)
    gatehouse(F_(8, 0, -81, 'north'), 'marker'); gatehouse(F_(-8, 0, 81, 'south'), 'reed'); gatehouse(F_(-81, 0, -8, 'west'), 'west')
    f = F_(79, 0, 3, 'east')                                                    # seen from outside, x runs north
    for x in range(-1, 8):
        for y in range(0, 9):
            edge = x in (-1, 0, 6, 7) or y > 6 or y == 6 and x in (1, 5)
            for z in range(0, 5): f.put(x, y, z, 'stone_bricks' if edge else mix(('valley_brick', 6), ('bricks', 2), ('mossy_cobblestone', 1)) if y else 'stone_bricks')
    for z in (-1, 5):
        for x in (0, 6): f.box(x, 1, z, x, 6, z, 'stone_bricks'); f.put(x, 7, z, 'stone_brick_stairs[facing=@in,half=bottom]' if z < 0 else 'stone_brick_stairs[facing=@out,half=bottom]')
    for x in (1, 2, 4): f.put(x, 5, 5, 'vine[@out=true]'); f.put(x, 4, 5, 'vine[@out=true]')
    f.put(-1, 1, 6, 'spruce_stairs[facing=@out]'); f.mark('sign:The East Arch. Bricked up. Nobody knows why.', 7, 1, 6); f.mark('point:arch', 3, 1, 7); f.mark(lost('arch'), 6, 1, 6)


def y_band(t): return int(t * 1.36) % 9


GATES = {'marker': ('joan', 'Marker Gate. The old road. Survey marker 420 paces. Nethercote 4 miles.', 'Nethercote. 4 miles. (Somebody has scratched: 5.)'),
         'reed': ('guard_una', 'Reed Gate. Reed Crossing 380 paces. Ferry. Eels.', 'Penny over, penny back.'), 'west': ('guard_tim', 'West Gate. Harrow Downs. All six expeditions left from here.', "Ilse's Camp 600 paces.")}


def gatehouse(f, name):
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
    who, inner, outer = GATES[name]; f.mark(f'npc:{who}', 5, 1, 12); f.mark(f'sign:{inner}', 11, 1, 12); f.mark(f'sign:{outer}', 5, 1, -2); f.mark(f'point:gate_{name}', 8, 1, 12); f.mark(f'point:outside_{name}', 8, 1, -4); f.mark(lost(f'gate_{name}'), 14, 9, 8)


def square(g, F_, lv, p):
    """The First Stone, the nine-armed sign, the bench where everybody wakes up."""
    y = G + T
    for i in range(-20, 21):
        for j in range(-20, 21):
            r = math.hypot(i, j); t = math.degrees(math.atan2(j, i)) % 40
            if r > 19.5 or not p.square[i + C, j + C] or lv(i, j) != T or math.hypot(i + 18, j + 13) < 5.6: continue
            if r > 3 and (t < 60 / r or t > 40 - 60 / r): g.set(i + C, y, j + C, 'limewash')        # nine rays, one for each road
            elif 8.6 < r < 9.6 or 18.2 < r: g.set(i + C, y, j + C, 'valley_brick')
            if r < 3.4: g.set(i + C, y + 1, j + C, 'stone_brick_slab[type=bottom]' if r > 2.3 else 'stone_bricks')
    g.set(C, y + 2, C, 'first_stone'); g.set(C, y + 3, C, 'first_stone'); g.set(C, y + 4, C, 'first_stone_top')
    f = F_(0, T, 0, 'south')
    for x in (-6, -5, -4): f.put(x, 1, -7, 'spruce_stairs[facing=@out]')   # beside the start point, not in its view
    [(f.put(x, 1, -7, 'barrel[facing=up]'), f.put(x, 2, -7, 'lantern')) for x in (-3, 3)]; f.mark('spawn', 0, 1, -6); f.mark('point:first_stone', 0, 1, -4)
    f.box(5, 1, 0, 5, 7, 0, 'oak_frame[axis=y]'); f.put(5, 8, 0, 'brass_lamp')
    for k in range(9): f.put(5 + (0, 1, 0, -1)[k % 4], 7 - k // 2 - k // 8, (1, 0, -1, 0)[k % 4], f"arm_worn_{'z' if k % 2 == 0 else 'x'}")
    f.mark('npc:nettie', 2, 1, -5); f.mark('point:nettie_bench', 2, 1, -5); f.mark('npc:child_ned', -5, 1, -4); f.mark('npc:child_mabs', -6, 1, -3); f.mark('npc:child_oswin', -5, 1, -2)
    for w, (x, z) in SLOTS.items():
        q = F_(x, T, z, min(WAY, key=lambda k: VEC[WAY.index(k)][0] * x + VEC[WAY.index(k)][1] * z)); q.box(-2, 0, -2, 2, 0, 2, 'road_cobble'); q.box(-2, 1, -2, 2, 5, 2, 'air')
        if w not in ('gateway', 'oak'): q.mark(f'point:lot_{w}', 0, 1, -3)
        if w == 'gateway':
            for i in (-2, 2): q.box(i, 1, 1, i, 5, 1, 'worldkeepers:paper'); q.put(i, 6, 1, 'worldkeepers:chalk')
            q.box(-2, 5, 1, 2, 5, 1, 'worldkeepers:blueprint'); q.box(-1, 0, 1, 1, 0, 1, 'worldkeepers:blueprint'); q.mark('gate:workshop', 0, 1, 1); q.mark('sign:Nobody built this. It was here on Tuesday.', -2, 1, -1)
        elif w == 'oak':
            q.box(-1, 0, -1, 1, 0, 1, 'grass_block'); small_tree(g, *q.at(0, 0, 0), 6, 'oak', 2.8, 5)
            for i in (-1, 0, 1): q.put(i, 1, -2, 'spruce_stairs[facing=@in]'); q.put(i, 1, 2, 'spruce_stairs[facing=@out]')
        else: q.box(-1, 0, -1, 1, 0, 1, 'grass_block'); [q.put(i, 1, j, FLOWERS[(i * 3 + j + x) % 8]) for i in (-1, 0, 1) for j in (-1, 0, 1)]; [q.put(i, 1, j, 'road_cobble_slab[type=bottom]') for i in (-2, 2) for j in (-2, 2)]
    f = F_(-10, T, 4, 'south'); f.put(0, 1, 0, 'notice_board'); f.mark('point:board', 0, 1, -1)
    g.set(C + 4, G + T, C + 5, 'loose_slab'); g.mark('point:loose_slab', C + 4, G + T + 1, C + 5)
    # the well with the spoon in it
    f = F_(7, T, 7, 'south'); f.box(-2, 0, -2, 2, 0, 2, 'stone_bricks')
    for i in range(-2, 3):
        for j in range(-2, 3):
            if max(abs(i), abs(j)) == 2: f.box(i, -14, j, i, -1, j, RUBBLE)
            else: f.box(i, -14, j, i, 1, j, 'air'); f.put(i, -15, j, 'clay'); (abs(i) + abs(j) == 2) and f.box(i, 1, j, i, 1, j, 'road_cobble'); (abs(i) + abs(j) == 2) and f.box(i, -14, j, i, 0, j, RUBBLE)
    for i, j in ((-1, 0), (1, 0), (0, -1)): f.put(i, 1, j, 'road_cobble_slab[type=bottom]')
    f.put(0, 1, 2, 'road_cobble'); f.put(0, 2, 2, 'stone_bricks'); f.put(-1, 1, 1, 'air'); f.put(-1, 2, 1, 'air')
    for yy in range(-13, 3): f.put(0, yy, 1, 'ladder[facing=@out]')
    f.box(-5, -14, -1, -2, -11, 1, 'air'); f.box(-6, -15, -2, -2, -15, 2, 'clay'); f.box(-6, -14, -2, -6, -10, 2, RUBBLE); f.box(-5, -10, -2, -2, -10, 2, RUBBLE); f.box(-5, -14, -2, -2, -11, -2, RUBBLE); f.box(-5, -14, 2, -2, -11, 2, RUBBLE)
    f.put(0, -14, 0, 'water')
    f.put(-5, -14, 0, 'mud'); f.put(-3, -12, 1, 'date_stone'); f.put(-5, -12, 0, 'lantern[hanging=true]'); f.put(-5, -11, 0, 'chain[axis=y]'); f.mark('item:spoon', -4, -14, 0); f.mark('point:well_bottom', -3, -14, 0); f.mark('point:well', 0, 1, -3)
    for i in (-2, 2): f.box(i, 1, 0, i, 4, 0, 'oak_frame[axis=y]')
    f.box(-2, 5, 0, 2, 5, 0, 'oak_frame[axis=@w]'); f.put(0, 4, 0, 'chain[axis=y]'); f.put(0, 3, 0, 'chain[axis=y]'); hip(f, -2, 2, -1, 1, 5, 'slate_shingle', 0)


def inn(f):
    """The Long Table. 25 by 15, three storeys, a cellar, and one place too many."""
    W, D = 25, 15; top = shell(f, W, D, 3, 'valley_brick', 'limewash', first=5, jetty=1, deep=8)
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
    f.put(3, 1, 12, 'jukebox'); f.put(4, 1, 13, 'note_block'); f.put(1, 1, 13, 'bookshelf'); f.put(1, 2, 13, 'bookshelf'); f.put(6, 1, 13, 'chest[facing=@out]'); f.put(8, 1, 13, 'spruce_stairs[facing=@in]'); f.put(16, 1, 1, 'notice_board'); f.put(1, 1, 1, 'decorated_pot'); f.put(14, 1, 1, 'potted_azalea_bush')
    for x in range(6, 12): f.put(x, 1, 3, 'red_carpet')
    f.mark('npc:bram', 13, 1, 12); f.mark('point:inn', 9, 1, 3); f.mark('point:inn_hearth', 2, 1, 7); f.mark('point:inn_beam', 9, 1, 10); f.mark('point:inn_seat', 7, 1, 10); f.mark('point:inn_corner', 4, 1, 11); f.mark(lost('inn_table'), 15, 1, 9)
    # hall and kitchen
    f.put(21, 4, 4, 'lantern[hanging=true]'); f.put(20, 4, 10, 'lantern[hanging=true]'); f.put(18, 1, 6, 'potted_fern'); f.put(18, 1, 1, 'chest[facing=@in]')
    for x, m in ((18, 'smoker[facing=@out]'), (19, 'furnace[facing=@out]'), (20, 'smoker[facing=@out]')): f.put(x, 1, 13, m)
    for z, m in ((8, 'water_cauldron[level=3]'), (9, 'crafting_table'), (10, 'barrel[facing=up]')): f.put(23, 1, z, m)
    f.put(20, 1, 10, TABLE); f.put(21, 1, 10, TABLE); f.put(20, 2, 10, 'cake'); f.put(18, 1, 9, 'barrel[facing=@right]'); f.put(18, 2, 9, 'barrel[facing=@right]'); f.mark('chest:pantry', 18, 1, 8); f.mark('point:kitchen', 21, 1, 11)
    # cellar
    f.box(2, -5, 3, 23, -1, 13, 'air'); f.box(2, -6, 3, 23, -6, 13, 'road_cobble'); f.box(2, -5, 3, 14, -5, 3, 'barrel[facing=@in]'); f.box(2, -4, 3, 9, -4, 3, 'barrel[facing=@in]')
    for y in range(-5, 3): f.put(23, y, 13, 'ladder[facing=@left]'); f.put(24, y, 13, 'road_cobble')
    f.box(24, 1, 13, 24, 2, 13, 'valley_brick'); f.put(23, 3, 13, 'air')
    for x in (6, 12, 18): f.box(x, -1, 3, x, -1, 13, 'oak_frame[axis=@d]'); f.put(x, -2, 8, 'lantern[hanging=true]')
    for x, z, m in ((2, 12, 'hay_block'), (3, 13, 'pumpkin'), (5, 13, 'melon'), (8, 13, 'cobweb'), (2, 8, 'brewing_stand'), (20, 13, 'composter'), (15, 13, 'bookshelf')): f.put(x, -5, z, m)
    f.box(1, -5, 6, 1, -4, 6, 'air'); f.box(0, -5, 5, 0, -4, 7, 'air'); f.box(-1, -5, 5, -1, -3, 7, 'road_cobble'); f.box(0, -3, 5, 0, -3, 7, 'road_cobble'); f.box(0, -6, 5, 1, -6, 7, 'road_cobble'); f.mark('chest:inn_secret', 0, -5, 7); f.put(0, -5, 5, 'lantern'); f.mark(lost('inn_cellar'), 4, -5, 12)
    # five guest rooms and the landing
    f.box(1, 6, 5, 16, 8, 5, 'limewash'); f.box(1, 6, 9, 23, 8, 9, 'limewash'); [f.box(x, 6, 0, x, 8, 4, 'limewash') for x in (8, 16)]; [f.box(x, 6, 10, x, 8, 13, 'limewash') for x in (8, 16)]
    for i, (x0, x1, z0, z1, dx, wz) in enumerate(((1, 7, 0, 4, 4, 5), (9, 15, 0, 4, 12, 5), (1, 7, 10, 13, 4, 9), (9, 15, 10, 13, 12, 9), (17, 23, 10, 13, 20, 9))):
        door(f, dx, 5, wz, ('oak', 'birch', 'warped', 'crimson', 'cherry')[i], to='out' if wz == 5 else 'in'); furnish(f, x0, x1, z0, z1, 5, ('bed chest plant chair', 'bed bed chest candles', 'bed books lectern chest', 'bed chest poppy wash', 'bed bed bed chest')[i].split(), {(dx, 4 if wz == 5 else 10), (dx, 3 if wz == 5 else 11), (dx + 1, 4 if wz == 5 else 10)}, False, rug=('red', 'blue', 'green', 'yellow', 'brown')[i] + '_carpet', bed=BEDS[i])
    f.mark('point:guest_room', 12, 6, 11); f.mark(lost('guest_room'), 2, 6, 12)
    for x in (4, 12, 20): f.put(x, 8, 7, 'lantern[hanging=true]')
    for x in range(1, 23): f.put(x, 6, 7, 'brown_carpet')
    for x in (3, 6, 11, 14, 19, 22): window(f, 'front', x - 1, 5, W, D, -1, 2, shutter='spruce'); window(f, 'front', x - 1, 9, W, D, -1, 2, shutter='spruce'); window(f, 'back', x - 1, 5, W, D, 0, 1, box=False); window(f, 'back', x - 1, 9, W, D, 0, 1, box=False)
    for p in (2, 7, 11): window(f, 'right', p, 9, W, D, 0, 1, box=False)
    window(f, 'right', 7, 5, W, D, 0, 1, box=False); window(f, 'right', 11, 5, W, D, 0, 1, box=False)
    # under the roof: Bram, Nettie, and the shelf of lost things
    f.box(9, 10, 0, 9, 12, 13, 'spruce_planks'); f.box(17, 10, 0, 17, 12, 13, 'spruce_planks'); f.box(9, 10, 6, 9, 11, 6, 'air'); f.box(17, 10, 6, 17, 11, 6, 'air')
    furnish(f, 1, 8, 0, 13, 9, 'bed chest books chair candles chest wash'.split(), {(8, 5), (8, 6), (8, 7), (7, 6)}, rug='brown_carpet', bed='brown', lamp=0); f.mark('point:bram_bed', 6, 10, 6)
    f.box(10, 10, 13, 16, 12, 13, 'bookshelf'); f.box(11, 10, 12, 15, 10, 12, TABLE); f.put(10, 10, 1, 'yellow_bed[facing=@out,part=foot]'); f.put(10, 10, 0, 'yellow_bed[facing=@out,part=head]'); f.put(15, 10, 0, 'chest[facing=@in]'); f.put(16, 10, 2, 'lectern[facing=@left]')
    for x in range(12, 15):
        for z in range(4, 9): f.put(x, 10, z, 'light_blue_carpet')
    f.mark('point:lost_shelf', 13, 10, 10); f.mark(lost('nettie'), 15, 10, 2); furnish(f, 18, 23, 6, 13, 9, 'barrels wool chest hay wood'.split(), {(18, 6), (18, 7)}, False, lamp=0); f.mark('chest:attic', 22, 10, 12)
    for x in (5, 13, 21): f.box(x, 13, 0, x, 13, 13, 'oak_frame[axis=@d]'); f.put(x, 12, 7, 'lantern[hanging=true]')
    flight(f, 23, 1, 0, 5); flight(f, 19, 1, 5, 4)
    gable(f, 0, W - 1, -1, D - 1, top, 'w', 'slate_shingle', 'limewash')
    f.box(-2, 14, 5, 0, 23, 9, 'valley_brick'); f.box(-1, 23, 7, -1, 23, 7, 'hay_block'); f.put(-1, 24, 7, 'campfire[lit=true]')
    for x in (5, 12, 19): dormer(f, x, top + 2, 1, 'slate_shingle')
    # The street falls three blocks to the west: a terrace as high as the floor, and steps down to it.
    f.box(4, -4, -3, 24, 0, -1, COB); f.box(4, 1, -3, 24, 3, -1, 'air')
    for i, x in enumerate((3, 2, 1)): f.box(x, -5, -3, x, -i - 1, -1, COB); f.box(x, 1 - i, -3, x, 3, -1, 'air'); [f.put(x, -i, z, 'road_cobble_stairs[facing=@right]') for z in (-3, -2, -1)]
    f.box(0, -3, -3, 0, -3, -1, COB)
    for x, top in ((1, -1), (2, 0), (3, 1), (4, 1)): f.box(x, -4, -4, x, top - 1, -4, COB); f.put(x, top, -4, 'road_cobble_wall')
    for x in (*range(5, 13), 16): f.put(x, 0, -4, 'road_cobble_slab[type=bottom]')
    f.box(17, 0, -3, 24, 0, -1, 'road_cobble')
    for x in range(17, 25): f.put(x, 0, -4, 'road_cobble_stairs[facing=@in]')
    for x in (18, 23): window(f, 'front', x, 0, W, D, wide=1)
    f.put(24, 4, -1, 'air')
    f.put(25, 0, -3, 'road_cobble_slab[type=bottom]'); f.put(21, 0, 15, 'road_cobble_slab[type=bottom]')
    # porch, tables outside, the sign: a table with too many legs. The door is on the right, the tower and the pool are in front of the rest.
    for x in (17, 24): f.box(x, 1, -3, x, 3, -3, 'oak_frame[axis=y]')
    for x in range(17, 25): f.put(x, 4, -4, 'slate_shingle_stairs[facing=@in]'); f.put(x, 4, -3, 'oak_frame[axis=@w]'); f.put(x, 5, -3, 'slate_shingle_stairs[facing=@in]'); f.put(x, 5, -2, 'slate_shingle')
    f.put(19, 3, -3, 'brass_lamp'); f.put(22, 3, -3, 'brass_lamp')
    for x in (7, 13): f.put(x, 1, -3, TABLE); f.put(x - 1, 1, -3, 'spruce_stairs[facing=@left]'); f.put(x + 1, 1, -3, 'spruce_stairs[facing=@right]'); f.put(x, 2, -3, 'candle[candles=1,lit=true]')
    f.mark('point:inch_2', 10, 1, -2); f.mark('point:inn_door', 9, 1, -5)


def inn_front(f):
    """The paving from the door of the inn to the square. Drawn last, a street lamp and flowers land there by chance."""
    f.box(18, 0, -5, 24, 3, -5, 'air'); f.box(18, -1, -5, 24, -1, -5, 'road_cobble')
    for x, z in ((19, -6), (19, -7), (20, -6), (20, -7), (20, -8), (20, -9)): f.box(x, 0, z, x, 3, z, 'air'); f.put(x, -1, z, 'road_cobble')
    f.put(21, 0, -6, 'air')
    lamp_post(f.g, *f.at(25, -1, -5))


def smithy(f):
    """Marta Hask's yard. x 0..15 runs south, z 0..18 east."""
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
    f.mark('npc:marta', 5, 1, 3); f.mark('point:smithy', 5, 1, 1); f.mark('point:second_furnace', 6, 1, 7); f.mark(lost('smithy'), 1, 1, 2)
    q = f.sub(10, 0, 0); shell(q, 6, 10, 2, 'valley_brick', 'limewash', jetty=1); door(q, 2, 0, 0, 'dark_oak')     # Marta's shop, and her flat above it
    furnish(q, 1, 4, 1, 8, 0, 'chest anvil barrel shelf cutter chest'.split(), {(2, 1), (2, 2), (4, 1), (4, 2), (4, 3), (4, 4), (4, 5), (4, 6), (3, 1), (3, 2)}, False); furnish(q, 1, 4, 0, 8, 4, 'bed books chest candles chair'.split(), {(4, 1), (4, 2), (4, 3), (4, 4), (4, 5), (4, 6), (4, 7)}, False, rug='gray_carpet', bed='brown', lamp=0)
    flight(q, 4, 2, 0, 4); window(q, 'front', 2, 4, 6, 10, -1, 2, shutter='dark_oak'); window(q, 'right', 7, 0, 6, 10, wide=1, box=False); window(q, 'back', 2, 4, 6, 10, wide=2, box=False); q.box(1, 8, 4, 4, 8, 4, 'oak_frame[axis=@w]'); q.put(2, 7, 4, 'lantern[hanging=true]'); gable(q, 0, 5, -1, 9, 8, 'd', 'slate_shingle', 'limewash'); q.mark('point:empty_hook', 2, 5, 6)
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
    f.put(1, 1, 11, 'barrel[facing=up]'); f.put(1, 1, 12, 'chest[facing=@right]'); f.put(13, 1, 10, 'spruce_stairs[facing=@out]'); f.mark('npc:cat', 13, 1, 13)


def map_shop(f):
    """T. Rule, Maps. x 0..11 runs north to the corner of West Street, z 0..12 west."""
    W, D = 12, 12; top = shell(f, W, D, 2, 'limewash', 'limewash', jetty=1, frame='oak_frame'); door(f, 4, 0, 0, 'warped'); f.put(4, 0, -1, 'road_cobble')
    f.box(1, 2, 0, 2, 3, 0, 'leaded_glass'); f.box(6, 2, 0, 11, 3, 0, 'leaded_glass'); f.box(11, 2, 1, 11, 3, 4, 'leaded_glass'); f.box(11, 2, 0, 11, 3, 0, 'oak_frame[axis=y]')
    f.put(10, 1, 1, TABLE); f.put(10, 2, 1, 'flower_jar'); f.put(9, 1, 1, TABLE); f.put(9, 2, 1, 'potted_red_tulip'); f.put(10, 1, 2, TABLE); f.put(10, 2, 2, 'candle[candles=1,lit=true]')
    for x in (4, 5, 6, 7): f.put(x, 1, 5, 'cartography_table' if x in (5, 6) else 'spruce_planks'); f.put(x, 2, 5, {4: 'candle[candles=3,lit=true]', 5: 'white_carpet', 6: 'light_blue_carpet', 7: 'flower_pot'}[x])
    for x in range(2, 10): f.put(x, 1, 10, 'bookshelf' if x % 3 else 'barrel[facing=@out]'); f.put(x, 2, 10, 'barrel[facing=@out]' if x % 2 else 'bookshelf'); f.put(x, 3, 10, 'bookshelf')
    f.put(1, 1, 7, 'lectern[facing=@right]'); f.put(1, 1, 8, 'chest[facing=@right]'); f.put(10, 1, 7, 'barrel[facing=up]'); f.put(10, 2, 7, 'lantern'); f.box(3, 3, 8, 3, 3, 8, 'chain[axis=y]')
    for x in (3, 7): f.put(x, 3, 3, 'lantern[hanging=true]'); f.put(x, 3, 8, 'lantern[hanging=true]')
    for x in range(3, 8):
        for z in (2, 3): f.put(x, 1, z, 'cyan_carpet')
    f.box(1, 3, 9, 1, 3, 9, 'bookshelf'); f.mark('npc:tolly', 6, 1, 7); f.mark('point:map_shop', 5, 1, 3); f.mark(lost('map_shop'), 2, 1, 1)
    flight(f, 10, 4, 0, 4)
    furnish(f, 1, 10, 0, 10, 4, 'bed chest books lectern shelf plant chair candles shelf'.split(), {(10, z) for z in range(3, 10)} | {(9, 8), (4, 0), (5, 0)}, rug='cyan_carpet', bed='light_blue', lamp=0)
    for p in (2, 5, 8): window(f, 'front', p, 4, W, D, -1, 2, shutter='warped')
    for p in (3, 7): window(f, 'right', p, 4, W, D, wide=2, box=False); window(f, 'left', p, 4, W, D, wide=1, box=False); window(f, 'left', p, 0, W, D, wide=1, box=False)
    f.box(1, 8, 5, 10, 8, 5, 'oak_frame[axis=@w]'); f.put(4, 7, 5, 'lantern[hanging=true]'); f.put(8, 7, 5, 'lantern[hanging=true]'); peak = gable(f, 0, W - 1, -1, D - 1, top, 'd', 'slate_shingle', 'limewash'); chimney(f, 3, D, -3, peak + 2)
    f.box(4, peak - 1, 4, 7, peak + 3, 7, 'limewash'); f.box(5, peak - 2, 5, 6, peak + 3, 6, 'air'); hip(f, 4, 7, 4, 7, peak + 3, 'slate_shingle')
    for x, z in ((4, 5), (4, 6), (7, 5), (7, 6)): f.put(x, peak + 2, z, 'leaded_glass')
    for x, z in ((5, 4), (6, 4), (5, 7), (6, 7)): f.put(x, peak + 2, z, 'leaded_glass')
    q = f.sub(7, 0, -4); stall(q, 'awning_blue', [None, 'white_carpet', 'light_blue_carpet', None]); f.put(3, 1, -1, 'road_cobble_slab[type=bottom]'); f.mark('npc:inch', 5, 1, -1); f.mark('point:inch_1', 5, 1, -1)


def bell_tower(f):
    """The bell of Firstmark, seen from 300 blocks away."""
    f.box(0, -8, 0, 8, -1, 8, RUBBLE); f.box(0, 0, 0, 8, 26, 8, RUBBLE); f.box(1, 1, 1, 7, 26, 7, 'air'); f.box(0, 15, 0, 8, 26, 8, 'limewash'); f.box(1, 15, 1, 7, 26, 7, 'air')
    for x in (0, 8):
        for z in (0, 8): f.box(x, 0, z, x, 35, z, 'stone_bricks'); 
    for y in (14, 20, 26): f.box(-1, y, -1, 9, y, 9, 'valley_brick_slab[type=top]'); f.box(0, y, 0, 8, y, 8, 'stone_bricks'); f.box(1, y, 1, 7, y, 7, 'spruce_planks')
    f.box(0, 0, 0, 8, 0, 8, 'stone_bricks'); f.box(3, 1, 0, 5, 3, 0, 'air'); f.box(4, 4, 0, 4, 4, 0, 'air'); f.box(3, 0, -1, 5, 0, -1, COB)
    corner = {(7, 1), (7, 7), (1, 7), (1, 1)}
    seq_ = [(1, 1)] + [(x, 1) for x in range(2, 8)] + [(7, z) for z in range(2, 8)] + [(x, 7) for x in range(6, 0, -1)] + [(1, z) for z in range(6, 1, -1)]
    y = 0; k = 0; prev = (1, 1)
    while y < 26:                                                                # a stair along the walls, flat at the corners
        k += 1; c = seq_[k % len(seq_)]
        for up in range(1, 4): (y + up) < 29 and f.put(*(c[0], y + up + 1, c[1]), 'air')
        if c in corner: f.put(c[0], y, c[1], 'spruce_planks')
        else:
            y += 1; d = (c[0] - prev[0], c[1] - prev[1]); f.put(c[0], y, c[1], f"spruce_stairs[facing=@{({(1, 0): 'right', (-1, 0): 'left', (0, 1): 'in', (0, -1): 'out'})[d]}]")
        prev = c
    f.box(2, 26, 2, 6, 26, 6, 'spruce_planks'); f.box(1, 0, 1, 7, 0, 7, 'smooth_stone')
    for y in (6, 11, 17, 23):
        for x, z, s in ((4, 0, 'w'), (4, 8, 'w'), (0, 4, 'd'), (8, 4, 'd')): f.box(x, y, z, x, y + 1, z, 'leaded_glass' if s == 'w' else 'leaded_glass')
        f.put(4, y, 4, 'chain[axis=y]')
    for y in range(3, 26): f.put(4, y, 4, 'chain[axis=y]') if y not in (14, 20) else None
    for y in (14, 20): f.box(2, y, 2, 6, y, 6, 'spruce_planks'); f.put(4, y, 4, 'chain[axis=y]'); f.put(3, y - 1, 3, 'lantern[hanging=true]')
    f.put(4, 2, 4, 'bell_rope'); f.put(4, 1, 4, 'air'); f.put(3, 25, 3, 'lantern[hanging=true]')
    for x, z in ((0, 4), (8, 4), (4, 0), (4, 8)):                                 # belfry
        for i in range(-2, 3): X_, Z_ = (x, z + i) if z == 4 else (x + i, z); f.put(X_, 27, Z_, 'road_cobble_wall')
    f.box(0, 34, 0, 8, 34, 8, 'stone_bricks'); f.box(1, 34, 1, 7, 34, 7, 'oak_frame[axis=@w]'); f.box(1, 27, 1, 7, 33, 7, 'air')
    for x in (1, 2, 6, 7): f.put(x, 33, 0, 'stone_bricks'); f.put(x, 33, 8, 'stone_bricks'); f.put(0, 33, x, 'stone_bricks'); f.put(8, 33, x, 'stone_bricks')
    f.box(3, 29, 3, 5, 30, 5, 'bell_brass'); f.box(4, 31, 4, 4, 33, 4, 'bell_brass'); f.box(4, 28, 4, 4, 28, 4, 'chain[axis=y]'); f.put(3, 31, 4, 'bell_brass_slab[type=bottom]'); f.put(5, 31, 4, 'bell_brass_slab[type=bottom]')
    for x, z in ((1, 1), (7, 7)): f.put(x, 33, z, 'lantern[hanging=true]')
    for t in range(0, 6):
        for yy in (0, 1, 2): f.box(-1 + t, 35 + 3 * t + yy, -1 + t, 9 - t, 35 + 3 * t + yy, 9 - t, 'slate_shingle')
        t < 4 and f.box(t + 1, 35 + 3 * t, t + 1, 7 - t, 37 + 3 * t, 7 - t, 'air')
    f.box(4, 53, 4, 4, 55, 4, 'bell_brass_wall'); f.put(4, 56, 4, 'brass_lamp')
    f.mark('point:bell', 4, 1, 2); f.mark('point:belfry', 2, 27, 2); f.mark(lost('belfry'), 6, 27, 6)


def market(g, F_, lv):
    y = lv(-2, 40); f = F_(-8, y, 44, 'south')           # the hall, open on all sides
    f.box(0, -3, 0, 12, -1, 8, COB); f.box(0, 0, 0, 12, 0, 8, 'road_cobble'); f.box(0, 1, 0, 12, 12, 8, 'air')
    for x in (0, 4, 8, 12):
        for z in (0, 8): f.box(x, 1, z, x, 4, z, 'oak_frame[axis=y]'); f.put(x, 4, z + (1 if z == 0 else -1), f"spruce_stairs[facing=@{'out' if z == 0 else 'in'},half=top]")
    for z in (0, 8): f.box(0, 5, z, 12, 5, z, 'oak_frame[axis=@w]')
    for x in (0, 4, 8, 12): f.box(x, 5, 1, x, 5, 7, 'oak_frame[axis=@d]')
    top = hip(f, 0, 12, 0, 8, 5, 'slate_shingle', cap=5); f.box(5, 9, 3, 7, 11, 5, 'limewash'); f.box(6, 9, 4, 6, 11, 4, 'air'); hip(f, 5, 7, 3, 5, 11, 'slate_shingle')
    f.box(1, 5, 4, 11, 5, 4, 'oak_frame[axis=@w]'); [f.put(x, 4, 4, 'lantern[hanging=true]') for x in (2, 6, 10)]
    for x, goods in ((1, ['pumpkin', 'melon']), (5, ['cake', 'hay_block']), (9, ['potted_poppy', 'potted_cornflower'])):
        for i in range(3): f.put(x + i, 1, 6, 'barrel[facing=@out]'); i < 2 and f.put(x + i, 2, 6, goods[i])
    f.mark('npc:pim', 2, 1, 7); f.mark('npc:gus', 6, 1, 7); f.mark('npc:dilly', 10, 1, 7); f.mark('point:market', 6, 1, 3); f.mark(lost('market'), 11, 1, 1); f.mark('point:fair_1', 3, 1, 3); f.mark('point:fair_2', 9, 1, 3)
    for x, z, front, col, goods in ((-14, 38, 'east', 'awning_red', [None, 'cake', 'pumpkin', None]), (-14, 44, 'east', 'awning_blue', [None, 'melon', 'potted_blue_orchid', None]), (9, 34, 'west', 'awning_blue', [None, 'decorated_pot', 'flower_pot', None]), (9, 41, 'west', 'awning_red', [None, 'white_wool', 'orange_wool', None])): stall(F_(x, lv(x, z), z, front), col, goods)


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
    f.put(3, 1, 13, 'hay_block'); f.put(9, 0, 13, 'water'); f.put(8, 0, 13, 'water'); f.mark('npc:kit', 6, 1, 1); f.mark('mob:post_pony:3', 6, 1, 12); f.mark('point:stables', 6, 1, 3); f.mark(lost('stables'), 11, 1, 6)


# --- what arrives in the square ---------------------------------------------------------------------------------------
def overlay(id, x, y, z, size=(5, 7, 5), centre=(2, 0, 2)):
    """A small building at x,y,z from the First Stone's foot, drawn over the city."""
    return build(id, size, base=(centre[0] - x, centre[1] - y, centre[2] - z))


def lot(world, outcome, draw):
    x, z = SLOTS[world]; face = min(WAY, key=lambda k: VEC[WAY.index(k)][0] * x + VEC[WAY.index(k)][1] * z)
    @overlay(f'lot_{world}_{outcome}', x, T, z)
    def _(g):
        f = F(g, 2, 0, 2, face); f.box(-2, 0, -2, 2, 0, 2, 'road_cobble'); f.box(-2, 1, -2, 2, 5, 2, 'air'); draw(f)
        if outcome == 'keep': f.put(2, 1, -2, 'small_sign_' + world)
        for i, j in ((-2, 2), (2, 2)): f.put(i, 1, j, 'road_cobble_wall') if i < 0 or outcome != 'free' else f.put(i, 1, j, 'potted_oxeye_daisy')
        a, b = (0 if x > 0 else 4), (0 if z > 0 else 4)   # the lantern of the flower bed stays, on the corner towards the First Stone
        i, j = next(((i, j) for i, j in ((a, b), (a, 4 - b), (4 - a, b)) if g.free(i, 1, j) and g.free(i, 2, j)), (a, b)); g.set(i, 1, j, 'road_cobble_wall'); g.set(i, 2, j, 'lantern')


def tent(f, m):
    for z in (0, 1, 2):
        for x, s in ((-2, 'right'), (2, 'left')): f.put(x, 1, z, m)
        for x in (-1, 1): f.put(x, 2, z, m)
        f.put(0, 3, z, m)
def beds(f, plants, soil='podzol'):
    for i in range(-2, 3):
        for j in (0, 1): f.put(i, 1, j, soil); f.put(i, 2, j, plants[(i + j * 2) % len(plants)])
def desk(f, *top):
    for i, m in enumerate(top): f.put(i - 1, 1, 0, 'spruce_planks'); m and f.put(i - 1, 2, 0, m)
    f.put(0, 1, 1, 'spruce_stairs[facing=@in]')


def sun_keep(f): f.box(-1, 1, 0, 1, 3, 1, 'cut_copper'); f.put(0, 1, 0, 'blast_furnace[facing=@out,lit=true]'); f.box(0, 4, 1, 0, 6, 1, 'copper_block'); f.put(0, 3, 0, 'copper_bulb[lit=true]')
def sun_free(f): beds(f, ['poppy', 'torchflower', 'orange_tulip'], 'coal_block'); f.put(0, 2, 0, 'campfire[lit=true]')
def sun_share(f):
    for i in (-1, 0, 1): f.put(i, 1, 1, 'cut_copper_stairs[facing=@in]'); f.put(i, 0, 1, 'magma_block')
    f.put(-2, 1, 0, 'copper_block'); f.put(-2, 2, 0, 'lantern')
def road_keep(f): f.box(-2, 1, 1, 1, 1, 1, 'hay_block'); f.put(0, 2, 1, 'hay_block'); f.put(1, 1, 0, 'water_cauldron[level=3]'); f.put(-1, 1, 0, 'brown_wool')
def road_free(f): f.box(-1, 1, 0, 1, 2, 1, 'packed_mud'); f.put(0, 1, 0, 'smoker[facing=@out,lit=true]'); f.put(0, 3, 1, 'mud_brick_wall'); f.put(2, 1, 0, 'barley'); f.put(2, 0, 0, 'farmland[moisture=7]'); f.put(-2, 1, 0, 'barrel[facing=up]')
def road_share(f): f.put(0, 1, 0, 'milestone'); f.put(-1, 1, 1, 'notice_board'); f.put(1, 1, 1, 'barrel[facing=@out]'); f.put(1, 2, 1, 'orange_wool')
def dream_keep(f):
    for i in (-1, 1): f.put(i, 1, 0, 'spruce_slab[type=bottom]'); f.put(i, 2, 0, 'purple_carpet')
    f.put(0, 1, 0, 'purple_bed[facing=@in,part=foot]'); f.put(0, 1, 1, 'purple_bed[facing=@in,part=head]'); f.put(-1, 1, 1, 'purple_wool'); f.put(1, 1, 1, 'white_wool'); f.put(1, 2, 1, 'candle[candles=2,lit=true]')
def dream_free(f): beds(f, ['allium', 'allium', 'cornflower'])
def dream_share(f): f.box(-1, 1, 1, 1, 1, 1, 'white_wool'); f.put(0, 2, 1, 'light_blue_wool'); desk(f, None, 'white_carpet', None); f.put(0, 1, 1, 'white_wool')
def bone_keep(f): f.box(-1, 1, 1, 1, 1, 1, TABLE); f.box(-1, 2, 1, 1, 2, 1, 'brown_carpet'); f.put(-1, 1, 0, 'barrel[facing=up]'); f.put(1, 1, 0, 'potted_fern')
def bone_free(f): beds(f, ['fern', 'azalea', 'flowering_azalea', 'fern'], 'rooted_dirt'); small_tree(f.g, *f.at(0, 1, 1), 3, 'oak', 1.6, 2)
def bone_share(f):
    for i, t in enumerate(('oak', 'cherry', 'birch', 'spruce', 'cherry')): f.put(i - 2, 1, 1, 'podzol'); f.put(i - 2, 2, 1, t + '_sapling')
    f.put(0, 1, 0, 'bone_block[axis=y]'); f.put(0, 2, 0, 'candle[candles=1,lit=true]')
def moon_keep(f): f.put(0, 1, 0, 'spruce_fence'); f.put(0, 2, 0, 'lightning_rod[facing=up]'); f.box(-1, 1, 1, 1, 1, 1, 'iron_block'); f.put(0, 2, 1, 'iron_trapdoor')
def moon_free(f): f.box(-1, 1, 1, 0, 1, 1, 'smooth_quartz'); f.put(-1, 2, 1, 'yellow_wool'); f.put(0, 2, 1, 'yellow_carpet'); f.put(1, 0, 0, 'dirt_path'); f.put(1, 1, 1, 'spruce_fence'); f.put(2, 1, 0, 'white_tulip'); f.put(2, 0, 0, 'grass_block')
def moon_share(f): desk(f, 'white_carpet', 'lantern', 'white_carpet'); f.box(-2, 4, 0, 2, 4, 1, 'awning_blue'); f.box(-2, 1, 1, -2, 3, 1, 'oak_fence'); f.box(2, 1, 1, 2, 3, 1, 'oak_fence')
def seven_keep(f): f.box(-1, 1, 1, 1, 3, 1, 'chiseled_bookshelf[facing=@out]'); f.box(-1, 4, 1, 1, 4, 1, 'spruce_slab[type=bottom]')
def seven_free(f): tent(f, 'green_wool'); f.put(0, 1, -1, 'campfire[lit=true]'); f.put(2, 1, -1, 'dispenser[facing=up]')
def seven_share(f): f.put(0, 0, 1, 'grass_block'); small_tree(f.g, *f.at(0, 0, 1), 3, 'oak', 1.7, 7); f.put(-2, 1, -1, 'barrel[facing=up]'); [f.put(i, 1, -1, 'spruce_stairs[facing=@in]') for i in (-1, 0, 1)]
def heaven_keep(f): [f.box(-1, 1, k, 1, 1 + k, k, 'smooth_quartz') for k in (0, 1, 2)]; [f.put(i, 1 + k, k, 'smooth_quartz_stairs[facing=@in]') for k in (0, 1, 2) for i in (-1, 0, 1)]
def heaven_free(f): f.box(-1, 1, 0, 1, 1, 0, 'spruce_planks'); [f.put(i, 2, 0, m) for i, m in ((-1, 'potted_white_tulip'), (0, 'potted_lily_of_the_valley'), (1, 'potted_pink_tulip'))]; f.box(-2, 1, 1, 2, 1, 1, 'moss_block'); [f.put(i, 2, 1, 'pink_tulip') for i in range(-2, 3)]
def heaven_share(f): f.box(-1, 1, 1, -1, 3, 1, 'oak_fence'); f.box(1, 1, 1, 1, 3, 1, 'oak_fence'); f.box(-1, 4, 1, 1, 4, 1, 'oak_frame[axis=@w]'); f.put(0, 3, 1, 'bell[attachment=ceiling,facing=@out]'); f.put(-1, 1, 0, 'decorated_pot'); f.put(1, 1, 0, 'decorated_pot')
def museum_keep(f): f.box(-1, 1, 1, 1, 3, 1, 'dark_oak_planks'); f.box(-1, 2, 0, 1, 3, 0, 'air'); f.put(0, 2, 1, 'worldkeepers:paper'); f.put(-1, 1, 0, 'red_carpet'); f.put(0, 1, 0, 'red_carpet'); f.put(1, 1, 0, 'red_carpet')
def museum_free(f): f.put(0, 1, 1, 'dark_oak_planks'); f.put(0, 2, 1, 'glass'); f.put(-1, 1, 0, 'cornflower'); f.put(-1, 0, 0, 'grass_block'); f.put(1, 1, 1, 'barrel[facing=up]')
def museum_share(f): f.box(-1, 1, 1, 1, 3, 1, 'spruce_planks'); f.put(-1, 2, 0, 'ladder[facing=@out]'); f.put(-1, 1, 0, 'ladder[facing=@out]'); f.put(1, 1, 0, 'slate_shingle'); f.put(1, 2, 0, 'slate_shingle_slab[type=bottom]')
def shop_keep(f): f.box(-1, 1, 1, 1, 1, 1, 'worldkeepers:chalk'); f.put(0, 2, 1, 'worldkeepers:blueprint'); f.put(0, 1, 0, 'white_carpet')
def shop_free(f): f.put(0, 1, 1, 'worldkeepers:paper'); f.put(0, 2, 1, 'worldkeepers:chalk'); f.put(1, 1, 0, 'worldkeepers:paper'); f.put(-1, 1, 1, 'worldkeepers:blueprint'); f.put(-1, 0, 0, 'grass_block'); f.put(-1, 1, 0, 'white_tulip')
def shop_share(f): f.put(-1, 1, 1, 'crafting_table'); f.put(0, 1, 1, 'worldkeepers:blueprint'); f.put(1, 1, 1, 'spruce_planks'); f.put(1, 2, 1, 'worldkeepers:paper'); f.put(-1, 2, 1, 'lantern')


ARRIVALS = {'buried_sun': (sun_keep, sun_free, sun_share), 'last_migration': (road_keep, road_free, road_share), 'sleeping_kingdom': (dream_keep, dream_free, dream_share), 'bone_orchard': (bone_keep, bone_free, bone_share), 'borrowed_moon': (moon_keep, moon_free, moon_share),
            'seventh_expedition': (seven_keep, seven_free, seven_share), 'false_heaven': (heaven_keep, heaven_free, heaven_share), 'museum': (museum_keep, museum_free, museum_share), 'workshop': (shop_keep, shop_free, shop_share)}
for k, (w_, three) in enumerate(ARRIVALS.items()):
    for o_, draw_ in zip(('keep', 'free', 'share'), three): lot(w_, o_, draw_)
    overlay(f'arm_{w_}', 5 + (0, 1, 0, -1)[k % 4], T + 7 - k // 2 - k // 8, (1, 0, -1, 0)[k % 4], (1, 1, 1), (0, 0, 0))(lambda g, w_=w_: g.set(0, 0, 0, 'arm_' + w_))
    overlay(f'rota_{w_}', *((-3, T + 1, -1), (-3, T + 1, 0), (-3, T + 1, 1), (3, T + 1, -1), (3, T + 1, 0), (3, T + 1, 1), (-1, T + 1, 3), (0, T + 1, 3), (1, T + 1, 3))[k], (1, 1, 1), (0, 0, 0))(lambda g: g.set(0, 0, 0, 'rota_slate'))


@overlay('second_furnace', 24 + 7, T, -25 + 6, (5, 6, 5))
def second_furnace(g):
    f = F(g, 2, 0, 2, 'west'); f.box(-1, 1, 0, 1, 3, 1, 'valley_brick'); f.put(0, 1, 0, 'blast_furnace[facing=@out,lit=true]'); f.put(0, 2, 0, 'copper_bulb[lit=true]')


@overlay('arch_open', 76, 0, 0, (11, 10, 9), (5, 0, 4))
def arch_open(g):
    """The brick comes out, and there has been a road behind it all the time."""
    for x in range(0, 11):
        for z in range(2, 7):
            g.set(x, 0, z, PAVE)
            for y in range(1, 7):
                if y < 6 or z in (3, 4, 5): g.set(x, y, z, 'air')
    for x, z in ((1, 1), (1, 7), (9, 1), (9, 7)): g.set(x, 1, z, 'valley_brick'); g.set(x, 2, z, 'valley_brick_slab[type=bottom]' if x < 5 else 'brass_lamp')


@overlay('road_keep', 0, 0, -86, (9, 7, 4), (4, 0, 2))
def road_keep_gate(g):
    g.box(0, 1, 1, 0, 4, 1, 'oak_frame[axis=y]'); g.box(8, 1, 1, 8, 4, 1, 'oak_frame[axis=y]'); g.box(0, 5, 1, 8, 5, 1, 'oak_frame[axis=x]')
    for x in range(1, 8): x in (3, 4, 5) or g.box(x, 1, 1, x, 3, 1, 'spruce_fence')
    g.set(3, 4, 1, 'lantern[hanging=true]'); g.set(2, 1, 2, 'barrel[facing=up]')


@overlay('road_free', 12, 0, -90, (12, 11, 10), (6, 0, 5))
def road_free_inn(g):
    """A second inn, outside the gate, opened within the week."""
    house(F(g, 10, 0, 1, 'north'), 10, 7, 'lodge', 1, 'spruce_planks', 'spruce_planks', 'reed_thatch', 'w', doors='acacia', seed=11)


@overlay('road_share', 0, 0, -86, (13, 6, 3), (6, 0, 1))
def road_share_lamps(g): lamp_post(g, 1, 0, 1); lamp_post(g, 11, 0, 1); g.set(2, 1, 1, 'rota_slate')


PAPER_CELLS = []


def paper_cells():
    """Outer street near the three gates: which cells turn to paper for a night. Everything one can use stays."""
    if PAPER_CELLS: return PAPER_CELLS
    if 'g' not in CITY: raise RuntimeError('the city has to be drawn first')
    g = CITY['g']; keep = re.compile('air|water|_bed|door|chest|barrel|furnace|smoker|lantern|lamp|table|ladder|bell|sign|jar|candle|campfire|cauldron|stand|lectern|grave|stone_bricks|_stairs|first_|target|loom|hive|nest|rope|board|wall|pot|vine|farmland|rail')
    for i in range(SIZE[0]):
        for j in range(SIZE[2]):
            x, z = i - C, j - C; r = math.hypot(x, z)
            if not 53 < r < 71: continue
            d = min(math.hypot(x, z + 64), math.hypot(x, z - 64), math.hypot(x + 64, z)); n = math.sin(x * .7) + math.cos(z * .6 + x * .2)
            if d > 17 + 3 * n: continue
            for y in range(G - 1, G + 26):
                b = g.get(i, y, j)
                if b and not keep.search(b): PAPER_CELLS.append((i, y, j, b))
    return PAPER_CELLS


PAPER = (SIZE[0], G + 30, SIZE[2])


@build('paper_street', PAPER, base=(C, G, C))
def paper_street(g):
    for x, y, z, b in paper_cells(): g.set(x, y, z, 'worldkeepers:chalk' if 'frame' in b else 'worldkeepers:blueprint' if (x * 7 + y * 3 + z) % 11 == 0 else 'worldkeepers:paper')
@build('paper_street_back', PAPER, base=(C, G, C))
def paper_street_back(g):
    for x, y, z, b in paper_cells(): g.set(x, y, z, b)


@overlay('paper_wall', -84, 0, 6, (3, 5, 5))
def paper_wall(g): g.box(0, 1, 0, 0, 3, 3, 'worldkeepers:paper'); g.box(1, 2, 0, 1, 2, 2, 'red_wool')


# --- the valley -------------------------------------------------------------------------------------------------------
PALE = mix(('pale_grass', 7), ('worldkeepers:paper', 1), ('pale_grass', 3))
OLD = mix(('road_cobble', 5), ('mossy_cobblestone', 3), ('gravel', 2), ('coarse_dirt', 2), ('grass_block', 2))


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


def leaning(g, x, y, z, h, w, m, lean=(.2, 0), taper=.5):
    """A standing stone that has had enough of standing."""
    for k in range(-2, h): q = w * (1 - (1 - taper) * max(k, 0) / h); X, Z = x + lean[0] * k, z + lean[1] * k; g.box(round(X - q), y + k, round(Z - q * .7), round(X + q), y + k, round(Z + q * .7), m)


MARKSTONES = mix(('worldkeepers:mark_stone', 5), ('road_cobble', 2), ('stone_bricks', 1))
BOARDS = mix(('spruce_planks', 5), ('dark_oak_planks', 1))


@build('survey_marker', (57, 34, 57), base=(28, 2, 28))
def survey_marker(g):
    """The old stone leans in a ring of pale grass. Everything the paleness has reached is half paper, the great elm exactly half."""
    c = 28; blob(g, c, 2, c, 23, LAWN, 4); blob(g, c, 2, c, 15, PALE, 8, .8); blob(g, c + 1, 2, c, 6, mix(('worldkeepers:paper', 3), ('worldkeepers:blueprint', 1), ('pale_grass', 3)), 2); g.where(0, 3, 0, 56, 14, 56, lambda X, Y, Z: np.hypot(X - c, Z - c) < 14, 'air')
    roadway(g, 2, [(28, 56), (27, 44), (21, 30), (27, 14), (28, 0)], 1)
    leaning(g, c + 2, 3, c, 13, 2.4, MARKSTONES, (.24, -.05)); g.set(c + 1, 3, c + 2, 'worldkeepers:mark_stone')
    for k, a in enumerate(range(15, 375, 40)):                                      # the ring: as many stones as roads, some lie down
        x, z = c + round(17 * math.cos(math.radians(a))), c + round(17 * math.sin(math.radians(a)))
        if abs(x - c) < 5: continue
        if k % 4 == 2: g.box(x - 2, 3, z, x + 2, 4, z + 1, MARKSTONES)
        else: leaning(g, x, 3, z, 5 + k % 3 * 2, 1.2, MARKSTONES if k % 2 else mix(('worldkeepers:paper', 4), ('worldkeepers:chalk', 2)), (.12 * (k % 3 - 1), .1 * (k % 2)), .7)
    for i in range(-13, 14):                                                         # somebody has tried to measure it
        for x, z in ((c + i, c + 9), (c + 9, c + i)): g.get(x, 2, z) in (None, 'rut', 'gravel', 'road_kerb') or g.soft(x, 3, z, 'worldkeepers:chalk_line')
    g.tree(43, 3, 41, 'oak', 15); half = g.a[43:57, 3:, 30:55]
    for name, new in (('oak_log', 'worldkeepers:paper_log'), ('oak_leaves', 'worldkeepers:paper_leaves')): ids = [i for i, n in enumerate(g.names, 1) if n.partition('[')[0] == name]; half[np.isin(half, ids)] = g.id(new)
    X, Z = 12, 16                                                                    # the surveyors' tripod, with a seat for whoever counts
    for a, b in ((-4, -3), (4, -3), (0, 5)): g.line((X + a, 3, Z + b), (X + a * .25, 14, Z + b * .25), 'stripped_spruce_log[axis=y]')
    g.box(X - 2, 14, Z - 2, X + 2, 14, Z + 2, 'spruce_planks'); g.ladder(X, 3, Z - 1, 12, 'south'); g.box(X, 3, Z - 2, X, 13, Z - 2, 'spruce_log[axis=y]'); g.set(X, 14, Z - 1, 'spruce_trapdoor[half=top]'); [g.set(X + a, 15, Z + b, 'spruce_fence') for a in (-2, 2) for b in (-2, 0, 2)]; g.set(X + 1, 15, Z + 1, 'theodolite'); g.set(X, 15, Z + 2, 'barrel[facing=up]')
    for x in (37, 41): g.box(x, 3, 34, x, 4, 34, 'oak_fence')                       # a gate whose hinge is a chalk line
    g.set(38, 3, 34, 'oak_fence_gate[facing=south,open=true]'); g.set(39, 3, 34, 'worldkeepers:chalk_line'); g.set(40, 3, 34, 'worldkeepers:chalk_line'); g.mark('sign:A gate. One hinge is iron. The other is a chalk line.', 39, 3, 36)
    for x, z, h in ((8, 40, 9), (50, 14, 11), (14, 48, 7)): g.tree(x, 3, z, 'birch' if h < 10 else 'oak', h)
    g.rocks(6, 3, 30, 2.4, MARKSTONES); g.set(33, 3, 25, 'worldkeepers:paper_grass'); g.set(35, 3, 31, 'worldkeepers:paper_grass'); g.crates(9, 3, 21, 3)
    g.mark('item:survey_peg', c, 3, c + 3); g.mark('npc:crane', c - 4, 3, c + 5); g.mark('mob:white_blackbird:2', c + 4, 3, c - 6); g.mark('point:marker', c - 2, 3, c + 6); g.mark('sign:420. The number is right. The paces are not.', c + 4, 3, c + 4); trim(g, 2, 3, 3)


def dead_elm(g, x, y, z):
    for i, j in ((0, 0), (1, 0), (0, 1), (1, 1)): g.box(x + i, y - 2, z + j, x + i, y + 11 - i * 2 - j, z + j, 'stripped_dark_oak_log[axis=y]')
    for (a, b, c), (d, e, f_) in (((0, 9, 0), (-7, 15, -2)), ((-4, 12, -1), (-8, 13, 4)), ((1, 10, 1), (7, 16, 4)), ((5, 14, 3), (9, 14, -2)), ((0, 11, 0), (1, 18, -5)), ((1, 7, 0), (6, 9, -5)), ((0, 8, 1), (-3, 12, 7))): g.line((x + a, y + b, z + c), (x + d, y + e, z + f_), 'dark_oak_wood', .4)
    for i, j in ((-1, 0), (2, 1), (0, 2), (1, -1), (-1, 1)): g.set(x + i, y + 1, z + j, 'dark_oak_wood')


@build('turnaround', (99, 44, 99), base=(49, 4, 49))
def turnaround(g):
    """The old road comes in, goes round, climbs over itself and stops in the air. The piece that is missing has got up and left."""
    c = 49; d = lambda X, Z: np.hypot(X - c, Z - c); g.where(0, 1, 0, 98, 4, 98, lambda X, Y, Z: d(X, Z) < 45, 'dirt'); blob(g, c, 4, c, 45, LAWN, 6); g.where(0, 5, 0, 98, 34, 98, lambda X, Y, Z: d(X, Z) < 43, 'air')
    g.where(0, 4, 0, 98, 4, 98, lambda X, Y, Z: (d(X, Z) < 30) & (g.noise(X, Z, 7, 4) > .35), PALE)
    ring_ = [(c + 21 * math.cos(t), c + 21 * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 30)]; roadway(g, 4, ring_, 1); roadway(g, 4, [(0, c + 13), (c - 36, c + 12), (c - 21, c + 3)], 1); roadway(g, 4, [(98, c - 9), (c + 34, c - 8), (c + 21, c)], 1); roadway(g, 4, [(c + 21, c), (c + 8, c - 3), (c - 6, c + 1), (c - 21, c + 3)], 2)
    A0, A1 = math.radians(205), math.radians(545)                                  # the ramp: once round the meadow and broken off over the way out
    for k in range(900):
        t = k / 899; a = A0 + (A1 - A0) * t * .86; y = 4 + round(24 * t); r0 = 36
        if t > .93 and g.rng.random() < (t - .93) * 9: continue
        for w in np.arange(-3.4, 3.5, .5):
            x, z = round(c + (r0 + w) * math.cos(a)), round(c + (r0 + w) * math.sin(a)); u = abs(w)
            if y > 5: g.set(x, y - 1, z, 'stone_bricks')
            g.set(x, y, z, 'road_kerb' if u > 2.4 else 'kept_road' if .7 < u < 1.8 else 'road_cobble')
            if u > 3 and y > 6 and g.rng.random() < .97 - t * .5: g.set(x, y + 1, z, 'road_cobble_wall')
    for k in range(13):                                                             # its arches
        t = .16 + k * .066; a = A0 + (A1 - A0) * t * .86; y = 4 + round(24 * t) - 2
        for w in (-2.5, -1.5, -.5, .5, 1.5, 2.5):
            for e in (-.03, 0, .03): x, z = round(c + (36 + w) * math.cos(a + e)), round(c + (36 + w) * math.sin(a + e)); g.box(x, 4, z, x, y, z, RUBBLE)
        for s_ in (-1, 1):
            for q in range(1, 4): b = a + s_ * (.03 + q * .024); [g.box(round(c + (36 + w) * math.cos(b)), y - 3 + q, round(c + (36 + w) * math.sin(b)), round(c + (36 + w) * math.cos(b)), y, round(c + (36 + w) * math.sin(b)), 'stone_bricks') for w in (-2.5, -1.5, -.5, .5, 1.5, 2.5) if y - 3 + q > 4]
    end = A0 + (A1 - A0) * .85 * .86; x, z = round(c + 36 * math.cos(end)), round(c + 36 * math.sin(end)); y = 4 + round(24 * .85); g.mark('chest:worldkeepers:traveller', x, y + 1, z); g.mark('sign:The rest of this road has gone for a walk.', round(c + 34 * math.cos(end - .1)), y + 1, round(c + 34 * math.sin(end - .1)))
    for k, a in enumerate((20, 47, 75, 100, 128, 152, 262, 290, 318)): x, z = c + round(29 * math.cos(math.radians(a))), c + round(29 * math.sin(math.radians(a))); g.rocks(x, 5, z, 1.6 + k % 3 * .6, COB) if k % 3 else g.bush(x, 5, z, 'oak', 1.8)
    dead_elm(g, c - 11, 4, c - 12); g.mark('point:elm', c - 8, 5, c - 10)
    for k, (x, z) in enumerate(((c + 11, c + 13), (c - 14, c + 13), (c + 14, c - 12))): g.set(x, 5, z, 'road_cobble'); g.set(x, 6, z, 'third_stone' if k == 2 else 'milestone')
    g.mark('point:third_stone', c + 14, 5, c - 10); g.set(c - 2, 5, c + 26, 'dropped_lantern'); g.mark('point:lantern', c - 2, 5, c + 27)
    g.set(c + 30, 4, c - 7, 'road_end'); g.mark('point:road_end', c + 29, 5, c - 5); g.mark('boss:lost_mile', c, 5, c); g.mark('rematch:lost_mile', c - 27, 5, c + 17); g.box(c - 28, 5, c + 16, c - 26, 7, c + 18, 'air'); g.mark('point:turnaround_in', c - 32, 5, c + 12); g.mark('item:survey_peg', c + 26, 5, c - 10); g.mark(lost('turnaround'), c - 11, 5, c - 9)
    g.mark('sign:TURN BACK.', c - 41, 5, c + 17); g.mark('point:turnaround_late', c - 28, 5, c + 9); trim(g, 4, 6, 2)


@build('museum_porch', (79, 46, 69), base=(39, 3, 52))
def museum_porch(g):
    """A stone porch in a hillside, with nothing behind it. Only the road arrives here."""
    X, Z = np.meshgrid(np.arange(79), np.arange(69), indexing='ij'); h = 25 * np.clip(1 - ((X - 39) / 39) ** 2 - ((Z - 20) / 27) ** 2, 0, 1) ** .7 + g.noise(X, Z, 9, 2) * 2.6; h = np.where(Z < 45, h, 0); step = np.floor(h / 4) * 4 + np.clip((h % 4 - 2.6) * 3, 0, 4); h = np.where((h > 3) & (g.noise(X, Z, 14, 7) > -.25), step, h).clip(0, 28)[:, None, :]
    g.where(0, 0, 0, 78, 34, 68, lambda X, Y, Z: (Y < 3 + h) & (h > .6), ROCK); top = np.floor(h) + 3; slope = np.maximum.reduce([abs(np.roll(top, 1, 0) - top), abs(np.roll(top, 1, 2) - top)])
    g.where(0, 0, 0, 78, 35, 68, lambda X, Y, Z: (Y <= top) & (Y > top - 2) & (h > .6) & (slope < 3), LAWN); f = F(g, 31, 3, 45, 'south')
    f.box(-3, 0, -9, 19, 0, 7, 'smooth_stone'); f.box(-2, 1, -9, 18, 22, 1, 'air'); f.box(-3, 1, 5, 19, 15, 7, 'limewash'); f.box(0, 1, 0, 16, 12, 5, 'limewash'); f.box(2, 1, 0, 14, 11, 4, 'air'); f.box(2, 0, 0, 14, 0, 4, 'polished_andesite')
    for i in range(3): f.box(-4 - i, -i, -10 - i, 20 + i, -i, -10 - i, 'smooth_stone_slab[type=bottom]' if i == 0 else 'smooth_stone')
    for x in (-1, 3, 6, 10, 13, 17):
        f.box(x, 2, -6, x, 11, -6, 'quartz_pillar[axis=y]'); f.put(x, 12, -6, 'chiseled_quartz_block'); f.put(x, 1, -6, 'chiseled_quartz_block')
        for a, b in ((-1, 0), (1, 0), (0, -1), (0, 1)): f.put(x + a, 1, -6 + b, 'smooth_quartz_slab[type=bottom]'); f.put(x + a, 12, -6 + b, 'smooth_quartz_slab[type=top]')
    f.box(-3, 13, -8, 19, 13, 4, 'smooth_stone'); f.box(-3, 14, -8, 19, 14, 4, 'limewash')
    for i in range(0, 12):                                                          # pediment, with the emblem nobody recognises
        q = 15 + i // 2; f.box(i - 4, q, -9, 20 - i, q, 4, 'slate_shingle')
        if i < 10: f.box(i - 1, q, -8, 17 - i, q, -8, 'limewash')
    f.ring = None; [f.put(8 + a, 17 + b, -9, 'gold_block') for a, b in ((-1, 0), (1, 0), (0, 1), (0, -1))]; f.put(8, 17, -9, 'glowstone')
    f.box(5, 1, 4, 11, 8, 5, 'worldkeepers:gateway_stone'); f.box(7, 1, 3, 9, 4, 4, 'air'); f.box(7, 1, 5, 9, 4, 5, 'worldkeepers:paper'); f.mark('gate:museum', 8, 1, 4)
    for x in (3, 13): f.put(x, 1, 2, 'brass_lamp'); f.put(x, 1, 4, 'potted_fern'); f.put(x, 11, 2, 'chain[axis=y]'); f.put(x, 10, 2, 'brass_lamp')
    for x in (2, 14): f.put(x, 1, -2, 'smooth_stone')
    f.mark('point:porch', 8, 1, -4); f.mark('sign:MUSEUM. 1.', 4, 1, -11); f.mark('sign:Opening hours: always. Nobody has come so far.', 11, 1, 2)
    for k, (x, z, m) in enumerate(((27, 58, 'red_terracotta'), (51, 58, 'polished_diorite'), (25, 65, None), (54, 65, 'polished_diorite'))):       # plinths along the way up
        g.box(x - 1, 4, z - 1, x + 1, 5, z + 1, 'smooth_quartz'); g.set(x, 5, z, 'plinth')
        if m: g.box(x, 6, z, x, 8, z, m); g.box(x - 1, 8, z, x + 1, 8, z, m); g.set(x, 9, z, 'chiseled_quartz_block') if k != 1 else None
    g.mark('sign:MAN WITH HAT (hat on loan)', 25, 4, 59); g.mark('sign:WOMAN WITHOUT HEAD (head on loan)', 53, 4, 59); g.mark('sign:PLINTH. Empty. Do not stand on the plinth.', 25, 4, 67); g.set(27, 4, 65, 'smooth_quartz_stairs[facing=west]')
    roadway(g, 3, [(39, 68), (40, 62), (39, 57)], 0)
    for x in (32, 46):                                                               # banners along the way up
        for z in (57, 62, 67): g.box(x, 4, z, x, 13, z, 'stripped_dark_oak_log[axis=y]'); g.set(x, 14, z, 'brass_lamp'); [g.set(x + (1 if x < 39 else -1), y, z, 'yellow_wool' if y in (12, 7) else 'red_wool') for y in range(7, 13)]; g.set(x + (1 if x < 39 else -1), 13, z, 'dark_oak_fence')
    X_, Z_ = 66, 58                                                                  # a head, on loan
    g.sphere(X_, 9, Z_, 6, 'smooth_quartz', squash=1.25); [g.sphere(X_ + round(4.6 * math.cos(k * .9)), 14 + k % 2, Z_ - 1 + round(4.6 * math.sin(k * .9)), 2.3, 'diorite') for k in range(7)]; g.sphere(X_, 16, Z_ - 1, 3, 'diorite'); g.box(X_ - 1, 7, Z_ + 5, X_ + 1, 10, Z_ + 7, 'smooth_quartz'); [g.box(X_ + a - 1, 11, Z_ + 4, X_ + a + 1, 11, Z_ + 6, 'gray_concrete') for a in (-3, 3)]; g.box(X_ - 2, 5, Z_ + 5, X_ + 2, 5, Z_ + 6, 'gray_concrete')
    g.mark('sign:VISITOR, about four hundred years old. Please do not feed.', X_ - 3, 4, Z_ + 9); g.rocks(X_ - 8, 4, Z_ - 2, 2, 'smooth_quartz')
    top_ = int(top[20, 0, 22])                                                       # STAFF ONLY, a little way up the back of the hill
    g.box(14, 4, 38, 22, 9, 44, ROCK); g.box(15, 4, 39, 21, 7, 43, 'air'); g.box(15, 3, 39, 21, 3, 43, 'polished_andesite'); g.box(17, 4, 44, 19, 7, 46, 'air'); g.box(16, 4, 44, 20, 7, 44, 'limewash'); g.box(18, 4, 44, 18, 5, 44, 'air'); g.door(18, 4, 44, 'dark_oak', 'south'); g.box(17, 3, 45, 19, 3, 48, 'smooth_stone')
    for k, m in enumerate(('red_wool', 'black_wool', 'blue_wool', 'green_wool', 'yellow_wool')): g.set(15 + k + (k > 2), 6, 39, 'dark_oak_fence'); g.set(15 + k + (k > 2), 5, 39, m)
    g.set(21, 4, 41, 'barrel[facing=up]'); g.set(21, 5, 41, 'lantern'); g.set(15, 4, 41, 'decorated_pot'); g.mark('chest:worldkeepers:traveller', 21, 4, 42); g.mark('sign:STAFF ONLY. There are none.', 20, 4, 46); g.mark('sign:CLOAKROOM. Coats left for longer than 200 years are kept.', 18, 4, 40)
    for x, z, n in ((12, 20, 8), (62, 24, 10), (24, 9, 9), (52, 10, 7), (70, 36, 8), (8, 38, 9)): y = int(top[x, 0, z]) + 1; g.tree(x, y, z, 'spruce', n)
    for x, z in ((9, 47), (59, 46)): g.rocks(x, 4, z, 3)
    g.set(44, 4, 63, 'milestone')


def windmill(g, x, y, z):
    g.tower(x, y, z, 5, 15, 'limewash', roof='slate_shingle', floors=5, trim='valley_brick', door='south'); f = F(g, x, y + 12, z + 7, 'south')
    for i in range(1, 9):
        for a, b, m, n in ((i, i, 1, 0), (-i, i, 0, 1), (-i, -i, -1, 0), (i, -i, 0, -1)): f.put(a, b, 0, 'oak_frame[axis=@w]'); i > 1 and f.put(a + m, b + n, 0, 'white_wool' if (i + a) % 4 else 'spruce_fence')
    f.box(0, 0, -1, 0, 0, 2, 'oak_frame[axis=@d]')


def plan_nethercote():
    p = Plan(42, 38, 9); p.way([(-42, -6), (-24, -4), (-8, 2), (10, 0), (26, 6), (42, 4)], 4); p.way([(-6, 2), (-10, 16), (-4, 28), (4, 42)], 3); p.way([(8, 0), (14, -14), (4, -26), (-12, -24), (-14, -6)], 3)
    p.reserve(-9, 5, -18, -8, 0); p.reserve(14, 32, 14, 30, 0); p.reserve(20, 34, -30, -14, 0); p.homes = []
    for i, (role, w, d, near, o) in enumerate([('plain', 9, 8, (-22, 6), dict(n=2, doors='warped', who='hettie')), ('weaver', 8, 8, (-26, -16), dict(n=1, base='limewash')), ('geese', 8, 7, (4, 10), dict(n=1, base='limewash', doors='crimson')), ('brewer', 9, 9, (-18, 26), dict(n=2, wall='valley_brick', base='valley_brick', doors='oak')),
                                               ('poor', 7, 7, (6, 30), dict(n=1, base='limewash', doors='birch')), ('widow', 7, 7, (-4, -32), dict(n=1, base='road_cobble', green=True, doors='mangrove')), ('joiner', 9, 8, (30, 0), dict(n=2, doors='spruce')), ('watch', 7, 8, (-34, 2), dict(n=2, ridge='d', doors='dark_oak'))]):
        q = p.place(w, d, near); q and p.homes.append((role, w, d, q, dict(seed=i + 20, roof='reed_thatch') | o))
    p.gardens = []
    for i in range(12): t = i * 2.4; q = p.plot(8, 7, (26 * math.cos(t), 26 * math.sin(t))); q and p.gardens.append((*q, 8, 7, ('veg', 'barley', 'orchard', 'hens', 'barley', 'laundry')[i % 6], i + 50))
    return p


@build('nethercote', (87, 38, 87), base=(43, 6, 43))
def nethercote(g):
    """Eight houses at the far end of the old road, and a field that has stopped being one."""
    p = plan_nethercote(); h = ground_of(p, lambda x, z: 0); s = np.pad(p.street, 1)[:, None, :]; r = np.hypot(*np.meshgrid(np.arange(87) - 43, np.arange(87) - 43, indexing='ij'))[:, None, :]
    g.where(0, 2, 0, 86, 6, 86, lambda X, Y, Z: r < 40, 'dirt'); g.where(0, 6, 0, 86, 6, 86, lambda X, Y, Z: r < 40, LAWN); g.where(0, 6, 0, 86, 6, 86, lambda X, Y, Z: s & (r < 43), LANE); g.where(0, 7, 0, 86, 26, 86, lambda X, Y, Z: r < 41, 'air')
    X, Z = 70, 44; g.sphere(X, 11, Z, 6, 'white_concrete', t=1, inside='air'); g.where(X - 7, 11, Z - 7, X + 7, 18, Z + 7, lambda A, B, C_: (np.hypot(np.hypot(A - X, B - 11), C_ - Z) < 6.3) & (np.hypot(np.hypot(A - X, B - 11), C_ - Z) > 4.9), 'magenta_terracotta'); g.disc(X, 6, Z, 4, 'packed_mud'); g.disc(X, 7, Z, 3, 'spruce_planks')      # the turnip
    for a, b in ((2, 0), (-2, 1), (0, -2), (1, 2)): g.line((X, 17, Z), (X + a * 2, 23, Z + b * 2), 'moss_block', .4); g.set(X + a * 2, 24, Z + b * 2, 'oak_leaves[persistent=true]'); g.set(X + a * 2 + (a > 0) - (a < 0), 24, Z + b * 2, 'oak_leaves[persistent=true]')
    g.box(X, 8, Z + 3, X, 9, Z + 6, 'air'); g.set(X, 7, Z + 5, 'spruce_planks'); g.set(X, 7, Z + 6, 'spruce_stairs[facing=north]'); g.set(X - 2, 8, Z, 'red_bed[part=foot,facing=north]'); g.set(X - 2, 8, Z - 1, 'red_bed[part=head,facing=north]'); g.set(X + 2, 8, Z, 'barrel[facing=up]'); g.set(X, 14, Z, 'lantern[hanging=true]'); g.set(X, 15, Z, 'chain[axis=y]'); g.mark('chest:worldkeepers:traveller', X + 2, 8, Z - 2); g.mark("sign:The Second Largest Turnip in the World. We do not talk about the largest.", X + 3, 7, Z + 7); g.box(X + 5, 7, Z - 7, X + 7, 18, Z + 7, 'air')
    for role, w, d, (x, z, front, _), o in p.homes: house(F(g, x + 43, 6, z + 43, front), w, d, role, **o)
    for x, z, w, d, kind, i in p.gardens: garden(g, x + 43, 6, z + 43, w, d, kind, i)
    for x in range(-9, 6):                                                       # the green
        for z in range(-18, -7):
            if (x + 2) ** 2 / 20 + (z + 13) ** 2 / 8 < 1: g.set(x + 43, 6, z + 43, 'water'); g.set(x + 43, 5, z + 43, 'clay')
    small_tree(g, 48, 6, 34, 8, 'oak', 3.6, 3); g.set(45, 7, 36, 'spruce_stairs[facing=north]'); g.mark('mob:gate_goose:4', 36, 7, 36); g.mark('npc:old_harl', 44, 7, 37)
    windmill(g, 43 + 27, 6, 43 - 22)
    x0, z0 = 43 + 14, 43 + 14; f = F(g, x0, 6, z0, 'north'); g.box(x0, 6, z0, x0 + 18, 6, z0 + 16, PALE); g.box(x0 + 2, 6, z0 + 2, x0 + 16, 6, z0 + 14, mix(('worldkeepers:paper', 5), ('worldkeepers:blueprint', 1)))
    for i in range(19):
        for j in (0, 16): g.set(x0 + i, 7, z0 + j, 'road_cobble_wall')
    for j in range(17):
        for i in (0, 18): (j not in (7, 8)) and g.set(x0 + i, 7, z0 + j, 'road_cobble_wall')
    for i, j in ((4, 4), (4, 12), (14, 4), (14, 12)): g.set(x0 + i, 6, z0 + j, 'bare_patch')
    g.mark('boss:blank_acre', x0 + 9, 7, z0 + 8); g.mark('rematch:blank_acre', x0 - 2, 7, z0 + 5); g.mark('point:blank_acre', x0 - 2, 7, z0 + 8); g.mark("sign:Cobb's field. Barley, mostly.", x0 - 2, 7, z0 + 10)
    for x, z in ((-30, -8), (-10, 5), (12, 3), (28, 9), (10, -12), (-8, 18)):
        lamp_post(g, x + 43, 6, z + 43)
    f = F(g, 43 - 34, 6, 43 + 30, 'east'); f.box(0, 0, 0, 13, 0, 9, 'road_cobble'); f.box(0, 1, 0, 13, 7, 9, BOARDS); f.box(1, 1, 1, 12, 7, 8, 'air'); f.box(5, 1, 0, 8, 5, 0, 'air'); [f.box(a, 1, b, a, 7, b, 'oak_frame[axis=y]') for a in (0, 4, 9, 13) for b in (0, 9)]; gable(f, 0, 13, 0, 9, 7, 'w', 'reed_thatch', BOARDS, steep=True)    # the tithe barn
    for a, b, h in ((1, 8, 5), (3, 8, 4), (11, 8, 5), (12, 6, 3), (1, 5, 2)): f.box(a, 1, b, a, h, b, 'hay_block[axis=y]')
    f.mark('sign:Barn. The hay remembers a better summer.', 9, 1, -1); f.box(9, 1, 7, 12, 4, 8, 'hay_block[axis=y]'); f.box(9, 5, 1, 12, 5, 8, 'spruce_planks'); f.box(12, 1, 2, 12, 5, 2, 'ladder[facing=@left]'); f.box(9, 6, 1, 9, 6, 8, 'spruce_fence'); f.mark('chest:hamlet', 10, 6, 7); f.mark('mob:tattler:1', 10, 6, 4)
    X, Z = 41, 50                                                                    # the maypole
    g.box(X, 7, Z, X, 24, Z, 'stripped_oak_log[axis=y]'); g.ring(X, 22, Z, 2, 'orange_wool'); g.set(X, 25, Z, 'brass_lamp')
    for k, m in enumerate(('red', 'white', 'blue', 'yellow', 'green', 'white', 'orange', 'light_blue')):
        a = k * math.pi / 4; pts = [(X + (2 + 5 * t) * math.cos(a + t * .9), 22 - 15 * t ** 1.4, Z + (2 + 5 * t) * math.sin(a + t * .9)) for t in np.linspace(0, 1, 14)]; [g.soft(round(x), round(y), round(z), m + '_wool') for x, y, z in pts]
    X, Z = 70, 22; g.mark('point:sail_hub', X, 18, Z + 8); g.mark('point:sail_side', X + 7, 7, Z + 8); g.set(X + 2, 7, Z + 8, 'sail_handle'); g.mark('sign:DO NOT HOLD ON TO THE SAILS. (Everybody does.)', X + 4, 7, Z + 8); g.cone(X - 9, 7, Z + 12, 3, 5, 'hay_block')
    for x, z in ((14, 22), (20, 74), (66, 74), (76, 52), (30, 10), (60, 8)): g.tree(x, 7, z, 'oak', 10)
    for x, z in ((24, 60), (33, 72)): g.cone(x, 7, z, 2.6, 5, 'hay_block'); g.set(x, 12, z, 'spruce_fence')
    trim(g, 6, 5, 4); g.mark('point:nethercote_green', 40, 7, 41); g.mark(lost('nethercote'), 41, 7, 28); g.mark('sign:Nethercote. Firstmark 4 miles.', 3, 7, 34)


def waystation(g, x, y, z, ruined, lamp='waystation_lamp_cold'):
    """A stone shelter on the road: a roof, two benches, a lamp that keeps Drafts away."""
    f = F(g, x, y, z, 'south'); W, D = 11, 7; f.box(0, -3, 0, W - 1, -1, D - 1, COB); f.box(0, 0, 0, W - 1, 0, D - 1, 'smooth_stone'); f.box(0, 1, 0, W - 1, 8, D - 1, 'air'); f.box(0, 1, D - 1, W - 1, 3, D - 1, RUBBLE); f.box(0, 1, 2, 0, 3, D - 2, RUBBLE); f.box(W - 1, 1, 2, W - 1, 3, D - 2, RUBBLE)
    for a in (0, 5, 10): f.box(a, 1, 0, a, 3, 0, 'oak_frame[axis=y]')
    f.box(0, 4, 0, W - 1, 4, 0, 'oak_frame[axis=@w]'); f.box(0, 4, D - 1, W - 1, 4, D - 1, 'oak_frame[axis=@w]'); gable(f, 0, W - 1, 0, D - 1, 4, 'w', 'slate_shingle', 'limewash')
    furnish(f, 1, W - 2, 2, D - 2, 0, 'bed chest barrel chair hay furnace bed'.split(), {(5, 2), (5, 3)}, True, bed='brown', lamp=0 if ruined else 3)
    f.put(-3, 1, -1, 'road_cobble'); f.put(-3, 2, -1, 'road_cobble_wall'); f.put(-3, 3, -1, 'road_cobble_wall'); f.put(-3, 4, -1, lamp); f.box(-5, 0, -3, W, 0, -1, OLD)
    if ruined:
        r = random.Random(x + z)
        for a in range(-1, W + 1):
            for b in range(-1, D + 1):
                for c in range(4, 9):
                    if r.random() < .45 + .3 * (a > 5): f.put(a, c, b, 'air')
        for _ in range(9): f.put(r.randint(1, 9), 1, r.randint(1, 5), r.choice(['cobweb', 'mossy_cobblestone', 'gravel', 'fern', 'vine[@in=true]']))
    return f


@build('old_waystation', (39, 26, 35), base=(19, 4, 18))
def old_waystation(g):
    blob(g, 19, 4, 17, 15, LAWN, 3); f = waystation(g, 14, 4, 18, False); roadway(g, 4, [(0, 24), (19, 23), (38, 25)], 0); g.where(11, 4, 19, 28, 4, 20, lambda X, Y, Z: True, 'road_cobble')
    X, Z = 28, 13                                                                    # the relay pole: signals went this way once
    g.box(X, 5, Z, X, 20, Z, 'spruce_log[axis=y]'); g.box(X - 4, 18, Z, X + 4, 18, Z, 'stripped_spruce_log[axis=x]'); g.box(X - 3, 15, Z, X + 3, 15, Z, 'stripped_spruce_log[axis=x]'); [g.set(X + a, 17, Z, 'waystation_lamp_cold' if a % 4 else 'chain[axis=y]') for a in (-4, 4)]; g.set(X, 21, Z, 'brass_lamp'); g.ladder(X, 5, Z + 1, 14, 'south'); g.box(X - 1, 19, Z + 1, X + 1, 19, Z + 1, 'spruce_slab[type=bottom]')
    for x in range(24, 32): g.set(x, 5, 17, 'spruce_fence'); 
    for z in range(17, 21): g.set(31, 5, z, 'spruce_fence')
    g.set(26, 5, 18, 'hay_block'); g.set(29, 5, 18, 'water_cauldron[level=3]'); g.mark('mob:post_pony:1', 27, 5, 19); g.mark('npc:pedlar', 17, 5, 21); g.mark('point:old_waystation', 19, 5, 20); g.mark('npc:road_trader', 22, 5, 21); g.mark(lost('waystation'), 22, 5, 9); g.mark('point:crane_stop', 12, 5, 20); f.mark('sign:Waystation Two. If the lamp is out, light it.', 11, 1, -2)
    for i in range(3): g.box(10 - i % 2, 5 + i, 12, 11, 5 + i, 16 - i, 'spruce_log[axis=z]')
    for x, z, k, h in ((6, 9, 'oak', 12), (33, 7, 'birch', 9), (13, 6, 'birch', 8), (34, 31, 'oak', 8)): g.tree(x, 5, z, k, h)
    g.rocks(5, 5, 17, 2); trim(g, 4, 3, 1)


@build('reed_crossing', (99, 38, 71), base=(49, 6, 35))
def reed_crossing(g):
    """A slow brown mere, a rope across it, two jetties, an eel smoker, and a house that has seen the water higher."""
    c = 49; X, Z = np.meshgrid(np.arange(99), np.arange(71), indexing='ij'); mid = 35 + 5 * np.sin(X * .075); half = 14 * np.sqrt(np.clip(1 - ((X - c) / 38.) ** 2, 0, 1)) - np.clip(abs(X - c) - 38, 0, 99) + g.noise(X, Z, 7, 3) * 1.6; near = np.clip(1 - abs(X - c) / 16, 0, 1); half = half * (1 - near) + 9.4 * near; q = (abs(Z - mid) - half)[:, None, :]
    g.where(0, 1, 0, 98, 6, 70, lambda X, Y, Z: q < 6, 'dirt'); g.where(0, 6, 0, 98, 6, 70, lambda X, Y, Z: q < 6, LAWN); g.where(0, 6, 0, 98, 6, 70, lambda X, Y, Z: q < 2.4, mix(('mud', 3), ('grass_block', 2), ('sand', 1))); g.where(0, 7, 0, 98, 20, 70, lambda X, Y, Z: q < 5, 'air')
    g.where(0, 2, 0, 98, 6, 70, lambda X, Y, Z: q < -(6 - Y) * .8, 'air'); g.where(0, 2, 0, 98, 5, 70, lambda X, Y, Z: q < -(6 - Y) * .8, 'water'); g.where(0, 1, 0, 98, 1, 70, lambda X, Y, Z: q < 0, 'clay'); r = random.Random(4)
    for x in range(4, 95):
        for z in range(4, 67):
            v = q[x, 0, z]
            if .2 < v < 3 and r.random() < .45 and abs(x - c) > 5: g.soft(x, 7, z, r.choice(['reedmint', 'short_grass', 'fern', 'reedmint']))
            if -2.4 < v < -1 and abs(x - c) > 6 and r.random() < .35: g.set(x, 6, z, 'lily_pad')
            if -1.6 < v <= -.8 and abs(x - c) > 9 and r.random() < .3: h_ = r.randint(1, 3); g.box(x, 5, z, x, 6 + h_, z, 'bamboo[age=1,leaves=none]') if r.random() < .4 else None
    blob(g, 76, 5, 36, 5, mix(('grass_block', 3), ('mud', 1)), 3); g.where(70, 2, 30, 82, 4, 42, lambda X, Y, Z: np.hypot(X - 76, Z - 36) < 5.5 + (4 - Y), 'dirt'); g.tree(76, 6, 36, 'willow', 11)                    # the island
    for z0, z1 in ((20, 29), (41, 50)): g.box(c - 2, 6, z0, c + 2, 6, z1, BOARDS); [g.box(x, 1, z, x, 7, z, 'spruce_log[axis=y]') for x in (c - 2, c + 2) for z in (z0, z1)]
    g.box(c - 2, 6, 32, c + 2, 6, 38, 'spruce_slab[type=bottom]'); g.box(c - 2, 5, 32, c + 2, 5, 38, 'spruce_planks'); [g.set(x, 7, z, 'spruce_fence') for x in (c - 2, c + 2) for z in range(32, 39) if z != 35]                    # the ferry
    for z in range(21, 52): g.set(c + 3, 8, z, 'chain[axis=z]')
    f = F(g, 60, 9, 55, 'west'); [g.box(x, 5, z, x, 9, z, 'spruce_log[axis=y]') for x in (60, 64, 68) for z in (46, 51, 55)]; house(f, 10, 9, 'fish', 2, 'spruce_planks', 'spruce_planks', 'reed_thatch', doors='oak', seed=31, bed='green')          # Dot's house on its legs
    for i in range(3): g.box(59 - i, 7, 49 + 0, 59 - i, 9 - i, 52, 'spruce_planks'); g.box(59 - i, 10 - i, 49, 59 - i, 13, 52, 'air')
    f = F(g, 34, 6, 54, 'east'); f.box(0, 0, 0, 4, 0, 4, 'road_cobble'); f.box(0, 1, 0, 4, 6, 4, 'spruce_planks'); f.box(1, 1, 1, 3, 6, 3, 'air'); f.box(2, 1, 0, 2, 2, 0, 'air'); f.put(3, 1, 3, 'smoker[facing=@out,lit=true]'); f.put(1, 1, 3, 'barrel[facing=up]'); [f.put(a, 5, 2, 'chain[axis=y]') for a in (1, 2, 3)]; hip(f, 0, 4, 0, 4, 6, 'reed_thatch', 1); chimney(f, 2, 2, 8, 12)
    for x in range(20, 32, 3): g.box(x, 7, 58, x, 9, 58, 'spruce_fence'); g.box(x + 1, 9, 58, min(31, x + 2), 9, 58, 'spruce_fence'); g.set(x + 1, 8, 58, 'chain[axis=y]')              # eels, drying
    for x, z, a in ((24, 30, 1), (66, 28, 0)):                                       # two boats, one of them a good deal wetter
        g.box(x - 2, 5 + a, z - 1, x + 2, 5 + a, z + 1, 'spruce_slab[type=bottom]'); [g.set(x + i, 6 + a, z + j, 'spruce_trapdoor[facing=%s,open=true]' % ('north' if j > 0 else 'south')) for i in range(-2, 3) for j in (-2, 2)]
    roadway(g, 6, [(49, 0), (50, 10), (49, 20)], 2); roadway(g, 6, [(49, 50), (47, 60), (49, 70)], 2)
    for z in (20, 52): g.box(c + 3, 6, z, c + 3, 11, z, 'oak_frame[axis=y]'); g.set(c + 3, 12, z, 'brass_lamp')
    for x, z, k, h in ((14, 14, 'willow', 11), (84, 58, 'willow', 12), (32, 12, 'birch', 9), (72, 14, 'oak', 9), (18, 60, 'oak', 8), (87, 18, 'willow', 9)): g.tree(x, 7, z, k, h)
    g.mark('npc:dot', c, 7, 51); g.mark('npc:lew', c, 7, 21); g.mark('point:crossing', c - 1, 7, 52); g.mark('mob:reed_heron:2', 26, 7, 54); g.mark(lost('crossing'), c - 4, 7, 17); g.mark('sign:Ferry. A penny over, a penny back.', c + 5, 7, 53); lamp_post(g, c - 5, 6, 52); lamp_post(g, c - 5, 6, 18); g.mark('point:fishing', c + 1, 7, 43); g.mark('point:ferry_north', c, 7, 26); g.mark('point:ferry_south', c, 7, 45); g.set(c - 1, 7, 42, 'ferry_bell'); g.set(c - 1, 7, 28, 'ferry_bell'); g.mark('sign:Water was here. (Eleven feet up.)', 58, 7, 57); trim(g, 6, 3, 5)


@build('ilses_camp', (61, 34, 61), base=(30, 3, 30))
def ilses_camp(g):
    """The last camp of the Sixth Expedition, 45 years ago. The tents are still up."""
    c = 30; blob(g, c, 3, c, 25, mix(('grass_block', 6), ('coarse_dirt', 3), ('dirt_path', 1), ('podzol', 1)), 6); g.where(0, 4, 0, 60, 16, 60, lambda X, Y, Z: np.hypot(X - c, Z - c) < 22, 'air')
    for i in range(7):
        t = math.radians(i * 48 + 20); x, z = c + round(15 * math.cos(t)), c + round(15 * math.sin(t)); f = F(g, x, 3, z, min(WAY, key=lambda k: VEC[WAY.index(k)][0] * (x - c) + VEC[WAY.index(k)][1] * (z - c))); w = ('light_gray_wool', 'white_wool', 'gray_wool')[i % 3]; n = 4
        for d in range(0, 7):                                                       # canvas over a ridge pole, wide enough to stand in
            for k in range(n + 1): [f.put(a, 1 + k, d, w) for a in ((-n + k, n - k) if k < n else (0,))]; f.box(-n + k + 1, 1 + k, d, n - k - 1, 1 + k, d, 'air') if k < n else None
            f.put(0, 6, d, 'spruce_log[axis=@d]')
        for d in (0, 6): f.box(0, 1, d, 0, 5, d, 'spruce_fence') if d else (f.box(0, 5, 0, 0, 5, 0, 'spruce_fence'), f.put(0, 6, -1, 'spruce_fence'))
        for k in range(n): f.box(-n + k + 1, 1 + k, 6, n - k - 1, 1 + k, 6, w)
        if i == 6: f.box(-1, 2, 2, 3, 6, 4, 'air'); f.put(2, 1, -1, w); f.put(3, 1, -2, w)                                      # this one has been opened, from the outside, by something with hands
        for a in (-n - 1, n + 1): f.put(a, 1, 0, 'spruce_fence'); f.put(a, 1, 6, 'spruce_fence')
        f.put(-2, 1, 3, 'gray_carpet'); f.put(-2, 1, 4, 'gray_carpet'); f.put(-2, 1, 5, 'white_carpet'); f.put(2, 1, 5, 'barrel[facing=up]' if i % 2 else 'chest[facing=@out]'); f.put(0, *((1, 3, 'lantern') if i == 6 else (5, 3, 'lantern[hanging=true]')))
        if i == 0: f.put(1, 1, 5, TABLE); f.put(1, 2, 5, 'lantern'); f.put(2, 1, 4, 'cartography_table'); f.mark('item:ilses_hammer', 0, 1, 2); f.mark('sign:CAPTAIN. Knock. (There is nothing to knock on.)', 5, 1, -1)
        if i == 1: f.mark('chest:camp', 2, 1, 4)
        if i == 0:                                                                  # under the captain's carpet
            f.box(-2, -3, 1, 2, -1, 5, SOIL); f.box(-1, -2, 2, 1, -1, 4, 'air'); f.put(-1, 0, 4, 'ladder[facing=@out]'); f.put(-1, -1, 4, 'ladder[facing=@out]'); f.put(-1, -2, 4, 'ladder[facing=@out]'); f.put(-1, -1, 5, 'spruce_planks'); f.put(-1, -2, 5, 'spruce_planks'); f.put(1, -2, 4, 'barrel[facing=up]'); f.mark('chest:worldkeepers:traveller', 1, -2, 2); f.mark('sign:BISCUITS. The captain does not know. (The captain knows. I. H.)', 0, -2, 2)
        if i == 3: f.put(2, 1, 3, 'jukebox'); f.mark('sign:The cook. Complaints: no.', 5, 1, -1)
    g.disc(c, 3, c, 3, 'gravel'); g.set(c, 4, c, 'old_fire'); [g.box(c + a, 4, c + b - 1, c + a, 4, c + b + 1, 'stripped_oak_log[axis=z]') for a, b in ((-4, 0), (4, 0))]; [g.box(c + a - 1, 4, c + b, c + a + 1, 4, c + b, 'stripped_oak_log[axis=x]') for a, b in ((0, 4), (0, -4))]
    for a in (-2, 2): g.box(c + a, 4, c, c + a, 7, c, 'spruce_fence')
    g.box(c - 2, 8, c, c + 2, 8, c, 'spruce_log[axis=x]'); g.set(c, 7, c, 'chain[axis=y]'); g.set(c, 6, c, 'cauldron'); g.mark('point:camp_fire', c, 4, c + 2)
    X, Z = c + 9, c - 7; g.box(X, 4, Z, X, 26, Z, 'oak_frame[axis=y]'); g.rocks(X, 4, Z, 1.6)          # the flag can be seen from the road
    for i in range(9):
        for j in range(5): (i < 6 + (j * 5) % 4) and g.set(X + 1 + i, 25 - j + round(math.sin(i * .9) * .6), Z, 'orange_wool' if j == 2 or i == 3 else 'light_gray_wool')
    X, Z = c - 8, c - 5                                                             # a lookout that was never finished
    for a in (0, 4):
        for b in (0, 4): g.box(X + a, 4, Z + b, X + a, 15 if a + b < 8 else 12, Z + b, 'spruce_log[axis=y]')
    g.box(X, 11, Z, X + 4, 11, Z + 3, 'spruce_planks'); g.box(X + 1, 4, Z, X + 3, 4, Z, 'spruce_log[axis=x]'); g.ladder(X + 2, 4, Z + 1, 8, 'south'); g.box(X + 2, 4, Z, X + 2, 11, Z, 'spruce_planks'); [g.set(X + a, 12, Z + b, 'spruce_fence') for a, b in ((1, 0), (2, 0), (3, 0), (0, 1), (0, 2), (4, 1), (4, 2))]; g.mark('sign:Watch. Nothing seen. Nothing seen. Nothing seen. What is that.', X + 3, 12, Z + 2); g.set(X + 1, 12, Z + 1, 'barrel[facing=up]')
    cart(F(g, c + 12, 3, c + 12, 'west'), ['barrel[facing=up]', 'hay_block', 'barrel[facing=up]', 'gray_wool']); g.set(c - 5, 4, c + 6, 'camp_roll'); g.mark('point:camp', c, 4, c + 6); g.mark(lost('camp'), c + 11, 4, c + 4); g.mark('sign:SIXTH EXPEDITION. Back by the first frost.', c + 5, 4, c + 7); g.mark('mob:candlesnipe:1', c - 11, 4, c - 19)
    for a, b in ((6, -10), (-9, 6), (3, 13)): g.crates(c + a, 4, c + b, 5)
    for x, z, h in ((5, 22, 11), (52, 12, 12), (14, 52, 10), (56, 40, 9), (24, 4, 12), (44, 55, 10)): g.tree(x, 4, z, 'spruce', h)
    trim(g, 3, 4, 7)


CAIRN = mix(('road_cobble', 4), ('andesite', 2), ('mossy_cobblestone', 2), ('stone', 1))


def cairn(n, size, years, went):
    """What all five have: ragged ground, the stone with the date, a place to stand and read it."""
    def wrap(fn):
        def draw(g):
            c = size[0] // 2; blob(g, c, 2, c, c - 2, TRODDEN, n, .8); fn(g, c); x, z = c, size[2] - 5
            g.box(x - 1, 3, z - 1, x + 1, 5, z + 2, 'air'); g.set(x, 3, z, 'road_cobble'); g.set(x, 4, z, f'cairn_stone_{n}'); g.set(x - 1, 3, z, 'poppy' if n > 3 else 'fern'); g.mark(f'sign:{went} {years} years ago.', x + 2, 3, z + 1); g.mark(f'point:cairn_{n}', x, 3, z + 2); trim(g, 2, 2, n)
        draw.__name__ = f'cairn_{n}'; return build(f'cairn_{n}', size, base=(size[0] // 2, 2, size[2] // 2))(draw)
    return wrap


@cairn(1, (31, 22, 31), 300, 'First Expedition. Nine went.')
def ring_of_nine(g, c):
    """Nine stones round a table, each as tall as the person was. The ninth was the dog."""
    for k, h in enumerate((9, 11, 8, 10, 7, 12, 9, 10, 2)): t = math.radians(k * 40 + 70); leaning(g, round(c + 9 * math.cos(t)), 3, round(c + 9 * math.sin(t)), h, 1.3 if h > 2 else .8, CAIRN, (.06 * (k % 3 - 1), .07 * (k % 2)), .75)
    g.cyl(c, 3, c, 2.2, 1, CAIRN); g.cyl(c, 4, c, 3, 1, 'smooth_stone'); [g.set(round(c + 2 * math.cos(math.radians(k * 45))), 5, round(c + 2 * math.sin(math.radians(k * 45))), 'flower_pot' if k % 3 else 'candle[candles=2,lit=true]') for k in range(8)]; g.set(c, 5, c, 'decorated_pot')
    g.mark('sign:Eight cups on the table. Under the ninth stone: a bone, very old, very chewed.', c + 4, 3, c + 1); g.mark('chest:cairn', c - 4, 3, c)


@cairn(2, (41, 32, 41), 250, 'Second Expedition. Fourteen went.')
def stone_ship(g, c):
    """They took a boat. There was no water. They took it anyway, and carried it as far as here."""
    for x in range(-14, 15):
        w = round(4.6 * math.sqrt(max(0, 1 - (x / 14.5) ** 2))); up = 3 + round(5 * (abs(x) / 14) ** 2.4)
        for z in range(-w, w + 1): g.set(c + x, 3, c + z, 'spruce_planks' if abs(z) < w else CAIRN)
        for z in {-w, w}: g.box(c + x, 3, c + z, c + x, up, c + z, CAIRN)
    g.box(c + 14, 3, c, c + 14, 13, c, CAIRN); g.box(c + 15, 10, c, c + 15, 12, c, CAIRN); g.set(c + 16, 12, c, CAIRN); g.set(c + 15, 13, c, 'brass_lamp_off'); g.box(c - 14, 3, c, c - 14, 11, c, CAIRN)             # the beast at the bow
    g.box(c, 4, c, c, 22, c, 'spruce_log[axis=y]'); g.box(c, 19, c - 6, c, 19, c + 6, 'stripped_spruce_log[axis=z]'); g.ladder(c - 1, 4, c, 16, 'west'); g.disc(c, 20, c, 1.5, 'spruce_planks'); g.set(c - 1, 20, c, 'ladder[facing=west]')
    for z in range(-5, 6):
        for y in range(9, 19):
            if (z * 7 + y * 5) % 9 and (y > 11 or z % 3): g.set(c + 1, y, c + z, 'red_wool' if (z + 6) // 2 % 2 else 'white_wool')
    for k in range(-3, 4): [g.line((c + k * 3, 4, c + s_ * 4), (c + k * 3 - 2, 3, c + s_ * 9), 'spruce_fence') for s_ in (-1, 1)]                                                                                                    # fourteen oars
    g.mark('sign:LOG. Day 1: no wind. Day 2: no water. Day 9: we have told Peder about the water.', c - 6, 4, c + 1); g.mark('chest:cairn', c - 10, 4, c); g.set(c + 6, 4, c - 1, 'barrel[facing=up]')


@cairn(3, (35, 30, 35), 200, 'Third Expedition. Twenty went.')
def pointing_hand(g, c):
    """A hand as high as a house, to show which way they went. Cows have turned it round since."""
    g.cone(c, 3, c, 7, 4, CAIRN, 5); g.box(c - 3, 5, c - 2, c + 3, 11, c + 2, CAIRN); g.box(c - 4, 11, c - 2, c + 3, 17, c + 2, CAIRN)                                                                                       # wrist and palm
    g.box(c + 3, 15, c - 2, c + 13, 17, c, CAIRN); g.box(c + 13, 15, c - 1, c + 14, 16, c - 1, 'smooth_stone')                             # the finger that points
    for k in range(3): g.box(c + 3, 11 + k, c - 2 + k, c + 5 - k // 2, 13 + k // 2, c + k, CAIRN)
    g.box(c - 2, 17, c - 1, c, 21, c + 1, CAIRN); g.box(c - 3, 9, c + 3, c + 2, 11, c + 3, CAIRN); g.box(c - 4, 8, c - 3, c + 4, 9, c + 3, 'orange_wool'); g.box(c - 4, 10, c - 3, c + 4, 10, c + 3, 'white_wool')                                    # the cuff has kept its colour
    g.box(c - 3, 11, c - 2, c + 3, 11, c + 2, CAIRN); g.set(c + 1, 18, c, 'azalea'); g.set(c + 9, 18, c - 1, 'fern'); g.mark('sign:THEY WENT THAT WAY. (Somebody has added: no.) (Somebody else has added: YES.)', c + 6, 3, c + 8)
    for k in range(5): g.box(c - 8 + k, 3, c + 6 - k, c - 7 + k, 3 + k, c + 7 - k, CAIRN)                                                    # one can climb the wrist and walk out on the finger
    for y in range(7, 18): g.set(c - 5, y, c, 'ladder[facing=west]'); g.set(c - 4, y, c, CAIRN)


@cairn(4, (37, 30, 37), 140, 'Fourth Expedition. Seventeen went.')
def two_captains(g, c):
    """Two captains who never agreed. Each built half an arch, in his own stone. It holds because neither will let go first."""
    for k in range(120):
        t = k / 119 * math.pi; x, y = c - 10 * math.cos(t), 3 + 17 * math.sin(t); m = CAIRN if t < math.pi / 2 else mix(('valley_brick', 5), ('granite', 2)); q = 1.4 + 1.6 * abs(math.cos(t)); g.box(round(x - q), max(2, round(y - 1)), round(c - q), round(x + q), round(y + 1), round(c + q), m)
    g.box(c, 14, c, c, 17, c, 'chain[axis=y]'); g.box(c - 1, 12, c - 1, c + 1, 13, c + 1, 'bell_brass'); g.box(c, 11, c, c, 11, c, 'chain[axis=y]'); g.set(c, 7, c, 'bell[attachment=floor]'); g.box(c, 3, c, c, 6, c, CAIRN)
    g.mark('sign:This half was built by Captain Orre. The other half is crooked.', c - 8, 3, c + 5); g.mark('sign:This half was built by Captain Vane. The other half is rude.', c + 8, 3, c + 5); g.mark('chest:cairn', c + 12, 3, c - 4); g.box(c - 13, 3, c - 5, c - 13, 5, c - 5, 'spruce_fence'); g.set(c - 13, 6, c - 5, 'white_wool'); g.box(c + 13, 3, c - 6, c + 13, 5, c - 6, 'spruce_fence'); g.set(c + 13, 6, c - 6, 'red_wool')


@cairn(5, (33, 44, 33), 90, 'Fifth Expedition. Twenty-six went.')
def weather_tower(g, c):
    """They were waiting for better weather, and had stones. The weather is still on."""
    g.cone(c, 3, c, 4.6, 32, CAIRN, 1.5); g.disc(c, 34, c, 3, 'spruce_planks')
    for k in range(159):
        y = 3 + k * .2; r = 6.5 - k * .024; a = k * .19; x, z = c + r * math.cos(a), c + r * math.sin(a); g.box(round(x - 1), max(3, math.floor(y) - 2), round(z - 1), round(x + 1), math.floor(y), round(z + 1), CAIRN); g.box(round(x - 1), math.floor(y) + 1, round(z - 1), round(x + 1), math.floor(y) + 3, round(z + 1), 'air')
    g.box(c, 35, c, c, 40, c, 'spruce_log[axis=y]')
    for j in range(4): g.box(c + 1, 40 - j, c, c + 6 - j, 40 - j, c, 'light_blue_wool' if j % 2 else 'white_wool')
    g.set(c + 1, 35, c + 1, 'barrel[facing=up]'); g.mark('chest:cairn', c - 1, 35, c + 1); g.mark('sign:DAY 1: rain. DAY 40: rain. DAY 41: we can see over the rain. More rain.', c - 1, 35, c - 1)


@build('square_pond', (61, 26, 43), base=(30, 5, 21))
def square_pond(g):
    """A lane stops at the edge of a perfectly square pond and goes on at the other side. It also goes on at the bottom."""
    x0, x1, z0, z1 = 19, 41, 11, 31; g.box(x0 - 3, 1, z0 - 3, x1 + 3, 5, z1 + 3, 'dirt'); g.box(x0 - 3, 5, z0 - 3, x1 + 3, 5, z1 + 3, LAWN); g.box(x0 - 3, 6, z0 - 3, x1 + 3, 12, z1 + 3, 'air'); g.box(x0, 1, z0, x1, 5, z1, 'water'); g.box(x0 - 1, 0, z0 - 1, x1 + 1, 0, z1 + 1, 'smooth_stone'); g.box(x0, 5, z0, x1, 5, z1, 'air'); g.box(x0, 4, z0, x1, 4, z1, 'water')
    for i in range(x0 - 1, x1 + 2): [g.set(i, 5, z, 'worldkeepers:chalk') for z in (z0 - 1, z1 + 1)]
    for i in range(z0 - 1, z1 + 2): [g.set(x, 5, i, 'worldkeepers:chalk') for x in (x0 - 1, x1 + 1)]
    g.box(x0, 0, 19, x1, 0, 23, 'road_cobble'); [g.box(x0, 0, z, x1, 0, z, 'kept_road') for z in (20, 22)]; g.set(30, 1, 18, 'brass_lamp'); g.set(26, 1, 24, 'milestone'); g.mark('sign:You are here. So is the lane.', 34, 1, 23)
    roadway(g, 5, [(0, 21), (10, 20), (17, 21)], 2); roadway(g, 5, [(43, 21), (52, 22), (60, 21)], 2)
    for x in (*range(2, 16), *range(45, 59)): [g.soft(x, 6, z, 'clipped_hedge') for z in (16, 26) if (x * 7 + z) % 5]
    for x, z, k, h in ((15, 8, 'willow', 11), (46, 33, 'willow', 10), (12, 33, 'oak', 8), (47, 9, 'birch', 9)): g.tree(x, 6, z, k, h)
    g.box(27, 5, 27, 31, 5, 29, 'spruce_slab[type=bottom]'); [g.set(x, 6, z, 'spruce_trapdoor[facing=%s,open=true]' % w) for x in range(27, 32) for z, w in ((26, 'south'), (30, 'north'))]; g.set(29, 6, 28, 'spruce_stairs[facing=east]')
    lamp_post(g, 16, 5, 18); lamp_post(g, 44, 5, 24); g.mark('point:lane_end', 17, 6, 21); g.mark('point:square_pond', 17, 6, 23); g.mark('npc:mr_hale_lamp', 16, 6, 22); g.mark(lost('pond'), 43, 6, 19); g.mark('sign:Mind the pond. It was not here for my grandmother either.', 16, 6, 25); g.mark('mob:reed_heron:1', 40, 6, 9); trim(g, 5, 3, 2)


@build('toll_bridge', (67, 66, 41), base=(33, 18, 20))
def toll_bridge(g):
    """A bridge over a dry ditch. The brothers dug the ditch. Each of them also built a tower, and they have not discussed it since."""
    y = 18; X, Z = np.meshgrid(np.arange(67), np.arange(41), indexing='ij'); wide = 11 * np.sqrt(np.clip(1 - ((Z - 20) / 20.) ** 2, 0, 1)) + g.noise(X, Z, 6, 2) * 1.6; q = (abs(X - 33) - wide)[:, None, :]
    g.where(0, 1, 0, 66, y, 40, lambda X, Y, Z: q < 4, ROCK); g.where(0, y - 2, 0, 66, y - 1, 40, lambda X, Y, Z: q < 4, SOIL); g.where(0, y, 0, 66, y, 40, lambda X, Y, Z: q < 4, LAWN); cut = lambda X, Y, Z: q < -(y - Y) * .28; g.where(0, 5, 0, 66, y, 40, cut, 'air'); g.where(0, 4, 0, 66, 4, 40, lambda X, Y, Z: q < -3.6, mix(('mud', 3), ('gravel', 2), ('coarse_dirt', 2))); g.where(0, y + 1, 0, 66, y + 14, 40, lambda X, Y, Z: q < 2, 'air')
    for x in range(15, 52):                                                          # one high arch and one that needed a second try
        u = abs(x - 33) / 17; low = y - 2 - round(9 * u ** 2.6) if u < 1 else y - 2; g.box(x, max(5, low), 17, x, y - 1, 23, RUBBLE); g.box(x, y, 17, x, y, 23, 'road_cobble'); [g.set(x, y, z, 'kept_road') for z in (19, 21)]; [g.set(x, y, z, 'road_kerb') for z in (17, 23)]
        for z in (17, 23): g.set(x, y + 1, z, 'road_cobble_wall' if x % 5 else 'road_cobble'); x % 5 == 0 and g.set(x, y + 2, z, 'road_cobble_wall')
        g.box(x, y + 1, 18, x, y + 6, 22, 'air')
    for x in (24, 42): g.box(x - 1, 4, 18, x + 1, y - 4, 22, RUBBLE); g.box(x, 4, 16, x, y - 6, 24, RUBBLE)
    g.tower(17, y, 11, 4, 24, RUBBLE, roof='slate_shingle', floors=6, trim='valley_brick', door='south'); g.banner(17, y + 21, 16, 'red', 'south', 9, 2)       # Amos built this one
    g.tower(49, y, 12, 3, 5, 'road_cobble', roof='reed_thatch', floors=5, trim='valley_brick', door='south', stair=False); g.banner(49, y + 5, 16, 'blue', 'south', 3, 1)                                                                                              # and this is the other one
    for z in (17, 23): g.box(17, y + 1, z, 18, y + 8, z, 'stone_bricks')            # the gate in between
    g.box(17, y + 7, 17, 18, y + 9, 23, 'stone_bricks'); g.box(17, y + 6, 18, 17, y + 6, 22, 'iron_bars'); [g.set(17, y + 10, z, 'stone_brick_wall') for z in range(17, 24, 2)]; g.mark('sign:Tall Tower. Built by Amos.', 13, y + 1, 17); g.mark('sign:Taller Tower. (Not finished.) Built by the other one.', 53, y + 1, 17)
    roadway(g, y, [(0, 20), (8, 21), (15, 20)], 2); roadway(g, y, [(51, 20), (60, 19), (66, 20)], 2)
    g.set(33, y + 1, 21, 'toll_pot'); g.mark('boss:toll_tall', 30, y + 1, 20); g.mark('boss:toll_short', 36, y + 1, 20); g.mark('rematch:toll_tall', 11, y + 1, 24); g.mark('point:toll_bridge', 20, y + 1, 20); g.mark('sign:TOLL. One coin. Two if you argue.', 13, y + 1, 23); g.mark('chest:toll', 33, 5, 20); g.mark('point:crane_bridge', 54, y + 1, 22)
    g.box(35, 5, 25, 35, y, 25, 'spruce_log[axis=y]'); g.ladder(35, 5, 24, y - 4, 'north'); g.box(34, y, 24, 36, y, 24, 'spruce_planks'); g.set(35, y, 24, 'ladder[facing=north]'); g.set(35, y + 1, 23, 'air'); g.set(35, y, 25, 'spruce_planks')
    g.set(30, 5, 30, 'barrel[facing=up]'); g.set(31, 5, 31, 'hay_block'); g.rocks(36, 5, 12, 2); g.mark('sign:DITCH. By appointment.', 30, 5, 22); g.set(28, 5, 14, 'campfire[lit=true]'); g.set(27, 5, 16, 'spruce_stairs[facing=west]')
    for x, z, k, h in ((8, 8, 'oak', 9), (58, 32, 'birch', 9), (10, 33, 'oak', 8), (60, 8, 'spruce', 10)): g.tree(x, y + 1, z, k, h)
    trim(g, y, 3, 4)


@build('rut_hollow', (73, 30, 73), base=(36, 11, 36))
def rut_hollow(g):
    """Every charge ploughed another road. By now they have ploughed a bowl."""
    c = 36; X, Z = np.meshgrid(np.arange(73), np.arange(73), indexing='ij'); r = np.hypot(X - c, Z - c); a = np.arctan2(Z - c, X - c); h = np.where(r < 21, 4., 4 + np.clip((r - 21) / 9, 0, 1) * 9) + g.noise(X, Z, 6, 3) * np.clip((r - 19) / 6, 0, 1) * 1.6; h = np.where(r > 30, 13 - (r - 30) * .9, h); way = abs(np.angle(np.exp(1j * (a - math.pi / 2)))) < .2; h = np.where(way & (r > 18), np.clip(4 + (r - 18) * .5, 4, 11), h); h = np.floor(h)[:, None, :]; out = (r < 35)[:, None, :]
    g.where(0, 0, 0, 72, 16, 72, lambda X, Y, Z: (Y <= h) & (Y > h - 4) & out, SOIL); g.where(0, 0, 0, 72, 16, 72, lambda X, Y, Z: (Y == h) & out, LAWN); g.where(0, 5, 0, 72, 24, 72, lambda X, Y, Z: (Y > h) & (r[:, None, :] < 33), 'air')
    for k in range(9):                                                               # furrows
        t0 = k * .73
        for u in np.linspace(-1, 1, 90):
            x, z = c + 20 * u * math.cos(t0) - 6 * math.sin(t0) * math.sin(u * 2 + k), c + 20 * u * math.sin(t0) + 6 * math.cos(t0) * math.sin(u * 2 + k)
            if math.hypot(x - c, z - c) < 20.5: g.set(round(x), 4, round(z), mix(('coarse_dirt', 2), ('mud', 2), ('rut', 5))); g.set(round(x) + 1, 4, round(z), mix(('coarse_dirt', 3), ('rut', 3)))
    for k in range(17):
        t = math.radians(k * 21 + 100)
        if abs(math.degrees(t) % 360 - 90) < 16: continue
        x, z = c + round(29 * math.cos(t)), c + round(29 * math.sin(t)); y = int(h[x, 0, z]); g.rocks(x, y + 1, z, 2 + k % 3, COB if k % 2 else ROCK)
        if k % 3 == 0: X_, Z_ = c + 25 * math.cos(t), c + 25 * math.sin(t); g.line((x, y + 1, z), (X_ - 6 * math.cos(t), 9, Z_ - 6 * math.sin(t)), 'spruce_wood', .5); [g.set(x + i, y + 2 + j, z + l, 'rooted_dirt') for i in (-1, 0, 1) for j in (0, 1, 2) for l in (-1, 0, 1) if (i * j + l) % 3]                                                             # trees she has met
    X_, Z_ = c, c - 26; g.sphere(X_, 8, Z_, 7, ROCK, squash=.9); g.sphere(X_, 6, Z_ + 4, 5, 'air', squash=.8); g.where(X_ - 6, 4, Z_ - 2, X_ + 6, 4, Z_ + 8, lambda X, Y, Z: np.hypot(X - X_, Z - Z_ - 3) < 5.5, mix(('hay_block', 2), ('coarse_dirt', 3), ('rut', 1)))      # her den
    g.mark('chest:worldkeepers:traveller', X_ - 2, 5, Z_); g.set(X_ + 2, 5, Z_, 'hay_block'); g.set(X_ + 1, 5, Z_ - 1, 'bone_block[axis=x]')
    for x, z in ((c + 13, c + 9), (c - 15, c + 5)): cart(F(g, x, 4, z, 'east'), ['barrel[facing=up]', 'hay_block']); g.box(x, 6, z - 1, x + 2, 8, z + 1, 'air')
    g.set(c + 16, 5, c + 12, 'red_wool'); g.set(c - 12, 5, c + 8, 'decorated_pot'); g.mark('sign:Post office. Round trip. We have done the round.', c - 11, 5, c + 10); g.mark('sign:DO NOT RUN. She likes that.', c + 4, 11, c + 31)
    g.mark('boss:mother_rut', c, 5, c); g.mark('rematch:mother_rut', c + 4, 5, c + 17); g.mark('point:rut_hollow', c, 5, c + 16); g.mark('mob:rutback:2', c - 14, 5, c - 8)


@build('coach_halt', (61, 42, 55), base=(30, 3, 26))
def coach_halt(g):
    """Where the Late Coach stops, if it stops. The clock has given up at midnight."""
    y = 3; blob(g, 30, y, 27, 25, LAWN, 5); g.where(0, y, 0, 60, y, 54, lambda X, Y, Z: ((X - 30) / 25) ** 2 + ((Z - 33) / 12) ** 2 + g.noise(X, Z, 5) * .12 < 1, mix(('road_cobble', 6), ('gravel', 1), ('mossy_cobblestone', 1))); g.where(0, y + 1, 0, 60, y + 16, 54, lambda X, Y, Z: np.hypot(X - 30, (Z - 30)) < 24, 'air')
    house(F(g, 13, y, 22, 'south'), 18, 11, 'lodge', 3, 'valley_brick', 'limewash', 'slate_shingle', doors='dark_oak', seed=41, green=True, chim=False, jetty=1, dorm=2, shutter='dark_oak')
    f = F(g, 40, y, 20, 'south'); f.box(0, 1, 0, 10, 5, 0, 'air'); f.box(0, 0, 0, 10, 0, 8, 'road_cobble'); f.box(0, 1, 8, 10, 5, 8, BOARDS); f.box(10, 1, 0, 10, 5, 8, BOARDS); f.box(0, 1, 0, 0, 5, 8, BOARDS)                                              # stables, six boxes, no horses
    for a in range(0, 11, 5): f.box(a, 1, 0, a, 5, 0, 'oak_frame[axis=y]')
    for a in (3, 7): f.box(a, 1, 3, a, 2, 8, 'spruce_fence')
    f.box(1, 1, 7, 9, 1, 7, 'hay_block'); gable(f, 0, 10, 0, 8, 5, 'w', 'slate_shingle', 'limewash'); f.mark('sign:Six horses. Do not feed. Do not look for.', 5, 1, -1)
    X, Z = 34, 17; g.box(X - 2, y, Z - 2, X + 2, y + 24, Z + 2, 'valley_brick'); g.box(X - 1, y + 1, Z - 1, X + 1, y + 23, Z + 1, 'air'); [g.box(X + a, y, Z + b, X + a, y + 25, Z + b, 'stone_bricks') for a in (-2, 2) for b in (-2, 2)]                                 # the clock tower
    for z, m in ((Z + 2, 1), (Z - 2, 0)):
        g.where(X - 2, y + 17, z, X + 2, y + 21, z, lambda A, B, C_: abs(A - X) + abs(B - y - 19) < 4, 'limewash'); g.box(X, y + 19, z, X, y + 21, z, 'polished_blackstone')
    g.pyramid(X, y + 25, Z, 4, 9, 'slate_shingle'); g.box(X, y + 34, Z, X, y + 36, Z, 'lightning_rod[facing=up]'); g.box(X - 1, y + 1, Z + 2, X - 1, y + 2, Z + 2, 'air'); g.ladder(X + 1, y + 1, Z, 21, 'west'); g.box(X - 1, y + 22, Z - 1, X, y + 22, Z + 1, 'spruce_planks'); g.box(X - 2, y + 23, Z, X - 2, y + 24, Z, 'air'); g.box(X + 1, y + 22, Z - 1, X + 1, y + 22, Z - 1, 'spruce_planks'); g.box(X + 1, y + 22, Z + 1, X + 1, y + 22, Z + 1, 'spruce_planks'); g.box(X - 1, y + 23, Z - 1, X + 1, y + 24, Z + 1, 'air'); g.ladder(X + 1, y + 1, Z, 23, 'west'); g.set(X - 1, y + 23, Z - 1, 'soul_lantern'); g.mark('chest:worldkeepers:traveller', X - 1, y + 23, Z + 1); g.mark('sign:12:00. It was right once, and it was proud of that.', X, y + 23, Z + 1)
    for x in (8, 52):                                                                # the yard gates
        for z in (29, 38): g.box(x, y + 1, z, x + 1, y + 7, z, RUBBLE); g.set(x, y + 8, z, 'soul_lantern')
        g.box(x, y + 8, 30, x, y + 8, 37, 'oak_frame[axis=z]'); g.set(x, y + 7, 33, 'chain[axis=y]'); g.set(x, y + 6, 33, 'soul_lantern[hanging=true]')
    roadway(g, y, [(0, 33), (12, 34), (30, 34), (48, 34), (60, 33)], 1, 6)
    for x, z in ((14, 41), (46, 41), (24, 43)): g.tree(x, y + 1, z, 'dead', 9)
    for k in range(6): x = 12 + k * 3; g.box(x, y + 1, 47, x, y + 2, 47, 'stone_brick_wall' if k % 2 else 'chiseled_stone_bricks'); g.box(x, y, 48, x, y, 49, 'coarse_dirt'); k % 2 and g.set(x, y + 1, 48, 'wither_rose' if False else 'dead_bush')
    g.mark('sign:Bess. Duke. Old Tom. Cherry. Biscuit. The Other Duke.', 31, y + 1, 48); cart(F(g, 44, y, 45, 'east'), ['chest[facing=north]', 'barrel[facing=up]']); lamp_post(g, 11, y, 29, 'soul_lantern'); lamp_post(g, 49, y, 29, 'soul_lantern'); g.box(33, y + 1, 21, 36, y + 1, 21, 'spruce_slab[type=bottom]')
    g.mark('boss:late_coach', 30, y + 1, 34); g.mark('rematch:late_coach', 43, y + 1, 29); g.mark('point:coach_halt', 33, y + 1, 27); g.mark('sign:LAST COACH: MIDNIGHT. It has been, or it is coming.', 36, y + 1, 26); g.mark('chest:coach', 39, y + 1, 24)
    for x, z, h in ((6, 14, 10), (54, 14, 11), (4, 46, 9)): g.tree(x, y + 1, z, 'spruce', h)
    trim(g, y, 4, 9)


FIELDS = list(ARRIVALS)


@build('pale_field', (105, 48, 87), base=(52, 7, 43))
def pale_field(g):
    """One field with no colour in it: nine strips, one for each road that is missing. Round it stands what somebody was still drawing."""
    o, y, P_, B_ = 20, 7, 'worldkeepers:paper', 'worldkeepers:blueprint'; blob(g, 52, y, 43, 41, mix(('pale_grass', 6), ('grass_block', 3), (P_, 1)), 3, .8); g.box(o + 1, y - 3, o + 1, o + 63, y, o + 45, 'dirt'); g.where(0, y + 1, 0, 104, y + 9, 86, lambda X, Y, Z: np.hypot((X - 52) / 1.2, Z - 43) < 38, 'air')
    for i in range(65):
        for z in (0, 46): g.set(o + i, y + 1, o + z, 'clipped_hedge' if i % 9 else 'road_cobble')
    for z in range(47):
        for x in (0, 64): (abs(z - 23) > 2) and g.set(o + x, y + 1, o + z, 'clipped_hedge')
    for x in (0, 64):
        for z in (20, 26): g.box(o + x, y + 1, o + z, o + x, y + 7, o + z, 'worldkeepers:paper_log')
        g.box(o + x, y + 8, o + 20, o + x, y + 8, o + 26, 'worldkeepers:paper_log'); g.set(o + x, y + 7, o + 23, 'chain[axis=y]'); g.set(o + x, y + 6, o + 23, 'brass_lamp_off')
    for k in range(9):
        x0 = o + 1 + k * 7; g.box(x0, y, o + 1, x0 + 6, y, o + 45, PALE); g.box(x0 + 1, y, o + 6, x0 + 5, y, o + 40, mix((P_, 2), ('pale_grass', 3)))
        for z in range(3, 44, 2): (z * 7 + k * 5) % 3 and g.set(x0 + 1 + (z + k) % 5, y + 1, o + z, 'worldkeepers:paper_grass')
        k % 3 == 1 and g.tree(x0 + 3, y + 1, o + 10 + k * 3, 'oak', 6, log='worldkeepers:paper_log', leaves='worldkeepers:paper_leaves')
    g.path([(o, y, o + 23), (o + 64, y, o + 23)], mix((P_, 3), ('worldkeepers:chalk', 1), ('gravel', 2)), 3)
    p0, d_ = np.array((90., y - 3, 72.)), np.array((-.32, .92, -.22)); d_ /= np.linalg.norm(d_)                           # the pencil, dropped point first
    def rod(X, Y, Z): t = (X - p0[0]) * d_[0] + (Y - p0[1]) * d_[1] + (Z - p0[2]) * d_[2]; return t, np.sqrt(np.maximum(0, (X - p0[0]) ** 2 + (Y - p0[1]) ** 2 + (Z - p0[2]) ** 2 - t ** 2))
    for a, b, m in ((0, 3, 'polished_blackstone'), (3, 9, 'stripped_birch_wood[axis=y]'), (9, 33, 'yellow_terracotta'), (33, 36, 'iron_block'), (36, 40, 'pink_wool')): g.where(70, 0, 50, 104, 47, 86, lambda X, Y, Z: (rod(X, Y, Z)[0] >= a) & (rod(X, Y, Z)[0] < b) & (rod(X, Y, Z)[1] < np.where(rod(X, Y, Z)[0] < 9, .5 + rod(X, Y, Z)[0] * .29, 3.1)), m)
    g.line((90, y, 68), (74, y, 71), 'worldkeepers:chalk', .6); g.line((74, y, 71), (60, y, 73), 'coal_block'); g.mark('sign:Somebody dropped this. It is still warm.', 84, y + 1, 72)
    X, Z = 28, 6                                                                     # a farmhouse: finished on the left, planned on the right
    g.box(X, y, Z, X + 13, y, Z + 9, B_); g.box(X, y + 1, Z, X + 7, y + 6, Z + 9, P_); g.box(X + 1, y + 1, Z + 1, X + 6, y + 6, Z + 8, 'air'); g.gable(X, y + 7, Z, X + 7, Z + 9, 'worldkeepers:chalk', along='z', wall=P_)
    for a, b in ((X + 13, Z), (X + 13, Z + 9)): g.box(a, y + 1, b, a, y + 6, b, B_)
    for q in range(X + 8, X + 14): [g.set(q, h, b, B_) for h in (y + 1, y + 6) for b in (Z, Z + 9)]
    for q in range(Z, Z + 10): [g.set(X + 13, h, q, B_) for h in (y + 1, y + 6)]
    for q in range(5): [g.set(X + 13, y + 7 + q, b, B_) for b in (Z + q, Z + 9 - q)]
    g.box(X + 3, y + 1, Z + 9, X + 3, y + 2, Z + 9, 'air'); g.box(X + 5, y + 3, Z + 9, X + 6, y + 4, Z + 9, 'glass'); g.box(X + 1, y - 4, Z + 1, X + 6, y - 1, Z + 6, SOIL); g.box(X + 2, y - 3, Z + 2, X + 5, y - 1, Z + 5, 'air'); g.box(X + 1, y, Z + 1, X + 6, y, Z + 8, 'spruce_planks'); g.box(X + 5, y - 3, Z + 2, X + 5, y - 1, Z + 2, 'ladder[facing=west]'); g.box(X + 6, y - 3, Z + 2, X + 6, y - 1, Z + 2, SOIL); g.set(X + 5, y, Z + 2, 'ladder[facing=west]')
    g.mark('chest:worldkeepers:traveller', X + 2, y - 3, Z + 2); g.set(X + 2, y - 3, Z + 5, 'worldkeepers:paper_log'); g.set(X + 2, y - 2, Z + 5, 'lantern'); g.mark('sign:To do: roof. Door. Cow. (I have never been good at cows.)', X + 4, y - 3, Z + 5); g.set(X + 2, y + 1, Z + 2, 'lectern[facing=south]'); g.set(X + 1, y + 1, Z + 7, 'cartography_table')
    g.box(X + 18, y + 1, Z + 3, X + 20, y + 2, Z + 4, P_); g.box(X + 21, y + 2, Z + 3, X + 21, y + 3, Z + 4, P_); [g.set(X + a, y, Z + b, 'coal_block') for a, b in ((18, 3), (20, 4))]; [g.set(X + a, y + 1, Z + 5, P_) for a in (17,)]; g.set(X + 21, y + 4, Z + 3, 'worldkeepers:chalk'); g.mark('sign:Cow, third try.', X + 19, y + 1, Z + 7)
    X, Z = 84, 13; g.tube(X, y, Z, 4, 15, P_); g.cone(X, y + 15, Z, 5.4, 7, B_); g.box(X, y + 1, Z + 4, X, y + 2, Z + 4, 'air'); g.ladder(X, y + 1, Z - 3, 13, 'south'); g.disc(X, y + 13, Z, 3, 'worldkeepers:chalk'); g.set(X, y + 13, Z - 3, 'ladder[facing=south]'); g.box(X, y + 14, Z + 4, X, y + 14, Z + 6, 'worldkeepers:paper_log')           # a windmill, with the wind still missing
    for i in range(1, 9): [g.set(X + a * i, y + 14 + b * i, Z + 6, 'worldkeepers:chalk' if i % 2 else P_) for a, b in ((1, 1), (-1, 1), (1, -1), (-1, -1)) if y + 14 + b * i > y]
    g.box(X - 1, y + 14, Z + 4, X + 1, y + 15, Z + 4, 'air'); g.set(X + 1, y + 14, Z - 1, 'barrel[facing=up]')
    for x, z, h in ((10, 30, 12), (14, 58, 10), (96, 40, 13), (62, 78, 11), (54, 8, 10), (36, 76, 12)): g.tree(x, y + 1, z, 'oak', h, log='worldkeepers:paper_log', leaves='worldkeepers:paper_leaves')
    for k in range(46):                                                              # flowers that wait to be told what colour they are
        a = k * 2.4; x, z = 52 + round((36 + k % 5) * 1.12 * math.cos(a)), 43 + round((29 + k % 4) * math.sin(a))
        if g.get(x, y, z) and g.free(x, y + 1, z) and not (o <= x <= o + 64 and o <= z <= o + 46): g.set(x, y + 1, z, 'pale_flower')
    g.mark('point:pale_field', o + 32, y + 1, o + 23); g.mark('mob:wrongpost:1', o + 50, y + 1, o + 23); g.mark('sign:Somebody left this one for the smith. Until then: touch the flowers. They like it.', o - 3, y + 1, o + 20); trim(g, y, 4, 5)


CROPS = dict(buried_sun='sunflower[half=lower]', last_migration='wheat[age=7]', sleeping_kingdom='allium', bone_orchard='white_tulip', borrowed_moon='azure_bluet', seventh_expedition='red_tulip', false_heaven='lily_of_the_valley', museum='oxeye_daisy', workshop='cornflower')
for k_, w_ in enumerate(FIELDS):
    @build(f'strip_{w_}', (7, 9, 45), base=(31 - 7 * k_, 1, 22))
    def field(g, k_=k_, w_=w_):
        g.box(0, 1, 0, 6, 1, 44, LAWN); g.box(0, 2, 0, 6, 8, 44, 'air'); g.path([(0, 1, 22), (6, 1, 22)], LANE, 3)
        for z in range(1, 44):
            for x in range(7):
                if abs(z - 22) < 3 or (x * 5 + z * 3) % 4 == 0: continue
                if '=lower' in CROPS[w_]: (x + z) % 3 == 0 and (g.set(x, 2, z, 'sunflower[half=lower]'), g.set(x, 3, z, 'sunflower[half=upper]'))
                elif 'wheat' in CROPS[w_]: g.set(x, 1, z, 'farmland[moisture=7]'); g.set(x, 2, z, CROPS[w_])
                else: g.set(x, 2, z, CROPS[w_] if (x + z * 2) % 3 else 'short_grass')
        k_ % 3 == 1 and g.tree(3, 2, 9 + k_ * 3, 'oak', 6)


# --- things that repeat ----------------------------------------------------------------------------------------------
@build('hamlet', (47, 24, 47), base=(23, 5, 23))
def hamlet(g):
    """Four houses, one well, one request."""
    p = Plan(22, 20, 4); p.way([(-23, 3), (-8, 0), (8, 2), (23, -2)], 3); p.way([(0, 0), (3, 10), (0, 22)], 3); p.reserve(-4, 4, -9, -3, 0); p.homes = []
    for i, (role, w, d, near, o) in enumerate([('plain', 8, 7, (-14, -8), dict(n=1, base='limewash')), ('joiner', 8, 8, (12, -10), dict(n=2)), ('weaver', 7, 7, (-12, 12), dict(n=1, base='valley_brick', doors='warped')), ('geese', 8, 7, (14, 12), dict(n=1, base='road_cobble', doors='crimson'))]): q = p.place(w, d, near); q and p.homes.append((role, w, d, q, dict(seed=i + 60, roof='reed_thatch') | o))
    s = np.pad(p.street, 1)[:, None, :]; g.where(0, 5, 0, 46, 5, 46, lambda X, Y, Z: s, LANE)
    ground_of(p, lambda x, z: 0)
    for role, w, d, (x, z, front, _), o in p.homes: house(F(g, x + 23, 5, z + 23, front), w, d, role, **o)
    for i in range(4): q = p.plot(8, 7, (15 * math.cos(i * 1.6), 15 * math.sin(i * 1.6))); q and garden(g, q[0] + 23, 5, q[1] + 23, 8, 7, ('veg', 'barley', 'hens', 'orchard')[i], i)
    g.box(21, 5, 15, 25, 5, 19, 'road_cobble'); g.box(22, 2, 16, 24, 6, 18, 'road_cobble'); g.box(23, 2, 17, 23, 6, 17, 'water'); g.set(23, 6, 17, 'air'); lamp_post(g, 27, 5, 21); g.where(0, 5, 0, 46, 5, 46, lambda X, Y, Z: (g.a[:, 5:6, :] == 0) & (np.hypot(X - 23, Z - 23) < 23), LAWN)
    for a in (21, 25): g.box(a, 6, 17, a, 8, 17, 'oak_frame[axis=y]')
    hip(F(g, 21, 5, 19, 'south'), 0, 4, 0, 4, 4, 'reed_thatch', 1); g.set(23, 8, 17, 'chain[axis=y]'); g.set(23, 7, 17, 'cauldron')
    for x, z, k, h in ((5, 14, 'oak', 11), (41, 36, 'oak', 9), (30, 5, 'birch', 9), (6, 40, 'birch', 8)): g.tree(x, 6, z, k, h)
    trim(g, 5, 3, 8); g.mark('mob:gate_goose:1', 26, 6, 25); g.mark('chest:hamlet', 27, 6, 18); g.mark('npc:hamlet_elder', 21, 6, 21)


@build('wayside_inn', (43, 34, 41), base=(21, 5, 21))
def wayside_inn(g):
    blob(g, 21, 5, 20, 18, LAWN, 2); g.where(0, 6, 0, 42, 20, 40, lambda X, Y, Z: np.hypot(X - 21, Z - 20) < 17, 'air'); g.where(0, 5, 0, 42, 5, 40, lambda X, Y, Z: ((X - 21) / 14) ** 2 + ((Z - 26) / 5.5) ** 2 + g.noise(X, Z, 4) * .15 < 1, mix(('road_cobble', 6), ('gravel', 2), ('mossy_cobblestone', 1)))
    house(F(g, 13, 5, 21, 'south'), 15, 11, 'lodge', 3, 'valley_brick', 'limewash', 'slate_shingle', doors='dark_oak', shutter='dark_oak', jetty=1, dorm=2, seed=71, awning='awning_red'); lamp_post(g, 9, 5, 23); lamp_post(g, 33, 5, 23)
    for x in (14, 25): g.set(x, 6, 27, TABLE); g.set(x - 1, 6, 27, 'spruce_stairs[facing=west]'); g.set(x + 1, 6, 27, 'spruce_stairs[facing=east]')
    g.box(31, 6, 29, 31, 13, 29, 'oak_frame[axis=y]'); g.box(29, 13, 29, 31, 13, 29, 'oak_frame[axis=x]'); g.box(28, 10, 29, 29, 12, 29, 'awning_red'); g.set(29, 12, 29, 'gold_block')                                                                                                              # the sign: a red goose, more or less
    f = F(g, 32, 5, 17, 'south'); f.box(0, 0, 0, 5, 0, 5, 'road_cobble'); [f.box(a, 1, b, a, 3, b, 'oak_frame[axis=y]') for a in (0, 5) for b in (0, 5)]; f.box(0, 1, 5, 5, 3, 5, BOARDS); f.box(1, 1, 4, 4, 1, 4, 'hay_block'); hip(f, 0, 5, 0, 5, 3, 'reed_thatch', 1); g.mark('mob:post_pony:1', 34, 6, 16)
    garden(g, 4, 5, 8, 8, 7, 'veg', 3); g.crates(10, 6, 19, 4); g.tree(6, 6, 27, 'oak', 11); g.tree(35, 6, 8, 'birch', 9); g.tree(20, 6, 5, 'oak', 8); g.mark('npc:wayside_host', 20, 6, 24); g.mark('chest:wayside', 30, 6, 21); g.mark('sign:THE RED GOOSE. It was a very bad painter.', 32, 6, 30); trim(g, 5, 3, 6)


@build('ruined_waystation', (31, 24, 29), base=(15, 4, 14))
def ruined_waystation(g):
    blob(g, 15, 4, 14, 12, TRODDEN, 5); f = waystation(g, 11, 4, 16, True); f.mark('chest:ruin', 8, 1, 4); f.mark('mob:candlesnipe:2', 4, 1, -3); g.tree(17, 5, 12, 'oak', 10); g.tree(5, 5, 9, 'birch', 8); g.rocks(25, 5, 19, 2.4, COB); g.rocks(6, 5, 20, 1.6, COB); g.mark('sign:Waystation Four. There is a tree in it. It got here first.', 9, 5, 21); trim(g, 4, 3, 4)


@build('pedlar_camp', (25, 18, 25), base=(12, 2, 12))
def pedlar_camp(g):
    blob(g, 12, 2, 12, 10, TRODDEN, 9); g.disc(12, 2, 12, 1.6, 'gravel'); g.set(12, 3, 12, 'campfire[lit=true]'); g.box(10, 3, 15, 14, 3, 15, 'stripped_oak_log[axis=x]')
    tent(F(g, 8, 2, 9, 'south'), 'yellow_wool'); tent(F(g, 16, 2, 9, 'south'), 'red_wool'); cart(F(g, 19, 2, 14, 'west'), ['barrel[facing=up]', 'orange_wool', 'hay_block', 'decorated_pot', 'melon', 'barrel[facing=up]'], 'awning_red'); g.set(15, 3, 13, 'barrel[facing=up]'); g.set(16, 3, 13, 'chest[facing=west]')
    for x in range(6, 19, 4): g.box(x, 3, 19, x, 5, 19, 'spruce_fence')
    for x in range(6, 18): g.set(x, 6 if x % 4 == 2 else 5, 19, 'spruce_fence' if x % 4 == 2 else 'chain[axis=x]')
    for k, x in enumerate(range(7, 18, 2)): x % 4 == 2 or g.set(x, 4, 19, ('lantern[hanging=true]', 'red_wool', 'light_blue_wool')[k % 3])
    g.tree(5, 3, 5, 'oak', 9); g.tree(20, 3, 4, 'birch', 8); g.mark('npc:camp_pedlar', 12, 3, 14); g.mark('chest:worldkeepers:traveller', 9, 3, 14); trim(g, 2, 3, 3)


def cart(f, load, cover=None):
    """A two-wheeled cart, five long."""
    f.box(-1, 2, 0, 1, 2, 4, 'spruce_slab[type=top]')
    for a in (-2, 2): f.put(a, 1, 1, 'spruce_trapdoor[facing=@right,open=true]' if a > 0 else 'spruce_trapdoor[facing=@left,open=true]'); f.put(a, 1, 3, 'spruce_trapdoor[facing=@right,open=true]' if a > 0 else 'spruce_trapdoor[facing=@left,open=true]'); f.put(a, 2, 2, 'oak_fence')
    for i, m in enumerate(load): f.put(i % 3 - 1, 3 + i // 9, i // 3 % 3 + 1, m)
    if cover: f.box(-1, 5, 0, 1, 5, 4, cover); [f.box(a, 3, b, a, 4, b, 'oak_fence') for a in (-1, 1) for b in (0, 4)]
    f.put(0, 2, -1, 'oak_fence'); f.put(0, 2, -2, 'oak_fence')


@build('caravan', (27, 10, 19), base=(13, 2, 9))
def caravan(g):
    """Three carts in a ring for the night, with goods from everywhere."""
    g.disc(13, 2, 9, 8, mix(('grass_block', 4), ('coarse_dirt', 2), ('hay_block', 0.2))); cart(F(g, 6, 2, 8, 'east'), ['barrel[facing=up]', 'hay_block', 'orange_wool', 'white_wool', 'barrel[facing=up]', 'melon'], 'awning_red'); cart(F(g, 20, 2, 10, 'west'), ['decorated_pot', 'pumpkin', 'blue_wool', 'barrel[facing=up]', 'barrel[facing=up]', 'hay_block'], 'awning_blue'); cart(F(g, 13, 2, 4, 'south'), ['potted_poppy', 'barrel[facing=up]', 'potted_fern', 'yellow_wool', 'hay_block', 'barrel[facing=up]'], 'white_wool')
    g.set(13, 3, 12, 'campfire[lit=true]'); g.box(11, 3, 14, 15, 3, 14, 'stripped_oak_log[axis=x]'); g.mark('npc:caravan_lead', 14, 3, 11); g.mark('chest:caravan', 10, 3, 11); g.mark('mob:post_pony:2', 18, 3, 15)


@build('beacon_tower', (25, 42, 25), base=(12, 3, 12))
def beacon_tower(g):
    """One of the old signal towers. From its top one sees the next."""
    c = 12; blob(g, c, 3, c, 10, TRODDEN, 7); g.tube(c, 1, c, 4, 25, RUBBLE); [g.disc(c, y, c, 3, 'spruce_planks') for y in (3, 10, 17, 24)]; g.disc(c, 25, c, 5, 'stone_bricks'); g.disc(c, 24, c, 4.4, 'stone_bricks'); g.ring(c, 26, c, 5, 'road_cobble_wall'); g.disc(c, 24, c, 2.6, 'spruce_planks'); g.box(c, 4, c + 4, c, 5, c + 4, 'air'); [g.ring(c, y, c, 4.4, 'valley_brick') for y in (9, 16)]
    for a in range(0, 360, 90): x, z = c + round(4 * math.cos(math.radians(a + 45))), c + round(4 * math.sin(math.radians(a + 45))); g.box(x, 2, z, x, 27, z, 'stone_bricks'); g.set(x, 28, z, 'brass_lamp')
    for y in (6, 13, 20):
        for a, b in ((4, 0), (-4, 0)): g.box(c + a, y, c + b, c + a, y + 1, c + b, 'air' if y > 6 else 'leaded_glass')
    for y in range(4, 26): g.set(c, y, c - 3, 'ladder[facing=south]')
    g.set(c, 26, c, 'stone_bricks'); g.set(c, 27, c, 'campfire[lit=true]'); g.set(c - 2, 26, c - 2, 'waystation_lamp_cold'); g.set(c + 2, 4, c, 'barrel[facing=up]'); g.set(c - 2, 11, c, 'hay_block'); [g.set(c, y, c + 1, 'lantern[hanging=true]') for y in (9, 16, 23)]; g.set(c + 2, 18, c + 1, 'red_bed[part=foot,facing=south]'); g.set(c + 2, 18, c + 2, 'red_bed[part=head,facing=south]'); g.set(c - 2, 18, c, 'bookshelf')
    g.rocks(5, 4, 18, 2); g.rocks(20, 4, 7, 1.7); g.tree(20, 4, 18, 'spruce', 9); g.mark('chest:beacon', c + 2, 18, c - 1); g.mark('mob:tattler:1', c + 2, 4, c + 7); g.mark('sign:Watchman wanted. Must like ladders.', c + 2, 4, c + 5); trim(g, 3, 3, 2)


# --- found along the way ----------------------------------------------------------------------------------------------
DARKSTONE = mix(('cobblestone', 4), ('stone_bricks', 5), ('mossy_stone_bricks', 3), ('cracked_stone_bricks', 2), ('mossy_cobblestone', 2))
ROCK = mix(('stone', 7), ('andesite', 3), ('cobblestone', 2), ('mossy_cobblestone', 1), ('tuff', 1))
SOIL = mix(('dirt', 5), ('coarse_dirt', 3), ('rooted_dirt', 2))
TRODDEN = mix(('grass_block', 3), ('coarse_dirt', 2), ('dirt_path', 3))


def blob(g, x, y, z, r, m, seed=0, rough=.5, h=1):
    """A patch with a ragged rim."""
    rnd = random.Random(seed); w = [rnd.uniform(-1, 1) for _ in range(6)]
    g.where(x - r - 2, y, z - r - 2, x + r + 2, y + h - 1, z + r + 2, lambda X, Y, Z: np.hypot(X - x, Z - z) < r - 1 + rough * 2 * sum(w[k] * np.sin((k + 2) * np.arctan2(Z - z, X - x) + w[k] * 6) for k in range(6)) * .5, m)


def room(g, x0, y, z0, x1, h, z1, wall=DARKSTONE, floor='stone_bricks', beams=True):
    """A cellar room: walls, floor and vault, hollow inside."""
    g.box(x0 - 1, y - 1, z0 - 1, x1 + 1, y + h, z1 + 1, wall); g.box(x0, y - 1, z0, x1, y - 1, z1, floor); g.box(x0, y, z0, x1, y + h - 1, z1, 'air')
    if beams:
        for x in range(x0 + 1, x1, 4): g.box(x, y + h - 1, z0, x, y + h - 1, z1, 'oak_frame[axis=z]'); g.set(x, y + h - 2, z0, 'oak_frame[axis=y]'); g.set(x, y + h - 2, z1, 'oak_frame[axis=y]')
    g.set((x0 + x1) // 2, y + h - 2, (z0 + z1) // 2, 'lantern[hanging=true]')
    if beams and ((x0 + x1) // 2 - x0 - 1) % 4: g.set((x0 + x1) // 2, y + h - 1, (z0 + z1) // 2, 'oak_frame[axis=x]')


def hall(g, x0, y, z0, x1, z1, h=3): g.where(x0 - 1, y - 1, z0 - 1, x1 + 1, y + h, z1 + 1, lambda X, Y, Z: ~((X >= x0) & (X <= x1) & (Z >= z0) & (Z <= z1) & (Y >= y) & (Y < y + h)) & (g.a[x0 - 1:x1 + 2, y - 1:y + h + 1, z0 - 1:z1 + 2] == 0), DARKSTONE); g.box(x0, y, z0, x1, y + h - 1, z1, 'air')


@build('signal_tower', (33, 56, 33), base=(16, 6, 16))
def signal_tower(g):
    """A watchtower with a signal fire. One fire: trouble. Two fires: very large trouble."""
    c = 16; blob(g, c, 6, c, 12, TRODDEN, 3); g.tower(c, 6, c, 5, 28, RUBBLE, top='battlement', trim='stone_bricks', floors=7)
    for y, r in ((20, 6.4), (27, 6.6)): g.ring(c, y, c, r, 'valley_brick', t=1.2)
    for t in range(0, 360, 45):                                       # a timber gallery under the crown
        X, Z = c + round(8 * math.cos(math.radians(t))), c + round(8 * math.sin(math.radians(t))); g.line((c + round(5 * math.cos(math.radians(t))), 24, c + round(5 * math.sin(math.radians(t)))), (X, 28, Z), 'spruce_log[axis=y]'); g.box(X, 29, Z, X, 32, Z, 'spruce_fence')
    g.ring(c, 29, c, 8, 'spruce_planks', t=2); g.ring(c, 30, c, 8, 'spruce_fence')
    for t in (0, 180): X, Z = c + round(6 * math.cos(math.radians(t))), c; g.box(min(X, X - (1 if t == 0 else -1)), 30, Z, max(X, X - (1 if t == 0 else -1)), 31, Z, 'air')
    g.tube(c, 35, c, 2, 2, 'iron_bars'); g.cyl(c, 35, c, 1.4, 1, 'polished_blackstone_bricks'); g.box(c, 36, c, c, 36, c, 'signal_fire_cold')
    for t in range(45, 360, 90): X, Z = c + round(4 * math.cos(math.radians(t))), c + round(4 * math.sin(math.radians(t))); g.box(X, 35, Z, X, 41, Z, 'stripped_spruce_log[axis=y]')
    g.ring(c, 42, c, 4.3, 'spruce_planks', t=1.2)
    g.box(c + 3, 35, c - 1, c + 3, 36, c + 1, 'spruce_log[axis=z]'); g.box(c + 5, 6, c + 4, c + 10, 6, c + 9, 'coarse_dirt'); g.gable(c + 5, 9, c + 4, c + 10, c + 9, 'spruce_planks'); [g.box(x, 7, z, x, 8, z, 'spruce_log[axis=y]') for x in (c + 5, c + 10) for z in (c + 4, c + 9)]
    g.set(c + 7, 7, c + 6, 'hay_block'); g.set(c + 8, 7, c + 6, 'hay_block'); g.set(c + 7, 8, c + 6, 'hay_block'); g.set(c + 9, 7, c + 8, 'barrel[facing=up]'); g.rocks(c - 11, 7, c + 6, 2.4); g.rocks(c + 9, 7, c - 9, 1.8); g.tree(c - 11, 7, c - 8, 'spruce', 10)
    g.banner(c, 28, c - 7, 'red', 'north', 8, 2); g.mark('chest:signal', c + 2, 35, c + 3); g.mark('mob:bandit:2', c + 2, 7, c + 9); g.mark('mob:bandit_archer:1', c - 3, 35, c + 2); g.mark('point:signal_fire', c + 1, 35, c + 1)
    g.mark('sign:SIGNALS. One fire: trouble. Two fires: very large trouble. Three fires: the tower is on fire.', c + 3, 7, c + 8)


@build('wrecked_coach', (31, 18, 27), base=(15, 3, 13))
def wrecked_coach(g):
    """It lost an argument with a tree. The tree has moved on."""
    blob(g, 15, 3, 13, 11, TRODDEN, 9); g.tree(6, 4, 12, 'oak', 9); f = F(g, 15, 4, 13, 'south')
    g.box(9, 4, 9, 18, 9, 15, 'dark_oak_planks'); g.box(10, 5, 10, 17, 8, 14, 'air'); g.box(9, 10, 9, 18, 10, 15, 'red_terracotta'); g.box(9, 4, 8, 18, 4, 16, 'dark_oak_slab[type=top]')
    for x in (11, 14, 16): g.box(x, 7, 15, x, 8, 15, 'leaded_glass'); g.box(x, 7, 9, x, 8, 9, 'leaded_glass')
    g.box(13, 5, 15, 13, 7, 15, 'air'); g.box(8, 8, 10, 9, 10, 14, 'air'); g.box(17, 10, 11, 18, 10, 13, 'air')
    for x, y, z in ((10, 6, 17), (17, 6, 17), (22, 4, 9)):
        for t in range(0, 360, 30): g.set(x + round(2 * math.cos(math.radians(t))), y + (round(2 * math.sin(math.radians(t))) if y > 5 else 0), z + (0 if y > 5 else round(2 * math.sin(math.radians(t)))), 'stripped_dark_oak_log[axis=y]')
        g.box(x - 1, y, z, x + 1, y, z, 'dark_oak_fence')
    for x, z, m in ((20, 14, 'barrel[facing=east]'), (21, 16, 'red_wool'), (23, 13, 'barrel[facing=up]'), (22, 12, 'blue_wool'), (19, 18, 'decorated_pot'), (24, 17, 'white_wool'), (12, 19, 'barrel[facing=south]'), (18, 20, 'jukebox')): g.set(x, 4, z, m)
    g.set(14, 5, 10, 'dark_oak_stairs[facing=north]'); g.set(12, 5, 10, 'dark_oak_stairs[facing=north]'); g.set(15, 4, 21, 'campfire[lit=true]'); g.set(5, 4, 15, 'poppy'); g.set(7, 4, 15, 'flower_jar')
    g.mark('chest:coach', 16, 5, 12); g.mark('mob:candlesnipe:2', 22, 4, 19); g.mark('mob:tattler:1', 9, 4, 20); g.mark('point:wreck', 15, 4, 19)
    g.mark('sign:Day 1. The driver knows a short cut.', 10, 4, 19); g.mark('sign:Day 2. The driver and the tree are not speaking.', 14, 4, 22); g.mark('sign:Day 4. The driver has apologised to the tree. It was accepted. They are engaged. We are walking.', 8, 4, 17)


@build('sunken_chapel', (47, 52, 47), base=(23, 18, 23))
def sunken_chapel(g):
    """The chapel went down one Sunday during a very long sermon. The bell still sticks out."""
    c = 23; stone = mix(('stone_bricks', 5), ('mossy_stone_bricks', 5), ('cobblestone', 1), ('mossy_cobblestone', 2)); blob(g, c, 18, c, 19, mix(('grass_block', 3), ('mud', 2), ('moss_block', 2)), 5)
    g.where(0, 11, 0, 46, 18, 46, lambda X, Y, Z: np.hypot(X - c, Z - c) < 11 + (Y - 11) * .9, SOIL); g.where(0, 12, 0, 46, 17, 46, lambda X, Y, Z: np.hypot(X - c, Z - c) < 10 + (Y - 11) * .9, 'water'); g.where(0, 18, 0, 46, 18, 46, lambda X, Y, Z: np.hypot(X - c, Z - c) < 16.4, 'air')
    # nave, floor at 11, roof out of the water
    g.box(c - 6, 10, c - 11, c + 6, 20, c + 11, stone); g.box(c - 5, 11, c - 10, c + 5, 20, c + 10, 'air'); g.floor(c - 5, 10, c - 10, c + 5, c + 10, 'stone_bricks', checker='polished_andesite'); g.gable(c - 6, 21, c - 11, c + 6, c + 11, 'slate_shingle', along='z', pitch=2, wall=stone)
    for z in range(c - 8, c + 9, 4):
        for x in (c - 6, c + 6): g.box(x, 13, z, x, 16, z, 'light_blue_stained_glass'); g.box(x, 17, z, x, 19, z, 'leaded_glass'); g.buttress(x + (1 if x > c else -1), 11, z + 2, 8, stone, 'east' if x > c else 'west', 2)
        g.box(c - 5, 20, z, c + 5, 20, z, 'oak_frame[axis=x]'); g.set(c, 19, z, 'chain[axis=y]'); g.set(c, 18, z, 'lantern[hanging=true]')
        if z < c + 7: [g.set(c + i, 11, z, 'spruce_stairs[facing=south]') for i in (-4, -3, -2, 2, 3, 4)]
    # steeple in front, slightly offended
    g.box(c - 4, 10, c + 11, c + 4, 34, c + 18, stone); g.box(c - 3, 11, c + 12, c + 3, 33, c + 17, 'air'); g.box(c - 1, 11, c + 11, c + 1, 14, c + 11, 'air'); g.box(c - 3, 10, c + 12, c + 3, 10, c + 17, 'stone_bricks')
    for x in (c - 4, c + 4): g.box(x, 27, c + 13, x, 31, c + 16, 'air')
    for z in (c + 11, c + 18): g.box(c - 2, 27, z, c + 2, 31, z, 'air')
    g.box(c - 3, 26, c + 12, c + 3, 26, c + 17, 'spruce_planks'); g.hip(c - 4, 35, c + 11, c + 4, c + 18, 'slate_shingle', pitch=2); g.box(c, 32, c + 14, c, 33, c + 14, 'chain[axis=y]'); g.set(c, 31, c + 14, 'bell_brass'); g.spiral(c, 11, c + 15, 2.4, 15, 'stone_bricks'); g.set(c, 27, c + 15, 'air')
    g.box(c - 1, 19, c + 18, c + 1, 21, c + 18, 'air'); g.box(c - 1, 18, c + 17, c + 1, 18, c + 23, 'spruce_planks'); g.disc(c, 18, c + 15, 2.3, 'spruce_planks'); g.spiral(c, 11, c + 15, 2.4, 15, 'stone_bricks')
    # altar with the way down behind it
    g.box(c - 2, 11, c - 9, c + 2, 11, c - 7, 'polished_andesite'); g.box(c - 1, 12, c - 8, c + 1, 12, c - 8, 'smooth_stone'); g.set(c - 1, 13, c - 8, 'candle[candles=4,lit=true]'); g.set(c + 1, 13, c - 8, 'candle[candles=3,lit=true]')
    room(g, c - 5, 4, c - 9, c + 5, 5, c - 2); g.box(c - 4, 4, c - 10, c - 4, 11, c - 10, 'ladder[facing=south]'); g.box(c - 4, 11, c - 10, c - 4, 12, c - 10, 'air'); g.box(c - 4, 4, c - 11, c - 4, 10, c - 11, stone); [g.set(c - 4, y, c - 10, 'ladder[facing=south]') for y in range(4, 11)]
    for x in (c - 1, c + 2): g.box(x, 4, c - 6, x, 4, c - 4, 'smooth_stone'); g.set(x, 5, c - 6, 'grave_worn')
    hall(g, c - 1, 4, c - 1, c + 1, c + 2); room(g, c - 6, 4, c + 3, c + 6, 5, c + 9); g.box(c - 1, 4, c + 2, c + 1, 6, c + 3, 'air'); g.box(c - 6, 3, c + 5, c + 6, 3, c + 7, 'water'); g.box(c - 6, 2, c + 5, c + 6, 2, c + 7, 'mossy_cobblestone'); g.box(c, 3, c + 5, c, 3, c + 7, 'stone_bricks')
    hall(g, c - 9, 4, c + 8, c - 7, c + 9); room(g, c - 14, 4, c + 5, c - 10, 5, c + 10, floor='smooth_stone'); g.box(c - 10, 4, c + 8, c - 6, 6, c + 9, 'air'); g.box(c - 14, 4, c + 5, c - 13, 4, c + 5, 'bookshelf'); g.set(c - 12, 4, c + 5, 'bell_brass')
    g.mark('mob:worldkeepers:smudge:2', c + 2, 4, c + 8); g.mark('mob:candlesnipe:2', c + 3, 4, c - 3); g.mark('chest:chapel', c - 13, 4, c + 9); g.mark('chest:ruin', c + 4, 4, c - 8); g.mark('mob:reed_heron:1', c + 17, 19, c + 3); g.mark('point:chapel', c, 19, c + 21)
    g.mark('sign:The sermon was about patience. We are up to page nine.', c + 3, 11, c - 7); g.mark('sign:Mind the step. There used to be fewer of them.', c + 2, 19, c + 22)
    for i in range(14): t = i * .9; q = 13 + i % 3; g.get(c + round(q * math.cos(t)), 17, c + round(q * math.sin(t))) == 'water' and g.set(c + round(q * math.cos(t)), 18, c + round(q * math.sin(t)), 'lily_pad')
    g.tree(5, 19, 8, 'willow', 9); g.tree(40, 19, 38, 'willow', 8)


@build('beanstalk', (53, 104, 53), base=(26, 5, 26))
def beanstalk(g):
    """Somebody sold a cow for this."""
    c = 26; blob(g, c, 5, c, 9, SOIL, 2); top = 82
    for k in range(3):
        for i in range(0, (top - 1) * 2): y = 3 + i / 2; a = y * .16 + k * 2.09; q = 2.1 - y * .008; g.sphere(round(c + q * math.cos(a)), round(y), round(c + q * math.sin(a)), 1.6 - y * .006, 'bean_stem[axis=y]')
    for i in range(0, (top - 6) * 2 + 1):                             # a leaf for every step
        a = i * .2; y = 6 + i // 2; m = f'bean_leaf_slab[type={"top" if i % 2 else "bottom"}]'
        for q in (3.6, 4.3, 5, 5.7): x, z = round(c + q * math.cos(a)), round(c + q * math.sin(a)); g.set(x, y, z, m); [g.set(x, y + j, z, 'air') for j in (1, 2, 3) if g.get(x, y + j, z) not in (None, 'air')]
        if i % 9 == 4: x, z = round(c + 6.5 * math.cos(a)), round(c + 6.5 * math.sin(a)); g.set(x, y, z, 'bean_leaf'); g.set(x, y + 1, z, 'lantern' if i % 27 == 4 else 'oxeye_daisy')
    for y in (22, 40, 58): a = y * 1.3; x, z = c + 11 * math.cos(a), c + 11 * math.sin(a); g.line((c, y - 3, c), (x, y, z), 'bean_stem[axis=x]'); g.sphere(round(x), y, round(z), 4.4, 'bean_leaf', squash=.35); g.line((round(x), y + 1, round(z) - 2), (round(x), y + 1, round(z) + 2), 'melon')
    white = mix(('white_wool', 7), ('snow_block', 4), ('calcite', 1))
    for x, z, r in ((c, c, 14), (c - 12, c + 5, 8), (c + 11, c - 7, 9), (c + 8, c + 12, 8), (c - 9, c - 12, 7)): g.sphere(x, top, z, r, white, squash=.34)
    g.where(0, top + 1, 0, 52, top + 8, 52, lambda X, Y, Z: True, 'air'); g.cyl(c, top - 7, c, 6.4, 10, 'air')
    for k in range(3):
        for i in range(24): y = top - 9 + i / 2; a = y * .16 + k * 2.09; g.sphere(round(c + 1.5 * math.cos(a)), round(y), round(c + 1.5 * math.sin(a)), 1.2, 'bean_stem[axis=y]')
    for i in range((top - 14) * 2, (top - 5) * 2 - 1): a = i * .2; y = 6 + i // 2; [g.set(round(c + q * math.cos(a)), y, round(c + q * math.sin(a)), f'bean_leaf_slab[type={"top" if i % 2 else "bottom"}]') for q in (3.6, 4.3, 5, 5.7)]
    y = top + 1                                                       # breakfast for somebody forty blocks tall
    g.cyl(c + 11, y, c - 7, 6, 1, 'white_terracotta'); g.ring(c + 11, y + 1, c - 7, 6, 'light_blue_terracotta'); g.sphere(c + 10, y + 1, c - 7, 3, 'white_wool', squash=.4); g.sphere(c + 10, y + 2, c - 7, 1.4, 'yellow_wool'); g.box(c + 13, y + 1, c - 10, c + 14, y + 1, c - 4, 'red_terracotta')
    g.tube(c - 12, y, c + 5, 4, 7, 'valley_brick', t=1.2, inside='air'); g.cyl(c - 12, y, c + 5, 3, 5, 'water'); g.ring(c - 17, y + 3, c + 5, 2, 'valley_brick', axis='z')
    g.box(c - 9, y, c - 18, c - 8, y, c - 7, 'iron_block'); g.sphere(c - 8, y, c - 6, 2.4, 'iron_block', squash=.3)
    g.tube(c + 8, y, c + 12, 3, 2, 'hay_block', t=1.4, inside='air'); g.set(c + 8, y, c + 12, 'golden_nest'); g.set(c + 9, y, c + 13, 'gold_block')
    g.mark('mob:gate_goose:3', c + 5, y, c + 9); g.mark('point:beanstalk_top', c + 5, y, c + 7); g.mark('point:beanstalk', c + 7, 6, c); g.set(c + 11, y, c, 'hay_block'); g.mark('chest:bean', c + 11, y + 1, c - 3)
    g.mark('sign:SOLD: one cow. BOUGHT: beans, magic, 3. COMPLAINTS: upstairs.', c + 8, 6, c + 2); g.mark('sign:Do not wake it. It has had no breakfast, and you are breakfast.', c + 6, y, c - 3)


def chessman(g, x, y, z, kind, m, h=9, fallen=False):
    """A piece on the giant's board."""
    if fallen: g.line((x - h // 2, y + 1, z), (x + h // 2, y + 1, z), m, 1.3); g.sphere(x + h // 2, y + 1, z, 2, m); return
    g.cyl(x, y, z, 2, 1, m); g.cyl(x, y + 1, z, 1.6, 1, m); g.cyl(x, y + 2, z, 1.1, h - 4, m); g.cyl(x, y + h - 3, z, 1.7, 1, m)
    if kind == 'pawn': g.sphere(x, y + h - 1, z, 1.6, m)
    elif kind == 'rook': g.cyl(x, y + h - 2, z, 2, 2, m); [g.set(x + i, y + h, z + j, m) for i, j in ((-2, 0), (2, 0), (0, -2), (0, 2))]
    elif kind == 'bishop': g.cone(x, y + h - 2, z, 1.7, 5, m); g.box(x, y + h, z + 1, x + 1, y + h, z + 2, 'air')
    elif kind == 'knight': g.box(x - 1, y + h - 2, z - 1, x + 1, y + h + 2, z + 1, m); g.box(x - 1, y + h + 1, z + 2, x + 1, y + h + 2, z + 3, m); g.set(x - 1, y + h + 3, z, m); g.set(x + 1, y + h + 3, z, m)
    else: g.cyl(x, y + h - 2, z, 2, 2, m); g.cone(x, y + h, z, 1, 3, m, r2=2.2); g.box(x, y + h + 3, z, x, y + h + 5, z, 'bell_brass' if kind == 'king' else m); kind == 'king' and g.box(x - 1, y + h + 4, z, x + 1, y + h + 4, z, 'bell_brass')


@build('giant_chess', (55, 40, 55), base=(27, 14, 27))
def giant_chess(g):
    """Stalemate since before the road."""
    o = 7; W, B_ = mix(('calcite', 3), ('diorite', 1)), mix(('polished_deepslate', 3), ('deepslate', 1)); blob(g, 27, 14, 27, 25, TRODDEN, 4); g.box(o - 2, 10, o - 2, o + 41, 14, o + 41, RUBBLE)
    for i in range(8):
        for j in range(8): g.box(o + 5 * i, 14, o + 5 * j, o + 5 * i + 4, 14, o + 5 * j + 4, W if (i + j) % 2 else B_)
    at = lambda i, j: (o + 5 * i + 2, 15, o + 5 * j + 2)
    for i, j, k, m, h in ((4, 0, 'king', B_, 14), (3, 1, 'queen', B_, 12), (0, 0, 'rook', B_, 9), (6, 2, 'knight', B_, 9), (1, 2, 'pawn', B_, 6), (5, 3, 'pawn', B_, 6), (7, 1, 'pawn', B_, 6), (4, 7, 'king', W, 14), (2, 5, 'queen', W, 12), (7, 7, 'rook', W, 9), (0, 6, 'pawn', W, 6), (3, 5, 'pawn', W, 6), (6, 5, 'pawn', W, 6), (1, 7, 'bishop', W, 10)): chessman(g, *at(i, j), k, m, h)
    chessman(g, *at(2, 3), 'pawn', B_, 8, True); chessman(g, *at(6, 6), 'bishop', B_, 10, True)
    # under the black king
    x, _, z = at(4, 0); room(g, x - 5, 4, z - 1, x + 5, 5, z + 7, wall=mix(('polished_deepslate', 2), ('deepslate_bricks', 3)), floor='calcite'); hall(g, x + 7, 4, z + 2, x + 8, z + 4); room(g, x + 10, 4, z, x + 16, 5, z + 6, wall='deepslate_bricks'); g.box(x + 6, 4, z + 2, x + 9, 6, z + 4, 'air')
    g.box(x + 4, 4, z + 6, x + 4, 14, z + 6, 'ladder[facing=west]'); g.box(x + 5, 4, z + 6, x + 5, 13, z + 6, 'deepslate_bricks')
    g.table(x, 4, z + 3, 2, 1, top=TABLE); g.set(x + 15, 4, z + 1, 'bookshelf'); g.set(x + 14, 4, z + 1, 'lectern[facing=south]')
    g.mark('mob:chess_pawn:3', *at(4, 4)); g.mark('mob:chess_pawn:2', x + 12, 4, z + 5); g.mark('chest:chess', x + 15, 4, z + 5); g.box(o + 21, 14, o + 6, o + 23, 14, o + 8, 'kings_square'); g.mark('point:checkmate', *at(4, 1)); g.mark('sign:Black to move. Black has been to move for three hundred years. Do not touch the pieces. They touch back.', *at(5, 7))
    g.mark('sign:Player One went out for a sandwich.', x + 3, 4, z + 6)


@build('smugglers_cave', (57, 42, 49), base=(28, 20, 24))
def smugglers_cave(g):
    """A hill that is mostly not there."""
    c = 28; g.where(0, 12, 0, 56, 36, 48, lambda X, Y, Z: np.hypot(np.hypot((X - c) / 1.35, (Z - 22) / 1.0), (Y - 16) * 1.15) < 16 + 1.8 * np.sin(X * .5) * np.cos(Z * .45) + np.sin(Y * .9 + X * .3), ROCK)
    g.where(0, 26, 0, 56, 36, 48, lambda X, Y, Z: (g.a[:, 26:37, :] > 0) & (np.pad(g.a, ((0, 0), (0, 1), (0, 0)))[:, 27:38, :] == 0), mix(('grass_block', 4), ('moss_block', 2)))
    # the cavern: a lake, a jetty, a bar
    cave = lambda X, Y, Z: np.hypot(np.hypot((X - c) / 1.5, (Z - 20) / 1.0), (Y - 9) * 1.5) < 11.5 + np.sin(X * .7) * .8 + np.cos(Z * .8) * .8
    g.where(4, 2, 2, 52, 22, 42, lambda X, Y, Z: np.hypot(np.hypot((X - c) / 1.5, (Z - 20) / 1.0), (Y - 9) * 1.4) < 14, ROCK); g.where(4, 7, 2, 52, 20, 42, cave, 'air'); g.where(4, 3, 2, 52, 6, 42, lambda X, Y, Z: cave(X, 9, Z) & (X > c - 2), 'water'); g.where(4, 6, 2, 52, 6, 42, lambda X, Y, Z: cave(X, 9, Z) & (X <= c - 2), mix(('gravel', 3), ('stone', 3), ('coarse_dirt', 1)))
    g.box(c - 3, 6, 19, c + 8, 6, 21, 'spruce_planks'); [g.box(x, 3, z, x, 7, z, 'spruce_log[axis=y]') for x in (c + 1, c + 8) for z in (19, 21)]; g.set(c + 8, 8, 19, 'lantern'); g.set(c + 1, 8, 21, 'lantern')
    g.box(c + 3, 6, 23, c + 9, 6, 25, 'dark_oak_planks'); g.box(c + 3, 7, 22, c + 9, 7, 22, 'dark_oak_slab[type=bottom]'); g.box(c + 3, 7, 26, c + 9, 7, 26, 'dark_oak_slab[type=bottom]'); g.box(c + 6, 7, 24, c + 6, 12, 24, 'spruce_fence'); g.box(c + 6, 9, 23, c + 6, 12, 25, 'black_wool'); g.set(c + 4, 7, 24, 'barrel[facing=up]')
    g.crates(c - 12, 7, 16, 7); g.barrels(c - 9, 7, 26, 6); g.box(c - 14, 7, 20, c - 14, 7, 23, TABLE); g.set(c - 14, 8, 21, 'brewing_stand'); [g.set(c - 12, 7, z, 'spruce_fence') for z in (20, 22)]; g.set(c - 8, 7, 21, 'campfire[lit=true]')
    # in by the mouth, out by the hollow stump
    for i in range(15): z = 42 - i; y = 20 - max(0, i - 1); g.box(c - 11, y, z, c - 8, y + 3, z, 'air'); g.box(c - 11, y - 1, z, c - 8, y - 1, z, 'cobblestone_stairs[facing=south]' if i > 1 else 'gravel'); g.box(c - 11, y - 2, z, c - 8, y - 2, z, ROCK); i in (8, 13) and g.set(c - 11, y + 3, z, 'lantern[hanging=true]')
    for i in range(-1, 5): g.set(c - 12 + i, 24, 43, 'spruce_log[axis=x]'); i in (-1, 4) and g.box(c - 12 + i, 20, 43, c - 12 + i, 23, 43, 'spruce_log[axis=y]')
    g.box(c - 11, 20, 40, c - 8, 23, 46, 'air')
    x, z = c + 13, 13; hall(g, x - 4, 7, z - 1, x - 2, z + 1); room(g, x - 1, 7, z - 3, x + 6, 5, z + 3, wall=ROCK, floor='spruce_planks'); g.box(x - 3, 7, z - 1, x - 1, 9, z + 1, 'air'); g.box(x - 3, 6, z - 1, x - 1, 6, z + 1, 'spruce_planks')
    g.box(x + 6, 7, z + 3, x + 6, 22, z + 3, 'ladder[facing=west]'); g.box(x + 7, 7, z + 3, x + 7, 22, z + 3, 'spruce_log[axis=y]'); g.shelf(x + 2, 7, z - 3, 3, 3); g.table(x + 2, 7, z, 2, 1, top=TABLE)
    g.mark('mob:bandit:3', c - 6, 7, 18); g.mark('mob:footpad:2', c - 10, 7, 24); g.mark('mob:bandit_archer:1', c + 7, 7, 20); g.mark('chest:smuggler', x + 4, 7, z - 2); g.mark('chest:ruin', c - 13, 7, 17); g.mark('point:smugglers', c - 9, 20, 45)
    g.mark('sign:NOTHING TO SEE HERE. Deliveries round the back.', c - 7, 20, 45); g.mark('sign:Tonight: 40 barrels of nothing, 2 crates of what do you mean.', c - 12, 7, 19); g.tree(c - 16, 20, 40, 'spruce', 9); g.tree(c + 16, 20, 42, 'oak', 7)


@build('circus', (71, 44, 71), base=(35, 4, 35))
def circus(g):
    """Every few hundred paces the world has a circus in it, if one is lucky."""
    c = 35; blob(g, c, 4, c, 31, mix(('grass_block', 4), ('dirt_path', 3), ('coarse_dirt', 2), ('hay_block', .15)), 8); H = 20
    stripe = lambda x, y, z: 'awning_red' if int((math.degrees(math.atan2(z - c, x - c)) + 360) // 15) % 2 else 'white_wool'
    g.tube(c, 5, c, 17, 7, stripe, t=1); top = lambda X, Z: 12 + H * np.maximum(0, 1 - np.hypot(X - c, Z - c) / 20) ** 1.5; g.cyl(c, 5, c, 16, 7, 'air'); g.where(c - 19, 12, c - 19, c + 19, 34, c + 19, lambda X, Y, Z: (np.hypot(X - c, Z - c) <= 19.3) & (Y <= top(X, Z) + .5) & (Y > top(X, Z) - 2.2), stripe); g.where(c - 16, 12, c - 16, c + 16, 30, c + 16, lambda X, Y, Z: Y <= top(X, Z) - 2.2, 'air')
    for t in range(0, 360, 30): x, z = c + round(18 * math.cos(math.radians(t))), c + round(18 * math.sin(math.radians(t))); g.box(x, 5, z, x, 13, z, 'oak_frame[axis=y]'); g.set(x, 14, z, 'brass_lamp')
    g.box(c, 32, c, c, 37, c, 'oak_frame[axis=y]'); g.box(c + 1, 35, c, c + 5, 37, c, 'awning_red'); g.box(c - 2, 5, c + 15, c + 2, 9, c + 19, 'air'); [g.box(c + s * 3, 5, c + 18, c + s * 3, 11, c + 18, 'oak_frame[axis=y]') for s in (-1, 1)]; g.box(c - 3, 10, c + 19, c + 3, 11, c + 19, 'awning_blue')
    g.disc(c, 4, c, 9, 'sand'); g.ring(c, 5, c, 9, 'red_terracotta'); g.box(c - 1, 5, c + 8, c + 1, 5, c + 10, 'air')
    for k in range(3): g.where(c - 16, 5 + k, c - 16, c + 16, 5 + k, c + 16, lambda X, Y, Z: ((d := np.hypot(X - c, Z - c)) > 11.5 + k * 1.5) & (d < 16.2) & ((abs(X - c) > 3) | (Z < c)), 'spruce_planks')
    for x in (c - 6, c + 6): g.box(x, 5, c - 3, x, 21, c - 3, 'oak_frame[axis=y]'); g.box(x - 1, 17, c - 4, x + 1, 17, c - 2, 'spruce_planks'); g.box(x, 5, c - 2, x, 16, c - 2, 'ladder[facing=south]'); g.set(x, 17, c - 2, 'ladder[facing=south]')
    g.box(c - 4, 17, c - 3, c + 4, 17, c - 3, 'chain[axis=x]'); g.box(c - 3, 5, c - 5, c + 3, 5, c - 1, 'slime_block'); g.sphere(c, 6, c + 4, 1.4, 'light_blue_wool'); [g.set(c + i, 24, c, 'lantern[hanging=true]') for i in (-1, 1)]
    # the fair around it
    for x, z, fr, m in ((9, 24, 'east', 'red_wool'), (10, 46, 'east', 'yellow_wool'), (59, 20, 'west', 'blue_wool')): tent(F(g, x, 4, z, fr), m)
    cart(F(g, 60, 4, 46, 'west'), ['pumpkin', 'melon', 'hay_block', 'barrel[facing=up]'], 'awning_blue'); cart(F(g, 14, 4, 12, 'south'), ['orange_wool', 'barrel[facing=up]', 'white_wool'], 'awning_red'); stall(F(g, 24, 4, 60, 'south'), 'awning_red', ['cake', 'pumpkin', None, 'cake']); stall(F(g, 44, 4, 60, 'south'), 'awning_blue', [None, 'decorated_pot', 'flower_pot', None])
    x, z = 55, 58; g.box(x, 4, z, x + 2, 4, z + 2, 'spruce_planks'); g.box(x + 1, 5, z, x + 1, 19, z, 'white_wool'); [g.set(x + 1, y, z, 'red_wool') for y in range(5, 20, 3)]; g.set(x + 1, 20, z, 'bell_brass'); g.set(x + 1, 5, z + 1, 'strongman')
    g.railing([(6, 5, 30), (6, 5, 40)]); g.box(18, 5, 60, 18, 8, 60, 'oak_frame[axis=y]'); g.box(52, 5, 62, 52, 8, 62, 'oak_frame[axis=y]'); g.line((18, 9, 60), (35, 8, 62), 'chain[axis=x]'); g.line((35, 8, 62), (52, 9, 62), 'chain[axis=x]'); [g.set(x, y - 1, z, 'lantern[hanging=true]') for x, y, z in np.argwhere(g.a == g.id('chain[axis=x]')) if z > 58 and x % 3 == 0]
    g.mark('npc:ringmaster', c + 4, 5, c + 21); g.mark('npc:strong_agnes', x - 1, 5, z + 2); g.mark('mob:post_pony:2', c - 5, 5, c); g.mark('mob:gate_goose:2', 20, 5, 55); g.mark('chest:circus', 12, 5, 24); g.mark('point:circus', c, 5, c + 24)
    g.mark('sign:TODAY: the smallest elephant in the world. It is a mouse. We are not sorry.', c - 4, 5, c + 21); g.mark('sign:HIT HERE. Ring the bell, win a prize. The bell has opinions.', x + 3, 5, z + 1)


@build('haunted_mill', (45, 56, 45), base=(22, 12, 22))
def haunted_mill(g):
    """It grinds at night. Nobody brings it anything."""
    c = 22; wood = mix(('dark_oak_planks', 4), ('spruce_planks', 2)); blob(g, c, 12, c, 16, mix(('coarse_dirt', 3), ('podzol', 3), ('grass_block', 2)), 6); g.cone(c, 9, c, 9, 6, DARKSTONE, r2=8); g.cone(c, 13, c, 8, 24, wood, r2=5, t=1.5)
    for y in (12, 20, 28): g.disc(c, y, c, 7 - (y - 12) * .12, 'dark_oak_planks')
    g.cone(c, 13, c, 6.4, 7, 'air', r2=5.6); g.cone(c, 21, c, 5.4, 7, 'air', r2=4.7); g.cone(c, 29, c, 4.4, 8, 'air', r2=4); g.ring(c, 28, c, 7.4, 'spruce_planks', t=2); g.ring(c, 29, c, 7.4, 'spruce_fence')
    g.spire(c, 37, c, 6, 9, 'slate_shingle'); g.box(c - 1, 13, c + 5, c + 1, 15, c + 9, 'air'); g.box(c - 1, 29, c + 4, c + 1, 30, c + 6, 'air')
    for t, l in ((22, 15), (112, 15), (202, 9), (292, 13)):           # four sails, one of them short
        ux, uy = math.cos(math.radians(t)), math.sin(math.radians(t)); g.line((c, 33, c + 7), (c + round(ux * l), 33 + round(uy * l), c + 7), 'dark_oak_log[axis=y]')
        for q in range(4, l): [g.set(c + round(ux * q - uy * k), 33 + round(uy * q + ux * k), c + 7, 'gray_wool' if (q + k) % 2 else 'cobweb') for k in (1, 2, 3) if (q * 7 + k * 3 + t) % 5]
    g.line((c, 33, c), (c, 33, c + 7), 'dark_oak_log[axis=z]'); g.box(c, 13, c, c, 32, c, 'dark_oak_log[axis=y]'); g.cyl(c, 21, c, 3, 1, 'smooth_stone'); g.cyl(c, 13, c, 2, 1, 'smooth_stone')
    g.box(c - 5, 13, c, c - 5, 20, c, 'ladder[facing=east]'); g.box(c - 6, 13, c, c - 6, 20, c, 'dark_oak_planks'); g.box(c, 21, c - 4, c, 28, c - 4, 'ladder[facing=south]'); g.box(c, 21, c - 5, c, 28, c - 5, 'dark_oak_planks')
    for x, z in ((c + 4, c - 2), (c + 3, c - 3), (c + 4, c + 2)): g.set(x, 13, z, 'hay_block'); g.set(x, 21, z - 1 if z < c else z, 'white_wool')
    g.box(c - 4, 36, c - 2, c + 4, 36, c - 2, 'dark_oak_log[axis=x]')
    for y in (18, 26, 35): g.set(c + 2, y, c - 2, 'soul_lantern[hanging=true]'); g.set(c + 2, y + 1, c - 2, 'dark_oak_planks')
    # below, where the flour goes
    room(g, c - 5, 4, c - 5, c + 5, 5, c + 3, floor='white_terracotta'); g.box(c + 4, 4, c - 3, c + 4, 12, c - 3, 'ladder[facing=west]'); g.box(c + 5, 4, c - 3, c + 5, 11, c - 3, DARKSTONE); hall(g, c - 1, 4, c + 5, c + 1, c + 7); room(g, c - 4, 4, c + 9, c + 4, 5, c + 14, floor='white_concrete'); g.box(c - 1, 4, c + 4, c + 1, 6, c + 8, 'air')
    for x, z in ((c - 4, c - 4), (c - 3, c - 4), (c - 4, c + 2), (c + 3, c + 13), (c - 3, c + 13)): g.box(x, 4, z, x, 4 + (x + z) % 2, z, 'white_wool')
    g.mark('mob:flour_ghost:2', c + 2, 13, c + 3); g.mark('mob:flour_ghost:2', c, 4, c + 1); g.mark('mob:flour_ghost:1', c + 2, 29, c + 1); g.mark('chest:mill', c - 3, 4, c + 11); g.mark('chest:beacon', c + 3, 21, c + 2); g.mark('point:mill', c, 13, c + 12)
    for x, z in ((4, 8), (40, 12), (38, 38)): g.tree(x, 13, z, 'dead', 9)
    g.mark('sign:The miller retired. The mill did not.', c + 3, 13, c + 11); g.mark('sign:Tuesdays: rye. Fridays: bones. (He was joking.) (We think.)', c + 3, 13, c - 1)


@build('dragon_bones', (83, 36, 41), base=(41, 6, 20))
def dragon_bones(g):
    """Forty paces of somebody."""
    bone = mix(('bone_block[axis=y]', 5), ('calcite', 1)); blob(g, 41, 6, 20, 18, TRODDEN, 11); line = lambda t: (6 + 66 * t, 9 + 9 * math.sin(math.pi * min(1, t * 1.15)) ** 1.2, 20 + 5 * math.sin(t * 5))
    for i in range(0, 61):
        t = i / 60; x, y, z = line(t); g.sphere(round(x), round(y), round(z), 1.2 if t < .3 else 1.8, bone); i % 3 == 0 and g.box(round(x), round(y) + 1, round(z), round(x), round(y) + (2 if t < .3 else 4), round(z), 'bone_block[axis=y]')
    for i in range(9):                                                # ribs to walk under
        x, y, z = line(.42 + i * .05); q = 8 - abs(i - 4) * .6
        for s in (-1, 1): p = None; [(p and g.line(p, n, bone, .7), p := n) for n in ((round(x), round(y + 1 - 0), round(z)), (round(x), round(y + .5), round(z + s * q * .75)), (round(x + 1), round(y - 4), round(z + s * q)), (round(x + 1), 7, round(z + s * q * .85)), (round(x), 5, round(z + s * q * .6)))]
    x, y, z = 73, 9, 17; g.sphere(x, y + 1, z, 5, bone, squash=.8); g.box(x + 2, y - 3, z - 3, x + 9, y + 1, z + 3, bone); g.box(x - 2, y - 2, z - 2, x + 6, y, z + 2, 'air'); g.box(x + 3, 6, z - 2, x + 9, 6, z + 2, bone); g.box(x + 7, y - 2, z - 1, x + 9, y - 1, z + 1, 'air'); g.box(x - 6, 7, z - 1, x - 2, 9, z + 1, 'air')
    for s in (-1, 1): g.sphere(x + 3, y + 2, z + s * 4, 1.6, 'air'); g.set(x + 3, y + 2, z + s * 3, 'soul_lantern'); g.line((x - 2, y + 4, z + s * 3), (x - 9, y + 9, z + s * 6), bone, .8); [g.set(x + q, 7, z + s * 3, 'bone_block[axis=y]') for q in (4, 6, 8)]
    for s in (-1, 1): p = line(.55); q = (46, 25, 20 + s * 13); g.line((round(p[0]), round(p[1]), round(p[2])), q, bone, .8); [g.line(q, (46 - a, 7 + b, 20 + s * (17 + a // 6)), bone) for a, b in ((2, 0), (11, 2), (20, 5))]
    tent(F(g, 24, 6, 32, 'north'), 'green_wool'); g.table(30, 7, 31, 3, 1, top=TABLE); g.set(33, 7, 30, 'campfire[lit=true]'); g.crates(20, 7, 31, 4)
    g.mark('npc:professor', 31, 7, 29); g.mark('chest:bones', 74, 7, 17); g.mark('mob:rutback:2', 40, 7, 6); g.mark('point:bones', 44, 7, 21)
    g.mark('sign:EXHIBIT 1. A very large chicken. (Provisional.)', 36, 7, 28); g.mark('sign:EXHIBIT 1. NOT a chicken. See teeth.', 40, 7, 28)


@build('hermit', (27, 66, 27), base=(13, 5, 13))
def hermit(g):
    """A man who wanted to be left alone, and picked the one rock you can see from everywhere."""
    c = 13; blob(g, c, 5, c, 10, TRODDEN, 7); g.where(0, 1, 0, 26, 40, 26, lambda X, Y, Z: np.hypot(X - c - 1.4 * np.sin(Y * .17), Z - c - 1.4 * np.cos(Y * .13)) < 4.4 + 2.6 * np.exp(-(Y - 1) / 6.) + 1.2 * np.exp((Y - 40) / 5.) + .9 * np.sin(Y * .8 + np.arctan2(Z - c, X - c) * 3), ROCK)
    g.disc(c, 41, c, 9, mix(('grass_block', 4), ('moss_block', 2))); g.cone(c, 37, c, 4, 4, ROCK, r2=8); house(F(g, c - 5, 41, c + 2, 'south'), 8, 7, 'widow', 1, 'spruce_planks', 'spruce_planks', 'reed_thatch', doors='spruce', seed=5)
    g.where(0, 41, 0, 26, 45, 26, lambda X, Y, Z: (np.cos(np.arctan2(Z - c, X - c) - math.radians(325)) > .7) & (np.hypot(X - c, Z - c) > 5.3) & (np.hypot(X - c, Z - c) < 10), 'air')
    way = {}
    for i in range(0, 36 * 4 + 1):                                    # half a stair, half a ladder
        y = 6 + i // 4; b = math.radians(i * 5); q = 6.2 + 1.8 * math.exp(-(y - 1) / 6) + .9 * math.exp((y - 40) / 5); [way.setdefault((round(c + 1.4 * math.sin(y * .17) + p * math.cos(b)), round(c + 1.4 * math.cos(y * .13) + p * math.sin(b))), []).append(y) for p in (q - .7, q)]
    for (x, z), ys in way.items(): [g.box(x, y + 1, z, x, y + 3, z, 'air') for y in ys]
    for (x, z), ys in way.items(): [g.set(x, y, z, 'spruce_planks') for y in ys if y - 1 not in ys]
    g.railing([(c - 8, 42, c + 3), (c - 8, 42, c - 3)]); g.set(c + 5, 42, c - 4, 'composter'); g.set(c + 5, 43, c - 4, 'poppy'); g.tree(c - 5, 42, c - 5, 'oak', 5); g.box(c + 8, 42, c + 2, c + 8, 45, c + 2, 'spruce_fence'); g.set(c + 9, 45, c + 2, 'spruce_fence'); g.box(c + 10, 8, c + 2, c + 10, 45, c + 2, 'chain[axis=y]'); g.set(c + 10, 7, c + 2, 'barrel[facing=up]')
    g.mark('npc:hermit', c + 1, 42, c - 1); g.mark('chest:hermit', c - 6, 42, c - 1); g.mark('point:hermit', c + 6, 6, c + 9); g.mark('sign:GO AWAY.', c + 5, 6, c + 9); g.mark('sign:No, really. Next visitors\' day: Thursday, 10 to 4, bring biscuits.', c + 8, 6, c + 6)


@build('bandit_fort', (79, 58, 79), base=(39, 12, 39))
def bandit_fort(g):
    """Eleven bandits, one chief, no plan."""
    c = 39; blob(g, c, 12, c, 35, TRODDEN, 13); logs = ('spruce_log[axis=y]', 'stripped_spruce_log[axis=y]', 'dark_oak_log[axis=y]')
    for t in range(0, 3600, 14):                                       # palisade
        a = math.radians(t / 10); q = 29 + 1.2 * math.sin(a * 5); x, z = round(c + q * math.cos(a)), round(c + q * math.sin(a))
        if abs(x - c) < 4 and z > c: continue
        h = 8 + (x * 7 + z * 13) % 3; g.box(x, 10, z, x, 12 + h, z, logs[(x * 3 + z) % 3]); g.set(x, 13 + h, z, 'spruce_fence')
    g.where(0, 17, 0, 78, 17, 78, lambda X, Y, Z: (abs(np.hypot(X - c, Z - c) - 26.2) < 1.5) & ~((abs(X - c) < 5) & (Z > c)), 'spruce_planks'); g.where(0, 13, 0, 78, 16, 78, lambda X, Y, Z: (abs(np.hypot(X - c, Z - c) - 25) < .5) & ((np.degrees(np.arctan2(Z - c, X - c)) // 3) % 5 == 0) & ~((abs(X - c) < 5) & (Z > c)), 'spruce_log[axis=y]')
    for t in (45, 135, 225, 315): x, z = c + round(27 * math.cos(math.radians(t))), c + round(27 * math.sin(math.radians(t))); [g.box(x + i, 13, z + j, x + i, 27, z + j, 'spruce_log[axis=y]') for i in (-2, 2) for j in (-2, 2)]; g.box(x - 3, 23, z - 3, x + 3, 23, z + 3, 'spruce_planks'); g.walls(x - 3, 24, z - 3, x + 3, 24, z + 3, 'spruce_fence'); g.hip(x - 3, 28, z - 3, x + 3, z + 3, 'reed_thatch'); g.box(x, 13, z, x, 23, z, 'ladder[facing=south]'); g.box(x, 13, z - 1, x, 23, z - 1, 'spruce_log[axis=y]'); g.set(x, 24, z - 1, 'lantern')
    for s in (-1, 1): g.box(c + s * 5 - 1, 12, c + 26, c + s * 5 + 1, 24, c + 30, DARKSTONE); g.battlement(c + s * 5 - 1, 25, c + 26, c + s * 5 + 1, c + 30, 'stone_bricks', 2); g.banner(c + s * 5, 23, c + 31, 'black', 'south', 7, 2, 'red'); g.set(c + s * 5, 16, c + 31, 'dark_oak_fence'); g.set(c + s * 5, 17, c + 31, 'lantern')
    g.box(c - 4, 21, c + 27, c + 4, 22, c + 29, 'spruce_planks'); g.box(c - 3, 18, c + 28, c + 3, 20, c + 28, 'iron_bars'); g.path([(c, 12, c + 38), (c, 12, c + 12)], 'dirt_path', 5); g.box(c - 3, 13, c + 26, c + 3, 17, c + 30, 'air')
    # the hall of the chief
    x0, x1, z0, z1 = c - 9, c + 9, c - 22, c - 4; g.box(x0, 10, z0, x1, 21, z1, DARKSTONE); g.box(x0 + 1, 13, z0 + 1, x1 - 1, 21, z1 - 1, 'air'); g.floor(x0 + 1, 12, z0 + 1, x1 - 1, z1 - 1, 'spruce_planks', border='dark_oak_planks'); g.gable(x0, 22, z0, x1, z1, 'dark_oak_planks', along='z', wall='spruce_planks')
    for z in range(z0 + 3, z1, 5): [g.box(x, 13, z, x, 21, z, 'spruce_log[axis=y]') for x in (x0 + 3, x1 - 3)]; g.box(x0 + 1, 21, z, x1 - 1, 21, z, 'spruce_log[axis=x]'); g.set(c, 20, z, 'chain[axis=y]'); g.set(c, 19, z, 'lantern[hanging=true]'); g.box(x0, 15, z + 2, x0, 17, z + 2, 'iron_bars'); g.box(x1, 15, z + 2, x1, 17, z + 2, 'iron_bars')
    g.box(c - 2, 13, z1, c + 2, 17, z1, 'air'); g.rug(c - 1, 13, z0 + 5, c + 1, z1 - 1, 'red'); g.box(c - 4, 13, z0 + 1, c + 4, 13, z0 + 3, 'dark_oak_planks'); g.box(c - 1, 14, z0 + 1, c + 1, 16, z0 + 1, 'dark_oak_planks'); g.set(c, 14, z0 + 2, 'dark_oak_stairs[facing=north]'); [g.set(c + i, 17, z0 + 1, 'gold_block') for i in (-1, 1)]; g.banner(c - 6, 20, z0 + 1, 'black', 'south', 6, 2, 'red'); g.banner(c + 5, 20, z0 + 1, 'black', 'south', 6, 2, 'red')
    for x in (x0 + 5, x1 - 5): g.box(x, 13, c - 14, x, 13, c - 9, 'spruce_slab[type=top]'); [g.set(x + (1 if x < c else -1), 13, z, f'spruce_stairs[facing={"east" if x < c else "west"}]') for z in (c - 13, c - 11)]; g.set(x, 14, c - 12, 'cake'); g.set(x, 14, c - 10, 'candle[candles=3,lit=true]')
    # yard: tents, a cage, a plan on a board, and below: the lock-up
    for x, z, fr, m in ((c - 18, c + 4, 'east', 'brown_wool'), (c - 16, c + 14, 'east', 'gray_wool'), (c + 18, c + 6, 'west', 'brown_wool')): tent(F(g, x, 12, z, fr), m)
    g.set(c - 8, 13, c + 8, 'campfire[lit=true]'); g.box(c - 11, 13, c + 7, c - 11, 13, c + 10, 'stripped_oak_log[axis=z]'); g.crates(c + 14, 13, c - 2, 6); g.barrels(c + 16, 13, c - 6, 5); g.box(c + 12, 13, c + 14, c + 16, 13, c + 14, 'hay_block'); g.box(c + 13, 14, c + 14, c + 14, 14, c + 14, 'hay_block')
    room(g, c + 10, 4, c - 2, c + 18, 5, c + 6); [g.box(x, 4, c + 2, x, 7, c + 2, 'iron_bars') for x in range(c + 10, c + 19) if x != c + 13]; g.box(c + 11, 4, c - 2, c + 11, 12, c - 2, 'ladder[facing=south]'); g.set(c + 17, 4, c + 5, 'hay_block'); hall(g, c + 4, 4, c, c + 8, c + 1); room(g, c - 5, 4, c - 4, c + 2, 5, c + 4, floor='smooth_stone'); g.box(c + 2, 4, c, c + 10, 6, c + 1, 'air')
    [g.set(x, 4, c - 3, m) for x, m in ((c - 4, 'gold_block'), (c - 3, 'barrel[facing=up]'), (c - 1, 'decorated_pot'))]
    g.mark('boss:bandit_chief', c, 13, c - 12); g.mark('rematch:bandit_chief', c - 4, 13, c + 1); g.mark('mob:bandit:3', c - 7, 13, c + 11); g.mark('mob:bandit:3', c + 8, 13, c + 10); g.mark('mob:bandit_archer:1', c + 20, 24, c + 18); g.mark('mob:bandit_archer:1', c - 18, 24, c + 20); g.mark('mob:bandit:2', c - 2, 4, c + 2)
    g.mark('chest:fort', c - 4, 4, c + 3); g.mark('chest:smuggler', c + 6, 13, c - 20); g.mark('npc:fort_prisoner', c + 15, 4, c + 4); g.mark('point:fort', c, 13, c + 35)
    g.mark('sign:THE PLAN. 1. Rob the road. 2. ... 3. Castle.', c - 5, 13, c + 9); g.mark('sign:Bandits only. Bandits\' mothers: visiting day Sunday.', c + 6, 13, c + 33); g.mark('sign:Prisoner. Do not feed. (He asks so nicely.)', c + 12, 4, c + 1)


@build('root_door', (57, 72, 57), base=(28, 32, 28))
def root_door(g):
    """A door in a tree. Behind it somebody has let rooms."""
    c = 28; blob(g, c, 32, c, 15, mix(('podzol', 3), ('grass_block', 3), ('rooted_dirt', 2)), 14); g.tree(c, 33, c, 'oak', 27); g.cone(c, 30, c, 7, 12, 'oak_log[axis=y]', r2=4); g.cyl(c, 42, c, 3.4, 10, 'oak_log[axis=y]')
    for t in range(0, 360, 40): a = math.radians(t + 12); g.line((c + round(4 * math.cos(a)), 36, c + round(4 * math.sin(a))), (c + round(11 * math.cos(a)), 32, c + round(11 * math.sin(a))), 'oak_log[axis=y]', 1)
    for t in (30, 150, 260): a = math.radians(t); x, z = c + round(9 * math.cos(a)), c + round(9 * math.sin(a)); g.set(x, 50, z, 'lantern[hanging=true]'); g.set(x, 51, z, 'oak_leaves[persistent=true]')
    g.cyl(c, 33, c, 3.4, 5, 'air'); g.box(c - 1, 33, c + 2, c + 1, 36, c + 9, 'air'); g.box(c - 1, 32, c + 5, c + 1, 32, c + 9, 'spruce_planks'); g.box(c - 2, 33, c + 6, c - 2, 36, c + 6, 'stripped_oak_log[axis=y]'); g.box(c + 2, 33, c + 6, c + 2, 36, c + 6, 'stripped_oak_log[axis=y]'); g.box(c - 2, 37, c + 6, c + 2, 37, c + 6, 'stripped_oak_log[axis=x]'); g.set(c - 1, 36, c + 6, 'lantern[hanging=true]')
    g.cyl(c, 18, c, 5, 15, SOIL); g.spiral(c, 20, c, 3.4, 12, 'spruce_planks', pole='oak_log[axis=y]'); g.disc(c, 19, c, 4, 'spruce_planks'); g.cyl(c, 20, c, 4, 3, 'air'); g.spiral(c, 20, c, 3.4, 12, 'spruce_planks', pole='oak_log[axis=y]')
    # five rooms around the stair
    root = mix(('rooted_dirt', 3), ('dirt', 2), ('mossy_cobblestone', 2), ('oak_log[axis=y]', 1))
    room(g, c - 5, 20, c + 6, c + 5, 5, c + 13, wall=root, floor='spruce_planks'); room(g, c - 15, 20, c - 4, c - 7, 5, c + 4, wall=root, floor='spruce_planks'); room(g, c + 7, 20, c - 4, c + 15, 5, c + 4, wall=root, floor='stone_bricks'); room(g, c - 9, 18, c - 22, c + 9, 8, c - 8, wall=root, floor='stone_bricks'); room(g, c + 12, 18, c - 18, c + 19, 5, c - 11, wall=root, floor='smooth_stone')
    for x0, z0, x1, z1 in ((c - 1, c + 3, c + 1, c + 6), (c - 7, c - 1, c - 3, c + 1), (c + 3, c - 1, c + 7, c + 1)): g.box(x0, 19, z0, x1, 19, z1, 'spruce_planks'); g.box(x0, 20, z0, x1, 22, z1, 'air')
    g.box(c - 1, 18, c - 8, c + 1, 22, c - 3, 'air'); [g.box(c - 1, 19 - k, c - 5 - k, c + 1, 19 - k, c - 5 - k, 'spruce_stairs[facing=south]') for k in (0, 1)]; g.box(c - 1, 19, c - 4, c + 1, 19, c - 3, 'spruce_planks'); g.box(c - 1, 17, c - 8, c + 1, 17, c - 7, 'stone_bricks'); g.box(c + 9, 18, c - 15, c + 12, 20, c - 14, 'air'); g.box(c + 9, 17, c - 15, c + 12, 17, c - 14, 'stone_bricks')
    g.disc(c, 19, c, 4, 'spruce_planks')
    furnish(F(g, c - 5, 19, c + 13, 'south'), 0, 10, 0, 7, 0, 'bed chest shelf bed barrel candles bed poppy'.split(), {(4, 7), (5, 7), (6, 7)}, False, lamp=0); furnish(F(g, c - 15, 19, c + 4, 'south'), 0, 8, 0, 8, 0, 'shelf shelf lectern shelf books shelf chair'.split(), {(8, 3), (8, 4), (8, 5)}, True, lamp=0); furnish(F(g, c + 7, 19, c + 4, 'south'), 0, 8, 0, 8, 0, 'barrels furnace smoker barrels bench cake wash'.split(), {(0, 3), (0, 4), (0, 5)}, True, lamp=0)
    [g.box(x, 18, z, x, 25, z, 'oak_log[axis=y]') for x in (c - 6, c + 6) for z in (c - 19, c - 11)]; g.rug(c - 2, 18, c - 18, c + 2, c - 11, 'green', 'yellow'); g.box(c - 3, 18, c - 22, c + 3, 18, c - 22, 'bookshelf'); g.set(c - 7, 18, c - 21, 'bell_brass')
    g.mark('boss:the_landlord', c, 18, c - 16); g.mark('rematch:the_landlord', c - 6, 18, c - 9); g.mark('mob:candlesnipe:2', c + 11, 20, c); g.mark('mob:ditcher:1', c - 11, 20, c + 2); g.mark('mob:worldkeepers:smudge:2', c, 20, c + 10); g.mark('chest:roots', c + 17, 18, c - 16); g.mark('chest:ruin', c + 14, 20, c - 3); g.mark('point:root_door', c, 33, c + 12)
    g.mark('sign:ROOMS TO LET. No pets. No daylight. No complaints.', c + 3, 33, c + 9); g.mark('sign:House rules. 1. Rent is due. 2. It was due yesterday. 3. See 1.', c - 2, 20, c + 8); g.mark('sign:Guest book: "Damp." "Damp." "Lovely, but damp." "The landlord has no head for heights and no head."', c - 9, 20, c - 3)


@build('old_cellar', (39, 38, 39), base=(19, 18, 19))
def old_cellar(g):
    """A farm that burnt down, and the cellar that did not notice."""
    c = 19; burnt = mix(('blackstone', 2), ('cobblestone', 4), ('mossy_cobblestone', 3), ('coal_block', 1)); blob(g, c, 18, c, 14, mix(('coarse_dirt', 3), ('gravel', 1), ('podzol', 2), ('grass_block', 3)), 15); rnd = random.Random(4)
    g.floor(c - 7, 18, c - 5, c + 7, c + 5, burnt)
    for x in range(c - 7, c + 8):
        for z in range(c - 5, c + 6):
            if x in (c - 7, c + 7) or z in (c - 5, c + 5): h = max(0, round(3.5 + 3 * math.sin(x * .6 + z * .4) + rnd.uniform(-1, 1))); h and g.box(x, 19, z, x, 18 + h, z, burnt)
    g.box(c - 1, 19, c + 5, c + 1, 24, c + 5, 'air'); g.box(c + 6, 19, c - 1, c + 7, 28, c + 1, burnt); g.set(c + 6, 19, c, 'campfire[lit=false]'); [g.line((x, 19, c - 4), (x + 2, 24, c + 3), 'dark_oak_log[axis=y]') for x in (c - 5, c)]
    g.box(c - 4, 5, c - 3, c - 4, 18, c - 3, 'ladder[facing=south]'); g.box(c - 4, 5, c - 4, c - 4, 17, c - 4, DARKSTONE)
    room(g, c - 7, 5, c - 3, c + 1, 5, c + 4); g.box(c - 4, 5, c - 3, c - 4, 10, c - 3, 'ladder[facing=south]'); hall(g, c + 3, 5, c, c + 5, c + 1); room(g, c + 7, 5, c - 4, c + 14, 5, c + 4, floor='spruce_planks'); g.box(c + 1, 5, c, c + 7, 7, c + 1, 'air'); hall(g, c - 5, 5, c + 6, c - 4, c + 8); room(g, c - 9, 5, c + 10, c, 5, c + 16, floor='gravel'); g.box(c - 5, 5, c + 4, c - 4, 7, c + 10, 'air')
    for x in range(c - 7, c - 5): g.box(x, 5, c + 4, x, 6, c + 4, 'barrel[facing=north]')
    [g.box(x, 5, c - 4, x, 7, c - 4, 'barrel[facing=south]') for x in range(c + 9, c + 14, 2)]; g.set(c + 13, 5, c + 3, 'brewing_stand'); g.crates(c - 7, 5, c + 15, 5); g.set(c - 1, 5, c + 11, 'jukebox')
    g.mark('mob:worldkeepers:scribble:3', c - 2, 5, c + 2); g.mark('mob:ditcher:1', c - 6, 5, c + 13); g.mark('mob:candlesnipe:1', c + 11, 5, c); g.mark('chest:cellar', c - 2, 5, c + 15); g.mark('chest:pantry', c + 9, 5, c + 3); g.mark('point:cellar', c, 19, c + 9)
    g.mark('sign:We only went out for candles.', c + 3, 19, c + 8); g.mark('sign:Best before: the fire.', c + 8, 5, c - 2); g.tree(5, 19, 30, 'dead', 8); g.tree(34, 19, 8, 'oak', 6)


@build('aqueduct_ruin', (27, 44, 91), base=(13, 6, 45))
def aqueduct_ruin(g):
    """Where the water used to come from."""
    c = 13; top = 31; stone = mix(('stone_bricks', 5), ('mossy_stone_bricks', 4), ('road_cobble', 4), ('cracked_stone_bricks', 1)); rnd = random.Random(8); edge = [rnd.uniform(-2.5, 2.5) for _ in range(91)]
    def body(X, Y, Z):
        u = (Z + 5) % 13 - 6.; low = top - 14; hole = (Y > low + 1) & (np.hypot(u, np.maximum(0, Y - (top - 7))) <= 4) | (Y < low - 1) & (np.hypot(u, np.maximum(0, Y - (low - 7))) <= 4); gone = np.array([[[max(0, abs(z - 45) - 30) * 1.7 + edge[z] * 2 - (6 if 20 < z < 27 else 0) for z in range(91)]]]); mid = (Z > 51) & (Z < 59); return ~hole & (Y < top + 1 - np.clip(gone, 0, 40)) & ~(mid & (Y > 14 + abs(Z - 55) * 2)) & ((abs(X - c) < 1.6) | (Y > top - 4) | (abs(Y - low) < 2) | (Y < 9))
    g.where(c - 2, 2, 0, c + 2, top, 90, body, stone)
    for z in range(20, 52): g.get(c, top, z) and (g.set(c, top, z, 'water' if 24 < z < 48 else 'air'), [g.set(c + s, top + 1, z, 'road_cobble_wall') for s in (-2, 2) if (z * 7) % 5])
    for z in range(26): y = 6 + z; g.box(c + 3, y, 22 + z, c + 5, y, 22 + z, 'cobblestone_stairs[facing=south]'); g.box(c + 3, 4, 22 + z, c + 5, y - 1, 22 + z, stone)
    g.box(c + 1, top + 1, 48, c + 5, top + 3, 51, 'air'); g.box(c + 2, top, 48, c + 5, top, 51, 'stone_bricks')
    for z in (54, 57, 60): g.rocks(c + 4 - z % 3 * 4, 7, z, 2, stone)
    for z in range(20, 50, 3): g.get(c + 2, top - 5 - z % 4, z) not in (None, 'air') and g.set(c + 3, top - 5 - z % 4, z, 'vine[west=true]')
    g.box(c - 1, top, 40, c + 1, top, 47, 'stone_bricks'); g.mark('chest:beacon', c + 1, top + 1, 41); g.mark('mob:tattler:2', c, top + 1, 44); g.mark('mob:runaway:1', c - 7, 7, 40); g.mark('point:ruin_top', c, top + 1, 50); g.mark('sign:This way to Firstmark: water only.', c + 7, 7, 20)


@build('giant_boot', (33, 34, 41), base=(16, 4, 20))
def giant_boot(g):
    """There is a mother in it, and too many children, and she knows exactly how many."""
    c = 16; leather = mix(('brown_terracotta', 5), ('brown_wool', 3), ('spruce_planks', 1)); blob(g, c, 4, 20, 15, TRODDEN, 16)
    shape = lambda X, Y, Z, t=0: ((np.hypot((X - c) / 1.0, (Z - 13)) <= 7 - t) & (Y >= 5)) | ((np.hypot(np.hypot((X - c) / 1.05, (Z - 26) / 1.35), (Y - 5) * 1.0) <= 8 - t) & (Y >= 5)) | ((abs(X - c) <= 7 - t) & (Z >= 13) & (Z <= 25) & (Y >= 5) & (Y <= 13 - t))
    g.where(0, 4, 0, 32, 4, 40, lambda X, Y, Z: shape(X, 5, Z), 'dark_oak_planks'); g.where(0, 5, 0, 32, 23, 40, lambda X, Y, Z: shape(X, Y, Z), leather); g.where(0, 5, 0, 32, 23, 40, lambda X, Y, Z: shape(X, Y, Z, 1.4), 'air'); g.where(0, 5, 0, 32, 5, 40, lambda X, Y, Z: shape(X, Y, Z, 1.4), 'spruce_planks')
    g.ring(c, 23, 13, 7.6, 'orange_terracotta', t=2); g.roof(c - 9, 24, 4, c + 9, 22, lambda X, Z: np.where((d := np.hypot(X - c, Z - 13)) <= 8.6, 8 * np.maximum(0, 1 - d / 9.5) ** 1.1, -1), 'reed_thatch'); g.chimney(c + 4, 24, 11, 9)
    for k, y in enumerate(range(12, 23, 2)): g.line((c - 3, y, 19 if y > 13 else 21), (c + 3, y + 1, 19 if y > 13 else 21), 'white_wool')
    g.disc(c, 14, 13, 5.6, 'spruce_planks'); g.box(c - 1, 6, 33, c + 1, 8, 38, 'air'); g.arch(c, 6, 36, 3, 4, 'oak_frame', 'south', 2); g.box(c - 1, 5, 34, c + 1, 5, 38, 'spruce_planks'); g.box(c + 3, 6, 9, c + 3, 14, 9, 'ladder[facing=south]'); g.box(c + 3, 6, 8, c + 3, 13, 8, 'spruce_planks')
    for x, y, z in ((c - 7, 9, 17), (c + 7, 9, 17), (c - 7, 17, 13), (c + 7, 17, 13), (c, 17, 6)): g.box(x, y, z, x, y + 1, z, 'leaded_glass'); g.set(x, y + 2, z, 'leaded_glass')
    for x, z in ((c - 4, 11), (c - 2, 11), (c, 10), (c + 2, 13), (c - 4, 14)): g.bed(x, 15, z, 'south', ('red', 'yellow', 'blue', 'green', 'white')[(x + z) % 5])
    g.table(c - 2, 6, 18, 3, 1, top=TABLE); g.stove(c + 4, 6, 18, 'west'); g.set(c, 12, 18, 'lantern[hanging=true]'); g.set(c, 13, 18, 'spruce_planks'); g.set(c, 21, 13, 'lantern[hanging=true]'); g.box(c, 22, 13, c, 23, 13, 'chain[axis=y]')
    g.line((c + 9, 8, 24), (c + 13, 8, 34), 'white_wool'); [g.box(x, 5, z, x, 9, z, 'spruce_fence') for x, z in ((c + 9, 23), (c + 14, 35))]; garden(g, 3, 4, 24, 6, 7, 'veg', 3)
    g.mark('npc:mother_hob', c, 5 + 1, 24); g.mark('npc:hob_child', c - 3, 5, 38); g.mark('chest:hamlet', c + 3, 15, 15); g.mark('mob:gate_goose:2', c - 9, 5, 34); g.mark('point:boot', c, 5, 39); g.mark('sign:Size 412. Left. We are looking for the other one. We are also slightly afraid of it.', c + 4, 5, 38)


@build('wishing_well', (17, 16, 17), base=(8, 5, 8))
def wishing_well(g):
    """One coin, one wish. No refunds, no elephants."""
    c = 8; blob(g, c, 5, c, 6, mix(('grass_block', 3), ('moss_block', 3), ('road_cobble', 1)), 17); g.tube(c, 1, c, 3, 6, DARKSTONE, inside='water'); g.disc(c, 1, c, 2, 'gold_block'); g.box(c - 1, 5, c - 1, c + 1, 6, c + 1, 'air'); g.disc(c, 4, c, 1.5, 'water')
    for x, z in ((-3, 0), (3, 0)): g.box(c + x, 4, c + z, c + x, 10, c + z, 'oak_frame[axis=y]')
    g.gable(c - 3, 11, c - 2, c + 3, c + 2, 'slate_shingle', along='x', wall='oak_planks'); g.box(c - 3, 10, c, c + 3, 10, c, 'oak_frame[axis=x]'); g.box(c, 8, c, c, 9, c, 'chain[axis=y]'); g.set(c, 7, c, 'lantern[hanging=true]'); g.set(c, 6, c + 3, 'wish_bowl')
    for i, (x, z) in enumerate(((2, 5), (13, 4), (12, 13), (4, 13), (1, 9))): g.set(x, 6, z, FLOWERS[i])
    g.mark('sign:ONE COIN, ONE WISH. No refunds. No elephants.', c + 4, 6, c + 4); g.mark('point:wishing_well', c, 6, c + 5)


@build('scarecrows', (35, 14, 35), base=(17, 4, 17))
def scarecrows(g):
    """They hold a parliament. One of them is not made of straw."""
    c = 17; blob(g, c, 4, c, 14, 'farmland[moisture=7]', 18)
    for x in range(35):
        for z in range(35):
            if g.get(x, 4, z) == 'farmland[moisture=7]': g.set(x, 4, z, 'dirt_path') if math.hypot(x - c, z - c) < 5.5 or abs(x - c) < 2 and z > c else g.set(x, 5, z, 'barley')
    for i, t in enumerate(range(0, 360, 45)):
        x, z = c + round(4.6 * math.cos(math.radians(t + 22))), c + round(4.6 * math.sin(math.radians(t + 22))); face = ('west', 'north', 'north', 'east', 'east', 'south', 'south', 'west')[i]
        if i == 3: g.mark('mob:scarecrow:1', x, 5, z); continue
        g.set(x, 5, z, 'oak_fence'); g.set(x, 6, z, 'hay_block'); g.set(x, 7, z, 'carved_pumpkin[facing=%s]' % face); g.set(x, 8, z, ('black_carpet', 'red_carpet', 'brown_carpet')[i % 3])
        for s in (-1, 1): g.set(x + (s if face in ('north', 'south') else 0), 6, z + (0 if face in ('north', 'south') else s), 'oak_fence')
    g.set(c, 5, c, 'lectern[facing=south]'); g.mark('mob:scarecrow:2', c + 9, 5, c - 8); g.mark('mob:white_blackbird:2', c - 8, 5, c + 2); g.mark('chest:hamlet', c, 5, c - 2); g.mark('point:parliament', c, 5, c + 12)
    g.mark('sign:MOTION 1: birds. Against: all. MOTION 2: legs. Carried. MOTION 3: who said motion?', c + 1, 5, c + 1)


def lit(name):
    """The lamps of a smaller building come after the building itself."""
    draw, size, base, *rest = cur.draw[f'firstmark:{name}']
    def both(g): draw(g); lights(g, name, base)
    cur.draw[f'firstmark:{name}'] = (both, size, base, *rest)


for name in LIGHTS:
    if name != 'city': lit(name)
