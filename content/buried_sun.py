"""The Buried Sun: land, blocks, creatures, bosses. Items and recipes come from the plan through tools/bridge.py."""
from wk import *
from rooms import around

SOOT, EMBER, DAY, PALE, PIPE, RIME = '#1e1a1d', '#f26a1b', '#ffc24a', '#e9dfc9', '#4e8c7a', '#a9cfe0'
SLAG, BRASS, COAL, HOT, WOOD, IRON = '#3a3134', '#c89a4a', '#2a2427', '#ff8a2a', '#b9a88a', '#5b5a62'

# The river of light runs through the whole cave at height 99, where no road goes it is a deep bed with light in it.
CROPS = [sc('minecraft:brown_mushroom', .2, 4), sc('farmersdelight:wild_beetroots', .2, 4), sc('farmersdelight:wild_onions', .2, 4)]  # what grows wild here, the same three as in FOOD of design/coins.py
ASH_CROPS = [sc('minecraft:brown_mushroom', .2, 4), sc('farmersdelight:wild_beetroots', .6, 16), sc('farmersdelight:wild_onions', .6, 16)]  # ash holds no plant, they need one of the spots of other earth
W = world('buried_sun', 'The Buried Sun', act=1, subtitle='A huge cave with a small sun for a lamp', tint=EMBER, arrival='city',
    gen=gen('cavern', base=112, amp=9, rough=.7, scale=110, roof=240, roof_amp=18, fluid='sunstream', level=99, stone='slagstone', deep='deepslate', edge=1400),
    sky=sky(day=True, time=6000, fog='#4a2d22', sky='#1e1a1d', light=.22, sun=False, fog_near=130, fog_far=440),
    zones=[
        zone('city', 'Stoke, the Warm City', ring(0, 120), top='ash', under='ash', amp=4, base=112, particles='ash', sound='wind',
             scatter=[sc('ember_rock', .2), sc('light_lily', .3, 2), sc('cinder_grass', .8, 14, on='ash'), sc('waymark', .15), sc('icicle', .4, 2, y='roof'), sc('sootcap', .35, 4), *ASH_CROPS],
             spawns=[sp('soot_hen', 8, (2, 4)), sp('lantern_snail', 5, (1, 2))]),
        zone('slag_fields', 'The Slag Fields', around('mines', 'slag_fields'), top='scorched_slag', under='slagstone', amp=17, base=112, particles='flame', sound='lava',
             scatter=[sc('slag_pool', .3), sc('ember_rock', .2), sc('ember_crystal', .4, 2), sc('slag_heap', .5), sc('ember_spire', .4), sc('steam_vent', .35), sc('basalt_organ', .3), sc('old_cart', .12), sc('sootcap', .5, 5), sc('chain_stump', .12), sc('cinder_grass', .5, 8)],
             spawns=[sp('cinderling', 14, (2, 4)), sp('stoker', 7, 1), sp('bellows_toad', 6, 1), sp('slagback', 9, (1, 3))]),
        zone('ice_edge', 'The Ice Edge', around('kings_stair', 'winter_garden', 'ice_edge'), top='snow_block', under='packed_ice', stone='packed_ice', amp=14, base=115, particles='snow', sound='wind',
             scatter=[sc('quartz_rock', .35), sc('ice_spike', .5, 3), sc('icicle', .9, 5, y='roof'), sc('frozen_cart', .1), sc('buried_house', .12), sc('waymark', .15), sc('snow', .9, 40)],
             spawns=[sp('rime_crab', 14, (1, 3)), sp('dripper', 11, (1, 2))]),
        zone('light_river', 'The Light River', around('light_river'), top='pale_moss', under='ash', amp=7, base=102, particles='white_ash', sound='wind',
             scatter=[sc('light_lily', .8, 3), sc('sunwort_wild', .4, 5), sc('lampwood_sprout', .8, 9), sc('lampwood_tree', .4, 2), *CROPS],
             spawns=[sp('light_ray', 10, (1, 4)), sp('lantern_snail', 5, (1, 2)), sp('soot_hen', 4, (2, 4))]),
        zone('pale_forest', 'The Pale Forest', None, top='pale_moss', under='ash', amp=9, base=112, particles='spore_blossom_air', sound='leaves',
             scatter=[sc('lampwood_tree', 1, 5), sc('lampwood_giant', .35), sc('light_lily', .4, 2), sc('sunwort_wild', .9, 10), sc('lampwood_sprout', .9, 10), sc('lampwood_fallen', .3), sc('sootcap', .3, 4), sc('brown_mushroom', .4, 3), *CROPS],
             spawns=[sp('snuffer', 11, (1, 3)), sp('soot_hen', 7, (2, 4)), sp('lantern_snail', 10, (1, 3))]),
    ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('slagstone', 'Slag Stone', 'stone', [SLAG, '#2e272a', '#4a3f42'])
block('scorched_slag', 'Scorched Slag', 'rust', ['#3d2a26', '#59301f', '#2a2022'])
block('ash', 'Ash', 'gravel', ['#57504f', '#6a6260', '#453f40'], shape='cube', hard=.6)
block('pale_moss', 'Pale Moss', 'moss', ['#b8b48a', '#a19e74', '#cfc9a0'], hard=.6)
block('palestone', 'Pale Stone', 'smooth', [PALE, '#ddd0b4', '#f4ecda'], shape='set')
block('palestone_brick', 'Pale Bricks', 'bricks', [PALE, '#c9bb9d', '#f2ead8'], shape='set')
block('soot_brick', 'Soot Bricks', 'bricks', ['#4a3a3a', SOOT, '#5d4642'], shape='set')
block('embersteel_plate', 'Embersteel Plate', 'plate', ['#6d5550', '#4b3a3a', '#9a6a4c'], shape='set', hard=3)
block('embersteel_grate', 'Embersteel Grate', 'grate', ['#5a4a48', '#3a3033', '#8a6148'], hard=2)
block('riveted_pipe', 'Pipe', 'metal', [PIPE, '#35665a', '#7db3a0'], shape='pillar', hard=2)
block('lampwood_log', 'Pale Log', 'log', ['#d8cdb4', '#b7a988', '#efe6cf'])
block('lampwood_planks', 'Pale Planks', 'planks', ['#d2bd94', '#b59d72', '#e4d3ae'], shape='set')
block('lampwood_leaves', 'Glowing Leaves', 'leaves', ['#f0d27a', '#d9ae4e', '#fbeab0'], light=5)
block('slag_glass', 'Slag Glass', 'glass', ['#8a5a3a', '#c98a4a', '#5a3a30'])
block('warm_window', 'Warm Window', 'glass', ['#ffd27a', '#ffb347', '#7a4a2a'], light=12, glow=True)
block('dead_lantern', 'Empty Lantern', 'lantern', ['#4a4448', '#2e2a2e', '#3a3033'])
block('stoke_lantern', 'Stoke Lantern', 'lantern', [DAY, EMBER, '#4b3a3a'], light=15, glow=True)
block('lamp_shell', 'Sun Shell', 'wax', ['#ffd873', '#ffb63a', '#fff0b8'], hard=-1, light=15, glow=True, drops=None, sound='bone')
block('lamp_vein', 'Sun Vein', 'crystal', ['#ff9a2a', '#ff7a1a', '#ffd873'], hard=-1, light=15, glow=True, drops=None)
block('steam_grate', 'Steam Grate', 'grate', ['#7db3a0', '#35665a', '#cfe8e0'], hard=2)
block('lift_up', 'Lift, Up', 'circuit', [BRASS, '#ffe08a', '#4b3a26'], hard=-1, light=9, glow=True, drops=None, use='buried_sun:lift_up')
block('lift_down', 'Lift, Down', 'circuit', [BRASS, '#a9cfe0', '#4b3a26'], hard=-1, light=9, glow=True, drops=None, use='buried_sun:lift_down')
block('sun_tile', 'Sun Tile', 'tiles', ['#efe3c4', '#d8c79c', '#fff6df'], hard=3)
block('sun_tile_hot', 'Glowing Sun Tile', 'tiles', [EMBER, '#ffb347', '#c03a10'], hard=3, light=10, glow=True, drops='sun_tile')
block('rime_ice', 'Slippery Ice', 'ice', [RIME, '#cfe8f2', '#86b4cc'], slip=.97)
block('embersteel_ore', 'Embersteel Ore', 'ore', [SLAG, '#ff7a2a', '#ffb060'], hard=3, light=4, ore=('raw_embersteel', 20, 150, 5))
block('washing', 'Washing', 'cloth', ['#e8e2d4', '#c4573a', '#5a86a0'], shape='pane', hard=.2, solid=False)
block('washing_red', 'Red Washing', 'cloth', ['#c4573a', '#a8432c', '#e08a6a'], shape='pane', hard=.2, solid=False)
block('washing_blue', 'Blue Washing', 'cloth', ['#5a86a0', '#436a82', '#8ab0c4'], shape='pane', hard=.2, solid=False)
block('sunkeeper_glass', 'Sun Glass', 'glass', ['#fff0b8', '#ffd873', '#fffbe8'], light=14, glow=True, hard=-1, drops=None)
block('sunstream', 'Light River', 'wax', ['#ffcf5a', '#ffb02e', '#fff0a8'], shape='set', hard=-1, light=15, glow=True, slip=1.08, drops=None, sound='crystal')
block('sunfall', 'Falling Light', 'glass', ['#ffe08a', '#ffc24a', '#fff6cf'], hard=-1, light=15, glow=True, solid=False, drops=None, sound='crystal')
block('lamp_core', 'White Heat', 'wax', ['#fff6d0', '#ffe99a', '#ffffff'], hard=-1, light=15, glow=True, drops=None, sound='bone')
block('brass_plate', 'Brass Plate', 'gold', [BRASS, '#a87a3a', '#e8c07a'], shape='set', hard=2)
block('soot_tiles', 'Soot Tiles', 'roof_tiles', ['#3a3238', '#2a2428', '#4e4248'], shape='set')
block('rime_brick', 'Ice Bricks', 'bricks', ['#a9cfe0', '#86b4cc', '#d6edf6'], shape='set', hard=2)
block('rime_glass', 'Blue Glass', 'glass', ['#bfe3f2', '#8fc4de', '#eefaff'], light=6, glow=True)
block('oster_tiles', 'Blue Tiles', 'roof_tiles', ['#2f4f78', '#243d5e', '#4a6f9c'], shape='set')
block('cinder_grass', 'Red Grass', 'plant', ['#7a4a36', '#c4673a', '#4a3430'])
block('sootcap', 'Soot Mushroom', 'flower', ['#3a3236', '#c4573a', '#8a7468'], drops=None)
block('sunwort_wild', 'Sunwort', 'crop', ['#ffcf5a', '#c89a3a', '#8a9a4a'], light=6, drops='sunwort')
block('lampwood_sprout', 'Glowing Sprout', 'plant', ['#f0d27a', '#b8b48a', '#fbeab0'], light=3)
# what stands in the dungeons
block('tipped_cart', 'Tipped-over Cart', 'metal', ['#6d5550', BRASS], shape='prop', hard=-1, drops=None, sound='metal', model=[B((-3, 1, 2), (3, 14, 13), '#6d5550', 'rust'), B((0, 1, 2), (13, 2, 13), '#6d5550', 'rust'), B((0, 13, 2), (13, 2, 13), '#6d5550', 'rust'), B((0, 3, 13), (13, 10, 2), '#5a4a48', 'rust'), B((-5, 2, 0), (2, 5, 5), '#3a3033', 'metal'), B((-5, 9, 0), (2, 5, 5), '#3a3033', 'metal'), B((-5, 2, 12), (2, 5, 5), '#3a3033', 'metal'), B((-5, 9, 12), (2, 5, 5), '#3a3033', 'metal'), B((5, 3, 4), (8, 6, 7), '#8f979c', 'metal'), B((11, 1, 5), (6, 4, 5), '#a8b2b8', 'metal'), B((7, 5, 3.4), (4, 1, 1), BRASS, 'metal')])
block('armor_rack', 'Old Armor Rack', 'planks', ['#6b4a2c', '#8f979c'], shape='prop', hard=-1, drops=None, sound='wood', model=[B((7, 0, 7), (2, 26, 2), '#6b4a2c', 'wood'), B((2, 0, 6), (12, 2, 4), '#5a3c2e', 'wood'), B((1, 17, 7), (14, 2, 2), '#6b4a2c', 'wood'), B((3, 9, 5), (10, 10, 6), '#8f979c', 'metal'), B((5, 11, 4), (6, 5, 1), BRASS, 'metal'), B((0, 14, 5), (3, 5, 6), '#7c848a', 'metal'), B((13, 14, 5), (3, 5, 6), '#7c848a', 'metal'), B((5, 21, 5), (6, 6, 6), '#a8b2b8', 'metal'), B((6, 23, 4.4), (4, 1, 1), SOOT, 'plain')])
block('ice_door', 'Ice Door', 'ice', ['#bfe3f2', '#8fc4de', '#eefaff'], hard=-1, drops=None, light=5, glow=True, sound='glass', use='buried_sun:ice_door')
block('black_ink', 'Spilled Ink', 'wax', ['#1c1b2a', '#2b2a3e', '#12111c'], shape='carpet', hard=.2, solid=False, drops=None, step='effect:slowness:2')

# --- things that do something. Names, texts and recipes are those of the plan -------------------------------------------
item('sun_lantern', 'Sun Lantern', 'lamp', [BRASS, DAY, EMBER], 'Click it.', kind='tool', use='buried_sun:sun_lantern', stack=1)
food('pipe_soup', 'Sunwort Soup', 'bowl', ['#e8b84a', '#5a3a30'], 8, .9)
accessory('burnt_ear_cuff', 'Moth Earring', 'ring', ['#8a5a40', '#c4573a'], effect='buried_sun:cuff', text='Crouch, and enemies near you glow, even through walls.')
accessory('kings_seal', "King's Ring", 'seal', [RIME, BRASS], effect='buried_sun:seal', slot='ring', text='Stand still and nothing pushes you. You take a quarter less.')
accessory('night_bell', "Grandmother's Little Bell", 'bell', [BRASS, DAY], effect='buried_sun:bell', slot='amulet', text='At low health, freezes nearby mobs for 3 seconds. Once a minute.')
import buried_sun_gear  # noqa: E402,F401
import buried_sun_extra  # noqa: E402,F401

recipe('soot_brick', 4, 'slagstone*4', 'coal*1')
recipe('palestone_brick', 4, 'palestone*4')
recipe('lampwood_planks', 4, 'lampwood_log*1')
recipe('embersteel_grate', 4, 'embersteel*1', 'iron_nugget*4')
recipe('riveted_pipe', 4, 'embersteel*1', 'copper_ingot*2')
recipe('steam_grate', 1, 'embersteel_grate*1', 'leather*1')
recipe('stoke_lantern', 2, 'embersteel*1', 'coal*1', 'slag_shard*1')
recipe('warm_window', 4, 'slag_glass*4', 'stoke_lantern*1')
recipe('sun_tile', 4, 'palestone*3', 'sunwort*1')
recipe('brass_plate', 4, 'brass_ring*1', 'copper_ingot*2')
recipe('rime_brick', 4, 'packed_ice*4', 'rime_shard*1')
recipe('rime_glass', 4, 'glass*4', 'rime_shard*1')
recipe('washing', 2, 'white_wool*1', 'string*1')


# --- creatures --------------------------------------------------------------------------------------------------------
def pair(name, x, y, z, boxes, role, parent=None, rot=(0, 0, 0)):
    """The same part left and right. Boxes are written for the right side (x > 0)."""
    flip = [B((-b[0][0] - b[1][0], b[0][1], b[0][2]), *b[1:]) for b in boxes]
    return [P(name + '_r', (x, y, z), [B(*b) for b in boxes], parent, rot, role), P(name + '_l', (-x, y, z), flip, parent, (rot[0], -rot[1], -rot[2]), role)]


def legs4(x, y, z, w, color, pattern='stone', foot=None):
    out = []
    for n, dz in (('front', -z), ('back', z)):
        boxes = [((-w / 2, -y, -w / 2), (w, y, w), color, pattern)] + ([((-w / 2 - 1, -y, -w / 2 - 2), (w + 2, 2, w + 3), foot, 'plain')] if foot else [])
        out += pair(n, x, y, dz, boxes, 'leg')
    return out


mob('cinderling', 'Cinderling', hits=3, hurts='light', speed=1.25, voice='stone', gesture='grab', size=1.0,
    body=[P('body', (0, 7, 0), [B((-5, -2, -5), (10, 9, 10), COAL, 'stone'), B((-5.3, 1, -3), (10.6, 1, 7), EMBER, 'glow', True), B((-3, 2, -5.4), (2, 2, 1), DAY, 'glow', True), B((1, 2, -5.4), (2, 2, 1), DAY, 'glow', True), B((-2, -.5, -5.3), (4, 1, 1), EMBER, 'glow', True)], role='body'),
          P('hair', (0, 14, 0), [B((-3, 0, -3), (6, 4, 6), EMBER, 'glow', True), B((-2, 4, -2), (4, 3, 4), DAY, 'glow', True), B((-1, 7, 0), (2, 2, 2), '#fff0b8', 'glow', True)], 'body', role='sway')]
         + pair('leg', 3, 5, 0, [((-1, -5, -1), (2, 5, 2), '#4a3f42', 'plain')], 'leg') + pair('arm', 5, 10, -1, [((0, -5, -1), (2, 6, 2), '#4a3f42', 'plain')], 'arm', 'body', (-40, 0, 0)),
    attacks=[atk('melee', windup=16, cooldown=50, range=2.2, power=.6, tell='HUG!', color=EMBER)],
    drops=[('coal', 1, 2, .7), ('raw_embersteel', 1, 1, .25)], text='A burning coal that wants to hug you. Do not let it.')

mob('dripper', 'Dripper', hits=3, speed=1.1, voice='bell', gesture='shell', move='climb',
    body=[P('body', (0, 6, 0), [B((-4, 10, -4), (8, 6, 8), '#cfe8f2', 'glass'), B((-3, 3, -3), (6, 7, 6), RIME, 'glass'), B((-2, -2, -2), (4, 5, 4), '#86b4cc', 'glass'), B((-1, -5, -1), (2, 3, 2), '#ffffff', 'plain'), B((-2.5, 11, -4.4), (2, 2, 1), '#123a5a', 'eyes', True), B((.5, 11, -4.4), (2, 2, 1), '#123a5a', 'eyes', True)], role='body')]
         + [p for a, z in (('a', -2), ('b', 0), ('c', 2)) for p in pair('leg_' + a, 4, 18, z, [((0, 0, -.5), (6, 1, 1), '#6a9ab4', 'plain'), ((5, -16, -.5), (1, 17, 1), '#6a9ab4', 'plain')], 'leg', None, (0, z * 14, 0))],
    traits=['ambush', 'climbs', 'weak:fire'], attacks=[atk('leap', windup=18, cooldown=70, range=7, radius=2.5, power=1.1, tell='DRIP', color=RIME)],
    drops=[('rime_shard', 1, 2, .9)], text='Drops from the ceiling. Weak to fire.')

mob('bellows_toad', 'Bellows Toad', hits=5, speed=.7, move='hop', voice='growl', gesture='spit',
    body=[P('body', (0, 8, 2), [B((-10, -7, -8), (20, 13, 18), '#6a4a38', 'skin'), B((-8, 6, -4), (16, 3, 12), '#5a3c2e', 'spots')], role='body'),
          P('belly', (0, 7, -5), [B((-8, -6, -5), (16, 3, 5), '#c49a6a', 'plain'), B((-9, -3, -6), (18, 2, 6), '#7a5a40', 'plain'), B((-8, -1, -5), (16, 3, 5), '#c49a6a', 'plain'), B((-9, 2, -6), (18, 2, 6), '#7a5a40', 'plain')], 'body', role='sway'),
          P('jaw', (0, 12, -4), [B((-9, 0, -8), (18, 5, 10), '#6a4a38', 'skin'), B((-9, 0, -8.4), (18, 1, 1), '#2a1a16', 'plain'), B((-9, 5, -6), (5, 4, 5), '#8a6248', 'skin'), B((4, 5, -6), (5, 4, 5), '#8a6248', 'skin'), B((-8, 6, -6.5), (3, 2, 1), DAY, 'eyes', True), B((5, 6, -6.5), (3, 2, 1), DAY, 'eyes', True), B((-2, 2, -10), (4, 3, 3), BRASS, 'metal')], role='head')]
         + legs4(9, 5, 6, 5, '#5a3c2e', 'skin', '#4a3026'),
    traits=['weak:spit'], attacks=[atk('pull', windup=24, cooldown=90, range=9, radius=9, power=.2, tell='FFFFT', color='#c49a6a'), atk('push', windup=18, cooldown=80, range=5, radius=5, power=1, tell='HONK', color=EMBER)],
    drops=[('leather', 1, 2, .7), ('slime_ball', 0, 2, .3)], text='Pulls you in, then blows you away. Hit it while it pulls.')

mob('stoker', 'Stoker', hits=6, speed=.8, voice='metal', gesture='throw', size=1.25,
    body=[P('body', (0, 12, 0), [B((-8, -4, -7), (16, 18, 14), '#5a4a48', 'rust'), B((-8.5, 0, -7.5), (17, 2, 15), BRASS, 'metal'), B((-8.5, 9, -7.5), (17, 2, 15), BRASS, 'metal'), B((-4, 3, -7.6), (8, 5, 1), EMBER, 'glow', True), B((-3, 3, -8), (1, 5, 1), SOOT, 'plain'), B((0, 3, -8), (1, 5, 1), SOOT, 'plain'), B((3, 3, -8), (1, 5, 1), SOOT, 'plain')], role='body'),
          P('bin', (0, 22, 6), [B((-7, -6, 0), (14, 12, 8), '#3a3033', 'metal'), B((-6, 5, 1), (12, 3, 6), COAL, 'stone'), B((-3, 7, 2), (4, 2, 3), EMBER, 'glow', True)], 'body'),
          P('head', (0, 26, -2), [B((-4, 0, -4), (8, 6, 8), '#4b3a3a', 'metal'), B((-3, 2, -4.4), (6, 2, 1), DAY, 'glow', True), B((-1.5, 6, -1.5), (3, 5, 3), '#3a3033', 'metal')], role='head'),
          P('shovel', (10, 23, 0), [B((-2, -14, -2), (5, 16, 5), '#6d5550', 'metal'), B((-1, -20, -10), (3, 3, 14), '#8a7a6a', 'metal'), B((-5, -21, -20), (11, 2, 11), '#a89a8a', 'metal')], role='arm'),
          P('stub', (-9, 22, 0), [B((-3, -6, -2), (4, 7, 4), '#6d5550', 'metal')], role='arm')] + pair('leg', 4, 8, 0, [((-2, -8, -3), (5, 8, 6), '#3a3033', 'metal')], 'leg'),
    traits=['back_weak'], attacks=[atk('shoot', windup=20, cooldown=55, range=14, look='coal', count=3, spread=18, arc=True, speed=1, tell='COAL!', pose='throw', color=EMBER), atk('melee', windup=20, cooldown=50, range=3.2, arc=140, power=1.2, tell='CLANG', color='#c89a4a')],
    drops=[('coal', 1, 4, .8), ('raw_embersteel', 1, 2, .5)], text='It throws burning coal. Its back is weak.')

mob('snuffer', 'Snuffer', hits=3, speed=1.1, move='fly', voice='bug', gesture='bite', size=1.2,
    body=[P('body', (0, 14, 0), [B((-3, -3, -4), (6, 6, 8), '#8a7a9a', 'fur'), B((-2, -2, 4), (4, 4, 9), '#6a5a7a', 'stripes'), B((-3, 0, -5), (2, 2, 1), '#fff0b8', 'eyes', True), B((1, 0, -5), (2, 2, 1), '#fff0b8', 'eyes', True)], role='body')]
         + pair('feeler', 1, 17, -4, [((0, 0, -6), (1, 1, 6), '#d8cdb4', 'feathers')], 'ear', 'body', (-30, -15, 0))
         + pair('wing', 3, 15, 0, [((0, 0, -9), (15, 1, 13), '#b8a8c4', 'spots'), ((0, 0, 4), (11, 1, 8), '#8a7a9a', 'feathers'), ((7, .3, -5), (4, 1, 4), '#2a2230', 'eyes')], 'wing', 'body'),
    traits=['weak:fire'], attacks=[atk('dark', windup=22, cooldown=160, range=10, ticks=60, power=.2, tell='PFFT', color='#6a5a7a'), atk('melee', windup=15, cooldown=45, range=2.6, power=.8, tell='FLAP')],
    drops=[('moth_dust', 1, 2, .9)], text='A huge moth that puts out lamps. Fire hurts it more.')

mob('rime_crab', 'Rime Crab', hits=5, speed=.9, voice='bug', gesture='grab',
    body=[P('body', (0, 6, 0), [B((-9, -2, -6), (18, 6, 12), '#c4644a', 'plain'), B((-10, 4, -7), (20, 4, 14), RIME, 'glass'), B((-7, 8, -5), (14, 3, 10), '#dff2fa', 'glass'), B((-4, 11, -3), (6, 3, 5), '#ffffff', 'glass'), B((-3, 3, -8), (1, 3, 1), '#c4644a', 'plain'), B((2, 3, -8), (1, 3, 1), '#c4644a', 'plain'), B((-3.5, 6, -8.5), (2, 2, 2), SOOT, 'eyes'), B((1.5, 6, -8.5), (2, 2, 2), SOOT, 'eyes')], role='body')]
         + pair('claw', 9, 6, -5, [((0, -2, -7), (4, 4, 8), '#d86a4a', 'plain'), ((-1, -3, -14), (6, 3, 8), '#e08a6a', 'plain'), ((-1, 1, -13), (6, 3, 7), '#d86a4a', 'plain')], 'arm', None, (0, 20, 0))
         + [p for i, z in enumerate((-3, 1, 5)) for p in pair(f'leg{i}', 9, 6, z, [((0, 0, -.5), (6, 1, 2), '#a8503a', 'plain'), ((5, -6, -.5), (2, 7, 2), '#a8503a', 'plain')], 'leg')],
    traits=['front_armour', 'grows', 'weak:grab'], attacks=[atk('grab', windup=20, cooldown=70, range=2.8, ticks=24, power=.7, tell='PINCH', color=RIME), atk('melee', windup=16, cooldown=40, range=2.8, power=.8, tell='SNIP')],
    drops=[('rime_shard', 1, 2, .9)], text='A crab with a shell of ice. Hit it from behind.')

mob('gimbal', 'Gimbal', hits=5, speed=1.0, move='float', voice='bell', gesture='shell', size=1.1,
    body=[P('core', (0, 14, 0), [B((-3, -3, -3), (6, 6, 6), DAY, 'glow', True), B((-2, 3, -2), (4, 3, 4), EMBER, 'glow', True), B((-2, -1, -3.4), (1, 2, 1), SOOT, 'plain'), B((1, -1, -3.4), (1, 2, 1), SOOT, 'plain')], role='bob')]
         + [P(f'ring{i}', (0, 14, 0), [B((-r, -r, -1), (2 * r, 2, 2), c, 'metal'), B((-r, r - 2, -1), (2 * r, 2, 2), c, 'metal'), B((-r, -r, -1), (2, 2 * r, 2), c, 'metal'), B((r - 2, -r, -1), (2, 2 * r, 2), c, 'metal')], rot=rot, role='spin') for i, (r, c, rot) in enumerate(((7, BRASS, (0, 0, 0)), (10, '#a87a3a', (90, 0, 0)), (13, '#e0b86a', (0, 90, 0))))],
    traits=['guards', 'weak:charge'], attacks=[atk('charge', windup=24, cooldown=80, range=12, speed=1.1, length=11, tell='WHIRR', color=DAY), atk('beam', windup=26, cooldown=140, range=14, length=13, sweep=40, ticks=30, power=.5, tell='TICK', color=EMBER)],
    drops=[('copper_ingot', 1, 3, .7), ('gold_nugget', 0, 3, .4)], text='Hit it when its rings stand still.')

mob('unlit', 'The Unlit', hits=6, speed=.9, voice='paper', gesture='throw', size=1.1,
    body=person('#e8e4d8', '#e8e4d8', '#efe9dc', '#dcd6c6', style='apron') + [P('lamp', (7, 8, -7), [B((-3, -6, -3), (6, 1, 6), '#2f5d8c', 'chalk'), B((-3, 0, -3), (6, 1, 6), '#2f5d8c', 'chalk'), B((-3, -5, -3), (1, 5, 1), '#2f5d8c', 'plain'), B((2, -5, -3), (1, 5, 1), '#2f5d8c', 'plain'), B((-3, -5, 2), (1, 5, 1), '#2f5d8c', 'plain'), B((2, -5, 2), (1, 5, 1), '#2f5d8c', 'plain')], role='sway')],
    traits=['blanks', 'invisible_far'], attacks=[atk('melee', windup=20, cooldown=50, range=2.8, tell='...', color='#2f5d8c'), atk('zone', windup=26, cooldown=130, range=9, radius=3, ticks=60, every=15, look='white_ash', power=.4, color='#efe9dc')],
    drops=[('ink_sac', 1, 2, .8), ('minecraft:paper', 0, 2, .4)], text='A paper guard. Only visible up close.')

mob('slagback', 'Slagback', mood='neutral', hits=9, speed=.45, voice='growl', gesture='shell',
    body=[P('body', (0, 8, 0), [B((-9, -2, -10), (18, 5, 20), '#5a4a42', 'skin'), B((-11, 3, -12), (22, 6, 24), SLAG, 'stone'), B((-9, 9, -9), (18, 5, 18), '#2e272a', 'stone'), B((-5, 14, -5), (10, 3, 10), SLAG, 'stone'), B((-11.3, 5, -8), (22.6, 1, 16), EMBER, 'glow', True)], role='body'),
          P('head', (0, 9, -11), [B((-4, -3, -8), (8, 7, 9), '#6a564c', 'skin'), B((-3, -2, -10), (6, 3, 2), '#5a4a42', 'skin'), B((-4.4, 1, -6), (1, 2, 2), SOOT, 'eyes'), B((3.4, 1, -6), (1, 2, 2), SOOT, 'eyes')], role='head')] + legs4(8, 6, 8, 5, '#5a4a42', 'skin', '#3a302c'),
    traits=['front_armour'], attacks=[atk('slam', windup=30, cooldown=100, range=3, radius=3.5, rings=1, tell='HMPH')], drops=[('slag_shard', 3, 3, 1)],
    text='A big calm turtle. Hit it from behind.')

mob('soot_hen', 'Soot Hen', mood='calm', hits=2, hurts='light', voice='bird', size=.9,
    body=[P('body', (0, 7, 0), [B((-5, -3, -5), (10, 9, 11), COAL, 'feathers'), B((-4, 6, -4), (8, 2, 8), '#3a3236', 'feathers')], role='body'), P('head', (0, 13, -4), [B((-2, 0, -3), (4, 5, 4), '#3a3236', 'feathers'), B((-1, 1, -5), (2, 2, 2), BRASS, 'plain'), B((-.5, 5, -2), (1, 2, 3), '#c4573a', 'plain'), B((-2.3, 3, -2), (1, 1, 1), DAY, 'eyes', True), B((1.3, 3, -2), (1, 1, 1), DAY, 'eyes', True)], role='head')]
         + pair('leg', 2, 4, 0, [((-.5, -4, -.5), (1, 4, 1), BRASS, 'plain'), ((-1.5, -4, -2), (3, 1, 3), BRASS, 'plain')], 'leg') + pair('wing', 5, 10, 0, [((0, -4, -3), (1, 6, 7), SOOT, 'feathers')], 'wing', 'body'),
    drops=[('raw_soot_hen', 2, 3, 1), ('feather', 1, 2, .6), ('coal', 1, 1, .5)], text='It lays coal. Drops Raw Soot Hen.')

mob('lantern_snail', 'Lantern Snail', mood='calm', hits=2, hurts='light', speed=.25, voice='bug', traits=['leaves:glow_lichen'],
    body=[P('body', (0, 0, 0), [B((-3, 0, -9), (6, 3, 18), '#a89a78', 'skin'), B((-2.5, 3, -9), (5, 3, 4), '#a89a78', 'skin')], role='body'), P('shell', (0, 3, 2), [B((-5, 0, -5), (10, 9, 10), BRASS, 'metal'), B((-4, 1, -5.4), (8, 7, 11), DAY, 'glow', True), B((-2, 9, -2), (4, 2, 4), '#4b3a26', 'metal')], role='sway')]
         + pair('eye', 1.5, 6, -8, [((-.5, 0, -.5), (1, 5, 1), '#a89a78', 'skin'), ((-1, 5, -1), (2, 2, 2), SOOT, 'eyes')], 'ear'),
    drops=[('glowstone_dust', 1, 2, .7)], text='A snail with a lamp for a house.')

mob('light_ray', 'Light Ray', mood='calm', hits=4, hurts='light', speed=.9, move='fly', voice='bell', size=2.4,
    body=[P('body', (0, 10, 0), [B((-5, -1, -8), (10, 3, 16), '#ffe08a', 'scales', True), B((-3, 1.5, -6), (6, 1, 11), '#ffb63a', 'spots', True), B((-4, 0, -9), (2, 1, 2), SOOT, 'eyes'), B((2, 0, -9), (2, 1, 2), SOOT, 'eyes'), B((-6, 0, -12), (2, 1, 5), '#fff0b8', 'plain', True), B((4, 0, -12), (2, 1, 5), '#fff0b8', 'plain', True)], role='body'),
          P('tail', (0, 10, 8), [B((-1, 0, 0), (2, 1, 12), '#ffb63a', 'plain', True), B((-.5, 0, 12), (1, 1, 10), HOT, 'plain', True), B((-2, 0, 21), (4, 1, 4), '#fff6d0', 'plain', True)], 'body', role='tail')]
         + pair('wing', 5, 10.5, 0, [((0, -.5, -7), (7, 1.5, 13), '#ffd873', 'spots', True), ((7, -.3, -5), (6, 1, 9), '#ffc24a', 'scales', True), ((13, -.2, -2), (4, .8, 5), '#fff0b8', 'plain', True)], 'wing', 'body'),
    drops=[('glowstone_dust', 1, 3, .7)], text='It swims over the rivers of light.')

mob('lamplighter', 'Lamplighter', hits=6, speed=1.05, voice='wood', gesture='throw', size=1.35, box=(1, 4.2),
    body=[P('body', (0, 34, 0), [B((-4, 0, -2.5), (8, 11, 5), '#4a4a66', 'cloth'), B((-5, -5, -3.5), (10, 6, 7), '#3a3a52', 'cloth'), B((-1, 2, -3), (2, 8, 1), BRASS, 'metal')], role='body'),
          P('head', (0, 45, 0), [B((-3.5, 0, -3.5), (7, 7, 7), '#2a2427', 'plain'), B((-2.5, 3, -4), (2, 2, 1), DAY, 'eyes', True), B((.5, 3, -4), (2, 2, 1), DAY, 'eyes', True), B((-5.5, 6, -5.5), (11, 1, 11), '#1e1a1d', 'cloth'), B((-3, 7, -3), (6, 7, 6), '#1e1a1d', 'cloth')], 'body', role='head'),
          P('pole', (6, 42, 0), [B((-1, -9, -1), (2, 10, 2), '#4a4a66', 'cloth'), B((-.5, -10, -20), (1, 1, 30), WOOD, 'wood'), B((-2, -13, -24), (4, 5, 4), HOT, 'glow', True)], 'body', role='arm'),
          P('hand', (-6, 42, 0), [B((-1, -12, -1), (2, 13, 2), '#4a4a66', 'cloth'), B((-3, -19, -3), (6, 7, 6), DAY, 'glow', True), B((-3.5, -12, -3.5), (7, 1, 7), BRASS, 'metal')], 'body', role='arm')]
         + pair('stilt', 3, 32, 0, [((-1, -32, -1), (2, 33, 2), WOOD, 'wood'), ((-2, -16, -2), (4, 1, 4), '#7a5a40', 'wood')], 'leg'),
    traits=['weak:charge'], attacks=[atk('shoot', windup=22, cooldown=65, range=16, look='stoke_lantern', count=1, arc=True, speed=1, power=1, tell='LIGHTS UP', pose='throw', color=HOT), atk('melee', windup=20, cooldown=50, range=4.4, arc=120, power=1, tell='POKE', color=EMBER)],
    drops=[('coal', 1, 3, .6), ('stoke_lantern', 1, 1, .4)], text='It lights every lamp, and it thinks you are one.')

# --- the three minibosses and the boss. What they drop stands in the plan ------------------------------------------------
miniboss('old_grist', 'The Drill Machine', 'It still works', tip='Dodge its charge in front of a wall. The drill gets stuck. Hit it from behind.', hits=45, speed=.9, voice='metal', gesture='charge', size=1.7, arena=14, box=(3.4, 3.2),
    body=[P('body', (0, 6, 0), [B((-9, 0, -8), (18, 14, 26), '#6d5550', 'rust'), B((-10, 2, -6), (20, 2, 22), BRASS, 'metal'), B((-6, 14, 4), (12, 8, 12), '#4b3a3a', 'metal'), B((-7, 22, 3), (14, 2, 14), '#8a5a40', 'rust'), B((-4, 16, 3.6), (8, 4, 1), DAY, 'glow', True), B((-3, 14, -5), (6, 9, 6), '#3a3033', 'metal'), B((-2, 23, -4), (4, 1, 4), EMBER, 'glow', True)], role='body'),
          P('drill', (0, 13, -9), [B((-8, -8, -4), (16, 16, 5), '#8a7a6a', 'metal'), B((-6, -6, -9), (12, 12, 5), '#a89a8a', 'stripes'), B((-4, -4, -14), (8, 8, 5), '#8a7a6a', 'metal'), B((-2, -2, -19), (4, 4, 5), '#cfc4b4', 'metal'), B((-1, -1, -22), (2, 2, 3), '#ffffff', 'metal')], role='spin')]
         + [p for i, z in enumerate((-4, 5, 14)) for p in pair(f'wheel{i}', 9, 4, z, [((0, -4, -4), (3, 8, 8), '#3a3033', 'metal'), ((3, -1, -1), (1, 2, 2), BRASS, 'metal')], 'spin')],
    traits=['front_armour', 'back_weak', 'stuck_after_charge'], start='STAND CLEAR!', end='Shift... over?',
    encore=[atk('lines', windup=26, cooldown=80, range=20, count=4, length=22, width=3, power=1.2, tell='DOUBLE SHIFT', color=EMBER), atk('slam', windup=28, cooldown=90, range=8, radius=9, rings=2, power=1.1, tell='CAVE-IN', color=HOT)],
    phases=[phase(1, [atk('charge', windup=30, cooldown=70, range=22, speed=1.5, length=20, power=1.3, tell='STAND CLEAR!', color=EMBER), atk('melee', windup=22, cooldown=60, range=4, arc=80, tell='GRIND')]),
            phase(.5, [atk('charge', windup=25, cooldown=50, range=22, speed=1.8, length=22, power=1.3, tell='STAND CLEAR!', color=EMBER), atk('rain', windup=30, cooldown=120, range=16, count=9, radius=9, look='slagstone', power=.9, tell='MIND YOUR HEADS'), atk('melee', windup=20, cooldown=60, range=4, arc=80, tell='GRIND')], say='FASTER!')],
    text='Let it drill into the wall. Then go round the back.')

miniboss('the_index', 'The Walking Bookshelf', 'Quiet, please', tip='Fire deals double damage. Step off the glowing lines before it throws books.', hits=45, speed=.8, voice='wood', gesture='shell', size=1.6, arena=15, box=(2.8, 4.4),
    body=[P('body', (0, 6, 0), [B((-13, 0, -7), (26, 34, 14), '#7a5a40', 'wood'), B((-14, 34, -8), (28, 3, 16), '#5a3c2e', 'wood'), B((-14, -2, -8), (28, 3, 16), '#5a3c2e', 'wood')], role='body')]
         + [P(f'drawer{i}', (x, y, -7), [B((-5.5, 0, -2 - i % 3 * 2), (11, 6, 3 + i % 3 * 2), '#a07a54', 'wood'), B((-1.5, 2, -3 - i % 3 * 2), (3, 2, 1), BRASS, 'metal'), B((-3, 4, -2.3 - i % 3 * 2), (6, 1.5, 1), PALE, 'letters')], 'body', role='bob') for i, (x, y) in enumerate(((-6.5, 9), (6.5, 9), (-6.5, 16), (6.5, 16), (-6.5, 30), (6.5, 30)))]
         + [P('face', (0, 28, -7), [B((-7, -4, -1.5), (5, 5, 2), PALE, 'eyes'), B((2, -4, -1.5), (5, 5, 2), PALE, 'eyes'), B((-6, -9, -1.5), (12, 2, 2), SOOT, 'plain')], 'body')] + legs4(10, 5, 4, 5, '#5a3c2e', 'wood')
         + pair('arm', 14, 30, 0, [((0, -20, -2), (4, 20, 4), '#7a5a40', 'wood'), ((-1, -26, -8), (6, 6, 10), PALE, 'paper')], 'arm'),
    start='QUIET! THIS IS A LIBRARY!', end='Closed.', traits=['weak:fire'],
    encore=[atk('safe', windup=40, cooldown=160, range=20, gaps=3, radius=13, power=1.2, tell='ALPHABETICAL!', color=BRASS), atk('shoot', windup=22, cooldown=90, range=20, look='book', count=5, spread=70, speed=.9, homing=True, power=.7, tell='OVERDUE', color=PALE)],
    phases=[phase(1, [atk('shoot', windup=18, cooldown=50, range=18, look='paper', count=7, spread=50, speed=1.1, power=.6, tell='SEE ALSO', color=PALE), atk('grab', windup=26, cooldown=110, range=4, ticks=40, power=1.1, tell='FILED!', color='#7a5a40'), atk('lines', windup=28, cooldown=90, range=16, count=3, length=16, width=2, power=1, tell='A TO F', color=BRASS)]),
            phase(.45, [atk('lines', windup=26, cooldown=70, range=16, count=5, length=16, width=2, power=1, tell='G TO Z', color=BRASS), atk('shoot', windup=16, cooldown=45, range=18, look='paper', count=11, spread=90, speed=1.2, power=.6, tell='SEE ALSO', color=PALE), atk('slam', windup=28, cooldown=100, range=6, radius=7, rings=2, power=1.1, tell='THUD')], say='YOUR BOOKS ARE LATE!')],
    text='A bookcase as high as a house. It throws books.')

miniboss('king_upstairs', 'The Frozen King', 'He holds the door shut', tip='Hide behind a pillar when the wind howls. Click your Sun Lantern next to him to stun him.', hits=75, speed=.85, voice='ghost', gesture='throw', size=1.5, box=(1.4, 3.2), arena=14,
    body=person('#9fb8c8', '#e8f2f8', '#6a7a90', '#4a5668', style='armour', hair_style='beard')
         + [P('crown', (0, 32, 0), [B((-5, 0, -5), (10, 3, 10), BRASS, 'metal'), B((-5, 3, -5), (2, 3, 2), '#cfe8f2', 'glass'), B((3, 3, -5), (2, 3, 2), '#cfe8f2', 'glass'), B((-1, 3, -5), (2, 5, 2), RIME, 'glass'), B((-5, 3, 3), (2, 4, 2), RIME, 'glass'), B((3, 3, 3), (2, 4, 2), RIME, 'glass'), B((-1, 1, -5.5), (2, 2, 1), HOT, 'glow', True)], 'head'),
            P('shield', (-8, 14, -5), [B((-8, -14, -2), (15, 30, 3), '#7a8aa0', 'metal'), B((-9, -15, -1), (17, 4, 3), RIME, 'glass'), B((-9, 13, -1), (17, 4, 3), '#cfe8f2', 'glass'), B((-3, -2, -3), (5, 6, 1), DAY, 'metal'), B((-7, -20, -1), (3, 6, 2), '#dff2fa', 'glass'), B((2, -18, -1), (3, 5, 2), '#dff2fa', 'glass')], role='sway'),
            P('mantle', (0, 24, 3), [B((-8, -22, 0), (16, 23, 2), '#8a9ab0', 'cloth'), B((-9, 0, -7), (18, 4, 10), '#e8f2f8', 'fur')], role='sway')],
    start='Nobody comes in! Shut the door!', end='So... warm...', traits=['front_armour', 'weak:fire'],
    encore=[atk('rain', windup=30, cooldown=120, range=26, count=14, radius=18, look='packed_ice', power=1, tell='THE FIRST WINTER', color=RIME), atk('summon', windup=30, cooldown=260, range=30, mob='rime_crab', count=1, power=.2, tell='GUARDS')],
    phases=[phase(1, [atk('charge', windup=32, cooldown=80, range=26, speed=1.5, length=24, power=1.3, tell='SHOVE', color=RIME), atk('melee', windup=22, cooldown=45, range=4, arc=130, power=1, tell='BACK', color=RIME), atk('lines', windup=30, cooldown=110, range=20, count=3, length=20, width=2, power=1, tell='FORWARD', say='Guards! Forward!', color='#8a9ab0')]),
            phase(.65, [atk('custom', windup=50, cooldown=130, range=60, hook='buried_sun:draught', power=.7, tell='WHEEEEE', color='#cfe8f2'), atk('shoot', windup=22, cooldown=60, range=26, look='rime_shard', count=5, spread=24, speed=1.5, power=.8, tell='HAAAH', color=RIME), atk('melee', windup=20, cooldown=45, range=4, arc=130, power=1, tell='BACK', color=RIME)], say='The wind comes when I call it!'),
            phase(.25, [atk('custom', windup=44, cooldown=80, range=60, hook='buried_sun:draught', power=.7, tell='WHEEEEE', color='#cfe8f2'), atk('melee', windup=20, cooldown=50, range=4, arc=130, power=1, tell='BACK', color=RIME), atk('charge', windup=32, cooldown=110, range=20, speed=1.5, length=18, power=1.2, tell='SHOVE', color=RIME)], say='COLDER!')],
    text='He froze, and he did not stop.')

boss('sunkeeper', 'The Sunkeeper', 'She keeps all the heat', tip='Stand on the dark rings when the floor glows. Click your Sun Lantern next to her to stun her.', hits=150, speed=.9, voice='ghost', gesture='throw', size=1.7, box=(2, 5.6), arena=34, move='float',
    body=[P('body', (0, 20, 0), [B((-3, -16, -3), (6, 42, 6), '#fff0b8', 'glow', True)] + [B((-w, y, -w), (2 * w, 3, 2 * w), c, 'metal') for y, w, c in ((-18, 9, BRASS), (-13, 8, '#a87a3a'), (-8, 7, BRASS), (-3, 6, '#a87a3a'), (2, 6, BRASS), (7, 7, '#a87a3a'), (12, 8, BRASS), (17, 9, '#e0b86a'))], None, (12, 0, 0), 'body'),
          P('shawl', (0, 40, 0), [B((-11, -3, -7), (22, 5, 14), '#7a5a70', 'cloth'), B((-10, -14, 5), (20, 12, 2), '#7a5a70', 'cloth')], 'body', role='sway'),
          P('head', (0, 43, -6), [B((-5, 0, -5), (10, 10, 10), '#fff8dc', 'glow', True), B((-6, 8, -6), (12, 4, 12), '#e8e2d4', 'cloth'), B((-6, -1, -6), (12, 2, 12), BRASS, 'metal'), B((-6, 0, 3), (12, 9, 3), '#e8e2d4', 'cloth')], role='head'),
          P('halo', (0, 50, 1), [B((-13, -13, 0), (26, 2, 2), DAY, 'metal', True), B((-13, 11, 0), (26, 2, 2), DAY, 'metal', True), B((-13, -13, 0), (2, 26, 2), DAY, 'metal', True), B((11, -13, 0), (2, 26, 2), DAY, 'metal', True)], 'head', role='spin')]
         + pair('arm', 10, 38, 0, [((0, -20, -1.5), (3, 21, 3), '#a87a3a', 'metal'), ((-.5, -14, -2), (4, 2, 4), BRASS, 'metal'), ((0, -26, -2), (3, 6, 4), '#fff0b8', 'glow', True)], 'arm', 'body', (-20, 0, -14)) + pair('low_arm', 8, 30, 0, [((0, -16, -1.5), (2, 17, 3), '#a87a3a', 'metal'), ((0, -21, -2), (2, 5, 4), '#fff0b8', 'glow', True)], 'arm', 'body', (-55, 0, -8))
         + [P('lantern', (14, 14, -10), [B((-1, 0, -1), (2, 10, 2), '#4b3a26', 'metal'), B((-4, -9, -4), (8, 9, 8), DAY, 'glow', True), B((-5, -1, -5), (10, 2, 10), BRASS, 'metal'), B((-5, -10, -5), (10, 2, 10), BRASS, 'metal')], role='sway')],
    start='Who rang that bell? The heat is MINE!', end='Then keep it warm... please.',
    music='boss_buried_sun', encore=[atk('safe', windup=44, cooldown=170, range=60, gaps=4, radius=33, power=1.2, tell='MORNING', color=DAY), atk('shoot', windup=22, cooldown=80, range=30, look='brass_ring', count=6, spread=360, speed=.9, homing=True, power=.6, tell='ALL THE RINGS', color=BRASS)],
    phases=[phase(1, [atk('beam', windup=30, cooldown=80, range=30, length=22, sweep=170, ticks=36, power=1, tell='DUCK!', pose='sweep', color=DAY), atk('custom', windup=30, cooldown=150, range=60, hook='buried_sun:rings', power=.9, tell='WARM FLOOR', color=EMBER), atk('shoot', windup=20, cooldown=60, range=30, look='brass_ring', count=3, spread=30, speed=1.1, homing=True, power=.7, tell='RING', color=BRASS)], say='Mine! All of it!'),
            phase(.6, [atk('custom', windup=26, cooldown=110, range=60, hook='buried_sun:rings', power=1, tell='WARM FLOOR', color=EMBER), atk('lines', windup=28, cooldown=70, range=40, count=5, length=36, width=3, power=1.1, tell='SHUTTERS', color=DAY), atk('cone', windup=28, cooldown=90, range=14, angle=70, power=1.2, tell='DRAW-OFF', color=EMBER)], say='You let the cold in!'),
            phase(.25, [atk('dark', windup=24, cooldown=170, range=60, ticks=70, power=.2, tell='HUSH'), atk('blink', windup=18, cooldown=70, range=40, tell='...'), atk('custom', windup=26, cooldown=100, range=60, hook='buried_sun:rings', power=1, tell='WARM FLOOR', color=EMBER), atk('melee', windup=22, cooldown=40, range=6, arc=200, power=1.1, tell='SHH', color=DAY)], say='Then nobody gets any light!')],
    point=True,
    text='She sits with the small sun and lets nobody near it.')

import buried_sun_builds  # noqa: E402,F401
import buried_sun_people  # noqa: E402,F401
