"""The rooms of the three dungeons: the Burning Kiln, the Toy Shelf, the Giant Painting."""
import math
import numpy as np
from wk import *
from rooms import *

CORNERS = ((2, 2), (12, 2), (2, 12), (12, 12))


def cells(g): return [(x, z) for x in range(0, g.size[0], 15) for z in range(0, g.size[2], 15)]


# === The Burning Kiln: bricks, soot and fire. Red light, low arches, everything a bit too big ===========================
BRICK = mix(('bricks', 6), ('mud_bricks', 2), ('terracotta', 1))
SOOT = mix(('blackstone', 4), ('polished_blackstone_bricks', 3), ('bricks', 1))
TILES = mix(('terracotta', 4), ('bricks', 2), ('mud_bricks', 1))


def oven(g, floor=TILES, top=7, lamps=True):
    """Brick shell with a dark foot, copper bands and a lamp in every cell."""
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, BRICK, floor=floor); g.walls(0, 1, 0, X - 1, 1, Z - 1, SOOT); g.walls(0, top - 1, 0, X - 1, top - 1, Z - 1, 'patched_copper')
    if lamps:
        for x, z in cells(g):
            for a, b in CORNERS: g.set(x + a, top - 1, z + b, 'lantern[hanging=true]')


def mouth(g, x, z, side):
    """A burning oven mouth in a wall, three wide. side: where it looks."""
    for i in (-1, 0, 1):
        for y in (1, 2, 3):
            a, b = (x + i, z) if side in 'ns' else (x, z + i); g.set(a, y, b, 'magma_block' if y < 3 and i == 0 else 'patched_copper' if i else 'shroomlight')


@room('kiln', 'oven_door', kind='entrance')
def oven_door(g):
    oven(g)
    for z in (2, 12): g.box(1, 1, z, 3, 1, z, 'pine_board'); g.set(1, 2, z, 'decorated_pot'); g.set(3, 2, z, 'decorated_pot')
    for x in (12, 13): g.box(x, 1, 1, x, 2, 3, 'bricks'); g.box(x, 1, 11, x, 1, 13, 'bricks')
    g.disc(7, 0, 7, 3, 'patched_copper'); g.mark(12, 1, 7, 'foe:kiln_mite')


@room('kiln', 'drying_racks')
def drying_racks(g):
    oven(g)
    for x in (3, 11):
        for z in (2, 9):
            for a in (0, 3): g.box(x, 1, z + a, x, 5, z + a, 'pine_heartwood')
            for y in (2, 4): g.box(x, y, z, x, y, z + 3, 'pine_board'); [g.set(x, y + 1, z + b, 'decorated_pot') for b in (1, 2)]
    for p in ((7, 1, 4), (7, 1, 10), (5, 1, 7)): g.mark(*p, 'foe:kiln_mite')


@room('kiln', 'glue_vats')
def glue_vats(g):
    oven(g, floor=SOOT)
    for x, z in ((3, 3), (11, 3), (3, 11), (11, 11)): g.cyl(x, 1, z, 2, 2, 'patched_copper', t=1); g.cyl(x, 1, z, 1, 2, 'honey_block')
    g.box(3, 5, 3, 11, 5, 3, 'riveted_beam[axis=x]'); g.box(3, 5, 11, 11, 5, 11, 'riveted_beam[axis=x]'); [g.set(x, y, z, 'chain') for x in (5, 9) for z in (3, 11) for y in (4,)]
    [g.set(x, 1, z, 'glue_spill') for x, z in ((6, 5), (7, 6), (8, 6), (5, 8), (8, 9), (9, 8))]
    for p in ((7, 1, 4), (7, 1, 10)): g.mark(*p, 'foe:gluepot')
    g.mark(10, 1, 7, 'foe:kiln_mite')


@room('kiln', 'coal_store', kind='treasure', doors='NEW')
def coal_store(g):
    oven(g, floor=mix(('blackstone', 3), ('gravel', 1), ('coal_block', 1)))
    g.cone(3, 1, 12, 3, 4, mix(('coal_block', 4), ('blackstone', 2))); g.cone(12, 1, 12, 2, 3, mix(('coal_block', 4), ('blackstone', 2)))
    g.line((4, 0, 4), (10, 0, 4), 'riveted_beam'); g.hollow(1, 1, 3, 3, 2, 5, 'patched_copper', inside='coal_block', roof=None)
    g.mark(7, 1, 12, 'chest'); g.mark(9, 1, 13, 'chest'); g.mark(12, 1, 5, 'foe:kiln_mite')


@room('kiln', 'ash_pit', kind='trap')
def ash_pit(g):
    """The glowing tiles burn. The dark ones are safe, and there is always a dark way."""
    oven(g, floor='blackstone')
    for x in range(3, 12):
        for z in range(3, 12):
            if (x * 5 + z * 3) % 7 in (0, 3, 5) and x != 7 and z != 7: g.set(x, 0, z, 'magma_block')
    for x, z in ((4, 4), (10, 4), (4, 10), (10, 10)): g.set(x, 1, z, 'campfire[lit=true]')
    g.mark(12, 1, 12, 'chest'); g.mark(7, 1, 7, 'foe:kiln_mite')


@room('kiln', 'fire_channel', kind='trap', doors='NS')
def fire_channel(g):
    """Fire runs through the middle, two bridges lead over it."""
    oven(g, floor=SOOT); g.box(1, 1, 5, 13, 1, 9, 'polished_blackstone_bricks'); g.box(1, 1, 6, 13, 1, 8, 'lava')
    for x in (3, 11): g.box(x - 1, 2, 5, x + 1, 2, 9, 'patched_copper'); g.box(x - 1, 1, 4, x + 1, 1, 4, 'polished_blackstone_brick_stairs[facing=south]'); g.box(x - 1, 1, 10, x + 1, 1, 10, 'polished_blackstone_brick_stairs[facing=north]')
    g.mark(4, 1, 12, 'foe:kiln_mite'); g.mark(10, 1, 2, 'foe:kiln_mite'); g.mark(13, 1, 12, 'chest')


@room('kiln', 'potters_wheels')
def potters_wheels(g):
    oven(g)
    for x, z, h in ((3, 3, 3), (11, 4, 2), (4, 11, 2), (11, 11, 4)): g.cyl(x, 1, z, 2, 1, 'pine_board'); g.box(x, 2, z, x, 1 + h, z, 'clay'); g.set(x, 2 + h, z, 'decorated_pot')
    for p in ((7, 1, 4), (7, 1, 10), (10, 1, 7), (4, 1, 7)): g.mark(*p, 'foe:kiln_mite')


@room('kiln', 'water_trough', kind='rest', doors='NEW')
def water_trough(g):
    """The only cool room."""
    oven(g, floor=mix(('moss_brick', 3), ('stone_bricks', 2))); g.box(1, 1, 11, 13, 1, 13, 'moss_brick'); g.box(2, 1, 12, 4, 1, 12, 'water'); g.box(10, 1, 12, 12, 1, 12, 'water')
    g.set(7, 1, 7, 'campfire[lit=true]')
    for x, z, f in ((5, 7, 'west'), (9, 7, 'east'), (7, 5, 'north')): g.set(x, 1, z, f'pine_board_stairs[facing={f}]')
    g.box(12, 1, 2, 13, 2, 2, 'barrel[facing=south]'); g.set(2, 1, 3, 'potted_fern'); g.mark(2, 1, 2, 'chest')


@room('kiln', 'bellows_hall', cells=(2, 1), doors='N0 N1 E0 W0')
def bellows_hall(g):
    oven(g, floor=SOOT)
    for x in (4, 25):   # x 7 and 22 stay free: that is where one comes in when the room is turned
        for k in range(4): g.box(x - 2 + k // 2, 1 + k, 10, x + 2 - k // 2, 1 + k, 13, 'brown_wool' if k % 2 else 'pine_board')
        g.line((x, 4, 11), (x, 6, 11), 'riveted_beam'); g.box(x, 2, 8, x, 2, 9, 'patched_copper')
    for x in (12, 13, 16, 17): g.box(x, 1, 12, x, 6, 13, 'patched_copper')
    g.box(12, 6, 10, 17, 6, 11, 'riveted_beam[axis=x]'); mouth(g, 15, 13, 'n')
    for p in ((7, 1, 4), (22, 1, 4)): g.mark(*p, 'foe:kiln_mite')
    for p in ((12, 1, 7), (18, 1, 7)): g.mark(*p, 'foe:gluepot')


@room('kiln', 'brick_stacks')
def brick_stacks(g):
    """Bricks piled up to dry. One walks around them."""
    oven(g)
    for x, z, w, d, h in ((2, 2, 3, 2, 4), (10, 3, 3, 2, 3), (3, 6, 2, 4, 3), (10, 7, 2, 4, 5), (2, 12, 3, 1, 2), (10, 12, 3, 1, 3)): g.box(x, 1, z, x + w - 1, h, z + d - 1, mix(('bricks', 5), ('mud_bricks', 2))); g.box(x, h + 1, z, x + w - 1, h + 1, z + d - 1, 'brick_slab[type=bottom]')
    g.mark(7, 1, 7, 'foe:kiln_mite'); g.mark(7, 1, 12, 'foe:kiln_mite'); g.mark(12, 1, 6, 'foe:gluepot')


@room('kiln', 'chimney', kind='treasure', doors='SEW', tall=True)
def chimney(g):
    """One looks up through a chimney. A ladder leads to a ledge with the chest."""
    oven(g, floor=SOOT, top=15, lamps=False); g.where(1, 5, 1, 13, 14, 13, lambda X, Y, Z: np.hypot(X - 7, Z - 7) > 6.6 - (Y - 5) * .22, BRICK)
    g.box(1, 1, 1, 13, 4, 1, SOOT); g.box(3, 5, 2, 11, 8, 3, SOOT); g.box(4, 9, 2, 10, 12, 4, 'air'); g.box(4, 8, 2, 10, 8, 4, 'patched_copper'); g.box(7, 1, 3, 7, 8, 3, SOOT); g.ladder(7, 1, 4, 8, 'south'); g.box(7, 9, 4, 7, 9, 4, 'air')
    for x, z in ((2, 12), (12, 12)): g.set(x, 4, z, 'lantern[hanging=true]')
    g.set(7, 1, 9, 'campfire[lit=true,signal_fire=true]'); g.set(4, 9, 2, 'lantern'); g.set(10, 9, 2, 'lantern'); g.mark(6, 9, 2, 'chest'); g.mark(8, 9, 2, 'chest'); g.mark(4, 1, 7, 'foe:kiln_mite')


@room('kiln', 'long_ovens', cells=(1, 2))
def long_ovens(g):
    oven(g)
    for z in (4, 10, 19, 25):
        for x, s in ((1, 'e'), (13, 'w')): mouth(g, x, z, s)
    g.box(4, 0, 3, 4, 0, 26, 'riveted_beam[axis=z]'); g.box(10, 0, 3, 10, 0, 26, 'riveted_beam[axis=z]'); g.box(6, 1, 13, 8, 1, 16, 'pine_board'); [g.set(x, 2, z, 'decorated_pot') for x, z in ((6, 13), (8, 16))]
    for z in (5, 10, 20, 25): g.mark(7, 1, z, 'foe:kiln_mite')
    g.mark(4, 1, 15, 'foe:gluepot'); g.mark(12, 1, 15, 'chest')


@room('kiln', 'oven_stair', kind='stair', doors='SEW', up='SEW')
def oven_stair(g):
    """Two broad flights around a hot flue."""
    oven(g, top=15); g.box(1, 8, 1, 13, 8, 13, SOOT); g.box(2, 8, 2, 11, 8, 4, 'air'); g.stairs(3, 1, 3, 8, 'bricks', 'east', 3)
    g.box(6, 1, 9, 8, 7, 11, 'patched_copper'); g.set(7, 2, 8, 'shroomlight'); g.railing([(2, 9, 5), (10, 9, 5)], 'brick_wall'); g.railing([(1, 9, 2), (1, 9, 4)], 'brick_wall')
    g.mark(11, 1, 11, 'foe:kiln_mite'); g.mark(7, 9, 11, 'foe:gluepot')


@room('kiln', 'fire_chamber', cells=(2, 2), kind='miniboss', tall=True)
def fire_chamber(g):
    """The fire itself. A wide round floor, nothing in the way: one has to run around him."""
    oven(g, floor=SOOT, top=15, lamps=False); g.where(1, 1, 1, 28, 14, 28, lambda X, Y, Z: np.hypot(X - 14.5, Z - 14.5) > 14.6 - np.clip(Y - 7, 0, 9) ** 1.5 * .32, BRICK)
    for s in (0, 15):
        for i in range(6, 9): g.box(s + i, 1, 1, s + i, 3, 3, 'air'); g.box(s + i, 1, 26, s + i, 3, 28, 'air'); g.box(1, 1, s + i, 3, 3, s + i, 'air'); g.box(26, 1, s + i, 28, 3, s + i, 'air')
    g.ring(14, 0, 14, 10, 'patched_copper'); g.disc(14, 0, 14, 2, 'magma_block')
    for a in range(8):
        t = a * math.pi / 4 + .39; x, z = round(14.5 + math.cos(t) * 13), round(14.5 + math.sin(t) * 13); g.box(x, 1, z, x, 6, z, 'patched_copper'); g.set(x, 5, z, 'shroomlight')
    for x, z in ((10, 10), (19, 10), (10, 19), (19, 19)): g.box(x, 10, z, x, 14, z, 'chain'); g.set(x, 9, z, 'lantern[hanging=true]')
    g.mark(14, 1, 14, 'miniboss')


# === The Toy Shelf: light wood, bright colours, toys as big as a cart ===================================================
BOARD = mix(('pine_board', 7), ('spruce_planks', 1))


def shelf(g, wall='pine_board', floor=BOARD, top=7, lamps='paper_lamp'):
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, wall, floor=floor)
    for x in range(0, X, 15):
        for z in range(0, Z, 15):
            for a in (0, 14):
                for b in (0, 14): g.box(x + a, 1, z + b, x + a, top, z + b, 'pine_heartwood') if (x + a in (0, X - 1) or z + b in (0, Z - 1)) else None
            for a, b in CORNERS: g.set(x + a, top - 1, z + b, lamps)


def dice(g, x, y, z, c, s=3): g.box(x, y, z, x + s - 1, y + s - 1, z + s - 1, f'{c}_concrete'); g.set(x + s // 2, y + s - 1, z + s // 2, 'white_concrete')


@room('shelf', 'bottom_board', kind='entrance')
def bottom_board(g):
    shelf(g); g.rug(3, 1, 3, 11, 11, 'red', 'yellow'); dice(g, 1, 1, 1, 'light_blue'); dice(g, 11, 1, 11, 'lime'); dice(g, 1, 1, 12, 'yellow', 2); g.mark(12, 1, 3, 'foe:front_half')


@room('shelf', 'train_set', cells=(2, 1))
def train_set(g):
    """A toy train on its round track. The wagons are cover."""
    shelf(g, floor='green_terracotta')
    for x in range(4, 26): g.set(x, 1, 3, 'rail[shape=east_west]') if x not in (6, 7, 8, 21, 22, 23) else None; g.set(x, 1, 11, 'rail[shape=east_west]') if x not in (6, 7, 8, 21, 22, 23) else None
    for x, c in ((10, 'red'), (14, 'yellow'), (18, 'blue')):
        g.box(x, 1, 6, x + 2, 1, 8, 'riveted_beam'); g.box(x, 2, 6, x + 2, 3 if c != 'red' else 4, 8, f'{c}_concrete')
    g.box(10, 5, 7, 10, 6, 7, 'black_concrete'); g.set(12, 2, 7, 'paper_lamp'); g.pyramid(3, 1, 12, 1, 2, 'green_wool'); g.pyramid(26, 1, 2, 1, 2, 'green_wool')
    for n, x, z in (('front_half', 7, 5), ('back_half', 22, 9), ('front_half', 24, 5), ('snapline', 5, 9)): g.mark(x, 1, z, f'foe:{n}')


@room('shelf', 'block_castle')
def block_castle(g):
    shelf(g, floor=mix(('light_blue_terracotta', 3), ('pine_board', 1)))
    for x, z, c in ((3, 3, 'red'), (10, 3, 'blue'), (3, 10, 'yellow'), (10, 10, 'lime')): g.box(x, 1, z, x + 1, 4, z + 1, f'{c}_concrete'); g.box(x, 5, z, x + 1, 5, z + 1, 'white_concrete')
    for z in (3, 11): g.box(5, 4, z, 9, 4, z, 'orange_concrete')
    for x in (3, 11): g.box(x, 4, 5, x, 4, 9, 'orange_concrete')
    for p in ((7, 1, 7), (12, 1, 7)): g.mark(*p, 'foe:back_half')
    g.mark(7, 1, 12, 'foe:trestle')


@room('shelf', 'glue_puddle', kind='trap')
def glue_puddle(g):
    """Somebody knocked the glue over. Jump from block to block, or walk slowly."""
    shelf(g); g.where(2, 1, 2, 12, 1, 12, lambda X, Y, Z: np.hypot(X - 7, Z - 7) < 5.4, 'glue_spill')
    for x, z, c in ((7, 4, 'red'), (4, 6, 'yellow'), (7, 7, 'blue'), (10, 6, 'lime'), (6, 10, 'orange'), (9, 10, 'pink')): g.set(x, 1, z, f'{c}_concrete')
    g.cyl(12, 1, 12, 1, 3, 'white_concrete'); g.mark(3, 1, 12, 'chest'); g.mark(7, 2, 7, 'foe:snapline')


@room('shelf', 'tea_party', kind='rest')
def tea_party(g):
    """The dolls have just left. The tea is still warm."""
    shelf(g, wall=mix(('pink_terracotta', 6), ('white_terracotta', 1)), floor='birch_planks'); g.rug(3, 1, 3, 11, 11, 'pink', 'white'); g.cyl(7, 1, 7, 2, 1, 'white_concrete'); g.set(7, 2, 7, 'two_cups'); g.set(6, 2, 7, 'cake')
    for x, z, f in ((4, 7, 'west'), (10, 7, 'east'), (7, 4, 'north'), (7, 10, 'south')): g.set(x, 1, z, f'birch_stairs[facing={f}]')
    g.bed(12, 1, 2, 'south', 'pink', 'birch', side=False); g.mark(2, 1, 2, 'chest')


@room('shelf', 'chess_board')
def chess_board(g):
    shelf(g, floor='white_concrete'); [g.set(x, 0, z, 'black_concrete') for x in range(1, 14) for z in range(1, 14) if (x + z) % 2]
    for x, z, c, h in ((3, 3, 'black', 4), (11, 3, 'black', 3), (5, 5, 'black', 2), (3, 11, 'white', 3), (11, 11, 'white', 4), (9, 9, 'white', 2)): m = f'{c}_concrete' if c == 'black' else 'smooth_quartz'; g.box(x, 1, z, x, h, z, m); g.set(x, h + 1, z, 'polished_blackstone_wall' if c == 'black' else 'diorite_wall')
    for p in ((7, 1, 4), (7, 1, 10)): g.mark(*p, 'foe:trestle')
    g.mark(11, 1, 7, 'foe:front_half')


@room('shelf', 'tin_soldiers', cells=(1, 2))
def tin_soldiers(g):
    """Two rows of tin soldiers stand still. What runs between them does not."""
    shelf(g, floor=mix(('red_terracotta', 5), ('pine_board', 1)))
    for z in (3, 11, 18, 26):
        for x in (3, 11): g.box(x, 1, z, x, 2, z, 'blue_concrete'); g.set(x, 3, z, 'red_concrete'); g.set(x, 4, z, 'terracotta'); g.set(x, 5, z, 'black_wool')
    for n, x, z in (('front_half', 7, 5), ('back_half', 7, 11), ('snapline', 7, 19), ('front_half', 7, 24)): g.mark(x, 1, z, f'foe:{n}')
    g.mark(12, 1, 15, 'chest')


@room('shelf', 'music_box', kind='treasure', doors='SEW')
def music_box(g):
    shelf(g, wall='stripped_dark_oak_wood', floor='dark_oak_planks'); [g.ring(x, 3, 5, 2, 'brass_trim', axis='x', t=2) for x in range(3, 12)]; [g.set(x, 5 + (x % 2), 5 - x % 3 + 1, 'gold_block') for x in range(3, 12, 2)]
    g.box(3, 1, 1, 11, 1, 2, 'polished_blackstone'); g.mark(3, 1, 12, 'chest'); g.mark(11, 1, 12, 'chest'); g.mark(7, 1, 9, 'foe:snapline')


@room('shelf', 'card_house')
def card_house(g):
    shelf(g, floor='green_wool')
    for x, z, s in ((3, 2, 'red'), (9, 2, 'black'), (3, 10, 'black'), (9, 10, 'red')): g.box(x, 1, z, x, 4, z + 2, 'white_concrete'); g.box(x + 2, 1, z, x + 2, 4, z + 2, 'white_concrete'); g.box(x, 5, z, x + 2, 5, z + 2, 'white_concrete'); [g.set(a, 3, z + 1, f'{s}_concrete') for a in (x, x + 2)]
    for p in ((7, 1, 4), (7, 1, 10)): g.mark(*p, 'foe:back_half')
    g.mark(3, 1, 7, 'foe:snapline')


@room('shelf', 'spinning_tops')
def spinning_tops(g):
    shelf(g)
    for x, z, c, d in ((3, 3, 'red', 'yellow'), (11, 4, 'blue', 'white'), (4, 11, 'lime', 'orange'), (11, 11, 'purple', 'pink')): g.set(x, 1, z, 'brass_trim'); g.disc(x, 2, z, 1, f'{c}_concrete'); g.disc(x, 3, z, 2, f'{d}_concrete'); g.disc(x, 4, z, 1, f'{c}_concrete'); g.set(x, 5, z, 'pine_heartwood')
    for n, x, z in (('front_half', 7, 4), ('front_half', 7, 10), ('back_half', 7, 7)): g.mark(x, 1, z, f'foe:{n}')


@room('shelf', 'toy_chest', kind='treasure', doors='NSW')
def toy_chest(g):
    """A chest as big as a room, and the good things are at its bottom."""
    shelf(g, wall='pine_board', floor=mix(('red_wool', 1), ('yellow_wool', 1), ('light_blue_wool', 1), ('pine_board', 3))); g.sphere(11, 3, 11, 2, 'red_wool'); g.box(10, 1, 2, 12, 2, 4, 'lime_concrete'); g.box(11, 3, 3, 12, 4, 4, 'orange_concrete'); g.line((3, 1, 11), (5, 5, 13), 'yellow_concrete')
    g.mark(12, 1, 7, 'chest'); g.mark(3, 1, 3, 'chest'); g.mark(7, 1, 7, 'foe:trestle')


@room('shelf', 'hook_shaft', kind='stair', walk='hook')
def hook_shaft(g):
    """No ladder: toy steps to the first board, and from there one pull at any ring above."""
    shelf(g, top=15); g.box(1, 8, 1, 13, 8, 13, BOARD); g.box(5, 8, 4, 9, 8, 10, 'air'); [g.box(1, 1, 12 - y, 2, y, 12 - y, c) for y, c in ((1, 'red_wool'), (2, 'yellow_wool'), (3, 'light_blue_wool'))]; g.railing([(3, 9, 3), (5, 9, 3)], 'oak_fence'); g.railing([(9, 9, 11), (11, 9, 11)], 'oak_fence')
    g.box(3, 4, 6, 4, 4, 8, BOARD); g.box(1, 4, 6, 2, 4, 8, 'pine_heartwood')
    for p in ((4, 6, 5), (12, 13, 7), (2, 13, 7), (7, 13, 2), (7, 13, 12)): g.set(*p, 'red_ring')
    g.box(4, 7, 5, 4, 7, 5, 'chain'); [g.set(x, 14, z, 'chain') for x, z in ((12, 7), (2, 7), (7, 2), (7, 12))]; g.floor(5, 1, 5, 9, 9, 'white_wool'); g.mark(12, 1, 12, 'foe:front_half'); g.mark(12, 9, 2, 'foe:back_half')


@room('shelf', 'top_shelf', cells=(2, 2), kind='miniboss', tall=True)
def top_shelf(g):
    """A round red carpet between giant toys. Room to dodge on every side."""
    shelf(g, top=15); g.disc(14, 0, 14, 11, 'red_wool'); g.ring(14, 0, 14, 11, 'yellow_wool'); g.disc(14, 0, 14, 2, 'yellow_wool')
    g.sphere(4, 4, 25, 3, 'red_wool'); g.ring(4, 4, 25, 3, 'white_wool'); dice(g, 1, 1, 1, 'light_blue', 4); dice(g, 24, 1, 1, 'yellow', 4); dice(g, 25, 5, 2, 'lime', 3); g.cyl(25, 1, 25, 2, 6, 'blue_concrete'); g.cone(25, 7, 25, 3, 4, 'red_concrete')
    for x, z in ((8, 8), (21, 8), (8, 21), (21, 21)): g.box(x, 11, z, x, 14, z, 'chain'); g.set(x, 10, z, 'lantern[hanging=true]')
    g.mark(14, 1, 14, 'miniboss')


# === The Giant Painting: every room is a picture of its own =============================================================
CANVAS = 'white_concrete'


def picture(g, wall=CANVAS, floor=CANVAS, sky=CANVAS, frame='gold_block', top=7):
    """A room painted on canvas. The frame runs along the ceiling, the light comes from behind it."""
    X, _, Z = g.size; g.hollow(0, 0, 0, X - 1, top, Z - 1, wall, floor=floor, roof=sky); g.walls(0, top, 0, X - 1, top, Z - 1, frame)
    for x, z in cells(g):
        for a, b in CORNERS: g.set(x + a, top, z + b, 'sea_lantern')


def blot(g, x, z, r, kind): g.where(x - r - 1, 1, z - r - 1, x + r + 1, 1, z + r + 1, lambda X, Y, Z: np.hypot(X - x, Z - z) < r + .3, f'{kind}_paint')


@room('painting', 'gold_frame', kind='entrance')
def gold_frame(g):
    picture(g, floor='parquet' if False else 'dark_oak_planks'); g.rug(5, 1, 1, 9, 13, 'red', 'yellow')
    for x, m in ((0, 'light_blue_concrete'), (14, 'lime_concrete')): g.box(x, 2, 2, x, 5, 4, m); g.box(x, 2, 10, x, 5, 12, m)
    g.mark(12, 1, 3, 'foe:inkling')


@room('painting', 'blue_sea')
def blue_sea(g):
    """Painted waves and a paper boat."""
    picture(g, wall='light_blue_concrete', sky='light_blue_concrete', floor=mix(('blue_concrete', 3), ('cyan_concrete', 2)))
    for z in (3, 11): [g.set(x, 1, z, 'light_blue_concrete') for x in (1, 2, 4, 10, 12, 13)]
    for k in range(-2, 3): g.box(11 + 0, 1, 7 + k, 12, 1, 7 + k, CANVAS)
    g.box(11, 2, 7, 11, 5, 7, 'pine_heartwood'); g.box(11, 3, 5, 11, 4, 6, CANVAS); blot(g, 4, 7, 1, 'blue')
    for n, x, z in (('inkling', 7, 4), ('inkling', 7, 10), ('thumbnail', 4, 12)): g.mark(x, 1, z, f'foe:{n}')


@room('painting', 'yellow_field', cells=(2, 1))
def yellow_field(g):
    picture(g, wall='light_blue_concrete', sky='light_blue_concrete', floor=mix(('yellow_concrete', 4), ('lime_concrete', 1)))
    for x in range(3, 27, 4): g.box(x, 1, 2, x, 2, 3, 'yellow_wool'); g.box(x, 1, 11, x, 2, 12, 'yellow_wool')
    for x in (10, 19): g.box(x, 1, 7, x, 4, 7, 'brown_concrete'); g.sphere(x, 5, 7, 1.5, 'green_concrete')
    g.where(13, 2, 0, 17, 6, 0, lambda X, Y, Z: np.hypot(X - 15, Y - 4) < 2.3, 'orange_concrete')
    for n, x, z in (('thumbnail', 5, 7), ('thumbnail', 14, 5), ('thumbnail', 24, 7), ('blunt', 14, 9)): g.mark(x, 1, z, f'foe:{n}')


@room('painting', 'red_hills', kind='trap')
def red_hills(g):
    """Red paint burns. A white path winds through it."""
    picture(g, wall='orange_concrete', sky='yellow_concrete', floor=CANVAS)
    for x, z, r in ((3, 3, 2), (11, 4, 2), (4, 11, 2), (11, 11, 2)): blot(g, x, z, r, 'red')
    g.mark(7, 1, 7, 'foe:inkling'); g.mark(13, 1, 8, 'chest')


@room('painting', 'fruit_bowl', kind='rest')
def fruit_bowl(g):
    """A still life: nothing moves here."""
    picture(g, wall='brown_concrete', sky='brown_concrete', floor='dark_oak_planks'); g.box(3, 1, 10, 11, 1, 12, 'pine_board'); g.box(4, 2, 10, 10, 2, 12, 'light_gray_concrete')
    for x, c in ((5, 'red'), (7, 'yellow'), (9, 'lime')): g.box(x, 3, 11, x, 4, 11, f'{c}_concrete')
    g.set(7, 1, 5, 'campfire[lit=true]'); g.set(5, 1, 5, 'pine_board_stairs[facing=west]'); g.set(9, 1, 5, 'pine_board_stairs[facing=east]'); g.mark(2, 1, 2, 'chest')


@room('painting', 'night_sky')
def night_sky(g):
    picture(g, wall=mix(('blue_concrete', 5), ('black_concrete', 2)), sky='black_concrete', floor='blue_terracotta'); [g.set(x, y, z, 'sea_lantern') for x, y, z in ((0, 5, 3), (0, 4, 11), (14, 5, 4), (14, 3, 12), (3, 5, 0), (11, 4, 0), (4, 4, 14))]
    g.sphere(11, 4, 10, 2, 'yellow_concrete'); g.sphere(10, 5, 9, 1, 'air'); g.pyramid(3, 1, 11, 2, 4, 'black_concrete')
    for n, x, z in (('blunt', 7, 5), ('blunt', 5, 7), ('inkling', 9, 5)): g.mark(x, 1, z, f'foe:{n}')


@room('painting', 'portraits', cells=(1, 2))
def portraits(g):
    """Long gallery. The eyes are painted, the things in front of them are not."""
    picture(g, wall='red_terracotta', floor='dark_oak_planks'); g.rug(6, 1, 2, 8, 27, 'red', 'yellow')
    for z in (4, 11, 18, 25):
        for x in (0, 14): g.box(x, 2, z - 1, x, 6, z + 1, 'gold_block'); g.box(x, 3, z, x, 5, z, 'pink_terracotta'); g.set(x, 5, z, 'black_concrete')
    for z in (8, 21): g.box(2, 1, z, 3, 1, z, 'dark_oak_slab'); g.box(11, 1, z, 12, 1, z, 'dark_oak_slab')
    for n, z in (('thumbnail', 5), ('inkling', 11), ('thumbnail', 19), ('inkling', 24)): g.mark(7, 1, z, f'foe:{n}')
    g.mark(12, 1, 15, 'chest')


@room('painting', 'pencil_sketch')
def pencil_sketch(g):
    """Not painted yet, only drawn."""
    picture(g, floor=mix((CANVAS, 9), ('light_gray_concrete', 1)), frame='gray_concrete')
    for x, z in ((3, 3), (11, 3), (3, 11), (11, 11)):
        for a, b in ((-1, -1), (1, -1), (-1, 1), (1, 1)): g.box(x + a, 1, z + b, x + a, 4, z + b, 'drawn_board')
        g.walls(x - 1, 4, z - 1, x + 1, 4, z + 1, 'drawn_board')
    g.line((5, 0, 7), (9, 0, 7), 'black_concrete')
    for n, x, z in (('blunt', 7, 4), ('blunt', 7, 10), ('thumbnail', 5, 7)): g.mark(x, 1, z, f'foe:{n}')


@room('painting', 'paint_pots', kind='treasure', doors='NES')
def paint_pots(g):
    picture(g, floor=mix((CANVAS, 6), ('light_blue_concrete', 1), ('red_concrete', 1), ('yellow_concrete', 1)))
    for x, z, c, h in ((3, 3, 'blue', 3), (3, 7, 'red', 4), (3, 11, 'yellow', 2)): g.cyl(x, 1, z, 1.6, h, 'riveted_beam'); g.disc(x, h, z, 1, f'{c}_concrete')
    g.mark(12, 1, 2, 'chest'); g.mark(12, 1, 12, 'chest'); g.mark(8, 1, 7, 'foe:inkling')


@room('painting', 'brush_rack', kind='treasure', doors='SEW')
def brush_rack(g):
    picture(g, floor='pine_board')
    for x, c in ((2, 'red'), (4, 'yellow'), (10, 'blue'), (12, 'lime')): g.box(x, 1, 2, x, 4, 2, 'pine_heartwood'); g.set(x, 5, 2, 'iron_block'); g.set(x, 6, 2, f'{c}_wool')
    g.mark(7, 1, 2, 'chest'); g.mark(12, 1, 12, 'chest'); g.mark(4, 1, 10, 'foe:thumbnail'); g.mark(9, 1, 5, 'foe:thumbnail')


@room('painting', 'ink_strokes')
def ink_strokes(g):
    """Thick black strokes stand like walls."""
    picture(g)
    for a, b in (((2, 1, 3), (5, 1, 5)), ((9, 1, 5), (12, 1, 2)), ((2, 1, 10), (5, 1, 9)), ((9, 1, 9), (12, 1, 12))): [g.line((a[0], y, a[2]), (b[0], y, b[2]), 'black_concrete') for y in (1, 2, 3)]
    for n, x, z in (('inkling', 7, 4), ('inkling', 7, 7), ('inkling', 7, 11)): g.mark(x, 1, z, f'foe:{n}')


@room('painting', 'rain_picture', kind='trap')
def rain_picture(g):
    """Blue paint drips from everywhere and makes you slow."""
    picture(g, wall='light_gray_concrete', sky='gray_concrete', floor='gray_concrete')
    for x, z, r in ((3, 4, 1), (10, 3, 2), (4, 10, 2), (11, 11, 1), (7, 7, 1)): blot(g, x, z, r, 'blue')
    for x, z in ((2, 7), (5, 2), (12, 7), (9, 12)): g.box(x, 4, z, x, 6, z, 'light_blue_stained_glass')
    for x, z in ((7, 3), (7, 11)): g.mark(x, 1, z, 'foe:blunt')
    g.mark(12, 1, 2, 'chest')


@room('painting', 'child_drawing')
def child_drawing(g):
    """A house with a smiling sun, as every child draws it."""
    picture(g, sky='light_blue_concrete', floor='lime_concrete'); g.box(9, 1, 9, 12, 3, 12, CANVAS); g.pyramid(10, 4, 10, 2, 3, 'red_concrete'); g.box(10, 1, 9, 10, 2, 9, 'brown_concrete')
    g.where(1, 2, 0, 5, 6, 0, lambda X, Y, Z: np.hypot(X - 3, Y - 4) < 2.4, 'yellow_concrete'); [g.set(x, 5, 0, 'black_concrete') for x in (2, 4)]; [g.set(x, 1, z, 'poppy') for x, z in ((2, 11), (4, 12), (3, 9))]; [g.set(x, 0, z, 'grass_block') for x, z in ((2, 11), (4, 12), (3, 9))]
    for n, x, z in (('thumbnail', 5, 5), ('thumbnail', 10, 5), ('blunt', 4, 7)): g.mark(x, 1, z, f'foe:{n}')


@room('painting', 'wet_corner', cells=(2, 2), kind='miniboss', tall=True)
def wet_corner(g):
    """Four wet blots along the walls, a wide clean floor between them."""
    picture(g, sky='light_blue_concrete', top=15); g.box(1, 0, 1, 28, 0, 28, CANVAS)
    for x, z, k in ((5, 5, 'blue'), (24, 5, 'red'), (5, 24, 'red'), (24, 24, 'blue')): blot(g, x, z, 3, k)
    for x, c in ((3, 'blue'), (10, 'yellow'), (18, 'red'), (25, 'lime')): g.box(x, 6, 0, x + 1, 14, 0, f'{c}_concrete'); g.box(x, 5 - x % 3, 29, x + 1, 14, 29, f'{c}_concrete')
    for x, z in ((8, 8), (21, 8), (8, 21), (21, 21)): g.box(x, 12, z, x, 14, z, 'chain'); g.set(x, 11, z, 'lantern[hanging=true]')
    g.mark(14, 1, 14, 'miniboss')

# === What one sees from afar =============================================================================================
@prefab('kiln_roof', (15, 8, 15), base=(7, 0, 7))
def kiln_roof(g): g.box(0, 0, 0, 14, 0, 14, 'patched_copper'); g.dome(7, 1, 7, 6.6, BRICK, t=1, h=5, inside=None); g.cyl(7, 5, 7, 1, 2, SOOT)


@prefab('shelf_roof', (15, 7, 15), base=(7, 0, 7))
def shelf_roof(g):
    g.box(0, 0, 0, 14, 0, 14, 'pine_heartwood[axis=x]'); g.box(1, 0, 1, 13, 0, 13, 'pine_board'); dice(g, 2, 1, 3, 'yellow'); dice(g, 9, 1, 8, 'red', 4); g.cyl(4, 1, 11, 1, 4, 'light_blue_concrete')


@prefab('painting_roof', (15, 3, 15), base=(7, 0, 7))
def painting_roof(g): g.box(0, 0, 0, 14, 0, 14, 'gold_block'); g.box(1, 0, 1, 13, 1, 13, 'white_concrete')


@prefab('kiln_entrance', (43, 44, 26), base=(21, 2, 14))
def kiln_entrance(g):
    """The front of an oven as big as a house, with five chimneys. All five smoke."""
    G = 2; g.box(2, 0, 0, 40, G, 23, mix(('coarse_dirt', 3), ('terracotta', 1), ('gravel', 1))); g.box(15, G, 3, 27, G, 23, TILES)
    g.where(5, G + 1, 0, 37, G + 20, 3, lambda X, Y, Z: ((X - 21) / 16.4) ** 2 + ((Y - G) / 19.) ** 2 <= 1, BRICK); g.where(5, G + 1, 3, 37, G + 20, 3, lambda X, Y, Z: abs(((X - 21) / 16.4) ** 2 + ((Y - G) / 19.) ** 2 - .93) < .07, 'patched_copper')
    g.where(13, G + 1, 1, 29, G + 10, 3, lambda X, Y, Z: ((X - 21) / 7.4) ** 2 + ((Y - G) / 9.) ** 2 <= 1, 'patched_copper'); g.where(13, G + 1, 1, 29, G + 9, 3, lambda X, Y, Z: ((X - 21) / 5.6) ** 2 + ((Y - G) / 7.4) ** 2 <= 1, 'air')
    g.box(16, G + 1, 0, 26, G + 7, 0, SOOT); g.box(20, G + 1, 0, 22, G + 3, 0, 'air'); [g.set(x, y, 0, 'shroomlight') for x, y in ((18, G + 5), (21, G + 6), (24, G + 5))]
    for x, z, h in ((5, 6, 24), (12, 4, 32), (21, 2, 38), (30, 4, 34), (37, 6, 22)):
        g.cone(x, G + 1 if x != 21 else G + 18, z, 3, h - (0 if x != 21 else 17), BRICK, r2=1.6); g.ring(x, G + h, z, 2, 'patched_copper'); g.box(x, G + h - 1, z, x, G + h + 1, z, 'air'); g.set(x, G + h - 1, z, 'hay_block'); g.set(x, G + h, z, 'campfire[lit=true,signal_fire=true]')
    for x in (13, 29): g.box(x, G + 1, 8, x, G + 1, 12, 'pine_board'); [g.set(x, G + 2, z, 'decorated_pot') for z in (8, 10, 12)]; g.lamp_post(x, G + 1, 16, 4, 'riveted_beam')
    g.crates(8, G + 1, 14, 5); g.mark(21, G + 1, 0, 'door'); g.mark(35, G + 1, 17, 'waystation')


@prefab('shelf_entrance', (61, 62, 42), base=(30, 30, 24))
def shelf_entrance(g):
    """No bridge. In front the ground stops, on the other side is the lowest board."""
    G = 30; g.box(0, 0, 4, 60, 61, 18, 'air'); [g.box(x, 0, 0, x + 13, 61, 41, 'air') for x in (0, 47)]; g.box(14, 0, 0, 46, G, 3, mix(('chalk_rock', 5), ('calcite', 1))); g.box(14, G, 0, 46, G, 3, BOARD); g.box(14, 8, 19, 46, G, 40, mix(('chalk_rock', 5), ('calcite', 1))); g.box(14, G, 19, 46, G, 40, mix(('grass_block', 5), ('sawdust', 1)))
    for x in (22, 38): g.box(x, G + 1, 0, x, G + 30, 1, 'pine_heartwood')
    for y in (8, 16, 24, 30): g.box(22, G + y, 0, 38, G + y, 2, 'pine_heartwood[axis=x]')
    g.box(23, G + 1, 0, 37, G + 7, 0, 'pine_board'); g.box(29, G + 1, 0, 31, G + 3, 0, 'air')
    for x, y in ((26, 12), (34, 12), (30, 20)): g.set(x, G + y - 3, 3, 'red_ring'); g.box(x, G + y - 2, 3, x, G + y - 1, 3, 'chain'); g.set(x, G + y, 3, 'pine_heartwood[axis=z]')
    g.sphere(26, G + 11, 1, 2, 'red_wool'); dice(g, 33, G + 9, 0, 'light_blue'); g.cyl(30, G + 17, 1, 1, 5, 'yellow_concrete'); dice(g, 25, G + 25, 0, 'lime')
    [g.set(x, G + 1, 19, 'oak_fence') for x in range(14, 47) if not 27 <= x <= 33]
    for x in (18, 44): g.lamp_post(x, G + 1, 22, 4, 'riveted_beam')
    g.mark(30, G + 1, 0, 'door'); g.mark(36, G + 1, 27, 'waystation')


@prefab('painting_entrance', (51, 52, 24), base=(25, 2, 12))
def painting_entrance(g):
    """A picture as big as a barn on its easel. The door is painted at its bottom."""
    G = 2; g.box(2, 0, 0, 48, G, 22, mix(('paper_turf', 6), ('chalk_rock', 1))); g.box(4, G + 1, 0, 46, G + 36, 1, 'gold_block'); g.box(5, G + 1, 0, 45, G + 35, 1, CANVAS); g.box(5, G + 14, 1, 45, G + 35, 1, mix(('light_blue_concrete', 7), (CANVAS, 1))); g.box(5, G + 1, 1, 45, G + 13, 1, 'lime_concrete')
    g.where(5, G + 10, 1, 45, G + 20, 1, lambda X, Y, Z: Y < G + 14 + 4 * np.sin(X / 6.5), 'green_concrete'); g.where(33, G + 24, 1, 43, G + 34, 1, lambda X, Y, Z: np.hypot(X - 38, Y - G - 29) < 3.6, 'yellow_concrete')
    g.box(10, G + 6, 1, 17, G + 12, 1, 'red_concrete'); g.where(8, G + 13, 1, 19, G + 18, 1, lambda X, Y, Z: abs(X - 13.5) <= 6 - (Y - G - 13), 'brown_concrete'); g.box(13, G + 6, 1, 14, G + 9, 1, 'brown_concrete'); g.box(11, G + 9, 1, 11, G + 10, 1, 'yellow_concrete'); g.box(16, G + 9, 1, 16, G + 10, 1, 'yellow_concrete')
    g.box(22, G + 1, 1, 28, G + 6, 1, 'brown_concrete'); g.box(23, G + 1, 1, 27, G + 5, 1, 'orange_concrete'); g.box(24, G + 1, 0, 26, G + 3, 1, 'air')
    for a, b in ((8, 14), (42, 36)): g.line((a, G + 1, 5), (b, G + 46, 1), 'pine_heartwood', r=.8)
    g.box(4, G, 2, 46, G, 4, 'pine_board')
    for x, z, c in ((10, 14, 'blue'), (42, 14, 'red'), (14, 18, 'yellow')): g.cyl(x, G + 1, z, 2, 3, 'riveted_beam', t=1); g.disc(x, G + 3, z, 1.2, f'{c}_concrete')
    g.path([(25, G, 2), (25, G, 22)], CANVAS, 5); [g.lamp_post(x, G + 1, 10, 4, 'riveted_beam') for x in (20, 30)]; g.mark(25, G + 1, 0, 'door'); g.mark(34, G + 1, 16, 'waystation')


spread('toy_dump', ['toy_dump'], zones=['pine_islands', 'rope_islands'])
dungeon('kiln', rooms=(8, 11), floors=(1, 2), depth=0, outside='kiln_entrance', roof='kiln_roof', zones=['rope_islands'], wall='bricks', stairs='bricks', boss='overdone')
dungeon('shelf', rooms=(8, 10), floors=(4, 4), depth=0, pad=2, outside='shelf_entrance', roof='shelf_roof', zones=['pine_islands'], wall='pine_board', stairs='pine_board', boss='do_not_wind')
dungeon('painting', rooms=(8, 11), floors=(1, 1), depth=0, outside='painting_entrance', roof='painting_roof', zones=['paper_islands'], wall='white_concrete', stairs='smooth_quartz', boss='wet_paint')
