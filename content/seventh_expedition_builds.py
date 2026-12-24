"""Buildings of the Yard: the Coupling, six towns out of one kit, and what lies about between them."""
from math import atan2, cos, degrees, hypot, pi, radians, sin, sqrt

import numpy as np
from wk import *

polar = lambda cx, cz, r, deg: (cx + r * sin(radians(deg)), cz - r * cos(radians(deg)))  # 0 is north, 90 is east
face = lambda dx, dz: ('east' if dx > 0 else 'west') if abs(dx) > abs(dz) else ('south' if dz > 0 else 'north')
STONES = mix(('field_stone', 7), ('cobblestone', 2), ('mossy_cobblestone', 1))
HULL = mix(('wall_plate', 6), ('black_plate', 1), ('line_pipe', 1))
TURF = mix(('grass_block', 8), ('moss_block', 1))
GRAVEL = mix(('parade_gravel', 6), ('coarse_dirt', 1))
MEANT = [('coupling', None, 'loose:lecture_glass', 'chalk lines of the drawing in the open ring'),
         ('coupling', (-80, 1, -40, -45, 160, 10), 'edge', 'the left arm: steps have gone and nobody put a rope there, the quest says so'),
         ('trial_gate', None, 'loose:second_step', 'the steps one has to try'),
         ('homefire', None, 'loose:_wool', 'pennants on lines between the rocks'), ('homefire', None, 'hangs:chain', 'the lines that hold the big lantern'),
         ('homefire', None, 'edge:yard_rock', 'bare rock beside the walkways, nobody built there')]
SLAG = mix(('slag', 8), ('clinker', 1), ('coarse_dirt', 1))
PIPES = [220 + 35 * k for k in range(9)]

# One kit, six dictionaries.
KIT = {1: dict(wall='field_stone', frame='field_stone', roof='deepslate_tiles', base='cobblestone', wood='birch', floor='birch_planks', pitch=1),
       2: dict(wall='calcite', frame='blue_copper', roof='blue_copper', base='cast_stone', wood='cherry', floor='smooth_quartz', pitch=1),
       3: dict(wall='fort_brick', frame='polished_andesite', roof='dark_oak_planks', base='stone_bricks', wood='dark_oak', floor='spruce_planks', pitch=1),
       4: dict(wall='black_plate', frame='polished_blackstone', roof='fort_brick', base='polished_blackstone_bricks', wood='spruce', floor='spruce_planks', pitch=1),
       5: dict(wall='cast_stone', frame='smooth_stone', roof='cast_stone', base='smooth_stone', wood='oak', floor='light_gray_concrete', pitch=1),
       6: dict(wall='orange_canvas', frame='stripped_spruce_log', roof='orange_canvas', base='spruce_planks', wood='spruce', floor='spruce_planks', pitch=1)}


def ground(g, cx, y, cz, r, m, clear=10):
    g.cyl(cx, y + 1, cz, r, clear, 'air'); g.cyl(cx, y - 1, cz, r, 2, m)


def firm(g):
    """Gravel over air drops when somebody breaks the block beside it. Andesite stays."""
    for x, y, z in np.argwhere(np.isin(g.a, [i + 1 for i, n in enumerate(g.names) if n == 'gravel'])):
        if y and (g.get(x, y - 1, z) in ('air', 'water') or y > 8 and g.free(x, y - 1, z)): g.set(x, y, z, 'andesite')  # below 8 an empty cell is the land itself


HAND = 'ochre_froglight'  # hung by people, not fed by the Line: the free ending puts every line_lamp out


def drop(g, *at):
    """Takes away small pieces that hang in the air: everything that touches these cells, relative to the base."""
    for p in at:
        todo = [tuple(int(a + b) for a, b in zip(p, g.base))]; seen = set(todo)
        for x, y, z in todo:
            for q in ((x + i, y + j, z + k) for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1)):
                if q not in seen and not g.free(*q): seen.add(q); todo.append(q)
            assert len(todo) < 40, f'{p} is no loose piece'
        for q in todo: g.set(*q, 'air')


def grow(g, x, y, z, m):
    """A plant, only where there is ground under it."""
    if g.get(x, y - 1, z) not in (None, 'air', 'water'): g.soft(x, y, z, m)


def lamp(g, x, y, z, h=4, pole='black_plate_wall'):
    while g.get(x, y - 1, z) == 'water': y -= 1; h += 1
    g.box(x, y, z, x, y + h - 1, z, pole); g.set(x, y + h, z, 'lantern')


def flag(g, x, y, z, m, h=12, w=5, t=4, d=1):
    g.box(x, y, z, x, y + h, z, 'stripped_birch_log'); g.set(x, y + h + 1, z, 'gold_block')
    for i in range(1, w + 1): g.box(x + d * i, y + h - t + (i % 3 == 2), z, x + d * i, y + h - 1 + (i % 3 == 2), z, m)


def home(g, n, x, y, z, w=9, d=8, door='south', chest=None):
    """A house of people n with its floor centred on x, z."""
    k = KIT[n]
    if n in (2, 6): return dome(g, n, x, y, z, max(4, w // 2), door, chest)
    if n == 5: return flats(g, x, y, z, w + 2, d, 2, door, chest)
    g.house(x - w // 2, y, z - d // 2, x + w // 2, z + d // 2, h=4 if n != 4 else 5, door=door, along=None, furnish=True, smoke=n != 3, **k)
    if n == 4: g.box(x - w // 2 + 1, y + 6, z - d // 2 + 1, x - w // 2 + 2, y + 15, z - d // 2 + 2, 'fort_brick'); g.set(x - w // 2 + 1, y + 16, z - d // 2 + 1, 'campfire')
    if n == 1: g.soft(x + 2, y + 1, z + d // 2 + 2, 'birch_stairs[facing=north]')
    if chest: g.mark('chest:' + chest, x - w // 2 + 1, y + 1, z)


def dome(g, n, x, y, z, r, door='south', chest=None):
    k = KIT[n]; h = 4 if n == 2 else 2; ox, oz = {'south': (0, 1), 'north': (0, -1), 'east': (1, 0), 'west': (-1, 0)}[door]
    g.cyl(x, y, z, r, 1, k['floor']); g.tube(x, y + 1, z, r, h, k['wall']); g.dome(x, y + h + 1, z, r, k['roof'], h=r if n == 2 else r - 1)
    if n == 2: g.ring(x, y + h, z, r, 'blue_copper'); g.box(x, y + h + r + 1, z, x, y + h + r + 3, z, 'lightning_rod')
    else:
        g.ring(x, y + 1, z, r, 'stripped_spruce_log')
        for a in range(4): px, pz = polar(x, z, r + 1, 45 + 90 * a); g.set(px, y + 1, pz, 'spruce_fence')
    for a in (45, 135, 225, 315): px, pz = polar(x, z, r, a); g.set(px, y + 2, pz, 'light_blue_stained_glass' if n == 2 else 'orange_stained_glass')
    g.arch(x + ox * r, y + 1, z + oz * r, 1, 2, None, door, 2, 'flat'); g.soft(x + ox * (r + 1), y + 1, z + oz * (r + 1), 'air')
    g.hanging_lamp(x, y + h + r - 1, z, 2); g.rug(x - 1, y + 1, z - 1, x + 1, z + 1, 'light_blue' if n == 2 else 'orange')
    if n == 2: g.set(x - ox * (r - 2) - oz * 2, y + 1, z - oz * (r - 2) - ox * 2, 'lectern'); g.set(x - ox * (r - 2) + oz, y + 1, z - oz * (r - 2) + ox, 'bookshelf')
    else: g.set(x - ox * (r - 2), y + 1, z - oz * (r - 2), 'barrel'); g.set(x + oz * 2, y + 1, z + ox * 2, 'hay_block')
    if chest: g.mark('chest:' + chest, x - ox * (r - 2), y + 1, z - oz * (r - 2) + (1 if ox else 0))


MURAL = ['red_concrete', 'yellow_concrete', 'light_blue_concrete', 'white_concrete', 'black_concrete']
def flats(g, x, y, z, w, d, floors, door='south', chest=None):
    x0, x1, z0, z1 = x - w // 2, x + w // 2, z - d // 2, z + d // 2; top = y + floors * 5
    g.hollow(x0, y, z0, x1, top, z1, 'cast_stone', floor='light_gray_concrete')
    for f in range(floors):
        Y = y + f * 5
        if f: g.box(x0 + 1, Y, z0 + 1, x1 - 1, Y, z1 - 1, 'light_gray_concrete')
        for X in range(x0 + 2, x1 - 1, 3):
            for Z in (z0, z1):
                if f or abs(X - x) > 1: g.box(X, Y + 2, Z, X, Y + 3, Z, 'glass'); g.set(X, Y + 1, Z + (1 if Z == z1 else -1), None)
        for X in (x0 + 2, x1 - 2): g.set(X, Y + 1, z0 + 1, 'barrel')
        g.hanging_lamp(x, Y + 5, z, 1); g.box(x0 - 0, Y + 5, z1 + 1, x1, Y + 5, z1 + 1, 'smooth_stone_slab') if f + 1 < floors else None
    if floors > 1: g.ladder(x0 + 1, y + 1, z1 - 1, floors * 5 - 1, 'east')
    g.box(x0 + 1, top, z1 - 1, x0 + 1, top, z1 - 1, 'air')
    # a worker, a sun, a wheel, painted large on the end wall
    g.where(x1, y + 1, z0, x1, top - 1, z1, lambda X, Y, Z: np.hypot(Y - (y + floors * 3.2), Z - z) < min(floors * 1.7, d * .42), 'yellow_concrete')
    g.where(x1, y + 1, z0, x1, top - 1, z1, lambda X, Y, Z: abs(Z - z) + (Y - y) * .55 < 3.2, 'red_concrete'); g.where(x1, y + 1, z0, x1, top - 1, z1, lambda X, Y, Z: (abs(Y - (y + floors * 2.2)) < .8) & (abs(Z - z) < d * .4), 'black_concrete')
    f = {'south': (x, z1), 'north': (x, z0), 'east': (x1, z), 'west': (x0, z)}[door]; g.door(f[0], y + 1, f[1], 'oak', door)
    g.walls(x0, top + 1, z0, x1, top + 1, z1, 'cast_stone_wall')
    if chest: g.mark('chest:' + chest, x1 - 1, y + 1, z1 - 1)


# --- the hero ---------------------------------------------------------------------------------------------------------
C, G, A, Z, CY = 115, 10, 11, 98, 97  # middle of the yard, ground, first layer above it, middle of the machine, height of the ring's middle
STEEL = mix(('black_plate', 5), ('line_pipe', 1), ('wall_plate', 1))


def engine(g):
    """The round hall everything else stands on. Nine lines leave it over your head."""
    for r, m in ((60, 'chalk_bed'), (47, 'cast_stone')): g.ring(C, G, Z, r, m, t=1)
    turn = lambda X, Q: np.degrees(np.arctan2(X - C, Z - Q))
    g.where(0, G, 0, 230, G, 230, lambda X, Y, Q: (np.hypot(X - C, Q - Z) > 33) & (np.hypot(X - C, Q - Z) < 90) & (np.abs((turn(X, Q) - 220 + 360) % 35) < 70 / np.maximum(np.hypot(X - C, Q - Z), 1)) & ((turn(X, Q) - 215) % 360 < 290), 'sample_stone')
    g.cyl(C, G - 1, Z, 34, 2, 'cast_stone'); g.tube(C, A, Z, 32, 36, HULL, t=3)
    g.where(C - 36, A, Z - 36, C + 36, A + 35, Z + 36, lambda X, Y, Q: (np.hypot(X - C, Q - Z) > 31) & (np.hypot(X - C, Q - Z) < 35.4) & (np.degrees(np.arctan2(X - C, Q - Z)) % 20 < 3.2), 'black_plate')
    for y, m, r in ((A, 'black_plate', 35), (A + 1, 'black_plate', 34), (A + 15, 'black_plate', 34), (A + 16, 'orange_concrete', 34), (A + 17, 'black_plate', 34), (A + 34, 'black_plate', 35), (A + 35, 'black_plate', 36), (A + 36, 'cast_stone', 35), (A + 37, 'cast_stone_wall', 35)): g.ring(C, y, Z, r, m, t=2 if y < A + 37 else 1)
    for k in range(18):
        a = 10 + 20 * k
        for da in (-2, 0, 2):
            for q, m in ((32, 'orange_stained_glass'), (31, 'air'), (30, 'air')): x, z = polar(C, Z, q, a + da); g.box(x, A + 22, z, x, A + 30, z, m)
    g.dome(C, A + 36, Z, 32, HULL, t=2, h=11)
    for k in range(18):
        for t in range(0, 90, 3): x, z = polar(C, Z, 32.4 * cos(radians(t)), 20 * k); g.set(x, A + 36 + 11.6 * sin(radians(t)), z, 'black_plate')
    # nine lines: out of the wall, over your head, into the ground
    for k, a in enumerate(PIPES):
        pts = []
        for i in range(19):
            t = i / 18; r = (1 - t) ** 2 * 30 + 2 * t * (1 - t) * 78 + t * t * 82; h = (1 - t) ** 2 * 20 + 2 * t * (1 - t) * 78 - t * t * 4; x, z = polar(C, Z, r, a); pts.append((x, A + h, z))
        band = f'flag_{k + 1}' if k < 6 else ('flag_7' if k == 6 else 'black_plate' if k == 7 else 'line_lamp')
        for p, q in zip(pts, pts[1:]): g.line(p, q, 'line_pipe', r=4)
        for i in (2, 5, 8, 11, 14): g.line(pts[i], [u + (v - u) * .3 for u, v in zip(pts[i], pts[i + 1])], 'black_plate' if i not in (8, 11) else band, r=5)
        x, z = polar(C, Z, 82, a); g.cyl(x, G, z, 8, 2, 'black_plate'); g.ring(x, A + 1, z, 8, 'orange_concrete')
        for b in range(6): px, pz = polar(x, z, 7.4, 60 * b); g.set(px, A + 2, pz, 'black_plate')
        for i in (5, 13):  # the pillars that carry it
            px, py, pz = pts[i]; g.box(px - 1, A, pz - 1, px + 1, py - 4, pz + 1, 'cast_stone'); g.cyl(round(px), A, round(pz), 3, 2, 'cast_stone'); g.box(px - 2, py - 6, pz - 2, px + 2, py - 5, pz + 2, 'black_plate')
        if k < 6:  # what six expeditions left leaning on their line
            sx, sz = polar(C, Z, 68, a + 9); g.box(sx, A, sz, sx, A + 24, sz, 'spruce_fence')
            for h in (8, 16, 24): g.box(sx - 2, A + h, sz - 2, sx + 2, A + h, sz + 2, 'spruce_slab' if h < 24 else band)
            g.set(sx + 2, A, sz + 1, 'barrel'); g.set(sx + 1, A, sz + 2, 'handwheel')
    # inside: a round hall, nine mouths, a floor worn by nobody
    g.cyl(C, A, Z, 29, 13, 'air'); g.cyl(C, G, Z, 29, 1, 'cast_stone')
    for r, m in ((28, 'black_plate'), (24, 'orange_concrete'), (16, 'black_plate'), (7, 'black_plate')): g.ring(C, G, Z, r, m)
    for k in range(9): x, z = polar(C, Z, 8, PIPES[k]); x2, z2 = polar(C, Z, 27, PIPES[k]); g.line((x, G, z), (x2, G, z2), 'line_lamp' if k == 8 else 'sample_stone')
    for k, a in enumerate(PIPES):
        test = lambda R: lambda X, Y, Q: (np.hypot(((turn(X, Q) - a + 180) % 360 - 180) * .5, Y - (A + 4)) < R) & (np.hypot(X - C, Q - Z) > 27.5) & (np.hypot(X - C, Q - Z) < 30.6)
        g.where(C - 32, A, Z - 32, C + 32, A + 9, Z + 32, test(4.4), 'line_pipe'); g.where(C - 32, A, Z - 32, C + 32, A + 9, Z + 32, test(3), 'black_concrete')
        x, z = polar(C, Z, 25, a + 8); g.box(x, A, z, x, A, z, 'cast_stone'); g.set(x, A + 1, z, 'handwheel'); x, z = polar(C, Z, 24, a); g.mark(f'point:mouth_{k + 1}', int(x), A, int(z))
        x, z = polar(C, Z, 28, a + 17.5); (g.box(x, A, z, x, A + 12, z, 'black_plate'), g.set(x, A + 3, z, HAND), g.set(x, A + 8, z, 'line_lamp')) if k != 1 else None
    wide = lambda X, Q: np.hypot(X - C, Q - Z)
    g.where(C - 30, A + 13, Z - 30, C + 30, A + 13, Z + 30, lambda X, Y, Q: (wide(X, Q) < 29.4) & (wide(X, Q) > 24.6), 'black_plate')
    for a in range(0, 360, 3): x, z = polar(C, Z, 25, a); g.set(x, A + 14, z, 'iron_bars')
    g.cyl(C, A + 14, Z, 24, 21, 'air'); g.where(C - 30, A + 14, Z - 30, C + 30, A + 18, Z + 30, lambda X, Y, Q: (wide(X, Q) < 29) & (wide(X, Q) > 25.6), 'air')
    g.spiral(C + 23, A, Z + 9, 2, 13, 'cast_stone', 'line_pipe'); g.mark('chest:chest', C - 27, A + 14, Z)
    for k in range(9): x, z = polar(C, Z, 15, 40 * k); [g.soft(x, y, z, 'chain') for y in range(A + 27, A + 47)]; g.set(x, A + 26, z, 'line_lamp')
    for k in range(18): x, z = polar(C, Z, 29.8, 20 * k + 10); g.set(x, A + 17, z, HAND)
    for k in range(9):  # flush, nothing to trip over in the fight
        for r, a in ((12, 40 * k + 10), (20, 40 * k + 30)): x, z = polar(C, Z, r, a); g.set(x, G, z, HAND)
    for k in range(6): x, z = polar(C, Z, 27, 60 * k + 30); g.shelf(round(x), A + 14, round(z), 3, 3, face(C - x, Z - z), 'bookshelf', 'spruce_planks')
    g.mark('boss:regulator', C, A, Z); g.mark('rematch:regulator', C - 8, A, Z + 23)
    # the shift room, exactly as it was left
    X, Q = C - 75, Z - 66
    g.hollow(X + 25, G, Q + 60, X + 46, A + 6, Q + 72, 'cast_stone', floor='spruce_planks', roof='black_plate'); g.arch(X + 47, A, Q + 66, 3, 4, 'black_plate', 'east', 8)
    g.box(X + 30, A, Q + 65, X + 35, A, Q + 67, 'spruce_slab[type=top]'); [g.set(X + x, A, Q + z, f'spruce_stairs[facing={f}]') for x in range(30, 36) for z, f in ((64, 'south'), (68, 'north'))]
    for x in range(30, 36, 2): g.set(X + x, A + 1, Q + 65, 'worn_cup')
    g.set(X + 33, A + 1, Q + 67, 'candle[lit=true]'); g.mark('item:last_shift_log', X + 34, A + 1, Q + 66); g.mark('point:shift_table', X + 36, A, Q + 66)
    for k in range(9): g.set(X + 27 + 2 * k, A + 3, Q + 61, 'tripwire_hook[facing=south]'); (g.set(X + 27 + 2 * k, A + 2, Q + 61, 'white_wall_banner[facing=south]') if k == 8 else None)
    g.shelf(X + 28, A, Q + 71, 3, 3, 'north'); g.set(X + 26, A + 3, Q + 66, 'bell[attachment=single_wall,facing=west]'); g.hanging_lamp(X + 32, A + 6, Q + 66, 1); g.hanging_lamp(X + 40, A + 6, Q + 66, 1); [g.hanging_lamp(X + x, A + 6, Q + z, 1) for x in (28, 40) for z in (63, 69)]; g.mark('chest:trial', X + 27, A, Q + 70)
    # the terrace, seven sockets, the great door
    g.box(X + 55, A, Q + 99, X + 95, A + 1, Q + 107, 'cast_stone')
    for x in (54, 96): g.box(X + x, A, Q + 99, X + x, A + 2, Q + 107, 'black_plate'); g.box(X + x, A + 3, Q + 107, X + x, A + 8, Q + 107, 'black_plate'); g.set(X + x, A + 9, Q + 107, 'line_lamp')
    g.box(X + 55, A + 2, Q + 95, X + 95, A + 12, Q + 107, 'air')
    for y in (0, 1): g.box(X + 66, A + y, Q + 109 - y, X + 84, A + y, Q + 109 - y, 'cast_stone_stairs[facing=north]')
    g.arch(C, A + 2, Q + 98, 11, 14, 'black_plate', 'south', 6, 'round'); g.box(X + 69, A, Q + 91, X + 81, A + 1, Q + 99, 'cast_stone')
    for z in (95, 96): g.arch(C, A + 2, Q + z, 11, 14, None, 'south', 1, 'round', 'seal_plate')
    g.stairs(C, A, Q + 89, 2, 'cast_stone', 'south', 9)
    for i, x in enumerate((59, 63, 67, 75, 83, 87, 91)): g.box(X + x, A + 2, Q + 102, X + x, A + 2, Q + 102, 'cast_stone'); g.set(X + x, A + 3, Q + 102, 'wheel_socket'); g.box(X + x, A + 1, Q + 103, X + x, A + 1, Q + 105, f'flag_{i + 1 if i < 3 else 7 if i == 3 else i}')
    g.mark('point:coupling_door', C, A + 2, Q + 105); g.set(C + 6, A + 2, Q + 105, 'march_bell'); g.mark('point:march_bell', C + 5, A + 2, Q + 105); g.mark('sign:RING FOR ALL SIX. Ring twice for tea', C + 7, A + 2, Q + 105)
    for n, d in enumerate((-46, -35, -24, 24, 35, 46), 1):  # six banners, hung by six peoples, each a little higher than the one before
        g.where(C - 38, A + 12 - n, Z, C + 38, A + 31, Z + 38, lambda X, Y, Q: (np.abs((np.degrees(np.arctan2(X - C, Q - Z)) - d)) * .61 < 2.6) & (wide(X, Q) > 34.6) & (wide(X, Q) < 35.9), f'flag_{n}')


def colossus(g):
    """The ring that held the worlds together, the arm that still holds it and the arm that let go."""
    rr = lambda X, Y: np.hypot(X - C, Y - CY); th = lambda X, Y: np.degrees(np.arctan2(X - C, Y - CY)); box = (C - 46, CY - 46, Z - 8, C + 46, CY + 46, Z + 8)
    for s in (-1, 1):  # the cradle on the roof of the hall
        g.where(C - 34, A + 34, Z - 9, C + 34, A + 66, Z + 9, lambda X, Y, Q: ((X - C) * s > 9) & (rr(X, Y) > 41) & (Y < A + 40 + ((X - C) * s - 9) * .95) & ((X - C) * s < 33) & (np.hypot(X - C, Q - Z) < 33), STEEL)
        g.where(C - 34, A + 34, Z - 10, C + 34, A + 66, Z + 10, lambda X, Y, Q: ((X - C) * s > 9) & (rr(X, Y) > 41) & (np.abs(Y - A - 40 - ((X - C) * s - 9) * .95) < 1) & ((X - C) * s < 33) & (np.hypot(X - C, Q - Z) < 34), 'orange_concrete')
    g.where(*box, lambda X, Y, Q: (rr(X, Y) >= 33) & (rr(X, Y) <= 42.4) & (np.abs(Q - Z) <= 5), HULL)
    g.where(*box, lambda X, Y, Q: (rr(X, Y) >= 35) & (rr(X, Y) <= 40.4) & (np.abs(Q - Z) == 6), 'line_pipe'); g.where(*box, lambda X, Y, Q: (np.abs(rr(X, Y) - 37.6) < .8) & (np.abs(Q - Z) == 6), 'orange_concrete')
    g.where(*box, lambda X, Y, Q: (rr(X, Y) >= 32) & (rr(X, Y) <= 44) & (np.abs(Q - Z) <= 7) & (th(X, Y) % 20 < 3) & ((rr(X, Y) < 42.6) | (np.abs(Q - Z) > 3)), 'black_plate')
    for k in range(72):
        for q in (-3, 3): a = radians(5 * k); g.set(round(C + 33.4 * sin(a)), round(CY + 33.4 * cos(a)), Z + q, 'line_lamp')
    for k in range(9):  # one lens for each line
        a = radians(40 * k + 20); m = f'flag_{k + 1}' if k < 7 else 'black_concrete' if k == 7 else 'line_lamp'
        for q in (-7, 7): g.sphere(C + 37.6 * sin(a), CY + 37.6 * cos(a), Z + q, 3.6, 'black_plate', squash=1); g.sphere(C + 37.6 * sin(a), CY + 37.6 * cos(a), Z + q + (1 if q > 0 else -1), 2.7, m)
    g.where(*box, lambda X, Y, Q: (rr(X, Y) < 32) & (rr(X, Y) > 25) & (Q == Z) & (np.abs(np.sin(np.arctan2(X - C, Y - CY) * 4.5 + rr(X, Y) * .33)) < .3), 'lecture_glass')
    g.cyl(C, CY - 34, Z, 3, 21, 'line_pipe'); g.ring(C, CY - 20, Z, 4, 'orange_concrete'); g.cyl(C, CY - 13, Z, 5, 1, 'black_plate'); g.mark('point:governor', C, CY - 8, Z)
    # the crown: the best view there is
    D = CY + 43; oval = lambda k: lambda X, Y, Q: ((X - C) / (17. + k)) ** 2 + ((Q - Z) / (10. + k)) ** 2 <= 1
    g.where(C - 20, D - 2, Z - 13, C + 20, D - 2, Z + 13, oval(-3), 'black_plate'); g.where(C - 20, D - 1, Z - 13, C + 20, D - 1, Z + 13, oval(0), STEEL); g.where(C - 20, D, Z - 13, C + 20, D, Z + 13, oval(1), 'cast_stone'); g.where(C - 20, D + 1, Z - 13, C + 20, D + 6, Z + 13, oval(1), 'air')
    g.where(C - 20, D + 1, Z - 13, C + 20, D + 1, Z + 13, lambda X, Y, Q: oval(1)(X, Y, Q) & ~oval(0)(X, Y, Q), 'cast_stone_wall')
    for x in (-14, -7, 7): g.set(C + x, D + 1, Z + 8, HAND); g.set(C + x, D + 1, Z - 8, HAND)
    # stairs over the shoulder of the ring, from the hand to the crown
    last = None
    for x in range(C + 33, C + 11, -1):
        y = min(D, int(round(CY + sqrt(max(0, 42.4 ** 2 - (x - C) ** 2)))) + 1); up = last is not None and y > last
        for q in range(-2, 3): g.box(x, y - 3, Z + q, x, y - 1, Z + q, 'black_plate'); g.box(x, y + 1, Z + q, x, y + 4, Z + q, 'air'); g.set(x, y, Z + q, 'cast_stone_stairs[facing=west]' if up else 'cast_stone')
        for q in (-3, 3): g.box(x, y - 2, Z + q, x, y, Z + q, 'black_plate'); g.set(x, y + 1, Z + q, 'iron_bars'); (g.set(x, y + 2, Z + q, HAND) if x % 5 == 0 else None)
        last = y
    for q in range(-2, 3): g.set(C + 17, D + 1, Z + q, 'air'); g.set(C + 18, D + 1, Z + q, 'air')
    # the wheelhouse
    g.cyl(C - 3, D, Z, 6, 1, 'spruce_planks'); g.tube(C - 3, D + 1, Z, 6, 6, 'black_plate', t=1); g.where(C - 10, D + 3, Z - 7, C + 4, D + 4, Z + 7, lambda X, Y, Q: (np.hypot(X - C + 3, Q - Z) > 5) & (np.hypot(X - C + 3, Q - Z) < 6.4), 'lecture_glass')
    for a in range(0, 360, 45): x, z = polar(C - 3, Z, 6, a + 22); g.box(x, D + 1, z, x, D + 6, z, 'cast_stone')
    g.ring(C - 3, D + 7, Z, 7, 'orange_concrete', t=2); g.dome(C - 3, D + 7, Z, 6, 'blue_copper', h=5); g.arch(C + 3, D + 1, Z, 3, 3, None, 'east', 2, 'flat'); g.cyl(C - 3, D + 12, Z, 1, 12, 'line_pipe'); g.sphere(C - 3, D + 25, Z, 2.4, 'orange_concrete'); g.set(C - 3, D + 28, Z, 'line_lamp')
    for i in range(7): g.set(C - 6 + i, D + 1, Z - 4, 'lever[face=floor,facing=south]') if abs(i - 3) < 3 else None
    g.set(C - 7, D + 1, Z + 2, 'spruce_stairs[facing=west]'); g.set(C - 5, D + 1, Z + 3, 'barrel[facing=up]'); g.set(C - 5, D + 2, Z + 3, 'worn_cup'); g.hanging_lamp(C - 3, D + 10, Z, 2); g.mark('chest:crown', C - 7, D + 1, Z - 1); g.mark('sign:Seven levers. Six are painted on', C - 1, D + 1, Z + 3)
    g.mark('point:crown', C + 9, D + 1, Z); g.set(C + 6, D + 1, Z - 6, 'basket'); g.mark('point:crown_basket', C + 6, D + 1, Z - 6); g.box(C + 11, D + 1, Z + 5, C + 11, D + 2, Z + 5, 'lightning_rod'); g.line((C + 9, D + 3, Z + 4), (C + 13, D + 4, Z + 7), 'cut_copper'); [g.set(C + x, D + 1, Z - 5, 'spruce_stairs[facing=south]') for x in (-12, -11, 10, 11)]
    for s in (-1, 1): limb(g, s)
    for x0, y0, x1, y1 in ((C + 14, D, C + 54, CY + 22), (C - 14, D, C - 56, CY + 22), (C - 12, D, C - 66, CY + 42)):
        for q in (-6, 6):
            for i in range(61): t = i / 60; g.soft(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t - 9 * 4 * t * (1 - t) * .6, Z + q, 'chain')


ROOMS = ['Gauges', 'Bunks', 'Spare parts', 'Levers that did nothing', 'Tea']
def limb(g, s):
    """An arm: pier, shoulder, upper arm, elbow. Right: you climb it. Left: something else has moved in."""
    X = C + s * 62; W = lambda r, y0, y1: (X - r, y0, Z - r, X + r, y1, Z + r); far = lambda P, Q: np.hypot(P - X, Q - Z); ang = lambda P, Q: np.degrees(np.arctan2(P - X, Q - Z))
    g.cyl(X, G - 1, Z, 16, 2, 'cast_stone'); g.cone(X, A, Z, 15, 10, STEEL, r2=11); g.cyl(X, A + 10, Z, 11, 43, HULL)
    g.where(*W(14, A, A + 52), lambda P, Y, Q: (ang(P, Q) % 45 < 11) & (far(P, Q) < 12.4 + np.maximum(0, 10 - (Y - A)) * .3) & (far(P, Q) > 9), 'black_plate')
    for y in range(A + 12, A + 52, 13): g.ring(X, y, Z, 13, 'black_plate', t=2); g.ring(X, y + 1, Z, 12, 'orange_concrete', t=1)
    g.sphere(X, A + 58, Z, 14, STEEL, squash=.8); g.ring(X, A + 58, Z, 15, 'orange_concrete', t=2)
    for q in (-15, 15): g.ring(X, A + 58, Z + (q - 1 if q > 0 else q + 1), 8, 'black_plate', t=2, axis='z'); g.sphere(X, A + 58, Z + q - (2 if q > 0 else -2), 3.4, 'brass_boss')
    g.cyl(X, A + 66, Z, 8, 40, HULL); g.where(*W(10, A + 66, A + 104), lambda P, Y, Q: (ang(P, Q) % 60 < 15) & (far(P, Q) < 9.4) & (far(P, Q) > 7), 'black_plate')
    for y in range(A + 71, A + 104, 11): g.ring(X, y, Z, 10, 'orange_concrete' if y % 2 else 'black_plate', t=2)
    for q in (-1, 1): g.box(X - 1, A + 64, Z + q * 12, X + 1, A + 100, Z + q * 13, 'line_pipe'); g.box(X - 2, A + 78, Z + q * 11, X + 2, A + 88, Z + q * 14, 'brass_boss')  # the pistons
    g.sphere(X, A + 104, Z, 11, STEEL); g.ring(X, A + 104, Z, 12, 'orange_concrete', t=2, axis='z')
    # rooms, one above the other, round a winding stair
    for i, (y, r, h) in enumerate(((A, 9.6, 12), (A + 13, 9.6, 12), (A + 26, 9.6, 12), (A + 39, 9.6, 12), (A + 52, 9.6, 12), (A + 65, 6.4, 12), (A + 78, 6.4, 12), (A + 91, 6.4, 10))):
        g.cyl(X, y, Z, r, h, 'air'); g.cyl(X, y - 1, Z, r, 1, 'spruce_planks' if i % 2 else 'cast_stone')
        for a in range(22, 360, 45): x, z = polar(X, Z, r + .5, a); g.set(x, y + 2, z, HAND); g.set(x, y + h - 3, z, 'line_lamp')  # let into the wall, low enough to light the floor
        for a in ((0, 180) if i else (0,)):
            for q in range(3): x, z = polar(X, Z, r + 1 + q, a); g.box(x - 1, y + 4, z, x + 1, y + 7, z, 'orange_stained_glass' if q == 1 else 'air') if y > A + 9 else None
        if s > 0 and i < 8:
            if i == 0: g.crates(X + 6, y, Z - 5, 5); g.shelf(X, y, Z - 9, 5, 3, 'south')
            elif i == 1: [g.bed(X - 7, y, Z + q, 'east', 'orange', side=False) for q in (-3, 0, 3)]; g.set(X + 7, y, Z, 'worn_cup')
            elif i == 2: [g.set(x, y, z, 'handwheel') for x, z in ((X + 6, Z + 3), (X + 7, Z), (X + 6, Z - 3))]; g.crates(X - 6, y, Z + 4, 6); g.mark('chest:trial', X - 7, y, Z - 3)
            elif i == 3: [g.set(X - 6 + 2 * q, y + 1, Z - 8, 'lever[face=wall,facing=south]') for q in range(7)]; [g.box(X - 6 + 2 * q, y, Z - 9, X - 6 + 2 * q, y + 2, Z - 9, 'cast_stone') for q in range(7)]; g.mark('sign:Tried them all. Nothing. Tried them again. Nothing, but later', X + 5, y, Z - 6)
            elif i == 4: g.table(X - 7, y, Z + 3, 2, 1, 'spruce'); g.set(X + 6, y, Z + 4, 'campfire'); g.set(X + 6, y + 1, Z + 4, 'cauldron'); g.mark('chest:chest', X + 7, y, Z - 4)
            else: g.barrels(X + 4, y, Z - 3, 3); g.set(X - 4, y, Z + 3, 'speaking_tube')
        elif s < 0:
            g.crates(X + 5, y, Z - 4, 4); g.box(X - 5, y, Z + 3, X - 5, y + 2, Z + 3, 'cobweb') if i % 2 else None
            if i in (1, 3): g.mark('mob:rivetjack', X - 5, y, Z)
            if i == 2: g.mark('mob:revision_1', X + 5, y, Z + 2); g.mark('chest:trial', X - 7, y, Z - 3)
            if i == 5: g.mark('mob:linewalker', X - 4, y, Z)
    if s > 0:
        g.spiral(X, A, Z, 3, 101, 'cast_stone', 'line_pipe'); g.arch(X, A, Z + 15, 5, 6, 'orange_concrete', 'south', 8, 'round'); g.set(X + 4, A, Z + 6, 'basket'); g.mark('point:arm_basket', X + 4, A, Z + 6); g.mark('sign:BASKET. One at a time. The Sixth are not responsible', X + 5, A, Z + 7); g.mark('point:arm_foot', X, A, Z + 17)
        for y in (A + 52,): g.arch(X, y, Z + 13, 3, 4, 'black_plate', 'south', 5); g.balcony(X, y - 1, Z + 14, 9, 4, 'south', 'black_plate', 'iron_bars')
        # the elbow room and the forearm you walk through
        p, q = (X - 4, A + 102, Z), (C + 34, CY + 28, Z); g.line((p[0], p[1] + 2, Z), (q[0] + 1, q[1] + 1, Z), STEEL, r=6)
        for i in (.25, .5, .75): u = [a + (b - a) * i for a, b in zip(p, q)]; g.line((u[0], u[1] + 2, Z), (u[0] - 1, u[1] + 2.4, Z), 'orange_concrete', r=7)
        g.line((p[0], p[1] + 2, Z), (q[0] - 4, q[1] + 4, Z), 'air', r=3.6); g.bridge((p[0], p[1] - 1, Z), (q[0], q[1], Z), 'spruce_planks', 5, None); [g.set(p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t + 4, Z + 3 * d, HAND) for t in (.2, .5, .8) for d in (-1, 1)]
        g.sphere(X, A + 105, Z, 7.4, 'air'); g.cyl(X, A + 101, Z, 7, 1, 'spruce_planks'); g.spiral(X, A, Z, 3, 101, 'cast_stone', 'line_pipe'); g.parapet(X, A, Z, 3, 101, [A - 1 + 13 * i for i in range(8)] + [A + 101]); [g.set(X, y, Z, HAND) for y in range(A + 3, A + 100, 6)]; g.set(X, A + 102, Z, HAND)
        for z in (-1, 1):  # the hand
            for a, b in (((C + 40, CY + 36), (C + 30, CY + 44)), ((C + 30, CY + 44), (C + 20, CY + 38)), ((C + 20, CY + 38), (C + 19, CY + 28))): g.line((*a, Z + 9 * z), (*b, Z + 9 * z), STEEL, r=3); g.sphere(*a, Z + 9 * z, 4, 'orange_concrete')
            for a, b in (((C + 42, CY + 26), (C + 38, CY + 10)), ((C + 38, CY + 10), (C + 28, CY + 6))): g.line((*a, Z + 9 * z), (*b, Z + 9 * z), STEEL, r=3); g.sphere(*a, Z + 9 * z, 4, 'black_plate')
        for k in range(6): x, y = C + 33 - k, CY + 29 + k; g.box(x, y - 2, Z - 2, x, y - 1, Z + 2, 'black_plate'); g.box(x, y + 1, Z - 2, x, y + 4, Z + 2, 'air'); g.box(x, y, Z - 2, x, y, Z + 2, 'cast_stone_stairs[facing=west]')
        g.mark('chest:chest', X + 5, A + 102, Z + 3)
    else:
        # nobody has swept in here since it let go
        g.arch(X, A, Z - 15, 3, 4, None, 'north', 8, 'flat'); g.box(X - 2, A, Z - 18, X + 2, A + 4, Z - 17, 'cobweb'); g.mark('point:left_arm', X, A, Z - 18); g.mark('sign:LEFT ARM. Let go. We do not talk about it', X + 3, A, Z - 18)
        g.sphere(X, A + 106, Z, 8, 'air'); g.cyl(X, A + 101, Z, 7, 1, 'spruce_planks'); g.spiral(X, A, Z, 5, 101, 'cast_stone', 'line_pipe'); [g.set(X, y, Z, HAND) for y in range(A + 3, A + 100, 6)]
        for i in range(6, 200):  # some steps have gone, and some only look as if they were there. Close to the pole it holds
            if i % 23 < 4: g.where(X - 5, A + i // 2, Z - 5, X + 5, A + i // 2, Z + 5, lambda P, Y, Q, a=i * pi / 9: (far(P, Q) > 2.4) & (far(P, Q) < 5.4) & (np.abs((np.arctan2(Q - Z, P - X) - a + pi) % (2 * pi) - pi) < pi / 10), 'second_step' if i % 23 < 2 else 'air')
        p, q = (X - 2, A + 108, Z), (X - 10, A + 140, Z); g.line(p, q, STEEL, r=6); g.line(p, q, 'air', r=3); g.box(X - 14, A + 141, Z - 6, X - 6, A + 142, Z + 6, 'black_plate')
        for i in (.3, .6): u = [a + (b - a) * i for a, b in zip(p, q)]; g.line(u, (u[0], u[1] + 1, Z), 'orange_concrete', r=7); g.line(u, (u[0], u[1] + 1, Z), 'air', r=3)
        P = (X - 10, A + 142, Z); g.cyl(P[0], P[1], Z, 8, 2, STEEL); g.cyl(P[0], P[1] + 2, Z, 7, 4, 'air'); g.ring(P[0], P[1] + 2, Z, 8, 'orange_concrete')
        for a in (0, 72, 144, 216, 288):
            (x0, z0), (x1, z1), (x2, z2) = (polar(P[0], Z, r, a + 20) for r in (8, 15, 12)); g.line((x0, P[1] + 1, z0), (x1, P[1] + 9, z1), STEEL, r=2.4); g.line((x1, P[1] + 9, z1), (x2, P[1] + 20, z2), STEEL, r=1.8); g.sphere(x1, P[1] + 9, z1, 3, 'orange_concrete'); g.set(x2, P[1] + 22, z2, 'line_lamp')
        g.box(X + 1, A + 102, Z - 1, X + 2, A + 144, Z + 1, 'air'); g.cyl(X, A + 141, Z, 3, 1, 'spruce_planks'); g.box(X, A + 102, Z, X, A + 142, Z, 'line_pipe'); g.box(X + 1, A + 102, Z, X + 1, A + 142, Z, 'ladder[facing=east]')
        g.bridge((X + 2, A + 141, Z), (P[0] + 6, P[1] + 1, Z), 'spruce_planks', 3, None); g.box(X + 1, A + 140, Z, X + 1, A + 142, Z, 'ladder[facing=east]'); g.box(X - 3, A + 143, Z - 1, X + 2, A + 145, Z + 1, 'air'); g.box(X - 8, A + 144, Z - 1, X - 4, A + 146, Z + 1, 'air'); g.mark('chest:left_hand', P[0] - 3, P[1] + 2, Z); g.mark('sign:It is a good place to sit down', P[0] - 3, P[1] + 2, Z + 3); g.set(P[0] - 3, P[1] + 2, Z - 3, 'birch_stairs[facing=west]'); g.mark('point:left_hand', P[0], P[1] + 2, Z)


def plaza(g):
    """One round table, six chairs, and a market that nobody admits to liking."""
    T = 160
    for r, m in ((26, 'cast_stone'), (20, 'fort_brick')): g.cyl(C, G, T, r, 1, mix((m, 5), ('test_sheet', 2)) if r == 26 else 'test_sheet'); g.ring(C, G, T, r, m)
    g.where(C - 20, G, T - 20, C + 20, G, T + 20, lambda X, Y, Q: (np.hypot(X - C, Q - T) < 19.4) & (np.hypot(X - C, Q - T) > 11), lambda x, y, z: f'flag_{min(6, max(1, int(((degrees(atan2(x - C, T - z)) + 125) % 360) // 50) + 1))}' if (x + z) % 5 and ((degrees(atan2(x - C, T - z)) + 125) % 360) < 300 else 'cast_stone')
    g.cyl(C, G, T, 10, 1, 'fort_brick'); g.ring(C, G, T, 10, 'cast_stone', t=1); g.cyl(C, A, T, 2, 1, 'spruce_slab[type=top]'); g.cyl(C, A, T, 1, 1, 'spruce_planks')
    for n in range(1, 7):
        a = -150 + 50 * n; x, z = polar(C, T, 5, a); g.set(round(x), A, round(z), f'seat_{n}'); g.mark(f'point:seat_{n}', round(polar(C, T, 7, a)[0]), A, round(polar(C, T, 7, a)[1])); cx, cz = polar(C, T, 2, a); g.set(round(cx), A + 1, round(cz), 'worn_cup')
        x, z = polar(C, T, 19, a); g.cyl(round(x), A, round(z), 1, 2, 'cast_stone'); flag(g, round(x), A, round(z), f'flag_{n}', h=22, w=8, t=5, d=1 if x > C else -1)
    g.set(C, A + 1, T, HAND); g.set(C, A, T + 5, 'birch_stairs[facing=south]'); g.set(C + 3, A, T + 12, 'empty_pole'); g.mark('point:pole', C + 3, A, T + 13); g.mark('point:table', C + 1, A, T + 7); g.mark('npc:tib', C - 4, A, T + 8)
    # six stalls, and behind each the people who are not at all interested in the other five
    for n, (s, z) in enumerate(((-1, 176), (-1, 162), (-1, 148), (1, 148), (1, 162), (1, 176)), 1):
        x = C + s * 34; f = 'east' if s < 0 else 'west'
        g.market_stall(x, A, z, f, [('white', 'light_gray'), ('light_blue', 'white'), ('red', 'white'), ('black', 'gray'), ('gray', 'red'), ('orange', 'white')][n - 1]); g.set(x, A + 5, z, f'flag_{n}'); g.crates(x - s, A, z + 4, 4)
        home(g, n, C + s * 48, G, z, 9, 8, f); g.mark(f'mob:folk_{n}:2', x - s * 5, A, z + (-2 if n == 1 else 2))
        g.garden(x - 2, G, z + 6, x + 2, z + 8, ('poppy', 'cornflower', 'oxeye_daisy', 'dandelion'), 'grass_block', density=.8); g.tree(x, A, z + 7, ('oak', 'cherry', 'poplar', 'dead', 'birch', 'spruce')[n - 1], 6)
    g.set(C - 18, A, 184, 'campfire'); g.set(C - 19, A, 184, 'cauldron'); g.set(C - 17, A, 185, 'barrel'); g.crates(C - 21, A, 183, 4)
    for i in range(6): g.set(C - 11 + 2 * i, A, 185, 'note_bell')
    g.mark('point:note_bells', C - 6, A, 184)
    g.box(C + 16, A, 185, C + 20, A + 3, 185, 'dark_oak_planks'); g.box(C + 17, A + 1, 184, C + 19, A + 2, 184, 'bet_slate'); g.set(C + 16, A + 4, 185, 'lantern'); g.set(C + 21, A, 184, 'speaking_tube')
    # the practice yard, with a puppet of somebody you know
    g.floor(C + 58, G, 158, C + 76, 178, GRAVEL, border='fort_brick'); g.walls(C + 57, A, 157, C + 77, A, 179, 'sandbags_slab'); g.box(C + 57, A, 166, C + 57, A, 170, 'air')
    for x, z in ((62, 163), (62, 173), (66, 176)): g.set(C + x, A, z, 'practice_post')
    g.box(C + 70, A, 167, C + 72, A, 169, 'cast_stone'); g.mark('point:puppet_1', C + 71, A + 1, 168); g.mark('mob:soldier_3:2', C + 68, A, 170); g.mark('point:practice', C + 64, A, 168); g.mark('sign:Hit it the way you always do.', C + 60, A, 165); g.mark('sign:THE SEVENTH. Left foot first. Always.', C + 68, A, 171); g.mark('npc:nibbs', C + 67, A, 164)
    for x, z in ((C - 24, 139), (C + 24, 139), (C - 26, 188), (C + 26, 188), (C - 60, 150), (C + 58, 150), (C - 62, 178), (12, 106), (218, 106), (C - 45, 28), (C + 45, 28), (C, 12),
                 (C - 13, T - 4), (C + 13, T - 4), (C - 9, T + 10), (C + 9, T + 10), (C, T - 13), (C + 59, 159), (C + 75, 159), (C + 59, 177), (C + 75, 177), (C + 66, 169), (C + 19, 167), (C - 19, 157), (C - 46, 190), (C - 52, 182), (C + 1, 197), (C + 42, 50), (C - 65, 80), (C - 64, 126), (C + 66, 113)): lamp(g, x, A, z, 3 if z in (T - 4, T + 10, T - 13, 159, 177, 169) else 5)


def gatehouse(g):
    """You arrive on top of the Door that nobody can open from in here, with all of the Yard at your feet."""
    F, T = 200, A + 29; ROCK = mix(('yard_rock', 5), ('field_stone', 2), ('andesite', 1))
    for x, z, r, h in ((C - 58, 215, 15, 24), (C + 58, 215, 15, 22), (C - 34, 222, 9, 26), (C + 34, 222, 9, 27), (C, 222, 10, 23)):  # it leans against a hill
        for k in range(h): g.cyl(x, A + k, z, r * (1 - k / h * .55) + sin(k * 1.3), 1, ROCK if k < h - 2 else 'grass_block')
    g.box(C - 40, G, F, C + 40, T, F + 16, HULL)
    for x in range(-40, 41, 8): g.box(C + x, A, F - 1, C + x + 1, T, F - 1, 'black_plate') if abs(x) > 9 else None
    for y, m in ((A, 'black_plate'), (A + 14, 'orange_concrete'), (T - 1, 'black_plate'), (T, 'cast_stone')): g.box(C - 41, y, F - 1, C + 41, y, F - 1, m); g.box(C - 41, y, F + 17, C + 41, y, F + 17, m)
    g.floor(C - 39, T, F, C + 39, F + 16, 'cast_stone', checker='test_sheet'); g.box(C - 39, T + 1, F - 1, C + 39, T + 8, F + 16, 'air')
    # the Door
    g.arch(C, A + 1, F, 15, 25, 'black_plate', 'south', 4, 'round'); g.arch(C, A + 1, F + 2, 15, 25, None, 'south', 1, 'round', 'white_door_board'); g.box(C, A + 1, F + 1, C, A + 24, F + 1, 'black_plate'); g.box(C - 7, A, F - 1, C + 7, A + 27, F + 1, 'air'); g.box(C - 8, A, F, C + 8, A, F + 1, 'black_plate')
    for y in (5, 11, 17, 22): g.box(C - 6, A + y, F + 1, C + 6, A + y, F + 1, 'black_plate')
    g.box(C - 2, A + 8, F, C + 2, A + 13, F + 1, 'orange_concrete'); g.box(C, A + 10, F, C, A + 11, F, 'black_concrete')
    for s in (-1, 1): g.box(C + s * 9, A, F - 2, C + s * 10, A + 27, F - 1, 'cast_stone'); [g.set(C + s * 9, A + y, F - 3, HAND) for y in (6, 14, 22)]
    g.mark('item:late_letter', C - 3, A + 1, F - 1); g.box(C - 3, A, F - 1, C - 3, A, F - 1, 'cast_stone'); g.mark('point:door', C + 2, A, F - 5)
    # two flights down, one for each of the two sides there always are
    for s, f in ((1, 'west'), (-1, 'east')):
        g.stairs(C + s * 50, A, F - 4, 29, 'cast_stone', f, 5, rail=None); g.box(C + s * 15, A, F - 6, C + s * 21, T, F - 2, 'cast_stone'); g.box(C + s * 14, T + 1, F - 6, C + s * 21, T + 4, F - 1, 'air')
        for k in range(30): x = C + s * (50 - k); g.set(x, min(T, A + k) + 1, F - 7, 'cast_stone_wall'); g.box(x, A, F - 7, x, min(T, A + k), F - 7, 'cast_stone')
        for x in range(14, 22): g.set(C + s * x, T + 1, F - 7, 'cast_stone_wall'); g.box(C + s * x, T - 1, F - 7, C + s * x, T, F - 7, 'cast_stone')
        g.box(C + s * 14, T + 1, F - 6, C + s * 14, T + 1, F - 2, 'cast_stone_wall'); g.box(C + s * 15, A + 3, F - 7, C + s * 16, A + 24, F - 7, f'flag_{2 + s}')
        g.arch(C + s * 30, A, F + 20, 5, 7, 'black_plate', 'south', 30, 'round'); [g.set(C + s * 30, A + 6, z, HAND) for z in range(F - 6, F + 20, 6)]; g.path([(C + s * 30, G, F + 24), (C + s * 30, G, F - 10), (C + s * 12, G, 180)], mix(('gravel', 3), ('field_stone', 2)), 4)
        g.tower(C + s * 46, G, F + 9, 8, 42, HULL, 'blue_copper', 'cone', floors=10, trim='black_plate', door='north'); g.arch(C + s * 39, T + 1, F + 9, 3, 4, 'orange_concrete', 'east' if s < 0 else 'west', 5); g.mark('chest:chest', C + s * 46 + 3, T + 1, F + 12)
        for x, z in ((C + s * 46 - 1, F + 7), (C + s * 46, F + 12)):  # a lamp under every ceiling of the tower
            for y in range(A + 5, A + 44):
                if g.free(x, y, z) and not g.free(x, y + 1, z) and all(g.free(x, y - k, z) for k in (1, 2, 3)): g.hanging_lamp(x, y, z, 2)
        for a in range(0, 360, 60): x, z = polar(C + s * 46, F + 9, 6, a); g.set(x, A + 41, z, HAND)
        # what the arrival looks through
        x = C + s * 14; g.box(x - 1, T + 1, F + 1, x + 1, T + 3, F + 3, 'cast_stone'); g.box(x, T + 4, F + 2, x, T + 17, F + 2, 'black_plate'); g.set(x, T + 18, F + 2, 'line_lamp'); g.box(x - s, T + 9, F + 2, x - 4 * s, T + 16, F + 2, 'flag_7'); g.box(x - s, T + 17, F + 2, x - 4 * s, T + 17, F + 2, 'black_plate')
        g.tree(C + s * 26, T + 1, F + 9, 'cherry', 6); g.floor(C + s * 24, T, F + 7, C + s * 28, F + 11, 'grass_block', border='fort_brick'); g.box(C + s * 24, T + 1, F + 13, C + s * 28, T + 1, F + 13, 'spruce_stairs[facing=south]')
    [g.set(C + x, T, z, 'line_lamp') for x, z in ((-34, F + 4), (-20, F + 7), (-7, F + 10), (7, F + 10), (20, F + 7), (34, F + 4), (0, F + 3), (-18, F - 4), (18, F - 4))]  # flush with the roof
    g.box(C - 13, T + 1, F, C + 13, T + 1, F, 'cast_stone_wall'); [g.set(C + x, T + 2, F, 'lantern') for x in (-12, -6, 6, 12)]
    for x in (*range(-39, -21), *range(22, 40)): g.set(C + x, T + 1, F - 1, 'cast_stone_wall')
    for x in range(-39, 40): g.set(C + x, T + 1, F + 16, 'cast_stone_wall')
    for s in (-1, 1): [g.soft(C + s * 40, T + 1, z, 'cast_stone_wall') for z in range(F - 1, F + 5)]  # up to the towers
    # the workshop's gateway, which is a scandal, and the stone that was here first
    for x in (-5, 4): g.box(C + x, T + 1, F + 13, C + x + 1, T + 9, F + 14, 'black_plate'); g.set(C + x, T + 10, F + 13, 'line_lamp')
    g.box(C - 5, T + 8, F + 13, C + 5, T + 9, F + 14, 'orange_concrete'); g.mark('gate:workshop', C, T + 1, F + 13); g.mark('spawn', C, T + 1, F + 6)
    g.box(C + 9, T + 1, F + 12, C + 11, T + 6, F + 14, 'chiseled_stone_bricks'); g.box(C + 10, T + 2, F + 11, C + 10, T + 4, F + 11, 'smooth_quartz'); g.set(C + 10, T + 7, F + 13, 'lantern'); g.mark('item:marked_tool', C + 10, T + 1, F + 9)
    # rooms inside: customs, and the place where everyone waited
    for s, name in ((-1, 'CUSTOMS. Anything to declare? Everyone says no'), (1, 'WAITING ROOM. Please')):
        g.hollow(C + s * 13, A + 8, F + 4, C + s * 27, A + 14, F + 13, 'cast_stone', floor='spruce_planks'); g.box(C + s * 25, A, F + 12, C + s * 25, A + 8, F + 12, 'cast_stone'); g.box(C + s * 26, A, F + 11, C + s * 27, A + 3, F + 13, 'air'); g.box(C + s * 26, A, F + 12, C + s * 26, A + 8, F + 12, 'ladder[facing=%s]' % ('east' if s > 0 else 'west')); g.arch(C + s * 28, A, F + 12, 3, 4, None, 'east' if s > 0 else 'west', 1, 'flat')
        g.box(C + s * 15, A + 9, F + 6, C + s * 24, A + 9, F + 6, 'spruce_stairs[facing=north]' if s > 0 else 'spruce_slab[type=top]'); g.shelf(C + s * 18, A + 9, F + 5, 5, 3, 'south'); [g.hanging_lamp(C + s * x, A + 14, F + 8, 1) for x in (16, 23)]; g.mark('sign:' + name, C + s * 20, A + 9, F + 8); g.mark('chest:chest', C + s * 14, A + 9, F + 12)


# Which country lies behind which part of the apron, and what it has trodden into the sheet.
SECTOR = {6: 0, 4: 60, 5: 120, 1: 180, 2: 240, 3: 300}
TRODDEN = {1: mix(('grass_block', 6), ('coarse_dirt', 2), ('field_stone', 1)), 2: mix(('moss_block', 6), ('calcite', 2), ('blue_copper', 1)), 3: mix(('parade_gravel', 7), ('coarse_dirt', 2), ('fort_brick', 1)),
           4: mix(('slag', 12), ('coarse_dirt', 2), ('clinker', 1)), 5: mix(('light_gray_concrete_powder', 4), ('gravel', 3), ('cast_stone', 2)), 6: mix(('orange_terracotta', 4), ('coarse_dirt', 3), ('podzol', 2))}


def ridge_tent(g, x, y, z, m, l=7):
    for k in range(4):
        for s in (-1, 1): g.box(x + s * (3 - k), y + k, z, x + s * (3 - k), y + k, z + l - 1, m)
        if k < 3: g.box(x - 2 + k, y + k, z, x + 2 - k, y + k, z, m)
    g.set(x, y + 2, z + 3, 'lantern[hanging=true]'); g.set(x - 1, y, z + 1, 'hay_block'); g.set(x + 1, y, z + 1, 'barrel[facing=up]')


def apron(g, C, G):
    """Six countries wear their colours into one white sheet: seams, roads, tracks, cables, camps, and trenches nobody has used yet."""
    A = G + 1; E = g.size[0] - 1; sheet = g.id('test_sheet'); air = g.id('air')
    rad = lambda X, Q: np.hypot(X - C, Q - C)
    off = lambda X, Q, a: (np.degrees(np.arctan2(X - C, C - Q)) - a + 180) % 360 - 180
    side = lambda X, Q, a: np.sin(np.radians(off(X, Q, a))) * rad(X, Q)
    bare = lambda X, Q: g.a[X.astype(int), G, Q.astype(int)] == sheet
    at = lambda r, a: tuple(int(round(v)) for v in polar(C, C, r, a))
    def tread(n, test, m, r0=40): g.where(0, G, 0, E, G, E, lambda X, Y, Q: bare(X, Q) & (np.abs(off(X, Q, SECTOR[n])) < 30) & (rad(X, Q) > r0) & (rad(X, Q) < 114.5) & test(X, Q), m)
    def lay(x, z, m, y=A):
        x, z = int(round(x)), int(round(z))
        if g.a[x, y, z] in (0, air) and g.a[x, G, z] not in (0, air): g.set(x, y, z, m)
    def prints(p, q, m='packed_mud'):
        n = int(hypot(q[0] - p[0], q[1] - p[1]) / 1.8); dx, dz = (q[0] - p[0]) / n, (q[1] - p[1]) / n
        for i in range(n):
            s = .55 if i % 2 else -.55; bend = 3 * sin(i / 5); x, z = int(round(p[0] + dx * i - dz * s + dz * bend * .5)), int(round(p[1] + dz * i + dx * s - dx * bend * .5))
            if g.a[x, G, z] == sheet: g.set(x, G, z, m)
    def cable(p, q):
        n = int(max(abs(q[0] - p[0]), abs(q[1] - p[1]))) * 2; h = hypot(q[0] - p[0], q[1] - p[1])
        for i in range(n + 1): u = i / n; w = 4 * sin(u * 9) * (1 - u); lay(p[0] + (q[0] - p[0]) * u - (q[1] - p[1]) / h * w, p[1] + (q[1] - p[1]) * u + (q[0] - p[0]) / h * w, 'black_carpet')
    def trench(a0, a1, r=106):
        arc = lambda lo, hi: lambda X, Y, Q: (rad(X, Q) >= r + lo) & (rad(X, Q) < r + hi) & (np.abs(off(X, Q, (a0 + a1) / 2)) <= (a1 - a0) / 2)
        g.where(0, G - 2, 0, E, G, E, arc(-2.5, 2.5), 'spruce_planks'); g.where(0, G - 1, 0, E, A + 2, E, arc(-1.5, 1.5), 'air'); g.where(0, A, 0, E, A, E, arc(1.5, 3.5), 'sandstone_slab')
        for a in (a0, a1): g.where(0, G - 1, 0, E, G - 1, E, lambda X, Y, Q: (np.abs(rad(X, Q) - r) < 1.5) & (np.abs(off(X, Q, a)) < 1), 'spruce_planks')
        for a in range(a0 + 3, a1, 6): g.where(0, G - 2, 0, E, G - 2, E, lambda X, Y, Q: (np.abs(rad(X, Q) - r) < .7) & (np.abs(off(X, Q, a)) < .4), HAND)
    # seams: every people has pegged its own colour along its own side
    for n, a in SECTOR.items():
        for s in (-1, 1): g.where(0, G, 0, E, G, E, lambda X, Y, Q: bare(X, Q) & (np.abs(off(X, Q, a + 30 * s)) < 8) & (-s * side(X, Q, a + 30 * s) >= 0) & (-s * side(X, Q, a + 30 * s) < 1.6) & (rad(X, Q) > 40) & (rad(X, Q) < 114), f'flag_{n}')
    # six kinds of road
    tread(1, lambda X, Q: np.abs(side(X, Q, 180)) < 2.7, STONES, 76)
    tread(2, lambda X, Q: np.abs(side(X, Q, 240) - 4 * np.sin(rad(X, Q) / 9)) < 1.7, mix(('calcite', 4), ('blue_copper', 1)))
    tread(3, lambda X, Q: np.abs(side(X, Q, 300)) < 2.6, 'parade_gravel'); tread(3, lambda X, Q: np.abs(side(X, Q, 300)) < 3.6, 'fort_brick')
    tread(5, lambda X, Q: np.abs(side(X, Q, 120)) < 1.6, 'light_gray_concrete'); tread(5, lambda X, Q: np.abs(side(X, Q, 120)) < 2.6, 'cast_stone')
    tread(6, lambda X, Q: np.abs(side(X, Q, 0) - 2 * np.sin(rad(X, Q) / 6)) < 1.4, mix(('podzol', 2), ('coarse_dirt', 1)))
    z0 = C - 26
    for x in range(C + 68, C + 109): g.box(x, G, z0 - 1, x, G, z0 + 1, 'spruce_planks' if x % 2 else 'gravel'); g.set(x, A, z0, 'rail[shape=east_west]')
    # the countries themselves, creeping in from outside
    for n in SECTOR: tread(n, lambda X, Q: .5 + .25 * np.sin(X * .21 + 2 * np.sin(Q * .13)) + .25 * np.sin(Q * .19 + 2.3 * np.sin(X * .11)) < (rad(X, Q) - 50) / 68, TRODDEN[n])
    for a in ((-24, 92, 6, 70), (22, 96, 60, 52), (-30, 88, -48, 58), (90, 34, 52, 40), (-88, 36, -44, 34), (-84, -30, -44, -22), (78, -42, 44, -34), (18, -94, 30, -50), (-20, -90, -34, -46), (-64, 70, -20, 78), (60, -66, 20, -62)): prints((C + a[0], C + a[1]), (C + a[2], C + a[3]))
    for a, q in ((220, (-24, 86)), (255, (-86, 40)), (290, (-82, -34)), (70, (78, -38)), (105, (74, 28)), (0, (-14, -90))): cable(polar(C, C - 9, 69, a), (C + q[0], C + q[1]))
    # the First: tents behind the hill, a fold, and five chairs that face the road
    fx, fz = C - 62, C + 72; ridge_tent(g, fx, A, fz, 'white_wool'); ridge_tent(g, fx - 11, A, fz - 4, 'white_wool'); g.box(fx + 5, A, fz + 2, fx + 6, A + 1, fz + 3, 'hay_block'); g.set(fx - 5, A, fz + 3, 'cauldron')
    for k in range(5): g.set(fx + 9, A, fz - 4 + 2 * k, 'birch_stairs[facing=west]')
    flag(g, fx + 7, A, fz + 6, 'flag_1'); g.mark('sign:The road goes on. So do we', fx + 7, A, fz - 5)
    # the Second: canopies, instruments, and a footprint under study
    for x, z in ((C - 88, C + 34), (C - 76, C + 60)):
        for i in (-2, 2):
            for j in (-2, 2): g.box(x + i, A, z + j, x + i, A + 2, z + j, 'birch_fence')
        g.box(x - 3, A + 3, z - 3, x + 3, A + 3, z + 3, 'light_blue_wool'); g.box(x - 1, A + 4, z - 1, x + 1, A + 4, z + 1, 'white_wool'); g.set(x, A, z, 'lectern[facing=east]'); g.set(x + 1, A, z - 1, 'calcite'); g.set(x + 1, A + 1, z - 1, 'end_rod[facing=east]'); g.set(x - 1, A, z + 1, 'barrel[facing=up]'); g.set(x, A + 2, z, 'lantern[hanging=true]')
    for x, z in ((C - 70, C + 38), (C - 78, C + 46)): g.ring(x, G, z, 3, 'light_blue_concrete'); g.box(x, G, z, x, G, z + 1, 'packed_mud')
    flag(g, C - 94, A, C + 44, 'flag_2'); g.mark('sign:Footprint. Left foot. Probably', C - 74, A, C + 40)
    # the Third: three tents in one line, a gun, a trench on either side of the road
    for k in range(3): ridge_tent(g, C - 94 + 9 * k, A, C - 36, 'red_wool')
    for x in (C - 68, C - 66): g.set(x, A, C - 52, 'dark_oak_trapdoor[open=true,facing=west]'); g.set(x, A, C - 50, 'dark_oak_trapdoor[open=true,facing=west]')
    g.box(C - 69, A, C - 51, C - 65, A, C - 51, 'dark_oak_planks'); g.line((C - 66, A + 1, C - 51), (C - 73, A + 2, C - 51), 'black_plate'); g.crates(C - 62, A, C - 54, 5); flag(g, C - 80, A, C - 40, 'flag_3', h=14); trench(275, 295); trench(305, 325); g.mark('sign:Tents: straight. Keep them so', C - 72, A, C - 38)
    # the Fourth: rails, a wagon, a crane, a heap of what was under the sheet
    g.box(C + 68, A, z0 - 1, C + 68, A + 1, z0 + 1, 'black_plate'); g.box(C + 80, A, z0 - 1, C + 83, A + 1, z0 + 1, 'black_plate'); g.box(C + 80, A + 2, z0, C + 83, A + 2, z0, 'coal_block'); g.cone(C + 88, A, C - 52, 8, 7, SLAG); g.set(C + 88, A + 7, C - 52, 'clinker')
    g.box(C + 74, A, C - 34, C + 74, A + 11, C - 34, 'black_plate'); g.box(C + 74, A + 11, C - 36, C + 74, A + 11, z0 + 1, 'black_plate'); g.box(C + 74, A + 7, z0, C + 74, A + 10, z0, 'chain'); g.set(C + 74, A + 6, z0, 'barrel[facing=up]'); g.set(C + 76, A, C - 40, 'campfire'); g.set(C + 78, A, C - 40, 'anvil'); g.crates(C + 70, A, C - 44, 6); flag(g, C + 66, A, C - 38, 'flag_4'); trench(36, 54); g.mark('sign:The train leaves when it is full', C + 79, A, C - 23)
    # the Fifth: three huts, one like the other, and a queue
    for k in range(3):
        x, z = C + 68 + 10 * k, C + 22; g.hollow(x, G, z, x + 5, A + 3, z + 5, 'cast_stone', floor='light_gray_concrete', roof='smooth_stone'); g.door(x + 2, A, z + 5, 'oak', 'south'); g.set(x + 2, A + 3, z + 5, 'sample_stone'); g.set(x + 4, A, z + 1, 'lantern'); g.set(x + 1, A, z + 1, 'barrel[facing=up]')
    for k in range(4): g.set(C + 72 + 3 * k, A, C + 36, 'oak_stairs[facing=south]')
    flag(g, C + 64, A, C + 30, 'flag_5'); g.mark('sign:Queue here. It is not known for what', C + 70, A, C + 34)
    # the Sixth: domes, ropes, a fire
    for x, z in ((C - 18, C - 94), (C + 18, C - 96)):
        g.dome(x, A, z, 5, 'orange_canvas', t=1, h=5); g.box(x, A, z + 3, x, A + 1, z + 6, 'air'); g.set(x, A, z - 2, 'lantern'); g.set(x - 2, A, z, 'barrel[facing=up]')
        for i, j in ((-7, -5), (7, -5), (-7, 5), (7, 5)): lay(x + i, z + j, 'spruce_fence')
    for k in range(6): x = C + (3 if k % 2 else -3); g.box(x, A, C - 80 - 6 * k, x, A + 2, C - 80 - 6 * k, 'spruce_fence'); g.set(x, A + 3, C - 80 - 6 * k, 'orange_wool')
    g.set(C - 9, A, C - 88, 'campfire'); g.cone(C + 9, A, C - 90, 2, 3, STONES); flag(g, C + 28, A, C - 90, 'flag_6'); g.mark('sign:Rope checked today. And today', C + 5, A, C - 84)




def hem(g, C, G):
    """The rim of the sheet: banks, trees and rubbish, so that it ends the way things end and not like a table."""
    A = G + 1; rng = np.random.default_rng(7)
    kinds = {1: ('oak', None), 2: ('cherry', 'light_blue_wool'), 3: ('poplar', None), 4: ('dead', None), 5: ('birch', None), 6: ('spruce', None)}
    free = lambda x, z, r: all(g.get(x + i, A, z + j) in (None, 'air') and g.get(x + i, G, z + j) not in (None, 'air') for i in range(-r, r + 1, max(1, r)) for j in range(-r, r + 1, max(1, r)))
    X, Q = np.meshgrid(np.arange(231), np.arange(231), indexing='ij'); R = np.hypot(X - C, Q - C); T = np.degrees(np.arctan2(X - C, C - Q)) % 360
    road = np.minimum(np.abs((T % 60 + 30) % 60 - 30) * np.pi / 180 * R, 99)
    H = np.clip((R - 101) * .55, 0, 5) * np.clip((road - 7) / 5, 0, 1) * (1 + .6 * np.sin(T * .21) * np.sin(T * .37 + 1)) * ((T < 160) | (T > 200))
    pit = np.pad(g.a[:, G, :] < 2, 1); cut = []; low = np.minimum(H, np.clip(115.5 - R, 0, 9)) * ~np.any([np.roll(pit, (i, j), (0, 1)) for i in (-1, 0, 1) for j in (-1, 0, 1)], 0)[1:-1, 1:-1]  # low again at the outer edge, and nothing heaped beside a trench. Cut last: what is planted here goes by the full banks
    for h in range(1, 9):
        k = (H >= h) & (R < 114.4)
        for n, a in SECTOR.items():
            q = k & (np.abs((T - a + 180) % 360 - 180) <= 30); xs, zs = X[q], Q[q]; keep = np.array([g.get(x, A + h - 1, z) in (None, 'air') for x, z in zip(xs, zs)], bool); g.put(xs[keep], np.full(keep.sum(), A + h - 1), zs[keep], TRODDEN[n] if n in (4, 6) else TURF); keep &= low[xs, zs] < h; cut.append((xs[keep], np.full(keep.sum(), A + h - 1), zs[keep]))
    for i in range(900):
        a, r = rng.random() * 360, 62 + rng.random() * 48; x, z = (int(round(v)) for v in polar(C, C, r, a)); n = next(m for m, b in SECTOR.items() if abs((a - b + 180) % 360 - 180) <= 30); on = abs((a % 60 + 30) % 60 - 30) * pi / 180 * r
        if on < 6 or not free(x, z, 2): continue
        d = rng.random(); kind, leaf = kinds[n]
        if d < .3 and i < 300: g.tree(x, A, z, kind, 6 + int(rng.random() * 6), None, leaf)
        elif d < .45: g.rocks(x, A, z, 2)
        elif d < .6: g.crates(x, A, z, 4)
        elif d < .75: g.bush(x, A, z, ('oak', 'azalea_leaves', 'oak', 'dark_oak', 'birch', 'spruce')[n - 1], 1.4)
        elif d < .85: lamp(g, x, A, z, 3)
        else: [g.soft(x + i, A, z + j, ('waitwheat_plant', 'poppy', 'dandelion', 'dead_bush', 'waitwheat_plant', 'orange_tuft')[n - 1]) for i in (-1, 0, 1) for j in (-1, 0, 1) if g.get(x + i, G, z + j) in ('grass_block', 'moss_block', 'coarse_dirt', 'podzol')]
    for p in cut: g.put(*p, 'air')


@build('coupling', size=(231, 178, 231), front='north', base=(115, 10, 115))
def coupling(g):
    ground(g, C, G, C, 114, 'test_sheet', 20); engine(g); colossus(g); plaza(g); gatehouse(g); apron(g, C, G); hem(g, C, G)
    for x, z in ((1, 84), (94, -23), (-85, -54), (42, -51), (62, 4), (46, -69), (78, -23), (-60, 27), (-90, -19), (29, -83), (69, 33), (-67, 0), (-40, -71), (-12, 26), (12, 26), (-72, -38), (-23, -62), (24, -69), (23, 12), (62, 25), (24, 46), (-40, 69), (-43, 49), (42, 11), (-69, 40), (-91, -45), (10, -83), (-30, -81), (-54, 80), (8, -52), (-52, -52), (87, -31), (66, 14), (49, 75), (-6, 64), (-22, 53), (-22, 12), (-81, 18), (-84, -5), (42, 55), (0, 51), (63, 14), (50, 84), (57, 54), (41, -19), (70, -35), (41, -4), (-60, -34), (-97, -53), (-79, -26), (76, -10), (22, 58), (-26, 38), (-76, -12), (-60, 50), (40, -78), (40, -37), (27, 53), (67, -9), (-16, 78), (51, 71), (41, 25), (-31, 75), (-5, 42), (18, 78), (40, 42), (-42, 41), (-26, 46), (-49, 70), (-53, 57), (-27, 27), (-47, 85), (2, 58), (27, 27), (19, -82), (-62, 20), (6, 46), (-37, 55), (-9, 46), (40, -59), (-62, 4), (53, 60), (-73, -5), (-62, 43), (28, 42), (63, 49), (14, 51), (-69, -32), (41, 64), (-28, 58), (62, 37), (-59, -36), (22, -82), (-17, 49), (-50, 84), (40, -28)):  # lamps along the ways
        if all(g.free(C + x, A + k, C + z) for k in range(4)) and not g.free(C + x, G, C + z): lamp(g, C + x, A, C + z, 3)
    for x, y, z in ((0, 0, -18), (-24, 0, -25), (-25, 0, -11), (-31, 0, -17), (0, 130, -18), (-73, 144, -17), (2, 30, 94), (9, 30, 93), (-17, 30, 79), (-5, 2, 23), (5, 2, 23), (0, 2, 24), (-6, 4, 15), (6, 4, 15)): g.set(C + x, G + y, C + z, HAND)
    for x in range(C - 48, C + 49, 6):  # on the rail of the gatehouse stairs
        top = [y for y in range(A, A + 36) if 'cast_stone_wall' in str(g.get(x, y, C + 78))]
        if top and g.free(x, top[-1] + 1, C + 78): g.set(x, top[-1] + 1, C + 78, 'lantern')
    drop(g, (-59, 120, -17), (-39, 13, -70)); g.rail(C - 46, G + 42, C + 94, C - 41, G + 42, C + 101, 'iron_bars')
    g.lamps('-16,1,78,h0 -78,1,-15,p 64,1,-5,we 31,119,-13,p 1,1,40,p 37,1,-45,p 38,1,5,p -26,1,72,p -41,1,-13,h1 50,30,96,h2 -39,1,26,p 38,1,18,p 38,1,-12,p 2,1,5,p 72,1,-3,p -14,1,-40,p 5,1,42,p 68,104,-13,h0 -42,30,98,h3 31,2,75,p 27,2,64,p 1,1,-44,p 35,1,-83,p 19,1,25,p 2,1,-85,p 20,1,40,p -65,1,32,p -11,1,7,p -19,1,25,p', 'black_plate_wall')  # where tools/light.py found it too dark


for n in range(1, 7):
    c = ['#cfc6ae', '#8fb1c9', '#a33b2e', '#4a4346', '#9a9c94', '#e8762c'][n - 1]; dx, dz = polar(0, 0, 1, -150 + 50 * n); back = face(dx, dz)
    def turned(boxes, f=back):
        r = {'south': 0, 'west': 1, 'north': 2, 'east': 3}[f]; out = []
        for (x, y, z), (w, h, d), *rest in boxes:
            for _ in range(r): x, z, w, d = 16 - z - d, x, d, w
            out.append(B((x, y, z), (w, h, d), *rest))
        return out
    legs = [((x, 0, z), (2, 7, 2), '#5a4028', 'wood') for x in (2, 12) for z in (2, 12)]; seat = [((1, 7, 1), (14, 2, 14), c, 'cloth')]
    hat_ = {1: [((1, 9, 1), (14, 1, 14), '#232125', 'cloth'), ((4, 10, 4), (8, 4, 8), '#232125', 'cloth')], 2: [((3, 9, 3), (10, 7, 10), '#f4efe4', 'fur')], 3: [((4, 9, 4), (8, 7, 8), '#a33b2e', 'cloth'), ((5, 10, 3), (6, 5, 1), '#d0a045', 'metal')], 4: [((2, 9, 2), (12, 1, 12), '#232125', 'cloth'), ((4, 10, 4), (8, 6, 8), '#232125', 'cloth')], 5: [((3, 9, 3), (10, 3, 10), '#8a8e8f', 'cloth')], 6: [((3, 9, 3), (10, 6, 10), '#e8762c', 'cloth')]}[n]
    away = {'south': 'north', 'north': 'south', 'east': 'west', 'west': 'east'}[back]
    kw = dict(shape='prop', sound='wood', tool='axe', hard=-1, drops=None); name = ['First', 'Second', 'Third', 'Fourth', 'Fifth', 'Sixth'][n - 1]; rest = [((1, 9, 13), (14, 7, 2), '#6e4f33', 'wood')]
    block(f'seat_{n}', f'Chair of the {name}', 'planks', [c], model=turned(legs + seat + rest, away), text='It is turned away from the table.', **kw)
    block(f'seat_{n}_welcome', f'Chair of the {name}', 'planks', [c], model=turned(legs + seat + rest), text='It is turned towards you.', **kw)
    block(f'seat_{n}_sworn', f'Chair of the {name}', 'planks', [c], model=turned(legs + seat + rest + hat_), text='They have left a hat on it, to keep the place.', **kw)
    block(f'seat_{n}_war', f'Chair of the {name}', 'planks', [c], model=turned([((1, 0, 12), (14, 14, 2), c, 'cloth'), ((1, 0, 1), (14, 2, 11), '#6e4f33', 'wood'), ((2, 11, 5), (2, 2, 7), '#5a4028', 'wood'), ((12, 11, 5), (2, 2, 7), '#5a4028', 'wood')]), text='It lies on its side.', **kw)


SOFT_GROUND = ('grass_block', 'moss_block', 'coarse_dirt', 'podzol', 'dirt')
def meadow(g, A, n, seed, trees=('oak',), flowers=('short_grass', 'poppy'), beds=('waitwheat_plant',), wall='cobblestone_wall', ok=lambda x, z: True, tall=8):
    """Fills what would be lawn: trees, bushes, beds, stones and grass, wherever there is soil and nothing on it."""
    rng = np.random.default_rng(seed); W, D = g.a.shape[0], g.a.shape[2]
    soil = lambda x, z: 0 <= x < W and 0 <= z < D and g.get(x, A - 1, z) in SOFT_GROUND
    def clear(x, z, r, h=3): return ok(x, z) and all(soil(x + i, z + j) for i in range(-r, r + 1) for j in range(-r, r + 1)) and all(g.free(x + i, A + k, z + j) for i in range(-r, r + 1) for j in range(-r, r + 1) for k in range(h))
    for i in range(n * 3):
        x, z, t = int(rng.random() * W), int(rng.random() * D), rng.random()
        if t < .42 and clear(x, z, 2, 9): g.tree(x, A, z, trees[i % len(trees)], tall - 2 + int(rng.random() * 5))
        elif t < .56 and clear(x, z, 1): g.bush(x, A, z, 'oak' if i % 3 else 'azalea_leaves', 1.3)
        elif t < .7 and clear(x, z, 3): w = 2 + i % 2; g.garden(x - w, A - 1, z - 2, x + w, z + 2, beds, 'dirt', density=.92); [g.soft(x + a * (w + 1), A, z + b, wall) for a in (-1, 1) for b in range(-3, 4)]; [g.soft(x + a, A, z - 3, wall) for a in range(-w, w + 1)]
        elif t < .78 and clear(x, z, 1): g.rocks(x, A, z, 1.6)
        elif clear(x, z, 0): r = 2 + int(rng.random() * 3); [(lambda u, v: g.soft(u, A, v, flowers[int(rng.random() * len(flowers))]) if soil(u, v) and ok(u, v) else None)(x + int(rng.normal() * r), z + int(rng.normal() * r)) for _ in range(10)]


def plinth(g, x0, y, z0, x1, z1, m, d=4):
    """Stone under a house that stands on a slope."""
    g.box(x0, y - d, z0, x1, y - 1, z1, m)


def ring_of(c, z, r, step, skip=lambda a: False, off=0):
    n = max(3, int(2 * pi * r / step)); return [(a, *(int(round(v)) for v in polar(c, z, r, a))) for a in (off + 360 * k / n for k in range(n)) if not skip(a % 360)]


# --- the First: a hill of white doors, and every one of them faces the road -------------------------------------------
@build('sendword', size=(171, 104, 175), base=(85, 6, 87))
def sendword(g):
    G, A, C, H = 6, 7, 85, 72; rng = np.random.default_rng(1); ground(g, C, G, 87, 84, TURF, 12); ROAD = mix(('gravel', 3), ('dirt_path', 4), ('field_stone', 2))
    steps = [(66, 7), (53, 14), (40, 21), (28, 28), (17, 35)]
    def edge(r, d=0): return lambda X, Y, Q: np.hypot(X - C, Q - H) <= r - d + (1.7 * np.sin(np.arctan2(X - C, Q - H) * 5 + r) + 1.1 * np.sin(np.arctan2(X - C, Q - H) * 9)) * np.clip(np.abs(np.arctan2(X - C, Q - H)) * 4 - .6, 0, 1)
    for r, h in steps:
        b = (0, A, 0, 170, A + h - 1, 174); g.where(*b, edge(r), STONES); g.where(*b, lambda X, Y, Q: edge(r, 2)(X, Y, Q) & (Y < A + h - 1), 'dirt'); g.where(0, A + h - 1, 0, 170, A + h - 1, 174, edge(r, 2), TURF)
        g.where(0, A + h, 0, 170, A + h, 174, lambda X, Y, Q: edge(r)(X, Y, Q) & ~edge(r, 1.2)(X, Y, Q) & (np.abs(X - C) > 4) & (np.abs(Q - H) > 2), 'field_stone_wall')
        for a in range(0, 360, 15): x, z = polar(C, H, r + 2, a); (g.box(x, A + h - 7, z, x, A + h - 3, z, 'field_stone') if abs(a - 180) > 10 else None)
    low = 0
    for i, (r, h) in enumerate(steps):
        g.stairs(C, A + low, H + r + 8, 7, 'field_stone', 'north', 7); g.path([(C, A + h - 1, H + r + 1), (C, A + h - 1, H + (steps[i + 1][0] + 9 if i < 4 else 9))], ROAD, 7)
        for f, x, z in (('west', C + r + 8, H), ('east', C - r - 8, H), ('south', C, H - r - 8)): g.stairs(x, A + low, z, 7, 'cobblestone', f, 3) if 2 < x < 168 and z > 2 else None
        for x in (C - 5, C + 5): g.box(x, A + h, H + r - 1, x, A + h + 2, H + r - 1, 'field_stone'); g.set(x, A + h + 3, H + r - 1, 'lantern')
        for z in range(H + r - 3, H + (steps[i + 1][0] + 9 if i < 4 else 12), -3): [g.soft(C + s * 5, A + h, z, 'birch_stairs[facing=%s]' % ('west' if s < 0 else 'east')) for s in (-1, 1)]
        g.where(0, A + h - 1, 0, 170, A + h - 1, 174, lambda X, Y, Q: edge(r, 2)(X, Y, Q) & ~edge(r, 4.4)(X, Y, Q), ROAD)
        if i < 4:
            for k, (a, x, z) in enumerate(ring_of(C, H, r - 8, 13.5, lambda a: abs(a - 180) < 620 / r or min(abs(a - 90), abs(a - 270), a, 360 - a) < 180 / r, off=6 * i)):
                y = A + h - 1; f = face(x - C, z - H); t = rng.random(); w, d = (8 + int(rng.random() * 3), 8) if f in ('north', 'south') else (8, 8 + int(rng.random() * 3))
                if t < .16: g.garden(x - 3, y, z - 3, x + 3, z + 3, ('waitwheat_plant', 'waitwheat_plant', 'poppy', 'oxeye_daisy'), 'dirt'); g.tree(x, y + 1, z, 'oak', 5 + int(t * 20)); continue
                plinth(g, x - w // 2, y, z - d // 2, x - w // 2 + w, z - d // 2 + d, 'cobblestone', 7)
                g.house(x - w // 2, y, z - d // 2, x - w // 2 + w, z - d // 2 + d, h=4 + int(t * 9) % 4, door=f, furnish=True, smoke=k % 2 == 0, **{**KIT[1], 'roof': ('deepslate_tiles', 'slate_tiles')[k % 2], 'wall': ('field_stone', 'white_door_board', 'field_stone')[k % 3], 'wood': 'birch'})
                ox, oz = dict(south=(0, 1), north=(0, -1), east=(1, 0), west=(-1, 0))[f]; px, pz = x - w // 2 + (w if ox > 0 else 0 if ox else w // 2), z - d // 2 + (d if oz > 0 else 0 if oz else d // 2)
                for q in range(1, 4):  # no garden wall in front of the door
                    for b in (-1, 0, 1): p = (px + ox * q + oz * b, y + 1, pz + oz * q + ox * b); '_wall' in str(g.get(*p)) and g.set(*p, 'air')
                if k == 4: g.mark('chest:chest', x, y + 1, z)
        low = h
    # the letterbox: forty blocks of patience
    B = A + 35; g.cyl(C, B - 1, H, 14, 1, 'field_stone'); g.cyl(C, B - 1, H, 11, 1, ROAD); g.cone(C, B, H, 11, 5, STONES, r2=9); g.tube(C, B, H, 8, 42, 'white_door_board', t=1); g.cyl(C, B - 1, H, 7, 1, 'birch_planks')
    for k in range(8): x, z = polar(C, H, 9, 22 + 45 * k); g.box(x, B, z, x, B + 38 - 3 * (k % 2), z, 'field_stone')
    for y in (B + 6, B + 16, B + 30, B + 41): g.ring(C, y, H, 9, 'field_stone', t=2)
    for y in (B + 10, B + 34): [(lambda p: g.box(p[0], y, p[1], p[0], y + 2, p[1], 'light_gray_stained_glass'))(polar(C, H, 8, a)) for a in range(0, 360, 45)]
    g.box(C - 6, B + 21, H + 3, C + 6, B + 23, H + 9, 'air'); g.box(C - 7, B + 24, H + 8, C + 7, B + 25, H + 11, 'white_door_board'); g.box(C - 7, B + 26, H + 8, C + 7, B + 26, H + 10, 'white_door_board_slab'); g.box(C - 7, B + 20, H + 8, C + 7, B + 20, H + 9, 'field_stone'); g.box(C - 3, B + 13, H + 8, C + 3, B + 17, H + 9, 'light_gray_concrete'); g.box(C - 2, B + 15, H + 9, C + 2, B + 15, H + 9, 'black_concrete')
    g.arch(C, B, H + 11, 3, 4, 'field_stone', 'south', 5, 'flat'); g.stairs(C, B, H + 14, 0, 'field_stone', 'north', 3); g.cyl(C, B, H, 7, 18, 'air'); g.cyl(C, B + 19, H, 7, 1, 'birch_planks'); g.cyl(C, B + 37, H, 7, 1, 'birch_planks'); g.spiral(C - 4, B, H - 3, 2, 37, 'birch_planks', 'birch_log')
    g.arch(C, B + 38, H + 9, 3, 3, None, 'south', 3, 'flat'); g.balcony(C, B + 37, H + 9, 7, 3, 'south', 'field_stone', 'field_stone_wall'); g.cyl(C, B + 42, H, 9, 1, 'field_stone'); g.dome(C, B + 43, H, 8, 'slate_tiles', h=6); g.box(C, B + 49, H, C, B + 56, H, 'field_stone'); g.line((C - 3, B + 54, H), (C + 4, B + 54, H), 'gold_block'); g.set(C + 4, B + 55, H, 'gold_block'); g.set(C, B + 57, H, 'line_lamp')
    g.hanging_lamp(C + 1, B + 18, H, 4); g.set(C + 3, B, H - 3, 'field_stone'); g.set(C + 3, B + 1, H - 3, 'letter_slot'); g.set(C + 2, B, H - 4, 'birch_stairs[facing=north]'); g.set(C + 4, B, H + 2, 'lantern'); g.mark('point:letterbox', C + 2, B, H - 2); g.mark('chest:sendword', C + 3, B + 20, H - 3); g.mark('npc:agnes', C + 3, B, H + 13); g.mark('sign:Kept empty, so that there is room', C - 3, B + 20, H + 1); g.mark('chest:chest', C + 4, B + 38, H)
    # below, along the road: the meeting house, whose benches face the road and not the speaker, the oven, the tower
    g.path([(C, G, 174), (C, G, H + 74)], ROAD, 7, edge='field_stone')
    g.house(C - 28, G, 146, C - 12, 164, h=8, door='east', along='z', furnish=False, smoke=False, **KIT[1])
    for z in range(149, 162, 3):
        for x in range(C - 26, C - 16): g.soft(x, A, z, 'birch_stairs[facing=west]')
    g.shelf(C - 20, A, 147, 9, 4, 'south', 'chiseled_bookshelf', 'birch_planks'); [g.hanging_lamp(C - 20, A + 8, z, 2) for z in (151, 159)]; g.mark('chest:sendword', C - 27, A, 147); g.box(C - 21, A + 16, 154, C - 19, A + 21, 156, 'white_door_board'); g.spire(C - 20, A + 22, 155, 2, 6, 'slate_tiles')
    g.box(C + 12, G, 150, C + 19, G, 157, 'cobblestone'); g.box(C + 13, A, 151, C + 18, A + 3, 156, STONES); g.box(C + 14, A, 153, C + 17, A + 1, 156, 'air'); [g.set(x, A, 154, 'smoker[lit=true,facing=south]') for x in (C + 15, C + 16)]; g.chimney(C + 15, A + 4, 152, 6, 'field_stone'); g.set(C + 12, A, 156, 'hay_block'); g.set(C + 12, A + 1, 156, 'hay_block')
    g.tower(C + 28, G, 158, 5, 24, 'field_stone', 'slate_tiles', 'cone', trim='cobblestone', floor='birch_planks', door='west'); g.mark('npc:wat', C + 9, A, 160); g.mark('chest:chest', C + 30, A, 157); g.set(C + 8, A, 162, 'birch_stairs[facing=north]')
    for s in (-1, 1): g.box(C + s * 5, A, 167, C + s * 7, A + 6, 169, STONES); g.box(C + s * 6, A + 7, 168, C + s * 6, A + 8, 168, 'field_stone_wall'); g.set(C + s * 6, A + 9, 168, 'line_lamp'); g.box(C + s * 8, A, 168, C + s * 38, A + 2, 168, STONES); [g.set(C + s * x, A + 3, 168, 'field_stone_slab') for x in range(8, 39)]
    g.box(C - 7, A + 7, 168, C + 7, A + 7, 168, 'birch_log[axis=x]'); g.box(C - 3, A + 5, 168, C + 3, A + 6, 168, 'white_door_board')
    for z in range(H + 76, 166, 3): [g.soft(C + s * 5, A, z, 'birch_stairs[facing=%s]' % ('west' if s < 0 else 'east')) for s in (-1, 1)]
    for x, z in ((C - 40, 152), (C + 44, 150), (C - 46, 140), (C + 38, 166), (C + 52, 138)): g.tree(x, A, z, 'oak', 9)
    g.garden(C - 44, G, 156, C - 32, 164, ('waitwheat_plant',) * 3 + ('poppy',), 'dirt', density=.9); g.garden(C + 36, G, 154, C + 50, 162, ('waitwheat_plant',) * 3 + ('poppy',), 'dirt', density=.9)
    meadow(g, A, 420, 11, ('oak', 'oak', 'birch'), ('short_grass', 'poppy', 'oxeye_daisy', 'short_grass', 'waitwheat_plant'), ('waitwheat_plant', 'waitwheat_plant', 'poppy'), 'field_stone_wall', lambda x, z: abs(x - C) > 9 or z < H); flag(g, C + 10, A, 147, 'flag_1', 15, 7); g.mark('point:sendword_road', C, A, 162); [g.mark('mob:folk_1:2', C + x, A, z) for x, z in ((-8, 158), (10, 150))]; g.mark('mob:folk_1:3', C + 4, A + 7, H + 60); g.mark('mob:folk_1:2', C - 3, B, H + 11); g.mark('mob:swatch_sheep:3', C - 38, A, 146)
    firm(g)
    g.rails('-7,56,-8,7,56,-6 -4,7,50,-3,7,53 -4,14,37,-3,14,40 -4,21,24,-3,21,27 -4,28,12,-3,28,15 3,7,50,4,7,53 3,14,37,4,14,40 3,28,12,4,28,15 12,28,6,14,28,7 50,14,-25,50,14,-23', 'field_stone_wall')


# --- the Second: a city drawn with a compass --------------------------------------------------------------------------
def glass_tower(g, x, y, z, r, h, top='dome', chest=None, door='south'):
    """A shaft of white stone and blue glass with a lecture on every floor."""
    g.cyl(x, y - 1, z, r + 1, 2, 'cast_stone'); g.tube(x, y + 1, z, r, h, 'calcite', t=1)
    g.where(x - r - 1, y + 2, z - r - 1, x + r + 1, y + h - 1, z + r + 1, lambda X, Y, Q: (np.abs(np.hypot(X - x, Q - z) - r) < .75) & (np.degrees(np.arctan2(X - x, Q - z)) % 45 > 14) & ((Y - y) % 7 > 1), 'lecture_glass')
    for k in range(0, h, 7): g.cyl(x, y + k, z, r - 1, 1, 'smooth_quartz'); g.ring(x, y + k + (k > 0), z, r + 1, 'blue_copper') if k else None; (g.set(x + r - 2, y + k + 1, z, 'lectern[facing=west]'), k + 7 <= h and g.hanging_lamp(x + 1, y + k + 6, z - r + 2, 1)) if k % 14 == 0 else g.shelf(x, y + k + 1, z - r + 1, 3, 3, 'south', 'bookshelf', 'cherry_planks')
    g.spiral(x, y + 1, z, 2, (h - 2) // 7 * 7 - 1, 'cast_stone', 'quartz_pillar'); g.parapet(x, y + 1, z, 2, (h - 2) // 7 * 7 - 1, [y + k for k in range(0, h - 1, 7)], on='quartz'); g.cyl(x, y + h, z, r + 1, 1, 'calcite'); g.ring(x, y + h, z, r + 1, 'blue_copper')
    if top == 'dome': g.dome(x, y + h + 1, z, r, 'blue_copper', h=r + 1); g.spire(x, y + h + r + 1, z, 1.4, 6, 'cut_copper')
    elif top == 'rings':
        g.cyl(x, y + h + 1, z, 1, 9, 'cut_copper'); [g.ring(x, y + h + 10, z, q, m, axis=a) for q, m, a in ((r + 5, 'cut_copper', 'x'), (r + 4, 'gold_block', 'z'), (r + 6, 'brass_boss', 'y'))]; g.sphere(x, y + h + 10, z, 3, 'line_lamp'); g.sphere(x + r + 5, y + h + 10, z, 2, 'blue_copper'); g.sphere(x, y + h + 10, z - r - 4, 1.6, 'orange_concrete')
    else: g.dome(x, y + h + 1, z, r, 'lecture_glass', h=r)
    o = {'south': (0, 1), 'north': (0, -1), 'east': (1, 0), 'west': (-1, 0)}[door]; g.arch(x + o[0] * (r + 1), y + 1, z + o[1] * (r + 1), 3, 4, 'blue_copper', door, 3)
    if chest: g.mark('chest:' + chest, x - r + 2, y + 1, z)


@build('second_opinion', size=(175, 104, 175), base=(87, 5, 87))
def second_opinion(g):
    G, A, C = 5, 6, 87; WAY = mix(('calcite', 3), ('cast_stone', 3), ('gravel', 1)); ground(g, C, G, C, 86, mix(('moss_block', 5), ('grass_block', 4)), 16); D = 74
    for r in (47, 54): g.ring(C, G, D, r, 'cast_stone', t=1)
    g.where(0, G - 2, 0, 174, G, 174, lambda X, Y, Q: (np.hypot(X - C, Q - D) > 47.4) & (np.hypot(X - C, Q - D) < 53.2), 'cast_stone'); g.where(0, G - 1, 0, 174, G, 174, lambda X, Y, Q: (np.hypot(X - C, Q - D) > 47.4) & (np.hypot(X - C, Q - D) < 53.2) & (Y == G - 1), 'water'); g.where(0, G, 0, 174, G, 174, lambda X, Y, Q: (np.hypot(X - C, Q - D) > 47.4) & (np.hypot(X - C, Q - D) < 53.2), 'water')
    for a in range(20, 360, 40): x, z = polar(C, D, 50.4, a); g.set(x, A, z, 'lily_pad')
    for p in ([(C, G, 174), (C - 7, G, 150), (C + 7, G, 138), (C, G, 130)], [(C, G, D - 30), (C, G, 4)], [(C + 30, G, D), (170, G, D)], [(C - 30, G, D), (4, G, D)]): g.path(p, WAY, 5)
    for a in range(0, 360, 4): x, z = polar(C, D, 64, a); g.path([(x, G, z), (polar(C, D, 64, a + 4)[0], G, polar(C, D, 64, a + 4)[1])], WAY, 3)
    for p, q in (((C, A, D + 57), (C, A, D + 43)), ((C, A, D - 57), (C, A, D - 43)), ((C + 57, A, D), (C + 43, A, D)), ((C - 57, A, D), (C - 43, A, D))): g.bridge(p, q, 'cast_stone', 5, 'cast_stone_wall', -2)
    # the Academy
    g.cyl(C, A, D, 33, 1, 'cast_stone'); g.cyl(C, A + 1, D, 31, 1, 'cast_stone'); g.cyl(C, A + 2, D, 29, 1, 'smooth_quartz'); B = A + 3
    for k in range(3): [g.box(C - 5, A + k, D + 34 - 2 * k - i, C + 5, A + k, D + 34 - 2 * k - i, 'cast_stone_stairs[facing=north]') for i in (0,)]
    g.tube(C, B, D, 20, 20, 'calcite', t=2); g.floor(C - 13, B - 1, D - 13, C + 13, D + 13, 'smooth_quartz', checker='blue_copper')
    g.where(C - 21, B + 3, D - 21, C + 21, B + 15, D + 21, lambda X, Y, Q: (np.hypot(X - C, Q - D) > 18) & (np.hypot(X - C, Q - D) < 20.6) & (np.degrees(np.arctan2(X - C, Q - D)) % 18 > 11), 'lecture_glass')
    for k in range(28): x, z = polar(C, D, 26, 360 / 28 * k + 6.4); g.column(round(x), B, round(z), 16, 'quartz_pillar')
    g.where(C - 29, B + 16, D - 29, C + 29, B + 18, D + 29, lambda X, Y, Q: (np.hypot(X - C, Q - D) < 27.6 + (Y - B - 16) * .6) & (np.hypot(X - C, Q - D) > 19), 'calcite'); g.ring(C, B + 18, D, 29, 'blue_copper'); g.ring(C, B + 19, D, 28, 'cast_stone_wall'); g.ring(C, B + 20, D, 21, 'gold_block')
    for k in range(14): x, z = polar(C, D, 27, 360 / 14 * k); g.box(x, B + 19, z, x, B + 21, z, 'calcite'); g.set(x, B + 22, z, 'end_rod')
    g.dome(C, B + 20, D, 20, 'blue_copper', t=2, h=21)
    for k in range(12):
        for t in range(0, 90, 2): x, z = polar(C, D, 20.4 * cos(radians(t)), 30 * k); g.set(x, B + 20 + 21.4 * sin(radians(t)), z, 'cut_copper')
    g.tube(C, B + 40, D, 4, 6, 'calcite'); g.where(C - 5, B + 41, D - 5, C + 5, B + 44, D + 5, lambda X, Y, Q: (np.hypot(X - C, Q - D) > 3) & (np.hypot(X - C, Q - D) < 5) & ((X + Q) % 3 > 0), 'lecture_glass'); g.dome(C, B + 46, D, 4, 'blue_copper'); g.spire(C, B + 50, D, 1.4, 6, 'cut_copper')
    g.line((C - 4, B + 30, D - 2), (C + 22, B + 52, D - 22), 'cut_copper', r=2.6); g.line((C + 22, B + 52, D - 22), (C + 28, B + 57, D - 26), 'black_plate', r=3.4); g.line((C + 29, B + 58, D - 27), (C + 30, B + 59, D - 28), 'lecture_glass', r=2.6); [g.line((C + 6 + 5 * i, B + 38 + 4.2 * i, D - 9 - 4 * i), (C + 6 + 5 * i, B + 38.4 + 4.2 * i, D - 9 - 4 * i), 'brass_boss', r=3.2) for i in range(4)]
    g.arch(C, B, D + 21, 7, 9, 'blue_copper', 'south', 4); g.arch(C, B, D - 21, 3, 5, 'blue_copper', 'north', 4)
    for a in (40, 70, 100, 130, 230, 260, 290, 320): x, z = polar(C, D, 17, a); g.shelf(round(x), B, round(z), 5, 7, face(C - x, D - z), 'bookshelf', 'cherry_planks')
    for r, k0 in ((7, 5), (10, 7), (13, 9)): [(lambda p: g.set(p[0], B, p[1], 'cherry_stairs[facing=south]'))(polar(C, D - 4, r, 180 + (i - k0 // 2) * 90 / k0)) for i in range(k0)]
    g.box(C - 3, B, D - 9, C + 3, B, D - 7, 'cherry_planks'); g.set(C, B + 1, D - 7, 'lectern'); g.mark('npc:blount', C, B + 1, D - 8); g.mark('point:academy', C, B, D + 5); g.mark('chest:opinion', C - 15, B, D + 3); [g.hanging_lamp(C + dx, B + 38, D + dz, 18, 'line_lamp') for dx, dz in ((0, 0), (8, 0), (-8, 0), (0, 8), (0, -8))]
    # four towers that disagree with it, and the bridges by which the disagreements are carried
    for x, z, r, h, t, c in ((C - 32, D - 30, 6, 57, 'rings', 'opinion'), (C + 33, D - 28, 5, 35, 'dome', None), (C - 33, D + 28, 5, 42, 'dome', 'chest'), (C + 32, D + 30, 6, 28, 'glass', None)):
        glass_tower(g, x, A, z, r, h, t, c, face(C - x, 0) if abs(z - D) < 5 else ('south' if z < D else 'north')); dx, dz = C - x, D - z; l = hypot(dx, dz); y = A + 21
        g.bridge((x + dx / l * (r - 1), y, z + dz / l * (r - 1)), (C - dx / l * 24, B + 18, D - dz / l * 24), 'cast_stone', 3, 'cast_stone_wall'); g.line((x + dx / l * (r - 2), y + 2, z + dz / l * (r - 2)), (x + dx / l * (r + 2), y + 2, z + dz / l * (r + 2)), 'air', r=1.4)
    # the lecture theatre of the Footnote
    tx, tz = C + 56, C + 42
    for r, h in ((21, 6), (19, 5), (17, 4), (15, 3), (13, 2)): g.where(tx - 22, A, tz - 22, tx + 22, A + h - 1, tz + 3, lambda X, Y, Q, r=r: (np.hypot(X - tx, Q - tz) < r + .4) & (np.hypot(X - tx, Q - tz) > r - 2.4) & (np.abs(X - tx) > 1.5), 'cast_stone')
    g.cyl(tx, G, tz, 15, 1, 'smooth_quartz'); g.ring(tx, G, tz, 15, 'blue_copper'); g.ring(tx, G, tz, 7, 'blue_copper'); [g.column(tx + x, A, tz + 14, 9, 'quartz_pillar') for x in (-10, -5, 5, 10)]; g.box(tx - 11, A + 9, tz + 13, tx + 11, A + 10, tz + 15, 'calcite'); g.box(tx - 11, A + 11, tz + 14, tx + 11, A + 11, tz + 14, 'blue_copper')
    g.mark('boss:footnote', tx, A, tz + 2); g.mark('rematch:footnote', tx - 11, A, tz + 9); g.set(tx, A, tz + 11, 'lectern')
    # the glass house, the maze and the pear tree
    hx, hz = C + 58, D - 42; g.box(hx - 16, G, hz - 8, hx + 16, G, hz + 8, 'cast_stone'); g.where(hx - 16, A, hz - 9, hx + 16, A + 11, hz + 9, lambda X, Y, Q: (np.hypot(Q - hz, (Y - A) * .85) < 8.9) & ((np.hypot(Q - hz, (Y - A) * .85) > 7.7) | (np.abs(X - hx) == 16)), 'lecture_glass'); g.where(hx - 16, A, hz - 9, hx + 16, A + 11, hz + 9, lambda X, Y, Q: (np.hypot(Q - hz, (Y - A) * .85) < 8.9) & (np.hypot(Q - hz, (Y - A) * .85) > 7.7) & ((X - hx) % 8 == 0), 'blue_copper'); g.where(hx - 15, A, hz - 9, hx + 15, A + 10, hz + 9, lambda X, Y, Q: np.hypot(Q - hz, (Y - A) * .85) < 7.6, 'air'); g.arch(hx - 16, A, hz, 3, 4, 'blue_copper', 'west', 1)
    g.garden(hx - 13, G, hz - 6, hx + 13, hz - 2, ('trial_bush', 'fern', 'azure_bluet', 'blue_orchid', 'trial_bush'), 'moss_block', density=.9); g.garden(hx - 13, G, hz + 2, hx + 13, hz + 6, ('blotroot_plant', 'fern', 'allium', 'cornflower'), 'moss_block', density=.9); [g.tree(hx + x, A, hz + z, 'jungle', 5) for x, z in ((-9, -4), (1, 4), (10, -4))]; g.mark('chest:opinion', hx + 14, A, hz); g.mark('point:blotroot', hx, A, hz + 1)
    mx, mz = C - 58, D - 42; rng = np.random.default_rng(4); n = 7; seen = {(3, 0)}; stack = [(3, 0)]; g.box(mx - 14, A, mz - 14, mx + 14, A + 2, mz + 14, 'azalea_leaves[persistent=true]'); g.box(mx - 14, G, mz - 14, mx + 14, G, mz + 14, 'gravel')
    cell = lambda i, j: (mx - 12 + 4 * i, mz + 12 - 4 * j); g.box(cell(3, 0)[0] - 1, A, mz + 12, cell(3, 0)[0] + 1, A + 3, mz + 15, 'air')
    while stack:
        i, j = stack[-1]; o = [(i + a, j + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= i + a < n and 0 <= j + b < n and (i + a, j + b) not in seen]
        if not o: stack.pop(); continue
        q = o[int(rng.random() * len(o))]; (x0, z0), (x1, z1) = cell(i, j), cell(*q); g.box(min(x0, x1) - 1, A, min(z0, z1) - 1, max(x0, x1) + 1, A + 3, max(z0, z1) + 1, 'air'); seen.add(q); stack.append(q)
    g.set(mx, A, mz + 17, 'cherry_fence'); g.mark('sign:This way. The author accepts no responsibility for "this"', mx + 2, A, mz + 16); x, z = cell(6, 6); g.mark('chest:trial', x, A, z); g.mark('point:maze', x, A, z); g.set(x + 1, A, z, 'lantern')
    ox, oz = C - 56, C + 40; g.walls(ox - 7, A, oz - 7, ox + 7, A + 1, oz + 7, 'cast_stone'); g.box(ox + 7, A, oz, ox + 7, A + 1, oz + 1, 'air'); g.tree(ox, A, oz, 'cherry', 8, 'oak_log', 'oak_leaves'); g.mark('item:pear', ox + 2, A, oz + 2); g.mark('point:pear_tree', ox + 3, A, oz + 2); g.mark('sign:APPLE (DISPUTED)', ox - 2, A, oz + 3); [lamp(g, ox + a, A, oz + b, 3, 'cast_stone_wall') for a, b in ((-5, -5), (5, -5), (-5, 5), (5, 5))]
    # houses along the ring road, each with a dome and a dispute
    for k, (a, x, z) in enumerate(ring_of(C, D, 74, 15, lambda a: abs((a + 45) % 90 - 45) < 5)):
        if not (9 < x < 165 and 9 < z < 165) or hypot(x - tx, z - tz) < 30 or max(abs(x - hx) - 8, abs(z - hz)) < 17 or max(abs(x - mx), abs(z - mz)) < 22 or hypot(x - ox, z - oz) < 17: continue
        f = face(C - x, D - z)
        if k % 3 == 1: g.house(x - 5, G, z - 5, x + 5, z + 5, h=7, door=f, smoke=False, **KIT[2])
        elif k % 3 == 2: glass_tower(g, x, G, z, 5, 15 + k % 4 * 6, 'dome', None, f)
        else: dome(g, 2, x, G, z, 6, f, 'opinion' if k == 6 else None)
    for x, z in ((C - 9, 146), (C + 9, 134), (C - 30, D + 56), (C + 26, D + 58), (C + 60, D + 6), (C - 60, D - 6)): sign_post(g, x, A, z)
    for x, z in ((C - 5, 156), (C + 6, 142), (C - 40, D + 8), (C + 40, D - 8), (C - 6, 166), (C + 6, 166), (C + 38, D + 52), (C - 40, D + 52)): lamp(g, x, A, z, 5, 'cast_stone_wall')
    for a in range(10, 360, 24):
        x, z = polar(C, D, 58.6, a); x, z = round(x), round(z)
        if all(g.free(x + i, A + 1, z + j) for i in (-2, 0, 2) for j in (-2, 0, 2)): g.tree(x, A, z, 'cherry' if a % 48 == 10 else 'poplar', 7, 'birch_log', None if a % 48 == 10 else 'light_blue_wool')
    meadow(g, A, 520, 12, ('cherry', 'poplar', 'birch'), ('azure_bluet', 'short_grass', 'cornflower', 'fern', 'allium'), ('trial_bush', 'azure_bluet', 'fern'), 'cast_stone_wall', lambda x, z: (abs(x - C) > 6 or z < D) and hypot(x - tx, z - tz) > 24); flag(g, C - 14, A, 152, 'flag_2', 16, 7, d=-1); g.mark('npc:pym', C - 4, A, 158); g.mark('point:opinion_gate', C, A, 168); [g.mark('mob:folk_2:2', C + x, A, z) for x, z in ((8, 150), (-38, D + 6), (38, D + 6))]; g.mark('mob:tester_finch:3', ox, A, oz + 5)
    firm(g)


def sign_post(g, x, y, z):
    g.box(x, y, z, x, y + 3, z, 'cherry_fence')
    for i, (f, a, b) in enumerate((('north', 1, 0), ('east', 0, 1), ('south', -1, 0))): g.set(x + a, y + 1 + i, z + b, 'cherry_trapdoor[facing=%s,open=true,half=bottom]' % {'north': 'east', 'east': 'south', 'south': 'west'}[f])


# --- the Third: a star against an enemy who has not come ---------------------------------------------------------------
@build('fort_reply', size=(191, 88, 191), base=(95, 9, 95))
def fort_reply(g):
    G, A, C, N = 9, 10, 95, 191; ground(g, C, G, C, 94, TURF, 14); star = [polar(C, C, 82 if k % 2 == 0 else 58, 36 * k) for k in range(10)]
    inside = np.zeros((N, N), bool); X, Z_ = np.meshgrid(np.arange(N), np.arange(N), indexing='ij'); near = np.full((N, N), 99.0)
    for i in range(10):
        (x1, z1), (x2, z2) = star[i], star[(i + 1) % 10]; inside ^= ((z1 > Z_) != (z2 > Z_)) & (X < (x2 - x1) * (Z_ - z1) / ((z2 - z1) or 1e-9) + x1)
        t = np.clip(((X - x1) * (x2 - x1) + (Z_ - z1) * (z2 - z1)) / ((x2 - x1) ** 2 + (z2 - z1) ** 2), 0, 1); near = np.minimum(near, np.hypot(X - x1 - t * (x2 - x1), Z_ - z1 - t * (z2 - z1)))
    at = lambda f: lambda x, y, z: f(near[x.astype(int), z.astype(int)], inside[x.astype(int), z.astype(int)], y); full = (0, 0, 0, N - 1, A + 30, N - 1)
    g.where(*full, at(lambda d, i, y: ~i & (d > 1.5) & (d < 10) & (y <= G) & (y > G - 6)), 'air'); g.where(*full, at(lambda d, i, y: ~i & (d > 1) & (d < 10.6) & (y == G - 6)), 'mud'); g.where(*full, at(lambda d, i, y: ~i & (d > 1.5) & (d < 10) & (y <= G - 3) & (y > G - 6)), 'water'); g.where(*full, at(lambda d, i, y: ~i & (d >= 10) & (d < 11.4) & (y <= G) & (y > G - 6)), 'stone_bricks'); g.where(*full, at(lambda d, i, y: i & (y == G)), GRAVEL)
    WALL = ramp(G - 6, A + 12, 'stone_bricks', 'stone_bricks', 'fort_brick', 'fort_brick', 'fort_brick')
    band = lambda d, i: (d < 1.6) | i & (d < 8)
    g.where(*full, at(lambda d, i, y: band(d, i) & (y > G - 7) & (y < A + 12)), WALL); g.where(*full, at(lambda d, i, y: band(d, i) & (y == A + 11)), 'polished_andesite'); g.where(*full, at(lambda d, i, y: (d < 2.2) & ~i & (y == A + 9)), 'polished_andesite'); g.where(*full, at(lambda d, i, y: (d < 1.4) & (y == A + 12)), 'fort_brick')
    g.where(*full, lambda x, y, z: (near[x.astype(int), z.astype(int)] < 1.4) & (y > A + 12) & (y < A + 15) & ((x + z) % 6 < 4), 'fort_brick'); g.where(*full, lambda x, y, z: (near[x.astype(int), z.astype(int)] < 2.4) & ~inside[x.astype(int), z.astype(int)] & (y > G - 6) & (y < A + 9) & ((x + z) % 9 < 1), 'polished_andesite')
    # five points, five towers, and a gun on each that has never been asked
    for k in range(5):
        x, z = (round(v) for v in polar(C, C, 70, 72 * k)); g.tower(x, A + 11, z, 6, 17, 'fort_brick', 'dark_oak_planks', 'cone', trim='polished_andesite', floor='spruce_planks', door=face(C - x, C - z)); x2, z2 = polar(C, C, 77, 72 * k)
        g.line((x2, A + 13, z2), (polar(C, C, 85, 72 * k)[0], A + 15, polar(C, C, 85, 72 * k)[1]), 'black_plate', r=1.2); flag(g, x, A + 45, z, 'flag_3', 6, 5, 3)
        for s in (-1, 1): a = 72 * k + 18 * s; x3, z3 = (round(v) for v in polar(C, C, 61, a)); g.box(x3 - 1, A + 12, z3 - 1, x3 + 1, A + 12, z3 + 1, 'dark_oak_planks'); x4, z4 = polar(C, C, 69, a); g.line((x3, A + 13, z3), (x4, A + 14, z4), 'black_plate', r=.8); g.crates(round(polar(C, C, 56, a + 3 * s)[0]), A + 12, round(polar(C, C, 56, a + 3 * s)[1]), 3)
    # the gate, a causeway, stairs to the wall
    z0 = C + 45; g.box(C - 3, G - 5, z0 + 6, C + 3, G, z0 + 34, 'stone_bricks'); g.box(C - 7, A, z0, C + 7, A + 19, z0 + 15, 'fort_brick'); g.arch(C, A, z0 + 15, 7, 9, 'polished_andesite', 'south', 16); g.box(C - 2, G, z0 - 2, C + 2, G, z0 + 50, 'parade_gravel'); g.box(C - 3, A, z0 + 16, C + 3, A + 12, z0 + 34, 'air')
    for s in (-1, 1): g.tower(C + s * 9, G, z0 + 13, 4, 26, 'fort_brick', 'dark_oak_planks', 'cone', trim='polished_andesite', door='north'); g.stairs(C + s * 14, A, z0 + 8 - 14, 12, 'stone_bricks', 'south', 4)
    g.battlement(C - 7, A + 20, z0, C + 7, z0 + 15, 'fort_brick'); g.box(C - 2, A + 11, z0 + 16, C + 2, A + 17, z0 + 16, 'flag_3'); [g.set(C + x, A + 4, z0 + 16, 'wall_torch[facing=south]') for x in (-4, 4)]; g.railing([(C - 3, A, z0 + 17), (C - 3, A, z0 + 34)], 'fort_brick_wall', 'fort_brick', 5); g.railing([(C + 3, A, z0 + 17), (C + 3, A, z0 + 34)], 'fort_brick_wall', 'fort_brick', 5)
    # the drill yard, with one rack for each way of being wrong
    Y = 104; g.cyl(C, G, Y, 23, 1, 'parade_gravel'); g.ring(C, G, Y, 23, 'polished_andesite', t=2); g.ring(C, G, Y, 6, 'chalk_bed'); g.ring(C, G, Y, 17, 'chalk_bed'); [g.line((C - 16 + 8 * i, G, Y - 12), (C - 16 + 8 * i, G, Y + 12), 'chalk_bed') for i in range(5)]
    g.mark('boss:dummy', C, A, Y); g.mark('rematch:dummy', C + 21, A, Y + 10); g.mark('point:drill_yard', C, A, Y + 21)
    for k in range(6): x, z = polar(C, Y, 20, 60 * k + 30); g.set(round(x), A, round(z), f'rack_{k}'); g.box(round(x), G, round(z), round(x), G, round(z), 'fort_brick')
    for s in (-1, 1): g.box(C + s * 24, A, Y - 10, C + s * 24, A, Y + 10, 'dark_oak_stairs[facing=%s]' % ('west' if s < 0 else 'east')); g.box(C + s * 25, A, Y - 10, C + s * 25, A, Y + 10, 'dark_oak_planks'); g.box(C + s * 25, A + 1, Y - 10, C + s * 25, A + 1, Y + 10, 'dark_oak_stairs[facing=%s]' % ('west' if s < 0 else 'east'))
    # the citadel, where the commanding officer would live if there were one
    K = 58; g.box(C - 14, G, K - 14, C + 14, A + 34, K + 14, 'fort_brick'); g.box(C - 12, A, K - 12, C + 12, A + 33, K + 12, 'air')
    for f in range(4): y = A - 1 + 9 * f; g.box(C - 12, y, K - 12, C + 12, y, K + 12, 'spruce_planks'); g.box(C - 15, y + 8, K - 15, C + 15, y + 8, K + 15, 'polished_andesite') if False else g.walls(C - 15, y + 8, K - 15, C + 15, y + 8, K + 15, 'polished_andesite')
    for f in range(4):
        y = A + 9 * f
        for d in (-9, -5, 5, 9): [g.window(*p, 1, 3, q, 'glass_pane', 'polished_andesite', 2) for p, q in (((C + d, y + 3, K + 14), 'south'), ((C + d, y + 3, K - 14), 'north'), ((C + 14, y + 3, K + d), 'east'), ((C - 14, y + 3, K + d), 'west'))]
        for a in (-7, 7): g.hanging_lamp(C + a, y + 7, K + 4, 1, 'line_lamp'); g.box(C + a, y, K, C + a, y + 7, K, 'dark_oak_log')
    for sx in (-1, 1):
        for sz in (-1, 1): g.tower(C + sx * 15, G, K + sz * 15, 5, 42, 'fort_brick', 'dark_oak_planks', 'cone', floors=9, trim='polished_andesite', door='east' if sx < 0 else 'west')
    g.battlement(C - 14, A + 35, K - 14, C + 14, K + 14, 'fort_brick'); g.box(C - 12, A + 34, K - 12, C + 12, A + 34, K + 12, 'polished_andesite'); g.spiral(C - 9, A, K - 9, 2, 34, 'stone_bricks', 'dark_oak_log'); g.arch(C, A, K + 15, 5, 7, 'polished_andesite', 'south', 4); g.arch(C, A, K - 15, 3, 5, 'polished_andesite', 'north', 4); g.box(C - 4, A + 11, K + 15, C + 4, A + 26, K + 15, 'flag_3'); g.box(C - 1, A + 14, K + 16, C + 1, A + 22, K + 16, 'gold_block')
    g.tower(C, A + 34, K, 5, 14, 'fort_brick', 'dark_oak_planks', 'cone', trim='polished_andesite', door='south'); flag(g, C, A + 66, K, 'flag_3', 9, 8, 5)
    g.table(C - 1, A, K - 4, 3, 1, 'dark_oak'); g.shelf(C + 6, A, K - 12, 7, 4, 'south'); g.box(C + 8, A, K + 6, C + 12, A + 3, K + 6, 'iron_bars'); g.box(C + 8, A, K + 7, C + 8, A + 3, K + 12, 'iron_bars'); g.mark('chest:fort', C + 11, A, K - 10); g.mark('npc:rudge', C, A, K + 20); g.mark('chest:fort', C + 9, A + 27, K + 9); g.mark('point:citadel_top', C, A + 35, K + 9); g.mark('sign:RELIEF EXPECTED: SHORTLY', C - 4, A + 35, K + 10)
    # barracks, and the mess where nobody has laid a place since the officers died
    for x0, x1, d, k in ((C - 46, C - 38, 'east', 0), (C - 60, C - 52, 'east', 1), (C + 52, C + 60, 'west', 2)):
        g.house(x0, G, 90, x1, 116, h=6, door=d, along='z', furnish=False, smoke=True, **KIT[3]); [g.bed(x0 + 2, A, z, 'east', 'red', 'dark_oak', side=False) for z in range(93, 115, 3)]; [g.hanging_lamp((x0 + x1) // 2, A + 6, z, 1) for z in (96, 104, 111)]
        if k == 0: g.mark('chest:fort', x1 - 1, A, 115)
    x0, x1 = C + 38, C + 46; g.house(x0, G, 92, x1, 114, h=5, door='west', along='z', furnish=False, smoke=False, **KIT[3]); g.box(x0 + 3, A, 95, x0 + 5, A, 111, 'dark_oak_slab[type=top]'); [g.set(x, A, z, f'dark_oak_stairs[facing={f}]') for z in range(95, 112, 3) for x, f in ((x0 + 2, 'east'), (x0 + 6, 'west'))]; [g.set(x, A + 1, z, 'worn_cup') for z in range(95, 112, 3) for x in (x0 + 3, x0 + 5)]
    [g.set(x, y, z, 'cobweb') for x, y, z in ((x0 + 1, A + 4, 93), (x0 + 7, A + 4, 113), (x0 + 4, A + 1, 102), (x0 + 7, A + 3, 100))]; g.set(x0 + 4, A + 1, 96, 'candle[lit=true]'); g.hanging_lamp(x0 + 4, A + 5, 103, 1); g.mark('item:commission', x0 + 4, A, 113); g.mark('chest:fort', x0 + 7, A, 93); g.mark('point:officers_mess', x0 + 1, A, 103)
    # married quarters, the chapel of Saint Relief, the cook house, stables
    for x, z, d in ((C - 34, 122, 'east'), (C + 34, 122, 'west'), (C - 34, 80, 'east'), (C + 34, 80, 'west'), (C - 50, 76, 'east'), (C + 50, 76, 'west')): g.house(x - 5, G, z - 4, x + 5, z + 4, h=5, door=d, smoke=True, **KIT[3]); g.garden(x - 4, G, z + 6, x + 4, z + 8, ('poppy', 'dandelion', 'red_tulip'), 'dirt', density=.8)
    g.house(C - 30, G, 40, C - 20, 54, h=8, door='south', along='z', furnish=False, smoke=False, **KIT[3]); [g.set(x, A, z, 'dark_oak_stairs[facing=north]') for x in (*range(C - 29, C - 26), *range(C - 24, C - 21)) for z in range(44, 53, 2)]; g.box(C - 27, A, 41, C - 23, A, 41, 'dark_oak_planks'); g.set(C - 25, A + 1, 41, 'bell[attachment=floor]')
    # twelve coats on twelve pegs
    g.cyl(C, G, 30, 12, 1, 'chalk_bed'); g.ring(C, G, 30, 12, 'polished_andesite'); g.mark('boss:standing_order', C, A, 28); g.mark('rematch:standing_order', C + 9, A, 37); [g.set(C - 6 + 2 * i, A, 41, 'fort_brick_wall') for i in range(7) if i != 3]
    # outside: trenches in two rows, wire, and a range where they practise on somebody
    for s in (-1, 1):
        for k in range(2):
            zt = C + 74 + 8 * k; g.box(C + s * 14, G - 2, zt, C + s * 46, G - 2, zt + 2, 'spruce_planks'); g.box(C + s * 14, G - 1, zt, C + s * 46, A + 2, zt + 2, 'air'); g.box(C + s * 14, A, zt + 3, C + s * 46, A, zt + 3, 'sandbags'); g.box(C + s * 13, G - 1, zt, C + s * 13, G - 1, zt + 2, 'spruce_slab'); [g.set(C + s * x, G - 1, zt, 'spruce_fence') for x in range(16, 46, 5)]
        [g.line((C + s * x, A, C + 88), (C + s * (x + 2), A + 2, C + 86), 'stripped_oak_log') for x in range(12, 40, 4)]
    g.box(C + 8, A, C + 80, C + 10, A, C + 82, 'dark_oak_planks'); g.mark('point:puppet_2', C + 9, A + 1, C + 81); g.mark('sign:Enemy, one. Do not feed', C + 6, A, C + 83); g.mark('mob:soldier_3:3', C + 7, A, C + 78); g.mark('npc:pike', C - 5, A, z0 - 4); g.mark('mob:tryhound', C + 30, A, 112)
    for x, z in ((C - 20, 80), (C + 20, 80), (C - 27, 128), (C + 27, 128), (C - 5, z0 + 30), (C + 5, z0 + 30), (C - 44, 86), (C + 44, 86), (C - 14, 44), (C + 14, 44)): lamp(g, x, A, z, 4, 'fort_brick_wall')
    meadow(g, A, 420, 13, ('birch', 'oak'), ('dandelion', 'short_grass', 'red_tulip', 'short_grass'), ('poppy', 'red_tulip', 'dandelion'), 'fort_brick_wall', lambda x, z: abs(x - C) > 8 or z < C)
    g.mark('sign:DAYS SINCE LAST ATTACK: 73,048', C + 1, A, z0 + 24); [g.mark('mob:folk_3:2', C + x, A, z) for x, z in ((-30, 100), (30, 86))]


# --- the Fourth and the Fifth: one town, one wall ---------------------------------------------------------------------
def stack(g, x, y, z, r, h, m='soot_brick'):
    g.cone(x, y, z, r + 1.5, 5, m, r2=r); g.tube(x, y, z, r, h, m, t=1)
    for k in range(8, h, 9): g.ring(x, y + k, z, r + .7, 'black_plate')
    g.ring(x, y + h - 2, z, r + 1, 'fort_brick', t=1); g.ring(x, y + h - 1, z, r + 1, 'black_plate', t=1); g.cyl(x, y + h - 3, z, r - 1, 1, 'hay_block'); g.set(x, y + h - 2, z, 'campfire'); g.set(x + 1, y + h - 2, z, 'campfire')


@build('halves', size=(211, 132, 151), base=(105, 8, 75))
def halves(g):
    G, A, W, M = 8, 9, 105, 75; EAST = mix(('light_gray_concrete_powder', 1), ('cast_stone', 5), ('gravel', 1)); edge = lambda X, Q: np.maximum(np.abs(X - W) / 104, np.abs(Q - M) / 74) + .05 * np.sin(X * .3) * np.sin(Q * .23) + .16 * (np.maximum(0, np.abs(X - W) / 104 + np.abs(Q - M) / 74 - 1.62))
    g.where(0, A, 0, 210, A + 16, 150, lambda X, Y, Q: edge(X, Q) < .97, 'air'); g.where(0, G - 1, 0, W, G, 150, lambda X, Y, Q: edge(X, Q) < .97, SLAG); g.where(W + 1, G - 1, 0, 210, G, 150, lambda X, Y, Q: edge(X, Q) < .97, EAST)
    # the wall: tidy on one side, painted on the other
    for x, m in ((W - 2, 'black_plate'), (W - 1, 'black_plate'), (W, 'polished_blackstone'), (W + 1, 'cast_stone')): g.box(x, A, 2, x, A + 17, 148, m)
    g.box(W - 3, A + 18, 2, W + 2, A + 18, 148, 'black_plate'); g.box(W - 3, A + 19, 2, W - 3, A + 19, 148, 'iron_bars'); g.box(W + 2, A + 19, 2, W + 2, A + 19, 148, 'iron_bars')
    for i, z in enumerate(range(6, 146, 8)): g.box(W + 2, A, z, W + 2, A + 17, z, 'smooth_stone'); g.box(W - 3, A, z, W - 3, A + 17, z, 'polished_blackstone'); g.where(W + 1, A + 2, z + 1, W + 1, A + 15, z + 7, lambda X, Y, Q: np.hypot(Q - z - 4, Y - A - 9) < 2.2 + i % 3, MURAL[i % 5]); g.where(W + 1, A + 2, z + 1, W + 1, A + 13, z + 7, lambda X, Y, Q: abs(Q - z - 4) + (Y - A - 1) * .4 < 3, MURAL[(i + 2) % 5])
    for z in (14, 134): g.tower(W, G, z, 5, 28, 'cast_stone' if z > 75 else 'black_plate', 'red_concrete' if z > 75 else 'fort_brick', 'battlement', trim='black_plate', door='east' if z > 75 else 'west')
    # where the two cranes met: the wall is down, and both have fenced it off
    R = 22; g.box(W - 4, A, M - R, W + 4, A + 19, M + R, 'air'); g.cyl(W, G, M, R, 1, mix(('slag', 2), ('cast_stone', 3), ('gravel', 1))); g.ring(W, G, M, R, 'orange_concrete')
    for z in (M - R, M + R):
        for i in range(8): g.box(W - 3, A, z + (i if z < M else -i) * .6, W + 3, A + 12 - 1.6 * i, z + (i if z < M else -i) * .6, mix(('polished_blackstone', 2), ('cast_stone', 2), ('black_plate', 1)))
    g.box(30, G, M, 181, G, M, 'polished_blackstone'); g.box(30, A, M, W - R - 1, A, M, 'rail[shape=east_west]'); g.box(W + R + 1, A, M, 181, A, M, 'rail[shape=east_west]')
    g.mark('boss:argument', W, A, M); g.mark('rematch:argument', W - 17, A, M + 10); g.mark('point:gap_in_town', W - 16, A, M - 7)
    for s in (-1, 1): g.box(W + s * 17, G, M - s * 9, W + s * 17, G, M - s * 9, 'orange_concrete'); g.set(W + s * 17, A, M - s * 9, 'brake')
    # the door that is not there yet
    g.box(W - 3, A, 112, W + 3, A + 6, 118, 'polished_andesite'); g.arch(W + 3, A, 115, 3, 4, None, 'east', 7, 'flat', 'mud_bricks'); g.mark('point:wall_door', W - 6, A, 115)
    # Arkell Works: the hall, two furnaces, five chimneys
    X0, X1, Z0, Z1 = 14, 66, 18, 48; g.box(X0, G, Z0, X1, G, Z1, 'polished_blackstone_bricks'); g.walls(X0, A, Z0, X1, A + 12, Z1, 'soot_brick'); g.box(X0 + 1, A, Z0 + 1, X1 - 1, A + 12, Z1 - 1, 'air')
    for x in range(X0, X1 + 1, 6): g.box(x, A, Z0 - 1, x, A + 13, Z0 - 1, 'black_plate'); g.box(x, A, Z1 + 1, x, A + 13, Z1 + 1, 'black_plate'); g.window(x + 3, A + 3, Z1, 3, 7, 'south', 'orange_stained_glass', 'black_plate', 1, bars='iron_bars', sill=False) if x < X1 and abs(x + 3 - 40) > 6 else None
    for i in range(4): x = X0 + 13 * i; [g.box(x + k, A + 13 + k // 2, Z0, x + k, A + 13 + k // 2, Z1, 'corrugated') for k in range(13)]; g.box(x + 13, A + 13, Z0 + 1, x + 13, A + 19, Z1 - 1, 'orange_stained_glass'); [g.box(x + k, A + 13, z, x + k, A + 13 + k // 2, z, 'soot_brick') for k in range(13) for z in (Z0, Z1)]
    for i, (x, h) in enumerate(((18, 50), (30, 60), (42, 54), (54, 46), (74, 38))): stack(g, x, A, 9, 4, h)
    g.arch(40, A, Z1, 9, 9, 'black_plate', 'south', 1); g.arch(X1, A, 33, 7, 8, 'black_plate', 'east', 1)
    for x in (24, 54):  # the furnaces
        g.cone(x, A, 28, 7, 5, 'black_plate', r2=6); g.tube(x, A, 28, 6, 34, STEEL, t=1); [g.ring(x, A + k, 28, 7, 'orange_concrete' if k % 16 else 'black_plate') for k in range(8, 34, 8)]; g.cyl(x, G, 28, 5, 1, 'magma_block'); g.arch(x, A, 34, 3, 4, 'fort_brick', 'south', 3); g.cone(x, A + 34, 28, 7, 4, 'black_plate', r2=4); g.set(x, A + 38, 28, 'campfire'); g.line((x, A + 30, 28), (39, A + 38, 12), 'line_pipe', r=1.6)
    g.cyl(40, G - 3, 30, 6, 3, 'magma_block'); g.cyl(40, G - 2, 30, 5, 3, 'air'); g.cyl(40, G - 3, 30, 5, 1, 'lava'); g.cyl(40, G, 30, 5, 1, 'orange_stained_glass'); g.ring(40, G, 30, 6, 'black_plate'); g.line((22, A + 11, 24), (62, A + 11, 24), 'black_plate', r=1); g.box(40, A + 5, 24, 40, A + 10, 24, 'chain'); g.box(39, A + 3, 23, 41, A + 4, 25, 'black_plate')
    for i in range(8): g.box(56 + i, A + 1, 46, 56 + i, A + 5, 46, 'lightning_rod'); g.set(56 + i, A, 46, 'black_plate')
    for x, z in ((48, 38), (34, 40), (46, 44), (30, 24)): g.set(x, A, z, 'anvil'); g.set(x + 1, A, z + 1, 'cauldron')
    g.stove(18, A, 44, 'east', 'fort_brick', 9); g.mark('npc:arkell', 48, A, 35); g.mark('point:casting_pit', 48, A, 29); g.set(60, A, 40, 'furnace[facing=west]'); g.mark('point:works_furnace', 59, A, 40); g.mark('chest:works', 64, A, 20); [g.hanging_lamp(x, A + 12, z, 3, 'line_lamp') for x in (20, 34, 48, 62) for z in (22, 42)]
    # the gasometer, the viaduct with its train, streets of black houses back to back
    g.tube(18, A, 66, 10, 14, 'corrugated', t=1, inside=None); g.dome(18, A + 14, 66, 10, 'corrugated', h=4, inside=None); [(lambda p: g.box(p[0], A, p[1], p[0], A + 22, p[1], 'black_plate'))(polar(18, 66, 12, 45 * k)) for k in range(8)]; g.ring(18, A + 22, 66, 12, 'orange_concrete'); g.ring(18, A + 12, 66, 12, 'black_plate')
    for x in range(6, W - 4, 11): g.box(x, A, 137, x + 2, A + 9, 142, 'soot_brick'); g.box(x + 3, A + 9, 137, x + 10, A + 9, 142, 'soot_brick'); [g.box(x + k, A + 9 - h, 137, x + k, A + 9, 142, 'soot_brick') for k, h in ((3, 3), (4, 1), (9, 1), (10, 3))]
    g.box(4, A + 10, 137, W - 4, A + 10, 142, 'black_plate'); g.box(4, A + 11, 139, W - 4, A + 11, 139, 'rail[shape=east_west]'); g.railing([(4, A + 11, 137), (W - 4, A + 11, 137)], 'iron_bars'); g.railing([(4, A + 11, 142), (W - 4, A + 11, 142)], 'iron_bars')
    for i, x in enumerate((40, 50, 60)): g.box(x, A + 11, 138, x + 7, A + 12, 141, 'black_plate'); g.box(x + 1, A + 13, 138, x + 6, A + 14, 141, ('fort_brick', 'coal_block', 'coal_block')[i])
    g.cyl(43, A + 15, 139, 1, 3, 'black_plate'); g.set(43, A + 18, 139, 'campfire'); g.stairs(78, A, 131, 11, 'soot_brick', 'south', 3)
    for zi, (z, d) in enumerate(((60, 'south'), (92, 'south'), (102, 'north'), (118, 'south'), (128, 'north'))):
        for xi, x in enumerate(range(38 if z == 60 else 14, 82 if z == 60 else 90, 11)):
            if z == 60 and x > 72 or x > 84: continue
            home(g, 4, x, G, z, 9, 8, d, 'works' if (xi, zi) == (1, 1) else 'chest' if (xi, zi) == (5, 3) else None)
    for z in (97, 110, 123): g.path([(10, G, z), (W - 5, G, z)], mix(('polished_blackstone_bricks', 3), ('slag', 1)), 3)
    g.path([(W - 8, G, 146), (W - 8, G, 54)], mix(('polished_blackstone_bricks', 3), ('slag', 1)), 5)
    for x, z in ((8, 84), (76, 20), (84, 40)): g.cone(x, A, z, 7, 7, SLAG)
    g.mark('npc:bess', W - 24, A, 100); flag(g, W - 20, A, 46, 'flag_4', 20, 8); [g.mark('mob:folk_4:2', x, A, z) for x, z in ((30, 98), (W - 12, 124), (44, 52))]
    # Together: eleven blocks, one of them on time
    for x, z, w, d, f, dr in ((128, 16, 27, 11, 9, 'south'), (166, 16, 27, 11, 6, 'south'), (194, 40, 13, 27, 8, 'west'), (194, 78, 13, 27, 11, 'west'), (194, 116, 13, 27, 7, 'west'), (164, 134, 27, 11, 10, 'north'), (128, 134, 27, 11, 5, 'north')): flats(g, x, G, z, w, d, f, dr, 'together' if (x, z) in ((166, 16), (164, 134)) else None)
    for x, y, z, w in ((147, 24, 16, 11), (194, 24, 59, 0), (194, 24, 97, 0)): g.box(x - 7, A + y, z - 1, x + 7, A + y + 3, z + 1, 'cast_stone') if w else g.box(x - 1, A + y, z - 7, x + 1, A + y + 3, z + 7, 'cast_stone')
    g.hollow(116, G, 98, 148, A + 12, 122, 'cast_stone', floor='light_gray_concrete'); g.arch(132, A, 98, 7, 7, 'red_concrete', 'north', 1, 'flat'); g.box(115, A + 10, 97, 149, A + 12, 97, 'red_concrete'); g.dome(132, A + 13, 110, 11, 'cast_stone', h=8); g.cyl(132, A + 12, 110, 10, 1, 'air'); g.ring(132, A + 13, 110, 12, 'red_concrete'); g.box(132, A + 21, 110, 132, A + 27, 110, 'red_concrete'); g.set(132, A + 28, 110, 'line_lamp')
    for x in range(119, 147, 4): g.box(x, A + 3, 122, x + 1, A + 8, 122, 'glass'); g.box(x, A + 3, 98, x + 1, A + 7, 98, 'glass') if abs(x - 132) > 4 else None
    g.mark('boss:any_other_business', 132, A, 111); g.mark('rematch:any_other_business', 118, A, 100); [g.hanging_lamp(x, A + 12, 110, 1, 'line_lamp') for x in (120, 144)]; g.mark('chest:together', 147, A, 121)
    g.hollow(118, G, 30, 144, A + 7, 46, 'cast_stone', floor='white_concrete'); g.arch(131, A, 46, 3, 4, 'red_concrete', 'south', 1, 'flat'); [g.table(x, A, z, 4, 1, 'oak') for x in (121, 128, 135) for z in (34, 40)]; [g.hanging_lamp(x, A + 7, 38, 1, 'line_lamp') for x in (124, 138)]; g.set(143, A, 31, 'smoker[lit=true,facing=south]'); g.set(142, A, 31, 'cauldron'); g.mark('npc:olga', 141, A, 34); [g.box(x, A + 2, 46, x + 1, A + 5, 46, 'glass') for x in (120, 124, 136, 140)]; g.box(117, A + 8, 29, 145, A + 8, 47, 'red_concrete'); g.box(118, A + 8, 30, 144, A + 8, 46, 'cast_stone')
    # the timetable tower: every clock right
    tx, tz = 166, 62; g.hollow(tx - 5, G, tz - 5, tx + 5, A + 44, tz + 5, 'cast_stone', floor='light_gray_concrete'); g.door(tx - 5, A, tz, 'oak', 'west'); [g.box(tx - 4, A + k, tz - 4, tx + 4, A + k, tz + 4, 'light_gray_concrete') for k in range(8, 44, 9)]; g.spiral(tx + 2, A, tz - 2, 2, 35, 'smooth_stone', 'smooth_stone')
    for y in (A + 9, A + 18, A + 27): [g.box(tx - 5 + 2 * i, y, tz + s * 5, tx - 5 + 2 * i, y + 5, tz + s * 5, 'glass') for i in (1, 2, 3, 4) for s in (-1, 1)]
    for f, (x, z, ax) in dict(west=(tx - 6, tz, 'x'), east=(tx + 6, tz, 'x'), south=(tx, tz + 6, 'z'), north=(tx, tz - 6, 'z')).items(): g.where(x - 5 if ax == 'z' else x, A + 32, z - 5 if ax == 'x' else z, x + 5 if ax == 'z' else x, A + 43, z + 5 if ax == 'x' else z, lambda X, Y, Q: np.hypot(X - x if ax == 'z' else Q - z, Y - (A + 37.5)) < 5.4, 'white_concrete'); g.line((x, A + 37, z), (x, A + 41, z), 'black_concrete'); g.line((x, A + 37, z), (x - 3 if ax == 'z' else x, A + 39, z if ax == 'z' else z - 3), 'red_concrete')
    g.pyramid(tx, A + 45, tz, 6, 7, 'red_concrete'); g.box(tx, A + 52, tz, tx, A + 57, tz, 'lightning_rod'); g.table(tx - 1, A, tz + 3, 2, 1, 'oak'); g.bed(tx + 3, A, tz + 1, 'south', 'gray', 'oak', side=False); g.hanging_lamp(tx - 2, A + 7, tz, 1); g.mark('npc:emil', tx - 9, A, tz + 3); g.mark('point:timetable', tx - 3, A, tz); g.mark('chest:chest', tx - 3, A + 36, tz + 3)
    # the Ladder. Two towns, one ladder, and it is ours
    Z = 34; TOP = A + 104; g.box(W - 5, A, Z - 9, W + 5, A + 19, Z + 9, mix(('polished_blackstone', 2), ('cast_stone', 2))); g.box(W - 7, A + 19, Z - 10, W + 7, A + 20, Z + 10, 'black_plate')
    for s, m, n in ((-1, 'black_plate', 'orange_concrete'), (1, 'cast_stone', 'red_concrete')):
        g.box(W - 1, A + 20, Z + s * 7 - 1, W + 1, TOP, Z + s * 7 + 1, m); [g.box(W - 2, y, Z + s * 7 - 2, W + 2, y + 1, Z + s * 7 + 2, n) for y in range(A + 30, TOP, 18)]
        # each side's crane, holding on
        x = W + s * 26; z = Z - 8 * s; h = A + 76 + 8 * s; [g.box(x + a, A, z + b, x + a, h, z + b, m) for a in (-3, 3) for b in (-3, 3)]; [g.line((x + a * 3, y, z + b * 3), (x + b * 3, y + 8, z - a * 3), n) for y in range(A + 2, h - 8, 9) for a, b in ((-1, -1), (1, 1), (1, -1), (-1, 1))]; [g.walls(x - 3, y, z - 3, x + 3, y, z + 3, m) for y in range(A + 1, h, 9)]
        g.box(x - 4, h, z - 4, x + 4, h + 6, z + 4, n); g.box(x - 3, h + 1, z - 3, x + 3, h + 5, z + 3, 'air'); g.box(x - 4, h + 2, z - 2, x + 4, h + 4, z + 2, 'glass'); g.line((x + s * 14, h + 7, z), (W - s * 2, h + 7, Z + s * 7), m, r=1.4); g.box(x + s * 12 - 2, h + 2, z - 2, x + s * 12 + 2, h + 6, z + 2, 'polished_blackstone'); g.line((x, h + 15, z), (W, h + 8, Z + s * 7), m); g.box(x, h + 7, z, x, h + 15, z, n); g.set(x, h + 16, z, 'line_lamp'); g.box(W - 2, h + 5, Z + s * 7 - 3, W + 2, h + 8, Z + s * 7 + 3, n)
        g.box(x + 3, A, z, x + 3, h, z, m); g.box(x + 4, A, z, x + 4, h + 1, z, 'ladder[facing=east]'); g.box(x + 4, h + 1, z, x + 4, h + 2, z, 'air'); flag(g, x, h + 7, z + 3, 'flag_4' if s < 0 else 'flag_5', 16, 9, 6, d=-s)
    for i, y in enumerate(range(A + 26, TOP - 2, 6)): g.box(W, y, Z - 6, W, y + 1, Z + 6, 'black_plate' if i % 2 else 'cast_stone'); g.set(W + 1, y, Z - 5 + i % 3 * 5, 'line_lamp')
    g.box(W, A, Z, W, TOP, Z, 'black_plate'); g.box(W + 1, A + 20, Z, W + 1, TOP + 1, Z, 'ladder[facing=east]'); g.stairs(W + 24, A, Z + 3, 20, 'cast_stone', 'west', 3); g.box(W + 5, A + 20, Z + 2, W + 7, A + 23, Z + 4, 'air')
    g.cyl(W, TOP, Z, 6, 1, 'spruce_planks'); g.ring(W, TOP + 1, Z, 6, 'spruce_fence'); g.set(W + 1, TOP, Z, 'ladder[facing=east]'); g.set(W + 1, TOP + 1, Z, 'air'); g.set(W, TOP + 1, Z, 'air'); g.set(W - 3, TOP + 1, Z, 'birch_stairs[facing=west]'); g.set(W - 3, TOP + 1, Z + 2, 'oak_stairs[facing=west]'); g.mark('chest:ladder', W, TOP + 1, Z - 4); g.mark('point:whose_ladder', W - 2, TOP + 1, Z + 1); g.mark('sign:OUR LADDER. (Both signs say this)', W + 2, TOP + 1, Z + 3); g.set(W, TOP + 1, Z + 5, 'line_lamp'); g.set(W, TOP + 1, Z - 5, 'line_lamp')
    # a square with a queue, a playground, allotments in straight rows
    g.floor(134, G, 66, 156, 88, 'smooth_stone', border='red_concrete', checker='light_gray_concrete'); g.cyl(145, A, 77, 3, 2, 'cast_stone'); g.box(144, A + 2, 77, 146, A + 6, 77, 'red_concrete'); g.box(143, A + 5, 77, 147, A + 6, 77, 'red_concrete'); g.sphere(145, A + 8, 77, 1.6, 'yellow_concrete'); [g.set(134 + 2 * i, A, 64, 'oak_stairs[facing=south]') for i in range(11)]; g.mark('sign:Queue here for the queue', 133, A, 64)
    g.garden(158, G, 88, 182, 94, ('waitwheat_plant', 'blotroot_plant'), 'dirt', density=.95); g.garden(158, G, 98, 182, 104, ('waitwheat_plant', 'blotroot_plant'), 'dirt', density=.95); g.garden(158, G, 108, 182, 114, ('poppy', 'waitwheat_plant'), 'dirt', density=.95); g.box(170, A, 88, 170, A, 114, None)
    [g.tree(x, A, z, 'birch', 6) for x, z in ((130, 56), (150, 56), (112, 30), (112, 90), (152, 92), (182, 60), (182, 26), (150, 124))]; flag(g, 124, A, 58, 'flag_5', 20, 8); [g.mark('mob:folk_5:3', x, A, z) for x, z in ((145, 70), (131, 52), (176, 100))]
    for x, z in ((20, 82), (34, 54), (58, 54), (W - 14, 60), (W - 14, 90), (34, 110), (66, 110), (120, 62), (120, 90), (150, 50), (152, 96), (182, 80), (W + 8, 126), (W - 10, 140)): lamp(g, x, A, z, 5, 'black_plate_wall' if x < W else 'cast_stone_wall')
    g.rails('-7,21,-51,-4,21,-31 -2,19,-23,1,19,-23 3,21,-51,7,21,-40 3,21,-36,7,21,-31 12,9,-46,40,9,-28', 'black_plate_wall')


# --- the Sixth: as high as they could get from the lock ----------------------------------------------------------------
@build('homefire', size=(171, 126, 171), base=(85, 5, 95))
def homefire(g):
    G, A, C, Q = 5, 6, 85, 88; H = 56; T = A + H; ROCK = mix(('stone', 4), ('andesite', 3), ('yard_rock', 3), ('tuff', 1)); ground(g, C, G, Q, 80, mix(('grass_block', 6), ('coarse_dirt', 2), ('stone', 1)), 8); wool = [f'{c}_wool' for c in ('orange', 'white', 'light_blue', 'red', 'yellow')]
    R = lambda y: 23 - 13 * ((y - G) / H) ** .7 + 1.8 * sin(y * .6)
    for y in range(G, T): g.cyl(C, y, Q, R(y), 1, ROCK)
    g.where(C - 27, G, Q - 27, C + 27, T - 8, Q + 27, lambda X, Y, Z_: (np.hypot(X - C, Z_ - Q) < 24) & (np.sin(X * .7 + Y * .3) + np.sin(Z_ * .8 - Y * .2) > 1.72) & (np.hypot(X - C, Z_ - Q) > 9), None)
    g.cyl(C, T - 1, Q, 22, 1, 'spruce_planks'); g.cyl(C, T, Q, 25, 1, 'spruce_planks'); [g.ring(C, T, Q, r, 'stripped_spruce_wood') for r in (7, 13, 19)]; g.ring(C, T, Q, 25, 'stripped_spruce_log'); g.cyl(C, T + 1, Q, 25, 14, 'air')
    for a in range(0, 360, 24): x, z = polar(C, Q, 23, a); x0, z0 = polar(C, Q, 8, a); g.line((x0, T - 14, z0), (x, T - 1, z), 'stripped_spruce_log')
    def rim(x, y, z, r, angles, m='spruce_fence'):
        """A rail without diagonal gaps, a player slips through those."""
        old = None
        for a in angles:
            c = tuple(int(v) for v in polar(x, z, r, a))
            if old and c[0] != old[0] and c[1] != old[1]: g.set(*min(((old[0], y, c[1]), (c[0], y, old[1])), key=lambda p: hypot(p[0] - x, p[2] - z)), m)
            g.set(c[0], y, c[1], m); old = c
    gaps = {0: 3, 360: 3, 110: 3, 250: 3, 176: 7}; rim(C, T + 1, Q, 25, range(361))
    for a in range(361):
        x, z = polar(C, Q, 25, a)
        if any(abs(a - b) <= w for b, w in gaps.items()): g.box(x - .5, T + 1, z - .5, x + .5, T + 1, z + .5, 'air')
        elif a % 30 == 0: g.set(x, T + 2, z, 'lantern')
    # the way up: round the rock, half a step at a time, with a shelf of tents tied on at every landing
    turns = 1200; way = lambda y: (176 - turns * (1 - (y - G) / (T - 1 - G)), R(y) + 2.5 if y < T - 10 else R(T - 10) + 2.5 + (y - T + 10) * (23.9 - R(T - 10)) / 9)
    for i in range((T - 1 - G) * 20 + 1):
        y = G + i / 20; a, r = way(y); Y = int(y)
        for k in (-1.5, -.75, 0, .75, 1.5): x, z = polar(C, Q, r + k, a); g.box(x, Y + 1, z, x, Y + 3, z, 'air'); g.set(x, Y, z, 'spruce_slab[type=%s]' % ('top' if y % 1 >= .5 else 'bottom'))
        if i % 60 == 0 and y < T - 6: x, z = polar(C, Q, r + 2.6, a); g.box(x, max(G, Y - 7), z, x, Y + 1, z, 'stripped_spruce_log'); g.set(x, Y + 2, z, 'lantern')
    for i in range(20, (T - 2 - G) * 20):  # a rail on the open side. The landings below cut their own way through it
        y = G + i / 20; a, r = way(y)
        for k in (1.9, 2.4, 2.9): x, z = polar(C, Q, r + k, a); g.soft(x, y, z, 'spruce_planks') if g.free(x, y - 1, z) else None
    old = None
    for i in range(20, (T - 2 - G) * 20):
        y = int(G + i / 20); a, r = way(G + i / 20); c = tuple(int(v) for v in polar(C, Q, r + 3.3, a))
        for x, z in [c] + ([(old[0], c[1])] if old and c[0] != old[0] and c[1] != old[1] else []):
            if g.free(x, y - 1, z): g.soft(x, y, z, 'spruce_planks'); g.soft(x, y + 1, z, 'spruce_fence')
        old = c
    for h, l in ((6, 'homefire'), (12, None), (18, 'homefire'), (24, None), (31, None), (38, 'homefire'), (44, None)):
        y = G + h; a, r0 = way(y); x, z = (round(v) for v in polar(C, Q, 41, a)); g.cyl(x, y, z, 7, 1, 'spruce_planks'); g.ring(x, y, z, 7, 'stripped_spruce_log')
        for b in (45, 135, 225, 315): px, pz = polar(x, z, 6, b); g.box(px, G, pz, px, y - 1, pz, 'stripped_spruce_log')
        for hh in range(8, h, 10): g.ring(x, G + hh, z, 6, 'spruce_fence')
        g.cyl(x, y + 1, z, 7, 9, 'air'); rim(x, y + 1, z, 7, range(0, 361, 3)); dome(g, 6, x, y, z, 5, face(C - x, Q - z), l)
        for i in range(int((35 - r0) * 2) + 4):
            for k in (-1, -.5, 0, .5, 1): bx, bz = polar(C, Q, r0 - 1 + i / 2, a); bx += k * cos(radians(a)); bz += k * sin(radians(a)); g.box(bx, y + 1, bz, bx, y + 3, bz, 'air'); g.set(bx, y, bz, 'spruce_planks')
        for i in range(5, int((35 - r0) * 2)):
            for k in (-2, 2): bx, bz = polar(C, Q, r0 - 1 + i / 2, a); bx += k * cos(radians(a)); bz += k * sin(radians(a)); g.soft(bx, y + 1, bz, 'spruce_fence') if g.free(bx, y, bz) else None; g.soft(bx, y, bz, 'spruce_planks')
        for i in range(1, 12): t = i / 12; px, pz = polar(C, Q, 35 - 22 * t, a + 14); g.set(px, y + 9 - 7 * t * (1 - t) + 2 * t, pz, wool[i % 4]) if y + 9 < T - 3 else None
    # the fire
    F = Q - 13; g.cyl(C, T + 1, F, 3, 2, 'stone_bricks'); g.cyl(C, T + 3, F, 2, 1, 'magma_block'); [g.set(C + i, T + 4, F + j, 'campfire') for i, j in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))]
    for a in (45, 135, 225, 315): x, z = polar(C, F, 5, a); g.line((x, T + 1, z), (C, T + 26, F), 'stripped_spruce_log'); x, z = polar(C, F, 5, a + 45); g.line((x, T + 14, z), (C, T + 27, F), 'chain')
    g.box(C, T + 26, F, C, T + 38, F, 'stripped_spruce_log'); g.box(C + 1, T + 29, F, C + 12, T + 36, F, 'flag_6'); g.set(C, T + 39, F, 'line_lamp')
    # the Homefire itself: a lantern as large as a house, so that whoever is still out there can see where home is
    L = T + 50; g.sphere(C, L, F, 10.5, lambda x, y, z: 'orange_canvas' if int((degrees(atan2(x - C, z - F)) + 360) // 15) % 3 == 0 or abs(y - L) < 1 else 'orange_stained_glass', squash=1.1); g.sphere(C, L, F, 9.4, 'air', squash=1.1); g.sphere(C, L, F, 4, 'shroomlight'); g.cyl(C, L - 12, F, 4, 2, 'cut_copper'); g.cyl(C, L + 10, F, 4, 2, 'cut_copper'); [g.set(C + a, L - 13, F + b, 'lantern[hanging=true]') for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2))]
    # the other rocks: a town on four needles, tied together so that nobody can leave without everybody noticing
    tops = []
    for k, (x, z, h, r, n) in enumerate(((C + 54, Q + 20, 62, 9, 3), (C - 54, Q + 20, 50, 10, 4), (C + 44, Q - 44, 70, 7, 2), (C - 46, Q - 42, 40, 9, 3))):
        for y in range(G, A + h): g.cyl(x, y, z, r * (1.35 - .75 * (y - G) / h) + 1.3 * sin(y * .7 + k), 1, ROCK)
        y = A + h; g.cyl(x, y - 1, z, r + 1, 1, 'spruce_planks'); g.cyl(x, y, z, r + 3, 1, 'spruce_planks'); g.ring(x, y, z, r + 3, 'stripped_spruce_log'); g.cyl(x, y + 1, z, r + 3, 9, 'air'); tops.append((x, y, z, r + 3))
        for a in range(0, 360, 30): px, pz = polar(x, z, r + 2, a); qx, qz = polar(x, z, r * .5, a); g.line((qx, y - 9, qz), (px, y - 1, pz), 'stripped_spruce_log')
        rim(x, y + 1, z, r + 3, range(0, 361, 3))
        for i in range(n): a = 360 / n * i + 50 * k; px, pz = polar(x, z, r - 2, a); dome(g, 6, round(px), y, round(pz), 3 + (i + k) % 2, face(x - px, z - pz), 'homefire' if i == 0 and k < 3 else None)
        for i, hh in enumerate(range(12, h - 14, 11)):  # houses hung on the rock itself
            a = 70 * i + 40 * k; px, pz = (round(v) for v in polar(x, z, r + 3, a)); g.cyl(px, A + hh, pz, 4, 1, 'spruce_planks'); g.line((px, A + hh, pz), (x, A + hh - 7, z), 'stripped_spruce_log'); dome(g, 6, px, A + hh, pz, 3, face(px - x, pz - z)); g.ladder(px, A, pz, hh + 1, 'south') if False else None; g.set(px, A + hh - 1, pz, 'lantern[hanging=true]')
        g.box(x, y + 1, z, x, y + 17, z, 'stripped_spruce_log'); g.box(x + 1, y + 11, z, x + 6, y + 16, z, 'orange_canvas' if k % 2 else 'white_wool'); g.set(x, y + 18, z, 'line_lamp')
        if k in (0, 3):  # a windmill, for the winch
            for b in range(4): u, v = cos(radians(90 * b + 20)), sin(radians(90 * b + 20)); g.line((x, y + 14, z + 2), (x + 11 * u, y + 14 + 11 * v, z + 2), 'stripped_spruce_log'); [g.line((x + i * u, y + 14 + i * v, z + 2), (x + i * u - 3 * v, y + 14 + i * v + 3 * u, z + 2), 'orange_canvas' if b % 2 else 'white_wool') for i in range(4, 11)]
    def rope(p, q, drop=2):
        dx, dz = q[0] - p[0], q[2] - p[2]; l = hypot(dx, dz); a, b = (p[0] + dx / l * (p[3] - 1), p[1], p[2] + dz / l * (p[3] - 1)), (q[0] - dx / l * (q[3] - 1), q[1], q[2] - dz / l * (q[3] - 1)); g.line((a[0], a[1] + 2, a[2]), (a[0] + dx / l * 3, a[1] + 2, a[2] + dz / l * 3), 'air', r=1.5); g.line((b[0], b[1] + 2, b[2]), (b[0] - dx / l * 3, b[1] + 2, b[2] - dz / l * 3), 'air', r=1.5); g.bridge(a, b, 'spruce_planks', 3, 'spruce_fence', drop)
        for i in range(1, 16): t = i / 16; g.soft(a[0] + (b[0] - a[0]) * t - dz / l * 3, a[1] + (b[1] - a[1]) * t + 6 - 16 * t * (1 - t) * .5, a[2] + (b[2] - a[2]) * t + dx / l * 3, wool[i % 5])
    for x, y, z, r in tops: g.line((x, y + 17, z), (C + (x - C) * .16, L - 2, F + (z - F) * .16), 'chain'); [g.soft(x + (C - x) * t, y + 16 + (L - 2 - y - 17) * t - 5 * t * (1 - t), z + (F - z) * t, wool[int(t * 40) % 5]) for t in (.1, .2, .3, .4, .5, .6, .7)]
    deck = (C, T, Q, 25); rope(deck, tops[0]); rope(deck, tops[1]); rope(tops[0], tops[2]); rope(tops[1], tops[3], 3)
    # the bridge to line Six, seven strands
    g.bridge((C, T, Q - 25), (C, T, 7), 'spruce_planks', 3, 'spruce_fence', 2); g.box(C - 6, G, 0, C + 6, T + 11, 6, HULL); g.box(C - 7, T - 1, 0, C + 7, T, 7, 'black_plate'); g.box(C - 7, T + 11, 0, C + 7, T + 12, 7, 'orange_concrete'); g.arch(C, T + 1, 6, 5, 6, 'orange_concrete', 'south', 3, 'round', 'seal_plate'); g.line((C, T + 20, 3), (C, G, 3), 'line_pipe', r=4)
    for i in range(7): g.line((C - 3 + i, T + 10, 7), (C - 12 + 4 * i, T + 6, Q - 21), 'chain' if i % 2 else 'orange_wool')
    for i in range(7): g.set(C - 9 + 3 * i, T + 1, Q - 20 + abs(i - 3), 'strand')
    for s in (-1, 1): g.set(C + s * 16, T + 1, Q + 4, 'flare_pan'); g.set(C + s * 12, T + 1, Q + 14, 'flare_pan')
    g.mark('boss:ilse', C, T + 1, Q); g.mark('rematch:ilse', C + 17, T + 1, Q + 10); g.mark('point:ilse_seat', C + 7, T + 1, Q - 9); g.mark('point:homefire_deck', C, T + 1, Q + 20); g.mark('npc:birdie', C - 15, T + 1, Q + 12); g.set(C - 16, T + 1, Q + 12, 'barrel'); g.set(C - 16, T + 1, Q + 13, 'orange_shulker_box'); g.set(C + 5, T + 1, Q + 21, 'basket'); g.mark('point:homefire_basket_top', C + 5, T + 1, Q + 21); g.set(C + 5, G + 1, Q + 30, 'basket'); g.mark('point:homefire_basket', C + 5, G + 1, Q + 30); g.box(C + 5, G, Q + 30, C + 5, G, Q + 30, 'stripped_spruce_log'); g.mark('sign:BASKET. Up. Hold on to your hat', C + 7, A, Q + 30)
    # at the foot: the winch yard, more tents, and eleven stones
    g.path([(C, G, 170), (C, G, Q + 26)], mix(('gravel', 2), ('coarse_dirt', 3)), 5)
    for k, (a, x, z) in enumerate(ring_of(C, Q, 64, 17, lambda a: abs(a - 180) < 9)):
        if 8 < x < 162 and 8 < z < 162 and all(hypot(x - t[0], z - t[2]) > 19 for t in tops): dome(g, 6, x, G, z, 5 + k % 2, face(C - x, Q - z), 'chest' if k == 3 else None); g.crates(x + 7, A, z, 3)
    g.mark('npc:sandy', C + 4, A, 156); g.mark('point:homefire_foot', C, A, 158)
    for i in range(11): x, z = C - 34 + (i % 6) * 3, 150 + (i // 6) * 4; g.set(x, A, z, 'stone_brick_wall'); g.set(x, A + 1, z, 'orange_carpet')
    g.mark('sign:ELEVEN. We say their names on Fridays.', C - 26, A, 159); [g.lamp_post(x, A, z, 3, 'spruce_fence') for x, z in ((C - 7, 150), (C + 7, 150), (C - 36, 148), (C + 7, 134), (C - 7, 134))]; [g.tree(x, A, z, 'spruce', 9) for x, z in ((C + 24, 158), (C - 46, 156), (C + 36, 150), (20, 60), (152, 92), (16, 120), (150, 130))]
    meadow(g, A, 460, 14, ('spruce', 'spruce', 'birch'), ('orange_tuft', 'fern', 'short_grass', 'orange_tuft'), ('blotroot_plant', 'orange_tuft'), 'spruce_fence', lambda x, z: abs(x - C) > 7 or z < Q, 10)
    for a in (30, 62, 140, 212, 296, 330): x, z = (round(v) for v in polar(C, Q, 21, a)); g.crates(x, T + 1, z, 4); x, z = (round(v) for v in polar(C, Q, 22, a + 12)); g.box(x, T + 1, z, x, T + 5, z, 'stripped_spruce_log'); g.set(x, T + 6, z, 'lantern'); [g.soft(x + (C - x) * t, T + 6 - 3 * t, z + (Q - 13 - z) * t, wool[int(t * 20) % 5]) for t in (.1, .2, .3, .4)]
    [g.mark('mob:folk_6:2', C + x, y, z) for x, y, z in ((10, A, 140), (-12, T + 1, Q + 8), (12, T + 1, Q - 4))]
    g.rails('-54,49,-3,-54,50,-1 -51,42,-26,-51,42,-24 -50,41,-34,-50,41,-32 -49,42,-22,-49,43,-20 -5,46,-21,5,48,-18 -2,55,16,11,57,20 7,49,-21,19,52,-6 16,52,-4,19,53,7 17,38,21,19,38,22', 'spruce_fence')


# --- the gap in the wall ----------------------------------------------------------------------------------------------
@build('the_gap', size=(91, 70, 49), base=(45, 4, 30))
def the_gap(g):
    G = 4; A = 5; g.box(0, G - 1, 0, 90, G, 48, 'wall_plate'); g.box(4, A, 14, 86, A + 30, 48, 'air'); g.box(0, A, 0, 90, 66, 12, HULL)
    for x in range(3, 90, 12): g.box(x, A, 13, x + 2, 66, 15, 'black_plate'); [g.box(x - 1, y, 13, x + 3, y, 16, 'orange_concrete') for y in (20, 40, 60)]
    for y in (18, 34, 50, 66): g.box(0, y, 13, 90, y + 1, 13, 'black_plate')
    edge = lambda y: 5 + 3 * np.sin(y * .55) + 2 * np.sin(y * 1.7) - y * .06
    g.where(20, A, 0, 70, 58, 16, lambda X, Y, Z: np.abs(X - 45 - 3 * np.sin(Y * .23)) < edge(Y - A) + 1.6, 'black_plate'); g.where(20, A, 0, 70, 58, 16, lambda X, Y, Z: np.abs(X - 45 - 3 * np.sin(Y * .23)) < edge(Y - A), 'air'); g.where(20, A, 0, 70, 58, 1, lambda X, Y, Z: np.abs(X - 45 - 3 * np.sin(Y * .23)) < edge(Y - A), 'chalk_bed'); g.where(20, A, 2, 70, 58, 2, lambda X, Y, Z: (np.abs(X - 45 - 3 * np.sin(Y * .23)) < edge(Y - A) - 1) & ((X + Y) % 5 == 0), 'light_blue_stained_glass')
    [g.light(45, y, 5, 15) for y in range(A + 1, 56, 6)]; g.box(41, G, 2, 49, G, 14, 'chalk_bed'); g.mark('chest:gap', 45, A, 4); g.mark('point:gap', 45, A, 9)
    g.cyl(45, G, 30, 15, 1, 'cast_stone'); g.ring(45, G, 30, 15, 'orange_concrete'); g.mark('boss:old_lesson', 45, A, 26); g.mark('rematch:old_lesson', 56, A, 40)
    g.tower(76, G, 32, 5, 22, 'cast_stone', 'blue_copper', 'cone', trim='black_plate', floor='spruce_planks', door='west'); g.mark('mob:deserter', 68, A, 38); g.mark('chest:chest', 76, A, 34)
    g.table(18, A, 34, 2, 1, 'birch'); g.mark('npc:crane', 20, A, 36); g.set(16, A, 36, 'white_carpet'); [g.set(26 + 3 * i, A, 44, 'birch_stairs[facing=south]') for i in range(6)]; [lamp(g, x, A, z) for x, z in ((12, 42), (34, 44), (58, 44), (82, 44), (30, 18), (60, 18))]
    for x0 in (28, 57):  # somebody has been trying to plaster it over
        for y in range(A, A + 41, 8): g.box(x0, y + 7, 17, x0 + 6, y + 7, 20, 'spruce_planks'); [g.box(x, y, z, x, y + 6, z, 'spruce_fence') for x in (x0, x0 + 6) for z in (17, 20)]; g.set(x0 + 1 + y // 8 % 4, y + 8, 18, ('barrel', 'cauldron', 'lantern', 'white_wool')[y // 8 % 4])
        g.box(x0 + 3, A, 21, x0 + 3, A + 41, 21, 'ladder[facing=south]'); g.box(x0 + 3, A, 20, x0 + 3, A + 41, 20, 'stripped_spruce_log')
    g.mark('chest:trial', 30, A + 40, 18); ridge_tent(g, 14, G, 26, 'white_wool'); g.box(21, A, 40, 21, A + 3, 40, 'spruce_fence'); g.line((21, A + 4, 40), (26, A + 7, 32), 'cut_copper', r=1); g.crates(9, A, 38, 6); g.crates(64, A, 42, 5); g.crates(84, A, 24, 5); g.barrels(36, A, 20, 3)
    for i in range(16): x, z = 4 + (i * 37) % 82, 20 + (i * 23) % 26; (g.rocks(x, A, z, 1.4, HULL) if hypot(x - 45, z - 30) > 18 and g.free(x, A, z) else None)
    for i in range(46): x = i * 2; d = int(3 + 2.5 * sin(i * .9) + 2 * sin(i * 2.3)); g.box(x, G - 1, 49 - max(0, d), x + 1, G, 48, None) if d > 0 else None
    g.rails('-17,40,-13,-11,40,-10 12,40,-13,18,40,-10', 'spruce_fence')


NOTES = ['ONE. Too flat.', 'TWO. Too round.', 'THREE. Rather proud of itself.', 'FOUR. Too wet.', 'FIVE. The same as Four, but on purpose.', None, 'SEVEN. Falls over.', 'EIGHT. Nearly.', 'NINE. Yes. Keep what is under it.']
@build('row_nine', size=(231, 92, 81), base=(115, 4, 40))
def row_nine(g):
    """Eight tries at a hill, one that they kept, and over the hole where the sixth stood the crane that was to put it back."""
    G = 4; A = 5; X = lambda i: 16 + 25 * i; Q = 36; wob = lambda x, z: np.maximum(np.abs(x - 115) / 115, np.abs(z - 40) / 40) + .05 * np.sin(x * .23) + .06 * np.sin(z * .4 + x * .05); GREEN = mix(('moss_block', 5), ('grass_block', 2)); SOIL = mix(('dirt', 2), ('coarse_dirt', 2), ('rooted_dirt', 1))
    g.where(0, A, 0, 230, A + 26, 80, lambda x, y, z: wob(x, z) < .95, 'air'); g.where(0, G - 2, 0, 230, G, 80, lambda x, y, z: wob(x, z) < .95, TURF); g.path([(4, G, 62), (60, G, 60), (130, G, 63), (226, G, 61)], mix(('gravel', 2), ('dirt_path', 3)), 5)
    def mound(x, r, h, p, m=GREEN, z=Q, lean=0): [g.cyl(round(x + lean * y), A + y, z, r * (1 - y / h) ** p, 1, m) for y in range(h)]
    mound(X(0), 11, 3, .3); g.box(X(0) - 1, A + 3, Q, X(0) + 1, A + 3, Q, 'birch_slab')                        # one: too flat
    g.sphere(X(1), A + 13, Q, 11, GREEN); g.cone(X(1), A, Q, 6, 5, 'field_stone', r2=8); g.ring(X(1), A + 13, Q, 12, 'cut_copper'); [g.box(X(1) + 12 * a, A, Q + 12 * b, X(1) + 12 * a, A + 13, Q + 12 * b, 'cut_copper') for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]  # two: too round
    mound(X(2), 10, 12, .5); g.cone(X(2), A + 8, Q, 6, 34, mix(('moss_block', 3), ('field_stone', 2)), r2=2); flag(g, X(2), A + 42, Q, 'flag_1', 9, 6, 4)          # three: rather proud
    for i in (3, 4):                                                                                     # four: too wet. five: on purpose
        mound(X(i), 11, 13 + i, .55); g.cyl(X(i), G, Q + 14, 6, 1, 'water'); g.ring(X(i), G, Q + 14, 7, 'field_stone')
        for a in (-1, 0, 1): [g.set(X(i) + a, A + 13 + i - k - 1, Q + int(11 * (k / (13 + i)) ** 1.8 + .99), 'light_blue_stained_glass' if i == 4 else 'blue_ice') for k in range(13 + i)]
        g.tree(X(i) - 3, A + 11 + i, Q - 2, 'willow', 6)
    x = X(5); g.cyl(x, G, Q, 13, 1, 'coarse_dirt'); g.ring(x, G, Q, 13, 'chalk_bed'); g.mark('boss:sixth_hill', x, A, Q + 3); g.mark('rematch:sixth_hill', x + 10, A, Q + 23); [g.set(x + 2 * k - 2, A, Q + 16, 'birch_stairs[facing=north]') for k in range(3)]
    mound(X(6), 9, 19, .5, lean=.55); [g.line((X(6) + 20, A, Q + b), (X(6) + 11, A + 13, Q + b // 2), 'stripped_oak_log', r=1) for b in (-7, 0, 7)]; g.tree(X(6) + 10, A + 18, Q, 'dead', 6)   # seven: falls over
    mound(X(7), 11, 15, .6); g.box(X(7) + 1, A + 4, Q + 1, X(7) + 13, A + 17, Q + 12, 'air'); g.box(X(7), A, Q, X(7) + 10, A + 3, Q + 10, SOIL); g.box(X(7) + 1, A + 4, Q + 1, X(7) + 3, A + 6, Q + 3, 'birch_planks'); g.tree(X(7) - 3, A + 14, Q - 3, 'birch', 6)   # eight: nearly
    x = X(8) - 2; mound(x, 14, 21, .62); g.tree(x, A + 20, Q, 'oak', 13); g.box(x - 5, A, Q - 5, x + 5, A + 4, Q + 5, 'field_stone'); g.box(x - 4, A, Q - 4, x + 4, A + 3, Q + 4, 'air'); g.box(x, A, Q + 5, x, A + 1, Q + 17, 'air'); g.box(x, A, Q + 10, x, A + 1, Q + 10, 'coarse_dirt')   # nine: yes
    g.set(x - 4, A, Q - 4, 'lantern'); g.set(x + 4, A, Q + 4, 'lantern'); g.floor(x - 4, G, Q - 4, x + 4, Q + 4, 'spruce_planks'); g.table(x - 2, A, Q - 2, 2, 1, 'birch'); g.set(x + 3, A, Q - 3, 'hat_pile'); g.mark('chest:ninth', x + 1, A, Q - 3); g.mark('point:under_nine', x, A, Q)
    # the crane: two legs, a beam, and hill ten, which nobody has decided about
    c = X(5); T = A + 62
    for s in (-1, 1):
        for b in (-1, 1): g.line((c + s * 20, A, Q + b * 15), (c + s * 17, T, Q + b * 5), 'birch_planks', r=1.8); g.cyl(c + s * 20, A, Q + b * 15, 4, 2, 'field_stone')
        for y in range(10, 60, 10): t = y / 62; w = 15 - 10 * t; g.line((c + s * (20 - 3 * t), A + y, Q - w), (c + s * (20 - 3 * t), A + y, Q + w), 'stripped_birch_log', r=.8); g.line((c + s * (20 - 3 * t), A + y, Q - w), (c + s * (20 - 3 * (t + .15)), A + y + 9, Q + w - 1.5), 'stripped_birch_log')
    g.box(c - 32, T, Q - 4, c + 32, T, Q + 4, 'birch_planks'); [g.box(c - 32, T + 1, Q + b, c + 32, T + 3, Q + b, 'stripped_birch_log[axis=x]') for b in (-4, 4)]; g.box(c - 30, T + 2, Q - 4, c + 30, T + 2, Q + 4, None); g.box(c - 31, T + 1, Q - 3, c + 31, T + 6, Q + 3, 'air')
    [g.ring(c + a, T + 5, Q + b, 4, 'cut_copper', t=1, axis='z') for a in (-10, 10) for b in (-4, 4)]; [g.box(c + s * 31, T - 5, Q, c + s * 31, T - 1, Q, 'chain') for s in (-1, 1)]; [g.sphere(c + s * 31, T - 7, Q, 3, 'field_stone') for s in (-1, 1)]
    g.cone(c, A + 24, Q, 1.5, 9, SOIL, r2=10); g.cyl(c, A + 33, Q, 10.6, 2, SOIL); g.cyl(c, A + 35, Q, 10.6, 1, GREEN); [g.cyl(c, A + 36 + k, Q - 2, 7 - 2 * k, 1, GREEN) for k in range(3)]; g.tree(c - 3, A + 38, Q - 4, 'birch', 8); [g.box(c + 8 * a, A + 36, Q + 3 * b, c + 8 * a, T - 1, Q + 3 * b, 'chain') for a in (-1, 1) for b in (-1, 1)]; [g.box(c + a, A + 20 - a % 3, Q + b, c + a, A + 27, Q + b, 'hanging_roots' if a % 2 else 'chain') for a, b in ((-3, 2), (2, -3), (4, 3), (-5, -2))]
    g.box(c - 6, A + 26, Q + 11, c + 6, A + 34, Q + 11, 'white_door_board')
    for k, row in enumerate(('.#..###..##.', '##..#.#.#..#', '.#..#.#....#', '.#..#.#...#.', '.#..#.#.....', '###.###...#.')): [g.set(c - 6 + n, A + 33 - k, Q + 12, 'black_concrete') for n, ch in enumerate(row) if ch == '#']
    lx = c + 23; g.box(lx, A, Q, lx, T, Q, 'stripped_birch_log'); g.box(lx + 1, A, Q, lx + 1, T, Q, 'ladder[facing=east]'); g.box(lx + 1, T, Q, lx + 1, T + 2, Q, 'air'); g.box(c + 5, A + 36, Q + 4, c + 5, T + 1, Q + 4, 'stripped_birch_log'); g.box(c + 5, A + 36, Q + 3, c + 5, T + 1, Q + 3, 'ladder[facing=north]')
    g.mark('chest:ladder', c - 6, A + 36, Q + 4); g.mark('point:hill_ten', c + 2, A + 36, Q + 5); g.mark('sign:TEN. Undecided. Please do not lean on it', c + 7, A + 36, Q + 3); g.set(c + 25, T + 4, Q - 4, 'line_lamp'); g.set(c - 25, T + 4, Q - 4, 'line_lamp')
    for i in range(9):
        g.box(X(i), A, 57, X(i), A + 1, 57, 'sample_stone')
        if i == 0: g.mark('point:first_stone', X(i), A, 59)
        if NOTES[i]: g.mark('sign:' + NOTES[i], X(i), A, 58)
    meadow(g, A, 520, 17, ('birch', 'oak'), ('poppy', 'dandelion', 'short_grass', 'oxeye_daisy'), ('waitwheat_plant', 'poppy'), 'birch_fence', lambda a, b: abs(b - 62) > 4 and hypot(a - c, b - Q) > 17, 6); [g.lamp_post(a, A, 66, 3, 'birch_fence') for a in (28, 78, 128, 178, 214)]
    g.rails('-6,63,-7,-6,63,-1 58,63,-7,58,63,-1', 'birch_fence')


# --- anywhere ---------------------------------------------------------------------------------------------------------
@build('line_post', size=(41, 44, 21), base=(20, 1, 10))
def line_post(g):
    for x in (6, 34): g.cyl(x, 0, 10, 4, 2, 'cast_stone'); g.cyl(x, 2, 10, 2, 22, 'cast_stone'); g.ring(x, 12, 10, 3, 'black_plate')
    g.line((0, 27, 10), (40, 27, 10), 'line_pipe', r=4); [g.line((x, 27, 10), (x + 1, 27, 10), m, r=5) for x, m in ((3, 'black_plate'), (13, 'orange_concrete'), (27, 'black_plate'), (37, 'black_plate'))]
    g.box(17, 32, 7, 23, 32, 13, 'spruce_planks'); g.railing([(17, 33, 7), (23, 33, 7), (23, 33, 13), (17, 33, 13)], 'spruce_fence'); g.box(23, 33, 10, 23, 33, 10, 'air'); g.gable(17, 36, 7, 23, 13, 'orange_canvas', 'x'); [g.box(x, 33, z, x, 35, z, 'spruce_log') for x in (17, 23) for z in (7, 13)]
    g.box(24, 1, 10, 24, 32, 10, 'spruce_log'); g.ladder(25, 2, 10, 31, 'east'); g.box(24, 33, 10, 24, 34, 10, 'air'); g.set(20, 34, 10, 'lantern'); g.set(18, 33, 8, 'speaking_tube'); g.mark('chest:chest', 22, 33, 12); g.set(18, 33, 11, 'post_flag'); g.box(20, 37, 10, 20, 43, 10, 'stripped_oak_log'); g.box(21, 40, 10, 25, 42, 10, 'white_wool')
    g.floor(9, 1, 4, 31, 16, GRAVEL); [g.set(x, 2, z, 'sandbags') for x in range(11, 30) for z in (4, 16) if x % 7]; g.crates(28, 2, 7, 4); g.box(13, 2, 13, 15, 2, 15, 'spruce_planks'); g.mark('sign:LINE POST. Whoever hangs the flag may use the tube', 23, 2, 13)
    g.box(40, 32, 8, 40, 32, 12, 'black_plate_wall')  # g.rail sees no drop at the edge of the plan


@build('trial_gate', size=(17, 16, 25), base=(8, 4, 12))
def trial_gate(g):
    g.box(1, 3, 1, 15, 4, 23, 'cast_stone'); g.box(1, 5, 1, 15, 12, 23, 'air')
    for z in (2, 22): g.box(1, 5, z, 15, 11, z, 'fort_brick'); g.arch(8, 5, z, 3, 4, 'cast_stone', 'south', 1); g.box(3, 11, z, 13, 11, z, 'sample_stone')
    g.box(1, 0, 6, 15, 4, 18, 'cast_stone'); g.box(2, 1, 7, 14, 4, 17, 'air'); g.box(2, 1, 7, 14, 2, 17, 'water')  # a wrong step only gets you wet
    for z in range(7, 18):
        for x in (4, 8, 12):
            if x == 8 + 4 * round(sin(z * 1.1)) or z % 4 == 3: g.set(x, 4, z, 'second_step')
    g.box(14, 1, 17, 14, 4, 17, 'ladder[facing=west]')
    for x in (2, 14): g.set(x, 5, 3, 'line_lamp'); g.set(x, 5, 21, 'line_lamp')
    g.mark('chest:trial', 12, 5, 3); g.mark('sign:Everything here holds the second time.', 5, 5, 21)


@build('numbered_hill', size=(23, 16, 23), base=(11, 5, 11))
def numbered_hill(g):
    for y in range(8): g.cyl(11, 5 + y, 11, 10.5 * (1 - y / 8.5) ** .6, 1, 'grass_block' if y > 5 else TURF)
    g.box(7, 1, 7, 15, 5, 15, 'field_stone'); g.box(8, 2, 8, 14, 4, 14, 'air'); g.stairs(11, 2, 15, 4, 'field_stone', 'south', 1); g.box(11, 2, 15, 11, 9, 21, None); g.box(11, 6, 19, 11, 8, 22, 'air'); g.shelf(11, 2, 8, 5, 2, 'south', 'barrel'); g.set(8, 2, 14, 'lantern'); g.mark('chest:chest', 13, 2, 10); g.box(11, 13, 11, 11, 14, 11, 'sample_stone')


@build('deserters_camp', size=(27, 14, 27), base=(13, 1, 13))
def deserters_camp(g):
    g.cyl(13, 1, 13, 11, 1, mix(('coarse_dirt', 4), ('grass_block', 2))); g.cyl(13, 2, 13, 11, 8, 'air'); g.set(13, 2, 13, 'campfire'); [g.set(13 + i, 2, 13 + j, 'spruce_log[axis=%s]' % a) for i, j, a in ((3, 0, 'z'), (-3, 0, 'z'), (0, 3, 'x'))]
    for x, z, m in ((6, 7, 'orange_canvas'), (20, 7, 'red_wool'), (6, 20, 'light_blue_wool'), (20, 20, 'gray_wool')): g.gable(x - 2, 2, z - 2, x + 2, z + 2, m, 'z', 1, 0); g.box(x, 2, z - 2, x, 2, z + 2, 'air'); g.box(x, 3, z - 2, x, 3, z + 2, 'air'); g.set(x, 2, z, 'white_carpet')
    g.set(16, 2, 9, 'hat_pile'); g.crates(10, 2, 8, 4); g.mark('mob:deserter', 13, 2, 16); g.mark('chest:chest', 13, 2, 6); flag(g, 13, 2, 4, 'white_wool', 8, 4, 3)


@build('failed_bridge', size=(15, 22, 47), base=(7, 6, 23))
def failed_bridge(g):
    g.box(1, 1, 8, 13, 6, 38, 'air'); g.box(1, 0, 8, 13, 0, 38, 'water'); g.box(1, 0, 7, 13, 5, 7, 'yard_rock'); g.box(1, 0, 39, 13, 5, 39, 'yard_rock'); g.box(1, 5, 1, 13, 6, 6, TURF); g.box(1, 5, 40, 13, 6, 46, TURF)
    for i, (x, m) in enumerate(((3, 'field_stone'), (7, 'orange_canvas'), (11, 'black_plate'))):
        g.box(x - 1, 6, 7, x + 1, 6, 39, 'spruce_planks' if i != 1 else 'second_step'); g.box(x, 7, 6, x, 9, 6, m); g.set(x, 10, 6, 'line_lamp')
        if i != 1: g.box(x - 1, 6, 18 + 6 * (i > 0), x + 1, 6, 24 + 6 * (i > 0), 'air')
    g.box(13, 1, 8, 13, 6, 8, 'ladder[facing=south]'); g.set(13, 0, 8, 'yard_rock'); g.mark('chest:trial', 7, 7, 43); g.mark('sign:Left: failed. Right: failed. Middle: fails once.', 4, 7, 4)


@build('lone_grave', size=(11, 10, 11), base=(5, 2, 5))
def lone_grave(g):
    g.cyl(5, 2, 5, 4, 1, TURF); g.box(4, 2, 4, 6, 2, 7, 'coarse_dirt'); g.box(4, 3, 3, 6, 4, 3, 'field_stone'); g.set(5, 5, 3, 'hat_pile'); g.set(3, 3, 6, 'cornflower'); g.set(7, 3, 5, 'lantern'); g.tree(8, 3, 8, 'birch', 5); g.mark('chest:chest', 8, 3, 3)


# --- small things for the ground ----------------------------------------------------------------------------------------
def pf(id, size, draw):
    f = prefab(id, size=size)(lambda g: draw(g))
    return f


def ball(g, x, y, z, r, m): g.sphere(x, y, z, r, m)
pf('sample_post', (3, 5, 3), lambda g: (g.box(1, 1, 1, 1, 2, 1, 'sample_stone'), g.set(1, 3, 1, 'cast_stone_slab')))
pf('pipe_stump', (9, 8, 9), lambda g: (g.tube(4, 1, 4, 3, 4, 'line_pipe'), g.ring(4, 4, 4, 4, 'black_plate'), g.set(4, 1, 4, 'poppy'), g.set(3, 1, 4, 'fern')))
pf('chalk_figure', (9, 1, 9), lambda g: (g.ring(4, 0, 4, 4, 'chalk_bed'), g.line((1, 0, 4), (7, 0, 4), 'light_blue_concrete'), g.line((4, 0, 1), (4, 0, 7), 'light_blue_concrete')))
pf('wall_rib', (7, 24, 5), lambda g: (g.box(2, 0, 1, 4, 20, 3, 'black_plate'), [g.box(1, y, 0, 5, y, 4, 'orange_concrete') for y in (4, 12, 20)], g.set(3, 21, 2, 'line_lamp')))
pf('rivet_stud', (3, 3, 3), lambda g: (g.box(0, 1, 0, 2, 1, 2, 'black_plate_slab'), g.set(1, 1, 1, 'black_plate')))
pf('sky_seam', (5, 34, 5), lambda g: [g.box(2 + (y // 4) % 2, y, 2, 2 + (y // 4) % 2, y, 2, 'light_blue_stained_glass' if y % 3 else 'line_lamp') for y in range(1, 33)])
pf('wind_pine', (13, 16, 9), lambda g: (g.line((3, 1, 4), (6, 12, 4), 'spruce_log'), [g.sphere(6 + k, 5 + 3 * k, 4, 3.3 - .6 * k, 'spruce_leaves[persistent=true]', squash=.45) for k in range(4)], g.line((3, 1, 4), (6, 12, 4), 'spruce_log')))
pf('rope_cairn', (5, 9, 5), lambda g: (g.cone(2, 1, 2, 2, 3, STONES), g.box(2, 4, 2, 2, 7, 2, 'spruce_fence'), g.set(3, 7, 2, 'orange_wool'), g.set(4, 6, 2, 'orange_wool')))
pf('boulder_heap', (9, 6, 9), lambda g: g.rocks(4, 1, 4, 3))
pf('failed_ladder', (5, 18, 5), lambda g: (g.box(2, 1, 2, 2, 14, 2, 'spruce_log'), g.ladder(3, 1, 2, 14, 'east'), g.box(1, 15, 1, 3, 15, 3, 'spruce_slab'), g.set(1, 16, 1, 'orange_carpet')))
pf('spoil_heap', (17, 11, 17), lambda g: (g.cone(8, 0, 8, 8, 8, SLAG), g.where(0, 0, 0, 16, 10, 16, lambda X, Y, Z: (np.hypot(X - 8, Z - 8) < 8 - Y) & ((X * 2 + Y * 3) % 9 < 2), 'grass_block[snowy=false]'), g.set(8, 8, 8, 'dead_bush')))
pf('side_cliff', (23, 13, 13), lambda g: [g.box(1 + k, 1 + k // 3, 2 + j, 21 - j, 1 + k // 3 + 1, 3 + j, ('dirt', 'yard_rock', 'yard_deep')[min(2, j // 3)] if k % 5 else 'grass_block') for j in range(8) for k in range(0, 21, 2)])
pf('rail_scrap', (11, 5, 7), lambda g: (g.box(1, 1, 3, 9, 1, 3, 'rail[shape=east_west]'), g.box(5, 1, 1, 7, 2, 2, 'black_plate'), g.set(6, 3, 1, 'coal_block'), g.set(5, 1, 5, 'clinker')))
pf('allotment', (11, 6, 11), lambda g: (g.garden(1, 0, 1, 9, 9, ('waitwheat_plant', 'waitwheat_plant', 'blotroot_plant', 'poppy'), 'dirt', density=.75), g.box(1, 0, 5, 9, 1, 5, 'air'), g.box(1, 0, 5, 9, 0, 5, 'gravel'), g.box(9, 1, 9, 9, 3, 9, 'oak_fence'), g.set(9, 4, 9, 'carved_pumpkin')))
pf('shed', (7, 8, 7), lambda g: (g.hollow(1, 0, 1, 5, 3, 5, 'cast_stone', floor='gravel'), g.door(3, 1, 5, 'oak'), g.gable(1, 4, 1, 5, 5, 'oak_planks', 'x', 1, 1, 'red_concrete'), g.set(2, 1, 2, 'barrel'), g.set(4, 1, 2, 'lantern')))
pf('washing_line', (11, 6, 3), lambda g: (g.box(1, 1, 1, 1, 4, 1, 'oak_fence'), g.box(9, 1, 1, 9, 4, 1, 'oak_fence'), [g.set(x, 4, 1, 'chain[axis=x]') for x in range(2, 9)], [g.set(x, 3, 1, c + '_wall_banner[facing=south]') for x, c in ((3, 'gray'), (5, 'red'), (7, 'gray'))]))
pf('numbered_bench', (5, 4, 3), lambda g: (g.box(1, 1, 1, 3, 1, 1, 'oak_stairs[facing=north]'), g.set(4, 1, 1, 'sample_stone'), g.set(4, 2, 1, 'lantern')))
pf('dry_wall', (15, 5, 5), lambda g: (g.box(1, 1, 2, 12, 1, 2, STONES), g.box(2, 2, 2, 8, 2, 2, STONES), g.set(12, 2, 2, 'field_stone_slab'), g.set(13, 1, 3, 'cobblestone'), g.set(14, 1, 1, 'field_stone')))
pf('hay_rick', (7, 9, 7), lambda g: (g.cyl(3, 1, 3, 2, 3, 'hay_block'), g.cone(3, 4, 3, 3, 3, 'hay_block'), g.set(3, 7, 3, 'oak_fence')))
pf('tidy_oak', (9, 12, 9), lambda g: (g.box(4, 1, 4, 4, 5, 4, 'oak_log'), g.box(2, 5, 2, 6, 9, 6, 'oak_leaves[persistent=true]'), g.box(4, 5, 4, 4, 7, 4, 'oak_log')))
pf('empty_chair', (3, 3, 3), lambda g: (g.set(1, 1, 1, 'birch_stairs[facing=north]'), g.set(2, 1, 1, 'poppy')))
pf('misfit_inside', (11, 15, 11), lambda g: (g.tube(5, 1, 5, 3, 9, 'oak_log', t=1, inside='oak_leaves[persistent=true]'), g.box(5, 1, 2, 5, 3, 2, 'oak_leaves[persistent=true]'), g.ring(5, 10, 5, 4, 'oak_log'), g.sphere(5, 10, 5, 2, 'azalea_leaves[persistent=true]')))
pf('misfit_down', (13, 18, 13), lambda g: (g.box(4, 1, 5, 4, 13, 7, 'yard_rock'), g.box(4, 13, 4, 9, 14, 8, 'yard_rock'), g.sphere(3, 1, 6, 2.6, 'yard_rock'), g.box(8, 7, 6, 8, 12, 6, 'birch_log'), g.sphere(8, 5, 6, 3, 'birch_leaves[persistent=true]')))
pf('misfit_square', (9, 13, 9), lambda g: (g.box(4, 1, 4, 4, 6, 4, 'dark_oak_log'), g.box(1, 5, 1, 7, 7, 7, 'azalea_leaves[persistent=true]'), g.box(2, 9, 2, 6, 10, 6, 'flowering_azalea_leaves[persistent=true]'), g.box(4, 5, 4, 4, 9, 4, 'dark_oak_log')))
pf('misfit_stripe', (11, 17, 11), lambda g: ([g.set(5, y, 5, 'birch_log' if y % 2 else 'dark_oak_log') for y in range(1, 13)], [g.cyl(5, 5 + 2 * k, 5, 4 - .6 * k, 1, ('light_blue_wool', 'spruce_leaves[persistent=true]')[k % 2]) for k in range(5)], g.set(5, 14, 5, 'spruce_leaves[persistent=true]')))
pf('wrong_sign', (5, 7, 5), lambda g: sign_post(g, 2, 1, 2))
pf('clipped_poplar', (5, 14, 5), lambda g: (g.box(2, 1, 2, 2, 4, 2, 'oak_log'), g.cyl(2, 3, 2, 1.5, 8, 'oak_leaves[persistent=true]'), g.set(2, 11, 2, 'oak_leaves[persistent=true]')))
pf('stake_row', (13, 4, 5), lambda g: [(g.line((x, 1, 3), (x, 3, 1), 'stripped_oak_log')) for x in range(1, 12, 2)])
pf('dud_cannon', (7, 5, 9), lambda g: (g.box(2, 1, 3, 4, 1, 6, 'dark_oak_planks'), g.line((3, 2, 6), (3, 3, 1), 'black_plate'), g.set(1, 1, 4, 'dark_oak_trapdoor[open=true,facing=west]'), g.set(5, 1, 4, 'dark_oak_trapdoor[open=true,facing=east]'), g.set(5, 1, 7, 'cobblestone_wall')))
pf('target_stand', (5, 6, 3), lambda g: (g.box(2, 1, 1, 2, 2, 1, 'oak_fence'), g.box(1, 3, 1, 3, 4, 1, 'hay_block'), g.set(2, 3, 1, 'target')))

# --- the front line, three hundred years on ---------------------------------------------------------------------------
IVY = mix(('spruce_planks', 4), ('moss_block', 2), ('oak_leaves[persistent=true]', 1))
@build('long_field', size=(181, 116, 101), base=(90, 8, 50))
def long_field(g):
    """Two trench lines that forgot what about, and in between everything that was once pushed towards the other side."""
    G, A = 8, 9; rng = np.random.default_rng(9); Xs, Zs = np.meshgrid(np.arange(181), np.arange(101), indexing='ij'); rim = np.maximum(np.abs(Xs - 90) / 90, np.abs(Zs - 50) / 50) + .06 * np.sin(Xs * .19) + .05 * np.sin(Zs * .31)
    inn = lambda X, Q: rim[np.broadcast_to(X, np.broadcast_shapes(X.shape, Q.shape)).astype(int), np.broadcast_to(Q, np.broadcast_shapes(X.shape, Q.shape)).astype(int)] < .95
    g.where(0, A, 0, 180, A + 12, 100, lambda X, Y, Q: inn(X, Q), 'air'); g.where(0, G - 2, 0, 180, G, 100, lambda X, Y, Q: inn(X, Q), mix(('grass_block', 8), ('coarse_dirt', 1), ('moss_block', 1)))
    for z0, s, wall in ((24, 1, 'field_stone'), (76, -1, 'fort_brick')):  # the trenches: zigzag, boarded, and full of beans
        pts = [(4 + 14 * i, z0 + (5 if i % 2 else 0)) for i in range(13)]
        for (x0, zz0), (x1, zz1) in zip(pts, pts[1:]):
            for q, y0, y1, m in ((3, G - 4, G, 'spruce_planks'), (2, G - 3, A + 3, 'air')): [g.box(x - q if False else x, y0, zz0 + (zz1 - zz0) * (x - x0) / 14 - q, x, y1, zz0 + (zz1 - zz0) * (x - x0) / 14 + q, m) for x in range(x0, x1 + 1)]
            for x in range(x0, x1 + 1): z = round(zz0 + (zz1 - zz0) * (x - x0) / 14); g.set(x, A, z + s * 4, 'sandbags'); g.set(x, G - 3, z - s * 2, 'dirt'); g.set(x, G - 2, z - s * 2, ('waitwheat_plant', 'poppy', 'blotroot_plant', 'sweet_berry_bush[age=2]')[x // 5 % 4]); (g.set(x, A + 1, z + s * 4, 'sandbags_slab') if x % 6 < 3 else None); (g.set(x, G - 3, z + s * 2, 'lantern') if x % 13 == 0 else None)
            x = x0 + 7; z = round((zz0 + zz1) / 2); g.stairs(x, G - 3, z - s * 2, 4, 'spruce_planks', 'north' if s > 0 else 'south', 2)
        for x in range(39, 150, 27): g.hollow(x - 4, G - 5, z0 - s * 12, x + 4, G, z0 - s * 5, 'spruce_planks', floor='spruce_planks'); g.box(x, G - 3, z0 - s * 6, x + 1, G - 2, z0 + s * 4, 'air'); g.bed(x - 3, G - 4, z0 - s * 11, 'east', 'gray', 'spruce', side=False) ; g.set(x + 3, G - 4, z0 - s * 10, 'barrel'); g.hanging_lamp(x, G, z0 - s * 8, 1); g.box(x - 4, A, z0 - s * 12, x + 4, A, z0 - s * 5, TURF)
        g.mark('chest:chest', 39, G - 4, z0 - s * 10); g.mark('chest:trial', 147, G - 4, z0 - s * 10)
    for i in range(14):  # shell holes that became ponds
        x, z, r = 14 + rng.random() * 152, 38 + rng.random() * 24, 2.5 + rng.random() * 3; g.sphere(x, G + 1, z, r, 'air', squash=.6); g.cyl(round(x), G - 2, round(z), r * .8, 1, 'water'); g.set(x, G - 1, z, 'lily_pad'); [grow(g, x + r * cos(a), A, z + r * sin(a), 'fern') for a in range(6)]
    # the First's battering ram never moved; the Third's siege tower did, once
    tx, tz = 46, 50
    for k in range(5): h = 9 * k; r = 9 - k; g.box(tx - r, A + 2 + h, tz - r, tx + r, A + 2 + h, tz + r, IVY); [g.box(tx + a * r, A + 2 + h, tz + b * r, tx + a * r, A + 10 + h, tz + b * r, 'dark_oak_log') for a in (-1, 1) for b in (-1, 1)]; g.where(tx - r, A + 3 + h, tz - r, tx + r, A + 10 + h, tz + r, lambda X, Y, Q: ((np.abs(X - tx) == r) | (np.abs(Q - tz) == r)) & (np.abs(Q - tz) < r) & ((X * 3 + Y * 5 + Q * 7) % 11 < 7) & (np.abs(X - tx) + 0 * Y > -1), IVY)
    g.box(tx - 5, A + 47, tz - 5, tx + 5, A + 47, tz + 5, 'dark_oak_planks'); g.battlement(tx - 5, A + 48, tz - 5, tx + 5, tz + 5, 'dark_oak_planks'); g.box(tx, A, tz, tx, A + 48, tz, 'dark_oak_log'); g.box(tx + 1, A, tz, tx + 1, A + 48, tz, 'ladder[facing=east]'); [g.set(tx + 2, A + 2 + 9 * k, tz, 'air') for k in range(1, 5)]; g.tree(tx - 2, A + 48, tz - 2, 'oak', 10); g.mark('chest:siege', tx + 3, A + 48, tz + 3); g.mark('point:siege_top', tx + 2, A + 48, tz)
    for a in (-1, 1):
        for b in (-1, 1): g.ring(tx + 7 * a, A + 2, tz + 10 * b, 4, 'dark_oak_planks', t=2, axis='z'); g.set(tx + 7 * a, A + 2, tz + 10 * b, 'black_plate')
    g.box(tx + 6, A + 30, tz - 2, tx + 18, A + 30, tz + 2, IVY)
    # the Last Word: the largest gun anybody ever built. They could not agree on who would say fire
    x, z = 96, 50; m = (134, A + 72); u = (38 / 82, 72 / 82); at = lambda t: (x + u[0] * t, A + 2 + u[1] * t)
    g.cyl(x, G, z, 15, 1, STONES); g.ring(x, G, z, 15, 'fort_brick', t=2)
    for t in (3, 22, 40, 58, 77, 78): q = at(t); g.sphere(q[0], q[1], z, 9.6 - t * .03, 'cut_copper')
    for t in np.arange(0, 80, .5): q = at(t); g.sphere(q[0], q[1], z, 8.4 - t * .03, mix(('black_plate', 6), ('oxidized_copper', 1)))
    for t in np.arange(9, 86, .5): q = at(t); g.sphere(q[0], q[1], z, 4.8, 'air')
    for s in (-1, 1): g.ring(x + 2, A + 11, z + s * 11, 11, 'dark_oak_planks', t=2, axis='z'); g.ring(x + 2, A + 11, z + s * 12, 11, 'black_plate', t=1, axis='z'); g.sphere(x + 2, A + 11, z + s * 11, 2.4, 'cut_copper'); [g.line((x + 2, A + 11, z + s * 11), (x + 2 + 10 * cos(radians(a)), A + 11 + 10 * sin(radians(a)), z + s * 11), 'dark_oak_log', r=.8) for a in range(0, 360, 45)]
    for t in np.arange(0, 78, .4): q = at(t); X_, y = round(q[0]), round(q[1]); [(g.set(X_ + k, y, z + 3, 'black_plate'), g.set(X_ + k, y, z + 2, 'ladder[facing=north]')) for k in (-1, 0, 1)]
    q = at(76); g.cyl(round(q[0]), round(q[1]) - 1, z, 4, 1, 'spruce_planks'); [g.set(round(q[0]) + k, round(q[1]) - 1, z + 2, 'ladder[facing=north]') for k in (-1, 0, 1)]; g.mark('chest:siege', round(q[0]) - 2, round(q[1]), z - 2); g.mark('point:last_word', round(q[0]), round(q[1]), z); g.tree(round(q[0]) + 3, round(q[1]), z - 1, 'oak', 17); g.set(round(q[0]) - 3, round(q[1]), z + 1, 'bee_nest[honey_level=5,facing=west]')
    g.box(x - 9, A, z - 2, x - 1, A + 4, z + 2, 'air'); g.arch(x - 9, A, z, 5, 5, 'cut_copper', 'west', 2); g.box(x - 8, G, z - 2, x + 2, G, z + 2, 'spruce_planks'); g.box(x, A, z + 3, x, A + 11, z + 3, 'black_plate'); g.box(x, A, z + 2, x, A + 11, z + 2, 'ladder[facing=north]')
    g.mark('sign:THE LAST WORD. To be fired once everybody agrees who says it', x - 12, A, z + 4); flag(g, x - 14, A, z - 8, 'flag_1', 14); flag(g, x - 14, A, z + 8, 'flag_3', 14, d=-1); g.crates(x - 14, A, z - 4, 5)
    # the Fourth's walking engine, which walked eleven steps
    x, z = 144, 48; g.box(x - 9, A + 15, z - 6, x + 9, A + 26, z + 6, STEEL); g.box(x - 8, A + 16, z - 5, x + 8, A + 25, z + 5, 'air'); g.box(x - 10, A + 20, z - 7, x + 10, A + 20, z + 7, 'orange_concrete'); g.box(x - 9, A + 15, z - 6, x + 9, A + 15, z + 6, 'black_plate'); g.box(x - 9, A + 27, z - 6, x + 9, A + 27, z + 6, TURF); g.tree(x - 4, A + 28, z, 'oak', 8); g.sphere(x + 12, A + 22, z, 5, STEEL); g.sphere(x + 16, A + 23, z - 2, 1.4, 'line_lamp'); g.sphere(x + 16, A + 23, z + 2, 1.4, 'line_lamp'); stack(g, x - 6, A + 27, z - 4, 1.5, 9, 'black_plate')
    for a, b, f in ((-7, -8, -6), (7, -8, 5), (-7, 8, 4), (7, 8, -5)): g.line((x + a, A + 16, z + b), (x + a + f, A + 9, z + b * 1.3), 'black_plate', r=1.6); g.line((x + a + f, A + 9, z + b * 1.3), (x + a, A, z + b * 1.3), 'black_plate', r=1.4); g.box(x + a - 2, G, z + b * 1.3 - 2, x + a + 2, A, z + b * 1.3 + 2, 'black_plate')
    g.cyl(x - 11, G - 2, z, 3, 3, STONES); g.cyl(x - 11, A, z, 3, 3, 'air'); g.box(x - 9, A, z, x - 9, A + 14, z, 'black_plate'); g.box(x - 9, A + 16, z - 1, x - 9, A + 18, z + 1, 'air'); g.ladder(x - 10, A, z, 16, 'west'); g.set(x + 7, A + 16, z, 'spruce_stairs[facing=east]'); g.mark('chest:siege', x + 6, A + 16, z + 4); g.mark('mob:rivetjack', x, A + 16, z); g.hanging_lamp(x, A + 25, z, 2, 'line_lamp'); g.mark('sign:Eleven steps. Twelve were promised', x - 12, A, z + 2)
    for k in range(11): g.floor(x - 26 - 6 * (k // 2), G, z - 9 + 16 * (k % 2), x - 23 - 6 * (k // 2), z - 6 + 16 * (k % 2), 'water', border='coarse_dirt') if x - 26 - 6 * (k // 2) > 110 else None
    # the middle: a table for two, laid every year on the same day
    g.cyl(74, G, 50, 5, 1, 'cast_stone'); g.table(73, A, 50, 3, 1, 'birch'); flag(g, 69, A, 47, 'flag_1', 12); flag(g, 79, A, 47, 'flag_3', 12); g.mark('sign:Here they stopped, for cake', 74, A, 53); g.mark('point:long_table', 74, A, 48)
    meadow(g, A, 620, 15, ('oak', 'birch', 'dead', 'oak'), ('poppy', 'poppy', 'short_grass', 'fern', 'cornflower'), ('poppy', 'waitwheat_plant', 'blotroot_plant'), 'spruce_fence')
    g.mark('mob:deserter', 60, A, 60); g.mark('mob:scarecut', 118, A, 40); g.mark('mob:swatch_sheep:4', 86, A, 62)
    g.rails('-50,21,7,-46,21,7 -49,30,-6,-47,30,-6 -49,30,6,-45,30,6 -48,12,8,-39,12,8 -47,12,-8,-37,12,-8 -44,39,-5,-40,39,-5 -43,21,-7,-38,21,-7 -42,12,-1,-41,12,1 -42,30,-6,-40,30,-6 37,69,-4,40,69,-1', 'spruce_fence')


# --- the Six Disciplines ----------------------------------------------------------------------------------------------
@build('six_disciplines', size=(125, 58, 125), base=(62, 6, 62))
def six_disciplines(g):
    """A round ground with six stands. Every people sits as far from the others as a circle allows."""
    G, A, C = 6, 7, 62; ground(g, C, G, C, 60, TURF, 16); g.cyl(C, G, C, 33, 1, 'sand'); g.ring(C, G, C, 33, 'cast_stone', t=2); g.ring(C, G, C, 20, 'chalk_bed'); g.cyl(C, G, C, 5, 1, 'fort_brick')
    th = lambda X, Q: np.degrees(np.arctan2(X - C, C - Q)) % 360
    for n in range(1, 7):
        a = 60 * n - 60 + 30; band = lambda X, Q: np.abs((th(X, Q) - a + 180) % 360 - 180)
        for k in range(9): g.where(0, A, 0, 124, A + k, 124, lambda X, Y, Q: (band(X, Q) < 23) & (np.hypot(X - C, Q - C) > 36 + 2 * k) & (np.hypot(X - C, Q - C) < 57), KIT[n]['base'] if n != 6 else 'spruce_planks'); g.where(0, A + k, 0, 124, A + k, 124, lambda X, Y, Q: (band(X, Q) < 22) & (np.hypot(X - C, Q - C) > 36 + 2 * k) & (np.hypot(X - C, Q - C) < 37.3 + 2 * k), f'flag_{n}')
        g.where(0, A + 9, 0, 124, A + 18, 124, lambda X, Y, Q: (band(X, Q) < 23) & (np.hypot(X - C, Q - C) > 54) & (np.hypot(X - C, Q - C) < 57), {1: STONES, 2: 'calcite', 3: 'fort_brick', 4: 'black_plate', 5: 'cast_stone', 6: 'orange_canvas'}[n])
        g.where(0, A + 19, 0, 124, A + 22, 124, lambda X, Y, Q: (band(X, Q) < 24) & (np.hypot(X - C, Q - C) > 44) & (np.hypot(X - C, Q - C) < 58) & (Y == A + 19 + (np.hypot(X - C, Q - C) - 44) // 5), {1: 'slate_tiles', 2: 'blue_copper', 3: 'dark_oak_planks', 4: 'corrugated', 5: 'cast_stone', 6: 'orange_canvas'}[n])
        for d in (-21, -7, 7, 21): x, z = polar(C, C, 46, a + d); g.box(x, A + 5, z, x, A + 18, z, 'black_plate_wall')
        for d in (-23, 23): x, z = polar(C, C, 57, a + d); x, z = round(x), round(z); g.tower(x, G, z, 3, 26, {1: 'field_stone', 2: 'calcite', 3: 'fort_brick', 4: 'black_plate', 5: 'cast_stone', 6: 'stripped_spruce_wood'}[n], {1: 'slate_tiles', 2: 'blue_copper', 3: 'dark_oak_planks', 4: 'fort_brick', 5: 'cast_stone', 6: 'orange_canvas'}[n], 'cone', floors=9, stair=False, door=None) if d < 0 else flag(g, x, A, z, f'flag_{n}', 34, 7, 5)
        x, z = polar(C, C, 28, a); g.mark(f'point:discipline_{n}', round(x), A, round(z)); g.mark(f'mob:folk_{n}:3', *(int(round(v)) for v in (polar(C, C, 41, a)[0], A + 3, polar(C, C, 41, a)[1])))
        x, z = polar(C, C, 34, a); x, z = round(x), round(z)
        if n == 1: g.box(x - 1, A, z - 1, x + 1, A + 2, z + 1, 'white_door_board')
        elif n == 2: g.set(x, A, z, 'lectern')
        elif n == 3: [g.box(x + i, A, z + i, x + i, A + 1, z + i, 'target') for i in (-2, 0, 2)]
        elif n == 4: g.set(x, A, z, 'anvil')
        elif n == 5: g.crates(x, A, z, 5)
        else: g.box(x, A, z, x, A + 12, z, 'stripped_spruce_log'); g.set(x, A + 13, z, 'flag_6')
    for a in range(0, 360, 60):
        x, z = polar(C, C, 47, a); g.path([(polar(C, C, 34, a)[0], G, polar(C, C, 34, a)[1]), (polar(C, C, 60, a)[0], G, polar(C, C, 60, a)[1])], GRAVEL, 5); [lamp(g, round(polar(C, C, r, a + q)[0]), A, round(polar(C, C, r, a + q)[1]), 4) for r in (36, 57) for q in (-4, 4)]
    meadow(g, A, 260, 16, ('birch', 'oak'), ('short_grass', 'dandelion', 'oxeye_daisy'), ('poppy', 'dandelion'), 'cast_stone_wall')
    g.cyl(C, A, C, 2, 1, 'cast_stone'); g.set(C, A + 1, C, 'games_bell'); g.mark('point:disciplines', C, A, C + 4); g.mark('npc:colin', C + 4, A, C + 3); g.mark('sign:SIX DISCIPLINES. Ring the bell. Bring everything you have got', C - 3, A, C + 3); g.mark('chest:trial', C - 4, A, C - 3)
    for i in range(8): g.set(C - 4 + i, A, 118, 'oak_stairs[facing=south]') if i not in (3, 4, 5) else None
    g.rails('-47,7,-19,-45,8,-19 -47,7,19,-45,8,19 -7,7,-53,-7,9,-49 -7,7,49,-7,9,53 7,7,-53,7,9,-49 7,7,49,7,9,53 45,7,-19,47,8,-19 45,7,19,47,8,19', 'cast_stone_wall')


# --- the canyon where everything was agreed ---------------------------------------------------------------------------
def person_cut(g, x, y, z, s, h, m, hatm, k):
    """A seated figure cut into a cliff, looking towards s."""
    g.box(x - 5, y, z, x + 5, y + h * .3, z + s * 6, m); g.box(x - 4, y + h * .3, z, x + 4, y + h * .72, z + s * 3, m); [g.box(x + d, y + h * .3, z + s * 3, x + d + 1, y + h * .36, z + s * 7, m) for d in (-4, 3)]; g.sphere(x, y + h * .84, z + s * 2, h * .11, m); [g.set(x + d, y + h * .86, next(z + s * q for q in range(12, 0, -1) if not g.free(x + d, y + h * .86, z + s * q)), 'black_concrete') for d in (-1, 2)]
    t = round(y + h * .92)
    if k == 1: g.box(x - 6, t, z - 2, x + 6, t, z + s * 7, hatm); g.box(x - 3, t + 1, z, x + 3, t + 4, z + s * 4, hatm)
    elif k == 2: g.sphere(x, t, z + s * 2, h * .13, hatm); [g.sphere(x + d, y + h * .8, z + s * 2, 2, hatm) for d in (-5, 5)]
    elif k == 3: g.box(x - 3, t, z, x + 3, t + 7, z + s * 5, hatm); g.box(x - 2, t + 2, z + s * 6, x + 2, t + 5, z + s * 6, 'gold_block')
    elif k == 4: g.box(x - 5, t, z - 1, x + 5, t, z + s * 6, hatm); g.box(x - 3, t + 1, z, x + 3, t + 8, z + s * 4, hatm)
    elif k == 5: g.box(x - 4, t, z - 1, x + 4, t + 1, z + s * 7, hatm)
    else: g.dome(x, y + h * .76, z + s, 6, hatm, h=8, inside=None); g.box(x - 3, y + h * .78, z + s * 4, x + 3, y + h * .92, z + s * 8, None)


@build('fine_print', size=(161, 122, 97), base=(80, 6, 45))
def fine_print(g):
    """Six colossal negotiators, three on each side, and between them every treaty they ever signed, in small letters."""
    G, A = 6, 7; rng = np.random.default_rng(5); ROCK = ramp(A, A + 52, 'yard_deep', 'yard_rock', 'yard_rock', 'field_stone', 'yard_rock'); M = lambda X: 45 + 6 * np.sin(X * .045) + 2 * np.sin(X * .13)
    H = lambda X: 46 + 5 * np.sin(X * .11) + 3 * np.sin(X * .31); ends = lambda X: np.clip(np.minimum(X, 160 - X) / 26, 0, 1) ** .6
    face_ = lambda X, Y: 13 + 1.8 * np.sin(Y * .32 + X * .05) + (Y - A) * .08
    g.where(0, G - 2, 0, 160, G, 90, lambda X, Y, Q: np.abs(Q - M(X)) < 40, mix(('coarse_dirt', 2), ('gravel', 2), ('grass_block', 3)))
    g.where(0, A, 0, 160, A + 57, 90, lambda X, Y, Q: (np.abs(Q - M(X)) > face_(X, Y)) & (np.abs(Q - M(X)) < 36 - (Y - A) * .28 + 2 * np.sin(X * .2 + Y * .1)) & (Y - A < H(X) * ends(X)), ROCK); g.where(0, A, 0, 160, A + 57, 90, lambda X, Y, Q: np.abs(Q - M(X)) <= face_(X, Y), 'air')
    top = lambda X, Y, Q: (np.abs(Q - M(X)) > face_(X, Y)) & (np.abs(Q - M(X)) < 36 - (Y - A) * .28 + 2 * np.sin(X * .2 + Y * .1)) & (np.floor(H(X) * ends(X)) == Y - A) & (np.abs(X - 80) < 56 + 5 * np.sin(Q * .7)); g.where(0, A, 0, 160, A + 57, 90, top, 'grass_block')
    g.where(0, G - 1, 0, 160, G, 90, lambda X, Y, Q: np.abs(Q - M(X) + 5 * np.sin(X * .09)) < 2.2, 'water')
    # the treaties: written across both walls, line under line
    g.where(0, A + 5, 0, 160, A + 38, 90, lambda X, Y, Q: (np.abs(np.abs(Q - M(X)) - face_(X, Y) - .5) < .8) & ((Y - A) % 4 != 0) & (np.abs((X - 26) % 36 - 18) < 9) & (X > 20) & (X < 142) & ((X * 7 + Y * 13) % 17 > 1), 'treaty_stone')
    for i, (x, s, k) in enumerate(((44, 1, 1), (80, 1, 2), (116, 1, 3), (44, -1, 4), (80, -1, 5), (116, -1, 6))):
        z = round(M(x) - s * 15); h = 42; g.box(x - 8, A, z - (2 if s > 0 else 0), x + 8, A + h + 6, z + (0 if s > 0 else 2), ROCK); person_cut(g, x, A, z, s, h, ('field_stone', 'calcite', 'fort_brick', 'black_plate', 'cast_stone', 'stripped_spruce_wood')[k - 1], ('black_concrete', 'white_wool', 'fort_brick', 'black_concrete', 'light_gray_concrete', 'orange_canvas')[k - 1], k); lamp(g, x + 8, A, z + s * 8, 4); g.mark('sign:' + ('We came first. Agreed: that somebody had to', 'Agreed, subject to a footnote on the word agreed', 'Agreed: that nobody should attack. Signed under protest, as nobody had', 'Agreed: that it is our ladder', 'Agreed unanimously, five to one', 'Agreed: that we all go home. Not agreed: when')[k - 1], x - 7, A, z + s * 8)
    # ledges to climb, a bridge of rope, a camp on the edge
    for s in (-1, 1):
        for i in range(260): t = i / 260; x = 24 + 112 * t if s > 0 else 136 - 112 * t; y = A + 34 * t; d = face_(x, y) + .4; [g.box(x, int(y) + 1, M(x) + s * (d + q), x, int(y) + 3, M(x) + s * (d + q), 'air') for q in (0, 1, 2)]; [g.set(x, int(y), M(x) + s * (d + q), 'spruce_slab[type=%s]' % ('top' if y % 1 > .5 else 'bottom')) for q in (0, 1, 2)]; (g.set(x, int(y) + 3, M(x) + s * (d + 3), 'line_lamp') if i % 26 == 13 else None)
    for x in (62, 98): g.bridge((x, A + 30, M(x) - 18), (x, A + 30, M(x) + 18), 'spruce_planks', 3, 'spruce_fence', 4)
    g.mark('point:fine_print', 80, A, int(M(80))); g.mark('mob:deserter', 30, A, int(M(30)) - 3); g.mark('mob:linewalker', 98, A, int(M(98)) + 4); g.mark('mob:secondling', 130, A, int(M(130)) + 4)
    # the pen they signed with, in its well. You climb up inside the quill
    x, z = 80, 87; g.cyl(x, G - 1, z, 9, 2, STONES); g.tube(x, A, z, 8, 9, 'black_plate', t=2); g.cyl(x, A, z, 6, 6, 'black_concrete'); g.ring(x, A + 8, z, 8, 'brass_boss'); g.ring(x, A + 9, z, 6, 'black_plate', t=2)
    for h in range(38, 113):  # the vane, wider on one side, split where the wind has been at it
        u = (h - 38) / 74; bend = 9 * max(0, u - .72) ** 1.4 / .28 ** 1.4
        for s, w in ((-1, 13 * sin(pi * min(1, u * .92 + .06)) ** .7), (1, 8 * sin(pi * min(1, u * .95 + .05)) ** .7)):
            w -= 3 if (h * (5 if s > 0 else 7)) % 23 < 2 else 0
            for i in range(3, int(w) + 1): g.box(x + bend + s * i, A + h + i // 3, z - (i < 7), x + bend + s * i, A + h + i // 3, z + (i < 4), 'white_wool' if (h + i) % 9 else 'light_gray_wool')
        if u > .72: g.cyl(round(x + bend), A + h, z, 2, 1, 'smooth_quartz')
    g.tube(x, A + 1, z, 2, 91, 'smooth_quartz', t=1); g.box(x, A + 1, z, x, A + 91, z, 'air'); g.box(x, A + 1, z - 1, x, A + 91, z - 1, 'smooth_quartz'); g.box(x, A, z, x, A + 91, z, 'ladder[facing=south]')
    for h in range(12, 90, 11): g.set(x, A + h, z + 2, 'white_stained_glass'); g.set(x, A + h + 1, z + 2, 'white_stained_glass'); g.set(x, A + h, z + 1, 'air')
    g.box(x, A, z + 1, x, A + 2, z + 9, 'air'); g.box(x, G, z + 1, x, G, z + 9, 'spruce_planks'); g.box(x, A + 88, z + 1, x, A + 91, z + 3, 'air'); g.balcony(x, A + 87, z + 2, 5, 4, 'south', 'spruce_planks', 'spruce_fence'); g.set(x, A + 87, z + 1, 'spruce_planks'); g.box(x, A + 88, z + 1, x, A + 90, z + 2, 'air'); g.mark('chest:chest', x - 1, A + 88, z + 3); g.set(x + 2, A + 88, z + 3, 'lantern')
    g.mark('sign:THE PEN. Six to lift it. That was the idea', x + 3, A, z + 9)
    # what nobody read: three rooms behind the wall
    x, z = 98, round(M(98) - 14); g.box(x - 1, A, z - 7, x + 1, A + 2, z + 3, 'air'); g.box(x - 1, A, z + 1, x + 1, A + 2, z + 1, 'second_step'); g.mark('sign:See small print', x + 3, A, z + 3)
    g.hollow(x - 7, G, z - 18, x + 7, A + 6, z - 6, 'cast_stone', floor='spruce_planks'); g.box(x - 1, A, z - 6, x + 1, A + 2, z - 6, 'air'); [g.shelf(x + d, A, z - 17, 5, 4, 'south', 'chiseled_bookshelf', 'spruce_planks') for d in (-4, 4)]; g.hanging_lamp(x, A + 6, z - 12, 2, 'line_lamp'); g.mark('mob:revision_2', x, A, z - 12); g.table(x - 1, A, z - 11, 3, 1, 'spruce')
    g.box(x + 7, A, z - 13, x + 11, A + 2, z - 11, 'air'); g.hollow(x + 11, G, z - 18, x + 25, A + 7, z - 6, 'fort_brick', floor='black_plate'); g.box(x + 11, A, z - 13, x + 11, A + 2, z - 11, 'air'); g.mark('mob:scarecut', x + 18, A, z - 12); [g.box(x + 14 + 4 * i, A, z - 16, x + 14 + 4 * i, A + 4, z - 16, f'flag_{i + 1}') for i in range(3)]; g.hanging_lamp(x + 18, A + 7, z - 12, 2, 'line_lamp')
    g.box(x - 11, A, z - 13, x - 7, A + 2, z - 11, 'air'); g.hollow(x - 23, G, z - 18, x - 11, A + 6, z - 6, 'smooth_quartz', floor='smooth_quartz'); g.box(x - 11, A, z - 13, x - 11, A + 2, z - 11, 'air'); g.set(x - 17, A, z - 16, 'lectern'); g.mark('chest:small_print', x - 21, A, z - 12); g.hanging_lamp(x - 17, A + 6, z - 12, 2, 'line_lamp'); g.mark('point:small_print', x - 17, A, z - 12); g.mark('sign:Clause 9. Whoever reads this may keep what is in the box', x - 19, A, z - 15)
    for i in range(70): x_, s = 6 + rng.random() * 148, 1 if i % 2 else -1; z_ = M(x_) + s * (4 + rng.random() * 6); (g.rocks(int(x_), A, int(z_), 1.5) if i % 5 == 0 else grow(g, int(x_), A, int(z_), ('fern', 'short_grass', 'poppy', 'orange_tuft')[i % 4]))
    g.rails('-25,10,12,-9,15,21 7,11,-19,21,15,-18 18,23,11,27,26,11 23,8,-17,31,10,-16', 'spruce_fence', beside='spruce_planks')


# --- more to stumble over ---------------------------------------------------------------------------------------------
@build('giant_hat', size=(31, 20, 31), base=(15, 2, 15))
def giant_hat(g):
    """Somebody made it for the hill. The hill never came for it."""
    g.cyl(15, 2, 15, 14, 1, 'black_wool'); g.cyl(15, 3, 15, 13, 1, 'black_wool', t=2); g.tube(15, 3, 15, 8, 12, 'black_wool', t=1); g.cyl(15, 15, 15, 8, 1, 'black_wool'); g.ring(15, 5, 15, 9, 'orange_canvas'); g.ring(15, 6, 15, 9, 'orange_canvas'); g.arch(15, 3, 23, 3, 4, None, 'south', 2, 'round'); g.cyl(15, 2, 15, 7, 1, 'spruce_planks')
    g.bed(11, 3, 12, 'south', 'white', 'spruce'); g.table(17, 3, 13, 2, 1, 'spruce'); g.set(12, 3, 18, 'barrel'); g.hanging_lamp(15, 14, 15, 6, 'line_lamp'); g.box(22, 8, 15, 22, 18, 15, 'white_wool'); g.mark('chest:chest', 19, 3, 11); g.mark('sign:SIZE: ONE HILL', 19, 3, 24)


@build('ladder_forever', size=(15, 90, 15), base=(7, 2, 7))
def ladder_forever(g):
    """A ladder to see whether a ladder can go on for ever. It cannot, but there is a chair."""
    g.cyl(7, 2, 7, 4, 1, STONES); g.box(7, 3, 7, 7, 80, 7, 'stripped_spruce_log'); g.box(8, 3, 7, 8, 80, 7, 'ladder[facing=east]')
    for k in range(1, 6): y = 3 + 14 * k; g.cyl(7, y, 7, 2, 1, 'spruce_planks'); g.set(8, y, 7, 'ladder[facing=east]'); g.set(5, y + 1, 7, 'lantern'); [g.line((7 + 2 * a, y - 1, 7 + 2 * b), (7 + 4 * a, y - 12, 7 + 4 * b), 'chain') for a, b in ((-1, 0), (0, 1), (0, -1))]
    g.cyl(7, 80, 7, 3, 1, 'spruce_planks'); g.set(8, 80, 7, 'ladder[facing=east]'); g.set(5, 81, 7, 'birch_stairs[facing=west]'); g.set(7, 81, 5, 'barrel'); g.set(7, 82, 5, 'worn_cup'); g.set(5, 81, 9, 'line_lamp'); g.mark('chest:ladder', 7, 81, 9); g.mark('point:ladder_top', 6, 81, 7); g.mark('sign:Still going up. Fetch more ladder.', 10, 3, 9)
    g.rails('-1,78,-2,3,78,3', 'spruce_fence')


@build('bunker', size=(35, 18, 35), base=(17, 12, 17))
def bunker(g):
    """Four rooms under a hedge, built by the Third against the Third."""
    g.box(1, 1, 1, 33, 11, 33, None); g.hollow(12, 4, 12, 22, 10, 22, 'fort_brick', floor='stone_bricks'); g.stairs(17, 5, 25, 8, 'stone_bricks', 'south', 3); g.box(16, 5, 22, 18, 7, 24, 'air'); g.box(15, 5, 25, 15, 12, 33, 'stone_bricks'); g.box(19, 5, 25, 19, 12, 33, 'stone_bricks'); g.box(15, 13, 26, 15, 13, 32, 'sandbags'); g.box(19, 13, 26, 19, 13, 32, 'sandbags')
    for x, z, m, mob_, c in ((2, 12, 'fort_brick', 'mob:deserter', None), (22, 12, 'black_plate', 'mob:tryhound', None), (12, 2, 'cast_stone', 'mob:scarecut', 'chest:bunker')): g.hollow(x, 4, z, x + 10, 10, z + 10, m, floor='spruce_planks'); g.mark(mob_, x + 5, 5, z + 5); g.hanging_lamp(x + 5, 10, z + 5, 2, 'line_lamp'); g.crates(x + 2, 5, z + 2, 4); (g.mark(c, x + 5, 5, z + 1) if c else None)
    for x0, z0, x1, z1 in ((11, 16, 13, 18), (21, 16, 23, 18), (16, 11, 18, 13)): g.box(x0, 5, z0, x1, 7, z1, 'air')
    g.hanging_lamp(17, 10, 17, 2, 'line_lamp'); g.mark('sign:PASSWORD: password', 14, 5, 20); g.cyl(17, 12, 14, 9, 1, TURF); g.sphere(17, 13, 13, 5, 'oak_leaves[persistent=true]', squash=.6); g.set(20, 13, 25, 'hat_pile')


@build('broken_line', size=(61, 40, 23), base=(30, 3, 11))
def broken_line(g):
    """A piece of Line Eight came down here. People have been told not to look into it."""
    g.line((2, 9, 11), (40, 8, 11), 'line_pipe', r=6.6); g.line((0, 9, 11), (42, 8, 11), 'air', r=4.6); g.line((44, 10, 11), (58, 24, 11), 'line_pipe', r=6.6); g.line((42, 8, 11), (60, 26, 11), 'air', r=4.6)
    for x in (8, 20, 32): [g.ring(x + k, 9, 11, 7, 'orange_concrete', t=1.6, axis='x') for k in (0, 1)]
    g.box(4, 4, 7, 38, 4, 15, 'spruce_planks'); g.hollow(16, 4, 7, 24, 12, 15, None); g.mark('mob:rivetjack', 14, 5, 11); g.mark('mob:linewalker', 26, 5, 11); g.box(29, 5, 7, 30, 12, 15, 'black_plate'); g.box(29, 5, 11, 30, 6, 11, 'air'); g.mark('chest:trial', 36, 5, 11); g.set(33, 5, 8, 'line_lamp'); g.mark('sign:DO NOT ANSWER IF IT KNOCKS', 35, 5, 9); [g.soft(x, 4, z, 'fern') for x, z in ((3, 2), (12, 20), (27, 3), (44, 18))]; g.rocks(44, 4, 6, 3); g.box(50, 1, 8, 54, 14, 14, 'cast_stone')


@build('strong_room', size=(47, 24, 27), base=(23, 12, 13))
def strong_room(g):
    """A bank of the Fourth, for valuables of the Fifth. Both have the key. Neither has said so."""
    G = 12; g.box(0, 0, 0, 46, 11, 26, None); g.where(0, G, 0, 46, G, 26, lambda X, Y, Q: np.hypot((X - 23) / 23, (Q - 13) / 13) < .97, mix(('polished_blackstone_bricks', 2), ('grass_block', 3), ('gravel', 1)))
    for x, h, m in ((14, 7, 'soot_brick'), (32, 5, 'cast_stone')): g.box(x - 4, G + 1, 7, x + 4, G + h, 19, m); g.box(x - 3, G + 1, 8, x + 3, G + h, 18, 'air'); g.arch(x, G + 1, 19, 3, 4, 'black_plate', 'south', 1)
    g.gable(10, G + 8, 7, 18, 19, 'corrugated', 'x', pitch=.4); g.box(28, G + 6, 7, 36, G + 6, 19, 'cast_stone'); g.hanging_lamp(14, G + 7, 13, 2, 'line_lamp'); g.hanging_lamp(32, G + 5, 13, 1, 'line_lamp'); g.box(19, G + 1, 12, 27, G + 3, 12, 'polished_blackstone'); g.mark('sign:SAFE. As in: strongbox. Not as in: you', 14, G + 1, 21); g.crates(34, G + 1, 9, 5); g.barrels(11, G + 1, 9, 3)
    # down through the counting house, the ledger room, and the vault with two doors
    g.hollow(8, 2, 2, 20, 9, 14, 'soot_brick', floor='polished_blackstone_bricks'); g.box(13, G - 2, 8, 15, G, 18, 'air'); [g.box(13, 3 + k, 9 + k, 15, 3 + k, 9 + k, 'polished_blackstone_brick_stairs[facing=south]') for k in range(10)]; [g.box(13, 4 + k, 9 + k, 15, 7 + k, 9 + k, 'air') for k in range(10)]
    g.mark('mob:rivetjack', 10, 3, 5); g.hanging_lamp(11, 9, 6, 2, 'line_lamp'); g.box(20, 3, 6, 22, 5, 8, 'air')
    g.hollow(22, 2, 2, 33, 9, 14, 'cast_stone', floor='smooth_stone'); g.box(22, 3, 6, 22, 5, 8, 'air'); [g.shelf(x, 3, 3, 3, 5, 'south', 'chiseled_bookshelf', 'spruce_planks') for x in (25, 30)]; g.table(26, 3, 9, 4, 1, 'oak'); g.mark('mob:revision_3', 28, 3, 7); g.hanging_lamp(28, 9, 8, 2, 'line_lamp'); g.box(33, 3, 7, 35, 4, 7, 'air'); g.mark('sign:Total: one goat', 24, 3, 12)
    g.hollow(35, 2, 2, 45, 9, 14, 'black_plate', floor='black_plate'); g.box(35, 3, 7, 35, 4, 7, 'air'); g.ring(34, 5, 7, 3, 'brass_boss', axis='x'); g.box(41, 3, 4, 42, 4, 5, 'iron_ore'); [g.set(x, 3, z, 'brass_boss') for x, z in ((38, 4), (38, 12), (43, 12))]; g.mark('mob:scarecut', 40, 3, 8); g.mark('chest:bunker', 43, 3, 8); g.hanging_lamp(40, 9, 8, 2, 'line_lamp'); g.set(44, 3, 4, 'hat_pile')


@build('hat_tree', size=(19, 22, 19), base=(9, 2, 9))
def hat_tree(g):
    g.cyl(9, 2, 9, 7, 1, TURF); g.tree(9, 3, 9, 'oak', 13); [g.set(x, y, z, 'hat_pile') for x, y, z in ((6, 3, 7), (12, 3, 11), (8, 3, 13))]; g.set(12, 3, 6, 'birch_stairs[facing=south]'); [g.set(x, 7, z, 'chain') for x, z in ((5, 9), (13, 8), (10, 13))]; [g.set(x, 6, z, w + '_wool') for x, z, w in ((5, 9, 'black'), (13, 8, 'orange'), (10, 13, 'red'))]; g.mark('chest:chest', 7, 3, 11); g.mark('sign:It is not theft if it grew here', 11, 3, 13)


@build('truce_football', size=(41, 12, 27), base=(20, 1, 13))
def truce_football(g):
    """Nil all, for ninety years."""
    g.floor(1, 1, 1, 39, 25, 'grass_block', border='chalk_bed'); g.box(20, 1, 1, 20, 1, 25, 'chalk_bed'); g.ring(20, 1, 13, 5, 'chalk_bed'); g.box(1, 2, 1, 39, 10, 25, 'air')
    for x, m in ((2, 'field_stone_wall'), (38, 'fort_brick_wall')): [g.box(x, 2, z, x, 4, z, m) for z in (10, 16)]; g.box(x, 5, 10, x, 5, 16, m)
    g.sphere(20, 3, 13, 1, 'white_wool'); [g.set(x, 2, 26, 'oak_stairs[facing=south]') for x in range(8, 32, 3)]; g.box(18, 2, 0, 22, 4, 0, 'dark_oak_planks'); g.mark('sign:NIL - NIL. Resumes Tuesday', 20, 2, 2); g.mark('mob:folk_1:2', 12, 2, 12); g.mark('mob:folk_3:2', 28, 2, 14); g.mark('chest:chest', 36, 2, 24)


@build('listening_post', size=(27, 34, 27), base=(13, 2, 13))
def listening_post(g):
    """The Second built the biggest ear in the Yard. It hears its own echo, and disagrees with it."""
    g.cyl(13, 2, 13, 8, 1, 'cast_stone'); g.tube(13, 3, 13, 4, 14, 'calcite', t=1); g.arch(13, 3, 17, 3, 4, 'blue_copper', 'south', 2); g.cyl(13, 17, 13, 6, 1, 'cast_stone'); g.spiral(13, 3, 13, 2, 14, 'cast_stone', 'cut_copper'); g.ring(13, 18, 13, 6, 'cast_stone_wall')
    for k in range(9): g.line((13, 21 + k * .4, 13 - k * .8), (13, 21.4 + k * .4, 13.6 - k * .8), 'blue_copper' if k < 8 else 'gold_block', r=1 + k * .85); (g.line((13, 21 + k * .4, 12.4 - k * .8), (13, 21.4 + k * .4, 12.4 - k * .8), 'air', r=.2 + k * .85) if k > 2 else None)
    drop(g, (-6, 22, -11), (0, 16, -11), (0, 28, -11), (6, 22, -11)); g.set(16, 18, 15, 'speaking_tube'); g.set(15, 18, 16, 'lectern'); g.mark('chest:opinion', 10, 18, 15); g.mark('sign:Heard today: a cough. Ours', 15, 3, 19); g.mark('mob:folk_2', 13, 3, 20)


@prefab('sprung_trap', size=(5, 4, 5), base=(2, 1, 2))
def sprung_trap(g):
    g.floor(1, 1, 1, 3, 3, 'coarse_dirt'); g.box(1, 2, 2, 3, 2, 2, 'iron_bars'); g.set(2, 2, 1, 'stripped_oak_log'); g.set(2, 3, 2, 'chain')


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
    g.floor(0, 1, 1, 6, 3, 'dirt'); [g.box(x, 2, z, x, 4, z, 'jungle_fence') for x in (0, 2, 4, 6) for z in (1, 3)]; g.box(0, 5, 2, 6, 5, 2, 'azalea_leaves[persistent=true]'); [g.set(x, 2, 2, 'blotroot_plant') for x in range(7)]


@prefab('pump', size=(5, 6, 5), base=(2, 1, 2))
def pump(g):
    g.floor(1, 1, 1, 3, 3, 'cobblestone'); g.box(2, 2, 2, 2, 4, 2, 'line_pipe'); g.set(2, 5, 2, 'orange_concrete'); g.set(2, 2, 3, 'cauldron'); g.set(3, 4, 2, 'lightning_rod[facing=east]')


@prefab('milestone', size=(3, 5, 3), base=(1, 1, 1))
def milestone(g):
    g.set(1, 1, 1, 'cobblestone'); g.box(1, 2, 1, 1, 3, 1, 'white_door_board'); g.set(1, 4, 1, 'white_door_board_slab')


@prefab('square_bush', size=(5, 5, 5), base=(2, 1, 2))
def square_bush(g): g.box(1, 2, 1, 3, 3, 3, 'oak_leaves[persistent=true]'); g.set(2, 1, 2, 'oak_log'); g.set(2, 4, 2, 'oak_leaves[persistent=true]')


@prefab('misfit_ring', size=(15, 17, 9), base=(7, 2, 4))
def misfit_ring(g):
    g.ring(7, 9, 4, 6, 'stripped_birch_log', t=1.6, axis='z'); [g.sphere(7 + 6 * cos(radians(a)), 9 + 6 * sin(radians(a)), 4, 1.8, 'light_blue_wool' if a % 60 else 'azalea_leaves[persistent=true]') for a in range(0, 181, 30)]


@prefab('misfit_tall', size=(9, 28, 9), base=(4, 2, 4))
def misfit_tall(g):
    g.box(4, 2, 4, 4, 25, 4, 'stripped_birch_log'); [g.cyl(4, y, 4, 3.4 - (y // 4) % 2 * 1.6, 1, 'azalea_leaves[persistent=true]' if y % 8 else 'light_blue_wool') for y in range(9, 26, 4)]; g.sphere(4, 25, 4, 1.6, 'light_blue_wool')


@prefab('bean_trench', size=(17, 7, 9), base=(8, 4, 4))
def bean_trench(g):
    for x in range(1, 16): z = 4 + round(1.6 * sin(x * .8)); g.box(x, 2, z - 2, x, 4, z + 2, 'spruce_planks'); g.box(x, 3, z - 1, x, 5, z + 1, 'air'); g.set(x, 5, z + 2, 'sandbags'); g.set(x, 3, z, ('blotroot_plant', 'poppy', 'waitwheat_plant')[x % 3]); g.set(x, 2, z, 'dirt')


# --- where things stand -------------------------------------------------------------------------------------------------
site('coupling', 'The Coupling', 0, 0, pad=16, icon='tower', hint='Nine lines, one table and a Door that opens from the other side.', safe=False, known=True)
site('homefire', 'Homefire', 370, 0, pad=16, icon='camp', hint='Orange domes on five rocks, under a lantern as large as a house. Follow line Six.')
site('halves', 'The Halves', 390, 90, pad=22, icon='town', hint='One town, one wall, one very long ladder. Ask on either side whose it is.')
site('sendword', 'Sendword', 360, 180, pad=14, icon='town', hint='A hill of white doors, all of them facing the road.')
site('second_opinion', 'The Second Opinion', 380, 240, pad=16, icon='town', hint='Blue domes. Do not follow the signs.')
site('fort_reply', 'Fort Reply', 380, 300, pad=16, icon='castle', hint='A star of red brick. They have been expecting somebody.')
site('the_gap', 'The Gap', 850, 48, icon='ruin', hint='Something white shows through the wall of the world.')
site('row_nine', 'Row Nine', 290, 135, pad=20, icon='hill', hint='Nine hills in a row. A crane holds the tenth, until somebody decides.')
site('long_field', 'The Long Field', 260, 330, pad=44, icon='ruin', hint='The old front line. A gun the size of a church tower, with a tree in it.')
site('six_disciplines', 'The Six Disciplines', 240, 45, pad=14, icon='castle', hint='A round ground with six stands. Bring everything you have got.')
site('fine_print', 'The Fine Print', 270, 270, pad=16, icon='ruin', hint='A pen as tall as a tower. Behind it six stone giants sit in a canyon and have still not finished reading.')
repeat('line_post', every=12, chance=.7); repeat('trial_gate', every=16, chance=.6); repeat('numbered_hill', every=15, zones=['the_rows', 'parade', 'allotments', 'misfit_wood'], chance=.6)
repeat('deserters_camp', every=17, chance=.6); repeat('failed_bridge', every=20, chance=.5); repeat('lone_grave', every=13, chance=.55)
repeat('giant_hat', every=19, chance=.6); repeat('ladder_forever', every=23, zones=['ladder_heath', 'spoil', 'parade'], chance=.7); repeat('bunker', every=16, zones=['parade', 'spoil', 'allotments', 'the_rows'], chance=.7); repeat('broken_line', every=18, chance=.6); repeat('strong_room', every=19, zones=['spoil', 'the_rows', 'parade', 'allotments'], chance=.65)
repeat('hat_tree', every=15, chance=.5); repeat('truce_football', every=21, zones=['the_rows', 'parade', 'allotments'], chance=.6); repeat('listening_post', every=18, zones=['misfit_wood', 'ladder_heath', 'allotments'], chance=.6)
