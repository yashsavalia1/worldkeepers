"""The Clock Museum: land, blocks, items, creatures. The hall, places, rooms and people live in the files next to this one."""
from wk import *
from rooms import around

MARBLE, MARBLE2, BRASS, BRASS2, ROPE, GREEN, SKYL, LABEL = '#dad7ce', '#c4bfb3', '#b08d4c', '#7d6230', '#7a1f2b', '#3e5a4c', '#bfd6d9', '#f4f1e8'
INK, GREY, GREY2, STRAW, CRATE, CRATE2, RED, BLUE = '#2b2a2e', '#a3a39f', '#7c7c7a', '#d9b963', '#b08a58', '#86653c', '#c8443c', '#3f68b0'

# --- blocks -----------------------------------------------------------------------------------------------------------
block('marble', 'Veined Marble', 'marble', [MARBLE, MARBLE2, '#efece4'], shape='set')
block('marble_floor', 'Museum Floor', 'checker', [MARBLE, '#b9b3a6'])
block('gallery_panel', 'Gallery Panel', 'plaster', [GREEN, '#345043', '#4c6b5b'], shape='set', tool='axe', sound='wood')
block('parquet', 'Parquet', 'parquet', ['#a87b4a', '#8d6439', '#c0935d'], shape='set')
block('brass', 'Polished Brass', 'metal', [BRASS, BRASS2, '#d6b46e'], shape='set', hard=3)
block('brass_rail', 'Brass Railing', 'metal', [BRASS, '#d6b46e'], shape='fence', hard=2)
block('skylight', 'Skylight Glass', 'glass', [SKYL, '#e4eff0'], hard=.5)
block('velvet_drape', 'Red Curtain', 'cloth', [ROPE, '#5c1620', '#93303d'])
block('velvet_carpet', 'Red Runner', 'carpet', [ROPE, '#93303d'])
block('dust_sheet', 'Dust Sheet', 'cloth', ['#e9e6dd', '#d3cec1'])
block('plinth_stone', 'Light Stone', 'smooth', ['#cfcabd', '#b5af9f', '#e2ded3'], shape='set')
block('gallery_lamp', 'Gallery Lamp', 'lamp', ['#fff1cc', BRASS, '#ffe2a0'], light=15, glow=True)
block('clipped_lawn', 'Museum Lawn', 'grass', ['#6f9a52', '#5f8a47', '#8a7350'], hard=.6, drops='flowerbed_soil')
block('flowerbed_soil', 'Flowerbed Soil', 'dirt', ['#6b5238', '#54402b'], hard=.5)
block('dry_sand', 'Dry Sea Sand', 'sand', ['#d8cba6', '#c4b48b', '#e8dfc4'], hard=.5)
block('packing_straw', 'Packing Straw', 'grass', [STRAW, '#c4a24e', '#ecd68c'], hard=.4, tool='hoe', step='effect:slow_falling:1')
block('packing_crate', 'Wooden Crate', 'planks', [CRATE, CRATE2, '#c7a274'], hard=1.5)
block('buried_crate', 'Buried Crate', 'ore', ['#8f8a80', CRATE, BRASS], hard=3, drops='brass_scrap')
block('construction_line', 'Drawn Line', 'blueprint', ['#e9eef4', '#6f93c4'], hard=.6)
block('standing_kelp', 'Dry Kelp', 'plant', ['#4d7a4f', '#39603e', '#6f9b61'], shape='tall_plant', hard=0, sound='leaves')
block('late_thyme_plant', 'Thyme', 'flower', ['#5f7d55', '#b79ac8', '#e4d3ee'], hard=0, drops='late_thyme')
block('shutter', 'Steel Shutter', 'grate', [BRASS2, BRASS, '#3a3428'], hard=-1, drops=None, sound='metal')
block('exhibit_label', 'Museum Sign', 'paper', [LABEL, BRASS], shape='prop', solid=False, light=7,
      model=[B((7, 0, 7), (2, 10, 2), BRASS, 'metal'), B((2, 10, 5), (12, 1, 7), BRASS2, 'metal'), B((3, 11, 6), (10, 1, 5), LABEL, 'letters', glow=True)])
block('old_clock', 'Old Clock', 'planks', ['#6b4a2c', LABEL], shape='prop', sound='wood', drops=None,
      model=[B((2, 0, 4), (12, 16, 8), '#6b4a2c', 'wood'), B((3, 5, 3), (10, 10, 1), LABEL, 'paper'), B((7, 9, 2), (1, 5, 1), INK), B((3, 9, 2), (5, 1, 1), INK), B((6, 1, 3), (4, 3, 1), BRASS, 'metal')])
block('stopped_clock', 'Broken Clock', 'planks', ['#6b4a2c', LABEL], shape='prop', sound='wood',
      model=[B((2, 0, 4), (12, 16, 8), '#6b4a2c', 'wood'), B((3, 5, 3), (10, 10, 1), LABEL, 'paper'), B((7, 9, 2), (1, 5, 1), INK), B((3, 9, 2), (5, 1, 1), INK), B((6, 1, 3), (4, 3, 1), BRASS, 'metal')])
block('brass_post', 'Brass Post', 'metal', [BRASS, ROPE], shape='prop',
      model=[B((4, 0, 4), (8, 2, 8), BRASS2, 'metal'), B((7, 2, 7), (2, 12, 2), BRASS, 'metal'), B((6, 14, 6), (4, 2, 4), '#d6b46e', 'metal')])
block('rope_barrier', 'Rope Barrier', 'cloth', [ROPE, BRASS], shape='fence', hard=.8, sound='wool', tool='axe')
block('empty_plinth', 'Empty Plinth', 'smooth', ['#cfcabd', BRASS], shape='prop',
      model=[B((0, 0, 0), (16, 3, 16), '#b5af9f', 'stone'), B((2, 3, 2), (12, 10, 12), '#cfcabd', 'stone'), B((0, 13, 0), (16, 3, 16), '#e2ded3', 'stone'), B((5, 7, 1), (6, 3, 1), BRASS, 'metal')])
block('hanging_pear', 'Winter Pear', 'smooth', ['#c9c46a', '#8a9a4a'], shape='prop', solid=False, hard=0, drops='winter_pear', use='museum:pick', sound='leaves',
      model=[B((7.5, 13, 7.5), (1, 3, 1), '#6b4a2c', 'wood'), B((6, 6, 6), (4, 5, 4), '#c9c46a'), B((6.5, 11, 6.5), (3, 2, 3), '#b8bc5a'), B((5.5, 5, 5.5), (5, 4, 5), '#c9c46a')])

# the big hall
block('verde', 'Green Marble', 'marble', ['#3f6b58', '#2e5244', '#7fa895'], shape='set')
block('night_marble', 'Night Marble', 'marble', ['#23242e', '#15161d', '#55586e'], shape='set', hard=2)
block('gilded_panel', 'Gilded Panel', 'gold', ['#d9b25a', '#9a7830', '#f3dc9a'], shape='set', hard=2)
block('old_bone', 'Old Bone', 'bone', ['#e9dfc4', '#cbbd97', '#f6f0dd'], shape='set')
block('mosaic', 'Museum Mosaic', 'tiles', ['#2f5f6b', BRASS, MARBLE])
block('card_drawers', 'Card Drawers', 'letters', ['#7a5636', '#e6d9b8', BRASS], tool='axe', sound='wood')
block('midnight_pane', 'Midnight Pane', 'smooth', ['#16204a', '#101838', '#22306a'], light=5, glow=True, sound='glass')
block('violet_pane', 'Violet Pane', 'smooth', ['#4a3a7a', '#3a2c66', '#6a559c'], light=7, glow=True, sound='glass')
block('dusk_pane', 'Dusk Pane', 'smooth', ['#c8685a', '#a94e55', '#e89a6a'], light=9, glow=True, sound='glass')
block('star_pane', 'Star Pane', 'smooth', ['#fff3c4', '#ffe08a', '#ffffff'], light=15, glow=True, sound='glass')
block('night_board', 'Shift Board', 'planks', ['#3a2a1c', LABEL], shape='prop', light=8, hard=-1, drops=None, use='museum:board',
      model=[B((1, 0, 7), (2, 16, 2), '#3a2a1c', 'wood'), B((13, 0, 7), (2, 16, 2), '#3a2a1c', 'wood'), B((0, 5, 6), (16, 10, 2), '#2b2a2e', 'wood'), B((2, 7, 5), (12, 6, 1), LABEL, 'letters', glow=True)])
block('visitors_bench', 'Museum Bench', 'planks', ['#6b4a2c', BRASS], shape='prop', hard=-1, drops=None, solid=False,
      model=[B((0, 6, 3), (16, 2, 10), '#6b4a2c', 'wood'), B((0, 8, 12), (16, 9, 1), '#6b4a2c', 'wood'), B((1, 0, 4), (2, 6, 8), BRASS, 'metal'), B((13, 0, 4), (2, 6, 8), BRASS, 'metal')])

# --- items. Names and texts come from the plan --------------------------------------------------------------------------
item('afterbrass', 'Afterbrass', 'ingot', ['#cfa55a', '#8a6a35', '#f6dfa0'], 'Already polished, by somebody next week.')
item('clock_spring', 'Clock Spring', 'gear', [BRASS, INK], 'Wound the wrong way. It works backwards too.')
item('red_cord', 'Red Cord', 'cord', [ROPE, BRASS], 'It would like to be between you and something.')
item('red_quill', 'Red Quill', 'feather', [RED, '#f1d6cf'], 'It has written "too early" on everything it touched.')
item('paper_dust', 'Paper Dust', 'dust', [LABEL, '#d8cfba'], 'Labels, once.')
item('stopped_minute', 'Stopped Minute', 'jar', ['#e8f0ef', BRASS, '#9db9bd'], 'Sixty seconds. Nobody has used them.')
item('eighty_eighth_helm', 'Helm of Exhibit 88', 'mask', ['#8f979c', INK], 'Empty. It has been empty the whole time.', kind='curio')
item('stop_watch', 'Stop Watch', 'compass', [BRASS, LABEL, INK], 'Freezes nearby mobs for 3 seconds. Also stops the lighthouse light.', kind='tool', use='museum:stop_watch', stack=1)

food('late_thyme', 'Late Thyme', 'leaf', ['#5f7d55', '#b79ac8'], hunger=1, sat=.2)
food('winter_pear', 'Winter Pear', 'fruit', ['#c9c46a', '#8a9a4a', '#6b4a2c'], hunger=4, sat=.6, effects=[('regeneration', 6, 0)])
food('wednesday_soup', 'Pear Soup', 'bowl', ['#c98a4a', '#e8c88a', '#7a4a2c'], hunger=9, sat=1.0)

import museum_gear  # noqa: E402,F401
accessory('white_gloves', 'White Gloves', 'cloth', ['#f7f5ef', '#d9d4c6'], 'museum:white_gloves', slot='ring', text='Nothing breaks in them, you included. No single blow takes more than a third of your health.')
accessory('visitors_pin', "Visitor's Pin", 'pin', [ROPE, BRASS], 'museum:visitors_pin', 'The first blow of every creature misses you. It has to look you up first.')

recipe('brass', 4, 'afterbrass', 'copper_ingot*3')
recipe('brass_rail', 6, 'brass*2', 'stick*2')
recipe('marble', 8, 'calcite*4', 'stone*4')
recipe('marble_floor', 4, 'marble*2', 'smooth_stone*2')
recipe('gallery_panel', 8, 'oak_planks*4', 'green_dye')
recipe('parquet', 4, 'spruce_planks*2', 'oak_planks*2')
recipe('skylight', 8, 'glass*8', 'light_blue_dye')
recipe('plinth_stone', 4, 'smooth_stone*4', 'paper_dust')
recipe('gallery_lamp', 2, 'glowstone_dust*4', 'glass', 'afterbrass')
recipe('rope_barrier', 4, 'red_cord*2', 'stick*2', 'afterbrass')
recipe('brass_post', 2, 'afterbrass', 'stick')
recipe('verde', 8, 'marble*8', 'green_dye')
recipe('night_marble', 8, 'marble*8', 'black_dye')
recipe('gilded_panel', 4, 'gallery_panel*4', 'gold_ingot')
recipe('mosaic', 4, 'marble*2', 'verde*2')

import museum_extra  # noqa: E402,F401

# --- creatures --------------------------------------------------------------------------------------------------------
def leg(name, x, z, y, w, c, pat='plain', h=None): return P(name, (x, y, z), [B((-w / 2, -(h or y), -w / 2), (w, h or y, w), c, pat)], role='leg')
def disc_face(r, c=LABEL): return [B((-r, -r + 1, -1), (2 * r, 2 * r - 2, 2), c, 'paper'), B((-r + 1, -r, -1), (2 * r - 2, 2 * r, 2), c, 'paper')]


mob('second_hand', 'Clock Man', hits=4, speed=1.25, move='walk', voice='clock', gesture='bite', size=1.1, box=(.7, 2.6), traits=['invisible_far'],
    text='Ticks. Hit it right on the tick.',
    body=[P('body', (0, 20, 0), [B((-2, 0, -1.5), (4, 13, 3), INK, 'cloth'), B((-2.5, 11, -2), (5, 2, 4), BRASS, 'metal')], role='body'),
          P('head', (0, 38, 0), disc_face(5) + [B((-.5, 0, -1.6), (1, 4, 1), INK), B((-3, -.5, -1.6), (3, 1, 1), INK)], role='head'),
          leg('leg_l', 1.5, 0, 20, 1.6, INK), leg('leg_r', -1.5, 0, 20, 1.6, INK),
          P('arm_r', (-3, 32, 0), [B((-1, -30, -1), (2, 30, 2), BRASS, 'metal'), B((-2.5, -34, -.5), (5, 5, 1), RED, 'metal')], role='arm', rot=(-25, 0, -12)),
          P('arm_l', (3, 32, 0), [B((-1, -9, -1), (2, 9, 2), INK)], role='arm')],
    attacks=[atk('blink', windup=18, cooldown=50, range=14, tell='TICK', behind=False), atk('melee', windup=16, cooldown=34, range=3.6, arc=70, tell='TOCK'), atk('lines', windup=26, cooldown=130, range=12, count=1, length=12, width=2, power=1.3, tell='SIXTY!')],
    drops=[('clock_spring', 1, 1, .35)])
mob('rope_adder', 'Rope Snake', hits=3, speed=.9, move='walk', voice='cloth', gesture='grab', box=(1.0, .8), traits=['ambush', 'back_weak'],
    text='Looks like a rope. Grabs you when you get close.',
    body=[P('body', (0, 6, 0), [B((-1.5, -2, -5), (3, 3, 10), ROPE, 'cloth')], role='body'),
          P('front', (0, 6, -5), [B((-1.5, -1, -8), (3, 3, 8), ROPE, 'cloth')], role='sway', rot=(20, 0, 0)), P('head', (0, 8, -13), [B((-2, 0, -3), (4, 3, 4), BRASS, 'metal'), B((-2, -2, -5), (4, 2, 2), BRASS, 'metal'), B((-1.7, 2, -3.2), (1, 1, 1), RED, glow=True), B((.7, 2, -3.2), (1, 1, 1), RED, glow=True)], parent='front', role='head'),
          P('back', (0, 6, 5), [B((-1.5, -1, 0), (3, 3, 8), ROPE, 'cloth')], role='tail', rot=(-20, 0, 0)), P('hook', (0, 6, 13), [B((-1, 0, 0), (2, 2, 4), BRASS, 'metal'), B((-1, 2, 2), (2, 3, 2), BRASS, 'metal')], parent='back')],
    attacks=[atk('grab', windup=20, cooldown=90, range=4, ticks=35, tell='SNAP!'), atk('melee', windup=16, cooldown=40, range=2.6)],
    drops=[('red_cord', 1, 2, .9)])
mob('early_bird', 'Red Bird', hits=4, speed=1.1, move='fly', voice='bird', gesture='bite', size=1.2, box=(.9, 2.2),
    text='Lands on the red mark. Stand beside it, then hit the bird.',
    body=[P('body', (0, 20, 0), [B((-4, 0, -6), (8, 7, 13), '#f2efe6', 'feathers'), B((-3, 2, 7), (6, 4, 4), INK, 'feathers')], role='body'),
          P('neck', (0, 26, -5), [B((-1.5, 0, -1.5), (3, 11, 3), '#f2efe6', 'feathers')], role='sway', rot=(12, 0, 0)), P('head', (0, 37, -5), [B((-2.5, 0, -3), (5, 5, 5), '#f2efe6', 'feathers'), B((-1, 1, -15), (2, 2, 12), RED), B((-2.7, 3, -2), (.4, 1, 1), INK), B((2.3, 3, -2), (.4, 1, 1), INK)], parent='neck', role='head'),
          leg('leg_l', 2, 1, 20, 1.2, RED), leg('leg_r', -2, 1, 20, 1.2, RED),
          P('wing_l', (4, 26, 0), [B((0, -1, -5), (15, 1.5, 9), '#f2efe6', 'feathers'), B((11, -1.1, -4), (7, 1.5, 8), INK, 'feathers')], role='wing'), P('wing_r', (-4, 26, 0), [B((-15, -1, -5), (15, 1.5, 9), '#f2efe6', 'feathers'), B((-18, -1.1, -4), (7, 1.5, 8), INK, 'feathers')], role='wing')],
    attacks=[atk('leap', windup=30, cooldown=80, range=18, radius=3, power=1.3, tell='HERE. SOON.', color=RED), atk('melee', windup=15, cooldown=45, range=3)],
    drops=[('red_quill', 1, 2, .8), ('feather', 0, 2, .5)])
CRATE_LEGS = [P(f'leg_{s}{i}', (x * 6, 6, z), [B((-1 if x > 0 else -6, -1, -1), (7, 2, 2), INK), B((5 if x > 0 else -7, -6, -1), (2, 6, 2), INK)], role='leg') for s, x in (('l', 1), ('r', -1)) for i, z in enumerate((-5, -2, 2, 5))]
mob('not_yet', 'Walking Crate', hits=5, speed=1.3, voice='wood', gesture='bite', size=1.1, box=(1.0, 1.3), traits=['only_moves_unseen', 'knock'],
    text='Only moves when you look away. Turn around quickly and hit it.',
    body=[P('body', (0, 5, 0), [B((-8, 0, -8), (16, 11, 16), CRATE, 'wood'), B((-8.5, 0, -8.5), (2, 11, 2), CRATE2, 'wood'), B((6.5, 0, -8.5), (2, 11, 2), CRATE2, 'wood'), B((-4, 7, -7.9), (3, 2, .5), '#fff2a0', glow=True), B((1, 7, -7.9), (3, 2, .5), '#fff2a0', glow=True)], role='body'),
          P('lid', (0, 16, 8), [B((-8.5, 0, -16.5), (17, 3, 17), CRATE2, 'wood'), B((-3, 3, -11), (6, .5, 5), LABEL, 'letters')], role='jaw')] + CRATE_LEGS,
    attacks=[atk('leap', windup=18, cooldown=60, range=8, radius=2.5, tell='NOW!'), atk('melee', windup=15, cooldown=30, range=2.6)],
    drops=[('brass_scrap', 1, 2, .8), ('packing_straw', 0, 2, .4)])
mob('label_moth', 'Label Moth', hits=2, hurts='light', speed=1.2, move='fly', voice='paper', size=.8, box=(.6, .5), traits=['flees_light'],
    text='A moth made of paper. One hit is enough.',
    body=[P('body', (0, 6, 0), [B((-1, 0, -4), (2, 2, 8), '#6b5238', 'fur'), B((-.8, .5, -4.6), (.6, .6, .6), INK), B((.2, .5, -4.6), (.6, .6, .6), INK)], role='body'),
          P('wing_l', (1, 7, 0), [B((0, 0, -5), (10, .6, 7), LABEL, 'letters'), B((0, 0, 2), (7, .6, 5), '#e3ddcd', 'letters')], role='wing'), P('wing_r', (-1, 7, 0), [B((-10, 0, -5), (10, .6, 7), LABEL, 'letters'), B((-7, 0, 2), (7, .6, 5), '#e3ddcd', 'letters')], role='wing')],
    attacks=[atk('melee', windup=14, cooldown=50, range=2)], drops=[('paper_dust', 1, 2, .9)])
mob('fire_drill', 'Running Alarm', hits=3, hurts='light', speed=1.35, move='hop', voice='bell', box=(.8, 1.3), traits=['flees'], text='It rings, runs and pushes you away.',
    body=[P('body', (0, 6, 0), [B((-6, 3, -6), (12, 8, 12), RED, 'metal'), B((-7, 0, -7), (14, 3, 14), RED, 'metal'), B((-4, 11, -4), (8, 2, 8), RED, 'metal'), B((-3.5, 5, -6.4), (2, 2, .5), LABEL, glow=True), B((1.5, 5, -6.4), (2, 2, .5), LABEL, glow=True)], role='body'),
          P('clapper', (0, 8, 0), [B((-1, -5, -1), (2, 5, 2), BRASS2, 'metal'), B((-2, -7, -2), (4, 3, 4), BRASS, 'metal')], role='sway'), leg('leg_l', 3, 0, 6, 2, INK), leg('leg_r', -3, 0, 6, 2, INK)],
    attacks=[atk('push', windup=20, cooldown=80, range=4, radius=4, tell='OUT OUT OUT')], drops=[('redstone', 1, 3, .7)])
mob('house_cat', 'House Cat', hits=3, mood='shy', voice='cat', size=.6, body=quad('#6e6a66', '#e8e4da', length=11, height=6, leg=6, head='dog', tail='long', pattern='stripes'), text='A cat. It lives in the museum.')
mob('floor_snail', 'Floor Snail', hits=3, mood='calm', move='climb', speed=.25, voice='slime', box=(.8, .8), text='It polishes the floor.', traits=['steals'],
    body=[P('foot', (0, 0, 0), [B((-3, 0, -8), (6, 3, 16), '#cdbb95', 'skin')], role='body'), P('shell', (0, 3, 1), [B((-2.5, 0, -5), (5, 10, 10), BRASS, 'metal'), B((-3, 2.5, -2.5), (6, 5, 5), '#d6b46e', 'metal')], role='bob'), P('eyes', (0, 3, -7), [B((-2, 0, -1), (1, 5, 1), '#cdbb95'), B((1, 0, -1), (1, 5, 1), '#cdbb95')], role='sway')])
mob('tick', 'Clock Beetle', hits=2, mood='shy', voice='clock', size=.6, body=bug(BRASS, INK), text='A beetle that ticks.')
mob('picture_dog', 'Picture Dog', hits=4, mood='neutral', voice='dog', box=(.9, .9), traits=['follows_player'], text='A dog out of a painting. It likes you.',
    body=[P('body', (0, 7, 0), [B((-1, 0, -7), (2, 6, 14), '#b06a3a', 'paper')], role='body'), P('head', (0, 11, -7), [B((-1, 0, -6), (2, 6, 7), '#b06a3a', 'paper'), B((-1.1, 3, -3), (2.2, 1, 1), INK), B((-1.1, 1, -7), (2.2, 2, 1.5), INK)], role='head'), leg('leg_l1', .1, -5, 7, 1.8, '#8a4f28', 'paper'), leg('leg_r1', -.1, 5, 7, 1.8, '#8a4f28', 'paper'), P('tail', (0, 12, 7), [B((-.8, 0, 0), (1.6, 2, 7), '#b06a3a', 'paper')], role='tail', rot=(30, 0, 0))],
    attacks=[atk('melee', windup=14, cooldown=40)])

# The one to eat, as plain as Minecraft's own: 7 boxes and the pixels of the eyes, 16 pixels to a block.
_G, _W, _Y, _E = '#868c9c', '#e6dcc6', '#d79c38', '#1c1a22'
mob('dodo', 'Dodo', hits=2, hurts='light', mood='calm', speed=.8, voice='bird', box=(.7, 1.2), drops=[('museum:raw_dodo', 2, 3, 1)], text='A museum piece that came alive. Drops Raw Dodo.', body=[
    P('waddle', (0, 9, 0), [B((-4, -5, -5), (8, 9, 11), _G), B((-5, -2, -2), (10, 4, 5), _W)], role='body'),
    P('head', (0, 12, -4), [B((-2, 0, -3), (4, 7, 4), _G), B((-1.5, 2, -7), (3, 3, 4), _Y), B((-1.5, 0, -8), (3, 4, 2), _Y), B((1.05, 5, -3.05), (1, 1, 1), _E), B((-2.05, 5, -3.05), (1, 1, 1), _E)], role='head'),
    *[P(f'leg_{a}', (s * 2, 4, 1), [B((-1, -4, -1), (2, 4, 2), _Y)], role='leg') for a, s in (('l', 1), ('r', -1))]])

LAMP = '#fff0b8'
miniboss('light_man', 'The Lighthouse Keeper', tip='Jump over his turning light, it slows you. Then hit him.', arena=22, hits=42, speed=.85, size=1.4, voice='metal', box=(1.2, 3.6), traits=['immune:fire'],
         body=person('#d9d2c2', INK, '#23425a', '#1b2f40', style='coat', hair_style='bald', extra=[P('lantern', (0, 25, 0), [B((-6, 0, -6), (12, 2, 12), INK, 'metal'), B((-5, 2, -5), (10, 9, 10), LAMP, 'glass', glow=True), B((-6, 11, -6), (12, 2, 12), INK, 'metal'), B((-3, 13, -3), (6, 3, 6), INK, 'metal')], role='head')]),
         phases=[phase(1.0, [atk('beam', windup=30, cooldown=140, range=22, length=20, sweep=360, ticks=90, tell='JUMP!', color=LAMP, effect='slowness:3:4'), atk('shoot', windup=18, cooldown=50, range=18, look='lantern', count=3, spread=24, speed=.8, arc=True), atk('melee', windup=18, cooldown=36, range=4)]),
                 phase(.5, [atk('beam', windup=26, cooldown=120, range=22, length=22, sweep=360, ticks=70, tell='JUMP!', color=LAMP, effect='slowness:3:4'), atk('shoot', windup=16, cooldown=44, range=18, look='lantern', count=5, spread=40, speed=.8, arc=True), atk('leap', windup=24, cooldown=100, range=12, radius=4, tell='HERE!')])],
         music='miniboss')
miniboss('quarter_to', 'The Walking Clock', tip='Armored in front. Roll past it and hit it in the back.', arena=13, hits=48, speed=.8, size=1.5, voice='clock', box=(2.4, 4.0), traits=['front_armour'],
         body=[P('case', (0, 14, 0), [B((-9, 0, -6), (18, 26, 12), '#5b3d22', 'wood'), B((-11, 24, -7), (22, 4, 14), '#6b4a2c', 'wood'), B((-6, 28, -5), (12, 4, 10), '#6b4a2c', 'wood')], role='body'),
               P('face', (0, 32, -7), disc_face(8) + [B((-.7, 0, -2), (1.4, 6, 1), INK)], parent=None), P('hand', (0, 32, -8.5), [B((-.7, 0, -.6), (1.4, 8, 1), RED)], role='spin'),
               P('pendulum', (0, 24, -6.5), [B((-.7, -14, -.5), (1.4, 14, 1), BRASS, 'metal'), B((-3, -18, -1), (6, 6, 2), BRASS, 'metal', glow=True)], role='sway'),
               P('arm_l', (10, 34, 0), [B((0, -22, -2), (4, 22, 4), BRASS, 'metal'), B((-2, -28, -4), (8, 7, 8), BRASS2, 'metal')], role='arm'), P('arm_r', (-10, 34, 0), [B((-4, -22, -2), (4, 22, 4), BRASS, 'metal'), B((-6, -28, -4), (8, 7, 8), BRASS2, 'metal')], role='arm'),
               leg('leg_l1', 7, -4, 14, 3, BRASS2, 'metal'), leg('leg_r1', -7, -4, 14, 3, BRASS2, 'metal'), leg('leg_l2', 7, 4, 14, 3, BRASS2, 'metal'), leg('leg_r2', -7, 4, 14, 3, BRASS2, 'metal')],
         phases=[phase(1.0, [atk('slam', windup=34, cooldown=90, range=6, radius=6, tell='BONG', rings=1), atk('melee', windup=24, cooldown=50, range=4.5, arc=140)]),
                 phase(.75, [atk('slam', windup=30, cooldown=76, range=7, radius=7, tell='BONG', rings=1), atk('melee', windup=20, cooldown=40, range=4.5, arc=140)]),
                 phase(.5, [atk('slam', windup=28, cooldown=66, range=8, radius=8, tell='BONG BONG', rings=2), atk('charge', windup=24, cooldown=90, range=14, speed=1.3, length=14), atk('melee', windup=18, cooldown=32, range=4.5, arc=140)], traits=['stuck_after_charge']),
                 phase(.25, [atk('slam', windup=26, cooldown=56, range=9, radius=9, tell='BONG BONG BONG', rings=3), atk('charge', windup=20, cooldown=70, range=14, speed=1.5, length=16), atk('melee', windup=15, cooldown=24, range=4.5, arc=140)], traits=['stuck_after_charge'])],
         music='miniboss')
STEEL = '#8f979c'
miniboss('exhibit_88', 'The Old Knight', tip='His shield stops every hit. Roll away when he swings, then hit him.', arena=28, hits=44, speed=1.0, size=1.25, voice='metal', box=(1.0, 2.7), traits=['front_armour', 'guards', 'opens'],
         body=person('#141416', '#141416', STEEL, '#6d757a', style='armour', hair_style='bald', extra=[P('helm', (0, 24, 0), [B((-5, 0, -5), (10, 10, 10), STEEL, 'metal'), B((-4, 4, -5.4), (8, 2, .6), '#141416'), B((-1, 10, -4), (2, 4, 9), ROPE, 'feathers')], role='head'),
                                                                                                                P('tag', (5, 18, -4), [B((0, -5, 0), (4, 5, .5), LABEL, 'letters')], role='sway')]),
         phases=[phase(1.0, [atk('melee', windup=20, cooldown=34, range=3.6, arc=120, tell='SWORD'), atk('charge', windup=24, cooldown=90, range=12, tell='LANCE'), atk('guard', windup=10, cooldown=140, range=8, ticks=40)]),
                 phase(.6, [atk('shoot', windup=20, cooldown=46, range=18, look='arrow', count=3, spread=14, tell='BOW'), atk('blink', windup=16, cooldown=90, range=16), atk('melee', windup=16, cooldown=30, range=3.4, tell='DAGGERS')]),
                 phase(.3, [atk('slam', windup=30, cooldown=70, range=6, radius=6, rings=2, tell='HAMMER'), atk('lines', windup=26, cooldown=80, range=16, count=5, length=16, tell='STAFF'), atk('melee', windup=16, cooldown=28, range=3.6)])],
         music='miniboss')
# The Museum Guard: tall, narrow, green, a brass nought for a face, a skirt of posts and rope.
def skirt(y, r):
    out = []
    for i, (x, z) in enumerate(((r, 0), (r * .7, r * .7), (0, r), (-r * .7, r * .7), (-r, 0), (-r * .7, -r * .7), (0, -r), (r * .7, -r * .7))):
        out.append(P(f'post{i}', (x, y, z), [B((-.8, -13, -.8), (1.6, 14, 1.6), BRASS, 'metal'), B((-1.4, 1, -1.4), (2.8, 2, 2.8), '#d6b46e', 'metal')], role='sway'))
    return out + [P('rope', (0, y, 0), [B((-r, -2, -r * .55), (1, 2, r * 1.1), ROPE, 'cloth'), B((r - 1, -2, -r * .55), (1, 2, r * 1.1), ROPE, 'cloth'), B((-r * .55, -2, -r), (r * 1.1, 2, 1), ROPE, 'cloth'), B((-r * .55, -2, r - 1), (r * 1.1, 2, 1), ROPE, 'cloth')], role='bob')]
ATTENDANT = [P('body', (0, 24, 0), [B((-5, 0, -3), (10, 18, 6), GREEN, 'cloth'), B((-6, -12, -4), (12, 13, 8), GREEN, 'cloth')] + [B((-.6, y, -3.5), (1.2, 1.2, .8), BRASS, 'metal') for y in (2, 6, 10, 14)], role='body'),
             P('head', (0, 42, 0), [B((-4, 0, -4), (8, 9, 8), '#b08d4c', 'metal'), B((-2.5, 1.5, -4.5), (1, 6, .6), INK), B((1.5, 1.5, -4.5), (1, 6, .6), INK), B((-1.5, 1, -4.5), (3, 1, .6), INK), B((-1.5, 7, -4.5), (3, 1, .6), INK), B((-5, 9, -5), (10, 4, 10), GREEN, 'cloth'), B((-5, 9, -8), (10, 1, 3), INK), B((-1.5, 10.5, -5.5), (3, 2, .6), BRASS, 'metal')], role='head'),
             P('arm_l', (6, 40, 0), [B((0, -22, -1.5), (3, 22, 3), GREEN, 'cloth'), B((-.3, -26, -1.8), (3.6, 4, 3.6), '#f7f5ef', 'cloth')], role='arm'),
             P('arm_r', (-6, 40, 0), [B((-3, -22, -1.5), (3, 22, 3), GREEN, 'cloth'), B((-3.3, -26, -1.8), (3.6, 4, 3.6), '#f7f5ef', 'cloth'), B((-3.5, -31, -2), (4, 5, 4), BRASS, 'metal')], role='arm'),
             leg('leg_l', 2.5, 0, 14, 3, INK, 'cloth'), leg('leg_r', -2.5, 0, 14, 3, INK, 'cloth')] + skirt(22, 11)
TOUCH = atk('melee', windup=22, cooldown=44, range=4.5, arc=130, tell='HANDS OFF')
# Share of the usual damage, per phase. EASE in Museum.java holds the same numbers.
AP = (0.40, 0.25, 0.25)
def eased(k, attacks): return [{**a, 'power': round(a['power'] * k, 2)} for a in attacks]
HAND = atk('custom', hook='museum:hand', windup=30, cooldown=230, range=40, tell='JUMP!')
HEAL = atk('custom', hook='museum:heal', windup=16, cooldown=420, range=40, tell='STOP HIM!')
boss('attendant', 'The Museum Guard', tip='Jump over the turning clock hand. When he glows, use the Stop Watch or he heals.', body=ATTENDANT, hits=140, size=1.15, box=(1.5, 3.7), speed=.95, voice='metal', arena=24,
     phases=[phase(1.0, eased(AP[0], [TOUCH, HAND, atk('charge', windup=26, cooldown=110, range=16, tell='OUT OF THE WAY')])),
             phase(.7, eased(AP[1], [TOUCH, HAND, HEAL, atk('lines', windup=32, cooldown=100, range=22, count=5, length=24, width=2, tell='LINE UP', color='#eef3f7')])),
             phase(.35, eased(AP[2], [TOUCH, HAND, HEAL, atk('slam', windup=30, cooldown=110, range=7, radius=7, rings=2, tell='CLOSED!')]))],
     music='boss_museum')

# --- the land: patches that repeat for ever, so that every dungeon stands in its own kind ----------------------------------
CROPS = [sc('farmersdelight:wild_onions', .2, 4), sc('farmersdelight:wild_carrots', .2, 4), sc('farmersdelight:wild_beetroots', .2, 4)]  # what grows wild here, the same three as in FOOD of design/coins.py
LAWN = dict(amp=3, particles='white_ash',
            scatter=[sc('buried_box', .3), sc('late_thyme_plant', .55, 7), sc('topiary_ball', .3, 2), sc('topiary_peacock', .08), sc('statue', .1), sc('bench', .14), sc('tulips', .2), sc('clock_post', .1), sc('oxeye_daisy', .3, 4), sc('short_grass', .7, 14), *CROPS])
QUIET = [sp('house_cat', 4, (1, 1)), sp('floor_snail', 3, (1, 2)), sp('tick', 4, (1, 3)), sp('picture_dog', 3, (1, 1))]
DODOS = sp('dodo', 6, (2, 4))
SNOW = dict(amp=8, grass='#b9c9c0', particles='snowflake',
            scatter=[sc('snow_pear', .5, 2), sc('snow', .9, 40), sc('frozen_statue', .12), sc('ice_block', .2), sc('bench', .08), sc('spruce_sapling', .3, 3)],
            spawns=[sp('second_hand', 9, (1, 2)), sp('fire_drill', 6, (1, 1)), sp('house_cat', 2, (1, 1)), DODOS])
W = world('museum', 'The Clock Museum', act=0, subtitle='The things in the museum have come alive', tint=BRASS, arrival='rotunda',
          gen=gen('hills', base=70, amp=6, rough=.25, scale=150, stone='calcite', deep='stone', drama=.4),
          sky=sky(day=True, time=11300, clouds=True, fog='#e4dcc8', sky='#a9c6cf', fog_near=60, fog_far=360),
          zones=[
              zone('lawns', 'The Foggy Lawns', ring(0, 120), 'clipped_lawn', 'flowerbed_soil', spawns=[sp('label_moth', 8, (1, 3)), *QUIET, DODOS], **LAWN),
              zone('winter', 'The Snow Field', sector(18, 62), 'snow_block', 'flowerbed_soil', **SNOW),
              zone('yards', 'The Storage Yards', around('stores', 'yards'), 'packing_straw', 'coarse_dirt', amp=4,
                   scatter=[sc('crates_small', .6, 2), sc('crates_tall', .25), sc('rope_posts', .2), sc('hay_block', .3, 3), sc('barrel', .25, 2), sc('dead_bush', .4, 5)],
                   spawns=[sp('not_yet', 10, (1, 3)), sp('rope_adder', 7, (1, 2)), sp('tick', 3, (1, 2))]),
              zone('dry_sea', 'The Dry Sea', around('lighthouse'), 'dry_sand', 'sandstone', amp=8, grass='#9aa564',
                   scatter=[sc('standing_kelp', .8, 14), sc('rowing_boat', .14), sc('coral_stand', .35, 2), sc('anchor', .08), sc('dead_brain_coral_fan', .4, 5), sc('shell_rock', .35, 2), sc('rope_posts', .12)],
                   spawns=[sp('early_bird', 9, (1, 2)), sp('rope_adder', 7, (1, 3)), sp('floor_snail', 3, (1, 2))]),
              zone('winter_far', 'The Snow Field', around('gallery_88'), 'snow_block', 'flowerbed_soil', **SNOW),
              zone('lawns_far', 'The Foggy Lawns', None, 'clipped_lawn', 'flowerbed_soil', spawns=[sp('label_moth', 9, (2, 4)), *QUIET, DODOS], **LAWN)])

from museum_builds import *  # noqa: E402
from museum_people import *  # noqa: E402
