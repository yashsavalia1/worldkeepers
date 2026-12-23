from wk import *

# Bodies of summoned helpers. The weapons call them, nothing spawns them.
_calm = dict(hits=5, hurts='light', mood='calm')

mob('helper_sprite', 'Sprite', body=[
    P('body', at=(0, 10, 0), role='bob', boxes=[B((-3, -3, -3), (6, 6, 6), '#e8e4da', 'paper'), B((-2, -1, -3.4), (4, 2, 1), '#2b2a28', 'eyes')]),
    P('wing_l', at=(3, 11, 1), parent='body', role='wing', boxes=[B((0, -2, 0), (6, 4, 1), '#cfdde8', 'paper', glow=True)]),
    P('wing_r', at=(-3, 11, 1), parent='body', role='wing', boxes=[B((-6, -2, 0), (6, 4, 1), '#cfdde8', 'paper', glow=True)]),
], move='fly', size=1.0, box=(.6, .9), voice='paper', gesture='spit', **_calm)

mob('helper_phoenix', 'Phoenix', body=[
    P('body', at=(0, 10, 0), role='body', boxes=[B((-3, -3, -5), (6, 6, 10), '#e8662a', 'feathers', glow=True), B((-2, -2, -6), (4, 4, 1), '#ffd070', 'feathers', glow=True)]),
    P('head', at=(0, 13, -5), role='head', boxes=[B((-2, 0, -4), (4, 4, 4), '#ff9a3a', 'feathers', glow=True), B((-1, 1, -6), (2, 1, 2), '#3a2418'), B((-1, 4, -3), (2, 4, 1), '#ffe2a0', glow=True)]),
    P('wing_l', at=(3, 12, 0), role='wing', boxes=[B((0, -1, -3), (12, 1, 7), '#ff7a2a', 'feathers', glow=True)]),
    P('wing_r', at=(-3, 12, 0), role='wing', boxes=[B((-12, -1, -3), (12, 1, 7), '#ff7a2a', 'feathers', glow=True)]),
    P('tail', at=(0, 10, 5), role='tail', boxes=[B((-3, 0, 0), (2, 1, 11), '#ffd070', 'feathers', glow=True), B((1, 0, 0), (2, 1, 11), '#ffb040', 'feathers', glow=True)]),
], move='fly', size=1.0, box=(.8, .9), voice='bird', gesture='spit', **_calm)

mob('helper_amble', 'Little Amble', body=quad('#9a8468', '#6f5c46', length=14, height=9, leg=8, head='cow', horns=None, tail=True, pattern='fur') + [
    P('hut', at=(0, 17, 0), role='sway', boxes=[B((-5, 0, -5), (10, 8, 10), '#b5402f', 'wood'), B((-6, 8, -6), (12, 2, 12), '#5a6470', 'stone'), B((-4, 10, -4), (8, 2, 8), '#5a6470', 'stone'), B((-2, 3, -5.4), (4, 3, 1), '#ffd890', glow=True), B((5.0, 3, -2), (.6, 3, 4), '#ffd890', glow=True), B((2, 10, 2), (2, 5, 2), '#4a4a4a', 'stone')]),
], size=1.0, box=(1.0, 1.4), voice='cow', gesture='charge', **_calm)

mob('helper_bolster', 'Bolster', body=[
    P('body', at=(0, 8, 0), role='body', boxes=[B((-4, 0, -3), (8, 12, 6), '#d8ccf0', 'cloth'), B((-4.5, 5, -3.5), (9, 2, 7), '#8f7fc0', 'cloth')]),
    P('head', at=(0, 20, 0), role='head', boxes=[B((-4, 0, -4), (8, 7, 8), '#ece6fa', 'face:sleepy'), B((-4.5, 6, -4.5), (9, 3, 9), '#5b6fae', 'cloth'), B((1, 9, -1), (3, 4, 3), '#5b6fae', 'cloth')]),
    P('arm_l', at=(5, 18, 0), role='arm', boxes=[B((-1, -9, -2), (4, 10, 4), '#d8ccf0', 'cloth')]),
    P('arm_r', at=(-5, 18, 0), role='arm', boxes=[B((-3, -9, -2), (4, 10, 4), '#d8ccf0', 'cloth')]),
    P('leg_l', at=(2, 8, 0), role='leg', boxes=[B((-2, -8, -2), (4, 8, 4), '#b8aada', 'cloth')]),
    P('leg_r', at=(-2, 8, 0), role='leg', boxes=[B((-2, -8, -2), (4, 8, 4), '#b8aada', 'cloth')]),
], size=1.0, box=(.7, 1.6), voice='cloth', gesture='bite', **_calm)

mob('helper_recruit', 'Straw Recruit', body=[
    P('body', at=(0, 11, 0), role='body', boxes=[B((-4, 0, -2.5), (8, 11, 5), '#d9b45c', 'fur'), B((-4.5, 5, -3), (9, 5, 6), '#a83a2c', 'cloth')]),
    P('head', at=(0, 22, 0), role='head', boxes=[B((-3.5, 0, -3.5), (7, 7, 7), '#e2c274', 'cloth'), B((-2, 3, -3.8), (1, 1, 1), '#2b2a28'), B((1, 3, -3.8), (1, 1, 1), '#2b2a28'), B((-5, 6, -5), (10, 1, 10), '#3a4a5c', 'metal'), B((-3, 7, -3), (6, 3, 6), '#3a4a5c', 'metal')]),
    P('arm_l', at=(5.5, 20, 0), role='arm', boxes=[B((-1.5, -10, -1.5), (3, 11, 3), '#d9b45c', 'fur')]),
    P('arm_r', at=(-5.5, 20, 0), role='arm', boxes=[B((-1.5, -10, -1.5), (3, 11, 3), '#d9b45c', 'fur'), B((-1, -10, -12), (2, 2, 14), '#7a5a38', 'wood')]),
    P('leg_l', at=(2, 11, 0), role='leg', boxes=[B((-1.5, -11, -1.5), (3, 11, 3), '#c49c48', 'fur')]),
    P('leg_r', at=(-2, 11, 0), role='leg', boxes=[B((-1.5, -11, -1.5), (3, 11, 3), '#c49c48', 'fur')]),
], size=1.0, box=(.7, 1.8), voice='wood', gesture='charge', **_calm)

mob('helper_cherub', 'Chipped Cherub', body=[
    P('body', at=(0, 8, 0), role='bob', boxes=[B((-3.5, 0, -2.5), (7, 8, 5), '#f1ece0', 'stone'), B((-4, 0, -3), (8, 3, 6), '#e8c060', 'cloth')]),
    P('head', at=(0, 16, 0), parent='body', role='head', boxes=[B((-4, 0, -4), (8, 7, 7), '#f6f1e6', 'face:calm'), B((-4.5, 6, -4), (9, 3, 8), '#e8c060', 'fur'), B((-4, 11, -4), (8, 1, 8), '#ffe08a', glow=True)]),
    P('arm_l', at=(4, 14, 0), parent='body', role='arm', boxes=[B((-.5, -6, -1.5), (3, 7, 3), '#f1ece0', 'stone')]),
    P('arm_r', at=(-4, 14, 0), parent='body', role='arm', boxes=[B((-2.5, -3, -1.5), (3, 4, 3), '#f1ece0', 'stone')]),
    P('wing_l', at=(2, 14, 3), parent='body', role='wing', boxes=[B((0, -2, 0), (9, 7, 1), '#fff6dc', 'feathers')]),
    P('wing_r', at=(-2, 14, 3), parent='body', role='wing', boxes=[B((-9, -2, 0), (9, 7, 1), '#fff6dc', 'feathers')]),
], move='fly', size=1.0, box=(.7, 1.2), voice='stone', gesture='throw', **_calm)

mob('helper_pony', 'Stone Pony', body=quad('#9aa3b8', '#6c7690', length=13, height=8, leg=9, head='horse', horns=None, tail=True, pattern='stone'),
    size=.9, box=(.9, 1.3), voice='stone', gesture='charge', **_calm)

mob('helper_totem', 'Totem', body=[
    P('body', at=(0, 0, 0), boxes=[B((-5, 0, -5), (10, 3, 10), '#8a7a66', 'stone'), B((-4, 3, -4), (8, 8, 8), '#c9b08a', 'face:calm'), B((-4.5, 11, -4.5), (9, 2, 9), '#8a7a66', 'stone')]),
    P('top', at=(0, 13, 0), role='sway', boxes=[B((-3.5, 0, -3.5), (7, 7, 7), '#c9b08a', 'face:angry'), B((-7, 2, -1), (14, 3, 2), '#a5663c', 'wood')]),
    P('gem', at=(0, 24, 0), role='spin', boxes=[B((-2, -2, -2), (4, 4, 4), '#ffffff', glow=True)]),
], move='still', size=1.0, box=(.8, 1.6), voice='stone', gesture='shell', **_calm)

# The forge gives it to whoever has kept it busy, see combat/MakersMark.java. Also the example for everybody who writes a relic.
IRON, HOT, ASH = '#4a4a55', '#ffb347', '#8a6a42'
relic('makers_mark', "The Maker's Mark", 'hammer', [IRON, HOT, ASH], skill='Guaranteed', cooldown=260,
      text='Every slam that hits makes the next one harder, ten in a row at most. A miss starts it over. Guaranteed: the stamp comes down where you look, and whoever wears it takes more from you for ten seconds and pays you back in health.',
      lore='M in a ring. Marta Hask stamps all she makes. This she made to stamp the rest.', model=[
    B((-1, -9, -1), (2, 25, 2), ASH, 'wood'), B((-1.5, -10, -1.5), (3, 2, 3), IRON, 'metal'), B((-1.4, -5, -1.4), (3, 6, 3), '#7a3a2c', 'cloth'), B((-1.5, 14, -1.5), (3, 3, 3), IRON, 'metal'),
    B((-4, 16, -3), (8, 2.4, 6), IRON, 'metal'), B((-4, 31.6, -3), (8, 2.4, 6), IRON, 'metal'), B((-9, 21, -3), (2.4, 8, 6), IRON, 'metal'), B((6.6, 21, -3), (2.4, 8, 6), IRON, 'metal'),
    *[B((x - 3.2, y - 1.2, -2.9), (6.4, 2.4, 5.8), IRON, 'metal', turn=('z', t)) for x, y, t in ((-5.9, 19.1, -45), (5.9, 19.1, 45), (-5.9, 30.9, 45), (5.9, 30.9, -45))],
    B((-7, 18, -1), (14, 14, 2), '#33333c', 'metal'),
    B((-4.6, 20, -3.4), (2, 10, 6.8), HOT, 'glow', True), B((2.6, 20, -3.4), (2, 10, 6.8), HOT, 'glow', True), B((-3.4, 25.4, -3.2), (4.4, 2, 6.4), HOT, 'glow', True, turn=('z', -45)), B((-1, 25.4, -3.1), (4.4, 2, 6.2), HOT, 'glow', True, turn=('z', 45))])

more_weapons('keeper', scythe='Hay Scythe', gauntlets='Oven Gloves', flail='Well Chain', cannon='Bird Scarer')
recipe('keeper_scythe', 1, 'iron_ingot*3', 'stick*3')
recipe('keeper_gauntlets', 1, 'iron_ingot*2', 'leather*2')
recipe('keeper_flail', 1, 'iron_ingot*3', 'chain', 'stick')
recipe('keeper_cannon', 1, 'iron_ingot*4', 'gunpowder', 'stick')
