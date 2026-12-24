from wk import *
import math
import numpy as np

GREEN, GILT, WINE, PAPER, BRASS = '#2f5a46', '#b79a5b', '#6b2a3a', '#efe9dc', '#c79a4a'
HANNE = person('#c9b0a8', '#c9d6de', '#7a5a50', '#4a3a38', style='coat', hair_style='bun', age='old', extra=[P('shawl', (0, 24, 0), [B((-7, -7, -4), (14, 9, 8), '#8a4a3a', 'cloth'), B((-7.4, -1, -4.4), (15, 3, 9), '#dfeaf0', 'fur')], parent='body', role='body')])
EDMUND = person('#d8b095', '#5a5048', '#5d6f7a', '#3a444c', style='coat', hair_style='short', extra=[P('plumb', (0, 22, -4), [B((-.5, -11, -.5), (1, 11, 1), PAPER, 'plain'), B((-1.5, -15, -1.5), (3, 4, 3), GILT, 'metal')], parent='body', role='sway'), P('level', (-7, 20, 0), [B((-2, -1, -7), (3, 3, 14), '#c79a4a', 'metal')], parent='body', role='body')])
RUTH = person('#e2c4b0', '#b9b4c0', '#2a3a5f', '#1f2a44', style='dress', hair_style='bun', age='old', extra=[P('crown', (0, 32, 0), [B((-3, 0, -3), (6, 1.5, 6), GILT, 'metal')], parent='head', role='body'), P('keys', (6, 13, -2), [B((-1, -5, -1), (3, 5, 1), BRASS, 'metal')], parent='body', role='sway')])
WALTER = person('#d2ab8e', '#8a8478', '#4a5248', '#2f3530', style='coat', hair_style='beard', extra=[P('book', (-6, 17, -6), [B((-5, -1, -4), (10, 2, 8), '#6b4a30', 'wood'), B((-4.5, 1, -3.5), (9, .6, 7), PAPER, 'letters')], parent='body', role='body')])
ABEL = person('#cbb3a0', '#a8a49a', '#6f7178', '#55585f', style='uniform', hat='#4a4d55', extra=[P('ring', (6, 13, -2), [B((-2, -5, -1), (5, 5, 1), GILT, 'metal'), B((-1, -9, -1), (1, 5, 1), BRASS, 'metal'), B((1, -8, -1), (1, 4, 1), BRASS, 'metal')], parent='body', role='sway')])
DINAH = person('#b98a6a', '#8a3a24', '#c79a4a', '#5a4632', style='apron', hair_style='long', extra=[P('rope', (0, 20, 0), [B((-7, -8, -3.6), (14, 3, 7.4), '#d8c8a0', 'cloth')], parent='body', role='body'), P('plaster', (0, 26, -4.5), [B((1, 1, -.4), (3, 1, .6), '#f2e6d0', 'cloth')], parent='head', role='body')])

BRICK = mix(('ledger_brick', 8), ('smooth_sandstone', 1), ('calcite', 1))
OLD = mix(('ledger_brick', 5), ('cold_hearthstone', 2), ('smooth_sandstone', 1), ('andesite', 1))
STONE = mix(('cold_hearthstone', 6), ('andesite', 1), ('smooth_stone', 1))
CRACKED = mix(('cold_hearthstone', 5), ('cracked_stone_bricks', 3), ('andesite', 2), ('cobblestone', 1))
SHEETS = mix(('ward_wall', 6), ('blue_terracotta', 1), ('gray_terracotta', 1))
PATH = mix(('ledger_brick', 4), ('smooth_sandstone', 2), ('packed_mud', 1))
CANDLES = 'candle[candles=3,lit=true]'
MEANT = [('*', (0, 38, 0, 0, 38, 0), 'hangs:chain', 'the big lamps hang from the seat of the chair'),
         ('*', (1, 15, 0, 1, 15, 0), 'loose:hall_light', 'the light inside the glass of a big lamp'),
         ('*', (-7, 15, -7, 7, 36, 7), 'loose:shroomlight loose:stained_glass', 'a freed lamp has burst'),
         ('court_roads', None, 'hangs:post_door', 'doors in the wall of the shaft, and none of them leads where one wants to go'),
         ('dead_letters', None, 'loose:letter_peat', 'post flies out of the roof'),
         ('court_roads', (-14, 4, 59, 14, 4, 59), 'loose:gilt_moulding', 'lies on a sorting door, which is two blocks high'),
         ('surveyors_camp', None, 'hangs:grid_post', 'thin posts, each stands on the one below'),
         ('chair_hall', None, 'edge:state_timber', 'the bridge of two planks between the crowns, a dare. 8 to 16 deep, onto the back of the chair'),
         ('chair_hall', (-40, 200, -70, 40, 210, -50), 'edge:gilt_moulding', 'the top of the chair itself, no way leads there')]
N, S_, E_, W_ = 'north', 'south', 'east', 'west'
toward = lambda dx, dz: ('east' if dx > 0 else 'west') if abs(dx) > abs(dz) else ('south' if dz > 0 else 'north')
face = lambda id, f: f'{id}[facing={f}]'


def sconce(g, x, y, z, f):
    """A lamp on a gilt bracket. (x, z) is the first cell in front of the wall."""
    g.set(x, y, z, 'gilt_moulding_slab[type=top]'); g.set(x, y + 1, z, 'lantern')


def candelabra(g, x, y, z, h=3):
    g.box(x, y, z, x, y + h - 1, z, 'gilt_moulding_wall'); g.set(x, y + h, z, 'hall_light')
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)): g.soft(x + a, y + h - 1, z + b, 'gilt_moulding_wall'); g.soft(x + a, y + h, z + b, CANDLES)


def cabinet(g, x, y, z, f, h=3, w=3):
    """Card cabinets: drawers all the way up."""
    a, b = (1, 0) if f in (N, S_) else (0, 1)
    for i in range(w):
        for j in range(h): g.set(x + a * i, y + j, z + b * i, mix((face('barrel', f), 4), ('chiseled_bookshelf[facing=%s,slot_1_occupied=true,slot_4_occupied=true]' % f, 1)))


# --- small things for the park ----------------------------------------------------------------------------------------
@prefab('hedge_ball', (5, 6, 5))
def hedge_ball(g): g.sphere(2, 3, 2, 2.2, 'azalea_leaves[persistent=true]'); g.set(2, 1, 2, 'oak_log'); g.set(2, 5, 2, 'flowering_azalea_leaves[persistent=true]')
@prefab('park_bench', (5, 3, 3))
def park_bench(g): [g.set(x, 1, 1, 'waxed_parquet_stairs[facing=south]') for x in (1, 2, 3)]; g.set(0, 1, 1, 'gilt_moulding_wall'); g.set(4, 1, 1, 'gilt_moulding_wall')
@prefab('park_lamp', (3, 7, 3))
def park_lamp(g): g.set(1, 1, 1, 'gilt_moulding'); g.box(1, 2, 1, 1, 4, 1, 'gilt_moulding_wall'); g.set(1, 5, 1, 'hall_light'); g.set(1, 6, 1, 'gilt_moulding_slab[type=bottom]')
@prefab('visitor_statue', (3, 8, 3))
def visitor_statue(g): g.box(0, 1, 0, 2, 1, 2, 'ledger_brick'); g.box(1, 2, 1, 1, 3, 1, 'cold_hearthstone'); g.set(1, 4, 1, 'cold_hearthstone_wall'); g.set(0, 4, 1, 'cold_hearthstone_slab[type=top]'); g.set(2, 4, 1, 'cold_hearthstone_slab[type=top]'); g.set(1, 5, 1, 'skeleton_skull[rotation=8]'); g.set(1, 2, 0, 'petition_heap')
@prefab('cold_hearthside', (7, 9, 5))
def cold_hearthside(g): g.box(1, 1, 3, 5, 4, 3, STONE); g.box(2, 5, 3, 4, 8, 3, STONE); g.set(3, 1, 2, face('cold_fire', N)); g.box(1, 0, 1, 5, 0, 2, 'cold_hearthstone'); g.set(1, 1, 1, face('visitor_chair', E_)); g.set(5, 1, 2, 'snow[layers=3]'); g.set(4, 1, 0, 'snow[layers=1]')
@prefab('sunk_slab', (9, 6, 9))
def sunk_slab(g):
    for x in range(9):
        for z in range(9):
            if (x - 4) ** 2 + (z - 4) ** 2 < 17: h = round((x - 4) * .35); g.box(x, 0, z, x, 1 + h if 1 + h > 0 else 0, z, CRACKED)
@prefab('broken_column', (3, 9, 3))
def broken_column(g): g.box(0, 1, 0, 2, 1, 2, 'ledger_brick'); g.box(1, 2, 1, 1, 2 + int(g.rng.integers(2, 6)), 1, 'quartz_pillar'); g.set(2, 2, 0, 'ledger_brick_slab[type=bottom]')
@prefab('bare_tree', (9, 13, 9))
def bare_tree(g): g.tree(4, 1, 4, 'dead', 8)
@prefab('chimney_alone', (7, 22, 7))
def chimney_alone(g):
    g.box(1, 0, 1, 5, 3, 5, OLD); g.box(2, 4, 2, 4, 17, 4, OLD); g.box(1, 18, 1, 5, 18, 5, 'gilt_moulding'); g.box(2, 19, 2, 4, 20, 4, 'cold_hearthstone_wall'); g.arch(3, 1, 5, 3, 3, None, S_, 2); g.set(3, 1, 4, face('cold_fire', S_))
@prefab('bed_on_the_lawn', (5, 5, 6))
def bed_on_the_lawn(g): g.set(2, 1, 1, face('ward_bed', N) if g.rng.random() < .5 else face('ward_bed_empty', N)); g.set(3, 1, 3, 'barrel[facing=up]'); g.set(3, 2, 3, CANDLES); g.set(1, 1, 3, 'evening_poppy')
@prefab('card_cabinet', (5, 6, 3))
def card_cabinet(g): cabinet(g, 1, 1, 1, S_, 4); g.box(1, 5, 1, 3, 5, 1, 'waxed_parquet_slab[type=bottom]'); g.set(4, 1, 1, 'petition_heap'); g.set(2, 1, 2, 'petition_heap')
@prefab('night_willow', (13, 13, 13))
def night_willow(g): g.tree(6, 1, 6, 'willow', 8, leaves='flowering_azalea_leaves'); g.set(6, 1, 5, 'evening_poppy')
@prefab('candle_ring', (5, 3, 5))
def candle_ring(g): [g.set(2 + a, 1, 2 + b, CANDLES) for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2), (1, 1), (-1, -1))]; g.set(2, 1, 2, 'petition_heap')
@prefab('washing_line', (11, 5, 3))
def washing_line(g):
    for x in (0, 10): g.box(x, 1, 1, x, 4, 1, 'oak_fence')
    for x in range(1, 10):
        g.set(x, 4, 1, 'chain[axis=x]')
        if x % 4: g.box(x, 2, 1, x, 3, 1, 'white_stained_glass_pane' if x < 4 else 'light_blue_stained_glass_pane' if x > 8 else 'white_stained_glass_pane')
@prefab('signpost', (5, 8, 5))
def signpost(g):
    g.box(2, 1, 2, 2, 6, 2, 'waxed_parquet_wall')
    for y, (a, b), w in ((6, (1, 0), 'oak'), (5, (-1, 0), 'spruce'), (5, (0, 1), 'birch'), (4, (0, -1), 'oak'), (3, (1, 0), 'birch')): g.set(2 + a, y, 2 + b, f'{w}_trapdoor[facing={toward(a, b)},open=true,half=bottom]')
    g.set(2, 7, 2, 'lantern')
@prefab('door_alone', (5, 6, 3))
def door_alone(g): g.box(1, 0, 0, 3, 0, 2, 'ledger_brick'); g.arch(2, 1, 1, 1, 2, 'gilt_moulding'); g.door(2, 1, 1, ('dark_oak', 'spruce', 'birch')[int(g.rng.integers(3))])
@prefab('bridge_nowhere', (7, 10, 23))
def bridge_nowhere(g): g.bridge((3, 1, 21), (3, 6, 4), 'ledger_brick', 3, 'gilt_moulding_wall', sag=-1); g.box(2, 0, 8, 4, 3, 9, OLD); g.box(2, 0, 4, 4, 5, 5, OLD); g.set(3, 8, 4, 'lantern')
@prefab('milestone', (3, 4, 3))
def milestone(g): g.set(1, 1, 1, 'cold_hearthstone'); g.set(1, 2, 1, 'cold_hearthstone_slab[type=bottom]'); g.set(0, 1, 1, 'fern')
@prefab('chalk_tree', (9, 12, 9))
def chalk_tree(g):
    g.box(4, 1, 4, 4, 5, 4, 'chalk_line'); g.ring(4, 7, 4, 3, 'chalk_line'); g.ring(4, 7, 4, 3, 'chalk_line', axis='x'); g.ring(4, 7, 4, 3, 'chalk_line', axis='z')
@prefab('chalk_house', (11, 10, 9))
def chalk_house(g):
    for x in (1, 9):
        for z in (1, 7): g.box(x, 1, z, x, 4, z, 'chalk_line')
    for x in (1, 9): g.line((x, 5, 1), (x, 8, 4), 'chalk_line'); g.line((x, 5, 7), (x, 8, 4), 'chalk_line')
    g.box(1, 8, 4, 9, 8, 4, 'chalk_line'); g.box(1, 5, 1, 9, 5, 1, 'chalk_line'); g.box(1, 5, 7, 9, 5, 7, 'chalk_line'); g.box(5, 1, 7, 5, 3, 7, 'chalk_line'); g.box(7, 1, 7, 7, 3, 7, 'chalk_line')
@prefab('paper_fold', (9, 6, 7))
def paper_fold(g):
    for x in range(9):
        for z in range(7):
            h = 4 - abs(x - 4)
            if h > 0: g.set(x, h, z, f'margin_paper_stairs[facing={"east" if x < 4 else "west"}]' if x != 4 else 'margin_paper')
@prefab('green_strip', (11, 3, 7))
def green_strip(g): [g.set(x, 0, z, 'green_paint') for x in range(11) for z in range(7) if g.noise(x, z, 4) > -.45]; g.set(5, 1, 3, 'cauldron'); g.set(7, 1, 2, 'queue_daisy')


# --- buildings anywhere -----------------------------------------------------------------------------------------------
@build('waiting_room', size=(15, 11, 13))
def waiting_room(g):
    g.hollow(1, 0, 1, 13, 6, 10, BRICK, floor='waxed_parquet', roof='waxed_parquet'); g.hip(1, 7, 1, 13, 10, 'brass_tile', top=9)
    for x in (4, 10): g.window(x, 2, 10, 1, 3, S_, 'ward_glass', 'gilt_moulding')
    g.arch(7, 1, 10, 1, 2, 'gilt_moulding'); g.door(7, 1, 10, 'dark_oak'); g.box(6, 0, 11, 8, 0, 12, 'ledger_brick')
    for x in range(3, 12):
        if x != 7: g.set(x, 1, 2, face('visitor_chair', S_))
    for z in (4, 5, 6): g.set(2, 1, z, face('visitor_chair', E_))
    for x, k in ((3, 'c'), (5, 'g'), (9, 'f')): g.set(x, 1, 4 if k != 'f' else 3, face(f'waiting_{k}', S_))
    g.rug(5, 1, 5, 9, 8, 'wine_carpet'); g.set(12, 1, 5, 'dark_oak_planks'); g.set(12, 2, 5, face('desk_bell', W_)); g.set(12, 1, 6, 'dark_oak_planks'); g.set(12, 2, 6, 'petition_heap'); g.set(7, 1, 2, 'petition_heap'); g.set(12, 1, 3, 'hat_stand')
    g.hanging_lamp(7, 5, 5, 1, 'hall_light'); g.mark('chest:waiting_room', 12, 1, 9); g.mark('sign:Please take a seat. You will be called.', 7, 3, 2); g.mark('point:waiting_petition', 3, 1, 8); g.mark('mob:footstool', 9, 1, 7)


@build('puppet_balcony', size=(13, 22, 13))
def puppet_balcony(g):
    g.hollow(2, 0, 2, 10, 16, 9, BRICK, floor='waxed_parquet'); g.box(2, 8, 2, 10, 8, 9, 'waxed_parquet'); g.hip(2, 17, 2, 10, 9, 'frost_tile')
    g.arch(6, 1, 9, 1, 3, 'gilt_moulding'); g.arch(6, 9, 9, 3, 4, 'gilt_moulding'); g.balcony(6, 8, 10, 7, 3, S_, 'ledger_brick', 'gilt_moulding_wall'); g.banner(3, 15, 10, 'wine_cloth', S_, 6, 0, 'gilt_moulding'); g.banner(9, 15, 10, 'green_baize', S_, 6, 0, 'gilt_moulding')
    g.ladder(3, 1, 3, 8, S_); g.set(3, 9, 3, 'air'); g.set(3, 8, 3, 'ladder[facing=south]'); g.hanging_lamp(6, 15, 5, 2, 'hall_light'); g.hanging_lamp(6, 7, 5, 1, 'hall_light')
    cabinet(g, 5, 1, 3, S_, 3); g.set(9, 1, 4, 'hat_stand'); g.set(8, 9, 4, face('visitor_chair', S_)); g.set(9, 9, 4, 'gilt_moulding'); g.set(9, 10, 4, CANDLES)
    g.mark('mob:stand_in:2', 6, 9, 11); g.mark('chest:palace', 4, 9, 7); g.mark('mob:stand_in', 6, 1, 6)


@build('coronation', size=(25, 10, 17))
def coronation(g):
    g.floor(0, 0, 0, 24, 16, 'waxed_parquet', border='gilt_moulding'); g.box(9, 1, 1, 15, 1, 4, 'ledger_brick'); g.box(10, 2, 1, 14, 2, 3, 'wine_cloth'); g.stairs(12, 1, 5, 1, 'ledger_brick', N, 3); g.set(12, 3, 2, 'dust_sheet'); g.set(12, 4, 2, 'dust_sheet'); g.set(11, 3, 2, CANDLES); g.set(13, 3, 2, CANDLES)
    for x in (0, 24):
        for z in (0, 8, 16): g.box(x, 1, z, x, 5, z, 'quartz_pillar'); g.set(x, 6, z, 'hall_light')
    for z in (8, 12):
        g.box(3, 1, z, 21, 1, z, 'smooth_quartz_slab[type=top]')
        for x in range(3, 22, 2):
            g.set(x, 1, z - 1, face('visitor_chair', S_)); g.set(x, 1, z + 1, face('visitor_chair', N)); g.set(x, 2, z, ('cake', CANDLES, 'flower_pot', 'potted_dandelion')[(x // 2 + z) % 4])
    g.rug(11, 1, 6, 13, 7, 'wine_carpet'); g.mark('chest:coronation', 12, 1, 14); g.mark('mob:candlecrab:2', 6, 1, 14); g.mark('mob:train', 18, 1, 14); g.mark('point:coronation_petition', 20, 1, 5)


@build('gate_lodge', size=(17, 17, 13))
def gate_lodge(g):
    for x in (2, 14): g.tube(x, 0, 6, 2.4, 11, BRICK); g.cone(x, 11, 6, 3.4, 5, 'night_tile'); g.set(x, 9, 9, 'gilt_moulding_wall'); g.set(x, 8, 9, 'lantern[hanging=true]'); g.arch(x, 1, 8, 1, 2, None); g.light(x, 3, 6, 12)
    g.box(5, 6, 5, 11, 8, 7, BRICK); g.box(5, 9, 5, 11, 9, 7, 'gilt_moulding'); g.arch(8, 1, 7, 5, 6, 'gilt_moulding', S_, 3); g.box(5, 0, 0, 11, 0, 12, PATH); g.set(8, 7, 8, 'gilt_moulding'); g.mark('mob:doorward', 8, 1, 6); g.mark('chest:waiting_room', 4, 1, 10)


@build('lost_property', size=(17, 12, 15))
def lost_property(g):
    g.house(1, 0, 1, 15, 12, 5, BRICK, 'dark_oak_log', 'brass_tile', 'cold_hearthstone', 'waxed_parquet', S_, furnish=False, smoke=False)
    for z in (3, 5, 7): g.shelf(3, 1, z, 3, 3, S_, mix(('barrel[facing=south]', 3), ('bookshelf', 1), ('wine_cloth', 1)))
    for z in (3, 5): g.shelf(13, 1, z, 3, 3, S_, mix(('barrel[facing=south]', 3), ('green_baize', 1), ('chiseled_bookshelf[facing=south]', 1)))
    g.box(6, 1, 8, 10, 1, 8, 'waxed_parquet'); g.set(8, 2, 8, 'desk_bell'); g.set(12, 1, 9, 'hat_stand'); g.set(4, 1, 10, 'practice_dummy'); g.box(2, 7, 6, 14, 7, 6, 'dark_oak_log[axis=x]'); g.hanging_lamp(8, 6, 6, 2, 'hall_light')
    g.mark('sign:Lost property. If it is a person, please ask twice.', 8, 3, 9); g.mark('chest:lost_property', 8, 1, 3); g.mark('point:lost_petition', 13, 1, 9); g.mark('mob:errand', 6, 1, 5)


@build('peat_cutting', size=(23, 12, 19), base=(11, 5, 9))
def peat_cutting(g):
    for i, d in enumerate((1, 2, 3, 4)): g.box(3 + i * 2, 5 - d, 3 + i, 21 - i, 5, 16 - i, 'air'); g.box(3 + i * 2, 4 - d + (0 if d else 1), 3 + i, 21 - i, 4 - d, 16 - i, 'letter_peat')
    for x, z in ((1, 2), (1, 8), (22, 5), (22, 12)): g.box(x, 6, z, x, 7 + (z % 3), min(18, z + 2), mix(('letter_peat', 4), ('birch_planks', 1)))
    g.line((3, 6, 14), (9, 2, 12), 'oak_planks'); g.box(14, 1, 9, 16, 1, 11, 'petition_heap'); g.lamp_post(20, 6, 1, 3, lamp='lantern'); g.lamp_post(2, 6, 17, 3, lamp='lantern'); g.set(12, 1, 8, 'lantern')
    g.mark('chest:peat', 11, 1, 10); g.mark('point:peat_cutting', 13, 1, 8); g.mark('mob:backlog', 14, 1, 7)


# --- arrival ----------------------------------------------------------------------------------------------------------


# --- how everything big here is made ----------------------------------------------------------------------------------
FIX = {}


def fixed(id, size, corner, ground=2):
    """A building that always stands at the same place seen from the arrival. corner: where its cell (0, 0) lies, x east and z south of the stone."""
    FIX[id] = (corner, size, ground)
    return build(id, size=size, base=(size[0] // 2, ground, size[2] // 2))


def stand(id, name, rise=None, site_id=None, **k):
    (x, z), size, ground = FIX[id]; site(id, name, 0, at=(x + size[0] // 2, z + size[2] // 2), id=site_id or id, **({'rise': rise} if rise is not None else {}), **k)


STATE = mix(('state_timber', 9), ('stripped_oak_wood', 1))
CREAM = mix(('ledger_brick', 8), ('smooth_sandstone', 1), ('calcite', 1))


def skin(g, x0, y0, z0, x1, y1, z1, trim='gilt_moulding', lit=.62, bay=9, storey=9, glow='lit_window', dark='dark_window', faces='nsew', seed=1, band=None, tall=False, pier='ledger_brick'):
    """Turns the sides of a solid block into a palace front: pillars, storeys, cornices and hundreds of windows, some of them lit."""
    band = band or trim; mid = bay // 2; w = max(1, bay // 2 - 3) if bay > 7 else 0 if bay < 7 else 1; top = storey - 3
    for n, f in enumerate(faces):
        long, wall, out = ((x0, x1), {'n': z0, 's': z1}.get(f), {'n': -1, 's': 1}.get(f)) if f in 'ns' else ((z0, z1), {'w': x0, 'e': x1}[f], {'w': -1, 'e': 1}[f])
        U, Y = (a.ravel() for a in np.meshgrid(np.arange(long[0], long[1] + 1), np.arange(y0, y1 + 1), indexing='ij')); L = long[1] - long[0] + 1; many = max(1, L // bay); pad = (L - many * bay) // 2
        u = U - long[0] - pad; b, k = u // bay, u % bay; s, h = (Y - y0) // storey, (Y - y0) % storey; inside = (u >= 0) & (u < many * bay)
        at = lambda q, d, m: g.put(U[q] if f in 'ns' else np.full(q.sum(), wall + out * d), Y[q], np.full(q.sum(), wall + out * d) if f in 'ns' else U[q], m)
        full = (Y - y0) // storey * storey + storey <= y1 - y0 + 1; hole = inside & full & (abs(k - mid) <= w) & (h >= 2) & ((h <= top) | (h == top + 1) & (abs(k - mid) < w + (w == 0)))
        if tall: hole = inside & full & (abs(k - mid) <= w) & ((s % 2 == 0) & (h >= 2) | (s % 2 == 1) & (h <= top) & ((h < top) | (abs(k - mid) < w)))
        frame = inside & full & ~hole & (abs(k - mid) <= w + 1) & (h >= 1) & (h <= top + 1); r = np.random.default_rng(seed * 97 + n).random((many + 2, 60)); on = r[np.clip(b, 0, many), np.clip(s // 2 if tall else s, 0, 59)] < lit
        at(frame, 0, trim); at(hole, 0, 'air'); at(hole & on, -1, glow); at(hole & ~on, -1, dark)
        if pier:
            at((~inside | (k == 0) | (k == bay - 1)) & (h != storey - 1), 1, pier); at((h == storey - 1), 1, band)
            at((h == 1) & inside & full & (abs(k - mid) <= w), 1, 'gilt_moulding_slab[type=top]'); q = (h == storey - 1) & (s % 3 == 2); at(q, 2, 'gilt_moulding')


def block_house(g, x0, y0, z0, x1, z1, floors, wall=CREAM, roof='palace_roof', pitch=1.2, top=99, seed=1, storey=7, bay=7, lit=.6, trim='gilt_moulding', faces='nsew', **k):
    """One solid palace of the city around the throne."""
    y1 = y0 + floors * storey - 1; g.box(x0, y0, z0, x1, y1, z1, wall); skin(g, x0, y0, z0, x1, y1, z1, trim=trim, lit=lit, bay=bay, storey=storey, seed=seed, faces=faces, **k)
    if roof: g.hip(x0 - 1, y1 + 1, z0 - 1, x1 + 1, z1 + 1, roof, pitch=pitch, top=top)
    return y1


STONES = [(40, 'deepslate_bricks'), (75, 'cold_hearthstone'), (110, mix(('andesite', 2), ('cold_hearthstone', 1))), (150, mix(('ledger_brick', 3), ('andesite', 1))), (185, 'ledger_brick'), (999, 'calcite')]


def giant(g, body, x, y, z, k=1.4, facing='south', gold=('#b79a5b', '#c79a4a', '#e0b84a')):
    """A person of this world as a statue. Feet at y, k blocks for every pixel."""
    turn = {'south': lambda a, c: (-a, -c), 'north': lambda a, c: (a, c), 'east': lambda a, c: (-c, a), 'west': lambda a, c: (c, -a)}[facing]
    for p in body:
        for b in p['boxes']:
            o = [p['at'][i] + b['o'][i] for i in range(3)]; e = [o[i] + b['s'][i] for i in range(3)]; (ax, az), (bx, bz) = turn(o[0], o[2]), turn(e[0], e[2])
            lo = [x + min(ax, bx) * k, y + o[1] * k, z + min(az, bz) * k]; hi = [x + max(ax, bx) * k, y + e[1] * k, z + max(az, bz) * k]; c = b['color']; v = [int(c[i:i + 2], 16) for i in (1, 3, 5)]; lum = .3 * v[0] + .59 * v[1] + .11 * v[2]
            m = 'gilt_moulding' if c in gold else next(m for t, m in STONES if lum < t); r = [(round(a), max(round(a), round(q) - 1)) for a, q in zip(lo, hi)]; g.box(r[0][0], r[1][0], r[2][0], r[0][1], r[1][1], r[2][1], m)
    f = turn(0, -4.6); s = turn(1, 0); s = (abs(s[0]), abs(s[1])); hy = y + 27.4 * k   # closed, tired eyes
    for side in (-1, 1):
        a = (x + f[0] * k + s[0] * side * 2.1 * k, z + f[1] * k + s[1] * side * 2.1 * k); [g.set(a[0] + s[0] * i, hy + (0 if abs(i) < 1.2 else .8), a[1] + s[1] * i, 'blackstone') for i in (-1, 0, 1)]


def drape(g, x, y, z, h, w=3, cloth='wine_cloth', trim='gilt_moulding', facing='south', seal=True):
    """A banner as long as a street, with a swallow tail and the seal of the chair."""
    f = g._frame(x, y, z, facing)
    for i in range(-w, w + 1):
        n = h - (w - abs(i)); g.fill([f(i, -j) for j in range(n)], trim if abs(i) == w else cloth); g.set(*f(i, -n), trim); g.set(*f(i, 1), trim)
    for j in range(8, h - 8, 14):
        if seal and w > 2: g.fill([f(a, -j - b) for a, b in ((-1, 0), (-1, 1), (-1, 2), (-1, 3), (-1, 4), (0, 2), (1, 2), (1, 3), (1, 4))], trim)


# --- the throne -------------------------------------------------------------------------------------------------------
# The chair of the Worldsmith, eight times eight times as large, made of palace. The real one stands on its seat.
TX, TZ, TG, SEAT = 110, 246, 2, 58          # where the stone of the arrival lies in this grid, the ground, the seat
CZ = 69                                     # middle of the round floor on the seat


@fixed('chair_hall', (221, 238, 170), (-110, -246))
def chair_hall(g):
    G, S, cx, cz = TG, SEAT, TX, CZ
    wood = dict(trim='gilt_moulding', pier='state_timber', band='ledger_brick')
    # the hill of palaces around its feet, higher towards the legs
    for i, (x0, z0, x1, z1, y, fl, roof, p) in enumerate((
            (28, 128, 52, 156, 0, 3, 'brass_tile', 1), (56, 122, 80, 146, 0, 4, 'palace_roof', 1.3), (10, 98, 30, 124, 0, 3, 'palace_roof', 1), (4, 66, 26, 90, 0, 4, 'brass_tile', 1.2), (8, 30, 28, 58, 0, 3, 'palace_roof', 1),
            (168, 128, 192, 156, 0, 3, 'frost_tile', 1), (140, 122, 164, 146, 0, 4, 'palace_roof', 1.3), (190, 98, 210, 124, 0, 3, 'palace_roof', 1), (194, 66, 216, 90, 0, 4, 'frost_tile', 1.2), (192, 30, 212, 58, 0, 3, 'palace_roof', 1),
            (34, 4, 60, 22, 0, 5, 'night_tile', 1.1), (160, 4, 186, 22, 0, 5, 'night_tile', 1.1), (66, 2, 92, 14, 0, 4, 'night_tile', 1.2), (128, 2, 154, 14, 0, 4, 'night_tile', 1.2))):
        block_house(g, x0, G + 1 + y, z0, x1, z1, fl, roof=roof, pitch=p, top=22, seed=20 + i)
    for i, (x, z, r, h, roof) in enumerate(((24, 126, 5, 40, 'brass_tile'), (196, 126, 5, 40, 'frost_tile'), (54, 158, 4, 26, 'palace_roof'), (166, 158, 4, 26, 'palace_roof'), (30, 94, 6, 52, 'palace_roof'), (190, 94, 6, 52, 'palace_roof'), (28, 62, 5, 44, 'brass_tile'), (192, 62, 5, 44, 'frost_tile'), (32, 26, 5, 58, 'night_tile'), (188, 26, 5, 58, 'night_tile'))):
        if 6 < z < 114: x = 13 if x < cx else 2 * cx - 13   # beside the seat, not up through it
        spike(g, x, G + 1, z, r, h, roof, seed=i)
    # four legs. The two at the back go on and become the posts of the back
    for x0 in (cx - 82, cx + 60):
        for z0, top in ((82, S + 34), (14, S + 146)):
            g.box(x0, G, z0, x0 + 22, top, z0 + 22, STATE); skin(g, x0, G + 1, z0, x0 + 22, top, z0 + 22, bay=11, storey=9, lit=.7, seed=x0 + z0, **wood)
    # the seat, coffered from below, with a palace hanging under it
    g.box(cx - 84, S - 13, 12, cx + 84, S, 108, STATE); g.box(cx - 86, S - 2, 10, cx + 86, S, 110, 'ledger_brick'); g.walls(cx - 86, S - 1, 10, cx + 86, S - 1, 110, 'gilt_moulding'); skin(g, cx - 84, S - 13, 12, cx + 84, S - 3, 108, bay=7, storey=11, lit=.8, seed=5, **wood)
    g.where(cx - 82, S - 14, 14, cx + 82, S - 13, 106, lambda X, Y, Z: ((X % 8 == 0) | (Z % 8 == 0)) & (Y == S - 14), 'gilt_moulding')
    g.box(cx - 58, G + 1, 38, cx + 58, S - 14, 60, CREAM); skin(g, cx - 58, G + 1, 38, cx + 58, S - 15, 60, tall=True, bay=9, storey=9, lit=.85, seed=9, faces='sn')
    # the stair of a thousand steps
    y, z, half = G, TZ - 78, 15
    for k in range(66):
        if k in (22, 23, 44, 45, 46): pass
        else: y += 1
        top = min(y, S); Z = z - k; wide = half + (4 if k in (22, 23, 44, 45, 46) else 0)
        g.box(cx - wide - 3, G, Z, cx + wide + 3, top - 1, Z, CREAM)
        for x in range(cx - half, cx + half + 1): g.set(x, top, Z, ('wine_cloth' if abs(x - cx) < 5 else 'gilt_moulding' if abs(x - cx) == 5 else 'ledger_brick') if k in (22, 23, 44, 45, 46) else f'{"gilt_moulding" if abs(x - cx) == 5 else "ledger_brick"}_stairs[facing=north]' if abs(x - cx) >= 5 else 'wine_cloth_stairs[facing=north]')
        g.box(cx - half, top + 1, Z, cx + half, top + 9, Z, 'air')
        for s in (-1, 1): g.box(cx + s * (half + 1), G, Z, cx + s * (half + 3), top + 2, Z, CREAM); g.box(cx + s * (half + 1), top + 3, Z, cx + s * (half + 3), top + 3, Z, 'gilt_moulding'); k % 8 == 4 and [g.box(cx + s * (half + 2), top + 4, Z, cx + s * (half + 2), top + 6, Z, 'gilt_moulding_wall'), g.set(cx + s * (half + 2), top + 7, Z, 'hall_light')]
    g.box(cx - half, S + 1, 98, cx + half, S + 8, 112, 'air')
    for z in (11, 109): g.where(cx - 84, S + 1, z, cx + 84, S + 1, z, lambda X, Y, Z: (abs(X - cx) > half) | (Z < 50), 'gilt_moulding_wall')
    for x in (cx - 84, cx + 84): g.box(x, S + 1, 11, x, S + 1, 109, 'gilt_moulding_wall')
    # its arms. The right one is worn smooth
    for s in (-1, 1):
        a, b = sorted((cx + s * 60, cx + s * 82)); g.box(a - 1, S + 28, 14, b + 1, S + 40, 106, STATE); skin(g, a - 1, S + 28, 14, b + 1, S + 40, 106, bay=9, storey=12, lit=.6, seed=30 + s, **wood)
        g.box(a - 2, S + 41, 14, b + 2, S + 42, 108, 'ledger_brick')
        if s > 0: g.where(a - 2, S + 38, 36, b + 2, S + 42, 108, lambda X, Y, Z: (Y - S - 36) ** 2 / 36 + ((X - (a + b) / 2) / 14.5) ** 2 > 1.02, 'air'); g.where(a - 2, S + 40, 36, b + 2, S + 42, 108, lambda X, Y, Z: (Y - S - 36) ** 2 / 36 + ((X - (a + b) / 2) / 14.5) ** 2 <= 1.02, 'worn_timber')
        else: g.battlement(a - 2, S + 43, 14, b + 2, 108, 'ledger_brick')
        for q in (52, 74): g.box(cx + s * 71 - 3, S, q - 3, cx + s * 71 + 3, S + 28, q + 3, STATE); g.walls(cx + s * 71 - 4, S + 26, q - 4, cx + s * 71 + 4, S + 27, q + 4, 'gilt_moulding'); g.walls(cx + s * 71 - 4, S + 1, q - 4, cx + s * 71 + 4, S + 3, q + 4, 'gilt_moulding')
    # the two slats of the back are long galleries. The upper one has a rose window where a head would rest
    for y0, y1, z0, z1, t in ((S + 50, S + 64, 17, 33, 9), (S + 104, S + 128, 16, 34, 12)):
        g.box(cx - 60, y0, z0, cx + 60, y1, z1, STATE); skin(g, cx - 60, y0 + 1, z0, cx + 60, y1, z1, bay=9, storey=11, lit=.8, seed=y0, faces='ns', **wood); g.box(cx - 60, y0, z0 - 2, cx + 60, y0, z1 + 2, 'gilt_moulding'); g.box(cx - 60, y1 + 1, z0 - 2, cx + 60, y1 + 1, z1 + 2, 'gilt_moulding'); g.box(cx - 60, y1 + 2, z0 - 1, cx + 60, y1 + 2, z1 + 1, 'ledger_brick')
    g.where(cx - 46, S + 129, 18, cx + 46, S + 152, 32, lambda X, Y, Z: (Y - S - 128) < 22 * np.sqrt(np.maximum(0, 1 - ((X - cx) / 46.) ** 2)) , STATE); g.where(cx - 48, S + 129, 17, cx + 48, S + 154, 33, lambda X, Y, Z: abs((Y - S - 128) - 23 * np.sqrt(np.maximum(0, 1 - ((X - cx) / 47.) ** 2))) < 1.3, 'gilt_moulding')
    rose(g, cx, S + 122, 34, 15); rose(g, cx, S + 122, 16, 15, back=True)
    # the posts end in crowns that nobody has worn
    for s in (-1, 1):
        x = cx + s * 71; g.walls(x - 13, S + 147, 12, x + 13, S + 148, 38, 'gilt_moulding', t=3); g.box(x - 11, S + 147, 14, x + 11, S + 147, 36, 'waxed_parquet'); g.battlement(x - 12, S + 149, 13, x + 12, 37, 'ledger_brick'); g.box(x - s * 12, S + 149, 25, x - s * 12, S + 151, 26, 'air')
    # the galleries inside, and the way up through the post in the west
    inside(g)
    # banners as long as streets
    for x, h, c in ((-50, 44, 'wine_cloth'), (-36, 38, 'green_baize'), (36, 38, 'green_baize'), (50, 44, 'wine_cloth')): drape(g, cx + x, S - 3, 110, h, 4, c)
    for s in (-1, 1): drape(g, cx + s * 71, S + 38, 109, 74, 5, 'wine_cloth'); drape(g, cx + s * 71, S + 132, 38, 78, 5, 'green_baize'); drape(g, cx + s * 71, S + 120, 13, 110, 5, 'wine_cloth', facing='north')
    # the seat: the Margin has come up here, and it has not finished
    margin(g)
    nest(g)
    marks(g)


def spike(g, x, y, z, r, h, roof, seed=0):
    """A slender round tower with lit slits."""
    g.cyl(x, y, z, r, h, CREAM); g.cyl(x, y, z, r + 1, 3, 'cold_hearthstone')
    for k in range(8, h, 9): g.cyl(x, y + k, z, r + 1, 1, 'gilt_moulding')
    for k in range(3, h - 4, 9):
        for i in range(8):
            a = i * math.pi / 4; X, Z = round(x + math.cos(a) * r), round(z + math.sin(a) * r)
            if (i * 7 + k + seed) % 3: g.box(X, y + k, Z, X, y + k + 2, Z, 'lit_window')
    g.cyl(x, y + h, z, r + 2, 2, 'gilt_moulding'); g.spire(x, y + h + 2, z, r + 2, r * 4, roof, tip=None); g.box(x, y + h + 2 + r * 4, z, x, y + h + 5 + r * 4, z, 'gilt_moulding_wall'); g.set(x, y + h + 6 + r * 4, z, 'hall_light')


def rose(g, x, y, z, r, back=False):
    """A window like a wheel with nine spokes, one for each duty."""
    d = -1 if back else 1; g.where(x - r - 2, y - r - 2, min(z, z + d), x + r + 2, y + r + 2, max(z, z + d), lambda X, Y, Z: (X - x) ** 2 + (Y - y) ** 2 <= (r + 1.5) ** 2, 'gilt_moulding')
    def pane(X, Y, Z):
        q = np.hypot(X - x, Y - y); a = (np.arctan2(X - x, Y - y) / (2 * math.pi) * 9) % 1; return (q <= r - .5) & (q > 3.5) & (abs(q - r * .55) > .8) & (np.minimum(a, 1 - a) * q > 1.1)
    g.where(x - r, y - r, z - 2, x + r, y + r, z + 2, pane, 'air'); g.where(x - r, y - r, z - 3 * d, x + r, y + r, z - 3 * d, lambda X, Y, Z: (X - x) ** 2 + (Y - y) ** 2 <= r * r, 'rose_window'); g.where(x - 3, y - 3, z + d, x + 3, y + 3, z + d, lambda X, Y, Z: (X - x) ** 2 + (Y - y) ** 2 <= 8, 'hall_light')


def inside(g):
    """The way up: a winding stair in the western post, two long galleries, and the crown."""
    S, cx = SEAT, TX; x, z = cx - 71, 25
    g.box(x - 8, S + 1, z - 8, x + 8, S + 8, z + 8, 'air'); g.box(x + 9, S + 1, z - 2, x + 11, S + 5, z + 2, 'air'); g.floor(x - 8, S, z - 8, x + 8, z + 8, 'waxed_parquet', border='gilt_moulding')
    g.cyl(x, S + 1, z, 6, 146, 'air')
    for y in range(S + 9, S + 146, 12): [g.set(x + a, y, z + b, 'hall_light') for a, b in ((6, 0), (-6, 0), (0, 6), (0, -6))]
    g.spiral(x, S, z, 5, 147, 'waxed_parquet', 'gilt_moulding'); g.parapet(x, S, z, 5, 147, (S, S + 147), 'waxed_parquet', rail='gilt_moulding_wall')
    # doors of the stair, all on the east side. Every one opens on a gallery
    for y, y1, w in ((S + 50, S + 64, 6), (S + 104, S + 128, 7)):
        g.box(cx - 59, y + 1, z - w, cx + 59, y1 - 1, z + w, 'air'); g.floor(cx - 59, y, z - w, cx + 59, z + w, 'waxed_parquet', border='gilt_moulding'); g.rug(cx - 58, y + 1, z - 1, cx + 58, z + 1, 'wine_carpet')
        for i, X in enumerate(range(x + 6, cx - 58)):   # the stair passes the door four steps higher than the gallery lies
            f = y + 4 - min(4, max(0, i - 1)); g.box(X, f + 1, z - 1, X, y + 8, z + 1, 'air'); g.box(X, y, z - 1, X, f, z + 1, 'waxed_parquet'); 2 <= i <= 5 and [g.set(X, f + 1, q, 'waxed_parquet_stairs[facing=west]') for q in (z - 1, z, z + 1)]
        for X in range(cx - 48, cx + 49, 12): g.hanging_lamp(X, y1 - 1, z, 3 if y1 - y < 16 else 8, 'hall_light')
        for X in range(cx - 54, cx + 55, 18): candelabra(g, X, y + 1, z - w + 1, 2)
    y = S + 50   # the gallery of coats: what the household left on its pegs
    for i, X in enumerate(range(cx - 50, cx + 51, 5)): g.set(X, y + 1, z + 5, 'hat_stand') if i % 2 else g.set(X, y + 1, z + 5, face('visitor_chair', N))
    g.mark('sign:Coats of the staff. Please do not sort by size. They were all the same size once.', cx - 46, y + 3, z + 5); g.mark('mob:footstool:2', cx + 20, y + 1, z); g.mark('chest:palace', cx + 57, y + 1, z); g.mark('point:coat_gallery', cx, y + 1, z)
    y = S + 104   # behind the rose window: the clerks of the light
    for X in range(cx - 52, cx + 53, 13): cabinet(g, X, y + 1, z - 6, S_, 6, 5); g.table(X + 1, y + 1, z + 4, 3, 1, 'dark_oak')
    g.mark('mob:candlecrab:2', cx + 30, y + 1, z); g.mark('mob:stand_in:2', cx - 20, y + 1, z); g.mark('chest:palace', cx + 36, y + 1, z + 5); g.mark('point:rose_gallery', cx, y + 1, z); g.mark('sign:Nine spokes, nine duties. The tenth was drawn and rubbed out.', cx, y + 4, z + 5)
    # a hall of its own at the eastern end, under dust sheets until somebody has decided about the chair
    X = cx + 40; g.box(X, y + 1, z - 7, X, y + 12, z + 7, 'waxed_parquet'); g.box(X, y + 1, z - 2, X, y + 5, z + 2, 'dust_sheet'); g.arch(X, y + 1, z, 5, 5, 'gilt_moulding', W_, 1, fill='dust_sheet')
    g.box(X + 1, y + 1, z - 7, cx + 58, y + 11, z + 7, 'air'); g.rug(X + 3, y + 1, z - 4, cx + 56, z + 4, 'green_carpet', 'wine_carpet'); g.bed(X + 15, y + 1, z - 6, S_, 'red'); [g.hanging_lamp(x_, y + 12, z, 4, 'hall_light') for x_ in (X + 6, X + 13)]
    for i, m in enumerate(('crafting_table', 'ender_chest[facing=south]', 'furnace[facing=south]', 'anvil[facing=east]', 'enchanting_table', 'smithing_table')): g.set(X + 2 + i * 2, y + 1, z - 6, m)
    g.stove(X + 16, y + 1, z + 5, W_, 'cold_hearthstone', 6); g.table(X + 6, y + 1, z + 1, 4, 2, 'dark_oak'); [g.set(X + 4 + i * 2, y + 1, z + 6, face('visitor_chair', N)) for i in range(6)]
    g.mark('sign:Yours, if you like. Nobody else wanted the stairs.', X + 9, y + 5, z + 6); g.mark('point:own_hall', X + 9, y + 1, z); g.mark('sign:To be furnished as soon as there is somebody.', X - 1, y + 6, z + 3)
    # the crown of the west post: the end of the climb
    Y = S + 147; g.cyl(x, Y + 1, z, 5, 4, 'air'); g.mark('point:crown', x + 8, Y + 1, z); g.mark('chest:crown', x + 8, Y + 1, z - 6); g.set(x + 8, Y + 1, z + 7, face('visitor_chair', N)); [candelabra(g, x + a, Y + 1, z + b, 3) for a, b in ((9, 9), (-9, 9), (9, -9), (-9, -9))]
    g.mark('sign:You can see the queue from here. It can see you, too. Wave.', x, Y + 3, z + 11)


def nest(g):
    """The other crown is a nest, and there is a bridge of two planks across the sky."""
    S, x, e, z, Y = SEAT, TX - 71, TX + 71, 25, SEAT + 147
    g.box(x + 11, Y - 1, z, e - 4, Y - 1, z + 1, 'state_timber'); g.box(x + 11, Y, z, x + 14, Y + 3, z + 1, 'air'); g.box(e - 14, Y, z, e - 4, Y + 3, z + 1, 'air'); [g.set(X, Y, z + (X // 9) % 2, 'lantern') for X in range(x + 18, e - 14, 9)]
    g.disc(e, Y - 1, z, 7, 'stripped_oak_wood'); g.cyl(e, Y, z, 6, 5, 'air'); g.ring(e, Y, z, 7, 'hay_block', t=2); g.ring(e, Y + 1, z, 7, 'stripped_oak_wood'); g.disc(e, Y - 1, z, 5, 'hay_block'); g.box(e - 8, Y, z, e - 5, Y + 2, z + 1, 'air')
    for k in range(4): a = k * math.pi / 2 + .78; g.line((e + math.cos(a) * 6, Y - 2, z + math.sin(a) * 6), (e + math.cos(a) * 9, SEAT + 120, z + math.sin(a) * 9), 'chalk_line')
    g.mark('mob:post_dove:4', e, Y + 2, z); g.mark('point:nest', e, Y, z + 1); g.mark('chest:nest', e - 3, Y, z + 3); g.mark('sign:Occupied.', e + 3, Y + 2, z + 4)


def margin(g):
    """The round floor on the seat, already half taken back by the drawing board, and the real chair."""
    S, cx, cz = SEAT, TX, CZ
    X, Z = np.meshgrid(np.arange(cx - 58, cx + 59), np.arange(38, 109), indexing='ij'); q = np.hypot(X - cx, (Z - cz)) + 5 * g.noise(X, Z, 8, 4)
    g.put(X.ravel(), np.full(X.size, S), Z.ravel(), 'waxed_parquet'); m = q < 44; g.put(X[m], np.full(m.sum(), S), Z[m], 'margin_paper'); m = (X % 9 == 0) & (q >= 44); g.put(X[m], np.full(m.sum(), S), Z[m], 'state_timber')
    g.cyl(cx, S, cz, 31, 1, 'margin_paper'); [g.ring(cx, S, cz, r, 'chalk_line') for r in (31, 21, 11)]
    for k in range(12): a = k * math.pi / 6; g.line((cx + math.cos(a) * 11, S, cz + math.sin(a) * 11), (cx + math.cos(a) * 31, S, cz + math.sin(a) * 31), 'chalk_line')
    for a in range(0, 360, 30): r = math.radians(a + 15); X, Z = round(cx + 30 * math.cos(r)), round(cz + 30 * math.sin(r)); g.box(X, S + 1, Z, X, S + 2, Z, 'chalk_line'); g.set(X, S + 3, Z, 'lantern')
    for x in range(cx - 46, cx + 47):   # the carpet comes up the stair and turns into a drawing of a carpet
        for z in range(98, 109):
            if abs(x - cx) < 5: g.set(x, S, z, 'wine_cloth' if g.noise(x, z, 4, 1) + (z - 100) * .3 > .2 else 'margin_paper')
    g.box(cx - 1, S, cz - 1, cx + 1, S, cz + 1, 'state_timber'); g.set(cx, S + 1, cz, face('plain_chair', S_)); g.light(cx, S + 4, cz, 15)
    # what the drawing has already taken from the great chair: the end of the left arm, a corner of the back
    for s, y0 in ((-1, 28),):
        for z in range(88, 109):
            t = (z - 88) / 20; X, Y = np.meshgrid(np.arange(cx - 84, cx - 57), np.arange(S + y0, S + 46), indexing='ij'); gone = g.noise(X + z, Y * 2 - z, 6, 6) * .5 + .5 < t * 1.15; g.put(X[gone], Y[gone], np.full(gone.sum(), z), 'air')
        for x in (cx - 83, cx - 59):
            for y in (S + 28, S + 42): g.line((x, y, 88), (x, y, 108), 'chalk_line')
        for x in (cx - 83, cx - 59): g.line((x, S + 28, 108), (x, S + 42, 108), 'chalk_line')
        for y in (S + 28, S + 42): g.line((cx - 83, y, 108), (cx - 59, y, 108), 'chalk_line')
    X, Y, Z = np.meshgrid(np.arange(cx + 34, cx + 85), np.arange(S + 96, S + 180), np.arange(10, 42), indexing='ij'); gone = (X - cx - 34) / 50 * .55 + (Y - S - 96) / 70 * .75 + .28 * g.noise(X + Z, Y * 1.3 - Z, 7, 8) > 1.12; k = gone & (g.a[X, Y, Z] > 1); edge = k & ((X - cx - 34) / 50 * .55 + (Y - S - 96) / 70 * .75 + .28 * g.noise(X + Z, Y * 1.3 - Z, 7, 8) < 1.2)
    k &= Y > S + 131; g.put(X[k], Y[k], Z[k], 'air'); edge &= Y > S + 131; g.put(X[edge], Y[edge], Z[edge], 'margin_paper')
    for x in (cx + 60, cx + 82):   # and what it will look like when somebody finishes it
        for z in (14, 36): g.line((x, S + 120, z), (x, S + 158, z), 'chalk_line')
    for y in (S + 146, S + 158):
        for z in (14, 36): g.line((cx + 60, y, z), (cx + 82, y, z), 'chalk_line')
        for x in (cx + 60, cx + 82): g.line((x, y, 14), (x, y, 36), 'chalk_line')


def marks(g):
    G, S, cx, cz = TG, SEAT, TX, CZ
    g.mark('boss:first_draft', cx, S + 1, cz - 6); g.mark('rematch:first_draft', cx + 24, S + 1, cz - 20); g.mark('point:the_chair', cx, S + 1, cz + 2); g.mark('point:choice_door', cx, S + 1, cz - 14); g.mark('point:choice_pegs', cx - 14, S + 1, cz); g.mark('point:choice_page', cx + 14, S + 1, cz)
    g.mark('point:tolly_enters', cx, S + 1, cz + 34); g.mark('point:margin_petition', cx - 40, S + 1, 100)
    for i in range(12): a = math.radians(35 + i * 10); g.mark(f'point:witness_{i}', round(cx + 19 * math.cos(a)), S + 1, round(cz + 19 * math.sin(a)))
    for i in range(10): z = TZ - 80 - (i // 2) * 13; k = TZ - 78 - z; up = k - max(0, min(k - 21, 2)) - max(0, min(k - 43, 3)); g.mark(f'point:walk_lamp_{i}', cx + (-17 if i % 2 == 0 else 17), min(G + up, S) + 4, z)
    for i in range(10): X, Y = LAMP_AT[i]; g.mark(f'point:sky_lamp_{i}', cx + X, S + Y + 11, 25)
    # Basil, the paint, and the edge of the Margin, which has crept down to the first step
    z = TZ - 78; g.mark('point:margin_gate', cx, G + 1, z + 1); g.box(cx - 9, G, z + 1, cx + 9, G, z + 1, 'ledger_brick')
    X, Z = np.meshgrid(np.arange(cx + 19, cx + 52), np.arange(150, 170), indexing='ij'); m = np.hypot((X - cx - 30) / 1.5, Z - 164) + 3 * g.noise(X, Z, 5) < 8; m &= g.a[X, G + 1, Z] < 2; g.put(X[m], np.full(m.sum(), G), Z[m], 'margin_paper')
    g.box(cx + 24, G, 163, cx + 31, G, 167, 'green_paint'); g.mark('npc:basil', cx + 27, G + 1, 166); g.set(cx + 30, G + 1, 164, 'cauldron'); g.mark('sign:The Margin. Mind the edge. It moves.', cx + 22, G + 2, 167); g.mark('sign:The chair is at the top. It is quite small. All the rest was added by the Household, one storey for every steward. Nobody liked to be the first to stop.', cx - 19, G + 3, 168); g.mark('mob:placeholder:2', cx + 40, S + 1, 96)


LAMP_AT = [(x, y) for y in (65, 11) for x in (-48, -24, 0, 24, 48)]


# --- the forecourt: an avenue between the six who sat here before ------------------------------------------------------
QUEUE = []
RULERS = (('hanne', HANNE), ('edmund', EDMUND), ('ruth', RUTH), ('walter', WALTER), ('abel', ABEL), ('dinah', DINAH))
WEAR = mix(('cold_hearthstone', 5), ('andesite', 2), ('ledger_brick', 1))


@build('gatehouse', size=(181, 92, 121), base=(90, 16, 76))
def gatehouse(g):
    G, c = 16, 90
    g.box(0, G - 2, 0, 180, G - 1, 120, 'letter_peat'); g.box(0, G, 0, 180, G, 120, 'night_lawn')
    X, Z = np.meshgrid(np.arange(0, 181), np.arange(0, 121), indexing='ij'); e = np.minimum(np.minimum(X, 180 - X), 120 - Z) + 6 * g.noise(X, Z, 9); m = e < 5; g.a[X[m], G - 2, Z[m]] = g.a[X[m], G - 1, Z[m]] = g.a[X[m], G, Z[m]] = 0
    # the avenue
    for z in range(14, 104): g.box(c - 9, G, z, c + 9, G, z, PATH); g.set(c - 9, G, z, 'gilt_moulding'); g.set(c + 9, G, z, 'gilt_moulding')
    g.box(c - 4, G, 14, c + 4, G, 88, 'wine_cloth'); [g.box(c + s * 5, G, 14, c + s * 5, G, 88, 'gilt_moulding') for s in (-1, 1)]
    for z in range(18, 96, 9):
        for x in (c - 10, c + 10): g.set(x, G + 1, z, 'ledger_brick'); g.box(x, G + 2, z, x, G + 4, z, 'gilt_moulding_wall'); g.set(x, G + 5, z, 'hall_light'); g.set(x, G + 6, z, 'gilt_moulding_slab[type=bottom]')
    # the six who hold everything up, carved by the people in the queue
    for i, (n, body) in enumerate(RULERS):
        x, z, f = c + (-62 if i % 2 == 0 else 62), 74 - (i // 2) * 28, S_
        g.box(x - 15, G - 1, z - 9, x + 15, G + 1, z + 9, 'cold_hearthstone'); g.box(x - 13, G + 2, z - 7, x + 13, G + 10, z + 7, WEAR); skin(g, x - 13, G + 2, z - 7, x + 13, G + 10, z + 7, bay=9, storey=9, lit=.8, seed=i); g.box(x - 14, G + 11, z - 8, x + 14, G + 11, z + 8, 'gilt_moulding')
        giant(g, body, x, G + 12, z, 1.5); g.mark('sign:' + ('HANNE BRENN. She keeps the fire. Put up by the queue. We had time.', 'EDMUND PASK. He keeps it level.', 'RUTH HALLAM. She sits up. She asked us not to do this.', 'WALTER BOYCE. He writes it down.', 'ABEL LATCH. He is coming.', 'DINAH COPE. She went first. She modelled for it, twice.')[i], x, G + 4, z + 9)
        for s in (-1, 1): g.set(x + s * 13, G + 2, z + 9, 'cold_hearthstone'); g.set(x + s * 13, G + 3, z + 9, 'campfire[lit=true]')
    # masts between them, and banners as long as a street is wide
    for z in (60, 32):
        for s in (-1, 1): x = c + s * 62; g.box(x, G + 1, z, x, G + 52, z, 'gilt_moulding_wall'); g.box(x - 1, G + 1, z - 1, x + 1, G + 3, z + 1, 'ledger_brick'); g.box(x - 5, G + 51, z, x + 5, G + 51, z, 'gilt_moulding'); drape(g, x, G + 50, z, 40, 4, 'wine_cloth' if z == 60 else 'green_baize'); g.set(x, G + 53, z, 'hall_light')
    # the bridge over nothing. The nothing is fourteen deep and has water in it, for safety
    g.box(28, 2, 3, 152, G + 1, 12, 'air'); g.box(27, 1, 2, 153, 1, 13, CRACKED); g.box(28, 2, 3, 152, 2, 12, 'water'); g.box(27, 1, 2, 153, G, 2, CRACKED); g.box(27, 1, 13, 153, G, 13, CRACKED); g.box(27, 1, 2, 27, G, 13, CRACKED); g.box(153, 1, 2, 153, G, 13, CRACKED)
    [g.set(x, 1, z, 'sea_lantern') for x in range(32, 152, 8) for z in (5, 10)]; [g.ladder(x, 2, 12, G - 1, N) for x in (50, 130)]
    g.box(c - 10, G - 1, 2, c + 10, G, 13, 'ledger_brick'); g.box(c - 4, G, 0, c + 4, G, 14, 'wine_cloth'); g.where(c - 10, 2, 3, c + 10, G - 2, 12, lambda X, Y, Z: (Z - 7.5) ** 2 / 26 + (Y - 2) ** 2 / 150 > 1, 'ledger_brick')
    for s in (-1, 1):
        g.box(c + s * 10, G + 1, 1, c + s * 10, G + 1, 14, 'gilt_moulding_wall'); [g.set(c + s * 10, G + 2, z, 'hall_light') for z in (1, 7, 14)]
        x = c + s * 40; g.bridge((x, G, 13), (x, G, 2), 'ledger_brick', 3, 'gilt_moulding_wall', sag=-1)
    # the stone where travellers arrive, and the stair home
    g.cyl(c, G, 78, 7, 1, 'cold_hearthstone'); g.ring(c, G, 78, 7, 'gilt_moulding'); g.ring(c, G, 78, 3, 'gilt_moulding'); g.mark('spawn', c, G + 1, 84)
    g.box(c - 8, G, 101, c + 8, G + 1, 112, OLD); g.stairs(c, G + 1, 100, 1, 'ledger_brick', S_, 9); g.box(c - 9, G + 2, 104, c + 9, G + 22, 112, CREAM); skin(g, c - 9, G + 2, 104, c + 9, G + 22, 112, bay=6, storey=7, lit=.8, seed=4); g.box(c - 2, G + 2, 103, c + 2, G + 9, 107, 'air'); g.arch(c, G + 2, 104, 5, 8, 'gilt_moulding', N, 3); g.box(c - 2, G + 2, 107, c + 2, G + 9, 107, 'margin_paper'); g.gable(c - 9, G + 23, 104, c + 9, 112, 'brass_tile', 'x'); g.mark('gate:workshop', c, G + 2, 106); [g.set(c + s * 5, G + 5, 103, 'hall_light') for s in (-1, 1)]
    queue(g, G); yard(g, G)
    # two wings of the palace close the court behind the traveller. In the eastern one Lisle receives
    for x0, x1, seed in ((26, 66, 61), (114, 154, 62)):
        g.box(x0, G, 94, x1, G + 29, 116, CREAM); skin(g, x0, G + 1, 94, x1, G + 29, 116, storey=8, bay=8, lit=.75, seed=seed); g.hip(x0 - 1, G + 30, 93, x1 + 1, 117, 'palace_roof', pitch=1.1, top=G + 44)
        for x in (x0 + 2, x1 - 2): spike(g, x, G + 1, 96, 3, 40, 'brass_tile', seed=x); spike(g, x, G + 1, 114, 3, 34, 'brass_tile', seed=x)
        g.box(x0 + 3, G + 1, 97, x1 - 3, G + 14, 113, 'air'); g.floor(x0 + 3, G, 97, x1 - 3, 113, 'waxed_parquet', border='gilt_moulding'); g.box(x0 + 3, G + 15, 97, x1 - 3, G + 15, 113, 'waxed_parquet')
        m = (x0 + x1) // 2; g.arch(m, G + 1, 94, 5, 8, 'gilt_moulding', N, 3); g.box(m - 2, G + 1, 92, m + 2, G + 7, 93, 'air'); g.box(m - 2, G, 88, m + 2, G, 93, PATH)
        [g.hanging_lamp(x, G + 14, z, 4, 'hall_light') for x in (x0 + 9, x0 + 20, x0 + 31) for z in (101, 109)]
    front(g, G)


def queue(g, G):
    """Ten files of twenty-one behind ropes, close to the avenue, and Arthur."""
    QUEUE.clear(); kinds = 'abhcdgbafdchabgedfhb'
    for row in range(10):
        x = 106 + row * 3
        for i in range(21):
            z = 34 + (i if row % 2 else 20 - i) * 1.8; QUEUE.append((x, round(z))); k = kinds[(row * 7 + i * 3 + row * i) % len(kinds)]
            g.set(x, G + 1, round(z), face(f'waiting_{k}', (S_ if row % 2 else N) if (i * 5 + row) % 7 else W_))
        g.box(x, G, 32, x, G, 72, PATH)
        for z in range(33, 73, 3): g.set(x + 1, G + 1, z, 'rope_post[facing=east]')
        g.set(x + 1, G + 1, 33 if row % 2 == 0 else 72, 'air')
    assert len(set(QUEUE)) == 210
    g.mark('npc:arthur', 106, G + 1, 74); g.mark('npc:threlfall', 107, G + 1, 28); g.box(105, G + 1, 26, 110, G + 1, 26, 'waxed_parquet'); g.set(106, G + 2, 26, 'petition_heap'); g.set(109, G + 2, 26, 'petition_heap'); g.mark('sign:Petitions. Back soon.', 108, G + 3, 25)
    for x, z in ((112, 82), (126, 84), (140, 88), (106, 90), (118, 20)): g.garden(x - 3, G, z - 2, x + 3, z + 2, ('queue_daisy', 'patience_dock', 'evening_poppy', 'short_grass')); g.paste(small(park_lamp, (3, 7, 3)), x, G, z)


def yard(g, G):
    """Maud's gate, Nora's corner of teapots, the rulers' bench."""
    x = 77; g.mark('npc:maud', x + 1, G + 1, 88); g.box(x - 1, G + 1, 86, x - 1, G + 1, 90, 'waxed_parquet'); g.set(x - 1, G + 2, 87, 'petition_heap'); g.set(x - 1, G + 2, 89, 'desk_bell[facing=east]'); [g.box(x - 2, G + 1, z, x - 2, G + 4, z, 'gilt_moulding_wall') for z in (86, 90)]; g.box(x - 3, G + 5, 85, x, G + 5, 91, 'wine_cloth'); g.set(x - 2, G + 4, 88, 'lantern[hanging=true]')
    x0 = 46; g.box(x0 - 2, G, 28, x0 + 28, G, 80, PATH); g.box(x0 + 28, G, 78, 80, G, 80, PATH)
    for a in (0, 12, 24):
        for b in (30, 47): g.box(x0 + a, G + 1, b, x0 + a, G + 4, b, 'gilt_moulding_wall')
    g.gable(x0 - 1, G + 5, 30, x0 + 25, 47, 'green_baize', 'x', pitch=.45); [g.hanging_lamp(x0 + a, G + 8, 39, h - 1, m) for a, h, m in ((12, 3, 'hall_light'), (5, 4, 'lantern'), (19, 4, 'lantern'))]
    g.table(x0 + 8, G + 1, 38, 3, 2, 'dark_oak'); g.set(x0 + 16, G + 1, 38, 'waxed_parquet'); g.set(x0 + 16, G + 2, 38, face('teapot', S_)); g.mark('point:teapot', x0 + 16, G + 2, 38); g.mark('npc:nora', x0 + 18, G + 1, 37); g.mark('npc:bess', x0 + 4, G + 1, 36); g.stove(x0 + 5, G + 1, 33, S_, 'cold_hearthstone', 5)
    for a, b in ((4, 82), (9, 83), (20, 82)): g.set(x0 + a, G + 1, b, face('practice_dummy', N))
    g.mark('point:practice_yard', x0 + 14, G + 1, 84); g.mark('mob:queue_goose:4', 98, G + 1, 92); g.mark('mob:footstool:2', 60, G + 1, 86)
    for i, (n, _) in enumerate(RULERS): g.set(48 + i * 5, G + 1, 24, face('visitor_chair', S_)); g.mark(f'point:bench_{n}', 49 + i * 5, G + 1, 26); g.paste(small(hedge_ball, (5, 6, 5)), 50 + i * 5, G, 20)
    g.fountain(63, G + 1, 65, 7, 'ledger_brick', lamp='hall_light'); g.ring(63, G, 65, 10, 'gilt_moulding'); g.mark('point:forecourt_fountain', 63, G + 1, 75)


def front(g, G):
    """Lisle's hall in the eastern wing, the staff's hall in the western one."""
    g.rug(132, G + 1, 97, 136, 112, 'wine_carpet')
    for x, k in ((122, 'wine_cloth'), (129, 'green_baize'), (139, 'green_baize'), (146, 'wine_cloth')): g.banner(x, G + 13, 113, k, N, 9, 1, 'gilt_moulding')
    for x in (119, 123, 127, 141, 145, 149): g.set(x, G + 1, 112, 'hat_stand'); g.set(x, G + 1, 98, face('visitor_chair', S_))
    g.mark('npc:lisle_steward', 124, G + 1, 107); g.box(121, G + 1, 109, 126, G + 1, 109, 'waxed_parquet'); g.set(122, G + 2, 109, 'petition_heap'); g.set(125, G + 2, 109, CANDLES); g.mark('boss:lisle', 141, G + 1, 105); g.mark('rematch:lisle', 148, G + 1, 107); g.mark('point:front_hall', 134, G + 1, 104); g.mark('chest:palace', 118, G + 1, 104); g.mark('point:hall_petition', 149, G + 1, 100)
    g.table(44, G + 1, 106, 5, 2, 'dark_oak'); cabinet(g, 31, G + 1, 112, N, 6, 12); [g.set(x, G + 1, 111, face('ward_bed_empty', S_)) for x in (50, 53, 56, 59)]; g.rug(44, G + 1, 97, 48, 103, 'green_carpet', 'wine_carpet')
    g.mark('sign:Household staff are on holiday. Household staff have been on holiday since the spring.', 54, G + 3, 113); g.mark('point:staff_petition', 61, G + 1, 101); [g.set(x, G + 1, 98, 'hat_stand') for x in (32, 35, 38)]; g.set(33, G + 1, 105, face('sleeping_child', E_))


def small(f, size):
    h = Grid(size); f(h); return h


# --- the Court of Sky: one palace, and half of it has sunk ------------------------------------------------------------
def wing(g, x0, y0, z0, x1, z1, lit='yellow_stained_glass_pane', roof='frost_tile', wall=BRICK):
    """One wing, three storeys of eight. Both wings are the same; only y0 differs."""
    g.hollow(x0, y0, z0, x1, y0 + 25, z1, wall, floor='waxed_parquet', roof='waxed_parquet', t=2); g.box(x0 + 2, y0 + 1, z0 + 2, x1 - 2, y0 + 1, z1 - 2, 'air')
    for k in (8, 16): g.box(x0 + 2, y0 + k, z0 + 2, x1 - 2, y0 + k, z1 - 2, 'waxed_parquet')
    for k in (7, 15, 25): g.walls(x0, y0 + k, z0, x1, y0 + k, z1, 'gilt_moulding')
    for y in (2, 10, 18):
        for x in range(x0 + 5, x1 - 3, 6): g.window(x, y0 + y, z1, 3, 5, S_, lit, 'gilt_moulding'); g.window(x, y0 + y, z0, 3, 5, N, lit, 'gilt_moulding')
        for z in range(z0 + 6, z1 - 3, 7):
            for x, f in ((x0, W_), (x1, E_)): g.window(x, y0 + y, z, 3, 5, f, lit, 'gilt_moulding')
    g.hip(x0, y0 + 26, z0, x1, z1, roof, pitch=1, top=y0 + 38)


@build('court_sky', size=(121, 128, 106), base=(60, 18, 52))
def court_sky(g):
    G, D = 18, 11
    # the lawn around the drowned wing has gone down with it
    X, Z = np.meshgrid(np.arange(0, 44), np.arange(14, 100), indexing='ij'); d = np.maximum(np.maximum(1 - X, X - 34), np.maximum(24 - Z, Z - 88)); dip = np.clip(5 - d, 0, 5) * (d > 0)
    for k in range(1, 6): m = dip >= k; g.put(X[m], np.full(m.sum(), G - k + 1), Z[m], 'air')
    m = dip > 0; g.put(X[m], G - dip[m], Z[m], 'heights_turf')
    wing(g, 1, G - D, 24, 34, 88, 'gray_stained_glass_pane', wall=OLD); wing(g, 87, G, 24, 119, 88)
    for x, z in ((92, 34), (114, 34), (92, 76), (114, 76)): g.box(x - 1, G + 26, z - 1, x + 1, G + 48, z + 1, BRICK); g.box(x - 2, G + 45, z - 2, x + 2, G + 45, z + 2, 'gilt_moulding'); g.set(x, G + 49, z, 'campfire[lit=true]')
    for x, z in ((6, 34), (28, 34), (6, 76), (28, 76)): g.box(x - 1, G - D + 26, z - 1, x + 1, G - D + 40 + (z % 5), z + 1, OLD)
    g.box(28, G - D + 36, 33, 30, G - D + 46, 35, 'air')
    # the hall: her half, his half
    g.box(36, 0, 12, 85, G, 86, CRACKED); g.box(36, G - 1, 12, 59, G + 30, 86, 'air'); g.box(60, G + 1, 12, 85, G + 30, 86, 'air'); g.floor(60, G, 12, 85, 86, 'waxed_parquet', border='gilt_moulding'); g.box(60, G - 2, 12, 60, G, 86, STONE)
    X, Z = np.meshgrid(np.arange(36, 60), np.arange(12, 87), indexing='ij'); n = g.noise(X, Z, 7, 3); c = abs(n) < .07; g.put(X[c], np.full(c.sum(), G - 2), Z[c], 'tuff'); c = abs(n) < .025; g.put(X[c], np.full(c.sum(), G - 2), Z[c], 'blackstone')
    for z in (22, 48, 74): [g.box(59 - k, G - 1, z - 2, 59 - k, G - k, z + 2, 'cold_hearthstone_stairs[facing=east]' if k == 0 else 'cold_hearthstone') for k in ()]; [g.set(59, G - 1, z + i, 'cold_hearthstone') for i in range(-2, 3)]; [g.set(59, G, z + i, 'cold_hearthstone_stairs[facing=east]') for i in range(-2, 3)]; [g.set(58, G - 1, z + i, 'cold_hearthstone_stairs[facing=east]') for i in range(-2, 3)]
    g.box(85, G, 10, 87, G + 27, 88, BRICK); g.box(85, G + 27, 10, 87, G + 27, 88, 'gilt_moulding')
    for z in (10, 87):
        for x in range(35, 87):
            h = max(3, round(27 * min(1, (x - 34) / 30) + 2.5 * g.noise(x, z, 5))) if x < 64 else 27
            g.box(x, G - 2, z, x, G + h, z + 1, BRICK if x > 60 else OLD)
            if h == 27: g.set(x, G + 27, z, 'gilt_moulding')
    for x in range(50, 86, 8):
        for z, f in ((10, N), (88, S_)): g.window(x, G + 9 if x > 60 else G + 4, z if f == N else 88, 3, 9 if x > 60 else 5, f, 'ward_glass', 'gilt_moulding', 2)
    g.arch(72, G + 1, 88, 7, 9, 'gilt_moulding', S_, 2); g.box(66, G, 89, 78, G, 105, PATH); g.arch(34, G + 1, 50, 5, 6, None, W_, 1); g.box(35, G - 2, 40, 35, G + 9, 60, OLD); [g.soft(35, y, z, 'cold_hearthstone') for y in (G - 3, G - 2) for z in range(12, 87)]; g.arch(35, G - 1, 50, 5, 6, 'gilt_moulding', E_, 2)
    g.rug(71, G + 1, 14, 75, 86, 'wine_carpet', 'green_carpet')
    for i, z in enumerate((20, 34, 48, 62, 76)):   # ten cold fireplaces
        g.box(83, G + 1, z - 2, 84, G + 12, z + 2, STONE); g.box(84, G + 13, z - 1, 86, G + 36, z + 1, BRICK); g.box(83, G + 37, z - 2, 87, G + 37, z + 2, 'gilt_moulding'); g.box(83, G + 1, z - 1, 83, G + 3, z + 1, 'air'); g.box(84, G + 1, z - 1, 84, G + 3, z + 1, STONE); g.set(83, G + 1, z, face('cold_fire', W_)); g.mark(f'point:fire_{i}', 82, G + 1, z)
        zz = z + 6; g.box(65, G + 1, zz - 1, 67, G + 9, zz + 1, STONE); g.box(66, G + 10, zz, 66, G + 16 + i, zz, BRICK); g.box(65, G + 9, zz - 1, 67, G + 9, zz + 1, 'gilt_moulding'); g.box(65, G + 1, zz, 65, G + 2, zz, 'air'); g.set(65, G + 1, zz, face('cold_fire', W_)); g.mark(f'point:fire_{i + 5}', 64, G + 1, zz)
    for z in (16, 30, 44, 58, 72, 84): candelabra(g, 80, G + 1, z); g.set(62, G + 1, z, 'gilt_moulding_wall'); g.set(62, G + 2, z, 'lantern')
    for x, z in ((40, 20), (44, 36), (39, 52), (48, 62), (42, 78), (52, 28)): g.set(x, G - 1, z, 'cold_hearthstone_wall'); g.set(x, G, z, 'soul_lantern'); g.rocks(x + 3, G - 1, z + 2, 1.6, CRACKED)
    g.box(48, G - 1, 41, 51, G + 1, 42, CRACKED); g.box(38, G - 1, 66, 40, G + 2, 67, CRACKED)
    g.mark('boss:ruler_hanne', 74, G + 1, 40); g.mark('boss:ruler_edmund', 56, G - 1, 42); g.mark('point:sky_hall', 66, G + 1, 50); g.mark('rematch:ruler_hanne', 70, G + 1, 84); g.mark('rematch:ruler_edmund', 74, G + 1, 84)
    # the workroom: twelve model houses on one long table
    g.arch(103, G + 1, 88, 3, 5, 'gilt_moulding', S_, 2); g.box(100, G, 89, 106, G, 105, PATH); g.box(89, G + 1, 59, 117, G + 7, 59, BRICK); g.arch(110, G + 1, 59, 3, 4, 'gilt_moulding', S_, 1)
    g.box(97, G + 1, 66, 109, G + 1, 75, 'waxed_parquet'); g.box(97, G + 1, 66, 109, G + 1, 66, 'dark_oak_planks')
    for i in range(12): x, z = 98 + (i % 4) * 3 + (i // 4) % 2, 67 + (i // 4) * 3 + (1 if i % 4 == 2 else 0); g.set(x, G + 1, z, 'moss_block'); g.set(x, G + 2, z, face('tiny_house', (S_, N, E_)[i % 3])); g.mark(f'point:house_{i}', x, G + 2, z)
    g.set(100, G + 2, 71, 'azalea'); g.set(106, G + 2, 69, 'azalea'); g.box(97, G + 1, 71, 109, G + 1, 71, 'packed_mud')
    g.mark('npc:hanne', 111, G + 1, 72); g.mark('npc:edmund', 95, G + 1, 70); g.mark('point:work_sky', 103, G + 1, 79); g.arch(87, G + 1, 80, 3, 5, 'gilt_moulding', W_, 3); g.box(85, G + 1, 79, 86, G + 4, 81, 'air')
    for x, z in ((93, 82), (113, 82), (93, 63), (113, 63)): candelabra(g, x, G + 1, z)
    g.hanging_lamp(103, G + 7, 70, 2, 'hall_light'); g.stove(116, G + 1, 66, W_, 'cold_hearthstone', 6); g.set(107, G + 1, 86, 'gilt_moulding'); g.set(107, G + 2, 86, face('desk_bell', N)); g.mark('point:bell_sky', 106, G + 1, 85); g.set(92, G + 1, 84, 'practice_dummy'); g.mark('sign:Practice dummy. Do not hit it on Tuesdays, it is his day off.', 92, G + 3, 86)
    # landings, cloakroom, bread
    g.hanging_lamp(103, G + 7, 45, 2, 'hall_light'); g.hanging_lamp(94, G + 7, 35, 2, 'hall_light'); g.hanging_lamp(112, G + 7, 35, 2, 'hall_light'); g.stairs(115, G + 1, 50, 8, 'waxed_parquet', N, 3); g.box(114, G + 8, 44, 116, G + 8, 49, 'air'); g.table(100, G + 1, 50, 4, 2, 'dark_oak'); g.mark('item:gate_loaf', 101, G + 2, 50)
    for x in range(90, 108, 3): g.set(x, G + 1, 27, 'hat_stand')
    g.mark('chest:cloakroom', 90, G + 1, 40); g.mark('point:sky_petition', 116, G + 1, 28); g.set(104, G + 1, 30, face('waiting_f', S_)); g.set(105, G + 1, 30, face('waiting_c', S_)); g.table(103, G + 1, 32, 3, 1, 'dark_oak'); g.mark('sign:GUARD ROOM. On holiday. Bread on the landing. Doors are open, go up.', 104, G + 3, 27)
    for x, z in ((94, 70), (112, 70), (94, 36), (112, 36), (103, 52)): g.hanging_lamp(x, G + 15, z, 2, 'hall_light')
    for z in (30, 60): g.table(98, G + 9, z, 5, 2, 'dark_oak'); g.shelf(118 - 2, G + 9, z, 3, 3, W_)
    g.bed(92, G + 9, 28, S_, 'red'); g.bed(96, G + 9, 28, S_, 'red'); g.mark('point:queue_petition', 95, G + 9, 80); g.mark('mob:footstool', 100, G + 9, 70)
    # the drowned wing: its third floor is the ground floor now
    lo, y, up = G - D + 1, G - D + 9, G - D + 17
    for x, z in ((10, 34), (26, 34), (10, 76), (26, 76), (18, 55)): g.hanging_lamp(x, y + 6, z, 2, 'soul_lantern'); g.hanging_lamp(x, up + 6, z, 2, 'soul_lantern'); g.set(x + 1, lo, z, 'soul_lantern')
    g.box(33, G - 1, 48, 36, G + 3, 52, 'air'); g.box(33, G - 2, 48, 36, G - 2, 52, OLD); g.box(23, y - 1, 66, 25, y - 1, 73, 'air'); g.stairs(24, lo, 66, 8, 'waxed_parquet', S_, 3); g.box(9, up - 1, 57, 11, up - 1, 64, 'air'); g.stairs(10, y, 64, 8, 'waxed_parquet', N, 3)
    g.table(10, y, 48, 4, 2, 'dark_oak'); g.rocks(20, y, 40, 2, CRACKED); g.bed(6, up, 28, S_, 'blue'); g.shelf(6, y, 85, 4, 3, N); g.set(28, y, 60, face('cold_fire', W_)); g.set(14, up, 40, 'hat_stand')
    g.mark('chest:palace', 8, up, 80); g.mark('chest:palace', 8, lo, 30); g.mark('point:drowned_floor', 16, lo, 40); g.mark('mob:candlecrab:2', 18, lo, 50); g.mark('mob:kneeler', 18, y, 78); g.mark('point:level_petition', 30, lo, 84)
    for x in (62, 82): g.lamp_post(x, G + 1, 96, 4, 'gilt_moulding_wall', 'hall_light', None, 'ledger_brick')
    g.set(80, G + 1, 91, 'gilt_moulding'); g.set(80, G + 2, 91, face('desk_bell', S_))
    # seen from the avenue: one half stands, the other half leans on what is left
    for x, z, y, r, h in ((60, 93, G + 1, 4, 66), (84, 93, G + 1, 4, 66), (103, 56, G + 34, 5, 40), (116, 86, G + 24, 3, 40), (90, 26, G + 24, 3, 46)): spike(g, x, y, z, r, h, 'frost_tile', seed=x)
    for x, z, h in ((18, 56, 22), (6, 86, 14)): spike(g, x, G - D + 24, z, 4, h, 'frost_tile', seed=x)
    for x in (66, 78): drape(g, x, G + 26, 89, 22, 2, 'wine_cloth')


# --- the Court of Night: eighty blocks of beds ------------------------------------------------------------------------
@build('court_night', size=(129, 116, 74), base=(64, 14, 37))
def court_night(g):
    G = 14; F = 6; x0, x1, z0, z1, mid = 16, 101, 18, 43, 30.5
    g.box(x0 - 3, F - 1, z0 - 3, x1 + 3, F + 11, z1 + 3, SHEETS); R = 15.5
    g.where(x0 - 3, F + 9, 10, x1 + 3, F + 32, 51, lambda X, Y, Z: ((Z - mid) / R) ** 2 + ((Y - F - 9) / 19) ** 2 <= 1, 'night_tile'); g.where(x0, F + 1, z0, x1, F + 29, z1, lambda X, Y, Z: ((Z - mid) / 12.8) ** 2 + (np.maximum(Y - F - 9, 0) / 16) ** 2 <= 1, 'air')
    g.floor(x0, F, z0, x1, z1, 'waxed_parquet', border='gilt_moulding'); g.rug(x0, F + 1, 29, x1, 32, 'blue_carpet', 'light_blue_carpet')
    for x in range(x0 + 5, x1, 10):   # ribs, night lights, dormers
        g.where(x, F + 9, z0, x, F + 29, z1, lambda X, Y, Z: (((Z - mid) / 12.8) ** 2 + ((Y - F - 9) / 16) ** 2 <= 1) & (((Z - mid) / 11.6) ** 2 + ((Y - F - 9) / 14.8) ** 2 > 1), 'gilt_moulding')
        for z, f in ((14, N), (47, S_)): g.box(x - 2, F + 17, min(z, z + (6 if f == N else -6)), x + 2, F + 21, max(z, z + (6 if f == N else -6)), SHEETS); g.box(x - 1, F + 18, z, x + 1, F + 20, z, 'yellow_stained_glass'); g.box(x - 1, F + 18, z + (1 if f == N else -1), x + 1, F + 20, z + (1 if f == N else -1), 'hall_light'); g.box(x - 3, F + 22, z - 1, x + 3, F + 22, z + 1, 'night_tile'); g.box(x - 2, F + 23, min(z, z + (5 if f == N else -5)), x + 2, F + 23, max(z, z + (5 if f == N else -5)), 'night_tile')
    g.where(x0, F + 1, z0, x1, F + 29, z1, lambda X, Y, Z: (((Z - mid) / 11.5) ** 2 + (np.maximum(Y - F - 9, 0) / 14.7) ** 2 <= 1), 'air')
    for i, x in enumerate(range(20, 100, 9)):   # nine lamps, from the door to the window
        if i < 9: g.box(x, F + 8, 30, x, F + 24, 30, 'chain'); g.set(x, F + 7, 30, 'hall_light'); g.mark(f'point:ward_lamp_{i}', x, F + 1, 30)
    beds = 0
    for x in range(18, 98, 4):
        g.set(x, F + 1, 20, face('ward_bed' if x % 3 else 'ward_bed_b', S_)); g.set(x, F + 1, 41, face('ward_bed_b' if x % 3 else 'ward_bed', N)); beds += 2
        g.set(x + 2, F + 1, 18, 'dark_oak_planks'); g.set(x + 2, F + 1, 43, 'dark_oak_planks'); g.set(x + 2, F + 2, 18 if x % 8 else 43, CANDLES)
        if x % 12 == 6: cabinet(g, x + 1, F + 1, 25, S_, 2, 2); cabinet(g, x + 1, F + 1, 36, N, 2, 2)
    assert beds == 40
    # the only window
    g.box(x1 + 1, F + 1, 20, x1 + 3, F + 26, 41, SHEETS); g.where(x1 + 1, F + 2, 20, x1 + 3, F + 24, 41, lambda X, Y, Z: (Z - 30.5) ** 2 + (Y - F - 12) ** 2 <= 81, 'ward_glass'); g.where(x1 + 1, F + 2, 20, x1 + 3, F + 24, 41, lambda X, Y, Z: ((Z - 30.5) ** 2 + (Y - F - 12) ** 2 <= 100) & ((Z - 30.5) ** 2 + (Y - F - 12) ** 2 > 81), 'gilt_moulding')
    g.where(x1 + 1, F + 2, 20, x1 + 1, F + 24, 41, lambda X, Y, Z: ((Z - 30.5) ** 2 + (Y - F - 12) ** 2 <= 81) & ((abs(Z - 30.5) < 1) | (Y == F + 12)), 'gilt_moulding'); g.where(x1 + 2, F + 2, 20, x1 + 2, F + 24, 41, lambda X, Y, Z: (Z - 30.5) ** 2 + (Y - F - 12) ** 2 <= 49, 'pearlescent_froglight')
    g.box(x1 + 4, F + 2, 18, x1 + 12, F + 30, 43, 'air'); g.box(x1 + 4, F, 18, x1 + 12, F + 1, 43, 'hollow_moss'); g.fountain(x1 + 8, F + 2, 30, 3, 'ward_wall', lamp='hall_light')
    for k in range(8): g.box(x1 + 13 + k, F + 2 + k, 26, x1 + 13 + k, F + 34, 35, 'air'); g.box(x1 + 13 + k, F + 1 + k, 26, x1 + 13 + k, F + 1 + k, 35, 'hollow_moss')
    g.box(98, F + 1, 27, 100, F + 1, 34, 'ledger_brick'); g.box(97, F + 1, 27, 97, F + 1, 34, 'ledger_brick_stairs[facing=east]'); g.set(99, F + 2, 28, face('visitor_chair', W_)); g.set(100, F + 2, 33, 'dark_oak_planks'); g.set(100, F + 3, 33, CANDLES)
    g.mark('boss:ruler_ruth', 95, F + 1, 31); g.mark('boss:ruler_walter', 82, F + 1, 29); g.mark('point:night_hall', 60, F + 1, 31); g.mark('rematch:ruler_ruth', 18, F + 1, 27); g.mark('rematch:ruler_walter', 18, F + 1, 34)
    # the way down
    g.box(2, G, 25, 12, G, 36, PATH); g.hollow(3, F, 22, 14, G + 7, 39, SHEETS, floor='waxed_parquet', roof='night_tile', t=1); g.hip(3, G + 8, 22, 14, 39, 'night_tile'); g.arch(3, G + 1, 30, 3, 5, 'gilt_moulding', W_, 1); g.box(0, G, 26, 2, G, 34, PATH)
    g.box(4, F + 1, 23, 13, G, 38, 'air'); g.box(4, G, 28, 5, G, 32, 'ledger_brick'); g.box(4, F + 1, 28, 5, G - 1, 32, SHEETS)
    for k in range(8): g.box(6 + k if k < 7 else 13, F + 1, 28, 6 + k if k < 7 else 13, max(F, G - 1 - k), 32, 'ledger_brick'); [g.set(6 + k, G - k, z, 'ledger_brick_stairs[facing=west]') if k < 8 and G - k > F else None for z in range(28, 33)]
    g.arch(14, F + 1, 30, 5, 6, 'gilt_moulding', W_, 3); g.box(13, F + 1, 28, 16, F + 5, 32, 'air'); g.box(13, F + 1, 28, 13, F + 1, 32, 'ledger_brick_stairs[facing=west]'); g.hanging_lamp(9, G + 6, 30, 2, 'hall_light'); g.set(5, F + 1, 25, 'soul_lantern'); g.set(12, F + 1, 24, face('cold_fire', S_)); g.mark('chest:cloakroom', 5, F + 1, 24); [g.set(x, F + 1, 37, 'hat_stand') for x in (5, 7, 9, 11)]
    # the small ward: twelve beds and eleven blankets
    g.hollow(18, F, 46, 58, F + 8, 66, SHEETS, floor='waxed_parquet', roof='waxed_parquet'); g.hip(18, F + 9, 46, 58, 66, 'night_tile', top=F + 15); g.arch(24, F + 1, 46, 3, 4, 'gilt_moulding', N, 3); g.box(23, F + 1, 43, 25, F + 4, 47, 'air'); g.box(23, F, 43, 25, F, 47, 'waxed_parquet')
    for i in range(12): x, z, f = 27 + (i % 6) * 5, (49, 63)[i // 6], (S_, N)[i // 6]; g.set(x, F + 1, z, face('ward_bed' if i % 2 else 'ward_bed_b', f)); g.mark(f'point:bed_{i}', x, F + 1, z); g.set(x + 2, F + 1, 47 if i < 6 else 65, 'dark_oak_planks'); g.set(x + 2, F + 2, 47 if i < 6 else 65, CANDLES)
    g.rug(26, F + 1, 54, 56, 58, 'blue_carpet', 'light_blue_carpet'); [g.hanging_lamp(x, F + 7, 56, 1, 'hall_light') for x in (24, 34, 44, 54)]; g.mark('npc:ruth', 30, F + 1, 56); g.mark('npc:walter', 36, F + 1, 55); g.mark('point:work_night', 42, F + 1, 56); g.set(20, F + 1, 60, face('visitor_chair', E_)); cabinet(g, 19, F + 1, 50, E_, 3, 4)
    # the reading room, and the drawer nobody opens
    g.hollow(30, F, 1, 76, F + 9, 15, SHEETS, floor='waxed_parquet', roof='waxed_parquet'); g.hip(30, F + 10, 1, 76, 15, 'night_tile', top=F + 15); g.arch(52, F + 1, 15, 3, 4, 'gilt_moulding', S_, 3); g.box(51, F + 1, 14, 53, F + 4, 18, 'air'); g.box(51, F, 14, 53, F, 18, 'waxed_parquet')
    for x in range(33, 74, 7): cabinet(g, x, F + 1, 2, S_, 5, 5); cabinet(g, x, F + 1, 7, S_, 3, 4) if x % 2 == 0 else cabinet(g, x, F + 1, 8, N, 3, 4)
    for x in (36, 46, 58, 68): g.hanging_lamp(x, F + 8, 11, 2, 'hall_light'); g.set(x, F + 1, 12, face('practice_dummy', N))
    g.table(62, F + 1, 12, 4, 2, 'dark_oak'); g.mark('sign:"He stops for breath after every ninth name. R."', 36, F + 3, 14); g.mark('sign:"She looks out of the window when it gets quiet. W."', 68, F + 3, 14); g.mark('chest:palace', 74, F + 1, 12); g.mark('point:night_petition', 32, F + 1, 12); g.mark('point:reading_room', 52, F + 1, 11); g.mark('mob:train', 42, F + 1, 11)
    g.box(75, F + 1, 7, 76, F + 2, 7, 'air'); g.hollow(77, F, 3, 86, F + 6, 13, SHEETS, floor='waxed_parquet', roof='night_tile'); g.box(76, F + 1, 7, 77, F + 2, 7, 'air'); g.set(81, F + 1, 8, 'lantern'); g.set(84, F + 1, 5, face('ward_bed_empty', S_)); g.mark('point:ruths_room', 81, F + 1, 7); g.mark('chest:palace', 79, F + 1, 11); g.mark('sign:A bed for somebody called Osbert. It has been made every day for 199 years.', 84, F + 3, 4)
    for x in range(20, 100, 16): g.lamp_post(x, G + 1, 10 if x not in range(28, 78) else 0, 3, 'gilt_moulding_wall', 'soul_lantern', None, 'ledger_brick') if x > 78 or x < 28 else None
    g.set(1, G + 1, 25, 'gilt_moulding'); g.set(1, G + 2, 25, face('desk_bell', W_))
    # the night has its own sky: four towers with a lamp each, so that nobody has to look for the door
    for x, z, r, h in ((76, 60, 5, 62), (92, 6, 4, 54), (113, 62, 5, 48), (10, 58, 4, 42), (14, 8, 4, 50)): g.cyl(x, G - 4, z, r + 1, 5, 'cold_hearthstone'); spike(g, x, G + 1, z, r, h, 'night_tile', seed=x)
    for a, b in (((76, G + 52, 60), (113, G + 44, 62)), ((76, G + 52, 60), (92, G + 46, 6)), ((10, G + 36, 58), (14, G + 42, 8))):
        g.line(a, b, 'chain'); [g.set(*(round(p + (q - p) * t) - (k == 1) for k, (p, q) in enumerate(zip(a, b))), 'soul_lantern[hanging=true]') for t in np.linspace(.15, .85, 6)]


# --- the Court of Roads: a shaft, nine bridges, and every door leads somewhere ----------------------------------------
@build('court_roads', size=(129, 158, 131), base=(64, 52, 60))
def court_roads(g):
    G = 52; cx, cz = 64, 60; R = 29
    g.cyl(cx, 2, cz, R + 5, G + 28, OLD); g.cyl(cx, 6, cz, R, G + 40, 'air'); g.cyl(cx, 2, cz, R, 4, 'letter_peat'); g.ring(cx, G + 29, cz, R + 5, 'gilt_moulding', t=5)
    for k in range(16):
        a = k * math.pi / 8; x, z = cx + math.cos(a) * (R + 3), cz + math.sin(a) * (R + 3); h = 6 + (k * 5) % 9
        g.box(x - 1, G + 30, z - 1, x + 1, G + 30 + h, z + 1, BRICK); g.set(x, G + 31 + h, z, 'hall_light')
        g.box(*(round(cx + math.cos(a) * (R + 5)) + d for d in (0,)), G + 1, round(cz + math.sin(a) * (R + 5)), round(cx + math.cos(a) * (R + 5)), G + 28, round(cz + math.sin(a) * (R + 5)), 'gilt_moulding') if k % 2 else None
    for y in (14, 24, 34, 44, G + 9, G + 18):   # rings of doors and lamps in the wall
        g.ring(cx, y - 1, cz, R + .6, 'gilt_moulding', t=1.2)
        for k in range(12):
            a = (k + y % 5 * .3) * math.pi / 6; dx, dz = math.cos(a), math.sin(a); f = toward(-dx, -dz)
            x, z = (cx + dx * (R + 1), cz + dz * (R + 1)); X, Z = round(x), round(z)
            if k % 2: g.set(round(cx + dx * (R - .2)), y + 2, round(cz + dz * (R - .2)), 'hall_light')
            else: g.set(round(cx + dx * (R - .4)), y, round(cz + dz * (R - .4)), face(f'post_door_{(k // 2 + y) % 4}', f))
    g.cyl(cx, 6, cz, 5, G - 8, STONE); g.cone(cx, G - 6, cz, 5, 6, STONE, r2=12); g.cyl(cx, G, cz, 13, 1, 'waxed_parquet'); g.ring(cx, G, cz, 13, 'gilt_moulding'); g.ring(cx, G, cz, 7, 'green_baize', t=2); g.cyl(cx, G, cz, 2, 1, 'gilt_moulding')
    rises = (0, 3, -3, 5, -5, 4, -4, 2, -2)
    for k, dy in enumerate(rises):
        a = math.pi / 2 + k * 2 * math.pi / 9; dx, dz = math.cos(a), math.sin(a); p = (cx + dx * 12, G, cz + dz * 12); q = (cx + dx * (R + 1), G + dy, cz + dz * (R + 1))
        ex, ez = round(cx + dx * (R + 2)), round(cz + dz * (R + 2)); g.box(ex - 2, G + dy, ez - 2, ex + 2, G + dy + 4, ez + 2, 'air') if k else None; g.box(ex - 2, G + dy, ez - 2, ex + 2, G + dy, ez + 2, 'ledger_brick')
        g.bridge(p, q, 'ledger_brick', 5, None); g.box(ex - 2, G + dy + 1, ez - 2, ex + 2, G + dy + 4, ez + 2, 'air')
        if k: g.set(round(cx + dx * (R + 3.4)), G + dy + 1, round(cz + dz * (R + 3.4)), face(f'post_door_{k % 4}', toward(-dx, -dz))); g.set(round(cx + dx * (R + 3)), G + dy + 4, round(cz + dz * (R + 3)), 'hall_light')
        g.mark(f'point:shaft_door_{k}', round(cx + dx * (R + 1)), G + dy + 1, round(cz + dz * (R + 1)))
        for t in (16, 24): g.set(cx + dx * t - dz * 2, G + round(dy * (t - 12) / (R - 11)) + 1, cz + dz * t + dx * 2, 'lantern'); g.soft(cx + dx * t - dz * 2, G + round(dy * (t - 12) / (R - 11)), cz + dz * t + dx * 2, 'gilt_moulding')
    for i, (x, z) in enumerate(((cx - 8, cz), (cx + 8, cz - 3), (cx, cz - 8))): g.set(x, G + 1, z, face('visitor_chair', (E_, W_, S_)[i])); g.mark(f'point:shaft_chair_{i}', x, G + 1, z)
    for a in range(0, 360, 45): r = math.radians(a + 20); candelabra(g, round(cx + 11 * math.cos(r)), G + 1, round(cz + 11 * math.sin(r)), 2)
    g.mark('boss:ruler_abel', cx - 4, G + 1, cz - 3); g.mark('boss:ruler_dinah', cx + 4, G + 1, cz - 3); g.mark('point:roads_hall', cx, G + 1, cz); g.mark('rematch:ruler_abel', cx - 6, G + 1, cz + 9); g.mark('rematch:ruler_dinah', cx + 6, G + 1, cz + 9)
    # outside: bridges that end at a door in the air
    for k, (a, y, L) in enumerate(((20, 8, 22), (65 + 90, 14, 20), (200, 6, 24), (245, 18, 21), (290, 11, 24), (335, 20, 19), (118 + 30, 24, 17))):
        a = math.radians(a); dx, dz = math.cos(a), math.sin(a); p = (cx + dx * (R + 5), G + y, cz + dz * (R + 5)); q = (cx + dx * (R + L), G + y + (k % 3) * 2, cz + dz * (R + L))
        if not (4 < q[0] < 124 and 4 < q[2] < 126): continue
        g.bridge(p, q, 'ledger_brick', 3, 'gilt_moulding_wall'); X, Y, Z = round(q[0]), round(q[1]), round(q[2]); g.box(X - 1, Y, Z - 1, X + 1, Y, Z + 1, 'ledger_brick'); g.box(X - 1, Y + 1, Z - 1, X + 1, Y + 4, Z + 1, 'air'); g.arch(X, Y + 1, Z, 1, 2, 'gilt_moulding', toward(dx, dz)); g.door(X, Y + 1, Z, ('dark_oak', 'spruce', 'birch', 'oak')[k % 4], toward(dx, dz)); g.set(X, Y + 4, Z, 'lantern')
        g.box(round(cx + dx * (R + 12)) - 1, G + 1, round(cz + dz * (R + 12)) - 1, round(cx + dx * (R + 12)) + 1, G + y - 2, round(cz + dz * (R + 12)) + 1, OLD)
    # the sorting office
    g.hollow(44, G, 96, 84, G + 11, 122, BRICK, floor='waxed_parquet', roof='waxed_parquet', t=2); g.hip(44, G + 12, 96, 84, 122, 'brass_tile', top=G + 19); g.walls(44, G + 11, 96, 84, G + 11, 122, 'gilt_moulding'); g.arch(64, G + 1, 122, 5, 7, 'gilt_moulding', S_, 2); g.box(60, G, 123, 68, G, 130, PATH)
    g.box(62, G + 1, 88, 66, G + 5, 98, 'air'); g.box(62, G, 88, 66, G, 98, 'ledger_brick'); g.arch(64, G + 1, 97, 5, 6, 'gilt_moulding', S_, 2); g.set(61, G + 4, 93, 'hall_light'); g.set(67, G + 4, 93, 'hall_light')
    spots = [(x, 98, S_) for x in (48, 53, 58, 70, 75, 80)] + [(x, 119, N) for x in (50, 57, 71, 78)] + [(46, 109, E_), (82, 109, W_)]
    for i, (x, z, f) in enumerate(spots): g.set(x, G + 1, z, face(f'post_door_{i % 4}', f)); g.set(x, G + 4, z, 'lantern'); g.set(x, G + 3, z, 'gilt_moulding'); g.mark(f'point:post_{i}', x, G + 1, z)
    for x, z in ((52, 106), (76, 106), (52, 113), (76, 113), (64, 110)): g.hanging_lamp(x, G + 10, z, 3, 'hall_light')
    for x, z in ((60, 104), (61, 104), (66, 112), (54, 110), (70, 104), (72, 112), (57, 114)): g.set(x, G + 1, z, 'petition_heap')
    g.table(61, G + 1, 107, 6, 2, 'dark_oak'); g.mark('npc:abel', 58, G + 1, 107); g.mark('npc:dinah', 70, G + 1, 108); g.mark('point:work_roads', 64, G + 1, 111); g.mark('chest:cloakroom', 47, G + 1, 116); g.mark('chest:palace', 82, G + 1, 116); g.mark('point:roads_petition', 47, G + 1, 101); g.mark('sign:"Dear all, I have arrived safely." There are 611 sheets like it, and none of them goes on.', 64, G + 3, 104)
    for i in range(3): g.set(49 + i, G + 1, 121 - 1, face('visitor_chair', N)) if i != 1 else None
    g.set(80, G + 1, 114, face('practice_dummy', W_)); g.set(70, G + 1, 125, 'gilt_moulding'); g.set(70, G + 2, 125, face('desk_bell', S_))
    # the bottom of the shaft, where the luggage goes
    for x, z in ((50, 50), (78, 66), (60, 80), (74, 44), (44, 64)): g.crates(x, 6, z, 6); g.set(x + 2, 6, z, 'lantern')
    # four towers and the roads between them, high over everything. Every road leads to a door; not every door leads to a road
    T = ((14, 14, 60), (114, 14, 68), (114, 116, 60), (14, 116, 52))
    for x, z, h in T: g.cyl(x, G - 3, z, 7, 4, 'cold_hearthstone'); spike(g, x, G + 1, z, 5, h, 'brass_tile', seed=x + z)
    for k, ((x0, z0, _), (x1, z1, _)) in enumerate(zip(T, T[1:] + T[:1])):
        for y in (G + 26 + k * 3, G + 42 - k * 2): g.bridge((x0, y, z0), (x1, y, z1), 'ledger_brick', 3, 'gilt_moulding_wall', sag=-6, lamps='hall_light')
        drape(g, (x0 + x1) // 2, G + 30 + k * 3, max(z0, z1) + 3 if z0 == z1 else (z0 + z1) // 2, 20, 2, ('wine_cloth', 'green_baize')[k % 2])
    lit = [(x, y, z) for x, y, z in np.argwhere(g.a == g.id('lantern')) if G - 6 < y < G + 9 and math.hypot(x - cx, z - cz) < R]; g.rail(cx - R - 3, G - 6, cz - R - 3, cx + R + 3, G + 6, cz + R + 3, 'gilt_moulding_wall')
    for x, y, z in lit: g.set(x, y, z, 'gilt_moulding_wall'); g.set(x, y + 1, z, 'lantern')


OPPOSITE = {N: S_, S_: N, E_: W_, W_: E_}


# --- the other landmarks ----------------------------------------------------------------------------------------------
@build('relief_yard', size=(67, 44, 57))
def relief_yard(g):
    g.floor(2, 0, 2, 64, 54, 'heights_turf'); g.walls(1, 1, 1, 65, 3, 55, OLD); g.walls(1, 4, 1, 65, 4, 55, 'ledger_brick_slab[type=bottom]'); g.arch(33, 1, 55, 5, 4, 'gilt_moulding', S_, 1); g.box(31, 1, 55, 35, 5, 55, 'air'); [g.box(x, 1, 55, x, 6, 55, BRICK) for x in (30, 36)]; [g.set(x, 7, 55, 'hall_light') for x in (30, 36)]
    g.cyl(33, 0, 24, 15, 1, 'packed_mud'); g.ring(33, 0, 24, 15, 'cold_hearthstone'); g.mark('boss:eleventh', 33, 1, 20); g.mark('rematch:eleventh', 33, 1, 36); g.mark('point:relief_ring', 33, 1, 30)
    for i, (x, z) in enumerate(((8, 10), (8, 18), (8, 26), (58, 10), (58, 18), (58, 26))): g.set(x, 1, z, face('practice_dummy', E_ if x < 30 else W_)); g.mark('sign:' + ('HANNE. Watch the breath.', 'EDMUND. He never climbs.', 'RUTH. She looks at the window.', 'WALTER. Every ninth name.', 'ABEL. Listen for keys.', 'DINAH. She says it first. Believe her.')[i], x, 4, z)
    for x, z, c in ((12, 44, 'white'), (24, 46, 'light_blue'), (44, 46, 'white'), (56, 44, 'light_blue')):   # tents of folded sheets
        for k in range(5): g.box(x - 4 + k, 1 + k, z - 3, x - 4 + k, 1 + k, z + 3, f'{c}_wool'); g.box(x + 4 - k, 1 + k, z - 3, x + 4 - k, 1 + k, z + 3, f'{c}_wool')
        g.bed(x, 1, z - 2, S_, 'blue', side=False); g.set(x + 1, 1, z + 1, 'lantern'); g.set(x - 1, 1, z - 2, 'barrel[facing=up]')
    g.set(33, 1, 44, 'campfire[lit=true]'); g.set(31, 1, 44, 'waxed_parquet_stairs[facing=west]'); g.set(35, 1, 44, 'waxed_parquet_stairs[facing=east]'); g.set(33, 1, 47, 'cauldron'); g.mark('npc:harold', 36, 1, 47); g.mark('chest:palace', 4, 1, 50); g.mark('point:relief_petition', 62, 1, 50); g.paste(small(washing_line, (11, 5, 3)), 14, 0, 36); g.paste(small(washing_line, (11, 5, 3)), 50, 0, 36)
    for x, z in ((4, 4), (62, 4), (4, 38), (62, 38), (20, 8), (46, 8)): g.lamp_post(x, 1, z, 4, lamp='lantern')
    [g.set(20 + i * 5, 1, 6, 'hat_stand') for i in range(6)]
    # four watchtowers, one for each who came more than once, and banners nobody had time to finish
    for x, z, h in ((3, 3, 22), (63, 3, 26), (3, 53, 18), (63, 53, 22)): spike(g, x, 1, z, 3, h, 'brass_tile', seed=x + z)
    for x in (18, 26, 40, 48): g.box(x, 1, 3, x, 16, 3, 'gilt_moulding_wall'); drape(g, x, 15, 4, 11, 2, ('wine_cloth', 'green_baize')[x % 4 // 2], seal=False)
    for x, z in ((18, 50), (48, 50), (54, 32), (12, 32)): g.tree(x, 1, z, 'birch', 7)
    for k in range(10): a = k * math.pi / 5; g.set(round(33 + 17 * math.cos(a)), 1, round(24 + 17 * math.sin(a)), 'rope_post')


@build('lamp_house', size=(47, 78, 47))
def lamp_house(g):
    c = 23; g.cyl(c, 0, c, 20, 1, PATH); g.cyl(c, 1, c, 13, 8, BRICK); g.cyl(c, 1, c, 11, 7, 'air'); g.cyl(c, 0, c, 11, 1, 'waxed_parquet'); g.cone(c, 9, c, 14, 7, 'brass_tile', r2=7)
    g.tube(c, 1, c, 6, 48, BRICK); g.box(c + 5, 1, c - 2, c + 7, 4, c, 'air'); g.arch(c, 1, c + 13, 3, 5, 'gilt_moulding', S_, 3); g.box(c - 1, 1, c + 10, c + 1, 4, c + 13, 'air')
    [g.ring(c, y, c, 6.6, 'gilt_moulding') for y in (16, 27, 38, 48)]
    for k in range(8): a = k * math.pi / 4 + .39; [g.box(round(c + 6 * math.cos(a)), y, round(c + 6 * math.sin(a)), round(c + 6 * math.cos(a)), y + 2, round(c + 6 * math.sin(a)), 'yellow_stained_glass') for y in (19, 30, 41)]
    g.cyl(c, 49, c, 11, 1, 'waxed_parquet'); g.cyl(c, 48, c, 10, 1, 'gilt_moulding'); g.cyl(c, 47, c, 8, 1, 'gilt_moulding'); g.cyl(c, 50, c, 11, 1, 'gilt_moulding_wall', t=1); g.tube(c, 50, c, 9, 9, 'lamp_glass'); g.cyl(c, 59, c, 10, 1, 'gilt_moulding'); g.cone(c, 60, c, 11, 10, 'brass_tile'); g.box(c, 70, c, c, 74, c, 'gilt_moulding_wall'); g.set(c, 75, c, 'hall_light')
    for k in range(8): a = k * math.pi / 4; g.box(round(c + 9 * math.cos(a)), 50, round(c + 9 * math.sin(a)), round(c + 9 * math.cos(a)), 58, round(c + 9 * math.sin(a)), 'gilt_moulding')
    g.spiral(c, 0, c, 4, 49, 'waxed_parquet', 'gilt_moulding'); g.parapet(c, 0, c, 4, 49, (0, 49), 'waxed_parquet', rail='gilt_moulding_wall'); [(g.set(c + 5, y + 1, c, 'gilt_moulding_wall'), g.set(c + 5, y, c, 'lantern[hanging=true]')) for y in range(6, 48, 6)]; g.ladder(c, 1, c - 5, 49, S_); g.box(c, 50, c - 5, c, 52, c - 5, 'air')
    for k in range(10):   # one glass for every world
        a = math.radians(k * 36 + 18); x, z = round(c + 7.2 * math.cos(a)), round(c + 7.2 * math.sin(a)); g.set(x, 50, z, face('lamp_eye', toward(math.cos(a), math.sin(a)))); g.mark(f'point:lamp_eye_{k}', x, 50, z)
    g.hanging_lamp(c + 3, 58, c + 3, 2, 'hall_light'); g.hanging_lamp(c - 3, 58, c - 3, 2, 'hall_light')
    for k in range(6): a = math.radians(k * 60 + 30); x, z = round(c + 9 * math.cos(a)), round(c + 9 * math.sin(a)); g.set(x, 6, z, 'hall_light'); g.set(x, 7, z, 'chain')
    g.table(c - 9, 1, c - 3, 2, 4, 'dark_oak'); g.shelf(c + 9, 1, c - 2, 3, 4, W_, mix(('hall_light_out', 2), ('barrel[facing=west]', 3), ('glass', 1))); g.stove(c, 1, c - 9, S_, 'cold_hearthstone', 7); g.mark('npc:phyllis', c + 5, 1, c + 8); g.mark('point:lamp_gallery', c + 4, 50, c + 5); g.mark('chest:palace', c - 8, 1, c + 5); g.mark('point:lamp_petition', c - 6, 50, c); g.mark('mob:lamp_moth:3', c + 14, 3, c + 12); g.bed(c + 8, 1, c + 4, W_, 'yellow')
    g.mark('mob:candlecrab:2', c - 3, 1, c + 9)


@build('puppet_theatre', size=(49, 60, 53))
def puppet_theatre(g):
    g.hollow(3, 0, 6, 45, 16, 48, OLD, floor='waxed_parquet', roof='brass_tile', t=2); g.gable(3, 17, 6, 45, 48, 'brass_tile', 'z', pitch=.6, wall=OLD); g.arch(24, 1, 48, 7, 8, 'gilt_moulding', S_, 2); g.box(14, 10, 49, 34, 12, 49, 'wine_cloth'); g.box(14, 13, 49, 34, 13, 49, 'gilt_moulding'); g.box(18, 0, 49, 30, 0, 52, PATH)
    g.box(5, 1, 8, 43, 2, 22, 'waxed_parquet'); g.box(5, 3, 8, 43, 14, 9, 'wine_cloth')
    for x in (5, 6, 7, 41, 42, 43): g.box(x, 3, 21, x, 14, 22, 'wine_cloth')
    g.box(5, 13, 21, 43, 15, 22, 'wine_cloth'); g.box(5, 12, 21, 43, 12, 22, 'gilt_moulding'); [g.set(x, 3, 22, CANDLES) for x in range(9, 41, 3)]
    for x in (12, 36): g.stairs(x, 1, 24, 2, 'waxed_parquet', N, 3)
    for z in range(28, 45, 3): [g.set(x, 1, z, face('visitor_chair', N)) for x in range(9, 40, 2) if abs(x - 24) > 2]
    for x, z in ((13, 31), (17, 34), (31, 28), (35, 37), (11, 40), (29, 43)): g.set(x, 1, z, face('waiting_' + 'abcdfh'[(x + z) % 6], N))
    for x, z in ((14, 15), (34, 15), (24, 36), (14, 40), (34, 40)): g.hanging_lamp(x, 15, z, 4, 'hall_light')
    g.mark('boss:understudy', 24, 3, 14); g.mark('rematch:understudy', 24, 1, 25); g.mark('point:theatre_petition', 12, 1, 45); g.mark('chest:palace', 36, 1, 45); g.mark('mob:stand_in:3', 24, 1, 38); g.mark('sign:TONIGHT: All Six. A play about work. Admission free. Nobody has come.', 24, 4, 46)
    # a front that promises more than the evening holds
    for x in (6, 42): spike(g, x, 1, 47, 3, 34, 'brass_tile', seed=x)
    skin(g, 3, 1, 6, 45, 16, 48, bay=7, storey=8, faces='ew', lit=.7, seed=8); g.box(10, 17, 46, 38, 30, 48, OLD); skin(g, 10, 17, 46, 38, 30, 48, bay=7, storey=7, faces='s', lit=.9, seed=9); g.gable(10, 31, 45, 38, 48, 'brass_tile', 'z', pitch=.8, wall=OLD); g.sphere(24, 36, 48, 3, 'gilt_moulding'); g.sphere(24, 36, 49, 2, 'hall_light')
    for x in (12, 36): drape(g, x, 28, 49, 16, 2, 'wine_cloth')
    for x in (16, 32): g.set(x, 1, 51, 'cold_hearthstone'); g.set(x, 2, 51, 'campfire[lit=true]')


@build('dead_letters', size=(57, 66, 49), base=(28, 6, 24))
def dead_letters(g):
    G = 6; g.hollow(8, G - 5, 8, 48, G + 10, 40, OLD, floor='letter_peat', roof='waxed_parquet', t=2); g.hip(8, G + 11, 8, 48, 40, 'brass_tile', top=G + 20); g.arch(28, G + 1, 40, 5, 5, 'gilt_moulding', S_, 2); g.stairs(28, G - 4, 33, 4, 'waxed_parquet', S_, 5); g.box(26, G, 37, 30, G, 38, 'waxed_parquet'); g.box(24, G, 41, 32, G, 48, PATH)
    g.box(26, G + 1, 33, 30, G + 5, 41, 'air')
    X, Z = np.meshgrid(np.arange(10, 47), np.arange(10, 39), indexing='ij'); h = np.clip(np.hypot(X - 28, Z - 24) - 13 + 3 * g.noise(X, Z, 6), 0, 7).astype(int)
    for k in range(7): m = (h > k) & ~((abs(X - 28) < 4) & (Z > 30)); g.put(X[m], np.full(m.sum(), G - 4 + k), Z[m], mix(('letter_peat', 6), ('birch_planks', 1)))
    for x, z in ((16, 16), (40, 16), (16, 32), (40, 32), (28, 24)): g.hanging_lamp(x, G + 9, z, 5, 'hall_light')
    for x in range(14, 46, 8): g.window(x, G + 3, 40, 3, 5, S_, 'ward_glass', 'gilt_moulding') if abs(x - 28) > 5 else None
    g.spire(12, G + 17, 12, 3, 9, 'brass_tile'); g.box(20, G + 12, 6, 24, G + 17, 7, 'letter_peat'); g.line((22, G + 11, 5), (22, G - 0, 4), 'letter_peat', 1)   # post spills out of the back window
    g.mark('boss:arrears', 28, G - 4, 20); g.mark('rematch:arrears', 24, G + 1, 44); g.mark('point:dead_letters', 28, G - 4, 26); g.mark('chest:peat', 20, G - 4, 24); g.mark('point:grandmothers_ticket', 36, G - 4, 24); g.mark('point:letters_petition', 28, G - 4, 15); g.mark('mob:backlog', 22, G - 4, 18)
    # the chute tower, from the time when the post still came by air
    spike(g, 44, G + 1, 12, 4, 42, 'frost_tile', seed=2); spike(g, 12, G + 1, 36, 3, 26, 'frost_tile', seed=5); skin(g, 8, G + 1, 8, 48, G + 9, 40, bay=8, storey=9, faces='ew', lit=.5, seed=6)
    for k in range(9): g.set(44 - k * 2, G + 34 - k, 17 + k * 2, 'letter_peat'); g.set(44 - k * 2, G + 35 - k, 17 + k * 2, 'petition_heap')
    for x in (18, 38): drape(g, x, G + 9, 41, 8, 1, 'ward_wall', seal=False)


@build('coach_house', size=(43, 52, 45))
def coach_house(g):
    g.hollow(3, 0, 4, 39, 11, 36, BRICK, floor='packed_mud', roof='waxed_parquet', t=1); g.gable(3, 12, 4, 39, 36, 'brass_tile', 'x', pitch=.7, wall=BRICK)
    for x in (11, 21, 31): g.arch(x, 1, 36, 7, 8, 'gilt_moulding', S_, 1); g.box(x - 3, 0, 37, x + 3, 0, 44, PATH)
    for x in (10, 32):   # two state coaches under sheets
        g.box(x - 2, 2, 10, x + 2, 6, 18, 'dust_sheet'); g.box(x - 1, 7, 11, x + 1, 7, 17, 'dust_sheet'); [g.ring(x + s * 3, 2, z, 1.6, 'gilt_moulding', axis='x') for s in (-1, 1) for z in (10, 18)]
    for x in (8, 16, 26, 34): g.hanging_lamp(x, 10, 26, 2, 'hall_light')
    g.hanging_lamp(21, 10, 12, 2, 'hall_light'); [g.box(x, 1, 5, x + 2, 2, 6, 'hay_block') for x in (16, 23)]; g.mark('boss:sedan', 21, 1, 20); g.mark('rematch:sedan', 21, 1, 40); g.mark('point:coach_petition', 5, 1, 34); g.mark('chest:palace', 37, 1, 6); g.mark('mob:footstool:2', 30, 1, 30); g.shelf(21, 1, 5, 4, 3, S_, 'barrel[facing=south]')
    # a clock tower that shows when the coach was expected
    g.box(17, 12, 14, 25, 34, 22, BRICK); skin(g, 17, 13, 14, 25, 33, 22, bay=9, storey=7, lit=.8, seed=12); g.hip(16, 35, 13, 26, 23, 'brass_tile', pitch=1.6); g.box(21, 43, 18, 21, 45, 18, 'gilt_moulding'); g.set(21, 46, 18, 'hall_light')
    g.where(18, 26, 23, 24, 32, 23, lambda X, Y, Z: (X - 21) ** 2 + (Y - 29) ** 2 <= 11, 'hall_light'); g.box(21, 29, 24, 21, 31, 24, 'blackstone'); g.box(21, 29, 24, 23, 29, 24, 'blackstone')
    for x in (4, 38): g.chimney(x, 12, 8, 14, 'bricks')




# --- ten lamps, up to four versions each ------------------------------------------------------------------------------
LAMPS = ['buried_sun', 'last_migration', 'sleeping_kingdom', 'bone_orchard', 'borrowed_moon', 'seventh_expedition', 'false_heaven', 'museum', 'workshop', 'firstmark']
GROUND = dict(buried_sun='polished_basalt', last_migration='coarse_dirt', sleeping_kingdom='mossy_cobblestone', bone_orchard='moss_block', borrowed_moon='green_wool', seventh_expedition='spruce_planks', false_heaven='smooth_quartz', museum='polished_andesite', workshop='oak_planks', firstmark='grass_block')
F_ = lambda k, f=S_: face(f'waiting_{k}', f)
LIT = 'yellow_stained_glass'


def cottage(p, x, z, wall, roof, lit=True, w=2):
    for i in range(-w, w + 1):
        for j in range(3): p(x + i, j, z, wall)
        p(x + i, 3, z, f'{roof}_stairs[facing=north]'); p(x + i, 4, z - 1, f'{roof}_slab[type=bottom]')
    p(x, 0, z, 'oak_door[facing=north,half=lower]'); p(x, 1, z, 'oak_door[facing=north,half=upper]'); p(x - w + 1 if w > 1 else x - 1, 1, z, LIT if lit else 'gray_stained_glass'); p(x + w - 1 if w > 1 else x + 1, 1, z, LIT if lit else 'gray_stained_glass')


def scene(ns, v, p):
    """p(x, y, z, material): the middle of the floor is 0,0,0, south faces the walk."""
    many = lambda cells, m: [p(*c, m) for c in cells]; row = lambda xs, y, z, m: [p(x, y, z, m) for x in xs]
    if ns == 'buried_sun':
        if v == 'none': row(range(-2, 3), 0, -2, 'gray_stained_glass'); row(range(-1, 2), 1, -2, 'shroomlight'); row(range(-1, 2), 2, -2, 'shroomlight'); p(0, 3, -2, 'ochre_froglight'); [p(0, y, -2, 'chain') for y in range(4, 8)]; p(2, 0, 2, 'sleeping_child'); return
        cottage(p, -3, -3, 'deepslate_bricks', 'deepslate_tile', v != 'free', 1); cottage(p, 3, -3, 'mud_bricks', 'deepslate_tile', v != 'free', 1)
        if v == 'keep': many([(-5, 0, 0), (0, 0, -2), (5, 0, 0), (-5, 1, 0), (5, 1, 0), (0, 1, -2)], 'deepslate_brick_wall'); many([(-5, 2, 0), (5, 2, 0), (0, 2, -2)], 'hall_light'); [p(1, y, 2, 'waxed_copper_block') for y in range(6)]; p(0, 0, 2, F_('e', E_))
        if v == 'free': many([(-4, 0, 1), (-1, 0, 0), (2, 0, 1), (4, 0, 3), (-2, 0, 4), (0, 0, -4), (5, 0, -1)], 'campfire[lit=true]'); many([(-3, 0, 3), (1, 0, 3), (3, 0, 0), (0, 0, 2), (-5, 0, 0)], 'snow[layers=2]'); p(-1, 0, 3, F_('g')); p(1, 0, 5, 'hat_stand')
        if v == 'share': p(-3, 0, 1, F_('e', E_)); p(0, 0, 3, F_('e', N)); p(3, 0, 1, F_('e', W_)); [p(0, y, 0, 'chain') for y in range(6, 8)]; p(0, 5, 0, 'shroomlight')
    if ns == 'last_migration':
        if v == 'none': [p(round(5 * math.sin((k - 3) * .5)), 0, round(1 - 4 * math.cos((k - 3) * .5)), 'soul_lantern' if k == 0 else 'lantern') for k in range(7)]; row(range(-5, 6), 0, 2, 'dead_bush'); return
        if v == 'keep':
            for k, x in enumerate((-5, -3, -1, 1)): p(x, 0, 0, 'packed_mud'); p(x, 1, 0, F_('ahdc'[k], E_)); p(x, 0, 1, 'oak_fence'); p(x, 1, 1, 'lantern')
            [p(4, y, -2, 'cobblestone') for y in range(5)]; p(4, 5, -2, 'hall_light')
        if v == 'free': cottage(p, 0, -3, 'white_terracotta', 'spruce'); p(2, 4, -3, 'campfire[lit=true]'); p(-1, 0, 0, F_('f')); p(1, 0, 0, F_('b', W_)); p(3, 0, 1, 'potted_dandelion')
        if v == 'share': cottage(p, -3, -3, 'white_terracotta', 'spruce', True, 1); cottage(p, 3, -3, 'white_terracotta', 'spruce', False, 1); p(0, 0, 0, 'oak_fence'); p(0, 1, 0, 'black_concrete'); p(0, 2, 0, 'black_concrete'); p(1, 0, 1, F_('h', N)); p(-4, 0, 1, 'lantern')
    if ns == 'sleeping_kingdom':
        if v == 'none': [p(x, y, -2, 'dust_sheet') for x in range(-4, 5) for y in range(5 - abs(x))]; p(0, 1, -1, 'hall_light'); p(0, 1, -2, LIT); return
        if v == 'keep': [p(x, y, -4, 'purple_terracotta') for x in range(-4, 5) for y in range(6)]; [p(x, y, -4, LIT) for x in (-1, 0, 1) for y in range(1, 5)]; p(0, 0, -2, face('visitor_chair', N)); p(1, 0, -2, 'white_wool'); p(1, 1, -2, 'white_carpet'); p(-2, 0, -2, CANDLES)
        if v == 'free': many([(-5, 0, -2), (-4, 0, -3), (-4, 1, -3), (4, 0, -3), (3, 0, -4), (5, 0, -1), (4, 1, -3)], 'cobblestone'); [p(x, y, -5, 'orange_stained_glass' if y else 'shroomlight') for x in range(-3, 4) for y in range(3 - abs(x) // 2)]; row((0, 1), 0, 0, 'smooth_quartz_slab[type=top]'); p(0, 1, 0, 'cake'); p(1, 1, 0, CANDLES); p(-1, 0, 0, F_('f', E_)); p(2, 0, 0, face('visitor_chair', W_))
        if v == 'share': [p(x, y, -2, 'purple_terracotta') for x in range(-4, 5) for y in range(5) if not (abs(x) < 2 and y < 3)]; p(-1, 0, 0, F_('a', E_)); p(1, 0, 0, F_('d', W_)); p(0, 0, 0, 'lantern'); p(0, 3, -1, 'hall_light')
    ribs = lambda: [p(sx * round(5 * math.cos(b)), round(6 * math.sin(b)), z, 'bone_block') for z in (-3, 0, 3) for sx in (-1, 1) for b in np.linspace(.05, 1.25, 12)]
    if ns == 'bone_orchard':
        if v == 'none': ribs(); many([(-2, 0, -2), (1, 0, -2), (3, 0, 0)], 'lantern'); row(range(-3, 4), 0, -3, 'barrel[facing=south]'); return
        if v == 'keep': ribs(); many([(x, 5, z) for x in range(-2, 3) for z in (-3, -1, 1, 3)] + [(-4, 5, 0), (4, 5, 0)], 'flowering_azalea_leaves[persistent=true]'); p(0, 0, 1, 'cauldron'); p(1, 0, 1, 'barrel[facing=up]'); p(1, 1, 1, F_('e', W_)); p(-1, 0, 1, 'lantern')
        if v == 'free': [p(x, -1, z, 'farmland[moisture=7]') for x in range(-5, 6) for z in range(-5, 2)]; [p(x, 0, z, 'wheat[age=7]') for x in range(-5, 6) for z in range(-5, 1)]; p(1, 0, 3, F_('b')); p(2, 0, 3, 'red_carpet'); p(-2, 0, 3, 'lantern')
        if v == 'share': p(0, 0, 0, 'campfire[lit=true]'); p(-2, 0, 0, F_('c', E_)); p(2, 0, 0, F_('d', W_)); p(0, 0, -2, F_('f')); p(1, 0, 3, F_('e', N)); [p(x, y, -4, 'bone_block') for x in (-3, 3) for y in range(5)]
    if ns == 'borrowed_moon':
        if v == 'none': [p(x, (abs(x * 3 + z * 7) % 3), z, ('red_wool', 'yellow_wool', 'lime_wool', 'cyan_wool', 'brown_wool')[(x + z * 2) % 5]) for x in range(-5, 4) for z in range(-4, 4)]; row((4, 5), 0, 0, 'light_blue_stained_glass'); p(4, 1, 0, 'lantern'); return
        if v == 'keep': [p(x, 0, z, 'lime_wool') for x in (0, 1, 2) for z in (-1, 0, 1)]; p(1, 1, 0, 'white_wool'); p(2, 1, 0, 'black_wool'); p(3, 1, 0, 'white_wool'); p(3, 2, 0, 'brown_wool'); p(-3, 0, -2, 'gray_wool'); p(-3, 0, 2, F_('h', E_)); p(-1, 0, 3, 'lantern')
        if v == 'free': [p(round(5 * math.cos(a)), 4 + round(3 * math.sin(a)), -3, 'iron_block') for a in np.linspace(0, 6.28, 26)]; many([(-3, 5, -3), (3, 3, -3), (0, 6, -3)], 'sea_lantern'); row((-1, 0, 1), 0, 1, 'dark_oak_slab[type=top]'); p(0, 0, -1, F_('a')); p(1, 1, 1, CANDLES)
        if v == 'share': p(0, 0, 0, 'lectern[facing=south]'); p(1, 0, 0, 'oak_fence'); p(1, 1, 0, 'chain'); [p(x, 0, 2, F_('abdh'[i], N)) for i, x in enumerate((-3, -1, 1, 3))]; p(-2, 0, -2, 'hall_light'); p(2, 0, -2, 'hall_light')
    if ns == 'seventh_expedition':
        flags = ('red', 'yellow', 'green', 'blue', 'white', 'black'); ring6 = [(round(4 * math.cos(k * 1.047)), round(4 * math.sin(k * 1.047))) for k in range(6)]
        if v == 'none': [(p(x, 0, z, 'spruce_fence'), p(x, 1, z, 'spruce_fence'), p(x, 2, z, f'{flags[k]}_wool')) for k, (x, z) in enumerate(ring6)]; many([(x, 0, z) for x in (-1, 0, 1) for z in (-1, 0, 1)], 'spruce_slab[type=top]'); many([(-1, 1, -1), (1, 1, 1), (0, 1, 1), (1, 1, -1), (-1, 1, 1)], 'flower_pot'); p(0, 1, 0, 'lantern'); return
        if v == 'keep': [(p(x, 0, z, F_('cfacfa'[k], toward(-x, -z))), p(round(x * .6), 0, round(z * .6), 'iron_trapdoor[facing=%s,open=true,half=bottom]' % toward(-x, -z))) for k, (x, z) in enumerate(ring6)]; p(0, 0, 0, 'iron_block'); p(0, 1, 0, 'hall_light')
        if v == 'free': p(0, 0, 0, 'oak_fence'); p(0, 1, 0, 'barrel[facing=south,open=true]'); p(1, 0, 1, 'petition_heap'); p(2, 0, -2, 'lantern'); [p(x, y, -4, 'spruce_planks') for x in range(-3, 4) for y in range(4) if (x, y) != (-1, 1)]; p(-1, 1, -4, LIT)
        if v == 'share': many([(x, 0, z) for x in range(-2, 3) for z in (0,)], 'spruce_slab[type=top]'); [p(x, 1, 0, f'{c}_carpet') for x, c in zip(range(-2, 3), flags)]; [p(x, 0, z, F_('abdh'[(x + z) % 4], N if z > 0 else S_)) for x in (-2, 0, 2) for z in (-2, 2)]; p(-3, 1, -3, 'black_concrete'); p(-3, 0, -3, 'oak_fence'); p(0, 1, 0, 'lantern')
    if ns == 'false_heaven':
        [p(x, y, -4, 'smooth_quartz') for x in range(-4, 5) for y in range(5)]; many([(-2, 2, -4), (2, 2, -4)], LIT)
        if v in ('keep', 'none'): [p(x, y, -3, 'scaffolding[distance=0]') for x in (-4, -3, 3, 4) for y in range(4)]; p(0, 0, 0, F_('b')); row((-1, 1, 2), 0, 1, 'white_carpet'); p(2, 0, -1, 'lantern')
        if v == 'free': p(0, 0, 0, face('white_coat', S_)); p(3, 0, -1, 'quartz_pillar'); p(3, 1, -1, 'lantern'); many([(-3, 0, 2), (2, 0, 3)], 'potted_white_tulip')
        if v == 'share': [p(x, 0, 1 + abs(x) % 2, F_('abdgh'[i], E_ if x < 0 else W_)) for i, x in enumerate((-4, -2, 0, 2, 4))]; p(0, 5, -3, 'bell[attachment=ceiling,facing=south]'); p(0, 6, -3, 'quartz_slab[type=top]'); p(-3, 0, -2, 'lantern'); p(3, 0, -2, 'lantern')
    if ns == 'museum':
        [p(x, y, -4, 'light_blue_terracotta') for x in range(-4, 5) for y in range(6)]
        if v in ('keep', 'none'): row((-1, 0, 1), 0, 1, 'dark_oak_slab[type=top]'); p(1, 1, 1, 'lantern'); p(-1, 1, 1, 'petition_heap'); p(0, 0, 0, F_('c')); [p(x, 0, -3, 'glass') for x in (-3, 3)]
        if v == 'free': [p(x, y, -3, 'bricks') for x in range(-1, 2) for y in range(4)]; p(-3, 0, 0, F_('f', E_)); p(-2, 0, 1, 'lantern'); p(2, 0, 1, 'petition_heap')
        if v == 'share': p(0, 0, 0, 'lectern[facing=south]'); many([(-3, 0, 2), (-2, 0, 2)], 'brown_carpet'); p(2, 0, 0, 'cauldron'); p(-1, 0, 0, F_('c', E_)); p(1, 0, 2, F_('a', N)); p(3, 0, 2, F_('g', W_)); p(3, 0, -2, 'hall_light')
    if ns == 'workshop':
        if v != 'share': [p(x, y, -3, 'spruce_planks') for x in range(-3, 4) for y in range(5)]; many([(0, 0, -3)], 'dark_oak_door[facing=north,half=lower]'); many([(0, 1, -3)], 'dark_oak_door[facing=north,half=upper]')
        if v in ('none', 'keep'): p(2, 2, -2, 'lantern'); p(1, 1, -2, 'air')
        if v == 'none': p(0, 2, -2, 'chalk_line')
        if v == 'keep': many([(-2, 1, -3), (2, 1, -3), (2, 3, -3), (-2, 3, -3)], 'chalk_line'); p(0, 0, 0, F_('e', N)); p(-2, 0, 0, 'lantern')
        if v == 'free': many([(-3, 0, -1), (-2, 0, 0), (2, 0, -1), (3, 0, 1), (1, 0, 1)], 'barrel[facing=south,open=true]'); p(0, 0, 1, 'petition_heap'); p(-1, 0, -1, 'lantern')
        if v == 'share': row(range(-2, 3), 0, 0, 'oak_slab[type=top]'); p(-1, 1, 0, 'cake'); p(1, 1, 0, 'lantern'); [p(x, 0, z, F_('abdeghf'[(x + z) % 7], S_ if z < 0 else N)) for x in (-3, -1, 1, 3) for z in (-1, 1) if abs(x) < 3 or z > 0]
    if ns == 'firstmark':
        [p(0, -1, z, 'dirt_path') for z in range(-6, 7)]; [p(1, -1, z, 'dirt_path') for z in range(-6, 7)]
        if v in ('keep', 'none'): row((-3, -2, -1, 2, 3, 4), 0, 0, 'oak_fence'); row((0, 1), 0, 0, 'oak_fence_gate[facing=south]'); p(-1, 1, 0, 'lantern')
        if v == 'none': p(-1, 0, 2, F_('a', E_)); p(1, 0, 2, F_('d', W_)); p(0, 0, -2, F_('c'))
        if v == 'free': p(0, 0, 2, 'white_carpet'); p(-3, 0, -2, 'poppy'); p(3, 0, 1, 'cornflower'); p(-3, 0, 1, 'lantern')
        if v == 'share': [(p(-2, y, z, 'oak_fence'), p(-2, 2, z, 'lantern')) for z in (-4, -1, 2) for y in (0, 1)]; p(1, 0, 1, F_('a', N))
        cottage(p, 4, -3, 'white_terracotta', 'dark_oak', True, 1)


GLOBE = dict(buried_sun='orange', last_migration='light_gray', sleeping_kingdom='blue', bone_orchard='lime', borrowed_moon='white', seventh_expedition='yellow', false_heaven='pink', museum='light_blue', workshop='brown', firstmark='red')


def lamp(ns, v):
    """One world in a glass globe. How large and how open it is depends on what became of the world; all four versions fill the same box."""
    def draw(g):
        c, y0 = 11, 11; R = {'none': 7.4, 'keep': 9, 'free': 9, 'share': 10.4}[v]; g.box(0, 0, 0, 22, 38, 22, 'air')
        q = lambda X, Y, Z: np.sqrt((X - c) ** 2 + (Y - y0) ** 2 + (Z - c) ** 2)
        g.where(0, 0, 0, 22, 22, 22, lambda X, Y, Z: (q(X, Y, Z) <= R + .3) & (q(X, Y, Z) > R - .8) & ((v != 'free') | (Y < y0 + 5)), 'glass')
        ribs = lambda X, Y, Z: (q(X, Y, Z) <= R + .3) & (q(X, Y, Z) > R - .8) & ((abs(X - c) == abs(Z - c)) | ((abs(X - c) < 1) | (abs(Z - c) < 1)) & (Y > y0 + 4))
        g.where(0, y0 - 3, 0, 22, 22, 22, lambda X, Y, Z: ribs(X, Y, Z) & ((v != 'free') | (Y < y0 + 5)), {'none': 'dark_window', 'keep': 'gilt_moulding', 'free': f'{GLOBE[ns]}_stained_glass', 'share': 'lamp_glass'}[v])
        f = y0 - 4; g.where(0, 0, 0, 22, f, 22, lambda X, Y, Z: q(X, Y, Z) <= R - .8, 'packed_mud'); g.where(0, f, 0, 22, f, 22, lambda X, Y, Z: q(X, Y, Z) <= R - .8, GROUND[ns])
        scene(ns, v, lambda x, y, z, m: g.set(c + x, f + 1 + y, c + z, m) if x * x + (y + f + 1 - y0) ** 2 + z * z <= (R - 1) ** 2 else None)
        for a, b in ((4, 4), (-4, 4), (4, -4), (-4, -4)): g.light(c + a, y0 + 2, c + b, 15)
        g.light(c, y0 + 4, c, 15); g.light(c, y0 - 2, c + 5, 14); g.ring(c, f - 1, c, R - .6, 'gilt_moulding'); g.cyl(c, y0 - math.ceil(R), c, 3, 1, 'gilt_moulding')
        # the flame, and the light that comes out of it: this is what one sees from the stone of the arrival
        fire = {'none': 1.2, 'keep': 2.2, 'free': 2.2, 'share': 3}[v]; g.sphere(c, y0 + R - fire - 2, c, fire, 'shroomlight' if v != 'none' else 'hall_light')
        if v != 'none': g.ring(c, y0, c, R + .4, 'hall_light', axis='z'); g.where(0, 0, c, 22, 22, c, lambda X, Y, Z: (abs(q(X, Y, Z) - R - .4) < .8) & ((X + Y) % 3 > 0), f'{GLOBE[ns]}_stained_glass')
        if v == 'share':
            for k in range(16): a = k * math.pi / 8; g.line((c + math.cos(a) * (R + 1), y0 + math.sin(a) * (R + 1), c), (c + math.cos(a) * (R + (3.6 if k % 2 else 5)), y0 + math.sin(a) * (R + (3.6 if k % 2 else 5)), c), 'hall_light')
        if v == 'free':
            for k, (a, b, d) in enumerate(((3, 17, -4), (-5, 19, 2), (6, 22, 3), (-2, 24, -5), (2, 27, 4), (-6, 28, -2), (5, 32, -3), (-3, 34, 3))): g.set(c + a, b, c + d, 'shroomlight' if k % 2 else f'{GLOBE[ns]}_stained_glass')
        top = y0 + math.ceil(R); g.cyl(c, top, c, 3, 2, 'gilt_moulding') if v != 'free' else [g.box(c + a, y0 + 5, c + b, c + a, top + 1, c + b, 'chain') for a, b in ((7, 0), (-7, 0))] and g.box(c - 7, top + 2, c, c + 7, top + 2, c, 'gilt_moulding'); g.box(c, top + 2, c, c, 38, c, 'chain')
        if v == 'none' and ns not in ('false_heaven', 'museum', 'workshop', 'firstmark'):   # under a dust sheet, somebody moves about
            g.where(0, y0 + 1, 0, 22, 22, 22, lambda X, Y, Z: (q(X, Y, Z) <= R + .9) & (q(X, Y, Z) > R - .2) & ((X * 5 + Z * 3 + Y) % 11 > 1), 'dust_sheet')
            for k in range(28):
                a = k * math.pi / 14; x, z = c + (R + .4) * math.cos(a), c + (R + .4) * math.sin(a)
                if k % 4 != 1: g.box(x, y0 + 1 - (k * 3) % 5, z, x, y0 + 1, z, 'dust_sheet')
    return draw


for i, ns in enumerate(LAMPS):
    versions = ('none', 'keep', 'free', 'share')
    for v in versions: build(f'lamp_{ns}_{v}', size=(23, 39, 23), base=(11, 0, 11))(lamp(ns, v))


# --- small places between the landmarks -------------------------------------------------------------------------------
def rooms(g, y, wall, floor, *boxes, lamp='hall_light'):
    """Cellar rooms side by side: (x0, z0, x1, z1, height)."""
    for x0, z0, x1, z1, h in boxes: g.box(x0 - 1, y - 1, z0 - 1, x1 + 1, y + h, z1 + 1, wall)
    for x0, z0, x1, z1, h in boxes: g.box(x0, y, z0, x1, y + h - 1, z1, 'air'); g.floor(x0, y - 1, z0, x1, z1, floor, border='gilt_moulding'); g.hanging_lamp((x0 + x1) // 2, y + h - 1, (z0 + z1) // 2, 1, lamp)


@build('cloakroom_vault', size=(27, 24, 25), base=(13, 11, 12))
def cloakroom_vault(g):
    G = 11; g.box(8, G, 8, 18, G, 18, PATH); g.hollow(9, G, 9, 17, G + 6, 16, BRICK, floor='waxed_parquet'); g.hip(9, G + 7, 9, 17, 16, 'brass_tile', pitch=1.2); skin(g, 9, G + 1, 9, 17, G + 6, 16, bay=5, storey=6, faces='ewn', lit=1); g.arch(13, G + 1, 16, 3, 4, 'gilt_moulding', S_, 1); g.box(15, G + 1, 12, 15, G + 1, 14, 'waxed_parquet'); g.set(15, G + 2, 13, face('desk_bell', W_))
    rooms(g, 2, OLD, 'waxed_parquet', (3, 3, 11, 11, 6), (15, 3, 23, 11, 6), (7, 15, 19, 21, 7)); g.box(12, 2, 6, 14, 4, 8, 'air'); g.box(12, 1, 6, 14, 1, 8, 'waxed_parquet'); g.box(18, 2, 12, 19, 4, 14, 'air'); g.box(18, 1, 12, 19, 1, 14, 'waxed_parquet')
    g.box(10, 8, 12, 10, G, 12, 'air'); g.box(10, 2, 11, 10, G + 1, 11, OLD); g.box(10, 2, 12, 10, G, 12, 'air'); g.box(10, 1, 12, 10, 1, 12, 'waxed_parquet'); g.box(9, 2, 12, 9, 4, 12, 'air'); g.box(9, 1, 12, 9, 1, 12, 'waxed_parquet'); g.ladder(10, 2, 12, G, S_); [g.set(x, 2, 3, 'hat_stand') for x in range(3, 12, 2)]; [g.set(x, 2, 11, 'hat_stand') for x in (3, 5, 7)]
    cabinet(g, 16, 2, 3, S_, 4, 7); [g.set(x, 2, 21, 'hat_stand') for x in range(7, 20, 3)]; g.rug(9, 2, 17, 17, 20, 'wine_carpet')
    g.mark('sign:CLOAKROOM. Coats below. Some of them walk.', 13, G + 4, 17); g.mark('mob:train:2', 6, 2, 7); g.mark('mob:stand_in:3', 19, 2, 8); g.mark('mob:candlecrab', 13, 2, 18); g.mark('chest:cloakroom', 13, 2, 21); g.mark('chest:waiting_room', 22, 2, 4)


@build('forgotten_ward', size=(29, 26, 21), base=(14, 12, 10))
def forgotten_ward(g):
    G = 12; g.cyl(14, G, 10, 6, 1, 'cold_hearthstone'); g.cyl(14, G + 1, 10, 4, 7, SHEETS); g.cyl(14, G + 1, 10, 3, 7, 'air'); g.spire(14, G + 8, 10, 5, 6, 'night_tile'); g.arch(14, G + 1, 14, 3, 4, 'gilt_moulding', S_, 2); g.box(14, G + 8, 11, 14, G + 11, 11, 'chain'); g.set(14, G + 7, 11, 'soul_lantern[hanging=true]')
    rooms(g, 2, SHEETS, 'waxed_parquet', (3, 3, 11, 16, 6), (15, 3, 25, 9, 5), (15, 13, 25, 17, 5), lamp='soul_lantern'); g.box(12, 2, 5, 14, 4, 7, 'air'); g.box(12, 1, 5, 14, 1, 7, 'waxed_parquet'); g.box(20, 2, 10, 21, 4, 12, 'air'); g.box(20, 1, 10, 21, 1, 12, 'waxed_parquet')
    g.box(11, 2, 10, 12, 4, 10, 'air'); g.box(12, 2, 10, 12, G, 10, 'air'); g.box(12, 1, 10, 12, 1, 10, 'waxed_parquet'); g.box(12, 2, 9, 12, G + 1, 9, SHEETS); g.ladder(12, 2, 10, G, S_); g.set(12, G + 3, 10, 'gilt_moulding'); g.set(12, G + 2, 9, SHEETS); g.set(12, G + 3, 9, 'gilt_moulding')
    for z in (4, 7, 13, 15): g.set(4, 2, z, face('ward_bed_empty', E_))
    for x in (17, 20, 23): g.set(x, 2, 3, face('ward_bed_empty', S_)); g.set(x + 1, 2, 3, 'dark_oak_planks'); g.set(x + 1, 3, 3, CANDLES)
    cabinet(g, 16, 2, 17, N, 3, 5); g.mark('sign:Ward 41. There were forty. Please knock quietly.', 14, G + 5, 15); g.mark('mob:stand_in:2', 7, 2, 9); g.mark('mob:drawing_hand', 20, 2, 7); g.mark('mob:candlecrab', 18, 2, 15); g.mark('chest:palace', 24, 2, 16); g.mark('chest:waiting_room', 10, 2, 4)


@build('pillar_box', size=(27, 28, 23), base=(13, 11, 11))
def pillar_box(g):
    G = 11; g.cyl(13, G, 11, 5, 1, 'cold_hearthstone'); g.cyl(13, G + 1, 11, 4, 12, 'wine_cloth'); g.cyl(13, G + 1, 11, 3, 11, 'air'); g.cyl(13, G + 1, 11, 4.5, 1, 'blackstone', t=1); g.cyl(13, G + 13, 11, 5, 1, 'gilt_moulding'); g.dome(13, G + 14, 11, 4, 'wine_cloth', h=3); g.box(11, G + 9, 15, 15, G + 9, 15, 'air'); g.box(11, G + 8, 15, 15, G + 8, 15, 'gilt_moulding'); g.arch(13, G + 1, 15, 3, 4, 'gilt_moulding', S_, 2); g.set(13, G + 11, 11, 'lantern[hanging=true]')
    rooms(g, 2, OLD, 'letter_peat', (3, 4, 10, 18, 7), (14, 3, 23, 10, 6), (14, 14, 23, 19, 6)); g.box(11, 2, 6, 13, 4, 8, 'air'); g.box(11, 1, 6, 13, 1, 8, 'letter_peat'); g.box(18, 2, 11, 20, 4, 13, 'air'); g.box(18, 1, 11, 20, 1, 13, 'letter_peat')
    g.box(10, 2, 11, 11, G, 11, 'air'); g.box(11, 1, 11, 11, 1, 11, 'letter_peat'); g.box(11, 2, 10, 11, G + 1, 10, OLD); g.ladder(11, 2, 11, G, S_); g.set(11, G + 3, 11, 'gilt_moulding'); g.set(11, G + 2, 10, 'wine_cloth'); g.set(11, G + 3, 10, 'gilt_moulding')
    for x, z, h in ((4, 5, 3), (4, 16, 4), (8, 17, 2), (22, 4, 3), (15, 18, 3)): g.box(x, 2, z, x + 1, 1 + h, z + 1, 'letter_peat'); g.set(x, 2 + h, z, 'petition_heap')
    for i, x in enumerate((16, 18, 20, 22)): g.set(x, 2, 3, face(f'post_door_{i % 4}', S_))
    g.mark('sign:POST. Last collection: 61 years ago. Next collection: soon.', 13, G + 6, 16); g.mark('mob:backlog', 6, 2, 11); g.mark('mob:errand:2', 18, 2, 7); g.mark('mob:backlog', 19, 2, 16); g.mark('chest:lost_property', 22, 2, 18); g.mark('chest:peat', 9, 2, 5)


@build('goose_crossing', size=(17, 8, 15))
def goose_crossing(g):
    for z in range(15): g.box(5, 0, z, 11, 0, z, 'calcite' if 4 <= z <= 10 and z % 2 == 0 else PATH)
    for x, z in ((3, 3), (13, 11)): g.box(x, 1, z, x, 3, z, 'gilt_moulding_wall'); g.set(x, 4, z, 'red_concrete'); g.set(x, 5, z, 'hall_light'); g.set(x, 6, z, 'gilt_moulding_slab[type=bottom]')
    g.set(2, 1, 9, face('waiting_c', E_)); g.set(2, 1, 7, face('waiting_h', E_)); g.garden(13, 0, 2, 16, 6, ('queue_daisy', 'patience_dock')); g.mark('sign:Geese have priority. They know.', 3, 2, 12); g.mark('mob:queue_goose:4', 8, 1, 7)


@build('mowers_grave', size=(15, 13, 13))
def mowers_grave(g):
    g.tree(11, 1, 4, 'willow', 8); g.garden(3, 0, 5, 6, 8, ('evening_poppy', 'queue_daisy', 'short_grass'), density=.9); g.box(4, 1, 4, 5, 2, 4, 'cold_hearthstone'); g.set(4, 3, 4, 'cold_hearthstone_slab[type=bottom]'); g.set(5, 3, 4, 'cold_hearthstone_slab[type=bottom]'); g.set(8, 1, 9, 'waxed_parquet_stairs[facing=south]'); g.set(9, 1, 9, 'waxed_parquet_stairs[facing=south]'); g.set(7, 1, 4, 'lantern'); g.set(2, 1, 9, 'grindstone[face=floor]')
    g.mark('sign:He mowed the lawn for 88 years. The lawn has only just noticed.', 4, 2, 6); g.mark('point:grave_petition', 9, 1, 11)


@build('lookout', size=(15, 34, 15))
def lookout(g):
    g.cyl(7, 0, 7, 5, 1, 'cold_hearthstone'); g.spiral(7, 1, 7, 4, 22, 'ledger_brick', 'gilt_moulding'); [g.box(7 + a, 1, 7 + b, 7 + a, 22, 7 + b, 'gilt_moulding_wall') for a, b in ((5, 0), (-5, 0), (0, 5), (0, -5))]
    g.cyl(7, 23, 7, 6, 1, 'waxed_parquet'); g.spiral(7, 19, 7, 4, 4, 'ledger_brick', 'gilt_moulding'); g.parapet(7, 1, 7, 4, 22, (0, 23), 'ledger_brick', rail='gilt_moulding_wall'); g.cyl(7, 24, 7, 6, 1, 'gilt_moulding_wall', t=1); [g.box(7 + a, 24, 7 + b, 7 + a, 27, 7 + b, 'gilt_moulding_wall') for a, b in ((4, 4), (-4, 4), (4, -4), (-4, -4))]; g.spire(7, 28, 7, 6, 5, 'brass_tile', tip=None); g.box(7, 24, 7, 7, 26, 7, 'gilt_moulding_wall'); g.set(7, 27, 7, 'hall_light')
    g.set(10, 24, 4, face('visitor_chair', S_)); g.set(4, 24, 4, face('lamp_eye', N)); g.mark('chest:waiting_room', 3, 24, 7); g.mark('sign:From here one can see who is not sitting there.', 11, 25, 7)


@build('surveyors_camp', size=(21, 9, 19))
def surveyors_camp(g):
    for x, z in ((5, 5), (15, 6)):
        for k in range(4): g.box(x - 3 + k, 1 + k, z - 2, x - 3 + k, 1 + k, z + 2, 'green_baize'); g.box(x + 3 - k, 1 + k, z - 2, x + 3 - k, 1 + k, z + 2, 'green_baize')
        g.set(x, 1, z - 1, 'lantern'); g.set(x + 1, 1, z, 'barrel[facing=up]')
    g.set(10, 1, 12, 'campfire[lit=true]'); [g.set(10 + a, 1, 12 + b, face('visitor_chair', toward(-a, -b))) for a, b in ((2, 0), (-2, 0), (0, 2))]
    for x in range(1, 20): g.set(x, 0, 16, 'chalk_line')
    [g.box(x, 1, 16, x, 3, 16, 'grid_post') for x in (3, 9, 15)]; g.set(17, 1, 12, face('lamp_eye', E_)); g.table(4, 1, 11, 2, 1, 'dark_oak'); g.set(4, 2, 11, 'petition_heap')
    g.mark('sign:Day 9,412. Distance to the throne: unchanged. Morale: soup.', 4, 3, 10); g.mark('chest:palace', 16, 1, 5); g.mark('mob:footstool', 12, 1, 14)


@build('little_throne', size=(17, 14, 15))
def little_throne(g):
    g.box(5, 1, 3, 11, 2, 7, 'barrel[facing=up]'); [g.box(x, 3, z, x, 3 + (6 if z == 3 else 2), z, 'state_timber_wall') for x in (5, 11) for z in (3, 7)]; g.box(5, 7, 3, 11, 7, 3, 'state_timber'); g.box(5, 9, 3, 11, 9, 3, 'state_timber'); [g.box(x, 5, 3, x, 5, 7, 'state_timber_slab[type=top]') for x in (5, 11)]; g.set(8, 3, 5, face('sleeping_child', S_)); [g.set(x, 1, 8, 'state_timber_stairs[facing=north]') for x in (7, 8, 9)]
    for i, x in enumerate((3, 6, 10, 13)): g.set(x, 1, 11, face('waiting_' + 'gchf'[i], N))
    [g.set(x, 8, 3, 'lantern[hanging=true]') for x in (7, 9)]; g.set(12, 1, 4, 'petition_heap'); g.mark('sign:Today it is Nettie. Tomorrow it is the goose.', 8, 1, 10); g.mark('mob:queue_goose', 13, 1, 13)


NAMES = dict(buried_sun='The Buried Sun', last_migration='The Last Migration', sleeping_kingdom='The Sleeping Kingdom', bone_orchard='The Bone Orchard', borrowed_moon='The Borrowed Moon', seventh_expedition='The Seventh Expedition', false_heaven='The False Heaven', museum='The Museum of Tomorrow', workshop='The Workshop', firstmark='Home')
site('gatehouse', 'The Forecourt', 0, y='surface', icon='gate', safe=True, known=True, hint='Two hundred and eleven people, very politely')
stand('chair_hall', 'The Throne', icon='throne', known=True, pad=0, hint='It has been empty for forty years. The lights are on')
for i, ns in enumerate(LAMPS):
    x, y = LAMP_AT[i]; site(f'lamp_{ns}_none', f'Lamp: {NAMES[ns]}', 0, at=(x, TZ * -1 + 25), y=150, rise=SEAT + y - TG, pad=0, icon='lamp', hint='A lamp as big as a house', safe=True, known=True, id=f'lamp_{ns}')
site('court_sky', 'The Court of Sky', 0, at=(200, -120), icon='palace', known=True, hint='Half of it has sunk')
site('court_roads', 'The Court of Roads', 0, at=(-205, -120), icon='palace', known=True, hint='Every door leads somewhere')
site('court_night', 'The Court of Night', 0, at=(0, -300), icon='palace', known=True, hint='Eighty paces of beds')
site('relief_yard', 'The Relief Yard', 380, 325, icon='camp', hint='Those who came to help and were too weak')
site('lamp_house', 'The Lamp House', 420, 130, icon='tower', hint='Somebody trims the lamps')
site('puppet_theatre', 'The Theatre', 430, 230, icon='house', hint='Tonight: All Six')
site('dead_letters', 'The Dead Letter Office', 400, 85, icon='house', hint='Sixty years of post')
site('coach_house', 'The Coach House', 640, 330, icon='house', hint='Do get in')
Z_ = ['forecourt', 'sky_heights', 'night_hollows', 'tangle']
repeat('waiting_room', 13, Z_, .6); repeat('puppet_balcony', 17, Z_, .5); repeat('coronation', 19, ['sky_heights', 'tangle', 'night_hollows'], .5); repeat('gate_lodge', 16, ['tangle', 'sky_heights'], .5); repeat('lost_property', 21, Z_, .5); repeat('peat_cutting', 15, ['sky_heights', 'tangle', 'night_hollows'], .5)
ALL_ = Z_[1:] + ['forecourt']
repeat('cloakroom_vault', 21, ALL_, .55); repeat('forgotten_ward', 23, ['night_hollows', 'sky_heights', 'tangle'], .6); repeat('pillar_box', 22, ALL_, .55); repeat('goose_crossing', 19, ['forecourt', 'tangle'], .5); repeat('mowers_grave', 22, ALL_, .5); repeat('lookout', 23, ['tangle', 'sky_heights', 'night_hollows'], .6); repeat('surveyors_camp', 20, ALL_, .5); repeat('little_throne', 25, ALL_, .5)
