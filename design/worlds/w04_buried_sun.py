from plan import *
world('buried_sun', 4, 4, 'The Buried Sun',
      look='A huge cave. One small sun hangs from the roof like a lamp.',
      problem='You need the little sun\'s heat to make your part of the next portal. The Sunkeeper keeps it all for herself.',
      boss='The Sunkeeper', guide='Oda, the furnace keeper')
# The danger in one sentence: at the Ice Edge you freeze, next to burning slag you burn. Sunwort Soup helps for five minutes, the Sun Lantern for good.
# Both are about the air of a place. The set helps against fire, slag, snow and hits, so soup and lantern stay useful.
# This replaces the heat gauge from 0 to 100, the Vent key, the brass cups and the flasks. The hot air of the lantern is the old Vent.

# --- places, from inside to outside ---
place('city', 'Stoke, the Warm City', 'town', 0, [], 'Safe and warm. A forge, kitchen, onion and mushroom fields and a workshop with pipes you can use.', was='Stoke')
place('light_river', 'The Light River', 'small', 1, ['light_ray'], 'A river of light near the city. Wick Eels live in it.', was='The Sunstream')
place('pale_forest', 'The Pale Forest', 'small', 1, ['snuffer', 'soot_hen', 'lantern_snail'], 'White trees with yellow leaves. Sunwort grows here, and Snuffers fly around the lamps.', was='Lampwood')
place('slag_fields', 'The Slag Fields', 'small', 1, ['slagback', 'cinderling', 'stoker', 'bellows_toad'], 'Black hills with lakes of burning slag. Get too close and you burn. Boiler Carp live there.', was='The Glow')
place('ice_edge', 'The Ice Edge', 'small', 1, ['rime_crab', 'dripper'], 'Snow and ice. You freeze here without Sunwort Soup or the Sun Lantern. Frost Quartz is in the ice.', need='pipe_soup', was='The Rime')
place('winter_garden', 'The Winter Garden', 'small', 2, ['rime_crab', 'dripper'], 'A house of blue glass at the Ice Edge, with roses and four chests inside.', need='pipe_soup', was='The Winter Garden')
place('mines', 'The Royal Mines', 'dungeon', 1, ['stoker', 'cinderling', 'gimbal'], 'Search tipped-over carts and guard rooms in the first tunnels for old armor. The Drill Machine still works at the end of the rails.', boss='The Drill Machine', trick='Stand in front of a wall and step aside when it drives at you. The drill gets stuck. Hit it from behind.', was='Old Grist')
place('library', 'The Locked Library', 'dungeon', 3, ['snuffer', 'gimbal', 'unlit'], 'A giant hollow tree full of books, in the Pale Forest. The Walking Bookshelf waits at the very bottom.', need='library_key', boss='The Walking Bookshelf', trick='Fire hurts it twice as much. Lines on the floor glow before it throws books: step out of them.', was='The Index in The Forbidden Archives')
place('kings_stair', "The King's Stair", 'dungeon', 4, ['dripper', 'rime_crab', 'unlit'], 'A long frozen staircase at the Ice Edge leads to a hall. Only the Sun Lantern melts the ice door.', need='sun_lantern', boss='The Frozen King', trick='Hide behind a pillar when the wind howls. Then click your Sun Lantern near him to freeze him for a moment.', was='The King Upstairs')
place('temple', 'The Sun Temple', 'boss', 5, ['lamplighter', 'gimbal'], 'A white hall that hangs from the roof in the south. A lift takes you up. The altar stands in the middle.', need='noon_bell', boss='The Sunkeeper', trick='The floor glows before it burns, so stand on the dark rings. Click your Sun Lantern next to her: she stops for a moment.', was="The Sunkeeper's Temple")

# --- what you gather ---
raw('raw_embersteel', 'Raw Embersteel', 'ore', 'Orange stones that glow in the rock. The first ones are next to the city.', where='the whole cave, most in the Slag Fields')
raw('frost_quartz', 'Frost Quartz', 'ore', 'Light blue stones in the ice of the Ice Edge.', where='ice_edge', need='tools1', new=True)
raw('sunwort', 'Sunwort', 'crop', 'Yellow grain from the Pale Forest. Plant it in the city fields.', where='pale_forest')
raw('wick_eel', 'Wick Eel', 'fish', 'Fish in the Light River. Any rod will do.', where='light_river')
raw('boiler_carp', 'Boiler Carp', 'fish', 'Fish in the burning slag with the Blazing Fishing Rod. Eat Sunwort Soup first.', where='slag_fields', need='tide:blazing_fishing_rod pipe_soup')
raw('slag_shard', 'Slag Shard', 'drop', 'From Slagbacks, the big turtles with a black shell. Each drops 3.', where='slag_fields')
raw('moth_dust', 'Moth Dust', 'drop', 'From Snuffers, the huge moths that put out lamps.', where='pale_forest')
raw('rime_shard', 'Ice Shard', 'drop', 'From Rime Crabs, and from Drippers, the icicles with legs.', where='ice_edge')
# The first tunnels are open from the start and end long before the Drill Machine: 8 carts with 1 and 3 guard rooms with 2 make 14. One player needs 12.
raw('guard_armor', 'Old Guard Armor', 'scavenge', 'Search the first tunnels of the Royal Mines. Each overturned cart has 1. Each guard room has 2.', where='mines', new=True)
raw('brass_ring', 'Brass Ring', 'loot', 'In the chests of the Royal Mines.', where='mines')
raw('drill_head', 'Drill Head', 'miniboss', 'The Drill Machine drops 4, twice what you need.', where='mines', new=True)
raw('reading_lamp', 'Reading Lamp', 'loot', 'In the chests of the Locked Library. The lamps are empty.', where='library', new=True)
raw('bell_plan', 'Bell Plan', 'miniboss', 'The Walking Bookshelf drops it. A drawing of the Noon Bell.', where='library', new=True)
raw('frozen_blade', 'Frozen Blade', 'loot', "In the chests of the King's Stair. Old swords of his guards.", where='kings_stair', new=True)
raw('kings_crown', 'Crown Piece', 'miniboss', "The Frozen King's crown breaks into 6 pieces when you beat him, twice what you need.", where='kings_stair')
raw('solar_core', 'Solar Core', 'boss', 'The Sunkeeper drops 4. Keep one. You\'ll need it at the very end. Call her again for more.', where='temple')
raw('living_flame', 'Living Flame', 'boss', 'The Sunkeeper drops 6. Small flames that never go out.', where='temple')

# --- first steps ---
item('world_map', 'Buried Sun Map', 'Right-click it to open your map (or press M). It draws the land and shows every dungeon, the boss and the portal.', type='gear', new=True)
craft('world_map', ' P /PEP/ P ', P='mc:paper', E='raw_embersteel')
item('ember_dust', 'Ember Dust', 'Melt it to get Embersteel.', new=True)
make('mill', 'ember_dust*2', 'raw_embersteel')
item('embersteel', 'Embersteel', 'The metal of this world. For gear, machines and the Noon Bell.')
make('blast', 'embersteel', 'ember_dust')
item('sunwort_thread', 'Sunwort Thread', 'Strong yellow thread that does not burn.', new=True)
make('mill', 'sunwort_thread*2', 'sunwort')
item('pipe_soup', 'Sunwort Soup', 'Eat it for five minutes of protection from heat and cold.', type='food')
make('cook', 'pipe_soup', 'sunwort*1', 'mc:brown_mushroom*1', 'fd:onion*1', note='Was Pipe Soup. Cold and heat are the air of a place, fire and hits still hurt.')

# --- the set of this world, level 1: ore, Sunwort, and old armor from the first tunnels of the mines ---
item('guard_plate', 'Mended Guard Plate', 'Old Guard Armor, mended with Embersteel. For the Solheart Armor.', new=True)
loose('guard_plate*2', 'guard_armor*2', 'embersteel*1')
gearset('Solheart', weapon='Each hit builds up heat. After eight hits, fire bursts out around you.', armor='Fire and burning slag hurt you only half as much.',
        home='Heat builds up on its own in the mines and near slag. It hurts even burning creatures and melts ice creatures twice as fast.', was='Solheart and Stoke',
        explore='Fire hurts less in the Slag Fields, snow won\'t slow you down and your tools light up dark caves.')
item('set_weapon', 'Solheart Weapon', 'Your class weapon in Embersteel: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' E / E / T ', E='embersteel', T='sunwort_thread', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Solheart Helmet', 'Part of the Solheart Set.', type='gear', new=True)
craft('set_helmet', 'PEP', P='guard_plate', E='embersteel')
item('set_chest', 'Solheart Chestplate', 'Part of the Solheart Set.', type='gear', new=True)
craft('set_chest', 'P P/EPE', P='guard_plate', E='embersteel')
item('set_legs', 'Solheart Leggings', 'Part of the Solheart Set.', type='gear', new=True)
craft('set_legs', 'PEP/E E', P='guard_plate', E='embersteel')
item('set_boots', 'Solheart Boots', 'Part of the Solheart Set.', type='gear', new=True)
craft('set_boots', 'T T/P P', P='guard_plate', T='sunwort_thread')
item('tools_kit_1', 'Ember Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
craft('tools_kit_1', 'EFE/ T ', E='embersteel', F='firstmark:firstmark_steel', T='sunwort_thread')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Frost Quartz.')

# --- the two new machines and the three liquids. 1 of a liquid is a quarter bucket (250 mB) ---
machine('drain', 'create:item_drain', 'Right-click it with a fish or ice. The liquid stays inside until a pipe takes it out.')
craft('create:item_drain', 'EIE/ C ', E='embersteel', I='mc:iron_bars', C='create:copper_casing', note='Create, usual recipe plus Embersteel')
machine('fill', 'create:spout', 'Pours liquid onto the item on a Depot below. A pump feeds it through a pipe. Then take the item back.')
craft('create:spout', ' C /EBE', C='create:copper_casing', E='embersteel', B='museum:afterbrass', note='Create, with our metals instead of kelp')
item('quenching_oil', 'Quenching Oil', 'A liquid. Pour it on Embersteel Plates to make them hard.', new=True)
make('drain', 'quenching_oil*4', 'wick_eel', note='One eel gives one bucket')
item('ice_water', 'Ice Water', 'A liquid that never gets warm. Pour it on Frost Quartz.', new=True)
make('drain', 'ice_water*2', 'rime_shard')
item('carp_oil', 'Carp Oil', 'A liquid that burns and never runs out. For the Sun Lantern, Fire Glass and the Noon Bell.', new=True)
make('drain', 'carp_oil*2', 'boiler_carp')

# --- what the liquids are for ---
item('embersteel_plate', 'Embersteel Plate', 'Pour Quenching Oil on it. You can also build with it.')
make('press', 'embersteel_plate', 'embersteel')
item('hard_plate', 'Hard Embersteel Plate', 'For the Noon Bell and for strong armor.', new=True)
make('fill', 'hard_plate', 'embersteel_plate', 'quenching_oil*1')
item('frost_rod', 'Frost Rod', 'Stays cold, even in fire. For the fishing rod, your armor and the bell.', new=True)
make('fill', 'frost_rod', 'frost_quartz', 'ice_water*1')
item('slag_glass', 'Slag Glass', 'Brown glass that no heat can break. For your weapon and lamps.')
make('smelt', 'slag_glass', 'slag_shard')
item('fire_glass', 'Fire Glass', 'Slag Glass with burning oil inside. For your weapon.', new=True)
make('fill', 'fire_glass', 'slag_glass', 'carp_oil*1')
item('sunwort_wick', 'Sunwort Wick', 'Burns bright and for a long time. For your weapon and the clapper of the bell.', new=True)
loose('sunwort_wick', 'sunwort_thread*3', 'moth_dust*1')
item('tide:blazing_fishing_rod', 'Blazing Fishing Rod', 'Use it to catch Boiler Carp in burning slag.', type='gear')
craft('tide:blazing_fishing_rod', '  F/ FT/E T', F='frost_rod', T='sunwort_thread', E='embersteel', note='Tide, with our Frost Rods')

# --- the Royal Mines and the Locked Library ---
item('brass_gear', 'Brass Gear', 'For tools, the striker of the bell and the Sun Seal.', new=True)
make('press', 'brass_gear', 'brass_ring')
item('library_key', 'Library Key', 'Opens the Locked Library. The door shows a picture of it.', type='key', new=True)
craft('library_key', 'R /QS', R='brass_ring', Q='frost_quartz', S='firstmark:signal_crystal')
item('burnt_ear_cuff', 'Moth Earring', 'Wear it and crouch: enemies near you glow, even through walls.', type='gear')
craft('burnt_ear_cuff', 'MRM', R='brass_ring', M='moth_dust', note='Was Burnt Ear Cuff')

# --- the Sun Lantern, the way up the King's Stair ---
item('empty_lantern', 'Empty Sun Lantern', 'Pour Carp Oil into it.', new=True)
craft('empty_lantern', ' T /GLG/ E ', T='workshop:tacksteel', G='slag_glass', L='reading_lamp', E='embersteel')
item('sun_lantern', 'Sun Lantern', 'Carry it to block heat and cold. Click to push enemies back and melt ice doors with hot air.', type='gear', new=True)
make('fill', 'sun_lantern', 'empty_lantern', 'carp_oil*2', note='The click is the old Vent, without a gauge')

# --- levels 2 to 5 of the weapon: the hot way. Turtle shells melted to glass, wicks, burning oil. Mines, Library, Drill Machine ---
item('weapon_up_2', 'Solheart Weapon Level 2', 'Use it at a forge with your Solheart Weapon.', new=True)
craft('weapon_up_2', 'GEG/ R /E E', G='slag_glass', E='embersteel', R='brass_ring')
upgrade('weapon', 2, 'weapon_up_2', 'Enemies you hit burn for three seconds.')
item('weapon_up_3', 'Solheart Weapon Level 3', 'Use it at a forge with your Solheart Weapon.', new=True)
craft('weapon_up_3', 'GWG/RGR/ W ', G='slag_glass', W='sunwort_wick', R='brass_ring')
upgrade('weapon', 3, 'weapon_up_3', 'Fire that hits you fills your weapon with heat.')
item('weapon_up_4', 'Solheart Weapon Level 4', 'Use it at a forge with your Solheart Weapon.', new=True)
craft('weapon_up_4', 'FGF/L L/GWG', F='fire_glass', G='slag_glass', L='reading_lamp', W='sunwort_wick')
upgrade('weapon', 4, 'weapon_up_4', 'The burst blinds nearby enemies for two seconds.')
item('weapon_up_5', 'Solheart Weapon Level 5', 'Use it at a forge with your Solheart Weapon. This is the last level.', new=True)
craft('weapon_up_5', 'FDF/LWL/FLF', F='fire_glass', D='drill_head', L='reading_lamp', W='sunwort_wick')
upgrade('weapon', 5, 'weapon_up_5', 'The burst also flies forward as a wave of fire and goes through armor.')

# --- levels 2 to 5 of the armor: the cold way. Ring mail, plates hardened in oil, frost. Mines, King's Stair, Frozen King ---
item('armor_up_2', 'Solheart Armor Level 2', 'Use it at a forge, one for each piece of Solheart Armor.', new=True)
craft('armor_up_2', 'R R/PTP/ P ', R='brass_ring', P='guard_plate', T='sunwort_thread')
upgrade('armor', 2, 'armor_up_2', 'You stop burning as soon as you leave the fire.')
item('armor_up_3', 'Solheart Armor Level 3', 'Use it at a forge, one for each piece of Solheart Armor.', new=True)
craft('armor_up_3', 'FHF/RHR/ H ', F='frost_rod', H='hard_plate', R='brass_ring')
upgrade('armor', 3, 'armor_up_3', 'Snow won\'t slow you down, and Sunwort Soup lasts ten minutes.')
item('armor_up_4', 'Solheart Armor Level 4', 'Use it at a forge, one for each piece of Solheart Armor.', new=True)
craft('armor_up_4', 'FHF/B B/HFH', F='frost_rod', H='hard_plate', B='frozen_blade')
upgrade('armor', 4, 'armor_up_4', 'Enemies that hit you get chilled and slow down for two seconds.')
item('armor_up_5', 'Solheart Armor Level 5', 'Use it at a forge, one for each piece of Solheart Armor. This is the last level.', new=True)
craft('armor_up_5', 'CBC/FHF/BFB', C='kings_crown', B='frozen_blade', F='frost_rod', H='hard_plate')
upgrade('armor', 5, 'armor_up_5', 'Once a minute, fire or ice that would hurt you bursts out at your enemies instead.')

# --- better tools, and a ring ---
item('tools_kit_2', 'Brass Ring Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'QGQ/ K ', Q='frost_quartz', G='brass_gear', K='workshop:graphite')
upgrade('tools', 2, 'tools_kit_2', 'Your tools dig faster and faster until you stop.')
item('tools_kit_3', 'Sunlight Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'QLQ/KGK', Q='frost_quartz', L='reading_lamp', G='brass_gear', K='workshop:graphite')
upgrade('tools', 3, 'tools_kit_3', 'Your tools light up dark caves around you.')
item('kings_seal', "King's Ring", 'Wear it and stand still: nothing pushes you and you take a quarter less damage.', type='gear')
craft('kings_seal', ' Q /EBE', Q='frost_quartz', E='embersteel', B='frozen_blade', note="Was King's Seal")

# --- the bell that calls the boss ---
item('bell_body', 'Bell Body', 'First part of the Noon Bell. Mining and fishing.', new=True)
craft('bell_body', 'HHH/H H/H H', H='hard_plate')
item('unlit_clapper', 'Unlit Clapper', 'Pour Carp Oil into it and it burns.', new=True)
craft('unlit_clapper', ' W /GWG/ G ', W='sunwort_wick', G='slag_glass')
item('burning_clapper', 'Burning Clapper', 'Second part of the Noon Bell. Farming, hunting and fishing in slag.', new=True)
make('fill', 'burning_clapper', 'unlit_clapper', 'carp_oil*2')
item('striker', 'Striker', 'Third part of the Noon Bell. It swings the clapper. From the Royal Mines.', new=True)
craft('striker', 'GDG/ K / G ', G='brass_gear', D='drill_head', K='workshop:graphite')
item('cold_handle', 'Cold Handle', "Fourth part of the Noon Bell. You can hold the hot bell with it. From the ice and a Crown Piece.", new=True)
craft('cold_handle', 'FCF/F F', F='frost_rod', C='kings_crown')
item('noon_bell', 'Noon Bell', 'Ring it at the altar in the Sun Temple. The small sun wakes up and the Sunkeeper comes.', type='summon', new=True)
craft('noon_bell', ' H /SBP/ C ', H='cold_handle', S='striker', B='bell_body', P='bell_plan', C='burning_clapper')

# --- our piece of the second portal ---
item('liquid_sun', 'Liquid Sun', 'A shining liquid. Pour it on Stone Bricks to make Sun Stones.', new=True)
make('heat', 'liquid_sun*4', 'living_flame*1', 'ember_dust*2')
item('gate_stone', 'Sun Stone', 'Four of them go into the Second Three Worlds Portal.', type='block', new=True)
make('fill', 'gate_stone', 'mc:stone_bricks', 'liquid_sun*2')
item('gate_seal', 'Sun Seal', 'Goes into the Second Three Worlds Portal. It shows that you finished this world.', type='key', new=True)
craft('gate_seal', ' L /GC / B ', L='reading_lamp', G='brass_gear', C='solar_core', B='frozen_blade', note='One thing from every dungeon around a Solar Core')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:silk_glider', 'Silk Glider', 'Flies farther and faster than the Paper Glider, and you can flap twice in the air.', type='gear', new=True)
craft('worldkeepers:silk_glider', 'CCC/MGM/ X ', G='firstmark:glider', C='sunwort_thread', M='embersteel', X='moth_dust', note='You can also make it in the Walking Town or in the Dream Kingdom')

# --- the people. All but Hob stand on the first street of the city, around the market and the lift where you arrive ---
person('oda', 'Oda', 'the furnace keeper', 'The big furnace next to the lift, where you arrive', was='Oda Brenn')
person('ruth', 'Ruth', 'the smith', 'The forge in the market', was='Ruth Anvers')
person('marn', 'Marn', 'the cook', 'The inn in the market', was='Marn Pike')
person('tam', 'Tam', 'the librarian', 'The reading room in the market', was='Tam Gall')
person('wim', 'Wim', 'the oldest man in the city', 'The bench at the lift', was='Wim Stam')
person('hob', 'Hob', 'the old miner', 'The entrance of the Royal Mines', was='Hob Lodd')

quest('arrive', 'Come In, It\'s Warm', 'oda', 'You look frozen! Warm up by my furnace. It\'s free. Then make a map. It\'s too cold in the snow and too hot near the slag.',
      [('Right-click Oda. She gives you two bowls of soup.', ''), ('Mine Raw Embersteel next to the city and craft the Buried Sun Map.', 'raw_embersteel world_map')], 40, 'Two bowls of Sunwort Soup. The map shows every dungeon and the boss')
quest('first_set', 'Hot Metal', 'ruth', "Embersteel stays warm for a week. Good for swords, bad for pockets. For armor, we patch up what the king's guards left in the first mine tunnels.",
      [('Grind Raw Embersteel, melt the dust and craft the Solheart Weapon.', 'embersteel weapon1'), ('Find Old Guard Armor in the Royal Mines, mend it and craft the Solheart Armor.', 'guard_armor armor1'), ("Put on the Ember Tool Upgrade. Eat Oda's soup. Mine Frost Quartz in the Ice Edge.", 'tools1 pipe_soup frost_quartz')], 80)
quest('pipes', 'Two Empty Spots', 'oda', 'Our workshop pipes are missing two parts. The drain draws liquid from an item. The spout pours it onto another. Build both!',
      [('Build the Item Drain and the Spout.', 'create:item_drain create:spout'), ('Drain a Wick Eel from the Light River and pour the oil on an Embersteel Plate.', 'wick_eel hard_plate')], 60, 'Two Copper Casings and a pump, before you start')
quest('mines', 'The Machine That Never Stops', 'hob', 'We all went home long ago. The Drill Machine didn\'t. Now it tries to drill through anyone who comes in. Please stop it. I want my mine back.',
      [('Beat the Drill Machine in the Royal Mines.', 'beat:mines')], 80, '1 skill point for your first time in this dungeon', points=1)
quest('brass', 'Good Old Brass', 'ruth', 'Brass rings from the mines! Keep them. Sew them between guard plates to make ring mail. In a sword, they hold the hot glass. That\'s two more levels.',
      [('Upgrade your weapon and armor to level 3 at the forge.', 'weapon2 weapon3 armor2 armor3'), ('Press a Brass Ring into a Brass Gear. Put on the Brass Ring Tool Upgrade.', 'brass_gear tools2')], 60)
quest('library', 'The Locked Library', 'tam', 'I need a drawing from the old library. But I lost the key, and one of the bookshelves walks around in there. Yes. It walks.',
      [('Craft the Library Key. The door shows a picture of it.', 'library_key'), ('Beat the Walking Bookshelf in the Locked Library.', 'beat:library')], 80, '1 skill point for your first time in this dungeon', points=1)
quest('lantern', 'A Little Sun to Carry', 'oda', 'Take an old lamp from the library and fill it with oil from a Boiler Carp. That fire never goes out. You\'ll never freeze again.',
      [('Craft the Blazing Fishing Rod and catch a Boiler Carp in the burning slag.', 'tide:blazing_fishing_rod boiler_carp'), ('Craft the Empty Sun Lantern and fill it with Carp Oil.', 'sun_lantern'), ('Fill Slag Glass with the same oil. Bring your weapon to level 4 at the forge.', 'fire_glass weapon4')], 70)
quest('king', 'The Ice Door', 'wim', 'I\'m eighty and I want to see snow. But a king up there is holding the door shut. Tell him to move. Loudly.',
      [("Melt the ice door with the Sun Lantern and beat the Frozen King.", 'beat:kings_stair')], 80, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'Hot Sword, Cold Armor', 'ruth', 'Swords that never get warm and a broken crown! That\'s all we need for your armor. Trust me, the Drill Head goes in your weapon. Then only the Sunkeeper is left.',
      [('Bring your armor to level 5 at the forge with Frozen Blades and two Crown Pieces.', 'armor4 armor5'), ('Bring your weapon to level 5 at the forge with a Drill Head.', 'weapon5'), ('Put the Sunlight Tool Upgrade on your tools at the forge.', 'tools3')], 80)
quest('bell', 'The Noon Bell', 'tam', 'The drawing shows a bell! When it rings, the Sunkeeper has to come. It takes four parts. You\'ve been to all the places you\'ll find them.',
      [('Make the Bell Body, the Burning Clapper, the Striker and the Cold Handle.', 'bell_body burning_clapper striker cold_handle'), ('Craft the Noon Bell from the four parts and the Bell Plan.', 'noon_bell')], 70)
quest('sunkeeper', 'Ring the Bell', 'oda', 'The Sunkeeper keeps all the heat for herself, and our homes keep getting colder. Ring the bell at her altar. Come back, please. I\'m making tea.',
      [('Ring the Noon Bell in the Sun Temple and beat the Sunkeeper.', 'beat:temple')], 130, '1 skill point, 4 Solar Cores and 6 Living Flames', points=1)
quest('portal', 'A Piece of the Sun', 'ruth', 'A Solar Core! Never touch it with your bare hands. I did. Four stones and a seal. That\'s our part of the second portal.',
      [('Make four Sun Stones and the Sun Seal.', 'gate_stone gate_seal'), ('Go back to the Workshop. Take the next key, or build the second portal.', '')], 70, 'One of the three pieces of the second portal')

quest('trial', 'No Hugs', 'ruth', 'Cinderlings are little burning coals, and they want to hug you. Don\'t let them! Use your skills and I\'ll teach you something extra.',
      [('Beat eight Cinderlings in the Slag Fields with your skills. Let none of them touch you.', '')], 40, '1 skill point', kind='class', points=1)
quest('supper', 'Forty People, One Pot', 'marn', 'Without my soup, your nose will fall off in the snow. Forty people are coming for dinner and my pot\'s empty. Help me and you\'ll never pay for soup again.',
      [('Plant Sunwort in the city field and harvest it.', 'sunwort'), ('Cook three bowls of Sunwort Soup for the inn.', 'pipe_soup')], 35, 'Your own field in the city with onions and mushrooms, and free Sunwort Soup at the inn', kind='side')
quest('moths', 'Who Put Out My Lamp?', 'tam', 'Moths! As big as a door! They drink the light from my lamps, and I\'m in the middle of a good book.',
      [('Beat five Snuffers in the Pale Forest.', 'moth_dust'), ('Craft the Moth Earring from their dust.', 'burnt_ear_cuff')], 35, 'Two Sunwort Wicks for your weapon', kind='side')
quest('roses', "My Grandmother's Roses", 'wim', 'My grandmother grew roses in a glass house up in the ice. See if they\'re still there. Check her chests too. She wouldn\'t mind.',
      [('Open all four chests in the Winter Garden. Eat Sunwort Soup first.', '')], 35, "Grandmother's Little Bell: when you're low on health, nearby enemies freeze for three seconds", kind='side')
# Grandmother's Little Bell is today's accessory night_bell with a plain name. It works once a minute.

tip('The small sun hangs from a long chain. Follow it south to the Sun Temple.')
tip('The pipes in the city workshop have two empty spots. They show pictures of the Item Drain and the Spout.')
tip('White breath and snow mean it is too cold. Red air and sparks mean it is too hot.')
tip('Locked doors show a picture of what opens them. The altar shows the Noon Bell.')
