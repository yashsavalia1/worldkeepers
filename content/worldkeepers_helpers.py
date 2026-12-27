import math
from model import shade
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

# --- the pets, one for each catalyst -------------------------------------------------------------------------------------
# Twice as fine as other bodies (size .5). Parts called blink are closed eyes, extra:grown3 and extra:grown5 come with the level of the weapon.
def R(o, s, color, pattern='plain', c=1, glow=False):
    """A box with rounded edges, made of three."""
    (x, y, z), (w, h, d) = o, s
    return [B((x, y + c, z + c), (w, h - 2 * c, d - 2 * c), color, pattern, glow), B((x + c, y, z + c), (w - 2 * c, h, d - 2 * c), color, pattern, glow), B((x + c, y + c, z), (w - 2 * c, h - 2 * c, d), color, pattern, glow)]


def eyes(x, y, z, w=3, h=4, iris='#2a1c18', lid='#c0c0c0', white=None):
    """Two big eyes on the front z, their middle x away from the nose, with a spark, and the lids for blinking."""
    look, lids = [], []
    for s in (1, -1):
        a = s * x - w / 2
        if white: look.append(B((a - .7, y - .5, z - .3), (w + 1.4, h + 1, .5), white))
        look += [B((a, y, z - .6), (w, h, .6), iris), B((a + (w - 1.5 if s < 0 else w - 1.5), y + h - 1.7, z - .8), (1.2, 1.2, .3), '#ffffff', glow=True)]
        lids.append(B((a - .3, y - .3, z - 1), (w + .6, h + .6, .5), lid))
    return look, lids


def pet(id, name, body, move='walk', box=(.6, .9), voice='wood', gesture='bite', size=.5):
    mob(id, name, body=[p for p in body if p], move=move, size=size, box=box, voice=voice, gesture=gesture, **_calm)


def pair(name, at, boxes, parent=None, role=None, rot=(0, 0, 0)):
    """The same part left and right. boxes: written for the left."""
    x, y, z = at
    flip = [b | dict(o=[-b['o'][0] - b['s'][0], *b['o'][1:]]) for b in boxes]
    return [P(name + '_l', (x, y, z), boxes, parent, rot, role), P(name + '_r', (-x, y, z), flip, parent, (rot[0], -rot[1], -rot[2]), role)]


# 1 Lantern Owl
_o, _l = eyes(3.4, 4.2, -6.2, 3.4, 3.8, '#2a1c10', '#a47a4c', '#ffc45a')
pet('pet_firstmark', 'Lantern Owl', [
    P('body', (0, 12, 0), [*R((-6, -5, -5), (12, 13, 11), '#8a6238', 'feathers', 1.5), B((-4, -4, -5.6), (8, 10, 2), '#efe2c2', 'feathers')], role='body'),
    P('head', (0, 19, 0), [*R((-7, 0, -6), (14, 11, 12), '#9a7044', 'feathers', 1.5), B((-6, 2.4, -6.3), (5.6, 7.4, 1), '#efe2c2', 'feathers'), B((.4, 2.4, -6.3), (5.6, 7.4, 1), '#efe2c2', 'feathers'), B((-1, 2, -8), (2, 3, 2), '#e09a34'), *_o], role='head'),
    P('blink', (0, 19, 0), _l, 'head'),
    *pair('tuft', (4.5, 29, -2), [B((-1.5, 0, -1), (4, 3, 3), '#6f4b2a', 'feathers'), B((.7, 2.4, -.5), (2, 3, 2), '#6f4b2a', 'feathers')], 'head', 'ear'),
    *pair('wing', (5.6, 18, 0), [B((0, -4, -4), (7, 5, 8), '#7a5430', 'feathers'), B((1, -5.5, -3), (5, 2, 9), '#c2a070', 'feathers')], 'body', 'wing'),
    *pair('tip', (12, 18, 0), [B((0, -3.4, -3), (6, 4, 8), '#6b4726', 'feathers'), B((5, -2.6, -1), (3, 2.6, 6), '#c2a070', 'feathers')], 'wing_l', 'wing')[:1],
    P('tip_r', (-12, 18, 0), [B((-6, -3.4, -3), (6, 4, 8), '#6b4726', 'feathers'), B((-8, -2.6, -1), (3, 2.6, 6), '#c2a070', 'feathers')], 'wing_r', role='wing'),
    P('tail', (0, 9, 5), [B((-4, -2, 0), (8, 2, 7), '#7a5430', 'feathers'), B((-2.5, -2.5, 5), (5, 2, 4), '#c2a070', 'feathers')], 'body', (20, 0, 0), 'tail'),
    *pair('foot', (2.6, 7, -1), [B((-1.2, -2, -2.5), (2.4, 2.5, 3.5), '#e09a34')], 'body'),
    P('lamp', (0, 6, -1.6), [B((-.5, -2, -.5), (1, 3, 1), '#4a4038', 'metal'), B((-3, -3.5, -3), (6, 1.6, 6), '#b98a45', 'metal'), B((-2, -8.5, -2), (4, 5, 4), '#ffcf6a', 'glow', True), B((-2.6, -8.6, -2.6), (1, 5.4, 1), '#b98a45', 'metal'), B((1.6, -8.6, -2.6), (1, 5.4, 1), '#b98a45', 'metal'), B((-3, -10, -3), (6, 1.6, 6), '#b98a45', 'metal')], 'body', role='sway'),
    P('scarf', (0, 18, 0), [B((-6, -.5, -5.8), (12, 2.4, 11.6), '#a83a2c', 'cloth'), B((2, -6, -6.6), (3, 6, 1), '#a83a2c', 'cloth')], 'body', role='extra:grown3'),
    P('hat', (0, 29.5, 0), [B((-5, 0, -5), (10, 1.2, 10), '#33506e', 'cloth'), B((-3.4, 1, -3.4), (6.8, 4.5, 6.8), '#33506e', 'cloth'), B((-1.2, 1.6, -4), (2.4, 2.4, 1), '#ffd97a', 'glow', True)], 'head', role='extra:grown5'),
], move='fly', voice='bird')

# 2 Wind-up Bear
_o, _l = eyes(3.2, 5, -6.2, 2.4, 3, '#1f1614', '#a86c34')
pet('pet_museum', 'Wind-up Bear', [
    P('body', (0, 6, 0), [*R((-6, 0, -4.5), (12, 11, 9.5), '#3e5a4c', 'cloth', 1.3), B((-1.7, 1.5, -5), (3.4, 9, 1), '#efe0bd', 'cloth'), B((-6.3, 1.2, -4.8), (12.6, 1.8, 10.1), '#7a1f2b', 'cloth')], role='body'),
    P('dial', (0, 11, -5.2), [B((-3, -2, -.6), (6, 4, 1), '#c89a4a', 'metal'), B((-2, -3, -.6), (4, 6, 1), '#c89a4a', 'metal'), B((-2, -2, -1), (4, 4, .6), '#fff0b8', 'glow', True), B((-.4, -.4, -1.2), (.8, 2, .3), '#3a2a20'), B((-.4, -.4, -1.2), (1.8, .8, .3), '#3a2a20')], 'body'),
    P('head', (0, 17, 0), [*R((-7, 0, -6), (14, 11, 11), '#b87a3e', 'fur', 1.5), *R((-3.2, 1, -8.4), (6.4, 5, 4), '#ecd3a2', 'fur', .8), B((-1.4, 4.1, -9), (2.8, 1.8, 1), '#33211c'), B((-.3, 2, -8.7), (.6, 2, .4), '#7a4c30'), *_o], role='head'),
    P('blink', (0, 17, 0), _l, 'head'),
    *pair('ear', (5.2, 26.4, -.6), [B((-2.4, -1, -1.2), (5, 4.6, 2.6), '#b87a3e', 'fur'), B((-1.2, 0, -1.6), (2.6, 2.4, 1), '#e2a988')], 'head', 'ear'),
    *pair('arm', (6, 15.6, 0), [B((-.4, -6, -2), (4, 7.6, 4.2), '#3e5a4c', 'cloth'), B((-.2, -9, -2.2), (4, 3.6, 4.6), '#b87a3e', 'fur')], 'body', 'arm'),
    *pair('leg', (3.2, 7, 0), [B((-2.4, -5, -2.4), (5, 6, 5), '#b87a3e', 'fur'), B((-2.6, -7, -4), (5.4, 2.6, 7), '#9c6330', 'fur')], role='leg'),
    P('key', (0, 12, 5), [B((-.8, -.8, 0), (1.6, 1.6, 4), '#d9b45a', 'metal')], 'body'),
    P('bow', (0, 12, 9), [B((-7, -3, -.7), (5.4, 6, 1.4), '#f0c458', 'metal'), B((1.6, -3, -.7), (5.4, 6, 1.4), '#f0c458', 'metal'), B((-1.6, -1, -.6), (3.2, 2, 1.4), '#f0c458', 'metal')], 'body', role='spin'),
    P('cap', (0, 27.4, 0), [B((-4.4, 0, -4), (8.8, 3.6, 8), '#7a1f2b', 'cloth'), B((-4.6, .2, -7), (9.2, 1, 4), '#2b2a28'), B((-1.3, 1, -4.6), (2.6, 2.4, 1), '#ffe08a', 'glow', True)], 'head', role='extra:grown3'),
    P('honours', (0, 16, 0), [B((4.4, .2, -3), (5, 1.4, 6), '#f0c458', 'metal'), B((-9.4, .2, -3), (5, 1.4, 6), '#f0c458', 'metal'), B((-5, -7, 5), (10, 6, .8), '#7a1f2b', 'cloth')], 'body', role='extra:grown5'),
    P('gears', (0, 34, 0), [], 'head', role='extra:grown5'),
    P('gear', (0, 34, 0), [B((-4, -.5, -1.3), (8, 1, 2.6), '#ffe08a', 'glow', True), B((-1.3, -.5, -4), (2.6, 1, 8), '#ffe08a', 'glow', True)], 'gears', role='spin'),
], box=(.6, .9))

# 3 Bench Hound
_o, _l = eyes(2.7, 4.4, -5.2, 2.2, 3, '#22252c', '#d0a468')
pet('pet_workshop', 'Bench Hound', [
    P('body', (0, 6, 0), [B((-4, 0, -11), (8, 8, 22), '#cf9f62', 'wood'), B((-3, -.8, -10), (6, 9.6, 20), '#b98548', 'wood'), B((-4.6, 1.4, -3.5), (9.2, 5, 9), '#e2bd84', 'wood'), B((-5.4, 3.2, .2), (10.8, 1.5, 1.6), '#c89a4a', 'metal'), B((-4.3, 1, -8), (8.6, .8, 3), '#6fb4ff', 'glow', True), B((-4.3, 5.6, 7), (8.6, .8, 3), '#6fb4ff', 'glow', True)], role='body'),
    P('rule', (0, 14.6, 0), [B((-1.6, 0, -9.5), (3.2, .9, 19), '#f0cf58', 'stripes')], 'body'),
    P('head', (0, 13, -10), [*R((-4.6, 0, -5), (9.2, 9, 8), '#d8ab6c', 'wood', 1), *R((-2.4, .3, -11), (4.8, 4.4, 7), '#ecc994', 'wood', .7), B((-1.4, 3.2, -11.8), (2.8, 2.2, 1.6), '#2b2a2d'), *_o], role='head'),
    P('blink', (0, 13, -10), _l, 'head'),
    *pair('ear', (4.4, 20.6, -10.6), [B((0, -7.6, -2), (1.6, 8, 4.6), '#4b6f94', 'cloth'), B((.2, -9, -1.2), (1.6, 2, 3), '#3d5c7c', 'cloth')], 'head', 'ear', (0, 0, 12)),
    P('collar', (0, 13, -8.6), [B((-4, -1, -1), (8, 2, 3), '#c2553f', 'cloth'), B((-1, -3.2, -1.8), (2, 2.4, 1), '#c5d0d9', 'metal')], 'body'),
    *pair('leg_f', (3.2, 6.4, -7.6), [B((-1.5, -4.5, -1.5), (3, 5, 3), '#b98548', 'wood'), B((-1.9, -6.4, -2.7), (3.8, 2.4, 4.4), '#8a6238', 'wood')], role='leg'),
    *pair('leg_b', (3.2, 6.4, 7.6), [B((-1.5, -4.5, -1.5), (3, 5, 3), '#b98548', 'wood'), B((-1.9, -6.4, -2.7), (3.8, 2.4, 4.4), '#8a6238', 'wood')], role='leg'),
    P('tail', (0, 12.6, 10.5), [B((-1, -1, 0), (2, 2, 2), '#e58f8f'), B((-1.1, -1.1, 2), (2.2, 2.2, 1.4), '#c5d0d9', 'metal'), B((-1, -1, 3.4), (2, 2, 7), '#f0b93a', 'wood'), B((-.7, -.7, 10.4), (1.4, 1.4, 1.6), '#efd6a8'), B((-.35, -.35, 12), (.7, .7, 1.2), '#2b2a2d')], 'body', (-42, 0, 0), 'tail'),
    P('box', (0, 14.6, 3), [B((-4.6, 0, -3.5), (9.2, 4, 7), '#4b6f94', 'wood'), B((-3, 3, -2), (1.2, 6, 1.2), '#8a6238', 'wood'), B((-3.3, 8.6, -2.3), (1.8, 2.4, 1.8), '#c2553f', 'fur'), B((-.4, 3, 0), (1.2, 5, 1.2), '#c5d0d9', 'metal'), B((2, 3, -1.6), (1.2, 6.8, 1.2), '#f0b93a', 'wood')], 'body', role='extra:grown3'),
    P('plan', (0, 24, -10), [B((-4.9, -2.8, -4), (9.8, 1.5, 6), '#2f65ad', 'cloth')], 'head', role='extra:grown5'),
    P('shaft', (0, 22.4, -10.6), [B((-.6, 0, -.6), (1.2, 3, 1.2), '#c89a4a', 'metal')], 'plan'),
    P('blades', (0, 25.4, -10.6), [B((-6, 0, -1.1), (5.4, .8, 2.2), '#8fd0ff', 'glow', True), B((.6, 0, -1.1), (5.4, .8, 2.2), '#8fd0ff', 'glow', True), B((-1, -.2, -1), (2, 1.2, 2), '#c2553f')], 'plan', role='spin'),
], box=(.7, .8))

# 4 Ember Newt
_o, _l = eyes(4.6, 4, -5.6, 2.6, 3, '#1a0f10', '#5a383e', '#ffd070')
pet('pet_buried_sun', 'Ember Newt', [
    P('body', (0, 5, 1), [*R((-5.5, -2, -7), (11, 8, 14), '#6b444a', 'spots', 1.5), B((-4, -2.5, -6.4), (8, 2, 12.8), '#ffb040', 'glow', True), B((-5.8, 1.4, -3), (11.6, 1.6, 2), '#ff8a3a', 'glow', True), B((-5.8, .4, 2), (11.6, 1.6, 2), '#ff8a3a', 'glow', True), B((-1, 5.6, -5), (2, 2, 3), '#f26a1b', 'glow', True), B((-1, 5.6, -.6), (2, 2.4, 3), '#f26a1b', 'glow', True), B((-1, 5.6, 3.6), (2, 1.8, 2.4), '#f26a1b', 'glow', True)], role='body'),
    P('head', (0, 6, -6), [*R((-7, -1.4, -6), (14, 9, 8.4), '#7a4d52', 'spots', 1.5), B((-5, -1.8, -5.6), (10, 2, 7), '#ffc868', 'skin'), B((-2.4, .8, -6.4), (4.8, .8, .8), '#2a1719'), B((-1.8, 3.2, -6.3), (.8, .8, .6), '#2a1719'), B((1, 3.2, -6.3), (.8, .8, .6), '#2a1719'), *_o], role='head'),
    P('blink', (0, 6, -6), _l, 'head'),
    *pair('frill_a', (6.4, 13, -5), [B((0, 0, -.7), (6, 1.6, 1.4), '#f26a1b', 'glow', True), B((4.6, 1, -.7), (2, 3, 1.4), '#ffc24a', 'glow', True)], 'head', 'ear', (0, 0, -30)),
    *pair('frill_b', (6.8, 10.6, -5), [B((0, 0, -.7), (7, 1.6, 1.4), '#e0541a', 'glow', True), B((6, .8, -.7), (2, 2.4, 1.4), '#ffc24a', 'glow', True)], 'head', 'ear'),
    *pair('frill_c', (6.4, 8, -5), [B((0, -1, -.7), (5.4, 1.6, 1.4), '#c8431a', 'glow', True)], 'head', 'ear', (0, 0, 25)),
    *pair('leg_f', (5, 5, -3.6), [B((-.6, -3.4, -1.4), (3.2, 4, 3), '#5a383e', 'spots'), B((-.8, -5, -3), (4, 1.8, 4.6), '#3a2528')], role='leg'),
    *pair('leg_b', (5, 5, 5.4), [B((-.6, -3.4, -1.4), (3.2, 4, 3), '#5a383e', 'spots'), B((-.8, -5, -3), (4, 1.8, 4.6), '#3a2528')], role='leg'),
    P('tail', (0, 7, 7.4), [B((-2.8, -2.6, 0), (5.6, 5.4, 7), '#6b444a', 'spots')], 'body', (-22, 0, 0), 'tail'),
    P('tail_b', (0, 9, 14), [B((-1.8, -1.6, -.4), (3.6, 3.6, 7), '#6b444a', 'spots')], 'tail', (-30, 0, 0), 'tail'),
    P('flame', (0, 12, 20.6), [B((-2.6, -1.6, -1), (5.2, 5, 5), '#f26a1b', 'glow', True), B((-1.6, 2.4, 0), (3.2, 4, 3.2), '#ffc24a', 'glow', True), B((-.7, 6, .8), (1.4, 2.4, 1.4), '#fff0b0', 'glow', True)], 'tail_b', (52, 0, 0), 'bob'),
    P('collar', (0, 7, -4.6), [B((-5.9, -3.2, 0), (11.8, 9.6, 2), '#c89a4a', 'metal'), B((-1.4, -4.6, -.6), (2.8, 2.8, 2), '#fff0b0', 'glow', True)], 'body', role='extra:grown3'),
    P('crown', (0, 13.4, -7), [B((-4.6, 0, -3.4), (9.2, 1.6, 6.8), '#c89a4a', 'metal'), B((-.9, 1.4, -3.6), (1.8, 5, 1.2), '#ffe08a', 'glow', True), B((-4.4, 1.4, -3.4), (1.6, 3.4, 1.2), '#ffc24a', 'glow', True), B((2.8, 1.4, -3.4), (1.6, 3.4, 1.2), '#ffc24a', 'glow', True)], 'head', role='extra:grown5'),
], box=(.7, .7), voice='slime', size=.6)

# 5 Little Walker
_o, _l = eyes(3.5, 3.4, -5.2, 2.2, 3, '#2a1c14', '#c9a06a')
pet('pet_last_migration', 'Little Walker', [
    P('body', (0, 12, 0), [*R((-6, -1, -8), (12, 8, 16), '#b98b4e', 'fur', 1.3), B((-6.4, -3, -6), (12.8, 3.6, 12), '#94693a', 'fur')], role='body'),
    P('head', (0, 16, -8), [*R((-5, -1.6, -5), (10, 9, 7), '#dcb478', 'fur', 1.2), B((-5.4, 5.8, -5.5), (10.8, 2.6, 6), '#7a5229', 'fur'), *_o], role='head'),
    P('blink', (0, 16, -8), _l, 'head'),
    P('trunk', (0, 17, -13), [B((-1.7, -4.6, -2.4), (3.4, 6, 3.2), '#dcb478', 'fur'), B((-1.4, -7.4, -3.6), (2.8, 3.4, 3), '#f0d2a4', 'skin')], 'head', role='sway'),
    *pair('ear', (4.8, 20.4, -8.6), [B((0, -5, -.8), (4.6, 6, 1.6), '#a87c44', 'fur'), B((.8, -4.2, -1.1), (2.8, 4, .8), '#e0a98a')], 'head', 'ear', (0, 0, 14)),
    *[q for n, z in (('f', -5), ('b', 5.4)) for q in pair('leg_' + n, (4, 12.4, z), [B((-1.6, -10, -1.6), (3.2, 10.6, 3.2), '#a87c44', 'fur'), B((-2.2, -12.4, -2.6), (4.4, 3.4, 4.6), '#5f4024', 'fur'), B((-2, -7, -2), (4, 1.6, 4), '#a8442f', 'cloth')], role='leg')],
    P('rug', (0, 19, 0), [B((-6.7, -4.4, -4.6), (13.4, 5, 9.6), '#a8442f', 'stripes')], 'body'),
    P('hut', (0, 19.4, .2), [*R((-5, 0, -4.8), (10, 7, 9.6), '#ede0c4', 'cloth', 1.2), B((-5.3, 1.8, -5.1), (10.6, 1.4, 10.2), '#a8442f', 'cloth'), B((-6, 6.4, -5.8), (12, 2, 11.6), '#b5402f', 'cloth'), B((-4, 8.2, -3.8), (8, 2, 7.6), '#a8442f', 'cloth'), B((-2, 10, -1.8), (4, 1.6, 3.6), '#8f3626', 'cloth'), B((-1.6, .4, -5.5), (3.2, 4.6, 1), '#ffd27a', 'glow', True), B((4.6, 2.9, -1.4), (1, 2.8, 2.8), '#ffd27a', 'glow', True), B((-5.6, 2.9, -1.4), (1, 2.8, 2.8), '#ffd27a', 'glow', True), B((2, 9, 1), (1.6, 5, 1.6), '#4a4a4a', 'metal')], 'body', role='sway'),
    P('tail', (0, 17, 8), [B((-.8, -7, -.4), (1.6, 7.4, 1.6), '#a87c44', 'fur'), B((-1.4, -9.4, -1), (2.8, 3, 2.8), '#5a3c22', 'fur')], 'body', (14, 0, 0), 'tail'),
    P('lamps', (0, 26, -6), [B((-.5, 1, -4), (1, 1, 5), '#5a3c22', 'wood'), B((-1.5, -3, -4.8), (3, 4, 3), '#ffc24a', 'glow', True), B((-6.6, -5, 2.6), (1.4, 3, 1.4), '#ffc24a', 'glow', True), B((5.2, -5, 2.6), (1.4, 3, 1.4), '#ffc24a', 'glow', True)], 'hut', role='extra:grown3'),
    P('mast', (0, 30.6, 0), [B((-.5, 0, -.5), (1, 9, 1), '#6e4c2a', 'wood'), B((.4, 4.6, -.3), (6.4, 4, .6), '#f2c14e', 'cloth'), B((-1, 8.6, -1), (2, 2, 2), '#fff0b0', 'glow', True)], 'hut', role='extra:grown5'),
], box=(.8, 1.1), voice='cow', gesture='charge')

# 6 Counting Sheep
_o, _l = eyes(2.7, 1.8, -4.6, 2.6, 3, '#2c2a48', '#6a628c')
pet('pet_sleeping_kingdom', 'Counting Sheep', [
    P('body', (0, 12, 1), [*R((-8, -5, -6), (16, 11, 14), '#f3eee2', 'fur', 2.2), *R((-6, 3, -4), (12, 6, 10), '#fbf8f0', 'fur', 1.6), B((-9, -2.6, -3), (18, 6, 8), '#e4dcea', 'fur'), B((-5, -6, -4), (10, 2, 10), '#d6cbe2', 'fur')], role='body'),
    P('head', (0, 13, -7), [*R((-4.4, -2, -4.4), (8.8, 9, 7), '#7d749f', 'fur', 1.1), B((-2.6, -2.2, -5.6), (5.2, 3.6, 3), '#a49bc2', 'skin'), B((-1.1, .1, -6), (2.2, 1, .8), '#3d3859'), B((-4.2, 5.4, -4.8), (8.4, 3.4, 6), '#fbf8f0', 'fur'), *_o, B((-4.3, 3.6, -5.5), (3.3, 1.5, .9), '#6a628c', 'fur'), B((1, 3.6, -5.5), (3.3, 1.5, .9), '#6a628c', 'fur')], role='head'),
    P('blink', (0, 13, -7), _l, 'head'),
    *pair('ear', (4.2, 17.4, -7), [B((0, -1.8, -1.2), (5, 2.6, 2.4), '#7d749f', 'fur'), B((.8, -2, -1.4), (3.4, 1, 1.4), '#e0b0c4')], 'head', 'ear', (0, 0, 20)),
    P('cap', (0, 21, -7), [B((-3.9, -.6, -3.8), (7.8, 1.8, 7), '#f3d98b', 'cloth'), B((-3.2, 1, -3.1), (6.4, 2.6, 5.6), '#56719f', 'cloth')], 'head', (0, 0, -6)),
    P('cap_b', (1.2, 24.2, -7), [B((-2, 0, -2.2), (5, 2.4, 4.4), '#56719f', 'cloth'), B((1.4, 1.4, -1.5), (4.6, 2, 3), '#6482b4', 'cloth')], 'cap', role='sway'),
    P('star', (7, 26.4, -7), [B((-1.2, -4, -.8), (2.4, 5, 1.6), '#ffe28a', 'glow', True), B((-2.6, -2.7, -.8), (5.2, 2.4, 1.6), '#ffe28a', 'glow', True)], 'cap_b', role='sway'),
    *[q for n, z in (('f', -3), ('b', 5)) for q in pair('leg_' + n, (4, 7.6, z), [B((-1.4, -5, -1.4), (2.8, 5.6, 2.8), '#7d749f', 'fur'), B((-1.6, -6.4, -1.8), (3.2, 1.8, 3.4), '#4a4568')], role='leg')],
    P('tail', (0, 14, 8.6), [B((-2, -2, 0), (4, 4, 3), '#fbf8f0', 'fur')], 'body', role='tail'),
    P('quilt', (0, 15, 1), [B((-9.4, -3, -2), (18.8, 6.6, 7), '#b7a3cf', 'cloth'), B((-6.6, 3, -2.3), (13.2, 3.4, 7.6), '#b7a3cf', 'cloth'), B((-9.7, -3.4, -2.3), (19.4, 1.4, 7.6), '#f3d98b', 'cloth')], 'body', role='extra:grown3'),
    P('dream', (0, 14, 1), [], 'body', role='extra:grown5'),
    P('stars', (0, 14, 1), [B((13, -1, -1), (2, 2, 2), '#ffe28a', 'glow', True), B((-15, 1, -1), (2, 2, 2), '#ffe28a', 'glow', True), B((-1, 0, 13), (2, 2, 2), '#c0d0ff', 'glow', True), B((-1, 2, -15), (2, 2, 2), '#c0d0ff', 'glow', True)], 'dream', role='spin'),
], move='float', box=(.7, .9), voice='cloth')

# 7 Blossom Fawn
_o, _l = eyes(2.6, 3.4, -4.7, 2.4, 3, '#33241c', '#efe6d0')
_rib = [B((-3.4, 0, z), (6.8, 7, 1.3), '#e6dcc3', 'bone') for z in (-4.6, -1.8, 1)]
_twig = [B((-.8, 0, -.8), (1.6, 6, 1.6), '#d8caa4', 'bone'), B((.4, 4.6, -.7), (4, 1.4, 1.4), '#d8caa4', 'bone'), B((3.2, 5.6, -.7), (1.4, 5, 1.4), '#d8caa4', 'bone'), B((-1.8, 5.6, -1.6), (3, 3, 3), '#ffa07a', 'glow', True), B((2.6, 9.8, -1.3), (2.6, 2.6, 2.6), '#ffc9a0', 'glow', True)]
pet('pet_bone_orchard', 'Blossom Fawn', [
    P('body', (0, 13, 0), [B((-1.4, 6, -7.5), (2.8, 2.4, 15), '#efe6d0', 'bone'), *_rib, B((-2.4, .8, -3.6), (4.8, 5, 6), '#ffb060', 'glow', True), *R((-3.6, 1, 3.4), (7.2, 7, 5), '#e6dcc3', 'bone', 1), B((-3.8, 6.4, -5.4), (7.6, 2.4, 8), '#6e7f3a', 'fur'), B((-4, 3.6, -3.4), (1, 3.4, 3), '#7f9244', 'fur'), B((3, 4.4, -.6), (1, 3, 3.4), '#7f9244', 'fur')], role='body'),
    P('neck', (0, 19, -6), [B((-1.6, -1, -2.4), (3.2, 8, 3.4), '#e6dcc3', 'bone'), B((-2, -1.4, -2.8), (4, 3.4, 4.2), '#6e7f3a', 'fur')], 'body', (-16, 0, 0)),
    P('head', (0, 25, -8), [*R((-4, -1, -4), (8, 8, 7), '#f2ead6', 'bone', 1), B((-2.2, -1.2, -8), (4.4, 4.2, 5), '#efe6d0', 'bone'), B((-1.3, 1.6, -8.6), (2.6, 1.6, 1), '#5a4334'), *_o], role='head'),
    P('blink', (0, 25, -8), _l, 'head'),
    *pair('ear', (3.8, 29.6, -7), [B((0, -1, -.7), (5, 2.6, 1.4), '#c2b592', 'bone'), B((.6, -.6, -1), (3.4, 1.6, .6), '#e0a98a')], 'head', 'ear', (0, 0, -14)),
    *pair('horn', (2, 31.6, -7), _twig, 'head', rot=(8, 0, -14)),
    *[q for n, z in (('f', -5.4), ('b', 5.6)) for q in pair('leg_' + n, (2.6, 14.6, z), [B((-1.2, -6.4, -1.3), (2.4, 7, 2.6), '#e6dcc3', 'bone'), B((-.9, -12.4, -.9), (1.8, 6.6, 1.8), '#d8caa4', 'bone'), B((-1.3, -14.6, -1.8), (2.6, 2.6, 3.2), '#6b5846')], role='leg')],
    P('tail', (0, 20, 8), [B((-1.4, -1.4, 0), (2.8, 2.8, 3.6), '#6e7f3a', 'fur'), B((-.9, -.4, 3), (1.8, 1.8, 1.8), '#ffa07a', 'glow', True)], 'body', (-25, 0, 0), 'tail'),
    P('wreath', (0, 20, -7.4), [B((-3, -1.6, -2.6), (6, 2.4, 5.6), '#7f9244', 'fur'), B((-1.4, -2.4, -3.8), (2.8, 2.8, 1.4), '#ffa07a', 'glow', True), B((-4, -1.6, -1), (1.4, 2, 2), '#ffc9a0', 'glow', True), B((2.6, -1.6, -1), (1.4, 2, 2), '#ffc9a0', 'glow', True)], 'neck', role='extra:grown3'),
    P('garden', (0, 21.4, 2), [B((-3, 0, -3), (6, 1.6, 6), '#7f9244', 'fur'), B((-2.4, 1.4, -2), (2.4, 3, 2.4), '#ffa07a', 'glow', True), B((.6, 1.4, .4), (2.4, 4, 2.4), '#ffe0b0', 'glow', True)], 'body', role='extra:grown5'),
], box=(.6, 1.1), voice='bone', gesture='charge')

# 8 Moon Calf
pet('pet_borrowed_moon', 'Moon Calf', [
    P('body', (0, 11, 0), [*R((-8, -5, -10), (16, 12, 18), '#4f6c9c', 'spots', 2), B((-6.6, -5.8, -10.5), (13.2, 5, 17), '#eef1f8'), B((-8.3, -4.4, -8), (16.6, 2.4, 13), '#dfe5f0'), B((-6.6, -.8, -10.7), (13.2, .8, 1), '#2c3d60'), B((-8.3, -.8, -8), (16.6, .8, 3), '#2c3d60'), B((-8.4, .2, -4.4), (16.8, 1.4, 2), '#e8a0b0'), B((-6.6, -1.6, 7), (13.2, 7, 4), '#4f6c9c', 'spots')], role='body'),
    *[P(f'eye_{n}', (s * 8, 13.6, -6), [B((-.5, -1.8, -1.7), (1, 3.8, 3.4), '#1b2036'), B((-.7, .5, -1.4), (1.4, 1.2, 1.2), '#ffffff', glow=True)], 'body') for n, s in (('l', 1), ('r', -1))],
    P('blink', (0, 13.6, -6), [B((-8.8, -2, -2), (17.6, 4.2, 4), '#45608c')], 'body'),
    P('moon', (0, 13.4, -10.2), [B((-3, -.4, -.6), (2.2, 5, 1), '#fff2c0', 'glow', True), B((-1.6, 3.4, -.6), (4, 1.8, 1), '#fff2c0', 'glow', True), B((-1.6, -1.2, -.6), (4, 1.8, 1), '#fff2c0', 'glow', True)], 'body'),
    *pair('wing', (7.4, 8, -3), [B((0, -1, -2.4), (7, 1.8, 6), '#45608c', 'spots'), B((6, -.8, -.6), (4, 1.4, 4.6), '#3d567f')], 'body', 'wing', (0, 0, 10)),
    P('tail', (0, 12, 10), [B((-4.4, -3.4, 0), (8.8, 6, 6), '#4f6c9c', 'spots')], 'body', (-14, 0, 0), 'tail'),
    P('tail_b', (0, 12, 15.6), [B((-2.4, -2, 0), (4.8, 3.6, 5), '#45608c', 'spots')], 'tail', (-14, 0, 0), 'tail'),
    P('fluke', (0, 12.4, 20), [B((0, -.7, -1), (7, 1.6, 4.6), '#4f6c9c', 'spots'), B((-7, -.7, -1), (7, 1.6, 4.6), '#4f6c9c', 'spots'), B((5, -.6, 1.4), (4, 1.4, 4.4), '#3d567f'), B((-9, -.6, 1.4), (4, 1.4, 4.4), '#3d567f')], 'tail_b', (8, 0, 0), 'tail'),
    P('patch', (3.6, 18.1, -1), [B((-2.6, -.4, -3), (5.6, .8, 6), '#f4f1e8', 'paper'), B((-3.3, 0, -2), (1.4, .8, .7), '#b9c4cf', 'metal'), B((-3.3, 0, 1.2), (1.4, .8, .7), '#b9c4cf', 'metal')], 'body'),
    P('fin', (0, 18, 4), [B((-.9, -1, -1.6), (1.8, 3.4, 4), '#3d567f')], 'body', (-14, 0, 0)),
    P('spout', (0, 18, -5), [B((-.8, 0, -.8), (1.6, 4.4, 1.6), '#a8d0ff', 'glow', True), B((-3, 4, -.8), (6, 1.4, 1.6), '#c8e2ff', 'glow', True), B((-3.8, 2.6, -.8), (1.2, 2, 1.6), '#c8e2ff', 'glow', True), B((2.6, 2.6, -.8), (1.2, 2, 1.6), '#c8e2ff', 'glow', True)], 'body', role='extra:grown3'),
    P('sky', (0, 12, 0), [], 'body', role='extra:grown5'),
    P('orbit', (0, 14, 0), [B((14, -1.6, -1.6), (3.4, 3.4, 3.4), '#fff2c0', 'glow', True), B((-15.6, 0, -1), (2, 2, 2), '#c8e2ff', 'glow', True), B((-1, 1, 15), (2, 2, 2), '#ffffff', 'glow', True), B((-1, -1, -17), (2, 2, 2), '#c8e2ff', 'glow', True)], 'sky', role='spin'),
], move='float', box=(.8, .8), voice='cloth', gesture='charge', size=.58)

# 9 Field Hedgehog
_o, _l = eyes(2.9, 3, -5.2, 2.4, 3, '#1f1b1c', '#d9b48a')
_row = lambda n, y, z, r, w, c, tip: P(n, (0, y, z), [q for x in w for q in (B((x - .9, 0, -.9), (1.8, 5.4, 1.8), c, 'fur'), B((x - .6, 5, -.6), (1.2, 2, 1.2), tip, 'glow', True))], 'body', (r, 0, 0))
pet('pet_seventh_expedition', 'Field Hedgehog', [
    P('body', (0, 4, 1), [*R((-6.5, -1, -6), (13, 11, 14), '#4a4448', 'fur', 2), B((-5, -1.6, -6), (10, 3, 13), '#d9b48a', 'fur')], role='body'),
    _row('quill_a', 12.6, -1, 12, (-4, 0, 4), '#3a3438', '#ff9a4a'), _row('quill_b', 13, 3, 30, (-5, -1.8, 1.8, 5), '#4a4448', '#e8762c'),
    _row('quill_c', 11.4, 6.4, 54, (-4, 0, 4), '#3a3438', '#ff9a4a'), _row('quill_d', 7, 7.6, 80, (-5, 0, 5), '#4a4448', '#e8762c'),
    P('head', (0, 6.6, -4.6), [*R((-5, -2, -5), (10, 9, 6), '#e2bf94', 'fur', 1.2), B((-2.2, -1.4, -7.4), (4.4, 4, 3.4), '#f0d6b0', 'fur'), B((-1.2, .9, -9), (2.4, 2.2, 2.2), '#2b2022'), *_o], role='head'),
    P('blink', (0, 6.6, -4.6), _l, 'head'),
    P('helmet', (0, 12.6, -5), [B((-5.4, -.4, -5.2), (10.8, 1.2, 8), '#8d9aa4', 'metal'), B((-4.6, .6, -4.4), (9.2, 3, 7), '#a9b6c0', 'metal'), B((-3, 3.4, -3), (6, 1.4, 4.6), '#c3ced6', 'metal'), B((-1.2, .8, -5), (2.4, 2.4, 1), '#e8762c')], 'head'),
    *pair('ear', (4.6, 11.4, -5), [B((0, -1.4, -.6), (2.4, 2.8, 1.4), '#c79a6c')], 'head', 'ear'),
    P('scarf', (0, 6, -3.4), [B((-5.6, -2, -1), (11.2, 2.4, 3), '#8fb1c9', 'cloth'), B((3, -4.6, -2), (2.4, 4, 1), '#8fb1c9', 'cloth')], 'body'),
    *[q for n, z in (('f', -3), ('b', 5.6)) for q in pair('leg_' + n, (3.6, 3.6, z), [B((-1.6, -3.6, -2.4), (3.2, 4, 4.2), '#c79a6c', 'fur')], role='leg')],
    P('drum', (6.6, 8, 2), [B((0, -3.4, -3.4), (3.4, 6.8, 6.8), '#a33b2e', 'wood'), B((3, -2.8, -2.8), (1, 5.6, 5.6), '#f4ead0', 'skin'), B((-.2, -3.8, -3.8), (1, 7.6, 7.6), '#c3ced6', 'metal')], 'body', role='extra:grown3'),
    P('banner', (-3, 13, 3), [B((-.5, 0, -.5), (1, 15, 1), '#7a5a38', 'wood'), B((-.3, 8, .4), (.6, 6.4, 8), '#e8762c', 'cloth'), B((-.5, 10, 2.4), (1, 2.6, 2.6), '#fff0c0', 'glow', True), B((-1, 14.6, -1), (2, 2, 2), '#ffb060', 'glow', True)], 'body', role='extra:grown5'),
], box=(.6, .7), voice='growl', gesture='charge')

# 10 Halo Cub
_o, _l = eyes(2.8, 4, -5.2, 2.5, 3.2, '#27324c', '#efe6d4')
pet('pet_false_heaven', 'Halo Cub', [
    P('body', (0, 9, 1), [*R((-4.6, -2, -5), (9.2, 8.4, 13), '#f6f0e2', 'stone', 1.2), B((-3.4, -2.5, -4), (6.8, 2, 10), '#fffaf0', 'fur'), B((-4.9, 2.6, 2), (9.8, .8, 4), '#e7b84a', 'metal')], role='body'),
    P('mane', (0, 14, -4.6), [*R((-7, -5, -2), (14, 13, 5), '#e7b84a', 'feathers', 1.6), B((-5.4, -6, -3), (10.8, 3, 4), '#d49a34', 'feathers')], 'body', role='bob'),
    P('head', (0, 11.6, -7), [*R((-5, -1, -5), (10, 10, 7), '#fbf6ea', 'fur', 1.2), *R((-2.6, -.6, -7.2), (5.2, 4.2, 3.4), '#ffffff', 'fur', .7), B((-1.2, 2.6, -7.8), (2.4, 1.4, 1), '#c9786a'), B((-3, 7.8, -5.4), (6, 2.6, 4), '#e7b84a', 'feathers'), *_o], role='head'),
    P('blink', (0, 11.6, -7), _l, 'head'),
    *pair('ear', (4.4, 20, -6), [B((-1.6, -.6, -1), (4, 3.6, 2), '#f6f0e2', 'fur'), B((-.8, 0, -1.3), (2.2, 2, .6), '#e6a898')], 'head', 'ear'),
    P('halo', (0, 25.4, -6), [B((-4.6, 0, -4.8), (9.2, 1, 1.4), '#ffe27a', 'glow', True), B((-4.6, 0, 3.4), (9.2, 1, 1.4), '#ffe27a', 'glow', True), B((-5.4, 0, -4), (1.4, 1, 8), '#ffe27a', 'glow', True), B((4, 0, -4), (1.4, 1, 8), '#ffe27a', 'glow', True)], 'head', role='bob'),
    *pair('wing', (4, 14.6, 1), [B((0, -1.2, -2.6), (7, 2.4, 3.4), '#fffaf0', 'feathers'), B((.6, -1, .4), (7, 1.6, 6), '#e6eef6', 'feathers')], 'body', 'wing', (0, 0, -20)),
    P('tip_l', (11, 14.6, 1), [B((0, -1, -2.2), (6, 2, 3), '#fffaf0', 'feathers'), B((0, -.8, .4), (5, 1.4, 7), '#bfd7e6', 'feathers')], 'wing_l', (0, 0, -14), 'wing'),
    P('tip_r', (-11, 14.6, 1), [B((-6, -1, -2.2), (6, 2, 3), '#fffaf0', 'feathers'), B((-5, -.8, .4), (5, 1.4, 7), '#bfd7e6', 'feathers')], 'wing_r', (0, 0, 14), 'wing'),
    *[q for n, z in (('f', -2.6), ('b', 6.4)) for q in pair('leg_' + n, (2.8, 8, z), [B((-1.6, -5, -1.6), (3.2, 5.6, 3.4), '#f6f0e2', 'stone'), B((-2, -7, -2.8), (4, 2.6, 5), '#fffaf0', 'fur')], role='leg')],
    P('tail', (0, 13, 8.6), [B((-.8, -.8, 0), (1.6, 1.6, 8), '#f6f0e2', 'fur'), B((-1.9, -1.7, 7), (3.8, 3.8, 4.4), '#e7b84a', 'feathers')], 'body', (-38, 0, 0), 'tail'),
    P('sash', (0, 9, -5), [B((-5.4, -2.4, -2.8), (10.8, 2, 4), '#4f7fb0', 'cloth'), B((-1.4, -4.4, -3.6), (2.8, 3.2, 1.4), '#ffe27a', 'glow', True)], 'body', role='extra:grown3'),
    P('rays', (0, 25.4, -6), [B((-.8, 0, 4.6), (1.6, 6, 1), '#ffe27a', 'glow', True), B((-5.6, 0, 4.6), (1.4, 4, 1), '#ffd050', 'glow', True), B((4.2, 0, 4.6), (1.4, 4, 1), '#ffd050', 'glow', True)], 'head', role='extra:grown5'),
], move='fly', box=(.7, .9), voice='stone')

# 11 Royal Goose
pet('pet_empty_throne', 'Royal Goose', [
    P('body', (0, 10, 1), [*R((-5.6, -4, -6), (11.2, 10, 13), '#fbf8f0', 'feathers', 1.6), B((-4, -4.6, -5), (8, 2, 10), '#e6e0d2', 'feathers'), B((-3, 2.4, 6), (6, 3.4, 4), '#efe9dc', 'feathers')], role='body'),
    P('neck', (0, 13, -4), [B((-2.4, -1, -2.6), (4.8, 6, 5), '#fbf8f0', 'feathers'), B((-2, 4.6, -2.4), (4, 9, 4), '#fbf8f0', 'feathers')], 'body', (-8, 0, 0), 'sway'),
    P('head', (0, 25.6, -5.4), [*R((-3.8, -.6, -4.6), (7.6, 7, 8), '#ffffff', 'feathers', 1), B((-2, .2, -8.6), (4, 2.6, 5), '#f09a30'), B((-2.3, -.6, -9.2), (4.6, 1.4, 5), '#d97a20')], 'neck', role='head'),
    *[P(f'eye_{n}', (s * 3.8, 29.2, -7.6), [B((-.4, -1.2, -1.2), (.8, 2.6, 2.4), '#241a26'), B((-.6, .2, -1), (1.2, 1, 1), '#ffffff', glow=True)], 'head') for n, s in (('l', 1), ('r', -1))],
    P('blink', (0, 29.2, -7.6), [B((-4.5, -1.6, -1.6), (9, 3.2, 3.2), '#e6e0d2')], 'head'),
    P('crown', (0, 31.6, -6), [B((-3.4, 0, -3.4), (6.8, 1.8, 6.8), '#e0b84a', 'metal'), B((-3.4, 1.6, -3.4), (1.6, 2.2, 1.6), '#f0cc62', 'metal'), B((1.8, 1.6, -3.4), (1.6, 2.2, 1.6), '#f0cc62', 'metal'), B((-3.4, 1.6, 1.8), (1.6, 2.2, 1.6), '#f0cc62', 'metal'), B((1.8, 1.6, 1.8), (1.6, 2.2, 1.6), '#f0cc62', 'metal'), B((-1, .2, -4), (2, 3, 1.4), '#ff5a78', 'glow', True)], 'head', (0, 0, 7)),
    P('cape', (0, 14, 2), [B((-6.2, -4, -3.4), (12.4, 6.6, 11), '#7a2338', 'cloth'), B((-6.6, -5.2, -3.6), (13.2, 1.6, 11.8), '#f4f1e8', 'spots'), B((-5, -6, 7), (10, 7, 1.6), '#7a2338', 'cloth')], 'body'),
    P('ruff', (0, 15.6, -3.6), [B((-4.4, -1.4, -3.6), (8.8, 2.8, 7.4), '#f4f1e8', 'spots'), B((-1.3, -3, -4.6), (2.6, 2.6, 1.4), '#ffd26a', 'glow', True)], 'body'),
    *pair('wing', (6, 14, 0), [B((0, -6, -3), (1.6, 7, 9), '#efe9dc', 'feathers'), B((.2, -5, 5), (1.4, 4, 4), '#d8d0be', 'feathers')], 'body', 'wing'),
    *pair('leg', (2.8, 7, 1), [B((-.9, -6, -.9), (1.8, 6.4, 1.8), '#e08a28'), B((-2, -7, -4), (4, 1.2, 5.6), '#f09a30')], role='leg'),
    P('stick', (7.8, 11, -3), [B((-.5, -8, -.5), (1, 17, 1), '#e0b84a', 'metal'), B((-1.5, 8.6, -1.5), (3, 3, 3), '#ff5a78', 'glow', True), B((-1.9, 7.6, -1.9), (3.8, 1.2, 3.8), '#f0cc62', 'metal')], 'body', role='extra:grown3'),
    P('fan', (0, 14, 9), [q for x, h, r in ((-9, 9, 0), (-4.7, 13, 0), (-1.3, 15, 0), (2.1, 13, 0), (6.4, 9, 0)) for q in (B((x, 0, -.4), (2.6, h, .8), '#4f8a6c', 'feathers'), B((x, h - .4, -.7), (2.6, 2.6, 1.4), '#ffd26a', 'glow', True))], 'body', (20, 0, 0), 'extra:grown5'),
], box=(.6, 1.1), voice='bird')

# --- what the Summoner's skills call: folded paper and blue pencil ---------------------------------------------------------
PAPER, FOLD, PENCIL, SKETCH = '#f4eedf', '#dccfb4', '#3f74ab', '#6fb4ff'


def hound(paper=PAPER, fold=FOLD, line=PENCIL, light=SKETCH, scarf='#c2553f', howl=0):
    o, l = eyes(3.3, 5, -10.8, 2.8, 3.8, '#22252c', fold)
    return [
        P('body', (0, 10, 0), [*R((-7, 0, -11), (14, 11.6, 22), paper, 'paper', 1.5), B((-7.4, 3.4, -9.6), (14.8, 1, 19.4), line, 'chalk'), B((-1.2, 11.2, -10), (2.4, 1.2, 20), light, 'glow', True), B((-5.4, -.8, -9), (10.8, 2, 18), fold, 'paper')], role='body'),
        P('chest', (0, 13, -10), [B((-5, -3, -2.4), (10, 9, 4), paper, 'paper'), B((-3, -5, -1.6), (6, 4, 3.4), fold, 'paper')], 'body'),
        P('scarf', (0, 19, -10.4), [B((-6.4, -1.6, -2.4), (12.8, 3, 5.6), scarf, 'cloth'), B((-3.4, -5, -3.4), (6.8, 4, 1.4), scarf, 'cloth'), B((-1.7, -7.4, -3.2), (3.4, 3, 1.2), scarf, 'cloth')], 'body'),
        P('head', (0, 19, -10), [*R((-7, -1, -10.4), (14, 12.4, 11.6), paper, 'paper', 1.4), *R((-3.6, -1.6, -16.4), (7.2, 6, 7), fold, 'paper', 1), B((-1.8, 2.8, -17.4), (3.6, 2.6, 2), '#2b2a28'), B((-.4, -.6, -16.8), (.8, 3.4, .6), line), B((3, 9.4, -10.8), (4.2, 1.4, 5), light, 'glow', True), *o], role='head', rot=(howl, 0, 0)),
        P('blink', (0, 19, -10), l, 'head'),
        *pair('ear', (5, 29.4, -13), [B((-2, -1, -1.2), (5, 5, 2.6), paper, 'paper'), B((-.8, 3.6, -1), (3.6, 3, 2.2), line, 'paper'), B((-1, -.4, -1.7), (3, 3.6, .8), line, 'chalk')], 'head', 'ear', (0, 0, 12)),
        *[q for n, z in (('f', -7.6), ('b', 7.6)) for q in pair('leg_' + n, (4.8, 11, z), [B((-2.2, -7, -2.4), (4.4, 8, 5), paper, 'paper'), B((-2.6, -11, -3.8), (5.2, 4.4, 6.6), line, 'paper')], role='leg')],
        P('tail', (0, 19.6, 10), [B((-1.8, -1.6, 0), (3.6, 3.6, 7), paper, 'paper')], 'body', (-34, 0, 0), 'tail'),
        P('tail_b', (0, 19.6, 16.6), [B((-2.4, -2.2, -.4), (4.8, 4.8, 5), paper, 'paper'), B((-1.6, -1.4, 4.4), (3.2, 3.2, 3), light, 'glow', True)], 'tail', (-26, 0, 0), 'tail')]


pet('call_creature', 'Paper Hound', hound(), box=(.8, .9), voice='paper')
pet('call_echo', 'Echo', hound('#cfe4ff', '#9cc4f2', '#4f8fd6', '#ffffff', '#f2b950', 34), box=(.8, .9), voice='paper')

_o, _l = eyes(4, 4.6, -10.8, 3.6, 4.6, '#22252c', FOLD)
pet('call_small', 'Paper Pup', [
    P('body', (0, 8, 1), [*R((-6, 0, -8), (12, 10, 17), PAPER, 'paper', 1.5), B((-6.4, 5, -1), (12.8, 5.4, 6), PENCIL, 'paper'), B((-4.6, -.8, -6.6), (9.2, 2, 14), FOLD, 'paper')], role='body'),
    P('collar', (0, 16, -6.6), [B((-5.4, -2.2, -1.6), (10.8, 2.4, 4), '#6e9e55', 'cloth'), B((-1.4, -5, -2.6), (2.8, 3, 1.6), '#ffd97a', 'glow', True)], 'body'),
    P('head', (0, 15.4, -7), [*R((-8.4, -1, -10.4), (16.8, 14, 13), PAPER, 'paper', 2), B((-8.7, 3.6, -9), (7, 7.6, 8), PENCIL, 'paper'), *R((-3.6, -1, -14), (7.2, 5.4, 5), FOLD, 'paper', 1), B((-1.6, 2.6, -14.9), (3.2, 2.2, 2), '#2b2a28'), B((-1.2, -2.6, -14.2), (2.4, 2.6, 1), '#e88a8a'), *_o], role='head'),
    P('blink', (0, 15.4, -7), _l, 'head'),
    P('ear_l', (6.8, 27, -10), [B((-1, -7.4, -2), (3, 8.4, 5), PAPER, 'paper'), B((-.8, -9.6, -1.4), (2.6, 3, 4), SKETCH, 'glow', True)], 'head', (0, 0, 16), 'ear'),
    P('ear_r', (-6.8, 27, -10), [B((-3, -1, -2), (4.4, 7, 3), PENCIL, 'paper'), B((-2.4, 5.4, -1.6), (3, 2.6, 2.2), SKETCH, 'glow', True)], 'head', (0, 0, -14), 'ear'),
    *[q for n, z in (('f', -4.6), ('b', 6.6)) for q in pair('leg_' + n, (4, 8.6, z), [B((-2, -5, -2), (4, 5.6, 4.4), PAPER, 'paper'), B((-2.4, -8.6, -3.4), (4.8, 4, 6), FOLD, 'paper')], role='leg')],
    P('tail', (0, 16, 9), [B((-1.5, -1.4, 0), (3, 3, 5), PAPER, 'paper'), B((-1.1, -1, 4.6), (2.2, 2.2, 3), PENCIL, 'paper')], 'body', (-46, 0, 0), 'tail'),
], box=(.8, .9), voice='paper')

_o, _l = eyes(2.6, 2, -4.8, 2, 2.4, '#22252c', FOLD)
pet('call_bird', 'Paper Swallow', [
    P('body', (0, 12, 0), [B((-3, 0, -7), (6, 5, 12), PAPER, 'paper'), B((-2, -1, -6), (4, 7, 10), PAPER, 'paper'), B((-2.4, -1.4, -5), (4.8, 1.4, 9), '#c2553f', 'paper'), B((-.6, 5.8, -5), (1.2, 1, 11), SKETCH, 'glow', True)], role='body'),
    P('head', (0, 14, -7), [*R((-3.4, -1.4, -4.4), (6.8, 6.4, 6), PENCIL, 'paper', .9), B((-2.4, -1.6, -4.7), (4.8, 2.8, 5), '#c2553f', 'paper'), B((-1, .4, -8.4), (2, 1.6, 4.4), '#f0b93a'), *_o], role='head'),
    P('blink', (0, 14, -7), _l, 'head'),
    *pair('wing', (2.6, 16, -1), [B((0, -.6, -4), (9, 1.2, 9), PAPER, 'paper'), B((0, -.9, -4.8), (9, 1.6, 2), PENCIL, 'paper'), B((1, .3, 0), (7, .6, .8), SKETCH, 'glow', True)], 'body', 'wing'),
    P('tip_l', (11.4, 16, -1), [B((0, -.5, -4.4), (7, 1, 6.4), PAPER, 'paper'), B((6, -.4, -3), (5, .9, 3.4), PENCIL, 'paper')], 'wing_l', (0, -14, 0), 'wing'),
    P('tip_r', (-11.4, 16, -1), [B((-7, -.5, -4.4), (7, 1, 6.4), PAPER, 'paper'), B((-11, -.4, -3), (5, .9, 3.4), PENCIL, 'paper')], 'wing_r', (0, 14, 0), 'wing'),
    P('tail', (0, 14, 5), [B((-2, -.8, 0), (4, 1.6, 5), PAPER, 'paper')], 'body', (6, 0, 0), 'tail'),
    *pair('fork', (1.6, 14, 9.6), [B((-.8, -.5, 0), (2.4, 1, 8), PENCIL, 'paper'), B((-.2, -.4, 7.6), (1.4, .9, 4), SKETCH, 'glow', True)], 'tail', rot=(0, 16, 0)),
], move='fly', box=(.8, .9), voice='paper')

_quilt = [B((-9 + 6 * i, 6.4 + .1 * ((i + j) % 2), -13 + 7 * j), (6, 2.4, 7), c, p) for i in range(3) for j in range(5) for c, p in [[('#56719f', 'cloth'), ('#b7a3cf', 'spots'), ('#f3d98b', 'cloth'), ('#c98f8f', 'cloth'), ('#dfe5ee', 'stripes')][(i * 2 + j) % 5]]]
mob('call_sleeper', 'Somebody Asleep', body=[
    P('mat', (0, 0, 0), [B((-10, 0, -33), (20, 2.4, 56), '#8a6f9c', 'cloth'), B((-9.4, 2, -32), (18.8, 3, 14), '#f4eedf', 'cloth'), B((-8, 4.6, -30.6), (16, 1.4, 11), '#fbf8f0', 'cloth')]),
    P('quilt', (0, 0, 0), [*_quilt, B((-10.4, 1, -13), (20.8, 6, 35), '#6a7fae', 'cloth'), B((-9.4, 6, -17.4), (18.8, 3.4, 5), '#f4eedf', 'cloth'), B((-6, 8, 13), (5, 2.4, 6), '#56719f', 'cloth'), B((1, 8, 13), (5, 2.4, 6), '#b7a3cf', 'cloth')], role='body'),
    P('head', (0, 5.6, -24.4), [*R((-5.4, 0, -5.4), (10.8, 8.6, 11), '#e0b48c', 'skin', 1), B((-5.8, -.2, -7.4), (11.6, 9.2, 4.6), '#6b4a32', 'fur'), B((-4, 8.3, 1.2), (3, .8, 1), '#4a3020'), B((1, 8.3, 1.2), (3, .8, 1), '#4a3020'), B((-1, 8.2, 2.6), (2, 1.6, 2), '#d39c74', 'skin')]),
    P('cap', (0, 9.8, -31), [B((-6.4, -4.8, -1.6), (12.8, 10.4, 2.6), '#f3d98b', 'cloth'), B((-5, -4, -5), (10, 8, 4), '#56719f', 'cloth')]),
    P('cap_b', (3, 8, -35), [B((-2, -3, -3.4), (8, 5, 5), '#6482b4', 'cloth'), B((5, -3.6, -3), (3.6, 3.6, 3.6), '#ffe28a', 'glow', True)]),
    P('zzz', (6, 18, -23), [B((0, 0, 0), (3, .8, .8), SKETCH, 'glow', True), B((1.1, .8, 0), (.9, 1.2, .8), SKETCH, 'glow', True), B((0, 2, 0), (3, .8, .8), SKETCH, 'glow', True), B((4, 5, 0), (4, 1, .8), SKETCH, 'glow', True), B((5.5, 6, 0), (1.1, 1.6, .8), SKETCH, 'glow', True), B((4, 7.6, 0), (4, 1, .8), SKETCH, 'glow', True)], role='bob'),
], move='still', size=.5, box=(.8, .6), voice='cloth', gesture='shell', **_calm)

# The three totems. They get legs for "The Works": parts called extra:walks hang below the ground until then.
_legs = pair('leg', (4, 0, 0), [B((-1.6, -5, -1.6), (3.2, 5.4, 3.2), '#9a7448', 'wood'), B((-2.2, -8, -4), (4.4, 3.2, 6.6), '#4a3626', 'wood')], 'walks', 'leg')
_foot = [P('walks', (0, 0, 0), [], role='extra:walks'), *_legs]

_o, _l = eyes(3.4, 5.4, -6.6, 3, 3, '#ffcf5a', '#8c2f22')
pet('call_shoot', 'Slingshot Totem', _foot + [
    P('body', (0, 0, 0), [*R((-6.6, 0, -6.6), (13.2, 9, 13.2), '#a97c4c', 'wood', 1.4), B((-7.1, 2.6, -7.1), (14.2, 2, 14.2), '#c2553f', 'chalk'), B((-1.2, 5.4, -7), (2.4, 2.4, 1), '#ffcf5a', 'glow', True)]),
    P('head', (0, 9.6, 0), [*R((-7, 0, -6), (14, 12, 12.4), '#c2553f', 'wood', 1.6), B((-6.4, 8.8, -7.4), (5.6, 1.8, 2), '#5a2018', 'wood'), B((.8, 8.8, -7.4), (5.6, 1.8, 2), '#5a2018', 'wood'), B((-2.6, .4, -11.6), (5.2, 4.8, 6), '#8f3a2a', 'metal'), B((-3.2, -.2, -13), (6.4, 6, 2), '#d9a23a', 'metal'), B((-1.6, 1.4, -13.3), (3.2, 2.8, .6), '#ffb040', 'glow', True), *_o], role='head'),
    P('blink', (0, 9.6, 0), _l, 'head'),
    *pair('horn', (6, 20, 0), [B((-1, -1, -1.4), (3.4, 5, 2.8), '#e8d9b4', 'bone'), B((1.4, 3, -1), (2.4, 5, 2), '#f4eedf', 'bone')], 'head', rot=(0, 0, -12)),
    P('crest', (0, 21.4, 2), [B((-1.2, 0, -7), (2.4, 3, 10), '#ffb040', 'chalk'), B((-1, 2.4, -4), (2, 3, 7), '#e8762c', 'chalk')], 'head'),
    *pair('arm', (6.8, 9, 1), [B((0, -5, -2), (3.4, 6, 4), '#8a6238', 'wood'), B((-.4, -7, -3), (4.4, 3, 6), '#c2553f', 'wood')], 'body', 'arm'),
], box=(.8, 1.0))

_o, _l = eyes(3.2, 5, -7.4, 2.6, 3.2, '#2b3a24', '#cfe0b4')
pet('call_heal', 'Teapot Totem', _foot + [
    P('body', (0, 0, 0), [B((-6, 0, -6), (12, 3, 12), '#8a6238', 'wood'), B((-4.6, 2.6, -4.6), (9.2, 2.6, 9.2), '#a97c4c', 'wood')]),
    P('pot', (0, 5, 0), [*R((-8, 0, -7), (16, 13, 14), '#f1f0dc', 'plain', 2.4), B((-8.3, 9, -5), (16.6, 1.4, 10), '#6e9e55'), B((-5, 9, -7.4), (10, 1.4, 14.8), '#6e9e55'), *_o, B((-1.4, 3, -7.7), (2.8, .9, .8), '#7a4a3a'), B((-6.2, 3.4, -7.3), (1.8, 1.2, .5), '#f0a0a0'), B((4.4, 3.4, -7.3), (1.8, 1.2, .5), '#f0a0a0')], 'body', role='head'),
    P('blink', (0, 5, 0), _l, 'pot'),
    P('lid', (0, 18, 0), [B((-5, -.4, -5), (10, 2, 10), '#6e9e55', 'plain'), B((-3, 1.4, -3), (6, 1.4, 6), '#83b766', 'plain')], 'pot', role='bob'),
    P('sprout', (0, 20.4, 0), [B((-.6, 0, -.6), (1.2, 4, 1.2), '#5c8a45'), B((.4, 3, -1.6), (5, 1.4, 3.2), '#8fd06a', 'glow', True), B((-5.4, 4, -1.6), (5, 1.4, 3.2), '#a8e67e', 'glow', True)], 'lid', role='sway'),
    P('spout', (7.4, 9, 0), [B((0, -1.6, -1.6), (4, 4, 3.2), '#f1f0dc'), B((3, .6, -1.3), (2.6, 6, 2.6), '#f1f0dc'), B((2.6, 6, -1.6), (4, 1.4, 3.2), '#6e9e55')], 'pot'),
    P('steam', (12, 18, 0), [B((-1, 0, -1), (2, 2, 2), '#d8ffd0', 'glow', True), B((.4, 3, -.8), (1.6, 1.6, 1.6), '#d8ffd0', 'glow', True)], 'pot', role='bob'),
    P('grip', (-7.6, 9, 0), [B((-4, 4, -1), (4.4, 1.8, 2), '#6e9e55'), B((-5, -2, -1), (1.8, 7.6, 2), '#6e9e55'), B((-4, -3, -1), (4.4, 1.8, 2), '#6e9e55')], 'pot'),
], box=(.8, 1.0))

_o, _l = eyes(3.6, 8.6, -5.6, 3.2, 3, '#22252c', '#a9c6e4', '#f4eedf')
pet('call_draw', 'Target Totem', _foot + [
    P('body', (0, 0, 0), [*R((-5, 0, -5), (10, 6, 10), '#a97c4c', 'wood', 1), B((-5.5, 1.6, -5.5), (11, 1.8, 11), '#3f74ab', 'chalk')]),
    P('board', (0, 6, 0), [B((-9, 3, -2.6), (18, 11, 5), '#3f74ab', 'wood'), B((-6, 0, -2.6), (12, 17, 5), '#3f74ab', 'wood'), B((-7.4, 1.6, -3.2), (14.8, 13.8, 5), '#f4eedf', 'chalk'), B((-5.4, 3.4, -3.9), (10.8, 10, 5), '#c2553f', 'chalk'), B((-5.8, 8, -5), (11.6, 4.4, 3), '#c2553f', 'chalk'), *_o, B((-5.6, 12.4, -6.2), (4.6, 1.4, 1.6), '#2b2a28'), B((1, 12.4, -6.2), (4.6, 1.4, 1.6), '#2b2a28'), B((-3.6, 3.6, -5), (7.2, 3.4, 1.6), '#3a1a1c'), B((-3, 5.8, -5.3), (6, 1.2, .8), '#ffffff')], 'body', role='head'),
    P('blink', (0, 6, 0), _l, 'board'),
    P('tongue', (0, 10.4, -5), [B((-1.8, -4.4, -1.2), (3.6, 5, 1.2), '#ff7a8a', 'glow', True)], 'board', (-16, 0, 0), 'sway'),
    *pair('arm', (8, 15, 0), [B((0, -1.2, -1.2), (6, 2.4, 2.4), '#a97c4c', 'wood'), B((5.4, -2.4, -1), (5, 5, 2), '#f4eedf', 'paper'), B((9.4, .6, -.8), (2.4, 3.2, 1.6), '#f4eedf', 'paper'), B((6.4, 2.2, -.8), (1.6, 3, 1.6), '#f4eedf', 'paper')], 'board', 'wing', (0, 0, 24)),
    P('bell', (0, 24, 0), [B((-.6, -1.6, -.6), (1.2, 2, 1.2), '#4a4038'), B((-2.4, 0, -2.4), (4.8, 4, 4.8), '#ffd97a', 'glow', True), B((-3, -.8, -3), (6, 1.4, 6), '#d9a23a', 'metal')], 'board', role='sway'),
], box=(.8, 1.0))


# --- the totem of the weapon, carved in every world by somebody else ---------------------------------------------------------
def totem(ns, name, base, wood, trim, light, brow='#2b2a28', top=(), side=(), nose=None, mouth='grin', material='wood'):
    """Foot, a carved face, and on top what belongs to that world. top: boxes over y 0, side: the left arm or wing."""
    grin = [B((-4, 3, -8.4), (8, 2.6, 1.2), '#2a1c18'), B((-3, 4.6, -8.8), (1.6, 1.4, 1), '#f4eedf'), B((1.4, 4.6, -8.8), (1.6, 1.4, 1), '#f4eedf')]
    pet('totem_' + ns, name, [
        P('foot', (0, 0, 0), [B((-9, 0, -9), (18, 3, 18), base, 'stone'), B((-7.6, 3, -7.6), (15.2, 2.6, 15.2), shade(base, 1.15), 'stone'), B((-8, 1, -9.4), (16, 1, 18.8), light, 'glow', True)]),
        P('face', (0, 5.6, 0), [*R((-8, 0, -7.4), (16, 16, 14.8), wood, material, 1.8), B((-8.4, .4, -7.8), (16.8, 1.8, 15.6), trim, 'metal'), B((-5.8, 8, -8), (4, 3.4, 1), '#241a18'), B((1.8, 8, -8), (4, 3.4, 1), '#241a18'), B((-4.8, 8.6, -8.4), (2.4, 2.2, 1), light, 'glow', True), B((2.4, 8.6, -8.4), (2.4, 2.2, 1), light, 'glow', True), B((-6.6, 11.6, -9), (5.4, 2, 2.4), trim, material), B((1.2, 11.6, -9), (5.4, 2, 2.4), trim, material), B((-1.4, 5.8, -9.6), (2.8, 5, 3), nose or shade(wood, .8), material), *(grin if mouth == 'grin' else [B((-2.6, 3.2, -8.3), (5.2, 1.4, 1), '#2a1c18')])]),
        P('collar', (0, 21.4, 0), [B((-8.6, 0, -8), (17.2, 2, 16), trim, 'metal')]),
        P('top', (0, 23.4, 0), list(top), role='sway'),
        *(pair('arm', (8, 17, 0), list(side), rot=(0, 0, 8), role='wing') if side else []),
        P('gem', (0, 42, 0), [B((-1.6, -2.6, -1.6), (3.2, 5.2, 3.2), light, 'glow', True), B((-2.6, -1.3, -1), (5.2, 2.6, 2), light, 'glow', True), B((-1, -1.3, -2.6), (2, 2.6, 5.2), light, 'glow', True)], role='spin')],
        move='still', box=(.8, 1.6), voice='stone', gesture='shell')


totem('firstmark', 'Signpost Totem', '#8f8a80', '#8a6238', '#b9c4cf', '#ffc45a', side=[B((-1, -2, -1), (12, 4, 2), '#c2a878', 'wood'), B((10.6, -1, -.9), (2.4, 2, 1.8), '#c2a878', 'wood')], top=[*R((-6, 0, -6), (12, 8, 12), '#9a7044', 'feathers', 1.4), B((-4.6, 2.6, -6.6), (3.6, 3.6, 1), '#ffc45a', 'glow', True), B((1, 2.6, -6.6), (3.6, 3.6, 1), '#ffc45a', 'glow', True), B((-1, 1, -8), (2, 2.6, 2), '#e09a34'), B((-6, 7, -2), (3, 4.4, 3), '#6f4b2a', 'feathers'), B((3, 7, -2), (3, 4.4, 3), '#6f4b2a', 'feathers')])
totem('museum', 'Clock Totem', '#5a6a60', '#3e5a4c', '#b08d4c', '#fff0b8', material='cloth', side=[B((0, -5, -1), (3, 6, 2), '#7a1f2b', 'cloth'), B((-.6, -9, -1.6), (4.2, 4.4, 3.2), '#e0b84a', 'metal')], top=[B((-7, 2, -3), (14, 9, 6), '#b08d4c', 'metal'), B((-5, 0, -3), (10, 13, 6), '#b08d4c', 'metal'), B((-5, 2, -3.6), (10, 9, 1), '#fff0b8', 'glow', True), B((-.5, 6, -4), (1, 4, .6), '#3a2a20'), B((-.5, 6, -4), (3.4, 1, .6), '#3a2a20'), B((-2, 12.6, -1.6), (4, 2, 3.2), '#7a1f2b', 'cloth')])
totem('workshop', 'Workbench Totem', '#8d949c', '#cf9f62', '#4b6f94', '#8fd0ff', side=[B((0, -1.4, -1.4), (7, 2.8, 2.8), '#b98548', 'wood'), B((6, -3, -2), (2.4, 6, 4), '#c5d0d9', 'metal'), B((10, -3, -2), (2, 6, 4), '#c5d0d9', 'metal'), B((8, -3, -2), (2.6, 1.6, 4), '#c5d0d9', 'metal')], top=[B((-7, 0, -5), (14, 4, 10), '#e2bd84', 'wood'), B((-5, 3.6, -3), (2, 9, 2), '#f0b93a', 'wood'), B((-4.5, 12.4, -2.5), (1, 2, 1), '#2b2a2d'), B((-1.6, 3.6, 0), (3.2, 7, 2.4), '#c5d0d9', 'metal'), B((-2.4, 10, -.8), (4.8, 3, 4), '#c2553f'), B((3, 3.6, -3), (1.4, 10, 3.4), '#f0cf58', 'stripes')])
totem('buried_sun', 'Sun Totem', '#3a3033', '#54383c', '#c89a4a', '#ffb040', material='stone', side=[B((0, -1.4, -1.4), (5, 2.8, 2.8), '#c89a4a', 'metal'), B((4, -1, -2.4), (4.8, 2, 4.8), '#3a3033', 'metal'), B((4.8, 1, -1.6), (3.2, 4, 3.2), '#ff8a3a', 'glow', True)], top=[B((-5, 1, -2), (10, 10, 4), '#ffb040', 'glow', True), B((-1.2, 11, -1), (2.4, 4, 2), '#f26a1b', 'chalk'), B((-10, 4.8, -1), (5, 2.4, 2), '#f26a1b', 'chalk'), B((5, 4.8, -1), (5, 2.4, 2), '#f26a1b', 'chalk'), B((-8, 10, -1), (3, 3, 2), '#c89a4a', 'metal'), B((5, 10, -1), (3, 3, 2), '#c89a4a', 'metal'), B((-6, 0, -3), (12, 2, 6), '#c89a4a', 'metal')])
totem('last_migration', 'Camp Totem', '#8f8c84', '#b98b4e', '#a8442f', '#ffd27a', side=[B((0, -7, -1), (5, 8, 1.4), '#a8442f', 'stripes'), B((0, -9, -1), (2, 2.4, 1.4), '#f2c14e', 'cloth'), B((3, -9, -1), (2, 2.4, 1.4), '#f2c14e', 'cloth')], top=[*R((-5.4, 0, -5.4), (10.8, 7, 10.8), '#ede0c4', 'cloth', 1.2), B((-7, 6, -7), (14, 2, 14), '#b5402f', 'cloth'), B((-5, 8, -5), (10, 2, 10), '#a8442f', 'cloth'), B((-2.6, 10, -2.6), (5.2, 2, 5.2), '#8f3626', 'cloth'), B((-1.8, .6, -5.9), (3.6, 4.6, 1), '#ffd27a', 'glow', True)])
totem('sleeping_kingdom', 'Pillow Totem', '#a9a6a0', '#7d749f', '#f3d98b', '#ffe28a', material='cloth', mouth='small', side=[B((0, -3, -2.4), (7, 5, 4.8), '#f3eee2', 'cloth'), B((6, -2, -1.6), (2.4, 3, 3.2), '#b7a3cf', 'cloth')], top=[B((-8, 0, -6), (16, 4, 12), '#f3eee2', 'cloth'), B((-6.6, 4, -5), (13.2, 3.4, 10), '#b7a3cf', 'cloth'), B((-3, 7, -1.2), (2.4, 7, 2.4), '#ffe28a', 'glow', True), B((-1.6, 12, -1.2), (5, 2.4, 2.4), '#ffe28a', 'glow', True), B((-1.6, 6.8, -1.2), (5, 2.4, 2.4), '#ffe28a', 'glow', True)])
totem('bone_orchard', 'Antler Totem', '#4b5358', '#e6dcc3', '#6e7f3a', '#ffa07a', material='bone', side=[B((0, -1, -1), (6, 2, 2), '#c2b592', 'bone'), B((5, -5, -1), (2, 6, 2), '#c2b592', 'bone'), B((2, -5, -1), (2, 5, 2), '#c2b592', 'bone')], top=[*R((-5, 0, -5), (10, 6, 10), '#7f9244', 'fur', 1.4), B((-7, 4, -1), (2, 8, 2), '#d8caa4', 'bone'), B((5, 4, -1), (2, 8, 2), '#d8caa4', 'bone'), B((-10, 8, -.8), (4, 1.8, 1.8), '#d8caa4', 'bone'), B((6, 8, -.8), (4, 1.8, 1.8), '#d8caa4', 'bone'), B((-8, 11, -2), (4, 4, 4), '#ffa07a', 'glow', True), B((4, 11, -2), (4, 4, 4), '#ffa07a', 'glow', True), B((-11.4, 8.6, -1.4), (3, 3, 3), '#ffe0b0', 'glow', True), B((8.4, 8.6, -1.4), (3, 3, 3), '#ffe0b0', 'glow', True)])
totem('borrowed_moon', 'Moon Totem', '#3a4456', '#5c6672', '#dfe3ee', '#fff2c0', material='metal', side=[B((0, -1, -1), (7, 2, 2), '#b9c4cf', 'metal'), B((5.4, -6, -1), (1.8, 6, 2), '#b9c4cf', 'metal')], top=[B((-7, 1, -1.6), (4, 11, 3.2), '#fff2c0', 'glow', True), B((-5, 10, -1.6), (9, 3.4, 3.2), '#fff2c0', 'glow', True), B((-5, 0, -1.6), (9, 3.4, 3.2), '#fff2c0', 'glow', True), B((3, 9.4, -1.4), (3.4, 2.4, 2.8), '#fff2c0', 'glow', True), B((3, 1.4, -1.4), (3.4, 2.4, 2.8), '#fff2c0', 'glow', True), B((-1, 5, -.6), (3, 3, 1.2), '#c8e2ff', 'glow', True), B((-6, 0, -4), (12, 1.4, 8), '#e8c33b', 'metal')])
totem('seventh_expedition', 'Field Totem', '#9a9c94', '#a33b2e', '#c3c8cc', '#ff9a4a', side=[B((0, -4, -1.4), (3, 5, 2.8), '#8fb1c9', 'cloth'), B((.8, -8, -5), (1.4, 14, 1.4), '#7a5a38', 'wood'), B((.4, 6, -5.4), (2.2, 4, 2.2), '#c3c8cc', 'metal')], top=[B((-8, 0, -8), (16, 1.6, 16), '#8d9aa4', 'metal'), *R((-6.4, 1.4, -6.4), (12.8, 6, 12.8), '#a9b6c0', 'metal', 1.4), B((-3.4, 7, -3.4), (6.8, 2, 6.8), '#c3ced6', 'metal'), B((-1.2, 8.6, -4), (2.4, 4.6, 8), '#e8762c', 'fur'), B((-2, 2.6, -7), (4, 3.4, 1), '#ff9a4a', 'glow', True)])
totem('false_heaven', 'Halo Totem', '#d9d2c0', '#f6f0e2', '#e7b84a', '#ffe27a', material='stone', mouth='small', side=[B((0, -1, -1.4), (8, 4, 2), '#fffaf0', 'feathers'), B((1, -5, -1.2), (6, 4.4, 1.6), '#e6eef6', 'feathers'), B((7, 0, -1.2), (5, 4.4, 1.6), '#fffaf0', 'feathers')], top=[*R((-6, 0, -5.6), (12, 5, 11.2), '#e7b84a', 'feathers', 1.4), B((-7, 9, -7), (14, 1.6, 2), '#ffe27a', 'glow', True), B((-7, 9, 5), (14, 1.6, 2), '#ffe27a', 'glow', True), B((-7, 9, -5), (2, 1.6, 10), '#ffe27a', 'glow', True), B((5, 9, -5), (2, 1.6, 10), '#ffe27a', 'glow', True)])
totem('empty_throne', 'Crown Totem', '#8d9299', '#2f5a46', '#e0b84a', '#ff5a78', side=[B((0, -10, -2), (3.4, 11, 4), '#7a2338', 'cloth'), B((-.4, -11.4, -2.4), (4.2, 1.8, 4.8), '#f4f1e8', 'spots')], top=[B((-7, 0, -7), (14, 3.4, 14), '#f4f1e8', 'spots'), B((-6.4, 3, -6.4), (12.8, 3, 12.8), '#e0b84a', 'metal'), *[B((x, 5.8, z), (2.8, 4.6, 2.8), '#f0cc62', 'metal') for x in (-6.4, 3.6) for z in (-6.4, 3.6)], B((-1.6, 5.4, -6.8), (3.2, 5.4, 2), '#ff5a78', 'glow', True), B((-4, 5, -4), (8, 3, 8), '#7a2338', 'cloth')])


# --- what the other classes leave lying around ------------------------------------------------------------------------------
def prop(id, name, body, move='still', box=(.5, .5), size=.5): mob(id, name, body=body, move=move, size=size, box=box, voice='wood', gesture='shell', **_calm)


_ropes = []
for _i in range(12):
    _a = math.pi * _i / 6
    _ropes.append(P(f'rope_{_i}', (math.cos(_a) * 24, 1, math.sin(_a) * 24), [B((-1.1, -1, -6.8), (2.2, 2.2, 13.6), '#c9a26b' if _i % 2 else '#a9824c', 'stripes')], rot=(0, -math.degrees(_a), 0)))
prop('trap_snare', 'Snare', [*_ropes,
    P('knot', (0, 1, -24), [*R((-3, -1.4, -3), (6, 5, 6), '#c9a26b', 'cloth', 1), B((-1, 0, 2), (2, 1.6, 22), '#a9824c', 'stripes')]),
    *[P(f'peg_{n}', (x, 0, z), [B((-1.6, 0, -1.6), (3.2, 7, 3.2), '#8a6238', 'wood'), B((-2.2, 6.6, -2.2), (4.4, 2.4, 4.4), '#a97c4c', 'wood'), B((-1.9, 3, -1.9), (3.8, 1.6, 3.8), '#c2553f', 'cloth')], rot=(0, 0, r)) for n, x, z, r in (('a', 24, 0, -14), ('b', -24, 0, 14), ('c', 0, 24, 0))],
    P('plate', (0, 0, 0), [*R((-5, 0, -5), (10, 2.4, 10), '#7a5a38', 'wood', .8), B((-2, 2, -2), (4, 1, 4), '#ffcf6a', 'glow', True)]),
    *[P(f'leaf_{n}', (x, .4, z), [B((-3.4, 0, -2), (6.8, .8, 4), c, 'plain'), B((-2, .2, -3), (4, .8, 6), c, 'plain')], rot=(0, r, 0)) for n, x, z, r, c in ((0, 11, 7, 20, '#7c9a4e'), (1, -12, 9, 70, '#b98a4b'), (2, -9, -12, -30, '#6e7f3a'), (3, 13, -10, 45, '#a5663c'))]])

prop('trap_lure', 'Music Box', [
    P('box', (0, 0, 0), [*R((-7, 0, -7), (14, 10, 14), '#c2553f', 'wood', 1), B((-7.4, 3.6, -7.4), (14.8, 2, 14.8), '#f0c458', 'metal'), B((-2, 5, -7.8), (4, 3.4, 1), '#ffe08a', 'glow', True)]),
    P('lid', (0, 10, 7), [B((-7, 0, 0), (14, 13, 1.6), '#a83a2c', 'wood'), B((-5, 2, -.4), (10, 9, 1), '#f4eedf', 'letters')], rot=(16, 0, 0)),
    P('crank', (7.6, 5, 0), [B((0, -.7, -.7), (3, 1.4, 1.4), '#c5d0d9', 'metal'), B((2.4, -.7, -.7), (1.2, 5, 1.4), '#c5d0d9', 'metal'), B((2, 4, -1), (3, 2, 2), '#f0c458')], role='spin'),
    P('spring', (0, 10, 0), [B((-2.4, 0, -2.4), (4.8, 1.4, 4.8), '#c5d0d9', 'metal'), B((-1.8, 2, -1.8), (3.6, 1.4, 3.6), '#8d949c', 'metal'), B((-2.4, 4, -2.4), (4.8, 1.4, 4.8), '#c5d0d9', 'metal')], role='bob'),
    P('bird', (0, 16, 0), [*R((-4, 0, -4), (8, 7, 8), '#f2b950', 'feathers', 1), B((-1, 2, -6), (2, 2, 2.4), '#e8762c'), B((-3, 3.6, -4.4), (1.6, 2, .8), '#22252c'), B((1.4, 3.6, -4.4), (1.6, 2, .8), '#22252c'), B((-1, 6.8, -1), (2, 3, 3), '#c2553f', 'feathers')], role='sway'),
    *pair('wing', (4, 19, 0), [B((0, -1, -2), (4, 2, 4), '#d99a34', 'feathers')], 'bird', 'wing')])

prop('trap_post', 'Peg', [P('peg', (0, 0, 0), [B((-1.7, -1, -1.7), (3.4, 13, 3.4), '#8a6238', 'wood'), B((-2.5, 11.4, -2.5), (5, 3, 5), '#a97c4c', 'wood'), *R((-2.6, 5, -2.6), (5.2, 3, 5.2), '#f4eedf', 'cloth', .6)]),
    P('flag', (0, 10.4, 1.6), [B((-.6, -3, 0), (1.2, 4, 6), '#c2553f', 'cloth')], role='sway'),
    P('bell', (0, 5, -2.8), [B((-1.6, -3.4, -1.6), (3.2, 3.4, 3.2), '#ffd97a', 'glow', True), B((-2, -4, -2), (4, 1, 4), '#d9a23a', 'metal')], role='sway')])

prop('road_slab', 'Paving', [P('slab', (0, 0, 0), [B((x, 0, z), (w, h, d), c, 'stone') for x, z, w, d, h, c in (
    (-20, -13, 12, 12, 1.4, '#b79a5b'), (-7, -13, 15, 9, 1.8, '#c8ae74'), (9, -13, 11, 13, 1.3, '#a68a50'), (-20, 0, 9, 12, 1.7, '#cbb27c'), (-10, -3, 12, 10, 1.3, '#a68a50'), (3, -3, 5, 7, 1.6, '#b79a5b'), (-10, 8, 14, 5, 1.8, '#c8ae74'), (5, 5, 7, 8, 1.4, '#b79a5b'), (13, 1, 7, 12, 1.8, '#cbb27c'))]
    + [B((-21, 0, -13), (.9, 2.4, 26), '#ffd97a', 'glow', True), B((20.1, 0, -13), (.9, 2.4, 26), '#ffd97a', 'glow', True)])])

# White: whoever shoots it gives it its color, the core a lighter one.
prop('shot_core', 'Core', [P('core', (0, 8, 0), [*R((-4, -4, -4), (8, 8, 8), '#ffffff', 'plain', 1.6, True)], role='spin')])

prop('shot_spark', 'Spark', [
    P('tilt', (0, 8, 0), [], rot=(28, 0, 20)),
    P('ring', (0, 8, 0), [B((-7, -.5, -5), (1, 1, 10), '#e8e8e8', 'glow', True), B((6, -.5, -5), (1, 1, 10), '#e8e8e8', 'glow', True), B((-5, -.5, -7), (10, 1, 1), '#e8e8e8', 'glow', True), B((-5, -.5, 6), (10, 1, 1), '#e8e8e8', 'glow', True)], 'tilt', role='spin'),
    P('spikes', (0, 8, 0), [B((-.9, 3, -.9), (1.8, 3.6, 1.8), '#d0d0d0', 'glow', True), B((-.9, -6.6, -.9), (1.8, 3.6, 1.8), '#d0d0d0', 'glow', True)])], move='still')

prop('shot_feather', 'Feather', [P('feather', (0, 8, 0), [B((-.6, -.6, -10), (1.2, 1.2, 22), '#d0c8b8', 'bone'), B((-3, -.4, -6), (6, .8, 13), '#ffffff', 'feathers'), B((-2, -.5, -9), (4, 1, 17), '#f4f0e8', 'feathers'), B((-.4, -.8, -8), (.8, 1.6, 15), '#ffffff', 'glow', True)])])

import worldkeepers_extra  # noqa

more_weapons('keeper', scythe='Hay Scythe', gauntlets='Oven Gloves', flail='Well Chain', cannon='Bird Scarer')
recipe('keeper_scythe', 1, 'iron_ingot*3', 'stick*3')
recipe('keeper_gauntlets', 1, 'iron_ingot*2', 'leather*2')
recipe('keeper_flail', 1, 'iron_ingot*3', 'chain', 'stick')
recipe('keeper_cannon', 1, 'iron_ingot*4', 'gunpowder', 'stick')
