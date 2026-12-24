"""The halls of the Night Shift. A hall is 43 x 24 x 43 with its floor on y=4; the keeper comes in at the south, three doors wait in the north. Marks: point:foe, point:trick, point:door_1..3, point:prize."""
import math
import numpy as np
from wk import *

MEANT = [('punch_clock', None, 'loose:board_red loose:marble loose:fort_brick loose:marl_brick loose:paper loose:pine_board loose:gilt_moulding', 'doors to nowhere, one in the stuff of each world, hung in the dark round the clock')]

S, C, F = 43, 21, 4
HALL = dict(size=(43, 24, 43), base=(21, 4, 21))
BIG = dict(size=(61, 30, 61), base=(30, 4, 30))


def exits(g, m, z=2, xs=(C - 10, C, C + 10), y=F, trim='night_shift:tag_brass', deep=1):
    """Three doorways in a row. Java swaps the panels when the hall is done."""
    for i, x in enumerate(xs):
        g.box(x - 2, y, z - deep, x + 2, y + 6, z, m); g.box(x - 1, y + 1, z, x + 1, y + 4, z, 'shut_door'); g.box(x - 2, y + 5, z, x + 2, y + 5, z, trim)
        for a in (-2, 2): g.set(x + a, y + 6, z, trim); g.box(x + a, y + 1, z + 1, x + a, y + 1, z + 1, 'air')
        g.set(x, y + 6, z, 'after_lamp'); g.box(x - 1, y, z, x + 1, y, z + 1, trim); g.mark(f'point:door_{i + 1}', x, y + 1, z)
def enter(g, x=C, z=S - 5, y=F): g.mark('spawn', x, y + 1, z)
def foes(g, *at, y=F + 1): [g.mark('point:foe', *(p if len(p) == 3 else (p[0], y, p[1]))) for p in at]
def tricks(g, *at, y=F + 1): [g.mark('point:trick', *(p if len(p) == 3 else (p[0], y, p[1]))) for p in at]
def prize(g, x=C, z=C + 2, y=F + 1): g.mark('point:prize', x, y, z)
AROUND = [(10, 12), (32, 12), (8, 21), (34, 21), (12, 30), (30, 30), (21, 10), (16, 16), (26, 16)]
def isle(g, m, under, r=20, x=C, z=C, y=F, deep=4):
    """A round piece of ground with a ragged underside, hanging in the dark."""
    for k in range(deep + 1): g.where(0, y - k, 0, g.size[0] - 1, y - k, g.size[2] - 1, lambda X, Y, Z: np.hypot(X - x, Z - z) + 2.2 * g.noise(X, Z, 7, k) <= r - k * 2.6, m if k == 0 else under)
def shell(g, wall, floor, roof=None, x0=1, z0=1, x1=41, z1=41, h=16, dado=None, trim=None):
    g.hollow(x0, F, z0, x1, F + h, z1, wall, floor=floor, roof=roof or wall)
    if dado: g.walls(x0 + 1, F + 1, z0 + 1, x1 - 1, F + 2, z1 - 1, dado)
    if trim: g.walls(x0 + 1, F + h - 1, z0 + 1, x1 - 1, F + h - 1, z1 - 1, trim)
def ribs(g, m, h=15, every=8, x0=2, x1=40):
    """Pillars and arches across the hall, so that no wall is flat."""
    for z in range(every // 2 + 2, 40, every):
        for x in (x0, x1): g.box(x, F + 1, z, x, F + h, z + 1, m)
        for x in range(x0, x1 + 1): d = abs(x - C) / (C - x0); g.box(x, F + round(h - 4 * d ** 3), z, x, F + h, z + 1, m)


def dry(g, m):
    """Glass wherever water could run out: beside it and below."""
    kind = lambda k: np.isin(g.a, [i for i, n in enumerate(g.names, 1) if n.partition('[')[0] == k])
    w = kind('water'); beside = np.roll(w, 1, 0) | np.roll(w, -1, 0) | np.roll(w, 1, 2) | np.roll(w, -1, 2) | np.roll(w, -1, 1); g.put(*np.nonzero(beside & ((g.a == 0) | kind('air'))), m)


@build('room_stokehole', **HALL)
def _(g):
    sb = mix(('buried_sun:soot_brick', 6), ('buried_sun:scorched_slag', 2), ('buried_sun:palestone_brick', 1)); shell(g, sb, mix(('buried_sun:slagstone', 5), ('buried_sun:palestone', 2)), 'buried_sun:embersteel_plate', h=18); ribs(g, 'buried_sun:embersteel_plate', 17)
    g.sphere(C, F + 13, 3, 7, 'buried_sun:embersteel_plate', t=2, inside='air'); g.cyl(C, F + 10, 5, 4, 6, 'air'); g.sphere(C, F + 13, 4, 3.4, 'buried_sun:lamp_vein'); g.ring(C, F + 13, 8, 5, 'copper_block', t=1, axis='z')
    for d in (-3, 0, 3): g.box(C + d, F + 9, 9, C + d, F + 17, 9, 'buried_sun:embersteel_grate')
    for x in (4, 7, 35, 38): g.box(x, F + 1, 5, x, F + 17, 5, 'buried_sun:riveted_pipe'); g.box(x, F + 13 - (x % 3), 5, x, F + 13 - (x % 3), 30, 'buried_sun:riveted_pipe[axis=z]')
    for x, w in ((3, 5), (35, 39)):
        g.box(x, F + 6, 10, w, F + 6, 34, 'buried_sun:embersteel_grate'); g.railing([(5 if x == 3 else 37 - 0, F + 7, 12), (5 if x == 3 else 37, F + 7, 32)], 'iron_bars')
        for z in (11, 22, 33): g.box(4 if x == 3 else 38, F + 1, z, 4 if x == 3 else 38, F + 5, z, 'buried_sun:riveted_pipe'); g.set(4 if x == 3 else 38, F + 9, z, 'buried_sun:stoke_lantern')
    g.stairs(4, F + 1, 40, 6, 'buried_sun:soot_brick', 'north', 3); g.stairs(38, F + 1, 40, 6, 'buried_sun:soot_brick', 'north', 3)
    at = [(12, 17), (30, 17), (C, 21), (12, 27), (30, 27), (C, 31), (9, 22), (33, 22)]
    for x, z in at: g.box(x - 1, F, z - 1, x + 1, F, z + 1, 'buried_sun:steam_grate')
    for x, z in ((9, 36), (33, 36), (10, 9), (32, 9)): g.crates(x, F + 1, z, 5, 'coal_block'); g.set(x, F + 4, z, 'air')
    tricks(g, *at); foes(g, *AROUND); exits(g, 'buried_sun:soot_brick', z=2); enter(g); prize(g, C, 24)


@build('room_carousel', **HALL)
def _(g):
    isle(g, mix(('firstmark:pale_grass', 4), ('grass_block', 3), ('packed_mud', 1)), mix(('dirt', 4), ('stone', 2)), 21)
    g.cyl(C, F, C, 13, 1, 'oak_planks'); g.ring(C, F, C, 13, 'firstmark:bell_brass'); g.ring(C, F, C, 8, 'red_concrete'); g.ring(C, F, C, 4, 'firstmark:bell_brass')
    for y, r in ((11, 14), (12, 13), (13, 11), (14, 9), (15, 6), (16, 3)): g.where(0, F + y, 0, 42, F + y, 42, lambda X, Y, Z, r=r: np.hypot(X - C, Z - C) <= r + .3, lambda x, y, z: 'red_wool' if int((math.atan2(z - C, x - C) + math.pi) / math.pi * 8) % 2 else 'white_wool')
    g.ring(C, F + 11, C, 14, 'firstmark:bell_brass'); g.box(C, F + 1, C, C, F + 18, C, 'firstmark:bell_brass'); g.cyl(C, F + 1, C, 2, 10, mix(('gold_block', 1), ('firstmark:awning_red', 3))); g.set(C, F + 19, C, 'lightning_rod')
    for k in range(8):
        a = k * math.pi / 4 + .2; x, z = C + round(10 * math.cos(a)), C + round(10 * math.sin(a)); g.box(x, F + 1, z, x, F + 10, z, 'chain'); y = F + 3 + k % 2 * 2; w = ('white_wool', 'brown_wool', 'pink_wool', 'light_blue_wool')[k % 4]; dx, dz = (0, 1) if abs(math.cos(a)) > .7 else (1, 0)
        g.box(x - dx, y, z - dz, x + dx, y + 1, z + dz, w); g.set(x + dx * 2, y + 2, z + dz * 2, w); g.set(x + dx, y + 2, z + dz, 'red_carpet'); g.set(x, F + 11, z, 'ochre_froglight')
    for x, z, c in ((6, 9, 'red'), (36, 9, 'blue'), (4, 30, 'yellow'), (38, 30, 'green')): g.market_stall(x, F + 1, z, 'south', (c, 'white'), 'spruce')
    for x, z in ((8, 20), (34, 20), (13, 37), (29, 37)): g.lamp_post(x, F + 1, z, 4)
    foes(g, *AROUND); exits(g, 'firstmark:valley_brick', z=3); enter(g, z=39); prize(g, C, 36); tricks(g, (C, C))


@build('room_platform', **HALL)
def _(g):
    shell(g, mix(('bricks', 6), ('firstmark:valley_brick', 3)), 'polished_andesite', 'glass', h=17, dado='green_terracotta')
    for z in range(3, 41, 5):
        for x in range(1, 42): d = abs(x - C) / 20; g.box(x, F + round(16 - 7 * d ** 2.2), z, x, F + round(17 - 7 * d ** 2.2), z, 'cyan_terracotta')
    for x in range(1, 42): d = abs(x - C) / 20; g.box(x, F + round(17 - 7 * d ** 2.2), 1, x, F + round(17 - 7 * d ** 2.2), 41, 'light_blue_stained_glass'); g.box(x, F + round(18 - 7 * d ** 2.2), 1, x, 23, 41, 'air')
    g.box(1, F - 1, 18, 41, F, 24, mix(('cobblestone', 2), ('andesite', 3), ('tuff', 2))); g.box(1, F, 18, 41, F, 24, 'air'); g.box(1, F - 1, 17, 41, F, 17, 'smooth_stone'); g.box(1, F - 1, 25, 41, F, 25, 'smooth_stone')
    for z in (19, 23): g.box(1, F, z, 41, F, z, 'rail[shape=east_west]')
    for x in range(2, 41, 2): g.box(x, F - 1, 18, x, F - 1, 24, 'spruce_planks')
    for x in (1, 41): g.box(x, F, 18, x, F + 6, 24, 'black_concrete'); g.box(x, F + 7, 17, x, F + 7, 25, 'deepslate_bricks')
    g.box(1, F, 16, 41, F, 16, 'yellow_concrete'); g.box(1, F, 26, 41, F, 26, 'yellow_concrete')
    for x in (6, 14, 28, 36):
        for z in (13, 30): g.column(x, F + 1, z, 12, 'cyan_terracotta', cap='polished_andesite'); g.set(x, F + 7, z + 1, 'lantern'); g.set(x, F + 8, z + 1, 'iron_bars')
        for d in (0, 1): g.chair(x + 3 + d, F + 1, 34, 'north', 'spruce'); g.chair(x - 3 + d, F + 1, 9, 'south', 'spruce')
    g.box(C - 1, F + 9, 30, C + 1, F + 11, 30, 'museum:brass'); g.set(C, F + 10, 30, 'museum:stopped_clock'); g.box(C, F + 12, 30, C, F + 16, 30, 'chain')
    for x, z in ((4, 37), (38, 36), (4, 6), (38, 7)): g.crates(x, F + 1, z, 6, mix(('last_migration:packing_crate', 3), ('barrel[facing=up]', 2)))
    foes(g, *AROUND); tricks(g, (2, C), (40, C)); exits(g, 'bricks', z=2); enter(g); prize(g, C, 31)


@build('room_banquet', **HALL)
def _(g):
    g.box(0, F - 2, 0, 42, F - 1, 42, 'dark_oak_planks'); g.box(1, F, 1, 41, F, 41, 'white_wool'); g.where(0, F, 0, 42, F, 42, lambda X, Y, Z: ((X % 8 < 2) | (Z % 8 < 2)) & (X > 0) & (Z > 0) & (X < 42) & (Z < 42), 'pink_wool')
    for x in range(0, 43):
        for z in (0, 42): g.box(x, F - 3 - (x // 2 % 2), z, x, F, z, 'white_wool')
    for z in range(0, 43):
        for x in (0, 42): g.box(x, F - 3 - (z // 2 % 2), z, x, F, z, 'white_wool')
    for x, z, r, m in ((10, 14, 6, 'light_blue_concrete'), (32, 14, 6, 'light_blue_concrete'), (C, 27, 7, 'pink_concrete')): g.disc(x, F + 1, z, r, 'white_concrete'); g.ring(x, F + 1, z, r, m); g.disc(x, F, z, r, 'white_concrete')
    g.cyl(10, F + 2, 14, 3, 3, 'brown_concrete'); g.cyl(10, F + 4, 14, 3, 1, 'white_concrete'); g.sphere(10, F + 6, 14, 1, 'red_concrete')
    g.box(29, F + 2, 12, 34, F + 3, 16, 'yellow_concrete'); g.box(31, F + 4, 13, 33, F + 4, 15, 'orange_concrete')
    for x, z, h in ((5, 26, 9), (37, 26, 11), (C, 9, 8)): g.cyl(x, F + 1, z, 2, 1, 'gold_block'); g.cyl(x, F + 2, z, 1, h, 'white_concrete'); g.set(x, F + 2 + h, z, 'shroomlight'); g.set(x, F + 3 + h, z, 'orange_stained_glass'); g.set(x + 1, F + 1 + h - 2, z, 'white_concrete')
    g.box(17, F + 1, 34, 17, F + 1, 41, 'iron_block'); g.box(16, F + 1, 34, 18, F + 1, 35, 'iron_block'); g.box(26, F + 1, 33, 27, F + 1, 41, 'iron_block'); g.box(26, F + 1, 38, 27, F + 1, 41, 'polished_blackstone')
    g.tube(35, F + 1, 34, 4, 5, 'white_terracotta', t=1, inside=None); g.cyl(35, F + 1, 34, 3, 4, 'brown_stained_glass'); g.cyl(35, F + 1, 34, 3, 1, 'magma_block'); g.ring(39, F + 3, 34, 2, 'white_terracotta', axis='z')
    g.cyl(7, F + 1, 34, 3, 3, 'slime_block'); g.cyl(7, F + 4, 34, 2, 1, 'slime_block'); g.disc(7, F, 34, 4, 'white_concrete')
    for x, z in ((14, 23), (28, 22), (22, 17)): g.box(x, F + 1, z, x + 1, F + 2, z + 1, 'white_concrete')
    foes(g, *AROUND); tricks(g, (7, F + 5, 34), (C, C)); exits(g, 'gold_block', z=2, trim='night_shift:tag_brass'); enter(g, z=39); prize(g, C, 27, F + 2)


@build('room_dormitory', **HALL)
def _(g):
    shell(g, 'sleeping_kingdom:ticking_plaster', mix(('sleeping_kingdom:whitewashed_board', 1)), 'sleeping_kingdom:lavender_brick', h=17, dado='sleeping_kingdom:lavender_brick'); ribs(g, 'sleeping_kingdom:whitewashed_board', 16)
    for x in (9, 33):
        for z in (14, 28):
            g.box(x - 5, F + 1, z - 4, x + 5, F + 1, z + 4, 'dark_oak_planks'); g.box(x - 5, F + 2, z - 4, x + 5, F + 2, z + 4, 'spring_quilt'); g.where(x - 5, F + 2, z - 4, x + 5, F + 2, z + 4, lambda X, Y, Z: abs(X - x) < 1, 'sleeping_kingdom:tea_quilt')
            h = x - 6 if x < C else x + 6; g.box(h, F + 1, z - 4, h, F + 7, z + 4, 'dark_oak_planks'); g.box(h - (1 if x > C else -1), F + 3, z - 3, h - (2 if x > C else -2), F + 3, z + 3, 'white_wool'); [g.box(h, F + 8, z + k, h, F + 8 + (k == 0), z + k, 'dark_oak_fence') for k in (-4, 0, 4)]
            for k in (-4, 4): e = x + 5 if x < C else x - 5; g.box(e, F + 1, z + k, e, F + 3, z + k, 'dark_oak_log')
    for z in (9, C, 33): g.set(C, F + 16, z, 'chain'); g.box(C, F + 11, z, C, F + 15, z, 'chain'); g.sphere(C, F + 9, z, 1.6, 'sleeping_kingdom:nightlight')
    g.sphere(C, F + 14, C, 3, 'yellow_wool', t=0); g.sphere(C + 2, F + 15, C, 3, 'air'); g.rug(C - 3, F + 1, 8, C + 3, 36, 'purple', 'magenta')
    for x in (C - 6, C + 6): g.box(x, F + 1, 20, x, F + 1, 22, 'spring_quilt')
    foes(g, (21, 10), (21, 14), (16, 21), (26, 21), (21, 28), (15, 9), (27, 9), (15, 33), (27, 33)); tricks(g, (9, F + 3, 14), (33, F + 3, 14), (9, F + 3, 28), (33, F + 3, 28)); exits(g, 'sleeping_kingdom:lavender_brick'); enter(g); prize(g, C, 24)


@build('room_ribcage', **HALL)
def _(g):
    isle(g, mix(('bone_orchard:black_loam', 5), ('bone_orchard:marl', 2), ('podzol', 2)), 'bone_orchard:deep_marl', 21)
    for i, z in enumerate(range(6, 38, 4)):
        h = 17 - abs(i - 3) * 1.1
        for s in (-1, 1):
            p = [(C + s * (17 * math.sin(math.pi * k / 15 * .97 + .06)), F - 1 + h * (1 - math.cos(math.pi * k / 15)) / 2, z) for k in range(16)]
            for a, b in zip(p, p[1:]): g.line(a, b, 'bone_orchard:weathered_bone', .8)
        g.sphere(C, F + h, z, 1.8, 'bone_orchard:mossy_vertebra')
    g.line((C, F + 14, 4), (C, F + 15, 38), 'bone_orchard:long_bone', .8)
    for x, z in ((8, 12), (34, 13), (7, 24), (35, 25), (12, 34), (30, 35), (15, 20), (28, 28)): g.box(x, F + 1, z, x, F + 2, z, 'bone_orchard:marl_brick'); g.set(x, F + 3, z, 'bone_orchard:marl_brick_slab[type=bottom]'); g.box(x, F, z + 1, x, F, z + 2, 'coarse_dirt'); g.soft(x, F + 1, z + 2, 'white_candle[lit=true]')
    for x, z in ((5, 17), (37, 18), (10, 36), (33, 7)): g.tree(x, F + 1, z, 'dead', 8)
    for x, z in ((13, 10), (29, 10), (13, 31), (29, 31)): g.box(x, F + 1, z, x, F + 3, z, 'bone_orchard:long_bone'); g.set(x, F + 4, z, 'bone_orchard:rib_lamp')
    for i in range(70):
        x, z = g.rng.integers(3, 40, 2)
        if g.get(x, F, z): g.soft(x, F + 1, z, ('bone_orchard:grave_moss', 'bone_orchard:rosemary', 'bone_orchard:leaf_litter', 'bone_orchard:heap_cap')[i % 4])
    foes(g, *AROUND); tricks(g, (C, C)); exits(g, 'bone_orchard:marl_brick', z=3); enter(g, z=38); prize(g, C, 24)


@build('room_crater', **HALL)
def _(g):
    isle(g, mix(('borrowed_moon:moon_dust', 6), ('borrowed_moon:moon_core', 1)), 'borrowed_moon:moon_core', 21.5)
    for x, z, r in ((12, 14, 4), (31, 27, 5), (13, 31, 3)): g.cyl(x, F, z, r, 1, 'borrowed_moon:moon_core'); g.ring(x, F + 1, z, r + 1, 'borrowed_moon:moon_dust')
    b = 'borrowed_moon:dust_brick'
    for i in range(12): g.box(30 + i // 2, F + 1 + i, 8, 37 + i // 2, F + 1 + i, 14, 'air' if i % 13 == 12 else b); g.box(31 + i // 2, F + 1 + i, 9, 36 + i // 2, F + 1 + i, 13, 'borrowed_moon:office_tile' if i % 5 == 0 else 'air')
    for i in (2, 3, 7, 8): g.set(32 + i // 2, F + 1 + i, 14, 'borrowed_moon:harbour_glass'); g.set(35 + i // 2, F + 1 + i, 14, 'borrowed_moon:harbour_glass')
    for x, y, z, r in ((8, 15, 9, 3), (6, 11, 27, 2), (36, 17, 33, 3), (22, 19, 6, 2), (15, 17, 36, 2)): g.sphere(x, F + y, z, r, mix(('borrowed_moon:moon_core', 3), ('borrowed_moon:moon_dust', 2)), squash=.7)
    for x, y, z in ((14, 9, 8), (30, 12, 34), (10, 13, 18)): g.box(x, F + y, z, x + 2, F + y, z + 1, 'spruce_planks'); g.chair(x, F + y + 1, z, 'south'); g.set(x + 2, F + y + 1, z, 'lantern')
    for x, z in ((9, 22), (33, 20), (C, 9), (22, 34)): g.box(x, F + 1, z, x, F + 4, z, 'borrowed_moon:girder'); g.set(x, F + 5, z, 'borrowed_moon:yellow_lamp')
    g.sphere(5, F + 2, 35, 2, 'borrowed_moon:staple_iron_plate'); g.line((5, F + 4, 35), (9, F + 12, 30), 'chain')
    foes(g, *AROUND); tricks(g, (C, C)); exits(g, b, z=3); enter(g, z=39); prize(g, C, 23)


@build('room_drill_yard', **HALL)
def _(g):
    w = mix(('seventh_expedition:fort_brick', 6), ('seventh_expedition:field_stone', 2)); g.box(1, F - 2, 1, 41, F - 1, 41, 'seventh_expedition:yard_deep'); g.box(1, F, 1, 41, F, 41, mix(('seventh_expedition:parade_gravel', 5), ('seventh_expedition:slag', 1))); g.walls(0, F - 2, 0, 42, F + 9, 42, w, t=2); g.battlement(0, F + 10, 0, 42, 42, 'seventh_expedition:fort_brick')
    for x, z in ((3, 3), (39, 3), (3, 39), (39, 39)): g.cyl(x, F - 1, z, 3, 16, w); g.cyl(x, F + 15, z, 4, 1, 'seventh_expedition:blue_copper'); g.cone(x, F + 16, z, 4, 3, 'seventh_expedition:orange_canvas')
    g.where(2, F, 2, 40, F, 40, lambda X, Y, Z: (abs(X - C) == 6) | (Z % 10 == 5) & (abs(X - C) < 6), 'white_concrete')
    for x, z, s in ((2, 13, 1), (2, 22, 1), (2, 31, 1), (40, 13, -1), (40, 22, -1), (40, 31, -1)): g.box(x, F + 2, z - 1, x, F + 4, z + 1, 'seventh_expedition:black_plate'); g.line((x, F + 3, z), (x + s * 3, F + 3, z), 'seventh_expedition:line_pipe[axis=x]'); g.set(x + s * 3, F + 3, z, 'black_concrete')
    for x, z in ((11, 12), (30, 16), (12, 25), (31, 30), (C, 19)): g.box(x - 2, F + 1, z, x + 2, F + 2, z, 'sandstone'); g.box(x - 1, F + 3, z, x + 1, F + 3, z, 'smooth_sandstone_slab[type=bottom]')
    for i, x in enumerate((8, 15, 27, 34)): g.box(x, F + 1, 36, x, F + 9, 36, 'seventh_expedition:line_pipe'); g.box(x + 1, F + 6, 36, x + 3, F + 8, 36, f'seventh_expedition:flag_{i + 1}')
    for x, z in ((8, 8), (34, 8), (8, 34), (34, 34)): g.box(x, F + 1, z, x, F + 5, z, 'seventh_expedition:line_pipe'); g.set(x, F + 6, z, 'seventh_expedition:line_lamp')
    for x, z in ((15, 32), (17, 32), (25, 32), (27, 32)): g.set(x, F + 1, z, 'seventh_expedition:practice_post')
    foes(g, *AROUND); tricks(g, (5, F + 1, 13), (5, F + 1, 22), (5, F + 1, 31), (37, F + 1, 13), (37, F + 1, 22), (37, F + 1, 31)); exits(g, 'seventh_expedition:blue_copper', z=2); enter(g); prize(g, C, 25)


@build('room_cloister', **HALL)
def _(g):
    m, lawn = 'false_heaven:everwell_marble', mix(('moss_block', 4), ('grass_block', 2)); isle(g, 'false_heaven:everwell_limestone', 'false_heaven:everwell_limestone', 22); g.box(3, F, 3, 39, F, 39, 'false_heaven:everwell_marble'); g.box(9, F, 9, 33, F, 33, lawn); g.where(9, F, 9, 33, F, 33, lambda X, Y, Z: (abs(X - C) < 2) | (abs(Z - C) < 2), 'false_heaven:gold_seam')
    for a in range(9, 34, 4):
        for x, z in ((a, 9), (a, 33), (9, a), (33, a)): g.column(x, F + 1, z, 7, 'false_heaven:white_pillar', cap='false_heaven:everwell_marble')
    for y, o in ((8, 0), (9, -1)): g.walls(9 + o, F + y, 9 + o, 33 - o, F + y, 33 - o, m)
    for i in range(7): g.walls(8 - i, F + 9 - i // 3, 8 - i, 34 + i, F + 9 - i // 3, 34 + i, 'false_heaven:pale_slate')
    g.walls(2, F, 2, 40, F + 7, 40, m); [g.arch(a, F + 1, z, 3, 6, None, f) for a in (8, 15, 27, 34) for z, f in ((40, 'south'),)]
    [g.arch(x, F + 1, a, 3, 6, None, f) for a in (8, 15, 21, 27, 34) for x, f in ((2, 'west'), (40, 'east'))]
    g.disc(C, F, C, 4, m); g.disc(C, F + 1, C, 2, m)
    for x in (C - 3, C + 3): g.box(x, F + 1, C, x, F + 10, C, 'false_heaven:white_pillar')
    g.box(C - 4, F + 11, C, C + 4, F + 11, C, m); g.cone(C, F + 5, C, 2.6, 4, 'false_heaven:bell_bronze', r2=1.2); g.box(C, F + 9, C, C, F + 10, C, 'chain')
    for x, z in ((13, 13), (29, 13), (13, 29), (29, 29)): g.tree(x, F + 1, z, 'cherry', 5); g.set(x + 2, F + 1, z, 'false_heaven:morning_lamp')
    for i in range(60):
        x, z = g.rng.integers(10, 33, 2)
        if g.get(x, F, z) in ('moss_block', 'grass_block'): g.soft(x, F + 1, z, ('false_heaven:still_daisy', 'false_heaven:everwell_rose', 'short_grass')[i % 3])
    for a in (6, 21, 36): g.set(5, F + 6, a, 'false_heaven:morning_lamp'); g.set(37, F + 6, a, 'false_heaven:morning_lamp')
    foes(g, *AROUND); tricks(g, (C, C)); exits(g, m, z=3); enter(g); prize(g, C, 28)


@build('room_antechamber', **HALL)
def _(g):
    shell(g, 'empty_throne:wine_cloth', 'empty_throne:waxed_parquet', 'dark_oak_planks', h=18, dado='empty_throne:green_baize', trim='empty_throne:gilt_moulding'); ribs(g, 'empty_throne:gilt_moulding', 17, 8)
    g.box(C - 3, F + 1, 4, C + 3, F + 1, 36, 'empty_throne:wine_carpet')
    for x in (3, 39):
        for z in (10, 18, 26, 34): g.box(x, F + 4, z, x, F + 11, z + 2, 'empty_throne:lamp_glass'); g.box(x, F + 3, z - 1, x, F + 3, z + 3, 'empty_throne:gilt_moulding'); g.box(x, F + 4, z - 1, x, F + 13, z - 1, 'empty_throne:wine_cloth'); g.box(x, F + 4, z + 3, x, F + 13, z + 3, 'empty_throne:wine_cloth')
    for i, z in enumerate((9, 13, 24, 28, 32)):
        for x in (8, 12, 30, 34): g.set(x, F + 1, z, 'empty_throne:visitor_chair')
        for k, x in enumerate((9, 33)): g.set(x, F + 1, z, 'empty_throne:waiting_' + 'abcdefgh'[(i * 2 + k) % 8]) if i % 2 else None
    for x, z in ((6, 38), (36, 38), (6, 6), (36, 6)): g.set(x, F + 1, z, 'empty_throne:hat_stand')
    for x, z in ((14, 18), (28, 18), (14, 22), (28, 22)): g.set(x, F + 1, z, 'empty_throne:rope_post')
    for y, r in ((11, 5), (12, 3)): g.ring(C, F + y, C, r, 'empty_throne:gilt_moulding'); [g.set(C + round(r * math.cos(k * .785)), F + y + 1, C + round(r * math.sin(k * .785)), 'empty_throne:hall_light') for k in range(8)]
    g.box(C, F + 11, C, C, F + 17, C, 'chain'); g.line((C - 5, F + 11, C), (C + 5, F + 11, C), 'empty_throne:gilt_moulding'); g.line((C, F + 11, C - 5), (C, F + 11, C + 5), 'empty_throne:gilt_moulding')
    for k, z in enumerate((9, 13, 24, 28, 32)):
        for x in (16, 26): g.set(x, F + 1, z, 'empty_throne:rope_post')
    for x, z in ((10, 20), (31, 20), (7, 21), (35, 22), (10, 35), (32, 10)): g.set(x, F + 1, z, 'empty_throne:petition_heap')
    g.box(28, F + 1, 34, 31, F + 1, 34, 'empty_throne:state_timber'); g.set(29, F + 2, 34, 'empty_throne:desk_bell'); g.set(31, F + 2, 34, 'empty_throne:teapot'); g.set(29, F + 1, 36, 'empty_throne:visitor_chair')
    for x, z in ((8, 17), (34, 30)): g.box(x, F + 1, z, x, F + 3, z, 'empty_throne:gilt_moulding'); g.set(x, F + 4, z, 'empty_throne:rose_window')
    foes(g, *AROUND); tricks(g, (C, C)); exits(g, 'empty_throne:gilt_moulding', z=2); enter(g); prize(g, C, 30)


@build('room_library', **HALL)
def _(g):
    shell(g, 'dark_oak_planks', 'spruce_planks', 'dark_oak_planks', h=18); g.floor(2, F, 2, 40, 40, 'museum:parquet', border='dark_oak_planks')
    b = mix(('bookshelf', 6), ('chiseled_bookshelf[facing=south,slot_0_occupied=true,slot_2_occupied=true,slot_5_occupied=true]', 1), ('oak_planks', 1))
    for x0, x1 in ((2, 3), (39, 40)): g.box(x0, F + 1, 4, x1, F + 16, 40, b)
    g.box(4, F + 1, 39, 38, F + 16, 40, b); g.box(C - 3, F + 1, 39, C + 3, F + 5, 40, 'dark_oak_planks'); g.box(4, F + 8, 1, 38, F + 16, 2, b)
    for y in (8, 13): g.walls(4, F + y, 3, 38, F + y, 38, 'dark_oak_slab[type=top]', t=2 if y == 8 else 1); g.walls(5 if y == 8 else 4, F + y + 1, 4 if y == 8 else 3, 37 if y == 8 else 38, F + y + 1, 37 if y == 8 else 38, 'dark_oak_fence') if y == 8 else None
    for z in range(8, 40, 6):
        for x in (4, 38): g.box(x, F + 1, z, x, F + 16, z, 'dark_oak_log')
    for x, z, w in ((10, 14, 7), (26, 14, 7), (8, 22, 5), (30, 22, 5), (10, 30, 7), (26, 30, 7)): g.box(x, F + 1, z, x + w - 1, F + 5, z + 1, b); g.box(x, F + 6, z, x + w - 1, F + 6, z + 1, 'dark_oak_slab[type=bottom]')
    g.ladder(5, F + 1, 20, 8, 'east'); g.box(5, F + 8, 20, 5, F + 9, 20, 'ladder[facing=east]'); g.ladder(37, F + 1, 26, 8, 'west'); g.box(37, F + 8, 26, 37, F + 9, 26, 'ladder[facing=west]')
    for x, z in ((14, 21), (28, 21), (C, 12), (C, 30)): g.hanging_lamp(x, F + 17, z, 6); g.table(x - 1, F + 1, z, 2, 1, 'dark_oak') if x != C else None
    for x, z in ((17, 26), (25, 18), (19, 34)): g.box(x, F + 1, z, x, F + 1 + (x % 3), z, 'bookshelf'); g.set(x + 1, F + 1, z, 'lectern[facing=south]')
    g.rug(C - 1, F + 1, 5, C + 1, 37, 'green', 'yellow'); foes(g, *AROUND); tricks(g, (C, C)); exits(g, 'dark_oak_planks', z=3, deep=2); enter(g, z=36); prize(g, C, 26)


@build('room_clockwork', **HALL)
def _(g):
    br, dk = 'museum:brass', 'polished_blackstone_bricks'; g.tube(C, F - 3, C, 20, 21, dk, t=2); g.disc(C, F - 1, C, 19, 'blackstone'); g.disc(C, F, C, 18, 'museum:marble'); g.ring(C, F, C, 18, br, t=2); g.ring(C, F, C, 11, br); g.disc(C, F, C, 2, br)
    for k in range(12): a = k * math.pi / 6; X, Z = C + 14.5 * math.cos(a), C + 14.5 * math.sin(a); [g.line((round(X - 1.5 * math.cos(a) - o * math.sin(a)), F, round(Z - 1.5 * math.sin(a) + o * math.cos(a))), (round(X + 1.5 * math.cos(a) - o * math.sin(a)), F, round(Z + 1.5 * math.sin(a) + o * math.cos(a))), 'black_concrete') for o in ((-1, 0, 1) if k % 3 == 0 else (0,))]
    def gear(x, y, z, r, m, axis):
        g.ring(x, y, z, r, m, t=2, axis=axis); g.ring(x, y, z, 1, m, t=2, axis=axis)
        for k in range(8):
            a = k * math.pi / 4; u, v = math.cos(a), math.sin(a); p = lambda q: (round(x + u * q), round(y + v * q), z) if axis == 'z' else (x, round(y + v * q), round(z + u * q)); g.line(p(1), p(r + 1.4), m, 0)
    gear(C - 9, F + 13, 4, 5, 'copper_block', 'z'); gear(C + 8, F + 14, 4, 4, br, 'z'); gear(4, F + 11, 16, 5, br, 'x'); gear(38, F + 11, 24, 6, 'copper_block', 'x'); gear(4, F + 9, 28, 4, 'cut_copper', 'x'); gear(38, F + 12, 12, 4, br, 'x'); gear(C, F + 11, 38, 6, 'cut_copper', 'z')
    g.box(C, F + 9, C, C, 23, C, 'chain'); g.sphere(C, F + 8, C, 2, br); g.set(C, F + 6, C, 'museum:gallery_lamp')
    for k in range(6): a = k * math.pi / 3 + .5; x, z = C + round(16 * math.cos(a)), C + round(16 * math.sin(a)); z < 35 and (g.box(x, F + 1, z, x, F + 3, z, 'polished_blackstone_wall'), g.set(x, F + 4, z, 'lantern'))
    for x, z in ((14, 16), (28, 16), (14, 27), (28, 27)): g.cyl(x, F + 1, z, 1, 2, br); g.set(x, F + 3, z, 'cut_copper_slab[type=bottom]')
    foes(g, (21, 11), (30, 14), (12, 14), (31, 21), (11, 21), (30, 29), (12, 29), (17, 17), (25, 17)); tricks(g, (C, C)); exits(g, dk, z=6, xs=(C - 8, C, C + 8)); enter(g, z=36); prize(g, C, 27)


@build('room_greenhouse', **HALL)
def _(g):
    isle(g, mix(('moss_block', 4), ('grass_block', 3), ('rooted_dirt', 1)), 'dirt', 21); g.cyl(C, F + 1, C, 20, 5, 'glass', t=1); g.cyl(C, F + 1, C, 20, 1, 'mossy_stone_bricks', t=1); g.dome(C, F + 5, C, 20, 'light_blue_stained_glass', t=1, h=13, inside=None)
    for k in range(12):
        a = k * math.pi / 6; pts = [(C + round(20 * math.cos(a) * math.cos(t)), F + 5 + round(13 * math.sin(t)), C + round(20 * math.sin(a) * math.cos(t))) for t in np.linspace(0, 1.57, 14)]; g.box(pts[0][0], F + 1, pts[0][2], pts[0][0], F + 5, pts[0][2], 'white_concrete')
        for p, q in zip(pts, pts[1:]): g.line(p, q, 'white_concrete')
    for x, z, k, h in ((8, 14, 'jungle', 9), (34, 15, 'palm', 9), (9, 29, 'palm', 8), (33, 30, 'jungle', 10)): g.tree(x, F + 1, z, k, h)
    g.path([(C, F, 38), (C, F, 24), (14, F, 18), (C, F, 6)], 'packed_mud', 3); g.path([(C, F, 24), (28, F, 18), (C, F, 6)], 'packed_mud', 3)
    g.fountain(C, F + 1, 18, 3, 'mossy_stone_bricks', lamp='shroomlight')
    for x, z in ((14, 11), (28, 11), (6, 21), (36, 22), (16, 32), (26, 32)): g.sphere(x, F + 1, z, 1.6, 'mangrove_roots'); g.sphere(x, F + 3, z, 1.8, 'red_concrete', squash=.6); g.set(x, F + 4, z, 'shroomlight')
    for i in range(130):
        x, z = g.rng.integers(3, 40, 2)
        if g.get(x, F, z) in ('moss_block', 'grass_block'): g.soft(x, F + 1, z, ('fern', 'short_grass', 'azalea', 'oxeye_daisy', 'flowering_azalea', 'allium', 'workshop:evening_bell', 'fern')[i % 8])
    foes(g, *AROUND); tricks(g, (14, 11), (28, 11), (6, 21), (36, 22), (16, 32), (26, 32)); exits(g, 'mossy_stone_bricks', z=5, xs=(C - 8, C, C + 8)); enter(g, z=37); prize(g, C, 26)


@build('room_theatre', **HALL)
def _(g):
    shell(g, 'red_terracotta', 'spruce_planks', 'black_concrete', h=18, dado='dark_oak_planks', trim='gold_block')
    g.box(2, F + 1, 2, 40, F + 2, 14, 'oak_planks'); g.box(2, F + 1, 14, 40, F + 2, 14, 'dark_oak_planks'); g.box(6, F + 3, 2, 36, F + 14, 3, 'light_blue_concrete'); g.sphere(28, F + 11, 3, 2, 'yellow_concrete')
    for x, h in ((9, 4), (15, 6), (21, 3), (26, 5), (32, 4)): g.pyramid(x, F + 3, 3, 4, h, 'green_concrete')
    for x in (2, 3, 4, 5, 37, 38, 39, 40): g.box(x, F + 3, 12 + x % 2, x, F + 16, 12 + x % 2, 'museum:velvet_drape')
    g.box(2, F + 14, 13, 40, F + 17, 13, 'museum:velvet_drape')
    for x in range(2, 41): g.box(x, F + 13 - (x % 6 in (2, 3)), 13, x, F + 13, 13, 'gold_block') if x % 6 in (1, 2, 3, 4) else None
    for x in range(4, 39, 4): g.set(x, F + 3, 14, 'lantern')
    for x in (12, 30): g.stairs(x, F + 1, 16, 2, 'oak_planks', 'north', 3)
    for z in (22, 25, 28, 31):
        for x in list(range(6, 18)) + list(range(25, 37)): g.chair(x, F + 1, z, 'north', 'crimson') if (x + z) % 7 else None
    for x in (2, 40):
        g.box(2 if x == 2 else 37, F + 7, 18, 5 if x == 2 else 40, F + 7, 38, 'dark_oak_planks'); g.box(5 if x == 2 else 37, F + 8, 18, 5 if x == 2 else 37, F + 8, 38, 'gold_block')
        for z in (19, 25, 31, 37): g.box(5 if x == 2 else 37, F + 1, z, 5 if x == 2 else 37, F + 6, z, 'stripped_dark_oak_log'); g.set(5 if x == 2 else 37, F + 9, z, 'candle[candles=3,lit=true]')
    g.box(C, F + 13, 26, C, F + 17, 26, 'chain'); g.sphere(C, F + 11, 26, 2.4, 'shroomlight', squash=.6); g.ring(C, F + 11, 26, 4, 'gold_block')
    g.rug(C - 2, F + 1, 16, C + 2, 39, 'red', 'yellow'); foes(g, (10, F + 3, 9), (32, F + 3, 9), (21, F + 3, 8), (21, 19), (11, 19), (31, 19), (21, 34), (9, 34), (33, 34)); tricks(g, (C, 22)); g.box(C - 12, F + 3, 4, C + 12, F + 8, 8, 'air'); exits(g, 'gold_block', z=4, y=F + 2, xs=(C - 9, C, C + 9)); enter(g, z=37); prize(g, C, 21)


@build('room_rink', **HALL)
def _(g):
    isle(g, 'snow_block', mix(('packed_ice', 2), ('stone', 3)), 21); g.where(0, F, 0, 42, F, 42, lambda X, Y, Z: ((X - C) / 16) ** 2 + ((Z - C) / 13) ** 2 <= 1, mix(('ice', 5), ('packed_ice', 3))); g.where(0, F - 1, 0, 42, F - 1, 42, lambda X, Y, Z: ((X - C) / 17) ** 2 + ((Z - C) / 14) ** 2 <= 1, 'blue_ice')
    for x, z, h in ((5, 14, 9), (37, 13, 10), (4, 27, 7), (38, 28, 9), (9, 36, 8), (33, 36, 7), (8, 7, 8), (34, 7, 7)):
        g.tree(x, F + 1, z, 'spruce', h)
    g.cyl(C, F, 21, 3, 1, 'spruce_planks'); g.cyl(C, F + 1, 21, 3, 1, 'dark_oak_fence', t=1); g.box(C - 3, F + 1, 21, C + 3, F + 1, 21, 'air'); [g.box(C + a, F + 1, 21 + b, C + a, F + 5, 21 + b, 'stripped_spruce_log') for a, b in ((-2, -2), (2, -2), (-2, 2), (2, 2))]; g.cone(C, F + 6, 21, 4, 4, 'cyan_terracotta'); g.set(C, F + 5, 21, 'lantern[hanging=true]')
    for x, z in ((12, 12), (30, 12), (12, 30), (30, 30)): g.lamp_post(x, F + 1, z, 4, 'spruce_fence')
    for a, b in (((12, F + 5, 12), (30, F + 5, 12)), ((12, F + 5, 30), (30, F + 5, 30))): [g.soft(x, F + 5 - (1 if 14 < x < 28 else 0), a[2], 'chain[axis=x]') for x in range(13, 30)]
    for x, z in ((14, 36), (28, 36)): g.sphere(x, F + 2, z, 1.7, 'snow_block'); g.sphere(x, F + 4, z, 1.1, 'snow_block'); g.set(x, F + 6, z, 'black_wool'); g.set(x, F + 4, z - 1, 'orange_wool')
    g.where(0, F + 1, 0, 42, F + 1, 42, lambda X, Y, Z: (np.hypot(X - C, Z - C) < 19) & (g.noise(X, Z, 4, 3) > .35) & (((X - C) / 16) ** 2 + ((Z - C) / 13) ** 2 > 1.1), 'snow[layers=2]')
    foes(g, *[p for p in AROUND if p != (21, 21)]); tricks(g, (C, C)); exits(g, 'spruce_planks', z=4); enter(g); prize(g, C, 28)


@build('room_rooftops', **HALL)
def _(g):
    def house(x0, z0, x1, z1, top, wall, roof, flat=False):
        g.box(x0 + 1, 0, z0 + 1, x1 - 1, top - 1, z1 - 1, wall)
        for x in range(x0 + 2, x1 - 1, 3):
            for y in range(1, top - 1, 3): g.set(x, y, z1 - 1, 'yellow_stained_glass'); g.set(x, y, z0 + 1, 'yellow_stained_glass')
        g.box(x0, top, z0, x1, top, z1, roof)
        g.walls(x0, top + 1, z0, x1, top + 1, z1, 'deepslate_tile_wall') if flat else None
    house(9, 9, 33, 33, F, 'deepslate_bricks', mix(('deepslate_tiles', 5), ('cracked_deepslate_tiles', 1))); house(1, 3, 9, 15, F, 'bricks', 'cut_copper'); house(33, 3, 41, 15, F, 'light_gray_terracotta', 'oxidized_cut_copper'); house(0, 22, 9, 36, F + 1, 'white_terracotta', 'dark_prismarine'); house(33, 22, 42, 36, F + 1, 'bricks', 'polished_deepslate')
    house(12, 33, 30, 42, F, 'stone_bricks', 'deepslate_tiles'); house(6, 0, 36, 9, F, 'stone_bricks', 'deepslate_tiles')
    for x, z, h in ((13, 13, 5), (29, 14, 6), (14, 29, 4), (28, 28, 5), (5, 28, 5), (38, 29, 6)): g.chimney(x, F + 1, z, h, 'bricks')
    for x, z in ((12, 21), (30, 21), (21, 13), (21, 31)): g.box(x, F + 1, z, x, F + 5, z, 'iron_bars'); g.set(x, F + 6, z, 'lightning_rod'); g.set(x, F + 1, z, 'waxed_copper_block')
    g.cyl(37, F + 1, 8, 3, 5, 'spruce_planks'); g.cone(37, F + 6, 8, 3.6, 3, 'cut_copper'); g.box(16, F + 1, 20, 19, F + 2, 22, 'glass'); g.box(16, F, 20, 19, F, 22, 'shroomlight')
    for x in range(10, 33): g.set(x, F + 4 - (1 if 15 < x < 28 else 0), 25, 'chain[axis=x]'); g.box(x, F + 1 + 1, 25, x, F + 2 + (0 if 15 < x < 28 else 1), 25, ('white_wool', 'light_blue_wool', 'red_wool')[x // 3 % 3]) if x % 3 and 15 < x < 28 else None
    g.box(10, F + 1, 25, 10, F + 4, 25, 'spruce_fence'); g.box(32, F + 1, 25, 32, F + 4, 25, 'spruce_fence')
    foes(g, (15, 16), (27, 17), (21, 17), (15, 24), (27, 24), (5, 9), (37, 12), (4, F + 2, 25), (38, F + 2, 25)); tricks(g, (12, 21), (30, 21), (21, 13), (21, 31)); exits(g, 'deepslate_bricks', z=2, xs=(C - 9, C, C + 9)); enter(g, z=38); prize(g, C, 27)


@build('room_aquarium', **HALL)
def _(g):
    shell(g, 'dark_prismarine', mix(('prismarine_bricks', 4), ('dark_prismarine', 2)), 'dark_prismarine', h=18)
    for x0, x1 in ((2, 8), (34, 40)):
        g.box(x0, F + 1, 4, x1, F + 16, 38, 'water'); q = x1 + 1 if x0 == 2 else x0 - 1; g.box(q, F + 1, 4, q, F + 16, 38, 'light_blue_stained_glass'); g.box(x0, F + 1, 4, x1, F + 1, 38, 'sand')
        for z in range(4, 39, 7): g.box(q, F + 1, z, q, F + 16, z, 'prismarine_bricks')
        for z in range(6, 38, 3): x = x0 + 1 + z % 5; g.box(x, F + 2, z, x, F + 3 + z % 6, z, ('tube_coral_block', 'brain_coral_block', 'fire_coral_block', 'horn_coral_block', 'bubble_coral_block')[z % 5]); g.set(x0 + 3, F + 2, z, 'sea_lantern') if z % 2 else None
    for x in range(9, 34): d = abs(x - C) / 12.5; y = F + 9 + round(6 * math.sqrt(max(0, 1 - d * d))); g.box(x, y, 4, x, y, 38, 'light_blue_stained_glass'); g.box(x, y + 1, 4, x, F + 17, 38, 'water') if y < F + 16 else None
    for i in range(18): t = i / 17; r = 2.6 * math.sin(math.pi * min(1, t * 1.15 + .08)) + .5; g.sphere(12 + 17 * t, F + 16.2, 21 + 2 * math.sin(t * 5), max(.6, r * .45), 'bone_block')
    for z in (10, 21, 32): g.ring(C, F, z, 3, 'sea_lantern')
    for x, z in ((13, 15), (29, 15), (13, 28), (29, 28)): g.cyl(x, F + 1, z, 1, 1, 'prismarine_bricks'); g.box(x, F + 2, z, x, F + 3, z, 'dark_prismarine'); g.set(x, F + 4, z, 'sea_lantern')
    for x, z in ((17, 12), (25, 31)): g.chair(x, F + 1, z, 'south', 'warped'); g.chair(x + 1, F + 1, z, 'south', 'warped')
    foes(g, (14, 11), (28, 11), (12, 21), (30, 21), (14, 32), (28, 32), (21, 10), (17, 18), (25, 18)); tricks(g, (C, C)); exits(g, 'prismarine_bricks', z=3, xs=(C - 8, C, C + 8)); enter(g); prize(g, C, 26)
    dry(g, 'light_blue_stained_glass')


@build('room_chess', **HALL)
def _(g):
    isle(g, 'blackstone', 'blackstone', 22, deep=3); g.box(4, F, 4, 38, F, 38, 'polished_blackstone'); g.where(6, F, 6, 37, F, 37, lambda X, Y, Z: (X >= 6) & (Z >= 6), lambda x, y, z: 'museum:marble' if ((x - 6) // 4 + (z - 6) // 4) % 2 else 'polished_deepslate')
    def piece(x, z, m, k):
        g.cyl(x, F + 1, z, 1.5, 1, m); g.box(x, F + 2, z, x, F + 5, z, m); g.cyl(x, F + 3, z, 1, 2, m)
        if k == 0: g.sphere(x, F + 6, z, 1.2, m)
        if k == 1: g.cyl(x, F + 6, z, 1.5, 2, m); [g.set(x + a, F + 8, z + b, m) for a, b in ((-1, -1), (1, -1), (-1, 1), (1, 1))]
        if k == 2: g.cone(x, F + 6, z, 1.6, 4, m); g.set(x, F + 10, z, m)
        if k == 3: g.cyl(x, F + 6, z, 1.4, 4, m); g.box(x - 1, F + 11, z, x + 1, F + 11, z, 'gold_block'); g.box(x, F + 10, z, x, F + 12, z, 'gold_block')
        if k == 4: g.box(x, F + 6, z - 1, x, F + 8, z + 1, m); g.box(x, F + 7, z + 1, x, F + 8, z + 2, m); g.set(x, F + 9, z, m)
    W, B = 'smooth_quartz', 'black_concrete'
    for x, z, m, k in ((8, 8, B, 1), (12, 8, B, 4), (32, 8, B, 2), (36, 8, B, 1), (8, 36, W, 1), (13, 36, W, 2), (31, 36, W, 4), (36, 36, W, 1), (16, 20, W, 0), (28, 16, B, 0), (12, 28, B, 0), (32, 26, W, 0), (24, 28, W, 3)): piece(x, z, m, k)
    g.line((17, F + 1, 13), (23, F + 1, 11), B, 1); g.sphere(24, F + 1, 11, 1.2, B)
    for x, z in ((5, 5), (37, 5), (5, 37), (37, 37)): g.box(x, F + 1, z, x, F + 3, z, 'polished_blackstone_wall'); g.set(x, F + 4, z, 'soul_lantern')
    foes(g, (14, 13), (28, 12), (20, 16), (10, 21), (33, 20), (20, 25), (14, 32), (28, 32), (24, 21)); tricks(g, (6, 6), (38, 38)); exits(g, 'polished_blackstone_bricks', z=3); enter(g); prize(g, C, 24)


@build('room_kitchen', **HALL)
def _(g):
    g.box(0, F - 2, 0, 42, F - 1, 42, 'stripped_oak_wood'); g.box(0, F, 0, 42, F, 42, 'white_concrete'); g.where(0, F, 0, 42, F, 42, lambda X, Y, Z: ((X % 7 == 0) | (Z % 7 == 0)), 'light_gray_concrete'); g.box(0, F - 3, 0, 42, F - 3, 42, 'oak_planks')
    g.box(0, F + 1, 0, 42, F + 18, 0, 'light_blue_glazed_terracotta'); g.where(0, F + 1, 0, 42, F + 18, 0, lambda X, Y, Z: ((X % 5 == 0) | (Y % 5 == 0)), 'white_concrete')
    at = [(11, 15), (31, 15), (11, 29), (31, 29)]
    g.box(4, F, 8, 38, F, 36, 'black_concrete')
    for x, z in at: g.ring(x, F, z, 5, 'gray_concrete'); g.ring(x, F, z, 3, 'magma_block'); g.set(x, F, z, 'magma_block')
    g.tube(31, F + 1, 15, 4, 6, 'iron_block', t=1, inside=None); g.cyl(31, F + 1, 15, 3, 5, 'orange_concrete'); g.cyl(31, F + 1, 15, 4, 1, 'gray_concrete', t=1); g.line((35, F + 5, 15), (41, F + 5, 15), 'polished_blackstone', 1)
    for x, h, c in ((4, 9, 'red_concrete'), (9, 11, 'lime_concrete'), (36, 10, 'yellow_concrete')): g.cyl(x, F + 1, 4, 2, h, c); g.cyl(x, F + 1 + h, 4, 1, 2, 'white_concrete'); g.cyl(x, F + 4, 4, 2, 3, 'white_concrete')
    g.box(38, F + 1, 24, 41, F + 7, 32, 'stripped_dark_oak_wood')
    for z in (25, 28, 31): g.box(39, F + 8, z, 40, F + 13, z, 'black_concrete')
    g.box(4, F + 1, 20, 13, F + 1, 24, 'oak_planks'); g.box(6, F + 2, 21, 8, F + 3, 23, 'orange_concrete'); g.box(10, F + 2, 21, 10, F + 2, 23, 'orange_concrete'); g.box(12, F + 2, 21, 12, F + 2, 23, 'orange_concrete')
    for x in range(6, 38, 6): g.box(x, F + 14, 2, x, F + 18, 2, 'chain'); g.set(x, F + 13, 2, 'lantern[hanging=true]')
    for x, z in ((21, 22), (22, 23), (20, 24)): g.box(x, F + 1, z, x, F + 1, z, 'white_concrete')
    foes(g, *[p for p in AROUND if p not in ((32, 12), (30, 30))], (36, 21), (24, 33)); tricks(g, *[p for p in at if p != (31, 15)], (21, 21), (21, 33), (21, 11)); exits(g, 'white_concrete', z=3, xs=(C - 6, C, C + 6)); enter(g, z=39); prize(g, C, 26)


@build('room_lost_property', **HALL)
def _(g):
    shell(g, 'stripped_spruce_wood', 'smooth_stone', 'spruce_planks', h=17); ribs(g, 'dark_oak_log', 16, 8)
    pile = mix(('workshop:drawers', 1), ('last_migration:packing_crate', 4), ('barrel[facing=up]', 2), ('brown_wool', 1), ('museum:packing_crate', 3), ('borrowed_moon:filing_drawer', 2))
    for x0, x1 in ((3, 5), (37, 39)):
        for y in (1, 5, 9, 13): g.box(x0, F + y, 5, x1, F + y, 38, 'spruce_slab[type=top]'); g.where(x0, F + y + 1, 5, x1, F + y + 3, 38, lambda X, Y, Z, y=y: g.noise(Z + X * 5, X * 3 + y, 3, y) > (Y - F - y - 1) * .35 - .35, pile)
        for z in range(5, 39, 8): g.box(x0, F + 1, z, x1, F + 16, z, 'dark_oak_log')
    for z, d in ((14, 'east'), (28, 'west')):
        g.box(6, F, z - 1, 36, F, z + 1, f'belt_{d}'); g.box(6, F, z - 2, 36, F, z - 2, 'iron_block'); g.box(6, F, z + 2, 36, F, z + 2, 'iron_block')
        for x in (6, 36): g.box(x, F + 1, z - 2, x, F + 4, z + 2, 'borrowed_moon:staple_iron_plate'); g.box(x, F + 1, z - 1, x, F + 3, z + 1, 'black_concrete')
    for x, z, h in ((13, 21, 4), (30, 22, 5), (12, 35, 3), (26, 8, 3)): g.cone(x, F + 1, z, 3.4, h, pile, r2=.8)
    for x, z, c in ((22, 19, 'red'), (18, 24, 'blue'), (26, 33, 'yellow')): g.box(x, F + 1, z, x, F + 3, z, 'dark_oak_fence'); g.cone(x, F + 4, z, 2.4, 2, f'{c}_wool', r2=.6)
    for z in (10, 21, 32): g.hanging_lamp(C, F + 16, z, 6); g.hanging_lamp(13, F + 16, z, 5); g.hanging_lamp(29, F + 16, z, 5)
    foes(g, (21, 10), (13, 10), (27, 18), (17, 18), (21, 21), (9, 24), (33, 18), (21, 33), (27, 25)); tricks(g, (C, 14), (C, 28)); exits(g, 'stripped_dark_oak_wood', z=3); enter(g); prize(g, C, 23)


@build('room_observatory', **HALL)
def _(g):
    w = mix(('polished_deepslate', 5), ('deepslate_tiles', 2)); g.disc(C, F - 1, C, 21, 'deepslate'); g.disc(C, F, C, 20, 'blue_concrete'); g.ring(C, F, C, 19, 'museum:brass'); g.ring(C, F, C, 13, 'museum:brass'); g.ring(C, F, C, 7, 'museum:brass'); g.cyl(C, F, C, 20, 9, w, t=2); g.disc(C, F, C, 18, 'blue_concrete')
    g.ring(C, F, C, 16, 'museum:brass'); g.ring(C, F, C, 11, 'museum:brass'); g.ring(C, F, C, 6, 'museum:brass'); g.cyl(C, F + 9, C, 20, 1, 'museum:brass', t=2); g.dome(C, F + 9, C, 20, 'waxed_oxidized_copper', t=1, h=10, inside=None); g.box(C - 6, F + 10, 0, C + 6, 23, 30, 'air')
    for i, (x, z) in enumerate(((8, 8), (15, 30), (30, 11), (27, 33), (12, 17), (33, 24), (19, 12), (24, 26), (10, 25))): g.set(x, F, z, 'sea_lantern') if g.get(x, F, z) == 'blue_concrete' else None
    g.cyl(C, F + 1, C, 3, 2, 'polished_blackstone_bricks'); g.cyl(C, F + 3, C, 1, 3, 'museum:brass'); g.line((C, F + 5, C + 5), (C, F + 15, C - 10), 'museum:brass', 1.7); g.line((C, F + 14, C - 9), (C, F + 16, C - 12), 'black_concrete', 2.2); g.sphere(C, F + 16, C - 13, 1.6, 'light_blue_stained_glass')
    for r, y, a, m, q in ((13, 7, .4, 'orange_concrete', 1.3), (14, 8, 2.2, 'light_blue_concrete', 1.8), (12, 6, 3.9, 'red_concrete', 1), (14, 9, 5.2, 'sandstone', 2)): x, z = C + r * math.cos(a), C + r * math.sin(a); g.sphere(x, F + y, z, q, m); g.box(x, F + y + 2, z, x, F + 11, z, 'chain')
    for k in range(8): a = k * math.pi / 4 + .39; x, z = C + round(17 * math.cos(a)), C + round(17 * math.sin(a)); g.box(x, F + 1, z, x, F + 5, z, 'bookshelf') if k % 2 else g.set(x, F + 1, z, 'lectern[facing=south]'); g.soft(x, F + 6, z, 'lantern') if k % 2 else None
    foes(g, (13, 12), (29, 12), (9, 21), (33, 21), (13, 30), (29, 30), (21, 10), (16, 15), (26, 15)); tricks(g, (C, C)); exits(g, 'polished_deepslate', z=5, xs=(C - 8, C, C + 8)); enter(g, z=36); prize(g, C, 28)


@build('room_blueprint', **HALL)
def _(g):
    bl, ln = 'worldkeepers:blueprint', 'museum:construction_line'; isle(g, bl, 'worldkeepers:blueprint', 21, deep=1); g.where(0, F, 0, 42, F, 42, lambda X, Y, Z: ((X % 6 == 3) | (Z % 6 == 3)) & (np.hypot(X - C, Z - C) < 19), ln)
    def wire(x0, z0, x1, z1, h, roof=True):
        for x in (x0, x1):
            for z in (z0, z1): g.box(x, F + 1, z, x, F + h, z, ln)
        g.walls(x0, F + h, z0, x1, F + h, z1, ln)
        if roof: m = (z0 + z1) // 2; k = (z1 - z0) // 2; [(g.line((x, F + h, z0), (x, F + h + k, m), ln), g.line((x, F + h, z1), (x, F + h + k, m), ln)) for x in (x0, x1)]; g.box(x0, F + h + k, m, x1, F + h + k, m, ln)
    wire(5, 13, 13, 21, 6); wire(29, 15, 37, 25, 7); wire(13, 28, 21, 36, 5); wire(24, 6, 30, 12, 9, False)
    g.box(6, F + 1, 13, 12, F + 3, 13, 'worldkeepers:paper'); g.box(37, F + 1, 16, 37, F + 6, 20, 'bricks'); g.box(29, F + 1, 25, 33, F + 4, 25, 'worldkeepers:paper'); g.box(14, F + 1, 36, 20, F + 2, 36, 'spruce_planks')
    g.line((8, F + 1, 30), (12, F + 13, 26), 'yellow_concrete', .9); g.line((12, F + 13, 26), (12, F + 15, 26), 'birch_planks', .7); g.set(12, F + 16, 26, 'black_concrete'); g.line((8, F, 30), (8, F + 1, 30), 'pink_concrete', 1)
    g.line((33, F + 1, 31), (33, F + 9, 31), 'iron_block'); g.line((30, F + 1, 34), (33, F + 9, 31), 'iron_block'); g.set(33, F + 10, 31, 'iron_block')
    for x, z in ((17, 17), (26, 28), (24, 17)): g.set(x, F + 1, z, 'worldkeepers:paper'); g.set(x, F + 2, z, 'worldkeepers:paper_slab[type=bottom]')
    for x, z in ((9, 8), (33, 9), (7, 27), (35, 29), (21, 12)): g.box(x, F + 1, z, x, F + 3, z, ln); g.set(x, F + 4, z, 'workshop:paper_lamp')
    foes(g, *AROUND); tricks(g, (C, C)); exits(g, 'worldkeepers:chalk', z=3); enter(g); prize(g, C, 24)


@build('room_bellows', **HALL)
def _(g):
    isle(g, mix(('oak_planks', 3), ('spruce_planks', 1)), 'stripped_oak_wood', 21); g.ring(C, F, C, 20, 'dark_oak_planks', t=2)
    g.ring(3, F + 9, C, 9, 'dark_oak_planks', t=2, axis='x'); g.ring(4, F + 9, C, 9, 'copper_block', t=1, axis='x'); g.sphere(4, F + 9, C, 1.6, 'museum:brass')
    for k in range(6): a = k * math.pi / 3 + .3; g.line((4, F + 9, C), (4, round(F + 9 + 8 * math.sin(a)), round(C + 8 * math.cos(a))), 'white_wool', 1); g.line((3, F + 9, C), (3, round(F + 9 + 8 * math.sin(a)), round(C + 8 * math.cos(a))), 'spruce_planks')
    for k in range(5): g.box(35 + k, F + 1 + k, 14 + k, 40, F + 12 - k, 28 - k, 'red_wool' if k % 2 else 'brown_wool')
    g.box(34, F + 1, 12, 34, F + 13, 30, 'dark_oak_planks')
    for x, z in ((12, 13), (28, 14), (13, 29), (27, 29)): g.box(x, F + 1, z, x, F + 7, z, 'stripped_oak_log'); g.box(x + 1, F + 6, z, x + 4, F + 7, z, ('red_wool', 'yellow_wool')[x % 2]); g.set(x, F + 8, z, 'lantern')
    for x, z in ((17, 21), (25, 24), (21, 14)): g.box(x, F + 1, z - 1, x, F + 2, z + 1, 'last_migration:packing_crate')
    g.sphere(C, F + 13, 22, 5.4, mix(('black_concrete', 4), ('magma_block', 2), ('brown_concrete', 2))); g.sphere(C, F + 13, 22, 3, 'shroomlight')
    for a, b in ((-1, -1), (1, -1), (-1, 1), (1, 1)): g.line((C + a * 4, F + 13, 22 + b * 4), (C + a * 13, F + 4, 22 + b * 13), 'waxed_copper_block'); g.box(C + a * 13, F + 1, 22 + b * 13, C + a * 13, F + 4, 22 + b * 13, 'waxed_cut_copper')
    for a in range(0, 360, 30): g.line((C + round(5 * math.cos(math.radians(a))), F + 13 + round(5 * math.sin(math.radians(a))), 22), (C + round(7 * math.cos(math.radians(a))), min(22, F + 13 + round(7 * math.sin(math.radians(a)))), 22), 'museum:brass')
    g.line((33, F + 6, C), (C + 5, F + 12, 22), 'copper_block', 1)
    for x, z in ((8, 30), (30, 34), (12, 8)): g.crates(x, F + 1, z, 4, mix(('coal_block', 2), ('last_migration:packing_crate', 2)))
    g.ring(C, F, 22, 6, 'waxed_copper_block'); g.ring(C, F, 22, 14, 'waxed_copper_block')
    foes(g, (12, 16), (28, 11), (9, 26), (30, 20), (15, 33), (29, 32), (21, 10), (17, 16), (25, 18)); tricks(g, (5, F + 1, C)); exits(g, 'dark_oak_planks', z=3); enter(g); prize(g, C, 27)


@build('room_toybox', **HALL)
def _(g):
    g.box(0, F - 2, 0, 42, F - 1, 42, 'oak_planks'); g.box(1, F, 1, 41, F, 41, 'light_blue_wool'); g.where(1, F, 1, 41, F, 41, lambda X, Y, Z: np.hypot(X - C, Z - C) < 13, 'yellow_wool'); g.where(1, F, 1, 41, F, 41, lambda X, Y, Z: np.hypot(X - C, Z - C) < 8, 'red_wool')
    for x in (0, 42): g.box(x, F, 0, x, F + 12, 42, 'stripped_birch_wood')
    g.box(0, F, 0, 42, F + 12, 0, 'stripped_birch_wood'); g.box(0, F + 12, 0, 0, F + 12, 42, 'red_concrete'); g.box(42, F + 12, 0, 42, F + 12, 42, 'red_concrete'); g.box(0, F + 12, 0, 42, F + 12, 0, 'red_concrete')
    def cube(x, y, z, r, m, t): g.box(x, y, z, x + r, y + r, z + r, m); g.walls(x, y, z, x + r, y, z + r, t); g.walls(x, y + r, z, x + r, y + r, z + r, t); [g.box(x + a, y, z + b, x + a, y + r, z + b, t) for a in (0, r) for b in (0, r)]
    cube(5, F + 1, 8, 4, 'white_wool', 'red_concrete'); cube(10, F + 1, 7, 4, 'white_wool', 'blue_concrete'); cube(7, F + 6, 7, 4, 'white_wool', 'yellow_concrete'); cube(33, F + 1, 27, 5, 'white_wool', 'lime_concrete'); cube(5, F + 1, 31, 3, 'white_wool', 'orange_concrete')
    for i, (r, m) in enumerate(((4, 'red_concrete'), (3.4, 'orange_concrete'), (2.8, 'yellow_concrete'), (2.2, 'lime_concrete'), (1.6, 'blue_concrete'))): g.cyl(33, F + 1 + i * 2, 13, r, 2, m)
    g.sphere(33, F + 12, 13, 1.4, 'red_concrete')
    g.sphere(12, F + 4, 24, 3.4, 'red_wool'); g.where(8, F, 20, 16, F + 8, 28, lambda X, Y, Z: (np.sqrt((X - 12) ** 2 + (Y - F - 4) ** 2 + (Z - 24) ** 2) <= 3.7) & (abs(Y - F - 4) < 1), 'white_wool')
    for x, z in ((21, 15), (15, 30), (28, 23), (27, 34), (17, 11)): g.box(x - 1, F, z - 1, x + 1, F, z + 1, 'spring_quilt')
    for k in range(40): a = k * math.pi / 20; g.set(C + round(16 * math.cos(a)), F + 1, C + round(16 * math.sin(a)), 'light_gray_carpet') if g.free(C + round(16 * math.cos(a)), F + 1, C + round(16 * math.sin(a))) else None
    for x, z in ((37, 38), (38, 6), (4, 38), (21, 6)): g.box(x, F + 1, z, x, F + 3, z, 'yellow_concrete'); g.set(x, F + 4, z, 'shroomlight')
    foes(g, (17, 14), (27, 12), (21, 21), (20, 10), (30, 20), (9, 18), (22, 33), (32, 36), (13, 35)); tricks(g, (C, C)); exits(g, 'stripped_birch_wood', z=1, xs=(C - 6, C, C + 6), deep=0); enter(g, z=39); prize(g, C, 26)


@build('room_gallery', **HALL)
def _(g):
    shell(g, 'museum:gallery_panel', 'museum:parquet', 'museum:marble', h=18, dado='museum:marble', trim='museum:brass'); ribs(g, 'museum:marble', 17, 8); g.box(12, F + 18, 6, 30, F + 18, 36, 'museum:skylight')
    for i in range(22): t = i / 21; g.sphere(10 + 22 * t, F + 12 + 1.6 * math.sin(t * 3), 21, .9, 'bone_block')
    for i in range(3, 15): t = i / 21; q = 3.4 * math.sin((i - 2) / 13 * math.pi); X = 10 + 22 * t; [g.line((X, F + 12, 21 + s), (X, F + 12 - q, 21 + s * q), 'bone_block') for s in (-1, 1)]
    g.sphere(33, F + 13, 21, 2, 'bone_block'); g.box(34, F + 11, 20, 37, F + 12, 22, 'bone_block'); g.set(34, F + 14, 20, 'black_concrete'); g.set(34, F + 14, 22, 'black_concrete'); g.box(14, F + 14, 21, 14, F + 17, 21, 'chain'); g.box(29, F + 15, 21, 29, F + 17, 21, 'chain')
    arts = (('orange_concrete', 'yellow_concrete'), ('blue_concrete', 'light_blue_concrete'), ('green_concrete', 'lime_concrete'), ('black_concrete', 'red_concrete'))
    for i, z in enumerate((11, 19, 27, 34)):
        for x, w in ((2, 1), (40, -1)): g.box(x, F + 5, z - 2, x, F + 10, z + 2, 'gold_block'); a = arts[(i + (x > 9) * 2) % 4]; g.box(x, F + 6, z - 1, x, F + 9, z + 1, mix((a[0], 2), (a[1], 1)))
    for x, z, t in ((12, 14, 'amethyst_block'), (30, 14, 'workshop:last_parts_jar'), (12, 28, 'lightning_rod'), (30, 28, 'dragon_egg'), (21, 14, 'workshop:two_cups')): g.box(x, F + 1, z, x, F + 2, z, 'museum:plinth_stone'); g.set(x, F + 3, z, t); [g.set(x + a, F + 1, z + b, 'museum:rope_barrier') for a, b in ((-2, -2), (2, -2), (-2, 2), (2, 2))]
    for z in (9, 33):
        for x in (10, 32): g.box(x, F + 14, z, x, F + 17, z, 'chain'); g.set(x, F + 13, z, 'museum:gallery_lamp')
    g.ring(C, F, 21, 9, 'museum:brass'); g.disc(C, F, 21, 5, 'museum:verde'); g.ring(C, F, 21, 5, 'museum:brass'); g.disc(C, F, 21, 2, 'museum:mosaic')
    for x, z in ((17, 32), (25, 32), (17, 10), (25, 10)): g.set(x, F + 1, z, 'museum:visitors_bench')
    for x, z, w, h in ((8, 24, 2, 3), (33, 17, 2, 2), (33, 30, 1, 3)): g.box(x, F + 1, z, x + w, F + h, z + 2, 'museum:dust_sheet'); g.set(x + w // 2, F + h + 1, z + 1, 'museum:dust_sheet')
    for x, z in ((7, 12), (8, 13), (35, 36), (34, 37)): g.set(x, F + 1, z, 'museum:packing_crate')
    g.box(24, F + 1, 25, 27, F + 1, 26, 'gold_block'); g.box(25, F + 1, 25, 26, F + 1, 26, 'cyan_concrete'); g.set(28, F + 1, 25, 'museum:packing_straw')
    foes(g, (9, 10), (33, 10), (21, 10), (8, 21), (34, 21), (16, 20), (26, 22), (15, 34), (27, 34)); tricks(g, (3, F + 1, 16), (39, F + 1, 24)); exits(g, 'museum:marble', z=2, trim='museum:brass'); enter(g); prize(g, C, 27)


# --- quiet halls ------------------------------------------------------------------------------------------------------
def stands(g, *at, y=F + 1): [g.mark('point:stand', x, y, z) for x, z in at]


@build('room_tea', **HALL)
def _(g):
    isle(g, mix(('grass_block', 4), ('moss_block', 2), ('podzol', 1)), 'dirt', 17, z=22); g.house(11, F + 1, 13, 31, 27, h=6, wall='white_terracotta', frame='dark_oak_log', roof='dark_oak_planks', base='mossy_cobblestone', floor='spruce_planks', door='south', furnish=False, along='x', pitch=1)
    g.box(13, F + 1, 15, 29, F + 6, 25, 'air'); g.box(12, F + 1, 27, 30, F + 5, 27, 'air'); [g.box(x, F + 1, 27, x, F + 6, 27, 'dark_oak_log') for x in (11, 17, 25, 31)]; g.box(11, F + 6, 27, 31, F + 6, 27, 'dark_oak_log')
    g.stove(16, F + 1, 14, 'south'); g.shelf(27, F + 1, 14, 5, 4, 'south'); g.box(24, F + 1, 14, 24, F + 5, 14, 'bricks'); g.set(22, F + 1, 14, 'campfire[lit=true]'); g.box(20, F + 1, 13, 20, F + 6, 14, 'bricks'); g.box(21, F + 5, 13, 24, F + 8, 14, 'bricks'); g.box(21, F + 1, 13, 23, F + 4, 13, 'bricks')
    g.box(14, F + 1, 22, 15, F + 1, 24, 'brown_wool'); g.box(13, F + 1, 21, 13, F + 2, 25, 'brown_wool'); g.box(27, F + 1, 21, 28, F + 1, 25, 'green_wool'); g.box(29, F + 1, 20, 29, F + 2, 26, 'green_wool'); g.rug(17, F + 1, 18, 25, 25, 'red', 'orange')
    for x in (15, 21, 27): g.hanging_lamp(x, F + 7, 20, 2)
    g.tree(8, F + 1, 32, 'cherry', 6); g.tree(34, F + 1, 32, 'cherry', 7); g.lamp_post(16, F + 1, 34, 4); g.lamp_post(26, F + 1, 34, 4); g.path([(C, F, 38), (C, F, 28)], 'cobblestone', 3)
    for i in range(40):
        x, z = g.rng.integers(5, 38, 2)
        if g.get(x, F, z) in ('grass_block', 'moss_block') and g.get(x, F + 1, z) is None: g.set(x, F + 1, z, ('short_grass', 'poppy', 'oxeye_daisy', 'fern')[i % 4])
    stands(g, (17, 21), (21, 20), (25, 21)); g.box(10, F, 5, 32, F, 9, 'cobblestone'); g.box(C - 1, F, 9, C + 1, F, 12, 'cobblestone')
    exits(g, 'mossy_cobblestone', z=6, xs=(C - 7, C, C + 7)); g.box(9, F, 8, 10, F, 28, 'cobblestone'); g.box(32, F, 8, 33, F, 28, 'cobblestone'); enter(g, z=36); prize(g, C, 23)


@build('room_shop', **HALL)
def _(g):
    shell(g, 'spruce_planks', 'museum:parquet', 'dark_oak_planks', x0=6, z0=4, x1=36, z1=40, h=10, dado='dark_oak_planks'); g.box(7, F + 1, 9, 35, F + 9, 9, 'air')
    pile = mix(('last_migration:packing_crate', 3), ('workshop:drawers', 1), ('barrel[facing=up]', 2), ('museum:dust_sheet', 1), ('bookshelf', 1), ('borrowed_moon:filing_drawer', 2))
    for z in range(9, 38, 4):
        for x, w in ((7, 8), (34, 35)): g.box(x, F + 1, z, w, F + 3 + z % 5, z + 2, pile)
    g.box(12, F + 1, 13, 30, F + 1, 13, 'dark_oak_planks'); g.box(12, F + 2, 13, 30, F + 2, 13, 'museum:velvet_carpet')
    for x in (12, 30): g.box(x, F + 1, 13, x, F + 6, 13, 'stripped_dark_oak_log')
    g.box(12, F + 7, 12, 30, F + 7, 14, 'red_wool'); g.where(12, F + 7, 12, 30, F + 7, 15, lambda X, Y, Z: X % 4 < 2, 'white_wool')
    for x in (13, 21, 29): g.hanging_lamp(x, F + 9, 20, 3); g.hanging_lamp(x, F + 9, 30, 3)
    for x, z in ((11, 34), (31, 34), (11, 18), (31, 18)): g.crates(x, F + 1, z, 5, pile)
    g.rug(C - 2, F + 1, 16, C + 2, 36, 'green', 'yellow'); g.mark('point:keeper', C, F + 1, 11)
    for i, (x, z, m) in enumerate(((12, 17, 'blue_wool'), (17, 26, 'red_wool'), (25, 18, 'yellow_wool'), (30, 27, 'purple_wool'), (13, 33, 'lime_wool'), (29, 35, 'orange_wool'), (C, 24, 'light_blue_wool'))):
        y = F + 6 + i % 2; g.disc(x, y, z, 2, m); g.disc(x, y + 1, z, 1, m); g.box(x, y - 3, z, x, y - 1, z, 'dark_oak_fence'); g.box(x, y + 2, z, x, F + 9, z, 'chain')
    for z in (12, 20, 28, 36):
        for x in (6, 36): g.box(x, F + 4, z, x, F + 8, z + 3, 'green_terracotta')
    for x, z in ((11, 26), (31, 24)): g.box(x, F + 1, z, x, F + 3, z, 'stripped_dark_oak_log'); g.ring(x, F + 5, z, 1.6, 'museum:brass', axis='x'); g.set(x, F + 5, z, 'pearlescent_froglight')
    stands(g, (13, 23), (17, 21), (21, 20), (25, 21), (29, 23)); exits(g, 'dark_oak_planks', z=5, xs=(C - 9, C, C + 9), deep=1); g.box(8, F + 1, 9, 11, F + 5, 14, 'air'); g.box(31, F + 1, 9, 34, F + 5, 14, 'air'); enter(g, z=36); prize(g, C, 24)


@build('room_vault', **HALL)
def _(g):
    w = 'polished_blackstone_bricks'; g.tube(C, F, C, 16, 14, w, t=2); g.disc(C, F, C, 14, 'polished_blackstone'); g.ring(C, F, C, 12, 'gold_block'); g.ring(C, F, C, 6, 'gold_block'); g.dome(C, F + 13, C, 16, 'museum:brass', t=1, h=6, inside=None)
    g.ring(C, F + 6, 35, 5, 'iron_block', t=2, axis='z'); g.ring(C, F + 6, 36, 6, 'museum:brass', t=1, axis='z'); g.box(C - 3, F + 1, 34, C + 3, F + 8, 37, 'air'); g.box(C - 3, F, 34, C + 3, F, 40, w)
    for k in range(10):
        a = k * math.pi / 5 + .3; x, z = C + round(12.5 * math.cos(a)), C + round(12.5 * math.sin(a))
        if z < 31 and z > 10: g.sphere(x, F + 1, z, 2, mix(('gold_block', 4), ('raw_gold_block', 2), ('yellow_concrete_powder', 1)), squash=.8); g.set(x, F + 3, z, 'lantern')
    for a in (.8, 2.3, 3.9, 5.4): x, z = C + round(9 * math.cos(a)), C + round(9 * math.sin(a)); g.column(x, F + 1, z, 11, 'gilded_blackstone', cap='polished_blackstone')
    g.cyl(C, F + 1, 20, 3, 1, 'museum:marble'); g.box(C, F + 12, C, C, F + 18, C, 'chain'); g.sphere(C, F + 11, C, 1.6, 'shroomlight'); g.mark('point:chest', C, F + 2, 20)
    stands(g, (16, 25), (21, 26), (26, 25)); g.box(C - 7, F + 1, 8, C + 7, F + 5, 10, 'air'); g.box(C - 7, F, 8, C + 7, F, 10, 'polished_blackstone'); exits(g, w, z=7, xs=(C - 6, C, C + 6)); enter(g, z=38); prize(g, C, 25)


@build('room_coin', **HALL)
def _(g):
    shell(g, 'crimson_planks', 'black_concrete', 'black_wool', x0=5, z0=2, x1=37, z1=40, h=14, dado='gold_block'); g.where(6, F, 3, 36, F, 39, lambda X, Y, Z: (X + Z) % 4 == 0, 'red_concrete')
    g.box(14, F + 1, 9, 28, F + 13, 12, 'red_concrete'); g.walls(14, F + 1, 9, 28, F + 13, 12, 'gold_block'); g.box(15, F + 2, 12, 27, F + 12, 12, 'red_concrete'); g.box(16, F + 6, 12, 26, F + 9, 12, 'black_concrete')
    for x, m in ((17, 'lime_concrete'), (21, 'gold_block'), (25, 'light_blue_concrete')): g.box(x - 1, F + 6, 13, x + 1, F + 9, 13, 'white_concrete'); g.box(x, F + 7, 13, x, F + 8, 13, m)
    for x in range(15, 28, 2): g.set(x, F + 11, 13, 'shroomlight'); g.set(x, F + 4, 13, 'shroomlight')
    g.box(19, F + 2, 13, 23, F + 2, 14, 'gold_block'); g.sphere(21, F + 1, 16, 1.6, mix(('gold_block', 3), ('raw_gold_block', 1)), squash=.5); g.box(29, F + 6, 12, 30, F + 6, 12, 'iron_block'); g.box(30, F + 6, 12, 30, F + 10, 12, 'iron_block'); g.sphere(30, F + 11, 12, 1, 'red_concrete')
    for x in (8, 34):
        for z in range(14, 38, 5): g.box(x, F + 1, z, x, F + 4, z + 1, 'purple_concrete'); g.set(x, F + 3, z, 'pearlescent_froglight'); g.set(x + (1 if x < C else -1), F + 1, z, 'crimson_stairs[facing=west]' if x < C else 'crimson_stairs[facing=east]')
    for x, z in ((14, 24), (28, 24), (14, 34), (28, 34)): g.hanging_lamp(x, F + 13, z, 5, 'shroomlight')
    stands(g, (16, 21), (21, 20), (26, 21))
    g.box(6, F + 1, 3, 12, F + 6, 8, 'air'); exits(g, 'crimson_planks', z=4, xs=(9, 33, C)); g.box(12, F, 3, 30, F, 8, 'black_concrete'); enter(g, z=36); prize(g, C, 23)


@build('room_portraits', **HALL)
def _(g):
    shell(g, 'museum:gallery_panel', 'museum:parquet', 'museum:gallery_panel', x0=8, z0=2, x1=34, z1=40, h=11, dado='dark_oak_planks', trim='museum:brass')
    faces = (('pink_terracotta', 'black_concrete'), ('light_gray_concrete', 'red_concrete'), ('sandstone', 'blue_concrete'), ('brown_terracotta', 'white_concrete'), ('lime_terracotta', 'black_concrete'), ('white_concrete', 'white_concrete'))
    for i, z in enumerate((9, 16, 23, 30, 36)):
        for x, k in ((9, i), (33, i + 3)): f, e = faces[k % 6]; g.box(x, F + 4, z - 2, x, F + 9, z + 2, 'gold_block'); g.box(x, F + 5, z - 1, x, F + 8, z + 1, f); g.set(x, F + 7, z - 1, e); g.set(x, F + 7, z + 1, e); g.set(x, F + 5, z, e)
    for z in (12, 20, 28, 35): g.hanging_lamp(C, F + 10, z, 3)
    g.rug(C - 2, F + 1, 8, C + 2, 38, 'museum:velvet_carpet', 'yellow'); g.box(14, F + 1, 13, 14, F + 1, 13, 'museum:plinth_stone'); g.set(14, F + 2, 13, 'workshop:two_cups'); g.set(28, F + 1, 13, 'museum:plinth_stone'); g.set(28, F + 2, 13, 'firstmark:dropped_lantern'); g.set(27, F + 1, 33, 'empty_throne:visitor_chair'); g.set(14, F + 1, 32, 'empty_throne:hat_stand')
    stands(g, (16, 19), (21, 18), (26, 19)); exits(g, 'museum:marble', z=3, xs=(C - 7, C, C + 7), trim='museum:brass'); enter(g, z=36); prize(g, C, 22)


@build('room_puzzle', **HALL)
def _(g):
    shell(g, 'workshop:pine_board', 'workshop:blueprint_tile', 'workshop:pine_board', h=12, dado='workshop:drawers', x0=5, z0=2, x1=37, z1=40); g.floor(6, F, 3, 36, 39, 'workshop:pine_board', border='workshop:chalk_step'); g.box(13, F, 13, 29, F, 29, 'gray_concrete'); g.walls(12, F, 12, 30, F, 30, 'museum:brass')
    for x in (6, 36):
        for z in (8, 18, 28, 36): g.box(x, F + 1, z, x, F + 11, z, 'workshop:pine_heartwood'); g.set(x + (1 if x < C else -1), F + 6, z, 'workshop:paper_lamp')
        for z in (13, 23, 32): g.set(x, F + 1, z, 'workshop:drafting_table'); g.set(x, F + 1, z + 1, 'workshop:drawers')
    g.box(12, F + 4, 3, 30, F + 10, 3, 'green_terracotta'); g.walls(11, F + 3, 3, 31, F + 11, 3, 'workshop:pine_heartwood'); g.line((14, F + 5, 3), (18, F + 9, 3), 'white_concrete'); g.line((22, F + 9, 3), (28, F + 9, 3), 'white_concrete'); g.line((22, F + 7, 3), (26, F + 7, 3), 'white_concrete')
    for z in (9, 21, 34): g.hanging_lamp(C, F + 11, z, 2, 'workshop:paper_lamp')
    for z in range(9, 38, 6):
        for x in (5, 37): g.box(x, F + 4, z - 1, x, F + 9, z + 2, 'light_blue_stained_glass'); [g.box(x, y, z - 2, x, y, z + 3, 'quartz_block') for y in (F + 3, F + 10)]
    for x, m in ((14, 'red_concrete'), (18, 'blue_concrete'), (24, 'yellow_concrete'), (28, 'lime_concrete')): g.box(x, F + 6, 4, x + 1, F + 7, 4, m)
    for x, z, m, q in ((12, 21, 'orange_concrete', 2.2), (30, 19, 'light_blue_concrete', 1.8), (C, 14, 'yellow_concrete', 2.6)): g.sphere(x, F + 9, z, q, m); g.box(x, F + 10, z, x, F + 11, z, 'chain')
    g.ring(30, F + 9, 19, 3, 'white_concrete')
    for x in (9, 14, 28, 33):
        for z in (33, 37): g.table(x, F + 1, z, 2, 1, 'oak'); g.chair(x, F + 1, z + 1, 'north', 'oak'); g.soft(x + 1, F + 2, z, 'candle[candles=2]')
    g.ring(C, F, 21, 11, 'workshop:chalk_step')
    stands(g, (15, 33), (21, 32), (27, 33)); g.mark('point:board', 13, F, 13); foes(g, (15, 15), (27, 15), (15, 27), (27, 27)); exits(g, 'workshop:pine_heartwood', z=4, xs=(C - 8, C, C + 8)); enter(g, z=37); prize(g, C, 32)


# --- arenas -----------------------------------------------------------------------------------------------------------
@build('arena_round', **BIG)
def _(g):
    c = 30; st = mix(('museum:marble', 7), ('polished_diorite', 2)); g.disc(c, F - 2, c, 29, 'blackstone'); g.disc(c, F - 1, c, 29, 'blackstone'); g.disc(c, F, c, 25, 'museum:dry_sand')
    for i in range(5): g.where(0, F, 0, 60, F + 2 + i * 2, 60, lambda X, Y, Z, i=i: ((d := np.hypot(X - c, Z - c)) > 25.3 + i) & (d <= 26.4 + i) | (d > 29.3) & (d <= 30.3), st)
    g.ring(c, F + 1, c, 25.6, 'museum:brass', t=1); g.ring(c, F, c, 12, 'museum:marble', t=1); g.ring(c, F, c, 3, 'museum:brass', t=1)
    for k in range(16):
        a = k * math.pi / 8 + .196; x, z = c + round(28.6 * math.cos(a)), c + round(28.6 * math.sin(a)); g.box(x, F + 8, z, x, F + 20, z, 'quartz_pillar'); g.set(x, F + 21, z, 'museum:gallery_lamp')
    g.where(0, F + 18, 0, 60, F + 19, 60, lambda X, Y, Z: ((d := np.hypot(X - c, Z - c)) > 27) & (d <= 30.3), 'museum:marble')
    for k in range(8): a = k * math.pi / 4; x, z = c + round(27 * math.cos(a)), c + round(27 * math.sin(a)); g.box(x, F + 11, z, x, F + 17, z, 'red_wool' if k % 2 else 'museum:velvet_drape')
    for k in range(60): a = k * math.pi / 30 + .05; i = k % 4; x, z = c + round((26 + i) * math.cos(a)), c + round((26 + i) * math.sin(a)); g.soft(x, F + 3 + i * 2, z, ('empty_throne:waiting_a', 'empty_throne:waiting_c', 'empty_throne:waiting_e', 'museum:exhibit_label')[k % 4]) if k % 3 else None
    exits(g, 'museum:marble', z=7, xs=(c - 8, c, c + 8), trim='museum:brass'); g.box(c - 11, F + 1, 8, c + 11, F + 6, 10, 'air'); g.box(c - 10, F, 7, c + 10, F, 10, 'museum:marble'); enter(g, c, 50); prize(g, c, 36); g.mark('point:center', c, F + 1, 26)
    foes(g, (18, 20), (42, 20), (18, 40), (42, 40), (30, 16), (14, 30), (46, 30))


@build('arena_dial', **BIG)
def _(g):
    c = 30; br = 'museum:brass'; g.cone(c, 0, c, 20, 4, 'deepslate_bricks', r2=26); g.disc(c, F - 1, c, 28, 'deepslate_bricks'); g.disc(c, F, c, 27, 'white_concrete'); g.ring(c, F, c, 28, br, t=2); g.ring(c, F, c, 18, 'light_gray_concrete')
    for k in range(60): a = k * math.pi / 30; q = 3 if k % 5 == 0 else 1; g.line((round(c + (26 - q) * math.cos(a)), F, round(c + (26 - q) * math.sin(a))), (round(c + 25 * math.cos(a)), F, round(c + 25 * math.sin(a))), 'black_concrete', .8 if k % 15 == 0 else 0)
    g.line((c, F, c), (c + 9, F, c - 9), 'black_concrete', .8); g.line((c, F, c), (c - 17, F, c + 8), 'black_concrete'); g.disc(c, F, c, 2, br)
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4; x, z = c + round(27 * math.cos(a)), c + round(27 * math.sin(a)); g.cyl(x, F - 3, z, 3, 16, 'deepslate_bricks'); g.cone(x, F + 13, z, 4, 9, 'oxidized_copper'); g.cyl(x, F + 9, z, 3, 2, 'yellow_stained_glass'); g.disc(x, F + 10, z, 1, 'shroomlight'); g.set(x, F + 22, z, 'lightning_rod')
    for k in range(48):
        a = k * math.pi / 24; x, z = c + round(28 * math.cos(a)), c + round(28 * math.sin(a)); g.soft(x, F + 1, z, 'polished_blackstone_brick_wall'); k % 6 == 0 and g.soft(x, F + 2, z, 'lantern')
    [g.ring(c, F, c, r, m) for r, m in ((10, 'pearlescent_froglight'), (22, 'light_gray_concrete'))]
    for k in range(12):
        a = k * math.pi / 6; x, z = c + round(23 * math.cos(a)), c + round(23 * math.sin(a))
        if z > 12 and not (abs(x - c) < 4 and z > 45): g.box(x, F + 1, z, x, F + (3 if k % 3 == 0 else 1), z, 'polished_deepslate'); g.set(x, F + (4 if k % 3 == 0 else 2), z, 'lantern')
    for x, z, r, m in ((14, 34, 4, br), (46, 26, 5, 'waxed_copper_block'), (24, 46, 3, br)):
        g.ring(x, F + 1, z, r, m); g.disc(x, F + 1, z, 1, m)
        for k in range(r * 3): a = k * 2 * math.pi / (r * 3); g.soft(x + round((r + 1) * math.cos(a)), F + 1, z + round((r + 1) * math.sin(a)), m)
        for k in range(3): a = k * 2.094; g.line((x, F + 1, z), (x + round(r * math.cos(a)), F + 1, z + round(r * math.sin(a))), m)
    exits(g, 'deepslate_bricks', z=5, xs=(c - 7, c, c + 7)); g.box(c - 10, F, 3, c + 10, F, 8, 'deepslate_bricks'); g.box(c - 9, F + 1, 6, c + 9, F + 5, 8, 'air'); enter(g, c, 52); prize(g, c, 36); g.mark('point:center', c, F + 1, 26); foes(g, (18, 20), (42, 20), (18, 40), (42, 40), (30, 16), (14, 30), (46, 30))


@build('arena_garden', **BIG)
def _(g):
    c = 30; isle(g, mix(('moss_block', 4), ('grass_block', 4), ('packed_mud', 1)), mix(('dirt', 3), ('stone', 2)), 28.5, x=c, z=c); g.disc(c, F, c, 10, mix(('mossy_cobblestone', 2), ('stone_bricks', 3), ('mossy_stone_bricks', 3))); g.ring(c, F, c, 10, 'false_heaven:gold_seam'); g.ring(c, F, c, 5, 'false_heaven:gold_seam')
    for k in range(12):
        a = k * math.pi / 6 + .26; x, z = c + round(24 * math.cos(a)), c + round(24 * math.sin(a)); h = (12, 6, 9, 4)[k % 4]; g.cyl(x, F + 1, z, 1, h, mix(('stone_bricks', 3), ('mossy_stone_bricks', 3), ('cracked_stone_bricks', 1)))
        if h > 8: g.sphere(x, F + h + 1, z, 2, 'azalea_leaves', squash=.6)
    for x, z, h in ((10, 14, 11), (50, 15, 12), (9, 44, 10), (50, 45, 11)): g.tree(x, F + 1, z, 'oak', h, leaves='flowering_azalea')
    for i in range(260):
        x, z = g.rng.integers(4, 57, 2)
        if g.get(x, F, z) in ('moss_block', 'grass_block') and math.hypot(x - c, z - c) > 11: g.soft(x, F + 1, z, ('short_grass', 'fern', 'oxeye_daisy', 'allium', 'short_grass', 'poppy', 'lily_of_the_valley', 'azure_bluet')[i % 8])
    for k in range(6): a = k * math.pi / 3; x, z = c + round(13 * math.cos(a)), c + round(13 * math.sin(a)); g.set(x, F + 1, z, 'mossy_cobblestone_wall'); g.set(x, F + 2, z, 'lantern')
    exits(g, 'mossy_stone_bricks', z=5, xs=(c - 7, c, c + 7)); g.box(c - 9, F + 1, 6, c + 9, F + 5, 8, 'air'); enter(g, c, 52); prize(g, c, 36); g.mark('point:center', c, F + 1, 26); foes(g, (18, 20), (42, 20), (18, 40), (42, 40), (30, 16), (14, 30), (46, 30))


@build('arena_blank', **BIG)
def _(g):
    """The museum's round hall in all its colours. The fight takes them away one by one."""
    c = 30; g.disc(c, F - 1, c, 28, 'white_concrete'); g.disc(c, F, c, 28, 'museum:marble_floor'); g.ring(c, F, c, 22, 'museum:brass'); g.ring(c, F, c, 8, 'museum:brass')
    for k in range(12): a = k * math.pi / 6; g.line((round(c + 9 * math.cos(a)), F, round(c + 9 * math.sin(a))), (round(c + 21 * math.cos(a)), F, round(c + 21 * math.sin(a))), 'museum:brass')
    g.cyl(c, F + 1, c, 28, 12, 'museum:gallery_panel', t=2); g.cyl(c, F + 1, c, 27, 2, 'museum:marble', t=1); g.cyl(c, F + 12, c, 28, 2, 'museum:brass', t=2)
    for k in range(12):
        a = k * math.pi / 6 + .26; x, z = c + round(25.6 * math.cos(a)), c + round(25.6 * math.sin(a)); g.column(x, F + 1, z, 12, 'museum:marble', cap='museum:brass'); a += .26; X, Z = c + round(26 * math.cos(a)), c + round(26 * math.sin(a)); g.box(X, F + 5, Z, X, F + 9, Z, ('orange_concrete', 'light_blue_concrete', 'purple_concrete', 'lime_concrete', 'yellow_concrete', 'red_concrete')[k % 6]); g.set(X, F + 10, Z, 'museum:gallery_lamp')
    g.dome(c, F + 13, c, 28, 'museum:skylight', t=1, h=12, inside=None)
    for k in range(8):
        a = k * math.pi / 4; pts = [(c + round(28 * math.cos(a) * math.cos(t)), F + 13 + round(12 * math.sin(t)), c + round(28 * math.sin(a) * math.cos(t))) for t in np.linspace(0, 1.57, 16)]; [g.line(p, q, 'museum:brass') for p, q in zip(pts, pts[1:])]
    enter(g, c, 50); prize(g, c, 34); g.mark('point:center', c, F + 1, 24)


# --- the staff room ---------------------------------------------------------------------------------------------------
@build('punch_clock', size=(67, 44, 67), front='north', base=(33, 12, 33))
def punch_clock(g):
    """A clock face that hangs in the dark, doors all round it, and a corner with a kettle."""
    c, f = 33, 12; br = 'museum:brass'; g.cone(c, 2, c, 6, 9, 'deepslate_bricks', r2=19); g.disc(c, f - 1, c, 22, 'dark_oak_planks'); g.disc(c, f, c, 21, 'museum:parquet'); g.ring(c, f, c, 23, br, t=2); g.ring(c, f, c, 13, br); g.disc(c, f, c, 9, 'white_concrete'); g.ring(c, f, c, 9, br)
    for k in range(12): a = k * math.pi / 6; g.line((round(c + 6.6 * math.cos(a)), f, round(c + 6.6 * math.sin(a))), (round(c + 8 * math.cos(a)), f, round(c + 8 * math.sin(a))), 'black_concrete')
    g.line((c, f, c), (c, f, c - 6), 'black_concrete'); g.line((c, f, c), (c + 4, f, c - 2), 'black_concrete')
    deck = g.a[:, f, :] > 1; edge = deck & ~np.all([np.roll(deck, (i, k), (0, 1)) for i in (-1, 0, 1) for k in (-1, 0, 1)], axis=0)  # corners too, so that no gap is left between two posts
    for x, z in np.argwhere(edge):
        if not (abs(x - c) < 3 and z > c): g.soft(x, f + 1, z, 'museum:brass_rail')
    # the big punch clock in the north
    g.box(c - 5, f + 1, 11, c + 5, f + 15, 15, 'dark_oak_planks'); g.box(c - 6, f + 1, 10, c + 6, f + 2, 16, 'dark_oak_log'); g.box(c - 6, f + 15, 10, c + 6, f + 16, 16, 'dark_oak_log'); g.pyramid(c, f + 17, 13, 6, 4, 'dark_oak_planks')
    for y in range(f + 7, f + 16): g.where(c - 4, y, 16, c + 4, y, 16, lambda X, Y, Z: np.hypot(X - c, Y - (f + 11)) <= 4.3, 'pearlescent_froglight')
    g.ring(c, f + 11, 16, 4.6, br, t=1, axis='z'); g.line((c, f + 11, 17), (c, f + 14, 17), 'black_concrete'); g.line((c, f + 11, 17), (c + 2, f + 11, 17), 'black_concrete'); g.box(c - 2, f + 3, 16, c + 2, f + 5, 16, 'iron_block'); g.set(c, f + 2, 17, 'time_clock'); g.box(c - 2, f + 1, 17, c + 2, f + 1, 17, 'dark_oak_slab[type=top]')
    for s in (-1, 1): g.box(c + s * 9, f + 1, 13, c + s * 9, f + 9, 13, 'dark_oak_log'); g.set(c + s * 9, f + 10, 13, 'after_lamp')
    # tonight's board and the empty frame
    g.box(c - 15, f + 1, 17, c - 9, f + 7, 17, 'dark_oak_planks'); g.box(c - 14, f + 2, 18, c - 10, f + 6, 18, 'green_terracotta'); g.mark('point:tonight', c - 12, f + 4, 19)
    g.box(c + 9, f + 1, 17, c + 15, f + 8, 17, 'museum:gallery_panel'); g.box(c + 10, f + 2, 18, c + 14, f + 7, 18, br); g.box(c + 11, f + 3, 18, c + 13, f + 6, 18, 'empty_frame'); g.mark('point:frame', c + 12, f + 3, 19)
    # the warm corner
    g.box(14, f + 1, 34, 14, f + 1, 40, 'brown_wool'); g.box(13, f + 1, 33, 13, f + 2, 41, 'brown_wool'); g.box(15, f + 1, 42, 19, f + 1, 42, 'green_wool'); g.box(15, f + 1, 43, 19, f + 2, 43, 'green_wool'); g.rug(15, f + 1, 34, 20, 41, 'red', 'orange'); g.set(17, f + 1, 37, 'dark_oak_slab[type=top]'); g.set(18, f + 1, 37, 'dark_oak_slab[type=top]'); g.set(17, f + 2, 37, 'workshop:two_cups'); g.set(18, f + 2, 37, 'candle[candles=3,lit=true]')
    g.lamp_post(20, f + 1, 43, 3, 'dark_oak_fence'); g.box(12, f + 1, 28, 12, f + 2, 31, 'dark_oak_planks'); g.set(12, f + 3, 29, 'workshop:stew_pot'); g.set(12, f + 3, 31, 'lantern')
    # the counter and the lockers
    g.box(49, f + 1, 27, 49, f + 1, 35, 'dark_oak_planks'); g.box(49, f + 2, 27, 49, f + 2, 35, 'museum:velvet_carpet'); g.box(54, f + 1, 27, 54, f + 5, 38, mix(('workshop:drawers', 3), ('borrowed_moon:filing_drawer', 3), ('barrel[facing=west]', 1))); g.box(53, f + 6, 26, 54, f + 6, 39, 'dark_oak_slab[type=bottom]'); g.hanging_lamp(51, f + 9, 31, 3); g.box(51, f + 9, 31, 54, f + 9, 31, 'dark_oak_fence'); g.box(54, f + 6, 31, 54, f + 9, 31, 'dark_oak_log')
    for i, z in enumerate((41, 43, 45)): g.box(48 - i * 2, f + 1, z, 49 - i * 2, f + 3, z, ('light_blue_terracotta', 'cyan_terracotta', 'light_gray_terracotta')[i]); g.set(48 - i * 2, f + 4, z, 'lantern')
    # doors to nowhere, hung in the dark
    woods = ('museum:marble', 'buried_sun:soot_brick', 'bone_orchard:marl_brick', 'sleeping_kingdom:lavender_brick', 'last_migration:board_red', 'borrowed_moon:dust_brick', 'seventh_expedition:fort_brick', 'false_heaven:everwell_marble', 'empty_throne:gilt_moulding', 'firstmark:valley_brick', 'workshop:pine_board', 'worldkeepers:paper')
    for k in range(20):
        a = k * 2.39996; r = 27 + (k % 3) * 1.6; x, z, y = c + round(r * math.cos(a)), c + round(r * math.sin(a)), 4 + (k * 7) % 30
        if abs(x - c) < 7 and z > c: continue
        m = woods[k % 12]; ax = abs(math.cos(a)) > .7
        if ax: g.box(x, y, z - 2, x, y + 5, z + 2, m); g.box(x, y + 1, z - 1, x, y + 4, z + 1, 'shut_door' if k % 3 else 'pearlescent_froglight'); g.box(x - 1, y, z - 2, x + 1, y, z + 2, m)
        else: g.box(x - 2, y, z, x + 2, y + 5, z, m); g.box(x - 1, y + 1, z, x + 1, y + 4, z, 'shut_door' if k % 3 else 'pearlescent_froglight'); g.box(x - 2, y, z - 1, x + 2, y, z + 1, m)
    # the way in, and out
    g.box(c - 2, f, 54, c + 2, f, 60, 'dark_oak_planks'); g.box(c - 3, f, 60, c + 3, f + 7, 62, 'museum:marble'); g.box(c - 1, f + 1, 60, c + 1, f + 5, 61, 'air'); g.box(c - 1, f + 1, 62, c + 1, f + 5, 62, 'black_concrete'); g.box(c - 3, f + 6, 60, c + 3, f + 6, 60, br); g.mark('gate:museum', c, f + 1, 61)
    for s in (-2, 2): g.box(c + s, f + 1, 55, c + s, f + 1, 59, 'museum:brass_rail'); g.set(c + s, f + 2, 55, 'lantern')
    g.mark('spawn', c, f + 1, 56); g.mark('npc:hobb', c - 4, f + 1, 21); g.mark('npc:tidy', 51, f + 1, 31); g.mark('npc:winsome', 17, f + 1, 40); g.mark('point:crew', c, f + 1, c); g.mark('point:locker', 46, f + 1, 44)


# --- repairs over the finished plans, relative to the base cell (tools/holes.py) ---
from patch import patch  # noqa: E402
from wk import cur  # noqa: E402

patch(cur, {'room_stokehole': {'chain[axis=y]': '-17,10,-10:-17,11,-10 -17,10,1:-17,11,1 -17,10,12:-17,17,12 17,10,-10:17,10,-10 17,10,1:17,10,1 17,10,12:17,17,12'}})
