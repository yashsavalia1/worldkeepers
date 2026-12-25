"""The buildings of the Buried Sun: the city, the Sun Temple, the small places and what stands about on the land."""
import math
import numpy as np
from wk import *
from rooms import spread

TAU = 2 * math.pi
SOOTY = mix(('soot_brick', 7), ('slagstone', 2), ('polished_blackstone_bricks', 1))
ROCK = mix(('slagstone', 6), ('blackstone', 1), ('basalt', 1), ('deepslate', 1))
PALEW = mix(('palestone_brick', 6), ('palestone', 3), ('smooth_sandstone', 1))
ICE = mix(('packed_ice', 5), ('blue_ice', 1))
LAMP, PLATE, BRASS, LOG = 'stoke_lantern', 'embersteel_plate', 'brass_plate', 'lampwood_log'
MEANT = [('temple', None, 'table:palestone_brick_slab', 'the first half step of the winding stair'), ('*', None, 'hangs:chain', 'washing lines and chains drawn aslant'), ('*', None, 'loose:lampwood_leaves', 'a branch of a tree')]


# --- helpers ----------------------------------------------------------------------------------------------------------
def pol(g, cx, cz, r0, r1, y0, y1, m, test=None):
    """A ring (r0 <= r < r1), or the part of it where test(r, angle, Y) holds. Angle 0 is east, a quarter is south."""
    g.where(cx - r1, y0, cz - r1, cx + r1, y1, cz + r1, lambda X, Y, Z: ((d := np.hypot(X - cx, Z - cz)) >= r0) & (d < r1) & (test(d, np.arctan2(Z - cz, X - cx), Y) if test else True), m)
def off(a, a0): return (a - a0 + math.pi) % TAU - math.pi
def at(cx, cz, r, a): return round(cx + r * math.cos(a)), round(cz + r * math.sin(a))


def helix(g, cx, cz, r0, r1, y0, rise, turns, a0, m, flat=.07, clear=3):
    """A winding way in half steps, `rise` blocks per turn. It leaves and arrives at angle a0."""
    H = int(rise * 2)
    for n in range(turns):
        for h in range(H + 1):
            y = y0 + n * rise + (h + 1) // 2 if h % 2 else y0 + n * rise + h // 2
            t = lambda d, a, Y, h=h: np.rint(np.clip((((a - a0) / TAU) % 1 - flat) / (1 - flat), 0, 1) * H) == h
            pol(g, cx, cz, r0, r1, y + 1, y + clear, 'air', t); pol(g, cx, cz, r0, r1, y, y, f'{m}_slab[type={"bottom" if h % 2 else "top"}]', t)


def stair_tower(g, cx, cz, y0, turns, a0, m, cage, rib, rise=14, doors=None, r=5):
    top = y0 + rise * turns
    pol(g, cx, cz, 0, r + .3, y0 + 1, top + 4, 'air'); pol(g, cx, cz, 0, r + 1.4, y0, y0, m)
    pol(g, cx, cz, r + .3, r + 1.4, y0 + 1, top + 4, cage); pol(g, cx, cz, r + .3, r + 1.4, y0 + 1, top + 4, rib, lambda d, a, Y: (abs(off(a * 4, 0)) < .75) | (Y % rise == (y0 - 1) % rise))
    helix(g, cx, cz, 1.4, r + .3, y0, rise, turns, a0, m); pol(g, cx, cz, 0, 1.4, y0, top + 4, PLATE)
    for n in range(turns + 1):
        if doors is None or n in doors: pol(g, cx, cz, r - .5, r + 2, y0 + n * rise + 1, y0 + n * rise + 3, 'air', lambda d, a, Y: abs(off(a, a0)) < .42)
        for h in (4, 11): pol(g, cx, cz, .9, 1.5, y0 + n * rise + h, y0 + n * rise + h, LAMP) if n < turns or h == 4 else None
    pol(g, cx, cz, 0, r + 1.4, top + 5, top + 5, PLATE); g.cone(cx, top + 6, cz, r + 1, 5, 'riveted_pipe')


def chain(g, x, y0, y1, z, m=PLATE, w=1):
    """Big links, every other one turned."""
    for y in range(y0, y1 + 1):
        k, o = y % 6, (y // 6) % 2
        for s in ((-w, w) if 0 < k < 5 else range(-w, w + 1)): g.set(x + (s if o else 0), y, z + (0 if o else s), m)
def pipe(g, p, q, r=1, m='riveted_pipe'): g.line(p, q, f'{m}[axis={"xyz"[max(range(3), key=lambda i: abs(q[i] - p[i]))]}]', r)
def stack(g, x, y, z, r, h, m='soot_brick', band='palestone_brick'):
    """A chimney: tapered, with bands, smoking."""
    g.cone(x, y, z, r, h, m, r2=r * .62); [g.cyl(x, y + int(h * t), z, r * (1 - .38 * t) + 1, 1, band) for t in (.02, .33, .66, .93)]; g.cyl(x, y + h, z, r * .62 + 1, 1, band); g.cyl(x, y + h, z, 1, 1, 'soot_brick'); g.set(x, y + h + 1, z, 'campfire[lit=true,signal_fire=true]')
def hall(g, x0, y, z0, x1, z1, h, wall, roof, along, floor, glass='warm_window', trim=PLATE):
    """A town hall: pillars, tall windows, steep roof, lamps on chains."""
    g.box(x0, y, z0, x1, y, z1, floor); g.box(x0, y + 1, z0, x1, y + h, z1, 'air'); g.walls(x0, y + 1, z0, x1, y + h, z1, wall); g.walls(x0, y + 1, z0, x1, y + 1, z1, 'slagstone')
    for x in range(x0 + 3, x1 - 1, 4): [g.box(x, y + 3, z, x + 1, y + h - 2, z, glass) for z in (z0, z1)]
    for z in range(z0 + 3, z1 - 1, 4): [g.box(x, y + 3, z, x, y + h - 2, z + 1, glass) for x in (x0, x1)]
    for x in (x0, x1): [g.box(x, y + 1, z, x, y + h, z, trim) for z in (z0, z1)]
    g.walls(x0, y + h, z0, x1, y + h, z1, trim); g.gable(x0, y + h + 1, z0, x1, z1, roof, along, 1, wall=wall)
    for x in (x0 + 4, x1 - 4):
        for z in (z0 + 4, z1 - 4): g.box(x, y + h - 1, z, x, y + h, z, 'chain'); g.set(x, y + h - 2, z, LAMP)
        g.box(x, y + h + 1, z0 + 1, x, y + h + 1, z1 - 1, 'dark_oak_log[axis=z]'); g.box(x, y + h, z0 + 1, x, y + h, z0 + 1, 'dark_oak_log')


# --- the city ---------------------------------------------------------------------------------------------------------
C, G, HIGH = 68, 10, 152      # middle, ground, height of its grid
SUN, SR = G + 72, 21          # the small sun over the market: SunGlow.java knows both
F = G + 1


def small_sun(g):
    """A ball of fire in a cage of brass, on a chain as thick as a man."""
    x, y, z = C, SUN, C; far = lambda X, Y, Z: np.sqrt((X - x) ** 2 + (Y - y) ** 2 + (Z - z) ** 2); r = SR + 5; boil = lambda X, Y, Z: g.noise(X + Y * .9, Z - Y * .7, 11, 2) * .62 + g.noise(X - Y * .6 + 90, Z + Y * .8, 5, 4) * .38
    ball = lambda test, m: g.where(x - r, y - r, z - r, x + r, y + r, z + r, test, m); skin = lambda X, Y, Z: (far(X, Y, Z) <= SR + .3) & (far(X, Y, Z) > SR - 2.4)
    ball(skin, 'lamp_shell'); ball(lambda X, Y, Z: skin(X, Y, Z) & (boil(X, Y, Z) > .2), 'lamp_core'); ball(lambda X, Y, Z: skin(X, Y, Z) & (abs(boil(X, Y, Z) + .18) < .1), 'lamp_vein')
    cage = lambda X, Y, Z: abs(far(X, Y, Z) - SR - 3) < .75; ball(lambda X, Y, Z: cage(X, Y, Z) & (abs(np.sin(np.arctan2(Z - z, X - x) * 4)) * np.hypot(X - x, Z - z) < 3), PLATE)
    for h in (-14, 0, 14): q = math.sqrt((SR + 3) ** 2 - h * h); g.ring(x, y + h, z, round(q), BRASS, t=2)
    g.cyl(x, y + SR + 2, z, 6, 2, BRASS); g.cone(x, y + SR + 4, z, 5, 5, PLATE, r2=2); chain(g, x, y + SR + 8, HIGH - 1, z, PLATE, 2)
    for i in range(6): px, pz = at(x, z, 12, i * TAU / 6); g.box(px, y - SR - 7, pz, px, y - SR + 4, pz, 'chain'); g.set(px, y - SR - 8, pz, LAMP)


def ground(g):
    """A round plate of soot bricks with a wall around it, four gates and eight towers."""
    g.cyl(C, 0, C, 62, G, ROCK); g.disc(C, G, C, 62, mix(('soot_brick', 5), ('slagstone', 2), ('ash', 2))); street = mix(('palestone_brick', 5), ('soot_brick', 1))
    for a, b in ((0, 1), (1, 0)): g.box(C - 64 * a - 3 * b, G, C - 64 * b - 3 * a, C + 64 * a + 3 * b, G, C + 64 * b + 3 * a, street)
    gate = lambda a: np.minimum(abs(off(a * 2, 0)), abs(off(a * 2, math.pi))) * 30
    pol(g, C, C, 57.5, 61.5, F, G + 11, SOOTY, lambda d, a, Y: (gate(a) > 4.2) | (Y > G + 7)); pol(g, C, C, 57, 62, G + 12, G + 12, 'palestone_brick'); pol(g, C, C, 61, 62, G + 13, G + 13, 'soot_brick', lambda d, a, Y: np.sin(a * 60) > 0); pol(g, C, C, 57, 58, G + 13, G + 13, 'embersteel_grate')
    pol(g, C, C, 61, 62, G + 4, G + 6, 'warm_window', lambda d, a, Y: (abs(np.sin(a * 22)) < .22) & (gate(a) > 8)); pol(g, C, C, 56, 57.5, G + 9, G + 9, 'riveted_pipe[axis=y]', lambda d, a, Y: gate(a) > 5)
    for i in range(8):
        x, z = at(C, C, 59.5, i * TAU / 8 + TAU / 16); g.cyl(x, G, z, 5, 19, SOOTY); g.cyl(x, G + 15, z, 5.4, 2, 'warm_window'); g.cyl(x, G + 14, z, 6, 1, 'palestone_brick'); g.cyl(x, G + 17, z, 6, 1, 'palestone_brick'); g.cone(x, G + 18, z, 6, 9, 'soot_tiles'); g.set(x, G + 27, z, 'lightning_rod')
    for a, face in ((0, 'east'), (TAU / 4, 'south'), (TAU / 2, 'west'), (-TAU / 4, 'north')):
        for s in (-1, 1): x, z = at(C, C, 63, a + s * .085); g.box(x, F, z, x, G + 5, z, 'palestone_brick'); g.set(x, G + 6, z, LAMP)


def market(g):
    g.floor(C - 21, G, C - 21, C + 21, C + 21, 'palestone_brick', border='soot_brick', checker='palestone'); g.disc(C, G, C, 9, 'soot_brick'); g.ring(C, G, C, 9, BRASS); g.disc(C, G, C, 7, 'sun_tile'); g.fountain(C, F, C, 4, 'palestone_brick', 'sunstream', 'lamp_core')
    for i in range(8): x, z = at(C, C, 8, i * TAU / 8 + TAU / 16); g.set(x, G, z, 'lamp_vein')
    for s in (-1, 1):
        for z in (C - 12, C - 4, C + 5): g.lamp_post(C + 20 * s, F, z, 5, 'dark_oak_fence', LAMP, None) if abs(z - C) > 4 else None
    for x, z, c, f in ((C + 11, C - 9, 'orange', 'south'), (C - 11, C - 9, 'red', 'south')): g.market_stall(x, F, z, f, (c, 'white'))
    g.box(C + 9, G, C + 9, C + 17, G, C + 17, 'palestone_brick'); g.mark('gacha', C + 13, F, C + 13); g.box(C - 18, G, C + 9, C - 10, G, C + 17, 'soot_brick'); g.box(C - 18, F, C + 9, C - 10, G + 15, C + 17, 'air'); g.mark('waystation', C - 14, F, C + 13)


def lift(g):
    """The lift one arrives in. Its frame goes up beside the sun."""
    x, z = C, C - 27; g.box(x - 5, G, z - 4, x + 5, G, z + 6, BRASS); g.box(x - 3, G, z - 3, x + 3, G, z + 3, PLATE); g.box(x - 1, G, z - 1, x + 1, G, z + 1, 'warm_window')
    for a in (-3, 3):
        for b in (-3, 3): g.box(x + a, F, z + b, x + a, G + 47, z + b, 'riveted_pipe[axis=y]')
    for y in range(G + 7, G + 48, 8): g.walls(x - 3, y, z - 3, x + 3, y, z + 3, PLATE); [g.set(x + a, y - 1, z + b, LAMP) for a, b in ((-2, 3), (2, 3), (-2, -3), (2, -3))]
    for y in range(G + 7, G + 40, 8): g.line((x - 3, y, z - 3), (x + 3, y + 8, z - 3), 'embersteel_grate'); g.line((x + 3, y, z + 3), (x - 3, y + 8, z + 3), 'embersteel_grate')
    g.box(x - 3, F, z - 3, x + 3, G + 5, z - 3, 'embersteel_grate'); [g.box(q, F, z - 2, q, G + 5, z + 2, 'embersteel_grate') for q in (x - 3, x + 3)]; g.box(x - 2, G + 6, z - 2, x + 2, G + 6, z + 2, BRASS); g.set(x, G + 5, z, LAMP); g.box(x, G + 7, z, x, G + 47, z, 'chain')
    g.box(x - 4, G + 48, z - 4, x + 4, G + 48, z + 4, PLATE); g.walls(x - 4, G + 49, z - 4, x + 4, G + 52, z + 4, 'warm_window'); [g.box(x + a, G + 49, z + b, x + a, G + 52, z + b, PLATE) for a in (-4, 4) for b in (-4, 4)]; g.pyramid(x, G + 53, z, 5, 6, 'soot_tiles'); g.ring(x, G + 50, z + 5, 3, BRASS, axis='z')
    g.arch(x, F, z + 3, 5, 5, BRASS, 'south'); g.mark('spawn', x, F, z + 7)
    # the bench beside it, where Wim sits
    g.box(x - 10, F, z + 4, x - 7, F, z + 4, 'spruce_stairs[facing=north]'); g.lamp_post(x - 6, F, z + 3, 4, 'dark_oak_fence', LAMP, None); g.set(x - 11, F, z + 4, 'potted_fern'); g.mark('npc:wim', x - 8, F, z + 6)


def furnace(g):
    """The big furnace that keeps everybody warm."""
    x, z = C + 15, C - 28; g.cyl(x, G, z, 7, 1, 'palestone_brick'); g.cyl(x, F, z, 6, 9, mix(('soot_brick', 5), ('bricks', 2))); g.dome(x, G + 10, z, 6, 'cut_copper', t=2, h=4, inside=None)
    for y in (F, G + 5, G + 9): g.ring(x, y, z, 7, PLATE)
    g.box(x - 2, F, z + 3, x + 2, G + 5, z + 7, 'air'); g.box(x - 2, F, z + 2, x + 2, G + 4, z + 3, 'lamp_vein'); g.box(x - 2, F, z + 4, x + 2, F, z + 4, 'campfire[lit=true]'); g.box(x - 3, F, z + 5, x - 3, G + 5, z + 6, PLATE); g.box(x + 3, F, z + 5, x + 3, G + 5, z + 6, PLATE); g.box(x - 3, G + 6, z + 5, x + 3, G + 6, z + 6, PLATE); g.box(x - 2, F, z + 5, x + 2, F, z + 5, 'iron_bars')
    stack(g, x, G + 13, z - 1, 3.4, 30); g.box(x + 5, F, z + 8, x + 6, F, z + 9, 'coal_block'); g.set(x + 5, G + 2, z + 8, 'coal_block'); g.set(x - 5, F, z + 8, 'barrel[facing=up]'); g.set(x - 5, G + 2, z + 8, 'candle[candles=2,lit=true]')
    pipe(g, (x + 6, G + 8, z), (C + 33, G + 8, z), .8); pipe(g, (C + 33, G + 8, z), (C + 33, G + 8, C - 20), .8); pipe(g, (x - 6, G + 11, z), (C - 33, G + 11, z), .8); pipe(g, (C - 33, G + 11, z), (C - 33, G + 11, C - 20), .8)
    for q in range(C - 28, C + 6, 11): g.box(q, F, z, q, G + 10, z, 'dark_oak_fence') if abs(q - C) > 5 else None
    g.mark('npc:oda', x - 1, F, z + 9)


def forge(g):
    """Ruth's forge, open to the market."""
    x0, z0, x1, z1 = C + 24, C - 20, C + 41, C - 6; hall(g, x0, G, z0, x1, z1, 8, SOOTY, 'cut_copper', 'x', mix(('polished_blackstone_bricks', 3), ('soot_brick', 2)))
    g.box(x0, F, z0 + 3, x0, G + 5, z1 - 3, 'air'); [g.box(x0, F, z, x0, G + 5, z, 'dark_oak_log') for z in (z0 + 3, z1 - 3)]
    g.stove(x1 - 2, F, z0 + 7, 'west', 'bricks', 9); g.box(x1 - 1, F, z0 + 2, x1 - 1, F, z0 + 4, 'blast_furnace[facing=west,lit=true]'); g.set(x1 - 5, F, z0 + 7, 'worldkeepers:forge'); g.set(x1 - 8, F, z0 + 5, 'anvil[facing=north]'); g.mark('anvil', x1 - 8, F, z0 + 5)
    g.set(x1 - 8, F, z0 + 9, 'smithing_table'); g.set(x1 - 1, F, z1 - 2, 'grindstone[face=floor]'); g.set(x1 - 3, F, z1 - 1, 'crafting_table'); g.set(x1 - 4, F, z1 - 1, 'stonecutter[facing=north]'); g.set(x1 - 6, F, z1 - 1, 'water_cauldron[level=3]'); [g.set(x, F, z0 + 1, 'barrel[facing=south]') for x in (x0 + 3, x0 + 4)]
    stack(g, x1 - 1, G + 9, z0 + 7, 2.4, 16); g.mark('npc:ruth', x0 + 5, F, z0 + 7)


def inn(g):
    """Marn's inn: long tables, a big pot, beds along the back wall."""
    x0, z0, x1, z1 = C - 41, C - 20, C - 24, C - 6; hall(g, x0, G, z0, x1, z1, 7, mix(('lampwood_planks', 5), ('white_terracotta', 2)), 'soot_tiles', 'x', 'spruce_planks', trim='dark_oak_log')
    g.box(x1, F, z0 + 6, x1, G + 3, z0 + 8, 'air'); g.box(x1 + 1, G + 5, z0 + 4, x1 + 2, G + 5, z0 + 10, 'orange_wool'); g.box(x1 + 1, G + 5, z0 + 5, x1 + 2, G + 5, z0 + 5, 'white_wool'); g.box(x1 + 1, G + 5, z0 + 9, x1 + 2, G + 5, z0 + 9, 'white_wool')
    for z in (z0 + 3, z1 - 3): g.table(x1 - 6, F, z, 3, 1, 'spruce')
    g.box(x0 + 7, F, z0 + 5, x0 + 7, F, z1 - 4, 'lampwood_planks'); g.set(x0 + 7, G + 2, z0 + 5, 'candle[candles=3,lit=true]')
    k = x0 + 1; g.set(k, F, z0 + 5, 'farmersdelight:stove[facing=east,lit=true]'); g.set(k, G + 2, z0 + 5, 'farmersdelight:cooking_pot[facing=east]'); g.set(k, F, z0 + 6, 'farmersdelight:stove[facing=east,lit=true]'); g.set(k, G + 2, z0 + 6, 'farmersdelight:skillet[facing=east]'); g.set(k, F, z0 + 7, 'lampwood_planks'); g.set(k, G + 2, z0 + 7, 'farmersdelight:cutting_board[facing=east]'); g.set(k, F, z0 + 8, 'water_cauldron[level=3]'); g.set(k, F, z0 + 9, 'smoker[facing=east,lit=true]'); g.set(k, F, z0 + 10, 'crafting_table')
    for i, c in enumerate(('red', 'orange', 'yellow')): g.set(x0 + 2 + i * 2, F, z0 + 1, f'{c}_bed[facing=north,part=head]'); g.set(x0 + 2 + i * 2, F, z0 + 2, f'{c}_bed[facing=north,part=foot]')
    g.set(x0 + 3, F, z0 + 1, 'barrel[facing=up]'); g.crates(x0 + 3, F, z1 - 2, 4, m='barrel'); g.mark('point:kitchen', x0 + 3, F, z0 + 7); g.mark('npc:marn', x1 + 2, F, z0 + 7)


def reading_room(g):
    """Tam's reading room, with the Enchanting Table."""
    x0, z0, x1, z1 = C + 24, C + 6, C + 40, C + 20; hall(g, x0, G, z0, x1, z1, 7, PALEW, 'soot_tiles', 'z', 'lampwood_planks', trim='dark_oak_log')
    for z in (z0 + 1, z1 - 1): g.box(x0 + 5, F, z, x1 - 2, G + 4, z, mix(('bookshelf', 6), ('chiseled_bookshelf', 1)))
    g.box(x1 - 1, F, z0 + 2, x1 - 1, G + 2, z1 - 2, 'bookshelf'); g.box(x0, F, z0 + 6, x0, G + 3, z0 + 8, 'air'); g.rug(x0 + 3, F, z0 + 4, x1 - 5, z1 - 4, 'orange', 'yellow')
    g.set(x1 - 4, F, z0 + 7, 'enchanting_table'); g.mark('enchanting', x1 - 4, F, z0 + 7); g.table(x0 + 5, F, z0 + 4, 2, 1, 'spruce'); g.set(x0 + 4, F, z1 - 3, 'lectern[facing=north]'); g.mark('npc:tam', x0 + 3, F, z0 + 7)


def pipe_shop(g):
    """The workshop with the pipes. A little fall of water turns the pump. Two spots are empty: the drain belongs left, the spout right above the plate."""
    x0, z0, x1, z1 = C - 42, C + 6, C - 24, C + 21; hall(g, x0, G, z0, x1, z1, 8, SOOTY, 'cut_copper', 'x', 'embersteel_plate'); g.box(x1, F, z0 + 4, x1, G + 5, z1 - 4, 'air'); [g.box(x1, F, z, x1, G + 5, z, PLATE) for z in (z0 + 4, z1 - 4)]
    x, z = x0 + 5, z0 + 5; P = lambda *s: 'create:fluid_pipe[' + ','.join(f'{d}={"true" if d in s else "false"}' for d in ('down', 'east', 'north', 'south', 'up', 'west')) + ']'
    g.box(x - 1, G, z - 1, x + 5, G, z + 1, 'polished_blackstone'); g.set(x, G, z, BRASS); g.mark('point:spot_drain', x, F, z)
    g.set(x + 1, F, z, P('west', 'east')); g.set(x + 2, F, z, 'create:mechanical_pump[facing=east]'); g.set(x + 3, F, z, P('west', 'up')); g.set(x + 3, G + 2, z, P('down', 'up')); g.set(x + 3, G + 3, z, P('down', 'east')); g.mark('point:spot_spout', x + 4, G + 3, z); g.set(x + 4, F, z, 'create:depot'); g.box(x + 4, G + 4, z, x + 4, G + 5, z, BRASS)
    # the wheel behind it
    w, b = x + 7, z - 1; S = 'create:shaft[axis=x]'; g.set(x + 2, F, b, 'create:cogwheel[axis=x]'); g.box(x + 3, F, b, w - 1, F, b, S); g.set(w, F, b, 'create:water_wheel[facing=east]')
    g.box(w - 1, G - 2, b - 2, w + 1, G + 3, b, 'glass'); g.box(w - 1, G - 3, b - 2, w + 1, G - 1, b, 'soot_brick'); g.box(w, G - 2, b, w, G + 2, b, 'air'); g.set(w - 1, F, b, S); g.set(w, F, b, 'create:water_wheel[facing=east]'); g.box(w, G - 1, b - 1, w, G + 2, b - 1, 'water[level=8]'); g.set(w, G + 3, b - 1, 'water'); g.set(w, G - 2, b - 1, 'water'); g.set(w, G + 4, b - 1, 'riveted_pipe[axis=y]'); pipe(g, (w, G + 5, b - 1), (w, G + 5, z0 + 1), 0)
    # shelves and a bench for one's own machines
    g.box(x0 + 1, F, z1 - 1, x0 + 8, F, z1 - 1, 'lampwood_planks'); g.set(x0 + 2, G + 2, z1 - 1, 'lantern'); g.set(x0 + 5, G + 2, z1 - 1, 'create:copper_casing'); g.set(x0 + 6, G + 2, z1 - 1, 'create:copper_casing'); g.set(x0 + 9, F, z1 - 1, 'crafting_table'); g.box(x0 + 1, F, z1 - 4, x0 + 1, G + 2, z1 - 3, 'barrel[facing=east]')
    g.cyl(x0 + 2, F, z0 + 3, 1, 4, 'cut_copper')
    g.mark("sign:The pipes have two empty spots. They show pictures of the Item Drain and the Spout.", x1 - 3, F, z0 + 5)


def fields(g):
    """Onions, mushrooms and Sunwort, and one bed for whoever wants to plant something."""
    x0, z0, x1, z1 = C - 41, C - 39, C - 22, C - 24; g.box(x0, G, z0, x1, G, z1, 'pale_moss'); g.railing([(x0, F, z0), (x1, F, z0), (x1, F, z1), (x0, F, z1), (x0, F, z0)], 'dark_oak_fence', post=None); g.box(x1, F, C - 32, x1, F, C - 31, 'air')
    for i, (a, b) in enumerate(((x0 + 2, x0 + 6), (x0 + 8, x0 + 12), (x0 + 14, x0 + 17))):
        for j, (c, d) in enumerate(((z0 + 2, z0 + 6), (z0 + 9, z1 - 2))):
            crop = (('farmersdelight:onions[age=7]', 'sunwort_crop[age=7]'), ('brown_mushroom', ''), ('sunwort_crop[age=5]', ''))[i][j]
            g.box(a, G, c, b, G, d, 'mycelium' if crop == 'brown_mushroom' else 'farmland[moisture=7]'); m = (a + b) // 2
            if crop: [g.set(x, F, z, crop) for x in range(a, b + 1) for z in range(c, d + 1) if crop != 'brown_mushroom' or (x + z) % 2]
            if crop != 'brown_mushroom': g.box(m, G, c, m, G, d, 'water'); g.box(m, F, c, m, F, d, 'lily_pad') if crop else None
    for x, z in ((x0 + 7, z0 + 7), (x0 + 13, z0 + 7), (x1 - 1, z1 - 1)): g.box(x, F, z, x, G + 3, z, 'dark_oak_fence'); g.set(x, G + 4, z, LAMP)
    g.set(x1 - 1, F, z0 + 7, 'composter'); g.mark('point:field', x1 - 2, F, C - 32)


HOUSES = [(6, 25, 15, 33, 'west'), (-15, 25, -6, 33, 'east'), (6, 38, 15, 46, 'west'), (-15, 38, -6, 46, 'east'), (45, -15, 53, -6, 'south'), (45, 6, 53, 15, 'north'), (-53, -15, -45, -6, 'south'), (-53, 6, -45, 15, 'north'), (36, -35, 44, -26, 'south'), (-5, -47, 5, -39, 'south'),
          (10, -49, 19, -41, 'south'), (-19, -49, -10, -41, 'south'), (20, 26, 29, 34, 'north'), (32, 25, 40, 33, 'north'), (-29, 26, -20, 34, 'north'), (-40, 25, -32, 33, 'north'), (20, 40, 29, 48, 'north'), (-29, 40, -20, 48, 'north')]
STYLES = [('white_terracotta', 'soot_tiles'), ('orange_terracotta', 'cut_copper'), ('lampwood_planks', 'soot_tiles'), ('soot_brick', 'cut_copper'), ('yellow_terracotta', 'soot_tiles'), ('light_blue_terracotta', 'cut_copper')]


def city(g):
    ground(g); market(g); lift(g); furnace(g); forge(g); inn(g); reading_room(g); pipe_shop(g); fields(g)
    for i, (x0, z0, x1, z1, door) in enumerate(HOUSES):
        wall, roof = STYLES[(i * 5 + i // 3) % 6]; g.house(C + x0, G, C + z0, C + x1, C + z1, h=(4, 5, 7)[i * 2 % 3], wall=wall, roof=roof, base='soot_brick', frame='dark_oak_log', floor='spruce_planks', wood='spruce', door=door, glass='warm_window')
    # washing over the south street, and lamps along all four
    for z in (29, 42):
        g.box(C - 5, G + 6, C + z, C + 5, G + 6, C + z, 'chain[axis=x]')
        for x in range(-4, 5, 2): g.set(C + x, G + 5, C + z, ('washing', 'washing_red', 'washing_blue')[(x + z) % 3])
    for q in (26, 36, 48):
        for s in (-1, 1):
            g.lamp_post(C + 4 * s, F, C + q, 4, 'dark_oak_fence', LAMP, None)
            if q != 36: g.lamp_post(C + (q - 2) * s, F, C + 4, 4, 'dark_oak_fence', LAMP, None); g.lamp_post(C + (q - 2) * s, F, C - 4, 4, 'dark_oak_fence', LAMP, None)
    g.box(C - 19, G, C - 24, C - 13, G, C - 21, BRASS); g.mark('portal_back', C - 16, F, C - 22)
    g.mark("sign:The small sun hangs on a long chain. Follow the chain south and you stand at the Sun Temple.", C - 5, F, C + 23)
    # what the small sun does to the streets
    for x in range(C - 54, C + 55, 6):
        for z in range(C - 54, C + 55, 6): math.hypot(x - C, z - C) < 56 and g.light(x, F + 2, z, 12)
    small_sun(g)


@build('city', size=(137, HIGH, 137), base=(C, G, C))
def _city(g): city(g)


# --- the chain from the sun to the temple ------------------------------------------------------------------------------
@build('long_chain', size=(9, 40, 281), base=(4, 39, 140))
def long_chain(g):
    """Six bows of big links under the roof."""
    n, L = 6, 280 / 6
    for k in range(281):
        t = (k / L) % 1; y = 12 + 18 * (2 * t - 1) ** 2; i, o = k % 6, (k // 6) % 2
        for s in ((-2, 2) if 0 < i < 5 else range(-2, 3)): g.box(4 + (s if o else 0), round(y) + (0 if o else s), k, 4 + (s if o else 0), round(y) + (0 if o else s) + 1, k, PLATE)
    for j in range(n + 1): z = min(280, round(j * L)); g.box(3, 28, max(0, z - 1), 5, 39, min(280, z + 1), PLATE); g.ring(4, 34, z, 3, BRASS, t=1)


# --- the temple: a white egg on a chain -------------------------------------------------------------------------------
@build('temple', size=(97, 116, 97), base=(48, 0, 48), front='north')
def temple(g):
    """The white hall under the roof. A lift and a stair lead up, the altar stands in the middle."""
    c, fl, cy, a, b = 48, 42, 56, 40, 34
    q = lambda X, Y, Z, k=0.: np.sqrt(((X - c) ** 2 + (Z - c) ** 2) / (a - k) ** 2 + ((Y - cy) / (b - k)) ** 2)
    g.where(c - a, cy - b, c - a, c + a, cy + b, c + a, lambda X, Y, Z: q(X, Y, Z) <= 1, mix(('palestone', 5), ('palestone_brick', 2))); g.where(c - a, fl + 1, c - a, c + a, cy + b, c + a, lambda X, Y, Z: q(X, Y, Z, 2.2) <= 1, 'air')
    # four rings: whoever fights here reads them
    for r0, r1, m in ((0, 9, 'sun_tile'), (9, 10, PLATE), (10, 18, 'sun_tile'), (18, 19, PLATE), (19, 27, 'sun_tile'), (27, 28, PLATE), (28, 36, 'palestone_brick')): pol(g, c, c, r0, r1, fl, fl, m)
    g.where(c - a, fl + 5, c - a, c + a, fl + 24, c + a, lambda X, Y, Z: (q(X, Y, Z) <= 1) & (q(X, Y, Z, 2.2) > 1) & (abs(off(np.arctan2(Z - c, X - c) * 16, 0)) < .8), 'warm_window')
    g.where(c - a - 1, cy - b, c - a - 1, c + a + 1, cy + b, c + a + 1, lambda X, Y, Z: (q(X, Y, Z) > 1) & (q(X, Y, Z, -1.4) <= 1) & (abs(off(np.arctan2(Z - c, X - c) * 8, math.pi)) < .3), PLATE); g.ring(c, cy, c, 41, PLATE, t=2)
    for i in range(8): an = (i + .5) * TAU / 8; x, z = at(c, c, 31, an); g.cyl(x, fl + 1, z, 1.6, 17, 'palestone'); g.cyl(x, fl + 1, z, 2.4, 1, 'palestone_brick'); g.cyl(x, fl + 17, z, 2.4, 1, PLATE); x, z = at(c, c, 29, an); g.set(x, fl + 6, z, LAMP)
    # a sun of glass in the south wall
    z, m = c + 35, fl + 16; disc = lambda r0, r1: lambda X, Y, Z: (np.hypot(X - c, Y - m) > r0) & (np.hypot(X - c, Y - m) <= r1)
    g.where(c - 14, m - 14, z - 4, c + 14, m + 14, z + 3, disc(-1, 13.4), 'air'); g.where(c - 15, m - 15, z - 1, c + 15, m + 15, z, disc(12.4, 14.4), PLATE); g.where(c - 13, m - 13, z, c + 13, m + 13, z, disc(-1, 12.6), 'sunkeeper_glass'); g.where(c - 13, m - 13, z - 1, c + 13, m + 13, z - 1, disc(4.4, 5.6), BRASS)
    g.where(c - 13, m - 13, z - 1, c + 13, m + 13, z - 1, lambda X, Y, Z: (np.hypot(X - c, Y - m) > 6) & (np.hypot(X - c, Y - m) < 12.4) & (abs(np.sin(np.arctan2(Y - m, X - c) * 4)) < .2), BRASS)
    # the altar
    g.cyl(c, fl, c, 3, 1, 'warm_window'); g.ring(c, fl, c, 4, BRASS); g.mark('altar', c, fl + 1, c); g.mark('boss:sunkeeper', c, fl + 1, c + 14)
    # above: the wheel of the chain, and rings of brass that hang from it
    g.where(c - 11, fl + 30, c - 5, c + 11, fl + 42, c + 5, lambda X, Y, Z: np.hypot(Y - fl - 35, Z - c) <= 4.4, PLATE); g.where(c - 8, fl + 28, c - 7, c + 8, fl + 42, c + 7, lambda X, Y, Z: (np.hypot(Y - fl - 35, Z - c) <= 5.6) & (abs(X - c) % 3 < 2), 'cut_copper')
    chain(g, c, 90, 115, c, PLATE, 2); [chain(g, c + i, 86, 115, c + j) for i, j in ((-14, 0), (14, 0), (0, -14), (0, 14))]
    y = fl + 24; g.ring(c, y, c, 17, BRASS); g.ring(c, y + 1, c, 8, BRASS)
    for i in range(6): p, r = at(c, c, 17, i * TAU / 6); g.line((p, y, r), (c, y + 5, c), BRASS)
    for i in range(12): x, z = at(c, c, 17 if i % 3 else 8, (i + .3) * TAU / 12); v = y - 5 - i % 3 * 2; g.box(x, v, z, x, y, z, 'chain'); g.sphere(x, v, z, 1.6 + i % 2 * .5, 'lamp_core' if i % 2 else 'warm_window')
    # the court below, the lift and the stair
    g.cyl(c, 0, c, 30, 1, mix(('palestone_brick', 4), ('soot_brick', 1))); g.box(c - 5, 0, 0, c + 5, 0, 26, 'palestone_brick'); g.cyl(c, 0, c, 6, 1, 'warm_window'); g.ring(c, 0, c, 12, BRASS); g.cyl(c, 1, c, 47, 12, None)
    for i in range(10): x, z = at(c, c, 26, i * TAU / 10); g.box(x, 1, z, x, 4 + i % 3, z, 'palestone_brick'); g.set(x, 5 + i % 3, z, LAMP)
    stair_tower(g, c, 8, 0, 3, TAU / 4, 'palestone_brick', 'embersteel_grate', 'palestone_brick', doors=(0, 3)); g.box(c - 1, 1, 13, c + 1, 3, 17, 'air')
    g.box(c - 2, fl, 13, c + 2, fl, 18, 'palestone_brick'); g.box(c - 2, fl + 1, 12, c + 2, fl + 5, 20, 'air'); [g.box(c + s, fl, 12, c + s, fl + 5, 14, 'palestone_brick') for s in (-3, 3)]; g.box(c - 3, fl + 6, 12, c + 3, fl + 6, 16, 'palestone_brick')
    for y in (0, fl): g.set(c + 5, y, 19, 'palestone_brick'); g.set(c + 5, y + 1, 19, PLATE); g.set(c + 5, y + 2, 19, 'lift_down'); g.set(c + 5, y + 3, 19, 'lift_up'); g.set(c + 5, y + 4, 19, LAMP)
    for x in (c - 9, c + 9): g.box(x, 0, 18, x, cy - b + 6, 18, 'iron_bars')
    g.mark('sign:THE SUN TEMPLE. Right-click the panel with the arrow up.', c + 3, 1, 21); g.box(c - 18, 1, c - 10, c - 10, 14, c - 2, 'air'); g.mark('waystation', c - 14, 1, c - 6)
    for x, z, n in ((c + 16, c + 8, 'lamplighter'), (c - 10, c + 16, 'gimbal')): g.mark(f'mob:{n}', x, 1, z)
    for i in range(12): x, z = at(c, c, 33, (i + .5) * TAU / 12); g.light(x, fl + 9, z, 13)


# --- the small places -------------------------------------------------------------------------------------------------
@prefab('winter_garden', (69, 56, 69), base=(34, 4, 34))
def winter_garden(g):
    """A house of blue glass for roses. Four towers, a chest in each."""
    c, G, r = 34, 4, 15; W = mix(('rime_brick', 6), ('palestone_brick', 2), ('packed_ice', 1)); g.where(0, 0, 0, 68, G, 68, lambda X, Y, Z: np.hypot(X - c, Z - c) < 32 + 2 * g.noise(X, Z, 9, 1), mix(('packed_ice', 3), ('snow_block', 3), ('blue_ice', 1)))
    g.disc(c, G, c, 18, 'rime_brick'); g.box(c - 2, G, c, c + 2, G, 67, mix(('palestone_brick', 3), ('snow_block', 1)))
    pol(g, c, c, 0, r, G + 1, G + 7, 'air'); g.dome(c, G + 7, c, r + 1, 'rime_glass', t=1, h=17, inside='air'); pol(g, c, c, r, r + 1.6, G + 1, G + 7, 'rime_glass'); pol(g, c, c, r - .3, r + 2, G + 1, G + 7, W, lambda d, a, Y: (abs(off(a * 12, 0)) < .8) | (Y == G + 1) | (Y == G + 7))
    g.where(c - 17, G + 7, c - 17, c + 17, G + 25, c + 17, lambda X, Y, Z: (abs(np.sqrt((X - c) ** 2 + ((Y - G - 7) * .94) ** 2 + (Z - c) ** 2) - r - .8) < .8) & (abs(off(np.arctan2(Z - c, X - c) * 12, 0)) < .55), W); g.cyl(c, G + 23, c, 4, 2, W); g.cone(c, G + 25, c, 4, 12, 'oster_tiles'); g.box(c, G + 37, c, c, G + 41, c, 'blue_ice')
    for i in range(4):
        a = i * TAU / 4 + TAU / 8; x, z = at(c, c, 22, a); h = 20 + i % 2 * 8; g.cyl(x, G, z, 5, h, W, t=2); g.cyl(x, G + 1, z, 3, h - 1, 'air'); pol(g, x, z, 3.6, 5.5, G + 4, G + h - 4, 'rime_glass', lambda d, b, Y: (abs(off(b * 4, 0)) < 1) & (Y % 7 < 4)); g.ring(x, G + h // 2, z, 6, 'palestone_brick'); g.cone(x, G + h, z, 6, 14, 'oster_tiles'); g.box(x, G + h + 13, z, x, G + h + 16, z, 'blue_ice')
        p = at(c, c, 14, a); s = at(c, c, 19, a); g.line((p[0], G, p[1]), (s[0], G, s[1]), 'rime_brick', 1.4); [g.line((p[0], G + k, p[1]), (s[0], G + k, s[1]), 'air', 1.2) for k in (2, 3)]; g.line((p[0], G, p[1]), (s[0], G, s[1]), 'rime_brick', 1.4); g.set(x, G + 5, z, 'soul_lantern[hanging=true]'); g.set(x, G + 6, z, 'chain'); g.box(x - 3, G + 7, z, x + 3, G + 7, z, 'rime_brick'); g.mark('chest', *(lambda e: (e[0], G + 1, e[1]))(at(c, c, 24, a)))
    g.arch(c, G + 1, c + 16, 5, 6, 'palestone_brick', 'south', deep=3); g.box(c - 2, G + 1, c + 12, c + 2, G + 5, c + 18, 'air'); [g.set(c + s, G + 6, c + 18, LAMP) for s in (-3, 3)]
    for i in range(6):   # roses, red and in bloom
        a = (i + .5) * TAU / 6; x, z = at(c, c, 10, a)
        if abs(off(a, TAU / 4)) < .3: continue
        g.cyl(x, G + 1, z, 2, 1, 'palestone_brick'); g.cyl(x, G + 1, z, 1, 1, 'pale_moss'); g.line((x, G + 2, z), (x + i % 3 - 1, G + 5, z), LOG); g._cloud(x + i % 3 - 1, G + 6, z, 2.4, ('cherry_leaves', 'regions_unexplored:golden_larch_leaves')[i % 2], .7); [g.set(x + p, G + 2, z + q, 'rose_bush[half=lower]') or g.set(x + p, G + 3, z + q, 'rose_bush[half=upper]') for p, q in ((1, 0), (-1, 0), (0, 1))]
    g.cyl(c, G + 1, c, 4, 1, 'palestone_brick', t=1); g.cyl(c, G + 1, c, 3, 1, 'blue_ice'); g.cyl(c, G + 2, c, 1, 4, 'packed_ice'); [g.box(c + i, G + 5, c + j, c + i, G + 5, c + j, 'rime_glass') for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1), (2, 0), (-2, 0), (0, 2), (0, -2))]; [g.box(c + i, G + 2, c + j, c + i, G + 4, c + j, 'rime_glass') for i, j in ((3, 0), (-3, 0), (0, 3), (0, -3))]; [g.set(c + i, G + 5, c + j, 'rime_glass') for i, j in ((3, 0), (-3, 0), (0, 3), (0, -3))]
    g.box(c + 6, G + 1, c + 8, c + 7, G + 1, c + 8, 'spruce_slab[type=top]'); g.set(c + 6, G + 2, c + 8, 'candle[candles=3,lit=true]'); g.set(c + 5, G + 1, c + 8, 'spruce_stairs[facing=west]'); g.set(c + 8, G + 1, c + 8, 'spruce_stairs[facing=east]')
    for x, z in ((c - 6, c + 4), (c + 7, c - 3)): g.mark('mob:rime_crab', x, G + 1, z)
    g.mark('mob:dripper', c - 24, G + 1, c + 4); g.box(c + 7, G + 1, c + 20, c + 17, G + 14, c + 30, 'air'); g.box(c + 8, G, c + 21, c + 16, G, c + 29, 'rime_brick'); g.mark('waystation', c + 12, G + 1, c + 25)


@prefab('light_river_bend', (63, 30, 63), base=(31, 6, 31))
def light_river_bend(g):
    """The river comes out of the rock, makes a bend and runs under a wooden bridge."""
    c, G = 31, 6; bed = lambda Z: c + 11 * np.sin(Z * .105 + .6); land = lambda X, Z: np.hypot(X - c, Z - c) < 29 + 2 * g.noise(X, Z, 9, 2)
    g.where(0, 0, 0, 62, G - 1, 62, lambda X, Y, Z: land(X, Z), 'ash'); g.where(0, G, 0, 62, G, 62, lambda X, Y, Z: land(X, Z), mix(('pale_moss', 6), ('ash', 1)))
    g.where(0, 2, 0, 62, G, 62, lambda X, Y, Z: land(X, Z) & (abs(X - bed(Z)) < 7.6 - (G - Y) * .9), 'air'); g.where(0, 2, 0, 62, G - 1, 62, lambda X, Y, Z: land(X, Z) & (abs(X - bed(Z)) < 7.6 - (G - Y) * .9), 'sunstream')
    g.where(8, G, 2, 40, G + 10, 14, lambda X, Y, Z: ((X - bed(5)) / 12) ** 2 + ((Y - G) / 10) ** 2 + ((Z - 5) / 5) ** 2 < 1, ROCK); x = round(float(bed(11))); g.box(x - 2, G, 6, x + 2, G + 6, 11, 'air'); g.box(x - 2, G, 9, x + 2, G + 6, 9, 'sunfall'); g.box(x - 2, G - 1, 6, x + 2, G - 1, 11, 'sunstream')
    z = 40; x = round(float(bed(z))); g.bridge((x - 11, G, z), (x + 11, G, z), 'lampwood_planks', 3, 'dark_oak_fence', sag=-2, lamps=None)
    z = 24; x = round(float(bed(z))); g.box(x - 11, G + 1, z - 1, x - 3, G + 1, z + 1, 'lampwood_planks_slab[type=bottom]'); [g.box(q, 1, z + s, q, G, z + s, LOG) for q in (x - 3, x - 7) for s in (-1, 1)]; g.set(x - 3, G + 2, z - 1, 'lantern'); g.set(x - 10, G + 2, z - 1, 'barrel[facing=up]')
    for x, z in ((8, 26), (47, 18), (50, 44), (14, 48), (43, 30)): g.line((x, G + 1, z), (x + 1, G + 8, z), LOG); [g.line((x + 1, G + 8, z), (x + 1 + 3 * math.cos(a), G + 11, z + 3 * math.sin(a)), 'warm_window') for a in (0, 1.05, 2.1, 3.14, 4.2, 5.25)]; g.set(x + 1, G + 9, z, 'lamp_vein')
    for i in range(40):
        x, z = (int(v) for v in g.rng.integers(6, 57, 2))
        if g.get(x, G, z) in ('pale_moss', 'buried_sun:pale_moss'): g.soft(x, G + 1, z, ('lampwood_sprout', 'regions_unexplored:yellow_snowbelle', 'regions_unexplored:orange_snowbelle')[i % 3])
    g.mark('mob:light_ray', 40, G + 3, 36)


@prefab('slag_lake', (61, 30, 61), base=(30, 5, 30))
def slag_lake(g):
    """A lake of burning slag with an iron jetty. Carps swim in it."""
    c, G = 30, 5; land = lambda X, Z: np.hypot(X - c, Z - c) < 28 + 2 * g.noise(X, Z, 9, 1); lake = lambda X, Z: np.hypot(X - c, (Z - c) * 1.15) - 17 - 3 * g.noise(X, Z, 11, 5)
    g.where(0, 0, 0, 60, G, 60, lambda X, Y, Z: land(X, Z), mix(('scorched_slag', 4), ('slagstone', 3), ('blackstone', 1))); g.where(0, G + 1, 0, 60, G + 1, 60, lambda X, Y, Z: (lake(X, Z) > 0) & (lake(X, Z) < 2.4) & (g.noise(X, Z, 5, 7) > -.1), mix(('slagstone', 3), ('magma_block', 1)))
    g.where(0, 2, 0, 60, G, 60, lambda X, Y, Z: lake(X, Z) < -(G - Y) * 1.3, 'lava')
    g.box(c - 1, G + 1, c + 4, c + 1, G + 1, c + 24, 'embersteel_grate'); g.box(c - 3, G + 1, c + 2, c + 3, G + 1, c + 5, 'embersteel_grate'); [g.box(x, 2, z, x, G, z, PLATE) for x in (c - 1, c + 1) for z in range(c + 4, c + 18, 4)]; [(g.set(x, G + 2, c + 5, 'dark_oak_fence'), g.set(x, G + 3, c + 5, LAMP)) for x in (c - 3, c + 3)]; g.box(c - 1, G + 1, c + 25, c + 1, G + 1, c + 25, 'embersteel_plate_stairs[facing=north]')
    for x, z, h in ((8, 20, 13), (50, 14, 18), (52, 40, 11), (13, 46, 9)): g.cone(x, G + 1, z, 3 + h * .1, h, ramp(G, G + h, 'slagstone', 'blackstone', 'magma_block', 'scorched_slag'), r2=.4)
    for x, z in ((14, 12), (47, 48), (9, 34)): g.sphere(x, G + 1, z, 2.4, mix(('slagstone', 3), ('embersteel_ore', 2)))
    g.mark('mob:slagback', 48, G + 1, 28); g.mark('mob:bellows_toad', 16, G + 1, 50)


@prefab('pale_grove', (49, 36, 49), base=(24, 3, 24))
def pale_grove(g):
    """A ring of white trees around an old lamp. Sunwort grows between them."""
    c, G = 24, 3; g.where(0, 0, 0, 48, G, 48, lambda X, Y, Z: np.hypot(X - c, Z - c) < 22 + 2 * g.noise(X, Z, 8, 1), mix(('pale_moss', 7), ('ash', 1)))
    for i in range(7): a = i * TAU / 7 + .3; x, z = at(c, c, 15, a); h = 12 + i % 3 * 3; q = at(c, c, 12, a); g.line((x, G + 1, z), (q[0], G + h, q[1]), LOG, 1); g._cloud(q[0], G + h + 2, q[1], 5, 'lampwood_leaves', .55); g.line((x, G + 1, z), at(c, c, 18, a + .2)[:1] + (G + 1,) + at(c, c, 18, a + .2)[1:], LOG)
    g.cyl(c, G + 1, c, 3, 1, 'palestone_brick'); g.box(c, G + 2, c, c, G + 5, c, 'palestone_brick_wall'); g.set(c, G + 6, c, 'lamp_vein'); g.ring(c, G + 6, c, 2, PLATE, axis='z')
    for i in range(70):
        x, z = at(c, c, 5 + 14 * g.rng.random(), g.rng.random() * TAU)
        if g.free(x, G + 1, z): g.set(x, G + 1, z, 'sunwort_wild' if i % 3 else 'lampwood_sprout')
    g.mark('mob:snuffer', c + 6, G + 2, c - 5); g.mark('mob:lantern_snail', c - 6, G + 1, c + 6)


@prefab('quartz_cliff', (51, 40, 51), base=(25, 4, 25))
def quartz_cliff(g):
    """Big blades of ice with blue stones in them."""
    c, G = 25, 4; g.where(0, 0, 0, 50, G, 50, lambda X, Y, Z: np.hypot(X - c, Z - c) < 23 + 2 * g.noise(X, Z, 8, 1), mix(('snow_block', 5), ('packed_ice', 2))); Q = mix(('packed_ice', 12), ('blue_ice', 2), ('frost_quartz_ore', 1))
    for x, z, dx, dz, h, r in ((c, c - 8, 4, 2, 32, 4), (c - 9, c - 3, -5, 3, 22, 3.2), (c + 9, c - 4, 6, 4, 25, 3.4), (c - 14, c + 7, -3, 5, 14, 2.4), (c + 15, c + 6, 3, 5, 16, 2.6), (c - 4, c - 15, -3, -4, 18, 2.8), (c + 8, c - 15, 4, -3, 13, 2.2)):
        for k in range(h): t = k / h; g.disc(x + dx * t, G + 1 + k, z + dz * t, r * (1 - t) ** .7 + .3, Q)
    for x, z in ((c - 3, c + 6), (c + 5, c + 9), (c - 11, c + 15), (c + 12, c - 12)): g.sphere(x, G + 1, z, 2, mix(('packed_ice', 2), ('frost_quartz_ore', 2)))
    g.mark('mob:rime_crab', c, G + 1, c + 14); g.mark('mob:dripper', c + 6, G + 1, c + 4)


spread('winter_garden', ['winter_garden'], zones=['ice_edge']); spread('light_river', ['light_river_bend'], zones=['light_river'], y='surface'); spread('slag_fields', ['slag_lake'], zones=['slag_fields']); spread('pale_forest', ['pale_grove'], zones=['pale_forest']); spread('ice_edge', ['quartz_cliff'], zones=['ice_edge'])


# --- what stands about on the land ---------------------------------------------------------------------------------------
@prefab('trestle', size=(25, 14, 5))
def trestle(g):
    pipe(g, (0, 10, 2), (24, 10, 2))
    for x in (3, 12, 21): g.line((x, 0, 0), (x, 9, 1), 'dark_oak_log'); g.line((x, 0, 4), (x, 9, 3), 'dark_oak_log'); g.box(x, 5, 1, x, 5, 3, 'dark_oak_log[axis=z]'); g.box(x, 9, 1, x, 9, 3, 'embersteel_plate')
    g.set(12, 12, 2, 'stoke_lantern')


@prefab('slag_heap', size=(13, 8, 13))
def slag_heap(g): g.cone(6, 0, 6, 6, 7, mix(('slagstone', 5), ('scorched_slag', 3), ('slag_glass', 2), ('embersteel_ore', 1)), r2=1); g.erode(.25, 4)


@prefab('steam_vent', size=(7, 5, 7), base=(3, 0, 3))
def steam_vent(g): g.cyl(3, 0, 3, 3, 1, ROCK); g.ring(3, 1, 3, 2, 'slagstone', t=1); g.cyl(3, 0, 3, 1, 1, 'steam_grate'); g.set(1, 1, 3, 'magma_block'); g.set(3, 1, 1, 'air')


@prefab('icicle', size=(5, 16, 5), base=(2, 15, 2))
def icicle(g): h = 8 + int(g.rng.integers(0, 7)); g.cone(2, 15 - h, 2, .4, h + 1, mix(('packed_ice', 3), ('rime_ice', 2)), r2=2.2)


@prefab('old_cart', size=(9, 6, 7))
def old_cart(g): g.box(0, 0, 3, 8, 0, 3, 'rail[shape=east_west]'); g.box(2, 1, 1, 6, 3, 5, 'embersteel_plate'); g.box(3, 2, 2, 5, 4, 4, mix(('coal_block', 3), ('raw_iron_block', 1), ('slagstone', 1))); g.erode(.1, 3, above=2)


@prefab('chain_stump', size=(9, 12, 9))
def chain_stump(g): g.cyl(4, 0, 4, 3, 2, 'soot_brick'); chain(g, 4, 2, 10, 4, 'embersteel_plate', 1); g.box(6, 0, 4, 8, 1, 5, 'embersteel_plate')


@prefab('ember_spire', size=(9, 20, 9))
def ember_spire(g): g.cone(4, 0, 4, 4, 18, ramp(0, 18, 'slagstone', 'blackstone', 'magma_block', 'scorched_slag'), r2=.4); g.set(4, 18, 4, 'magma_block')


@prefab('basalt_organ', size=(11, 16, 9))
def basalt_organ(g):
    for x in range(1, 10):
        for z in range(1, 8): h = int(3 + 10 * max(0, 1 - ((x - 5) / 5.5) ** 2 - ((z - 4) / 5) ** 2) + g.rng.integers(0, 3)); g.box(x, 0, z, x, h, z, 'basalt[axis=y]') if (x - 5) ** 2 / 22 + (z - 4) ** 2 / 13 < 1 else None


@prefab('ice_spike', size=(9, 22, 9))
def ice_spike(g): g.line((4, 0, 4), (6, 19, 5), 'packed_ice', 1.2); g.cone(4, 0, 4, 3.4, 9, mix(('packed_ice', 3), ('blue_ice', 1), ('rime_ice', 1)), r2=1.5)


@prefab('frozen_cart', size=(9, 7, 7))
def frozen_cart(g): g.box(2, 1, 1, 6, 3, 5, 'spruce_planks'); g.box(3, 2, 2, 5, 3, 4, 'white_wool'); g.box(1, 0, 0, 7, 1, 6, 'snow_block'); g.box(3, 4, 2, 5, 4, 4, 'packed_ice'); g.set(4, 5, 3, 'packed_ice'); g.set(7, 2, 3, 'spruce_fence')


@prefab('buried_house', size=(13, 11, 11))
def buried_house(g): g.house(2, 0, 2, 10, 8, h=2, wall='white_terracotta', roof='spruce_planks', base='stone_bricks', smoke=False, furnish=False); g.where(0, 0, 0, 12, 4, 10, lambda X, Y, Z: Y < 1 + 2.4 * abs(np.sin(X * .6)) + 1.5 * (Z < 4), 'snow_block')


@prefab('waymark', size=(3, 6, 3))
def waymark(g): g.box(1, 0, 1, 1, 3, 1, 'palestone_brick_wall'); g.set(1, 4, 1, 'stoke_lantern'); g.set(1, 0, 1, 'palestone_brick')


@prefab('lampwood_tree', size=(13, 17, 11), base=(4, 0, 5))
def lampwood_tree(g):
    h = 8 + int(g.rng.integers(0, 4)); g.line((4, 0, 5), (7, h, 5), 'lampwood_log', .7); g.line((5, h - 3, 5), (9, h, 7), 'lampwood_log'); g.line((6, h - 2, 5), (8, h + 1, 3), 'lampwood_log')
    for x, y, z, r in ((8, h + 1, 5, 3.6), (9, h, 7, 2.6), (8, h + 2, 3, 2.6)): g._cloud(x, y, z, r, 'lampwood_leaves', .55)


@prefab('lampwood_giant', size=(25, 32, 23), base=(8, 0, 11))
def lampwood_giant(g):
    g.line((8, 0, 11), (13, 22, 11), 'lampwood_log', 2); [g.line((8, 1, 11), (8 + 6 * math.cos(a), 0, 11 + 6 * math.sin(a)), 'lampwood_log', .8) for a in (.5, 1.9, 3.2, 4.4, 5.6)]
    for a, y, l in ((.4, 15, 8), (2.4, 17, 6), (4.0, 18, 7), (5.5, 14, 8)): x, z = 12 + l * math.cos(a), 11 + l * math.sin(a); g.line((11, y, 11), (x, y + 5, z), 'lampwood_log', .8); g._cloud(x, y + 6, z, 5, 'lampwood_leaves', .5)
    g._cloud(14, 25, 11, 7, 'lampwood_leaves', .5)


@prefab('lampwood_fallen', size=(15, 5, 7))
def lampwood_fallen(g): g.line((1, 1, 2), (13, 1, 4), 'lampwood_log[axis=x]', 1); g.set(4, 3, 3, 'pale_moss'); g.set(8, 3, 3, 'brown_mushroom'); g._cloud(12, 2, 4, 2, 'lampwood_leaves', .8)


@prefab('light_lily', size=(9, 13, 9), base=(4, 0, 4))
def light_lily(g): g.line((4, 0, 4), (5, 8, 4), 'lampwood_log'); [g.line((5, 8, 4), (5 + 3 * math.cos(a), 11, 4 + 3 * math.sin(a)), 'warm_window') for a in (0, 1.05, 2.1, 3.14, 4.2, 5.25)]; g.set(5, 9, 4, 'lamp_core')


@prefab('ember_crystal', size=(11, 15, 11), base=(5, 0, 5))
def ember_crystal(g): [g.line((5, 0, 5), (5 + r * math.cos(a), h, 5 + r * math.sin(a)), m, w) for a, r, h, m, w in ((0, 1, 13, 'slag_glass', 1.3), (1.5, 4, 8, 'orange_stained_glass', .8), (3.4, 4, 9, 'slag_glass', .8), (5, 4, 6, 'red_stained_glass', .8))]; g.sphere(5, 0, 5, 2, 'magma_block')


@prefab('slag_pool', (15, 6, 15), base=(7, 3, 7))
def slag_pool(g):
    g.where(0, 0, 0, 14, 3, 14, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < 6.6, 'slagstone'); g.where(0, 2, 0, 14, 3, 14, lambda X, Y, Z: np.hypot(X - 7, (Z - 7) * 1.2) < 4.6 + Y - 3, 'lava'); g.where(0, 4, 0, 14, 4, 14, lambda X, Y, Z: (np.hypot(X - 7, (Z - 7) * 1.2) > 4.8) & (np.hypot(X - 7, Z - 7) < 6.4) & (g.noise(X, Z, 4, 3) > 0), mix(('slagstone', 3), ('magma_block', 1)))


@prefab('ember_rock', (9, 7, 9), base=(4, 1, 4))
def ember_rock(g): g.sphere(4, 2, 4, 3.2, mix(('slagstone', 5), ('embersteel_ore', 2), ('blackstone', 1))); g.sphere(2, 1, 6, 1.6, mix(('slagstone', 3), ('embersteel_ore', 1)))


@prefab('quartz_rock', (9, 9, 9), base=(4, 1, 4))
def quartz_rock(g): g.sphere(4, 2, 4, 2.8, mix(('packed_ice', 4), ('frost_quartz_ore', 2))); g.cone(4, 3, 4, 1.6, 5, 'packed_ice', r2=.3)


site('city', 'Stoke, the Warm City', 0, 0, y=112, pad=14, icon='city', safe=True, known=True, hint='Safe and warm. Everything you need stands around the market.')
site('long_chain', 'The Long Chain', 0, at=(0, 208), y='roof', pad=2, icon='tower', road=False, hint='Follow it south to the Sun Temple.')
site('temple', 'The Sun Temple', 0, at=(0, 400), pad=8, icon='boss', known=True, hint='A white hall under the roof. The altar shows the Noon Bell.')
