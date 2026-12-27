from plan import *
world('museum', 2, 2, 'The Clock Museum', was='The Museum of Tomorrow',
      look='A huge round museum on foggy lawns, a sea floor without water, a snow field and storage yards.',
      problem='The things in the museum have come alive. The Museum Guard keeps the last part for the next portal.',
      boss='The Museum Guard', guide='Winnie, the tea lady')

# Plain names of the creatures: label_moth Label Moth, rope_adder Rope Snake, early_bird Red Bird, not_yet Walking Crate,
# second_hand Clock Man, fire_drill Running Alarm. Peaceful: house_cat, floor_snail, tick (Clock Beetle), picture_dog.

# --- places, from outside to inside ---
place('rotunda', 'The Museum Hall', 'town', 0, [], 'Safe. You arrive here. The forge and kitchen are under the big glass dome.', was='The Rotunda')
place('tea_garden', 'The Tea Garden', 'small', 0, [], 'Safe. A pond full of Herrings and a water wheel you can use.', was="Winnie's Tea Garden")
place('lawns', 'The Foggy Lawns', 'small', 1, ['label_moth'], 'Thyme grows here. Look for Dirty Brass in buried crates. One corner always sticks out of the grass.', was='The Lawns')
place('ferry', 'The Stranded Ferry', 'small', 1, ['label_moth'], 'A ship on its side in the grass. Climb through the tilted cabins: 4 Broken Clocks hang there. The chests hold gold and potatoes.', was='The Ferry on the Grass')
place('yards', 'The Storage Yards', 'small', 1, ['rope_adder', 'not_yet'], 'Stacks of crates to climb and open. 8 hold a Broken Clock, and some have legs. The Storehouse stands in the middle.', was='The Packing Yards')
place('dry_sea', 'The Dry Sea', 'small', 1, ['early_bird', 'rope_adder'], 'A dry sea floor. Look for orange Cloudy Amber in the gray rocks.', was='The Dry Sea')
place('snow_field', 'The Snow Field', 'small', 2, ['second_hand', 'fire_drill'], 'Pear trees grow in the snow. Cross the field to reach the Shuttered Gallery and the Closed Wing.', was='The Winter That Will Not Come')
place('stores', 'The Storehouse', 'dungeon', 1, ['not_yet', 'second_hand', 'label_moth'], 'A dark hall full of crates and old clocks. Climb the shelves to the chests. The Walking Clock waits at the back.', boss='The Walking Clock', trick='Its front is armored. Roll past it and hit it in the back.', was='The Stores, Quarter To')
place('lighthouse', 'The Drowned Lighthouse', 'dungeon', 3, ['rope_adder', 'early_bird'], 'It stands in the Dry Sea. Its light throws you off the stairs. Stop it with the Stop Watch and run up.', need='stop_watch', boss='The Lighthouse Keeper', trick='His light sweeps in a circle and slows you down. Jump over it, then hit him.', was='The Light Man')
place('gallery_88', 'The Shuttered Gallery', 'dungeon', 3, ['second_hand', 'fire_drill', 'label_moth'], 'Steel shutters seal it off in the Snow Field. Inside are long rooms with pictures, armor and good chests.', need='gallery_key', boss='The Old Knight', trick='His shield stops every hit. Wait until he swings, roll away, then hit him.', was='Exhibit 88')
place('closed_wing', 'The Closed Wing', 'boss', 5, ['second_hand'], 'Another round hall past the snow. The floor is a giant clock with an altar in the middle.', need='alarm_clock', boss='The Museum Guard', trick='Jump over the spinning clock hand on the floor. He heals when he glows. Use the Stop Watch.', was='The Attendant')

# --- what you gather ---
raw('brass_scrap', 'Dirty Brass', 'ore', 'Break the buried crates in the Foggy Lawns. Walking Crates drop some too.', where='lawns', new=True)
raw('cloudy_amber', 'Cloudy Amber', 'ore', 'Orange lumps in the gray rocks of the Dry Sea.', where='dry_sea', need='tools1', new=True)
raw('late_thyme', 'Thyme', 'crop', 'A purple herb on the Foggy Lawns. You can plant it at home.', where='lawns')
raw('winter_pear', 'Winter Pear', 'plant', 'Pick it from the trees in the Snow Field.', where='snow_field')
raw('early_herring', 'Herring', 'fish', 'Fish in the pond at the Tea Garden. Any rod will do.', where='tea_garden')
raw('paper_dust', 'Paper Scraps', 'drop', 'From Label Moths, the paper moths on the Foggy Lawns.', where='lawns')
raw('red_cord', 'Red Rope', 'drop', 'From Rope Snakes. They hang between two posts in the Storage Yards and the Dry Sea.', where='yards')
raw('red_quill', 'Red Feather', 'drop', 'From Red Birds, the big birds in the Dry Sea.', where='dry_sea')
raw('stopped_clock', 'Broken Clock', 'scavenge', 'Open the crates in the Storage Yards. 8 hold one. 4 more hang in the wreck of the Stranded Ferry. They tick softly.', where='yards')
raw('clock_spring', 'Clock Spring', 'loot', 'In the chests of the Storehouse. Clock Men drop one now and then.', where='stores')
raw('velvet_drape', 'Red Curtain', 'loot', 'Rolled up in the chests of the Storehouse. Thick and heavy.', where='stores')
raw('big_clock_hand', 'Big Clock Hand', 'miniboss', 'The Walking Clock drops 6, twice what you need.', where='stores', new=True)
raw('dirty_lens', 'Dirty Lens', 'loot', 'In the chests of the Drowned Lighthouse.', where='lighthouse', new=True)
raw('keepers_keys', "The Keeper's Keys", 'miniboss', 'The Lighthouse Keeper drops them.', where='lighthouse', new=True)
raw('gold_frame', 'Gold Frame', 'loot', 'In the chests of the Shuttered Gallery.', where='gallery_88', new=True)
raw('eighty_eighth_helm', "Knight's Helmet", 'miniboss', 'The Old Knight drops 4, twice what you need. They ring like bells.', where='gallery_88')
raw('stopped_minute', 'Clock Core', 'boss', 'The Museum Guard drops 4. Keep one. You\'ll need it at the very end. Call him again for more.', where='closed_wing')

# --- first steps ---
item('world_map', 'Museum Map', 'Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every dungeon, the boss and the portal.', type='gear', new=True)
craft('world_map', ' S /SCS/ S ', S='paper_dust', C='mc:charcoal')
item('afterbrass', 'Clock Brass', 'The metal of this world. For machines, your set and the portal.')
make('smelt', 'afterbrass', 'brass_scrap', note='Works at once, but one for one. Washing first gives double.')

# --- the first machine: the press ---
machine('press', 'create:mechanical_press', 'Turn it with a water wheel. Lay things on a Depot below it, wait, then take them back.')
craft('create:mechanical_press', ' S / C /BTB', S='create:shaft', C='create:andesite_casing', B='afterbrass', T='firstmark:firstmark_steel', note='Create, nearly the usual recipe')
item('brass_sheet', 'Clock Brass Sheet', 'Flat brass for your set, for clocks and for the fan.', new=True)
make('press', 'brass_sheet', 'afterbrass')
item('clock_gear', 'Clock Gear', 'From Broken Clocks. For your weapon, tools, Alarm Clock and portal.', new=True)
make('cut', 'clock_gear*3', 'stopped_clock', note='Take it apart with a knife on the cutting board')
item('steel_sheet', 'Steel Sheet', 'Flat Firstmark Steel for keys.', new=True)
make('press', 'steel_sheet', 'firstmark:firstmark_steel')
item('clock_oil', 'Clock Oil', 'Pressed out of Thyme. Makes clocks and weapons run smoothly.', new=True)
make('press', 'clock_oil', 'late_thyme')

# --- the second machine, built with the first: the fan ---
machine('wash', 'create:encased_fan', 'Blows air through water. Throw things into the wind to wash them, then pick them up. Dirty Brass gives double.')
craft('create:encased_fan', ' S / C /BBB', S='create:shaft', C='create:andesite_casing', B='brass_sheet', note='Create, with our sheets instead of the propeller')
item('clean_brass', 'Clean Brass', 'Smelt it to get Clock Brass.', new=True)
make('wash', 'clean_brass*2', 'brass_scrap')
make('smelt', 'afterbrass', 'clean_brass')
item('sea_amber', 'Sea Amber', 'Clear orange amber for watches, weapons and keys.', new=True)
make('wash', 'sea_amber', 'cloudy_amber')
item('amber_glass', 'Sea Glass', 'A flat round pane for watches and clocks.', new=True)
make('press', 'amber_glass', 'sea_amber')
item('clean_lens', 'Clean Lens', 'Clear glass from the lighthouse for weapons, lamps and clocks.', new=True)
make('wash', 'clean_lens', 'dirty_lens')

# --- the set of this world, level 1 ---
gearset('Clock', weapon='It ticks once a second. Hit on the tick to slow the enemy for two seconds.',
        armor='You take half the damage from each hit three seconds later. Time to heal.',
        home='It ticks in sync with the Clock Men, so you can hear when to hit them.', was='Paradox and House Uniform')
item('set_weapon', 'Clock Weapon', 'Your class weapon in brass, with gears inside: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' B /GBG/ R ', B='brass_sheet', G='clock_gear', R='red_cord', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Clock Helmet', 'Part of the Clock Set.', type='gear', new=True)
craft('set_helmet', 'BFB', B='brass_sheet', F='red_quill')
item('set_chest', 'Clock Chestplate', 'Part of the Clock Set.', type='gear', new=True)
craft('set_chest', 'B B/FBF', B='brass_sheet', F='red_quill')
item('set_legs', 'Clock Leggings', 'Part of the Clock Set.', type='gear', new=True)
craft('set_legs', 'BRB/F F', B='brass_sheet', F='red_quill', R='red_cord')
item('set_boots', 'Clock Boots', 'Part of the Clock Set.', type='gear', new=True)
craft('set_boots', 'R R/B B', B='brass_sheet', R='red_cord')
item('tools_kit_1', 'Brass Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
craft('tools_kit_1', 'BBB/ R ', B='brass_sheet', R='red_cord')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Cloudy Amber.')
item('visitors_pin', 'Visitor Badge', 'Wear it to dodge each enemy\'s first hit.', type='gear')
craft('visitors_pin', 'FP/BC', F='red_quill', P='paper_dust', B='brass_sheet', C='firstmark:signal_crystal')

# --- after the Storehouse: the watch that opens the lighthouse ---
item('stop_watch', 'Stop Watch', 'Click it: enemies near you freeze for 3 seconds. It also stops the lighthouse light.', type='gear', new=True)
craft('stop_watch', ' H /BAB/ S ', H='big_clock_hand', B='brass_sheet', A='amber_glass', S='clock_spring')
item('tide:golden_fishing_rod', 'Golden Fishing Rod', 'You catch rare fish more often than with the Iron Fishing Rod.', type='gear')
craft('tide:golden_fishing_rod', ' G /RFR/ S ', G='mc:gold_ingot', R='red_cord', F='tide:iron_fishing_rod', S='clock_spring', note='Tide, built from the rod of world 1')
item('wednesday_soup', 'Pear Soup', 'For five minutes nothing slows you. Eat it before you fight the Lighthouse Keeper.', type='food')
make('cook', 'wednesday_soup', 'winter_pear*1', 'late_thyme*1', 'mc:potato*1')

# --- levels 2 to 4: more of the last things, something gathered, something from a dungeon ---
# The weapon goes the way of the clockmaker: gears out of old clocks, oil, springs, amber and lenses.
item('weapon_up_2', 'Clock Weapon Level 2', 'Use it at a forge with your Clock Weapon.', new=True)
craft('weapon_up_2', 'GOG/ S /G G', G='clock_gear', O='clock_oil', S='clock_spring')
upgrade('weapon', 2, 'weapon_up_2', 'Land three hits in a row on the tick to swing faster.')
item('weapon_up_3', 'Clock Weapon Level 3', 'Use it at a forge with your Clock Weapon.', new=True)
craft('weapon_up_3', 'ASA/OGO/ S ', A='sea_amber', S='clock_spring', O='clock_oil', G='clock_gear')
upgrade('weapon', 3, 'weapon_up_3', 'A hit on the tick lands again one second later, at half strength.')
item('weapon_up_4', 'Clock Weapon Level 4', 'Use it at a forge with your Clock Weapon.', new=True)
craft('weapon_up_4', 'ALA/S S/ALA', A='sea_amber', L='clean_lens', S='clock_spring')
upgrade('weapon', 4, 'weapon_up_4', 'Enemies you froze with the Stop Watch take double damage.')
# The armor goes the way of the tailor: feathers, curtains, hard paper and gold.
item('fish_glue', 'Fish Glue', 'Cooked from Herrings. For Hard Paper and for the Clock Face.', new=True)
make('cook', 'fish_glue*2', 'early_herring*2')
item('glued_paper', 'Glued Paper', 'Wet and soft. Press it to get Hard Paper.', new=True)
loose('glued_paper*2', 'paper_dust*3', 'fish_glue*1')
item('hard_paper', 'Hard Paper', 'Glue and the Press make it as hard as wood. For your armor.', new=True)
make('press', 'hard_paper', 'glued_paper')
item('armor_up_2', 'Clock Armor Level 2', 'Use it at a forge, one for each piece of Clock Armor.', new=True)
craft('armor_up_2', 'F F/CRC/ F ', F='red_quill', C='velvet_drape', R='red_cord')
upgrade('armor', 2, 'armor_up_2', 'Falls hurt you only half as much.')
item('armor_up_3', 'Clock Armor Level 3', 'Use it at a forge, one for each piece of Clock Armor.', new=True)
craft('armor_up_3', 'PCP/FCF/ C ', P='hard_paper', C='velvet_drape', F='red_quill')
upgrade('armor', 3, 'armor_up_3', 'Roll just before a hit to slow the enemy for three seconds.')
item('armor_up_4', 'Clock Armor Level 4', 'Use it at a forge, one for each piece of Clock Armor.', new=True)
craft('armor_up_4', 'PGP/CGC/P P', P='hard_paper', G='gold_frame', C='velvet_drape')
upgrade('armor', 4, 'armor_up_4', 'Each time you hit back, you reduce the damage you\'ll take later.')

# --- the key to the gallery ---
item('gallery_key', 'Gallery Key', 'Opens the Shuttered Gallery. The shutters show a picture of it.', type='key', new=True)
craft('gallery_key', 'KA/ S', K='keepers_keys', A='sea_amber', S='steel_sheet')

# --- level 5: weapon with a hand of the Walking Clock, armor with a helmet of the Old Knight. Maxed out before the final boss ---
item('weapon_up_5', 'Clock Weapon Level 5', 'Use it at a forge with your Clock Weapon. This is the last level.', new=True)
craft('weapon_up_5', 'ALA/LHL/ASA', A='sea_amber', L='clean_lens', H='big_clock_hand', S='clock_spring')
upgrade('weapon', 5, 'weapon_up_5', 'Every twelfth hit stops the enemy for two seconds. It only slows bosses.')
item('armor_up_5', 'Clock Armor Level 5', 'Use it at a forge, one for each piece of Clock Armor. This is the last level.', new=True)
craft('armor_up_5', 'PGP/GHG/PCP', P='hard_paper', G='gold_frame', H='eighty_eighth_helm', C='velvet_drape')
upgrade('armor', 5, 'armor_up_5', 'Once a minute, when you are nearly beaten, all enemies around you freeze for three seconds.')

# --- better tools ---
item('tools_kit_2', 'Spring Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'ASA/ G ', A='sea_amber', S='clock_spring', G='clock_gear')
upgrade('tools', 2, 'tools_kit_2', 'You mine a whole vein of ore at once. Only ore, never plain stone.')
item('tools_kit_3', 'Lamp Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'CLC/ G ', C='firstmark:signal_crystal', L='clean_lens', G='clock_gear')
upgrade('tools', 3, 'tools_kit_3', 'Every fourth ore you mine drops again after one second.')

# --- worn on the hands, from the gallery ---
item('white_gloves', 'White Gloves', 'Wear them to cap damage from each hit at a third of your health.', type='gear')
craft('white_gloves', 'W W/LGL', W='mc:white_wool', L='mc:leather', G='gold_frame')

# --- the alarm clock that calls the boss ---
item('clock_case', 'Clock Case', 'First part of the Alarm Clock. Mining and hunting.', new=True)
craft('clock_case', 'RBR/B B/ B ', B='brass_sheet', R='red_cord')
item('clock_works', 'Clock Works', 'Second part of the Alarm Clock. Storehouse chests and farming.', new=True)
craft('clock_works', 'GSG/O O/GSG', G='clock_gear', S='clock_spring', O='clock_oil')
item('clock_face', 'Clock Face', 'Third part of the Alarm Clock. Fishing, amber and lighthouse chests.', new=True)
craft('clock_face', ' L /GHG/ A ', L='clean_lens', G='fish_glue', H='big_clock_hand', A='amber_glass')
item('alarm_clock', 'Alarm Clock', 'Put it on the altar in the Closed Wing. It rings and the Museum Guard comes.', type='summon', new=True)
craft('alarm_clock', ' K /WFC/A A', K='eighty_eighth_helm', W='clock_works', F='clock_face', C='clock_case', A='sea_amber')

# --- the portal ---
item('portal_stone', 'Portal Marble', 'Eight of them make the frame.', type='block', new=True)
craft('portal_stone*2', 'MG/GM', M='mc:calcite', G='clock_gear', note='Calcite is the white rock under all of this world')
item('portal_lamp', 'Portal Clock', 'Goes into the frame at 12, 3, 6 and 9, like on a clock.', type='block', new=True)
craft('portal_lamp*2', ' L /ACA/ F ', L='clean_lens', A='sea_amber', C='stopped_minute', F='gold_frame')
item('portal_key', 'Workshop Key', 'Click the finished frame with it.', type='key', new=True)
craft('portal_key', 'C /SF', C='stopped_minute', S='steel_sheet', F='gold_frame')
portal('The Workshop Portal', 'workshop', ' SLS /S...S/L...L/S...S/ SLS ', light='portal_key', S='portal_stone', L='portal_lamp',
       how='Build the round frame anywhere in the Clock Museum, five wide and five high. Then click it with the Workshop Key.')

# --- a bigger backpack, see storage.py ---
item('backpack_up_2', 'Clock Brass Backpack Upgrade', 'Put it on your backpack at the forge. It will have 72 slots and 4 extras.', type='gear', new=True)
craft('backpack_up_2', 'B B/RLR/B B', B='brass_sheet', R='red_cord', L='mc:leather')

# --- more storage, see storage.py ---
item('brass_chest', 'Clock Brass Chest', 'Has 81 slots. Put two side by side for a double chest with 162 slots.', type='storage', new=True)
craft('brass_chest', 'PBP/BCB/PBP', P='mc:oak_planks', B='brass_sheet', C='firstmark:steel_chest')
T = "Tom's Simple Storage, usual recipe"; O = "Tom's Simple Storage, with our brass"
item('toms:crafting_terminal', 'Crafting Terminal', 'The same screen with a crafting table in it. It takes what it needs out of your chests.', type='storage')
craft('toms:crafting_terminal', 'BCB/GTG/B B', B='brass_sheet', C='mc:crafting_table', G='clock_gear', T='toms:storage_terminal', note=O)
item('toms:wireless_terminal', 'Wireless Terminal', 'Look at your terminal and right-click: it opens from up to 16 blocks away.', type='storage')
craft('toms:wireless_terminal', ' A /BTB/ L ', A='sea_amber', B='brass_sheet', T='toms:storage_terminal', L='clean_lens', note=O)
item('toms:inventory_cable', 'Inventory Cable', 'Leads to chests in other rooms.', type='storage')
craft('toms:inventory_cable*6', 'PRP/BCB/PRP', P='mc:oak_planks', R='red_cord', B='brass_sheet', C='mc:chest', note=O)
item('toms:inventory_cable_connector', 'Inventory Cable Connector', 'Put this cable end on the chests you want to connect.', type='storage')
craft('toms:inventory_cable_connector', ' BP/KCA/ BP', B='brass_sheet', P='mc:oak_planks', K='toms:inventory_cable', C='mc:chest', A='sea_amber', note=O)
item('toms:inventory_interface', 'Inventory Interface', 'Lets machines and hoppers use all your storage like one big chest.', type='storage')
craft('toms:inventory_interface', 'PTP/TCT/PGP', P='mc:oak_planks', T='mc:oak_trapdoor', C='mc:chest', G='clock_gear', note=O)
item('toms:basic_inventory_hopper', 'Basic Inventory Hopper', 'Moves items like crops from your farm into or out of storage.', type='storage')
craft('toms:basic_inventory_hopper', 'PKP/ H ', P='mc:oak_planks', K='toms:inventory_cable', H='mc:hopper', note=T)
item('toms:item_filter', 'Item Filter', 'Choose which items to allow or block.', type='storage')
craft('toms:item_filter', 'RSR/SWS/RSR', R='mc:redstone', S='mc:stick', W='mc:white_wool', note=T)
item('toms:polymorphic_item_filter', 'Polymorphic Item Filter', 'Only accepts items already in the chest.', type='storage')
loose('toms:polymorphic_item_filter', 'toms:item_filter', 'clock_gear', 'sea_amber', note=O)
item('toms:tag_item_filter', 'Tag Item Filter', 'Sorts by groups, for example all kinds of wood.', type='storage')
loose('toms:tag_item_filter', 'toms:item_filter', 'clock_gear', 'mc:paper', note=O)
item('toms:level_emitter', 'Level Emitter', 'Gives a redstone signal when you have more or less of something than you want.', type='storage')
craft('toms:level_emitter', ' L /PKP/ G ', L='mc:redstone_torch', P='mc:oak_planks', K='toms:inventory_cable', G='clock_gear', note=O)

# --- the farm, one step better, see farming.py ---
item('brass_watering_can', 'Clock Brass Watering Can', 'Hold right-click to speed up growth over 5 by 5 blocks. Holds more water than the steel one.', type='farm', new=True)
craft('brass_watering_can', 'B  /BCB/ O ', B='brass_sheet', C='firstmark:steel_watering_can', O='clock_oil')
item('brass_sprinkler', 'Clock Brass Sprinkler', 'Put it next to water. It waters 11 by 11 blocks by itself.', type='farm', new=True)
craft('brass_sprinkler', ' G /BCB/ O ', G='create:cogwheel', B='brass_sheet', C='firstmark:steel_sprinkler', O='clock_oil')
item('brass_tiller', 'Clock Brass Tiller', 'One click tills 5 by 5 blocks.', type='farm', new=True)
craft('brass_tiller', 'BBB/ C ', B='brass_sheet', C='farm:iron_tiller')
item('brass_sickle', 'Clock Brass Sickle', 'One click harvests and replants 5 by 5 blocks.', type='farm', new=True)
craft('brass_sickle', ' BB/  B/ C ', B='brass_sheet', C='farm:iron_sickle')
item('brass_harvester', 'Clock Brass Crop Harvester', 'Harvests 13 by 13 blocks all by itself. Put a chest next to it.', type='farm', new=True)
craft('brass_harvester', 'BSB/GCG/BOB', B='brass_sheet', S='brass_sickle', G='create:cogwheel', C='farm:iron_harvester', O='clock_oil')
item('farm:rich_fertilizer', 'Rich Fertilizer', 'Use it on a field. For five harvests, crops grow three times as fast and give double the yield.', type='farm')
loose('farm:rich_fertilizer*4', 'farm:fertilizer*4', 'early_herring*1', note="TONI's Farming Expansion, with a fish instead of something from the Nether")
item('farm:grow_lamp', 'Grow Lamp', 'Hang it over a field to speed up growth in a 7 by 7 area day and night.', type='farm')
craft('farm:grow_lamp', 'III/GLG', I='mc:iron_ingot', G='mc:glass', L='firstmark:signal_crystal', note="TONI's Farming Expansion, with our crystal instead of something from the Nether")
item('farm:farmers_loupe', "Farmer's Loupe", 'Click a crop to see how much it\'s grown.', type='farm')
craft('farm:farmers_loupe', ' N /NGN/S  ', N='mc:gold_nugget', G='amber_glass', S='mc:stick', note="TONI's Farming Expansion, with Sea Glass")

# --- the people ---
person('winnie', 'Winnie', 'the tea lady', 'The tea cart in the Museum Hall, right where you arrive', was='Winnie Tupper')
person('dora', 'Dora', 'the cleaner', 'The Museum Hall, beside the water wheel', was='Dora Finch')
person('otto', 'Otto', 'the clockmaker', 'The forge in the Museum Hall', was='Septimus Twelvetrees')
person('rob', 'Rob', 'the storeman', 'The gate of the Storage Yards', was='The Night Porter')
person('lew', 'Lew', 'the ferryman', 'The Stranded Ferry', was='Lew Garrick')

quest('map', 'Welcome to the Museum', 'winnie', 'A visitor, how lovely! Have some soup, dear. This place is huge, so make a map before you get lost.',
      [('Get Paper Scraps from Label Moths. Craft the Museum Map and right-click it.', 'world_map')], 20, 'A bowl of Pear Soup and Charcoal for the map, before you start')
quest('press', 'Press It Flat', 'dora', 'All my brass is full of dents. Build a Press and fit it between the shafts by the water wheel. It will press the brass flat.',
      [('Dig up Dirty Brass on the lawns and smelt it to Clock Brass.', 'afterbrass'), ('Build a Mechanical Press and make Clock Brass Sheets.', 'create:mechanical_press brass_sheet')], 30, 'A Shaft, an Andesite Casing and a Depot, before you start')
quest('wash', 'Wash It Clean', 'dora', 'Ugh, look at that dirt! Blow air through water and it comes off by itself. You even get twice as much brass.',
      [('Build an Encased Fan from your new sheets.', 'create:encased_fan'), ('Wash Dirty Brass with it.', 'clean_brass')], 30, 'A Shaft, an Andesite Casing and a Water Bucket, before you start')
quest('set', 'It Ticks', 'otto', 'Tick, tock! Hit on the tick to slow your enemy down. My weapons need gears from old clocks. Search the Storage Yards and the ferry wreck.',
      [('Search the Storage Yards for Broken Clocks. The Rope Snakes there drop Red Rope.', 'stopped_clock red_cord'), ('Take the clocks apart and craft the Clock Weapon of your class.', 'clock_gear weapon1'), ('Craft all four pieces of the Clock Armor with Red Feathers from the Dry Sea.', 'red_quill armor1'), ('Put on the Brass Tool Upgrade at the forge. Mine Cloudy Amber in the Dry Sea.', 'tools1 cloudy_amber')], 40)
quest('stores', 'The Walking Clock', 'rob', 'One of the big clocks got up and walked off. Now it sits in my Storehouse and chases everybody out. My lunch is in there!',
      [('Beat the Walking Clock in the Storehouse.', 'beat:stores')], 60, '1 skill point for your first time in this dungeon', points=1)
quest('watch', 'The Stop Watch', 'otto', 'Three big hands from one clock! We can use one to make a watch that stops everyone. Keep the other two. Use the springs and curtains for your set.',
      [('Wash Cloudy Amber with your Fan and craft the Stop Watch.', 'sea_amber stop_watch'), ('Upgrade your weapon and armor to level 3 at the forge. The glue comes from Herrings.', 'weapon2 weapon3 armor2 armor3'), ('Put the Spring Tool Upgrade on your tools at the forge.', 'tools2')], 50)
quest('lighthouse', 'Stop That Light', 'lew', 'That light threw my ship onto the grass. It throws people down the stairs, too. Stop it with your watch and run!',
      [('Climb the Drowned Lighthouse and beat the Lighthouse Keeper.', 'beat:lighthouse')], 65, '1 skill point for your first time in this dungeon', points=1)
quest('gallery', 'Behind the Shutters', 'dora', 'The gallery is locked, and an old knight chases me away. Imagine the dust! Wash the lenses from the lighthouse first. Otto wants them for your weapon.',
      [('Bring your weapon to level 4 at the forge with Clean Lenses.', 'weapon4'), ("Craft the Gallery Key from the Keeper's Keys.", 'gallery_key'), ('Beat the Old Knight in the Shuttered Gallery.', 'beat:gallery_88')], 65, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'Ready for the Guard', 'otto', 'A clock hand for your weapon and a helmet for your armor. That\'s the best I can do. Then all that\'s left is the Museum Guard.',
      [('Bring your armor to level 5 at the forge with Gold Frames from the gallery.', 'armor4 armor5'), ('Bring your weapon to level 5 at the forge.', 'weapon5'), ('Put the Lamp Tool Upgrade on your tools at the forge.', 'tools3')], 45)
quest('alarm', 'A Very Loud Alarm Clock', 'otto', 'The Museum Guard has what you need for the portal, but he sleeps like a stone. The spare helmet makes a wonderful bell.',
      [('Craft the Clock Case, the Clock Works and the Clock Face.', 'clock_case clock_works clock_face'), ("Put them together with the Knight's Helmet to make the Alarm Clock.", 'alarm_clock')], 45)
quest('guard', 'Wake the Guard', 'winnie', 'He\'s grumpy when he wakes up, dear. Take your Stop Watch. When he glows, he heals, so stop him right then.',
      [('Put the Alarm Clock on the altar in the Closed Wing.', 'beat:closed_wing')], 95, '1 skill point and 4 Clock Cores: 3 for the portal and 1 to keep', points=1)
quest('portal', 'No Ship Needed', 'lew', 'My ship will never sail again. But a portal doesn\'t need water! Build one shaped like a clock and wave when you go through.',
      [('Build the round frame from Portal Marble and four Portal Clocks.', 'portal_stone portal_lamp'), ('Open the Workshop Portal with the Workshop Key.', 'portal_key')], 35)

quest('storage', 'Four Thousand Crates', 'rob', 'I count every crate in the Storage Yards by hand. Can we connect the other room and put things away automatically?',
      [('Craft a Crafting Terminal. Put it on your Inventory Connector.', 'toms:crafting_terminal'),
       ('Run Inventory Cables from your connector to an Inventory Cable Connector on another chest.', 'toms:inventory_cable toms:inventory_cable_connector'),
       ('Stack an Inventory Cable, a Basic Inventory Hopper and a chest. Put something in the chest.', 'toms:basic_inventory_hopper')],
      20, 'A Wireless Terminal, two Clock Brass Chests and a free pull on the Weapon Banner', kind='side')
quest('trial', 'Crate Practice', 'rob', 'My crates grew legs and started running around. Practice on them. They won\'t feel a thing, and I\'ll teach you something.',
      [('Beat ten Walking Crates in the Storage Yards with your second skill.', '')], 25, '1 skill point', kind='class', points=1)
quest('soup', "Winnie's Pear Soup", 'winnie', 'Pears from the snow, Thyme from the lawn. After one bowl nothing slows you down, not even that awful light.',
      [('Pick a Winter Pear in the Snow Field and Thyme on the lawns.', 'winter_pear late_thyme'), ('Make Pear Soup.', 'wednesday_soup')], 20, 'Three more bowls of Pear Soup and Thyme to plant at home', kind='side')
quest('fish', 'Fishing Without a Sea', 'lew', 'A ferryman without fish is a sad man. The sea is gone, but Winnie has a pond in her garden.',
      [('Craft the Golden Fishing Rod.', 'tide:golden_fishing_rod'), ('Catch three Herrings in the pond at the Tea Garden.', 'early_herring')], 20, 'Four Fish Glue for Hard Paper and the Clock Face, and ten Bait', kind='side')
quest('moths', 'Moths in the Museum', 'dora', 'Those paper moths eat every sign in the building. Chase them off and you\'ll get a badge like the other visitors.',
      [('Beat five Label Moths on the Foggy Lawns.', ''), ('Craft the Visitor Badge.', 'visitors_pin')], 20, 'White Wool and Leather for a pair of White Gloves', kind='side')

tip('Put your Press between the shafts in the Museum Hall. Put your Fan on the far end.')
tip('The lighthouse beam spins all day. You can see it from the Foggy Lawns.')
tip('Closed doors show a picture of what opens them: the Stop Watch at the lighthouse, the Gallery Key at the gallery.')
tip('Until you bring the Alarm Clock, a faint outline of it appears on the altar.')
