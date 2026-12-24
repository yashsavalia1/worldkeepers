"""Waystations: the eleven looks, the Home Lamp and the Sky Wings. What they do stands in travel/Waystations.java."""
from wk import *
from grid import mix

COLD = 'redstone_lamp'  # Travel.raise puts the Waystation Lamp of world 1 there
S = lambda m, f, more='': f'{m}_stairs[facing={f}{more}]'

block('home_lamp', 'Home Lamp', 'lamp', ['#ffd27a'], shape='prop', model=[B((3, 0, 3), (10, 2, 10), '#8a6a42', 'wood'), B((6, 2, 6), (4, 2, 4), '#c89a3c', 'metal'), B((4, 4, 4), (8, 7, 8), '#ffd27a', 'glow', True), *[B((x, 4, z), (1, 7, 1), '#8a6420', 'metal') for x in (3, 12) for z in (3, 12)],
    B((3, 11, 3), (10, 2, 10), '#c89a3c', 'metal'), B((6, 13, 7), (4, 2, 2), '#8a6420', 'metal')], light=15, glow=True, hard=1, drops=None, text='A Waystation of your own.')


def stop(id):
    """Two buildings of one drawing: 9 by 9, the mark is the middle one block above the floor, the front looks south. The big one of a town has a paved square and four more lamps."""
    def deco(f):
        for big in (False, True):
            @prefab(f'stop_{id}' + '_big' * big, (9, 14, 9), base=(4, 1, 4))
            def one(g, big=big):
                g.box(0, 1, 0, 8, 6, 8, 'air'); post = f(g)
                if big:
                    g.walls(0, 0, 0, 8, 0, 8, 'polished_andesite')
                    for x in (0, 8):
                        for z in (0, 8): g.set(x, 1, z, post); g.set(x, 2, z, COLD)
        return f
    return deco


@stop('firstmark')
def road_house(g):
    g.box(0, 0, 0, 8, 0, 8, mix(('cobblestone', 8), ('andesite', 1), ('mossy_cobblestone', 1))); g.box(1, 1, 1, 7, 1, 1, 'stone_bricks'); g.box(1, 2, 1, 7, 2, 1, 'oak_planks')
    for x in (1, 7):
        for z in (1, 5): g.box(x, 1, z, x, 3, z, 'oak_log[axis=y]')
    g.box(1, 4, 1, 7, 4, 1, 'oak_log[axis=x]'); g.box(1, 4, 5, 7, 4, 5, 'oak_log[axis=x]')
    for i in range(3): g.box(0, 4 + i, i, 8, 4 + i, i, S('spruce', 'south')); g.box(0, 4 + i, 6 - i, 8, 4 + i, 6 - i, S('spruce', 'north'))
    g.box(0, 7, 3, 8, 7, 3, 'spruce_slab[type=bottom]')
    for x in (1, 7): g.box(x, 5, 2, x, 5, 4, 'oak_planks'); g.set(x, 6, 3, 'oak_planks')
    for x in (2, 3, 5, 6): g.set(x, 1, 2, S('oak', 'north'))
    g.set(4, 1, 4, 'cobblestone_wall'); g.set(4, 2, 4, COLD); return 'cobblestone_wall'


@stop('museum')
def clock_stop(g):
    g.disc(4, 0, 4, 4, mix(('polished_andesite', 3), ('stone_bricks', 2))); g.box(2, 1, 1, 6, 11, 4, 'dark_oak_planks')
    for x in (2, 6):
        for z in (1, 4): g.box(x, 1, z, x, 11, z, 'dark_oak_log[axis=y]')
    g.box(3, 2, 3, 5, 4, 4, 'air'); g.set(4, 1, 3, 'gold_block'); g.set(4, 2, 3, COLD); g.box(4, 3, 3, 4, 4, 3, 'chain[axis=y]')
    g.box(1, 5, 0, 7, 5, 5, 'dark_oak_slab[type=bottom]'); g.box(2, 5, 1, 6, 5, 4, 'dark_oak_planks')
    g.box(2, 6, 5, 6, 10, 5, 'smooth_quartz')
    for x, y in ((2, 6), (6, 6), (2, 10), (6, 10)): g.set(x, y, 5, 'gold_block')
    g.box(4, 8, 5, 4, 10, 5, 'black_concrete'); g.box(5, 8, 5, 5, 8, 5, 'black_concrete')
    g.box(1, 12, 0, 7, 12, 5, 'dark_oak_slab[type=bottom]'); g.box(2, 12, 1, 6, 12, 4, 'dark_oak_planks'); g.box(3, 13, 2, 5, 13, 3, 'gold_block'); return 'dark_oak_log[axis=y]'


@stop('workshop')
def crane_stop(g):
    g.box(0, 0, 0, 8, 0, 8, mix(('spruce_planks', 4), ('oak_planks', 1))); g.box(2, 1, 3, 2, 10, 3, 'spruce_log[axis=y]')
    for x, z in ((1, 3), (3, 3), (2, 2), (2, 4)): g.set(x, 1, z, 'spruce_planks'); g.set(x, 2, z, 'spruce_slab[type=bottom]')
    g.box(0, 9, 3, 7, 9, 3, 'stripped_spruce_log[axis=x]'); g.set(2, 9, 3, 'spruce_log[axis=y]'); g.set(3, 8, 3, S('spruce', 'west', ',half=top')); g.set(4, 8, 3, 'spruce_fence'); g.box(0, 7, 3, 0, 8, 3, 'iron_block'); g.set(4, 10, 3, 'spruce_slab[type=bottom]'); g.set(3, 10, 3, S('spruce', 'west'))
    g.box(6, 3, 3, 6, 8, 3, 'chain[axis=y]'); g.set(6, 2, 3, COLD); g.set(1, 1, 7, 'barrel[facing=up]'); g.set(7, 1, 1, 'barrel[facing=south]'); g.set(7, 2, 1, 'barrel[facing=up]'); g.set(6, 1, 1, 'barrel[facing=south]'); return 'spruce_log[axis=y]'


@stop('buried_sun')
def stove_stop(g):
    g.disc(4, 0, 4, 4, mix(('polished_blackstone_bricks', 5), ('cracked_polished_blackstone_bricks', 1), ('blackstone', 1))); g.box(3, 1, 2, 5, 3, 4, 'polished_blackstone')
    for x in (3, 5):
        for z in (2, 4): g.box(x, 1, z, x, 3, z, 'iron_block')
    g.set(4, 2, 4, COLD); g.set(4, 1, 4, 'polished_blackstone_bricks'); g.box(3, 4, 2, 5, 4, 4, 'polished_blackstone_slab[type=bottom]'); g.box(4, 4, 3, 4, 11, 3, 'polished_blackstone_wall'); g.set(4, 7, 3, 'iron_block'); g.set(4, 12, 3, 'hopper[facing=down]')
    for z in (2, 3, 4): g.set(1, 1, z, S('spruce', 'west')); g.set(7, 1, z, S('spruce', 'east'))
    for x in (3, 4, 5): g.set(x, 1, 0, S('spruce', 'north'))
    return 'polished_blackstone_wall'


@stop('last_migration')
def coach_stop(g):
    g.box(0, 0, 0, 8, 0, 8, mix(('dirt_path', 6), ('coarse_dirt', 2), ('gravel', 1))); g.box(4, 1, 3, 4, 7, 3, 'stripped_oak_log[axis=y]'); g.set(4, 1, 2, 'cobblestone_wall'); g.set(4, 8, 3, 'oak_slab[type=bottom]')
    g.box(5, 7, 3, 7, 7, 3, 'oak_planks'); g.set(8, 7, 3, S('oak', 'west')); g.box(1, 6, 3, 3, 6, 3, 'oak_planks'); g.set(0, 6, 3, S('oak', 'east'))
    g.set(2, 5, 3, 'chain[axis=y]'); g.set(2, 4, 3, 'chain[axis=y]'); g.set(2, 3, 3, COLD)
    for x in (5, 6, 7): g.set(x, 1, 2, S('oak', 'north'))
    g.set(1, 1, 1, 'hay_block'); g.set(2, 1, 1, 'barrel[facing=up]'); return 'cobblestone_wall'


@stop('sleeping_kingdom')
def night_light(g):
    g.disc(4, 0, 4, 4, mix(('grass_block', 6), ('moss_block', 2))); g.box(4, 1, 0, 4, 8, 0, 'cherry_log[axis=y]')
    g.sphere(4, 9, 2, 3.6, 'cherry_leaves[persistent=true]', squash=.8); g.box(4, 7, 0, 4, 9, 0, 'cherry_log[axis=y]')
    g.box(2, 1, 2, 6, 1, 6, 'cherry_planks'); g.box(2, 2, 2, 6, 2, 6, 'light_blue_wool'); g.box(2, 2, 2, 6, 2, 3, 'white_wool'); g.box(2, 2, 4, 6, 2, 4, 'white_wool'); g.box(2, 1, 1, 6, 3, 1, 'cherry_planks'); g.box(3, 3, 2, 5, 3, 2, 'white_wool')
    for x in (2, 6): g.box(x, 1, 1, x, 4, 1, 'stripped_cherry_log[axis=y]'); g.set(x, 1, 7, 'cherry_fence')
    g.set(4, 4, 1, COLD); return 'cherry_fence'


@stop('bone_orchard')
def skull_lamp(g):
    g.disc(4, 0, 4, 4, mix(('coarse_dirt', 3), ('podzol', 2), ('rooted_dirt', 1))); g.sphere(4, 4, 3, 3.5, 'bone_block[axis=y]'); g.box(1, 1, 5, 7, 1, 8, 'air')
    for x in (2, 5): g.box(x, 4, 5, x + 1, 5, 7, 'air'); g.box(x, 4, 4, x + 1, 5, 4, 'black_concrete')
    g.set(2, 4, 5, COLD); g.set(6, 4, 5, COLD); g.box(4, 3, 6, 4, 3, 7, 'air'); g.box(2, 2, 5, 6, 2, 6, 'bone_block[axis=y]')
    for x in (2, 4, 6): g.set(x, 1, 6, 'smooth_quartz_stairs[facing=north,half=top]')
    g.box(2, 1, 1, 6, 1, 5, 'bone_block[axis=y]'); return 'bone_block[axis=y]'


@stop('borrowed_moon')
def street_lamp(g):
    g.disc(4, 0, 4, 2, 'smooth_stone'); g.set(4, 1, 3, 'polished_blackstone'); g.box(4, 2, 3, 4, 4, 3, 'polished_blackstone_wall'); g.set(4, 5, 3, COLD); g.set(4, 6, 3, 'polished_blackstone_slab[type=bottom]')
    for x in (5, 6): g.set(x, 1, 3, S('dark_oak', 'north'))
    return 'polished_blackstone_wall'


@stop('seventh_expedition')
def white_flag_post(g):
    g.disc(4, 0, 4, 4, mix(('coarse_dirt', 4), ('packed_mud', 2), ('gravel', 1))); g.box(4, 1, 3, 4, 11, 3, 'stripped_birch_log[axis=y]'); g.set(4, 12, 3, 'birch_button[face=floor]'); g.box(5, 8, 3, 8, 10, 3, 'white_wool'); g.set(8, 8, 3, 'air')
    for x, z in ((1, 3), (1, 2), (2, 1), (3, 1), (4, 1), (5, 1), (6, 1), (7, 2), (7, 3)): g.set(x, 1, z, 'smooth_sandstone'); g.set(x, 2, z, 'smooth_sandstone_slab[type=bottom]')
    g.set(3, 1, 3, 'barrel[facing=up]'); g.set(3, 2, 3, COLD); g.set(5, 1, 3, 'barrel[facing=south]'); return 'sandstone_wall'


@stop('false_heaven')
def little_bell_tower(g):
    g.disc(4, 0, 4, 4, mix(('smooth_quartz', 4), ('white_concrete', 1))); g.box(3, 1, 2, 5, 10, 4, 'air')
    for x in (3, 5):
        for z in (2, 4): g.box(x, 1, z, x, 10, z, 'quartz_pillar[axis=y]')
    g.box(3, 5, 2, 5, 5, 4, 'smooth_quartz'); g.set(4, 1, 3, 'gold_block'); g.set(4, 2, 3, COLD); g.box(3, 10, 2, 5, 10, 4, 'smooth_quartz'); g.box(3, 11, 2, 5, 11, 4, 'smooth_quartz_slab[type=bottom]'); g.set(4, 9, 3, 'bell[attachment=ceiling,facing=south]')
    g.set(4, 11, 3, 'gold_block'); g.set(4, 12, 3, 'lightning_rod'); return 'quartz_pillar[axis=y]'


@stop('empty_throne')
def royal_candle_stand(g):
    g.disc(4, 0, 4, 4, mix(('polished_diorite', 3), ('smooth_quartz', 1))); g.disc(4, 1, 4, 1, 'gold_block'); g.box(4, 1, 4, 4, 11, 4, 'gold_block'); g.set(4, 2, 5, COLD)
    for y, n in ((6, 3), (9, 2)):
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            g.box(4 + dx, y, 4 + dz, 4 + dx * n, y, 4 + dz * n, f"end_rod[facing={'east' if dx else 'south'}]"); g.set(4 + dx * n, y, 4 + dz * n, 'gold_block'); g.set(4 + dx * n, y + 1, 4 + dz * n, 'white_candle[candles=1,lit=false]')
    for x in (3, 5): g.set(x, 11, 4, 'gold_block'); g.set(x, 12, 4, 'white_candle[candles=1,lit=false]')
    return 'gold_block'


# The Sky Wings: feathers instead of cloth. Same joints and the same place above the hands as glider_1 to glider_3.
feathers = [P('spar', (0, 0, 0), [B((-1.5, -1.5, -10), (3, 3, 26), '#e8c860', 'metal'), B((-9, -9, -1), (18, 1.6, 1.6), '#e8c860', 'metal'), *[B((x, -9, -.6), (1, 9, 1), '#e8c860', 'metal') for x in (-9, 8)]])]
for m, s in (('l', 1), ('r', -1)):
    r = lambda x, w: x if s > 0 else -x - w
    feathers.append(P(f'sail_{m}', (0, 1, 0), [B((r(0, 42), -1, -9), (42, 2, 3), '#e8c860', 'metal'), *[B((r(i * 5, 5.4), -.5 + i % 2 * .3, -7), (5.4, 1, 30 - i * 2.6), '#fbf8f0' if i % 2 else '#dfeaf8', 'cloth') for i in range(8)]], rot=(0, 0, s * 14)))
feathers.append(P('tail', (0, 0, 16), [B((-6 + i * 4, -.5 + i % 2 * .3, 0), (4.2, 1, 12 + (4 if i == 1 else 0)), '#fbf8f0', 'cloth') for i in range(3)], role='tail'))
mob('glider_4', 'Sky Wings', body=feathers, move='still', box=(1, 1), hits=5, hurts='light', mood='calm', voice='paper')
