"""The False Heaven: Everwell, the city that locked up its gods and has not finished anything since."""
from math import cos, sin, pi, radians
import copy
from wk import *

MAR, MAR2, MAR3 = '#f3ecdd', '#e2d7c3', '#cbbda6'
APR, SKYB, LIL, LIL2 = '#f6c99a', '#bfd7e6', '#a79bb5', '#7d7190'
BRZ, BRZ2, BRZ3 = '#a97b3c', '#7e5826', '#d2a35a'
GOLD, PAPER, BLUE, INK, RED = '#e7b84a', '#efe9dc', '#2f5d8c', '#1e1a22', '#b8433a'
GLOW, PALM, NAIL = '#ffe9a8', '#eadfce', '#e8c9bd'

MORNING = sky(time=1000, fog='#fbe6c8', sky='#a9cdea', light=.3, clouds=False, fog_near=150, fog_far=620)

LAND = gen('plateau', base=170, amp=11, rough=.35, scale=120, stone='everwell_limestone', deep='everwell_limestone')
LAND.update(min_y=-64, height=448)  # the tower needs more sky than a plateau gets by itself
W = world('false_heaven', 'The False Heaven', act=3, subtitle='Everwell, an hour after sunrise', tint=APR, gen=LAND,
    sky=MORNING, arrival='everwell',
    gauge=gauge('waiting', 'What waits', colors=(MAR, APR, RED), text=('Settled', '', "Don't ring")),
    zones=[
        zone('rim', 'The Rim', ring(840, 1040), 'calcite', 'everwell_limestone', base=176, amp=16, grass='#c9d6a0', sound='wind', particles='white_ash',
             scatter=[sc('rim_rail', .5), sc('leaning_column', .35), sc('hanging_rock', .5), sc('still_daisy', .8, 6), sc('white_boulder', .5), sc('loose_steps', .2)],
             spawns=[sp('faller', 6, (1, 3)), sp('chipped_cherub', 8, (1, 3)), sp('halo', 6, (1, 2)), sp('warder', 5, (1, 2)), sp('gilder', 5, (1, 1)), sp('long_dove', 6, (1, 3))]),
        zone('orchards', 'The Orchards', patch(.24), 'grass_block', 'dirt', grass='#a9cf7a', particles='cherry_leaves',
             scatter=[sc('blossom_tree', .9, 3), sc('fruit_tree', .8, 2), sc('waitfruit_bush', .6, 4), sc('pink_petals', .9, 14), sc('orchard_ladder', .3), sc('white_bench', .15), sc('everwell_rose', .4, 3)],
             spawns=[sp('same_bee', 12, (1, 3)), sp('still_lamb', 8, (2, 4)), sp('banquet_hound', 9, (1, 3)), sp('gold_mender', 6, (1, 2)), sp('topiary_lion', 7, (1, 2)), sp('chipped_cherub', 6, (1, 2))]),
        zone('clipped', 'The Kind Regards', patch(.2), 'grass_block', 'dirt', grass='#93c58a', amp=5, particles=None,
             scatter=[sc('topiary_ball', .8, 2), sc('topiary_spiral', .6), sc('thank_you_statue', .35), sc('birdbath', .3), sc('white_bench', .3), sc('everwell_rose', .8, 6), sc('white_tulip', .7, 5)],
             spawns=[sp('faller', 6, (1, 2)), sp('tally_heron', 8, (1, 2)), sp('halo', 6, (1, 2)), sp('gold_mender', 6, (1, 1)), sp('long_dove', 8, (1, 2))]),
        zone('loose_acre', 'The Loose Acre', patch(.18), 'grass_block', 'everwell_limestone', grass='#c4cf9a', amp=20, particles='end_rod',
             scatter=[sc('hanging_rock', .95, 2), sc('loose_steps', .5), sc('leaning_column', .5), sc('white_boulder', .6), sc('paper_crack', .6), sc('still_daisy', .8, 5), sc('standing_shower', .25)],
             spawns=[sp('strikeout', 9, (1, 2)), sp('faller', 8, (2, 4)), sp('chipped_cherub', 7, (1, 3)), sp('warder', 6, (1, 2)), sp('halo', 5)]),
        zone('lawns', 'The Lawns', None, 'grass_block', 'dirt', grass='#a4cc80', particles=None,
             scatter=[sc('blossom_tree', .35), sc('white_bench', .2), sc('standing_shower', .12), sc('still_daisy', .9, 8), sc('everwell_rose', .3, 3), sc('white_tulip', .6, 5), sc('short_grass', 1, 16), sc('white_boulder', .15), sc('fruit_tree', .2)],
             spawns=[sp('still_lamb', 12, (2, 5)), sp('long_dove', 6, (1, 2)), sp('same_bee', 6), sp('banquet_hound', 8, (1, 3)), sp('tally_heron', 7, (1, 2)), sp('topiary_lion', 5, (1, 2)), sp('gilder', 4, (1, 1)), sp('chipped_cherub', 7, (1, 2))]),
    ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('everwell_marble', 'Everwell Marble', 'marble', [MAR, MAR2, MAR3], shape='set')
block('everwell_limestone', 'Everwell Limestone', 'stone', ['#e6dcc8', '#d5c8b0', '#bfb198'])
block('chalk_brick', 'Chalk Brick', 'bricks', ['#f0e9da', '#ddd2bf', '#c2b5a0'], shape='set')
block('apricot_plaster', 'Apricot Plaster', 'plaster', [APR, '#efb987', '#fbd9b4'], shape='set')
block('pale_slate', 'Pale Slate', 'roof_tiles', [LIL, '#94879f', '#beb3ca'], shape='set')
block('bell_bronze', 'Bell Bronze', 'metal', [BRZ, BRZ2, BRZ3], shape='set', hard=3)
block('gold_seam', 'Gold-seamed Marble', 'checker', [MAR, MAR2, GOLD], text='The crack was filled with gold. The gold has a crack in it.')
block('chapel_glass', 'Chapel Glass', 'glass', ['#f9d7a8', SKYB, '#ffffff'])
block('clipped_hedge', 'Clipped Hedge', 'leaves', ['#7fae78', '#5f8f62', '#a3c98f'], sound='leaves')
block('morning_lamp', 'Morning Lamp', 'lamp', ['#ffeccb', BRZ, '#ffd48a'], light=15, glow=True)
block('white_pillar', 'White Pillar Stone', 'smooth', ['#f3d7c4', '#e4bfa8', '#f9e6d8'], hard=-1, drops=None, text='Warm. All the pillars on the Rim are warm in the morning, and it is always morning.')
block('pillar_cap', 'Pillar Cap', 'smooth', [NAIL, '#d9b3a6', '#f3dcd2'], hard=-1, drops=None, text='It is polished, and curved, and has a rim of earth underneath. A mason would not do it like that.')
block('cloud', 'Packed Cloud', 'cloth', ['#fdfaf4', '#f3f4f7', '#ffffff'], glow=True, sound='snow', hard=.3, bounce=.5, tool='shovel')
block('hanging_stone', 'Hanging Stone', 'marble', ['#ece3f0', LIL, MAR], hard=.8, text='')
block('loose_stone', 'Loose Stone', 'marble', ['#e9ddc9', LIL, '#c9b9a0'], hard=-1, drops=None, text='It was falling when everything stopped. It holds, as long as nobody rings.')
block('stone_gap', 'Where a Stone Was', 'glass', ['#eef3f7', BLUE, '#ffffff'], hard=-1, drops=None, solid=False, sound='paper')
block('bell_vein', 'Bell Vein', 'ore', ['#e6dcc8', BRZ, BRZ3], hard=3, ore=('bell_metal_scrap', 60, 172, 9))
block('cracked_vein', 'Cracked Bell Vein', 'ore', ['#e6dcc8', GOLD, '#fff0b8'], hard=-1, drops='bell_metal_scrap', light=7, glow=True, text='Cracked right through, and still here. It is waiting for a bell.')
block('bell_stand', 'Bell Stand', 'metal', [BRZ, BRZ3], shape='prop', sound='metal', use='false_heaven:bell_stand', model=[
    B((2, 0, 2), (12, 2, 12), MAR, 'stone'), B((3, 2, 7), (1, 13, 2), BRZ2, 'metal'), B((12, 2, 7), (1, 13, 2), BRZ2, 'metal'), B((3, 14, 7), (10, 2, 2), BRZ2, 'metal'), B((6, 11, 6), (4, 3, 4), BRZ, 'metal'), B((5, 7, 5), (6, 4, 6), BRZ, 'metal'), B((4, 6, 4), (8, 1, 8), BRZ3, 'metal'), B((7, 4, 7), (2, 2, 2), BRZ2, 'metal')])
block('waiting_bed', 'Waiting Bed', 'dirt', ['#8a6a4a', '#6f5238', '#c7a77e'], sound='gravel', text='One ring, and every field within three steps of this bed is ripe.')
block('street_bell', 'Street Bell', 'metal', [BRZ, BRZ3], shape='prop', sound='metal', hard=-1, drops=None, use='false_heaven:street_bell', model=[
    B((6, 0, 6), (4, 3, 4), MAR, 'stone'), B((7, 3, 7), (2, 11, 2), BRZ2, 'metal'), B((4, 13, 7), (8, 2, 2), BRZ2, 'metal'), B((2, 7, 6), (4, 5, 4), BRZ, 'metal'), B((1, 6, 5), (6, 1, 6), BRZ3, 'metal'), B((10, 7, 6), (4, 5, 4), BRZ, 'metal'), B((9, 6, 5), (6, 1, 6), BRZ3, 'metal')])
block('great_bell', 'Mouth of the Great Bell', 'metal', [BRZ, BRZ2, GOLD], hard=-1, drops=None, use='false_heaven:great_bell', sound='metal')
block('founders_curtain', 'Founders\' Curtain', 'cloth', ['#8f2f45', '#a8415a', '#6d2033'], hard=-1, drops=None, use='false_heaven:curtain')
block('the_page', 'The Page', 'letters', [PAPER, INK, '#cdbf9f'], hard=-1, drops=None, light=9, 
      text='"We were not asked. We say no."\nEight signatures. A scorched thumb. A wheel. A folded sheet. A tooth. A thumbprint in silver. A strip torn out of a logbook, sewn on with white thread. A drop of candle wax. And a cross, for the valley with no trade of its own.\nThe ninth mark is the print of a knotted cord.')
block('audit_drawer', 'Audit Drawers', 'checker', ['#e9e1d0', '#d5cab4', BRZ], sound='wood', tool='axe')
block('struck_drawer', 'The Drawer Without a Label', 'plate', [INK, '#3a3340', RED], hard=-1, drops=None, sound='wood', 
      text='An order, 300 years old. "Strike this town from every map and every record." Below it, instead of a name, the print of a knotted cord.\nIn the margin, smaller: "The crack travels along roads. A place on no map has none. I am sorry."\nUnder the order lies the last map that still shows the town. It is called Bide.')
block('closed_book', 'The Closed Book', 'letters', ['#f4eee0', INK, '#8a3340'], shape='prop', hard=-1, drops=None, sound='paper',  model=[
    B((1, 0, 3), (14, 10, 10), '#6b4a2c', 'wood'), B((0, 10, 2), (16, 1, 12), '#54371f', 'wood'), B((1, 11, 3), (7, 1, 10), PAPER, 'letters'), B((8, 11, 3), (7, 1, 10), PAPER, 'letters'), B((7, 11, 2), (1, 2, 12), '#8a3340', 'cloth')],
      text='Two columns. On the left, two hundred and thirty-six deaths. On the right, nineteen births.\nNear the bottom of the left column: "Crane, Constant. Road clerk. Falling cornice, Bell Street, left shoulder. Waiting."\nThe entry is 45 years old. The ink is dry. Most ink here is not.')
block('great_lock', 'Great Lock', 'circuit', ['#6f6a78', BRZ, SKYB], hard=-1, drops=None, sound='metal', light=5, text='Eight turns are on the dial, and a ninth that no hand here fits. Somebody measured this lock with a cord. The dents of the knots are still in the bronze.')
block('clamp', 'Bronze Clamp', 'plate', [BRZ, BRZ2, GOLD], hard=-1, drops=None, sound='metal', text='It closed once, 600 years ago, and has been about to close again ever since.')
block('barrow', 'Tipping Wheelbarrow', 'planks', ['#a9825a'], shape='prop', sound='wood', hard=-1, drops=None, text='It has been tipping over since before anyone can remember.', model=[
    B((3, 5, 2), (10, 1, 11), '#a9825a', 'wood'), B((3, 6, 2), (1, 5, 11), '#96704b', 'wood'), B((12, 6, 2), (1, 5, 11), '#96704b', 'wood'), B((3, 6, 2), (10, 5, 1), '#96704b', 'wood'), B((4, 7, 3), (8, 4, 9), '#6f5238', 'spots'), B((7, 0, 0), (2, 5, 5), '#5b5560', 'metal'), B((3, 3, 12), (1, 2, 4), '#7c5a38', 'wood'), B((12, 3, 12), (1, 2, 4), '#7c5a38', 'wood')])
block('barrow_down', 'Tipped Wheelbarrow', 'planks', ['#a9825a'], shape='prop', sound='wood', hard=-1, drops=None, text='On its side at last. She will not let anyone pick it up.', model=[
    B((2, 0, 2), (1, 10, 11), '#a9825a', 'wood'), B((3, 0, 2), (6, 1, 11), '#96704b', 'wood'), B((3, 9, 2), (6, 1, 11), '#96704b', 'wood'), B((0, 4, 0), (3, 5, 2), '#5b5560', 'metal'), B((7, 0, 3), (8, 2, 9), '#6f5238', 'spots'), B((9, 2, 5), (4, 1, 5), '#6f5238', 'spots')])
block('stopped_kettle', 'Kettle, About to Boil', 'metal', ['#8fa6b5'], shape='prop', sound='metal', light=6, text='It has been about to boil for a very long time. Nobody likes to be the one who takes it off.', model=[
    B((4, 0, 4), (8, 1, 8), '#d2703a', 'glow', glow=True), B((4, 1, 4), (8, 7, 8), '#8fa6b5', 'metal'), B((6, 8, 6), (4, 1, 4), '#6f8695', 'metal'), B((7, 9, 7), (2, 1, 2), INK, 'plain'), B((12, 4, 7), (3, 2, 2), '#8fa6b5', 'metal'), B((5, 11, 7), (6, 1, 2), '#5d4636', 'wood')])
block('founders_bench', 'White Bench', 'planks', [MAR], shape='prop', sound='stone', model=[
    B((0, 6, 4), (16, 2, 9), MAR, 'stone'), B((0, 8, 12), (16, 8, 2), MAR2, 'stone'), B((1, 0, 5), (2, 6, 7), MAR3, 'stone'), B((13, 0, 5), (2, 6, 7), MAR3, 'stone')])
block('coat_bench', 'Bench in Bell Street', 'planks', [MAR], shape='prop', sound='stone', hard=-1, drops=None, text='A white coat, folded over the back. Somebody has brushed the left shoulder clean. It has stayed clean.', model=[
    B((0, 6, 4), (16, 2, 9), MAR, 'stone'), B((0, 8, 12), (16, 8, 2), MAR2, 'stone'), B((1, 0, 5), (2, 6, 7), MAR3, 'stone'), B((13, 0, 5), (2, 6, 7), MAR3, 'stone'), B((2, 9, 11), (9, 8, 4), '#fdfaf2', 'cloth'), B((3, 8, 6), (7, 1, 5), '#fdfaf2', 'cloth'), B((11, 8, 6), (4, 2, 5), '#5a4a3a', 'letters')])
block('tower_floor', 'Bell Tower Floor', 'tiles', ['#e9ddc9', LIL, BRZ3], hard=-1, drops=None, text='It creaks when anything clinks.')
block('wishing_rim', 'Wishing Rim', 'marble', [MAR, SKYB, GOLD], hard=-1, drops=None, text='Plink. Something large and orange turns round and swims nearer.')
block('crane_bench', 'White Bench', 'planks', [MAR], shape='prop', sound='stone', hard=-1, drops=None, text='It looks out over the Fall. There is room for two.', model=[
    B((0, 6, 4), (16, 2, 9), MAR, 'stone'), B((0, 8, 12), (16, 8, 2), MAR2, 'stone'), B((1, 0, 5), (2, 6, 7), MAR3, 'stone'), B((13, 0, 5), (2, 6, 7), MAR3, 'stone')])
block('everwell_rose', 'Everwell Rose', 'flower', ['#f6c2b8', '#6d9a62', '#fbe3dc'], text='Not one petal is missing. Not one petal has ever been missing.')
block('still_daisy', 'Still Daisy', 'flower', ['#fffdf6', '#7fae78', GOLD])
block('waitfruit_bush', 'Waitfruit Bush', 'crop', ['#f2a052', '#6d9a62', '#ffd08a'], drops='waitfruit')

# Gold, one coat thick. Each part of the city has its own, so that each can lose it at its own time.
GILT = ['#f0c04a', '#d99a2c', '#ffe08a']
for id_, name_ in (('gilt_street', 'Bell Street Gilding'), ('gilt_quorum', 'Quorum Gilding'), ('gilt_rim', 'Rim Gilding'), ('gilt_terrace', 'Terrace Gilding'), ('gilt_bell', 'Everwell Gilding')):
    block(id_, name_, 'roof_tiles', GILT, shape='set', sound='metal', text='Gold, all of it. It sounds a little hollow when you knock.')
block('bare_tile', 'Where the Gold Was', 'roof_tiles', ['#8d8a8c', '#6f6c72', '#c9a75a'], shape='set', text='Grey, all the way through. The gold was one coat thick.')
block('cracked_gilt', 'Cracked Gilding', 'marble', ['#eec04e', '#6f6c72', '#ffe08a'], sound='metal', text='There is something grey in the crack. It has been painted over eleven times.')
block('cracked_grey', 'Grey Stone', 'marble', ['#8d8a8c', '#5f5c64', '#c9a75a'], text='This is what the city is made of.')
block('halo_gold', 'Halo Gold', 'smooth', ['#ffe9a0', '#f7cf62', '#fff8dc'], light=12, glow=True, sound='metal')
block('rising_water', 'Rising Water', 'glass', ['#8fd0f0'], solid=False, light=6, sound='glass', hard=-1, drops=None, text='It is falling. It has simply got the direction wrong, and nobody liked to say.')
block('stopped_water', 'Stopped Water', 'glass', ['#a8dcf4'], light=3, sound='glass', hard=.6, slip=.94, text='A fountain, between one moment and the next. You can stand on it.')
block('hung_bird', 'Hanging Dove', 'bone', ['#fdfaf2'], shape='prop', solid=False, hard=-1, drops=None, sound='wool', text='It is flying. It has been flying in the same place for four hundred years.', model=[
    B((6, 6, 3), (4, 3, 8), '#fdfaf2', 'feathers'), B((6.5, 8, 1), (3, 3, 3), '#fdfaf2', 'feathers'), B((7, 8.5, 0), (2, 1, 1), '#e8a58a'), B((0, 8, 5), (6, 1, 5), '#ffffff', 'feathers'), B((10, 8, 5), (6, 1, 5), '#ffffff', 'feathers'), B((-4, 9, 6), (4, 1, 3), '#e8e4dc', 'feathers'), B((16, 9, 6), (4, 1, 3), '#e8e4dc', 'feathers'), B((6.5, 6.5, 11), (3, 1, 4), '#ffffff', 'feathers')])
block('waiting_saint', 'Statue That Has Not Sat Down', 'marble', [MAR], shape='prop', sound='stone', hard=2, light=2, text='"To the gods, who retired." Its arms have been up for six hundred years. Look at its knees.', model=[
    B((2, 0, 2), (12, 2, 12), GOLD, 'metal'), B((4, 2, 4), (8, 14, 8), MAR, 'cloth'), B((4.5, 16, 5), (7, 7, 6), MAR2, 'cloth'), B((5.5, 23, 5.5), (5, 5, 5), MAR, 'face:sleepy'), B((4, 28, 4), (8, 1, 8), GOLD, 'metal'), B((1.5, 18, 6), (3, 11, 3), MAR, 'stone'), B((11.5, 18, 6), (3, 11, 3), MAR, 'stone')])
block('seated_saint', 'Statue That Sat Down', 'marble', [MAR], shape='prop', sound='stone', hard=2, text='It is sitting on its own plinth with its hands in its lap. You could swear that it sighed.', model=[
    B((2, 0, 2), (12, 6, 12), '#8d8a8c', 'stone'), B((4, 6, 3), (8, 4, 9), MAR, 'cloth'), B((4, 0, 0), (3, 7, 3), MAR, 'cloth'), B((9, 0, 0), (3, 7, 3), MAR, 'cloth'), B((4.5, 10, 7), (7, 7, 5), MAR2, 'cloth'), B((5.5, 16, 4), (5, 5, 5), MAR, 'face:sleepy'), B((3, 10, 3), (10, 2, 5), MAR, 'stone')])
block('still_candle', 'Candle That Will Not Burn Down', 'wax', ['#fff6e0'], shape='prop', solid=False, light=11, sound='wool', hard=.2, text='The flame does not move. It is not hot either.', model=[
    B((6, 0, 6), (4, 1, 4), GOLD, 'metal'), B((7, 1, 7), (2, 8, 2), '#fff6e0'), B((7.5, 9, 7.5), (1, 3, 1), '#ffd27a', 'glow', glow=True)])
block('spent_candle', 'Candle That Went Out', 'wax', ['#fff6e0'], shape='prop', solid=False, sound='wool', hard=.2, text='It smells of smoke, and of birthdays.', model=[
    B((6, 0, 6), (4, 1, 4), '#8d8a8c', 'metal'), B((7, 1, 7), (2, 3, 2), '#fff6e0'), B((5, 1, 7), (2, 1, 3), '#fff6e0'), B((7.5, 4, 7.5), (1, 1, 1), '#2b2632')])
block('old_dog', 'Somebody\'s Old Dog', 'cloth', ['#b98a5a'], shape='prop', solid=False, sound='wool', hard=-1, drops=None, text='He is nearly asleep. He has been nearly asleep for 600 years. The tail moves, once.', model=[
    B((0, 0, 0), (16, 2, 16), '#8f2f45', 'cloth'), B((3, 2, 4), (10, 4, 8), '#b98a5a', 'fur'), B((1, 2, 2), (6, 4, 5), '#c99a6a', 'fur'), B((0, 2, 3), (2, 2, 3), '#efe0c8', 'fur'), B((3, 3, 1), (2, 3, 1), '#8a623e', 'fur'), B((12, 2, 5), (3, 2, 2), '#b98a5a', 'fur')])
block('dogs_basket', 'An Empty Basket', 'cloth', ['#8f2f45'], shape='prop', solid=False, sound='wool', hard=-1, drops=None, text='Still warm. A daisy has been put on the pillow. He was a good dog.', model=[
    B((0, 0, 0), (16, 2, 16), '#8f2f45', 'cloth'), B((2, 2, 2), (12, 1, 12), '#a8415a', 'cloth'), B((7, 3, 7), (1, 4, 1), '#7fae78'), B((5.5, 6, 5.5), (4, 1, 4), '#fffdf6'), B((7, 7, 7), (1, 1, 1), GOLD)])

# --- items ------------------------------------------------------------------------------------------------------------
item('handbell', 'Handbell', 'bell', [BRZ, BRZ3, '#6b4a2c'], kind='tool', stack=1, use='false_heaven:handbell', lore='Hold it and right click. In the False Heaven every hit that waits within 12 steps lands, yours and theirs. Then it hums for 8 seconds. Elsewhere it ends all effects within 8 steps, once a minute.')
item('pocket_steps', 'Pocket Steps', 'stone', [MAR, LIL, MAR3], kind='tool', stack=1, use='false_heaven:pocket_steps', lore='Six steps that hang where you put them, for a minute. A ring knocks them down.')
item('bell_metal_scrap', 'Bell Metal Scrap', 'dust', [BRZ, BRZ3, BRZ2], lore='It hums if you hold it near another piece.')
item('bell_metal', 'Bell Metal', 'ingot', [BRZ, BRZ3, BRZ2], lore='Struck once, it goes on for longer than you would like.')
item('held_breath', 'Held Breath', 'bottle', [SKYB, '#ffffff', LIL], lore='Somebody breathed in 600 years ago. This is that breath. It is still warm.')
item('last_note', 'Last Note', 'jar', ['#f9d7a8', GOLD, SKYB], lore='The end of a tune, in a jar. There is a gap in it where the sixth bell should be.')
item('stillwool', 'Stillwool', 'cloth', ['#fbf7f0', '#e8e0d2', '#ffffff'], lore='It never wears out. That is rather the trouble with it.')
item('marble_dust', 'Marble Dust', 'dust', [MAR, MAR2, '#ffffff'], lore='White. It gets on your shoulders.')
item('halo_wire', 'Halo Wire', 'ring', [GLOW, GOLD, '#fff8e0'], lore='Light, if you bend it slowly.')
item('gold_thread', 'Gold Thread', 'thread', [GOLD, BRZ3, '#fff0b8'], lore='For mending what cannot be mended.')
item('ledger_quill', 'Ledger Quill', 'feather', [MAR, LIL, INK], lore='From a heron that counts.')
item('damask_napkin', 'Damask Napkin', 'cloth', ['#ffffff', RED, '#f3e0e0'], lore='Tied behind the neck, like a bib. The knot is very old.')
item('great_clapper', 'The Clapper', 'tool', [BRZ2, BRZ, GOLD], kind='key', stack=1, lore='Four hundredweight. It ought to be impossible to carry. "She asked me last week," he said. "I told her I hadn\'t heard."')
item('crumpled_order', 'The Order to Strike', 'letter', [PAPER, INK, RED], kind='letter', stack=1, lore='"Strike this town from every map and every record. The crack travels along roads. A place on no map has none. I am sorry." No name. The print of a knotted cord.')
item('map_quarter', 'Quarter of a Struck Map', 'map', [PAPER, BLUE, INK], kind='curio', lore='A black bar runs across it. If you hold it to the light, there are streets underneath.')
item('struck_map', 'The Struck Map', 'map', [PAPER, BLUE, '#d9a05a'], kind='letter', stack=1, lore='A whole town, with every door drawn in. In the square stands a tree. Along the edge: "Bide. Pop. 4,112, and a goat." It is the only map there is that shows it.')
item('nine_page', 'The Page', 'letter', [PAPER, INK, '#cdbf9f'], kind='letter', stack=1, lore='"We were not asked. We say no." Eight peoples signed it, and the ninth mark is a knotted cord. The back is empty. That is a lot of room.')
item('two_columns', 'A Copy of the Two Columns', 'book', ['#8a3340', PAPER, INK], kind='letter', stack=1, lore='236 names on the left. 19 on the right. Hopestill copied it out by hand, all of it, in one night. She knits when she cannot sleep, but there was no wool.')
item('small_sock', 'Small Sock', 'cloth', ['#f2b8a0', '#fff3e8', SKYB], kind='curio', lore='There are four thousand of them. No two match. She did that on purpose.')
item('raw_cake', 'Cake That Will Not Rise', 'bread', ['#ecd9ad', '#d8bf8c', APR], kind='curio', lore='It is mixed, it is in the tin, it is warm. It is not a cake.')
food('birthday_cake', 'Birthday Cake', 'bread', ['#f6d9b0', '#ffffff', '#f2a052'], hunger=10, sat=1.2, effects=[('speed', 60, 0), ('regeneration', 8, 0)], lore='Nine candles, and room for one more.')
item('milk_tooth_nine', 'One Loose Tooth', 'tooth', ['#fffdf6', MAR2, MAR3], kind='curio', stack=1, lore='It has been loose for 600 years. He gave it to you because you were there.')
item('worn_coin', 'The Oldest Coin', 'coin', [BRZ, BRZ2, BRZ3], kind='curio', stack=1, lore='One side is worn flat. The other shows a small city with a stone in its square. The carp says that whoever threw it had a dog.')
item('pear_branch', 'Living Pear Branch', 'root', ['#7c5a38', '#8fbf78', '#fffdf6'], kind='curio', stack=1, lore='It was dead for 600 years, and it did not mind being asked again.')
item('frame_arm', 'Arm of the Iron Frame', 'tool', ['#5b5560', BRZ, '#8a8494'], lore='The tool that closed the locks. Eight joints, and every one of them is polished with use.')
item('innkeeper_card', 'Card for an Innkeeper', 'letter', [PAPER, INK, '#c9a26a'], kind='letter', stack=1, lore='"Please tell the innkeeper at the long table that the soup was excellent. I never said so. He would have asked for my coat. C. Crane, road clerk."')
item('cranes_ledger', "Crane's Ledger", 'book', ['#3a3340', PAPER, BRZ], kind='letter', stack=1, lore='Forty-five years of roads, closed one by one, in small tidy handwriting. The last page says "Opened:" and has your name under it.')
food('waitfruit', 'Waitfruit', 'fruit', ['#f2a052', '#ffd08a', '#6d9a62'], hunger=4, sat=.6, effects=[('regeneration', 6, 1)], lore='An apricot. The good it does you waits, and adds up.')
food('ever_bread', "Patience's Bread", 'bread', ['#e2b77a', '#c4935a', '#fff0d0'], hunger=6, sat=.8, lore='You feel exactly the same. Give it a moment. Ring for the moment.')
food('founders_pie', "Founders' Pie", 'bread', ['#c98a4a', '#e2b77a', '#8a4a3a'], hunger=9, sat=1, effects=[('resistance', 60, 0)], lore='The same pie since the founding. Not the same recipe. The same pie.')
food('standing_rain', 'Bottle of Standing Rain', 'bottle', [SKYB, '#ffffff', '#8fb8d2'], hunger=1, sat=.2, effects=[('slow_falling', 45, 0)], lore='Picked, not poured.')

# --- gear -------------------------------------------------------------------------------------------------------------
family('seraphic', 'Seraphic', 'seraph', [MAR, GOLD, SKYB], metal='bell_metal', boss='held_breath', puzzle='last_note',
       text='A third of every hit you take waits as a gold heart for eight seconds, up to three. Every strong attack that hits takes one of them away for good.',
       sword='Seraphic Sword', bow='Seraphic Bow', staff='Seraphic Staff', daggers='Seraphic Daggers', hammer='Seraphic Hammer', catalyst='Seraphic Catalyst')
armour('waiting_coat', 'Waiting Coat', ['#fbf7f0', LIL, GOLD], heavy="Founder's Harness", medium="Auditor's Coat", light="Convalescent's Gown", effect='false_heaven:waiting_coat', text='After ten quiet seconds, the next hit waits a while before it lands, and lands softer.')
accessory('felt_clapper', 'Felt Clapper', 'bell', ['#8f2f45', '#c98a9a', BRZ], effect='false_heaven:felt_clapper', text='Your ring counts for everyone but you.')
accessory('midwifes_watch', "Midwife's Watch", 'charm', [GOLD, MAR, BLUE], effect='false_heaven:midwifes_watch', slot='amulet', text='In Everwell, shows in numbers how much of a nearby creature\'s health is waiting. It stopped at nineteen.')
accessory('road_seal', 'Road Seal', 'seal', [RED, '#8f2f45', PAPER], effect='false_heaven:road_seal', slot='ring', text='When you are hurt from behind, the road behind you closes for a moment.')

recipe('bell_metal', 1, 'bell_metal_scrap*4', at='forge')
recipe('handbell', 1, 'bell_metal*2', 'stick*1')
recipe('bell_stand', 1, 'bell_metal*2', 'everwell_marble*2')
recipe('bell_bronze', 4, 'bell_metal*1', 'copper_ingot*3', at='forge')
recipe('gilt_street', 8, 'pale_slate*8', 'gold_ingot*1')
for a_, b_ in zip(('gilt_street', 'gilt_quorum', 'gilt_rim', 'gilt_terrace', 'gilt_bell'), ('gilt_quorum', 'gilt_rim', 'gilt_terrace', 'gilt_bell', 'gilt_street')): recipe(b_, 1, a_ + '*1')
recipe('cracked_gilt', 2, 'gilt_street*1', 'bare_tile*1')
recipe('bare_tile', 4, 'pale_slate*4', 'marble_dust*1')
recipe('cracked_grey', 2, 'bare_tile*2')
recipe('halo_gold', 2, 'halo_wire*1', 'gold_ingot*1')
recipe('stopped_water', 4, 'standing_rain*1', 'glass*4')
recipe('waiting_saint', 1, 'everwell_marble*4', 'gilt_street*1')
recipe('seated_saint', 1, 'waiting_saint*1', 'bell_metal_scrap*1')
recipe('still_candle', 2, 'stillwool*1', 'honeycomb*1')
recipe('spent_candle', 1, 'still_candle*1')
recipe('hanging_stone', 8, 'everwell_marble*4', 'bell_metal_scrap*1')
recipe('pocket_steps', 1, 'hanging_stone*6', 'gold_thread*1')
recipe('waiting_bed', 2, 'dirt*2', 'bell_metal_scrap*1', 'stillwool*1')
recipe('chalk_brick', 4, 'everwell_limestone*4')
recipe('everwell_marble', 4, 'everwell_limestone*3', 'marble_dust*1')
recipe('apricot_plaster', 4, 'everwell_limestone*3', 'waitfruit*1')
recipe('pale_slate', 4, 'chalk_brick*3', 'marble_dust*1')
recipe('gold_seam', 2, 'everwell_marble*2', 'gold_thread*1')
recipe('chapel_glass', 4, 'glass*4', 'waitfruit*1')
recipe('morning_lamp', 2, 'halo_wire*1', 'chapel_glass*1', 'bell_metal_scrap*1')
recipe('founders_bench', 2, 'everwell_marble*3')
recipe('felt_clapper', 1, 'stillwool*4', 'bell_metal*1', 'gold_thread*2', at='forge')
recipe('road_seal', 1, 'marble_dust*4', 'halo_wire*2', 'bell_metal*1', at='forge')
recipe('raw_cake', 1, 'waitfruit*3', 'ever_bread*1', 'sugar*1', at='cook')
recipe('ever_bread', 2, 'wheat*3', 'still_daisy*1', at='cook')
recipe('founders_pie', 1, 'waitfruit*2', 'wheat*2', 'egg*1', at='cook')
recipe('standing_rain', 2, 'glass_bottle*2', 'cloud*1')

loot('picnic_basket', [('ever_bread', 1, 3, .8), ('waitfruit', 1, 4, .8), ('damask_napkin', 1, 2, .5), ('standing_rain', 1, 2, .3), ('small_sock', 1, 1, .1), ('bell_metal_scrap', 2, 5, .5)])
loot('town_cupboard', [('bell_metal_scrap', 3, 8, .8), ('gold_thread', 1, 3, .5), ('ever_bread', 1, 2, .5), ('stillwool', 1, 3, .5), ('founders_pie', 1, 1, .25), ('halo_wire', 1, 2, .3), ('morning_lamp', 1, 2, .3)])
loot('fallen_trunk', [('bell_metal', 2, 5, .9), ('hanging_stone', 4, 12, .7), ('gold_thread', 2, 4, .6), ('held_breath', 1, 1, .15), ('diamond', 1, 2, .3), ('experience_bottle', 3, 6, .5)])
loot('audit_files', [('ledger_quill', 1, 3, .8), ('minecraft:paper', 3, 9, .8), ('marble_dust', 2, 6, .6), ('road_seal', 1, 1, .12), ('bell_metal', 1, 3, .5), ('halo_wire', 1, 2, .4)])
loot('founders_chest', [('bell_metal', 3, 7, 1), ('held_breath', 1, 1, .35), ('gold_ingot', 2, 6, .6), ('midwifes_watch', 1, 1, .2), ('last_note', 1, 1, .15), ('founders_pie', 1, 2, .4)])
loot('quiet_room', [('stillwool', 2, 6, .8), ('standing_rain', 1, 3, .5), ('waitfruit', 2, 5, .6), ('small_sock', 1, 1, .3), ('gold_thread', 1, 2, .4), ('experience_bottle', 1, 4, .4)])
loot('masons_box', [('everwell_marble', 8, 24, .9), ('hanging_stone', 3, 8, .6), ('bell_metal', 2, 4, .6), ('iron_ingot', 3, 8, .5), ('pocket_steps', 1, 1, .12)])

loot('crown_chest', [('not_yet', 1, 1, 1), ('held_breath', 1, 2, 1), ('birthday_cake', 1, 1, 1), ('gold_ingot', 4, 9, 1), ('bell_metal', 4, 8, 1)])
loot('dog_chest', [('bone', 2, 5, 1), ('gold_thread', 2, 5, .8), ('held_breath', 1, 1, .5), ('bell_metal', 3, 6, 1), ('diamond', 1, 3, .5), ('last_note', 1, 1, .2), ('experience_bottle', 4, 9, .8)])

# --- relics -----------------------------------------------------------------------------------------------------------
item('used_ball', 'A Used Ball', 'stone', ['#fbf1dc', GOLD, '#b8433a'], kind='curio', stack=16, lore='It hums. It would like to be hit.')
relic('knell', "The Widower's Bell", 'hammer', [BRZ, '#6b4a2c', '#ffd98a'], skill='Under the Bell', cooldown=300,
      text='Every slam sounds twice, and the second one hurts as well. Under the bell nothing reaches you, and all of it comes out with the stroke.', lore='"You get used to the quiet. I have not. You might."', model=[
    B((-1, -10, -1), (2, 27, 2), '#6b4a2c', 'wood'), B((-1.5, -11, -1.5), (3, 2, 3), BRZ2, 'metal'), B((-1.4, -5, -1.4), (3, 7, 3), '#c9a26a', 'cloth'), B((-9, 16, -6), (18, 2, 12), BRZ3, 'metal'), B((-8, 18, -5.5), (16, 4, 11), BRZ, 'metal'), B((-8.2, 19, -5.7), (16.4, 1, 11.4), GOLD, 'glow', glow=True),
    B((-7, 22, -5), (14, 5, 10), BRZ, 'metal'), B((-5.5, 27, -4), (11, 4, 8), BRZ2, 'metal'), B((-3, 31, -2.5), (6, 2, 5), BRZ3, 'metal'), B((-1, 33, -1), (2, 2, 2), GOLD, 'metal'), B((-2, 12.5, -2), (4, 4, 4), BRZ2, 'metal')])
relic('high_five', 'High Five', 'gauntlets', ['#eadfce', BRZ, '#7fae78'], skill='High Five', cooldown=260,
      text='The third hit bats an enemy away like a ball, and whoever it lands on is hurt too. The skill is a hand. It is not your hand.', lore='It says it is sorry about the bed.', model=[
    B((-5, -4, -3.5), (10, 4, 7), BRZ, 'metal'), B((-5.4, -2, -3.9), (10.8, 1, 7.8), GOLD, 'glow', glow=True), B((-6, 0, -3), (12, 9, 6), PALM, 'skin'), B((-6, 9, -2.5), (2.6, 7, 5), PALM, 'skin'), B((-2.9, 9, -2.5), (2.6, 9, 5), PALM, 'skin'), B((.3, 9, -2.5), (2.6, 8, 5), PALM, 'skin'), B((3.4, 9, -2.5), (2.6, 6, 5), PALM, 'skin'),
    B((6, 2, -2.5), (3, 6, 5), PALM, 'skin', turn=('z', -22.5)), *[B((x, y, -2.9), (1.8, 2, .5), NAIL, 'plain') for x, y in ((-5.6, 13.6), (-2.5, 15.6), (.7, 14.6), (3.8, 12.6))], B((-4, 2, -3.5), (3, 3, 1), '#7fae78', 'fur'), B((1, 5, -3.5), (2, 2, 1), '#93c58a', 'fur'), B((2, 1, -3.4), (1.5, 1.5, 1), '#f6c2b8', 'fur')])
relic('ninth_turn', 'The Ninth Turn', 'greatsword', ['#8a8494', BRZ, SKYB], skill='Lock the Door', cooldown=280,
      text='Every heavy blow turns the key once, and the ninth turn locks everyone near you. What you do to one who is locked in, the others feel.', lore='She counted under her breath, and always to nineteen.', model=[
    B((-1.5, -8, -1.5), (3, 38, 3), '#8a8494', 'metal'), B((-2.2, 4, -2.2), (4.4, 2, 4.4), BRZ, 'metal'), B((-2.2, 24, -2.2), (4.4, 2, 4.4), BRZ, 'metal'), B((-6, -14, -1.5), (12, 2.5, 3), BRZ, 'metal'), B((-6, -21, -1.5), (12, 2.5, 3), BRZ, 'metal'), B((-7, -20, -1.5), (2.5, 7, 3), BRZ, 'metal'), B((4.5, -20, -1.5), (2.5, 7, 3), BRZ, 'metal'), B((-1.5, -12, -1.5), (3, 5, 3), BRZ, 'metal'),
    B((1.5, 26, -1.2), (10, 4, 2.4), '#8a8494', 'metal'), B((1.5, 19, -1.2), (7, 3, 2.4), '#8a8494', 'metal'), B((9, 22, -1.2), (3, 4, 2.4), '#5b5560', 'metal'), B((11.5, 26, -1), (1, 4, 2), SKYB, 'glow', glow=True), B((8.5, 19, -1), (1, 3, 2), SKYB, 'glow', glow=True), B((1.5, 13, -1.2), (4, 3, 2.4), '#8a8494', 'metal')])
relic('absent_friends', 'To Absent Friends', 'throwing', [SKYB, GOLD, '#f2a052'], skill='To Us!', cooldown=320,
      text='After a kill the next round is on you: three glasses at once. The toast makes every enemy near stop and drink, and does you good.', lore='Six hundred years in, he had still not come to the point.', model=[
    B((-4, -5, -4), (8, 1, 8), GOLD, 'metal'), B((-1, -4, -1), (2, 8, 2), SKYB, 'glass'), B((-1.6, -1, -1.6), (3.2, 1.6, 3.2), GOLD, 'metal'), B((-4, 4, -4), (8, 2, 8), GOLD, 'metal'), B((-5, 6, -5), (10, 7, 10), SKYB, 'glass'), B((-4.4, 6.4, -4.4), (8.8, 5, 8.8), '#f2a052', 'glow', glow=True), B((-5.4, 12.6, -5.4), (10.8, 1, 10.8), GOLD, 'metal'), B((2, 13, -1), (3, 3, 2), '#fff6e0', 'cloth')])
relic('running_stitch', 'Running Stitch', 'spear', [GOLD, '#fff0b8', LIL2], skill='Gather', cooldown=240,
      text='Everyone it pricks is sewn to the one before, and pain runs along the thread. Pull it, and they all come together.', lore='"It was only a small crack. I only meant to do the one."', model=[
    B((-1, -16, -1), (2, 44, 2), GOLD, 'metal'), B((-.6, 28, -.6), (1.2, 7, 1.2), '#fff0b8', 'metal'), B((-2.4, -20, -1), (1.4, 8, 2), GOLD, 'metal'), B((1, -20, -1), (1.4, 8, 2), GOLD, 'metal'), B((-2.4, -22, -1), (4.8, 2, 2), GOLD, 'metal'), B((-.5, -17, -3), (1, 1, 6), '#ffe08a', 'glow', glow=True), B((-1.6, -4, -1.6), (3.2, 8, 3.2), LIL2, 'cloth'), B((1.2, 6, -.5), (1, 14, 1), '#ffe08a', 'glow', glow=True), B((-2.2, 10, -.5), (1, 12, 1), '#ffe08a', 'glow', glow=True), B((-2.2, 22, -1.6), (4.4, 1, 3.2), '#ffe08a', 'glow', glow=True)])
relic('not_yet', 'Not Yet', 'bow', [MAR, GOLD, '#8fd0f0'], skill='Now.', cooldown=50,
      text='Its arrows stop in the air and wait, and whoever walks into one is sorry. Say the word, and every one of them remembers where it was going. With none in the air, the word hangs up five.', lore='Laid down beside a table for two. They said they would only be a minute.', model=[
    B((-1.2, -5, -1.2), (2.4, 10, 2.4), '#6b4a2c', 'cloth'), B((-1, 5, -1), (3, 7, 2), MAR, 'stone', turn=('z', -22.5)), B((2, 11, -1), (3, 8, 2), MAR, 'stone', turn=('z', -22.5)), B((-1, -12, -1), (3, 7, 2), MAR, 'stone', turn=('z', 22.5)), B((2, -19, -1), (3, 8, 2), MAR, 'stone', turn=('z', 22.5)),
    B((4, 18, -1.5), (4, 3, 3), GOLD, 'metal'), B((4, -21, -1.5), (4, 3, 3), GOLD, 'metal'), B((7, -19, -.3), (.6, 38, .6), '#8fd0f0', 'glow', glow=True), B((-4, 3, -.8), (4, 2, 1.6), '#ffffff', 'feathers'), B((-7, 5, -.6), (6, 2, 1.2), '#ffffff', 'feathers'), B((-4, -5, -.8), (4, 2, 1.6), '#ffffff', 'feathers'), B((-7, -7, -.6), (6, 2, 1.2), '#ffffff', 'feathers')])
relic('four_all', 'Four All', 'cannon', ['#fbf1dc', '#b8433a', GOLD], skill='New Balls, Please', cooldown=260,
      text='Fires a ball that has never learned to stop. It bounces to the next enemy, five times, and gets angrier each time.', lore='The practice machine. It has been serving since the founding.', model=[
    B((-3.5, -4, -3.5), (7, 9, 7), '#6b4a2c', 'wood'), B((-1.2, -10, 1), (2.4, 7, 2.4), '#6b4a2c', 'wood'), B((-4.5, 5, -4.5), (9, 12, 9), '#b8433a', 'metal'), B((-5, 8, -5), (10, 1.5, 10), GOLD, 'metal'), B((-5, 13, -5), (10, 1.5, 10), GOLD, 'metal'), B((-5.5, 17, -5.5), (11, 3, 11), GOLD, 'metal'), B((-3.5, 18.4, -3.5), (7, 3, 7), '#fbf1dc', 'cloth'), B((-3, 6, -10), (6, 6, 6), '#fbf1dc', 'cloth'), B((-3.4, 8.5, -10.4), (6.8, 1, 6.8), GOLD, 'metal'), B((4.5, 6, -1), (4, 2, 2), GOLD, 'metal'), B((7, 6, -1), (2, 5, 2), GOLD, 'metal')])

# --- creatures --------------------------------------------------------------------------------------------------------
def pair(name, x, make, **k):
    """The same part on both sides."""
    return [P(f'{name}_{n}', (s * x, *k.get('at', (0, 0))), make(s), rot=tuple(r * (s if i else 1) for i, r in enumerate(k.get('rot', (0, 0, 0)))), role=k.get('role'), parent=k.get('parent')) for s, n in ((1, 'l'), (-1, 'r'))]

mob('tally_heron', 'Tally Heron', hits=5, speed=.95, voice='bird', gesture='bite', box=(.9, 2.5), text='Counts your blows aloud. On the seventh it gives all seven back. Ring before seven.',
    body=[*pair('leg', 2, lambda s: [B((-.5, -14, -.5), (1, 14, 1), BRZ), B((-1.5, -14, -3), (3, 1, 4), BRZ)], at=(14, 0), role='leg'),
          P('body', (0, 14, 0), [B((-4, 0, -6), (8, 9, 13), MAR, 'feathers'), B((-2, 5, 7), (4, 3, 6), LIL, 'feathers')], role='body'),
          *pair('cover', 4, lambda s: [B((0 if s > 0 else -2, -10, -6), (2, 11, 16), '#7c4a3a', 'cloth'), B((-1 if s > 0 else 0, -9, -5), (1, 9, 14), PAPER, 'letters')], at=(23, 0), role='sway', rot=(0, 0, 6)),
          P('neck', (0, 22, -5), [B((-1, 0, -1), (2, 13, 2), MAR, 'feathers')], role='sway'),
          P('head', (0, 35, -5), [B((-2, 0, -4), (4, 4, 6), MAR, 'eyes'), B((-1, 1, -15), (2, 1, 11), BRZ), B((-1, 3, 2), (2, 2, 6), INK, 'feathers')], role='head'),
          P('jaw', (0, 35, -9), [B((-1, 0, -10), (2, 1, 10), BRZ2)], parent='head', role='jaw')],
    attacks=[atk('melee', windup=16, cooldown=34, range=3.5, arc=60, tell='TICK!', pose='bite'), atk('custom', windup=20, cooldown=140, range=9, hook='heron_leap', tell='CARRY ONE!', color=GOLD)],
    drops=[('ledger_quill', 1, 2, .7), ('bell_metal_scrap', 1, 3, .6)])

mob('chipped_cherub', 'Chipped Cherub', hits=4, speed=1.05, voice='stone', gesture='throw', box=(.9, 1.5), traits=['reforms'], text='Break it and the pieces join again. Ring a second time while it lies in pieces.',
    body=[P('body', (0, 7, 0), [B((-5, 0, -4), (10, 10, 8), MAR, 'stone'), B((-6, -2, -5), (12, 4, 10), '#ffffff', 'cloth'), B((-3, 3, -5), (6, 5, 1), MAR2, 'stone')], role='body'),
          P('head', (0, 18, 0), [B((-5, 0, -5), (10, 9, 9), MAR, 'face:angry'), B((-6, 7, -5), (12, 3, 11), GOLD, 'fur'), B((-6, 3, 1), (12, 5, 5), GOLD, 'fur')], role='head'),
          *pair('arm', 8, lambda s: [B((-2, -8, -2), (4, 8, 4), MAR, 'stone'), B((-1.5, -11, -2), (3, 2, 4), MAR2, 'stone')], at=(16, 0), role='bob', rot=(0, 0, 12)),
          *pair('leg', 3, lambda s: [B((-2, -7, -2), (4, 7, 5), MAR, 'stone')], at=(7, 0), role='leg'),
          P('wing_l', (8, 17, 4), [B((0, -4, 0), (9, 8, 1), '#ffffff', 'feathers'), B((9, -1, 0), (4, 5, 1), '#ffffff', 'feathers')], role='wing'),
          P('wing_r', (-8, 17, 4), [B((-6, -3, 0), (6, 6, 1), '#ffffff', 'feathers')], role='wing')],
    attacks=[atk('melee', windup=15, cooldown=30, range=2.6, tell='BONK!'), atk('shoot', windup=20, cooldown=90, range=14, look='marble_dust', speed=1.0, arc=True, tell='CHIP!')],
    drops=[('marble_dust', 1, 3, .8), ('bell_metal_scrap', 0, 2, .4)])

mob('halo', 'Halo', hits=3, speed=1.15, move='roll', voice='glass', gesture='charge', box=(.8, 2.2), traits=['immune:arrows'], text='Settles over another creature, and nothing touches that one, not even the bell. Hit the ring while it rolls.',
    body=[P('wheel', (0, 18, 0), [B((-2, round(sin(k * pi / 6) * 15) - 4, round(cos(k * pi / 6) * 15) - 4), (4, 8, 8), GLOW if k % 2 else '#fff6d8', 'glow', glow=True) for k in range(12)], role='spin')],
    attacks=[atk('charge', windup=20, cooldown=80, range=12, speed=1.3, length=14, tell='WHUMM!', color=GOLD), atk('custom', windup=10, cooldown=160, range=20, hook='settle', color=GOLD, pose='float')],
    drops=[('halo_wire', 1, 2, .8)])

NEEDLE = lambda s: [B((-1, -28, -1), (2, 29, 2), GOLD, 'metal')]
def mender(skin=MAR, dress=LIL):
    return [*[P(f'leg_{n}', (x * 3, 26, z * 2), NEEDLE(1), rot=(-z * 20, 0, x * 22), role='leg') for n, x, z in (('a', 1, -1), ('b', -1, -1), ('c', 1, 1), ('d', -1, 1))],
            P('body', (0, 25, 0), [B((-3, 0, -2), (6, 12, 4), dress, 'cloth'), B((-4, -3, -3), (8, 5, 6), dress, 'cloth'), B((-3, 10, -2.4), (6, 2, 5), '#ffffff', 'cloth')], role='body'),
            P('head', (0, 37, 0), [B((-3, 0, -3), (6, 7, 6), skin, 'face:old'), B((-3.4, 5, -2), (7, 3, 6), '#8a8494', 'fur'), B((-2, 7, 0), (4, 4, 4), '#8a8494', 'fur'), B((-5, 9, 1.5), (10, 1, 1), GOLD, 'metal')], role='head'),
            *pair('arm', 4, lambda s: [B((-1, -13, -1), (2, 13, 2), dress, 'cloth'), B((-.5, -22, -.5), (1, 10, 1), GOLD, 'glow', glow=True)], at=(36, 0), rot=(-50, 0, 8), role='arm')]
mob('gold_mender', 'Gold Mender', hits=4, speed=.9, voice='metal', gesture='grab', box=(1.3, 2.7), text='Sews your pale hearts shut, so that they need two rings. Hit her and the thread breaks.', body=mender(),
    attacks=[atk('melee', windup=14, cooldown=34, range=3.2, arc=50, tell='SNIP!'), atk('custom', windup=26, cooldown=150, range=11, hook='sew', tell='HOLD STILL', color=GOLD)],
    drops=[('gold_thread', 1, 3, .8), ('stillwool', 0, 1, .4)])

mob('faller', 'Faller', hits=6, hurts='heavy', speed=.6, move='float', mood='neutral', voice='stone', box=(1.1, 1.4), text='It does nothing, until a bell rings. Then it lands. Mind what is underneath.',
    body=[P('body', (0, 14, 0), [B((-4, -4, -6), (8, 6, 13), MAR, 'stone'), B((-4.5, -4.5, 4), (9, 6, 6), MAR2, 'cloth')], rot=(-18, 0, 0), role='bob'),
          P('head', (0, 12, -7), [B((-4, -3, -7), (8, 8, 7), MAR, 'face:none'), B((-4.4, 3, -6), (9, 3, 8), MAR2, 'stone')], role='head'),
          *pair('arm', 5, lambda s: [B((-1.5, 0, -1.5), (3, 13, 3), MAR, 'stone')], at=(14, -4), rot=(-28, 0, -34), role='sway'),
          *pair('leg', 2, lambda s: [B((-2, 0, -2), (4, 13, 4), MAR, 'stone')], at=(14, 8), rot=(38, 0, -10), role='sway')],
    attacks=[atk('slam', windup=30, cooldown=160, range=2.5, radius=3, rings=0, tell='STILL FALLING')], drops=[('marble_dust', 2, 4, .9), ('everwell_marble', 1, 3, .5)])

mob('banquet_hound', 'Banquet Hound', hits=4, speed=1.35, voice='dog', gesture='bite', box=(.8, 1.1), traits=['pack'], text='Runs to the nearest food and will not leave it. Throw bread. Fight something else.',
    body=[P('body', (0, 12, 0), [B((-3, -3, -9), (6, 8, 9), '#c8bccb', 'fur'), B((-2, 0, 0), (4, 5, 10), '#c8bccb', 'fur')], role='body'),
          P('head', (0, 17, -9), [B((-2.5, -1, -5), (5, 5, 5), '#c8bccb', 'eyes'), B((-1.5, -1, -12), (3, 3, 7), '#b4a6b9', 'fur'), B((-1, 1, -13), (2, 2, 1), INK), B((-4, -5, -3), (8, 5, 5), '#ffffff', 'spots'), B((-3, 2, -1), (1, 5, 2), '#a596aa', 'fur'), B((2, 2, -1), (1, 5, 2), '#a596aa', 'fur')], role='head'),
          P('jaw', (0, 16, -14), [B((-1, -1, -6), (2, 1, 7), '#a596aa')], parent='head', role='jaw'),
          P('tail', (0, 16, 9), [B((-.5, -8, 0), (1, 9, 1), '#b4a6b9', 'fur')], rot=(30, 0, 0), role='tail'),
          *[P(f'leg_{n}', (x * 2, 12, z), [B((-1, -12, -1), (2, 12, 2), '#b4a6b9', 'fur')], role='leg') for n, x, z in (('a', 1, -7), ('b', -1, -7), ('c', 1, 8), ('d', -1, 8))]],
    attacks=[atk('melee', windup=14, cooldown=24, range=2.4, tell='SNAP!', pose='bite'), atk('leap', windup=18, cooldown=90, range=7, radius=2, tell='SEATED!')], drops=[('bone', 1, 2, .5), ('damask_napkin', 1, 1, .7)])

mob('warder', 'Warder', hits=5, speed=.95, voice='person', gesture='charge', box=(.7, 2.1), traits=['guards'], text='Closes the road behind you. Break the lantern, or walk on.',
    body=person(skin='#2b2632', hair='#2b2632', top='#fbf7f0', legs=LIL, style='coat', hat=('hood', '#fbf7f0'), face='none', extra=[
        P('lantern', (7, 13, -4), [B((-3, -9, -3), (6, 7, 6), '#5b5560', 'metal'), B((-2, -8, -4), (4, 5, 1), GLOW, 'glow', glow=True), B((-1, -2, -1), (2, 2, 2), BRZ, 'metal')], role='sway')]),
    attacks=[atk('melee', windup=16, cooldown=36, range=2.8, tell='AFTER YOU'), atk('custom', windup=22, cooldown=200, range=14, hook='close_road', tell='ROAD CLOSED', color='#fbf7f0')],
    drops=[('stillwool', 1, 2, .7), ('road_seal', 1, 1, .04), ('bell_metal_scrap', 1, 2, .4)])

mob('strikeout', 'Strikeout', hits=5, speed=.8, voice='paper', gesture='grab', box=(2.2, .5), traits=['blanks', 'climbs', 'invisible_far'], text='A thick black bar. It lies down over a thing, and the thing is no longer on record.',
    body=[P('bar', (0, 2, 0), [B((-24, 0, -4), (48, 4, 8), INK, 'chalk'), B((-26, 1, -3), (3, 2, 5), '#3a3340', 'chalk'), B((23, 1, -2), (4, 2, 4), '#3a3340', 'chalk')], role='body'),
          P('mark', (10, 6, 0), [B((-7, 0, -5), (14, 1, 1), RED, 'chalk'), B((-1, 0, -5), (1, 1, 10), RED, 'chalk')], role='bob')],
    attacks=[atk('lines', windup=20, cooldown=70, range=8, count=1, length=10, width=3, tell='STRUCK', color=INK), atk('dark', windup=20, cooldown=180, range=6, ticks=60, tell='N/A', color=INK)],
    drops=[('ink_sac', 1, 3, .8), ('minecraft:paper', 1, 3, .5)])

mob('still_lamb', 'Still Lamb', quad('#fbf7f0', '#e8d6c4', length=11, height=9, leg=5, head='goat', tail='#fbf7f0'), hits=2, mood='shy', speed=.8, voice='sheep', drops=[('stillwool', 1, 2, 1)], text='Has been a lamb for 600 years, and is not tired of it.')
mob('long_dove', 'Long Dove', bird('#fbfaf6', '#ffffff', size=5, beak='#e8a58a'), hits=1, mood='shy', move='fly', voice='bird', drops=[('feather', 1, 2, .8)], text='Circles, and never lands.')
mob('fountain_carp', 'Fountain Carp', fish('#e8a050', '#fbf0dc', length=16), hits=4, mood='calm', move='swim', voice='water', text='Six hundred years old. Remembers every coin.')
mob('same_bee', 'Same Bee', hits=1, mood='neutral', move='fly', voice='insect', box=(.5, .5), text='Has visited one flower since the founding.', drops=[('honeycomb', 0, 1, .4)],
    body=[P('body', (0, 6, 0), [B((-3, -3, -4), (6, 6, 8), GOLD, 'stripes'), B((-2, -2, -5), (4, 4, 1), INK, 'eyes')], role='bob'), P('wing_l', (2, 9, 0), [B((0, 0, -2), (6, 1, 4), SKYB, 'glass')], role='wing'), P('wing_r', (-2, 9, 0), [B((-6, 0, -2), (6, 1, 4), SKYB, 'glass')], role='wing')])
mob('banquet_guest', 'Banquet Guest', person(skin='#d8cdd8', hair=LIL2, top='#e9c7b8', legs=LIL, style='dress', hair_style='bun', face='sleepy', extra=[P('plate', (0, 14, -5), [B((-4, 0, -3), (8, 1, 6), '#ffffff', 'metal')], role='sway')]), hits=2, hurts='light', speed=.85, voice='person', traits=['reforms'],
    attacks=[atk('melee', windup=16, cooldown=36, range=2.6, tell='MORE PIE?')], drops=[('damask_napkin', 1, 1, .3)], text='Stands up again and again, until somebody clinks a glass.')
mob('prudence_afoot', 'Prudence Arkwright', person(skin='#e4c5a9', hair='#e9e6e2', top='#6f6a86', legs='#4a4658', style='dress', hair_style='bun', age='old', extra=[P('cracks', (0, 14, -3), [B((-3, 0, -1), (1, 8, 1), GLOW, 'glow', glow=True), B((1, -6, -2), (1, 9, 1), GLOW, 'glow', glow=True)])]),
    hits=8, mood='calm', speed=.55, voice='person', text='Out of the frame. Do not ring near her.')

SING = [P('mouth', (0, 24, -4.4), [B((-1.5, 1, 0), (3, 3, .6), INK)], parent='head', role='jaw')]
mob('chorister', 'Chorister', person(skin='#e8cdb8', hair='#e9d9a8', top='#fbf7f0', legs=GOLD, style='robe', hair_style='short', extra=[P('sheet', (0, 17, -5), [B((-4, 0, -1), (8, 6, 1), PAPER, 'letters')], rot=(-20, 0, 0), role='sway')]), hits=2, mood='calm', move='still', voice='person', text='Has been holding one note since the founding. It is a good note.')
mob('luncher', 'Lunch Guest', person(skin='#d9bfae', hair=LIL2, top=APR, legs=LIL, style='dress', hat='straw', hair_style='bun', face='sleepy', extra=[P('fork', (8, 13, -4), [B((-.5, -1, -7), (1, 1, 9), BRZ3, 'metal'), B((-1, -1, -9), (2, 1, 2), APR)], role='arm')]), hits=2, mood='calm', move='still', voice='person', text='"More pie?" says one. "I could not possibly," says the other. That was four hundred years ago, and also just now.')
mob('waver', 'Somebody Leaving', person(skin='#c98f6a', hair='#5b4636', top='#7fae78', legs='#3a3242', style='coat', hat='brim', extra=[P('case', (-8, 12, 0), [B((-2, -9, -4), (3, 6, 9), '#7c5a38', 'wood'), B((-1, -3, -1), (1, 2, 2), BRZ, 'metal')], role='arm')]), hits=2, mood='calm', move='still', voice='person', text='Has been leaving since a quarter past the founding. It would be rude to go first.')
mob('sweeper', 'Sweeper', person(skin='#b97d58', hair='#e9e6e2', top=LIL, legs='#3a3242', style='apron', hat='cap', age='old', extra=[P('broom', (7, 12, -5), [B((-.7, -10, -.7), (1.4, 24, 1.4), '#c9a26a', 'wood'), B((-3, -13, -2), (6, 4, 4), '#d8b46a', 'cloth')], rot=(-18, 0, 0), role='arm')]), hits=2, mood='calm', move='still', voice='person', text='One leaf left. It has not come down yet.')
mob('sitter', 'Somebody Posing', person(skin='#eac7a8', hair='#8a5a3a', top='#f3ecdd', legs=LIL2, style='dress', hair_style='long', face='sleepy'), hits=2, mood='calm', move='still', voice='person', text='Do not blink. It is nearly done.')
mob('photographer', 'Photographer', person(skin='#8a5a3c', hair='#2a2326', top=RED, legs='#3a3242', style='coat', extra=[P('camera', (0, 18, -11), [B((-4, -4, -4), (8, 8, 7), '#4a3a30', 'wood'), B((-2, -2, -7), (4, 4, 3), BRZ, 'metal'), B((-1, -1, -7.4), (2, 2, 1), SKYB, 'glass'), B((-.6, -18, -1), (1.2, 14, 1.2), '#7c5a38', 'wood'), B((-4, -18, 1), (1.2, 14, 1.2), '#7c5a38', 'wood'), B((3, -18, 1), (1.2, 14, 1.2), '#7c5a38', 'wood')])]), hits=2, mood='calm', move='still', voice='person', text='One more, for safety. That was the first one.')

mob('topiary_lion', 'Topiary Lion', hits=6, hurts='heavy', speed=1.2, voice='beast', gesture='charge', box=(1.5, 1.7), traits=['ambush', 'reforms', 'weak:fire'], text='Somebody clipped a lion out of a hedge, very well. Cut it down and it grows back. Ring a second time while it is a heap of leaves.',
    body=[P('body', (0, 13, 0), [B((-6, -4, -10), (12, 11, 20), '#6f9f68', 'fur'), B((-5, 6, -8), (10, 2, 15), '#8fbf84', 'fur')], role='body'),
          P('mane', (0, 18, -10), [B((-9, -8, -4), (18, 17, 6), '#4f7f54', 'fur'), B((-7, 9, -3), (14, 2, 4), '#6f9f68', 'fur'), B((3, 3, -5), (3, 3, 2), '#f6c2b8', 'fur'), B((-7, -5, -5), (3, 3, 2), '#fffdf6', 'fur')], role='sway'),
          P('head', (0, 18, -13), [B((-5, -4, -6), (10, 9, 7), '#7fae78', 'face:angry'), B((-3, -4, -9), (6, 4, 4), '#8fbf84', 'fur')], role='head'), P('jaw', (0, 14, -14), [B((-3, -2, -7), (6, 2, 7), '#5f8f62', 'fur'), B((-2, 0, -7), (1, 2, 1), MAR), B((1, 0, -7), (1, 2, 1), MAR)], parent='head', role='jaw'),
          P('tail', (0, 18, 10), [B((-1, -1, 0), (2, 2, 11), '#6f9f68', 'fur'), B((-2, -2, 10), (4, 4, 4), '#4f7f54', 'fur')], rot=(24, 0, 0), role='tail'),
          *[P(f'leg_{n}', (x * 4, 10, z), [B((-2, -10, -2), (4, 10, 4), '#5f8f62', 'fur'), B((-2.5, -10, -3.5), (5, 2, 5), '#7fae78', 'fur')], role='leg') for n, x, z in (('a', 1, -7), ('b', -1, -7), ('c', 1, 8), ('d', -1, 8))]],
    attacks=[atk('melee', windup=16, cooldown=34, range=3, arc=110, tell='SNIP!', pose='bite'), atk('leap', windup=20, cooldown=90, range=11, radius=3, tell='RUSTLE!'), atk('cone', windup=22, cooldown=150, range=7, angle=70, tell='ROARRR (leaves)', color='#7fae78')],
    drops=[('stick', 1, 3, .7), ('clipped_hedge', 1, 3, .7), ('gold_thread', 0, 1, .4)])

mob('gilder', 'Gilder', hits=5, speed=.85, voice='person', gesture='throw', box=(.9, 2.1), traits=['flees'], text='Paints gold over whatever cracks, friends included. A gilded friend takes less. Get rid of the one with the brush first.',
    body=person(skin='#8d8a8c', hair=GOLD, top='#e9dfc8', legs='#8d8a8c', style='apron', hat=('cap', GOLD), face='none', extra=[P('brush', (7, 12, -3), [B((-1, -14, -1), (2, 26, 2), '#a9825a', 'wood'), B((-4, -22, -2), (8, 8, 4), GOLD, 'fur')], rot=(-30, 0, 0), role='arm'), P('pot', (-8, 7, 0), [B((-3, -6, -3), (6, 6, 6), '#5b5560', 'metal'), B((-2.5, 0, -2.5), (5, 1, 5), GOLD, 'glow', glow=True)], role='sway')]),
    attacks=[atk('custom', windup=22, cooldown=130, range=14, hook='gild', tell='ONE MORE COAT', color=GOLD), atk('shoot', windup=18, cooldown=60, range=14, look='gold_nugget', count=3, spread=26, speed=1, tell='SPLAT!', color=GOLD), atk('melee', windup=16, cooldown=40, range=3, tell='SLAP!')],
    drops=[('gold_nugget', 2, 6, .9), ('gold_thread', 0, 2, .5), ('gilt_street', 1, 3, .4)])

# the ball game. The ball is the only thing in the city that has never been told to stop
mob('fives_ball', 'The Ball', hits=9, mood='calm', move='still', size=1.1, voice='metal', box=(1.2, 1.2), text='Leather, gold thread, and four hundred years of spit.',
    body=[P('ball', (0, 8, 0), [B((-6, -6, -6), (12, 12, 12), '#fbf1dc', 'cloth'), B((-7, -4, -4), (14, 8, 8), GOLD, 'metal'), B((-4, -7, -4), (8, 14, 8), GOLD, 'metal'), B((-4, -4, -7), (8, 8, 14), GOLD, 'metal'), B((-7.4, -1, -1), (15, 2, 2), GLOW, 'glow', glow=True), B((-1, -7.4, -1), (2, 15, 2), GLOW, 'glow', glow=True), B((-1, -1, -7.4), (2, 2, 15), GLOW, 'glow', glow=True)], role='spin')])
SHIRT = '#b8433a'
mob('fives_nipper', 'Small Obed', person('#e0b090', '#a9703a', SHIRT, MAR, 'uniform', hat='cap', age='child'), hits=9, mood='calm', speed=1.25, voice='person', text='Right wing. Has been eight for as long as anybody can remember, himself included. Bites.')
mob('fives_aunt', 'Aunt Mercy', person('#c98f6a', '#e9e6e2', SHIRT, MAR, 'dress', hair_style='bun', age='old', extra=[P('pin', (8, 12, -4), [B((-1.5, -1.5, -8), (3, 3, 12), '#c9a26a', 'wood'), B((-.5, -.5, -11), (1, 1, 18), '#7c5a38', 'wood')], role='arm')]), hits=9, mood='calm', speed=1.05, voice='person', text='Middle. Plays with a rolling pin. There is nothing in the rules about a rolling pin.')
mob('fives_wall', 'Uncle Wall', person('#d8b094', '#5b4636', SHIRT, MAR, 'apron', hair_style='beard'), hits=9, mood='calm', size=1.35, speed=.95, voice='person', text='Keeper. Nobody remembers his name. Nobody has had to.')

# --- minibosses -------------------------------------------------------------------------------------------------------
miniboss('host', 'The Host', tip='His guests stand up again until a bell rings. When CLINK ME shows above him, hit him within 3 seconds: his glass rings like a bell, and all your hits land.', title='One toast, 600 years', music='miniboss', size=1.5, voice='person', arena=14, gesture='throw',
    body=person(skin='#e0c3b4', hair='#f4efe8', top='#7a2f45', legs=INK, style='robe', hat='crown', hair_style='beard', extra=[P('glass', (9, 25, -3), [B((-1, 0, -1), (2, 5, 2), SKYB, 'glass'), B((-3, 5, -3), (6, 7, 6), APR, 'glass', glow=True)], role='bob')]),
    phases=[phase(1, [atk('custom', windup=20, cooldown=170, range=16, hook='toast', tell='TO US!', color=GOLD), atk('summon', windup=24, cooldown=260, range=16, mob='banquet_guest', count=1, tell='SIT, SIT!'), atk('melee', windup=18, cooldown=40, range=3.6, arc=120, tell='CARVE!')]),
            phase(.45, [atk('custom', windup=20, cooldown=150, range=16, hook='toast', tell='TO US ALL!', color=GOLD), atk('charge', windup=24, cooldown=100, range=12, tell='SECONDS!'), atk('rain', windup=26, cooldown=140, range=14, count=7, radius=9, look='founders_pie', tell='DESSERT!'), atk('melee', windup=16, cooldown=36, range=3.6, arc=120, tell='CARVE!')], say='"I had a point. I was coming to it."')],
    start='"Friends! I shall be brief."', end='"...and to absent friends." He drinks. "Oh. It is off."', drops=[('damask_napkin', 2, 4, 1), ('founders_pie', 1, 2, 1), ('bell_metal', 3, 5, 1), ('midwifes_watch', 1, 1, .3), ('absent_friends', 1, 1, .12)], first=[('absent_friends', 1)],
    encore=[atk('rain', windup=24, cooldown=120, range=16, count=16, radius=12, look='cake', tell='AND ANOTHER THING!', color=GOLD), atk('push', windup=24, cooldown=150, range=9, radius=9, tell='SPEECH! SPEECH!', color=GOLD)])

miniboss('strake', 'Auditor-General Obedience Strake', tip='When REFUSED shows, get 11 steps away, or her stamp stops your bell for 4 seconds. Later she charges: stand before a wall, step aside, and she gets stuck.', music='miniboss', title='Form 1, in triplicate', size=1.25, voice='person', arena=16, gesture='charge', hits=48, box=(2.6, 3),
    body=[*[P(f'leg_{n}', (x * 15, 10, z * 7), [B((-2, -10, -2), (4, 10, 4), '#54371f', 'wood')], role='leg') for n, x, z in (('a', 1, -1), ('b', -1, -1), ('c', 1, 1), ('d', -1, 1))],
          P('desk', (0, 10, 0), [B((-19, 0, -10), (38, 12, 20), '#8a6544', 'wood'), B((-21, 12, -12), (42, 2, 24), '#6b4a2c', 'wood'), *[B((x, y, -11), (10, 4, 1), '#c9a26a', 'wood') for x in (-17, -5, 7) for y in (1, 7)], B((-18, 14, -8), (9, 5, 10), PAPER, 'letters'), B((9, 14, -6), (8, 3, 9), PAPER, 'letters'), B((13, 17, -3), (2, 5, 2), INK)], role='body'),
          P('torso', (0, 24, 5), [B((-5, 0, -3), (10, 15, 6), '#fbf7f0', 'cloth'), B((-1, 1, -4), (2, 13, 1), BRZ, 'metal'), B((-7, 11, -4), (14, 4, 8), '#efe6d6', 'cloth')]),
          P('head', (0, 39, 5), [B((-4, 0, -4), (8, 9, 8), '#dcbfa6', 'face:old'), B((-4.5, 6, -4), (9, 4, 9), '#5b5560', 'fur'), B((-3, 9, -1), (6, 6, 5), '#5b5560', 'fur')], role='head'),
          P('stamp', (8, 36, 3), [B((-2, -4, -14), (4, 4, 15), '#fbf7f0', 'cloth'), B((-2, -14, -17), (4, 14, 4), '#6b4a2c', 'wood'), B((-6, -18, -21), (12, 5, 12), RED, 'letters')], role='arm'),
          P('pen', (-8, 36, 3), [B((-2, -12, -2), (4, 12, 4), '#fbf7f0', 'cloth'), B((-1, -16, -2), (1, 6, 1), INK)], role='arm')],
    phases=[phase(1, [atk('custom', windup=26, cooldown=150, range=18, hook='stamp', tell='REFUSED', color=RED), atk('slam', windup=26, cooldown=80, range=5, radius=5, tell='THUD!', color=RED), atk('shoot', windup=18, cooldown=60, range=18, look='paper', count=5, spread=40, speed=1.1, tell='COPIES!')]),
            phase(.5, [atk('custom', windup=22, cooldown=130, range=18, hook='stamp', tell='REFUSED AGAIN', color=RED), atk('charge', windup=26, cooldown=90, range=14, length=16, tell='URGENT!'), atk('summon', windup=24, cooldown=300, range=18, mob='warder', count=1, tell='NEXT!'), atk('lines', windup=24, cooldown=90, range=14, count=5, length=16, width=2, tell='MARGINS!')], traits=['stuck_after_charge'], say='"You have used the wrong ink."')],
    start='"Do you have an appointment? No. Then you are early, or late, and both are a form."', end='"I see. And where do I sign for that?"', drops=[('ledger_quill', 2, 4, 1), ('road_seal', 1, 1, .5), ('bell_metal', 3, 5, 1), ('halo_wire', 1, 3, .7)],
    encore=[atk('rain', windup=24, cooldown=110, range=18, count=18, radius=12, look='audit_drawer', tell='FILE IT!', color=RED), atk('safe', windup=70, cooldown=320, range=30, gaps=2, radius=16, tell='SIGN HERE', color=RED)])

miniboss('clapper', 'The Loose Clapper', tip='When it creaks it swings at you: step aside. Every swing ends with a ring, and your waiting hits land on it. So do your pale hearts within 9 steps, so eat first.', music='miniboss', title='Four tons, on a chain', size=1.5, voice='metal', arena=18, hits=46, move='float', gesture='charge', box=(1.8, 3.4), traits=['stuck_after_charge'],
    body=[P('chain', (0, 58, 0), [*[B((-2 if k % 2 else -1, -6 * k - 6, -1 if k % 2 else -2), (4 if k % 2 else 2, 7, 2 if k % 2 else 4), '#5b5560', 'metal') for k in range(5)], B((-2, -44, -2), (4, 14, 4), BRZ2, 'metal'), B((-8, -56, -8), (16, 14, 16), BRZ, 'metal'), B((-6, -58, -6), (12, 18, 12), BRZ3, 'metal'), B((-9, -51, -9), (18, 3, 18), GOLD, 'glow', glow=True)], role='sway')],
    phases=[phase(1, [atk('custom', windup=28, cooldown=90, range=18, hook='swing', tell='CREEEAK', color=BRZ3), atk('slam', windup=26, cooldown=110, range=6, radius=6, rings=1, tell='DONG')]),
            phase(.5, [atk('custom', windup=24, cooldown=60, range=20, hook='swing', tell='CREEEAK', color=BRZ3), atk('slam', windup=24, cooldown=90, range=7, radius=7, rings=2, tell='DONG DONG')], say='The chain is getting longer.')],
    start='Something very heavy has not finished swinging.', end='It hangs straight down for the first time in 45 years.', drops=[('bell_metal', 5, 8, 1), ('hanging_stone', 4, 8, 1), ('felt_clapper', 1, 1, .5)],
    encore=[atk('slam', windup=26, cooldown=140, range=14, radius=12, rings=3, tell='D O N G', color=BRZ3), atk('blink', windup=16, cooldown=120, range=20, behind=True, tell='...tick')])

miniboss('seamstress', 'The Seamstress of Bell Street', tip='HOLD STILL sews your pale hearts shut, and they need two rings. Hit her and the thread snaps.', music='miniboss', title='Every seam is a leg', size=1.3, voice='metal', arena=14, hits=46, speed=.8, gesture='grab', box=(2.6, 3.8),
    body=[*[P(f'leg_{k}', (x * 11, 26, z * 9), [B((-1, 0, -1), (2, 14, 2), GOLD, 'metal'), B((-1.5, -28, -1.5), (3, 30, 3), GOLD, 'metal')], rot=(-z * 16, 0, x * 26), role='leg') for k, (x, z) in enumerate([(1, -1), (-1, -1), (1, 0), (-1, 0), (1, 1), (-1, 1)])],
          P('house', (0, 24, 0), [B((-12, 0, -11), (24, 18, 22), APR, 'stone'), B((-14, 18, -13), (28, 4, 26), LIL, 'stone'), B((-10, 22, -9), (20, 4, 18), LIL, 'stone'), B((-3, 0, -12), (6, 11, 1), '#6b4a2c', 'wood'), B((-10, 6, -12), (5, 6, 1), GLOW, 'glow', glow=True), B((5, 6, -12), (5, 6, 1), GLOW, 'glow', glow=True), B((-12.4, 2, -8), (1, 14, 1), GOLD, 'glow', glow=True), B((12, 4, 2), (1, 13, 1), GOLD, 'glow', glow=True), B((-1, 12, -12), (1, 6, 1), GOLD, 'glow', glow=True)], role='body'),
          P('torso', (0, 48, 0), [B((-4, 0, -3), (8, 14, 6), LIL2, 'cloth'), B((-4, 11, -3.4), (8, 3, 7), '#ffffff', 'cloth')], role='sway'),
          P('head', (0, 62, 0), [B((-4, 0, -4), (8, 8, 8), MAR, 'face:old'), B((-4.5, 5, -3), (9, 5, 8), '#8a8494', 'fur'), B((-7, 10, 0), (14, 1, 1), GOLD, 'metal')], role='head', parent='torso'),
          *pair('arm', 5, lambda s: [B((-1.5, -16, -1.5), (3, 16, 3), LIL2, 'cloth'), B((-.5, -32, -.5), (1, 17, 1), GOLD, 'glow', glow=True)], at=(60, 0), rot=(-55, 0, 10), role='arm', parent='torso')],
    phases=[phase(1, [atk('custom', windup=26, cooldown=130, range=14, hook='sew', tell='HOLD STILL', color=GOLD), atk('lines', windup=24, cooldown=70, range=13, count=4, length=14, width=2, tell='RUNNING STITCH', color=GOLD), atk('melee', windup=18, cooldown=44, range=4.5, arc=140, tell='SNIP!')]),
            phase(.45, [atk('pull', windup=26, cooldown=130, range=13, radius=13, tell='GATHER!', color=GOLD), atk('custom', windup=22, cooldown=110, range=14, hook='sew', tell='AND STILL', color=GOLD), atk('slam', windup=26, cooldown=80, range=6, radius=6, rings=1, tell='PIN!'), atk('summon', windup=20, cooldown=320, range=14, mob='gold_mender', count=1)], say='"It was only a small crack. I only meant to do the one."')],
    start='"Do wipe your feet. I am the floor."', end='"Leave it open, then. Let some air in."', drops=[('gold_thread', 5, 9, 1), ('gold_seam', 4, 8, 1), ('held_breath', 1, 1, .3), ('bell_metal', 2, 4, 1), ('running_stitch', 1, 1, .12)], first=[('running_stitch', 1)],
    encore=[atk('lines', windup=22, cooldown=110, range=16, count=9, length=18, width=1, tell='BACKSTITCH', color=GOLD), atk('beam', windup=26, cooldown=170, range=16, length=16, sweep=150, ticks=50, tell='SEW THE ROOM', color=GOLD)])

FAN = [P(f'fan_{k}', (0, 14, 6), [B((-1, 0, 0), (2, 26, 1), '#5f8f82', 'feathers'), B((-3, 24, 0), (6, 9, 1), '#8fb8b0', 'feathers'), B((-2, 26, -1), (4, 5, 1), GOLD, 'glow', glow=True), B((-1, 27, -2), (2, 3, 1), BLUE, 'eyes')], rot=(12, 0, -72 + 18 * k), role='sway') for k in range(9)]
miniboss('peacock', 'The Peacock', tip='Hit it from behind, its front is armoured. Hit it at least six times before you ring your handbell: then it faints and takes more harm.', music='miniboss', title='Has not felt a thing', size=1.35, voice='bird', arena=14, hits=44, speed=1.1, gesture='bite', box=(1.4, 2.4), traits=['front_armour'],
    body=[*FAN, P('body', (0, 12, 0), [B((-5, -3, -7), (10, 9, 14), SKYB, 'feathers'), B((-4, -4, -9), (8, 9, 4), BLUE, 'feathers')], role='body'), P('neck', (0, 18, -7), [B((-2, 0, -2), (4, 12, 4), BLUE, 'feathers')], role='sway'),
          P('head', (0, 30, -7), [B((-2.5, 0, -4), (5, 5, 6), BLUE, 'eyes'), B((-1, 1, -8), (2, 2, 4), GOLD), *[B((x, 5, 0), (1, 5, 1), GOLD) for x in (-2, 0, 2)]], role='head'), *pair('leg', 3, lambda s: [B((-1, -10, -1), (2, 10, 2), BRZ), B((-2, -10, -4), (4, 1, 5), BRZ)], at=(10, 0), role='leg')],
    phases=[phase(1, [atk('melee', windup=15, cooldown=32, range=3, tell='PECK!'), atk('cone', windup=24, cooldown=90, range=8, angle=80, tell='ADMIRE!', color=BLUE), atk('charge', windup=20, cooldown=100, range=12, tell='SHOO!')]),
            phase(.5, [atk('shoot', windup=20, cooldown=70, range=16, look='feather', count=9, spread=120, speed=.9, tell='ADMIRE! ME!'), atk('leap', windup=22, cooldown=80, range=10, radius=4, tell='SHOO!'), atk('melee', windup=14, cooldown=30, range=3, tell='PECK!')], say='Every eye on its tail is a blow it has not felt yet.')],
    start='It looks at you with nine eyes, and then with the other two.', end='It has just felt all of it.', drops=[('feather', 3, 8, 1), ('halo_wire', 2, 4, 1), ('bell_metal', 2, 4, 1), ('gold_thread', 1, 3, .7), ('midwifes_watch', 1, 1, .15)],
    encore=[atk('beam', windup=26, cooldown=150, range=18, length=18, sweep=200, ticks=60, tell='LOOK AT ME', color=BLUE), atk('dark', windup=20, cooldown=220, range=14, ticks=70, tell='DO NOT LOOK', color=BLUE)])

# --- bosses -----------------------------------------------------------------------------------------------------------
def gilt(part, at, first, last, grey): return [P(f'{part}_gilt', at, first, parent=part, role='extra:gilt1'), P(f'{part}_leaf', at, last, parent=part, role='extra:gilt2'), P(f'{part}_grey', at, [B(o, z, '#4a4658', 'stone') for o, z in grey], parent=part, role='extra:grey')]
BELL = [B((-w / 2, y, -w / 2), (w, h, w), c, 'metal') for y, h, w, c in ((0, 3, 30, BRZ3), (3, 5, 27, BRZ), (8, 6, 24, BRZ), (14, 5, 21, BRZ2), (19, 4, 16, BRZ), (23, 3, 8, BRZ2))]
boss('bellkeeper', 'Thankful Rudd', tip='Hit him until ENOUGH! shows, then hold your handbell and right click within 12 steps: all your hits land, and the floor falls one storey. When he slides, stand before a wall and step aside: he gets stuck.', title='The Bellkeeper', hits=150, hurts='heavy', speed=.85, size=2.5, arena=40, voice='person', gesture='charge', mercy=True, box=(3, 4.2), music='boss_false_heaven', first=[('held_breath', 2), ('knell', 1)],
    body=[*pair('leg', 5, lambda s: [B((-3.5, -12, -3.5), (7, 12, 7), '#4a4658', 'cloth'), B((-4, -12, -5), (8, 4, 9), '#3a2a20')], at=(12, 2), role='leg'),
          P('body', (0, 12, 2), [B((-9, 0, -5), (18, 14, 11), '#7d6a58', 'cloth'), B((-9.5, 2, -5.5), (19, 3, 12), '#54371f')], rot=(-34, 0, 0), role='body'),
          P('bell', (0, 20, 6), BELL, rot=(-22, 0, 0), role='sway'),
          *gilt('bell', (0, 20, 6), [B((-15.6, -.4, -15.6), (31.2, 2.6, 31.2), GOLD, 'metal'), B((-14, 4.5, -14), (28, 1.6, 28), GOLD, 'metal')], [B((-12.5, 11, -12.5), (25, 2, 25), GOLD, 'metal'), B((-8.5, 19.5, -8.5), (17, 1.4, 17), GOLD, 'metal'), B((-4.5, 24, -4.5), (9, 2.6, 9), GOLD, 'metal')],
                [((-9, 3, -14), (1, 6, 1)), ((-8, 8, -13), (1, 5, 1)), ((-7, 12, -12.6), (1, 4, 1)), ((-3, 0, -15.6), (1, 5, 1)), ((13.2, 2, -4), (1, 7, 1)), ((13.2, 3, 5), (1, 5, 1)), ((-14, 3, 2), (1, 8, 1)), ((6, 6, -13), (1, 7, 1))]),
          P('head', (0, 21, -10), [B((-5, -5, -8), (10, 10, 9), '#cf9f7c', 'face:old'), B((-5.5, 3, -7), (11, 4, 9), '#8a8494', 'fur'), B((-5, -9, -9), (10, 6, 4), '#a9a2b0', 'fur')], role='head'),
          *pair('arm', 11, lambda s: [B((-3, -17, -3), (6, 17, 6), '#7d6a58', 'cloth'), B((-3.5, -22, -3.5), (7, 6, 7), '#cf9f7c', 'skin')], at=(24, -5), rot=(-14, 0, 6), role='arm'),
          P('rope', (13, 8, -7), [B((-1, -7, -1), (2, 14, 2), '#c9a26a', 'cloth'), B((-3, -8, -3), (6, 2, 6), '#c9a26a', 'cloth')], role='sway')],
    phases=[phase(1, [atk('slam', windup=30, cooldown=80, range=9, radius=9, rings=1, power=.8, tell='ROPE! JUMP!', color=BRZ3), atk('charge', windup=30, cooldown=110, range=16, length=16, speed=1.1, tell='SCRAAAPE', color=BRZ), atk('melee', windup=20, cooldown=46, range=4, arc=110, tell='HEAVE!')], traits=['stuck_after_charge']),
            phase(.7, [atk('custom', windup=20, cooldown=130, range=18, hook='pluck', tell='CATCH!', color=LIL), atk('charge', windup=28, cooldown=100, range=16, length=16, speed=1.2, tell='SCRAAAPE', color=BRZ), atk('slam', windup=28, cooldown=90, range=9, radius=9, rings=1, power=.8, tell='ROPE! JUMP!', color=BRZ3), atk('melee', windup=18, cooldown=44, range=4, arc=110, tell='HEAVE!')], traits=['stuck_after_charge'], say='"They stay up, look. Everything stays up. Leave it."'),
            phase(.34, [atk('custom', windup=26, cooldown=100, range=5, hook='toll', tell='HMMMMM', color='#ffffff', power=1.1), atk('custom', windup=20, cooldown=170, range=18, hook='pluck', tell='CATCH!', color=LIL), atk('leap', windup=28, cooldown=110, range=13, radius=5, tell='DOWN WE GO!', color=BRZ)], traits=['back_weak'], say='He sets the bell down gently, and takes the clapper in both hands.')],
    start='"My wife is two streets from here. Please put that away."', end='He sits down on the bell. "She asked me last week. I told her I hadn\'t heard."',
    drops=[('bell_metal', 6, 10, 1), ('hanging_stone', 4, 8, 1), ('gold_thread', 2, 4, .6), ('knell', 1, 1, .12)],
    encore=[atk('custom', windup=28, cooldown=240, range=24, hook='peal', tell='ALL THE BELLS', color=BRZ3), atk('rain', windup=24, cooldown=110, range=20, count=14, radius=11, look='hanging_stone', tell='LET GO!', color=LIL)])

def finger(n, x, z, rot, s=1.0):
    """Knuckle up, then down to the ground on the tip."""
    a, b = round(13 * s), round(22 * s)
    return [P(f'{n}_a', (x, 23, z), [B((-3, -3, -a), (6, 6, a + 2), PALM, 'skin'), B((-3.4, -1, -a - 2), (7, 5, 4), '#dccbb8', 'skin'), B((-3.5, -3.5, -a * .55), (7, 7, 3), GOLD, 'metal'), B((-1.5, 3.4, -a * .55 + .5), (3, 1.6, 2), GLOW, 'glow', glow=True)], rot=(24, rot, 0), role='sway'),
            P(f'{n}_b', (x - round(sin(radians(rot)) * a), 27, z - round(cos(radians(rot)) * a)), [B((-2.6, -b + 1, -2.6), (5, b, 5), PALM, 'skin'), B((-2.8, -b + 6, -2.8), (6, 2, 6), '#dccbb8', 'skin'), B((-2, -b + 1, -3.3), (4, 6, 1), NAIL, 'plain'), B((-2, -b, -3.5), (4, 1, 2), '#5b4632', 'plain')], rot=(-9, rot, 0), role='leg')]
boss('hand_of_renewal', 'The Hand of Renewal', tip='Three bronze clamps hang above bronze circles on the ground. Lure the Hand onto a circle and use your handbell: the clamp falls on it. When CLEARING shows, run into a gap.', title='It has come to clear a bed', hits=165, hurts='heavy', speed=.75, size=5, arena=26, voice='stone', gesture='grab', mercy=True, box=(9, 7.6), point=False, music='boss_false_heaven', first=[('held_breath', 2), ('high_five', 1)],
    body=[P('palm', (0, 22, 2), [B((-14, -4, -10), (28, 8, 24), PALM, 'skin'), B((-12, 4, -8), (24, 2, 20), '#efe4d4', 'skin'), B((-15, -3, -4), (2, 6, 14), '#dccbb8', 'skin'), *[B((x, 6, z), (2, 3, 2), c, 'fur') for x, z, c in ((-8, -2, '#7fae78'), (-3, 6, '#93c58a'), (5, 1, '#7fae78'), (9, 8, '#a3c98f'), (0, -5, '#93c58a'))], B((-3, 9, 6), (2, 2, 2), '#f6c2b8', 'fur'), B((9, 9, 8), (2, 2, 2), '#fffdf6', 'fur')], role='body'),
          P('wrist', (0, 22, 15), [B((-9, -4, 0), (18, 9, 14), PALM, 'skin'), B((-10, -5, 10), (20, 11, 3), BRZ, 'metal'), B((-8, -3, 14), (16, 7, 10), '#f6efe2', 'skin'), B((-6, -2, 24), (12, 5, 8), '#fff8ea', 'glow', glow=True)], role='sway'),
          *gilt('palm', (0, 22, 2), [B((-14.4, 2.6, -10.4), (28.8, 1.8, 24.8), GOLD, 'metal'), *[B((x, 5.4, z), (w, 1, d), GOLD, 'metal') for x, z, w, d in ((-11, -6, 9, 1), (-3, -6, 1, 7), (-3, 0, 8, 1), (4, 0, 1, 9), (4, 8, 7, 1), (-9, 3, 1, 8), (-9, 3, 6, 1))]], [B((-14.4, -3.6, -10.4), (28.8, 2, 24.8), GOLD, 'metal')], [((x, 5.3, z), (w, 1, d)) for x, z, w, d in ((-11, -6, 9, 1), (-3, -6, 1, 7), (-3, 0, 8, 1), (4, 0, 1, 9), (4, 8, 7, 1), (-9, 3, 1, 8))]),
          P('cuff', (0, 22, 15), [B((-10.8, -5.8, 8), (21.6, 12.6, 7), GOLD, 'metal'), *[B((x, 6.4, 10), (3, 2, 2), GLOW, 'glow', glow=True) for x in (-8, -1.5, 5)]], parent='wrist', role='extra:gilt2'),
          *finger('index', 11, -8, -9), *finger('middle', 4, -9, -2, 1.08), *finger('ring', -4, -9, 4, 1.04), *finger('small', -11, -7, 12, .86),
          P('thumb_a', (14, 20, 4), [B((0, -3, -4), (12, 6, 7), PALM, 'skin')], rot=(0, 30, 14), role='sway'), P('thumb_b', (24, 21, -1), [B((-3, -21, -3), (6, 22, 6), PALM, 'skin'), B((-2, -20, -4), (4, 6, 1), NAIL, 'plain')], rot=(-12, 0, 8), role='leg')],
    phases=[phase(1, [atk('lines', windup=34, cooldown=90, range=20, count=4, length=22, width=2, tell='RAKE', color='#7fae78'), atk('grab', windup=30, cooldown=170, range=14, ticks=60, power=.7, tell='WEED?', color='#f6c2b8'), atk('slam', windup=32, cooldown=110, range=9, radius=7, tell='PAT PAT', color='#7fae78')], say=''),
            phase(.67, [atk('custom', windup=30, cooldown=190, range=30, hook='watering', tell='WATER', color=SKYB), atk('lines', windup=30, cooldown=90, range=20, count=1, length=24, width=5, power=1.3, tell='EDGE', color='#c9b46a'), atk('grab', windup=28, cooldown=180, range=14, ticks=60, power=.7, tell='WEED?', color='#f6c2b8'), atk('lines', windup=30, cooldown=120, range=20, count=4, length=22, width=2, tell='RAKE', color='#7fae78')], say='"It says you are very stubborn, for a leaf."'),
            phase(.34, [atk('safe', windup=100, cooldown=260, range=40, gaps=4, radius=24, power=1.5, tell='CLEARING', color=LIL2), atk('lines', windup=26, cooldown=80, range=20, count=5, length=24, width=2, tell='RAKE', color='#7fae78'), atk('custom', windup=28, cooldown=220, range=30, hook='watering', tell='WATER', color=SKYB), atk('slam', windup=30, cooldown=90, range=10, radius=8, rings=1, tell='PAT PAT', color='#7fae78')], say='"It says it is sorry about the bed. It does not know the word for the rest of us."')],
    start='In Crane\'s voice, though Crane is across the city: "The bed is tired. I\'m sorry. I think it is using me."', end='"It says something in the garden rang. It has not heard that before. It is asking what you are."',
    drops=[('pear_branch', 1, 1, 1), ('bell_metal', 6, 10, 1), ('everwell_rose', 3, 6, 1), ('high_five', 1, 1, .12)],
    encore=[atk('custom', windup=30, cooldown=230, range=30, hook='clap', tell='HANDS TOGETHER', color=PALM), atk('safe', windup=70, cooldown=300, range=40, gaps=2, radius=24, power=1.4, tell='BOTH HANDS', color=LIL2)])

IRON, IRON2 = '#5b5560', '#8a8494'
FRAME = [*pair('leg', 9, lambda s: [B((-2, -22, -2), (4, 22, 4), IRON, 'metal'), B((-2.6, -12, -2.6), (5.2, 3, 5.2), GOLD, 'metal'), B((-4, -22, -6), (8, 3, 11), IRON2, 'metal')], at=(22, 0), role='leg'),
         P('cage', (0, 22, 0), [B((-11, 0, -7), (22, 3, 14), IRON2, 'metal'), *[B((x, 3, z), (2, 34, 2), IRON, 'metal') for x in (-11, 9) for z in (-7, 5)], B((-11, 37, -7), (22, 3, 14), IRON2, 'metal'), B((-5, 40, -4), (10, 5, 8), BRZ, 'metal'), B((-11, 20, 5), (22, 2, 2), IRON, 'metal'), B((-2, 41, -6), (4, 3, 2), GLOW, 'glow', glow=True)], role='body'),
         *[P(f'limb_{k}', (s * 11, 28 + 9 * j, 5 - 4 * j), [B((-1.5 if s > 0 else -18.5, -1.5, -1.5), (20, 3, 3), IRON, 'metal'), B((17 if s > 0 else -20, -18, -2), (3, 20, 4), IRON2, 'metal'), B((16 if s > 0 else -21, -23, -3), (5, 5, 6), BRZ, 'metal')], rot=(-14 + 9 * j, s * (30 - 14 * j), s * (28 - 13 * j)), role='arm' if j % 2 else 'sway') for k, (s, j) in enumerate((s, j) for s in (1, -1) for j in range(4))]]
COAT = P('coat', (0, 27, 0), [B((-6, 0, -3), (12, 19, 6), '#6f6a86', 'cloth'), B((-7, 15, -4), (14, 5, 8), '#e9e6e2', 'cloth')], role='sway')
boss('iron_frame', 'Prudence Arkwright', tip='When she counts aloud, hit her six times or use your handbell before she says FOUR. Once Prudence has climbed out, do not ring: hits on the empty frame land at once, and a ring near her would kill her.', title='First Founder', hits=160, hurts='heavy', speed=.8, size=2.1, arena=24, voice='metal', gesture='throw', mercy=True, box=(3, 6.6), point=False, music='boss_false_heaven', first=[('held_breath', 2), ('ninth_turn', 1)],
    body=[*FRAME, COAT, P('head', (0, 46, 0), [B((-4, 0, -4), (8, 8, 8), '#e4c5a9', 'face:old'), B((-4.5, 5, -3), (9, 4, 8), '#e9e6e2', 'fur'), B((-2.5, 8, 0), (5, 4, 4), '#e9e6e2', 'fur')], role='head'),
          P('halo', (0, 56, 8), [B((x - 1.8, y - 1.8, 0), (3.6, 3.6, 1.6), GOLD, 'metal') for x, y in ((round(cos(k * pi / 10) * 17, 1), round(sin(k * pi / 10) * 17, 1)) for k in range(-3, 14))] + [B((round(cos(k * pi / 5) * 22, 1) - 1, round(sin(k * pi / 5) * 22, 1) - 1, .3), (2, 2, 1), GLOW, 'glow', glow=True) for k in range(-1, 7)], role='extra:gilt1'),
          P('trim', (0, 22, 0), [B((-11.6, -.6, -7.6), (23.2, 3.8, 15.2), GOLD, 'metal'), B((-11.6, 36.8, -7.6), (23.2, 2, 15.2), GOLD, 'metal'), *[B((x, 20, z), (3, 3, 3), GOLD, 'metal') for x in (-11.5, 8.5) for z in (-7.5, 4.5)]], parent='cage', role='extra:gilt2')],
    phases=[phase(1, [atk('rain', windup=36, cooldown=80, range=20, count=5, radius=8, look='iron_block', tell='CLICK. CLICK.', color=IRON2), atk('melee', windup=24, cooldown=54, range=6, arc=170, tell='SCISSORS!', color=IRON2), atk('lines', windup=28, cooldown=100, range=18, count=2, length=20, width=3, tell='HOLD STILL, DEAR', color=IRON2)]),
            phase(.72, [atk('custom', windup=20, cooldown=300, range=40, hook='turning', tell='A QUARTER TURN', color=BRZ), atk('rain', windup=32, cooldown=80, range=20, count=8, radius=9, look='iron_block', tell='CLICK. CLICK.', color=IRON2), atk('melee', windup=22, cooldown=50, range=6, arc=170, tell='SCISSORS!', color=IRON2), atk('grab', windup=28, cooldown=180, range=10, ticks=40, tell='BREATHE IN', color=IRON2)], say='"One turn left. I have had it left for six hundred years."'),
            phase(.34, [atk('melee', windup=18, cooldown=36, range=6, arc=360, tell='CLANGLANGLANG', color=RED), atk('charge', windup=24, cooldown=80, range=18, length=18, tell='NOBODY IN IT!', color=RED), atk('rain', windup=26, cooldown=70, range=20, count=11, radius=11, look='iron_block', tell='CLICKCLICKCLICK', color=IRON2), atk('slam', windup=26, cooldown=90, range=8, radius=8, rings=2, tell='STAMP STAMP', color=RED)], traits=['stuck_after_charge'], say='She climbs down. She has a cane. The frame goes on without her, still wearing her coat.')],
    start='"Everyone you have met was born after the night they had set for us. Your smith. Your innkeeper. You. Now tell me I was wrong."', end='The frame folds its eight arms, one after another, and stands still.',
    drops=[('frame_arm', 1, 1, 1), ('bell_metal', 6, 10, 1), ('iron_ingot', 4, 9, 1), ('ninth_turn', 1, 1, .12)],
    encore=[atk('beam', windup=28, cooldown=170, range=20, length=22, sweep=320, ticks=80, tell='ALL EIGHT ARMS', color=IRON2), atk('custom', windup=26, cooldown=260, range=26, hook='cage', tell='SIT DOWN, DEAR', color=BRZ)])
mob('empty_frame', 'The Iron Frame', copy.deepcopy([*FRAME, COAT]),  # packing writes texture places into the boxes
    hits=20, speed=.8, size=2.1, box=(3, 6.6), voice='metal', attacks=[atk('melee', windup=20, cooldown=40, range=6, arc=170, tell='CLANG!')], text='It goes on without her.')

from false_heaven_builds import *  # noqa: E402
from false_heaven_people import *  # noqa: E402

record('fives', 'Garden Fives, first to five', unit='seconds', low=True)
feat('after_four_all', 'After Four All', 'Win a match on the court at the Garden Fives', title='the Fifth Point')
feat('five_nil', 'Five, Nil', 'Win at Garden Fives without letting them score', title='of the Fives')
feat('allowed_to_be_over', 'It Is Allowed to Be Over', 'Hear the Great Bell of Everwell')
feat('ninety_one_steps', 'He Owes You a Drink', 'Reach the crown of the Everwell. There are more than ninety-one steps')
feat('long_way_down', 'The Long Way Down', 'Fall from the crown of the tower to the hands under the city, in one go', title='the Unlanded')
feat('eight_at_one_stroke', 'Three at One Stroke', 'Let one ring end three enemies')
feat('once_is_enough', 'Three Is Enough', 'Beat the Bellkeeper with three rings, one for each phase', title='who Rang Thrice')
feat('all_square', 'All Square', 'Ring once, finish two enemies, and owe nothing')
feat('nineteen_and_one', 'Nineteen and One', 'Stop Prudence Arkwright, and leave her alive')
feat('good_dog', 'He Was a Good Dog', 'Ring for somebody who has been nearly asleep for a long time', secret=True)
feat('lunch_is_over', 'Lunch Is Over', 'Let some people finish their meal', secret=True)
feat('head_on_heaven', 'Bumped Your Head on Heaven', 'Find out where the sky ends', secret=True, title='of the Painted Sky')
