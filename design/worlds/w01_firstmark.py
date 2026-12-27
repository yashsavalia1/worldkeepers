from plan import *
world('firstmark', 1, 1, 'The Overworld', was='Firstmark',
      look='Green hills, old stone roads and a small town.',
      problem='The old portal is broken. A giant made of road stones guards the parts.',
      boss='The Road Giant', guide='Joan, the town guard')

# --- places, from outside to inside ---
place('town', 'Firstmark Town', 'town', 0, [], 'Safe. Use the forge, kitchen, Enchanting Table with five Bookshelves, Anvil, fields and water wheel.')
place('pond', 'The Square Pond', 'small', 1, ['reed_heron'], 'Good fishing. Rope Eels live here.', was='The Square Pond')
place('barley_farm', 'The Old Farm', 'small', 1, ['scarecrow'], 'Wheat fields and a chest with seeds.', was='Nethercote')
place('watchtower', 'Broken Watchtowers', 'small', 2, ['bandit_archer', 'tattler'], 'Five towers on the hills. Each has one good chest at the top.', was='The Cairns')
place('fort', 'The Bandit Fort', 'dungeon', 1, ['bandit', 'bandit_archer', 'footpad'], 'A wooden fort with three yards. Pull the levers to open the gates. The chief waits in the last yard.', boss='The Bandit Chief', trick='He jumps on you. Roll away, then hit him while he lies there.', was='Big Hal')
place('cellar', 'The Root Cellar', 'dungeon', 3, ['ditcher', 'candlesnipe'], 'Dark tunnels under a giant tree. Light the lamps to keep the roots away.', need='cellar_key', boss='The Root Monster', trick='It pulls you in. Roll away before it stomps.', was='The Landlord')
place('giants_rest', "The Giant's Rest", 'boss', 5, ['rutback'], 'A round stone plaza on the hill with an altar in the middle. You can see it from town.', need='road_horn', boss='The Road Giant', trick='It counts 3, 2, 1. Run out of the ring, then hit it while it\'s down.', was='The Lost Mile at the Turnaround')

# --- what you gather ---
raw('mc:raw_iron', 'Raw Iron', 'ore', 'Mine it in caves or from the gray rocks in the hills.')
raw('mc:raw_copper', 'Raw Copper', 'ore', 'Mine it in any cave.')
raw('mc:coal', 'Coal', 'ore', 'Mine it in the hills.')
raw('signal_crystal', 'Signal Crystal', 'ore', 'Blue crystals deep underground. They glow, so you can spot them from far away.', where='caves below height 0', need='tools1', new=True)
raw('mc:wheat', 'Wheat', 'crop', 'Grow it, or take it from the Old Farm.', where='barley_farm')
raw('mc:sugar_cane', 'Sugar Cane', 'crop', 'Grows in the garden in town, and wild beside water.')
raw('rope_eel', 'Rope Eel', 'fish', 'Fish in the Square Pond. Any rod will do.', where='pond')
raw('rut_hide', 'Thick Hide', 'drop', 'From Rutbacks, the big boars outside the town, by day and by night.')
raw('tallow', 'Candle Wax', 'drop', 'From Candlesnipes, the birds that put out lamps at night.')
raw('black_feather', 'Black Feather', 'drop', 'From Tattlers, the loud black birds.')
raw('old_gears', 'Old Gears', 'loot', 'In the chests of the Bandit Fort.', where='fort', new=True)
raw('chiefs_keys', "The Chief's Keys", 'miniboss', 'The Bandit Chief drops 2: one for the cellar, one for the portal.', where='fort', new=True)
raw('glow_root', 'Glowing Root', 'loot', 'In the chests of the Root Cellar.', where='cellar', new=True)
raw('root_heart', 'Root Heart', 'miniboss', 'The Root Monster drops 6, twice what you need.', where='cellar', new=True)
raw('waystone_chip', 'Road Core', 'boss', 'The Road Giant drops 4. Keep one. You\'ll need it at the very end. Summon it again for more.', where='giants_rest')
raw('giant_stone', 'Giant Stone', 'boss', 'The Road Giant falls apart into 12 of them.', where='giants_rest', new=True)

# --- first steps ---
item('world_map', 'Overworld Map', 'Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every dungeon, the boss and the portal.', type='gear', new=True)
craft('world_map', 'PPP/PFP/PPP', P='mc:paper', F='black_feather')
machine('cut', 'fd:cutting_board', 'Put something on it, then right-click it with a knife. The pieces fall out.')
loose('fd:cutting_board', 'mc:oak_planks*2', 'mc:stick*1', note="Farmer's Delight, usual recipe made simpler")
machine('cook', 'fd:cooking_pot', 'Put it over a fire and right-click it. Food goes in on the left and comes out on the right.')
craft('fd:cooking_pot', 'NSN/IWI/III', N='mc:brick', S='mc:wooden_shovel', I='mc:iron_ingot', W='mc:water_bucket', note="Farmer's Delight, usual recipe")
machine('mill', 'create:millstone', 'Grinds things to powder. Turn it with a water wheel. Throw things on top, wait, right-click with an empty hand.')
craft('create:millstone', ' C / A / S ', C='create:cogwheel', A='create:andesite_casing', S='mc:smooth_stone', note='Create, nearly the usual recipe')
make('smelt', 'mc:iron_ingot', 'mc:raw_iron')
make('smelt', 'mc:copper_ingot', 'mc:raw_copper')
loose('mc:paper*3', 'mc:sugar_cane*3')
make('mill', 'mc:quartz*2', 'signal_crystal', note='This is where quartz comes from. Nobody has to go to the Nether.')

# --- steel ---
item('coal_dust', 'Coal Dust', 'Turns iron into steel.', new=True)
make('mill', 'coal_dust*2', 'mc:coal')
item('steel_blend', 'Steel Mix', 'Melt it to get steel.', new=True)
loose('steel_blend*2', 'mc:iron_ingot*2', 'coal_dust*2')
item('firstmark_steel', 'Firstmark Steel', 'The metal of this world. For gear, the horn and the portal.')
make('blast', 'firstmark_steel', 'steel_blend')

# --- farm and hunt ---
item('twine', 'Strong Twine', 'Holds things together.', new=True)
make('cut', 'fd:straw*2', 'mc:wheat*1', note='With a knife on the cutting board')
craft('twine', 'S/S/S', S='fd:straw')
item('waxed_hide', 'Waxed Hide', 'Tough leather that keeps water out.', new=True)
make('cook', 'waxed_hide', 'rut_hide*2', 'tallow*1')
item('eel_skin', 'Eel Skin', 'Thin and stretchy. It makes the sound in the horn.', new=True)
make('cut', 'eel_skin', 'rope_eel')

# --- the set of this world, level 1 ---
gearset('Steel', weapon='Every fifth hit is a strong one.', armor='Roots, nets and ropes hold you only half as long.',
        home='Made for bandits and roots: strong hits break their shields, and nothing in the Root Cellar can hold you.', was='Keeper and Gate Road')
item('set_weapon', 'Steel Weapon', 'Your class weapon in steel: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' S / S / T ', S='firstmark_steel', T='twine', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Steel Helmet', 'Part of the Steel Set.', type='gear', new=True)
craft('set_helmet', 'SHS', S='firstmark_steel', H='rut_hide')
item('set_chest', 'Steel Chestplate', 'Part of the Steel Set.', type='gear', new=True)
craft('set_chest', 'S S/HSH', S='firstmark_steel', H='rut_hide')
item('set_legs', 'Steel Leggings', 'Part of the Steel Set.', type='gear', new=True)
craft('set_legs', 'SHS/H H', S='firstmark_steel', H='rut_hide')
item('set_boots', 'Steel Boots', 'Part of the Steel Set.', type='gear', new=True)
craft('set_boots', 'S S', S='firstmark_steel')
item('tools_kit_1', 'Steel Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
craft('tools_kit_1', 'SSS/ T ', S='firstmark_steel', T='twine')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Signal Crystal.')

item('tide:iron_fishing_rod', 'Iron Fishing Rod', 'Faster than the wooden fishing rod.', type='gear')
craft('tide:iron_fishing_rod', '  S/ ST/R T', S='firstmark_steel', T='twine', R='mc:stick', note='Tide, with our steel')

item('glider', 'Paper Glider', 'Jump from a high spot and hold jump to glide down.', type='gear', new=True)
craft('glider', 'PPP/STS/ T ', P='mc:paper', S='mc:stick', T='twine', note='The glider the game has today, now something you make')

# --- bookshelves for the Enchanting Table, see enchants.py ---
loose('mc:book', 'mc:paper*3', 'mc:leather*1', note='Minecraft, usual recipe')
craft('mc:bookshelf', 'PPP/BBB/PPP', P='mc:oak_planks', B='mc:book', note='Minecraft, usual recipe. Any planks will do')

# --- the purse, see coins.py ---
item('purse', 'Purse', 'Automatically stores unlimited marks. Right-click to see how many you have.', type='gear', new=True)
craft('purse', ' S /H H/ H ', S='mc:string', H='rut_hide')

item('money_amulet', 'Money Amulet', 'Wear it to keep all your marks when you die. Otherwise, you lose half.', type='gear', new=True)
craft('money_amulet', ' T /TCT/SRS', T='twine', C='signal_crystal', S='firstmark_steel', R='glow_root')

# --- getting around, see travel.py ---
item('return_stone', 'Return Stone', 'Hold it and stand still for two seconds to return to your last Waystation or town.', type='gear', new=True)
craft('return_stone', ' L /LSL/ C ', L='mc:lapis_lazuli', S='mc:smooth_stone', C='signal_crystal', note='The stone the game has today, with a new recipe')
item('home_lamp', 'Home Lamp', 'A Waystation of your own. Put it up at home and give it a name.', type='gear', new=True)
craft('home_lamp', ' C /MTM/ S ', C='signal_crystal', M='mc:copper_ingot', T='mc:torch', S='firstmark_steel')

# --- levels 2 to 4: more of the last things, something gathered, something from a dungeon ---
# The weapon goes the way of the miner: steel, crystal, gears.
item('weapon_up_2', 'Steel Weapon Level 2', 'Use it at a forge with your Steel Weapon.', new=True)
craft('weapon_up_2', 'SCS/ S / G ', S='firstmark_steel', C='signal_crystal', G='old_gears')
upgrade('weapon', 2, 'weapon_up_2', 'You swing a little faster.')
item('weapon_up_3', 'Steel Weapon Level 3', 'Use it at a forge with your Steel Weapon.', new=True)
craft('weapon_up_3', 'C C/SGS/ G ', C='signal_crystal', S='firstmark_steel', G='old_gears')
upgrade('weapon', 3, 'weapon_up_3', 'Your weapon glows and lights up dark places.')
item('weapon_up_4', 'Steel Weapon Level 4', 'Use it at a forge with your Steel Weapon.', new=True)
craft('weapon_up_4', 'CRC/ C /GRG', C='signal_crystal', R='glow_root', G='old_gears')
upgrade('weapon', 4, 'weapon_up_4', 'Every fourth hit is now a strong hit.')
# The armor goes the way of the hunter: hide, wax, eel skin.
item('armor_up_2', 'Steel Armor Level 2', 'Use it at a forge, one for each piece of Steel Armor.', new=True)
craft('armor_up_2', 'W W/SGS/ S ', W='waxed_hide', S='firstmark_steel', G='old_gears')
upgrade('armor', 2, 'armor_up_2', 'You run a little faster.')
item('armor_up_3', 'Steel Armor Level 3', 'Use it at a forge, one for each piece of Steel Armor.', new=True)
craft('armor_up_3', 'WEW/GSG/ W ', W='waxed_hide', E='eel_skin', G='old_gears', S='firstmark_steel')
upgrade('armor', 3, 'armor_up_3', 'Rain and water don\'t slow you down.')
item('armor_up_4', 'Steel Armor Level 4', 'Use it at a forge, one for each piece of Steel Armor.', new=True)
craft('armor_up_4', 'WEW/RER/GW ', W='waxed_hide', E='eel_skin', R='glow_root', G='old_gears')
upgrade('armor', 4, 'armor_up_4', 'You start healing slowly after ten seconds without a hit.')

# --- the key to the cellar ---
item('cellar_key', 'Cellar Key', 'Opens the Root Cellar. The door shows a picture of it.', type='key', new=True)
craft('cellar_key', 'KS/ G', K='chiefs_keys', S='signal_crystal', G='old_gears')

# --- level 5: with the heart of the Root Monster the set is maxed out, before the final boss ---
item('weapon_up_5', 'Steel Weapon Level 5', 'Use it at a forge with your Steel Weapon. This is the last level.', new=True)
craft('weapon_up_5', 'CHC/RCR/GCR', C='signal_crystal', H='root_heart', R='glow_root', G='old_gears')
upgrade('weapon', 5, 'weapon_up_5', 'A strong hit throws enemies back.')
item('armor_up_5', 'Steel Armor Level 5', 'Use it at a forge, one for each piece of Steel Armor. This is the last level.', new=True)
craft('armor_up_5', 'WEW/RHR/WRW', W='waxed_hide', E='eel_skin', R='glow_root', H='root_heart')
upgrade('armor', 5, 'armor_up_5', 'Nothing knocks you over while you stand still.')

# --- better tools ---
item('tools_kit_2', 'Geared Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'CSC/ G ', C='signal_crystal', S='firstmark_steel', G='old_gears')
upgrade('tools', 2, 'tools_kit_2', 'Your pickaxe digs two blocks at once.')
item('tools_kit_3', 'Glowing Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'CRC/ G ', C='signal_crystal', R='glow_root', G='old_gears')
upgrade('tools', 3, 'tools_kit_3', 'Ores near you glow through the stone.')

# --- a bigger backpack, see storage.py ---
item('backpack_up_1', 'Steel Backpack Upgrade', 'Put it on your backpack at the forge. It will have 45 slots and 3 extras.', type='gear', new=True)
craft('backpack_up_1', 'S S/HTH/S S', S='firstmark_steel', H='waxed_hide', T='twine')

# --- bigger chests, see storage.py ---
item('steel_chest', 'Steel Chest', 'Has 54 slots. Put two side by side for a double chest with 108 slots.', type='storage', new=True)
craft('steel_chest', 'PSP/SCS/PSP', P='mc:oak_planks', S='firstmark_steel', C='mc:chest')

# --- all chests on one screen: the mod Tom's Simple Storage, see storage.py ---
T = "Tom's Simple Storage, usual recipe"
item('toms:inventory_connector', 'Inventory Connector', 'Place it on a chest to link all touching chests into one storage system.', type='storage')
craft('toms:inventory_connector', 'PSP/CGC/PSP', P='mc:oak_planks', S='firstmark_steel', C='mc:chest', G='signal_crystal', note="Tom's Simple Storage, with our steel and crystal")
item('toms:storage_terminal', 'Storage Terminal', 'Place it on the Inventory Connector to see everything in your chests in one searchable list.', type='storage')
craft('toms:storage_terminal', 'PSP/CGW/PSP', P='mc:oak_planks', S='firstmark_steel', C='mc:chest', G='signal_crystal', W='mc:glass', note="Tom's Simple Storage, with our steel and crystal")
item('toms:trim', 'Inventory Trim', 'A plain block that links chests that don\'t touch.', type='storage')
craft('toms:trim*2', 'PSP/SCS/PSP', P='mc:oak_planks', S='mc:stick', C='mc:chest', note=T)
item('toms:inventory_proxy', 'Inventory Proxy', 'Extends a chest so you can reach it around a corner.', type='storage')
craft('toms:inventory_proxy', 'PPP/TCT/PTP', P='mc:oak_planks', T='mc:oak_trapdoor', C='mc:chest', note=T)
item('toms:inventory_configurator', 'Inventory Configurator', 'Click a chest to choose what goes in it or exclude it from storage.', type='storage')
craft('toms:inventory_configurator', 'T/S', T='toms:trim', S='mc:stick', note=T)
item('toms:filing_cabinet', 'Filing Cabinet', 'Stores items that don\'t stack, like several swords of one kind.', type='storage')
craft('toms:filing_cabinet', 'SCS/ICI/SCS', S='mc:smooth_stone', C='mc:chest', I='mc:iron_ingot', note=T)
item('toms:open_crate', 'Open Crate', 'Drops items you put in it on the ground in front.', type='storage')
craft('toms:open_crate', 'PSP/PCP/PTP', P='mc:oak_planks', S='mc:stick', C='mc:chest', T='mc:oak_trapdoor', note=T)

# --- the farm: the mod TONI's Farming Expansion up to iron, then our steel. Better ones in worlds 2 and 3, see farming.py ---
U = "TONI's Farming Expansion, usual recipe"
item('farm:copper_watering_can', 'Copper Watering Can', 'Hold right-click to speed up growth over 3 by 3 blocks.', type='farm')
craft('farm:copper_watering_can', 'M  /MWM/ M ', M='mc:copper_ingot', W='mc:water_bucket', note=U)
item('farm:iron_watering_can', 'Iron Watering Can', 'Hold right-click to speed up growth over 3 by 3 blocks. Holds twice the water.', type='farm')
craft('farm:iron_watering_can', 'M  /MWM/ M ', M='mc:iron_ingot', W='mc:water_bucket', note=U)
item('steel_watering_can', 'Steel Watering Can', 'Hold right-click to speed up growth over 5 by 5 blocks.', type='farm', new=True)
craft('steel_watering_can', 'S  /SCS/ S ', S='firstmark_steel', C='farm:iron_watering_can')
item('farm:copper_sprinkler', 'Copper Sprinkler', 'Put it next to water. It waters 5 by 5 blocks by itself.', type='farm')
craft('farm:copper_sprinkler', ' M /MWM/ M ', M='mc:copper_ingot', W='mc:water_bucket', note=U)
item('farm:iron_sprinkler', 'Iron Sprinkler', 'Put it next to water. It waters 7 by 7 blocks by itself.', type='farm')
craft('farm:iron_sprinkler', ' M /MWM/ M ', M='mc:iron_ingot', W='mc:water_bucket', note=U)
item('steel_sprinkler', 'Steel Sprinkler', 'Put it next to water. It waters 9 by 9 blocks by itself.', type='farm', new=True)
craft('steel_sprinkler', ' S /SCS/ S ', S='firstmark_steel', C='farm:iron_sprinkler')
item('farm:iron_tiller', 'Iron Tiller', 'One click tills 3 by 3 blocks.', type='farm')
craft('farm:iron_tiller', 'MSM/ M / S ', M='mc:iron_ingot', S='mc:stick', note="TONI's Farming Expansion, in a new shape: its own is that of the iron pickaxe")
item('farm:iron_sickle', 'Iron Sickle', 'One click harvests and replants 3 by 3 blocks.', type='farm')
craft('farm:iron_sickle', ' MM/  M/ S ', M='mc:iron_ingot', S='mc:stick', note=U)
item('farm:iron_harvester', 'Iron Crop Harvester', 'Harvests 9 by 9 blocks all by itself. Put a chest next to it.', type='farm')
craft('farm:iron_harvester', 'ISI/RHR/III', I='mc:iron_ingot', S='farm:iron_sickle', R='mc:redstone', H='mc:hopper', note=U)
item('farm:seed_bag', 'Seed Bag', 'Plants 5 by 5 blocks at once.', type='farm')
craft('farm:seed_bag', ' S /L L/ L ', S='mc:string', L='mc:leather', note=U)
item('farm:fertilizer', 'Fertilizer', 'For five harvests, crops in this field grow twice as fast and yield half again as much as usual.', type='farm')
loose('farm:fertilizer*4', 'mc:bone_meal*2', 'mc:lapis_lazuli*1', 'mc:dirt*1', note=U)
item('farm:scarecrow', 'Scarecrow', 'Stops crop trampling within 8 blocks.', type='farm')
craft('farm:scarecrow', ' P /SHS/ S ', P='mc:carved_pumpkin', H='mc:hay_block', S='mc:stick', note=U)

# --- the horn that calls the boss ---
item('horn_body', 'Horn Body', 'First half of the Road Horn. Mining and hunting.', new=True)
craft('horn_body', 'S S/SHS/ S ', S='firstmark_steel', H='waxed_hide')
item('horn_reed', 'Horn Mouthpiece', 'Second half of the Road Horn. Fishing and farming.', new=True)
craft('horn_reed', 'TE/ET', T='twine', E='eel_skin')
item('road_horn', 'Road Horn', "At the Giant's Rest, blow it at the altar to call the Road Giant.", type='summon', new=True)
craft('road_horn', ' M / R /GBG', M='horn_reed', R='root_heart', B='horn_body', G='glow_root')
item('eel_pie', 'Eel Pie', 'Eat it before the fight: you heal slowly for five minutes.', type='food')
make('cook', 'eel_pie', 'rope_eel*1', 'fd:wheat_dough*1', 'fd:onion*1')

# --- the portal ---
item('portal_stone', 'Portal Stone', 'Ten of them make the frame.', type='block', new=True)
craft('portal_stone*2', 'GS/SG', G='giant_stone', S='mc:stone_bricks')
item('portal_lamp', 'Portal Lamp', 'Goes into the four corners.', type='block', new=True)
craft('portal_lamp*2', ' C /SRS', C='waystone_chip', R='glow_root', S='firstmark_steel')
item('portal_key', 'Museum Key', 'Click the finished frame with it.', type='key', new=True)
craft('portal_key', 'K /CG', K='chiefs_keys', C='waystone_chip', G='old_gears')
portal('The Museum Portal', 'museum', 'LSSL/S..S/S..S/S..S/LSSL', light='portal_key', S='portal_stone', L='portal_lamp',
       how='Build the frame anywhere in the Overworld, four wide and five high. Then click it with the Museum Key.')

# --- the people. The beginning is the one the game has today: the inn, the class, the first skill, the forge ---
person('bram', 'Bram', 'the innkeeper', 'The big inn on the town square', was='Bram Odel')
person('marta', 'Marta', 'the smith', 'The smithy on the town square', was='Marta Hask')
person('tolly', 'Tolly', 'the mapmaker', 'The map shop on the town square', was='Tolly Rule')
person('joan', 'Joan', 'the town guard', 'The town gate', was='Sergeant Joan Sedge')
person('hettie', 'Hettie', 'the farmer', 'The Old Farm', was='Hettie Cobb')

quest('food', 'Something to Eat', 'bram', 'You look hungry! Sit down and eat. Then go to Marta next door. She has a weapon for you.',
      [('Right-click Bram. He gives you food and a bed.', '')], 15, 'Bread, stew and a bed')
quest('class', 'Choose Your Class', 'marta', 'Six weapons hang on my wall. Take the one that feels right. Then show me what you can do.',
      [('Choose: Swordsman, Archer, Mage, Assassin, Guardian or Summoner.', ''), ('Press K and learn your first skill in the skill tree.', ''), ('Beat the three practice enemies at the well.', '')], 20, 'Your class weapon, leather armor and a backpack')
quest('forge', 'Your First Upgrade', 'marta', 'That old thing\'s just for practice. Let\'s make a real one out of steel. I\'ll give you the first parts for a Millstone.',
      [('Craft the Purse: three Thick Hides, one String. Joan at the gate sells String. Wear it.', 'purse'), ('Build a Millstone and make Firstmark Steel. Right-click the Millstone to take the dust out.', 'firstmark_steel'), ('Craft the Steel Weapon for your class at a crafting table.', 'weapon1')], 25, 'A Cogwheel and an Andesite Casing, before you start')
quest('map', 'The Mapmaker', 'tolly', 'I draw all the roads here, but I\'m out of paper. Help me and I\'ll show you how to fly.',
      [('Craft the Overworld Map and right-click it.', 'world_map'), ('Craft the Paper Glider and jump off the roof of Tolly\'s map shop.', 'glider'), ('Use a torch to light the Road House lamp at the town gate.', '')], 25, 'Press M to open the map again. You can travel between lit lamps')
quest('ready', 'Ready for a Fight', 'marta', 'A weapon alone won\'t keep you alive. You need armor and a good pickaxe.',
      [('Craft all four pieces of the Steel Armor.', 'armor1'), ('Put the Steel Tool Upgrade on your tools at the forge. Mine Signal Crystal deep underground.', 'tools1 signal_crystal'), ('Craft the Return Stone. It always brings you back.', 'return_stone')], 25)
quest('fort', 'The Bandit Fort', 'joan', 'Bandits took the old fort. Their chief carries a ring of keys. I want to know what they open.',
      [('Beat the Bandit Chief in the Bandit Fort.', 'beat:fort')], 35, '1 skill point for your first time in this dungeon', points=1)
quest('gears', 'Gears in a Sword?', 'marta', 'Old Gears! Don\'t laugh. They make weapons faster. Bring me enough and we\'ll go up two levels.',
      [('Upgrade your weapon and armor to level 3 at the forge.', 'weapon2 weapon3 armor2 armor3'), ('Put the Geared Tool Upgrade on your tools at the forge.', 'tools2')], 25)
quest('cellar', 'Under the Giant Tree', 'joan', 'One of those keys is for the door under the giant tree. Something moves down there at night.',
      [('Craft the Cellar Key. The door shows a picture of it.', 'cellar_key'), ('Beat the Root Monster in the Root Cellar.', 'beat:cellar')], 35, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'As Good as It Gets', 'marta', 'A heart that still beats and roots that glow. That\'s all I need for the last two levels. Then there\'s just the giant.',
      [('Upgrade your weapon and armor to level 5 at the forge.', 'weapon4 weapon5 armor4 armor5'), ('Put the Glowing Tool Upgrade on your tools at the forge.', 'tools3')], 30)
quest('horn', 'The Road Horn', 'tolly', 'I found it in an old book: a giant sleeps on that hill. Only one horn can wake it. We can build it.',
      [('Craft the Road Horn. Its picture shows every part.', 'road_horn')], 30)
quest('giant', 'Wake the Giant', 'joan', 'The whole town can see that hill. Eat something first. Then blow the horn. We\'re all watching.',
      [("Take the horn to the Giant's Rest and blow it.", 'beat:giants_rest')], 60, '1 skill point, 4 Road Cores and his stones', points=1)
quest('portal', 'The Way Out', 'tolly', 'Look what it left behind! That\'s enough stone for the old portal. Where does it go? Tell me when you\'re back.',
      [('Build the Museum Portal anywhere in the Overworld and open it with the Museum Key.', 'portal_key portal_stone portal_lamp')], 25)

quest('storage', 'Where Is the Salt?', 'bram', 'My cellar is full of chests. I can never find the salt. Can you put everything in one list?',
      [('Craft a Steel Chest.', 'steel_chest'),
       ('Connect two chests. Right-click the Storage Terminal and search for something in the list.', 'toms:inventory_connector toms:storage_terminal')],
      3, 'Two Steel Chests, a Filing Cabinet and a free pull on the Weapon Banner', kind='side')
quest('trial', 'Your Class Trial', 'marta', 'Every class has its own trial. Finish yours and I\'ll teach you something extra.',
      [('Use your first skill on ten enemies.', '')], 15, '1 skill point', kind='class', points=1)
quest('pie', "My Father's Eel Pie", 'bram', 'Nobody makes Eel Pie like my father did. Bring me one and you\'ll eat here for free. Forever.',
      [('Craft an Iron Fishing Rod and catch a Rope Eel in the Square Pond.', 'tide:iron_fishing_rod rope_eel'), ('Cook an Eel Pie.', 'eel_pie')], 10, 'Free food at the inn. The pie also heals you in the boss fight', kind='side')
quest('enchant', 'The Table on the Square', 'tolly', 'Do you see the table with the floating book? You tell it what your sword should do, and then your sword does it. Try it!',
      [('Put your Steel Weapon into the Enchanting Table in town and pick an enchantment.', ''), ('Put two more Bookshelves next to the Enchanting Table to unlock higher levels.', 'mc:bookshelf')], 15, 'Four more Bookshelves for the table', kind='side')
quest('birds', 'The Loud Black Birds', 'hettie', 'Those birds eat every seed I plant. Get rid of five and you can plant here too.',
      [('Beat five Tattlers at the Old Farm.', '')], 10, 'A Copper Watering Can, onion, cabbage and tomato seeds, and your own field', kind='side')
quest('towers', 'The Old Watchtowers', 'joan', 'Five towers stand on the hills. Nobody has been up there for years. Take what you find.',
      [('Open the top chest in each of five towers.', '')], 15, 'A horse and a saddle from the town stable', kind='side')

tip('You can see the boss plaza on the hill from the town gate.')
tip('Locked doors show a small picture of the key you need.')
tip('Until you bring the horn, a faint outline of it appears on the altar.')
