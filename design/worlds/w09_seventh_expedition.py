from plan import *
world('seventh_expedition', 9, 5, 'The Battlefield', was='The Seventh Expedition',
      look='Trenches, forts and the camps of six armies, all around one huge machine.',
      problem='Six armies fight over a huge machine. The machine shoots at everybody. Break it and the war is over.',
      boss='The War Machine', guide='Tib, the camp keeper')

# --- places, from outside to inside ---
place('camp', 'The White Flag Camp', 'town', 0, [], 'Safe. Nobody fights here. You can use the forge, kitchen, hot Mixer, Press, Deployer and Spout.', was='The Truce Market')
place('army_farm', 'The Army Farm', 'small', 1, ['scarecut', 'backchat'], 'Long rows of Camp Wheat. Big frogs sit in the ditches between them. The chest in the barn holds Honey Bottles.', was='The Allotments')
place('flooded_trench', 'The Flooded Trench', 'small', 1, ['rivetjack'], 'A long trench full of water. Good fishing, but iron crabs live here.')
place('army_camps', 'The Six Army Camps', 'small', 1, ['soldier_1', 'soldier_2', 'soldier_4', 'tryhound'], 'Six camps around the machine, each with guards, war dogs and a chest of War Steel. Search the scrap heap behind the tents.', was='Sendword, The Second Opinion, The Six Disciplines')
place('no_mans_land', "No Man's Land", 'small', 1, ['soldier_3', 'pikehedge', 'deserter'], 'Eight wrecked war machines lie between craters and trenches. Climb in and search them. Yellow Battle Sulfur lies in the craters.', was='The Long Field')
place('training_fort', 'The Training Fort', 'dungeon', 1, ['soldier_3', 'straw_recruit', 'empty_coat'], 'A red brick fort shaped like a star. Fight through three yards full of straw dummies.', boss='The Giant Dummy', trick='Stop attacking when it taps its bucket twice or your next hit will bounce back at you.', was='Fort Reply, The Dummy')
place('crane_yard', 'The Crane Yard', 'dungeon', 2, ['soldier_4', 'soldier_5', 'rivetjack'], 'A scrap yard with a high wall in the middle. Ride on the moving loads to get over it.', need='powder_keg', boss='The Twin Crane', trick='Pull the orange brake on each side within 8 seconds. Hit it when both arms jam.', was='The Halves, The Argument')
place('rope_fort', 'The Rope Fort', 'dungeon', 3, ['soldier_6', 'linewalker'], 'Tents and rope bridges on high rocks. Cannons fire at the only path. Cross it under the Shield Banner and rest in the trenches.', need='shield_banner', boss='Captain Hask', trick='Orange light shows where her archers will shoot. Step out of it, then rush in and hit her.', was='Homefire, Captain Ilse Hask')
place('machine_hall', 'The Machine Hall', 'boss', 5, ['pressure_moth'], 'A round iron hall in the middle of the world, with nine pipes as thick as houses. The altar stands inside.', need='war_drum', boss='The War Machine', trick='Sneak when you hear DUCK. Jump for JUMP. Click the glowing wheel to close a hissing pipe, then hit it.', was='The Coupling, The Regulator')

# --- what you gather ---
raw('line_scale', 'Gun Ore', 'ore', 'Blue ore with orange spots. Mine it in the hills around the camp.')
raw('battle_sulfur', 'Battle Sulfur', 'ore', "Yellow ore in the craters of No Man's Land. For everything that explodes.", where='no_mans_land', need='tools1', new=True)
raw('waitwheat', 'Camp Wheat', 'crop', 'Cut it at the Army Farm, or grow it yourself.', where='army_farm')
raw('trench_eel', 'Trench Eel', 'fish', 'Fish in the Flooded Trench. Any rod will do.', where='flooded_trench')
raw('swatch_wool', 'Patterned Wool', 'drop', 'From Swatch Sheep, the sheep with stripes and dots near the camp.')
raw('drumskin', 'Drum Skin', 'drop', 'From Backchats, the big frogs at the Army Farm. Hit them only after they croak.', where='army_farm')
raw('line_rivet', 'Rivets', 'drop', 'From Rivetjacks, the iron crabs in the Flooded Trench.', where='flooded_trench')
raw('slate_ear', 'Hound Ear', 'drop', 'From Tryhounds, the war dogs with one big ear.', where='army_camps')
raw('broken_weapon', 'Broken Weapon', 'scavenge', "Search the wrecked war machines in No Man's Land. Each one holds 2.", where='no_mans_land', new=True)
raw('dented_armor', 'Dented Armor', 'scavenge', 'Search the scrap heaps in the Six Army Camps, behind the tents. Each heap holds 2.', where='army_camps', new=True)
raw('cannon_parts', 'Cannon Parts', 'loot', 'In the chests of the Training Fort. For your weapon and the Powder Keg.', where='training_fort', new=True)
raw('army_coat', 'Army Coat', 'loot', 'In the chests of the Training Fort. Thick cloth for your armor.', where='training_fort', new=True)
raw('dummy_bucket', "The Dummy's Bucket", 'miniboss', 'The Giant Dummy drops 4, twice what you need: for the Powder Keg and your armor.', where='training_fort', new=True)
raw('crane_chain', 'Crane Chain', 'loot', 'In the chests of the Crane Yard.', where='crane_yard', new=True)
raw('crane_engine', 'Crane Engine', 'miniboss', 'The Twin Crane drops 4, twice what you need: for the War Drum and your weapon.', where='crane_yard', new=True)
raw('signal_flare', 'Signal Flare', 'loot', 'In the chests of the Rope Fort.', where='rope_fort', new=True)
raw('captain_sticks', "The Captain's Drumsticks", 'miniboss', 'Captain Hask drops them.', where='rope_fort', new=True)
raw('hard_lesson', 'War Core', 'boss', 'The War Machine drops 4. Keep one. You\'ll need it at the very end. Summon it again for more.', where='machine_hall')
raw('machine_plate', 'War Machine Plate', 'boss', 'The War Machine falls apart into 16 of them.', where='machine_hall', new=True)

# --- first steps, war steel ---
item('world_map', 'Battlefield Map', 'Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every camp, every dungeon and the boss.', type='gear', new=True)
craft('world_map', 'PPP/PWP/PPP', P='mc:paper', W='swatch_wool')
item('cracked_blank', 'Hot War Steel', 'Still soft. Wash it with a fan and water to harden it.')
make('heat', 'cracked_blank*2', 'line_scale*2', 'mc:iron_ingot*1', 'workshop:graphite*1')
item('proofsteel', 'War Steel', 'The metal of this world. For armor, tools, machines and the drum.')
make('wash', 'proofsteel', 'cracked_blank', note='An Encased Fan that blows through water cools it')
item('war_steel_sheet', 'War Steel Sheet', 'For Armor Plates and the drum.', new=True)
make('press', 'war_steel_sheet', 'proofsteel')

# --- war scrap, made good again ---
item('welded_blade', 'Welded Blade', 'Two Broken Weapons welded into one good blade. For your weapon.', new=True)
make('heat', 'welded_blade', 'broken_weapon*2', 'line_scale*1', note='In the hot Mixer. The Gun Ore holds the pieces together.')
item('hammered_plate', 'Hammered Plate', 'Dented Armor, pressed flat again. For your armor.', new=True)
make('press', 'hammered_plate', 'dented_armor')

# --- farm, hunt and fish ---
item('camp_rope', 'Camp Rope', 'Ties things together.', new=True)
craft('camp_rope*2', 'W/W/W', W='waitwheat')
item('straw_padding', 'Straw Padding', 'Thick and soft. It goes under armor.', new=True)
craft('straw_padding*2', 'LLL/WWW', L='swatch_wool', W='waitwheat')
item('eel_oil', 'Trench Eel Oil', 'Makes engines run smoothly.', new=True)
make('compact', 'eel_oil*2', 'trench_eel')

# --- the set of this world, level 1 ---
gearset('War', weapon='Your hits go through shields and iron armor.', armor='Arrows, bullets and cannonballs hurt you less.',
        home='Made for armies and war machines. No shield stops you. The more enemies around you, the better it works.', was='Vanguard and Volunteer',
        explore='A red ring marks where cannonballs will land. Arrows and explosions hurt less. Your shovel digs a trench to hide in.')
item('set_weapon', 'War Weapon', 'Your class weapon welded from broken weapons: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' B /RBR/ T ', B='welded_blade', R='line_rivet', T='camp_rope', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'War Helmet', 'Part of the War Set.', type='gear', new=True)
craft('set_helmet', 'SHS/ P ', S='proofsteel', H='hammered_plate', P='straw_padding')
item('set_chest', 'War Chestplate', 'Part of the War Set.', type='gear', new=True)
craft('set_chest', 'P P/HSH', S='proofsteel', H='hammered_plate', P='straw_padding')
item('set_legs', 'War Leggings', 'Part of the War Set.', type='gear', new=True)
craft('set_legs', 'HSH/P P', S='proofsteel', H='hammered_plate', P='straw_padding')
item('set_boots', 'War Boots', 'Part of the War Set.', type='gear', new=True)
craft('set_boots', 'P P/H H', H='hammered_plate', P='straw_padding')
item('tools_kit_1', 'War Steel Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
craft('tools_kit_1', 'SRS/ T ', S='proofsteel', R='line_rivet', T='camp_rope')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Battle Sulfur.')

# --- assembly: one part goes through several machines in a row ---
item('small_gearbox', 'Small Gearbox', 'Lay it on a Depot. Machines build it into a Precision Mechanism, step by step.', new=True)
craft('small_gearbox', 'RSR/WBW/ S ', R='line_rivet', S='proofsteel', W='create:cogwheel', B='museum:afterbrass')
machine('assembly', 'small_gearbox', 'Lay a part on a Depot. A Deployer, a Press and a Spout work on it in turn until it is finished.')
item('create:precision_mechanism', 'Precision Mechanism', 'The heart of every clever machine.')
assembly('create:precision_mechanism', 'small_gearbox', 'deploy create:large_cogwheel', 'deploy line_rivet', 'press', loops=2, note='Create, but it starts with our gearbox')
item('armor_plate', 'Layered Armor Plate', 'Two sheets of War Steel with soft padding between them.', new=True)
assembly('armor_plate', 'war_steel_sheet', 'deploy straw_padding', 'fill create:honey', 'deploy war_steel_sheet', 'press', note='A quarter bucket of honey from a Spout is the glue. Honey Bottles are in the chest at the Army Farm')
item('create:mechanical_arm', 'Mechanical Arm', 'Carries parts from one machine to the next so you don\'t have to.', type='machine')
craft('create:mechanical_arm', 'SSA/S  /BG ', S='create:brass_sheet', A='create:andesite_alloy', B='create:brass_casing', G='create:precision_mechanism', note='Create, nearly the usual recipe')

# --- useful in every fight ---
item('practice_post', 'Training Dummy', 'Put it up and hit it. It shows how much damage you do.', type='gear')
craft('practice_post', ' W /KWK/ K ', W='waitwheat', K='mc:stick')
item('muster_horn', 'War Dog Horn', 'Blow it. Two war dogs come and fight for you for one minute.', type='gear')
craft('muster_horn', 'EDE/ S ', E='slate_ear', D='drumskin', S='proofsteel')
item('spare_hat', 'Spare Hat', 'Wear it. Once a day it saves you from dying, then it falls off.', type='gear')
craft('spare_hat', ' W /WAW', W='swatch_wool', A='armor_plate')
item('fort_biscuit', 'Fort Biscuit', 'Eat it: you hit harder for 20 seconds.', type='food')
make('cook', 'fort_biscuit*2', 'waitwheat*2', 'mc:honey_bottle*1')
item('canteen_soup', "Soldier's Soup", 'Eat it before the big fight: you take less damage for five minutes.', type='food')
make('cook', 'canteen_soup', 'trench_eel*1', 'waitwheat*1', 'fd:onion*1', 'mc:potato*1')

# --- into the Crane Yard ---
item('cannon_powder', 'Cannon Powder', 'Explodes. For your weapon, the Powder Keg and the drum.', new=True)
make('mix', 'cannon_powder*2', 'battle_sulfur*1', 'mc:charcoal*1', 'mc:bone_meal*1')
item('powder_keg', 'Powder Keg', 'Put it in front of the cracked gate of the Crane Yard. It blows the gate open.', type='key', new=True)
craft('powder_keg', 'PCP/PBP', P='cannon_powder', C='cannon_parts', B='dummy_bucket')
item('create:potato_cannon', 'Potato Cannon', 'A gun that shoots potatoes, carrots and other food.', type='gear')
big('create:potato_cannon', 'AGPPP/CC   ', A='create:andesite_alloy', G='create:precision_mechanism', P='create:fluid_pipe', C='cannon_parts', note='Create, usual shape with our Cannon Parts')

# --- into the Rope Fort ---
item('shield_banner', 'Shield Banner', 'Hold it up to deflect cannonballs and arrows for you and nearby friends for 20 seconds. Cooldown: 20 seconds.', type='gear', new=True)
craft('shield_banner', 'CWC/WDW/ S ', C='crane_chain', W='swatch_wool', D='sleeping_kingdom:dreamweave', S='proofsteel')

# --- levels 2 to 5: every level takes more than the last ---
# The weapon goes the way of the gunner: broken weapons, sulfur, cannon parts, machines. Every level makes the fifth hit bigger.
item('weapon_up_2', 'War Weapon Level 2', 'Use it at a forge with your War Weapon.', new=True)
craft('weapon_up_2', ' PB/PBC/B  ', P='cannon_powder', B='welded_blade', C='cannon_parts')
upgrade('weapon', 2, 'weapon_up_2', 'Every fifth hit explodes. It hurts only enemies.')
item('weapon_up_3', 'War Weapon Level 3', 'Use it at a forge with your War Weapon.', new=True)
craft('weapon_up_3', 'PGP/CPC/ B ', P='cannon_powder', G='create:precision_mechanism', C='cannon_parts', B='welded_blade')
upgrade('weapon', 3, 'weapon_up_3', 'Enemies hit by the explosion cannot shoot for three seconds.')
item('weapon_up_4', 'War Weapon Level 4', 'Use it at a forge with your War Weapon.', new=True)
craft('weapon_up_4', 'PFP/CGC/P P', P='cannon_powder', F='signal_flare', C='cannon_parts', G='create:precision_mechanism')
upgrade('weapon', 4, 'weapon_up_4', 'Two seconds after the explosion a cannonball falls on the same spot.')
item('weapon_up_5', 'War Weapon Level 5', 'Use it at a forge with your War Weapon. This is the last level.', new=True)
assembly('weapon_up_5', 'crane_engine', 'deploy cannon_powder', 'deploy cannon_parts', 'deploy cannon_powder', 'press', loops=3, note='Lay the Crane Engine on a Depot. Your machines do the rest.')
upgrade('weapon', 5, 'weapon_up_5', 'Every fifth hit first pulls all enemies near you together. Then it explodes.')
# The armor goes the way of the hunter: hammered plates first, then frog skin and hound ears, sewn onto coats and chains.
item('armor_up_2', 'War Armor Level 2', 'Use it at a forge, one for each piece of War Armor.', new=True)
craft('armor_up_2', 'HKH/DHD', H='hammered_plate', K='army_coat', D='drumskin')
upgrade('armor', 2, 'armor_up_2', 'Explosions hurt you only half as much.')
item('armor_up_3', 'War Armor Level 3', 'Use it at a forge, one for each piece of War Armor.', new=True)
craft('armor_up_3', 'CKC/DAD/ K ', C='crane_chain', K='army_coat', D='drumskin', A='armor_plate')
upgrade('armor', 3, 'armor_up_3', 'Each nearby enemy makes your armor stronger, up to six enemies.')
item('armor_up_4', 'War Armor Level 4', 'Use it at a forge, one for each piece of War Armor.', new=True)
craft('armor_up_4', 'DCD/EAE/C C', D='drumskin', C='crane_chain', E='slate_ear', A='armor_plate')
upgrade('armor', 4, 'armor_up_4', 'A red ring warns you where each cannonball will land.')
item('armor_up_5', 'War Armor Level 5', 'Use it at a forge, one for each piece of War Armor. This is the last level.', new=True)
craft('armor_up_5', 'CBC/EAE/CFC', C='crane_chain', B='dummy_bucket', E='slate_ear', A='armor_plate', F='signal_flare')
upgrade('armor', 5, 'armor_up_5', 'Once a minute, a hit bounces back at the enemy without hurting you.')

# --- better tools ---
item('tools_kit_2', 'Blast Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'EGE/ P ', E='buried_sun:embersteel', G='create:precision_mechanism', P='cannon_powder')
upgrade('tools', 2, 'tools_kit_2', 'Your pickaxe blasts an area three by three blocks wide and three deep. Sneak to dig one.')
item('tools_kit_3', 'Crane Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'CSC/ R ', C='crane_chain', S='proofsteel', R='line_rivet')
upgrade('tools', 3, 'tools_kit_3', 'One click with your shovel digs a small trench. Cannonballs fly over it.')

# --- the drum that wakes the boss ---
item('drum_shell', 'Drum Shell', 'The body of the War Drum. Mining and crab hunting.', new=True)
big('drum_shell', 'RSSR/S  S/RSSR', R='line_rivet', S='war_steel_sheet')
item('drum_head', 'Drum Head', 'The top of the War Drum. Frog hunting and farming.', new=True)
craft('drum_head', 'TDT/ D ', T='camp_rope', D='drumskin')
item('drum_engine', 'Drum Engine', 'Makes the War Drum loud. The Twin Crane, machines and fishing.', new=True)
assembly('drum_engine', 'crane_engine', 'deploy create:precision_mechanism', 'deploy eel_oil', 'press')
item('war_drum', 'War Drum', 'Beat it at the altar in the Machine Hall. The War Machine wakes up.', type='summon', new=True)
craft('war_drum', ' H /PSP/KE ', H='drum_head', P='cannon_powder', S='drum_shell', K='captain_sticks', E='drum_engine')

# --- our piece of the Sky Portal ---
item('gate_stone', 'Cannon Block', 'Four of them go into the Sky Portal.', type='block', new=True)
craft('gate_stone*2', 'MIM', M='machine_plate', I='mc:iron_ingot')
item('gate_seal', 'War Seal', 'Goes into the Sky Portal. Contains a piece from each dungeon.', type='key', new=True)
assembly('gate_seal', 'hard_lesson', 'deploy cannon_parts', 'deploy crane_chain', 'deploy signal_flare', 'press')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:storm_glider', 'Storm Glider', 'Flies even farther and faster. You can flap three times, and warm air throws you twice as high.', type='gear', new=True)
craft('worldkeepers:storm_glider', 'CCC/MGM/ X ', G='worldkeepers:silk_glider', C='swatch_wool', M='proofsteel', X='camp_rope', note='You can also make it in the Giant\'s Bones or on the Moon')

# --- the people ---
person('tib', 'Tib', 'the camp keeper', 'The tent under the big white flag', was='Tib')
person('greta', 'Greta', 'the smith', 'The smithy in the White Flag Camp', was='Bess Arkell')
person('olga', 'Olga', 'the cook', 'The kitchen in the White Flag Camp', was='Olga from Canteen')
person('pike', 'Pike', 'the drummer boy', 'The little stage in the White Flag Camp', was='Drummer Pike')
person('sandy', 'Sandy', 'the scout', 'The foot of the lookout tower in the White Flag Camp', was='Sanders, called Sandy')
person('nibbs', 'Nibbs', 'the drill sergeant', 'The gate of the Training Fort', was='Corporal Nibbs')

quest('map', 'The White Flag Camp', 'tib', 'Welcome! Nobody fights in here. Out there, everyone does. Make a map first so you know what you\'re walking into.',
      [('Get Patterned Wool from the striped sheep near the camp.', 'swatch_wool'), ('Craft the Battlefield Map and right-click it.', 'world_map')], 40, 'Paper for the map and four Fort Biscuits, before you start')
quest('wrecks', 'Broken Weapons', 'greta', 'Hot! Careful! Sorry. Every wreck out there is full of good steel in pieces. Bring me the pieces and we\'ll weld you a new weapon.',
      [("Search the wrecks in No Man's Land for Broken Weapons.", 'broken_weapon'), ('Weld them. Craft the War Weapon for your class. Rivets come from the iron crabs.', 'welded_blade weapon1')], 60)
quest('padding', 'Straw Under Your Armor', 'greta', 'The armies toss every dented helmet on a pile. What a waste! We press them flat and line them with straw and wool. Yes, it itches.',
      [('Make War Steel from Gun Ore, iron and Graphite.', 'proofsteel'), ('Search the scrap heaps in the army camps and craft the War Armor.', 'dented_armor armor1'), ('Add the War Steel Tool Upgrade at the forge. Mine Battle Sulfur in No Man\'s Land.', 'tools1 battle_sulfur')], 70, 'Sixteen Graphite and an Encased Fan, before you start')
quest('fort', 'The Dummy Hits Back', 'nibbs', 'My soldiers hit the same dummy every day for years. One morning it hit back. Now it owns the whole fort. Please help.',
      [('Beat the Giant Dummy in the Training Fort.', 'beat:training_fort')], 120, '1 skill point for your first time in this dungeon', points=1)
quest('gearbox', 'Many Machines, One Part', 'greta', 'Put your Deployer on the shaft beside the Press. Set your Depot under its hand. Together they can build anything. Even something for a weapon that explodes!',
      [('Turn a Small Gearbox into a Precision Mechanism using a Deployer and a Press.', 'small_gearbox create:precision_mechanism'), ('Bring your weapon to level 3 at the forge.', 'weapon2 weapon3'), ('Bring your armor to level 2 at the forge.', 'armor2')], 90, 'A Depot and a Deployer, before you start')
quest('crane', 'The Crane Yard', 'olga', 'I used to cook in the Crane Yard. Then the big crane went wild and the gate fell shut. My best pots are in there!',
      [('Craft the Powder Keg and blow open the gate of the Crane Yard.', 'powder_keg'), ('Beat the Twin Crane in the Crane Yard.', 'beat:crane_yard')], 130, '1 skill point for your first time in this dungeon', points=1)
quest('chains', 'Chains and Dog Ears', 'greta', 'Crane Chain! That goes around your armor. I also need ears from the war dogs. Don\'t ask. It works.',
      [('Bring your armor to level 4 at the forge.', 'armor3 armor4'), ('Put the Blast Tool Upgrade on your tools at the forge.', 'tools2')], 90)
quest('rope_fort', 'Under the Shield Banner', 'sandy', 'Captain Hask fires her cannons at everyone who comes near. I ran back twice. With a strong banner over our heads we could make it.',
      [('Craft the Shield Banner.', 'shield_banner'), ('Get past the cannon fire and beat Captain Hask in the Rope Fort.', 'beat:rope_fort')], 140, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'A Bucket and an Engine', 'greta', 'Still have the second bucket and the second engine? The bucket goes in your armor and the engine goes in your weapon. That\'s the best I can do.',
      [('Bring your weapon to level 5 at the forge.', 'weapon4 weapon5'), ('Bring your armor to level 5 at the forge.', 'armor5'), ('Put the Crane Tool Upgrade on your tools at the forge.', 'tools3')], 110)
quest('drum', 'The Loudest Drum', 'pike', 'I\'m the whole band here. That big machine can\'t even hear me. Let\'s build a drum it can\'t miss!',
      [('Make the Drum Shell, the Drum Head and the Drum Engine.', 'drum_shell drum_head drum_engine'), ('Craft the War Drum. Its picture shows every part.', 'war_drum')], 100)
quest('machine', 'Break the War Machine', 'tib', 'Six armies want that machine, and it shoots at all of them. Eat well, beat the drum and break the machine. Then everyone can go home.',
      [('Beat the War Drum in the Machine Hall.', 'beat:machine_hall')], 220, '1 skill point, 4 War Cores and 16 War Machine Plates', points=1)
quest('portal', 'A City in the Sky', 'sandy', 'It\'s so quiet now! From my tower I can see a city above the clouds. Make our part of the Sky Portal and you can go there.',
      [('Make four Cannon Blocks and the War Seal.', 'gate_stone gate_seal'), ('Go back to the Workshop. Take the next key, or build the Sky Portal.', '')], 90, 'One of the three pieces of the Sky Portal')

quest('drill', 'Stay in the Circle', 'nibbs', 'I trained a straw dummy, and look how strong it got. Now imagine what I can do with you!',
      [('Stand in the white circle in the camp. Beat ten enemies without leaving it.', '')], 50, '1 skill point', kind='class', points=1)
quest('soup', "Olga's Soup", 'olga', 'Don\'t fight a giant machine on an empty stomach. Bring me an eel and some wheat and I\'ll teach you my soup recipe.',
      [('Catch a Trench Eel and cut some Camp Wheat.', 'trench_eel waitwheat'), ("Make Soldier's Soup.", 'canteen_soup')], 40, "One free Soldier's Soup from Olga every day", kind='side')
quest('dogs', 'The War Dogs', 'pike', 'The war dogs chase me every morning. I think they just want someone to tell them what to do. Not me, though!',
      [('Get two Hound Ears from the war dogs at the army camps.', 'slate_ear'), ('Craft the War Dog Horn and blow it.', 'muster_horn')], 40, 'From now on three dogs come to your horn, not two', kind='side')
quest('camps', 'Six Chests', 'tib', 'Each army keeps its best gear in one chest. They\'re too busy fighting to watch it. You could.',
      [('Open a chest in each of six army camps.', '')], 40, 'Two Layered Armor Plates, for your armor or a Spare Hat', kind='side')
quest('potatoes', 'Very Hard Potatoes', 'olga', 'These potatoes are too hard for soup. Greta says there\'s a gun that shoots potatoes. All I can say is, finally!',
      [('Build the Potato Cannon.', 'create:potato_cannon'), ('Beat five enemies with it.', '')], 40, '64 very hard potatoes for your cannon', kind='side')

tip('The Machine Hall is in the middle. You can see its nine giant pipes from anywhere.')
tip('The cracked gate of the Crane Yard has a painted picture of the Powder Keg on it.')
tip('Smoke and falling cannonballs show the path to the Rope Fort from far away.')
tip('Until you bring the drum, a faint outline of it appears on the altar.')
