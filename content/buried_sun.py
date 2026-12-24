from wk import *

SOOT, EMBER, DAY, PALE, PIPE, RIME = '#1e1a1d', '#f26a1b', '#ffc24a', '#e9dfc9', '#4e8c7a', '#a9cfe0'
SLAG, BRASS, COAL, HOT, WOOD, IRON = '#3a3134', '#c89a4a', '#2a2427', '#ff8a2a', '#b9a88a', '#5b5a62'

W = world('buried_sun', 'The Buried Sun', act=1, subtitle='Six hundred and forty people and one lamp',
    gen=gen('cavern', base=112, amp=9, rough=.7, scale=110, roof=240, roof_amp=18, fluid='sunstream', level=99, stone='slagstone', deep='deepslate', edge=1180),
    sky=sky(day=True, time=6000, fog='#4a2d22', sky='#1e1a1d', light=.22, sun=False, fog_near=130, fog_far=440),
    gauge=gauge('heat', 'Heat', 0, 100, 40, colors=(RIME, DAY, EMBER), text=('Freezing', '', 'Boiling')),
    arrival='stoke', tint=EMBER,
    zones=[
        zone('hollow', 'The Hollow', ring(0, 250), top='ash', under='ash', amp=4, base=112, particles='ash', sound='wind',
             scatter=[sc('little_geyser', .25), sc('light_lily', .3, 2), sc('trestle', .1), sc('cinder_grass', .8, 14, on='ash'), sc('slag_heap', .3), sc('steam_vent', .22), sc('icicle', .5, 3, y='roof'), sc('old_cart', .08), sc('sootcap', .35, 4)],
             spawns=[sp('light_ray', 4, (1, 3)), sp('lamplighter', 4, 1), sp('cinderling', 12, (1, 3)), sp('rime_crab', 5, (1, 2)), sp('soot_hen', 8, (2, 4)), sp('slagback', 4, (1, 2)), sp('lantern_snail', 5, (1, 2)), sp('unlit', 2, 1)]),
        zone('glow', 'The Glow', sector(268, 345), top='scorched_slag', under='slagstone', amp=22, base=104, particles='flame', sound='lava',
             scatter=[sc('ember_crystal', .5, 2), sc('little_geyser', .35), sc('slag_heap', .6), sc('ember_spire', .4), sc('steam_vent', .4), sc('basalt_organ', .3), sc('old_cart', .15), sc('sootcap', .5, 5), sc('chain_stump', .15)],
             spawns=[sp('light_ray', 4, (1, 2)), sp('cinderling', 14, (2, 4)), sp('stoker', 7, 1), sp('gimbal', 6, (1, 2)), sp('bellows_toad', 6, 1), sp('slagback', 6, (1, 3)), sp('unlit', 2, 1)]),
        zone('rime', 'The Rime', sector(345, 420), top='snow_block', under='packed_ice', stone='packed_ice', amp=14, base=117, particles='snow', sound='wind',
             scatter=[sc('ice_spike', .5, 3), sc('icicle', .9, 5, y='roof'), sc('ice_spike', .5), sc('rime_mint', .6, 6), sc('frozen_cart', .1), sc('buried_house', .12), sc('waymark', .15), sc('snow', .9, 40)],
             spawns=[sp('rime_crab', 14, (1, 3)), sp('dripper', 9, (1, 2)), sp('snuffer', 6, (1, 2)), sp('unlit', 3, 1), sp('slagback', 2, 1)]),
        zone('lampwood', 'Lampwood', sector(60, 135), top='pale_moss', under='ash', amp=8, base=113, particles='spore_blossom_air', sound='leaves',
             scatter=[sc('light_lily', .6, 3), sc('lampwood_tree', 1, 5), sc('lampwood_giant', .35), sc('sunwort_wild', .8, 9), sc('lampwood_sprout', .9, 10), sc('lampwood_fallen', .3), sc('lamp_shrine', .08), sc('sootcap', .3, 4)],
             spawns=[sp('lamplighter', 6, (1, 2)), sp('light_ray', 5, (1, 3)), sp('snuffer', 9, (1, 3)), sp('bellows_toad', 8, (1, 2)), sp('dripper', 5, 1), sp('lantern_snail', 10, (1, 3)), sp('soot_hen', 5, (1, 3)), sp('unlit', 3, 1)]),
        zone('shells', 'The Shells', sector(135, 230), top='palestone', under='palestone', stone='palestone', amp=24, base=111, particles='white_ash', sound='wind',
             scatter=[sc('light_lily', .4, 2), sc('little_geyser', .2), sc('shell_arch', .3), sc('shell_half', .3), sc('sunwort_wild', .5, 7), sc('shell_shard', .8, 3), sc('steam_vent', .12), sc('waymark', .1)],
             spawns=[sp('light_ray', 6, (1, 4)), sp('lamplighter', 4, 1), sp('gimbal', 9, (1, 2)), sp('bellows_toad', 8, (1, 2)), sp('cinderling', 8, (1, 3)), sp('slagback', 6, (1, 2)), sp('unlit', 3, 1)]),
        zone('slagmoor', 'The Slagmoor', None, top='ash', under='slagstone', amp=13, base=111, particles='ash', sound='wind',
             scatter=[sc('ember_crystal', .35, 2), sc('ember_spire', .3), sc('trestle', .2), sc('slag_heap', .6), sc('basalt_organ', .25), sc('cinder_grass', .7, 10, on='ash'), sc('chain_stump', .15), sc('icicle', .5, 3, y='roof'), sc('old_cart', .1)],
             spawns=[sp('lamplighter', 5, 1), sp('stoker', 9, (1, 2)), sp('cinderling', 10, (1, 3)), sp('gimbal', 6, 1), sp('soot_hen', 5, (1, 3)), sp('slagback', 4, 1), sp('unlit', 3, 1)]),
    ])

# --- blocks -----------------------------------------------------------------------------------------------------------
block('slagstone', 'Slagstone', 'stone', [SLAG, '#2e272a', '#4a3f42'])
block('scorched_slag', 'Scorched Slag', 'rust', ['#3d2a26', '#59301f', '#2a2022'])
block('ash', 'Ash', 'gravel', ['#57504f', '#6a6260', '#453f40'], shape='cube', hard=.6)
block('pale_moss', 'Pale Moss', 'moss', ['#b8b48a', '#a19e74', '#cfc9a0'], hard=.6)
block('palestone', 'Palestone', 'smooth', [PALE, '#ddd0b4', '#f4ecda'], shape='set', text='Smooth, and a little warm. It curves the wrong way for marble.')
block('palestone_brick', 'Palestone Bricks', 'bricks', [PALE, '#c9bb9d', '#f2ead8'], shape='set')
block('soot_brick', 'Soot Bricks', 'bricks', ['#4a3a3a', SOOT, '#5d4642'], shape='set')
block('embersteel_plate', 'Embersteel Plate', 'plate', ['#6d5550', '#4b3a3a', '#9a6a4c'], shape='set', hard=3)
block('embersteel_grate', 'Embersteel Grate', 'grate', ['#5a4a48', '#3a3033', '#8a6148'], hard=2)
block('riveted_pipe', 'Riveted Pipe', 'metal', [PIPE, '#35665a', '#7db3a0'], shape='pillar', hard=2)
block('lampwood_log', 'Lampwood Log', 'log', ['#d8cdb4', '#b7a988', '#efe6cf'])
block('lampwood_planks', 'Lampwood Planks', 'planks', ['#d2bd94', '#b59d72', '#e4d3ae'], shape='set')
block('lampwood_leaves', 'Lampwood Leaves', 'leaves', ['#f0d27a', '#d9ae4e', '#fbeab0'], light=5)
block('slag_glass', 'Slag Glass', 'glass', ['#8a5a3a', '#c98a4a', '#5a3a30'], drops='slag_shard')
block('warm_window', 'Warm Window', 'glass', ['#ffd27a', '#ffb347', '#7a4a2a'], light=12, glow=True)
block('cold_window', 'Cold Window', 'glass', ['#3d4a58', '#2b3440', '#5a6a78'], text='Frost on the inside.')
block('dark_window', 'Dark Window', 'glass', ['#2a2427', '#1e1a1d', '#4a3f42'], text='Somebody has drawn a sun on it with a finger.')
block('dead_lantern', 'Dead Lantern', 'lantern', ['#4a4448', '#2e2a2e', '#3a3033'], text='Out since spring.')
block('stoke_lantern', 'Stoke Lantern', 'lantern', [DAY, EMBER, '#4b3a3a'], light=15, glow=True)
block('lamp_shell', 'Lamp Shell', 'wax', ['#ffd873', '#ffb63a', '#fff0b8'], hard=-1, light=15, glow=True, drops=None, sound='bone', text='Warm as a cheek.')
block('lamp_vein', 'Lamp Vein', 'crystal', ['#ff9a2a', '#ff7a1a', '#ffd873'], hard=-1, light=15, glow=True, drops=None)
block('warm_stone', 'Warm Stone', 'smooth', ['#8a7468', '#6d5a50', '#a58c7c'], use='buried_sun:warm_stone', text='')
block('warm_stone_full', 'Warm Stone, Full', 'ore', ['#b0694a', '#ffb347', '#7a4a3a'], light=12, glow=True, use='buried_sun:warm_stone', drops='warm_stone')
block('heat_socket', 'Heat Socket', 'metal', ['#7a5f36', '#4b3a26', BRASS], hard=4, use='buried_sun:socket')
block('heat_socket_full', 'Heat Socket, Full', 'metal', ['#ffb347', EMBER, '#ffe08a'], hard=4, light=13, glow=True, use='buried_sun:socket', drops='heat_socket')
block('steam_grate', 'Steam Grate', 'grate', ['#7db3a0', '#35665a', '#cfe8e0'], hard=2, text='It pushes. Hold on to your hat.')
block('lift_up', 'Lift Panel, Up', 'circuit', [BRASS, '#ffe08a', '#4b3a26'], hard=-1, light=9, glow=True, drops=None, use='buried_sun:lift_up')
block('lift_down', 'Lift Panel, Down', 'circuit', [BRASS, '#a9cfe0', '#4b3a26'], hard=-1, light=9, glow=True, drops=None, use='buried_sun:lift_down')
block('sun_tile', 'Sun Tile', 'tiles', ['#efe3c4', '#d8c79c', '#fff6df'], hard=3)
block('sun_tile_hot', 'Glowing Sun Tile', 'tiles', [EMBER, '#ffb347', '#c03a10'], hard=3, light=10, glow=True, drops='sun_tile')
block('rime_ice', 'Rime', 'ice', [RIME, '#cfe8f2', '#86b4cc'], slip=.97, step='gauge:-2')
block('embersteel_ore', 'Embersteel Ore', 'ore', [SLAG, '#ff7a2a', '#ffb060'], hard=3, light=4, ore=('raw_embersteel', 20, 150, 9))
block('washing', 'Washing', 'cloth', ['#e8e2d4', '#c4573a', '#5a86a0'], shape='pane', hard=.2, solid=False, text="Somebody's vests.")
block('washing_red', 'Red Washing', 'cloth', ['#c4573a', '#a8432c', '#e08a6a'], shape='pane', hard=.2, solid=False)
block('washing_blue', 'Blue Washing', 'cloth', ['#5a86a0', '#436a82', '#8ab0c4'], shape='pane', hard=.2, solid=False)
block('shift_slate', 'Shift Slate', 'blueprint', ['#2c3438', '#e8e8e0', '#4a565c'], hard=.8, text="WHOSE TURN?\nMonday: us. Tuesday: the Kemps. Wednesday: us again, somehow.")
block('sunkeeper_glass', 'Window Glass', 'glass', ['#fff0b8', '#ffd873', '#fffbe8'], light=14, glow=True, hard=-1, drops=None)
block('foreign_metal', 'Pale Foreign Metal', 'plate', ['#c9ced6', '#a8afba', '#e6eaf0'], hard=-1, drops=None, text='The bolts turn the wrong way.')
# light one can touch
block('sunstream', 'Sunstream', 'wax', ['#ffcf5a', '#ffb02e', '#fff0a8'], shape='set', hard=-1, light=15, glow=True, slip=1.08, drops=None, sound='crystal', text='Light that found a slope. Step on, and lean where you want to go.')
block('sunfall', 'Sunfall', 'glass', ['#ffe08a', '#ffc24a', '#fff6cf'], hard=-1, light=15, glow=True, solid=False, drops=None, sound='crystal')
block('lamp_core', 'White Heat', 'wax', ['#fff6d0', '#ffe99a', '#ffffff'], hard=-1, light=15, glow=True, drops=None, sound='bone')
block('lamp_spot', 'Sunspot', 'ore', ['#b8481a', '#ff8a2a', '#8a2f12'], hard=-1, light=9, glow=True, drops=None, sound='bone', text='A freckle, forty paces wide.')
block('light_down', 'Down of Light', 'quilt', ['#ffeeb4', '#ffdc86', '#fffbe8'], hard=-1, light=13, glow=True, drops=None, sound='wool', text='It rises and falls under your hand.')
block('geyser', 'Geyser', 'grate', ['#ffc24a', '#8a5a3a', '#fff0b8'], hard=2.5, light=9, glow=True, text='It has been holding its breath for this.')
block('brass_plate', 'Brass Plate', 'gold', [BRASS, '#a87a3a', '#e8c07a'], shape='set', hard=2)
block('soot_tiles', 'Soot Tiles', 'roof_tiles', ['#3a3238', '#2a2428', '#4e4248'], shape='set')
block('rime_brick', 'Rime Bricks', 'bricks', ['#a9cfe0', '#86b4cc', '#d6edf6'], shape='set', hard=2, text='Cut from a lake somebody used to swim in.')
block('rime_glass', 'Rime Glass', 'glass', ['#bfe3f2', '#8fc4de', '#eefaff'], light=6, glow=True)
block('oster_tiles', 'Oster Blue Tiles', 'roof_tiles', ['#2f4f78', '#243d5e', '#4a6f9c'], shape='set')
block('main_glass', 'Glass Main', 'glass', ['#ffcf7a', '#e8943a', '#7db3a0'], hard=-1, light=10, glow=True, drops=None, text='Something the length of a street went by.')
block('engine_cup', 'Engine Cup', 'metal', [BRASS, EMBER, '#4b3a26'], hard=-1, light=9, glow=True, drops=None, use='buried_sun:engine')
block('ticket_bell', 'Ticket Bell', 'lantern', [BRASS, '#c4573a', '#fff0b8'], hard=-1, light=10, glow=True, drops=None, use='buried_sun:ticket')
block('match_case', 'Glass Case', 'glass', ['#e8f4f0', '#c89a4a', '#ffffff'], hard=-1, light=8, glow=True, drops=None, use='buried_sun:match_case', text='')
# things with a job in the quests
block('pilot_light', 'Pilot Light', 'grate', ['#4b3a26', EMBER, '#1e1a1d'], hard=-1, drops=None, use='buried_sun:socket')
block('west_line', 'Broken Line', 'rust', [PIPE, '#7a4a2a', '#35665a'], hard=-1, drops=None, use='buried_sun:west_line')
block('mirror_plate', 'Old Mirror', 'glass', ['#dfe8ea', '#b8c8cc', '#ffffff'], hard=-1, drops=None, use='buried_sun:mirror')
block('chamber_gauge', 'Chamber Gauge', 'circuit', ['#c89a4a', '#ffffff', '#4b3a26'], hard=-1, drops=None, use='buried_sun:chamber')
block('proving_target', 'Proving Stand', 'checker', ['#c4573a', '#e9dfc9', '#4b3a3a'], hard=-1, drops=None, use='buried_sun:proof')
block('tap_spindle', 'Seized Spindle', 'gold', ['#c9ced6', '#8a8f9a', '#ffffff'], hard=-1, drops=None, text="DISTRICT FOUR · INTAKE\nNo wrench in Stoke fits it. Somebody has pushed a folded note into the gap.")
block('shut_door', 'The Shut Door', 'planks', ['#8a9aa8', '#6a7a88', '#cfe8f2'], hard=-1, drops=None, text='A draught comes through the keyhole. It smells of outside.')
# plants
block('cinder_grass', 'Cinder Grass', 'plant', ['#7a4a36', '#c4673a', '#4a3430'])
block('sootcap', 'Sootcap', 'flower', ['#3a3236', '#c4573a', '#8a7468'], drops='sootcap_cap')
block('sunwort_wild', 'Sunwort', 'crop', ['#ffcf5a', '#c89a3a', '#8a9a4a'], light=6, drops='sunwort')
block('rime_mint', 'Rime Mint', 'plant', ['#a9e0d8', '#6ab4b0', '#e0f8f4'], drops='rime_mint_leaf')
block('lampwood_sprout', 'Lampwood Sprout', 'plant', ['#f0d27a', '#b8b48a', '#fbeab0'], light=3)
block('shell_shard', 'Shell Shard', 'crystal', [PALE, '#fffaf0', '#cfc0a0'], shape='plant', drops='shell_flake')

# --- items ------------------------------------------------------------------------------------------------------------
item('raw_embersteel', 'Raw Embersteel', 'gem', ['#7a4a3a', '#ff7a2a'], 'Still ticking.')
item('embersteel', 'Embersteel Ingot', 'ingot', ['#b0694a', '#ffb060'], 'Never quite cools down.')
item('embersteel_nugget', 'Embersteel Nugget', 'dust', ['#b0694a', '#ffb060'])
item('solar_core', 'Solar Core', 'egg', [DAY, '#ff8a2a'], 'Heat that sat in a collar until it set hard.')
item('living_flame', 'Living Flame', 'leaf', ['#ffb347', '#ff5a1a'], 'It leans toward whoever is talking.')
item('slag_shard', 'Slag Shard', 'shard', ['#c98a4a', '#5a3a30'])
item('bellows_leather', 'Bellows Leather', 'cloth', ['#7a5a40', '#a07a54'])
item('rime_shard', 'Rime Shard', 'shard', [RIME, '#ffffff'])
item('moth_dust', 'Moth Dust', 'dust', ['#d8cdb4', '#8a7a9a'], 'Put a pinch in a lamp and it sulks.')
item('brass_ring', 'Brass Ring', 'ring', [BRASS, '#ffe08a'])
item('shell_flake', 'Shell Flake', 'shard', [PALE, '#fffaf0'], 'White, curved, warm on the inside.')
item('cog', 'Loose Cog', 'gear', ['#8a7a6a', BRASS])
item('sunwort', 'Sunwort Ear', 'seed', ['#ffcf5a', '#c89a3a'], 'It leaned toward the Lamp until you picked it. Now it leans toward you.')
item('rime_mint_leaf', 'Rime Mint', 'leaf', ['#a9e0d8', '#6ab4b0'])
item('relief_valve', 'Relief Valve', 'tool', [BRASS, PIPE], 'Lets out what would otherwise get out.', kind='tool')
item('heatglass', 'Heatglass', 'compass', [BRASS, EMBER], 'Right-click to Vent, or crouch (Shift) twice, quickly. Needs 50 Heat and costs 40. Hot air bursts out of you.', kind='tool', use='buried_sun:vent', stack=1)
item('cooling_flask', 'Cooling Flask', 'flask', ['#6ab4b0', RIME], 'Right-click for a sip: 25 Heat less. Tastes of toothpaste and regret. Takes a moment to get cold again.', kind='tool', use='buried_sun:flask', stack=1)
item('hot_flask', 'Coal Flask', 'flask', ['#c4573a', DAY], 'Right-click for a sip: 25 Heat more. Takes a moment to get hot again.', kind='tool', use='buried_sun:hot_flask', stack=1)
item('pump_key', 'Pump Key', 'key', ['#8a7a6a', EMBER], 'As long as your forearm. Lodd says it was made that way so nobody would take it home.', kind='key')
item('kings_crown', "The King's Crown", 'ring', ['#cfe8f2', BRASS], 'There is a warm bead where the jewel should be.', kind='curio')
item('stoke_note', "Oda's Note", 'letter', ['#e8e2d4', '#8a7a6a'], 'To whoever has our heat: we have children here. Do you? O. Brenn, Fifth Street.', kind='letter')
item('lift_diagram', 'Lift Diagrams', 'map', ['#8ab0c4', '#2f5d8c'], "Seven sheets. The seventh lift does not go to a street. In the margin, in another hand: 'Night nurse only. Knock.'", kind='letter')
item('heartbeat_charts', 'Heartbeat Charts', 'letter', [PALE, EMBER], "Two hundred and fifty years of one line going up and down. Every sheet is signed by a fitter. On sheet 9,004 somebody has written: 'This is not a boiler, is it?' On sheet 9,005 there is a different fitter.", kind='letter')
item('kings_order', "The King's Order", 'letter', [PALE, '#6a7a88'], "'Put a ring of pipes around it and draw off what it gives. It cannot object. That is the only reason I am able to sign this. H. Oster.' The last page has been torn out.", kind='letter')
item('torn_page', 'The Torn Page', 'letter', [PALE, DAY], "Folded very small, and soft from being unfolded. 'It is asleep, not unlit. By my measure it is nearly ready, in about 250 years. It is coming along nicely. Somebody should be there.'", kind='letter')
item('delivery_book', 'The Delivery Book', 'book', ['#7a3a2a', PALE], "Sent out: 'Daylight, nine mains, one for each.' Nine addresses follow. One is scraped out with great care. Came in: 'Sleep. Good roads. Tides, two a day. Earth for graves.' The last entry is six hundred years old: 'No answer from anybody. Kept the mains warm in case.'", kind='letter')
item('greatsword_blueprint', 'Royal Blueprint', 'map', ['#2f5d8c', '#efe9dc'], 'The forge can now make the Solheart Greatsword. You need 2 Solar Cores, 8 Embersteel and 1 Living Flame.', kind='key')
item('blue_dye', 'Cold Flame Dye', 'bottle', ['#5ab4ff', '#dff4ff'], 'A bottle of cold blue. Wim says Solheart gear would burn hotter with it. Wim says a lot.', kind='curio')
item('sandwiches', 'Eleven Sandwiches', 'bread', ['#e4d3ae', '#8a9a4a'], 'One for each member of the Upstairs Society. There were eleven.', kind='key', stack=1)

food('stokebread', 'Stokebread', 'bread', ['#d9a04a', '#8a5a2a'], 7, .9, [('fire_resistance', 60, 0)], 'Baked on a pipe. You can see which pipe.')
food('sootcap_cap', 'Sootcap', 'root', ['#3a3236', '#c4573a'], 2, .3, lore='Better in soup.')
food('pipe_soup', 'Pipe Soup', 'bowl', ['#c4673a', '#5a3a30'], 8, 1.0, [('regeneration', 8, 0), ('fire_resistance', 20, 0)], 'Hot from the Fourth Street main.')
food('crab_bun', 'Crab Bun', 'bread', ['#e4d3ae', '#d86a4a'], 9, .9, [('resistance', 20, 0)], 'Buttered on both sides, in case.')
food('rime_crab_leg', 'Rime Crab Leg', 'meat', ['#d86a4a', RIME], 4, .5, lore='Pipe cats will do anything for one.')
food('mint_ice', 'Mint Ice', 'cup', ['#a9e0d8', '#ffffff'], 3, .4, [('speed', 40, 0)], 'Sold on First Street, to people who are too warm. There are eleven of them.')
food('soot_egg', 'Soot Egg', 'egg', ['#2a2427', '#6a6260'], 3, .6, lore='It is coal. Boil it for long enough and it is an egg.')

# --- gear -------------------------------------------------------------------------------------------------------------
family('solheart', 'Solheart', 'ember', [EMBER, DAY, '#4b3a3a'], metal='embersteel', boss='solar_core', puzzle='living_flame',
       text='Hits gather heat. When it is full, it lets go of all of it at once.',
       sword='Solheart Sword', bow='Solheart Bow', staff='Solheart Staff', daggers='Solheart Daggers', hammer='Solheart Hammer', catalyst='Solheart Catalyst', greatsword='Solheart Greatsword')
armour('stoke', 'Stoke', ['#8a5a40', BRASS, '#3a3033'], heavy='Pressure Plate', medium="Fitter's Leathers", light="Listener's Wraps", effect='buried_sun:relief',
       text='The first time a fight would boil or freeze you, you Vent for free. Then it needs a minute.')
accessory('burnt_ear_cuff', 'Burnt Ear Cuff', 'ring', ['#8a5a40', '#c4573a'], effect='buried_sun:cuff', text='Crouch, and enemies near you glow, even through walls.')
accessory('kings_seal', "King's Seal", 'seal', [RIME, BRASS], effect='buried_sun:seal', slot='ring', text='Stand still and nothing pushes you. You take a quarter less.')
accessory('night_bell', 'Night Bell', 'bell', [BRASS, DAY], effect='buried_sun:bell', slot='amulet', text='Once a minute, when you are nearly down, everything near you falls quiet for three seconds.')
accessory('hannes_coat', "Hanne's Coat", 'cloth', ['#7a3a2a', BRASS], effect='buried_sun:coat', text="Twenty-four buttons, no two alike. Your heat never falls below 25, and frost lets go of you sooner.")

recipe('embersteel', 1, 'raw_embersteel', at='cook')
recipe('embersteel', 1, 'embersteel_nugget*9')
recipe('embersteel_nugget', 9, 'embersteel')
recipe('relief_valve', 1, 'embersteel*3', 'slag_shard*1')
recipe('warm_stone', 2, 'slagstone*4', 'embersteel*1')
recipe('heat_socket', 1, 'embersteel*2', 'brass_ring*1')
recipe('cooling_flask', 1, 'rime_mint_leaf*2', 'rime_shard*2', 'slag_shard*1')
recipe('hot_flask', 1, 'sootcap_cap*2', 'embersteel_nugget*2', 'slag_shard*1')
recipe('stoke_lantern', 2, 'embersteel_nugget*2', 'coal*1', 'slag_shard*1')
recipe('soot_brick', 4, 'slagstone*4', 'coal*1')
recipe('palestone_brick', 4, 'palestone*4')
recipe('lampwood_planks', 4, 'lampwood_log*1')
recipe('embersteel_plate', 4, 'embersteel*1', 'iron_ingot*2')
recipe('embersteel_grate', 4, 'embersteel*1', 'iron_nugget*4')
recipe('riveted_pipe', 4, 'embersteel*1', 'copper_ingot*2')
recipe('steam_grate', 1, 'embersteel_grate*1', 'bellows_leather*1')
recipe('warm_window', 4, 'slag_glass*4', 'stoke_lantern*1')
recipe('slag_glass', 4, 'slag_shard*4')
recipe('sun_tile', 4, 'palestone*3', 'sunwort*1')
recipe('washing', 2, 'white_wool*1', 'string*1')
recipe('stokebread', 1, 'sunwort*3')
recipe('pipe_soup', 1, 'sootcap_cap*2', 'sunwort*1', 'bowl*1')
recipe('crab_bun', 1, 'rime_crab_leg*1', 'sunwort*2')
recipe('mint_ice', 1, 'rime_mint_leaf*2', 'rime_shard*1')
recipe('burnt_ear_cuff', 1, 'brass_ring*3', 'moth_dust*4', at='forge')

loot('sun', [('solar_core', 1, 1, 1), ('embersteel', 3, 6, 1), ('living_flame', 1, 1, .4), ('stokebread', 2, 4, .8)])
loot('homes', [('stokebread', 1, 2, .5), ('coal', 2, 6, .6), ('sootcap_cap', 1, 3, .4), ('embersteel_nugget', 1, 4, .4), ('washing', 1, 2, .3), ('string', 1, 3, .3)])
loot('works', [('embersteel_nugget', 3, 8, .8), ('cog', 1, 3, .5), ('raw_embersteel', 1, 3, .5), ('warm_stone', 1, 1, .3), ('riveted_pipe', 2, 6, .4)])
loot('mines', [('raw_embersteel', 2, 6, .9), ('coal', 3, 9, .7), ('slag_shard', 1, 3, .5), ('warm_stone', 1, 2, .3), ('hot_flask', 1, 1, .12), ('pipe_soup', 1, 2, .3)])
loot('archive', [('moth_dust', 1, 3, .6), ('embersteel', 1, 3, .6), ('book', 1, 3, .5), ('brass_ring', 1, 2, .5), ('burnt_ear_cuff', 1, 1, .1)])
loot('temple', [('embersteel', 2, 4, .9), ('sun_tile', 2, 6, .5), ('living_flame', 1, 1, .15), ('stokebread', 1, 3, .5), ('sunwort', 2, 6, .5)])
loot('cold', [('rime_shard', 2, 5, .8), ('rime_mint_leaf', 1, 4, .6), ('hot_flask', 1, 1, .25), ('embersteel', 1, 2, .4), ('crab_bun', 1, 2, .3)])
loot('royal', [('embersteel', 3, 6, 1), ('hot_flask', 1, 1, .6), ('kings_seal', 1, 1, .15)])
# The only chest with the blueprint, since a second one would do nothing.
loot('armoury', [('greatsword_blueprint', 1, 1, 1), ('embersteel', 3, 6, 1), ('hot_flask', 1, 1, .6), ('kings_seal', 1, 1, .15)])
loot('furnace', [('embersteel', 1, 3, .8), ('warm_stone', 1, 2, .8), ('slag_shard', 1, 4, .6), ('cooling_flask', 1, 1, .3)])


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
    attacks=[atk('melee', windup=16, cooldown=50, range=2.2, power=.6, tell='HUG!', gauge=15, color=EMBER)],
    drops=[('coal', 1, 2, .7), ('embersteel_nugget', 0, 2, .4)], text='A coal that got lonely. It only wants a hug. The hug is the problem.')

mob('dripper', 'Dripper', hits=3, speed=1.1, voice='bell', gesture='shell', move='climb',
    body=[P('body', (0, 6, 0), [B((-4, 10, -4), (8, 6, 8), '#cfe8f2', 'glass'), B((-3, 3, -3), (6, 7, 6), RIME, 'glass'), B((-2, -2, -2), (4, 5, 4), '#86b4cc', 'glass'), B((-1, -5, -1), (2, 3, 2), '#ffffff', 'plain'), B((-2.5, 11, -4.4), (2, 2, 1), '#123a5a', 'eyes', True), B((.5, 11, -4.4), (2, 2, 1), '#123a5a', 'eyes', True)], role='body')]
         + [p for a, z in (('a', -2), ('b', 0), ('c', 2)) for p in pair('leg_' + a, 4, 18, z, [((0, 0, -.5), (6, 1, 1), '#6a9ab4', 'plain'), ((5, -16, -.5), (1, 17, 1), '#6a9ab4', 'plain')], 'leg', None, (0, z * 14, 0))],
    traits=['ambush', 'climbs', 'weak:fire'], attacks=[atk('leap', windup=18, cooldown=70, range=7, radius=2.5, power=1.1, tell='DRIP', gauge=-10, color=RIME)],
    drops=[('rime_shard', 1, 2, .8)], text='The icicle that does not drip.')

mob('bellows_toad', 'Bellows Toad', hits=5, speed=.7, move='hop', voice='growl', gesture='spit',
    body=[P('body', (0, 8, 2), [B((-10, -7, -8), (20, 13, 18), '#6a4a38', 'skin'), B((-8, 6, -4), (16, 3, 12), '#5a3c2e', 'spots')], role='body'),
          P('belly', (0, 7, -5), [B((-8, -6, -5), (16, 3, 5), '#c49a6a', 'plain'), B((-9, -3, -6), (18, 2, 6), '#7a5a40', 'plain'), B((-8, -1, -5), (16, 3, 5), '#c49a6a', 'plain'), B((-9, 2, -6), (18, 2, 6), '#7a5a40', 'plain')], 'body', role='sway'),
          P('jaw', (0, 12, -4), [B((-9, 0, -8), (18, 5, 10), '#6a4a38', 'skin'), B((-9, 0, -8.4), (18, 1, 1), '#2a1a16', 'plain'), B((-9, 5, -6), (5, 4, 5), '#8a6248', 'skin'), B((4, 5, -6), (5, 4, 5), '#8a6248', 'skin'), B((-8, 6, -6.5), (3, 2, 1), DAY, 'eyes', True), B((5, 6, -6.5), (3, 2, 1), DAY, 'eyes', True), B((-2, 2, -10), (4, 3, 3), BRASS, 'metal')], role='head')]
         + legs4(9, 5, 6, 5, '#5a3c2e', 'skin', '#4a3026'),
    traits=['weak:spit'], attacks=[atk('pull', windup=24, cooldown=90, range=9, radius=9, power=.2, tell='FFFFT', color='#c49a6a'), atk('push', windup=18, cooldown=80, range=5, radius=5, power=1, tell='HONK', gauge=8, color=EMBER)],
    drops=[('bellows_leather', 1, 2, .8), ('slime_ball', 0, 2, .3)], text='First it breathes in. That is your chance. Then it breathes out.')

mob('stoker', 'Stoker', hits=6, speed=.8, voice='metal', gesture='throw', size=1.25,
    body=[P('body', (0, 12, 0), [B((-8, -4, -7), (16, 18, 14), '#5a4a48', 'rust'), B((-8.5, 0, -7.5), (17, 2, 15), BRASS, 'metal'), B((-8.5, 9, -7.5), (17, 2, 15), BRASS, 'metal'), B((-4, 3, -7.6), (8, 5, 1), EMBER, 'glow', True), B((-3, 3, -8), (1, 5, 1), SOOT, 'plain'), B((0, 3, -8), (1, 5, 1), SOOT, 'plain'), B((3, 3, -8), (1, 5, 1), SOOT, 'plain')], role='body'),
          P('bin', (0, 22, 6), [B((-7, -6, 0), (14, 12, 8), '#3a3033', 'metal'), B((-6, 5, 1), (12, 3, 6), COAL, 'stone'), B((-3, 7, 2), (4, 2, 3), EMBER, 'glow', True)], 'body'),
          P('head', (0, 26, -2), [B((-4, 0, -4), (8, 6, 8), '#4b3a3a', 'metal'), B((-3, 2, -4.4), (6, 2, 1), DAY, 'glow', True), B((-1.5, 6, -1.5), (3, 5, 3), '#3a3033', 'metal')], role='head'),
          P('shovel', (10, 23, 0), [B((-2, -14, -2), (5, 16, 5), '#6d5550', 'metal'), B((-1, -20, -10), (3, 3, 14), '#8a7a6a', 'metal'), B((-5, -21, -20), (11, 2, 11), '#a89a8a', 'metal')], role='arm'),
          P('stub', (-9, 22, 0), [B((-3, -6, -2), (4, 7, 4), '#6d5550', 'metal')], role='arm')] + pair('leg', 4, 8, 0, [((-2, -8, -3), (5, 8, 6), '#3a3033', 'metal')], 'leg'),
    traits=['back_weak'], attacks=[atk('shoot', windup=20, cooldown=55, range=14, look='coal', count=3, spread=18, arc=True, speed=1, tell='COAL!', gauge=6, pose='throw', color=EMBER), atk('melee', windup=20, cooldown=50, range=3.2, arc=140, power=1.2, tell='CLANG', color='#c89a4a')],
    drops=[('cog', 1, 2, .7), ('embersteel_nugget', 1, 4, .8), ('coal', 1, 4, .8)], text='It shovels. It has not been told where. The bin on its back is not armoured.')

mob('snuffer', 'Snuffer', hits=3, speed=1.1, move='fly', voice='bug', gesture='bite', size=1.2,
    body=[P('body', (0, 14, 0), [B((-3, -3, -4), (6, 6, 8), '#8a7a9a', 'fur'), B((-2, -2, 4), (4, 4, 9), '#6a5a7a', 'stripes'), B((-3, 0, -5), (2, 2, 1), '#fff0b8', 'eyes', True), B((1, 0, -5), (2, 2, 1), '#fff0b8', 'eyes', True)], role='body')]
         + pair('feeler', 1, 17, -4, [((0, 0, -6), (1, 1, 6), '#d8cdb4', 'feathers')], 'ear', 'body', (-30, -15, 0))
         + pair('wing', 3, 15, 0, [((0, 0, -9), (15, 1, 13), '#b8a8c4', 'spots'), ((0, 0, 4), (11, 1, 8), '#8a7a9a', 'feathers'), ((7, .3, -5), (4, 1, 4), '#2a2230', 'eyes')], 'wing', 'body'),
    traits=['weak:fire'], attacks=[atk('dark', windup=22, cooldown=160, range=10, ticks=60, power=.2, tell='PFFT', color='#6a5a7a'), atk('melee', windup=15, cooldown=45, range=2.6, power=.8, gauge=-8, tell='FLAP')],
    drops=[('moth_dust', 1, 2, .8)], text='It drinks light. Vent near it and it cannot help itself.')

mob('rime_crab', 'Rime Crab', hits=5, speed=.9, voice='bug', gesture='grab',
    body=[P('body', (0, 6, 0), [B((-9, -2, -6), (18, 6, 12), '#c4644a', 'plain'), B((-10, 4, -7), (20, 4, 14), RIME, 'glass'), B((-7, 8, -5), (14, 3, 10), '#dff2fa', 'glass'), B((-4, 11, -3), (6, 3, 5), '#ffffff', 'glass'), B((-3, 3, -8), (1, 3, 1), '#c4644a', 'plain'), B((2, 3, -8), (1, 3, 1), '#c4644a', 'plain'), B((-3.5, 6, -8.5), (2, 2, 2), SOOT, 'eyes'), B((1.5, 6, -8.5), (2, 2, 2), SOOT, 'eyes')], role='body')]
         + pair('claw', 9, 6, -5, [((0, -2, -7), (4, 4, 8), '#d86a4a', 'plain'), ((-1, -3, -14), (6, 3, 8), '#e08a6a', 'plain'), ((-1, 1, -13), (6, 3, 7), '#d86a4a', 'plain')], 'arm', None, (0, 20, 0))
         + [p for i, z in enumerate((-3, 1, 5)) for p in pair(f'leg{i}', 9, 6, z, [((0, 0, -.5), (6, 1, 2), '#a8503a', 'plain'), ((5, -6, -.5), (2, 7, 2), '#a8503a', 'plain')], 'leg')],
    traits=['front_armour', 'grows', 'weak:grab'], attacks=[atk('grab', windup=20, cooldown=70, range=2.8, ticks=24, power=.7, gauge=-10, tell='PINCH', color=RIME), atk('melee', windup=16, cooldown=40, range=2.8, power=.8, gauge=-5, tell='SNIP')],
    drops=[('rime_shard', 1, 2, .6), ('rime_crab_leg', 1, 2, .7)], text='It carries its ice like a tray and is proud of it. Greedy ones fall over.')

mob('gimbal', 'Gimbal', hits=5, speed=1.0, move='float', voice='bell', gesture='shell', size=1.1,
    body=[P('core', (0, 14, 0), [B((-3, -3, -3), (6, 6, 6), DAY, 'glow', True), B((-2, 3, -2), (4, 3, 4), EMBER, 'glow', True), B((-2, -1, -3.4), (1, 2, 1), SOOT, 'plain'), B((1, -1, -3.4), (1, 2, 1), SOOT, 'plain')], role='bob')]
         + [P(f'ring{i}', (0, 14, 0), [B((-r, -r, -1), (2 * r, 2, 2), c, 'metal'), B((-r, r - 2, -1), (2 * r, 2, 2), c, 'metal'), B((-r, -r, -1), (2, 2 * r, 2), c, 'metal'), B((r - 2, -r, -1), (2, 2 * r, 2), c, 'metal')], rot=rot, role='spin') for i, (r, c, rot) in enumerate(((7, BRASS, (0, 0, 0)), (10, '#a87a3a', (90, 0, 0)), (13, '#e0b86a', (0, 90, 0))))],
    traits=['guards', 'weak:charge'], attacks=[atk('charge', windup=24, cooldown=80, range=12, speed=1.1, length=11, tell='WHIRR', gauge=8, color=DAY), atk('beam', windup=26, cooldown=140, range=14, length=13, sweep=40, ticks=30, power=.5, gauge=4, tell='TICK', color=EMBER)],
    drops=[('brass_ring', 1, 2, .8), ('embersteel_nugget', 0, 2, .4)], text='Three rings around a flame. When it stops guarding they all line up.')

mob('unlit', 'The Unlit', hits=6, speed=.9, voice='paper', gesture='throw', size=1.1,
    body=person('#e8e4d8', '#e8e4d8', '#efe9dc', '#dcd6c6', style='apron') + [P('lamp', (7, 8, -7), [B((-3, -6, -3), (6, 1, 6), '#2f5d8c', 'chalk'), B((-3, 0, -3), (6, 1, 6), '#2f5d8c', 'chalk'), B((-3, -5, -3), (1, 5, 1), '#2f5d8c', 'plain'), B((2, -5, -3), (1, 5, 1), '#2f5d8c', 'plain'), B((-3, -5, 2), (1, 5, 1), '#2f5d8c', 'plain'), B((2, -5, 2), (1, 5, 1), '#2f5d8c', 'plain')], role='sway')],
    traits=['blanks', 'invisible_far'], attacks=[atk('melee', windup=20, cooldown=50, range=2.8, tell='...', gauge=-12, color='#2f5d8c'), atk('zone', windup=26, cooldown=130, range=9, radius=3, ticks=60, every=15, look='white_ash', power=.4, gauge=-6, color='#efe9dc')],
    drops=[('ink_sac', 1, 2, .8), ('minecraft:paper', 0, 2, .4)], text='A drawing of a furnace keeper, holding up a lamp nobody drew the light for. Your gauge goes blank beside it.')

mob('slagback', 'Slagback', mood='neutral', hits=9, speed=.45, voice='growl', gesture='shell',
    body=[P('body', (0, 8, 0), [B((-9, -2, -10), (18, 5, 20), '#5a4a42', 'skin'), B((-11, 3, -12), (22, 6, 24), SLAG, 'stone'), B((-9, 9, -9), (18, 5, 18), '#2e272a', 'stone'), B((-5, 14, -5), (10, 3, 10), SLAG, 'stone'), B((-11.3, 5, -8), (22.6, 1, 16), EMBER, 'glow', True)], role='body'),
          P('head', (0, 9, -11), [B((-4, -3, -8), (8, 7, 9), '#6a564c', 'skin'), B((-3, -2, -10), (6, 3, 2), '#5a4a42', 'skin'), B((-4.4, 1, -6), (1, 2, 2), SOOT, 'eyes'), B((3.4, 1, -6), (1, 2, 2), SOOT, 'eyes')], role='head')] + legs4(8, 6, 8, 5, '#5a4a42', 'skin', '#3a302c'),
    traits=['front_armour'], attacks=[atk('slam', windup=30, cooldown=100, range=3, radius=3.5, rings=1, tell='HMPH', gauge=8)], drops=[('slag_shard', 1, 3, .8), ('coal', 1, 3, .5)],
    text='Sits on anything warm that beats and will not get up again.')
mob('pipe_cat', 'Pipe Cat', mood='shy', hits=2, hurts='light', speed=1.2, voice='squeak', body=quad('#8a7a72', '#d8b8a8', length=12, height=6, leg=5, head='cat', tail='long', pattern='fur'), size=.8, text='Bald underneath from lying on pipes. Warm. Judges you.')
mob('soot_hen', 'Soot Hen', mood='calm', hits=2, hurts='light', voice='bird', size=.9,
    body=[P('body', (0, 7, 0), [B((-5, -3, -5), (10, 9, 11), COAL, 'feathers'), B((-4, 6, -4), (8, 2, 8), '#3a3236', 'feathers')], role='body'), P('head', (0, 13, -4), [B((-2, 0, -3), (4, 5, 4), '#3a3236', 'feathers'), B((-1, 1, -5), (2, 2, 2), BRASS, 'plain'), B((-.5, 5, -2), (1, 2, 3), '#c4573a', 'plain'), B((-2.3, 3, -2), (1, 1, 1), DAY, 'eyes', True), B((1.3, 3, -2), (1, 1, 1), DAY, 'eyes', True)], role='head')]
         + pair('leg', 2, 4, 0, [((-.5, -4, -.5), (1, 4, 1), BRASS, 'plain'), ((-1.5, -4, -2), (3, 1, 3), BRASS, 'plain')], 'leg') + pair('wing', 5, 10, 0, [((0, -4, -3), (1, 6, 7), SOOT, 'feathers')], 'wing', 'body'),
    drops=[('soot_egg', 1, 1, .5), ('feather', 1, 2, .6), ('coal', 0, 1, .5)], text='Lays coal. Cross about it.')
mob('lantern_snail', 'Lantern Snail', mood='calm', hits=2, hurts='light', speed=.25, voice='bug', traits=['leaves:glow_lichen'],
    body=[P('body', (0, 0, 0), [B((-3, 0, -9), (6, 3, 18), '#a89a78', 'skin'), B((-2.5, 3, -9), (5, 3, 4), '#a89a78', 'skin')], role='body'), P('shell', (0, 3, 2), [B((-5, 0, -5), (10, 9, 10), BRASS, 'metal'), B((-4, 1, -5.4), (8, 7, 11), DAY, 'glow', True), B((-2, 9, -2), (4, 2, 4), '#4b3a26', 'metal')], role='sway')]
         + pair('eye', 1.5, 6, -8, [((-.5, 0, -.5), (1, 5, 1), '#a89a78', 'skin'), ((-1, 5, -1), (2, 2, 2), SOOT, 'eyes')], 'ear'),
    drops=[('glowstone_dust', 1, 2, .7)], text='Miners follow it out. It has never once been in a hurry about that.')
mob('hatchling', 'Hatchling', mood='calm', hits=40, hurts='light', speed=.8, move='fly', voice='bird', size=1.6,
    body=[P('body', (0, 20, 0), [B((-5, -4, -6), (10, 9, 13), '#ffd873', 'feathers', True), B((-4, -2, 7), (8, 3, 5), '#fff0b8', 'feathers', True)], role='body'),
          P('neck', (0, 24, -5), [B((-2, 0, -2), (4, 9, 4), '#ffe08a', 'feathers', True)], 'body', (15, 0, 0)), P('head', (0, 33, -7), [B((-4, 0, -5), (8, 7, 8), '#fff0b8', 'feathers', True), B((-1.5, 1, -8), (3, 2, 3), HOT, 'plain', True), B((-4.3, 3, -3), (1, 2, 2), SOOT, 'eyes'), B((3.3, 3, -3), (1, 2, 2), SOOT, 'eyes'), B((-1, 7, -2), (2, 4, 2), EMBER, 'glow', True)], role='head')]
         + pair('wing', 5, 23, 0, [((0, -1, -5), (2, 5, 11), '#ffb63a', 'feathers', True), ((2, -1, -4), (7, 3, 8), '#ffd873', 'feathers', True)], 'wing', 'body') + pair('leg', 3, 16, 1, [((-1, -8, -1), (2, 8, 2), HOT, 'plain', True), ((-1, -16, 0), (2, 9, 2), HOT, 'plain', True), ((-3, -16, -4), (6, 2, 7), EMBER, 'plain', True)], 'leg'),
    text='All legs. Steps around things with great care.')

BEHEMOTH = ([P('body', (0, 14, 0), [B((-22, -4, -25), (44, 8, 50), '#5a4238', 'skin'), B((-25, 3, -28), (50, 10, 56), SLAG, 'stone'), B((-21, 13, -23), (42, 8, 46), '#2e272a', 'stone'), B((-15, 21, -16), (30, 6, 32), SLAG, 'stone'),
             B((-25.5, 6, -22), (51, 1.5, 44), EMBER, 'glow', True), B((-21.5, 15, -18), (43, 1.5, 36), HOT, 'glow', True), B((-10, 10, -28.5), (3, 9, 1), EMBER, 'glow', True), B((7, 8, -28.5), (3, 7, 1), EMBER, 'glow', True)], role='body')]
         + [P(f'chimney{i}', (x, y, z), [B((-4, 0, -4), (8, h, 8), '#3a3033', 'stone'), B((-5, h - 3, -5), (10, 3, 10), '#5a4644', 'stone'), B((-3, h - 1, -3), (6, 1.5, 6), HOT, 'glow', True)], 'body', rot) for i, (x, y, z, h, rot) in enumerate(((0, 39, -8, 13, (0, 0, 0)), (-9, 38, 4, 10, (0, 0, 12)), (9, 38, 4, 11, (0, 0, -12)), (0, 38, 12, 9, (14, 0, 0)), (-16, 33, -8, 8, (0, 0, 22)), (16, 33, -8, 8, (0, 0, -22))))]
         + [P('head', (0, 16, -26), [B((-7, -7, -8), (14, 12, 10), '#5a4238', 'skin'), B((-10, -5, -24), (20, 14, 18), '#6d5044', 'skin'), B((-11, 7, -22), (22, 4, 16), SLAG, 'stone'), B((-4, -3, -28), (8, 7, 5), '#3a3033', 'stone'), B((-10.4, 3, -19), (1, 3, 5), DAY, 'glow', True), B((9.4, 3, -19), (1, 3, 5), DAY, 'glow', True), B((-8, -6, -23), (16, 2, 16), HOT, 'glow', True)], role='head'),
            P('jaw', (0, 10, -32), [B((-9, -5, -16), (18, 4, 17), '#5a4238', 'skin'), B((-7, -1, -16), (2, 3, 2), PALE, 'bone'), B((5, -1, -16), (2, 3, 2), PALE, 'bone'), B((-7, -1.2, -14), (14, 1, 13), EMBER, 'glow', True)], 'head', role='jaw'),
            P('tail', (0, 12, 26), [B((-4, -3, 0), (8, 6, 12), '#5a4238', 'skin'), B((-2, -2, 12), (4, 4, 8), SLAG, 'stone')], role='tail')] + legs4(19, 12, 18, 13, '#5a4238', 'skin', '#3a302c'))
mob('hot_pursuit', 'The Molten Behemoth', mood='calm', hits=90, hurts='heavy', speed=1, voice='growl', gesture='charge', size=4.3, box=(4, 8), body=BEHEMOTH, text='It was asleep. Then somebody started the engine.')
mob('light_ray', 'Light Ray', mood='calm', hits=4, hurts='light', speed=.9, move='fly', voice='bell', size=2.4,
    body=[P('body', (0, 10, 0), [B((-5, -1, -8), (10, 3, 16), '#ffe08a', 'scales', True), B((-3, 1.5, -6), (6, 1, 11), '#ffb63a', 'spots', True), B((-4, 0, -9), (2, 1, 2), SOOT, 'eyes'), B((2, 0, -9), (2, 1, 2), SOOT, 'eyes'), B((-6, 0, -12), (2, 1, 5), '#fff0b8', 'plain', True), B((4, 0, -12), (2, 1, 5), '#fff0b8', 'plain', True)], role='body'),
          P('tail', (0, 10, 8), [B((-1, 0, 0), (2, 1, 12), '#ffb63a', 'plain', True), B((-.5, 0, 12), (1, 1, 10), HOT, 'plain', True), B((-2, 0, 21), (4, 1, 4), '#fff6d0', 'plain', True)], 'body', role='tail')]
         + pair('wing', 5, 10.5, 0, [((0, -.5, -7), (7, 1.5, 13), '#ffd873', 'spots', True), ((7, -.3, -5), (6, 1, 9), '#ffc24a', 'scales', True), ((13, -.2, -2), (4, .8, 5), '#fff0b8', 'plain', True)], 'wing', 'body'),
    drops=[('glowstone_dust', 1, 3, .7)], text='It follows the rivers of light and has never had a plan. It is doing very well.')
mob('lamplighter', 'Lamplighter', hits=6, speed=1.05, voice='wood', gesture='throw', size=1.35, box=(1, 4.2),
    body=[P('body', (0, 34, 0), [B((-4, 0, -2.5), (8, 11, 5), '#4a4a66', 'cloth'), B((-5, -5, -3.5), (10, 6, 7), '#3a3a52', 'cloth'), B((-1, 2, -3), (2, 8, 1), BRASS, 'metal')], role='body'),
          P('head', (0, 45, 0), [B((-3.5, 0, -3.5), (7, 7, 7), '#2a2427', 'plain'), B((-2.5, 3, -4), (2, 2, 1), DAY, 'eyes', True), B((.5, 3, -4), (2, 2, 1), DAY, 'eyes', True), B((-5.5, 6, -5.5), (11, 1, 11), '#1e1a1d', 'cloth'), B((-3, 7, -3), (6, 7, 6), '#1e1a1d', 'cloth')], 'body', role='head'),
          P('pole', (6, 42, 0), [B((-1, -9, -1), (2, 10, 2), '#4a4a66', 'cloth'), B((-.5, -10, -20), (1, 1, 30), WOOD, 'wood'), B((-2, -13, -24), (4, 5, 4), HOT, 'glow', True)], 'body', role='arm'),
          P('hand', (-6, 42, 0), [B((-1, -12, -1), (2, 13, 2), '#4a4a66', 'cloth'), B((-3, -19, -3), (6, 7, 6), DAY, 'glow', True), B((-3.5, -12, -3.5), (7, 1, 7), BRASS, 'metal')], 'body', role='arm')]
         + pair('stilt', 3, 32, 0, [((-1, -32, -1), (2, 33, 2), WOOD, 'wood'), ((-2, -16, -2), (4, 1, 4), '#7a5a40', 'wood')], 'leg'),
    traits=['weak:charge'], attacks=[atk('shoot', windup=22, cooldown=65, range=16, look='stoke_lantern', count=1, arc=True, speed=1, power=1, gauge=10, tell='LIGHTS UP', pose='throw', color=HOT), atk('melee', windup=20, cooldown=50, range=4.4, arc=120, power=1, gauge=8, tell='POKE', color=EMBER)],
    drops=[('embersteel_nugget', 1, 3, .7), ('stoke_lantern', 1, 1, .4), ('coal', 1, 3, .6)], text='Lights every lamp between here and the Rime, every night. Counts you as a lamp.')

# --- minibosses -------------------------------------------------------------------------------------------------------
miniboss('old_grist', 'Old Grist', 'Still on shift', tip="Stand with a wall behind you. At STAND CLEAR! step aside: it drills into the wall and gets stuck. Then hit it from behind.", hits=45, speed=.9, voice='metal', gesture='charge', size=1.7, arena=14, box=(3.4, 3.2),
    body=[P('body', (0, 6, 0), [B((-9, 0, -8), (18, 14, 26), '#6d5550', 'rust'), B((-10, 2, -6), (20, 2, 22), BRASS, 'metal'), B((-6, 14, 4), (12, 8, 12), '#4b3a3a', 'metal'), B((-7, 22, 3), (14, 2, 14), '#8a5a40', 'rust'), B((-4, 16, 3.6), (8, 4, 1), DAY, 'glow', True), B((-3, 14, -5), (6, 9, 6), '#3a3033', 'metal'), B((-2, 23, -4), (4, 1, 4), EMBER, 'glow', True)], role='body'),
          P('drill', (0, 13, -9), [B((-8, -8, -4), (16, 16, 5), '#8a7a6a', 'metal'), B((-6, -6, -9), (12, 12, 5), '#a89a8a', 'stripes'), B((-4, -4, -14), (8, 8, 5), '#8a7a6a', 'metal'), B((-2, -2, -19), (4, 4, 5), '#cfc4b4', 'metal'), B((-1, -1, -22), (2, 2, 3), '#ffffff', 'metal')], role='spin')]
         + [p for i, z in enumerate((-4, 5, 14)) for p in pair(f'wheel{i}', 9, 4, z, [((0, -4, -4), (3, 8, 8), '#3a3033', 'metal'), ((3, -1, -1), (1, 2, 2), BRASS, 'metal')], 'spin')],
    traits=['front_armour', 'back_weak', 'stuck_after_charge'], start='SHIFT NINE. STAND CLEAR OF THE FACE.', end='SHIFT... OVER?',
    encore=[atk('lines', windup=26, cooldown=80, range=20, count=4, length=22, width=3, power=1.2, tell='DOUBLE SHIFT', color=EMBER), atk('slam', windup=28, cooldown=90, range=8, radius=9, rings=2, power=1.1, tell='CAVE-IN', color=HOT)],
    phases=[phase(1, [atk('charge', windup=30, cooldown=70, range=22, speed=1.5, length=20, power=1.3, tell='STAND CLEAR!', color=EMBER), atk('melee', windup=22, cooldown=60, range=4, arc=80, tell='GRIND')]),
            phase(.5, [atk('charge', windup=25, cooldown=50, range=22, speed=1.8, length=22, power=1.3, tell='STAND CLEAR!', color=EMBER), atk('rain', windup=30, cooldown=120, range=16, count=9, radius=9, look='slagstone', power=.9, tell='MIND YOUR HEADS'), atk('melee', windup=20, cooldown=60, range=4, arc=80, tell='GRIND')], say='BEHIND QUOTA.')],
    first=[('shift_nine_drill', 1)], drops=[('embersteel', 3, 5, 1), ('cog', 2, 5, 1), ('steam_grate', 1, 1, .4)], text='Let it drill into the wall. Then go round the back.')

miniboss('the_index', 'The Index', 'Everything in its place, including you', tip="Fire hurts it twice as much. Get over 75 Heat first, then your hits burn. Step out of the marked lines before they flash.", hits=45, speed=.8, voice='wood', gesture='shell', size=1.6, arena=15, box=(2.8, 4.4),
    body=[P('body', (0, 6, 0), [B((-13, 0, -7), (26, 34, 14), '#7a5a40', 'wood'), B((-14, 34, -8), (28, 3, 16), '#5a3c2e', 'wood'), B((-14, -2, -8), (28, 3, 16), '#5a3c2e', 'wood')], role='body')]
         + [P(f'drawer{i}', (x, y, -7), [B((-5.5, 0, -2 - i % 3 * 2), (11, 6, 3 + i % 3 * 2), '#a07a54', 'wood'), B((-1.5, 2, -3 - i % 3 * 2), (3, 2, 1), BRASS, 'metal'), B((-3, 4, -2.3 - i % 3 * 2), (6, 1.5, 1), PALE, 'letters')], 'body', role='bob') for i, (x, y) in enumerate(((-6.5, 9), (6.5, 9), (-6.5, 16), (6.5, 16), (-6.5, 30), (6.5, 30)))]
         + [P('face', (0, 28, -7), [B((-7, -4, -1.5), (5, 5, 2), PALE, 'eyes'), B((2, -4, -1.5), (5, 5, 2), PALE, 'eyes'), B((-6, -9, -1.5), (12, 2, 2), SOOT, 'plain')], 'body')] + legs4(10, 5, 4, 5, '#5a3c2e', 'wood')
         + pair('arm', 14, 30, 0, [((0, -20, -2), (4, 20, 4), '#7a5a40', 'wood'), ((-1, -26, -8), (6, 6, 10), PALE, 'paper')], 'arm'),
    start='QUIET. NAME, TRADE, REASON FOR VISIT.', end='Filed under: resolved.', traits=['weak:fire'],
    encore=[atk('safe', windup=40, cooldown=160, range=20, gaps=3, radius=13, power=1.2, tell='ALPHABETICAL!', color=BRASS), atk('shoot', windup=22, cooldown=90, range=20, look='book', count=5, spread=70, speed=.9, homing=True, power=.7, tell='OVERDUE', color=PALE)],
    phases=[phase(1, [atk('shoot', windup=18, cooldown=50, range=18, look='paper', count=7, spread=50, speed=1.1, power=.6, tell='SEE ALSO', color=PALE), atk('grab', windup=26, cooldown=110, range=4, ticks=40, power=1.1, tell='FILED!', color='#7a5a40'), atk('lines', windup=28, cooldown=90, range=16, count=3, length=16, width=2, power=1, tell='A TO F', color=BRASS)]),
            phase(.45, [atk('lines', windup=26, cooldown=70, range=16, count=5, length=16, width=2, power=1, tell='G TO Z', color=BRASS), atk('shoot', windup=16, cooldown=45, range=18, look='paper', count=11, spread=90, speed=1.2, power=.6, tell='SEE ALSO', color=PALE), atk('slam', windup=28, cooldown=100, range=6, radius=7, rings=2, power=1.1, tell='THUD')], say='THIS IS A LIBRARY.')],
    drops=[('embersteel', 2, 4, 1), ('moth_dust', 2, 4, 1), ('book', 1, 3, 1)], text='A house-high cabinet that files intruders. Do not breathe near the shelves when you glow.')

miniboss('shut_off_man', 'The Shut-off Man', 'Saving heat since year four', tip="Get hot at the two campfires. Then Vent next to a brass cup on the back wall: it stuns him and hurts him a lot. His hits make you cold.", hits=45, speed=.95, voice='metal', gesture='grab', size=1.5, arena=13, box=(1.2, 3.6),
    body=[P('body', (0, 18, 0), [B((-3, 0, -3), (6, 16, 6), '#4b4a52', 'metal'), B((-4, 12, -4), (8, 4, 8), IRON, 'rust'), B((-1, 4, -3.4), (2, 5, 1), RIME, 'glow', True)], role='body'),
          P('wheel', (0, 40, -1), [B((-10, -1.5, -1.5), (20, 3, 3), '#c4573a', 'metal'), B((-1.5, -10, -1.5), (3, 20, 3), '#c4573a', 'metal'), B((-10, -10, -1), (20, 2, 2), '#a8432c', 'metal'), B((-10, 8, -1), (20, 2, 2), '#a8432c', 'metal'), B((-10, -10, -1), (2, 20, 2), '#a8432c', 'metal'), B((8, -10, -1), (2, 20, 2), '#a8432c', 'metal'), B((-3, -3, -3), (6, 6, 5), BRASS, 'metal'), B((-1, -1, -3.5), (2, 2, 1), RIME, 'glow', True)], 'body', role='spin')]
         + pair('arm', 4, 32, 0, [((0, -20, -1.5), (3, 20, 3), '#4b4a52', 'metal'), ((-2, -26, -3), (7, 6, 6), IRON, 'metal')], 'arm') + pair('leg', 2, 18, 0, [((-1, -18, -1.5), (3, 18, 3), '#3a3a42', 'metal'), ((-2, -18, -5), (5, 2, 8), IRON, 'metal')], 'leg'),
    start='This street has had its share.', end='Then who... turns them... off.', traits=['weak:grab'],
    encore=[atk('beam', windup=28, cooldown=120, range=14, length=13, sweep=160, ticks=40, power=.7, gauge=-10, tell='MAIN VALVE', color=RIME), atk('lines', windup=26, cooldown=80, range=14, count=4, length=14, width=2, power=1, gauge=-8, tell='FAIR SHARES', color=RIME)],
    phases=[phase(1, [atk('melee', windup=20, cooldown=45, range=4, arc=120, power=1, gauge=-12, tell='SHUT', color=RIME), atk('grab', windup=26, cooldown=110, range=4, ticks=40, power=1, gauge=-25, tell='QUARTER TURN', color=RIME), atk('zone', windup=26, cooldown=90, range=12, radius=4, ticks=80, every=12, look='snowflake', power=.5, gauge=-8, tell='HISS', color=RIME)]),
            phase(.5, [atk('dark', windup=26, cooldown=200, range=16, ticks=80, power=.2, tell='LIGHTS OUT'), atk('blink', windup=16, cooldown=100, range=16, tell='CLICK'), atk('melee', windup=18, cooldown=40, range=4, arc=140, power=1.1, gauge=-15, tell='SHUT', color=RIME)], say='Lights out. Rules are rules.')],
    drops=[('embersteel', 2, 4, 1), ('heat_socket', 1, 1, 1), ('brass_ring', 1, 3, 1)], text='Built to share out heat fairly. Fair turned out to mean none.')

miniboss('mother_soot', 'Mother Soot', 'She has only just swept', tip="Her broom sweeps wide in front of her: step back at SWEEP, then hit her. Walk out of the smoke, it blinds you.", hits=45, speed=1.0, move='float', voice='ghost', gesture='spit', size=1.6, arena=13, box=(2.6, 3.8),
    body=[P('body', (0, 16, 0), [B((-14, -14, -12), (28, 8, 24), '#1a1618', 'fur'), B((-11, -6, -9), (22, 9, 18), '#262022', 'fur'), B((-8, 3, -7), (16, 13, 14), SOOT, 'fur'), B((-6, 4, -7.6), (12, 9, 1), '#6a6260', 'cloth')], role='sway'),
          P('head', (0, 33, 0), [B((-6, 0, -6), (12, 11, 12), '#262022', 'fur'), B((-7, 9, -7), (14, 4, 14), '#8a7a72', 'cloth'), B((-4, 4, -6.6), (3, 3, 1), EMBER, 'glow', True), B((1, 4, -6.6), (3, 3, 1), EMBER, 'glow', True), B((-3, 1, -6.4), (6, 1, 1), '#4a3f42', 'plain')], role='head')]
         + [P('arm_r', (9, 28, 0), [B((0, -14, -3), (6, 16, 6), SOOT, 'fur'), B((1, -18, -26), (3, 3, 34), '#8a6248', 'wood'), B((-4, -22, -36), (13, 9, 10), '#c49a6a', 'fur')], role='arm'), P('arm_l', (-9, 28, 0), [B((-6, -14, -3), (6, 16, 6), SOOT, 'fur')], role='arm')],
    start='Boots. BOOTS. I have only just swept.', end='Well. It could do with an airing.', traits=['weak:spit'],
    encore=[atk('rain', windup=28, cooldown=110, range=16, count=10, radius=11, look='coal_block', power=.9, tell='SPRING CLEANING', color=SOOT), atk('pull', windup=26, cooldown=130, range=12, radius=12, power=.6, tell='COME HERE, YOU', color='#c49a6a')],
    phases=[phase(1, [atk('melee', windup=22, cooldown=45, range=5, arc=160, power=1, tell='SWEEP', color='#6a6260'), atk('push', windup=26, cooldown=100, range=8, radius=8, power=.8, tell='SHOO!', color='#c49a6a'), atk('zone', windup=26, cooldown=90, range=12, radius=4, ticks=90, every=12, look='large_smoke', power=.5, effect='blindness:2', tell='COUGH', color=SOOT)]),
            phase(.5, [atk('summon', windup=26, cooldown=220, range=20, mob='cinderling', count=1, power=.2, tell='CHILDREN!'), atk('melee', windup=20, cooldown=40, range=5, arc=200, power=1.1, tell='SWEEP', color='#6a6260'), atk('beam', windup=30, cooldown=130, range=14, length=14, sweep=80, ticks=40, power=.7, gauge=10, tell='OUT!', color=EMBER)], say='Out, out, OUT.')],
    drops=[('embersteel', 2, 4, 1), ('coal', 6, 12, 1), ('hot_flask', 1, 1, .5)], text='A hundred years of soot and one strong opinion about boots.')

miniboss('the_lodger', 'The Lodger', 'Came down the pipe as a flea', tip="It jumps to where you stand. At BOING run out of the circle. Hit it when it has landed.", hits=45, speed=1.0, move='hop', voice='growl', gesture='charge', size=1.8, arena=15, box=(2.4, 2.8),
    body=[P('body', (0, 12, 2), [B((-7, -8, -8), (14, 18, 20), '#8a94a8', 'scales'), B((-6, 10, -6), (12, 4, 15), '#a8b2c4', 'scales'), B((-7.4, -4, -4), (15, 2, 14), EMBER, 'glow', True), B((-7.4, 2, -4), (15, 2, 14), HOT, 'glow', True)], role='body'),
          P('head', (0, 14, -7), [B((-5, -6, -7), (10, 11, 8), '#a8b2c4', 'scales'), B((-6, -1, -6), (2, 4, 4), SOOT, 'eyes'), B((4, -1, -6), (2, 4, 4), SOOT, 'eyes'), B((-1, -14, -6), (2, 9, 2), '#5a6478', 'plain')], role='head')]
         + pair('hind', 7, 12, 8, [((0, -4, -3), (3, 14, 5), '#6a7488', 'scales'), ((0, -12, 4), (3, 14, 3), '#5a6478', 'scales'), ((0, -12, -2), (3, 2, 9), '#5a6478', 'scales')], 'leg') + pair('fore', 6, 8, -4, [((0, -8, -2), (2, 9, 2), '#6a7488', 'scales')], 'leg'),
    start='The dust on the floor lifts, thinks about it, and comes down slowly.', end='It rolls over, burps, and shrinks to the size of a flea.',
    encore=[atk('leap', windup=24, cooldown=70, range=22, radius=7, power=1.2, tell='BOING BOING', gauge=10, color='#a8b2c4'), atk('zone', windup=26, cooldown=120, range=16, radius=5, ticks=100, every=10, look='flame', power=.6, gauge=8, tell='HICCUP', color=EMBER)],
    phases=[phase(1, [atk('leap', windup=26, cooldown=60, range=18, radius=5, power=1.3, tell='BOING', gauge=8, color='#a8b2c4'), atk('melee', windup=18, cooldown=50, range=4, power=.8, gauge=-12, tell='SIP')]),
            phase(.5, [atk('leap', windup=26, cooldown=40, range=20, radius=6, power=1.3, tell='BOING', gauge=8, color='#a8b2c4'), atk('slam', windup=26, cooldown=110, range=8, radius=8, rings=2, power=1.1, tell='BURP', gauge=12, color=EMBER)])],
    drops=[('embersteel', 3, 5, 1), ('living_flame', 1, 1, .5), ('shell_flake', 1, 3, .6)], text='It jumps far too high and lands far too slowly. Whatever it is used to, it is not this.')

miniboss('old_forty', 'Old Forty', 'Forty paces, at the last count', tip="Get off the burning line, it dives along it. When its head looks out of a pipe, go close and Vent: that stuns it. The shining river makes you hot again.", hits=48, speed=.1, voice='growl', gesture='charge', size=2.6, arena=52, box=(3.4, 3), move='float', music='miniboss',
    body=[P('body', (0, 9, 0), [B((-7, -7, -4), (14, 14, 16), '#2f4f78', 'scales'), B((-6, -8, -3), (12, 2, 14), DAY, 'glow', True), B((-1, 7, -2), (2, 6, 13), '#7db3a0', 'feathers')], role='body'),
          P('head', (0, 9, -4), [B((-8, -4, -16), (16, 11, 17), '#37598a', 'scales'), B((-6, 0, -24), (12, 7, 9), '#2f4f78', 'scales'), B((-8.6, 2, -13), (1, 5, 5), DAY, 'eyes', True), B((7.6, 2, -13), (1, 5, 5), DAY, 'eyes', True), B((-1.5, 7, -14), (3, 5, 13), '#7db3a0', 'feathers'), B((-5, -1.4, -23), (2, 3, 2), PALE, 'bone'), B((3, -1.4, -23), (2, 3, 2), PALE, 'bone'), B((-1, -1.4, -23.6), (2, 2, 2), PALE, 'bone')], 'body', role='head'),
          P('jaw', (0, 5, -5), [B((-7, -4, -17), (14, 4, 17), '#243d5e', 'scales'), B((-6, 0, -16), (12, 1, 15), HOT, 'glow', True), B((-6, 0, -17), (2, 3, 2), PALE, 'bone'), B((4, 0, -17), (2, 3, 2), PALE, 'bone')], 'head', role='jaw')]
         + pair('whisker', 6, 10, -26, [((0, 0, -1), (14, 1, 1), DAY, 'plain', True), ((13, -5, -1), (1, 6, 1), DAY, 'plain', True)], 'ear', 'head', (0, -25, 0)) + pair('fin', 7, 8, 4, [((0, -1, -2), (10, 1, 9), '#7db3a0', 'feathers'), ((9, -1, 1), (4, 1, 6), DAY, 'feathers', True)], 'wing', 'body'),
    start='It was asleep. It lifts its head, and its tail wakes up a good while later.', end='It thinks about it, sighs a great deal of steam, and goes back into the pipe. All forty paces of it. It takes a minute.', traits=['weak:spit'],
    phases=[phase(1, [atk('custom', windup=14, cooldown=46, range=90, hook='buried_sun:pipes', power=1.1, tell='GLORP', gauge=8, color=DAY), atk('shoot', windup=24, cooldown=70, range=60, look='washing', count=5, spread=36, speed=1.3, power=.7, tell='PTOOEY', color=PALE)]),
            phase(.5, [atk('custom', windup=12, cooldown=26, range=90, hook='buried_sun:pipes', power=1.2, tell='GLORP', gauge=10, color=HOT), atk('beam', windup=30, cooldown=150, range=60, length=34, sweep=90, ticks=44, power=.9, tell='HOT WATER', gauge=12, color=EMBER)], say='The river rises. So does it.')],
    encore=[atk('rain', windup=28, cooldown=120, range=60, count=16, radius=20, look='riveted_pipe', power=1, tell='THE PLUMBING', color=PIPE), atk('safe', windup=40, cooldown=170, range=90, gaps=3, radius=30, power=1.2, tell='ALL TAPS OPEN', gauge=12, color=DAY)],
    drops=[('embersteel', 4, 6, 1), ('washing', 1, 2, 1), ('brass_ring', 2, 4, 1)], first=[('forty_throat', 1)], text='It lives in the mains. Vent at it, or into the cup beside a mouth, and it comes out stunned.')

# --- bosses -----------------------------------------------------------------------------------------------------------
boss('molten_behemoth', 'The Molten Behemoth', 'It came back and sat down', tip="From the front its shell stops almost everything. Get over 50 Heat and Vent next to a brass cup on the wall: that stuns it. At SCRAPE step aside and hit it from behind. At JUMP! jump over the ring.", hits=132, speed=.7, voice='growl', gesture='charge', size=2.5, box=(7, 6.4), arena=27,
    body=BEHEMOTH,
    start="It opens one eye, looks at you, and moves a little closer to the pump.", end="It lies down around the pump, the way you lie around something small.", traits=['front_armour'],
    music='boss_buried_sun', encore=[atk('safe', windup=44, cooldown=170, range=40, gaps=3, radius=27, power=1.4, tell='EVERYTHING!', gauge=12, color=HOT), atk('beam', windup=34, cooldown=140, range=30, length=26, sweep=150, ticks=50, power=1, tell='FURNACE BREATH', gauge=12, color=EMBER)],
    phases=[phase(1, [atk('shoot', windup=30, cooldown=70, range=30, look='magma_block', count=3, spread=30, arc=True, speed=1.1, power=1, tell='KOFF KOFF', gauge=8, pose='roar', color=EMBER), atk('slam', windup=34, cooldown=90, range=12, radius=13, rings=1, power=1.1, tell='JUMP!', gauge=10, color=HOT)], say='It is not guarding the pump. It is sitting on it.'),
            phase(.65, [atk('charge', windup=38, cooldown=90, range=30, speed=1.4, length=26, power=1.5, tell='SCRAPE', color=HOT), atk('rain', windup=32, cooldown=120, range=26, count=12, radius=18, look='magma_block', power=1, tell='SHAKE', gauge=6, color=EMBER), atk('slam', windup=32, cooldown=80, range=12, radius=14, rings=2, power=1.1, tell='JUMP!', gauge=10, color=HOT)], ['stuck_after_charge', 'back_weak'], say='It stands up. It was only sitting before.'),
            phase(.3, [atk('custom', windup=20, cooldown=50, range=40, hook='buried_sun:heartbeat', power=.6, tell='BA-DUM', color=DAY), atk('slam', windup=34, cooldown=110, range=14, radius=14, rings=3, power=1.1, tell='JUMP!', gauge=8, color=HOT)], ['back_weak'], say='It curls around the pump. Every beat is hot. Use that.')],
    drops=[('embersteel', 8, 12, 1), ('slag_shard', 3, 6, 1), ('raw_embersteel', 3, 8, 1)], first=[('kettle', 1), ('pump_key', 1)], point=True,
    text='A slagback that never stopped growing. Six weeks ago it heard a heartbeat in the pump.')

boss('king_upstairs', 'The King Upstairs', 'Harl Oster, who shut the door', tip="It is freezing here: drink the Coal Flask. At WHEEEEE hide behind a pillar. When the floor glows, stand on it to get hot. When he holds the door, Vent next to him 3 times.", hits=130, speed=.85, voice='ghost', gesture='throw', size=1.5, box=(1.4, 3.2), arena=24, music='boss_buried_sun',
    body=person('#9fb8c8', '#e8f2f8', '#6a7a90', '#4a5668', style='armour', hair_style='beard')
         + [P('crown', (0, 32, 0), [B((-5, 0, -5), (10, 3, 10), BRASS, 'metal'), B((-5, 3, -5), (2, 3, 2), '#cfe8f2', 'glass'), B((3, 3, -5), (2, 3, 2), '#cfe8f2', 'glass'), B((-1, 3, -5), (2, 5, 2), RIME, 'glass'), B((-5, 3, 3), (2, 4, 2), RIME, 'glass'), B((3, 3, 3), (2, 4, 2), RIME, 'glass'), B((-1, 1, -5.5), (2, 2, 1), HOT, 'glow', True)], 'head'),
            P('shield', (-8, 14, -5), [B((-8, -14, -2), (15, 30, 3), '#7a8aa0', 'metal'), B((-9, -15, -1), (17, 4, 3), RIME, 'glass'), B((-9, 13, -1), (17, 4, 3), '#cfe8f2', 'glass'), B((-3, -2, -3), (5, 6, 1), DAY, 'metal'), B((-7, -20, -1), (3, 6, 2), '#dff2fa', 'glass'), B((2, -18, -1), (3, 5, 2), '#dff2fa', 'glass')], role='sway'),
            P('mantle', (0, 24, 3), [B((-8, -22, 0), (16, 23, 2), '#8a9ab0', 'cloth'), B((-9, 0, -7), (18, 4, 10), '#e8f2f8', 'fur')], role='sway')],
    start='No further. There are people downstairs.', end='Is everyone down?', mercy=True, point=False, traits=['front_armour', 'weak:fire'],
    encore=[atk('rain', windup=30, cooldown=120, range=26, count=14, radius=18, look='packed_ice', power=1, gauge=-6, tell='THE FIRST WINTER', color=RIME), atk('summon', windup=30, cooldown=260, range=30, mob='rime_crab', count=1, power=.2, tell='GUARDS')],
    phases=[phase(1, [atk('charge', windup=32, cooldown=80, range=26, speed=1.5, length=24, power=1.3, gauge=-10, tell='SHOVE', color=RIME), atk('melee', windup=22, cooldown=45, range=4, arc=130, power=1, gauge=-6, tell='BACK', color=RIME), atk('lines', windup=30, cooldown=110, range=20, count=3, length=20, width=2, power=1, gauge=-8, tell='FORWARD', say='Forward, the three of you.', color='#8a9ab0')]),
            phase(.65, [atk('custom', windup=50, cooldown=130, range=60, hook='buried_sun:draught', power=.7, tell='WHEEEEE', color='#cfe8f2'), atk('shoot', windup=22, cooldown=60, range=26, look='rime_shard', count=5, spread=24, speed=1.5, power=.8, gauge=-6, tell='HAAAH', color=RIME), atk('melee', windup=20, cooldown=45, range=4, arc=130, power=1, gauge=-6, tell='BACK', color=RIME)], say='The shield falls off his arm. He looks at the hand as if it were news.'),
            phase(.25, [atk('custom', windup=44, cooldown=80, range=60, hook='buried_sun:draught', power=.7, tell='WHEEEEE', color='#cfe8f2')], say='He turns his back on you and holds the door shut with both hands.')],
    drops=[('embersteel', 4, 6, 1), ('rime_shard', 4, 8, 1)], first=[('last_door', 1), ('solar_core', 1), ('kings_seal', 1), ('kings_crown', 1)],
    text='He froze and did not stop. Vent into his hands and he can let go.')

boss('sunkeeper', 'The Sunkeeper', 'Bet Lodd, night nurse', tip="Get over 50 Heat and Vent next to a brass cup on a pillar: that stuns her. Where the floor glows it burns next, so walk to a ring that is dark.", hits=150, speed=.9, voice='ghost', gesture='throw', size=1.7, box=(2, 5.6), arena=34, move='float',
    body=[P('body', (0, 20, 0), [B((-3, -16, -3), (6, 42, 6), '#fff0b8', 'glow', True)] + [B((-w, y, -w), (2 * w, 3, 2 * w), c, 'metal') for y, w, c in ((-18, 9, BRASS), (-13, 8, '#a87a3a'), (-8, 7, BRASS), (-3, 6, '#a87a3a'), (2, 6, BRASS), (7, 7, '#a87a3a'), (12, 8, BRASS), (17, 9, '#e0b86a'))], None, (12, 0, 0), 'body'),
          P('shawl', (0, 40, 0), [B((-11, -3, -7), (22, 5, 14), '#7a5a70', 'cloth'), B((-10, -14, 5), (20, 12, 2), '#7a5a70', 'cloth')], 'body', role='sway'),
          P('head', (0, 43, -6), [B((-5, 0, -5), (10, 10, 10), '#fff8dc', 'glow', True), B((-6, 8, -6), (12, 4, 12), '#e8e2d4', 'cloth'), B((-6, -1, -6), (12, 2, 12), BRASS, 'metal'), B((-6, 0, 3), (12, 9, 3), '#e8e2d4', 'cloth')], role='head'),
          P('halo', (0, 50, 1), [B((-13, -13, 0), (26, 2, 2), DAY, 'metal', True), B((-13, 11, 0), (26, 2, 2), DAY, 'metal', True), B((-13, -13, 0), (2, 26, 2), DAY, 'metal', True), B((11, -13, 0), (2, 26, 2), DAY, 'metal', True)], 'head', role='spin')]
         + pair('arm', 10, 38, 0, [((0, -20, -1.5), (3, 21, 3), '#a87a3a', 'metal'), ((-.5, -14, -2), (4, 2, 4), BRASS, 'metal'), ((0, -26, -2), (3, 6, 4), '#fff0b8', 'glow', True)], 'arm', 'body', (-20, 0, -14)) + pair('low_arm', 8, 30, 0, [((0, -16, -1.5), (2, 17, 3), '#a87a3a', 'metal'), ((0, -21, -2), (2, 5, 4), '#fff0b8', 'glow', True)], 'arm', 'body', (-55, 0, -8))
         + [P('lantern', (14, 14, -10), [B((-1, 0, -1), (2, 10, 2), '#4b3a26', 'metal'), B((-4, -9, -4), (8, 9, 8), DAY, 'glow', True), B((-5, -1, -5), (10, 2, 10), BRASS, 'metal'), B((-5, -10, -5), (10, 2, 10), BRASS, 'metal')], role='sway')],
    start='Another pipe, is it? Leave it on the stairs. And keep your voice down.', end="Somebody has to sit with it. It doesn't like the dark.", mercy=True,
    music='boss_buried_sun', encore=[atk('safe', windup=44, cooldown=170, range=60, gaps=4, radius=33, power=1.2, tell='MORNING', gauge=14, color=DAY), atk('shoot', windup=22, cooldown=80, range=30, look='brass_ring', count=6, spread=360, speed=.9, homing=True, power=.6, tell='ALL THE COLLARS', color=BRASS)],
    phases=[phase(1, [atk('beam', windup=30, cooldown=80, range=30, length=22, sweep=170, ticks=36, power=1, tell='DUCK!', gauge=8, pose='sweep', color=DAY), atk('custom', windup=30, cooldown=150, range=60, hook='buried_sun:rings', power=.9, tell='WARM FLOOR', color=EMBER), atk('shoot', windup=20, cooldown=60, range=30, look='brass_ring', count=3, spread=30, speed=1.1, homing=True, power=.7, tell='COLLAR', color=BRASS)], say='She winds the lantern chain around her wrist. Twice.'),
            phase(.6, [atk('custom', windup=26, cooldown=110, range=60, hook='buried_sun:rings', power=1, tell='WARM FLOOR', color=EMBER), atk('lines', windup=28, cooldown=70, range=40, count=5, length=36, width=3, power=1.1, gauge=12, tell='SHUTTERS', color=DAY), atk('cone', windup=28, cooldown=90, range=14, angle=70, power=1.2, gauge=15, tell='DRAW-OFF', color=EMBER)], say='Something kicks, far away. She feels it through the chain. "Now look. You woke it."'),
            phase(.25, [atk('dark', windup=24, cooldown=170, range=60, ticks=70, power=.2, tell='HUSH'), atk('blink', windup=18, cooldown=70, range=40, tell='...'), atk('custom', windup=26, cooldown=100, range=60, hook='buried_sun:rings', power=1, tell='WARM FLOOR', color=EMBER), atk('melee', windup=22, cooldown=40, range=6, arc=200, power=1.1, tell='SHH', color=DAY)], say='She closes the shutters, one by one, and begins to hum.')],
    drops=[('embersteel', 5, 8, 1), ('solar_core', 1, 1, 1), ('sun_tile', 2, 6, .6)], first=[('night_lantern', 1), ('solar_core', 2), ('night_bell', 1)], point=True,
    text='Two hundred and fifty years at one bedside. Every visitor so far has brought another pipe.')

# --- relics -----------------------------------------------------------------------------------------------------------
relic('kettle', 'The Kettle', 'hammer', ['#6d5550', WOOD, HOT], skill='Boil Over', cooldown=220, effect='buried_sun:kettle', text='Five geysers run ahead of you and throw up whatever they meet. Every third slam whistles, and everybody near it burns.', lore='It hung in the inn on First Street until something large decided it was warm. The inn kept the name.',
      model=[B((-1, -9, -1), (2, 34, 2), WOOD, 'wood'), B((-1.5, -10, -1.5), (3, 2, 3), BRASS, 'metal'), B((-6, 22, -5), (12, 11, 10), '#6d5550', 'metal'), B((-7, 25, -6), (14, 2, 12), BRASS, 'metal'), B((-5, 33, -4), (10, 2, 8), '#4b3a3a', 'metal'), B((-1, 35, -1), (2, 2, 2), HOT, 'glow', True), B((6, 27, -1.5), (6, 3, 3), '#8a6a5a', 'metal', turn=('z', 22.5)), B((11, 30, -1), (2, 3, 2), HOT, 'glow', True), B((-6.2, 28, -2), (.6, 3, 4), EMBER, 'glow', True)])
relic('night_lantern', "Bet's Lantern", 'flail', [BRASS, '#7a5a70', DAY], skill='Hush, Now', cooldown=300, effect='buried_sun:night_lantern', text='A circle of night light for eight seconds. Friends in it heal, enemies in it move as if they were being rocked. Every fourth kill lights it again at once.', lore='Two hundred and fifty years on one candle. Ask her how. She will not say.',
      model=[B((-1, -8, -1), (2, 18, 2), '#7a5a70', 'cloth'), B((-1.5, 10, -1.5), (3, 2, 3), BRASS, 'metal'), B((-.5, 12, -.5), (1, 5, 1), '#4b3a26', 'metal'), B((-5, 28, -5), (10, 2, 10), BRASS, 'metal'), B((-4, 19, -4), (8, 9, 8), DAY, 'glow', True), B((-5, 17, -5), (10, 2, 10), BRASS, 'metal'), B((-5, 19, -5), (1.4, 9, 1.4), BRASS, 'metal'), B((3.6, 19, -5), (1.4, 9, 1.4), BRASS, 'metal'), B((-5, 19, 3.6), (1.4, 9, 1.4), BRASS, 'metal'), B((3.6, 19, 3.6), (1.4, 9, 1.4), BRASS, 'metal'), B((-2, 30, -2), (4, 2, 4), '#4b3a26', 'metal')])
relic('last_door', 'The Last Door', 'shield', ['#7a8aa0', '#4a5668', RIME], skill='Shut It After You', cooldown=260, effect='buried_sun:last_door', text='You slam it. The north wind goes through everybody in front of you and a wall of cold stands there for a while. A blow stopped in time freezes whoever struck it.', lore='He held it for two hundred and fifty years. It was never locked.',
      model=[B((-7, -13, -1), (14, 26, 2), '#7a8aa0', 'wood'), B((-8, -14, -1.5), (2, 28, 3), RIME, 'glass'), B((6, -14, -1.5), (2, 28, 3), RIME, 'glass'), B((-8, 12, -1.5), (16, 3, 3), '#cfe8f2', 'glass'), B((-7, -6, -1.6), (14, 2, 1), '#4a5668', 'metal'), B((-7, 5, -1.6), (14, 2, 1), '#4a5668', 'metal'), B((3, -1, -2.6), (2, 2, 2), BRASS, 'metal'), B((-2, 7.6, -1.7), (4, 4, 1), DAY, 'glow', True), B((-6, -18, -.5), (2, 4, 1), '#dff2fa', 'glass'), B((2, -17, -.5), (2, 3, 1), '#dff2fa', 'glass')])
relic('shift_nine_drill', 'Shift Nine', 'spear', ['#a89a8a', '#6d5550', EMBER], skill='Stand Clear', cooldown=180, effect='buried_sun:shift_nine_drill', text='You go forward behind the drill, eighteen blocks, through everybody. Hits on the same enemy go deeper each time, up to half as much again.', lore='Quota: one mountain.',
      model=[B((-1, -14, -1), (2, 34, 2), '#6d5550', 'rust'), B((-3, 16, -3), (6, 6, 6), '#4b3a3a', 'metal'), B((-3.4, 18, -3.4), (6.8, 1.4, 6.8), EMBER, 'glow', True), B((-4, 22, -4), (8, 3, 8), '#8a7a6a', 'metal'), B((-3, 25, -3), (6, 3, 6), '#a89a8a', 'stripes', turn=('y', 45)), B((-2, 28, -2), (4, 3, 4), '#cfc4b4', 'metal'), B((-1, 31, -1), (2, 4, 2), '#ffffff', 'metal', turn=('y', 45)), B((-2, -15, -2), (4, 2, 4), BRASS, 'metal'), B((2, 8, -1), (4, 2, 2), BRASS, 'metal')])
relic('first_match', 'The First Match', 'staff', [WOOD, '#4a3a3a', EMBER], skill='Small Noon', cooldown=360, effect='buried_sun:first_match', text='You strike it, and a little sun stands where you look. It burns everything around it for four seconds and then goes out all at once. What dies by this staff leaves a warm spot.', lore='The other nine hundred and ninety-nine did not catch.',
      model=[B((-1, -12, -1), (2, 38, 2), WOOD, 'wood'), B((-1.5, 26, -1.5), (3, 2, 3), '#7a5a40', 'wood'), B((-2.5, 28, -2.5), (5, 7, 5), '#c4573a', 'chalk'), B((-1.5, 35, -1.5), (3, 2, 3), '#a8432c', 'chalk'), B((-3.5, 34, -.5), (7, 7, 1), HOT, 'glow', True, turn=('z', 45)), B((-.5, 34, -3.5), (1, 8, 7), DAY, 'glow', True)])
relic('forty_throat', 'Old Forty', 'cannon', [PIPE, '#35665a', DAY], skill='Down the Pipe', cooldown=240, effect='buried_sun:forty_throat', text='You climb in. You come out where you were looking, up to thirty blocks away, with a bang. Every fourth shot is an eel.', lore='It still hums when nobody is holding it.',
      model=[B((-3, 4, -3), (6, 22, 6), PIPE, 'metal'), B((-4, 6, -4), (8, 2, 8), BRASS, 'metal'), B((-4, 15, -4), (8, 2, 8), BRASS, 'metal'), B((-4.5, 25, -4.5), (9, 3, 9), '#35665a', 'metal'), B((-2.5, 28, -2.5), (5, 1, 5), HOT, 'glow', True), B((-1.5, -7, -1), (3, 11, 3), '#35665a', 'metal'), B((-1, 9, -5), (2, 10, 2), DAY, 'glow', True), B((3, 1, -1), (3, 5, 2), BRASS, 'metal')])

# --- things to be proud of --------------------------------------------------------------------------------------------
feat('ran_the_shift', 'Shift Nine, Out', 'Ride the engine of Shift Nine out of the mines with the Behemoth behind you.', title='of Shift Nine')
feat('all_wagons', 'Nothing Left Behind', 'Finish the ride with all three wagons.', title='the Punctual')
feat('long_way_down', 'The Quick Way', 'Slide from the Crown to the plaza.')
feat('crown', 'On Top of the Sun', 'Stand on the Crown.', title='Sunwalker')
feat('chimney_sweep', 'Chimney Sweep', 'Vent on the back of the Molten Behemoth.', title='the Chimney Sweep')
feat('old_forty', 'Mind the Pipes', 'Measure Old Forty.', title='of the Mains')
feat('last_match', 'It Only Took One', 'Find what Harl Oster left behind the fall.', secret=True)
feat('tree_top', 'Overdue', 'Read the last shelf, at the top of the tree.', secret=True)
feat('window_seat', 'Table for Two', 'Sit down at the table in the Winter Garden. Somebody should.', secret=True)
feat('geyser_10', 'Up Is a Direction', 'Let ten geysers throw you.', count=10)
feat('all_stations', 'The Kettle Line', 'Ride the train to every station.', title='the Conductor', count=8)
record('shift_nine', 'Shift Nine, Out', unit='seconds', low=True)
record('long_way', 'The Long Way Down', unit='seconds', low=True)

import buried_sun_builds  # noqa: E402,F401
import buried_sun_people  # noqa: E402,F401
