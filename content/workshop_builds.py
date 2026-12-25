"""Everything that stands in the Workshop: the house with its yard, the Toy Dump, the Giant's Yard, and what grows on the islands."""
import math
import numpy as np
from wk import *

PINE, CHALK, BLUE, MOSS, IRON, FORGE = '#d9b77e', '#f4f1ea', '#2f5d8c', '#6e8b4a', '#4b4f55', '#e0762f'
PAPER, LINE, INK, BRASS, COPPER, DARK = '#ece5d3', '#4f9be0', '#26262e', '#c99a3c', '#b8683c', '#8a5f35'


def wire(x, y, z, w, h, d, c=LINE, t=.7):
    """The twelve edges of a box that is not there yet."""
    X, Y, Z = x + w - t, y + h - t, z + d - t
    return [B((x, a, b), (w, t, t), c, 'glow', True) for a in (y, Y) for b in (z, Z)] + [B((a, y, b), (t, h, t), c, 'glow', True) for a in (x, X) for b in (z, Z)] + [B((a, b, z), (t, t, d), c, 'glow', True) for a in (x, X) for b in (y, Y)]


TAG = lambda x, y, z: P('tag', (x, y, z), [B((-.3, -2, -.3), (.6, 2, .6), '#8a6a34', 'plain'), B((-2, -7, -.3), (4, 5, .8), CHALK, 'letters')], role='sway')
EYES = lambda y, z, gap=3, c=LINE: [B((s * gap - 1, y, z), (2, 3, 1), c, 'glow', True) for s in (-1, 1)]


def nearly(anvil=True, hand=None, small=False):
    """Four blocks tall, one arm too few. hand: the colour of the arm he gets."""
    P1, P2, H = '#7a5a3c', '#5d4630', '#8a8f96'
    out = [P('body', (0, 22, 0), [B((-14, 2, -9), (28, 24, 18), P1, 'wood'), B((-15, 6, -10), (30, 3, 20), IRON, 'metal'), B((-15, 19, -10), (30, 3, 20), IRON, 'metal'), B((-10, -3, -7), (20, 6, 14), P2, 'wood'), B((-12, 25, -8), (24, 4, 16), P2, 'wood'), B((-6, 9, -10.5), (12, 11, 2), '#2f3237', 'metal'),
                                  *([B((-4, 10.5, -11.4), (8, 8, 1.6), FORGE, 'glow', True), B((-2, 12.5, -12), (4, 4, 1), '#fff0b0', 'glow', True)] if not small else wire(-4, 10.5, -11.6, 8, 8, 1.6)), B((-12, 9, 9), (24, 9, 4), '#c9a35c', 'cloth')], role='body'),
           P('head', (0, 50, -2), [B((-7, 0, -7), (14, 11, 13), PINE, 'wood'), B((-8, 9, -8), (16, 3, 15), IRON, 'metal'), B((-5, 4, -7.6), (3, 3, 1), '#ffd45a', 'glow', True), B((2, 4, -7.6), (3, 3, 1), '#ffd45a', 'glow', True), B((-5, 7.4, -7.8), (3.4, 1, 1), DARK, 'plain'), B((2, 8, -7.8), (3.4, 1, 1), DARK, 'plain'), B((-6, -4, -8), (12, 6, 4), '#c9a35c', 'fur')], role='head'),
           P('arm_r', (-19, 45, 0), [B((-6, -6, -6), (12, 12, 12), IRON, 'metal'), B((-4, -22, -4), (8, 18, 8), P1, 'wood'), B((-6, -37, -6), (12, 16, 12), H, 'metal'), *[B((-6 + 3.2 * i, -42, -7), (2.6, 7, 5), H, 'metal') for i in range(4)], B((5, -36, -7), (3, 8, 4), H, 'metal')], role='arm')]
    if hand: out.append(P('arm_l', (18, 45, 0), [B((-4, -4, -4), (8, 8, 8), IRON, 'metal'), B((-3, -18, -3), (6, 15, 6), P1, 'wood'), B((-4, -28, -4), (8, 10, 8), hand, 'metal'), *[B((-4 + 2.8 * i, -32, -4), (2, 5, 4), hand, 'metal') for i in range(3)]], role='arm'))
    else: out.append(P('hooks', (15, 45, 0), [B((0, -4, -5), (3, 7, 10), IRON, 'metal'), *[B((2, -6, z), (4, 1.6, 1.6), H, 'metal') for z in (-4, -.8, 2.4)], *[B((5, -6, z), (1.6, 4, 1.6), H, 'metal') for z in (-4, -.8, 2.4)]] + wire(2, -28, -4, 8, 27, 8)))
    if anvil: out.append(P('anvil', (12, 52, 0), [B((-5, 0, -7), (10, 3, 14), '#33363b', 'metal'), B((-3, 3, -4), (6, 4, 8), '#33363b', 'metal'), B((-6, 7, -10), (12, 5, 18), '#44484f', 'metal'), B((-2.5, 8, -15), (5, 3, 6), '#44484f', 'metal')], parent='body', role='sway'))
    return out + [P(f'leg_{a}', (s * 7, 22, 0), [B((-5, -12, -5), (10, 13, 10), P2, 'wood'), B((-6, -22, -8), (12, 10, 15), IRON if s < 0 else P1, 'metal' if s < 0 else 'wood')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]


STONE = mix(('stone', 5), ('andesite', 2), ('chalk_rock', 1))
ROCK = mix(('chalk_rock', 6), ('stone', 2), ('calcite', 1))
ORES = mix(('chalk_rock', 60), ('stone', 18), ('calcite', 9), ('tack_ore', 4), ('zinc_ore', 1.5), ('copper_ore', 1.5))
FLOOR = mix(('pine_board', 7), ('spruce_planks', 1), ('sawdust', 1))
GONE = mix(('drawn_board', 5), ('blueprint_tile', 1))


MEANT = [('*', None, 'loose:chalk_rock', 'crumbs that float around an island'), ('*', None, 'loose:leaves', 'the end of a branch'), ('*', None, 'hangs:chain', 'ropes drawn aslant'),
         ('home', None, 'edge', 'the rim of the island: who falls is put back (Workshop.java)'), ('toy_dump', None, 'edge', 'the rim of the island'), ('first_pines', None, 'edge', 'the rim of the island'), ('first_ropes', None, 'edge', 'the rim of the island'), ('first_paper', None, 'edge', 'the rim of the island'), ('yard', None, 'edge', 'the rim of the island')]


def isle(g, cx, y, cz, rx, rz, depth, top, under, rock, seed=0, amp=0, keep=0, rough=.1):
    """A floating rock. amp: hills towards the rim, keep: radius that stays flat. Returns the height map."""
    X, Z = np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij')
    d = np.hypot((X - cx) / rx, (Z - cz) / rz) * (1 + rough * (.6 - g.noise(X, Z, min(rx, rz) * .5, seed) * 1.3 - (rough > .1) * .5 * g.noise(X, Z, 6, seed + 9))) if rough > .1 else np.hypot((X - cx) / rx, (Z - cz) / rz) * (1 - .1 * g.noise(X, Z, min(rx, rz) * .5, seed)); flat = np.clip((np.hypot(X - cx, Z - cz) - keep) / 8, 0, 1)
    H = y + np.rint(amp * flat * (g.noise(X, Z, 13, seed + 1) * .7 + .3) * np.clip((1 - d) * 4, 0, 1)).astype(int); q = np.clip(1 - d * d, 0, 1)
    L = np.rint(y - depth * q ** .62 - 5 * np.clip(g.noise(X, Z, 5, seed + 2), 0, 1) * q ** .3 - 1); ok = d < 1; H = np.where(ok, H, -99)
    a = (0, 0, 0, *(n - 1 for n in g.size)); f = lambda t: (lambda x, Y, z: ok[x, z] & (Y >= L[x, z]) & t(Y, H[x, z]))
    g.where(*a[:4], y + amp + 2, a[5], f(lambda Y, h: Y < h - 3), rock); g.where(0, y - 6, 0, a[3], y + amp + 2, a[5], f(lambda Y, h: (Y >= h - 3) & (Y < h)), under); g.where(0, y - 2, 0, a[3], y + amp + 2, a[5], f(lambda Y, h: Y == h), top)
    return H


def crumbs(g, cx, y, cz, r, m, top, n=9, seed=1):
    """Pieces that broke off the rim and stayed in the air."""
    q = np.random.default_rng(seed)
    for i in range(n):
        a = i / n * 6.28 + q.random() * .5; k = 1.2 + q.random() * 1.8; d = r + 1 - k + q.random() * 2; x, Y, z = round(cx + math.cos(a) * d), round(y - 3 - q.random() * 16), round(cz + math.sin(a) * d)
        if g.get(x, Y, z) is None: g.sphere(x, Y, z, k, m, squash=1.2); g.disc(x, Y + round(k), z, max(1, k - .6), top)


def strew(g, H, m, chance, r0=0, r1=999, c=None, free=True):
    """Plants on the ground, by chance per cell."""
    cx, cz = c or (g.base[0], g.base[2])
    for x in range(g.size[0]):
        for z in range(g.size[2]):
            if H[x, z] > 0 and r0 <= math.hypot(x - cx, z - cz) <= r1 and g.rng.random() < chance and g.get(x, H[x, z] + 1, z) is None and str(g.get(x, H[x, z], z)).split(':')[-1].split('[')[0] not in ('pine_board', 'sawdust', 'moss_brick', 'gravel', 'dirt_path', 'water', 'air', 'blueprint_tile', 'None', 'sand'): g.set(x, H[x, z] + 1, z, m)


def edges(g, x0, y0, z0, x1, y1, z1, m='drawn_board'):
    """Only the twelve lines of a box."""
    for a in (y0, y1):
        for b in (z0, z1): g.box(x0, a, b, x1, a, b, m)
        for b in (x0, x1): g.box(b, a, z0, b, a, z1, m)
    for a in (x0, x1):
        for b in (z0, z1): g.box(a, y0, b, a, y1, b, m)


def garland(g, p, q, n, sag, every, skip=0):
    """A rope that sags between two points, with flags and a lantern every so many under it."""
    at = lambda t: [round(p[i] + (q[i] - p[i]) * t / n - (sag * math.sin(t / n * math.pi) if i == 1 else 0)) for i in range(3)]; axis = 'x' if abs(q[0] - p[0]) > abs(q[2] - p[2]) else 'z'
    for t in np.linspace(0, n, n * 9 + 1): x, y, z = at(t); g.soft(x, y + 1, z, f'chain[axis={axis}]')
    for t in range(skip, n + 1 - skip): g.set(*at(t), f'{("red", "yellow", "white", "light_blue")[t % 4]}_wool' if t % every else 'lantern[hanging=true]')
def firm(g):
    """Sand and gravel over nothing would fall: the stone of the same colour instead."""
    for a, b in (('sand', 'sandstone'), ('red_sand', 'red_sandstone'), ('gravel', 'andesite')):
        k = [i for i, n in enumerate(g.names, 1) if n.partition(':')[2] == a or n == a]
        if k: m = np.isin(g.a, k); m[:, 1:] &= g.a[:, :-1] < 2; g.a[m] = g.id(b)
def pine(g, x, y, z, h=9): g.tree(x, y, z, 'spruce', h, log='pine_heartwood')
def drawn(g, x, y, z, h=6): g.tree(x, y, z, 'oak', h, log='paper_log', leaves='paper_leaves')


# --- small things for the outer isles ---------------------------------------------------------------------------------
def pf(id, size):
    return prefab(id, size)


@pf('drawn_tree', (11, 14, 11))
def _(g): drawn(g, 5, 1, 5, 6 + int(g.rng.random() * 3))
@pf('ink_puddle', (7, 2, 7))
def _(g): g.disc(3, 0, 3, 2.6, mix(('black_concrete', 5), ('black_glazed_terracotta', 0), ('blueprint_tile', 1)))

@pf('big_shaving', (9, 7, 5))
def _(g):
    for k in range(26): a = k * .42; r = 3.4 - k * .09; g.box(round(4 + math.cos(a) * r), max(1, round(3 + math.sin(a) * r)), 1, round(4 + math.cos(a) * r), max(1, round(3 + math.sin(a) * r)), 3, mix(('pine_board', 3), ('stripped_birch_wood', 1)))
@pf('stump_table', (7, 5, 7))
def _(g): g.cyl(3, 0, 3, 2, 3, 'pine_heartwood'); g.disc(3, 3, 3, 2.3, 'pine_board'); g.set(3, 4, 3, 'candle[candles=3,lit=true]'); g.set(2, 4, 3, 'flower_pot')
@pf('plank_pile', (7, 5, 4))
def _(g):
    g.box(0, 1, 0, 6, 1, 2, 'pine_board'); g.box(1, 2, 0, 6, 2, 1, 'pine_board'); g.box(1, 3, 1, 5, 3, 1, 'pine_board_slab[type=bottom]')

@pf('scaffold_bit', (9, 14, 9))
def _(g):
    for x, z in ((1, 1), (7, 1), (1, 7), (7, 7)): g.box(x, 1, z, x, 12, z, 'riveted_beam')
    for y in (5, 11): g.floor(1, y, 1, 7, 7, mix(('pine_board', 5), ('air', 1)))
    g.ladder(1, 1, 2, 11, 'south'); g.set(4, 6, 4, 'paper_lamp'); g.crates(5, 12, 5, 2)
@pf('spool', (7, 9, 7))
def _(g): g.disc(3, 1, 3, 3, 'pine_board'); g.cyl(3, 2, 3, 2, 5, mix(('white_wool', 3), ('light_blue_wool', 1))); g.disc(3, 7, 3, 3, 'pine_board')
@pf('glue_barrel', (7, 6, 7))
def _(g): g.cyl(3, 1, 3, 2, 3, 'barrel[facing=up]'); g.disc(3, 3, 3, 1, 'honey_block'); g.set(5, 1, 4, 'glue_spill'); g.set(5, 1, 3, 'glue_spill'); g.set(6, 1, 3, 'glue_spill'); g.set(5, 1, 2, 'glue_spill')
@pf('hanging_lamp_post', (5, 9, 5))
def _(g): g.lamp_post(2, 1, 1, 5, 'riveted_beam', 'lantern', 'south', 'moss_brick')
@pf('workshop_pine', (11, 18, 11))
def _(g): pine(g, 5, 1, 5, 8 + int(g.rng.random() * 5))
@pf('bean_pole', (5, 12, 5))
def _(g):
    g.box(2, 1, 2, 2, 10, 2, 'pine_heartwood')
    for y in range(2, 11, 2): g.set(1, y, 2, 'pine_board_slab[type=top]'); g.set(3, y, 2, 'pine_board_slab[type=top]'); g.set(2, y, 1, 'oak_leaves[persistent=true]')
    g.set(1, 1, 1, 'ladder_beans'); g.set(3, 1, 3, 'ladder_beans')


# --- the small sights, one for each kind of land ------------------------------------------------------------------------
@build('kite_mast', (15, 30, 15), base=(7, 1, 7))
def _(g):
    g.cone(7, 1, 7, 4, 3, 'moss_brick', r2=2); g.box(7, 2, 7, 7, 24, 7, 'pine_heartwood'); g.ladder(7, 2, 8, 20, 'south'); g.disc(7, 22, 7, 3, 'pine_board'); g.railing([(4, 23, 7), (5, 23, 5), (7, 23, 4), (9, 23, 5), (10, 23, 7), (9, 23, 9)], 'oak_fence'); g.box(7, 22, 8, 7, 22, 8, 'ladder[facing=south]'); g.box(7, 23, 7, 7, 27, 7, 'pine_heartwood'); g.banner(7, 27, 6, 'red', 'north', 4, 1, 'white'); g.set(5, 23, 7, 'lantern')
@build('giant_chair', (21, 46, 21), base=(10, 14, 10))
def _(g):
    G = 14; isle(g, 10, G, 10, 9, 9, 9, 'grass_block', 'dirt', ROCK, 6, rough=.2); [g.box(x, G - 2, z, x + 1, G + 10, z + 1, 'dark_oak_wood') for x in (4, 15) for z in (4, 15)]; g.box(3, G + 11, 3, 17, G + 12, 17, 'dark_oak_planks'); g.box(4, G + 13, 4, 16, G + 13, 16, 'red_wool'); [g.box(x, G + 13, 3, x + 1, G + 28, 4, 'dark_oak_wood') for x in (3, 16)]; [g.box(3, G + y, 3, 17, G + y + 1, 3, 'dark_oak_planks') for y in (18, 23, 28)]
    g.ladder(10, G + 1, 18, 13, 'south', 'rope_ladder'); g.box(10, G + 1, 17, 10, G + 10, 17, 'dark_oak_planks'); g.set(10, G + 13, 18, 'air'); g.set(6, G + 14, 6, 'floor_lamp')
@build('giant_pencil', (11, 30, 11), base=(5, 1, 5))
def _(g):
    """As tall as a tree, for Margie's quest."""
    g.cyl(5, 0, 5, 2.4, 1, 'pink_concrete'); g.cyl(5, 1, 5, 2.4, 2, 'iron_block'); g.cyl(5, 3, 5, 2.4, 17, mix(('yellow_concrete', 4), ('yellow_terracotta', 1))); g.cone(5, 20, 5, 2.6, 5, 'pine_board', r2=1); g.box(5, 25, 5, 5, 27, 5, 'black_concrete'); g.mark('find:giant_pencil', 9, 1, 5)


# --- the house ----------------------------------------------------------------------------------------------------------
def house(g, G):
    F = G + 1; PL, PI, HW = 'chalk_plaster', 'pine_board', 'pine_heartwood'
    # the forge hall
    g.box(45, G - 2, 33, 69, F, 63, 'moss_brick'); g.hollow(46, F, 34, 68, F + 12, 62, PL, floor=mix(('moss_brick', 3), ('stone_bricks', 2)), roof=None); g.walls(46, F, 34, 68, F + 4, 62, 'moss_brick')
    for x in range(46, 69, 11):
        for z in (34, 62): g.box(x, F, z, x, F + 12, z, 'riveted_beam')
    for z in range(34, 63, 7): g.box(46, F, z, 46, F + 12, z, 'riveted_beam'); g.box(46, F + 12, z, 68, F + 12, z, 'riveted_beam[axis=x]')
    g.hip(46, F + 13, 34, 68, 62, 'patched_copper', .75, 2, 8); g.box(51, F + 19, 42, 63, F + 21, 54, 'skylight'); g.box(52, F + 13, 43, 62, F + 20, 53, 'air')
    for z in (41, 48, 55): g.window(46, F + 6, z, 3, 4, 'west', 'skylight', 'moss_brick', bars='riveted_beam')
    g.window(52, F + 6, 34, 3, 4, 'north', 'skylight', 'moss_brick'); g.window(62, F + 6, 34, 3, 4, 'north', 'skylight', 'moss_brick'); g.arch(57, F + 1, 62, 7, 8, 'riveted_beam', 'south', style='flat'); g.window(50, F + 6, 62, 1, 3, 'south', 'skylight', 'moss_brick'); g.window(64, F + 6, 62, 1, 3, 'south', 'skylight', 'moss_brick')
    g.box(47, F + 1, 42, 50, F + 9, 54, 'moss_brick'); g.box(47, F + 10, 45, 49, F + 32, 51, 'bricks'); g.box(48, F + 30, 47, 48, F + 32, 49, 'air'); g.set(48, F + 30, 48, 'campfire[lit=true]'); g.walls(46, F + 33, 44, 50, F + 33, 52, 'riveted_beam')
    for x, z, k in ((62, 40, 6), (62, 56, 6), (55, 40, 6), (55, 58, 6), (59, 51, 6)): g.hanging_lamp(x, F + 11, z, k)
    g.tube(57, F + 12, 56, 2.6, 4, 'riveted_beam', inside='air'); g.disc(57, F + 12, 56, 2.6, 'riveted_beam'); [g.box(57 + a, F + 16, 56 + b, 57 + a, F + 18, 56 + b, 'chain') for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2))]
    g.box(63, F + 1, 46, 65, F + 9, 48, 'pine_heartwood'); g.box(56, F + 8, 47, 66, F + 9, 47, 'pine_heartwood[axis=x]'); g.box(55, F + 5, 46, 57, F + 8, 48, 'riveted_beam'); g.box(55, F + 4, 46, 57, F + 4, 48, 'iron_block'); g.ring(65, F + 6, 50, 3, 'brass_trim', axis='z'); g.line((52, F, 48), (52, F, 60), 'blackstone'); g.line((52, F, 60), (64, F, 60), 'blackstone'); g.box(54, F, 46, 58, F, 48, 'polished_blackstone');
    g.arch(68, F + 1, 50, 3, 4, HW, 'east', style='flat')
    g.set(51, F + 1, 48, 'moss_brick'); g.set(51, F + 2, 48, 'forge_warm[facing=east]'); g.set(55, F + 1, 44, 'worldkeepers:forge'); g.mark('npc:huff', 53, F + 1, 52); g.mark('point:forge', 57, F + 1, 51); g.mark('find:house_room', 57, F + 1, 53); g.mark('anvil', 56, F + 1, 47); g.mark('enchanting', 63, F + 1, 40)
    [g.set(x, F + 1, 56, m) for x, m in ((59, 'smithing_table'), (60, 'stonecutter[facing=south]'), (61, 'crafting_table'))]; g.shelf(56, F + 1, 35, 7, 4, 'south', 'drawers', PI)
    # the big room: kitchen in the west, beds and a fire in the east
    g.box(69, G - 2, 35, 103, F, 63, 'moss_brick'); g.hollow(68, F, 36, 102, F + 8, 62, PL, floor=PI, roof=PI); g.box(68, F + 1, 49, 68, F + 4, 51, 'air')
    for x in range(68, 103, 7): g.box(x, F, 62, x, F + 8, 62, HW); g.box(x, F, 36, x, F + 8, 36, HW)
    g.box(68, F + 8, 62, 102, F + 8, 62, HW + '[axis=x]'); g.box(68, F + 4, 62, 102, F + 4, 62, HW + '[axis=x]')
    g.gable(68, F + 9, 36, 102, 62, 'shingle', 'x', 1, 2, wall=PL); g.box(68, F + 9, 38, 68, F + 21, 60, PL)
    g.hip(86, F + 24, 47, 86, 51, 'shingle', 1, 1); g.window(102, F + 11, 49, 5, 6, 'east', 'skylight', HW, bars=HW)
    for x in (72, 76, 92, 96): g.window(x, F + 2, 62, 1, 2, 'south', 'skylight', None, shutters='spruce')
    for x in (73, 87): g.window(x, F + 2, 36, 3, 3, 'north', 'skylight', HW)
    g.arch(84, F + 1, 62, 3, 4, HW, 'south', style='flat'); g.box(82, F, 63, 86, F, 65, 'moss_brick'); g.stairs(84, F, 66, 1, 'moss_brick', 'north', 5); g.box(81, F + 6, 63, 87, F + 6, 65, 'shingle'); [g.box(x, F + 1, 65, x, F + 5, 65, HW) for x in (81, 87)]; g.set(84, F + 5, 63, 'lantern[hanging=true]')
    g.set(78, F + 1, 38, 'stove_done[facing=south]'); g.box(77, F + 1, 37, 79, F + 1, 37, 'moss_brick'); g.box(78, F + 2, 37, 78, F + 9, 37, 'patched_copper'); g.set(77, F + 1, 38, 'smoker[facing=south,lit=false]'); g.set(79, F + 1, 38, 'barrel[facing=up]'); g.set(80, F + 1, 38, 'water_cauldron[level=3]'); g.set(76, F + 1, 38, 'crafting_table'); g.set(75, F + 1, 38, 'furnace[facing=south]')
    g.box(73, F + 1, 47, 83, F + 1, 48, 'pine_board_slab[type=top]'); [g.set(x, F + 1, z, f'pine_board_stairs[facing={f}]') for x in range(73, 84, 2) for z, f in ((46, 'north'), (49, 'south'))]; g.set(78, F + 2, 47, 'stew_pot'); g.set(75, F + 2, 48, 'two_cups'); g.set(81, F + 2, 47, 'candle[candles=3,lit=true]')
    [g.box(82, y, 37, 85, y, 37, 'pine_board_slab[type=top]') for y in (F + 2, F + 4)]; [g.set(82 + i, F + 3, 37, m) for i, m in enumerate(('honey_block', 'candle[candles=4]', 'potted_brown_mushroom', 'lantern'))]; [g.set(82 + i, F + 5, 37, m) for i, m in enumerate(('decorated_pot', 'potted_fern', 'decorated_pot'))]; [g.set(x, F + 1, 37, 'barrel[facing=south]') for x in (82, 85)]
    g.mark('npc:spare', 80, F + 1, 43); g.mark('point:kitchen', 78, F + 1, 41); g.mark('find:house_room', 77, F + 1, 43); [g.bed(70, F + 1, z, 'east', c, 'spruce') for z, c in ((53, 'light_blue'), (56, 'orange'), (59, 'lime'))]; g.bed(100, F + 1, 40, 'west', 'red', 'spruce'); g.mark('point:first_bed', 73, F + 1, 56); g.mark('point:door', 84, F + 1, 58)
    g.rug(88, F + 1, 46, 97, 56, 'blue', 'light_blue'); g.box(90, F + 1, 49, 94, F + 1, 53, None); g.box(91, F + 1, 50, 93, F + 1, 52, 'mossy_stone_brick_slab'); g.set(92, F + 1, 51, 'campfire[lit=true]'); g.box(91, F + 6, 50, 93, F + 6, 52, 'patched_copper'); g.box(92, F + 7, 51, 92, F + 7, 51, 'patched_copper')
    [g.set(x, F + 1, z, f'pine_board_stairs[facing={f}]') for x in range(90, 95) for z, f in ((47, 'north'), (55, 'south'))]; g.box(94, F + 1, 61, 98, F + 1, 61, 'bookshelf'); g.set(95, F + 2, 61, 'potted_oxeye_daisy'); g.set(89, F + 1, 60, 'floor_lamp')
    [g.hanging_lamp(x, F + 7, z, 2) for x, z in ((74, 44), (82, 52), (94, 44), (94, 58), (74, 57))]
    g.stairs(100, F + 1, 59, 8, PI, 'north', 3); g.box(99, F + 8, 53, 101, F + 8, 59, 'air'); g.rail(90, F + 8, 37, 101, F + 8, 61, 'oak_fence', on='pine')
    g.crates(76, F + 9, 42, 7, spread=2); [g.bed(x, F + 9, 55, 'south', c, 'spruce') for x, c in ((74, 'white'), (79, 'yellow'), (84, 'cyan'))]; [g.set(x, F + 9, z, 'paper_lamp') for x, z in ((80, 49), (92, 45), (72, 49))]; g.window(68, F + 12, 49, 3, 4, 'west', 'skylight', HW); g.box(96, F + 18, 42, 98, F + 28, 44, 'bricks'); g.set(97, F + 29, 43, 'campfire[lit=true]')
    # the painting room, with a roof of glass
    g.box(103, G - 2, 40, 117, F, 60, 'moss_brick'); g.box(103, F, 41, 116, F, 59, PI); g.walls(102, F + 1, 40, 117, F + 7, 60, PL); g.box(103, F + 1, 41, 116, F + 7, 59, 'air'); [g.box(x, F + 1, z, x, F + 7, z, HW) for x in (110, 117) for z in (40, 60)]; g.box(102, F + 8, 40, 117, F + 8, 60, HW + '[axis=x]'); g.box(104, F + 8, 42, 115, F + 8, 58, 'skylight')
    g.arch(102, F + 1, 50, 3, 4, HW, 'east', style='flat'); [g.window(x, F + 2, 60, 3, 3, 'south', 'skylight', HW) for x in (106, 113)]
    for x, a, b in ((105, 'light_blue', 'lime'), (109, 'orange', 'red'), (113, 'yellow', 'green')): g.box(x, F + 2, 40, x + 2, F + 5, 40, 'gold_block'); g.box(x, F + 4, 40, x + 2, F + 5, 40, f'{a}_concrete'); g.box(x, F + 2, 40, x + 2, F + 3, 40, f'{b}_concrete')
    for x, z, c in ((104, 57, 'blue'), (107, 57, 'red'), (110, 57, 'yellow')): g.set(x, F + 1, z, 'barrel[facing=up]'); g.set(x, F + 2, z, f'{c}_carpet')
    [g.box(x, F + 1, 46, x, F + 3, 46, HW) for x in (106, 110)]; g.box(106, F + 2, 47, 110, F + 5, 47, 'white_concrete'); g.box(107, F + 3, 47, 109, F + 4, 47, 'light_blue_concrete'); [g.set(x, F + 1, z, f'{c}_carpet') for x, z, c in ((105, 50, 'red'), (111, 52, 'blue'), (113, 47, 'yellow'), (107, 53, 'lime'))]; g.mark('npc:margie', 108, F + 1, 50); g.mark('point:painting_room', 108, F + 1, 53); [g.hanging_lamp(x, F + 7, 50, 1) for x in (104, 115)]
    # the room for machines: a big empty floor, water and a wheel outside
    g.box(118, G - 2, 34, 134, F, 60, 'moss_brick'); g.walls(118, F + 1, 34, 134, F + 9, 60, PL); g.box(119, F + 1, 35, 133, F + 9, 59, 'air'); [g.box(x, F, z, x, F + 9, z, HW) for x in (118, 126, 134) for z in (34, 60)]; [g.box(x, F, z, x, F + 9, z, HW) for x in (118, 134) for z in (43, 51)]; g.gable(118, F + 10, 34, 134, 60, 'patched_copper', 'z', .5, 1, wall=PL)
    g.arch(117, F + 1, 50, 3, 4, HW, 'east', style='flat', deep=2); g.arch(126, F + 1, 60, 5, 5, HW, 'south', style='flat'); g.box(123, F, 61, 129, F, 62, 'moss_brick'); g.stairs(126, F, 63, 1, 'moss_brick', 'north', 5); [g.window(134, F + 4, z, 3, 3, 'east', 'skylight', HW) for z in (39, 55)]; [g.window(x, F + 4, 34, 3, 3, 'north', 'skylight', HW) for x in (122, 130)]
    [g.hanging_lamp(x, F + 9, z, 4) for x in (122, 126, 130) for z in (40, 47, 54)]; g.crates(120, F + 1, 36, 5, spread=1); g.mark('point:machine_room', 126, F + 1, 47); g.mark('find:house_room', 126, F + 1, 49); g.mark('sign:YOUR MACHINES GO HERE', 121, F + 1, 58)
    g.box(135, G + 1, 33, 143, G + 16, 61, 'air'); g.box(135, G - 3, 34, 141, G, 60, 'moss_brick'); g.box(136, G - 1, 35, 140, G, 59, 'water'); g.ring(138, G + 5, 47, 5, 'pine_heartwood', axis='x'); g.ring(138, G + 5, 47, 4, 'pine_board', axis='x')
    for a in range(8): t = a * math.pi / 4; g.line((138, G + 5, 47), (138, round(G + 5 + math.sin(t) * 5), round(47 + math.cos(t) * 5)), 'pine_heartwood')
    g.box(135, G + 5, 47, 139, G + 5, 47, 'riveted_beam[axis=x]'); g.box(139, G + 1, 47, 139, G + 5, 47, HW); g.box(135, G + 1, 47, 135, G + 5, 47, HW)
    # a small waterfall: a wheel of one's own turns in it
    g.box(136, G + 1, 35, 140, G + 9, 36, 'moss_brick'); g.box(138, G + 1, 37, 138, G + 8, 37, 'water[level=8]'); g.set(138, G + 9, 36, 'water'); g.set(138, G + 9, 35, 'moss_brick'); [g.set(x, G + 10, 36, 'moss_brick_slab[type=bottom]') for x in (137, 139)]


def jetty(g, G):
    """Hal's jetty at the edge of the island, and the yellow crane over it."""
    X, Z = np.meshgrid(np.arange(176), np.arange(176), indexing='ij'); d = np.hypot(X - 88, Z - 164) / 10.4; g.where(76, G - 14, 152, 100, G, 175, lambda x, Y, z: (d[x, z] < 1) & (Y >= G - 13 * np.clip(1 - d[x, z] ** 2, 0, 1) ** .6), ROCK); g.disc(88, G, 164, 9, mix(('moss_brick', 4), ('stone_bricks', 2))); g.box(85, G, 144, 91, G, 156, 'moss_brick')
    g.box(86, G, 172, 90, G, 175, 'pine_board'); [g.box(x, G - 4, z, x, G + 1, z, 'pine_heartwood') for x in (85, 91) for z in (172, 175)]; g.set(85, G + 2, 175, 'lantern'); g.set(91, G + 2, 175, 'lantern')
    Y, K = 'painted_steel', 'lattice'; x0, x1, z0, z1, top = 80, 83, 162, 165, G + 34
    for y in range(G + 1, top, 6): edges(g, x0, y, z0, x1, y + 6, z1, Y); [g.line((x0, y, z), (x1, y + 6, z), K) for z in (z0, z1)]; [g.line((x, y + 6, z0), (x, y, z1), K) for x in (x0, x1)]
    edges(g, 72, top, z0, 108, top + 3, z1, Y)
    for x in range(72, 108, 6): [g.line((x, top, z), (x + 6, top + 3, z), K) for z in (z0, z1)]
    g.box(79, top, 161, 84, top + 4, 166, 'patched_copper'); g.box(80, top + 1, 162, 83, top + 3, 165, 'air'); g.box(84, top + 1, 163, 84, top + 2, 164, 'skylight'); g.box(72, top - 3, 162, 75, top - 1, 165, 'iron_block'); [g.line((81, top + 10, 163), (x, top + 4, 163), 'iron_block') for x in (74, 102)]; g.box(81, top + 4, 163, 81, top + 10, 163, Y); g.set(81, top + 11, 163, 'glowstone')
    g.box(102, G + 14, 163, 102, top - 1, 163, 'chain'); g.box(101, G + 11, 162, 103, G + 13, 164, 'pine_board'); g.mark('npc:halyard', 90, G + 1, 163); g.mark('point:jetty', 88, G + 1, 170); g.crates(94, G + 1, 162, 5); g.barrels(84, G + 1, 169, 2); [g.lamp_post(x, G + 1, z, 4, 'riveted_beam') for x, z in ((93, 158), (84, 148), (92, 148), (87, 160))]


def garden(g, G):
    """Bert's bean garden: earth, water, and a glass house."""
    g.railing([(107, G + 1, 103), (137, G + 1, 103), (137, G + 1, 125), (107, G + 1, 125), (107, G + 1, 117)], 'oak_fence', 'pine_heartwood', 6); g.railing([(107, G + 1, 111), (107, G + 1, 103)], 'oak_fence', 'pine_heartwood', 6); g.box(108, G + 1, 104, 136, G + 5, 124, 'air'); g.box(108, G, 104, 123, G, 124, 'grass_block')
    for z in (107, 113, 119): g.box(110, G, z, 121, G, z + 4, 'farmland[moisture=7]'); g.box(110, G, z + 2, 121, G, z + 2, 'water')
    for x in range(110, 122, 2): g.set(x, G + 1, 107, f'ladder_beans_crop[age={x % 6 + 2}]'); g.set(x + 1, G + 1, 111, 'ladder_beans_crop[age=7]')
    g.floor(125, G, 105, 135, 123, mix(('moss_brick', 3), ('gravel', 1))); [g.box(x, G, 107, x + 1, G, 121, 'farmland[moisture=7]') for x in (127, 132)]; [g.box(x, G, 107, x, G, 121, 'water') for x in (129, 131)]; g.where(125, G + 1, 105, 135, G + 5, 123, lambda X, Y, Z: (X == 125) | (X == 135) | (Z == 105) | (Z == 123), 'skylight'); g.gable(125, G + 7, 105, 135, 123, 'skylight', 'z', 1, 0, wall='skylight'); edges(g, 125, G + 1, 105, 135, G + 6, 123, 'pine_heartwood'); g.arch(125, G + 1, 114, 3, 4, 'pine_heartwood', 'west', style='flat'); g.set(130, G + 6, 114, 'lantern[hanging=true]'); g.box(130, G + 7, 114, 130, G + 11, 114, 'chain')
    g.mark('npc:last_but_one', 109, G + 1, 109); g.mark('point:garden', 109, G + 1, 114); g.set(109, G + 1, 105, 'composter'); g.lamp_post(108, G + 1, 123, 4, 'riveted_beam')


def portals(g, G):
    """Room for three portals of the same size, side by side. Each has its own carpet."""
    g.box(27, G + 1, 90, 57, G + 12, 112, 'air'); g.box(28, G - 1, 92, 56, G, 110, 'moss_brick'); g.box(29, G, 93, 55, G, 109, mix(('calcite', 4), ('chalk_rock', 2))); g.box(29, G, 97, 55, G, 97, 'riveted_beam[axis=x]')
    for x, c, d, name in ((34, 'red', 'yellow', 'portal_place'), (42, 'light_blue', 'white', 'portal_place:gate4'), (50, 'yellow', 'orange', 'portal_place:gate5')): g.rug(x - 2, G + 1, 100, x + 2, 107, c, d); g.mark(name, x, G + 1, 97)
    for x in (30, 38, 46, 54): g.box(x, G + 1, 95, x, G + 8, 95, 'pine_heartwood'); g.set(x, G + 5, 96, 'lantern') if False else g.set(x, G + 9, 95, 'paper_lamp')
    g.box(30, G + 8, 95, 54, G + 8, 95, 'pine_heartwood[axis=x]'); g.mark('sign:THE THREE PORTALS', 56, G + 1, 108); g.mark('point:portals', 42, G + 1, 104)


def town(g):
    G = 56; H = home_height(); isle(g, 88, G, 80, 82, 79, 46, 'grass_block', 'dirt', ROCK, 4, 4, 58); stone = mix(('moss_brick', 3), ('gravel', 2), ('chalk_rock', 1)); way = mix(('moss_brick', 3), ('gravel', 2))
    g.path([(84, G, 67), (86, G, 90), (88, G, 118), (88, G, 150)], stone, 5); g.path([(86, G, 100), (72, G, 101), (57, G, 101)], way, 4); g.path([(57, G, 64), (60, G, 80), (84, G, 84)], way, 3); g.path([(88, G, 113), (100, G, 114), (108, G, 114)], way, 3); g.path([(86, G, 92), (112, G, 94), (140, G, 80), (160, G, 71)], way, 4); g.path([(126, G, 64), (126, G, 86)], way, 3)
    house(g, G); garden(g, G); portals(g, G); jetty(g, G)
    # four bridges start at the rim
    g.path([(88, G, 32), (88, G, 8)], way, 3); g.path([(29, G, 101), (12, G, 100)], way, 3); g.path([(126, G, 86), (138, G, 104), (148, G, 128)], way, 3)
    for x, z, a, b, name in ((164, 70, -3, 3, 'THE TOY DUMP'), (88, 6, 3, 3, 'THE PINE ISLANDS'), (11, 100, 3, 3, 'THE ROPE ISLANDS'), (148, 131, -3, -3, 'THE PAPER ISLANDS')):
        g.cyl(x, G + 1, z, 5.4, 6, 'air'); g.cyl(x, G - 6, z, 5, 6, ROCK); g.disc(x, G, z, 5, 'moss_brick'); g.lamp_post(x + a, G + 1, z - b, 4, 'riveted_beam'); g.mark(f'sign:{name}', x + a, G + 1, z + b)
    # beside the kitchen, and on the lawn before the house
    g.box(70, G + 1, 69, 78, G + 10, 77, 'air'); g.box(70, G, 69, 78, G, 77, way); g.mark('gacha', 74, G + 1, 73); g.box(97, G + 1, 74, 107, G + 15, 84, 'air'); g.box(98, G, 75, 106, G, 83, way); g.mark('waystation', 102, G + 1, 79); g.mark('spawn', 88, G + 1, 112)
    for x, z, h in ((26, 64, 11), (22, 78, 9), (34, 44, 10), (30, 124, 9), (46, 134, 12), (58, 146, 9), (112, 142, 10), (128, 138, 8), (152, 92, 11), (148, 58, 9), (96, 16, 10), (108, 20, 12), (44, 26, 9), (118, 24, 8), (152, 108, 9), (66, 20, 10), (40, 70, 9)):
        if H[x, z] > 0: pine(g, x, H[x, z] + 1, z, h)
    for x, z in ((70, 88), (72, 142), (140, 72), (24, 92), (100, 128)): g.rocks(x, G + 1, z, 2)
    [g.lamp_post(x, G + 1, z, 4, 'riveted_beam') for x, z in ((81, 80), (92, 104), (84, 122), (92, 140), (66, 97), (118, 97), (142, 84))]
    for z in (108, 122, 134):
        for s in (-1, 1): x = 88 + s * 6; g.box(x - 1, G, z - 3, x, G, z + 3, 'coarse_dirt'); [g.set(x - i % 2, G + 1, z - 3 + i // 2, ('evening_bell', 'milk_clover', 'rivet_thistle', 'ember_fern')[(i + z) % 4]) for i in range(14)]
    strew(g, H, mix(('short_grass', 6), ('cupmoss', 1), ('raincress', 1), ('oxeye_daisy', 1), ('regions_unexplored:purple_coneflower', 1)), .09); crumbs(g, 88, G, 80, 82, ROCK, 'grass_block', 16, 7); firm(g)


# front is where somebody looks who arrives: at the house. Bridges: north to the pines, east to the Toy Dump, west to the ropes, south-east to the paper.
@build('home', (256, 112, 256), front='north', base=(128, 56, 120))
def home(g):
    G = 56; old = Grid((176, 112, 176), (88, 56, 80), 1); town(old); g.paste(old, 128, 56, 120)
    for p, q in (((208, G, 110), (239, G, 110)), ((128, G, 43), (128, G, 3)), ((48, G, 140), (11, G, 140)), ((188, G, 175), (188, G, 210))): g.box(min(p[0], q[0]) - (p[0] == q[0]) * 2, G + 1, min(p[2], q[2]) - (p[2] == q[2]) * 2, max(p[0], q[0]) + (p[0] == q[0]) * 2, G + 5, max(p[2], q[2]) + (p[2] == q[2]) * 2, 'air'), g.bridge(p, q, 'pine_board', 3, 'oak', lamps='lantern')


_height = []
def home_height():
    if not _height: _height.append(isle(Grid((176, 112, 176), (88, 56, 80)), 88, 56, 80, 82, 79, 46, 'grass_block', 'dirt', ROCK, 4, 4, 58))
    return _height[0]


# --- the Toy Dump -------------------------------------------------------------------------------------------------------
HEAPS = ((-19, -6), (-16, 9), (-10, -17), (-9, 17), (-7, 11), (9, 18), (8, -19), (12, 13), (17, -11), (20, 3), (19, 14), (-12, 0))


def dump(g, c, G, cz):
    H = isle(g, c, G, cz, 28, 28, 20, mix(('grass_block', 4), ('sawdust', 2), ('coarse_dirt', 1)), 'dirt', ORES, 15, 0, 40, rough=.14); block = lambda x, y, z, k, col: g.box(c + x, G + y, cz + z, c + x + k - 1, G + y + k - 1, cz + z + k - 1, f'{col}_concrete')
    # a toy train that fell over nothing: one climbs it from the back
    for x, col, h in ((-9, 'red', 5), (-2, 'yellow', 3), (5, 'light_blue', 3)): g.box(c + x, G + 2, cz - 9, c + x + 5, G + 1 + h, cz - 5, f'{col}_concrete'); [g.ring(c + a, G + 2, cz + b, 1.4, 'black_concrete', axis='z') for a in (x + 1, x + 4) for b in (-10, -4)]; g.box(c + x + 6, G + 2, cz - 7, c + x + 6, G + 2, cz - 7, 'riveted_beam')
    g.cyl(c - 8, G + 7, cz - 7, 1, 3, 'black_concrete'); g.stairs(c + 13, G + 1, cz - 7, 3, 'pine_board', 'west', 3); g.box(c + 11, G + 1, cz - 8, c + 11, G + 4, cz - 6, 'pine_board'); g.box(c + 4, G + 4, cz - 8, c + 4, G + 4, cz - 6, 'pine_board'); g.box(c - 3, G + 4, cz - 8, c - 3, G + 4, cz - 6, 'pine_board'); g.set(c - 3, G + 5, cz - 6, 'pine_board')
    # the doll house: its front is open above, below one goes in through a small door
    x, z = c - 4, cz + 1; g.box(x, G + 1, z, x + 10, G + 8, z + 7, 'pink_concrete'); g.box(x + 1, G + 1, z + 1, x + 9, G + 3, z + 6, 'air'); g.box(x + 1, G + 5, z, x + 9, G + 7, z + 6, 'air'); g.box(x + 1, G, z + 1, x + 9, G, z + 6, 'regions_unexplored:larch_planks'); g.box(x + 1, G + 4, z + 1, x + 9, G + 4, z + 6, 'regions_unexplored:larch_planks'); g.gable(x, G + 9, z, x + 10, z + 7, 'red_concrete' if False else 'shingle', 'x', 1, 1, wall='pink_concrete')
    g.box(x + 5, G + 1, z, x + 5, G + 2, z, 'air'); g.box(x + 9, G + 4, z + 6, x + 9, G + 4, z + 6, 'air'); g.ladder(x + 9, G + 1, z + 6, 4, 'west'); g.set(x + 2, G + 1, z + 5, 'paper_lamp'); g.set(x + 7, G + 5, z + 5, 'paper_lamp'); g.box(x + 3, G + 5, z + 3, x + 4, G + 5, z + 4, 'white_concrete'); g.mark('extra:workshop:other_down', x + 2, G + 5, z + 5)
    for q in ((14, 1, -3, 3, 'lime'), (15, 4, -2, 2, 'orange'), (-22, 1, 2, 3, 'blue')): block(*q)
    g.sphere(c + 11, G + 4, cz + 6 + 14, 3, 'red_wool') if False else g.sphere(c - 15, G + 4, cz - 11, 3, 'red_wool')
    for i, (a, b) in enumerate(HEAPS):
        g.disc(c + a, G, cz + b, 2, mix(('sawdust', 2), ('red_wool', 1), ('yellow_wool', 1), ('light_blue_wool', 1))); g.box(c + a - 1, G + 1, cz + b - 1, c + a + 1, G + 2, cz + b + 1, 'air'); g.set(c + a, G + 1, cz + b, 'toy_heap'); g.mark('search', c + a, G + 1, cz + b)
    for n, a, b in (('snapline', 13, 8), ('front_half', -14, -3), ('back_half', 14, -14), ('front_half', -12, 14), ('back_half', 0, -14), ('snapline', -18, 3)): g.mark(f'foe:{n}', c + a, G + 1, cz + b)
    [g.lamp_post(c + a, G + 1, cz + b, 4, 'riveted_beam') for a, b in ((-22, -3), (16, 17), (2, -22))]
    g.cyl(c, G - 4, cz + 25, 6, 4, ROCK); g.box(c - 5, G, cz + 21, c + 5, G, cz + 30, 'sawdust'); g.box(c - 5, G + 1, cz + 21, c + 5, G + 15, cz + 30, 'air'); g.mark('waystation', c, G + 1, cz + 25)


@build('toy_dump', (64, 56, 64), base=(32, 26, 32))
def toy_dump(g): dump(g, 32, 26, 32); firm(g)


# --- the first island of each kind, at the end of a bridge from the house -------------------------------------------------
def first(id, top, under, seed, rock=ORES):
    def deco(f):
        @build(id, (76, 64, 76), base=(38, 26, 38))
        def _(g): H = isle(g, 38, 26, 38, 35, 35, 24, top, under, rock, seed, 3, 14, rough=.14); f(g, H, 26); [(g.cyl(x, 27, z, 4.4, 6, 'air'), g.cyl(x, 21, z, 4, 5, ROCK), g.disc(x, 26, z, 4, 'moss_brick')) for x, z in ((38, 7), (38, 69), (7, 38), (69, 38))]; crumbs(g, 38, 26, 38, 34, ROCK, top, 6, seed); firm(g)
        return f
    return deco


@first('first_pines', mix(('moss_block', 4), ('podzol', 1)), 'dirt', 22)
def _(g, H, G):
    for x, z, h in ((14, 26, 12), (20, 14, 13), (30, 20, 11), (44, 12, 14), (54, 20, 12), (62, 34, 13), (56, 46, 11), (46, 58, 14), (30, 60, 12), (18, 50, 13), (10, 40, 11), (46, 30, 12), (26, 36, 13)):
        if H[x, z] > 0: pine(g, x, H[x, z] + 1, z, h)
    strew(g, H, mix(('cupmoss', 3), ('raincress', 3), ('moss_carpet', 2), ('oxeye_daisy', 1)), .16); [g.mark(f'mob:{m}', x, H[x, z] + 1, z) for m, x, z in (('sawhorse:2', 38, 44), ('trestle:1', 40, 22), ('front_half:1', 24, 26), ('back_half:1', 52, 38))]


@first('first_ropes', 'moss_brick', 'stone', 31)
def _(g, H, G):
    P = [(16, 24), (34, 12), (56, 22), (60, 48), (38, 62), (16, 50)]
    for x, z in P: g.box(x, H[x, z] + 1, z, x, G + 11, z, 'pine_heartwood')
    for (a, b), (c, d) in zip(P, P[1:] + P[:1]): g.line((a, G + 11, b), (c, G + 11, d), 'chain')
    for x, z in ((26, 24), (46, 28), (28, 46), (48, 46)): g.box(x - 2, G, z - 2, x + 2, G, z + 2, 'dirt'); g.box(x - 2, G + 1, z - 2, x + 2, G + 4, z + 2, 'air'); [g.set(x + a, G + 1, z + b, 'ladder_beans') for a in (-2, 0, 2) for b in (-2, 0, 2)]
    for x, z in ((38, 24), (22, 36), (54, 38)): g.disc(x, G + 1, z, 2, 'pine_board'); g.cyl(x, G + 2, z, 1, 3, 'white_wool'); g.disc(x, G + 5, z, 2, 'pine_board')
    [g.mark(f'mob:{m}', x, H[x, z] + 1, z) for m, x, z in (('gluepot:2', 36, 38), ('kiln_mite:2', 46, 38), ('snapline:1', 32, 54), ('gluepot:1', 42, 18), ('kiln_mite:1', 22, 28))]; [g.lamp_post(x, H[x, z] + 1, z, 4, 'riveted_beam') for x, z in ((38, 32), (38, 50))]


@first('first_paper', 'paper_turf', 'chalk_rock', 41, mix(('chalk_rock', 60), ('calcite', 9), ('graphite_ore', 5), ('tack_ore', 3), ('zinc_ore', 1), ('copper_ore', 1)))
def _(g, H, G):
    for x, z, h in ((18, 26, 7), (30, 14, 6), (56, 24, 7), (58, 46, 6), (22, 52, 7), (44, 60, 6)):
        if H[x, z] > 0: drawn(g, x, H[x, z] + 1, z, h)
    g.disc(46, G, 40, 3, 'black_concrete'); g.disc(28, G, 38, 2, 'black_concrete'); strew(g, H, 'paper_grass', .16); [g.mark(f'mob:{m}', x, H[x, z] + 1, z) for m, x, z in (('thumbnail:3', 38, 30), ('inkling:2', 30, 46), ('blunt:1', 50, 32))]


# --- the Giant's Yard ---------------------------------------------------------------------------------------------------
@build('yard', (84, 116, 90), base=(42, 34, 42))
def yard(g):
    G = 34; H = isle(g, 42, G, 42, 40, 40, 30, mix(('coarse_dirt', 3), ('sawdust', 2), ('gravel', 1)), 'dirt', ROCK, 9, 2, 32, rough=.14)
    g.disc(42, G, 42, 29, 'moss_brick'); g.disc(42, G, 42, 27.5, mix(('pine_board', 7), ('spruce_planks', 2), ('sawdust', 1))); g.ring(42, G, 42, 18, 'riveted_beam'); g.ring(42, G, 42, 8, 'riveted_beam')
    for a in range(16):
        t = a * math.pi / 8 + .2; x, z = round(42 + math.cos(t) * 31), round(42 + math.sin(t) * 31)
        if a not in (3, 11): g.box(x, G + 1, z, x, G + 7, z, 'pine_heartwood'); g.set(x, G + 8, z, 'paper_lamp'); g.line((x, G + 1, z), (round(42 + math.cos(t) * 36), G + 1, round(42 + math.sin(t) * 36)), 'pine_heartwood')
    # the crane one sees from the house
    y1 = G + 66
    for y in range(G + 1, y1, 6): edges(g, 11, y, 39, 15, min(y + 6, y1), 43, 'painted_steel'); [g.line((11, y, z), (15, y + 6, z), 'lattice') for z in (39, 43)]; [g.line((x, y + 6, 39), (x, y, 43), 'lattice') for x in (11, 15)]
    edges(g, 5, y1, 39, 45, y1 + 4, 43, 'painted_steel'); [g.line((x, y1, z), (x + 6, y1 + 4, z), 'lattice') for x in range(5, 40, 6) for z in (39, 43)]; g.box(5, y1 - 4, 39, 9, y1 - 1, 43, 'iron_block'); g.box(13, y1 + 4, 39, 13, y1 + 4, 43, 'painted_steel'); g.box(13, y1 + 4, 41, 13, y1 + 10, 41, 'painted_steel'); g.sphere(13, y1 + 11, 41, 1.5, 'glowstone'); g.box(38, G + 30, 41, 38, y1 - 1, 41, 'chain'); g.box(36, G + 26, 39, 40, G + 29, 43, 'iron_block')
    # the three broken machines. What they lack lies around
    g.set(17, G + 1, 41, 'moss_brick'); g.set(17, G + 2, 41, 'gap_hook[facing=east]'); g.mark('point:crane', 19, G + 1, 41)
    g.box(56, G + 1, 58, 62, G + 2, 66, 'pine_heartwood[axis=z]'); g.box(58, G + 1, 59, 60, G + 2, 65, 'pine_board'); g.line((59, G + 3, 64), (59, G + 11, 57), 'pine_heartwood', r=.5); g.disc(59, G + 11, 57, 2, 'iron_block'); [g.box(x, G + 3, 62, x, G + 7, 62, 'pine_heartwood') for x in (56, 62)]; g.box(56, G + 7, 62, 62, G + 7, 62, 'pine_heartwood[axis=x]'); g.set(59, G + 1, 56, 'moss_brick'); g.set(59, G + 2, 56, 'gap_cord[facing=north]'); g.mark('point:catapult', 59, G + 1, 54)
    g.cyl(66, G + 1, 24, 3, 6, 'patched_copper', t=1); g.disc(66, G + 6, 24, 2, 'water'); g.line((66, G + 7, 24), (60, G + 9, 30), 'patched_copper', r=.6); g.set(62, G + 1, 28, 'moss_brick'); g.set(62, G + 2, 28, 'gap_valve[facing=west]'); g.mark('point:pump_yard', 60, G + 1, 30)
    for k, x, z in (('item:crane_hook', 26, 26), ('item:catapult_cord', 32, 62), ('item:brass_valve', 60, 44), ('item:crane_hook', 58, 20), ('item:catapult_cord', 20, 50), ('item:brass_valve', 44, 18)): g.mark(k, x, G + 1, z)
    # the altar, with room for him around it
    g.cyl(42, G + 1, 42, 2, 1, 'moss_brick'); g.mark('altar', 42, G + 2, 42); g.mark('boss:nearly', 42, G + 1, 31); g.mark('point:yard_gate', 42, G + 1, 70)
    for x, z, h, m in ((70, 58, 5, mix(('patched_copper', 3), ('riveted_beam', 2), ('iron_block', 1))), (14, 20, 4, mix(('pine_heartwood', 3), ('drawn_board', 2))), (24, 70, 3, mix(('white_wool', 2), ('red_wool', 1), ('chalk_plaster', 2)))): g.cone(x, G + 1, z, 4, h, m)
    for x, z in ((10, 54), (74, 40), (66, 70)):
        if H[x, z] > 0: pine(g, x, H[x, z] + 1, z, 8)
    [g.mark('foe:blunt', x, G + 1, z) for x, z in ((26, 54), (56, 30), (30, 28))]; strew(g, H, 'short_grass', .1, 31)
    g.cyl(42, G - 5, 80, 7, 5, ROCK); g.box(36, G, 73, 48, G, 87, 'moss_brick'); g.box(36, G + 1, 74, 48, G + 15, 87, 'air'); g.mark('waystation', 42, G + 1, 81); crumbs(g, 42, G, 42, 39, ROCK, 'sawdust', 9, 5); firm(g)


# --- where it all is ----------------------------------------------------------------------------------------------------
site('home', 'The Workshop House', 0, 0, y=100, pad=0, icon='house', safe=True, known=True)
site('toy_dump', 'The Toy Dump', 0, at=(134, -10), rise=0, pad=10, icon='tower', hint='Search the twelve heaps', known=True)
for b, name, x, z, hint in (('first_pines', 'The Pine Islands', 0, -150, 'Tall pine trees. All your wood comes from here'), ('first_ropes', 'The Rope Islands', -150, 20, 'Beans, Glue and Good Clay'), ('first_paper', 'The Paper Islands', 60, 122, 'Graphite is in the rock below')):
    site(b, name, 0, at=(x, z), rise=0, pad=10, icon='tree', hint=hint, known=True, id=dict(first_pines='pine_islands', first_ropes='rope_islands', first_paper='paper_islands')[b])
site('yard', "The Giant's Yard", 240, 315, y=100, pad=14, icon='skull', hint='A yard with an altar, under a yellow crane', known=True)
for b, every, chance, z in (('kite_mast', 15, .5, 'rope_islands'), ('giant_chair', 13, .5, 'pine_islands'), ('giant_pencil', 9, .8, 'paper_islands')): repeat(b, every, [z], chance)
