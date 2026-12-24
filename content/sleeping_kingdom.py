"""The Sleeping Kingdom: one land, two layers. The dream is the same ground again, `mirror` blocks to the east, in butter and lavender."""
from wk import *

DUSK, DUST, LINEN, LAMP = '#3e4c6b', '#a9a6a0', '#d8d2c4', '#e9a94b'
BUTTER, GREEN, LAV, ROSE = '#f3d98b', '#8db56a', '#b7a3cf', '#e3a79b'

AWAKE_LIFE = [sp('dust_bunny', 5, (2, 3)), sp('overtired', 8, (1, 2)), sp('linen_moth', 6, (1, 2)), sp('folding_bed', 4, 1), sp('crumb', 6, (4, 7)), sp('mare', 3, 1), sp('yawn', 4, (1, 2)), sp('counting_sheep', 5, (3, 5)), sp('eider', 5, (2, 4)), sp('bolster_hound', 2, 1), sp('house_cat', 2, 1)]
DREAM_LIFE = [sp('alarm_clock', 5, (1, 2)), sp('big_teddy', 3, 1), sp('host', 8, (1, 2)), sp('drape', 7, (1, 3)), sp('yawn', 5, (1, 2)), sp('mare', 3, 1), sp('guest', 10, (2, 4)), sp('eider', 6, (2, 5)), sp('house_cat', 3, 1)]

world('sleeping_kingdom', 'The Sleeping Kingdom', act=1, subtitle='It is ten past four', arrival='nightgate', tint=BUTTER,
      gen=gen('hills', base=72, amp=15, rough=.3, scale=130, fluid='water', level=56, stone='chalkstone', deep='chalkstone', edge=1250, mirror=8192),
      sky=sky(day=True, time=22700, fog='#4d4a86', sky='#161d4c', fog_near=135, fog_far=320, stars=True, light=.42, sun=False, moon=44, haze='#f0a271'),
      mirror_sky=sky(day=True, time=12600, fog='#ffc4dc', sky='#7d8ff0', fog_near=135, fog_far=340, stars=True, light=.55, sun=False, clouds=False, aurora=('#ffb0d8', '#a8f0d0', '#ffe39a'), rays=.7, haze='#ffd9b0'),
      gauge=gauge('comfort', 'Comfort', 0, 100, 0, colors=(DUSK, LAV, BUTTER), text=('Awake', '', 'Too comfortable')),
      zones=[
          zone('airing_wood', 'The Airing Wood', sector(20, 115), 'pine_litter', 'dirt', amp=20, grass='#4d7a6c', water='#3a6a9a', spawns=[*AWAKE_LIFE, sp('linen_moth', 8, (2, 3))], particles='mist',
               scatter=[sc('sheet_pine', .9, 3), sc('washing_line', .5), sc('tall_pine', .8, 3), sc('basket_clump', .2), sc('nettle', .7, 6), sc('fern', .8, 8), sc('short_grass', .8, 10)]),
          zone('lavender_rows', 'The Lavender Rows', patch(.32), 'seam_turf', 'dirt', amp=9, grass='#7a7fb8', water='#3a6a9a', spawns=AWAKE_LIFE, particles='mist',
               scatter=[sc('lavender', .95, 24), sc('lone_bed', .35), sc('seam_hedge_row', .6, 2), sc('haystack', .25), sc('short_grass', .7, 10), sc('field_lamp', .6)]),
          zone('low_fields', 'The Low Fields', patch(.25), 'quilted_turf', 'dirt', amp=6, base=66, grass='#6a9a82', water='#3a6a9a', spawns=[*AWAKE_LIFE, sp('eider', 8, (3, 5))], particles='fireflies',
               scatter=[sc('under_a_sheet', .3), sc('bare_giant', .12), sc('lone_bed', .5, 2), sc('old_oak', .3), sc('fallen_wall', .3), sc('nettle', .5, 5), sc('tall_grass', .8, 8), sc('short_grass', .9, 14), sc('field_lamp', .45)]),
          zone('counterpane_dream', 'The Counterpane, at Tea', patch(.6), 'sewn_lawn', 'dirt', grass='#7fd08a', water='#7fc6f0', spawns=DREAM_LIFE, particles=('petals', .012), mirror=True,
               scatter=[sc('low_cloud', .3), sc('star_on_string', .7), sc('stray_steps', .16), sc('toy_litter', .2), sc('pillow_rock', .4), sc('floss_pink', .7, 2), sc('floss_blue', .35), sc('picnic', .3), sc('parasol_tree', .4), sc('bunting', .22), sc('dream_poppy', .9, 14), sc('lavender', .5, 8), sc('oxeye_daisy', .8, 8), sc('clipped_hedge', .5, 2)]),
          zone('harbour_dream', 'The Harbour', sector(20, 115), 'sewn_lawn', 'dirt', amp=20, grass='#6fd0b8', water='#7fc6f0', spawns=DREAM_LIFE, particles=('petals', .012), mirror=True,
               scatter=[sc('low_cloud', .3), sc('star_on_string', .7), sc('stray_steps', .16), sc('toy_litter', .2), sc('pillow_rock', .4), sc('floss_blue', .9, 3), sc('floss_gold', .3), sc('mast_pine', .9, 2), sc('row_boat', .3), sc('crate_pile', .3), sc('dream_poppy', .6, 8), sc('oxeye_daisy', .6, 8), sc('bunting', .2)]),
          zone('dukes_dream', 'Sixty-One Duchies', patch(9), 'sewn_lawn', 'dirt', grass='#c4b0ee', water='#f0a8d0', spawns=[*DREAM_LIFE, sp('guest', 8, (2, 4))], particles=('petals', .012), mirror=True,
               scatter=[sc('low_cloud', .3), sc('star_on_string', .7), sc('stray_steps', .16), sc('toy_litter', .2), sc('pillow_rock', .4), sc('floss_gold', .7, 2), sc('floss_pink', .4), sc('duke_statue', .25), sc('parasol_tree', .4), sc('clipped_hedge', .6, 2), sc('picnic', .25), sc('dream_poppy', .9, 12), sc('pink_tulip', .7, 8), sc('lavender', .5, 8)]),
          zone('counterpane', 'The Counterpane', None, 'quilted_turf', 'dirt', grass='#5f8a86', water='#3a6a9a', spawns=AWAKE_LIFE, particles='fireflies',
               scatter=[sc('under_a_sheet', .35), sc('bare_giant', .15), sc('lone_bed', .4), sc('seam_hedge_row', .7, 2), sc('old_oak', .35), sc('fallen_wall', .25), sc('field_lamp', .55), sc('nettle', .5, 5), sc('short_grass', .9, 14), sc('lavender', .3, 6)]),
      ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('ticking_plaster', 'Ticking Plaster', 'stripes', ['#d9d3c3', '#6f84a8', '#efe9da'], shape='set')
block('lavender_brick', 'Lavender Brick', 'bricks', ['#8d86a6', '#7a7394', '#a39cb8'], shape='set', hard=2)
block('whitewashed_board', 'Whitewashed Board', 'planks', ['#cfcabd', '#bdb7a8', '#e2ddd0'], shape='set')
block('nightcap_tile', 'Nightcap Tile', 'roof_tiles', ['#34406a', '#2a3458', '#46548a'], shape='set', hard=2)
block('candlewax_stone', 'Candlewax Stone', 'marble', ['#e8dcc0', '#d6c8a8', '#f5ecd6'], shape='set', sound='stone', light=3)
block('chalkstone', 'Chalkstone', 'stone', ['#9aa0a8', '#868d97', '#b2b8be'], shape='set')
block('butter_plaster', 'Butter Plaster', 'plaster', [BUTTER, '#e8c873', '#fbe9b4'], shape='set')
block('tearose_tile', 'Tea-rose Tile', 'roof_tiles', [ROSE, '#cf8d80', '#f0c0b5'], shape='set', hard=2)
block('quilted_turf', 'Quilted Turf', 'grass', ['#5f8a80', '#4d7470', '#80aaa0'], drops='dirt')
block('seam_turf', 'Seam Turf', 'grass', ['#7379aa', '#5f6594', '#969cd0'], drops='dirt')
block('pine_litter', 'Pine Litter', 'moss', ['#4b5a55', '#3b4844', '#66776d'], drops='dirt')
block('sewn_lawn', 'Sewn Lawn', 'grass', [GREEN, '#7aa35a', '#a9cc84'], drops='dirt')
block('seam_hedge', 'Seam Hedge', 'leaves', ['#4a6656', '#3a5145', '#5f7f69'], shape='leaves')
block('dream_hedge', 'Clipped Hedge', 'leaves', ['#7fae5c', '#6a974b', '#9cc678'], shape='leaves')
block('dustwood', 'Dustwood', 'log', ['#8a8078', '#6e655f', '#a39a90'], shape='pillar', hard=2)
block('night_quilt', 'Night Quilt', 'quilt', ['#3a4a7c', '#5d70a8', '#e0b458'], shape='set')
block('tea_quilt', 'Tea Quilt', 'quilt', [LAV, BUTTER, ROSE], shape='set')
block('sheet', 'Hung Sheet', 'cloth', ['#e4dfd2', '#cfc9ba', '#f5f1e8'], hard=.4)
block('nightlight', 'Nightlight', 'lamp', [LAMP, '#fbd68a', '#8a5a2a'], light=15, glow=True)
block('hearsay', 'Hearsay', 'glass', ['#f8e6a8', '#f3d98b', '#fff6d6'], hard=.3, sound='wool', light=6, glow=True, use='hearsay', drops=None)
block('settled', 'Settled Plank', 'planks', ['#d9b872', '#c39f5a', '#f0d596'], hard=2, light=4)
block('dust_sheet', 'Dust Sheet', 'cloth', ['#d8d2c4', '#bdb7aa', '#ece7db'], hard=.4, use='pull_sheet')
block('lavender', 'Lavender', 'flower', ['#8f78bd', '#b7a3cf', '#5f7f5a'], shape='plant', hard=0)
block('nettle', 'Nettle', 'plant', ['#4f7a52', '#6b9a68', '#36553a'], shape='plant', hard=0, step='effect:slowness:1')
block('dream_poppy', 'Yellow Circle', 'flower', ['#ffd84a', '#f3b93a', '#7aa35a'], shape='plant', hard=0, light=3)

# what the dream is made of
block('cloudstuff', 'Cloud, Firm', 'plaster', ['#ffffff', '#f7ecf8', '#fff6fb'], sound='wool', hard=.4, bounce=.7, light=4)
block('candyfloss', 'Candyfloss Leaves', 'leaves', ['#ff9fce', '#f57fbb', '#ffd0ea'], shape='leaves', light=6)
block('candyfloss_blue', 'Blue Candyfloss Leaves', 'leaves', ['#8fd8ff', '#6cc0f5', '#d0f2ff'], shape='leaves', light=6)
block('candyfloss_gold', 'Golden Candyfloss Leaves', 'leaves', ['#ffd76a', '#f7bd45', '#fff0b0'], shape='leaves', light=6)
block('starfield', 'Night, by the Yard', 'ore', ['#1b1f4a', '#262c63', '#ffe9a0'], sound='wool', hard=.6, light=5)
block('moonrock', 'Moon, Actual', 'bone', ['#fff4cf', '#f1dfa6', '#ffffff'], shape='set', hard=1.5, light=13, glow=True)
block('beard', 'Beard', 'stripes', ['#fbf9f4', '#e9e3d8', '#ffffff'], sound='wool', hard=.6)
block('mop_rope', 'Mop Rope', 'stripes', ['#a99f8c', '#8b8170', '#c6bca8'], sound='wool', hard=.6)
block('cheek', 'Somebody’s Cheek', 'plaster', ['#eebc9c', '#e6ae8c', '#f6cdb2'], sound='wool', hard=2, use='poke')
block('rosy_cheek', 'Somebody’s Rosy Cheek', 'plaster', ['#ef9a8c', '#e68778', '#f7b3a6'], sound='wool', hard=2, use='poke')
block('sacking', 'Sacking', 'cloth', ['#b8a88a', '#a39374', '#cdbf9f'], hard=.8)
block('feather_fill', 'Pillow Stuffing', 'moss', ['#f4f0e6', '#ded8ca', '#ffffff'], sound='wool', hard=.3, bounce=.4)
block('rose_quilt', 'Rose Quilt', 'quilt', ['#f08fb0', '#ffc4d6', '#fff0c0'], shape='set')
block('breath_quilt', 'A Breath', 'quilt', ['#f08fb0', '#ffc4d6', '#fff0c0'], drops=None)
block('sky_quilt', 'Sky Quilt', 'quilt', ['#6fb4ee', '#b5e0ff', '#ffffff'], shape='set')
block('mint_quilt', 'Mint Quilt', 'quilt', ['#7fd1a8', '#c4f2d8', '#fff0c0'], shape='set')
block('plum_quilt', 'Plum Quilt', 'quilt', ['#7a5cc4', '#b79bf0', '#ffd76a'], shape='set')
block('dusty_blue_quilt', 'Dusty Blue Quilt', 'quilt', ['#5c6b8c', '#7d8ba6', '#a8a496'], shape='set')
block('dusty_rose_quilt', 'Dusty Rose Quilt', 'quilt', ['#8a6f7c', '#a58d97', '#b8b0a0'], shape='set')
block('dusty_grey_quilt', 'Dusty Grey Quilt', 'quilt', ['#76767e', '#918f92', '#b0aa9c'], shape='set')
block('toy_red', 'Red Toy Block', 'smooth', ['#e8483c', '#d23a30', '#ff7a68'], shape='set', sound='wood', tool='axe')
block('toy_blue', 'Blue Toy Block', 'smooth', ['#3f7be0', '#336ac8', '#74a6ff'], shape='set', sound='wood', tool='axe')
block('toy_yellow', 'Yellow Toy Block', 'smooth', ['#ffcb3a', '#f0b626', '#ffe27a'], shape='set', sound='wood', tool='axe')
block('toy_green', 'Green Toy Block', 'smooth', ['#4fb858', '#3fa24a', '#86dd84'], shape='set', sound='wood', tool='axe')
block('toy_letters', 'Alphabet Block', 'letters', ['#f8ecd0', '#c9473c', '#3f7be0'], sound='wood', tool='axe')
block('teddy_fur', 'Teddy Bear, by the Yard', 'moss', ['#c08a4e', '#a87440', '#d8a868'], sound='wool', hard=.8)
block('dream_vein', 'Dream Vein', 'ore', ['#b9b4c4', '#f3d98b', '#ff9ad0'], ore=('dreamweave', -30, 62, 7), hard=2.4, light=5, glow=True, text=None)
block('feather_seam', 'Feather Seam', 'ore', ['#b9b4c4', '#ffffff', '#e4dfd2'], ore=('eider_down', 0, 76, 9), hard=1.6)
block('updraught', 'A Different Opinion about Down', 'glass', ['#bfe9ff', '#e8f8ff', '#ffffff'], shape='cube', hard=.2, solid=False, light=9, glow=True, sound='wool', drops=None)
block('elsewhere', 'Elsewhere', 'glass', ['#f8e6a8', '#ffd0ea', '#bfe9ff'], shape='cube', hard=-1, solid=False, light=11, glow=True, sound='glass', drops=None)
block('echo', 'Something from the Other Side', 'glass', ['#cdb8f0', '#f3d98b', '#ffffff'], hard=.3, light=5, glow=True, sound='wool', drops=None)

WOOD, SHEET = '#6b5a4c', '#e8e2d4'


def bed(id, name, quilt, hair, skin, wood=WOOD, use='sleeper', awake=False):
    """Two props: head end and foot end, head to the north."""
    frame = lambda z: [B((0, 0, 0), (16, 4, 16), wood, 'wood'), B((0, 0, z), (16, 13 if z == 0 else 9, 2), wood, 'wood'), B((1, 4, 2 if z == 0 else 0), (14, 3, 14), SHEET, 'cloth')]
    head, foot = frame(0) + [B((3, 7, 3), (10, 2, 6), '#f4f0e6', 'cloth')], frame(14)
    if awake: head += [B((1, 7, 12), (14, 2, 4), quilt, 'cloth')]; foot += [B((1, 7, 0), (6, 4, 13), quilt, 'cloth'), B((7, 6, 6), (8, 2, 8), quilt, 'cloth')]
    else:
        head += [B((5, 8, 4), (6, 5, 6), skin, 'skin'), B((4, 8, 3), (8, 6, 3), hair, 'fur'), B((1, 7, 10), (14, 4, 6), quilt, 'cloth'), B((4, 10, 11), (8, 2, 5), quilt, 'cloth')]
        foot += [B((1, 7, 0), (14, 3, 14), quilt, 'cloth'), B((4, 9, 0), (8, 2, 10), quilt, 'cloth'), B((4, 9, 9), (3, 3, 3), quilt, 'cloth'), B((9, 9, 9), (3, 3, 3), quilt, 'cloth')]
    block(id + '_head', name, 'cloth', [quilt, SHEET, wood], shape='prop', sound='wool', use=use, model=head, drops=None)
    block(id + '_foot', name, 'cloth', [quilt, SHEET, wood], shape='prop', sound='wool', use=use, model=foot, drops=None)


bed('sleeper_a', 'Sleeper', '#56719f', '#6d4c33', '#e0b394')
bed('sleeper_b', 'Sleeper', '#a77f8e', '#cfc8bd', '#d9a988')
bed('low_bed', 'Sleeper on Castors', '#7f9a78', '#3a2f2a', '#a87856', use='low_bed')
bed('snorer', 'Snorer', '#c99a4e', '#8b3f2b', '#e6bd9f', use='snore')
bed('rumpled', 'Unmade Bed', '#56719f', '#6d4c33', '#e0b394', awake=True, use=None)


def prop(id, name, boxes, use=None, **k): block(id, name, 'planks', [WOOD], shape='prop', model=boxes, use=use, **k)


TABLE = [B((1, 0, 1), (2, 10, 2), WOOD, 'wood'), B((13, 0, 1), (2, 10, 2), WOOD, 'wood'), B((1, 0, 13), (2, 10, 2), WOOD, 'wood'), B((13, 0, 13), (2, 10, 2), WOOD, 'wood'), B((0, 10, 0), (16, 2, 16), '#8a7460', 'wood')]
prop('bedside_table', 'Bedside Table', TABLE + [B((2, 5, 2), (12, 5, 12), '#7c6856', 'wood'), B((7, 7, 1), (2, 2, 1), '#d9b25a', 'metal'), B((0, 12, 0), (16, 0.5, 16), '#efe9da', 'cloth')], 'bedside')
prop('thread_peg', 'Thread Peg', [B((6, 0, 6), (4, 13, 4), '#8a7460', 'wood'), B((4, 0, 4), (8, 2, 8), WOOD, 'wood'), B((5, 7, 5), (6, 4, 6), '#f3d98b', 'cloth', glow=True)], 'peg', light=7)
prop('standing_candle', 'Standing Candle', [B((4, 0, 4), (8, 2, 8), '#c9a24e', 'metal'), B((7, 2, 7), (2, 6, 2), '#c9a24e', 'metal'), B((6, 8, 6), (4, 7, 4), '#f5ecd6', 'plain'), B((7, 15, 7), (2, 1, 2), '#ffd36a', 'glow', glow=True)], 'candle', light=13)
prop('snuffed_candle', 'Snuffed Candle', [B((4, 0, 4), (8, 2, 8), '#8a7a58', 'metal'), B((7, 2, 7), (2, 6, 2), '#8a7a58', 'metal'), B((6, 8, 6), (4, 7, 4), '#a9a6a0', 'plain'), B((7, 15, 7), (2, 1, 2), '#2a2a2a', 'plain')], 'candle')
prop('queens_lamp', "The Queen's Lamp", [B((3, 0, 3), (10, 2, 10), '#c9a24e', 'metal'), B((4, 2, 4), (8, 9, 8), '#ffe2a0', 'glow', glow=True), B((3, 11, 3), (10, 2, 10), '#c9a24e', 'metal'), B((6, 13, 6), (4, 2, 4), '#c9a24e', 'metal')], 'queens_lamp', light=15, hard=-1)
prop('watch_bell', 'Watch Bell', [B((2, 3, 2), (12, 3, 12), '#c99a3e', 'metal'), B((3, 6, 3), (10, 7, 10), '#d9ad52', 'metal'), B((6, 13, 6), (4, 3, 4), '#6b5a4c', 'wood'), B((6, 1, 6), (4, 3, 4), '#8a6a2a', 'metal')], 'bell', sound='metal')
prop('dumb_bell', 'Bell without a Clapper', [B((2, 3, 2), (12, 3, 12), '#8f7f5c', 'metal'), B((3, 6, 3), (10, 7, 10), '#a08d64', 'metal'), B((6, 13, 6), (4, 3, 4), '#6b5a4c', 'wood')], 'dumb_bell', sound='metal')
prop('tied_cupboard', 'Cupboard, tied shut', [B((0, 0, 1), (16, 16, 15), '#5c4a3c', 'wood'), B((1, 1, 0), (6, 14, 1), '#6f5a48', 'wood'), B((9, 1, 0), (6, 14, 1), '#6f5a48', 'wood'), B((0, 6, 0), (16, 2, 1), '#d8c8a0', 'cloth'), B((6, 5, 0), (4, 4, 1), '#efe3c0', 'cloth')], 'cupboard', hard=-1)
prop('complaints_box', 'Complaints', [B((2, 0, 3), (12, 13, 10), '#7a4a4a', 'wood'), B((4, 10, 2), (8, 1, 1), '#1c1b22', 'plain'), B((4, 3, 2), (8, 5, 1), '#efe9da', 'letters'), B((5, 13, 5), (6, 3, 5), '#efe9da', 'paper')], 'complaints')
prop('glass_tray', 'Tray with Twelve Glasses', TABLE + [B((1, 12, 1), (14, 1, 14), '#c9c6cc', 'metal')] + [B((2 + 4 * x, 13, 3 + 4 * z), (2, 3, 2), '#cfe4ee', 'glass') for x in range(3) for z in range(3)], 'tray')
prop('door_frame', 'Nursery Door Frame', [B((0, 0, 6), (3, 16, 4), '#e2ddd0', 'wood'), B((13, 0, 6), (3, 16, 4), '#e2ddd0', 'wood')] + [B((0, y, 5), (3, 1, 1), '#5a5a66', 'plain') for y in (4, 7, 9, 12, 14)], 'door_frame')
prop('ledger_shelf', 'The Housekeeping Book', [B((0, 0, 8), (16, 2, 8), WOOD, 'wood'), B((3, 2, 9), (10, 3, 6), '#3e4c6b', 'cloth'), B((4, 3, 8), (8, 1, 1), '#efe9da', 'paper')], light=5, hard=-1,
     text='"Sent out, weekly: one evening, dark blue, to nine addresses." "Received: warmth, by the lower road. True miles, from the carriers." Last line, another hand, the morning after the Lying-Down: "Received: sleep. One, very large. No sender."')
prop('bins', 'The Bins', [B((1, 0, 3), (6, 11, 9), '#6d7780', 'metal'), B((9, 0, 3), (6, 11, 9), '#6d7780', 'metal'), B((0, 11, 2), (7, 2, 11), '#87929b', 'metal'), B((9, 12, 1), (6, 2, 11), '#87929b', 'metal'), B((10, 9, 4), (5, 4, 6), '#8db56a', 'plain')], text='Two hundred years of cake wrappers. Nobody here remembers whose turn it is.')
prop('mantel_clock', 'Mantel Clock', [B((3, 0, 5), (10, 12, 6), WOOD, 'wood'), B((4, 3, 4), (8, 8, 1), '#f4f0e6', 'plain'), B((7, 6, 3), (1, 4, 1), '#2a2a2a', 'plain'), B((8, 6, 3), (3, 1, 1), '#2a2a2a', 'plain')], text='Ten past four.')
prop('china_vase', 'Best Vase', [B((5, 0, 5), (6, 8, 6), '#cfe0ea', 'plain'), B((6, 8, 6), (4, 2, 4), '#cfe0ea', 'plain'), B((4, 10, 4), (3, 5, 3), ROSE, 'plain'), B((9, 10, 8), (3, 4, 3), LAV, 'plain')], 'not_wrong')
prop('portrait', 'Portrait', [B((1, 1, 14), (14, 14, 2), '#c9a24e', 'wood'), B((3, 3, 13), (10, 10, 1), '#8fa9c0', 'plain'), B((6, 5, 12), (4, 5, 1), '#e0b394', 'skin'), B((5, 3, 12), (6, 2, 1), '#5a4a6a', 'cloth')], 'not_wrong')
prop('wrong_clock', 'Mantel Clock', [B((3, 0, 5), (10, 12, 6), WOOD, 'wood'), B((4, 3, 4), (8, 8, 1), '#f4f0e6', 'plain')], 'wrong')
prop('wrong_vase', 'Best Vase', [B((5, 6, 5), (6, 8, 6), '#cfe0ea', 'plain'), B((6, 4, 6), (4, 2, 4), '#cfe0ea', 'plain'), B((4, 0, 4), (3, 4, 3), ROSE, 'plain'), B((9, 0, 8), (3, 4, 3), LAV, 'plain')], 'wrong')
prop('wrong_portrait', 'Portrait', [B((1, 1, 14), (14, 14, 2), '#c9a24e', 'wood'), B((3, 3, 13), (10, 10, 1), '#8fa9c0', 'plain'), B((6, 5, 12), (4, 5, 1), '#4a3a2e', 'fur'), B((5, 3, 12), (6, 2, 1), '#5a4a6a', 'cloth')], 'wrong')
prop('moon_knocker', 'The Moon’s Knocker', [B((4, 9, 13), (8, 6, 3), '#c9a24e', 'metal'), B((5, 10, 11), (6, 4, 2), '#ffe2a0', 'metal'), B((4, 2, 11), (2, 8, 2), '#c9a24e', 'metal'), B((10, 2, 11), (2, 8, 2), '#c9a24e', 'metal'), B((4, 0, 11), (8, 3, 2), '#c9a24e', 'metal')], 'knock', sound='metal', light=10, hard=-1)
prop('bed_knob', 'Bed Knob', [B((4, 0, 4), (8, 3, 8), '#c9a24e', 'metal'), B((6, 3, 6), (4, 3, 4), '#a07c34', 'metal'), B((3, 6, 3), (10, 9, 10), '#ffd76a', 'metal', glow=True)], 'tuck', sound='metal', light=12, hard=-1)
prop('dream_door', 'A Door, Bigger Inside', [B((0, 0, 6), (2, 16, 4), '#e2ddd0', 'wood'), B((14, 0, 6), (2, 16, 4), '#e2ddd0', 'wood'), B((2, 0, 7), (12, 16, 2), '#ef9a8c', 'wood'), B((4, 2, 6), (8, 5, 4), '#f7b3a6', 'wood'), B((4, 9, 6), (8, 5, 4), '#ffe2a0', 'glass', glow=True), B((11, 7, 5), (2, 2, 6), '#c9a24e', 'metal')], 'bigger', sound='wood', light=8, hard=-1)
prop('teacup_bell', 'The Tournament Bell', [B((3, 0, 3), (10, 2, 10), '#efe9da', 'plain'), B((2, 2, 2), (12, 8, 12), '#f7f4ee', 'plain'), B((1, 9, 1), (14, 2, 14), '#ef9a8c', 'plain'), B((14, 3, 6), (2, 5, 4), '#ef9a8c', 'plain'), B((7, 10, 7), (2, 6, 2), '#c9a24e', 'metal')], 'tournament', sound='metal', light=10, hard=-1)
block('gate_leaf', 'The Shut Gate', 'planks', ['#54483f', '#463b34', '#6b5c50'], hard=-1, use='gate')

# --- things -----------------------------------------------------------------------------------------------------------
item('dream_thread', 'Dream Thread', 'thread', [BUTTER, '#fff3c4', LAV], lore='Combed out of the air above somebody’s pillow.')
item('dreamweave', 'Dreamweave', 'cloth', ['#3a4a7c', '#7c8fd0', BUTTER], lore='Hang it up and the day is over.')
item('wink', 'Wink', 'gem', ['#e8dcc0', '#3a4a7c', '#ffffff'], lore='A bead like a closed eye. It is not asleep. It is making up its mind.')
item('nod', 'Nod', 'tag', ['#d9ad52', '#b88a34', '#f5dc9a'], lore='Nine people agreed about something. Here is the receipt.')
item('eider_down', 'Eider Down', 'feather', ['#f4f0e6', '#d8d2c4', '#ffffff'])
item('old_linen', 'Old Linen', 'cloth', [LINEN, DUST, '#efe9da'])
item('silver_thread', 'Silver Thread', 'thread', ['#c9c6cc', '#e8e6ec', '#9a98a4'])
item('moth_dust', 'Moth Dust', 'dust', ['#b9ad98', '#d9cfbb', '#8f8470'])
item('black_horsehair', 'Black Horsehair', 'thread', ['#1f1d28', '#3a3748', '#0f0e14'])
item('bed_spring', 'Bed Spring', 'coin', ['#c99a3e', '#e8c36a', '#8a6a2a'], lore='It has been waiting to do that.')
item('candle_end', 'Candle End', 'stone', ['#f5ecd6', '#e0d2ae', LAMP])
item('minnow_jar', 'A Minnow in a Jar', 'jar', ['#a9cfe0', '#6d8f9a', '#e8f4f8'], lore='Found in bed forty-one. It looks as surprised as anybody.', kind='key', stack=1)
item('bell_clapper', 'Bell Clapper', 'tooth', ['#8a6a2a', '#c99a3e', '#5c4a3c'], lore='The seventh. Somebody wrapped it in a sock.', kind='key', stack=1)
item('osberts_note', 'A Note, Worn Soft', 'letter', ['#efe3c0', '#3e4c6b', '#d8c8a0'], lore='Gone to see about it. Don’t wait up. R.', kind='letter', stack=1)
item('housekeeping_book', 'The Housekeeping Book', 'book', [DUSK, '#efe9da', '#c9a24e'], kind='letter', stack=1,
     lore='Eider’s Account. Sent out, weekly: one evening, dark blue, to nine addresses. Received: warmth, by the lower road. Received: true miles, from the carriers. Last entry, the morning after the Lying-Down: Received: sleep. One, very large. No sender.')
item('dream_lantern', 'Dream Lantern', 'lamp', [BUTTER, '#c9a24e', '#fff3c4'], lore='In Eider, use it and shut your eyes. You leave yourself where you lie, and you wake where you lay.', kind='tool', use='lantern', stack=1)
item('knockers_pole', "The Knocker's Pole", 'tool', [WOOD, '#8a7460', '#c9c6cc'], lore='Twelve feet of ash. It rings a watch bell from below, and lights a snuffed candle it can reach.', kind='tool', use='pole', stack=1)
item('bolster_roll', 'Bolster Roll', 'cloth', ['#d9d3c3', '#6f84a8', LAMP], lore='A bed you can carry. Unroll it anywhere in Eider and you are asleep.', kind='tool', use='lantern', stack=1)
item('blanket', 'Darned Blanket', 'cloth', ['#56719f', '#a77f8e', BUTTER], lore='Lay it over anyone who is overdue. All darn, no blanket.', kind='tool', use='blanket', stack=16)
item('odd_bobbin', 'Bobbin', 'seed', [LAV, '#8a7460', BUTTER], lore='Knots the end of a thread. Drop the thread you are holding, politely.', kind='tool', use='bobbin', stack=1)

food('nettle_tea', 'Nettle Tea', 'bowl', ['#7a9a5a', '#efe9da', '#4f7a52'], hunger=2, sat=.4, effects=[('speed', 20, 0), ('haste', 20, 0)], lore='Wakes you up by being nettle tea.')
food('lavender_milk', 'Lavender Milk', 'bottle', ['#d9cfe8', '#ffffff', LAV], hunger=3, sat=1, effects=[('regeneration', 12, 1), ('slowness', 6, 0)], lore='For sitting down with.')
food('toast_soldiers', 'Toast Soldiers', 'bread', ['#c98a4a', '#e8b878', '#8a5a2a'], hunger=5, sat=1.6, lore='Six of them. They keep going longer than you do.')
food('seed_cake', 'Seed Cake', 'bread', ['#e0b96a', '#f3d98b', '#5a4a3a'], hunger=7, sat=.8, effects=[('absorption', 45, 0)], lore='It is always the last slice, and there is always another.')

family('somnium', 'Somnium', 'dream', ['#7c8fd0', LAV, BUTTER], metal='dreamweave', boss='wink', puzzle='nod', text='Leaves a dream of your own attack behind, and the dream strikes too.',
       sword='Somnium Greatsword', bow='Somnium Bow', staff='Somnium Staff', daggers='Somnium Daggers', hammer='Somnium Hammer', catalyst='Somnium Catalyst', alt={'sword': 'greatsword'})
armour('eiderdown', 'Eiderdown', ['#d9d3c3', '#56719f', BUTTER], heavy='Featherbed Plate', medium='Dressing Coat', light='Nightshirt', effect='eiderdown', text='The first heavy blow of a fight lands on a dream of you. You are four steps to the side.')
accessory('sleep_mask', 'Sleep Mask', 'mask', ['#3a4a7c', LAV, '#1f1d28'], effect='sleep_mask', text='Stand still for three seconds. The next Somnium dream lasts twice as long.')
accessory('stopped_watch', 'Stopped Watch', 'compass', ['#c9a24e', '#f4f0e6', '#2a2a2a'], effect='stopped_watch', text='Ten past four. It ticks once when something not of this world draws back for a heavy blow at you.', slot='amulet')
accessory('eider_feather', 'Eider Feather', 'feather', ['#ffffff', LINEN, BUTTER], effect='eider_feather', text='The last part of any fall takes its time.')

recipe('dreamweave', 1, 'dream_thread*3', 'eider_down*1')
recipe('dream_lantern', 1, 'lantern*1', 'dream_thread*2')
recipe('blanket', 2, 'old_linen*3', 'eider_down*1')
recipe('bedside_table', 1, 'oak_planks*4', 'old_linen*1')
recipe('dust_sheet', 4, 'old_linen*4')
recipe('nightlight', 2, 'candle_end*2', 'glass*1')
recipe('odd_bobbin', 1, 'stick*1', 'dream_thread*1')
recipe('nettle_tea', 1, 'nettle*2', 'bowl*1')
recipe('lavender_milk', 1, 'lavender*2', 'sugar*1', 'glass_bottle*1')
recipe('toast_soldiers', 2, 'bread*1', at='cook')
recipe('seed_cake', 2, 'wheat*3', 'wheat_seeds*2', 'egg*1')
recipe('night_quilt', 4, 'blue_wool*3', 'dream_thread*1')
recipe('tea_quilt', 4, 'yellow_wool*3', 'dream_thread*1')
recipe('ticking_plaster', 8, 'white_terracotta*4', 'blue_dye*1')
recipe('butter_plaster', 8, 'white_terracotta*4', 'yellow_dye*1')
recipe('lavender_brick', 8, 'bricks*4', 'lavender*2')
recipe('whitewashed_board', 8, 'oak_planks*8', 'bone_meal*1')
recipe('nightcap_tile', 8, 'chalkstone*4', 'blue_dye*1')
recipe('tearose_tile', 8, 'chalkstone*4', 'pink_dye*1')
recipe('candlewax_stone', 6, 'chalkstone*4', 'candle_end*2')
recipe('sleep_mask', 1, 'dreamweave*2', 'black_horsehair*3', 'nod*1', at='forge')
recipe('stopped_watch', 1, 'clock*1', 'bed_spring*4', 'nod*1', at='forge')
recipe('eider_feather', 1, 'eider_down*6', 'silver_thread*2', 'nod*1', at='forge')

loot('nightstand', [('candle_end', 1, 3, .8), ('old_linen', 1, 3, .7), ('toast_soldiers', 1, 2, .5), ('silver_thread', 1, 2, .3), ('dream_thread', 1, 2, .35)])
loot('blanket_box', [('blanket', 1, 2, 1), ('eider_down', 2, 5, .9), ('dream_thread', 1, 3, .7), ('bed_spring', 1, 3, .4), ('emerald', 1, 3, .5), ('sleep_mask', 1, 1, .04)])
loot('pantry', [('seed_cake', 2, 4, 1), ('lavender_milk', 1, 3, .8), ('toast_soldiers', 2, 5, .9), ('sugar', 2, 6, .6), ('apple', 2, 5, .6)])
loot('linen_press', [('dreamweave', 3, 5, 1), ('nod', 1, 1, 1), ('silver_thread', 2, 4, .9), ('dream_thread', 4, 8, 1)])
loot('dream_cache', [('dream_thread', 3, 6, 1), ('seed_cake', 1, 2, .8), ('silver_thread', 1, 3, .7), ('gold_ingot', 1, 3, .5), ('eider_feather', 1, 1, .04)])
loot('kings_chest', [('dreamweave', 2, 4, 1), ('gold_ingot', 3, 7, 1), ('diamond', 1, 2, .7), ('lavender_milk', 1, 3, .8), ('stopped_watch', 1, 1, .15)])
loot('under_shelf', [('old_linen', 2, 5, .9), ('candle_end', 1, 4, .9), ('moth_dust', 1, 3, .6), ('blanket', 1, 1, .5), ('iron_ingot', 1, 4, .5)])

loot('kings_head', [('dreamweave', 1, 3, 1), ('emerald', 4, 9, 1), ('eider_down', 4, 9, 1), ('blanket', 2, 3, 1), ('nod', 1, 1, .5)])
loot('bed_crown', [('dreamweave', 3, 5, 1), ('nod', 1, 1, 1), ('gold_ingot', 4, 9, 1), ('diamond', 1, 3, .8), ('eider_feather', 1, 1, 1)])
loot('moon', [('dreamweave', 3, 5, 1), ('moonrock', 8, 16, 1), ('wink', 1, 1, 1), ('diamond', 2, 3, 1), ('lavender_milk', 2, 3, 1)])
loot('kings_dream', [('ruths_umbrella', 1, 1, 1), ('dreamweave', 2, 4, 1), ('seed_cake', 2, 2, 1)])
loot('toy_chest', [('nod', 1, 1, 1), ('dreamweave', 1, 3, 1), ('toy_letters', 4, 10, 1), ('emerald', 3, 8, 1), ('diamond', 1, 1, .5), ('sleep_mask', 1, 1, .12)])
loot('sea_chest', [('wink', 1, 1, 1), ('dreamweave', 2, 4, 1), ('silver_thread', 3, 6, 1), ('gold_ingot', 3, 8, 1), ('stopped_watch', 1, 1, .2)])
loot('dungeon', [('dreamweave', 2, 3, 1), ('nod', 1, 1, 1), ('emerald', 4, 8, 1), ('iron_ingot', 4, 9, .8), ('gold_ingot', 2, 6, .8), ('diamond', 1, 2, .45), ('sleep_mask', 1, 1, .08), ('eider_feather', 1, 1, .08)])

# --- one of each ------------------------------------------------------------------------------------------------------
GOLD, BRASS = '#ffd76a', '#c9a24e'
relic('four_oclock', 'Four O’Clock Sharp', 'spear', ['#6b5a4c', '#c9c6cc', '#ffd36a'], skill='Up You Get', cooldown=150, lore='Elias tapped eleven hundred windows a night with it. The dent is from the bishop.',
      text='The third thrust taps from eleven paces away. Up You Get: plant the pole, vault high over everybody and come down on them like a Monday.',
      model=[B((-1, -18, -1), (2, 58, 2), '#6b5a4c', 'wood'), B((-1.5, -2, -1.5), (3, 6, 3), '#8a5a4a', 'cloth'), B((-1.5, 10, -1.5), (3, 1, 3), BRASS, 'metal'), B((-1.5, 24, -1.5), (3, 1, 3), BRASS, 'metal'), B((-3, 38, -3), (6, 7, 6), '#c9c6cc', 'metal'), B((-2, 45, -2), (4, 3, 4), '#ffd36a', 'glow', glow=True), B((-4, 33, -1), (8, 1, 2), BRASS, 'metal'), B((-5, 29, -1), (2, 4, 2), '#ffd36a', 'glow', glow=True), B((3, 29, -1), (2, 4, 2), '#ffd36a', 'glow', glow=True)])
relic('now_serving', 'Now Serving', 'throwing', ['#efe3c0', '#c9473c', '#3a3634'], skill='Next, Please', cooldown=190, lore='Sixty-three numbers. Sixty-three were waiting. Somebody had kept them all dry.',
      text='Whoever you hit gets a number, up to nine. Next, Please: they are called up one after the other, in order, if they are still within forty-eight paces.',
      model=[B((-5, 0, -4), (10, 9, 8), '#c9473c', 'metal'), B((-4, 9, -3), (8, 3, 6), '#a8362e', 'metal'), B((-3, 2, -5), (6, 4, 1), '#f7f4ee', 'letters'), B((-2, -8, -2), (4, 8, 4), '#3a3634', 'metal'), B((-1.5, 6, -9), (3, 1, 5), '#efe3c0', 'paper'), B((-1.5, 1, -10), (3, 6, 1), '#efe3c0', 'letters'), B((5, 3, -1), (3, 2, 2), BRASS, 'metal'), B((7, 5, -1), (2, 5, 2), BRASS, 'metal')])
relic('lights_out', 'Lights Out', 'hammer', [BRASS, '#8a6a2a', '#2a2a35'], skill='Lights Out', cooldown=240, lore='He put out twelve candles with it every night, and then lit them again.',
      text='Lights Out: a bell of dark comes down over everybody near. They stagger for a few seconds. Your next hit on one of them counts three times.',
      model=[B((-1, -16, -1), (2, 46, 2), BRASS, 'metal'), B((-1.5, -4, -1.5), (3, 8, 3), '#3a4a7c', 'cloth'), B((-2, 28, -2), (4, 3, 4), '#8a6a2a', 'metal'), B((-4, 29, -1.5), (8, 3, 3), BRASS, 'metal'), B((3, 25, -5), (8, 10, 10), BRASS, 'metal'), B((11, 26, -4), (3, 8, 8), '#d9b25a', 'metal'), B((14, 27, -3), (3, 6, 6), '#e8c36a', 'metal'), B((17, 28.5, -1.5), (3, 3, 3), '#ffe2a0', 'glow', glow=True), B((2, 24, -6), (2, 12, 12), '#8a6a2a', 'metal'), B((-7, 29, -1), (3, 5, 2), '#8a6a2a', 'metal')])
relic('good_silver', 'The Good Silver', 'shield', ['#d9d6de', '#ffffff', LAV], skill='Dinner Is Served', cooldown=170, lore='Only for guests. You were never told whether you are one.',
      text='A parry sends the plates back. Dinner Is Served: stand on the tray and ride it straight through everybody, soup and all.',
      model=[B((-9, 2, -2), (18, 18, 2), '#d9d6de', 'metal'), B((-10, 4, -2.5), (1, 14, 2), '#ffffff', 'metal'), B((9, 4, -2.5), (1, 14, 2), '#ffffff', 'metal'), B((-7, 1, -2.5), (14, 1, 2), '#ffffff', 'metal'), B((-7, 20, -2.5), (14, 1, 2), '#ffffff', 'metal'), B((-5, 6, -6), (10, 10, 4), '#c9c6cc', 'metal'), B((-3, 8, -8), (6, 6, 2), '#e8e6ec', 'metal'), B((-1, 10, -10), (2, 2, 2), GOLD, 'metal'), B((-1, 7, 0), (2, 8, 3), '#6b5a4c', 'wood')])
relic('champions_pillow', 'The Champion’s Pillow', 'greatsword', ['#ffffff', LAV, ROSE], skill='Flump', cooldown=160, lore='Undefeated since the Lying-Down. It has been washed once.',
      text='Everything it hits goes flying. Flump: throw yourself on them pillow first, and bounce. Three times.',
      model=[B((-6, 4, -4), (12, 26, 8), '#ffffff', 'cloth'), B((-7, 6, -3), (14, 22, 6), '#f7ecf6', 'stripes'), B((-5, 7, -5), (10, 20, 10), '#fffaf2', 'cloth'), B((-8, 2, -1), (3, 4, 2), LAV, 'cloth'), B((5, 2, -1), (3, 4, 2), LAV, 'cloth'), B((-8, 28, -1), (3, 4, 2), LAV, 'cloth'), B((5, 28, -1), (3, 4, 2), LAV, 'cloth'), B((-2, -8, -2), (4, 12, 4), ROSE, 'cloth'), B((-2, 14, -5.5), (4, 4, 1), GOLD, 'glow', glow=True)])
relic('ruths_umbrella', 'Ruth’s Umbrella', 'staff', ['#3a4a7c', '#c9a24e', '#ffe2a0'], skill='Don’t Wait Up', cooldown=420, lore='She took the lamp and left the umbrella. In his dream it is still in the stand.',
      text='While you hold it, arrows, and anything else that comes from above, do half. Don’t Wait Up: it stays open where you leave it, and it rains there. Friends under it mend. Everybody else gets slow, and then drowsy, and then lies down.',
      model=[B((-1, -14, -1), (2, 44, 2), '#6b5a4c', 'wood'), B((-1, -16, -1), (2, 2, 5), BRASS, 'metal'), B((-1, -16, 4), (2, 5, 2), BRASS, 'metal'), B((-10, 20, -10), (20, 2, 20), '#3a4a7c', 'cloth'), B((-8, 22, -8), (16, 3, 16), '#46568e', 'cloth'), B((-5, 25, -5), (10, 3, 10), '#5566a2', 'cloth'), B((-2, 28, -2), (4, 3, 4), '#7c8fd0', 'cloth'), B((-1, 31, -1), (2, 4, 2), BRASS, 'metal')] + [B((x, 17, z), (2, 3, 2), '#ffe2a0', 'glow', glow=True) for x, z in ((-10, -10), (8, -10), (-10, 8), (8, 8))])
relic('three_four', 'Three and Four', 'daggers', ['#5a6068', '#ff9a5a', LAV], skill='And Turn', cooldown=140, lore='A pair of dancing shoes, forged. Gilbert says they came to him in a dream.',
      text='Every third stab lands on the beat, twice as hard. And Turn: three steps round your partner, and out through the back.',
      model=[B((-1.5, -6, -1.5), (3, 9, 3), '#8a4a3a', 'cloth'), B((-4, 3, -2), (8, 2, 4), LAV, 'metal'), B((-2, 5, -1.5), (4, 12, 3), '#5a6068', 'metal'), B((-3, 15, -3), (6, 4, 7), '#6d7780', 'metal'), B((-2.5, 17, -8), (5, 3, 6), '#8f98a2', 'metal'), B((-1.5, 18, -11), (3, 2, 3), '#ff9a5a', 'glow', glow=True), B((-1, 7, -2), (2, 7, 1), '#ff9a5a', 'glow', glow=True)])

feat('bless_you', 'Bless You', 'Make the King sneeze', title='the Sneezed-At', secret=True)
feat('knock_knock', 'Who’s There?', 'Knock on the moon until it lets you in', title='of the Moon', secret=True)
feat('oldest_trick', 'The Oldest Trick There Is', 'Find out what is really in the King’s Bed', title='the Not Fooled', secret=True)
feat('through_the_beard', 'Bigger Inside', 'Walk through the King’s beard and into his dream', title='the Bearded')
feat('both_sides', 'Both Sides of the Bed', 'Change layers a hundred times', title='the Restless', count=100)
feat('good_morning', 'Not Where You Left Me', 'Change layers in the last moment before a Mare lands', title='the Elsewhere')
feat('fell_up', 'Fell Up', 'Fall upwards from the bottom of a well to the top of an island')
feat('fluffed', 'Best in Bed', 'Throw twenty dukes off the King in one tournament', title='the Fluffed')
feat('duke_bane', 'A Hundred Dukes a-Leaping', 'Throw a hundred dukes off the King, all told', title='Scourge of the Gentry', count=100)
feat('tucked_in', 'Night Night, Castle', 'Tuck in all four bed knobs before the castle comes down by itself', title='the Castle-Tucker')
record('pillow_fight', 'Pillow fight on the King', unit='dukes')
feat('waves', 'Nobody Drowned', 'Ride one wave all the way across the Blanket Sea')
record('blanket_surf', 'Longest ride on a blanket wave', unit='blocks')
record('castle_tuck', 'Castle tucked in', unit='seconds', low=True)

item('feather_pillow', 'Tournament Pillow', 'cloth', ['#ffffff', LAV, '#f3e6f6'], lore='Regulation weight. In the tournament it throws a duke half as far again. Everywhere else it is a pillow.', kind='tool', stack=1)
recipe('feather_pillow', 1, 'eider_down*4', 'old_linen*2')

# --- creatures --------------------------------------------------------------------------------------------------------
BLACK, SKIN = '#2b2a35', '#e2b89a'


def pair(name, x, y, z, boxes, role):
    """A right and a left part, mirrored. boxes: corner and size for the right side (x grows outwards)."""
    side = lambda s: [B(((c[0] if s > 0 else -c[0] - d[0]), c[1], c[2]), d, *rest) for c, d, *rest in boxes]
    return [P(name + '_r', (x, y, z), side(1), role=role), P(name + '_l', (-x, y, z), side(-1), role=role)]


mob('host', 'Host', hits=5, speed=.95, voice='cloth', gesture='grab', drops=[('silver_thread', 0, 2, .7), ('seed_cake', 1, 1, .2)], text='Tall, faceless and very pleased to see you. Every Host has a chair ready. Step aside when it says "Do sit".',
    body=[P('body', (0, 18, 0), [B((-5, 0, -3), (10, 15, 6), BLACK, 'cloth'), B((-2, 1, -4), (4, 13, 1), '#f4f0e6', 'cloth'), B((-2, 12, -5), (4, 2, 1), '#8d2f3b'), B((-5, -8, 2), (4, 8, 1), BLACK, 'cloth'), B((1, -8, 2), (4, 8, 1), BLACK, 'cloth')]),
          P('head', (0, 33, 0), [B((-4, 0, -4), (8, 10, 8), '#efe3d2'), B((-5, 7, -4), (10, 4, 9), '#5b5666', 'fur')], role='head'), *pair('leg', 2.5, 18, 0, [((-2, -18, -2), (4, 18, 4), '#23222b', 'cloth')], 'leg'),
          P('tray_arm', (6, 30, 0), [B((0, -3, -11), (3, 4, 13), BLACK, 'cloth'), B((0, -3, -14), (3, 3, 3), '#f4f0e6')]), P('tray', (7, 31, -14), [B((-7, 0, -7), (14, 1, 14), '#d9d6de', 'metal'), B((-5, 1, -4), (4, 3, 4), '#ffffff'), B((1, 1, 0), (5, 5, 5), LAV, 'spots'), B((2, 6, 1), (3, 1, 3), '#c9a24e'), B((2, 1, -5), (3, 2, 3), BUTTER)], role='bob'),
          P('arm', (-6.5, 31, 0), [B((-1.5, -14, -2), (3, 14, 4), BLACK, 'cloth'), B((-1.5, -16, -2), (3, 2, 4), '#f4f0e6')], role='arm')],
    attacks=[atk('custom', hook='seat', windup=26, cooldown=110, range=7, power=.6, tell='DO SIT', color=LAV), atk('melee', windup=16, cooldown=36, range=3, tell='TEA?')])
mob('drape', 'Drape', hits=4, speed=1.05, move='float', voice='cloth', gesture='grab', drops=[('old_linen', 1, 2, .8)], traits=['ambush'], text='A sheet standing up with nothing under it. It would like that to be you.',
    body=[P('body', (0, 0, 0), [B((-5, 6, -5), (10, 20, 10), LINEN, 'cloth'), B((-7, 0, -6), (14, 8, 12), '#cfc9ba', 'cloth'), B((-4, 25, -4), (8, 3, 8), '#e4dfd2', 'cloth'), B((-3, 18, -6), (2, 4, 1), '#5c5850'), B((1, 18, -6), (2, 4, 1), '#5c5850')], role='sway'),
          *pair('arm', 5, 20, 0, [((0, -12, -3), (3, 13, 6), '#cfc9ba', 'cloth')], 'arm')],
    attacks=[atk('grab', windup=22, cooldown=100, range=4, tell='FLUMP', ticks=30, power=.7, effect='slowness:2:2'), atk('melee', windup=14, cooldown=34, range=2.6)])
mob('linen_moth', 'Linen Moth', hits=3, hurts='light', speed=1.15, move='fly', voice='wing', drops=[('moth_dust', 1, 2, .8), ('old_linen', 0, 1, .4)], traits=['blanks', 'pack'], text='Eats cloth, paper and good news. What it chews comes back when it has moved on.',
    body=[P('body', (0, 10, 0), [B((-3, -3, -5), (6, 6, 11), '#cfc6b4', 'fur'), B((-2, -2, 6), (4, 4, 5), '#a99e88', 'stripes')]), P('head', (0, 11, -5), [B((-3, -3, -4), (6, 5, 4), '#e0d8c6', 'fur'), B((-4, -1, -5), (2, 3, 2), LAMP, glow=True), B((2, -1, -5), (2, 3, 2), LAMP, glow=True), B((-3, 2, -6), (1, 5, 1), '#8f8470'), B((2, 2, -6), (1, 5, 1), '#8f8470')], role='head'),
          *pair('wing', 3, 12, 0, [((0, 0, -7), (15, 1, 9), '#b9ad98', 'cloth'), ((0, 0, 2), (10, 1, 7), '#a0937c', 'cloth'), ((9, 0.2, -5), (4, 1, 4), '#5c5140', 'spots')], 'wing')],
    attacks=[atk('charge', windup=16, cooldown=60, range=9, speed=1.0, length=9, tell='FFFT'), atk('melee', windup=14, cooldown=40, range=2)])
mob('folding_bed', 'Folding Bed', hits=6, hurts='heavy', speed=.75, move='hop', voice='metal', gesture='shell', drops=[('bed_spring', 1, 3, .9), ('eider_down', 0, 2, .5)], traits=['ambush', 'stuck_after_charge'], text='An empty bed, slightly too neat. A real one has a dent in the pillow.',
    body=[P('body', (0, 6, 0), [B((-8, -2, 0), (16, 3, 16), '#4a4a55', 'metal'), B((-7, 1, 0), (14, 4, 15), '#f4f0e6', 'cloth'), B((-5, 5, 8), (10, 3, 6), '#ffffff', 'cloth'), B((-8, -2, 15), (16, 16, 2), '#4a4a55', 'metal'), B((-8, -6, 12), (2, 4, 2), '#4a4a55', 'metal'), B((6, -6, 12), (2, 4, 2), '#4a4a55', 'metal')]),
          P('jaw', (0, 6, 0), [B((-8, -2, -16), (16, 3, 16), '#4a4a55', 'metal'), B((-7, 1, -15), (14, 4, 15), '#56719f', 'cloth'), B((-8, -2, -17), (16, 9, 2), '#4a4a55', 'metal'), B((-8, -6, -14), (2, 4, 2), '#4a4a55', 'metal'), B((6, -6, -14), (2, 4, 2), '#4a4a55', 'metal')] + [B((x, 5, -13), (1, 3, 1), '#d9ad52', 'metal') for x in (-6, -3, 0, 3, 5)], role='jaw')],
    attacks=[atk('leap', windup=26, cooldown=80, range=8, radius=3, tell='SPROING'), atk('melee', windup=18, cooldown=44, range=3, tell='SNAP')])
mob('overtired', 'Overtired', hits=5, speed=.8, voice='person', gesture='grab', drops=[('candle_end', 1, 2, .8), ('old_linen', 0, 1, .3)], text='Somebody’s tiredness, up and about without them. Noise and light upset it. Walk, put the torch away, lay a blanket over it.',
    body=[P('body', (0, 12, 0), [B((-3, 0, -2), (6, 13, 4), '#b8c0cc', 'cloth'), B((-4, -8, -3), (8, 9, 6), '#a9b2c0', 'cloth')]), P('head', (0, 25, 0), [B((-4, 0, -4), (8, 8, 8), '#cdbfb6', 'face:angry'), B((-4, 6, -4), (8, 4, 8), '#4a4550', 'fur'), B((-5, 4, 0), (2, 7, 3), '#4a4550', 'fur'), B((3, 3, 1), (3, 6, 3), '#4a4550', 'fur'), B((-3, 2, -5), (2, 1, 1), '#7a5a7a'), B((1, 2, -5), (2, 1, 1), '#7a5a7a')], role='head'),
          P('arm_r', (4, 22, 0), [B((-1, -2, -15), (2, 3, 16), '#b8c0cc', 'cloth'), B((-1, -2, -18), (2, 2, 3), '#cdbfb6')], role='sway'), P('arm_l', (-4, 22, 0), [B((-1, -2, -15), (2, 3, 16), '#b8c0cc', 'cloth'), B((-1, -2, -18), (2, 2, 3), '#cdbfb6')], role='sway'), *pair('leg', 2, 12, 0, [((-1, -12, -1), (2, 12, 2), '#cdbfb6', 'skin')], 'leg')],
    attacks=[atk('grab', windup=20, cooldown=80, range=3, ticks=24, tell='SHHH'), atk('melee', windup=14, cooldown=30, range=2.6)])
mob('mare', 'Mare', hits=6, hurts='heavy', speed=1.2, voice='horse', gesture='charge', size=1.15, drops=[('black_horsehair', 1, 3, .9), ('wink', 1, 1, .02)], text='Walks in the layer you are not in. When the hoofprints stop, move. Better still, change sides: it lands where you no longer are.',
    body=[P('body', (0, 20, 0), [B((-5, -5, -11), (10, 11, 22), '#17161d', 'fur'), B((-1, 6, -12), (2, 4, 12), '#2f2c3d', 'fur')]), P('neck', (0, 24, -10), [B((-3, -3, -5), (6, 14, 7), '#17161d', 'fur'), B((-1, 0, 2), (2, 13, 2), '#2f2c3d', 'fur')], role='head'),
          P('head', (0, 34, -12), [B((-3, -3, -9), (6, 6, 11), '#1f1d28', 'fur'), B((-4, 0, -4), (1, 2, 2), '#e8e6ff', glow=True), B((3, 0, -4), (1, 2, 2), '#e8e6ff', glow=True), B((-3, 3, 0), (2, 3, 1), '#17161d'), B((1, 3, 0), (2, 3, 1), '#17161d')], role='head'),
          P('tail', (0, 23, 11), [B((-1, -14, 0), (3, 15, 3), '#2f2c3d', 'fur')], role='tail')] + [P(f'leg_{n}', (x, 16, z), [B((-1.5, -7, -1.5), (3, 8, 3), '#17161d', 'fur'), B((-2, -8, -2.5), (4, 3, 4), '#2f2c3d'), B((-1, -13, 0), (2, 6, 2), '#17161d', 'fur'), B((-2, -13, -1), (4, 2, 4), '#2f2c3d'), B((-1.5, -16, -2), (3, 3, 4), '#0f0e14')], role='leg') for n, x, z in (('fr', 3, -8), ('fl', -3, -8), ('br', 3, 8), ('bl', -3, 8))],
    attacks=[atk('custom', hook='cross', windup=20, cooldown=180, range=16, power=1.4, tell='clip clop', color='#8f8ad0'), atk('melee', windup=16, cooldown=40, range=3)])
mob('yawn', 'Yawn', hits=3, hurts='light', speed=.7, move='float', voice='paper', drops=[('ink_sac', 1, 2, .6), ('dream_thread', 0, 1, .4)], text='A round mouth in chalk. It is catching. Look away when it breathes in.',
    body=[P('body', (0, 14, 0), [B((-6, 5, -2), (12, 3, 4), '#f4f0e6', 'chalk'), B((-6, -8, -2), (12, 3, 4), '#f4f0e6', 'chalk'), B((-8, -6, -2), (3, 12, 4), '#f4f0e6', 'chalk'), B((5, -6, -2), (3, 12, 4), '#f4f0e6', 'chalk'), B((-5, -5, 0), (10, 10, 1), '#14131a'), B((-3, 3, -1), (2, 2, 2), '#ffffff'), B((1, 3, -1), (2, 2, 2), '#ffffff')], role='bob'), P('jaw', (0, 9, 0), [B((-3, 0, -3), (6, 2, 3), ROSE)], role='jaw')],
    attacks=[atk('custom', hook='yawn', windup=34, cooldown=110, range=14, tell='haaaaAAAH', color='#f4f0e6', power=.3), atk('melee', windup=14, cooldown=40, range=2)])
mob('crumb', 'Crumb', hits=1, hurts='light', speed=1.25, move='hop', size=.8, voice='paper', drops=[('candle_end', 0, 1, .1)], traits=['pack'], text='What everybody left who ever had toast in bed. One is nothing. It is never one.',
    body=[P('body', (0, 3, 0), [B((-3, -3, -3), (6, 5, 6), '#c98a4a', 'spots'), B((-1, 2, -2), (3, 2, 3), '#e0ae6a', 'spots'), B((-2, 0, -4), (1, 1, 1), '#2a1f14'), B((1, 0, -4), (1, 1, 1), '#2a1f14')], role='bob'), *pair('leg', 2, 1, 0, [((0, -1, -1), (2, 1, 2), '#8a5a2a')], 'leg')],
    attacks=[atk('melee', windup=14, cooldown=26, range=1.6)])

mob('dust_bunny', 'Dust Bunny', hits=3, hurts='light', speed=1.2, move='hop', voice='paper', drops=[('eider_down', 0, 1, .5), ('old_linen', 0, 1, .3)], traits=['splits:crumb:2', 'pack'], text='Two hundred years of under the bed, with ears. It sneezes when you hit it, and then there are more of something.',
    body=[P('body', (0, 5, 0), [B((-5, -5, -5), (10, 9, 11), '#8f8b8a', 'fur'), B((-4, 3, -3), (8, 3, 7), '#a39f9c', 'fur'), B((-6, -4, -2), (12, 5, 5), '#a39f9c', 'fur')], role='bob'), P('head', (0, 9, -4), [B((-4, -3, -5), (8, 7, 6), '#9a9694', 'fur'), B((-3, 0, -6), (2, 2, 1), '#ffd36a', glow=True), B((1, 0, -6), (2, 2, 1), '#ffd36a', glow=True), B((-1, -2, -6), (2, 1, 1), '#5c5850')], role='head'), *pair('ear', 1, 13, -5, [((0, 0, -1), (3, 10, 2), '#b3aeaa', 'fur')], 'ear')],
    attacks=[atk('leap', windup=20, cooldown=60, range=7, radius=2, tell='ah — ah —', power=.8), atk('zone', windup=22, cooldown=130, range=4, radius=3, ticks=70, look='white_ash', tell='CHOO', color='#b3aeaa', effect='slowness:2:1', power=.35)])
mob('alarm_clock', 'Alarm Clock', hits=4, speed=1.35, voice='metal', gesture='charge', drops=[('bed_spring', 1, 2, .9), ('silver_thread', 0, 1, .3)], traits=['explodes'], text='The only thing in the dream that knows what time it really is. Do not let it finish.',
    body=[P('body', (0, 14, 0), [B((-7, -8, -3), (14, 14, 6), '#e8483c', 'metal'), B((-6, -7, -4), (12, 12, 1), '#fffaf0', 'plain'), B((-1, -1, -5), (1, 5, 1), '#14131a'), B((-1, -1, -5), (4, 1, 1), '#14131a'), B((-4, 1, -5), (2, 2, 1), '#14131a'), B((2, 1, -5), (2, 2, 1), '#14131a'), B((-3, -5, -5), (6, 1, 1), '#e8483c')], role='sway'), P('bell_r', (4, 21, 0), [B((-3, 0, -3), (6, 4, 6), '#ffd76a', 'metal')], role='bob'), P('bell_l', (-4, 21, 0), [B((-3, 0, -3), (6, 4, 6), '#ffd76a', 'metal')], role='bob'), P('hammer', (0, 20, 0), [B((-1, 0, -1), (2, 6, 2), '#5a6068', 'metal'), B((-2, 5, -1), (4, 2, 2), '#5a6068', 'metal')], role='sway'), *pair('leg', 4, 7, 0, [((-1, -7, -1), (3, 7, 3), '#c9a24e', 'metal'), ((-1, -7, -3), (3, 2, 3), '#c9a24e', 'metal')], 'leg')],
    attacks=[atk('custom', hook='ring_ring', windup=30, cooldown=130, range=9, power=.7, tell='RRRRING', color='#ffd76a'), atk('melee', windup=14, cooldown=34, range=2.4, tell='tick')])
mob('big_teddy', 'Teddy, Life-Size', hits=9, hurts='heavy', speed=.8, voice='bear', gesture='grab', size=1.7, drops=[('eider_down', 2, 4, 1), ('nod', 1, 1, .12), ('toy_letters', 1, 2, .4)], text='It only wants a hug. It has wanted one for two hundred years and it has been practising on trees.',
    body=[P('body', (0, 8, 0), [B((-7, -3, -5), (14, 15, 11), '#c08a4e', 'fur'), B((-5, -1, -6), (10, 10, 1), '#e8c890', 'fur'), B((-1, 4, -7), (2, 2, 1), '#8a4a3a', 'cloth')]), P('head', (0, 20, 0), [B((-6, 0, -5), (12, 11, 10), '#c08a4e', 'fur'), B((-3, 1, -8), (6, 5, 3), '#e8c890', 'fur'), B((-1, 4, -9), (2, 2, 1), '#14131a'), B((-4, 6, -6), (2, 2, 1), '#14131a'), B((2, 6, -6), (2, 2, 1), '#14131a'), B((-8, 9, -2), (4, 5, 3), '#c08a4e', 'fur'), B((4, 9, -2), (4, 5, 3), '#c08a4e', 'fur')], role='head'), *pair('arm', 7, 18, 0, [((0, -10, -3), (5, 12, 6), '#a87440', 'fur')], 'arm'), *pair('leg', 4, 6, 0, [((-3, -6, -4), (6, 7, 8), '#a87440', 'fur')], 'leg')],
    attacks=[atk('grab', windup=26, cooldown=110, range=4, ticks=36, power=1.1, tell='HUG', color='#ffb0c0'), atk('slam', windup=26, cooldown=80, range=5, radius=5, tell='SIT'), atk('melee', windup=18, cooldown=40, range=3.4)])
TOPS = ['#c98ab0', '#6f9ad8', '#e0a04a', '#7fb87a']
for i, (id, name) in enumerate((('pillow_duke', 'Duke with a Pillow'), ('pillow_earl', 'Earl with a Bolster'))):
    mob(id, name, hits=8, hurts='light', speed=(1.15, .9)[i], size=(1, 1.35)[i], voice='person', gesture='charge', text='Entered for the honour of it. Throw him off the King.', body=person('#e6bd9f', '#cfc8bd', TOPS[i], '#efe9da', style='robe', hat=('cap', TOPS[i + 2]), hair_style='beard', age='old', extra=[P('pillow', (7, 17, -6), [B((-5, -4, -4), (10, 15, 5), '#ffffff', 'cloth'), B((-6, -3, -3), (12, 13, 3), '#f3e6f6', 'cloth')], role='sway')]),
        attacks=[atk('custom', hook='pillow', windup=(18, 26)[i], cooldown=(36, 50)[i], range=(3.2, 4)[i], power=(.18, .28)[i], tell=('FLUMP', 'ON GUARD')[i], color='#ffffff')])
mob('ruth_dreamed', 'Somebody with an Umbrella', mood='calm', move='still', hits=50, voice='person', text='She does not turn round. He cannot remember which side her parting was on, and he will not guess.', body=person('#d9a988', '#8b7a6a', '#3a4a7c', '#2b2a35', style='dress', hair_style='long', face='none'))
mob('guest', 'Guest', mood='calm', hits=8, voice='person', speed=1.0, text='A duke, or an earl. Click to have one follow you, and again to leave it somewhere. Guests believe what they are standing next to.',
    body=person('#e6bd9f', '#cfc8bd', LAV, '#5b5666', style='coat', hat='tall', hair_style='short', age='old'))
mob('watchman', 'Night Watchman', mood='calm', hits=8, voice='person', speed=.7, text='Walks all night, so that nobody else has to. Counts beds under his breath.',
    body=person('#d9a988', '#cfc8bd', '#3a4a7c', '#2b2a35', style='coat', hat=('brim', '#3a4a7c'), age='old') + [P('lamp', (8, 14, -5), [B((-2, -5, -2), (4, 5, 4), '#ffd36a', 'glow', glow=True), B((-1, 0, -1), (2, 3, 2), '#c9a24e', 'metal')], role='bob')])
mob('courtier', 'Courtier', mood='calm', hits=8, voice='person', text='Dines next door to the king. Believes he is quite well.', body=person('#d9a988', '#6d4c33', '#c98a9a', '#efe9da', style='dress', hat='crown', hair_style='bun'))
mob('eider', 'Eider', mood='shy', hits=2, voice='duck', speed=.8, drops=[('eider_down', 1, 3, 1)], text='Fat ducks that walk through both layers as if there were only one. Where they cross thin air, somebody has been dreaming a floor.',
    body=[P('body', (0, 4, 0), [B((-5, 0, -7), (10, 8, 14), '#f4f0e6', 'feathers'), B((-4, 1, 6), (8, 5, 4), BLACK, 'feathers'), B((-4, -1, -5), (8, 2, 10), BLACK, 'feathers')]), P('head', (0, 11, -6), [B((-3, 0, -3), (6, 6, 6), '#f4f0e6', 'feathers'), B((-3, 5, -3), (6, 2, 6), BLACK, 'feathers'), B((-2, 1, -7), (4, 2, 4), '#a9a06a'), B((-4, 2, -2), (1, 2, 1), '#14131a'), B((3, 2, -2), (1, 2, 1), '#14131a')], role='head'),
          *pair('wing', 5, 11, -1, [((0, -6, -4), (1, 6, 10), '#e4dfd2', 'feathers')], 'wing'), *pair('leg', 2, 4, 0, [((-1, -4, -1), (2, 4, 2), '#8a8a4a'), ((-1, -4, -4), (3, 1, 4), '#8a8a4a')], 'leg')])
mob('house_cat', 'House Cat', mood='shy', hits=3, voice='cat', speed=1.1, text='Sees both layers and approves of neither. If a cat looks at an empty chair, somebody is dreaming in it.',
    body=[P('body', (0, 6, 0), [B((-3, 0, -6), (6, 5, 12), '#7d7a86', 'stripes'), B((-2, -1, -5), (4, 2, 9), '#e4dfd2', 'fur')]), P('head', (0, 11, -6), [B((-3, -2, -5), (6, 5, 5), '#7d7a86', 'stripes'), B((-2, -2, -6), (4, 2, 1), '#e4dfd2'), B((-3, 3, -3), (2, 2, 1), '#5c5966'), B((1, 3, -3), (2, 2, 1), '#5c5966'), B((-2, 0, -6), (1, 1, 1), BUTTER, glow=True), B((1, 0, -6), (1, 1, 1), BUTTER, glow=True)], role='head'),
          P('tail', (0, 10, 6), [B((-1, 0, 0), (2, 2, 9), '#5c5966', 'stripes')], role='tail')] + [P(f'leg_{i}', (x, 6, z), [B((-1, -6, -1), (2, 6, 2), '#7d7a86')], role='leg') for i, (x, z) in enumerate(((2, -5), (-2, -5), (2, 5), (-2, 5)))])
mob('counting_sheep', 'Counting Sheep', mood='calm', hits=4, voice='sheep', move='hop', speed=.8, drops=[('white_wool', 1, 2, 1)], text='Numbered. They hop in order. Count along and you wake up a little less comfortable.',
    body=[P('body', (0, 7, 0), [B((-6, 0, -8), (12, 11, 16), '#efe9dc', 'fur'), B((-7, 3, -4), (1, 6, 8), '#ffffff', 'letters'), B((6, 3, -4), (1, 6, 8), '#ffffff', 'letters')]), P('head', (0, 15, -8), [B((-3, -4, -6), (6, 7, 6), '#3a3634', 'face:sleepy'), B((-4, 2, -4), (8, 3, 5), '#efe9dc', 'fur'), B((-6, 0, -2), (3, 2, 2), '#3a3634'), B((3, 0, -2), (3, 2, 2), '#3a3634')], role='head')]
         + [P(f'leg_{i}', (x, 7, z), [B((-1.5, -7, -1.5), (3, 7, 3), '#3a3634')], role='leg') for i, (x, z) in enumerate(((4, -5), (-4, -5), (4, 5), (-4, 5)))])
mob('bolster_hound', 'Bolster Hound', mood='calm', hits=8, voice='dog', speed=.9, text='Very long and very low. Lies across whoever is asleep. Nothing gets past it, slowly.',
    body=[P('body', (0, 4, 0), [B((-5, 0, -18), (10, 8, 36), '#b09a7e', 'fur'), B((-5, 1, -6), (10, 8, 3), '#d8c8ae', 'fur'), B((-5, 1, 6), (10, 8, 3), '#d8c8ae', 'fur')], role='sway'), P('head', (0, 9, -18), [B((-4, -3, -7), (8, 7, 8), '#c2ac8e', 'fur'), B((-2, -3, -11), (4, 4, 4), '#d8c8ae', 'fur'), B((-1, 0, -12), (2, 1, 1), BLACK), B((-3, 1, -8), (2, 1, 1), BLACK), B((1, 1, -8), (2, 1, 1), BLACK)], role='head'),
          *pair('ear', 4, 12, -20, [((0, -8, -2), (2, 8, 4), '#8f7a60', 'fur')], 'ear'), P('tail', (0, 10, 18), [B((-1, 0, 0), (2, 2, 8), '#8f7a60', 'fur')], role='tail')] + [P(f'leg_{i}', (x, 4, z), [B((-2, -4, -2), (4, 4, 4), '#8f7a60', 'fur')], role='leg') for i, (x, z) in enumerate(((3, -14), (-3, -14), (3, 14), (-3, 14)))])

# --- what a sleeping boss dreams of ---------------------------------------------------------------------------------------
mob('lit_window', 'Somebody’s Window', mood='calm', move='still', hits=4, hurts='light', voice='wood', text='One of the windows he still has to knock on. It is lit. It has always been lit. Put it out and he starts counting again.',
    body=[P('body', (0, 0, 0), [B((-9, 0, -3), (18, 5, 7), '#5c5140', 'wood'), B((-8, 5, -2), (16, 24, 5), '#6e655f', 'wood'), B((-6, 7, -3), (5, 9, 1), '#ffd36a', glow=True), B((1, 7, -3), (5, 9, 1), '#ffd36a', glow=True), B((-6, 18, -3), (5, 9, 1), '#ffe6a0', glow=True), B((1, 18, -3), (5, 9, 1), '#ffe6a0', glow=True), B((-10, 29, -4), (20, 3, 9), '#3a4a7c', 'cloth')])])
mob('ticket_post', 'Please Take a Number', mood='calm', move='still', hits=4, hurts='light', voice='metal', text='It gives out numbers. The numbers are all sixty-four.',
    body=[P('body', (0, 0, 0), [B((-5, 0, -5), (10, 3, 10), '#4a4550', 'metal'), B((-2, 3, -2), (4, 14, 4), '#8a7460', 'metal'), B((-7, 17, -5), (14, 14, 10), '#b03a2e', 'metal'), B((-5, 23, -6), (10, 6, 1), '#ffe2a0', glow=True), B((-3, 18, -7), (6, 3, 3), '#f4f0e6', 'paper'), B((-3, 10, -7), (6, 8, 1), '#f4f0e6', 'letters')])])
mob('night_light', 'Night Light', mood='calm', move='still', hits=4, hurts='light', voice='glass', text='Left on so that nobody would be frightened. It frightens people.',
    body=[P('body', (0, 0, 0), [B((-6, 0, -6), (12, 3, 12), '#c9a24e', 'metal'), B((-2, 3, -2), (4, 8, 4), '#c9a24e', 'metal')]), P('moon', (0, 20, 0), [B((-8, -8, -3), (6, 16, 6), '#fff2c0', glow=True), B((-3, 5, -3), (9, 4, 6), '#fff2c0', glow=True), B((-3, -9, -3), (9, 4, 6), '#fff2c0', glow=True), B((-3, -2, -4), (3, 1, 1), '#3a4a7c')], role='bob')])

# --- minibosses -------------------------------------------------------------------------------------------------------
miniboss('head_of_table', 'The Head of the Table', tip='When the glasses ring, it charges in a straight line. Step aside and hit it while it is stuck.', title='Twenty-four legs and no manners', hurts='heavy', speed=1.15, voice='wood', arena=18, start='Nobody has been excused.', end='You may leave the table.', first=[('good_silver', 1)], drops=[('seed_cake', 2, 4, 1), ('silver_thread', 3, 5, 1), ('nod', 1, 1, .5), ('good_silver', 1, 1, .12)],
         text='A laid dining table at a gallop. The glasses ring before it charges.',
         body=[P('body', (0, 20, 0), [B((-13, 0, -28), (26, 3, 56), '#f4f0e6', 'cloth'), B((-14, -6, -28), (1, 8, 56), '#f4f0e6', 'cloth'), B((13, -6, -28), (1, 8, 56), '#f4f0e6', 'cloth'), B((-13, -6, -29), (26, 8, 1), LAV, 'cloth')] + [B((x, 3, z), (5, 1, 5), '#cfe0ea') for x in (-11, 6) for z in (-22, -9, 4, 17)] + [B((x, 3, z), (2, 4, 2), '#e8f4f8', 'glass') for x in (-5, 3) for z in (-20, -6, 8, 20)]
                  + [B((-2, 3, -3), (4, 2, 4), '#c9a24e', 'metal'), B((-1, 5, -2), (2, 8, 2), '#c9a24e', 'metal'), B((-6, 12, -2), (12, 1, 2), '#c9a24e', 'metal')] + [B((x, 13, -2), (2, 4, 2), '#ffe2a0', glow=True) for x in (-6, -1, 4)]),
               P('head', (0, 24, -28), [B((-6, 0, -8), (12, 5, 10), '#a5653a', 'skin'), B((-7, -1, -9), (14, 1, 12), '#d9d6de', 'metal'), B((-2, 1, -10), (4, 3, 3), '#8db56a'), B((-5, 4, -6), (2, 2, 2), '#14131a'), B((3, 4, -6), (2, 2, 2), '#14131a')], role='head')]
              + [P(f'leg_{i}{s}', (s * 10, 20, -24 + i * 9.5), [B((-1.5, -20, -3), (3, 20, 2), WOOD, 'wood'), B((-1.5, -20, 1), (3, 20, 2), '#8a7460', 'wood')], role='leg') for i in range(6) for s in (-1, 1)],
         music='miniboss', encore=[atk('shoot', windup=18, cooldown=80, range=16, look='bowl', count=9, spread=70, tell='THE SOUP COURSE', power=.6), atk('rain', windup=24, cooldown=120, range=18, count=7, radius=8, look='cake', tell='PUDDING', color='#ffb0c0')],
     phases=[phase(1, [atk('charge', windup=30, cooldown=80, range=18, speed=1.3, length=16, tell='TING TING TING', color=ROSE), atk('shoot', windup=20, cooldown=70, range=14, look='bowl', count=4, spread=26, tell='PLATES')], traits=['stuck_after_charge']),
                 phase(.45, [atk('charge', windup=25, cooldown=60, range=18, speed=1.5, length=18, tell='TING TING TING', color=ROSE), atk('slam', windup=28, cooldown=90, range=6, radius=6, tell='GRACE!')], traits=['stuck_after_charge'], say='Elbows!')])
miniboss('waltzing_smith', 'The Smith Who Waltzes', tip='He counts to three. One and two are small swings, three is the hammer: step back on three, then hit him.', hits=50, title='Gilbert Fuss, asleep on his feet', hurts='heavy', speed=.9, voice='person', arena=14, start='One, two, three. One, two, three.', end='Lovely. Thank you. Mind the step.', first=[('three_four', 1)], drops=[('iron_ingot', 3, 6, 1), ('bed_spring', 3, 5, 1), ('nod', 1, 1, .5), ('three_four', 1, 1, .12)], size=1.35,
         text='He dances with a sledgehammer. The third beat is the one that matters.',
         body=person('#c98a66', '#8b3f2b', '#b8c0cc', '#6b5a4c', style='apron', hat='cap', hair_style='beard', extra=[P('hammer', (8, 20, -4), [B((-1, -10, -1), (2, 26, 2), WOOD, 'wood'), B((-4, 14, -5), (8, 7, 11), '#5a6068', 'metal')], role='sway')]),
         music='miniboss', encore=[atk('slam', windup=20, cooldown=60, range=7, radius=8, rings=3, tell='ONE-TWO-THREE'), atk('beam', windup=22, cooldown=110, range=8, length=8, sweep=360, ticks=36, tell='PIROUETTE', power=.8)],
     phases=[phase(1, [atk('melee', windup=16, cooldown=20, range=4, arc=120, tell='one', power=.6), atk('melee', windup=16, cooldown=20, range=4, arc=120, tell='two', power=.6), atk('slam', windup=26, cooldown=70, range=5, radius=5, tell='THREE')]),
                 phase(.5, [atk('slam', windup=25, cooldown=50, range=6, radius=6, rings=2, tell='THREE'), atk('leap', windup=26, cooldown=70, range=10, radius=4, tell='AND TURN')], say='They’re playing the quick one!')])
miniboss('under_bed_nine', 'What Is Under Bed Nine', tip='It does not walk. Its arms shoot along the stripes on the floor: step off them, then run in and hit the bed.', hits=55, title='Nobody has looked', move='still', hurts='heavy', voice='stone', arena=14, start='(something says your name, politely, from below)', end='(it lets go of the floor)', drops=[('blanket', 2, 3, 1), ('black_horsehair', 3, 5, 1), ('nod', 1, 1, .5)], size=1.3,
         text='Two very long arms and no opinion about whose they are. It reaches from any bed in the room.',
         body=[P('body', (0, 0, 0), [B((-14, 0, -8), (28, 9, 22), '#2a2433', 'wood'), B((-13, 9, -7), (26, 4, 20), SHEET, 'cloth'), B((-13, 10, -7), (26, 5, 13), '#56719f', 'cloth'), B((-12, 0, -9), (24, 8, 1), '#08070b'), B((-7, 3, -10), (3, 3, 1), '#e8e6ff', glow=True), B((4, 3, -10), (3, 3, 1), '#e8e6ff', glow=True)]),
               *pair('arm', 9, 5, -9, [((-2, -3, -14), (5, 5, 14), '#4a4060', 'skin'), ((-1, -3, -28), (4, 4, 14), '#5a4f74', 'skin'), ((-3, -4, -35), (8, 5, 7), '#4a4060', 'skin'), ((-3, -4, -41), (2, 3, 6), '#3a3150'), ((0, -4, -42), (2, 3, 7), '#3a3150'), ((3, -4, -41), (2, 3, 6), '#3a3150')], 'arm')],
         music='miniboss', encore=[atk('safe', windup=40, cooldown=220, range=20, gaps=4, radius=14, tell='FEET UP', color='#8f8ad0'), atk('summon', windup=26, cooldown=400, range=20, mob='dust_bunny', count=4, tell='(sneeze)')],
     phases=[phase(1, [atk('lines', windup=25, cooldown=50, range=14, count=2, length=14, width=2, tell='SHFFF', color='#8f8ad0'), atk('pull', windup=30, cooldown=110, range=12, radius=10, tell='COME HERE'), atk('melee', windup=18, cooldown=36, range=4, arc=140)]),
                 phase(.5, [atk('blink', windup=25, cooldown=90, range=16, tell='WRONG BED'), atk('lines', windup=25, cooldown=44, range=14, count=4, length=14, width=2, tell='SHFFF', color='#8f8ad0'), atk('grab', windup=26, cooldown=100, range=5, ticks=30, tell='GOTCHA')], say='(the other beds begin to rattle)')])
miniboss('commodores_pike', "The Commodore's Pike", tip='It charges in a straight line. Step aside and hit it while it is stuck, but not from the front: it spits water there.', title='A minnow, as remembered', hurts='heavy', move='float', speed=1.2, voice='fish', arena=20, start='(it was so much smaller in the jar)', end='(plop)', drops=[('cooked_cod', 2, 4, 1), ('silver_thread', 2, 4, 1), ('nod', 1, 1, .5)], size=1.5,
         text='The minnow you whispered about, as long as a barge. It has a grudge and a flag.',
         body=[P('body', (0, 12, 0), [B((-6, -6, -18), (12, 13, 34), '#6b8a5f', 'scales'), B((-5, -7, -16), (10, 2, 30), '#d9cf98', 'scales'), B((-1, 7, 2), (2, 6, 12), '#8a5a3a', 'cloth'), B((-1, 7, -10), (1, 14, 1), WOOD, 'wood'), B((0, 15, -10), (1, 6, 9), '#d9d3c3', 'stripes')]),
               P('head', (0, 13, -18), [B((-5, -1, -16), (10, 7, 16), '#7a9a6c', 'scales'), B((-6, 3, -8), (1, 3, 3), BUTTER, glow=True), B((5, 3, -8), (1, 3, 3), BUTTER, glow=True)] + [B((x, -3, -15 + i * 3), (1, 2, 1), '#ffffff') for x in (-5, 4) for i in range(5)], role='head'),
               P('jaw', (0, 11, -18), [B((-4, -4, -14), (8, 4, 14), '#d9cf98', 'scales')], role='jaw'), P('tail', (0, 12, 16), [B((-4, -4, 0), (8, 8, 10), '#6b8a5f', 'scales'), B((-1, -10, 9), (2, 20, 10), '#8a5a3a', 'cloth')], role='tail'), *pair('wing', 6, 8, -6, [((0, -1, 0), (8, 1, 7), '#8a5a3a', 'cloth')], 'wing')],
         music='miniboss', encore=[atk('beam', windup=26, cooldown=120, range=16, length=16, sweep=110, ticks=36, tell='BROADSIDE', color='#7fb6d6'), atk('rain', windup=22, cooldown=110, range=20, count=9, radius=9, look='water', tell='DEPTH CHARGES', color='#7fb6d6', power=.8)],
     phases=[phase(1, [atk('charge', windup=26, cooldown=70, range=18, speed=1.4, length=16, tell='GLOOP'), atk('cone', windup=24, cooldown=80, range=9, angle=70, tell='SPLOSH', color='#7fb6d6')], traits=['stuck_after_charge']),
                 phase(.4, [atk('leap', windup=28, cooldown=70, range=14, radius=5, tell='BREACH'), atk('charge', windup=25, cooldown=55, range=18, speed=1.6, length=18, tell='GLOOP')], traits=['stuck_after_charge'], say='(the little flag goes up)')])

# --- the three -------------------------------------------------------------------------------------------------------
boss('knocker_up', 'The Knocker-Up', tip='When he grows and nothing hurts him: wake up with the Dream Lantern, right-click the tied cupboard, fall asleep again and hit him while he is small. When rings of light run out from him, jump over them or stand under a bell.', title='Elias Tapp, two hundred years late', hits=130, speed=.85, voice='wood', arena=17, size=2.1, box=(1.6, 7.2), first=[('wink', 2), ('knockers_pole', 1), ('four_oclock', 1)], drops=[('bed_spring', 3, 6, 1), ('silver_thread', 2, 4, 1), ('four_oclock', 1, 1, .12)], traits=['weak:charge'],
     start='Four o’clock! Four o’clock, and not one lamp lit!', end='You’re up. Well. That’s one.', text='In the cupboard he is small and seventy. In here he is as tall as everybody’s dread of him. The cupboard is in the waking belfry, on the same floor.',
     body=[P('body', (0, 26, 0), [B((-5, 0, -3), (10, 20, 7), '#3a3630', 'cloth'), B((-6, -10, -4), (12, 12, 9), '#2f2b27', 'cloth'), B((-6, 15, -4), (12, 4, 9), '#8a5a4a', 'cloth')]),
           P('head', (0, 46, 0), [B((-5, 0, -5), (10, 11, 10), '#4a4038', 'wood'), B((-4, 1, -6), (4, 4, 1), '#14131a', 'glass'), B((1, 1, -6), (4, 4, 1), '#ffd36a', glow=True), B((-4, 6, -6), (4, 4, 1), '#ffd36a', glow=True), B((1, 6, -6), (4, 4, 1), '#14131a', 'glass'), B((-6, 11, -7), (12, 3, 13), '#5c5140', 'cloth'), B((-5, 10, -9), (10, 1, 4), '#4a4132', 'cloth')], role='head'),
           *pair('leg', 3, 26, 0, [((-2, -26, -2), (4, 26, 4), '#23201d', 'cloth'), ((-2, -26, -5), (4, 3, 4), '#14131a')], 'leg'), P('arm_l', (-6, 42, 0), [B((-3, -22, -2), (3, 23, 4), '#3a3630', 'cloth'), B((-3, -25, -2), (3, 4, 4), '#cdbfb6', 'skin')], role='arm'),
           P('arm_r', (6, 42, 0), [B((0, -16, -2), (3, 17, 4), '#3a3630', 'cloth'), B((0, -19, -3), (3, 4, 5), '#cdbfb6', 'skin'), B((1, -42, -4), (2, 76, 2), WOOD, 'wood'), B((0, 33, -5), (4, 5, 4), '#c9c6cc', 'metal')], role='arm')],
     music='boss_sleeping_kingdom', encore=[atk('custom', hook='all_windows', windup=26, cooldown=150, range=26, power=.8, tell='ALL OF THEM', color='#ffd36a'), atk('rain', windup=24, cooldown=120, range=24, count=10, radius=11, look='watch_bell', tell='BELLS! BELLS!', color='#ffe2a0', power=.9), atk('custom', hook='rings', windup=26, cooldown=160, range=24, tell='AND AGAIN', color='#ffe2a0')],
     phases=[phase(1, [atk('custom', hook='tap', windup=30, cooldown=60, range=20, tell='TAP TAP', color='#ffd36a'), atk('cone', windup=24, cooldown=80, range=12, angle=50, tell='GRAVEL', power=.7), atk('melee', windup=20, cooldown=44, range=5, arc=140)]),
             phase(.75, [atk('custom', hook='tap', windup=26, cooldown=50, range=20, tell='TAP TAP', color='#ffd36a'), atk('beam', windup=30, cooldown=110, range=12, length=13, sweep=140, ticks=36, tell='REACH', power=.8), atk('cone', windup=24, cooldown=80, range=12, angle=50, tell='GRAVEL', power=.7)], say='Can’t you hear it? They can hear it! Look how they look at me!'),
             phase(.3, [atk('custom', hook='rings', windup=34, cooldown=100, range=24, tell='EVERYBODY UP', color='#ffe2a0'), atk('custom', hook='tap', windup=22, cooldown=44, range=20, tell='TAP TAP', color='#ffd36a')], say='All of you! All of you, up!')])

QUEUE = []
for i in range(9):  # hand on shoulder, bent round like a snake
    import math
    a = -1.15 + i * .29; x, z = math.sin(a) * 58, (1 - math.cos(a)) * 58 - 10 + (i % 2) * 3; coat = ['#6d7f8a', '#8a7460', '#5b5666', '#7a6a5a', '#56719f'][i % 5]; tall = [0, -2, 1, -5, 0, 2, -6, 1, 0][i]; skin = ['#e0b394', '#a87856', '#d9a988', '#c98a66'][i % 4]
    QUEUE += [P(f'b{i}', (x, 12 + tall, z), [B((-4, 0, -2), (8, 12, 5), coat, 'cloth'), B((-5, -5, -3), (10, 6, 7), coat, 'cloth'), B((3, 7, -3), (9, 3, 3), coat, 'cloth')], role='sway'),
              P(f'h{i}', (x, 24 + tall, z), [B((-3, 0, -3), (7, 7, 7), skin, 'face:sleepy'), B((-4, 5, -4), (9, 4, 9), ['#4a4550', '#8a7460', '#cfc8bd'][i % 3], 'fur')], role='head'), *[P(f'l{i}{s}', (x + s * 2, 12 + tall, z), [B((-1.5, -12 - tall, -1.5), (3, 12 + tall, 3), '#3a3634', 'cloth')], role='leg') for s in (-1, 1)]]
boss('long_queue', 'The Long Queue', tip='When they link arms and nothing hurts them: fall asleep, right-click three guests, lead them to the gate and right-click it. Then wake up and hit them. At the very end right-click the gate three times.', title='Sixty-three people who were told to wait', hits=150, speed=.8, voice='crowd', arena=20, box=(4.2, 2.0), point=False, first=[('wink', 2), ('now_serving', 1)], drops=[('old_linen', 4, 8, 1), ('candle_end', 3, 6, 1), ('now_serving', 1, 1, .12)], mercy=True,
     start='There’s a queue.', end='Is it our turn now?', text='Their day never ended, so they never did. Nan Fallow is first in line. In the dream there is a tea party in front of the gate, and a sheet over it.',
     body=[*QUEUE, P('lantern', (-52, 22, 22), [B((-3, -8, -3), (6, 8, 6), '#ffd36a', glow=True), B((-4, 0, -4), (8, 2, 8), '#5a5148', 'metal'), B((-1, 2, -1), (2, 5, 2), '#5a5148', 'metal')], role='bob')],
     music='boss_sleeping_kingdom', encore=[atk('shoot', windup=24, cooldown=110, range=20, look='candle_end', count=12, spread=170, tell='PASS IT ALONG', power=.6), atk('lines', windup=24, cooldown=90, range=18, count=6, length=18, width=2, tell='BOTH ENDS', color='#ffd36a', power=.9), atk('summon', windup=30, cooldown=420, range=24, mob='overtired', count=3, tell='FRIEND OF MINE')],
     phases=[phase(1, [atk('custom', hook='shuffle', windup=34, cooldown=120, range=16, tell='STAMP STAMP', color='#c9c6cc'), atk('beam', windup=28, cooldown=90, range=11, length=11, sweep=180, ticks=30, tell='PASS IT BACK', power=.8), atk('melee', windup=18, cooldown=40, range=5, arc=120)]),
             phase(.65, [atk('lines', windup=28, cooldown=60, range=16, count=3, length=16, width=2, tell='PUSH', color='#ffd36a'), atk('custom', hook='shuffle', windup=30, cooldown=110, range=16, tell='STAMP STAMP', color='#c9c6cc'), atk('charge', windup=34, cooldown=100, range=16, speed=1.1, length=14, tell='ARMS UP')], say='Somebody’s pushed in!'),
             phase(.25, [atk('rain', windup=26, cooldown=50, range=24, count=7, radius=9, look='chalkstone', tell='MIND YOUR HEADS', color='#a9a6a0')], traits=[], say='(Nan has stopped looking at you. She beats on the gate with both fists.)')])

boss('osbert', 'King Osbert, the Last One Up', tip='Stay near a burning candle. When hands catch your blows: fall asleep, right-click the courtiers, lead them to the lamp by the window and right-click it until nine have nodded. Then wake up and hit him.', title='He said he would sit up', hits=165, speed=.9, voice='person', arena=22, size=1.2, first=[('wink', 3), ('osberts_note', 1), ('lights_out', 1)], drops=[('candle_end', 4, 8, 1), ('dreamweave', 1, 2, 1), ('lights_out', 1, 1, .12)], mercy=True,
     start='Shoes off, please. They’ve only just dropped off.', end='Wake me when she’s in.', text='A tired man in a dressing gown. Stay in the candlelight. While the court next door believes he is well, he is.',
     body=person('#e2b89a', '#cfc8bd', '#7a3b46', '#d8d2c4', style='robe', hair_style='beard', age='adult', extra=[
         P('cap', (0, 31, 0), [B((-5, 0, -5), (10, 3, 10), '#c9a24e', 'metal'), B((-4, 3, -4), (8, 4, 8), '#3a4a7c', 'cloth'), B((2, 5, 1), (6, 3, 5), '#3a4a7c', 'cloth'), B((7, 2, 2), (3, 3, 3), '#f4f0e6', 'fur')], role='head'),
         P('snuffer', (8, 18, -5), [B((-1, -16, -1), (2, 48, 2), '#c9a24e', 'metal'), B((-3, 30, -8), (6, 5, 7), '#8a6a2a', 'metal')], role='sway')]),
     music='boss_sleeping_kingdom', encore=[atk('safe', windup=44, cooldown=260, range=24, gaps=3, radius=20, tell='LIGHTS OUT', color='#3a4a7c', power=1.1), atk('summon', windup=30, cooldown=420, range=24, mob='host', count=2, tell='SEE THEM OUT'), atk('beam', windup=26, cooldown=130, range=14, length=15, sweep=200, ticks=34, tell='ALL TWELVE', color='#ffe2a0', power=.9)],
     phases=[phase(1, [atk('custom', hook='snuff', windup=26, cooldown=80, range=24, tell='tsss', color='#a9a6a0'), atk('melee', windup=20, cooldown=40, range=4.5, arc=160, tell='SCRAPE'), atk('cone', windup=28, cooldown=100, range=11, angle=60, tell='ASH', color='#8f8b86', effect='slowness:2:2', power=.8)]),
             phase(.6, [atk('melee', windup=20, cooldown=40, range=4.5, arc=160, tell='SCRAPE'), atk('custom', hook='snuff', windup=26, cooldown=110, range=24, tell='tsss', color='#a9a6a0'), atk('push', windup=26, cooldown=100, range=8, radius=7, tell='BACK TO BED')], say='I am perfectly well. Ask anybody. Ask next door.'),
             phase(.35, [atk('blink', windup=26, cooldown=70, range=20, tell='(smoke bends)'), atk('custom', hook='hush', windup=28, cooldown=130, range=14, tell='hush', color='#b7a3cf'), atk('slam', windup=26, cooldown=70, range=6, radius=6, rings=2, tell='DOWN'), atk('melee', windup=18, cooldown=36, range=4.5, arc=160, tell='SCRAPE')], say='It’s ten past four. She’ll be in any minute.')])

import sleeping_kingdom_builds  # noqa: E402,F401
import sleeping_kingdom_people  # noqa: E402,F401
