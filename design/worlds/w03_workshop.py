from plan import *
world('workshop', 3, 3, 'The Workshop', was="The Worldsmith's Apprentice",
      look='Islands in the sky, a big house full of tools, pine woods and hills of paper.',
      problem='The portal to the next three worlds needs Workshop Cores. Only the Iron Giant has them, and he wants his missing arm.',
      boss='The Iron Giant', guide='Spare, the brass robot in the house')

# --- places, from outside to inside ---
place('house', 'The Workshop House', 'town', 0, [], 'Safe. Forge, kitchen, painting room, bean garden, a jetty, a water wheel and a room for your machines.', was='The Workshop')
place('pine_islands', 'The Pine Islands', 'small', 1, ['sawhorse', 'trestle', 'front_half', 'back_half'], 'Green islands with tall pine trees. All your wood comes from here.', was='The Mossbacks')
place('rope_islands', 'The Rope Islands', 'small', 1, ['gluepot', 'kiln_mite', 'snapline'], 'Islands tied together with ropes. Beans, Gluepots and Kiln Mites live here.', was='The Ropeworks')
place('paper_islands', 'The Paper Islands', 'small', 1, ['thumbnail', 'inkling', 'blunt'], 'White islands with paper grass. Graphite is in the rock below.', was='The Paper Edge')
place('toy_dump', 'The Toy Dump', 'small', 1, ['snapline', 'front_half', 'back_half'], 'An island of broken toys across the bridge from the house. Climb the toy train, crawl into the dollhouse and search twelve heaps.', was='The Offcuts')
place('kiln', 'The Burning Kiln', 'dungeon', 1, ['kiln_mite', 'gluepot'], 'An oven as big as a house. Walk through its hot rooms up to the fire. Look for five smoking chimneys.', boss='The Kiln Monster', trick='Its front is too hard. Run around it and hit it from behind.', was='The Overdone Kiln')
place('shelf', 'The Toy Shelf', 'dungeon', 2, ['snapline', 'trestle', 'front_half', 'back_half'], 'A giant shelf full of toys, on an island without a bridge. Pull yourself up from board to board.', need='grappling_hook', boss='The Wind-Up Soldier', trick='Every hit makes it faster. Dodge until it runs down, then hit it in the back.', was='The Model Shelf')
place('painting', 'The Giant Painting', 'dungeon', 3, ['thumbnail', 'inkling', 'blunt'], 'A picture as big as a barn. Walk into it through the door at the bottom.', need='paint_remover', boss='The Paint Monster', trick='Blue paint slows you down. Red paint burns. Lure it onto clean floor to fight.', was='Wet Paint')
place('yard', "The Giant's Yard", 'boss', 5, ['blunt'], 'A big yard with an altar and three broken machines. You can see the crane from the house.', need='iron_arm', boss='The Iron Giant', trick="Jump over the ring when his anvil lands. Put the loose parts into the three machines to knock him down.", was="Nearly's Yard")

# --- what you gather ---
# To build: copper and zinc ore in the white rock, and the Paper Islands close to the house (today they start 860 blocks out).
raw('tack_scrap', 'Dusty Tacks', 'ore', 'Small nails. Mine the gray ore in the white rock on any island.')
raw('create:raw_zinc', 'Raw Zinc', 'ore', 'Mine it in the white rock of every island. Raw Copper is there too.', where='all islands')
raw('graphite', 'Graphite', 'ore', 'Black, shiny ore in the white rocks of the Paper Islands.', where='paper_islands', need='tools1', new=True)
raw('pine_heartwood', 'Pine Log', 'plant', 'Chop the tall trees on the Pine Islands.', where='pine_islands')
raw('ladder_beans', 'Ladder Beans', 'crop', 'Tall bean plants on the Rope Islands. You can grow them in the garden by the house too.', where='rope_islands')
raw('tack_pike', 'Tack Pike', 'fish', 'Fish from the edge of any island, down into the clouds. Any rod will do.', where='every island edge')
raw('glue', 'Glue', 'drop', 'From Gluepots, the angry pots on the Rope Islands.', where='rope_islands')
raw('clay_lump', 'Good Clay', 'drop', 'From Kiln Mites, the rolling lumps of clay on the Rope Islands and in the Burning Kiln.', where='rope_islands')
raw('broken_toy', 'Broken Toy', 'scavenge', 'Search the twelve heaps on the Toy Dump. Each one holds 1.', where='toy_dump', new=True)
raw('kiln_coal', 'Kiln Coal', 'loot', 'In the chests of the Burning Kiln.', where='kiln')
raw('kiln_heart', 'Kiln Heart', 'miniboss', 'A fire that never goes out. The Kiln Monster drops 4: for the Blaze Burner and the Sun Key.', where='kiln', new=True)
raw('toy_motor', 'Toy Motor', 'loot', 'A small tin motor. In the chests of the Toy Shelf.', where='shelf', new=True)
raw('twin_key', 'Winding Key', 'miniboss', 'The Wind-Up Soldier drops 4, twice what you need: for your weapon and the Iron Arm.', where='shelf')
raw('old_paint', 'Old Paint', 'loot', 'In the chests of the Giant Painting.', where='painting', new=True)
raw('living_paint', 'Living Paint', 'miniboss', 'It moves by itself. The Paint Monster drops 4, twice what you need: for your armor and the Iron Arm.', where='painting', new=True)
raw('master_rivet', 'Workshop Core', 'boss', 'The Iron Giant drops 5: three for keys, one for the Advanced Wireless Terminal, one for the very end. Call him again for more.', where='yard')
raw('giant_scrap', 'Giant Scrap', 'boss', 'The Iron Giant falls apart into 10 of them, enough for the portal.', where='yard', new=True)

# --- first machines ---
item('world_map', 'Workshop Map', 'Right-click once. The paper disappears. Press M to reopen. It draws the islands and shows every dungeon, the boss and the portal.', type='gear', new=True)
craft('world_map', 'PPP/PGP/PPP', P='mc:paper', G='glue')
machine('compact', 'create:basin', 'Throw things in. A Mechanical Press above packs them. Right-click with an empty hand to take the block out.')
craft('create:basin', 'A A/CAC', A='create:andesite_alloy', C='clay_lump', note='Create, nearly the usual recipe, now with clay')
machine('mix', 'create:mechanical_mixer', 'Stirs what you throw into the Basin two blocks below. Right-click the Basin with an empty hand to take it out.')
craft('create:mechanical_mixer', ' C / A /GWG', C='create:cogwheel', A='create:andesite_casing', W='create:whisk', G='glue', note='Create, the usual recipe with glue')

# --- tack steel ---
item('clean_tacks', 'Clean Tacks', 'Dusty Tacks without the dust. Good enough to melt.', new=True)
make('wash', 'clean_tacks', 'tack_scrap')
item('tack_mix', 'Tack Mix', 'Melt it in a Blast Furnace to get Tack Steel.', new=True)
make('mix', 'tack_mix*2', 'clean_tacks*3', 'firstmark:firstmark_steel*1')
item('tacksteel', 'Tack Steel', 'The metal of this world. For gear, machines and the Iron Arm.')
make('blast', 'tacksteel', 'tack_mix')
item('tack_sheet', 'Tack Steel Sheet', 'Flat metal for armor and for the Iron Arm.', new=True)
make('press', 'tack_sheet', 'tacksteel')

# --- wood, springs, rubber, beans and fish ---
machine('saw', 'create:mechanical_saw', 'Put it down with the blade facing up and throw wood on it. The pieces fall off beside it.')
craft('create:mechanical_saw', ' T /TST/ A ', T='tacksteel', S='create:shaft', A='create:andesite_casing', note='Create, nearly the usual recipe, with Tack Steel')
item('pine_board', 'Pine Board', 'Light wood for handles. Saw it again to get Sawdust.')
make('saw', 'pine_board*4', 'pine_heartwood')
item('sawdust', 'Sawdust', 'Press it with glue to get Hard Board.')
make('saw', 'sawdust*2', 'pine_board')
item('hard_board', 'Hard Board', 'Strong wood for wheels, the Iron Arm and the portal.', new=True)
make('compact', 'hard_board*2', 'sawdust*4', 'glue*1')
item('wood_wheel', 'Wooden Wheel', 'A rope runs over it. For the Grappling Hook and the Safety Rope.', new=True)
make('saw', 'wood_wheel*2', 'hard_board')
item('toy_spring', 'Toy Spring', 'Pull it out of a Broken Toy. For your weapon, your leggings and your boots.', new=True)
loose('toy_spring*2', 'broken_toy', note='By hand')
item('rubber', 'Rubber', 'Soft and bouncy. Your armor is made of it.', new=True)
make('mix', 'rubber*4', 'glue*2', 'clay_lump*1')
item('bean_rope', 'Bean Rope', 'Strong rope from bean plants and glue.', new=True)
make('mix', 'bean_rope*2', 'ladder_beans*2', 'glue*1')
item('pike_teeth', 'Pike Teeth', 'Sharp hooks that hold on to anything.', new=True)
make('cut', 'pike_teeth*2', 'tack_pike')

# --- the set of this world, level 1 ---
gearset('Spring', weapon='You hit harder in the air.', armor='Press jump again in midair to jump a second time.',
        home='Made for tin toys and machines: you jump over their attacks and hit them from above, where they are weak.', was='Genesis and The Apron')
item('set_weapon', 'Spring Weapon', 'Your class weapon with a spring inside: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' T / T /PS ', T='tacksteel', S='toy_spring', P='pine_board', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Spring Helmet', 'Part of the Spring Set.', type='gear', new=True)
craft('set_helmet', 'TRT', T='tack_sheet', R='rubber')
item('set_chest', 'Spring Chestplate', 'Part of the Spring Set.', type='gear', new=True)
craft('set_chest', 'T T/RTR', T='tack_sheet', R='rubber')
item('set_legs', 'Spring Leggings', 'Part of the Spring Set.', type='gear', new=True)
craft('set_legs', 'TRT/S S', T='tack_sheet', R='rubber', S='toy_spring')
item('set_boots', 'Spring Boots', 'Part of the Spring Set. They have springs under the soles.', type='gear', new=True)
craft('set_boots', 'T T/S S', T='tack_sheet', S='toy_spring')
item('tools_kit_1', 'Tack Steel Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
craft('tools_kit_1', 'TTT/ R ', T='tacksteel', R='bean_rope')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Graphite.')

# --- fire and brass, with the fire from the kiln ---
machine('heat', 'create:blaze_burner', 'Goes under a Basin. Right-click it with coal so the Mixer above can melt metal.')
craft('create:blaze_burner', 'S S/SHS', S='create:iron_sheet', H='kiln_heart', note='New recipe: comes out lit, no Blaze and nothing from the Nether')
make('smelt', 'create:zinc_ingot', 'create:raw_zinc', note='Create, usual recipe')
make('heat', 'create:brass_ingot*2', 'mc:copper_ingot*1', 'create:zinc_ingot*1', note='Create, usual recipe')
item('hot_glue', 'Hot Glue', 'Glue that also holds metal. For tools, the Healing Flask and the portal.', new=True)
make('heat', 'hot_glue*2', 'glue*2')
item('black_steel', 'Black Steel', 'Tack Steel with Graphite. Very hard, for hooks and blades.', new=True)
make('heat', 'black_steel*4', 'tacksteel*4', 'graphite*2', 'kiln_coal*1')
item('black_rubber', 'Black Rubber', 'Rubber with Kiln Coal. Tougher rubber for armor upgrades.', new=True)
make('heat', 'black_rubber*4', 'rubber*4', 'kiln_coal*1')

# --- pencils ---
item('lead_mix', 'Pencil Mix', 'Press it in a Basin to get Pencil Lead.', new=True)
make('mix', 'lead_mix*2', 'graphite*2', 'clay_lump*1')
item('pencil_lead', 'Pencil Lead', 'A thick black stick. It lets metal slide. For weapons, tools and Mechanical Crafters.', new=True)
make('compact', 'pencil_lead', 'lead_mix')

# --- into the toy shelf and the painting ---
item('grappling_hook', 'Grappling Hook', 'Click a wall or a tree and it pulls you there. You need it to reach the Toy Shelf.', type='gear', new=True)
craft('grappling_hook', ' TB/ RT/GW ', T='pike_teeth', B='black_steel', R='bean_rope', G='create:brass_ingot', W='wood_wheel', note='Works like worldkeepers:hook_line today')
item('paint_remover', 'Paint Remover', 'Washes the dry paint off the door of the Giant Painting.', type='key', new=True)
make('heat', 'paint_remover', 'pine_heartwood*2', 'graphite*1', 'kiln_coal*1', 'mc:glass_bottle*1')
item('spirit_level', 'Safety Rope', 'Wear it. If a hit throws you off an island, it pulls you back.', type='gear')
craft('spirit_level', ' R /RSR/ W ', R='bean_rope', S='toy_motor', W='wood_wheel')
item('two_cup_flask', 'Healing Flask', 'Wear it. When your health is low, it heals you a little every five seconds.', type='gear')
craft('two_cup_flask', ' S /BGB', S='toy_motor', B='mc:glass_bottle', G='hot_glue')

# --- levels 2 to 4: more of the last things, something gathered, something from a dungeon ---
# The weapon goes the way of the mechanic: springs, black steel, motors.
item('weapon_up_2', 'Spring Weapon Level 2', 'Use it at a forge with your Spring Weapon.', new=True)
craft('weapon_up_2', 'SBS/ B / T ', S='toy_spring', B='black_steel', T='tacksteel')
upgrade('weapon', 2, 'weapon_up_2', 'Your first hit on every enemy counts twice.')
item('weapon_up_3', 'Spring Weapon Level 3', 'Use it at a forge with your Spring Weapon.', new=True)
craft('weapon_up_3', 'SBS/BMB/ S ', S='toy_spring', B='black_steel', M='toy_motor')
upgrade('weapon', 3, 'weapon_up_3', 'Your hit bounces to a second nearby enemy at half strength.')
item('weapon_up_4', 'Spring Weapon Level 4', 'Use it at a forge with your Spring Weapon.', new=True)
craft('weapon_up_4', 'BLB/MSM/SBS', S='toy_spring', B='black_steel', M='toy_motor', L='pencil_lead')
upgrade('weapon', 4, 'weapon_up_4', 'After a hit from the air you attack faster for three seconds.')
# The armor goes the way of the Rope Islands: rubber, beans, fish, and later paint.
item('armor_up_2', 'Spring Armor Level 2', 'Use it at a forge, one for each piece of Spring Armor.', new=True)
craft('armor_up_2', 'RPR/B B/ R ', R='rubber', P='bean_rope', B='black_rubber')
upgrade('armor', 2, 'armor_up_2', 'Hits push you only half as far, so you stay on your island.')
item('armor_up_3', 'Spring Armor Level 3', 'Use it at a forge, one for each piece of Spring Armor.', new=True)
craft('armor_up_3', 'BPB/T T/BP ', B='black_rubber', P='bean_rope', T='pike_teeth')
upgrade('armor', 3, 'armor_up_3', 'Glue and paint no longer slow you down.')
item('armor_up_4', 'Spring Armor Level 4', 'Use it at a forge, one for each piece of Spring Armor.', new=True)
craft('armor_up_4', 'BOB/PTP/BOB', B='black_rubber', P='bean_rope', T='pike_teeth', O='old_paint')
upgrade('armor', 4, 'armor_up_4', 'Land on an enemy\'s head to hurt it and bounce back up.')

# --- level 5: big recipes with a miniboss drop, the set is maxed out before the final boss ---
machine('bigcraft', 'create:mechanical_crafter', 'Crafts big items. One for each part, all arrows toward the last one. Right-click the front to put a part in.')
craft('create:mechanical_crafter*8', ' T /CBC/ L ', T='mc:crafting_table', C='firstmark:signal_crystal', B='create:brass_casing', L='pencil_lead', note='New recipe. 16 crafters are enough for every big recipe of this world')
item('weapon_up_5', 'Spring Weapon Level 5', 'Use it at a forge with your Spring Weapon. This is the last level.', new=True)
big('weapon_up_5', ' B /SBS/BLB/MKM/SMS', S='toy_spring', B='black_steel', M='toy_motor', L='pencil_lead', K='twin_key', note='Looks like a sword with the Winding Key in its handle')
upgrade('weapon', 5, 'weapon_up_5', 'Big enemies and bosses take more damage from you.')
item('armor_up_5', 'Spring Armor Level 5', 'Use it at a forge, one for each piece of Spring Armor. This is the last level.', new=True)
big('armor_up_5', 'B   B/BPVPB/OTOTO/ BPB ', B='black_rubber', P='bean_rope', T='pike_teeth', O='old_paint', V='living_paint', note='Looks like a vest')
upgrade('armor', 5, 'armor_up_5', 'One hit in eight springs back at the enemy and does nothing to you.')

# --- better tools ---
item('tools_kit_2', 'Pencil Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'LBL/ M ', L='pencil_lead', B='black_steel', M='toy_motor')
upgrade('tools', 2, 'tools_kit_2', 'Your pickaxe digs three by three blocks at once. Sneak to dig only one.')
item('tools_kit_3', 'Sticky Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'BOB/GMG', B='black_steel', O='old_paint', G='hot_glue', M='toy_motor')
upgrade('tools', 3, 'tools_kit_3', 'Everything you mine or chop flies into your bag, so nothing falls into the clouds.')

# --- the arm that calls the boss ---
item('arm_plates', 'Arm Plates', 'First part of the Iron Arm, the outside. Mining, wood and the Giant Painting.', new=True)
craft('arm_plates*2', 'SPS/ H ', S='tack_sheet', P='old_paint', H='hard_board')
item('arm_ropes', 'Arm Ropes', 'Second part of the Iron Arm. Pulls the fingers. Farming and fishing.', new=True)
craft('arm_ropes', 'TRT/ R ', T='pike_teeth', R='bean_rope')
item('arm_motor', 'Arm Motor', 'Third part of the Iron Arm. The Toy Shelf and Clock Brass from the Clock Museum.', new=True)
craft('arm_motor', ' K /SCS/ B ', K='twin_key', S='toy_motor', C='museum:afterbrass', B='black_steel')
item('iron_arm', 'Iron Arm', "Lay it on the altar in the Giant's Yard. The Iron Giant comes to get it.", type='summon', new=True)
big('iron_arm', ' P B /MRLBB/ P B ', P='arm_plates', M='arm_motor', R='arm_ropes', L='living_paint', B='create:brass_ingot', note='Looks like an arm: motor in the shoulder, four brass fingers. Takes 9 crafters')
item('beans_on_a_rung', 'Bean Stew', 'Eat it before the fight to jump higher for three minutes and clear the giant\'s rings.', type='food')
make('cook', 'beans_on_a_rung', 'ladder_beans*2', 'fd:tomato*1', 'fd:onion*1')

# --- the portal ---
item('portal_beam', 'Portal Beam', 'Twelve of them make the frame.', type='block', new=True)
make('compact', 'portal_beam*4', 'giant_scrap*2', 'hard_board*2', 'hot_glue*1')
item('portal_gear', 'Portal Gear', 'Goes into the four corners. Sea Amber from the Clock Museum makes it glow.', type='block', new=True)
big('portal_gear*4', '  T  / BSB /TSAST/ BSB /  T  ', T='tacksteel', B='create:brass_ingot', S='giant_scrap', A='museum:sea_amber')
item('sun_key', 'Sun Key', 'Opens the portal to the Buried Sun, a hot cave with fire and ice.', type='key', new=True)
craft('sun_key', ' H /KCK/ B ', H='kiln_heart', K='kiln_coal', C='master_rivet', B='create:brass_ingot')
item('road_key', 'Road Key', 'Opens the portal to the Walking Town, a town on legs.', type='key', new=True)
craft('road_key', ' R /WCW/ B ', R='wood_wheel', W='mc:white_wool', C='master_rivet', B='create:brass_ingot', note='Any color of wool')
item('dream_key', 'Dream Key', 'Opens the portal to the Dream Kingdom, where everybody sleeps.', type='key', new=True)
craft('dream_key', ' D /FCF/ B ', D='mc:white_bed', F='mc:feather', C='master_rivet', B='create:brass_ingot', note='Any color of bed')
for to, key, name in (('buried_sun', 'sun_key', 'Sun Key'), ('last_migration', 'road_key', 'Road Key'), ('sleeping_kingdom', 'dream_key', 'Dream Key')):
    portal('The Three Worlds Portal', to, 'GBBBG/B...B/B...B/B...B/GBBBG', light=key, G='portal_gear', B='portal_beam',
           how=f'Build it once in the Workshop, five wide and five high. Click it with the {name}. You keep the key.')

# --- getting around, see travel.py ---
item('travel_stone', 'Travel Stone', 'Hold it and pick a lit Waystation in this world on the map. Stand still for two seconds to travel there.', type='gear', new=True)
craft('travel_stone', ' A /TRT/ G ', A='museum:sea_amber', T='tacksteel', R='firstmark:return_stone', G='graphite')

# --- the biggest backpack, see storage.py ---
item('backpack_up_3', 'Tack Steel Backpack Upgrade', 'Put it on your backpack at the forge. It will have 99 slots and 6 extras. The biggest one.', type='gear', new=True)
craft('backpack_up_3', 'T T/RBR/T T', T='tack_sheet', R='rubber', B='bean_rope')

# --- the best storage, see storage.py ---
item('tack_chest', 'Tack Steel Chest', 'Has 108 slots. Put two side by side for a double chest with 216 slots. The biggest one.', type='storage', new=True)
craft('tack_chest', 'PTP/TCT/PTP', P='pine_board', T='tack_sheet', C='museum:brass_chest')
item('toms:adv_wireless_terminal', 'Advanced Wireless Terminal', 'Opens your storage from anywhere, in every world, without a beacon. Sneak and right-click your terminal once, so it knows which one is yours.', type='storage')
craft('toms:adv_wireless_terminal', ' C /TWT/GMG', C='master_rivet', T='tack_sheet', W='toms:wireless_terminal', G='graphite', M='toy_motor', note="Tom's Simple Storage, with our Tack Steel. The Workshop Core does what the beacon did")

# --- the best farm there is, see farming.py ---
item('tack_watering_can', 'Tack Steel Watering Can', 'Hold right-click to speed up growth over 7 by 7 blocks. The best one.', type='farm', new=True)
craft('tack_watering_can', 'T  /TCT/ R ', T='tack_sheet', C='museum:brass_watering_can', R='rubber')
item('tack_sprinkler', 'Tack Steel Sprinkler', 'Put it next to water. It waters 13 by 13 blocks by itself. The best one.', type='farm', new=True)
craft('tack_sprinkler', ' T /TCT/ R ', T='tack_sheet', C='museum:brass_sprinkler', R='rubber')
item('tack_tiller', 'Tack Steel Tiller', 'One click tills 7 by 7 blocks. The best one.', type='farm', new=True)
craft('tack_tiller', 'KKK/ C ', K='black_steel', C='museum:brass_tiller')
item('tack_sickle', 'Tack Steel Sickle', 'One click harvests and replants 7 by 7 blocks. The best one.', type='farm', new=True)
craft('tack_sickle', ' KK/  K/ C ', K='black_steel', C='museum:brass_sickle')
item('tack_harvester', 'Tack Steel Crop Harvester', 'Harvests 17 by 17 blocks all by itself. Put a chest next to it. The best one.', type='farm', new=True)
craft('tack_harvester', 'TST/GCG/TRT', T='tack_sheet', S='tack_sickle', G='create:cogwheel', C='museum:brass_harvester', R='rubber')

# --- the people ---
person('spare', 'Spare', 'the brass robot', 'The kitchen of the Workshop House', was='SPARE')
person('huff', 'Huff', 'the talking bellows', 'The forge in the Workshop House', was='HUFF')
person('bert', 'Bert', 'the scarecrow', 'The bean garden beside the house', was='LAST BUT ONE')
person('hal', 'Hal', 'the crane keeper', 'The jetty beside the house, under his crane', was='Halyard')
person('margie', 'Margie', 'the painter', 'The painting room in the Workshop House', was='Margin')

# --- the main quests, in order ---
quest('house', 'Welcome to the Workshop', 'spare', 'A visitor! Pick any bed you like. Then make a map, please. The last visitor had no map, and we never found his shoes.',
      [('Check out the forge, kitchen and machine room in the house.', ''), ('Get Glue from a Gluepot. Craft the Workshop Map and right-click it.', 'glue world_map')], 30, 'A bed, and Paper for the map before you start')
quest('mixer', 'The First Machines', 'spare', 'All our machines are broken. You build new ones and I\'ll hold the ladder. I\'m very good at holding ladders.',
      [('Craft a Basin with Good Clay from Kiln Mites, and put a Mechanical Mixer above it.', 'create:basin create:mechanical_mixer'), ('Wash Dusty Tacks, mix them with Firstmark Steel and melt the mix into Tack Steel.', 'tacksteel'), ('Build a Mechanical Saw and cut Pine Boards.', 'create:mechanical_saw pine_board')], 50, 'A Whisk and a Cogwheel, before you start')
quest('level1', 'Springs in Your Boots', 'huff', 'Hhhff! Sorry, I\'m a bellows. I breathe loudly. Your boots and weapon need springs, and broken toys are full of them. Then you go boing!',
      [('Search the Toy Dump for Broken Toys and pull the springs out.', 'broken_toy toy_spring'), ('Mix Glue with Good Clay to get Rubber, and with Ladder Beans to get Bean Rope.', 'rubber bean_rope'), ('Craft the Spring Weapon, the full Spring Armor set and the Tack Steel Tool Upgrade.', 'weapon1 armor1 tools1')], 50)
quest('kiln', 'A Better Fire', 'huff', 'I blow and blow, but my fire is too weak for Brass. The Burning Kiln has one that never goes out. Sadly, a monster sits in it.',
      [('Beat the Kiln Monster in the Burning Kiln.', 'beat:kiln')], 80, '1 skill point. Use one Kiln Heart for your Blaze Burner. Keep the other one', points=1)
quest('brass', 'Real Brass', 'spare', 'You have the fire! Put it under the Basin, please. Keep it off my carpet. Now we can make Brass. I\'m made of it myself.',
      [('Craft a Blaze Burner from the Kiln Heart and put it under your Basin.', 'create:blaze_burner'), ('Mine Graphite on the Paper Islands. Then melt Brass, Black Steel and Black Rubber.', 'graphite create:brass_ingot black_steel black_rubber'), ('Upgrade your weapon and armor to level 2 at the forge.', 'weapon2 armor2')], 55, "Goggles that show how fast your machines turn")
quest('shelf', 'The Toy Shelf', 'hal', 'I kept the toys up there tidy for years. Now the Wind-Up Soldier throws me out every time. There is no bridge, so take a hook.',
      [('Catch a Tack Pike from the edge of an island. Cut it up for Pike Teeth.', 'tack_pike pike_teeth'), ('Craft the Grappling Hook and try it on Hal\'s crane beside the house.', 'grappling_hook'), ('Beat the Wind-Up Soldier on the Toy Shelf.', 'beat:shelf')], 85, '1 skill point for your first time in this dungeon', points=1)
quest('motors', 'Motors and Pencils', 'huff', 'Toy Motors! Pencils! Black Rubber! Let me take one deep breath. Hhhff. Now your weapon goes up two levels and your boots won\'t stick to paint.',
      [('Press Pencil Lead from Graphite and Good Clay.', 'pencil_lead'), ('Bring your weapon to level 4 and your armor to level 3 at the forge.', 'weapon3 weapon4 armor3'), ('Put the Pencil Tool Upgrade on your tools at the forge.', 'tools2')], 55)
quest('painting', 'My Painting Is Alive', 'margie', 'I painted a lovely field. Then the paint stood up and painted the door shut. My teacher never told me about this!',
      [('Make Paint Remover and clean the door of the Giant Painting.', 'paint_remover'), ('Beat the Paint Monster in the Giant Painting.', 'beat:painting')], 85, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'The Best Gear in the House', 'huff', 'A Winding Key and Living Paint! Quick, bring your gear, before I get too excited and blow the fire out. After this, only the giant is left.',
      [('Craft 16 Mechanical Crafters. A big recipe needs one for every part.', 'create:mechanical_crafter'), ('Upgrade your weapon and armor to level 5 at the forge.', 'weapon5 armor4 armor5'), ('Put the Sticky Tool Upgrade on your tools at the forge.', 'tools3')], 65)
quest('arm', 'The Missing Arm', 'spare', 'The Iron Giant has one arm and he\'s in a very bad mood. If we build the other arm, he\'ll come get it. That\'s the plan.',
      [('Make the three parts: Arm Plates, Arm Ropes and Arm Motor.', 'arm_plates arm_ropes arm_motor'), ('Craft the Iron Arm in nine Mechanical Crafters. Its picture shows every part.', 'iron_arm')], 70)
quest('giant', 'The Iron Giant', 'hal', 'I see his yard from my crane. He throws an anvil, then a ring spreads across the floor. Jump! I\'ll shout when I see it coming.',
      [("Lay the Iron Arm on the altar in the Giant's Yard.", 'beat:yard')], 120, '1 skill point, 5 Workshop Cores and his scrap', points=1)
quest('portal', 'One Door, Three Keys', 'spare', 'Our door leads to three worlds: a hot one, one that walks and one that sleeps. Start wherever you like. I\'ll keep your bed ready.',
      [('Build the Three Worlds Portal from Portal Beams and Portal Gears.', 'portal_beam portal_gear'), ('Craft the Travel Stone, so that you never get lost.', 'travel_stone'), ('Craft the Sun Key, the Road Key or the Dream Key and click the portal.', '')], 60, 'The way to three new worlds')

# --- class and side quests ---
quest('storage', 'The Long Arm', 'hal', 'My crane reaches everything in the Workshop. You should be able to reach your chests from any world.',
      [('Craft an Advanced Wireless Terminal with a Workshop Core from the Iron Giant.', 'toms:adv_wireless_terminal'),
       ('Sneak and right-click your terminal to link it. Right-click the handheld terminal in another world.', '')],
      35, 'Two Tack Steel Chests and a free pull on the Weapon Banner', kind='side')
quest('trial', 'Three in a Row', 'huff', 'One skill is nice. Three skills in a row? That\'s music! Show me and I\'ll teach you something extra.',
      [('Hit one enemy with three different skills in ten seconds. Do it five times.', '')], 35, '1 skill point', kind='class', points=1)
quest('beans', 'Beans up to the Sky', 'bert', 'I\'m a scarecrow, so the birds stay away. The Gluepots don\'t. Plant some beans with me and half this garden is yours.',
      [('Put a Tack Steel Sprinkler in the garden by the house.', 'tack_sprinkler'), ('Grow eight Ladder Beans in the garden by the house.', 'ladder_beans'), ('Make Bean Stew.', 'beans_on_a_rung')], 35, 'Tomato seeds, Onions and your own garden bed. The stew helps against the Iron Giant', kind='side')
quest('cloud_fish', 'Fishing in the Clouds', 'hal', 'Yes, I fish in the clouds. No, I\'m not crazy. Something down there has teeth and bites through every line I own.',
      [('Catch three Tack Pikes from the edge of any island.', 'tack_pike')], 35, 'Eight Bean Rope, enough for a Safety Rope and a Grappling Hook, and Lucky Bait', kind='side')
quest('pencils', 'Three Big Pencils', 'margie', 'I left my pencils on the Paper Islands. All three. You can\'t miss them. They\'re as tall as trees.',
      [('Find the three Giant Pencils on the Paper Islands.', '')], 35, 'Eight Graphite and dye in every color', kind='side')

tip('If you fall into the clouds, you land back where you last stood. You lose nothing.')
tip('Glowing red rings hang on the Toy Shelf. The Grappling Hook holds on to them.')
tip('The painted-over door shows a small picture of the Paint Remover.')
tip('The giant has only one arm. The altar shows a faint outline of the missing arm.')
