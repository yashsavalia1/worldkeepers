"""The Seventh Expedition: a walled test yard, one dead machine, six peoples who are each the last sensible ones."""
from wk import *

WHITE, BRICK, POWDER, SOOT, CAST, ORANGE = '#e9e4d4', '#a33b2e', '#8fb1c9', '#2b2a2d', '#9a9c94', '#e8762c'
WOOL, STRAW, BRASS, WOOD, CHALK, IRON, PLANK = '#cfc6ae', '#d9b95a', '#d0a045', '#6e4f33', '#f3f0e6', '#5c6064', '#a47c4f'
PEOPLE = ['first', 'second', 'third', 'fourth', 'fifth', 'sixth']
COAT = [WOOL, POWDER, BRICK, '#4a4346', '#7b7f80', ORANGE]

# --- the Yard ---------------------------------------------------------------------------------------------------------
sheep, wild = sp('swatch_sheep', 6, (2, 5)), [sp('revision_1', 3, 1, night=True), sp('linewalker', 3, 1, night=True)]
world('seventh_expedition', 'The Seventh Expedition', act=2, subtitle='Six flags, one table',
      gen=gen('plateau', base=70, amp=10, rough=.4, scale=80, stone='yard_rock', deep='yard_deep', edge=1150),
      sky=sky(day=True, fog='#b9cbd4', sky='#6ea6cc', light=.15, clouds=True, fog_near=300, fog_far=1000), arrival='coupling', tint='#e8762c',
      gauge=gauge('lesson', 'What they have learned', 0, 5, 0, ('#e9e4d4', '#e8b23c', '#a33b2e'), ('Fresh', '', 'Learned')),
      zones=[
          zone('apron', 'The Apron', ring(0, 120), 'test_sheet', 'chalk_bed', amp=1, base=70, grass='#a9b878',
               scatter=[sc('sample_post', .4, 2), sc('sprung_trap', .1), sc('pipe_stump', .14), sc('rope_cairn', .07), sc('tidy_oak', .08), sc('dry_wall', .1), sc('short_grass', .2, 8, on='grass_block'), sc('chalk_figure', .3)], spawns=[sp('tester_finch', 5, (1, 3))]),
          zone('rim', 'The Edge', ring(890, 1150), 'wall_plate', 'wall_plate', stone='wall_plate', base=168, amp=5,
               scatter=[sc('wall_rib', .35), sc('pipe_stump', .08), sc('rivet_stud', .4, 3), sc('sky_seam', .06)], spawns=[sp('pressure_moth', 8, (3, 7)), sp('rivetjack', 4, (1, 2)), *wild]),
          zone('ladder_heath', 'Ladder Heath', sector(-30, 30), 'grass_block', 'dirt', base=92, amp=34, grass='#c98f3e', water='#7aa0b4',
               scatter=[sc('wind_pine', .7, 3), sc('rope_cairn', .16), sc('orange_tuft', .8, 12), sc('boulder_heap', .3), sc('failed_ladder', .08), sc('needle', .14), sc('lost_sail', .08), sc('fern', .4, 8), sc('sprung_trap', .05)],
               spawns=[sp('soldier_6', 4, (2, 3)), sp('linewalker', 5, 1), sp('tryhound', 5, (2, 3)), sp('pressure_moth', 5, (2, 5)), sp('spare', 3, (1, 3)), *wild]),
          zone('spoil', 'The Spoil', sector(30, 90), 'slag', 'slag', stone='yard_deep', base=70, amp=24, grass='#6d6a55', water='#5a5750',
               scatter=[sc('spoil_heap', .4), sc('side_cliff', .18), sc('clinker', .45, 4), sc('dead_bush', .4, 5), sc('blotroot_plant', .4, 4), sc('rail_scrap', .18), sc('dead_wheel', .12), sc('lone_stack', .07), sc('scrap_tree', .3)],
               spawns=[sp('soldier_4', 4, (2, 3)), sp('rivetjack', 6, (1, 2)), sp('secondling', 5, (1, 2)), sp('spare', 2, 1), *wild]),
          zone('allotments', 'The Allotments', sector(90, 150), 'grass_block', 'dirt', base=68, amp=4, grass='#8ea58a',
               scatter=[sc('allotment', .6), sc('shed', .2), sc('washing_line', .16), sc('waitwheat_plant', .7, 14), sc('oxeye_daisy', .5, 8), sc('numbered_bench', .1), sc('row_birch', .5, 2), sc('pump', .1), sc('beanpoles', .3)],
               spawns=[sp('soldier_5', 4, (3, 4)), sp('backchat', 5, (1, 2)), sp('scarecut', 5, 1), sp('swatch_sheep', 4, (1, 3)), *wild]),
          zone('the_rows', 'The Rows', sector(150, 210), 'grass_block', 'dirt', stone='field_stone', base=74, amp=16, grass='#a9b56a',
               scatter=[sc('dry_wall', .5), sc('hay_rick', .25), sc('waitwheat_plant', .7, 18), sc('sample_post', .1), sc('tidy_oak', .5, 2), sc('poppy', .5, 8), sc('empty_chair', .1), sc('milestone', .14), sc('square_bush', .3, 2)],
               spawns=[sheep, sp('soldier_1', 3, (2, 3)), sp('scarecut', 5, (1, 2)), sp('pikehedge', 5, (1, 2)), sp('tester_finch', 4, (1, 3)), *wild]),
          zone('misfit_wood', 'Misfit Wood', sector(210, 270), 'moss_block', 'dirt', base=72, amp=14, grass='#5f9a86', water='#6fa3b8',
               scatter=[sc('misfit_inside', .45), sc('misfit_down', .22), sc('misfit_square', .55, 2), sc('misfit_stripe', .45), sc('misfit_tall', .3), sc('misfit_ring', .16), sc('trial_bush', .6, 6), sc('fern', .8, 14), sc('wrong_sign', .08), sc('azalea', .3, 2)],
               spawns=[sp('soldier_2', 3, (2, 3)), sp('secondling', 6, (1, 2)), sp('backchat', 6, (1, 2)), sp('tester_finch', 6, (2, 4)), *wild]),
          zone('parade', 'The Parade', None, 'grass_block', 'dirt', stone='yard_rock', base=72, amp=5, grass='#7f9a3e',
               scatter=[sc('clipped_poplar', .6, 3), sc('stake_row', .25), sc('dud_cannon', .1), sc('parade_gravel', .3, 12, on='grass_block'), sc('target_stand', .12), sc('dandelion', .4, 8), sc('square_bush', .4, 2), sc('bean_trench', .14), sc('short_grass', .5, 10)],
               spawns=[sp('soldier_3', 4, (3, 4)), sp('tryhound', 7, (2, 4)), sp('pikehedge', 4, 1), sp('spare', 3, (1, 2)), *wild]),
      ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('field_stone', 'Dry Field Stone', 'stone', ['#8d897c', '#6f6b60', '#a9a593'], shape='set')
block('blue_copper', 'Blue Copper Sheet', 'plate', [POWDER, '#5f86a3', '#c6dbe8'], shape='set')
block('fort_brick', 'Fort Brick', 'bricks', [BRICK, '#7c2a20', '#c65a47'], shape='set')
block('black_plate', 'Black Iron Plate', 'plate', ['#3a383d', '#232125', '#57545a'], shape='set')
block('cast_stone', 'Pale Cast Stone', 'smooth', ['#b0b2a9', CAST, '#c8cac1'], shape='set')
block('orange_canvas', 'Orange Canvas', 'quilt', [ORANGE, '#b9541a', '#ffa05a'], shape='set')
block('sample_stone', 'Numbered Sample Stone', 'letters', [WHITE, '#c9c2ac', SOOT])
block('line_pipe', 'Line Pipe', 'metal', ['#74787a', '#4b4d50', '#9a9ea0'], shape='pillar', hard=4)
block('wall_plate', 'Riveted Wall Plate', 'plate', ['#6d7072', '#55585a', '#8c9092'], hard=6)
block('test_sheet', 'Test Sheet', 'checker', [WHITE, '#d9d2bd'])
block('chalk_bed', 'Chalk Bed', 'chalk', ['#f1ede0', '#d8d2c0'])
block('yard_rock', 'Yard Rock', 'stone', ['#a39f92', '#8b877b', '#b8b4a6'])
block('yard_deep', 'Deep Yard Rock', 'stone', ['#5f5c58', '#4b4946', '#74716c'], hard=3)
block('slag', 'Slag', 'gravel', ['#4a4548', '#35312f', '#6a5a52'])
block('clinker', 'Warm Clinker', 'rust', ['#5a3a30', '#c0562a', '#2f2826'], light=6, glow=True)
block('parade_gravel', 'Parade Gravel', 'gravel', ['#b8705a', '#9a5747', '#cf917c'])
block('white_door_board', 'White Door Board', 'planks', ['#f1ede2', '#d8d1be'], shape='set')
block('scale_ore', 'Line Scale Ore', 'ore', ['#a39f92', '#6fa0a8', '#e8762c'], ore=('line_scale', 10, 90, 9), hard=3)
block('iron_ore_sample', 'Iron Sample', 'ore', ['#a39f92', '#d8a27c', '#8b877b'], ore=('raw_iron', -20, 80, 10), hard=3)
block('line_lamp', 'Line Lamp', 'lamp', ['#ffd9a0', IRON, ORANGE], light=15, glow=True)
block('seal_plate', 'Sealed Door Plate', 'plate', ['#4b4d50', '#33353a', ORANGE], hard=-1, drops=None, text='Seven sockets on the terrace. The plates move when all seven turn.')
block('spent_socket', 'Fitted Wheel', 'metal', ['#74787a'], shape='prop', hard=-1, drops=None, light=9, model=[
    B((4, 0, 4), (8, 9, 8), '#4b4d50', 'metal'), B((7, 9, 7), (2, 5, 2), '#33353a', 'metal'), B((0, 12, 0), (16, 2, 3), ORANGE, 'metal', glow=True), B((0, 12, 13), (16, 2, 3), ORANGE, 'metal', glow=True),
    B((0, 12, 3), (3, 2, 10), ORANGE, 'metal', glow=True), B((13, 12, 3), (3, 2, 10), ORANGE, 'metal', glow=True), B((3, 12, 7), (10, 2, 2), '#74787a', 'metal')])
block('wheel_socket', 'Wheel Socket', 'metal', ['#4b4d50'], shape='prop', use='socket', hard=-1, drops=None, light=3, model=[
    B((4, 0, 4), (8, 9, 8), '#4b4d50', 'metal'), B((2, 8, 2), (12, 2, 12), '#74787a', 'metal'), B((6, 10, 6), (4, 2, 4), '#1c1d1f', 'plain')])
block('practice_post', 'Practice Post', 'planks', [WOOD], shape='prop', use='practice', sound='wood', tool='axe', model=[
    B((6, 0, 6), (4, 16, 4), WOOD, 'wood'), B((0, 10, 7), (16, 2, 2), PLANK, 'wood'), B((4, 3, 4), (8, 6, 8), STRAW, 'fur'), B((5, 12, 5), (6, 4, 6), '#8d9396', 'metal')])
block('speaking_tube', 'Speaking Tube', 'metal', [BRASS], shape='prop', use='tube', model=[
    B((6, 0, 6), (4, 9, 4), BRASS, 'metal'), B((4, 8, 3), (8, 7, 5), '#b98a35', 'metal'), B((5, 9, 2), (6, 5, 1), SOOT, 'plain')])
block('second_step', 'Second Step', 'planks', ['#c9b184', '#a98f60', '#dcc79c'], text='Gives way the first time. Holds for ever after.')
block('held_step', 'Proven Step', 'planks', ['#a98f60', '#86693f', '#c9b184'], drops='second_step')
block('letter_slot', 'Letterbox', 'metal', [WHITE, '#1c1d1f', '#cfc6ae'], use='letterbox', text='')
block('bet_slate', 'Betting Slate', 'chalk', ['#3b444a', '#e9e4d4', '#2f373c'], use='slate')
block('empty_pole', 'Empty Flagpole', 'planks', [WHITE], shape='prop', use='pole', hard=-1, drops=None, model=[B((7, 0, 7), (2, 16, 2), WHITE, 'wood'), B((5, 0, 5), (6, 3, 6), CAST, 'stone')])
block('note_bell', 'Tuning Bell', 'gold', [BRASS], shape='prop', use='bells', model=[
    B((1, 0, 7), (2, 14, 2), WOOD, 'wood'), B((13, 0, 7), (2, 14, 2), WOOD, 'wood'), B((1, 14, 7), (14, 2, 2), WOOD, 'wood'), B((5, 6, 5), (6, 7, 6), BRASS, 'metal'), B((4, 4, 4), (8, 2, 8), '#b98a35', 'metal'), B((7, 2, 7), (2, 2, 2), SOOT, 'metal')])
block('handwheel', 'Handwheel', 'metal', ['#74787a'], shape='prop', use='hold', model=[
    B((7, 0, 7), (2, 9, 2), '#4b4d50', 'metal'), B((1, 8, 1), (14, 2, 2), IRON, 'metal'), B((1, 8, 13), (14, 2, 2), IRON, 'metal'), B((1, 8, 3), (2, 2, 10), IRON, 'metal'), B((13, 8, 3), (2, 2, 10), IRON, 'metal'), B((3, 8, 7), (10, 2, 2), '#74787a', 'metal')])
block('hat_pile', 'Pile of Hats', 'cloth', [SOOT], shape='prop', sound='wool', tool=None, text='Nobody hits a bare head. All six peoples keep to that.', model=[
    B((1, 0, 1), (14, 2, 14), SOOT, 'cloth'), B((4, 2, 4), (8, 3, 8), SOOT, 'cloth'), B((3, 5, 2), (9, 4, 9), BRICK, 'cloth'), B((5, 9, 4), (7, 4, 7), '#f1ece0', 'fur'), B((6, 13, 5), (6, 2, 7), '#7b7f80', 'cloth')])
block('worn_cup', 'Tin Cup', 'metal', ['#b8bcbd'], shape='prop', hard=.3, model=[B((5, 0, 5), (6, 6, 6), '#b8bcbd', 'metal'), B((6, 5, 6), (4, 1, 4), '#5a3b22', 'plain'), B((11, 2, 7), (2, 3, 2), '#8d9396', 'metal')])
block('waitwheat_plant', 'Waitwheat', 'crop', ['#d8c06a', '#a99a4a'], shape='plant', drops='waitwheat')
block('blotroot_plant', 'Blotroot', 'plant', ['#3a3f63', '#5a5f8a'], shape='plant', drops='blotroot')
block('trial_bush', 'Trial Berries', 'flower', ['#d0483e', '#e8b23c', '#4f7a4a'], shape='plant', drops='trial_berry')
block('orange_tuft', 'Ladder Grass', 'plant', ['#d98a3a', '#b9641f'], shape='plant', drops=None)
block('slate_tiles', 'Slate Roof', 'roof_tiles', ['#4e5560', '#3b414b', '#687180'], shape='set')
block('soot_brick', 'Soot Brick', 'bricks', ['#4a3a38', '#2f2626', '#6a4a42'], shape='set')
block('corrugated', 'Corrugated Iron', 'stripes', ['#8a8f92', '#6c7174', '#a8adb0'], shape='set', sound='metal', tool='pickaxe')
block('sandbags', 'Sandbags', 'quilt', ['#b9a67c', '#96855f', '#d2c199'], shape='set', sound='sand', tool='shovel')
block('lecture_glass', 'Lecture Glass', 'glass', ['#a9d0e6', POWDER, '#dff1fa'])
block('brass_boss', 'Brass Boss', 'plate', [BRASS, '#9a722c', '#f0cf7a'], hard=3)
block('treaty_stone', 'Treaty Stone', 'letters', ['#b8b09a', '#8d8672', '#3a3630'], text='It goes on like this for four hundred paces. Somewhere in it is a pudding recipe.')
fixed = dict(shape='prop', hard=-1, drops=None)
block('basket', 'Basket', 'planks', ['#b98f52'], use='lift', sound='wood', light=6, model=[B((1, 0, 1), (14, 2, 14), '#8a6a3a', 'wood'), B((1, 2, 1), (14, 6, 2), '#b98f52', 'wood'), B((1, 2, 13), (14, 6, 2), '#b98f52', 'wood'), B((1, 2, 3), (2, 6, 10), '#b98f52', 'wood'), B((7, 8, 1), (2, 8, 1), '#cbb27a', 'cloth'), B((7, 8, 14), (2, 8, 1), '#cbb27a', 'cloth'), B((4, 2, 5), (6, 2, 6), ORANGE, 'cloth', glow=True)], **fixed)
block('march_bell', 'The Bell for All Six', 'gold', [BRASS], use='march', light=9, model=[B((1, 0, 6), (2, 16, 4), WOOD, 'wood'), B((13, 0, 6), (2, 16, 4), WOOD, 'wood'), B((1, 14, 7), (14, 2, 2), WOOD, 'wood'), B((4, 5, 4), (8, 8, 8), BRASS, 'metal'), B((3, 3, 3), (10, 2, 10), '#f0cf7a', 'metal', glow=True), B((7, 1, 7), (2, 3, 2), SOOT, 'metal')], **fixed)
block('games_bell', 'Starting Bell', 'gold', [BRASS], use='games', light=9, model=[B((6, 0, 6), (4, 6, 4), CAST, 'stone'), B((3, 6, 3), (10, 7, 10), BRASS, 'metal'), B((2, 5, 2), (12, 2, 12), '#f0cf7a', 'metal', glow=True), B((7, 13, 7), (2, 3, 2), '#d9483b', 'metal')], **fixed)
block('brake', 'Crane Brake', 'metal', [ORANGE], use='brake', light=6, model=[B((2, 0, 4), (12, 5, 8), '#4b4d50', 'metal'), B((7, 4, 7), (2, 12, 2), '#9a9ea0', 'metal'), B((6, 13, 6), (4, 3, 4), '#d9483b', 'plain', glow=True)], **fixed)
block('strand', 'Strand', 'planks', ['#cbb27a'], use='tie', sound='wool', light=5, model=[B((6, 0, 6), (4, 14, 4), WOOD, 'wood'), B((4, 6, 4), (8, 3, 8), '#cbb27a', 'cloth'), B((4, 10, 4), (8, 2, 8), ORANGE, 'cloth', glow=True)], **fixed)
block('post_flag', 'Halyard', 'planks', [WOOD], use='post', sound='wood', light=6, text='Pull it, and see who minds.', model=[B((7, 0, 7), (2, 16, 2), WOOD, 'wood'), B((5, 5, 7), (6, 2, 2), IRON, 'metal'), B((9, 2, 7), (1, 12, 1), '#cbb27a', 'cloth'), B((4, 11, 6), (8, 4, 4), '#d9483b', 'cloth', glow=True)], **fixed)
block('flare_pan', 'Flare Pan', 'metal', [IRON], use='flare', light=10, model=[B((6, 0, 6), (4, 7, 4), IRON, 'metal'), B((2, 7, 2), (12, 3, 12), IRON, 'metal'), B((4, 10, 4), (8, 3, 8), '#ff7a2a', 'plain', glow=True)], **fixed)
for i, (n, c, m) in enumerate([('Straw', STRAW, [B((3, 6, 5), (10, 8, 6), STRAW, 'fur')]), ('Iron', IRON, [B((2, 8, 5), (12, 5, 6), IRON, 'metal'), B((6, 4, 6), (4, 11, 4), '#8d9396', 'metal')]), ('Mirrors', '#bfe3ff', [B((3, 5, 7), (10, 10, 1), '#bfe3ff', 'glass', glow=True), B((2, 4, 8), (12, 12, 1), BRASS, 'metal')]),
                                 ('Flags', '#d9483b', [B((3, 4, 7), (1, 12, 1), WOOD, 'wood'), B((4, 10, 7), (9, 6, 1), '#d9483b', 'cloth')]), ('Boards', PLANK, [B((2, 4, 6), (12, 11, 2), PLANK, 'wood'), B((1, 8, 5), (14, 2, 1), IRON, 'metal')]), ('Nets', '#cbbf98', [B((2, 5, 5), (12, 10, 5), '#cbbf98', 'letters')])]):
    block(f'rack_{i}', f'Rack of {n}', 'planks', [c], use='rack', sound='wood', light=5, model=[B((2, 0, 5), (2, 5, 6), WOOD, 'wood'), B((12, 0, 5), (2, 5, 6), WOOD, 'wood'), B((2, 3, 6), (12, 2, 4), WOOD, 'wood'), *m], **fixed)
_flag = [WOOL, POWDER, BRICK, SOOT, CAST, ORANGE]
for i, (c, n) in enumerate(zip(_flag, ['First', 'Second', 'Third', 'Fourth', 'Fifth', 'Sixth']), 1): block(f'flag_{i}', f'Flag of the {n}', 'cloth', [c, WHITE if i not in (1, 2) else SOOT], sound='wool')
block('flag_7', 'Your Flag', 'cloth', ['#f3f0e6', '#d9483b'], sound='wool')

# --- things -----------------------------------------------------------------------------------------------------------
item('line_scale', 'Line Scale', 'dust', ['#6fa0a8', ORANGE], 'It flakes off the lines where something pushes from inside.')
item('cracked_blank', 'Cracked Blank', 'ingot', ['#8a8d90', '#5a3b30'], 'First forging. It always cracks.')
item('twice_cracked_blank', 'Twice-cracked Blank', 'ingot', ['#9a9c94', BRICK], 'Second forging. It always cracks again. Most smiths go home here.')
item('proofsteel', 'Proofsteel', 'ingot', ['#c3c8cc', ORANGE], 'Third forging. It has already failed in every way it knows.')
item('hard_lesson', 'Hard Lesson', 'coin', [BRASS, '#6b4a2a'], 'A dented brass disc. It shows every blow a thing has survived.')
item('common_measure', 'Common Measure', 'cord', ['#d8cba6', '#8a7a55'], 'Six peoples, six kinds of foot. This is the only length they all agree on. It lies between two knots on a cord.')
item('slate_ear', 'Slate Ear', 'stone', ['#55626c', CHALK])
item('split_scale', 'Split Scale', 'gem', ['#5f86a3', ORANGE])
item('thornwood', 'Thornwood', 'feather', ['#4f7a4a', '#6e4f33'])
item('drumskin', 'Drumskin', 'cloth', ['#d9c79c', '#a98f60'])
item('line_rivet', 'Line Rivet', 'button', ['#74787a', '#3a383d'])
item('long_sinew', 'Long Sinew', 'thread', ['#d8c9b4', '#9a8a74'])
item('swatch_wool', 'Swatch Wool', 'cloth', [POWDER, ORANGE], 'Patterned on the sheep. No two fleeces agree.')
item('waitwheat', 'Waitwheat', 'seed', ['#d8c06a', '#a99a4a'], 'Ripens when it is ready. The First are very fond of it.')
item('blotroot', 'Blotroot', 'root', ['#3a3f63', '#5a5f8a'])
item('truce_token', 'Truce Token', 'coin', ['#c9c2ac', BRICK], 'Good at all six stalls. Bitten by all six peoples.')
item('last_shift_log', "The Last Shift's Log", 'book', ['#e9e4d4', '#4b4d50'], 'Between second and third bell, eight lines shut, one after another. Nothing here is broken. They were shut by hand, all from one place. The party that went up with the key wore white and has not come down. Orders: do not answer if it knocks. Line Nine still runs. Nobody can say for whom.', kind='letter', stack=1)
item('late_letter', 'A Late Letter', 'letter', ['#e4d8b8', BRICK], 'To Sendword, whoever reads the post. It was stuck in the crack of the Door. The date on it is the first winter.', kind='letter', stack=1)
item('mothers_letter', "Hester's Mother's Letter", 'letter', ['#e4d8b8', '#8d897c'], 'The roof is mended. Do not hurry the work for our sake. We have kept your place at the table and Wat sits next to it. If this finds you, write. One line would do.', kind='letter', stack=1)
item('drill_book', 'The Drill Book', 'book', [BRICK, BRASS], 'ONE: the line fires. TWO: the ring stamps. THREE: the charge. Then ONE again. There is no page four. There has never been a page four.', kind='letter', stack=1)
item('page_stub', 'Torn Page Stub', 'letter', [WHITE, '#ffffff'], 'The last page of the log, or its edge. This is where people signed. A white thread is caught in the tear.', kind='curio', stack=1)
item('orange_mitten', 'Orange Mitten', 'cloth', [ORANGE, '#b9541a'], "A child's, right hand. The patch says HASK, M.", kind='curio', stack=1)
item('commission', 'Blank Commission', 'letter', [WHITE, BRICK], 'Signed by the last officer, two hundred years ago, with the name left open. It was in his coat the whole time.', kind='curio', stack=1)
item('citation', 'A Proof of Outside', 'letter', [POWDER, WHITE], 'One sheet, in your own hand: what your street looks like in the morning.', kind='curio', stack=1)
item('drift', 'Drift', 'tool', ['#1c1d1f', IRON], 'A black iron pin as long as a spear, blunt at one end for the hammer. It does nothing in your hand. It is waiting for something very heavy to fall on it.', kind='key', stack=8)
item('everymans_pouch', "Everyman's Pouch", 'bottle', [WOOD, BRASS], 'Throwing stones, a fire pot and a decoy whistle. Right-click throws. Sneak and right-click changes what is on top.', kind='tool', use='pouch', stack=1)
item('white_flag', 'Truce Whistle', 'whistle', [WHITE, BRASS], 'Three blasts. Every soldier near you remembers something he has left on the stove.', kind='tool', use='truce', stack=1)
item('line_hook', 'Line Hook', 'hook', [ORANGE, IRON], 'Under a line it throws you where you look. Without a line it is a hook, and stays one.', kind='tool', use='line_hook', stack=1)
item('muster_horn', 'Muster Horn', 'horn', [BRASS, ORANGE], 'One blast: everybody who marches with you goes for what you look at. Sneak: everybody comes back to you. When nobody marches, three of whoever likes you best turn up and help.', kind='tool', use='horn', stack=1)
item('marked_tool', 'Marked Hammer', 'tool', ['#8a8d90', WOOD], 'Plain and good. A small M in a circle on the head. The Mark stone had it at its foot when you came through.', kind='curio', stack=1)
for i, (n, c, t) in enumerate(zip(['First', 'Second', 'Third', 'Fourth', 'Fifth', 'Sixth'], _flag, ['oak rim, worn by one hand', 'graduated in degrees nobody else uses', 'polished every morning for two centuries', 'hot, always, a little', 'with a rota tied to it', 'bound in rope']), 1):
    item(f'wheel_{i}', f'Handwheel of the {n}', 'gear', [c, IRON], f'From Line {["One", "Two", "Three", "Four", "Five", "Six"][i - 1]}: {t}.', kind='key', stack=1)
    item(f'scrap_{i}', f'Scrap from the {n}', 'cloth', [c, WHITE], kind='curio', stack=1)
    item(f'hat_{i}', ['Black Felt Hat', 'White Wool Wig', 'Brass-plated Cap', 'Stovepipe Hat', 'Flat Cap', 'Orange Hood'][i - 1], 'cup', [['#2b2a2d', '#f1ece0', BRICK, '#2b2a2d', '#7b7f80', ORANGE][i - 1], BRASS], 'Put down on the grass by somebody who had had enough.', kind='curio')
item('wheel_7', 'The Seventh Wheel', 'gear', ['#d9483b', '#c3c8cc'], 'Nobody left you one. You made it.', kind='key', stack=1)
item('seventh_hat', 'The Seventh Hat', 'cup', ['#d9483b', WHITE], 'Six scraps, one seam. Tib sewed it twice, because of how the first one looked at her.', kind='curio', stack=1)

food('waitwheat_bread', 'Waiting Loaf', 'bread', ['#c99a55', '#8a5f2c'], 7, .9, [('resistance', 40, 0)], 'Baked every day for somebody who is late.')
food('canteen_soup', 'Soup of the Majority', 'bowl', ['#b8703a', CAST], 8, .8, [('regeneration', 6, 0)], 'The turnip was carried by three votes.')
food('trial_berry', 'Trial Berry', 'fruit', ['#d0483e', '#e8b23c'], 2, .3, [('speed', 12, 0)], 'What a finch eats twice is safe.')
food('fort_biscuit', 'Fort Biscuit', 'bread', ['#d8c39a', '#a98f60'], 5, 1.0, [('strength', 20, 0)], 'Also used for the walls.')
food('rope_tea', 'Rope Tea', 'cup', ['#8a4a1c', ORANGE], 3, .6, [('slow_falling', 25, 0)], 'Tastes of tar and good advice.')
food('pear', 'A Pear', 'fruit', ['#b5bf4a', '#7f8f34'], 4, .6, [], 'From the only pear tree in the Yard. The label says APPLE (DISPUTED).')

recipe('cracked_blank', 2, 'iron_ingot*2', 'line_scale*2')
recipe('twice_cracked_blank', 1, 'cracked_blank', at='cook')
recipe('proofsteel', 1, 'twice_cracked_blank', at='cook')
recipe('wheel_7', 1, 'proofsteel*4', 'line_rivet*4')
recipe('waitwheat_bread', 1, 'waitwheat*3')
recipe('canteen_soup', 1, 'waitwheat', 'blotroot', 'bowl')
recipe('fort_biscuit', 2, 'waitwheat*2', 'trial_berry')
recipe('citation', 1, 'minecraft:paper', 'blotroot')
recipe('everymans_pouch', 1, 'drumskin*2', 'split_scale', 'slate_ear')
recipe('line_hook', 1, 'proofsteel', 'long_sinew*2')
recipe('practice_post', 1, 'stick*3', 'waitwheat*2')
recipe('second_step', 4, 'oak_planks*4', 'line_rivet')
recipe('speaking_tube', 2, 'copper_ingot*3')
recipe('line_lamp', 2, 'line_scale', 'glowstone_dust', 'iron_nugget*4')
recipe('field_stone', 4, 'yard_rock*4')
recipe('blue_copper', 4, 'copper_ingot', 'yard_rock*3')
recipe('fort_brick', 4, 'brick*4', 'parade_gravel')
recipe('black_plate', 4, 'iron_ingot', 'slag*3')
recipe('cast_stone', 4, 'yard_rock*2', 'chalk_bed*2')
recipe('orange_canvas', 4, 'swatch_wool*2')
recipe('white_door_board', 4, 'oak_planks*4', 'chalk_bed')
recipe('line_pipe', 4, 'iron_ingot*2', 'line_rivet')
recipe('slate_tiles', 4, 'cobbled_deepslate*2', 'clay_ball*2')
recipe('soot_brick', 4, 'fort_brick*3', 'coal')
recipe('corrugated', 4, 'iron_ingot*2', 'line_scale')
recipe('sandbags', 4, 'sand*3', 'string')
recipe('lecture_glass', 4, 'glass*4', 'blue_copper')
recipe('brass_boss', 2, 'copper_ingot*2', 'gold_nugget*2')
recipe('treaty_stone', 4, 'field_stone*4', 'ink_sac')
recipe('handwheel', 1, 'iron_ingot*3', 'line_rivet')
recipe('muster_horn', 1, 'truce_token*6', 'drumskin', 'proofsteel')
recipe('test_sheet', 8, 'chalk_bed*4', 'coal')

family('vanguard', 'Vanguard', 'state', ['#c3c8cc', ORANGE, SOOT], metal='proofsteel', boss='hard_lesson', puzzle='common_measure', text='Remembers the last kind of attack that reached you, and is ready for the next one like it.',
       sword='Second Try', bow='Told You So', staff='Precaution', daggers='Lesson and Learned', hammer='Backbone', catalyst='The Volunteer')
armour('volunteer', 'Volunteer', [BRICK, ORANGE, POWDER, SOOT], heavy='Relief Coat over Plate', medium='Rope-belted Quilt', light='Lecture Coat', effect='volunteer', text='The second hit of the same kind within four seconds does far less.')
accessory('spare_hat', 'Spare Hat', 'cup', [SOOT, BRASS], 'spare_hat', 'Once a day, a blow that would drop you knocks off this hat instead.')
accessory('rudges_button', "Rudge's Button", 'button', [BRASS, BRICK], 'rudges_button', 'Polished daily for two hundred years. Hit the gap a lesson leaves open, and it hurts them a fifth more.', slot='ring')
accessory('blounts_errata', "Blount's Errata", 'letter', [POWDER, WHITE], 'blounts_errata', 'The first hit after fifteen seconds without being hit is struck from the record by half.', slot='belt')

J = ('truce_token', 1, 4, .7)
loot('chest', [J, ('waitwheat_bread', 1, 2, .5), ('line_scale', 1, 4, .5), ('line_rivet', 1, 3, .4), ('swatch_wool', 1, 3, .3), ('letters', 1, 1, .35)])
loot('sendword', [('waitwheat_bread', 2, 4, .9), J, ('scale_ore', 1, 2, .2), ('letters', 1, 1, .7), ('candle', 2, 5, .6)])
loot('opinion', [('blotroot', 2, 5, .8), ('book', 1, 3, .7), J, ('split_scale', 1, 2, .4), ('letters', 1, 1, .7), ('glowstone_dust', 2, 5, .5)])
loot('fort', [('fort_biscuit', 2, 5, .9), ('proofsteel', 1, 2, .4), J, ('letters', 1, 1, .7), ('iron_ingot', 2, 5, .6)])
loot('works', [('line_scale', 3, 8, .9), ('cracked_blank', 1, 3, .6), ('coal', 4, 9, .8), ('proofsteel', 1, 3, .5), ('letters', 1, 1, .7)])
loot('together', [('canteen_soup', 1, 2, .8), J, ('drumskin', 1, 2, .5), ('letters', 1, 1, .7), ('line_rivet', 2, 5, .6)])
loot('homefire', [('rope_tea', 1, 3, .8), ('long_sinew', 1, 2, .5), ('orange_canvas', 3, 8, .6), ('letters', 1, 1, .7), ('proofsteel', 1, 2, .4)])
loot('trial', [('hard_lesson', 1, 1, .15), ('proofsteel', 1, 3, .7), ('truce_token', 2, 6, 1), ('letters', 1, 1, .5)])
loot('ninth', [('common_measure', 1, 1, 1), ('truce_token', 4, 9, 1), ('proofsteel', 2, 4, 1), ('letters', 1, 1, 1)])
loot('gap', [('page_stub', 1, 1, 1), ('hard_lesson', 1, 1, .6), ('proofsteel', 2, 5, 1), ('letters', 1, 1, 1)])

loot('crown', [('truce_token', 8, 16, 1), ('proofsteel', 3, 6, 1), ('hard_lesson', 1, 1, .5), ('letters', 1, 1, 1), ('line_hook', 1, 1, .5)])
loot('left_hand', [('seventh_chair', 1, 1, 1), ('truce_token', 6, 12, 1), ('proofsteel', 3, 5, 1), ('hard_lesson', 1, 1, .6)])
loot('siege', [('proofsteel', 2, 4, 1), ('truce_token', 5, 12, 1), ('letters', 1, 1, .8), ('hard_lesson', 1, 1, .3), ('honey_bottle', 1, 3, .5)])
loot('small_print', [('common_measure', 1, 1, 1), ('proofsteel', 3, 6, 1), ('truce_token', 8, 14, 1), ('hard_lesson', 1, 1, .6), ('letters', 1, 1, 1)])
loot('bunker', [('proofsteel', 2, 5, 1), ('fort_biscuit', 3, 8, 1), ('hard_lesson', 1, 1, .35), ('letters', 1, 1, .8), ('muster_horn', 1, 1, .15)])
loot('ladder', [('rope_tea', 2, 4, 1), ('truce_token', 6, 12, 1), ('long_sinew', 2, 4, .8), ('spare_hat', 1, 1, .15), ('letters', 1, 1, .8)])

collect('letters', 'Unsent Letters', [
    "Mother, the roof will want doing before I am back. Do not let Wat do it. He is four. Hester",
    "To the baker: keep my Tuesday loaf. I shall be home by Thursday at the latest. Obadiah Stint",
    "Dear Ann. It worked. They will be so pleased. I expect somebody is on the way already. Ann, it is very quiet.",
    "First winter. We have built a box for the post. It is a big one, so that we will hear it when it comes.",
    "I have saved you a chair.",
    "Esteemed Mama, I am to have a theorem named after me, if I can stop Percival having it named after him.",
    "Dearest Lucinda, the evidence suggests I shall be late for our wedding. I enclose a graph.",
    "To the Society: please disregard my last eleven letters, which were not sent, and also this one.",
    "Papa, there are thirty of us left, and nine of us are President.",
    "Lucinda. I have calculated your age this morning. I did not care for the answer.",
    "Dear Mum they gave me a drum. Everybody else may hit people with theirs. Your Dick",
    "Sir, I have the honour to report that the Captain is dead and I have got his hat. What are my orders? Sgt. Rudge",
    "Sir, further to my last. What are my orders?",
    "Sir. This is his daughter writing. What are our orders?",
    "Molly, sell the cow. No, do not sell the cow. I will be there to talk about the cow.",
    "Arkell and Daughters regret the delay to your railings, and remain, Madam, very truly stuck.",
    "Ma, it's good iron here. You'd cry. I told it about you.",
    "He came up out of the line grey as a plate, and would only say that it had knocked politely. We don't tell the children that.",
    "Made: eight pins, black. Not for sale. Not for show. I hope I have made too many.",
    "To whoever has my shop now: the left bellows sticks. You have to swear at it.",
    "Dear Mother, this will be sent on the 14th together with everybody's, so that nobody's mother is first.",
    "Item 1: I miss you. Item 2: as item 1. Carried unanimously. Josef from Boilers",
    "They built the wall on a Tuesday. Your sister was on early shift. It was only meant to be until Friday.",
    "Dear Papa on the other side, I can see your chimney. If it smokes twice I will know.",
    "Dad, don't come after us. Cap says the Door's jammed. Cap checks it every night. I've seen her face when she does.",
    "Eleven names. I said I would write to all eleven mothers. I have got as far as Dear. I. H.",
    "For M., who is seven today. I have your other mitten. I know you took the clock apart. I'm not cross.",
    "To the next lot. Bring a pear. B. Moss"],
    'letter', ['#e4d8b8', BRICK], n=28, reward=['truce_token*12', 'spare_hat'], text='Six expeditions wrote home, and no post ever left.')

# --- bodies -----------------------------------------------------------------------------------------------------------
def hat(n, y=32, parent='head'):
    K = '#232125'
    return [P('hat', (0, y, 0), {
        1: [B((-8, 0, -8), (16, 1, 16), K, 'cloth'), B((-4, 1, -4), (8, 5, 8), K, 'cloth'), B((-5, 1, -5), (10, 1, 10), '#6a6456', 'cloth')],
        2: [B((-5, -2, -4), (10, 9, 9), '#f4efe4', 'fur'), B((-4, 7, -3), (8, 5, 7), '#f4efe4', 'fur'), B((-7, -8, -2), (3, 7, 5), '#e6dfd0', 'fur'), B((4, -8, -2), (3, 7, 5), '#e6dfd0', 'fur'), B((-2, -6, 5), (4, 3, 1), '#2b3f63', 'cloth')],
        3: [B((-5, -1, -5), (10, 2, 10), K, 'cloth'), B((-4, 1, -4), (8, 10, 8), BRICK, 'cloth'), B((-3, 2, -5), (6, 7, 1), BRASS, 'metal'), B((-1, 11, -1), (2, 2, 2), WHITE, 'fur')],
        4: [B((-6, 0, -6), (12, 1, 12), K, 'cloth'), B((-4, 1, -4), (8, 12, 8), K, 'cloth'), B((-5, 2, -5), (10, 2, 10), '#7a4a26', 'cloth')],
        5: [B((-5, -1, -4), (10, 3, 10), '#8a8e8f', 'cloth'), B((-4, -1, -8), (8, 1, 4), '#5f6364', 'cloth')],
        6: [B((-5, -9, -3), (10, 10, 8), ORANGE, 'cloth'), B((-6, -11, -5), (12, 3, 10), '#ffa05a', 'fur')],
        7: [B((-6, 0, -6), (12, 1, 12), '#d9483b', 'cloth'), B((-4, 1, -4), (4, 6, 8), BRICK, 'cloth'), B((0, 1, -4), (4, 6, 8), POWDER, 'cloth'), B((-1, 7, -1), (2, 3, 2), ORANGE, 'fur')]}[n], parent=parent)]


def lessons(y=18, w=8, d=4, parent='body'):
    """What a creature puts on once it has learned your habit. Java shows one at a time."""
    h, x = w // 2, d // 2
    L = lambda n, boxes: P('l_' + n, (0, y, 0), boxes, parent=parent, role='extra:' + n)
    return [L('quick', [B((-h - 2, -8, -x - 2), (w + 4, 6, d + 4), STRAW, 'fur'), B((-h - 2, 0, -x - 2), (w + 4, 5, d + 4), '#e3c873', 'fur')]),
            L('heavy', [B((-h - 5, 3, -x - 1), (5, 5, d + 2), IRON, 'metal'), B((h, 3, -x - 1), (5, 5, d + 2), IRON, 'metal'), B((-h - 1, -9, -x - 1), (w + 2, 4, d + 2), IRON, 'metal')]),
            L('behind', [B((-h - 1, -9, x + 1), (w + 2, 15, 1), PLANK, 'wood'), B((-3, -1, x + 2), (2, 3, 1), WHITE, 'plain'), B((1, -1, x + 2), (2, 3, 1), WHITE, 'plain'), B((-2, 0, x + 3), (1, 1, 1), SOOT), B((1, 0, x + 3), (1, 1, 1), SOOT)]),
            L('area', [B((h - 1, 0, x), (1, 22, 1), WOOD, 'wood'), B((h, 15, x), (9, 6, 1), '#d9483b', 'cloth')]),
            L('shot', [B((-h - 3, -10, -x - 5), (w + 6, 18, 2), PLANK, 'wood'), B((-h - 4, -6, -x - 6), (w + 8, 2, 1), IRON, 'metal'), B((-h - 4, 3, -x - 6), (w + 8, 2, 1), IRON, 'metal')]),
            L('helper', [B((h, -8, -x - 2), (6, 11, d + 4), '#cbbf98', 'letters'), B((-h - 6, -8, -x - 2), (6, 11, d + 4), '#cbbf98', 'letters')])]


def held(*boxes, arm='arm_r', at=(-6, 13, -1)): return [P('held', at, list(boxes), parent=arm)]


ARMS = {
    1: held(B((-1, -10, -1), (2, 30, 2), PLANK, 'wood'), B((-3, 20, -1), (6, 2, 2), '#f1ede2', 'wood')) + [P('bell', (6, 12, -1), [B((-2, -5, -2), (4, 5, 4), BRASS, 'metal')], parent='arm_l')],
    2: held(B((0, 0, -16), (1, 1, 18), BRASS, 'metal'), B((-1, -1, -19), (3, 3, 3), '#bfe3ff', 'glass', glow=True)) + [P('book', (6, 12, -2), [B((-2, -2, -3), (5, 7, 2), '#2b3f63', 'letters')], parent='arm_l')],
    3: held(B((-1, 0, -20), (2, 2, 26), WOOD, 'wood'), B((0, 1, -28), (1, 1, 10), '#dfe4e8', 'metal'), B((-1, -2, 4), (2, 4, 6), WOOD, 'wood')),
    4: held(B((-1, -4, -1), (2, 20, 2), WOOD, 'wood'), B((-4, 15, -3), (8, 6, 6), '#3a383d', 'metal')),
    5: held(B((-1, -2, -1), (2, 18, 2), '#a9adae', 'metal'), B((-3, 15, -1), (6, 3, 2), '#a9adae', 'metal'), B((-3, 18, -1), (2, 4, 2), '#a9adae', 'metal'), B((1, 18, -1), (2, 4, 2), '#a9adae', 'metal')),
    6: held(B((-1, -8, -1), (2, 26, 2), WOOD, 'wood'), B((-1, 18, -5), (2, 2, 5), IRON, 'metal'), B((-1, 14, -5), (2, 4, 1), IRON, 'metal')) + [P('coil', (0, 18, 0), [B((-6, -7, -3), (12, 3, 6), '#cbb27a', 'cloth'), B((-2, -6, 2), (7, 9, 2), '#cbb27a', 'cloth')], parent='body')]}
SKIN = ['#e3b99a', '#f0cdb4', '#c98e6b', '#9a6a4c', '#d9a07c', '#7a5038']


def uniform(n, skin=None, hair='#5a4632', hair_style='short', extra=(), age='adult', arms=True, style=None):
    top, legs = COAT[n - 1], ['#8d8570', '#f1ece0', '#f1ece0', '#2b2a2d', '#63676a', '#5a4a3a'][n - 1]
    return person(skin or SKIN[n - 1], hair, top, legs, style=style or ['robe', 'coat', 'uniform', 'apron', 'coat', 'coat'][n - 1], hair_style=hair_style, age=age, extra=[*hat(n), *(ARMS[n] if arms else []), *extra])


def seated(coat, hatn):
    return [P('chair', (0, 0, 0), [B((-6, 8, -5), (12, 2, 12), PLANK, 'wood'), B((-6, 10, 5), (12, 14, 2), PLANK, 'wood'), *[B((x, 0, z), (2, 8, 2), WOOD, 'wood') for x in (-6, 4) for z in (-5, 5)]]),
            P('body', (0, 10, 1), [B((-4, 0, -2), (8, 12, 5), coat, 'cloth')], role='body'),
            P('leg_l', (2, 11, -1), [B((-1, -1, -9), (3, 3, 10), '#8d8570', 'cloth'), B((-1, -10, -10), (3, 10, 3), '#8d8570', 'cloth')]), P('leg_r', (-2, 11, -1), [B((-2, -1, -9), (3, 3, 10), '#8d8570', 'cloth'), B((-2, -10, -10), (3, 10, 3), '#8d8570', 'cloth')]),
            P('hands', (0, 15, -3), [B((-5, 0, -5), (10, 3, 6), coat, 'cloth'), B((-3, 1, -7), (6, 1, 4), WHITE, 'letters')]),
            P('head', (0, 22, 1), [B((-4, 0, -4), (8, 8, 8), SKIN[0], 'face:calm')], role='head'), *hat(hatn, 30)]


# --- troops: one template, six outfits --------------------------------------------------------------------------------
TROOPS = [('Doorkeeper', [atk('push', 18, 70, 4, .6, 'MIND OUT', radius=4), atk('melee', 16, 45, 3.5, .8, 'SHOO', arc=120)], 'Never starts it. Will stand in a doorway until one of you dies of old age.'),
          ('Proctor', [atk('beam', 26, 90, 14, .9, 'OBSERVE', color=POWDER, length=14, sweep=40, ticks=24), atk('melee', 15, 40, 3, .7, 'TUT')], 'Burns a neat line in the grass with a lens, and labels it.'),
          ('Redcoat', [atk('shoot', 28, 75, 18, 1.1, 'PRESENT', pose='aim', look='iron_nugget', speed=2.2), atk('charge', 20, 80, 9, 1, 'FIX!', length=9)], 'One ball, one bayonet, and the same order as always.'),
          ('Striker', [atk('slam', 26, 80, 4, 1.3, 'HUP', radius=4), atk('melee', 18, 45, 3, 1, 'CLANG')], 'Swings slowly. You will only need to be wrong once.'),
          ('Shift Hand', [atk('melee', 14, 35, 3, .7, 'AND ONE'), atk('shoot', 20, 90, 12, .6, 'CATCH', look='line_rivet', count=2, arc=True)], 'Alone he is a man with a spanner. He is never alone.'),
          ('Roper', [atk('pull', 22, 90, 10, .5, 'HOOK', radius=9), atk('zone', 26, 120, 13, .7, 'FLARE', color=ORANGE, radius=3, ticks=60, look='flame')], 'Pulls you off your feet and lights the place where you land.')]
def bare_hands(body):
    """Their own tools are extras, so that they can put them down and pick up a copy of yours."""
    return [{**p, 'role': 'extra:own'} if p['name'] == 'held' else p for p in body]


for i, (n, a, t) in enumerate(TROOPS, 1):
    mob(f'soldier_{i}', n, bare_hands(uniform(i, extra=lessons())), hits=[6, 4, 5, 6, 4, 4][i - 1], hurts='normal', speed=[.8, .95, 1, .85, 1.05, 1.15][i - 1], mood='neutral', box=(.7, 1.95), traits=['pack'] if i == 5 else [], attacks=a, drops=[('truce_token', 0, 2, .6)], voice='person', gesture=['shell', 'spit', 'throw', 'charge', 'throw', 'grab'][i - 1], text=t)
mob('deserter', 'Deserter', bare_hands(person('#d9a07c', '#8a6a3a', BRICK, '#63676a', style='rags', hair_style='beard', extra=[*hat(4), P('scarf', (0, 24, 0), [B((-5, -2, -3), (10, 3, 6), ORANGE, 'cloth'), B((1, -10, -3), (3, 9, 1), ORANGE, 'cloth')], parent='body'), *ARMS[5], *lessons()])),
    hits=5, box=(.7, 1.95), attacks=[atk('melee', 15, 40, 3, .8, 'SORRY'), atk('shoot', 26, 90, 14, .9, 'DUCK', look='iron_nugget', speed=2), atk('push', 18, 100, 3, .5, 'BACK', radius=3)], drops=[('truce_token', 1, 3, .9), ('letters', 1, 1, .08)], voice='person', gesture='throw', text='Two peoples badly mixed, in a third people\'s hat. Gives up at half.')
for i, (n, t) in enumerate([('Waiter', 'He is not serving. He is waiting.'), ('Fellow', 'Has been about to publish since spring.'), ('Off-duty Redcoat', 'Off duty for two hundred years. Still marching.'), ('Smith', 'Hums. Holds things up to the light. Sighs.'), ('Colleague', 'On a break. The break is on the timetable.'), ('Tent-dweller', 'Has checked your knots already.')], 1):
    mob(f'folk_{i}', n, uniform(i, skin=SKIN[(i + 2) % 6], hair=['#6a5a42', '#efe8da', '#3a2a20', '#1f1a18', '#a8763a', '#8a8078'][i - 1], hair_style=['long', 'bun', 'short', 'beard', 'bald', 'long'][i - 1], arms=False), hits=6, hurts='light', speed=.8, mood='calm', box=(.7, 1.95), voice='person', gesture='shell', text=t)
mob('understudy', 'Understudy', [P('body', (0, 12, 0), [B((-4, 0, -2), (8, 12, 5), STRAW, 'fur'), B((-5, 8, -3), (10, 2, 7), WOOD, 'cloth'), B((-3, 2, -3), (6, 5, 1), WHITE, 'letters')], role='body'), P('head', (0, 24, 0), [B((-4, 0, -4), (8, 8, 8), '#e6dcc0', 'face:calm')], role='head'), *hat(7),
    P('arm_r', (-6, 22, 0), [B((-2, -11, -2), (4, 13, 4), STRAW, 'fur'), B((-2, -3, -3), (4, 2, 6), WOOD, 'cloth')], role='arm'), P('arm_l', (6, 22, 0), [B((-2, -11, -2), (4, 13, 4), STRAW, 'fur'), B((-2, -3, -3), (4, 2, 6), WOOD, 'cloth')], role='arm'),
    P('leg_r', (-2, 12, 0), [B((-2, -12, -2), (4, 12, 4), '#8a6f4a', 'cloth')], role='leg'), P('leg_l', (2, 12, 0), [B((-2, -12, -2), (4, 12, 4), '#8a6f4a', 'cloth')], role='leg'), *lessons()], hits=6, speed=1.1, box=(.7, 1.95), traits=['guards'],
    attacks=[atk('melee', 15, 38, 3.2, 1, 'LIKE THIS?', arc=110), atk('leap', 20, 90, 8, 1, 'LIKE YOU', radius=2.5), atk('shoot', 24, 90, 14, .8, 'AND THIS?', look='stick', speed=1.8)], drops=[('waitwheat', 1, 3, .8), ('truce_token', 1, 3, .5)], voice='wood', gesture='throw', text='It has been cast as you. It has read all the reviews.')
mob('old_fault', 'Old Fault', person(CHALK, CHALK, '#dcd7c6', '#c4d2dc', style='coat', hair_style='bald', extra=[P('number', (0, 19, -3), [B((-3, -4, -1), (6, 7, 1), '#d9483b', 'letters')], parent='body'), P('crowbar', (-6, 13, -1), [B((-1, -4, -20), (2, 2, 30), '#c4d2dc', 'chalk'), B((-3, -4, -22), (6, 2, 3), '#c4d2dc', 'chalk')], parent='arm_r'), P('cap', (0, 32, 0), [B((-6, 0, -6), (12, 2, 12), '#c4d2dc', 'chalk'), B((-4, 2, -4), (8, 5, 8), '#e6e2d4', 'chalk')], parent='head')]),
    hits=14, hurts='heavy', speed=.75, size=3.2, box=(2.2, 6), attacks=[atk('slam', 28, 80, 6, 1.2, 'HEAVE', radius=6, color=POWDER, rings=1), atk('melee', 22, 50, 5.5, 1, 'HO', arc=140, color=POWDER)], drops=[('ink_sac', 1, 3, .8), ('truce_token', 2, 4, 1)], voice='chalk', text='A mistake that has had three hundred years to grow.')
mob('sitter', 'Chair in the Road', seated(WOOL, 1), hits=20, hurts='light', mood='calm', move='still', box=(.9, 1.9), voice='person', gesture='shell', text='Sings. Will not move. Will not hit you either.')
mob('straw_recruit', 'Straw Recruit', [P('body', (0, 0, 0), [B((-1, 0, -1), (2, 22, 2), WOOD, 'wood'), B((-4, 10, -3), (8, 9, 6), STRAW, 'fur')], role='body'), P('arm_r', (0, 17, 0), [B((-11, -1, -1), (22, 2, 2), PLANK, 'wood')], role='sway'), P('head', (0, 22, 0), [B((-3, 0, -3), (6, 6, 6), '#c9b184', 'face:calm')], role='head')],
    hits=1, hurts='light', move='hop', attacks=[atk('melee', 20, 50, 2.5, .8, 'THREE')], drops=[('waitwheat', 0, 1, .3)], voice='wood')
mob('chalk_hand', 'Chalk Crew', person(CHALK, CHALK, '#e6e2d4', '#dcd7c6', style='coat', extra=[P('wheel', (0, 12, -6), [B((-7, 0, -1), (14, 2, 2), '#c4d2dc', 'chalk'), B((-7, 10, -1), (14, 2, 2), '#c4d2dc', 'chalk'), B((-7, 2, -1), (2, 8, 2), '#c4d2dc', 'chalk'), B((5, 2, -1), (2, 8, 2), '#c4d2dc', 'chalk')], parent='body')]),
    hits=2, hurts='light', speed=.9, attacks=[atk('melee', 18, 45, 2.5, .8, 'HEAVE', color=CHALK)], voice='chalk', text='An old mistake, drawn from memory.')

# --- wild things ------------------------------------------------------------------------------------------------------
def hound(c, c2, big=False):
    return quad(c, c2, length=15, height=11, leg=9, head='dog', pattern='fur') + [
        P('ear', (0, 19, -11), [B((-1 if big else 0, 0, 0), (15, 17, 2), '#55626c', 'stone'), B((2, 4, -1), (9, 1, 1), CHALK), B((2, 7, -1), (6, 1, 1), CHALK), B((2, 10, -1), (8, 1, 1), CHALK)], parent='head', rot=(0, 0, -14), role='ear'), *lessons(14, 9, 14)]


mob('tryhound', 'Tryhound', hound('#d8d2c0', '#8b867a'), hits=3, speed=1.25, traits=['pack'], attacks=[atk('leap', 16, 55, 6, .9, 'HUP', radius=2), atk('melee', 14, 35, 2.5, .7, 'SNAP')], drops=[('slate_ear', 0, 1, .5), ('bone', 0, 2, .5)], voice='beast', text='Takes down what you do on its ear and barks it to the others.')


def lizard(heads, side=None):
    c, d = '#5f86a3', '#d98a4a'; h = [(-1, c), (1, d)] if heads == 2 else [(0, c if side != 'r' else d)]; w = 10 if heads == 2 else 6
    out = [P('body', (0, 6, 0), [B((-w // 2, -2, -9), (w // 2, 6, 19), h[0][1], 'scales'), B((0, -2, -9), (w // 2, 6, 19), h[-1][1], 'scales'), *[B((0, 4, z), (1, 1, 2), WHITE) for z in range(-8, 10, 4)]], role='body')]
    for s, k in h: out += [P(f'head{s}', (s * 4, 8, -9), [B((-3, -2, -9), (6, 5, 9), k, 'scales'), B((-3, 3, -5), (2, 2, 2), WHITE), B((1, 3, -5), (2, 2, 2), WHITE), B((-3, 4, -6), (2, 1, 1), SOOT), B((1, 4, -6), (2, 1, 1), SOOT)], rot=(0, -s * 24, 0), role='head')]
    for n, (x, z) in enumerate([(-w // 2, -6), (w // 2, -6), (-w // 2, 7), (w // 2, 7)]): out.append(P(f'leg{n}', (x, 6, z), [B((-2, -6, -2), (4, 6, 4), h[0][1] if x < 0 else h[-1][1], 'scales')], role='leg'))
    return out + [P('tail', (0, 7, 10), [B((-2, -1, 0), (4, 3, 14), h[0][1], 'scales')], role='tail')]


mob('secondling', 'Secondling', lizard(2), hits=4, speed=1.05, box=(1.1, .9), traits=['splits:secondling_half:2'], attacks=[atk('cone', 20, 70, 5, .9, 'HISS-HISS', angle=80), atk('melee', 15, 40, 3, .8, 'CHOMP', arc=140)], drops=[('split_scale', 1, 1, .6)], voice='beast', gesture='spit', text='There is a dotted line down its back. It means it.')
mob('secondling_half', 'Second Half', lizard(1, 'r'), hits=2, hurts='light', speed=1.25, box=(.8, .8), traits=['flees'], attacks=[atk('melee', 13, 35, 2.5, .7, 'CHOMP')], drops=[('split_scale', 0, 1, .5)], voice='beast', text='One half has learned to fear you. The other has only learned.')
mob('scarecut', 'Scarecut', [P('leg_r', (0, 14, 0), [B((-1, -14, -1), (3, 14, 3), WOOD, 'wood')], role='bob'), P('body', (0, 14, 0), [B((-6, 0, -3), (12, 14, 7), '#8a6f4a', 'cloth'), B((-7, -2, -4), (14, 3, 9), STRAW, 'fur'), B((-2, 4, -4), (5, 5, 1), POWDER, 'cloth')], role='body'),
    P('arm_r', (-6, 26, 0), [B((-14, -2, -1), (14, 3, 3), '#8a6f4a', 'cloth'), B((-18, -3, -2), (5, 5, 5), STRAW, 'fur')], parent='body', role='arm'), P('arm_l', (6, 26, 0), [B((0, -2, -1), (14, 3, 3), '#8a6f4a', 'cloth'), B((13, -3, -2), (5, 5, 5), STRAW, 'fur')], parent='body', role='arm'),
    P('head', (0, 28, 0), [B((-5, 0, -5), (10, 10, 10), '#d8c39a', 'face:angry')], role='head'), P('brim', (0, 37, 0), [B((-8, 0, -8), (16, 1, 16), '#7a5f3a', 'cloth'), B((-4, 1, -4), (8, 6, 8), '#7a5f3a', 'cloth')], parent='head', rot=(0, 0, 9)),
    P('w_blade', (-16, 25, 0), [B((-1, -2, -20), (2, 2, 22), '#c3c8cc', 'metal')], parent='arm_r', role='extra:blade'), P('w_shot', (-16, 25, 0), [B((-1, -11, -3), (2, 22, 2), WOOD, 'wood'), B((0, -10, 1), (1, 20, 1), WHITE)], parent='arm_r', role='extra:bow'),
    P('w_heavy', (-16, 25, 0), [B((-1, -2, -18), (2, 2, 20), WOOD, 'wood'), B((-4, -5, -24), (8, 8, 7), IRON, 'metal')], parent='arm_r', role='extra:maul')], hits=5, move='hop', box=(.9, 2.3),
    attacks=[atk('melee', 17, 45, 3.2, 1, 'SNICK', arc=120), atk('shoot', 24, 80, 14, .9, 'STRAW!', look='stick', speed=1.6), atk('slam', 25, 110, 4, 1.2, 'THUD', radius=4)], drops=[('waitwheat', 1, 3, .8), ('string', 0, 2, .5)], voice='wood', gesture='throw', text='Carries whatever you carry. Swap, and it has to swap too.')
mob('pikehedge', 'Pikehedge', [P('body', (0, 10, 0), [B((-9, -9, -9), (18, 18, 18), '#4f7a4a', 'fur'), B((-10, -5, -5), (20, 10, 10), '#5f8d52', 'fur'), B((-5, -10, -5), (10, 20, 10), '#5f8d52', 'fur'), B((-5, -5, -10), (10, 10, 20), '#5f8d52', 'fur')], role='spin'),
    P('eyes', (0, 13, -11), [B((-4, 0, 0), (3, 4, 1), WHITE), B((1, 0, 0), (3, 4, 1), WHITE), B((-3, 1, -1), (1, 2, 1), SOOT), B((2, 1, -1), (1, 2, 1), SOOT)]),
    *[P('t_' + n, (0, 10, 0), [B((a, b, -19), (1, 1, 9), '#c9b184', 'bone') for a in (-5, 0, 5) for b in (-5, 0, 5)], rot=(0, r, 0), role='extra:' + n) for n, r in (('front', 0), ('back', 180), ('left', 90), ('right', -90))]],
    hits=5, move='roll', box=(1.2, 1.2), attacks=[atk('charge', 22, 80, 12, 1.1, 'RUSTLE', length=12), atk('slam', 20, 90, 3, .8, 'PRICKLE', radius=3)], drops=[('thornwood', 1, 2, .8)], voice='leaves', gesture='charge', text='Grows thorns on the side you hit last. It has four sides.')
mob('backchat', 'Backchat', [P('body', (0, 5, 0), [B((-8, -1, -6), (16, 9, 15), '#6a8f5a', 'spots'), B((-8, 7, -7), (5, 5, 5), '#7fa56a'), B((3, 7, -7), (5, 5, 5), '#7fa56a'), B((-7, 9, -8), (3, 2, 1), SOOT), B((4, 9, -8), (3, 2, 1), SOOT), B((-7, 3, -8), (14, 1, 2), '#3f5a36')], role='body'),
    P('throat', (0, 4, -6), [B((-5, -3, -5), (10, 6, 5), '#e6dcae', 'skin')], parent='body', role='bob'), P('full', (0, 4, -6), [B((-10, -4, -14), (20, 13, 13), '#f0d27a', 'skin'), B((-7, -2, -15), (14, 9, 1), '#f7e3a6', 'skin')], parent='body', role='extra:full'),
    *[P(f'leg{n}', (x, 5, z), [B((-2, -5, -5), (4, 5, 8), '#5a7a4c')], role='leg') for n, (x, z) in enumerate([(-8, -3), (8, -3), (-9, 7), (9, 7)])]], hits=5, move='hop', box=(1.1, 1), attacks=[atk('leap', 18, 70, 7, .8, 'BRRP', radius=2.5), atk('cone', 24, 90, 6, .8, 'BLAH', angle=70)], drops=[('drumskin', 1, 1, .6), ('slime_ball', 0, 2, .5)], voice='beast', gesture='spit', text='Swallows a hit and gives it back as an argument. Wait for the croak.')
mob('rivetjack', 'Rivetjack', bug('#5c6064', ORANGE, legs=6, shell=True) + [P(f'tong{s}', (s * 8, 8, -8), [B((-2, -2, -14), (4, 4, 14), IRON, 'metal'), B((-4, -3, -20), (3, 6, 8), ORANGE, 'metal'), B((2, -3, -20), (3, 6, 8), ORANGE, 'metal')], rot=(0, -s * 14, 0), role='arm') for s in (-1, 1)],
    hits=5, speed=.95, box=(1.2, .9), traits=['front_armour'], attacks=[atk('grab', 20, 90, 4, .6, 'CLACK', ticks=30, effect='weakness:4:0'), atk('melee', 16, 45, 3, .9, 'SNIP', arc=60)], drops=[('line_rivet', 1, 3, .8), ('line_scale', 0, 1, .4)], voice='metal', gesture='grab', text='Built out of tongs, by tongs.')
mob('linewalker', 'Linewalker', [P('body', (0, 40, 0), [B((-3, 0, -2), (6, 16, 5), '#3f4a52', 'skin')], role='body'), P('head', (0, 40, -1), [B((-3, -9, -4), (6, 9, 6), '#cfd6d8', 'skin'), B((-2, -6, -5), (1, 3, 1), SOOT), B((1, -6, -5), (1, 3, 1), SOOT)], role='head'),
    *[P(f'leg_{s}', (s * 3, 55, 0), [B((-1, 0, -1), (2, 14, 2), '#3f4a52'), B((s * 6 - 1, 12, -1), (2, 4, 2), '#3f4a52'), B((min(0, s * 6), 12, -1), (6, 2, 2), '#3f4a52'), B((s * 6 - 1, -55, -1), (2, 68, 2), '#4d5a63')], role='leg') for s in (-1, 1)],
    *[P(f'arm_{s}', (s * 4, 42, 0), [B((-1, -32, -1), (2, 34, 2), '#4d5a63'), B((-2, -38, -2), (4, 7, 4), '#cfd6d8', 'skin')], role='arm') for s in (-1, 1)]], hits=5, hurts='heavy', speed=.8, box=(.9, 3.6), traits=['invisible_far', 'climbs'], attacks=[atk('blink', 26, 140, 20, .5, '...', behind=True), atk('grab', 24, 90, 4, .9, 'UP YOU COME', ticks=40), atk('melee', 20, 50, 4.5, 1, 'SWISH', arc=140)],
    drops=[('long_sinew', 1, 2, .7), ('line_scale', 0, 2, .5)], voice='whisper', gesture='grab', text='Hangs under the lines by day. Its shadow arrives first.')


def revision(n):
    legs = [(-5, -6), (5, -6), (-5, 7), (5, 7), (0, 7)][:3 + min(n, 2)]
    return [P('body', (0, 10, 0), [B((-6, -2, -9), (12, 10, 18), CHALK, 'chalk'), B((-3, 0, -10), (6, 7, 1), '#d9483b', 'letters'), *[B((-1, 8, z), (2, 3 + n, 2), POWDER, 'chalk') for z in range(-6, 8, 5)]], role='body'),
            P('head', (0, 16, -9), [B((-4, -3, -8), (8, 7, 8), CHALK, 'chalk'), B((-3, 1, -9), (2, 2, 1), POWDER), B((1, 1, -9), (2, 2, 1), POWDER)], role='head'), P('jaw', (0, 13, -10), [B((-4, -2, -7), (8, 2, 7), '#c4d2dc', 'chalk')], parent='head', role='jaw'),
            *[P(f'leg{k}', (x, 9, z), [B((-2, -9, -2), (3 + (k == n), 9, 3), '#e0dccd', 'chalk')], role='leg') for k, (x, z) in enumerate(legs)],
            *([P('wing', (0, 18, 0), [B((-16, 0, -4), (32, 1, 9), '#c4d2dc', 'chalk')], role='sway')] if n > 1 else []), *([P('horn', (0, 20, -14), [B((-1, 0, -8), (2, 2, 10), '#d9483b')], parent='head')] if n > 2 else [])]


for i in (3, 2, 1):
    mob(f'revision_{i}', f'Revision {i}', revision(i), hits=2 + i, hurts='normal', speed=.9 + .12 * i, size=.8 + .18 * i, traits=[f'splits:revision_{i + 1}:1'] if i < 3 else [], attacks=[atk('melee', 16, 45, 3, .8, 'DRAFT', color=POWDER), *([atk('charge', 20, 80, 9, 1, 'AGAIN', color=POWDER, length=9)] if i > 1 else []), *([atk('cone', 24, 90, 6, 1.1, 'FINAL', color='#d9483b', angle=70)] if i > 2 else [])],
        drops=[('ink_sac', 1, 2, .8), *([('truce_token', 2, 4, 1), ('hard_lesson', 1, 1, .1)] if i == 3 else [])], voice='chalk', text=['First version. It knows.', 'Second version. Better legs.', 'Last version. The best, and the most tired.'][i - 1])

mob('swatch_sheep', 'Swatch Sheep', quad('#efe8d8', '#4a4038', length=14, height=11, leg=7, head='goat', pattern='fur') + [P('swatch', (0, 14, 0), [B((-7, -4, -8), (7, 10, 6), POWDER, 'stripes'), B((0, -4, -8), (7, 10, 6), ORANGE, 'spots'), B((-7, -4, -2), (7, 10, 6), '#e8b23c', 'spots'), B((0, -4, -2), (7, 10, 6), BRICK, 'stripes'), B((-7, -4, 4), (14, 10, 5), '#8fae7a', 'letters')], parent='body')],
    hits=2, mood='shy', drops=[('swatch_wool', 1, 3, 1), ('mutton', 1, 2, .8)], voice='beast', text='Every fleece is another idea for a carpet.')
mob('spare', 'Spare', quad('#8a6a4a', '#3a2c20', length=20, height=12, leg=13, head='horse', tail=True) + [P('leg_fifth', (0, 13, 0), [B((-2, -13, -2), (4, 13, 4), '#a98a62')], role='leg')], hits=6, speed=1.3, mood='calm', size=1.1, traits=['carries'], drops=[('leather', 0, 2, .7)], voice='beast', text='A horse with a fifth leg, in case.')
mob('pressure_moth', 'Pressure Moth', [P('body', (0, 6, 0), [B((-1, -1, -4), (3, 3, 9), '#8a7a6a', 'fur')], role='body'), *[P(f'wing{s}', (s, 7, 0), [B((0 if s > 0 else -11, 0, -6), (11, 1, 12), ORANGE, 'spots', glow=True)], parent='body', role='wing') for s in (-1, 1)]], hits=1, mood='shy', move='fly', box=(.7, .5), traits=['flees'], drops=[('line_scale', 0, 1, .4)], voice='moth', text='They sit where the push is strongest. When they all fly up, step back.')
mob('tester_finch', 'Tester Finch', bird('#e8b23c', '#6a4a2a') + [P('bib', (0, 4, -3), [B((-1, -2, -1), (3, 3, 1), WHITE, 'cloth')], parent='body')], hits=1, mood='shy', move='fly', size=.8, traits=['flees'], drops=[('trial_berry', 1, 2, .8)], voice='bird', text='Eats one of everything. Eats two of what is safe.')

# --- minibosses -------------------------------------------------------------------------------------------------------
L1 = [('hard_lesson', 1, 1, .5), ('proofsteel', 1, 3, 1), ('truce_token', 3, 6, 1)]
miniboss('sixth_hill', 'The Sixth Hill', 'It was missing its number', golem('#8d897c', '#6f6b60', height=48, pattern='stone') + [P('turf', (0, 40, 2), [B((-17, 0, -12), (34, 8, 26), '#8fae5a', 'fur'), B((-13, 8, -8), (26, 6, 18), '#9cbb62', 'fur'), B((-7, 14, -3), (14, 4, 9), '#a9c76c', 'fur'), B((2, 18, 0), (3, 14, 3), WOOD, 'wood'), B((-3, 28, -5), (13, 10, 13), '#6f9a4a', 'fur'), B((-11, 14, -7), (5, 8, 2), WHITE, 'stone')], parent='body')],
         size=1.5, speed=.7, traits=['back_weak'], encore=[atk('safe', 46, 190, 26, 1.2, 'AVALANCHE', gaps=3, radius=18), atk('lines', 30, 110, 20, 1.1, 'FURROW', count=5, length=20, width=3)], phases=[phase(1, [atk('slam', 30, 90, 8, 1.2, 'RUMBLE', radius=7, rings=1), atk('rain', 30, 140, 16, 1, 'SOD', count=6, radius=9, look='dirt'), atk('melee', 25, 60, 5, 1, 'HEAVE')]), phase(.5, [atk('charge', 32, 110, 16, 1.4, 'DOWNHILL', length=16), atk('slam', 30, 90, 8, 1.2, 'RUMBLE', radius=7, rings=2), atk('rain', 26, 120, 16, 1, 'SOD', count=9, radius=10, look='dirt')], say='Six! it says, in the voice of a landslip. SIX!')],
         start='A hill turns round to look at you.', end='It lies down in its row. Somebody has given it a number.', music='miniboss', drops=L1 + [('field_stone', 8, 16, 1)], voice='stone', gesture='charge', tip='Its back is weak. Let it charge past you, then hit it from behind.')
miniboss('footnote', 'The Footnote', '1. See above', [P('gown', (0, 10, 0), [B((-9, -4, -7), (18, 14, 14), '#3f5f7a', 'cloth'), B((-7, 10, -5), (14, 14, 10), '#5f86a3', 'metal'), B((-11, -7, -9), (22, 4, 18), '#2f4a60', 'cloth')], role='body'),
    P('head', (0, 34, 0), [B((-5, 0, -5), (10, 10, 10), '#b9724a', 'metal'), B((-3, 5, -6), (2, 2, 1), '#ffe9a8', glow=True), B((1, 5, -6), (2, 2, 1), '#ffe9a8', glow=True), B((-3, 1, -10), (6, 4, 5), BRASS, 'metal')], role='head'), *hat(2, 44), P('one', (10, 50, 0), [B((-1, 0, -1), (2, 9, 2), WHITE, glow=True), B((-3, 7, -1), (2, 2, 2), WHITE, glow=True)], role='bob'),
    P('arm_r', (-9, 31, 0), [B((-4, -14, -2), (4, 14, 4), '#5f86a3', 'metal'), B((-3, -15, -24), (1, 1, 24), BRASS, 'metal')], role='arm'), P('arm_l', (9, 31, 0), [B((0, -14, -2), (4, 14, 4), '#5f86a3', 'metal'), B((-2, -17, -8), (9, 2, 10), WHITE, 'letters')], role='arm')],
    size=1.3, move='float', encore=[atk('beam', 28, 120, 20, 1, 'SEE APPENDIX', color=POWDER, length=20, sweep=300, ticks=60), atk('summon', 30, 260, 20, tell='CO-AUTHORS', mob='soldier_2', count=1)], first=[('ibid', 1)], phases=[phase(1, [atk('custom', 20, 120, 24, 1.1, 'IBID.', hook='correction', color=POWDER), atk('beam', 26, 100, 16, .9, 'OBSERVE', color=POWDER, length=16, sweep=70, ticks=30), atk('shoot', 20, 80, 18, .8, 'ERRATUM', look='paper', count=3, spread=24)]), phase(.5, [atk('custom', 18, 100, 24, 1.1, 'OP. CIT.', hook='correction', color=POWDER), atk('zone', 24, 130, 14, .8, 'CF.', radius=5, ticks=90, look='enchant'), atk('shoot', 18, 70, 18, .8, 'ERRATA', look='paper', count=5, spread=40)], say='As I said ten seconds ago, but correctly.')],
    start='You did that wrong. I will show you what you did.', end='No further notes.', music='miniboss', drops=L1 + [('blue_copper', 6, 12, 1)], voice='metal', gesture='spit', tip='It strikes the places where you stood a moment ago. Keep walking and never go back the way you came.')
miniboss('standing_order', 'The Standing Order', 'Twelve coats and nobody in them', person(BRICK, BRICK, BRICK, '#f1ece0', style='uniform', hair_style='bald', extra=[P('collar', (0, 24, 0), [B((-6, 0, -5), (12, 9, 10), '#d9a63a', 'metal'), B((-5, 1, -6), (10, 7, 1), SOOT)], parent='head'), *hat(3, 38), *ARMS[3], P('sash', (0, 18, 0), [B((-5, -6, -3), (10, 3, 6), WHITE, 'cloth'), B((-9, 4, -3), (5, 3, 6), BRASS, 'metal'), B((4, 4, -3), (5, 3, 6), BRASS, 'metal')], parent='body')]),
    size=1.35, traits=['guards'], encore=[atk('safe', 44, 190, 24, 1.2, 'FULL VOLLEY', gaps=2, radius=18), atk('custom', 24, 100, 24, 1.1, 'ABOUT TURN', hook='where_you_go', color='#a33b2e')], first=[('twelfth_coat', 1)], phases=[phase(1, [atk('lines', 26, 70, 18, 1, 'ONE', count=5, length=18, width=2), atk('slam', 26, 70, 18, 1, 'TWO', radius=7), atk('charge', 26, 70, 18, 1.1, 'THREE', length=16)]), phase(.5, [atk('lines', 22, 60, 18, 1, 'ONE', count=7, length=18, width=2), atk('slam', 22, 60, 18, 1, 'TWO', radius=8, rings=2), atk('charge', 22, 60, 18, 1.1, 'THREE', length=18), atk('summon', 30, 260, 20, 1, 'FALL IN', mob='empty_coat', count=1)], say='AS YOU WERE. FASTER.')],
    start='ORDER THE FIRST: THERE SHALL BE AN ORDER.', end='Dismissed, says an empty collar, and folds itself up.', music='miniboss', drops=L1 + [('fort_brick', 8, 16, 1)], voice='metal', tip='It always does the same three things in the same order: lines, a stamp, a charge. Step aside for the charge, then hit it.')
mob('empty_coat', 'Empty Coat', person(BRICK, BRICK, BRICK, '#f1ece0', style='uniform', hair_style='bald', extra=[P('hole', (0, 24, 0), [B((-5, 0, -5), (10, 8, 10), '#7c2a20', 'cloth'), B((-4, 1, -6), (8, 6, 1), SOOT)], parent='head'), *hat(3), *ARMS[3]]), hits=2, hurts='light', attacks=[atk('charge', 20, 60, 8, .8, 'THREE', length=8)], voice='metal')
def aob():
    out = [P('body', (0, 6, 0), [B((-14, 0, -8), (28, 12, 16), CAST, 'metal'), B((-15, 12, -9), (30, 2, 18), PLANK, 'wood'), B((-12, 3, -9), (24, 6, 1), WHITE, 'letters'), *[B((x, -6, z), (4, 6, 4), SOOT, 'metal') for x in (-13, 9) for z in (-7, 3)]], role='body')]
    for k in range(5):
        x = -12 + 6 * k; out.append(P(f'neck{k}', (x, 20, 0), [B((-1, 0, -1), (2, 10 + 4 * (k % 2), 2), '#74787a', 'metal'), B((-3, 10 + 4 * (k % 2), -3), (6, 7, 6), '#c8cac1', 'face:' + ('calm', 'angry', 'sleepy', 'old', 'calm')[k]), B((-1, 17 + 4 * (k % 2), -1), (2, 3, 2), ('#e8b23c', '#d9483b', '#8fb1c9')[k % 3], glow=True)], parent='body', role='sway'))
    return out + [P('gavel', (15, 18, -4), [B((-1, -2, -12), (2, 2, 12), WOOD, 'wood'), B((-4, -4, -17), (8, 6, 6), WOOD, 'wood')], parent='body', role='arm')]


miniboss('any_other_business', 'Any Other Business', 'Item nineteen', aob(), size=1.4, speed=.7, encore=[atk('dark', 24, 260, 20, .5, 'IN CAMERA', ticks=80), atk('rain', 30, 110, 22, 1, 'AGENDA', count=10, radius=12, look='bookshelf')], phases=[phase(1, [atk('slam', 28, 90, 7, 1.1, 'ORDER!', radius=6), atk('shoot', 22, 80, 20, .8, 'MOTION', look='paper', count=5, spread=50), atk('guard', 20, 160, 20, tell='ABSTAIN', ticks=40)]), phase(.5, [atk('slam', 26, 80, 7, 1.1, 'ORDER!', radius=6, rings=2), atk('safe', 40, 200, 24, 1, 'ALL IN FAVOUR', gaps=3, radius=16), atk('summon', 30, 220, 20, tell='SHIFT!', mob='soldier_5', count=1), atk('shoot', 20, 70, 20, .8, 'AMENDMENT', look='paper', count=7, spread=70)], say='The motion to be hit less is carried, three to two.')],
         start='The chair recognises a disturbance.', end='The meeting is closed for lack of a quorum.', music='miniboss', drops=L1 + [('cast_stone', 8, 16, 1)], voice='metal', gesture='throw', tip='At ABSTAIN it cannot be hurt, so wait. At ALL IN FAVOUR run into one of the safe circles.')
miniboss('old_lesson', 'Old Lesson', 'It does not forget at sunrise', hound('#a9a8a4', '#e6e3da', True), size=2.0, speed=1.15, encore=[atk('custom', 18, 90, 24, 1.1, 'ALL OF THEM', hook='correction', color='#55626c'), atk('dark', 22, 260, 20, .5, 'LIGHTS OUT', ticks=80)], phases=[phase(1, [atk('leap', 22, 70, 10, 1.1, 'I KNOW', radius=4), atk('melee', 18, 45, 4, 1, 'SNAP', arc=120), atk('charge', 24, 90, 14, 1.2, 'THAT ONE', length=14)]), phase(.5, [atk('leap', 18, 55, 10, 1.1, 'I KNOW', radius=4), atk('summon', 28, 240, 20, tell='BARK', mob='tryhound', count=1), atk('custom', 20, 110, 20, 1, 'AND THAT ONE', hook='where_you_go')], say='It turns its ear to you. The whole of it is written on.')],
         start='A grey hound looks at your hands, then at your feet. It has seen this one.', end='It puts its head on its paws. That one was new.', music='miniboss', drops=L1 + [('slate_ear', 2, 4, 1)], voice='beast', gesture='bite', tip='It already knows the kind of hit you use most. Use any other. The bar on the right says which one hurts it most.')

# --- bosses -----------------------------------------------------------------------------------------------------------
HL = dict(music='boss_seventh_expedition')
keep = lambda relic: dict(drops=[('hard_lesson', 1, 2, 1), ('proofsteel', 2, 4, 1), (relic, 1, 1, .12)], first=[('hard_lesson', 2), (relic, 1)])
boss('dummy', 'The Dummy', 'Hit every day for two hundred years', [
    P('post', (0, 0, 0), [B((-3, 0, -3), (6, 30, 6), WOOD, 'wood'), B((-4, 0, -4), (8, 3, 8), IRON, 'metal')], role='bob'),
    P('body', (0, 24, 0), [B((-9, -8, -6), (18, 20, 12), STRAW, 'fur'), B((-10, -3, -7), (20, 2, 14), '#8a6f4a', 'cloth'), B((-10, 6, -7), (20, 2, 14), '#8a6f4a', 'cloth'), B((-4, 0, -7), (8, 5, 1), BRICK, 'cloth'), B((3, 7, -8), (2, 3, 1), SOOT), B((-7, -6, -7), (3, 4, 1), '#8a6f4a', 'cloth')], parent='post', role='body'),
    P('arm_r', (0, 34, 0), [B((-24, -2, -2), (48, 4, 4), PLANK, 'wood'), B((-28, -4, -4), (7, 8, 8), STRAW, 'fur'), B((21, -4, -4), (7, 8, 8), STRAW, 'fur')], parent='body', role='sway'),
    P('head', (0, 38, 0), [B((-6, 0, -6), (12, 12, 12), '#8d9396', 'metal'), B((-7, 10, -7), (14, 2, 14), '#74787a', 'metal'), B((-4, 5, -7), (3, 2, 1), SOOT), B((2, 5, -7), (3, 2, 1), SOOT), B((-3, 2, -7), (6, 1, 1), SOOT), B((-8, 11, -1), (1, 5, 2), '#5c6064', 'metal'), B((7, 11, -1), (1, 5, 2), '#5c6064', 'metal')], parent='body', role='head'),
    P('rack1', (-26, 34, 0), [B((-1, -2, -26), (2, 3, 26), '#c3c8cc', 'metal')], parent='arm_r', role='extra:blade'), P('rack2', (26, 34, 0), [B((-5, -5, -14), (10, 10, 9), IRON, 'metal'), B((-1, -1, -6), (2, 2, 6), WOOD, 'wood')], parent='arm_r', role='extra:maul'), P('rack3', (-26, 34, 0), [B((-1, -14, -5), (2, 28, 2), WOOD, 'wood')], parent='arm_r', role='extra:bow'), *lessons(26, 18, 12)],
    size=1.25, box=(1.4, 4), move='hop', arena=17, start='Next.', end='Good. ... Next?', mercy=True, voice='wood', gesture='charge', phases=[
        phase(1, [atk('melee', 24, 55, 5.5, 1, 'CREAK', arc=200, pose='spin'), atk('custom', 28, 110, 20, 1.2, 'TOK TOK', hook='mirror', color=BRASS), atk('push', 24, 130, 5, .7, 'QUARTER TURN', radius=6)]),
        phase(.68, [atk('shoot', 24, 75, 22, 1, 'BOW', look='arrow', count=3, spread=18, speed=1.8), atk('slam', 28, 85, 7, 1.2, 'MAUL', radius=6), atk('charge', 26, 95, 16, 1.1, 'BLADE', length=14), atk('custom', 26, 120, 20, 1.2, 'TOK TOK', hook='mirror', color=BRASS)], say='The rack rattles. Next.'),
        phase(.34, [atk('leap', 25, 70, 14, 1.3, 'HOP', radius=5), atk('custom', 28, 90, 24, 1.2, 'WHERE YOU WERE GOING', hook='where_you_go', color=CHALK), atk('lines', 28, 110, 20, 1, 'ONE. TWO. THREE.', count=5, length=18, width=2), atk('summon', 30, 260, 24, tell='DRILL SQUARE', mob='straw_recruit', count=1)], say='It pulls its own post out of the ground. Nobody in the fort has ever heard that sound.')], encore=[atk('custom', 24, 90, 24, 1.2, 'EVERYBODY FALL IN', hook='all_racks', color='#d0a045'), atk('beam', 28, 120, 14, 1.2, 'SPIN', color='#d9b95a', length=13, sweep=360, ticks=50)], **keep('crossbar'), **HL, tip='At TOK TOK stop hitting until it is over, or you get your own hit back. And change how you hit: after ten of one kind it is ready for it.')


def cab(s, c, trim):
    n, x = ('west', 'east')[s > 0], s * 22
    return [P('cab_' + n, (x, 46, 0), [B((-10, -8, -9), (20, 18, 18), c, 'metal'), B((-11, 10, -10), (22, 3, 20), trim, 'metal'), B((-7, 0, -10), (14, 7, 1), '#ffe2a0', 'glass', glow=True), B((-1, 0, -11), (2, 7, 1), trim, 'metal'), B((s * 11 - 1, 2, -5), (3, 3, 10), BRASS, 'metal'), B((-3, 13, 2), (6, 9, 6), SOOT if s < 0 else '#c8cac1', 'metal')], parent='tower', role='sway'),
            P('arm_' + n, (x, 44, -8), [B((-3, -3, -34), (6, 6, 34), trim, 'metal'), B((-4, -4, -36), (8, 8, 4), ORANGE, 'metal'), B((-1, -26, -35), (2, 24, 2), IRON, 'metal'), B((-5, -34, -38), (10, 9, 8), c, 'metal'), B((-2, -40, -36), (4, 6, 4), IRON, 'metal')], parent='cab_' + n, role='arm')]


boss('argument', 'The Argument', 'One machine, two cabs', [
    P('base', (0, 0, 0), [B((-22, 0, -16), (44, 8, 32), '#4b4d50', 'metal'), *[B((x, -1, z), (9, 9, 5), SOOT, 'metal') for x in (-21, 12) for z in (-18, 13)], B((-14, 8, -10), (28, 6, 20), IRON, 'metal')]),
    P('tower', (0, 14, 0), [B((-7, 0, -7), (14, 44, 14), WOOD, 'wood'), B((-9, 8, -9), (18, 3, 18), IRON, 'metal'), B((-9, 28, -9), (18, 3, 18), IRON, 'metal'), B((-34, 40, -4), (68, 7, 8), WOOD, 'wood'), B((-3, 47, -3), (6, 14, 6), IRON, 'metal'), B((-2, 20, -8), (4, 5, 1), BRASS, 'letters')], role='body'),
    *cab(-1, '#3a383d', '#7a4a26'), *cab(1, CAST, BRICK),
    P('horn1', (-8, 64, -6), [B((-4, 0, -8), (8, 8, 9), BRASS, 'metal')], parent='tower', rot=(0, 24, 0), role='bob'), P('horn2', (8, 64, -6), [B((-4, 0, -8), (8, 8, 9), BRASS, 'metal')], parent='tower', rot=(0, -24, 0), role='bob')],
    size=1.7, box=(4.4, 6.5), move='still', arena=18, point=False, start='"Your side is sticking." "It is YOUR side that is sticking."', end='Both crews climb down and read the same maker\'s stamp on the beam. "Well," says one. "That\'s awkward," says the other.', mercy=True, voice='metal', gesture='grab', phases=[
        phase(1, [atk('rain', 32, 90, 26, 1.2, 'HOOK', count=4, radius=10, look='anvil'), atk('slam', 32, 95, 14, 1.2, 'COUNTERWEIGHT', radius=11, rings=1), atk('pull', 26, 130, 16, .6, 'CHAIN', radius=15)]),
        phase(.68, [atk('beam', 34, 120, 22, 1.2, 'DING DING', length=20, sweep=160, ticks=50, color=ORANGE), atk('slam', 32, 95, 14, 1.2, 'POINT OF ORDER', radius=12, rings=2), atk('summon', 30, 300, 26, tell='NIGHT SHIFT!', mob='straw_recruit', count=1), atk('rain', 30, 90, 26, 1.2, 'LOOSE LOAD', count=7, radius=13, look='anvil')], say='The wall between them falls down. "Oh," say both tubes. "You are quite short."'),
        phase(.34, [atk('safe', 45, 170, 28, 1.3, 'TOGETHER NOW', gaps=3, radius=20), atk('beam', 30, 110, 22, 1.2, 'DING DING', length=22, sweep=220, ticks=60, color=ORANGE), atk('slam', 30, 80, 14, 1.2, 'HEAVE', radius=12, rings=3)], say='"On three," say both tubes. It is much better at this now.')], encore=[atk('custom', 36, 140, 30, 1.2, 'WRONG SIDE', hook='wrong_side', color='#e8762c'), atk('lines', 32, 120, 26, 1.2, 'RAILS', count=7, length=24, width=2)], **keep('both_sides'), **HL, tip='Right-click the orange brake on one side, then the one on the other side within 8 seconds. Both cranes jam. Hit them then.')

OLD = person('#d8a98a', '#e6e3da', ORANGE, '#4a3f36', style='coat', hair_style='bun', age='old', extra=[*hat(6), *ARMS[6], P('patch', (0, 20, 0), [B((-4, -1, -3), (5, 2, 1), WHITE, 'letters')], parent='body'), P('flares', (0, 14, 0), [B((-6, -2, -3), (2, 5, 2), '#d9483b'), B((4, -2, -3), (2, 5, 2), '#d9483b'), B((4, -3, 1), (3, 3, 3), BRASS, 'metal')], parent='body')])
boss('ilse', 'Captain Ilse Hask', 'Seventy-nine, and the lock behind her', OLD + lessons(), hits=130, size=1.05, box=(.8, 2), speed=1.1, arena=18, point=False, mercy=True, start='I buried eleven people to keep that door shut. Go home.', end='Is she any good? The smith?', voice='person', gesture='grab', phases=[
    phase(1, [atk('rain', 30, 80, 24, 1, 'FLARE', count=5, radius=8, look='magma_block', color=ORANGE), atk('pull', 24, 100, 14, .5, 'LINE!', radius=13), atk('shoot', 24, 70, 24, .9, 'LOOSE', look='arrow', count=5, spread=30, speed=1.8), atk('summon', 30, 460, 26, tell='CREW!', mob='soldier_6', count=1)]),
    phase(.7, [atk('custom', 36, 90, 26, 1.1, 'LEFT AGAIN', hook='called_shot', color=ORANGE), atk('blink', 20, 120, 20, .4, 'UP TOP', behind=False), atk('rain', 26, 80, 24, 1, 'FLARE', count=7, radius=9, look='magma_block', color=ORANGE), atk('lines', 28, 100, 20, 1, 'NETS', count=4, length=18, width=2)], say='You always do that. Everybody up here has seen you do that.'),
    phase(.3, [atk('custom', 60, 40, 30, .8, 'STRAND', hook='strand', color=BRICK)], say='She has stopped looking at you. She has taken out a knife, and she is looking at the bridge.')], encore=[atk('safe', 42, 180, 26, 1.1, 'WHOLE CREW', gaps=3, radius=20), atk('custom', 26, 90, 26, 1.1, 'AND LEFT', hook='where_you_go', color='#e8762c')], **keep('line_six'), **HL, tip='She calls out one kind of hit, for example NOT QUICK: do not hit that way for three seconds. When she cuts the bridge at the end, stand right beside her. That stops her.')

boss('regulator', 'The Regulator', 'It has been right six times', [
    P('foot', (0, 0, 0), [B((-14, 0, -14), (28, 4, 28), IRON, 'metal'), B((-10, 4, -10), (20, 5, 20), '#4b4d50', 'metal'), B((-6, 9, -6), (12, 8, 12), IRON, 'metal')]),
    P('body', (0, 17, 0), [B((-3, 0, -3), (6, 52, 6), '#74787a', 'metal'), B((-5, 8, -5), (10, 3, 10), ORANGE, 'metal'), B((-5, 30, -5), (10, 3, 10), ORANGE, 'metal')], role='body'),
    P('head', (0, 34, 0), [B((-8, -4, -8), (16, 14, 6), '#4b4d50', 'metal'), B((-6, -2, -9), (12, 10, 1), '#f4efdc', 'letters', glow=True), B((0, 2, -10), (1, 5, 1), '#d9483b', glow=True), B((-3, -14, -9), (6, 11, 1), WHITE, 'letters')], parent='body', role='head'),
    P('hub', (0, 68, 0), [B((-7, -3, -7), (14, 7, 14), BRASS, 'metal'), B((-3, 4, -3), (6, 8, 6), ORANGE, 'metal', glow=True)], parent='body', role='spin'),
    *[P(f'rib{k}', (0, 66, 0), [B((-1, -1, 6), (2, 2, 30), '#74787a', 'metal'), B((-5, -5, 34), (10, 10, 10), SOOT if k < 8 else ORANGE, 'metal', glow=k == 8), B((-1, -18, 14), (1, 1, 1), IRON)], parent='hub', rot=(28, k * 40, 0)) for k in range(9)], *lessons(44, 10, 10)],
    size=1.9, box=(2.6, 8.4), move='still', arena=24, start='FAULT SEVEN. CREW PRESENT.', end='NO FAULT FOUND.', mercy=True, voice='machine', gesture='shell', phases=[
        phase(1, [atk('custom', 36, 70, 30, 1.2, 'WHINE', hook='swing', color=ORANGE), atk('custom', 50, 90, 40, 1.2, 'BELLS', hook='bells', color='#d9483b'), atk('lines', 30, 90, 28, 1, 'TEST', count=6, length=22, width=2)]),
        phase(.68, [atk('summon', 34, 240, 40, tell='FAULT', mob='chalk_hand', count=1), atk('custom', 32, 65, 30, 1.2, 'HUM', hook='swing', color=ORANGE), atk('custom', 46, 85, 40, 1.2, 'BELLS', hook='bells', color='#d9483b'), atk('slam', 32, 100, 16, 1.2, 'GOVERN', radius=12, rings=2)], say='FAULT ONE. FAULT TWO. FAULT THREE. FAULT FOUR. FAULT FIVE. FAULT SIX.'),
        phase(.34, [atk('safe', 48, 180, 40, 1.3, 'SHUT DOWN', gaps=3, radius=24), atk('custom', 28, 60, 30, 1.2, 'WHINE', hook='swing', color=ORANGE), atk('beam', 34, 120, 30, 1.2, 'STRIP', length=24, sweep=300, ticks=70), atk('custom', 42, 80, 40, 1.2, 'BELLS', hook='bells', color='#d9483b')], say='FAULT SEVEN. FAULT SEVEN REPEATS ITSELF.')], encore=[atk('custom', 30, 150, 40, 1.2, 'ALL LINES', hook='all_lines', color='#d9483b'), atk('rain', 26, 100, 30, 1.1, 'BOLTS', count=12, radius=16, look='anvil')], **keep('governor'), **HL, tip='DUCK means sneak, JUMP means jump. Count the bell strokes: that pipe blows next. Right-click the handwheel beside a pipe to hold it shut.')

miniboss('eighth_fault', 'The Eighth Fault', 'All six mistakes, wearing all six hats', person(CHALK, CHALK, '#e6e2d4', '#c4d2dc', style='coat', hair_style='bald', extra=[
    P('hat_a', (0, 32, 0), [B((-8, 0, -8), (16, 1, 16), SOOT, 'cloth'), B((-4, 1, -4), (8, 4, 8), SOOT, 'cloth'), B((-5, 5, -5), (10, 5, 10), '#f4efe4', 'fur'), B((-4, 10, -4), (8, 7, 8), BRICK, 'cloth'), B((-3, 11, -5), (6, 5, 1), BRASS, 'metal'), B((-6, 17, -6), (12, 1, 12), SOOT, 'cloth'), B((-4, 18, -4), (8, 8, 8), SOOT, 'cloth'), B((-5, 26, -5), (10, 3, 10), '#8a8e8f', 'cloth'), B((-4, 29, -4), (8, 6, 8), ORANGE, 'cloth')], parent='head', role='sway'),
    P('pipe_', (-6, 13, -1), [B((-3, -5, -30), (6, 6, 44), '#74787a', 'metal'), B((-4, -6, -34), (8, 8, 6), ORANGE, 'metal', glow=True)], parent='arm_r'), P('chest', (0, 18, -3), [B((-4, -4, -1), (8, 8, 1), '#d9483b', 'letters', glow=True)], parent='body')]),
    hits=95, size=5.6, box=(4, 10.5), speed=.65, arena=60, music='boss_seventh_expedition', encore=[atk('safe', 46, 200, 30, 1.2, 'ALL TOGETHER', gaps=3, radius=22)],
    phases=[phase(1, [atk('slam', 34, 80, 12, 1.3, 'ONE', radius=9, rings=2, color=POWDER), atk('lines', 32, 100, 26, 1.1, 'TWO', count=5, length=26, width=3, color=POWDER), atk('melee', 26, 55, 9, 1, 'MIND YOUR HEADS', arc=160, color=POWDER)]),
            phase(.6, [atk('rain', 30, 110, 30, 1.1, 'THREE', count=8, radius=14, look='chalk_bed', color=POWDER), atk('slam', 32, 75, 12, 1.3, 'FOUR', radius=10, rings=2, color=POWDER), atk('summon', 34, 260, 30, tell='AGAIN', mob='chalk_hand', count=1)], say='It puts its hats straight, one after another. The army waits for it. That is only polite.'),
            phase(.28, [atk('beam', 36, 120, 22, 1.2, 'FIVE. SIX.', length=20, sweep=220, ticks=60, color=ORANGE), atk('charge', 32, 100, 20, 1.3, 'SEVEN', length=20, color='#d9483b'), atk('slam', 28, 65, 12, 1.3, 'EIGHT', radius=10, rings=3, color=POWDER)], say='ONE MORE TRY, it writes in the air, in six different hands.')],
    start='Line Eight coughs. Something climbs out that has made every mistake there is.', end='It takes off all six hats, and there is nobody under them.', drops=L1 + [('chalk_bed', 8, 16, 1)], voice='chalk', gesture='charge', tip='Your people do most of the work. Stay out of the marked rings, jump over the waves, and hit it from the side.')

# --- one of each ------------------------------------------------------------------------------------------------------
relic('crossbar', 'The Crossbar', 'hammer', ['#8d9396', WOOD, STRAW], skill='Stand In', cooldown=260, text='Plants a post. For six seconds it takes most of the blows meant for you. Then it gives them all back at once.', lore='The Third built a man to be hit every day. After two hundred years he asked for the post, to have something to hold on to.',
      model=[B((-1, -8, -1), (2, 34, 2), WOOD, 'wood'), B((-11, 20, -1), (22, 3, 3), PLANK, 'wood'), B((-14, 18, -3), (5, 7, 6), STRAW, 'fur'), B((9, 18, -3), (5, 7, 6), STRAW, 'fur'), B((-4, 23, -4), (8, 9, 8), '#8d9396', 'metal'), B((-5, 31, -5), (10, 1, 10), '#74787a', 'metal'), B((-3, 27, -5), (2, 2, 1), SOOT), B((1, 27, -5), (2, 2, 1), SOOT), B((-2, 25, -5), (4, 1, 1), SOOT), B((-3, 14, -3), (6, 5, 6), STRAW, 'fur')])
relic('both_sides', 'Both Sides', 'gauntlets', [IRON, '#7a4a26', ORANGE], skill='On Three', cooldown=180, text='The left hook takes one enemy, the right hook takes another. On three they meet in the middle. If there is only one, it meets the ground.', lore='One from the Works, one from Together. The left one says the right one is sticking.',
      model=[B((-4, -4, -4), (8, 9, 8), '#3a383d', 'metal'), B((-5, 5, -5), (10, 4, 10), ORANGE, 'metal'), B((-4, 9, -4), (8, 7, 8), IRON, 'metal'), B((3, 10, -2), (6, 3, 4), BRASS, 'metal'), B((7, 6, -2), (3, 5, 4), BRASS, 'metal'), B((-3, 16, -3), (6, 3, 6), '#7a4a26', 'metal'), B((-3, 0, -5), (6, 4, 1), '#ffe2a0', 'glass', glow=True), B((-6, -2, -2), (2, 12, 4), CAST, 'metal')])
relic('line_six', 'Line Six', 'crossbow', [ORANGE, WOOD, '#cbb27a'], skill='Flare', cooldown=240, text='Sets a flare where you aim, and a rope pulls you back out of there. A breath later the whole crew shoots at the light.', lore='Hask spliced it for a crew of twelve, out of the rope that eleven of them no longer needed.',
      model=[B((-2, -8, -2), (4, 30, 4), WOOD, 'wood'), B((-13, 17, -1), (26, 3, 2), ORANGE, 'wood'), B((-15, 13, -1), (3, 6, 2), ORANGE, 'wood'), B((12, 13, -1), (3, 6, 2), ORANGE, 'wood'), B((-12, 12, 0), (24, 1, 1), '#e9e4d4', 'cloth'), B((-3, 4, 1), (6, 8, 5), '#cbb27a', 'cloth'), B((-4, 6, 0), (8, 3, 7), '#d9c48c', 'cloth'), B((-1, 8, -4), (2, 20, 2), IRON, 'metal'), B((-2, 26, -5), (4, 4, 4), '#d9483b', 'plain', glow=True), B((-1, -12, -1), (2, 5, 5), WOOD, 'wood')])
relic('governor', 'The Governor', 'flail', ['#74787a', IRON, ORANGE], skill='Spin Up', cooldown=300, text='For five seconds you are the machine: iron balls circle you, wider and faster, and nothing can push you. Then you let go.', lore='FAULT EIGHT, it printed. OPERATOR HAS THE FLAIL.',
      model=[B((-1, -8, -1), (2, 26, 2), '#4b4d50', 'metal'), B((-2, -2, -2), (4, 3, 4), ORANGE, 'metal'), B((-4, 17, -4), (8, 4, 8), BRASS, 'metal'), B((-2, 21, -2), (4, 5, 4), ORANGE, 'metal', glow=True), B((-12, 18, -1), (24, 1, 1), '#74787a', 'metal'), B((-15, 7, -3), (6, 6, 6), SOOT, 'metal'), B((9, 9, -3), (6, 6, 6), SOOT, 'metal'), B((-12, 13, 0), (1, 6, 1), IRON, 'metal'), B((11, 15, 0), (1, 4, 1), IRON, 'metal'), B((-3, 27, -3), (6, 6, 6), ORANGE, 'metal', glow=True)])
relic('ibid', 'Ibid.', 'spellbook', [POWDER, BRASS, WHITE], skill='As Quoted', cooldown=200, text='Quotes the last blow that reached you, at everybody in front of you, larger. A footnote follows. The harder you were hit, the better the quotation.', lore='Every remark anybody ever made against the Academy, with the page. The page is always the same one.',
      model=[B((-8, 0, -2), (16, 20, 4), '#2b3f63', 'cloth'), B((-7, 1, -1), (15, 18, 2), WHITE, 'letters'), B((-8, 0, -3), (3, 20, 1), BRASS, 'metal'), B((-3, 6, -3), (8, 8, 1), BRASS, 'metal'), B((0, 8, -4), (2, 5, 1), '#ffe9a8', 'plain', glow=True), B((-1, 7, -4), (4, 1, 1), '#ffe9a8', 'plain', glow=True), B((3, 19, -1), (2, 5, 1), '#d9483b', 'cloth'), B((-5, 20, -1), (10, 4, 3), '#f4efe4', 'fur')])
relic('twelfth_coat', 'The Twelfth Coat', 'sword', ['#dfe4e8', BRICK, BRASS], skill='Fall In', cooldown=260, text='Six empty coats fall in beside you and fire where you look. Three volleys, by the book.', lore='The coat is attached to the sword. It is regulation.',
      model=[B((-1, -6, -1), (2, 9, 2), SOOT, 'metal'), B((-5, 3, -2), (10, 2, 4), BRASS, 'metal'), B((-6, -5, -1), (2, 9, 2), BRASS, 'metal'), B((-1, 5, -1), (3, 20, 2), '#dfe4e8', 'metal'), B((0, 25, -1), (2, 4, 2), '#dfe4e8', 'metal'), B((-9, -8, -3), (7, 12, 5), BRICK, 'cloth'), B((-10, 1, -4), (9, 3, 7), BRASS, 'cloth'), B((-7, -6, -4), (1, 7, 1), '#f0cf7a', 'metal'), B((-4, -9, -1), (2, 4, 2), WHITE, 'cloth')])
relic('seventh_chair', 'The Seventh Chair', 'throwing', [PLANK, WOOD, '#d9483b'], skill='Take a Seat', cooldown=400, text='Every third hit sits whoever it hits for a moment. Sit on it yourself and so does everybody else, while you get your breath back.', lore='There were always only six at the table. This one was up here.',
      model=[B((-6, 0, -6), (12, 2, 12), PLANK, 'wood'), B((-5, 2, -5), (10, 1, 10), '#d9483b', 'cloth'), B((-6, -9, -6), (2, 9, 2), WOOD, 'wood'), B((4, -9, -6), (2, 9, 2), WOOD, 'wood'), B((-6, -9, 4), (2, 9, 2), WOOD, 'wood'), B((4, -9, 4), (2, 9, 2), WOOD, 'wood'), B((-6, 2, 4), (2, 14, 2), WOOD, 'wood'), B((4, 2, 4), (2, 14, 2), WOOD, 'wood'), B((-4, 11, 4), (8, 5, 2), PLANK, 'wood'), B((-1, 12, 3), (2, 3, 1), '#d9483b', 'plain')])

# --- to be proud of ---------------------------------------------------------------------------------------------------
feat('leader', 'After You', 'Lead all that will follow you against the old faults', title='Who Went First')
feat('all_six', 'One Table', 'March with all six peoples behind you', title='of the Seventh')
feat('no_hats', 'Bring Them Home', 'Win the march without one of your own sitting down', secret=False)
feat('view', 'Best Seat in the Yard', 'Climb the arm, walk the ring and stand on the crown of the Coupling')
feat('disciplined', 'Sixfold', 'Score 400 in the Six Disciplines', title='the Disciplined')
feat('ring_round', 'Taught Them Wrong', 'Strike fifty enemies in the gap their last lesson left', count=50, title='Bad Example')
feat('own_medicine', 'Good Sword, That', 'Beat ten enemies that carry a copy of your own weapon', count=10)
feat('six_wheels', 'Many Hands', 'Hold all six lines shut in one fight with the Regulator')
feat('lines', 'Put Me Through', 'Hang the flag on three line posts', count=3)
feat('let_go', 'What the Left Hand Did', 'Find out what the left arm let go of', secret=True)
feat('hat_on', 'Not My Size', 'Beat the puppet of yourself', secret=True)
feat('small_print', 'I Have Read and Agree', 'Read the small print', secret=True, title='Who Read It')
record('disciplines', 'The Six Disciplines', unit='points')
record('march', 'The March', unit='seconds', low=True)

import seventh_expedition_builds  # noqa: E402,F401
import seventh_expedition_people as people  # noqa: E402

people.build(hat, uniform, ARMS)
