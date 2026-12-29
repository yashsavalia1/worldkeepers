"""The special weapons of this world. Owner: extras."""
from wk import *  # noqa: F403
from all_extra import extra
from meats import dish, meat

MARBLE, MARBLE2, BRASS, BRASS2, ROPE, GREEN, SKYL, LABEL = '#dad7ce', '#c4bfb3', '#b08d4c', '#7d6230', '#7a1f2b', '#3e5a4c', '#bfd6d9', '#f4f1e8'
INK, GREY, GREY2, STRAW, CRATE, CRATE2, RED, BLUE = '#2b2a2e', '#a3a39f', '#7c7c7a', '#d9b963', '#b08a58', '#86653c', '#c8443c', '#3f68b0'

extra('do_not_touch', [BRASS, ROPE, '#ffd98a'], 280, [
    B((-1, -14, -1), (2, 42, 2), BRASS, 'metal'), B((-1.6, -4, -1.6), (3.2, 8, 3.2), ROPE, 'cloth'), B((-3, 24, -3), (6, 1.5, 6), '#d6b46e', 'metal'), B((-2, 25.5, -2), (4, 4, 4), '#ffd98a', 'glow', glow=True), B((-1, 29, -1), (2, 6, 2), '#e8d49a', 'metal'), B((-.5, 35, -.5), (1, 3, 1), '#fff4d0', 'metal'),
    B((1, 20, -1), (2, 2, 2), ROPE, 'cloth'), B((3, 16, -1), (2, 5, 2), ROPE, 'cloth'), B((4.5, 10, -1), (2, 7, 2), ROPE, 'cloth'), B((3.5, 6, -1), (2, 5, 2), ROPE, 'cloth'), B((-3.5, -16, -3.5), (7, 2, 7), '#7d6230', 'metal')], 'museum')
extra('later_than_it_was', ['#e8e0cc', '#6b4a2c', BRASS], 400, [
    B((-1, -12, -1), (2, 30, 2), '#6b4a2c', 'wood'), B((-1.5, -3, -1.5), (3, 7, 3), INK, 'cloth'), B((-8, 17, -4), (16, 14, 8), '#6b4a2c', 'wood'), B((-9, 16, -4.5), (18, 1.5, 9), BRASS, 'metal'), B((-9, 30.5, -4.5), (18, 1.5, 9), BRASS, 'metal'), B((-6, 18.5, -4.8), (12, 11, 1), '#fffbe8', 'glow', glow=True), B((-.5, 23.5, -5.3), (1, 5, .6), INK), B((-5, 23.5, -5.3), (5, 1, .6), INK),
    B((-9.5, 20, -3), (1.5, 8, 6), BRASS, 'metal'), B((8, 20, -3), (1.5, 8, 6), BRASS, 'metal'), B((-2, 32, -2), (4, 3, 4), BRASS, 'metal'), B((-1, 35, -1), (2, 2, 2), '#fffbe8', 'glow', glow=True)], 'museum')
extra('second_helping', ['#2a1d18', '#7d6230', '#ff9a2e'], 320, [
    B((-3, 0, -3), (6, 1.5, 6), '#7d6230', 'metal'), B((-1, 1.5, -1), (2, 4, 2), '#7d6230', 'metal'), B((-4, 6, -4), (8, 8, 8), '#120c0a', 'stone'), B((-5.5, 9, -5.5), (11, 2, 11), '#ff9a2e', 'glow', glow=True, turn=('z', 22.5)), B((-3, 13.5, -3), (6, 1, 6), '#ffd98a', 'glow', glow=True), B((-6.5, 8, -1), (1.5, 4, 2), '#7d6230', 'metal'), B((5, 8, -1), (1.5, 4, 2), '#7d6230', 'metal')], 'museum')
extra('one_more_cup', ['#e3a79b', '#f3d98b', '#ffe9a8'], 300, [
    B((-5, -5, -5), (10, 9, 10), '#e3a79b', 'stone'), B((-4, 4, -4), (8, 2, 8), '#f3d98b', 'metal'), B((-1, 6, -1), (2, 2, 2), '#f3d98b', 'metal'), B((5, -2, -1), (5, 2.5, 2), '#e3a79b', 'stone'), B((8.5, 0, -1), (2, 5, 2), '#e3a79b', 'stone'), B((-9, -3, -1), (4, 1.5, 2), '#f3d98b', 'metal'), B((-9, 2, -1), (4, 1.5, 2), '#f3d98b', 'metal'), B((-10, -3, -1), (1.5, 6.5, 2), '#f3d98b', 'metal'), B((-5.2, -2, -5.2), (10.4, 1.5, 10.4), '#ffe9a8', 'glow', glow=True)], 'museum')
extra('one_valley', ['#e8c33b', INK, '#fff0b8'], 300, [
    B((-1, -12, -1), (2, 24, 2), INK, 'metal'), B((-1.5, -6, -1.5), (3, 8, 3), '#e8c33b', 'cloth'), B((-.6, 12, -.6), (1.2, 6, 1.2), '#8f979c', 'metal'), B((-5, 18, -5), (10, 3, 10), '#5a8a3a', 'fur'), B((-4, 15, -4), (8, 3, 8), '#7a5636', 'stone'), B((-2, 13, -2), (4, 2, 4), '#8f979c', 'stone'), B((-3, 21, -2), (3, 3, 3), '#f4f1e8', 'stone'), B((-3.4, 24, -2.4), (3.8, 1.5, 3.8), '#b0453a', 'stone'), B((1, 21, 0), (2, 2, 2), '#fff0b8', 'glow', glow=True)], 'museum')
extra('left_umbrella', ['#2e4a6a', '#6b4a2c', '#bfd6d9'], 160, [
    B((-9, -9, -1), (18, 18, 1.5), '#2e4a6a', 'cloth'), B((-11, -4, -.8), (22, 8, 1.2), '#3b5d84', 'cloth'), B((-4, -11, -.8), (8, 22, 1.2), '#3b5d84', 'cloth'), B((-9, -1, -1.6), (18, 2, .8), '#bfd6d9', 'glow', glow=True), B((-1, -9, -1.6), (2, 18, .8), '#bfd6d9', 'glow', glow=True), B((-1.5, -1.5, -4), (3, 3, 3), '#6b4a2c', 'wood'), B((-1, -1, 0), (2, 2, 9), '#6b4a2c', 'wood')], 'museum')

# what the animal of this world gives: raw, cooked, a dish. Name, hunger, saturation, colors, picture. The dish: effect, its text, what goes into it
meat('raw_dodo', 'Raw Dodo', 3, 0.3, ['#eba596', '#f0e6d0'], '.....4443.....|...44555433...|..4455554433..|..4555544433..|.445554444332.|.445544443332.|.344444433332.|.334444333322.|..3334333322..|.dd333332222..|eed.2222222...|fee...222.....|efd...........|.d............')
meat('roast_dodo', 'Roast Dodo', 8, 0.8, ['#b5652c', '#f0e6d0'], '.....4433.....|...44554432...|..4455443332..|..4554443322..|.445543332332.|.344433443322.|.344334333221.|.333443332221.|..2333332211..|.dd233322211..|eed.2222211...|fee...211.....|efd...........|.d............', of='raw_dodo')
dish('pear_glazed_dodo', 'Pear-Glazed Dodo', 12, 0.9, ['#b5652c', '#f0e6d0', '#c9c94a', '#8a6238', '#e8a23a'], '.....443......|...445543.DD..|..4X54433.DED.|.45X443332CEED|.44433X322CEEE|..33433221CEEE|.d333222.CDEED|ee.22DD21CDDD.|fd..DEEDDCCC..|.xxDEEEEDxxxx.|xyxCDDDDCxxyxx|.wxxCCCCxxxxw.|..vwwwwwwwwv..|....vvvvvv....',
     ('haste', 120, 0), 'Dig faster for 2 minutes.', ['roast_dodo', 'winter_pear', 'late_thyme'])
