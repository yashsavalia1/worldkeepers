"""The special weapons of this world. Owner: extras."""
from wk import *  # noqa: F403
from all_extra import extra
from meats import dish, meat

BONE, BONE_D, BONE_L, MOSS, MOSS_D, OCHRE, RUST, SLATE, SOIL = '#e6dcc3', '#c2b592', '#f5efdf', '#6e7f3a', '#4c5a28', '#b98a4b', '#9c4a2f', '#4b5358', '#2a231d'
WOOD, IRON, IRON_L = '#8b6e4a', '#6b6f76', '#a9b0b8'

extra('last_shovel', ['#8a98a0', WOOD, '#e8862c'], 220, [B((-1, -14, -1), (2, 34, 2), WOOD, 'wood'), B((-5, -16, -1.2), (10, 2, 2.4), WOOD, 'wood'), B((-6, -14, -1), (2, 4, 2), WOOD, 'wood'), B((4, -14, -1), (2, 4, 2), WOOD, 'wood'), B((-4, 17, -1.6), (8, 3, 3.2), '#e8862c', 'metal'), B((-7, 19, -1), (14, 12, 2), '#8a98a0', 'metal'), B((-5, 31, -1), (10, 4, 2), '#a9b8c0', 'metal'), B((-3, 35, -.8), (6, 2, 1.6), '#c9d6dc', 'metal'), B((-1, 19, -2), (2, 12, 4), '#5f6b72', 'metal'), B((-8, 19, -1.2), (2, 7, 2.4), '#5f6b72', 'metal'), B((-2, 5, -1.5), (4, 3, 3), '#17151a', 'metal')], 'bone_orchard')
extra('passing_bell', ['#8d9299', '#8b6e4a', '#ffd98a'], 300, [B((-1, -8, -1), (2, 22, 2), WOOD, 'wood'), B((-1.6, -10, -1.6), (3.2, 3, 3.2), IRON, 'metal'), B((-1.5, 13, -1.5), (3, 3, 3), IRON, 'metal'), B((-.8, 16, -.8), (1.6, 3, 1.6), '#4b4f57', 'metal'), B((.4, 18, -.8), (1.6, 3, 1.6), '#5f636b', 'metal'), B((-2, 21, -2), (4, 2, 4), '#8d9299', 'metal'), B((-4, 23, -4), (8, 7, 8), '#7a7f88', 'metal'), B((-5, 30, -5), (10, 4, 10), '#8d9299', 'metal'), B((-6, 34, -6), (12, 2, 12), '#a9b0b8', 'metal'), B((-1, 34, -1), (2, 4, 2), '#ffd98a', 'metal', glow=True), B((-4.4, 25, -4.4), (8.8, 1.4, 8.8), '#ffd98a', 'metal')], 'bone_orchard')
extra('ninety_first', ['#a84a34', '#3b2a22', '#ffd98a'], 260, [B((-1, -14, -1), (2, 44, 2), '#3b2a22', 'wood'), B((-1.6, 27, -1.6), (3.2, 4, 3.2), '#a84a34', 'cloth'), B((1, 27, -.7), (8, 4, 1.4), '#c96a4a', 'metal'), B((8, 25, -.7), (6, 4, 1.4), '#d99a6c', 'metal'), B((13, 22, -.6), (4, 4, 1.2), '#e8b48c', 'metal'), B((16, 18, -.5), (2, 5, 1), '#ffd9a8', 'metal'), B((-6, 26, -.8), (5, 3, 1.6), '#8a3a3f', 'metal'), *[B((3 + i * 4, 20 - i * 1.5, -1), (2, 3, 2), '#ffd98a', 'glow', glow=True) for i in range(3)], *[B((3.7 + i * 4, 23 - i * 1.5, -.3), (.6, 4, .6), '#3b2a22') for i in range(3)], B((-1.8, 6, -1.8), (3.6, 3, 3.6), '#a84a34', 'cloth')], 'bone_orchard')
extra('bad_teeth', ['#efe5c8', '#7a4526', '#c94f3d'], 200, [B((-4, -3, -4), (8, 8, 8), '#7a4526', 'skin'), B((-6, 4, -5), (12, 5, 10), '#efe5c8', 'bone'), *[B((x, 9, z), (3, 5, 3), '#fff7e2', 'bone') for x in (-6, -1.5, 3) for z in (-5, 2)], B((-5, 5, -5.6), (10, 2, 1), '#c94f3d', 'skin'), B((-3, 11, -2), (2, 5, 2), '#4a2d18', 'spots'), B((-5, -5, -5), (10, 2, 10), '#8b6e4a', 'cloth')], 'bone_orchard')
extra('sows_hat', [BONE, '#5a4030', '#ff7a3a'], 240, [B((-1, -16, -1), (2, 44, 2), '#7d6547', 'wood'), *[B((-6 + i, 14 + i * 4, -1), (12 - i * 2, 2, 2), BONE, 'bone') for i in range(4)], B((-1.6, 12, -1.6), (3.2, 18, 3.2), BONE_D, 'bone'), B((-2, 29, -1.4), (4, 5, 2.8), BONE_L, 'bone'), B((-1, 34, -1), (2, 5, 2), '#ffffff', 'bone'), B((-7, 13, -1), (2, 7, 2), BONE_L, 'bone'), B((5, 13, -1), (2, 7, 2), BONE_L, 'bone'), B((-2, 4, -1.8), (4, 4, 3.6), '#ff7a3a', 'cloth')], 'bone_orchard')
extra('pointing_finger', [BONE, '#cfa97a', MOSS], 200, [B((-3, -6, -3), (6, 12, 6), BONE_D, 'bone'), B((-4, 5, -4), (8, 3, 8), BONE_L, 'bone'), B((-3.4, 8, -3.4), (6.8, 9, 6.8), BONE, 'bone'), B((-4, 16, -4), (8, 3, 8), BONE_L, 'bone'), B((-3, 19, -3), (6, 8, 6), BONE, 'bone'), B((-2.4, 21, -4), (4.8, 7, 1.4), '#cfa97a', 'bone'), B((-1.6, 27, -1.6), (3.2, 1, 3.2), '#2a231d'), B((-1, -10, 1), (2, 6, 3), WOOD, 'wood'), B((-3.8, 9, 2), (7.6, 6, 2), MOSS, 'fur')], 'bone_orchard')
extra('growing_pain', ['#e2aa36', '#a98a63', '#c94f3d'], 600, [B((-1.6, -7, -1.4), (3.2, 7, 2.8), '#c94f3d', 'cloth'), B((-4, 0, -1.6), (8, 2, 3.2), '#8b6e4a', 'wood'), B((-2.4, 2, -.8), (4.8, 26, 1.6), '#e2aa36', 'wood'), *[B((-2.4 if i % 2 else -.6, 4 + i * 2.6, -1), (4.8 if i % 2 else 3, .7, 2), '#5a4030') for i in range(9)], B((-2, 28, -.8), (4, 2, 1.6), '#f4cf6a', 'wood'), B((-1, 30, -.8), (2, 1.4, 1.6), '#ffe9a8', 'wood'), B((2.2, 12, -1.1), (1.2, 2, 2.2), '#c94f3d')], 'bone_orchard')

extra('rib_bow', [BONE_D, BONE, '#ffd98a'], 180, [
    B((1, -5, -1.4), (3, 10, 2.8), MOSS_D, 'cloth'),
    B((-.1, -1.5, -1.8), (5, 3, 3.6), BONE_D, 'bone'),
    B((4, -1, -1), (1.5, 2, 2), '#ffd98a', 'glow', True),
    *[B((x, y if side > 0 else -y-h, -w/2), (w, h, w), col, 'bone')
      for side in (-1, 1) for x, y, h, w, col in ((.5,4,4,3.5,BONE_D), (1,7,5,2.5,BONE), (-1,11,4,2.5,BONE), (-3,14,3,2.3,BONE_L), (-6,16,2,3,BONE_D))],
    *[B((3, y, -.8), (3, 1.5, 1.6), BONE_L, 'bone') for y in (-10, -7, 5.5, 8.5)],
    *[B((-5.8, y, -1.7), (2, 1.5, 3.4), MOSS, 'cloth') for y in (-18, 16.5)],
    B((-5.5, -17, -.2), (.4, 34, .4), '#fff0c9', 'plain')
], 'bone_orchard')

# what the animal of this world gives: raw, cooked, a dish. Name, hunger, saturation, colors, picture. The dish: effect, its text, what goes into it
meat('raw_snail', 'Raw Snail', 2, 0.3, ['#cdb58a', '#8f7350'], '...33333......|..3444443.....|.344bbb443....|.34b444b43..d.|34b4bb4b43.d.d|34b4b4bb43.3.3|34b4b44443344.|344bbbb433443.|.34444443444..|.2334444444332|..22333333332.|....22222222..')
meat('baked_snail', 'Baked Snail', 6, 0.6, ['#9a5f34', '#4f2c1a'], '...33333......|..3454443.....|.344bbb433....|.34b444b33..d.|34b4bb4b33.d.d|34b4b4bb33.3.3|33b4b33332333.|333bbbb322332.|.33333332332..|.1223333332221|..11222222221.|....11111111..', of='raw_snail')
dish('snail_stew', 'Snail Stew', 10, 0.8, ['#b0703c', '#4f2c1a', '#7cb03e', '#8a5a34', '#c98a48'], '....33333.....|...3444443....|..344bbb443...|..34b444b43.3.|..34b4bb4b4343.|..34b4b4bb333..|wxVDEbb443VVxw.|xVVDDWVVVWDEVx|yxVWVVDEVVDDxy|yyxxVVDDVxxyyx|.xyyxxxxxxyyx.|..xxyyyyyyxx..|...wxxxxxxw...|....vvvvvv....',
     ('resistance', 120, 0), 'Take less damage for 2 minutes.', ['baked_snail', 'marrowfat_peas', 'farmersdelight:onion'])
