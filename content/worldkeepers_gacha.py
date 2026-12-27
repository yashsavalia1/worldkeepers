"""The gacha: Lucky and the capsule machine in the town of every world, always in the same red and white tent.
Names, words, chances and prices stand in design/coins.py. A town gets its tent with g.mark('gacha', x, y, z) or 'gacha:west', the open side looks there. It is 7 by 7 and 9 high."""
import sys
from pathlib import Path
from wk import *

_design = str(Path(__file__).resolve().parent.parent / 'design')
sys.path.insert(0, _design)
try: from coins import LUCKY
finally: sys.path.remove(_design)

RED, WHITE, GOLD, DARK = '#c8342c', '#f4f0ea', '#e0b84a', '#2a2a3c'
BALLS = ['#f4f4f0', '#5fbf4a', '#4a86e0', '#f0c040', '#d0483c']

# --- the machine ------------------------------------------------------------------------------------------------------
block('capsule_machine', 'Capsule Machine', 'metal', [RED], shape='prop', hard=4, blast=1200, light=8, sound='metal', use='gacha', drops=None, model=[
    B((0, 0, 0), (16, 16, 16), RED, 'plain'), B((2, 2, -1), (8, 8, 1), WHITE, 'plain'), B((3, 3, -1.4), (6, 6, 1), DARK, 'plain'), B((2, 1, -4), (8, 2, 4), GOLD, 'metal'),
    B((11.5, 9, -1), (3, 5, 1), GOLD, 'metal'), B((12.5, 10, -1.4), (1, 3, 1), DARK, 'plain'), B((12, 2, -1), (2, 5, 1), DARK, 'plain'), B((12.5, 4, -4), (1, 1, 3), '#9a9aaa', 'metal'), B((12, 3.5, -5), (2, 2, 2), '#f6d060', 'glow', True)])
block('capsule_side', 'Capsule Machine', 'metal', [RED], shape='prop', hard=4, blast=1200, sound='metal', use='gacha', drops=None, model=[
    B((0, 0, 0), (16, 16, 16), RED, 'plain'), B((0, 12, -.5), (16, 2, 1), WHITE, 'plain'), B((0, 1, -.5), (16, 1, 1), GOLD, 'metal')])
block('capsule_glass', 'Capsules', 'glass', ['#e8f4fa'], shape='prop', hard=4, blast=1200, light=9, sound='glass', use='gacha', drops=None, model=[
    B((.6, 0, .6), (15, 16, 15), '#a88468', 'plain'),
    *[B(p, s, c, 'metal' if c == GOLD else 'plain') for f in range(4) for i in range(3) for j in range(3) for u in [.5 + 5.3 * i + (j % 2) * .6] for y in [1 + 5 * j]
      for up, high, c in [(0, 1.7, WHITE), (1.7, .6, GOLD), (2.3, 1.7, BALLS[(3 * f + 2 * i + 3 * j + i * j) % 5])] for e in [.2 if c == GOLD else 0]
      for p, s in [[((u - e, y + up, 0), (4 + 2 * e, high, 1)), ((u - e, y + up, 15.2), (4 + 2 * e, high, 1)), ((0, y + up, u - e), (1, high, 4 + 2 * e)), ((15.2, y + up, u - e), (1, high, 4 + 2 * e))][f]]]])

# --- the eleven brothers and sisters ----------------------------------------------------------------------------------
# world: skin, hair, trousers, style, hat, hair style, age, voice, the colour of the world in the tent, its lamp
LOOKS = dict(
    firstmark=('#e0b090', '#a8502c', '#5a7a48', 'coat', ('straw', '#e8d08a'), 'short', 'adult', 1.0, 'green', 'lantern'),
    museum=('#e0b090', '#a8502c', '#7a6248', 'dress', ('brim', '#8a5a2c'), 'bun', 'adult', 1.25, 'brown', 'lantern'),
    workshop=('#e0b090', '#a8502c', '#4a5a7a', 'apron', ('cap', '#4a78c8'), 'short', 'adult', 1.05, 'yellow', 'lantern'),
    buried_sun=('#d8a080', '#8a4024', '#8a4a2c', 'dress', ('bandana', '#f0a030'), 'long', 'adult', 1.2, 'orange', 'soul_lantern'),
    last_migration=('#e0b090', '#a8502c', '#8a7a4a', 'coat', ('brim', '#6a5030'), 'beard', 'adult', .9, 'lime', 'lantern'),
    sleeping_kingdom=('#ecc4a8', '#c0683c', '#7a5aa0', 'robe', ('hood', '#8a6ac0'), 'long', 'adult', 1.35, 'purple', 'soul_lantern'),
    bone_orchard=('#e0b090', '#a8502c', '#a8602c', 'coat', ('tall', '#7a3a1c'), 'beard', 'adult', .85, 'orange', 'lantern'),
    borrowed_moon=('#ecc4a8', '#c0683c', '#6a7488', 'uniform', ('goggles', '#c8d0dc'), 'bun', 'adult', 1.3, 'light_gray', 'soul_lantern'),
    seventh_expedition=('#d8a080', '#8a4024', '#5a6048', 'uniform', ('helmet', '#f4f0ea'), 'short', 'adult', .95, 'gray', 'lantern'),
    false_heaven=('#ecc4a8', '#e0a060', '#e0b84a', 'dress', ('crown', '#f0c850'), 'long', 'adult', 1.25, 'yellow', 'lantern'),
    empty_throne=('#e0b090', '#d8d4cc', '#3a3a5a', 'robe', ('tall', '#c8342c'), 'beard', 'old', .8, 'blue', 'soul_lantern'),
)


def lucky(world): return LUCKY[world][0].lower().replace(' ', '_')


def tent(world):
    wool, lamp = LOOKS[world][8:]; stripe = lambda k: 'red_wool' if k % 2 else 'white_wool'

    @prefab(f'gacha_{world}', size=(7, 9, 7), base=(3, 0, 3))
    def f(g):
        for x in range(7):
            for z in range(7): g.set(x, 0, z, 'smooth_quartz' if (x + z) % 2 else f'{wool}_concrete')
        g.box(1, 1, 1, 5, 5, 6, 'air')
        for k in range(7):  # back and sides are cloth between four posts, the front is open
            for y in (1, 2, 3):
                g.set(k, y, 0, stripe(k))
                if k: g.set(0, y, k, stripe(k)); g.set(6, y, k, stripe(k))
        for x in (0, 6): g.box(x, 1, 6, x, 3, 6, 'stripped_birch_log')
        for r in (3, 2, 1, 0):  # the roof, one step in with every step up
            y = 7 - r
            for x in range(3 - r, 4 + r):
                for z in range(3 - r, 4 + r):
                    if max(abs(x - 3), abs(z - 3)) == r: g.set(x, y, z, stripe(x if abs(z - 3) == r else z))
        for x in range(1, 6): g.set(x, 3, 6, f'{wool}_wool') if x in (1, 5) else None
        g.set(3, 8, 3, 'lightning_rod')
        g.set(2, 1, 1, 'worldkeepers:capsule_side[facing=south]'); g.set(4, 1, 1, 'worldkeepers:capsule_side[facing=south]'); g.set(3, 1, 1, 'worldkeepers:capsule_machine[facing=south]')
        for x in (2, 3, 4):
            for y in (2, 3): g.set(x, y, 1, 'worldkeepers:capsule_glass[facing=south]')
            g.set(x, 4, 1, 'red_concrete' if x == 3 else 'red_nether_brick_stairs[facing=east]' if x == 2 else 'red_nether_brick_stairs[facing=west]')
        for x in (2, 3, 4): g.set(x, 1, 3, f'{wool}_carpet'); g.set(x, 1, 4, f'{wool}_carpet'); g.set(x, 1, 5, f'{wool}_carpet')
        for x in (1, 5): g.set(x, 4, 5, f'{lamp}[hanging=true]')
        g.mark(f'npc:worldkeepers:{lucky(world)}', 5, 1, 3)
    return f


for world, (name, _, says) in LUCKY.items():
    skin, hair, legs, style, hat, hair_style, age, voice = LOOKS[world][:8]
    npc(lucky(world), name, 'Capsule machine', look=person(skin, hair, RED, legs, style=style, hat=hat, hair_style=hair_style, age=age), voice=voice, idle=[says])
    tent(world)
