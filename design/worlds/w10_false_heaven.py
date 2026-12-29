from plan import *
world('false_heaven', 10, 6, 'The Sky City', was='The False Heaven',
      look='A white and gold city on clouds, with gardens and bells.',
      problem='The Sky Queen rules the city. Her stone statues attack every visitor.',
      boss='The Sky Queen', guide='Patience, the gardener at the city gate')

# --- places, from outside to inside ---
place('town', 'Sky City Town', 'town', 0, [], 'Safe. You can use the forge, kitchen and garden beds.', was='Everwell')
place('gardens', 'The White Gardens', 'small', 1, ['topiary_lion', 'still_lamb'], 'Sky Berries grow here and Still Lambs graze. Watch out for hedge lions.', was='The Lawns')
place('fountain', 'The Wishing Fountain', 'small', 1, ['fountain_carp'], 'A fountain as big as a lake. Harp Rays swim here.', was='The Wishing Rim')
place('broken_stairs', 'The Broken Stairs', 'small', 1, ['chipped_cherub', 'faller'], 'Windy stairs down to the Sky Gold. Keep moving, loose stones fall under you.', was='The Rim')
place('sewing_house', 'The Sewing House', 'small', 1, ['gold_mender', 'gilder'], 'Search 3 floors and an attic for Unfinished Coats. Gold Menders guard them.', was='The Gilded House')
place('banquet', 'The Banquet Hall', 'dungeon', 1, ['banquet_guest', 'banquet_hound'], 'A hall full of angry guests. Look for chests under the tables.', boss='The Party Host', trick='His guests keep getting up. Hit him while he lifts his glass and they all fall down.', was='The Stopped Banquet, The Host')
place('vault', 'The Gold Vault', 'dungeon', 2, ['warder', 'halo'], 'Warders shut the doors. Break their lanterns to get through. Hit Halos first, they protect other mobs.', need='vault_key', boss='The Vault Keeper', trick='Run away when she slams her big stamp down. Hit her while it is stuck.', was='The House of Audit, Obedience Strake')
place('bell_tower', 'The Bell Tower', 'dungeon', 3, ['faller', 'chipped_cherub', 'halo'], 'On a windy cloud with no bridge. The floors break during the fight.', need='sky_wings', boss='The Bell Keeper', trick='Stand in front of a pillar and dodge when he slides at you. He hits it and gets stuck.', was='The Falling Tower, Thankful Rudd')
place('white_dome', 'The White Dome', 'boss', 5, ['warder'], 'The tallest building in the city. The altar is in the middle.', need='sky_bell', boss='The Sky Queen', trick='Hit her fast when she lifts her iron arms to make her drop them.', was='Quorum House, Prudence Arkwright in The Iron Frame')

# --- what you gather ---
raw('bell_metal_scrap', 'Raw Bell Metal', 'ore', 'Mine it from the brown veins in the cliffs around the town.')
raw('hanging_stone', 'Floating Marble', 'ore', 'Mine it beside the Broken Stairs. The pieces float up, so stand on top.', where='broken_stairs')
raw('raw_sky_gold', 'Raw Sky Gold', 'ore', 'Mine it at the bottom of the Broken Stairs.', where='broken_stairs', need='tools1', new=True)
raw('waitfruit', 'Sky Berry', 'crop', 'Pick it in the White Gardens, or plant your own.', where='gardens')
raw('harp_ray', 'Harp Ray', 'fish', 'Fish in the Wishing Fountain with a Midas Fishing Rod.', where='fountain', need='tide:midas_fishing_rod')
raw('stillwool', 'Cloud Wool', 'drop', 'Shear or kill Still Lambs in the White Gardens.', where='gardens')
raw('stone_feather', 'Stone Feather', 'drop', 'From Chipped Cherubs, the small flying statues at the Broken Stairs.', where='broken_stairs', new=True)
raw('gold_thread', 'Golden Thread', 'drop', 'From Gold Menders, the thin statues that sew in the Sewing House.', where='sewing_house')
raw('unfinished_coat', 'Unfinished Coat', 'scavenge', 'Hold right-click on the clothes stands and baskets in the Sewing House. Each holds 1, you need 5.', where='sewing_house', new=True)
raw('damask_napkin', 'White Silk', 'loot', 'In the chests of the Banquet Hall, two or three in each.', where='banquet')
raw('silver_spoon', 'Silver Spoon', 'loot', 'In the chests of the Banquet Hall, two or three in each.', where='banquet', new=True)
raw('vault_key_half', 'Broken Vault Key', 'miniboss', 'The Party Host drops it. Repair it to open the Gold Vault.', where='banquet', new=True)
raw('halo_wire', 'Halo Wire', 'loot', 'In the chests of the Gold Vault, two or three in each.', where='vault')
raw('wind_stone', 'Wind Stone', 'miniboss', 'The Vault Keeper drops 6, for the Sky Wings, your armor and the Palace Key.', where='vault', new=True)
raw('street_bell', 'Small Bell', 'loot', 'In the chests of the Bell Tower, two in each.', where='bell_tower')
raw('great_clapper', 'Bell Clapper', 'miniboss', 'The Bell Keeper drops 4, for your weapon and the Sky Bell.', where='bell_tower')
raw('held_breath', 'Sky Core', 'boss', 'The Sky Queen drops 4. Keep one for the Royal Palace.', where='white_dome')
raw('frame_arm', "Queen's Iron", 'boss', "The Sky Queen's iron armor breaks into 6, enough for the whole portal.", where='white_dome')

# --- first steps ---
item('world_map', 'Sky City Map', 'Right-click it once, then press M to open the map.', type='gear', new=True)
craft('world_map', 'PPP/PMP/PPP', P='mc:paper', M='bell_metal_scrap')
item('standing_rain', 'Sky Berry Juice', 'You fall slowly for 45 seconds.', type='food')
loose('standing_rain', 'waitfruit*2', 'mc:glass_bottle*1')

# --- the metals ---
item('bell_dust', 'Crushed Bell Metal', 'Melt it with copper to get Bell Metal.', new=True)
make('crush', 'bell_dust*2', 'bell_metal_scrap')
item('bell_metal', 'Bell Metal', 'For gear, the Sky Bell and the Palace Key.')
make('heat', 'bell_metal*2', 'bell_dust*2', 'mc:copper_ingot*1')
item('sky_gold', 'Sky Gold', 'For weapon levels, tools, wings, keys and the Sky Bell.', new=True)
make('superheat', 'sky_gold*2', 'raw_sky_gold*2', 'mc:gold_ingot*1', 'seventh_expedition:battle_sulfur*1')
item('sky_gold_sheet', 'Sky Gold Sheet', 'Thin and light. For tools, wings and lamps.', new=True)
make('press', 'sky_gold_sheet', 'sky_gold')

item('ringing_metal', 'Ringing Metal', 'For weapon levels and tools.', new=True)
make('superheat', 'ringing_metal*2', 'bell_metal*2', 'silver_spoon*1')

# --- marble, cloth and thread ---
item('marble_plate', 'Marble Plate', 'For the bell mold and the stand of the Sky Bell.', new=True)
make('saw', 'marble_plate*4', 'hanging_stone')
item('marble_dust', 'Marble Dust', 'It rubs metal clean. For Bell Polish.')
make('crush', 'marble_dust*2', 'hanging_stone')
item('sky_cloth', 'Sky Cloth', 'Light and very strong. For armor levels and wings.', new=True)
craft('sky_cloth*4', 'WSW/ T /WSW', W='stillwool', S='damask_napkin', T='gold_thread')
item('glow_thread', 'Glowing Thread', 'For the Bell Rope and Sky Lamps.', new=True)
make('haunt', 'glow_thread', 'gold_thread')

# --- the set of this world, level 1. The weapon is metal, the armor is coats one finds, wool and stone feathers ---
gearset('Angel', weapon='The higher you are above your enemy, the harder you hit.',
        armor='After 10 seconds without being hit, the next hit does half damage.',
        home="More damage to stone mobs. Wind can't push you.", was='Seraphic and Waiting Coat')
item('set_weapon', 'Angel Weapon', 'Your class weapon: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' B / B / T ', B='bell_metal', T='gold_thread', note='This is the sword. Every other weapon of the set has its own recipe.')
item('coat_piece', 'Coat Piece', 'For Angel Armor and Angel Armor Level 2.', new=True)
make('cut', 'coat_piece*2', 'unfinished_coat')
item('set_helmet', 'Angel Helmet', 'Part of the Angel Set.', type='gear', new=True)
craft('set_helmet', 'PFP', P='coat_piece', F='stone_feather')
item('set_chest', 'Angel Chestplate', 'Part of the Angel Set.', type='gear', new=True)
craft('set_chest', 'P P/FWF', P='coat_piece', W='stillwool', F='stone_feather')
item('set_legs', 'Angel Leggings', 'Part of the Angel Set.', type='gear', new=True)
craft('set_legs', 'PFP/W W', P='coat_piece', W='stillwool', F='stone_feather')
item('set_boots', 'Angel Boots', 'Part of the Angel Set.', type='gear', new=True)
craft('set_boots', 'P P/F F', P='coat_piece', F='stone_feather')
item('tools_kit_1', 'Bell Metal Tool Upgrade', 'Use it at a forge, one for each tool. Stone tools work too.', new=True)
craft('tools_kit_1', 'BBB/ T ', B='bell_metal', T='gold_thread')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Raw Sky Gold.')
item('tide:midas_fishing_rod', 'Midas Fishing Rod', 'The only rod that is strong enough for Harp Rays.', type='gear')
craft('tide:midas_fishing_rod', '  G/ GT/R T', G='sky_gold', T='gold_thread', R='mc:stick', note='Tide, with our gold')
item('harp_string', 'Harp String', 'It never breaks. For armor levels and the bell rope.', new=True)
make('cut', 'harp_string*2', 'harp_ray')
item('bell_polish', 'Bell Polish', 'For your weapon and the Bell Clapper.', new=True)
make('mix', 'bell_polish', 'waitfruit*3', 'marble_dust*2')

# --- the key to the vault ---
item('vault_key', 'Vault Key', 'Opens the Gold Vault. The door shows a picture of it.', type='key', new=True)
craft('vault_key', 'K /GT/G ', K='vault_key_half', G='sky_gold', T='gold_thread')

# --- the weapon goes the way of the bell maker: mine, melt with silver, wire, polish, bells ---
item('weapon_up_2', 'Angel Weapon Level 2', 'Use it at a forge with your Angel Weapon.', new=True)
craft('weapon_up_2', '  R/BR /SB ', R='ringing_metal', B='bell_metal', S='sky_gold')
upgrade('weapon', 2, 'weapon_up_2', 'You take a third of all damage 8 seconds later. Strong hits cancel it.')
item('weapon_up_3', 'Angel Weapon Level 3', 'Use it at a forge with your Angel Weapon.', new=True)
craft('weapon_up_3', ' HR/SRH/RS ', R='ringing_metal', S='sky_gold', H='halo_wire')
upgrade('weapon', 3, 'weapon_up_3', 'Strong hits make a gust that can blow small mobs off the edge.')
item('weapon_up_4', 'Angel Weapon Level 4', 'Use it at a forge with your Angel Weapon.', new=True)
craft('weapon_up_4', 'PHR/SRH/RSB', R='ringing_metal', S='sky_gold', H='halo_wire', P='bell_polish', B='street_bell')
upgrade('weapon', 4, 'weapon_up_4', 'Strong hits in the air throw you up again.')
item('weapon_up_5', 'Angel Weapon Level 5', 'Use it at a forge with your Angel Weapon.', new=True)
big('weapon_up_5', 'S   S/SR RS/HRCRH/ RBR /  B  ', R='ringing_metal', S='sky_gold', H='halo_wire', B='street_bell', C='great_clapper', note='Five wide, five high, in the shape of two wings')
upgrade('weapon', 5, 'weapon_up_5', 'Each strong hit calls down a beam of light on the enemy.')

# --- the armor goes the way of the tailor: find coats, shear, sew with silk, fish for strings, wire, wind ---
item('armor_up_2', 'Angel Armor Level 2', 'Use it at a forge, one for each piece of Angel Armor.', new=True)
craft('armor_up_2', 'P P/FCF/ C ', P='coat_piece', C='sky_cloth', F='stone_feather')
upgrade('armor', 2, 'armor_up_2', "Loose stones don't fall under you.")
item('armor_up_3', 'Angel Armor Level 3', 'Use it at a forge, one for each piece of Angel Armor.', new=True)
craft('armor_up_3', 'CHC/FCF/ H ', C='sky_cloth', F='stone_feather', H='harp_string')
upgrade('armor', 3, 'armor_up_3', 'You no longer take fall damage.')
item('armor_up_4', 'Angel Armor Level 4', 'Use it at a forge, one for each piece of Angel Armor.', new=True)
craft('armor_up_4', 'CLC/H H/CLC', C='sky_cloth', H='harp_string', L='halo_wire')
upgrade('armor', 4, 'armor_up_4', 'You climb twice as fast with the Sky Wings.')
item('armor_up_5', 'Angel Armor Level 5', 'Use it at a forge, one for each piece of Angel Armor.', new=True)
craft('armor_up_5', 'CLC/HWH/CLC', C='sky_cloth', H='harp_string', L='halo_wire', W='wind_stone')
upgrade('armor', 5, 'armor_up_5', 'You heal as long as your feet are off the ground.')

# --- better tools ---
item('tools_kit_2', 'Sky Gold Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_2', 'PGP/ H ', P='sky_gold_sheet', G='sky_gold', H='halo_wire')
upgrade('tools', 2, 'tools_kit_2', 'You can mine blocks that are three steps farther away.')
item('tools_kit_3', 'Ringing Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_3', 'RBR/ H / G ', R='ringing_metal', B='street_bell', H='halo_wire', G='sky_gold')
upgrade('tools', 3, 'tools_kit_3', 'Mine at full speed while off the ground.')

# --- the wings, needed for the Bell Tower ---
item('sky_wings', 'Sky Wings', 'Hold jump in midair to glide. Look up to climb.', type='gear', new=True)
big('sky_wings', 'F     F/FCGMGCF/FCCWCCF/ F   F ', F='stone_feather', C='sky_cloth', G='sky_gold_sheet', M='borrowed_moon:moonstone', W='wind_stone', note='Seven wide, four high. Takes the place of any glider you have')

# --- the Sky Bell, part 1: the bell itself. Hunting, mining and pouring ---
item('bell_mold', 'Bell Mold', 'Fill with Liquid Bell Metal.', new=True)
big('bell_mold', '  MMM  / M W M / M W M / M W M /M  W  M/M WWW M/MMMMMMM', M='marble_plate', W='stillwool', note='Seven wide, seven high, in the shape of a bell')
item('molten_bell_metal', 'Liquid Bell Metal', 'Hot and liquid. A Spout pours it into the Bell Mold.', new=True)
make('superheat', 'molten_bell_metal', 'bell_metal*4', note='A new liquid. One mix gives one bucket, one mold takes one bucket')
item('bell_body', 'Sky Bell Body', 'Sky Bell part 1 of 4. Mining and Cloud Wool.', new=True)
make('fill', 'bell_body', 'bell_mold', 'molten_bell_metal')

# --- part 2: the beam. Metals of the last three worlds and the vault ---
item('bell_beam', 'Bell Beam', 'Sky Bell part 2 of 4. The metals of the last three worlds and Halo Wire.', new=True)
assembly('bell_beam', 'bone_orchard:giantiron_ingot', 'deploy borrowed_moon:staple_iron', 'deploy seventh_expedition:proofsteel', 'deploy halo_wire', 'press', loops=2)

# --- part 3: the rope. Fishing and hunting ---
item('bell_rope', 'Bell Rope', 'Sky Bell part 3 of 4. Fishing, Glowing Thread and Dream Cloth.', new=True)
craft('bell_rope', 'THT/ D /THT', T='glow_thread', H='harp_string', D='sleeping_kingdom:dreamweave')

# --- part 4: the clapper. Miniboss and garden ---
item('shiny_clapper', 'Shiny Clapper', 'Sky Bell part 4 of 4. The Bell Clapper, cleaned with Bell Polish.', new=True)
make('deploy', 'shiny_clapper', 'great_clapper', 'bell_polish')

# --- all four together ---
item('sky_bell', 'Sky Bell', 'Summons the Sky Queen at the White Dome altar.', type='summon', new=True)
big('sky_bell', 'GGGEGGG/P  R  P/P  B  P/P  C  P/P     P/PP   PP/PPP PPP', G='sky_gold', E='bell_beam', R='bell_rope', B='bell_body', C='shiny_clapper', P='marble_plate', note='Seven wide, seven high: the bell hangs on its beam between two marble legs')
item('founders_pie', 'Sky Berry Pie', '+6 hearts for 5 minutes.', type='food')
make('cook', 'founders_pie', 'waitfruit*2', 'fd:pie_crust*1', 'mc:honey_bottle*1')

# --- the portal, the biggest frame so far ---
item('gold_seam', 'Golden Marble', 'Sixteen of them make the frame.', type='block')
craft('gold_seam*4', 'MT/QM', M='hanging_stone', T='gold_thread', Q='frame_arm')
item('clamp', 'Portal Clamp', 'For the middle of each side of the Palace Portal.', type='block')
craft('clamp*4', 'QA/BW', Q='frame_arm', A='bone_orchard:giantiron_ingot', B='borrowed_moon:staple_iron', W='seventh_expedition:proofsteel')
item('morning_lamp', 'Sky Lamp', 'Goes into the four corners.', type='block')
craft('morning_lamp*2', ' P /TBT/ P ', P='sky_gold_sheet', T='glow_thread', B='street_bell')
item('portal_key', 'Palace Key', 'Click the finished frame with it.', type='key', new=True)
big('portal_key', 'BBB/BCB/BBB/ G / G / GW/ GG', B='bell_metal', C='held_breath', G='sky_gold', W='wind_stone', note='Three wide, seven high, in the shape of a key')
portal('The Palace Portal', 'empty_throne', 'LSSKSSL/S.....S/S.....S/K.....K/S.....S/S.....S/LSSKSSL', light='portal_key', S='gold_seam', K='clamp', L='morning_lamp',
       how='Build a 7x7 frame in the Sky City. Use the Palace Key on it.')

# --- the people ---
person('patience', 'Patience', 'the gardener', 'The city gate, where you arrive', was='Patience Orme')
person('clement', 'Clement', 'the smith', 'The forge on the town square', was='Clement Pugh')
person('tuck', 'Tuck', 'the baker', 'The bakery on the town square', was='Remember Tuck')
person('comfort', 'Comfort', "the Bell Keeper's wife", 'The house with the yellow door on the town square', was='Comfort Rudd')
person('verity', 'Verity', 'the trainer', 'The practice yard behind the forge', was='Verity Knapp')
person('loft', 'Loft', 'the boy with the broken rod', 'The Wishing Fountain', was='Increase Loft')

quest('map', 'Mind the Edge', 'patience', 'Welcome, dear! Watch my roses, and watch your step. Make a map first.',
      [('Mine Raw Bell Metal in the cliffs near the gate.', 'bell_metal_scrap'), ('Craft the Sky City Map and right-click it.', 'world_map')], 80, '3 Sky Berry Juices')
quest('metal', 'Harder Than Stone', 'clement', "Your weapon can't scratch those statues. We need Bell Metal, and coats from the Sewing House for armor.",
      [('Crush Raw Bell Metal and melt it with copper.', 'bell_metal'), ('Get Golden Thread and 5 Unfinished Coats in the Sewing House.', 'gold_thread unfinished_coat'), ('Craft your Angel Weapon.', 'weapon1')], 120, 'Eight Copper Ingots, before you start')
quest('ready', 'Down the Broken Stairs', 'clement', "Sky Gold lies at the bottom of the Broken Stairs. It's windy down there, so finish your Angel Armor first.",
      [('Craft full Angel Armor from coats, Cloud Wool and Stone Feathers.', 'coat_piece stillwool stone_feather armor1'), ('Use the Bell Metal Tool Upgrade, then mine Raw Sky Gold.', 'tools1 raw_sky_gold')], 140, 'Shears for the Cloud Wool, before you start')
quest('banquet', 'The Party Is Over', 'tuck', 'The party guests ate all my bread, and now they throw plates. Please send them home.',
      [('Beat the Party Host in the Banquet Hall.', 'beat:banquet')], 200, '1 skill point', points=1)
quest('vault', 'Spoons, Silk and a Key', 'clement', 'Spoons and silk? Good for weapons and armor! And that broken key is for the Gold Vault.',
      [('Make Sky Gold and upgrade your weapon and armor to level 2.', 'sky_gold weapon2 armor2'), ('Repair the Vault Key with Sky Gold.', 'vault_key'), ('Beat the Vault Keeper in the Gold Vault.', 'beat:vault')], 220, '1 skill point', points=1)
quest('wire', 'Wire and Strings', 'clement', 'Halo Wire from the vault goes into everything now. Armor needs Harp Strings too, so get a Midas Fishing Rod.',
      [('Cut up Harp Rays from the Wishing Fountain for Harp Strings.', 'harp_string'), ('Upgrade your weapon to level 3 and armor to level 4.', 'weapon3 armor3 armor4'), ('Put the Sky Gold Tool Upgrade on your tools.', 'tools2')], 160)
quest('wings', 'No Bridge', 'patience', 'The Bell Tower drifted away. Put a Wind Stone between two wings and fly there, dear.',
      [('Craft the Sky Wings.', 'sky_wings'), ('Fly to the Bell Tower. Look up to climb.', '')], 140, 'Four Stone Feathers, before you start')
quest('tower', 'My Husband Up High', 'comfort', "My husband, the Bell Keeper, doesn't recognize me anymore. Knock some sense into him. Gently!",
      [('Beat the Bell Keeper at the top of the Bell Tower.', 'beat:bell_tower')], 240, '1 skill point', points=1)
quest('maxed', 'My Best Work', 'clement', 'Two Bell Clappers! One for your weapon, one for a bell. A Wind Stone goes in your armor.',
      [('Upgrade your weapon and armor to level 5.', 'weapon4 weapon5 armor5'), ('Put the Ringing Tool Upgrade on your tools.', 'tools3')], 180)
quest('bell', 'A Bigger Bell', 'comfort', "My husband knows my name again! The Queen only comes when a big bell rings. Let's build one.",
      [('Fill a Bell Mold with Liquid Bell Metal.', 'bell_body'), ('Make the Bell Beam and the Bell Rope.', 'bell_beam bell_rope'), ('Clean the second Bell Clapper with Bell Polish.', 'shiny_clapper'), ('Craft the Sky Bell.', 'sky_bell')], 180)
quest('queen', 'Ring for the Queen', 'patience', 'Ring the bell in the White Dome and the Queen has to come. Eat something first, dear.',
      [('Ring the Sky Bell in the White Dome. Beat the Sky Queen.', 'beat:white_dome')], 340, "1 skill point, 4 Sky Cores and 6 Queen's Iron", points=1)
quest('portal', 'The Way to the Palace', 'patience', 'A living chalk drawing wants to be king in the Royal Palace. Build the Palace Portal, dear.',
      [('Craft Golden Marble, Portal Clamps and Sky Lamps.', 'gold_seam clamp morning_lamp'), ('Build the Palace Portal and open it with the Palace Key.', 'portal_key')], 160)

quest('trial', 'Ten Statues', 'verity', "Beat those statues with your skills. They're slow, so no excuses. If one hits you, start again.",
      [('Kill 10 statues in a row with skills without being hit.', '')], 80, '1 skill point', kind='class', points=1)
quest('pie', 'Sour Berries', 'tuck', 'Sky Berries are so sour my face hurts. But in a honey pie? Delicious. Bake me one!',
      [('Pick Sky Berries in the White Gardens.', 'waitfruit'), ('Bake a Sky Berry Pie.', 'founders_pie')], 70, '2 Pie Crusts and 2 Honey Bottles before you start, then 2 Sky Berry bushes', kind='side')
quest('ray', 'Stronger Than My Rod', 'loft', 'A Harp Ray broke my rod. Then it broke my other rod. Can you catch one?',
      [('Craft the Midas Fishing Rod.', 'tide:midas_fishing_rod'), ('Catch a Harp Ray in the Wishing Fountain.', 'harp_ray')], 70, 'You keep the Harp Ray and get 2 more', kind='side')
quest('box', 'My Sewing Box', 'comfort', "The Gold Menders in the Sewing House took my sewing box to their attic. I'd like it back, please.",
      [('Climb the Sewing House roof and open the chest in the attic.', '')], 70, 'Twelve Golden Threads', kind='side')
quest('lions', 'Lions in the Hedge', 'patience', 'Someone cut lions out of my hedge. Very pretty, until they started to bite.',
      [('Kill 5 Topiary Lions in the White Gardens.', '')], 70, 'Eight Cloud Wool, enough for the Bell Mold', kind='side')

tip('The White Dome is the tallest building in the city.')
tip('Loose stones have gold cracks and shake before falling. White ribbons show the wind.')
tip('Clouds under the city throw you back up if you fall. It hurts.')
tip('Until you bring the Sky Bell, its outline appears on the White Dome altar.')
