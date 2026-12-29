"""The Giant's Bones: blocks, land and creatures. Items, recipes, people and quests come from the plan."""
from wk import *
from rooms import around

BONE, BONE_D, BONE_L, MOSS, MOSS_D, OCHRE, RUST, SLATE, SOIL = '#e6dcc3', '#c2b592', '#f5efdf', '#6e7f3a', '#4c5a28', '#b98a4b', '#9c4a2f', '#4b5358', '#2a231d'
AUT = '#d9702c'

# --- world ------------------------------------------------------------------------------------------------------------
GRASS = dict(top='grass_block', under='black_loam', particles='white_ash')
TREES = [sc('bone_tree', .5, 2), sc('bone_tree_gold', .5, 2), sc('bone_tree_green', .2), sc('tall_bone_tree', .16)]
BIG_BONES = [sc('rib_arch', .4), sc('dead_rib', .5), sc('shin_post', .5), sc('hand_up', .12), sc('vertebra_rock', .4)]
CROPS = [sc('minecraft:pumpkin', .12), sc('farmersdelight:wild_cabbages', .2, 4), sc('farmersdelight:wild_onions', .2, 4)]  # what grows wild here, the same three as in FOOD of design/coins.py
ZONES = [
    zone('village_fields', 'The Village Fields', ring(0, 175), amp=5, grass='#a3a24a', water='#7a9f96', **GRASS, scatter=[sc('bone_tree_gold', .3), sc('medlar_tree', .15), sc('rosemary', .7, 6), sc('garden_wall', .25), sc('dead_rib', .3), sc('short_grass', 1, 24), sc('oxeye_daisy', .6, 6), *CROPS],
         spawns=[sp('robin', 10, (1, 3)), sp('marrow_grub', 5, 1, night=True), sp('gourd_snail', 6, (2, 4))]),
    zone('gardens', 'The Old Gardens', around('gardens'), amp=5, grass='#a3a24a', water='#7a9f96', **GRASS, scatter=[sc('rosemary', 1, 14), sc('rosemary', .8, 8), sc('garden_wall', .6), sc('medlar_tree', .2), sc('wheat_clump', .4, 2), sc('short_grass', 1, 20), sc('poppy', .5, 6), sc('rib_arch', .2), *CROPS],
         spawns=[sp('marrow_grub', 9, (1, 2)), sp('robin', 6, (1, 2)), sp('gourd_snail', 6, (2, 4))]),
    zone('orchard', 'The Autumn Orchard', around('orchard'), amp=7, grass='#b98a3c', water='#7a8f86', **GRASS, scatter=[sc('medlar_tree', .9, 3), sc('bone_tree_gold', .5, 2), sc('bone_tree', .4), sc('rib_arch', .4), sc('leaf_litter', 1, 18), sc('fern', .6, 6), sc('tall_bone_tree', .1), *CROPS],
         spawns=[sp('root_boar', 8, (1, 2)), sp('bindweed', 9, (1, 2)), sp('skull_bees', 8, (1, 2)), sp('gourd_snail', 6, (2, 4))]),
    zone('rib_hills', 'The Rib Hills', around('rib_hills'), top='grass_block', under='marl', base=80, amp=24, grass='#94933f', water='#7a8f86', particles='falling_spore_blossom', scatter=[sc('rib_arch', .8, 2), sc('vertebra_rock', .7, 2), sc('dead_rib', .7, 2), sc('hand_up', .2), sc('moss_carpet', .8, 10), sc('seedling_bone', .4), sc('fern', .8, 8), sc('bone_tree_green', .3)],
         spawns=[sp('wrong_bone', 9, (1, 2)), sp('ribwalker', 5, 1)]),
    zone('pumpkin_fields', 'The Pumpkin Fields', around('boar_farm'), base=70, amp=5, grass='#cfa94e', water='#8b8a6a', **GRASS, scatter=[sc('pumpkin_patch', .8, 2), sc('wheat_clump', .8, 3), sc('dead_rib', .4), sc('garden_wall', .3), sc('tall_grass', .9, 10), sc('bone_tree', .2), *CROPS],
         spawns=[sp('root_boar', 9, (1, 2)), sp('pickbone', 7, (1, 2))]),
    zone('skull_land', 'The Jaw Fields', around('skull'), top='grass_block', under='marl', amp=8, grass='#8a8a48', water='#7a8f86', particles='ash', scatter=[sc('jaw_rock', .6, 2), sc('dead_rib', .6, 2), sc('vertebra_rock', .6), sc('shin_post', .5), sc('dead_bush', .6, 4), sc('seedling_bone', .4), sc('bone_tree', .3)],
         spawns=[sp('snapjaw', 7, 1), sp('skullet', 7, (2, 3)), sp('marrow_grub', 6, (1, 2))]),
    zone('compost_land', 'The Compost Heaps', around('compost_pit'), top='black_loam', under='black_loam', base=66, amp=9, grass='#4c5228', water='#3a3a22', particles='ash', scatter=[*[sc(f'regions_unexplored:tree/{t}', .25) for t in ('willow', 'orange_maple', 'dead_pine')], sc('heap_mushroom', .7, 2), sc('heap_cap', 1, 10), sc('steam_vent', .4), sc('beetle_husk', .3), sc('grave_moss', 1, 12), sc('brown_mushroom', .8, 6), sc('dead_rib', .35), sc('fern', .8, 8)],
         spawns=[sp('puffcap', 9, (1, 2)), sp('mite', 8, (2, 4)), sp('marrow_grub', 6, (1, 2))]),
    zone('pond_meadows', 'The Footprint Meadows', around('footprint_pond', 'giants_coat'), base=68, amp=6, grass='#a8a050', water='#5f9fb0', **GRASS, scatter=[sc('tall_grass', .9, 12), sc('short_grass', 1, 18), sc('rosemary', .4, 4), sc('bone_tree_green', .4), sc('bone_tree_gold', .3), sc('dead_rib', .3), sc('oxeye_daisy', .6, 6), *CROPS],
         spawns=[sp('echo_heron', 7, 1), sp('pickbone', 6, (1, 2)), sp('robin', 4, (1, 2))]),
    zone('autumn_hills', 'The Autumn Hills', None, grass='#b98a3c', water='#7a8f86', **GRASS, scatter=TREES + BIG_BONES + [sc('medlar_tree', .2), sc('leaf_litter', 1, 14), sc('fern', .7, 6), sc('red_mushroom', .3, 2), *CROPS],
         spawns=[sp('pickbone', 7, (1, 2)), sp('bindweed', 5, 1), sp('root_boar', 5, 1), sp('robin', 4, 1), sp('wrong_bone', 5, 1, night=True), sp('gourd_snail', 6, (2, 4))])]
world('bone_orchard', "The Giant's Bones", act=2, subtitle='Autumn gardens on the skeletons of giants', arrival='village', tint=BONE,
      gen=gen('hills', base=72, amp=24, rough=.45, scale=120, stone='marl', deep='deep_marl', fluid='water', level=57, floats=0, road=['marl_brick', 'marl']),
      sky=sky(day=True, fog='#f6d2a2', sky='#5f9fce', light=.12, clouds=False, fog_near=150, fog_far=520), zones=ZONES)

# --- blocks -----------------------------------------------------------------------------------------------------------
block('marl', 'Marl', 'stone', ['#cbbd9a', '#b8a983', '#ddd1b2'], hard=1.2)
block('deep_marl', 'Deep Marl', 'stone', ['#8d8a7a', '#767566', '#a19d8b'], hard=2)
block('black_loam', 'Black Loam', 'dirt', [SOIL, '#1c1713', '#3b3128'], hard=.5)
block('weathered_bone', 'Weathered Bone', 'bone', [BONE, BONE_D, BONE_L], shape='set', drops='long_bone')
block('long_bone', 'Giant Bone', 'bone', [BONE_L, BONE_D, BONE], shape='pillar')
block('mossy_vertebra', 'Mossy Bone', 'bone', ['#b7b384', MOSS, BONE_D], shape='pillar', drops='long_bone')
block('marl_brick', 'Marl Brick', 'bricks', [OCHRE, '#9a6f38', '#d2a868'], shape='set')
block('bone_shingle', 'Bone Shingle', 'roof_tiles', [SLATE, '#3a4146', '#66707a'], shape='set')
block('leaf_thatch', 'Leaf Thatch', 'scales', [RUST, '#7a3622', '#c0683f'], shape='set', sound='leaves', tool='axe', hard=.8)
block('ribwood', 'Ribwood Planks', 'planks', ['#a98a63', '#8b6e4a', '#c4a67d'], shape='set')
block('ribwood_log', 'Ribwood', 'log', ['#7d6547', '#5f4b33', '#c4a67d'])
block('tooth_tile', 'Tooth Tile', 'tiles', ['#efe7d2', '#d6cab0', '#fffaf0'], shape='set')
block('rust_leaves', 'Autumn Bone Leaves', 'leaves', [RUST, '#b9643a', '#7a3622'])
block('ember_leaves', 'Ember Bone Leaves', 'leaves', ['#d9702c', '#ee9440', '#a84c20'])
block('gold_leaves', 'Golden Bone Leaves', 'leaves', ['#e2aa36', '#f4cf6a', '#b57f22'])
block('moss_leaves', 'Spring Bone Leaves', 'leaves', [MOSS, '#93a552', MOSS_D])
block('amber_glass', 'Amber Glass', 'glass', ['#e8952c', '#ffc05a', '#b8651a'], light=4, sound='glass')
block('honey_glass', 'Honey Glass', 'glass', ['#f4cd5c', '#ffe9a0', '#c99a30'], light=4, sound='glass')
block('ember_glass', 'Ember Glass', 'glass', ['#c4482a', '#ee7a4a', '#8a2c18'], light=4, sound='glass')
block('giant_hide', "Giant's Hide", 'moss', ['#7d8f45', '#6a7a38', '#94a658'], shape='set', sound='moss')
block('giant_hide_pale', "Giant's Hide, Pale", 'moss', ['#a9b06a', '#93995a', '#c2c886'], sound='moss')
block('heartwood', 'Heartwood', 'lamp', ['#ff9a3c', '#d9541e', '#ffd98a'], light=15, glow=True)
block('jaw_lantern', 'Jaw Lantern', 'bone', [BONE, BONE_D, '#ffb84a'], shape='prop', light=14, solid=False, hard=.5, model=[B((4, 4, 4), (8, 7, 8), BONE, 'bone'), B((5, 1, 4), (6, 3, 6), BONE_D, 'bone'), B((5, 6, 3.6), (2, 2, 1), '#ffb84a', glow=True), B((9, 6, 3.6), (2, 2, 1), '#ffb84a', glow=True), B((7, 11, 7), (2, 5, 2), '#7f6a49', 'wood')])
block('rib_lamp', 'Rib Lamp', 'lamp', ['#ffc873', '#e09a3e', BONE], light=15, glow=True, hard=.6)
block('giantiron_ore', 'Giant Iron Ore', 'ore', ['#cbbd9a', '#a3361f', '#d8603a'], hard=3, ore=('raw_giantiron', 0, 95, 9))
block('giantiron_block', 'Giant Iron Block', 'metal', ['#8f3a26', '#6d2919', '#bf6a4c'], shape='set', hard=4)
block('grave_moss', 'Warm Moss', 'moss', [MOSS, MOSS_D, '#93a552'], shape='carpet', hard=.1)
block('leaf_litter', 'Fallen Leaves', 'moss', [RUST, OCHRE, '#7a3622'], shape='carpet', hard=.1, sound='leaves')
block('rosemary', 'Rosemary', 'flower', ['#5f7a55', '#8a86c9', '#46603f'])
block('heap_cap', 'Lamp Cap', 'flower', ['#d8c49a', '#e8894a', '#ffd38a'], light=6, glow=True)
block('quickbone', 'Grown Bone', 'bone', ['#fbf6e8', '#d9e0b8', BONE], hard=.3, drops=None, text='It falls down after a minute.')
block('gum', 'Gum', 'moss', ['#cf8078', '#bd6c66', '#e0988e'], sound='slime', hard=.8)
block('gum_dark', 'Dark Gum', 'moss', ['#a34e50', '#8c3f44', '#b86264'], sound='slime', hard=.8)
block('drool', 'Drool', 'wax', ['#e8b8b0', '#d89a94', '#ffe0d8'], sound='slime', hard=.8, drops=None, slip=.9, step='effect:slowness:2')
block('deep_mud', 'Deep Mud', 'dirt', ['#4a3828', '#3a2c20', '#5c4836'], sound='slime', hard=.6, drops=None, step='effect:slowness:2')
block('bad_soup', 'Bad Soup', 'wax', ['#7a8a2c', '#96a83a', '#5c6a20'], sound='slime', hard=.6, drops=None, light=5, glow=True, step=['effect:poison:1', 'effect:slowness:1'])
block('jaw_glow', 'Glowing Eye', 'lamp', ['#ffc259', '#ff9a3c', '#fff0c0'], light=15, glow=True, drops=None, sound='glass')
block('coat_cloth', 'Coat Cloth', 'cloth', ['#8a6a44', '#76583a', '#a08050'], hard=.6)
block('coat_cloth_dark', 'Dark Coat Cloth', 'cloth', ['#5a4430', '#4a3826', '#6e563e'], hard=.6)
block('coat_button', 'Coat Button', 'gold', ['#d9a441', '#b07a2a', '#f0cf7a'], shape='set', hard=1)
block('stone_table', 'Laid Table', 'marble', ['#d8d4c8', '#bfbaa8', '#efece2'], hard=-1, drops=None)
block('medlar_fruit', 'Medlars', 'log', ['#8b5a34', '#5f3a24', '#a8713f'], shape='prop', solid=False, hard=.2, drops='medlars', sound='wood', use='pick', model=[B((7.4, 12, 7.4), (1.2, 4, 1.2), '#7d6547', 'wood'), B((3, 6, 6), (5, 6, 5), '#8b5a34', 'plain'), B((4, 5, 7), (3, 1, 3), '#5f3a24', 'plain'), B((9, 4, 5), (5, 6, 5), '#a8713f', 'plain'), B((10, 3, 6), (3, 1, 3), '#5f3a24', 'plain'), B((2, 13, 7), (5, .6, 3), '#93a552', 'plain')])
block('hook_heap', 'Things in a Pocket', 'cloth', ['#8d8578', '#a3482f', '#e8e0cc'], shape='prop', hard=-1, drops=None, sound='metal', model=[B((1, 0, 2), (14, 3, 12), '#cfc6b0', 'cloth'), B((3, 3, 7), (2, 12, 2), '#8d8578', 'metal'), B((3, 13, 7), (9, 2, 2), '#8d8578', 'metal'), B((10, 6, 7), (2, 8, 2), '#8d8578', 'metal'), B((7, 5, 7), (4, 2, 2), '#8d8578', 'metal'), B((7, 7, 7), (1.4, 3, 1.4), '#b8b0a0', 'metal'), B((2, 11, 6), (4, 4, 4), '#a3482f', 'cloth'), B((9, 3, 3), (4, 2, 3), '#d9a441', 'metal', glow=True)])

# --- things ----- names and texts of what the plan has come from there ------------------------------------------------
item('raw_giantiron', 'Raw Giantiron', 'shard', ['#a3361f', '#d8603a'])
item('giantiron_ingot', 'Giantiron Ingot', 'ingot', ['#8f3a26', '#bf6a4c'])
item('wishbone', 'Wishbone', 'bone', [BONE_L, OCHRE])
item('milk_tooth', 'Milk Tooth', 'tooth', ['#ffffff', BONE])
item('marrow_fat', 'Marrow Fat', 'jar', ['#e8c77a', BONE])
item('cord_fibre', 'Cord Fibre', 'thread', ['#7f8a4a', '#a98a63'])
item('giants_seed', 'Giant Pumpkin Seeds', 'seed', [BONE, MOSS])
item('bone_grower', 'Bone Grower', 'tool', [BONE, MOSS, '#ffe08a'], kind='tool', use='grow', stack=1)
food('marrowfat_peas', 'Giant Peas', 'seed', ['#8ea84e', '#c5cf8a'], hunger=2, sat=.4)
food('medlars', 'Medlars', 'fruit', ['#8b5a34', '#5f3a24'], hunger=3, sat=.3)
food('skull_honey', 'Skull Honey', 'jar', ['#e8a63c', '#ffd98a'], hunger=4, sat=.8, effects=[('speed', 40, 0)])

import bone_orchard_gear  # noqa: E402,F401
accessory('robin_pin', 'Robin Pin', 'pin', ['#c94f3d', '#8b6e4a'], effect='robin', text='The robin chirps when a hidden chest is near.')
import bone_orchard_extra  # noqa: E402,F401

for out, n, *of in (('giantiron_block', 1, 'giantiron_ingot*9'), ('ribwood', 4, 'ribwood_log*1'), ('weathered_bone', 2, 'long_bone*2'), ('mossy_vertebra', 2, 'long_bone*2', 'moss_block*1'), ('marl_brick', 4, 'marl*4'), ('bone_shingle', 4, 'marl*3', 'bone_meal*1'), ('leaf_thatch', 4, 'rust_leaves*4'), ('tooth_tile', 4, 'long_bone*4'), ('rib_lamp', 2, 'long_bone*2', 'marrow_fat*1', 'torch*1'),
                    ('jaw_lantern', 2, 'bone*2', 'marrow_fat*1', 'stick*1'), ('honey_glass', 4, 'amber_glass*4', 'glowstone_dust*1'), ('ember_glass', 4, 'amber_glass*4', 'redstone*1'), ('giant_hide', 4, 'moss_block*4', 'marrow_fat*1'), ('giant_hide_pale', 1, 'giant_hide*1', 'bone_meal*1'), ('coat_button', 4, 'gold_ingot*1', 'stick*1')): recipe(out, n, *of)

# --- creatures --------------------------------------------------------------------------------------------------------
WHITE, INK, FUR, GRUB = '#f7f3e6', '#1b1a1d', '#5a4030', '#efe2c0'


def legs(points, size, colour, pattern='plain', pre='leg'):
    """Legs that hang from their joint down to the ground."""
    w = size
    return [P(f'{pre}{i}', (x, y, z), [B((-w / 2, -y, -w / 2), (w, y, w), colour, pattern)], role='leg') for i, (x, y, z) in enumerate(points)]


def bindweed():
    p = [P('body', (0, 13, 0), [B((-6, -5, -6), (12, 12, 12), MOSS_D, 'stripes'), B((-9, -1, -3), (18, 4, 6), MOSS, 'cloth'), B((-3, 1, -9), (6, 4, 18), '#7f9440', 'cloth'), B((-3, 6, -7), (3, 2, 1), '#fff3b0', 'eyes', glow=True), B((1, 6, -7), (3, 2, 1), '#fff3b0', 'eyes', glow=True)], role='body')]
    p += legs([(-6, 10, -6), (6, 10, -6), (-6, 10, 6), (6, 10, 6)], 3, MOSS, 'stripes')
    for i, (x, z, h) in enumerate(((-5, 2, 9), (5, 3, 6), (0, -2, 13))):
        p.append(P(f'trumpet{i}', (x, 18, z), [B((-1, 0, -1), (2, h, 2), MOSS), B((-3, h, -3), (6, 3, 6), WHITE, 'cloth'), B((-5, h + 3, -5), (10, 2, 10), '#ffffff', 'cloth'), B((-1, h + 4, -1), (2, 3, 2), '#e8c45a')], role='sway'))
    return p


def grub(c=GRUB, n=5, w=13):
    p = [P('head', (0, 7, -n * 3), [B((-5, -5, -7), (10, 10, 7), '#7a4526', 'skin'), B((-4, -5, -10), (3, 3, 4), '#3a2114'), B((1, -5, -10), (3, 3, 4), '#3a2114'), B((-4, 1, -8), (2, 2, 1), INK), B((2, 1, -8), (2, 2, 1), INK)], role='head')]
    for i in range(n):
        s = w - abs(i - n // 2) * 2; p.append(P(f'ring{i}', (0, 0, -n * 3 + i * 6.5), [B((-s / 2, 0, 0), (s, s, 7), c if i % 2 else '#dccb9f', 'skin')], role='bob'))
    return p


def pickbone():
    return [P('body', (0, 17, 0), [B((-4, -4, -6), (8, 8, 12), INK, 'feathers'), B((-4.5, -4.5, -5), (9, 5, 6), WHITE, 'feathers')], role='body'),
            P('head', (0, 22, -6), [B((-3, -1, -5), (6, 6, 6), INK, 'feathers'), B((-1.5, 0, -14), (3, 3, 9), BONE, 'bone'), B((-1, -3, -14), (2, 4, 2), BONE, 'bone'), B((-3.4, 2, -4), (1, 2, 2), '#ffcf3f', glow=True), B((2.4, 2, -4), (1, 2, 2), '#ffcf3f', glow=True)], role='head'),
            P('wing_l', (4, 20, -2), [B((0, -1, -3), (13, 1, 9), INK, 'feathers'), B((9, -1.2, -2), (5, 1, 7), '#2f5f7a', 'feathers')], role='wing'), P('wing_r', (-4, 20, -2), [B((-13, -1, -3), (13, 1, 9), INK, 'feathers'), B((-14, -1.2, -2), (5, 1, 7), '#2f5f7a', 'feathers')], role='wing'),
            P('tail', (0, 18, 6), [B((-2, -1, 0), (4, 1, 14), '#2f5f7a', 'feathers')], role='tail')] + legs([(-2, 14, 0), (2, 14, 0)], 1.5, '#8b6e4a')


def boar(helmet=False):
    p = [P('body', (0, 14, 0), [B((-8, -5, -11), (16, 14, 23), FUR, 'fur'), B((-3, 8, -9), (6, 4, 20), MOSS_D, 'fur'), B((-5, 9, 4), (10, 2, 6), '#3b3128', 'fur')], role='body'),
         P('head', (0, 15, -11), [B((-6, -6, -9), (12, 11, 9), '#6b4c38', 'fur'), B((-4, -6, -14), (8, 6, 5), '#8b6250', 'skin'), B((-7, 1, -10), (14, 5, 4), BONE, 'bone'), B((-10, -8, -15), (4, 9, 2), BONE_L, 'bone'), B((6, -8, -15), (4, 9, 2), BONE_L, 'bone'), B((-5, -1, -9.6), (2, 2, 1), '#ff7a3a', glow=True), B((3, -1, -9.6), (2, 2, 1), '#ff7a3a', glow=True)], role='head'),
         P('tail', (0, 18, 12), [B((-1, -6, 0), (2, 7, 2), FUR)], role='tail')] + legs([(-5, 9, -7), (5, 9, -7), (-5, 9, 8), (5, 9, 8)], 4, '#4a3426', 'fur')
    if helmet:
        ribs = [B((s * (11 + i % 2), -9, -14 + i * 5), (2, 17, 2), BONE, 'bone') for i in range(4) for s in (-1, .82)] + [B((-11, 7, -14 + i * 5), (22, 2, 2), BONE, 'bone') for i in range(4)] + [B((-2, 8, -16), (4, 3, 22), BONE_D, 'bone')]
        p.append(P('helmet', (0, 16, -11), ribs, parent='head'))
    return p


def puffcap(cap=RUST):
    return [P('body', (0, 6, 0), [B((-4, 0, -4), (8, 11, 8), '#e2d3b0', 'skin'), B((-3, 5, -4.4), (2, 2, 1), INK), B((1, 5, -4.4), (2, 2, 1), INK), B((-1, 2, -4.4), (2, 1, 1), '#6b3a2a')], role='body'),
            P('cap', (0, 15, 0), [B((-11, 0, -11), (22, 5, 22), cap, 'spots'), B((-8, 5, -8), (16, 4, 16), cap, 'spots'), B((-4, 9, -4), (8, 2, 8), '#c0683f', 'spots'), B((-9, -1, -9), (18, 1, 18), '#ffd38a', 'stripes', glow=True)], role='bob')] + legs([(-2.5, 7, 0), (2.5, 7, 0)], 3, '#cdbb92')


def heron():
    return [P('body', (0, 38, 0), [B((-5, -4, -8), (10, 10, 18), SLATE, 'feathers'), B((-3, -6, 4), (6, 5, 14), '#3a4146', 'feathers'), B((-5.5, 2, -6), (11, 5, 13), '#66747c', 'feathers')], role='body'),
            P('neck', (0, 43, -7), [B((-2, 0, -4), (4, 9, 4), '#8a98a0', 'feathers'), B((-2, 8, -1), (4, 9, 4), '#8a98a0', 'feathers')], role='sway'),
            P('head', (0, 60, -7), [B((-3, -1, -5), (6, 6, 9), '#c9d2d6', 'feathers'), B((-1, 0, -21), (2, 3, 16), OCHRE), B((-1, 4, 2), (2, 2, 12), INK, 'feathers'), B((-3.4, 2, -3), (1, 2, 2), '#ffe27a', glow=True), B((2.4, 2, -3), (1, 2, 2), '#ffe27a', glow=True)], role='head'),
            P('folded', (2, 32, 2), [B((-1, -10, -1), (2, 10, 2), OCHRE), B((-1, -11, -8), (2, 2, 8), OCHRE)], role='sway')] + legs([(-1, 34, 0)], 2, OCHRE)


def wrong_bone():
    b = lambda o, s, c=BONE: B(o, s, c, 'bone')
    return [P('body', (0, 14, 0), [b((-2, 0, -2), (4, 13, 4)), b((-7, 2, -3), (14, 2, 6)), b((-6, 6, -3), (12, 2, 6)), b((-8, 10, -3), (16, 2, 6))], role='body'),
            P('skull', (-7, 12, 0), [b((-8, -6, -4), (8, 8, 8)), B((-7, -3, -4.5), (2, 2, 1), INK), B((-3, -3, -4.5), (2, 2, 1), INK), B((-7, -6, -5), (6, 1, 2), INK)], role='bob'),
            P('arm_top', (0, 27, 0), [b((-1.5, 0, -1.5), (3, 14, 3)), b((-4, 14, -1), (2, 5, 2)), b((-1, 14, -1), (2, 6, 2)), b((2, 14, -1), (2, 5, 2))], role='sway'),
            P('red', (8, 24, 0), [B((-1.5, -11, -1.5), (4, 13, 4), '#e0392b', 'bone', glow=True)], role='arm'), P('foot_hand', (7, 14, 1), [b((-1, -4, -6), (3, 3, 10))], role='bob')] + legs([(-3, 14, 0), (4, 14, 0)], 3, BONE_D, 'bone')


def robin():
    return [P('body', (0, 4, 0), [B((-2.5, 0, -3), (5, 5, 6), '#8b6e4a', 'feathers'), B((-2.8, .4, -3.4), (5.6, 4, 2), '#d8502f', 'feathers')], role='body'), P('head', (0, 8, -2), [B((-2, 0, -2), (4, 4, 4), '#d8502f', 'feathers'), B((-2.2, 2, -1.6), (4.4, 2.2, 4), '#8b6e4a', 'feathers'), B((-.5, 1, -4), (1, 1, 2), '#3a2a1c')], role='head'),
            P('wing_l', (2.5, 8, 0), [B((0, -1, -2), (5, 1, 4), '#6b5236', 'feathers')], role='wing'), P('wing_r', (-2.5, 8, 0), [B((-5, -1, -2), (5, 1, 4), '#6b5236', 'feathers')], role='wing'), P('tail', (0, 7, 3), [B((-1, 0, 0), (2, 1, 4), '#6b5236')], role='tail')] + legs([(-1, 4, 0), (1, 4, 0)], .8, '#3a2a1c')


def skull_bees():
    p = [P('skull', (0, 12, 0), [B((-5, 0, -5), (10, 9, 10), BONE, 'bone'), B((-3.5, -3, -5), (7, 3, 7), BONE_D, 'bone'), B((-3.5, 3, -5.5), (3, 3, 1), '#ffb84a', glow=True), B((.5, 3, -5.5), (3, 3, 1), '#ffb84a', glow=True), B((-3, -4, -1), (3, 4, 3), '#e8a63c', 'plain')], role='bob')]
    for i, (x, y, z) in enumerate(((-9, 14, -4), (9, 18, 2), (3, 24, 7), (-6, 21, 6), (7, 11, -8))):
        p.append(P(f'bee{i}', (0, y, 0), [B((x - 1.5, 0, z - 2), (3, 3, 4), '#e8b23c', 'stripes'), B((x - 3, 3, z - 1), (6, .5, 2), '#ffffff')], role='spin'))
    return p


def mite(): return [P('body', (0, 3, 0), [B((-3, 0, -3), (6, 4, 7), '#d8702f', 'skin'), B((-2, 1, -5), (4, 2, 2), INK)], role='body')] + legs([(-4, 3, -2), (4, 3, -2), (-4, 3, 1), (4, 3, 1), (-4, 3, 4), (4, 3, 4)], 1, INK)


def snapjaw():
    t = lambda y, up: [B((x, y, -11), (2, 3 if up else 3, 2), BONE_L, 'bone') for x in range(-9, 9, 4)] + [B((s, y, z), (2, 3, 2), BONE_L, 'bone') for s in (-11, 9) for z in (-6, -1, 4)]
    return [P('body', (0, 0, 0), [B((-12, 0, -12), (24, 4, 22), BONE_D, 'bone'), B((-8, 3, -8), (16, 1, 16), '#7a2f22', 'skin'), B((-13, 0, 4), (26, 5, 7), MOSS, 'fur'), *t(4, True)], role='body'),
            P('jaw', (0, 6, 9), [B((-11, 0, -20), (22, 6, 20), BONE, 'bone'), B((-8, 6, -14), (16, 5, 14), BONE, 'bone'), B((-7, 5, -20.6), (5, 5, 1), INK), B((2, 5, -20.6), (5, 5, 1), INK), B((-6, 6, -21), (2, 2, 1), '#ffb84a', glow=True), B((3, 6, -21), (2, 2, 1), '#ffb84a', glow=True), B((-12, 9, -6), (24, 4, 8), MOSS, 'fur'), *[B((x, -3, -19), (2, 3, 2), BONE_L, 'bone') for x in range(-9, 9, 4)]], role='jaw', rot=(-14, 0, 0))]


def skull_choir():
    def one(n, x, y, z, s, c): return P(n, (x, y, z), [B((-s, 0, -s), (2 * s, 1.7 * s, 2 * s), c, 'bone'), B((-s * .7, -s * .5, -s), (1.4 * s, s * .5, 1.4 * s), BONE_D, 'bone'), B((-s * .75, s * .55, -s - .5), (s * .55, s * .55, 1), '#ffb84a', glow=True), B((s * .2, s * .55, -s - .5), (s * .55, s * .55, 1), '#ffb84a', glow=True), B((-s * .35, -s * .25, -s - .4), (s * .7, s * .5, 1), INK)], role='bob')
    return [P('body', (0, 6, 0), [B((-1, 0, -1), (2, 34, 2), '#7d6547', 'wood'), B((-9, 13, -1), (18, 2, 2), '#7d6547', 'wood'), B((-4, -4, -4), (8, 5, 8), RUST, 'cloth')], role='sway'), one('low', 0, 12, 0, 7, BONE), one('mid_l', 9, 24, 0, 5, BONE_L), one('mid_r', -9, 25, 0, 5, BONE_D), one('top', 0, 38, 0, 5.5, BONE_L)]


def ribwalker():
    p = [P('body', (0, 40, 0), [B((-3, -2, -12), (6, 5, 26), BONE_D, 'bone'), *[B((s, -16, -11 + i * 6), (2, 15, 2), BONE, 'bone') for i in range(4) for s in (-11, 9)], *[B((-10, -2, -11 + i * 6), (20, 2, 2), BONE, 'bone') for i in range(4)], *[B((-10, -18, -11 + i * 6), (7, 2, 2), BONE, 'bone') for i in range(4)], *[B((3, -18, -11 + i * 6), (7, 2, 2), BONE, 'bone') for i in range(4)], B((-4, -13, -5), (8, 9, 8), '#ff9a3c', 'glow', glow=True), B((-5, 2, -10), (10, 3, 18), AUT, 'fur')], role='body'),
         P('head', (0, 44, -13), [B((-4, -3, -8), (8, 7, 9), BONE_L, 'bone'), B((-3, -5, -7), (6, 2, 6), BONE_D, 'bone'), B((-3.4, 0, -8.6), (2, 2, 1), '#ff9a3c', glow=True), B((1.4, 0, -8.6), (2, 2, 1), '#ff9a3c', glow=True)], role='head')]
    for i, (x, z) in enumerate(((-9, -10), (9, -10), (-10, 1), (10, 1), (-9, 12), (9, 12))): p.append(P(f'leg{i}', (x, 40, z), [B((-1.5 + (6 if x > 0 else -6), -2, -1.5), (3, 14, 3), BONE, 'bone'), B((0 if x > 0 else -7, -2, -1.5), (7, 3, 3), BONE, 'bone'), B(((8 if x > 0 else -10), -40, -1), (2, 48, 2), BONE_D, 'bone')], role='leg'))
    return p


def tooth_queen():
    molar = [P('body', (0, 16, 0), [B((-15, 0, -13), (30, 18, 26), '#efe5c8', 'bone'), B((-15, 18, -13), (9, 6, 9), '#f7efd8', 'bone'), B((6, 18, -13), (9, 6, 9), '#f7efd8', 'bone'), B((-15, 18, 4), (9, 6, 9), '#f7efd8', 'bone'), B((6, 18, 4), (9, 6, 9), '#f7efd8', 'bone'), B((-7, 4, -13.6), (12, 10, 1), '#4a2d18', 'spots'), B((-6, 18, -6), (12, 3, 12), '#3a2114', 'spots')], role='body'),
             P('queen', (0, 36, 0), [B((-6, -4, -6), (12, 12, 12), GRUB, 'skin'), B((-5, 8, -5), (10, 9, 10), '#dccb9f', 'skin'), B((-6, 16, -9), (12, 9, 11), '#7a4526', 'skin'), B((-5, 15, -14), (3, 4, 6), '#3a2114'), B((2, 15, -14), (3, 4, 6), '#3a2114'), B((-4, 21, -9.6), (3, 3, 1), '#ffcf3f', glow=True), B((1, 21, -9.6), (3, 3, 1), '#ffcf3f', glow=True), B((-5, 25, -5), (2, 6, 2), OCHRE), B((-1, 25, -5), (2, 8, 2), OCHRE), B((3, 25, -5), (2, 6, 2), OCHRE)], role='sway')]
    return molar + legs([(-10, 17, -8), (10, 17, -8), (-10, 17, 8), (10, 17, 8)], 7, '#d9cba5', 'bone')


def sexton():
    p = [P('body', (0, 13, 0), [B((-13, -6, -8), (26, 15, 34), '#17151a', 'metal'), B((-13.6, -5, -3), (27.2, 14.6, 7), '#e8862c', 'spots'), B((-13.6, -5, 12), (27.2, 14.6, 7), '#e8862c', 'spots'), B((-10, 9, -5), (20, 3, 28), '#232027', 'metal'), B((-10, -5, 26), (20, 10, 7), '#2a262e', 'fur')], role='body'),
         P('neck', (0, 15, -8), [B((-12, -5, -10), (24, 13, 10), '#211d24', 'fur'), B((-9, 8, -9), (18, 2, 8), '#e8c45a', 'fur')], role='body'),
         P('head', (0, 13, -18), [B((-7, -5, -9), (14, 11, 10), '#17151a', 'metal'), B((-7, -6, -14), (4, 5, 6), '#3a2114'), B((3, -6, -14), (4, 5, 6), '#3a2114'), B((-7.6, 1, -7), (2, 4, 4), '#ffd98a', glow=True), B((5.6, 1, -7), (2, 4, 4), '#ffd98a', glow=True)], role='head')]
    for s in (-1, 1):
        p.append(P(f'feeler{s + 1}', (s * 4, 19, -26), [B((-1, 0, -8), (2, 2, 9), '#3a2114'), B((-2.5, -1, -14), (5, 4, 6), '#e8862c', 'fur')], role='sway'))
        for i, z in enumerate((-12, 4, 18)): p.append(P(f'leg{s + 1}{i}', (s * 12, 12, z), [B((0 if s > 0 else -11, -2, -2), (11, 4, 4), '#211d24', 'metal'), B((s * 10 - 2, -12, -2), (4, 11, 4), '#3a2114', 'metal')], role='leg'))
    return p


def bone_giant():
    """A skeleton as high as a tower, with a fire in his chest."""
    b, m = lambda o, s, c=BONE: B(o, s, c, 'bone'), lambda o, s: B(o, s, MOSS, 'fur')
    p = [P(f'leg{i}', (x, 40, 0), [b((-5, -20, -5), (10, 20, 10)), b((-6, -23, -6), (12, 6, 12), BONE_D), b((-4, -36, -4), (8, 14, 8)), m((-5, -14, -5.5), (10, 8, 3)), b((-7, -40, -12), (14, 6, 20)), B((-5.5, -34, -5), (11, 3, 10), MOSS, 'fur')], role='leg') for i, x in enumerate((-11, 11))]
    p += [P('hips', (0, 40, 0), [b((-16, -3, -7), (32, 9, 14), BONE_D), m((-17, 3, -8), (34, 4, 16))], role='body'),
          P('spine', (0, 48, 0), [b((-4, 0, 3), (8, 34, 7)), *[b((-17, 5 + i * 7, -9), (34, 3, 3)) for i in range(4)], *[b((s, 5 + i * 7, -9), (3, 3, 18)) for i in range(4) for s in (-18, 15)], b((-2, 4, -10), (4, 26, 3), BONE_L), B((-7, 10, -4), (14, 14, 8), '#e8a63c', 'glow', glow=True), m((-19, 30, -9), (38, 5, 19))], role='sway'),
          P('head', (0, 84, 0), [b((-9, 0, -10), (18, 9, 18)), b((-7, -4, -10), (14, 5, 14), BONE_D), B((-6, 3, -10.6), (4, 4, 1), INK), B((2, 3, -10.6), (4, 4, 1), INK), B((-5, 4, -11), (2, 2, 1), '#ff9a3c', glow=True), B((3, 4, -11), (2, 2, 1), '#ff9a3c', glow=True), *[b((x, -1, -10.8), (2, 2, 1), BONE_L) for x in (-6, -3, 0, 3)], B((-7, 9, -7), (4, 4, 4), BONE_L, 'bone'), B((3, 9, 1), (5, 6, 4), BONE_L, 'bone'), B((-4, 9, 2), (3, 3, 5), BONE_L, 'bone')], role='head')]
    for s in (-1, 1):
        p.append(P(f'arm{s + 1}', (s * 22, 78, 0), [b((-5, -22, -4), (9, 24, 9)), b((-4, -46, -4), (7, 23, 7)), b((-6, -56, -6), (11, 11, 11), BONE_D), m((-6, -3, -5), (11, 7, 11))], role='arm'))
    return p


mob('bindweed', 'Bindweed', bindweed(), hits=5, speed=.8, traits=['weak:fire'], attacks=[atk('custom', hook='tie', windup=26, cooldown=130, range=8, power=.6, tell='TIED!', color=MOSS), atk('melee', windup=16, cooldown=45, range=3, power=.8)],
    drops=[('cord_fibre', 2, 3, 1)], voice='slime', gesture='grab', text='Ties you down. Stay inside the ring until it lets go. Drops Vine String.')
mob('marrow_grub', 'Marrow Grub', grub(), hits=4, speed=.7, traits=['ambush'], attacks=[atk('leap', windup=20, cooldown=70, range=8, radius=2, power=1.1, tell='POP!')], drops=[('marrow_fat', 1, 2, .8), ('bone_meal', 1, 3, .5)], voice='slime', gesture='spit', text='Jumps out of the ground. Step out of the circle. Drops Marrow.')
mob('pickbone', 'Pickbone', pickbone(), hits=3, hurts='light', speed=1.3, move='fly', traits=['steals'], attacks=[atk('melee', windup=16, cooldown=80, range=2.5, tell='MINE!')], drops=[('feather', 1, 2, .8), ('gold_nugget', 1, 3, .6)], voice='bird', gesture='throw', text='It steals things that shine. Beat it, and you get them back.')
mob('root_boar', 'Root Boar', boar(), hits=6, hurts='heavy', speed=1.05, traits=['stuck_after_charge'], attacks=[atk('charge', windup=26, cooldown=90, range=16, speed=1.4, length=15, tell='SNORT', power=1.1), atk('melee', windup=16, cooldown=50, range=3, power=.7)], drops=[('porkchop', 1, 3, .9), ('leather', 0, 2, .6)], voice='beast', gesture='charge', text='Charges in a straight line. Gets stuck when it hits a wall.')
mob('puffcap', 'Puffcap', puffcap(), hits=4, hurts='light', speed=.75, move='hop', traits=['weak:fire'], attacks=[atk('zone', windup=22, cooldown=110, range=6, radius=3, ticks=70, every=14, look='spore_blossom_air', tell='PUFF', color='#e8894a', effect=('slowness', 3, 0))], drops=[('brown_mushroom', 1, 2, .8), ('heap_cap', 1, 1, .4)], voice='slime', gesture='spit', text='What dies near it gets up again once. Beat the mushroom first.')
mob('echo_heron', 'Echo Heron', heron(), hits=6, speed=.9, mood='neutral', attacks=[atk('custom', hook='echo', windup=20, cooldown=80, range=9, power=1.3, tell='3 2 1', color='#8a98a0'), atk('lines', count=1, length=9, width=1.5, windup=18, cooldown=60, range=8, tell='STAB')], drops=[('feather', 1, 3, .9)], voice='bird', gesture='bite', text='Only attacks when hit. Step out of the ring before it counts down from 3.')
mob('wrong_bone', 'Wrong Bone', wrong_bone(), hits=5, speed=1.0, traits=['reforms'], attacks=[atk('melee', windup=16, cooldown=40, range=3.2, arc=140), atk('shoot', look='bone', windup=22, cooldown=90, range=14, tell='CATCH!', arc=True)], drops=[('bone', 1, 3, .9), ('raw_giantiron', 0, 2, .4)], voice='bone', gesture='throw', text='Somebody put it together the wrong way. It gets up once more.')
mob('mite', 'Mite', mite(), hits=1, hurts='light', speed=1.35, size=.8, attacks=[atk('melee', windup=16, cooldown=40, range=1.6, effect=('slowness', 3, 1), tell='CLING')], voice='bug', gesture='bite', text='It holds on to you. Roll, and it lets go.')
mob('skull_bees', 'Skull Bees', skull_bees(), hits=3, hurts='light', speed=.7, mood='neutral', move='float', attacks=[atk('melee', windup=16, cooldown=40, range=2.5, effect=('poison', 3, 0), tell='BZZ')], drops=[('skull_honey', 1, 2, 1)], voice='bug', gesture='spit', text='Only stings when hit. Drops Skull Honey.')
mob('snapjaw', 'Snapjaw', snapjaw(), hits=5, hurts='heavy', speed=.4, move='still', size=1.1, traits=['ambush'], attacks=[atk('grab', windup=18, cooldown=70, range=3, ticks=30, power=1.0, tell='SNAP'), atk('pull', windup=26, cooldown=110, range=8, radius=7, power=.3, tell='SLURP', color='#7a2f22')], drops=[('bone', 2, 4, 1), ('marrow_fat', 0, 2, .5)], voice='bone', gesture='bite', text='It lies there with its mouth open. Do not step in.')
mob('skullet', 'Skullet', [P('body', (0, 4, 0), [B((-4, 0, -4), (8, 7, 8), BONE_L, 'bone'), B((-3, -2, -4), (6, 2, 6), BONE_D, 'bone'), B((-3, 2, -4.5), (2, 2, 1), '#ffb84a', glow=True), B((1, 2, -4.5), (2, 2, 1), '#ffb84a', glow=True)], role='body')], hits=1, hurts='light', speed=1.2, move='hop', attacks=[atk('leap', windup=16, cooldown=50, range=6, radius=1.4, tell='AH!')], drops=[('bone_meal', 1, 2, .6)], voice='bone', gesture='bite', text='A small skull that hops.')
mob('skull_choir', 'Skull Choir', skull_choir(), hits=6, speed=.6, traits=['splits:skullet:1'], attacks=[atk('zone', windup=26, cooldown=120, range=9, radius=4, ticks=60, every=15, look='note', tell='LAAAA', color='#ffb84a', effect=('slowness', 2, 0)), atk('push', windup=22, cooldown=90, range=6, radius=6, tell='LOUDER!', color='#ffd98a', power=.8), atk('heal', windup=30, cooldown=200, range=14, amount=.12, tell='ALL TOGETHER')], drops=[('jaw_lantern', 1, 1, .4), ('bone', 1, 4, .9)], voice='crowd', gesture='shell', text='Three skulls that sing. When you beat them, one goes on alone.')
mob('ribwalker', 'Ribwalker', ribwalker(), hits=7, hurts='heavy', speed=.95, size=1.35, traits=['weak:charge'], attacks=[atk('grab', windup=24, cooldown=120, range=4, ticks=36, power=.7, tell='IN YOU GO'), atk('slam', windup=24, cooldown=70, range=5, radius=4, tell='STAMP'), atk('lines', count=2, length=12, width=1.6, windup=22, cooldown=80, range=11, tell='LEG LEG')], drops=[('giantiron_ingot', 1, 2, .9), ('long_bone', 1, 3, 1)], voice='bone', gesture='grab', text='A ribcage on six legs. It wants to lock you in.')
mob('robin', 'Robin', robin(), hits=1, hurts='light', speed=1.0, mood='shy', move='hop', voice='bird', gesture='bite', text='A small red bird. It likes hidden chests.')

# The one to eat. As plain as Minecraft's own: 7 boxes and the pixels of the eyes, 16 pixels to a block.
_T, _O, _G, _E = '#cbb68c', '#d7842e', '#5f7f3c', '#1c1a22'
mob('gourd_snail', 'Gourd Snail', hits=3, hurts='light', mood='calm', speed=.3, voice='slime', gesture='shell', box=(.8, .9), drops=[('bone_orchard:raw_snail', 2, 3, 1)], text='Wears a gourd. Drops Raw Snail.', body=[
    P('body', (0, 0, 0), [B((-3, 0, -7), (6, 3, 16), _T)], role='body'),
    P('tuck', (0, 3, -5), [B((-2, 0, -4), (4, 3, 4), _T), B((-2, 3, -3), (1, 2, 1), _T), B((1, 3, -3), (1, 2, 1), _T), B((-2, 5, -3), (1, 1, 1), _E), B((1, 5, -3), (1, 1, 1), _E)], role='head'),
    P('shell', (0, 3, 2), [B((-5, 0, -5), (10, 8, 10), _O, 'stripes'), B((-3, 8, -3), (6, 4, 6), _O, 'stripes'), B((-1, 12, -1), (2, 2, 2), _G)])])

miniboss('old_sow', 'The Boar Queen', 'As big as a barn', boar(True), size=2.5, tip='Dodge her charge in front of a wall, then hit her while she is stuck.', music='miniboss', hits=48, speed=.95, arena=20, traits=['stuck_after_charge'], voice='beast', gesture='charge', start='The Boar Queen smells you.', end='The Boar Queen lies down. The farm is quiet.',
         phases=[phase(1, [atk('charge', windup=30, cooldown=70, range=30, speed=1.6, length=40, tell='SNORT', power=1.2), atk('slam', windup=28, cooldown=100, range=8, radius=6, tell='STAMP')]),
                 phase(.45, [atk('charge', windup=26, cooldown=45, range=30, speed=1.8, length=40, tell='AND AGAIN', power=1.2), atk('slam', windup=26, cooldown=80, range=8, radius=7, rings=2, tell='STAMP'), atk('summon', mob='root_boar', count=1, windup=30, cooldown=400, tell='CHILDREN!')], say='She calls one of her children.')],
         encore=[atk('custom', hook='bones_up', windup=34, cooldown=240, range=26, tell='BONES!', color=BONE, power=1.0), atk('charge', windup=20, cooldown=30, range=30, speed=2.2, length=40, tell='FASTER', power=1.1)])
miniboss('toothache', 'The Grub Queen', 'She lives in a tooth', tooth_queen(), size=1.5, tip='Run into a green circle before the jaw closes.', music='miniboss', hits=45, speed=.55, arena=18, voice='bug', gesture='spit', start='One of the teeth stands up.', end='The Grub Queen is beaten. The jaw stays open.',
         phases=[phase(1, [atk('safe', windup=50, cooldown=260, range=20, gaps=4, radius=16, tell='THE JAW CLOSES!', power=1.4), atk('shoot', look='marrow_fat', count=5, spread=40, arc=True, windup=22, cooldown=70, range=16, tell='SPIT'), atk('summon', mob='marrow_grub', count=1, windup=30, cooldown=300, tell='CHILDREN!')]),
                 phase(.5, [atk('safe', windup=44, cooldown=200, range=20, gaps=3, radius=16, tell='THE JAW CLOSES!', power=1.4), atk('cone', angle=70, windup=26, cooldown=80, range=9, tell='BAD BREATH', effect=('poison', 4, 0)), atk('slam', windup=26, cooldown=90, range=7, radius=6, tell='GRIND')], say='The tooth wobbles. So does everything else.')],
         encore=[atk('beam', windup=34, cooldown=160, range=18, length=18, sweep=140, ticks=60, tell='THE DRILL', color='#c9d6dc', power=1.1), atk('rain', look='tooth_tile', count=14, radius=13, windup=32, cooldown=150, range=20, tell='TEETH!')])
miniboss('sexton', 'The Giant Beetle', 'It digs all night', sexton(), size=2.3, tip='Leave dark circles before the ground sinks. When it drums, run to the middle.', music='miniboss', hits=150, hurts='heavy', speed=.8, arena=21, voice='bug', gesture='grab', start='A hill of earth moves through the hall. It hums.', end='The Giant Beetle turns over and lies still.',
         phases=[phase(1, [atk('custom', hook='sink', windup=32, cooldown=90, range=22, tell='DIG', color=SOIL, power=1.0), atk('charge', windup=30, cooldown=100, range=22, speed=1.3, length=20, tell='SHOVEL', power=1.1), atk('melee', windup=20, cooldown=50, range=6, arc=110)]),
                 phase(.66, [atk('rain', look='skeleton_skull', count=9, radius=13, windup=34, cooldown=120, range=24, tell='LOOK UP'), atk('summon', mob='mite', count=1, windup=26, cooldown=260, tell='MITES'), atk('leap', windup=34, cooldown=130, range=22, radius=6, tell='JUMP', power=1.2), atk('custom', hook='sink', windup=30, cooldown=100, range=22, tell='DIG', color=SOIL)], say='It opens its wings. It is as loud as a mill.'),
                 phase(.33, [atk('custom', hook='drum', windup=60, cooldown=240, range=40, tell='TO THE MIDDLE!', color=SOIL, power=1.3), atk('cone', angle=80, windup=28, cooldown=80, range=10, tell='HISS', effect=('weakness', 5, 0)), atk('custom', hook='sink', windup=28, cooldown=90, range=22, tell='DIG', color=SOIL), atk('summon', mob='mite', count=1, windup=26, cooldown=300, tell='MITES')], say='It drums on the ground. Only the middle is safe.')],
         encore=[atk('custom', hook='holes', windup=34, cooldown=200, range=34, tell='HOLES!', color='#7a5230', power=1.2), atk('custom', hook='cross', windup=36, cooldown=220, range=40, tell='MAKE WAY', color='#e8862c', power=1.2)])
boss('anniversary', 'The Bone Giant', 'He is hungry every autumn', bone_giant(), size=2.1, box=(3.6, 10), tip='Dust shows where he runs, so step aside. When he makes copies, hit the one with a dark ring.', music='boss_bone_orchard', hits=170, hurts='heavy', speed=.8, arena=28, voice='giant', gesture='throw', start='DINNER!', end='That was good. Good night.',
     encore=[atk('custom', hook='all_lanes', windup=34, cooldown=180, range=50, tell='SECOND HELPING', color='#d99a6c', power=1.2), atk('safe', windup=56, cooldown=300, range=40, gaps=3, radius=24, tell='ALL MINE', power=1.4)],
     phases=[phase(1, [atk('custom', hook='lanes', windup=40, cooldown=110, range=50, tell='HERE I COME', color='#d99a6c', power=1.1), atk('slam', windup=30, cooldown=90, range=10, radius=7, tell='STOMP')], say='Watch the dust. He runs where it rises.'),
             phase(.7, [atk('custom', hook='dash', windup=44, cooldown=120, range=50, tell='I SMELL PIE', color='#ffb48a', power=1.1), atk('dark', windup=20, cooldown=360, ticks=80, tell='NIGHT'), atk('lines', count=2, length=30, width=2, windup=30, cooldown=100, range=30, tell='BOTH HANDS')], say='Now he runs right across the floor.'),
             phase(.4, [atk('custom', hook='copies', windup=30, cooldown=300, range=50, tell='WHICH ONE?', color='#a84a34'), atk('custom', hook='lanes', windup=34, cooldown=100, range=50, tell='FASTER', color='#d99a6c', power=1.1), atk('grab', windup=28, cooldown=120, range=7, ticks=36, tell='COME HERE', power=.6), atk('slam', windup=28, cooldown=90, range=10, radius=7, rings=2, tell='STOMP')], say='Look at the ground: only the real one has a dark ring.')])
mob('bone_copy', 'The Bone Giant', bone_giant(), size=2.1, box=(3.6, 10), hits=50, hurts='light', speed=0, mood='calm', move='still', voice='giant', text='Not the real one. It has no dark ring.')

from bone_orchard_builds import *  # noqa: E402,F403
from bone_orchard_people import *  # noqa: E402,F403
