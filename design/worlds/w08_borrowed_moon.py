from plan import *
world('borrowed_moon', 8, 5, 'The Moon', was='The Borrowed Moon',
      look='A gray moon. Pieces of the Earth float above it on chains.',
      problem='Stop the Moon Thief from stealing pieces of the Earth.',
      boss='The Moon Thief', guide='Pim, the moon child')

# The one special rule: you jump high and fall slowly, so many things here can lift you up. Boot Weights (later Moon Springs) keep you down.

# --- places, from outside to inside ---
place('town', 'Yellow Town', 'town', 0, [], 'Safe. Has a forge, a kitchen and a mixer over a Blaze Burner.', was='District One')
place('grey_fields', 'The Grey Fields', 'small', 1, ['drifter', 'tare'], 'Moon Potatoes grow here. Drifters hang in the air and drop silk.', was='The Fields and The Heath')
place('standing_sea', 'The Standing Sea', 'small', 1, ['slosh'], 'A sea that stands like a wall. Fish from the beach.', was='The Strand')
place('ship_graveyard', 'The Ship Graveyard', 'small', 1, ['squatter', 'tare'], 'Six wrecked ships beside the Standing Sea. Climb and crawl to find loose plates.')
place('lamp_street', 'The Lamp Street', 'small', 1, ['lamplighter', 'squatter'], 'A street full of lamps. Lamplighters here drop Lamp Oil.', was='The Lamps, District Four')
place('crack', 'The Crack', 'small', 1, ['staple_beetle', 'cutout'], 'A deep gap with Moonstone. You fall slowly, and ledges lead back up.', was='The Crack')
place('farm', 'The Floating Farm', 'dungeon', 1, ['tare', 'cornerman'], 'A farm on four chains. Walk up one. The rooster waits in the barn.', boss='The Giant Rooster', trick='His crowing sends you flying. Stay down with Boot Weights and hit him while he crows.', was='Reverend at The Farm, District Two')
place('tunnels', 'The Staple Tunnels', 'dungeon', 2, ['staple_beetle', 'sinker'], 'Dark tunnels. Sinkers only sense heavy footsteps, so turn off your Boot Weights.', need='staple_puller', boss='The Big Stapler', trick='Hit it from behind. Jump to get free when it staples your feet to the floor.', was='The Seamwright at The Understaple')
place('harbour', 'The High Harbour', 'dungeon', 3, ['slosh', 'cornerman'], 'Ships above the Standing Sea. Reach the first one with Moon Springs.', need='moon_springs', boss='The Old Whale', trick='Dodge until she hangs still in the air, then jump up and pull an anchor out. Repeat for all 4.', was='Old Fathom at The Upright Harbour, District Five')
place('tall_office', 'The Tall Office', 'boss', 5, ['counterweights', 'cornerman'], 'The tallest building in Yellow Town. The altar is on the top floor.', need='little_earth', boss='The Moon Thief', trick='Stay heavy on the tilting floor. Right-click the red cords behind her to stun her, then hit.', was='The Registrar, Hale One, in District One')

# --- what you gather ---
raw('staple_scrap', 'Rusty Staple', 'ore', 'Mine the huge old staples sticking out of the ground.')
raw('moon_dust', 'Moon Dust', 'common', 'Dig up the gray ground with a shovel. It\'s everywhere.')
raw('moonstone', 'Moonstone', 'ore', 'White glowing stones on the walls of the Crack.', where='crack', need='tools1', new=True)
raw('dust_potato', 'Moon Potato', 'crop', 'Grows on the Grey Fields. Plant in Moon Dust for more.', where='grey_fields')
raw('ballast_cod', 'Heavy Cod', 'fish', 'Fish in the Standing Sea. Any rod will do.', where='standing_sea')
raw('kite_herring', 'Kite Herring', 'fish', 'Fish in the Standing Sea. Any rod will do.', where='standing_sea')
raw('loose_star', 'Glowing Starfish', 'fish', 'Catch it in the Standing Sea. Needs the Diamond Fishing Rod.', where='standing_sea', need='tide:diamond_fishing_rod')
raw('bent_ship_plate', 'Bent Ship Plate', 'scavenge', 'Hold right-click on the loose plates of the 6 ships in the Ship Graveyard. Each has 2, one well hidden.', where='ship_graveyard', new=True)
raw('bag_silk', 'Balloon Silk', 'drop', 'Dropped by Drifters on the Grey Fields.', where='grey_fields')
raw('fish_oil', 'Lamp Oil', 'drop', 'From Lamplighters on the Lamp Street. They look like desk lamps.', where='lamp_street')
raw('sewn_soil', 'Earth Soil', 'loot', 'In the chests of the Floating Farm.', where='farm')
raw('chain_link', 'Chain Link', 'loot', 'Found in chests on the Floating Farm.', where='farm', new=True)
raw('rooster_claw', 'Rooster Claw', 'miniboss', 'The Giant Rooster drops 4, for the Staple Puller and the Moon Seal.', where='farm', new=True)
raw('big_spring', 'Big Spring', 'loot', 'In the chests of the Staple Tunnels.', where='tunnels', new=True)
raw('giant_staple', 'Giant Staple', 'miniboss', 'The Big Stapler drops 6, for your armor, the Little Earth and the Moon Seal.', where='tunnels', new=True)
raw('block_of_sea', 'Block of Sea', 'loot', 'In the chests of the High Harbour.', where='harbour', new=True)
raw('whale_anchor', 'Whale Anchor', 'miniboss', 'You pull 8 out of the Old Whale, for your weapon, the Little Earth and the Moon Seal.', where='harbour', new=True)
raw('lunar_fragment', 'Moon Core', 'boss', 'The Moon Thief drops 4. Keep one for the Royal Palace.', where='tall_office')
raw('district_cord', 'Red Cord', 'boss', 'The Moon Thief drops 8, the red cords that hang behind her.', where='tall_office')

# --- first steps ---
item('world_map', 'Moon Map', 'Right-click it once, then press M to open the map.', type='gear', new=True)
craft('world_map', 'PPP/PDP/PPP', P='mc:paper', D='moon_dust')
item('hawser', 'Moon Rope', 'Strong rope from Balloon Silk. Holds things together.')
craft('hawser*2', 'S/S/S', S='bag_silk')
item('cod_stone', 'Cod Stone', 'Small and very heavy. Heavy Cods eat them.', new=True)
make('cut', 'cod_stone*2', 'ballast_cod', note='With a knife on the cutting board')
item('weighted_boots', 'Boot Weights', 'Use to switch between heavy and light. While heavy, nothing lifts you, but you jump low.', type='gear')
craft('weighted_boots', 'S S/R R', S='cod_stone', R='hawser')
make('smoke', 'mc:baked_potato', 'dust_potato', note='Easy food for this world')
loose('mc:string*2', 'bag_silk')
item('kite_fin', 'Kite Fin', 'Sharp as a knife. For the edge of your weapon.', new=True)
make('cut', 'kite_fin*2', 'kite_herring', note='With a knife on the cutting board')

# --- the blue fire, and what it melts ---
item('fire_dough', 'Fire Dough', 'Add lava with a Spout to make a Blaze Cake.', new=True)
loose('fire_dough*2', 'dust_potato*2', 'fish_oil*1', 'mc:coal*1')
machine('superheat', 'create:blaze_cake', 'Feed to a Blaze Burner. The blue fire melts moon materials in the mixer.')
make('fill', 'create:blaze_cake', 'fire_dough*1', 'mc:lava_bucket*1', note='Create, our dough instead of the one from the Nether. The Spout takes a quarter of a bucket.')
item('clean_staple', 'Clean Staple', 'A Rusty Staple without rust. Melt it to get Moon Iron.', new=True)
make('wash', 'clean_staple', 'staple_scrap')
make('smelt', 'mc:iron_ingot', 'clean_staple', note='So there is normal iron on the moon too')
item('staple_iron', 'Moon Iron', 'For gear, the Staple Puller and the Little Earth.')
make('superheat', 'staple_iron*2', 'clean_staple*2', 'moon_dust*1')
item('moon_iron_sheet', 'Moon Iron Sheet', 'Flat Moon Iron for armor and lamps.', new=True)
make('press', 'moon_iron_sheet', 'staple_iron')
item('ship_plate', 'Flat Ship Plate', 'Thin, light and strong. For the first three levels of your armor.', new=True)
make('press', 'ship_plate', 'bent_ship_plate')
item('harbour_glass', 'Moon Glass', 'Strong clear glass for the Little Sea and for lamps.', type='block')
make('superheat', 'harbour_glass*4', 'moon_dust*4', 'buried_sun:frost_quartz*1')
item('polished_moonstone', 'Polished Moonstone', 'For armor, tools, the Moon Springs and the Little Earth.', new=True)
make('polish', 'polished_moonstone', 'moonstone')
item('bright_moon_iron', 'Bright Moon Iron', 'For the last armor and tool upgrades and the Moon Seal.', new=True)
make('superheat', 'bright_moon_iron*2', 'staple_iron*2', 'moonstone*1')

# --- the set of this world, level 1 ---
gearset('Moon', weapon='Every third hit lifts the enemy into the air.', armor='Take half damage from falls and from things falling on you.',
        home='Strongest in the air, where Drifters float and Cornermen drop things on you.', was='Lunaris and Registry',
        explore='Double jump, steer in the air and fall softly. A ring shows where you land.')
item('set_weapon', 'Moon Weapon', 'Your class weapon: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' S / S /RGR', S='staple_iron', R='hawser', G='last_migration:wheel_iron', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Moon Helmet', 'Part of the Moon Set.', type='gear', new=True)
craft('set_helmet', 'PSP/ B ', P='moon_iron_sheet', S='ship_plate', B='bag_silk')
item('set_chest', 'Moon Chestplate', 'Part of the Moon Set.', type='gear', new=True)
craft('set_chest', 'P P/SBS/ D ', P='moon_iron_sheet', S='ship_plate', B='bag_silk', D='sleeping_kingdom:dreamweave')
item('set_legs', 'Moon Leggings', 'Part of the Moon Set.', type='gear', new=True)
craft('set_legs', 'PBP/S S', P='moon_iron_sheet', S='ship_plate', B='bag_silk')
item('set_boots', 'Moon Boots', 'Part of the Moon Set.', type='gear', new=True)
craft('set_boots', 'B B/S S', S='ship_plate', B='bag_silk')
item('tools_kit_1', 'Moon Iron Tool Upgrade', 'Use it at a forge, one for each tool. Stone tools work too.', new=True)
craft('tools_kit_1', 'SSS/ R ', S='staple_iron', R='hawser')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Moonstone.')
item('tide:diamond_fishing_rod', 'Diamond Fishing Rod', 'The only rod that catches the Glowing Starfish.', type='gear')
craft('tide:diamond_fishing_rod', '  D/ DR/I R', D='mc:diamond', I='staple_iron', R='hawser', note='Tide, with our metal and rope')

# --- after the Floating Farm: levels 2 and 3 of the weapon, level 2 of armor and tools ---
# The weapon goes the way of the fisherman and gets heavier: rope, Cod Stones, sharp fins, sea, and at last an anchor.
item('weapon_up_2', 'Moon Weapon Level 2', 'Use it at a forge with your Moon Weapon.', new=True)
craft('weapon_up_2', 'RSR/ L /SR ', R='hawser', S='cod_stone', L='chain_link')
upgrade('weapon', 2, 'weapon_up_2', 'Enemies in the air take more damage from you.')
item('weapon_up_3', 'Moon Weapon Level 3', 'Use it at a forge with your Moon Weapon.', new=True)
craft('weapon_up_3', 'FSF/LSL/ S ', F='kite_fin', S='cod_stone', L='chain_link')
upgrade('weapon', 3, 'weapon_up_3', 'You deal double damage while falling.')
# The armor goes the way of the smith and gets springy: plates from old ships, chain, Moonstone, springs, blue fire, and at last a staple.
item('armor_up_2', 'Moon Armor Level 2', 'Use it at a forge, one for each piece of Moon Armor.', new=True)
craft('armor_up_2', 'M M/PLP/ P ', M='polished_moonstone', P='ship_plate', L='chain_link')
upgrade('armor', 2, 'armor_up_2', 'You take less damage while you are in the air.')
item('tools_kit_2', 'Moonstone Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_2', 'MMM/ L ', M='polished_moonstone', L='chain_link')
upgrade('tools', 2, 'tools_kit_2', "Hold a tool to see a ring where you'll land.")
item('staple_puller', 'Staple Puller', 'Opens the door of the Staple Tunnels.', type='key', new=True)
craft('staple_puller', ' CM/ I / E ', C='rooster_claw', M='polished_moonstone', I='staple_iron', E='buried_sun:embersteel')

# --- after the Staple Tunnels: springs under your boots and in your armor ---
item('moon_springs', 'Moon Springs', 'Wear to jump high and land softly. Sneak so nothing can lift you.', type='gear', new=True)
craft('moon_springs', 'W W/MBM/S S', W='last_migration:treadwool', M='polished_moonstone', B='weighted_boots', S='big_spring', note='The Boot Weights are inside now, you need no second pair')
item('armor_up_3', 'Moon Armor Level 3', 'Use it at a forge, one for each piece of Moon Armor.', new=True)
craft('armor_up_3', 'MLM/PSL/ M ', M='polished_moonstone', L='chain_link', P='ship_plate', S='big_spring')
upgrade('armor', 3, 'armor_up_3', 'You can change direction in the middle of a jump.')
item('armor_up_4', 'Moon Armor Level 4', 'Use it at a forge, one for each piece of Moon Armor.', new=True)
craft('armor_up_4', 'BMB/SMS/M M', B='bright_moon_iron', M='polished_moonstone', S='big_spring')
upgrade('armor', 4, 'armor_up_4', 'You can jump one more time in the air.')
item('tools_kit_3', 'Bright Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_3', 'BSB/ M ', B='bright_moon_iron', S='big_spring', M='polished_moonstone')
upgrade('tools', 3, 'tools_kit_3', 'Hold a tool to place blocks in midair with your other hand.')

# --- after the High Harbour: everything is maxed out, before the final boss ---
item('weapon_up_4', 'Moon Weapon Level 4', 'Use it at a forge with your Moon Weapon.', new=True)
craft('weapon_up_4', 'FCF/SCS/FS ', F='kite_fin', S='cod_stone', C='block_of_sea')
upgrade('weapon', 4, 'weapon_up_4', 'Hit an airborne mob again to slam it down and hurt mobs nearby.')
item('weapon_up_5', 'Moon Weapon Level 5', 'Use it at a forge with your Moon Weapon.', new=True)
craft('weapon_up_5', 'FCF/ASA/CFC', F='kite_fin', S='cod_stone', C='block_of_sea', A='whale_anchor')
upgrade('weapon', 5, 'weapon_up_5', 'A slam launches you back into the air.')
item('armor_up_5', 'Moon Armor Level 5', 'Use it at a forge, one for each piece of Moon Armor.', new=True)
craft('armor_up_5', 'BGB/SMS/BSB', B='bright_moon_iron', G='giant_staple', S='big_spring', M='polished_moonstone')
upgrade('armor', 5, 'armor_up_5', 'Sneak in the air to drop fast and knock back all mobs around you.')

# --- things to wear ---
item('paperweight', 'Heavy Charm', 'Wear it: hits push you back less.', type='gear')
craft('paperweight', ' R /CPC', R='hawser', C='cod_stone', P='moon_iron_sheet')
item('clerks_cuff', 'Sea Bracelet', 'Wear it: each hit you land heals you a little.', type='gear')
craft('clerks_cuff', 'PBP/ P ', P='moon_iron_sheet', B='block_of_sea')

# --- the Little Earth that calls the boss: land, sea and light, held by a staple and an anchor ---
item('little_farm', 'Little Farm', 'The land for the Little Earth.', new=True)
craft('little_farm', 'PPP/SSS', P='dust_potato', S='sewn_soil')
item('little_sea', 'Little Sea', 'The sea of the Little Earth, with a Kite Herring in it.', new=True)
craft('little_sea', 'GHG/GBG', G='harbour_glass', H='kite_herring', B='block_of_sea')
item('moon_lamp', 'Star Lamp', 'The light for the Little Earth. Also a lamp.', type='block')
craft('moon_lamp', ' P /GSG/ O ', P='moon_iron_sheet', G='harbour_glass', S='loose_star', O='fish_oil')
item('little_earth', 'Little Earth', 'Summons the Moon Thief when placed on the Tall Office altar.', type='summon', new=True)
big('little_earth', ' PLP /PMMMP/ FGS /PMMMP/ PAP ', P='moon_iron_sheet', M='polished_moonstone', L='moon_lamp', F='little_farm', G='giant_staple', S='little_sea', A='whale_anchor', note='Mechanical Crafters, five by five. It looks like a globe.')
item('carp_pie', 'Heavy Fish Pie', 'Nothing lifts you for 5 minutes. You still jump high.', type='food')
make('cook', 'carp_pie', 'ballast_cod*1', 'dust_potato*2', 'fd:onion*1', 'fd:pie_crust*1')

# --- our piece of the Sky Portal ---
item('office_tile', 'Yellow Tile', 'The yellow stone of Yellow Town. For Corded Tiles and for building.', type='block')
craft('office_tile*8', 'DDD/DYD/DDD', D='moon_dust', Y='mc:yellow_dye')
item('gate_stone', 'Corded Tile', 'The Sky Portal needs 4.', type='block', new=True)
craft('gate_stone*5', 'TCT/CBC/TCT', T='office_tile', C='district_cord', B='bright_moon_iron')
item('gate_seal', 'Moon Seal', 'Goes into the Sky Portal.', type='key', new=True)
craft('gate_seal', ' R /SCA/ B ', R='rooster_claw', S='giant_staple', C='lunar_fragment', A='whale_anchor', B='bright_moon_iron')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:storm_glider', 'Storm Glider', 'Flies farther and faster. Flaps 3 times. Warm air lifts twice as high.', type='gear', new=True)
craft('worldkeepers:storm_glider', 'CCC/MGM/ X ', G='worldkeepers:silk_glider', C='bag_silk', M='staple_iron', X='kite_fin', note='You can also make it in the Giant\'s Bones or on the Battlefield')

# --- people and quests ---
person('pim', 'Pim', 'the moon child', 'The square in Yellow Town where you arrive', was='Pim None')
person('corr', 'Corr', 'the smith', 'The forge on the square in Yellow Town', was='Corr Four')
person('ster', 'Ster', 'the old fisherman', 'The beach of the Standing Sea', was='Ster Five')
person('joss', 'Joss', 'the farmer', 'The small hut at the edge of Yellow Town', was='Joss Two')
person('ines', 'Ines', 'the office worker', 'The front door of the Tall Office', was='Ines One')

quest('map', 'Welcome to the Moon', 'pim', "Don't jump so high! Our neighbor flew away last week. You need a map and Boot Weights.",
      [('Dig Moon Dust, then craft and use the Moon Map.', 'world_map'), ('Cut up a Heavy Cod from the Standing Sea for Cod Stones.', 'cod_stone'), ('Get Balloon Silk from Drifters and craft the Boot Weights.', 'weighted_boots')], 100, 'Paper and bait to start with')
quest('blue_fire', 'Blue Fire', 'corr', "Moon Iron needs blue fire. And for that, my burner wants cake. I'm serious.",
      [('Make a Blaze Cake with Lamp Oil from the Lamp Street.', 'create:blaze_cake'), ('Wash Rusty Staples and melt them over blue fire for Moon Iron.', 'staple_iron')], 80, 'A Lava Bucket to start with. Corr refills it.')
quest('gear1', 'The Moon Set', 'corr', 'Good iron, but too heavy for jumping. The wrecked ships by the sea have thin, strong plates.',
      [('Find Bent Ship Plates in the Ship Graveyard.', 'bent_ship_plate'), ('Press the plates. Craft the Moon Weapon and full Moon Armor.', 'weapon1 armor1'), ('Add the Moon Iron Tool Upgrade. Mine Moonstone in the Crack.', 'tools1 moonstone')], 90)
quest('farm', 'The Giant Rooster', 'joss', "See the floating farm? It's mine, but my giant rooster threw me out. Please send him to bed.",
      [('Walk up a chain to the Floating Farm. Beat the Giant Rooster.', 'beat:farm')], 120, '1 skill point', points=1)
quest('gear2', 'Heavy Weapon, Strong Chain', 'corr', "Chain Links! Hang them on your weapon with Cod Stones. That'll knock anyone down.",
      [('Upgrade your weapon to level 3.', 'weapon2 weapon3'), ('Upgrade your armor to level 2.', 'armor2'), ('Add the Moonstone Tool Upgrade to your tools.', 'tools2')], 90)
quest('tunnels', 'The Noise Under My Bed', 'ines', 'A machine underground keeps me awake! Its door is stapled shut, but a Rooster Claw should open it.',
      [('Craft the Staple Puller with a Rooster Claw.', 'staple_puller'), ('Beat the Big Stapler in the Staple Tunnels.', 'beat:tunnels')], 130, '1 skill point', points=1)
quest('springs', 'Three, Two, One, Jump!', 'pim', "You found springs! Put them on your boots and armor, then jump onto my roof. I'll count!",
      [('Craft the Moon Springs.', 'moon_springs'), ("Jump onto the roof of Pim's house.", ''), ('Upgrade your armor to level 4.', 'armor3 armor4')], 80, 'Moon Springs take you up to the High Harbour')
quest('harbour', 'Help the Old Whale', 'ster', "The Old Whale isn't bad, she's in pain! Please pull the four anchors out of her back.",
      [('Pull all 4 anchors from the Old Whale in the High Harbour.', 'beat:harbour')], 150, '1 skill point', points=1)
quest('maxed', 'An Anchor and a Staple', 'corr', "Two anchors for your weapon, a giant staple for your armor. That's the best I can do.",
      [('Upgrade your weapon to level 5.', 'weapon4 weapon5'), ('Upgrade your armor to level 5.', 'armor5'), ('Add the Bright Tool Upgrade to your tools.', 'tools3')], 110)
quest('little_earth', 'The Little Earth', 'ines', "My boss, the Moon Thief, wants every piece of the Earth. Let's build her a little one!",
      [('Craft the Diamond Fishing Rod and catch a Glowing Starfish in the Standing Sea.', 'tide:diamond_fishing_rod loose_star'), ('Craft the Little Earth.', 'little_earth')], 110)
quest('thief', 'The Moon Thief', 'ines', 'The Moon Thief is on the top floor. Eat first and stay heavy, her floor tilts.',
      [('Put the Little Earth on the altar in the Tall Office. Beat the Moon Thief.', 'beat:tall_office')], 200, '1 skill point, 4 Moon Cores and 8 Red Cords', points=1)
quest('portal', 'Lights in the Dark', 'pim', 'You did it! At night I see a city of gold above us. Our tiles will get you there.',
      [('Make four Corded Tiles and the Moon Seal.', 'gate_stone gate_seal'), ('At the Workshop, open the next world. With all 3 pieces, build the Sky Portal.', '')], 80, '1 of 3 pieces of the Sky Portal')

quest('trial', 'Fight in the Air', 'pim', 'Anyone can fight on the ground. Can you do it in the air? I can. Almost.',
      [('Hit 8 mobs with skills while in the air.', '')], 45, '1 skill point', kind='class', points=1)
quest('pie', 'A Heavy Dinner', 'ster', "I'm so thin the wind lifts me off my chair. A Heavy Fish Pie would keep me down.",
      [('Cook a Heavy Fish Pie for Ster.', 'carp_pie')], 45, '2 Pie Crusts to start with. Then 3 Heavy Fish Pies', kind='side')
quest('field', 'Potatoes in the Dust', 'joss', 'No farm, no soil, but potatoes grow in Moon Dust! Help me harvest them.',
      [('Plant Moon Potatoes in Moon Dust and harvest 5.', 'dust_potato')], 40, 'Onions and your own field', kind='side')
quest('lamps', 'Lamps That Bite', 'corr', "My kids can't play on the Lamp Street. Some of those lamps bite!",
      [('Beat five Lamplighters on the Lamp Street.', '')], 45, 'Four Blaze Cakes', kind='side')

tip('You can see the Tall Office, Floating Farm, Standing Sea and Ship Graveyard on arrival.')
tip('A picture of the Staple Puller hangs at the door of the Staple Tunnels.')
tip('White dust rises where something can lift you. Stay heavy there.')
tip('The altar in the Tall Office shows a faint outline of the Little Earth.')
