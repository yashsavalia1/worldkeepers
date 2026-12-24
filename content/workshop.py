"""The Worldsmith's Apprentice: the player's home. World, blocks, items, creatures, bosses."""
from wk import *
from workshop_builds import PINE, CHALK, BLUE, MOSS, IRON, FORGE, PAPER, LINE, INK, BRASS, COPPER, DARK, wire, TAG, EYES, nearly


world('workshop', "The Worldsmith's Apprentice", 0, subtitle='Somebody was called away', tint=PINE, arrival='home',
      gen=gen('islands', base=100, amp=26, rough=.6, scale=64, stone='chalk_rock', deep='stone', edge=1400),
      sky=sky(day=True, fog='#f1e7d2', sky='#a9c8da', light=.28, sun=True, fog_near=260, fog_far=900),
      gauge=gauge('roll', 'On a roll', 0, 100, 0, colors=('#8fa3b5', LINE, '#ffd45a'), text=('Stuck', '', 'On a roll')),
      zones=[
          zone('home', 'Home', ring(0, 420), 'grass_block', 'dirt', amp=0, grass='#8fae5a', water='#5aa9d6', particles='white_ash', sound='wind',
               spawns=[sp('sawhorse', 6, (1, 2)), sp('lampfly', 6, (1, 3), night=True), sp('shaving', 5), sp('trestle', 5, (1, 2)), sp('gluepot', 4, (1, 1)), sp('snapline', 4, (1, 2)), sp('front_half', 3, (1, 1)), sp('back_half', 3, (1, 1)), sp('thumbnail', 4, (2, 3))]),
          zone('paper_edge', 'The Paper Edge', ring(860, 100000), 'paper_turf', 'chalk_rock', amp=20, grass='#e8e2d0', water='#a9c4dc', particles='white_ash', sound='wind',
               scatter=[sc('drawn_tree', .5), sc('pencil_stub', .22), sc('grid_arch', .16), sc('paper_grass', .9, 14), sc('ink_puddle', .25), sc('half_house', .07)],
               spawns=[sp('thumbnail', 10, (2, 4)), sp('snapline', 6, (1, 2)), sp('inkling', 6, (1, 3)), sp('blunt', 5, (1, 2))]),
          zone('offcuts', 'The Offcuts', patch(3), 'sawdust', 'sawdust', stone='pine_heartwood', amp=24, grass='#c9b06a',
               scatter=[sc('big_shaving', .5), sc('stump_table', .35), sc('plank_pile', .4), sc('giant_nail', .25), sc('cupmoss', .7, 6), sc('raincress', .3, 3), sc('toolbox', .08)],
               spawns=[sp('trestle', 9, (1, 3)), sp('front_half', 6, (1, 2)), sp('back_half', 6, (1, 2)), sp('shaving', 8, (2, 4)), sp('sawhorse', 6, (1, 3))]),
          zone('ropeworks', 'The Ropeworks', patch(2), 'moss_brick', 'stone', amp=34, base=92, grass='#7f8f55',
               scatter=[sc('scaffold_bit', .5), sc('spool', .35), sc('glue_barrel', .3), sc('hanging_lamp_post', .3), sc('cupmoss', .6, 5), sc('ladder_beans', .5, 4), sc('giant_nail', .15)],
               spawns=[sp('gluepot', 8, (1, 2)), sp('snapline', 8, (1, 3)), sp('kiln_mite', 6, (1, 2)), sp('blunt', 5, (1, 2)), sp('lampfly', 6, (1, 3))]),
          zone('mossback', 'The Mossbacks', None, 'grass_block', 'dirt', amp=22, grass='#86a857', water='#5aa9d6', particles='spore_blossom_air',
               scatter=[sc('workshop_pine', .7, 2), sc('bean_pole', .25), sc('raincress', .8, 8), sc('cupmoss', .7, 6), sc('mossy_model', .12), sc('short_grass', .9, 20), sc('plank_pile', .15), sc('drawn_tree', .2)],
               spawns=[sp('sawhorse', 8, (2, 3)), sp('front_half', 6, (1, 2)), sp('back_half', 6, (1, 2)), sp('kiln_mite', 5, (1, 2)), sp('trestle', 6, (1, 2)), sp('inkling', 4, (1, 2)), sp('lampfly', 5, (1, 3), night=True)]),
      ])

# --- palette ----------------------------------------------------------------------------------------------------------
block('pine_board', 'Pine Board', 'planks', [PINE, '#c49f63', '#e8cd9b'], shape='set', hard=1.2)
block('pine_heartwood', 'Pine Heartwood', 'log', ['#c08c4e', '#e3c48c', '#8f6233'])
block('chalk_plaster', 'Chalked Plaster', 'plaster', [CHALK, '#dcd6c8', '#b9c9d8'], shape='set', hard=1)
block('blueprint_tile', 'Blueprint Tile', 'blueprint', [BLUE, '#9cc4ea', '#244a72'], shape='set', hard=1, sound='paper')
block('drawn_board', 'Drawn Wall', 'blueprint', ['#e9e3d2', '#7fb0dd', '#cfd9df'], shape='set', hard=.8, light=3, sound='paper')
block('chalk_step', 'Chalk Step', 'chalk', ['#fbfaf6', '#cfdcea', '#e4ebf0'], shape='set', hard=.6, light=6, sound='paper')
block('riveted_beam', 'Riveted Beam', 'plate', [IRON, '#6b7078', '#2f3237'], shape='pillar', hard=2.5, sound='metal')
block('patched_copper', 'Patched Copper', 'metal', [COPPER, '#d98b5a', '#5f8f7c'], shape='set', hard=2, sound='copper')
block('sawdust', 'Sawdust Floor', 'sand', ['#dcc08d', '#c9a86d', '#efdcb2'], hard=.5, sound='sand')
block('skylight', 'Paned Skylight', 'glass', ['#cfe6f2', '#4b4f55'], hard=.4)
block('moss_brick', 'Moss Brick', 'bricks', ['#8b8d80', '#6e8b4a', '#6c6e66'], shape='set')
block('shingle', 'Workshop Shingle', 'roof_tiles', ['#7f4a34', '#96593d', '#5f3527'], shape='set')
block('chalk_rock', 'Chalk Rock', 'chalk', ['#e2dccb', '#d2cab6', '#f2eee2'], hard=1.2)
block('paper_turf', 'Paper Turf', 'paper', [PAPER, '#d8d0ba', '#b9cbd9'], hard=.6)
block('drawers', 'Wall of Drawers', 'planks', [PINE], shape='prop', sound='wood', tool='axe', model=[B((0, 0, 0), (16, 16, 16), DARK, 'wood')]
      + [b for x in (1, 8.5) for y in (1, 8.5) for b in (B((x, y, -.3), (6.5, 6.5, 1), PINE, 'wood'), B((x + 2.7, y + 2.7, -.8), (1, 1, 1), BRASS, 'metal'), B((x, y, 15.3), (6.5, 6.5, 1), PINE, 'wood'), B((x + 2.7, y + 2.7, 15.8), (1, 1, 1), BRASS, 'metal'),
                                                         B((-.3, y, x), (1, 6.5, 6.5), PINE, 'wood'), B((-.8, y + 2.7, x + 2.7), (1, 1, 1), BRASS, 'metal'), B((15.3, y, x), (1, 6.5, 6.5), PINE, 'wood'), B((15.8, y + 2.7, x + 2.7), (1, 1, 1), BRASS, 'metal'))])
block('later_door', 'LATER', 'planks', [DARK, '#6b4526', BRASS], hard=-1, drops=None, text='LATER, says the door. It is bolted twice, and it takes two hands.')
block('empty_drawers', 'Empty Drawers', 'planks', [PINE], shape='prop', sound='wood', tool='axe', model=[B((0, 0, 0), (16, 16, 16), DARK, 'wood')] + [b for x in (1, 8.5) for y in (1, 8.5) for b in (B((x, y, -.2), (6.5, 6.5, 1), '#2a1c12', 'plain'), B((x, y, 15.2), (6.5, 6.5, 1), '#2a1c12', 'plain'), B((-.2, y, x), (1, 6.5, 6.5), '#2a1c12', 'plain'), B((15.2, y, x), (1, 6.5, 6.5), '#2a1c12', 'plain'))])
block('tack_ore', 'Dropped Tacks', 'ore', ['#d2cab6', '#6f7b88', '#aeb9c4'], ore=('tack_scrap', 40, 130, 7), hard=2)
block('paper_lamp', 'Paper Lamp', 'lamp', ['#fff3cf', '#ffd98a', DARK], light=15, glow=True, hard=.4, sound='paper')
block('glue_spill', 'Spilled Glue', 'wax', ['#f0e3b8', '#d9c78e', '#fff7da'], shape='carpet', hard=.2, solid=False, step='effect:slowness:2', drops=None)

# --- plants -----------------------------------------------------------------------------------------------------------
block('raincress', 'Raincress', 'plant', ['#5fa56a', '#8fd08a', '#5aa9d6'])
block('cupmoss', 'Cupmoss', 'plant', ['#7f9a4a', '#c5d67a', '#e8c15a'])
block('ladder_beans', 'Ladder Beans', 'crop', ['#5e8f3e', '#a7cf62', '#e06a4a'], shape='tall_plant')
block('ember_fern', 'Ember Fern', 'plant', ['#9c3f26', '#f0883a', '#ffd06a'], light=7, glow=True)
block('milk_clover', 'Milk Clover', 'flower', ['#5c8a45', '#f6efe0', '#d9a7b8'])
block('evening_bell', 'Evening Bell', 'flower', ['#3f5a6e', '#8f7fd6', '#ffe08a'], light=9, glow=True)
block('ribapple_vine', 'Rib-Apple Vine', 'crop', ['#56733f', '#e9e2cf', '#c94a3e'], shape='tall_plant')
block('tide_reed', 'Tide Reed', 'plant', ['#6e8f98', '#b9d6d9', '#e8f2f4'])
block('rivet_thistle', 'Rivet Thistle', 'flower', ['#6b6f62', '#c56a3c', '#e8b48a'])

# --- half-done things. The blue lines are what is missing. ------------------------------------------------------------
def gap(id, name, model, **k): block(id, name, 'blueprint', [BLUE, '#9cc4ea'], shape='prop', use='finish', hard=-1, drops=None, sound='paper', tool=None, light=7, model=model, **k)


gap('gap_plank', 'Missing: a plank', wire(0, 13, 2, 16, 3, 5) + wire(0, 13, 9, 16, 3, 5), solid=False)
gap('gap_handle', 'Pump. Missing: a handle', [B((5, 0, 5), (6, 13, 6), COPPER, 'metal'), B((4, 0, 4), (8, 2, 8), IRON, 'metal'), B((7, 8, 1), (2, 2, 5), COPPER, 'metal'), B((7, 6, 1), (2, 2, 2), COPPER, 'metal'), B((6, 13, 6), (4, 2, 4), IRON, 'metal')] + wire(7, 11, 11, 2, 2, 5) + wire(7, 3, 14, 2, 9, 2))
gap('gap_door', 'Stove. Missing: a door', [B((1, 0, 1), (14, 14, 14), IRON, 'metal'), B((0, 14, 0), (16, 2, 16), '#2f3237', 'metal'), B((4, 4, .4), (8, 7, 1), '#141416', 'plain')] + wire(3, 3, -.6, 10, 9, 1.4))
gap('gap_hook', 'Crane. Missing: a hook', [B((6, 6, 6), (4, 10, 4), IRON, 'metal'), B((5, 5, 5), (6, 2, 6), BRASS, 'metal')] + wire(6, 0, 7, 4, 5, 2))
gap('gap_cord', 'Catapult. Missing: a cord', [B((1, 0, 6), (3, 14, 4), PINE, 'wood'), B((12, 0, 6), (3, 14, 4), PINE, 'wood'), B((0, 0, 4), (16, 2, 8), DARK, 'wood')] + wire(4, 9, 7, 8, 2, 2))
gap('gap_valve', 'Pump. Missing: a valve', [B((3, 0, 3), (10, 11, 10), COPPER, 'metal'), B((2, 2, 2), (12, 2, 12), IRON, 'metal'), B((2, 8, 2), (12, 2, 12), IRON, 'metal')] + wire(4, 12, 4, 8, 2, 8) + wire(7, 11, 7, 2, 4, 2))
gap('gap_wheel', 'Missing: a wheel, or a rope', [B((6, 0, 6), (4, 16, 4), DARK, 'wood'), B((4, 6, 5), (8, 4, 6), IRON, 'metal')] + wire(1, 1, 1, 14, 14, 2))
block('crane_done', 'Crane', 'metal', [IRON], shape='prop', model=[B((6, 6, 6), (4, 10, 4), IRON, 'metal'), B((5, 5, 5), (6, 2, 6), BRASS, 'metal'), B((7, 1, 7), (2, 4, 2), IRON, 'metal'), B((4, 0, 7), (5, 2, 2), IRON, 'metal'), B((3, 1, 7), (2, 3, 2), IRON, 'metal')])
block('catapult_done', 'Catapult', 'planks', [PINE], shape='prop', model=[B((1, 0, 6), (3, 14, 4), PINE, 'wood'), B((12, 0, 6), (3, 14, 4), PINE, 'wood'), B((0, 0, 4), (16, 2, 8), DARK, 'wood'), B((4, 9, 7), (8, 2, 2), '#c9a35c', 'cloth'), B((7, 9, 1), (2, 2, 12), DARK, 'wood'), B((6, 10, 0), (4, 2, 4), IRON, 'metal')])
block('pump_done', 'Pump', 'metal', [COPPER], shape='prop', text='It pumps. It is very pleased about it.', model=[B((5, 0, 5), (6, 13, 6), COPPER, 'metal'), B((4, 0, 4), (8, 2, 8), IRON, 'metal'), B((7, 8, 1), (2, 2, 5), COPPER, 'metal'), B((7, 6, 1), (2, 2, 2), COPPER, 'metal'), B((6, 13, 6), (4, 2, 4), IRON, 'metal'), B((7, 11, 11), (2, 2, 5), IRON, 'metal'), B((7, 3, 14), (2, 9, 2), PINE, 'wood')])
block('stove_done', 'Stove', 'metal', [IRON], shape='prop', light=12, use='stove', model=[B((1, 0, 1), (14, 14, 14), IRON, 'metal'), B((0, 14, 0), (16, 2, 16), '#2f3237', 'metal'), B((3, 3, 0), (10, 9, 1), '#2f3237', 'metal'), B((5, 5, -.4), (6, 5, 1), '#ffa03c', 'glow', True), B((11, 7, -1), (1, 2, 1), BRASS, 'metal'), B((4, 16, 5), (5, 4, 5), COPPER, 'metal'), B((9, 17, 7), (2, 1, 1), COPPER, 'metal')])

HEART = [B((1, 0, 1), (14, 3, 14), '#8b8d80', 'stone'), B((3, 3, 3), (10, 2, 10), BRASS, 'metal')]
for id, name in dict(wet='WET CORNER, NEEDS A START', cold='TOO COLD, SEE STOVE', road='NOBODY STAYS', night='NEVER GETS DARK', bone='SOIL HAS NOTHING TO SAY', tide="WON'T STAY DOWN", proof='TRY AGAIN').items():
    block(f'heart_{id}', name, 'blueprint', [BLUE], shape='prop', use='heart', hard=-1, drops=None, light=11, sound='metal', tool=None, model=HEART + wire(4, 6, 4, 8, 8, 8) + [B((12, 1, .2), (4, 6, 1), CHALK, 'letters')])
block('heart_done', 'Heart of an Isle', 'gold', [BRASS], shape='prop', hard=-1, drops=None, light=14, tool=None, text='It ticks, a little. Like something that knows it is finished.', model=HEART + [B((5, 5, 5), (6, 6, 6), '#ffd45a', 'glow', True), B((4, 7, 7), (8, 2, 2), BRASS, 'metal'), B((7, 7, 4), (2, 2, 8), BRASS, 'metal'), B((7, 4, 7), (2, 8, 2), BRASS, 'metal')])
MOUTH = [B((0, 0, 3), (16, 16, 13), '#6c6e66', 'stone'), B((2, 2, 2), (12, 12, 2), IRON, 'metal')]
block('forge_cold', 'Cold Forge. Missing: its heart plate', 'metal', [IRON], shape='prop', use='forge', hard=-1, drops=None, light=4, tool=None, model=MOUTH + wire(4, 4, 1, 8, 8, 2))
block('forge_warm', 'The Lit Forge', 'metal', [IRON], shape='prop', use='forge', hard=-1, drops=None, light=15, tool=None, model=MOUTH + [B((4, 4, 1), (8, 8, 2), FORGE, 'glow', True), B((6, 6, .4), (4, 4, 1), '#fff0b0', 'glow', True)])

# --- things of the house that do something ----------------------------------------------------------------------------
def station(id, name, model, look='planks', **k): block(id, name, look, [PINE, DARK], shape='prop', model=model, **k)


station('drafting_table', 'Drafting Table', [B((1, 0, 2), (2, 11, 2), DARK, 'wood'), B((13, 0, 2), (2, 11, 2), DARK, 'wood'), B((1, 0, 12), (2, 13, 2), DARK, 'wood'), B((13, 0, 12), (2, 13, 2), DARK, 'wood'), B((-4, 11, 0), (24, 2, 16), PINE, 'wood'), B((-2, 13, 2), (12, .4, 12), BLUE, 'letters'), B((9, 13.2, 3), (9, .4, 10), CHALK, 'letters'), B((4, 13.6, 8), (8, 1, 1), '#e0a030', 'wood')], use='drafting')
station('guest_book', 'The Guest Book', [B((3, 0, 3), (10, 2, 10), DARK, 'wood'), B((6, 2, 6), (4, 9, 4), DARK, 'wood'), B((1, 11, 3), (14, 1, 11), DARK, 'wood'), B((1.5, 12, 3.5), (6.5, 1.4, 10), CHALK, 'letters'), B((8, 12, 3.5), (6.5, 1.4, 10), CHALK, 'letters'), B((13, 12, 1), (1, 5, 1), '#5a86b0', 'feathers')], use='guest_book')
station('wish_slate', 'The Wish Slate', [B((1, 0, 6), (2, 16, 2), DARK, 'wood'), B((13, 0, 6), (2, 16, 2), DARK, 'wood'), B((0, 4, 5), (16, 11, 2), '#3a3f46', 'chalk'), B((-1, 15, 4), (18, 2, 4), PINE, 'wood'), B((-1, 3, 4), (18, 1, 4), PINE, 'wood'), B((3, 4, 3.6), (3, 1, 1), CHALK, 'plain')], use='wish')
station('garden_bed', 'Garden Bed', [B((0, 0, 0), (16, 13, 16), DARK, 'wood'), B((1, 13, 1), (14, 2, 14), '#5b3f28', 'spots'), B((0, 13, 0), (16, 2, 1), PINE, 'wood'), B((0, 13, 15), (16, 2, 1), PINE, 'wood'), B((0, 13, 0), (1, 2, 16), PINE, 'wood'), B((15, 13, 0), (1, 2, 16), PINE, 'wood')], use='bed')
station('stew_pot', 'Bench Stew', [B((3, 0, 3), (10, 8, 10), IRON, 'metal'), B((2, 7, 2), (12, 2, 12), '#2f3237', 'metal'), B((4, 8.4, 4), (8, 1, 8), '#b0713a', 'spots'), B((10, 8, 9), (1, 7, 1), PINE, 'wood')], use='table', look='metal', light=6)
station('proving_bell', 'Proving Bell', [B((0, 0, 6), (3, 16, 4), DARK, 'wood'), B((13, 0, 6), (3, 16, 4), DARK, 'wood'), B((0, 14, 6), (16, 2, 4), DARK, 'wood'), B((5, 5, 5), (6, 7, 6), COPPER, 'metal'), B((4, 4, 4), (8, 2, 8), COPPER, 'metal'), B((7, 2, 7), (2, 3, 2), IRON, 'metal')], use='proving')
station('coat_rack', "SPARE's Coat Rack", [B((7, 0, 7), (2, 30, 2), DARK, 'wood'), B((3, 0, 7), (10, 1, 2), DARK, 'wood'), B((7, 0, 3), (2, 1, 10), DARK, 'wood'), B((2, 26, 7), (12, 1, 2), DARK, 'wood'), B((7, 24, 2), (2, 1, 12), DARK, 'wood'), B((1, 26, 7), (1, 3, 2), DARK, 'wood'), B((14, 26, 7), (1, 3, 2), DARK, 'wood')], text='A coat rack without a coat. SPARE dusts it every morning and will not say why.')
station('worn_chair', 'The Chair Nobody Made', [B((2, 0, 2), (2, 9, 2), DARK, 'wood'), B((12, 0, 2), (2, 9, 2), DARK, 'wood'), B((2, 0, 12), (2, 24, 2), DARK, 'wood'), B((12, 0, 12), (2, 24, 2), DARK, 'wood'), B((2, 8, 2), (12, 2, 12), PINE, 'wood'), B((4, 12, 13), (8, 10, 1), PINE, 'wood'), B((1, 14, 2), (2, 2, 11), '#efd9a8', 'plain'), B((13, 14, 2), (2, 2, 11), DARK, 'wood')], text='Nobody made it and nobody moves it. One arm is worn quite smooth.')
station('dog_bowl', 'A Bowl', [B((4, 0, 4), (8, 3, 8), '#5a86b0', 'plain'), B((5, 2.6, 5), (6, .6, 6), '#33506b', 'plain')], text='A tag is tied to it. HIS. NOT FOR GLUE.', look='smooth')
station('dusty_shelf', 'A Dusty Shelf', [B((0, 0, 8), (16, 1, 8), DARK, 'wood'), B((0, 8, 8), (16, 1, 8), DARK, 'wood'), B((0, 0, 15), (16, 16, 1), DARK, 'wood'), B((1, 9, 9), (3, 5, 5), '#9a8f7c', 'cloth'), B((12, 9, 10), (3, 3, 4), '#9a8f7c', 'cloth'), B((2, 1, 9), (5, 4, 5), '#9a8f7c', 'cloth')], use='dusty', look='planks')
station('two_cups', 'Two Cups', [B((1, 0, 3), (14, 1, 10), BRASS, 'metal'), B((3, 1, 6), (4, 4, 4), CHALK, 'plain'), B((2, 2, 7), (1, 2, 2), CHALK, 'plain'), B((9, 1, 6), (4, 4, 4), CHALK, 'plain'), B((13, 2, 7), (1, 2, 2), CHALK, 'plain'), B((3.5, 4.4, 6.5), (3, .8, 3), '#8a4a22', 'plain'), B((9.5, 4.4, 6.5), (3, .8, 3), '#8a4a22', 'plain')], text='Two cups. The second one is always warm too.', look='smooth')
station('trophy_shelf', 'Trophy Plinth', [B((1, 0, 1), (14, 2, 14), '#6c6e66', 'stone'), B((3, 2, 3), (10, 10, 10), CHALK, 'stone'), B((2, 12, 2), (12, 2, 12), BRASS, 'metal'), B((5, 5, 2.6), (6, 3, 1), BRASS, 'letters')], text='The plate is blank. It fills in by itself when there is something to say.', look='marble', drops='self')
station('class_board', 'Practice Board', [B((1, 0, 7), (2, 16, 2), DARK, 'wood'), B((13, 0, 7), (2, 16, 2), DARK, 'wood'), B((0, 3, 6), (16, 12, 2), PINE, 'wood'), B((1, 4, 5.6), (6, 5, 1), CHALK, 'letters'), B((9, 9, 5.6), (6, 5, 1), BLUE, 'letters'), B((9, 4, 5.6), (6, 4, 1), '#c94a3e', 'spots'), B((2, 10, 5.6), (4, 4, 1), BRASS, 'metal')], use='worldkeepers:class', light=6)
station('last_parts_jar', 'Practice Bench', [B((0, 0, 2), (16, 3, 12), DARK, 'wood'), B((3, 3, 4), (6, 8, 6), '#cfe6f2', 'glass'), B((4, 3.2, 5), (4, 4, 4), BRASS, 'spots'), B((3, 11, 4), (6, 1, 6), DARK, 'wood')], text='LAST PARTS, says the jar. They fit whatever is left.')

# --- stations of the finished house and isles. WorkshopExtra.java knows what each one does ---------------------------
def fixed(id, name, model, use, **k): station(id, name, model, use=use, hard=-1, drops=None, **k)


block('painted_steel', 'Painted Steel', 'plate', ['#d6962c', '#f0b84a', '#9a6418'], shape='set', hard=2.5, sound='metal')
block('lattice', 'Crane Lattice', 'grate', ['#5a6068', '#2f3237', '#8a929a'], hard=2, sound='metal')
block('brass_trim', 'Brass Trim', 'gold', [BRASS, '#ffe39a', '#8a6420'], shape='set', hard=1.8, sound='metal')
block('patchwork', 'Patchwork', 'quilt', ['#c94a3e', '#f3d36a', '#5a86b0'], shape='cube', hard=.6)
block('ruled_paper', 'Ruled Paper', 'letters', ['#f6f2e4', '#8fb4d8', '#e0d8c0'], hard=.6, sound='paper')
block('cork_board', 'Cork Board', 'spots' if False else 'wax', ['#c08c4e', '#a8743a', '#d8a868'], hard=.8, sound='wood', tool='axe')
fixed('cannon', 'The Reliable Cannon', [B((3, 0, 1), (10, 4, 14), DARK, 'wood'), B((0, 0, 2), (3, 7, 5), IRON, 'metal'), B((13, 0, 2), (3, 7, 5), IRON, 'metal'), B((0, 0, 10), (3, 5, 4), IRON, 'metal'), B((13, 0, 10), (3, 5, 4), IRON, 'metal'), B((3, 4, -6), (10, 10, 20), BRASS, 'metal'), B((2, 3, -8), (12, 12, 4), COPPER, 'metal'), B((4, 5, -8.4), (8, 8, 1), INK, 'plain'), B((7, 13, 11), (2, 4, 2), '#e0503a', 'cloth')], 'cannon', look='metal', light=6)
fixed('post_desk', 'Post Desk', [B((0, 0, 1), (16, 10, 14), DARK, 'wood'), B((-1, 10, 0), (18, 2, 16), PINE, 'wood'), B((0, 12, 10), (16, 9, 5), '#5a86b0', 'wood'), *[B((1 + 5 * i, 13 + 4 * j, 9.6), (4, 3, 1), CHALK if (i + j) % 2 else INK, 'letters' if (i + j) % 2 else 'plain') for i in range(3) for j in range(2)], B((2, 12, 2), (6, 1, 5), CHALK, 'letters'), B((10, 12, 3), (4, 4, 4), '#c94a3e', 'plain')], 'post')
fixed('research_desk', 'Research Desk', [B((0, 0, 1), (3, 11, 14), DARK, 'wood'), B((13, 0, 1), (3, 11, 14), DARK, 'wood'), B((-1, 11, 0), (18, 2, 16), PINE, 'wood'), B((1, 13, 2), (8, .6, 9), BLUE, 'letters'), B((10, 13, 9), (4, 1, 4), IRON, 'metal'), B((11, 14, 11), (2, 8, 1), BRASS, 'metal'), B((10, 18, 6), (4, 3, 6), BRASS, 'metal'), B((2, 13, 11), (5, 6, 4), '#bfe3f5', 'glass')], 'research', light=5)
fixed('price_board', 'Price Board', [B((0, 0, 7), (2, 24, 2), DARK, 'wood'), B((14, 0, 7), (2, 24, 2), DARK, 'wood'), B((-1, 7, 6), (18, 16, 3), '#3a3f46', 'chalk'), *[B((1, 20 - 3 * i, 5.4), (9, 1, 1), CHALK, 'plain') for i in range(4)], *[B((12, 20 - 3 * i, 5.4), (3, 1, 1), ('#8fd08a', '#e06a4a', '#ffd45a', '#8fd08a')[i], 'plain') for i in range(4)], B((-2, 23, 5), (20, 3, 5), '#c94a3e', 'stripes')], 'trade', light=4)
fixed('wardrobe', 'The Wardrobe', [B((0, 0, 2), (16, 28, 13), DARK, 'wood'), B((-1, 28, 1), (18, 2, 15), PINE, 'wood'), B((1, 2, 1), (6.5, 26, 1), PINE, 'wood'), B((8.5, 2, 1), (6.5, 26, 1), PINE, 'wood'), B((9.5, 5, .4), (4.5, 20, 1), '#cfe6f2', 'glass'), B((6, 14, .2), (1, 3, 1), BRASS, 'metal'), B((5, 30, 4), (6, 2, 6), '#c94a3e', 'cloth')], 'wardrobe')
fixed('name_door', 'A Door With Your Name On It', [B((0, 0, 6), (16, 30, 4), '#3f6e8f', 'wood'), B((-2, 0, 5), (2, 30, 6), PINE, 'wood'), B((16, 0, 5), (2, 30, 6), PINE, 'wood'), B((-2, 29, 5), (20, 3, 6), PINE, 'wood'), B((3, 20, 5.4), (10, 5, 1), CHALK, 'letters'), B((12, 14, 5), (2, 2, 1), BRASS, 'metal'), B((2, 3, 5.6), (12, 12, .6), '#33566f', 'wood')], 'room', light=9)
fixed('room_table', 'Plans for Your Room', [B((2, 0, 2), (12, 10, 12), PINE, 'wood'), B((0, 10, 0), (16, 2, 16), DARK, 'wood'), B((2, 12, 2), (12, .6, 12), BLUE, 'letters'), B((4, 12.6, 4), (5, 4, 5), CHALK, 'plain'), B((5, 16.6, 5), (3, 2, 3), '#c94a3e', 'plain')], 'room_plans', light=7)
fixed('plot_post', 'A Stake With a Ribbon', [B((7, 0, 7), (2, 14, 2), PINE, 'wood'), B((3, 8, 6), (10, 5, 1), CHALK, 'letters'), B((6.4, 13, 6.4), (3, 2, 3), '#c94a3e', 'cloth')], 'plot', light=5)
fixed('pet_basket', 'The Basket', [B((1, 0, 1), (14, 2, 14), '#a8743a', 'cloth'), B((0, 0, 0), (16, 6, 2), '#c08c4e', 'cloth'), B((0, 0, 14), (16, 6, 2), '#c08c4e', 'cloth'), B((0, 0, 2), (2, 6, 12), '#c08c4e', 'cloth'), B((14, 0, 2), (2, 6, 12), '#c08c4e', 'cloth'), B((2, 2, 2), (12, 2, 12), '#c94a3e', 'quilt' if False else 'stripes')], 'pets')
fixed('crane_bell', 'Crane Bell', [B((6, 0, 6), (4, 18, 4), IRON, 'metal'), B((4, 18, 5), (8, 2, 6), '#d6962c', 'metal'), B((5, 11, -1), (6, 6, 6), BRASS, 'metal'), B((4, 10, -2), (8, 2, 8), BRASS, 'metal'), B((7, 17, 1), (2, 2, 6), IRON, 'metal'), B((7.4, 4, 2), (1, 7, 1), '#c9a35c', 'cloth')], 'crane', light=8)
fixed('plane_rack', 'Paper Plane, Size: You', [B((7, 0, 7), (2, 8, 2), DARK, 'wood'), B((3, 8, -2), (4, 1, 20), CHALK, 'plain'), B((9, 8, -2), (4, 1, 20), CHALK, 'plain'), B((-4, 9, 6), (8, .6, 12), '#e8edf2', 'plain'), B((12, 9, 6), (8, .6, 12), '#e8edf2', 'plain'), B((7, 5, -2), (2, 4, 20), '#cfd9df', 'plain')], 'plane', light=6, look='paper')
fixed('great_oven', 'Oven, Size: Village', [B((0, 0, 0), (16, 16, 16), IRON, 'metal'), B((2, 3, -.6), (12, 9, 1), '#ffa03c', 'glow', True), B((1, 13, -1), (14, 2, 1), BRASS, 'metal')], 'oven', look='metal', light=15)
fixed('rain_bell', 'Rain Bell', [B((3, 4, 3), (10, 9, 10), '#5aa9d6', 'metal'), B((2, 3, 2), (12, 2, 12), '#4f7fa0', 'metal'), B((6, 13, 6), (4, 3, 4), BRASS, 'metal'), B((7, 0, 7), (2, 4, 2), IRON, 'metal')], 'rain', look='metal', light=8)
fixed('dream_pillow', 'A Corner of Pillow', [B((0, 0, 1), (16, 5, 14), '#f4f1ea', 'cloth'), B((1, 5, 2), (14, 2, 12), '#e4ddf0', 'cloth'), B((5, 7, 6), (6, .6, 4), '#d6ccea', 'cloth')], 'nap', look='cloth', light=6)
fixed('old_heart', 'A Very Old Heart', [B((2, 0, 2), (12, 3, 12), '#6c6e66', 'stone'), B((4, 3, 5), (8, 8, 6), '#c02a2a', 'glow', True), B((3, 7, 5.4), (4, 5, 5), '#d8403a', 'glow', True), B((9, 7, 5.4), (4, 5, 5), '#d8403a', 'glow', True), B((6, 12, 7), (2, 4, 2), '#7a1f24', 'plain'), B((9, 11, 7), (2, 4, 2), '#5a6fa0', 'plain')], 'heartbeat', look='stone', light=13)
fixed('attempt_seven', 'Seat of Attempt Seven', [B((2, 0, 2), (12, 4, 12), DARK, 'wood'), B((2, 4, 11), (12, 12, 3), '#c94a3e', 'cloth'), B((3, 4, 3), (10, 2, 8), '#c94a3e', 'cloth'), B((14, 4, 5), (2, 7, 2), IRON, 'metal'), B((13, 11, 4), (4, 3, 4), '#e0503a', 'glow', True)], 'rocket', light=9)
block('whale_spout', 'Blowhole', 'scales', ['#3f6e78', '#6fa0a8', '#2f525a'], use='spout', hard=-1, drops=None, tool=None, light=6)

# --- things to put on a shelf ------------------------------------------------------------------------------------------
def globe(id, name, ground, thing, lore): station(id, name, [B((3, 0, 3), (10, 3, 10), DARK, 'wood'), B((4, 1, 2.6), (8, 1, 1), BRASS, 'metal'), B((4, 3, 4), (8, 1, 8), ground, 'spots'), *thing, B((2.6, 3, 2.6), (10.8, 10, 10.8), '#dfeff7', 'glass')], text=lore, look='smooth', light=6, hard=.4)


globe('globe_home', 'Snow Globe: Home', '#6e8b4a', [B((6, 4, 6), (4, 3, 4), CHALK, 'plain'), B((5.6, 7, 5.6), (4.8, 1.4, 4.8), '#96593d', 'plain'), B((9, 8, 9), (1, 2, 1), '#7f4a34', 'plain')], 'Shake it and the lamp in the window goes on.')
globe('globe_sun', 'Snow Globe: Stoke', '#3a2c28', [B((6, 4, 6), (4, 5, 4), '#5a4a44', 'plain'), B((6.6, 9, 6.6), (2.8, 2.8, 2.8), '#ffb04a', 'glow', True)], 'The snow in this one is soot. It is nice soot.')
globe('globe_road', 'Snow Globe: The Road', '#b98f56', [B((5, 5, 6), (6, 3, 4), '#efe6d0', 'cloth'), B((5, 4, 5.4), (2, 2, 1), DARK, 'wood'), B((9, 4, 5.4), (2, 2, 1), DARK, 'wood')], 'The wagon is never in the same place twice.')
globe('globe_sleep', 'Snow Globe: Eider', '#8fb0e0', [B((5, 4, 5), (6, 2, 6), '#f4f1ea', 'cloth'), B((6, 6, 6), (4, 3, 4), '#5a6fa0', 'plain'), B((9, 9, 5), (2, 2, 2), '#ffe9a8', 'glow', True)], 'If you look for too long, you wake up later.')
globe('globe_bone', 'Snow Globe: The Orchard', '#6e8b4a', [B((5, 4, 7), (1, 5, 1), '#e9e2cf', 'bone'), B((10, 4, 7), (1, 5, 1), '#e9e2cf', 'bone'), B((5, 9, 7), (6, 1, 1), '#e9e2cf', 'bone'), B((6, 6, 6), (4, 3, 4), '#c94a3e', 'spots')], 'It hums, if you put it on something hollow.')
globe('globe_moon', 'Snow Globe: Meridian', '#33506b', [B((5.5, 6, 6), (5, 5, 5), '#e8e4d4', 'spots'), B((7, 4, 7), (2, 2, 2), '#8f9daa', 'metal')], 'The snow falls up on Thursdays.')
globe('globe_peak', 'Snow Globe: The Seventh Try', '#e8f2f4', [B((5, 4, 5), (6, 3, 6), '#8b8d90', 'stone'), B((6.5, 7, 6.5), (3, 4, 3), '#ffffff', 'plain'), B((8, 11, 8), (.6, 2, .6), '#c94a3e', 'plain')], 'There are six more of these. They broke.')
station('ship_bottle', 'Ship in a Bottle', [B((1, 0, 5), (14, 1, 6), DARK, 'wood'), B((5, 2, 6.6), (5, 2, 2.8), PINE, 'wood'), B((7, 4, 7.6), (1, 4, 1), DARK, 'wood'), B((5.4, 5, 7.8), (4, 2.6, .6), CHALK, 'cloth'), B((1, 1, 4), (11, 8, 8), '#cfe6f2', 'glass'), B((12, 3, 6), (4, 4, 4), '#cfe6f2', 'glass')], text='Nobody asked the ship.', look='smooth', hard=.4)
station('big_pencil', 'Pencil Stand', [B((4, 0, 4), (8, 8, 8), '#5a86b0', 'plain'), B((5, 6, 5), (2, 12, 2), '#e9b94a', 'wood'), B((8, 6, 7), (2, 10, 2), '#c94a3e', 'wood'), B((6, 6, 9), (2, 14, 2), '#6e8b4a', 'wood'), B((5.5, 18, 5.5), (1, 1, 1), INK, 'plain')], text='All sharpened. None of them yours, strictly speaking.', look='smooth', hard=.4)
station('floor_lamp', 'Reading Lamp', [B((5, 0, 5), (6, 1, 6), IRON, 'metal'), B((7.4, 1, 7.4), (1.2, 20, 1.2), BRASS, 'metal'), B((3, 20, 3), (10, 7, 10), '#ffe2a0', 'glow', True)], look='lamp', light=15, hard=.4)
station('armchair', 'Good Armchair', [B((1, 0, 1), (14, 6, 14), '#7a3b52', 'cloth'), B((1, 6, 12), (14, 11, 3), '#8f4a62', 'cloth'), B((0, 6, 1), (3, 5, 12), '#8f4a62', 'cloth'), B((13, 6, 1), (3, 5, 12), '#8f4a62', 'cloth'), B((3, 6, 2), (10, 2, 10), '#e8cd9b', 'cloth')], text='It fits. That is the whole trick of it.', look='cloth', hard=.6)
station('potted_bean', 'Potted Bean', [B((5, 0, 5), (6, 6, 6), '#b5603f', 'plain'), B((7.4, 6, 7.4), (1.2, 12, 1.2), '#5e8f3e', 'plain'), B((4, 10, 7), (4, 1, 3), '#a7cf62', 'plain'), B((8, 14, 6), (4, 1, 3), '#a7cf62', 'plain'), B((7, 17, 7), (3, 1, 3), '#a7cf62', 'plain')], text='It leans towards whoever talks.', look='smooth', hard=.4)
station('wall_clock', 'A Clock That Is Right', [B((4, 0, 5), (8, 23, 7), DARK, 'wood'), B((3, 23, 4), (10, 9, 9), DARK, 'wood'), B((4.5, 24, 3.4), (7, 7, 1), CHALK, 'plain'), B((7.6, 27, 3), (.8, 3, .6), INK, 'plain'), B((7.6, 27, 3), (2.6, .8, .6), INK, 'plain'), B((6.5, 5, 4.6), (3, 3, 1), BRASS, 'metal')], text='HALF PAST does not come into rooms with this in them.', look='planks', hard=.6)
station('bath_tub', 'Tub', [B((0, 2, 2), (16, 2, 12), CHALK, 'plain'), B((0, 4, 2), (2, 8, 12), CHALK, 'plain'), B((14, 4, 2), (2, 8, 12), CHALK, 'plain'), B((2, 4, 2), (12, 8, 2), CHALK, 'plain'), B((2, 4, 12), (12, 8, 2), CHALK, 'plain'), B((2, 4, 4), (12, 6, 8), '#8fd0ea', 'spots'), B((1, 0, 3), (2, 2, 2), BRASS, 'metal'), B((13, 0, 11), (2, 2, 2), BRASS, 'metal')], use='bath', look='smooth', hard=.6)

TAPS = dict(wet=('Cress Basin', '#5aa9d6', 'raincress'), cold=('Warm Scuttle', FORGE, 'kiln_coal'), road=('Wool Fence', '#efe6d0', 'waywool'), night=('Moth Loom', '#8f7fd6', 'moth_silk'),
            bone=('Rib-Apple Crate', '#c94a3e', 'rib_apple'), tide=('Tide Net', '#b9d6d9', 'tide_salt'), proof=('Scrap Bin', '#aeb9c4', 'tack_scrap'))
for id, (name, c, _) in TAPS.items():
    station(f'tap_{id}', name, [B((1, 0, 1), (14, 2, 14), DARK, 'wood'), B((1, 2, 1), (14, 7, 1), PINE, 'wood'), B((1, 2, 14), (14, 7, 1), PINE, 'wood'), B((1, 2, 1), (1, 7, 14), PINE, 'wood'), B((14, 2, 1), (1, 7, 14), PINE, 'wood'), B((2, 2, 2), (12, 5, 12), c, 'spots'), B((4, 7, 4), (5, 2, 5), c, 'spots'), B((8, 7, 8), (4, 3, 4), c, 'spots')], use='tap', light=5, hard=-1, drops=None)

# --- items ------------------------------------------------------------------------------------------------------------
item('loupe', 'Loupe', 'lamp', [BRASS, '#bfe3f5', DARK], 'Use: shows unfinished things nearby. Hold it in the Workshop and they glow.', kind='tool', use='loupe', stack=1)
item('gate_key', 'Gate Key', 'key', [BRASS, LINE, '#fff3cf'], 'Turn it in the air, anywhere. It only knows one door, and that is home.', kind='tool', use='gate_key', stack=1)
item('kite', 'Kite', 'leaf', ['#e06a4a', CHALK, DARK], 'Use: lifts you off your feet. Coming down is optional for ten seconds.', kind='tool', use='kite', stack=1)
item('blank_tag', 'Blank Tag', 'tag', [CHALK, BRASS], 'For something that has no name yet.')
item('heart_plate', 'Heart Plate', 'seal', [FORGE, '#ffd06a', IRON], 'Warm. It belongs in the forge. It has been in somebody else for a while.', kind='key', stack=1)
item('master_rivet', 'Master Rivet', 'button', ['#d8dde2', BRASS, IRON], 'Holds two things that did not want to be held.')
item('tacksteel', 'Tacksteel', 'ingot', ['#8f9daa', '#c5d0d9', '#5d6975'], 'Takes on the nature of whatever it touches.')
item('tack_scrap', 'Dropped Tacks', 'dust', ['#aeb9c4', '#6f7b88'], 'Three handfuls make a bar.')
item('last_part', 'Last Part', 'pin', [BRASS, '#ffe39a'], 'A small brass pin. It is what a thing leaves behind when it is finished.')
item('glue', 'Glue', 'jar', ['#f0e3b8', '#d9c78e', DARK], 'NOT HIS, says the tag.')
item('steel_shaving', 'Steel Shaving', 'thread', ['#c5d0d9', '#8f9daa'], 'Curly, and sharper than it looks.')
item('clay_lump', 'Lump of Good Clay', 'stone', ['#b5745a', '#d49a7c'], 'It was hoping to be a jar.')
item('ink_drop', 'Drop of Ink', 'gem', [INK, '#4a5a80'], 'Enough for one more word.')
item('hare_tuft', 'Tuft of Half a Hare', 'feather', ['#c9ad86', '#efe3cc'])
item('kiln_coal', 'Kiln Coal', 'stone', ['#3a3432', FORGE, '#ffb45a'], 'Stays warm in a pocket. Do not keep it in a paper pocket.')
item('waywool', 'Road Wool', 'cloth', ['#efe6d0', '#cdbf9e'], 'Combed off a fence by sheep who were passing through.')
item('moth_silk', 'Moth Silk', 'thread', ['#d8d0f0', '#8f7fd6'], 'Only spins in the evening.')
item('tide_salt', 'Tide Salt', 'dust', ['#e8f2f4', '#b9d6d9'], 'Left behind each dawn, in neat little rows.')
item('cutting', 'A Bean Cutting', 'seed', ['#5e8f3e', '#a7cf62'], 'LAST BUT ONE wrapped it in a wet sock. It would like to be somewhere.', kind='key')
for id, name, shape, c, lore in (
        ('pump_handle', 'Pump Handle', 'tool', [IRON, PINE], 'ONE SHORT, says the tag.'), ('stove_door', 'Stove Door', 'tool', ['#2f3237', FORGE], 'Somebody used it as a tray.'),
        ('crane_hook', 'Crane Hook', 'hook', [IRON, '#8f9daa'], 'As big as your arm. Your whole arm.'), ('catapult_cord', 'Catapult Cord', 'cord', ['#c9a35c', '#8a6a34'], 'Hums when you pull it.'),
        ('brass_valve', 'Brass Valve', 'gear', [BRASS, '#ffe39a'], 'Lefty loosey. The rest of the tag is wet.'), ('cart_wheel', 'Cart Wheel', 'gear', [DARK, PINE], 'NOT THAT ONE, says the tag. It does not say which one.'),
        ('long_rope', 'Long Rope', 'cord', [PINE, DARK], 'Long enough. That is rare in a rope.')):
    item(id, name, shape, c, lore, kind='key')
item('pot_lid', 'Pot Lid', 'cup', [IRON, '#8f9daa'], 'Give it to a Gluepot. They calm down at once.')
item('peg', 'Peg', 'pin', [PINE, DARK], 'Give it to a Snapline, so it has something to hold on to.')
item('whetstone', 'Whetstone', 'stone', ['#8b8d80', '#b7b9ac'], 'Give it to a Blunt. It has waited so long to be useful.')
item('twin_cup', 'A Second Cup', 'cup', [CHALK, BRASS], 'SPARE, says the tag. So does the other one.', kind='key')
item('twin_tray', 'A Second Tray', 'seal', [BRASS, '#ffe39a'], 'SPARE, says the tag.', kind='key')
item('twin_key', 'A Winding Key', 'key', [BRASS, IRON], 'SPARE, says the tag. It is for a back you cannot reach yourself.', kind='key')
item('postcard', 'One-Armed Postcard', 'letter', [CHALK, '#5aa9d6'], 'The writing slopes. "Bean is up. Small ones eat. Do not thank me."', kind='letter')

item('drawer_label', 'A Drawer Label', 'tag', [CHALK, BRASS], 'In a very small hand: "WARM. DRY. PLEASE KNOCK." The back says thank you.', kind='letter')
item('first_seam', 'The First Seam', 'thread', ['#c94a3e', CHALK], 'A bit of red thread, bitten off. It held the very first one together, and everybody wanted a piece.', kind='letter')

food('bench_stew', 'Bench Stew', 'bowl', ['#b0713a', '#e0a45a', DARK], 9, 1.0, [('regeneration', 8, 0)], 'Whatever is left. Set it on the bench table and it feeds everyone nearby.')
food('cress_roll', 'Raincress Roll', 'bread', ['#d9a55c', '#5fa56a'], 6, .8, [('jump_boost', 60, 0)], 'Tastes the way a wet garden smells.')
food('beans_on_a_rung', 'Beans on a Rung', 'bowl', ['#a7cf62', '#e06a4a', PINE], 7, .8, [('haste', 90, 0)], 'You eat your way up.')
food('rib_apple', 'Rib-Apple', 'fruit', ['#c94a3e', '#e9e2cf', '#56733f'], 4, .8, [('regeneration', 5, 1)], 'Crunches twice.')
food('salted_scone', 'Salted Scone', 'bread', ['#e3c48c', '#e8f2f4'], 5, 1.0, [('resistance', 30, 0)], 'SPARE makes them to a formula.')
food('cupmoss_tea', 'Cupmoss Tea', 'cup', ['#7f9a4a', CHALK], 2, .6, [('speed', 60, 0), ('night_vision', 60, 0)], 'Grows in its own cup. Saves washing up.')

family('genesis', 'Genesis', 'tack', ['#c5d0d9', PINE, LINE, BRASS], metal='tacksteel', boss='master_rivet', puzzle='last_part', text='A blank with two seats. What sits in them is what the weapon does.',
       sword='Two-Seat Blade', bow='Sooner and Later', staff='Compass Staff', daggers='First and Second', hammer='Knock-Down', catalyst='Helping Hand')
armour('apron', 'The Apron', [DARK, PINE, IRON], heavy='Plated Apron', medium='Tool Vest', light='Smock and Sleeves', effect='apron', text='One hit in eight is caught by a pocket.')
accessory('pocket_loupe', 'Pocket Loupe', 'ring', [BRASS, '#bfe3f5'], slot='amulet', effect='pocket_loupe', text='Outlines unfinished things of the Workshop near you, in every world. The first hit on an unhurt enemy counts more.')
accessory('two_cup_flask', 'Two-Cup Flask', 'flask', [CHALK, BRASS], slot='belt', effect='two_cups', text='When you are low, a sip every five seconds. A friend nearby gets half of it. Alone, you get both cups.')
accessory('spirit_level', 'Spirit Level', 'charm', [PINE, '#a7e05a', BRASS], effect='spirit_level', text='If a hit knocks you off, you are pulled back toward where you last stood. Falling hurts half as much.')

# --- weapons there is only one of -------------------------------------------------------------------------------------
relic('tagalong', 'The Tag-Along', 'flail', ['#44484f', '#8a8f96', FORGE], skill='Come Along, Then', cooldown=170, text='Throw the anvil and it takes you with it. Where you both land, the floor gives way. Every third hit rings.', lore='NEARLY wore it on one shoulder. It was not a good fit for either of them.',
      model=[B((-1, -6, -1), (2, 16, 2), DARK, 'wood'), B((-1.5, 9, -1.5), (3, 3, 3), BRASS, 'metal'), *[B((-.8 + (i % 2) * .4, 12 + i * 2.4, -.8 + ((i + 1) % 2) * .4), (1.6, 2, 1.6), '#8a8f96', 'metal') for i in range(5)], B((-4, 24, -3), (8, 3, 6), '#33363b', 'metal'), B((-2.4, 27, -2), (4.8, 3, 4), '#33363b', 'metal'), B((-6, 30, -4), (14, 5, 8), '#44484f', 'metal'), B((8, 31, -2), (4, 3, 4), '#44484f', 'metal'), B((-6, 34.6, -4), (14, .6, 8), FORGE, 'glow', True), B((-1, 23, -3.4), (3, 4, .6), CHALK, 'letters')])
relic('oven_door', 'The Oven Door', 'shield', ['#a4553a', COPPER, '#ffa03c'], skill='Open It', cooldown=200, text='Whatever you parry goes into the oven. Open the door and all of it comes out in front of you, at once and very hot.', lore='DONE, says the front. The other side disagrees.',
      model=[B((-9, 0, -1), (18, 22, 3), '#a4553a', 'metal'), B((-10, -1, -2), (20, 2, 5), COPPER, 'metal'), B((-10, 21, -2), (20, 2, 5), COPPER, 'metal'), B((-10, 0, -2), (2, 22, 5), COPPER, 'metal'), B((8, 0, -2), (2, 22, 5), COPPER, 'metal'), B((-5, 9, -2.4), (10, 7, 2), '#ffa03c', 'glow', True), *[B((x, 9, -3), (1, 7, 1), IRON, 'metal') for x in (-3, 0, 3)], B((6, 4, -4), (1.6, 8, 2), BRASS, 'metal'), B((-6, 3, -2.4), (9, 4, 1), CHALK, 'letters'), B((-1, 6, 2), (2, 8, 2), DARK, 'wood')])
relic('other_down', 'The Other Down', 'spear', [BRASS, CHALK, '#5a86b0'], skill='That Way Down', cooldown=220, text='For three seconds you fall upwards. Strike from up there, every thrust reaches the floor. Then you come back, hard. Hits from above count half again.', lore='A plumb line that points at the ceiling, and means it.',
      model=[B((-1, -14, -1), (2, 38, 2), PINE, 'wood'), B((-1.6, -4, -1.6), (3.2, 5, 3.2), '#5a86b0', 'cloth'), B((-2, 24, -2), (4, 2, 4), BRASS, 'metal'), B((-3, 26, -3), (6, 5, 6), BRASS, 'metal'), B((-2, 31, -2), (4, 5, 4), BRASS, 'metal'), B((-1, 36, -1), (2, 5, 2), CHALK, 'metal'), B((-.4, 26, 3), (.8, .8, 6), CHALK, 'plain'), B((-.4, 26, 8.4), (.8, 12, .8), CHALK, 'plain'), B((-1.4, 38, 7.4), (2.8, 3, 2.8), '#c94a3e', 'metal')])
relic('winding_keys', 'Do Not Wind These', 'daggers', [BRASS, '#c94a3e', '#ffe39a'], skill='Let Go', cooldown=150, text='Every hit winds you up, and you get faster. Let go and you spin until it has all run out. At twenty turns it lets go by itself.', lore='The tag is on the other key.',
      model=[B((-1, -4, -1), (2, 9, 2), '#c94a3e', 'cloth'), B((-2, 5, -2), (4, 2, 4), BRASS, 'metal'), B((-1, 7, -1), (2, 11, 2), BRASS, 'metal'), B((-7, 18, -1), (6, 10, 2), BRASS, 'metal'), B((1, 18, -1), (6, 10, 2), BRASS, 'metal'), B((-5.4, 20, -1.4), (3, 6, 2.8), '#5a3a16', 'plain'), B((2.4, 20, -1.4), (3, 6, 2.8), '#5a3a16', 'plain'), B((-1, 18, -1), (2, 12, 2), '#ffe39a', 'glow', True), B((1, 8, -.6), (3, 1.4, 1.2), BRASS, 'metal'), B((1, 11, -.6), (4, 1.4, 1.2), BRASS, 'metal')])
relic('house_brush', 'The House Brush', 'greatsword', [PINE, '#5a86b0', '#c94a3e', '#f3d36a'], skill='Second Coat', cooldown=190, text='Swings leave paint on the ground. Blue is slow, red burns, and yellow is quick, but only for you. The second coat sets all of it off.', lore='Do not lean on anything for an hour.',
      model=[B((-1.5, -8, -1.5), (3, 26, 3), PINE, 'wood'), B((-1.6, -9, -1.6), (3.2, 2, 3.2), '#c94a3e', 'plain'), B((-6, 18, -2), (12, 4, 4), DARK, 'wood'), B((-7, 22, -2.4), (14, 4, 4.8), '#b8c0c8', 'metal'), B((-7, 26, -2), (14, 10, 4), '#efe3cc', 'fur'), B((-7, 32, -2.2), (5, 6, 4.4), '#5a86b0', 'glow', True), B((-2, 32, -2.2), (5, 5, 4.4), '#c94a3e', 'glow', True), B((3, 31, -2.2), (4, 6, 4.4), '#f3d36a', 'glow', True), B((-5, 28, -2.4), (2, 4, 1), '#5a86b0', 'plain')])
relic('exactly_one_ruler', 'Exactly One Ruler', 'sword', ['#e8cd9b', INK, '#c94a3e'], skill='From Here to There', cooldown=130, text='The shortest way is a straight line. You take it, up to sixteen steps, and whoever stood on it is cut to length.', lore='It was holding down one corner of a cottage, so that the crane would not fall over.',
      model=[B((-1.6, -7, -1), (3.2, 7, 2), '#c94a3e', 'cloth'), B((-3, 0, -1.4), (6, 2, 2.8), BRASS, 'metal'), B((-2.2, 2, -.6), (4.4, 34, 1.2), '#e8cd9b', 'wood'), B((1.8, 2, -.8), (.8, 34, 1.6), BRASS, 'metal'), *[B((-2.4, 4 + 3 * i, -.8), (2.6 if i % 2 else 1.6, .7, 1.6), INK, 'plain') for i in range(10)], B((-1.2, 36, -.6), (2.6, 1.4, 1.2), '#c94a3e', 'plain')])

# --- to be proud of ---------------------------------------------------------------------------------------------------
feat('home_owner', 'My Own Door', 'Open the door with your name on it')
feat('room_four', 'Enough Room for a Pond', 'Let your room grow as far as it goes', title='the Settled')
feat('ground', 'Mine, From Here to Here', 'Put a ribbon on a plot of ground')
feat('scholar', 'Bring One of Everything', 'Lay fifty different finds on the research desk', title='the Thorough', count=50)
feat('post', 'It Gets There, Mostly', 'Send three parcels', count=3)
feat('merchant', 'Buy Low, Sell to Stoke', 'Earn 500 Copper Marks at a price board', title='of the Good Prices', count=500)
feat('ten_feet', 'Nobody Told the Kettle', 'Have a bath in somebody else\'s kettle', secret=True)
feat('counterweight', 'Do Not Get Up All at Once', 'Visit the people who hold down the other end', secret=True)
feat('whale', 'He Sneezed', 'Leave a whale by the top', secret=True)
feat('all_seven', 'It Has Everything It Needs', 'Finish all seven isles', title='the Finisher')
feat('plane_gold', 'Folded Properly', 'Fly the paper round in under 60 seconds', title='the Well Folded')
feat('hands', 'Two Hundred of the Best', 'Show a dummy 200 damage in one second')
record('plane', 'The paper round', unit='seconds', low=True)
record('dummy', 'Best second on a dummy', unit='damage')
record('proving', 'Rounds in a row at the Proving Bell', unit='rounds')

for id, name, text in (('shed', 'a Shed', 'Put things in it. Then put things in front of those things.'), ('well', 'a Well', 'The water is included.'), ('stall', 'a Stall', 'You will need something to shout.'), ('pergola', 'a Pergola', 'A roof with the roof left out.'), ('watch', 'a Watchtower', 'For seeing who it is before they knock.'), ('fountain', 'a Fountain', 'It goes up, and thinks better of it.')):
    item(f'plan_{id}', f'Blueprint: {name}', 'map', ['#4a7fb0', CHALK, BRASS], text + ' Use it on empty ground you may build on.', use=f'plan_{id}', stack=1)

# --- recipes and chests -----------------------------------------------------------------------------------------------
for out, n, *ins in (
        ('tacksteel', 1, 'tack_scrap*3'), ('tacksteel', 2, 'iron_ingot*2', 'steel_shaving*1', 'glue*1'), ('loupe', 1, 'glass*1', 'copper_ingot*1', 'stick*1'), ('gate_key', 1, 'last_part*2', 'tacksteel*2', 'chalk_stick*1'), ('kite', 1, 'minecraft:paper*4', 'stick*2', 'string*3'),
        ('pine_board', 8, 'oak_planks*4', 'chalk_stick*1'), ('pine_board', 4, 'pine_heartwood*1'), ('blueprint_tile', 8, 'minecraft:paper*4', 'blue_dye*1'), ('drawn_board', 8, 'minecraft:paper*4', 'chalk_stick*2'), ('chalk_plaster', 8, 'calcite*4', 'chalk_stick*1'), ('chalk_step', 8, 'chalk_stick*4', 'minecraft:paper*1'),
        ('riveted_beam', 4, 'iron_ingot*2', 'tack_scrap*1'), ('patched_copper', 4, 'copper_ingot*4', 'glue*1'), ('skylight', 4, 'glass*4', 'iron_nugget*2'), ('moss_brick', 4, 'stone_bricks*4', 'cupmoss*1'), ('shingle', 8, 'brick*4', 'glue*1'), ('paper_lamp', 2, 'minecraft:paper*3', 'torch*1', 'stick*1'),
        ('garden_bed', 1, 'pine_board*3', 'dirt*2'), ('trophy_shelf', 1, 'chalk_plaster*3', 'copper_ingot*1'), ('drawers', 2, 'pine_board*4', 'copper_ingot*1'), ('sawdust', 4, 'pine_board*1'),
        ('pot_lid', 1, 'bowl*1', 'iron_nugget*2'), ('peg', 4, 'stick*2', 'chalk_stick*1'), ('whetstone', 1, 'flint*1', 'cobblestone*2'), ('blank_tag', 2, 'minecraft:paper*1', 'string*1'), ('string', 4, 'waywool*1'), ('white_wool', 1, 'waywool*4'), ('string', 8, 'moth_silk*1'), ('blaze_powder', 1, 'kiln_coal*2'),
        ('painted_steel', 4, 'riveted_beam*4', 'yellow_dye*1'), ('lattice', 4, 'riveted_beam*2'), ('brass_trim', 4, 'copper_ingot*3', 'gold_nugget*3'), ('patchwork', 4, 'white_wool*2', 'red_wool*1', 'blue_wool*1'), ('ruled_paper', 8, 'minecraft:paper*4', 'ink_drop*1'), ('cork_board', 4, 'pine_board*2', 'sawdust*2'),
        ('floor_lamp', 1, 'paper_lamp*1', 'iron_ingot*1', 'stick*2'), ('armchair', 1, 'pine_board*3', 'white_wool*3'), ('potted_bean', 1, 'flower_pot*1', 'ladder_beans*1'), ('big_pencil', 1, 'stick*3', 'coal*1', 'flower_pot*1'), ('wall_clock', 1, 'clock*1', 'pine_board*4'), ('bath_tub', 1, 'copper_ingot*3', 'chalk_plaster*4', 'water_bucket*1'), ('ship_bottle', 1, 'glass_bottle*1', 'stick*2', 'minecraft:paper*1'),
        ('chalk_stick', 4, 'chalk_rock*1'), ('black_dye', 2, 'ink_drop*1'), ('last_part', 1, 'gold_ingot*1', 'tacksteel*1'),
        ('pocket_loupe', 1, 'loupe*1', 'last_part*3', 'tacksteel*2'), ('two_cup_flask', 1, 'glass_bottle*2', 'last_part*3', 'glue*2'), ('spirit_level', 1, 'pine_board*2', 'last_part*3', 'glass_bottle*1')):
    recipe(out, n, *ins)
for out, n, *ins in (('bench_stew', 2, 'bowl*2', 'raincress*2', 'carrot*1', 'potato*1'), ('cress_roll', 2, 'bread*1', 'raincress*2'), ('beans_on_a_rung', 1, 'bowl*1', 'ladder_beans*2'), ('salted_scone', 3, 'wheat*3', 'tide_salt*1'), ('cupmoss_tea', 1, 'cupmoss*2', 'glass_bottle*1')):
    recipe(out, n, *ins, at='cook')

PARTS = [('pot_lid', 1, 1, .4), ('peg', 1, 3, .5), ('whetstone', 1, 1, .3), ('chalk_stick', 1, 4, .6), ('pine_board', 4, 12, .7)]
loot('jetty', [('pine_board', 16, 16, 1), ('bread', 3, 3, 1), ('chalk_stick', 4, 4, 1), ('peg', 2, 2, 1)])
loot('parts', PARTS + [('glue', 1, 2, .4), ('tack_scrap', 2, 6, .6), ('last_part', 1, 1, .2), ('cart_wheel', 1, 1, .15), ('long_rope', 1, 1, .15)])
loot('kitchen', [('cress_roll', 2, 4, 1), ('cupmoss_tea', 1, 2, .6), ('wheat', 3, 8, .7), ('bowl', 2, 4, 1), ('potato', 2, 5, 1), ('carrot', 2, 5, 1)])
loot('pantry', [('pantry:builders_lunch', 2, 2, 1), ('pantry:glue_bomb', 2, 2, .7), ('pantry:wall_card', 3, 3, .7), ('pantry:block_paint', 1, 1, .5), ('pantry:copy_stamp', 1, 1, .1)])
loot('attic', [('blank_tag', 1, 2, .8), ('kite', 1, 1, 1), ('minecraft:paper', 3, 8, .8), ('last_part', 1, 2, .6), ('string', 2, 6, .6)])
loot('drawer', [('ink_drop', 1, 3, .7), ('hare_tuft', 1, 2, .5), ('last_part', 1, 2, .5), ('chalk_stick', 2, 6, .8), ('tacksteel', 1, 3, .4), ('blank_tag', 1, 1, .4)])
loot('isle', PARTS + [('last_part', 1, 2, .6), ('tack_scrap', 2, 6, .7), ('gold_ingot', 1, 2, .3)])
loot('under', [('tacksteel', 2, 4, 1), ('last_part', 2, 3, 1), ('golden_apple', 1, 1, .4), ('ink_drop', 2, 5, .7)])
loot('yard', PARTS + [('iron_ingot', 2, 6, .8), ('bench_stew', 1, 2, .8), ('copper_ingot', 2, 6, .6)])

loot('cloud', [('last_part', 2, 3, 1), ('gold_ingot', 2, 5, 1), ('golden_apple', 1, 1, .6), ('potted_bean', 1, 1, 1), ('tacksteel', 2, 4, .8)])
loot('stove', [('kiln_coal', 6, 12, 1), ('iron_ingot', 4, 9, 1), ('salted_scone', 3, 6, 1), ('globe_sun', 1, 1, .5)])
loot('inn', [('coin', 12, 30, 1), ('waybread', 3, 6, 1), ('saddle', 1, 1, .4), ('globe_road', 1, 1, .5), ('emerald', 2, 6, .8)])
loot('dream', [('moth_silk', 4, 9, 1), ('experience_bottle', 4, 9, 1), ('globe_sleep', 1, 1, .5), ('last_part', 1, 3, 1)])
loot('skull', [('rib_apple', 4, 9, 1), ('bone_block', 4, 12, 1), ('globe_bone', 1, 1, .5), ('diamond', 1, 2, .6)])
loot('whale', [('tide_salt', 6, 14, 1), ('nautilus_shell', 1, 3, .7), ('heart_of_the_sea', 1, 1, .15), ('ship_bottle', 1, 1, 1), ('globe_moon', 1, 1, .5), ('coin', 8, 20, 1)])
loot('desk', [('big_pencil', 1, 1, 1), ('tacksteel', 3, 7, 1), ('firework_rocket', 6, 16, 1), ('globe_peak', 1, 1, .5), ('last_part', 2, 3, 1)])
loot('counterweight', [('exactly_one_ruler', 1, 1, 1), ('big_pencil', 1, 1, 1), ('iron_nugget', 12, 30, 1)])
loot('globe', [('globe_home', 1, 1, 1), ('last_part', 3, 5, 1), ('master_rivet', 1, 1, .5), ('gold_ingot', 3, 7, 1)])
loot('saucer', [('master_rivet', 1, 1, .5), ('last_part', 2, 4, 1), ('cupmoss_tea', 3, 6, 1), ('coin', 15, 35, 1), ('golden_apple', 1, 1, .5), ('tacksteel', 2, 5, 1)])
loot('tall_drawer', [('master_rivet', 1, 1, .5), ('kite', 1, 1, .5), ('last_part', 2, 4, 1), ('diamond', 1, 3, .6), ('coin', 15, 35, 1), ('globe_home', 1, 1, .3)])
loot('paint', [('master_rivet', 1, 1, .5), ('ink_drop', 4, 9, 1), ('last_part', 2, 4, 1), ('coin', 15, 35, 1), ('patchwork', 6, 16, 1), ('enchanted_book', 0, 0, 1) if False else ('experience_bottle', 4, 9, .8)])

# --- creatures --------------------------------------------------------------------------------------------------------
def trestle(done=False):
    legs = [P(f'leg_{a}{b}', (x, 16, z), [B((-1.5, -16, -1.5), (3, 16, 3), PINE, 'wood'), B((-2, -16, -2), (4, 2, 4), DARK, 'wood'), B((-2, -4, -2), (4, 3, 4), DARK, 'wood')], rot=(z * .7, 0, -x * .7), role='leg') for a, x in (('r', -9), ('l', 9)) for b, z in (('f', -8), ('b', 8))]
    rails = [B((-9, -2, -9), (18, 2, 2), DARK, 'wood'), B((-9, -2, 7), (18, 2, 2), DARK, 'wood'), B((-10, -5, -8), (2, 2, 16), DARK, 'wood'), B((8, -5, -8), (2, 2, 16), DARK, 'wood')]
    top = [B((-13, 0, -12), (26, 2, 24), PINE, 'wood'), B((-10, 2, -13), (20, .6, 26), '#c94a3e', 'stripes'), B((-3, 2.6, -2), (4, 5, 4), '#5a86b0', 'plain'), B((-2, 7, -1), (2, 4, 2), '#e8c15a', 'fur')] if done else wire(-13, 0, -12, 26, 2, 24)
    return [P('body', (0, 16, 0), rails + top + EYES(-3, -10.4, 3, INK if done else LINE), role='body'), *legs] + ([] if done else [TAG(9, 16, -10)])


def gluepot(done=False):
    pot = [B((-8, 0, -8), (16, 11, 16), '#5d5048', 'metal'), B((-9, 2, -9), (18, 6, 18), '#6b5c52', 'metal'), B((-9, 11, -9), (18, 2, 18), '#40372f', 'metal'), B((-7, 9.5, -7), (14, 3, 14), '#f0e3b8', 'spots'), B((-8.6, 3, -10), (3, 9, 1.5), '#f0e3b8', 'plain'), B((4, 6, -10), (2, 6, 1.5), '#f0e3b8', 'plain')]
    lid = [B((-8.5, 13, -8.5), (17, 2, 17), IRON, 'metal'), B((-5, 15, -5), (10, 2, 10), IRON, 'metal'), B((-1.5, 17, -1.5), (3, 3, 3), BRASS, 'metal')] if done else wire(-8.5, 15, -8.5, 17, 2, 17)
    return [P('body', (0, 4, 0), pot + lid + [B((s * 3 - 1.5, 4, -9.8), (3, 4, 1), CHALK, 'plain') for s in (-1, 1)] + [B((s * 3 - .5, 4.4, -10.2), (1, 2, 1), INK, 'plain') for s in (-1, 1)], role='bob')] + [P(f'leg_{i}', (x, 4, z), [B((-2, -4, -2), (4, 5, 4), '#40372f', 'metal')], role='leg') for i, (x, z) in enumerate(((-6, -5), (6, -5), (-6, 5), (6, 5)))] + ([] if done else [TAG(9.5, 13, -4)])


def snapline(done=False):
    out = []
    for s, a in ((-1, 'r'), (1, 'l')):
        out.append(P(f'spool_{a}', (s * 13, 8, 0), [B((-3, -8, -3), (6, 2, 6), DARK, 'wood'), B((-3, 5, -3), (6, 2, 6), DARK, 'wood'), B((-2, -6, -2), (4, 11, 4), CHALK, 'stripes'), *[B((q * 1.4 - .6, 0, -2.8), (1.2, 2, 1), INK, 'plain') for q in (-1, 1)]], role='bob'))
        out.append(P(f'leg_{a}', (s * 13, 1, 0), [B((-1, -1, -4), (2, 1, 5), DARK, 'wood')], role='leg'))
    wash = [B((-9, -6, -.4), (6, 7, .8), '#c94a3e', 'cloth'), B((-1, -4, -.4), (3, 5, .8), CHALK, 'cloth'), B((3, -4, -.4), (3, 5, .8), CHALK, 'cloth'), B((7.5, -7, -.4), (4, 8, .8), '#5a86b0', 'stripes')] if done else []
    return [P('body', (0, 9, 0), [B((-11, 0, -.4), (22, .8, .8), CHALK if done else LINE, 'glow', not done)] + wash, role='sway'), *out] + ([] if done else [P('peg', (0, 0, -7), wire(-1, 0, -1, 2, 7, 2))])


def hare(front=True, back=True, blue=True):
    F, C = '#c9ad86', '#efe3cc'; out = []; seam = [B((-4, 0, -.5), (8, 9, 1), LINE, 'glow', True)] if front != back else []
    if front:
        out += [P('body', (0, 7, 0), [B((-4, 0, -9), (8, 9, 9), F, 'fur'), B((-3.5, -.5, -8), (7, 3, 8), C, 'fur')] + seam + (wire(-4, 0, 1, 8, 9, 9) if not back else []), role='body'),
                P('head', (0, 14, -8), [B((-3.5, -1, -6), (7, 7, 7), F, 'fur'), B((-2, -1, -7.4), (4, 3, 2), C, 'fur'), B((-.7, 1.4, -8), (1.4, 1, 1), '#c56a6a', 'plain')] + [B((s * 3.5 - (.6 if s > 0 else .4), 2.4, -4), (1, 2.4, 2), INK, 'plain') for s in (-1, 1)], role='head')]
        out += [P(f'ear_{a}', (s * 1.8, 20, -5), [B((-1.2, 0, -.6), (2.4, 11, 1.2), F, 'fur'), B((-.7, 1, -.9), (1.4, 8, .6), '#e2a8a0', 'fur')], rot=(-8, 0, -s * 9), role='ear') for s, a in ((-1, 'r'), (1, 'l'))]
        out += [P(f'leg_f{a}', (s * 2.6, 7, -6), [B((-1.3, -7, -1.3), (2.6, 8, 2.6), F, 'fur'), B((-1.4, -7, -2.4), (2.8, 1.6, 3.6), C, 'fur')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]
    if back:
        out += [P('rump', (0, 7, 0), [B((-4.5, 0, 0), (9, 10, 10), F, 'fur'), B((-3.5, -.5, 0), (7, 3, 8), C, 'fur')] + ([B((-4.5, 0, -.6), (9, 10, 1), LINE, 'glow', True)] + wire(-4, 0, -10, 8, 9, 9) + EYES(4, -1.2, 2, INK) if not front else []), role='body'),
                P('tail', (0, 14, 10), [B((-2, -1, 0), (4, 4, 3), '#ffffff', 'fur')], role='tail')]
        out += [P(f'leg_b{a}', (s * 3.6, 8, 5), [B((-1.7, -5, -3), (3.4, 7, 6), F, 'fur'), B((-1.5, -8, -5), (3, 3, 8), C, 'fur')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]
    return out


def mite(done=False):
    if done: return [P('body', (0, 0, 0), [B((-6, 0, -6), (12, 14, 12), '#b5603f', 'spots'), B((-7, 3, -7), (14, 8, 14), '#c5704a', 'stripes'), B((-4, 14, -4), (8, 3, 8), '#9a4f33', 'plain'), B((-5, 17, -5), (10, 2, 10), '#c5704a', 'plain'), B((-3, 18.5, -3), (6, 4, 6), '#5fa56a', 'fur')] + EYES(6, -7.6, 3, INK), role='bob')]
    C = '#b5745a'; return [P('body', (0, 9, 0), [B((-8, -6, -6), (16, 12, 12), C, 'spots'), B((-6, -8, -6), (12, 16, 12), C, 'spots'), B((-6, -6, -8), (12, 12, 16), C, 'spots'), B((4, 5, -3), (5, 2, 2), PINE, 'wood'), B((-9, 1, 2), (3, 4, 4), IRON, 'metal'), B((-2, 7, 3), (3, 3, 3), CHALK, 'bone'), B((-3, -9, -2), (4, 2, 5), MOSS, 'fur')], role='spin'), P('eyes', (0, 10, -8.4), EYES(0, 0, 3, CHALK) + EYES(.4, -.4, 3, INK))]


def blunt(done=False):
    S = '#dfe8ee' if done else '#8a8f96'; edge = [B((-.4, -3, -17), (.8, 2, 15), '#ffffff', 'glow', True)] if done else wire(-.8, -3.4, -17, 1.6, 2, 15)
    return [P('body', (0, 12, 0), [B((-3, -3, -4), (6, 6, 13), '#5a6a78', 'feathers'), B((-2, -2, 9), (4, 4, 6), DARK, 'wood')], role='body'), P('head', (0, 13, -4), [B((-1, -1.5, -14), (2, 5, 14), S, 'metal'), B((-.8, 0, -17), (1.6, 3, 3), S, 'metal'), B((-2.5, -2, -2), (5, 6, 4), '#5a6a78', 'feathers')] + edge + [B((s * 2.5 - (.6 if s > 0 else .4), 1, -1.4), (1, 2, 2), '#ffd45a', 'glow', True) for s in (-1, 1)], role='head')] + \
           [P(f'wing_{a}', (s * 3, 14, 0), [B((0 if s > 0 else -13, 0, -4), (13, 1, 8), S, 'metal'), B((0 if s > 0 else -9, -.4, 3), (9, 1, 4), '#5a6a78', 'feathers')], role='wing') for s, a in ((-1, 'r'), (1, 'l'))] + [P(f'leg_{a}', (s * 2, 9, 4), [B((-.5, -5, -.5), (1, 5, 1), DARK, 'wood')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]


mob('trestle', 'Trestle', trestle(), hurts='light', hits=4, speed=.85, attacks=[atk('melee', 20, 55, range=3.4, arc=360, tell='KICK!')], drops=[('pine_board', 1, 4, .8), ('last_part', 1, 1, .08)], voice='wood', gesture='throw', text='Four legs and no table. Give it a plank.')
mob('dummy', 'Straw Man, Retired', [P('body', (0, 0, 0), [B((-1, 0, -1), (2, 14, 2), PINE, 'wood'), B((-5, 12, -3), (10, 12, 6), '#d9c07a', 'cloth'), B((-11, 19, -1), (22, 2, 2), PINE, 'wood'), B((-4, 24, -4), (8, 8, 8), '#e6d29a', 'cloth'), B((-2, 15, -3.4), (4, 4, 1), '#c94a3e', 'plain'), B((-5, 31, -5), (10, 2, 10), '#8a5a34', 'cloth'), B((-3, 33, -3), (6, 3, 6), '#8a5a34', 'cloth')])], hits=60, speed=0.0, move='still', voice='wood', text='He has been hit by experts. He will tell you how you did.')
mob('gluepot', 'Gluepot', gluepot(), hits=5, speed=.6, traits=['leaves:glue_spill'], attacks=[atk('shoot', 22, 70, range=12, look='glue', arc=True, speed=.9, power=.8, effect='slowness:3:2', tell='BLORP!')], drops=[('glue', 1, 2, .8), ('last_part', 1, 1, .08)], voice='slime', gesture='spit', text='A pot without a lid. Everything gets out, the temper first.')
mob('snapline', 'Snapline', snapline(), hits=3, hurts='light', speed=1.1, attacks=[atk('lines', 22, 60, range=11, count=1, length=12, width=1, tell='TWANG!', color=LINE)], drops=[('chalk_stick', 1, 3, .7), ('string', 1, 2, .6), ('last_part', 1, 1, .08)], voice='wood', gesture='grab', text='Two spools and a string at ankle height. It wants a peg to hold on to.')
mob('front_half', 'Front Half', hare(True, False), hits=3, speed=1.25, move='hop', attacks=[atk('leap', 16, 50, range=8, radius=2, tell='HOP!')], drops=[('hare_tuft', 1, 1, .6), ('rabbit', 1, 1, .5)], voice='animal', text='Jumps twice as far as it means to. Its other half is about somewhere.')
mob('back_half', 'Back Half', hare(False, True), hits=3, speed=1.25, move='hop', attacks=[atk('leap', 16, 50, range=8, radius=2, tell='THUMP!')], drops=[('hare_tuft', 1, 1, .6), ('rabbit_foot', 1, 1, .1)], voice='animal', text='Has no idea where it is going. Drive the two halves together.')
mob('kiln_mite', 'Kiln Mite', mite(), hits=5, speed=1.1, move='roll', traits=['grows', 'weak:fire', 'stuck_after_charge'], attacks=[atk('charge', 20, 60, range=11, length=11, speed=1.1, tell='SQUELCH!')], drops=[('clay_lump', 1, 2, .8), ('clay_ball', 1, 3, .6), ('last_part', 1, 1, .08)], voice='slime', gesture='shell', text='Wet clay that rolls over everything loose. Fire settles it.')
mob('blunt', 'Blunt', blunt(), hits=4, hurts='light', speed=1.1, move='fly', attacks=[atk('push', 24, 75, range=4, radius=4, power=.6, tell='SHOVE!'), atk('charge', 20, 80, range=10, length=10, power=.8, tell='NOT SHARP!')], drops=[('steel_shaving', 1, 2, .8), ('feather', 1, 2, .5), ('last_part', 1, 1, .08)], voice='metal', text='It cannot cut, so it pushes. Always towards the edge.')
mob('thumbnail', 'Thumbnail', [P('body', (0, 7, 0), [B((-5, -6, -.4), (10, 12, .8), '#fbf7ea', 'chalk'), *wire(-5, -6, -.8, 10, 12, 1.6, INK, .8), B((-3, 1, -1), (2, 3, 1), INK, 'plain'), B((1, 1, -1), (2, 3, 1), INK, 'plain'), B((-3, -3, -1), (6, 1, 1), INK, 'plain'), B((-1, 6, -.3), (1, 4, .6), INK, 'plain')], role='sway'), *[P(f'leg_{a}', (s * 3, 2, 0), [B((-.5, -2, -.5), (1, 3, 1), INK, 'plain')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]],
    hits=2, hurts='light', speed=1.3, traits=['grows'], attacks=[atk('melee', 14, 40, range=2, tell='SCRITCH!', color=INK)], drops=[('ink_drop', 1, 1, .6)], voice='paper', text='A drawing the size of a stamp. Every weak hit draws it bigger. Hit it once, properly.')

# Finished ones stay as harmless helpers. Workshop.java swaps them in.
mob('table', 'A Table, at Last', trestle(True), hits=10, mood='calm', speed=.7, voice='wood', drops=[('pine_board', 1, 2, 1)], text='Finished. Follows people about, hoping to be laid.')
mob('quiet_pot', 'Quiet Pot', gluepot(True), hits=10, mood='calm', speed=.5, voice='metal', drops=[('glue', 1, 1, 1)], text='Finished. It simmers, and nobody sticks to anything.')
mob('washing_line', 'Washing Line', snapline(True), hits=10, mood='calm', speed=.6, voice='wood', drops=[('string', 1, 2, 1)], text='Finished. The socks are not yours. They came with it.')
mob('whole_hare', 'Whole Hare', hare(), hits=8, mood='shy', speed=1.4, move='hop', voice='animal', drops=[('hare_tuft', 1, 1, .5)], text='Finished. It jumps exactly as far as it means to.')
mob('good_jar', 'Good Jar', mite(True), hits=10, mood='calm', speed=.5, move='hop', voice='stone', drops=[('clay_lump', 1, 1, 1)], text='Finished. There is a fern in it already.')
mob('carver', 'Carver', blunt(True), hits=10, mood='calm', move='fly', voice='metal', drops=[('steel_shaving', 1, 1, 1)], text='Finished. Carves small ducks out of anything you leave lying about.')

mob('sawhorse', 'Sawhorse', [P('body', (0, 13, 0), [B((-3, 0, -11), (6, 5, 22), PINE, 'wood'), B((-3.4, 4, -4), (7, 2, 9), '#c94a3e', 'cloth')], role='body'), P('neck', (0, 16, -10), [B((-1.5, 0, -3), (3, 9, 4), PINE, 'wood')], rot=(20, 0, 0)), P('head', (0, 24, -12), [B((-2.5, -2, -8), (5, 5, 10), PINE, 'wood'), B((-1, 3, -2), (2, 5, 2), DARK, 'fur'), B((-2.8, 0, -4), (1, 2, 2), INK, 'plain'), B((1.8, 0, -4), (1, 2, 2), INK, 'plain')], role='head'),
    P('tail', (0, 17, 11), [B((-1, -8, 0), (2, 9, 2), '#e8cd9b', 'fur')], role='tail'), *[P(f'leg_{a}{b}', (s * 2.5, 14, z), [B((-1, -14, -1.5), (2, 14, 3), DARK, 'wood')], rot=(0, 0, s * 13), role='leg') for s, a in ((-1, 'r'), (1, 'l')) for z, b in ((-8, 'f'), (8, 'b'))]],
    hits=8, mood='calm', speed=1.2, voice='wood', gesture='charge', drops=[('pine_board', 1, 3, 1)], text='Trots. Has no knees and does not miss them.')
mob('shaving', 'Shaving', [P('body', (0, 5, 0), [B((-4, -4, -2), (8, 1, 4), '#efdcb2', 'wood'), B((-4, 3, -2), (8, 1, 4), '#e8cd9b', 'wood'), B((-4, -3, -2), (1, 6, 4), '#efdcb2', 'wood'), B((3, -1, -2), (1, 4, 4), '#e8cd9b', 'wood'), B((-1, -1, -2), (5, 1, 4), '#efdcb2', 'wood'), B((-1, 0, -2), (1, 2, 4), '#e8cd9b', 'wood')], role='spin')], hits=1, mood='shy', speed=1.3, move='roll', voice='wood', drops=[('stick', 1, 2, 1)], text='A curl of wood that nests in pockets.')
mob('lampfly', 'Lampfly', floater('#ffe9a8', DARK, 6, 2, INK, glow=True), hits=1, mood='calm', move='float', voice='small', drops=[('glowstone_dust', 1, 1, .7)], text='Sits where a light is missing.')
mob('inkling', 'Inkling', [P('body', (0, 3, 0), [B((-4, 0, -4), (8, 7, 8), INK, 'plain'), B((-3, 7, -3), (6, 3, 6), INK, 'plain'), B((-1.5, 10, -1.5), (3, 3, 3), '#3a4a70', 'plain'), B((-3, 1, -4.4), (2, 2, 1), '#5a6a98', 'glow', True)], role='bob'), P('head', (0, 8, -3), [B((-1, -1, -3), (2, 1, 3), '#e0a030', 'bone'), B((-2.6, 0, -1), (1.4, 2, 1), CHALK, 'plain'), B((1.2, 0, -1), (1.4, 2, 1), CHALK, 'plain')], role='head'), *[P(f'leg_{a}', (s * 2, 3, 0), [B((-.5, -3, -.5), (1, 3, 1), '#e0a030', 'plain'), B((-1, -3, -2), (2, .6, 3), '#e0a030', 'plain')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))], *[P(f'wing_{a}', (s * 4, 9, 0), [B((0 if s > 0 else -1, -5, -2), (1, 5, 6), '#3a4a70', 'plain')], role='wing') for s, a in ((-1, 'r'), (1, 'l'))]],
    hits=2, mood='shy', speed=1.2, voice='bird', drops=[('ink_drop', 1, 2, 1)], text='A bird shaped like a drop. Leaves small footnotes.')

# --- the bigger ones --------------------------------------------------------------------------------------------------
# Share of the usual damage, per phase.
NP = (0.40, 0.25, 0.25)
boss('nearly', 'NEARLY', 'Built to be the hands of the house. Counts to five', nearly(), tip='Three machines at the edge of the yard have blue gaps. Pick up the hook, the cord and the valve that lie around, and right-click a machine: it hits him hard and stuns him. When his anvil lands, jump over the ring.', hits=120, hurts='light', arena=24, speed=.95, voice='heavy', gesture='throw', mercy=True, music='boss_workshop', start='I can count to five.', end='Six. Seven. Eight. Nine. Ten.',
     first=[('heart_plate', 1), ('master_rivet', 4), ('last_part', 3), ('tagalong', 1)], drops=[('master_rivet', 2, 2, 1), ('tack_scrap', 4, 9, 1), ('last_part', 1, 2, 1), ('tagalong', 1, 1, .12)],
     encore=[atk('custom', 36, 150, range=24, hook='borrowed_crane', tell='MIND YOUR HEAD!', color='#d6962c', say='I have borrowed the crane.'), atk('lines', 32, 110, range=18, count=5, length=18, width=2, power=.5, tell='ALL FIVE FINGERS!', color='#ffd45a')], text='He took the heart plate because it is warm. Then somebody walked in with two arms.',
     phases=[
         phase(1.0, say='That is a good arm you have. Both of them.', attacks=[atk('slam', 34, 95, range=10, radius=8, rings=1, power=round(1.2 * NP[0], 2), tell='ANVIL!', color=FORGE), atk('charge', 28, 85, range=18, length=18, speed=1.25, power=NP[0], tell='BARGE!'), atk('melee', 18, 45, range=5, arc=120, power=NP[0], tell='SWAT!')]),
         phase(.65, say='Try this one on. It is a chain. It nearly works.', attacks=[atk('custom', 30, 90, range=20, hook='haul', tell='RATTLE!', color='#c5d0d9'), atk('rain', 26, 110, range=20, count=6, radius=10, look='riveted_beam', power=round(.8 * NP[1], 2), tell='LOOSE BOLTS!'), atk('summon', 30, 900, range=30, mob='trestle', count=1, say='You. You have legs.'), atk('melee', 18, 45, range=5, arc=120, power=NP[1], tell='SWAT!')]),
         phase(.3, say='All of them. All of them at once.', attacks=[atk('slam', 42, 80, range=12, radius=7, rings=2, power=round(1.5 * NP[2], 2), tell='TIMBER!', pose='lean', color='#ffd45a'), atk('cone', 38, 120, range=11, angle=70, power=round(1.1 * NP[2], 2), tell='TOO HOT!', color='#ff7a20'), atk('melee', 22, 55, range=6, arc=360, power=NP[2], tell='WINDMILL!'), atk('custom', 30, 120, range=20, hook='haul', tell='RATTLE!', color='#c5d0d9')], traits=['stuck_after_charge'])])

miniboss('overdone', 'OVERDONE', 'A kiln that somebody finished five times', tip='Its front stops most of your damage. Run around it and hit it from behind. Fire does nothing to it.', body= [P('body', (0, 6, 0), [B((-16, 0, -16), (32, 18, 32), '#a4553a', 'stone'), B((-13, 18, -13), (26, 8, 26), '#8f4731', 'stone'), B((-9, 26, -9), (18, 6, 18), '#a4553a', 'stone'), B((-7, 3, -17), (14, 12, 2), '#1c1412', 'plain'), B((-5, 4, -17.4), (10, 8, 1), FORGE, 'glow', True), *[B((x, h, z), (6, 14 + i * 3, 6), c, 'metal') for i, (x, h, z, c) in enumerate(((-15, 17, 6, COPPER), (8, 17, 8, IRON), (-3, 31, -3, COPPER), (9, 17, -14, '#7f4a34'), (-14, 17, -13, IRON)))],
     *[B((x, 6, -18), (3, 3, 3), BRASS, 'metal') for x in (-14, 11)], B((-17, 4, -8), (2, 10, 12), IRON, 'metal'), B((15, 6, -4), (2, 9, 14), IRON, 'metal'), B((-11, 16, -17.6), (5, 5, 1), CHALK, 'letters'), B((5, 17, -17.6), (5, 5, 1), CHALK, 'letters')], role='bob'), *[P(f'leg_{i}', (x, 6, z), [B((-4, -6, -4), (8, 7, 8), IRON, 'metal')], role='leg') for i, (x, z) in enumerate(((-11, -11), (11, -11), (-11, 11), (11, 11)))]],
     speed=.6, voice='heavy', gesture='spit', traits=['immune:fire', 'front_armour'], start='DONE. DONE. DONE. DONE. DONE.', end='done.', drops=[('last_part', 2, 4, 1), ('master_rivet', 1, 1, .5), ('kiln_coal', 4, 8, 1), ('tacksteel', 2, 4, 1), ('oven_door', 1, 1, .12)], first=[('oven_door', 1)], encore=[atk('beam', 34, 140, range=18, length=18, sweep=80, ticks=50, power=.6, tell='DOOR SIX!', color=FORGE), atk('safe', 44, 260, range=22, gaps=3, radius=18, power=1.2, tell='PREHEATED!', color='#ffa03c')], text='Its front has five doors. Its back has none.',
     phases=[phase(1, [atk('cone', 30, 80, range=9, angle=70, tell='DOOR ONE!', color=FORGE), atk('rain', 28, 120, range=18, count=8, radius=9, look='magma_block', tell='CRUMBS!'), atk('shoot', 22, 70, range=18, look='kiln_coal', count=3, spread=24)]), phase(.5, [atk('cone', 24, 60, range=10, angle=110, tell='ALL DOORS!', color=FORGE), atk('slam', 32, 90, range=8, radius=8, tell='LID!'), atk('zone', 24, 130, range=14, radius=4, ticks=90, look='flame', tell='OVERCOOKED!')], say='AND ONE MORE COAT.')])

miniboss('wrong_way_up', 'WRONG WAY UP', 'Walks on the bottom of things', tip='Every step shakes boards down on you. Keep moving, and step out of the marks on the ground. Back off when it lifts a leg.', body= [P('body', (0, 30, 0), [B((-15, -4, -15), (30, 5, 30), DARK, 'wood'), B((-12, 1, -12), (24, 3, 24), PINE, 'wood'), B((-8, -10, -8), (16, 7, 16), PINE, 'wood'), *EYES(-9, -8.6, 4, '#ffd45a'), B((-3, -11, -8.4), (6, 1, 1), DARK, 'plain')], role='body'), *[P(f'leg_{i}', (x * 12, 30, z * 12), [B((-2.5, -30, -2.5), (5, 32, 5), PINE, 'wood'), B((-3.5, -30, -3.5), (7, 4, 7), IRON, 'metal'), B((-3.5, 2, -3.5), (7, 9, 7), DARK, 'wood')], rot=(z * -9, 0, x * 9), role='leg') for i, (x, z) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1)))],
     P('plumb', (0, 20, 0), [B((-.4, -9, -.4), (.8, 9, .8), CHALK, 'plain'), B((-2, -14, -2), (4, 5, 4), BRASS, 'metal')], role='sway')],
     speed=1.0, voice='wood', gesture='charge', traits=['climbs'], start='Mind your head. Or feet. Whichever is up.', end='Oh. That is the floor.', drops=[('last_part', 2, 4, 1), ('master_rivet', 1, 1, .5), ('tacksteel', 2, 4, 1), ('long_rope', 1, 1, 1), ('other_down', 1, 1, .12)], first=[('other_down', 1)], encore=[atk('push', 30, 130, range=12, radius=10, power=.9, tell='WHICH WAY IS UP?', color='#5a86b0'), atk('slam', 34, 110, range=12, radius=9, rings=3, tell='ALL FOUR LEGS!')], text='A stool as big as a barn door, and every step shakes something loose.',
     phases=[phase(1, [atk('rain', 24, 80, range=20, count=8, radius=8, look='pine_board', tell='LOOK UP!'), atk('melee', 20, 50, range=6, arc=360, tell='STOMP!'), atk('push', 26, 110, range=7, radius=7, power=.7, tell='TIP!')]), phase(.4, [atk('leap', 26, 70, range=14, radius=5, tell='LOOK DOWN!'), atk('rain', 22, 70, range=20, count=12, radius=10, look='pine_board', tell='LOOK UP!'), atk('dark', 24, 200, range=16, ticks=60, tell='WHO TURNED THAT OFF?')])])

KEY = P('key', (0, 34, 9), [B((-1, -1, 0), (2, 2, 6), BRASS, 'metal'), B((-7, -5, 6), (6, 10, 2), BRASS, 'metal'), B((1, -5, 6), (6, 10, 2), BRASS, 'metal')], role='spin')
miniboss('do_not_wind', 'DO NOT WIND', 'It says so on the back', tip='Every hit makes it faster, until it runs down. Dodge sideways when it charges. At the very end it hardly moves: hit it in the back then.', body= person('#f0cfa8', '#7a3b22', '#c94a3e', '#2f4a7a', 'uniform', ('tall', '#c94a3e'), face='none', extra=[KEY, P('cheeks', (0, 24, 0), [B((-4.2, 2, -4.6), (2, 2, 1), '#e0705a', 'plain'), B((2.2, 2, -4.6), (2, 2, 1), '#e0705a', 'plain'), B((-3, 4, -4.5), (2, 2, 1), INK, 'plain'), B((1, 4, -4.5), (2, 2, 1), INK, 'plain'), B((-2, 1, -4.4), (4, 1, 1), '#7a2a22', 'plain')], parent='head')]), size=2.6, speed=.8, voice='metal', gesture='throw',
     start='Tick.', end='...tock.', drops=[('last_part', 3, 5, 1), ('master_rivet', 1, 1, .6), ('tacksteel', 2, 4, 1), ('twin_key', 1, 1, 1), ('winding_keys', 1, 1, .12)], first=[('winding_keys', 1)], encore=[atk('charge', 20, 34, range=20, length=20, speed=1.7, tell='OVERWOUND!'), atk('summon', 30, 500, range=30, mob='shaving' if False else 'snapline', count=2, say='Tick. Tock. Company.')], text='Every hit winds it up. The faster it goes, the sooner it runs down.',
     phases=[phase(1, [atk('melee', 26, 70, range=5, arc=120, tell='TICK!'), atk('slam', 34, 110, range=8, radius=6, tell='TOCK!')]), phase(.75, [atk('melee', 20, 45, range=5, arc=140, tell='TICK!'), atk('charge', 22, 70, range=16, length=16, speed=1.2, tell='TICKTICK!'), atk('slam', 28, 80, range=8, radius=7, tell='TOCK!')], say='Tick tick.'),
             phase(.5, [atk('melee', 15, 24, range=5, arc=360, tell='TICKTICK!'), atk('charge', 18, 45, range=18, length=18, speed=1.5, tell='WHIRR!'), atk('slam', 24, 50, range=9, radius=8, rings=2, tell='TOCK!')], say='Ticktickticktick.'), phase(.2, [atk('melee', 40, 130, range=5, arc=90, tell='tick.')], traits=['back_weak'], say='Tick... tick...')])

miniboss('wet_paint', 'WET PAINT', 'Do not lean on it', tip='Stay off the paint: blue slows you, red burns. Lead it to clean floor and fight there. White paint blinds you, so get out from in front of it.', body= [P('body', (0, 14, 0), [B((-10, 0, -7), (20, 22, 14), '#e9e3d2', 'chalk'), B((-10.5, 14, -7.5), (21, 9, 15), '#5a86b0', 'plain'), B((-9, 8, -7.8), (4, 7, 1), '#5a86b0', 'plain'), B((2, 5, -7.8), (3, 10, 1), '#5a86b0', 'plain'), B((-6, 3, -7.9), (6, 5, 1), CHALK, 'letters')], role='body'), P('head', (0, 36, 0), [B((-6, 0, -6), (12, 10, 12), '#d8d2c0', 'metal'), B((-7, 9, -7), (14, 2, 14), IRON, 'metal'), B((-5, 9.5, -5), (10, 2.4, 10), '#c94a3e', 'plain'), B((-6.6, 4, -7), (3, 7, 2), '#c94a3e', 'plain'), *EYES(3, -6.8, 3, INK)], role='head'),
     P('arm_r', (-13, 33, 0), [B((-3, -16, -3), (6, 18, 6), '#e9e3d2', 'chalk'), B((-1.5, -19, -22), (3, 3, 24), PINE, 'wood'), B((-4, -20.5, -32), (8, 6, 10), '#5a86b0', 'fur')], role='arm'), P('arm_l', (13, 33, 0), [B((-3, -16, -3), (6, 18, 6), '#e9e3d2', 'chalk'), B((-5, -28, -5), (10, 9, 10), IRON, 'metal'), B((-4, -20, -4), (8, 1.4, 8), '#ffffff', 'plain')], role='arm'), *[P(f'leg_{a}', (s * 5, 14, 0), [B((-4, -14, -4), (8, 14, 8), '#d8d2c0', 'chalk'), B((-4.6, -14, -6), (9, 4, 11), '#5a86b0', 'plain')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]],
     speed=.9, voice='slime', gesture='spit', traits=['blanks'], start='Do not touch. I have only just.', end='It dried. Look at that. It dried.', drops=[('last_part', 2, 4, 1), ('master_rivet', 1, 1, .5), ('ink_drop', 3, 6, 1), ('tacksteel', 2, 4, 1), ('house_brush', 1, 1, .12)], first=[('house_brush', 1)], encore=[atk('rain', 30, 110, range=20, count=14, radius=12, look='white_concrete', tell='CEILING FIRST!'), atk('safe', 44, 260, range=22, gaps=4, radius=18, power=1.1, tell='UNDERCOAT!', color='#ffffff')], text='Blue is slow, red burns, and white is not there. Lead it across its own work.',
     phases=[phase(1, [atk('zone', 24, 90, range=16, radius=4, ticks=140, look='falling_water', effect='slowness:3:2', power=.3, tell='BLUE!', color='#5a86b0'), atk('zone', 26, 100, range=16, radius=4, ticks=140, look='flame', tell='RED!', color='#c94a3e'), atk('melee', 20, 50, range=6, arc=150, tell='SPLAT!')]), phase(.45, [atk('cone', 28, 90, range=12, angle=80, tell='SECOND COAT!', color='#ffffff', effect='blindness:2:0'), atk('zone', 22, 70, range=16, radius=5, ticks=140, look='flame', tell='RED!', color='#c94a3e'), atk('shoot', 20, 60, range=18, look='ink_drop', count=5, spread=40, tell='FLICK!')], say='It needs more. It always needs more.')])

import workshop_people  # noqa: E402,F401
