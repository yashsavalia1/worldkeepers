"""The special weapons of this world. Owner: extras."""
from wk import *  # noqa: F403
from all_extra import extra
from meats import dish, meat

MAR, MAR2, MAR3 = '#f3ecdd', '#e2d7c3', '#cbbda6'
APR, SKYB, LIL, LIL2 = '#f6c99a', '#bfd7e6', '#a79bb5', '#7d7190'
BRZ, BRZ2, BRZ3 = '#a97b3c', '#7e5826', '#d2a35a'
GOLD, PAPER, BLUE, INK, RED = '#e7b84a', '#efe9dc', '#2f5d8c', '#1e1a22', '#b8433a'
GLOW, PALM, NAIL = '#ffe9a8', '#eadfce', '#e8c9bd'

extra('knell', [BRZ, '#6b4a2c', '#ffd98a'], 300, [
    B((-1, -10, -1), (2, 27, 2), '#6b4a2c', 'wood'), B((-1.5, -11, -1.5), (3, 2, 3), BRZ2, 'metal'), B((-1.4, -5, -1.4), (3, 7, 3), '#c9a26a', 'cloth'), B((-9, 16, -6), (18, 2, 12), BRZ3, 'metal'), B((-8, 18, -5.5), (16, 4, 11), BRZ, 'metal'), B((-8.2, 19, -5.7), (16.4, 1, 11.4), GOLD, 'glow', glow=True),
    B((-7, 22, -5), (14, 5, 10), BRZ, 'metal'), B((-5.5, 27, -4), (11, 4, 8), BRZ2, 'metal'), B((-3, 31, -2.5), (6, 2, 5), BRZ3, 'metal'), B((-1, 33, -1), (2, 2, 2), GOLD, 'metal'), B((-2, 12.5, -2), (4, 4, 4), BRZ2, 'metal')], 'false_heaven')
extra('high_five', ['#eadfce', BRZ, '#7fae78'], 260, [
    B((-5, -4, -3.5), (10, 4, 7), BRZ, 'metal'), B((-5.4, -2, -3.9), (10.8, 1, 7.8), GOLD, 'glow', glow=True), B((-6, 0, -3), (12, 9, 6), PALM, 'skin'), B((-6, 9, -2.5), (2.6, 7, 5), PALM, 'skin'), B((-2.9, 9, -2.5), (2.6, 9, 5), PALM, 'skin'), B((.3, 9, -2.5), (2.6, 8, 5), PALM, 'skin'), B((3.4, 9, -2.5), (2.6, 6, 5), PALM, 'skin'),
    B((6, 2, -2.5), (3, 6, 5), PALM, 'skin', turn=('z', -22.5)), *[B((x, y, -2.9), (1.8, 2, .5), NAIL, 'plain') for x, y in ((-5.6, 13.6), (-2.5, 15.6), (.7, 14.6), (3.8, 12.6))], B((-4, 2, -3.5), (3, 3, 1), '#7fae78', 'fur'), B((1, 5, -3.5), (2, 2, 1), '#93c58a', 'fur'), B((2, 1, -3.4), (1.5, 1.5, 1), '#f6c2b8', 'fur')], 'false_heaven')
extra('ninth_turn', ['#8a8494', BRZ, SKYB], 280, [
    B((-1.5, -8, -1.5), (3, 38, 3), '#8a8494', 'metal'), B((-2.2, 4, -2.2), (4.4, 2, 4.4), BRZ, 'metal'), B((-2.2, 24, -2.2), (4.4, 2, 4.4), BRZ, 'metal'), B((-6, -14, -1.5), (12, 2.5, 3), BRZ, 'metal'), B((-6, -21, -1.5), (12, 2.5, 3), BRZ, 'metal'), B((-7, -20, -1.5), (2.5, 7, 3), BRZ, 'metal'), B((4.5, -20, -1.5), (2.5, 7, 3), BRZ, 'metal'), B((-1.5, -12, -1.5), (3, 5, 3), BRZ, 'metal'),
    B((1.5, 26, -1.2), (10, 4, 2.4), '#8a8494', 'metal'), B((1.5, 19, -1.2), (7, 3, 2.4), '#8a8494', 'metal'), B((9, 22, -1.2), (3, 4, 2.4), '#5b5560', 'metal'), B((11.5, 26, -1), (1, 4, 2), SKYB, 'glow', glow=True), B((8.5, 19, -1), (1, 3, 2), SKYB, 'glow', glow=True), B((1.5, 13, -1.2), (4, 3, 2.4), '#8a8494', 'metal')], 'false_heaven')
extra('absent_friends', [SKYB, GOLD, '#f2a052'], 320, [
    B((-4, -5, -4), (8, 1, 8), GOLD, 'metal'), B((-1, -4, -1), (2, 8, 2), SKYB, 'glass'), B((-1.6, -1, -1.6), (3.2, 1.6, 3.2), GOLD, 'metal'), B((-4, 4, -4), (8, 2, 8), GOLD, 'metal'), B((-5, 6, -5), (10, 7, 10), SKYB, 'glass'), B((-4.4, 6.4, -4.4), (8.8, 5, 8.8), '#f2a052', 'glow', glow=True), B((-5.4, 12.6, -5.4), (10.8, 1, 10.8), GOLD, 'metal'), B((2, 13, -1), (3, 3, 2), '#fff6e0', 'cloth')], 'false_heaven')
extra('running_stitch', [GOLD, '#fff0b8', LIL2], 240, [
    B((-1, -16, -1), (2, 44, 2), GOLD, 'metal'), B((-.6, 28, -.6), (1.2, 7, 1.2), '#fff0b8', 'metal'), B((-2.4, -20, -1), (1.4, 8, 2), GOLD, 'metal'), B((1, -20, -1), (1.4, 8, 2), GOLD, 'metal'), B((-2.4, -22, -1), (4.8, 2, 2), GOLD, 'metal'), B((-.5, -17, -3), (1, 1, 6), '#ffe08a', 'glow', glow=True), B((-1.6, -4, -1.6), (3.2, 8, 3.2), LIL2, 'cloth'), B((1.2, 6, -.5), (1, 14, 1), '#ffe08a', 'glow', glow=True), B((-2.2, 10, -.5), (1, 12, 1), '#ffe08a', 'glow', glow=True), B((-2.2, 22, -1.6), (4.4, 1, 3.2), '#ffe08a', 'glow', glow=True)], 'false_heaven')
extra('not_yet', [MAR, GOLD, '#8fd0f0'], 50, [
    B((-1.2, -5, -1.2), (2.4, 10, 2.4), '#6b4a2c', 'cloth'), B((-1, 5, -1), (3, 7, 2), MAR, 'stone', turn=('z', -22.5)), B((2, 11, -1), (3, 8, 2), MAR, 'stone', turn=('z', -22.5)), B((-1, -12, -1), (3, 7, 2), MAR, 'stone', turn=('z', 22.5)), B((2, -19, -1), (3, 8, 2), MAR, 'stone', turn=('z', 22.5)),
    B((4, 18, -1.5), (4, 3, 3), GOLD, 'metal'), B((4, -21, -1.5), (4, 3, 3), GOLD, 'metal'), B((7, -19, -.3), (.6, 38, .6), '#8fd0f0', 'glow', glow=True), B((-4, 3, -.8), (4, 2, 1.6), '#ffffff', 'feathers'), B((-7, 5, -.6), (6, 2, 1.2), '#ffffff', 'feathers'), B((-4, -5, -.8), (4, 2, 1.6), '#ffffff', 'feathers'), B((-7, -7, -.6), (6, 2, 1.2), '#ffffff', 'feathers')], 'false_heaven')
extra('four_all', ['#fbf1dc', '#b8433a', GOLD], 260, [
    B((-3.5, -4, -3.5), (7, 9, 7), '#6b4a2c', 'wood'), B((-1.2, -10, 1), (2.4, 7, 2.4), '#6b4a2c', 'wood'), B((-4.5, 5, -4.5), (9, 12, 9), '#b8433a', 'metal'), B((-5, 8, -5), (10, 1.5, 10), GOLD, 'metal'), B((-5, 13, -5), (10, 1.5, 10), GOLD, 'metal'), B((-5.5, 17, -5.5), (11, 3, 11), GOLD, 'metal'), B((-3.5, 18.4, -3.5), (7, 3, 7), '#fbf1dc', 'cloth'), B((-3, 6, -10), (6, 6, 6), '#fbf1dc', 'cloth'), B((-3.4, 8.5, -10.4), (6.8, 1, 6.8), GOLD, 'metal'), B((4.5, 6, -1), (4, 2, 2), GOLD, 'metal'), B((7, 6, -1), (2, 5, 2), GOLD, 'metal')], 'false_heaven')

# what the animal of this world gives: raw, cooked, a dish. Name, hunger, saturation, colors, picture. The dish: effect, its text, what goes into it
meat('raw_still_lamb', 'Raw Still Lamb', 2, 0.3, ['#d9646a', '#f4efe4'], '..e..e..e..e..|..f..f..f..f..|..e..e..e..e..|..e..e..e..e..|.3d.3d.3d.3d..|.344344344343.|34454454454433|34554554554432|34444444444332|dd44dddd44dddc|.dddddddddddc.|..cccccccccc..')
meat('roast_still_lamb', 'Roast Still Lamb', 7, 0.8, ['#9c5c34', '#f4efe4'], '..e..e..e..e..|..f..f..f..f..|..e..e..e..e..|..e..e..e..e..|.3d.3d.3d.3d..|.343343343342.|34434434434332|34534534533322|33433433433322|23323323323221|.222222222221.|..1111111111..', of='raw_still_lamb')
dish('sky_berry_lamb', 'Sky Berry Lamb', 11, 0.8, ['#9c5c34', '#f4efe4', '#5a8ad8', '#cfd3d8', '#c8402f'], '..e..e..e.....|..f..f..f.....|..e..e..e.....|.3d.3d.3d..DE.|.343343343.DDC|34434434432.C.|345345345DE...|334334332DDCDE|233233DE2.CXDD|xxxxxxDDCxWXWx|xyDEyyyCyyyWyx|.wDDCxxxxxxxw.|..vwwwwwwwwv..|....vvvvvv....',
     ('regeneration', 60, 0), 'Heals slowly for 1 minute.', ['roast_still_lamb', 'waitfruit', 'farmersdelight:tomato'])
