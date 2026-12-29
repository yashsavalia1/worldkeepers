"""The special weapons of this world. Owner: extras."""
from wk import *  # noqa: F403
from all_extra import extra
from meats import dish, meat

SOOT, EMBER, DAY, PALE, PIPE, RIME = '#1e1a1d', '#f26a1b', '#ffc24a', '#e9dfc9', '#4e8c7a', '#a9cfe0'
SLAG, BRASS, COAL, HOT, WOOD, IRON = '#3a3134', '#c89a4a', '#2a2427', '#ff8a2a', '#b9a88a', '#5b5a62'

extra('kettle', ['#6d5550', WOOD, HOT], 220, [B((-1, -9, -1), (2, 34, 2), WOOD, 'wood'), B((-1.5, -10, -1.5), (3, 2, 3), BRASS, 'metal'), B((-6, 22, -5), (12, 11, 10), '#6d5550', 'metal'), B((-7, 25, -6), (14, 2, 12), BRASS, 'metal'), B((-5, 33, -4), (10, 2, 8), '#4b3a3a', 'metal'), B((-1, 35, -1), (2, 2, 2), HOT, 'glow', True), B((6, 27, -1.5), (6, 3, 3), '#8a6a5a', 'metal', turn=('z', 22.5)), B((11, 30, -1), (2, 3, 2), HOT, 'glow', True), B((-6.2, 28, -2), (.6, 3, 4), EMBER, 'glow', True)], 'buried_sun')
extra('night_lantern', [BRASS, '#7a5a70', DAY], 300, [B((-1, -8, -1), (2, 18, 2), '#7a5a70', 'cloth'), B((-1.5, 10, -1.5), (3, 2, 3), BRASS, 'metal'), B((-.5, 12, -.5), (1, 5, 1), '#4b3a26', 'metal'), B((-5, 28, -5), (10, 2, 10), BRASS, 'metal'), B((-4, 19, -4), (8, 9, 8), DAY, 'glow', True), B((-5, 17, -5), (10, 2, 10), BRASS, 'metal'), B((-5, 19, -5), (1.4, 9, 1.4), BRASS, 'metal'), B((3.6, 19, -5), (1.4, 9, 1.4), BRASS, 'metal'), B((-5, 19, 3.6), (1.4, 9, 1.4), BRASS, 'metal'), B((3.6, 19, 3.6), (1.4, 9, 1.4), BRASS, 'metal'), B((-2, 30, -2), (4, 2, 4), '#4b3a26', 'metal')], 'buried_sun')
extra('last_door', ['#7a8aa0', '#4a5668', RIME], 260, [B((-7, -13, -1), (14, 26, 2), '#7a8aa0', 'wood'), B((-8, -14, -1.5), (2, 28, 3), RIME, 'glass'), B((6, -14, -1.5), (2, 28, 3), RIME, 'glass'), B((-8, 12, -1.5), (16, 3, 3), '#cfe8f2', 'glass'), B((-7, -6, -1.6), (14, 2, 1), '#4a5668', 'metal'), B((-7, 5, -1.6), (14, 2, 1), '#4a5668', 'metal'), B((3, -1, -2.6), (2, 2, 2), BRASS, 'metal'), B((-2, 7.6, -1.7), (4, 4, 1), DAY, 'glow', True), B((-6, -18, -.5), (2, 4, 1), '#dff2fa', 'glass'), B((2, -17, -.5), (2, 3, 1), '#dff2fa', 'glass')], 'buried_sun')
extra('shift_nine_drill', ['#a89a8a', '#6d5550', EMBER], 180, [B((-1, -14, -1), (2, 34, 2), '#6d5550', 'rust'), B((-3, 16, -3), (6, 6, 6), '#4b3a3a', 'metal'), B((-3.4, 18, -3.4), (6.8, 1.4, 6.8), EMBER, 'glow', True), B((-4, 22, -4), (8, 3, 8), '#8a7a6a', 'metal'), B((-3, 25, -3), (6, 3, 6), '#a89a8a', 'stripes', turn=('y', 45)), B((-2, 28, -2), (4, 3, 4), '#cfc4b4', 'metal'), B((-1, 31, -1), (2, 4, 2), '#ffffff', 'metal', turn=('y', 45)), B((-2, -15, -2), (4, 2, 4), BRASS, 'metal'), B((2, 8, -1), (4, 2, 2), BRASS, 'metal')], 'buried_sun')
extra('first_match', [WOOD, '#4a3a3a', EMBER], 360, [B((-1, -12, -1), (2, 38, 2), WOOD, 'wood'), B((-1.5, 26, -1.5), (3, 2, 3), '#7a5a40', 'wood'), B((-2.5, 28, -2.5), (5, 7, 5), '#c4573a', 'chalk'), B((-1.5, 35, -1.5), (3, 2, 3), '#a8432c', 'chalk'), B((-3.5, 34, -.5), (7, 7, 1), HOT, 'glow', True, turn=('z', 45)), B((-.5, 34, -3.5), (1, 8, 7), DAY, 'glow', True)], 'buried_sun')
extra('forty_throat', [PIPE, '#35665a', DAY], 240, [B((-3, 4, -3), (6, 22, 6), PIPE, 'metal'), B((-4, 6, -4), (8, 2, 8), BRASS, 'metal'), B((-4, 15, -4), (8, 2, 8), BRASS, 'metal'), B((-4.5, 25, -4.5), (9, 3, 9), '#35665a', 'metal'), B((-2.5, 28, -2.5), (5, 1, 5), HOT, 'glow', True), B((-1.5, -7, -1), (3, 11, 3), '#35665a', 'metal'), B((-1, 9, -5), (2, 10, 2), DAY, 'glow', True), B((3, 1, -1), (3, 5, 2), BRASS, 'metal')], 'buried_sun')

extra('icicle_knives', [PIPE, RIME, '#daffff'], 160, [
    B((-1, -5, -1), (2, 10, 2), PIPE, 'cloth'),
    B((-1.6, -6, -1.6), (3.2, 2, 3.2), BRASS, 'metal'),
    B((-4, 4, -1.5), (8, 2, 3), BRASS, 'metal'),
    *[B((x, 5, -1), (1.5, 3, 2), RIME, 'glass') for x in (-4, 2.5)],
    *[B((-2+i*.5, 6+i*3, -1+i*.2), (4-i, 4, 2-i*.4), RIME, 'glass') for i in range(4)],
    B((-.5, 5, -1.25), (1, 8, .5), '#daffff', 'glow', True),
    B((-.4, 12, -.85), (.8, 5, .5), '#ffffff', 'glow', True),
    B((-1, 3.6, -1.9), (2, 2, .6), DAY, 'glow', True)
], 'buried_sun')

# what the animal of this world gives: raw, cooked, a dish. Name, hunger, saturation, colors, picture. The dish: effect, its text, what goes into it
meat('raw_soot_hen', 'Raw Soot Hen', 2, 0.3, ['#a58790', '#e0b04a'], '..333.........|.34443.33333..|.344433444443.|..34444555443.|..344445333443|..3444533334433|..3444433344433|..3444444444332|...344444443332|...33444433332.|....333333322..|.....22..322...|.....cd...cd..|....cd...cd...')
meat('smoked_soot_hen', 'Smoked Soot Hen', 6, 0.6, ['#743a26', '#d8c8a8'], '..333.........|.34432.33332..|.344333444332.|..34444544332.|..344442222332|..3444221122332|..3434322233322|..3433333333221|...333323332221|...22333322221.|....222222211..|.....22..221...|.....cd...cd..|....cd...cd...', of='raw_soot_hen')
dish('ember_skewer', 'Ember Skewer', 10, 0.8, ['#743a26', '#a8793f', '#efe6ec', '#c9a27a', '#f58a2a'], '............e.|..........33d.|.........34X3.|.........3443.|.......DD233..|......DEEDC...|......EEDD....|....xxxDD.....|...xyyxC......|...wxyw.......|.33wwx........|3X432.........|3443..........|.d3...........|dc............',
     ('fire_resistance', 120, 0), 'No fire damage for 2 minutes.', ['smoked_soot_hen', 'farmersdelight:onion', 'brown_mushroom'])
