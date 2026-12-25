"""The Royal Palace: the town at its gate, the giant throne, the garden, the theatre, the coach house, and what stands in the land. The three courts are in empty_throne_rooms.py."""
from wk import *
from rooms import *
import math
import numpy as np

GREEN, GILT, WINE, PAPER, BRASS = '#2f5a46', '#b79a5b', '#6b2a3a', '#efe9dc', '#c79a4a'
HANNE = person('#c9b0a8', '#c9d6de', '#7a5a50', '#4a3a38', style='coat', hair_style='bun', age='old', extra=[P('shawl', (0, 24, 0), [B((-7, -7, -4), (14, 9, 8), '#8a4a3a', 'cloth'), B((-7.4, -1, -4.4), (15, 3, 9), '#dfeaf0', 'fur')], parent='body', role='body')])
EDMUND = person('#d8b095', '#5a5048', '#5d6f7a', '#3a444c', style='coat', hair_style='short', extra=[P('plumb', (0, 22, -4), [B((-.5, -11, -.5), (1, 11, 1), PAPER, 'plain'), B((-1.5, -15, -1.5), (3, 4, 3), GILT, 'metal')], parent='body', role='sway'), P('level', (-7, 20, 0), [B((-2, -1, -7), (3, 3, 14), '#c79a4a', 'metal')], parent='body', role='body')])
RUTH = person('#e2c4b0', '#b9b4c0', '#2a3a5f', '#1f2a44', style='dress', hair_style='bun', age='old', extra=[P('crown', (0, 32, 0), [B((-3, 0, -3), (6, 1.5, 6), GILT, 'metal')], parent='head', role='body'), P('keys', (6, 13, -2), [B((-1, -5, -1), (3, 5, 1), BRASS, 'metal')], parent='body', role='sway')])
WALTER = person('#d2ab8e', '#8a8478', '#4a5248', '#2f3530', style='coat', hair_style='beard', extra=[P('book', (-6, 17, -6), [B((-5, -1, -4), (10, 2, 8), '#6b4a30', 'wood'), B((-4.5, 1, -3.5), (9, .6, 7), PAPER, 'letters')], parent='body', role='body')])
ABEL = person('#cbb3a0', '#a8a49a', '#6f7178', '#55585f', style='uniform', hat='#4a4d55', extra=[P('ring', (6, 13, -2), [B((-2, -5, -1), (5, 5, 1), GILT, 'metal'), B((-1, -9, -1), (1, 5, 1), BRASS, 'metal'), B((1, -8, -1), (1, 4, 1), BRASS, 'metal')], parent='body', role='sway')])
DINAH = person('#b98a6a', '#8a3a24', '#c79a4a', '#5a4632', style='apron', hair_style='long', extra=[P('rope', (0, 20, 0), [B((-7, -8, -3.6), (14, 3, 7.4), '#d8c8a0', 'cloth')], parent='body', role='body'), P('plaster', (0, 26, -4.5), [B((1, 1, -.4), (3, 1, .6), '#f2e6d0', 'cloth')], parent='head', role='body')])

BRICK = mix(('ledger_brick', 8), ('smooth_sandstone', 1), ('calcite', 1))
OLD = mix(('ledger_brick', 5), ('cold_hearthstone', 2), ('smooth_sandstone', 1), ('andesite', 1))
STONE = mix(('cold_hearthstone', 6), ('andesite', 1), ('smooth_stone', 1))
CRACKED = mix(('cold_hearthstone', 5), ('cracked_stone_bricks', 3), ('andesite', 2), ('cobblestone', 1))
SHEETS = mix(('ward_wall', 6), ('blue_terracotta', 1), ('gray_terracotta', 1))
PATH = mix(('ledger_brick', 4), ('smooth_sandstone', 2), ('packed_mud', 1))
CANDLES = 'candle[candles=3,lit=true]'
MEANT = [('court_roads_porters_lodge', None, 'door', 'painted doors that lead nowhere, that is the joke of this court'),
         ('court_roads_door_hall', None, 'door', 'painted doors that lead nowhere, that is the joke of this court'),
         ('court_roads_cloak_room', None, 'door', 'painted doors that lead nowhere, that is the joke of this court'),
         ('court_roads_round_door', None, 'door', 'painted doors that lead nowhere, that is the joke of this court'),
         ('court_roads_back_stairs', None, 'door', 'painted doors that lead nowhere, that is the joke of this court'),
         ('court_roads_hall_of_chairs', None, 'door', 'painted doors that lead nowhere, that is the joke of this court'),
         ('*', (0, 38, 0, 0, 38, 0), 'hangs:chain', 'the big lamps hang from the seat of the throne'),
         ('*', (1, 15, 0, 1, 15, 0), 'loose:hall_light', 'the light inside the glass of a big lamp')]
N, S_, E_, W_ = 'north', 'south', 'east', 'west'
toward = lambda dx, dz: ('east' if dx > 0 else 'west') if abs(dx) > abs(dz) else ('south' if dz > 0 else 'north')
face = lambda id, f: f'{id}[facing={f}]'


def sconce(g, x, y, z, f):
    """A lamp on a gilt bracket. (x, z) is the first cell in front of the wall."""
    g.set(x, y, z, 'gilt_moulding_slab[type=top]'); g.set(x, y + 1, z, 'lantern')


def candelabra(g, x, y, z, h=3):
    g.box(x, y, z, x, y + h - 1, z, 'gilt_moulding_wall'); g.set(x, y + h, z, 'hall_light')
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): g.soft(x + a, y + h - 1, z + b, 'gilt_moulding_wall'); g.soft(x + a, y + h, z + b, CANDLES)


def cabinet(g, x, y, z, f, h=3, w=3):
    """Card cabinets: drawers all the way up."""
    a, b = (1, 0) if f in (N, S_) else (0, 1)
    for i in range(w):
        for j in range(h): g.set(x + a * i, y + j, z + b * i, mix((face('barrel', f), 4), ('chiseled_bookshelf[facing=%s,slot_1_occupied=true,slot_4_occupied=true]' % f, 1)))


# --- small things for the park ----------------------------------------------------------------------------------------
@prefab('hedge_ball', (5, 6, 5))
def hedge_ball(g): g.sphere(2, 3, 2, 2.2, 'azalea_leaves[persistent=true]'); g.set(2, 1, 2, 'oak_log'); g.set(2, 5, 2, 'regions_unexplored:blue_magnolia_leaves[persistent=true]')
@prefab('park_bench', (5, 3, 3))
def park_bench(g): [g.set(x, 1, 1, 'waxed_parquet_stairs[facing=south]') for x in (1, 2, 3)]; g.set(0, 1, 1, 'gilt_moulding_wall'); g.set(4, 1, 1, 'gilt_moulding_wall')
@prefab('park_lamp', (3, 7, 3))
def park_lamp(g): g.set(1, 1, 1, 'gilt_moulding'); g.box(1, 2, 1, 1, 4, 1, 'gilt_moulding_wall'); g.set(1, 5, 1, 'hall_light'); g.set(1, 6, 1, 'gilt_moulding_slab[type=bottom]')
@prefab('visitor_statue', (3, 8, 3))
def visitor_statue(g): g.box(0, 1, 0, 2, 1, 2, 'ledger_brick'); g.box(1, 2, 1, 1, 3, 1, 'cold_hearthstone'); g.set(1, 4, 1, 'cold_hearthstone_wall'); g.set(0, 4, 1, 'cold_hearthstone_slab[type=top]'); g.set(2, 4, 1, 'cold_hearthstone_slab[type=top]'); g.set(1, 5, 1, 'skeleton_skull[rotation=8]'); g.set(1, 2, 0, 'petition_heap')
@prefab('cold_hearthside', (7, 9, 5))
def cold_hearthside(g): g.box(1, 1, 3, 5, 4, 3, STONE); g.box(2, 5, 3, 4, 8, 3, STONE); g.set(3, 1, 2, face('cold_fire', N)); g.box(1, 0, 1, 5, 0, 2, 'cold_hearthstone'); g.set(1, 1, 1, face('visitor_chair', E_)); g.set(5, 1, 2, 'snow[layers=3]'); g.set(4, 1, 0, 'snow[layers=1]')
@prefab('sunk_slab', (9, 6, 9))
def sunk_slab(g):
    for x in range(9):
        for z in range(9):
            if (x - 4) ** 2 + (z - 4) ** 2 < 17: h = round((x - 4) * .35); g.box(x, 0, z, x, 1 + h if 1 + h > 0 else 0, z, CRACKED)
@prefab('broken_column', (3, 9, 3))
def broken_column(g): g.box(0, 1, 0, 2, 1, 2, 'ledger_brick'); g.box(1, 2, 1, 1, 2 + int(g.rng.integers(2, 6)), 1, 'quartz_pillar'); g.set(2, 2, 0, 'ledger_brick_slab[type=bottom]')
@prefab('bare_tree', (9, 13, 9))
def bare_tree(g): g.tree(4, 1, 4, 'dead', 8)
@prefab('chimney_alone', (7, 22, 7))
def chimney_alone(g):
    g.box(1, 0, 1, 5, 3, 5, OLD); g.box(2, 4, 2, 4, 17, 4, OLD); g.box(1, 18, 1, 5, 18, 5, 'gilt_moulding'); g.box(2, 19, 2, 4, 20, 4, 'cold_hearthstone_wall'); g.arch(3, 1, 5, 3, 3, None, S_, 2); g.set(3, 1, 4, face('cold_fire', S_))
@prefab('bed_on_the_lawn', (5, 5, 6))
def bed_on_the_lawn(g): g.set(2, 1, 1, face('ward_bed', N) if g.rng.random() < .5 else face('ward_bed_empty', N)); g.set(3, 1, 3, 'barrel[facing=up]'); g.set(3, 2, 3, CANDLES); g.set(1, 1, 3, 'evening_poppy')
@prefab('night_willow', (13, 13, 13))
def night_willow(g): g.tree(6, 1, 6, 'willow', 8, leaves='regions_unexplored:sky_wisteria'); g.set(6, 1, 5, 'evening_poppy')
@prefab('candle_ring', (5, 3, 5))
def candle_ring(g): [g.set(2 + a, 1, 2 + b, CANDLES) for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2), (1, 1), (-1, -1))]; g.set(2, 1, 2, 'petition_heap')
@prefab('signpost', (5, 8, 5))
def signpost(g):
    g.box(2, 1, 2, 2, 6, 2, 'waxed_parquet_wall')
    for y, (a, b), w in ((6, (1, 0), 'oak'), (5, (-1, 0), 'spruce'), (5, (0, 1), 'birch'), (4, (0, -1), 'oak'), (3, (1, 0), 'birch')): g.set(2 + a, y, 2 + b, f'{w}_trapdoor[facing={toward(a, b)},open=true,half=bottom]')
    g.set(2, 7, 2, 'lantern')
@prefab('door_alone', (5, 6, 3))
def door_alone(g): g.box(1, 0, 0, 3, 0, 2, 'ledger_brick'); g.arch(2, 1, 1, 1, 2, 'gilt_moulding'); g.door(2, 1, 1, ('dark_oak', 'spruce', 'birch')[int(g.rng.integers(3))])
@prefab('bridge_nowhere', (7, 10, 23))
def bridge_nowhere(g): g.bridge((3, 1, 21), (3, 6, 4), 'ledger_brick', 3, 'gilt_moulding_wall', sag=-1); g.box(2, 0, 8, 4, 3, 9, OLD); g.box(2, 0, 4, 4, 5, 5, OLD); g.set(3, 8, 4, 'lantern')
@prefab('milestone', (3, 4, 3))
def milestone(g): g.set(1, 1, 1, 'cold_hearthstone'); g.set(1, 2, 1, 'cold_hearthstone_slab[type=bottom]'); g.set(0, 1, 1, 'fern')
@prefab('chalk_tree', (9, 12, 9))
def chalk_tree(g):
    g.box(4, 1, 4, 4, 5, 4, 'chalk_line'); g.ring(4, 7, 4, 3, 'chalk_line'); g.ring(4, 7, 4, 3, 'chalk_line', axis='x'); g.ring(4, 7, 4, 3, 'chalk_line', axis='z')
@prefab('chalk_house', (11, 10, 9))
def chalk_house(g):
    for x in (1, 9):
        for z in (1, 7): g.box(x, 1, z, x, 4, z, 'chalk_line')
    for x in (1, 9): g.line((x, 5, 1), (x, 8, 4), 'chalk_line'); g.line((x, 5, 7), (x, 8, 4), 'chalk_line')
    g.box(1, 8, 4, 9, 8, 4, 'chalk_line'); g.box(1, 5, 1, 9, 5, 1, 'chalk_line'); g.box(1, 5, 7, 9, 5, 7, 'chalk_line'); g.box(5, 1, 7, 5, 3, 7, 'chalk_line'); g.box(7, 1, 7, 7, 3, 7, 'chalk_line')
@prefab('paper_fold', (9, 6, 7))
def paper_fold(g):
    for x in range(9):
        for z in range(7):
            h = 4 - abs(x - 4)
            if h > 0: g.set(x, h, z, f'margin_paper_stairs[facing={"east" if x < 4 else "west"}]' if x != 4 else 'margin_paper')
@prefab('green_strip', (11, 3, 7))
def green_strip(g): [g.set(x, 0, z, 'green_paint') for x in range(11) for z in range(7) if g.noise(x, z, 4) > -.45]; g.set(5, 1, 3, 'cauldron'); g.set(7, 1, 2, 'queue_daisy')


# --- how everything big here is made ----------------------------------------------------------------------------------
FIX = {}


def fixed(id, size, corner, ground=2):
    """A building that always stands at the same place seen from the arrival. corner: where its cell (0, 0) lies, x east and z south of the stone."""
    FIX[id] = (corner, size, ground)
    return build(id, size=size, base=(size[0] // 2, ground, size[2] // 2))


def stand(id, name, rise=None, site_id=None, **k):
    (x, z), size, ground = FIX[id]; site(id, name, 0, at=(x + size[0] // 2, z + size[2] // 2), id=site_id or id, **({'rise': rise} if rise is not None else {}), **k)


STATE = mix(('state_timber', 9), ('stripped_oak_wood', 1))
CREAM = mix(('ledger_brick', 8), ('smooth_sandstone', 1), ('calcite', 1))


def skin(g, x0, y0, z0, x1, y1, z1, trim='gilt_moulding', lit=.62, bay=9, storey=9, glow='lit_window', dark='dark_window', faces='nsew', seed=1, band=None, tall=False, pier='ledger_brick'):
    """Turns the sides of a solid block into a palace front: pillars, storeys, cornices and hundreds of windows, some of them lit."""
    band = band or trim; mid = bay // 2; w = max(1, bay // 2 - 3) if bay > 7 else 0 if bay < 7 else 1; top = storey - 3
    for n, f in enumerate(faces):
        long, wall, out = ((x0, x1), {'n': z0, 's': z1}.get(f), {'n': -1, 's': 1}.get(f)) if f in 'ns' else ((z0, z1), {'w': x0, 'e': x1}[f], {'w': -1, 'e': 1}[f])
        U, Y = (a.ravel() for a in np.meshgrid(np.arange(long[0], long[1] + 1), np.arange(y0, y1 + 1), indexing='ij')); L = long[1] - long[0] + 1; many = max(1, L // bay); pad = (L - many * bay) // 2
        u = U - long[0] - pad; b, k = u // bay, u % bay; s, h = (Y - y0) // storey, (Y - y0) % storey; inside = (u >= 0) & (u < many * bay)
        at = lambda q, d, m: g.put(U[q] if f in 'ns' else np.full(q.sum(), wall + out * d), Y[q], np.full(q.sum(), wall + out * d) if f in 'ns' else U[q], m)
        full = (Y - y0) // storey * storey + storey <= y1 - y0 + 1; hole = inside & full & (abs(k - mid) <= w) & (h >= 2) & ((h <= top) | (h == top + 1) & (abs(k - mid) < w + (w == 0)))
        if tall: hole = inside & full & (abs(k - mid) <= w) & ((s % 2 == 0) & (h >= 2) | (s % 2 == 1) & (h <= top) & ((h < top) | (abs(k - mid) < w)))
        frame = inside & full & ~hole & (abs(k - mid) <= w + 1) & (h >= 1) & (h <= top + 1); r = np.random.default_rng(seed * 97 + n).random((many + 2, 60)); on = r[np.clip(b, 0, many), np.clip(s // 2 if tall else s, 0, 59)] < lit
        at(frame, 0, trim); at(hole, 0, 'air'); at(hole & on, -1, glow); at(hole & ~on, -1, dark)
        if pier:
            at((~inside | (k == 0) | (k == bay - 1)) & (h != storey - 1), 1, pier); at((h == storey - 1), 1, band)
            at((h == 1) & inside & full & (abs(k - mid) <= w), 1, 'gilt_moulding_slab[type=top]'); q = (h == storey - 1) & (s % 3 == 2); at(q, 2, 'gilt_moulding')


def block_house(g, x0, y0, z0, x1, z1, floors, wall=CREAM, roof='palace_roof', pitch=1.2, top=99, seed=1, storey=7, bay=7, lit=.6, trim='gilt_moulding', faces='nsew', **k):
    """One solid palace of the city around the throne."""
    y1 = y0 + floors * storey - 1; g.box(x0, y0, z0, x1, y1, z1, wall); skin(g, x0, y0, z0, x1, y1, z1, trim=trim, lit=lit, bay=bay, storey=storey, seed=seed, faces=faces, **k)
    if roof: g.hip(x0 - 1, y1 + 1, z0 - 1, x1 + 1, z1 + 1, roof, pitch=pitch, top=top)
    return y1


STONES = [(40, 'deepslate_bricks'), (75, 'cold_hearthstone'), (110, mix(('andesite', 2), ('cold_hearthstone', 1))), (150, mix(('ledger_brick', 3), ('andesite', 1))), (185, 'ledger_brick'), (999, 'calcite')]


def giant(g, body, x, y, z, k=1.4, facing='south', gold=('#b79a5b', '#c79a4a', '#e0b84a')):
    """A person of this world as a statue. Feet at y, k blocks for every pixel."""
    turn = {'south': lambda a, c: (-a, -c), 'north': lambda a, c: (a, c), 'east': lambda a, c: (-c, a), 'west': lambda a, c: (c, -a)}[facing]
    for p in body:
        for b in p['boxes']:
            o = [p['at'][i] + b['o'][i] for i in range(3)]; e = [o[i] + b['s'][i] for i in range(3)]; (ax, az), (bx, bz) = turn(o[0], o[2]), turn(e[0], e[2])
            lo = [x + min(ax, bx) * k, y + o[1] * k, z + min(az, bz) * k]; hi = [x + max(ax, bx) * k, y + e[1] * k, z + max(az, bz) * k]; c = b['color']; v = [int(c[i:i + 2], 16) for i in (1, 3, 5)]; lum = .3 * v[0] + .59 * v[1] + .11 * v[2]
            m = 'gilt_moulding' if c in gold else next(m for t, m in STONES if lum < t); r = [(round(a), max(round(a), round(q) - 1)) for a, q in zip(lo, hi)]; g.box(r[0][0], r[1][0], r[2][0], r[0][1], r[1][1], r[2][1], m)
    f = turn(0, -4.6); s = turn(1, 0); s = (abs(s[0]), abs(s[1])); hy = y + 27.4 * k   # closed, tired eyes
    for side in (-1, 1):
        a = (x + f[0] * k + s[0] * side * 2.1 * k, z + f[1] * k + s[1] * side * 2.1 * k); [g.set(a[0] + s[0] * i, hy + (0 if abs(i) < 1.2 else .8), a[1] + s[1] * i, 'blackstone') for i in (-1, 0, 1)]


def drape(g, x, y, z, h, w=3, cloth='wine_cloth', trim='gilt_moulding', facing='south', seal=True):
    """A banner as long as a street, with a swallow tail and the seal of the chair."""
    f = g._frame(x, y, z, facing)
    for i in range(-w, w + 1):
        n = h - (w - abs(i)); g.fill([f(i, -j) for j in range(n)], trim if abs(i) == w else cloth); g.set(*f(i, -n), trim); g.set(*f(i, 1), trim)
    for j in range(8, h - 8, 14):
        if seal and w > 2: g.fill([f(a, -j - b) for a, b in ((-1, 0), (-1, 1), (-1, 2), (-1, 3), (-1, 4), (0, 2), (1, 2), (1, 3), (1, 4))], trim)


# --- the throne -------------------------------------------------------------------------------------------------------
# A throne as big as a mountain, made of palace. The real one stands on its seat.
TX, TZ, TG, SEAT = 110, 246, 2, 58          # where the stone of the arrival lies in this grid, the ground, the seat
CZ = 69                                     # middle of the round floor on the seat


@fixed('chair_hall', (221, 238, 170), (-110, -246))
def chair_hall(g):
    G, S, cx, cz = TG, SEAT, TX, CZ
    wood = dict(trim='gilt_moulding', pier='state_timber', band='ledger_brick')
    # the hill of palaces around its feet, higher towards the legs
    for i, (x0, z0, x1, z1, y, fl, roof, p) in enumerate((
            (28, 128, 52, 156, 0, 3, 'brass_tile', 1), (56, 122, 80, 146, 0, 4, 'palace_roof', 1.3), (10, 98, 30, 124, 0, 3, 'palace_roof', 1), (4, 66, 26, 90, 0, 4, 'brass_tile', 1.2), (8, 30, 28, 58, 0, 3, 'palace_roof', 1),
            (168, 128, 192, 156, 0, 3, 'frost_tile', 1), (140, 122, 164, 146, 0, 4, 'palace_roof', 1.3), (190, 98, 210, 124, 0, 3, 'palace_roof', 1), (194, 66, 216, 90, 0, 4, 'frost_tile', 1.2), (192, 30, 212, 58, 0, 3, 'palace_roof', 1),
            (34, 4, 60, 22, 0, 5, 'night_tile', 1.1), (160, 4, 186, 22, 0, 5, 'night_tile', 1.1), (66, 2, 92, 14, 0, 4, 'night_tile', 1.2), (128, 2, 154, 14, 0, 4, 'night_tile', 1.2))):
        block_house(g, x0, G + 1 + y, z0, x1, z1, fl, roof=roof, pitch=p, top=22, seed=20 + i)
    for i, (x, z, r, h, roof) in enumerate(((24, 126, 5, 40, 'brass_tile'), (196, 126, 5, 40, 'frost_tile'), (54, 158, 4, 26, 'palace_roof'), (166, 158, 4, 26, 'palace_roof'), (30, 94, 6, 52, 'palace_roof'), (190, 94, 6, 52, 'palace_roof'), (28, 62, 5, 44, 'brass_tile'), (192, 62, 5, 44, 'frost_tile'), (32, 26, 5, 58, 'night_tile'), (188, 26, 5, 58, 'night_tile'))):
        if 6 < z < 114: x = 13 if x < cx else 2 * cx - 13   # beside the seat, not up through it
        spike(g, x, G + 1, z, r, h, roof, seed=i)
    # four legs. The two at the back go on and become the posts of the back
    for x0 in (cx - 82, cx + 60):
        for z0, top in ((82, S + 34), (14, S + 146)):
            g.box(x0, G, z0, x0 + 22, top, z0 + 22, STATE); skin(g, x0, G + 1, z0, x0 + 22, top, z0 + 22, bay=11, storey=9, lit=.7, seed=x0 + z0, **wood)
    # the seat, coffered from below, with a palace hanging under it
    g.box(cx - 84, S - 13, 12, cx + 84, S, 108, STATE); g.box(cx - 86, S - 2, 10, cx + 86, S, 110, 'ledger_brick'); g.walls(cx - 86, S - 1, 10, cx + 86, S - 1, 110, 'gilt_moulding'); skin(g, cx - 84, S - 13, 12, cx + 84, S - 3, 108, bay=7, storey=11, lit=.8, seed=5, **wood)
    g.where(cx - 82, S - 14, 14, cx + 82, S - 13, 106, lambda X, Y, Z: ((X % 8 == 0) | (Z % 8 == 0)) & (Y == S - 14), 'gilt_moulding')
    g.box(cx - 58, G + 1, 38, cx + 58, S - 14, 60, CREAM); skin(g, cx - 58, G + 1, 38, cx + 58, S - 15, 60, tall=True, bay=9, storey=9, lit=.85, seed=9, faces='sn')
    # the stair of a thousand steps
    y, z, half = G, TZ - 78, 15
    for k in range(66):
        if k in (22, 23, 44, 45, 46): pass
        else: y += 1
        top = min(y, S); Z = z - k; wide = half + (4 if k in (22, 23, 44, 45, 46) else 0)
        g.box(cx - wide - 3, G, Z, cx + wide + 3, top - 1, Z, CREAM)
        for x in range(cx - half, cx + half + 1): g.set(x, top, Z, ('wine_cloth' if abs(x - cx) < 5 else 'gilt_moulding' if abs(x - cx) == 5 else 'ledger_brick') if k in (22, 23, 44, 45, 46) else f'{"gilt_moulding" if abs(x - cx) == 5 else "ledger_brick"}_stairs[facing=north]' if abs(x - cx) >= 5 else 'wine_cloth_stairs[facing=north]')
        g.box(cx - half, top + 1, Z, cx + half, top + 9, Z, 'air')
        for s in (-1, 1): g.box(cx + s * (half + 1), G, Z, cx + s * (half + 3), top + 2, Z, CREAM); g.box(cx + s * (half + 1), top + 3, Z, cx + s * (half + 3), top + 3, Z, 'gilt_moulding'); k % 8 == 4 and [g.box(cx + s * (half + 2), top + 4, Z, cx + s * (half + 2), top + 6, Z, 'gilt_moulding_wall'), g.set(cx + s * (half + 2), top + 7, Z, 'hall_light')]
    g.box(cx - half, S + 1, 98, cx + half, S + 8, 112, 'air')
    for z in (11, 109): g.where(cx - 84, S + 1, z, cx + 84, S + 1, z, lambda X, Y, Z: (abs(X - cx) > half) | (Z < 50), 'gilt_moulding_wall')
    for x in (cx - 84, cx + 84): g.box(x, S + 1, 11, x, S + 1, 109, 'gilt_moulding_wall')
    # its arms. The right one is worn smooth
    for s in (-1, 1):
        a, b = sorted((cx + s * 60, cx + s * 82)); g.box(a - 1, S + 28, 14, b + 1, S + 40, 106, STATE); skin(g, a - 1, S + 28, 14, b + 1, S + 40, 106, bay=9, storey=12, lit=.6, seed=30 + s, **wood)
        g.box(a - 2, S + 41, 14, b + 2, S + 42, 108, 'ledger_brick')
        if s > 0: g.where(a - 2, S + 38, 36, b + 2, S + 42, 108, lambda X, Y, Z: (Y - S - 36) ** 2 / 36 + ((X - (a + b) / 2) / 14.5) ** 2 > 1.02, 'air'); g.where(a - 2, S + 40, 36, b + 2, S + 42, 108, lambda X, Y, Z: (Y - S - 36) ** 2 / 36 + ((X - (a + b) / 2) / 14.5) ** 2 <= 1.02, 'worn_timber')
        else: g.battlement(a - 2, S + 43, 14, b + 2, 108, 'ledger_brick')
        for q in (52, 74): g.box(cx + s * 71 - 3, S, q - 3, cx + s * 71 + 3, S + 28, q + 3, STATE); g.walls(cx + s * 71 - 4, S + 26, q - 4, cx + s * 71 + 4, S + 27, q + 4, 'gilt_moulding'); g.walls(cx + s * 71 - 4, S + 1, q - 4, cx + s * 71 + 4, S + 3, q + 4, 'gilt_moulding')
    # the two slats of the back are long galleries. The upper one has a rose window where a head would rest
    for y0, y1, z0, z1, t in ((S + 50, S + 64, 17, 33, 9), (S + 104, S + 128, 16, 34, 12)):
        g.box(cx - 60, y0, z0, cx + 60, y1, z1, STATE); skin(g, cx - 60, y0 + 1, z0, cx + 60, y1, z1, bay=9, storey=11, lit=.8, seed=y0, faces='ns', **wood); g.box(cx - 60, y0, z0 - 2, cx + 60, y0, z1 + 2, 'gilt_moulding'); g.box(cx - 60, y1 + 1, z0 - 2, cx + 60, y1 + 1, z1 + 2, 'gilt_moulding'); g.box(cx - 60, y1 + 2, z0 - 1, cx + 60, y1 + 2, z1 + 1, 'ledger_brick')
    g.where(cx - 46, S + 129, 18, cx + 46, S + 152, 32, lambda X, Y, Z: (Y - S - 128) < 22 * np.sqrt(np.maximum(0, 1 - ((X - cx) / 46.) ** 2)) , STATE); g.where(cx - 48, S + 129, 17, cx + 48, S + 154, 33, lambda X, Y, Z: abs((Y - S - 128) - 23 * np.sqrt(np.maximum(0, 1 - ((X - cx) / 47.) ** 2))) < 1.3, 'gilt_moulding')
    rose(g, cx, S + 122, 34, 15); rose(g, cx, S + 122, 16, 15, back=True)
    # the posts end in crowns that nobody has worn
    for s in (-1, 1):
        x = cx + s * 71; g.walls(x - 13, S + 147, 12, x + 13, S + 148, 38, 'gilt_moulding', t=3); g.box(x - 11, S + 147, 14, x + 11, S + 147, 36, 'waxed_parquet'); g.battlement(x - 12, S + 149, 13, x + 12, 37, 'ledger_brick'); g.box(x - s * 12, S + 149, 25, x - s * 12, S + 151, 26, 'air')
    # banners as long as streets
    for x, h, c in ((-50, 44, 'wine_cloth'), (-36, 38, 'green_baize'), (36, 38, 'green_baize'), (50, 44, 'wine_cloth')): drape(g, cx + x, S - 3, 110, h, 4, c)
    for s in (-1, 1): drape(g, cx + s * 71, S + 38, 109, 74, 5, 'wine_cloth'); drape(g, cx + s * 71, S + 132, 38, 78, 5, 'green_baize'); drape(g, cx + s * 71, S + 120, 13, 110, 5, 'wine_cloth', facing='north')
    # the seat: the Margin has come up here, and it has not finished
    margin(g)
    marks(g)


def spike(g, x, y, z, r, h, roof, seed=0):
    """A slender round tower with lit slits."""
    g.cyl(x, y, z, r, h, CREAM); g.cyl(x, y, z, r + 1, 3, 'cold_hearthstone')
    for k in range(8, h, 9): g.cyl(x, y + k, z, r + 1, 1, 'gilt_moulding')
    for k in range(3, h - 4, 9):
        for i in range(8):
            a = i * math.pi / 4; X, Z = round(x + math.cos(a) * r), round(z + math.sin(a) * r)
            if (i * 7 + k + seed) % 3: g.box(X, y + k, Z, X, y + k + 2, Z, 'lit_window')
    g.cyl(x, y + h, z, r + 2, 2, 'gilt_moulding'); g.spire(x, y + h + 2, z, r + 2, r * 4, roof, tip=None); g.box(x, y + h + 2 + r * 4, z, x, y + h + 5 + r * 4, z, 'gilt_moulding_wall'); g.set(x, y + h + 6 + r * 4, z, 'hall_light')


def rose(g, x, y, z, r, back=False):
    """A window like a wheel with nine spokes, one and a lamp in the middle."""
    d = -1 if back else 1; g.where(x - r - 2, y - r - 2, min(z, z + d), x + r + 2, y + r + 2, max(z, z + d), lambda X, Y, Z: (X - x) ** 2 + (Y - y) ** 2 <= (r + 1.5) ** 2, 'gilt_moulding')
    def pane(X, Y, Z):
        q = np.hypot(X - x, Y - y); a = (np.arctan2(X - x, Y - y) / (2 * math.pi) * 9) % 1; return (q <= r - .5) & (q > 3.5) & (abs(q - r * .55) > .8) & (np.minimum(a, 1 - a) * q > 1.1)
    g.where(x - r, y - r, z - 2, x + r, y + r, z + 2, pane, 'air'); g.where(x - r, y - r, z - 3 * d, x + r, y + r, z - 3 * d, lambda X, Y, Z: (X - x) ** 2 + (Y - y) ** 2 <= r * r, 'round_window'); g.where(x - 3, y - 3, z + d, x + 3, y + 3, z + d, lambda X, Y, Z: (X - x) ** 2 + (Y - y) ** 2 <= 8, 'hall_light')


def margin(g):
    """The round floor on the seat, already half taken back by the drawing board, and the real chair."""
    S, cx, cz = SEAT, TX, CZ
    X, Z = np.meshgrid(np.arange(cx - 58, cx + 59), np.arange(38, 109), indexing='ij'); q = np.hypot(X - cx, (Z - cz)) + 5 * g.noise(X, Z, 8, 4)
    g.put(X.ravel(), np.full(X.size, S), Z.ravel(), 'waxed_parquet'); m = q < 44; g.put(X[m], np.full(m.sum(), S), Z[m], 'margin_paper'); m = (X % 9 == 0) & (q >= 44); g.put(X[m], np.full(m.sum(), S), Z[m], 'state_timber')
    g.cyl(cx, S, cz, 31, 1, 'margin_paper'); [g.ring(cx, S, cz, r, 'chalk_line') for r in (31, 21, 11)]
    for k in range(12): a = k * math.pi / 6; g.line((cx + math.cos(a) * 11, S, cz + math.sin(a) * 11), (cx + math.cos(a) * 31, S, cz + math.sin(a) * 31), 'chalk_line')
    for a in range(0, 360, 30): r = math.radians(a + 15); X, Z = round(cx + 30 * math.cos(r)), round(cz + 30 * math.sin(r)); g.box(X, S + 1, Z, X, S + 2, Z, 'chalk_line'); g.set(X, S + 3, Z, 'lantern')
    for x in range(cx - 46, cx + 47):   # the carpet comes up the stair and turns into a drawing of a carpet
        for z in range(98, 109):
            if abs(x - cx) < 5: g.set(x, S, z, 'wine_cloth' if g.noise(x, z, 4, 1) + (z - 100) * .3 > .2 else 'margin_paper')
    # the throne on its steps, with a golden back as high as a house. The seat in front of it is the altar
    for k in (1, 2, 3):
        r = 7 - k; g.box(cx - r, S + k, cz - r, cx + r, S + k, cz + r, 'ledger_brick'); g.box(cx - r, S + k, cz + r, cx + r, S + k, cz + r, 'ledger_brick_stairs[facing=north]'); g.box(cx - 2, S + k, cz + r, cx + 2, S + k, cz + r, 'wine_cloth_stairs[facing=north]')
        for x, f in ((cx - r, 'east'), (cx + r, 'west')): g.box(x, S + k, cz - r + 1, x, S + k, cz + r - 1, f'ledger_brick_stairs[facing={f}]')
    g.box(cx - 2, S + 3, cz - 2, cx + 2, S + 3, cz + 3, 'wine_cloth'); g.box(cx - 3, S + 4, cz - 3, cx + 3, S + 12, cz - 3, 'gilt_moulding'); g.box(cx - 2, S + 5, cz - 3, cx + 2, S + 11, cz - 3, 'wine_cloth'); g.box(cx - 1, S + 13, cz - 3, cx + 1, S + 13, cz - 3, 'gilt_moulding'); g.set(cx, S + 14, cz - 3, 'hall_light')
    for s in (-1, 1): g.set(cx + 3 * s, S + 13, cz - 3, 'gilt_moulding'); g.set(cx + 3 * s, S + 14, cz - 3, 'gilt_moulding_wall'); g.box(cx + 3 * s, S + 4, cz - 2, cx + 3 * s, S + 5, cz, 'gilt_moulding'); g.set(cx + 3 * s, S + 6, cz, 'hall_light')
    g.set(cx, S + 4, cz - 2, face('old_throne', S_)); g.light(cx, S + 8, cz, 15)
    # what the drawing has already taken from the great chair: the end of the left arm, a corner of the back
    for s, y0 in ((-1, 28),):
        for z in range(88, 109):
            t = (z - 88) / 20; X, Y = np.meshgrid(np.arange(cx - 84, cx - 57), np.arange(S + y0, S + 46), indexing='ij'); gone = g.noise(X + z, Y * 2 - z, 6, 6) * .5 + .5 < t * 1.15; g.put(X[gone], Y[gone], np.full(gone.sum(), z), 'air')
        for x in (cx - 83, cx - 59):
            for y in (S + 28, S + 42): g.line((x, y, 88), (x, y, 108), 'chalk_line')
        for x in (cx - 83, cx - 59): g.line((x, S + 28, 108), (x, S + 42, 108), 'chalk_line')
        for y in (S + 28, S + 42): g.line((cx - 83, y, 108), (cx - 59, y, 108), 'chalk_line')
    X, Y, Z = np.meshgrid(np.arange(cx + 34, cx + 85), np.arange(S + 96, S + 180), np.arange(10, 42), indexing='ij'); gone = (X - cx - 34) / 50 * .55 + (Y - S - 96) / 70 * .75 + .28 * g.noise(X + Z, Y * 1.3 - Z, 7, 8) > 1.12; k = gone & (g.a[X, Y, Z] > 1); edge = k & ((X - cx - 34) / 50 * .55 + (Y - S - 96) / 70 * .75 + .28 * g.noise(X + Z, Y * 1.3 - Z, 7, 8) < 1.2)
    k &= Y > S + 131; g.put(X[k], Y[k], Z[k], 'air'); edge &= Y > S + 131; g.put(X[edge], Y[edge], Z[edge], 'margin_paper')
    for x in (cx + 60, cx + 82):   # and what it will look like when somebody finishes it
        for z in (14, 36): g.line((x, S + 120, z), (x, S + 158, z), 'chalk_line')
    for y in (S + 146, S + 158):
        for z in (14, 36): g.line((cx + 60, y, z), (cx + 82, y, z), 'chalk_line')
        for x in (cx + 60, cx + 82): g.line((x, y, 14), (x, y, 36), 'chalk_line')


def marks(g):
    """Who stands at the foot of the big stair, and the altar at its top."""
    G, S, cx, cz = TG, SEAT, TX, CZ; g.mark('altar', cx, S + 4, cz - 2); g.mark('boss:first_draft', cx, S + 1, cz + 14)
    for s in (-1, 1): g.box(cx + s * 22 - 3, G, 162, cx + s * 22 + 3, G, 169, 'ledger_brick'); g.box(cx + s * 22 - 3, G + 1, 162, cx + s * 22 + 3, G + 4, 169, 'air')
    g.mark('npc:nora', cx + 21, G + 1, 166); g.set(cx + 24, G + 1, 164, face('practice_dummy', S_)); g.set(cx + 20, G + 1, 163, face('visitor_chair', S_)); g.set(cx + 23, G + 1, 168, 'hall_light')
    g.mark('npc:phyllis', cx - 21, G + 1, 166); g.box(cx - 24, G + 1, 163, cx - 24, G + 8, 163, 'gilt_moulding'); g.box(cx - 24, G + 1, 164, cx - 24, G + 8, 164, 'ladder[facing=south]'); g.set(cx - 24, G + 9, 163, 'hall_light'); g.set(cx - 20, G + 1, 163, 'hall_light_out'); g.set(cx - 21, G + 1, 163, 'hall_light_out'); g.set(cx - 23, G + 1, 168, 'hall_light')
    g.mark('sign:The empty throne is up there. Take the Royal Crown with you.', cx + 19, G + 3, 168)


# --- the town at the palace gate: an avenue between the six rulers ------------------------------------------------------
RULERS = (('THE FROST QUEEN. Court of Sky.', HANNE), ('THE STONE KING. Court of Sky.', EDMUND), ('THE SLEEP QUEEN. Court of Night.', RUTH), ('THE BOOK KING. Court of Night.', WALTER), ('THE TIRED KING. Court of Roads.', ABEL), ('THE LOUD QUEEN. Court of Roads.', DINAH))
WEAR = mix(('cold_hearthstone', 5), ('andesite', 2), ('ledger_brick', 1))


@build('gatehouse', size=(181, 92, 121), base=(90, 16, 76))
def gatehouse(g):
    G, c = 16, 90
    g.box(0, G - 2, 0, 180, G - 1, 120, 'letter_peat'); g.box(0, G, 0, 180, G, 120, 'night_lawn')
    X, Z = np.meshgrid(np.arange(0, 181), np.arange(0, 121), indexing='ij'); e = np.minimum(np.minimum(X, 180 - X), 120 - Z) + 6 * g.noise(X, Z, 9); m = e < 5; g.a[X[m], G - 2, Z[m]] = g.a[X[m], G - 1, Z[m]] = g.a[X[m], G, Z[m]] = 0
    # the avenue
    for z in range(14, 104): g.box(c - 9, G, z, c + 9, G, z, PATH); g.set(c - 9, G, z, 'gilt_moulding'); g.set(c + 9, G, z, 'gilt_moulding')
    g.box(c - 4, G, 14, c + 4, G, 88, 'wine_cloth'); [g.box(c + s * 5, G, 14, c + s * 5, G, 88, 'gilt_moulding') for s in (-1, 1)]
    for z in range(18, 90, 9):
        for x in (c - 10, c + 10): g.set(x, G + 1, z, 'ledger_brick'); g.box(x, G + 2, z, x, G + 4, z, 'gilt_moulding_wall'); g.set(x, G + 5, z, 'hall_light'); g.set(x, G + 6, z, 'gilt_moulding_slab[type=bottom]')
    # statues of the six rulers, as tall as houses
    for i, (n, body) in enumerate(RULERS):
        x, z = c + (-62 if i % 2 == 0 else 62), 74 - (i // 2) * 28
        g.box(x - 15, G - 1, z - 9, x + 15, G + 1, z + 9, 'cold_hearthstone'); g.box(x - 13, G + 2, z - 7, x + 13, G + 10, z + 7, WEAR); skin(g, x - 13, G + 2, z - 7, x + 13, G + 10, z + 7, bay=9, storey=9, lit=.8, seed=i); g.box(x - 14, G + 11, z - 8, x + 14, G + 11, z + 8, 'gilt_moulding')
        giant(g, body, x, G + 12, z, 1.5); g.mark('sign:' + n, x, G + 4, z + 9)
        for s in (-1, 1): g.set(x + s * 13, G + 2, z + 9, 'cold_hearthstone'); g.set(x + s * 13, G + 3, z + 9, 'campfire[lit=true]')
    # the moat and its bridge
    g.box(28, 2, 3, 152, G + 1, 12, 'air'); g.box(27, 1, 2, 153, 1, 13, CRACKED); g.box(28, 2, 3, 152, 2, 12, 'water'); g.box(27, 1, 2, 153, G, 2, CRACKED); g.box(27, 1, 13, 153, G, 13, CRACKED); g.box(27, 1, 2, 27, G, 13, CRACKED); g.box(153, 1, 2, 153, G, 13, CRACKED)
    [g.set(x, 1, z, 'sea_lantern') for x in range(32, 152, 8) for z in (5, 10)]; [g.ladder(x, 2, 12, G - 1, N) for x in (50, 130)]
    g.box(c - 10, G - 1, 2, c + 10, G, 13, 'ledger_brick'); g.box(c - 4, G, 0, c + 4, G, 14, 'wine_cloth'); g.where(c - 10, 2, 3, c + 10, G - 2, 12, lambda X, Y, Z: (Z - 7.5) ** 2 / 26 + (Y - 2) ** 2 / 150 > 1, 'ledger_brick')
    for s in (-1, 1): g.box(c + s * 10, G + 1, 1, c + s * 10, G + 1, 14, 'gilt_moulding_wall'); [g.set(c + s * 10, G + 2, z, 'hall_light') for z in (1, 7, 14)]
    # where one arrives. Behind it stands the portal back to the Sky City
    g.cyl(c, G, 78, 7, 1, 'cold_hearthstone'); g.ring(c, G, 78, 7, 'gilt_moulding'); g.ring(c, G, 78, 3, 'gilt_moulding'); g.mark('spawn', c, G + 1, 84)
    g.box(c - 9, G, 98, c + 9, G, 112, 'ledger_brick'); g.walls(c - 9, G, 98, c + 9, G, 112, 'gilt_moulding'); g.box(c - 9, G + 1, 98, c + 9, G + 14, 112, 'air'); g.mark('portal_back', c, G + 1, 106)
    for s in (-1, 1): g.box(c + 8 * s, G + 1, 111, c + 8 * s, G + 9, 111, 'gilt_moulding'); drape(g, c + 8 * s, G + 9, 110, 7, 1, 'wine_cloth', facing=N, seal=False); g.set(c + 8 * s, G + 10, 111, 'hall_light')
    g.mark('npc:guest_tolly', c + 7, G + 1, 101); g.box(c + 6, G + 1, 99, c + 8, G + 1, 99, 'waxed_parquet'); g.set(c + 6, G + 2, 99, 'petition_heap'); g.set(c + 7, G + 2, 99, 'petition_heap'); g.set(c + 8, G + 2, 99, 'lantern'); g.set(c + 8, G + 1, 102, 'petition_heap'); g.set(c + 5, G + 1, 99, 'cartography_table')
    # two wings of the palace close the court behind the traveller: the forge in the east, the kitchen in the west
    for x0, x1, seed in ((26, 66, 61), (114, 154, 62)):
        g.box(x0, G, 94, x1, G + 29, 116, CREAM); skin(g, x0, G + 1, 94, x1, G + 29, 116, storey=8, bay=8, lit=.75, seed=seed); g.hip(x0 - 1, G + 30, 93, x1 + 1, 117, 'palace_roof', pitch=1.1, top=G + 44)
        for x in (x0 + 2, x1 - 2): spike(g, x, G + 1, 96, 3, 40, 'brass_tile', seed=x); spike(g, x, G + 1, 114, 3, 34, 'brass_tile', seed=x)
        g.box(x0 + 3, G + 1, 97, x1 - 3, G + 14, 113, 'air'); g.floor(x0 + 3, G, 97, x1 - 3, 113, 'waxed_parquet', border='gilt_moulding'); g.box(x0 + 3, G + 15, 97, x1 - 3, G + 15, 113, 'waxed_parquet')
        m = (x0 + x1) // 2; g.arch(m, G + 1, 94, 5, 8, 'gilt_moulding', N, 3); g.box(m - 2, G + 1, 92, m + 2, G + 7, 93, 'air'); g.box(m - 2, G, 88, m + 2, G, 93, PATH)
        [g.hanging_lamp(x, G + 14, z, 4, 'hall_light') for x in (x0 + 9, x0 + 20, x0 + 31) for z in (101, 109)]
    g.path([(64, G, 88), (78, G, 88), (90, G, 88), (116, G, 88), (132, G, 88)], PATH, 5); g.path([(48, G, 88), (64, G, 88)], PATH, 5)
    forge(g, G); kitchen(g, G); beds(g, G); square(g, G)


def forge(g, G):
    """Marta's hall: forge, anvil, and the Enchanting Table under a banner."""
    g.rug(132, G + 1, 97, 136, 104, 'wine_carpet'); g.mark('sign:The forge', 134, G + 9, 93)
    g.floor(118, G, 100, 130, 112, 'cold_hearthstone', border='gilt_moulding'); g.set(122, G + 1, 107, 'worldkeepers:forge'); g.set(125, G + 1, 107, 'anvil[facing=west]'); g.mark('anvil', 125, G + 1, 107); g.set(119, G + 1, 104, 'smithing_table'); g.set(119, G + 1, 106, 'grindstone[face=floor,facing=west]')
    g.box(120, G + 1, 112, 126, G + 4, 113, STONE); g.box(121, G + 1, 112, 122, G + 2, 112, 'blast_furnace[facing=north,lit=true]'); g.box(124, G + 1, 112, 125, G + 2, 112, 'furnace[facing=north,lit=true]'); g.box(121, G + 5, 113, 125, G + 14, 113, STONE); [g.set(x, G + 1, 111, 'barrel[facing=up]') for x in (118, 128)]; g.set(128, G + 1, 104, 'lava_cauldron'); g.mark('npc:marta', 123, G + 1, 104); g.mark('point:forge', 123, G + 1, 102)
    g.floor(139, G, 103, 149, 112, 'wine_cloth', border='gilt_moulding'); g.set(144, G + 1, 108, 'enchanting_table'); g.mark('enchanting', 144, G + 1, 108); [g.box(x, G + 1, 113, x, G + 3, 113, 'bookshelf') for x in range(140, 149)]; [candelabra(g, x, G + 1, 104, 2) for x in (140, 148)]
    for x, k in ((131, 'green_baize'), (137, 'wine_cloth'), (150, 'green_baize')): g.banner(x, G + 13, 113, k, N, 9, 1, 'gilt_moulding')
    for x in (145, 149): g.set(x, G + 1, 98, face('visitor_chair', S_))


def kitchen(g, G):
    """Bess and the royal kitchen. Everybody may cook here."""
    g.mark('sign:The kitchen', 46, G + 9, 93); g.floor(30, G, 98, 62, 112, 'smooth_quartz', border='gilt_moulding', checker='cold_hearthstone')
    for i, (x, m) in enumerate(((32, 'farmersdelight:stove[facing=north,lit=true]'), (33, 'farmersdelight:stove[facing=north,lit=true]'), (34, 'waxed_parquet'), (35, 'waxed_parquet'), (36, 'smoker[facing=north,lit=true]'), (37, 'water_cauldron[level=3]'), (38, 'barrel[facing=up]'), (39, 'crafting_table'))): g.set(x, G + 1, 111, m)
    g.set(32, G + 2, 111, 'farmersdelight:cooking_pot[facing=north]'); g.set(33, G + 2, 111, 'farmersdelight:skillet[facing=north]'); g.set(34, G + 2, 111, 'farmersdelight:cutting_board[facing=north]'); g.set(35, G + 2, 111, 'petition_heap'); g.box(32, G + 5, 113, 40, G + 5, 113, 'gilt_moulding'); [g.shelf(x, G + 1, 98, 4, 3, S_, 'barrel[facing=south]') for x in (52, 57)]; g.stove(31, G + 1, 104, E_, 'cold_hearthstone', 13)
    g.table(42, G + 1, 104, 8, 2, 'dark_oak'); g.box(55, G + 1, 110, 60, G + 1, 110, 'waxed_parquet'); [g.set(x, G + 2, 110, m) for x, m in ((55, 'cake'), (57, 'melon'), (59, 'pumpkin'))]; g.mark('npc:bess', 36, G + 1, 108); g.mark('point:kitchen', 36, G + 1, 107); [g.set(x, G + 1, 98, 'hat_stand') for x in (32, 35)]; g.rug(44, G + 1, 97, 48, 101, 'green_carpet', 'wine_carpet')


def beds(g, G):
    """Eight garden beds between the avenue and the statues. Four grow already, four wait for your seeds."""
    CROP = ('empty_throne:dock_leaf_crop[age=7]', 'farmersdelight:onions[age=7]', 'wheat[age=7]', 'carrots[age=7]')
    g.box(104, G, 30, 134, G, 74, PATH)
    for i in range(8):
        x, z = 106 + i % 2 * 15, 32 + i // 2 * 11; g.box(x - 1, G, z - 1, x + 12, G, z + 8, 'gilt_moulding'); g.box(x, G, z, x + 11, G, z + 7, 'farmland[moisture=7]'); g.box(x, G, z + 3, x + 11, G, z + 4, 'waxed_parquet'); g.box(x + 3, G, z + 3, x + 8, G, z + 4, 'water')
        if i % 2 == 0: [g.set(x + a, G + 1, z + b, CROP[i // 2]) for a in range(12) for b in (0, 1, 2, 5, 6, 7)]
        for a, b in ((-1, -1), (12, 8)): g.set(x + a, G + 1, z + b, 'gilt_moulding_wall'); g.set(x + a, G + 2, z + b, 'hall_light')
    g.set(119, G + 1, 30, 'composter'); g.set(120, G + 1, 30, 'barrel[facing=up]'); g.mark('sign:These beds are yours.', 119, G + 3, 29); g.mark('point:beds', 119, G + 1, 31)


def square(g, G):
    """The green side: fountain, waystation, capsule machine, and a place for a throne of your own."""
    g.box(44, G, 28, 76, G, 80, PATH); g.path([(76, G, 60), (82, G, 60)], PATH, 5); g.box(76, G, 58, 81, G, 62, PATH); g.box(99, G, 48, 104, G, 52, PATH)
    g.fountain(56, G + 1, 66, 6, 'ledger_brick', lamp='hall_light'); g.ring(56, G, 66, 9, 'gilt_moulding')
    g.box(64, G, 34, 74, G, 44, 'cold_hearthstone'); g.walls(64, G, 34, 74, G, 44, 'gilt_moulding'); g.mark('waystation', 69, G + 1, 39)
    g.box(46, G, 34, 54, G, 42, 'ledger_brick'); g.walls(46, G, 34, 54, G, 42, 'gilt_moulding')
    g.box(66, G, 60, 75, G, 69, 'wine_cloth'); g.walls(66, G, 60, 75, G, 69, 'gilt_moulding')
    for x, z in ((48, 52), (60, 52), (48, 78), (64, 78), (100, 92), (80, 92)): g.garden(x - 2, G, z - 2, x + 2, z + 2, ('queue_daisy', 'patience_dock', 'evening_poppy', 'short_grass')); g.paste(small(park_lamp, (3, 7, 3)), x, G, z)
    for x, z in ((52, 46), (58, 46), (52, 57), (60, 57)): g.set(x, G + 1, z, face('visitor_chair', S_ if z < 50 else N))
    g.mark('gacha', 50, G + 1, 38); g.mark('sign:Put your own throne here, or at home.', 70, G + 3, 70); g.mark('point:own_throne', 70, G + 1, 65); g.mark('mob:queue_goose:3', 98, G + 1, 88); g.mark('mob:footstool:2', 60, G + 1, 82)


def small(f, size):
    h = Grid(size); f(h); return h


# --- the Palace Garden --------------------------------------------------------------------------------------------------
@build('garden', size=(67, 22, 67), base=(33, 7, 33))
def garden(g):
    """The pond, beds full of Dock Leaves, clipped hedges, and Basil, who paints back what the paper took."""
    G, c = 7, 33; q = lambda X, Z: np.hypot((X - c) / 1.35, Z - c) + 1.6 * g.noise(X, Z, 9, 2)
    g.where(0, G - 1, 0, 66, G, 66, lambda X, Y, Z: np.hypot(X - c, Z - c) < 32, 'night_lawn'); g.where(6, 0, 8, 60, G, 58, lambda X, Y, Z: q(X, Z) < 17, mix(('hollow_moss', 3), ('clay', 1)))
    g.where(6, 2, 8, 60, G - 1, 58, lambda X, Y, Z: q(X, Z) < 13.5 + (Y - G) * 1.1, 'water'); g.where(6, G, 8, 60, G, 58, lambda X, Y, Z: q(X, Z) < 13, 'air'); g.where(6, G, 8, 60, G, 58, lambda X, Y, Z: (q(X, Z) >= 13) & (q(X, Z) < 17), 'night_lawn')
    for x, z in ((26, 30), (40, 36), (33, 26), (30, 40), (44, 30), (22, 36)): g.set(x, 1, z, 'sea_lantern')
    for x, z in ((24, 28), (43, 38), (38, 25), (27, 40), (46, 33)): g.get(x, G - 1, z) == 'water' and g.set(x, G, z, 'lily_pad')
    # a jetty to fish from
    g.box(c - 1, G, 45, c + 1, G, 52, 'waxed_parquet'); g.box(c - 1, G, 38, c + 1, G, 45, 'waxed_parquet'); [g.box(c + s * 2, G - 4, z, c + s * 2, G + 1, z, 'state_timber') for s in (-1, 1) for z in (39, 45, 51)]; [g.set(c + s * 2, G + 2, 39, 'hall_light') for s in (-1, 1)]; g.set(c + 1, G + 1, 47, 'barrel[facing=up]'); g.mark('find:pond', c, G + 1, 50); g.mark('point:pond', c, G + 1, 50)
    # the paths, four beds of Dock Leaves
    g.path([(c, G, 53), (c, G, 66)], PATH, 3); g.path([(5, G, 57), (c, G, 57), (61, G, 57)], PATH, 3)
    for x, z in ((10, 8), (50, 8), (8, 47), (52, 47)):
        g.box(x - 1, G, z - 1, x + 7, G, z + 7, 'gilt_moulding'); g.box(x, G, z, x + 6, G, z + 6, 'night_lawn')
        for a in range(7):
            for b in range(7): (a + b) % 2 == 0 and g.set(x + a, G + 1, z + b, 'patience_dock')
    for x, z in ((6, 26), (6, 38), (60, 26), (60, 38), (22, 6), (44, 6), (22, 61), (45, 61)): g.paste(small(hedge_ball, (5, 6, 5)), x, G, z)
    for x, z in ((26, 56), (40, 56), (18, 10), (48, 10), (12, 33), (54, 33)): g.paste(small(park_lamp, (3, 7, 3)), x, G, z)
    for x, z in ((20, 58), (46, 58), (c, 9)): g.paste(small(park_bench, (5, 3, 3)), x, G, z)
    for x, z in ((18, 20), (50, 48), (48, 18)): g.tree(x, G + 1, z, 'willow', 9, leaves='regions_unexplored:blue_magnolia')
    # the paper has eaten a corner, and somebody is painting it green again
    X, Z = np.meshgrid(np.arange(46, 66), np.arange(50, 66), indexing='ij'); m = (np.hypot(X - 60, Z - 62) + 3 * g.noise(X, Z, 5) < 8) & (g.a[X, G, Z] > 1); g.put(X[m], np.full(m.sum(), G), Z[m], 'margin_paper'); g.box(50, G, 60, 54, G, 63, 'green_paint')
    g.mark('npc:basil', 52, G + 1, 61); g.set(50, G + 1, 62, 'cauldron'); g.set(54, G + 1, 60, 'cauldron'); g.set(53, G + 1, 63, 'hall_light')
    g.mark('mob:queue_goose:4', 24, G + 1, 51); g.mark('mob:queue_goose:3', 44, G + 1, 14); g.mark('mob:footstool:2', 40, G + 1, 54)


# --- the Puppet Theatre ---------------------------------------------------------------------------------------------------
@prefab('puppet_theatre', (57, 60, 79), base=(28, 0, 36))
def puppet_theatre(g):
    """South to north: foyer, hall, stage, dressing room. Passages left and right lead past the hall, stairs go up to the balconies. The Great Puppet stays in hall and stage."""
    P_ = 'waxed_parquet'; g.hollow(2, 0, 4, 54, 17, 62, OLD, floor=P_, roof='brass_tile', t=2); g.gable(2, 18, 4, 54, 62, 'brass_tile', 'z', pitch=.6, wall=OLD)
    g.box(4, 1, 6, 52, 1, 60, 'air'); g.box(4, 0, 6, 52, 0, 60, P_)
    # walls inside: hall x 10 to 46, z 20 to 48
    for x in (9, 47): g.box(x, 1, 19, x, 16, 49, BRICK); g.box(x, 1, 19, x, 1, 49, 'state_timber')
    g.box(9, 1, 19, 47, 16, 19, BRICK); g.box(9, 1, 49, 47, 16, 49, BRICK); g.arch(28, 1, 49, 7, 7, 'gilt_moulding', S_, 1); g.box(4, 1, 19, 8, 16, 19, BRICK); g.box(48, 1, 19, 52, 16, 19, BRICK)
    for x in (6, 50): g.arch(x, 1, 19, 3, 4, 'gilt_moulding', S_, 1)
    # the stage with its curtain
    g.box(10, 1, 20, 46, 2, 31, P_); g.box(10, 3, 20, 46, 14, 20, 'wine_cloth'); [g.box(x, 3, 30, x + 3, 14, 31, 'wine_cloth') for x in (10, 43)]; g.box(10, 13, 30, 46, 15, 31, 'wine_cloth'); g.box(10, 12, 30, 46, 12, 31, 'gilt_moulding'); [g.set(x, 3, 31, CANDLES) for x in range(15, 42, 3) if abs(x - 28) > 3]
    for x in (18, 38): g.box(x, 14, 24, x, 16, 24, 'chain'); g.set(x, 13, 24, 'hall_light')
    for x in (15, 41): g.box(x, 3, 22, x + 1, 9, 22, 'ward_wall'); g.set(x, 6, 23, 'gilt_moulding')
    g.stairs(28, 1, 33, 2, P_, N, 5)
    for z in range(36, 47, 3): [g.set(x, 1, z, face('visitor_chair', N)) for x in range(13, 44, 2) if abs(x - 28) > 3]
    for x, z in ((18, 40), (38, 40), (28, 45)): g.hanging_lamp(x, 16, z, 5, 'hall_light')
    # two passages with stairs to the balconies above them
    for s, x0, x1 in ((1, 4, 8), (-1, 48, 52)):
        g.box(x0, 8, 20, x1, 8, 48, P_); wall = 9 if s > 0 else 47; far = x0 if s > 0 else x1; near = x1 if s > 0 else x0
        a, b = sorted((far, far + s)); g.box(a, 8, 40, b, 8, 48, 'air'); [(g.box(a, 1, 48 - k, b, 1 + k, 48 - k, P_), g.box(a, 1 + k, 48 - k, b, 1 + k, 48 - k, 'waxed_parquet_stairs[facing=north]')) for k in range(8)]
        for z in range(40, 49): g.set(a + (2 if s > 0 else -1), 9, z, 'gilt_moulding_wall')
        for z in (24, 31, 38): g.box(wall, 10, z - 2, wall, 13, z + 2, 'air'); g.box(wall, 9, z - 2, wall, 9, z + 2, 'gilt_moulding'); g.box(wall, 10, z - 2, wall, 10, z + 2, 'gilt_moulding_wall'); g.set(near - s, 9, z, face('visitor_chair', E_ if s > 0 else W_))
        for z in (28, 35): g.set(far, 9, z, face('costume_stand', E_ if s > 0 else W_)); g.mark('search', far, 9, z)
        for z in (24, 40): g.set(x0 + 2, 7, z, 'hall_light'); g.set(x0 + 2, 15, z, 'hall_light')
        g.set(x0 + 2, 16, 24, 'chain'); g.set(x0 + 2, 16, 40, 'chain'); g.mark('foe:stand_in', x0 + 2, 9, 32); g.mark('foe:stand_in', near, 1, 30); g.set(near, 1, 36, face('visitor_chair', E_ if s < 0 else W_))
    # the dressing room behind the stage
    g.box(4, 9, 6, 52, 9, 18, P_); g.box(9, 2, 5, 47, 4, 5, 'green_baize'); g.box(9, 2, 19, 47, 4, 19, 'green_baize'); [g.box(9, y, z, 47, y, z, 'gilt_moulding') for y in (1, 5) for z in (5, 19)]; g.rug(12, 1, 9, 44, 15, 'red', 'yellow')
    for x in (10, 18, 26, 34, 42): g.set(x, 1, 6, 'waxed_parquet'); g.set(x, 2, 6, CANDLES); g.box(x - 1, 2, 5, x + 1, 4, 5, 'gilt_moulding'); g.box(x, 3, 5, x, 3, 5, 'ward_glass'); g.set(x, 1, 7, face('visitor_chair', N))
    for i, x in enumerate((14, 19, 24, 32, 37, 42)): g.set(x, 1, 17, face('costume_stand', N)); g.mark('search', x, 1, 17)
    for x in (8, 20, 28, 36, 48): g.set(x, 8, 12, 'hall_light')
    for x, f in ((5, E_), (51, W_)): g.set(x, 1, 8, 'chest[facing=%s]' % f.strip()); g.mark('chest', x, 1, 8); g.set(x, 1, 12, 'chest[facing=%s]' % f); g.mark('chest', x, 1, 12)
    g.set(28, 1, 18, 'chest[facing=north]'); g.mark('chest', 28, 1, 18); [g.mark('foe:stand_in', x, 1, 12) for x in (14, 28, 42)]
    # foyer
    g.rug(26, 1, 50, 30, 60, 'wine_carpet'); [g.set(x, 1, 51, 'hat_stand') for x in (14, 18, 38, 42)]; [g.hanging_lamp(x, 16, 55, 6, 'hall_light') for x in (12, 28, 44)]; g.box(12, 1, 58, 16, 1, 58, 'state_timber'); g.set(14, 2, 58, face('desk_bell', S_)); g.mark('foe:stand_in', 40, 1, 55)
    g.mark('sign:To the dressing room and the balconies', 7, 5, 51); g.mark('sign:To the dressing room and the balconies', 49, 5, 51); g.mark('sign:To the stage. The Great Puppet is waiting.', 28, 9, 50)
    g.mark('miniboss', 28, 3, 25); g.mark('own:arena', 10, 1, 20); g.mark('own:arena', 46, 15, 48)
    # the front
    g.arch(28, 1, 62, 7, 8, 'gilt_moulding', S_, 2); g.box(25, 1, 60, 31, 5, 62, 'air'); g.box(16, 11, 63, 40, 13, 63, 'wine_cloth'); g.box(16, 14, 63, 40, 14, 63, 'gilt_moulding'); g.box(22, 0, 63, 34, 0, 78, PATH)
    for x in (5, 51): spike(g, x, 1, 60, 3, 36, 'brass_tile', seed=x)
    skin(g, 2, 1, 4, 54, 17, 62, bay=7, storey=8, faces='ew', lit=.6, seed=8); g.box(11, 18, 59, 45, 31, 62, OLD); skin(g, 11, 18, 59, 45, 31, 62, bay=7, storey=7, faces='s', lit=.9, seed=9); g.gable(11, 32, 58, 45, 62, 'brass_tile', 'z', pitch=.8, wall=OLD); g.sphere(28, 36, 62, 3, 'gilt_moulding'); g.sphere(28, 36, 63, 2, 'hall_light')
    for x in (14, 42): drape(g, x, 29, 63, 16, 2, 'wine_cloth')
    for x in (20, 36): g.set(x, 1, 66, 'cold_hearthstone'); g.set(x, 2, 66, 'campfire[lit=true]')
    g.box(38, 0, 66, 48, 0, 76, 'cold_hearthstone'); g.box(38, 1, 65, 48, 14, 77, 'air'); g.mark('waystation', 43, 1, 71)


# --- the Coach House --------------------------------------------------------------------------------------------------------
def coach(g, x, y, z, cloth, trim='gilt_moulding'):
    """An old royal coach one can climb into. (x, z) is its middle, it stands north to south. A golden handle on each door."""
    g.box(x - 2, y + 1, z - 2, x + 2, y + 5, z + 2, cloth); g.box(x - 1, y + 2, z - 1, x + 1, y + 4, z + 1, 'air'); g.box(x - 2, y + 1, z - 2, x + 2, y + 1, z + 2, 'state_timber'); g.box(x - 2, y + 5, z - 2, x + 2, y + 5, z + 2, trim); g.set(x, y + 6, z, trim); g.box(x - 1, y + 3, z - 2, x + 1, y + 3, z - 2, 'ward_glass'); g.set(x, y + 3, z + 2, 'ward_glass')
    g.box(x - 1, y + 2, z + 1, x + 1, y + 2, z + 1, 'wine_cloth_stairs[facing=south]'); g.set(x, y + 4, z - 1, 'lantern[hanging=true]')
    for s, f in ((-1, W_), (1, E_)):
        g.box(x + 2 * s, y + 2, z, x + 2 * s, y + 3, z, 'air'); g.set(x + 2 * s, y + 4, z, trim); g.set(x + 2 * s, y + 2, z - 1, face('coach_door', f)); g.mark('search', x + 2 * s, y + 2, z - 1)
        g.set(x + 3 * s, y, z, f'{trim}_slab[type=top]')
        for b in (-3, 3): g.ring(x + 2 * s, y + 1, z + b, 1, 'dark_oak_planks', axis='x'); g.set(x + 2 * s, y + 1, z + b, trim)
    for b in (-3, 3): g.box(x - 1, y + 1, z + b, x + 1, y + 1, z + b, 'state_timber')
    g.box(x - 1, y + 2, z - 4, x + 1, y + 2, z - 3, 'state_timber_slab[type=bottom]'); g.box(x, y, z - 6, x, y, z - 5, 'state_timber_wall')


@prefab('coach_house', (57, 56, 87), base=(28, 0, 48))
def coach_house(g):
    """The stable with six coaches in the south, and behind it the walled yard where the Empty Coach drives round and round."""
    G = 0; P_ = 'packed_mud'
    # the yard: x 8 to 48, z 2 to 34
    g.box(6, 0, 0, 50, 0, 36, mix(('packed_mud', 4), ('coarse_dirt', 2), ('ledger_brick', 1))); g.walls(6, 1, 0, 50, 6, 36, BRICK, t=2); g.walls(6, 7, 0, 50, 7, 36, 'gilt_moulding', t=2)
    for x in range(8, 49, 8):
        for z in (0, 36): g.box(x, 8, z, x, 9, z, 'gilt_moulding_wall'); g.set(x, 10, z, 'hall_light')
    for z in (9, 18, 27):
        for x in (6, 50): g.box(x, 8, z, x, 9, z, 'gilt_moulding_wall'); g.set(x, 10, z, 'hall_light')
    X, Z = np.meshgrid(np.arange(8, 49), np.arange(2, 35), indexing='ij'); q = np.maximum(abs(X - 28) / 1.25, abs(Z - 18)); m = (abs(q - 11) < .8) | (abs(q - 13.4) < .8); g.put(X[m], np.zeros(m.sum(), int), Z[m], 'dirt_path')
    for x, z in ((20, 12), (36, 12), (20, 24), (36, 24)): g.box(x, 1, z, x, 3, z, 'cold_hearthstone'); g.set(x, 4, z, 'hall_light')
    for x, z in ((10, 4), (45, 5), (11, 31)): g.crates(x, 1, z, 4, 'hay_block')
    g.mark('miniboss', 28, 1, 12); g.mark('own:arena', 8, 1, 2); g.mark('own:arena', 48, 8, 34)
    # the stable: x 4 to 52, z 38 to 70
    g.hollow(3, 0, 37, 53, 12, 71, BRICK, floor=P_, roof='waxed_parquet', t=1); g.gable(3, 13, 37, 53, 71, 'brass_tile', 'x', pitch=.75, wall=BRICK); g.arch(28, 1, 37, 5, 6, 'gilt_moulding', N, 1); g.box(26, 1, 34, 30, 5, 37, 'air'); g.arch(28, 1, 34, 5, 6, 'gilt_moulding', N, 3); g.box(26, 0, 34, 30, 0, 38, PATH)
    for x in (14, 28, 42): g.arch(x, 1, 71, 7, 8, 'gilt_moulding', S_, 1); g.box(x - 3, 0, 71, x + 3, 0, 76, PATH)
    for i, (x, z) in enumerate(((11, 46), (20, 46), (36, 46), (45, 46), (11, 60), (45, 60))): coach(g, x, 1, z, ('wine_cloth', 'green_baize', 'ward_wall', 'wine_cloth', 'ward_wall', 'green_baize')[i])
    for x in (15, 28, 41):
        for z in (42, 54, 66): g.hanging_lamp(x, 11, z, 3, 'hall_light')
    for x in (6, 24, 31, 50): g.box(x, 1, 38, x + 1, 2, 39, 'hay_block')
    g.shelf(26, 1, 64, 4, 3, S_, 'barrel[facing=south]'); g.set(24, 1, 65, 'cauldron'); g.set(31, 1, 65, 'gilt_moulding'); [g.set(x, 1, 69, 'hat_stand') for x in (20, 35)]
    for p in ((22, 1, 69), (34, 1, 40)): g.set(*p, 'chest[facing=north]'); g.mark('chest', *p)
    for x, z in ((28, 56), (16, 53), (40, 53)): g.mark('foe:errand', x, 1, z)
    g.mark('foe:doorward', 28, 1, 46); g.mark('sign:Behind this gate drives the Empty Coach.', 28, 8, 38)
    # a clock tower that shows when the coach was expected
    g.box(24, 14, 50, 32, 36, 58, BRICK); skin(g, 24, 15, 50, 32, 35, 58, bay=9, storey=7, lit=.8, seed=12); g.hip(23, 37, 49, 33, 59, 'brass_tile', pitch=1.6); g.box(28, 45, 54, 28, 47, 54, 'gilt_moulding'); g.set(28, 48, 54, 'hall_light')
    g.where(25, 28, 59, 31, 34, 59, lambda X, Y, Z: (X - 28) ** 2 + (Y - 31) ** 2 <= 11, 'hall_light'); g.box(28, 31, 60, 28, 33, 60, 'blackstone'); g.box(28, 31, 60, 30, 31, 60, 'blackstone')
    for x in (4, 52): g.chimney(x, 13, 42, 12, 'bricks')
    g.box(33, 0, 75, 45, 0, 86, PATH); g.box(34, 1, 73, 45, 14, 86, 'air'); g.mark('waystation', 39, 1, 80)


# --- what the land itself has to give ------------------------------------------------------------------------------------
@prefab('poppy_hollow', (39, 20, 39), base=(19, 4, 19))
def poppy_hollow(g):
    """A round hollow full of glowing poppies, under an old chandelier that fell from nowhere."""
    G, c = 4, 19; q = lambda X, Z: np.hypot(X - c, Z - c) + 1.5 * g.noise(X, Z, 7, 3)
    g.where(0, G - 1, 0, 38, G, 38, lambda X, Y, Z: q(X, Z) < 17.5, 'hollow_moss'); g.where(4, G, 4, 34, G, 34, lambda X, Y, Z: q(X, Z) < 10, 'air'); r = g.rng
    for _ in range(150):
        x, z = int(r.integers(3, 36)), int(r.integers(3, 36)); d = math.hypot(x - c, z - c)
        if 3 < d < 16 and not (x > 24 and z > 24): y = G if d < 8 else G + 1; g.free(x, y, z) and not g.free(x, y - 1, z) and g.set(x, y, z, 'evening_poppy')
    g.cyl(c, G, c, 1, 3, 'gilt_moulding'); g.ring(c, G + 2, c, 4, 'gilt_moulding'); g.line((c - 4, G + 2, c), (c + 4, G + 2, c), 'gilt_moulding'); g.line((c, G + 2, c - 4), (c, G + 2, c + 4), 'gilt_moulding')
    for k in range(8): a = k * math.pi / 4; g.set(round(c + 4 * math.cos(a)), G + 3, round(c + 4 * math.sin(a)), 'hall_light' if k % 2 else CANDLES)
    for x, z in ((8, 9), (30, 8), (7, 29)): g.tree(x, G + 1, z, 'willow', 8, leaves='regions_unexplored:blue_magnolia')
    for id, x, z in (('train', 11, 19), ('train', 26, 14), ('candlecrab', 19, 27), ('candlecrab', 14, 12)): g.mark(f'foe:{id}', x, G + 1, z)
    g.box(26, G, 26, 34, G, 34, 'ledger_brick'); g.box(26, G + 1, 26, 34, G + 14, 34, 'air'); g.mark('waystation', 30, G + 1, 30)


@prefab('ruby_hill', (43, 34, 43), base=(21, 3, 21))
def ruby_hill(g):
    """A white hill, folded like paper. The red stones in it shine for miles."""
    G, c = 3, 21; d = lambda X, Z: np.hypot(X - c + 4, Z - c + 4) + 2 * g.noise(X, Z, 8, 6); H = lambda X, Z: 22 - d(X, Z) * 1.35
    g.where(0, 0, 0, 42, G, 42, lambda X, Y, Z: np.hypot(X - c, Z - c) < 20 + g.noise(X, Z, 6), 'margin_paper'); g.where(0, G + 1, 0, 34, G + 24, 34, lambda X, Y, Z: Y - G <= (H(X, Z) // 3) * 3, 'margin_paper')
    g.where(0, G + 1, 0, 34, G + 24, 34, lambda X, Y, Z: (abs(Y - G - (H(X, Z) // 3) * 3) < .5) & (g.a[X, Y, Z] > 1) & ((X + Z) % 7 == 0), 'chalk_line'); r = g.rng; n = 0
    for _ in range(4000):
        x, y, z = int(r.integers(2, 33)), int(r.integers(G + 1, G + 22)), int(r.integers(2, 33))
        if g.get(x, y, z) == 'margin_paper' and any(g.free(x + a, y + e, z + b) for a, e, b in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1))):
            [g.get(x + a, y + e, z) == 'margin_paper' and g.set(x + a, y + e, z, 'rough_ruby_ore') for a, e in ((0, 0), (1, 0), (0, 1))]; n += 1
            if n > 13: break
    for x, z in ((36, 8), (9, 38), (24, 37)): g.paste(small(chalk_tree, (9, 12, 9)), x, G, z)
    for id, x, z in (('drawing_hand', 34, 19), ('drawing_hand', 18, 35), ('placeholder', 37, 14), ('placeholder', 14, 38)): g.mark(f'foe:{id}', x, G + 1, z)
    g.box(28, G, 28, 36, G, 36, 'ledger_brick'); g.box(28, G + 1, 28, 36, G + 14, 36, 'air'); g.mark('waystation', 32, G + 1, 32)


@prefab('gold_rock', (9, 9, 9), base=(4, 2, 4))
def gold_rock(g):
    """A rock with stripes of Royal Gold Ore, seen from the path."""
    g.where(0, 0, 0, 8, 8, 8, lambda X, Y, Z: np.hypot(X - 4, Z - 4) + Y * .55 + 1.2 * g.noise(X * 3 + Y, Z * 3, 5) < 5.2, OLD); g.where(0, 0, 0, 8, 8, 8, lambda X, Y, Z: ((X + Y * 2 + Z) % 7 < 1.2) & (g.a[X, Y, Z] > 1), 'gilt_seam')


@prefab('ruby_rock', (7, 7, 7), base=(3, 2, 3))
def ruby_rock(g): g.where(0, 0, 0, 6, 6, 6, lambda X, Y, Z: np.hypot(X - 3, Z - 3) + Y * .6 + g.noise(X * 3 + Y, Z * 3, 4) < 4, 'margin_paper'); g.where(0, 0, 0, 6, 6, 6, lambda X, Y, Z: ((X * 2 + Y * 3 + Z) % 9 < 1.2) & (g.a[X, Y, Z] > 1), 'rough_ruby_ore')


# --- ten big lamps, one for each world you have saved --------------------------------------------------------------------
LAMPS = ['buried_sun', 'last_migration', 'sleeping_kingdom', 'bone_orchard', 'borrowed_moon', 'seventh_expedition', 'false_heaven', 'museum', 'workshop', 'firstmark']
GROUND = dict(buried_sun='polished_basalt', last_migration='coarse_dirt', sleeping_kingdom='mossy_cobblestone', bone_orchard='moss_block', borrowed_moon='green_wool', seventh_expedition='spruce_planks', false_heaven='smooth_quartz', museum='polished_andesite', workshop='oak_planks', firstmark='grass_block')
F_ = lambda k, f=S_: face(f'waiting_{k}', f)
LIT = 'yellow_stained_glass'


def cottage(p, x, z, wall, roof, lit=True, w=2):
    for i in range(-w, w + 1):
        for j in range(3): p(x + i, j, z, wall)
        p(x + i, 3, z, f'{roof}_stairs[facing=north]'); p(x + i, 4, z - 1, f'{roof}_slab[type=bottom]')
    p(x, 0, z, 'oak_door[facing=north,half=lower]'); p(x, 1, z, 'oak_door[facing=north,half=upper]'); p(x - w + 1 if w > 1 else x - 1, 1, z, LIT if lit else 'gray_stained_glass'); p(x + w - 1 if w > 1 else x + 1, 1, z, LIT if lit else 'gray_stained_glass')


def scene(ns, p):
    """p(x, y, z, material): the middle of the floor is 0,0,0, south faces the walk."""
    many = lambda cells, m: [p(*c, m) for c in cells]; row = lambda xs, y, z, m: [p(x, y, z, m) for x in xs]
    if ns == 'buried_sun':
        cottage(p, -3, -3, 'deepslate_bricks', 'deepslate_tile', True, 1); cottage(p, 3, -3, 'mud_bricks', 'deepslate_tile', True, 1)
        many([(-5, 0, 0), (0, 0, -2), (5, 0, 0), (-5, 1, 0), (5, 1, 0), (0, 1, -2)], 'deepslate_brick_wall'); many([(-5, 2, 0), (5, 2, 0), (0, 2, -2)], 'hall_light'); [p(1, y, 2, 'waxed_copper_block') for y in range(6)]; p(0, 0, 2, F_('e', E_))
    if ns == 'last_migration':
        for k, x in enumerate((-5, -3, -1, 1)): p(x, 0, 0, 'packed_mud'); p(x, 1, 0, F_('ahdc'[k], E_)); p(x, 0, 1, 'oak_fence'); p(x, 1, 1, 'lantern')
        [p(4, y, -2, 'cobblestone') for y in range(5)]; p(4, 5, -2, 'hall_light')
    if ns == 'sleeping_kingdom':
        [p(x, y, -4, 'purple_terracotta') for x in range(-4, 5) for y in range(6)]; [p(x, y, -4, LIT) for x in (-1, 0, 1) for y in range(1, 5)]; p(0, 0, -2, face('visitor_chair', N)); p(1, 0, -2, 'white_wool'); p(1, 1, -2, 'white_carpet'); p(-2, 0, -2, CANDLES)
    ribs = lambda: [p(sx * round(5 * math.cos(b)), round(6 * math.sin(b)), z, 'bone_block') for z in (-3, 0, 3) for sx in (-1, 1) for b in np.linspace(.05, 1.25, 12)]
    if ns == 'bone_orchard':
        ribs(); many([(x, 5, z) for x in range(-2, 3) for z in (-3, -1, 1, 3)] + [(-4, 5, 0), (4, 5, 0)], 'flowering_azalea_leaves[persistent=true]'); p(0, 0, 1, 'cauldron'); p(1, 0, 1, 'barrel[facing=up]'); p(1, 1, 1, F_('e', W_)); p(-1, 0, 1, 'lantern')
    if ns == 'borrowed_moon':
        [p(x, 0, z, 'lime_wool') for x in (0, 1, 2) for z in (-1, 0, 1)]; p(1, 1, 0, 'white_wool'); p(2, 1, 0, 'black_wool'); p(3, 1, 0, 'white_wool'); p(3, 2, 0, 'brown_wool'); p(-3, 0, -2, 'gray_wool'); p(-3, 0, 2, F_('h', E_)); p(-1, 0, 3, 'lantern')
    if ns == 'seventh_expedition':
        flags = ('red', 'yellow', 'green', 'blue', 'white', 'black'); ring6 = [(round(4 * math.cos(k * 1.047)), round(4 * math.sin(k * 1.047))) for k in range(6)]
        [(p(x, 0, z, F_('cfacfa'[k], toward(-x, -z))), p(round(x * .6), 0, round(z * .6), 'iron_trapdoor[facing=%s,open=true,half=bottom]' % toward(-x, -z))) for k, (x, z) in enumerate(ring6)]; p(0, 0, 0, 'iron_block'); p(0, 1, 0, 'hall_light')
    if ns == 'false_heaven':
        [p(x, y, -4, 'smooth_quartz') for x in range(-4, 5) for y in range(5)]; many([(-2, 2, -4), (2, 2, -4)], LIT)
        [p(x, y, -3, 'scaffolding[distance=0]') for x in (-4, -3, 3, 4) for y in range(4)]; p(0, 0, 0, F_('b')); row((-1, 1, 2), 0, 1, 'white_carpet'); p(2, 0, -1, 'lantern')
    if ns == 'museum':
        [p(x, y, -4, 'light_blue_terracotta') for x in range(-4, 5) for y in range(6)]
        row((-1, 0, 1), 0, 1, 'dark_oak_slab[type=top]'); p(1, 1, 1, 'lantern'); p(-1, 1, 1, 'petition_heap'); p(0, 0, 0, F_('c')); [p(x, 0, -3, 'glass') for x in (-3, 3)]
    if ns == 'workshop':
        [p(x, y, -3, 'spruce_planks') for x in range(-3, 4) for y in range(5)]; many([(0, 0, -3)], 'dark_oak_door[facing=north,half=lower]'); many([(0, 1, -3)], 'dark_oak_door[facing=north,half=upper]')
        p(2, 2, -2, 'lantern'); p(1, 1, -2, 'air')
        many([(-2, 1, -3), (2, 1, -3), (2, 3, -3), (-2, 3, -3)], 'chalk_line'); p(0, 0, 0, F_('e', N)); p(-2, 0, 0, 'lantern')
    if ns == 'firstmark':
        [p(0, -1, z, 'dirt_path') for z in range(-6, 7)]; [p(1, -1, z, 'dirt_path') for z in range(-6, 7)]
        row((-3, -2, -1, 2, 3, 4), 0, 0, 'oak_fence'); row((0, 1), 0, 0, 'oak_fence_gate[facing=south]'); p(-1, 1, 0, 'lantern')
        cottage(p, 4, -3, 'white_terracotta', 'dark_oak', True, 1)


GLOBE = dict(buried_sun='orange', last_migration='light_gray', sleeping_kingdom='blue', bone_orchard='lime', borrowed_moon='white', seventh_expedition='yellow', false_heaven='pink', museum='light_blue', workshop='brown', firstmark='red')


def lamp(ns):
    """One world you have saved, in a glass globe."""
    def draw(g):
        c, y0 = 11, 11; R = 9; g.box(0, 0, 0, 22, 38, 22, 'air')
        q = lambda X, Y, Z: np.sqrt((X - c) ** 2 + (Y - y0) ** 2 + (Z - c) ** 2)
        g.where(0, 0, 0, 22, 22, 22, lambda X, Y, Z: (q(X, Y, Z) <= R + .3) & (q(X, Y, Z) > R - .8), 'glass')
        ribs = lambda X, Y, Z: (q(X, Y, Z) <= R + .3) & (q(X, Y, Z) > R - .8) & ((abs(X - c) == abs(Z - c)) | ((abs(X - c) < 1) | (abs(Z - c) < 1)) & (Y > y0 + 4))
        g.where(0, y0 - 3, 0, 22, 22, 22, lambda X, Y, Z: ribs(X, Y, Z), 'gilt_moulding')
        f = y0 - 4; g.where(0, 0, 0, 22, f, 22, lambda X, Y, Z: q(X, Y, Z) <= R - .8, 'packed_mud'); g.where(0, f, 0, 22, f, 22, lambda X, Y, Z: q(X, Y, Z) <= R - .8, GROUND[ns])
        scene(ns, lambda x, y, z, m: g.set(c + x, f + 1 + y, c + z, m) if x * x + (y + f + 1 - y0) ** 2 + z * z <= (R - 1) ** 2 else None)
        for a, b in ((4, 4), (-4, 4), (4, -4), (-4, -4)): g.light(c + a, y0 + 2, c + b, 15)
        g.light(c, y0 + 4, c, 15); g.light(c, y0 - 2, c + 5, 14); g.ring(c, f - 1, c, R - .6, 'gilt_moulding'); g.cyl(c, y0 - math.ceil(R), c, 3, 1, 'gilt_moulding')
        # the flame, and the light that comes out of it: this is what one sees from the stone of the arrival
        fire = 2.2; g.sphere(c, y0 + R - fire - 2, c, fire, 'shroomlight')
        g.ring(c, y0, c, R + .4, 'hall_light', axis='z'); g.where(0, 0, c, 22, 22, c, lambda X, Y, Z: (abs(q(X, Y, Z) - R - .4) < .8) & ((X + Y) % 3 > 0), f'{GLOBE[ns]}_stained_glass')
        top = y0 + math.ceil(R); g.cyl(c, top, c, 3, 2, 'gilt_moulding'); g.box(c, top + 2, c, c, 38, c, 'chain')
    return draw


for ns in LAMPS: build(f'lamp_{ns}', size=(23, 39, 23), base=(11, 0, 11))(lamp(ns))
LAMP_AT = [(x, y) for y in (65, 11) for x in (-48, -24, 0, 24, 48)]


# --- where everything stands ---------------------------------------------------------------------------------------------
NAMES = dict(buried_sun='The Buried Sun', last_migration='The Walking Town', sleeping_kingdom='The Dream Kingdom', bone_orchard="The Giant's Bones", borrowed_moon='The Moon', seventh_expedition='The Battlefield', false_heaven='The Sky City', museum='The Clock Museum', workshop='The Workshop', firstmark='The Overworld')
site('gatehouse', 'The Palace Gate', 0, y='surface', icon='gate', safe=True, known=True, hint='Safe. Forge, kitchen and garden beds.')
stand('chair_hall', 'The Throne Hall', icon='throne', known=True, pad=0, hint='The empty throne stands at the top of the long stair.')
for i, ns in enumerate(LAMPS): x, y = LAMP_AT[i]; site(f'lamp_{ns}', f'Lamp: {NAMES[ns]}', 0, at=(x, TZ * -1 + 25), y=150, rise=SEAT + y - TG, pad=0, icon='lamp', hint='A lamp as big as a house', safe=True, id=f'lamp_{ns}')
site('garden', 'The Palace Garden', 0, at=(150, -20), icon='tree', known=True, hint='A pond with two kinds of fish, Dock Leaves, and geese.')

spread('puppet_theatre', ['puppet_theatre'], zones=['palace_hills']); spread('coach_house', ['coach_house'], zones=['old_roads'])
spread('dark_valley', ['poppy_hollow'], zones=['dark_valley']); spread('paper_land', ['ruby_hill'], zones=['paper_land'])
goods('coach_house', heaps={'empty_throne:coach_handle': 12}); goods('puppet_theatre', heaps={'empty_throne:old_costume': 10})
