"""Buildings of the Battlefield: the White Flag Camp, the Machine Hall, the six army camps, No Man's Land, the farm, the trench, and what lies about between them."""
from math import atan2, cos, degrees, hypot, pi, radians, sin

import numpy as np
from wk import *
from rooms import *

LAMP = 'line_lamp'
polar = lambda cx, cz, r, deg: (cx + r * sin(radians(deg)), cz - r * cos(radians(deg)))  # 0 is north, 90 is east
face = lambda dx, dz: ('east' if dx > 0 else 'west') if abs(dx) > abs(dz) else ('south' if dz > 0 else 'north')
STONES = mix(('field_stone', 7), ('cobblestone', 2), ('mossy_cobblestone', 1))
HULL = mix(('wall_plate', 6), ('black_plate', 1), ('line_pipe', 1))
STEEL = mix(('black_plate', 5), ('line_pipe', 1), ('wall_plate', 1))
TURF = mix(('grass_block', 8), ('moss_block', 1))
MUD = mix(('trodden_mud', 6), ('coarse_dirt', 2), ('mud', 1), ('grass_block', 1))
ROAD = mix(('gravel', 4), ('coarse_dirt', 2), ('field_stone', 1))
SLAG = mix(('slag', 8), ('clinker', 1), ('coarse_dirt', 1))
PLANK, POST = 'spruce_planks', 'stripped_spruce_log'
PIPES = [220 + 35 * k for k in range(9)]


def lamp(g, x, y, z, h=4, pole='spruce_fence'): g.box(x, y, z, x, y + h - 1, z, pole); g.set(x, y + h, z, LAMP)


def flag(g, x, y, z, m, h=12, w=5, t=4, d=1):
    g.box(x, y, z, x, y + h, z, 'stripped_birch_log'); g.set(x, y + h + 1, z, 'gold_block')
    for i in range(1, w + 1): g.box(x + d * i, y + h - t + (i % 3 == 2), z, x + d * i, y + h - 1 + (i % 3 == 2), z, m)


def ridge(g, x, y, z, w, l, m, along='z', side=None, light=True):
    """A ridge tent, open at both ends. w: half its width, l: its length from (x, z) on."""
    put = (lambda a, h, b, k: g.set(x + a, y + h, z + b, k)) if along == 'z' else (lambda a, h, b, k: g.set(x + b, y + h, z + a, k))
    for b in range(l):
        for a in range(-w, w + 1): put(a, w + 1 - abs(a), b, m if side is None or (a + w) % 3 else side); abs(a) == w and put(a, 0, b, m)
        [put(a, h, b, 'air') for a in range(-w + 1, w) for h in range(0, w + 1 - abs(a))]
    if light: put(0, w, l // 2, LAMP)


def round_tent(g, x, y, z, r, m, side, floor=PLANK, h=4, door='south', mast=6):
    """Straight sides, a pointed roof, a door."""
    g.cyl(x, y - 1, z, r, 1, floor); g.tube(x, y, z, r, h, lambda a, b, c: m if int((degrees(atan2(a - x, c - z)) + 360) // 20) % 2 else side); g.cone(x, y + h, z, r + 1, r - 1, lambda a, b, c: m if int((degrees(atan2(a - x, c - z)) + 360) // 20) % 2 else side, t=1); g.cyl(x, y + h, z, r - 1, 1, 'air')
    for k in range(1, r - 2): g.cyl(x, y + h + k, z, max(0, r - 1 - k * (r + 1) / (r - 1)), 1, 'air') if r - 1 - k * (r + 1) / (r - 1) > .5 else None
    ox, oz = {'south': (0, 1), 'north': (0, -1), 'east': (1, 0), 'west': (-1, 0)}[door]; g.box(x + ox * (r - 1) - abs(oz), y, z + oz * (r - 1) - abs(ox), x + ox * (r + 1) + abs(oz), y + 2, z + oz * (r + 1) + abs(ox), 'air')
    g.box(x, y + h + r - 2, z, x, y + h + r + mast, z, 'stripped_birch_log')
    for a in (45, 135, 225, 315): px, pz = polar(x, z, r, a); g.set(px, y + h - 1, pz, LAMP)


def ring_wall(g, cx, cz, r, y, gates, m='sandbags', stake=True, wide=4):
    """Sandbags two high, stakes behind them, gaps where the roads go through."""
    for a10 in range(0, 3600, 4):
        a = a10 / 10
        if any(abs((a - b + 180) % 360 - 180) * pi / 180 * r < wide for b in gates): continue
        x, z = polar(cx, cz, r, a); g.set(x, y, z, m); g.set(x, y + 1, z, m if a10 % 100 < 60 else 'air')
    if stake:
        for a in range(0, 360, 6):
            if any(abs((a - b + 180) % 360 - 180) * pi / 180 * r < wide + 2 for b in gates): continue
            (x, z), (x2, z2) = polar(cx, cz, r + 2, a), polar(cx, cz, r + 4, a); g.line((x, y, z), (x2, y + 2, z2), 'stripped_oak_log')


# --- the White Flag Camp ------------------------------------------------------------------------------------------------
def machines(g, x, y, z):
    """Three water wheels turn one long shaft, and on it hang a hot Mixer, a Press and room for a Deployer. The Spout at the end needs no wheel."""
    S = 'create:shaft[axis=x]'; b, m = z + 2, z + 4; g.box(x - 1, y - 1, z - 1, x + 16, y - 1, z + 8, 'polished_blackstone_bricks')
    g.box(x - 1, y, z, x + 3, y + 5, z + 2, 'glass'); g.box(x, y, z + 1, x + 2, y, z + 1, 'water'); g.box(x, y + 1, z + 1, x + 2, y + 3, z + 1, 'water[level=8]'); g.box(x, y + 4, z + 1, x + 2, y + 4, z + 1, 'water'); g.box(x - 1, y + 5, z, x + 3, y + 5, z + 2, PLANK); g.box(x, y, b, x + 2, y + 1, b, 'polished_blackstone_bricks'); g.box(x, y + 3, b, x + 2, y + 4, b, 'glass')
    for k in range(3): g.set(x + k, y + 2, b, 'create:water_wheel[facing=east]')
    g.set(x + 3, y + 2, b, S); g.set(x + 4, y + 2, b, 'create:large_cogwheel[axis=x]'); g.set(x + 4, y + 3, b + 1, 'create:cogwheel[axis=x]'); g.set(x + 5, y + 3, b + 1, 'create:large_cogwheel[axis=x]'); g.set(x + 5, y + 2, m, 'create:cogwheel[axis=x]')
    g.set(x + 6, y + 2, m, S); g.set(x + 7, y + 2, m, 'create:gearbox[axis=z]'); g.set(x + 7, y + 3, m, 'create:cogwheel[axis=y]'); g.set(x + 7, y + 3, m + 1, 'create:mechanical_mixer'); g.set(x + 7, y + 1, m + 1, 'create:basin'); g.set(x + 7, y, m + 1, 'create:blaze_burner[blaze=kindled]'); g.mark('own:burner', x + 7, y, m + 1)
    g.box(x + 8, y + 2, m, x + 9, y + 2, m, S); g.set(x + 10, y + 2, m, 'create:mechanical_press[facing=east]'); g.box(x + 11, y + 2, m, x + 11, y + 2, m, S); g.mark('point:fit_deployer', x + 12, y + 2, m); g.set(x + 14, y + 2, m, 'create:spout')
    g.mark('point:fit_depot_deployer', x + 12, y, m)
    g.mark('sign:Put your Deployer on the shaft. Point its hand down at your Depot.', x + 12, y + 1, m + 1)
    for k in (10, 14): g.set(x + k, y, m, 'create:depot')
    for k in (4, 9, 11, 13, 15): g.box(x + k, y, m, x + k, y + (1 if k != 13 else 2), m, 'create:andesite_casing')
    g.box(x + 13, y + 3, m, x + 15, y + 3, m, 'create:andesite_casing'); g.set(x + 15, y + 2, m, 'create:andesite_casing')


@build('camp', size=(129, 62, 129), front='south', base=(64, 4, 64))
def camp(g):
    """Everybody is welcome who puts the weapon away: tents and workshops round one square, behind sandbags, under one big white flag."""
    G, A, C = 4, 5, 64; X, Z = np.meshgrid(np.arange(129), np.arange(129), indexing='ij'); R = np.hypot(X - C, Z - C); n = g.noise(X * 1., Z * 1., 9, 2)
    disc = lambda y0, y1, q, m: g.where(0, y0, 0, 128, y1, 128, lambda *_: q[:, None, :], m)
    disc(0, G - 1, R < 62, 'dirt'); disc(G, G, R < 62.5 + n, TURF); disc(A, 40, R < 62, 'air'); worn = R + 9 * n
    disc(G, G, (worn < 30) & (R < 60), mix(('trodden_mud', 5), ('coarse_dirt', 2), ('dirt_path', 1))); g.cyl(C, G, C, 17, 1, mix(('field_stone', 5), ('gravel', 2))); g.ring(C, G, C, 17, 'cast_stone'); g.ring(C, G, C, 8, 'white_concrete')
    for p in ([(C, G, 0), (C, G, 44)], [(C, G, 80), (C, G, 128)], [(0, G, C), (47, G, C)], [(81, G, C), (128, G, C)], [(52, G, 76), (36, G, 90)], [(76, G, 52), (92, G, 40)], [(52, G, 52), (40, G, 44)], [(76, G, 76), (98, G, 94)]): g.path(p, ROAD, 5)
    ring_wall(g, C, C, 58, A, (0, 90, 180, 270))
    for a in (0, 90, 180, 270):   # the four gates: two posts, a beam, a white cloth
        for s in (-1, 1): x, z = polar(C, C, 58, a + s * 5.2); g.box(round(x), A, round(z), round(x), A + 7, round(z), POST); g.set(round(x), A + 8, round(z), LAMP)
        (x0, z0), (x1, z1) = polar(C, C, 58, a - 5.2), polar(C, C, 58, a + 5.2); g.line((round(x0), A + 7, round(z0)), (round(x1), A + 7, round(z1)), POST); g.line((round((x0 * 3 + x1) / 4), A + 6, round((z0 * 3 + z1) / 4)), (round((x0 + 3 * x1) / 4), A + 6, round((z0 + 3 * z1) / 4)), 'white_wool')
    for a in range(20, 360, 40): x, z = polar(C, C, 54, a); flag(g, round(x), A, round(z), 'white_wool', 9, 4, 3)
    # Tib's tent, and the flag that one sees from everywhere
    round_tent(g, C, A, 33, 9, 'white_wool', 'light_gray_wool', mast=30, h=5); g.box(C + 1, A + 32, 33, C + 16, A + 42, 33, 'white_wool'); g.box(C + 17, A + 33, 33, C + 17, A + 41, 33, 'white_wool'); [g.set(C + d, A + 5, 41, LAMP) for d in (-3, 3)]
    g.rug(C - 4, A, 29, C + 4, 36, 'white', 'light_gray'); g.table(C - 1, A, 31, 3, 1, 'spruce'); g.shelf(C - 4, A, 26, 3, 3, 'south', trim=PLANK); g.set(C + 4, A, 27, 'cartography_table'); g.set(C + 5, A, 28, 'barrel[facing=up]'); g.set(C - 6, A, 31, 'white_bed[facing=north,part=head]'); g.set(C - 6, A, 32, 'white_bed[facing=north,part=foot]'); g.mark('npc:tib', C + 2, A, 39)
    # Greta's smithy
    x0, z0, x1, z1 = 25, 55, 42, 71; shop(g, x0, z0, x1, z1, 'fort_brick', 'slate_tiles', 'east')
    g.stove(x0 + 2, A, z0 + 8, 'east', 'bricks', 9); g.set(x0 + 1, A, z0 + 3, 'blast_furnace[facing=east,lit=true]'); g.set(x0 + 1, A, z0 + 4, 'furnace[facing=east]'); g.set(x0 + 7, A, z0 + 8, 'worldkeepers:forge'); g.set(x0 + 10, A, z0 + 5, 'anvil[facing=north]'); g.mark('anvil', x0 + 10, A, z0 + 5); g.set(x0 + 10, A, z0 + 11, 'smithing_table'); g.set(x0 + 4, A, z1 - 1, 'crafting_table'); g.set(x0 + 5, A, z1 - 1, 'stonecutter[facing=north]'); g.set(x0 + 7, A, z1 - 1, 'grindstone[face=floor]'); g.set(x0 + 2, A, z1 - 1, 'water_cauldron[level=3]'); [g.set(x, A, z0 + 1, 'barrel[facing=south]') for x in (x0 + 5, x0 + 6, x0 + 8)]; g.set(x0 + 6, A + 1, z0 + 1, 'broken_heap') if False else None; g.mark('npc:bess', x1 - 3, A, z0 + 8)
    # the machines everybody may use
    x0, z0 = 25, 29; g.box(x0 - 1, G, z0 - 1, x0 + 18, G, z0 + 11, 'polished_blackstone_bricks'); machines(g, x0 + 1, A, z0)
    for x in (x0 - 1, x0 + 6, x0 + 12, x0 + 18): g.box(x, A, z0 + 10, x, A + 6, z0 + 10, POST)
    for x in (x0 - 1, x0 + 18): g.box(x, A, z0 - 1, x, A + 8, z0 - 1, POST)
    for k in range(12): g.box(x0 - 2, A + 9 - k // 4, z0 - 1 + k, x0 + 19, A + 9 - k // 4, z0 - 1 + k, 'corrugated'); k in (4, 8) and [g.set(x, A + 8 - k // 4, z0 - 1 + k, LAMP) for x in (x0 + 3, x0 + 10, x0 + 16)]
    g.set(x0 + 6, A, z0 + 9, 'barrel[facing=up]') if False else None; g.set(x0, A, z0 + 8, 'crafting_table'); g.mark('sign:Everybody may use these: Mixer, Press, Deployer, Spout.', x0 + 13, A, z0 + 9); g.mark('point:machines', x0 + 10, A, z0 + 8)
    # Olga's kitchen
    x0, z0, x1, z1 = 86, 55, 103, 71; shop(g, x0, z0, x1, z1, 'cast_stone', 'fort_brick', 'west'); k = x1 - 1
    g.set(k, A, z0 + 5, 'farmersdelight:stove[facing=west,lit=true]'); g.set(k, A + 1, z0 + 5, 'farmersdelight:cooking_pot[facing=west]'); g.set(k, A, z0 + 6, 'farmersdelight:stove[facing=west,lit=true]'); g.set(k, A + 1, z0 + 6, 'farmersdelight:skillet[facing=west]'); g.set(k, A, z0 + 7, PLANK); g.set(k, A + 1, z0 + 7, 'farmersdelight:cutting_board[facing=west]'); g.set(k, A, z0 + 8, 'water_cauldron[level=3]'); g.set(k, A, z0 + 9, 'smoker[facing=west,lit=true]'); g.set(k, A, z0 + 10, 'crafting_table')
    g.box(k - 4, A, z0 + 5, k - 4, A, z0 + 10, 'spruce_slab[type=top]'); g.set(k - 4, A + 1, z0 + 6, 'worn_cup'); g.set(k - 4, A + 1, z0 + 9, 'candle[candles=3,lit=true]'); [g.table(x0 + 3, A, z, 3, 1, 'spruce') for z in (z0 + 3, z1 - 3)]; [g.set(x, A, z0 + 1, 'barrel[facing=up]') for x in (k, k - 1, k - 3)]; g.set(k, A, z1 - 1, 'hay_block'); g.mark('npc:olga', x0 + 4, A, z0 + 8); g.mark('point:kitchen', x0 + 6, A, z0 + 8)
    # books, the capsule tent, the stage, the tower
    round_tent(g, 95, A, 37, 8, 'light_blue_wool', 'white_wool', 'lecture_glass' if False else 'spruce_planks', door='west', h=5); g.set(95, A, 37, 'enchanting_table'); g.mark('enchanting', 95, A, 37); [g.shelf(95 + d, A, 31, 3, 3, 'south', trim=PLANK) for d in (-3, 3)]; g.shelf(100, A, 37, 5, 3, 'west', trim=PLANK); g.set(92, A, 41, 'lectern[facing=north]')
    g.box(84, G, 81, 92, G, 89, 'cast_stone'); g.box(83, A, 80, 93, A + 11, 90, 'air')
    g.box(69, A, 84, 79, A, 91, PLANK); g.walls(69, A, 84, 79, A, 91, 'stripped_spruce_log'); g.box(69, A + 1, 91, 79, A + 5, 91, 'red_wool'); g.box(72, A + 1, 91, 76, A + 5, 91, 'white_wool'); [g.box(x, A + 1, 91, x, A + 6, 91, POST) for x in (69, 79)]; g.box(69, A + 7, 91, 79, A + 7, 91, 'stripped_spruce_log[axis=x]'); g.set(70, A + 1, 85, LAMP); g.set(78, A + 1, 85, LAMP); g.set(74, A, 83, 'spruce_stairs[facing=south]'); g.set(75, A, 83, 'spruce_stairs[facing=south]'); g.set(71, A + 1, 89, 'note_block'); g.set(77, A + 1, 89, 'note_block'); g.mark('npc:pike', 74, A + 1, 87); [g.box(x, A, z, x + 2, A, z, 'spruce_stairs[facing=north]') for x in (70, 76) for z in (79,)]
    tx, tz = 100, 97
    for a in (-3, 3):
        for b in (-3, 3): g.line((tx + a * 1.4, A, tz + b * 1.4), (tx + a * .8, A + 26, tz + b * .8), POST)
    for y in (8, 17): g.walls(tx - 3, A + y, tz - 3, tx + 3, A + y, tz + 3, 'stripped_spruce_log'); g.box(tx - 2, A + y, tz - 2, tx + 2, A + y, tz + 2, PLANK); g.walls(tx - 3, A + y + 1, tz - 3, tx + 3, A + y + 1, tz + 3, 'spruce_fence')
    g.box(tx - 4, A + 26, tz - 4, tx + 4, A + 26, tz + 4, PLANK); g.walls(tx - 4, A + 27, tz - 4, tx + 4, A + 27, tz + 4, 'spruce_fence'); [g.box(tx + a, A + 27, tz + b, tx + a, A + 30, tz + b, POST) for a in (-4, 4) for b in (-4, 4)]; g.pyramid(tx, A + 31, tz, 5, 4, 'white_wool'); g.set(tx, A + 30, tz, LAMP); g.set(tx + 3, A + 27, tz - 3, 'bell[attachment=floor]')
    g.box(tx, A, tz + 1, tx, A + 26, tz + 1, POST); g.box(tx, A, tz + 2, tx, A + 26, tz + 2, 'ladder[facing=south]'); g.set(tx, A + 27, tz + 2, 'air'); [g.set(tx + 1, A + y + 1, tz, LAMP) for y in (0, 8, 17)]; g.mark('npc:sandy', tx - 5, A, tz + 4); g.mark('point:tower_top', tx - 1, A + 27, tz)
    # the white circle, beds for guests, the way in
    g.cyl(36, G, 91, 9, 1, mix(('trodden_mud', 3), ('coarse_dirt', 1))); g.ring(36, G, 91, 9, 'white_concrete'); g.mark('point:trial_circle', 36, A, 91)
    for k, (x, z, c) in enumerate(((48, 20, 'white'), (78, 18, 'light_gray'), (17, 78, 'white'), (109, 80, 'light_gray'), (18, 48, 'white'), (110, 50, 'white'))): ridge(g, x, A, z, 3, 6, f'{c}_wool'); g.bed(x - 1, A, z + 2, 'north', ('white', 'red', 'light_blue')[k % 3], side=False); g.set(x + 1, A, z + 1, 'barrel[facing=up]')
    g.mark('spawn', C, A, 104); g.box(45, G, 104, 55, G, 114, 'cast_stone'); g.box(45, A, 104, 55, A + 9, 114, 'air'); g.mark('portal_back', 50, A, 109); g.mark('sign:THE WHITE FLAG CAMP. In here nobody fights.', C + 5, A, 100)
    g.mark('waystation:big', C, A, C); g.mark('gacha:west', 88, A, 85)
    for x, z in ((54, 46), (74, 46), (47, 58), (47, 70), (81, 58), (81, 70), (56, 82), (57, 100), (71, 100), (66, 116), (60, 116), (58, 12), (70, 12), (12, 60), (12, 68), (116, 60), (116, 68), (26, 80), (46, 100), (30, 102), (88, 100), (92, 90), (106, 104), (84, 28), (106, 40), (104, 26), (40, 48), (24, 46), (36, 24), (52, 30), (77, 30), (62, 90), (20, 92)): lamp(g, x, A, z, 4) if g.free(x, A, z) and g.free(x, A + 3, z) else None
    for x, z in ((46, 52), (82, 76), (58, 24), (110, 72), (20, 70), (90, 48), (68, 96), (112, 92), (33, 22)): g.crates(x, A, z, 4)
    for k, (x, z) in enumerate(((52, 14), (90, 20), (14, 88), (112, 104), (100, 112), (24, 106), (38, 114), (88, 114), (8, 52), (120, 78))): g.tree(x, A, z, ('oak', 'birch')[k % 2], 7) if R[x, z] < 55 and g.free(x, A, z) else None
    rng = np.random.default_rng(9)
    for x, z in rng.integers(6, 122, (500, 2)): g.get(int(x), G, int(z)) in ('grass_block', 'moss_block') and g.free(int(x), A, int(z)) and g.set(int(x), A, int(z), ('short_grass', 'short_grass', 'regions_unexplored:fireweed', 'poppy')[int(x + z) % 4])


def shop(g, x0, z0, x1, z1, wall, roof, open_, G=4, h=7):
    """A workshop with one long side open to the square."""
    A = G + 1; g.box(x0, G, z0, x1, G, z1, mix(('stone_bricks', 5), ('polished_andesite', 1))); g.walls(x0, A, z0, x1, G + h - 1, z1, wall); g.box(x0 + 1, A, z0 + 1, x1 - 1, G + h - 1, z1 - 1, 'air'); q = x1 if open_ == 'east' else x0; g.box(q, A, z0 + 2, q, G + 5, z1 - 2, 'air')
    for z in (z0 + 2, z0 + 6, z1 - 6, z1 - 2): g.box(q, A, z, q, G + 5, z, 'dark_oak_log')
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, A, z, x, G + h, z, 'dark_oak_log')
    g.gable(x0, G + h, z0, x1, z1, roof, 'x', 1, 1, wall); g.box(x0 + 1, G + h, z0 + 1, x1 - 1, G + h, z1 - 1, 'air')
    for x in (x0 + 5, x1 - 5): g.box(x, G + h, z0 + 1, x, G + h, z1 - 1, 'dark_oak_log[axis=z]'); [g.set(x, G + h - 1, z, LAMP) for z in (z0 + 4, z1 - 4)]


# --- the Machine Hall ---------------------------------------------------------------------------------------------------
@build('machine_hall', size=(201, 104, 201), front='south', base=(100, 6, 100))
def machine_hall(g):
    """A round iron hall with nine pipes as thick as houses. They go up over everything and come down again far out in the mud."""
    C, G, A, Z = 100, 6, 7, 100; X, Q = np.meshgrid(np.arange(201), np.arange(201), indexing='ij'); R = np.hypot(X - C, Q - Z); turn = np.degrees(np.arctan2(X - C, Z - Q)); n = g.noise(X * 1., Q * 1., 10, 4)
    flat = lambda y0, y1, q, m: g.where(0, y0, 0, 200, y1, 200, lambda *_: q[:, None, :], m)
    flat(0, G - 1, R < 97, 'dirt'); flat(G, G, R < 97 + 2 * n, MUD); flat(A, A + 13, R < 97, 'air'); flat(G, G, (R < 54 + 3 * n), mix(('cast_stone', 4), ('trodden_mud', 3), ('gravel', 2))); g.cyl(C, G - 1, Z, 38, 2, 'cast_stone')
    flat(G, G, (abs(X - C) < 5) & (Q > Z + 30) & (R < 97), ROAD)
    # the hall: iron, ribs, orange bands, glowing windows, a flat dome
    g.tube(C, A, Z, 32, 36, HULL, t=3); W = lambda r0, r1, y0, y1, test, m: g.where(C - 37, y0, Z - 37, C + 37, y1, Z + 37, lambda a, b, c: (np.hypot(a - C, c - Z) > r0) & (np.hypot(a - C, c - Z) < r1) & test(np.degrees(np.arctan2(a - C, Z - c)) % 360, b), m)
    W(31, 35.4, A, A + 35, lambda a, b: a % 20 < 3.2, 'black_plate')
    for y, m, r in ((A, 'black_plate', 35), (A + 1, 'black_plate', 34), (A + 15, 'black_plate', 34), (A + 16, 'orange_concrete', 34), (A + 17, 'black_plate', 34), (A + 34, 'black_plate', 35), (A + 35, 'black_plate', 36)): g.ring(C, y, Z, r, m, t=2)
    g.ring(C, A + 36, Z, 35, 'cast_stone'); W(28.5, 33.5, A + 21, A + 30, lambda a, b: abs(a % 20 - 10) < 4, 'air'); W(31.4, 32.6, A + 21, A + 30, lambda a, b: abs(a % 20 - 10) < 4, 'orange_stained_glass')
    g.dome(C, A + 36, Z, 32, HULL, t=2, h=11); g.cyl(C, A + 45, Z, 6, 3, 'black_plate'); g.ring(C, A + 48, Z, 6, 'orange_concrete'); g.cyl(C, A + 48, Z, 3, 8, 'line_pipe'); g.set(C, A + 56, Z, LAMP); [g.set(*polar(C, Z, 3, a)[:1], A + 56, polar(C, Z, 3, a)[1], LAMP) for a in range(0, 360, 60)]
    # inside
    g.cyl(C, A, Z, 29, 36, 'air'); g.cyl(C, G, Z, 29, 1, 'cast_stone')
    for r, m in ((28, 'black_plate'), (24, 'orange_concrete'), (16, 'black_plate'), (6, 'black_plate')): g.ring(C, G, Z, r, m)
    for k, a in enumerate(PIPES):
        x, z = polar(C, Z, 8, a); x2, z2 = polar(C, Z, 27, a); g.line((x, G, z), (x2, G, z2), 'orange_concrete')
        near = lambda s: (lambda aa, bb: np.hypot(((aa - a + 180) % 360 - 180) * .5, bb - (A + 5)) < s); W(27.4, 30.6, A, A + 11, near(5.4), 'line_pipe'); W(27.4, 30.6, A, A + 11, near(4), 'black_concrete')
        x, z = polar(C, Z, 24.4, a + 9); g.set(round(x), A, round(z), 'pipe_wheel'); g.mark(f'own:wheel_{k}', round(x), A, round(z)); x, z = polar(C, Z, 26, a); g.mark(f'own:pipe_{k}', round(x), A, round(z))
        x, z = polar(C, Z, 28, a + 17.5); (g.box(x, A, z, x, A + 14, z, 'black_plate'), g.set(x, A + 4, z, LAMP), g.set(x, A + 10, z, LAMP)) if abs((a + 17.5) % 360 - 180) > 12 else None
    for r, s, o in ((12, 45, 0), (20, 40, 20)): [g.set(*(lambda p: (p[0], G, p[1]))(polar(C, Z, r, a + o)), LAMP) for a in range(0, 360, s)]
    for k in range(9): x, z = polar(C, Z, 15, 40 * k); g.box(x, A + 27, z, x, A + 40, z, 'chain'); g.set(x, A + 26, z, LAMP)
    W(26, 29.4, A + 16, A + 16, lambda a, b: a > -1, 'black_plate'); W(26, 27, A + 17, A + 17, lambda a, b: a > -1, 'iron_bars'); [g.set(*(lambda p: (p[0], A + 15, p[1]))(polar(C, Z, 27.6, a)), LAMP) for a in range(10, 360, 20)]
    # the door is open for everybody
    g.arch(C, A, Z + 34, 9, 11, 'black_plate', 'south', 7, 'round'); g.box(C - 6, A, Z + 33, C - 5, A + 13, Z + 37, 'cast_stone'); g.box(C + 5, A, Z + 33, C + 6, A + 13, Z + 37, 'cast_stone'); g.box(C - 6, A + 13, Z + 33, C + 6, A + 14, Z + 37, 'orange_concrete'); [g.set(C + s * 5, A + 6, Z + 38, LAMP) for s in (-1, 1)]; g.box(C - 4, G, Z + 28, C + 4, G, Z + 40, 'cast_stone')
    g.box(C - 1, G, Z + 17, C + 1, G, Z + 19, 'orange_concrete'); g.mark('altar', C, A, Z + 18); g.mark('boss:regulator', C, A, Z)
    # the nine pipes
    for k, a in enumerate(PIPES):
        pts = []
        for i in range(37): t = i / 36; r = (1 - t) ** 2 * 30 + 2 * t * (1 - t) * 74 + t * t * 86; h = (1 - t) ** 2 * 22 + 2 * t * (1 - t) * 150 - t * t * 4; x, z = polar(C, Z, r, a); pts.append((x, A + h, z))
        band = f'flag_{k % 6 + 1}'
        for p, q in zip(pts, pts[1:]): g.line(p, q, 'line_pipe', r=4.6)
        for i in (3, 9, 15, 21, 27, 32): g.line(pts[i], [u + (v - u) * .5 for u, v in zip(pts[i], pts[i + 1])], 'black_plate' if i not in (15, 21) else band, r=5.6)
        x, z = polar(C, Z, 86, a); g.cyl(round(x), G, round(z), 8, 2, 'black_plate'); g.ring(round(x), A + 1, round(z), 8, 'orange_concrete')
        for i in (12, 27): px, py, pz = pts[i]; g.box(px - 1, A, pz - 1, px + 1, py - 4, pz + 1, 'cast_stone'); g.cyl(round(px), A, round(pz), 3, 2, 'cast_stone'); [g.box(px - 2, y, pz - 2, px + 2, y, pz + 2, 'black_plate') for y in range(A + 14, int(py - 5), 14)]
        x, z = polar(C, Z, 60, a + 17.5); (g.cyl(round(x), A, round(z), 2, 1, 'sandbags'), g.set(round(x), A, round(z), 'black_plate')) if k % 2 else g.line((round(x), A, round(z)), (round(x) + 2, A + 2, round(z)), 'black_plate')
    for a in range(0, 360, 24): x, z = polar(C, Z, 47, a); lamp(g, round(x), A, round(z), 5, 'black_plate_wall') if g.free(round(x), A, round(z)) and g.free(round(x), A + 5, round(z)) else None
    for s in (-1, 1): [lamp(g, C + s * 7, A, z, 5, 'black_plate_wall') for z in (Z + 54, Z + 72, Z + 90)]
    g.box(C + 14, G, Z + 44, C + 24, G, Z + 54, 'cast_stone'); g.box(C + 14, A, Z + 44, C + 24, A + 14, Z + 54, 'air'); g.mark('waystation', C + 19, A, Z + 49); g.mark('foe:pressure_moth', C - 14, A + 3, Z + 60); g.mark('foe:pressure_moth', C + 34, A + 3, Z + 52); g.mark('foe:pressure_moth', C - 50, A + 3, Z + 20)


# --- the six army camps -------------------------------------------------------------------------------------------------
GUARDS = ('soldier_1', 'soldier_2', 'soldier_4', 'soldier_1', 'soldier_2', 'soldier_4')
def army_camp(g, k, cx, cz, G, back):
    """Round, behind sandbags: a big tent, two small ones, a fire. back: the angle that looks away from the machine, there the scrap heap lies."""
    A = G + 1; n = k + 1; cloth, side = f'flag_{n}', ('white_wool', 'light_gray_wool')[k % 2]; g.cyl(cx, G - 2, cz, 17, 2, 'dirt'); g.cyl(cx, G, cz, 17, 1, MUD); g.cyl(cx, A, cz, 17, 9, 'air'); g.cyl(cx, G, cz, 5, 1, ROAD)
    ring_wall(g, cx, cz, 16, A, (back + 180,), wide=4, stake=False); at = lambda r, a: tuple(int(round(v)) for v in polar(cx, cz, r, back + a))
    bx, bz = at(8, 0); round_tent(g, bx, A, bz, 5, cloth, side, h=3, door=face(cx - bx, cz - bz), mast=3); g.set(cx, A, cz, 'campfire[lit=true]')
    for a in (100, 260): x, z = at(10, a); ridge(g, x, A, z - 2, 2, 5, cloth, side=side)
    x, z = at(11, 150); flag(g, x, A, z, cloth, 13, 6, 4, 1 if x > cx else -1); x, z = at(11, 210); g.crates(x, A, z, 4); x, z = at(4, 235); g.set(x, A, z, 'stripped_oak_log[axis=x]'); x, z = at(4, 120); g.set(x, A, z, 'stripped_oak_log[axis=z]')
    ox, oz = np.sign(bx - cx) if abs(bx - cx) > abs(bz - cz) else 0, np.sign(bz - cz) if abs(bz - cz) >= abs(bx - cx) else 0; x, z = int(bx + ox * 2 + (1 if oz else 0)), int(bz + oz * 2 + (1 if ox else 0)); g.set(x, A, z, f'chest[facing={face(-ox, -oz)}]'); g.mark('chest', x, A, z)
    x, z = at(14.2, 24); [g.set(x + i, A, z + j, 'broken_heap' if False else 'iron_bars') for i, j in ()]; g.set(x, A, z, 'armor_heap'); g.mark('search', x, A, z); x, z = at(14.2, 34); g.free(x, A, z) and g.set(x, A, z, 'black_plate_slab[type=bottom]'); x, z = at(14, 14); g.free(x, A, z) and g.set(x, A, z, 'black_plate_slab[type=bottom]')
    for a in (55, 140, 220, 305): x, z = at(13, a); g.free(x, A, z) and lamp(g, x, A, z, 3)
    x, z = at(7, 175); g.mark('foe:' + GUARDS[k], x, A, z); x, z = at(6, 285); g.mark('foe:' + GUARDS[k], x, A, z); x, z = at(6, 60); g.mark('foe:tryhound', x, A, z)


@build('army_camps', size=(377, 34, 377), base=(188, 4, 188))
def army_camps(g):
    """Six camps in a ring around the machine, and the road from the White Flag Camp to its door."""
    C, G = 188, 4
    for k in range(6): a = 30 + 60 * k; x, z = polar(C, C, 158, a); army_camp(g, k, round(x), round(z), G, a)
    g.box(C - 3, G - 1, C + 100, C + 3, G - 1, C + 186, 'dirt'); g.box(C - 2, G, C + 98, C + 2, G, C + 187, ROAD); g.box(C - 3, G + 1, C + 98, C + 3, G + 6, C + 187, 'air'); [lamp(g, C + s * 3, G + 1, C + z, 4) for z in range(104, 186, 16) for s in (-1, 1)]


@build('army_camps_far', size=(111, 34, 111), base=(55, 4, 55))
def army_camps_far(g):
    """The same six armies around a smaller machine that fell over long ago."""
    C, G = 55, 4; g.cyl(C, G - 2, C, 34, 2, 'dirt'); g.cyl(C, G, C, 34, 1, MUD); g.cyl(C, G + 1, C, 34, 14, 'air')
    for k in range(6): a = 60 * k; x, z = polar(C, C, 38, a); army_camp(g, k, round(x), round(z), G, a)
    landship(g, C, G + 1, C, loot=False); [lamp(g, round(x), G + 1, round(z), 4) for x, z in (polar(C, C, 18, a) for a in range(30, 360, 60))]


# --- No Man's Land ------------------------------------------------------------------------------------------------------
def heap(g, x, y, z): g.set(x, y, z, 'broken_heap'); g.mark('search', x, y, z)


def landship(g, x, y, z, loot=True, m='black_plate', band='orange_concrete'):
    """An iron box on two tracks, thirteen long, half sunk. One climbs in at the back."""
    for s in (-1, 1): g.where(x - 8, y - 1, z + s * 5 - 1, x + 8, y + 6, z + s * 5 + 1, lambda a, b, c: ((a - x) / 8.) ** 2 + ((b - y - 2) / 3.6) ** 2 < 1.05, 'line_pipe'); g.where(x - 7, y, z + s * 5 - 1, x + 7, y + 4, z + s * 5 + 1, lambda a, b, c: ((a - x) / 6.6) ** 2 + ((b - y - 2) / 2.4) ** 2 < 1, m)
    g.box(x - 7, y, z - 4, x + 6, y + 6, z + 4, m); g.box(x - 6, y + 1, z - 3, x + 5, y + 5, z + 3, 'air'); g.box(x - 7, y + 4, z - 4, x + 6, y + 4, z + 4, band); g.box(x - 6, y + 1, z - 3, x + 5, y + 5, z + 3, 'air'); g.cyl(x + 1, y + 7, z, 3, 2, m); g.line((x + 3, y + 8, z), (x + 10, y + 9, z), 'line_pipe', .8)
    g.box(x - 7, y + 1, z - 1, x - 7, y + 3, z + 1, 'air'); g.box(x - 9, y, z - 1, x - 8, y, z + 1, PLANK); g.set(x - 10, y, z, 'spruce_slab[type=bottom]'); g.set(x + 2, y + 5, z - 2, LAMP); g.set(x - 4, y + 5, z + 2, LAMP); g.set(x + 4, y + 1, z - 3, 'barrel[facing=up]'); g.box(x + 6, y + 2, z + 1, x + 6, y + 3, z + 2, 'iron_bars')
    if loot: heap(g, x + 3, y + 1, z + 2)


def field(g, W, D, spots, trenches, holes):
    """Mud, boarded trenches, craters and rubbish, and free ground around the wrecks. Gives back how near the edge everything is."""
    G, A = 8, 9; rng = np.random.default_rng(9); X, Z = np.meshgrid(np.arange(W), np.arange(D), indexing='ij'); rim = np.maximum(np.abs(X - W // 2) / (W // 2), np.abs(Z - D // 2) / (D // 2)) + .06 * np.sin(X * .19) + .05 * np.sin(Z * .31); inn = rim < .95
    g.where(0, A, 0, W - 1, A + 12, D - 1, lambda *_: inn[:, None, :], 'air'); g.where(0, G - 5, 0, W - 1, G - 1, D - 1, lambda *_: inn[:, None, :], mix(('dirt', 3), ('coarse_dirt', 2))); g.where(0, G, 0, W - 1, G, D - 1, lambda *_: inn[:, None, :], MUD)
    away = lambda x, z, r: all(hypot(x - a, z - b) > r for a, b in spots)
    # two trenches with steps, boarded
    for z0, s in trenches:
        pts = [(6 + 16 * i, z0 + (6 if i % 2 else 0)) for i in range((W - 11) // 16 + 1)]
        for (x0, za), (x1, zb) in zip(pts, pts[1:]):
            for x in range(x0, x1 + 1):
                z = round(za + (zb - za) * (x - x0) / 16)
                if not away(x, z, 17): continue
                g.box(x, G - 3, z - 2, x, G, z + 2, PLANK); g.box(x, G - 2, z - 1, x, A + 2, z + 1, 'air'); g.set(x, A, z + s * 3, 'sandbags'); x % 13 == 0 and g.set(x, G - 3, z, LAMP); x % 16 == 14 and [g.set(x, G - 2 + j, z - s * (j - 0) - (0 if j else 0), f"spruce_stairs[facing={'north' if s > 0 else 'south'}]") for j in (0, 1)]
    # craters, some with yellow sulfur at the bottom, some with water
    for i in range(holes):
        x, z, r = 12 + rng.random() * (W - 24), 10 + rng.random() * (D - 20), 2.6 + rng.random() * 3.4
        if not away(x, z, 13 + r) or min(abs(z - q - 3) for q, _ in trenches) < 7 + r: continue
        g.sphere(x, G + 1.6, z, r, 'air', squash=.75); y = int(G + 1.6 - r * .75)
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if hypot(dx, dz) < r * .7 and i % 3 != 2: q = next((h for h in range(G, G - 6, -1) if not g.free(int(x) + dx, h, int(z) + dz)), None); q and (dx * 5 + dz * 3 + i) % 4 == 0 and g.set(int(x) + dx, q, int(z) + dz, 'battle_sulfur_ore')
        if i % 3 == 2: g.cyl(round(x), y + 1, round(z), r * .7, 1, 'water')
    # what stands about
    for i in range(holes + holes // 3):
        x, z = int(8 + rng.random() * (W - 16)), int(8 + rng.random() * (D - 16))
        if not away(x, z, 15) or min(abs(z - q - 3) for q, _ in trenches) < 7 or not g.free(x, A, z) or g.free(x, G, z) or rim[x, z] > .9: continue
        if i % 4 == 0: g.tree(x, A, z, 'dead', 6)
        elif i % 4 == 1: [g.line((x + 2 * j, A, z), (x + 2 * j, A + 2, z - 2), 'stripped_oak_log') for j in range(3)]
        elif i % 4 == 2: [g.set(x + j, A, z, 'sandbags') for j in range(4)]
        else: lamp(g, x, A, z, 3)
    return rim


def ram(g, x, A, z, G=8):
    """An iron ram on wheels, under a tin roof."""
    g.line((x - 13, A + 4, z), (x + 13, A + 4, z), 'dark_oak_log', 1.3); g.sphere(x + 15, A + 4, z, 2.6, 'black_plate'); g.gable(x - 9, A + 7, z - 5, x + 8, z + 5, 'corrugated', 'x', 1, 0); [g.box(x + a, A, z + b, x + a, A + 7, z + b, 'dark_oak_log') for a in (-9, 0, 8) for b in (-5, 5)]; [g.ring(x + a, A + 2, z + b, 2, 'dark_oak_planks', axis='z') for a in (-5, 4) for b in (-6, 6)]; g.box(x - 9, G, z - 5, x + 8, G, z + 5, PLANK); [g.set(x + 1, A + 6, z + b, LAMP) for b in (-5, 5)]; heap(g, x - 2, A, z + 3)


def balloon(g, x, A, z, G=8):
    """A balloon that came down with its basket."""
    g.sphere(x + 4, A + 6, z + 2, 8, lambda a, b, c: 'flag_2' if int((a + c) // 3) % 2 else 'white_wool', squash=.72); g.sphere(x + 4, A + 5, z + 2, 6.6, 'air', squash=.7); g.box(x - 6, A, z - 2, x + 3, A + 2, z + 4, 'air'); g.box(x - 11, A, z - 2, x - 7, A + 2, z + 2, PLANK); g.box(x - 10, A + 1, z - 1, x - 8, A + 2, z + 1, 'air'); [g.line((x - 9, A + 2, z + s * 2), (x, A + 7, z + s * 4), 'chain') for s in (-1, 1)]; g.set(x + 5, A, z + 6, LAMP); g.set(x + 2, A, z - 2, LAMP); heap(g, x + 6, A, z + 2); g.cyl(x + 4, G, z + 2, 7, 1, MUD); g.box(x - 4, A, z + 1, x + 2, A + 2, z + 3, 'air')


def wagon_wreck(g, x, A, z, G=8):
    """An armoured wagon on a piece of track."""
    g.box(x - 14, G, z - 1, x + 14, G, z + 1, mix(('gravel', 2), ('spruce_planks', 1))); g.box(x - 14, A, z, x - 8, A, z, 'rail[shape=east_west]'); g.box(x - 7, A + 1, z - 3, x + 7, A + 7, z + 3, 'fort_brick'); g.box(x - 6, A + 2, z - 2, x + 6, A + 6, z + 2, 'air'); g.box(x - 7, A + 1, z - 3, x + 7, A + 1, z + 3, 'black_plate'); g.box(x - 7, A + 7, z - 3, x + 7, A + 7, z + 3, 'black_plate'); [g.ring(x + a, A + 1, z + b, 1, 'line_pipe', axis='z') for a in (-5, 5) for b in (-4, 4)]; [g.box(x + a, A + 4, z + b, x + a + 1, A + 4, z + b, 'iron_bars') for a in (-4, 3) for b in (-3, 3)]
    g.box(x - 1, A + 2, z + 3, x + 1, A + 4, z + 3, 'air'); g.stairs(x, A, z + 5, 2, 'spruce_planks', 'north', 3); [g.set(x + a, A + 6, z, LAMP) for a in (-4, 4)]; heap(g, x - 5, A + 2, z - 1)


@build('no_mans_land', size=(171, 92, 131), base=(85, 8, 65))
def no_mans_land(g):
    """Eight wrecked war machines between craters and trenches. Every one of them can be climbed."""
    G, A = 8, 9; spots = [(30, 62), (72, 30), (118, 62), (28, 104), (144, 28), (98, 106), (142, 102), (34, 24)]; rim = field(g, 171, 131, spots, ((46, 1), (84, -1)), 34)
    # 1: the siege tower. 2: the big gun
    x, z = spots[0]; IVY = mix(('spruce_planks', 4), ('moss_block', 2), ('oak_leaves[persistent=true]', 1))
    for k in range(4): h, r = 9 * k, 8 - k; g.box(x - r, A + 2 + h, z - r, x + r, A + 2 + h, z + r, PLANK); [g.box(x + a * r, A + 2 + h, z + b * r, x + a * r, A + 10 + h, z + b * r, 'dark_oak_log') for a in (-1, 1) for b in (-1, 1)]; g.where(x - r, A + 3 + h, z - r, x + r, A + 10 + h, z + r, lambda a, b, c, r=r: ((np.abs(a - x) == r) ^ (np.abs(c - z) == r)) & ((a * 3 + b * 5 + c * 7) % 11 < 7), IVY); g.set(x - 3, A + 9 + h, z, LAMP) if False else g.set(x - r + 1, A + 3 + h, z - r + 1, LAMP)
    g.box(x - 5, A + 38, z - 5, x + 5, A + 38, z + 5, 'dark_oak_planks'); g.battlement(x - 5, A + 39, z - 5, x + 5, z + 5, 'dark_oak_planks'); g.box(x, A, z, x, A + 38, z, 'dark_oak_log'); g.box(x + 1, A, z, x + 1, A + 38, z, 'ladder[facing=east]'); g.set(x + 1, A + 39, z, 'air'); heap(g, x + 4, A + 12, z + 4); g.set(x - 3, A + 39, z + 3, LAMP)
    for a in (-1, 1): [g.ring(x + 6 * a, A + 2, z + 9 * b, 4, 'dark_oak_planks', t=2, axis='z') for b in (-1, 1)]
    x, z = spots[1]; u = (.62, .785); at = lambda t: (x - 14 + u[0] * t, A + 2 + u[1] * t); g.cyl(x - 14, G, z, 9, 1, STONES)
    for t in np.arange(0, 52, .5): q = at(t); g.sphere(q[0], q[1], z, 5.6 - t * .02, 'cut_copper' if int(t) % 13 < 2 else mix(('black_plate', 6), ('oxidized_copper', 1)))
    for t in np.arange(6, 56, .5): q = at(t); g.sphere(q[0], q[1], z, 3.2, 'air')
    for s in (-1, 1): g.ring(x - 11, A + 7, z + s * 7, 7, 'dark_oak_planks', t=2, axis='z'); [g.line((x - 11, A + 7, z + s * 7), (x - 11 + 6 * cos(radians(a)), A + 7 + 6 * sin(radians(a)), z + s * 7), 'dark_oak_log') for a in range(0, 360, 60)]
    g.cyl(x + 14, G - 1, z + 6, 3, 1, STONES); g.box(x - 20, A, z - 1, x - 11, A + 3, z + 1, 'air'); g.box(x - 20, G, z - 1, x - 12, G, z + 1, PLANK); g.set(x - 12, A, z + 1, LAMP); heap(g, x - 11, A, z - 1); g.box(x - 11, G, z - 1, x - 11, G, z + 1, PLANK)
    # 3: the walking engine
    x, z = spots[2]; g.box(x - 9, A + 9, z - 6, x + 9, A + 18, z + 6, STEEL); g.box(x - 8, A + 10, z - 5, x + 8, A + 17, z + 5, 'air'); g.walls(x - 10, A + 13, z - 7, x + 10, A + 13, z + 7, 'orange_concrete'); g.sphere(x + 12, A + 14, z, 4.4, STEEL); [g.sphere(x + 15, A + 15, z + s * 2, 1.2, LAMP) for s in (-1, 1)]; stack(g, x - 6, A + 19, z - 4, 1.5, 9, 'black_plate')
    for a, b, f in ((-7, -7, -4), (7, -7, 4), (-7, 7, 3), (7, 7, -4)): g.line((x + a, A + 10, z + b), (x + a + f, A + 5, z + b * 1.3), 'black_plate', r=1.6); g.line((x + a + f, A + 5, z + b * 1.3), (x + a, A, z + b * 1.3), 'black_plate', r=1.4); g.box(x + a - 2, G, z + b * 1.3 - 2, x + a + 2, A, z + b * 1.3 + 2, 'black_plate')
    g.stairs(x - 19, A, z, 9, PLANK, 'east', 3); g.box(x - 9, A + 10, z - 1, x - 9, A + 12, z + 1, 'air'); g.box(x - 10, A + 9, z - 1, x - 10, A + 9, z + 1, PLANK); g.box(x - 10, A + 10, z - 1, x - 10, A + 13, z + 1, 'air'); [g.set(x + d, A + 17, z, LAMP) for d in (-4, 4)]; heap(g, x + 6, A + 10, z + 3); g.set(x + 7, A + 10, z - 3, 'chest[facing=west]'); g.mark('extra:seventh_expedition:seventh_chair', x + 7, A + 10, z - 3)
    # 4 and 5: landships
    landship(g, *(spots[3][0], A, spots[3][1])); landship(g, *(spots[4][0], A, spots[4][1]), m='wall_plate', band='red_concrete')
    ram(g, spots[5][0], A, spots[5][1])
    balloon(g, spots[6][0], A, spots[6][1])
    wagon_wreck(g, spots[7][0], A, spots[7][1])
    # who walks about
    for who, x, z in (('soldier_3', 54, 64), ('soldier_3', 100, 66), ('deserter', 74, 66), ('pikehedge', 88, 24), ('soldier_3', 56, 104), ('pikehedge', 76, 108), ('deserter', 124, 84), ('soldier_3', 126, 26), ('deserter', 20, 80), ('pikehedge', 150, 66)): g.mark('foe:' + who, x, A + 1, z)
    g.box(80, G - 1, 118, 90, G, 128, MUD); g.box(80, A, 118, 90, A + 14, 128, 'air'); g.mark('waystation', 85, A, 123)


@build('no_mans_land_far', size=(101, 40, 101), base=(50, 8, 50))
def no_mans_land_far(g):
    """A smaller piece of the same front: four wrecks, one trench, craters."""
    G, A = 8, 9; spots = [(24, 24), (76, 22), (26, 78), (74, 72)]; field(g, 101, 101, spots, ((46, 1),), 20)
    landship(g, spots[0][0], A, spots[0][1]); ram(g, spots[1][0], A, spots[1][1]); wagon_wreck(g, spots[2][0], A, spots[2][1]); balloon(g, spots[3][0], A, spots[3][1])
    for who, x, z in (('soldier_3', 48, 34), ('soldier_3', 50, 64), ('deserter', 40, 60), ('pikehedge', 62, 38), ('deserter', 84, 50)): g.mark('foe:' + who, x, A + 1, z)
    g.box(45, G - 1, 87, 55, G, 97, MUD); g.box(45, A, 87, 55, A + 14, 97, 'air'); g.mark('waystation:no_mans_land', 50, A, 92)


def stack(g, x, y, z, r, h, m='soot_brick'):
    g.cone(x, y, z, r + 1.5, 5, m, r2=r); g.tube(x, y, z, r, h, m, t=1)
    for k in range(8, h, 9): g.ring(x, y + k, z, r + .7, 'black_plate')
    g.ring(x, y + h - 1, z, r + 1, 'black_plate', t=1); g.cyl(x, y + h - 3, z, max(0, r - 1), 1, 'hay_block'); g.set(x, y + h - 2, z, 'campfire')


# --- the Army Farm and the Flooded Trench -------------------------------------------------------------------------------
@build('army_farm', size=(87, 26, 79), base=(43, 4, 39))
def army_farm(g):
    """Long rows of Camp Wheat. In the ditches between them sit the frogs."""
    G, A = 4, 5; X, Z = np.meshgrid(np.arange(87), np.arange(79), indexing='ij'); q = np.maximum(abs(X - 43) / 43, abs(Z - 39) / 39) + .04 * g.noise(X * 1., Z * 1., 7) < .98; g.where(0, 1, 0, 86, G, 78, lambda *_: q[:, None, :], 'dirt'); g.where(0, G, 0, 86, G, 78, lambda *_: q[:, None, :], TURF); g.where(0, A, 0, 86, A + 14, 78, lambda *_: q[:, None, :], 'air')
    for i, z in enumerate(range(8, 58, 10)):
        g.box(8, G, z, 60, G, z + 6, 'farmland[moisture=7]'); g.box(8, A, z, 60, A, z + 6, 'waitwheat_crop[age=7]'); g.box(33, G, z, 35, G, z + 6, ROAD); g.box(33, A, z, 35, A, z + 6, 'air')
        g.box(8, G - 1, z + 8, 60, G, z + 8, 'water'); g.box(8, G - 2, z + 7, 60, G - 1, z + 9, 'mud'); g.box(8, G - 1, z + 8, 60, G, z + 8, 'water'); g.box(33, G, z + 7, 35, G, z + 9, PLANK); [g.set(x, A, z + 8, 'lily_pad') for x in range(11 + i, 60, 9) if abs(x - 34) > 2]
        g.mark('foe:backchat', 18 + 5 * i, A, z + 7); g.mark('foe:backchat' if i % 2 else 'foe:scarecut', 46 + 2 * i, A, z + 7)
    for x, z in ((20, 21), (48, 41), (22, 51)): g.box(x, A, z, x, A + 1, z, 'spruce_fence'); g.set(x, A + 1, z, 'hay_block'); g.set(x, A + 2, z, 'carved_pumpkin[facing=south]')
    g.house(66, G, 14, 80, 26, h=5, wall='white_door_board', frame='stripped_spruce_log', roof='fort_brick', base='field_stone', floor=PLANK, door='west', along='z', wood='spruce', furnish=False, smoke=False); g.box(67, A, 15, 69, A + 2, 17, 'hay_block'); g.box(77, A, 23, 79, A + 1, 25, 'hay_block'); g.set(79, A, 15, 'chest[facing=west]'); g.mark('chest', 79, A, 15); g.set(74, A, 25, 'composter'); g.hanging_lamp(73, A + 5, 20, 1, LAMP); g.mark('foe:scarecut', 72, A, 20)
    for x, z in ((64, 34), (70, 42), (76, 34)): g.cyl(x, A, z, 2, 3, 'hay_block'); g.cone(x, A + 3, z, 2, 2, 'hay_block')
    g.railing([(5, A, 5), (63, A, 5), (63, A, 30)], 'spruce_fence'); g.railing([(5, A, 5), (5, A, 60), (28, A, 60)], 'spruce_fence'); [lamp(g, x, A, z, 4) for x, z in ((34, 5), (34, 62), (62, 32), (5, 33), (64, 12), (52, 62), (78, 48))]; g.box(33, G, 57, 35, G, 74, ROAD); flag(g, 63, A, 8, 'flag_5', 11)
    g.box(66, G, 58, 76, G, 68, TURF); g.box(66, A, 58, 76, A + 14, 68, 'air'); g.mark('waystation', 71, A, 63)


@build('flooded_trench', size=(121, 30, 61), base=(60, 12, 30))
def flooded_trench(g):
    """A trench so long that it became a river. Boards along both sides, and in the walls the rooms where they slept."""
    G, A = 12, 13; X, Z = np.meshgrid(np.arange(121), np.arange(61), indexing='ij'); mid = 28 + 6 * np.sin(X / 11.) + 2.5 * np.sin(X / 4.7); d = abs(Z - mid); land = (np.maximum(abs(X - 60) / 60, abs(Z - 30) / 30) + .04 * g.noise(X * 1., Z * 1., 6)) < .97; long_ = (X > 6) & (X < 114)
    lay = lambda y0, y1, q, m: g.where(0, y0, 0, 120, y1, 60, lambda *_: q[:, None, :], m)
    lay(1, G - 1, land, mix(('dirt', 3), ('coarse_dirt', 1))); lay(G, G, land, mix(('trodden_mud', 4), ('grass_block', 4), ('mud', 1))); lay(A, A + 12, land, 'air'); lay(G - 7, G, land & long_ & (d < 9), PLANK); lay(G - 2, G, land & long_ & (d < 8), 'air'); lay(G - 8, G - 3, land & long_ & (d < 6), 'mud'); lay(G - 7, G - 3, land & long_ & (d < 5), 'water'); lay(G - 3, G - 3, land & long_ & (d >= 5) & (d < 8), PLANK); lay(A, A, land & long_ & (d >= 9) & (d < 10) & ((X // 3) % 4 > 0), 'sandbags')
    M = lambda x: int(round(28 + 6 * sin(x / 11) + 2.5 * sin(x / 4.7)))
    for x, s in ((14, 1), (38, -1), (62, 1), (86, -1), (106, 1)):   # steps down to the boards
        z = M(x) + s * 8; g.box(x - 1, G - 2, z - 1, x + 1, G + 1, z + 4 * s + 1, 'air') if s > 0 else g.box(x - 1, G - 2, z - 5, x + 1, G + 1, z + 1, 'air'); [g.box(x - 1, G - 2 + j, z + s * j, x + 1, G - 2 + j, z + s * j, f"spruce_stairs[facing={'south' if s > 0 else 'north'}]") for j in range(3)]; [g.box(x - 1, G - 3, z + s * j, x + 1, G - 3 + j, z + s * j, PLANK) if j == 0 else g.box(x - 1, G - 3, z + s * j, x + 1, G - 3 + j, z + s * j, PLANK) for j in range(3)]
    for x in (26, 74):   # bridges
        g.box(x - 1, G, M(x) - 10, x + 1, G, M(x) + 10, PLANK); [g.box(x + q, A, M(x) - 8, x + q, A, M(x) + 8, 'spruce_fence') for q in (-2, 2)]; [g.box(x + q, G, M(x) - 8, x + q, G, M(x) + 8, PLANK) for q in (-2, 2)]
    for k, (x, s) in enumerate(((50, 1), (96, 1), (20, -1))):   # rooms in the wall
        z0 = M(x) + s * 9; z1 = z0 + s * 6; a, b = min(z0, z1), max(z0, z1); g.hollow(x - 4, G - 3, a, x + 4, G + 1, b, 'spruce_planks', floor=PLANK); g.box(x - 5, G + 2, a, x + 5, G + 2, b, TURF); g.box(x - 1, G - 2, M(x) + s * 7, x + 1, G, z0, 'air'); g.box(x - 1, G - 3, M(x) + s * 7, x + 1, G - 3, z0, PLANK)
        g.set(x + 2, G - 2, z1 - s, f"chest[facing={'north' if s > 0 else 'south'}]"); g.mark('chest', x + 2, G - 2, z1 - s); g.set(x - 3, G - 2, z1 - s, 'barrel[facing=up]'); g.set(x - 2, G, z1 - s, LAMP); g.set(x + 3, G - 2, z0 + s, 'hay_block')
    for x in range(10, 114, 9): z = M(x); [g.set(x, G - 2, z + s * 7, LAMP) for s in (-1, 1)] if g.free(x, G - 2, z + 7) and g.free(x, G - 2, z - 7) and x % 2 else [lamp(g, x, A, z + s * 12, 3) for s in (-1, 1) if 2 < z + s * 12 < 58 and g.free(x, A, z + s * 12)]
    for i, x in enumerate((16, 32, 44, 58, 70, 84, 100, 108)): g.mark('foe:rivetjack', x, G - 2, M(x) + (6 if i % 2 else -6))
    for x in (12, 33, 60, 88): g.set(x, G - 2, M(x), 'lily_pad')
    g.box(54, G - 1, 48, 64, G, 58, MUD); g.box(54, A, 48, 64, A + 14, 58, 'air'); g.mark('waystation', 59, A, 53); flag(g, 48, A, 52, 'flag_4', 10)


# --- small things for the ground ------------------------------------------------------------------------------------------
def pf(id, size, draw, **k): return prefab(id, size=size, **k)(lambda g: draw(g))
pf('pipe_stump', (9, 8, 9), lambda g: (g.tube(4, 1, 4, 3, 4, 'line_pipe'), g.ring(4, 4, 4, 4, 'black_plate'), g.set(4, 1, 4, 'poppy'), g.set(3, 1, 4, 'fern')))
pf('wind_pine', (13, 16, 9), lambda g: (g.line((3, 1, 4), (6, 12, 4), 'spruce_log'), [g.sphere(6 + k, 5 + 3 * k, 4, 3.3 - .6 * k, 'spruce_leaves[persistent=true]', squash=.45) for k in range(4)], g.line((3, 1, 4), (6, 12, 4), 'spruce_log')))
pf('rope_cairn', (5, 9, 5), lambda g: (g.cone(2, 1, 2, 2, 3, STONES), g.box(2, 4, 2, 2, 7, 2, 'spruce_fence'), g.set(3, 7, 2, 'orange_wool'), g.set(4, 6, 2, 'orange_wool')))
pf('boulder_heap', (9, 6, 9), lambda g: g.rocks(4, 1, 4, 3))
pf('spoil_heap', (17, 11, 17), lambda g: (g.cone(8, 0, 8, 8, 8, SLAG), g.where(0, 0, 0, 16, 10, 16, lambda X, Y, Z: (np.hypot(X - 8, Z - 8) < 8 - Y) & ((X * 2 + Y * 3) % 9 < 2), 'grass_block[snowy=false]'), g.set(8, 8, 8, 'dead_bush')))
pf('rail_scrap', (11, 5, 7), lambda g: (g.box(1, 1, 3, 9, 1, 3, 'rail[shape=east_west]'), g.box(5, 1, 1, 7, 2, 2, 'black_plate'), g.set(6, 3, 1, 'coal_block'), g.set(5, 1, 5, 'clinker')))
pf('shed', (7, 8, 7), lambda g: (g.hollow(1, 0, 1, 5, 3, 5, 'cast_stone', floor='gravel'), g.door(3, 1, 5, 'oak'), g.gable(1, 4, 1, 5, 5, 'oak_planks', 'x', 1, 1, 'red_concrete'), g.set(2, 1, 2, 'barrel'), g.set(4, 1, 2, 'lantern')))
pf('washing_line', (11, 6, 3), lambda g: (g.box(1, 1, 1, 1, 4, 1, 'oak_fence'), g.box(9, 1, 1, 9, 4, 1, 'oak_fence'), [g.set(x, 4, 1, 'chain[axis=x]') for x in range(2, 9)], [g.set(x, 3, 1, c + '_wall_banner[facing=south]') for x, c in ((3, 'gray'), (5, 'red'), (7, 'gray'))]))
pf('dry_wall', (15, 5, 5), lambda g: (g.box(1, 1, 2, 12, 1, 2, STONES), g.box(2, 2, 2, 8, 2, 2, STONES), g.set(12, 2, 2, 'field_stone_slab'), g.set(13, 1, 3, 'cobblestone'), g.set(14, 1, 1, 'field_stone')))
pf('hay_rick', (7, 9, 7), lambda g: (g.cyl(3, 1, 3, 2, 3, 'hay_block'), g.cone(3, 4, 3, 3, 3, 'hay_block'), g.set(3, 7, 3, 'oak_fence')))
pf('tidy_oak', (9, 12, 9), lambda g: (g.box(4, 1, 4, 4, 5, 4, 'oak_log'), g.box(2, 5, 2, 6, 9, 6, 'oak_leaves[persistent=true]'), g.box(4, 5, 4, 4, 7, 4, 'oak_log')))
pf('clipped_poplar', (5, 14, 5), lambda g: (g.box(2, 1, 2, 2, 4, 2, 'oak_log'), g.cyl(2, 3, 2, 1.5, 8, 'oak_leaves[persistent=true]'), g.set(2, 11, 2, 'oak_leaves[persistent=true]')))
pf('stake_row', (13, 4, 5), lambda g: [(g.line((x, 1, 3), (x, 3, 1), 'stripped_oak_log')) for x in range(1, 12, 2)])
pf('dud_cannon', (7, 5, 9), lambda g: (g.box(2, 1, 3, 4, 1, 6, 'dark_oak_planks'), g.line((3, 2, 6), (3, 3, 1), 'black_plate'), g.set(1, 1, 4, 'dark_oak_trapdoor[open=true,facing=west]'), g.set(5, 1, 4, 'dark_oak_trapdoor[open=true,facing=east]'), g.set(5, 1, 7, 'cobblestone_wall')))
pf('target_stand', (5, 6, 3), lambda g: (g.box(2, 1, 1, 2, 2, 1, 'oak_fence'), g.box(1, 3, 1, 3, 4, 1, 'hay_block'), g.set(2, 3, 1, 'target')))

@prefab('needle', size=(13, 34, 13), base=(6, 3, 6))
def needle(g):
    for y in range(0, 28): g.cyl(6 + sin(y * .3), y, 6 + cos(y * .4), max(.8, 5 - y * .15 + sin(y * .9) * .7), 1, mix(('stone', 3), ('yard_rock', 3), ('andesite', 2)))
    g.box(7, 27, 6, 7, 32, 6, 'spruce_fence'); g.box(8, 30, 6, 10, 32, 6, 'orange_wool')

@prefab('lost_sail', size=(13, 11, 9), base=(6, 1, 4))
def lost_sail(g):
    g.line((3, 1, 4), (6, 10, 4), 'stripped_spruce_log')
    for i in range(8): g.line((4 + i * .3, 2 + i, 4), (11 - i * .6, 1 + i * .7, 4 + 2 * sin(i)), 'orange_canvas' if i % 3 else 'white_wool')

@prefab('dead_wheel', size=(13, 11, 7), base=(6, 2, 3))
def dead_wheel(g):
    g.ring(6, 5, 3, 5, 'black_plate', t=1.4, axis='z'); [g.line((6, 5, 3), (6 + 4.4 * cos(radians(a)), 5 + 4.4 * sin(radians(a)), 3), 'line_pipe') for a in range(0, 360, 60)]; g.sphere(6, 5, 3, 1.2, 'orange_concrete')

@prefab('lone_stack', size=(11, 32, 11), base=(5, 2, 5))
def lone_stack(g):
    g.cyl(5, 2, 5, 4, 1, 'slag'); stack(g, 5, 3, 5, 2.4, 26)

@prefab('scrap_tree', size=(9, 13, 9), base=(4, 1, 4))
def scrap_tree(g):
    g.box(4, 1, 4, 4, 10, 4, 'line_pipe'); [g.line((4, 5 + i, 4), (4 + 3.4 * cos(i * 2.2), 8 + i, 4 + 3.4 * sin(i * 2.2)), 'line_pipe') for i in range(4)]; [g.set(round(4 + 3.4 * cos(i * 2.2)), 9 + i, round(4 + 3.4 * sin(i * 2.2)), 'corrugated_slab') for i in range(3)]; g.set(4, 11, 4, 'lantern')

@prefab('row_birch', size=(9, 14, 9), base=(4, 1, 4))
def row_birch(g): g.tree(4, 2, 4, 'birch', 7)

@prefab('beanpoles', size=(7, 6, 5), base=(3, 1, 2))
def beanpoles(g):
    g.floor(0, 1, 1, 6, 3, 'dirt'); [g.box(x, 2, z, x, 4, z, 'jungle_fence') for x in (0, 2, 4, 6) for z in (1, 3)]; g.box(0, 5, 2, 6, 5, 2, 'azalea_leaves[persistent=true]'); [g.set(x, 2, 2, 'fern') for x in range(7)]

@prefab('square_bush', size=(5, 5, 5), base=(2, 1, 2))
def square_bush(g): g.box(1, 2, 1, 3, 3, 3, 'oak_leaves[persistent=true]'); g.set(2, 1, 2, 'oak_log'); g.set(2, 4, 2, 'oak_leaves[persistent=true]')

pf('crater', (11, 6, 11), lambda g: (g.sphere(5, 5, 5, 4.2, 'air', squash=.8), g.where(0, 0, 0, 10, 4, 10, lambda X, Y, Z: abs(np.hypot(np.hypot(X - 5, Z - 5), (Y - 5) / .8) - 4.7) < .6, 'coarse_dirt')), base=(5, 4, 5))
pf('sulfur_crater', (11, 6, 11), lambda g: (g.sphere(5, 5, 5, 4.2, 'air', squash=.8), g.where(0, 0, 0, 10, 4, 10, lambda X, Y, Z: abs(np.hypot(np.hypot(X - 5, Z - 5), (Y - 5) / .8) - 4.7) < .6, mix(('coarse_dirt', 5), ('battle_sulfur_ore', 1)))), base=(5, 4, 5))
pf('sandbag_wall', (9, 4, 4), lambda g: (g.box(1, 1, 1, 7, 1, 1, 'sandbags'), g.box(2, 2, 1, 5, 2, 1, 'sandbags'), g.set(7, 1, 2, 'sandbags'), g.set(1, 1, 2, 'sandbags')))
pf('dead_tree', (11, 13, 11), lambda g: g.tree(5, 1, 5, 'dead', 8))
pf('straw_dummy', (3, 5, 3), lambda g: (g.set(1, 1, 1, 'dark_oak_fence'), g.set(1, 2, 1, 'hay_block'), g.set(1, 3, 1, 'carved_pumpkin[facing=south]')))
pf('red_flag', (7, 12, 3), lambda g: (g.box(1, 1, 1, 1, 9, 1, 'stripped_birch_log'), g.box(2, 6, 1, 5, 8, 1, 'red_wool'), g.box(2, 7, 1, 5, 7, 1, 'white_wool')))


@prefab('trench_piece', size=(17, 7, 7), base=(8, 4, 3))
def trench_piece(g):
    """Two deep, with a step at each end: cannonballs fly over whoever stands in it."""
    g.box(1, 2, 1, 15, 4, 5, PLANK); g.box(2, 3, 3, 14, 6, 3, 'air'); g.set(2, 3, 3, 'spruce_stairs[facing=west]'); g.set(14, 3, 3, 'spruce_stairs[facing=east]'); [g.set(x, 5, 1, 'sandbags') for x in range(3, 14) if x % 5]; g.set(8, 2, 3, LAMP)


# --- where things stand -------------------------------------------------------------------------------------------------
site('camp', 'The White Flag Camp', 0, at=(0, 262), pad=8, icon='camp', safe=True, known=True, hint='Safe. Everything you need stands around the square.')
site('machine_hall', 'The Machine Hall', 0, 0, pad=8, icon='boss', known=True, hint='The round iron hall with nine pipes. The altar stands inside.')
site('army_camps', 'The Six Army Camps', 0, at=(0, 0), rise=0, pad=4, icon='camp', road=False, known=True, hint='Six camps around the machine. Each has a chest, and a scrap heap behind the tents.')
site('no_mans_land', "No Man's Land", 400, 235, pad=12, icon='ruin', known=True, hint='Search the eight wrecked war machines.')
site('army_farm', 'The Army Farm', 390, 140, pad=10, icon='village', known=True, hint='Long rows of Camp Wheat, and big frogs in the ditches.')
site('flooded_trench', 'The Flooded Trench', 345, 105, pad=10, icon='ruin', known=True, hint='Good fishing. Iron crabs live here.')
spread('no_mans_land', ['no_mans_land_far'], zones=['no_mans_land'], pad=10); spread('army_farm', ['army_farm'], zones=['farm_land'], pad=8); spread('flooded_trench', ['flooded_trench'], zones=['wet_land'], pad=8); spread('army_camps', ['army_camps_far'], pad=8)   # last: they belong to no land of their own, so they make room for the others
