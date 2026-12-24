"""Everything that stands in the workshop: Home, the Yard, seven isles before and after, and what drifts about."""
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
FLOOR = mix(('pine_board', 7), ('spruce_planks', 1), ('sawdust', 1))
GONE = mix(('drawn_board', 5), ('blueprint_tile', 1))


MEANT = [('*', None, 'loose:chalk_rock', 'crumbs that float around an island'), ('*', None, 'loose:chalk_step loose:grid_glass', 'chalk lines in the air: this isle is still a drawing'), ('*', None, 'loose:leaves', 'the end of a branch'),
         ('*', None, 'hangs:chain', 'ropes drawn aslant'), ('home', (-90, -1, -130, 90, 1, 100), 'edge', 'the rim of the island: who falls is put back (Workshop.java)'), ('home', (-20, 59, -125, 20, 62, -100), 'edge', 'the rim of the hanging island'),
         ('home', None, 'loose:end_stone_bricks', 'the halo over the gate of False Heaven'), ('home', None, 'loose:sea_lantern', 'the last step of the stair that nobody drew'), ('step_yard', None, 'loose:white_wool', 'balloons'), ('shelf', None, 'loose:pearlescent_froglight', 'the moon on the shelf')]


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
def pine(g, x, y, z, h=9): g.tree(x, y, z, 'spruce', h)
def drawn(g, x, y, z, h=6): g.tree(x, y, z, 'oak', h, log='paper_log', leaves='paper_leaves')


# --- small things for the outer isles ---------------------------------------------------------------------------------
def pf(id, size):
    return prefab(id, size)


@pf('drawn_tree', (11, 14, 11))
def _(g): drawn(g, 5, 1, 5, 6 + int(g.rng.random() * 3))
@pf('pencil_stub', (7, 18, 7))
def _(g):
    g.cyl(3, 0, 3, 1.6, 12, mix(('yellow_concrete', 3), ('yellow_terracotta', 1))); g.cyl(3, 12, 3, 1.6, 1, 'patched_copper'); g.cone(3, 13, 3, 1.7, 3, 'pine_board'); g.set(3, 16, 3, 'black_concrete')
@pf('grid_arch', (11, 12, 5))
def _(g):
    edges(g, 1, 0, 1, 9, 10, 3); g.box(1, 5, 1, 1, 5, 3, 'drawn_board'); g.box(9, 5, 1, 9, 5, 3, 'drawn_board'); g.set(5, 9, 2, 'paper_lamp')
@pf('ink_puddle', (7, 2, 7))
def _(g): g.disc(3, 0, 3, 2.6, mix(('black_concrete', 5), ('black_glazed_terracotta', 0), ('blueprint_tile', 1)))
@pf('half_house', (13, 12, 11))
def _(g):
    g.house(1, 0, 1, 11, 9, 4, wall='drawn_board', frame='paper_log', roof='drawn_board', base='chalk_rock', floor='blueprint_tile', smoke=False); g.box(7, 1, 0, 12, 11, 10, 'air'); edges(g, 7, 1, 1, 11, 5, 9, 'chalk_step'); g.mark('chest:parts', 3, 1, 3)
@pf('big_shaving', (9, 7, 5))
def _(g):
    for k in range(26): a = k * .42; r = 3.4 - k * .09; g.box(round(4 + math.cos(a) * r), max(1, round(3 + math.sin(a) * r)), 1, round(4 + math.cos(a) * r), max(1, round(3 + math.sin(a) * r)), 3, mix(('pine_board', 3), ('stripped_birch_wood', 1)))
@pf('stump_table', (7, 5, 7))
def _(g): g.cyl(3, 0, 3, 2, 3, 'pine_heartwood'); g.disc(3, 3, 3, 2.3, 'pine_board'); g.set(3, 4, 3, 'candle[candles=3,lit=true]'); g.set(2, 4, 3, 'flower_pot')
@pf('plank_pile', (7, 5, 4))
def _(g):
    g.box(0, 1, 0, 6, 1, 2, 'pine_board'); g.box(1, 2, 0, 6, 2, 1, 'pine_board'); g.box(1, 3, 1, 5, 3, 1, 'pine_board_slab[type=bottom]')
@pf('giant_nail', (5, 14, 5))
def _(g): g.line((2, 0, 2), (3, 11, 2), 'iron_block'); g.disc(3, 12, 2, 1.6, 'riveted_beam')
@pf('toolbox', (13, 9, 7))
def _(g):
    g.hollow(1, 0, 1, 11, 5, 5, 'red_concrete', floor='pine_board', roof=None); g.box(1, 5, 1, 11, 5, 5, 'patched_copper'); g.box(3, 6, 3, 3, 7, 3, 'riveted_beam'); g.box(9, 6, 3, 9, 7, 3, 'riveted_beam'); g.box(3, 8, 3, 9, 8, 3, 'riveted_beam')
    g.arch(6, 1, 5, 1, 2, facing='south'); g.mark('chest:parts', 3, 1, 3); g.light(6, 3, 3, 10)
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
@pf('mossy_model', (9, 9, 9))
def _(g):
    g.terrace(1, 0, 1, 7, 7, 'moss_brick', 2); g.box(3, 2, 3, 5, 3, 5, 'chalk_plaster'); g.pyramid(4, 4, 4, 2, 3, 'shingle'); g.set(4, 2, 6, 'paper_lamp')


# --- repeats ----------------------------------------------------------------------------------------------------------
def rock_under(g, r, depth, top='grass_block', under='dirt', amp=0, seed=1, keep=99): return isle(g, g.base[0], g.base[1], g.base[2], r, r, depth, top, under, ROCK, seed, amp, keep)


@build('half_bridge', (31, 14, 9), base=(4, 5, 4))
def _(g):
    g.bridge((3, 5, 4), (17, 6, 4), 'pine_board', 3, 'oak', sag=-1, lamps='lantern'); edges(g, 18, 6, 2, 28, 7, 6, 'chalk_step'); g.set(18, 6, 4, 'gap_wheel'); g.box(3, 0, 3, 3, 4, 5, 'pine_heartwood'); g.mark('mob:snapline:1', 10, 7, 4); g.mark('chest:parts', 15, 7, 5)
@build('scrap_raft', (19, 14, 17), base=(9, 2, 8))
def _(g):
    g.cyl(9, 1, 8, 7, 2, mix(('pine_board', 4), ('spruce_planks', 1), ('patched_copper', 1))); g.box(9, 3, 8, 9, 11, 8, 'pine_heartwood'); g.banner(9, 11, 9, 'orange', 'south', 5, 2, 'white'); g.crates(5, 3, 6, 5); g.crates(13, 3, 10, 4); g.lamp_post(4, 3, 10, 3); g.mark('chest:parts', 7, 3, 11); g.mark('mob:gluepot:1', 11, 3, 6)
@build('adrift_table', (17, 12, 15), base=(8, 1, 7))
def _(g):
    for x, z in ((3, 3), (13, 3), (3, 11), (13, 11)): g.box(x, 1, z, x, 5, z, 'pine_heartwood')
    g.floor(1, 6, 1, 15, 13, 'pine_board', border='pine_heartwood'); g.floor(4, 7, 3, 12, 11, 'blueprint_tile', border='drawn_board'); g.stairs(8, 1, 14, 1, 'pine_board', 'north', 3); g.ladder(3, 1, 12, 6, 'south'); g.line((10, 8, 4), (14, 8, 9), 'yellow_concrete'); g.mark('chest:drawer', 6, 8, 6); g.mark('mob:thumbnail:1', 9, 8, 8); g.set(12, 8, 11, 'paper_lamp')
@build('kite_mast', (15, 30, 15), base=(7, 1, 7))
def _(g):
    g.cone(7, 1, 7, 4, 3, 'moss_brick', r2=2); g.box(7, 2, 7, 7, 24, 7, 'pine_heartwood'); g.ladder(7, 2, 8, 20, 'south'); g.disc(7, 22, 7, 3, 'pine_board'); g.railing([(4, 23, 7), (5, 23, 5), (7, 23, 4), (9, 23, 5), (10, 23, 7), (9, 23, 9)], 'oak_fence'); g.box(7, 22, 8, 7, 22, 8, 'ladder[facing=south]'); g.box(7, 23, 7, 7, 27, 7, 'pine_heartwood'); g.banner(7, 27, 6, 'red', 'north', 4, 1, 'white'); g.mark('chest:attic', 9, 23, 7); g.set(5, 23, 7, 'lantern')
@build('cottage', (17, 16, 15), base=(8, 1, 7))
def _(g):
    g.house(2, 1, 3, 14, 11, 4, wall='chalk_plaster', frame='pine_heartwood', roof='shingle', base='moss_brick', floor='pine_board', door='north'); g.box(1, 2, 10, 15, 14, 14, 'air'); edges(g, 2, 2, 11, 14, 6, 11, 'chalk_step'); g.mark('chest:kitchen', 5, 2, 8); g.mark('sign:NO FRONT. COME IN', 8, 2, 12); g.mark('mob:kiln_mite:1', 10, 2, 8)
@build('parts_crates', (13, 9, 13), base=(6, 1, 6))
def _(g):
    g.disc(6, 1, 6, 5, mix(('sawdust', 3), ('coarse_dirt', 1))); g.crates(4, 2, 4, 9, spread=2); g.crates(8, 2, 8, 7, spread=2); g.lamp_post(6, 2, 6, 4, 'riveted_beam'); g.mark('chest:parts', 7, 2, 4); g.mark('mob:front_half:1', 3, 2, 8); g.mark('mob:back_half:1', 10, 2, 4)


# --- the gateway ring -------------------------------------------------------------------------------------------------
def frame(g, x, y, z, facing, ns):
    """One big frame, 3 wide and 5 high inside, in the manner of the world behind it."""
    s = 1 if facing in ('south', 'east') else -1; along = facing in ('south', 'north')
    c = lambda i, j, k=0: (x + i, y + j, z + k * s) if along else (x + k * s, y + j, z + i)
    put = lambda i, j, m, k=0: g.set(*c(i, j, k), m)
    bars = lambda i0, i1, j0, j1, m, k=0: [put(i, j, m, k) for i in range(i0, i1 + 1) for j in range(j0, j1 + 1)]
    A, B_, top = {'buried_sun': (mix(('blackstone', 4), ('polished_basalt', 2)), 'cut_copper', 'shroomlight'), 'last_migration': ('stripped_spruce_log', 'hay_block', 'yellow_wool'), 'sleeping_kingdom': ('white_wool', 'light_blue_wool', 'pearlescent_froglight'),
                  'bone_orchard': ('bone_block', 'moss_block', 'red_glazed_terracotta'), 'borrowed_moon': ('end_stone_bricks', 'iron_block', 'sea_lantern'), 'seventh_expedition': ('patched_copper', 'riveted_beam', 'redstone_lamp[lit=true]'), 'false_heaven': ('quartz_pillar', 'smooth_quartz', 'gold_block'), 'museum': ('green_terracotta', 'parquet_like', 'glowstone')}[ns]
    if B_ == 'parquet_like': B_ = 'stripped_dark_oak_wood'
    for k in (0, 1): bars(-3, -2, 0, 5, A, k); bars(2, 3, 0, 5, A, k); bars(-3, 3, 6, 7, A, k)
    bars(-1, 1, 0, 5, 'air'); bars(-1, 1, 0, 5, 'air', 1); bars(-3, 3, -1, -1, 'moss_brick', 0); bars(-3, 3, -1, -1, 'moss_brick', 1); bars(-1, 1, -1, -1, B_, 2)
    if ns == 'buried_sun': bars(-1, 1, 8, 10, top); [put(i, j, 'cut_copper') for i, j in ((-2, 9), (2, 9), (0, 11), (-2, 11), (2, 11), (-3, 8), (3, 8))]; [put(i, 0, 'magma_block', 2) for i in (-3, 3)]
    if ns == 'last_migration': [put(round(math.cos(a / 8 * math.pi) * 3), 9 + round(math.sin(a / 8 * math.pi) * 3), 'dark_oak_planks') for a in range(16)]; bars(0, 0, 7, 11, 'spruce_fence'); bars(-2, 2, 9, 9, 'spruce_fence'); [put(i, 0, 'hay_block', 2) for i in (-3, 3)]; put(3, 1, 'lantern', 2)
    if ns == 'sleeping_kingdom': [put(i, 8, B_) for i in range(-3, 4)]; [put(i, 9, 'white_wool') for i in (-2, -1, 1, 2)]; put(0, 9, top); put(0, 10, 'light_blue_wool'); [put(i, j, 'light_blue_wool', 1) for i in (-3, 3) for j in (1, 3, 5)]; [put(i, 5, 'white_carpet', 2) for i in ()]
    if ns == 'bone_orchard': [put(s_ * i, j, 'bone_block') for s_ in (-1, 1) for i, j in ((4, 1), (4, 3), (5, 4), (4, 5), (4, 7), (3, 9), (2, 10))]; bars(-3, 3, 8, 8, B_); [put(i, 9, 'oak_leaves[persistent=true]') for i in range(-2, 3)]; put(-1, 10, top); put(1, 9, top)
    if ns == 'borrowed_moon': [put(round(math.cos(a / 10 * math.pi) * 5), 4 + round(math.sin(a / 10 * math.pi) * 6), 'end_stone_bricks') for a in range(-3, 9)]; put(0, 8, top); put(-3, 8, 'iron_block'); put(3, 9, top); put(4, 0, 'chain'); [put(-5, j, 'chain') for j in range(0, 6)]
    if ns == 'seventh_expedition': bars(-3, -3, 8, 12, 'riveted_beam'); [put(i, j, m) for j, m in ((12, 'red_wool'), (11, 'red_wool'), (10, 'white_wool')) for i in (-2, -1, 0)]; put(3, 8, top); put(2, 8, 'scaffolding'); [put(i, 0, 'barrel[facing=up]', 2) for i in (-3, 3)]; put(3, 1, 'lantern', 2)
    if ns == 'false_heaven': bars(-3, 3, 8, 8, 'smooth_quartz'); bars(-1, 1, 9, 9, 'smooth_quartz'); put(0, 10, top); [put(i, 9, 'candle[candles=4,lit=true]') for i in (-3, 3)]; [put(i, j, 'gold_block', 1) for i in (-3, 3) for j in (0, 5)]
    if ns == 'museum': bars(-3, 3, 8, 8, 'dark_oak_planks'); put(0, 8, top); [put(i, 0, 'gold_block', 3) for i in (-3, 3)]; [put(i, 1, 'red_wool', 3) for i in (-3, 3)]; [put(i, 5, 'red_wool', 1) for i in (-2, 2)]
    g.mark(f'gate:{ns}', *c(0, 0)); g.light(*c(0, 4, 2), 12)


RING = [('museum', -19, -7, 'east'), ('buried_sun', -13, -17, 'south'), ('last_migration', 0, -17, 'south'), ('sleeping_kingdom', 13, -17, 'south'), ('bone_orchard', 13, 17, 'north'), ('borrowed_moon', 0, 17, 'north'), ('seventh_expedition', -13, 17, 'north'), ('false_heaven', -19, 7, 'east')]
NAMES_ = dict(museum='THE WAY BACK', buried_sun='WARM, MIND THE STEP', last_migration='WILL NOT STAND STILL', sleeping_kingdom='QUIETLY, PLEASE', bone_orchard='WIPE YOUR FEET', borrowed_moon='HOLD ON TO SOMETHING', seventh_expedition='WET PAINT, SEVENTH TRY', false_heaven='NOT THIS ONE')

WORLD_ = dict(museum='THE MUSEUM OF TOMORROW', buried_sun='THE BURIED SUN', last_migration='THE LAST MIGRATION', sleeping_kingdom='THE SLEEPING KINGDOM', bone_orchard='THE BONE ORCHARD', borrowed_moon='THE BORROWED MOON', seventh_expedition='THE SEVENTH EXPEDITION')


def gateways(g, cx, y, cz):
    g.disc(cx, y, cz, 17, mix(('moss_brick', 5), ('stone_bricks', 2), ('cobblestone', 1))); g.disc(cx, y, cz, 13.5, mix(('calcite', 4), ('chalk_rock', 2))); g.disc(cx, y, cz, 12.5, 'blueprint_tile')
    for ns, dx, dz, _ in RING: g.line((cx, y, cz), (cx + dx * .72, y, cz + dz * .72), 'chalk_rock')
    g.disc(cx, y, cz, 3, 'chalk_rock'); g.terrace(cx - 1, y + 1, cz - 1, cx + 1, cz + 1, 'moss_brick', 1); g.set(cx, y + 2, cz, 'paper_lamp')
    for ns, dx, dz, f in RING:
        frame(g, cx + dx, y + 1, cz + dz, f, ns); o = {'south': (4, 3), 'north': (4, -3), 'east': (3, 4)}[f]; g.mark(f'sign:{NAMES_[ns]}', cx + dx + o[0], y + 1, cz + dz + o[1]); g.mark(f'point:gate_{ns}', cx + dx + {'east': 2}.get(f, 0), y + 1, cz + dz + {'south': 2, 'north': -2}.get(f, 0))
        if ns != 'false_heaven': g.mark(f'sign:{WORLD_[ns]}', cx + dx + {'east': 2}.get(f, 0), y + 7, cz + dz + {'south': 2, 'north': -2}.get(f, 0))  # above the opening
    g.mark('point:gate_ring', cx + 5, y + 1, cz)
    for a in range(6): t = a * math.pi / 3 + .3; x, z = round(cx + math.cos(t) * 10), round(cz + math.sin(t) * 10); g.lamp_post(x, y + 1, z, 3, 'riveted_beam', 'lantern', None, 'moss_brick')


# --- the workshop itself ----------------------------------------------------------------------------------------------
def workshop(g, G):
    F = G + 1; PL, PI, HW = 'chalk_plaster', 'pine_board', 'pine_heartwood'
    # the forge hall, the only part that somebody really finished
    g.box(45, G - 2, 33, 69, F, 63, 'moss_brick'); g.hollow(46, F, 34, 68, F + 12, 62, PL, floor=mix(('moss_brick', 3), ('stone_bricks', 2)), roof=None); g.walls(46, F, 34, 68, F + 4, 62, 'moss_brick')
    for x in range(46, 69, 11):
        for z in (34, 62): g.box(x, F, z, x, F + 12, z, 'riveted_beam')
    for z in range(34, 63, 7): g.box(46, F, z, 46, F + 12, z, 'riveted_beam'); g.box(46, F + 12, z, 68, F + 12, z, 'riveted_beam[axis=x]')
    g.hip(46, F + 13, 34, 68, 62, 'patched_copper', .75, 2, 8); g.box(51, F + 19, 42, 63, F + 21, 54, 'skylight'); g.box(52, F + 13, 43, 62, F + 20, 53, 'air')
    for z in (41, 48, 55): g.window(46, F + 6, z, 3, 4, 'west', 'skylight', 'moss_brick', bars='riveted_beam')
    g.window(52, F + 6, 34, 3, 4, 'north', 'skylight', 'moss_brick'); g.window(62, F + 6, 34, 3, 4, 'north', 'skylight', 'moss_brick'); g.arch(57, F + 1, 62, 7, 8, 'riveted_beam', 'south', style='flat'); g.window(50, F + 6, 62, 1, 3, 'south', 'skylight', 'moss_brick'); g.window(64, F + 6, 62, 1, 3, 'south', 'skylight', 'moss_brick')
    g.box(47, F + 1, 42, 50, F + 9, 54, 'moss_brick'); g.box(47, F + 10, 45, 49, F + 32, 51, 'bricks'); g.box(48, F + 30, 47, 48, F + 32, 49, 'air'); g.set(48, F + 30, 48, 'campfire[lit=true]'); g.walls(46, F + 33, 44, 50, F + 33, 52, 'riveted_beam')
    g.box(50, F + 2, 45, 50, F + 5, 51, 'magma_block'); g.box(50, F + 2, 46, 50, F + 4, 47, 'blast_furnace[facing=east,lit=true]'); g.set(50, F + 1, 48, 'moss_brick'); g.set(51, F + 1, 48, 'moss_brick'); g.set(51, F + 2, 48, 'forge_cold[facing=east]'); g.mark('point:forge_mouth', 52, F + 1, 48)
    g.set(55, F + 1, 44, 'worldkeepers:forge'); g.mark('point:forge_work', 56, F + 1, 44); g.mark('npc:huff', 53, F + 1, 52); g.set(58, F + 1, 52, 'smithing_table'); g.set(59, F + 1, 52, 'grindstone[face=floor]'); g.set(60, F + 1, 52, 'stonecutter[facing=south]'); g.set(61, F + 1, 52, 'crafting_table')
    g.shelf(56, F + 1, 35, 7, 4, 'south', 'drawers', PI); g.crates(64, F + 1, 38, 6, spread=2); g.set(60, F + 1, 36, 'water_cauldron[level=3]'); g.mark('chest:parts', 65, F + 1, 45); g.mark('chest:parts', 48, F + 1, 59); g.mark('item:pump_handle', 62, F + 1, 56); g.mark('item:stove_door', 57, F + 1, 40); g.set(60, F + 1, 39, 'toolbox:bench'); g.mark('sign:RINGS AND THINGS, POLISHED', 62, F + 1, 39); g.mark('point:tag_wall', 66, F + 1, 58)
    for z in (40, 56): g.hanging_lamp(62, F + 11, z, 4)
    g.tube(57, F + 12, 56, 2.6, 4, 'riveted_beam', inside='air'); g.disc(57, F + 12, 56, 2.6, 'riveted_beam'); [g.box(57 + a, F + 16, 56 + b, 57 + a, F + 18, 56 + b, 'chain') for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2))]
    g.box(63, F + 1, 46, 65, F + 9, 48, 'pine_heartwood'); g.box(56, F + 8, 47, 66, F + 9, 47, 'pine_heartwood[axis=x]'); g.box(55, F + 5, 46, 57, F + 8, 48, 'riveted_beam'); g.box(55, F + 4, 46, 57, F + 4, 48, 'iron_block'); g.ring(65, F + 6, 50, 3, 'brass_trim', axis='z'); g.line((52, F, 48), (52, F, 60), 'blackstone'); g.line((52, F, 60), (64, F, 60), 'blackstone'); g.box(54, F, 46, 58, F, 48, 'polished_blackstone'); g.set(56, F + 1, 47, 'anvil[facing=east]'); g.mark('point:show_anvil', 56, F + 2, 47)
    for z in (37, 39): g.box(67, F + 1, z, 67, F + 4, z, 'pine_board'); g.set(66, F + 2, z, 'tripwire_hook[facing=west]')
    g.arch(68, F + 1, 50, 3, 4, HW, 'east', style='flat')
    # the hearth room, which has a front, a back and most of a roof
    g.box(69, G - 2, 35, 103, F, 63, 'moss_brick'); g.hollow(68, F, 36, 102, F + 8, 62, PL, floor=PI, roof=PI); g.box(68, F + 1, 49, 68, F + 4, 51, 'air')
    for x in range(68, 103, 6 if False else 7): g.box(x, F, 62, x, F + 8, 62, HW); g.box(x, F, 36, x, F + 8, 36, HW)
    g.box(68, F + 8, 62, 102, F + 8, 62, HW + '[axis=x]'); g.box(68, F + 4, 62, 102, F + 4, 62, HW + '[axis=x]')
    g.gable(68, F + 9, 36, 102, 62, 'shingle', 'x', 1, 2, wall=PL); g.box(68, F + 9, 38, 68, F + 21, 60, PL)
    g.replace('shingle', 'drawn_board', 90, F + 6, 30); g.replace('shingle_stairs', 'air', 90, F + 6, 30); g.replace('shingle_slab', 'air', 90, F + 6, 30)
    for x in range(91, 105):
        if x % 4: g.replace('drawn_board', 'air', x, F + 10, 33, x, F + 30, 65)
    g.hip(86, F + 24, 47, 86, 51, 'shingle', 1, 1); g.window(102, F + 11, 49, 5, 6, 'east', 'skylight', HW, bars=HW)
    for x in (72, 76, 92, 96): g.window(x, F + 2, 62, 1, 2, 'south', 'skylight', None, shutters='pine_board' if False else 'spruce')
    for x in (73, 87): g.window(x, F + 2, 36, 3, 3, 'north', 'skylight', HW)
    g.arch(84, F + 1, 62, 3, 4, HW, 'south', style='flat'); g.box(82, F, 63, 86, F, 65, 'moss_brick'); g.stairs(84, F, 66, 1, 'moss_brick', 'north', 5); g.box(81, F + 6, 63, 87, F + 6, 65, 'shingle'); [g.box(x, F + 1, 65, x, F + 5, 65, HW) for x in (81, 87)]; g.set(84, F + 5, 63, 'lantern[hanging=true]')
    g.set(78, F + 1, 38, 'gap_door[facing=south]'); g.box(77, F + 1, 37, 79, F + 1, 37, 'moss_brick'); g.box(78, F + 2, 37, 78, F + 9, 37, 'patched_copper'); g.set(77, F + 1, 38, 'smoker[facing=south,lit=false]'); g.set(79, F + 1, 38, 'barrel[facing=up]'); g.set(80, F + 1, 38, 'water_cauldron[level=3]'); g.mark('point:stove', 78, F + 1, 40)
    g.box(73, F + 1, 47, 83, F + 1, 48, 'pine_board_slab[type=top]'); [g.set(x, F + 1, z, f'pine_board_stairs[facing={f}]') for x in range(73, 84, 2) for z, f in ((46, 'north'), (49, 'south'))]; g.set(78, F + 2, 47, 'stew_pot'); g.mark('point:stew_pot', 78, F + 2, 47); g.set(75, F + 2, 48, 'two_cups'); g.set(81, F + 2, 47, 'candle[candles=3,lit=true]'); g.set(73, F + 2, 47, 'cake')
    g.mark('npc:spare', 80, F + 1, 43); g.set(74, F + 1, 39, 'worn_chair[facing=south]'); g.rug(73, F + 1, 40, 76, 42, 'red', 'orange'); g.set(70, F + 1, 40, 'bookshelf'); g.shelf(69, F + 1, 43, 4, 3, 'east'); g.bed(70, F + 1, 56, 'east', 'light_blue', 'spruce'); g.bed(70, F + 1, 59, 'east', 'orange', 'spruce'); g.mark('point:first_bed', 73, F + 1, 57)
    g.set(88, F + 1, 60, 'guest_book[facing=north]'); g.set(80, F + 1, 61, 'wish_slate[facing=north]'); g.mark('point:door', 84, F + 1, 58); g.set(82, F + 1, 50, 'dog_bowl'); g.mark('chest:kitchen', 75, F + 1, 37); g.mark('npc:leaks', 81, F + 1, 38)
    # Pell Quickly's shelf: jars, bottles, a string of dried things and one empty hook
    [g.set(82 + i, F + 1, 37, m) for i, m in enumerate(('barrel[facing=south]', 'decorated_pot', None, 'barrel[facing=south]')) if m]; g.mark('chest:pantry', 84, F + 1, 37); [g.box(82, y, 37, 85, y, 37, 'pine_board_slab[type=top]') for y in (F + 2, F + 4)]
    [g.set(82 + i, F + 3, 37, m) for i, m in enumerate(('honey_block', 'candle[candles=4]', 'potted_brown_mushroom', 'lantern'))]; [g.set(82 + i, F + 5, 37, m) for i, m in enumerate(('potted_dead_bush', 'decorated_pot', 'potted_red_mushroom'))]; g.box(82, F + 7, 38, 89, F + 7, 38, 'pine_heartwood[axis=x]'); [g.set(x, F + 6, 38, 'hanging_roots') for x in (82, 83, 85, 87, 88)]
    g.mark('sign:HALVES OF IDEAS. MIND THE OTHER HALF', 86, F + 1, 38)
    # the hearth itself, with a seat for everybody who has not come yet
    g.rug(88, F + 1, 46, 97, 56, 'blue', 'light_blue'); g.box(90, F + 1, 49, 94, F + 1, 53, None); g.box(91, F + 1, 50, 93, F + 1, 52, 'mossy_stone_brick_slab'); g.set(92, F + 1, 51, 'campfire[lit=true]'); g.box(91, F + 6, 50, 93, F + 6, 52, 'patched_copper'); g.box(92, F + 7, 51, 92, F + 7, 51, 'patched_copper')
    [g.set(x, F + 1, z, f'pine_board_stairs[facing={f}]') for x in range(90, 95) for z, f in ((47, 'north'), (55, 'south'))]; [g.set(96, F + 1, z, 'pine_board_stairs[facing=east]') for z in range(49, 54)]; [g.set(x, F + 1, z, 'barrel[facing=up]') for x in (89, 95) for z in (47, 55)]; [g.set(x, F + 2, z, m) for x, z, m in ((89, 47, 'two_cups'), (95, 47, 'lantern'), (89, 55, 'candle[candles=3,lit=true]'), (95, 55, 'potted_fern'))]
    g.box(94, F + 1, 61, 98, F + 1, 61, 'bookshelf'); [g.set(x, F + 2, 61, m) for x, m in ((94, 'potted_oxeye_daisy'), (95, 'globe_home'), (98, 'decorated_pot'))]
    [g.set(x, F + 5, 37, 'tripwire_hook[facing=south]') for x in range(85, 90)]; [g.hanging_lamp(x, F + 7, z, 2) for x, z in ((74, 44), (82, 52), (94, 46), (94, 56), (74, 57))]
    g.set(101, F + 1, 44, 'name_door[facing=west]'); g.mark('point:name_door', 99, F + 1, 44); g.mark('sign:THIS ONE IS YOURS. YES, YOU', 100, F + 1, 47); g.set(90, F + 1, 38, 'wardrobe[facing=south]'); g.mark('point:wardrobe', 90, F + 1, 40); g.set(92, F + 1, 60, 'floor_lamp'); g.set(76, F + 1, 60, 'armchair[facing=north]')
    # the way to LATER, and the coat rack
    g.box(94, F + 1, 36, 98, F + 5, 37, 'dark_oak_planks'); g.box(95, F + 1, 37, 97, F + 5, 37, 'air'); g.mark('gate:empty_throne', 96, F + 1, 37); g.set(99, F + 1, 38, 'coat_rack'); g.mark('sign:SPARE HATS', 93, F + 1, 38)
    g.stairs(100, F + 1, 59, 8, 'chalk_step', 'north', 3); g.box(99, F + 9, 50, 101, F + 9, 59, None); g.box(99, F + 8, 53, 101, F + 8, 59, 'air'); g.mark('npc:upstairs', 97, F + 1, 60)
    # the attic
    [g.rail(90, F + 8, 36, 102, F + 8, 62, 'oak_fence', on=m) for m in ('pine', 'chalk_plaster')]
    g.box(70, F + 9, 40, 98, F + 9, 58, None); g.mark('chest:attic', 72, F + 9, 49); g.crates(76, F + 9, 42, 7, spread=2); g.bed(74, F + 9, 55, 'south', 'white', 'spruce'); g.set(80, F + 9, 49, 'paper_lamp'); g.set(92, F + 9, 45, 'drafting_table[facing=south]'); g.set(88, F + 9, 55, 'paper_lamp'); g.mark('point:attic', 86, F + 9, 49); g.set(84, F + 9, 42, 'loom'); g.window(68, F + 12, 49, 3, 4, 'west', 'skylight', HW)
    # the drafting room, half wall and half intention
    g.box(103, G - 2, 40, 117, F, 60, 'moss_brick'); g.box(102, F, 40, 117, F, 60, mix(('blueprint_tile', 5), ('pine_board', 2))); g.walls(102, F + 1, 40, 117, F + 7, 60, PL); g.box(103, F + 1, 41, 116, F + 7, 59, 'air'); g.replace('chalk_plaster', 'drawn_board', 111, F + 1, 40, 117, F + 7, 60)
    g.where(110, F + 3, 40, 117, F + 7, 60, lambda X, Y, Z: ((X == 117) | (Z == 40) | (Z == 60)) & ((X * 3 + Y * 5 + Z * 7) % 4 < (X - 108) / 3.2), 'air'); g.arch(102, F + 1, 47, 3, 4, HW, 'east', style='flat'); g.box(102, F + 8, 40, 111, F + 8, 60, 'skylight'); edges(g, 102, F + 8, 40, 117, F + 8, 60, 'riveted_beam')
    g.set(108, F + 1, 50, 'drafting_table[facing=south]'); g.mark('point:drafting', 108, F + 1, 52); g.mark('npc:tall_order', 105, F + 1, 43); g.shelf(110, F + 1, 41, 5, 4, 'south', 'drawers', PI); g.set(104, F + 1, 57, 'cartography_table'); g.set(105, F + 1, 57, 'lectern[facing=north]'); g.crates(114, F + 1, 57, 3); g.mark('point:dawnecho', 106, F + 1, 56); g.mark('chest:drawer', 113, F + 1, 43); [g.hanging_lamp(x, F + 7, 50, 2) for x in (105, 111)]; g.set(113, F + 1, 48, 'research_desk[facing=west]'); g.mark('point:research', 111, F + 1, 48); g.mark('sign:BRING ONE OF EVERYTHING', 112, F + 1, 45)
    # and the part that is still only drawn
    g.arch(117, F + 1, 50, 3, 4, None, 'east', style='flat'); g.where(118, F, 34, 134, F, 60, lambda X, Y, Z: ((X + Z) % 5 > 0) | (Z == 50), mix(('blueprint_tile', 4), ('drawn_board', 1))); g.box(118, G - 1, 34, 134, G, 60, None); edges(g, 118, F, 34, 134, F + 12, 60); edges(g, 118, F, 34, 134, F + 6, 60); g.line((118, F + 12, 34), (126, F + 19, 47), 'drawn_board'); g.line((134, F + 12, 34), (126, F + 19, 47), 'drawn_board'); g.line((118, F + 12, 60), (126, F + 19, 47), 'drawn_board'); g.line((134, F + 12, 60), (126, F + 19, 47), 'drawn_board')
    for k in range(0, 31, 6): g.ring(126, F + k, 42, 6, 'drawn_board' if k else 'blueprint_tile')
    for a in range(8): g.box(round(126 + math.cos(a * math.pi / 4) * 6), F, round(42 + math.sin(a * math.pi / 4) * 6), round(126 + math.cos(a * math.pi / 4) * 6), F + 30, round(42 + math.sin(a * math.pi / 4) * 6), 'chalk_step_wall')
    g.arch(126, F + 1, 48, 3, 4, None, 'south', style='flat'); g.spiral(126, F, 42, 4, 30, 'chalk_step', 'drawn_board'); g.rail(119, F + 1, 35, 133, F + 29, 49, 'chalk_step_wall', 'chalk_step', 'chalk_step'); g.ring(126, F + 30, 42, 5.5, 'chalk_step', t=2); g.railing([(126 + round(math.cos(a / 8 * math.pi) * 6), F + 31, 42 + round(math.sin(a / 8 * math.pi) * 6)) for a in range(17)], 'chalk_step_wall'); g.mark('point:drawn_tower', 131, F + 31, 42); g.mark('chest:drawer', 122, F + 31, 41)


def compasses(g, G):
    """The pair of compasses that stands over the house. One point is in the finished half, the pencil is still drawing the other."""
    top = (90, G + 51, 48)
    for (a, b), m in ((((38, G - 1, 58), top), mix(('patched_copper', 4), ('cut_copper', 1))), ((top, (134, G + 9, 66)), mix(('patched_copper', 4), ('cut_copper', 1)))): g.line(a, b, m, r=1.2)
    g.line((134, G + 9, 66), (140, G - 1, 69), 'yellow_concrete', r=1.6); g.line((139, G, 68), (140, G - 1, 69), 'black_concrete', r=.6); g.sphere(134, G + 9, 66, 2.6, 'riveted_beam'); g.line((37, G + 1, 58), (34, G - 3, 60), 'iron_block', r=.6)
    g.ring(90, G + 46, 48, 3, 'patched_copper', t=1, axis='z'); g.line((64, G + 27, 53), (112, G + 29, 57), 'riveted_beam', r=.6); g.sphere(90, G + 51, 48, 2.6, 'cut_copper'); g.box(90, G + 53, 48, 90, G + 55, 48, 'riveted_beam')


def cellar(g, G):
    """LATER: hundreds of drawers, and a lamp that was left on."""
    F, C = G + 1, G - 13
    g.box(84, C, 37, 93, F - 1, 59, 'moss_brick'); g.stairs(89, C + 1, 53, 14, 'moss_brick', 'north', 3, fill=False); g.box(88, C + 1, 54, 90, C + 4, 57, 'air'); g.box(86, C + 1, 54, 87, C + 3, 56, 'air'); g.box(88, F, 41, 90, F, 44, 'air'); g.railing([(87, F + 1, 41), (87, F + 1, 45), (91, F + 1, 45), (91, F + 1, 41)], 'chalk_step_wall'); g.set(90, C + 3, 57, 'lantern'); g.mark('point:later_door', 87, C + 1, 55); g.mark('sign:LATER', 88, C + 1, 57); g.light(89, C + 9, 47, 9)
    g.hollow(55, C, 31, 85, C + 10, 61, 'drawers', floor=mix(('pine_board', 5), ('sawdust', 1)), roof='pine_board'); g.box(83, C + 1, 54, 85, C + 3, 56, 'air'); g.box(85, C + 1, 54, 85, C + 3, 56, 'later_door')
    for x in (60, 66, 74, 80):
        for z0, z1 in ((34, 43), (49, 52)): g.box(x, C + 1, z0, x, C + 7, z1, 'drawers'); g.box(x, C + 8, z0, x, C + 8, z1, 'pine_board_slab[type=bottom]')
    g.disc(70, C, 46, 4, 'blueprint_tile'); g.set(70, C + 1, 46, 'pine_board'); g.set(70, C + 2, 46, 'paper_lamp'); g.mark('point:later', 71, C + 1, 48); g.mark('npc:drawer_114', 68, C + 1, 48); [g.hanging_lamp(x, C + 9, z, 2, 'soul_lantern') for x in (63, 77) for z in (38, 46, 56)]; g.mark('chest:drawer', 57, C + 1, 58); g.mark('chest:drawer', 82, C + 1, 33); g.mark('mob:thumbnail:1', 63, C + 1, 57)
    [g.box(x, C + 1, z, x + 1, C + 1, z, 'pine_board_slab[type=bottom]') for x, z in ((62, 46), (77, 47))]; g.ladder(57, C + 1, 32, 7, 'south')
    # out through the back, to where somebody packed in a hurry
    g.box(69, C, 1, 72, C, 31, 'moss_brick'); g.box(70, C + 1, 2, 71, C + 3, 31, 'air'); g.box(60, C, 1, 80, C, 12, None); g.floor(62, C, 1, 80, 9, mix(('pine_board', 6), ('spruce_planks', 1))); g.box(62, C + 1, 1, 80, C + 4, 9, 'air')
    for x in (62, 71, 80): g.box(x, C + 1, 1, x, C + 5, 1, 'pine_heartwood'); g.box(x, C - 4, 5, x, C - 1, 5, 'chain')
    g.box(62, C + 5, 1, 80, C + 5, 9, 'pine_board'); g.railing([(63, C + 1, 1), (70, C + 1, 1), (79, C + 1, 1)], 'oak_fence'); [g.rail(58, C, 2, 84, C, 9, 'oak_fence', on=m) for m in ('pine_board', 'spruce_planks')]; g.set(64, C + 1, 8, 'dusty_shelf[facing=north]'); g.set(65, C + 1, 8, 'dusty_shelf[facing=north]'); g.mark('point:underneath', 65, C + 1, 5); g.mark('chest:under', 78, C + 1, 7); g.set(71, C + 4, 4, 'lantern[hanging=true]'); g.set(66, C + 1, 7, 'dog_bowl')


def yards(g, G):
    """Around the house: pump, practice yard, the wall that fills itself, the garden."""
    g.path([(84, G, 67), (86, G, 90), (88, G, 118), (88, G, 150)], mix(('moss_brick', 3), ('gravel', 2), ('chalk_rock', 1)), 5); g.path([(86, G, 98), (72, G, 101), (62, G, 100)], mix(('moss_brick', 3), ('gravel', 2)), 4); g.path([(86, G, 86), (106, G, 84), (122, G, 88)], mix(('gravel', 3), ('sawdust', 2)), 4); g.path([(88, G, 108), (100, G, 112), (110, G, 114)], mix(('gravel', 3), ('sawdust', 2)), 3); g.path([(57, G, 64), (60, G, 72), (84, G, 78)], mix(('gravel', 2), ('coarse_dirt', 2)), 3)
    g.terrace(74, G, 70, 79, 74, 'moss_brick', 1); g.set(76, G + 1, 71, 'gap_handle[facing=south]'); g.box(75, G + 1, 72, 77, G + 1, 73, 'water_cauldron[level=1]'); g.mark('point:pump', 74, G + 1, 73)
    # practice yard
    g.terrace(121, G, 78, 147, 99, 'moss_brick', 1); g.floor(122, G, 79, 146, 98, mix(('sand', 4), ('sawdust', 2)), border='pine_board'); [g.railing([(121, G + 1, 78), (147, G + 1, 78)], 'oak_fence', 'pine_heartwood', 6), g.railing([(147, G + 1, 78), (147, G + 1, 99)], 'oak_fence', 'pine_heartwood', 6), g.railing([(121, G + 1, 99), (147, G + 1, 99)], 'oak_fence', 'pine_heartwood', 6)]
    g.set(134, G + 1, 88, 'class_board[facing=south]'); g.set(136, G + 1, 88, 'last_parts_jar[facing=south]'); g.mark('point:practice', 134, G + 1, 91)
    for x in (128, 134, 140): g.box(x, G + 1, 80, x, G + 1, 80, 'oak_fence'); g.set(x, G + 2, 80, 'target'); g.box(x - 1, G + 1, 79, x + 1, G + 3, 79, 'hay_block')
    for x, z in ((144, 84), (144, 92)): g.box(x, G + 1, z, x, G + 2, z, 'oak_fence'); g.set(x, G + 3, z, 'carved_pumpkin[facing=west]')
    [g.lamp_post(x, G + 1, z, 3, 'riveted_beam') for x, z in ((123, 81), (145, 96))]
    # the wall that fills itself
    g.box(103, G + 1, 70, 133, G + 8, 70, 'chalk_plaster'); [g.box(x, G, 70, x, G + 9, 71, 'riveted_beam') for x in range(103, 134, 5)]; g.box(103, G, 71, 133, G, 74, 'moss_brick'); g.box(102, G + 10, 69, 134, G + 10, 73, 'shingle'); g.box(102, G + 9, 70, 134, G + 9, 70, 'pine_heartwood[axis=x]'); g.box(102, G + 11, 70, 134, G + 11, 72, 'shingle_slab[type=bottom]'); g.mark('sign:SO FAR', 118, G + 1, 74); g.mark('point:trophies', 116, G + 1, 73)
    n = 0
    for y in (G + 8, G + 6, G + 4, G + 2):
        for x in range(104, 133):
            if (x - 103) % 5 in (2, 4): g.mark(f'point:trophy_{n}', x, y, 71); n += 1
    [g.light(x, G + 6, 73, 11) for x in range(106, 133, 6)]
    # the garden
    g.railing([(107, G + 1, 103), (137, G + 1, 103), (137, G + 1, 125), (107, G + 1, 125), (107, G + 1, 117)], 'oak_fence', 'pine_heartwood', 6); g.railing([(107, G + 1, 111), (107, G + 1, 103)], 'oak_fence', 'pine_heartwood', 6)
    for z in range(106, 124, 4): g.box(110, G, z, 122, G, z, 'water'); [g.set(x, G + 1, z + 1, 'garden_bed') for x in range(110, 123, 2)]
    g.floor(125, G, 105, 135, 123, mix(('moss_brick', 3), ('gravel', 1))); edges(g, 125, G + 1, 105, 135, G + 6, 123, 'pine_heartwood'); g.where(125, G + 2, 105, 135, G + 5, 123, lambda X, Y, Z: (X == 125) | (X == 135) | (Z == 105) | (Z == 123), 'skylight'); g.gable(125, G + 7, 105, 135, 123, 'skylight', 'z', 1, 0, wall='skylight'); edges(g, 125, G + 1, 105, 135, G + 6, 123, 'pine_heartwood'); g.arch(125, G + 1, 114, 3, 4, 'pine_heartwood', 'west', style='flat'); [g.set(x, G + 1, z, 'garden_bed') for z in range(107, 122, 3) for x in (128, 129, 132, 133)]; g.set(130, G + 6, 114, 'lantern[hanging=true]'); g.box(130, G + 7, 114, 130, G + 11, 114, 'chain')
    g.mark('npc:last_but_one', 115, G + 1, 104); g.mark('point:garden', 114, G + 1, 121); g.box(116, G + 1, 104, 116, G + 1, 104, 'composter'); [g.set(x, G + 1, 104, 'ladder_beans') for x in (118, 120, 122)]
    # ground that is yours
    for x0, z0, x1, z1 in ((66, 108, 82, 124), (94, 122, 106, 136), (64, 128, 80, 142)):
        [(g.set(x, G + 1, z, 'chalk_step_wall'), g.set(x, G + 2, z, 'paper_lamp')) for x in (x0, x1) for z in (z0, z1)]
    for i, (x0, z0, x1, z1) in enumerate(((66, 108, 82, 124), (94, 122, 106, 136), (64, 128, 80, 142))): g.set((x0 + x1) // 2, G + 1, z1 + 1 if i < 2 else z0 - 1, 'plot_post[facing=south]'); g.mark(f'point:plot_{i}', (x0 + x1) // 2, G + 1, (z0 + z1) // 2)
    g.set(95, G + 1, 82, 'pet_basket[facing=west]'); g.mark('point:pets', 93, G + 1, 82); [g.house(x, G, 78, x + 3, 81, 1, wall='pine_board', frame='pine_heartwood', roof='shingle', base='moss_brick', floor='pine_board', door='south') if False else (g.box(x, G + 1, 77, x + 3, G + 2, 79, 'pine_board'), g.box(x + 1, G + 1, 79, x + 2, G + 2, 79, 'air'), g.box(x + 1, G + 1, 78, x + 2, G + 1, 78, 'air'), g.gable(x, G + 3, 77, x + 3, 79, 'shingle', 'z', 1, 0, wall='pine_board')) for x in (97, 102)]; g.railing([(93, G + 1, 76), (108, G + 1, 76), (108, G + 1, 84)], 'oak_fence', 'pine_heartwood', 5)
    [g.mark(f'point:dummy_{i}', x, G + 1, z) for i, (x, z) in enumerate(((127, 85), (131, 83), (139, 85), (142, 94)))]
    g.mark('sign:YOURS. BUILD WHAT YOU LIKE', 83, G + 1, 112); g.mark('sign:YOURS TOO', 81, G + 1, 130)


def house_isle(g):
    G = 56; H = isle(g, 88, G, 80, 82, 79, 46, 'grass_block', 'dirt', ROCK, 4, 4, 58)
    g.box(76, G - 20, 151, 100, G + 8, 158, 'air')
    # the landing: a rock, a jetty, the Mark, and a bridge that is three planks short
    X, Z = np.meshgrid(np.arange(176), np.arange(176), indexing='ij'); d = np.hypot(X - 88, Z - 167) / 8.4; g.where(78, G - 14, 158, 98, G, 175, lambda x, Y, z: (d[x, z] < 1) & (Y >= G - 13 * np.clip(1 - d[x, z] ** 2, 0, 1) ** .6), ROCK); g.disc(88, G, 167, 7, mix(('moss_brick', 4), ('stone_bricks', 2)))
    g.box(87, G, 174, 89, G, 175, 'pine_board'); g.disc(88, G, 168, 2, 'chalk_rock'); g.set(88, G, 168, 'chiseled_stone_bricks'); g.mark('spawn', 88, G + 1, 168); g.box(81, G, 148, 95, G, 150, 'moss_brick')
    g.box(87, G, 150, 89, G, 160, 'pine_board'); [g.box(x, G + 1, z, x, G + 1, z, 'oak_fence') for x in (86, 90) for z in range(150, 161)]; [g.box(x, G, 150, x, G, 160, 'pine_heartwood[axis=z]') for x in (86, 90)]
    for i, z in enumerate((153, 155, 157)): g.box(87, G, z, 89, G, z, 'air'); g.box(87, G, z, 89, G, z, 'gap_plank[facing=south]'); g.mark(f'point:gap_{i}', 88, G + 1, z)
    g.mark('point:first_gap', 88, G + 1, 160); g.mark('chest:jetty', 84, G + 1, 165); g.mark('point:jetty_chest', 85, G + 1, 165); g.mark('sign:THREE SHORT', 91, G + 1, 161); g.crates(83, G + 1, 168, 4); [g.lamp_post(x, G + 1, 161, 3, 'riveted_beam', 'lantern', None, 'moss_brick') for x in (83, 93)]
    g.box(82, G + 1, 171, 82, G + 5, 173, None); [g.box(x, G + 1, 172, x, G + 5, 172, 'dark_oak_log') for x in (92, 96)]; g.box(92, G + 6, 172, 96, G + 6, 172, 'dark_oak_log[axis=x]'); g.box(93, G, 172, 95, G, 172, 'moss_brick'); g.box(92, G + 7, 172, 96, G + 7, 172, 'spruce_slab[type=bottom]'); g.box(92, G - 3, 171, 96, G, 173, 'moss_brick'); g.mark('gate:firstmark', 94, G + 1, 172); g.mark('sign:FIRSTMARK, MIND THE DOG', 91, G + 1, 171)
    yards(g, G); gateways(g, 42, G, 100); workshop(g, G); cellar(g, G); compasses(g, G)
    # NEARLY's bench, for later, and the people of the yard
    g.box(110, G + 1, 78, 113, G + 1, 78, 'pine_board_slab[type=top]'); g.set(114, G + 1, 78, 'anvil'); g.mark('point:nearly_bench', 112, G + 1, 80); g.mark('npc:mind_your_head', 90, G + 1, 69); g.mark('npc:jot', 80, G + 1, 82); g.mark('point:crane_spot', 92, G + 1, 73); g.mark('point:twin', 82, G + 2, 41); g.mark('point:drawer_friends', 98, G + 1, 96); g.mark('npc:half_past', 100, G + 1, 88); g.box(101, G + 1, 87, 101, G + 1, 87, 'pine_heartwood')
    for x, z, h in ((26, 64, 11), (22, 78, 9), (34, 44, 10), (30, 124, 9), (46, 134, 12), (58, 146, 9), (112, 142, 10), (128, 134, 8), (150, 72, 11), (148, 58, 9), (96, 16, 10), (108, 20, 12), (44, 26, 9), (118, 24, 8), (152, 104, 9)):
        if H[x, z] > 0: pine(g, x, H[x, z] + 1, z, h)
    for x, z in ((140, 46), (146, 62), (138, 30), (122, 14), (144, 112)):
        if H[x, z] > 0: drawn(g, x, H[x, z] + 1, z, 7)
    for x, z in ((70, 88), (104, 98), (72, 142), (140, 72), (24, 92)): g.rocks(x, G + 1, z, 2)
    [g.lamp_post(x, G + 1, z, 4, 'riveted_beam') for x, z in ((82, 80), (91, 104), (84, 120), (92, 138), (100, 81), (66, 97))]
    strew(g, H, mix(('short_grass', 6), ('cupmoss', 1), ('raincress', 1), ('oxeye_daisy', 1), ('dandelion', 1)), .09); [g.mark(k, x, H[x, z] + 1, z) for k, x, z in (('mob:sawhorse:2', 98, 126), ('mob:shaving:3', 70, 72), ('mob:lampfly:3', 100, 104), ('mob:inkling:2', 90, 130))]
    g.mark('point:lost_hand', 60, G + 1, 80)
    for k, x, z in (('conservator', 128, 73), ('clement', 66, 90), ('phyllis', 78, 67)): g.mark(f'point:resident_{k}', x, G + 1, z)
    [g.mark('item:makers_tag', x, G + 1, z) for x, z in ((42, 92), (130, 121), (143, 97), (85, 162), (100, 130))]; [g.mark('item:makers_tag', x, G + y, z) for x, y, z in ((90, 10, 52), (48, 2, 38), (115, 2, 46), (58, -12, 45), (79, -12, 58), (68, -12, 3))]
    # a white stair that nobody drew, behind NOT THIS ONE
    g.stairs(20, G + 1, 107, 9, 'smooth_quartz', 'west', 3, fill=False); g.set(12, G + 11, 107, 'sea_lantern'); g.mark('sign:NOBODY DREW THIS', 20, G + 1, 110)


# --- the Great Crane --------------------------------------------------------------------------------------------------
# The home grid is 44 longer to the north, so that the crane fits behind the house. Everything below is in its cells.
NORTH, MX, MZ, JIB = 44, 88, 61, 56 + 92


def truss(g, x0, y0, z0, x1, y1, z1, chord, web, step=6):
    """A square lattice beam along z or y."""
    edges(g, x0, y0, z0, x1, y1, z1, chord)
    if y1 - y0 > z1 - z0:
        for k, y in enumerate(range(y0, y1 - step + 1, step)):
            edges(g, x0, y, z0, x1, y, z1, chord)
            for a, b in ((x0, x1), (x1, x0)) if k % 2 else ((x1, x0), (x0, x1)): [g.line((a, y, z), (b, y + step, z), web) for z in (z0, z1)]
            for a, b in ((z0, z1), (z1, z0)): [g.line((x, y, a), (x, y + step, b), web) for x in (x0, x1)]
    else:
        for k, z in enumerate(range(z0, z1 - step + 1, step)):
            edges(g, x0, y0, z, x1, y1, z, chord); a, b = (y0, y1) if k % 2 else (y1, y0); [g.line((x, a, z), (x, b, z + step), web) for x in (x0, x1)]; g.line((x0, y1, z), (x1, y1, z + step), web)


def crane(g, G, done):
    """done: how much of it is steel. 0: up to the third floor, 1: the arm as well, 2: everything, with the lamps on."""
    S, W, PAINT = 'riveted_beam', 'lattice', 'painted_steel'; steel = lambda k: (S, W) if done >= k else ('drawn_board', 'chalk_step'); y1 = G + 92
    if not done: g.box(MX - 9, G - 7, MZ - 9, MX + 9, G, MZ + 9, mix(('moss_brick', 4), ('stone_bricks', 2), ('cobblestone', 1))); g.box(MX - 8, G + 1, MZ - 8, MX + 8, G + 1, MZ + 8, 'moss_brick')
    # the tower, four legs that lean in
    for k in range(0, 15):
        a = 8 if k < 3 else 7 if k < 6 else 6; y = G + 1 + k * 6; c, w = (S, W) if k < 9 else steel(1)
        if done and k < 9: continue
        for x, z in ((MX - a, MZ - a), (MX + a - 1, MZ - a), (MX - a, MZ + a - 1), (MX + a - 1, MZ + a - 1)): g.box(x, y, z, x + 1, y + 6, z + 1, c)
        edges(g, MX - a, y + 6, MZ - a, MX + a, y + 6, MZ + a, PAINT if c == S else c)
        for q, r in ((-1, 1), (1, -1)): [g.line((MX + q * a, y + 1, z), (MX + r * a, y + 6, z), w) for z in (MZ - a, MZ + a) if not (k == 0 and z == MZ + a)]; [g.line((x, y + 1, MZ + q * a), (x, y + 6, MZ + r * a), w) for x in (MX - a, MX + a)]
    if not done:
        g.box(MX - 2, G + 1, MZ + 6, MX + 2, G + 6, MZ + 9, 'air'); g.box(MX - 4, G + 1, MZ - 4, MX + 4, G + 1, MZ + 4, 'pine_board'); g.spiral(MX, G + 1, MZ, 4, 90, 'pine_board', 'pine_heartwood')
        for y, name in ((G + 23, 'gear'), (G + 45, 'camp'), (G + 67, 'view')):
            X, Z = mesh(g); g.where(MX - 7, y, MZ - 7, MX + 7, y, MZ + 7, lambda a, Y, b: np.hypot(a - MX, b - MZ) > 4.3, 'pine_board'); g.railing([(MX - 7, y + 1, MZ - 7), (MX + 7, y + 1, MZ - 7), (MX + 7, y + 1, MZ + 7), (MX - 7, y + 1, MZ + 7), (MX - 7, y + 1, MZ - 7)], 'oak_fence', 'pine_heartwood', 7); [g.set(MX + a, y + 2, MZ + b, 'lantern') for a, b in ((-7, -7), (7, 7), (7, -7), (-7, 7))]
        y = G + 23; [g.ring(MX - 9, y + 6, MZ + dz, r, PAINT if r > 4 else 'brass_trim', t=1, axis='x') or [g.line((MX - 9, y + 6, MZ + dz), (MX - 9, round(y + 6 + math.sin(a) * r), round(MZ + dz + math.cos(a) * r)), 'riveted_beam') for a in np.arange(0, 6.2, .79)] for r, dz in ((8, 0), (4, 11))]; g.mark('chest:parts', MX + 6, y + 1, MZ); g.mark('sign:GEARS. FINGERS OUT', MX + 6, y + 1, MZ + 4)
        y = G + 45; g.bed(MX - 5, y + 1, MZ - 4, 'east', 'orange', 'spruce'); g.set(MX + 5, y + 1, MZ - 4, 'armchair[facing=west]'); g.set(MX + 5, y + 1, MZ - 2, 'floor_lamp'); g.crates(MX + 4, y + 1, MZ + 5, 3, spread=1); g.mark('chest:kitchen', MX - 4, y + 1, MZ + 5); g.set(MX - 5, y + 1, MZ + 1, 'stew_pot')
        y = G + 67; g.set(MX, y + 1, MZ + 6, 'floor_lamp'); g.mark('item:makers_tag', MX + 4, y + 1, MZ - 5); g.mark('sign:THE HOUSE LOOKS SMALLER FROM HERE. SO DO THE WORRIES', MX - 5, y + 1, MZ + 6); g.mark('chest:attic', MX - 4, y + 1, MZ - 5)
    # the arm to the south, a short one to the north, and the way along it
    A, B_, C_ = MZ + 9, MZ + 78, MZ + 116
    for z0, z1, k in ((A, B_, 1), (B_, C_, 2), (6, MZ - 9, 1)):
        if done and done != k and not (done == 2 and k == 1 and False): continue
        c, w = (S, W) if done >= k else ('drawn_board', 'chalk_step') if k == 1 else ('chalk_step', 'chalk_step'); truss(g, MX - 3, JIB, z0, MX + 3, JIB + 6, z1, c, w)
        if done >= k: [g.box(x, JIB, z0, x, JIB, z1, PAINT) for x in (MX - 3, MX + 3)]; [(g.box(MX - 3, JIB + 6, z, MX + 3, JIB + 6, z, S), g.set(MX, JIB + 5, z, 'lantern[hanging=true]')) for z in range(z0 + 6, z1, 12)]
    if not done:
        g.box(MX - 1, JIB, 8, MX + 1, JIB, MZ - 9, 'pine_board'); g.box(MX - 1, JIB, A, MX + 1, JIB, C_ - 1, 'pine_board'); [g.box(MX + s, JIB + 1, z, MX + s, JIB + 1, z, 'oak_fence') for s in (-2, 2) for z in [*range(8, MZ - 9), *range(A, C_)] if z % 2 == 0]; g.box(MX - 2, JIB + 1, C_, MX + 2, JIB + 3, C_, 'air'); g.mark('point:jib_end', MX, JIB + 1, C_ - 3); g.set(MX + 1, JIB + 1, C_ - 6, 'plane_rack[facing=south]'); g.mark('sign:MIND THE END', MX - 1, JIB + 1, C_ - 8)
        g.rail(MX - 3, JIB, C_ - 3, MX + 3, JIB, C_, 'oak_fence')
        # the machine room
        g.box(MX - 9, JIB, MZ - 9, MX + 9, JIB, MZ + 9, 'pine_board'); edges(g, MX - 9, JIB, MZ - 9, MX + 9, JIB, MZ + 9, S); g.where(MX - 4, JIB, MZ - 4, MX + 4, JIB, MZ + 4, lambda X, Y, Z: np.hypot(X - MX, Z - MZ) <= 4.3, 'air'); g.spiral(MX, G + 80, MZ, 4, 12, 'pine_board', 'pine_heartwood')
        g.walls(MX - 9, JIB + 1, MZ - 9, MX + 9, JIB + 8, MZ + 9, 'patched_copper'); g.where(MX - 9, JIB + 3, MZ - 9, MX + 9, JIB + 6, MZ + 9, lambda X, Y, Z: ((X == MX - 9) | (X == MX + 9)) & ((Z - MZ) % 6 != 3) | ((Z == MZ - 9) | (Z == MZ + 9)) & ((X - MX) % 6 != 3), 'skylight'); [g.box(x, JIB + 1, z, x, JIB + 9, z, S) for x in (MX - 9, MX + 9) for z in (MZ - 9, MZ + 9)]; g.hip(MX - 9, JIB + 9, MZ - 9, MX + 9, MZ + 9, 'shingle', .6, 2, 5)
        for z in (MZ - 9, MZ + 9): g.box(MX - 1, JIB + 1, z, MX + 1, JIB + 4, z, 'air')
        g.cyl(MX - 6, JIB + 4, MZ, 2.6, 1, 'brass_trim'); [g.box(MX - 7, JIB + 2, z, MX - 5, JIB + 5, z, 'pine_heartwood') for z in (MZ - 5, MZ + 5)]; [g.ring(MX - 6, JIB + 4, z, 2.4, 'brown_wool' if z % 2 else 'white_wool', axis='z') for z in range(MZ - 4, MZ + 5)]; [g.ring(MX + 8, JIB + 5, MZ + dz, r, m, axis='x') for r, dz, m in ((3, -3, 'brass_trim'), (2, 3, PAINT))]; g.set(MX + 7, JIB + 1, MZ + 6, 'crane_bell[facing=west]'); g.mark('point:crane_top', MX + 5, JIB + 1, MZ + 6); [g.hanging_lamp(MX + a, JIB + 8, MZ + b, 1) for a, b in ((5, 5), (-5, -7), (5, -5))]; g.mark('chest:attic', MX + 6, JIB + 1, MZ - 7); g.mark('npc:halyard', MX + 5, JIB + 1, MZ + 2)
    if not done: g.rail(MX - 8, G + 2, MZ - 8, MX + 8, JIB, MZ + 8, 'oak_fence', 'pine_board', 'pine_board')
    # the mast above it, and the stays
    if not done or done == 2:
        c, w = steel(2); [g.line((MX + a * 7, JIB + 12, MZ + b * 7), (MX, JIB + 36, MZ), c) for a in (-1, 1) for b in (-1, 1)]; [edges(g, MX - q, JIB + y, MZ - q, MX + q, JIB + y, MZ + q, w) for y, q in ((18, 5), (24, 4), (30, 2))]
        g.sphere(MX, JIB + 38, MZ, 2.2, 'glowstone' if done else 'grid_glass')
        for z in (A + 38, B_ + 4, C_ - 4, 10): g.line((MX, JIB + 36, MZ), (MX, JIB + 7, z), 'iron_block' if done else 'chalk_step_wall')
    if not done:
        # what holds the other end down: a cottage, with everybody's furniture nailed to the floor
        z, y = 15, G + 60; isle(g, MX, y, z, 11, 11, 9, 'grass_block', 'dirt', ROCK, 5, rough=.2); [g.box(MX + a, y + 1, z + b, MX + a, JIB - 1, z + b, 'chain') for a in (-8, 8) for b in (-6, 6)]; g.house(MX - 5, y, z - 5, MX + 4, z + 3, 4, wall='chalk_plaster', frame='pine_heartwood', roof='shingle', base='moss_brick', floor='pine_board', door='south'); g.set(MX - 3, y + 1, z - 3, 'big_pencil'); g.mark('chest:counterweight', MX + 2, y + 1, z - 3); g.mark('point:counterweight', MX, y + 1, z + 6); g.mark('sign:DO NOT GET UP ALL AT ONCE', MX + 3, y + 1, z + 5)
        g.box(MX, y + 1, z + 8, MX, JIB, z + 8, 'chain'); g.ladder(MX, y + 1, z + 9, JIB - y, 'south', 'rope_ladder'); g.box(MX, y + 1, z + 8, MX, JIB - 1, z + 8, 'pine_heartwood'); g.box(MX, JIB, z + 9, MX, JIB + 1, z + 9, 'rope_ladder[facing=south]'); g.box(MX, JIB, z + 8, MX, JIB + 1, z + 8, 'pine_heartwood'); g.box(MX - 1, JIB, z + 10, MX + 1, JIB, z + 10, 'pine_board')


# The world it is still building. One slice for every isle that is finished.
GX, GY, GZ, GR = MX, 56 + 56, MZ + 62, 12
SLICE = dict(wet=(mix(('moss_block', 3), ('grass_block', 3), ('blue_concrete', 2)), 'oak_leaves[persistent=true]'), cold=(mix(('basalt', 3), ('orange_terracotta', 2), ('magma_block', 1)), 'shroomlight'), road=(mix(('hay_block', 3), ('coarse_dirt', 2), ('yellow_terracotta', 1)), 'spruce_planks'), night=(mix(('light_blue_wool', 3), ('white_wool', 2), ('blue_terracotta', 1)), 'pearlescent_froglight'),
             bone=(mix(('bone_block', 3), ('moss_block', 2), ('pink_wool', 1)), 'cherry_leaves[persistent=true]'), tide=(mix(('prismarine', 3), ('end_stone', 3), ('dark_prismarine', 1)), 'sea_lantern'), proof=(mix(('snow_block', 3), ('stone', 3), ('red_sandstone', 1)), 'cut_copper'))


def the_globe(g, dx=0, dy=0, dz=0, only=None):
    x0, y0, z0 = GX - dx, GY - dy, GZ - dz; X, Z = mesh(g); ang = lambda X, Z: (np.arctan2(Z - z0, X - x0) + math.pi) / (2 * math.pi) * 7; box = (x0 - GR - 2, y0 - GR - 2, z0 - GR - 2, x0 + GR + 2, y0 + GR + 2, z0 + GR + 2); D = lambda X, Y, Z: np.sqrt((X - x0) ** 2 + (Y - y0) ** 2 + (Z - z0) ** 2)
    if only is None:
        for a in range(4): t = a * math.pi / 4; [g.set(round(x0 + math.cos(t) * math.cos(k / 40 * math.pi) * GR), round(y0 + math.sin(k / 40 * math.pi) * GR), round(z0 + math.sin(t) * math.cos(k / 40 * math.pi) * GR), 'chalk_step') for k in range(-40, 41)]
        [loop(g, x0, y0 + y, z0, math.sqrt(GR * GR - y * y), math.sqrt(GR * GR - y * y), 'drawn_board') for y in (-8, 0, 8)]; g.ring(x0, y0, z0, GR + 2, 'brass_trim'); g.line((x0, y0 - GR, z0), (x0, y0 + GR, z0), 'pine_heartwood'); g.sphere(x0, y0, z0, 2.2, 'grid_glass'); g.box(x0, y0 + GR, z0, x0, JIB - 1 - dy, z0, 'iron_block'); [g.line((x0 + a * (GR + 2), y0, z0 + b * (GR + 2)), (x0, JIB - 4 - dy, z0), 'chain') for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
        g.floor(x0 - 3, y0 - 7, z0 - 3, x0 + 3, z0 + 3, 'pine_board'); g.rail(x0 - 3, y0 - 7, z0 - 3, x0 + 3, y0 - 7, z0 + 3, 'oak_fence', on='pine_board'); g.ladder(x0, y0 - 6, z0 + 1, JIB - y0 + 6, 'south', 'rope_ladder'); g.box(x0, JIB, z0 + 1, x0, JIB + 1, z0 + 1, 'rope_ladder[facing=south]'); g.box(x0, JIB, z0, x0, JIB + 1, z0, 'pine_heartwood'); g.mark('point:globe', x0, y0 - 6, z0 + 2); g.mark('chest:globe', x0 - 2, y0 - 6, z0 - 2); return
    i = list(SLICE).index(only); m, hill = SLICE[only]; g.where(*box, lambda X, Y, Z: (D(X, Y, Z) <= GR + .2 + .8 * np.clip(g.noise(X, Z + Y, 5, i), 0, 1)) & (D(X, Y, Z) > GR - 1.4) & (np.floor(ang(X, Z)) == i) & ~((abs(X - x0) < 2) & (Z >= z0) & (Z < z0 + 4) & (Y > y0)), m)
    for k in range(4): t = (i + .3 + .15 * k) / 7 * 2 * math.pi - math.pi; q = (k - 1.4) * .42; g.sphere(round(x0 + math.cos(t) * math.cos(q) * (GR + 1)), round(y0 + math.sin(q) * (GR + 1)), round(z0 + math.sin(t) * math.cos(q) * (GR + 1)), 1.2, hill)


for k_ in SLICE:
    @build(f'globe_{k_}_slice', (30, 30, 30), base=(88 - (GX - 15), 56 - (GY - 15), 80 + NORTH - (GZ - 15)))
    def _(g, k=k_): the_globe(g, GX - 15, GY - 15, GZ - 15, k)
for n_ in (1, 2):
    @build(f'crane_{n_}', (40, 196, 180), base=(20, 56, 80 + NORTH))
    def _(g, n=n_):
        big = Grid((176, 196, 220), (88, 56, 124)); crane(big, 56, n); a = big.a[68:108, :, :180]; X, Y, Z = np.nonzero(a); lut = np.array([0] + [g.id(s) for s in big.names], np.uint16); g.a[X, Y, Z] = lut[a[X, Y, Z]]


def intentions(g, G):
    """What is going to stand here one day, drawn on the lawn at its real size. The steps of home cover their own drawing."""
    H = home_height(); C = 'chalk_step'
    def plan(x0, z0, x1, z1, text, sx, sz):
        for x in range(x0, x1 + 1): [g.set(x, G, z, C) for z in (z0, z1) if (x - x0) % 7 != 6]
        for z in range(z0, z1 + 1): [g.set(x, G, z, C) for x in (x0, x1) if (z - z0) % 7 != 6]
        [(g.set(x, G, z, 'drawn_board')) for x in (x0, x1) for z in (z0, z1)]; g.mark(f'sign:{text}', sx, G + 1, sz)
    def ring(x, z, r, text, sx, sz): [g.set(round(x + math.cos(a) * r), G, round(z + math.sin(a) * r), C) for a in np.arange(0, 6.28, .8 / r) if int(a * r / 5) % 4]; g.mark(f'sign:{text}', sx, G + 1, sz)
    plan(63, 81, 73, 90, 'A POST OFFICE, EVENTUALLY', 70, 92); [g.set(68 + a, G, 85 + b, C) for a, b in ((-3, -2), (3, -2), (-2, -1), (2, -1), (-1, 0), (1, 0), (0, 1), *((i, -2) for i in range(-2, 3)))]
    plan(18, 40, 41, 64, 'BATHS. IMAGINE THE STEAM', 42, 60); ring(30, 52, 9, 'DEEP END', 30, 42)
    plan(93, 92, 105, 105, 'MARKET. BRING SOMETHING', 98, 107); ring(52, 139, 7, 'A CANNON, IF WE ARE GOOD', 56, 129); ring(124, 138, 5, 'LIGHTHOUSE (NO SEA YET)', 118, 138); plan(95, 139, 111, 145, 'ONE LONG TABLE', 103, 137); plan(49, 23, 57, 31, 'CLOCK. HALF PAST WILL HATE IT', 53, 33); ring(59, 119, 4, 'RESERVED FOR SOMETHING GOLD', 59, 125)
    # beds, benches and stones, so that nobody has to cross a bare lawn
    q = np.random.default_rng(12)
    for z in (92, 106, 118, 132, 144):
        for s in (-1, 1):
            x = 87 + s * 6; g.box(x - 1, G, z - 3, x, G, z + 3, 'coarse_dirt'); [g.set(x - i % 2, G + 1, z - 3 + i // 2, ('evening_bell', 'milk_clover', 'rivet_thistle', 'ember_fern')[(i + z) % 4]) for i in range(14)]; [g.set(a, G, z + b, 'moss_brick') for a in (x - 2, x + 1) for b in (-3, 0, 3) if g.get(a, G + 1, z + b) is None]
    for x, z, f in ((80, 98, 'east'), (95, 112, 'west'), (80, 138, 'east'), (112, 90, 'south'), (52, 82, 'north'), (118, 124, 'north')): [g.set(x + (i if f in ('north', 'south') else 0), G + 1, z + (i if f in ('east', 'west') else 0), f'pine_board_stairs[facing={dict(east="west", west="east", north="south", south="north")[f]}]') for i in range(3)]
    GROUND = (None, "minecraft:grass_block", "grass_block")
    for i in range(130):
        a, d = q.random() * 6.28, 34 + q.random() * 42; x, z = round(88 + math.cos(a) * d), round(80 + math.sin(a) * d * .95)
        if not (2 < x < 173 and 2 < z < 173) or H[x, z] <= 0 or any(g.get(x + b, int(H[x, z]) + 1 + e, z + c) is not None for b in range(-3, 4) for c in range(-3, 4) for e in (1, 2)) or any(g.get(x + b, int(H[x, z]), z + c) not in GROUND for b in (-2, 0, 2) for c in (-2, 0, 2)): continue
        y = int(H[x, z]); k = i % 7
        if k < 2: g.sphere(x, y, z, 1.3 + q.random(), mix(('moss_brick', 2), ('stone', 2), ('moss_block', 2)))
        elif k < 4: g._cloud(x, y + 1, z, 1.7, ('azalea_leaves[persistent=true]', 'flowering_azalea_leaves[persistent=true]')[k % 2])
        elif k == 4: g.crates(x, y + 1, z, 3, spread=1)
        elif k == 5: g.disc(x, y, z, 2.4, 'coarse_dirt'); [g.set(x + b, y + 1, z + c, m) for b, c, m in ((0, 0, 'rivet_thistle'), (1, 1, 'ember_fern'), (-1, 0, 'cupmoss'), (0, -1, 'evening_bell'), (1, -1, 'milk_clover'), (-1, 1, 'raincress'))]
        else: g.line((x - 2, y + 1, z), (x + 2, y + 1, z), 'pine_heartwood[axis=x]'); g.line((x - 1, y + 2, z), (x + 1, y + 2, z), 'pine_heartwood[axis=x]')


# front is where somebody looks who arrives: at the house and the crane.
@build('home', (176, 196, 220), front='north', base=(88, 56, 80 + NORTH))
def home(g):
    G = 56; old = Grid((176, 112, 176), (88, 56, 80), 1); house_isle(old); intentions(old, G); old.a[81, G + 2, 143] = 0; g.paste(old, 88, 56, 80 + NORTH); X, Z = mesh(g)
    n = isle(g, 88, G, 56, 26, 34, 30, 'grass_block', 'dirt', ROCK, 6, rough=.2) if False else None
    crane(g, G, 0); the_globe(g); crumbs(g, 88, G, 124, 82, ROCK, 'grass_block', 16, 7)
    g.set(74, G + 1, 113, 'crane_bell[facing=south]'); g.mark('point:crane_foot', 74, G + 1, 115); g.path([(82, G, 104), (72, G, 108), (74, G, 116)], mix(('gravel', 3), ('moss_brick', 1)), 2) if False else None


# --- Nearly's Yard ----------------------------------------------------------------------------------------------------
@build('yard', (84, 66, 84), base=(42, 34, 42))
def yard(g):
    G = 34; H = isle(g, 42, G, 42, 40, 40, 30, mix(('coarse_dirt', 3), ('sawdust', 2), ('gravel', 1)), 'dirt', ROCK, 9, 2, 32, rough=.14)
    g.disc(42, G, 42, 29, 'moss_brick'); g.disc(42, G, 42, 27.5, mix(('pine_board', 7), ('spruce_planks', 2), ('sawdust', 1))); g.ring(42, G, 42, 18, 'riveted_beam'); g.ring(42, G, 42, 8, 'riveted_beam')
    for a in range(16):
        t = a * math.pi / 8 + .2; x, z = round(42 + math.cos(t) * 31), round(42 + math.sin(t) * 31)
        if a not in (3, 11): g.box(x, G + 1, z, x, G + 7, z, 'pine_heartwood'); g.set(x, G + 8, z, 'paper_lamp'); g.line((x, G + 1, z), (round(42 + math.cos(t) * 36), G + 1, round(42 + math.sin(t) * 36)), 'pine_heartwood')
    # half a ship in the dock, which is why the dock is dry
    for k in range(-14, 15, 4): y = lambda i: G + 1 + round((i / 9) ** 2 * 12); [g.box(42 + k, y(i), 8 + abs(i) // 3, 42 + k, max(y(i), y(abs(i) + 1) - 1), 8 + abs(i) // 3, 'pine_heartwood') for i in range(-9, 10)]
    g.box(26, G + 1, 9, 58, G + 1, 9, 'pine_heartwood[axis=x]'); g.box(26, G + 13, 11, 58, G + 13, 11, 'drawn_board'); edges(g, 30, G + 1, 5, 54, G + 16, 10, 'chalk_step')
    # the crane
    g.box(12, G + 1, 40, 14, G + 24, 42, 'riveted_beam'); g.line((13, G + 24, 41), (33, G + 29, 41), 'pine_heartwood', r=.6); g.line((13, G + 32, 41), (33, G + 29, 41), 'chain'); g.box(13, G + 24, 41, 13, G + 32, 41, 'riveted_beam'); g.box(32, G + 18, 41, 32, G + 28, 41, 'chain'); g.box(30, G + 16, 40, 34, G + 17, 42, 'iron_block'); g.set(17, G + 1, 41, 'moss_brick'); g.set(17, G + 2, 41, 'gap_hook[facing=east]'); g.mark('point:crane', 19, G + 1, 41)
    # the catapult
    g.box(56, G + 1, 58, 62, G + 2, 66, 'pine_heartwood[axis=z]'); g.box(58, G + 1, 59, 60, G + 2, 65, 'pine_board'); g.line((59, G + 3, 64), (59, G + 11, 57), 'pine_heartwood', r=.5); g.disc(59, G + 11, 57, 2, 'iron_block'); [g.box(x, G + 3, 62, x, G + 7, 62, 'pine_heartwood') for x in (56, 62)]; g.box(56, G + 7, 62, 62, G + 7, 62, 'pine_heartwood[axis=x]'); g.set(59, G + 1, 56, 'moss_brick'); g.set(59, G + 2, 56, 'gap_cord[facing=north]'); g.mark('point:catapult', 59, G + 1, 54)
    # the pump
    g.cyl(66, G + 1, 24, 3, 6, 'patched_copper', t=1); g.disc(66, G + 6, 24, 2, 'water'); g.line((66, G + 7, 24), (60, G + 9, 30), 'patched_copper', r=.6); g.set(62, G + 1, 28, 'moss_brick'); g.set(62, G + 2, 28, 'gap_valve[facing=west]'); g.mark('point:pump_yard', 60, G + 1, 30)
    # a rack of left hands
    g.box(20, G + 1, 60, 28, G + 1, 60, 'pine_board'); g.box(20, G + 2, 61, 28, G + 5, 61, 'pine_board'); [g.set(x, G + 2, 60, m) for x, m in ((20, 'white_wool'), (22, 'patched_copper'), (24, 'chalk_rock'), (26, 'pine_heartwood'), (28, 'riveted_beam'))]; g.mark('sign:LEFT HANDS. NONE FIT', 24, G + 1, 58)
    for k, x, z in (('item:crane_hook', 26, 26), ('item:catapult_cord', 32, 62), ('item:brass_valve', 60, 44), ('item:crane_hook', 58, 20), ('item:catapult_cord', 20, 50)): g.mark(k, x, G + 1, z)
    [g.mark('item:makers_tag', x, G + 1, z) for x, z in ((8, 30), (42, 60))]; g.mark('boss:nearly', 42, G + 1, 34); g.mark('rematch:nearly', 42, G + 1, 66); g.mark('chest:yard', 64, G + 1, 34); g.mark('chest:yard', 22, G + 1, 30); g.mark('point:yard_gate', 42, G + 1, 72); g.crates(66, G + 1, 50, 8, spread=2); g.crates(18, G + 1, 66, 6, spread=2)
    g.house(4, G, 26, 11, 34, 4, wall='chalk_plaster', frame='pine_heartwood', roof='patched_copper', base='moss_brick', floor='pine_board', door='east')
    for x, z in ((10, 54), (74, 40), (60, 72), (26, 74)):
        if H[x, z] > 0: pine(g, x, H[x, z] + 1, z, 8)
    strew(g, H, 'short_grass', .1, 31)
    # what did not get finished, sorted by how nearly, and a way up to the hook
    g.ladder(13, G + 1, 43, 24, 'south', 'rope_ladder'); g.floor(11, G + 25, 38, 15, 42, 'pine_board'); g.box(13, G + 25, 41, 13, G + 31, 41, 'riveted_beam'); g.set(13, G + 25, 43, 'rope_ladder[facing=south]'); g.mark('chest:parts', 11, G + 26, 39)
    for x, z, h, m in ((70, 58, 5, mix(('patched_copper', 3), ('riveted_beam', 2), ('iron_block', 1))), (14, 20, 4, mix(('pine_heartwood', 3), ('drawn_board', 2))), (52, 74, 3, mix(('white_wool', 2), ('red_wool', 1), ('chalk_plaster', 2)))): g.cone(x, G + 1, z, 4, h, m)
    g.stairs(28, G + 1, 14, 12, 'pine_board', 'north', 2) if False else None; g.floor(36, G + 13, 6, 48, 10, 'drawn_board'); g.ladder(50, G + 1, 7, 13, 'east', 'rope_ladder'); g.box(49, G + 1, 7, 49, G + 13, 7, 'pine_heartwood'); g.box(42, G + 14, 8, 42, G + 25, 8, 'pine_heartwood'); [g.box(43, G + 16 + j, 8, 49 - j // 2, G + 16 + j, 8, 'white_wool' if j < 4 else 'chalk_step_wall') for j in range(8)]; g.mark('chest:drawer', 38, G + 14, 8)
    crumbs(g, 42, G, 42, 39, ROCK, 'sawdust', 9, 5)


# --- the seven isles --------------------------------------------------------------------------------------------------
HOUSE = {'wet': ('chalk_plaster', 'shingle', 'blue'), 'cold': ('moss_brick', 'patched_copper', 'orange'), 'road': ('pine_board', 'yellow_terracotta', 'yellow'), 'night': ('blue_terracotta', 'purple_terracotta', 'purple'), 'bone': ('white_terracotta', 'shingle', 'white'), 'tide': ('light_gray_concrete', 'cyan_terracotta', 'cyan'), 'proof': ('chalk_plaster', 'red_terracotta', 'red')}
WHO = dict(wet='wilf', cold='lodd', road='ottoline', night='barnaby', bone='vetch', tide='ines', proof='tib')


def hut(g, G, kind, alive, cx, cz):
    """The resident's house. Before, it is a drawing one can stand in."""
    x, z = cx + 10, cz - 21; wall, roof, col = HOUSE[kind]
    if alive:
        g.house(x, G, z, x + 11, z + 9, 5, wall=wall, frame='pine_heartwood', roof=roof, base='moss_brick', floor='pine_board', door='south'); g.set(x + 9, G + 1, z + 12, f'tap_{kind}[facing=south]'); g.lamp_post(x + 2, G + 1, z + 12, 3); g.banner(x + 9, G + 6, z + 10, col, 'south', 3, 0, 'white')
    else:
        g.box(x, G, z, x + 11, G, z + 9, 'blueprint_tile'); edges(g, x, G + 1, z, x + 11, G + 6, z + 9, 'drawn_board'); g.line((x, G + 7, z + 4), (x + 11, G + 7, z + 4), 'drawn_board'); [g.line((a, G + 6, b), (a, G + 11, z + 4), 'drawn_board') for a in (x, x + 11) for b in (z, z + 9)]; g.line((x, G + 11, z + 4), (x + 11, G + 11, z + 4), 'drawn_board'); g.box(x + 4, G + 1, z + 9, x + 7, G + 1, z + 9, 'air'); g.box(x + 5, G + 1, z + 4, x + 5, G + 1, z + 4, 'pine_board_slab[type=bottom]'); g.set(x + 9, G + 1, z + 2, 'paper_lamp')
    g.mark(f'point:resident_{WHO[kind]}', x + 5, G + 1, z + 12)


def plinth(g, G, kind, alive, cx, cz):
    g.disc(cx, G, cz, 5, 'moss_brick' if alive else 'chalk_rock'); g.ring(cx, G, cz, 5, 'blueprint_tile'); g.set(cx, G + 1, cz, 'heart_done' if alive else f'heart_{kind}'); g.mark(f'point:heart_{kind}', cx, G + 1, cz + 2); g.mark(f'point:look_{kind}', cx - 3, G + 1, cz + 3)


SK = mix(('drawn_board', 5), ('paper_turf', 2)); PEN = 'chalk_step'


def mesh(g): return np.meshgrid(np.arange(g.size[0]), np.arange(g.size[2]), indexing='ij')
def oval(g, cx, cy, cz, rx, ry, rz, m, test=lambda X, Y, Z: True, hollow=0):
    """An ellipsoid, or the upper or cut part of one."""
    def f(X, Y, Z):
        d = np.sqrt(((X - cx) / rx) ** 2 + ((Y - cy) / ry) ** 2 + ((Z - cz) / rz) ** 2); k = d <= 1
        if hollow: k = k & (np.sqrt(((X - cx) / max(.1, rx - hollow)) ** 2 + ((Y - cy) / max(.1, ry - hollow)) ** 2 + ((Z - cz) / max(.1, rz - hollow)) ** 2) > 1)
        return k & test(X, Y, Z)
    q = lambda v, n: int(max(0, min(n - 1, v))); g.where(q(cx - rx, g.size[0]), q(cy - ry, g.size[1]), q(cz - rz, g.size[2]), q(cx + rx + 1, g.size[0]), q(cy + ry + 1, g.size[1]), q(cz + rz + 1, g.size[2]), f, m)
def loop(g, cx, cy, cz, rx, rz, m):
    """A thin flat oval line."""
    n = int(8 * max(rx, rz)); g.fill([(round(cx + math.cos(i / n * 2 * math.pi) * rx), round(cy), round(cz + math.sin(i / n * 2 * math.pi) * rz)) for i in range(n)], m)


# WET CORNER. A mountain that stopped halfway, then a waterfall and a bean that did not stop at all.
def crag(g, c, G):
    X, Z = mesh(g); d = np.hypot(X - (c - 14), (Z - (c - 15)) * 1.05) / 21; return G + np.rint(np.clip(47 * np.clip(1 - d, 0, 1) ** 1.25 * (1 + .22 * g.noise(X, Z, 7, 3)) + 3 * g.noise(X, Z, 4, 8) * (d < 1), 0, 60)).astype(int)
def sketch_wet(g, G, H, c):
    T = crag(g, c, G); s = (0, G + 1, 0, g.size[0] - 1, G + 62, g.size[2] - 1); on = lambda X, Y, Z: Y <= T[X, Z]
    g.where(*s, lambda X, Y, Z: on(X, Y, Z) & (X < c - 16), mix(('paper_turf', 6), ('chalk_rock', 3), ('drawn_board', 1)))
    g.where(*s, lambda X, Y, Z: on(X, Y, Z) & (X >= c - 16) & (Y % 5 == 0) & (Y >= T[X, Z] - 4), 'drawn_board'); g.where(*s, lambda X, Y, Z: on(X, Y, Z) & (X >= c - 16) & (Y == T[X, Z]) & (np.abs(X + c - 2 * Z) % 9 == 0), PEN)
    for i in range(3): g.line((c - 11 + i, G + 32, c - 9), (c - 10 + i, G + 1, c + 4), 'blueprint_tile')
    g.line((c - 14, G + 47, c - 15), (c - 2, G + 74, c - 22), mix(('yellow_concrete', 4), ('yellow_terracotta', 1)), r=1.7); g.cone(c - 14, G + 44, c - 15, 1.8, 3, 'pine_board'); g.set(c - 14, G + 45, c - 15, 'black_concrete'); g.sphere(c - 2, G + 75, c - 22, 2, 'pink_wool')
def alive_wet(g, G, H, c):
    T = crag(g, c, G); s = (0, G + 1, 0, g.size[0] - 1, G + 62, g.size[2] - 1)
    g.where(*s, lambda X, Y, Z: Y <= T[X, Z], mix(('stone', 4), ('mossy_cobblestone', 2), ('andesite', 2), ('moss_block', 1))); g.where(*s, lambda X, Y, Z: (Y == T[X, Z]) & (T[X, Z] < G + 36), mix(('moss_block', 4), ('grass_block', 4), ('mossy_cobblestone', 1))); g.where(*s, lambda X, Y, Z: (Y == T[X, Z]) & (T[X, Z] >= G + 40), 'snow_block')
    # the fall, the pool, the stream over the edge
    for i in range(4): g.line((c - 12 + i, G + 34, c - 10), (c - 11 + i, G + 1, c + 4), 'water', r=.6)
    g.disc(c - 10, G - 1, c + 8, 7, 'clay'); g.disc(c - 10, G, c + 8, 6.4, 'water'); g.path([(c - 10, G, c + 10), (c - 16, G, c + 20), (c - 14, G, c + 33)], 'water', 4); g.where(c - 24, G - 22, c + 26, c - 6, G, g.size[2] - 1, lambda X, Y, Z: (Z == c + 36) & (abs(X - c + 14) < 3), 'water')
    [g.set(c - 10 + i, G + 1, c + 8 + j, 'lily_pad') for i, j in ((0, 0), (3, 1), (-3, 2), (1, -3), (-1, 4))]; g.bridge((c - 22, G + 1, c + 22), (c - 7, G + 1, c + 20), 'pine_board', 3, 'oak', -1)
    for x, z, k, h in ((-27, 6, 'willow', 8), (10, 22, 'willow', 9), (24, 6, 'oak', 7), (-25, -22, 'spruce', 9)): g.tree(c + x, G + 1, c + z, k, h)
    # the bean
    x, z, top = c + 15, c + 9, G + 68; stem = mix(('moss_block', 3), ('green_concrete', 3), ('lime_terracotta', 2))
    for k in range(0, 135): a = k * .13; y = G + 1 + k / 2; r = 3.4 - k / 135 * 1.2; [g.sphere(round(x + math.cos(a + q) * r), round(y), round(z + math.sin(a + q) * r), 1.5, stem) for q in (0, 2.1, 4.2)]
    g.box(x, G + 1, z, x, top, z, 'stripped_oak_log'); g.box(x, G + 1, z + 1, x, top + 1, z + 2, 'air'); g.ladder(x, G + 1, z + 1, top - G, 'south', 'rope_ladder'); g.box(x - 1, G + 1, z + 3, x + 1, G + 3, z + 6, 'air')
    for i, y in enumerate(range(G + 9, top - 5, 8)):
        a = i * 1.9 + 1.2; [g.disc(round(x + math.cos(a) * (3 + k)), y + round(math.sin(k / 9 * math.pi) * 1.6), round(z + math.sin(a) * (3 + k)), 2.6 * math.sin((k + 1.5) / 11 * math.pi), mix(('azalea_leaves[persistent=true]', 3), ('oak_leaves[persistent=true]', 3), ('moss_block', 2))) for k in range(0, 10)]
        g.floor(x - 1, y, z + 1, x + 1, z + 2, 'moss_block'); g.set(x, y, z + 1, 'rope_ladder[facing=south]'); g.box(x - 1, y + 1, z + 2, x + 1, y + 2, z + 2, 'air'); b = a + 2.6; X, Z = round(x + math.cos(b) * 5), round(z + math.sin(b) * 5); g.line((X, y + 5, Z), (X, y, Z), mix(('red_terracotta', 2), ('red_concrete', 1)), r=.9)
    # and the house on the cloud
    g.where(0, top - 2, 0, g.size[0] - 1, top + 3, g.size[2] - 1, lambda X, Y, Z: (np.hypot(X - x, Z - z + 3) + 2.5 * g.noise(X, Z, 5, 2) < 13 - 1.6 * abs(Y - top)) & (Y <= top), mix(('white_wool', 5), ('snow_block', 2))); g.box(x, top - 2, z + 1, x, top, z + 1, 'rope_ladder[facing=south]'); g.box(x - 1, top - 3, z + 2, x + 1, top - 3, z + 2, 'moss_block'); g.box(x, top - 2, z + 2, x, top, z + 2, 'air')
    g.house(x - 5, top, z - 11, x + 4, z - 3, 4, wall='chalk_plaster', frame='pine_heartwood', roof='light_blue_terracotta', base='white_wool', floor='pine_board', door='south'); g.box(x - 4, top + 1, z - 2, x + 3, top + 3, z, 'air'); g.mark('chest:cloud', x - 3, top + 1, z - 6); g.mark('point:cloud', x, top + 1, z + 4); g.box(x + 7, top + 1, z - 2, x + 7, top + 4, z - 2, 'pine_heartwood'); g.box(x + 7, top + 5, z - 2, x + 9, top + 5, z - 2, 'pine_heartwood[axis=x]'); g.set(x + 9, top + 1, z - 2, 'pine_board'); g.set(x + 9, top + 2, z - 2, 'rain_bell'); g.mark('item:makers_tag', x - 7, top + 1, z)
    strew(g, H, mix(('raincress', 4), ('cupmoss', 3), ('short_grass', 4), ('blue_orchid', 1), ('fern', 2)), .34, 6); [g.set(c + i, G + 1, c + 24, 'ladder_beans') for i in range(4, 14, 2)]; g.mark('mob:inkling:3', c - 3, G + 1, c + 24)


# TOO COLD. A stove for somebody very large.
def stove(g, G, c, on):
    x0, x1, z0, z1, T = c - 32, c - 7, c - 31, c - 13, G + 22; body, trim, dark = ('riveted_beam', 'patched_copper', 'blackstone') if on else ('drawn_board', PEN, 'blueprint_tile')
    if on:
        g.box(x0, G + 3, z0, x1, T, z1, mix(('gray_concrete', 5), ('deepslate_tiles', 2), ('polished_deepslate', 1))); g.box(x0 + 4, G + 4, z0 + 3, x1 - 4, G + 15, z1, 'air'); g.box(x0 + 4, G + 3, z0 + 3, x1 - 4, G + 3, z1 - 1, mix(('magma_block', 3), ('blackstone', 4), ('orange_terracotta', 1))); g.box(x0 + 4, G + 3, z1 - 4, x1 - 4, G + 3, z1, 'polished_blackstone')
        for x in range(x0 + 6, x1 - 5, 4): g.box(x, G + 4, z0 + 3, x + 1, G + 5, z0 + 6, mix(('magma_block', 2), ('shroomlight', 2), ('coal_block', 1))); g.set(x, G + 6, z0 + 4, 'campfire[lit=true]')
        for x in range(x0 + 5, x1 - 4, 3): g.box(x, G + 11, z0 + 3, x, G + 11, z1 - 2, 'iron_bars')
    else:
        edges(g, x0, G + 3, z0, x1, T, z1); g.where(x0, G + 3, z0, x1, T, z1, lambda X, Y, Z: ((X == x0) | (Z == z0)) & ((X * 3 + Y * 5 + Z * 7) % 11 < 8), SK); g.where(x0, T, z0, x1, T, z1, lambda X, Y, Z: (X + Z) % 7 < 3, SK); edges(g, x0 + 4, G + 4, z1, x1 - 4, G + 15, z1, PEN); g.floor(x0 + 1, G + 3, z0 + 1, x1 - 1, z1 - 1, 'blueprint_tile')
    for x in (x0 + 1, x1 - 3):
        for z in (z0 + 1, z1 - 3): g.box(x, G - 1, z, x + 2, G + 2, z + 2, body)
    edges(g, x0, G + 3, z0, x1, T, z1, trim); g.box(x0 - 1, T + 1, z0 - 1, x1 + 1, T + 1, z1 + 1, body if on else None); edges(g, x0 - 1, T + 1, z0 - 1, x1 + 1, T + 1, z1 + 1, trim)
    if on:
        g.box(x1 - 3, G + 4, z1, x1 - 3, G + 15, z1 + 11, body); edges(g, x1 - 3, G + 4, z1, x1 - 3, G + 15, z1 + 11, trim); g.box(x1 - 4, G + 9, z1 + 9, x1 - 4, G + 10, z1 + 9, 'gold_block'); g.stairs(c - 20, G + 1, z1 + 2, 3, 'polished_blackstone', 'north', 7); [g.set(x, G + 19, z1 + 1, 'gold_block') for x in (x0 + 4, x0 + 9, x0 + 14, x0 + 19)]
        for x in range(x0 + 2, x1 - 1, 5): g.box(x, G + 17, z1 + 1, x + 1, G + 18, z1 + 1, trim)
        [g.disc(x, T + 1, z, 5, mix(('magma_block', 2), ('blackstone', 1))) or g.ring(x, T + 1, z, 5, 'iron_block') for x, z in ((x0 + 7, z0 + 9),)]
    # the pipe
    px, pz, m = x1 - 5, z0 + 5, body
    if on: g.tube(px, T + 2, pz, 3.4, 28, 'riveted_beam', inside='air'); [g.ring(px, y, pz, 4, trim) for y in range(T + 5, T + 30, 7)]; g.disc(px, T + 24, pz, 2.4, 'hay_block'); g.disc(px, T + 25, pz, 1.4, 'campfire[lit=true,signal_fire=true]'); g.cone(px, T + 32, pz, 6, 4, trim, r2=0); [g.box(px + a, T + 30, pz + b, px + a, T + 32, pz + b, 'iron_bars') for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3))]
    else: [g.ring(px, y, pz, 3.4, PEN) for y in range(T + 2, T + 32, 4)]; [g.box(px + a, T + 2, pz + b, px + a, T + 24 - 6 * (a > 0), pz + b, 'chalk_step_wall') for a, b in ((3, 0), (-3, 0), (0, 3), (0, -3))]
    # the kettle
    kx, kz = x0 + 7, z0 + 9
    if on:
        oval(g, kx, T + 8, kz, 7, 6.5, 7, mix(('patched_copper', 4), ('cut_copper', 1)), hollow=1.4); g.where(kx - 7, T + 2, kz - 7, kx + 7, T + 9, kz + 7, lambda X, Y, Z: (((X - kx) / 5.6) ** 2 + ((Y - T - 8) / 5.1) ** 2 + ((Z - kz) / 5.6) ** 2) <= 1, 'water'); g.disc(kx, T + 14, kz, 4, 'air'); g.disc(kx, T + 13, kz, 4, 'air'); g.ring(kx, T + 13, kz, 4.5, 'gold_block'); g.disc(kx + 6, T + 13, kz + 4, 4, 'patched_copper'); g.set(kx + 6, T + 14, kz + 4, 'gold_block')
        g.line((kx, T + 7, kz + 6), (kx, T + 13, kz + 12), 'patched_copper', r=1.3); g.set(kx, T + 14, kz + 12, 'campfire[lit=true]'); [g.line((kx - 6, T + 10, kz + s), (kx - 2, T + 20, kz + s), trim) or g.line((kx - 2, T + 20, kz + s), (kx + 5, T + 14, kz + s), trim) for s in (0,)]
        g.ladder(x0 - 2, G + 1, z1 - 4, T + 1 - G, 'west', 'rope_ladder'); g.box(x0 - 1, G + 1, z1 - 4, x0 - 1, T, z1 - 4, 'riveted_beam'); g.box(x0 - 1, T + 2, z1 - 4, x0, T + 3, z1 - 4, 'air'); g.ladder(kx + 7, T + 2, kz - 1, 12, 'east', 'rope_ladder'); g.box(kx + 6, T + 2, kz - 1, kx + 6, T + 13, kz - 1, 'patched_copper'); g.mark('point:kettle', kx + 9, T + 2, kz); g.mark('chest:stove', x0 + 2, T + 2, z1 - 1)
    else: [loop(g, kx, T + y, kz, r, r, PEN) for y, r in ((2, 4), (5, 6.4), (8, 7), (11, 6.2), (14, 3.6))]; g.line((kx, T + 7, kz + 6), (kx, T + 13, kz + 12), PEN)
def sketch_cold(g, G, H, c):
    stove(g, G, c, False); g.disc(c - 4, G, c + 20, 14, 'chalk_rock'); g.ring(c - 4, G, c + 20, 14, 'blueprint_tile')
    g.line((c + 28, G + 1, c + 12), (c + 12, G + 2, c + 32), mix(('chalk_rock', 3), ('calcite', 1)), r=1.4)
    for x, z in ((26, -2), (30, 6)): g.cyl(c + x, G + 1, c + z, 2.6, 3, SK, t=1)
def alive_cold(g, G, H, c):
    stove(g, G, c, True); g.set(c - 20, G + 4, c - 17, 'great_oven[facing=south]'); g.mark('point:oven', c - 20, G + 4, c - 15)
    for x, z, r, y in ((-30, 2, 6, 3), (-24, 13, 6, 2), (-33, 14, 4, 1)): X, Z = c + x, c + z; g.cyl(X, G - 1, Z, r + 1.4, y + 2, mix(('calcite', 4), ('dripstone_block', 1), ('white_terracotta', 1))); g.cyl(X, G + y, Z, r - .2, 1, 'water'); g.disc(X, G + y - 1, Z, r - .6, mix(('magma_block', 1), ('calcite', 1))); g.set(X + r + 1, G + y + 1, Z, 'campfire[lit=true]')
    g.disc(c - 4, G, c + 20, 14, mix(('basalt', 2), ('blackstone', 2), ('gravel', 1))); g.ring(c - 4, G, c + 20, 14, 'cut_copper'); g.mark('point:nest', c - 4, G + 1, c + 20); g.mark('sign:KEPT FREE. FOR SOMETHING LARGE', c + 11, G + 1, c + 12)
    for a in range(12): t = a * math.pi / 6; g.line((c - 4 + math.cos(t) * 14, G + 1, c + 20 + math.sin(t) * 14), (c - 4 + math.cos(t + .3) * 16, G + 3 + a % 3, c + 20 + math.sin(t + .3) * 16), 'stripped_dark_oak_log')
    [g.tree(c + x, G + 1, c + z, 'dead', 9, log='stripped_dark_oak_log') for x, z in ((30, 2), (2, -36), (32, 20))]; [g.rocks(c + x, G + 1, c + z, 3, 'basalt') for x, z in ((24, 14), (-12, 36), (20, 30))]; strew(g, H, mix(('ember_fern', 6), ('dead_bush', 1), ('short_grass', 1)), .22, 6)


# NOBODY STAYS. A city folded out of one sheet.
TOWN = [(-33, -6, 8, 8, 9), (-24, -8, 7, 7, 15), (-14, -10, 6, 7, 11), (-29, -20, 8, 7, 13), (-18, -22, 7, 8, 21), (-6, -24, 7, 7, 14), (-8, -35, 8, 7, 10), (20, 4, 8, 7, 12), (27, 13, 7, 8, 9), (18, 15, 6, 6, 16), (22, 24, 7, 6, 10)]
def folded(g, G, x, z, w, d, h, col=None):
    """One house of the city. Without a colour it is still paper."""
    wall = 'paper' if col is None else mix((col, 6), ('chalk_plaster', 1)); x1, z1 = x + w - 1, z + d - 1; line = PEN if col is None else 'pine_heartwood'; roof = 'drawn_board' if col is None else ('shingle', 'red_terracotta', 'yellow_terracotta', 'patched_copper')[(x + z) % 4]
    g.hollow(x, G + 1, z, x1, G + h, z1, wall, floor='blueprint_tile' if col is None else 'pine_board', roof=None); edges(g, x, G + 1, z, x1, G + h, z1, line); g.gable(x, G + h + 1, z, x1, z1, roof, 'z' if d > w else 'x', 1, 1, wall=wall)
    for y in range(G + 3, G + h - 1, 4):
        for X in range(x + 2, x1 - 1, 3): [g.box(X, y, Z, X, y + 1, Z, 'grid_glass' if col is None else 'yellow_stained_glass') for Z in (z, z1)]
        for Z in range(z + 2, z1 - 1, 3): [g.box(X, y, Z, X, y + 1, Z, 'grid_glass' if col is None else 'yellow_stained_glass') for X in (x, x1)]
    m = x + w // 2; g.box(m, G + 1, z1, m, G + 2, z1, 'air')
    if col: g.box(m - 1, G + 4, z1 + 1, m + 1, G + 4, z1 + 1, f'{("red", "white", "yellow", "light_blue")[(x + h) % 4]}_wool'); g.set(m, G + 1, z + 1, 'barrel[facing=up]'); g.set(m, G + h - 1, z1 - 1, 'lantern[hanging=true]') if h < 12 else None; g.set(x + 1, G + 1, z + 1, 'crafting_table'); g.set(x1 - 1, G + 1, z + 1, 'bookshelf')
def rolling_inn(g, G, c, on):
    """A wagon with an inn on it, four floors and a windmill. It means to leave tomorrow."""
    x0, z0 = c - 33, c + 6; plank, dark, wool = ('spruce_planks', 'dark_oak_planks', 'yellow_wool') if on else (SK, PEN, 'paper')
    for x in (x0 + 5, x0 + 21):
        for z in (z0 - 1, z0 + 13):
            g.ring(x, G + 6, z, 5.6, dark, t=1, axis='z'); [g.line((x, G + 6, z), (round(x + math.cos(a * math.pi / 4) * 5), round(G + 6 + math.sin(a * math.pi / 4) * 5), z), dark) for a in range(8)]; g.disc(x, G, z, 1, 'gravel' if on else None)
    g.box(x0, G + 7, z0, x0 + 26, G + 8, z0 + 12, plank); edges(g, x0, G + 7, z0, x0 + 26, G + 8, z0 + 12, dark)
    for k, (a, b, h) in enumerate(((3, 24, 6), (5, 22, 5), (8, 19, 5))):
        y = G + 9 + (0, 6, 11)[k]; q = k
        if on: g.hollow(x0 + a, y, z0 + 1 + q, x0 + b, y + h - 1, z0 + 11 - q, ('chalk_plaster', 'pine_board', 'chalk_plaster')[k], floor=plank, roof=plank)
        edges(g, x0 + a, y, z0 + 1 + q, x0 + b, y + h - 1, z0 + 11 - q, dark)
        for x in range(x0 + a + 3, x0 + b - 2, 4): [g.box(x, y + 2, z, x + 1, y + 3, z, 'yellow_stained_glass' if on else 'grid_glass') for z in (z0 + 1 + q, z0 + 11 - q)]
        if on: g.box(x0 + a + 1, y + h - 1, z0 + 3 + q, x0 + a + 1, y + h, z0 + 3 + q, 'air'); g.ladder(x0 + a + (3 if k == 0 else 1) - (2 if k == 0 else 0) + 0, y + 1, z0 + 3 + q, h, 'east', 'ladder'); g.soft(x0 + a, y + h, z0 + 3 + q, 'spruce_planks'); g.hanging_lamp(x0 + 14, y + h - 2, z0 + 6, 1)
    g.gable(x0 + 8, G + 25, z0 + 3, x0 + 19, z0 + 9, 'red_terracotta' if on else 'drawn_board', 'x', 1, 1, wall='chalk_plaster' if on else 'paper')
    hx, hy, hz = x0 + 13, G + 25, z0 + 13; g.box(hx, hy, z0 + 9, hx, hy, hz, dark)
    for i in range(4): a = i * math.pi / 2 + .35; e = (hx + math.cos(a) * 13, hy + math.sin(a) * 13); g.line((hx, hy, hz), (*e, hz), dark, r=.5); b = a + math.pi / 2; [g.line((hx + math.cos(a) * t + math.cos(b) * .9, hy + math.sin(a) * t + math.sin(b) * .9, hz), (hx + math.cos(a) * t + math.cos(b) * 3.6, hy + math.sin(a) * t + math.sin(b) * 3.6, hz), wool if on else 'chalk_step_wall') for t in np.arange(4, 13, 1 if on else 3)]
    if on: g.stairs(x0 + 26 + 8, G + 1, z0 + 6, 8, 'spruce_planks', 'west', 3); g.box(x0 + 24, G + 10, z0 + 5, x0 + 24, G + 12, z0 + 7, 'air'); g.shelf(x0 + 8, G + 10, z0 + 2, 6, 3, 'south', 'barrel[facing=south]', 'spruce_planks'); [g.table(x, G + 10, z0 + 8) for x in (x0 + 9, x0 + 16)]; g.bed(x0 + 10, G + 16, z0 + 4, 'east', 'yellow', 'spruce'); g.bed(x0 + 10, G + 16, z0 + 8, 'east', 'white', 'spruce'); [g.box(x0 + a, G + y, z0 + 6, x0 + a, G + y + 1, z0 + 6, 'air') for a, y in ((5, 16), (8, 21))]; g.mark('chest:inn', x0 + 17, G + 21, z0 + 6); g.mark('point:inn', x0 + 20, G + 10, z0 + 5)
def sketch_road(g, G, H, c): [folded(g, G, c + x, c + z, w, d, h) for x, z, w, d, h in TOWN]; rolling_inn(g, G, c, False); g.path([(c, G, c + 38), (c, G, c + 8), (c - 4, G, c - 8), (c - 11, G, c - 20)], 'blueprint_tile', 4); g.path([(c, G, c + 14), (c + 26, G, c + 11)], 'blueprint_tile', 3)
def alive_road(g, G, H, c):
    road = mix(('dirt_path', 5), ('gravel', 2), ('cobblestone', 1)); g.path([(c, G, c + 38), (c, G, c + 8), (c - 4, G, c - 8), (c - 11, G, c - 20)], road, 4); g.path([(c, G, c + 14), (c + 26, G, c + 11)], road, 3)
    for i, (x, z, w, d, h) in enumerate(TOWN): folded(g, G, c + x, c + z, w, d, h, ('white_terracotta', 'orange_terracotta', 'chalk_plaster', 'light_gray_terracotta', 'yellow_terracotta', 'pink_terracotta')[i % 6])
    rolling_inn(g, G, c, True); g.market_stall(c + 8, G + 1, c + 26, 'west', ('yellow', 'white')); g.market_stall(c + 9, G + 1, c + 18, 'west', ('red', 'white')); g.set(c + 5, G + 1, c + 11, 'price_board[facing=south]'); g.mark('point:road_market', c + 5, G + 1, c + 13)
    for p, q in (((c - 9, G + 11, c - 4), (c + 20, G + 11, c + 8)), ((c - 7, G + 12, c + 12), (c + 18, G + 13, c + 18))):
        garland(g, p, q, 10, 3, 2)
    strew(g, H, mix(('milk_clover', 5), ('short_grass', 6), ('oxeye_daisy', 1), ('dandelion', 1)), .4, 6); g.mark('mob:sawhorse:3', c + 10, G + 1, c + 30)


# NEVER GETS DARK. A bed with nobody in it, and then somebody.
def giant_bed(g, G, c, on):
    x0, x1, z0, z1, T = c - 33, c + 7, c - 32, c - 10, G + 8; wood, line = ('dark_oak_planks', 'dark_oak_wood') if on else (SK, PEN)
    for x, h in ((x0, 26), (x1, 14)):
        if on: g.box(x, G + 1, z0, x, G + h - 4, z1, wood); g.where(x, G + h - 4, z0, x, G + h + 5, z1, lambda X, Y, Z: ((Z - (z0 + z1) / 2) / 11.5) ** 2 + ((Y - G - h + 4) / 8) ** 2 <= 1, wood); g.where(x, G + 6, z0 + 3, x, G + h, z1 - 3, lambda X, Y, Z: (Z - z0) % 4 == 1, line)
        else: g.where(x, G + 1, z0, x, G + h, z1, lambda X, Y, Z: (Z == z0) | (Z == z1) | (Y == G + h) | ((Z - z0) % 5 == 0), wood)
    posts = [(x, z) for x in (x0, x1) for z in (z0, z1)]
    for x, z in posts: g.box(x - 1, G - 6, z - 1, x + 1, G + 36, z + 1, line if on else None); [g.box(x + a, G - 6, z + b, x + a, G + 36, z + b, 'chalk_step_wall') for a in (-1, 1) for b in (-1, 1)] if not on else g.sphere(x, G + 37, z, 2.4, 'gold_block')
    g.box(x0 + 1, G + 3, z0, x1 - 1, G + 4, z1, wood); g.box(x0 + 1, G + 5, z0 + 1, x1 - 1, T, z1 - 1, 'white_wool' if on else 'paper'); [g.box(x, G + 1, z, x, G + 2, z, line) for x in range(x0 + 4, x1, 9) for z in (z0 + 1, z1 - 1)]
    oval(g, x0 + 7, T + 2, (z0 + z1) / 2, 5.5, 3.6, 9, 'white_wool' if on else 'drawn_board', lambda X, Y, Z: Y > T)
    m = (z0 + z1) / 2
    if not on:
        g.where(x0 + 14, T + 1, z0, x1 - 1, T + 1, z1, lambda X, Y, Z: ((X - x0) % 6 == 0) | ((Z - z0) % 6 == 0), 'blueprint_tile'); [g.line((x0, G + 37, z), (x1, G + 37, z), PEN) for z in (z0, z1)]; [g.line((x, G + 37, z0), (x, G + 37, z1), PEN) for x in (x0, x1)]; return
    # the sleeper
    skin = mix(('white_terracotta', 5), ('pink_terracotta', 1)); quilt = lambda X, Y, Z: ((X // 5 + Z // 5) % 3)
    hx, hy = x0 + 8, T + 7; oval(g, hx, hy, m, 5.4, 5, 5.4, skin); [g.box(hx + 3, hy + 3, round(m + s * 2.4) - 1, hx + 4, hy + 3, round(m + s * 2.4) + 1, 'brown_wool') for s in (-1, 1)]; g.sphere(hx + 5, hy + 4, m, 1.4, 'pink_terracotta'); [g.sphere(hx + 2, hy + 1, m + s * 5.4, 1.5, 'pink_terracotta') for s in (-1, 1)]; g.box(hx + 6, hy + 1, round(m) - 1, hx + 6, hy + 1, round(m) + 1, 'red_terracotta')
    for k in range(12): r = 6 - k * .42; g.disc(hx - 3 - k * .5, hy + 1 + k * .9, m + k * .5, r, 'purple_wool' if k % 4 < 2 else 'blue_wool')
    g.sphere(hx - 9, hy + 12, m + 7, 2, 'white_wool')
    for i, col in enumerate(('light_blue_wool', 'yellow_wool', 'pink_wool')): oval(g, x0 + 26, T, m, 13.5, 8.5, 10, col, lambda X, Y, Z, i=i: (Y > T) & (quilt(X, Y, Z) == i))
    for i, col in enumerate(('light_blue_wool', 'yellow_wool', 'pink_wool')): g.where(x0 + 13, G + 4, z0 - 1, x1 - 1, T + 1, z1 + 1, lambda X, Y, Z, i=i: ((Y == T + 1) | (Z == z0 - 1) | (Z == z1 + 1)) & (quilt(X, Y, Z) == i), col)
    g.box(x0 + 13, T + 1, z0 - 1, x0 + 15, T + 1, z1 + 1, 'white_wool'); g.line((x0 + 17, T + 5, z1 - 3), (x0 + 20, T + 2, z1 + 1), skin, r=1.6); g.line((x0 + 20, T + 2, z1 + 1), (x0 + 21, G + 4, z1 + 3), skin, r=1.4); [g.sphere(x1 - 4, T + 4, m + s * 4, 2.6, skin) for s in (-1, 1)]
    g.stairs(x0 + 27, G + 1, z1 + 9, 8, 'pine_board', 'north', 3); g.box(x0 + 26, T + 2, z1 - 1, x0 + 28, T + 4, z1 + 1, 'air'); g.set(x0 + 14, T + 2, z1 - 2, 'dream_pillow[facing=south]'); g.mark('point:pillow', x0 + 16, T + 2, z1 - 1); g.mark('chest:dream', x0 + 3, T + 1, z1 - 2)
def sketch_night(g, G, H, c): giant_bed(g, G, c, False); g.disc(c + 14, G + 1, c + 14, 6, SK); loop(g, c + 14, G + 2, c + 14, 5, 5, PEN); [g.line((c + 14, G + 2, c + 14), (c + 14 + a, G + 26, c + 14 + b), 'chalk_step_wall') for a, b in ((0, 0),)]; g.sphere(c + 14, G + 27, c + 14, 4, SK, t=1)
def alive_night(g, G, H, c):
    giant_bed(g, G, c, True); x, z = c - 12, c - 14; X, Z = mesh(g); d = np.hypot(X - x, (Z - z) * .92) / 37; q = np.clip(1 - d * d, 0, 1); n = g.noise(X, Z, 5, 7)
    leaf = mix(('dark_oak_leaves[persistent=true]', 5), ('azalea_leaves[persistent=true]', 3), ('flowering_azalea_leaves[persistent=true]', 2)); g.where(0, G + 30, 0, g.size[0] - 1, G + 54, g.size[2] - 1, lambda a, Y, b: (d[a, b] < .8 + .22 * n[a, b]) & (np.hypot((a - x) / 23, (b - z + 7) / 17) > 1 + .3 * n[a, b]) & (Y >= G + 38 - 4 * (d[a, b] > .7) - 3 * (d[a, b] > .86) + n[a, b] * 1.4) & (Y <= G + 39 + 6 * q[a, b] + n[a, b] * 2), leaf)
    for a in range(30): t = a * 2.4; r = 6 + a * .95; px, pz = round(x + 4 + math.cos(t) * r), round(z + 6 + math.sin(t) * r); lo = G + 24 - a % 9; (g.box(px, lo, pz, px, G + 38, pz, 'chain'), g.set(px, lo - 1, pz, ('lantern[hanging=true]', 'soul_lantern[hanging=true]', 'pearlescent_froglight')[a % 3])) if 0 <= px < g.size[0] and 0 <= pz < g.size[2] and g.free(px, lo, pz) else None
    g.disc(c + 14, G - 1, c + 14, 6, mix(('sea_lantern', 1), ('blue_concrete', 7))); g.disc(c + 14, G, c + 14, 6, 'water'); g.tube(c + 14, G + 1, c + 14, 1.4, 1, 'moss_brick'); g.box(c + 14, G, c + 14, c + 14, G + 20, c + 14, 'dark_oak_wood'); g.sphere(c + 14, G + 23, c + 14, 4, mix(('pearlescent_froglight', 3), ('sea_lantern', 1))); [g.tree(c + a, G + 1, c + b, 'dark_oak', 8) for a, b in ((30, 6), (-30, 14))]
    strew(g, H, mix(('evening_bell', 4), ('short_grass', 3), ('allium', 1), ('fern', 2)), .3, 6); g.mark('mob:lampfly:5', c + 4, G + 1, c + 22); g.set(c + 24, G + 1, c + 12, 'pine_board_stairs[facing=east]')


# SOIL HAS NOTHING TO SAY. Somebody very big lay down here once.
def giant_bones(g, G, c, on):
    B_ = mix(('bone_block', 6), ('calcite', 1), ('smooth_sandstone', 1)) if on else PEN; x = c - 17; w = .9 if on else 0
    for i, z in enumerate(range(c - 12, c + 27, 6)):
        r = 14 - abs(i - 2) * 1.3; h = 1.45
        for s in (-1, 1): p = [(x + s * math.sin(t / 12 * 2.75) * r, G + 21 - (1 - math.cos(t / 12 * 2.75)) * r * h * .52, z - t * .25) for t in range(13)]; [g.line(p[k], p[k + 1], B_, r=w) for k in range(12)] if on or s < 0 or i < 3 else [g.line(p[k], p[k + 1], B_) for k in range(0, 12, 2)]
        g.sphere(x, G + 22, z, 1.9, B_) if on else g.set(x, G + 22, z, B_)
    g.line((x, G + 22, c - 16), (x, G + 21, c + 28), B_, r=1 if on else 0)
    # the head
    hx, hy, hz = x + 1, G + 11, c - 26; t = 0 if on else 1
    if on:
        oval(g, hx, hy + 1, hz, 9, 9.5, 9, B_); oval(g, hx, hy + 1, hz, 7, 7.5, 7, 'air'); [oval(g, hx + s * 4, hy + 2, hz + 8, 2.4, 2.8, 4, 'air') for s in (-1, 1)]; g.box(hx - 1, hy - 3, hz + 6, hx + 1, hy - 2, hz + 10, 'air'); g.box(hx - 6, G + 1, hz + 1, hx + 6, G + 4, hz + 9, B_); g.box(hx - 4, G + 1, hz, hx + 4, G + 5, hz + 7, 'air'); [g.box(hx + i, G + 4, hz + 9, hx + i, G + 5, hz + 9, 'calcite') for i in range(-5, 6, 2)]; g.box(hx - 1, G + 1, hz + 7, hx + 1, G + 3, hz + 9, 'air')
        g.floor(hx - 5, G + 1, hz - 5, hx + 5, hz + 5, 'moss_block'); g.tree(hx, hy + 9, hz, 'cherry', 9); g.mark('chest:skull', hx - 3, G + 2, hz - 3); g.set(hx, G + 5, hz, 'shroomlight')
    else: [loop(g, hx, hy + y, hz, r, r, PEN) for y, r in ((-6, 6), (-2, 8.4), (2, 9), (6, 7.4), (9, 4))]; [loop(g, hx, hy, hz, 9, 9, 'blueprint_tile')]
    # the hand
    hx, hz = c + 24, c + 16; g.box(hx - 5, G + 1, hz - 2, hx + 5, G + 9, hz + 2, B_ if on else None); (edges(g, hx - 5, G + 1, hz - 2, hx + 5, G + 9, hz + 2, PEN) if not on else None)
    for k, (dx, h, b) in enumerate(((-5, 10, -2), (-2, 14, -1), (1, 15, 0), (4, 12, 2))): g.line((hx + dx, G + 9, hz), (hx + dx + b, G + 9 + h * .6, hz - 1), B_, r=w); g.line((hx + dx + b, G + 9 + h * .6, hz - 1), (hx + dx + b * 1.6, G + 9 + h, hz + 3), B_, r=w * .8); on and g.sphere(hx + dx + b, G + 9 + h * .6, hz - 1, 1.6, B_)
    g.line((hx - 5, G + 5, hz + 1), (hx - 10, G + 11, hz + 4), B_, r=w)
def sketch_bone(g, G, H, c): giant_bones(g, G, c, False)
def alive_bone(g, G, H, c):
    giant_bones(g, G, c, True); x = c - 17; g.path([(x, G, c - 14), (x, G, c + 30)], 'moss_brick', 3); g.path([(c - 4, G, c + 4), (x, G, c + 6)], 'moss_brick', 3)
    g.where(x - 15, G + 9, c - 13, x + 15, G + 25, c + 28, lambda X, Y, Z: (abs(np.hypot((X - x), (Y - G - 8) / 1.05) - 13.4) < 1.3) & ((X * 7 + Y * 3 + Z * 5) % 7 < 3) & (Y > G + 11), mix(('oak_leaves[persistent=true]', 6), ('flowering_azalea_leaves[persistent=true]', 2), ('red_wool', 1)))
    # what beats
    hz = c + 8; oval(g, x, G + 12, hz, 3.6, 4.4, 3.4, mix(('red_wool', 3), ('red_concrete', 2), ('shroomlight', 1), ('nether_wart_block', 2))); [g.line((x + a, G + 15, hz + b), (x + a * 3, G + 21, hz + b * 4), 'red_nether_brick_wall' if False else 'crimson_hyphae') for a, b in ((-1, 0), (1, 1), (0, -1))]; g.terrace(x - 2, G + 1, hz - 2, x + 2, hz + 2, 'moss_brick', 1); g.set(x, G + 2, hz, 'old_heart'); g.mark('point:old_heart', x, G + 1, hz + 4)
    for z in range(-8, 26, 4): [g.set(x + i, G + 1, c + z, 'ribapple_vine') for i in (-9, -6, 6, 9)]
    hx, hy = c + 24, c + 16; g.disc(hx, G + 10, hy, 4, 'moss_block'); g.tree(hx + 1, G + 11, hy, 'cherry', 5); g.ladder(hx - 6, G + 1, hy, 10, 'west', 'rope_ladder'); g.box(hx - 5, G + 1, hy, hx - 5, G + 9, hy, 'bone_block'); g.box(hx - 6, G + 11, hy, hx - 4, G + 13, hy, 'air')
    [g.tree(c + a, G + 1, c + b, 'cherry', 7) for a, b in ((30, -4), (10, 28), (30, 28))]; strew(g, H, mix(('short_grass', 5), ('white_tulip', 2), ('lily_of_the_valley', 2), ('cupmoss', 1), ('pink_petals', 2)), .3, 6)


# WON'T STAY DOWN. Half a whale, and it is already trying to leave.
def whale(g, G, c, on):
    x0, L, zc, yc, R = c - 36, 74, c - 17, G + 22, 9.5
    cy = lambda t: yc + 13 * np.clip(t - .45, 0, 1) ** 1.6 * 2.2 - 2 * np.sin(t * math.pi); rad = lambda t: R * np.clip(np.sin(math.pi * np.clip(t, 0.002, 1) ** .52), 0, 1) ** .7 * (1 - .25 * t) + .6
    def d(X, Y, Z): t = (X - x0) / L; r = rad(t); return np.hypot((Y - cy(t)) / (r * .92), (Z - zc) / r), r, t
    a = (x0, G + 6, zc - 14, min(g.size[0] - 1, x0 + L), G + 52, zc + 14); inn = lambda X, Y, Z, k=1.7: d(X, Y, Z)[0] < 1 - k / np.maximum(1.8, d(X, Y, Z)[1])
    if on:
        back = mix(('cyan_concrete', 4), ('dark_prismarine', 3), ('light_blue_terracotta', 1), ('blue_concrete', 1)); g.where(*a, lambda X, Y, Z: d(X, Y, Z)[0] < 1, back); g.where(*a, lambda X, Y, Z: (d(X, Y, Z)[0] < 1) & (Y < cy((X - x0) / L) - d(X, Y, Z)[1] * .3), mix(('white_concrete', 4), ('calcite', 2))); g.where(*a, lambda X, Y, Z: (d(X, Y, Z)[0] < 1) & (Y < cy((X - x0) / L) - d(X, Y, Z)[1] * .3) & (Z % 3 == 0) & (X < x0 + 34), 'light_gray_concrete')
        g.where(*a, lambda X, Y, Z: inn(X, Y, Z) & (X < x0 + 44) & (X > x0 + 2), 'air'); g.where(*a, lambda X, Y, Z: (d(X, Y, Z)[0] < 1) & (X < x0 + 44) & (X > x0 + 2) & (Y == yc - 6) & inn(X, Y, Z, 1), 'pine_board')
    else:
        g.where(*a, lambda X, Y, Z: (d(X, Y, Z)[0] < 1) & ~inn(X, Y, Z, 1.2) & (X < x0 + 30 + 3 * np.sin(Y * .9)), SK); g.where(*a, lambda X, Y, Z: (d(X, Y, Z)[0] < 1) & ~inn(X, Y, Z, 1.1) & (X >= x0 + 30) & ((X - x0) % 6 == 0), PEN); [g.line((X, cy((X - x0) / L) + rad((X - x0) / L) * .9, zc), (X + 1, cy((X + 1 - x0) / L) + rad((X + 1 - x0) / L) * .9, zc), PEN) for X in range(x0 + 30, x0 + L)]
    m = 'cyan_concrete' if on else PEN; tx, ty = x0 + L - 3, round(float(cy(.97)))
    for s in (-1, 1):
        for k in range(0, 15): w = 5.5 * math.sin((k + 2) / 17 * math.pi) if on else 0; g.box(round(tx - w - 2 + k * .35), ty + round(k * .25), zc + s * k, min(g.size[0] - 1, round(tx + k * .35 + (1 if on else -2))), ty + round(k * .25), zc + s * k, m)
        fx = x0 + 22; [g.box(round(fx + k * .8), round(yc - 4 - k * .55), zc + s * (8 + k), round(fx + k * .8 + (6 - k * .4 if on else 0)), round(yc - 4 - k * .55), zc + s * (8 + k), m) for k in range(0, 12)]
        ez = zc + s * 8; g.sphere(x0 + 10, yc + 0, ez, 1.7, 'white_concrete' if on else 'drawn_board'); g.box(x0 + 10, yc, zc + s * 9 + (s > 0) * 0, x0 + 11, yc + 1, zc + s * 9, 'black_concrete')
    if on:
        g.box(x0, yc - 5, zc - 4, x0 + 4, yc - 1, zc + 4, 'air'); [g.box(x0 + 3, yc - 1, zc + i, x0 + 3, yc + 2, zc + i, 'white_wall_banner[facing=west]' if False else 'calcite') for i in range(-4, 5, 2)]; bx = x0 + 16; g.box(bx - 1, yc + 7, zc - 1, bx + 1, yc + 10, zc + 1, 'air'); g.disc(bx, yc + 6, zc, 1.4, 'whale_spout'); g.box(bx - 1, yc - 5, zc - 5, bx + 1, yc - 5, zc - 5, 'pine_board')
        [g.set(x0 + i, yc + 1, zc + j, 'lantern') for i, j in ()]; [g.hanging_lamp(x0 + i, yc + 5, zc, 2) for i in (9, 23, 30, 37)]; g.ladder(bx, yc - 5, zc - 1, 11, 'south', 'rope_ladder'); g.box(bx, yc - 5, zc - 2, bx, yc + 6, zc - 2, 'pine_heartwood'); g.set(bx, yc + 6, zc - 1, 'rope_ladder[facing=south]')
        g.shelf(x0 + 24, yc - 5, zc - 6, 6, 3, 'south', 'barrel[facing=south]'); g.table(x0 + 22, yc - 5, zc + 2); g.bed(x0 + 34, yc - 5, zc + 3, 'east', 'cyan', 'spruce'); g.mark('chest:whale', x0 + 38, yc - 5, zc); g.mark('point:whale', x0 + 12, yc - 5, zc)
        g.box(x0 - 2, G + 1, zc, x0 - 2, yc - 6, zc, 'pine_heartwood') if x0 - 2 >= 0 else None; sx = x0 + 5; g.box(sx, G + 1, zc + 10, sx, yc - 6, zc + 10, 'pine_heartwood'); g.ladder(sx, G + 1, zc + 11, yc - 6 - G, 'south', 'rope_ladder'); g.floor(x0 - 1, yc - 6, zc - 4, sx, zc + 10, 'pine_board'); g.set(sx, yc - 6, zc + 11, 'rope_ladder[facing=south]'); g.railing([(x0 - 1, yc - 5, zc - 4), (x0 - 1, yc - 5, zc + 10)], 'oak_fence'); g.box(x0, yc - 5, zc - 3, x0 + 4, yc - 2, zc + 3, 'air')
    for X, s in ((x0 + 14, 1), (x0 + 14, -1), (x0 + 38, 1), (x0 + 38, -1), (x0 + 56, 1)):
        t = (X - x0) / L; y = float(cy(t)); r = float(rad(t)); ex, ez = min(g.size[0] - 4, X + 3), zc + s * (r + 7); g.line((X, y + r * .4, zc + s * r * .95), (ex, G + 1, ez), 'brown_wool' if on else 'chalk_step_wall', r=0); g.box(ex, G - 1, round(ez), ex, G + 2, round(ez), 'pine_heartwood')
def sketch_tide(g, G, H, c): whale(g, G, c, False); [loop(g, c + x, G, c + z, r, r, 'blueprint_tile') for x, z, r in ((-18, 14, 9), (18, 20, 8), (24, 4, 5))]
def alive_tide(g, G, H, c):
    for x, z, r in ((-20, 10, 8), (-10, 27, 6), (16, 22, 9), (27, 6, 5)): X, Z = c + x, c + z; g.disc(X, G, Z, r + 1.4, mix(('prismarine', 3), ('dark_prismarine', 1), ('sand', 1))); g.disc(X, G - 1, Z, r, mix(('sand', 4), ('sea_lantern', 1), ('tube_coral_block', 1), ('brain_coral_block', 1), ('fire_coral_block', 1))); g.disc(X, G, Z, r, 'water'); g.set(X + 1, G - 0, Z, 'water'); [g.line((X + a, G - 1, Z + b), (X + a, G + 2 + a % 3, Z + b), ('tube_coral_block', 'horn_coral_block', 'bubble_coral_block')[a % 3]) for a, b in ((-r + 2, 1), (2, r - 3))]
    whale(g, G, c, True); strew(g, H, mix(('tide_reed', 5), ('short_grass', 1)), .22, 6); [g.rocks(c + a, G + 1, c + b, 2, 'prismarine') for a, b in ((6, 12), (-30, -2), (4, 34))]


# TRY AGAIN. The desk where it was worked out, and what came of it.
def desk(g, G, c, on):
    x0, x1, z0, z1, T = c - 33, c + 6, c - 32, c - 13, G + 14; top, leg = (mix(('pine_board', 6), ('spruce_planks', 1)), 'pine_heartwood') if on else (SK, PEN)
    g.box(x0, T - 1, z0, x1, T, z1, top); edges(g, x0, T - 1, z0, x1, T, z1, leg)
    for x in (x0 + 1, x1 - 3):
        for z in (z0 + 1, z1 - 3): g.box(x, G - 3, z, x + 2, T - 2, z + 2, leg) if on else edges(g, x, G, z, x + 2, T - 2, z + 2, leg)
    edges(g, x0 + 12, G + 7, z1 - 4, x1 - 5, T - 2, z1, leg); on and g.box(x0 + 13, G + 8, z1 - 3, x1 - 6, T - 3, z1 - 1, 'drawers')
    # paper, ruler, pencil, ink, six bad ideas
    g.floor(x0 + 11, T + 1, z0 + 3, x0 + 27, z1 - 3, 'blueprint_tile', border=PEN if on else 'chalk_rock'); g.line((x0 + 14, T + 2, z0 + 6), (x0 + 23, T + 2, z1 - 6), PEN); loop(g, x0 + 19, T + 1, (z0 + z1) // 2, 5, 5, PEN)
    for i, (x, z) in enumerate(((x0 + 30, z1 - 3), (x0 + 34, z1 - 6), (x0 + 9, z1 - 2), (x0 + 31, z0 + 4), (c + 12, c - 6), (c + 9, c + 34))): g.sphere(x, (T if i < 4 else G) + 2, z, 1.8 + (i % 2) * .5, mix(('paper', 3), ('white_wool', 1), ('chalk_rock', 1)))
    ix, iz = x1 - 5, z0 + 5; g.cyl(ix, T + 1, iz, 3.4, 6, 'black_stained_glass' if on else 'grid_glass', t=1); on and g.cyl(ix, T + 1, iz, 2.4, 4, 'black_concrete'); g.ring(ix, T + 7, iz, 2.6, 'gold_block' if on else PEN); g.line((ix, T + 4, iz), (ix + 4, T + 24, iz + 3), 'white_wool' if on else PEN, r=.8 if on else 0)
    r0, r1 = (x1 - 2, T + 1, z1 - 1), (c + 21, G + 1, c + 1); mat = mix(('yellow_concrete', 6), ('yellow_terracotta', 1)) if on else 'drawn_board'
    for k in range(0, 41): t = k / 40; p = [r0[i] + (r1[i] - r0[i]) * t for i in range(3)]; g.box(p[0] - 1, p[1], p[2] - 1, p[0] + 1, p[1], p[2] + 1, 'black_concrete' if k % 5 == 0 else mat); g.box(p[0] - 1, p[1] + 1, p[2] - 1, p[0] + 1, p[1] + 3, p[2] + 1, 'air')
    # the lamp that looks over your shoulder
    lx, lz = x0 + 5, z0 + 5; m = 'red_concrete' if on else PEN; rr = .9 if on else 0; g.cyl(lx, T + 1, lz, 4, 2, m) if on else loop(g, lx, T + 1, lz, 4, 4, m); g.line((lx, T + 2, lz), (lx + 2, T + 22, lz - 1), m, r=rr); g.line((lx + 2, T + 22, lz - 1), (c - 14, T + 34, c - 6), m, r=rr); hx, hy, hz = c - 13, T + 31, c - 3
    for k in range(9): (g.disc if on else lambda x, y, z, r, q: loop(g, x, y, z, r, r, q))(hx, hy - k, hz + k * .5, 2 + k * .75, m)
    if on:
        for k in range(2, 9): g.disc(hx, hy - k - 1, hz + k * .5, 1 + k * .7, 'air')
        g.sphere(hx, hy - 6, hz + 3, 2.4, 'glowstone'); g.sphere(lx + 2, T + 22, lz - 1, 1.8, 'iron_block'); g.mark('point:desk', x0 + 19, T + 2, z1 - 5); g.mark('chest:desk', x0 + 9, T + 1, z0 + 2)
def rocket(g, G, x, z, on):
    """Attempt Seven, made of a pencil, a teapot and hope."""
    m = [('yellow_concrete', 14), ('pine_board', 3), ('black_concrete', 1)] if on else [('drawn_board', 18)]
    if on: g.cyl(x, G + 5, z, 3.4, 16, mix(('yellow_concrete', 5), ('yellow_terracotta', 1)), t=1.2); g.cone(x, G + 21, z, 3.6, 7, 'pine_board'); g.cone(x, G + 26, z, 1.6, 3, 'black_concrete'); g.ring(x, G + 8, z, 3.8, 'patched_copper'); g.ring(x, G + 18, z, 3.8, 'patched_copper'); g.cyl(x, G + 3, z, 2.6, 2, 'riveted_beam'); g.cone(x, G + 1, z, 3, 3, 'gray_concrete', r2=2); g.disc(x, G + 5, z, 2.2, 'riveted_beam')
    else: [loop(g, x, G + y, z, 3.4, 3.4, PEN) for y in (2, 6, 10, 14, 18)]; [g.line((x + a * 3, G + 18, z + b * 3), (x, G + 26, z), PEN) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
    for a, b in ((1, 0), (-1, 0), (0, -1)): [g.box(x + a * k, G + 1, z + b * k, x + a * k, G + 11 - k, z + b * k, 'red_concrete' if on else 'chalk_step_wall') for k in range(4, 8)]
    if on: g.box(x, G + 6, z + 2, x, G + 7, z + 4, 'air'); g.set(x, G + 6, z, 'attempt_seven[facing=south]'); g.stairs(x, G + 1, z + 8, 5, 'pine_board', 'north', 3); g.box(x - 1, G + 5, z + 4, x + 1, G + 5, z + 3, 'pine_board'); [g.disc(x + s * 0, G + y, z + 3, 0, None) for s in (0,) for y in ()]; g.box(x - 6, G + 1, z - 2, x - 6, G + 26, z - 2, 'riveted_beam'); g.box(x - 6, G + 20, z - 2, x - 3, G + 20, z - 2, 'riveted_beam'); g.mark('point:rocket', x, G + 6, z + 3); g.banner(x - 6, G + 26, z - 1, 'red', 'south', 5, 2, 'white')
def sketch_proof(g, G, H, c): desk(g, G, c, False); rocket(g, G, c + 26, c + 20, False); g.ring(c - 12, G, c + 14, 16, 'blueprint_tile'); [g.disc(c + x, G, c + z, 2, 'chalk_rock') for x, z in ((-20, 8), (-8, 6), (-14, 20), (-4, 18), (-22, 20), (-12, 26))]
def alive_proof(g, G, H, c):
    desk(g, G, c, True); x, z = c - 13, c + 15; g.disc(x, G, z, 16, mix(('sand', 5), ('red_sand', 1), ('gravel', 1)))
    for a in range(60):
        t = a / 30 * math.pi; X, Z = round(x + math.cos(t) * 16.5), round(z + math.sin(t) * 16.5)
        if not -.75 < (t if t < math.pi else t - 2 * math.pi) < .1 and H[X, Z] > 0 and math.hypot(X - c, Z - c) > 6: g.box(X, G + 1, Z, X, G + 3 + (a % 6 == 0) * 2, Z, 'riveted_beam' if a % 6 == 0 else 'red_concrete' if a // 2 % 2 else 'white_concrete'); a % 6 == 0 and g.set(X, G + 6, Z, 'lantern')
    g.set(c + 7, G + 1, c + 12, 'proving_bell'); g.mark('point:proving', x, G + 1, z - 2); [g.mark(f'point:proof_dummy_{i}', x + a, G + 1, z + b) for i, (a, b) in enumerate(((-8, 5), (0, 9), (8, 5)))] if False else None
    [g.box(X, G + 1, Z, X, G + 1 + i, Z, 'pine_board') for i in range(3) for X in range(c - 30, c - 2) for Z in (c + 33 + i,) if H[X, Z] > 0]
    rocket(g, G, c + 26, c + 20, True); [g.tree(c + a, G + 1, c + b, 'acacia', 7) for a, b in ((32, 2), (12, 32))]; strew(g, H, mix(('rivet_thistle', 4), ('short_grass', 4), ('dead_bush', 1)), .22, 6)


ISLES = dict(wet=('Wet Corner', alive_wet, 'moss_block', 3, 'Something small would like to grow here'), cold=('Too Cold', alive_cold, mix(('gravel', 2), ('coarse_dirt', 2), ('blackstone', 1)), 5, 'The frost on it is only drawn'), road=('Nobody Stays', alive_road, 'grass_block', 7, 'It leans, as if it were about to leave'),
             night=('Never Gets Dark', alive_night, mix(('podzol', 3), ('grass_block', 3), ('moss_block', 1)), 2, 'Not one shadow on the whole isle'), bone=('Soil Has Nothing to Say', alive_bone, mix(('coarse_dirt', 2), ('grass_block', 4), ('rooted_dirt', 1)), 6, 'You can hear yourself think'), tide=("Won't Stay Down", alive_tide, mix(('sand', 4), ('sandstone', 1), ('prismarine', 1)), 9, 'Somebody has tied it with a rope'),
             proof=('Try Again', alive_proof, mix(('red_sand', 1), ('coarse_dirt', 3), ('grass_block', 3)), 4, 'Six dents in the ground, each a little better'))


SKETCH = dict(wet=sketch_wet, cold=sketch_cold, road=sketch_road, night=sketch_night, bone=sketch_bone, tide=sketch_tide, proof=sketch_proof)


def make_isle(kind, alive):
    name, deco, top, seed, _ = ISLES[kind]; n = 98 if kind == 'cold' else 86; c, r, G = n // 2, n // 2 - 3, 34; size, base = (n, 116, n), (c, 34, c)

    def draw(g, alive):
        H = isle(g, c, G, c, r, r, 28, top if alive else mix(('paper_turf', 12), ('chalk_rock', 2), ('blueprint_tile', 1)), 'dirt' if alive else 'chalk_rock', ROCK if alive else 'chalk_rock', seed, rough=.2); crumbs(g, c, G, c, r, ROCK if alive else 'chalk_rock', top if alive else 'paper_turf', 11, seed)
        g.where(0, G, 0, n - 1, G, n - 1, lambda X, Y, Z: (H[X, Z] > 0) & ((X % 12 == c % 12) | (Z % 12 == c % 12)), 'blueprint_tile') if not alive else None
        (deco if alive else SKETCH[kind])(g, G, H, c); hut(g, G, kind, alive, c, c); plinth(g, G, kind, alive, c, c)
        if not alive:
            strew(g, H, 'paper_grass', .07, 6); [drawn(g, c + x, G + 1, c + z, 6 + (x + z) % 3) for x, z in {'wet': ((26, 14), (8, 26)), 'cold': ((34, -4), (24, 30)), 'road': ((34, -4), (-34, 24)), 'night': ((-24, 20), (30, 26)), 'bone': ((10, 30), (32, -2)), 'tide': ((-28, 24), (4, 30)), 'proof': ((32, -4), (14, 34))}[kind] if H[c + x, c + z] > 0]
            g.set(c + 8, G + 1, c + 8, 'gap_wheel'); g.mark('chest:isle', c + 26, G + 1, c - 14); g.mark('mob:trestle:1', c - 6, G + 1, c + 14); g.mark('mob:' + {'wet': 'shaving', 'cold': 'kiln_mite', 'road': 'front_half', 'night': 'thumbnail', 'bone': 'gluepot', 'tide': 'snapline', 'proof': 'blunt'}[kind] + ':1', c + 10, G + 1, c + 14)

    @build(f'isle_{kind}' + ('_alive' if alive else ''), size, base=base)
    def _(g):
        draw(g, alive)
        firm(g)
        if alive: before = Grid(size, base, g.seed); draw(before, False); g.a[(before.a > 1) & (g.a == 0)] = g.id('air')


for k in ISLES: make_isle(k, False); make_isle(k, True)


# --- the far landmarks ------------------------------------------------------------------------------------------------
@build('shelf', (92, 64, 60), base=(46, 26, 34))
def shelf(g):
    """The Model Shelf: one bookcase, the size of a street, with every world on it at once."""
    G = 26; H = isle(g, 46, G, 34, 43, 25, 22, mix(('pine_board', 5), ('sawdust', 2)), 'pine_heartwood', ROCK, 12, rough=.16); g.box(8, G + 1, 10, 84, G + 34, 13, 'pine_board'); g.box(8, G + 1, 14, 84, G + 34, 20, 'air')
    for x in (8, 33, 59, 84): g.box(x, G + 1, 12, x, G + 34, 20, 'pine_heartwood')
    for y in (1, 13, 24, 34): g.box(8, G + y, 12, 84, G + y, 20, 'pine_heartwood[axis=x]')
    def model(i, f): x, y = 12 + (i % 3) * 25 + 9, G + (2, 14, 25)[i // 3]; g.box(x - 6, y, 14, x + 6, y, 19, 'smooth_quartz' if i != 7 else 'white_wool'); f(x, y + 1, 16)
    def m0(x, y, z): g.cone(x, y, z, 4, 6, 'blackstone', r2=2); g.sphere(x, y + 7, z, 1.6, 'shroomlight')
    def m1(x, y, z): [g.box(x + i - 1, y + 1, z - 1, x + i + 1, y + 2, z + 1, m) for i, m in ((-4, 'yellow_wool'), (0, 'spruce_planks'), (4, 'white_wool'))]; g.box(x - 6, y, z, x + 6, y, z, 'dirt_path')
    def m2(x, y, z): g.box(x - 4, y, z - 2, x + 4, y + 1, z + 3, 'light_blue_wool'); g.box(x - 4, y + 2, z - 2, x + 4, y + 2, z - 1, 'white_wool'); g.sphere(x + 3, y + 6, z, 1.4, 'pearlescent_froglight')
    def m3(x, y, z): [g.set(x + round(math.cos(a / 9 * math.pi) * 4), y + round(math.sin(a / 9 * math.pi) * 5), z + k, 'bone_block') for a in range(10) for k in (-2, 0, 2)]; g.tree(x, y, z, 'cherry', 4)
    def m4(x, y, z): g.sphere(x, y + 4, z, 3.6, 'end_stone'); g.sphere(x + 2, y + 5, z + 1, 3, 'air'); g.box(x, y, z, x, y + 1, z, 'chain')
    def m5(x, y, z): g.cone(x, y, z, 4, 7, 'stone', r2=0); g.set(x, y + 7, z, 'red_wool'); [g.set(x + i, y + 1, z + 3, 'cut_copper') for i in (-4, -2, 2, 4)]
    def m6(x, y, z): [g.box(x + i, y, z, x + i, y + 5, z, 'quartz_pillar') for i in (-4, -1, 2, 5)]; g.box(x - 5, y + 6, z - 1, x + 6, y + 6, z + 1, 'smooth_quartz'); g.set(x, y + 7, z, 'gold_block')
    def m7(x, y, z): g.box(x - 3, y, z - 2, x + 3, y + 6, z + 2, 'paper_turf'); g.box(x, y, z + 3, x, y + 6, z + 3, 'white_wool'); g.box(x - 3, y + 3, z + 3, x + 3, y + 3, z + 3, 'white_wool')
    def m8(x, y, z): g.box(x - 4, y, z - 2, x + 4, y, z + 2, 'grass_block'); g.box(x - 2, y + 1, z - 1, x, y + 2, z + 1, 'chalk_plaster'); g.pyramid(x - 1, y + 3, z, 1, 2, 'shingle'); g.set(x + 3, y + 1, z, 'chiseled_stone_bricks')
    [model(i, f) for i, f in enumerate((m0, m1, m2, m3, m4, m5, m6, m7, m8))]
    g.disc(46, G, 38, 17, mix(('red_wool', 5), ('red_concrete', 1))); g.ring(46, G, 38, 17, 'yellow_wool'); [g.mark('item:makers_tag', x, G + 1, z) for x, z in ((14, 28), (80, 36))]; g.mark('boss:do_not_wind', 46, G + 1, 32); g.mark('rematch:do_not_wind', 64, G + 1, 40); g.mark('chest:attic', 24, G + 1, 26); g.mark('point:wrapped_model', 46, G + 1, 24); g.mark('sign:DO NOT WIND', 34, G + 1, 50); g.mark('item:twin_tray', 70, G + 1, 24); g.crates(72, G + 1, 40, 6, spread=2); [g.lamp_post(x, G + 1, 48, 5, 'riveted_beam') for x in (28, 64)]; g.mark('mob:shaving:3', 26, G + 1, 40)
    # what fell off the shelf, and the way up to it
    g.ladder(33, G + 1, 21, 34, 'south'); [g.box(33, G + y + 1, 21, 33, G + y + 1, 21, 'ladder[facing=south]') for y in (1, 13, 24)]; g.floor(9, G + 34, 13, 83, 20, 'pine_board'); g.mark('chest:tall_drawer', 80, G + 35, 16); g.mark('sign:DUST HERE. PLEASE', 30, G + 35, 18)
    g.sphere(22, G + 5, 44, 4.4, 'red_wool'); g.where(17, G + 4, 39, 27, G + 6, 49, lambda X, Y, Z: (np.sqrt((X - 22) ** 2 + (Y - G - 5) ** 2 + (Z - 44) ** 2) <= 4.8) & (np.sqrt((X - 22) ** 2 + (Y - G - 5) ** 2 + (Z - 44) ** 2) > 3.4), 'white_wool')
    for x, y, z, c in ((70, 1, 46, 'yellow'), (75, 1, 44, 'light_blue'), (72, 5, 45, 'lime')): g.box(x, G + y, z, x + 3, G + y + 3, z + 3, f'{c}_concrete'); g.box(x + 1, G + y + 1, z + 4, x + 2, G + y + 2, z + 4, 'white_concrete')
    g.line((46, G + 2, 55), (58, G + 2, 52), 'painted_steel', r=1); [g.box(46 + i * 3, G + 1, 50 + i % 2, 47 + i * 3, G + 1, 51 + i % 2, 'iron_block') for i in range(4)]; crumbs(g, 46, G, 34, 32, ROCK, 'pine_board', 7, 6)


@build('scaffold', (64, 86, 64), base=(32, 26, 32))
def scaffold(g):
    """An isle that hangs from its own scaffolding, roots up."""
    G = 26; H = isle(g, 32, G, 32, 28, 28, 6, mix(('pine_board', 4), ('coarse_dirt', 1), ('air', 0)), 'pine_board', 'pine_heartwood', 21, rough=.16); d = isle.__defaults__
    X, Z = np.meshgrid(np.arange(64), np.arange(64), indexing='ij'); r = np.hypot(X - 32, Z - 32) / 24; q = np.clip(1 - r * r, 0, 1); n = g.noise(X, Z, 6, 4)
    g.where(0, G + 16, 0, 63, 85, 63, lambda a, Y, b: (r[a, b] < 1) & (Y >= G + 20 - 2 * n[a, b]) & (Y <= G + 24 + 18 * q[a, b] ** .7 + 3 * n[a, b]), ROCK); g.where(0, G + 15, 0, 63, G + 20, 63, lambda a, Y, b: (r[a, b] < 1) & (Y >= G + 18 - 2 * n[a, b]) & (Y < G + 20 - 2 * n[a, b]), mix(('grass_block', 1), ('moss_block', 4)))
    for x, z in ((14, 20), (50, 20), (14, 46), (50, 46), (32, 8), (32, 56)): g.box(x, G + 1, z, x, G + 21, z, 'riveted_beam'); g.set(x, G + 3, z + 1, 'lantern')
    for x, z in ((22, 26), (42, 40), (26, 44), (44, 24)): g.box(x, G + 12, z, x, G + 17, z, 'oak_log'); g._cloud(x, G + 10, z, 3, 'oak_leaves[persistent=true]')
    g.ring(32, G, 32, 18, 'riveted_beam'); [g.mark('item:makers_tag', x, G + 1, z) for x, z in ((24, 20), (44, 46))]; g.mark('boss:wrong_way_up', 32, G + 1, 28); g.mark('rematch:wrong_way_up', 32, G + 1, 50); g.mark('chest:under', 14, G + 1, 32); g.mark('item:twin_cup', 48, G + 1, 34); g.mark('mob:gluepot:1', 20, G + 1, 42); g.mark('sign:THIS WAY UP', 30, G + 1, 56)
    # a stair through the middle of it, to the side that was meant to be the bottom
    g.cyl(32, G + 1, 40, 4.6, 48, 'air'); g.spiral(32, G + 1, 40, 4, 44, 'pine_board', 'pine_heartwood'); y = G + 45; g.where(22, y, 30, 42, y, 50, lambda X, Y, Z: (np.hypot(X - 32, Z - 40) > 4.3) & (np.hypot(X - 32, Z - 40) < 9), 'pine_board'); g.railing([(32 + round(math.cos(a / 10 * math.pi) * 9), y + 1, 40 + round(math.sin(a / 10 * math.pi) * 9)) for a in range(21)], 'oak_fence', 'pine_heartwood', 5); g.mark('chest:cloud', 38, y + 1, 40); g.mark('sign:TOP. OR BOTTOM. ASK A PLUMB LINE', 26, y + 1, 40)
    for x, z in ((14, 20), (50, 20), (14, 46), (50, 46)): g.box(min(x, 32), G + 8, z, max(x, 32), G + 8, z, 'pine_heartwood[axis=x]') if z == 20 else None; g.box(x - 1, G + 9, z - 1, x + 1, G + 9, z + 1, 'pine_board'); g.ladder(x, G + 1, z + 1, 9, 'south', 'rope_ladder')
    # a cottage that did not notice
    g.box(41, G + 11, 25, 47, G + 16, 31, 'chalk_plaster'); g.box(42, G + 12, 26, 46, G + 16, 30, 'air'); g.floor(41, G + 17, 25, 47, 31, 'moss_brick'); [g.floor(41 + k, G + 11 - k, 25 + k, 47 - k, 31 - k, 'shingle') for k in range(4)]; g.box(44, G + 14, 31, 44, G + 16, 31, 'air'); g.set(44, G + 12, 28, 'lantern'); crumbs(g, 32, G, 32, 28, ROCK, 'moss_block', 8, 8)


@build('kiln', (60, 62, 60), base=(30, 26, 30))
def kiln(g):
    G = 26; H = isle(g, 30, G, 30, 27, 27, 22, mix(('coarse_dirt', 3), ('gravel', 1), ('terracotta', 1)), 'terracotta', ROCK, 31, rough=.18); g.disc(30, G, 32, 17, mix(('bricks', 5), ('terracotta', 2), ('sawdust', 1)))
    for i, (x, z, h) in enumerate(((10, 14, 18), (18, 8, 24), (30, 6, 28), (42, 8, 22), (50, 14, 16))): g.cone(x, G + 1, z, 4, h, mix(('bricks', 5), ('mud_bricks', 1)), r2=1.6); g.box(x, G + h - 2, z, x, G + h + 1, z, 'air'); g.set(x, G + h, z, 'campfire[lit=true]'); g.arch(x, G + 1, z + 4, 1, 2, None, 'south', 2, 'flat')
    for x, z in ((14, 38), (46, 40), (20, 48)): g.box(x, G + 1, z, x + 2, G + 1, z + 1, 'pine_board'); [g.set(x + i, G + 2, z, 'decorated_pot') for i in (0, 2)]
    [g.mark('item:makers_tag', x, G + 1, z) for x, z in ((16, 26), (50, 44))]; g.mark('boss:overdone', 30, G + 1, 28); g.mark('rematch:overdone', 30, G + 1, 46); g.mark('chest:isle', 48, G + 1, 30); g.mark('chest:kitchen', 12, G + 1, 32); g.mark('sign:DONE. DONE. DONE', 36, G + 1, 48); g.mark('mob:kiln_mite:1', 40, G + 1, 40); [g.lamp_post(x, G + 1, 44, 4, 'riveted_beam') for x in (12, 48)]
    # the big one. Its door is number five
    g.dome(30, G, 17, 9, mix(('bricks', 5), ('mud_bricks', 2), ('terracotta', 1)), t=2, h=12); g.disc(30, G, 17, 8, 'blackstone'); g.box(28, G + 1, 23, 32, G + 5, 27, 'air'); g.arch(30, G + 1, 25, 5, 5, 'patched_copper', 'south', 2, 'round'); g.cyl(30, G, 15, 3, 1, 'magma_block'); g.set(30, G + 1, 15, 'campfire[lit=true]'); [g.box(x, G + 1, 14, x, G + 1, 19, 'pine_board') or [g.set(x, G + 2, z, 'decorated_pot') for z in (14, 16, 18)] for x in (24, 36)]; g.set(30, G + 11, 17, 'lantern[hanging=true]'); g.mark('chest:stove', 26, G + 1, 13)
    [g.box(x, G + 1, 52, x, G + 5, 52, 'pine_heartwood') for x in (18, 24)]; [g.box(18, G + y, 51, 24, G + y, 52, 'pine_board') or [g.set(x, G + y + 1, 51, 'decorated_pot') for x in (19, 21, 23)] for y in (1, 3, 5)]; g.disc(44, G, 48, 4, 'clay'); g.disc(44, G, 48, 2, 'water'); [g.box(8 + i, G + 1, 24, 8 + i, G + 1 + (i * 7) % 3, 25, 'bricks') for i in range(6)]
    crumbs(g, 30, G, 30, 27, ROCK, 'terracotta', 8, 9)


@build('easel', (66, 84, 56), base=(33, 26, 30))
def easel(g):
    """A canvas as big as a barn, still wet. It shows the home isle with everybody in it."""
    G = 26; H = isle(g, 33, G, 30, 30, 25, 22, mix(('paper_turf', 6), ('chalk_rock', 1)), 'chalk_rock', 'chalk_rock', 41, rough=.18); g.line((12, G, 18), (26, G + 54, 12), 'pine_heartwood', r=.7); g.line((54, G, 18), (40, G + 54, 12), 'pine_heartwood', r=.7); g.line((33, G, 8), (33, G + 54, 12), 'pine_heartwood', r=.7); g.box(8, G + 11, 16, 58, G + 12, 19, 'pine_board')
    g.box(10, G + 13, 15, 56, G + 45, 15, 'white_concrete'); g.box(11, G + 14, 16, 55, G + 44, 16, 'white_concrete'); g.box(11, G + 28, 16, 55, G + 44, 16, mix(('light_blue_concrete', 6), ('white_concrete', 1))); g.disc(20, G + 1, 40, 0, None)
    g.where(11, G + 14, 16, 55, G + 44, 16, lambda X, Y, Z: (Y <= G + 28 + 0 * X) & (Y >= G + 27 - 10 * np.sqrt(np.clip(1 - ((X - 33) / 18) ** 2, 0, 1))) & (abs(X - 33) < 18), mix(('light_gray_concrete', 3), ('white_concrete', 1))); g.box(16, G + 28, 16, 50, G + 29, 16, 'lime_concrete'); g.box(24, G + 30, 16, 36, G + 33, 16, 'orange_terracotta'); g.where(22, G + 34, 16, 38, G + 39, 16, lambda X, Y, Z: abs(X - 30) <= 7 - (Y - G - 34) * 1.3, 'brown_terracotta')
    [g.box(x, G + 30, 16, x, G + 30 + h, 16, m) for x, h, m in ((40, 1, 'yellow_concrete'), (42, 3, 'brown_concrete'), (44, 1, 'white_concrete'), (46, 2, 'red_concrete'), (48, 1, 'blue_concrete'))]; g.disc(33, G, 34, 17, mix(('white_concrete', 5), ('light_blue_concrete', 1), ('red_concrete', 1), ('yellow_concrete', 1)))
    for x, z, m in ((14, 38, 'blue'), (52, 38, 'red'), (46, 48, 'yellow')): g.cyl(x, G + 1, z, 2, 3, 'riveted_beam', t=1); g.disc(x, G + 3, z, 1.4, f'{m}_concrete'); g.box(x + 3, G + 1, z, x + 3, G + 1, z, f'{m}_carpet')
    [g.mark('item:makers_tag', x, G + 1, z) for x, z in ((18, 32), (50, 32))]; g.mark('boss:wet_paint', 33, G + 1, 28); g.mark('rematch:wet_paint', 33, G + 1, 46); g.mark('chest:isle', 14, G + 1, 28); g.mark('sign:WET PAINT', 28, G + 1, 50); g.mark('point:canvas', 33, G + 1, 24); g.mark('mob:inkling:3', 46, G + 1, 30); g.mark('mob:thumbnail:1', 22, G + 1, 42)
    # up to the ledge where the brushes are, and what was knocked over on the way
    g.ladder(58, G + 1, 20, 12, 'south'); g.box(58, G + 1, 19, 58, G + 12, 19, 'pine_heartwood'); g.set(58, G + 12, 20, 'ladder[facing=south]'); g.floor(8, G + 12, 16, 58, 19, 'pine_board'); g.line((40, G + 14, 18), (56, G + 14, 18), 'pine_heartwood', r=.8); g.box(37, G + 13, 17, 40, G + 15, 19, 'iron_block'); g.box(33, G + 13, 17, 36, G + 15, 19, 'red_wool'); g.mark('chest:paint', 12, G + 13, 18); g.mark('sign:STAND BACK. FURTHER', 20, G + 13, 18)
    g.cyl(12, G + 1, 44, 4, 9, 'light_blue_stained_glass', t=1); g.cyl(12, G + 1, 44, 3, 4, 'cyan_concrete'); [g.line((12, G + 2, 44), (12 + a, G + 19 + h, 44 + b), 'pine_heartwood', r=.6) or g.sphere(12 + a, G + 21 + h, 44 + b, 1.8, f'{c}_wool') for a, b, h, c in ((-3, 1, 0, 'red'), (3, -2, 3, 'yellow'), (1, 3, 1, 'blue'))]
    for x, z, c in ((46, 36, 'light_blue'), (24, 46, 'red'), (40, 44, 'yellow')): g.path([(x, G, z), (x + 5, G, z + 3), (x + 4, G, z + 7)], f'{c}_concrete', 3)
    crumbs(g, 33, G, 30, 27, 'chalk_rock', 'paper_turf', 8, 10)


# --- how home grows ---------------------------------------------------------------------------------------------------
# Every piece is drawn where the old house stands and cut out afterwards. Workshop facts lay it over the island.
STEPS = {}


# Claimed ground at home, x0, z0, x1, z1 as in Claims.HALF. No step of home may ever grow into it.
PLOTS = ((66, 108, 82, 124), (94, 122, 106, 136), (64, 128, 80, 142))


def grows(id, box, clear=None):
    """box: x0, y0, z0, x1, y1, z1 in the cells of house_isle. clear: empty this part first."""
    x0, y0, z0, x1, y1, z1 = box
    def deco(f):
        @build(id, (x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1), base=(88 - x0, 56 - y0, 80 - z0))
        def _(g):
            big = Grid((176, 130, 176), (88, 56, 80), 3); f(big, 56)
            for a, b, c, d in PLOTS: big.a[a:c + 1, 51:, b:d + 1] = 0
            a = big.a[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1]; lut = np.array([0] + [g.id(s) for s in big.names], np.uint16); X, Y, Z = np.nonzero(a); g.a[X, Y, Z] = lut[a[X, Y, Z]]
            if clear: c = clear; k = g.a[c[0] - x0:c[3] - x0 + 1, c[1] - y0:c[4] - y0 + 1, c[2] - z0:c[5] - z0 + 1]; k[k == 0] = g.id('air')
            g.marks += [{**m, 'p': [m['p'][0] - x0, m['p'][1] - y0, m['p'][2] - z0]} for m in big.marks]
        STEPS[id] = f; return f
    return deco


def footing(g, x0, z0, x1, z1, y, top): g.box(x0, y - 6, z0, x1, y - 1, z1, 'dirt'); g.box(x0, y, z0, x1, y, z1, top)


@grows('step_roof', (89, 57, 30, 107, 92, 68))
def _(g, G):
    F = G + 1; g.gable(68, F + 9, 36, 102, 62, 'shingle', 'x', 1, 2, wall='chalk_plaster')
    for x in (92, 98):
        g.box(x, F + 12, 60, x + 3, F + 15, 61, 'chalk_plaster'); g.box(x + 1, F + 13, 61, x + 2, F + 14, 61, 'skylight'); g.gable(x, F + 16, 57, x + 3, 61, 'shingle', 'z', 1, 0, wall='chalk_plaster')
    g.box(96, F + 18, 42, 98, F + 28, 44, 'bricks'); g.set(97, F + 29, 43, 'campfire[lit=true]'); g.box(102, F + 23, 49, 102, F + 29, 49, 'riveted_beam'); g.line((99, F + 29, 49), (105, F + 29, 49), 'patched_copper'); g.set(105, F + 30, 49, 'gold_block')
@grows('step_cannon', (40, 50, 122, 88, 82, 158))
def _(g, G):
    x, z = 52, 139; g.path([(87, G, 126), (62, G, 126), (56, G, 130)], mix(('gravel', 3), ('moss_brick', 2)), 3); g.cyl(x, G - 5, z, 8.4, 9, mix(('moss_brick', 4), ('stone_bricks', 2))); g.disc(x, G + 3, z, 7.4, 'pine_board'); g.ring(x, G + 4, z, 8, 'moss_brick'); [g.set(x + round(math.cos(a) * 8), G + 5, z + round(math.sin(a) * 8), 'moss_brick') for a in np.arange(0, 6.28, .5)]
    g.stairs(x + 4, G + 1, 127 + 0, 4, 'moss_brick', 'south', 3); g.box(x + 3, G + 4, 130, x + 5, G + 6, 132, 'air'); g.box(x + 3, G + 3, 130, x + 5, G + 3, 132, 'pine_board')
    a, b = (x - 1, G + 6, z), (x - 7, G + 13, z + 9); g.line(a, b, 'patched_copper', r=2.4); g.sphere(*a, 3, 'patched_copper'); g.line((x - 6, G + 12, z + 7), b, 'brass_trim', r=2.9); g.line((x - 5, G + 11, z + 6), (x - 8, G + 14, z + 10), 'black_concrete', r=1.3); [g.ring(x - 2 + s * 4, G + 6, z, 2.6, 'pine_heartwood', axis='x') for s in (-1, 1)]
    g.set(x + 3, G + 4, z - 1, 'cannon[facing=north]'); g.mark('point:cannon', x + 3, G + 4, z - 3); g.mark('sign:IT HAS NEVER ONCE MISSED THE AIR', x + 6, G + 4, z - 3); g.crates(x + 4, G + 4, z + 3, 3, spread=1); g.set(x - 3, G + 4, z - 5, 'lantern')
@grows('step_post', (60, 52, 78, 79, 92, 98), (62, 57, 80, 75, 80, 93))
def _(g, G):
    footing(g, 62, 80, 74, 91, G, 'moss_brick'); g.house(63, G, 81, 73, 90, 5, wall='chalk_plaster', frame='pine_heartwood', roof='light_blue_terracotta', base='moss_brick', floor='pine_board', door='south', furnish=False); g.set(68, G + 1, 83, 'post_desk[facing=south]'); g.mark('point:post', 68, G + 1, 86); [g.set(x, G + 1, 82, 'drawers') or g.set(x, G + 2, 82, 'drawers') for x in (64, 65, 66, 70, 71, 72)]; g.hanging_lamp(68, G + 5, 86, 1); g.set(64, G + 1, 88, 'barrel[facing=up]'); g.set(72, G + 1, 88, 'chest[facing=west]')
    # the loft: arrivals above, departures out of the window
    g.box(66, G + 9, 83, 70, G + 19, 87, 'pine_board'); g.box(67, G + 10, 84, 69, G + 18, 86, 'air'); [g.box(x, G + 9, z, x, G + 21, z, 'pine_heartwood') for x in (66, 70) for z in (83, 87)]; [g.box(68, y, z, 68, y, z, 'air') for y in (12, 13) for z in ()]; [g.set(x, y, z, 'black_concrete') for y in (G + 12, G + 15) for x, z in ((66, 85), (70, 85), (68, 83), (68, 87))]; [g.box(65, y, 82, 71, y, 88, 'pine_board_slab[type=bottom]') if False else g.ring(68, y, 85, 3.4, 'pine_board_slab[type=bottom]') for y in (G + 11, G + 14)]; g.pyramid(68, G + 20, 85, 4, 5, 'light_blue_terracotta'); g.set(68, G + 25, 85, 'gold_block')
    g.lamp_post(76, G + 1, 92, 4, 'riveted_beam'); g.box(61, G + 1, 92, 61, G + 1, 92, 'pine_heartwood'); g.set(61, G + 2, 92, 'red_concrete'); g.mark('sign:POST. IT GETS THERE, MOSTLY', 70, G + 1, 92); g.path([(68, G, 92), (72, G, 97), (74, G, 100)], mix(('gravel', 3), ('moss_brick', 2)), 2)
@grows('step_bath', (14, 48, 34, 46, 92, 70), (16, 57, 38, 43, 82, 66))
def _(g, G):
    footing(g, 17, 39, 42, 65, G, mix(('calcite', 4), ('polished_diorite', 1))); g.cyl(30, G - 3, 52, 10, 3, 'calcite'); g.disc(30, G - 3, 52, 9, mix(('sea_lantern', 1), ('light_blue_terracotta', 4), ('cyan_terracotta', 2))); g.cyl(30, G - 2, 52, 8.6, 3, 'water'); g.ring(30, G, 52, 9.6, 'cut_copper')
    for a in range(12): t = a * math.pi / 6 + .26; X, Z = round(30 + math.cos(t) * 11.6), round(52 + math.sin(t) * 11.6); g.column(X, G + 1, Z, 9, 'chalk_plaster' if a % 2 else 'patched_copper')
    g.ring(30, G + 10, 52, 12, 'patched_copper', t=2); g.dome(30, G + 11, 52, 12, 'patched_copper', t=1, h=10, inside=None); g.where(18, G + 11, 40, 42, G + 24, 64, lambda X, Y, Z: (np.hypot(X - 30, Z - 52) < 4.2), 'air'); g.ring(30, G + 21, 52, 4.6, 'brass_trim'); [g.set(30 + a, G + 9, 52 + b, 'lantern[hanging=true]') for a, b in ((9, 0), (-9, 0), (0, 9), (0, -9))]
    g.cyl(22, G + 1, 42, 2.4, 16, 'patched_copper', t=1); g.set(22, G + 15, 42, 'campfire[lit=true]'); g.disc(22, G + 14, 42, 1.6, 'hay_block'); [g.set(x, G + 1, 64, 'bath_tub[facing=north]') for x in (22, 38)]; g.mark('point:bath', 30, G + 1, 41); g.set(24, G + 1, 62, 'potted_bean'); g.set(36, G + 1, 62, 'potted_bean'); g.path([(43, G, 58), (52, G, 68), (60, G, 73)], mix(('calcite', 3), ('gravel', 2)), 3); g.mark('sign:BATHS. BOOTS OFF. HATS OPTIONAL', 41, G + 1, 60)
@grows('step_market', (91, 52, 88, 109, 78, 108), (92, 57, 90, 106, 70, 106))
def _(g, G):
    g.floor(92, G, 91, 106, 106, mix(('moss_brick', 3), ('gravel', 2), ('cobblestone', 1))); g.market_stall(96, G + 1, 102, 'north', ('yellow', 'white')); g.market_stall(103, G + 1, 102, 'north', ('red', 'white')); g.set(98, G + 1, 93, 'price_board[facing=south]'); g.mark('point:trade', 98, G + 1, 95)
    x, z = 101, 92; g.box(x, G + 2, z, x + 5, G + 2, z + 3, 'spruce_planks'); [g.ring(x + i, G + 2, z + k, 1.4, 'dark_oak_planks', axis='z') for i in (1, 4) for k in (-1, 4)]; [g.box(x + i, G + 3 + (0 if k in (0, 3) else 2), z + k, x + i, G + (4 if k in (0, 3) else 5), z + k, 'yellow_wool' if i % 2 else 'white_wool') for i in range(6) for k in range(4)]; g.set(x, G + 3, z + 1, 'lantern'); g.mark('point:trader', 100, G + 1, 98)
    [g.box(a, G + 1, b, a, G + 7, b, 'pine_heartwood') for a, b in ((92, 91), (106, 91), (92, 106), (106, 106))]
    for (a, b), (c, d) in (((92, 91), (106, 106)), ((106, 91), (92, 106))):
        garland(g, (a, G + 7, b), (c, G + 7, d), 14, 2.4, 3, 1)
@grows('step_lights', (76, 52, 82, 100, 76, 150))
def _(g, G):
    for i, z in enumerate(range(88, 148, 12)):
        for x in (84, 92): g.box(x, G + 1, z, x, G + 8, z, 'dark_oak_wood'); g.sphere(x, G + 9, z, 1.6, 'flowering_azalea_leaves[persistent=true]')
        for t in range(0, 7): y = G + 9 - 2 * math.sin(t / 6 * math.pi); g.set(85 + t, round(y), z, 'chain[axis=x]'); t % 3 or g.set(85 + t, round(y) - 1, z, ('soul_lantern[hanging=true]', 'lantern[hanging=true]')[(t + i) % 2])
        [g.set(x, G + 1, z + 3, 'evening_bell') for x in (83, 93)]
@grows('step_orchard', (136, 50, 40, 170, 84, 76))
def _(g, G):
    H = home_height()
    for i, x in enumerate(range(142, 166, 7)):
        for j, z in enumerate(range(46, 74, 9)):
            if H[x, z] > 0: g.tree(x, H[x, z] + 1, z, ('cherry', 'oak', 'cherry', 'azalea' if False else 'birch')[(i + j) % 4], 6 + (i * j) % 3, leaves='flowering_azalea' if False else None); [g.set(x + a, H[x + a, z + b] + 1, z + b, 'ribapple_vine') for a, b in ((2, 2), (-2, 2)) if H[x + a, z + b] > 0]
    for k in range(3):
        x, z = 146 + k * 7, 60
        for a in range(0, 21): t = a / 20 * math.pi; g.box(round(x + math.cos(t) * 3), round(H[x, z] + 1 + math.sin(t) * 6), z - 4, round(x + math.cos(t) * 3), round(H[x, z] + 1 + math.sin(t) * 6), z - 4, 'bone_block') if H[x, z] > 0 else None
@grows('step_beacon', (112, 44, 126, 160, 110, 160))
def _(g, G):
    H = home_height(); x, z = 124, 138; y = int(H[x, z]); g.cyl(x, y - 6, z, 6.4, 8, mix(('prismarine_bricks', 3), ('moss_brick', 2)))
    for k in range(0, 28): g.cyl(x, y + 2 + k, z, 4.6 - k * .05, 1, 'white_concrete' if k // 5 % 2 else 'cyan_terracotta', t=1); 
    g.cyl(x, y + 2, z, 3.2, 28, 'air'); g.spiral(x, y + 2, z, 3, 28, 'pine_board', 'pine_heartwood'); g.box(x - 1, y + 2, z - 5, x + 1, y + 5, z - 3, 'air'); g.box(x - 1, y + 2, z - 7, x + 1, y + 2, z - 5, 'moss_brick'); g.disc(x, y + 30, z, 6, 'pine_board'); g.spiral(x, y + 2, z, 3, 28, 'pine_board', 'pine_heartwood'); g.railing([(x + round(math.cos(a / 8 * math.pi) * 6), y + 31, z + round(math.sin(a / 8 * math.pi) * 6)) for a in range(17)], 'oak_fence')
    g.box(x, y + 31, z, x, y + 32, z, 'pine_heartwood'); g.sphere(x, y + 34, z, 2, 'sea_lantern'); [g.box(x + a, y + 31, z + b, x + a, y + 37, z + b, 'riveted_beam') for a in (-3, 3) for b in (-3, 3)]; g.cone(x, y + 38, z, 5, 5, 'patched_copper'); g.mark('chest:attic', x + 4, y + 31, z); g.mark('point:beacon', x - 4, y + 31, z)
    # a boat tied to the island, floating, because nobody told it
    bx, by, bz = 142, y - 2, 146
    for k in range(-8, 9): w = max(0, round(4 * math.cos(k / 9 * math.pi / 2))); g.box(bx + k, by, bz - w, bx + k, by, bz + w, 'pine_board'); [g.box(bx + k, by + 1, bz + s * w, bx + k, by + 2 + (abs(k) > 6), bz + s * w, 'dark_oak_planks') for s in (-1, 1)]
    g.box(bx, by + 1, bz, bx, by + 14, bz, 'pine_heartwood'); [g.box(bx + 1, by + 5 + j, bz, bx + 7 - j // 2, by + 5 + j, bz, 'white_wool' if j % 3 else 'cyan_wool') for j in range(9)]; g.set(bx - 4, by + 1, bz, 'lantern'); g.bridge((x + 5, y + 1, z + 3), (bx - 8, by + 2, bz), 'pine_board', 3, 'oak', -1)
@grows('step_yard', (119, 52, 74, 164, 78, 102))
def _(g, G):
    for i in range(4): g.box(149 + i, G + 1, 79, 149 + i, G + 1 + i, 98, 'pine_board'); g.box(149 + i, G + 1, 79, 149 + i, G + i, 98, 'pine_heartwood') if i else None
    [g.box(153, G + 1, z, 153, G + 9, z, 'riveted_beam') for z in (79, 88, 98)]; [g.box(148 + k, G + 9 + (k > 3), 78, 148 + k, G + 9 + (k > 3), 99, 'red_wool' if k % 2 else 'white_wool') for k in range(6)]; [g.banner(153, G + 14, z, 'red', 'west', 3, 1, 'white') for z in (80, 97)]; g.box(123, G, 95, 145, G, 95, 'riveted_beam[axis=x]'); g.box(123, G, 92, 145, G, 92, 'riveted_beam[axis=x]'); [g.mark(f'point:dummy_{i}', x, G + 1, z) for i, (x, z) in enumerate(((125, 93), (133, 95), (143, 88)), 4)]; g.set(121, G + 3, 78, 'gold_block'); g.set(147, G + 3, 78, 'gold_block'); g.box(121, G + 1, 78, 121, G + 2, 78, 'pine_heartwood'); g.box(147, G + 1, 78, 147, G + 2, 78, 'pine_heartwood')
@grows('step_library', (117, 52, 32, 136, 108, 62))
def _(g, G):
    F = G + 1; g.box(118, G - 2, 34, 134, F, 60, 'moss_brick'); g.box(119, F, 35, 133, F, 59, 'pine_board'); g.walls(118, F + 1, 34, 134, F + 11, 60, 'chalk_plaster'); g.box(119, F + 1, 35, 133, F + 11, 59, 'air'); [g.box(x, F, z, x, F + 12, z, 'pine_heartwood') for x in (118, 126, 134) for z in (34, 60)]; [g.box(x, F, z, x, F + 12, z, 'pine_heartwood') for x in (118, 134) for z in (43, 51)]
    for z in (38, 47, 55): g.window(134, F + 3, z, 3, 6, 'east', 'skylight', 'pine_heartwood')
    for x in (122, 130): g.window(x, F + 3, 60, 3, 6, 'south', 'skylight', 'pine_heartwood')
    g.arch(118, F + 1, 50, 3, 4, 'pine_heartwood', 'west', style='flat'); g.gable(118, F + 12, 49, 134, 60, 'shingle', 'x', 1, 1, wall='chalk_plaster'); g.box(118, F + 12, 34, 134, F + 12, 48, 'patched_copper')
    [g.shelf(x, F + 1, 59, 5, 5, 'north') for x in (124,)]; [g.shelf(133, F + 1, z, 4, 6, 'west') for z in (42, 51)]; g.table(124, F + 1, 53, 4, 2); g.set(121, F + 1, 57, 'globe_home'); g.set(131, F + 1, 57, 'floor_lamp'); g.hanging_lamp(126, F + 11, 54, 5); g.box(119, F + 6, 52, 133, F + 6, 59, 'pine_board') if False else None
    # the tower that was only a drawing
    x, z = 126, 42; g.tube(x, F, z, 6.4, 31, mix(('chalk_plaster', 5), ('calcite', 1)), inside='air'); g.disc(x, F, z, 6, 'moss_brick'); [g.ring(x, F + k, z, 6.8, 'pine_heartwood') for k in (10, 20, 30)]; [g.box(round(x + math.cos(a) * 6), F + k, round(z + math.sin(a) * 6), round(x + math.cos(a) * 6), F + k + 2, round(z + math.sin(a) * 6), 'skylight') for k in (4, 14, 24) for a in np.arange(0, 6.2, 1.57)]; g.arch(x, F + 1, z + 6, 3, 4, 'pine_heartwood', 'south', 2, 'flat'); g.spiral(x, F, z, 4, 30, 'pine_board', 'pine_heartwood'); g.ring(x, F + 30, z, 5.5, 'pine_board', t=2)
    [g.box(round(x + math.cos(a) * 6), F + 31, round(z + math.sin(a) * 6), round(x + math.cos(a) * 6), F + 36, round(z + math.sin(a) * 6), 'pine_heartwood') for a in np.arange(0, 6.2, .785)]; g.cone(x, F + 37, z, 8, 9, 'shingle'); g.box(x, F + 46, z, x, F + 49, z, 'gold_block')
@grows('step_clock', (44, 50, 18, 62, 128, 34))
def _(g, G):
    F = G + 1; x, z = 53, 27; g.box(x - 5, G - 3, z - 5, x + 5, F, z + 5, 'moss_brick'); g.walls(x - 4, F, z - 4, x + 4, F + 44, z + 4, 'chalk_plaster'); g.box(x - 3, F + 1, z - 3, x + 3, F + 44, z + 3, 'air'); [g.box(x + a, F, z + b, x + a, F + 46, z + b, 'riveted_beam') for a in (-4, 4) for b in (-4, 4)]; [edges(g, x - 5, F + y, z - 5, x + 5, F + y, z + 5, 'patched_copper') for y in (12, 26, 45)]; g.walls(x - 4, F, z - 4, x + 4, F + 6, z + 4, 'moss_brick')
    for f, (a, b) in dict(n=(0, -5), s=(0, 5), w=(-5, 0), e=(5, 0)).items(): ax = 'z' if a == 0 else 'x'; [g.set(x + a + (i if ax == 'z' else 0), F + 36 + j, z + b + (i if ax == 'x' else 0), 'white_concrete' if math.hypot(i, j) < 3.4 else 'brass_trim') for i in range(-4, 5) for j in range(-4, 5) if math.hypot(i, j) < 4.5]; [g.set(x + a + (i if ax == 'z' else 0), F + 36 + j, z + b + (i if ax == 'x' else 0), 'black_concrete') for i, j in ((0, 0), (0, 1), (0, 2), (0, 3), (1, -1), (2, -2))]
    g.box(x + 4, F + 1, z - 1, x + 5, F + 3, z + 1, 'air'); g.where(x - 3, F + 31, z - 3, x + 3, F + 31, z + 3, lambda X, Y, Z: np.hypot(X - x, Z - z) > 0, 'pine_board'); g.spiral(x, F, z, 3, 31, 'pine_board', 'pine_heartwood'); [g.box(x + a, F + 47, z + b, x + a, F + 52, z + b, 'pine_heartwood') for a in (-4, 4) for b in (-4, 4)]; g.box(x - 4, F + 46, z - 4, x + 4, F + 46, z + 4, 'pine_board'); g.pyramid(x, F + 53, z, 6, 12, 'patched_copper'); g.sphere(x, F + 50, z, 1.7, 'brass_trim'); g.box(x, F + 65, z, x, F + 68, z, 'gold_block'); g.mark('point:clock', x + 2, F + 32, z)
@grows('step_avenue', (74, 52, 80, 102, 84, 153))
def _(g, G):
    g.box(85, G, 84, 91, G, 147, mix(('smooth_quartz', 3), ('calcite', 3), ('chalk_rock', 1))); [g.box(x, G, 84, x, G, 147, 'brass_trim') for x in (85, 91)]; y = G + 1; x, z = 88, 148
    for s in (-1, 1): g.box(88 + s * 11 - 1, y, z - 1, 88 + s * 11 + 1, y + 13, z + 1, 'quartz_pillar'); g.box(88 + s * 11 - 2, y - 2, z - 2, 88 + s * 11 + 2, y, z + 2, 'smooth_quartz')
    for a in range(0, 61): t = a / 60 * math.pi; g.box(round(88 + math.cos(t) * 11), round(y + 14 + math.sin(t) * 7), z - 1, round(88 + math.cos(t) * 11), round(y + 14 + math.sin(t) * 7), z + 1, 'smooth_quartz')
    g.sphere(88, y + 23, z, 1.8, 'gold_block'); g.mark('sign:MOSTLY FINISHED', 92, y, 147)
    for z in range(96, 142, 15): [(g.box(88 + s * 5, y, z, 88 + s * 5, y + 1, z, 'smooth_quartz'), g.set(88 + s * 5, y + 2, z, ('globe_sun', 'globe_road', 'globe_sleep', 'globe_bone', 'globe_moon', 'globe_peak', 'globe_home', 'big_pencil')[(z // 15 * 2 + (s > 0)) % 8])) for s in (-1, 1)]
@grows('step_table', (91, 50, 136, 116, 74, 150))
def _(g, G):
    H = home_height(); y = G + 1; footing(g, 93, 138, 113, 146, y, mix(('moss_brick', 3), ('pine_board', 1))); g.box(93, y + 1, 138, 113, y + 6, 146, 'air'); g.box(95, y + 1, 142, 111, y + 1, 142, 'pine_board_slab[type=top]'); [g.set(x, y + 1, z, f'pine_board_stairs[facing={f}]') for x in range(95, 112, 2) for z, f in ((141, 'north'), (143, 'south'))]; [g.set(x, y + 2, 142, m) for x, m in ((96, 'cake'), (99, 'two_cups'), (102, 'stew_pot'), (105, 'candle[candles=4,lit=true]'), (108, 'two_cups'), (110, 'flower_pot'))]; g.mark('point:long_table', 103, y + 1, 145)
    for i, c in enumerate(('orange', 'yellow', 'light_blue', 'white', 'cyan', 'red', 'magenta', 'purple', 'lime', 'green')): x, z = 94 + (i % 5) * 4 + 1, 138 if i < 5 else 146; g.box(x, y + 1, z, x, y + 4, z, 'pine_heartwood'); g.set(x, y + 5, z, 'glowstone'); g.set(x, y + 6, z, f'{c}_stained_glass'); [g.set(x + a, y + 5, z + b, f'{c}_stained_glass') for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]
@grows('step_hand', (52, 52, 112, 66, 80, 126))
def _(g, G):
    x, z = 59, 119; g.cyl(x, G - 1, z, 5, 3, 'moss_brick'); g.cyl(x, G + 2, z, 3.6, 2, 'smooth_quartz'); m = mix(('gold_block', 3), ('brass_trim', 4)); g.box(x - 2, G + 4, z - 1, x + 2, G + 7, z + 1, m); g.box(x - 3, G + 8, z - 2, x + 3, G + 13, z + 2, m); [g.box(x + 4, G + 8 + k * 2, z - 2, x + 4, G + 8 + k * 2, z + 2, m) or g.box(x - 3, G + 8, z + 3, x + 3, G + 12, z + 3, m) for k in range(3)]; g.box(x - 3, G + 14, z - 1, x - 1, G + 20, z + 1, m); g.mark('sign:TEN. SOMEBODY COUNTED', x, G + 1, z + 6)


_height = []
def home_height():
    if not _height: _height.append(isle(Grid((176, 112, 176), (88, 56, 80)), 88, 56, 80, 82, 79, 46, 'grass_block', 'dirt', ROCK, 4, 4, 58))
    return _height[0]


# --- the Blank Sheet: ground that belongs to whoever puts a stake in it ------------------------------------------------
@build('sheet', (112, 90, 112), base=(56, 34, 56))
def sheet(g):
    G = 34; H = isle(g, 56, G - 2, 56, 46, 46, 28, 'chalk_rock', 'chalk_rock', ROCK, 14, rough=.2); crumbs(g, 56, G, 56, 46, ROCK, 'paper_turf', 12, 3); X, Z = mesh(g)
    # the paper, with a corner that will not lie flat
    curl = np.clip((X - Z * 1 + 0) * 0 + (X + (111 - Z)) - 176, 0, 30); top = G + np.rint(np.where(curl > 0, (curl / 5) ** 1.9, 0)).astype(int); inside = (X >= 10) & (X <= 101) & (Z >= 10) & (Z <= 101)
    g.where(8, G - 1, 8, 103, G + 34, 103, lambda x, Y, z: inside[x, z] & (Y <= top[x, z]) & (Y >= top[x, z] - 1), 'ruled_paper'); g.where(8, G, 8, 103, G + 34, 103, lambda x, Y, z: inside[x, z] & (Y == top[x, z]) & ((x == 16) | (z % 25 == 11)), 'blueprint_tile')
    loop(g, 82, G, 82, 9, 9, 'brown_terracotta'); loop(g, 82, G, 82, 10, 10, 'brown_concrete')
    n = 0
    for a in range(3):
        for b in range(3):
            x, z = 27 + a * 25, 32 + b * 25
            if (a, b) == (2, 2) or (a, b) == (2, 0): continue
            edges(g, x - 10, G, z - 10, x + 10, G, z + 10, 'chalk_step'); g.floor(x - 9, G, z - 9, x + 9, z + 9, 'grass_block'); g.box(x - 9, G - 3, z - 9, x + 9, G - 1, z + 9, 'dirt'); g.set(x, G + 1, z + 11, 'plot_post[facing=south]'); g.mark(f'point:plot_{3 + n}', x, G + 1, z); [g.set(x + i, G + 1, z + j, 'paper_lamp') for i in (-10, 10) for j in (-10, 10)]; n += 1
    # what somebody left lying on it
    g.line((6, G + 3, 104), (96, G + 3, 106), mix(('yellow_concrete', 5), ('yellow_terracotta', 1)), r=2.6); g.line((96, G + 3, 106), (102, G + 3, 106), 'pine_board', r=1.9); g.line((102, G + 3, 106), (105, G + 3, 106), 'black_concrete', r=.8); g.line((2, G + 3, 104), (6, G + 3, 104), 'pink_wool', r=2.6)
    g.cyl(80, G + 1, 80, 8, 20, 'black_stained_glass', t=1); g.cyl(80, G + 1, 80, 7, 13, 'black_concrete'); g.ring(80, G + 21, 80, 6, 'gold_block', t=2); g.disc(80, G + 14, 80, 7, 'pine_board'); g.arch(80, G + 1, 88, 3, 4, 'gold_block', 'south', 2, 'flat'); g.box(78, G + 1, 74, 82, G + 13, 87, 'air'); g.spiral(80, G, 79, 3, 14, 'pine_board', 'pine_heartwood'); g.rail(73, G + 1, 73, 87, G + 14, 87, 'oak_fence', 'pine_board', 'pine_board'); g.disc(80, G, 80, 6, 'pine_board'); g.mark('point:inkwell', 84, G + 15, 80); g.mark('chest:drawer', 76, G + 15, 80); g.line((83, G + 12, 83), (97, G + 48, 90), 'white_wool', r=1.1); [g.line((90 + k * .36, G + 28 + k * .9, 86.5 + k * .17), (90 + k * .36 - 7 + k * .2, G + 32 + k * .9, 86.5 + k * .17), 'white_wool') for k in range(0, 20)]
    for k in range(0, 60): g.box(4 + k, G + 1, 6, 4 + k, G + 1, 9, 'black_concrete' if k % 5 == 0 else 'painted_steel')
    g.mark('sign:SEVEN TIMES NOTHING. HELP YOURSELF', 56, G + 1, 100); g.mark('npc:margin', 53, G + 1, 98); g.mark('point:sheet_gate', 56, G + 1, 103); [g.lamp_post(x, G + 1, 99, 4, 'riveted_beam') for x in (50, 62)]


# --- a room for everybody. Workshop hangs one up for each player and lets it grow --------------------------------------
def room(g, n):
    c, G = 26, 30; r = (12, 15, 18, 21, 24)[n]; H = isle(g, c, G, c, r, r, 9 + n * 2, 'grass_block', 'dirt', ROCK, 3, rough=.16); wall, roof, frame = 'chalk_plaster', 'shingle', 'pine_heartwood'
    w = (5, 6, 7, 8, 8)[n]; x0, x1, z0, z1 = c - w, c + w, c - w, c + w - 2; h = 5; levels = 2 if n >= 2 else 1
    g.box(x0, G - 1, z0, x1, G, z1, 'moss_brick'); g.box(x0 + 1, G, z0 + 1, x1 - 1, G, z1 - 1, 'pine_board')
    for l in range(levels):
        y = G + 1 + l * h; g.walls(x0, y, z0, x1, y + h - 1, z1, wall); g.box(x0 + 1, y, z0 + 1, x1 - 1, y + h - 2, z1 - 1, 'air'); g.box(x0, y + h - 1, z0, x1, y + h - 1, z1, 'pine_board'); [g.box(x, y, z, x, y + h - 1, z, frame) for x in (x0, x1) for z in (z0, z1)]; [g.window(c + a, y + 1, z1, 1, 2, 'south', 'skylight', frame) for a in (-3, 3)]; [g.window(x, y + 1, c - 1, 3, 2, f, 'skylight', frame) for x, f in ((x0, 'west'), (x1, 'east'))]
    top = G + 1 + levels * h; g.gable(x0, top, z0, x1, z1, roof, 'x', 1, 1, wall=wall); g.box(x0 + 2, top, z0 + 2, x0 + 3, top + w + 3, z0 + 3, 'bricks'); g.set(x0 + 2, top + w + 4, z0 + 2, 'campfire[lit=true]')
    g.box(c, G + 1, z1, c, G + 3, z1, 'air'); g.box(c - 1, G, z1 + 1, c + 1, G, c + r - 4, mix(('gravel', 2), ('moss_brick', 1))); g.hanging_lamp(c, G + h - 1, c - 1, 1); g.set(x0 + 1, G + 1, c - 2, 'name_door[facing=east]'); g.set(x1 - 1, G + 1, z0 + 1, 'room_table[facing=west]'); g.mark('point:room_in', x0 + 3, G + 1, c - 2)
    if n == 0: g.bed(c + 2, G + 1, z0 + 2, 'south', 'light_blue', 'spruce'); g.set(c - 1, G + 1, z0 + 1, 'chest[facing=south]'); g.set(c, G + 1, z0 + 1, 'crafting_table')
    if levels > 1: g.box(x1 - 2, G + h, z1 - 4, x1 - 1, G + h, z1 - 1, 'air'); g.stairs(x1 - 1, G + 1, z1 - 1, h, 'pine_board', 'north', 1); g.hanging_lamp(c, G + 2 * h - 1, c - 1, 1); g.box(c - 2, G + h, z1 + 1, c + 2, G + h, z1 + 3, 'pine_board'); g.railing([(c - 2, G + h + 1, z1 + 1), (c - 2, G + h + 1, z1 + 3), (c + 2, G + h + 1, z1 + 3), (c + 2, G + h + 1, z1 + 1)], 'oak_fence'); g.box(c, G + h + 1, z1, c, G + h + 2, z1, 'air')
    if n >= 1: [g.set(c + s * (3 + i), G + 1, z1 + 4, 'garden_bed') for s in (-1, 1) for i in range(0, 5, 2) if H[c + s * (3 + i), z1 + 4] > 0]; g.lamp_post(c + 2, G + 1, z1 + 3, 3, 'riveted_beam')
    if n >= 3: g.tower(x0 - 3, G, z0 - 0, 3, 17, 'chalk_plaster', roof='patched_copper', trim='pine_heartwood', floor='pine_board') if False else (g.tube(x1 + 4, G + 1, z0 + 3, 4, 16, wall), g.spiral(x1 + 4, G, z0 + 3, 3, 13, 'pine_board', frame), g.box(x1, G + 1, z0 + 3, x1 + 1, G + 2, z0 + 3, 'air'), g.disc(x1 + 4, G, z0 + 3, 3.6, 'pine_board'), g.cone(x1 + 4, G + 17, z0 + 3, 5.6, 7, 'patched_copper'), [g.box(x1 + 4 + a, G + 13, z0 + 3 + b, x1 + 4 + a, G + 15, z0 + 3 + b, 'skylight') for a, b in ((4, 0), (0, 4), (0, -4), (-4, 0))])
    if n >= 4: g.disc(c - 13, G, c + 14, 5, 'moss_brick'); g.disc(c - 13, G - 1, c + 14, 4, 'sea_lantern'); g.disc(c - 13, G, c + 14, 4, 'water'); [g.box(c + 10 + a, G + 1, c + 10 + b, c + 10 + a, G + 4, c + 10 + b, frame) for a in (0, 6) for b in (0, 6)]; g.pyramid(c + 13, G + 5, c + 13, 4, 4, 'shingle'); g.floor(c + 10, G, c + 10, c + 16, c + 16, 'pine_board'); g.set(c + 13, G + 1, c + 13, 'bath_tub')
    g.tree(c - r + 4, G + 1, c + 4, 'cherry', 6) if n >= 1 else pine(g, c - 8, G + 1, c + 4, 5) if H[c - 8, c + 4] > 0 else None
    # the hook it hangs from
    g.box(c, top + w + 1, c - 1, c, 78, c - 1, 'chain'); g.ring(c, 80, c - 1, 2.4, 'painted_steel', axis='z'); g.box(c, 83, c - 1, c, 86, c - 1, 'painted_steel')


for n_ in range(5):
    @build(f'room_{n_}', (53, 88, 53), base=(26, 30, 26))
    def _(g, n=n_): room(g, n)


# --- blueprints: small buildings one can carry in a pocket ------------------------------------------------------------
@prefab('plan_shed', (9, 9, 8))
def _(g): g.house(1, 0, 1, 7, 5, 3, wall='pine_board', frame='pine_heartwood', roof='shingle', base='moss_brick', floor='pine_board', door='south', smoke=False)
@prefab('plan_well', (7, 9, 7))
def _(g): g.cyl(3, 0, 3, 2.6, 2, 'moss_brick'); g.disc(3, 1, 3, 1.4, 'water'); g.disc(3, 0, 3, 2.6, 'moss_brick'); [g.box(x, 2, 3, x, 4, 3, 'pine_heartwood') for x in (1, 5)]; g.box(1, 5, 3, 5, 5, 3, 'pine_heartwood[axis=x]'); g.gable(0, 6, 1, 6, 5, 'shingle', 'x', 1, 0); g.box(3, 3, 3, 3, 4, 3, 'chain')
@prefab('plan_stall', (7, 7, 7))
def _(g): g.market_stall(3, 1, 3, 'south', ('light_blue', 'white'))
@prefab('plan_pergola', (11, 8, 7))
def _(g):
    [g.box(x, 1, z, x, 4, z, 'pine_heartwood') for x in (1, 5, 9) for z in (1, 5)]; [g.box(0, 5, z, 10, 5, z, 'pine_heartwood[axis=x]') for z in (1, 5)]; [g.box(x, 6, 0, x, 6, 6, 'pine_board_slab[type=bottom]') for x in range(0, 11, 2)]; [g._cloud(x, 6, z, 1.6, 'flowering_azalea_leaves[persistent=true]') for x, z in ((2, 1), (7, 5), (9, 2))]; g.set(5, 4, 3, 'lantern[hanging=true]'); g.box(5, 5, 3, 5, 5, 3, 'pine_heartwood[axis=x]'); g.floor(1, 0, 1, 9, 5, 'moss_brick')
@prefab('plan_watch', (11, 24, 11))
def _(g): g.tower(5, 0, 5, 4, 14, 'chalk_plaster', roof='shingle', trim='pine_heartwood', floor='pine_board')
@prefab('plan_fountain', (11, 9, 11))
def _(g): g.fountain(5, 1, 5, 4, 'moss_brick'); g.disc(5, 0, 5, 5, 'moss_brick')


# --- more things that drift about -------------------------------------------------------------------------------------
@build('teapot_house', (35, 48, 31), base=(17, 20, 15))
def _(g):
    """A teapot that somebody moved into, and what is under the saucer."""
    G = 20; H = isle(g, 17, G, 15, 14, 13, 13, 'grass_block', 'dirt', ROCK, 5, rough=.2); oval(g, 16, G + 7, 15, 8, 7.5, 8, mix(('light_blue_terracotta', 5), ('white_terracotta', 1)), hollow=1.3); g.where(9, G + 1, 8, 23, G + 13, 22, lambda X, Y, Z: ((X - 16) / 6.6) ** 2 + ((Y - G - 7) / 6.2) ** 2 + ((Z - 15) / 6.6) ** 2 < 1, 'air'); g.disc(16, G + 2, 15, 5, 'pine_board'); g.ring(16, G + 14, 15, 3.4, 'gold_block'); g.disc(16, G + 15, 15, 3, 'light_blue_terracotta'); g.sphere(16, G + 17, 15, 1.4, 'gold_block')
    g.line((24, G + 5, 15), (30, G + 13, 15), 'light_blue_terracotta', r=1.6); g.set(31, G + 15, 15, 'campfire[lit=true]'); [g.line(a, b, 'gold_block', r=.8) for a, b in (((8, G + 11, 15), (3, G + 9, 15)), ((3, G + 9, 15), (3, G + 5, 15)), ((3, G + 5, 15), (9, G + 3, 15)))]; g.box(15, G + 3, 21, 17, G + 5, 24, 'air'); g.stairs(16, G + 1, 26, 2, 'pine_board', 'north', 3); g.box(15, G + 2, 22, 17, G + 2, 24, 'pine_board'); g.hanging_lamp(16, G + 13, 15, 3); g.set(12, G + 3, 14, 'stew_pot'); g.bed(19, G + 3, 12, 'south', 'white', 'spruce'); g.mark('sign:STEEPING. BACK IN FOUR MINUTES', 20, G + 1, 25)
    C = G - 9; g.box(8, C, 7, 24, C + 6, 23, 'moss_brick'); g.box(9, C + 1, 8, 15, C + 5, 14, 'air'); g.box(9, C + 1, 16, 15, C + 5, 22, 'air'); g.box(17, C + 1, 8, 23, C + 5, 22, 'air'); g.box(12, C + 1, 15, 12, C + 3, 15, 'air'); g.box(16, C + 1, 19, 16, C + 3, 19, 'air'); g.box(12, C + 1, 10, 12, G + 2, 10, 'rope_ladder[facing=south]'); g.box(12, C + 1, 9, 12, G + 1, 9, 'moss_brick'); g.set(12, G + 2, 9, 'pine_board'); g.box(12, G + 3, 10, 12, G + 4, 10, 'air'); [g.set(x, C + 4, z, 'lantern[hanging=true]') for x, z in ((12, 12), (12, 20), (20, 12), (20, 19))]; g.mark('mob:gluepot:1', 12, C + 1, 19); g.mark('mob:trestle:1', 20, C + 1, 11); g.mark('chest:saucer', 21, C + 1, 20); g.crates(9, C + 1, 21, 3)
@build('drawer_tower', (25, 56, 25), base=(12, 20, 12))
def _(g):
    """A chest of drawers as high as a church. The drawers are the stairs."""
    G = 20; H = isle(g, 12, G, 12, 11, 11, 12, 'sawdust', 'pine_heartwood', ROCK, 8, rough=.2); g.hollow(6, G + 1, 6, 18, G + 26, 18, 'pine_board', roof='pine_board', floor='pine_board'); edges(g, 6, G + 1, 6, 18, G + 26, 18, 'pine_heartwood'); [edges(g, 6, G + y, 6, 18, G + y, 18, 'pine_heartwood') for y in (9, 18)]; [g.floor(7, G + y, 7, 17, 17, 'pine_board') for y in (9, 18)]; g.box(4, G + 27, 4, 20, G + 27, 20, 'pine_heartwood')
    for k in range(13): f = k % 4; x, z = ((8 + (k * 3) % 8, 19), (19, 15 - (k * 3) % 8), (16 - (k * 3) % 8, 5), (5, 9 + (k * 3) % 8))[f]; y = G + 2 + k * 2; g.box(x - (f % 2 == 0), y, z - (f % 2), x + (f % 2 == 0), y, z + (f % 2), 'drawers'); g.set(x, y + 1, z, 'air')
    [g.box(x, G + y + 1, 7, x, G + y + 9, 7, 'ladder[facing=south]') for x, y in ((8, 0), (16, 9))]; g.box(8, G + 9, 7, 8, G + 9, 7, 'ladder[facing=south]'); g.box(16, G + 18, 7, 16, G + 18, 7, 'ladder[facing=south]'); g.box(11, G + 2, 18, 13, G + 4, 18, 'air'); [g.hanging_lamp(12, G + y, 12, 1) for y in (8, 17, 25)]; g.mark('mob:thumbnail:1', 12, G + 2, 12); g.mark('mob:kiln_mite:1', 12, G + 10, 12); g.mark('mob:trestle:1', 12, G + 19, 12); g.mark('chest:tall_drawer', 15, G + 19, 15); g.mark('chest:drawer', 9, G + 10, 15); g.sphere(12, G + 31, 12, 3, 'light_blue_stained_glass'); g.disc(12, G + 28, 12, 2, 'dark_oak_planks'); g.set(16, G + 28, 16, 'big_pencil'); g.mark('sign:SOCKS (LEFT)', 14, G + 1, 20)
@build('paint_tube', (43, 40, 25), base=(21, 18, 12))
def _(g):
    """Somebody stepped on it."""
    G = 18; H = isle(g, 21, G, 12, 19, 11, 12, 'paper_turf', 'chalk_rock', 'chalk_rock', 11, rough=.2); oval(g, 14, G + 6, 12, 12, 6.4, 7, 'light_gray_concrete', hollow=1.2); oval(g, 14, G + 6, 12, 10.6, 5.2, 5.6, 'air'); g.where(4, G + 1, 6, 25, G + 2, 18, lambda X, Y, Z: ((X - 14) / 11) ** 2 + ((Z - 12) / 6) ** 2 < 1, 'light_gray_concrete'); g.where(8, G + 1, 4, 19, G + 13, 20, lambda X, Y, Z: ((X - 14) / 12) ** 2 + ((Y - G - 6) / 6.4) ** 2 + ((Z - 12) / 7) ** 2 <= 1, mix(('red_concrete', 1), ('red_concrete', 5))) if False else None; [g.box(x, G + 3, 12, x, G + 7, 12, None) for x in ()]
    g.cyl(27, G + 6, 12, 0, 1, None) if False else None; g.line((25, G + 6, 12), (28, G + 6, 12), 'red_concrete', r=2.4); g.path([(29, G, 12), (34, G, 14), (37, G, 11)], 'red_concrete', 5); g.sphere(31, G + 1, 12, 3, 'red_concrete'); g.sphere(35, G + 1, 13, 2.4, 'red_concrete'); g.box(22, G + 2, 11, 30, G + 2, 13, 'red_concrete'); g.box(22, G + 3, 11, 33, G + 5, 13, 'air'); [g.box(x, G + 1, 11, x, G + 1 + h, 13, 'red_concrete') for x, h in ((34, 0), (33, 1), (32, 1), (31, 1), (30, 1))]; g.box(34, G + 2, 11, 37, G + 5, 13, 'air'); g.box(35, G + 1, 11, 37, G + 1, 13, 'air')
    [g.box(x, G + 3, 7, x, G + 11, 17, 'light_gray_concrete') if False else g.where(x, G + 3, 6, x, G + 12, 18, lambda X, Y, Z: ((X - 14) / 12) ** 2 + ((Y - G - 6) / 6.4) ** 2 + ((Z - 12) / 7) ** 2 < .92, m) for x, m in ((18, 'orange_concrete'), (11, 'yellow_concrete'))]; [g.box(x, G + 3, z, x, G + 5, z + 1, 'air') for x, z in ((18, 11), (11, 13))]; [g.set(x, G + 9, 12, 'lantern[hanging=true]') for x in (21, 14, 7)]; [g.set(x, G + 10, 12, 'chain') for x in (14,)]; g.mark('mob:thumbnail:1', 21, G + 3, 12); g.mark('mob:snapline:1', 14, G + 3, 12); g.mark('chest:paint', 6, G + 3, 12); g.mark('sign:CADMIUM, ROUGHLY', 36, G + 1, 8)
@build('ship_in_bottle', (41, 34, 21), base=(20, 14, 10))
def _(g):
    G = 14; H = isle(g, 20, G, 10, 17, 9, 10, mix(('sand', 4), ('moss_block', 1)), 'sandstone', ROCK, 4, rough=.2)
    oval(g, 18, G + 8, 10, 15, 7.4, 7.4, 'light_blue_stained_glass', hollow=1.1); g.tube(34, G + 8, 10, 0, 1, 'glass') if False else None; g.line((32, G + 8, 10), (37, G + 8, 10), 'light_blue_stained_glass', r=2); g.sphere(39, G + 8, 10, 1.8, 'pine_heartwood')
    for k in range(-7, 8): w = max(0, round(3 * math.cos(k / 8 * math.pi / 2))); g.box(17 + k, G + 5, 10 - w, 17 + k, G + 5, 10 + w, 'pine_board'); [g.set(17 + k, G + 6, 10 + s * w, 'dark_oak_planks') for s in (-1, 1)]
    g.box(17, G + 6, 10, 17, G + 13, 10, 'pine_heartwood'); [g.box(18, G + 8 + j, 10, 22 - j // 2, G + 8 + j, 10, 'white_wool') for j in range(5)]; g.box(16, G + 2, 3, 18, G + 6, 5, 'air'); g.box(15, G + 1, 1, 19, G + 1, 5, 'sand'); g.box(15, G + 1, 0, 19, G + 1, 1, 'sand'); [g.box(16, G + 1 + k, 3 + k, 18, G + 1 + k, 3 + k, 'pine_board') for k in range(1, 5)]; [g.box(16, G + 2 + k, 3 + k, 18, G + 4 + k, 3 + k, 'air') for k in range(0, 5)]; g.box(13, G + 6, 9, 13, G + 6, 11, 'air') if False else None; g.mark('chest:traveller', 13, G + 6, 10); g.mark('sign:NOBODY ASKED THE SHIP', 20, G + 1, 19)
@build('giant_chair', (21, 46, 21), base=(10, 14, 10))
def _(g):
    G = 14; isle(g, 10, G, 10, 9, 9, 9, 'grass_block', 'dirt', ROCK, 6, rough=.2); [g.box(x, G - 2, z, x + 1, G + 10, z + 1, 'dark_oak_wood') for x in (4, 15) for z in (4, 15)]; g.box(3, G + 11, 3, 17, G + 12, 17, 'dark_oak_planks'); g.box(4, G + 13, 4, 16, G + 13, 16, 'red_wool'); [g.box(x, G + 13, 3, x + 1, G + 28, 4, 'dark_oak_wood') for x in (3, 16)]; [g.box(3, G + y, 3, 17, G + y + 1, 3, 'dark_oak_planks') for y in (18, 23, 28)]; g.ladder(10, G + 1, 18, 13, 'south', 'rope_ladder'); g.box(10, G + 1, 17, 10, G + 10, 17, 'dark_oak_planks'); g.set(10, G + 13, 18, 'air'); g.mark('chest:attic', 12, G + 14, 6); g.mark('sign:MIND THE GAP. IT IS MOST OF IT', 14, G + 1, 17); g.set(6, G + 14, 6, 'floor_lamp')
@build('spoon_grave', (15, 14, 13), base=(7, 6, 6))
def _(g): G = 6; H = isle(g, 7, G, 6, 6, 5.6, 5, 'grass_block', 'dirt', ROCK, 2, rough=.2); g.box(6, G + 1, 4, 8, G + 3, 4, 'moss_brick'); g.set(7, G + 4, 4, 'moss_brick_slab[type=bottom]'); g.box(6, G, 5, 8, G, 8, 'coarse_dirt'); g.set(7, G + 1, 8, 'evening_bell'); g.set(5, G + 1, 7, 'candle[candles=2,lit=true]'); g.mark('sign:HERE LIES A SPOON. IT STIRRED MANY', 9, G + 1, 7); g.tree(3, G + 1, 4, 'willow', 5)
@build('sock_line', (33, 22, 13), base=(16, 8, 6))
def _(g):
    G = 8
    for x in (5, 27): isle(g, x, G, 6, 4.6, 4.6, 6, 'grass_block', 'dirt', ROCK, x, rough=.2); g.box(x, G + 1, 6, x, G + 10, 6, 'pine_heartwood')
    g.box(5, G + 10, 6, 27, G + 10, 6, 'chain[axis=x]'); [(g.box(x, G + 5, 6, x + 1, G + 9, 6, f'{c}_wool'), g.box(x + 2, G + 5, 6, x + 3, G + 6, 6, f'{c}_wool')) for x, c in ((8, 'red'), (13, 'white'), (18, 'yellow'), (22, 'light_blue'))]; g.mark('sign:ONE OF EACH', 5, G + 1, 9); g.mark('chest:parts', 27, G + 1, 8); g.mark('mob:washing_line:1', 6, G + 1, 4)


# --- where it all is --------------------------------------------------------------------------------------------------
site('home', 'The Workshop', 0, 0, y=100, pad=0, icon='house', safe=True, known=True)
for i, k in enumerate(('wet', 'cold', 'road', 'night', 'bone', 'tide', 'proof')):
    site(f'isle_{k}', ISLES[k][0], 204 if k != 'cold' else 214, (140, 10, 55, 280, 235, 325, 187)[i], y=100 + (2, 6, -3, 8, -6, 12, -2)[i], pad=0, icon='tree', hint=ISLES[k][4], known=k == 'wet')
site('yard', "Nearly's Yard", 200, 97, y=97, pad=0, icon='skull', hint='Large footprints, one deep, one shallow')
site('shelf', 'The Model Shelf', 330, 180, y=108, pad=6, icon='tower', hint='Small worlds, and one wrapped in paper')
site('scaffold', 'The Underside', 330, 250, y=84, pad=6, icon='cave', hint='Mind your head. Or your feet')
site('kiln', 'The Overdone Kiln', 340, 70, y=104, pad=6, icon='fire', hint='Five chimneys, and all of them smoke')
site('easel', 'Wet Paint', 340, 330, y=100, pad=10, icon='tower', hint='A picture as big as a barn')
for b, every, chance, z in (('half_bridge', 11, .5, None), ('scrap_raft', 13, .5, None), ('adrift_table', 14, .5, ['paper_edge', 'offcuts']), ('kite_mast', 15, .5, None), ('cottage', 14, .5, ['mossback', 'offcuts', 'ropeworks']), ('parts_crates', 10, .6, None)): repeat(b, every, z, chance)
site('sheet', 'The Blank Sheet', 330, 122, y=101, pad=4, icon='house', hint='Seven times nothing. Help yourself', safe=True)
for b, every, chance in (('teapot_house', 13, .5), ('drawer_tower', 14, .5), ('paint_tube', 14, .5), ('ship_in_bottle', 12, .5), ('giant_chair', 13, .5), ('spoon_grave', 11, .5), ('sock_line', 11, .5)): repeat(b, every, None, chance)
