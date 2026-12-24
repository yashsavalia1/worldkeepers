"""The Last Migration: land, blocks, gear, creatures. Buildings and people are in the two other files."""
from wk import *
import math

OCHRE, RED, DUSK, SLATE, LAMP, BONE = '#b98b4e', '#a8442f', '#7c8a4a', '#4a5a6a', '#f2c14e', '#ede6d3'
HIDE, HIDE2, HIDE3 = '#8f7a62', '#75624d', '#b5a286'
WOOD, WOOD2, STRAP = '#8a6a42', '#64492c', '#5a3b28'

# --- land -------------------------------------------------------------------------------------------------------------
AMB = dict(grass='#8f9a58', water='#6f97a8')
world('last_migration', 'The Last Migration', act=1, subtitle='Keep walking. Keep your place. Never look back.',
      gen=gen('hills', base=76, amp=14, rough=.35, scale=170, fluid='water', level=62, stone='road_slate', deep='road_slate'),
      sky=sky(time=12150, fog='#e6b98a', sky='#93a3bf', light=.16, clouds=True),
      gauge=gauge('stride', 'Stride', 0, 100, 0, colors=('#6a7a8a', '#b98b4e', '#f2c14e'), text=('Standing', 'Walking', 'Striding')),
      arrival='bide', tint=OCHRE,
      zones=[
          zone('heath', 'The Heath', ring(0, 175), 'heath_turf', 'coarse_dirt', amp=2, base=76, grass='#8a917a', particles='white_ash',
               scatter=[sc('heath_tuft', .9, 5), sc('blank_signpost', .035), sc('chalk_room', .05), sc('white_puddle', .08), sc('sunk_doorstep', .05), sc('name_cairn', .03)],
               spawns=[sp('detour', 3, (1, 1)), sp('hearthbird', 2, (1, 2))]),
          zone('ford_country', 'Ford Country', sector(9, 81), 'dusk_grass', 'dirt', amp=9, base=66, **AMB,
               scatter=[sc('lantern_reed', .9, 8), sc('bent_willow', .5), sc('short_grass', 1, 14), sc('sorrel', .5, 4), sc('split_rock', .25), sc('reed_bank', .3), sc('wheel_wreck', .06), sc('boot_tree', .04), sc('lantern_pole', .05)],
               spawns=[sp('burr', 10, (2, 4)), sp('trunk_crab', 6, (1, 2)), sp('shortcut', 3, (1, 1)), sp('dawdle', 5, (1, 2)), sp('amble', 2, (1, 2)), sp('hearthbird', 3, (2, 4))]),
          zone('dry_shelf', 'The Dry Shelf', sector(81, 153), 'shelf_earth', 'shelf_earth', stone='shelf_rock', amp=7, base=95, grass='#b7a25a',
               scatter=[sc('shelf_pine', .35), sc('dead_bush', .8, 3), sc('road_thistle', .6, 4), sc('shelf_barley', .35, 10), sc('shelf_table', .2), sc('rib_arch', .06), sc('name_cairn', .08), sc('wheel_wreck', .06), sc('line_kite', .04), sc('dust_dune', .25), sc('best_seat', .02)],
               spawns=[sp('gleaner', 10, (2, 3)), sp('kite_thief', 5, (1, 3)), sp('hurrybeast', 5, (4, 6)), sp('strap_cutter', 4, (1, 3)), sp('treadworm', 7, (1, 2)), sp('detour', 3, (1, 1)), sp('amble', 3, (1, 3)), sp('bellwether', 3, (1, 1)), sp('dawdle', 2)]),
          zone('long_grass', 'The Long Grass', sector(153, 225), 'dusk_grass', 'dirt', amp=10, base=72, grass='#a3a24c', water='#6f97a8',
               scatter=[sc('hat_high_grass', 1, 70), sc('road_thistle', .7, 5), sc('leaning_tree', .28), sc('kneeroot', .4, 3), sc('split_rock', .12), sc('lantern_pole', .06), sc('rib_arch', .04), sc('line_kite', .05), sc('boot_tree', .03), sc('best_seat', .03)],
               spawns=[sp('heeler', 10, (2, 4)), sp('shortcut', 5, (1, 1)), sp('burr', 5, (2, 3)), sp('bellwether', 4, (1, 1)), sp('amble', 4, (2, 4)), sp('hurrybeast', 7, (4, 7)), sp('kite_thief', 3, (1, 2)), sp('dawdle', 3)]),
          zone('heel_country', 'Heel Country', sector(225, 297), 'dusk_grass', 'dirt', amp=13, base=80, grass='#7f8f5a', water='#54788c',
               scatter=[sc('slate_fang', .35), sc('leaning_tree', .25), sc('kneeroot', .5, 3), sc('short_grass', 1, 12), sc('split_rock', .3), sc('sorrel', .3, 3), sc('ladder_stump', .05), sc('lantern_pole', .06), sc('stair_to_nothing', .04), sc('goat_rest', .015)],
               spawns=[sp('empty_boots', 9, (1, 2)), sp('trunk_crab', 7, (1, 3)), sp('burr', 4, (2, 3)), sp('dawdle', 4), sp('hearthbird', 3, (2, 4)), sp('amble', 2)]),
          zone('shoulder', 'The Shoulder', None, 'dusk_grass', 'road_slate', amp=26, base=98, grass='#76855c',
               scatter=[sc('slate_fang', .6), sc('shelf_pine', .4), sc('name_cairn', .14), sc('kneeroot', .4, 3), sc('split_rock', .35), sc('heath_tuft', .8, 4), sc('wheel_wreck', .04), sc('stair_to_nothing', .035), sc('best_seat', .03)],
               spawns=[sp('gleaner', 7, (1, 3)), sp('strap_cutter', 5, (1, 3)), sp('empty_boots', 6, (1, 2)), sp('treadworm', 5, (1, 2)), sp('heeler', 4, (2, 3)), sp('bellwether', 4, (1, 1)), sp('amble', 2)]),
      ])

# --- blocks -----------------------------------------------------------------------------------------------------------
HEATH = ['#8a917a', '#767d69', '#9ba38b']
block('heath_turf', 'Heath Turf', 'grass', HEATH, hard=.6)
block('heath_lid', 'Heath Turf', 'grass', HEATH, hard=-1, drops=None, text='It sounds hollow. Everybody here says it does not.')
block('dusk_grass', 'Dusk Grass', 'grass', [DUSK, '#69773d', '#94a25c'], hard=.6)
block('shelf_earth', 'Shelf Earth', 'dirt', ['#c48d4a', '#b27b3d', '#d5a564'], hard=.6)
block('shelf_rock', 'Shelf Rock', 'stone', ['#b97f45', '#a26c38', '#cb975c'], shape='set')
block('road_earth', 'Packed Road', 'dirt', [OCHRE, '#a57a41', '#c99c60'], shape='set', hard=.7)
block('road_slab_stone', 'Road Stone', 'tiles', ['#cfc4ac', '#b9ad92', '#e0d6c0'], shape='set')
block('runner_stone', 'Runner Stone', 'stripes', ['#cfc4ac', RED, LAMP], step='gauge:+6', text='Step from one to the next without stopping.')
block('road_slate', 'Slate', 'stone', [SLATE, '#3d4b59', '#5c6d7e'], shape='set')
block('slate_shingle', 'Slate Shingle', 'roof_tiles', [SLATE, '#3a4754', '#62758a'], shape='set')
block('red_felt', 'Red Felt', 'cloth', [RED, '#923926', '#bd5843'], shape='set', hard=.8)
block('tread_felt', 'Treadwool Felt', 'cloth', ['#8f8c84', '#7b7871', '#a5a29a'], shape='set', hard=.8)
block('amble_hide', 'Amble Hide', 'moss', [HIDE, HIDE2, '#a28c72'], shape='set', hard=-1, sound='wool', drops=None, text='Warm. It moves, very slowly, up and down.')
block('amble_belly', 'Amble Belly', 'moss', [HIDE3, '#a08d72', '#c8b699'], hard=-1, sound='wool', drops=None)
block('amble_toe', 'Amble Toe', 'bone', [BONE, '#d6ccb2', '#f8f3e6'], shape='set', hard=-1, drops=None)
block('amble_eye', 'Amble Eye', 'crystal', ['#2a1c12', '#5a3b20', '#c98b2a'], hard=-1, drops=None, text='It has seen you. It does not mind.')
block('harness', 'Harness Strap', 'stripes', [STRAP, '#6e4a33', '#caa24c'], sound='wool')
block('rope_beam', 'Lashed Beam', 'log', [WOOD, WOOD2, '#c8b080'])
for _id, _n, _c in (('red', 'Red', ['#b0503a', '#96402d', '#c4664e']), ('blue', 'Blue', ['#50738a', '#406074', '#66899f']), ('green', 'Green', ['#6f8350', '#5d7042', '#849964']), ('ochre', 'Ochre', ['#d0a044', '#b58735', '#e0b765']), ('bone', 'White', [BONE, '#d5ccb4', '#f7f1e2'])):
    block(f'board_{_id}', f'{_n} Painted Board', 'planks', _c, shape='set')
block('bone_plaster', 'Pale Plaster', 'plaster', ['#e6ddc6', '#d3c9af', '#f2ebd9'], shape='set')
block('amber_lamp', 'Amber Lamp', 'lamp', [LAMP, '#ffe59a', '#c98b2a'], light=15, glow=True)
for _id, _n in (('amber_lamp_out', 'Cold Lamp'), ('window_lamp_a', 'Dark Window'), ('window_lamp_b', 'Dark Window'), ('tower_lamp', 'Tower Lamp, Out')):
    block(_id, _n, 'lamp', ['#7a6a4a', '#94825c', '#574a32'], light=1)
block('cold_hearth', 'Cold Chimney', 'bricks', ['#6a5f55', '#554b43', '#7f7368'])
block('packing_crate', 'Packing Crate', 'planks', ['#a8814f', '#8b683b', '#c49b66'], shape='pillar')
block('blank_ground', 'Blank', 'paper', ['#f4f1ea', '#eae6dc', '#fbf9f4'], hard=.4, drops=None, text='There was something here. The word for it is gone too.')
block('clean_cut', 'Clean Cut', 'smooth', ['#dddad3', '#d2cfc7', '#e8e6e0'], hard=-1, drops=None, text='Straight as a ruler. No tool marks.')
block('crack_deep', 'The Crack', 'smooth', ['#15131a', '#211e2a', '#0b0a0f'], hard=-1, drops=None)
block('crack_lip', 'The Crack', 'smooth', ['#15131a', '#211e2a', '#0b0a0f'], hard=-1, drops=None)
block('mended_seam', 'Mended Seam', 'gold', ['#d6a63c', '#b98528', '#f0cd78'], light=4, hard=-1, drops=None)
block('hat_high_grass', 'Hat-High Grass', 'plant', ['#a5a24c', '#8c8a3c', '#c3bd68'], shape='tall_plant', hard=0, drops=None)
block('heath_tuft', 'Heath Tuft', 'plant', ['#8a917a', '#6f7663', '#a7ad96'], hard=0, drops=None)
block('lantern_reed', 'Lantern Reed', 'plant', ['#7c8a4a', '#b98b4e', '#f2c14e'], shape='tall_plant', hard=0, light=3)
block('road_thistle', 'Road Thistle', 'flower', ['#7b5a8a', '#a07ab0', '#6f8350'], hard=0)
block('shelf_barley', 'Shelf Barley', 'crop', ['#d8b45a', '#b8923e', '#efd28a'], shape='plant', hard=0, drops='barley')
block('sorrel', 'Sorrel', 'plant', ['#6d9048', '#a8442f', '#8bb060'], hard=0, drops='sorrel_leaf')
block('kneeroot', 'Kneeroot', 'flower', ['#c9b18a', '#7c8a4a', '#e8dcc0'], hard=0, drops='kneeroot_root')
block('road_drum', 'Road Drum', 'planks', [RED, BONE], shape='prop', sound='wood', use='drum',
      model=[B((1, 2, 1), (14, 10, 14), RED, 'wood'), B((.5, 11, .5), (15, 2, 15), '#c8b080', 'wood'), B((1, 13, 1), (14, 1, 14), BONE, 'skin'), B((.5, 1, .5), (15, 2, 15), '#c8b080', 'wood'), B((9, 14, 3), (1, 1, 10), WOOD2, 'wood'), B((5, 14, 4), (1, 1, 9), WOOD2, 'wood')])
block('toll_book', 'The Toll Book', 'planks', [WOOD, BONE], shape='prop', sound='wood', use='toll_book',
      model=[B((3, 0, 4), (10, 9, 8), WOOD2, 'wood'), B((1, 9, 2), (14, 2, 12), WOOD, 'wood'), B((2, 11, 3), (6, 2, 10), BONE, 'letters'), B((8, 11, 3), (6, 2, 10), BONE, 'letters'), B((1.6, 10.6, 2.6), (13, 1, 11), RED, 'cloth')])
block('map_table', 'Ninety Maps', 'planks', [WOOD, BONE], shape='prop', sound='wood', use='maps',
      model=[B((1, 0, 1), (2, 11, 2), WOOD2, 'wood'), B((13, 0, 1), (2, 11, 2), WOOD2, 'wood'), B((1, 0, 13), (2, 11, 2), WOOD2, 'wood'), B((13, 0, 13), (2, 11, 2), WOOD2, 'wood'), B((0, 11, 0), (16, 2, 16), WOOD, 'wood'), B((1, 13, 2), (8, 1, 7), BONE, 'letters'), B((6, 13.4, 6), (8, 1, 8), '#e0d3b0', 'letters'), B((9, 13.2, 1), (6, 1, 5), '#f4eddb', 'letters')])
block('camp_table', 'Camp Table', 'planks', [WOOD], shape='prop', sound='wood',
      model=[*[B((x, 0, z), (2, 13, 2), WOOD2, 'wood') for x in (1, 13) for z in (1, 13)], B((0, 13, 0), (16, 3, 16), WOOD, 'wood')])
block('name_stone', 'The Doorstep of Bide', 'stone', [SLATE], shape='prop', use='name_stone', light=5,
      model=[B((1, 0, 3), (14, 4, 10), SLATE, 'stone'), B((2, 4, 4), (12, 9, 8), '#5c6d7e', 'stone'), B((3, 5, 3.6), (10, 7, 1), BONE, 'letters'), B((3, 13, 5), (10, 2, 6), SLATE, 'stone')])
block('law_board', 'The Law', 'planks', [WOOD, BONE], shape='prop', text='KEEP WALKING. KEEP YOUR PLACE. NEVER LOOK BACK. The lower edge is broken off. There was a fourth line.',
      model=[B((1, 0, 7), (2, 16, 2), WOOD2, 'wood'), B((13, 0, 7), (2, 16, 2), WOOD2, 'wood'), B((0, 5, 6), (16, 11, 1), BONE, 'letters'), B((0, 4, 6), (9, 1, 1), BONE, 'wood')])
block('milestone_post', 'Milestone', 'stone', ['#b8b2a2'], shape='prop', text='The number has been rubbed out. Under it someone scratched: FURTHER.',
      model=[B((3, 0, 5), (10, 12, 6), '#b8b2a2', 'stone'), B((4, 12, 5), (8, 2, 6), '#b8b2a2', 'stone'), B((5, 5, 4.6), (6, 5, 1), '#8f897a', 'letters')])
block('wide_black_hat', 'A Wide Black Hat', 'cloth', ['#1c1a20'], shape='prop', sound='wool', text='A wide black hat, hardly worn. It has an I in the band. It hangs on the edge of the crack, and it has hung here for three hundred years.',
      model=[B((1, 0, 1), (14, 1, 14), '#1c1a20', 'cloth'), B((4, 1, 4), (8, 5, 8), '#26232c', 'cloth'), B((3.8, 1, 3.8), (9, 2, 9), RED, 'cloth')])

block('yonder_moss', 'Mossy Hide', 'moss', ['#7c8a4a', '#6a6a48', '#94a25c'], hard=-1, sound='moss', drops=None, text='Grass grows here. So do birds.')
block('trodden_seam', 'Trodden Seam', 'ore', ['#4a5a6a', '#b4b0a6', '#8a8f94'], hard=3, sound='stone', ore=('treadwool', 0, 92, 8), text='Wool, pressed into the rock by three hundred years of feet.')
block('old_rib', 'Old Rib', 'bone', ['#e6dcc2', '#cfc3a4', '#f4ecd8'], shape='set')
block('sail_cloth', 'Sail Cloth', 'cloth', ['#e2d3ae', '#cfbd93', '#f0e5c8'], shape='set', hard=.8)
block('kite_red', 'Red Kite Cloth', 'stripes', [RED, LAMP, BONE], sound='wool', hard=.6)
block('kite_blue', 'Blue Kite Cloth', 'stripes', ['#50738a', BONE, '#7fb6d8'], sound='wool', hard=.6)
block('net_ladder', 'Climbing Net', 'vine', ['#c8b080', WOOD2, '#a08a5c'], shape='ladder', sound='wool', hard=.4, tool=None)
block('shelf_dust', 'Drifted Dust', 'sand', ['#d9a868', '#c79452', '#e8c083'], shape='set', hard=.5)
block('linger_brick', 'Linger Brick', 'bricks', ['#bfa27a', '#a4875f', '#d6bd97'], shape='set')
block('linger_tile', 'Linger Roof Tile', 'roof_tiles', ['#7b4a3a', '#643a2d', '#96604c'], shape='set')
block('hoist', 'The Basket Hoist', 'planks', [WOOD, BONE], shape='prop', sound='wood', use='hoist', text='Two pulls: up. Two pulls: down. Three pulls: somebody was not listening.',
      model=[B((1, 0, 1), (14, 2, 14), WOOD, 'wood'), B((1, 2, 1), (14, 6, 1), '#c8b080', 'cloth'), B((1, 2, 14), (14, 6, 1), '#c8b080', 'cloth'), B((1, 2, 2), (1, 6, 12), '#c8b080', 'cloth'), B((14, 2, 2), (1, 6, 12), '#c8b080', 'cloth'), B((7, 8, 7), (2, 8, 2), WOOD2, 'wood'), B((5, 12, 6), (6, 3, 4), LAMP, 'metal')])
block('lashing', 'Lashing Post', 'planks', [WOOD, RED], shape='prop', sound='wood', light=6, text='Four of these hold up a town. No pressure.',
      model=[B((5, 0, 5), (6, 16, 6), WOOD, 'wood'), B((4, 3, 4), (8, 2, 8), '#c8b080', 'cloth'), B((4, 6, 4), (8, 2, 8), RED, 'cloth'), B((4, 9, 4), (8, 2, 8), '#c8b080', 'cloth'), B((3, 14, 3), (10, 2, 10), '#6a6f78', 'metal')])
block('tent_cloth', 'Tent Cloth', 'cloth', [RED, '#a8483a', '#d0a044'], sound='wool', hard=.3, drops=None, text='Belongs to a tent. The tent belongs to its pegs.')
block('tent_pole', 'Tent Pole', 'planks', [WOOD, LAMP], shape='prop', sound='wood', light=12, use='unpitch', drops='camp_pegs', text='Pull it and the whole house folds itself up.',
      model=[B((7, 0, 7), (2, 16, 2), WOOD2, 'wood'), B((5, 8, 5), (6, 6, 6), LAMP, 'glow', True), B((4, 14, 4), (8, 1.4, 8), WOOD2, 'wood'), B((4, 7, 4), (8, 1.4, 8), WOOD2, 'wood')])
block('bedroll', 'Bedroll', 'cloth', ['#50738a', BONE], shape='prop', sound='wool', use='bedroll', drops=None, text='Lie down a moment. The road will still be there. That is the trouble with it.',
      model=[B((1, 0, 0), (14, 3, 16), '#50738a', 'cloth'), B((2, 3, 1), (12, 3, 5), BONE, 'cloth'), B((.8, 1, 8), (14.4, 3, 8.2), RED, 'cloth')])
block('derby_bell', 'The Starting Bell', 'metal', [LAMP], shape='prop', sound='metal', use='derby',
      model=[B((1, 0, 6), (2, 16, 4), WOOD2, 'wood'), B((13, 0, 6), (2, 16, 4), WOOD2, 'wood'), B((1, 14, 6), (14, 2, 4), WOOD2, 'wood'), B((4, 5, 4), (8, 8, 8), '#d0a044', 'metal'), B((3, 4, 3), (10, 2, 10), '#b98528', 'metal'), B((7, 2, 7), (2, 3, 2), '#6a5020', 'metal')])
block('goat_grave', 'A Small Grave', 'stone', ['#8f897a'], shape='prop', text='HERE LIES A GOAT WITH OPINIONS. She was right about the bridge.',
      model=[B((3, 0, 6), (10, 10, 3), '#8f897a', 'stone'), B((5, 10, 6), (6, 2, 3), '#8f897a', 'stone'), B((5, 4, 5.4), (6, 4, 1), BONE, 'letters'), B((3, 0, 1), (10, 1, 5), '#7c8a4a', 'fur'), B((7, 11.6, 6.6), (2, 3, 2), '#d0a044', 'metal')])

# --- items ------------------------------------------------------------------------------------------------------------
item('treadwool', 'Treadwool', 'cloth', ['#8f8c84', '#a5a29a', '#6d6a63'], 'Wool that a whole town has walked over. Nothing cuts it now.')
item('milestone', 'Milestone', 'stone', [BONE, '#c9bfa6', SLATE], 'Small, carved, heavier than it looks. It makes a distance hold.')
item('cutting', 'Cutting', 'tag', [BONE, '#d8ceb4', RED], 'A name, cut out of a book with scissors. Somebody took care with the edges.')
item('barley', 'Shelf Barley', 'seed', ['#d8b45a', '#efd28a'], 'Grows where nobody waters it.')
item('sorrel_leaf', 'Sorrel', 'leaf', ['#6d9048', RED], 'Sour enough to make you forget you are thirsty.')
item('kneeroot_root', 'Kneeroot', 'root', ['#c9b18a', '#8f7a55'], 'Rub it on the knee. Do not eat it raw, whatever Rolf says.')
item('brass_corner', 'Brass Corner', 'coin', ['#d0a044', '#a87c2c'], 'Off a trunk that did not want to be opened.')
item('burr_hook', 'Burr Hook', 'hook', ['#7a5a3a', '#a07a50'], 'Still holding on.')
item('hobnail', 'Hobnail', 'pin', ['#6a6f78', '#9aa0aa'], 'From a boot with nobody in it.')
item('briar_wood', 'Briar Wood', 'root', ['#5a4a2c', '#6f8350'], 'It keeps trying to look like a doorway.')
item('account', 'The Toll Book of the Low Gate', 'book', [RED, BONE, LAMP], kind='letter', stack=1,
     lore='Sent: true miles, nine roads, one for each. Received: daylight, by the main. Received: evenings, dark blue, weekly. The last entry is three hundred years old. Signed: A. Latch, clerk.')
item('law_piece', 'Broken Edge of the Law', 'letter', [BONE, WOOD], kind='letter', stack=1, lore='One line, painted by the same hand as the rest: UNTIL IT IS MENDED.')
item('lost_spoon', 'A Wooden Spoon', 'tool', [WOOD, '#c8a878'], kind='key', stack=1, lore='D. burnt into the handle. Dob lost it last year. At the next camp, he says. Ahead of you.')
item('pims_letters', "Pim's Letters", 'letter', [BONE, '#50738a'], kind='key', stack=1, lore='Eleven letters to a grandmother who went ahead. The address on each one is AHEAD.')
item('tace_answer', "Tace's Answer", 'letter', ['#f4eddb', RED], kind='key', stack=1, lore='Folded very small. It smells of kneeroot.')
item('caravan_whistle', 'Caravan Whistle', 'whistle', ['#d0a044', RED], kind='tool', stack=1, use='whistle', lore='Blow it anywhere in this country. It takes you to the line, wherever the line is.')
item('rolled_bridge', 'Rolled Bridge', 'cord', ['#c8b080', WOOD], kind='tool', stack=1, use='bridge', lore='Unrolls twelve planks ahead of you. Rolls itself up when everyone is over.')
item('camp_pegs', 'Camp Pegs', 'pin', [WOOD, RED], kind='tool', stack=1, use='pitch', lore='Four pegs, one knot, one house. Knock them in on flat ground. Pull the pole to pack.')
food('walking_stew', 'Walking Stew', 'bowl', ['#a8642f', '#d0a044', WOOD], 9, .8, [('speed', 40, 0)], 'Made to be eaten without slowing down. The lid has a hole for the beard.')
food('barley_flat', 'Barley Flat', 'bread', ['#d8b45a', '#a87c3c'], 6, .9, [('saturation', 1, 0)], 'One feeds two. Dob will watch until you have broken it in half.')
food('sorrel_soup', 'Sorrel Soup', 'bowl', ['#6d9048', '#e8dcc0', WOOD], 7, .7, [('jump_boost', 60, 0), ('speed', 20, 0)], 'Green. Awake.')
food('kneeroot_tea', 'Kneeroot Tea', 'cup', ['#c9b18a', '#7a5a3a'], 2, .4, [('regeneration', 12, 1)], 'For the old, the slow, and anyone who has stopped pretending.')
food('goat_cheese', 'Bellwether Cheese', 'bread', ['#f4eddb', '#e0d3b0'], 5, 1.0, [('resistance', 30, 0)], 'It has been carried further than you have.')

family('wayfarer', 'Wayfarer', 'felt', [RED, OCHRE, BONE], metal='treadwool', boss='milestone', puzzle='cutting', text='Unbroken movement builds Stride. Standing still loses it.',
       sword='The Long Way Round', bow='Far Enough', staff='Uphill Both Ways', daggers='Look Back and Look Back', hammer='Kneeler', catalyst='Small House, Small Feet')
armour('roadworn', 'Roadworn', [RED, '#8f8c84', LAMP], heavy='Roadworn Slatecoat', medium='Roadworn Short Coat', light='Roadworn Long Scarf', effect='roadworn', text='Stride falls half as fast. Heavy: hits do not break Stride. Light: a fall counts as a step.')
accessory('spare_laces', 'Spare Laces', 'cord', ['#c8b080', RED], effect='spare_laces', text='Once a minute, a stop costs no Wayfarer Stride. Above 20, the road’s Stride lasts longer too.')
accessory('tail_lamp', 'Tail Lamp', 'lamp', [LAMP, STRAP], effect='tail_lamp', slot='belt', text='Shows what is behind you, so that you need not look.')
accessory('dobs_spoon', "Dob's Spoon", 'tool', ['#c8a878', WOOD], effect='dobs_spoon', text='When you eat, whoever walks beside you is fed as well.')

recipe('treadwool', 2, 'white_wool*3', 'road_earth*1')
recipe('tread_felt', 4, 'treadwool*4')
recipe('red_felt', 8, 'white_wool*4', 'red_dye*1')
recipe('road_earth', 8, 'dirt*4', 'gravel*4')
recipe('road_slab_stone', 8, 'road_slate*4', 'bone_meal*2')
recipe('runner_stone', 4, 'road_slab_stone*4', 'burr_hook*1')
recipe('slate_shingle', 8, 'road_slate*6')
recipe('amber_lamp', 4, 'glass*2', 'honeycomb*1', 'torch*4')
recipe('amber_lamp', 2, 'lantern_reed*4', 'glass*1')
recipe('packing_crate', 4, 'oak_planks*4', 'brass_corner*1')
recipe('rope_beam', 4, 'oak_log*2', 'string*2')
recipe('road_drum', 1, 'oak_planks*3', 'leather*1')
for _id, _d in (('red', 'red_dye'), ('blue', 'blue_dye'), ('green', 'green_dye'), ('ochre', 'yellow_dye'), ('bone', 'white_dye')): recipe(f'board_{_id}', 8, 'oak_planks*8', f'{_d}*1')
recipe('barley_flat', 2, 'barley*3', at='cook')
recipe('walking_stew', 1, 'barley*1', 'kneeroot_root*1', 'cooked_mutton*1', 'bowl*1', at='cook')
recipe('sorrel_soup', 1, 'sorrel_leaf*3', 'bowl*1', at='cook')
recipe('kneeroot_tea', 1, 'kneeroot_root*2', 'sorrel_leaf*1', at='cook')
recipe('camp_pegs', 1, 'sail_cloth*5', 'treadwool*2', 'oak_log*1', 'string*1')
recipe('sail_cloth', 6, 'white_wool*4', 'string*1')
recipe('kite_red', 4, 'sail_cloth*2', 'red_dye*1')
recipe('kite_blue', 4, 'sail_cloth*2', 'blue_dye*1')
recipe('net_ladder', 6, 'string*5')
recipe('old_rib', 8, 'bone_block*2', 'bone_meal*2')
recipe('shelf_dust', 4, 'sand*2', 'shelf_earth*1')
recipe('linger_brick', 8, 'brick*4', 'shelf_dust*2')
recipe('linger_tile', 8, 'linger_brick*4', 'clay_ball*2')
recipe('spare_laces', 1, 'treadwool*2', 'hobnail*4', 'burr_hook*2', at='forge')

relic('back_door', 'The Back Door of Number Six', 'shield', ['#50738a', BONE, LAMP], skill='Knock Knock', cooldown=170, text='Knock on the air and step out of the door somewhere else. Everything between the two doors gets the draught.',
      lore='It has been banging for thirty years. Now it bangs on purpose.', model=[B((-9, -10, -1), (18, 28, 2), '#50738a', 'wood'), B((-10, -11, -1.4), (20, 2, 3), WOOD2, 'wood'), B((-10, 17, -1.4), (20, 2, 3), WOOD2, 'wood'), B((-10, -10, -1.4), (2, 28, 3), WOOD2, 'wood'), B((8, -10, -1.4), (2, 28, 3), WOOD2, 'wood'), B((-5, 6, -1.8), (10, 8, 4), LAMP, 'glow', True), B((-.6, 6, -2), (1.2, 8, 4.4), WOOD2, 'wood'), B((5, 0, -3), (2, 3, 6), '#d0a044', 'metal'), B((-3, -6, -2), (6, 2, 1), RED, 'cloth'), B((-1, -4, -2), (4, 2, 1), RED, 'cloth'), B((1, -2, -2), (2, 2, 1), RED, 'cloth')])
relic('strike_out', 'Strike-Out', 'greatsword', ['#f4f1e8', '#c0392b', '#1c1a20'], skill='No Such Place', cooldown=240, text='Rules a red line across the ground. A moment later, whatever stands on it never did.',
      lore='The pen of something that corrected towns. It writes only one word.', model=[B((-1.4, -8, -1.4), (3, 12, 3), '#1c1a20', 'wood'), B((-1.8, -10, -1.8), (4, 3, 4), '#c0392b', 'metal'), B((-4, 3, -2), (8, 3, 4), '#d0a044', 'metal'), B((-3, 6, -1.4), (6, 18, 3), '#f4f1e8', 'bone'), B((-3.4, 9, -1.6), (7, 1.4, 3.4), '#c0392b', 'chalk'), B((-3.4, 14, -1.6), (7, 1.4, 3.4), '#c0392b', 'chalk'), B((-3.4, 19, -1.6), (7, 1.4, 3.4), '#c0392b', 'chalk'), B((-2.2, 24, -1.2), (4.4, 6, 2.4), '#c0392b', 'plain'), B((-1, 30, -.8), (2, 5, 1.6), '#ff5a48', 'glow', True)])
relic('toll_bar', 'The Toll Bar', 'hammer', [RED, BONE, '#8f897a'], skill='No Through Road', cooldown=220, text='The bar comes down: for five seconds nothing gets past it. Every third slam takes one coin from your pocket and hits twice as hard. A kill pays it all back, with interest.',
      lore='It has never let anybody through for free. It will not start with you.', model=[B((-1, -9, -1), (2, 24, 2), WOOD2, 'wood'), B((-14, 14, -2.4), (7, 6, 5), RED, 'wood'), B((-7, 14, -2.4), (7, 6, 5), BONE, 'wood'), B((0, 14, -2.4), (7, 6, 5), RED, 'wood'), B((7, 14, -2.4), (7, 6, 5), BONE, 'wood'), B((14, 13, -3.4), (5, 8, 7), '#8f897a', 'stone'), B((-16, 13.4, -2.8), (2, 7, 6), '#d0a044', 'metal'), B((-3, 20, -1), (6, 6, 2), BONE, 'letters'), B((-1, 11, -3), (2, 3, 6), LAMP, 'glow', True)])
relic('fourth_wheel', 'The Fourth Wheel', 'throwing', [WOOD, '#6a6f78', LAMP], skill='Mind the Spokes', cooldown=200, text='Rolls along the ground, through everybody, and comes back. Or stand on it and be the cart.',
      lore='There was a cart on it, once. The cart is not missed.', model=[*[B((-9, 2, -1.4), (18, 3, 3), WOOD, 'wood', turn=('z', a)) for a in (0, 45)], B((-1.6, -6, -1.4), (3, 19, 3), WOOD, 'wood'), B((-6, 12, -2), (12, 3, 4), '#6a6f78', 'metal'), B((-6, -8, -2), (12, 3, 4), '#6a6f78', 'metal'), B((-12, -2, -2), (3, 11, 4), '#6a6f78', 'metal'), B((9, -2, -2), (3, 11, 4), '#6a6f78', 'metal'), B((-10, 9, -2), (5, 4, 4), '#6a6f78', 'metal'), B((5, 9, -2), (5, 4, 4), '#6a6f78', 'metal'), B((-10, -6, -2), (5, 4, 4), '#6a6f78', 'metal'), B((5, -6, -2), (5, 4, 4), '#6a6f78', 'metal'), B((-2.4, 1, -3), (5, 5, 6), LAMP, 'metal')])
relic('one_lamp_too_many', 'One Lamp Too Many', 'staff', ['#23262e', LAMP, BONE], skill='Come and See', cooldown=240, text='Hang the lamp anywhere. Everything walks over to look at it. Then the rest of the fish arrives.',
      lore='It is a perfectly good lamp. Do not ask what it was for.', model=[B((-1, -10, -1), (2, 34, 2), '#23262e', 'wood'), B((-1, 22, -1), (10, 2, 2), '#23262e', 'wood'), B((8, 18, -.6), (1.4, 5, 1.4), '#3b414d', 'metal'), B((5.6, 9, -3), (6, 8, 6), LAMP, 'glow', True), B((5, 17, -3.6), (7.2, 1.6, 7.2), WOOD2, 'metal'), B((5, 8, -3.6), (7.2, 1.4, 7.2), WOOD2, 'metal'), B((-3, 19, -2.6), (6, 5, 5), '#2b2f38', 'skin'), *[B((-3 + i * 2, 17, -2.8), (1, 2.4, 1), BONE, 'bone') for i in range(3)], B((-2.4, 21.4, -3), (1.6, 1.6, 1), '#c9d6d8', 'eyes')])
relic('loose_ends', 'Loose Ends', 'daggers', ['#9aa0aa', RED, '#6a6f78'], skill='Snip, Snip, Snip', cooldown=170, text='Every cut leaves a thread. Cut all the threads at once and be five places in one second.',
      lore='Half a pair of shears in each hand. She said a whole pair was cheating.', model=[B((-2.6, -9, -1), (2, 7, 2), RED, 'cloth'), B((1.4, -9, -1), (2, 7, 2), RED, 'cloth'), B((-2.6, -10, -1), (6, 2, 2), RED, 'cloth'), B((-2.6, -3, -1), (6, 2, 2), RED, 'cloth'), B((-2, -1, -1.4), (4.4, 3, 3), '#d0a044', 'metal'), B((-1.8, 2, -.7), (4, 12, 1.4), '#9aa0aa', 'metal'), B((-1.2, 14, -.7), (3, 6, 1.4), '#c4cad2', 'metal'), B((-.4, 20, -.6), (1.6, 4, 1.2), '#e4e8ee', 'metal'), B((1.8, 3, -.4), (.8, 14, .8), '#f4f6fa', 'metal')])
relic('follow_me', 'Follow Me', 'hammer', ['#d0a044', RED, '#e6ddc6'], skill='Stampede', cooldown=260, text='A goat bell the size of a goat. Everybody within earshot follows it, whether they want to or not. The herd comes too.',
      lore='The first bellwether wore it. She led four hundred people round a hole for a lifetime and never once told them.', model=[B((-1, -10, -1), (2, 24, 2), WOOD, 'wood'), B((-1.6, -4, -1.6), (3.2, 5, 3.2), RED, 'cloth'), B((-3, 13, -3), (6, 3, 6), RED, 'cloth'), B((-5, 16, -5), (10, 5, 10), '#d0a044', 'metal'), B((-6, 20, -6), (12, 6, 12), '#c2913a', 'metal'), B((-7.4, 25, -7.4), (15, 3, 15), '#e0b455', 'metal'), B((-1.6, 27, -1.6), (3.2, 4, 3.2), '#8f6a24', 'metal'), B((-12, 20, -1.4), (6, 2.4, 3), '#b8a47c', 'bone'), B((6, 20, -1.4), (6, 2.4, 3), '#b8a47c', 'bone'), B((-13, 21, -1.4), (3, 6, 3), '#b8a47c', 'bone'), B((10, 21, -1.4), (3, 6, 3), '#b8a47c', 'bone')])

_road = [('barley', 1, 5, .7), ('treadwool', 1, 3, .5), ('hobnail', 1, 4, .4), ('brass_corner', 1, 2, .35)]
loot('roadside', _road + [('barley_flat', 1, 2, .4), ('kneeroot_root', 1, 3, .4), ('torch', 2, 8, .5)])
loot('luggage', _road + [('walking_stew', 1, 1, .4), ('leather', 1, 4, .5), ('white_wool', 2, 6, .6), ('iron_ingot', 1, 5, .5)])
loot('cellar', [('treadwool', 2, 5, .9), ('iron_ingot', 2, 6, .7), ('kneeroot_tea', 1, 2, .5), ('candle', 1, 3, .6), ('minecraft:paper', 2, 8, .8)])
loot('laydown', [('goat_cheese', 1, 3, .8), ('treadwool', 2, 4, .8), ('kneeroot_tea', 1, 3, .7), ('sorrel_soup', 1, 1, .4)])
loot('last_day', [('treadwool', 1, 3, .7), ('gold_nugget', 2, 9, .6), ('cutting', 1, 1, .25), ('barley_flat', 1, 1, .4), ('candle', 1, 2, .5), ('book', 1, 2, .4)])
loot('four_steps', [('milestone', 1, 1, 1), ('cutting', 2, 2, 1), ('treadwool', 6, 9, 1), ('diamond', 1, 3, 1), ('tail_lamp', 1, 1, 1)])

loot('barrow', [('treadwool', 4, 8, 1), ('cutting', 1, 1, .5), ('milestone', 1, 1, .25), ('gold_ingot', 1, 4, .8), ('iron_ingot', 4, 9, .8), ('goat_cheese', 1, 3, .6), ('coin', 6, 16, 1), ('diamond', 1, 2, .3)])
loot('yonder', [('treadwool', 3, 6, .9), ('coin', 5, 12, 1), ('walking_stew', 1, 2, .7), ('barley_flat', 1, 4, .8), ('kite_red', 4, 9, .4), ('cutting', 1, 1, .3), ('gold_ingot', 1, 3, .4), ('spyglass', 1, 1, .15)])

# --- creatures --------------------------------------------------------------------------------------------------------
HOUSES = {  # id: name, wall, roof, what stands on it
    'drum': ('Drum House', '#b0503a', '#4a5a6a'), 'kitchen': ('Kitchen', '#d0a044', '#a8442f'), 'wright': ("Wright's Shop", '#50738a', '#7a5a3a'), 'stores': ('Stores', '#6f8350', '#4a5a6a'),
    'school': ('School', '#ede6d3', '#a8442f'), 'map': ('Map House', '#50738a', '#ede6d3'), 'sick': ('Sickhouse', '#ede6d3', '#6f8350'), 'lamp': ('Lamp House', '#a8442f', '#d0a044')}


def legs6(x, h, zs, w, color, foot):
    return [P(f'leg_{i}{"r" if s < 0 else "l"}', (s * x, h, z), [B((-w / 2, -h, -w / 2), (w, h + 2, w), color, 'fur'), B((-w / 2 - 1, -h - .02, -w / 2 - 2), (w + 2, 4, w + 3), foot, 'bone')], role='leg') for i, z in enumerate(zs) for s in (-1, 1)]


def amble(hide=HIDE, dark=HIDE2, light=HIDE3, harness=False):
    out = [P('body', (0, 18, 0), [B((-11, 0, -20), (22, 15, 40), hide, 'fur'), B((-10, -2, -17), (20, 3, 34), light, 'fur'), B((-12, 5, -21), (24, 11, 13), hide, 'fur'), B((-12, 4, 9), (24, 12, 12), hide, 'fur'), B((-10, 15, -19), (20, 1.5, 38), dark, 'fur'),
        *([B((-12.4, -2.6, z), (25, 20, 2), STRAP, 'cloth') for z in (-7, 5)] if harness else [])], role='body'), *legs6(8.5, 18, (-14, 0, 14), 7, dark, BONE),
        P('neck', (0, 27, -19), [B((-5, -6, -17), (10, 11, 19), hide, 'fur'), B((-5.5, 3, -16), (11, 3, 16), dark, 'fur')], rot=(-18, 0, 0)),
        P('head', (0, 21, -34), [B((-5, -5, -9), (10, 10, 11), hide, 'fur'), B((-4.5, -6, -16), (9, 7, 8), light, 'fur'), B((-3, -2.5, -16.6), (2, 2, 1), '#3a2a20'), B((1, -2.5, -16.6), (2, 2, 1), '#3a2a20'), B((-5.5, 0, -7), (1, 3, 3), '#1c1410', 'eyes'), B((4.5, 0, -7), (1, 3, 3), '#1c1410', 'eyes'), B((-5.6, 3, -8), (11.2, 1.5, 5), dark, 'fur'),
            *([B((-5.5, -3, -10), (11, 2, 2), STRAP, 'cloth'), B((-1.5, -9.5, -8), (3, 4, 3), '#d0a044', 'metal')] if harness else [])], role='head')]
    for s, n in ((-1, 'r'), (1, 'l')): out.append(P(f'ear_{n}', (s * 5, 24, -29), [B((0 if s > 0 else -7, -6, -1), (7, 7, 2), dark, 'fur')], rot=(0, 0, s * 24), role='ear'))
    return out + [P('tail', (0, 32, 21), [B((-1.5, -13, 0), (3, 14, 2), dark, 'fur'), B((-2.5, -17, -.5), (5, 5, 3), light, 'fur')], rot=(14, 0, 0), role='tail')]


def house(kind, y=34):
    _, wall, roof = HOUSES[kind]; g = lambda x, h, z, w, t: B((x, h, z), (w, t, 5) if w == 1 else (w, t, 1), LAMP, 'glow', True)
    b = [B((-13, 0, -15), (26, 2, 30), WOOD, 'wood'), B((-9, 2, -10), (18, 14, 20), wall, 'wood'), B((-9.5, 2, -10.5), (2, 14, 2), WOOD2, 'wood'), B((7.5, 2, -10.5), (2, 14, 2), WOOD2, 'wood'), B((-9.5, 2, 8.5), (2, 14, 2), WOOD2, 'wood'), B((7.5, 2, 8.5), (2, 14, 2), WOOD2, 'wood'),
         B((-11.5, 15, -13), (23, 3, 26), roof, 'cloth'), B((-8.5, 18, -12.5), (17, 3, 25), roof, 'cloth'), B((-5, 21, -12), (10, 3, 24), roof, 'cloth'), B((-1.5, 24, -13), (3, 1.5, 26), WOOD2, 'wood'),
         B((-3, 2, 9.4), (6, 10, 1), WOOD2, 'wood'), g(-9.4, 6, -7, 1, 5), g(-9.4, 6, 2, 1, 5), g(8.4, 6, -7, 1, 5), g(8.4, 6, 2, 1, 5), g(-4, 6, -10.4, 8, 5), B((-13, 2, 14), (26, 4, 1), WOOD2, 'wood'), B((-6, -6, 15), (12, 2, 3), WOOD, 'wood'), B((-6, -3, 14), (12, 2, 3), WOOD, 'wood'),
         B((-13.4, 6, -4), (1, 6, 6), BONE, 'plain'), B((-14, 7, -3), (1, 1, 4), RED), B((-14, 8, -3), (1, 1, 3), RED), B((-14, 9, -3), (1, 1, 2), RED)]
    b += {'drum': [B((-6, 2, -22), (12, 9, 8), RED, 'wood'), B((-6.5, 3, -23), (13, 7, 1), BONE, 'skin'), B((-13, 0, -22), (26, 2, 8), WOOD, 'wood')],
          'kitchen': [B((3, 18, 2), (5, 14, 5), '#7a6a60', 'stone'), B((2, 31, 1), (7, 2, 7), '#5a4d46', 'stone'), B((-12.5, 2, -14.5), (6, 5, 5), '#3a3a40', 'metal'), B((-12, 6.5, -14), (5, 1, 4), '#e08030', 'glow', True)],
          'wright': [B((9.6, 2, -9), (2, 11, 11), WOOD2, 'wood'), B((10, 5, -6), (2.4, 5, 5), '#6a6f78', 'metal'), B((-13, 24, -8), (26, 2, 2), WOOD, 'wood'), B((-13, 24, 4), (26, 2, 2), WOOD, 'wood')],
          'stores': [B((-12, 2, -14.5), (7, 6, 4.5), '#a8814f', 'wood'), B((4, 2, -14.5), (8, 8, 4.5), '#a8814f', 'wood'), B((-7, 24, -6), (8, 6, 8), '#a8814f', 'wood'), B((2, 23, 1), (6, 5, 6), '#c8b080', 'cloth')],
          'school': [B((-4, 24, -5), (8, 2, 8), WOOD, 'wood'), B((-4, 26, -5), (1, 8, 1), WOOD2), B((3, 26, -5), (1, 8, 1), WOOD2), B((-4, 26, 2), (1, 8, 1), WOOD2), B((3, 26, 2), (1, 8, 1), WOOD2), B((-5, 34, -6), (10, 2, 10), roof, 'cloth'), B((-1.5, 28, -3), (4, 5, 4), '#d0a044', 'metal')],
          'map': [B((-11, 4, -8), (2, 9, 4), BONE, 'letters'), B((-11, 4, 2), (2, 9, 4), BONE, 'letters'), B((9, 4, -8), (2, 9, 4), BONE, 'letters'), B((9, 4, 2), (2, 9, 4), BONE, 'letters'), B((-5, 20, -12.6), (10, 6, 1), BONE, 'letters')],
          'sick': [B((-12, 2, -14), (24, 11, 1), '#f7f1e2', 'cloth'), B((-2, 25, -5), (4, 7, 1), RED), B((-5, 27.5, -5), (10, 2, 1), RED)],
          'lamp': [B((-1, 25, 8), (2, 16, 2), WOOD2, 'wood'), B((-4, 38, 5), (8, 10, 8), LAMP, 'glow', True), B((-5, 48, 4), (10, 2, 10), WOOD2, 'metal'), B((-5, 37, 4), (10, 1.5, 10), WOOD2, 'metal')]}[kind]
    return [P('house', (0, y, 0), b, parent='body')]


def stilt(skin='#b98a62', top=RED, hat=SLATE, scarf=LAMP, extra=(), old=False):
    """Two and a half blocks: heron legs, long coat, small round hat."""
    leg = '#6e4a2c'
    return [P('body', (0, 20, 0), [B((-4, 0, -2.5), (8, 11, 5), top, 'cloth'), B((-4.6, -5, -3), (9.2, 7, 6), top, 'cloth'), B((-4.8, 8, -3.2), (9.6, 3, 6.4), scarf, 'cloth'), B((1, 1, -3.6), (2, 8, 1), scarf, 'cloth')], rot=(10 if old else 0, 0, 0), role='body'),
            P('head', (0, 31, -1), [B((-1.5, 0, -1.5), (3, 3, 3), skin, 'skin'), B((-3.5, 2, -3.5), (7, 7, 7), skin, f'face:{"old" if old else "calm"}'), B((-1, 4, -7), (2, 2, 4), '#8f6a48', 'skin'), B((-3.8, 5, .5), (7.6, 4, 3.4), '#cfc8bb' if old else '#4a3020', 'fur'), B((-5, 8, -5), (10, 1, 10), hat, 'cloth'), B((-3, 9, -3), (6, 3, 6), hat, 'cloth')], role='head'),
            *[P(f'arm_{n}', (s * 5, 30, 0), [B((-1.2, -13, -1.5), (2.4, 14, 3), top, 'cloth'), B((-1, -16, -1), (2, 3, 2), skin, 'skin')], rot=(0, 0, s * 4), role='arm') for s, n in ((-1, 'r'), (1, 'l'))],
            *[P(f'leg_{n}', (s * 2.4, 20, 0), [B((-1.5, -10, -1.5), (3, 11, 3), '#5a4a3c', 'cloth'), B((-1, -19, -.6), (2, 10, 2), leg, 'bone'), B((-1.6, -11, -.2), (3, 3, 3), leg, 'bone'), B((-1, -20, -5), (2, 1.2, 7), leg, 'bone'), B((-3, -20, -3), (6, 1, 2), leg, 'bone')], role='leg') for s, n in ((-1, 'r'), (1, 'l'))], *extra]


def barrow(fur='#6a6460', top='#50738a', stripe=BONE, extra=()):
    """Low and broad like a badger."""
    return [P('body', (0, 6, 0), [B((-8, 0, -5), (16, 13, 11), top, 'cloth'), B((-8.5, -1, -5.5), (17, 4, 12), WOOD2, 'cloth'), B((-7, 9, -5.6), (14, 5, 2), stripe, 'fur'), B((-4, 1, -6), (8, 8, 1), '#c8b080', 'cloth')], role='body'),
            P('head', (0, 18, -3), [B((-5.5, -1, -5), (11, 9, 9), fur, 'fur'), B((-1.5, 1, -5.4), (3, 7.4, 9.8), stripe, 'fur'), B((-2.5, -1, -9), (5, 4, 5), stripe, 'fur'), B((-1, 1.8, -9.6), (2, 1.6, 1), '#1c1a1c'), B((-4, 3, -5.6), (1.6, 1.6, 1), '#15120f', 'eyes'), B((2.4, 3, -5.6), (1.6, 1.6, 1), '#15120f', 'eyes'), B((-6, 6.5, -1), (3, 3, 2), stripe, 'fur'), B((3, 6.5, -1), (3, 3, 2), stripe, 'fur')], role='head'),
            *[P(f'arm_{n}', (s * 9.5, 17, -1), [B((-2.5, -11, -2.5), (5, 12, 5), top, 'cloth'), B((-3, -14, -3.5), (6, 4, 6), fur, 'fur')], rot=(14, 0, s * 6), role='arm') for s, n in ((-1, 'r'), (1, 'l'))],
            *[P(f'leg_{n}', (s * 4.5, 6, 0), [B((-3, -6, -3), (6, 7, 6), '#4a4038', 'cloth'), B((-3.4, -6, -5), (6.8, 3, 8), fur, 'fur')], role='leg') for s, n in ((-1, 'r'), (1, 'l'))], *extra]


def roomer(skin='#c9a27c', shirt=OCHRE, wall=BONE, roof=RED, rooms=2, smoke=False, apron=None, extra=()):
    """A snail's foot, a person's front, and a house that gains a room every ten years."""
    shell = []
    for i in range(rooms):
        w = 13 - 1.6 * i; y = i * 8; x = (-1) ** i * .9 * i
        shell += [B((x - w / 2, y, -w / 2), (w, 8, w), wall if i % 2 == 0 else '#d8c8a4', 'wood'), B((x - w / 2 - .5, y + 7, -w / 2 - .5), (w + 1, 1.6, w + 1), WOOD2, 'wood'), B((x - 1.5, y + 2.4, w / 2 - .4), (3, 3.4, 1), LAMP, 'glow', True), B((x + w / 2 - .4, y + 2.4, -1.5), (1, 3.4, 3), LAMP, 'glow', True), B((x - w / 2 - .6, y + 2.4, -1.5), (1, 3.4, 3), LAMP, 'glow', True)]
    y = rooms * 8; w = 14 - 1.6 * (rooms - 1); x = (-1) ** (rooms - 1) * .9 * (rooms - 1)
    shell += [B((x - w / 2, y, -w / 2), (w, 3, w), roof, 'cloth'), B((x - w / 2 + 2, y + 3, -w / 2 + 1), (w - 4, 2.6, w - 2), roof, 'cloth'), B((x - w / 2 + 4.5, y + 5.4, -w / 2 + 2), (max(1, w - 9), 2, w - 4), roof, 'cloth')]
    if smoke: shell += [B((x + 2, y + 2, 1), (3, 9, 3), '#7a6a60', 'stone'), B((x + 1.5, y + 10, .5), (4, 1.6, 4), '#4a4038', 'stone')]
    return [P('body', (0, 0, 0), [B((-5, 0, -9), (10, 4, 26), skin, 'skin'), B((-4, 0, 16), (8, 2.4, 7), skin, 'skin'), B((-5.6, 0, -10), (11.2, 1.6, 27), '#a8845f', 'skin'), B((-4.5, 3.6, -9), (9, 12, 7), shirt, 'cloth'), apron and B((-3.6, 4, -9.8), (7.2, 10, 1), apron, 'cloth')], role='body'),
            P('shell', (0, 4, 7), shell, role='bob'),
            P('head', (0, 15.6, -6), [B((-4, 0, -4), (8, 8, 8), skin, 'face:calm'), B((-1, 2.6, -5), (2, 2, 1), '#b48a64', 'skin'), B((-4.5, 7, -4.5), (9, 1.6, 9), roof, 'cloth')], role='head'),
            *[P(f'horn_{n}', (s * 2.4, 23, -7), [B((-.7, 0, -.7), (1.4, 5, 1.4), skin, 'skin'), B((-1.3, 5, -1.3), (2.6, 2.6, 2.6), '#1c1410', 'eyes')], parent='head', rot=(-10, 0, s * 14), role='ear') for s, n in ((-1, 'r'), (1, 'l'))],
            *[P(f'arm_{n}', (s * 6, 14, -6), [B((-1.6, -9, -1.6), (3.2, 10, 3.2), shirt, 'cloth'), B((-1.4, -11, -1.4), (2.8, 2.6, 2.8), skin, 'skin')], rot=(22, 0, s * 5), role='arm') for s, n in ((-1, 'r'), (1, 'l'))], *extra]


# The line. Java moves these eight along the road; they carry the same houses that stand in the camps.
for _k, (_n, _w, _r) in HOUSES.items():
    mob(f'line_{_k}', _n, amble(harness=True) + house(_k), hits=200, hurts='light', speed=.6, mood='calm', size=2.1, box=(4.2, 7.0), traits=['carries'], voice='growl', gesture='charge', text='One of the eight houses of Overmorrow. Climb on, or walk beside it.')
_lamp_hand = P('hand_lamp', (5, 15, -3), [B((-.4, -4, -.4), (.8, 5, .8), WOOD2), B((-2, -8.5, -2), (4, 5, 4), LAMP, 'glow', True), B((-2.4, -4, -2.4), (4.8, 1, 4.8), WOOD2, 'metal')], role='sway')
mob('walker_stilt', 'Stilt', stilt(top='#50738a', scarf=RED, extra=[_lamp_hand]), hits=20, mood='calm', voice='squeak')
mob('walker_barrow', 'Barrow', barrow(top='#6f8350'), hits=20, mood='calm', voice='squeak')
mob('walker_roomer', 'Roomer', roomer(shirt='#6f8350', roof=SLATE, rooms=1, extra=[_lamp_hand]), hits=20, mood='calm', voice='squeak')
mob('white_sheet', 'What Follows', [P('body', (0, 0, 0), [B((-15, 1, -24), (30, 15, 48), '#f3efe5', 'cloth'), B((-11, 15, -18), (22, 6, 30), '#ece7da', 'cloth'), B((-15.5, 1, -24.5), (31, 2, 49), RED, 'chalk')], role='bob')], hits=200, mood='calm', move='float', size=2.6, box=(4, 3), voice='paper', text='It stops when we stop.')

mob('amble', 'Amble', amble(), hits=30, hurts='heavy', speed=.6, mood='neutral', size=1.9, box=(3.4, 4.2), hold=(0, 1, 6.1), traits=['carries', 'shoves'], attacks=[atk('slam', 30, 90, 4, 1.0, 'STOMP', radius=4, color='#b98b4e')], drops=[('leather', 1, 4, 1), ('white_wool', 1, 3, .8)], voice='growl', gesture='charge', text='Six legs, one opinion: forward.')
mob('amble_calf', 'Amble Calf', amble('#a89274', '#8f7a62', '#cdbd9f'), hits=10, speed=.8, mood='shy', size=.8, box=(1.5, 1.8), traits=['follows_player'], voice='growl', text='Always a little behind, always in a hurry.')
mob('dawdle', 'Dawdle', [P('body', (0, 0, 0), [B((-7, 0, -14), (14, 5, 34), '#b7a27a', 'skin'), B((-8, 0, -15), (16, 2, 35), '#8f7b56', 'skin')], role='body'), P('shell', (0, 5, 5), [B((-9, 0, -10), (18, 15, 20), OCHRE, 'stripes'), B((-7, 15, -7), (14, 5, 14), '#a57a41', 'stripes'), B((-4, 20, -4), (8, 3, 8), '#8f6a34', 'stripes'), B((-13, 2, -6), (4, 9, 12), RED, 'cloth'), B((9, 2, -6), (4, 9, 12), RED, 'cloth')], role='bob'),
    P('head', (0, 5, -12), [B((-5, 0, -6), (10, 9, 8), '#b7a27a', 'face:sleepy')], role='head'), *[P(f'stalk_{s}', (s * 3, 14, -15), [B((-.8, 0, -.8), (1.6, 8, 1.6), '#b7a27a', 'skin'), B((-1.6, 8, -1.6), (3.2, 3, 3.2), '#2a1c12', 'eyes')], parent='head', rot=(0, 0, s * 12), role='ear') for s in (-1, 1)]], hits=8, speed=.45, mood='calm', size=1.2, box=(1.5, 1.8), hold=(0, .2, 1.8), traits=['carries'], drops=[('slime_ball', 1, 2, .7)], voice='squeak', text='A slow mount with large pockets. Its trail shines for a day.')
mob('bellwether', 'Bellwether', quad('#e6ddc6', '#6a6460', 16, 10, 9, 'goat', '#b8a47c', 'short') + [P('bell', (0, 17, -12), [B((-2.5, -5, -2.5), (5, 5, 5), '#d0a044', 'metal'), B((-1, -6.5, -1), (2, 2, 2), '#8f6a24', 'metal'), B((-3.5, 0, -3), (7, 1.5, 7), RED, 'cloth')], role='sway')], hits=6, speed=.9, mood='calm', traits=['follows_player'], drops=[('white_wool', 1, 2, 1), ('mutton', 1, 2, 1)], voice='bell', text='The goat with the bell. Lost people follow it, so you only have to lead one goat.')
mob('hearthbird', 'Hearthbird', bird('#a8442f', '#f2c14e', 6, neck=2, crest='#e08030'), hits=2, speed=1.1, mood='shy', move='fly', drops=[('feather', 1, 2, .8)], voice='bird', text='Nests in cold fire rings. A flock overhead means an old camp below.')

_brass = '#d0a044'
mob('trunk_crab', 'Trunk Crab', [P('body', (0, 8, 0), [B((-9, 0, -6), (18, 9, 12), '#7a5230', 'wood'), *[B((x, y, z), (3, 3, 3), _brass, 'metal') for x in (-9.5, 6.5) for y in (-.5, 6.5) for z in (-6.5, 3.5)], B((-9.3, 3, -6.3), (18.6, 1.5, 12.6), STRAP, 'cloth')], role='body'),
    P('head', (0, 17, 6), [B((-9, 0, -12), (18, 5, 12), '#8a6038', 'wood'), B((-6, 4.6, -10), (12, 2, 8), '#7a5230', 'wood'), B((-1.5, -2, -12.8), (3, 4, 1.4), _brass, 'metal'), B((-6, -2.4, -11), (2, 2.4, 1), BONE, 'bone'), B((4, -2.4, -11), (2, 2.4, 1), BONE, 'bone'), B((-4, 1, -12.5), (2, 2, 1), LAMP, 'glow', True), B((2, 1, -12.5), (2, 2, 1), LAMP, 'glow', True)], rot=(14, 0, 0), role='jaw'),
    *[P(f'leg_{i}{s}', (s * 8, 9, -5 + i * 3.4), [B((0 if s > 0 else -8, 0, -.7), (8, 1.4, 1.4), WOOD2), B((7 if s > 0 else -8, -9, -.7), (1.4, 10, 1.4), WOOD2)], role='leg') for i in range(4) for s in (-1, 1)]],
    hits=4, speed=1.25, traits=['steals'], attacks=[atk('melee', 15, 45, 2.4, 1.0, 'SNAP', arc=80), atk('leap', 22, 120, 7, .8, 'MINE!', radius=2)], drops=[('brass_corner', 1, 2, .7), ('leather', 0, 2, .5)], voice='wood', gesture='bite', text='Takes what is not strapped down and runs. Hit it once and it drops everything.')
mob('heeler', 'Heeler', quad('#6a5a48', '#c9b18a', 24, 8, 7, 'dog', tail='bushy') + [P('hook', (0, 14, 2), [B((-1.5, 0, 0), (3, 9, 3), '#4a3d30', 'fur'), B((-1.5, 7, -6), (3, 3, 7), '#4a3d30', 'fur'), B((-1, 4, -6), (2, 4, 2), BONE, 'bone')], role='sway')], hits=4, speed=1.35, traits=['pack'],
    attacks=[atk('melee', 14, 40, 2.4, .9, 'NIP', arc=90, gauge=-8), atk('push', 26, 160, 5, .3, 'GET ALONG', radius=5, color='#c9b18a')], drops=[('white_wool', 1, 2, .6), ('leather', 0, 1, .4)], voice='growl', gesture='bite', text='Leaves groups alone. Herds away whoever walks by themselves.')
_hedge, _hedge2 = '#5d7042', '#4a5c34'
mob('shortcut', 'Shortcut', [P('body', (0, 0, 0), [B((-12, 26, -4), (24, 8, 8), _hedge, 'fur'), B((-8, 33, -3), (16, 4, 6), _hedge2, 'fur'), B((-5, 28, -4.6), (10, 4, 1), BONE, 'letters')], role='bob'), P('arm_r', (-12, 28, 0), [B((-5, -28, -5), (9, 32, 10), _hedge, 'fur'), B((-6, -28, -6), (11, 5, 12), '#5a4a2c', 'wood'), *[B((3, -22 + i * 6, -1), (3, 1, 1), BONE, 'bone') for i in range(4)]], role='jaw'),
    P('arm_l', (12, 28, 0), [B((-4, -28, -5), (9, 32, 10), _hedge, 'fur'), B((-5, -28, -6), (11, 5, 12), '#5a4a2c', 'wood'), *[B((-6, -20 + i * 6, -1), (3, 1, 1), BONE, 'bone') for i in range(4)]], role='jaw')], hits=6, hurts='heavy', speed=.7, box=(1.6, 2.4), traits=['ambush'],
    attacks=[atk('grab', 20, 120, 3, 1.0, 'QUICKER THIS WAY', ticks=35, color='#5d7042'), atk('melee', 18, 50, 3, .9, 'CLACK', arc=120)], drops=[('briar_wood', 1, 3, .9), ('stick', 1, 3, .5)], voice='wood', gesture='grab', text='Looks like a quicker way. A real gap has wheel ruts.')
_spikes = [B((x * 5.5 - .75, y * 5.5 + 5.25, z * 5.5 - .75), (1.5, 1.5, 1.5), '#c9b18a', 'bone') for x, y, z in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, 0, 1), (0, 0, -1), (.75, .75, 0), (-.75, .75, 0), (0, .75, .75), (0, .75, -.75), (.75, 0, .75), (-.75, 0, -.75), (.75, 0, -.75), (-.75, 0, .75))]
mob('burr', 'Burr', [P('body', (0, 0, 0), [B((-5, 1, -5), (10, 10, 10), '#7a5a3a', 'fur'), *_spikes, B((-2.5, 6, -5.6), (1.5, 2, 1), LAMP, 'glow', True), B((1, 6, -5.6), (1.5, 2, 1), LAMP, 'glow', True)], role='spin')], hits=3, hurts='light', speed=1.2, move='roll', box=(.7, .75),
    attacks=[atk('leap', 16, 60, 5, .8, 'STICK', radius=1.5, effect='slowness:3:1', gauge=-15)], drops=[('burr_hook', 1, 2, .7)], voice='squeak', gesture='charge', text='Sticks. Every one of them slows you down. Running water washes them off.')
_seg = lambda n, z, s: P(n, (0, 0, z), [B((-s, 0, -4.5), (2 * s, s * 1.2, 9), '#8a6a4c', 'scales'), B((-s - .6, 0, -2), (2 * s + 1.2, s * 1.3, 3), '#6e523a', 'scales')], role='sway')
mob('treadworm', 'Treadworm', [P('head', (0, 0, -14), [B((-6, 0, -8), (12, 10, 10), '#9a7856', 'scales'), B((-4, 2, -8.6), (8, 6, 1), '#2a1812'), *[B((x, y, -9.4), (1.5, 2, 1), BONE, 'bone') for x, y in ((-4, 2), (-1, 2), (2, 2), (-3, 6), (0, 6), (2.5, 6))]], role='head'), _seg('body', -5, 6), _seg('s2', 4, 5.4), _seg('s3', 12, 4.4), _seg('s4', 19, 3)],
    hits=5, hurts='heavy', speed=1.0, box=(1.0, .8), traits=['ambush'], attacks=[atk('leap', 24, 80, 8, 1.0, 'THUMP THUMP', radius=2.5, color='#8a6a4c'), atk('slam', 26, 140, 4, .8, 'CRUNCH', radius=4)], drops=[('leather', 1, 2, .8), ('treadwool', 0, 1, .4)], voice='growl', gesture='bite', text='Feels even footsteps through the ground and bites from below. Break step.')
mob('gleaner', 'Gleaner', [P('body', (0, 22, 0), [B((-1, -4, -1), (2, 24, 2), WOOD2, 'wood'), B((-1.5, 18, -1.5), (3, 4, 3), BONE, 'bone')], role='bob'), *[P(f'wing_{i}', (0, 40, 0), [B((0 if s else -1, -18, -5) if i < 2 else (-5, -18, 0 if s else -1), (1, 17, 10) if i < 2 else (10, 17, 1), '#4a4452' if i % 2 else '#5c5566', 'cloth')], rot=((0, 0, 14 if s else -14) if i < 2 else (-14 if s else 14, 0, 0)), role='wing') for i, s in ((0, 0), (1, 1), (2, 0), (3, 1))],
    P('head', (0, 20, 0), [B((-3, -4, -3), (6, 5, 6), '#3a3542', 'feathers'), B((-1, -3, -9), (2, 2, 6), LAMP, 'bone'), B((-3.4, -2, -2), (1, 2, 2), '#ff7040', 'glow', True), B((2.4, -2, -2), (1, 2, 2), '#ff7040', 'glow', True)], role='head'), *[P(f'leg_{n}', (s * 1.6, 17, 0), [B((-.5, -17, -.5), (1, 18, 1), '#c9a24a', 'bone'), B((-1.5, -17, -3), (3, 1, 4), '#c9a24a', 'bone')], role='leg') for s, n in ((-1, 'r'), (1, 'l'))]],
    hits=3, speed=1.15, move='fly', box=(.8, 2.4), attacks=[atk('leap', 24, 90, 12, 1.0, 'FWUMP', radius=2.5, color='#5c5566')], drops=[('feather', 1, 3, .9)], voice='bird', gesture='spit', text='An umbrella that dives on whatever has stood still for three seconds.')
_boot = lambda s, n: P(f'leg_{n}', (s * 3.4, 10, 0), [B((-2.5, -10, -2.5), (5, 10, 5), '#5a3b28', 'cloth'), B((-3, -10, -7), (6, 4, 10), '#4a2f20', 'cloth'), B((-3, -10.2, -7), (6, 1, 10), '#2a1c14'), B((-2.8, -1, -2.8), (5.6, 1.6, 5.6), '#7a5236', 'cloth'), B((-1, -7, -3.4), (2, 6, 1), '#c8b080', 'cloth')], role='leg')
mob('empty_boots', 'Empty Boots', [_boot(-1, 'r'), _boot(1, 'l')], hits=4, speed=1.2, box=(.8, .9), attacks=[atk('melee', 14, 40, 2.2, 1.0, 'KICK', arc=80), atk('push', 22, 130, 3.5, .7, 'OUT', radius=3.5)], drops=[('hobnail', 1, 4, .9), ('leather', 0, 2, .5)], voice='wood', gesture='charge', text='Joins the end of the line. Ask where it is from.')
mob('detour', 'Detour', [P('body', (0, 1, 0), [B((-2, 0, -4), (4, 1.4, 16), '#f7f5ef', 'chalk'), B((-7, 0, -7), (14, 1.4, 3), '#f7f5ef', 'chalk'), B((-5, 0, -10), (10, 1.4, 3), '#f7f5ef', 'chalk'), B((-2.5, 0, -13), (5, 1.4, 3), '#5a8ad0', 'chalk')], role='bob'), *[P(f'leg_{n}', (s * 4, 1.5, 6), [B((-1.5, -1.5, -3), (3, 1.5, 5), '#5a8ad0', 'chalk')], role='leg') for s, n in ((-1, 'r'), (1, 'l'))]],
    hits=3, hurts='light', speed=1.1, box=(.9, .4), traits=['back_weak'], attacks=[atk('custom', 16, 70, 2.2, .4, 'THIS WAY', hook='detour', color='#5a8ad0')], drops=[('minecraft:paper', 0, 2, .5)], voice='paper', gesture='charge', text='A chalk arrow with two feet. Step on it and you stand somewhere you already were.')

mob('strap_cutter', 'Strap Cutter', person('#c49a74', '#2a2024', '#4a5a4a', '#3a3230', style='rags', hat=('goggles', '#8fd0e0'), hair_style='short', extra=[P('shears', (9, 14, -5), [B((-1, -2, -14), (2, 2, 16), '#9aa0aa', 'metal'), B((-1, 1, -13), (2, 2, 15), '#c4cad2', 'metal'), B((-1.5, -4, 1), (3, 3, 5), RED, 'cloth'), B((-1.5, 2, 1), (3, 3, 5), RED, 'cloth')], rot=(20, 0, 0), role='sway'), P('coil', (0, 16, 3), [B((-5, -4, 0), (10, 10, 3), '#c8b080', 'cloth'), B((-2, -1, 2), (4, 4, 2), '#8a7348', 'cloth')], role='bob')]),
    hits=4, speed=1.25, move='climb', traits=['climbs'], box=(.7, 1.9), attacks=[atk('melee', 16, 44, 2.6, 1.0, 'SNIP', arc=90), atk('leap', 24, 120, 8, .9, 'LOOSE!', radius=2)], drops=[('string', 1, 3, .8), ('hobnail', 0, 2, .5), ('coin', 0, 2, .5)], voice='squeak', gesture='throw', text='Used to walk with the line. Believes everybody should be let go, whether or not they are holding on.')
mob('kite_thief', 'Kite Thief', [P('kite', (0, 34, 2), [B((-22, 0, -7), (22, 1.4, 16), RED, 'stripes'), B((0, 0, -7), (22, 1.4, 16), LAMP, 'stripes'), B((-3, .4, -14), (6, 1.4, 26), BONE, 'cloth'), B((-24, -.4, -1), (48, 2, 2), WOOD, 'wood')], role='wing'), P('body', (0, 16, 0), [B((-3.5, 0, -2.5), (7, 10, 5), '#50738a', 'cloth'), B((-4, 0, -3), (8, 2, 6), STRAP, 'cloth')], role='body'), P('head', (0, 26, 0), [B((-3.5, 0, -3.5), (7, 7, 7), '#b98a62', 'face:angry'), B((-4, 4, -4), (8, 2, 8), RED, 'cloth')], role='head'),
    *[P(f'arm_{n}', (s * 4.4, 25, 0), [B((-1.2, 0, -1.2), (2.4, 10, 2.4), '#50738a', 'cloth')], rot=(0, 0, -s * 14), role='bob') for s, n in ((-1, 'r'), (1, 'l'))], *[P(f'leg_{n}', (s * 1.9, 16, 0), [B((-1.6, -11, -1.6), (3.2, 12, 3.2), '#4a4038', 'cloth')], rot=(-26, 0, 0), role='leg') for s, n in ((-1, 'r'), (1, 'l'))], P('hook', (0, 10, -4), [B((-.5, -14, -.5), (1, 14, 1), '#c8b080', 'cloth'), B((-2, -17, -.8), (4, 3, 1.6), '#9aa0aa', 'metal')], role='sway')],
    hits=3, speed=1.25, move='fly', box=(1.1, 2.0), traits=['steals'], attacks=[atk('leap', 22, 80, 13, .9, 'SWOOP', radius=2.4, color=RED), atk('shoot', 20, 90, 16, .6, 'HOBNAIL!', look='hobnail', count=3, spread=16, arc=True)], drops=[('kite_red', 1, 2, .6), ('string', 1, 2, .7), ('coin', 0, 2, .5)], voice='bird', gesture='throw', text='Borrows things from above. Gives them back when hit with something.')
mob('grit', 'Grit', [*[P(f'swirl_{i}', (0, 2 + i * 6, 0), [B((-w, 0, -w), (2 * w, 5, 2 * w), c, 'cloth'), B((w - 1, 1, -2), (4, 2, 4), '#e8c083', 'cloth')], role='spin') for i, (w, c) in enumerate(((3, '#a8783e'), (5, '#b98b4e'), (7.5, '#c79452'), (9, '#b98b4e'), (7, '#8a6434')))], P('head', (0, 33, 0), [B((-5, 0, -5), (10, 9, 10), '#2a1c14', 'cloth'), B((-3.6, 4, -5.6), (2, 2.4, 1), '#ffd27a', 'glow', True), B((1.6, 4, -5.6), (2, 2.4, 1), '#ffd27a', 'glow', True), B((-7, 8, -7), (14, 1.4, 14), '#4a3a2c', 'cloth'), B((-4, 9, -4), (8, 5, 8), '#4a3a2c', 'cloth')], role='head'),
    *[P(f'arm_{n}', (s * 9, 27, 0), [B((-1.4, -14, -1.4), (2.8, 15, 2.8), '#6a4e30', 'cloth'), B((-2.4, -19, -2), (4.8, 6, 4), '#8a6434', 'cloth')], rot=(18, 0, s * 10), role='arm') for s, n in ((-1, 'r'), (1, 'l'))]],
    hits=5, speed=1.1, move='float', box=(1.1, 2.8), attacks=[atk('melee', 18, 50, 2.8, 1.0, 'SCOUR', arc=120), atk('pull', 26, 140, 10, .3, 'HUSH', radius=10, color='#c79452'), atk('cone', 22, 110, 6, .7, 'PFFF', angle=60, effect='blindness:3:0', gauge=-20)], drops=[('shelf_dust', 1, 3, .8), ('coin', 1, 3, .6), ('treadwool', 0, 1, .4)], voice='growl', gesture='grab', text='What a dust storm keeps of the people it meets: the hat, mostly.')
mob('hurrybeast', 'Hurrybeast', quad('#c98a4a', '#6a4a2c', 20, 12, 17, 'horse', '#e6dcc2', 'bushy') + [P('mane', (0, 34, -8), [B((-1.5, 0, -2), (3, 6, 12), BONE, 'fur')], role='sway')], hits=5, speed=1.7, mood='shy', size=1.15, box=(1.3, 2.1), drops=[('leather', 1, 2, .8), ('mutton', 1, 2, .8)], voice='growl', gesture='charge', text='Always in a herd, always late. If a hundred of them come your way, get out of it. Or get on.')
mob('storm_giant', 'Somebody Large', [*[P(f'leg_{n}', (s * 13, 96, 0), [B((-7, -56, -7), (14, 58, 14), '#5a5048', 'cloth'), B((-8, -60, -8), (16, 6, 16), '#4a4038', 'cloth'), B((-5, -92, -5), (10, 34, 10), '#8a7058', 'skin'), B((-7, -96, -17), (14, 6, 24), '#8a7058', 'skin'), *[B((-7 + i * 3, -96, -20), (2.4, 4, 4), '#9c8066', 'skin') for i in range(5)]], role='leg') for s, n in ((-1, 'r'), (1, 'l'))], P('body', (0, 96, 0), [B((-22, 0, -11), (44, 40, 22), '#5a5048', 'cloth')], role='body')],
    hits=5000, mood='calm', move='still', size=7.5, box=(3, 40), voice='growl', text='You saw two legs. You did not see the rest. Nobody has.')
_RACE = (('thursday', 'Thursday', RED), ('gravy', 'Gravy', '#b98528'), ('second_wind', 'Second Wind', '#50738a'), ('auntie', 'Auntie', '#7b5a8a'), ('landslide', 'Landslide', '#6f8350'), ('yours', 'Yours, Somehow', BONE))
for _i, (_k, _n, _c) in enumerate(_RACE):
    _h = ('#8f7a62', '#a89274', '#75624d', '#9a8a7a', '#6a5a4a', '#b09a7c')[_i]
    mob(f'racer_{_k}', _n, amble(_h, shade(_h, .8), shade(_h, 1.3), harness=True) + [P('saddle', (0, 34, 0), [B((-9, 0, -8), (18, 3, 16), _c, 'cloth'), B((-13, -14, -7), (3, 15, 14), _c, 'cloth'), B((10, -14, -7), (3, 15, 14), _c, 'cloth'), B((-14, -8, -4), (1, 7, 8), BONE, 'letters'), B((13, -8, -4), (1, 7, 8), BONE, 'letters'), B((-1, 3, 12), (2, 24, 2), WOOD, 'wood'), B((-1, 18, 14), (1.4, 9, 14), _c, 'cloth')], parent='body')], hits=200, mood='calm', size=1.25, box=(2.6, 3.3), voice='growl', gesture='charge', text='Runs in the Hundred-Leg Stakes.')

# --- minibosses -------------------------------------------------------------------------------------------------------
_post = lambda x: [B((x - 5, 0, -5), (10, 34, 10), '#b8b2a2', 'stone'), B((x - 6, 0, -6), (12, 4, 12), '#8f897a', 'stone'), B((x - 6, 32, -6), (12, 3, 12), '#8f897a', 'stone')]
miniboss('turnpike', 'Two Posts and a Bar', 'They walked away from the Toll House and kept the job', tip='Its front is armoured. Run round it and hit it from behind.', body=[P('post_r', (-22, 3, 0), [B((b['o'][0] + 22, b['o'][1] - 3, b['o'][2]), b['s'], b['color'], b['pattern']) for b in _post(-22)] + [B((-2, 26, -5.6), (4, 4, 1), LAMP, 'glow', True)], role='leg'), P('post_l', (22, 3, 0), [B((b['o'][0] - 22, b['o'][1] - 3, b['o'][2]), b['s'], b['color'], b['pattern']) for b in _post(22)] + [B((-2, 26, -5.6), (4, 4, 1), LAMP, 'glow', True)], role='leg'),
    P('arm_bar', (-22, 24, -7), [*[B((i * 8, -2.5, -2), (8, 5, 4), RED if i % 2 else BONE, 'wood') for i in range(6)], B((14, 2.5, -2.5), (16, 8, 1), BONE, 'letters')], role='arm')], hits=45, size=1.5, box=(3.4, 3.4), speed=.7, arena=14, traits=['front_armour'],
    attacks=[atk('slam', 30, 70, 5, 1.0, 'PAY', radius=5, rings=1), atk('lines', 26, 100, 12, .9, 'NO THROUGH ROAD', count=3, length=14, width=2), atk('charge', 30, 140, 14, 1.0, 'TOLL', length=14)], first=[('toll_bar', 1), ('brass_corner', 4)], drops=[('toll_bar', 1, 1, .12), ('treadwool', 2, 4, 1), ('brass_corner', 1, 3, 1)], start='"Papers. Purpose. Payment."', end='The bar lifts. It stays up.', voice='stone',
    encore=[atk('beam', 34, 150, 14, 1.0, 'FULL SWING', length=13, sweep=300, ticks=46, color=RED), atk('rain', 30, 120, 18, .8, 'SMALL CHANGE', count=12, radius=11, look='gold_block')], text='Two posts and a bar. Its back never learned to refuse anybody.')
miniboss('drover', 'The Drover', 'It only wants everybody together. It decides who everybody is', tip='Step sideways when it charges, and stay out of the space in front of it when it cracks the whip. Hit it right after that.', body=quad('#4f4335', '#b8a47c', 34, 15, 15, 'dog', tail='long') + [P('hook', (0, 28, 2), [B((-2.5, 0, 0), (5, 15, 5), '#3a3027', 'fur'), B((-2.5, 12, -11), (5, 5, 12), '#3a3027', 'fur'), B((-1.5, 6, -11), (3, 7, 3), BONE, 'bone')], role='sway'), P('whip', (0, 26, 17), [B((-1, -1, 0), (2, 2, 30), STRAP, 'cloth'), B((-1.5, -1.5, 28), (3, 3, 6), RED, 'cloth')], rot=(-18, 0, 0), role='tail')],
    hits=45, size=1.4, box=(2.0, 2.6), speed=1.3, arena=18, attacks=[atk('charge', 26, 80, 16, 1.0, 'MOVE ALONG', length=16, speed=1.4), atk('cone', 28, 90, 7, .9, 'CRACK', angle=80, gauge=-15), atk('summon', 30, 260, 16, 0, 'HERE BOYS', mob='heeler', count=1), atk('melee', 16, 40, 3, .8, 'NIP')], first=[('treadwool', 4)], drops=[('white_wool', 2, 5, 1), ('leather', 2, 4, 1)], start='It walks round you once, counting.', end='It lies down and puts its nose on its paws. Finally, everyone is in one place.', voice='growl',
    encore=[atk('summon', 26, 300, 20, 0, 'ALL OF YOU', mob='heeler', count=1), atk('safe', 60, 260, 24, 1.1, 'BUNCH UP', gaps=2, radius=18, color='#c9b18a')], text='A Heeler as big as a horse.')
miniboss('cartbreaker', 'Cartbreaker', 'It has eaten four carts and still has the wheels', tip='Step sideways when it charges. It bites into the ground and is stuck for a moment: hit it then.', body=[P('head', (0, 2, -40), [B((-13, 0, -14), (26, 21, 18), '#9a7856', 'scales'), B((-9, 4, -14.6), (18, 13, 1), '#2a1812'), *[B((-9 + i * 4, 4 + (i % 2) * 9, -16.5), (3, 4, 3), BONE, 'bone') for i in range(5)], B((-11, 17, -15), (4, 4, 2), LAMP, 'glow', True), B((7, 17, -15), (4, 4, 2), LAMP, 'glow', True)], role='head'),
    *[P(n, (0, 2, z), [B((-w / 2, 0, -9), (w, w * .72, 18), '#8a6a4c', 'scales'), B((-w / 2 - 1, 0, -4), (w + 2, w * .78, 6), '#6e523a', 'scales'), *([B((w / 2 - 1, 3, -6), (3, 12, 12), WOOD, 'wood'), B((-w / 2 - 2, 3, -6), (3, 12, 12), WOOD, 'wood')] if i % 2 else [])], role='sway') for i, (n, z, w) in enumerate((('body', -20, 25), ('s2', -3, 24), ('s3', 14, 21), ('s4', 30, 17), ('s5', 44, 11)))]],
    hits=50, size=1.2, box=(2.4, 1.8), speed=.9, arena=18, traits=['stuck_after_charge'], attacks=[atk('leap', 30, 80, 14, 1.1, 'BELOW YOU', radius=4, color='#8a6a4c'), atk('charge', 28, 110, 16, 1.0, 'RUMBLE', length=18), atk('slam', 30, 130, 6, .9, 'DUM DUM DUM', radius=6, rings=2), atk('shoot', 24, 100, 16, .7, 'PTOO', look='cobblestone', count=5, spread=40, arc=True)],
    first=[('fourth_wheel', 1), ('hobnail', 8)], drops=[('fourth_wheel', 1, 1, .12), ('leather', 3, 6, 1), ('treadwool', 1, 3, 1)], start='Under your feet something is keeping time.', end='It coughs up four wheels, a brake and somebody\'s good hat.', voice='growl',
    encore=[atk('shoot', 26, 110, 22, .9, 'HAVE A WHEEL', look='packing_crate', count=9, spread=360, arc=True), atk('leap', 24, 60, 18, 1.0, 'AGAIN', radius=5, color='#8a6a4c')], text='It listens to the drum. When it has bitten into the ground, hit it.')
miniboss('second_lamp', 'The Second Lamp', 'There should be one lamp at the tail', tip='Its lamp pulls you into its mouth. When it says COME AND SEE, run away from the lamp. Hit it from the side or from behind.', body=[P('body', (0, 10, 0), [B((-11, 0, -12), (22, 15, 34), '#2b2f38', 'skin'), B((-8, 14, -6), (16, 5, 22), '#23262e', 'skin'), *[B((-1, 18, -4 + i * 7), (2, 6 - i, 5), '#3b414d', 'skin') for i in range(4)]], role='body'), P('head', (0, 16, -12), [B((-12, -3, -16), (24, 11, 17), '#2b2f38', 'skin'), *[B((-11 + i * 4.4, -6, -15.4), (2, 4, 2), BONE, 'bone') for i in range(6)], B((-9, 5, -16.6), (3, 3, 1), '#c9d6d8', 'eyes'), B((6, 5, -16.6), (3, 3, 1), '#c9d6d8', 'eyes')], role='head'),
    P('jaw', (0, 11, -12), [B((-11.5, -6, -17), (23, 6, 18), '#23262e', 'skin'), *[B((-10 + i * 4.4, 0, -16.6), (2, 4, 2), BONE, 'bone') for i in range(5)]], rot=(-16, 0, 0), role='jaw'), P('lure', (0, 24, -20), [B((-1, 0, -1), (2, 14, 2), '#23262e'), B((-1, 13, -16), (2, 2, 16), '#23262e'), B((-3, 4, -18), (6, 8, 6), LAMP, 'glow', True), B((-3.5, 12, -18.5), (7, 2, 7), WOOD2, 'metal'), B((-3.5, 3, -18.5), (7, 1.4, 7), WOOD2, 'metal')], role='sway'),
    *[P(f'leg_{i}{s}', (s * 10, 11, z), [B((-2.5, -11, -2.5), (5, 12, 5), '#23262e', 'skin'), B((-3.5, -11, -6), (7, 2, 9), '#3b414d', 'skin')], role='leg') for i, z in enumerate((-6, 16)) for s in (-1, 1)]],
    hits=45, size=1.4, box=(2.2, 2.6), speed=1.0, arena=16, attacks=[atk('melee', 20, 50, 4, 1.1, 'GULP', arc=100), atk('pull', 28, 130, 12, .4, 'COME AND SEE', radius=12, color=LAMP), atk('dark', 24, 260, 16, 0, 'OUT', ticks=70), atk('leap', 28, 100, 12, 1.0, 'SPLASH', radius=3.5)], first=[('one_lamp_too_many', 1), ('amber_lamp', 6)], drops=[('one_lamp_too_many', 1, 1, .12), ('treadwool', 2, 4, 1), ('lantern_reed', 2, 6, 1)], start='You count the lamps at the tail. You count them again.', end='The lamp goes on burning. Wick would like it, please.', voice='growl',
    encore=[atk('pull', 24, 90, 18, .5, 'LOOK LOOK LOOK', radius=18, color=LAMP), atk('grab', 24, 150, 4.5, 1.2, 'GULP', ticks=50)], text='If you count two lamps, one of them hangs from a jaw.')
miniboss('left_luggage', 'Left Luggage', 'Nobody ever came back for it', tip='Its doors are armoured. Right-click it to knock: the doors open for five seconds. Hit it then.', body=[P('body', (0, 12, 0), [B((-13, 0, -7), (26, 40, 15), '#6e4a2c', 'wood'), B((-15, 39, -9), (30, 4, 19), WOOD2, 'wood'), B((-15, -2, -9), (30, 4, 19), WOOD2, 'wood'), B((-11, 3, -7.4), (22, 35, 1), '#1c1210'), *[B((x, y, -8.2), (3, 3, 3), BONE, 'bone') for x in (-10, -5, 0, 5) for y in (4, 33)], B((-9, 44, -5), (13, 8, 9), RED, 'cloth'), B((-6, 52, -4), (9, 6, 7), '#50738a', 'cloth'), B((6, 43, -5), (6, 7, 8), '#a8814f', 'wood')], role='body'),
    P('door_r', (-13, 14, -8), [B((0, 0, -1.5), (13, 36, 2), '#8a6038', 'wood'), B((10, 17, -3), (2, 3, 2), _brass, 'metal'), B((3, 22, -2.2), (6, 8, 1), LAMP, 'glow', True)], rot=(0, 34, 0), role='jaw'), P('door_l', (13, 14, -8), [B((-13, 0, -1.5), (13, 36, 2), '#8a6038', 'wood'), B((-12, 17, -3), (2, 3, 2), _brass, 'metal'), B((-9, 22, -2.2), (6, 8, 1), LAMP, 'glow', True)], rot=(0, -34, 0), role='jaw'),
    *[P(f'leg_{i}', (x, 12, z), [B((-2, -12, -2), (4, 13, 4), WOOD2, 'wood'), B((-3, -12, -3.5), (6, 3, 6), WOOD, 'wood')], role='leg') for i, (x, z) in enumerate(((-10, -4), (10, -4), (-10, 5), (10, 5)))]],
    hits=48, size=1.3, box=(2.0, 3.8), speed=.9, arena=15, traits=['knock'], attacks=[atk('shoot', 22, 70, 16, .8, 'UNPACK', look='brass_corner', count=5, spread=50, arc=True), atk('grab', 24, 150, 3.5, 1.0, 'FOLD', ticks=35), atk('slam', 30, 110, 6, 1.0, 'WHUMP', radius=6, rings=1), atk('summon', 30, 300, 16, 0, 'HAND BAGGAGE', mob='trunk_crab', count=1)], first=[('leather', 8)], drops=[('white_wool', 3, 6, 1), ('brass_corner', 2, 4, 1)], start='A tag on its handle: BACK IN A MINUTE.', end='The doors open. Everything anybody ever threw at it falls out, neatly folded.', voice='wood', gesture='grab',
    encore=[atk('safe', 56, 240, 22, 1.0, 'STAND CLEAR OF THE DOORS', gaps=3, radius=16, color='#8a6038'), atk('shoot', 26, 90, 18, .8, 'EVERYTHING MUST GO', look='brass_corner', count=14, spread=360, arc=True)], text='It swallows. When it opens its doors to do so, hit what is inside.')

miniboss('loose_nell', 'Nell Loose-Ends', 'She lets everybody go', tip='Step off the red lines before they cut. When it says BEHIND YOU, turn round and hit her.', body=stilt('#b98a62', '#3a3a44', RED, '#9aa0aa') + [P('cape', (0, 30, 3), [B((-6, -22, 0), (12, 23, 1.4), RED, 'cloth'), B((-7, -26, .2), (4, 6, 1.4), RED, 'cloth'), B((2, -25, .2), (4, 5, 1.4), RED, 'cloth')], rot=(-10, 0, 0), role='sway'), *[P(f'blade_{n}', (s * 6, 15, -3), [B((-1, -3, -26), (2, 5, 24), '#c4cad2', 'metal'), B((-1.2, -4, -4), (2.4, 7, 5), '#d0a044', 'metal'), B((-1.4, -5, 1), (2.8, 9, 6), RED, 'cloth')], parent=f'arm_{n}', rot=(-14, 0, 0)) for s, n in ((-1, 'r'), (1, 'l'))], P('goggles', (0, 36, -5), [B((-3.4, 0, -.8), (3, 3, 1), '#8fd0e0', 'glow', True), B((.4, 0, -.8), (3, 3, 1), '#8fd0e0', 'glow', True)], parent='head')],
    hits=45, size=1.25, box=(1.3, 3.0), speed=1.35, arena=20, music='miniboss', attacks=[atk('charge', 24, 70, 14, 1.0, 'SNIP', length=13, speed=1.7), atk('melee', 16, 36, 3.6, .9, 'SNAP', arc=110), atk('lines', 28, 110, 18, .9, 'CUT HERE', count=4, length=16, width=2, color=RED), atk('leap', 26, 100, 16, 1.0, 'LET GO!', radius=4), atk('blink', 16, 130, 16, 0, 'BEHIND YOU')],
    first=[('loose_ends', 1), ('string', 12)], drops=[('loose_ends', 1, 1, .12), ('treadwool', 2, 4, 1), ('string', 4, 9, 1)], start='"Four little knots, and a whole town hangs from them. Do you not find that SAD?"', end='"Fine. Hold on to each other, then." She steps off the edge. A kite opens.',
    encore=[atk('summon', 24, 260, 20, 0, 'EVERYBODY LOOSE', mob='strap_cutter', count=1), atk('beam', 30, 140, 14, .9, 'SCISSORS', length=12, sweep=360, ticks=40, color='#c4cad2')], voice='squeak', gesture='throw', text='Captain of the Unhitched. Once tied to somebody. Does not say who.')

# --- bosses -----------------------------------------------------------------------------------------------------------
boss('number_six', 'Number Six', 'The Map House', tip='Run beside her, not in front of her, and hit her. When she says WALK, stop hitting: walk in front of her without running until she follows, about 12 seconds.', body=amble('#8a7a68', '#6a5a4a', '#b5a286', harness=True) + house('map') + [P('rope', (0, 40, 24), [B((-.6, -1, 0), (1.2, 1.2, 26), '#c8b080', 'cloth'), B((-1.4, -1.8, 25), (2.8, 2.8, 4), RED, 'cloth')], rot=(20, 0, 0), role='tail'), P('whirl', (0, 44, 0), [B((-.5, 0, -.5), (1, 1, 1), WOOD2)], parent='body', role='spin'),
     P('sheets', (0, 0, 0), [B((round(20 * math.cos(i * .785), 1) - 3, i * 7 % 17 - 6, round(20 * math.sin(i * .785), 1) - 3), (7, .8, 6), BONE, 'letters') for i in range(8)], parent='whirl', role='extra:maps'),
     P('wreckage', (0, 34, 0), [B((-14, 14, -10), (3, 3, 26), WOOD2, 'wood'), B((10, 2, -14), (6, 11, 1.4), '#50738a', 'wood'), B((-15, 3, -15), (5, 9, 1.4), '#50738a', 'wood'), B((-3, 24, -12), (3, 9, 3), WOOD2, 'wood')], parent='body', role='extra:broken')],
     hits=150, size=2.6, box=(4.6, 7.5), speed=1.2, arena=48, mercy=True, music='boss_last_migration', voice='growl', gesture='charge', traits=['shoves'], phases=[
         phase(1.0, [atk('custom', 20, 30, 60, .8, 'KEEP UP', hook='lap'), atk('slam', 34, 90, 9, 1.0, 'SIX STEPS', radius=9, rings=3), atk('push', 26, 120, 8, .7, 'CREAK', radius=8, color=OCHRE), atk('shoot', 28, 110, 24, .8, 'BANG BANG', look='packing_crate', count=5, spread=60, arc=True)], say='Shutters bang. Every lamp in the house is lit.'),
         phase(.6, [atk('custom', 20, 40, 60, .8, 'KEEP UP', hook='lap'), atk('rain', 30, 100, 24, .8, 'LOOSE MAPS', count=9, radius=12, look='blank_ground'), atk('summon', 30, 320, 30, 0, 'WHO IS THAT', mob='empty_boots', count=1), atk('slam', 32, 90, 9, 1.0, 'SIX STEPS', radius=9, rings=3), atk('charge', 32, 130, 24, 1.0, 'BOLT', length=22, speed=1.5)], say='Ninety maps come loose and look for a face.'),
         phase(.22, [atk('custom', 30, 20, 80, 0, 'WALK', hook='lead', color=LAMP)], say='She is not angry. She thinks that stopping means losing somebody. Walk in front of her. Slowly.')],
     start='Wen, from the rocks: "That\'s my house. Don\'t you hurt her. STOP her."', end='She kneels. Wen, hand on her neck: "There, girl. You can put it down."', first=[('milestone', 2), ('back_door', 1), ('law_piece', 1)], drops=[('milestone', 1, 1, 1), ('back_door', 1, 1, .12), ('treadwool', 3, 6, 1), ('cutting', 1, 1, .6)],
    encore=[atk('rain', 30, 110, 40, .9, 'FURNITURE', count=16, radius=18, look='packing_crate'), atk('charge', 26, 70, 30, 1.1, 'SHE SAW SOMETHING', length=28, speed=1.9), atk('slam', 30, 100, 14, 1.0, 'TWELVE STEPS', radius=14, rings=5)], text='The sixth house, still on its amble. She has been running for thirty years.')

_sheet, _sheet2, _mark = '#f4f1e8', '#e6e1d3', '#c0392b'


def follower(bare=True):
    """A town's worth of furniture under one sheet. The front stands up like somebody very tall who has been covered. bare: with what the phases uncover."""
    ex = lambda name, at, boxes, parent, rot=(0, 0, 0): [P(f'x_{name}{"_r" if at[0] < 0 else ""}', at, boxes, parent=parent, rot=rot, role=f'extra:{name}')] if bare else []
    out = [P('body', (0, 0, 0), [B((-17, 3, -14), (34, 17, 30), _sheet, 'cloth'), B((-12, 19, -9), (13, 9, 14), _sheet, 'cloth'), B((3, 19, -4), (8, 15, 8), _sheet2, 'cloth'), B((-18, 0, -15), (36, 5, 32), _sheet2, 'cloth'), *[B((s * 18 - .5, 1, -12 + i * 8), (1, 1.5, 4), _mark, 'chalk') for i in range(3) for s in (-1, 1)]], role='body'),
           P('front', (0, 12, -14), [B((-14, -10, -18), (28, 16, 20), _sheet, 'cloth'), B((-16, -12, -19), (32, 4, 22), _sheet2, 'cloth'), B((-9, 6, -13), (18, 14, 14), _sheet, 'cloth'), B((-6.5, 20, -11), (13, 12, 11), _sheet, 'cloth'), B((-4.5, 32, -10), (9, 5, 9), _sheet2, 'cloth'), B((-10, 18, -9), (3.6, 4, 8), _sheet2, 'cloth'), B((6.4, 18, -9), (3.6, 4, 8), _sheet2, 'cloth'), B((-6.6, 25, -11.4), (13.2, 1.2, 1), _mark, 'chalk'), *[B((-14 + i * 6, -6, -18.5), (4, 1, 1), _mark, 'chalk') for i in range(5)], B((-14, -3, -18.5), (28, 1, 1), _mark, 'chalk')], role='head'),
           P('mid', (0, 0, 16), [B((-15, 3, -3), (30, 15, 26), _sheet, 'cloth'), B((-16, 0, -4), (32, 4, 28), _sheet2, 'cloth'), B((-3, 17, 2), (6, 18, 6), _sheet, 'cloth'), B((-10, 17, 11), (18, 5, 8), _sheet2, 'cloth')], role='sway'),
           P('end', (0, 0, 40), [B((-11, 2, -3), (22, 11, 22), _sheet, 'cloth'), B((-13, 0, -4), (26, 3, 27), _sheet2, 'cloth'), B((-8, 0, 20), (16, 2, 18), _sheet2, 'cloth')], role='sway')]
    for i, (x, z, r) in enumerate(((-15, -10, 6), (15, -10, -6), (-14, 6, 8), (14, 6, -8), (-13, 22, 6), (13, 22, -6), (-10, 44, 8), (10, 44, -8))):   # far too many furniture legs
        out.append(P(f'leg_{i}{"r" if x < 0 else "l"}', (x, 6, z), [B((-1.2, -6, -1.2), (2.4, 7, 2.4), WOOD2, 'wood'), B((-1.8, -6, -1.8), (3.6, 1.6, 3.6), WOOD, 'wood')], rot=(0, 0, r), role='leg'))
    out += ex('maw', (0, 24, -26), [B((-5.6, -14, .4), (11.2, 14, 1), '#0b0a0f'), B((-4.4, -25, -5.4), (8.8, 11, 1), '#0b0a0f'), *[B((-5.4 + i * 2.3, -3 - (i % 2) * 1.4, -.4), (1.8, 3.4, 1), BONE, 'letters') for i in range(5)], *[B((-5 + i * 2.3, -14, -.4), (1.8, 3 + i % 2, 1), BONE, 'letters') for i in range(5)], B((-3.4, 3, -1), (1.6, 1.6, 1), '#ff3a28', 'glow', True), B((1.8, 3, -1), (1.6, 1.6, 1), '#ff3a28', 'glow', True)], 'front')
    ex_post = lambda x, y, z, h, c: [B((x - .8, y, z - .8), (1.6, h, 1.6), WOOD2, 'wood'), B((x - 7, y + h - 6, z - 1.4), (14, 4, 1), c, 'letters'), B((x - 4, y + h - 12, z + .6), (12, 4, 1), BONE, 'letters')]
    out += ex('signs', (0, 0, 0), [*ex_post(-12, 18, 0, 26, '#b0503a'), *ex_post(11, 18, 10, 30, '#50738a'), *ex_post(-2, 30, 4, 20, '#d0a044'), B((-16, 19, -10), (8, 12, 5), '#b8b2a2', 'stone'), B((8, 18, -12), (9, 9, 6), '#8f897a', 'letters')], 'body')
    out += ex('signs2', (0, 0, 16), [*ex_post(-8, 16, 4, 28, '#6f8350'), *ex_post(9, 16, 16, 22, '#b0503a'), B((-2, 16, 14), (10, 14, 5), '#b8b2a2', 'stone')], 'mid')
    for s_, n in ((-1, 'r'), (1, 'l')): out += ex('arms', (s_ * 14, 26, -20), [B((-1.4, -26, -1.4), (2.8, 27, 2.8), WOOD2, 'wood'), B((-1, -30, -20), (2, 2, 22), WOOD2, 'wood'), B((-6, -33, -21), (12, 6, 1.4), BONE, 'letters'), *[B((-5 + i * 3.4, -36, -21), (1.6, 5, 1.6), '#b8b2a2', 'stone') for i in range(4)]], 'front', (-24, 0, s_ * 16))
    return out


mob('white_far', 'What Follows', follower(False), hits=5000, mood='calm', move='still', size=6.5, box=(6, 14), voice='paper', text='It is further away than it looks. It was, yesterday.')
boss('follower', 'The Follower', 'No such place', tip='Step off the red lines before they strike. If it swallows you, keep swinging inside. When a house calls its name, it listens and stands still: hit it then.', body=follower(),
     hits=165, size=3.7, box=(6.2, 6.4), speed=.95, arena=38, music='boss_last_migration', voice='paper', gesture='charge', traits=['shoves'], phases=[
         phase(1.0, [atk('lines', 40, 70, 24, 1.0, 'STRIKE OUT', count=3, length=26, width=2, color=_mark), atk('charge', 34, 110, 24, .9, 'SMOOTHING', length=22, speed=1.1, color='#e6e1d3'), atk('custom', 24, 260, 24, 0, '      ', hook='blank_slot', color='#f4f1e8'), atk('slam', 30, 90, 7, .9, 'NO SUCH PLACE', radius=7, rings=1)], say='The houses walk a ring around you both. It cannot get out.'),
         phase(.66, [atk('custom', 30, 160, 60, 1.0, 'WHO SAID THAT', hook='names', color=LAMP), atk('custom', 34, 170, 30, 1.0, 'NO SUCH PERSON', hook='swallow', color=_mark), atk('lines', 36, 80, 24, 1.0, 'STRIKE OUT', count=5, length=26, width=2, color=_mark), atk('rain', 32, 130, 24, .8, 'CORRECTION', count=10, radius=13, look='blank_ground'), atk('dark', 26, 300, 30, 0, 'LAMPS OUT', ticks=70)], say='The sheet has a seam. The seam opens. One house after another calls its name: hit it while it listens.'),
         phase(.32, [atk('shoot', 26, 80, 26, .9, 'EVERYTHING BACK', look='milestone', count=12, spread=360, arc=True), atk('safe', 60, 230, 30, 1.2, 'STAND ON A NAME', gaps=3, radius=26, color=_mark), atk('beam', 40, 140, 24, 1.0, 'NO SUCH NO SUCH NO SUCH', length=24, sweep=140, ticks=50, color=_mark), atk('custom', 30, 170, 60, 1.0, 'WHO SAID THAT', hook='names', color=LAMP), atk('custom', 32, 150, 30, 1.0, 'NO SUCH PERSON', hook='swallow', color=_mark), atk('slam', 28, 80, 9, 1.0, 'NO', radius=9, rings=2)], say='The sheet slips. Under it are only signposts, milestones and door numbers. And arms.')],
     encore=[atk('safe', 50, 150, 34, 1.2, 'ONE NAME LEFT', gaps=1, radius=26, color=_mark), atk('lines', 30, 60, 30, 1.0, 'STRIKE OUT EVERYTHING', count=9, length=30, width=2, color=_mark), atk('rain', 26, 90, 30, .9, 'THE WHOLE STREET', count=22, radius=17, look='linger_brick')],
     start='Voices cut from old records: "No such place. No such place. No such place."', end='"No such..." The ground answers first. It opens.', first=[('milestone', 2), ('strike_out', 1)], drops=[('milestone', 1, 1, 1), ('strike_out', 1, 1, .12), ('treadwool', 3, 6, 1), ('cutting', 1, 2, .7)], text='A tool that was told to follow them and never told to stop.')

# --- feats and records -------------------------------------------------------------------------------------------------
feat('night_drive', 'Hold On to Something', 'Bring Yonder through the night with a town still on her back', title='of the Long Night')
feat('all_knots', 'Four Little Knots', 'End a night drive with all four lashings tied', title='the Well Tied')
feat('derby', 'By a Nose', 'Win the Hundred-Leg Stakes', title='the Hundred-Legged')
feat('derby_five', 'Regular Customer', 'Win the Hundred-Leg Stakes five times', count=5)
feat('stampede', 'Going My Way', 'Ride a stampede to its end')
feat('seen_large', 'Somebody Large', 'See who walks in the dust storm', title='who Saw the Knees', secret=True)
feat('stare', 'It Blinked First', 'Look at the White on the horizon until it is gone', secret=True)
feat('lifted_foot', 'Do Not Camp Here', 'Sit out a minute under the lifted foot', secret=True)
feat('ear', 'She Can Hear You', 'Say something in Yonder\'s ear', secret=True)
feat('spat_out', 'No Such Person', 'Cut your way out of the Follower', title='Who Is Too')
record('derby', 'The Hundred-Leg Stakes', unit='seconds', low=True)
record('drive', 'Night drive, climbers thrown off', unit='climbers')

import sys, types  # noqa: E402
sys.modules['last_migration'] = _m = types.ModuleType('last_migration'); _m.__dict__.update({k: v for k, v in globals().items() if k != '_m'})   # the two files below use the helpers above
from last_migration_builds import *  # noqa: E402,F401
from last_migration_people import *  # noqa: E402,F401
