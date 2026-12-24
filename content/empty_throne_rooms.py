"""The three courts of the Royal Palace, room by room: the Court of Sky (cold), the Court of Roads (doors), the Court of Night (beds and lamps).
worlds/EmptyThrone.java lights the lamp over every real door of the Court of Roads (the block in the middle above a door place). own:chair and own:door are for the fight of the Tired King."""
import math
import numpy as np
from wk import *
from rooms import *
from empty_throne_builds import BRICK, STONE, CREAM, CANDLES, CRACKED, N, S_, E_, W_, face, candelabra, cabinet, skin, spike, drape

CORNERS = ((3, 3), (11, 3), (3, 11), (11, 11))
rnd = lambda X, Y, Z: np.abs(np.sin(X * 12.9898 + Y * 78.233 + Z * 37.719) * 43758.5453) % 1


def cells(g): X, _, Z = g.size; return [(x, z) for x in range(0, X, 15) for z in range(0, Z, 15)]


def sides(g):
    """Every 15 blocks of outer wall: a function (u, y, k) -> cell, u along the wall, k blocks into the room."""
    X, _, Z = g.size
    for x in range(0, X, 15): yield (lambda u, y, k=0, x=x: (x + u, y, k)); yield (lambda u, y, k=0, x=x: (x + u, y, Z - 1 - k))
    for z in range(0, Z, 15): yield (lambda u, y, k=0, z=z: (k, y, z + u)); yield (lambda u, y, k=0, z=z: (X - 1 - k, y, z + u))


def bar(g, s, u0, y0, u1, y1, m, k=0): a, b = s(u0, y0, k), s(u1, y1, k); g.box(*map(min, a, b), *map(max, a, b), m)


def shell(g, wall, floor, post, trim, roof, dado=None, windows=True, top=None):
    """Closed walls with pillars, a golden frame around every place where a door may come, windows that stay dark until the rulers are beaten."""
    X, H, Z = g.size; top = top or H - 1; g.box(0, 0, 0, X - 1, 0, Z - 1, floor); g.walls(0, 1, 0, X - 1, top, Z - 1, wall); g.box(1, top, 1, X - 2, top, Z - 2, roof)
    if dado: g.walls(0, 1, 0, X - 1, 1, Z - 1, dado)
    for s in sides(g):
        for u in (0, 14): bar(g, s, u, 1, u, top, post)
        for f in range(0, top, 8):
            bar(g, s, 5, f + 1, 9, f + 4, trim); bar(g, s, 6, f + 1, 8, f + 3, wall)
            if f: bar(g, s, 1, f, 13, f, trim)
            if windows:
                for u in (2, 11): bar(g, s, u, f + 2, u + 1, f + 5, 'dark_window'); bar(g, s, u, f + 6, u + 1, f + 6, trim)


def lights(g, at=CORNERS, y=None, lamp='hall_light', drop=0):
    y = y or g.size[1] - 2
    for x, z in cells(g):
        for a, b in at:
            if drop: g.box(x + a, y - drop + 1, z + b, x + a, y, z + b, 'chain')
            g.set(x + a, y - drop, z + b, lamp)


def foes(g, *who):
    for id, x, z, *y in who: g.mark(x, y[0] if y else 1, z, f'foe:{id}')


def chests(g, *at):
    for p in at: g.mark(*p, 'chest')


def carpet(g, along='z', m='wine_carpet'):
    X, _, Z = g.size
    for i, c in cells(g):
        if along in 'zb': g.box(i + 6, 0, 0, i + 8, 0, Z - 1, 'wine_cloth')
        if along in 'xb': g.box(0, 0, c + 6, X - 1, 0, c + 8, 'wine_cloth')


# ======================================================================================================================
# The Court of Sky: high white halls, blue glass, snow. Every room has a fireplace one can light.
# ======================================================================================================================
WHITE = mix(('ledger_brick', 7), ('calcite', 2), ('packed_ice', 1))
SNOWY = mix(('smooth_quartz', 5), ('snow_block', 2), ('cold_hearthstone', 2))


def sky(g, floor=SNOWY, lamp=True, snow=True, **k):
    shell(g, WHITE, floor, 'quartz_pillar', 'gilt_moulding', 'calcite', dado='cold_hearthstone', **k)
    if lamp: lights(g, ((3, 3), (11, 11)) if g.size[1] < 9 else CORNERS, drop=0 if g.size[1] < 9 else 4)
    if snow:
        for x, z in cells(g):
            for a, b, h in ((1, 1, 5), (2, 1, 3), (1, 2, 2), (13, 13, 6), (12, 13, 3), (13, 12, 2)): g.soft(x + a, 1, z + b, f'snow[layers={h}]')
            for a, b, h in ((1, 13, 3), (13, 1, 2), (4, 1, 1), (10, 13, 1)): g.box(x + a, g.size[1] - 1 - h, z + b, x + a, g.size[1] - 2, z + b, 'packed_ice')


def hearth(g, x, z, f, h=6):
    """A cold fireplace with a chimney. (x, z) is the fire, f the side it opens to."""
    dx, dz = {N: (0, 1), S_: (0, -1), E_: (-1, 0), W_: (1, 0)}[f]; a, b = (1, 0) if dz else (0, 1); X, _, Z = g.size
    for s in (-1, 1): g.box(x + a * s, 1, z + b * s, x + a * s, 3, z + b * s, 'cold_hearthstone')
    g.box(x - a, 4, z - b, x + a, 4, z + b, 'gilt_moulding'); g.box(x, 2, z, x, h, z, STONE); g.set(x, 2, z, 'air'); g.box(x, 3, z, x, h, z, STONE)
    if 0 < x + dx < X - 1 and 0 < z + dz < Z - 1: g.box(x + dx, 1, z + dz, x + dx, h, z + dz, STONE)
    g.set(x, 1, z, face('cold_fire', f))


def ice_statue(g, x, z, m='gilt_moulding'): g.set(x, 1, z, 'cold_hearthstone'); g.box(x, 2, z, x, 3, z, m); g.set(x, 4, z, 'packed_ice')


@room('court_sky', 'front_hall', kind='entrance')
def f(g):
    """A long mirror of ice, coats nobody came back for."""
    sky(g); carpet(g, 'z'); [g.set(x, 1, z, 'hat_stand') for x, z in ((3, 2), (11, 2), (2, 11), (12, 4))]; hearth(g, 1, 7 - 3, E_); hearth(g, 13, 10, W_)


@room('court_sky', 'long_gallery', cells=(2, 1))
def f(g):
    """Pictures of the old kings. The frost has painted over them."""
    sky(g); carpet(g, 'x'); S = list(sides(g))
    for s, c in zip(S[:4], ('blue', 'red', 'green', 'purple')): bar(g, s, 12, 2, 14, 5, 'gilt_moulding', 1); bar(g, s, 13, 3, 13, 4, f'{c}_terracotta', 1)
    for x in (4, 25): hearth(g, x, 1, S_)
    for x in (10, 19): g.set(x, 1, 12, face('visitor_chair', N)); g.set(x + 1, 1, 12, face('visitor_chair', N))
    foes(g, ('stair_sweep', 9, 7), ('stair_sweep', 20, 7), ('kneeler', 15, 11), ('candlecrab', 15, 4))


@room('court_sky', 'broom_room')
def f(g):
    """Where the brooms sleep. They are awake."""
    sky(g, snow=False); hearth(g, 1, 4, E_)
    for i, x in enumerate(range(2, 13, 2)):
        if x not in (6, 8): g.set(x, 1, 1, 'gilt_moulding_wall'); g.set(x, 2, 1, 'oak_fence'); g.set(x, 3, 1, 'oak_fence'); g.set(x, 1, 13, 'hay_block' if i % 2 else 'barrel[facing=up]')
    for x, z in ((5, 5), (9, 9), (4, 10), (10, 4)): g.set(x, 1, z, 'snow[layers=4]'); g.set(x, 1, z + 1, 'snow[layers=2]')
    foes(g, ('stair_sweep', 4, 7), ('stair_sweep', 7, 9), ('stair_sweep', 10, 7))


@room('court_sky', 'statue_hall', cells=(1, 2))
def f(g):
    """Two rows of golden knights on one knee. Some only pretend to be statues."""
    sky(g); carpet(g, 'z')
    for z in (4, 10, 19, 25):
        for x in (3, 11): (x + z) % 4 and ice_statue(g, x, z)
    hearth(g, 13, 14, W_); hearth(g, 1, 15, E_); foes(g, ('kneeler', 3, 13), ('kneeler', 11, 17), ('kneeler', 7, 22), ('candlecrab', 7, 9))


@room('court_sky', 'broken_window')
def f(g):
    """The big window broke, and the winter came in."""
    sky(g); g.where(1, 1, 1, 13, 4, 13, lambda X, Y, Z: Y < 4.8 - np.hypot(X - 13, Z - 1) * 1.05, 'snow_block'); g.box(10, 2, 0, 13, 5, 0, 'light_blue_stained_glass')
    for x, z in ((11, 4), (9, 2)): g.set(x, 1, z, 'snow[layers=5]')
    hearth(g, 3, 13, N); foes(g, ('stair_sweep', 4, 9), ('kneeler', 9, 10), ('candlecrab', 6, 4))


@room('court_sky', 'ball_room', cells=(2, 2), tall=True)
def f(g):
    """The biggest hall of the palace. The chandeliers wait for you up there."""
    sky(g, floor=None, lamp=False); g.floor(0, 0, 0, 29, 29, 'smooth_quartz', border='gilt_moulding', checker='cold_hearthstone'); g.disc(15, 0, 15, 5, 'packed_ice'); g.ring(15, 0, 15, 6, 'gilt_moulding')
    for x, z in ((8, 8), (21, 8), (8, 21), (21, 21)):
        g.cyl(x, 1, z, 1, 14, 'quartz_pillar'); g.ring(x, 1, z, 2, 'gilt_moulding_slab[type=bottom]')
        g.box(x, 5, z + (2 if z < 15 else -2), x, 5, z + (2 if z < 15 else -2), 'hall_light')
    g.box(15, 11, 15, 15, 14, 15, 'chain'); g.ring(15, 10, 15, 3, 'gilt_moulding'); g.box(12, 10, 15, 18, 10, 15, 'gilt_moulding'); g.box(15, 10, 12, 15, 10, 18, 'gilt_moulding'); [g.set(15 + a, 11, 15 + b, 'hall_light') for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3))]
    hearth(g, 15, 1, S_, 12); hearth(g, 14, 28, N, 12); [drape(g, x, 14, z, 8, 1, 'green_baize', facing=f, seal=False) for x, z, f in ((4, 1, S_), (25, 1, S_), (4, 28, N), (25, 28, N))]
    foes(g, ('candlecrab', 11, 11), ('candlecrab', 19, 11), ('candlecrab', 15, 20), ('stair_sweep', 6, 15), ('stair_sweep', 24, 15), ('kneeler', 20, 24))


@room('court_sky', 'plate_store', kind='treasure', doors='NES')
def f(g):
    """The Stone King breaks a plate each time he takes a step."""
    sky(g, snow=False)
    for y in (2, 4): g.box(1, y, 2, 1, y, 12, 'waxed_parquet_slab[type=top]'); [g.set(1, y + 1, z, ('white_candle[candles=4]', 'flower_pot', 'heavy_weighted_pressure_plate')[z % 3]) for z in range(2, 13)]
    for x, z in ((4, 4), (9, 3), (5, 10), (10, 9), (8, 12)): g.set(x, 1, z, 'white_carpet' if (x + z) % 2 else 'light_weighted_pressure_plate')
    hearth(g, 11, 13, N); chests(g, (3, 1, 2), (3, 1, 12), (13, 1, 3)); foes(g, ('kneeler', 5, 7), ('stair_sweep', 9, 9))


@room('court_sky', 'glass_shop', kind='treasure', doors='NSW')
def f(g):
    """Here they made the round rose windows. One is still on the wall."""
    sky(g); X, Y = np.meshgrid(np.arange(1, 14), np.arange(1, 7), indexing='ij')
    g.where(13, 1, 4, 13, 6, 10, lambda X, Y, Z: np.hypot(Y - 3.5, Z - 7) < 3.4, 'gilt_moulding'); g.where(13, 1, 4, 13, 6, 10, lambda X, Y, Z: (np.hypot(Y - 3.5, Z - 7) < 2.6) & (abs(np.sin(np.arctan2(Y - 3.5, Z - 7) * 3)) > .3), 'round_window')
    g.box(3, 1, 11, 5, 1, 11, 'smooth_stone'); g.set(3, 2, 11, 'red_stained_glass_pane'); g.set(5, 2, 11, 'orange_stained_glass_pane'); g.set(2, 1, 3, 'blast_furnace[facing=south]'); hearth(g, 4, 1, S_)
    chests(g, (12, 1, 2), (12, 1, 12), (2, 1, 12)); foes(g, ('candlecrab', 9, 5), ('stair_sweep', 9, 10))


@room('court_sky', 'thin_ice', cells=(2, 1), kind='trap', doors='E0 W0')
def f(g):
    """A garden pond that came in with the frost: soft snow lies in the holes. The clear ice carries you."""
    sky(g); g.box(4, 0, 2, 25, 0, 12, 'packed_ice'); g.box(4, 1, 2, 25, 1, 12, 'powder_snow')
    path = [(3, 7), (7, 7), (7, 4), (12, 4), (12, 10), (17, 10), (17, 5), (22, 5), (22, 7), (26, 7)]
    for (a, b), (c, d) in zip(path, path[1:]): g.box(min(a, c), 1, min(b, d), max(a, c) + 1, 1, max(b, d) + 1, 'light_blue_stained_glass')
    for x, f in ((2, 'east'), (27, 'west')): g.box(x, 1, 6, x, 1, 9, f'cold_hearthstone_stairs[facing={f}]')
    g.box(10, 1, 12, 10, 1, 13, 'cold_hearthstone'); g.box(19, 1, 1, 19, 1, 4, 'cold_hearthstone'); g.box(12, 1, 10, 12, 1, 11, 'light_blue_stained_glass'); g.box(10, 1, 11, 12, 1, 11, 'light_blue_stained_glass')
    chests(g, (10, 2, 13), (19, 2, 1)); hearth(g, 2, 1, S_); hearth(g, 27, 13, N); foes(g, ('candlecrab', 15, 7, 2), ('stair_sweep', 27, 4))


@room('court_sky', 'warm_corner', kind='rest', doors='NEW')
def f(g):
    """The only fire that never went out. Somebody left soup bowls here."""
    sky(g, floor='waxed_parquet', snow=False); g.rug(4, 1, 5, 10, 10, 'red', 'orange'); hearth(g, 7, 13, N); g.set(7, 1, 13, face('lit_fire', N))
    for x, f in ((4, E_), (10, W_)): g.set(x, 1, 11, face('visitor_chair', f))
    g.table(11, 1, 3, 2, 1, 'dark_oak'); g.set(2, 1, 12, 'hat_stand'); g.set(2, 1, 3, face('ward_bed_empty', N)); chests(g, (12, 1, 12))


@room('court_sky', 'frozen_kitchen')
def f(g):
    """The soup froze while it was still on the fire."""
    sky(g, floor='cold_hearthstone'); g.box(5, 1, 5, 9, 1, 5, 'waxed_parquet'); g.box(5, 1, 9, 9, 1, 9, 'waxed_parquet'); [g.set(x, 2, z, m) for x, z, m in ((5, 5, 'packed_ice'), (7, 5, 'cake'), (9, 9, 'packed_ice'), (6, 9, 'potted_dandelion'))]
    for x in (2, 4, 10, 12): g.set(x, 1, 1, 'furnace[facing=south]'); g.set(x, 2, 1, 'packed_ice')
    g.set(2, 1, 12, 'cauldron'); g.set(3, 1, 13, 'barrel[facing=up]'); hearth(g, 13, 10, W_); foes(g, ('stair_sweep', 3, 8), ('kneeler', 11, 8), ('candlecrab', 7, 7))


@room('court_sky', 'music_room')
def f(g):
    """A grand piano with a lid of snow."""
    sky(g); g.box(4, 1, 4, 8, 1, 5, 'black_terracotta'); g.box(4, 2, 4, 8, 2, 4, 'black_terracotta'); g.box(4, 2, 5, 8, 2, 5, 'smooth_quartz_slab[type=bottom]'); g.box(4, 3, 4, 8, 3, 4, 'snow[layers=3]'); g.set(6, 1, 7, face('visitor_chair', S_))
    for x in (3, 5, 9, 11): g.set(x, 1, 11, face('visitor_chair', N))
    hearth(g, 1, 10, E_); foes(g, ('candlecrab', 11, 5), ('stair_sweep', 10, 9), ('stair_sweep', 4, 9))


@room('court_sky', 'white_stairs', kind='stair', cells=(1, 2), doors='S0 E1 W1', up='N0 E0 W0')
def f(g):
    """A white stair, seven wide, with a red carpet and lamps of gold."""
    sky(g, lamp=False, snow=False); g.box(1, 1, 1, 13, 7, 9, STONE); g.box(1, 8, 1, 13, 8, 9, SNOWY); g.box(1, 1, 10, 2, 8, 19, STONE); g.box(12, 1, 10, 13, 8, 19, STONE)
    for k in range(16):
        z, y = 25 - k, 1 + k // 2; g.box(3, 1, z, 11, y, z, STONE)
        for x in range(3, 12): m = 'wine_cloth' if abs(x - 7) < 2 else 'gilt_moulding' if abs(x - 7) == 2 else 'cold_hearthstone'; g.set(x, y, z, m if k % 2 else f'{m}_slab[type=bottom]')
    for x in (2, 12): [g.set(x, 9, z, 'gilt_moulding_wall') for z in range(10, 20)]; g.set(x, 10, 19, 'hall_light'); g.set(x, 10, 11, 'hall_light')
    g.box(2, 1, 2, 12, 4, 8, 'air'); g.box(3, 1, 9, 4, 3, 24, 'air') ; g.set(11, 1, 3, face('cold_fire', W_)); g.set(3, 4, 3, 'hall_light'); g.set(11, 4, 7, 'hall_light'); chests(g, (12, 1, 7))
    for z in range(10, 25): y = 1 + (25 - z) // 2; g.box(3, max(4, y), z, 4, max(4, y), z, 'cold_hearthstone') if y >= 4 else None
    foes(g, ('stair_sweep', 5, 5, 9), ('stair_sweep', 9, 5, 9), ('kneeler', 10, 27)); [g.set(x, 14, z, 'hall_light') for x in (3, 11) for z in (5, 24)]


@room('court_sky', 'two_thrones', cells=(3, 2), kind='miniboss', tall=True, doors='S0 S1 S2 E1 W1')
def f(g):
    """The hall of the Frost Queen and the Stone King: one throne of ice, one of stone, four cold fires."""
    sky(g, floor=None, lamp=False); g.floor(0, 0, 0, 44, 29, 'smooth_quartz', border='gilt_moulding', checker='cold_hearthstone'); g.box(20, 0, 5, 24, 0, 28, 'wine_cloth')
    g.box(14, 1, 1, 30, 1, 4, 'cold_hearthstone'); g.box(14, 1, 5, 30, 1, 5, 'cold_hearthstone_stairs[facing=north]')
    for x, m in ((18, 'packed_ice'), (26, 'cold_hearthstone')): g.box(x - 1, 2, 2, x + 1, 2, 3, m); g.box(x - 1, 3, 1, x + 1, 7, 1, m); g.set(x, 8, 1, 'gilt_moulding'); [g.set(x + s, 3, 3, m) for s in (-1, 1)]
    for x in (7, 37):
        for z in (9, 20): g.cyl(x, 1, z, 1.5, 14, 'quartz_pillar'); g.ring(x, 7, z, 2, 'gilt_moulding'); g.set(x + (3 if x < 22 else -3), 6, z, 'hall_light')
    for x, z, f in ((4, 1, S_), (40, 1, S_), (1, 11, E_), (43, 11, W_)): hearth(g, x, z, f, 12)
    for x in (15, 22, 29): g.box(x, 10, 15, x, 14, 15, 'chain'); g.ring(x, 9, 15, 1, 'gilt_moulding'); g.set(x, 9, 15, 'hall_light')
    for x in (12, 32): drape(g, x, 14, 1, 9, 2, 'green_baize', seal=False)
    g.mark(21, 1, 12, 'miniboss')


# ======================================================================================================================
# The Court of Roads: wood, green cloth, and doors, doors, doors. A burning lamp hangs over the ones that lead on.
# ======================================================================================================================
WOODY = 'green_baize'
DOORS = ('dark_oak', 'spruce', 'birch', 'oak', 'mangrove')


def roads(g, floor='waxed_parquet', lamp=True, **k):
    shell(g, WOODY, floor, 'state_timber', 'gilt_moulding', 'waxed_parquet', dado='waxed_parquet', **k)
    for s in sides(g):
        for f in range(0, g.size[1] - 1, 8): g.set(*s(7, f + 4), 'hall_light_out'); bar(g, s, 6, f + 1, 8, f + 3, 'wine_cloth')   # a curtain where no door comes
    if lamp: lights(g, ((4, 4), (10, 10)) if g.size[1] < 9 else CORNERS, drop=1 if g.size[1] < 9 else 5)


def fake(g, x, z, f, i=0, y=1):
    """A door in a frame that leads nowhere. (x, z) is the door, the wall is behind it."""
    a, b = (1, 0) if f in (N, S_) else (0, 1); c, d = {N: (0, 1), S_: (0, -1), E_: (-1, 0), W_: (1, 0)}[f]; g.box(x + c - a, y, z + d - b, x + c + a, y + 6, z + d + b, WOODY)
    [g.box(x + a * s, y, z + b * s, x + a * s, y + 2, z + b * s, 'gilt_moulding') for s in (-1, 1)]; g.set(x, y + 2, z, 'hall_light_out'); g.door(x, y, z, DOORS[i % 5], f)


@room('court_roads', 'porters_lodge', kind='entrance')
def f(g):
    """The porter is out. His bell and all his keys are here."""
    roads(g); carpet(g, 'b'); g.box(10, 1, 3, 13, 1, 3, 'state_timber'); g.set(11, 2, 3, face('desk_bell', S_)); g.set(12, 1, 1, face('visitor_chair', S_)); [g.set(x, 1, 12, 'hat_stand') for x in (2, 12)]; fake(g, 3, 1, S_, 1); g.set(2, 1, 5, 'petition_heap')


@room('court_roads', 'door_hall', cells=(2, 1))
def f(g):
    """Twelve doors, and most of them open on a wall."""
    roads(g); carpet(g, 'x')
    for i, x in enumerate((3, 11, 18, 26)): fake(g, x, 1, S_, i); fake(g, x, 13, N, i + 2)
    foes(g, ('doorward', 15, 3), ('doorward', 14, 11), ('errand', 8, 7), ('errand', 22, 7))


@room('court_roads', 'key_room', kind='treasure', doors='NEW')
def f(g):
    """A key for every door of the palace. None has a name on it."""
    roads(g)
    for x in range(1, 14): g.set(x, 5, 13, 'chain'); g.set(x, 4, 13, 'lightning_rod[facing=down]') if x % 2 else g.set(x, 4, 13, 'chain')
    g.box(3, 1, 13, 11, 1, 13, 'state_timber'); [g.set(x, 2, 13, m) for x, m in ((4, 'lantern'), (7, 'gilt_moulding'), (10, 'petition_heap'))]; g.table(6, 1, 6, 3, 1, 'dark_oak')
    chests(g, (2, 1, 13), (12, 1, 13), (2, 1, 2)); foes(g, ('doorward', 7, 10), ('errand', 11, 5))


@room('court_roads', 'cloak_room', cells=(1, 2))
def f(g):
    """Rows of red cloaks. One of them turns around."""
    roads(g)
    for z in (4, 10, 18, 24):
        for x in (2, 3, 4, 10, 11, 12): g.set(x, 1, z, 'hat_stand') if (x + z) % 3 else (g.set(x, 1, z, 'wine_cloth_wall'), g.set(x, 2, z, 'wine_cloth'))
    fake(g, 1, 13, E_, 0); fake(g, 13, 16, W_, 3); foes(g, ('train', 4, 7), ('train', 10, 14), ('train', 5, 21), ('errand', 7, 26))


@room('court_roads', 'post_room')
def f(g):
    """All letters of the palace come here. None ever leaves."""
    roads(g)
    for i, x in enumerate((2, 4, 10, 12)): g.set(x, 1, 1, face(f'post_door_{i}', S_)); g.set(x, 1, 13, face(f'post_door_{3 - i}', N))
    for x, z in ((3, 5), (4, 5), (4, 6), (10, 9), (11, 9), (11, 10), (3, 10), (11, 4)): g.set(x, 1, z, 'petition_heap')
    g.box(6, 1, 7, 8, 1, 7, 'state_timber'); g.set(7, 2, 7, face('desk_bell', S_)); foes(g, ('errand', 3, 7), ('errand', 11, 7), ('errand', 7, 10))


@room('court_roads', 'cupboards', kind='trap')
def f(g):
    """Small rooms behind doors. In one sits a chest, in the others stands a Walking Door."""
    roads(g)
    for i, (x0, z0) in enumerate(((1, 1), (10, 1), (1, 10), (10, 10))):
        g.walls(x0 - 1, 1, z0 - 1, x0 + 4, 6, z0 + 4, 'waxed_parquet'); g.box(x0, 1, z0, x0 + 3, 6, z0 + 3, 'air'); d = (x0 + 1, 4 if z0 < 5 else 9); d = (x0 + 1, z0 + 4 if z0 < 5 else z0 - 1); g.door(d[0], 1, d[1], DOORS[i], S_ if z0 < 5 else N); g.set(d[0], 3, d[1], 'hall_light_out'); g.set(x0 + 2, 6, z0 + 2, 'hall_light')
    chests(g, (2, 1, 1), (12, 1, 13)); foes(g, ('doorward', 11, 2), ('doorward', 2, 12), ('errand', 7, 5))


@room('court_roads', 'waiting_room', kind='rest', doors='SEW')
def f(g):
    """Please take a seat."""
    roads(g); [g.set(x, 1, 1, face('visitor_chair', S_)) for x in (2, 3, 4, 5, 9, 10, 11, 12)]; g.rug(4, 1, 4, 10, 10, 'green', 'yellow'); g.table(6, 1, 6, 2, 1, 'dark_oak', chairs=False); g.set(12, 1, 12, 'hat_stand'); g.stove(3, 1, 13, N, 'cold_hearthstone', 5); chests(g, (12, 1, 3))


@room('court_roads', 'silver_pantry', kind='treasure', doors='NSW')
def f(g):
    """Trays, trays, trays. Somebody polished them all."""
    roads(g)
    for y in (2, 4):
        for x0, z0, x1, z1 in ((13, 2, 13, 12), (10, 1, 13, 1), (10, 13, 13, 13)): g.box(x0, y, z0, x1, y, z1, 'state_timber_slab[type=top]')
        [g.set(13, y + 1, z, 'heavy_weighted_pressure_plate') for z in range(2, 13)]
    g.box(5, 1, 6, 8, 1, 8, 'state_timber'); [g.set(x, 2, z, 'light_weighted_pressure_plate') for x in (5, 7) for z in (6, 8)]; g.set(6, 2, 7, 'lantern')
    chests(g, (12, 1, 3), (12, 1, 11), (2, 1, 2)); foes(g, ('errand', 4, 4), ('errand', 10, 9), ('train', 4, 10))


@room('court_roads', 'round_door')
def f(g):
    """A door that turns, in the middle of nothing. Whoever goes in comes out."""
    roads(g); g.cyl(7, 0, 7, 4, 1, 'gilt_moulding'); g.cyl(7, 0, 7, 3, 1, 'wine_cloth'); g.box(7, 1, 7, 7, 5, 7, 'gilt_moulding'); [g.box(7 + a, 1, 7 + b, 7 + 2 * a, 4, 7 + 2 * b, 'ward_glass') for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]; g.disc(7, 5, 7, 3, 'gilt_moulding'); g.set(7, 6, 7, 'hall_light')
    fake(g, 2, 1, S_, 4); fake(g, 12, 13, N, 2); foes(g, ('doorward', 3, 7), ('errand', 11, 5), ('train', 11, 10))


@room('court_roads', 'crossroads')
def f(g):
    """Four carpets, and a post with a sign for each of them. The signs disagree."""
    roads(g); carpet(g, 'b'); g.box(7, 1, 7, 7, 5, 7, 'waxed_parquet_wall')
    for y, (a, b), w in ((4, (1, 0), 'oak'), (4, (-1, 0), 'spruce'), (3, (0, 1), 'birch'), (3, (0, -1), 'oak'), (2, (1, 0), 'birch')): g.set(7 + a, y, 7 + b, f'{w}_trapdoor[facing={ {(1, 0): E_, (-1, 0): W_, (0, 1): S_, (0, -1): N}[a, b] },open=true,half=bottom]')
    for x, z in CORNERS: g.set(x, 1, z, 'gilt_moulding'); g.set(x, 2, z, 'potted_fern')
    foes(g, ('doorward', 3, 7), ('doorward', 11, 7), ('errand', 5, 11))


@room('court_roads', 'door_maze', cells=(2, 2))
def f(g):
    """Walls, corners and doors. Not one of them is locked, not all of them help."""
    roads(g); W = 'waxed_parquet'
    for x0, z0, x1, z1 in ((10, 1, 10, 10), (19, 1, 19, 6), (1, 11, 5, 11), (10, 14, 18, 14), (24, 10, 28, 10), (19, 14, 19, 22), (10, 19, 10, 28), (1, 19, 6, 19), (24, 19, 28, 19), (14, 23, 19, 23)): g.box(x0, 1, z0, x1, 5, z1, W); g.box(x0, 6, z0, x1, 6, z1, 'gilt_moulding')
    for i, (x, z, f) in enumerate(((10, 5, E_), (19, 4, E_), (3, 11, S_), (14, 14, S_), (26, 10, S_), (19, 18, E_), (10, 24, E_), (3, 19, S_), (26, 19, S_), (16, 23, S_))): g.door(x, 1, z, DOORS[i % 5], f); g.set(x, 3, z, 'hall_light')
    chests(g, (15, 1, 16)); foes(g, ('doorward', 14, 9), ('doorward', 22, 16), ('errand', 5, 15), ('errand', 24, 4), ('train', 14, 26), ('train', 5, 5))


@room('court_roads', 'bell_passage')
def f(g):
    """Ring for a servant. The servant comes."""
    roads(g); [g.set(x, 2, 1, face('bell_pull', S_)) for x in (2, 4, 10, 12)]; [g.set(x, 2, 13, face('bell_pull', N)) for x in (2, 4, 10, 12)]; g.box(4, 1, 5, 4, 1, 9, 'state_timber'); g.box(10, 1, 5, 10, 1, 9, 'state_timber'); [g.set(x, 2, z, 'potted_dandelion') for x in (4, 10) for z in (5, 9)]
    foes(g, ('errand', 7, 4), ('errand', 7, 10), ('errand', 12, 7), ('train', 2, 7))


@room('court_roads', 'back_stairs', kind='stair')
def f(g):
    """The stairs for the servants, steep and full of doors."""
    roads(g, lamp=False); g.box(1, 8, 1, 13, 8, 13, 'waxed_parquet'); g.box(3, 8, 6, 10, 8, 8, 'air'); g.stairs(3, 1, 7, 8, 'state_timber', 'east', 3)
    for z in (5, 9): [g.set(x, 9, z, 'gilt_moulding_wall') for x in range(2, 11)]
    for z in (6, 7, 8): g.set(2, 9, z, 'gilt_moulding_wall')
    for x, z in ((3, 3), (11, 11), (11, 3), (3, 11)): g.set(x, 7, z, 'hall_light'); g.set(x, 14, z, 'hall_light')
    fake(g, 2, 13, N, 3); fake(g, 12, 1, S_, 1, 9); foes(g, ('errand', 5, 3), ('doorward', 11, 11, 9)); chests(g, (2, 1, 2))


@room('court_roads', 'hall_of_chairs', cells=(3, 2), kind='miniboss', tall=True, doors='S0 S1 S2 E1 W1')
def f(g):
    """The Tired King looks for a chair, the Loud Queen comes through every door."""
    roads(g, lamp=False); g.floor(0, 0, 0, 44, 29, 'waxed_parquet', border='gilt_moulding'); g.disc(22, 0, 14, 9, 'wine_cloth'); g.ring(22, 0, 14, 10, 'gilt_moulding')
    for x, z in ((9, 8), (35, 8), (22, 24)): g.box(x - 1, 0, z - 1, x + 1, 0, z + 1, 'gilt_moulding'); g.set(x, 1, z, face('visitor_chair', S_ if z < 15 else N)); g.mark(x, 1, z, 'own:chair')
    for i, x in enumerate((4, 11, 18, 26, 33, 40)): fake(g, x, 1, S_, i); g.mark(x, 1, 2, 'own:door'); fake(g, x, 1, S_, i + 2, 9)
    for z in (7, 17): g.mark(2, 1, z, 'own:door'); g.mark(42, 1, z, 'own:door'); fake(g, 1, z, E_, z); fake(g, 43, z, W_, z + 1)
    g.box(1, 8, 1, 43, 8, 2, 'waxed_parquet'); g.box(1, 9, 2, 43, 9, 2, 'gilt_moulding_wall')
    for x, z in ((8, 14), (36, 14), (22, 6), (15, 21), (29, 21)): g.box(x, 9, z, x, 14, z, 'chain'); g.ring(x, 8, z, 1, 'gilt_moulding'); g.set(x, 8, z, 'hall_light')
    for x in (6, 38): drape(g, x, 14, 28, 9, 2, 'wine_cloth', facing=N, seal=False)
    g.mark(21, 1, 13, 'miniboss')


# ======================================================================================================================
# The Court of Night: dark blue walls, rows of beds, few lamps. Away from the light one falls asleep.
# ======================================================================================================================
BLUEISH = mix(('ward_wall', 8), ('blue_terracotta', 1), ('night_tile', 1))


def night(g, *lamps, floor='waxed_parquet', **k):
    """lamps: the few that burn, each on a golden stand."""
    shell(g, BLUEISH, floor, 'stripped_dark_oak_log', 'gilt_moulding', 'night_tile', dado='stripped_dark_oak_log', **k)
    for x, z in lamps: stand(g, x, z)


def stand(g, x, z, h=2): g.box(x, 1, z, x, h, z, 'gilt_moulding_wall'); g.set(x, h + 1, z, 'hall_light')
def beds(g, xs, z, f, kinds=('ward_bed', 'ward_bed_b', 'ward_bed_empty')): [g.set(x, 1, z, face(kinds[(x + z) % len(kinds)], f)) for x in xs]


@room('court_night', 'night_porch', kind='entrance')
def f(g):
    """Please be quiet. Slippers stand in a row."""
    night(g, (3, 3), (11, 11)); carpet(g, 'z'); [g.set(x, 1, 12, f'{c}_carpet') for x, c in ((2, 'red'), (3, 'blue'), (4, 'green'))]; g.set(12, 1, 3, 'hat_stand'); g.set(12, 1, 5, face('visitor_chair', W_)); g.set(2, 1, 9, 'evening_poppy')


@room('court_night', 'first_ward', cells=(2, 1))
def f(g):
    """Fourteen beds, and everybody snores in the same rhythm."""
    night(g, (4, 7), (15, 4), (25, 10)); carpet(g, 'x'); beds(g, (2, 4, 10, 12, 17, 19, 25, 27), 2, S_); beds(g, (2, 4, 10, 12, 17, 19, 25, 27), 12, N)
    foes(g, ('stand_in', 10, 7), ('stand_in', 20, 7), ('candlecrab', 15, 9), ('lamp_moth', 8, 5))


@room('court_night', 'linen_room', kind='treasure', doors='NES')
def f(g):
    """Sheets up to the ceiling."""
    night(g, (5, 5), (10, 11))
    for y in (1, 3, 5): g.box(1, y, 1, 1, y, 13, 'stripped_dark_oak_log[axis=z]'); g.where(1, y + 1, 1, 1, y + 1, 13, lambda X, Y, Z: rnd(X, Y, Z) > .25, mix(('white_wool', 3), ('light_blue_wool', 1), ('blue_wool', 1)))
    g.box(3, 1, 11, 4, 2, 13, 'white_wool'); g.box(5, 1, 12, 5, 1, 13, 'light_blue_wool'); chests(g, (2, 1, 3), (2, 1, 7), (12, 1, 2)); foes(g, ('stand_in', 8, 8), ('stand_in', 11, 5), ('candlecrab', 7, 11))


@room('court_night', 'lamp_store', kind='treasure', doors='SEW')
def f(g):
    """Every lamp that went out was carried in here."""
    night(g, (3, 7), (11, 7))
    for x in range(1, 14): g.box(x, 1, 1, x, 1 + (x * 5) % 4, 1, 'hall_light_out'); x % 3 == 0 and g.box(x, 1, 2, x, 1 + x % 2, 2, 'hall_light_out')
    g.set(4, 1, 1, 'hall_light'); g.set(10, 1, 1, 'hall_light'); g.table(6, 1, 9, 2, 1, 'dark_oak'); chests(g, (2, 1, 4), (12, 1, 4), (12, 1, 12)); foes(g, ('candlecrab', 5, 11), ('lamp_moth', 7, 6), ('candlecrab', 9, 5))


@room('court_night', 'nursery')
def f(g):
    """Small beds. A puppet sits in the smallest one."""
    night(g, (7, 4), (3, 11), floor='blue_wool'); beds(g, (2, 4, 10, 12), 2, S_, ('ward_bed_empty', 'ward_bed')); g.rug(5, 1, 7, 9, 11, 'yellow', 'light_blue')
    for x, z, m in ((10, 10, 'red'), (11, 10, 'yellow'), (11, 11, 'blue'), (12, 11, 'green'), (11, 12, 'red')): g.set(x, 1, z, f'{m}_concrete')
    g.set(11, 2, 11, 'yellow_concrete'); g.set(2, 1, 12, 'jukebox'); foes(g, ('stand_in', 7, 9), ('stand_in', 11, 5), ('stand_in', 4, 6))


@room('court_night', 'dark_passage', cells=(1, 2), kind='trap')
def f(g):
    """Three lamps in a long dark passage. Run from one to the next."""
    night(g, (5, 3), (9, 14), (5, 26), windows=False, floor='night_tile'); [g.box(x, 1, z, x, 5, z + 1, 'stripped_dark_oak_log') for x, z in ((3, 8), (11, 8), (3, 20), (11, 20))]; beds(g, (2,), 9, N); beds(g, (12,), 19, S_)
    chests(g, (12, 1, 23), (2, 1, 14)); foes(g, ('stand_in', 7, 9), ('stand_in', 7, 20), ('candlecrab', 11, 15))


@room('court_night', 'reading_room')
def f(g):
    """The Book King has read all of these, twice."""
    night(g, (7, 7), (12, 12))
    for x in (1, 13): g.box(x, 1, 1, x, 5, 4, 'bookshelf'); g.box(x, 1, 10, x, 5, 13, 'bookshelf')
    for x in (3, 10): g.box(x, 1, 3, x + 1, 3, 3, 'chiseled_bookshelf[facing=south,slot_0_occupied=true,slot_4_occupied=true]'); g.box(x, 1, 11, x + 1, 3, 11, 'bookshelf')
    g.set(7, 1, 4, 'lectern[facing=south]'); [g.set(x, 1, z, 'petition_heap') for x, z in ((4, 6), (10, 8), (5, 9))]; foes(g, ('stand_in', 4, 7), ('lamp_moth', 9, 5), ('lamp_moth', 5, 9), ('candlecrab', 10, 9))


@room('court_night', 'bath_house', cells=(2, 1))
def f(g):
    """Warm water, and steam that smells of poppies."""
    night(g, (7, 3), (15, 7), (23, 11), floor='ward_wall')
    for x in (3, 20): g.box(x, 1, 4, x + 6, 1, 10, 'smooth_quartz'); g.box(x + 1, 1, 5, x + 5, 1, 9, 'water'); g.set(x + 1, 0, 5, 'sea_lantern'); g.set(x + 5, 0, 9, 'sea_lantern')
    for x in (12, 13, 17): g.set(x, 1, 1, 'white_wool'); g.set(x, 1, 13, 'light_blue_wool')
    for x, z in ((2, 2), (12, 11), (18, 2), (27, 12)): g.set(x, 1, z, 'evening_poppy')
    foes(g, ('stand_in', 12, 7), ('stand_in', 17, 7), ('candlecrab', 15, 11), ('lamp_moth', 24, 3))


@room('court_night', 'candle_chapel', tall=True)
def f(g):
    """Hundred candles under a round window with a moon in it."""
    night(g, (3, 7), (11, 7), windows=False)
    for q in (0, 14): g.where(1, 5, q, 13, 14, q, lambda X, Y, Z: np.hypot(X - 7, Y - 9.5) < 4.6, 'gilt_moulding'); g.where(1, 5, q, 13, 14, q, lambda X, Y, Z: np.hypot(X - 7, Y - 9.5) < 3.8, 'dark_window'); g.where(1, 5, q, 13, 14, q, lambda X, Y, Z: (np.hypot(X - 7, Y - 9.5) < 2.4) & (np.hypot(X - 8.4, Y - 10.2) > 2), 'hall_light')
    for x in range(2, 13):
        for z in (2, 12): x in (6, 7, 8) or g.set(x, 1, z, f'candle[candles={1 + (x * 7 + z) % 4},lit=true]')
    for x in (3, 5, 9, 11): g.set(x, 1, 9, face('visitor_chair', N))
    foes(g, ('candlecrab', 7, 5), ('candlecrab', 5, 11), ('candlecrab', 10, 5), ('lamp_moth', 7, 9))


@room('court_night', 'tea_room', kind='rest', doors='NSE')
def f(g):
    """The nurses drank tea here to stay awake."""
    night(g, (3, 3), (11, 3), (3, 11), (11, 11)); g.rug(4, 1, 4, 10, 10, 'light_blue', 'white'); g.table(5, 1, 6, 3, 2, 'dark_oak'); g.stove(1, 1, 7, E_, 'cold_hearthstone', 5); g.set(12, 1, 5, 'smoker[facing=west,lit=true]'); g.set(2, 1, 12, face('teapot', N)); chests(g, (12, 1, 12))


@room('court_night', 'puppet_ward', cells=(1, 2))
def f(g):
    """In these beds lie only puppets. They get up when you pass."""
    night(g, (7, 4), (4, 15), (10, 25)); carpet(g, 'z'); [g.set(x, 1, z, face('ward_bed_empty', f)) for z in (3, 6, 10, 18, 22, 26) for x, f in ((2, W_), (12, E_))]
    foes(g, ('stand_in', 4, 6), ('stand_in', 10, 10), ('stand_in', 4, 18), ('stand_in', 10, 22), ('candlecrab', 7, 14))


@room('court_night', 'pillow_store')
def f(g):
    """A mountain of pillows. Do not lie down."""
    night(g, (3, 4), (11, 9)); g.where(1, 1, 1, 13, 4, 13, lambda X, Y, Z: Y < 4.8 - np.hypot(X - 2, Z - 12) * 1.1, mix(('white_wool', 5), ('light_blue_wool', 1), ('light_gray_wool', 1))); g.where(1, 1, 1, 13, 4, 13, lambda X, Y, Z: Y < 3.8 - np.hypot(X - 12, Z - 2) * 1.1, 'white_wool')
    foes(g, ('stand_in', 7, 5), ('stand_in', 9, 11), ('lamp_moth', 5, 7))


@room('court_night', 'lamp_stairs', kind='stair', cells=(1, 2), doors='S0 E1 W1', up='N0 E0 W0')
def f(g):
    """A stair with a lamp on every fourth step."""
    night(g); g.box(1, 1, 1, 13, 7, 9, 'ward_wall'); g.box(1, 8, 1, 13, 8, 9, 'waxed_parquet')
    for k in range(16):
        z, y = 25 - k, 1 + k // 2; g.box(4, 1, z, 10, y, z, 'ward_wall')
        for x in range(4, 11): m = 'wine_cloth' if abs(x - 7) < 2 else 'waxed_parquet'; g.set(x, y, z, m if k % 2 else f'{m}_slab[type=bottom]')
        if k % 4 == 1: [(g.box(x, 1, z, x, y + 1, z, 'gilt_moulding_wall'), g.set(x, y + 2, z, 'hall_light')) for x in (3, 11)]
    g.box(2, 1, 2, 12, 5, 8, 'air'); g.box(2, 1, 9, 2, 4, 9, 'air'); g.box(12, 1, 9, 12, 4, 9, 'air'); g.set(7, 1, 5, 'hall_light'); beds(g, (3, 11), 3, S_); chests(g, (4, 1, 7))
    for x in (1, 2, 3, 11, 12, 13): g.set(x, 9, 9, 'gilt_moulding_wall')
    for x in (3, 11): stand_up(g, x, 9, 3)
    foes(g, ('stand_in', 7, 4, 9), ('candlecrab', 7, 27), ('stand_in', 8, 6))


def stand_up(g, x, y, z): g.box(x, y, z, x, y + 1, z, 'gilt_moulding_wall'); g.set(x, y + 2, z, 'hall_light')


@room('court_night', 'great_ward', cells=(3, 2), kind='miniboss', tall=True, doors='S0 S1 S2 E1 W1')
def f(g):
    """The great ward of the Sleep Queen. Eight lamps, and she goes round to put them out."""
    night(g); carpet(g, 'b'); g.box(20, 0, 1, 24, 0, 28, 'wine_cloth')
    for x, z in ((6, 7), (16, 7), (28, 7), (38, 7), (6, 21), (16, 21), (28, 21), (38, 21)): g.box(x - 1, 0, z - 1, x + 1, 0, z + 1, 'gilt_moulding'); stand(g, x, z, 3)
    beds(g, (3, 9, 12, 32, 35, 41), 2, S_); beds(g, (3, 10, 12, 18, 26, 32, 34, 41), 27, N)
    g.box(18, 1, 1, 26, 1, 3, 'waxed_parquet'); g.box(18, 1, 4, 26, 1, 4, 'waxed_parquet_stairs[facing=north]'); g.box(20, 2, 1, 24, 6, 1, 'bookshelf'); g.box(20, 7, 1, 24, 7, 1, 'gilt_moulding'); g.set(19, 2, 2, face('visitor_chair', S_)); g.set(25, 2, 2, face('ward_bed_empty', S_)); g.set(22, 2, 2, 'lectern[facing=south]')
    g.where(14, 5, 29, 30, 14, 29, lambda X, Y, Z: np.hypot(X - 22, Y - 10) < 4.6, 'gilt_moulding'); g.where(14, 5, 29, 30, 14, 29, lambda X, Y, Z: np.hypot(X - 22, Y - 10) < 3.8, 'dark_window')
    for x in (11, 33): drape(g, x, 14, 1, 9, 2, 'ward_wall', seal=False)
    g.mark(21, 1, 13, 'miniboss')


# ======================================================================================================================
# What one sees from afar
# ======================================================================================================================
def front(g, wall, roof, trim, h, cloth, seed):
    """A gate between two high towers and two wings full of windows. The dungeon begins behind it."""
    c, G = 27, 2; ground = lambda X, Y, Z: ((X - c) / 27.5) ** 2 + (Z / 34.) ** 2 < 1 + .1 * g.noise(X, Z, 7, seed)
    g.box(c - 24, G, 0, c + 24, G + 15, 6, wall); skin(g, c - 24, G + 1, 0, c + 24, G + 15, 6, trim=trim, bay=7, storey=7, lit=0, faces='s', seed=seed); g.box(c - 25, G + 16, 0, c + 25, G + 16, 8, trim)
    g.box(c - 9, G + 1, 0, c + 9, G + 23, 8, wall); skin(g, c - 9, G + 1, 0, c + 9, G + 23, 8, trim=trim, bay=6, storey=7, lit=0, faces='s', seed=seed + 1); g.gable(c - 9, G + 24, 0, c + 9, 8, roof, 'z', pitch=1.1, wall=wall)
    g.box(c - 6, G + 1, 7, c + 6, G + 9, 10, wall); g.arch(c, G + 1, 10, 5, 7, trim, S_, deep=11); g.box(c - 2, G + 1, 0, c + 2, G + 6, 10, 'air'); g.box(c - 2, G, 0, c + 2, G, 33, 'wine_cloth'); [g.box(c + s * 3, G, 0, c + s * 3, G, 33, 'gilt_moulding') for s in (-1, 1)]
    for s in (-1, 1): g.box(c + 2 * s, G + 1, 0, c + 2 * s, G + 5, 0, wall); g.set(c + 4 * s, G + 5, 11, 'hall_light'); drape(g, c + 7 * s, G + 21, 9, 13, 2, cloth, seal=False)
    g.box(c - 1, G + 4, 0, c + 1, G + 6, 0, wall)
    for s in (-1, 1): spike(g, c + 20 * s, G, 9, 6, h, roof, seed=seed + s)
    for z in (16, 22, 28): [(g.box(c + 5 * s, G + 1, z, c + 5 * s, G + 3, z, 'gilt_moulding_wall'), g.set(c + 5 * s, G + 4, z, 'hall_light')) for s in (-1, 1)]
    return c, G, ground


def stop(g, c, G, m):
    """Flat ground for the waystation."""
    g.box(c + 10, G, 17, c + 20, G, 27, m); g.box(c + 10, G + 1, 17, c + 20, G + 14, 27, 'air'); g.mark(f'door', c, G + 1, 0); g.mark('waystation', c + 15, G + 1, 22)


@prefab('sky_front', (55, 72, 35), base=(27, 2, 0))
def f(g):
    """Two white towers with blue roofs. Ice hangs from everything."""
    c, G, ground = front(g, CREAM, 'frost_tile', 'gilt_moulding', 40, 'green_baize', 3); g.where(0, 0, 0, 54, G, 34, lambda X, Y, Z: ground(X, Y, Z) & (g.a[X, Y, Z] < 2), mix(('snow_block', 6), ('packed_ice', 1)))
    for x in range(4, 51, 3): d = 1 + (x * 7) % 4; g.box(x, G + 16 - d, 9, x, G + 15, 9, 'packed_ice') if abs(x - c) > 9 else None
    for x, z in ((8, 20), (13, 28), (45, 31)): g.cone(x, G + 1, z, 2, 6, 'packed_ice', r2=.3)
    g.set(c - 9, G + 1, 14, face('cold_fire', S_)); g.box(c - 10, G + 1, 13, c - 8, G + 4, 13, STONE); stop(g, c, G, SNOWY)


@prefab('roads_front', (55, 72, 35), base=(27, 2, 0))
def f(g):
    """Green banners, brass roofs, and a dozen doors nobody can open."""
    c, G, ground = front(g, BRICK, 'brass_tile', 'gilt_moulding', 44, 'wine_cloth', 5); g.where(0, 0, 0, 54, G, 34, lambda X, Y, Z: ground(X, Y, Z) & (g.a[X, Y, Z] < 2), mix(('night_lawn', 6), ('ledger_brick', 1)))
    for i, x in enumerate((8, 13, c + 14)): z = 20 + (i * 5) % 9 if x < c else 31; g.box(x - 1, G + 1, z, x + 1, G + 3, z, 'gilt_moulding'); g.box(x, G + 1, z, x, G + 2, z, 'air'); g.door(x, G + 1, z, DOORS[i], S_); g.set(x, G + 4, z, 'hall_light_out')
    g.box(5, G + 1, 28, 5, G + 6, 28, 'waxed_parquet_wall'); [g.set(5 + a, G + y, 28, f'{w}_trapdoor[facing={f},open=true,half=bottom]') for y, a, w, f in ((5, 1, 'oak', E_), (4, -1, 'birch', W_), (3, 1, 'spruce', E_))]; g.set(5, G + 7, 28, 'lantern'); stop(g, c, G, 'ledger_brick')


@prefab('night_front', (55, 76, 35), base=(27, 2, 0))
def f(g):
    """Dark blue towers with a golden moon between them."""
    c, G, ground = front(g, mix(('ward_wall', 6), ('blue_terracotta', 1)), 'night_tile', 'gilt_moulding', 48, 'ward_wall', 7); g.where(0, 0, 0, 54, G, 34, lambda X, Y, Z: ground(X, Y, Z) & (g.a[X, Y, Z] < 2), 'hollow_moss')
    g.where(c - 6, G + 34, 3, c + 6, G + 46, 4, lambda X, Y, Z: (np.hypot(X - c, Y - G - 40) < 5.6) & (np.hypot(X - c - 2.6, Y - G - 41.2) > 4.6), 'hall_light'); g.box(c, G + 33, 3, c, G + 35, 4, 'gilt_moulding')
    for x, z in ((7, 19), (11, 27), (15, 22), (45, 31), (5, 26), (12, 15), (17, 31)): g.set(x, G + 1, z, 'evening_poppy')
    for x, z in ((8, 23), (15, 17)): g.set(x, G + 1, z, face('ward_bed', N))
    stop(g, c, G, 'cold_hearthstone')


def top(id, wall, tile, ridge):
    @prefab(id, (15, 15, 15), base=(7, 0, 7))
    def f(g):
        g.box(0, 0, 0, 14, 1, 14, wall); g.walls(0, 1, 0, 14, 1, 14, 'gilt_moulding'); g.pyramid(7, 2, 7, 7, 8, tile, t=1); g.box(6, 9, 6, 8, 9, 8, 'gilt_moulding'); g.box(7, 10, 7, 7, 12, 7, 'gilt_moulding_wall'); g.set(7, 13, 7, ridge)
        for x, z, dx, dz in ((7, 1, 0, 1), (7, 13, 0, -1), (1, 7, 1, 0), (13, 7, -1, 0)): g.box(x - abs(dz), 2, z - abs(dx), x + abs(dz), 4, z + abs(dx), wall); g.box(x, 2, z, x, 3, z, 'dark_window'); g.box(x - abs(dz), 5, z - abs(dx), x + abs(dz), 5, z + abs(dx), 'gilt_moulding')


top('sky_roof', CREAM, 'frost_tile', 'packed_ice'); top('roads_roof', BRICK, 'brass_tile', 'lantern'); top('night_roof', 'ward_wall', 'night_tile', 'hall_light')

dungeon('court_sky', rooms=(9, 11), floors=(2, 2), depth=0, outside='sky_front', roof='sky_roof', zones=['cold_hills'], wall='ledger_brick', stairs='cold_hearthstone', boss=['ruler_hanne', 'ruler_edmund'])
dungeon('court_roads', rooms=(9, 12), floors=(1, 2), depth=0, outside='roads_front', roof='roads_roof', zones=['old_roads'], wall='waxed_parquet', stairs='waxed_parquet', boss=['ruler_abel', 'ruler_dinah'])
dungeon('court_night', rooms=(9, 11), floors=(1, 2), depth=0, outside='night_front', roof='night_roof', zones=['dark_valley'], wall='ward_wall', stairs='waxed_parquet', boss=['ruler_ruth', 'ruler_walter'])
