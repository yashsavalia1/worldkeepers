from plan import *
world('buried_sun', 4, 4, 'The Buried Sun',
      look='A huge cave with a small sun hanging from the roof.',
      problem="One of three pieces of the next portal needs the small sun's heat. The Sunkeeper keeps it all.",
      boss='The Sunkeeper', guide='Oda, the furnace keeper')
# The danger in one sentence: at the Ice Edge you freeze, next to burning slag you burn. Sunwort Soup helps for five minutes, the Sun Lantern for good.
# Both are about the air of a place. The set helps against fire, slag, snow and hits, so soup and lantern stay useful.
# This replaces the heat gauge from 0 to 100, the Vent key, the brass cups and the flasks. The hot air of the lantern is the old Vent.

# --- places, from inside to outside ---
place('city', 'Stoke, the Warm City', 'town', 0, [], 'Safe and warm. Forge, kitchen, onion and mushroom fields and a workshop with pipes.', was='Stoke')
place('light_river', 'The Light River', 'small', 1, ['light_ray'], 'A river of light near the city. Wick Eels live in it.', was='The Sunstream')
place('pale_forest', 'The Pale Forest', 'small', 1, ['snuffer', 'soot_hen', 'lantern_snail'], 'White trees with yellow leaves. Find Sunwort and Snuffers here.', was='Lampwood')
place('slag_fields', 'The Slag Fields', 'small', 1, ['slagback', 'cinderling', 'stoker', 'bellows_toad'], 'Black hills with slag lakes that burn you up close. Boiler Carp live there.', was='The Glow')
place('ice_edge', 'The Ice Edge', 'small', 1, ['rime_crab', 'dripper'], 'You freeze here without Sunwort Soup or the Sun Lantern. Has Frost Quartz.', need='pipe_soup', was='The Rime')
place('winter_garden', 'The Winter Garden', 'small', 2, ['rime_crab', 'dripper'], 'A blue glass house at the Ice Edge with roses and 4 chests.', need='pipe_soup', was='The Winter Garden')
place('mines', 'The Royal Mines', 'dungeon', 1, ['stoker', 'cinderling', 'gimbal'], 'Search the carts and guard rooms for old armor. The Drill Machine waits at the end.', boss='The Drill Machine', trick='Dodge its charge in front of a wall. The drill gets stuck. Hit it from behind.', was='Old Grist')
place('library', 'The Locked Library', 'dungeon', 3, ['snuffer', 'gimbal', 'unlit'], 'A hollow tree in the Pale Forest. The Walking Bookshelf waits at the bottom.', need='library_key', boss='The Walking Bookshelf', trick='Fire does double damage. Step out of the glowing lines before it throws books.', was='The Index in The Forbidden Archives')
place('kings_stair', "The King's Stair", 'dungeon', 4, ['dripper', 'rime_crab', 'unlit'], 'A frozen staircase at the Ice Edge. The Sun Lantern melts the ice door.', need='sun_lantern', boss='The Frozen King', trick='Hide behind a pillar when the wind howls. Then use your Sun Lantern next to him to stun him.', was='The King Upstairs')
place('temple', 'The Sun Temple', 'boss', 5, ['lamplighter', 'gimbal'], 'A white hall hanging from the roof in the south. Take the lift up.', need='noon_bell', boss='The Sunkeeper', trick='Stand on the dark rings when the floor glows. Use your Sun Lantern next to her to stop her briefly.', was="The Sunkeeper's Temple")

# --- what you gather ---
raw('raw_embersteel', 'Raw Embersteel', 'ore', 'Mine it in the caves around the city.', where='the whole cave, most in the Slag Fields')
raw('frost_quartz', 'Frost Quartz', 'ore', 'Light blue stones in the ice of the Ice Edge.', where='ice_edge', need='tools1', new=True)
raw('sunwort', 'Sunwort', 'crop', 'Yellow grain from the Pale Forest. Plant it in the city fields.', where='pale_forest')
raw('wick_eel', 'Wick Eel', 'fish', 'Fish in the Light River. Any rod will do.', where='light_river')
raw('boiler_carp', 'Boiler Carp', 'fish', 'Fish in burning slag with the Blazing Fishing Rod. Eat Sunwort Soup first.', where='slag_fields', need='tide:blazing_fishing_rod pipe_soup')
raw('slag_shard', 'Slag Shard', 'drop', 'From Slagbacks, the big turtles with a black shell. Each drops 3.', where='slag_fields')
raw('moth_dust', 'Moth Dust', 'drop', 'From Snuffers, the huge moths that put out lamps.', where='pale_forest')
raw('rime_shard', 'Ice Shard', 'drop', 'From Rime Crabs, and from Drippers, the icicles with legs.', where='ice_edge')
# The first tunnels are open from the start and end long before the Drill Machine: 8 carts with 1 and 3 guard rooms with 2 make 14. One player needs 12.
raw('guard_armor', 'Old Guard Armor', 'scavenge', 'Hold right-click on the tipped-over carts and armor racks in the first tunnels of the Royal Mines.', where='mines', new=True)
raw('brass_ring', 'Brass Ring', 'loot', 'In the chests of the Royal Mines.', where='mines')
raw('drill_head', 'Drill Head', 'miniboss', 'The Drill Machine drops 4, twice what you need.', where='mines', new=True)
raw('reading_lamp', 'Reading Lamp', 'loot', 'In the chests of the Locked Library. The lamps are empty.', where='library', new=True)
raw('bell_plan', 'Bell Plan', 'miniboss', 'The Walking Bookshelf drops it. A drawing of the Noon Bell.', where='library', new=True)
raw('frozen_blade', 'Frozen Blade', 'loot', "In the chests of the King's Stair. Old swords of his guards.", where='kings_stair', new=True)
raw('kings_crown', 'Crown Piece', 'miniboss', "The Frozen King drops 6, twice what you need.", where='kings_stair')
raw('solar_core', 'Solar Core', 'boss', 'The Sunkeeper drops 4. Keep one for the Royal Palace.', where='temple')
raw('living_flame', 'Living Flame', 'boss', 'The Sunkeeper drops 6. Small flames that never go out.', where='temple')

# --- first steps ---
item('world_map', 'Buried Sun Map', 'Right-click it once, then press M to open the map.', type='gear', new=True)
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
gearset('Solheart', weapon='Every 8th hit sets off a burst of fire.', armor='Fire and burning slag hurt you only half as much.',
        home='In the Buried Sun, the burst of fire charges by itself while you fight. It hurts even burning mobs and melts ice mobs twice as fast.', was='Solheart and Stoke',
        explore="Less fire damage. Snow doesn't slow you. Tools light up dark caves.")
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
item('tools_kit_1', 'Ember Tool Upgrade', 'Use it at a forge, one for each tool. Stone tools work too.', new=True)
craft('tools_kit_1', 'EFE/ T ', E='embersteel', F='firstmark:firstmark_steel', T='sunwort_thread')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Frost Quartz.')

# --- the two new machines and the three liquids. 1 of a liquid is a quarter bucket (250 mB) ---
machine('drain', 'create:item_drain', 'Right-click with a fish or ice. A pipe takes the liquid out.')
craft('create:item_drain', 'EIE/ C ', E='embersteel', I='mc:iron_bars', C='create:copper_casing', note='Create, usual recipe plus Embersteel')
machine('fill', 'create:spout', 'Pours liquid on items on a Depot below. Needs a pump and pipe.')
craft('create:spout', ' C /EBE', C='create:copper_casing', E='embersteel', B='museum:afterbrass', note='Create, with our metals instead of kelp')
item('quenching_oil', 'Quenching Oil', 'A liquid. Pour it on Embersteel Plates to make them hard.', new=True)
make('drain', 'quenching_oil*4', 'wick_eel', note='One eel gives one bucket')
item('ice_water', 'Ice Water', 'A liquid that never gets warm. Pour it on Frost Quartz.', new=True)
make('drain', 'ice_water*2', 'rime_shard')
item('carp_oil', 'Carp Oil', 'For the Sun Lantern, Fire Glass and the Noon Bell.', new=True)
make('drain', 'carp_oil*2', 'boiler_carp')

# --- what the liquids are for ---
item('embersteel_plate', 'Embersteel Plate', 'Pour Quenching Oil on it. You can also build with it.')
make('press', 'embersteel_plate', 'embersteel')
item('hard_plate', 'Hard Embersteel Plate', 'For the Noon Bell and for strong armor.', new=True)
make('fill', 'hard_plate', 'embersteel_plate', 'quenching_oil*1')
item('frost_rod', 'Frost Rod', 'For the Blazing Fishing Rod, your armor and the Noon Bell.', new=True)
make('fill', 'frost_rod', 'frost_quartz', 'ice_water*1')
item('slag_glass', 'Slag Glass', 'Brown glass that no heat can break. For your weapon and lamps.')
make('smelt', 'slag_glass', 'slag_shard')
item('fire_glass', 'Fire Glass', 'Slag Glass with burning oil inside. For your weapon.', new=True)
make('fill', 'fire_glass', 'slag_glass', 'carp_oil*1')
item('sunwort_wick', 'Sunwort Wick', 'For your weapon and the clapper of the Noon Bell.', new=True)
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
item('sun_lantern', 'Sun Lantern', 'Blocks heat and cold. Use to push mobs back and melt ice doors.', type='gear', new=True)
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
item('weapon_up_5', 'Solheart Weapon Level 5', 'Use it at a forge with your Solheart Weapon.', new=True)
craft('weapon_up_5', 'FDF/LWL/FLF', F='fire_glass', D='drill_head', L='reading_lamp', W='sunwort_wick')
upgrade('weapon', 5, 'weapon_up_5', 'The burst also sends a wave of fire forward that ignores armor.')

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
item('armor_up_5', 'Solheart Armor Level 5', 'Use it at a forge, one for each piece of Solheart Armor.', new=True)
craft('armor_up_5', 'CBC/FHF/BFB', C='kings_crown', B='frozen_blade', F='frost_rod', H='hard_plate')
upgrade('armor', 5, 'armor_up_5', 'Once a minute, fire or ice hurts nearby mobs instead of you.')

# --- better tools, and a ring ---
item('tools_kit_2', 'Brass Ring Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_2', 'QGQ/ K ', Q='frost_quartz', G='brass_gear', K='workshop:graphite')
upgrade('tools', 2, 'tools_kit_2', 'Your tools dig faster and faster until you stop.')
item('tools_kit_3', 'Sunlight Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_3', 'QLQ/KGK', Q='frost_quartz', L='reading_lamp', G='brass_gear', K='workshop:graphite')
upgrade('tools', 3, 'tools_kit_3', 'Your tools light up dark caves around you.')
item('kings_seal', "King's Ring", 'Wear and stand still: no knockback, -25% damage taken.', type='gear')
craft('kings_seal', ' Q /EBE', Q='frost_quartz', E='embersteel', B='frozen_blade', note="Was King's Seal")

# --- the bell that calls the boss ---
item('bell_body', 'Bell Body', 'First part of the Noon Bell. Mining and fishing.', new=True)
craft('bell_body', 'HHH/H H/H H', H='hard_plate')
item('unlit_clapper', 'Unlit Clapper', 'Pour Carp Oil into it and it burns.', new=True)
craft('unlit_clapper', ' W /GWG/ G ', W='sunwort_wick', G='slag_glass')
item('burning_clapper', 'Burning Clapper', 'Second part of the Noon Bell. Farming, hunting and fishing in slag.', new=True)
make('fill', 'burning_clapper', 'unlit_clapper', 'carp_oil*2')
item('striker', 'Striker', 'Third part of the Noon Bell. From the Royal Mines.', new=True)
craft('striker', 'GDG/ K / G ', G='brass_gear', D='drill_head', K='workshop:graphite')
item('cold_handle', 'Cold Handle', 'Fourth part of the Noon Bell. Made from Frost Rods and a Crown Piece.', new=True)
craft('cold_handle', 'FCF/F F', F='frost_rod', C='kings_crown')
item('noon_bell', 'Noon Bell', 'Ring at the Sun Temple altar to summon the Sunkeeper.', type='summon', new=True)
craft('noon_bell', ' H /SBP/ C ', H='cold_handle', S='striker', B='bell_body', P='bell_plan', C='burning_clapper')

# --- our piece of the second portal ---
item('liquid_sun', 'Liquid Sun', 'A shining liquid. Pour it on Stone Bricks to make Sun Stones.', new=True)
make('heat', 'liquid_sun*4', 'living_flame*1', 'ember_dust*2')
item('gate_stone', 'Sun Stone', 'Four of them go into the Second Three Worlds Portal.', type='block', new=True)
make('fill', 'gate_stone', 'mc:stone_bricks', 'liquid_sun*2')
item('gate_seal', 'Sun Seal', 'Goes into the Second Three Worlds Portal.', type='key', new=True)
craft('gate_seal', ' L /GC / B ', L='reading_lamp', G='brass_gear', C='solar_core', B='frozen_blade', note='One thing from every dungeon around a Solar Core')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:silk_glider', 'Silk Glider', 'Farther and faster than the Paper Glider. Flap twice midair.', type='gear', new=True)
craft('worldkeepers:silk_glider', 'CCC/MGM/ X ', G='firstmark:glider', C='sunwort_thread', M='embersteel', X='moth_dust', note='You can also make it in the Walking Town or in the Dream Kingdom')

# --- the people. All but Hob stand on the first street of the city, around the market and the lift where you arrive ---
person('oda', 'Oda', 'the furnace keeper', 'The big furnace next to the lift, where you arrive', was='Oda Brenn')
person('ruth', 'Ruth', 'the smith', 'The forge in the market', was='Ruth Anvers')
person('marn', 'Marn', 'the cook', 'The inn in the market', was='Marn Pike')
person('tam', 'Tam', 'the librarian', 'The reading room in the market', was='Tam Gall')
person('wim', 'Wim', 'the oldest man in the city', 'The bench at the lift', was='Wim Stam')
person('hob', 'Hob', 'the old miner', 'The entrance of the Royal Mines', was='Hob Lodd')

quest('arrive', 'Come In, It\'s Warm', 'oda', 'You look frozen! Here, have some soup. Then make a map.',
      [('Right-click Oda for 2 bowls of soup.', ''), ('Mine Raw Embersteel. Craft and use a Buried Sun Map.', 'raw_embersteel world_map')], 40, '2 bowls of Sunwort Soup')
quest('first_set', 'Hot Metal', 'ruth', 'Embersteel makes good swords. For armor, we patch up old guard armor from the Royal Mines.',
      [('Grind and melt Raw Embersteel, then craft the Solheart Weapon.', 'embersteel weapon1'), ('Mend Old Guard Armor from the Royal Mines. Craft the Solheart Armor.', 'guard_armor armor1'), ("Use the Ember Tool Upgrade. Eat Sunwort Soup and mine Frost Quartz in the Ice Edge.", 'tools1 pipe_soup frost_quartz')], 80)
quest('pipes', 'Two Empty Spots', 'oda', 'Put this pump between the pipes in our city workshop. The ends need a drain and a spout.',
      [('Put your Pump between the pipes. Build an Item Drain and Spout.', 'create:item_drain create:spout'), ('Drain a Wick Eel from the Light River. Pour the oil on an Embersteel Plate.', 'wick_eel hard_plate')], 60, 'Two Copper Casings and a pump, before you start')
quest('mines', 'The Machine That Never Stops', 'hob', 'The Drill Machine attacks anyone who enters my mine. Please stop it!',
      [('Beat the Drill Machine in the Royal Mines.', 'beat:mines')], 80, '1 skill point', points=1)
quest('brass', 'Good Old Brass', 'ruth', 'Brass Rings from the mines! With those, your weapon and armor go up 2 levels.',
      [('Upgrade your weapon and armor to level 3.', 'weapon2 weapon3 armor2 armor3'), ('Press a Brass Gear and use the Brass Ring Tool Upgrade.', 'brass_gear tools2')], 60)
quest('library', 'The Locked Library', 'tam', 'I need a drawing from the library, but I lost the key. One bookshelf walks around in there.',
      [('Craft the Library Key.', 'library_key'), ('Beat the Walking Bookshelf in the Locked Library.', 'beat:library')], 80, '1 skill point', points=1)
quest('lantern', 'A Little Sun to Carry', 'oda', "Fill an old lamp from the library with Boiler Carp oil. You'll never freeze again.",
      [('Catch a Boiler Carp in burning slag with the Blazing Fishing Rod.', 'tide:blazing_fishing_rod boiler_carp'), ('Craft the Empty Sun Lantern and fill it with Carp Oil.', 'sun_lantern'), ('Upgrade your weapon to level 4.', 'fire_glass weapon4')], 70)
quest('king', 'The Ice Door', 'wim', "I'm 80 and want to see snow. A king is holding the door shut. Tell him to move!",
      [("Melt the ice door with the Sun Lantern. Beat the Frozen King.", 'beat:kings_stair')], 80, '1 skill point', points=1)
quest('maxed', 'Hot Sword, Cold Armor', 'ruth', 'The Frozen Blades and the crown go in your armor, the Drill Head in your weapon. Trust me.',
      [('Upgrade your armor to level 5 with Frozen Blades and Crown Pieces.', 'armor4 armor5'), ('Upgrade your weapon to level 5 with a Drill Head.', 'weapon5'), ('Put the Sunlight Tool Upgrade on your tools.', 'tools3')], 80)
quest('bell', 'The Noon Bell', 'tam', 'The drawing shows a bell! When it rings, the Sunkeeper has to come. It takes 4 parts.',
      [('Make the Bell Body, Burning Clapper, Striker and Cold Handle.', 'bell_body burning_clapper striker cold_handle'), ('Craft the Noon Bell with the Bell Plan.', 'noon_bell')], 70)
quest('sunkeeper', 'Ring the Bell', 'oda', 'The Sunkeeper keeps all the heat and our homes get colder. Ring the bell at her altar!',
      [('Ring the Noon Bell in the Sun Temple. Beat the Sunkeeper.', 'beat:temple')], 130, '1 skill point, 4 Solar Cores and 6 Living Flames', points=1)
quest('portal', 'A Piece of the Sun', 'ruth', "A Solar Core! Now make 4 Sun Stones and a seal. That's our piece of the second portal.",
      [('Make four Sun Stones and the Sun Seal.', 'gate_stone gate_seal'), ('At the Workshop, open the next world. With all 3 pieces, build the second portal.', '')], 70, 'One of the three pieces of the second portal')

quest('trial', 'No Hugs', 'ruth', "Cinderlings are burning coals that want to hug you. Don't let them! Beat them with your skills.",
      [('Kill 8 Cinderlings in the Slag Fields with skills, without being touched.', '')], 40, '1 skill point', kind='class', points=1)
quest('supper', 'Forty People, One Pot', 'marn', "Forty people are coming for dinner and my pot's empty. Help me and your soup is free.",
      [('Grow and harvest Sunwort in the city field.', 'sunwort'), ('Cook three bowls of Sunwort Soup for the inn.', 'pipe_soup')], 35, 'Your own onion and mushroom field, and free soup at the inn', kind='side')
quest('moths', 'Who Put Out My Lamp?', 'tam', "Moths as big as doors! They drink the light from my lamps, and I'm trying to read!",
      [('Beat five Snuffers in the Pale Forest.', 'moth_dust'), ('Craft the Moth Earring from their dust.', 'burnt_ear_cuff')], 35, 'Two Sunwort Wicks for your weapon', kind='side')
quest('roses', "My Grandmother's Roses", 'wim', "My grandmother grew roses in a glass house in the ice. Check her chests, she wouldn't mind.",
      [('Eat Sunwort Soup. Open all 4 chests in the Winter Garden.', '')], 35, "Grandmother's Little Bell: freezes nearby mobs for 3 seconds at low health", kind='side')
# Grandmother's Little Bell is today's accessory night_bell with a plain name. It works once a minute.

tip("Follow the small sun's chain south to the Sun Temple.")
tip('In the city workshop, place the Pump between the pipes, facing the Spout.')
tip('White breath and snow: too cold. Red air and sparks: too hot.')
tip('Locked doors show what opens them. The altar shows the Noon Bell.')
