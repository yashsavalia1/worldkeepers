"""The special weapons of this world. Owner: extras."""
from wk import *  # noqa: F403
from all_extra import extra
from meats import dish, meat
from workshop_builds import PINE, CHALK, BLUE, MOSS, IRON, FORGE, PAPER, LINE, INK, BRASS, COPPER, DARK, wire, TAG, EYES, nearly

extra('tagalong', ['#44484f', '#8a8f96', FORGE], 170, [B((-1, -6, -1), (2, 16, 2), DARK, 'wood'), B((-1.5, 9, -1.5), (3, 3, 3), BRASS, 'metal'), *[B((-.8 + (i % 2) * .4, 12 + i * 2.4, -.8 + ((i + 1) % 2) * .4), (1.6, 2, 1.6), '#8a8f96', 'metal') for i in range(5)], B((-4, 24, -3), (8, 3, 6), '#33363b', 'metal'), B((-2.4, 27, -2), (4.8, 3, 4), '#33363b', 'metal'), B((-6, 30, -4), (14, 5, 8), '#44484f', 'metal'), B((8, 31, -2), (4, 3, 4), '#44484f', 'metal'), B((-6, 34.6, -4), (14, .6, 8), FORGE, 'glow', True), B((-1, 23, -3.4), (3, 4, .6), CHALK, 'letters')], 'workshop')
extra('oven_door', ['#a4553a', COPPER, '#ffa03c'], 200, [B((-9, 0, -1), (18, 22, 3), '#a4553a', 'metal'), B((-10, -1, -2), (20, 2, 5), COPPER, 'metal'), B((-10, 21, -2), (20, 2, 5), COPPER, 'metal'), B((-10, 0, -2), (2, 22, 5), COPPER, 'metal'), B((8, 0, -2), (2, 22, 5), COPPER, 'metal'), B((-5, 9, -2.4), (10, 7, 2), '#ffa03c', 'glow', True), *[B((x, 9, -3), (1, 7, 1), IRON, 'metal') for x in (-3, 0, 3)], B((6, 4, -4), (1.6, 8, 2), BRASS, 'metal'), B((-6, 3, -2.4), (9, 4, 1), CHALK, 'letters'), B((-1, 6, 2), (2, 8, 2), DARK, 'wood')], 'workshop')
extra('other_down', [BRASS, CHALK, '#5a86b0'], 220, [B((-1, -14, -1), (2, 38, 2), PINE, 'wood'), B((-1.6, -4, -1.6), (3.2, 5, 3.2), '#5a86b0', 'cloth'), B((-2, 24, -2), (4, 2, 4), BRASS, 'metal'), B((-3, 26, -3), (6, 5, 6), BRASS, 'metal'), B((-2, 31, -2), (4, 5, 4), BRASS, 'metal'), B((-1, 36, -1), (2, 5, 2), CHALK, 'metal'), B((-.4, 26, 3), (.8, .8, 6), CHALK, 'plain'), B((-.4, 26, 8.4), (.8, 12, .8), CHALK, 'plain'), B((-1.4, 38, 7.4), (2.8, 3, 2.8), '#c94a3e', 'metal')], 'workshop')
extra('winding_keys', [BRASS, '#c94a3e', '#ffe39a'], 150, [B((-1, -4, -1), (2, 9, 2), '#c94a3e', 'cloth'), B((-2, 5, -2), (4, 2, 4), BRASS, 'metal'), B((-1, 7, -1), (2, 11, 2), BRASS, 'metal'), B((-7, 18, -1), (6, 10, 2), BRASS, 'metal'), B((1, 18, -1), (6, 10, 2), BRASS, 'metal'), B((-5.4, 20, -1.4), (3, 6, 2.8), '#5a3a16', 'plain'), B((2.4, 20, -1.4), (3, 6, 2.8), '#5a3a16', 'plain'), B((-1, 18, -1), (2, 12, 2), '#ffe39a', 'glow', True), B((1, 8, -.6), (3, 1.4, 1.2), BRASS, 'metal'), B((1, 11, -.6), (4, 1.4, 1.2), BRASS, 'metal')], 'workshop')
extra('house_brush', [PINE, '#5a86b0', '#c94a3e', '#f3d36a'], 190, [B((-1.5, -8, -1.5), (3, 26, 3), PINE, 'wood'), B((-1.6, -9, -1.6), (3.2, 2, 3.2), '#c94a3e', 'plain'), B((-6, 18, -2), (12, 4, 4), DARK, 'wood'), B((-7, 22, -2.4), (14, 4, 4.8), '#b8c0c8', 'metal'), B((-7, 26, -2), (14, 10, 4), '#efe3cc', 'fur'), B((-7, 32, -2.2), (5, 6, 4.4), '#5a86b0', 'glow', True), B((-2, 32, -2.2), (5, 5, 4.4), '#c94a3e', 'glow', True), B((3, 31, -2.2), (4, 6, 4.4), '#f3d36a', 'glow', True), B((-5, 28, -2.4), (2, 4, 1), '#5a86b0', 'plain')], 'workshop')
extra('exactly_one_ruler', ['#e8cd9b', INK, '#c94a3e'], 130, [B((-1.6, -7, -1), (3.2, 7, 2), '#c94a3e', 'cloth'), B((-3, 0, -1.4), (6, 2, 2.8), BRASS, 'metal'), B((-2.2, 2, -.6), (4.4, 34, 1.2), '#e8cd9b', 'wood'), B((1.8, 2, -.8), (.8, 34, 1.6), BRASS, 'metal'), *[B((-2.4, 4 + 3 * i, -.8), (2.6 if i % 2 else 1.6, .7, 1.6), INK, 'plain') for i in range(10)], B((-1.2, 36, -.6), (2.6, 1.4, 1.2), '#c94a3e', 'plain')], 'workshop')

extra('glue_stick', [PINE, BRASS, '#ffcb56'], 220, [
    B((-1, -7, -1), (2, 26, 2), PINE, 'wood'),
    B((-1.4, -4, -1.4), (2.8, 8, 2.8), BLUE, 'cloth'),
    *[B((-1.7, y, -1.7), (3.4, 1, 3.4), BRASS, 'metal') for y in (-6, 4, 15)],
    B((-3, 17, -3), (6, 10, 6), COPPER, 'metal'),
    B((-3.6, 19, -3.6), (7.2, 6, 7.2), BLUE, 'cloth'),
    B((-1.5, 20, -3.8), (3, 4, .4), CHALK, 'letters'),
    B((-4, 26, -4), (8, 2, 8), BRASS, 'metal'),
    B((-3, 28, -3), (6, 5, 6), '#ffcb56', 'glow', True),
    B((-2, 33, -2), (4, 1, 4), '#fff2ac', 'glow', True),
    *[B((x, 28-h, z), (1.4, h+2, 1.4), '#ffcb56', 'glow', True) for x, z, h in ((-2,-4,6), (3,1,4), (-4,-1,2))]
], 'workshop')

# what the animal of this world gives: raw, cooked, a dish. Name, hunger, saturation, colors, picture. The dish: effect, its text, what goes into it
meat('live_dough', 'Live Dough', 2, 0.3, ['#ecd9ac', '#4a3424'], '.....4444.....|...44555544...|..4455555543..|.445555555443.|.455555555443.|.455a5555a443.|4455a5555a4433|44555555554433|34455555544433|33444444444332|.333444433332.|..2333333322..|...33....33...|...22....22...')
meat('warm_bun', 'Warm Bun', 6, 0.6, ['#cf8f40', '#f0dcae'], '.....444433...|...4445544333.|..44555444433.|.4455544443333|.4455444443332|44454444433332|44444444333332|34444433333322|33443333333322|dddeededdeddcd|.33333333332..|..2222222222..', of='live_dough')
dish('stuffed_bun', 'Stuffed Bun', 9, 0.8, ['#cf8f40', '#f0dcae', '#5f9a3c', '#c8402f'], '.....444433...|...4445544333.|..44555444433.|.4455544443333|44454444433332|34444433333322|dedeededdedede|DECDEEDCDECDED|.xCDDCxxCDDCxy|wxxwxxywxxwxxw|dedeededdedede|.3333333333332|..33333333322.|...22222222...',
     ('jump_boost', 120, 0), 'Jump higher for 2 minutes.', ['warm_bun', 'ladder_beans', 'farmersdelight:tomato'])
