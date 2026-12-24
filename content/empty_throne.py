"""The Royal Palace: blocks, land and creatures. Items, recipes, people and quests come from the plan (tools/bridge.py)."""
from wk import *
from rooms import around

GREEN, GILT, WINE, HEARTH, WARD, PAPER, BLUE, INK = '#2f5a46', '#b79a5b', '#6b2a3a', '#8d9299', '#1f2a44', '#efe9dc', '#2f5d8c', '#2b2a28'
CHALK, SKIN, WAX, BRASS, GREY = '#f4f1e8', '#d8b095', '#ece0c0', '#c79a4a', '#9a9a9a'

# Town, throne and garden in the middle. Around them the four kinds of land come again and again, each around the places that belong to it.
world('empty_throne', 'The Royal Palace', act=4, subtitle='A huge palace under the stars, and its throne is empty',
    gen=gen('hills', base=66, amp=10, rough=.3, scale=130, stone='ledger_brick', deep='ledger_brick', edge=1300),
    sky=sky(day=False, time=18000, fog='#2e2a4e', sky='#101634', haze='#e07a3c', aurora=('#ffb060', '#8a5ad0'), stars=True, light=.45, sun=False, fog_near=260, fog_far=900),
    arrival='gatehouse', tint='#2f5a46', zones=[
        zone('garden', 'The Palace Garden', ring(0, 185), 'night_lawn', 'letter_peat', amp=2, base=66, grass='#35654f', sound='night',
             scatter=[sc('hedge_ball', .7, 2), sc('park_bench', .3), sc('park_lamp', .45), sc('patience_dock', .6, 3), sc('visitor_statue', .12), sc('queue_daisy', .8, 6), sc('short_grass', .9, 10)],
             spawns=[sp('queue_goose', 7, (2, 5)), sp('footstool', 4, (1, 2)), sp('stair_sweep', 3, (1, 2))]),
        zone('cold_hills', 'The Cold Hills', around('court_sky'), 'heights_turf', 'letter_peat', amp=20, base=76, grass='#6f7f78', particles='snow', sound='wind',
             scatter=[sc('cold_hearthside', .35), sc('sunk_slab', .3), sc('broken_column', .3, 2), sc('bare_tree', .35), sc('chimney_alone', .16), sc('gold_rock', .25), sc('snow', .9, 24), sc('dead_bush', .3, 2)],
             spawns=[sp('kneeler', 4, 1), sp('stair_sweep', 5, (1, 2)), sp('candlecrab', 4, (1, 2))]),
        zone('dark_valley', 'The Dark Valley', around('dark_valley', 'court_night'), 'hollow_moss', 'letter_peat', amp=6, base=56, grass='#26415a', particles=('glow', .01), sound='night',
             scatter=[sc('bed_on_the_lawn', .3), sc('night_willow', .5), sc('evening_poppy', .9, 6), sc('candle_ring', .25), sc('fern', .7, 4)],
             spawns=[sp('train', 8, (1, 2)), sp('candlecrab', 8, (1, 2)), sp('lamp_moth', 4, (2, 4))]),
        zone('paper_land', 'The Paper Land', around('paper_land'), 'margin_paper', 'margin_paper', stone='margin_paper', amp=16, base=70, grass='#efe9dc', particles='white_ash', sound='wind',
             scatter=[sc('chalk_tree', .5), sc('chalk_house', .06), sc('pencil_stub', .12), sc('paper_fold', .22), sc('ruby_rock', .3), sc('grid_post', .7, 2)],
             spawns=[sp('drawing_hand', 7, (1, 2)), sp('placeholder', 6, (1, 2))]),
        zone('old_roads', 'The Old Roads', around('court_roads', 'coach_house'), 'night_lawn', 'letter_peat', amp=12, base=68, grass='#3b6a52', sound='wind',
             scatter=[sc('signpost', .4), sc('door_alone', .3), sc('bridge_nowhere', .14), sc('milestone', .4), sc('gold_rock', .2), sc('hedge_ball', .3, 2), sc('queue_daisy', .5, 4), sc('short_grass', .9, 8)],
             spawns=[sp('doorward', 5, 1), sp('errand', 6, (1, 2)), sp('train', 3, 1)]),
        zone('palace_hills', 'The Palace Hills', None, 'night_lawn', 'letter_peat', amp=18, base=68, grass='#35654f', sound='night',
             scatter=[sc('gold_rock', .4), sc('hedge_ball', .4, 2), sc('park_lamp', .2), sc('broken_column', .2), sc('visitor_statue', .15), sc('queue_daisy', .6, 5), sc('short_grass', .9, 10), sc('bare_tree', .1)],
             spawns=[sp('stand_in', 5, (2, 3)), sp('stair_sweep', 4, (1, 2)), sp('queue_goose', 3, (2, 4)), sp('kneeler', 2, 1)]),
    ])

# --- blocks ---------------------------------------------------------------------------------------------------------
block('night_lawn', 'Palace Lawn', 'grass', ['#35654f', '#2a5241', '#4a7c62'], hard=.6)
block('heights_turf', 'Worn Heights', 'grass', ['#6f7f78', '#5d6c66', '#8d9299'], hard=.6)
block('hollow_moss', 'Hollow Moss', 'moss', ['#26415a', '#1f3348', '#3a5d78'], hard=.5)
block('letter_peat', 'Letter Peat', 'letters', ['#a8946f', '#d8cdb4', '#6d5a40'], hard=.6, tool='shovel')
block('ledger_brick', 'Ledger Brick', 'bricks', ['#c9bfa8', '#b5aa91', '#8f856f'], shape='set')
block('gilt_moulding', 'Gilt Moulding', 'gold', [GILT, '#d6bd7e', '#8a7140'], shape='set')
block('waxed_parquet', 'Waxed Parquet', 'parquet', ['#7a5233', '#8f6340', '#5d3d25'], shape='set', slip=.68)
block('green_baize', 'Green Baize', 'baize', [GREEN, '#386a53', '#264a39'], shape='set')
block('wine_cloth', 'Wine Cloth', 'cloth', [WINE, '#7f3547', '#54202d'], shape='set')
block('wine_carpet', 'Wine Carpet', 'carpet', [WINE, '#7f3547', GILT])
block('cold_hearthstone', 'Cold Hearthstone', 'stone', [HEARTH, '#7b8087', '#a3a8ae'], shape='set')
block('ward_wall', 'Ward Plaster', 'plaster', ['#31415f', WARD, '#435676'], shape='set')
block('palace_roof', 'Palace Slate', 'roof_tiles', ['#54404f', '#41303f', '#6e5668'], shape='set')
block('ward_glass', 'Frosted Ward Glass', 'glass', ['#b9cfe0', '#d8e6f0', '#8ba9c4'])
block('lamp_glass', 'Lamp Glass', 'glass', ['#f7e3ae', '#fff3cf', '#d9bd77'], light=5, hard=-1, drops=None)
block('hall_light_out', 'Hall Light, out', 'lamp', ['#4a4a55', '#3a3a44', '#8a7140'], hard=.5, drops='hall_light')
block('margin_paper', 'Paper Ground', 'blueprint', [PAPER, '#c6d5e2', BLUE], shape='set', sound='paper', light=3)
block('chalk_line', 'Chalk', 'chalk', [CHALK, '#d8e2ea', BLUE], sound='paper', light=4)
block('hall_light', 'Hall Light', 'lamp', ['#ffe2a0', '#fff3cf', GILT], light=15, glow=True)
block('green_paint', 'Green Paint', 'plaster', ['#3f8a5f', '#4fa070', '#2f6f4a'], text='It is still wet, every morning.')
block('state_timber', 'Palace Timber', 'planks', ['#a67c52', '#8f6840', '#c2976a'], shape='set', text='')
block('worn_timber', 'Smooth Palace Timber', 'smooth', ['#d2b086', '#c9a77c', '#dfc29c'], text='Smooth from many hands.')
block('brass_tile', 'Brass Tile', 'roof_tiles', ['#a8703a', '#8a5628', '#c98f4e'], shape='set')
block('frost_tile', 'Frost Tile', 'roof_tiles', ['#8fb0c4', '#6f93aa', '#b8d2e0'], shape='set')
block('night_tile', 'Night Tile', 'roof_tiles', ['#3a4a86', '#2a3666', '#5468ac'], shape='set')
block('lit_window', 'Lit Window', 'glass', ['#ffd98a', '#fff0c0', '#d9a24a'], light=10, glow=True)
block('dark_window', 'Dark Window', 'glass', ['#2a3350', '#3a4668', '#1a2036'])
block('rose_window', 'Rose Glass', 'glass', ['#ff9a5c', '#ffd070', '#c04a5a'], light=13, glow=True)
block('gilt_seam', 'Gilt Seam', 'ore', [GILT, '#a8946f', '#d6bd7e'], ore=('gilt_seam', 18, 90, 11), hard=2.4)
block('rough_ruby_ore', 'Rough Ruby Ore', 'ore', [PAPER, '#e01830', '#ff5a6e'], ore=('rough_ruby', 30, 95, 10), hard=2.6, light=7, glow=True, sound='paper')
block('patience_dock', 'Dock Plant', 'plant', ['#5f8a5a', '#7fa86f', '#8a4a5a'], drops='dock_leaf')
block('evening_poppy', 'Evening Poppy', 'flower', ['#7a86c8', '#4c5a9a', '#3d5a48'], light=4)
block('queue_daisy', 'Queue Daisy', 'flower', ['#f2ecd8', GILT, '#4f7f5f'])
block('grid_post', 'Blue Post', 'plant', [BLUE, '#6f97bd', '#c6d5e2'], sound='paper')
block('round_window', 'Round Window', 'glass', ['#ff9a5c', '#ffd070', '#c04a5a'], light=13, glow=True, hard=-1, drops=None)

prop = lambda id, name, model, colors=(PAPER, INK), **k: block(id, name, k.pop('look', 'smooth'), list(colors), shape='prop', model=model, **k)


def seat(wood, dark, arm=True):
    legs = [B((x, 0, z), (2, 9, 2), dark, 'wood') for x in (2, 12) for z in (2, 12)]
    back = [B((x, 9, 12), (2, 15, 2), dark, 'wood') for x in (2, 12)] + [B((4, 20, 12.5), (8, 3, 1), wood, 'wood'), B((4, 14, 12.5), (8, 2, 1), wood, 'wood')]
    arms = [B((1, 15, 2), (3, 1, 11), wood, 'wood'), B((2, 11, 2), (2, 4, 2), dark, 'wood'), B((12, 15, 2), (3, 1, 11), '#c9a77c', 'wood'), B((12, 11, 2), (2, 4, 2), dark, 'wood')] if arm else []
    return legs + [B((2, 9, 2), (12, 2, 12), wood, 'wood')] + back + arms


prop('visitor_chair', 'Visitor\'s Chair', seat('#7a5233', '#5d3d25', arm=False), ('#7a5233', '#5d3d25'), sound='wood', tool='axe')
prop('bell_pull', 'Bell Pull', [B((7, 4, 14), (2, 12, 1), WINE, 'cloth'), B((6, 1, 13.5), (4, 4, 2), GILT, 'metal'), B((5, 14, 13), (6, 2, 3), GILT, 'metal')], (WINE, GILT), solid=False, sound='chain')
prop('rope_post', 'Rope and Post', [B((6, 0, 6), (4, 1, 4), GILT, 'metal'), B((7, 1, 7), (2, 14, 2), GILT, 'metal'), B((6.5, 14, 6.5), (3, 2, 3), '#d6bd7e', 'metal'), B((0, 9, 7.5), (7, 2, 1), WINE, 'cloth'), B((9, 9, 7.5), (7, 2, 1), WINE, 'cloth')], (GILT, WINE), sound='metal')
FIREPLACE = [B((0, 0, 8), (16, 3, 8), HEARTH, 'stone'), B((0, 3, 9), (3, 11, 7), HEARTH, 'stone'), B((13, 3, 9), (3, 11, 7), HEARTH, 'stone'), B((0, 14, 8), (16, 2, 8), '#a3a8ae', 'stone'), B((3, 3, 15), (10, 11, 1), '#3a3d42', 'stone'), B((3, 3, 10), (10, 2, 3), '#4a3a2c', 'wood')]
prop('cold_fire', 'Cold Fireplace', FIREPLACE + [B((5, 5, 11), (6, 1, 2), '#8a8a8a', 'paper')], (HEARTH, '#4a3a2c'), use='light_fire')
prop('lit_fire', 'Fireplace', FIREPLACE + [B((4, 5, 10), (3, 7, 3), '#ff9a3c', 'glow', glow=True), B((7, 5, 11), (3, 9, 3), '#ffd070', 'glow', glow=True), B((10, 5, 10), (2, 5, 3), '#ff7a2c', 'glow', glow=True)], ('#ff9a3c', HEARTH), light=15, use='light_fire')
def BED(head, cover, hair, up=0):
    metal = [B((x, 0, 0), (2, 6, 2), '#c9ced6', 'metal') for x in (1, 13)] + [B((x, 0, 28), (2, 14, 2), '#c9ced6', 'metal') for x in (1, 13)] + [B((3, 11, 28.5), (10, 2, 1), '#c9ced6', 'metal')]
    sleeper = [B((5, 8 + up, 20), (6, 5, 6), head, 'skin'), B((4.5, 9 + up, 24), (7, 5, 2.5), hair, 'plain'), B((3, 7, 2), (10, 3, 16), cover, 'cloth')] if head else []
    return [B((1, 3, 0), (14, 4, 29), '#e8e4d8', 'cloth'), B((3, 7, 19), (10, 2, 8), '#fbfaf4', 'cloth'), B((.6, 4, 0), (14.8, 3.6, 18), cover, 'cloth')] + metal + sleeper
prop('ward_bed', 'Ward Bed', BED(SKIN, '#435676', '#6a5140'), ('#435676', '#e8e4d8'), hard=-1, drops=None, sound='wool', text='Fast asleep.')
prop('ward_bed_b', 'Ward Bed', BED('#b98a6a', '#54709a', '#2e2620'), ('#54709a', '#e8e4d8'), hard=-1, drops=None, sound='wool', text='Fast asleep.')
prop('ward_bed_empty', 'Empty Bed', BED(None, '#54709a', '#6a5140'), ('#54709a', '#e8e4d8'), sound='wool', text='Nobody sleeps in it.')
for i, c in enumerate(('#8a4a3a', '#3b6a52', '#54709a', GILT)):
    prop(f'post_door_{i}', 'Painted Door', [B((0, 0, 11), (16, 31, 4), c, 'wood'), B((2, 3, 10.5), (12, 11, 1), c, 'wood'), B((2, 22, 10.5), (12, 6, 1), PAPER, 'letters'), B((5, 17, 10), (6, 2, 1), GILT, 'metal'), B((13, 14, 9.5), (1, 2, 2), GILT, 'metal')], (c, GILT), hard=-1, drops=None, sound='wood')
prop('teapot', 'Teapot', [B((1, 0, 1), (14, 1, 14), '#7a5233', 'wood'), B((4, 1, 5), (7, 6, 6), '#a9c4b4', 'plain'), B((6, 7, 7), (3, 1, 2), '#8aa898', 'plain'), B((11, 3, 7), (3, 2, 2), '#a9c4b4', 'plain'), B((2, 2, 7), (2, 4, 2), '#a9c4b4', 'plain'), B((11, 1, 2), (3, 3, 3), '#fbfaf4', 'plain')], ('#a9c4b4', '#7a5233'), sound='glass', hard=-1, drops=None)
prop('practice_dummy', 'Practice Dummy', [B((7, 0, 7), (2, 12, 2), '#7a5233', 'wood'), B((4, 10, 5), (8, 11, 6), '#c9b48a', 'cloth'), B((0, 17, 7), (16, 2, 2), '#7a5233', 'wood'), B((5, 21, 5), (6, 6, 6), '#d8c8a0', 'cloth'), B((6, 13, 4.5), (4, 5, .6), PAPER, 'letters')], ('#c9b48a', PAPER), sound='wool')
prop('petition_heap', 'Heap of Letters', [B((1, 0, 2), (13, 2, 11), '#e2dac6', 'letters'), B((3, 2, 3), (10, 2, 9), PAPER, 'letters'), B((5, 4, 5), (7, 1, 6), '#d8cdb4', 'letters'), B((9, 5, 7), (2, .6, 2), WINE, 'plain')], (PAPER, '#d8cdb4'), hard=.4, sound='paper', solid=False, drops='letter_peat')
prop('desk_bell', 'Visitors\' Bell', [B((5, 0, 5), (6, 1, 6), GILT, 'metal'), B((6, 1, 6), (4, 3, 4), '#d6bd7e', 'metal'), B((7.5, 4, 7.5), (1, 1, 1), INK, 'metal')], (GILT, '#d6bd7e'), sound='metal', solid=False)
prop('pencil_stub', 'Giant Pencil', [B((5, 0, 5), (6, 26, 6), '#d9a23c', 'stripes'), B((6, 26, 6), (4, 3, 4), '#e8cfa0', 'wood'), B((7, 29, 7), (2, 2, 2), INK, 'plain')], ('#d9a23c', INK), sound='wood', tool='axe')
prop('hat_stand', 'Hat Stand', [B((7, 0, 7), (2, 26, 2), '#5d3d25', 'wood'), B((4, 0, 4), (8, 1, 8), '#5d3d25', 'wood'), B((3, 22, 7), (10, 1, 2), '#5d3d25', 'wood'), B((1, 20, 5), (5, 3, 6), WINE, 'cloth'), B((11, 21, 6), (4, 2, 4), GREEN, 'cloth')], ('#5d3d25', WINE), sound='wood', text='Somebody left a coat.')

prop('old_throne', 'The Empty Throne', [B((0, 0, 0), (16, 2, 16), '#8a7140', 'metal'), B((1, 2, 1), (14, 7, 14), GILT, 'metal'), B((2, 9, 2), (12, 2, 11), WINE, 'cloth'), B((1, 9, 13), (14, 19, 3), GILT, 'metal'), B((3, 11, 12.4), (10, 14, 1), WINE, 'cloth'), B((0, 9, 1), (3, 6, 13), GILT, 'metal'), B((13, 9, 1), (3, 6, 13), GILT, 'metal'), B((0, 15, 1), (3, 1, 13), '#d6bd7e', 'metal'), B((13, 15, 1), (3, 1, 13), '#d6bd7e', 'metal'),
     B((1, 28, 13), (3, 3, 3), '#d6bd7e', 'metal'), B((12, 28, 13), (3, 3, 3), '#d6bd7e', 'metal'), B((6, 28, 13), (4, 4, 3), '#ff5a5a', 'glow', glow=True)], (GILT, WINE), hard=-1, drops=None, sound='metal', light=9, text='Nobody sits on it.')
prop('coach_door', 'Coach Door', [B((0, 0, 7), (16, 16, 3), WINE, 'wood'), B((1, 1, 6.4), (14, 14, 1), '#7f3547', 'wood'), B((2, 6, 4), (8, 2, 2), '#ffd24a', 'metal', glow=True), B((2, 5, 5.5), (3, 4, 1.5), '#e0b84a', 'metal', glow=True)], (WINE, '#e0b84a'), hard=-1, drops=None, sound='wood', light=4)
prop('costume_stand', 'Old Royal Costume', [B((7, 0, 7), (2, 28, 2), '#5d3d25', 'wood'), B((4, 0, 4), (8, 1, 8), '#5d3d25', 'wood'), B((3, 8, 4), (10, 16, 8), WINE, 'cloth'), B((2, 5, 3), (12, 4, 10), '#fbfaf4', 'fur'), B((3, 22, 3), (10, 4, 10), '#fbfaf4', 'fur'), B((7, 9, 3.4), (2, 13, 1), '#e0b84a', 'metal', glow=True), B((0, 12, 6), (3, 12, 4), WINE, 'cloth'), B((13, 12, 6), (3, 12, 4), WINE, 'cloth'), B((5, 28, 5), (6, 3, 6), '#e0b84a', 'metal', glow=True)],
     (WINE, '#fbfaf4'), hard=-1, drops=None, sound='wool', light=4)


def figure(skin, hair, top, legs, tall=28, hat=None, skirt=False, seated=False, extra=()):
    """A person as a block: the queue, and the people inside the lamps."""
    leg = 0 if seated else round(tall * .4); body = round(tall * .34); y = leg if not seated else 6; h = y + body
    out = [B((4, 0, 6), (8, y, 5), legs, 'cloth')] if skirt or seated else [B((4.5, 0, 6.5), (3, y, 4), legs, 'cloth'), B((8.5, 0, 6.5), (3, y, 4), legs, 'cloth')]
    if seated: out += [B((4, 0, 2), (3, 6, 3), legs, 'cloth'), B((9, 0, 2), (3, 6, 3), legs, 'cloth'), B((4, 5, 2), (8, 2, 6), legs, 'cloth')]
    out += [B((4, y, 6), (8, body, 5), top, 'cloth'), B((2, h - body + 1, 6.5), (2, body - 2, 4), top, 'cloth'), B((12, h - body + 1, 6.5), (2, body - 2, 4), top, 'cloth'), B((2, h - body, 6.5), (2, 1, 3), skin, 'skin'), B((12, h - body, 6.5), (2, 1, 3), skin, 'skin')]
    out += [B((5, h, 5), (6, 6, 6), skin, 'skin'), B((4.6, h + 4, 4.8), (6.8, 2.6, 6.8), hair, 'plain'), B((4.8, h + 1, 9), (6.4, 4, 2.4), hair, 'plain'), B((6, h + 2.4, 4.8), (1, 1, .4), INK, 'plain'), B((9, h + 2.4, 4.8), (1, 1, .4), INK, 'plain')]
    if hat: out += [B((3.5, h + 6, 3.5), (9, 1, 9), hat, 'cloth'), B((5, h + 7, 5), (6, 2, 6), hat, 'cloth')]
    return [b for b in out + list(extra)]


FIGURES = dict(
    a=('After you.', figure(SKIN, '#6a5140', '#54709a', '#3a3a44', 28, hat='#3a3a44')),
    b=('I am after her. She is after him.', figure('#b98a6a', '#2e2620', WINE, '#4a2a34', 27, skirt=True)),
    c=('My father was in front of that lamp post.', figure('#e2c0a4', '#c9c9c9', '#7a6a50', '#4a4438', 25, extra=[B((1, 0, 4), (1, 12, 1), '#5d3d25', 'wood')])),
    d=('It does move. I have seen it move.', figure('#8a6248', '#1e1a18', '#c79a4a', '#3b4a44', 28, skirt=True, hat=GREEN)),
    e=('Are we there?', figure(SKIN, '#a8683a', '#8a4a3a', '#3b4a5a', 17)),
    f=('I brought a stool. Best thing I ever did.', figure('#e2c0a4', '#e8e4d8', '#6a7a8a', '#4a5260', 26, seated=True, extra=[B((5, 0, 7), (6, 5, 5), '#7a5233', 'wood')])),
    g=('She was born by the second rope.', figure('#c99a78', '#3a2a20', '#9a7a9a', '#5a4a6a', 27, skirt=True, extra=[B((5, 13, 3), (6, 4, 3), PAPER, 'cloth'), B((9, 14, 2.6), (3, 3, 3), SKIN, 'skin')])),
    h=('I have forgotten what it was. I will know when I get there.', figure('#6f4a36', '#1a1614', '#4f7f5f', '#2f3a34', 29, extra=[B((11, 12, 4), (4, 5, 1), PAPER, 'letters')])))
for k, (line, model) in FIGURES.items(): prop(f'waiting_{k}', 'Somebody Waiting', model, (SKIN, '#54709a'), hard=-1, drops=None, sound='wool', text='Somebody lives in this little world.')

# --- things: all other names, texts, pictures and recipes come from the plan --------------------------------------------
item('helper_bell', 'Helper Bell', 'bell', [GILT, WINE, CHALK], kind='tool', use='helper_bell', stack=1)
food('dock_soup', 'Palace Soup', 'bowl', ['#7fa86f', '#7a5233'], 9, .9, [('regeneration', 20, 0)])

import empty_throne_gear  # noqa: E402,F401

for out, n, *of in (('ledger_brick', 8, 'letter_peat*4', 'clay_ball*2'), ('green_baize', 8, 'green_wool*8'), ('wine_cloth', 8, 'red_wool*8'), ('wine_carpet', 6, 'wine_cloth*2'), ('waxed_parquet', 8, 'oak_planks*7', 'honeycomb*1'), ('gilt_moulding', 8, 'gilt_lead*1', 'smooth_stone*7'), ('cold_hearthstone', 8, 'smooth_stone*7', 'gravel*1'),
                    ('palace_roof', 8, 'letter_peat*1', 'deepslate_tiles*7'), ('ward_glass', 8, 'glass*7', 'candle_wax*1'), ('hall_light', 2, 'candle_wax*2', 'gilt_lead*1', 'glowstone*1'), ('rope_post', 3, 'gilt_lead*1', 'red_wool*1', 'stick*2'), ('visitor_chair', 2, 'oak_planks*5', 'stick*2'), ('cold_fire', 1, 'cold_hearthstone*5', 'oak_log*1')): recipe(out, n, *of)

# --- creatures ------------------------------------------------------------------------------------------------------
legs4 = lambda x, z, h, w, c, pat='wood': [P(f'leg{i}', (sx * x, h, sz * z), [B((-w / 2, -h, -w / 2), (w, h, w), c, pat)], role='leg') for i, (sx, sz) in enumerate(((1, 1), (-1, -1), (-1, 1), (1, -1)))]
two = lambda x, h, w, d, c, pat='cloth': [P(n, (s * x, h, 0), [B((-w / 2, -h, -d / 2), (w, h, d), c, pat), B((-w / 2, -h, -d / 2 - 1.5), (w, 2, d + 1.5), INK, 'plain')], role='leg') for n, s in (('leg_l', -1), ('leg_r', 1))]
mob('doorward', 'Walking Door', hits=5, hurts='normal', speed=.85, traits=['front_armour', 'guards'], voice='wood', gesture='shell', text='Nothing hurts it from the front. Walk around it and hit it from behind.',
    body=[P('body', (0, 8, 0), [B((-10, 0, -2), (20, 34, 4), GREEN, 'wood'), B((-11, 34, -3), (22, 3, 6), GILT, 'metal'), B((-11, -1, -3), (1, 35, 6), GILT, 'metal'), B((10, -1, -3), (1, 35, 6), GILT, 'metal'),
          B((-7, 3, -2.6), (14, 11, 1), '#386a53', 'wood'), B((-7, 17, -2.6), (6, 13, 1), '#386a53', 'wood'), B((1, 17, -2.6), (6, 13, 1), '#386a53', 'wood'), B((-2, 24, -3), (4, 3, 1), '#fbfaf4', 'eyes')], role='body'),
          P('knocker', (0, 24, -3), [B((-2, -4, -1.5), (4, 4, 1.5), GILT, 'metal')], parent='body', role='jaw'),
          P('arm_l', (-11, 32, 0), [B((-4, -16, -2), (4, 16, 4), WINE, 'cloth'), B((-4, -19, -2), (4, 3, 4), '#fbfaf4', 'cloth')], role='arm'), P('arm_r', (11, 32, 0), [B((0, -16, -2), (4, 16, 4), WINE, 'cloth'), B((0, -19, -2), (4, 3, 4), '#fbfaf4', 'cloth')], role='arm')] + two(5, 8, 5, 6, INK),
    attacks=[atk('melee', windup=18, range=3, arc=80, tell='SLAM!', pose='swing'), atk('charge', windup=26, cooldown=130, range=12, length=10, tell='BANG!', power=1.3)])
mob('errand', 'Running Servant', hits=3, hurts='light', speed=1.55, traits=['flees_light'], voice='person', gesture='throw', text='A servant in a hurry. It throws silver trays.',
    body=[P('body', (0, 17, 1), [B((-4, 0, -2), (8, 15, 5), WINE, 'cloth'), B((-4, -6, 1), (3, 8, 2), WINE, 'cloth'), B((1, -6, 1), (3, 8, 2), WINE, 'cloth'), B((-1, 2, -2.4), (2, 11, 1), GILT, 'metal')], rot=(24, 0, 0), role='body'),
          P('head', (0, 31, -6), [B((-3.5, 0, -3.5), (7, 8, 7), '#c9b7a4', 'face:sleepy'), B((-4, 6, -4), (8, 3, 8), '#e2ddd0', 'cloth'), B((-1.5, 0, 3.5), (3, 9, 2), '#e2ddd0', 'cloth')], role='head'),
          P('arm_r', (5, 30, -4), [B((-1.5, -2, -13), (3, 3, 13), WINE, 'cloth')], role='sway'), P('tray', (5, 30, -17), [B((-7, 0, -6), (14, 1, 12), '#c9ced6', 'metal'), B((-3, 1, -3), (6, 1, 5), PAPER, 'letters')], role='sway'),
          P('arm_l', (-5, 30, -4), [B((-1.5, -12, -1.5), (3, 12, 3), WINE, 'cloth')], role='arm')] + two(2.5, 17, 3, 3, '#3a3a44'),
    attacks=[atk('shoot', windup=18, cooldown=70, range=12, look='minecraft:heavy_weighted_pressure_plate', tell='TRAY!', color=GILT, power=.8), atk('melee', windup=14, range=2.4, tell='HURRY!')])
mob('kneeler', 'Kneeling Statue', hits=7, hurts='brutal', speed=.95, size=1.35, traits=['only_moves_unseen'], voice='metal', gesture='charge', text='It only moves when you look away.',
    body=[P('body', (0, 14, 0), [B((-11, 0, -7), (22, 18, 14), GILT, 'metal'), B((-13, 13, -8), (8, 8, 16), '#d6bd7e', 'metal'), B((5, 13, -8), (8, 8, 16), '#d6bd7e', 'metal'), B((-6, 3, -7.6), (12, 11, 1), '#8a7140', 'metal'), B((-9, -3, -6), (18, 4, 12), WINE, 'cloth')], role='body'),
          P('head', (0, 32, -3), [B((-5, 0, -5), (10, 10, 10), GILT, 'metal'), B((-4, 4, -5.6), (8, 2, 1), '#ffd070', 'glow', glow=True), B((-1, 10, -4), (2, 5, 9), WINE, 'feathers')], rot=(18, 0, 0), role='head'),
          P('knee', (-6, 10, -7), [B((-4, -10, -4), (8, 12, 8), GILT, 'metal'), B((-4, -10, -8), (8, 3, 5), '#8a7140', 'metal')], role='leg'), P('shin', (6, 8, 4), [B((-4, -8, -4), (8, 9, 14), GILT, 'metal')], role='leg'),
          P('sword', (12, 26, -6), [B((-1.5, -26, -1.5), (3, 26, 3), '#c9ced6', 'metal'), B((-6, -2, -2), (12, 3, 4), GILT, 'metal'), B((-1.5, 1, -1.5), (3, 8, 3), WINE, 'cloth')], role='arm')],
    attacks=[atk('slam', windup=26, cooldown=70, range=4, radius=4, tell='CLANG!', power=1.0), atk('melee', windup=20, range=4, arc=120, tell='KNEEL!')])
mob('train', 'Empty Cloak', hits=4, hurts='normal', speed=1.2, traits=['invisible_far'], voice='cloth', gesture='grab', text='A long red cloak with nobody inside. It drops Royal Cloth.',
    body=[P('body', (0, 26, 0), [B((-6, -4, -3), (12, 9, 7), WINE, 'cloth'), B((-7, 3, -4), (14, 4, 9), '#fbfaf4', 'fur'), B((-2, 0, -4), (4, 3, 1), GILT, 'metal')], role='body'), P('hood', (0, 33, 0), [B((-5, 0, -4), (10, 10, 9), WINE, 'cloth'), B((-3.5, 1, -4.4), (7, 7, 1), '#1a0c10', 'plain')], role='head'),
          P('fold1', (0, 22, 1), [B((-8, -12, -2), (16, 13, 8), WINE, 'cloth')], role='sway'), P('fold2', (0, 11, 4), [B((-9, -11, -2), (18, 12, 10), '#7f3547', 'cloth')], role='sway'), P('hem1', (0, 3, 13), [B((-9, -3, 0), (18, 4, 14), WINE, 'cloth')], role='tail'), P('hem2', (0, 2, 26), [B((-10, -2, 0), (20, 3, 14), '#7f3547', 'cloth'), B((-10, -2, 14), (20, 3, 3), '#fbfaf4', 'fur')], parent='hem1', role='tail')],
    attacks=[atk('grab', windup=22, cooldown=110, range=5, ticks=34, tell='SWISH!', power=.6), atk('melee', windup=16, range=3, tell='WHIP!')], drops=[('livery_cloth', 1, 3, 1)])
mob('candlecrab', 'Walking Chandelier', hits=5, hurts='normal', speed=1.1, move='climb', traits=['ambush', 'climbs', 'pack'], voice='metal', gesture='grab', text='A chandelier with eight legs. It hangs above you and jumps down, so look up. It drops Chandelier Wax.',
    body=[P('body', (0, 12, 0), [B((-8, 0, -8), (16, 3, 16), BRASS, 'metal'), B((-3, -3, -3), (6, 10, 6), '#8a7140', 'metal'), B((-1, 7, -1), (2, 6, 2), INK, 'metal'), B((-3, -2, -3.6), (2, 2, 1), '#ffd070', 'glow', glow=True), B((1, -2, -3.6), (2, 2, 1), '#ffd070', 'glow', glow=True)], role='body')]
         + [P(f'candle{i}', (x, 15, z), [B((-1.5, 0, -1.5), (3, 6, 3), WAX, 'plain'), B((-1, 6, -1), (2, 3, 2), '#ffb040', 'glow', glow=True)], parent='body', role='bob') for i, (x, z) in enumerate(((-7, -7), (7, -7), (-7, 7), (7, 7), (0, 8)))]
         + [P(f'leg{s}{i}', (s * 8, 13, z), [B((0 if s > 0 else -9, 0, -1), (9, 2, 2), BRASS, 'metal'), B((8 if s > 0 else -10, -13, -1), (2, 15, 2), BRASS, 'metal')], role='leg') for s in (-1, 1) for i, z in enumerate((-7, -2, 3, 8))],
    attacks=[atk('leap', windup=20, cooldown=80, range=9, radius=3, tell='LOOK UP!', power=1.1), atk('zone', windup=18, cooldown=140, range=6, radius=3, ticks=90, tell='HOT WAX!', look='dripping_honey', color='#ffb040', power=.5)], drops=[('candle_wax', 1, 3, 1)])
PUPPET = lambda sash: [P('body', (0, 14, 0), [B((-6, 0, -3), (12, 14, 6), GREEN, 'cloth'), B((-6, 0, -3.4), (3, 14, 1), sash, 'cloth'), B((-8, 12, -4), (16, 4, 8), '#fbfaf4', 'fur'), B((-7, -13, -4), (14, 14, 8), GREEN, 'cloth')], role='body'),
                       P('head', (0, 30, 0), [B((-5, 0, -5), (10, 10, 10), '#e8cfa8', 'wood'), B((-3, 5, -5.5), (2, 2, 1), INK, 'plain'), B((1, 5, -5.5), (2, 2, 1), INK, 'plain'), B((-3, 2, -5.5), (6, 1, 1), WINE, 'plain'), B((-5.5, 9, -5.5), (11, 4, 11), GILT, 'metal')], role='head'),
                       P('arm_r', (7, 27, 0), [B((-1, 0, -2), (4, 14, 4), GREEN, 'cloth'), B((-1.5, 14, -1.5), (5, 5, 3), '#fbfaf4', 'cloth')], role='sway'), P('arm_l', (-7, 27, 0), [B((-3, -13, -2), (4, 13, 4), GREEN, 'cloth')], role='arm'), P('rod', (0, 40, 0), [B((-.5, 0, -.5), (1, 14, 1), INK, 'metal')], parent='head', role='bob')]
mob('stand_in', 'Puppet', hits=4, hurts='light', speed=.8, traits=['pack'], voice='wood', gesture='throw', body=PUPPET(WINE), text='A puppet in royal clothes. When it waves, it pushes you away.',
    attacks=[atk('push', windup=20, cooldown=60, range=8, radius=8, tell='WAVE!', pose='raise', color='#fbfaf4', power=.8), atk('melee', windup=16, range=2.5, tell='CLACK!')])
mob('placeholder', 'Swapper', hits=4, hurts='light', speed=1.05, traits=['blanks'], voice='paper', gesture='grab', text='It changes places with you.',
    body=[P('body', (0, 13, 0), [B((-4, 0, -2), (8, 12, 4), CHALK, 'chalk')], role='body'), P('head', (0, 26, 0), [B((-5, 0, -1), (10, 1, 2), BLUE, 'plain'), B((-5, 9, -1), (10, 1, 2), BLUE, 'plain'), B((-5, 1, -1), (1, 8, 2), BLUE, 'plain'), B((4, 1, -1), (1, 8, 2), BLUE, 'plain')], role='head'),
          P('arm_l', (-5, 24, 0), [B((-3, -12, -1.5), (3, 12, 3), CHALK, 'chalk')], role='arm'), P('arm_r', (5, 24, 0), [B((0, -12, -1.5), (3, 12, 3), CHALK, 'chalk')], role='arm'), P('leg_l', (-2, 13, 0), [B((-1.5, -13, -1.5), (3, 13, 3), CHALK, 'chalk')], role='leg'), P('leg_r', (2, 13, 0), [B((-1.5, -13, -1.5), (3, 13, 3), CHALK, 'chalk')], role='leg')],
    attacks=[atk('custom', hook='swap', windup=16, cooldown=90, range=7, tell='YOU HERE!', pose='point', color=BLUE), atk('melee', windup=14, range=2.4, tell='SCRTCH!')])
mob('footstool', 'Footstool', mood='calm', hits=2, hurts='light', speed=1.1, traits=['follows_player'], voice='small', text='It is friendly and walks behind you.', box=(.9, .6),
    body=[P('body', (0, 6, 0), [B((-7, 0, -6), (14, 3, 12), '#7a5233', 'wood'), B((-6.5, 3, -5.5), (13, 3, 11), WINE, 'cloth'), B((-1, 6, -1), (2, 1, 2), GILT, 'metal')], role='body'), P('tassel', (0, 9, 6), [B((-1, -4, 0), (2, 5, 1), GILT, 'cloth')], parent='body', role='tail')] + legs4(5, 4, 6, 3, '#5d3d25'))
mob('queue_goose', 'Queue Goose', mood='neutral', hits=3, hurts='light', speed=1.0, traits=['follows_player', 'pack'], voice='bird', text='Go close and it walks behind you. It drops feathers.',
    body=bird('#f2ecd8', '#c9c4b0', beak='#d98a3a'), attacks=[atk('melee', windup=16, range=2, tell='HONK!', power=.6)], drops=[('minecraft:feather', 1, 2, 1)])
mob('lamp_moth', 'Lamp Moth', mood='shy', move='fly', hits=1, hurts='light', speed=.9, voice='small', text='It likes lamps and hurts nobody.', box=(.7, .5),
    body=[P('body', (0, 6, 0), [B((-1.5, -1.5, -5), (3, 3, 10), '#c9b48a', 'fur'), B((-1, 0, -6), (2, 2, 2), '#ffd070', 'glow', glow=True)], role='bob')] + [P(f'wing{s}', (s * 1.5, 7, 0), [B((0 if s > 0 else -11, 0, -6), (11, .5, 9), '#efe0c2', 'spots'), B((0 if s > 0 else -8, 0, 3), (8, .5, 6), '#d9bd77', 'spots')], parent='body', role='wing') for s in (-1, 1)], drops=[('glowstone_dust', 0, 1, .4)])
mob('stair_sweep', 'Walking Broom', hits=5, hurts='normal', speed=1.05, traits=['pack'], voice='wood', gesture='charge', text='A broom in a green coat. It sweeps you away.',
    body=[P('body', (0, 14, 0), [B((-3, 0, -2), (6, 12, 4), GREEN, 'cloth'), B((-3.5, 9, -2.5), (7, 3, 5), GILT, 'metal'), B((-1, 12, -1), (2, 9, 2), '#7a5233', 'wood')], role='body'), P('head', (0, 35, 0), [B((-3, 0, -3), (6, 5, 6), '#c9b48a', 'wood'), B((-4, 5, -4), (8, 2, 8), GREEN, 'cloth'), B((-2, 2, -3.5), (1, 1, 1), INK, 'plain'), B((1, 2, -3.5), (1, 1, 1), INK, 'plain')], role='head'),
          P('broom', (0, 14, 0), [B((-1, -8, -1), (2, 8, 2), '#7a5233', 'wood'), B((-6, -14, -2), (12, 6, 4), '#d8b868', 'stripes')], role='sway'), P('arm_l', (-4, 24, 0), [B((-2, -9, -1), (2, 9, 2), GREEN, 'cloth')], role='arm'), P('arm_r', (4, 24, 0), [B((0, -9, -1), (2, 9, 2), GREEN, 'cloth')], role='arm')],
    attacks=[atk('push', windup=22, cooldown=80, range=6, radius=5, tell='SWOOSH!', color='#d8b868', power=.7), atk('melee', windup=18, range=3, arc=140, tell='SWEEP!')])
FINGER = lambda n, x, z, l: P(n, (x, 9, z), [B((-1.5, -9, -1.5), (3, 9, 3), CHALK, 'chalk'), B((-1.5, -1, -l), (3, 3, l), '#dfe6ea', 'chalk')], role='leg')
mob('drawing_hand', 'Drawing Hand', hits=7, hurts='heavy', speed=.95, size=1.5, move='climb', traits=['climbs', 'blanks'], voice='paper', gesture='grab', text='A big white hand of chalk. It drops Living Chalk.',
    body=[P('palm', (0, 9, 0), [B((-7, 0, -5), (14, 5, 13), CHALK, 'chalk'), B((-5, 1, 8), (10, 4, 4), '#c6d5e2', 'chalk'), B((-4, 2, 12), (8, 2, 3), BLUE, 'plain')], role='body'), FINGER('leg_a', -6, -5, 6), FINGER('leg_b', -2, -6, 8), FINGER('leg_c', 2, -6, 8), FINGER('leg_d', 6, -5, 6), FINGER('leg_e', 8, 3, 3), P('pencil', (0, 14, -4), [B((-1, 0, -12), (2, 2, 18), '#d9a23c', 'stripes'), B((-.5, .5, -15), (1, 1, 3), INK, 'plain')], parent='palm', role='bob')],
    attacks=[atk('slam', windup=26, cooldown=90, range=6, radius=4, tell='FLAT HAND!', color=CHALK), atk('lines', windup=22, cooldown=110, range=14, count=3, length=12, width=1, tell='SCRIBBLE!', color=BLUE), atk('grab', windup=22, cooldown=130, range=4, ticks=24, tell='SNATCH!', power=.6)], drops=[('chalk_cord', 1, 2, 1)])

# --- minibosses. What they drop stands in the plan, their tricks are in worlds/EmptyThrone.java ---------------------------
FROST, ROCK, SLEEP, KEYS, BRUISE = '#bfe6f2', '#c98a4a', '#6f7fc8', '#c9ced6', '#e0a030'
miniboss('understudy', 'The Great Puppet', 'It knows the attacks of all six rulers', hits=45, size=1.8, hurts='normal', arena=20, voice='wood', music='miniboss', body=PUPPET(GILT), text='A puppet as tall as a house, with a golden crown.',
    encore=[atk('blink', windup=14, cooldown=90, range=20, tell='SURPRISE!'), atk('rain', windup=26, cooldown=130, range=18, count=14, radius=12, look='green_baize', tell='CURTAIN!', color=GILT)],
    tip='It shows you the attacks of all six rulers, one after the other. Step aside, then hit it.',
    phases=[phase(1, [atk('cone', windup=26, cooldown=70, range=9, angle=70, tell='FROST!', color=FROST, effect='slowness:3:1'), atk('rain', windup=32, cooldown=90, range=18, count=4, radius=8, look='cold_hearthstone', tell='STONES!'), atk('push', windup=20, cooldown=80, range=8, tell='WAVE!')]),
            phase(.6, [atk('dark', windup=26, cooldown=200, range=20, ticks=60, tell='LAMPS OUT!'), atk('blink', windup=20, cooldown=80, range=20, tell='ONE STEP!'), atk('charge', windup=24, cooldown=90, range=14, tell='HEAD FIRST!'), atk('melee', windup=16, range=4, arc=140, tell='CLACK!')]),
            phase(.25, [atk('slam', windup=24, cooldown=60, range=8, radius=6, rings=2, tell='ALL SIX!'), atk('cone', windup=20, cooldown=60, range=9, angle=80, tell='FROST!', color=FROST), atk('blink', windup=16, cooldown=70, range=20, tell='ONE STEP!')])])

wheel = lambda n, x, z: P(n, (x, 6, z), [B((-1, -6, -2), (2, 12, 4), '#5d3d25', 'wood'), B((-1, -2, -6), (2, 4, 12), '#5d3d25', 'wood'), B((-1, -5, -5), (2, 10, 10), GILT, 'metal'), B((-1.5, -1.5, -1.5), (3, 3, 3), '#e0b84a', 'metal')], role='spin')
miniboss('sedan', 'The Empty Coach', 'Nobody drives it', hits=45, size=2.3, hurts='normal', speed=1.25, arena=22, voice='wood', music='miniboss', box=(3.4, 4.0), text='A royal coach with nobody in it. It drives by itself.',
    body=[P('body', (0, 7, 0), [B((-10, 0, -9), (20, 4, 18), INK, 'wood'), B((-9, 4, -8), (18, 14, 16), WINE, 'wood'), B((-10, 18, -9), (20, 3, 18), GILT, 'metal'), B((-6, 21, -5), (12, 2, 10), INK, 'wood'), B((-2, 23, -2), (4, 4, 4), '#e0b84a', 'metal'), B((-6, 8, -8.6), (12, 7, 1), '#b9cfe0', 'glass'), B((-9.6, 8, -4), (1, 7, 8), '#b9cfe0', 'glass'), B((8.6, 8, -4), (1, 7, 8), '#b9cfe0', 'glass'), B((-9, 2, -15), (18, 3, 7), '#5d3d25', 'wood'), B((-1, 2, -26), (2, 2, 12), '#5d3d25', 'wood')], role='body'),
          P('lamp_l', (-11, 20, -10), [B((-1.5, -4, -1.5), (3, 4, 3), '#ffd070', 'glow', glow=True)], parent='body', role='bob'), P('lamp_r', (11, 20, -10), [B((-1.5, -4, -1.5), (3, 4, 3), '#ffd070', 'glow', glow=True)], parent='body', role='bob'), wheel('wheel_a', -11, -9), wheel('wheel_b', 11, -9), wheel('wheel_c', -11, 9), wheel('wheel_d', 11, 9)],
    encore=[atk('charge', windup=20, cooldown=60, range=24, length=24, speed=2, tell='FULL SPEED!'), atk('lines', windup=26, cooldown=130, range=20, count=5, length=20, width=2, tell='ALL LANES!', color=WINE)],
    tip='It drives at you in a straight line. Step aside, then hit it while it turns around.',
    phases=[phase(1, [atk('charge', windup=28, cooldown=70, range=30, length=22, speed=1.5, tell='HERE I COME!'), atk('melee', windup=20, range=4, arc=150, tell='DOOR!')], traits=['stuck_after_charge']),
            phase(.5, [atk('charge', windup=22, cooldown=55, range=30, length=24, speed=1.8, tell='FASTER!'), atk('slam', windup=28, cooldown=110, range=8, radius=6, rings=2, tell='JUMP!'), atk('melee', windup=18, range=4, arc=150, tell='DOOR!')], traits=['stuck_after_charge'])])

# --- the six rulers, two in each court ------------------------------------------------------------------------------------
from empty_throne_builds import HANNE, EDMUND, RUTH, WALTER, ABEL, DINAH  # noqa: E402

RULER = dict(hits=45, music='court', arena=30, voice='person')
SKY_TIP = 'Step aside when she blows frost. He stamps so hard that he gets stuck in the floor: hit him then.'
miniboss('ruler_hanne', 'The Frost Queen', 'Queen of the Court of Sky', HANNE, hurts='heavy', speed=.85, pair='ruler_edmund', size=1.5, text='Where she walks, the fires go out.', tip=SKY_TIP, **RULER,
    encore=[atk('rain', windup=26, cooldown=120, range=22, count=18, radius=14, look='minecraft:packed_ice', tell='SLEET!', color=FROST)],
    phases=[phase(1, [atk('cone', windup=30, cooldown=90, range=13, angle=62, tell='FROST!', color=FROST, effect='slowness:3:1'), atk('zone', windup=26, cooldown=130, range=14, radius=4, ticks=100, look='snowflake', tell='SNOW!', color=FROST, power=.5), atk('melee', windup=20, range=3.4, arc=110, tell='COLD HANDS!', effect='slowness:2:0')]),
            phase(.55, [atk('custom', hook='put_out', windup=16, cooldown=140, range=40, tell='NO FIRE HERE!', pose='point', color=FROST), atk('rain', windup=32, cooldown=110, range=22, count=6, radius=10, look='packed_ice', tell='HAIL!', color=FROST), atk('cone', windup=26, cooldown=80, range=14, angle=74, tell='FROST!', color=FROST, effect='slowness:3:1'), atk('melee', windup=18, range=3.4, arc=110, tell='COLD HANDS!')])])
miniboss('ruler_edmund', 'The Stone King', 'King of the Court of Sky', EDMUND, hurts='heavy', speed=.75, pair='ruler_hanne', size=1.6, text='So heavy that the floor breaks under him.', tip=SKY_TIP, **RULER,
    encore=[atk('slam', windup=30, cooldown=140, range=14, radius=14, rings=4, tell='EARTHQUAKE!', color=HEARTH)],
    phases=[phase(1, [atk('custom', hook='crack', windup=30, cooldown=130, range=20, tell='STAMP!', pose='slam', color=ROCK), atk('slam', windup=28, cooldown=100, range=6, radius=5, tell='BOOM!', color=ROCK), atk('melee', windup=20, range=3.2, tell='FIST!')]),
            phase(.55, [atk('custom', hook='crack', windup=26, cooldown=110, range=20, tell='STAMP!', pose='slam', color=ROCK), atk('custom', hook='stones', windup=36, cooldown=90, range=26, tell='FALLING STONES!', pose='point', color=ROCK), atk('slam', windup=26, cooldown=90, range=8, radius=6, rings=2, tell='BOOM!', color=ROCK)])])
ROAD_TIP = 'Run to the chair that lights up. He sits down there: hit him. She shouts before every attack.'
miniboss('ruler_abel', 'The Tired King', 'King of the Court of Roads', ABEL, hurts='normal', speed=1.1, pair='ruler_dinah', size=1.5, text='He has walked for three hundred years. He only wants to sit down.', tip=ROAD_TIP, **RULER,
    encore=[atk('lines', windup=20, cooldown=90, range=24, count=10, length=24, width=1, tell='ALL ROADS!', color=KEYS)],
    phases=[phase(1, [atk('custom', hook='chair', windup=16, cooldown=240, range=60, tell='A CHAIR!', pose='point', color=BRASS), atk('blink', windup=20, cooldown=90, range=30, tell='ONE STEP!', color=KEYS), atk('melee', windup=16, range=3, arc=100, tell='KEYS!')]),
            phase(.5, [atk('custom', hook='chair', windup=16, cooldown=200, range=60, tell='A CHAIR!', pose='point', color=BRASS), atk('blink', windup=16, cooldown=80, range=30, tell='ONE STEP!', color=KEYS), atk('lines', windup=22, cooldown=90, range=20, count=3, length=20, tell='THIS WAY!', color=KEYS), atk('melee', windup=16, range=3, arc=110, tell='KEYS!')])])
miniboss('ruler_dinah', 'The Loud Queen', 'Queen of the Court of Roads', DINAH, hurts='heavy', speed=1.15, pair='ruler_abel', size=1.5, text='One hears her through ten doors.', tip=ROAD_TIP, **RULER,
    encore=[atk('leap', windup=18, cooldown=70, range=22, radius=6, tell='FROM THE ROOF!', color=BRUISE)],
    phases=[phase(1, [atk('shoot', windup=26, cooldown=110, range=18, look='visitor_chair', count=1, arc=True, tell='CATCH THIS CHAIR!', color=BRUISE, power=1.2), atk('leap', windup=26, cooldown=130, range=14, radius=4, tell='I JUMP!', color=BRUISE), atk('push', windup=22, cooldown=140, range=7, tell='GO AWAY!', color=BRUISE), atk('melee', windup=20, range=3.4, arc=150, tell='ELBOW!', color=BRUISE)]),
            phase(.5, [atk('custom', hook='door_punch', windup=24, cooldown=100, range=60, tell='OUT OF THE DOOR!', pose='swing', color=BRUISE), atk('rain', windup=30, cooldown=140, range=20, count=6, radius=10, look='waxed_parquet', tell='SHELVES!', color=BRUISE), atk('charge', windup=24, cooldown=120, range=16, tell='HEAD FIRST!', color=BRUISE), atk('leap', windup=24, cooldown=130, range=14, radius=4, tell='I JUMP!', color=BRUISE)])])
NIGHT_TIP = 'When the lamps go out, run to one that still burns. Hit him when he stops reading to breathe.'
miniboss('ruler_ruth', 'The Sleep Queen', 'Queen of the Court of Night', RUTH, hurts='normal', speed=.75, pair='ruler_walter', size=1.4, text='She puts the lamps out, and then everybody sleeps.', tip=NIGHT_TIP, **RULER,
    encore=[atk('zone', windup=26, cooldown=130, range=18, radius=6, ticks=110, look='smoke', tell='LIE DOWN!', color=SLEEP)],
    phases=[phase(1, [atk('custom', hook='lamps_out', windup=34, cooldown=260, range=60, tell='LAMPS OUT!', pose='raise', color=SLEEP), atk('cone', windup=26, cooldown=80, range=11, angle=60, tell='SHHH!', color=SLEEP, effect='slowness:3:1'), atk('melee', windup=20, range=3, tell='BEDTIME!')]),
            phase(.55, [atk('custom', hook='lamps_out', windup=30, cooldown=230, range=60, tell='LAMPS OUT!', pose='raise', color=SLEEP), atk('custom', hook='tuck', windup=30, cooldown=110, range=40, tell='BLANKETS!', pose='raise', color='#e8e4d8'), atk('cone', windup=24, cooldown=70, range=11, angle=70, tell='SHHH!', color=SLEEP, effect='slowness:3:1')])])
miniboss('ruler_walter', 'The Book King', 'King of the Court of Night', WALTER, hurts='normal', speed=.95, pair='ruler_ruth', size=1.5, text='He reads aloud all night. Only when he breathes in is he quiet.', tip=NIGHT_TIP, **RULER,
    encore=[atk('shoot', windup=22, cooldown=100, range=26, count=11, spread=110, look='petition_heap', tell='CHAPTER TWO!', color=PAPER)],
    phases=[phase(1, [atk('beam', windup=26, cooldown=110, range=18, length=18, sweep=70, ticks=40, tell='HE READS!', color=PAPER, power=.6), atk('custom', hook='breathe', windup=10, cooldown=160, range=40, tell='(breathes in)', pose='raise', color='#7fa86f'), atk('shoot', windup=18, cooldown=60, range=18, look='paper', count=5, spread=36, tell='PAGES!', power=.7, color=PAPER)]),
            phase(.5, [atk('custom', hook='breathe', windup=10, cooldown=150, range=40, tell='(breathes in)', pose='raise', color='#7fa86f'), atk('beam', windup=24, cooldown=100, range=18, length=18, sweep=90, ticks=44, tell='HE READS!', color=PAPER, power=.6), atk('rain', windup=28, cooldown=110, range=22, count=9, radius=10, look='petition_heap', tell='BOOKS!', color=PAPER), atk('shoot', windup=14, cooldown=50, range=20, look='paper', count=8, spread=60, tell='PAGES!', power=.7, color=PAPER)])])

# --- the Chalk King --------------------------------------------------------------------------------------------------------
DRAFT = [P('body', (0, 22, 0), [B((-7, 0, -4), (14, 20, 8), CHALK, 'chalk'), B((-8, 14, -5), (16, 7, 10), PAPER, 'chalk'), B((-7.4, 4, -4.4), (15, 1, 9), BLUE, 'plain')], role='body'), P('head', (0, 43, 0), [B((-5, 0, -5), (10, 11, 10), CHALK, 'chalk'), B((-3, 5, -5.5), (2, 1, 1), BLUE, 'plain'), B((1, 5, -5.5), (2, 1, 1), BLUE, 'plain'), B((-6, 8, -6), (12, 1, 12), '#c6d5e2', 'plain')], role='head'),
         P('other', (3, 44, 2), [B((-4, 0, -4), (9, 10, 9), '#dfe6ea', 'chalk')], parent='head', role='bob'),
         P('arm_l', (-9, 40, 0), [B((-4, -20, -2.5), (5, 20, 5), CHALK, 'chalk'), B((-3, -23, -2), (3, 3, 4), PAPER, 'chalk')], role='arm'), P('arm_r', (9, 40, 0), [B((-1, -20, -2.5), (5, 20, 5), CHALK, 'chalk')], role='arm'), P('arm_x', (8, 34, 3), [B((0, -14, -2), (3, 14, 3), '#c6d5e2', 'chalk')], role='sway'),
         P('leg_l', (-4, 22, 0), [B((-3, -22, -3), (6, 22, 6), CHALK, 'chalk')], role='leg'), P('leg_r', (4, 22, 0), [B((-3, -22, -3), (6, 22, 6), CHALK, 'chalk')], role='leg'),
         P('cord', (10, 21, -3), [B((-.5, -14, -.5), (1, 15, 1), '#d8cdb4', 'cloth')] + [B((-1.5, -13 + i * 4.5, -1.5), (3, 2, 3), GILT, 'cloth') for i in range(3)], parent='arm_r', role='sway')]
SNAP = lambda wait: atk('custom', hook='chalk_wall', windup=26, cooldown=wait, range=30, tell='A LINE!', pose='swing', color=BLUE)
boss('first_draft', 'The Chalk King', 'A drawing that came alive', DRAFT, hits=110, hurts='brutal', speed=1.0, size=1.8, arena=30, music='first_draft', voice='paper', start='That throne is MINE!', end='Rubbed ... out ...', text='Somebody drew a king, and the drawing came alive.',
    encore=[atk('lines', windup=22, cooldown=90, range=28, count=12, length=28, width=1, tell='GRID!', color=BLUE), atk('rain', windup=26, cooldown=120, range=26, count=20, radius=18, look='margin_paper', tell='PAPER!', color=CHALK)],
    tip='He draws two old bosses to protect him. Beat both, then hit him while he draws the next two.',
    phases=[phase(1, [SNAP(120), atk('melee', windup=22, cooldown=50, range=4, arc=120, tell='SCRATCH!', color=BLUE)]),
            phase(.66, [SNAP(110), atk('lines', windup=26, cooldown=110, range=20, count=3, length=18, tell='STRAIGHT LINES!', color=BLUE), atk('melee', windup=20, cooldown=50, range=4, arc=120, tell='SCRATCH!', color=BLUE)]),
            phase(.33, [SNAP(100), atk('rain', windup=30, cooldown=120, range=24, count=8, radius=11, look='chalk_line', tell='CHALK RAIN!', color=CHALK), atk('lines', windup=24, cooldown=100, range=20, count=4, length=18, tell='STRAIGHT LINES!', color=BLUE), atk('melee', windup=20, cooldown=50, range=4, arc=120, tell='SCRATCH!', color=BLUE)])])

import empty_throne_extra  # noqa: E402,F401
import empty_throne_builds  # noqa: E402,F401
import empty_throne_people  # noqa: E402,F401
