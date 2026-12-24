"""The Museum of Tomorrow: world, blocks, items, creatures. Buildings and people live in the two files next to this one."""
from wk import *

MARBLE, MARBLE2, BRASS, BRASS2, ROPE, GREEN, SKYL, LABEL = '#dad7ce', '#c4bfb3', '#b08d4c', '#7d6230', '#7a1f2b', '#3e5a4c', '#bfd6d9', '#f4f1e8'
INK, GREY, GREY2, STRAW, CRATE, CRATE2, RED, BLUE = '#2b2a2e', '#a3a39f', '#7c7c7a', '#d9b963', '#b08a58', '#86653c', '#c8443c', '#3f68b0'

# --- blocks -----------------------------------------------------------------------------------------------------------
block('marble', 'Veined Marble', 'marble', [MARBLE, MARBLE2, '#efece4'], shape='set')
block('marble_floor', 'Rotunda Floor', 'checker', [MARBLE, '#b9b3a6'])
block('gallery_panel', 'Gallery Panel', 'plaster', [GREEN, '#345043', '#4c6b5b'], shape='set', tool='axe', sound='wood')
block('parquet', 'Museum Parquet', 'parquet', ['#a87b4a', '#8d6439', '#c0935d'], shape='set')
block('brass', 'House Brass', 'metal', [BRASS, BRASS2, '#d6b46e'], shape='set', hard=3)
block('brass_rail', 'Brass Rail', 'metal', [BRASS, '#d6b46e'], shape='fence', hard=2)
block('skylight', 'Skylight Glass', 'glass', [SKYL, '#e4eff0'], hard=.5)
block('velvet_drape', 'Velvet Drape', 'cloth', [ROPE, '#5c1620', '#93303d'])
block('velvet_carpet', 'Velvet Runner', 'carpet', [ROPE, '#93303d'])
block('dust_sheet', 'Dust Sheet', 'cloth', ['#e9e6dd', '#d3cec1'])
block('plinth_stone', 'Plinth Stone', 'smooth', ['#cfcabd', '#b5af9f', '#e2ded3'], shape='set')
block('gallery_lamp', 'Gallery Lamp', 'lamp', ['#fff1cc', BRASS, '#ffe2a0'], light=15, glow=True)
block('clipped_lawn', 'Clipped Lawn', 'grass', ['#6f9a52', '#5f8a47', '#8a7350'], hard=.6, drops='flowerbed_soil')
block('flowerbed_soil', 'Flowerbed Soil', 'dirt', ['#6b5238', '#54402b'], hard=.5)
block('dry_sand', 'Dry Sea Floor', 'sand', ['#d8cba6', '#c4b48b', '#e8dfc4'], hard=.5)
block('packing_straw', 'Packing Straw', 'grass', [STRAW, '#c4a24e', '#ecd68c'], hard=.4, tool='hoe', step='effect:slow_falling:1')
block('packing_crate', 'Packing Crate', 'planks', [CRATE, CRATE2, '#c7a274'], hard=1.5)
block('buried_crate', 'Buried Crate', 'ore', ['#8f8a80', CRATE, BRASS], hard=3, ore=('afterbrass', -20, 60, 7))
block('blank_paper', 'Blank Ground', 'paper', [LABEL, '#e3ddcd'], hard=.6)
block('construction_line', 'Construction Line', 'blueprint', ['#e9eef4', '#6f93c4'], hard=.6)
block('chalk_leaves', 'Unfinished Leaves', 'chalk', ['#f1efe9', '#b9c6d6'], shape='leaves', hard=.2)
block('standing_kelp', 'Standing Kelp', 'plant', ['#4d7a4f', '#39603e', '#6f9b61'], shape='tall_plant', hard=0, sound='leaves')
block('late_thyme_plant', 'Late Thyme', 'flower', ['#5f7d55', '#b79ac8', '#e4d3ee'], hard=0, drops='late_thyme')
block('shutter', 'Gallery Shutter', 'grate', [BRASS2, BRASS, '#3a3428'], hard=-1, drops=None, sound='metal', text='Shut. It opens for two bells, or two brass mats, in the same moment.')
block('slow_mat', 'Brass Mat', 'carpet', ['#5d5148', BRASS, '#74665a'], shape='carpet', text='It knows when you are standing on it. Two of them want standing on at the same moment.')
block('bell_rope', 'Bell Rope Handle', 'cloth', [ROPE, BRASS], shape='prop', solid=False, climb=False, light=6, use='museum:rope', sound='wool',
      model=[B((7, 7, 7), (2, 9, 2), ROPE, 'cloth'), B((4, 2, 4), (8, 5, 8), BRASS, 'metal', glow=True), B((6, 0, 6), (4, 2, 4), ROPE, 'cloth')])
for n, word in ((1, 'one'), (2, 'two'), (3, 'three')):
    block(f'number_{word}', f'Brass Number {n}', 'metal', [BRASS, ROPE], shape='prop', light=9, hard=-1, drops=None, use=f'museum:{word}',
          model=[B((3, 0, 3), (10, 8, 10), '#4a3b22', 'wood'), B((2, 8, 2), (12, 2, 12), BRASS, 'metal')] + [B((8 - n * 2 + i * 4, 10, 5), (2, 1, 6), '#fff1cc', glow=True) for i in range(n)])
block('turnstile', 'Turnstile', 'metal', [BRASS, ROPE], shape='prop', light=7, hard=-1, drops=None, use='museum:enter',
      model=[B((6, 0, 6), (4, 13, 4), BRASS2, 'metal'), B((0, 9, 7), (16, 2, 2), BRASS, 'metal'), B((7, 9, 0), (2, 2, 16), BRASS, 'metal'), B((5, 13, 5), (6, 2, 6), '#fff1cc', glow=True)])
block('exhibit_label', 'Exhibit Label', 'paper', [LABEL, BRASS], shape='prop', solid=False, light=7, use='museum:label',
      model=[B((7, 0, 7), (2, 10, 2), BRASS, 'metal'), B((2, 10, 5), (12, 1, 7), BRASS2, 'metal'), B((3, 11, 6), (10, 1, 5), LABEL, 'letters', glow=True)])
block('stopped_clock', 'Disagreeing Clock', 'planks', ['#6b4a2c', LABEL], shape='prop', use='museum:clock', sound='wood',
      model=[B((2, 0, 4), (12, 16, 8), '#6b4a2c', 'wood'), B((3, 5, 3), (10, 10, 1), LABEL, 'paper'), B((7, 9, 2), (1, 5, 1), INK), B((3, 9, 2), (5, 1, 1), INK), B((6, 1, 3), (4, 3, 1), BRASS, 'metal')])
block('brass_post', 'Brass Post', 'metal', [BRASS, ROPE], shape='prop',
      model=[B((4, 0, 4), (8, 2, 8), BRASS2, 'metal'), B((7, 2, 7), (2, 12, 2), BRASS, 'metal'), B((6, 14, 6), (4, 2, 4), '#d6b46e', 'metal')])
block('rope_barrier', 'Rope Barrier', 'cloth', [ROPE, BRASS], shape='fence', hard=.8, sound='wool', tool='axe')
block('fallen_roof', 'Fallen Roof', 'planks', ['#7a6b5a', '#5b4d3e', '#8f3a30'], hard=-1, drops=None, use='museum:dig')
block('white_crate', 'Crate, Do Not Open', 'planks', ['#d9d2c2', '#b9b09b', '#ffffff'], hard=-1, drops=None, light=12, glow=True, use='museum:white_crate')
block('empty_plinth', 'Empty Plinth', 'smooth', ['#cfcabd', BRASS], shape='prop',
      model=[B((0, 0, 0), (16, 3, 16), '#b5af9f', 'stone'), B((2, 3, 2), (12, 10, 12), '#cfcabd', 'stone'), B((0, 13, 0), (16, 3, 16), '#e2ded3', 'stone'), B((5, 7, 1), (6, 3, 1), BRASS, 'metal')])

# the big hall
block('verde', 'Green Marble', 'marble', ['#3f6b58', '#2e5244', '#7fa895'], shape='set')
block('night_marble', 'Night Marble', 'marble', ['#23242e', '#15161d', '#55586e'], shape='set', hard=2)
block('gilded_panel', 'Gilded Panel', 'gold', ['#d9b25a', '#9a7830', '#f3dc9a'], shape='set', hard=2)
block('old_bone', 'Exhibit Bone', 'bone', ['#e9dfc4', '#cbbd97', '#f6f0dd'], shape='set')
block('mosaic', 'Hall Mosaic', 'tiles', ['#2f5f6b', BRASS, MARBLE])
block('card_drawers', 'Card Drawers', 'letters', ['#7a5636', '#e6d9b8', BRASS], tool='axe', sound='wood', text='Filed under "later".')
block('midnight_pane', 'Midnight Pane', 'smooth', ['#16204a', '#101838', '#22306a'], light=5, glow=True, sound='glass')
block('violet_pane', 'Violet Pane', 'smooth', ['#4a3a7a', '#3a2c66', '#6a559c'], light=7, glow=True, sound='glass')
block('dusk_pane', 'Dusk Pane', 'smooth', ['#c8685a', '#a94e55', '#e89a6a'], light=9, glow=True, sound='glass')
block('star_pane', 'Star Pane', 'smooth', ['#fff3c4', '#ffe08a', '#ffffff'], light=15, glow=True, sound='glass')

block('trophy_plate', 'Trophy Plate', 'metal', [BRASS, LABEL], shape='prop', light=8, hard=-1, drops=None, use='museum:trophy',
      model=[B((7, 0, 7), (2, 9, 2), BRASS2, 'metal'), B((1, 9, 4), (14, 2, 9), BRASS, 'metal'), B((2, 11, 5), (12, 1, 7), LABEL, 'letters', glow=True)])
block('night_board', 'Shift Board', 'planks', ['#3a2a1c', LABEL], shape='prop', light=8, hard=-1, drops=None, use='museum:board',
      model=[B((1, 0, 7), (2, 16, 2), '#3a2a1c', 'wood'), B((13, 0, 7), (2, 16, 2), '#3a2a1c', 'wood'), B((0, 5, 6), (16, 10, 2), '#2b2a2e', 'wood'), B((2, 7, 5), (12, 6, 1), LABEL, 'letters', glow=True)])
block('letterbox', "Yesterday's Letterbox", 'metal', [ROPE, BRASS], shape='prop', light=5, hard=-1, drops=None, use='museum:post',
      model=[B((3, 0, 3), (10, 14, 10), ROPE, 'metal'), B((2, 14, 2), (12, 2, 12), '#93303d', 'metal'), B((4, 10, 2), (8, 1, 1), INK), B((5, 5, 2), (6, 4, 1), LABEL, 'letters', glow=True)])
block('whale_bell', 'Request Stop', 'metal', [BRASS, BLUE], shape='prop', light=10, hard=-1, drops=None, use='museum:stop',
      model=[B((7, 0, 7), (2, 12, 2), BRASS, 'metal'), B((4, 11, 4), (8, 5, 8), '#6f93c4', 'metal', glow=True), B((2, 5, 6), (12, 5, 1), LABEL, 'letters', glow=True)])
block('race_post', 'Starting Post', 'metal', [BRASS, LABEL], shape='prop', light=8, hard=-1, drops=None, use='museum:race',
      model=[B((6, 0, 6), (4, 14, 4), BRASS, 'metal'), B((3, 14, 5), (10, 10, 3), LABEL, 'letters', glow=True), B((2, 13, 4), (12, 1, 5), BRASS2, 'metal')])
block('strongbox', 'Strongbox', 'metal', [INK, BRASS], shape='prop', hard=-1, drops=None, use='museum:strongbox',
      model=[B((1, 0, 3), (14, 9, 10), '#3a3d42', 'metal'), B((1, 9, 4), (14, 2, 8), '#4a4e55', 'metal'), B((7, 5, 2), (2, 4, 1), BRASS, 'metal'), B((3, 0, 2.6), (1, 11, .6), BRASS, 'metal'), B((12, 0, 2.6), (1, 11, .6), BRASS, 'metal')])
block('visitors_bench', "Visitor's Bench", 'planks', ['#6b4a2c', BRASS], shape='prop', hard=-1, drops=None, solid=False, use='museum:bench',
      model=[B((0, 6, 3), (16, 2, 10), '#6b4a2c', 'wood'), B((0, 8, 12), (16, 9, 1), '#6b4a2c', 'wood'), B((1, 0, 4), (2, 6, 8), BRASS, 'metal'), B((13, 0, 4), (2, 6, 8), BRASS, 'metal')])

# --- items ------------------------------------------------------------------------------------------------------------
item('afterbrass', 'Afterbrass', 'ingot', ['#cfa55a', '#8a6a35', '#f6dfa0'], 'Already polished, by somebody next week.')
item('clock_spring', 'Clock Spring', 'gear', [BRASS, INK], 'Wound the wrong way. It works backwards too.')
item('red_cord', 'Red Cord', 'cord', [ROPE, BRASS], 'It would like to be between you and something.')
item('red_quill', 'Red Quill', 'feather', [RED, '#f1d6cf'], 'It has written "too early" on everything it touched.')
item('paper_dust', 'Paper Dust', 'dust', [LABEL, '#d8cfba'], 'Labels, once.')
item('ticket_stub', 'Ticket Stub', 'ticket', ['#d9c9a0', ROPE], 'Admit one. Admitted, one. Yesterday.')
item('double_ink', 'Double Ink', 'bottle', [RED, BLUE], 'Red and blue, a hand\'s width apart.')
item('stopped_minute', 'Stopped Minute', 'jar', ['#e8f0ef', BRASS, '#9db9bd'], 'Sixty seconds. Nobody has used them.')
item('punched_ticket', 'Punched Ticket', 'ticket', [LABEL, ROPE, INK], 'One change, used well.')
item('unspent_hour', 'Unspent Hour', 'jar', ['#ffe9a8', '#7a4fb0', '#fffbe8'], 'An hour that never happened. Keep the stopper in.')
item('day_ticket', 'Day Ticket', 'ticket', [ROPE, LABEL, BRASS], 'Right-click: a copy of you repeats your last ten seconds. Sneak and right-click: to the Cloakroom, and from there back to where you were.', kind='tool', use='museum:ticket', stack=1)
item('opera_glasses', 'Opera Glasses', 'tool', [BRASS, INK], 'Shows hostile creatures, through walls, for eight seconds.', kind='tool', use='museum:opera', stack=1)
item('yesterdays_scone', "Yesterday's Scone", 'bread', ['#d6a860', '#f2dcae', ROPE], 'Gives back what you lost in the last ten seconds. Slightly dry.', kind='tool', use='museum:scone', stack=16)
item('small_button', 'Small Button', 'button', ['#c98a3a', '#8a5a20'], 'From a child\'s coat. "Dont know wich coat."', kind='key')
item('nobodys_key', 'Nobody\'s Key', 'key', [BRASS, INK], 'Worn smooth by a great many hands. They are all yours.', kind='key')
item('blank_card', 'Blank Card', 'letter', [LABEL, BRASS], 'For beside the last exhibit. Whatever you would have liked to be told.', kind='curio')
item('eclipsed_sun', 'Small Eclipsed Sun', 'charm', ['#1c1512', '#ff9a2e', '#ffd98a'], 'Hangs by itself. Warm on one side only.', kind='curio')
item('good_teapot', 'The Good Teapot', 'cup', ['#e3a79b', '#f3d98b'], 'Never empty. That was the problem.', kind='curio')
item('valley_slip', 'Slip for a Valley', 'letter', ['#e8c33b', INK], '"One valley, with people. Returned with thanks."', kind='curio')
item('eighty_eighth_helm', 'Helm of Exhibit 88', 'mask', ['#8f979c', INK], 'Empty. It has been empty the whole time.', kind='curio')
CATALOGUE = [('I', 'Entry the First. The square of a town, from above, in two pieces. Three hundred years. Visitors: none.'),
             ('II', 'Entry the Second. A flag on a white plain, stiff as a plate. Two hundred and fifty years. Visitors: none.'),
             ('III', 'Entry the Third. A year of nights, no beds slept in. Two hundred years. Visitors: none.'),
             ('IV', 'Entry the Fourth. A moon with a line across it. One hundred and forty years. Visitors: none.'),
             ('V', 'Entry the Fifth. A field of graves, opened from below. Ninety years. Visitors: none.'),
             ('VI', 'Entry the Sixth. A plateau, a climbing hook, a white tower with a crack. Forty-five years. Visitors: none.')]
for i, (n, t) in enumerate(CATALOGUE): item(f'entry_{i + 1}', f'Old Catalogue, Entry {n}', 'letter', ['#e6d9b8', ROPE], t, kind='letter', stack=1)

food('late_thyme', 'Late Thyme', 'leaf', ['#5f7d55', '#b79ac8'], hunger=1, sat=.2, lore='It flowers after it has been picked.')
food('winter_pear', 'Winter Pear', 'fruit', ['#c9c46a', '#8a9a4a', '#6b4a2c'], hunger=4, sat=.6, effects=[('regeneration', 6, 0)], lore='Ripe in a winter that has not come.')
food('thyme_tea', 'Late Thyme Tea', 'cup', [LABEL, '#8aa05a'], hunger=3, sat=.8, effects=[('regeneration', 12, 0), ('speed', 60, 0)], lore='No milk. Or milk. Nobody at the desk remembers.')
food('wednesday_soup', "Next Wednesday's Soup", 'bowl', ['#c98a4a', '#e8c88a', '#7a4a2c'], hunger=9, sat=1.0, effects=[('resistance', 45, 0)], lore='You will like it.')

family('paradox', 'Paradox', 'clock', [BRASS, LABEL, GREEN, '#f6dfa0'], metal='afterbrass', boss='stopped_minute', puzzle='punched_ticket', text='What has happened happens again, or later.',
       sword='House Rules', bow='Return Ticket', staff='The Pointer', daggers='Minute and Hour', hammer='Adjournment', catalyst='Desk Bell')
armour('house_uniform', 'House Uniform', [GREEN, BRASS, ROPE], heavy="Porter's Coat", medium="Guide's Jacket", light="Clerk's Smock", effect='museum:house_uniform', text='When your copy finishes its walk, you hit half as hard again for eight seconds.')
accessory('white_gloves', 'White Gloves', 'cloth', ['#f7f5ef', '#d9d4c6'], 'museum:white_gloves', slot='ring', text='Nothing breaks in them, you included. No single blow takes more than a third of your health.')
accessory('visitors_pin', "Visitor's Pin", 'pin', [ROPE, BRASS], 'museum:visitors_pin', 'The first blow of every creature misses you. It has to look you up first.')
accessory('cloakroom_stub', 'Cloakroom Stub', 'tag', ['#d9c9a0', INK], 'museum:cloakroom_stub', 'Once a minute, when you are nearly done for, you get back the most health you had in the last ten seconds.')

recipe('day_ticket', 1, 'minecraft:paper*2', 'ticket_stub', 'red_dye')
recipe('afterbrass', 1, 'copper_ingot*3', 'clock_spring')
recipe('brass', 4, 'afterbrass', 'copper_ingot*3')
recipe('brass_rail', 6, 'brass*2', 'stick*2')
recipe('marble', 8, 'calcite*4', 'stone*4')
recipe('marble_floor', 4, 'marble*2', 'smooth_stone*2')
recipe('gallery_panel', 8, 'oak_planks*4', 'green_dye')
recipe('parquet', 4, 'spruce_planks*2', 'oak_planks*2')
recipe('skylight', 8, 'glass*8', 'light_blue_dye')
recipe('velvet_drape', 4, 'red_wool*4', 'red_cord')
recipe('velvet_carpet', 8, 'velvet_drape*2')
recipe('plinth_stone', 4, 'smooth_stone*4', 'paper_dust')
recipe('gallery_lamp', 2, 'glowstone_dust*4', 'glass', 'afterbrass')
recipe('rope_barrier', 4, 'red_cord*2', 'stick*2', 'afterbrass')
recipe('brass_post', 2, 'afterbrass', 'stick')
recipe('slow_mat', 2, 'clock_spring', 'brown_wool*2')
recipe('stopped_clock', 1, 'clock', 'oak_planks*4')
recipe('empty_plinth', 1, 'plinth_stone*3')
recipe('verde', 8, 'marble*8', 'green_dye')
recipe('night_marble', 8, 'marble*8', 'black_dye')
recipe('gilded_panel', 4, 'gallery_panel*4', 'gold_ingot')
recipe('old_bone', 4, 'bone_block*4', 'paper_dust')
recipe('mosaic', 4, 'marble*2', 'verde*2')
recipe('card_drawers', 2, 'gallery_panel*2', 'minecraft:paper*2')
recipe('midnight_pane', 4, 'skylight*4', 'blue_dye', 'glowstone_dust')
recipe('violet_pane', 4, 'skylight*4', 'purple_dye', 'glowstone_dust')
recipe('dusk_pane', 4, 'skylight*4', 'orange_dye', 'glowstone_dust')
recipe('star_pane', 2, 'midnight_pane*2', 'glowstone_dust*2')
recipe('opera_glasses', 1, 'glass*2', 'afterbrass*2', 'red_quill', at='forge')
recipe('yesterdays_scone', 3, 'wheat*3', 'late_thyme', 'sugar', at='cook')
recipe('thyme_tea', 1, 'late_thyme*2', 'glass_bottle', at='cook')
recipe('wednesday_soup', 1, 'bowl', 'winter_pear', 'late_thyme', 'potato', at='cook')

loot('crate', [('afterbrass', 1, 4, .9), ('clock_spring', 1, 3, .6), ('red_cord', 1, 3, .5), ('paper_dust', 1, 4, .5), ('yesterdays_scone', 1, 2, .5), ('torch', 2, 8, .5), ('unsent_warnings', 1, 1, .35)])
loot('lantern', [('left_umbrella', 1, 1, 1), ('unsent_warnings', 1, 1, 1), ('stopped_minute', 2, 3, 1), ('punched_ticket', 1, 2, 1), ('cloakroom_stub', 1, 1, .5), ('afterbrass', 6, 12, 1), ('star_pane', 4, 8, 1)])
loot('exhibit', [('afterbrass', 2, 5, .9), ('punched_ticket', 1, 1, .5), ('ticket_stub', 1, 3, .6), ('winter_pear', 1, 3, .6), ('unsent_warnings', 1, 1, .6), ('visitors_pin', 1, 1, .1)])
loot('stores', [('afterbrass', 4, 9, 1), ('clock_spring', 2, 5, .8), ('stopped_minute', 1, 1, .3), ('wednesday_soup', 1, 2, .7), ('unsent_warnings', 1, 1, .8), ('cloakroom_stub', 1, 1, .15), ('white_gloves', 1, 1, .15)])
loot('picnic', [('winter_pear', 1, 4, .9), ('yesterdays_scone', 1, 3, .9), ('wednesday_soup', 1, 1, .5), ('unsent_warnings', 1, 1, .4)])

# --- relics -----------------------------------------------------------------------------------------------------------
relic('do_not_touch', 'Do Not Touch', 'spear', [BRASS, ROPE, '#ffd98a'], skill='Cordon Off', cooldown=280,
      text='Four posts and a rope round the spot you point at, for five seconds. Whoever is inside stays inside, and it hurts to try.', lore='"It is there for your protection," he said. He never said whose.', model=[
    B((-1, -14, -1), (2, 42, 2), BRASS, 'metal'), B((-1.6, -4, -1.6), (3.2, 8, 3.2), ROPE, 'cloth'), B((-3, 24, -3), (6, 1.5, 6), '#d6b46e', 'metal'), B((-2, 25.5, -2), (4, 4, 4), '#ffd98a', 'glow', glow=True), B((-1, 29, -1), (2, 6, 2), '#e8d49a', 'metal'), B((-.5, 35, -.5), (1, 3, 1), '#fff4d0', 'metal'),
    B((1, 20, -1), (2, 2, 2), ROPE, 'cloth'), B((3, 16, -1), (2, 5, 2), ROPE, 'cloth'), B((4.5, 10, -1), (2, 7, 2), ROPE, 'cloth'), B((3.5, 6, -1), (2, 5, 2), ROPE, 'cloth'), B((-3.5, -16, -3.5), (7, 2, 7), '#7d6230', 'metal')])
relic('later_than_it_was', 'Later Than It Was', 'hammer', ['#e8e0cc', '#6b4a2c', BRASS], skill='As It Was', cooldown=400,
      text='Every fourth slam strikes the hour. The skill keeps your place: four seconds later you are back where you stood, with the health you had, and whoever stands there is sorry.', lore='It has been a quarter to since he started.', model=[
    B((-1, -12, -1), (2, 30, 2), '#6b4a2c', 'wood'), B((-1.5, -3, -1.5), (3, 7, 3), INK, 'cloth'), B((-8, 17, -4), (16, 14, 8), '#6b4a2c', 'wood'), B((-9, 16, -4.5), (18, 1.5, 9), BRASS, 'metal'), B((-9, 30.5, -4.5), (18, 1.5, 9), BRASS, 'metal'), B((-6, 18.5, -4.8), (12, 11, 1), '#fffbe8', 'glow', glow=True), B((-.5, 23.5, -5.3), (1, 5, .6), INK), B((-5, 23.5, -5.3), (5, 1, .6), INK),
    B((-9.5, 20, -3), (1.5, 8, 6), BRASS, 'metal'), B((8, 20, -3), (1.5, 8, 6), BRASS, 'metal'), B((-2, 32, -2), (4, 3, 4), BRASS, 'metal'), B((-1, 35, -1), (2, 2, 2), '#fffbe8', 'glow', glow=True)])
relic('second_helping', 'Second Helping', 'catalyst', ['#2a1d18', '#7d6230', '#ff9a2e'], skill='Small Eclipse', cooldown=320,
      text='A small black sun over the spot you point at. It pulls everything near towards it, and then it has had enough.', lore='It hatched, and it was hungry. It is still a little hungry.', model=[
    B((-3, 0, -3), (6, 1.5, 6), '#7d6230', 'metal'), B((-1, 1.5, -1), (2, 4, 2), '#7d6230', 'metal'), B((-4, 6, -4), (8, 8, 8), '#120c0a', 'stone'), B((-5.5, 9, -5.5), (11, 2, 11), '#ff9a2e', 'glow', glow=True, turn=('z', 22.5)), B((-3, 13.5, -3), (6, 1, 6), '#ffd98a', 'glow', glow=True), B((-6.5, 8, -1), (1.5, 4, 2), '#7d6230', 'metal'), B((5, 8, -1), (1.5, 4, 2), '#7d6230', 'metal')])
relic('one_more_cup', 'One More Cup', 'throwing', ['#e3a79b', '#f3d98b', '#ffe9a8'], skill='Do Sit Down', cooldown=300,
      text='The good teapot, thrown. Where it lands there is tea for six seconds: enemies sit down in it, friends get better.', lore='Never empty. That was the problem.', model=[
    B((-5, -5, -5), (10, 9, 10), '#e3a79b', 'stone'), B((-4, 4, -4), (8, 2, 8), '#f3d98b', 'metal'), B((-1, 6, -1), (2, 2, 2), '#f3d98b', 'metal'), B((5, -2, -1), (5, 2.5, 2), '#e3a79b', 'stone'), B((8.5, 0, -1), (2, 5, 2), '#e3a79b', 'stone'), B((-9, -3, -1), (4, 1.5, 2), '#f3d98b', 'metal'), B((-9, 2, -1), (4, 1.5, 2), '#f3d98b', 'metal'), B((-10, -3, -1), (1.5, 6.5, 2), '#f3d98b', 'metal'), B((-5.2, -2, -5.2), (10.4, 1.5, 10.4), '#ffe9a8', 'glow', glow=True)])
relic('one_valley', 'One Valley, With People', 'flail', ['#e8c33b', INK, '#fff0b8'], skill='Cut and Lift', cooldown=300,
      text='Takes small creatures in front of you into the collection. For three seconds they stand round you, very small. Then they go back where you look, from a height.', lore='"Returned with thanks." There was no returning.', model=[
    B((-1, -12, -1), (2, 24, 2), INK, 'metal'), B((-1.5, -6, -1.5), (3, 8, 3), '#e8c33b', 'cloth'), B((-.6, 12, -.6), (1.2, 6, 1.2), '#8f979c', 'metal'), B((-5, 18, -5), (10, 3, 10), '#5a8a3a', 'fur'), B((-4, 15, -4), (8, 3, 8), '#7a5636', 'stone'), B((-2, 13, -2), (4, 2, 4), '#8f979c', 'stone'), B((-3, 21, -2), (3, 3, 3), '#f4f1e8', 'stone'), B((-3.4, 24, -2.4), (3.8, 1.5, 3.8), '#b0453a', 'stone'), B((1, 21, 0), (2, 2, 2), '#fff0b8', 'glow', glow=True)])
relic('left_umbrella', 'The Umbrella That Was Left', 'shield', ['#2e4a6a', '#6b4a2c', '#bfd6d9'], skill='Up', cooldown=160,
      text='Opens with a bang, pushes everyone away and takes you up. You come down slowly. Thrown shots take less while you hold it.', lore='Handed in twelve years from now. The tag says: will be wanted back.', model=[
    B((-9, -9, -1), (18, 18, 1.5), '#2e4a6a', 'cloth'), B((-11, -4, -.8), (22, 8, 1.2), '#3b5d84', 'cloth'), B((-4, -11, -.8), (8, 22, 1.2), '#3b5d84', 'cloth'), B((-9, -1, -1.6), (18, 2, .8), '#bfd6d9', 'glow', glow=True), B((-1, -9, -1.6), (2, 18, .8), '#bfd6d9', 'glow', glow=True), B((-1.5, -1.5, -4), (3, 3, 3), '#6b4a2c', 'wood'), B((-1, -1, 0), (2, 2, 9), '#6b4a2c', 'wood')])

feat('roof_of_the_sky', 'Roof of the Sky', 'Stand in the lantern on top of the big hall', title='the High Up')
feat('last_one_out', 'Last One Out', 'Win the pin for the evening run to the lantern', title='Last One Out')
feat('before_it_struck', 'Before It Struck', 'Run from the hall floor to the lantern in under a minute and fifty-five seconds', title='the Early')
feat('full_shelves', 'Full Shelves', 'Fill twenty plinths under the museum with bosses you have beaten', title='the Shelver', count=20)
feat('ring_twice', 'A Party of One', 'Ring both hall bells at once, alone')
feat('request_stop', 'Request Stop', 'Ride him to the terminus, after closing', title='the Passenger')
feat('nobodys_key', 'Who Made the Key?', 'Post something to yourself', title='Nobody in Particular', secret=True)
feat('sat_with_yourself', 'Room for Two', 'Sit on a bench and wait for yourself', secret=True)
feat('other_ways', 'The Other Three', 'After the end, look into the three boxes that open', title='the Unconvinced', count=3)
feat('saved_by_staff', 'Mind the Rope', 'Fall off a gallery and be caught', secret=True)
record('closing_time', 'The evening run to the lantern', unit='seconds', low=True)

mob('statue', 'Exhibit', hits=100, mood='calm', move='still', voice='', box=(.5, .5), body=[P('body', (0, 0, 0), [B((-2, 0, -2), (4, 4, 4), BRASS, 'metal')])], text='Beaten, and very well lit.')

# --- creatures --------------------------------------------------------------------------------------------------------
def leg(name, x, z, y, w, c, pat='plain', h=None): return P(name, (x, y, z), [B((-w / 2, -(h or y), -w / 2), (w, h or y, w), c, pat)], role='leg')
def disc_face(r, c=LABEL): return [B((-r, -r + 1, -1), (2 * r, 2 * r - 2, 2), c, 'paper'), B((-r + 1, -r, -1), (2 * r - 2, 2 * r, 2), c, 'paper')]


mob('second_hand', 'Second Hand', hits=4, speed=1.25, move='walk', voice='clock', gesture='bite', size=1.1, box=(.7, 2.6), traits=['invisible_far'],
    text='It is only there once a second. Hit on the tick.',
    body=[P('body', (0, 20, 0), [B((-2, 0, -1.5), (4, 13, 3), INK, 'cloth'), B((-2.5, 11, -2), (5, 2, 4), BRASS, 'metal')], role='body'),
          P('head', (0, 38, 0), disc_face(5) + [B((-.5, 0, -1.6), (1, 4, 1), INK), B((-3, -.5, -1.6), (3, 1, 1), INK)], role='head'),
          leg('leg_l', 1.5, 0, 20, 1.6, INK), leg('leg_r', -1.5, 0, 20, 1.6, INK),
          P('arm_r', (-3, 32, 0), [B((-1, -30, -1), (2, 30, 2), BRASS, 'metal'), B((-2.5, -34, -.5), (5, 5, 1), RED, 'metal')], role='arm', rot=(-25, 0, -12)),
          P('arm_l', (3, 32, 0), [B((-1, -9, -1), (2, 9, 2), INK)], role='arm')],
    attacks=[atk('blink', windup=18, cooldown=50, range=14, tell='TICK', behind=False), atk('melee', windup=16, cooldown=34, range=3.6, arc=70, tell='TOCK'), atk('lines', windup=26, cooldown=130, range=12, count=1, length=12, width=2, power=1.3, tell='SIXTY!')],
    drops=[('clock_spring', 0, 2, .7), ('afterbrass', 0, 1, .4)])
mob('rope_adder', 'Rope Adder', hits=3, speed=.9, move='walk', voice='cloth', gesture='grab', box=(1.0, .8), traits=['ambush', 'back_weak'],
    text='It hangs between two posts like any other rope. Do not step over it. Unhook one end.',
    body=[P('body', (0, 6, 0), [B((-1.5, -2, -5), (3, 3, 10), ROPE, 'cloth')], role='body'),
          P('front', (0, 6, -5), [B((-1.5, -1, -8), (3, 3, 8), ROPE, 'cloth')], role='sway', rot=(20, 0, 0)), P('head', (0, 8, -13), [B((-2, 0, -3), (4, 3, 4), BRASS, 'metal'), B((-2, -2, -5), (4, 2, 2), BRASS, 'metal'), B((-1.7, 2, -3.2), (1, 1, 1), RED, glow=True), B((.7, 2, -3.2), (1, 1, 1), RED, glow=True)], parent='front', role='head'),
          P('back', (0, 6, 5), [B((-1.5, -1, 0), (3, 3, 8), ROPE, 'cloth')], role='tail', rot=(-20, 0, 0)), P('hook', (0, 6, 13), [B((-1, 0, 0), (2, 2, 4), BRASS, 'metal'), B((-1, 2, 2), (2, 3, 2), BRASS, 'metal')], parent='back')],
    attacks=[atk('grab', windup=20, cooldown=90, range=4, ticks=35, tell='MIND THE ROPE'), atk('melee', windup=16, cooldown=40, range=2.6)],
    drops=[('red_cord', 1, 2, .8)])
mob('early_bird', 'Early Bird', hits=4, speed=1.1, move='fly', voice='bird', gesture='bite', size=1.2, box=(.9, 2.2),
    text='The red mark is where it will land. Stand beside it and swing.',
    body=[P('body', (0, 20, 0), [B((-4, 0, -6), (8, 7, 13), '#f2efe6', 'feathers'), B((-3, 2, 7), (6, 4, 4), INK, 'feathers')], role='body'),
          P('neck', (0, 26, -5), [B((-1.5, 0, -1.5), (3, 11, 3), '#f2efe6', 'feathers')], role='sway', rot=(12, 0, 0)), P('head', (0, 37, -5), [B((-2.5, 0, -3), (5, 5, 5), '#f2efe6', 'feathers'), B((-1, 1, -15), (2, 2, 12), RED), B((-2.7, 3, -2), (.4, 1, 1), INK), B((2.3, 3, -2), (.4, 1, 1), INK)], parent='neck', role='head'),
          leg('leg_l', 2, 1, 20, 1.2, RED), leg('leg_r', -2, 1, 20, 1.2, RED),
          P('wing_l', (4, 26, 0), [B((0, -1, -5), (15, 1.5, 9), '#f2efe6', 'feathers'), B((11, -1.1, -4), (7, 1.5, 8), INK, 'feathers')], role='wing'), P('wing_r', (-4, 26, 0), [B((-15, -1, -5), (15, 1.5, 9), '#f2efe6', 'feathers'), B((-18, -1.1, -4), (7, 1.5, 8), INK, 'feathers')], role='wing')],
    attacks=[atk('leap', windup=30, cooldown=80, range=18, radius=3, power=1.3, tell='HERE. SOON.', color=RED), atk('melee', windup=15, cooldown=45, range=3)],
    drops=[('red_quill', 0, 2, .7), ('feather', 0, 2, .5)])
CRATE_LEGS = [P(f'leg_{s}{i}', (x * 6, 6, z), [B((-1 if x > 0 else -6, -1, -1), (7, 2, 2), INK), B((5 if x > 0 else -7, -6, -1), (2, 6, 2), INK)], role='leg') for s, x in (('l', 1), ('r', -1)) for i, z in enumerate((-5, -2, 2, 5))]
mob('not_yet', 'Not Yet', hits=5, speed=1.3, voice='wood', gesture='bite', size=1.1, box=(1.0, 1.3), traits=['only_moves_unseen', 'knock'],
    text='A shut crate while you look at it. Walk away backwards, turn, strike.',
    body=[P('body', (0, 5, 0), [B((-8, 0, -8), (16, 11, 16), CRATE, 'wood'), B((-8.5, 0, -8.5), (2, 11, 2), CRATE2, 'wood'), B((6.5, 0, -8.5), (2, 11, 2), CRATE2, 'wood'), B((-4, 7, -7.9), (3, 2, .5), '#fff2a0', glow=True), B((1, 7, -7.9), (3, 2, .5), '#fff2a0', glow=True)], role='body'),
          P('lid', (0, 16, 8), [B((-8.5, 0, -16.5), (17, 3, 17), CRATE2, 'wood'), B((-3, 3, -11), (6, .5, 5), LABEL, 'letters')], role='jaw')] + CRATE_LEGS,
    attacks=[atk('leap', windup=18, cooldown=60, range=8, radius=2.5, tell='NOW!'), atk('melee', windup=15, cooldown=30, range=2.6)],
    drops=[('afterbrass', 1, 2, .8), ('packing_straw', 0, 2, .6)])
mob('latecomer', 'Latecomer', hits=5, speed=.9, voice='person', traits=['shoves'], box=(.7, 1.95),
    text='It repeats yesterday\'s walk and hits whatever stands in it. Learn the walk. It never changes.',
    body=person('#b9b9b5', '#8c8c89', GREY2, '#6a6a68', style='coat', hair_style='short', extra=[P('umbrella', (-6, 20, -2), [B((-.5, -10, -.5), (1, 26, 1), INK), B((-8, 15, -8), (16, 2, 16), '#55555c', 'cloth'), B((-5, 17, -5), (10, 2, 10), '#55555c', 'cloth')], role='sway')]),
    attacks=[atk('charge', windup=24, cooldown=80, range=12, speed=1.0, length=12, tell='EXCUSE ME'), atk('melee', windup=18, cooldown=40, range=3, arc=140, tell='TUT')],
    drops=[('ticket_stub', 1, 1, .7), ('unsent_warnings', 1, 1, .03)])
mob('label_moth', 'Label Moth', hits=2, hurts='light', speed=1.2, move='fly', voice='paper', size=.8, box=(.6, .5), traits=['flees_light'],
    text='Reads every label twice. One swing is enough, and a lamp draws it off.',
    body=[P('body', (0, 6, 0), [B((-1, 0, -4), (2, 2, 8), '#6b5238', 'fur'), B((-.8, .5, -4.6), (.6, .6, .6), INK), B((.2, .5, -4.6), (.6, .6, .6), INK)], role='body'),
          P('wing_l', (1, 7, 0), [B((0, 0, -5), (10, .6, 7), LABEL, 'letters'), B((0, 0, 2), (7, .6, 5), '#e3ddcd', 'letters')], role='wing'), P('wing_r', (-1, 7, 0), [B((-10, 0, -5), (10, .6, 7), LABEL, 'letters'), B((-7, 0, 2), (7, .6, 5), '#e3ddcd', 'letters')], role='wing')],
    attacks=[atk('melee', windup=14, cooldown=50, range=2)], drops=[('paper_dust', 1, 1, .8)])
def ghost(tag, x, c): return [P(f'body{tag}', (x, 10, 0), [B((-3, 0, -2), (6, 9, 4), c, 'chalk')], role='sway'), P(f'head{tag}', (x, 19, 0), [B((-3, 0, -3), (6, 6, 6), c, 'chalk'), B((-1.8, 2.6, -3.3), (1.2, 1.2, .5), LABEL, glow=True), B((.6, 2.6, -3.3), (1.2, 1.2, .5), LABEL, glow=True)], role='head'),
                              leg(f'leg_l{tag}', x + 1.6, 0, 10, 2, c, 'chalk'), leg(f'leg_r{tag}', x - 1.6, 0, 10, 2, c, 'chalk')]
mob('misprint', 'Misprint', hits=4, speed=1.1, voice='paper', box=(1.1, 1.6), traits=['reforms', 'blanks'], text='The same thing twice, a hand\'s width apart. Neither lines up with where it is going to be.',
    body=ghost('_a', -4.5, RED) + ghost('_b', 4.5, BLUE),
    attacks=[atk('blink', windup=16, cooldown=90, range=12, tell='SORRY, HERE'), atk('melee', windup=15, cooldown=35, range=2.8), atk('cone', windup=26, cooldown=140, range=7, angle=50, tell='BLOT', color=BLUE)], drops=[('double_ink', 0, 1, .7), ('paper_dust', 0, 1, .5)])
mob('fire_drill', 'Fire Drill', hits=3, hurts='light', speed=1.35, move='hop', voice='bell', box=(.8, 1.3), traits=['flees'], text='It rings, it runs and it shoves. Nobody comes to see any more.',
    body=[P('body', (0, 6, 0), [B((-6, 3, -6), (12, 8, 12), RED, 'metal'), B((-7, 0, -7), (14, 3, 14), RED, 'metal'), B((-4, 11, -4), (8, 2, 8), RED, 'metal'), B((-3.5, 5, -6.4), (2, 2, .5), LABEL, glow=True), B((1.5, 5, -6.4), (2, 2, .5), LABEL, glow=True)], role='body'),
          P('clapper', (0, 8, 0), [B((-1, -5, -1), (2, 5, 2), BRASS2, 'metal'), B((-2, -7, -2), (4, 3, 4), BRASS, 'metal')], role='sway'), leg('leg_l', 3, 0, 6, 2, INK), leg('leg_r', -3, 0, 6, 2, INK)],
    attacks=[atk('push', windup=20, cooldown=80, range=4, radius=4, tell='OUT OUT OUT')], drops=[('afterbrass', 0, 1, .5), ('redstone', 0, 2, .5)])

mob('house_cat', 'House Cat', hits=3, mood='shy', voice='cat', size=.6, body=quad('#6e6a66', '#e8e4da', length=11, height=6, leg=6, head='dog', tail='long', pattern='stripes'), text='Already in every room you enter.')
mob('floor_snail', 'Floor Snail', hits=3, mood='calm', move='climb', speed=.25, voice='slime', box=(.8, .8), text='Polishes. The floor behind it is quick to walk on.', traits=['steals'],
    body=[P('foot', (0, 0, 0), [B((-3, 0, -8), (6, 3, 16), '#cdbb95', 'skin')], role='body'), P('shell', (0, 3, 1), [B((-2.5, 0, -5), (5, 10, 10), BRASS, 'metal'), B((-3, 2.5, -2.5), (6, 5, 5), '#d6b46e', 'metal')], role='bob'), P('eyes', (0, 3, -7), [B((-2, 0, -1), (1, 5, 1), '#cdbb95'), B((1, 0, -1), (1, 5, 1), '#cdbb95')], role='sway')])
mob('tick', 'Tick', hits=2, mood='shy', voice='clock', size=.6, body=bug(BRASS, INK), text='A beetle. Put it near a stopped clock and the clock runs.')
mob('picture_dog', 'Dog, One of One', hits=4, mood='neutral', voice='dog', box=(.9, .9), traits=['follows_player'], text='From a painting. Good from the front, hardly there from the side.',
    body=[P('body', (0, 7, 0), [B((-1, 0, -7), (2, 6, 14), '#b06a3a', 'paper')], role='body'), P('head', (0, 11, -7), [B((-1, 0, -6), (2, 6, 7), '#b06a3a', 'paper'), B((-1.1, 3, -3), (2.2, 1, 1), INK), B((-1.1, 1, -7), (2.2, 2, 1.5), INK)], role='head'), leg('leg_l1', .1, -5, 7, 1.8, '#8a4f28', 'paper'), leg('leg_r1', -.1, 5, 7, 1.8, '#8a4f28', 'paper'), P('tail', (0, 12, 7), [B((-.8, 0, 0), (1.6, 2, 7), '#b06a3a', 'paper')], role='tail', rot=(30, 0, 0))],
    attacks=[atk('melee', windup=14, cooldown=40)])
GREYMAN = lambda c: person(c, '#8a8f92', '#9aa0a3', '#7f8588', style='coat', hair_style='short')
mob('echo', 'You, Just Now', hits=20, mood='calm', voice='', body=GREYMAN('#b7bcbe'), text='Your last ten seconds.')
mob('yourself', 'You, Ten Seconds Ago', hits=14, speed=1.15, voice='person', body=GREYMAN('#aab4b8'), text='Everything you know, slightly late.', traits=['back_weak'],
    attacks=[atk('melee', windup=14, cooldown=26, range=3), atk('leap', windup=20, cooldown=90, range=9, radius=2.5, tell='I KNOW THIS ONE'), atk('blink', windup=16, cooldown=110, range=12)], drops=[('ticket_stub', 1, 1, 1)])
mob('yourself_older', 'You, Thirty Seconds Ago', hits=26, hurts='heavy', speed=1.2, voice='person', size=1.05, body=GREYMAN('#8f9ba0'), text='It has had longer to think about it.', traits=['guards'],
    attacks=[atk('melee', windup=14, cooldown=22, range=3.2, arc=120), atk('charge', windup=22, cooldown=80, range=12, tell='AGAIN'), atk('blink', windup=14, cooldown=90, range=14), atk('slam', windup=28, cooldown=140, range=5, radius=5, tell='AND AGAIN')], drops=[('punched_ticket', 1, 1, 1)])
mob('tea_guest', 'Very Happy Guest', hits=4, hurts='light', speed=.8, voice='person', body=person('#e8c4a0', '#7a4a2c', '#b7a3cf', '#8db56a', style='dress', hair_style='bun'), text='"Do sit down." They all say it.',
    attacks=[atk('grab', windup=22, cooldown=80, range=3, ticks=30, tell='DO SIT DOWN')], drops=[('late_thyme', 0, 1, .3)])

LAMP = '#fff0b8'
miniboss('light_man', 'The Light Man', tip='His beam slows whoever it touches, so walk round behind him. At half health the big lamp sweeps the gallery: jump over the light.', title='He has never missed a ship. There are no ships', arena=22, hits=42, speed=.85, size=1.4, voice='metal', box=(1.2, 3.6), traits=['immune:fire'],
         body=person('#d9d2c2', INK, '#23425a', '#1b2f40', style='coat', hair_style='bald', extra=[P('lantern', (0, 25, 0), [B((-6, 0, -6), (12, 2, 12), INK, 'metal'), B((-5, 2, -5), (10, 9, 10), LAMP, 'glass', glow=True), B((-6, 11, -6), (12, 2, 12), INK, 'metal'), B((-3, 13, -3), (6, 3, 6), INK, 'metal')], role='head')]),
         phases=[phase(1.0, [atk('beam', windup=30, cooldown=140, range=20, length=20, sweep=90, ticks=60, tell='STAND CLEAR', color=LAMP, effect='slowness:3:4'), atk('shoot', windup=18, cooldown=50, range=18, look='lantern', count=3, spread=24, speed=.8, arc=True), atk('melee', windup=18, cooldown=36, range=4)]),
                 phase(.5, [atk('beam', windup=26, cooldown=120, range=22, length=22, sweep=200, ticks=80, tell='ALL ROUND', color=LAMP, effect='slowness:3:4'), atk('shoot', windup=16, cooldown=44, range=18, look='lantern', count=5, spread=40, speed=.8, arc=True), atk('leap', windup=24, cooldown=100, range=12, radius=4, tell='AHOY')], say='There. Did you see a sail?')],
         start='You are standing in the light.', end='Then it was only the sea going out.', drops=[('afterbrass', 3, 6, 1), ('punched_ticket', 1, 1, 1), ('opera_glasses', 1, 1, .25)], first=[('stopped_minute', 1)],
     music='miniboss', encore=[atk('lines', windup=28, cooldown=120, range=20, count=8, length=18, width=1.6, tell='ALL ROUND', color='#fff0b8')])
miniboss('quarter_to', 'Quarter To', tip='Fight inside the golden quarter of the floor dial: there you are fast and it is slow. Hit it from behind, its front is armoured.', title='It is later than it was', arena=13, hits=48, speed=.8, size=1.5, voice='clock', box=(2.4, 4.0), traits=['front_armour'],
         body=[P('case', (0, 14, 0), [B((-9, 0, -6), (18, 26, 12), '#5b3d22', 'wood'), B((-11, 24, -7), (22, 4, 14), '#6b4a2c', 'wood'), B((-6, 28, -5), (12, 4, 10), '#6b4a2c', 'wood')], role='body'),
               P('face', (0, 32, -7), disc_face(8) + [B((-.7, 0, -2), (1.4, 6, 1), INK)], parent=None), P('hand', (0, 32, -8.5), [B((-.7, 0, -.6), (1.4, 8, 1), RED)], role='spin'),
               P('pendulum', (0, 24, -6.5), [B((-.7, -14, -.5), (1.4, 14, 1), BRASS, 'metal'), B((-3, -18, -1), (6, 6, 2), BRASS, 'metal', glow=True)], role='sway'),
               P('arm_l', (10, 34, 0), [B((0, -22, -2), (4, 22, 4), BRASS, 'metal'), B((-2, -28, -4), (8, 7, 8), BRASS2, 'metal')], role='arm'), P('arm_r', (-10, 34, 0), [B((-4, -22, -2), (4, 22, 4), BRASS, 'metal'), B((-6, -28, -4), (8, 7, 8), BRASS2, 'metal')], role='arm'),
               leg('leg_l1', 7, -4, 14, 3, BRASS2, 'metal'), leg('leg_r1', -7, -4, 14, 3, BRASS2, 'metal'), leg('leg_l2', 7, 4, 14, 3, BRASS2, 'metal'), leg('leg_r2', -7, 4, 14, 3, BRASS2, 'metal')],
         phases=[phase(1.0, [atk('slam', windup=34, cooldown=90, range=6, radius=6, tell='BONG', rings=1), atk('melee', windup=24, cooldown=50, range=4.5, arc=140)]),
                 phase(.75, [atk('slam', windup=30, cooldown=76, range=7, radius=7, tell='QUARTER PAST', rings=1), atk('melee', windup=20, cooldown=40, range=4.5, arc=140)], say='Quarter past.'),
                 phase(.5, [atk('slam', windup=28, cooldown=66, range=8, radius=8, tell='HALF PAST', rings=2), atk('charge', windup=24, cooldown=90, range=14, speed=1.3, length=14), atk('melee', windup=18, cooldown=32, range=4.5, arc=140)], traits=['stuck_after_charge'], say='Half past.'),
                 phase(.25, [atk('slam', windup=26, cooldown=56, range=9, radius=9, tell='QUARTER TO', rings=3), atk('charge', windup=20, cooldown=70, range=14, speed=1.5, length=16), atk('melee', windup=15, cooldown=24, range=4.5, arc=140)], traits=['stuck_after_charge'], say='Quarter to. Quarter to. Quarter to.')],
         start='You are early.', end='Is that the time?', drops=[('later_than_it_was', 1, 1, .12), ('clock_spring', 4, 8, 1), ('stopped_minute', 1, 1, .5), ('cloakroom_stub', 1, 1, .25)], first=[('later_than_it_was', 1), ('stopped_minute', 1)],
     music='miniboss', encore=[atk('lines', windup=28, cooldown=120, range=20, count=12, length=20, width=1.4, tell='TWELVE', color=BRASS), atk('push', windup=26, cooldown=160, range=9, radius=9, tell='DONG', color=BRASS)])
STEEL = '#8f979c'
miniboss('exhibit_88', 'Exhibit 88', tip='It blocks from the front, so get behind it. Below 60 percent the big seated knights drop their swords: leave the red lines on the floor.', title='Fights with whatever beat its last visitor', arena=28, hits=44, speed=1.0, size=1.25, voice='metal', box=(1.0, 2.7), traits=['front_armour', 'guards'],
         body=person('#141416', '#141416', STEEL, '#6d757a', style='armour', hair_style='bald', extra=[P('helm', (0, 24, 0), [B((-5, 0, -5), (10, 10, 10), STEEL, 'metal'), B((-4, 4, -5.4), (8, 2, .6), '#141416'), B((-1, 10, -4), (2, 4, 9), ROPE, 'feathers')], role='head'),
                                                                                                                P('tag', (5, 18, -4), [B((0, -5, 0), (4, 5, .5), LABEL, 'letters')], role='sway')]),
         phases=[phase(1.0, [atk('melee', windup=20, cooldown=34, range=3.6, arc=120, tell='SWORD'), atk('charge', windup=24, cooldown=90, range=12, tell='LANCE'), atk('guard', windup=10, cooldown=140, range=8, ticks=40)]),
                 phase(.6, [atk('shoot', windup=20, cooldown=46, range=18, look='arrow', count=3, spread=14, tell='BOW'), atk('blink', windup=16, cooldown=90, range=16), atk('melee', windup=16, cooldown=30, range=3.4, tell='DAGGERS')], say='It puts one weapon back on the wall and takes down another.'),
                 phase(.3, [atk('slam', windup=30, cooldown=70, range=6, radius=6, rings=2, tell='HAMMER'), atk('lines', windup=26, cooldown=80, range=16, count=5, length=16, tell='STAFF'), atk('melee', windup=16, cooldown=28, range=3.6)], say='It has remembered another visitor.')],
         start='The visor closes by itself.', end='Inside there is a visitor\'s ticket. It is yours, from tomorrow.', drops=[('afterbrass', 3, 6, 1), ('eighty_eighth_helm', 1, 1, .5), ('white_gloves', 1, 1, .25)],
     music='miniboss', encore=[atk('rain', windup=24, cooldown=120, range=16, count=14, radius=11, tell='ALL OF THEM', color=RED)])
miniboss('crate_ninety', 'Crate Ninety', tip='Step out of the circle when it says THUMP. Later the ground tips: the red arrows show where you will slide. Sneak to slide less.', title='As big as a barn, and not decided', arena=13, hits=52, speed=.8, size=3.0, voice='wood', box=(3.4, 3.9), traits=['knock'],
         body=[P('body', (0, 5, 0), [B((-8, 0, -8), (16, 11, 16), CRATE, 'wood'), B((-8.5, 0, -8.5), (2, 11, 2), CRATE2, 'wood'), B((6.5, 0, -8.5), (2, 11, 2), CRATE2, 'wood'), B((-4, 4, -8.2), (8, 4, .5), LABEL, 'letters')], role='body'),
               P('lid', (0, 16, 8), [B((-8.5, 0, -16.5), (17, 2, 17), CRATE2, 'wood')], role='jaw'), P('light', (0, 14, 0), [B((-7, 0, -7), (14, 2.5, 14), '#fff7d8', glow=True)])] + CRATE_LEGS,
         phases=[phase(1.0, [atk('leap', windup=34, cooldown=100, range=16, radius=5, tell='THUMP'), atk('summon', windup=30, cooldown=240, range=20, mob='not_yet', count=1, tell='SPECIAL DELIVERY')]),
                 phase(.6, [atk('leap', windup=30, cooldown=90, range=16, radius=6, tell='THUMP'), atk('summon', windup=30, cooldown=240, range=20, mob='second_hand', count=1, tell='SPECIAL DELIVERY'), atk('pull', windup=30, cooldown=120, range=12, radius=12, tell='GET IN')], say='The lid opens. It is not what the label says.'),
                 phase(.3, [atk('leap', windup=26, cooldown=70, range=16, radius=6, tell='THUMP'), atk('summon', windup=30, cooldown=260, range=20, mob='early_bird', count=1, tell='SPECIAL DELIVERY'), atk('rain', windup=30, cooldown=110, range=18, count=10, radius=10, look='packing_crate', tell='THIS WAY UP')], say='It opens again.')],
         start='Somebody knocks from the inside.', end='Contents: one receipt, signed by nobody yet.', drops=[('afterbrass', 4, 9, 1), ('punched_ticket', 1, 2, 1), ('visitors_pin', 1, 1, .3)],
     music='miniboss', encore=[atk('rain', windup=26, cooldown=120, range=18, count=16, radius=13, look='packing_crate', tell='DELIVERIES', color=STRAW)])
# The Attendant: tall, narrow, green, a brass nought for a face, a skirt of posts and rope.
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
TOUCH = atk('melee', windup=22, cooldown=44, range=4.5, arc=130, tell='PLEASE')
# Share of the usual damage, per phase. EASE in Museum.java holds the same numbers.
AP = (0.40, 0.25, 0.25)
def eased(k, attacks): return [{**a, 'power': round(a['power'] * k, 2)} for a in attacks]
boss('attendant', 'The Attendant', tip='At CLOSING TIME a clock hand turns on the floor. Jump over it, and stop it before it is round, or his wounds heal: right-click rope 1, sprint to rope 2, right-click that with the Day Ticket, and once more when your copy rings rope 1.', title='Everything where it belongs', body=ATTENDANT, hits=140, size=1.15, box=(1.5, 3.7), speed=.95, voice='metal', arena=24,
     phases=[phase(1.0, eased(AP[0], [TOUCH, atk('custom', hook='museum:step_back', windup=24, cooldown=170, range=40, tell='STEP BACK'), atk('custom', hook='museum:cordon', windup=20, cooldown=190, range=30, tell='DO NOT TOUCH'), atk('charge', windup=26, cooldown=110, range=16, tell='THIS WAY')])),
             phase(.65, eased(AP[1], [TOUCH, atk('custom', hook='museum:as_it_was', windup=30, cooldown=300, range=40, tell='AGAIN'), atk('lines', windup=32, cooldown=100, range=22, count=5, length=24, width=2, tell='RESTORED', color='#eef3f7'), atk('custom', hook='museum:cordon', windup=20, cooldown=200, range=30, tell='DO NOT TOUCH')]), say='As it was. If you please.'),
             phase(.3, eased(AP[2], [TOUCH, atk('custom', hook='museum:closing', windup=36, cooldown=200, range=40, tell='CLOSING TIME'), atk('custom', hook='museum:step_back', windup=24, cooldown=200, range=40, tell='STEP BACK'), atk('slam', windup=30, cooldown=110, range=7, radius=7, rings=2, tell='OUT')]), say='The museum closes in one minute. It has always closed in one minute.')],
     start='That was in its place.', end='And who will remember them now?', drops=[('do_not_touch', 1, 1, .12), ('stopped_minute', 1, 2, 1), ('afterbrass', 4, 8, 1)], first=[('do_not_touch', 1), ('stopped_minute', 4), ('punched_ticket', 1)],
     music='boss_museum', encore=[atk('rain', windup=30, cooldown=150, range=30, count=14, radius=14, power=.35, look='rope_barrier', tell='PLEASE FORM A LINE'), atk('lines', windup=30, cooldown=120, range=24, count=9, length=26, width=1.8, power=.35, tell='NO RE-ENTRY', color='#c8443c')])
# Alternate futures. Quotes of bosses from other worlds, harder, with one new rule each. No skill points.
CHAR, EMBER, HOT = '#2a1d18', '#f26a1b', '#ffc24a'
def collar(y, r, c=BRASS2): return [B((-r, y, -r), (2 * r, 2, 1.5), c, 'metal'), B((-r, y, r - 1.5), (2 * r, 2, 1.5), c, 'metal'), B((-r, y, -r), (1.5, 2, 2 * r), c, 'metal'), B((r - 1.5, y, -r), (1.5, 2, 2 * r), c, 'metal')]
DEVOURED = [P('body', (0, 18, 0), [B((-4, 0, -3), (8, 20, 6), CHAR, 'stone'), B((-3, 4, -3.5), (6, 2, 7), EMBER, glow=True), B((-3, 11, -3.5), (6, 2, 7), HOT, glow=True)] + collar(1, 7) + collar(8, 6) + collar(15, 7), role='body', rot=(14, 0, 0)),
            P('head', (0, 37, -5), [B((-4, 0, -4), (8, 9, 8), HOT, glow=True), B((-5.5, -1, -5.5), (11, 2, 11), BRASS2, 'metal'), B((-5.5, 8, -5.5), (11, 2, 11), BRASS2, 'metal'), B((-1.5, 3, -4.6), (3, 3, .6), CHAR)], role='head'), leg('leg_l', 3, 0, 18, 4, CHAR, 'stone'), leg('leg_r', -3, 0, 18, 4, CHAR, 'stone')] + \
           [P(n, (x, y, -2), [B((-1.2, -24, -1.2), (2.4, 24, 2.4), CHAR, 'stone'), B((-2, -27, -2), (4, 4, 4), EMBER, glow=True)], role='arm', rot=(-15, 0, z)) for n, x, y, z in (('arm_l', 6, 36, 12), ('arm_r', -6, 36, -12), ('arm_l2', 6, 30, 32), ('arm_r2', -6, 30, -32))] + \
           [P('crown', (0, 60, 0), [B((-6, -6, -6), (12, 12, 12), '#120c0a', 'stone'), B((-8, -8, 1), (16, 16, 1), HOT, glow=True)], role='bob')]
SWEEP = atk('beam', windup=32, cooldown=130, range=24, length=22, sweep=170, ticks=55, tell='LANTERN. JUMP', color=HOT, power=1.1)
COLLARS = atk('shoot', windup=20, cooldown=56, range=24, look='afterbrass', count=3, spread=30, speed=.9, homing=True, tell='COLLAR')
boss('sunkeeper_devoured', 'The Sunkeeper, Devoured', tip='The floor has four rings. A ring glows for a second before it burns: step into one that does not glow. Jump over her beam.', title='It was only hungry', body=DEVOURED, hits=210, hurts='brutal', size=1.6, box=(1.8, 5.2), speed=.85, voice='fire', arena=26, point=False, traits=['immune:fire'],
     phases=[phase(1.0, [SWEEP, COLLARS, atk('custom', hook='museum:rings_in', windup=40, cooldown=150, range=40, tell='THE FLOOR'), atk('melee', windup=22, cooldown=40, range=5.5, arc=140)]),
             phase(.6, [atk('custom', hook='museum:rings_out', windup=34, cooldown=140, range=40, tell='FEVER'), atk('lines', windup=28, cooldown=70, range=26, count=7, length=28, width=2, tell='SHUTTERS', color=HOT), COLLARS, atk('cone', windup=30, cooldown=110, range=14, angle=70, power=1.3, tell='DRAW-OFF', color=EMBER)], say='It has a temperature. Stand back from the cot.'),
             phase(.25, [atk('dark', windup=20, cooldown=260, range=40, ticks=120, tell='LAMP OUT'), atk('custom', hook='museum:rings_two', windup=36, cooldown=130, range=40, tell='BOTH OF THEM'), atk('blink', windup=20, cooldown=80, range=26), atk('melee', windup=18, cooldown=30, range=5.5, arc=160)], say='Six notes. Listen for the one that is missing.')],
     start='Keep your voice down. I know. Keep it down anyway.', end='It was only hungry.', drops=[('second_helping', 1, 1, .12), ('unspent_hour', 2, 3, 1)], first=[('second_helping', 1), ('unspent_hour', 4), ('eclipsed_sun', 1)],
     music='boss_museum', encore=[atk('rain', windup=26, cooldown=110, range=26, count=20, radius=18, tell='CRUMBS', color=EMBER), atk('push', windup=30, cooldown=170, range=14, radius=12, tell='HUNGRY', color=HOT)])
GOWN, BUTTER = '#6f5a8c', '#f3d98b'
HOST = person('#e6c9ac', '#d8d2c4', GOWN, '#d8d2c4', style='robe', hair_style='beard', age='old', extra=[
    P('crown', (0, 32, 0), [B((-4.5, 0, -4.5), (9, 2, 9), BUTTER, 'metal')] + [B((x, 2, z), (1, 5, 1), '#e8e8ec', 'metal') for x in (-4, -.5, 3) for z in (-4.5, 3.5)], role='bob'),
    P('pot', (-9, 20, -8), [B((-4, 0, -4), (8, 7, 8), '#e3a79b'), B((-1, 7, -1), (2, 2, 2), BUTTER, 'metal'), B((-1, 2, -9), (2, 2, 5), '#e3a79b'), B((-.5, 8, -6), (1, 6, 1), '#ffffff', glow=True)], role='bob')] +
    [P(f'glove{i}', (x, y, 3), [B((-2, -2, -1), (4, 5, 2), '#ffffff', 'cloth')], role='bob') for i, (x, y) in enumerate(((13, 30), (-13, 30), (16, 20), (-16, 20), (12, 11), (-12, 11)))])
SNUFF = atk('zone', windup=26, cooldown=90, range=24, radius=5, ticks=100, every=15, look='smoke', tell='SNUFF', effect='blindness:3', color=GOWN)
boss('long_afternoon', 'The Long Afternoon', tip='Leave the circle under you when he says DO SIT DOWN, or you are stuck. At TEA IS POURED, stand in one of the gaps he leaves free. Jump over the spoons.', title='King Osbert pours, and nobody ever leaves', body=HOST, hits=200, hurts='brutal', size=1.7, box=(1.4, 3.6), speed=.8, voice='person', arena=22, point=False,
     phases=[phase(1.0, [atk('melee', windup=26, cooldown=44, range=5.5, arc=180, tell='SWEEP'), SNUFF, atk('custom', hook='museum:be_seated', windup=30, cooldown=150, range=40, tell='DO SIT DOWN', color=BUTTER), atk('shoot', windup=20, cooldown=60, range=24, look='thyme_tea', count=4, spread=36, speed=.8, arc=True, tell='MILK?')]),
             phase(.6, [atk('summon', windup=30, cooldown=300, range=30, mob='tea_guest', count=1, tell='MORE CUPS'), atk('safe', windup=46, cooldown=200, range=40, gaps=3, radius=22, tell='TEA IS POURED', color='#e3a79b'), atk('custom', hook='museum:be_seated', windup=26, cooldown=130, range=40, tell='DO SIT DOWN', color=BUTTER), atk('melee', windup=22, cooldown=36, range=5.5, arc=180)], say='Everyone is here. Everyone is always here.'),
             phase(.25, [atk('blink', windup=18, cooldown=70, range=30), atk('safe', windup=40, cooldown=170, range=40, gaps=2, radius=22, tell='TEA IS POURED', color='#e3a79b'), atk('push', windup=26, cooldown=100, range=12, radius=12, tell='HUSH'), atk('melee', windup=18, cooldown=28, range=5.5, arc=180)], say='It is ten past four. It will be ten past four for as long as I say.')],
     start='You will stay for one cup. Everybody stays for one cup.', end='Is it evening? Good heavens. Is it evening?', drops=[('one_more_cup', 1, 1, .12), ('unspent_hour', 2, 3, 1)], first=[('one_more_cup', 1), ('unspent_hour', 4), ('good_teapot', 1)],
     music='boss_museum', encore=[atk('rain', windup=24, cooldown=110, range=24, count=18, radius=16, look='good_teapot', tell='MORE TEA', color='#f3d98b'), atk('safe', windup=70, cooldown=320, range=30, gaps=2, radius=18, tell='FIND A CHAIR', color='#f3d98b')])
YEL, IRON = '#e8c33b', '#5c6672'
BORROWER = [P('cabin', (0, 40, 0), [B((-9, 0, -9), (18, 14, 18), YEL, 'metal'), B((-10, 14, -10), (20, 3, 20), IRON, 'metal'), B((-7, 4, -9.5), (14, 7, 1), '#1b2430', 'glass'), B((-2, 5, -9.9), (4, 4, 1), '#fff2a0', glow=True), B((-3, 17, -3), (6, 5, 6), RED, glow=True)], role='body'), P('belly', (0, 40, 0), [B((-5, -5, -5), (10, 5, 10), IRON, 'metal'), B((-3, -8, -3), (6, 3, 6), YEL, 'metal')])]
for n, x, z in (('l1', 1, -1), ('r1', -1, -1), ('l2', 1, 1), ('r2', -1, 1)):
    BORROWER += [P(f'leg_{n}', (x * 9, 44, z * 9), [B((-1.5 if x > 0 else -16.5, -2, -1.5), (18, 4, 3), IRON, 'metal'), B((15 if x > 0 else -18, -38, -1.5), (3, 38, 3), IRON, 'metal')], role='leg', rot=(0, -45 * x * -z, 0)),
                 P(f'saw_{n}', (x * 25.5, 6, z * 9), [B((-1, -6, -6), (2, 12, 12), '#c9d0d6', 'metal'), B((-.8, -8, -3), (1.6, 16, 6), '#c9d0d6', 'metal'), B((-.8, -3, -8), (1.6, 6, 16), '#c9d0d6', 'metal')], parent=f'leg_{n}', role='spin')]
boss('full_moon', 'Full Moon', tip='Leave the yellow circle under you, or it throws you into the air. Stay off the white lines: that is where it cuts.', title='The Borrower, with the square of Firstmark', body=BORROWER, hits=220, hurts='brutal', size=1.6, box=(3.2, 5.6), speed=.8, voice='metal', arena=26, point=False,
     phases=[phase(1.0, [atk('lines', windup=36, cooldown=90, range=30, count=3, length=36, width=2, tell='CUT', color='#ffffff'), atk('custom', hook='museum:lift', windup=30, cooldown=170, range=40, tell='BORROWED', color=YEL), atk('slam', windup=32, cooldown=100, range=8, radius=8, rings=1, tell='STAMP')]),
             phase(.6, [atk('custom', hook='museum:lift', windup=28, cooldown=140, range=40, tell='BORROWED', color=YEL), atk('pull', windup=34, cooldown=140, range=18, radius=18, tell='LIGHTER THAN IT LOOKS', color=YEL), atk('rain', windup=30, cooldown=110, range=24, count=12, radius=16, look='cobblestone', tell='SQUARE THROW'), atk('slam', windup=28, cooldown=90, range=8, radius=8, rings=2, tell='STAMP')], say='Everybody has agreed. Everybody gets a piece.'),
             phase(.25, [atk('lines', windup=30, cooldown=70, range=30, count=7, length=36, width=2, tell='FILE UNDER F', color='#ffffff'), atk('beam', windup=34, cooldown=150, range=26, length=26, sweep=360, ticks=90, tell='SIREN. JUMP', color=RED), atk('custom', hook='museum:lift', windup=24, cooldown=120, range=40, tell='BORROWED', color=YEL), atk('charge', windup=26, cooldown=90, range=18, speed=1.4, length=18)], say='Next slip. Next slip. Next slip.')],
     start='Lender not at home. Cutting.', end='No further slips. Thank you for your patience.', drops=[('one_valley', 1, 1, .12), ('unspent_hour', 2, 3, 1)], first=[('one_valley', 1), ('unspent_hour', 4), ('valley_slip', 1)],
     music='boss_museum', encore=[atk('rain', windup=26, cooldown=110, range=26, count=20, radius=18, tell='DEPOSIT', color='#e8c33b'), atk('safe', windup=70, cooldown=320, range=32, gaps=2, radius=20, tell='SIGN BELOW', color='#e8c33b')])
# --- world ------------------------------------------------------------------------------------------------------------
SKY = dict(day=True, time=11300, clouds=True)
W = world('museum', 'The Museum of Tomorrow', act=0, subtitle='Always a quarter to closing', tint=BRASS, arrival='rotunda',
          gen=gen('hills', base=70, amp=7, rough=.25, scale=150, stone='calcite', deep='stone', edge=1150),
          sky=sky(fog='#ead9b8', sky='#a9c6cf', fog_near=120, fog_far=420, **SKY),
          gauge=gauge('ticket', 'Day Ticket', low=0, high=10, start=10, colors=(GREY, BRASS, ROPE), text=('Punched', '', 'Again')),
          zones=[
              zone('fog', 'The Fog', ring(700, 4000), 'blank_paper', 'construction_line', amp=5, grass='#e6e6e0', particles='white_ash',
                   scatter=[sc('paper_tree', .55, 3), sc('chalk_house', .1), sc('chalk_leaves', .3, 3), sc('paper_arch', .12), sc('crates_small', .08)],
                   spawns=[sp('misprint', 10, (1, 3)), sp('second_hand', 6, (1, 2)), sp('not_yet', 6, (1, 2)), sp('label_moth', 6, (2, 4))]),
              zone('lawns', 'The Lawns', ring(0, 235), 'clipped_lawn', 'flowerbed_soil', amp=2, scatter=[sc('topiary_ball', .3, 2), sc('topiary_peacock', .08), sc('statue', .12), sc('bench', .16), sc('late_thyme_plant', .35, 5), sc('tulips', .22), sc('clock_post', .1), sc('oxeye_daisy', .3, 4)],
                   spawns=[sp('house_cat', 6, (1, 1)), sp('floor_snail', 4, (1, 2)), sp('tick', 5, (1, 3)), sp('picture_dog', 3, (1, 1)), sp('label_moth', 5, (1, 3)), sp('latecomer', 4, (1, 1))]),
              zone('dry_sea', 'The Dry Sea', sector(235, 305), 'dry_sand', 'sandstone', amp=9, grass='#9aa564', scatter=[sc('standing_kelp', .8, 14), sc('rowing_boat', .14), sc('coral_stand', .35, 2), sc('anchor', .08), sc('dead_brain_coral_fan', .4, 5), sc('sea_pickle', .3, 3), sc('shell_rock', .25)],
                   spawns=[sp('early_bird', 9, (1, 2)), sp('rope_adder', 7, (1, 3)), sp('second_hand', 5, (1, 2)), sp('floor_snail', 4, (1, 3))]),
              zone('winter', 'The Winter That Will Not Come', sector(10, 70), 'snow_block', 'flowerbed_soil', amp=11, grass='#b9c9c0', particles='snowflake', scatter=[sc('snow_pear', .5, 3), sc('snow', .9, 40), sc('frozen_statue', .12), sc('ice_block', .2), sc('bench', .1), sc('sweet_berry_bush', .3, 3)],
                   spawns=[sp('latecomer', 9, (1, 3)), sp('second_hand', 8, (1, 2)), sp('misprint', 5, (1, 2)), sp('fire_drill', 4, (1, 1)), sp('house_cat', 2, (1, 1))]),
              zone('yards', 'The Packing Yards', sector(70, 115), 'packing_straw', 'coarse_dirt', amp=5, scatter=[sc('crates_small', .6, 2), sc('crates_tall', .2), sc('hay_block', .3, 3), sc('barrel', .25, 2), sc('statue', .15), sc('dead_bush', .4, 5)],
                   spawns=[sp('not_yet', 10, (1, 3)), sp('label_moth', 7, (2, 4)), sp('rope_adder', 6, (1, 2)), sp('fire_drill', 4, (1, 1)), sp('tick', 4, (1, 3))]),
              zone('borders', 'The Late Borders', None, 'grass_block', 'flowerbed_soil', amp=10, grass='#a89a4e', scatter=[sc('winter_pear_tree', .5, 2), sc('late_thyme_plant', .6, 12), sc('topiary_ball', .14), sc('statue', .08), sc('short_grass', .9, 24), sc('fern', .4, 6), sc('shell_rock', .15), sc('tulips', .15)],
                   spawns=[sp('latecomer', 7, (1, 2)), sp('early_bird', 7, (1, 2)), sp('rope_adder', 6, (1, 2)), sp('fire_drill', 4, (1, 1)), sp('label_moth', 6, (2, 3)), sp('picture_dog', 3, (1, 1)), sp('house_cat', 3, (1, 1))])])

from museum_builds import *  # noqa: E402
from museum_people import *  # noqa: E402
