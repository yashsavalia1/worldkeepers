"""The special weapons of this world. Owner: extras."""
from wk import *  # noqa: F403
from all_extra import extra
from meats import dish, meat

DUST, CORE, IRON, IRON2, YELLOW, GREEN, SEA, NIGHT = '#cfcbc2', '#8f8d8a', '#5c6672', '#3d4550', '#e8c33b', '#5e8c4a', '#2f6c7d', '#0b0d14'
BRASS, BRASS2, PAPER, INK, WOOD, LAMP, PALE = '#c89b3c', '#8a6420', '#efe8d6', '#1d2230', '#7a5a3c', '#ffe9a8', '#e9e6de'

extra('last_cut', ['#c3ccd6', IRON2, YELLOW], 260, [
    B((-1, -8, -1), (2, 14, 2), IRON2, 'metal'), B((-1.5, -9, -1.5), (3, 2, 3), YELLOW, 'metal'), B((-5, 5, -1.5), (10, 3, 3), YELLOW, 'stripes'), B((-2.5, 8, -.8), (5, 22, 1.6), '#aab4c0', 'metal'), B((-1.5, 30, -.8), (3, 3, 1.6), '#aab4c0', 'metal'),
    *[B((2.5, 9 + i * 4, -.6), (2, 2, 1.2), '#e4eaf0', 'metal') for i in range(5)], *[B((-4.5, 11 + i * 4, -.6), (2, 2, 1.2), '#e4eaf0', 'metal') for i in range(5)], B((-.5, 9, -1), (1, 20, 2), '#8fb7ff', 'glow', True)], 'borrowed_moon')
extra('anchor_four', ['#6f7d8a', '#2f6c7d', '#8fd0dc'], 220, [
    B((-1, -10, -1), (2, 30, 2), '#8a6a42', 'wood'), B((-1.5, 18, -1.5), (3, 12, 3), '#6f7d8a', 'metal'), B((-9, 27, -1.5), (18, 3, 3), '#6f7d8a', 'metal'), B((-11, 21, -1.5), (3, 8, 3), '#5a6672', 'metal'), B((8, 21, -1.5), (3, 8, 3), '#5a6672', 'metal'), B((-12.5, 19, -1), (3, 4, 2), '#8d9aa8', 'metal'), B((9.5, 19, -1), (3, 4, 2), '#8d9aa8', 'metal'),
    B((-4, 16, -1), (8, 2, 2), '#8a6a42', 'wood'), B((-2, 26, -2.2), (4, 4, 4.4), '#8fd0dc', 'glow', True)], 'borrowed_moon')
extra('good_rod', [BRASS, WOOD, '#fff2b0'], 300, [
    B((-1, -14, -1), (2, 38, 2), WOOD, 'wood'), B((-1.5, 6, -1.5), (3, 2, 3), BRASS, 'metal'), B((-10, 23, -1), (20, 2, 2), BRASS, 'metal'), B((-11, 16, -.5), (1, 7, 1), '#c3ccd6', 'metal'), B((10, 13, -.5), (1, 10, 1), '#c3ccd6', 'metal'), B((-13, 15, -2.5), (5, 1, 5), BRASS, 'metal'), B((8, 12, -2.5), (5, 1, 5), BRASS, 'metal'), B((-2, 24, -2), (4, 5, 4), '#fff2b0', 'glow', True), B((9, 13, -1.5), (3, 2, 3), '#8fb7ff', 'glow', True)], 'borrowed_moon')
extra('stapler', [IRON, IRON2, '#ff6a3c'], 240, [
    B((-2, -8, 0), (4, 8, 3), IRON2, 'metal'), B((-2.5, -1, -3), (5, 20, 5), IRON, 'metal'), B((-2, -3, -5), (4, 20, 2), '#8d9aa8', 'metal'), B((-3, 17, -4), (6, 4, 6), IRON2, 'metal'), B((-7, 14, -2), (14, 2, 2), '#c3ccd6', 'metal'), B((-7, 16, -2), (2, 6, 2), '#c3ccd6', 'metal'), B((5, 16, -2), (2, 6, 2), '#c3ccd6', 'metal'), B((-1, 2, -5.6), (2, 10, 1), '#ff6a3c', 'glow', True)], 'borrowed_moon')
extra('weathercock', ['#c89b3c', '#8c3a2a', '#ffd25a'], 200, [
    B((-1, -14, -1), (2, 38, 2), '#5a3a26', 'wood'), B((-7, 21, -.8), (14, 1.5, 1.6), BRASS, 'metal'), B((-3, 24, -1.5), (7, 5, 3), '#c89b3c', 'metal'), B((-7, 26, -1), (5, 6, 2), '#8c3a2a', 'metal'), B((3, 28, -1), (3, 4, 2), '#c89b3c', 'metal'), B((6, 29, -.5), (3, 1.5, 1), '#ffd25a', 'glow', True), B((3, 32, -.5), (3, 2, 1), '#d03a2e', 'metal'), B((-.8, 29, -.8), (1.6, 7, 1.6), '#e8e4d8', 'metal')], 'borrowed_moon')
extra('pocket_moon', ['#d9d5cc', IRON, '#8fb7ff'], 260, [
    B((-1, -9, -1), (2, 17, 2), IRON2, 'metal'), B((-1.5, -10, -1.5), (3, 2, 3), BRASS, 'metal'), B((-.8, 8, -.8), (1.6, 3, 1.6), IRON, 'metal'), B((-.4, 11, -1), (.8, 3, 2), IRON, 'metal'), B((-.8, 14, -.8), (1.6, 3, 1.6), IRON, 'metal'), B((-5, 17, -5), (10, 10, 10), '#d9d5cc', 'stone'), B((-6, 18.5, -3.5), (12, 7, 7), '#cbc6bb', 'stone'), B((-3.5, 18.5, -6), (7, 7, 12), '#cbc6bb', 'stone'), B((-3.5, 16, -3.5), (7, 12, 7), '#cbc6bb', 'stone'), B((-1, 17, -6.3), (1, 10, 12.6), '#8fb7ff', 'glow', True)], 'borrowed_moon')

# what the animal of this world gives: raw, cooked, a dish. Name, hunger, saturation, colors, picture. The dish: effect, its text, what goes into it
meat('raw_ray', 'Raw Ray', 2, 0.3, ['#a9b4cc', '#e8aeb0'], '...........33.|.........3344.|........34454.|......334244.3|.....34424443.|....344244243.|...3442442443.|..34424424432.|.344244244332.|3442442443332.|34442444333d..|.d34443333dd..|..dd3333ddd...|....ddddd.....')
meat('grilled_ray', 'Grilled Ray', 6, 0.6, ['#dcc48e', '#a8743c'], '...........33.|.........3344.|........34454.|......33c444.3|.....34c44c43.|....34c44c443.|...34c44c44c3.|..34c44c44c32.|.34c44c44c332.|34c44c44c3332.|344c44c4333d..|.d34443333dd..|..dd3333ddd...|....ddddd.....', of='raw_ray')
dish('ray_and_potatoes', 'Ray and Potatoes', 11, 0.8, ['#dcc48e', '#a8743c', '#d9ab4c', '#cfd3d8', '#5f9a3c'], '........33....|......3344....|.....34c44....|...334c44c3...|..34c44c443...|.34c44c4433DD.|34c44c4433DEED|344444333.DEED|.d3333dDDDCDDC|xxdddxDEEDCCxx|xyyVWVDEEDyyyx|.wxxVxCDDCxxw.|..vwwwwwwwwv..|....vvvvvv....',
     ('slow_falling', 120, 0), 'Fall slowly for 2 minutes.', ['grilled_ray', 'dust_potato', 'minecraft:carrot'])
