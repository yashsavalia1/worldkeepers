from plan import *
world('borrowed_moon', 8, 5, 'The Moon', was='The Borrowed Moon',
      look='A gray moon under a black sky. Pieces of the Earth float above it on long chains.',
      problem='The Moon Thief pulls pieces of the Earth up to the moon. Stop her.',
      boss='The Moon Thief', guide='Pim, the moon child')

# The one special rule: you jump high and fall slowly, so many things here can lift you up. Boot Weights (later Moon Springs) keep you down.

# --- places, from outside to inside ---
place('town', 'Yellow Town', 'town', 0, [], 'Safe. Yellow houses with a forge, a kitchen and a mixer over a Blaze Burner. You can use them all.', was='District One')
place('grey_fields', 'The Grey Fields', 'small', 1, ['drifter', 'tare'], 'Moon Potatoes grow here. Drifters hang in the air and drop silk.', was='The Fields and The Heath')
place('standing_sea', 'The Standing Sea', 'small', 1, ['slosh'], 'A sea that stands up like a wall. Cast your line into it from the beach.', was='The Strand')
place('ship_graveyard', 'The Ship Graveyard', 'small', 1, ['squatter', 'tare'], 'Six ships from the Earth lie broken in the dust beside the Standing Sea. Climb masts, crawl through holes and look for loose plates.')
place('lamp_street', 'The Lamp Street', 'small', 1, ['lamplighter', 'squatter'], 'A street from the Earth, full of lamps. Lamplighters live here and drop Lamp Oil.', was='The Lamps, District Four')
place('crack', 'The Crack', 'small', 1, ['staple_beetle', 'cutout'], 'A deep gap in the moon. You fall slowly, and ledges lead back up. Moonstone shines on the walls.', was='The Crack')
place('farm', 'The Floating Farm', 'dungeon', 1, ['tare', 'cornerman'], 'A green farm that floats on four chains. Walk up a chain to get in. The rooster waits in the barn.', boss='The Giant Rooster', trick='His crowing sends you flying. Put in your Boot Weights to stay down and hit him while he crows.', was='Reverend at The Farm, District Two')
place('tunnels', 'The Staple Tunnels', 'dungeon', 2, ['staple_beetle', 'sinker'], 'Dark tunnels under the biggest staple on the moon. Sinkers only sense heavy footsteps. Take your Boot Weights out.', need='staple_puller', boss='The Big Stapler', trick='Its front is armored, so hit it from behind. Jump to free your feet when it staples them to the floor.', was='The Seamwright at The Understaple')
place('harbour', 'The High Harbour', 'dungeon', 3, ['slosh', 'cornerman'], 'Ships and houses high above the Standing Sea. You\'ll need Moon Springs to reach the first ship.', need='moon_springs', boss='The Old Whale', trick='Four anchors stick in her back. Dodge until she hangs still in the air, then jump up and pull one out.', was='Old Fathom at The Upright Harbour, District Five')
place('tall_office', 'The Tall Office', 'boss', 5, ['counterweights', 'cornerman'], 'The tallest yellow building, in the middle of Yellow Town. The altar stands on the top floor.', need='little_earth', boss='The Moon Thief', trick='Stay heavy. The floor tilts. Click the red cords behind her. Each one stuns her so you can hit her.', was='The Registrar, Hale One, in District One')

# --- what you gather ---
raw('staple_scrap', 'Rusty Staple', 'ore', 'Mine the old staples sticking out of the gray ground. They\'re as big as doors.')
raw('moon_dust', 'Moon Dust', 'common', 'Dig up the gray ground with a shovel. It\'s everywhere.')
raw('moonstone', 'Moonstone', 'ore', 'White glowing stones on the walls of the Crack.', where='crack', need='tools1', new=True)
raw('dust_potato', 'Moon Potato', 'crop', 'Grows on the Grey Fields. Plant one in Moon Dust to get more.', where='grey_fields')
raw('ballast_cod', 'Heavy Cod', 'fish', 'Fish in the Standing Sea. Any rod will do.', where='standing_sea')
raw('kite_herring', 'Kite Herring', 'fish', 'Fish in the Standing Sea. Any rod will do.', where='standing_sea')
raw('loose_star', 'Glowing Starfish', 'fish', 'Fish in the Standing Sea with the Diamond Fishing Rod. No other rod catches it.', where='standing_sea', need='tide:diamond_fishing_rod')
raw('bent_ship_plate', 'Bent Ship Plate', 'scavenge', 'Search the six broken ships in the Ship Graveyard. Each one has 2 loose plates, one of them well hidden.', where='ship_graveyard', new=True)
raw('bag_silk', 'Balloon Silk', 'drop', 'From Drifters, the pale balloons on the Grey Fields. They grab you and lift you up.', where='grey_fields')
raw('fish_oil', 'Lamp Oil', 'drop', 'From Lamplighters on the Lamp Street. They look like desk lamps.', where='lamp_street')
raw('sewn_soil', 'Earth Soil', 'loot', 'In the chests of the Floating Farm.', where='farm')
raw('chain_link', 'Chain Link', 'loot', 'In the chests of the Floating Farm. Spare parts of the chains that hold it.', where='farm', new=True)
raw('rooster_claw', 'Rooster Claw', 'miniboss', 'The Giant Rooster drops 4, twice what you need: for the Staple Puller and the Moon Seal.', where='farm', new=True)
raw('big_spring', 'Big Spring', 'loot', 'In the chests of the Staple Tunnels.', where='tunnels', new=True)
raw('giant_staple', 'Giant Staple', 'miniboss', 'The Big Stapler drops 6, twice what you need: for your armor, the Little Earth and the Moon Seal.', where='tunnels', new=True)
raw('block_of_sea', 'Block of Sea', 'loot', 'In the chests of the High Harbour.', where='harbour', new=True)
raw('whale_anchor', 'Whale Anchor', 'miniboss', 'You pull 8 out of the Old Whale, twice what you need: for your weapon, the Little Earth and the Moon Seal.', where='harbour', new=True)
raw('lunar_fragment', 'Moon Core', 'boss', 'The Moon Thief drops 4. Keep one. You\'ll need it at the very end. Call her again for more.', where='tall_office')
raw('district_cord', 'Red Cord', 'boss', 'The Moon Thief drops 8, the red cords that hang behind her.', where='tall_office')

# --- first steps ---
item('world_map', 'Moon Map', 'Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every dungeon, the boss and the portal.', type='gear', new=True)
craft('world_map', 'PPP/PDP/PPP', P='mc:paper', D='moon_dust')
item('hawser', 'Moon Rope', 'Strong rope from Balloon Silk. Holds things together.')
craft('hawser*2', 'S/S/S', S='bag_silk')
item('cod_stone', 'Cod Stone', 'Small and very heavy. Heavy Cods eat them.', new=True)
make('cut', 'cod_stone*2', 'ballast_cod', note='With a knife on the cutting board')
item('weighted_boots', 'Boot Weights', 'Put them in your boots. Click for heavy mode. Nothing lifts you, but you jump low. Click again to jump high and fall slowly.', type='gear')
craft('weighted_boots', 'S S/R R', S='cod_stone', R='hawser')
make('smoke', 'mc:baked_potato', 'dust_potato', note='Easy food for this world')
loose('mc:string*2', 'bag_silk')
item('kite_fin', 'Kite Fin', 'Sharp as a knife. For the edge of your weapon.', new=True)
make('cut', 'kite_fin*2', 'kite_herring', note='With a knife on the cutting board')

# --- the blue fire, and what it melts ---
item('fire_dough', 'Fire Dough', 'Use a Spout to fill it with lava and make a Blaze Cake. Corr, the smith, gives you lava.', new=True)
loose('fire_dough*2', 'dust_potato*2', 'fish_oil*1', 'mc:coal*1')
machine('superheat', 'create:blaze_cake', 'Feed it to a Blaze Burner. While the fire is blue, the mixer above can melt materials from the moon.')
make('fill', 'create:blaze_cake', 'fire_dough*1', 'mc:lava_bucket*1', note='Create, our dough instead of the one from the Nether. The Spout takes a quarter of a bucket.')
item('clean_staple', 'Clean Staple', 'A Rusty Staple without rust. Melt it to get Moon Iron.', new=True)
make('wash', 'clean_staple', 'staple_scrap')
make('smelt', 'mc:iron_ingot', 'clean_staple', note='So there is normal iron on the moon too')
item('staple_iron', 'Moon Iron', 'The metal of this world. For gear, the Staple Puller and the Little Earth.')
make('superheat', 'staple_iron*2', 'clean_staple*2', 'moon_dust*1')
item('moon_iron_sheet', 'Moon Iron Sheet', 'Flat Moon Iron for armor and lamps.', new=True)
make('press', 'moon_iron_sheet', 'staple_iron')
item('ship_plate', 'Flat Ship Plate', 'Thin, light and strong. For the first three levels of your armor.', new=True)
make('press', 'ship_plate', 'bent_ship_plate')
item('harbour_glass', 'Moon Glass', 'Strong clear glass for the Little Sea and for lamps.', type='block')
make('superheat', 'harbour_glass*4', 'moon_dust*4', 'buried_sun:frost_quartz*1')
item('polished_moonstone', 'Polished Moonstone', 'Smooth Moonstone. For your armor, your tools, the Moon Springs and the Little Earth.', new=True)
make('polish', 'polished_moonstone', 'moonstone')
item('bright_moon_iron', 'Bright Moon Iron', 'Moon Iron melted with Moonstone. For the last levels of your armor and tools, and for the Moon Seal.', new=True)
make('superheat', 'bright_moon_iron*2', 'staple_iron*2', 'moonstone*1')

# --- the set of this world, level 1 ---
gearset('Moon', weapon='Every third hit lifts the enemy into the air.', armor='Take half damage from falls and from things falling on you.',
        home='Made for high jumps: you are strongest in the air, where Drifters float and Cornermen drop things on you.', was='Lunaris and Registry',
        explore='You jump twice, steer in the air and fall softly, and a ring on the ground shows where you will land.')
item('set_weapon', 'Moon Weapon', 'Your class weapon in Moon Iron: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' S / S /RGR', S='staple_iron', R='hawser', G='last_migration:wheel_iron', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Moon Helmet', 'Part of the Moon Set.', type='gear', new=True)
craft('set_helmet', 'PSP/ B ', P='moon_iron_sheet', S='ship_plate', B='bag_silk')
item('set_chest', 'Moon Chestplate', 'Part of the Moon Set.', type='gear', new=True)
craft('set_chest', 'P P/SBS/ D ', P='moon_iron_sheet', S='ship_plate', B='bag_silk', D='sleeping_kingdom:dreamweave')
item('set_legs', 'Moon Leggings', 'Part of the Moon Set.', type='gear', new=True)
craft('set_legs', 'PBP/S S', P='moon_iron_sheet', S='ship_plate', B='bag_silk')
item('set_boots', 'Moon Boots', 'Part of the Moon Set.', type='gear', new=True)
craft('set_boots', 'B B/S S', S='ship_plate', B='bag_silk')
item('tools_kit_1', 'Moon Iron Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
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
item('tools_kit_2', 'Moonstone Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'MMM/ L ', M='polished_moonstone', L='chain_link')
upgrade('tools', 2, 'tools_kit_2', 'Hold a tool to see a ring on the ground where you\'ll land.')
item('staple_puller', 'Staple Puller', 'Pulls out the staple that holds the door of the Staple Tunnels shut.', type='key', new=True)
craft('staple_puller', ' CM/ I / E ', C='rooster_claw', M='polished_moonstone', I='staple_iron', E='buried_sun:embersteel')

# --- after the Staple Tunnels: springs under your boots and in your armor ---
item('moon_springs', 'Moon Springs', 'Wear them under your boots to jump as high as a house and land softly. Sneak to get heavy so nothing can lift you.', type='gear', new=True)
craft('moon_springs', 'W W/MBM/S S', W='last_migration:treadwool', M='polished_moonstone', B='weighted_boots', S='big_spring', note='The Boot Weights are inside now, you need no second pair')
item('armor_up_3', 'Moon Armor Level 3', 'Use it at a forge, one for each piece of Moon Armor.', new=True)
craft('armor_up_3', 'MLM/PSL/ M ', M='polished_moonstone', L='chain_link', P='ship_plate', S='big_spring')
upgrade('armor', 3, 'armor_up_3', 'You can change direction in the middle of a jump.')
item('armor_up_4', 'Moon Armor Level 4', 'Use it at a forge, one for each piece of Moon Armor.', new=True)
craft('armor_up_4', 'BMB/SMS/M M', B='bright_moon_iron', M='polished_moonstone', S='big_spring')
upgrade('armor', 4, 'armor_up_4', 'You can jump one more time in the air.')
item('tools_kit_3', 'Bright Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'BSB/ M ', B='bright_moon_iron', S='big_spring', M='polished_moonstone')
upgrade('tools', 3, 'tools_kit_3', 'Hold a tool in one hand to place blocks in midair with the other.')

# --- after the High Harbour: everything is maxed out, before the final boss ---
item('weapon_up_4', 'Moon Weapon Level 4', 'Use it at a forge with your Moon Weapon.', new=True)
craft('weapon_up_4', 'FCF/SCS/FS ', F='kite_fin', S='cod_stone', C='block_of_sea')
upgrade('weapon', 4, 'weapon_up_4', 'Hit an airborne enemy again to slam it down and hurt nearby enemies.')
item('weapon_up_5', 'Moon Weapon Level 5', 'Use it at a forge with your Moon Weapon. This is the last level.', new=True)
craft('weapon_up_5', 'FCF/ASA/CFC', F='kite_fin', S='cod_stone', C='block_of_sea', A='whale_anchor')
upgrade('weapon', 5, 'weapon_up_5', 'After a slam you jump up high, ready to strike from above again.')
item('armor_up_5', 'Moon Armor Level 5', 'Use it at a forge, one for each piece of Moon Armor. This is the last level.', new=True)
craft('armor_up_5', 'BGB/SMS/BSB', B='bright_moon_iron', G='giant_staple', S='big_spring', M='polished_moonstone')
upgrade('armor', 5, 'armor_up_5', 'Sneak in the air: you drop like a stone and throw back all enemies around you.')

# --- things to wear ---
item('paperweight', 'Heavy Charm', 'Wear it: hits push you back less.', type='gear')
craft('paperweight', ' R /CPC', R='hawser', C='cod_stone', P='moon_iron_sheet')
item('clerks_cuff', 'Sea Bracelet', 'Wear it: each hit you land heals you a little.', type='gear')
craft('clerks_cuff', 'PBP/ P ', P='moon_iron_sheet', B='block_of_sea')

# --- the Little Earth that calls the boss: land, sea and light, held by a staple and an anchor ---
item('little_farm', 'Little Farm', 'The land of the Little Earth, made of Moon Potatoes and Earth Soil.', new=True)
craft('little_farm', 'PPP/SSS', P='dust_potato', S='sewn_soil')
item('little_sea', 'Little Sea', 'The sea of the Little Earth, with a Kite Herring in it.', new=True)
craft('little_sea', 'GHG/GBG', G='harbour_glass', H='kite_herring', B='block_of_sea')
item('moon_lamp', 'Star Lamp', 'The light of the Little Earth, made of a Glowing Starfish. Also a lamp for your house.', type='block')
craft('moon_lamp', ' P /GSG/ O ', P='moon_iron_sheet', G='harbour_glass', S='loose_star', O='fish_oil')
item('little_earth', 'Little Earth', 'Put it on the altar in the Tall Office. The Moon Thief comes to steal it.', type='summon', new=True)
big('little_earth', ' PLP /PMMMP/ FGS /PMMMP/ PAP ', P='moon_iron_sheet', M='polished_moonstone', L='moon_lamp', F='little_farm', G='giant_staple', S='little_sea', A='whale_anchor', note='Mechanical Crafters, five by five. It looks like a globe.')
item('carp_pie', 'Heavy Fish Pie', 'Eat it before the fight: for five minutes nothing lifts you, and you still jump high.', type='food')
make('cook', 'carp_pie', 'ballast_cod*1', 'dust_potato*2', 'fd:onion*1', 'fd:pie_crust*1')

# --- our piece of the Sky Portal ---
item('office_tile', 'Yellow Tile', 'The yellow stone of Yellow Town. For Corded Tiles and for building.', type='block')
craft('office_tile*8', 'DDD/DYD/DDD', D='moon_dust', Y='mc:yellow_dye')
item('gate_stone', 'Corded Tile', 'Yellow Tile tied with Red Cord. Four of them go into the Sky Portal.', type='block', new=True)
craft('gate_stone*5', 'TCT/CBC/TCT', T='office_tile', C='district_cord', B='bright_moon_iron')
item('gate_seal', 'Moon Seal', 'Goes into the Sky Portal. It has a part from every dungeon of the Moon.', type='key', new=True)
craft('gate_seal', ' R /SCA/ B ', R='rooster_claw', S='giant_staple', C='lunar_fragment', A='whale_anchor', B='bright_moon_iron')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:storm_glider', 'Storm Glider', 'Flies even farther and faster. You can flap three times, and warm air throws you twice as high.', type='gear', new=True)
craft('worldkeepers:storm_glider', 'CCC/MGM/ X ', G='worldkeepers:silk_glider', C='bag_silk', M='staple_iron', X='kite_fin', note='You can also make it in the Giant\'s Bones or on the Battlefield')

# --- people and quests ---
person('pim', 'Pim', 'the moon child', 'The square in Yellow Town where you arrive', was='Pim None')
person('corr', 'Corr', 'the smith', 'The forge on the square in Yellow Town', was='Corr Four')
person('ster', 'Ster', 'the old fisherman', 'The beach of the Standing Sea', was='Ster Five')
person('joss', 'Joss', 'the farmer', 'The small hut at the edge of Yellow Town', was='Joss Two')
person('ines', 'Ines', 'the office worker', 'The front door of the Tall Office', was='Ines One')

quest('map', 'Welcome to the Moon', 'pim', 'Careful! Don\'t jump so high! Our neighbor flew away last week. He waved. You need a map and something heavy in your boots.',
      [('Dig Moon Dust with a shovel. Craft the Moon Map and right-click it.', 'world_map'), ('Catch a Heavy Cod in the Standing Sea and cut it up for Cod Stones.', 'cod_stone'), ('Get Balloon Silk from Drifters and craft the Boot Weights.', 'weighted_boots')], 100, 'Paper for the map and bait for your fishing rod, before you start')
quest('blue_fire', 'Blue Fire', 'corr', 'Moon Iron laughs at normal fire. It needs blue fire. And for that, my burner wants cake. I\'m serious.',
      [('Get Lamp Oil on the Lamp Street and make a Blaze Cake.', 'create:blaze_cake'), ('Wash Rusty Staples and melt them over the blue fire. You get Moon Iron.', 'staple_iron')], 80, 'A Lava Bucket before you start. Corr refills it whenever it\'s empty')
quest('gear1', 'The Moon Set', 'corr', 'Good iron! But Moon Iron alone is too heavy for jumping. Ships from the Earth wrecked by the sea have thin, strong plates. Take a look!',
      [('Search the six ships in the Ship Graveyard for Bent Ship Plates.', 'bent_ship_plate'), ('Press them flat. Craft the Moon Weapon and all four pieces of the Moon Armor.', 'weapon1 armor1'), ('Put on the Moon Iron Tool Upgrade at the forge. Mine Moonstone in the Crack.', 'tools1 moonstone')], 90)
quest('farm', 'The Giant Rooster', 'joss', 'See the farm up there? That\'s mine. My rooster grew as big as the barn and threw me out. Please send him to bed.',
      [('Walk up a chain to the Floating Farm and beat the Giant Rooster.', 'beat:farm')], 120, '1 skill point for your first time in this dungeon', points=1)
quest('gear2', 'Heavy Weapon, Strong Chain', 'corr', 'Chain Links! Hang them on your weapon with a few Cod Stones. It\'ll be heavy enough to knock anyone down.',
      [('Bring your weapon to level 3 at the forge.', 'weapon2 weapon3'), ('Bring your armor to level 2 at the forge.', 'armor2'), ('Put the Moonstone Tool Upgrade on your tools at the forge.', 'tools2')], 90)
quest('tunnels', 'The Noise Under My Bed', 'ines', 'Every night a machine underground staples more land to the moon. I can\'t sleep! The door is stapled shut, but a Rooster Claw should do the trick.',
      [('Craft the Staple Puller. The door shows a picture of it.', 'staple_puller'), ('Beat the Big Stapler in the Staple Tunnels.', 'beat:tunnels')], 130, '1 skill point for your first time in this dungeon', points=1)
quest('springs', 'Three, Two, One, Jump!', 'pim', 'You found springs! Put them under your boots and you\'ll jump higher than my house. Corr can use the rest for your armor. I\'ll count!',
      [('Craft the Moon Springs.', 'moon_springs'), ("Jump onto the roof of Pim's house.", ''), ('Bring your armor to level 4 at the forge.', 'armor3 armor4')], 80, 'The Moon Springs bring you up to the High Harbour')
quest('harbour', 'Help the Old Whale', 'ster', 'She\'s not bad. She\'s in pain! Someone put four anchors in her back. I\'m too old to jump that high. Please pull them out.',
      [('Jump up to the High Harbour and pull all four anchors out of the Old Whale.', 'beat:harbour')], 150, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'An Anchor and a Staple', 'corr', 'Two anchors for your weapon, one giant staple for your armor. That\'s the best I can do. Then there\'s just the Moon Thief.',
      [('Bring your weapon to level 5 at the forge.', 'weapon4 weapon5'), ('Bring your armor to level 5 at the forge.', 'armor5'), ('Put the Bright Tool Upgrade on your tools at the forge.', 'tools3')], 110)
quest('little_earth', 'The Little Earth', 'ines', 'My boss is the Moon Thief. She wants every piece of the Earth. Let\'s build her a little one. She\'ll come running.',
      [('Craft the Diamond Fishing Rod and catch a Glowing Starfish in the Standing Sea.', 'tide:diamond_fishing_rod loose_star'), ('Craft the Little Earth. Its picture shows every part.', 'little_earth')], 110)
quest('thief', 'The Moon Thief', 'ines', 'Top floor. Eat something and stay heavy. Her floor tilts. I\'ll wait down here and hold the door. That\'s important too.',
      [('Put the Little Earth on the altar in the Tall Office.', 'beat:tall_office')], 200, '1 skill point, 4 Moon Cores and 8 Red Cords', points=1)
quest('portal', 'Lights in the Dark', 'pim', 'You did it! Nobody\'s pulling on the Earth now. At night I see a city of gold high above us. Our tiles will help you get there.',
      [('Make four Corded Tiles and the Moon Seal.', 'gate_stone gate_seal'), ('Go back to the Workshop. Take the next key, or build the Sky Portal.', '')], 80, 'One of the three pieces of the Sky Portal')

quest('trial', 'Fight in the Air', 'pim', 'Everybody can fight on the ground. Can you do it up there? I can. Well, almost.',
      [('Hit eight enemies with your skills while you are in the air.', '')], 45, '1 skill point', kind='class', points=1)
quest('pie', 'A Heavy Dinner', 'ster', 'I\'m eighty and so thin the wind lifts me off my chair every morning. A Heavy Fish Pie would keep me down.',
      [('Cook a Heavy Fish Pie for Ster.', 'carp_pie')], 45, '2 Pie Crusts, before you start. Then three more Heavy Fish Pies. Eat one to face the Moon Thief', kind='side')
quest('field', 'Potatoes in the Dust', 'joss', 'No farm, no soil, but look! Potatoes grow in Moon Dust! Help me harvest them and you\'ll get a field too.',
      [('Plant Moon Potatoes in Moon Dust and harvest five.', 'dust_potato')], 40, 'Onions for the Heavy Fish Pie, and your own field', kind='side')
quest('lamps', 'Lamps That Bite', 'corr', 'My kids want to play on the Lamp Street again. But some of those lamps bite. Five fewer would help a lot.',
      [('Beat five Lamplighters on the Lamp Street.', '')], 45, 'Four Blaze Cakes', kind='side')

tip('From where you arrive, you can see the Tall Office, the Floating Farm, the Standing Sea and the masts of the Ship Graveyard.')
tip('A big staple holds the door of the Staple Tunnels shut. Beside it hangs a picture of the Staple Puller.')
tip('White dust rises where something can lift you. Stay heavy there.')
tip('Until you bring the Little Earth, a faint outline of it appears on the altar.')
