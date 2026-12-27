from plan import *
world('false_heaven', 10, 6, 'The Sky City', was='The False Heaven',
      look='A white and gold city on clouds, with gardens, bells and floating marble.',
      problem='The Sky Queen rules the city. Her stone statues attack anyone who shows up.',
      boss='The Sky Queen', guide='Patience, the gardener at the city gate')

# --- places, from outside to inside ---
place('town', 'Sky City Town', 'town', 0, [], 'Safe. You can use the forge, kitchen and garden beds.', was='Everwell')
place('gardens', 'The White Gardens', 'small', 1, ['topiary_lion', 'still_lamb'], 'Sky Berries grow here and Still Lambs graze. Watch out for lions carved from hedges.', was='The Lawns')
place('fountain', 'The Wishing Fountain', 'small', 1, ['fountain_carp'], 'A fountain as big as a lake. Harp Rays swim here.', was='The Wishing Rim')
place('broken_stairs', 'The Broken Stairs', 'small', 1, ['chipped_cherub', 'faller'], 'Stairs down the windy cliff to the Sky Gold. Loose stones fall when you stand on them, so keep moving.', was='The Rim')
place('sewing_house', 'The Sewing House', 'small', 1, ['gold_mender', 'gilder'], 'Three floors and an attic to search. Unfinished coats hang on stands and lie in baskets, and Gold Menders guard them.', was='The Gilded House')
place('banquet', 'The Banquet Hall', 'dungeon', 1, ['banquet_guest', 'banquet_hound'], 'A long hall full of angry guests. The chests stand under the tables.', boss='The Party Host', trick='His guests stand up again and again. Hit him while he lifts his glass and they all fall down.', was='The Stopped Banquet, The Host')
place('vault', 'The Gold Vault', 'dungeon', 2, ['warder', 'halo'], 'Gold rooms full of chests. Warders shut the doors. Break their lantern to get through. Hit Halos first because they protect other enemies.', need='vault_key', boss='The Vault Keeper', trick='She slams a big stamp on the floor. Run away from it, then hit her while it is stuck.', was='The House of Audit, Obedience Strake')
place('bell_tower', 'The Bell Tower', 'dungeon', 3, ['faller', 'chipped_cherub', 'halo'], 'It sits on a windy cloud with no bridge to it. During the fight, the floors break one by one.', need='sky_wings', boss='The Bell Keeper', trick='He slides at you. Stand in front of a pillar and dodge so he hits it and gets stuck.', was='The Falling Tower, Thankful Rudd')
place('white_dome', 'The White Dome', 'boss', 5, ['warder'], 'The tallest building in the city. The altar is in the middle under the open roof.', need='sky_bell', boss='The Sky Queen', trick='She lifts her iron arms for a big hit. Hit her fast and she drops them.', was='Quorum House, Prudence Arkwright in The Iron Frame')

# --- what you gather ---
raw('bell_metal_scrap', 'Raw Bell Metal', 'ore', 'Mine it from the brown veins in the cliffs around the town.')
raw('hanging_stone', 'Floating Marble', 'ore', 'Mine the white rocks that float beside the Broken Stairs. The pieces float up, so stand on top.', where='broken_stairs')
raw('raw_sky_gold', 'Raw Sky Gold', 'ore', 'Mine it at the bottom of the Broken Stairs. It shines so you can spot it from above.', where='broken_stairs', need='tools1', new=True)
raw('waitfruit', 'Sky Berry', 'crop', 'Pick it from the bushes in the White Gardens. Plant one and you get your own bush.', where='gardens')
raw('harp_ray', 'Harp Ray', 'fish', 'Fish in the Wishing Fountain with the Midas Fishing Rod. Other rods are too weak.', where='fountain', need='tide:midas_fishing_rod')
raw('stillwool', 'Cloud Wool', 'drop', 'From Still Lambs, the white sheep in the gardens. Use shears and they stay alive.', where='gardens')
raw('stone_feather', 'Stone Feather', 'drop', 'From Chipped Cherubs, the small flying statues at the Broken Stairs.', where='broken_stairs', new=True)
raw('gold_thread', 'Golden Thread', 'drop', 'From Gold Menders, the thin statues that sew in the Sewing House.', where='sewing_house')
raw('unfinished_coat', 'Unfinished Coat', 'scavenge', 'Search the clothes stands and baskets on every floor of the Sewing House. Each one holds 1 coat. You need 5 in all.', where='sewing_house', new=True)
raw('damask_napkin', 'White Silk', 'loot', 'In the chests of the Banquet Hall, two or three in each.', where='banquet')
raw('silver_spoon', 'Silver Spoon', 'loot', 'In the chests of the Banquet Hall, two or three in each.', where='banquet', new=True)
raw('vault_key_half', 'Broken Vault Key', 'miniboss', 'The Party Host drops it. Repair it to open the Gold Vault.', where='banquet', new=True)
raw('halo_wire', 'Halo Wire', 'loot', 'In the chests of the Gold Vault, two or three in each.', where='vault')
raw('wind_stone', 'Wind Stone', 'miniboss', 'The Vault Keeper drops 6, twice what you need: for the Sky Wings, your armor and the Palace Key.', where='vault', new=True)
raw('street_bell', 'Small Bell', 'loot', 'In the chests of the Bell Tower, two in each.', where='bell_tower')
raw('great_clapper', 'Bell Clapper', 'miniboss', 'The Bell Keeper drops 4, twice what you need: for your weapon and the Sky Bell. It makes a bell ring.', where='bell_tower')
raw('held_breath', 'Sky Core', 'boss', 'The Sky Queen drops 4. Keep one. You\'ll need it at the very end. Call her again for more.', where='white_dome')
raw('frame_arm', "Queen's Iron", 'boss', "The Sky Queen's iron armor breaks into 6 of them, enough for the whole portal.", where='white_dome')

# --- first steps ---
item('world_map', 'Sky City Map', 'Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every dungeon, the boss and the portal.', type='gear', new=True)
craft('world_map', 'PPP/PMP/PPP', P='mc:paper', M='bell_metal_scrap')
item('standing_rain', 'Sky Berry Juice', 'Drink it and you fall slowly for 45 seconds. Good on the Broken Stairs.', type='food')
loose('standing_rain', 'waitfruit*2', 'mc:glass_bottle*1')

# --- the metals ---
item('bell_dust', 'Crushed Bell Metal', 'Melt it with copper to get Bell Metal.', new=True)
make('crush', 'bell_dust*2', 'bell_metal_scrap')
item('bell_metal', 'Bell Metal', 'The metal of this world. For gear, the big bell and the portal key.')
make('heat', 'bell_metal*2', 'bell_dust*2', 'mc:copper_ingot*1')
item('sky_gold', 'Sky Gold', 'The second metal of this world. For weapon levels, tools, wings, keys and the big bell.', new=True)
make('superheat', 'sky_gold*2', 'raw_sky_gold*2', 'mc:gold_ingot*1', 'seventh_expedition:battle_sulfur*1')
item('sky_gold_sheet', 'Sky Gold Sheet', 'Thin and light. For tools, wings and lamps.', new=True)
make('press', 'sky_gold_sheet', 'sky_gold')

item('ringing_metal', 'Ringing Metal', 'Bell Metal with silver in it. It rings when it hits. For weapon levels and tools.', new=True)
make('superheat', 'ringing_metal*2', 'bell_metal*2', 'silver_spoon*1')

# --- marble, cloth and thread ---
item('marble_plate', 'Marble Plate', 'For the bell mold and the stand of the Sky Bell.', new=True)
make('saw', 'marble_plate*4', 'hanging_stone')
item('marble_dust', 'Marble Dust', 'It rubs metal clean. For Bell Polish.')
make('crush', 'marble_dust*2', 'hanging_stone')
item('sky_cloth', 'Sky Cloth', 'Light and very strong. For armor levels and wings.', new=True)
craft('sky_cloth*4', 'WSW/ T /WSW', W='stillwool', S='damask_napkin', T='gold_thread')
item('glow_thread', 'Glowing Thread', 'Golden Thread that glows after a fan blows ghost fire over it. For the bell rope and lamps.', new=True)
make('haunt', 'glow_thread', 'gold_thread')

# --- the set of this world, level 1. The weapon is metal, the armor is coats one finds, wool and stone feathers ---
gearset('Angel', weapon='The higher you are above your enemy, the harder you hit.',
        armor='Go ten seconds without getting hit and the next hit does half damage.',
        home='Made for statues and the wind: stone enemies take more damage from you, and no wind can push you.', was='Seraphic and Waiting Coat')
item('set_weapon', 'Angel Weapon', 'Your class weapon in Bell Metal: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' B / B / T ', B='bell_metal', T='gold_thread', note='This is the sword. Every other weapon of the set has its own recipe.')
item('coat_piece', 'Coat Piece', 'Soft, warm and half sewn already. For the Angel Armor and its second level.', new=True)
make('cut', 'coat_piece*2', 'unfinished_coat')
item('set_helmet', 'Angel Helmet', 'Part of the Angel Set.', type='gear', new=True)
craft('set_helmet', 'PFP', P='coat_piece', F='stone_feather')
item('set_chest', 'Angel Chestplate', 'Part of the Angel Set.', type='gear', new=True)
craft('set_chest', 'P P/FWF', P='coat_piece', W='stillwool', F='stone_feather')
item('set_legs', 'Angel Leggings', 'Part of the Angel Set.', type='gear', new=True)
craft('set_legs', 'PFP/W W', P='coat_piece', W='stillwool', F='stone_feather')
item('set_boots', 'Angel Boots', 'Part of the Angel Set.', type='gear', new=True)
craft('set_boots', 'P P/F F', P='coat_piece', F='stone_feather')
item('tools_kit_1', 'Bell Metal Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
craft('tools_kit_1', 'BBB/ T ', B='bell_metal', T='gold_thread')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Raw Sky Gold.')
item('tide:midas_fishing_rod', 'Midas Fishing Rod', 'The only rod that is strong enough for Harp Rays.', type='gear')
craft('tide:midas_fishing_rod', '  G/ GT/R T', G='sky_gold', T='gold_thread', R='mc:stick', note='Tide, with our gold')
item('harp_string', 'Harp String', 'It never breaks. For armor levels and the bell rope.', new=True)
make('cut', 'harp_string*2', 'harp_ray')
item('bell_polish', 'Bell Polish', 'Sky Berries clean old metal. Marble Dust polishes it to a shine. For your weapon and the Bell Clapper.', new=True)
make('mix', 'bell_polish', 'waitfruit*3', 'marble_dust*2')

# --- the key to the vault ---
item('vault_key', 'Vault Key', 'Opens the Gold Vault. The door shows a picture of it.', type='key', new=True)
craft('vault_key', 'K /GT/G ', K='vault_key_half', G='sky_gold', T='gold_thread')

# --- the weapon goes the way of the bell maker: mine, melt with silver, wire, polish, bells ---
item('weapon_up_2', 'Angel Weapon Level 2', 'Use it at a forge with your Angel Weapon.', new=True)
craft('weapon_up_2', '  R/BR /SB ', R='ringing_metal', B='bell_metal', S='sky_gold')
upgrade('weapon', 2, 'weapon_up_2', 'You take a third of each hit\'s damage eight seconds later. Land a strong hit first to cancel that damage.')
item('weapon_up_3', 'Angel Weapon Level 3', 'Use it at a forge with your Angel Weapon.', new=True)
craft('weapon_up_3', ' HR/SRH/RS ', R='ringing_metal', S='sky_gold', H='halo_wire')
upgrade('weapon', 3, 'weapon_up_3', 'A strong hit makes a gust of wind that can blow small enemies off the edge.')
item('weapon_up_4', 'Angel Weapon Level 4', 'Use it at a forge with your Angel Weapon.', new=True)
craft('weapon_up_4', 'PHR/SRH/RSB', R='ringing_metal', S='sky_gold', H='halo_wire', P='bell_polish', B='street_bell')
upgrade('weapon', 4, 'weapon_up_4', 'A strong hit in the air throws you up again, so you can stay in the sky.')
item('weapon_up_5', 'Angel Weapon Level 5', 'Use it at a forge with your Angel Weapon. This is the last level.', new=True)
big('weapon_up_5', 'S   S/SR RS/HRCRH/ RBR /  B  ', R='ringing_metal', S='sky_gold', H='halo_wire', B='street_bell', C='great_clapper', note='Five wide, five high, in the shape of two wings')
upgrade('weapon', 5, 'weapon_up_5', 'Each strong hit calls down a beam of light on the enemy.')

# --- the armor goes the way of the tailor: find coats, shear, sew with silk, fish for strings, wire, wind ---
item('armor_up_2', 'Angel Armor Level 2', 'Use it at a forge, one for each piece of Angel Armor.', new=True)
craft('armor_up_2', 'P P/FCF/ C ', P='coat_piece', C='sky_cloth', F='stone_feather')
upgrade('armor', 2, 'armor_up_2', 'You are so light that loose stones no longer fall under your feet.')
item('armor_up_3', 'Angel Armor Level 3', 'Use it at a forge, one for each piece of Angel Armor.', new=True)
craft('armor_up_3', 'CHC/FCF/ H ', C='sky_cloth', F='stone_feather', H='harp_string')
upgrade('armor', 3, 'armor_up_3', 'You no longer take fall damage.')
item('armor_up_4', 'Angel Armor Level 4', 'Use it at a forge, one for each piece of Angel Armor.', new=True)
craft('armor_up_4', 'CLC/H H/CLC', C='sky_cloth', H='harp_string', L='halo_wire')
upgrade('armor', 4, 'armor_up_4', 'You climb twice as fast with the Sky Wings.')
item('armor_up_5', 'Angel Armor Level 5', 'Use it at a forge, one for each piece of Angel Armor. This is the last level.', new=True)
craft('armor_up_5', 'CLC/HWH/CLC', C='sky_cloth', H='harp_string', L='halo_wire', W='wind_stone')
upgrade('armor', 5, 'armor_up_5', 'You heal as long as your feet are off the ground.')

# --- better tools ---
item('tools_kit_2', 'Sky Gold Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'PGP/ H ', P='sky_gold_sheet', G='sky_gold', H='halo_wire')
upgrade('tools', 2, 'tools_kit_2', 'You can mine blocks that are three steps farther away.')
item('tools_kit_3', 'Ringing Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'RBR/ H / G ', R='ringing_metal', B='street_bell', H='halo_wire', G='sky_gold')
upgrade('tools', 3, 'tools_kit_3', 'You mine at full speed even when your feet are off the ground.')

# --- the wings, needed for the Bell Tower ---
item('sky_wings', 'Sky Wings', 'Hold jump after jumping to glide. Look up to climb. You\'ll need these to reach the Bell Tower.', type='gear', new=True)
big('sky_wings', 'F     F/FCGMGCF/FCCWCCF/ F   F ', F='stone_feather', C='sky_cloth', G='sky_gold_sheet', M='borrowed_moon:moonstone', W='wind_stone', note='Seven wide, four high. Takes the place of any glider you have')

# --- the Sky Bell, part 1: the bell itself. Hunting, mining and pouring ---
item('bell_mold', 'Bell Mold', 'A large bell mold lined with Cloud Wool and covered in marble. Pour Liquid Bell Metal into it.', new=True)
big('bell_mold', '  MMM  / M W M / M W M / M W M /M  W  M/M WWW M/MMMMMMM', M='marble_plate', W='stillwool', note='Seven wide, seven high, in the shape of a bell')
item('molten_bell_metal', 'Liquid Bell Metal', 'Hot and liquid. A Spout pours it into the Bell Mold.', new=True)
make('superheat', 'molten_bell_metal', 'bell_metal*4', note='A new liquid. One mix gives one bucket, one mold takes one bucket')
item('bell_body', 'Sky Bell Body', 'Sky Bell part 1 of 4. Mining and Cloud Wool.', new=True)
make('fill', 'bell_body', 'bell_mold', 'molten_bell_metal')

# --- part 2: the beam. Metals of the last three worlds and the vault ---
item('bell_beam', 'Bell Beam', "Sky Bell part 2 of 4. The metals of the last three worlds and Halo Wire.", new=True)
assembly('bell_beam', 'bone_orchard:giantiron_ingot', 'deploy borrowed_moon:staple_iron', 'deploy seventh_expedition:proofsteel', 'deploy halo_wire', 'press', loops=2)

# --- part 3: the rope. Fishing and hunting ---
item('bell_rope', 'Bell Rope', 'Sky Bell part 3 of 4. Fishing, Glowing Thread and Dream Cloth.', new=True)
craft('bell_rope', 'THT/ D /THT', T='glow_thread', H='harp_string', D='sleeping_kingdom:dreamweave')

# --- part 4: the clapper. Miniboss and garden ---
item('shiny_clapper', 'Shiny Clapper', 'Sky Bell part 4 of 4. The Bell Clapper, cleaned with Bell Polish.', new=True)
make('deploy', 'shiny_clapper', 'great_clapper', 'bell_polish')

# --- all four together ---
item('sky_bell', 'Sky Bell', 'Ring it at the altar in the White Dome. The Sky Queen comes.', type='summon', new=True)
big('sky_bell', 'GGGEGGG/P  R  P/P  B  P/P  C  P/P     P/PP   PP/PPP PPP', G='sky_gold', E='bell_beam', R='bell_rope', B='bell_body', C='shiny_clapper', P='marble_plate', note='Seven wide, seven high: the bell hangs on its beam between two marble legs')
item('founders_pie', 'Sky Berry Pie', 'Eat it before the boss: you have six more hearts for five minutes.', type='food')
make('cook', 'founders_pie', 'waitfruit*2', 'fd:pie_crust*1', 'mc:honey_bottle*1')

# --- the portal, the biggest frame so far ---
item('gold_seam', 'Golden Marble', 'Sixteen of them make the frame.', type='block')
craft('gold_seam*4', 'MT/QM', M='hanging_stone', T='gold_thread', Q='frame_arm')
item('clamp', 'Portal Clamp', 'Holds the big frame together. One goes into the middle of each side.', type='block')
craft('clamp*4', 'QA/BW', Q='frame_arm', A='bone_orchard:giantiron_ingot', B='borrowed_moon:staple_iron', W='seventh_expedition:proofsteel')
item('morning_lamp', 'Sky Lamp', 'Goes into the four corners.', type='block')
craft('morning_lamp*2', ' P /TBT/ P ', P='sky_gold_sheet', T='glow_thread', B='street_bell')
item('portal_key', 'Palace Key', 'Click the finished frame with it.', type='key', new=True)
big('portal_key', 'BBB/BCB/BBB/ G / G / GW/ GG', B='bell_metal', C='held_breath', G='sky_gold', W='wind_stone', note='Three wide, seven high, in the shape of a key')
portal('The Palace Portal', 'empty_throne', 'LSSKSSL/S.....S/S.....S/K.....K/S.....S/S.....S/LSSKSSL', light='portal_key', S='gold_seam', K='clamp', L='morning_lamp',
       how='Build the frame anywhere in the Sky City, seven wide and seven high. Then click it with the Palace Key.')

# --- the people ---
person('patience', 'Patience', 'the gardener', 'The city gate, where you arrive', was='Patience Orme')
person('clement', 'Clement', 'the smith', 'The forge on the town square', was='Clement Pugh')
person('tuck', 'Tuck', 'the baker', 'The bakery on the town square', was='Remember Tuck')
person('comfort', 'Comfort', "the Bell Keeper's wife", 'The house with the yellow door on the town square', was='Comfort Rudd')
person('verity', 'Verity', 'the trainer', 'The practice yard behind the forge', was='Verity Knapp')
person('loft', 'Loft', 'the boy with the broken rod', 'The Wishing Fountain', was='Increase Loft')

quest('map', 'Mind the Edge', 'patience', 'Welcome, dear! Watch my roses. And watch your step. It\'s a long way down. Make a map before you set out.',
      [('Mine Raw Bell Metal from the brown veins in the cliffs near the gate.', 'bell_metal_scrap'), ('Craft the Sky City Map and right-click it.', 'world_map')], 80, 'Three Sky Berry Juices, so you fall slowly. The map shows every dungeon and the boss')
quest('metal', 'Harder Than Stone', 'clement', 'Those statues are made of stone. Your weapon won\'t even scratch them. Let\'s make a new one. The Sewing House has thread and unfinished coats. Good for armor!',
      [('Crush Raw Bell Metal and melt it with copper to get Bell Metal.', 'bell_metal'), ('In the Sewing House, beat Gold Menders for Golden Thread and search for five Unfinished Coats.', 'gold_thread unfinished_coat'), ('Craft the Angel Weapon for your class at a crafting table.', 'weapon1')], 120, 'Eight Copper Ingots, before you start')
quest('ready', 'Down the Broken Stairs', 'clement', 'Next you\'ll need Sky Gold from the bottom of the Broken Stairs. The wind down there is awful, so finish those coats first. I built those stairs. They weren\'t broken then.',
      [('Cut coats and add Cloud Wool and Stone Feathers to craft all four Angel Armor pieces.', 'coat_piece stillwool stone_feather armor1'), ('Put on the Bell Metal Tool Upgrade at the forge. Then mine Raw Sky Gold.', 'tools1 raw_sky_gold')], 140, 'Shears for the Cloud Wool, before you start')
quest('banquet', 'The Party Is Over', 'tuck', 'That party never ends. They ate all my bread, and now they throw plates at people. Please send them home.',
      [('Beat the Party Host in the Banquet Hall.', 'beat:banquet')], 200, '1 skill point for your first time in this dungeon', points=1)
quest('vault', 'Spoons, Silk and a Key', 'clement', 'You got spoons and silk at a party? Good! Silver makes metal ring and silk makes armor light. That broken key opens the Gold Vault.',
      [('Make Sky Gold and bring your weapon and your armor to level 2 at the forge.', 'sky_gold weapon2 armor2'), ('Repair the Vault Key with Sky Gold.', 'vault_key'), ('Beat the Vault Keeper in the Gold Vault.', 'beat:vault')], 220, '1 skill point for your first time in this dungeon', points=1)
quest('wire', 'Wire and Strings', 'clement', 'Wire from the vault goes into everything now. Your armor also needs Harp Strings. Only the Midas Fishing Rod is strong enough for that fish.',
      [('Catch Harp Rays in the Wishing Fountain and cut them up for Harp Strings.', 'harp_string'), ('Bring your weapon to level 3 and your armor to level 4 at the forge.', 'weapon3 armor3 armor4'), ('Put the Sky Gold Tool Upgrade on your tools at the forge.', 'tools2')], 160)
quest('wings', 'No Bridge', 'patience', 'The Bell Tower drifted away on its own cloud, and no bridge goes there. A Wind Stone pulls upward. Put it between two wings, dear.',
      [('Craft the Sky Wings.', 'sky_wings'), ('Fly to the Bell Tower. Look up to climb.', '')], 140, 'Four Stone Feathers, before you start')
quest('tower', 'My Husband Up High', 'comfort', 'My husband tends the bells. Since the Queen came, he hasn\'t recognized anyone, even me. Please knock some sense into him. Gently. He has a bad back.',
      [('Beat the Bell Keeper at the top of the Bell Tower.', 'beat:bell_tower')], 240, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'My Best Work', 'clement', 'Two clappers! One for your weapon and one for a bell. A Wind Stone goes in your armor. That\'s the best I can do.',
      [('Upgrade your weapon and armor to level 5 at the forge.', 'weapon4 weapon5 armor5'), ('Put the Ringing Tool Upgrade on your tools at the forge.', 'tools3')], 180)
quest('bell', 'A Bigger Bell', 'comfort', 'He knows my name again! Thank you. The Queen only comes when a big bell rings, so she broke them all. My husband says we can build one.',
      [('Build the Bell Mold and pour Liquid Bell Metal into it.', 'bell_body'), ('Make the Bell Beam and the Bell Rope.', 'bell_beam bell_rope'), ('Clean the second Bell Clapper with Bell Polish.', 'shiny_clapper'), ('Put all four parts together to make the Sky Bell.', 'sky_bell')], 180)
quest('queen', 'Ring for the Queen', 'patience', 'Every statue does what she says. Ring the bell in the White Dome and she has to come. Eat something first, dear.',
      [('Ring the Sky Bell in the White Dome.', 'beat:white_dome')], 340, "1 skill point, 4 Sky Cores and 6 Queen's Iron", points=1)
quest('portal', 'The Way to the Palace', 'patience', 'Listen to how quiet it is! Now the Royal Palace needs you. A chalk drawing came to life there and wants to be king. Build the big portal, dear.',
      [('Craft Golden Marble, Portal Clamps and Sky Lamps for the frame.', 'gold_seam clamp morning_lamp'), ('Build the Palace Portal anywhere in the Sky City and open it with the Palace Key.', 'portal_key')], 160)

quest('trial', 'Ten Statues', 'verity', 'I train everybody here. Statues are slow, so there is no excuse. Show me skill, not luck. If one hits you, start again.',
      [('Beat ten statues in a row with your skills, without being hit.', '')], 80, '1 skill point', kind='class', points=1)
quest('pie', 'Sour Berries', 'tuck', 'Sky Berries are so sour that my face hurts. But in a pie, with honey? People cry. In a good way. Bake me one.',
      [('Pick Sky Berries in the White Gardens.', 'waitfruit'), ('Bake a Sky Berry Pie.', 'founders_pie')], 70, '2 Pie Crusts and 2 Honey Bottles, before you start. Two Sky Berry bushes for your garden. The pie gives you six more hearts for the boss fight', kind='side')
quest('ray', 'Stronger Than My Rod', 'loft', 'A Harp Ray broke my rod. Then it broke my other rod. You look strong. Can you catch one? I want to see its face.',
      [('Craft the Midas Fishing Rod.', 'tide:midas_fishing_rod'), ('Catch a Harp Ray in the Wishing Fountain.', 'harp_ray')], 70, 'You keep it and get two more Harp Rays, for your armor and the Bell Rope', kind='side')
quest('box', 'My Sewing Box', 'comfort', 'The Gold Menders took my sewing box. It\'s in their attic. I can see it from my window. I\'d like it back, please.',
      [('Climb over the roof into the attic of the Sewing House and open the chest.', '')], 70, 'Twelve Golden Threads', kind='side')
quest('lions', 'Lions in the Hedge', 'patience', 'Somebody cut lions out of my hedge. Very pretty, until they started to bite. My poor lambs hide all day.',
      [('Beat five Topiary Lions in the White Gardens. They\'re carved from hedges.', '')], 70, 'Eight Cloud Wool, enough for the Bell Mold', kind='side')

tip('The White Dome is the tallest building. You can see it from every street.')
tip('Loose stones have gold cracks and shake before they fall. White ribbons show where the wind blows.')
tip('The clouds under the city throw you back up when you fall off. It hurts, but you live.')
tip('Until you bring the Sky Bell, a faint outline of it appears on the altar in the White Dome.')
