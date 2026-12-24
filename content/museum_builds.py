"""The buildings. The Rotunda is a clock: twelve bays inside, twelve towers outside that grow hour by hour, and at twelve the marble turns into paper."""
import math
import numpy as np
from wk import *
from wk import cur

MEANT = [('*', None, 'hangs:chain', 'ropes drawn aslant'), ('*', None, 'loose:leaves', 'a branch of a tree'), ('*', None, 'loose:blank_paper', 'marble that turns into paper'),
         ('*', None, 'loose:light_blue_stained_glass', 'clouds'), ('*', None, 'loose:light_gray_stained_glass', 'smoke'), ('*', None, 'loose:light_gray_wool', 'clouds'), ('*', None, 'loose:white_wool', 'clouds, flour, a kite'),
         ('rotunda', None, 'loose:bone_block', 'the great skeleton'), ('rotunda', None, 'loose:smooth_quartz', 'the great skeleton'), ('rotunda', None, 'loose:ochre_froglight', 'the moon in a glass case'),
         ('rotunda', (-1, -40, -9, 9, -20, 9), 'table', 'steps of the free stair'), ('rotunda', (-28, 21, 28, -14, 23, 42), 'edge', 'the cap of a glass wall, behind the railing'),
         ('*', None, 'hangs:flower_pot', 'a pan on its hook'), ('bay7_share', None, 'hangs:tripwire_hook', 'the hook at the end of a chain'), ('ferry_1', None, 'loose:oak_wood', 'branches of a drifting tree'), ('ferry_3', None, 'loose:oak_log', 'a drifting tree'), ('bay4_before', None, 'loose:cobblestone', 'a stone of the low gravity'),
         ('sc_ferry', None, 'loose', 'a scene painted in the air')]

CX, CZ, G = 75, 96, 40          # middle of the Rotunda in its grid, and its floor
RSIZE, RBASE = (151, 182, 172), (CX, G, CZ)
COP, COPS = 'waxed_oxidized_cut_copper', 'waxed_oxidized_cut_copper_slab[type=bottom]'
LINES = {7: 'waxed_copper_block', 8: 'waxed_cut_copper', 9: 'waxed_chiseled_copper', 10: 'gold_block', 11: 'raw_gold_block', 2: 'waxed_exposed_chiseled_copper', 3: 'honeycomb_block', 4: 'waxed_exposed_copper', 5: 'waxed_exposed_cut_copper'}
WORLDS = {7: 'buried_sun', 8: 'last_migration', 9: 'sleeping_kingdom', 10: 'workshop', 11: 'false_heaven', 2: 'museum', 3: 'bone_orchard', 4: 'borrowed_moon', 5: 'seventh_expedition'}
TURNS = {11: 0, 1: 0, 2: 1, 3: 1, 4: 1, 5: 2, 7: 2, 8: 3, 9: 3, 10: 3}
rnd = lambda X, Y, Z: np.abs(np.sin(X * 12.9898 + Y * 78.233 + Z * 37.719) * 43758.5453) % 1
def pol(k, r): a = math.radians(k * 30); return CX + r * math.sin(a), CZ - r * math.cos(a)
def bay_mid(k): x, z = pol(k, 42); return round(x), round(z)
def overlay(x, y, z): """base of a small build that lies over the Rotunda with its corner at x, y, z"""; return (CX - x, G - y, CZ - z)


# ======================================================================================================================
# The bays. A stage is 13 wide, 11 high, 13 deep, seen from the south (z=12). z=0 is the painted back wall.
# ======================================================================================================================
def hoop(g, x, y, z, r, gap=False):
    g.ring(x, y, z, r, 'brass', axis='z')
    if gap: g.box(x, y + r - 1, z, x + r, y + r, z, 'air')
def stage(g, wall, floor, st=None, light=13):
    g.box(0, 0, 0, 12, 10, 12, 'air'); g.box(0, 0, 0, 12, 0, 12, floor); g.box(0, 1, 0, 12, 10, 0, wall)
    if st == 'keep': hoop(g, 6, 7, 0, 2)
    if st == 'free': hoop(g, 6, 7, 0, 2, gap=True)
    if st == 'share': hoop(g, 5, 7, 0, 2); hoop(g, 8, 7, 0, 2)
    for x, z in ((2, 10), (10, 10), (6, 5)): g.light(x, 9, z, light)
def tomb(g, x, z, text=False): g.set(x, 1, z, 'mossy_stone_brick_wall' if text else 'stone_brick_wall'); g.set(x, 2, z, 'stone_brick_slab[type=bottom]')
def lump(g):
    """Not yet uncovered: a dust sheet over something."""
    stage(g, 'gallery_panel', 'parquet'); h = lambda X, Z: 5.4 - ((X - 6) / 2.6) ** 2 - ((Z - 5) / 2.2) ** 2 + 1.2 * np.sin(X * 1.7) * np.cos(Z * 1.3)
    g.where(1, 1, 1, 11, 8, 10, lambda X, Y, Z: Y <= h(X, Z), 'dust_sheet'); g.box(2, 1, 9, 10, 1, 9, 'rope_barrier')

def bay7(g, st):
    stage(g, 'blackstone' if st != 'free' else 'packed_ice', 'polished_blackstone' if st != 'free' else 'snow_block', st, 8 if not st else 13)
    for i, r in enumerate((5.4, 5.4, 5.4)):
        y = 1 + i * 3; g.cyl(6, y, 5, r, 1, 'mud_bricks', t=2); g.where(0, y, 7, 12, y, 12, lambda X, Y, Z: True, 'air')
        for a in range(-150, -20, 26):
            x, z = 6 + round(4.6 * math.cos(math.radians(a))), 5 + round(4.6 * math.sin(math.radians(a)))
            if z > 0: g.set(x, y + 1, z, {None: 'light_blue_carpet', 'keep': 'lantern', 'free': 'snow[layers=3]', 'share': 'lantern'}[st])
    g.box(6, 8, 5, 6, 10, 5, 'chain')
    if st == 'keep': g.sphere(6, 6, 5, 1.6, 'shroomlight'); g.walls(1, 1, 9, 11, 1, 9, 'marble'); g.box(1, 2, 9, 11, 5, 9, 'skylight')
    elif st == 'free': g.box(4, 1, 3, 8, 4, 3, 'mud_bricks'); g.set(6, 3, 3, 'ochre_froglight'); g.set(6, 2, 4, 'spruce_fence'); g.set(6, 3, 4, 'brown_wool'); g.box(1, 1, 10, 11, 1, 10, 'snow[layers=2]')
    elif st == 'share': g.set(6, 7, 5, 'tripwire_hook[facing=south]'); g.box(2, 1, 10, 4, 3, 10, 'spruce_planks'); g.set(3, 2, 11, 'spruce_wall_sign[facing=south]'); g.set(2, 2, 11, 'spruce_wall_sign[facing=south]'); g.set(4, 2, 11, 'spruce_wall_sign[facing=south]'); g.box(8, 1, 10, 10, 1, 10, 'coal_block')
    else: g.set(6, 7, 5, 'redstone_lamp'); g.box(1, 1, 10, 11, 1, 10, 'snow'); g.set(3, 1, 11, 'brown_carpet'); g.set(9, 1, 11, 'gray_carpet')
def bay8(g, st):
    stage(g, 'blue_concrete' if st != 'free' else 'light_blue_concrete', 'grass_block' if st else 'coarse_dirt', st, 7 if not st else 11)
    n = {None: 8, 'keep': 5}.get(st, 0); g.ring(6, 0, 6, 5, 'dirt_path', t=2)
    for i in range(n):
        a = math.radians(i * 45 + 20); x, z = 6 + round(4.3 * math.cos(a)), 6 + round(4.3 * math.sin(a))
        if z > 0: g.set(x, 1, z, 'dark_oak_fence'); g.set(x, 2, z, 'lantern' if i < n - 1 or st else 'dark_oak_fence')
    if st == 'free':
        g.box(6, 1, 5, 6, 5, 5, 'oak_fence')
        for y, x0, x1 in ((5, 6, 9), (4, 3, 6), (3, 6, 10)): g.box(x0, y, 5, x1, y, 5, 'oak_planks')
        g.set(6, 6, 5, 'lantern')
    if st == 'share':
        g.box(0, 0, 5, 12, 0, 7, 'dirt_path'); g.box(5, 0, 1, 7, 0, 12, 'dirt_path')
        for x, c in ((1, 'red'), (8, 'yellow')): g.box(x, 1, 2, x + 3, 1, 4, 'spruce_planks'); g.box(x, 2, 2, x + 3, 3, 4, f'{c}_wool'); g.box(x, 4, 3, x + 3, 4, 3, f'{c}_wool')
        g.set(4, 1, 8, 'lectern[facing=south]'); g.set(8, 1, 8, 'lectern[facing=south]'); g.lamp_post(6, 1, 6, 3)
def bay9(g, st):
    if not st:
        stage(g, 'light_gray_concrete', 'grass_block', st, 10)
        for x in (1, 4, 8, 11):
            for z in (2, 7): g.bed(x, 1, z, 'south', 'light_blue', side=False)
        for x in (2, 5, 9): g.set(x, 1, 5, 'white_carpet'); g.set(x + 1, 1, 10, 'light_gray_carpet')
        return
    stage(g, {'keep': 'purple_terracotta', 'free': 'yellow_terracotta', 'share': 'white_terracotta'}[st], 'birch_planks', st)
    if st != 'share': g.bed(3, 1, 4, 'south', 'white' if st == 'free' else 'light_blue', side=True); g.window(9, 2, 0, 3, 4, 'south', 'skylight', 'marble', sill=False)
    if st == 'keep': g.chair(9, 1, 3, 'north', 'spruce'); g.set(10, 1, 2, 'candle[lit=true,candles=1]')
    if st == 'free': g.box(4, 1, 7, 6, 1, 9, 'white_carpet'); g.box(7, 0, 2, 11, 0, 7, 'stripped_birch_wood'); g.light(9, 3, 3, 15); g.set(4, 1, 6, 'white_carpet')
    if st == 'share': g.box(0, 1, 5, 12, 8, 5, 'white_terracotta'); g.arch(6, 1, 5, 3, 5, 'birch_planks'); g.set(6, 1, 5, 'lantern'); g.chair(4, 1, 8, 'east', 'birch'); g.chair(8, 1, 3, 'west', 'birch')
def bay10(g, st):
    stage(g, 'spruce_planks', 'oak_planks', st); g.box(2, 1, 4, 10, 1, 5, 'spruce_slab[type=top]'); g.box(2, 1, 4, 2, 1, 5, 'spruce_planks'); g.box(10, 1, 4, 10, 1, 5, 'spruce_planks')
    things = ('flower_pot', 'lantern', 'white_candle', 'decorated_pot', 'brewing_stand', 'flower_pot', 'end_rod')
    if st == 'keep': g.box(2, 2, 4, 10, 2, 5, 'dust_sheet'); g.box(2, 1, 6, 10, 1, 6, 'dust_sheet'); return
    if st == 'free':
        for i in range(5): g.set(5 + (i % 2) * 2, 1, 7 + i, 'white_carpet' if i % 2 else 'light_gray_carpet')
        return
    for i, t in enumerate(things): g.set(3 + i, 2, 4 + i % 2, t)
    for x in range(1, 12, 2): g.set(x, 4, 1, 'spruce_trapdoor[facing=south,half=top,open=false]'); g.set(x, 5, 1, things[x % 7])
    if not st: g.set(6, 1, 8, 'oak_stairs[facing=north]'); g.set(2, 1, 8, 'oak_slab[type=bottom]'); g.box(9, 1, 7, 9, 3, 7, 'oak_fence')
    else: g.crates(3, 1, 9, 6); g.crates(9, 1, 8, 5); g.set(6, 1, 9, 'white_carpet'); g.set(7, 1, 8, 'light_blue_carpet'); g.set(5, 1, 7, 'crafting_table')
def bay11(g, st):
    if not st: stage(g, 'marble', 'marble_floor', st, 6); g.box(3, 1, 2, 9, 6, 7, 'white_crate'); g.box(3, 1, 9, 9, 1, 9, 'rope_barrier'); g.set(6, 1, 9, 'air'); return
    stage(g, 'light_blue_concrete' if st == 'open' else 'white_concrete', 'marble_floor' if st != 'open' else 'moss_block', None if st == 'open' else st, 15)
    if st == 'open':
        g.garden(1, 0, 1, 11, 9, ('white_tulip', 'lily_of_the_valley', 'oxeye_daisy', 'short_grass'), 'moss_block'); g.tree(3, 1, 3, 'cherry', 6); g.box(8, 1, 5, 9, 1, 6, 'quartz_block'); g.set(8, 2, 5, 'red_concrete'); g.sphere(9, 6, 0, 2, 'ochre_froglight')
        for x in (1, 11): g.box(x, 1, 8, x, 4, 8, 'white_crate')
    elif st == 'free': g.box(5, 1, 4, 7, 2, 6, 'plinth_stone'); g.set(6, 3, 5, 'white_carpet')
    else:
        g.box(2, 1, 2, 10, 1, 8, 'plinth_stone')
        for i, (x, z, h) in enumerate(((4, 3, 3), (6, 4, 5), (8, 3, 4), (5, 6, 2), (8, 6, 2))): g.box(x, 2, z, x, 1 + h, z, 'quartz_pillar'); g.set(x, 2 + h, z, 'ochre_froglight' if st == 'share' else 'smooth_quartz')
        g.walls(2, 2, 2, 10, 7, 8, 'skylight'); g.box(2, 8, 2, 10, 8, 8, 'skylight')
        if st == 'keep': g.line((5, 7, 8), (8, 2, 8), 'black_stained_glass')
def bay1(g, st):
    stage(g, 'gallery_panel', 'marble_floor'); g.walls(3, 1, 3, 9, 1, 9, 'rope_barrier')
    if st: g.set(6, 1, 9, 'air'); g.box(5, 1, 5, 7, 1, 7, 'gold_block'); g.box(5, 2, 5, 7, 2, 6, 'chiseled_quartz_block'); g.box(5, 3, 5, 7, 6, 5, 'quartz_pillar'); g.set(5, 3, 6, 'quartz_slab[type=bottom]'); g.set(7, 3, 6, 'cracked_stone_bricks'); g.set(6, 7, 5, 'gold_block')
def bay2(g, st):
    stage(g, 'gallery_panel', 'parquet', st if st != 'doors' else None)
    if st == 'keep': g.table(5, 1, 5, 3, 1, 'dark_oak', chairs=False, set_=False); g.set(5, 2, 5, 'lantern'); g.set(7, 2, 5, 'candle[lit=true]'); g.chair(6, 1, 4, 'south', 'dark_oak'); g.shelf(1, 1, 1, 3, 4)
    if st == 'free': g.box(4, 1, 3, 8, 6, 3, 'marble'); g.door(6, 1, 3, 'dark_oak', 'south'); g.set(7, 2, 4, 'tripwire_hook[facing=south]')
    if st == 'share': g.set(6, 1, 5, 'lectern[facing=south]'); g.table(3, 1, 8, 2, 1, 'oak'); g.crates(10, 1, 3, 4); g.set(9, 1, 7, 'cauldron'); g.set(5, 1, 7, 'brown_carpet'); g.set(7, 1, 9, 'brown_carpet'); g.set(6, 1, 10, 'brown_carpet')
    if st == 'doors':
        for x, m, c in ((2, 'shroomlight', 'blackstone'), (6, 'pearlescent_froglight', 'pink_terracotta'), (10, 'sea_lantern', 'yellow_concrete')): g.box(x - 1, 1, 1, x + 1, 6, 1, c); g.box(x, 1, 1, x, 4, 1, m); g.set(x, 5, 1, 'brass')
def bay3(g, st):
    stage(g, {None: 'green_terracotta', 'keep': 'brown_terracotta', 'free': 'light_blue_concrete', 'share': 'orange_terracotta'}[st], 'moss_block' if st in (None, 'free') else 'spruce_planks', st)
    if not st:
        for i in range(24): t = i / 23; g.sphere(2 + 8 * t, 1 + 8.4 * math.sin(t * math.pi * .72), 4 - 2 * t, .9, 'bone_block')
        for x, z in ((3, 8), (6, 9), (9, 7), (10, 10), (5, 11)): tomb(g, x, z); g.set(x, 1, z + 1 if z < 12 else z, 'white_carpet')
    if st == 'keep':
        g.box(3, 1, 4, 9, 1, 6, 'spruce_slab[type=top]')
        for x in (4, 6, 8): g.set(x, 2, 5, 'white_candle'); g.chair(x, 1, 3, 'south'); g.set(x, 2, 3, 'white_carpet')
        g.chair(6, 1, 7, 'north', 'birch')
    if st == 'free': g.garden(0, 0, 1, 12, 11, ('short_grass', 'fern', 'short_grass', 'oxeye_daisy'), 'moss_block')
    if st == 'share':
        for x, z in ((2, 5), (4, 4), (8, 4), (10, 5), (3, 8), (9, 8)): g.chair(x, 1, z, 'east' if x < 6 else 'west')
        g.set(6, 1, 3, 'lectern[facing=south]'); g.set(6, 1, 6, 'campfire'); g.set(7, 1, 2, 'red_carpet')
def bay4(g, st):
    stage(g, 'black_concrete' if st != 'free' else 'cyan_terracotta', 'hay_block' if not st else 'light_gray_concrete', st)
    if not st:
        g.box(6, 0, 1, 12, 1, 7, 'iron_block'); g.walls(6, 1, 1, 12, 1, 7, 'yellow_concrete'); g.box(9, 2, 1, 12, 7, 4, 'light_gray_concrete')
        for x, y in ((10, 3), (12, 3), (10, 5), (12, 5)): g.set(x, y, 4, 'sea_lantern')
        g.box(7, 2, 6, 7, 5, 6, 'iron_bars'); g.set(7, 6, 6, 'sea_lantern')
        for x in range(0, 6):
            for z in range(2, 12): g.set(x, 0, z, 'farmland[moisture=7]'); g.set(x, 1, z, 'wheat[age=7]')
        g.set(3, 4, 6, 'cobblestone'); g.set(8, 2, 5, 'brown_carpet')
    if st == 'keep':
        g.set(6, 1, 5, 'plinth_stone'); g.sphere(6, 5, 5, 3, mix(('blue_concrete', 5), ('green_concrete', 4)))
        for x, y in ((5, 5), (7, 6), (6, 3)): g.box(x, y, 7, x, y, 9, 'air'); g.set(x, y, 7, 'black_concrete')
    if st == 'free':
        g.box(2, 1, 3, 10, 7, 3, 'white_concrete')
        for x, y in ((3, 6), (6, 6), (9, 5), (4, 3), (8, 2)): g.set(x, y, 3, 'black_glazed_terracotta')
        g.box(1, 1, 5, 11, 1, 7, 'light_blue_stained_glass')
    if st == 'share': g.box(4, 1, 4, 8, 1, 6, 'spruce_planks'); g.set(6, 2, 5, 'lectern[facing=south]'); g.box(7, 2, 5, 8, 2, 5, 'chain[axis=x]'); g.crates(2, 1, 3, 4); g.set(5, 2, 4, 'white_candle')
def bay5(g, st):
    stage(g, 'cyan_terracotta' if st else 'black_concrete', 'snow_block' if not st else 'polished_andesite', st, 8 if not st else 13)
    if not st:
        for i in range(7):
            a = math.radians(200 + i * 23); x, z = 6 + round(5 * math.cos(a)), 9 + round(6.5 * math.sin(a)); g.set(x, 1, max(1, z), f'campfire[lit={"true" if i == 6 else "false"}]')
        g.set(11, 1, 9, 'brown_wool'); g.set(11, 2, 9, 'brown_carpet')
    if st == 'keep':
        for i, x in enumerate((1, 3, 5, 7, 9, 11)): g.ring(x, 3, 2, 1, 'copper_block', axis='z'); g.chair(x, 1, 5, 'north', 'spruce')
    if st == 'free': g.box(3, 1, 4, 8, 1, 5, 'smooth_stone_slab[type=top]'); [g.box(x, 1, 4, x, 1, 5, 'smooth_stone') for x in (3, 8)]; g.set(5, 2, 4, 'anvil'); g.crates(9, 1, 7, 6); g.box(2, 1, 7, 6, 1, 8, 'gray_carpet'); g.set(3, 1, 9, 'campfire'); g.line((8, 1, 2), (4, 6, 2), 'spruce_log')
    if st == 'share':
        g.box(1, 1, 2, 11, 2, 2, 'iron_block')
        for x in range(1, 12): g.set(x, 3, 2, ('lever[face=floor,facing=south]', 'redstone_lamp[lit=true]', 'daylight_detector')[x % 3])
        for x in (2, 4, 6, 8, 10): g.chair(x, 1, 5, 'north', 'oak') if x != 6 else None
        g.set(11, 1, 9, 'stopped_clock')
BAYS = {7: bay7, 8: bay8, 9: bay9, 10: bay10, 11: bay11, 1: bay1, 2: bay2, 3: bay3, 4: bay4, 5: bay5}
def staged(k, st):
    g = Grid((13, 11, 13), base=(6, 0, 6))
    if st == 'covered': lump(g)
    else: BAYS[k](g, st)
    return g.rotate(TURNS[k])
def small_build(id, k, st):
    x, z = bay_mid(k)
    @build(id, size=(13, 11, 13), base=overlay(x - 6, G, z - 6))
    def draw(g): g.paste(staged(k, st), 6, 0, 6)
for k, w in WORLDS.items():
    for st in ('keep', 'free', 'share'): small_build(f'bay{k}_{st}', k, st)
for k, id, st in ((3, 'bay3_before', None), (4, 'bay4_before', None), (5, 'bay5_before', None), (11, 'bay11_open', 'open'), (1, 'bay1_chair', 'chair'), (2, 'bay2_doors', 'doors')): small_build(id, k, st)
change({'act2': 'open'}, [put('rotunda', f'bay{k}_before') for k in (3, 4, 5)])
change({'lid': 'open'}, [put('rotunda', 'bay11_open')])
change({'empty_throne:gate': 'open'}, [put('rotunda', 'bay1_chair')])
for k, w in WORLDS.items():
    for st in ('keep', 'free', 'share'): change({f'{w}:resolution': st}, [put('rotunda', f'bay{k}_{st}'), swap('rotunda', {LINES[k]: 'ochre_froglight'})])
change({'empty_throne:ending': 'known'}, [put('rotunda', 'bay2_doors')])


# ======================================================================================================================
# The last exhibit: the square of Firstmark, 45 x 21 x 36, seen from the south. 0 white, 1 a lamp, 2 walls, 3 people, 4 everything, 5 nothing happened.
# ======================================================================================================================
LX, LZ = CX - 22, 5
def sketch(g, x0, z0, x1, z1, h=5, m='construction_line'):
    """A house of which only the drawing exists."""
    for x in (x0, x1):
        for z in (z0, z1): g.box(x, 1, z, x, h, z, m)
    g.walls(x0, h, z0, x1, h, z1, m); mz = (z0 + z1) // 2; k = (z1 - z0) // 2
    for x in (x0, x1): g.line((x, h, z0), (x, h + k, mz), m); g.line((x, h, z1), (x, h + k, mz), m)
    g.box(x0, h + k, mz, x1, h + k, mz, m); mx = (x0 + x1) // 2; g.walls(mx - 1, 1, z1, mx + 1, 3, z1, m)
def last(st):
    g = Grid((45, 21, 36), base=(0, 0, 0)); g.box(0, 0, 0, 44, 20, 35, 'air')
    if st == 5:
        g.box(0, 0, 0, 44, 0, 35, 'parquet'); g.walls(12, 1, 10, 32, 1, 26, 'rope_barrier'); g.set(22, 1, 26, 'air')
        g.box(8, 1, 0, 36, 14, 0, 'light_blue_concrete'); g.box(8, 1, 0, 36, 4, 0, 'green_concrete'); g.box(12, 3, 0, 18, 7, 0, 'white_terracotta'); g.box(12, 8, 0, 18, 9, 0, 'red_terracotta'); g.box(26, 3, 0, 31, 8, 0, 'yellow_terracotta'); g.box(26, 9, 0, 31, 10, 0, 'brown_terracotta')
        g.box(8, 1, 1, 36, 14, 1, 'skylight')
        for x in range(8, 37, 7): g.box(x, 1, 1, x, 14, 1, 'marble')
        for x, z in ((4, 6), (40, 6), (4, 30), (40, 30), (22, 18)): g.light(x, 6, z, 15)
        g.set(21, 1, 4, 'oak_stairs[facing=south]'); g.set(23, 1, 4, 'oak_stairs[facing=south]'); return g
    paving = {0: 'blank_paper', 1: mix(('blank_paper', 3), ('stone_bricks', 4), ('andesite', 2))}.get(st, mix(('stone_bricks', 5), ('andesite', 3), ('cobblestone', 2)))
    g.box(0, 0, 0, 44, 0, 35, paving); g.box(0, 1, 0, 44, 20, 0, 'blank_paper' if st < 2 else 'light_blue_concrete')
    for x in range(0, 45, 6): g.box(x, 0, 0, x, 0, 35, 'construction_line') if st == 0 else None
    if st < 2:
        for x in range(4, 45, 9): g.box(x, 1, 0, x, 20, 0, 'construction_line')
    # the First Stone
    g.disc(22, 0, 15, 3, 'chiseled_stone_bricks' if st else 'construction_line'); g.box(22, 1, 15, 22, 4, 15, 'mossy_stone_bricks' if st else 'construction_line'); g.set(22, 5, 15, 'stone_brick_wall' if st else 'construction_line')
    # the inn, the smithy, a row behind them
    if st == 0: sketch(g, 2, 4, 15, 13, 6)
    else: g.house(2, 0, 4, 15, 13, 5, wall='white_terracotta', roof='bricks', smoke=st >= 4)
    if st == 1: g.set(9, 6, 14, 'lantern'); g.light(9, 3, 16, 14)
    if st < 2: sketch(g, 29, 4, 41, 13, 5); sketch(g, 18, 2, 26, 8, 6)
    else:
        g.house(29, 0, 4, 41, 13, 4, wall='stone_bricks', roof='deepslate_tiles', smoke=st >= 4); g.house(18, 0, 2, 26, 8, 5, wall='yellow_terracotta', roof='spruce_planks', smoke=False)
        g.table(12, 1, 18, 3, 1, 'spruce'); g.table(17, 1, 22, 2, 1, 'oak')
    # the map stall never goes blank: a lit window, cut flowers in bloom
    g.house(33, 0, 20, 41, 28, 4, wall='light_blue_terracotta', roof='dark_oak_planks', door='west', furnish=False, smoke=False); g.box(32, 1, 25, 32, 1, 27, 'spruce_slab[type=top]')
    for z, f in ((25, 'potted_red_tulip'), (26, 'potted_oxeye_daisy'), (27, 'potted_blue_orchid')): g.set(32, 2, z, f)
    g.box(35, 1, 26, 38, 1, 26, 'spruce_slab[type=top]'); g.set(36, 2, 26, 'lantern'); g.light(34, 3, 23, 15); g.set(31, 3, 21, 'air')
    # one doorway: yours
    g.box(6, 0, 24, 10, 0, 28, 'oak_planks'); g.box(6, 1, 25, 6, 4, 25, 'oak_log'); g.box(10, 1, 25, 10, 4, 25, 'oak_log'); g.box(6, 5, 25, 10, 5, 25, 'oak_log[axis=x]'); g.box(7, 1, 25, 9, 4, 25, 'oak_planks'); g.door(8, 1, 25, 'oak', 'south'); g.set(9, 3, 26, 'wall_torch[facing=south]'); g.set(7, 1, 26, 'potted_poppy'); g.light(8, 3, 28, 13)
    if st == 1:
        for x, z in ((14, 17), (15, 19), (17, 20), (18, 22), (20, 23)): g.set(x, 1, z, 'gray_carpet')
    if st >= 4:
        g.market_stall(16, 1, 28, 'north'); g.market_stall(26, 1, 26, 'west', ('blue', 'white')); g.tree(27, 1, 12, 'oak', 6); g.garden(2, 0, 15, 8, 17); g.lamp_post(25, 1, 20); g.lamp_post(18, 1, 11)
    for x, z in ((4, 20), (15, 30), (30, 17), (22, 6), (40, 32), (22, 25), (42, 10)): g.light(x, 7, z, 12 if st else 15)
    return g
for n in range(1, 6):
    @build(f'last_{n}', size=(45, 21, 36), base=overlay(LX, G, LZ))
    def draw(g, n=n): g.paste(last(n), 0, 0, 0)
    change({'last': str(n)}, [put('rotunda', f'last_{n}')])
# The near side of the square shows how it was done: held up, gone, or shared.
def mood(g, m):
    g.box(0, 0, 0, 44, 0, 6, 'blank_paper' if not m else mix(('stone_bricks', 5), ('andesite', 3))); g.box(0, 1, 0, 44, 8, 6, 'air')
    for x in (3, 13, 31, 41):
        if m == 'keep': g.lamp_post(x, 1, 3); g.line((x + 2, 1, 3), (x, 4, 3), 'brass'); g.set(x + 3, 1, 3, 'brass_post'); g.set(x, 1, 5, 'rope_barrier')
        if m == 'free': g.box(x - 1, 0, 1, x + 2, 0, 4, 'moss_block'); g.set(x, 1, 2, 'cherry_sapling'); g.set(x + 1, 1, 3, 'poppy'); g.set(x - 1, 1, 4, 'short_grass')
        if m == 'share': g.box(x, 1, 1, x + 1, 1, 1, 'spruce_fence'); g.box(x, 2, 1, x + 1, 3, 1, 'spruce_planks'); g.set(x, 2, 2, 'spruce_wall_sign[facing=south]'); g.set(x + 1, 3, 2, 'spruce_wall_sign[facing=south]'); g.set(x - 1, 1, 4, 'cauldron'); g.set(x + 2, 1, 4, 'oak_stairs[facing=south]')
    for x in (8, 22, 36): g.light(x, 5, 3, 12)
for m in ('keep', 'free', 'share'):
    @build(f'mood_{m}', size=(45, 9, 7), base=overlay(LX, G, LZ + 36))
    def draw(g, m=m): mood(g, m)
    change({'mood': m}, [put('rotunda', f'mood_{m}')])


# ======================================================================================================================
# The Small Room, upstairs in the west wing: 17 x 6 x 19 inside, six private disasters and a desk.
# ======================================================================================================================
SX, SY, SZ = CX - 72, G + 12, CZ - 9
def small_room(g, st=None):
    g.box(0, 1, 0, 16, 6, 18, 'air'); g.box(0, 0, 0, 16, 0, 18, 'parquet'); g.box(1, 1, 8, 16, 1, 10, 'velvet_carpet')
    if st == 'free': g.box(14, 1, 0, 14, 6, 18, mix(('bricks', 6), ('mud_bricks', 2))); g.box(15, 1, 8, 16, 1, 10, 'air'); g.chair(16, 1, 12, 'west', 'dark_oak'); g.set(16, 1, 13, 'lantern'); g.set(16, 1, 6, 'cauldron'); g.set(15, 1, 6, 'gray_carpet'); g.light(16, 4, 9, 13); return
    for i, x in enumerate((3, 8, 13)):
        for z, s in ((3, 1), (15, -1)):
            for w in (x - 2, x + 2): g.box(w, 1, z - 3 if s > 0 else z - 2, w, 6, z + 2 if s > 0 else z + 3, 'gallery_panel')
            g.set(x, 4, z, 'lantern[hanging=true]'); g.box(x, 5, z, x, 6, z, 'chain'); g.box(x - 1, 1, z + 3 * s, x + 1, 1, z + 3 * s, 'rope_barrier'); g.set(x, 1, z + 3 * s, 'air')
    g.box(2, 1, 1, 2, 5, 1, 'ladder[facing=east]'); g.set(3, 1, 2, 'cauldron'); g.set(4, 1, 1, 'white_carpet')                                   # the ladder in the stable
    g.set(8, 1, 1, 'smoker[facing=south,lit=true]'); g.set(7, 1, 1, 'barrel[facing=up]'); g.set(9, 1, 2, 'gray_carpet')                           # something is catching
    g.box(12, 1, 1, 14, 1, 2, 'blue_ice'); g.set(13, 2, 1, 'red_carpet')                                                                          # not even near the middle
    g.set(3, 1, 17, 'cobblestone_stairs[facing=south]'); g.set(4, 1, 17, 'cobblestone'); g.set(4, 2, 17, 'cobblestone_stairs[facing=west]'); g.set(2, 1, 16, 'red_carpet')
    g.set(8, 1, 17, 'chiseled_bookshelf[facing=north]'); g.set(8, 2, 17, 'chiseled_bookshelf[facing=north]'); g.set(8, 3, 17, 'decorated_pot'); g.set(7, 1, 16, 'white_carpet')
    g.set(13, 1, 17, 'anvil'); g.set(12, 1, 17, 'cauldron'); g.set(14, 1, 16, 'orange_carpet')                                                   # the smithy, gloves on the peg
    g.box(0, 1, 7, 0, 5, 11, 'gallery_panel')
    if st == 'share':
        for x, z in ((5, 8), (6, 10), (10, 9), (11, 8), (15, 10)): g.set(x, 1, z, 'brown_carpet')
        g.chair(5, 1, 6, 'south'); g.chair(11, 1, 12, 'north'); g.set(10, 1, 6, 'campfire'); g.set(1, 1, 9, 'lectern[facing=east]'); g.set(1, 1, 7, 'barrel[facing=up]'); g.set(1, 1, 11, 'cake')
    else:
        g.box(2, 1, 8, 2, 1, 10, 'dark_oak_slab[type=top]'); g.chair(1, 1, 9, 'east', 'dark_oak'); g.set(2, 2, 10, 'lantern' if st == 'keep' else 'candle'); g.set(2, 2, 8, 'flower_pot')
        if st == 'keep': g.box(1, 3, 7, 1, 4, 11, 'exhibit_label'); g.set(1, 1, 7, 'brass'); g.set(1, 1, 11, 'brass')
for st in ('keep', 'free', 'share'):
    @build(f'small_{st}', size=(17, 7, 19), base=overlay(SX, SY, SZ))
    def draw(g, st=st): small_room(g, st)
    change({'resolution': st}, [put('rotunda', f'small_{st}')])


# ======================================================================================================================
# The Rotunda. y counts from G. Below: the trophy ring and the night vault. 0 the clock floor, 12 the terrace, 26 38 50 the galleries, 63 the cornice, 114 the lantern.
# ======================================================================================================================
HR, LEVELS, SPRING, RISE = 46, (26, 38, 50), 64, 50
CRYPT, VAULT = G - 16, G - 34
pr = lambda X, Z: np.hypot(X - CX, Z - CZ)
pa = lambda X, Z: np.degrees(np.arctan2(X - CX, CZ - Z)) % 360
off = lambda a, deg: np.abs((a - deg + 180) % 360 - 180)
def at_(deg, r): a = math.radians(deg); return round(CX + r * math.sin(a)), round(CZ - r * math.cos(a))
def band(g, r0, r1, y0, y1, m, test=None):
    """A round wall or floor between two radii, optional test(angle, Y, radius)."""
    g.where(CX - r1 - 1, y0, CZ - r1 - 1, CX + r1 + 1, y1, CZ + r1 + 1, lambda X, Y, Z: (pr(X, Z) >= r0) & (pr(X, Z) < r1) & (True if test is None else test(pa(X, Z), Y, pr(X, Z))), m)
def panel(g, deg, y0, y1, half, m, test=None, r0=46, r1=47.2):
    """A piece of the round inner wall, half blocks wide to each side of deg. test(u, v): u along the wall, v up from y0."""
    k = math.pi / 180 * r0; band(g, r0, r1, y0, y1, m, lambda a, Y, r: (np.abs((a - deg + 180) % 360 - 180) * k <= half + .3) & (True if test is None else test(((a - deg + 180) % 360 - 180) * k, Y - y0)))

# --- what hangs in the frames: colour of a point u -1..1, v 0..1 ---
PICTURES = {
    'sun': (('black_concrete', lambda u, v: True), ('orange_terracotta', lambda u, v: np.hypot(u, (v - .55) * 1.2) < .62), ('shroomlight', lambda u, v: np.hypot(u, (v - .55) * 1.2) < .36), ('brown_terracotta', lambda u, v: v < .18 + .1 * (np.sin(u * 14) > 0))),
    'road': (('blue_terracotta', lambda u, v: True), ('light_blue_terracotta', lambda u, v: v > .75), ('gray_concrete', lambda u, v: np.abs(u) < .55 * (1 - v)), ('ochre_froglight', lambda u, v: (np.abs(np.abs(u) - .62 * (1 - v)) < .1) & (np.floor(v * 7) % 2 == 0))),
    'bed': (('purple_terracotta', lambda u, v: True), ('white_concrete', lambda u, v: (np.abs(u) < .7) & (v < .42)), ('light_blue_concrete', lambda u, v: (u > -.25) & (u < .7) & (v < .5) & (v > .12)), ('yellow_concrete', lambda u, v: np.hypot(u - .55, (v - .82) * .8) < .16)),
    'hand': (('brown_concrete', lambda u, v: True), ('bone_block', lambda u, v: (np.abs(u) < .42) & (v < .45)), ('bone_block', lambda u, v: (v >= .4) & (v < .9 - np.abs(u) * .5) & (np.abs(u) < .5) & (np.floor((u + 1) * 7) % 2 == 0))),
    'moon': (('black_concrete', lambda u, v: True), ('light_gray_concrete', lambda u, v: np.hypot(u + .15, (v - .55) * .9) < .4), ('black_concrete', lambda u, v: np.abs(u + .15 - (v - .55) * .8) < .06), ('sea_lantern', lambda u, v: (np.sin(u * 40) * np.cos(v * 37) > .9))),
    'door': (('green_terracotta', lambda u, v: True), ('dark_oak_planks', lambda u, v: (np.abs(u) < .42) & (v < .86)), ('ochre_froglight', lambda u, v: (np.abs(u + .1) < .16) & (v < .7)), ('gold_block', lambda u, v: np.hypot(u - .28, (v - .4)) < .09)),
    'throne': (('red_concrete', lambda u, v: True), ('gold_block', lambda u, v: (np.abs(u) < .4) & (v < .86) & (v > .08)), ('red_terracotta', lambda u, v: (np.abs(u) < .24) & (v < .72) & (v > .3)), ('black_concrete', lambda u, v: v < .08)),
    'garden': (('light_blue_concrete', lambda u, v: True), ('white_concrete', lambda u, v: np.hypot(u * .6, v - .8) < .2), ('lime_concrete', lambda u, v: v < .4 + .1 * np.sin(u * 5)), ('red_concrete', lambda u, v: np.hypot(u - .3, v - .4) < .13)),
    'blank': (('blank_paper', lambda u, v: True), ('construction_line', lambda u, v: (np.abs(np.abs(u) - .5) < .07) & (v < .6) | (np.abs(v - .6 - (.5 - np.abs(u)) * .5) < .06) & (np.abs(u) < .56))),
    'whale': (('cyan_terracotta', lambda u, v: True), ('light_gray_concrete', lambda u, v: np.hypot(u + .1, (v - .5) * 1.8) < .55), ('white_concrete', lambda u, v: (np.hypot(u + .1, (v - .42) * 1.8) < .45) & (v < .42)), ('light_gray_concrete', lambda u, v: (u > .4) & (np.abs(v - .5) < (u - .35) * .7) & (np.abs(v - .5) > (u - .55) * .5)), ('black_concrete', lambda u, v: np.hypot(u + .4, v - .55) < .06)),
}
def picture(g, deg, y, w, h, kind, r0=46, frame='gilded_panel'):
    panel(g, deg, y - 1, y + h, w / 2 + 1, frame, r0=r0)
    for m, f in PICTURES[kind]: panel(g, deg, y, y + h - 1, w / 2, m, lambda u, v, f=f: f(u / (w / 2), (v + .5) / h), r0=r0)

# --- the big glass cases on the terrace: a world each, 9 wide, 11 high ---
def mini(g, ns, x, y, z):
    """Fills 7 x 9 x 7 around x, z with its floor at y."""
    b = lambda x0, y0, z0, x1, y1, z1, m: g.box(x + x0, y + y0, z + z0, x + x1, y + y1, z + z1, m); s = lambda a, c, d, m: g.set(x + a, y + c, z + d, m)
    if ns == 'buried_sun':
        b(-3, 0, -3, 3, 0, 3, 'polished_blackstone'); [g.ring(x, y + 1 + i * 3, z, 3.2, 'mud_bricks') for i in range(3)]; [g.set(x + round(3 * math.cos(a)), y + k + i * 3, z + round(3 * math.sin(a)), m) for i in range(3) for a in (i, i + 2.1, i + 4.2) for k, m in ((1, 'mud_bricks'), (2, 'lantern'))]; g.sphere(x, y + 4, z, 1.7, 'shroomlight'); b(0, 6, 0, 0, 9, 0, 'chain')
    if ns == 'last_migration':
        b(-3, 0, -3, 3, 0, 3, 'grass_block')
        for a, c in ((-2, -1), (2, -1), (-2, 2), (2, 2)): g.line((x + a, y + 1, z + c), (x + a * .6, y + 5, z + c * .6), 'brown_wool', .6)
        g.sphere(x, y + 6, z, 2.8, mix(('green_wool', 4), ('lime_wool', 2), ('brown_wool', 2)), squash=.55); b(-1, 8, -1, 1, 8, 1, 'spruce_planks'); s(0, 9, 0, 'lantern'); s(-2, 1, 0, 'lantern'); b(3, 4, 0, 3, 6, 0, 'brown_wool')
    if ns == 'sleeping_kingdom':
        b(-3, 0, -3, 3, 0, 3, 'purple_concrete'); b(-2, 1, -3, 2, 2, 3, 'spruce_planks'); b(-2, 3, -3, 2, 3, 3, 'white_wool'); b(-2, 4, -1, 2, 4, 3, 'light_blue_wool'); b(-1, 4, -3, 1, 4, -2, 'white_wool'); b(-2, 1, -3, 2, 6, -3, 'dark_oak_planks'); s(-3, 1, -3, 'dark_oak_fence'); s(3, 1, 2, 'cobblestone'); s(3, 2, 2, 'lantern'); g.sphere(x + 1, y + 8, z, 1.2, 'ochre_froglight')
    if ns == 'workshop':
        b(-3, 0, -3, 3, 0, 3, 'blank_paper'); g.line((x - 2, y + 1, z - 2), (x + 2, y + 8, z + 2), 'yellow_concrete', .8); g.line((x - 3, y + 1, z - 3), (x - 2, y + 2, z - 2), 'oak_planks', .5); s(-3, 0, -3, 'black_concrete'); b(2, 8, 2, 3, 9, 3, 'pink_concrete'); b(-3, 1, 1, -1, 1, 3, 'construction_line'); b(-3, 1, 3, -3, 3, 3, 'construction_line'); b(1, 1, -3, 3, 1, -1, 'light_blue_carpet')
    if ns == 'false_heaven':
        b(-3, 0, -3, 3, 1, 3, 'smooth_quartz'); [(b(a, 2, c, a, h, c, 'quartz_pillar'), s(a, h + 1, c, 'gold_block')) for a, c, h in ((0, 0, 8), (-2, -1, 6), (2, -1, 6), (-2, 2, 4), (2, 2, 4), (0, -3, 5))]; b(-3, 2, 3, 3, 2, 3, 'white_carpet'); s(0, 5, 1, 'ochre_froglight')
    if ns == 'empty_throne':
        b(-3, 0, -3, 3, 0, 3, 'black_concrete'); b(-2, 1, -2, 2, 1, 2, 'gilded_blackstone'); b(-1, 2, -1, 1, 3, 1, 'gold_block'); b(-1, 4, -1, 1, 8, -1, 'gold_block'); b(-1, 4, 0, -1, 4, 1, 'gold_block'); b(1, 4, 0, 1, 4, 1, 'cracked_stone_bricks'); s(0, 4, 0, 'red_carpet'); b(0, 5, -1, 0, 7, -1, 'red_concrete'); s(-1, 9, -1, 'end_rod'); s(1, 9, -1, 'end_rod')
    if ns == 'bone_orchard':
        b(-3, 0, -3, 3, 0, 3, 'moss_block'); g.line((x, y + 1, z), (x, y + 4, z), 'old_bone', .5); [g.line((x, y + 3 + i % 2, z), (x + 3 * math.cos(i * 1.05), y + 6 + i % 3, z + 3 * math.sin(i * 1.05)), 'bone_block') for i in range(6)]; [s(a, 1, c, 'skeleton_skull') for a, c in ((-2, 2), (2, 1), (1, -2))]; b(-3, 1, -3, -3, 1, -2, 'stone_brick_wall'); s(3, 1, 3, 'mossy_stone_brick_wall')
    if ns == 'borrowed_moon':
        b(-3, 0, -3, 3, 0, 3, 'cyan_terracotta'); g.sphere(x, y + 5, z, 2.9, mix(('end_stone', 4), ('light_gray_concrete', 3), ('sea_lantern', 1))); b(0, 3, 2, 1, 5, 3, 'air'); b(0, 1, 0, 0, 2, 0, 'chain'); b(3, 1, -3, 3, 4, -3, 'iron_bars'); s(3, 5, -3, 'sea_lantern')
    if ns == 'seventh_expedition':
        b(-3, 0, -3, 3, 0, 3, 'snow_block'); g.cone(x - 1, y + 1, z - 1, 2.6, 6, mix(('snow_block', 3), ('packed_ice', 2), ('stone', 1))); b(-1, 7, -1, -1, 9, -1, 'spruce_fence'); s(0, 9, -1, 'orange_wool'); s(0, 8, -1, 'orange_wool'); s(2, 1, 2, 'campfire'); b(1, 1, 3, 2, 1, 3, 'brown_wool'); b(3, 1, -1, 3, 3, 1, 'copper_block')
    if ns == 'firstmark':
        b(-3, 0, -3, 3, 0, 3, 'grass_block'); b(0, 1, 0, 0, 4, 0, 'mossy_stone_bricks')
        for a, c, w, r in ((-2, -2, 'white_terracotta', 'bricks'), (2, -2, 'stone_bricks', 'deepslate_tiles'), (-2, 2, 'light_blue_terracotta', 'dark_oak_planks'), (2, 2, 'yellow_terracotta', 'spruce_planks')): b(a, 1, c, a + 1, 2, c + 1, w); b(a, 3, c, a + 1, 3, c + 1, r); s(a, 1, c + 1, 'lantern')
CASES = {15: 'firstmark', 45: 'empty_throne', 75: 'false_heaven', 105: 'seventh_expedition', 135: 'borrowed_moon', 225: 'bone_orchard', 255: 'workshop', 285: 'sleeping_kingdom', 315: 'last_migration', 345: 'buried_sun'}
def big_case(g, x, y, z, ns):
    g.box(x - 4, y, z - 4, x + 4, y, z + 4, 'verde'); g.walls(x - 4, y, z - 4, x + 4, y, z + 4, 'plinth_stone'); g.box(x - 4, y + 1, z - 4, x + 4, y + 11, z + 4, 'air'); mini(g, ns, x, y + 1, z); g.walls(x - 4, y + 1, z - 4, x + 4, y + 11, z + 4, 'skylight')
    for a in (-4, 4):
        for c in (-4, 4): g.box(x + a, y + 1, z + c, x + a, y + 12, z + c, 'brass')
    g.box(x - 4, y + 12, z - 4, x + 4, y + 12, z + 4, 'brass'); g.box(x - 3, y + 12, z - 3, x + 3, y + 12, z + 3, 'skylight'); g.box(x - 1, y + 12, z - 1, x + 1, y + 12, z + 1, 'gallery_lamp'); g.set(x, y + 13, z, 'brass')

# --- the thing that hangs from the dome: a Leviathan, 150 blocks from its teeth to its tail ---
def curve(points, n=700):
    p = [np.array(q, float) for q in points]; p = [2 * p[0] - p[1], *p, 2 * p[-1] - p[-2]]; out = []
    for t in np.linspace(0, len(points) - 1.0001, n): i = int(t); u = t - i; a, b, c, d = p[i:i + 4]; out.append(.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u * u + (3 * b - a - 3 * c + d) * u ** 3))
    return np.array(out)
def leviathan(g):
    way = curve([(0, 31, 7), (0, 35, -3), (-5, 40, -13), (-15, 45, -17), (-23, 50, -8), (-22, 54, 5), (-10, 58, 18), (8, 61, 22), (22, 66, 8), (22, 71, -9), (8, 76, -21), (-9, 81, -18), (-18, 86, -3), (-11, 91, 10), (2, 95, 10), (8, 98, 2)])
    d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(way, axis=0), axis=1))]; L = d[-1]; P = lambda s: np.array([np.interp(s, d, way[:, i]) for i in range(3)]); o = np.array([CX, G, CZ])
    for s in np.arange(5, L, .6): t = s / L; g.sphere(*(P(s) + o), .55 if t < .7 else .2, 'smooth_quartz')
    up = np.array([0, 1., 0])
    for i, s in enumerate(np.arange(8, L - 5, 5.6)):
        t = s / L; c = P(s); f = P(s + .5) - P(s - .5); f /= np.linalg.norm(f); side = np.cross(f, up); side /= np.linalg.norm(side); u = np.cross(side, f)
        g.sphere(*(c + o), 1.5 * (1 - t) + .55, 'bone_block'); h = 3.4 * (1 - t) ** .7 + .6; g.line(tuple(c + o + u), tuple(c + o + u * h - f * h * .5), 'smooth_quartz')
        big = 7.8 * math.sin(min(1, .24 + t * 3.1) * math.pi / 2) * (1 - max(0, t - .34) / .66) ** 1.3
        if big > 1.2 and t < .8:
            for q in (-1, 1): g.fill([tuple(np.floor(c + o + side * q * big * math.sin(a) * .95 + u * big * (math.cos(a) - .85) + f * (a * .7) + .5)) for a in np.linspace(.25, 2.75 if t < .5 else 2.2, int(big * 9))], 'smooth_quartz' if i % 3 else 'bone_block')
        if i % 4 == 2: x, y, z = (c + o + u * 2).astype(int); g.where(x, y + 1, z, x, G + SPRING + RISE, z, lambda X, Y, Z: ((X - CX) ** 2 + (Z - CZ) ** 2) / 46. ** 2 + ((Y - G - SPRING) / RISE) ** 2 < 1, 'chain')
    # flippers, five long fingers each
    for s, l in ((30, 17), (92, 9)):
        c = P(s) + o; f = P(s + 1) - P(s - 1); f /= np.linalg.norm(f); side = np.cross(f, up); side /= np.linalg.norm(side)
        for q in (-1, 1):
            e = c + side * q * l * .42 - up * l * .22; g.line(tuple(c + side * q * 2), tuple(e), 'bone_block', .9)
            for k in range(5): m = e + side * q * l * .32 - up * l * .3 + f * (k - 1.5) * l * .1; g.line(tuple(e), tuple(m), 'old_bone', .3); g.line(tuple(m), tuple(m + f * (k - 1) * l * .14 - up * l * .3 + side * q * l * .1), 'old_bone')
    # the skull looks at whoever comes in: long jaws, lamps in the eyes, teeth like fence posts
    x, y, z = CX, G + 31, CZ + 6; tilt = lambda Z: -(Z - z) * .22; e = lambda X, Y, Z, w, h, l, dy, dz: ((X - x) / w) ** 2 + ((Y - y - dy - tilt(Z)) / h) ** 2 + ((Z - z - dz) / l) ** 2
    g.where(x - 7, y - 5, z - 9, x + 7, y + 9, z + 9, lambda X, Y, Z: e(X, Y, Z, 5.6, 4.6, 6.6, 2, -2) < 1, 'bone_block'); g.where(x - 6, y - 8, z, x + 6, y + 6, z + 18, lambda X, Y, Z: (Y - y - tilt(Z) > -1.2) & (Y - y - tilt(Z) < 3.4 - (Z - z) * .1) & (np.abs(X - x) < 4.3 - (Z - z) * .17), 'smooth_quartz')
    g.where(x - 6, y - 8, z + 1, x + 6, y + 6, z + 18, lambda X, Y, Z: (Y - y - tilt(Z) > -1.2) & (Y - y - tilt(Z) < .6) & (np.abs(X - x) < 2.9 - (Z - z) * .15), 'black_concrete'); g.box(x, y + 3, z - 3, x, y + 7, z - 3, 'smooth_quartz')
    for a in (-1, 1):
        g.sphere(x + a * 4.2, y + 2.4, z + 3, 2.1, 'black_concrete'); g.sphere(x + a * 4.6, y + 2.6, z + 3.8, 1.1, 'ochre_froglight'); g.sphere(x + a * 1.3, y - 1.2, z + 15.6, .8, 'black_concrete')
        for i in range(0, 17): g.set(x + a * max(1, round(4.2 - i * .19)), y - 5 - round(i * .52), z + i, 'smooth_quartz'); g.set(x + a * max(1, round(4.2 - i * .19)), y - 4 - round(i * .52), z + i, 'bone_block')
        for i in range(3, 16, 2): w = round(4 - i * .17); g.box(x + a * w, round(y - 3 + tilt(z + i)), z + i, x + a * w, round(y - 1 + tilt(z + i)), z + i, 'quartz_pillar'); g.set(x + a * max(1, w), y - 3 - round(i * .52), z + i, 'quartz_pillar')
        g.box(x + a * 5, y - 5, z - 3, x + a * 5, y + 1, z - 2, 'bone_block')
    g.box(x - 1, y - 13, z + 16, x + 1, y - 13, z + 17, 'smooth_quartz')
    for a in (-3, 3): g.where(x + a, y + 5, z - 2, x + a, G + SPRING + RISE, z - 2, lambda X, Y, Z: ((X - CX) ** 2 + (Z - CZ) ** 2) / 46. ** 2 + ((Y - G - SPRING) / RISE) ** 2 < 1, 'chain')

def flying(g, a0, y0, a1, y1, r=41.6):
    """A stair through the air from one gallery to the next, across the hall."""
    p, q = np.array(at_(a0, r)), np.array(at_(a1, r)); L = np.linalg.norm(q - p); u = (q - p) / L; X0, X1 = sorted((p[0], q[0])); Z0, Z1 = sorted((p[1], q[1])); box = (X0 - 4, 0, Z0 - 4, X1 + 4, 0, Z1 + 4)
    T = lambda X, Z: ((X - p[0]) * u[0] + (Z - p[1]) * u[1]) / L; D = lambda X, Z: (X - p[0]) * u[1] - (Z - p[1]) * u[0]; H = lambda X, Z: G + y0 + 1 + np.round((y1 - y0) * np.clip((T(X, Z) * L - 4) / (L - 8), 0, 1) * 2) / 2
    X, Z = np.meshgrid(np.arange(math.floor(box[0]), math.ceil(box[3]) + 1), np.arange(math.floor(box[2]), math.ceil(box[5]) + 1), indexing='ij'); t, d, h = T(X, Z), np.abs(D(X, Z)), H(X, Z); on = (t >= 0) & (t <= 1); R = np.hypot(X - CX, Z - CZ); low = np.ceil(h).astype(int) - 1; half = h % 1 > .1
    w = on & (d < 1.6); inside = R < 40.4
    for k in range(1, 5): g.put(X[w], low[w] + k, Z[w], 'air')
    g.put(X[w & half], low[w & half], Z[w & half], 'verde_slab[type=bottom]'); g.put(X[w & ~half], low[w & ~half], Z[w & ~half], 'verde'); e = on & (d < 2.6) & inside; g.put(X[e], low[e] - 1, Z[e], 'verde'); c = on & (d < .8) & inside; g.put(X[c], low[c] - 2, Z[c], 'gilded_panel')
    s = on & (d >= 1.6) & (d < 2.6) & (R < 39.6); g.put(X[s], low[s], Z[s], 'dark_oak_planks'); g.put(X[s], low[s] + 1, Z[s], 'brass_rail'); m = s & (np.rint(t * L) % 9 == 0); g.put(X[m], low[m] + 2, Z[m], 'lantern')

SECTORS = (('firstmark', 'mossy_stone_bricks', 'green_wool'), ('museum', 'verde', 'red_wool'), ('workshop', 'blank_paper', 'light_blue_wool'), ('buried_sun', 'polished_blackstone', 'orange_wool'), ('last_migration', 'spruce_planks', 'brown_wool'), ('sleeping_kingdom', 'purple_terracotta', 'light_blue_wool'), ('bone_orchard', 'moss_block', 'white_wool'), ('borrowed_moon', 'light_gray_concrete', 'yellow_wool'), ('seventh_expedition', 'packed_ice', 'cyan_wool'), ('false_heaven', 'smooth_quartz', 'yellow_wool'), ('empty_throne', 'gilded_blackstone', 'purple_wool'), ('more', 'night_marble', 'black_wool'))
def crypt(g):
    """The ring below: twelve rooms without walls between them, nine plinths each."""
    F = CRYPT; band(g, 0, 50, F - 2, G - 1, 'night_marble'); top = lambda r: F + 11 - ((r - 36) / 10.5) ** 2 * 5
    band(g, 26, 46.4, F + 1, F + 12, 'air', lambda a, Y, r: Y <= top(r))
    for i, (ns, floor, cloth) in enumerate(SECTORS):
        deg = i * 30 + 15; band(g, 26, 46.4, F, F, mix((floor, 5), ('night_marble', 1)), lambda a, Y, r: off(a, deg) <= 15); band(g, 34.5, 37.5, F, F, 'mosaic', lambda a, Y, r: off(a, deg) <= 15)
        band(g, 26, 46.4, F + 1, F + 12, 'marble', lambda a, Y, r: (off(a, i * 30) * r * .01745 < .9) & ((np.abs(r - 36) > 9.2) | (Y > top(r) - 1.6)) & (Y <= top(r) + 1)); band(g, 26, 46.4, F + 5, F + 6, 'brass', lambda a, Y, r: (off(a, i * 30) * r * .01745 < .9) & (np.abs(r - 36) > 9.2))
        for o in (-9, 0, 9): band(g, 46.4, 47.4, F + 3, F + 7, cloth, lambda a, Y, r: (off(a, deg + o) * r * .01745 < 1.2) & (Y - F - 3 >= off(a, deg + o) * .8))
        x, z = at_(deg, 36); g.set(x, F + 11, z, 'gallery_lamp'); g.box(x, F + 9, z, x, F + 10, z, 'chain'); g.set(x, F + 8, z, 'lantern[hanging=true]')
        for k in range(9):
            a, r = (deg - 12 + k * 6, 43) if k < 5 else (deg - 10.5 + (k - 5) * 7, 29.4); x, z = map(round, at_(a, r)); g.box(x - 1, F + 1, z - 1, x + 1, F + 1, z + 1, 'plinth_stone'); g.set(x, F + 1, z, 'gallery_lamp'); g.set(x, F + 2, z, 'skylight')
            fx, fz = map(round, at_(a, r - 2.4 if k < 5 else r + 2.4)); g.set(fx, F + 1, fz, 'trophy_plate'); g.mark(f'point:trophy_{i}_{k}', x, F + 3, z); g.mark(f'point:plate_{i}_{k}', fx, F + 1, fz)

def crypt_stairs(g):
    """Two, from the south passage."""
    for s in (-1, 1):
        for i in range(17):
            x = CX + s * (4 + i); y = G - i; g.box(x, y + 1, CZ + 33, x, y + 4, CZ + 35, 'air'); g.box(x, y, CZ + 33, x, y, CZ + 35, f'verde_stairs[facing={"west" if s > 0 else "east"}]'); i % 5 == 2 and g.set(x, y + 5, CZ + 34, 'gallery_lamp')
        g.box(CX + s * 21, CRYPT + 1, CZ + 32, CX + s * 23, CRYPT + 4, CZ + 35, 'air')
    for s in (-1, 1): g.box(CX + s * 4, G + 1, CZ + 32, CX + s * 4, G + 5, CZ + 36, 'gilded_panel'); g.box(CX + s * 4, G + 1, CZ + 33, CX + s * 4, G + 4, CZ + 35, 'air')

def crypt_lights(g):
    for deg in range(5, 360, 10):
        for r in (31, 41): x, z = at_(deg, r); g.light(x, CRYPT + 5, z, 12)

def vault(g):
    """Under the trophies: a black well, and at its north side a clock whose face is the door."""
    F = VAULT; g.cyl(CX, F - 4, CZ, 24, G - F, 'night_marble'); g.cyl(CX, F + 1, CZ, 20, 30, 'air'); g.disc(CX, F, CZ, 20, 'black_glazed_terracotta'); g.disc(CX, F, CZ, 19, 'night_marble'); g.ring(CX, F, CZ, 16, 'brass'); g.ring(CX, F, CZ, 9, 'brass')
    band(g, 0, 19, F, F, 'star_pane', lambda a, Y, r: (np.floor(r * 3.3 + a * 1.7) % 23 == 0) & (np.floor(a / 7 + r) % 5 == 1))
    for k in range(24):
        deg = k * 15 + 7.5; x, z = at_(deg, 19.6); g.box(x, F + 1, z, x, F + 30, z, 'night_marble')
        if off(deg, 0) > 28: band(g, 20, 21.2, F + 1, F + 22, 'card_drawers', lambda a, Y, r: (off(a, k * 15) < 5.5) & ((Y - F) % 8 > 1))
    for y in (F + 9, F + 17, F + 25): band(g, 19.4, 20.8, y, y, 'brass')
    # windows from the trophy ring
    for deg in range(45, 330, 45): band(g, 20, 27, CRYPT + 2, CRYPT + 5, 'air', lambda a, Y, r: off(a, deg) * r * .01745 < 1.8); band(g, 23, 24, CRYPT + 2, CRYPT + 5, 'shutter', lambda a, Y, r: off(a, deg) * r * .01745 < 1.8)
    # the clock
    z, y = CZ - 17, F + 6; g.box(CX - 8, F + 1, CZ - 21, CX + 8, F + 15, z, 'night_marble'); d = lambda X, Y: np.hypot(X - CX, Y - y)
    g.where(CX - 9, F + 1, z - 1, CX + 9, F + 16, z + 1, lambda X, Y, Z: d(X, Y) < 7.4, 'gilded_panel'); g.where(CX - 9, F + 1, z - 1, CX + 9, F + 16, z + 1, lambda X, Y, Z: d(X, Y) < 6.4, 'marble'); g.where(CX - 9, F + 1, z - 2, CX + 9, F + 16, z + 1, lambda X, Y, Z: d(X, Y) < 4.4, 'air'); g.where(CX - 9, F + 1, z - 2, CX + 9, F + 16, z - 2, lambda X, Y, Z: d(X, Y) < 5.4, 'midnight_pane')
    for k in range(12): a = math.radians(k * 30); g.set(CX + round(5.6 * math.sin(a)), y + round(5.6 * math.cos(a)), z + 1, 'gallery_lamp' if k % 3 == 0 else 'brass')
    g.box(CX - 3, F + 1, z - 1, CX + 3, F + 1, z + 1, 'night_marble'); [g.set(CX + a, F + 1, z + 2, 'night_marble_stairs[facing=north]') for a in range(-3, 4)]
    g.mark('gate:night_shift', CX, F + 2, z)
    for s in (-1, 1): x = CX + s * 11; g.box(x - 1, F + 1, CZ - 15, x + 1, F + 2, CZ - 14, 'plinth_stone'); g.box(x, F + 3, CZ - 15, x, F + 6, CZ - 15, 'night_marble'); g.box(x - 1, F + 5, CZ - 15, x + 1, F + 5, CZ - 15, 'night_marble'); g.set(x, F + 7, CZ - 15, 'gallery_lamp'); g.box(x + s, F + 3, CZ - 14, x + s, F + 5, CZ - 14, 'brass_rail'); g.set(x + s, F + 6, CZ - 14, 'soul_lantern')
    for a in range(20, 340, 32): x, z = at_(a + 10, 14); g.set(x, F + 1, z, 'soul_lantern' if a % 64 else 'candle[candles=3,lit=true]')
    g.mark('point:night_door', CX, F + 1, CZ - 9); g.set(CX + 7, F + 1, CZ - 9, 'night_board'); g.mark('point:night_board', CX + 7, F + 1, CZ - 9); g.mark('sign:Staff only. You are staff.', CX - 7, F + 2, CZ - 12)
    # the free stair, down through the middle of the clock floor
    a, y, n = math.pi, G - 1.0, 0
    while y > F + .4:
        for r in np.arange(4.6, 7.7, .4): x, z = round(CX + r * math.sin(a)), round(CZ - r * math.cos(a)); q = math.ceil(y - .01); g.box(x, q + 1, z, x, min(q + 4, G - 1), z, 'air'); g.set(x, q, z, f'night_marble_slab[type={"bottom" if q - y > .3 else "top"}]')
        for r in (4.0, 8.2): x, z = round(CX + r * math.sin(a)), round(CZ - r * math.cos(a)); q = math.ceil(y - .01); g.free(x, q, z) and (g.set(x, q, z, 'brass'), g.soft(x, q + 1, z, 'brass_rail'))
        n % 14 == 7 and g.set(round(CX + 8.2 * math.sin(a)), math.ceil(y - .01) + 2, round(CZ - 8.2 * math.cos(a)), 'soul_lantern'); a += .5 / 6.2 / .5 * .5; y -= .25; n += 1
    g.cyl(CX, G - 3, CZ, 8, 3, 'night_marble')
def opening(g, x, y, z):
    """The middle of the clock floor, gone. y is the floor."""
    g.cyl(x, y - 3, z, 7.6, 4, 'air'); g.ring(x, y, z, 9, 'gilded_panel'); a, h = math.pi, y - 1.0
    while h > y - 4:
        for r in np.arange(4.6, 7.7, .4): X, Z = round(x + r * math.sin(a)), round(z - r * math.cos(a)); q = math.ceil(h - .01); g.set(X, q, Z, f'night_marble_slab[type={"bottom" if q - h > .3 else "top"}]')
        a += .25 / 6.2; h -= .125
    g.box(x + 5, y - 3, z, x + 7, y - 3, z, 'brass'); g.ring(x, y + 1, z, 9, 'brass_rail'); g.box(x - 3, y + 1, z + 7, x + 3, y + 1, z + 10, 'air'); [g.box(x + a, y + 1, z + 9, x + a, y + 2, z + 9, 'brass') for a in (-4, 4)]; [g.set(x + a, y + 3, z + 9, 'soul_lantern') for a in (-4, 4)]
@build('night_stair', size=(21, 9, 21), base=(10, 4, 10))
def night_stair(g): opening(g, 10, 4, 10)
change({'attendant': 'done'}, [put('rotunda', 'night_stair')])

def coat_rack(g, x, y, z, n, dz=1):
    cs = ('brown', 'gray', 'green', 'black', 'red', 'blue', 'brown', 'orange', 'white', 'cyan', 'purple')
    for i in range(n): g.set(x, y + 3, z + i * dz, 'dark_oak_fence'); c = cs[(i * 7 + x) % 11]; i % 2 and (g.set(x, y + 2, z + i * dz, f'{c}_wool'), g.set(x, y + 1, z + i * dz, f'{c}_wool'))
    for i in (0, n - 1): g.box(x, y, z + i * dz, x, y + 3, z + i * dz, 'dark_oak_fence')

def shell_outside(g):
    g.cyl(CX, G - 3, CZ, 57, 3, 'plinth_stone'); g.cyl(CX, G, CZ, 56, 1, 'plinth_stone'); g.cyl(CX, G + 1, CZ, 54, 19, 'marble'); g.cyl(CX, G + 20, CZ, 50, SPRING - 20, 'marble')
    for y, r, m in ((1, 55, 'plinth_stone'), (12, 55, 'brass'), (19, 56, 'plinth_stone'), (36, 51, 'plinth_stone'), (49, 51, 'brass'), (62, 52, 'plinth_stone'), (63, 53, 'marble'), (64, 53, 'plinth_stone')): g.ring(CX, G + y, CZ, r, m, t=3)
    g.ring(CX, G + 20, CZ, 55, 'marble', t=1); g.ring(CX, G + 21, CZ, 55, 'brass_rail'); g.ring(CX, G + 65, CZ, 53, 'brass_rail'); g.cyl(CX, G + 20, CZ, 53, 1, COP, t=3)
    for a in range(0, 360, 10):
        x, z = at_(a, 54.6); g.box(x, G + 1, z, x, G + 18, z, 'plinth_stone'); x, z = at_(a + 5, 54); g.box(x, G + 4, z, x, G + 9, z, 'skylight'); g.box(x, G + 14, z, x, G + 17, z, 'skylight'); x, z = at_(a + 5, 53); g.box(x, G + 5, z, x, G + 8, z, 'gallery_lamp'); g.box(x, G + 15, z, x, G + 16, z, 'gallery_lamp')
        x, z = at_(a, 51); g.box(x, G + 21, z, x, G + 61, z, 'plinth_stone')
    for k in range(12):
        for y0, y1 in ((23, 34), (38, 47), (51, 60)): band(g, 46, 51, G + y0, G + y1, 'skylight', lambda a, Y, r: (off(a, k * 30 + 0) * r * .01745 < 2.2 - np.maximum(0, Y - G - y1 + 2) * .8))
        for r in np.arange(51, 57, .5): x, z = at_(k * 30 + 15, r); h = 20 + (57 - r) * 6.2; g.box(x, G + 20, z, x, G + h, z, 'plinth_stone'); g.set(x, G + h + 1, z, COP)
        x, z = at_(k * 30 + 15, 53); g.box(x, G + 65, z, x, G + 68, z, 'plinth_stone'); g.set(x, G + 69, z, 'gallery_lamp')
    # towers, one an hour, each taller than the one before
    for k in (1, 2, 4, 5, 7, 8, 10, 11):
        x, z = map(round, pol(k, 55)); h = 28 + k * 5; g.cyl(x, G - 3, z, 6, 4, 'plinth_stone'); g.cyl(x, G + 1, z, 5, h, 'marble')
        for y in range(6, h - 2, 7):
            g.ring(x, G + y, z, 5, 'plinth_stone' if y % 2 else 'brass')
            for dx, dz in DIRS_: g.box(x + dx * 5, G + y + 2, z + dz * 5, x + dx * 5, G + y + 4, z + dz * 5, 'skylight'); g.set(x + dx * 4, G + y + 3, z + dz * 4, 'gallery_lamp')
        g.ring(x, G + h + 1, z, 6, 'brass', t=3); g.ring(x, G + h + 2, z, 6, 'marble'); [g.box(*at_x(x, z, a, 5), G + h + 2, G + h + 6) for a in ()]
        for a in range(0, 360, 45): px, pz = x + 5 * math.cos(math.radians(a)), z + 5 * math.sin(math.radians(a)); g.box(px, G + h + 2, pz, px, G + h + 6, pz, 'marble')
        g.set(x, G + h + 3, z, 'gallery_lamp'); g.box(x, G + h + 4, z, x, G + h + 7, z, 'chain'); g.ring(x, G + h + 7, z, 6, 'brass', t=2); g.cone(x, G + h + 8, z, 6, 11, COP); g.box(x, G + h + 19, z, x, G + h + 21, z, 'brass'); g.set(x, G + h + 22, z, 'gallery_lamp')
DIRS_ = ((1, 0), (-1, 0), (0, 1), (0, -1))

def dome(g):
    s = RISE / HR; e = lambda X, Y, Z: np.sqrt((X - CX) ** 2 + (Z - CZ) ** 2 + ((Y - G - SPRING) / s) ** 2); box = (CX - 48, G + SPRING, CZ - 48, CX + 48, G + SPRING + RISE + 3, CZ + 48)
    out = lambda X, Y, Z: (e(X, Y, Z) >= HR) & (e(X, Y, Z) < HR + 1.7); h = lambda Y: Y - G - SPRING
    g.where(*box, out, 'midnight_pane'); g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (h(Y) + 3 * np.sin(pa(X, Z) / 17) + rnd(X, Y, Z) * 4 < 21), 'violet_pane'); g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (h(Y) + 3 * np.sin(pa(X, Z) / 23 + 1) + rnd(X, Y, Z) * 3 < 8), 'dusk_pane')
    g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (h(Y) > 9) & (rnd(X, Y, Z) > .975), 'star_pane')
    # two moons, one of them mended, and a shooting star that has not moved since it opened
    dirs = lambda deg, el: np.array([math.cos(el) * math.sin(math.radians(deg)), math.sin(el), -math.cos(el) * math.cos(math.radians(deg))])
    def moon(deg, el, r, m, crack=None):
        v = dirs(deg, math.radians(el)); f = lambda X, Y, Z: np.arccos(np.clip(((X - CX) * v[0] + h(Y) / s * v[1] + (Z - CZ) * v[2]) / np.maximum(1, e(X, Y, Z)), -1, 1)) * HR; g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (f(X, Y, Z) < r), m)
        if crack: g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (f(X, Y, Z) < r) & (np.abs(h(Y) - HR * s * v[1] - np.sin((X - CX) * 1.1) * 1.5) < .8), crack)
        else: g.where(*box, lambda X, Y, Z: out(X, Y, Z) & (f(X, Y, Z) < r) & (rnd(np.floor(X / 2), np.floor(Y / 2), np.floor(Z / 2)) > .75), 'end_stone')
    moon(-22, 38, 8, 'sea_lantern'); moon(48, 30, 5, 'ochre_froglight', 'gilded_panel'); arcs = lambda deg, t, r=HR + .8: (CX + r * math.cos(t) * math.sin(math.radians(deg)), G + SPRING + r * s * math.sin(t), CZ - r * math.cos(t) * math.cos(math.radians(deg)))
    g.fill([arcs(-70 + 30 * q, .75 + .22 * q) for q in np.linspace(0, 1, 60)], 'star_pane')
    for k in range(12): g.fill([arcs(k * 30 + 15, t) for t in np.linspace(0, 1.45, 260)], 'brass')
    for t in (.36, .78, 1.1): g.fill([arcs(a, t) for a in np.arange(0, 360, .6)], 'brass')
    # outside: two hands, a quarter to closing, and they close at six
    for deg, t0, w in ((270, .08, 3.2), (172.5, .62, 4)):
        for o in np.linspace(-w, w, 11): g.fill([(lambda p: (p[0] + (o if 90 < deg < 200 else 0), p[1], p[2] + (0 if 90 < deg < 200 else o)))(arcs(deg, t, HR + 2.4)) for t in np.linspace(t0, 1.44, 260)], 'dark_oak_planks')
    # the lantern on top: a room with a view
    y = G + SPRING + RISE; g.cyl(CX, y - 2, CZ, 12, 3, 'brass'); g.cyl(CX, y - 3, CZ, 6, 4, 'air'); g.tube(CX, y + 1, CZ, 11, 9, 'skylight', t=1)
    for k in range(12): x, z = at_(k * 30, 11); g.box(x, y + 1, z, x, y + 9, z, 'marble')
    g.ring(CX, y + 10, CZ, 12, 'brass', t=2); g.dome(CX, y + 10, CZ, 11, COP, h=8, inside='air'); g.box(CX, y + 18, CZ, CX, y + 24, CZ, 'brass'); g.set(CX, y + 25, CZ, 'gallery_lamp'); g.ring(CX, y + 21, CZ, 2, 'brass')
def ramp_up(g):
    """The last stair hangs from the inside of the sky."""
    s = RISE / HR; y, a, n, due = float(G + SPRING - 1), 180., 0, False; top = G + SPRING + RISE; R = lambda y: max(7.3, HR * math.sqrt(max(0, 1 - ((y + 3 - G - SPRING) / RISE) ** 2)) - 2.6)
    while y < top - .05:
        r = R(y); q = math.ceil(y - .01); low = q - y > .3
        for o in np.arange(-1.3, 1.4, .33): x, z = at_(a, r + o); g.box(x, q + 1, z, x, q + 3, z, 'air'); g.set(x, q, z, f'verde_slab[type={"bottom" if low else "top"}]')
        for o in (-2.1,): x, z = at_(a, r + o); g.free(x, q, z) and (g.set(x, q, z, 'brass'), g.soft(x, q + 1, z, 'brass_rail'))
        due |= n % 40 == 20; x, z = at_(a, r - 2.1)
        if due and g.get(x, q + 1, z) == 'museum:brass_rail': g.set(x, q + 2, z, 'lantern'); due = False
        r2 = R(y + .1); dy = .1; a += math.degrees(math.sqrt(max(.01, (dy / .42) ** 2 - (r - r2) ** 2)) / r); y += dy; n += 1
    return a

@build('rotunda', size=RSIZE, base=RBASE)
def rotunda(g):
    crypt(g); shell_outside(g)
    # --- wings on arcades ---
    for s in (-1, 1):
        a, b = (CX + s * 53, CX + s * 74); x0, x1 = min(a, b), max(a, b)
        g.box(x0, G - 3, CZ - 12, x1, G, CZ + 12, 'plinth_stone'); g.box(x0, G, CZ - 11, x1, G, CZ + 11, 'marble_floor'); g.box(x0, G + 1, CZ - 11, x1, G + 10, CZ + 11, 'air'); g.box(x0, G + 11, CZ - 11, x1, G + 20, CZ + 11, 'marble'); g.box(x0, G + 11, CZ - 12, x1, G + 11, CZ + 12, 'brass')
        for x in range(x0 + (1 if s < 0 else 4), x1 + 1, 6):
            for z in (CZ - 11, CZ + 11): g.column(x, G + 1, z, 10, 'marble', 1, 'plinth_stone')
        for z in (CZ - 5, CZ + 5): g.column(b, G + 1, z, 10, 'marble', 0, 'plinth_stone')
        for x in range(x0 + 5, x1 - 2, 5):
            for z, f in ((CZ - 11, 'north'), (CZ + 11, 'south')): g.window(x, G + 14, z, 3, 4, f, 'skylight', 'plinth_stone', sill=False)
        g.hip(x0, G + 21, CZ - 11, x1, CZ + 11, COP, top=9); g.crates(CX + s * 62, G + 1, CZ - 5, 9); g.lamp_post(CX + s * 66, G + 1, CZ + 3, 4, 'brass_rail', 'lantern', foot='plinth_stone')
        g.table(CX + s * 60, G + 1, CZ + 4, 2, 1, 'dark_oak')
    # --- the north hall. It is being undone from behind ---
    keep = g.a[:, :, 44:57].copy()
    g.box(CX - 25, G - 3, 2, CX + 25, G, 56, 'plinth_stone'); g.box(CX - 24, G + 1, 2, CX + 24, G + 24, 56, 'marble')
    for x in range(CX - 24, CX + 25, 8): g.box(x, G + 1, 2, x, G + 22, 2, 'plinth_stone')
    for z in range(8, 48, 8): [g.box(x, G + 1, z, x, G + 22, z, 'plinth_stone') for x in (CX - 24, CX + 24)]
    for z in range(4, 46, 8): [g.box(x, G + 6, z, x, G + 15, z + 2, 'skylight') for x in (CX - 24, CX + 24)]
    g.hip(CX - 24, G + 25, 2, CX + 24, 56, COP, top=11)
    far = lambda X, Y, Z: rnd(X, Y, Z) * 26 + 20 > Z + (Y - G) * .12
    for old in ('marble', 'plinth_stone', COP, COP + '_stairs', COP + '_slab', 'skylight'):
        ids = [i for i, n in enumerate(g.names, 1) if n.partition('[')[0] == old]; X, Y, Z = np.nonzero(np.isin(g.a[CX - 26:CX + 27, :, :50], ids)); X = X + CX - 26; k = far(X, Y, Z); k2 = k & ((X + Y + Z) % 7 == 0); g.put(X[k], Y[k], Z[k], 'blank_paper'); g.put(X[k2], Y[k2], Z[k2], 'construction_line')
    X, Y, Z = np.nonzero(g.a[:, :, :22]); k = (Y > G + 24) & (rnd(X, Z, Y) * 22 > Z + 2); g.a[X[k], Y[k], Z[k]] = 0
    for x in (CX - 24, CX + 24): g.box(x, G + 25, 2, x, G + 25, 24, 'construction_line')
    g.box(CX, G + 36, 0, CX, G + 36, 26, 'construction_line'); g.line((CX - 24, G + 25, 2), (CX, G + 36, 2), 'construction_line'); g.line((CX + 24, G + 25, 2), (CX, G + 36, 2), 'construction_line')
    part = g.a[:, :, 44:57]; X, Y, Z = np.meshgrid(np.arange(g.size[0]), np.arange(g.size[1]), np.arange(44, 57), indexing='ij'); k = (Y > G + 24) & (pr(X, Z) < 53) & (keep > 0); part[k] = keep[k]
    # the twelfth tower exists only as a drawing
    x, z = CX, 40
    for a in range(0, 360, 45): px, pz = x + round(5 * math.cos(math.radians(a))), z + round(5 * math.sin(math.radians(a))); g.box(px, G + 34, pz, px, G + 92, pz, 'construction_line'); g.line((px, G + 92, pz), (x, G + 112, z), 'construction_line')
    for y in range(36, 93, 8): g.ring(x, G + y, z, 5, 'construction_line')
    # --- the hall ---
    dome(g); g.cyl(CX, G + 1, CZ, 27, 14, 'air'); band(g, 0, HR, G + 13, G + SPRING + 1, 'air')
    g.disc(CX, G, CZ, 28, 'marble_floor'); g.ring(CX, G, CZ, 21, 'brass'); band(g, 21.4, 24.6, G, G, 'mosaic'); g.ring(CX, G, CZ, 9, 'brass'); g.disc(CX, G, CZ, 7, 'verde'); g.ring(CX, G, CZ, 4, 'brass')
    band(g, 27.3, 28.8, G + 1, G + 10, 'gallery_panel'); band(g, 27.3, 28.8, G + 10, G + 11, 'gilded_panel')
    for k in range(12):
        x, z = pol(k + .5, 27); g.cyl(x, G + 1, z, 1, 10, 'marble'); g.cyl(x, G + 1, z, 1, 1, 'brass'); g.cyl(x, G + 10, z, 1, 1, 'brass')
        # twelve piers carry the dome
        x, z = map(round, pol(k + .5, 41)); g.cyl(x, G + 13, z, 2, SPRING - 13, 'verde'); [g.cyl(x, G + y, z, 2.5, 1, 'gilded_panel') for y in (13, 14, 25, 37, 49, 61, 62)]; [g.box(x + dx * 2, G + 15, z + dz * 2, x + dx * 2, G + 60, z + dz * 2, 'plinth_stone') for dx, dz in DIRS_]
    # floors, railings, arches
    band(g, 28, HR + .3, G + 12, G + 12, 'parquet'); band(g, 33.5, 40, G + 12, G + 12, 'marble_floor'); band(g, 35.5, 38, G + 12, G + 12, 'velvet_drape'); band(g, 28, 29.2, G + 12, G + 12, 'brass'); band(g, 28, 29, G + 13, G + 13, 'brass_rail')
    for n, y in enumerate(LEVELS):
        m = ('gallery_panel', 'verde', 'gallery_panel')[n]; band(g, 40, HR + .3, G + y, G + y, 'parquet'); band(g, 40, 41.2, G + y, G + y, 'gilded_panel'); band(g, 40, 41, G + y + 1, G + y + 1, 'brass_rail'); band(g, 41, HR + .3, G + y - 1, G + y - 1, m); band(g, HR, HR + 1.2, G + y + 1, G + y + 11, m)
        band(g, 40, 41.4, G + y - 6, G + y - 1, m, lambda a, Y, r: ((Y - G - y + 6) / 5.2) ** 2 + (np.abs((a % 30) - 0 - 30 * ((a % 30) > 15)) * .7156 / 8.6) ** 2 > 1); band(g, 39.6, 40.4, G + y - 1, G + y - 1, 'gilded_panel')
        for k in range(36):
            if k % 3 != 1: x, z = at_(k * 10 + 5 if False else k * 10, 43.5); g.set(x, G + y - 1, z, 'gallery_lamp')
    band(g, 38.5, HR + .3, G + 63, G + 63, 'marble'); band(g, 38, 39.5, G + 62, G + 63, 'gilded_panel'); band(g, 38.4, 39.4, G + 64, G + 64, 'brass_rail'); band(g, 40, 41.4, G + 56, G + 62, 'plinth_stone', lambda a, Y, r: ((Y - G - 56) / 6.2) ** 2 + (np.abs((a % 30) - 30 * ((a % 30) > 15)) * .7156 / 8.6) ** 2 > 1); band(g, HR, HR + 1.2, G + 13, G + 25, 'gallery_panel'); band(g, HR, HR + 1.2, G + 13, G + 14, 'plinth_stone')
    for a in range(0, 360, 10): x, z = at_(a, 43); g.set(x, G + 62, z, 'gallery_lamp')
    # what hangs and stands along the walls, twelve to a floor
    kinds = list(PICTURES)
    for n, y in enumerate((13, *LEVELS)):
        for k in range(12):
            deg = k * 30; what = (k * 5 + n * 3) % 6 if n else (0, 5, 3)[k % 3]
            if n == 0 and k in (0, 3, 6, 9): continue
            for q in (-9, 9): panel(g, deg + q, G + y + (n > 0), G + y + 8, .6, 'plinth_stone'); x, z = at_(deg + q, 45.4); g.set(x, G + y + 7, z, 'gallery_lamp')
            if what == 0: picture(g, deg, G + y + 3, 9, 6, kinds[(k + n * 4) % 10])
            elif what == 1: panel(g, deg, G + y + 1, G + y + 9, 6, 'bookshelf', lambda u, v: v % 3 != 2); panel(g, deg, G + y + 1, G + y + 9, 6, 'brass', lambda u, v: v % 3 == 2)
            elif what == 2:
                panel(g, deg, G + y + 1, G + y + 9, 5, 'skylight', lambda u, v: v < 9 - np.abs(u) * .9 + 2, r0=45.9)
            elif what == 3: panel(g, deg, G + y + 1, G + y + 9, 5.5, 'card_drawers'); panel(g, deg, G + y + 5, G + y + 5, 5.5, 'brass')
            elif what == 4:
                for i in range(-5, 6): panel(g, deg + i * 1.25, G + y + 2, G + y + 9 - abs(i) // 2 - (i % 2), .5, 'gilded_panel' if i % 2 else 'brass', r0=45.2, r1=46.4)
            else: panel(g, deg, G + y + 1, G + y + 9, 5, 'verde', lambda u, v: np.hypot(u, v - 4) < 5); panel(g, deg, G + y + 1, G + y + 9, 4, 'blank_paper', lambda u, v: np.hypot(u, v - 4) < 4); panel(g, deg, G + y + 5, G + y + 5, 3, 'black_concrete', lambda u, v: u > -.4, r0=45.6); panel(g, deg, G + y + 5, G + y + 8, .4, 'black_concrete', r0=45.6)
            if n:
                x, z = at_(deg + 12.5, 43.5); g.set(x, G + y + 1, z, ('empty_plinth', 'stopped_clock', 'brass_post')[k % 3]); k % 3 == 0 and g.set(x, G + y + 2, z, ('decorated_pot', 'skeleton_skull', 'potted_fern', 'dragon_head')[(k + n) % 4])
                x, z = at_(deg - 5, 43.6); g.soft(x, G + y + 1, z, 'velvet_drape'); x, z = at_(deg - 3.4, 43.6); g.soft(x, G + y + 1, z, 'velvet_drape')
    for deg, ns in CASES.items(): x, z = map(round, at_(deg, 37.4)); big_case(g, x, G + 12, z, ns); x, z = at_(deg, 30.4); g.set(x, G + 13, z, 'exhibit_label'); g.mark(f'point:case_{ns}', x, G + 13, z)
    # stairs through the air
    for a0, y0, a1, y1 in ((90, 12, 0, 26), (270, 12, 180, 26), (30, 26, 120, 38), (210, 26, 300, 38), (330, 38, 60, 50), (150, 38, 240, 50), (90, 50, 0, 63), (270, 50, 180, 63)): flying(g, a0, y0, a1, y1)
    # an armillary, and round it the thing with teeth
    y = G + 52
    for ax, r in (('x', 14), ('z', 13), ('y', 14)): g.ring(CX, y, CZ, r, 'brass', axis=ax)
    g.fill([(CX + 14 * math.cos(t) * .82, y + 14 * math.cos(t) * .57, CZ + 14 * math.sin(t)) for t in np.linspace(0, 6.3, 300)], 'gilded_panel'); g.box(CX, y + 14, CZ, CX, G + SPRING + RISE - 4, CZ, 'chain'); leviathan(g)
    # --- passages and bays ---
    for k in range(12):
        a = math.radians(k * 30); s, c = math.sin(a), -math.cos(a)
        if k in (0, 6): continue
        al = lambda X, Z: (X - CX) * s + (Z - CZ) * c; ac = lambda X, Z: np.abs(-(X - CX) * c + (Z - CZ) * s)
        g.where(CX - 44, G + 1, CZ - 44, CX + 44, G + 8, CZ + 44, lambda X, Y, Z: (al(X, Z) > 25) & (al(X, Z) < 40) & (ac(X, Z) <= 3.6 - (Y > G + 7) * 1.5), 'air'); g.where(CX - 44, G, CZ - 44, CX + 44, G, CZ + 44, lambda X, Y, Z: (al(X, Z) > 25) & (al(X, Z) < 40) & (ac(X, Z) <= 3.6), 'marble_floor')
        x, z = bay_mid(k); g.box(x - 6, G + 1, z - 6, x + 6, G + 10, z + 6, 'air'); g.paste(staged(k, 'covered' if k in (3, 4, 5) else None), x, G, z)
        for dx, dz in ((3, 3), (-3, 3), (3, -3), (-3, -3)): g.set(x + dx, G + 11, z + dz, 'gallery_lamp')
        at = lambda r, o: (round(CX + r * s + o * c), round(CZ + r * c - o * s))
        if k in LINES: g.line((CX + 10 * s, G, CZ + 10 * c), (CX + 34 * s, G, CZ + 34 * c), LINES[k], .7)
        for o in (-3, 3): px, pz = at(29, o); g.set(px, G + 1, pz, 'brass_post')
        px, pz = at(25, 4); g.set(px, G + 1, pz, 'exhibit_label'); g.mark(f'point:label_{k}', px, G + 1, pz)
        px, pz = at(32, 0); g.mark(f'point:bay_{k}', px, G + 1, pz)
    # --- two grand stairs, south to the Cloakroom, north to the terrace ---
    for t in (1, -1):
        z = lambda v: CZ + t * v
        g.box(CX - 9, G + 1, z(19), CX + 9, G + 12, z(29), 'marble'); g.box(CX - 9, G + 12, z(19), CX + 9, G + 12, z(29), 'parquet'); g.box(CX - 9, G + 13, z(19), CX + 9, G + 18, z(30), 'air'); g.box(CX - 4, G + 1, z(18), CX + 4, G + 8, z(29), 'air'); g.box(CX - 3, G + 9, z(18), CX + 3, G + 9, z(29), 'air')
        g.box(CX - 4, G + 13, z(19), CX + 4, G + 13, z(19), 'brass_rail'); g.box(CX - 9, G + 11, z(19), CX + 9, G + 11, z(19), 'gilded_panel'); g.box(CX - 1, G + 13, z(20), CX + 1, G + 13, z(29), 'velvet_carpet')
        for q in (-1, 1):
            for i in range(12):
                g.box(CX + q * 5, G + 1, z(18 - i), CX + q * 8, G + 11 - i, z(18 - i), 'marble'); g.box(CX + q * 5, G + 12 - i, z(18 - i), CX + q * 8, G + 12 - i, z(18 - i), f'verde_stairs[facing={"south" if t > 0 else "north"}]'); g.box(CX + q * 5, G + 13 - i, z(18 - i), CX + q * 8, G + 17 - i, z(18 - i), 'air')
                for x in (4, 9): g.box(CX + q * x, G + 1, z(18 - i), CX + q * x, G + 12 - i, z(18 - i), 'marble'); g.set(CX + q * x, G + 13 - i, z(18 - i), 'brass_rail'); i % 4 == 3 and g.set(CX + q * x, G + 14 - i, z(18 - i), 'lantern')
            g.box(CX + q * 9, G + 13, z(19), CX + q * 9, G + 13, z(27), 'brass_rail')
            for x in (4, 9): g.box(CX + q * x, G + 1, z(6), CX + q * x, G + 3, z(6), 'plinth_stone'); g.set(CX + q * x, G + 4, z(6), 'gallery_lamp')
        g.box(CX - 1, G + 1, z(10), CX + 1, G + 1, z(29), 'velvet_carpet')
    # --- on the terrace in the south: the Cloakroom ---
    y = G + 13
    for deg in (152, 208): band(g, 29.2, HR, G + 13, G + 21, 'skylight', lambda a, Y, r: off(a, deg) * r * .01745 < .75); band(g, 29.2, HR, G + 22, G + 22, 'brass', lambda a, Y, r: off(a, deg) * r * .01745 < .9); band(g, 34.6, 38.4, G + 13, G + 17, 'shutter', lambda a, Y, r: off(a, deg) * r * .01745 < .75); band(g, 33.6, 39.4, G + 13, G + 18, 'brass', lambda a, Y, r: (off(a, deg) * r * .01745 < .75) & ((r < 34.6) | (r >= 38.4) | (Y > G + 17)))
    for s, n in ((-1, 'w'), (1, 'e')): x, z = at_(180 - s * 28, 36.5); g.mark(f'point:hall_gate_{n}', x, y, z)
    g.box(CX - 9, y, CZ + 28, CX + 9, y, CZ + 28, 'brass_rail'); [(g.box(CX + a, y, CZ + 28, CX + a, y + 2, CZ + 28, 'brass'), g.set(CX + a, y + 3, CZ + 28, 'gallery_lamp')) for a in (-4, 4)]; g.box(CX - 3, y, CZ + 28, CX + 3, y + 1, CZ + 28, 'shutter')
    g.mark('point:hall_gate', CX, y, CZ + 28)
    for s, n in ((-1, 'a'), (1, 'b')):
        x = CX + s * 12; g.set(x, y + 1, CZ + 33, 'bell_rope'); g.box(x, y + 2, CZ + 33, x, y + 3, CZ + 33, 'chain'); g.set(x, y + 4, CZ + 33, 'bell[attachment=ceiling]'); g.box(x, y + 5, CZ + 33, x, next((k for k in range(y + 6, g.size[1]) if not g.free(x, k, CZ + 33)), G + 51) - 1, CZ + 33, 'chain'); g.mark(f'point:hall_bell_{n}', x, y, CZ + 33); g.mark(f'sign:Rope {1 if s < 0 else 2}', x, y + 3, CZ + 32); g.disc(x, G + 12, CZ + 33, 1.5, 'gilded_panel')
    g.box(CX - 5, y, CZ + 36, CX + 5, y + 1, CZ + 45, 'marble'); g.box(CX - 5, y + 1, CZ + 36, CX + 5, y + 1, CZ + 45, 'parquet'); [g.box(CX - 3, y + i, CZ + 34 + i, CX + 3, y + i, CZ + 34 + i, 'verde_stairs[facing=south]') for i in (0, 1)]; g.box(CX - 3, y, CZ + 35, CX + 3, y, CZ + 35, 'marble')
    for q in (-5, 5): g.box(CX + q, y + 2, CZ + 36, CX + q, y + 2, CZ + 42, 'brass_rail'); g.box(CX + q, y, CZ + 35, CX + q, y + 2, CZ + 35, 'plinth_stone'); g.set(CX + q, y + 3, CZ + 35, 'gallery_lamp')
    g.box(CX - 2, y + 2, CZ + 38, CX + 2, y + 2, CZ + 40, 'brown_carpet'); g.set(CX, y + 2, CZ + 38, 'yellow_carpet'); g.set(CX - 1, y + 2, CZ + 39, 'yellow_carpet'); g.set(CX + 1, y + 2, CZ + 39, 'yellow_carpet'); g.mark('spawn', CX, y + 2, CZ + 39); g.mark('point:doormat', CX + 3, y + 2, CZ + 41)
    # the way home, in the wall behind the mat
    g.box(CX - 4, G + 13, CZ + 44, CX + 4, G + 24, CZ + 49, 'plinth_stone'); g.box(CX - 3, y + 2, CZ + 43, CX + 3, G + 23, CZ + 45, 'air'); g.box(CX - 3, y + 1, CZ + 43, CX + 3, y + 1, CZ + 48, 'marble_floor'); g.arch(CX, y + 2, CZ + 46, 5, 7, 'gilded_panel', 'north', 2); g.mark('gate:firstmark', CX, y + 2, CZ + 47); g.box(CX - 3, y + 2, CZ + 48, CX + 3, y + 9, CZ + 48, 'midnight_pane'); g.mark('sign:Way out. Firstmark, by the First Stone.', CX + 3, y + 3, CZ + 44)
    # the counter and four hundred coats
    g.box(CX - 15, y, CZ + 35, CX - 9, y, CZ + 35, 'dark_oak_planks'); g.box(CX - 15, y + 1, CZ + 35, CX - 9, y + 1, CZ + 35, 'dark_oak_slab[type=bottom]'); g.box(CX - 9, y, CZ + 35, CX - 9, y, CZ + 40, 'dark_oak_planks'); g.box(CX - 9, y + 1, CZ + 35, CX - 9, y + 1, CZ + 40, 'dark_oak_slab[type=bottom]'); g.set(CX - 9, y + 1, CZ + 35, 'lantern'); g.set(CX - 12, y + 1, CZ + 35, 'potted_red_tulip')
    for x in (CX - 12, CX - 14, CX - 16): coat_rack(g, x, y, CZ + 38, 6 if x > CX - 15 else 4)
    g.mark('npc:cloakroom', CX - 11, y, CZ + 37); g.mark('sign:Coats left. Umbrellas left. Chalk left, and whoever is holding it.', CX - 9, y + 2, CZ + 38)
    # lost and found: shelves, a hatch, a man who has it all written down
    g.box(CX + 9, y, CZ + 35, CX + 15, y, CZ + 35, 'dark_oak_planks'); g.box(CX + 9, y + 1, CZ + 35, CX + 15, y + 1, CZ + 35, 'dark_oak_slab[type=bottom]'); g.box(CX + 9, y, CZ + 36, CX + 9, y, CZ + 40, 'dark_oak_planks'); g.box(CX + 9, y + 1, CZ + 36, CX + 9, y + 1, CZ + 40, 'dark_oak_slab[type=bottom]'); g.set(CX + 15, y + 1, CZ + 35, 'lantern')
    for i, t in enumerate(('decorated_pot', 'lantern', 'skeleton_skull', 'potted_cactus', 'cake', 'bell[attachment=floor]', 'candle[candles=2]', 'brewing_stand', 'flower_pot', 'conduit')): g.set(CX + 11 + i % 5, y + 1 + 2 * (i // 5), CZ + 41, t); g.set(CX + 11 + i % 5, y + 2 * (i // 5), CZ + 41, 'dark_oak_planks')
    g.mark('npc:lost_property', CX + 12, y, CZ + 38); g.mark('sign:Lost Property. Found, mostly.', CX + 9, y + 2, CZ + 38); g.set(CX + 8, y, CZ + 32, 'letterbox'); g.mark('point:letterbox', CX + 8, y, CZ + 32)
    for a in (160, 200): x, z = map(round, at_(a, 31.5)); g.box(x - 1, y, z, x + 1, y, z, 'velvet_drape')
    # --- the terrace: into the wings ---
    for s in (-1, 1):
        a, b = CX + s * 45, CX + s * 55; g.box(a, G + 13, CZ - 2, b, G + 17, CZ + 2, 'air'); g.box(a, G + 12, CZ - 2, b, G + 12, CZ + 2, 'parquet'); g.box(a, G + 13, CZ, b, G + 13, CZ, 'velvet_carpet'); g.arch(CX + s * 46, G + 13, CZ, 5, 6, 'gilded_panel', 'west' if s > 0 else 'east', 2)
        for x in (48, 53): g.set(CX + s * x, G + 18, CZ, 'gallery_lamp'); g.set(CX + s * x, G + 13, CZ - 2, 'stopped_clock' if s < 0 else 'empty_plinth')
        x0, x1 = sorted((CX + s * 55, CX + s * 72)); g.box(x0, G + 13, CZ - 9, x1, G + 18, CZ + 9, 'air'); g.box(x0, G + 12, CZ - 9, x1, G + 12, CZ + 9, 'parquet')
        for x in range(x0 + 2, x1, 5): [g.set(x, G + 19, z, 'gallery_lamp') for z in (CZ - 6, CZ, CZ + 6)]
    small = Grid((17, 7, 19), base=(0, 0, 0)); small_room(small); g.paste(small, SX, SY, SZ); g.box(SX + 17, SY + 1, CZ - 2, SX + 18, SY + 5, CZ + 2, 'air')
    g.mark('sign:Colm Reeve. A ladder. A Tuesday.', SX + 3, SY + 1, SZ + 6); g.mark('sign:Marta Hask. The left hand. Gloves were on the peg.', SX + 13, SY + 1, SZ + 12); g.mark('point:small_room', SX + 11, SY + 1, SZ + 9); g.mark('point:museum:unsent_warnings:1', SX + 8, SY + 1, SZ + 13)
    # the reading room, east
    ex = CX + 55
    for z, f in ((CZ - 9, 'south'), (CZ + 9, 'north')): [g.shelf(x, G + 13, z, 3, 4, f) for x in (ex + 2, ex + 7, ex + 12)]
    for z in (CZ - 4, CZ + 4): g.table(ex + 5, G + 13, z, 4, 1, 'dark_oak'); g.table(ex + 12, G + 13, z, 3, 1, 'dark_oak'); g.set(ex + 7, G + 14, z, 'lantern')
    g.rug(ex + 4, G + 13, CZ - 1, ex + 14, CZ + 1, 'green'); g.box(ex + 17, G + 14, CZ - 2, ex + 17, G + 17, CZ + 2, 'brass'); g.box(ex + 17, G + 15, CZ - 1, ex + 17, G + 16, CZ + 1, 'gallery_panel')
    g.mark('sign:The Founder. Would not sit still.', ex + 16, G + 14, CZ); g.mark('chest:exhibit', ex + 16, G + 13, CZ - 8); g.mark('point:museum:unsent_warnings:2', ex + 15, G + 13, CZ + 7); g.mark('point:reading_room', ex + 9, G + 13, CZ)
    # --- twelve o'clock: the last exhibit ---
    g.box(CX - 22, G + 1, 5, CX + 22, G + 21, 47, 'air'); g.box(CX - 23, G + 1, 3, CX - 23, G + 21, 48, 'blank_paper'); g.box(CX + 23, G + 1, 3, CX + 23, G + 21, 48, 'blank_paper'); g.box(CX - 23, G + 1, 4, CX + 23, G + 21, 4, 'blank_paper'); g.box(CX - 23, G + 22, 4, CX + 23, G + 22, 48, 'blank_paper')
    for x in range(CX - 18, CX + 19, 9): [g.set(x, G + 22, z, 'gallery_lamp') for z in range(9, 46, 9)]
    g.box(CX - 4, G + 1, 46, CX + 4, G + 8, CZ - 25, 'air'); g.box(CX - 3, G + 9, 46, CX + 3, G + 9, CZ - 25, 'air'); g.box(CX - 4, G, 48, CX + 4, G, CZ - 26, 'marble_floor'); g.box(CX - 1, G + 1, 48, CX + 1, G + 1, CZ - 26, 'velvet_carpet')
    for z in range(50, CZ - 26, 6): [g.set(CX + dx, G + 5, z, 'gallery_lamp') for dx in (-5, 5)]
    g.paste(last(0), LX, G, LZ); m = Grid((45, 9, 7), base=(0, 0, 0)); mood(m, None); g.paste(m, LX, G, LZ + 36)
    for x in range(CX - 20, CX + 21): g.soft(x, G + 1, 47, 'rope_barrier') if abs(x - CX) > 2 else None
    g.set(CX + 4, G + 1, CZ - 27, 'exhibit_label'); g.mark('point:label_12', CX + 4, G + 1, CZ - 27); g.mark('point:last_exhibit', CX, G + 1, 40)
    g.set(LX + 11, G + 1, LZ + 27, 'exhibit_label'); g.mark('point:label_door', LX + 11, G + 1, LZ + 27); g.mark('item:small_button', LX + 8, G + 1, LZ + 27); g.mark('point:last_a', LX + 11, G + 1, LZ + 16); g.mark('point:last_b', LX + 30, G + 1, LZ + 16); g.mark('point:last_c', LX + 20, G + 1, LZ + 21); g.mark('point:museum:unsent_warnings:3', LX + 28, G + 1, LZ + 19)
    # --- six o'clock, below: the lobby towards the Grounds ---
    g.box(CX - 20, G - 3, CZ + 48, CX + 20, G, CZ + 73, 'plinth_stone'); g.box(CX - 18, G + 1, CZ + 48, CX + 18, G + 15, CZ + 64, 'marble'); g.box(CX - 16, G + 1, CZ + 50, CX + 16, G + 11, CZ + 62, 'air'); g.box(CX - 16, G, CZ + 50, CX + 16, G, CZ + 62, 'parquet')
    g.box(CX - 3, G + 1, CZ + 19, CX + 3, G + 7, CZ + 50, 'air'); g.box(CX - 3, G, CZ + 26, CX + 3, G, CZ + 50, 'marble_floor'); g.box(CX - 1, G + 1, CZ + 27, CX + 1, G + 1, CZ + 48, 'velvet_carpet')
    for z in (CZ + 30, CZ + 38, CZ + 46): [g.set(CX + dx, G + 5, z, 'gallery_lamp') for dx in (-4, 4)]
    for x in (CX - 12, CX - 4, CX + 4, CX + 12): [g.set(x, G + 12, z, 'gallery_lamp') for z in (CZ + 52, CZ + 59)]
    for s in (-1, 1):
        for z in (CZ + 53, CZ + 57, CZ + 61): g.set(CX + s * 4, G + 1, z, 'brass_post'); z < CZ + 60 and g.box(CX + s * 4, G + 1, z + 1, CX + s * 4, G + 1, z + 3, 'rope_barrier')
        g.box(CX + s * 15, G + 1, CZ + 51, CX + s * 15, G + 3, CZ + 61, 'card_drawers'); g.box(CX + s * 9, G + 1, CZ + 55, CX + s * 11, G + 1, CZ + 57, 'plinth_stone')
    g.line((CX - 11, G + 2, CZ + 56), (CX - 9, G + 6, CZ + 56), 'old_bone'); g.sphere(CX + 10, G + 4, CZ + 56, 1.8, mix(('blue_concrete', 3), ('green_concrete', 2))); g.set(CX, G + 1, CZ + 51, 'exhibit_label') if False else None
    g.mark('sign:Down: what you have beaten. Up: what you have not.', CX + 3, G + 2, CZ + 31); g.arch(CX, G + 1, CZ + 64, 5, 7, 'plinth_stone', 'south', 3)
    # portico. The fourth column has never reached the floor
    for i, x in enumerate(range(CX - 15, CX + 16, 6)): g.cyl(x, G + 1 if i != 3 else G + 6, CZ + 70, 1, 13 if i != 3 else 8, 'marble'); g.cyl(x, G + 13, CZ + 70, 1.6, 1, 'plinth_stone'); g.cyl(x, G + 1 if i != 3 else G + 6, CZ + 70, 1.6, 1, 'plinth_stone')
    g.box(CX - 18, G + 14, CZ + 64, CX + 18, G + 15, CZ + 72, 'plinth_stone'); g.box(CX - 18, G + 16, CZ + 50, CX + 18, G + 16, CZ + 72, 'marble')
    g.where(CX - 18, G + 17, CZ + 50, CX + 18, G + 26, CZ + 72, lambda X, Y, Z: np.abs(X - CX) <= 18 - (Y - G - 17) * 2, COP); g.where(CX - 18, G + 17, CZ + 71, CX + 18, G + 25, CZ + 72, lambda X, Y, Z: np.abs(X - CX) <= 16 - (Y - G - 17) * 2, 'marble')
    for x in (CX - 12, CX - 6, CX + 6, CX + 12): g.set(x, G + 13, CZ + 67, 'gallery_lamp')
    for i in range(3): g.box(CX - 18, G - i, CZ + 73 + i, CX + 18, G - i, CZ + 73 + i, 'plinth_stone_stairs[facing=north]')
    # the sixth tower carries the big clock: a quarter to six
    g.box(CX - 6, G + 17, CZ + 51, CX + 6, G + 60, CZ + 62, 'marble'); [g.box(CX + a, G + 17, CZ + b, CX + a, G + 60, CZ + b, 'plinth_stone') for a in (-6, 6) for b in (51, 62)]; g.box(CX - 7, G + 61, CZ + 50, CX + 7, G + 61, CZ + 63, 'brass'); g.pyramid(CX, G + 62, CZ + 56.5, 7, 13, COP); g.box(CX, G + 75, CZ + 56, CX, G + 79, CZ + 56, 'brass')
    for y in (30, 38): g.walls(CX - 6, G + y, CZ + 51, CX + 6, G + y, CZ + 62, 'brass'); g.box(CX - 1, G + y - 6, CZ + 62, CX + 1, G + y - 2, CZ + 62, 'skylight')
    z = CZ + 63; g.where(CX - 7, G + 43, z, CX + 7, G + 57, z, lambda X, Y, Z: np.hypot(X - CX, Y - G - 50) <= 7.2, 'gallery_lamp'); g.ring(CX, G + 50, z, 7, 'brass', axis='z'); g.box(CX - 1, G + 50, z, CX - 5, G + 50, z, 'black_concrete'); g.box(CX, G + 46, z, CX, G + 50, z, 'black_concrete')
    # --- the way down, the way up ---
    vault(g); crypt_stairs(g); crypt_lights(g); [g.box(CX - 7, G + SPRING + RISE - 2, CZ + d, CX + 7, G + SPRING + RISE - 2, CZ + d, 'brass') for d in (0, 4)]; g.box(CX - 3, G + SPRING + RISE - 1, CZ + 4, CX + 3, G + SPRING + RISE - 1, CZ + 4, 'air'); g.box(CX, G + SPRING + RISE - 4, CZ, CX, G + SPRING + RISE - 3, CZ, 'chain'); last_a = ramp_up(g); g.rail(CX - 48, G + SPRING - 1, CZ - 48, CX + 48, G + SPRING + RISE - 1, CZ + 48, 'brass_rail', 'brass', 'verde_slab'); y = G + SPRING + RISE; band(g, 8.7, 11, y, y, 'marble_floor'); band(g, 5, 8.7, y, y, 'marble_floor', lambda a, Y, r: off(a, last_a + 20) < 18); [g.set(*(lambda q: (q[0], y + 1, q[1]))(at_(a, 8.2)), 'brass_rail') for a in range(0, 360, 4) if off(a, last_a) > 24]; g.rail(CX - 9, y, CZ - 9, CX + 9, y, CZ + 9, 'brass_rail', on='marble_floor')
    g.set(CX - 5, y + 1, CZ - 5, 'chest') if False else None; x, z = at_(last_a + 150, 9.6); g.mark('point:lantern', x, y + 1, z); x, z = at_(last_a + 190, 9.6); g.mark('chest:lantern', x, y + 1, z); x, z = at_(last_a + 100, 9.6); g.mark('sign:Somebody stood here, measured the sky with a piece of string, and hummed.', x, y + 2, z)
    # --- people and their desks ---
    x, z = CX - 15, CZ - 5; g.box(x, G + 1, z - 2, x, G + 1, z + 2, 'dark_oak_slab[type=top]'); g.set(x, G + 2, z - 2, 'lantern'); g.set(x, G + 2, z + 2, 'potted_white_tulip'); g.set(x, G + 2, z + 1, 'decorated_pot'); g.mark('npc:curator', x - 2, G + 1, z); g.mark('sign:Sealed votes from absent friends go in the box.', x, G + 3, z + 1)
    for a in (15, 75, 105, 165, 195, 255, 345): x, z = at_(a, 22.6); g.free(x, G + 1, z) and g.free(x, G + 3, z) and g.lamp_post(round(x), G + 1, round(z), 3, 'brass_rail', 'lantern', foot='plinth_stone')
    g.set(CX - 14, G + 1, CZ + 10, 'lectern[facing=east]'); g.mark('npc:cataloguer', CX - 16, G + 1, CZ + 10); x, z = map(round, pol(11, 29)); g.mark('npc:crane', x, G + 1, z); g.mark('point:night_guard', CX + 13, G + 1, CZ + 9); g.mark('point:reader_a', CX + 14, G + 1, CZ - 7); g.mark('point:reader_b', CX - 13, G + 1, CZ + 14)
    g.set(CX + 4, G + 1, CZ - 21, 'exhibit_label'); g.mark('point:label_0', CX + 4, G + 1, CZ - 21)
    x, z = bay_mid(2)
    for i, n in enumerate(('sun', 'tea', 'moon')): g.set(x + 3, G + 1, z - 4 + 4 * i, 'turnstile'); g.mark(f'point:in_fut_{n}', x + 2, G + 1, z - 4 + 4 * i)
    # places on the galleries
    for name, deg, r, h in (('older', 100, 43.4, 39), ): x, z = at_(deg, r); g.mark(f'point:{name}', x, G + h, z)
    for name, deg, r, h in (('older', 100, 43.4, 39), ('sky_painter', 130, 43.4, 39), ('tot_bones', 5, 41.8, 27), ('tot_books', 283, 43.4, 27), ('tot_cat', 215, 43.4, 13), ('polisher', 166, 31.5, 13), ('tour_guide', 60, 32, 13), ('winder', 252, 17, 1)): x, z = at_(deg, r); g.mark(f'npc:{name}', x, G + h, z)
    x, z = at_(262, 15); g.set(x, G + 1, z, 'race_post'); g.mark('point:race', x, G + 1, z); g.set(CX + 14, G + 13, CZ + 39, 'strongbox'); g.mark('point:strongbox', CX + 14, G + 13, CZ + 39); g.mark('npc:tot_last', CX + 3, G + 1, 52)
    x, z = at_(100, 43.6); g.set(x, G + 39, z, 'visitors_bench')
    g.mark('point:orrery', CX, G + 52, CZ); x, z = at_(3, 42); g.set(x, G + 51, z, 'whale_bell'); g.mark('point:whale_bell', x, G + 51, z)
    # light in all that air
    for h in (6, 14, 22, 33, 44, 55, 66, 78, 90, 102):
        for x in range(CX - 40, CX + 41, 10):
            for z in range(CZ - 40, CZ + 41, 10):
                if math.hypot(x - CX, z - CZ) < (25 if h < 12 else 39 if h < 64 else HR * math.sqrt(max(0, 1 - ((h + 3 - SPRING) / RISE) ** 2)) - 3): g.light(x, G + h, z, 15)


# ======================================================================================================================
# Landmarks on the Grounds
# ======================================================================================================================
def mat(g, name, x, y, z): g.box(x - 1, y, z - 1, x + 1, y, z + 1, 'slow_mat'); g.mark(f'point:{name}', x, y, z)
def door_in(g, name, x, y, z): g.set(x, y, z, 'turnstile'); g.mark(f'point:in_{name}', x, y, z + 1)

@build('ferry', size=(62, 36, 50), base=(31, 0, 24))
def ferry(g):
    """The boat on its side, and over it the wave that put it there. It has not finished falling."""
    ox, oz = 6, 4; B = lambda x0, y0, z0, x1, y1, z1, m: g.box(x0 + ox, y0, z0 + oz, x1 + ox, y1, z1 + oz, m); S = lambda x, y, z, m: g.set(x + ox, y, z + oz, m)
    g.where(1, 0, 1, 60, 0, 48, lambda X, Y, Z: ((X - 31) / 28) ** 2 + ((Z - 22) / 20) ** 2 < 1 + .12 * np.sin(X), mix(('coarse_dirt', 3), ('clipped_lawn', 5), ('gravel', 1)))
    B(12, 1, 16, 34, 9, 16, 'oak_planks'); B(12, 1, 15, 34, 9, 14, 'spruce_planks'); B(13, 2, 14, 33, 8, 13, 'spruce_planks'); B(10, 3, 14, 11, 7, 16, 'spruce_planks'); B(35, 3, 14, 36, 7, 16, 'spruce_planks')
    for x in range(12, 35, 4): B(x, 9, 17, x, 9, 18, 'oak_fence')
    B(12, 9, 19, 34, 9, 19, 'oak_fence'); B(12, 1, 17, 34, 1, 18, 'oak_slab[type=bottom]'); B(22, 4, 17, 24, 6, 18, 'barrel[facing=south]')
    # the wave: thin glass, curling over the hull, foam on its lip, a fish that will be surprised
    def crest(X): return 17 + 7 * np.exp(-((X - 31) / 14) ** 2) + np.sin(X * .7) * .8
    for z0, y0, y1 in ((9, 1, 1), ):
        for t in np.linspace(0, 1, 90):
            a = t * 1.35 * math.pi; z = 15 - 7 * math.cos(a * .55) + 9 * t ** 3; 
            for x in range(6, 57): h = crest(x); y = h * math.sin(min(a, 2.2) * .62) if t < .8 else h * math.sin(2.2 * .62) - (t - .8) * 24; zz = 6 + 10 * t ** 1.6 + 3 * math.sin(x * .35); g.set(x, max(1, y), zz, 'white_stained_glass' if t > .9 else ('light_blue_stained_glass', 'blue_stained_glass', 'cyan_stained_glass')[int(x * .4 + t * 9) % 3]); t > .93 and (x * 7) % 5 < 2 and g.set(x, max(1, y - 1), zz + 1, 'white_wool')
    for x, y, z in ((18, 21, 20), (27, 25, 23), (38, 22, 22), (46, 17, 21), (33, 17, 27), (22, 14, 28), (41, 12, 29)): g.sphere(x, y, z, .9 + (x % 3) * .3, 'light_blue_stained_glass')
    g.box(33, 20, 21, 36, 21, 21, 'orange_terracotta'); g.set(37, 21, 21, 'orange_terracotta'); g.set(37, 20, 21, 'orange_terracotta'); g.set(33, 21, 22, 'black_concrete')
    # a brass cradle and the ribs of a shed that keeps the rain out of the river
    for z in (4, 18, 32, 44): g.fill([(31 + 29 * math.cos(t), 1 + 31 * math.sin(t), z) for t in np.linspace(0, math.pi, 260)], 'brass'); [g.box(31 + a * 29, 1, z, 31 + a * 29, 4, z, 'plinth_stone') for a in (-1, 1)]; g.set(31, 31, z, 'gallery_lamp')
    for t in np.linspace(.2, math.pi - .2, 11): g.line((31 + 29 * math.cos(t), 1 + 31 * math.sin(t), 4), (31 + 29 * math.cos(t), 1 + 31 * math.sin(t), 44), 'brass')
    g.line((42, 5, 19), (52, 1, 28), 'chain'); g.box(11, 1, 14, 11, 7, 14, 'stripped_oak_log'); g.line((11, 7, 14), (18, 4, 19), 'chain')
    for x in range(8, 41, 4): S(x, 1, 31, 'brass_post'); B(x + 1, 1, 31, x + 3, 1, 31, 'rope_barrier')
    B(23, 1, 31, 26, 1, 31, 'air'); S(28, 1, 27, 'exhibit_label'); g.mark('point:label_ferry', 28 + ox, 1, 27 + oz); door_in(g, 'ferry', 25 + ox, 1, 24 + oz); g.lamp_post(20 + ox, 1, 28 + oz); g.lamp_post(31 + ox, 1, 28 + oz)
    g.box(48, 1, 36, 52, 4, 40, 'gallery_panel'); g.box(49, 1, 37, 51, 3, 39, 'air'); g.box(48, 2, 37, 48, 3, 39, 'air'); g.hip(47, 5, 35, 53, 41, COP, top=3); g.set(48, 1, 38, 'gallery_panel'); g.set(50, 3, 38, 'lantern'); g.mark('sign:Tickets. Return only.', 47, 3, 38)
    B(15, 1, 28, 17, 1, 28, 'oak_stairs[facing=south]'); g.mark('npc:visitor_nine', 16 + ox, 1, 27 + oz); g.mark('point:museum:unsent_warnings:4', 38 + ox, 1, 18 + oz)
@build('lighthouse', size=(96, 104, 96), base=(48, 0, 48))
def lighthouse(g):
    """The sea has gone, and the boats have not been told. They still ride at the height where it was."""
    c, SEA, TOP = 48, 32, 62; R = lambda y: 12 - y * .06; rock = mix(('stone', 4), ('andesite', 3), ('dead_brain_coral_block', 1), ('tuff', 1))
    g.where(4, 0, 4, 92, 9, 92, lambda X, Y, Z: np.hypot(X - c, Z - c) < 36 - Y * 2.9 + 4 * np.sin(np.arctan2(X - c, Z - c) * 5 + 1) + 2 * np.sin(X * .7) * np.cos(Z * .6), rock)
    for a, r, h in ((25, 31, 16), (70, 34, 10), (115, 29, 20), (155, 35, 9), (215, 32, 13), (250, 28, 22), (300, 33, 12), (335, 36, 8)): x, z = c + r * math.sin(math.radians(a)), c - r * math.cos(math.radians(a)); g.where(x - 7, 0, z - 7, x + 7, h, z + 7, lambda X, Y, Z: np.hypot(X - x, Z - z) < (h - Y) * .32 + 1.2 + np.sin(Y * 1.3 + a) * .8, rock)
    g.box(c - 3, 1, c + 9, c + 3, 12, c + 47, 'air'); g.box(c - 3, 0, c + 9, c + 3, 0, c + 47, 'stone_bricks')
    # the tower: weed and barnacles up to where the water stood
    for y in range(0, TOP): g.tube(c, y + 1, c, R(y), 1, 'white_concrete' if (y // 8) % 2 else 'red_terracotta', t=1.5)
    g.where(c - 14, 1, c - 14, c + 14, SEA + 2, c + 14, lambda X, Y, Z: (np.abs(np.hypot(X - c, Z - c) - R(Y) - .6) < .9) & (rnd(X, Y, Z) < .62 - (Y - SEA + 6).clip(0, 9) * .07), mix(('dead_tube_coral_block', 3), ('moss_block', 3), ('dead_brain_coral_block', 2), ('prismarine', 2))); g.ring(c, SEA, c, R(SEA) + 1, 'prismarine_bricks')
    g.disc(c, 0, c, 11, 'stone_bricks'); g.arch(c, 1, c + 12, 3, 4, 'plinth_stone', 'south', 4); g.box(c - 1, 1, c + 11, c + 1, 4, c + 11, 'shutter'); g.mark('point:lh_gate', c, 1, c + 11)
    g.box(c - 11, 0, c + 24, c + 11, 0, c + 32, 'stone_bricks'); g.box(c - 11, 1, c + 24, c + 11, 14, c + 32, 'air'); mat(g, 'lh_a', c - 8, 1, c + 28); mat(g, 'lh_b', c + 8, 1, c + 28); [g.lamp_post(x, 1, z) for x in (c - 4, c + 4) for z in (c + 20, c + 36, c + 46)]
    # rooms on the way up: stores, bunk, chart room, and at the old water line a door
    for y, m in ((12, 'spruce_planks'), (22, 'spruce_planks'), (SEA, 'spruce_planks'), (43, 'spruce_planks'), (53, 'spruce_planks')): g.where(c - 12, y, c - 12, c + 12, y, c + 12, lambda X, Y, Z: (np.hypot(X - c, Z - c) < R(y) - 1) & (np.hypot(X - c, Z - c) > 5.6), m)
    g.crates(c + 8, 13, c - 3, 5); g.set(c - 8, 13, c + 2, 'barrel[facing=up]'); g.set(c - 8, 14, c + 2, 'lantern'); g.bed(c + 7, 23, c + 1, 'south', 'blue'); g.shelf(c - 1, 23, c - 8, 3, 3, 'south'); g.set(c + 7, 44, c + 2, 'cartography_table'); g.set(c + 7, 45, c + 2, 'lantern'); g.set(c - 7, 44, c - 2, 'lectern[facing=east]'); g.set(c - 7, 54, c, 'stopped_clock'); g.crates(c + 6, 54, c - 4, 4)
    for y in range(8, TOP - 3, 9): [g.set(c + a, y, c + b, 'gallery_lamp') for a, b in ((9, 4), (-9, -4))]
    for y in (15, 25, 46, 56): [g.window(c + a * round(R(y)), y, c + b * round(R(y)), 1, 3, f, 'skylight', 'plinth_stone', deep=2, sill=False) for a, b, f in ((0, 1, 'south'), (0, -1, 'north'), (-1, 0, 'west'))]
    # jetties into the air, and the boats
    def jetty(a, r0, r1): s, q = math.sin(math.radians(a)), -math.cos(math.radians(a)); [g.set(round(c + s * r + q * w), SEA, round(c + q * r - s * w), 'spruce_planks') for r in np.arange(r0, r1, .5) for w in (-1, -.5, 0, .5, 1)]; [g.box(round(c + s * r + q * w), SEA - 4, round(c + q * r - s * w), round(c + s * r + q * w), SEA + 1, round(c + q * r - s * w), 'spruce_log') for r in range(int(r0) + 3, int(r1) + 1, 6) for w in (-2, 2)]; [g.set(round(c + s * r + q * -2), SEA + 2, round(c + q * r + s * 2), 'lantern') for r in range(int(r0) + 3, int(r1) + 1, 6)]
    jetty(90, 9, 27); jetty(270, 9, 24)
    for x, f in ((c + round(R(SEA)), 'east'), (c - round(R(SEA)), 'west')): g.box(x - 1, SEA + 1, c, x + 1, SEA + 3, c, 'air'); g.box(x - 2, SEA, c, x + 2, SEA, c, 'spruce_planks')
    def boat(x, z, L, m, along, sail=None, tilt=0):
        w = L * .24
        for t in np.linspace(-1, 1, L * 3):
            for y in range(0, 4):
                h = w * (1 - abs(t) ** 2.4) * (.55 + y * .16)
                for o in np.arange(-h, h + .1, .5):
                    edge = abs(o) > h - .9 or y == 0; X, Z = (x + t * L / 2, z + o) if along == 'x' else (x + o, z + t * L / 2); g.set(round(X), SEA - 2 + y + round(tilt * o), round(Z), (m if y < 3 else 'spruce_planks') if edge else 'air' if y > 1 else 'spruce_planks')
        g.box(x, SEA, z, x, SEA + L, z, 'stripped_spruce_log')
        if sail:
            for y in range(4, L - 1): k = round((L - y) * .5); [g.set(x + (o if along == 'x' else round(math.sin(y * .5))), SEA + y, z + (round(math.sin(y * .5)) + 1 if along == 'x' else o), sail) for o in range(1, k)]
        g.box(x + 1, 1, z + 1, x + 1, SEA - 3, z + 1, 'chain'); g.sphere(x + 1, 1, z + 1, 1.2, 'iron_block')
    boat(c + 34, c, 15, 'blue_terracotta', 'z', 'white_wool'); boat(c - 31, c + 1, 13, 'red_terracotta', 'z', 'orange_wool'); boat(c + 14, c - 33, 11, 'green_terracotta', 'x', 'white_wool', .1); boat(c - 18, c + 32, 9, 'yellow_terracotta', 'x')
    g.box(c + 27, SEA, c - 1, c + 31, SEA, c + 1, 'spruce_planks'); g.box(c + 29, SEA + 1, c - 1, c + 32, SEA + 3, c + 1, 'air'); g.box(c + 30, SEA, c - 1, c + 32, SEA, c + 1, 'spruce_planks'); g.box(c - 28, SEA, c, c - 23, SEA, c + 1, 'spruce_planks'); g.box(c - 29, SEA + 1, c, c - 27, SEA + 3, c + 1, 'air')
    g.mark('chest:crate', c + 34, SEA, c + 3); g.set(c + 34, SEA - 1, c + 3, 'spruce_planks'); g.set(c - 31, SEA, c - 2, 'barrel[facing=up]'); g.set(c - 31, SEA + 1, c - 2, 'lantern'); g.mark('sign:Mind the step. It is thirty-one.', c + 26, SEA + 2, c + 2)
    # the gallery round the lamp, where he works
    for i in range(5): g.cyl(c, TOP - 4 + i, c, R(TOP) + 1 + i * 2, 1, 'plinth_stone' if i % 2 else 'stone_bricks', t=9)
    g.where(c - 6, TOP - 5, c - 6, c + 6, TOP + 1, c + 6, lambda X, Y, Z: np.hypot(X - c, Z - c) < 5.4, 'air'); g.cyl(c, TOP + 1, c, 17, 1, mix(('stone_bricks', 5), ('prismarine_bricks', 1))); g.ring(c, TOP + 1, c, 10, 'brass'); g.where(c - 6, TOP + 1, c - 6, c + 6, TOP + 1, c + 6, lambda X, Y, Z: np.hypot(X - c, Z - c) < 5.4, 'air'); g.ring(c, TOP + 2, c, 17, 'brass_rail'); y = TOP + 2
    g.spiral(c, 1, c, 5, TOP, 'stone_bricks', 'stripped_spruce_log')
    for k in range(8): a = k * math.pi / 4 + .39; g.line((c + 16 * math.sin(a), y, c - 16 * math.cos(a)), (c + 9 * math.sin(a), y + 14, c - 9 * math.cos(a)), 'iron_block'); g.set(round(c + 16 * math.sin(a)), y, round(c - 16 * math.cos(a)), 'gallery_lamp')
    g.cone(c, y + 14, c, 12, 9, 'red_terracotta', r2=1); g.cyl(c, y + 13, c, 12, 1, 'brass', t=2); g.box(c, y + 23, c, c, y + 28, c, 'lightning_rod[facing=up]'); g.set(c, y + 24, c, 'gilded_panel'); g.box(c, y, c, c, y + 5, c, 'air')
    g.sphere(c, y + 10, c, 3, 'gallery_lamp'); [g.ring(c, y + 7 + i, c, 4, 'skylight' if i % 2 else 'brass') for i in range(7)]; g.box(c, y + 13, c, c, y + 14, c, 'chain'); g.light(c + 9, y + 2, c, 15); g.light(c - 9, y + 2, c, 15)
    g.mark('boss:light_man', c, y, c + 11); g.mark('point:lamp_mid', c, y, c); g.mark('rematch:light_man', c - 12, y, c); g.mark('item:entry_4', c + 12, y, c); g.mark('chest:exhibit', c + 8, y, c - 10); g.mark('point:museum:unsent_warnings:5', c, y, c - 13)
    # what the sea left on the floor
    for x, z in ((18, 30), (74, 24), (22, 70), (70, 74)): g.box(x, 1, z, x + 6, 1, z + 2, 'spruce_planks'); g.box(x + 1, 1, z + 1, x + 5, 1, z + 1, 'air'); g.box(x + 3, 1, z + 1, x + 3, 6, z + 1, 'spruce_fence')
    for i in range(26): a, r = i * 2.4, 24 + (i * 7) % 20; x, z = round(c + r * math.sin(a)), round(c - r * math.cos(a)); abs(x - c) > 5 and g.box(x, 1, z, x, 2 + i % 4, z, ('dead_tube_coral_block', 'dead_fire_coral_block', 'dead_bubble_coral_block')[i % 3])
@build('avenue', size=(96, 46, 44), base=(48, 0, 18))
def avenue(g):
    """Forty stands for things that did not happen, under hoops of roses, between two gates that lead nowhere."""
    g.box(2, 0, 11, 93, 0, 24, 'clipped_lawn'); g.box(2, 0, 14, 93, 0, 21, 'gravel'); g.box(2, 0, 16, 93, 0, 19, 'marble_floor')
    odd = ('decorated_pot', 'skeleton_skull', 'bell[attachment=floor]', 'cake', 'lantern', 'dragon_head', 'potted_wither_rose', 'conduit', 'air', 'air')
    for i in range(20):
        for z in (12, 23): x = 5 + int(i * 4.5); g.set(x, 1, z, 'empty_plinth'); o = odd[(i * 3 + z) % 10]; o != 'air' and g.set(x, 2, z, o); i % 5 == 2 and g.set(x + 2, 1, z, 'exhibit_label')
    # hoops over the walk
    for x in range(9, 92, 13):
        g.fill([(x, 1 + 12 * math.sin(t), 17.5 + 8.4 * math.cos(t)) for t in np.linspace(0, math.pi, 90)], 'brass'); g.set(x, 12, 17, 'gallery_lamp'); g.set(x, 12, 18, 'gallery_lamp')
        g.where(x - 1, 2, 7, x + 1, 15, 28, lambda X, Y, Z: (np.abs(np.hypot(Z - 17.5, (Y - 1) * .7) - 8.6) < 1.1) & (rnd(X, Y, Z) < .5), mix(('flowering_azalea_leaves[persistent=true]', 2), ('azalea_leaves[persistent=true]', 3), ('cherry_leaves[persistent=true]', 1)))
    # two gates, each with a chariot nobody won
    for x in (3, 92):
        g.box(x - 1, 1, 8, x + 1, 24, 27, 'marble'); g.box(x - 1, 1, 14, x + 1, 13, 21, 'air'); g.where(x - 1, 13, 14, x + 1, 17, 21, lambda X, Y, Z: np.hypot(Z - 17.5, Y - 13) < 4, 'air'); g.box(x - 1, 19, 7, x + 1, 19, 28, 'brass'); g.box(x - 1, 25, 7, x + 1, 25, 28, 'plinth_stone')
        for z in (8, 12, 23, 27): g.box(x - 1, 1, z, x + 1, 18, z, 'plinth_stone')
        g.box(x - 1, 26, 14, x + 1, 27, 21, 'gilded_panel'); g.ring(x, 34, 17.5, 6, 'gilded_panel', axis='x'); g.ring(x, 34, 17.5, 3, 'brass', axis='x'); g.box(x, 28, 17, x, 40, 17, 'brass'); g.set(x, 34, 17, 'gallery_lamp'); [g.set(x, 26, z, 'gallery_lamp') for z in (9, 26)]
    # three glass towers, one for each small disaster
    for n, x, top in (('oven', 26, 'shroomlight'), ('pond', 46, 'sea_lantern'), ('bees', 66, 'honeycomb_block')):
        g.box(x - 4, 0, 1, x + 4, 0, 9, 'marble_floor'); g.walls(x - 4, 1, 1, x + 4, 12, 9, 'skylight'); [g.box(x + a, 1, 5 + b, x + a, 13, 5 + b, 'brass') for a in (-4, 0, 4) for b in (-4, 4)]; g.walls(x - 4, 7, 1, x + 4, 7, 9, 'brass'); g.walls(x - 4, 13, 1, x + 4, 13, 9, 'brass')
        for i in range(9): w = 4 - i // 2; g.walls(x - w, 14 + i, 5 - w, x + w, 14 + i, 5 + w, 'skylight' if i % 2 else 'verde')
        g.sphere(x, 25, 5, 2.4, top); g.box(x, 9, 5, x, 22, 5, 'chain'); g.sphere(x, 9, 5, 1.2, top)
        g.box(x, 1, 9, x, 4, 9, 'air'); g.arch(x, 1, 9, 3, 4, 'brass'); door_in(g, n, x, 1, 4); g.set(x + 2, 1, 10, 'exhibit_label'); g.mark(f'point:label_{n}', x + 2, 1, 10); g.light(x, 4, 5, 14)
    # the Conservator works where the light is good
    g.box(37, 0, 26, 57, 0, 40, 'parquet'); g.box(37, 1, 40, 57, 9, 40, 'gallery_panel'); [g.box(x, 1, z, x, 9, z, 'dark_oak_log') for x in (37, 47, 57) for z in (28, 40)]; g.where(36, 10, 26, 58, 18, 42, lambda X, Y, Z: np.abs((Z - 34) * .9) + (Y - 10) < 8.6, 'skylight'); g.where(36, 10, 26, 58, 17, 42, lambda X, Y, Z: (np.abs((Z - 34) * .9) + (Y - 10) < 7.4) & (X > 36) & (X < 58), 'air'); [g.where(x, 10, 26, x, 18, 42, lambda X, Y, Z: (np.abs((Z - 34) * .9) + (Y - 10) < 8.6) & (np.abs((Z - 34) * .9) + (Y - 10) > 7), 'brass') for x in (37, 42, 47, 52, 57)]
    for i, m in enumerate(('red_concrete', 'blue_concrete', 'yellow_concrete', 'lime_concrete')): g.box(39 + i * 4, 4, 39, 41 + i * 4, 7, 39, 'gilded_panel'); g.box(40 + i * 4, 5, 39, 40 + i * 4, 6, 39, m)
    g.box(42, 1, 31, 46, 1, 31, 'crafting_table'); g.set(43, 2, 31, 'lantern'); g.set(45, 2, 31, 'flower_pot'); g.crates(54, 1, 36, 6); g.shelf(41, 1, 39, 5, 3, 'north'); g.sphere(52, 4, 33, 2, 'old_bone'); g.box(52, 1, 33, 52, 2, 33, 'brass'); [(g.set(x, 9, 34, 'gallery_lamp'), g.box(x, 10, 34, x, next((k for k in range(10, 24) if not g.free(x, k, 34)), 10) - 1, 34, 'chain')) for x in (42, 52)]
    g.mark('npc:conservator', 47, 1, 29); g.mark('item:entry_1', 90, 1, 17); g.mark('point:museum:unsent_warnings:6', 6, 1, 18); g.set(50, 1, 30, 'empty_plinth'); g.set(50, 2, 30, 'chain')
def gear(g, x, y, z, r, axis, m='brass', teeth=None, hub='gilded_panel'):
    """A cogwheel. axis: the way its axle points."""
    n = teeth or int(r * 2.2); lo = {'x': (x - 1, y - r - 2, z - r - 2, x + 1, y + r + 2, z + r + 2), 'y': (x - r - 2, y - 1, z - r - 2, x + r + 2, y + 1, z + r + 2), 'z': (x - r - 2, y - r - 2, z - 1, x + r + 2, y + r + 2, z + 1)}[axis]
    def f(X, Y, Z):
        a, b, t = {'x': (Y - y, Z - z, X - x), 'y': (X - x, Z - z, Y - y), 'z': (X - x, Y - y, Z - z)}[axis]; d, w = np.hypot(a, b), np.arctan2(b, a); rim = (d <= r) & (d > r * .74); tooth = (d > r) & (d <= r + 1.8) & (np.cos(w * n) > 0); spoke = (d <= r) & (np.abs(np.sin(w * 2.5)) * d < 1); return (np.abs(t) < 1) & (rim | tooth | spoke)
    g.where(*lo, f, m); g.sphere(x, y, z, max(1.5, r * .22), hub)
def facade(g, c, r, y0, y1, walls, lit, wide=5, high=6, seed=1, dark='black_concrete'):
    """A town along the inside of a round wall, storey on storey. Every front its own colour and depth."""
    k = 2 * math.pi * r / wide; k = round(k)
    def cells(X, Y, Z): a = (np.degrees(np.arctan2(X - c, c - Z)) % 360) / 360 * k; i = np.floor(a); j = np.floor((Y - y0 + (i % 3)) / high); return i, j, (a - i) * wide, (Y - y0 + (i % 3)) - j * high, np.hypot(X - c, Z - c)
    h = lambda i, j, s: (np.sin(i * 12.9898 + j * 78.233 + s * 37.719 + seed) * 43758.5453) % 1
    box = (c - r - 5, y0, c - r - 5, c + r + 5, y1, c + r + 5)
    for n, w in enumerate(walls): g.where(*box, lambda X, Y, Z: (lambda i, j, u, v, d: (d >= r + np.floor(h(i, j, 1) * 3)) & (d < r + 5) & (np.floor(h(i, j, 2) * len(walls)) == n))(*cells(X, Y, Z)), w)
    g.where(*box, lambda X, Y, Z: (lambda i, j, u, v, d: (d >= r + np.floor(h(i, j, 1) * 3)) & (d < r + 1 + np.floor(h(i, j, 1) * 3)) & (u > 1.4) & (u < 3.6) & (v > 1.5) & (v < 4.4) & (h(i, j, 3) < .62))(*cells(X, Y, Z)), lit)
    g.where(*box, lambda X, Y, Z: (lambda i, j, u, v, d: (d >= r + np.floor(h(i, j, 1) * 3)) & (d < r + 1 + np.floor(h(i, j, 1) * 3)) & (u > 1.4) & (u < 3.6) & (v > 1.5) & (v < 4.4) & (h(i, j, 3) >= .62))(*cells(X, Y, Z)), dark)

@build('closed_wing', size=(88, 78, 96), base=(44, 0, 44))
def closed_wing(g):
    c = 44; ruin = weather('marble', 'plinth_stone', 'mossy_stone_bricks', .5); at = lambda deg, r: (round(c + r * math.sin(math.radians(deg))), round(c - r * math.cos(math.radians(deg))))
    g.cyl(c, 0, c, 41, 1, 'plinth_stone'); g.tube(c, 1, c, 39, 34, ruin, t=4)
    for y, m in ((12, 'plinth_stone'), (13, 'brass'), (24, 'plinth_stone'), (35, 'brass'), (36, 'plinth_stone')): g.ring(c, y, c, 40, m, t=2)
    for k in range(24):
        x, z = at(k * 15, 40.5); g.box(x, 1, z, x, 38, z, 'plinth_stone'); x, z = at(k * 15 + 7.5, 37.5)
        for y in (15, 26): g.sphere(x, y + 4, z, 3.2, 'air', squash=1.5); x2, z2 = at(k * 15 + 7.5, 39); any(not g.free(x2 + i, q, z2 + j) for q in (y - 1, y + 3, y + 8) for i, j in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))) and g.box(x2, y, z2, x2, y + 7, z2, 'skylight')
    # the inner colonnade carries a walk all round, broken in two places
    for k in range(24):
        x, z = at(k * 15, 33); g.cyl(x, 1, z, 1, 12, 'marble'); g.cyl(x, 12, z, 1.7, 1, 'brass'); k % 2 and g.box(x, 13, z, x, 22 + k % 5, z, ruin); k % 2 and k % 5 < 3 and g.set(x, 23 + k % 5, z, 'gallery_lamp')
    g.where(4, 13, 4, 84, 13, 84, lambda X, Y, Z: (np.abs(np.hypot(X - c, Z - c) - 34.5) < 3) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 65) > 9) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 290) > 12), 'gallery_panel')
    g.where(4, 14, 4, 84, 14, 84, lambda X, Y, Z: (np.hypot(X - c, Z - c) > 31.6) & (np.hypot(X - c, Z - c) < 32.6) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 65) > 11) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 290) > 14), 'brass_rail')
    for i in range(14):
        for v in (0, .8, 1.6):
            for r_ in (29, 30, 31): x, z = at(196 + i * 2.4 + v, r_); g.box(x, max(1, i - 1), z, x, i, z, 'marble')
    g.where(4, 14, 4, 84, 14, 84, lambda X, Y, Z: (np.hypot(X - c, Z - c) > 31) & (np.hypot(X - c, Z - c) < 33) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 228) < 4), 'air'); g.where(4, 13, 4, 84, 13, 84, lambda X, Y, Z: (np.hypot(X - c, Z - c) > 28.5) & (np.hypot(X - c, Z - c) < 32.5) & (off(np.degrees(np.arctan2(X - c, c - Z)) % 360, 229) < 3.5), 'gallery_panel')
    # what is left of the glass sky
    s = 34 / 38; g.where(4, 36, 4, 84, 72, 84, lambda X, Y, Z: (np.abs(np.sqrt((X - c) ** 2 + (Z - c) ** 2 + ((Y - 36) / s) ** 2) - 38) < .8), 'skylight')
    for k in range(12): g.fill([(c + 38 * math.cos(t) * math.sin(k * math.pi / 6), 36 + 34 * math.sin(t), c - 38 * math.cos(t) * math.cos(k * math.pi / 6)) for t in np.linspace(0, 1.5, 200)], 'brass')
    g.where(0, 20, 0, 87, 77, 87, lambda X, Y, Z: ((X - c) * .8 + (Z - c) * .5 + np.sin(Y * .8 + X) * 3 + np.sin(Z * .6) * 2 > 26 - (Y - 20) * .35), 'air')
    for q in ((49, 26, 83, 49, 33, 83), (51, 66, 59, 52, 68, 60), (56, 67, 47, 58, 68, 50), (78, 33, 33, 79, 34, 33)): g.box(*q, 'air')   # what the break left in the air
    # the floor is a clock: twelve numbers, a minute ring, a sunken middle of night glass
    g.disc(c, 0, c, 36, 'marble_floor'); g.disc(c, 0, c, 29, 'verde'); g.disc(c, 0, c, 25.5, 'marble_floor'); g.ring(c, 0, c, 25, 'brass'); g.ring(c, 0, c, 12, 'brass'); g.disc(c, 0, c, 6, 'midnight_pane'); g.ring(c, 0, c, 6, 'gilded_panel'); g.disc(c, 0, c, 1.5, 'gilded_panel')
    for k in range(60): x, z = at(k * 6, 27); g.set(x, 0, z, 'gallery_lamp' if k % 5 == 0 else 'brass')
    for k in range(12):
        x0, z0 = at(k * 30, 14); x1, z1 = at(k * 30, 24); g.line((x0, 0, z0), (x1, 0, z1), 'gilded_panel' if k % 3 == 0 else 'brass', .8 if k % 3 == 0 else 0)
        # shuttered cases, and under every sheet something that has not happened
        x, z = at(k * 30 + 15, 35.4); g.box(x - 1, 1, z - 1, x + 1, 1, z + 1, 'plinth_stone'); g.box(x - 1, 2, z - 1, x + 1, 4 + k % 3, z + 1, 'dust_sheet'); g.box(x, 5 + k % 3, z, x, 5 + k % 3, z, 'dust_sheet')
    # the works of the big clock have come through the walls
    gear(g, *(lambda q: (q[0], 22, q[1]))(at(270, 37)), 11, 'x'); gear(g, *(lambda q: (q[0], 11, q[1]))(at(255, 36)), 6, 'x', 'gilded_panel', hub='brass'); gear(g, *(lambda q: (q[0], 27, q[1]))(at(90, 37)), 9, 'x', 'gilded_panel'); gear(g, c + 17, 45, c - 22, 8, 'y'); gear(g, c, 40, c - 30, 10, 'z')
    g.line((c - 29, 3, c - 14), (c - 12, 34, c - 32), 'dark_oak_planks', 1); g.line((c - 12, 34, c - 32), (c - 8, 38, c - 34), 'gilded_panel', 1.6)
    # north: the Founder, forty feet high. Would not sit still, so the head is somewhere else
    x, z = c, c - 33; g.box(x - 5, 1, z - 3, x + 5, 5, z + 3, 'plinth_stone'); g.box(x - 5, 5, z - 3, x + 5, 5, z + 3, 'brass')
    for a in (-2, 2): g.box(x + a - 1, 6, z - 1, x + a + 1, 14, z + 1, ruin)
    g.box(x - 4, 14, z - 2, x + 4, 25, z + 2, ruin); g.box(x - 3, 15, z + 3, x + 3, 15, z + 3, 'brass'); g.line((x + 5, 23, z), (x + 10, 15, z + 4), ruin, 1.4); g.line((x - 5, 23, z), (x - 9, 31, z + 5), ruin, 1.4); g.sphere(x - 9, 34, z + 5, 2.2, 'gallery_lamp'); g.box(x - 2, 26, z - 1, x + 1, 26, z, ruin); g.mark('sign:The Founder. The head is on loan.', x, 2, z + 4)
    g.sphere(c + 29, 3, c - 19, 3.6, ruin); g.box(c + 27, 3, c - 16, c + 28, 4, c - 16, 'black_concrete'); g.set(c + 30, 3, c - 16, 'black_concrete')
    # snow has come in where the glass is gone
    g.where(4, 1, 4, 84, 3, 84, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 38) & (np.hypot(X - c, Z - c) > 29.5) & ((X - c) * .8 + (Z - c) * .5 + np.sin(X * .5) * 4 + np.cos(Z * .4) * 4 > 14 + Y * 5), 'snow_block')
    for x, z, h in ((c + 27, c + 20, 10), (c + 33, c + 5, 8)): g.tree(x, 1, z, 'spruce', h)
    for n, q in (('three', 1), ('nine', -1)):
        x = c + 23 * q; g.set(x, 2, c, 'bell_rope'); g.box(x, 3, c, x, 5, c, 'chain'); g.set(x, 6, c, 'bell[attachment=ceiling]'); g.box(x, 7, c, x, 10, c, 'chain'); g.box(x, 11, c, c + 32 * q, 11, c, 'gilded_panel'); g.line((x + 2 * q, 10, c), (c + 32 * q, 4, c), 'brass'); g.mark(f'point:closed_{n}', x, 1, c)
    # the way in: a door for a much larger museum
    g.box(c - 3, 0, 76, c + 3, 0, 94, 'marble_floor'); g.box(c - 4, 1, 68, c + 4, 10, 95, 'air'); g.box(c - 8, 1, 82, c + 8, 17, 86, 'marble'); g.box(c - 9, 18, 81, c + 9, 18, 87, 'brass'); g.arch(c, 1, 86, 7, 12, 'gilded_panel', 'south', 17); [g.cyl(c + a, 1, 90, 1, 15, 'marble') for a in (-8, 8)]; [g.set(c + a, 17, 90, 'gallery_lamp') for a in (-8, 8)]; [g.box(c + a, 16, 90, c + a, 16, 90, 'brass') for a in (-8, 8)]
    for x in (c - 5, c + 5): g.lamp_post(x, 1, 92)
    for x in range(c - 30, c + 31, 10):
        for z in range(c - 30, c + 31, 10): math.hypot(x - c, z - c) < 31 and [g.light(x, y, z, 11) for y in (6, 20, 34)]
    g.mark('boss:attendant', c, 1, c - 8); g.mark('rematch:attendant', c, 1, c + 21); g.mark('point:closed_mid', c, 1, c); g.mark('item:entry_2', c - 15, 1, c - 15); g.mark('chest:exhibit', c + 17, 14, c + 29); g.mark('sign:Closed. It has always been closed.', c + 7, 2, 88); g.mark('point:museum:unsent_warnings:7', c + 15, 1, c + 15)

@build('unfinished_door', size=(60, 66, 60), base=(30, 0, 30))
def unfinished_door(g):
    """Drawn at full size first. Only the bottom of it has been made."""
    c = 30; g.disc(c, 0, c, 26, mix(('blank_paper', 5), ('construction_line', 1))); g.disc(c, 0, c, 9, 'plinth_stone'); g.box(c - 2, 0, c, c + 2, 0, 58, 'plinth_stone')
    g.box(c - 6, 1, c - 1, c + 6, 13, c + 1, 'dark_oak_planks'); g.box(c - 4, 1, c - 1, c + 4, 11, c + 1, 'air'); g.box(c - 7, 14, c - 2, c + 7, 14, c + 2, 'dark_oak_slab[type=bottom]')
    for x in (c - 3, c + 3): g.box(x, 1, c, x, 11, c, 'spruce_planks')
    g.box(c - 2, 6, c, c + 2, 11, c, 'spruce_planks'); g.box(c - 1, 7, c, c + 1, 10, c, 'air'); g.box(c - 1, 7, c, c + 1, 7, c, 'construction_line'); g.box(c - 2, 1, c, c + 2, 5, c, 'air'); g.mark('gate:workshop', c, 1, c); g.set(c + 4, 5, c + 1, 'air')
    # the drawing: frame, panels, fanlight, a handle the size of a man, measured on both sides
    z = c - 3
    for a, b, y0, y1 in ((-20, 20, 1, 52), (-17, 17, 1, 49), (-13, -2, 18, 30), (2, 13, 18, 30), (-13, -2, 34, 46), (2, 13, 34, 46)): g.box(c + a, y0, z, c + a, y1, z, 'construction_line'); g.box(c + b, y0, z, c + b, y1, z, 'construction_line'); g.box(c + a, y1, z, c + b, y1, z, 'construction_line'); y0 > 1 and g.box(c + a, y0, z, c + b, y0, z, 'construction_line')
    g.fill([(c + 20 * math.cos(t), 52 + 11 * math.sin(t), z) for t in np.linspace(0, math.pi, 160)], 'construction_line'); [g.line((c, 52, z), (c + 20 * math.cos(t), 52 + 11 * math.sin(t), z), 'construction_line') for t in np.linspace(.4, math.pi - .4, 6)]
    g.where(c - 20, 1, z, c + 20, 52, z, lambda X, Y, Z: (Y < 16 + np.sin(X * .6) * 3 + rnd(X, Y, Z) * 5) & (np.abs(X - c) > 6) & (np.abs(X - c) < 20), mix(('dark_oak_planks', 5), ('blank_paper', 1))); g.where(c - 20, 1, z, c - 14, 40, z, lambda X, Y, Z: Y < 30 + rnd(X, Y, Z) * 8, 'dark_oak_planks')
    g.sphere(c + 14, 24, c - 1, 2.2, 'gilded_panel'); g.box(c + 14, 24, z, c + 14, 24, c - 2, 'brass')
    for y in range(4, 52, 6): g.box(c + 23, y, z, c + 25, y, z, 'construction_line'); g.box(c + 24, 1, z, c + 24, 52, z, 'construction_line')
    # the pencil that drew it leans where it was put down, with a scaffold to the last line
    g.line((c - 24, 1, c + 12), (c - 12, 44, c - 1), 'yellow_concrete', 1.7); g.line((c - 24, 1, c + 12), (c - 24.8, -2 + 1, c + 12.6), 'black_concrete', .6); g.line((c - 12, 44, c - 1), (c - 11, 47, c - 2), 'brass', 1.8); g.line((c - 11, 48, c - 2), (c - 10.4, 51, c - 2.6), 'pink_concrete', 1.7)
    g.scaffold(c + 9, 1, c - 7, c + 15, 38, c - 4) if hasattr(g, 'scaffold') and g.scaffold.__code__.co_argcount >= 7 else [(g.box(x, 1, zz, x, 38, zz, 'spruce_fence')) for x in (c + 9, c + 16) for zz in (c - 8, c - 5)]
    for y in range(6, 39, 8): g.box(c + 9, y, c - 8, c + 16, y, c - 5, 'spruce_planks'); g.box(c + 9, y - 7, c - 7, c + 9, y, c - 7, 'spruce_planks'); g.box(c + 10, y - 7 + (y == 6) * 2, c - 7, c + 10, y, c - 7, 'ladder[facing=east]'); g.set(c + 16, y + 1, c - 5, 'lantern')
    g.mark('chest:crate', c + 15, 39, c - 7)
    # sheets that blew away and stopped
    for i in range(9): a, r, y = i * 2.3, 14 + i % 4 * 3, 8 + i * 4; x, zz = c + r * math.cos(a), c + 6 + r * math.sin(a) * .7; g.where(x - 3, y - 1, zz - 2, x + 3, y + 2, zz + 2, lambda X, Y, Z: (np.abs(Y - y - np.round((X - x) * .35 * math.cos(i))) < .5) & ((X < c + 8) | (Z > c - 4)), 'blank_paper')
    for a in range(0, 360, 40):
        x, zz = c + 15 * math.cos(math.radians(a)), c + 15 * math.sin(math.radians(a))
        if abs(x - c) > 3 and zz > c + 2: g.box(x, 1, zz, x, 4 + a % 5, zz, 'construction_line'); g.set(x, 5 + a % 5, zz, 'gallery_lamp')
    g.crates(c + 8, 1, c + 8, 5); g.box(c - 9, 1, c + 6, c - 7, 1, c + 6, 'spruce_planks'); g.set(c - 8, 2, c + 6, 'lantern'); g.mark('item:entry_6', c + 6, 1, c + 11); g.mark('sign:Lacks one panel. Anything you finished will do.', c - 5, 2, c + 2); g.mark('point:museum:unsent_warnings:8', c - 10, 1, c - 8)
@build('stores', size=(98, 68, 74), base=(38, 0, 36))
def stores(g):
    """A warehouse that goes up instead of on. Racks to the roof, a crane that has not decided."""
    ox, oz = 6, 6; g.hollow(4, 0, 4, 71, 30, 55, 'bricks', floor='spruce_planks', roof='spruce_planks'); g.box(5, 30, 5, 70, 30, 54, 'air')
    for x in range(4, 72, 11): [(g.box(x, 1, z, x, 32, z, 'dark_oak_log'), g.box(x, 31, z, x, 31, z, 'brass')) for z in (3, 56)]
    for z in range(4, 56, 10): [g.box(x, 1, z, x, 30, z, 'dark_oak_log') for x in (3, 72)]
    for x in range(9, 70, 11):
        for z in (4, 55): g.box(x - 2, 18, z, x + 2, 25, z, 'skylight'); g.where(x - 2, 26, z, x + 2, 27, z, lambda X, Y, Z: np.abs(X - x) <= 28 - Y, 'skylight'); g.box(x, 18, z, x, 26, z, 'dark_oak_planks')
    g.gable(4, 31, 4, 71, 55, 'dark_oak_planks', 'x', .62, wall='bricks'); [g.box(5, 30, z, 70, 30, z, 'dark_oak_log[axis=x]') for z in (15, 30, 45)]; [g.box(x, 30, 5, x, 30, 54, 'dark_oak_log[axis=z]') for x in range(15, 71, 14)]
    g.arch(38, 1, 55, 9, 10, 'brass', 'south', 1); g.box(32, 0, 55, 44, 0, 65, 'packing_crate'); g.box(30, 13, 56, 46, 13, 60, 'dark_oak_planks'); [g.line((x, 13, 60), (x, 19, 56), 'chain') for x in (31, 45)]
    # racks
    rack = lambda x0, z0, x1, z1, top: [(g.box(x0, y, z0, x1, y, z1, 'spruce_planks'), g.where(x0, y + 1, z0, x1, y + 4, z1, lambda X, Y, Z: (rnd(np.floor(X / 3), y, np.floor(Z / 3)) > .3) & (Y - y <= 1 + np.floor(rnd(np.floor(X / 3), y + 7, np.floor(Z / 3)) * 4)), mix(('packing_crate', 4), ('barrel[facing=up]', 1), ('dust_sheet', 1)))) for y in range(5, top, 6)] + [g.box(x, 1, z, x, top, z, 'dark_oak_log') for x in (x0, x1) for z in (z0, z1)]
    for x in (7, 63): rack(x, 34, x + 5, 53, 28)
    for x in (17, 53): rack(x, 48, x + 6, 53, 22)
    for x in (18, 50): g.box(x, 1, 41, x + 5, 4 + x % 3, 44, 'packing_crate')
    # the crane and what it holds
    g.box(10, 28, 38, 66, 28, 40, 'yellow_concrete'); g.box(30, 26, 37, 36, 27, 41, 'black_concrete'); g.box(33, 17, 39, 33, 25, 39, 'chain'); g.box(30, 11, 36, 36, 16, 42, 'packing_crate'); g.walls(30, 11, 36, 36, 16, 42, 'packing_crate'); g.box(30, 13, 36, 36, 13, 42, 'dark_oak_planks'); g.mark('sign:NOT YET.', 33, 14, 43)
    for x in range(12, 66, 13): g.hanging_lamp(x, 29, 46, 9); g.hanging_lamp(x, 29, 18, 9)
    # behind the shutter: Quarter To, and all the clocks that were sent back
    g.box(5, 1, 33, 70, 29, 33, 'bricks'); g.arch(38, 1, 33, 5, 5, 'brass'); g.box(36, 1, 33, 40, 5, 33, 'shutter'); g.mark('point:st_gate', 38, 1, 33); mat(g, 'st_a', 20, 1, 36); mat(g, 'st_b', 56, 1, 36); g.set(46, 1, 34, 'gallery_lamp')
    door_in(g, 'school', 47, 1, 52); g.mark('npc:night_porter', 44, 1, 52); g.set(42, 1, 51, 'barrel[facing=up]'); g.set(42, 2, 51, 'lantern'); g.mark('sign:Firstmark, schoolroom, roof. Signed for.', 49, 2, 52)
    g.disc(38, 0, 19, 13, 'marble_floor'); g.ring(38, 0, 19, 13, 'brass'); g.ring(38, 0, 19, 8, 'brass'); g.mark('boss:quarter_to', 38, 1, 16); g.mark('point:dial_mid', 38, 1, 19); g.mark('rematch:quarter_to', 51, 1, 30)
    def dial(x, y, z, r, a, b): g.where(x - r, y - r, z, x + r, y + r, z, lambda X, Y, Z: np.hypot(X - x, Y - y) <= r + .2, 'gallery_lamp'); g.ring(x, y, z, r, 'brass', axis='z'); g.line((x, y, z + 1), (x + r * .7 * math.sin(a), y + r * .7 * math.cos(a), z + 1), 'black_concrete'); g.line((x, y, z + 1), (x + r * .45 * math.sin(b), y + r * .45 * math.cos(b), z + 1), 'black_concrete')
    for x, y, r, a in ((38, 16, 9, 4.7), (20, 21, 5, 1), (56, 22, 5, 2.4), (13, 10, 3, 5), (63, 11, 3, .5), (24, 9, 2, 3), (52, 9, 2, 4), (10, 24, 3, 2)): dial(x, y, 5, r, a, a * 1.7)
    for x, z in ((9, 10), (9, 22), (67, 10), (67, 22)): g.box(x - 1, 1, z - 1, x + 1, 11, z + 1, 'dark_oak_planks'); g.box(x, 2, z, x, 7, z, 'air'); g.box(x + (1 if x < 38 else -1), 2, z, x + (1 if x < 38 else -1), 7, z, 'skylight'); g.box(x, 4, z, x, 7, z, 'chain'); g.set(x, 3, z, 'gold_block'); g.set(x + (1 if x < 38 else -1), 9, z, 'gallery_lamp'); g.box(x - 2, 12, z - 2, x + 2, 12, z + 2, 'brass')
    for x in (13, 62): g.shelf(x - 1, 1, 6, 3, 4, 'south'); g.set(x, 1, 26, 'stopped_clock')
    g.mark('chest:stores', 62, 1, 14); g.mark('chest:crate', 14, 1, 53); g.mark('item:entry_5', 14, 1, 16); g.mark('mob:not_yet:1', 28, 1, 47); g.mark('point:museum:unsent_warnings:9', 62, 1, 53); g.mark('point:museum:unsent_warnings:10', 16, 1, 30)
    for x in range(10, 70, 12):
        for z in (12, 24, 42, 50): g.light(x, 7, z, 14); g.light(x, 17, z, 13)
    # outside: glass on the ridge, a hoist over the gate, a clock that is out by a quarter, and what did not fit
    for x in (16, 38, 60):
        g.box(x - 6, 38, 20, x + 6, 50, 39, 'skylight'); g.box(x - 5, 38, 21, x + 5, 50, 38, 'air'); [g.box(a, 36, b, a, 50, b, 'brass') for a in (x - 6, x, x + 6) for b in (20, 39)]; [g.box(a, 38, b, a, 50, b, 'brass') for a in (x - 6, x + 6) for b in (26, 33)]; g.walls(x - 6, 44, 20, x + 6, 44, 39, 'brass'); g.hip(x - 7, 51, 19, x + 7, 40, COP, top=5); g.box(x - 5, 37, 21, x + 5, 47, 38, 'air')
    for x, h in ((9, 62), (67, 58)): g.box(x - 2, 34, 10, x + 2, h, 14, 'bricks'); g.box(x - 3, h, 9, x + 3, h, 15, 'plinth_stone'); g.box(x - 1, h - 3, 11, x + 1, h + 1, 13, 'air'); g.set(x, h - 4, 12, 'campfire')
    g.box(33, 19, 56, 43, 34, 57, 'dark_oak_planks'); g.gable(32, 35, 55, 44, 58, COP, 'z', 1); g.where(33, 22, 58, 43, 33, 58, lambda X, Y, Z: np.hypot(X - 38, Y - 28) < 4.7, 'gallery_lamp'); g.ring(38, 28, 58, 5, 'brass', axis='z'); g.line((38, 28, 59), (34.5, 28, 59), 'black_concrete'); g.line((38, 28, 59), (39.8, 29.4, 59), 'black_concrete')
    for x in (18, 58): g.box(x - 1, 27, 56, x + 1, 28, 67, 'dark_oak_log[axis=z]'); g.line((x, 28, 57), (x, 20, 56), 'dark_oak_wood'); g.box(x, 16, 66, x, 26, 66, 'chain'); g.box(x - 3, 10, 63, x + 3, 15, 69, 'packing_crate'); g.walls(x - 3, 10, 63, x + 3, 10, 69, 'spruce_planks'); g.walls(x - 3, 15, 63, x + 3, 15, 69, 'spruce_planks')
    for i in range(16): x = 5 + (i * 13) % 26 + (40 if i % 2 else 0); z = 59 + (i * 5) % 9; w = 1 + i % 3; g.box(x, 1, z, x + w, 1 + w, z + w, 'packing_crate') if not 30 < x < 46 else None
    for x in range(6, 71, 13): g.box(x, 1, 57, x, 5, 57, 'dark_oak_log'); g.set(x, 6, 57, 'gallery_lamp')
    # the water tower, full of minutes
    cx, cz = 86, 24
    for a in range(4): b = a * math.pi / 2 + .78; g.line((cx + 9 * math.cos(b), 1, cz + 9 * math.sin(b)), (cx + 5 * math.cos(b), 26, cz + 5 * math.sin(b)), 'dark_oak_wood', .7); g.line((cx + 9 * math.cos(b), 1, cz + 9 * math.sin(b)), (cx + 5 * math.cos(b + 1.57), 26, cz + 5 * math.sin(b + 1.57)), 'brass')
    g.cyl(cx, 27, cz, 9, 15, 'spruce_planks'); [g.cyl(cx, y, cz, 9, 1, 'brass', t=1) for y in (28, 34, 40)]; g.cone(cx, 42, cz, 10, 8, COP, r2=1); g.ring(cx, 27, cz, 10, 'dark_oak_planks'); g.line((77, 28, cz), (72, 24, cz), 'brass', 1); g.where(cx - 10, 31, cz - 10, cx + 10, 38, cz + 10, lambda X, Y, Z: (np.abs(np.hypot(X - cx, Z - cz) - 9) < .8) & (np.abs(Z - cz) < 2.6) & (np.abs(Y - 34.5) < 3), 'gallery_lamp'); g.box(cx, 1, cz, cx, 26, cz, 'brass'); g.mark('sign:Minutes, loose. Do not stand under it.', cx - 9, 2, cz + 9)

HALL = (54, 46, 78)
def shuttered(g, boss):
    """A long hall of armour. They sit along both walls with their hands on their swords, and one chair is empty."""
    c = 27; W, H = (12, 22) if boss else (10, 12); Z0, Z1 = (4, 68) if boss else (6, 32); X0, X1 = c - W, c + W
    g.hollow(X0, 0, Z0, X1, H, Z1, 'gallery_panel', floor='parquet', roof='gallery_panel'); g.box(X0 + 1, H, Z0 + 1, X1 - 1, H, Z1 - 1, 'air'); g.box(X0, 1, Z0, X1, 2, Z1, 'plinth_stone'); g.box(X0 + 1, 1, Z0 + 1, X1 - 1, H - 1, Z1 - 1, 'air')
    # a roof like the inside of a boat, with glass down the middle
    for i in range(0, 13 if boss else 9): w = W + 1 - i; [g.box(c + q * w, H + i, Z0 - 1, c + q * w, H + i + 1, Z1 + 1, 'skylight' if w < 4 else COP) for q in (-1, 1)]; [g.box(c - w + 1, H + i, z, c + w - 1, H + i, z, 'gallery_panel') for z in (Z0, Z1) if w > 0]
    for z in range(Z0 + 4, Z1 - 2, 8): [g.box(x + q, 1, z, x + q, H + 1, z, 'plinth_stone') for x, q in ((X0, -1), (X1, 1))]; [g.line((c + q * (W - 1), H - 4, z), (c, H + W - 3, z), 'dark_oak_wood', .6) for q in (-1, 1)]; g.hanging_lamp(c, H + W - 4, z, 5 if boss else 3)
    g.arch(c, 1, Z1, 3, 5, 'marble', 'south', 1); g.box(c - 4, 0, Z1, c + 4, 0, Z1 + 5, 'marble_floor'); [g.lamp_post(c + q * 4, 1, Z1 + 4) for q in (-1, 1)]; g.box(c - 6, 8, Z1 + 1, c + 6, 8, Z1 + 1, 'marble'); g.sphere(c, H + 2, Z1 + 1, 2.4, 'gilded_panel') if boss else None
    for z in range(Z0 + 8, Z1 - 4, 8): [g.window(x, 4, z, 3, 6 if boss else 4, f, 'shutter', 'marble') for x, f in ((X0, 'west'), (X1, 'east'))]
    g.rug(c - 2, 1, Z0 + 5, c + 2, Z1 - 2, 'red', 'yellow')
    def knight(x, z, q, there, m, trim, sheet=False):
        """Seated, facing the aisle. q: which way that is."""
        B = lambda a0, y0, b0, a1, y1, b1, k: g.box(x + q * a0, y0, z + b0, x + q * a1, y1, z + b1, k)
        B(-2, 1, -2, 2, 1, 2, 'plinth_stone'); B(-2, 2, -2, 0, 3, 2, 'dark_oak_planks'); B(-2, 4, -2, -2, 13, 2, 'dark_oak_planks'); B(-2, 14, -1, -2, 15, 1, 'gilded_panel'); B(-1, 4, -2, 0, 5, -2, 'dark_oak_planks'); B(-1, 4, 2, 0, 5, 2, 'dark_oak_planks')
        if not there: return
        for b in (-1, 1): B(1, 1, b, 1, 4, b, m); B(-1, 4, b, 1, 4, b, m); B(2, 1, b, 2, 1, b, trim); g.set(x + q, 4, z + b, trim)
        B(-1, 5, -1, 0, 8, 1, m); B(0, 7, -1, 0, 7, 1, trim); [g.sphere(x - q * .5, 8, z + b, 1.1, m) for b in (-2, 2)]; [g.line((x, 8, z + b), (x + q * 2, 6, z + b / 2), m) for b in (-2, 2)]; B(-1, 9, -1, 0, 11, 1, m); g.set(x + q * 0, 10, z, 'black_concrete'); g.set(x, 10, z - 1, 'black_concrete'); g.set(x, 10, z + 1, 'black_concrete'); B(-1, 12, 0, -1, 14, 0, trim); g.box(x + q * 2, 2, z, x + q * 2, 6, z, 'iron_bars'); g.box(x + q * 2, 7, z - 1, x + q * 2, 7, z + 1, 'gilded_panel'); g.set(x + q * 2, 8, z, 'gilded_panel')
        if sheet: g.where(x - 3, 6, z - 3, x + 3, 14, z + 3, lambda X, Y, Z: (np.abs(X - x) + np.abs(Z - z) > 1.6) & (rnd(X, Y, Z) < .8) & (np.hypot(X - x, Z - z) < 3.4 - (Y - 6) * .22) & (np.hypot(X - x, Z - z) > 2 - (Y - 6) * .22), 'white_wool')
    metals = (('iron_block', 'red_concrete'), ('polished_deepslate', 'gold_block'), ('waxed_oxidized_copper', 'brass'), ('waxed_copper_block', 'blue_concrete'), ('quartz_block', 'purple_concrete'))
    if boss:
        for i, z in enumerate(range(16, 66, 8)):
            for q in (-1, 1): knight(c - q * 9, z, q, True, *metals[(i * 2 + (q > 0)) % 5], sheet=(i + q) % 4 == 0); g.mark(f'point:knight_{i * 2 + (q > 0)}', c - q * 6, 1, z)
        # the empty chair, twice the size, and what is written over it
        g.box(c - 6, 1, 6, c + 6, 1, 13, 'plinth_stone'); g.box(c - 7, 1, 14, c + 7, 1, 14, 'stone_brick_stairs[facing=north]'); g.box(c - 4, 2, 6, c + 4, 16, 6, 'dark_oak_planks'); g.box(c - 3, 17, 6, c + 3, 18, 6, 'gilded_panel'); [g.box(c + a, 2, 7, c + a, 5, 10, 'dark_oak_planks') for a in (-4, 4)]; g.box(c - 3, 2, 7, c + 3, 3, 9, 'dark_oak_planks'); g.box(c - 3, 4, 7, c + 3, 4, 7, 'red_wool'); g.box(c - 3, 5, 6, c + 3, 15, 6, 'red_wool'); [g.sphere(c + a, 18, 6, 1.4, 'gallery_lamp') for a in (-5, 5)]; g.light(c, 7, 12, 14)
        g.mark('boss:exhibit_88', c, 2, 11); g.mark('point:hall_mid', c, 1, 38); g.mark('rematch:exhibit_88', c + 6, 1, 18); g.mark('item:entry_3', c - 5, 1, 58); g.mark('chest:exhibit', c + 5, 2, 12); g.mark('sign:Exhibit 88. Empty. Do not try it on.', c - 5, 3, 13); g.mark('point:museum:unsent_warnings:11', c - 6, 1, 18)
        for z in (22, 38, 54): g.light(c, 6, z, 12)
        # a walk above their heads, for dusting
        for q in (-1, 1): g.box(c + q * 11, 15, 6, c + q * 10, 15, 66, 'parquet'); g.box(c + q * 9, 16, 6, c + q * 9, 16, 66, 'brass_rail')
        g.box(c - 11, 15, 66, c + 11, 15, 67, 'parquet'); g.box(c - 8, 16, 65, c + 8, 16, 65, 'brass_rail'); g.box(c - 10, 1, 67, c - 10, 16, 67, 'air'); g.box(c - 10, 1, 67, c - 10, 15, 67, 'ladder[facing=north]'); g.mark('chest:crate', c + 10, 16, 8)
    else:
        for i, z in enumerate((14, 24)): [knight(c - q * 7, z, q, (i + q) % 3 != 0, *metals[(i + q) % 5], sheet=i == 1) for q in (-1, 1)]
        g.box(c - 2, 1, 8, c + 2, 1, 10, 'plinth_stone'); g.sphere(c, 4, 9, 2.4, 'white_wool'); g.mark('chest:crate', c + 5, 1, 9); g.mark('mob:rope_adder:1', c, 1, 19); g.light(c, 5, 19, 12)
@build('gallery_88', size=HALL)
def gallery_88(g): shuttered(g, True)
@build('gallery', size=(54, 30, 42))
def gallery(g): shuttered(g, False)
@build('ninety', size=(88, 40, 88), base=(44, 0, 44))
def ninety(g):
    """The box it came in was larger. It opened like a flower."""
    c = 44; g.disc(c, 0, c, 21, mix(('packing_straw', 5), ('blank_paper', 3))); g.where(18, 1, 18, 70, 3, 70, lambda X, Y, Z: (np.hypot(X - c, Z - c) > 15.5) & (np.hypot(X - c, Z - c) < 21) & (rnd(X, Z, 1) * 4 + np.hypot(X - c, Z - c) * .5 - 8 > Y * 1.6), 'packing_straw')
    # four sides, fallen outwards by different amounts
    for k, (tilt, h) in enumerate(((.38, 30), (.95, 28), (.6, 30), (1.25, 26))):
        s, q = math.sin(k * math.pi / 2), math.cos(k * math.pi / 2)
        if k == 2: tilt, h = 1.38, 24
        for t in np.linspace(0, h, h * 2):
            r, y = 17 + t * math.sin(tilt), 1 + t * math.cos(tilt)
            for o in np.arange(-15, 15.5, .5):
                x, z = c + s * r - q * o, c - q * r - s * o; frame = abs(o) > 13 or t < 2 or t > h - 2 or abs(abs(o) - t * 15 / h) < 1; stencil = 9 < t < 15 and abs(o) < 7 and (round(o) % 4 != 0) and (int(t) % 5 != 4 or round(o) % 4 == 1)
                if k == 2 and abs(o) < 4: continue
                g.set(x, y, z, 'dark_oak_planks' if frame else 'black_concrete' if stencil and k != 2 else 'packing_crate')
    g.box(c - 3, 0, c + 16, c + 3, 0, c + 34, 'packing_crate'); g.box(c - 3, 1, c + 14, c + 3, 6, c + 34, 'air')
    # rope, nails as tall as a person, and the lid, still in the air
    for i, (x, z) in enumerate(((c - 13, c - 11), (c + 12, c - 13), (c + 15, c + 8), (c - 15, c + 10))): g.box(x, 1, z, x, 4 + i, z, 'iron_block'); g.disc(x, 5 + i, z, 1.3, 'iron_block')
    g.where(c - 12, 32, c - 14, c + 12, 39, c + 10, lambda X, Y, Z: np.abs(Y - 35 - (X - c) * .16 - (Z - c + 2) * .1) < .8, 'packing_crate'); g.where(c - 12, 32, c - 14, c + 12, 39, c + 10, lambda X, Y, Z: (np.abs(Y - 35 - (X - c) * .16 - (Z - c + 2) * .1) < .8) & ((np.abs(X - c) > 10.5) | (np.abs(Z - c + 2) > 10.5) | (np.abs(np.abs(X - c) - np.abs(Z - c + 2)) < 1)), 'dark_oak_planks')
    for a in range(0, 360, 45): x, z = c + 14 * math.cos(math.radians(a + 20)), c + 14 * math.sin(math.radians(a + 20)); g.lamp_post(round(x), 1, round(z), 4)
    g.mark('boss:crate_ninety', c, 1, c - 4); g.mark('point:crate_mid', c, 1, c); g.mark('rematch:crate_ninety', c + 5, 1, c + 13); g.crates(c + 10, 1, c + 6, 6); g.crates(c - 12, 1, c - 8, 6); g.mark('point:museum:unsent_warnings:12', c - 11, 1, c + 7)
@build('tea_garden', size=(44, 30, 40), base=(22, 0, 20))
def tea_garden(g):
    """The kiosk is a teacup, upside down. She says it was cheaper than a roof."""
    c, z0 = 22, 13; g.disc(c, 0, 20, 18, mix(('gravel', 5), ('coarse_dirt', 1))); g.disc(c, 0, z0, 8, 'parquet'); g.where(c - 10, 1, z0 - 10, c + 10, 16, z0 + 10, lambda X, Y, Z: (np.abs(np.hypot(X - c, Z - z0) - (9 - Y * .32)) < .9) & (Y > 5), 'white_concrete'); g.ring(c, 6, z0, 7, 'light_blue_concrete', t=2); g.ring(c, 8, z0, 7, 'pink_concrete'); g.disc(c, 16, z0, 4, 'white_concrete'); g.ring(c, 17, z0, 3, 'light_blue_concrete', t=2); g.ring(c + 9, 11, z0, 3, 'white_concrete', axis='z')
    for a in range(0, 360, 45): x, z = c + 7 * math.cos(math.radians(a + 22)), z0 + 7 * math.sin(math.radians(a + 22)); g.box(x, 1, z, x, 5, z, 'birch_log')
    g.box(c - 6, 1, z0 - 5, c + 6, 4, z0 - 5, 'gallery_panel'); g.box(c - 5, 1, z0 + 3, c + 2, 1, z0 + 3, 'parquet'); g.stove(c - 3, 1, z0 - 4, 'south', 'bricks', 4); g.shelf(c + 2, 1, z0 - 4, 3, 3, 'south', 'barrel[facing=south]'); g.set(c - 3, 2, z0 + 3, 'cake'); g.set(c, 2, z0 + 3, 'lantern'); g.hanging_lamp(c, 15, z0, 6); g.light(c, 3, z0, 14); g.mark('npc:tea_lady', c - 1, 1, z0 + 1)
    # a tap that has never been turned off, and tables in the shade of a very large spoon
    g.sphere(c + 14, 14, 9, 3, 'pink_terracotta', squash=.8); g.box(c + 14, 1, 9, c + 14, 11, 9, 'spruce_log'); g.line((c + 12, 14, 9), (c + 8, 16, 9), 'pink_terracotta'); g.set(c + 14, 17, 9, 'gold_block'); g.line((c - 16, 1, 14), (c - 10, 20, 9), 'iron_block', .8); g.sphere(c - 9.5, 22, 8.5, 3, 'iron_block', squash=.6)
    for x, z in ((c - 10, 22), (c - 1, 27), (c + 9, 23), (c + 3, 33), (c - 9, 31)): g.table(x, 1, z, 1, 1, 'birch'); g.box(x, 2, z, x, 5, z, 'birch_fence') if (x + z) % 2 else None; (x + z) % 2 and (g.disc(x, 6, z, 2, 'pink_wool'), g.set(x, 7, z, 'white_wool'))
    for a in range(0, 360, 30): x, z = c + 17 * math.cos(math.radians(a)), 20 + 17 * math.sin(math.radians(a)); g.box(x, 1, z, x, 5, z, 'birch_fence'); g.set(x, 6, z, 'lantern')
    g.garden(4, 0, 27, 11, 33, ('late_thyme_plant', 'late_thyme_plant', 'oxeye_daisy'), 'flowerbed_soil'); g.garden(c + 10, 0, 29, c + 16, 34, ('pink_tulip', 'late_thyme_plant', 'allium'), 'flowerbed_soil'); g.mark('point:museum:unsent_warnings:13', c + 10, 1, 15)
# ======================================================================================================================
# Exhibits you walk into: far below the lawn, reached through a turnstile. State 0 is before, 1 good, 2 odd, 3 worse.
# ======================================================================================================================
def shell(g, wall='blank_paper', lamp='gallery_lamp', every=7):
    X, Y, Z = (v - 1 for v in g.size); g.hollow(0, 0, 0, X, Y, Z, 'construction_line', roof=wall); g.walls(1, 1, 1, X - 1, Y - 1, Z - 1, wall)
    if lamp: [g.set(x, Y, z, lamp) for x in range(4, X - 1, every) for z in range(4, Z - 1, every)]
def leave(g, x, y, z, room): g.set(x, y, z, 'turnstile'); g.mark(f'point:out_{room}', x, y, z)
def tree_trunk(g, x, y, z): g.box(x, y, z, x + 7, y, z, 'oak_log[axis=x]'); g.line((x + 7, y, z), (x + 9, y + 2, z - 2), 'oak_wood'); g.line((x + 7, y, z), (x + 9, y + 1, z + 2), 'oak_wood')
def horizon(g, sky, hills, land, sun=None):
    """A world painted on the inside of its box. sky: blocks from low to high. hills: (block, height, wave, foot) from far to near. land: what the ground row is made of."""
    X1, Y1, Z1 = (v - 2 for v in g.size); on = lambda X, Y, Z: (X <= 1) | (X >= X1) | (Z <= 1) | (Z >= Z1); u = lambda X, Z: np.where((Z <= 1) | (Z >= Z1), X, Z + 40.); box = (1, 1, 1, X1, Y1, Z1); n = len(sky)
    g.where(1, Y1, 1, X1, Y1, Z1, lambda X, Y, Z: np.ones(np.shape(X), bool), sky[-1]); g.where(1, Y1, 1, X1, Y1, Z1, lambda X, Y, Z: (X % 6 == 3) & (Z % 6 == 3), 'gallery_lamp')
    for i, m in enumerate(sky): g.where(*box, lambda X, Y, Z: on(X, Y, Z) & (Y + np.sin(u(X, Z) * .4) * 1.2 >= i * Y1 / n), m)
    g.where(*box, lambda X, Y, Z: on(X, Y, Z) & (np.sin(u(X, Z) * .21 + 1) + np.sin(u(X, Z) * .13 + Y * .5) > 1.35) & (Y > Y1 * .55) & (Y % 7 < 3), 'white_concrete')
    if sun: a, b, r, m = sun; g.where(*box, lambda X, Y, Z: (Z <= 1) & (np.hypot(X - a, Y - b) < r), m)
    for m, h, w, k in hills: g.where(*box, lambda X, Y, Z: on(X, Y, Z) & (Y < h + np.sin(u(X, Z) * w + k) * 2.4 + np.sin(u(X, Z) * w * 2.7 + k) * 1.2), m)
    g.where(*box, lambda X, Y, Z: on(X, Y, Z) & (Y < land[1]), land[0])
def sc_ferry(g, st):
    shell(g, 'light_blue_concrete'); horizon(g, ('orange_terracotta', 'yellow_terracotta', 'yellow_concrete', 'light_blue_terracotta', 'light_blue_concrete'), (('light_blue_terracotta', 14, .11, 2), ('green_terracotta', 11, .2, 0), ('green_concrete', 8, .33, 4)), ('dirt', 5), (34, 19, 4.4, 'ochre_froglight'))
    for x, z, h in ((6, 6, 9), (42, 33, 10), (41, 6, 8)): g.box(x, 5, z, x, 5 + h, z, 'oak_wood'); g.sphere(x, 6 + h, z, 4, 'oak_leaves[persistent=true]', squash=.7); [g.box(x + a, 3 + h - k % 4, z + b, x + a, 5 + h, z + b, 'oak_leaves[persistent=true]') for k, (a, b) in enumerate(((3, 0), (-3, 1), (0, 3), (1, -3), (2, 2), (-2, -2)))]
    g.house(30, 4, 30, 38, 36, 4, wall='white_terracotta', roof='bricks', smoke=False); g.box(20, 5, 29, 26, 5, 31, 'spruce_slab[type=bottom]')
    if not st:
        for x, y, z in ((17, 7, 20), (29, 8, 22), (24, 9, 27), (15, 6, 25), (30, 7, 27), (20, 10, 19), (28, 6, 19)): g.sphere(x, y, z, .8, 'light_blue_stained_glass'); g.set(x, y + 1, z, 'white_stained_glass')
        for x, y, z in ((12, 17, 14), (15, 18, 12), (19, 17, 15), (33, 20, 24)): g.set(x, y, z, 'white_wool'); g.set(x - 1, y + (x % 2), z, 'light_gray_wool'); g.set(x + 1, y + (x % 2), z, 'light_gray_wool')
        g.box(33, 9, 14, 35, 9, 14, 'orange_terracotta'); g.set(36, 10, 14, 'orange_terracotta')
    g.box(2, 0, 2, 45, 3, 37, 'dirt'); g.box(2, 4, 2, 45, 4, 37, 'grass_block'); g.box(2, 2, 10, 45, 4, 28, 'water'); g.box(2, 1, 10, 45, 1, 28, 'gravel')
    for z in (6, 32): g.box(23, 5, z, 23, 9, z, 'stripped_oak_log')
    if st != 3: g.box(23, 8, 7, 23, 8, 31, 'chain')
    bx, bz = {0: (18, 21), 1: (18, 10), 2: (22, 16), 3: (24, 18)}[st]; tree_trunk(g, *{0: (5, 4, 17), 1: (34, 4, 20), 2: (12, 4, 19), 3: (13, 4, 20)}[st])
    if st == 3: g.box(bx, 3, bz, bx + 9, 8, bz, 'oak_planks'); g.box(bx + 1, 4, bz + 1, bx + 8, 7, bz + 1, 'spruce_planks')
    else:
        g.box(bx, 4, bz, bx + 9, 4, bz + 6, 'oak_planks'); g.walls(bx, 5, bz, bx + 9, 5, bz + 6, 'oak_fence'); g.box(bx + 4, 5, bz + 6, bx + 6, 5, bz + 6, 'air'); g.box(bx + 4, 5, bz, bx + 6, 5, bz, 'air')
    if not st:
        g.box(21, 4, 28, 25, 4, 30, 'oak_planks'); g.set(19, 5, 22, 'number_one'); g.mark('point:one_ferry', 19, 5, 22); g.set(19, 6, 22, 'lantern'); g.set(21, 5, 33, 'number_two'); g.set(26, 5, 23, 'number_three'); g.box(26, 5, 24, 26, 5, 25, 'barrel[facing=up]')
        g.mark('point:sc_ferry', 23, 5, 34); g.mark('npc:lew', 23, 5, 23); g.mark('sign:I. The lantern, moved to the bow', 19, 7, 22); g.mark('sign:II. The new rope he was going to buy on Friday', 21, 6, 33); g.mark('sign:III. The pedlar\'s trunk, put ashore', 26, 6, 23)
    for x, z in ((8, 34), (38, 34), (10, 5), (36, 5)): g.tree(x, 5, z, 'oak', 6)
    leave(g, 28, 5, 34, 'ferry')
def sc_oven(g, st):
    shell(g, 'white_terracotta'); X1, Y1, Z1 = (v - 2 for v in g.size)
    for x in (1, 6, 11, 16, X1): g.box(x, 1, 1, x, Y1, 1, 'dark_oak_log'); g.box(x, 1, Z1, x, Y1, Z1, 'dark_oak_log'); g.box(x, 10, 1, x, 10, Z1, 'dark_oak_log[axis=z]'); g.line((x, 10, 1), (x, Y1, Z1 // 2), 'dark_oak_wood'); g.line((x, 10, Z1), (x, Y1, Z1 // 2), 'dark_oak_wood')
    for z in (5, 13):
        for x, m in ((1, 'light_blue_concrete'), (X1, 'orange_concrete')): g.box(x, 3, z - 1, x, 6, z + 1, m); g.set(x, 5, z, 'white_concrete')
    [g.set(x, 9, 9, 'lantern[hanging=true]') for x in (6, 16)]; g.box(1, 11, 1, X1, 11, 5, 'spruce_planks'); [g.box(x, 12, 2, x + 1, 13, 3, 'hay_block') for x in (3, 7, 13, 17)]; g.box(2, 12, 5, X1 - 1, 12, 5, 'spruce_fence'); [g.box(X1 - 1, y, 5, X1 - 1, y, 5, 'ladder[facing=west]') for y in range(1, 12)]
    for x in range(3, 20, 2): g.set(x, 9, 6, 'chain'); g.set(x, 8, 6, ('iron_trapdoor[half=top]', 'cauldron', 'flower_pot')[x // 2 % 3])
    for z in (7, 9, 11): g.set(X1 - 1, 1, z, 'barrel[facing=up]'); g.set(X1 - 1, 2, z, 'hay_block')
    g.box(1, 0, 1, 21, 0, 17, 'oak_planks'); g.box(8, 1, 2, 12, 5, 3, 'bricks'); g.box(9, 1, 3, 11, 2, 3, 'smoker[facing=south,lit=true]'); g.box(9, 6, 2, 11, 8, 2, 'bricks'); g.table(5, 1, 10, 3, 1, 'oak'); g.set(6, 2, 10, 'cake'); g.shelf(18, 1, 2, 3, 3, 'south', 'barrel[facing=south]')
    if not st:
        g.set(13, 1, 4, 'number_one'); g.mark('point:one_oven', 13, 1, 4); g.set(3, 1, 8, 'number_two'); g.set(17, 1, 9, 'number_three'); g.set(18, 1, 9, 'cauldron'); g.box(8, 1, 4, 8, 3, 4, 'white_wool'); g.mark('point:sc_oven', 11, 1, 15); g.mark('npc:baker', 13, 1, 8)
        g.mark('sign:I. The apron, off the oven door', 13, 2, 4); g.mark('sign:II. The window, open', 3, 2, 8); g.mark('sign:III. The bucket, thrown', 17, 2, 9)
    if st == 1: g.box(5, 2, 10, 7, 2, 10, 'cake')
    if st == 2: g.box(1, 2, 7, 1, 4, 9, 'light_blue_concrete'); g.box(5, 2, 10, 7, 2, 10, 'black_carpet'); g.set(10, 1, 5, 'hay_block')
    if st == 3: g.where(5, 1, 3, 16, 7, 12, lambda X, Y, Z: rnd(X, Y, Z) > .8, 'white_wool'); g.box(8, 1, 4, 12, 1, 8, 'black_carpet')
    leave(g, 15, 1, 15, 'oven')
def sc_pond(g, st):
    shell(g, 'light_blue_concrete'); horizon(g, ('pink_concrete', 'magenta_terracotta', 'light_blue_terracotta', 'light_blue_concrete', 'blue_concrete'), (('white_concrete', 19, .16, 1), ('light_blue_terracotta', 14, .23, 3), ('green_terracotta', 9, 1.1, 0)), ('snow_block', 5), (9, 22, 2.6, 'sea_lantern'))
    g.where(12, 3, 2, 25, 26, 5, lambda X, Y, Z: np.abs(X - 18 - np.sin(Y * .4)) < 5.5 - Y * .12 - (Z - 2) * 1.1, mix(('packed_ice', 3), ('blue_ice', 2), ('snow_block', 1))); g.where(8, 3, 2, 29, 24, 4, lambda X, Y, Z: (np.abs(X - 18) > 5.5 - Y * .1) & (np.abs(X - 18) < 10 - Y * .15 + np.sin(Y) * 1.2) & (Z < 4), 'stone')
    for x, z in ((9, 25), (28, 25), (33, 16), (4, 15)): g.tree(x, 4, z, 'spruce', 12)
    g.sphere(27, 5, 27, 1.3, 'snow_block'); g.sphere(27, 7, 27, .9, 'snow_block'); g.set(27, 8, 27, 'carved_pumpkin[facing=north]'); g.lamp_post(23, 4, 28); g.lamp_post(10, 4, 20); g.house(29, 3, 19, 34, 23, 3, wall='spruce_planks', roof='snow_block', smoke=False)
    g.box(1, 0, 1, 35, 2, 31, 'dirt'); g.box(1, 3, 1, 35, 3, 31, 'snow_block'); d = lambda X, Z: np.hypot((X - 18) / 1.25, Z - 14); g.where(1, 2, 1, 35, 2, 31, lambda X, Y, Z: d(X, Z) < 10, 'water'); g.where(1, 3, 1, 35, 3, 31, lambda X, Y, Z: d(X, Z) < 10, 'ice'); g.where(1, 3, 1, 35, 3, 31, lambda X, Y, Z: d(X, Z) < 3.5, 'light_blue_stained_glass')
    for x, z in ((5, 6), (31, 7), (4, 26), (32, 26)): g.tree(x, 4, z, 'spruce', 8)
    if not st:
        g.set(14, 4, 26, 'number_one'); g.mark('point:one_pond', 14, 4, 26); g.set(18, 4, 27, 'number_two'); g.set(22, 4, 26, 'number_three'); g.mark('point:sc_pond', 18, 4, 29); g.mark('npc:skater', 14, 4, 14)
        g.mark('sign:I. The word "edge", painted where the edge is', 14, 5, 26); g.mark('sign:II. The dog, let off', 18, 5, 27); g.mark('sign:III. A rope, tied to him and that tree', 22, 5, 26)
    if st == 1: g.ring(18, 4, 14, 9, 'rope_barrier')
    if st == 2: g.where(1, 3, 1, 35, 3, 31, lambda X, Y, Z: np.hypot(X - 20, Z - 13) < 2, 'water'); g.set(12, 4, 23, 'gray_carpet'); g.set(14, 4, 22, 'gray_carpet')
    if st == 3: g.where(1, 3, 1, 35, 3, 31, lambda X, Y, Z: d(X, Z) < 6, 'water'); g.box(12, 3, 14, 26, 3, 14, 'spruce_log[axis=x]'); g.box(24, 4, 11, 27, 6, 17, 'spruce_leaves')
    leave(g, 24, 4, 28, 'pond')
def sc_bees(g, st):
    shell(g, 'light_blue_concrete'); horizon(g, ('yellow_terracotta', 'light_blue_terracotta', 'light_blue_concrete', 'light_blue_concrete', 'blue_concrete'), (('green_terracotta', 13, .15, 1), ('yellow_concrete', 9, .22, 2), ('lime_concrete', 6, .3, 5)), ('grass_block', 2), (24, 21, 3, 'shroomlight'))
    g.box(1, 0, 1, 29, 0, 25, 'grass_block'); hives = {0: (6, 11, 16, 21), 1: (6, 11, 16, 21), 2: (6, 11, 21), 3: (6,)}[st]
    # they have plans
    g.where(9, 1, 2, 21, 24, 5, lambda X, Y, Z: (np.hypot((X - 15) * 1.1, Z - 2) < 5.6 - Y * .2 + np.sin(Y * 1.3) * .5), mix(('honeycomb_block', 5), ('honey_block', 1), ('ochre_froglight', 1))); [g.box(x, y, 5 - (y > 8), x, y + 1, 5 - (y > 8), 'black_concrete') for x, y in ((13, 5), (17, 5), (15, 10), (14, 14))]
    for x, z in ((4, 21), (26, 21), (26, 15), (3, 15)): g.tree(x, 1, z, 'oak', 6); g.set(x + 1, 1, z + 1, 'pink_petals[flower_amount=4]')
    for x in hives: g.set(x, 1, 6, 'oak_fence'); g.set(x, 2, 6, 'beehive[facing=south,honey_level=5]')
    g.garden(3, 0, 9 if st != 1 else 1, 26, 11 if st != 1 else 3, ('allium', 'late_thyme_plant', 'cornflower', 'allium'), 'grass_block'); g.box(13, 0, 12, 16, 0, 24, 'dirt_path')
    if not st:
        g.set(10, 1, 14, 'number_one'); g.mark('point:one_bees', 10, 1, 14); g.set(20, 1, 14, 'number_two'); g.set(24, 1, 8, 'number_three'); g.mark('point:sc_bees', 15, 1, 22); g.mark('npc:beekeeper', 15, 1, 14)
        g.mark('sign:I. The lavender, moved behind the hives', 10, 2, 14); g.mark('sign:II. The hat, left on a post', 20, 2, 14); g.mark('sign:III. The smoke, twice as much', 24, 2, 8)
    if st == 2: g.set(20, 1, 14, 'oak_fence'); g.set(20, 2, 14, 'bee_nest[facing=south]'); g.set(20, 3, 14, 'hay_block')
    if st == 3: g.where(3, 1, 4, 26, 7, 14, lambda X, Y, Z: rnd(X, Y, Z) > .86, 'light_gray_stained_glass'); g.box(10, 1, 6, 22, 1, 7, 'campfire')
    leave(g, 19, 1, 22, 'bees')
def brighten(g):
    for x in range(4, g.size[0] - 2, 6):
        for z in range(4, g.size[2] - 2, 6):
            for y in range(6, g.size[1] - 2, 6): g.light(x, y, z, 15)
SCENES = {'ferry': (sc_ferry, (48, 34, 40), 110, 180), 'oven': (sc_oven, (23, 20, 19), 150, 20), 'pond': (sc_pond, (37, 32, 33), 160, 75), 'bees': (sc_bees, (31, 30, 27), 150, 130)}
for id, (f, size, dist, deg) in SCENES.items():
    @build(f'sc_{id}', size=size)
    def draw(g, f=f): f(g, 0); brighten(g)
    site(f'sc_{id}', f'Inside: {id}', dist, deg, y=12, pad=0, icon='none', safe=True, id=f'inside_{id}'); change({f'scene_{id}': 'before'}, [put(f'inside_{id}', f'sc_{id}')])
    for n in (1, 2, 3):
        @build(f'{id}_{n}', size=size)
        def draw(g, f=f, n=n): f(g, n); brighten(g)
        change({f'scene_{id}': str(n)}, [put(f'inside_{id}', f'{id}_{n}')])
@build('sc_school', size=(37, 30, 29))
def sc_school(g):
    shell(g, 'white_terracotta'); g.where(1, 9, 1, 35, 28, 27, lambda X, Y, Z: ((X < 2) | (X > 34) | (Z < 2) | (Z > 26) | (Y > 27)) & (Y > 12 + np.sin(X * .9 + Z * .7) * 2.5), mix(('gray_concrete', 5), ('light_gray_concrete', 3), ('white_concrete', 1))); [g.line((x, 10, z), (18 + (x - 18) * .5, 24, z), 'dark_oak_wood', .5) for x in (1, 35) for z in (4, 12, 20, 26)]; [g.box(2, y, z, 5, y + 3, z + 3, 'light_blue_concrete') for y, z in ((3, 17), (3, 22)) if False]; g.box(1, 9, 24, 35, 9, 24, 'dark_oak_log[axis=x]'); g.box(1, 0, 1, 35, 0, 27, 'oak_planks'); g.box(12, 1, 1, 24, 5, 1, 'green_terracotta'); g.where(1, 1, 2, 35, 9, 14, lambda X, Y, Z: (Y < 7 - np.abs(X - 18) * .32 - np.abs(Z - 6) * .55 + rnd(X, 1, Z) * 2), 'dark_oak_planks'); g.where(1, 1, 2, 35, 9, 14, lambda X, Y, Z: (Y < 6 - np.abs(X - 18) * .32 - np.abs(Z - 6) * .55 + rnd(X, 1, Z) * 2), mix(('bricks', 2), ('spruce_planks', 3), ('cobblestone', 1)))
    g.box(15, 1, 5, 21, 3, 14, 'air'); g.box(14, 4, 5, 22, 4, 13, 'dark_oak_planks'); g.box(16, 3, 6, 20, 3, 7, 'spruce_slab[type=top]'); g.box(15, 1, 10, 21, 3, 10, 'fallen_roof'); g.mark('point:beam_gate', 18, 1, 10); g.mark('npc:nettie_hurt', 18, 1, 8); g.light(18, 2, 7, 11)
    for x in (4, 9, 27, 32):
        for z in (18, 22): g.set(x, 1, z, 'oak_slab[type=top]'); g.set(x, 1, z + 1, 'oak_stairs[facing=south]')
    for i, (x, z) in enumerate(((11, 15), (14, 16), (17, 15), (20, 16), (23, 15), (26, 16)), 1): g.set(x, 1, z, 'fallen_roof'); g.mark(f'point:dig_{i}', x, 1, z)
    mat(g, 'beam_a', 6, 1, 14); mat(g, 'beam_b', 30, 1, 14); g.mark('point:sc_school', 18, 1, 25); g.mark('npc:bram_here', 22, 1, 24); leave(g, 13, 1, 25, 'school'); brighten(g)

# --- the alternate futures --------------------------------------------------------------------------------------------
@build('fut_sun', size=(77, 84, 77))
def fut_sun(g):
    """The city that fed it, storey on storey, looking in. Overhead what it became."""
    c = 38; g.cyl(c, 0, c, 38, 83, 'polished_blackstone'); g.cyl(c, 1, c, 32, 81, 'air'); facade(g, c, 32, 3, 62, ('mud_bricks', 'brown_terracotta', 'orange_terracotta', 'bricks', 'polished_blackstone_bricks'), 'shroomlight', seed=3)
    for y in (3, 21, 39, 57): g.ring(c, y, c, 32, 'cut_copper'); [g.set(*(lambda a: (round(c + 32 * math.cos(a)), y + 1, round(c + 32 * math.sin(a))))(math.radians(d + y)), 'lantern') for d in range(0, 360, 20)]
    # washing lines, and nobody to take them in
    for i, (a, b, y) in enumerate(((10, 130, 18), (200, 320, 26), (95, 250, 34), (300, 60, 40), (150, 290, 47))):
        p, q = [(c + 31 * math.cos(math.radians(v)), c + 31 * math.sin(math.radians(v))) for v in (a, b)]
        for t in np.linspace(0, 1, 60): x, z = p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t; yy = y - 5 * math.sin(math.pi * t); g.set(x, yy, z, 'chain[axis=x]'); w = int(t * 20); w % 3 == 1 and g.set(x, yy - 1, z, ('red_wool', 'orange_wool', 'white_wool', 'yellow_wool')[(w + i) % 4])
    for r, m in ((32, 'magma_block'), (27.4, 'smooth_quartz'), (20.4, 'bone_block'), (13.6, 'smooth_quartz'), (6.8, 'bone_block')): g.disc(c, 0, c, r, m)
    for r in (27, 20, 13.4, 6.6): g.ring(c, 0, c, r, 'gilded_blackstone')
    # the shell it came out of: seven great shards, leaning in
    for k in range(7):
        a = math.radians(k * 360 / 7 + 12)
        for t in np.linspace(0, 1, 40): r = 30 - 9 * t ** 2; w = 4.2 * (1 - t) + .4; g.where(*[v for v in (c + r * math.cos(a) - 5, 1 + 36 * t, c + r * math.sin(a) - 5, c + r * math.cos(a) + 5, 2 + 36 * t, c + r * math.sin(a) + 5)], lambda X, Y, Z: (np.abs((X - c) * math.cos(a) + (Z - c) * math.sin(a) - r) < 1) & (np.abs(-(X - c) * math.sin(a) + (Z - c) * math.cos(a) + np.sin(Y * .9 + k) * .8) < w), mix(('bone_block', 5), ('smooth_quartz', 2), ('ochre_froglight', 1)))
    # the ring of collars still hangs, broken. The sun itself comes down with her (worlds/MuseumExtra.java)
    for k in range(3): g.ring(c, 66 + k * 3, c, 12 + k * 4, 'waxed_cut_copper' if k % 2 else 'gilded_blackstone', t=2)
    for k in range(8): a = math.radians(k * 45); g.line((c + 12 * math.cos(a), 66, c + 12 * math.sin(a)), (c + 32 * math.cos(a), 78, c + 32 * math.sin(a)), 'chain')
    g.disc(c, 81, c, 14, 'shroomlight'); g.disc(c, 80, c, 9, 'magma_block')
    for x in range(c - 24, c + 25, 12):
        for z in range(c - 24, c + 25, 12): [g.light(x, y, z, 12) for y in (5, 20, 38, 56)]
    g.mark('point:sc_fut_sun', c, 1, c + 25); g.mark('boss:sunkeeper_devoured', c, 1, c - 5); g.mark('rematch:sunkeeper_devoured', c + 10, 1, c + 24); g.mark('point:fut_sun_mid', c, 1, c); leave(g, c - 5, 1, c + 26, 'fut_sun')

@build('fut_tea', size=(77, 60, 77))
def fut_tea(g):
    """You are as tall as a teaspoon. The arena is the table."""
    c = 38; g.hollow(0, 0, 0, 76, 59, 76, 'yellow_terracotta', floor='brown_concrete', roof='white_terracotta'); g.box(1, 1, 1, 75, 1, 75, mix(('birch_planks', 5), ('stripped_birch_wood', 1)))
    for i in range(1, 76):
        if i % 6 < 3: g.box(i, 2, 0, i, 58, 0, 'pink_terracotta'); g.box(i, 2, 76, i, 58, 76, 'pink_terracotta'); g.box(0, 2, i, 0, 58, i, 'pink_terracotta'); g.box(76, 2, i, 76, 58, i, 'pink_terracotta')
    # windows forty feet high with the same low sun in each
    for x in (18, 38, 58):
        for z in (0, 76): g.where(x - 7, 10, z, x + 7, 46, z, lambda X, Y, Z: (np.abs(X - x) < 6) & ((Y < 38) | (np.hypot(X - x, (Y - 38) * .9) < 6)), 'yellow_stained_glass'); g.where(x - 7, 10, z, x + 7, 46, z, lambda X, Y, Z: np.hypot(X - x, Y - 19) < 4.5, 'ochre_froglight'); g.where(x - 7, 10, z, x + 7, 46, z, lambda X, Y, Z: (np.abs(X - x) < 6) & (Y < 15), 'orange_terracotta'); g.box(x, 10, z, x, 44, z, 'smooth_quartz'); g.box(x - 6, 28, z, x + 6, 28, z, 'smooth_quartz')
    # the table: a cloth in squares, hanging over the edge
    d = lambda X, Z: np.hypot(X - c, Z - c); g.where(4, 12, 4, 72, 16, 72, lambda X, Y, Z: d(X, Z) < 31 + (16 - Y) * .4, 'white_concrete'); g.where(4, 16, 4, 72, 16, 72, lambda X, Y, Z: (d(X, Z) < 31) & ((np.floor(X / 5) + np.floor(Z / 5)) % 2 == 0), 'pink_concrete'); g.where(4, 4, 4, 72, 16, 72, lambda X, Y, Z: (np.abs(d(X, Z) - 31.5) < 1) & (Y > 9 + 3 * np.sin(np.arctan2(Z - c, X - c) * 16)), mix(('white_wool', 3), ('pink_wool', 1))); g.cyl(c, 2, c, 5, 10, 'dark_oak_planks')
    g.where(4, 17, 4, 72, 17, 72, lambda X, Y, Z: np.abs(d(X, Z) - 30) < .7, 'white_wool')
    # a cup the size of a house, a pot the size of a church, cake
    def cup(x, z, r, h, col, tea=True): g.disc(x, 17, z, r + 3, 'smooth_quartz'); g.ring(x, 17, z, r + 3, col); g.where(x - r - 5, 18, z - r - 5, x + r + 5, 18 + h, z + r + 5, lambda X, Y, Z: (np.hypot(X - x, Z - z) < r - 1.6 + (Y - 18) / h * 1.6), 'smooth_quartz'); g.where(x - r, 19, z - r, x + r, 18 + h, z + r, lambda X, Y, Z: (np.hypot(X - x, Z - z) < r - 2.7 + (Y - 18) / h * 1.6), 'air'); tea and g.where(x - r, 19, z - r, x + r, 16 + h, z + r, lambda X, Y, Z: (np.hypot(X - x, Z - z) < r - 2.7 + (Y - 18) / h * 1.6), 'orange_stained_glass'); g.ring(x, 18 + h, z, r, col); g.ring(x + r + 1, 18 + h / 2, z, h / 3, col, axis='z')
    cup(c - 25, c - 8, 5, 8, 'light_blue_concrete'); cup(c + 25, c - 6, 5, 8, 'magenta_concrete'); cup(c - 20, c + 16, 4, 6, 'lime_concrete')
    x, z = c, 13; g.sphere(x, 27, z, 10, mix(('pink_terracotta', 9), ('pink_concrete', 2)), squash=.95); g.ring(x, 27, z, 10, 'gold_block'); g.ring(x, 30, z, 9.6, 'gold_block'); g.disc(x, 36, z, 5, 'gold_block'); g.sphere(x, 38, z, 2, 'gold_block'); g.line((x + 9, 24, z + 2), (x + 17, 34, z + 6), 'pink_terracotta', 1.8); g.sphere(x + 17, 34, z + 6, 1.6, 'gold_block'); g.ring(x - 11, 27, z, 5, 'gold_block', axis='z', t=2)
    g.where(c + 14, 17, c + 12, c + 27, 26, c + 26, lambda X, Y, Z: np.hypot(X - c - 20, Z - c - 19) < 6.4, mix(('white_concrete', 4), ('pink_concrete', 1))); [g.cyl(c + 20, y, c + 19, 6.4, 1, 'red_concrete') for y in (20, 23)]; [(g.box(c + 20 + round(4.5 * math.cos(a)), 27, c + 19 + round(4.5 * math.sin(a)), c + 20 + round(4.5 * math.cos(a)), 30, c + 19 + round(4.5 * math.sin(a)), 'light_blue_concrete'), g.set(c + 20 + round(4.5 * math.cos(a)), 31, c + 19 + round(4.5 * math.sin(a)), 'shroomlight')) for a in np.linspace(0, 6.28, 7)[:-1]]; g.sphere(c + 20, 28, c + 19, 1.6, 'red_concrete')
    for x, z, q in ((c - 9, c + 20, 3), (c + 11, c - 14, 3), (c - 14, c - 16, 2), (c - 12, c + 23, 2)): g.box(x, 17, z, x + q - 1, 16 + q, z + q - 1, 'quartz_block')
    g.line((c - 13, 17, c + 26), (c + 4, 17, c + 29), 'iron_block', .6); g.sphere(c - 15, 17, c + 25, 2.2, 'iron_block', squash=.5)
    # who sits here is larger still: backs of chairs, and empty sleeves on the cloth
    for deg in range(0, 360, 45):
        a = math.radians(deg + 22.5); x, z = c + 35 * math.cos(a), c + 35 * math.sin(a); g.box(x - 2, 2, z - 2, x + 2, 34 + deg % 90 / 9, z + 2, 'dark_oak_planks'); g.box(x - 3, 34 + deg % 90 / 9, z - 3, x + 3, 36 + deg % 90 / 9, z + 3, 'red_wool'); g.set(x, 37 + deg % 90 / 9, z, 'gold_block')
    for x in (22, 54): g.box(x, 46, c, x, 58, c, 'chain'); g.ring(x, 45, c, 6, 'gold_block'); g.box(x - 6, 45, c, x + 6, 45, c, 'gold_block'); g.box(x, 45, c - 6, x, 45, c + 6, 'gold_block'); [g.set(x + round(6 * math.cos(a)), 46, c + round(6 * math.sin(a)), 'gallery_lamp') for a in np.linspace(0, 6.28, 13)[:-1]]
    for x in range(c - 24, c + 25, 12):
        for z in range(c - 24, c + 25, 12): [g.light(x, y, z, 13) for y in (21, 34, 48)]
    g.mark('point:sc_fut_tea', c, 17, c + 25); g.mark('boss:long_afternoon', c, 17, c - 10); g.mark('rematch:long_afternoon', c + 9, 17, c + 26); g.mark('point:fut_tea_mid', c, 17, c); leave(g, c - 5, 17, c + 27, 'fut_tea')

@build('fut_moon', size=(89, 90, 89))
def fut_moon(g):
    """The square of Firstmark, on its way up, with everything that hung on it."""
    c = 44; g.box(1, 1, 1, 87, 88, 87, 'air'); g.where(0, 0, 0, 88, 89, 88, lambda X, Y, Z: (X < 1) | (X > 87) | (Z < 1) | (Z > 87) | (Y < 1) | (Y > 88), 'black_concrete'); g.where(0, 0, 0, 88, 89, 88, lambda X, Y, Z: ((X < 1) | (X > 87) | (Z < 1) | (Z > 87) | (Y < 1) | (Y > 88)) & (rnd(X, Y, Z) > .988), 'sea_lantern'); T = 40
    # below: the town with a hole in it, very small
    g.box(1, 1, 1, 87, 1, 87, mix(('green_concrete', 4), ('green_terracotta', 2))); g.where(1, 1, 1, 87, 1, 87, lambda X, Y, Z: np.hypot(X - c, Z - c) < 14, 'brown_concrete'); [(g.box(x, 2, z, x + 1, 2, z + 1, 'white_terracotta'), g.box(x, 3, z, x + 1, 3, z + 1, 'bricks'), g.set(x + 2, 2, z, 'shroomlight')) for x, z in ((20, 24), (26, 60), (64, 30), (60, 66), (44, 22), (22, 42), (68, 48), (40, 68), (14, 14), (74, 74))]; g.box(1, 1, 52, 87, 1, 54, 'light_blue_concrete')
    # the piece itself: paving, soil, roots, a cellar cut in half, the end of a water pipe
    g.where(8, 14, 8, 80, T - 1, 80, lambda X, Y, Z: np.hypot(X - c, Z - c) + np.sin(X * .7) * 1.6 + np.cos(Z * .6) * 1.8 < 6 + 25 * ((Y - 13) / (T - 14)) ** .55, ramp(16, T - 3, 'stone', 'coarse_dirt', 'dirt')); g.where(8, T, 8, 80, T, 80, lambda X, Y, Z: np.maximum(np.abs(X - c), np.abs(Z - c)) + np.hypot(X - c, Z - c) * .5 < 40, mix(('stone_bricks', 5), ('andesite', 3), ('cobblestone', 2)))
    for i in range(26): a, r = i * 2.4, 5 + i * .8; x, z = c + r * math.cos(a), c + r * math.sin(a); any(not g.free(round(x), k, round(z)) for k in (24, 25, 26)) and g.line((x, 24, z), (x + 3 * math.cos(a * 3), 8 + i % 7, z + 3 * math.sin(a * 2)), 'mangrove_roots' if i % 2 else 'dark_oak_wood')
    g.box(c + 14, T - 8, c + 14, c + 21, T - 2, c + 22, 'bricks'); g.box(c + 15, T - 7, c + 15, c + 25, T - 3, c + 25, 'air'); g.set(c + 16, T - 7, c + 16, 'barrel[facing=up]'); g.set(c + 16, T - 3, c + 17, 'lantern[hanging=true]')
    for e in (-18, -9, 9, 18): g.where(10, T, 10, 78, T, 78, lambda X, Y, Z: ((X == c + e) | (Z == c + e)) & (np.maximum(np.abs(X - c), np.abs(Z - c)) < 25), 'white_concrete')
    g.box(c, T + 1, c, c, T + 5, c, 'mossy_stone_bricks'); g.box(c - 1, T + 1, c - 1, c + 1, T + 1, c + 1, 'stone_brick_slab[type=bottom]')
    for x, z, w, r in ((c - 24, c - 22, 'white_terracotta', 'bricks'), (c + 15, c - 24, 'light_blue_terracotta', 'dark_oak_planks'), (c - 25, c + 9, 'yellow_terracotta', 'spruce_planks')): g.house(x, T, z, x + 8, z + 7, 5, wall=w, roof=r, smoke=False)
    for x, z in ((c - 12, c + 8), (c + 18, c + 8), (c - 8, c + 22), (c + 9, c + 20), (c - 12, c - 12), (c + 12, c - 12)): g.lamp_post(x, T + 1, z)
    # hazard tape and the glass it cannot be fallen through
    edge = lambda X, Z: np.maximum(np.abs(X - c), np.abs(Z - c)) + np.hypot(X - c, Z - c) * .5; g.where(8, T + 1, 8, 80, T + 1, 80, lambda X, Y, Z: (edge(X, Z) >= 38.6) & (edge(X, Z) < 40), 'yellow_concrete'); g.where(8, T + 1, 8, 80, T + 1, 80, lambda X, Y, Z: (edge(X, Z) >= 38.6) & (edge(X, Z) < 40) & ((X + Z) % 4 < 2), 'black_concrete'); g.where(8, T + 2, 8, 80, T + 14, 80, lambda X, Y, Z: (edge(X, Z) >= 38.6) & (edge(X, Z) < 40), 'barrier')
    # four corners on chains, up to a crane that stands on the moon
    for a in (-1, 1):
        for b in (-1, 1): g.line((c + a * 24, T + 1, c + b * 24), (c + a * 8, 74, c + b * 8 - 6), 'chain'); g.sphere(c + a * 24, T + 1, c + b * 24, 1.6, 'yellow_concrete')
    g.sphere(c, 98, c - 16, 26, mix(('end_stone', 5), ('light_gray_concrete', 3), ('smooth_quartz', 1), ('sea_lantern', 1))); [g.sphere(x, y, z, r, 'gray_concrete') for x, y, z, r in ((c + 8, 77, c - 4, 3), (c - 12, 79, c - 10, 4), (c + 2, 73, c - 20, 3))]
    g.box(c - 9, 74, c - 7, c + 9, 75, c - 5, 'yellow_concrete'); g.box(c - 1, 70, c - 7, c + 1, 78, c - 5, 'yellow_concrete'); [g.set(c + x, 73, c - 6, 'gallery_lamp') for x in (-8, -4, 4, 8)]
    # other loans, waiting for a signature
    for x, y, z, r in ((14, 54, 20, 5), (74, 60, 24, 6), (16, 30, 70, 5), (74, 34, 68, 4), (12, 68, 60, 4)): g.cone(x, y - r * 1.4, z, r, r * 1.4, 'dirt', down=True) if 'down' in g.cone.__code__.co_varnames else g.where(x - r, y - 2 * r, z - r, x + r, y, z + r, lambda X, Y, Z: np.hypot(X - x, Z - z) < r * (1 - (y - Y) / (2 * r)), 'dirt'); g.disc(x, y, z, r, 'grass_block'); r > 4 and g.tree(x + 2, y + 1, z, 'oak', 5); g.box(x - 2, y + 1, z - 2, x, y + 2, z, 'white_terracotta'); g.box(x - 2, y + 3, z - 2, x, y + 3, z, 'bricks'); g.set(x - 1, y + 1, z + 1, 'lantern'); g.box(x, y + 4, z, x, 87, z, 'chain')
    for x in range(c - 20, c + 21, 10):
        for z in range(c - 20, c + 21, 10): [g.light(x, y, z, 14) for y in (T + 5, T + 15)]
    g.mark('point:sc_fut_moon', c, T + 1, c + 22); g.mark('boss:full_moon', c, T + 1, c - 10); g.mark('rematch:full_moon', c + 9, T + 1, c + 23); g.mark('point:fut_moon_mid', c, T + 1, c + 2); leave(g, c - 5, T + 1, c + 23, 'fut_moon')

# The four boxes: every end but the one that was chosen. They change nothing.
ENDS = ('inherit', 'release', 'destroy', 'complete'); BOXC = 34
def box_spot(i): return (-1 if i % 2 == 0 else 1), (-1 if i < 2 else 1)
@build('four_boxes', size=(69, 58, 74), base=(BOXC, 0, BOXC))
def four_boxes(g):
    """Travelling panoramas that have stopped travelling. A lens as tall as a house on each, and one hole for people."""
    c = BOXC; g.disc(c, 0, c, 33, mix(('gravel', 4), ('marble_floor', 1), ('clipped_lawn', 2))); g.box(c - 2, 0, c - 24, c + 2, 0, c + 39, 'night_marble'); g.box(c - 24, 0, c - 2, c + 24, 0, c + 2, 'night_marble')
    for i, (paint, trim) in enumerate((('midnight_pane', 'purple_terracotta'), ('white_concrete', 'yellow_terracotta'), ('moss_block', 'red_terracotta'), ('verde', 'brass'))):
        q, w = box_spot(i); x0, z0 = (c + 3 if q > 0 else c - 23), (c + 3 if w > 0 else c - 23); x1, z1 = x0 + 20, z0 + 20; mx, mz = x0 + 10, z0 + 10
        g.hollow(x0, 0, z0, x1, 18, z1, 'dark_oak_planks', floor='parquet', roof='dark_oak_planks'); g.walls(x0, 1, z0, x1, 2, z1, 'plinth_stone')
        for x in (x0, mx, x1): [g.box(x, 1, z, x, 18, z, 'dark_oak_log') for z in (z0, z1)]
        for z in (z0, mz, z1): [g.box(x, 1, z, x, 18, z, 'dark_oak_log') for x in (x0, x1)]
        g.walls(x0 - 1, 18, z0 - 1, x1 + 1, 18, z1 + 1, trim); g.hip(x0 - 1, 19, z0 - 1, x1 + 1, z1 + 1, COP, top=6); g.box(mx - 2, 25, mz - 2, mx + 2, 28, mz + 2, 'dark_oak_planks'); g.hip(mx - 3, 29, mz - 3, mx + 3, mz + 3, COP); g.set(mx, 27, mz + 2 * w, 'gallery_lamp'); g.set(mx + 2 * q, 27, mz, 'gallery_lamp')
        # the lens looks outwards, and something looks back
        fx, fz = (x1 if q > 0 else x0), (z1 if w > 0 else z0)
        for k in range(4): g.ring(fx + q * (k + 1), 10, mz, 6 + k * .6, 'brass' if k < 3 else 'gilded_panel', axis='x'); g.ring(mx, 10, fz + w * (k + 1), 6 + k * .6, 'brass' if k < 3 else 'gilded_panel', axis='z')
        g.where(fx, 3, mz - 8, fx, 17, mz + 8, lambda X, Y, Z: np.hypot(Y - 10, Z - mz) < 5.6, paint); g.where(mx - 8, 3, fz, mx + 8, 17, fz, lambda X, Y, Z: np.hypot(Y - 10, X - mx) < 5.6, paint)
        g.where(fx + q, 3, mz - 8, fx + q, 17, mz + 8, lambda X, Y, Z: np.hypot(Y - 10, Z - mz) < 5.4, 'light_blue_stained_glass'); g.where(mx - 8, 3, fz + w, mx + 8, 17, fz + w, lambda X, Y, Z: np.hypot(Y - 10, X - mx) < 5.4, 'light_blue_stained_glass')
        g.sphere(fx, 11, mz + 2, 1.2, 'gallery_lamp'); g.sphere(mx + 2, 11, fz, 1.2, 'gallery_lamp')
        # inside: a small world with painted edges
        r = Grid((19, 17, 19), base=(0, 0, 0)); ending_scene(r, i); g.paste(r, x0 + 1, 1, z0 + 1)
        d, dz = c + 3 * q, c + 8 * w; g.box(d, 1, dz - 1, d, 4, dz + 1, 'shutter'); g.box(d + q, 1, dz - 1, d + q, 4, dz + 1, 'air'); [g.box(d - q, 1, dz + a, d - q, 5, dz + a, 'gilded_panel') for a in (-2, 2)]; g.box(d - q, 5, dz - 2, d - q, 5, dz + 2, 'gilded_panel')
        g.mark(f'point:box_{ENDS[i]}', mx, 2, mz + 4); g.mark('sign:' + ('I. Somebody sat down.', 'II. Somebody opened the door.', 'III. Somebody pulled out three pegs.', 'IV. Everybody signed.')[i], d - q, 2, dz + 2 * w + w); g.light(mx, 7, mz, 14); g.light(mx, 3, z0 + 4, 12)
    # where the alleys cross: a drum with slits, and pictures in it that nearly move
    for y in range(0, 24): g.set(c, y, c, 'brass')
    for a, b in ((-3, -3), (3, -3), (-3, 3), (3, 3)): g.box(c + a, 1, c + b, c + a, 22, c + b, 'marble')
    g.disc(c, 22, c, 9, 'dark_oak_planks'); g.cyl(c, 23, c, 9, 9, 'midnight_pane', t=1); g.where(c - 9, 25, c - 9, c + 9, 30, c + 9, lambda X, Y, Z: (np.abs(np.hypot(X - c, Z - c) - 8.6) < 1) & (np.floor((np.degrees(np.arctan2(X - c, Z - c)) + 360) % 360 / 15) % 2 == 0), 'gallery_lamp'); g.ring(c, 23, c, 9, 'gilded_panel'); g.ring(c, 32, c, 9, 'gilded_panel'); g.cone(c, 33, c, 10, 9, COP, r2=1); g.box(c, 42, c, c, 47, c, 'brass'); g.ring(c, 48, c, 3, 'gilded_panel', axis='z'); g.set(c, 48, c, 'gallery_lamp')
    for a in range(4): x, z = c + 6 * (a % 2 * 2 - 1), c + 6 * (a // 2 * 2 - 1); g.line((x, 19, z), (c, 22, c), 'brass')
    for q in (-1, 1):
        for z in (c + 26, c + 32, c + 38): g.box(c + q * 4, 1, z, c + q * 4, 6, z, 'brass'); g.set(c + q * 4, 7, z, 'gallery_lamp'); g.line((c + q * 4, 6, z), (c + q * 4, 6, z - 6), 'chain')
        g.bench(c + q * 6, 1, c + 29, 2, 'west' if q > 0 else 'east') if hasattr(g, 'bench') else None
    g.box(c - 4, 7, c + 38, c + 4, 9, c + 38, 'gilded_panel'); g.box(c - 3, 8, c + 38, c + 3, 8, c + 38, 'velvet_drape'); g.mark('sign:Four boxes. One of them will not open. That one is yours.', c + 3, 2, c + 26); g.lamp_post(c - 26, 1, c); g.lamp_post(c + 26, 1, c); g.lamp_post(c, 1, c - 26)

def ending_scene(g, i):
    """19 x 17 x 19, floor at 0, the door in the corner towards the middle of the building."""
    c = 9; q, w = box_spot(i); X1 = 18; g.box(0, 0, 0, X1, 0, X1, ('night_marble', 'clipped_lawn', 'gravel', 'parquet')[i]); g.box(1, 1, 1, 17, 15, 17, 'air'); inside = lambda X, Y, Z: (X < 1) | (X > 17) | (Z < 1) | (Z > 17) | (Y > 15); u = lambda X, Z: np.where((Z < 1) | (Z > 17), X, Z + 23.)
    if i == 0:
        # one chair, nine lines, all the lamps lit, and a cup that went cold
        g.where(0, 1, 0, X1, 16, X1, inside, 'midnight_pane'); g.where(0, 1, 0, X1, 16, X1, lambda X, Y, Z: inside(X, Y, Z) & (rnd(X, Y, Z) > .93), 'star_pane'); g.disc(c, 1, c, 3, 'plinth_stone'); g.box(c - 1, 2, c - 1, c + 1, 2, c + 1, 'dark_oak_planks'); g.box(c - 1, 3, c - 1, c + 1, 7, c - 1, 'dark_oak_planks'); g.set(c, 8, c - 1, 'gilded_panel'); [g.set(c + a, 3, c, 'dark_oak_planks') for a in (-1, 1)]
        for k in range(9): a = k * 2 * math.pi / 9; e = (c + 7 * math.cos(a), 7 + 5 * abs(math.sin(k * 1.9)), c + 7 * math.sin(a)); g.line((c, 4, c), e, 'chain'); g.sphere(*e, 1.3, ('ochre_froglight', 'pearlescent_froglight', 'verdant_froglight')[k % 3])
        g.set(c + 3, 2, c + 1, 'dark_oak_fence'); g.set(c + 3, 3, c + 1, 'flower_pot'); g.mark('sign:Everyone was safe. Somebody was tired.', c, 2, c + 4)
    if i == 1:
        # a white door standing open in a garden, coats left on the grass, and one goose too many
        g.where(0, 1, 0, X1, 16, X1, inside, 'white_concrete'); g.where(0, 1, 0, X1, 16, X1, lambda X, Y, Z: inside(X, Y, Z) & (Y < 11 + np.sin(u(X, Z) * .5)), 'yellow_terracotta'); g.where(0, 1, 0, X1, 16, X1, lambda X, Y, Z: inside(X, Y, Z) & (Y < 7 + np.sin(u(X, Z) * .4) * 1.5), 'pink_concrete'); g.where(0, 1, 0, X1, 16, X1, lambda X, Y, Z: inside(X, Y, Z) & (Y < 4 + np.sin(u(X, Z) * .7)), 'lime_concrete'); g.sphere(c, 10, 1, 2.6, 'shroomlight')
        g.box(c - 3, 1, 3, c + 3, 9, 3, 'smooth_quartz'); g.box(c - 2, 1, 3, c + 2, 8, 3, 'air'); g.box(c - 2, 1, 4, c - 2, 8, 7, 'smooth_quartz'); g.set(c - 1, 4, 7, 'gold_block'); g.box(c - 1, 0, 3, c + 1, 0, 17, 'dirt_path')
        for x, z, m in ((3, 8, 'red'), (5, 12, 'blue'), (13, 9, 'green'), (15, 13, 'brown'), (12, 15, 'orange'), (4, 15, 'gray')): g.set(x, 1, z, m + '_carpet'); g.set(x + 1, 1, z, m + '_wool')
        g.box(12, 1, 6, 13, 1, 6, 'white_wool'); g.set(13, 2, 6, 'white_wool'); g.set(13, 3, 6, 'white_wool'); g.set(14, 3, 6, 'orange_terracotta'); g.tree(3, 1, 4, 'cherry', 6); g.mark('sign:They took everybody along. And a goose.', c + 4, 2, 10)
    if i == 2:
        # the chair in pieces with grass in it, nine cut strings, two lamps that cannot stand alone
        g.where(0, 1, 0, X1, 16, X1, inside, 'light_gray_concrete'); g.where(0, 1, 0, X1, 16, X1, lambda X, Y, Z: inside(X, Y, Z) & (Y < 9 + np.sin(u(X, Z) * .5) * 2), 'light_blue_terracotta'); g.where(0, 1, 0, X1, 16, X1, lambda X, Y, Z: inside(X, Y, Z) & (Y < 5 + np.sin(u(X, Z) * .9)), 'green_terracotta')
        g.where(2, 1, 2, 16, 2, 16, lambda X, Y, Z: (rnd(X, Y, Z) > .9 - (Y == 1) * .35) & (np.hypot(X - c, Z - c) < 5.4), mix(('moss_block', 2), ('dark_oak_planks', 2), ('cobblestone', 1))); g.line((c - 3, 1, c - 2), (c - 1, 7, c - 3), 'dark_oak_planks'); g.line((c + 2, 1, c - 3), (c + 5, 4, c - 1), 'dark_oak_planks'); [g.box(x, 1, z, x, 2, z, 'stripped_oak_log') for x, z in ((c - 1, c + 4), (c + 1, c + 5), (c + 3, c + 4))]
        for k in range(9): a = k * 2 * math.pi / 9 + .2; x, z = c + 7 * math.cos(a), c + 7 * math.sin(a); g.box(x, 9 + k % 3, z, x, 15, z, 'chain'); g.sphere(x, 9 + k % 3, z, .9, 'redstone_lamp' if k in (2, 5) else 'pearlescent_froglight')
        g.tree(c, 2, c, 'oak', 5); g.mark('sign:It was very quiet. Then very loud. Then people sorted it out.', c + 4, 2, c + 6)
    if i == 3:
        # one long table, nine chairs that do not match, a page nailed to the end of it
        g.where(0, 1, 0, X1, 16, X1, inside, 'gallery_panel'); g.where(0, 1, 0, X1, 16, X1, lambda X, Y, Z: inside(X, Y, Z) & (Y < 3), 'dark_oak_planks'); [g.window(x, 6, 0, 3, 5, 'south', 'dusk_pane', 'marble', sill=False) for x in (4, 9, 14)]; g.box(c - 5, 1, c - 1, c + 5, 1, c + 1, 'dark_oak_slab[type=top]')
        for k, m in enumerate(('copper_block', 'spruce_planks', 'white_wool', 'bone_block', 'end_stone', 'blue_ice', 'smooth_quartz', 'marble', 'crafting_table')): x, z = ((c - 5 + (k % 4) * 3 + 1, c + (3 if k < 4 else -3)) if k < 8 else (c + 7, c)); g.set(x, 1, z, m); g.set(x + (k == 8), 2, z + (0 if k == 8 else 1 if k < 4 else -1), m); g.set(x + (k == 8), 1, z + (0 if k == 8 else 1 if k < 4 else -1), m); g.set(min(x, c + 5), 2, c + (0 if k == 8 else 1 if k < 4 else -1), ('lantern', 'candle[lit=true,candles=3]', 'cake')[k % 3])
        g.box(1, 6, c - 2, 1, 11, c + 2, 'blank_paper'); [g.set(2, 7 + k // 3 * 2, c - 2 + k % 3 * 2, 'construction_line') for k in range(9)]; g.hanging_lamp(c, 15, c, 6); g.mark('sign:A little, for ever, starting tomorrow.', c - 6, 2, c + 4)
site('four_boxes', 'Four Boxes', 300, 325, icon='star', hint='Each has a hole to look through. They are shut.', safe=True)
for _e in ENDS:
    @build(f'boxes_{_e}', size=(9, 7, 21), base=(4, 0, 10))
    def draw(g, e=_e):
        for i, n in enumerate(ENDS): q, w = box_spot(i); g.box(4 + 3 * q, 1, 10 + 8 * w - 1, 4 + 3 * q, 4, 10 + 8 * w + 1, 'velvet_drape' if n == e else 'air')
    change({'empty_throne:ending': _e}, [put('four_boxes', f'boxes_{_e}')])

# ======================================================================================================================
# Between the sites
# ======================================================================================================================
@build('other_weather', size=(17, 18, 17), base=(8, 1, 8))
def other_weather(g):
    """A brass frame round a season that is not on yet."""
    c = 8; g.box(1, 1, 1, 15, 1, 15, 'snow_block'); g.box(1, 0, 1, 15, 0, 15, 'dirt')
    for x in (1, 15):
        for z in (1, 15): g.box(x, 1, z, x, 15, z, 'brass')
    for y in (1, 15): g.walls(1, y, 1, 15, y, 15, 'brass')
    g.tree(c, 2, c, 'spruce', 10); g.where(2, 2, 2, 14, 13, 14, lambda X, Y, Z: rnd(X, Y, Z) > .985, 'white_wool'); g.where(3, 14, 3, 13, 15, 13, lambda X, Y, Z: rnd(X // 2, Z // 2, 3) > .35, 'white_stained_glass'); g.set(3, 2, 12, 'exhibit_label'); g.box(6, 2, 13, 7, 2, 13, 'spruce_stairs[facing=north]'); g.set(12, 2, 4, 'lantern'); g.sphere(12, 2, 11, 1.2, 'snow_block'); g.set(12, 4, 11, 'carved_pumpkin[facing=south]')

@build('clock_tree', size=(27, 34, 27), base=(13, 0, 13))
def clock_tree(g):
    """It bears once a year, at ten past two."""
    c = 13; g.line((c, 0, c), (c + 1, 12, c - 1), 'dark_oak_wood', 1.8); [g.line((c, 1, c), (c + 6 * math.cos(a), -0 + 0, c + 6 * math.sin(a)), 'dark_oak_wood', .9) for a in np.linspace(0, 6.28, 7)[:-1]]
    ends = [(c + 1 + 8 * math.cos(a), 17 + (i % 3) * 3, c - 1 + 8 * math.sin(a)) for i, a in enumerate(np.linspace(0, 6.28, 7)[:-1])] + [(c + 1, 26, c - 1)]
    for e in ends: g.line((c + 1, 11, c - 1), e, 'dark_oak_wood', .7); g.blob(*e, 4.4, mix(('brass', 1), ('azalea_leaves[persistent=true]', 6), ('flowering_azalea_leaves[persistent=true]', 2))) if hasattr(g, 'blob') else g.sphere(*e, 4.2, mix(('brass', 1), ('azalea_leaves[persistent=true]', 6), ('flowering_azalea_leaves[persistent=true]', 2)), squash=.7)
    for i, e in enumerate(ends[:-1]): x, y, z = map(round, e); g.box(x, y - 8 + i % 3, z, x, y - 3, z, 'chain'); g.sphere(x, y - 9 + i % 3, z, 1.1, 'gallery_lamp'); g.ring(x, y - 9 + i % 3, z, 2, 'brass', axis='xz'[i % 2])
    g.where(c - 4, 13, c - 6, c + 6, 13, c + 4, lambda X, Y, Z: (np.hypot(X - c - 1, Z - c + 1) < 5) & (np.hypot(X - c - 1, Z - c + 1) > 1.9), 'spruce_planks'); g.box(c - 3, 0 + 1, c, c - 3, 13, c, 'ladder[facing=west]'); g.box(c - 2, 1, c, c - 2, 13, c, 'dark_oak_wood'); g.set(c + 4, 14, c + 1, 'lantern'); g.mark('chest:crate', c + 4, 14, c - 3)

def stair_down(g, x, z0, y0, depth, m='marble'):
    """A stair going north and down, three wide, from z0 at floor y0."""
    for i in range(depth): g.box(x - 1, y0 - i, z0 - i, x + 1, y0 - i + 3, z0 - i, 'air'); g.box(x - 1, y0 - i - 1, z0 - i, x + 1, y0 - i - 1, z0 - i, f'{m}_stairs[facing=south]'); g.box(x - 2, y0 - i - 1, z0 - i, x - 2, y0 - i + 3, z0 - i, m); g.box(x + 2, y0 - i - 1, z0 - i, x + 2, y0 - i + 3, z0 - i, m); g.box(x - 2, y0 - i + 4, z0 - i, x + 2, y0 - i + 4, z0 - i, m) if i > 2 else None
def room(g, x0, y0, z0, x1, y1, z1, wall, floor, lamp='gallery_lamp'): g.hollow(x0, y0, z0, x1, y1, z1, wall, floor=floor, roof=wall); g.set((x0 + x1) // 2, y1, (z0 + z1) // 2, lamp)

@build('great_picture', size=(33, 32, 41), base=(16, 12, 28))
def great_picture(g):
    """A frame as high as a house. The picture is of this place, later. One can go in."""
    c, y, z = 16, 13, 28; g.box(c - 13, y, z - 1, c + 13, y + 17, z, 'gilded_panel'); g.box(c - 11, y + 2, z, c + 11, y + 15, z, 'midnight_pane'); g.where(c - 11, y + 2, z, c + 11, y + 15, z, lambda X, Y, Z: Y < y + 5 + np.sin(X * .5) * 1.5, 'verde'); g.where(c - 11, y + 2, z, c + 11, y + 15, z, lambda X, Y, Z: (Y >= y + 5 + np.sin(X * .5) * 1.5) & (Y < y + 8 + np.sin(X * .3)), 'dusk_pane'); g.where(c - 11, y + 2, z, c + 11, y + 15, z, lambda X, Y, Z: np.hypot(X - c - 5, Y - y - 12) < 1.8, 'star_pane'); g.where(c - 11, y + 2, z, c + 11, y + 15, z, lambda X, Y, Z: (Y > y + 9) & (rnd(X, Y, Z) > .95), 'star_pane')
    for x in (c - 13, c + 13): [g.sphere(x, yy, z, 1.4, 'gilded_panel') for yy in (y, y + 17)]
    g.box(c - 1, y, z - 1, c + 1, y + 3, z, 'air'); g.box(c - 2, y - 1, z, c + 2, y - 1, z + 3, 'marble_floor'); g.box(c - 13, y - 1, z - 2, c + 13, y - 1, z + 1, 'plinth_stone'); g.line((c - 10, y, z - 6), (c - 10, y + 12, z - 1), 'dark_oak_wood'); g.line((c + 10, y, z - 6), (c + 10, y + 12, z - 1), 'dark_oak_wood'); g.set(c + 3, y, z + 1, 'exhibit_label')
    stair_down(g, c, z - 1, y, 9); fl = 3
    # a room painted red, a room without paint, a room that is all sky
    room(g, c - 6, fl, z - 20, c + 6, fl + 7, z - 9, 'velvet_drape', 'parquet'); g.box(c - 1, fl + 1, z - 9, c + 1, fl + 4, z - 9, 'air'); [g.box(c + a, fl + 2, z - 19, c + a + 2, fl + 5, z - 19, 'gilded_panel') for a in (-4, 2)]; g.mark('mob:second_hand:1', c, fl + 1, z - 15)
    room(g, c - 16, fl, z - 20, c - 7, fl + 6, z - 10, 'blank_paper', 'blank_paper'); g.box(c - 7, fl + 1, z - 16, c - 6, fl + 3, z - 14, 'air'); g.mark('mob:label_moth:1', c - 11, fl + 1, z - 15); g.box(c - 14, fl + 1, z - 12, c - 12, fl + 1, z - 12, 'construction_line'); g.mark('chest:crate', c - 14, fl + 1, z - 18)
    room(g, c + 7, fl, z - 28, c + 16, fl + 9, z - 10, 'midnight_pane', 'night_marble', 'star_pane'); g.box(c + 6, fl + 1, z - 16, c + 7, fl + 3, z - 14, 'air'); g.where(c + 7, fl + 1, z - 28, c + 16, fl + 9, z - 10, lambda X, Y, Z: ((X < c + 8) | (X > c + 15) | (Z < z - 27) | (Y > fl + 8)) & (rnd(X, Y, Z) > .93), 'star_pane'); g.mark('mob:yourself', c + 11, fl + 1, z - 22); g.mark('chest:exhibit', c + 11, fl + 1, z - 26); g.mark('sign:Painted tomorrow. Mind the varnish.', c + 9, fl + 2, z - 11)

@build('cold_store', size=(35, 28, 39), base=(17, 13, 30))
def cold_store(g):
    """Minutes keep better in the cold."""
    c, y, z = 17, 14, 30; g.house(c - 6, y - 1, z - 8, c + 6, z + 2, 6, wall='bricks', roof='dark_oak_planks', smoke=False) if False else (g.hollow(c - 6, y - 1, z - 9, c + 6, y + 6, z + 2, 'bricks', floor='packed_ice', roof='dark_oak_planks'), g.gable(c - 7, y + 6, z - 10, c + 7, z + 3, COP, 'z', .8, wall='bricks'))
    g.box(c - 1, y, z + 2, c + 1, y + 3, z + 2, 'air'); g.arch(c, y, z + 2, 3, 3, 'brass'); g.box(c + 4, y + 7, z - 6, c + 5, y + 13, z - 5, 'bricks'); [g.box(c + a, y, z - 3, c + a, y + 2, z, 'packed_ice') for a in (-4, 4)]; g.set(c, y + 5, z - 1, 'gallery_lamp'); g.mark('sign:Keep shut. It gets out.', c + 2, y + 1, z + 3)
    stair_down(g, c, z - 2, y, 10, 'plinth_stone'); fl = 3
    room(g, c - 7, fl, z - 24, c + 7, fl + 7, z - 11, 'packed_ice', 'snow_block', 'sea_lantern'); g.box(c - 1, fl + 1, z - 11, c + 1, fl + 4, z - 11, 'air')
    for x in (c - 5, c + 5):
        for q in (z - 21, z - 17, z - 14): g.box(x - 1, fl + 1, q - 1, x + 1, fl + 1, q, 'spruce_planks'); g.box(x - 1, fl + 2, q - 1, x + 1, fl + 3 + (q % 2), q, 'light_blue_stained_glass'); g.set(x, fl + 2, q, 'sea_lantern')
    g.mark('mob:latecomer:1', c, fl + 1, z - 17)
    room(g, c - 17, fl, z - 26, c - 8, fl + 6, z - 14, 'blue_ice', 'snow_block', 'sea_lantern'); g.box(c - 8, fl + 1, z - 19, c - 7, fl + 3, z - 17, 'air'); g.sphere(c - 13, fl + 3, z - 23, 2.4, 'ice'); g.set(c - 13, fl + 3, z - 23, 'stopped_clock'); g.mark('mob:tick:4', c - 12, fl + 1, z - 18); g.mark('chest:crate', c - 15, fl + 1, z - 16)
    room(g, c + 8, fl, z - 28, c + 17, fl + 8, z - 14, 'plinth_stone', 'packed_ice', 'sea_lantern'); g.box(c + 7, fl + 1, z - 19, c + 8, fl + 3, z - 17, 'air'); g.box(c + 10, fl + 1, z - 27, c + 15, fl + 5, z - 26, 'ice'); g.box(c + 12, fl + 2, z - 26, c + 13, fl + 4, z - 26, 'brown_wool'); g.mark('mob:fire_drill', c + 12, fl + 1, z - 21); g.mark('chest:exhibit', c + 15, fl + 1, z - 24); g.mark('sign:Tuesday, 14:10. Best before Tuesday, 14:11.', c + 9, fl + 2, z - 24)

@build('the_queue', size=(31, 22, 45), base=(15, 12, 30))
def the_queue(g):
    """It goes round eleven times and ends at a hatch."""
    c, y, z = 15, 13, 30; g.box(1, y - 1, z - 14, 29, y - 1, z + 13, 'marble_floor')
    for i, q in enumerate(range(z - 10, z + 13, 4)):
        for x in range(3, 28): g.set(x, y, q, 'brass_post' if x % 4 == 3 else 'rope_barrier')
        g.box(*((24, y, q, 27, y, q) if i % 2 else (3, y, q, 6, y, q)), 'air')
    for x in (2, 28): [g.set(x, y, q, 'brass_post' if q % 4 == 2 else 'rope_barrier') for q in range(z - 13, z + 12)]
    g.box(c - 4, y, z - 14, c + 4, y + 4, z - 12, 'gallery_panel'); g.box(c - 1, y, z - 13, c + 1, y + 2, z - 12, 'air'); g.box(c - 1, y, z - 14, c + 1, y + 2, z - 14, 'air'); g.hip(c - 5, y + 5, z - 15, c + 5, z - 11, COP, top=3); g.mark('sign:Position closed. Next window, please.', c + 3, y + 2, z - 11); [g.lamp_post(x, y, q) for x in (1, 29) for q in (z - 14, z, z + 13)]
    stair_down(g, c, z - 14, y, 10); fl = 2
    room(g, c - 6, fl, z - 30, c + 6, fl + 7, z - 24, 'verde', 'marble_floor') if False else None
    room(g, c - 13, fl, z - 30, c + 13, fl + 7, z - 23, 'verde', 'marble_floor'); g.box(c - 1, fl + 1, z - 23, c + 1, fl + 4, z - 23, 'air')
    for x in (c - 9, c + 9): g.set(x, fl + 7, z - 27, 'gallery_lamp'); [g.set(x + a, fl + 1, z - 27, 'brass_post') for a in (-2, 2)]
    g.mark('mob:rope_adder:1', c - 6, fl + 1, z - 27); g.mark('mob:rope_adder:1', c + 6, fl + 1, z - 27); g.box(c - 12, fl + 1, z - 29, c - 10, fl + 1, z - 29, 'dark_oak_stairs[facing=north]')
    for q, m in ((-1, 'chest:exhibit'), (1, 'chest:crate')): x = c + q * 9; g.box(x - 1, fl, z - 30, x + 1, fl, z - 30, 'marble_floor')
    g.mark('chest:exhibit', c + 11, fl + 1, z - 29); g.mark('chest:crate', c - 12, fl + 1, z - 25); g.mark('sign:Thank you for waiting. You are now at the front.', c, fl + 2, z - 29)

@build('fallen_planet', size=(27, 24, 27), base=(13, 5, 13))
def fallen_planet(g):
    """One of the ten, taken down for cleaning. It is hollow, and somebody has been living in it."""
    c = 13; g.sphere(c, 12, c, 10.5, mix(('dusk_pane', 1), ('orange_terracotta', 5), ('yellow_terracotta', 3))); g.where(1, 2, 1, 25, 23, 25, lambda X, Y, Z: (np.abs(np.hypot(X - c, np.hypot(Y - 12, Z - c)) - 10) < 1) & (np.abs(Y - 12 + (X - c) * .3) < 1.2), 'brown_terracotta'); g.sphere(c, 12, c, 8.6, 'air'); g.cyl(c, 3, c, 8, 3, 'brown_terracotta'); g.where(2, 5, 2, 24, 5, 24, lambda X, Y, Z: np.hypot(X - c, np.hypot(Y - 12, Z - c)) < 9, 'parquet')
    g.where(c - 4, 6, c + 5, c + 3, 14, 26, lambda X, Y, Z: np.abs(X - c + .5) < 3.2 - np.abs(Y - 9) * .5 + np.sin(Y * 2) * .5, 'air'); g.fill([(c + 12 * math.cos(t), 12 + 3 * math.sin(t + .6), c + 12 * math.sin(t)) for t in np.linspace(0, 6.28, 300)], 'gilded_panel')
    g.table(c - 4, 6, c - 3, 1, 1, 'spruce'); g.bed(c + 3, 6, c - 4, 'south', 'orange') if hasattr(g, 'bed') else None; g.hanging_lamp(c, 19, c, 5); g.shelf(c - 1, 6, c - 7, 3, 3, 'south'); g.set(c + 5, 6, c + 1, 'flower_pot'); g.mark('chest:exhibit', c - 5, 6, c + 2); g.mark('mob:house_cat', c + 1, 6, c); g.light(c, 9, c, 13)

# ======================================================================================================================
# Repeated and small things
# ======================================================================================================================
@build('glasshouse', size=(33, 30, 41))
def glasshouse(g):
    """Everything in here flowers next week."""
    c, d = 16, 20; g.box(3, 0, 7, 29, 0, 33, 'gravel'); g.disc(c, 0, d, 13, 'gravel')
    dome = lambda X, Y, Z, k: ((X - c) / (12.5 + k)) ** 2 + ((Y - 6) / (15. + k)) ** 2 + ((Z - d) / (12.5 + k)) ** 2 < 1; hull = lambda X, Y, Z: ((Y <= 6) & (np.hypot(X - c, Z - d) < 13) & (np.hypot(X - c, Z - d) > 11.6)) | ((Y > 6) & dome(X, Y, Z, .5) & ~dome(X, Y, Z, -.8))
    g.where(2, 1, 6, 30, 22, 34, hull, 'skylight'); g.where(2, 1, 6, 30, 22, 34, lambda X, Y, Z: hull(X, Y, Z) & (((np.degrees(np.arctan2(X - c, Z - d)) + 360) % 30 < 5) | (Y == 6) | (Y == 14)), 'verde'); g.cyl(c, 21, d, 3, 4, 'skylight', t=1); g.cone(c, 25, d, 4, 3, COP, r2=0); g.set(c, 28, d, 'gilded_panel')
    for q in (-1, 1): z = d + q * 13; g.box(c - 3, 1, z - 2, c + 3, 7, z + 2, 'skylight'); g.box(c - 2, 1, z - 2, c + 2, 6, z + 2, 'air'); g.gable(c - 3, 7, z - 2, c + 3, z + 2, 'verde', 'z', 1, 0); [g.box(c + a, 1, z + b, c + a, 7, z + b, 'verde') for a in (-3, 3) for b in (-2, 2)]; g.box(c - 2, 0, z - 2, c + 2, 0, z + 2, 'gravel')
    g.box(c - 3, 1, d - 15, c + 3, 6, d - 15, 'skylight')
    for a in range(20, 360, 40): x, z = c + 9 * math.sin(math.radians(a)), d + 9 * math.cos(math.radians(a)); abs(x - c) > 3 and (g.disc(x, 0, z, 2, 'flowerbed_soil'), [g.set(round(x + i), 1, round(z + j), ('late_thyme_plant', 'fern', 'allium', 'pink_tulip')[(i + j + a) % 4]) for i in (-1, 0, 1) for j in (-1, 0, 1)])
    # one palm that has read the calendar wrong
    g.disc(c, 0, d, 3, 'flowerbed_soil'); g.line((c, 1, d), (c + 2, 15, d + 1), 'jungle_wood', .8)
    for a in np.linspace(0, 6.28, 10)[:-1]: g.fill([(c + 2 + r * math.cos(a), 16 + 2.4 * math.sin(r * .5) - r * r * .05, d + 1 + r * math.sin(a)) for r in np.linspace(0, 8, 26)], 'jungle_leaves[persistent=true]')
    g.sphere(c + 2, 14, d + 1, 1.2, 'ochre_froglight'); [g.line((c + 7 * math.cos(a), 1, d + 7 * math.sin(a)), (c + 6 * math.cos(a), 6, d + 6 * math.sin(a)), 'moss_block') for a in (.8, 2.4, 4)]; [g.sphere(c + 6 * math.cos(a), 8, d + 6 * math.sin(a), 1.7, m) for a, m in ((.8, 'pink_wool'), (2.4, 'yellow_wool'), (4, 'light_blue_wool'))]
    g.bench(c - 4, 1, d + 8, 2, 'north') if hasattr(g, 'bench') else None; g.lamp_post(c + 4, 1, d + 8, 3); g.mark('chest:picnic', c, 1, d - 12); g.mark('mob:tick:2', c + 4, 1, d + 4); g.light(c, 5, d + 6, 12)
@build('kiosk', size=(23, 24, 23))
def kiosk(g):
    """Ices. The flavours have not been invented."""
    c = 11; g.disc(c, 0, c, 9, mix(('parquet', 4), ('marble_floor', 1))); g.cone(c, 6, c, 7, 4, 'pink_concrete', r2=2); g.where(c - 8, 6, c - 8, c + 8, 7, c + 8, lambda X, Y, Z: (np.hypot(X - c, Z - c) < 7.4) & (np.floor(np.degrees(np.arctan2(X - c, Z - c)) / 30) % 2 == 0), 'white_concrete')
    for a in range(0, 360, 60): x, z = c + 5 * math.cos(math.radians(a)), c + 5 * math.sin(math.radians(a)); g.box(x, 1, z, x, 5, z, 'marble_wall'); g.set(x, 1, z, 'plinth_stone')
    g.where(c - 4, 9, c - 4, c + 4, 16, c + 4, lambda X, Y, Z: np.hypot(X - c, Z - c) < (Y - 8) * .48 + .3, mix(('honeycomb_block', 3), ('brass', 1))); g.sphere(c, 18, c, 3.6, 'pink_wool'); g.sphere(c + 1.5, 21, c, 2.2, 'lime_wool'); g.sphere(c + 1, 23, c, .8, 'red_concrete')
    g.box(c - 3, 1, c - 2, c + 3, 1, c - 2, 'gallery_panel'); g.box(c - 3, 1, c - 5, c + 3, 3, c - 5, 'gallery_panel'); g.set(c - 2, 2, c - 2, 'cake'); g.set(c + 2, 2, c - 2, 'flower_pot'); g.set(c, 2, c - 2, 'bell[attachment=floor]'); g.hanging_lamp(c, 6, c, 1); [g.set(c + a, 2, c - 4, 'potted_' + f) for a, f in ((-2, 'allium'), (2, 'pink_tulip'))]
    for x, z in ((4, 18), (18, 18), (3, 8), (19, 8)): g.table(x, 1, z, 1, 1, 'birch'); g.box(x, 2, z, x, 5, z, 'birch_fence'); g.disc(x, 6, z, 2, 'pink_wool' if x < c else 'white_wool'); g.set(x, 7, z, 'red_concrete')
    g.mark('chest:picnic', c, 1, c - 4); g.mark('sign:Ring for service. Service rings back.', c + 3, 2, c + 1)
@build('crate_stack', size=(27, 34, 27))
def crate_stack(g):
    """One thing on top of another until the paperwork arrives. You can climb it. You should not."""
    c = 13; g.disc(c, 0, c, 12, mix(('packing_straw', 4), ('gravel', 1)))
    def crate(x, y, z, s, m='packing_crate'): g.box(x, y, z, x + s, y + s, z + s, m); [g.box(x + a, y + b, z, x + a, y + b, z + s, 'spruce_planks') for a in (0, s) for b in (0, s)]; [g.box(x, y + b, z + a, x + s, y + b, z + a, 'spruce_planks') for a in (0, s) for b in (0, s)]; [g.box(x + a, y, z + b, x + a, y + s, z + b, 'spruce_planks') for a in (0, s) for b in (0, s)]
    crate(8, 1, 7, 8); crate(3, 1, 13, 5); crate(16, 1, 16, 4); crate(17, 1, 4, 3); crate(9, 10, 9, 6); crate(4, 7, 14, 3); crate(12, 17, 8, 5); crate(9, 23, 9, 4); crate(18, 1, 11, 2)
    # what is inside has got a hand out, an eye, and part of a sail
    g.box(10, 3, 15, 14, 7, 15, 'black_concrete'); g.sphere(12, 5, 14.6, 1.6, 'ochre_froglight'); g.set(12, 5, 16, 'black_concrete'); g.line((18, 20, 11), (21, 21, 12), 'oxidized_copper', 1); [g.line((21, 21, 12), (25, 20 + i, 11 + i), 'oxidized_copper') for i in range(3)]; g.box(8, 10, 14, 8, 24, 14, 'spruce_log'); [g.box(8, 16 + i, 15, 8, 16 + i, 15 + max(0, 5 - i), 'white_wool') for i in range(7)]
    # rope ladder on the west and north
    for x, y0, y1, z, f in ((7, 1, 9, 9, 'west'), (8, 10, 16, 11, 'west'), (15, 17, 22, 14, 'south'), (14, 23, 27, 11, 'east')): g.box(x, y0, z, x, y1, z, f'ladder[facing={f}]')
    g.set(10, 28, 12, 'lantern'); g.line((9, 28, 9), (2, 1, 3), 'chain'); g.set(15, 1, 22, 'lantern'); g.set(16, 7, 8, 'lantern')
    g.mark('chest:crate', 11, 28, 11); g.mark('mob:not_yet:1', c, 1, 22); g.mark('sign:Stack no higher than one.', 13, 2, 17)
@build('picnic', size=(27, 24, 27))
def picnic(g):
    """Booked for a day that keeps being next week."""
    c = 13; g.line((8, 0, 8), (9, 13, 9), 'cherry_wood', 1.4); [g.line((9, 10, 9), (9 + 8 * math.cos(a), 15, 9 + 8 * math.sin(a)), 'cherry_wood', .6) for a in (.3, 1.4, 2.8, 4.2, 5.4)]; [g.sphere(9 + 8 * math.cos(a), 17, 9 + 8 * math.sin(a), 4, 'cherry_leaves[persistent=true]', squash=.6) for a in (.3, 1.4, 2.8, 4.2, 5.4)]; g.sphere(9, 19, 9, 5, 'cherry_leaves[persistent=true]', squash=.6)
    for x in range(11, 20):
        for z in range(13, 20): g.set(x, 1, z, 'red_carpet' if (x + z) % 2 else 'white_carpet')
    g.set(14, 1, 15, 'cake'); g.set(16, 1, 16, 'barrel[facing=up]'); g.set(12, 1, 18, 'lantern'); g.set(18, 1, 14, 'potted_oxeye_daisy'); g.set(16, 1, 18, 'cake'); [g.set(x, 1, z, 'white_wool') for x, z in ((10, 15), (20, 17), (15, 21))]
    for x, z, h in ((13, 10, 3), (16, 9, 2), (4, 6, 5)): g.box(x, 15 - h, z, x, 16 if g.free(x, 16, z) else 15, z, 'chain'); g.set(x, 14 - h, z, 'lantern[hanging=true]')
    g.box(14, 3, 11, 14, 14, 11, 'chain'); g.box(16, 3, 11, 16, 14, 11, 'chain'); g.box(14, 2, 11, 16, 2, 11, 'cherry_slab[type=bottom]'); g.box(20, 14, 6, 21, 18, 6, 'orange_wool'); g.box(19, 16, 6, 22, 16, 6, 'yellow_wool'); g.line((20, 13, 6), (19, 6, 9), 'white_wool', .2)
    for i in range(22): a = i * 2.4; x, z = c + (6 + i % 7) * math.cos(a), c + (6 + i % 7) * math.sin(a); (11 <= x < 20 and 13 <= z < 20) or g.set(round(x), 1, round(z), 'pink_petals[flower_amount=4]')
    g.mark('chest:picnic', 21, 1, 14); g.mark('sign:Booked. Four people, next June.', 15, 2, 21)
@build('bandstand', size=(31, 32, 31))
def bandstand(g):
    """The band has not been formed. The horn is ready."""
    c = 15; g.cyl(c, 0, c, 11, 1, 'marble_floor'); g.cyl(c, 0, c, 9, 2, 'plinth_stone'); g.disc(c, 1, c, 8, 'parquet'); g.cone(c, 9, c, 10, 5, COP, r2=2); g.ring(c, 9, c, 10, 'brass')
    for a in range(0, 360, 45): x, z = c + 8 * math.cos(math.radians(a + 22)), c + 8 * math.sin(math.radians(a + 22)); g.box(x, 2, z, x, 8, z, 'marble_wall'); g.set(x, 8, z, 'gallery_lamp'); a not in (45, 90) and g.fill([(x + t * (c + 8 * math.cos(math.radians(a + 67)) - x), 2, z + t * (c + 8 * math.sin(math.radians(a + 67)) - z)) for t in np.linspace(.12, .88, 12)], 'brass_rail')
    # a gramophone horn as big as the roof
    for t in np.linspace(0, 1, 60): a = t * 1.9; x, y = c + 9 * (1 - math.cos(a)) * .55, 13 + 11 * math.sin(min(a, 1.6)); r = .8 + 6.2 * t ** 2.6; d_ = np.array([math.sin(a) * .5 + .25, math.cos(a) * .8 + .5]); g.fill([(x - r * math.sin(b) * d_[1] * .75, y + r * math.sin(b) * d_[0] * 1.2, c + r * math.cos(b)) for b in np.linspace(0, 6.28, int(12 + r * 9))], 'brass' if int(t * 60) % 9 else 'gilded_panel')
    for x, z in ((10, 13), (13, 11), (17, 11), (20, 13)): g.chair(x, 2, z, 'south', 'dark_oak'); g.set(x, 2, z + 2, 'lectern[facing=north]')
    g.box(14, 2, 8, 16, 3, 9, 'dark_oak_planks'); g.box(14, 3, 10, 16, 3, 10, 'smooth_quartz'); g.sphere(21, 3, 17, 1.6, 'red_terracotta'); g.set(9, 2, 17, 'jukebox'); g.hanging_lamp(c, 9, c, 2); g.stairs(c, 1, c + 10, 1, 'plinth_stone', 'north', 5)
    for x, z in ((8, 27), (12, 28), (18, 28), (22, 27)): g.box(x - 1, 1, z, x + 1, 1, z, 'dark_oak_stairs[facing=south]')
    g.mark('mob:latecomer', c, 2, c + 2); g.mark('chest:picnic', c - 5, 2, c - 4); g.mark('sign:Tonight. Bring your own tonight.', c + 4, 2, c + 11)

def small(id, size):
    def deco(f): prefab(id, size)(f); return f
    return deco
@small('topiary_ball', (5, 7, 5))
def f(g): g.box(2, 1, 2, 2, 2, 2, 'oak_log'); g.sphere(2, 4, 2, 2, 'azalea_leaves[persistent=true]')
@small('topiary_peacock', (11, 9, 5))
def f(g): g.box(3, 1, 2, 3, 2, 2, 'oak_log'); g.sphere(4, 3, 2, 1.7, 'azalea_leaves[persistent=true]'); g.box(2, 4, 2, 2, 6, 2, 'azalea_leaves[persistent=true]'); g.set(1, 6, 2, 'azalea_leaves[persistent=true]'); g.where(5, 3, 2, 10, 8, 2, lambda X, Y, Z: np.hypot(X - 5, Y - 3) < 5.2, 'flowering_azalea_leaves[persistent=true]')
def figure(g, m, foot='plinth_stone'): g.box(0, 1, 0, 2, 2, 2, foot); g.box(1, 3, 1, 1, 5, 1, m); g.box(0, 5, 1, 2, 5, 1, m + '_slab[type=top]' if m == 'marble' else m); g.set(1, 6, 1, 'empty_plinth')
@small('statue', (3, 8, 3))
def f(g): figure(g, 'marble')
@small('frozen_statue', (3, 8, 3))
def f(g): figure(g, 'packed_ice', 'snow_block')
@small('bench', (5, 3, 3))
def f(g): g.box(1, 1, 1, 3, 1, 1, 'dark_oak_stairs[facing=north]'); g.set(0, 1, 1, 'brass_post'); g.set(4, 1, 1, 'brass_post')
@small('tulips', (7, 3, 5))
def f(g): g.garden(0, 0, 0, 6, 4, ('red_tulip', 'white_tulip', 'pink_tulip', 'red_tulip'), 'flowerbed_soil', density=.8)
@small('clock_post', (3, 7, 3))
def f(g): g.box(1, 1, 1, 1, 4, 1, 'brass_rail'); g.set(1, 5, 1, 'stopped_clock'); g.set(1, 6, 1, 'gallery_lamp')
@small('rowing_boat', (9, 4, 5))
def f(g): g.box(1, 1, 1, 7, 1, 3, 'spruce_planks'); g.box(2, 1, 2, 6, 1, 2, 'spruce_slab[type=bottom]'); g.set(0, 1, 2, 'spruce_stairs[facing=east]'); g.set(8, 1, 2, 'spruce_stairs[facing=west]'); g.box(1, 2, 1, 7, 2, 1, 'spruce_trapdoor[facing=north,half=bottom,open=true]')
@small('coral_stand', (5, 6, 5))
def f(g): g.line((2, 0, 2), (1, 4, 1), 'dead_tube_coral_block'); g.line((2, 1, 2), (4, 5, 3), 'dead_horn_coral_block'); g.line((2, 1, 2), (1, 3, 4), 'dead_bubble_coral_block')
@small('anchor', (7, 9, 3))
def f(g): g.box(3, 0, 1, 3, 7, 1, 'iron_block'); g.box(1, 6, 1, 5, 6, 1, 'iron_block'); g.box(0, 1, 1, 6, 1, 1, 'iron_block'); g.set(0, 2, 1, 'iron_block'); g.set(6, 2, 1, 'iron_block'); g.set(3, 8, 1, 'chain')
@small('shell_rock', (7, 5, 7))
def f(g): g.rocks(3, 1, 3, 2, mix(('calcite', 3), ('andesite', 2), ('stone', 1)))
@small('ice_block', (4, 5, 4))
def f(g): g.box(0, 1, 0, 3, 4, 3, 'ice'); g.box(1, 1, 1, 2, 2, 2, 'spruce_planks')
@small('crates_small', (4, 4, 4))
def f(g): g.box(0, 1, 0, 1, 2, 1, 'packing_crate'); g.set(3, 1, 1, 'packing_crate'); g.set(2, 1, 3, 'barrel[facing=up]')
@small('crates_tall', (5, 9, 5))
def f(g): g.box(0, 1, 0, 3, 4, 3, 'packing_crate'); g.box(1, 5, 1, 3, 7, 3, 'packing_crate'); g.set(1, 8, 1, 'lantern')
@small('winter_pear_tree', (9, 10, 9))
def f(g): g.tree(4, 1, 4, 'oak', 7, log='spruce_log', leaves='azalea_leaves')
@small('snow_pear', (9, 10, 9))
def f(g): g.tree(4, 1, 4, 'cherry', 7, log='spruce_log', leaves='cherry_leaves')
@small('paper_tree', (9, 13, 9))
def f(g): g.box(4, 1, 4, 4, 7, 4, 'construction_line'); g.sphere(4, 8, 4, 3.4, 'chalk_leaves', t=1.2)
@small('chalk_house', (13, 13, 11))
def f(g): sketch(g, 1, 1, 11, 9, 5)
@small('paper_arch', (9, 9, 3))
def f(g): g.ring(4, 3, 1, 4, 'construction_line', axis='z'); g.box(0, 1, 1, 0, 3, 1, 'construction_line'); g.box(8, 1, 1, 8, 3, 1, 'construction_line'); g.box(1, 0, 1, 7, 1, 1, 'air'); g.where(1, 1, 1, 7, 2, 1, lambda X, Y, Z: True, 'air')

# --- where it all stands ----------------------------------------------------------------------------------------------
site('rotunda', 'The Rotunda', 0, 0, icon='dome', pad=14, safe=True, known=True)
site('ferry', 'The Ferry on the Grass', 165, 180, icon='boat', hint='A boat on its side, and no water anywhere.', safe=True, known=True)
site('tea_garden', "Winnie's Tea Garden", 150, 262, icon='cup', hint='Tea. You had one tomorrow.', safe=True)
site('stores', 'The Stores', 400, 92, icon='crate', hint='Knock. Wait. Always wait.')
site('gallery_88', 'The Shuttered Gallery', 390, 10, icon='shield', hint='One suit of armour, empty.')
site('lighthouse', 'The Drowned Lighthouse', 450, 270, icon='tower', hint='Its lamp still turns. There is no water.')
site('avenue', 'The Avenue of Plinths', 500, 135, icon='column', hint='Forty stands for things that did not happen.')
site('closed_wing', 'The Closed Wing', 640, 42, icon='skull', hint='The copy that visitors are not shown.')
site('unfinished_door', 'The Unfinished Door', 780, 315, icon='door', hint='It lacks one panel.')
site('ninety', 'Delivery Ninety', 800, 200, icon='crate', hint='It followed the cart.')
site('sc_school', 'Inside: the schoolroom', 230, 100, y=12, pad=0, icon='none', safe=True, id='inside_school')
for id, name, deg in (('fut_sun', 'A future: the Devoured Sun', 0), ('fut_tea', 'A future: the Long Afternoon', 120), ('fut_moon', 'A future: the Full Moon', 240)): site(id, name, 330, deg, y=-40, pad=0, icon='none', id=f'inside_{id}')
repeat('other_weather', 17, ['lawns', 'borders', 'dry_sea', 'yards'], .5); repeat('clock_tree', 17, ['lawns', 'borders', 'winter'], .5); repeat('great_picture', 21, ['lawns', 'borders', 'dry_sea'], .45); repeat('cold_store', 19, ['winter', 'yards'], .55); repeat('the_queue', 21, ['yards', 'fog', 'borders'], .5); repeat('fallen_planet', 19, ['fog', 'dry_sea', 'lawns'], .45)
repeat('glasshouse', 20, ['lawns', 'borders'], .5); repeat('kiosk', 17, ['lawns', 'borders', 'dry_sea'], .45); repeat('crate_stack', 17, ['yards', 'fog', 'borders'], .55); repeat('gallery', 21, ['winter', 'borders', 'yards'], .5); repeat('picnic', 15, ['lawns', 'borders', 'dry_sea', 'winter'], .5); repeat('bandstand', 20, ['borders', 'winter', 'fog'], .5)


# Where it was too dark by tools/light.py: the cell of the feet from the base cell, and what holds the lamp. h2: a lantern on two chains from the ceiling, n e s w: on an arm of brass from that wall, p: a lamp post.
LIGHTS = {
    'small_share': ('-56,13,6,h1/4 -72,13,3,ww -72,13,-9,h1/4'),
    'small_keep': ('-56,13,-4,ww -56,13,4,h1/4'),
    'mood_share': ('-18,1,-49,ws 7,1,-49,ws 19,1,-49,ws -8,1,-49,ws -22,1,-55,ww'),
    'mood_keep': ('2,1,-48,h4/4'),
    'mood_free': ('16,1,-49,ws 6,1,-49,ws -17,1,-49,ws 22,1,-55,we -12,1,-49,ws'),
    'last_5': ('-3,1,-84,p 7,1,-79,p 2,1,-61,p -8,1,-68,p 8,1,-68,p -9,1,-77,p -5,1,-59,p 16,1,-74,p -17,1,-72,p -17,1,-87,p 17,1,-87,p 11,1,-59,p 4,1,-86,p 18,1,-69,p -18,1,-79,p '
        '18,1,-79,p -16,1,-59,p -18,1,-66,p -2,1,-70,p -11,1,-85,p 18,1,-61,p -11,1,-61,p 12,1,-85,p 2,1,-76,p 15,1,-65,p 4,1,-71,p'),
    'last_4': ('20,1,-70,ww -22,1,-61,ww 20,1,-86,ww -9,1,-88,ws 6,1,-57,p 22,1,-59,we 9,1,-90,wn -22,1,-71,ww -14,1,-57,p -7,1,-70,p 4,1,-74,p -19,1,-90,wn 20,1,-80,ww -4,1,-58,p '
        '12,1,-57,p 2,1,-90,ws -22,1,-81,ww -17,1,-66,we'),
    'last_3': ('-2,1,-69,p 3,1,-60,p -7,1,-59,p 20,1,-70,ww -22,1,-59,ww 5,1,-75,p -9,1,-88,ws 20,1,-86,ww -7,1,-77,wn -22,1,-71,ww 22,1,-59,we 9,1,-90,wn 12,1,-56,p -17,1,-88,ws '
        '-12,1,-67,ws 18,1,-79,we -17,1,-56,p -22,1,-82,ww 0,1,-88,wn -17,1,-66,we'),
    'last_2': ('-2,1,-69,p 3,1,-60,p -7,1,-59,p 20,1,-70,ww -22,1,-59,ww 5,1,-75,p -9,1,-88,ws 20,1,-86,ww -7,1,-77,wn -22,1,-71,ww 22,1,-59,we 9,1,-90,wn 12,1,-56,p -17,1,-88,ws '
        '-12,1,-67,ws 18,1,-79,we -17,1,-56,p -22,1,-82,ww 0,1,-88,wn -17,1,-66,we'),
    'bay9_share': ('-39,1,6,ws -39,1,-6,wn -37,1,-3,h5/4 -37,1,2,h5/4'),
    'bay9_keep': ('-47,1,0,ww -41,1,6,ws -41,1,-6,wn -39,1,2,h5/4 -38,1,-3,h5/4 -42,1,-1,h5/4 -36,1,0,h5/4 -43,1,2,h5/4 -44,1,-4,h5/4'),
    'bay9_free': ('-41,1,6,ws -38,1,-3,h5/4 -39,1,2,h5/4 -36,1,0,h5/4 -43,1,2,h5/4 -41,1,-6,wn -41,1,-1,h5/4'),
    'bay7_share': ('-23,1,33,h5/4 -20,1,34,h5/4 -27,1,34,ww'),
    'bay7_keep': ('-24,1,32,p'),
    'bay5_share': ('19,1,32,h5/4 25,1,33,h5/4 21,1,35,h5/4 17,1,35,h5/4'),
    'bay5_keep': ('23,1,37,h5/4 18,1,33,h5/4 24,1,33,h5/4 18,1,38,h5/4 21,1,35,h5/4 27,1,32,we 21,1,30,wn 24,1,41,h5/4 15,1,37,ww'),
    'bay5_free': ('15,1,38,ww 17,1,31,h5/4 22,1,40,h0/2 18,1,36,h5/4'),
    'bay4_keep': ('37,1,24,h0/2'),
    'bay4_free': ('36,2,21,h4/4'),
    'bay3_share': ('36,1,4,ww 42,1,6,ws 42,1,-6,wn'),
    'bay3_keep': ('47,1,0,we 40,1,6,ws 41,1,-6,wn 38,1,0,h5/4 36,1,4,ww 40,1,-1,h5/4 41,1,3,h5/4'),
    'bay2_share': ('37,1,-24,h5/4 33,1,-19,h5/4 38,1,-19,h5/4 33,1,-25,h5/4 35,1,-22,h5/4 36,1,-15,ws 41,1,-22,we'),
    'bay2_keep': ('33,1,-18,h5/4 33,1,-27,wn 39,1,-16,h5/4'),
    'bay2_free': ('38,1,-23,we 33,1,-19,h5/4 39,1,-18,wn 33,1,-25,h5/4 34,1,-21,h5/4 36,1,-19,h5/4'),
    'bay2_doors': ('32,1,-20,h5/4 33,1,-25,h5/4 35,1,-22,h5/4 34,1,-19,h5/4'),
    'bay1_chair': ('23,1,-37,ww 15,1,-38,ww 21,1,-30,ws 25,1,-33,h5/4 19,1,-37,we 17,1,-33,h5/4'),
    'bay11_share': ('-21,1,-30,ws -15,1,-38,we -27,1,-33,ww -18,1,-33,h5/4'),
    'bay11_keep': ('-27,1,-33,ww -19,1,-33,p -22,1,-41,wn -15,1,-38,we -18,1,-30,h5/4'),
    'bay11_free': ('-23,1,-37,p -15,1,-38,we -25,1,-33,h5/4 -19,1,-32,h5/4 -19,1,-37,p -22,1,-34,h5/4 -17,1,-31,h5/4'),
    'bay10_share': ('-30,1,-21,we -33,1,-27,wn -31,1,-17,h5/4'),
    'bay10_keep': ('-41,1,-21,ww -34,1,-27,wn -33,1,-19,h5/4 -34,1,-23,h5/4 -39,1,-15,ws -30,1,-17,h5/4'),
    'bay10_free': ('-41,1,-21,ww -33,1,-25,h5/4 -33,1,-19,h5/4 -35,1,-22,h5/4 -39,1,-15,ws -30,1,-17,h5/4 -36,1,-27,wn -36,1,-18,h5/4'),
    'stores': ('-17,1,-2,wn 16,1,16,h0 -14,1,17,ww -23,1,-4,ws 11,1,-4,ws'),
    'four_boxes': ('0,1,1,wn -13,3,12,h0 11,2,21,ws 18,2,5,wn 8,2,5,wn 5,2,-17,ww 21,2,-12,we -13,2,20,h4 16,2,19,p'),
    'sc_school': ('1,1,0,h0 9,1,12,ws -11,1,12,ws -3,1,-1,h0 -3,1,12,ws 13,1,-2,h7 -16,1,5,ww 12,3,-7,p 15,1,-2,h6 1,1,-6,h0'),
    'rotunda': ('-1,-33,-8,h0 -15,-33,12,ww -4,-33,0,h3 1,-33,-8,h0 -19,-33,1,ww 5,-15,0,h7 -2,-33,3,h6 -3,-33,-8,h0 18,-33,3,we 5,-33,-7,p -5,-33,7,h6 11,-33,-13,p 38,-15,4,h5 '
        '33,-15,2,h5 -7,-33,4,h5 34,-15,17,h5 17,-15,-35,h5 -18,-15,-35,h5 -35,-15,-18,h5 -18,-33,3,ww 10,1,58,h0 17,1,30,h5 30,1,17,h5 35,1,-3,wn 15,1,-26,h3 -16,1,28,h3 '
        '26,1,-15,h3 -15,1,-26,h3 -26,1,-15,h3 -3,1,61,ws -32,1,0,h3 -10,1,54,h6 -21,1,37,h1 1,1,53,h6 27,1,32,we 28,1,3,ws 22,1,-37,h5 32,1,27,ws 32,1,-20,h5 15,1,25,h3 '
        '41,1,6,ws 0,1,23,h4 -56,1,-3,h5 22,1,16,ws -13,1,59,h6 -25,1,14,h3 53,1,1,ww -72,1,0,h5 10,1,50,wn 19,1,-32,h5 -17,1,19,ww -27,1,33,ww 71,1,1,h5 15,1,40,ww '
        '37,1,-24,h5 37,1,-18,h5 10,1,12,ww 0,1,-40,h4 44,1,-6,wn 40,1,15,wn 10,1,-12,ww -10,1,12,we -1,1,-23,h4 -57,1,3,h5 -30,1,-21,we 3,1,-14,we 15,1,-38,ww 27,1,-34,we '
        '-7,1,-77,wn 7,1,-84,h0 62,1,-1,h5 -19,1,33,h5 -19,1,-17,wn -8,1,-87,we 17,1,-19,we -6,1,53,h6 -27,1,-4,ww 33,1,-25,h5 -67,1,-3,h5 -18,1,37,h5 -18,1,-83,h4 3,1,14,we '
        '-3,1,15,ww 69,1,-3,h5 -3,1,-12,ww -1,1,44,h2 16,1,-87,h0 -10,1,-11,we 16,1,57,we -16,1,50,ww 58,1,0,h5 -64,1,0,h5 -59,1,-1,h5 39,1,27,ws -14,1,25,h3 -4,1,-31,ww '
        '-61,1,2,h5 20,1,-70,ww 57,1,-4,h5 -23,1,34,h5 26,1,39,h5 0,1,-75,wn -69,1,0,h5 -18,1,-31,h5 35,1,-21,h5 65,1,-1,h5 5,1,58,h6 37,1,1,h5 57,1,4,h5 -28,1,1,h3 '
        '41,1,-16,we -33,1,-27,wn -70,1,-5,h5 -70,1,4,h5 20,1,-36,h5 -3,1,-89,ww 26,1,14,h3 61,1,3,h5 -31,1,-17,h5 66,1,-5,h5 25,1,-38,h5 -3,1,12,ww -4,1,-48,ww 47,2,0,we '
        '-27,1,-33,ww -27,1,36,ww 68,1,1,h5 3,1,17,we 69,1,5,h5 23,1,-34,h5 -58,1,-6,h5 -57,1,6,h5 15,1,-78,h0 17,1,19,we -3,1,54,h6 -12,1,-78,h0 32,1,20,h5 36,1,4,ww '
        '33,1,-17,h5 -57,1,0,h5 -6,13,45,ws -43,27,0,h5 -1,13,-43,h7 -40,13,-5,wn 6,13,41,p -19,27,38,h5 -37,27,-23,h5 -23,27,-38,wn -37,27,22,h5 -37,13,19,h7 41,13,-6,ww '
        '37,27,22,h5 -45,13,3,ww 42,27,1,h5 40,13,5,ws 36,13,22,h7 37,27,-22,h5 22,27,37,h5 71,13,-2,we 37,13,-19,h7 20,27,-38,h5 -23,13,35,h7 -22,13,-36,h7 28,13,32,wn '
        '-40,13,-15,ws 6,13,-41,ws -9,13,-42,ww 28,13,-32,ws 19,13,-38,h7 -34,13,24,h7 -36,13,-23,h7 -18,13,36,wn 23,13,35,h7 36,13,-23,h7 8,27,43,h5 -2,27,-42,h5 -28,13,32,wn '
        '42,13,9,ww -28,13,-32,ws 1,15,44,h4 42,27,-9,ww -42,27,9,we -18,13,-38,h7 37,13,18,h7 70,13,6,h1 -56,13,-4,ww -41,27,-8,wn 33,13,25,h7 -9,27,45,ww 33,13,-25,h7 '
        '28,27,-32,ws 41,27,14,wn -42,13,9,we 43,13,2,h7 22,13,-36,h7 -9,27,-42,ww 14,27,39,ww -43,13,-8,h7 32,27,28,ww -25,27,35,h5 8,27,-41,we 1,27,42,h5 -32,27,28,we '
        '-32,27,-28,we -39,27,-17,h5 38,27,-18,h5 15,13,-40,ww -36,13,-18,h7 40,13,-15,ws -56,13,4,ww 24,27,-37,h5 -39,27,17,h5 42,27,6,h5 14,27,-39,ww -17,27,-39,h5 '
        '-4,13,-41,h7 24,13,-34,h7 42,27,-4,h5 -33,13,-25,h7 33,27,-25,h5 -25,13,-34,h7 -39,13,16,h7 38,27,18,h5 -26,27,-34,h5 24,27,34,h5 -37,13,22,h7 -16,13,43,ww '
        '34,27,24,h5 1,13,-42,h7 69,13,-9,h1 -35,27,-25,h5 17,13,-36,h7 -40,13,-1,h7 0,15,39,h5 -38,13,-20,h7 -18,13,-36,h7 -41,27,-14,h5 45,13,-9,we -35,27,25,h5 19,27,38,h5 '
        '5,27,41,h5 24,13,-37,h7 24,27,-34,h5 -72,13,6,h1 25,13,33,h7 39,27,-14,ws -72,13,-9,h1 -37,27,-20,h5 26,13,-13,h0 8,13,-43,h7 -27,13,13,h0 3,27,-42,h5 -15,13,-40,we '
        '40,13,15,wn -43,39,0,h5 0,39,-43,h5 -22,39,37,h5 -1,51,42,h7 22,39,37,h5 42,39,1,h5 -38,39,21,h5 -23,39,-39,wn 22,39,-37,h5 -22,51,37,h7 37,51,21,h7 38,39,-23,we '
        '-6,39,43,h5 -38,51,20,h7 39,51,-23,we -32,39,31,h5 37,39,22,h5 18,51,38,h7 -37,51,-22,h6 -31,39,-32,h5 -42,39,9,we -37,39,-23,h5 32,39,-31,h5 22,51,-37,h7 31,39,32,h5 '
        '14,51,-41,ww 14,39,-41,ww -14,51,-40,we 42,39,-9,ww -41,51,-14,ws 9,51,42,we -9,39,-42,ww 32,51,28,ww -28,51,-32,ws -6,51,-45,wn -14,51,41,we 14,39,41,ww 40,51,14,wn '
        '41,39,14,wn -41,39,-14,ws -23,51,-38,wn 42,51,6,h7 39,39,-17,h5 -18,39,38,h5 6,39,-42,h5 -32,51,28,we 42,51,-9,ww 32,51,-28,ww 6,51,-42,h7 -18,64,36,h3 25,39,-35,h5 '
        '25,51,33,h7 -42,51,9,we 42,39,6,h5 7,39,42,h5 -42,51,-7,h6 -34,51,-26,h7 -26,39,34,h5 -39,39,14,wn -42,39,-7,h5 -35,39,23,h5 38,51,-18,h7 -34,39,-25,h5 42,39,-4,h5 '
        '-18,39,-38,h5 22,51,37,h7 25,51,-35,h7 33,39,25,h5 -38,64,-25,ww 24,39,34,h5 -10,51,43,wn 18,51,-38,h7 -39,51,14,wn -35,51,25,h7 23,64,-39,wn -26,51,34,h7 '
        '38,64,-25,we 18,39,-38,h5 -38,51,-18,h7 -26,39,-34,h5 -18,51,-38,h7 35,51,-25,h7 -38,39,-18,h5 34,51,24,h7 -25,64,-38,ww 4,51,42,h7 -18,51,38,h7 14,51,39,ww '
        '17,39,38,h5 33,39,-25,h5 -8,51,-41,ww 0,39,42,h5 42,51,-5,h7 -15,39,-40,h5 26,64,37,ws 38,39,17,h5 -36,51,-24,h7 -15,39,43,h5 39,51,-14,ws 38,51,17,h7 -25,51,-35,h7 '
        '0,-10,-5,h2 -28,76,33,ww 0,-32,-16,h4 -24,-15,-30,h5 20,-15,-27,h5 -22,73,38,h1 0,111,-9,h0 31,-15,21,h5 -33,80,25,h1 -7,-33,-4,h1 -31,-15,22,h5 27,-15,-19,h5 '
        '-34,-15,-2,h5 17,-15,29,h4 -14,-15,32,h5 6,-33,-7,p -18,-33,-3,ww -11,-33,16,h3 26,39,-32,h4 8,13,40,we -33,13,27,h7 2,15,40,h5 26,51,-32,h5 -23,64,32,h6 38,1,-20,h5 '
        '-5,39,-42,h5 40,13,1,h7 -6,13,-31,wn -39,-15,-3,h5 37,39,-20,h5 -3,51,-42,h7 -29,-15,-23,h5 2,-15,34,h5 31,13,27,ws -34,39,26,h5 27,-15,18,h5 26,64,-37,wn -3,1,18,ww '
        '40,64,-21,we 42,51,3,h7'),
}


def lights(g, name, base):
    X, Y, Z = base
    for q in LIGHTS[name].split():
        x, y, z, how = q.split(','); x, y, z = X + int(x), Y + int(y), Z + int(z)
        if how[0] == 'h':
            n, _, at = how[1:].partition('/'); n = int(n); up = int(at) + n + 1 if at else next((k for k in range(2, 14) if not g.free(x, y + k, z)), 0)   # h2/4: the lantern four above the feet, for a layer whose ceiling belongs to the building below
            if up > n + 2: g.set(x, y + up - 1 - n, z, 'lantern[hanging=true]'); [g.set(x, y + up - k, z, 'chain[axis=y]') for k in range(1, n + 1)]
        elif g.free(x, y + 3, z) and g.free(x, y + 4, z):
            if how == 'p': g.lamp_post(x, y, z, 3, 'brass_rail', arm=None, foot='plinth_stone')
            else: g.set(x, y + 4, z, 'brass'); g.set(x, y + 3, z, 'lantern[hanging=true]')
    if name == 'rotunda':   # the gallery lamps get the chains they hang on
        for x, z, *ys in [(a * i, b * j, 20, 33, 45, 57) for a, b in ((42, 16), (16, 42)) for i in (-1, 1) for j in (-1, 1)] + [(-16, 34, -7), (16, 34, -7)]:
            for y in ys:
                k = next((k for k in range(1, 9) if not g.free(X + x, Y + y + k, Z + z)), 0)
                if k > 1: g.box(X + x, Y + y + 1, Z + z, X + x, Y + y + k - 1, Z + z, 'chain[axis=y]')


def lit(name):
    """The lamps come after the building itself."""
    draw, size, base, *rest = cur.draw[f'museum:{name}']
    def both(g): draw(g); lights(g, name, base)
    cur.draw[f'museum:{name}'] = (both, size, base, *rest)


for name in LIGHTS: lit(name)
