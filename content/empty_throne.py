from wk import *

GREEN, GILT, WINE, HEARTH, WARD, PAPER, BLUE, INK = '#2f5a46', '#b79a5b', '#6b2a3a', '#8d9299', '#1f2a44', '#efe9dc', '#2f5d8c', '#2b2a28'
CHALK, SKIN, WAX, BRASS, GREY = '#f4f1e8', '#d8b095', '#ece0c0', '#c79a4a', '#9a9a9a'

# --- the park -------------------------------------------------------------------------------------------------------
W = world('empty_throne', 'The Empty Throne', act=4, subtitle='Somebody has always been in the chair',
    gen=gen('hills', base=66, amp=8, rough=.3, scale=130, stone='ledger_brick', deep='ledger_brick', edge=1200),
    sky=sky(day=False, time=18000, fog='#2e2a4e', sky='#101634', haze='#e07a3c', aurora=('#ffb060', '#8a5ad0'), stars=True, light=.42, sun=False, fog_near=260, fog_far=900),
    gauge=gauge('cord', 'The cord', 0, 100, 0, colors=(GREEN, GILT, '#b5402f'), text=('Quiet', '', 'Ringing')),
    arrival='gatehouse', tint='#2f5a46', zones=[
        zone('margin', 'The Margin', ring(780, 4000), 'margin_paper', 'margin_paper', stone='margin_paper', amp=3, base=66, grass='#efe9dc',
             scatter=[sc('chalk_tree', .5), sc('chalk_house', .06), sc('pencil_stub', .12), sc('paper_fold', .22), sc('green_strip', .05), sc('grid_post', .7, 2)],
             spawns=[sp('placeholder', 5, (1, 2)), sp('drawing_hand', 4), sp('worldkeepers:scribble', 5, (2, 4)), sp('worldkeepers:eraser', 1, (1, 1)), sp('lamp_moth', 2)], particles='white_ash', sound='wind'),
        zone('forecourt', 'The Forecourt', ring(0, 390), 'night_lawn', 'letter_peat', amp=2, base=66, grass='#35654f',
             scatter=[sc('hedge_ball', .7, 2), sc('park_bench', .3), sc('park_lamp', .45), sc('patience_dock', .8, 4), sc('petition_heap', .3), sc('visitor_statue', .12), sc('queue_daisy', .8, 6), sc('short_grass', .9, 10)],
             spawns=[sp('queue_goose', 6, (2, 5)), sp('stair_sweep', 2), sp('footstool', 4, (1, 2)), sp('errand', 3, (1, 1)), sp('post_dove', 3, (1, 3))], particles=None, sound='night'),
        zone('sky_heights', 'Sky Heights', sector(-15, 115), 'heights_turf', 'letter_peat', amp=20, base=78, grass='#6f7f78',
             scatter=[sc('cold_hearthside', .35), sc('sunk_slab', .3), sc('broken_column', .3, 2), sc('bare_tree', .35), sc('chimney_alone', .16), sc('patience_dock', .4, 2), sc('dead_bush', .3, 2), sc('petition_heap', .2)],
             spawns=[sp('kneeler', 4, (1, 1)), sp('stair_sweep', 3, (1, 2)), sp('candlecrab', 4, (1, 2)), sp('errand', 3), sp('backlog', 3, (1, 1)), sp('footstool', 2), sp('worldkeepers:scribble', 2, (2, 4))], sound='wind'),
        zone('night_hollows', 'Night Hollows', sector(115, 245), 'hollow_moss', 'letter_peat', amp=6, base=56, grass='#26415a',
             scatter=[sc('bed_on_the_lawn', .4), sc('card_cabinet', .3), sc('night_willow', .5), sc('evening_poppy', .8, 5), sc('candle_ring', .25), sc('washing_line', .2), sc('fern', .7, 4), sc('patience_dock', .3, 2)],
             spawns=[sp('stand_in', 4, (2, 4)), sp('drawing_hand', 2), sp('train', 4, (1, 2)), sp('backlog', 3, (1, 1)), sp('candlecrab', 2), sp('lamp_moth', 4, (2, 4)), sp('worldkeepers:smudge', 1, (1, 1))], sound='night'),
        zone('tangle', 'The Tangle', None, 'night_lawn', 'letter_peat', amp=16, base=68, grass='#3b6a52',
             scatter=[sc('signpost', .4), sc('door_alone', .28), sc('bridge_nowhere', .14), sc('milestone', .4), sc('hedge_ball', .4, 2), sc('hat_stand', .16), sc('queue_daisy', .5, 4), sc('short_grass', .9, 8), sc('petition_heap', .2)],
             spawns=[sp('doorward', 4, (1, 1)), sp('errand', 5, (1, 2)), sp('train', 3, (1, 1)), sp('kneeler', 2, (1, 1)), sp('stand_in', 2, (2, 3)), sp('footstool', 2), sp('queue_goose', 2, (1, 3))], sound='wind'),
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
block('hall_light_out', 'Hall Light, Out', 'lamp', ['#4a4a55', '#3a3a44', '#8a7140'], hard=.5, drops='hall_light')
block('dust_sheet', 'Dust Sheet', 'cloth', ['#cfcabd', '#bdb7a8', '#e2ddd0'])
block('margin_paper', 'The Margin', 'blueprint', [PAPER, '#c6d5e2', BLUE], shape='set', sound='paper', light=3)
block('chalk_line', 'Chalk', 'chalk', [CHALK, '#d8e2ea', BLUE], sound='paper', light=4)
block('hall_light', 'Hall Light', 'lamp', ['#ffe2a0', '#fff3cf', GILT], light=15, glow=True)
block('green_paint', 'Green Paint', 'plaster', ['#3f8a5f', '#4fa070', '#2f6f4a'], text='It is only paint. It is still wet, every morning.')
block('state_timber', 'State Timber', 'planks', ['#a67c52', '#8f6840', '#c2976a'], shape='set', text='The same wood as the chair. Nobody planned that.')
block('worn_timber', 'Timber Worn Smooth', 'smooth', ['#d2b086', '#c9a77c', '#dfc29c'], text='People keep resting a hand here.')
block('brass_tile', 'Brass Tile', 'roof_tiles', ['#a8703a', '#8a5628', '#c98f4e'], shape='set')
block('frost_tile', 'Frost Tile', 'roof_tiles', ['#8fb0c4', '#6f93aa', '#b8d2e0'], shape='set')
block('night_tile', 'Night Tile', 'roof_tiles', ['#3a4a86', '#2a3666', '#5468ac'], shape='set')
block('lit_window', 'Window with Somebody In', 'glass', ['#ffd98a', '#fff0c0', '#d9a24a'], light=10, glow=True)
block('dark_window', 'Window, Nobody In', 'glass', ['#2a3350', '#3a4668', '#1a2036'])
block('rose_window', 'Rose Glass', 'glass', ['#ff9a5c', '#ffd070', '#c04a5a'], light=13, glow=True)
block('gilt_seam', 'Gilt Seam', 'ore', [GILT, '#a8946f', '#d6bd7e'], ore=('gilt_lead', 18, 74, 9), hard=2.4)
block('patience_dock', 'Patience Dock', 'plant', ['#5f8a5a', '#7fa86f', '#8a4a5a'])
block('evening_poppy', 'Evening Poppy', 'flower', ['#7a86c8', '#4c5a9a', '#3d5a48'], light=4)
block('queue_daisy', 'Queue Daisy', 'flower', ['#f2ecd8', GILT, '#4f7f5f'])
block('grid_post', 'Construction Line', 'plant', [BLUE, '#6f97bd', '#c6d5e2'], sound='paper')

prop = lambda id, name, model, colors=(PAPER, INK), **k: block(id, name, k.pop('look', 'smooth'), list(colors), shape='prop', model=model, **k)


def seat(wood, dark, arm=True):
    legs = [B((x, 0, z), (2, 9, 2), dark, 'wood') for x in (2, 12) for z in (2, 12)]
    back = [B((x, 9, 12), (2, 15, 2), dark, 'wood') for x in (2, 12)] + [B((4, 20, 12.5), (8, 3, 1), wood, 'wood'), B((4, 14, 12.5), (8, 2, 1), wood, 'wood')]
    arms = [B((1, 15, 2), (3, 1, 11), wood, 'wood'), B((2, 11, 2), (2, 4, 2), dark, 'wood'), B((12, 15, 2), (3, 1, 11), '#c9a77c', 'wood'), B((12, 11, 2), (2, 4, 2), dark, 'wood')] if arm else []
    return legs + [B((2, 9, 2), (12, 2, 12), wood, 'wood')] + back + arms


prop('plain_chair', 'A Plain Wooden Chair', seat('#a67c52', '#86603d'), ('#a67c52', '#86603d'), hard=-1, drops=None, sound='wood', use='empty_throne:chair')
prop('visitor_chair', 'Visitor\'s Chair', seat('#7a5233', '#5d3d25', arm=False), ('#7a5233', '#5d3d25'), sound='wood', tool='axe', use='empty_throne:sit')
prop('white_door', 'A White Door, Still Locked', [B((0, 0, 6), (16, 31, 4), '#fbfaf4', 'plain'), B((2, 3, 5.5), (12, 11, 1), '#eeeade', 'plain'), B((2, 17, 5.5), (12, 11, 1), '#eeeade', 'plain'), B((13, 14, 4), (2, 2, 2), GILT, 'metal'), B((12.5, 11, 5), (2, 2, 1), INK, 'plain')],
     ('#fbfaf4', '#eeeade'), hard=-1, drops=None, sound='wood', light=9, use='empty_throne:door')
prop('three_pegs', 'Three Wooden Pegs', [B((3, 0, 4), (2, 5, 2), '#b98a5a', 'wood'), B((7, 0, 8), (2, 5, 2), '#b98a5a', 'wood'), B((11, 0, 5), (2, 5, 2), '#b98a5a', 'wood'), B((2.5, 5, 3.5), (3, 1, 3), '#86603d', 'wood'), B((6.5, 5, 7.5), (3, 1, 3), '#86603d', 'wood'), B((10.5, 5, 4.5), (3, 1, 3), '#86603d', 'wood')],
     ('#b98a5a', '#86603d'), hard=-1, drops=None, sound='wood', light=6, use='empty_throne:pegs')
prop('page_stand', 'The Page, Back Side Up', [B((7, 0, 7), (2, 12, 2), '#5d3d25', 'wood'), B((4, 0, 4), (8, 1, 8), '#5d3d25', 'wood'), B((2, 12, 3), (12, 1, 11), '#7a5233', 'wood'), B((3, 13, 4), (10, .6, 9), PAPER, 'letters')],
     (PAPER, '#7a5233'), hard=-1, drops=None, sound='paper', light=9, use='empty_throne:page_stand')
prop('bell_pull', 'Bell Pull', [B((7, 4, 14), (2, 12, 1), WINE, 'cloth'), B((6, 1, 13.5), (4, 4, 2), GILT, 'metal'), B((5, 14, 13), (6, 2, 3), GILT, 'metal')], (WINE, GILT), solid=False, sound='chain', use='empty_throne:bell_pull')
prop('rope_post', 'Rope and Post', [B((6, 0, 6), (4, 1, 4), GILT, 'metal'), B((7, 1, 7), (2, 14, 2), GILT, 'metal'), B((6.5, 14, 6.5), (3, 2, 3), '#d6bd7e', 'metal'), B((0, 9, 7.5), (7, 2, 1), WINE, 'cloth'), B((9, 9, 7.5), (7, 2, 1), WINE, 'cloth')], (GILT, WINE), sound='metal', use='empty_throne:rope')
FIREPLACE = [B((0, 0, 8), (16, 3, 8), HEARTH, 'stone'), B((0, 3, 9), (3, 11, 7), HEARTH, 'stone'), B((13, 3, 9), (3, 11, 7), HEARTH, 'stone'), B((0, 14, 8), (16, 2, 8), '#a3a8ae', 'stone'), B((3, 3, 15), (10, 11, 1), '#3a3d42', 'stone'), B((3, 3, 10), (10, 2, 3), '#4a3a2c', 'wood')]
prop('cold_fire', 'Cold Fireplace', FIREPLACE + [B((5, 5, 11), (6, 1, 2), '#8a8a8a', 'paper')], (HEARTH, '#4a3a2c'), use='empty_throne:light_fire')
prop('lit_fire', 'Fireplace', FIREPLACE + [B((4, 5, 10), (3, 7, 3), '#ff9a3c', 'glow', glow=True), B((7, 5, 11), (3, 9, 3), '#ffd070', 'glow', glow=True), B((10, 5, 10), (2, 5, 3), '#ff7a2c', 'glow', glow=True)], ('#ff9a3c', HEARTH), light=15, use='empty_throne:light_fire')

HOUSE = lambda wall, roof, win, lift=0, glow=False: [B((3, 0, 4), (10, 6, 8), wall, 'plain'), B((2, 6 + lift, 3), (12, 2, 10), roof, 'wood'), B((4, 8 + lift, 5), (8, 2, 6), roof, 'wood'), B((10, 9 + lift, 9), (2, 3, 2), '#8a5a4a', 'stone'),
                                                     B((5, 2, 3.5), (2, 2, 1), win, 'plain', glow=glow), B((9, 2, 3.5), (2, 2, 1), win, 'plain', glow=glow)]
prop('tiny_house', 'Model House', HOUSE('#efe0c2', '#8a4a3a', '#ffd070', glow=True), ('#efe0c2', '#8a4a3a'), light=7, hard=-1, drops=None, sound='wood', use='empty_throne:work')
prop('tiny_house_cold', 'Model House, Gone Out', HOUSE('#a9bccb', '#5d7488', '#26303a'), ('#a9bccb', '#5d7488'), hard=-1, drops=None, sound='wood', use='empty_throne:work')
prop('tiny_house_loose', 'Model House, Roof Coming Off', HOUSE('#efe0c2', '#8a4a3a', '#ffd070', lift=4, glow=True), ('#efe0c2', '#8a4a3a'), light=5, hard=-1, drops=None, sound='wood', use='empty_throne:work')
prop('tiny_house_lost', 'Model House, Given Up', [B((3, 0, 4), (10, 2, 8), '#7f8a92', 'stone'), B((4, 2, 6), (3, 1, 4), '#5d7488', 'wood'), B((9, 2, 5), (3, 2, 3), '#5d7488', 'wood')], ('#7f8a92', '#5d7488'), hard=-1, drops=None, sound='wood')

def BED(head, cover, hair, up=0):
    metal = [B((x, 0, 0), (2, 6, 2), '#c9ced6', 'metal') for x in (1, 13)] + [B((x, 0, 28), (2, 14, 2), '#c9ced6', 'metal') for x in (1, 13)] + [B((3, 11, 28.5), (10, 2, 1), '#c9ced6', 'metal')]
    sleeper = [B((5, 8 + up, 20), (6, 5, 6), head, 'skin'), B((4.5, 9 + up, 24), (7, 5, 2.5), hair, 'plain'), B((3, 7, 2), (10, 3, 16), cover, 'cloth')] if head else []
    return [B((1, 3, 0), (14, 4, 29), '#e8e4d8', 'cloth'), B((3, 7, 19), (10, 2, 8), '#fbfaf4', 'cloth'), B((.6, 4, 0), (14.8, 3.6, 18), cover, 'cloth')] + metal + sleeper


prop('ward_bed', 'Ward Bed', BED(SKIN, '#435676', '#6a5140'), ('#435676', '#e8e4d8'), hard=-1, drops=None, sound='wool', use='empty_throne:sleeper')
prop('ward_bed_b', 'Ward Bed', BED('#b98a6a', '#54709a', '#2e2620'), ('#54709a', '#e8e4d8'), hard=-1, drops=None, sound='wool', use='empty_throne:sleeper')
prop('ward_bed_awake', 'Ward Bed, Somebody Awake', BED(SKIN, '#8a9ab5', '#6a5140', up=4) + [B((6, 14, 19.6), (1, 1, .5), INK, 'plain'), B((9, 14, 19.6), (1, 1, .5), INK, 'plain')], ('#8a9ab5', '#e8e4d8'), light=4, hard=-1, drops=None, sound='wool', use='empty_throne:work')
prop('ward_bed_empty', 'Empty Bed', BED(None, '#54709a', '#6a5140'), ('#54709a', '#e8e4d8'), sound='wool', text='Made with hospital corners. Nobody has slept in it for 199 years.')
for i, c in enumerate(('#8a4a3a', '#3b6a52', '#54709a', GILT)):
    prop(f'post_door_{i}', 'Sorting Door', [B((0, 0, 11), (16, 31, 4), c, 'wood'), B((2, 3, 10.5), (12, 11, 1), c, 'wood'), B((2, 22, 10.5), (12, 6, 1), PAPER, 'letters'), B((5, 17, 10), (6, 2, 1), GILT, 'metal'), B((13, 14, 9.5), (1, 2, 2), GILT, 'metal')], (c, GILT), hard=-1, drops=None, sound='wood', use='empty_throne:work')
prop('teapot', 'The Teapot in Your Care', [B((1, 0, 1), (14, 1, 14), '#7a5233', 'wood'), B((4, 1, 5), (7, 6, 6), '#a9c4b4', 'plain'), B((6, 7, 7), (3, 1, 2), '#8aa898', 'plain'), B((11, 3, 7), (3, 2, 2), '#a9c4b4', 'plain'), B((2, 2, 7), (2, 4, 2), '#a9c4b4', 'plain'), B((11, 1, 2), (3, 3, 3), '#fbfaf4', 'plain')], ('#a9c4b4', '#7a5233'), sound='glass', hard=-1, drops=None, use='empty_throne:teapot')
prop('practice_dummy', 'Practice Dummy', [B((7, 0, 7), (2, 12, 2), '#7a5233', 'wood'), B((4, 10, 5), (8, 11, 6), '#c9b48a', 'cloth'), B((0, 17, 7), (16, 2, 2), '#7a5233', 'wood'), B((5, 21, 5), (6, 6, 6), '#d8c8a0', 'cloth'), B((6, 13, 4.5), (4, 5, .6), PAPER, 'letters')], ('#c9b48a', PAPER), sound='wool', use='empty_throne:dummy')
prop('petition_heap', 'Heap of Petitions', [B((1, 0, 2), (13, 2, 11), '#e2dac6', 'letters'), B((3, 2, 3), (10, 2, 9), PAPER, 'letters'), B((5, 4, 5), (7, 1, 6), '#d8cdb4', 'letters'), B((9, 5, 7), (2, .6, 2), WINE, 'plain')], (PAPER, '#d8cdb4'), hard=.4, sound='paper', solid=False, drops='letter_peat', use='empty_throne:petition')
prop('desk_bell', 'Visitors\' Bell', [B((5, 0, 5), (6, 1, 6), GILT, 'metal'), B((6, 1, 6), (4, 3, 4), '#d6bd7e', 'metal'), B((7.5, 4, 7.5), (1, 1, 1), INK, 'metal')], (GILT, '#d6bd7e'), sound='metal', solid=False, use='empty_throne:visitors_bell')
prop('lamp_eye', 'Viewing Glass', [B((7, 0, 7), (2, 11, 2), BRASS, 'metal'), B((4, 0, 4), (8, 1, 8), '#7a5233', 'wood'), B((5, 11, 1), (6, 6, 12), BRASS, 'metal'), B((4, 10, 0), (8, 8, 2), '#8a7140', 'metal'), B((6, 12, 13), (4, 4, 2), '#b9cfe0', 'glass')], (BRASS, '#7a5233'), sound='metal', use='empty_throne:lamp_view')
prop('pencil_stub', 'A Pencil, for Scale', [B((5, 0, 5), (6, 26, 6), '#d9a23c', 'stripes'), B((6, 26, 6), (4, 3, 4), '#e8cfa0', 'wood'), B((7, 29, 7), (2, 2, 2), INK, 'plain')], ('#d9a23c', INK), sound='wood', tool='axe')
prop('hat_stand', 'Hat Stand', [B((7, 0, 7), (2, 26, 2), '#5d3d25', 'wood'), B((4, 0, 4), (8, 1, 8), '#5d3d25', 'wood'), B((3, 22, 7), (10, 1, 2), '#5d3d25', 'wood'), B((1, 20, 5), (5, 3, 6), WINE, 'cloth'), B((11, 21, 6), (4, 2, 4), GREEN, 'cloth')], ('#5d3d25', WINE), sound='wood', text='Eleven coats. Eleven people went upstairs to help.')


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
for k, (line, model) in FIGURES.items(): prop(f'waiting_{k}', 'Somebody Waiting', model, (SKIN, '#54709a'), hard=-1, drops=None, sound='wool', text=line)
prop('sleeping_child', 'Somebody Asleep', [B((2, 0, 1), (12, 3, 14), '#c26a3a', 'cloth'), B((5, 2, 11), (6, 5, 5), SKIN, 'skin'), B((4.6, 5, 11), (6.8, 2.4, 5.4), '#8a4a2a', 'plain')], ('#c26a3a', SKIN), hard=-1, drops=None, sound='wool')
prop('white_coat', 'A White Coat', [B((4, 5, 10), (8, 12, 3), '#f4f1e8', 'cloth'), B((2, 8, 10), (2, 9, 3), '#f4f1e8', 'cloth'), B((12, 8, 10), (2, 9, 3), '#f4f1e8', 'cloth'), B((0, 4, 8), (16, 1, 7), '#7a5233', 'wood'), B((1, 0, 9), (2, 4, 5), '#5d3d25', 'wood'), B((13, 0, 9), (2, 4, 5), '#5d3d25', 'wood')], ('#f4f1e8', '#7a5233'), hard=-1, drops=None, sound='wool')

# --- items ----------------------------------------------------------------------------------------------------------
item('knotted_cord', 'The Knotted Cord', 'cord', ['#d8cdb4', '#8a7140', WINE], 'Right click: the power of the chosen knot. Crouch and right click: choose another knot. When a knot rings, crouch and stand still. Right click a friend with it to hand over a knot.', kind='key', use='empty_throne:cord', stack=1)
item('ticket_212', 'Ticket, Number 212', 'ticket', [PAPER, WINE], 'It says that you are next. You do not have to do anything with it.', kind='key', stack=1)
item('page', 'The Page', 'letter', [PAPER, BLUE, INK], 'On the front, eight peoples once signed "We say no". The back has nine empty lines, one for each world. Right click with it to see who has signed.', kind='key', use='empty_throne:page', stack=1)
item('chalk_cord', 'The Chalk Cord', 'cord', [CHALK, '#c6d5e2', BLUE], 'It is only a drawing. It still has nine knots.', kind='curio')
item('gilt_lead', 'Gilt Lead', 'ingot', [GILT, '#8a7140', '#6f7178'], 'Looks like gold, weighs like lead.')
item('seal_of_office', 'Seal of Office', 'seal', [WINE, GILT], 'Six people have been waiting to put this down.')
item('thank_you_note', 'Thank-you Note', 'letter', [PAPER, '#4f7f5f'], 'In 300 years no ruler ever got one.')
item('livery_cloth', 'Livery Cloth', 'cloth', [WINE, GILT], 'Pressed every morning. Worn by nobody.')
item('candle_wax', 'Chandelier Wax', 'dust', [WAX, '#cbb98a'], 'Still warm, somewhere in the middle.')
item('silver_tray', 'Silver Tray', 'coin', ['#c9ced6', '#8d9299'], 'Somebody carried a message on it, at a run.')
item('puppet_glove', 'Puppet Glove', 'cloth', ['#fbfaf4', '#c9c9c9'], 'It gives a small wave now and then.')
item('dock_leaf', 'Patience Dock Leaf', 'leaf', ['#5f8a5a', '#8a4a5a'], 'Grows where people stand for a long time.')
item('ticket_half', 'Half a Ticket', 'ticket', [PAPER, '#8a7140'], 'The bottom half. The question is on it, in small careful letters.', kind='key', stack=1)
item('green_brush', 'Basil\'s Other Brush', 'tool', ['#3f8a5f', '#7a5233'], 'Use it on the Margin. It is only paint.', kind='tool', use='empty_throne:paint', stack=1)
item('hannes_coat', 'A Long Felt Coat', 'cloth', ['#b5563a', '#5a3a30', GILT], 'Twenty-four buttons. It was made for somebody broad. Have it with you when you fight Hanne.', kind='key', stack=1)
item('returned_slip', 'A Loan Slip', 'letter', ['#dfe4ea', '#3a5a8a'], 'Stamped RETURNED, dated today. Have it with you when you fight Edmund.', kind='key', stack=1)
item('osberts_note', 'Osbert\'s Note', 'letter', ['#f2e6c8', '#8a5a9a'], '"The lamp is lit. O." Have it with you when you fight Ruth.', kind='key', stack=1)
item('second_cup', 'The Second Cup', 'cup', ['#e8dcc8', '#6f8a5a'], 'Medlar sets two every morning and does not know why. Have it with you when you fight Walter.', kind='key', stack=1)
item('bide_key', 'A House Key', 'key', ['#8a7140', '#5d3d25'], 'Third door past the well. The house is still there. Have it with you when you fight Abel.', kind='key', stack=1)
item('agnes_letter', 'A Letter from Agnes', 'letter', ['#efe2cc', '#b5402f'], '"Dear Dinah, you said you had arrived safely. Then what?" Have it with you when you fight Dinah.', kind='key', stack=1)
item('lamp_wick', 'Lamp Wick', 'thread', [WAX, '#ff9a3c'], 'Phyllis counts them. There were ten.', kind='key')
item('odd_seeds', 'Seeds Nobody Can Name', 'seed', ['#7fa86f', '#ffd070'], 'A pocketful. They were not there last night.', kind='curio')
item('loose_string', 'A Piece of String', 'thread', ['#d8cdb4', '#8a7140'], '"String. Was importent."', kind='curio')

food('waiting_tea', 'Waiting-room Tea', 'cup', ['#a9c4b4', '#8a5a30'], 3, .6, [('regeneration', 6, 0), ('speed', 40, 0)], 'Made at nine this morning, or on some other morning.')
food('gate_loaf', 'Gate Loaf', 'bread', ['#c9944f', '#8a5a30'], 8, .9, [('regeneration', 10, 0)], 'Still warm. Nobody will say who bakes it.')
food('dock_soup', 'Dock Soup', 'bowl', ['#7fa86f', '#7a5233'], 7, .8, [('resistance', 60, 0)], 'Eaten standing up, for 600 years.')
food('coronation_cake', 'Coronation Cake', 'bread', ['#fbf4e4', WINE], 10, 1., [('absorption', 90, 1), ('strength', 40, 0)], 'Baked for a day that did not happen. It has kept very well.')

family('sovereign', 'Sovereign', 'state', [GILT, GREEN, WINE], metal='gilt_lead', boss='seal_of_office', puzzle='thank_you_note', text='What you beat leaves its service. You can hold three and call them in. When they have served, they bow and go.',
       sword='Sovereign Sword', bow='Sovereign Bow', staff='Sovereign Staff', daggers='Sovereign Daggers', hammer='Sovereign Hammer', catalyst='Sovereign Catalyst', scythe='Sovereign Scythe', gauntlets='Sovereign Gauntlets', flail='Sovereign Flail', cannon='Sovereign Cannon')
armour('livery', 'Livery of Office', [WINE, GILT, GREEN], heavy='State Plate', medium='Usher\'s Coat', light='Night Gown', effect='empty_throne:livery', text='Answering a call shields you for three seconds.')
accessory('number_212', 'Number 212', 'ticket', [PAPER, GREEN], effect='empty_throne:number_212', text='After you have stood still for three seconds, your first blow counts double. It is your turn.')
accessory('edmunds_plumb', 'Edmund\'s Plumb Line', 'charm', ['#8d9299', GILT], effect='empty_throne:edmunds_plumb', slot='belt', text='Nothing can push you while you stand still.')
accessory('noras_corner', 'Nora\'s Sheet Corner', 'cloth', ['#e8e4d8', '#54709a'], effect='empty_throne:noras_corner', text='When something heals you, a friend nearby gets half of it as well.')

recipe('gilt_lead', 1, 'gold_ingot*1', 'iron_ingot*2', 'candle_wax*1')
recipe('thank_you_note', 1, 'dock_leaf*2', 'minecraft:paper*1', 'livery_cloth*1')
recipe('dock_leaf', 2, 'patience_dock*1')
recipe('waiting_tea', 2, 'dock_leaf*1', 'glass_bottle*1', 'honeycomb*1', at='cook')
recipe('dock_soup', 1, 'dock_leaf*2', 'bowl*1', 'potato*1', at='cook')
recipe('gate_loaf', 2, 'wheat*4', 'dock_leaf*1', at='cook')
recipe('ledger_brick', 8, 'letter_peat*4', 'clay_ball*2')
recipe('green_baize', 8, 'green_wool*8')
recipe('wine_cloth', 8, 'livery_cloth*1', 'red_wool*7')
recipe('wine_carpet', 6, 'wine_cloth*2')
recipe('waxed_parquet', 8, 'oak_planks*7', 'candle_wax*1')
recipe('gilt_moulding', 4, 'gilt_lead*1', 'smooth_stone*3')
recipe('cold_hearthstone', 8, 'smooth_stone*7', 'gravel*1')
recipe('palace_roof', 8, 'letter_peat*1', 'deepslate_tiles*7')
recipe('ward_glass', 8, 'glass*7', 'candle_wax*1')
recipe('hall_light', 2, 'candle_wax*2', 'gilt_lead*1', 'glowstone*1')
recipe('rope_post', 3, 'gilt_lead*1', 'livery_cloth*1', 'stick*2')
recipe('bell_pull', 1, 'livery_cloth*2', 'gilt_lead*2')
recipe('visitor_chair', 2, 'oak_planks*5', 'stick*2')
recipe('cold_fire', 1, 'cold_hearthstone*5', 'oak_log*1')

loot('waiting_room', [('waiting_tea', 1, 2, .8), ('gate_loaf', 1, 2, .6), ('livery_cloth', 1, 3, .7), ('gilt_lead', 1, 2, .4), ('petitions', 1, 1, .5), ('thank_you_note', 1, 1, .25)])
loot('palace', [('gilt_lead', 2, 5, .9), ('livery_cloth', 2, 4, .8), ('candle_wax', 2, 5, .7), ('thank_you_note', 1, 1, .5), ('gate_loaf', 1, 3, .6), ('petitions', 1, 2, .7)])
loot('cloakroom', [('gilt_lead', 4, 8, 1), ('thank_you_note', 1, 1, .8), ('coronation_cake', 1, 1, .5), ('petitions', 1, 2, .8), ('puppet_glove', 1, 2, .6)])
loot('lost_property', [('puppet_glove', 1, 2, .8), ('silver_tray', 1, 2, .7), ('leather_boots', 1, 1, .4), ('clock', 1, 1, .3), ('petitions', 1, 1, .9), ('name_tag', 1, 1, .4)])
loot('coronation', [('coronation_cake', 1, 2, 1), ('gilt_lead', 3, 6, .9), ('candle_wax', 3, 6, .9), ('petitions', 1, 1, .4)])
loot('crown', [('gilt_lead', 8, 14, 1), ('coronation_cake', 1, 2, 1), ('thank_you_note', 1, 2, 1), ('minecraft:diamond', 2, 4, .8), ('minecraft:golden_apple', 1, 2, .7)])
loot('nest', [('paper_dart', 1, 1, 1), ('petitions', 2, 4, 1), ('thank_you_note', 1, 1, 1), ('minecraft:egg', 1, 3, 1), ('minecraft:name_tag', 1, 1, .6)])
loot('peat', [('petitions', 1, 2, 1), ('letter_peat', 4, 9, .8), ('gilt_lead', 1, 3, .5)])

PETITIONS = [
    'Could the winters be shorter, please. We have a baby.', 'Is it possible to have the stove back before the wedding.', 'My hands are fine. It is my brother\'s hands.',
    'Our river has gone up the hill. We do not mind, but the mill does.', 'Please could things fall down again on Thursdays. It is washing day.', 'The bell tower leans. The priest says it always did. It did not.',
    'I have been awake since the harvest. Which harvest, I could not say.', 'She only wants one more story. I have none left.', 'Can the night be a little longer for the bakers.',
    'I know I had a sister. Could somebody look.', 'We have forgotten the third verse. It was the good one.', 'What was he called? He had a green cart.',
    'It is eleven miles to school. It used to be two.', 'My letter has arrived everywhere except there.', 'If there is a road to my mother, I will sweep it myself.',
    'Nobody in our village has tried anything new since the bridge. Could you send somebody foolish.', 'He is a good boy, but he will not climb the tree.', 'I have built it four times now. I only want to ask if I am close.',
    'Nothing came up this year. Nothing came up last year. I still water it.', 'Could the old dog have one more spring.', 'We would like to be allowed to finish.',
    'I dreamed the ferry would not come. It did not come. Should I have said?', 'Tell me whether to sell the cow.', 'I would rather not know. Please pass that on to whoever does the knowing.',
    'I have nearly made a chair. It has three legs and I am tired.', 'Is somebody going to use this half of the bridge?', 'Is there something I can do?']
collect('petitions', 'Unread Petitions', PETITIONS, 'letter', [PAPER, WINE, INK], n=27, reward=['thank_you_note*3', 'gilt_lead*8', 'xp:400'], text='Three for every duty. None of them was ever opened. All of them are polite.')

# --- creatures ------------------------------------------------------------------------------------------------------
legs4 = lambda x, z, h, w, c, pat='wood': [P(f'leg{i}', (sx * x, h, sz * z), [B((-w / 2, -h, -w / 2), (w, h, w), c, pat)], role='leg') for i, (sx, sz) in enumerate(((1, 1), (-1, -1), (-1, 1), (1, -1)))]
two = lambda x, h, w, d, c, pat='cloth': [P(n, (s * x, h, 0), [B((-w / 2, -h, -d / 2), (w, h, d), c, pat), B((-w / 2, -h, -d / 2 - 1.5), (w, 2, d + 1.5), INK, 'plain')], role='leg') for n, s in (('leg_l', -1), ('leg_r', 1))]

mob('doorward', 'Doorward', hits=5, hurts='normal', speed=.85, traits=['front_armour', 'knock', 'guards'], voice='wood', gesture='shell', text='Nothing hurts it from the front. Knock, and it opens to see who it is.',
    body=[P('body', (0, 8, 0), [B((-10, 0, -2), (20, 34, 4), GREEN, 'wood'), B((-11, 34, -3), (22, 3, 6), GILT, 'metal'), B((-11, -1, -3), (1, 35, 6), GILT, 'metal'), B((10, -1, -3), (1, 35, 6), GILT, 'metal'),
          B((-7, 3, -2.6), (14, 11, 1), '#386a53', 'wood'), B((-7, 17, -2.6), (6, 13, 1), '#386a53', 'wood'), B((1, 17, -2.6), (6, 13, 1), '#386a53', 'wood'), B((-2, 24, -3), (4, 3, 1), '#fbfaf4', 'eyes')], role='body'),
          P('knocker', (0, 24, -3), [B((-2, -4, -1.5), (4, 4, 1.5), GILT, 'metal')], parent='body', role='jaw'),
          P('arm_l', (-11, 32, 0), [B((-4, -16, -2), (4, 16, 4), WINE, 'cloth'), B((-4, -19, -2), (4, 3, 4), '#fbfaf4', 'cloth')], role='arm'), P('arm_r', (11, 32, 0), [B((0, -16, -2), (4, 16, 4), WINE, 'cloth'), B((0, -19, -2), (4, 3, 4), '#fbfaf4', 'cloth')], role='arm')] + two(5, 8, 5, 6, INK),
    attacks=[atk('melee', windup=18, range=3, arc=80, tell='SLAM!', pose='swing'), atk('charge', windup=26, cooldown=130, range=12, length=10, tell='MIND THE DOOR!', power=1.3)], drops=[('livery_cloth', 0, 2, .7), ('gilt_lead', 0, 1, .4)])

mob('errand', 'Errand', hits=3, hurts='light', speed=1.55, traits=['flees_light'], voice='person', gesture='throw', text='It has a message for you. Stop it before it gets there, or take the tray.',
    body=[P('body', (0, 17, 1), [B((-4, 0, -2), (8, 15, 5), WINE, 'cloth'), B((-4, -6, 1), (3, 8, 2), WINE, 'cloth'), B((1, -6, 1), (3, 8, 2), WINE, 'cloth'), B((-1, 2, -2.4), (2, 11, 1), GILT, 'metal')], rot=(24, 0, 0), role='body'),
          P('head', (0, 31, -6), [B((-3.5, 0, -3.5), (7, 8, 7), '#c9b7a4', 'face:sleepy'), B((-4, 6, -4), (8, 3, 8), '#e2ddd0', 'cloth'), B((-1.5, 0, 3.5), (3, 9, 2), '#e2ddd0', 'cloth')], role='head'),
          P('arm_r', (5, 30, -4), [B((-1.5, -2, -13), (3, 3, 13), WINE, 'cloth')], role='sway'), P('tray', (5, 30, -17), [B((-7, 0, -6), (14, 1, 12), '#c9ced6', 'metal'), B((-3, 1, -3), (6, 1, 5), PAPER, 'letters')], role='sway'),
          P('arm_l', (-5, 30, -4), [B((-1.5, -12, -1.5), (3, 12, 3), WINE, 'cloth')], role='arm')] + two(2.5, 17, 3, 3, '#3a3a44'),
    attacks=[atk('custom', hook='empty_throne:deliver', windup=8, cooldown=80, range=2.4, tell='MESSAGE!', pose='point', color=GILT)], drops=[('silver_tray', 0, 1, .5), ('livery_cloth', 0, 1, .5)])

mob('kneeler', 'Kneeler', hits=7, hurts='brutal', speed=.95, size=1.35, traits=['only_moves_unseen'], voice='metal', gesture='charge', text='It gets up only when you turn your back. A friend can do the looking.',
    body=[P('body', (0, 14, 0), [B((-11, 0, -7), (22, 18, 14), GILT, 'metal'), B((-13, 13, -8), (8, 8, 16), '#d6bd7e', 'metal'), B((5, 13, -8), (8, 8, 16), '#d6bd7e', 'metal'), B((-6, 3, -7.6), (12, 11, 1), '#8a7140', 'metal'), B((-9, -3, -6), (18, 4, 12), WINE, 'cloth')], role='body'),
          P('head', (0, 32, -3), [B((-5, 0, -5), (10, 10, 10), GILT, 'metal'), B((-4, 4, -5.6), (8, 2, 1), '#ffd070', 'glow', glow=True), B((-1, 10, -4), (2, 5, 9), WINE, 'feathers')], rot=(18, 0, 0), role='head'),
          P('knee', (-6, 10, -7), [B((-4, -10, -4), (8, 12, 8), GILT, 'metal'), B((-4, -10, -8), (8, 3, 5), '#8a7140', 'metal')], role='leg'), P('shin', (6, 8, 4), [B((-4, -8, -4), (8, 9, 14), GILT, 'metal')], role='leg'),
          P('sword', (12, 26, -6), [B((-1.5, -26, -1.5), (3, 26, 3), '#c9ced6', 'metal'), B((-6, -2, -2), (12, 3, 4), GILT, 'metal'), B((-1.5, 1, -1.5), (3, 8, 3), WINE, 'cloth')], role='arm')],
    attacks=[atk('slam', windup=26, cooldown=70, range=4, radius=4, tell='CLANG!', power=1.0), atk('melee', windup=20, range=4, arc=120, tell='KNEEL!')], drops=[('gilt_lead', 1, 3, .9)])

mob('train', 'Train', hits=4, hurts='normal', speed=1.2, traits=['invisible_far'], voice='cloth', gesture='grab', text='A long red cloak with nobody in it. It wants to take you along.',
    body=[P('body', (0, 26, 0), [B((-6, -4, -3), (12, 9, 7), WINE, 'cloth'), B((-7, 3, -4), (14, 4, 9), '#fbfaf4', 'fur'), B((-2, 0, -4), (4, 3, 1), GILT, 'metal')], role='body'), P('hood', (0, 33, 0), [B((-5, 0, -4), (10, 10, 9), WINE, 'cloth'), B((-3.5, 1, -4.4), (7, 7, 1), '#1a0c10', 'plain')], role='head'),
          P('fold1', (0, 22, 1), [B((-8, -12, -2), (16, 13, 8), WINE, 'cloth')], role='sway'), P('fold2', (0, 11, 4), [B((-9, -11, -2), (18, 12, 10), '#7f3547', 'cloth')], role='sway'), P('hem1', (0, 3, 13), [B((-9, -3, 0), (18, 4, 14), WINE, 'cloth')], role='tail'), P('hem2', (0, 2, 26), [B((-10, -2, 0), (20, 3, 14), '#7f3547', 'cloth'), B((-10, -2, 14), (20, 3, 3), '#fbfaf4', 'fur')], parent='hem1', role='tail')],
    attacks=[atk('grab', windup=22, cooldown=110, range=5, ticks=34, tell='SWISH!', power=.6), atk('melee', windup=16, range=3, tell='WHIP!')], drops=[('livery_cloth', 1, 3, .9)])

mob('candlecrab', 'Candlecrab', hits=5, hurts='normal', speed=1.1, move='climb', traits=['ambush', 'climbs', 'pack'], voice='metal', gesture='grab', text='A chandelier on eight legs. Look up.',
    body=[P('body', (0, 12, 0), [B((-8, 0, -8), (16, 3, 16), BRASS, 'metal'), B((-3, -3, -3), (6, 10, 6), '#8a7140', 'metal'), B((-1, 7, -1), (2, 6, 2), INK, 'metal'), B((-3, -2, -3.6), (2, 2, 1), '#ffd070', 'glow', glow=True), B((1, -2, -3.6), (2, 2, 1), '#ffd070', 'glow', glow=True)], role='body')]
         + [P(f'candle{i}', (x, 15, z), [B((-1.5, 0, -1.5), (3, 6, 3), WAX, 'plain'), B((-1, 6, -1), (2, 3, 2), '#ffb040', 'glow', glow=True)], parent='body', role='bob') for i, (x, z) in enumerate(((-7, -7), (7, -7), (-7, 7), (7, 7), (0, 8)))]
         + [P(f'leg{s}{i}', (s * 8, 13, z), [B((0 if s > 0 else -9, 0, -1), (9, 2, 2), BRASS, 'metal'), B((8 if s > 0 else -10, -13, -1), (2, 15, 2), BRASS, 'metal')], role='leg') for s in (-1, 1) for i, z in enumerate((-7, -2, 3, 8))],
    attacks=[atk('leap', windup=20, cooldown=80, range=9, radius=3, tell='LOOK UP!', power=1.1), atk('zone', windup=18, cooldown=140, range=6, radius=3, ticks=90, tell='HOT WAX!', look='dripping_honey', color='#ffb040', power=.5)], drops=[('candle_wax', 1, 3, .9), ('gilt_lead', 0, 1, .2)])

PUPPET = lambda sash: [P('body', (0, 14, 0), [B((-6, 0, -3), (12, 14, 6), GREEN, 'cloth'), B((-6, 0, -3.4), (3, 14, 1), sash, 'cloth'), B((-8, 12, -4), (16, 4, 8), '#fbfaf4', 'fur'), B((-7, -13, -4), (14, 14, 8), GREEN, 'cloth')], role='body'),
                       P('head', (0, 30, 0), [B((-5, 0, -5), (10, 10, 10), '#e8cfa8', 'wood'), B((-3, 5, -5.5), (2, 2, 1), INK, 'plain'), B((1, 5, -5.5), (2, 2, 1), INK, 'plain'), B((-3, 2, -5.5), (6, 1, 1), WINE, 'plain'), B((-5.5, 9, -5.5), (11, 4, 11), GILT, 'metal')], role='head'),
                       P('arm_r', (7, 27, 0), [B((-1, 0, -2), (4, 14, 4), GREEN, 'cloth'), B((-1.5, 14, -1.5), (5, 5, 3), '#fbfaf4', 'cloth')], role='sway'), P('arm_l', (-7, 27, 0), [B((-3, -13, -2), (4, 13, 4), GREEN, 'cloth')], role='arm'), P('rod', (0, 40, 0), [B((-.5, 0, -.5), (1, 14, 1), INK, 'metal')], parent='head', role='bob')]
mob('stand_in', 'Stand-in', hits=4, hurts='light', speed=.8, traits=['pack'], voice='wood', gesture='throw', body=PUPPET(WINE), text='A puppet dressed as a ruler, waving. Watch which one waves at you.',
    attacks=[atk('push', windup=20, cooldown=60, range=8, radius=8, tell='WAVE!', pose='raise', color='#fbfaf4', power=.8), atk('melee', windup=16, range=2.5, tell='CLACK!')], drops=[('puppet_glove', 0, 1, .7), ('livery_cloth', 0, 1, .4)])

mob('backlog', 'Backlog', hits=6, hurts='normal', speed=.7, traits=['grows', 'shoves'], voice='paper', gesture='spit', text='A slug made of letters nobody opened. It grows with each call you ignore. Answer one near it.',
    body=[P('body', (0, 0, 0), [B((-10, 0, -10), (20, 10, 26), '#d8cdb4', 'letters'), B((-8, 10, -8), (16, 5, 20), PAPER, 'letters'), B((-5, 15, -3), (10, 4, 11), '#e2dac6', 'letters')], role='sway'), P('head', (0, 6, -10), [B((-7, -5, -8), (14, 11, 9), PAPER, 'letters'), B((-5, 1, -8.6), (3, 3, 1), WINE, 'plain'), B((2, 1, -8.6), (3, 3, 1), WINE, 'plain')], role='head'),
          P('stalk_l', (-4, 12, -14), [B((-1, 0, -1), (2, 6, 2), PAPER, 'paper')], parent='head', role='ear'), P('stalk_r', (4, 12, -14), [B((-1, 0, -1), (2, 6, 2), PAPER, 'paper')], parent='head', role='ear'), P('tail', (0, 3, 16), [B((-7, -3, 0), (14, 7, 10), '#d8cdb4', 'letters')], role='tail')],
    attacks=[atk('shoot', windup=18, cooldown=70, range=14, look='paper', count=3, spread=16, tell='RE: RE: RE:', color=PAPER, power=.6), atk('melee', windup=20, range=3, tell='PAPER CUT!')], drops=[('letter_peat', 1, 3, .9), ('petitions', 0, 1, .15)])

mob('placeholder', 'Placeholder', hits=4, hurts='light', speed=1.05, traits=['blanks'], voice='paper', gesture='grab', text='It stands where somebody ought to be. Touch it and you change places.',
    body=[P('body', (0, 13, 0), [B((-4, 0, -2), (8, 12, 4), CHALK, 'chalk')], role='body'), P('head', (0, 26, 0), [B((-5, 0, -1), (10, 1, 2), BLUE, 'plain'), B((-5, 9, -1), (10, 1, 2), BLUE, 'plain'), B((-5, 1, -1), (1, 8, 2), BLUE, 'plain'), B((4, 1, -1), (1, 8, 2), BLUE, 'plain')], role='head'),
          P('arm_l', (-5, 24, 0), [B((-3, -12, -1.5), (3, 12, 3), CHALK, 'chalk')], role='arm'), P('arm_r', (5, 24, 0), [B((0, -12, -1.5), (3, 12, 3), CHALK, 'chalk')], role='arm'), P('leg_l', (-2, 13, 0), [B((-1.5, -13, -1.5), (3, 13, 3), CHALK, 'chalk')], role='leg'), P('leg_r', (2, 13, 0), [B((-1.5, -13, -1.5), (3, 13, 3), CHALK, 'chalk')], role='leg')],
    attacks=[atk('custom', hook='empty_throne:swap', windup=16, cooldown=90, range=7, tell='YOU HERE!', pose='point', color=BLUE), atk('melee', windup=14, range=2.4, tell='SCRTCH!')], drops=[('worldkeepers:chalk', 0, 2, .6)])

mob('footstool', 'Footstool', mood='calm', hits=2, hurts='light', speed=1.1, traits=['follows_player'], voice='small', text='Four short legs and a cushion. You may stand on it.', box=(.9, .6),
    body=[P('body', (0, 6, 0), [B((-7, 0, -6), (14, 3, 12), '#7a5233', 'wood'), B((-6.5, 3, -5.5), (13, 3, 11), WINE, 'cloth'), B((-1, 6, -1), (2, 1, 2), GILT, 'metal')], role='body'), P('tassel', (0, 9, 6), [B((-1, -4, 0), (2, 5, 1), GILT, 'cloth')], parent='body', role='tail')] + legs4(5, 4, 6, 3, '#5d3d25'))
mob('queue_goose', 'Queue Goose', mood='neutral', hits=3, hurts='light', speed=1.0, traits=['follows_player', 'pack'], voice='bird', text='It lines up behind you. There will be more of them.',
    body=bird('#f2ecd8', '#c9c4b0', beak='#d98a3a'), attacks=[atk('melee', windup=16, range=2, tell='HONK!', power=.6)], drops=[('feather', 1, 2, .8)])
mob('post_dove', 'Post Dove', mood='shy', move='fly', hits=1, hurts='light', speed=1.0, size=.7, traits=['flees'], voice='bird', text='It brings the letter you need. Later.', drops=[('feather', 0, 1, .5), ('petitions', 0, 1, .08)],
    body=bird('#e8e4f0', '#b9b4c9', beak='#8d9299') + [P('letter', (0, 5, -7), [B((-4, -3, -1), (8, 5, 1), PAPER, 'letters')], role='sway')])
mob('lamp_moth', 'Lamp Moth', mood='shy', move='fly', hits=1, hurts='light', speed=.9, voice='small', text='It sits on the glass of the world that needs you most.', box=(.7, .5),
    body=[P('body', (0, 6, 0), [B((-1.5, -1.5, -5), (3, 3, 10), '#c9b48a', 'fur'), B((-1, 0, -6), (2, 2, 2), '#ffd070', 'glow', glow=True)], role='bob')] + [P(f'wing{s}', (s * 1.5, 7, 0), [B((0 if s > 0 else -11, 0, -6), (11, .5, 9), '#efe0c2', 'spots'), B((0 if s > 0 else -8, 0, 3), (8, .5, 6), '#d9bd77', 'spots')], parent='body', role='wing') for s in (-1, 1)], drops=[('glowstone_dust', 0, 1, .4)])

# --- minibosses -----------------------------------------------------------------------------------------------------
miniboss('lisle', 'Gilbert Lisle', 'Lord Steward', hits=45, hurts='normal', speed=1.05, arena=14, voice='person', music='miniboss', mercy=True,
    body=person('#e2c0a4', '#c9c9c9', GREEN, '#2b2a28', style='uniform', hair_style='short', age='old', extra=[P('calendar', (0, 18, -4), [B((-6, -6, -1.5), (12, 13, 1.5), PAPER, 'letters'), B((-6, 7, -2), (12, 2, 2), WINE, 'cloth')], parent='body', role='sway')]),
    start='There are appointments. There have always been appointments.', end='Tomorrow is empty. I had not looked. ... You had better go in.', drops=[('gilt_lead', 3, 6, 1), ('livery_cloth', 2, 4, 1), ('thank_you_note', 1, 1, .5)], first=[('best_umbrella', 1), ('thank_you_note', 1)],
    encore=[atk('safe', windup=70, cooldown=320, range=30, gaps=2, radius=14, tell='FORM A QUEUE!', color=GREEN), atk('lines', windup=22, cooldown=110, range=16, count=7, length=18, width=1, tell='BY THE BOOK!', color=GILT)],
    tip='Leave the circles on the floor before the chandeliers fall. The Kneeler only moves while you look away, so keep your eyes on it.',
    phases=[phase(1, [atk('rain', windup=30, cooldown=110, range=20, count=5, radius=9, look='gilt_moulding', tell='NINE O\'CLOCK: CHANDELIERS', color=GILT), atk('shoot', windup=18, cooldown=60, range=16, look='paper', count=5, spread=40, tell='RIP!', power=.6), atk('melee', windup=16, range=3, tell='AHEM!')]),
            phase(.66, [atk('summon', windup=26, cooldown=360, range=20, mob='kneeler', count=1, tell='TEN O\'CLOCK: KNEELERS', color=GILT), atk('rain', windup=26, cooldown=100, range=20, count=7, radius=9, look='gilt_moulding', tell='CHANDELIERS, AGAIN', color=GILT), atk('charge', windup=22, cooldown=90, range=12, tell='THIS WAY, PLEASE!'), atk('melee', windup=16, range=3, tell='AHEM!')], say='You are not in the diary.'),
            phase(.33, [atk('summon', windup=24, cooldown=320, range=20, mob='errand', count=1, tell='ELEVEN: ERRANDS', color=GILT), atk('slam', windup=26, cooldown=80, range=8, radius=6, rings=2, tell='LUNCH!'), atk('shoot', windup=14, cooldown=45, range=16, look='paper', count=7, spread=60, tell='RIP! RIP!', power=.6)], say='We can move you to next spring. Please.')])

miniboss('understudy', 'The Understudy', 'It knows everybody\'s part', hits=45, size=1.8, hurts='normal', arena=16, voice='wood', music='miniboss', body=PUPPET(GILT), start='(It bows. It practises a small, tired sigh.)', end='(It bows again. Nobody claps, so you do.)', first=[('thank_you_note', 1)],
    encore=[atk('blink', windup=14, cooldown=90, range=20, tell='EXIT, LEFT!'), atk('rain', windup=26, cooldown=130, range=18, count=14, radius=12, look='green_baize', tell='CURTAIN!', color=GILT)],
    tip='It copies all six rulers. BRRR is a fan in front of it: step to the side. PLUMB drops stones: leave the circles. Hit it right after an attack.',
    phases=[phase(1, [atk('cone', windup=26, cooldown=70, range=9, angle=70, tell='BRRR?', color='#bfe6f2', effect='slowness:3:1'), atk('rain', windup=32, cooldown=90, range=18, count=4, radius=8, look='cold_hearthstone', tell='PLUMB?'), atk('push', windup=20, cooldown=80, range=8, tell='WAVE!')]),
            phase(.6, [atk('dark', windup=26, cooldown=200, range=20, ticks=60, tell='LIGHTS OUT?'), atk('blink', windup=20, cooldown=80, range=20, tell='ONE STEP?'), atk('charge', windup=24, cooldown=90, range=14, tell='BOTH FEET?'), atk('melee', windup=16, range=4, arc=140, tell='CLACK!')], say='(It has got the lines in the wrong order.)'),
            phase(.25, [atk('slam', windup=24, cooldown=60, range=8, radius=6, rings=2, tell='ALL SIX!'), atk('cone', windup=20, cooldown=60, range=9, angle=80, tell='BRRR!', color='#bfe6f2'), atk('blink', windup=16, cooldown=70, range=20, tell='STEP!')])],
    drops=[('puppet_glove', 2, 4, 1), ('gilt_lead', 2, 5, 1)])

miniboss('arrears', 'The Arrears', 'Sixty years of post', hits=55, size=2.6, hurts='normal', speed=.6, arena=18, voice='paper', music='miniboss', start='(Several thousand envelopes breathe in.)', end='(It comes apart into post. Some of it is addressed to you.)', first=[('thank_you_note', 2)], drops=[('letter_peat', 6, 12, 1), ('petitions', 1, 3, 1), ('gilt_lead', 2, 4, .8)],
    body=[P('body', (0, 0, 0), [B((-14, 0, -12), (28, 14, 34), '#d8cdb4', 'letters'), B((-11, 14, -9), (22, 8, 26), PAPER, 'letters'), B((-7, 22, -4), (14, 6, 15), '#e2dac6', 'letters'), B((-3, 28, 2), (6, 2, 6), WINE, 'plain')], role='sway'), P('head', (0, 8, -12), [B((-9, -7, -9), (18, 15, 10), PAPER, 'letters'), B((-6, 2, -9.6), (4, 4, 1), WINE, 'plain'), B((2, 2, -9.6), (4, 4, 1), WINE, 'plain'), B((-6, -4, -9.6), (12, 3, 1), INK, 'plain')], role='head'), P('tail', (0, 4, 22), [B((-10, -4, 0), (20, 9, 14), '#d8cdb4', 'letters')], role='tail')],
    encore=[atk('beam', windup=30, cooldown=170, range=18, length=18, sweep=150, ticks=50, tell='ALL OF IT!', color=PAPER), atk('slam', windup=28, cooldown=130, range=12, radius=11, rings=3, tell='RETURN TO SENDER!', color=WINE)],
    tip='When READ ME! shows, stand beside it and crouch (hold Shift). You read a letter aloud, and it loses a big piece.',
    phases=[phase(1, [atk('shoot', windup=20, cooldown=50, range=20, look='paper', count=6, spread=50, tell='FWD: FWD:', power=.6), atk('slam', windup=30, cooldown=100, range=9, radius=7, tell='THUD!'), atk('summon', windup=24, cooldown=240, range=20, mob='backlog', count=1, tell='SECOND POST!')]),
            phase(.5, [atk('custom', hook='empty_throne:read_out', windup=20, cooldown=160, range=20, tell='READ ME!', pose='roar', color=PAPER), atk('charge', windup=30, cooldown=110, range=16, length=14, tell='URGENT!'), atk('rain', windup=26, cooldown=90, range=20, count=9, radius=10, look='letter_peat', tell='OVERDUE!'), atk('shoot', windup=18, cooldown=45, range=20, look='paper', count=8, spread=70, tell='FWD: FWD: FWD:', power=.6)], say='(One letter sticks out. It wants reading aloud.)')])

miniboss('eleventh', 'The Eleventh Challenger', 'Still not strong enough', hits=45, size=1.25, hurts='heavy', speed=1.15, arena=14, voice='person', music='miniboss', mercy=True, start='I can do it. I nearly had it. Watch.', end='No. ... No, you are right. Thank you. Nobody would say.', first=[('gilt_lead', 6)], drops=[('gilt_lead', 3, 6, 1), ('gate_loaf', 1, 1, 1)],
    body=person('#c99a78', '#5a3a28', GILT, '#8a7140', style='armour', hair_style='short', extra=[P('blade', (7, 14, -2), [B((-1, -3, -22), (2, 3, 24), '#c9ced6', 'metal'), B((-3, -4, -1), (6, 5, 2), GILT, 'metal')], role='arm')]),
    encore=[atk('leap', windup=20, cooldown=90, range=16, radius=5, tell='I PRACTISED!'), atk('lines', windup=20, cooldown=100, range=16, count=8, length=16, width=1, tell='AND THIS!')],
    tip='STEADY means that he blocks: wait. Step aside when he charges or jumps, and hit him right after.',
    phases=[phase(1, [atk('melee', windup=16, range=4, arc=120, tell='HA!'), atk('charge', windup=20, cooldown=70, range=14, tell='AGAIN!'), atk('guard', windup=10, cooldown=140, range=10, ticks=40, tell='STEADY...')]),
            phase(.5, [atk('leap', windup=20, cooldown=70, range=12, radius=4, tell='ONCE MORE!'), atk('lines', windup=22, cooldown=80, range=16, count=3, length=14, tell='WATCH!'), atk('melee', windup=14, range=4, arc=140, tell='HA! HA!')], say='I have been practising for 30 years.')])

miniboss('sedan', 'The Empty Sedan', 'Do get in', hits=45, size=1.3, hurts='normal', speed=1.2, arena=16, voice='wood', music='miniboss', start='(A small door opens. There is a cushion.)', end='(The four coats bow, and lie down.)', first=[('livery_cloth', 6)], drops=[('livery_cloth', 3, 6, 1), ('gilt_lead', 2, 4, 1)],
    body=[P('body', (0, 12, 0), [B((-10, 0, -9), (20, 26, 18), INK, 'wood'), B((-11, 26, -10), (22, 3, 20), GILT, 'metal'), B((-7, 29, -6), (14, 3, 12), INK, 'wood'), B((-6, 12, -9.6), (12, 11, 1), '#b9cfe0', 'glass'), B((-10.6, 12, -6), (1, 11, 12), WINE, 'cloth'), B((9.6, 12, -6), (1, 11, 12), WINE, 'cloth'), B((-13, 6, -24), (2, 2, 48), '#7a5233', 'wood'), B((11, 6, -24), (2, 2, 48), '#7a5233', 'wood')], role='bob')]
         + [P(f'coat{i}', (x, 22, z), [B((-5, -13, -3), (10, 14, 6), WINE, 'cloth'), B((-5, 1, -3), (10, 3, 6), GILT, 'metal'), B((-5, -20, -3), (4, 8, 6), WINE, 'cloth'), B((1, -20, -3), (4, 8, 6), WINE, 'cloth')], role='sway') for i, (x, z) in enumerate(((-12, -19), (12, -19), (-12, 19), (12, 19)))],
    encore=[atk('charge', windup=16, cooldown=60, range=24, length=24, speed=2, tell='EXPRESS!'), atk('safe', windup=70, cooldown=320, range=30, gaps=2, radius=16, tell='ALL ABOARD!', color=WINE)],
    tip='It charges in a straight line: step to the side. When DO GET IN pulls you, run away from it.',
    phases=[phase(1, [atk('charge', windup=24, cooldown=70, range=18, length=16, speed=1.4, tell='COMING THROUGH!'), atk('pull', windup=22, cooldown=110, range=12, radius=10, tell='DO GET IN', color=WINE), atk('melee', windup=16, range=4, arc=150, tell='POLES!')]),
            phase(.5, [atk('grab', windup=24, cooldown=120, range=5, ticks=40, tell='SIT DOWN!', power=.7), atk('charge', windup=18, cooldown=55, range=18, length=18, speed=1.6, tell='COMING THROUGH!'), atk('slam', windup=26, cooldown=90, range=8, radius=6, rings=2, tell='SET DOWN!')], say='(It would like you to be comfortable for ever.)')])

# --- the six rulers -------------------------------------------------------------------------------------------------
FIRST = [('seal_of_office', 1), ('gilt_lead', 6)]
RULER = dict(hits=70, music='court', arena=34, first=FIRST, mercy=True, drops=[('seal_of_office', 1, 1, .5), ('gilt_lead', 3, 6, 1), ('thank_you_note', 1, 1, .4)], voice='person')

from empty_throne_builds import HANNE, EDMUND, RUTH, WALTER, ABEL, DINAH  # noqa: E402

FROST, ROCK, SLEEP, NAMES, KEYS, BRUISE = '#bfe6f2', '#c98a4a', '#6f7fc8', PAPER, '#c9ced6', '#e0a030'
boss('ruler_hanne', 'Hanne Brenn', 'the Hearth', HANNE, hurts='heavy', speed=.85, pair='ruler_edmund', start='Him first.', end='Is it always this light?', text='Warmth, 220 years.', size=1.12, **RULER,
    encore=[atk('safe', windup=70, cooldown=300, range=30, gaps=3, radius=18, tell='STAY BY THE FIRE!', color='#9fd0f0'), atk('rain', windup=26, cooldown=120, range=22, count=18, radius=14, look='minecraft:packed_ice', tell='SLEET!', color='#9fd0f0')],
    tip='Her frost comes out in a fan: step to the side. Right click a cold fireplace to light it: she walks off to put it out. When RING! shows over a ruler, that one stops for a moment: hit then.',
    phases=[phase(1, [atk('cone', windup=30, cooldown=90, range=13, angle=62, tell='DRAUGHT!', color=FROST, effect='slowness:3:1', say='Breathe in.'), atk('zone', windup=26, cooldown=130, range=14, radius=4, ticks=100, look='snowflake', tell='FROST!', color=FROST, power=.5), atk('melee', windup=20, range=3.4, arc=110, tell='COLD HANDS!', effect='slowness:2:0')]),
            phase(.6, [atk('custom', hook='empty_throne:put_out', windup=16, cooldown=120, range=40, tell='WHO LIT THAT?', pose='point', color=FROST), atk('rain', windup=32, cooldown=110, range=22, count=6, radius=10, look='packed_ice', tell='HAIL!', color=FROST), atk('cone', windup=26, cooldown=80, range=14, angle=74, tell='DRAUGHT!', color=FROST, effect='slowness:3:1'), atk('melee', windup=18, range=3.4, arc=110, tell='COLD HANDS!')], say='I am sorry. I cannot put it down gently.'),
            phase(.3, [atk('custom', hook='empty_throne:frost_skirt', windup=24, cooldown=100, range=30, tell='IT DRAGS!', pose='slam', color=FROST), atk('slam', windup=28, cooldown=90, range=9, radius=7, rings=2, tell='HEAVY!', color=ROCK), atk('lines', windup=24, cooldown=80, range=18, count=5, length=18, tell='DRAUGHT!', color=FROST), atk('rain', windup=28, cooldown=100, range=22, count=8, radius=11, look='packed_ice', tell='HAIL!', color=FROST)], say='Oh. The fires. ... I had forgotten that they crackle.')])
boss('ruler_edmund', 'Edmund Pask', 'the Plumb', EDMUND, hurts='heavy', speed=.75, pair='ruler_hanne', start='No. Her.', end='It weighs nothing at all.', text='Weight, 130 years.', **{**RULER, 'first': [('plumb_hammer', 1)] + FIRST},
    encore=[atk('lines', windup=26, cooldown=110, range=22, count=9, length=24, width=1, tell='TRUE NORTH!', color=HEARTH), atk('slam', windup=30, cooldown=140, range=14, radius=14, rings=4, tell='SUBSIDENCE!', color=HEARTH)],
    tip='A line from the sky shows where a stone will fall: leave that spot. After STEP... he is stuck in his own crack: hit him then.',
    phases=[phase(1, [atk('custom', hook='empty_throne:plumb', windup=40, cooldown=80, range=26, tell='PLUMB!', pose='point', color=ROCK), atk('slam', windup=28, cooldown=100, range=6, radius=5, tell='MIND THE STEP!', color=ROCK), atk('melee', windup=20, range=3.2, tell='LEVEL!')]),
            phase(.6, [atk('custom', hook='empty_throne:crack', windup=26, cooldown=110, range=20, tell='STEP...', pose='slam', color=ROCK), atk('custom', hook='empty_throne:plumb', windup=36, cooldown=80, range=26, tell='PLUMB!', pose='point', color=ROCK), atk('pull', windup=24, cooldown=120, range=12, radius=10, tell='DOWN!', color=ROCK, power=.6)], say='I drew the lines. Somebody had to hold them.'),
            phase(.3, [atk('rain', windup=30, cooldown=80, range=24, count=9, radius=12, look='cold_hearthstone', tell='CHIMNEYS!', color=ROCK), atk('zone', windup=24, cooldown=90, range=14, radius=3, ticks=120, look='flame', tell='HOT STONES!', color='#ff7a2c', power=.7), atk('slam', windup=26, cooldown=80, range=8, radius=7, rings=2, tell='MIND THE STEP!', color=ROCK), atk('custom', hook='empty_throne:plumb', windup=34, cooldown=70, range=26, tell='PLUMB!', pose='point', color=ROCK)], say='She has always carried this? Every night?')])
boss('ruler_ruth', 'Ruth Hallam', 'the Evening', RUTH, hurts='normal', speed=.7, pair='ruler_walter', start='Quietly, please.', end='Wake me if they need ... no. Do not wake me.', text='Rest, 199 years.', size=.95, **{**RULER, 'first': [('long_snuffer', 1)] + FIRST},
    encore=[atk('beam', windup=30, cooldown=170, range=20, length=20, sweep=180, ticks=60, tell='LAMPS OUT!', color='#6f86c8'), atk('zone', windup=26, cooldown=130, range=18, radius=6, ticks=110, look='smoke', tell='LIE DOWN!', color='#6f86c8')],
    tip='When the lamps go out, run to one that still burns, or you fall asleep. Right click a sleeper to wake them: Ruth must stop and go to them. When RING! shows over a ruler, that one stops for a moment: hit then.',
    phases=[phase(1, [atk('custom', hook='empty_throne:rounds', windup=34, cooldown=200, range=60, tell='CLICK.', pose='raise', color=SLEEP), atk('cone', windup=26, cooldown=80, range=11, angle=60, tell='SHHH!', color=SLEEP, effect='slowness:3:1'), atk('melee', windup=20, range=3, tell='BEDTIME!')]),
            phase(.6, [atk('custom', hook='empty_throne:tuck', windup=30, cooldown=110, range=40, tell='TUCKED IN!', pose='raise', color='#e8e4d8'), atk('custom', hook='empty_throne:rounds', windup=30, cooldown=220, range=60, tell='CLICK.', pose='raise', color=SLEEP), atk('cone', windup=24, cooldown=70, range=11, angle=70, tell='SHHH!', color=SLEEP, effect='slowness:3:1')], say='You will wake them.'),
            phase(.3, [atk('slam', windup=32, cooldown=70, range=30, radius=12, rings=3, tell='(a whisper)', color=SLEEP, effect='slowness:3:2', power=.8), atk('custom', hook='empty_throne:tuck', windup=28, cooldown=100, range=40, tell='TUCKED IN!', pose='raise', color='#e8e4d8'), atk('cone', windup=22, cooldown=80, range=12, angle=70, tell='SHHH!', color=SLEEP)], say='It is so quiet. ... Listen to it.')])
boss('ruler_walter', 'Walter Boyce', 'the Witness', WALTER, hurts='normal', speed=.95, pair='ruler_ruth', start='... Hob, Annie. Hob, Thomas. Excuse me. Hob, William ...', end='Boyce, Clara. ... There. That was the one I was looking for.', text='Memory, 40 years.', size=1.08, **RULER,
    encore=[atk('shoot', windup=22, cooldown=100, range=26, count=11, spread=110, look='petition_heap', tell='AND ALL THE OTHERS!', color=PAPER), atk('rain', windup=26, cooldown=130, range=22, count=16, radius=12, look='petition_heap', tell='CHAPTER TWO!', color=PAPER)],
    tip='Hit him when he breathes in. When he reads out your own name, crouch (hold Shift): that is your answer, and he stops for a long moment.',
    phases=[phase(1, [atk('custom', hook='empty_throne:called', windup=28, cooldown=150, range=30, tell='CALLED!', pose='raise', color=NAMES), atk('shoot', windup=18, cooldown=60, range=18, look='paper', count=5, spread=36, tell='NAMES!', power=.7, color=NAMES), atk('custom', hook='empty_throne:ninth', windup=10, cooldown=180, range=40, tell='(breathes in)', pose='raise', color='#7fa86f')]),
            phase(.6, [atk('custom', hook='empty_throne:skipped', windup=28, cooldown=120, range=30, tell='SKIPPED A LINE!', pose='point', color=BLUE), atk('custom', hook='empty_throne:called', windup=26, cooldown=150, range=30, tell='CALLED!', pose='raise', color=NAMES), atk('beam', windup=26, cooldown=110, range=18, length=18, sweep=70, ticks=40, tell='READING!', color=NAMES, power=.6), atk('custom', hook='empty_throne:ninth', windup=10, cooldown=170, range=40, tell='(breathes in)', pose='raise', color='#7fa86f')], say='I am behind. I am four lines behind.'),
            phase(.3, [atk('custom', hook='empty_throne:your_name', windup=36, cooldown=160, range=60, tell='YOU!', pose='point', color='#b5402f'), atk('dark', windup=24, cooldown=200, range=40, ticks=80, tell='NO LAMPS!', color=SLEEP), atk('shoot', windup=14, cooldown=45, range=20, look='paper', count=8, spread=60, tell='NAMES! NAMES!', power=.7, color=NAMES), atk('custom', hook='empty_throne:called', windup=24, cooldown=150, range=30, tell='CALLED!', pose='raise', color=NAMES)], say='Who has the lamps? Who is doing the lamps?')])
boss('ruler_abel', 'Abel Latch', 'the Porter', ABEL, hurts='normal', speed=1.15, pair='ruler_dinah', start='Has anybody offered you a seat?', end='I have arrived. Good evening.', text='Passage, 300 years.', size=1.05, **RULER,
    encore=[atk('blink', windup=12, cooldown=50, range=34, tell='ONE STEP!', color=KEYS), atk('lines', windup=20, cooldown=90, range=24, count=10, length=24, width=1, tell='ALL ROADS!', color=KEYS)],
    tip='When A CHAIR! shows, run to that chair and stay beside it until he comes. He sits down, and nobody fights for a moment: hit then. When RING! shows over a ruler, that one stops for a moment: hit then.',
    phases=[phase(1, [atk('blink', windup=20, cooldown=90, range=30, tell='ONE STEP!', color=KEYS), atk('melee', windup=16, range=3, arc=100, tell='KEYS!'), atk('pull', windup=26, cooldown=130, range=16, radius=14, tell='TEN STEPS!', color=KEYS, power=.4)]),
            phase(.6, [atk('custom', hook='empty_throne:chair', windup=16, cooldown=240, range=60, tell='A CHAIR!', pose='point', color='#c79a4a'), atk('blink', windup=18, cooldown=80, range=30, tell='ONE STEP!', color=KEYS), atk('lines', windup=22, cooldown=90, range=20, count=3, length=20, tell='THIS WAY!', color=KEYS), atk('melee', windup=16, range=3, arc=110, tell='KEYS!')], say='I have been nearly there since Tuesday. I do not know which one.'),
            phase(.3, [atk('custom', hook='empty_throne:chair', windup=16, cooldown=200, range=60, tell='THE LAST CHAIR!', pose='point', color='#c79a4a'), atk('slam', windup=26, cooldown=80, range=8, radius=6, rings=2, tell='IT BREAKS!', color=ROCK), atk('blink', windup=14, cooldown=60, range=30, tell='ONE STEP!', color=KEYS), atk('melee', windup=14, range=3, arc=120, tell='KEYS!')], say='Now everything goes wrong as well? Is this what it is like, Dinah?')])
boss('ruler_dinah', 'Dinah Cope', 'the Foremost', DINAH, hurts='heavy', speed=1.2, pair='ruler_abel', start='Ooh. Someone new. Sorry in advance!', end='Ha! Again? No. No, that was it. That was the one.', text='Daring, 300 years.', size=1.1, **{**RULER, 'first': [('which_door', 1)] + FIRST},
    encore=[atk('leap', windup=18, cooldown=70, range=22, radius=6, tell='OFF THE ROOF!', color=BRUISE), atk('charge', windup=16, cooldown=80, range=24, length=26, speed=2, tell='WATCH THIS!', color=BRUISE)],
    tip='She shouts what she will do next. Near the end, look for the door that says KNOCK: she comes out of it, so step to the side.',
    phases=[phase(1, [atk('grab', windup=24, cooldown=170, range=6, ticks=24, tell='ROPE!', color=BRUISE, power=.6), atk('shoot', windup=26, cooldown=150, range=18, look='visitor_chair', count=1, arc=True, tell='BENCH!', color=BRUISE, power=1.2), atk('leap', windup=26, cooldown=160, range=14, radius=4, tell='BOTH FEET!', color=BRUISE), atk('push', windup=22, cooldown=170, range=7, tell='BELLY!', color=BRUISE), atk('melee', windup=20, range=3.4, arc=150, tell='ELBOW!', color=BRUISE)]),
            phase(.6, [atk('rain', windup=30, cooldown=160, range=20, count=6, radius=10, look='waxed_parquet', tell='SHELVES!', color=BRUISE), atk('charge', windup=24, cooldown=150, range=16, tell='HEAD!', color=BRUISE), atk('lines', windup=24, cooldown=160, range=18, count=4, length=16, tell='MARBLES!', color=BRUISE), atk('slam', windup=28, cooldown=150, range=7, radius=6, tell='PIANO!', color=BRUISE), atk('shoot', windup=22, cooldown=150, range=18, look='gate_loaf', count=5, spread=40, tell='BREAD!', color=BRUISE, power=.6), atk('leap', windup=24, cooldown=170, range=14, radius=4, tell='OTHER FEET!', color=BRUISE)], say='Never the same twice. I would love to do something twice.'),
            phase(.3, [atk('custom', hook='empty_throne:door_punch', windup=24, cooldown=50, range=60, tell='WHICH DOOR?', pose='swing', color=BRUISE), atk('charge', windup=16, cooldown=60, range=18, speed=1.7, length=18, tell='AGAIN!', color=BRUISE)], say='Twice! I did it twice! Did you see?')])

# --- two more for the stairs ------------------------------------------------------------------------------------------
mob('stair_sweep', 'Stair Sweep', hits=5, hurts='normal', speed=1.05, traits=['pack'], voice='wood', gesture='charge', text='A broom in a Household coat. The staff went on holiday, their brooms did not. It sweeps from the top down, and you are on the stairs.',
    body=[P('body', (0, 14, 0), [B((-3, 0, -2), (6, 12, 4), GREEN, 'cloth'), B((-3.5, 9, -2.5), (7, 3, 5), GILT, 'metal'), B((-1, 12, -1), (2, 9, 2), '#7a5233', 'wood')], role='body'), P('head', (0, 35, 0), [B((-3, 0, -3), (6, 5, 6), '#c9b48a', 'wood'), B((-4, 5, -4), (8, 2, 8), GREEN, 'cloth'), B((-2, 2, -3.5), (1, 1, 1), INK, 'plain'), B((1, 2, -3.5), (1, 1, 1), INK, 'plain')], role='head'),
          P('broom', (0, 14, 0), [B((-1, -8, -1), (2, 8, 2), '#7a5233', 'wood'), B((-6, -14, -2), (12, 6, 4), '#d8b868', 'stripes')], role='sway'), P('arm_l', (-4, 24, 0), [B((-2, -9, -1), (2, 9, 2), GREEN, 'cloth')], role='arm'), P('arm_r', (4, 24, 0), [B((0, -9, -1), (2, 9, 2), GREEN, 'cloth')], role='arm')],
    attacks=[atk('push', windup=22, cooldown=80, range=6, radius=5, tell='SWOOSH!', color='#d8b868', power=.7), atk('melee', windup=18, range=3, arc=140, tell='SWEEP!')], drops=[('livery_cloth', 0, 2, .6), ('gilt_lead', 0, 1, .3)])
FINGER = lambda n, x, z, l: P(n, (x, 9, z), [B((-1.5, -9, -1.5), (3, 9, 3), CHALK, 'chalk'), B((-1.5, -1, -l), (3, 3, l), '#dfe6ea', 'chalk')], role='leg')
mob('drawing_hand', 'Drawing Hand', hits=7, hurts='heavy', speed=.95, size=1.5, move='climb', traits=['climbs', 'blanks'], voice='paper', gesture='grab', text='It was drawn first, so that it could draw the rest. Then somebody rubbed out the arm.',
    body=[P('palm', (0, 9, 0), [B((-7, 0, -5), (14, 5, 13), CHALK, 'chalk'), B((-5, 1, 8), (10, 4, 4), '#c6d5e2', 'chalk'), B((-4, 2, 12), (8, 2, 3), BLUE, 'plain')], role='body'), FINGER('leg_a', -6, -5, 6), FINGER('leg_b', -2, -6, 8), FINGER('leg_c', 2, -6, 8), FINGER('leg_d', 6, -5, 6), FINGER('leg_e', 8, 3, 3), P('pencil', (0, 14, -4), [B((-1, 0, -12), (2, 2, 18), '#d9a23c', 'stripes'), B((-.5, .5, -15), (1, 1, 3), INK, 'plain')], parent='palm', role='bob')],
    attacks=[atk('slam', windup=26, cooldown=90, range=6, radius=4, tell='FLAT HAND!', color=CHALK), atk('lines', windup=22, cooldown=110, range=14, count=3, length=12, width=1, tell='SCRIBBLE!', color=BLUE), atk('grab', windup=22, cooldown=130, range=4, ticks=24, tell='SNATCH!', power=.6)], drops=[('chalk_cord', 0, 1, .05), ('petitions', 0, 1, .4)])

# --- relics -----------------------------------------------------------------------------------------------------------
relic('plumb_hammer', 'Dead Level', 'hammer', ['#8d9299', '#5d3d25', GILT], skill='Everybody Down', cooldown=260, lore='Edmund made it himself, the week he sat down. He has checked the floor with it every night for 130 years. It was fine.',
    text='Stand still for a moment and the next blow lands twice as wide. Its skill pulls everything near you flat to the ground, whatever flies, and holds it there.',
    model=[B((-1, -8, -1), (2, 30, 2), '#5d3d25', 'wood'), B((-9, 20, -4), (18, 8, 8), '#8d9299', 'stone'), B((-10, 19, -4.5), (2, 10, 9), GILT, 'metal'), B((8, 19, -4.5), (2, 10, 9), GILT, 'metal'), B((-4, 22.5, -4.6), (8, 3, 1), '#bfe08a', 'glass', glow=True), B((-.7, 22.5, -5), (1.4, 3, 1), INK, 'plain'), B((-2, -10, -2), (4, 3, 4), GILT, 'metal')])
relic('long_snuffer', 'The Long Snuffer', 'scythe', [GILT, WARD, '#8ba4e8'], skill='The Last Round', cooldown=260, lore='Ruth had it from the lamplighter of Ward 1, who finished it for his last evening. She has not needed a ladder since, or sleep.',
    text='What dies to it leaves a night light for ten seconds, and whatever walks into its shine gets slow. Its skill hangs a light over the three nearest and puts all of them out, the old ones too. Each light that goes out hits whoever stands around it.',
    model=[B((-1, -16, -1), (2, 44, 2), WARD, 'wood'), B((-1.5, 8, -1.5), (3, 2, 3), GILT, 'metal'), B((0, 27, -1), (10, 2, 2), GILT, 'metal'), B((8, 17, -3.5), (7, 9, 7), GILT, 'metal'), B((9.5, 26, -2), (4, 3, 4), '#d6bd7e', 'metal'), B((10, 13, -1.5), (3, 4, 3), '#ffd98a', 'glow', glow=True), B((-2, 27, -2), (4, 4, 4), '#8ba4e8', 'glass', glow=True)])
relic('which_door', 'Which Door', 'daggers', ['#c79a4a', '#7a3a2a', '#ffd98a'], skill='This One', cooldown=150, lore='Abel cut it for her, so that she would knock less loudly. He has only ever finished the one.',
    text='Every fourth stab opens a door in the air, and a second one comes out of the other side. Its skill takes you through: behind whatever you look at, or eight steps on.',
    model=[B((-1, -5, -1), (2, 6, 2), '#7a3a2a', 'wood'), B((-3, -10, -1), (6, 6, 2), '#c79a4a', 'metal'), B((-1.2, -8.5, -1.2), (2.4, 3, 2.4), INK, 'plain'), B((-3, 1, -1.5), (6, 2, 3), GILT, 'metal'), B((-1, 3, -1), (2, 13, 2), '#c79a4a', 'metal'), B((1, 11, -1), (4, 2, 2), '#c79a4a', 'metal'), B((1, 14, -1), (3, 2, 2), '#ffd98a', 'metal', glow=True)])
relic('best_umbrella', 'The Steward\'s Best Umbrella', 'spear', [GREEN, '#5d3d25', GILT], skill='Rain at Last', cooldown=280, lore='The whole Household saved up for it when Lisle became steward. It has never rained here. He is ready.',
    text='While you crouch, a third of every hit runs off it. Point it at somebody, and its skill gives them eight seconds of weather of their own. The cloud follows them, and when they are done it looks for the next.',
    model=[B((-.8, -14, -.8), (1.6, 40, 1.6), '#5d3d25', 'wood'), B((-1, -17, -1), (5, 2, 2), '#7a5233', 'wood'), B((3, -16, -1), (2, 4, 2), '#7a5233', 'wood'), B((-3, 6, -3), (6, 6, 6), GREEN, 'cloth'), B((-2.4, 12, -2.4), (4.8, 8, 4.8), '#386a53', 'cloth'), B((-1.6, 20, -1.6), (3.2, 5, 3.2), GREEN, 'cloth'), B((-3.3, 6, -3.3), (6.6, 1, 6.6), GILT, 'metal'), B((-.5, 25, -.5), (1, 8, 1), GILT, 'metal')])
relic('first_line', 'The First Line', 'greatsword', [CHALK, '#d9a23c', BLUE], skill='This Way', cooldown=260, lore='The first line the Worldsmith ever drew, and the only one she never corrected. The Draft kept it, because it was hers.',
    text='Each blow leaves a chalk line that strikes once more a moment later. Its skill draws a way through the air, up to twenty-four blocks to where you look. It carries you along and holds for ten seconds. Crouch to stand still on it.',
    model=[B((-1.5, -10, -1.5), (3, 12, 3), '#d9a23c', 'stripes'), B((-1.7, -12, -1.7), (3.4, 2, 3.4), '#d88a8a', 'plain'), B((-6, 2, -1.5), (12, 2, 3), GILT, 'metal'), B((-2.5, 4, -.8), (5, 26, 1.6), CHALK, 'chalk'), B((2, 6, -.5), (2, 22, 1), BLUE, 'plain', glow=True), B((-1.5, 30, -.7), (3, 3, 1.4), CHALK, 'chalk'), B((-.5, 33, -.5), (1, 3, 1), BLUE, 'plain', glow=True)])
relic('paper_dart', 'A Paper Dart', 'throwing', [PAPER, '#c6d5e2', '#b5402f'], skill='From Up Here', cooldown=200, lore='Folded by a child near the front of the queue. Inside it says: Please may I have a go. The doves took it upstairs.',
    text='The higher you stand above what you hit, the harder it hits, up to double. Its skill throws you instead: a long glide that ends without a scratch.',
    model=[B((-.5, -8, -1), (1, 18, 3), PAPER, 'letters'), B((-6, -8, -.3), (5.5, 9, .6), PAPER, 'letters'), B((.5, -8, -.3), (5.5, 9, .6), PAPER, 'letters'), B((-3.5, 1, -.3), (3, 5, .6), '#c6d5e2', 'paper'), B((.5, 1, -.3), (3, 5, .6), '#c6d5e2', 'paper'), B((-.5, 9, -.5), (1, 3, 1), '#b5402f', 'plain')])

# --- to be proud of ---------------------------------------------------------------------------------------------------
feat('three_courts', 'Office Hours', 'Relieve all three courts.', count=3)
feat('both_at_once', 'Both at Once', 'Bring down two rulers of one court within ten seconds of each other.', title='the Even-Handed')
feat('let_go', 'Into Other Hands', 'End the last fight the only way it ends.', title='who let go')
feat('morning_after', 'The Morning After', 'Decide about the chair, and wake up.')
feat('thousand_steps', 'A Thousand Steps', 'Climb from the foot of the stair to the crown of the great chair.', title='of the Thousand Steps')
feat('steps_fast', 'Taking Them Two at a Time', 'Climb the Thousand Steps in under 100 seconds.', title='the Breathless')
feat('nine_names', 'Nine Lines', 'Complete the work, with nine signatures.', title='the Tenth Name')
feat('wave', 'Somebody Waved', 'From the crown of the great chair, do what the sign says.', secret=True)
feat('nest', 'Room at the Top', 'Find out who really lives on the throne.', secret=True)
feat('twelfth_coat', 'One Coat Too Many', 'Find the coat in the gallery that does not belong to the Household.', secret=True)
record('steps', 'The Thousand Steps', 'seconds', low=True)

# --- the First Draft ------------------------------------------------------------------------------------------------
DRAFT = [P('body', (0, 22, 0), [B((-7, 0, -4), (14, 20, 8), CHALK, 'chalk'), B((-8, 14, -5), (16, 7, 10), PAPER, 'chalk'), B((-7.4, 4, -4.4), (15, 1, 9), BLUE, 'plain')], role='body'), P('head', (0, 43, 0), [B((-5, 0, -5), (10, 11, 10), CHALK, 'chalk'), B((-3, 5, -5.5), (2, 1, 1), BLUE, 'plain'), B((1, 5, -5.5), (2, 1, 1), BLUE, 'plain'), B((-6, 8, -6), (12, 1, 12), '#c6d5e2', 'plain')], role='head'),
         P('other', (3, 44, 2), [B((-4, 0, -4), (9, 10, 9), '#dfe6ea', 'chalk')], parent='head', role='bob'),
         P('arm_l', (-9, 40, 0), [B((-4, -20, -2.5), (5, 20, 5), CHALK, 'chalk'), B((-3, -23, -2), (3, 3, 4), PAPER, 'chalk')], role='arm'), P('arm_r', (9, 40, 0), [B((-1, -20, -2.5), (5, 20, 5), CHALK, 'chalk')], role='arm'), P('arm_x', (8, 34, 3), [B((0, -14, -2), (3, 14, 3), '#c6d5e2', 'chalk')], role='sway'),
         P('leg_l', (-4, 22, 0), [B((-3, -22, -3), (6, 22, 6), CHALK, 'chalk')], role='leg'), P('leg_r', (4, 22, 0), [B((-3, -22, -3), (6, 22, 6), CHALK, 'chalk')], role='leg'),
         P('cord', (10, 21, -3), [B((-.5, -14, -.5), (1, 15, 1), '#d8cdb4', 'cloth')] + [B((-1.5, -13 + i * 4.5, -1.5), (3, 2, 3), GILT, 'cloth') for i in range(3)], parent='arm_r', role='sway')]
QUOTE = lambda wait: atk('custom', hook='empty_throne:quote', power=0, windup=16, cooldown=wait, range=40, tell='(it remembers)', pose='raise', color=CHALK)
SNAP = lambda wait: atk('custom', hook='empty_throne:snapped_line', windup=26, cooldown=wait, range=30, tell='TWANG!', pose='swing', color=BLUE)
boss('first_draft', 'The First Draft', 'Everything she could not carry', DRAFT, hits=200, hurts='brutal', speed=1.0, arena=30, music='first_draft', voice='paper', first=[('first_line', 1), ('seal_of_office', 2), ('chalk_cord', 1)], drops=[('seal_of_office', 1, 2, 1), ('chalk_cord', 1, 1, .2)], text='Nobody ever told it that she got up.',
    encore=[atk('safe', windup=70, cooldown=320, range=40, gaps=3, radius=26, tell='RUBBED OUT!', color=CHALK), atk('lines', windup=22, cooldown=90, range=28, count=12, length=28, width=1, tell='GRID!', color=BLUE), atk('rain', windup=26, cooldown=120, range=26, count=20, radius=18, look='margin_paper', tell='SECOND DRAFT!', color=CHALK)],
    tip='First it copies bosses you have beaten. Then it becomes two figures at a time: beat those, it cannot be hurt until both are gone. Read the big words on the screen, they tell you each new rule.',
    phases=[phase(1, [QUOTE(110), SNAP(110), atk('melee', windup=20, range=4, arc=120, tell='SCRTCH!', color=BLUE)]),
            phase(.92, [QUOTE(100), atk('custom', hook='empty_throne:your_measure', windup=30, cooldown=150, range=30, tell='(it measures you)', pose='point', color=CHALK), atk('lines', windup=24, cooldown=100, range=20, count=3, length=18, tell='RULED OFF!', color=BLUE)], say='(It turns the page.)'),
            phase(.85, [QUOTE(80), SNAP(130), atk('custom', hook='empty_throne:your_measure', windup=30, cooldown=170, range=30, tell='(it measures you)', pose='point', color=CHALK), atk('melee', windup=20, range=4, arc=120, tell='SCRTCH!', color=BLUE)], say='(The last page. It has met them all, the same as you.)'),
            phase(.78, [atk('custom', hook='empty_throne:everyone', windup=30, cooldown=40, range=60, tell='(it comes apart)', pose='raise', color=CHALK)], say='(It has never been quite one person.)'),
            phase(.33, [atk('custom', hook='empty_throne:two_at_once', power=0, windup=30, cooldown=130, range=40, tell='WITH BOTH HANDS!', pose='raise', color='#ff9a3c'), atk('custom', hook='empty_throne:chair_calls', power=0, windup=34, cooldown=300, range=60, tell='SIT DOWN.', pose='point', color=GILT), SNAP(110), QUOTE(170), atk('melee', windup=20, range=4, arc=120, tell='SCRTCH!', color=BLUE)], say='(It has run out of people. It draws with what light is left.)'),
            phase(.12, [atk('custom', hook='empty_throne:correction', windup=20, cooldown=110, range=60, tell='CORRECTION!', pose='point', color='#b5402f'), atk('custom', hook='empty_throne:snapped_line', windup=24, cooldown=80, range=30, tell='TWANG!', pose='swing', color=BLUE), atk('lines', windup=26, cooldown=90, range=20, count=4, length=18, tell='RULED OFF!', color=BLUE, power=.7)], say='(It is drawn again. Three seconds. Two. One.)')])

FIG = dict(hits=36, speed=.95, voice='paper', gesture='throw', hurts='brutal')
mob('draft_smith', 'A tall smith with burnt hands', body=person('#c98a6a', '#3a2a24', '#8a4a30', '#3a3230', style='apron', hair_style='bald', extra=[P('hammer', (7, 14, -3), [B((-1, -2, -12), (2, 2, 16), '#7a5233', 'wood'), B((-3, -4, -16), (6, 6, 5), '#ff9a3c', 'glow', glow=True)], role='arm')]), size=1.25, attacks=[
    atk('custom', hook='empty_throne:hammer', windup=26, cooldown=110, range=16, tell='CLANG!', pose='slam', color='#ff9a3c'), atk('melee', windup=18, range=4, arc=110, tell='HAMMER!')], **FIG)
mob('draft_rain', 'A man who smells of rain', body=person('#c9b8a8', '#5a6a78', '#4a6a8a', '#33485c', style='coat', hat='#33485c'), size=1.15, attacks=[
    atk('custom', hook='empty_throne:rainfall', windup=30, cooldown=140, range=24, tell='POURING!', pose='raise', color='#5a8ac0'), atk('push', windup=22, cooldown=90, range=8, tell='GUST!', color='#5a8ac0', power=.6)], **FIG)
mob('draft_nurse', 'A nursemaid with cold hands', body=person('#dfe2ea', '#c9c9c9', '#e8e4d8', '#54709a', style='dress', hair_style='bun', hat='#fbfaf4'), size=1.1, attacks=[
    atk('custom', hook='empty_throne:cold_hand', windup=26, cooldown=90, range=20, tell='HUSH NOW.', pose='grab', color=SLEEP), atk('cone', windup=24, cooldown=90, range=10, angle=60, tell='SHHH!', color=SLEEP, effect='slowness:2:1')], **FIG)
mob('draft_boy', 'A boy with a wheelbarrow', body=person('#c99a78', '#5a3a20', '#7a8a5a', '#4a4438', style='coat', age='child', extra=[P('barrow', (0, 9, -8), [B((-7, 0, -14), (14, 8, 15), '#7a5233', 'wood'), B((-6, 8, -13), (12, 2, 13), PAPER, 'letters'), B((-2, -6, -17), (4, 7, 4), INK, 'wood')], role='bob')]), size=1.15, attacks=[
    atk('custom', hook='empty_throne:tip_out', windup=28, cooldown=150, range=24, tell='RATTLE RATTLE', pose='swing', color=NAMES), atk('charge', windup=22, cooldown=90, range=14, tell='MIND YOUR BACKS!'), atk('melee', windup=18, range=3, arc=90, tell='BUMP!')], **FIG)
mob('draft_walker', 'A broad walker carrying their boots', body=person('#8a6248', '#2a201a', '#7f6a4a', '#5a4a34', style='rags', hair_style='long', extra=[P('boots', (-8, 22, 0), [B((-3, -8, -3), (3, 8, 5), INK, 'cloth'), B((0, -9, -3), (3, 8, 5), INK, 'cloth')], parent='body', role='sway')]), size=1.35, attacks=[
    atk('custom', hook='empty_throne:carpet', windup=24, cooldown=120, range=24, tell='WALK ON!', pose='slam', color=ROCK), atk('slam', windup=26, cooldown=90, range=6, radius=5, tell='STAMP!', color=ROCK)], **FIG)
mob('draft_youth', 'A lanky youth with bandaged fingers', body=person('#d8b095', '#c9702a', '#b5402f', '#3b4a5a', style='coat', hair_style='short'), size=1.2, attacks=[
    atk('shoot', windup=20, cooldown=60, range=20, look='second_cup', count=3, spread=30, arc=True, tell='OOPS!', color=BRUISE, power=.8), atk('rain', windup=26, cooldown=110, range=20, count=6, radius=9, look='waxed_parquet', tell='HA HA HA!', color=BRUISE, power=.8), atk('melee', windup=18, range=3, arc=90, tell='SORRY!', color=BRUISE)], **FIG)
mob('draft_faceless', 'Somebody you have not met', hits=36, speed=.95, voice='paper', size=1.2, text='Two worlds are still waiting. This one has no face yet.', body=[P('body', (0, 12, 0), [B((-4, 0, -2), (8, 12, 4), '#b8bcc0', 'chalk')], role='body'), P('head', (0, 24, 0), [B((-4, 0, -4), (8, 8, 8), '#c9cdd0', 'chalk')], role='head'),
          P('arm_l', (-4, 24, 0), [B((-4, -12, -2), (4, 12, 4), '#b8bcc0', 'chalk')], role='arm'), P('arm_r', (4, 24, 0), [B((0, -12, -2), (4, 12, 4), '#b8bcc0', 'chalk')], role='arm'), P('leg_l', (-2, 12, 0), [B((-2, -12, -2), (4, 12, 4), '#a8acb0', 'chalk')], role='leg'), P('leg_r', (2, 12, 0), [B((-2, -12, -2), (4, 12, 4), '#a8acb0', 'chalk')], role='leg')], attacks=[atk('melee', windup=20, tell='...')])
mob('called_outline', 'A Name, Called', hits=3, hurts='light', speed=1.0, voice='paper', traits=[], text='Something you have beaten, in chalk. It does its one trick and goes.', body=[P('body', (0, 6, 0), [B((-6, 0, -6), (12, 12, 12), CHALK, 'chalk'), B((-6.4, 5, -6.4), (13, 1, 13), BLUE, 'plain')], role='bob')], attacks=[atk('charge', windup=20, cooldown=60, range=12, tell='PRESENT!'), atk('melee', windup=16, range=2.6, tell='HERE!')])

from empty_throne_builds import *  # noqa: E402,F403
from empty_throne_people import *  # noqa: E402,F403
