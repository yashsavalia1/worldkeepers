from plan import *
world('empty_throne', 11, 7, 'The Royal Palace', was='The Empty Throne',
      look='A palace under the stars with 3 courts and an empty throne.',
      problem='The old king is gone. The Chalk King, a living drawing, wants his throne.',
      boss='The Chalk King', guide='Bess, the cook at the palace gate')

# Plain names for creatures: train = Empty Cloak, candlecrab = Walking Chandelier, stand_in = Puppet, errand = Running Servant,
# doorward = Walking Door, stair_sweep = Walking Broom, kneeler = Kneeling Statue, placeholder = Swapper. The others keep theirs.

# --- places, from outside to inside ---
place('gatehouse', 'The Palace Gate', 'town', 0, [], 'Safe. You can use the forge, kitchen and garden beds.', was='The Forecourt')
place('garden', 'The Palace Garden', 'small', 1, ['queue_goose', 'footstool', 'stair_sweep'], 'A pond with 2 kinds of fish, Dock Leaves and geese that follow you.', was='The lawns of The Forecourt')
place('dark_valley', 'The Dark Valley', 'small', 1, ['train', 'candlecrab', 'lamp_moth'], 'Night Poppies grow here. Home of Empty Cloaks and Walking Chandeliers.', was='Night Hollows')
place('paper_land', 'The Paper Land', 'small', 1, ['drawing_hand', 'placeholder'], 'White paper ground with chalk trees. Mine Rough Rubies in the hills.', was='The Margin')
place('puppet_theatre', 'The Puppet Theatre', 'small', 1, ['stand_in'], 'Search the dressing room and balconies for royal costumes. The good chests are backstage.', boss='The Great Puppet', trick='It uses the attacks of all six rulers, one by one. Dodge, then hit it.', was='The Theatre, The Understudy')
place('coach_house', 'The Coach House', 'small', 1, ['errand', 'doorward'], 'Search the 6 old royal coaches. The Empty Coach circles the yard out back.', boss='The Empty Coach', trick='It charges in a straight line. Step aside, then hit it while it turns around.', was='The Empty Sedan')
place('court_sky', 'The Court of Sky', 'dungeon', 2, ['stair_sweep', 'candlecrab', 'kneeler'], 'Freezing halls. Right-click cold fireplaces to light them and get warm.', need='sky_key', boss='The Frost Queen and the Stone King', trick='Dodge her icy breath. When he stomps, he gets stuck in the floor. Hit him then.', was='Hanne Brenn and Edmund Pask')
place('court_roads', 'The Court of Roads', 'dungeon', 3, ['errand', 'doorward', 'train'], 'Halls full of doors. Follow the doors with lit lamps above them.', need='road_key', boss='The Tired King and the Loud Queen', trick='Run to the chair that lights up and hit him when he sits. She shouts before every attack.', was='Abel Latch and Dinah Cope')
place('court_night', 'The Court of Night', 'dungeon', 4, ['lamp_moth', 'stand_in', 'candlecrab'], "A dark house full of beds. Stay near lit lamps or you'll fall asleep.", need='night_key', boss='The Sleep Queen and the Book King', trick='When the lamps go out, run to a lit one. Hit him when he stops reading.', was='Ruth Hallam and Walter Boyce')
place('chair_hall', 'The Throne Hall', 'boss', 5, ['drawing_hand', 'placeholder'], 'The highest hall. A long staircase leads to the empty throne.', need='royal_crown', boss='The Chalk King', trick='He draws 2 old bosses. Beat both, then hit him while he draws the next 2.', was='The First Draft')

# --- what you gather ---
raw('gilt_seam', 'Royal Gold Ore', 'ore', 'Mine it from the golden stripes in the hills around the palace.')
raw('rough_ruby', 'Rough Ruby', 'ore', 'Mine the red stones in the white hills of the Paper Land.', where='paper_land', need='tools1', new=True)
raw('dock_leaf', 'Dock Leaf', 'crop', 'Pick it in the Palace Garden. Plant it and it grows again.', where='garden')
raw('evening_poppy', 'Night Poppy', 'plant', 'Pick it in the Dark Valley. It glows.', where='dark_valley')
raw('tape_eel', 'Ribbon Eel', 'fish', 'Fish in the pond of the Palace Garden. Any rod will do.', where='garden')
raw('sealing_perch', 'Royal Perch', 'fish', 'Fish in the Palace Garden pond with the Royal Fishing Rod.', where='garden', need='tide:netherite_fishing_rod')
raw('mc:feather', 'Feather', 'drop', 'From Queue Geese in the Palace Garden. Any other feather works too.')
raw('livery_cloth', 'Royal Cloth', 'drop', 'From Empty Cloaks in the Dark Valley.', where='dark_valley')
raw('candle_wax', 'Chandelier Wax', 'drop', 'From Walking Chandeliers in the Dark Valley. They hang above you, so look up.', where='dark_valley')
raw('chalk_cord', 'Living Chalk', 'drop', 'From Drawing Hands, the white hands in the Paper Land.', where='paper_land')
raw('coach_handle', 'Golden Coach Handle', 'scavenge', 'Hold right-click on the coach doors in the Coach House. Each of the 6 coaches has 2.', where='coach_house', new=True)
raw('old_costume', 'Old Royal Costume', 'scavenge', 'Hold right-click on the 10 costumes in the dressing room and on the balconies of the Puppet Theatre.', where='puppet_theatre', new=True)
raw('loose_string', 'Puppet String', 'loot', 'In the chests of the Puppet Theatre. For weapon and armor upgrades.', where='puppet_theatre')
raw('puppet_glove', 'Puppet Glove', 'miniboss', 'The Great Puppet drops it. For the Helper Bell.', where='puppet_theatre')
raw('coach_spring', 'Coach Spring', 'miniboss', 'The Empty Coach drops 8. You need 4 for keys and the crown.', where='coach_house', new=True)
raw('rose_window', 'Rose Glass', 'loot', 'In the chests of the Court of Sky. For armor and tools.', where='court_sky')
raw('silver_tray', 'Silver Tray', 'loot', 'In the chests of the Court of Roads. For your weapon.', where='court_roads')
raw('lamp_wick', 'Lamp Wick', 'loot', 'In the chests of the Court of Night. For your armor.', where='court_night')
raw('sky_jewel', 'Sky Jewel', 'miniboss', 'The Frost Queen and the Stone King drop 4. You need 2.', where='court_sky', new=True)
raw('road_jewel', 'Road Jewel', 'miniboss', 'The Tired King and the Loud Queen drop 4. You need 2.', where='court_roads', new=True)
raw('night_jewel', 'Night Jewel', 'miniboss', 'The Sleep Queen and the Book King drop 4. You need 2.', where='court_night', new=True)
raw('seal_of_office', 'Crown Core', 'boss', 'The Chalk King drops 3. You need them all for your own throne.', where='chair_hall')
raw('kings_chalk', "King's Chalk", 'boss', 'The Chalk King breaks into 8 pieces. Use them all for your own throne.', where='chair_hall', new=True)

# --- first steps ---
item('world_map', 'Palace Map', 'Right-click it once, then press M to open the map.', type='gear', new=True)
craft('world_map', 'PPP/PFP/PPP', P='mc:paper', F='mc:feather')
item('state_timber', 'Palace Timber', 'For handles and your own throne.')
make('saw', 'state_timber*4', 'mc:dark_oak_log')
item('red_ribbon', 'Red Ribbon', 'For your weapon, armor, the fishing rod and the crown.', new=True)
make('cut', 'red_ribbon*2', 'tape_eel')

# --- Royal Gold: crush it, wash it, melt it very hot ---
item('crushed_gold', 'Crushed Royal Gold', 'Wash it with a fan and water.', new=True)
make('crush', 'crushed_gold*2', 'gilt_seam')
item('clean_gold', 'Clean Royal Gold', 'Melt it with Bell Metal to get Royal Gold.', new=True)
make('wash', 'clean_gold', 'crushed_gold')
item('gilt_lead', 'Royal Gold', 'For gear, the crown and your own throne.')
make('superheat', 'gilt_lead*4', 'clean_gold*4', 'false_heaven:bell_metal*1')
item('gold_sheet', 'Royal Gold Sheet', 'Thin gold. For keys, armor, the crown and your own throne.', new=True)
make('press', 'gold_sheet', 'gilt_lead')

# --- the set of this world, level 1: what one mines and hunts, and what one finds in the old coaches and the old theatre ---
gearset('Royal', weapon='Each hit deals equal damage to a second nearby enemy.', armor='Half damage from mobs while 2 or more fight you.',
        home="You hit 2 rulers at once, and Walking Doors can't block you.", was='Sovereign and Livery of Office')
item('set_weapon', 'Royal Weapon', 'Your class weapon: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' G /HGH/RT ', G='gilt_lead', H='coach_handle', R='red_ribbon', T='state_timber', note='This is the sword. Every other weapon of the set has its own recipe.')
item('white_fur', 'White Fur', 'Cut from an Old Royal Costume. For armor.', new=True)
make('cut', 'white_fur*2', 'old_costume')
item('set_helmet', 'Royal Helmet', 'Part of the Royal Set.', type='gear', new=True)
craft('set_helmet', 'GWG/C C', W='white_fur', G='gold_sheet', C='livery_cloth')
item('set_chest', 'Royal Chestplate', 'Part of the Royal Set.', type='gear', new=True)
craft('set_chest', 'W W/CGC/GCG', W='white_fur', G='gold_sheet', C='livery_cloth')
item('set_legs', 'Royal Leggings', 'Part of the Royal Set.', type='gear', new=True)
craft('set_legs', 'GWG/C C/G G', W='white_fur', G='gold_sheet', C='livery_cloth')
item('set_boots', 'Royal Boots', 'Part of the Royal Set.', type='gear', new=True)
craft('set_boots', 'W W/G G', W='white_fur', G='gold_sheet')
item('tools_kit_1', 'Royal Gold Tool Upgrade', 'Use it at a forge, one for each tool. Stone tools work too.', new=True)
craft('tools_kit_1', 'GGG/ T ', G='gilt_lead', T='state_timber')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Rough Ruby.')

# --- rubies ---
item('crown_ruby', 'Crown Ruby', 'For your weapon, tools, the court keys and the crown.', new=True)
make('polish', 'crown_ruby', 'rough_ruby')
item('ruby_plate', 'Ruby Plate', 'A ruby set in gold. For tools and the crown.', new=True)
make('deploy', 'ruby_plate', 'gold_sheet', 'crown_ruby')
item('tide:netherite_fishing_rod', 'Royal Fishing Rod', 'The best rod of all. Only this rod catches the Royal Perch.', type='gear')
craft('tide:netherite_fishing_rod', '  J/ GR/T R', J='crown_ruby', G='gilt_lead', R='red_ribbon', T='state_timber', note='Tide, with our gold and without netherite')

# --- the bell that calls a helper: rulers fight as two, so you do too ---
item('chalk_dust', 'Chalk Dust', 'Mix it with Poppy Juice to get Royal Paint.', new=True)
make('mill', 'chalk_dust*2', 'chalk_cord')
item('poppy_juice', 'Poppy Juice', 'A blue liquid. It wakes up chalk.', new=True)
make('drain', 'poppy_juice', 'evening_poppy', note='A new liquid')
item('royal_paint', 'Royal Paint', 'For the Helper Bell, your weapon and the crown.', new=True)
make('mix', 'royal_paint*2', 'chalk_dust*2', 'poppy_juice*1')
item('helper_bell', 'Helper Bell', 'Calls the last miniboss you beat to help you for 20 seconds.', type='gear', new=True)
craft('helper_bell', ' S /BPB/ G ', S='loose_string', B='false_heaven:bell_metal', P='royal_paint', G='puppet_glove')
item('smoked_perch', 'Smoked Royal Perch', 'Goes into the Palace Soup.', new=True)
make('smoke', 'smoked_perch', 'sealing_perch')
item('dock_soup', 'Palace Soup', 'Stops frost and sleep in the courts for 10 minutes.', type='food')
make('cook', 'dock_soup', 'smoked_perch*1', 'dock_leaf*2', 'fd:onion*1')

# --- level 2, before the first court: more handles and more fur, a ruby or ghost cloth, and string from the theatre ---
# The weapon goes the way of the jeweler and the painter: golden handles, rubies, living paint, silver, and the strong metals of the old worlds.
item('weapon_up_2', 'Royal Weapon Level 2', 'Use it at a forge with your Royal Weapon.', new=True)
craft('weapon_up_2', 'HGH/ J /SHB', H='coach_handle', G='gilt_lead', J='crown_ruby', S='loose_string', B='seventh_expedition:battle_sulfur')
upgrade('weapon', 2, 'weapon_up_2', 'Every enemy you beat makes you hit harder for ten seconds.')
# The armor goes the way of the tailor: fur, ghost cloth, feathers, glass, candles, and the soft and shiny things of the old worlds.
item('ghost_cloth', 'Ghost Cloth', 'For armor and the crown.', new=True)
make('haunt', 'ghost_cloth', 'livery_cloth')
item('armor_up_2', 'Royal Armor Level 2', 'Use it at a forge, one for each piece of Royal Armor.', new=True)
craft('armor_up_2', 'WHW/FSF/ W ', W='white_fur', H='ghost_cloth', S='loose_string', F='mc:feather')
upgrade('armor', 2, 'armor_up_2', 'Crouch to hide from enemies for five seconds. Works once a minute.')

# --- one key for each court. Each key needs something from the place before ---
item('sky_key', 'Sky Court Key', 'Opens the Court of Sky. The door shows a picture of it.', type='key', new=True)
craft('sky_key', 'JF/SG/A ', J='crown_ruby', F='mc:feather', S='coach_spring', G='gold_sheet', A='false_heaven:sky_gold')
item('road_key', 'Road Court Key', 'Opens the Court of Roads. The door shows a picture of it.', type='key', new=True)
craft('road_key', 'JH/SG/W ', J='crown_ruby', H='hard_glass', S='coach_spring', G='gold_sheet', W='last_migration:treadwool')
item('night_key', 'Night Court Key', 'Opens the Court of Night. The door shows a picture of it.', type='key', new=True)
craft('night_key', 'JV/SG/D ', J='crown_ruby', V='palace_silver', S='coach_spring', G='gold_sheet', D='sleeping_kingdom:dreamweave')

# --- what the chests of the courts are good for ---
item('hard_glass', 'Hard Rose Glass', 'For armor, tools, the Road Court Key, crown and your own throne.', new=True)
make('blast', 'hard_glass', 'rose_window')
item('palace_silver', 'Palace Silver', 'For your weapon, the Night Court Key, crown and your own throne.', new=True)
make('smelt', 'palace_silver', 'silver_tray')
item('red_wax', 'Hot Red Wax', 'A hot liquid. Pour it around a Lamp Wick.', new=True)
make('heat', 'red_wax*2', 'candle_wax*2', 'mc:red_dye*1', note='A new liquid. One mix is enough for two candles')
item('royal_candle', 'Royal Candle', 'For armor, the crown and your own throne.', new=True)
make('fill', 'royal_candle', 'lamp_wick', 'red_wax')

# --- levels 3 and 4: the Court of Sky is good for armor and tools, the Court of Roads for the weapon, the Court of Night for armor ---
item('weapon_up_3', 'Royal Weapon Level 3', 'Use it at a forge with your Royal Weapon.', new=True)
craft('weapon_up_3', 'JPJ/SMS/PJ ', J='crown_ruby', P='royal_paint', S='loose_string', M='borrowed_moon:staple_iron')
upgrade('weapon', 3, 'weapon_up_3', 'A painted copy of your weapon joins every 3rd hit.')
item('armor_up_3', 'Royal Armor Level 3', 'Use it at a forge, one for each piece of Royal Armor.', new=True)
craft('armor_up_3', 'H H/LWL/RHR', H='ghost_cloth', L='hard_glass', W='last_migration:treadwool', R='red_ribbon')
upgrade('armor', 3, 'armor_up_3', 'Roll just before a hit to heal a little.')
item('tools_kit_2', 'Ruby Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_2', 'PHP/ G ', P='ruby_plate', H='hard_glass', G='gilt_lead')
upgrade('tools', 2, 'tools_kit_2', 'Each ore block drops one extra piece.')
item('weapon_up_4', 'Royal Weapon Level 4', 'Use it at a forge with your Royal Weapon.', new=True)
craft('weapon_up_4', 'PVP/VIV/JPJ', P='royal_paint', V='palace_silver', I='bone_orchard:giantiron_ingot', J='crown_ruby')
upgrade('weapon', 4, 'weapon_up_4', 'The less health a boss has left, the harder you hit it.')
item('armor_up_4', 'Royal Armor Level 4', 'Use it at a forge, one for each piece of Royal Armor.', new=True)
craft('armor_up_4', 'HKH/DWD/HKH', H='ghost_cloth', K='royal_candle', D='dock_leaf', W='sleeping_kingdom:dreamweave')
upgrade('armor', 4, 'armor_up_4', 'Ring the Helper Bell, and nothing can hurt you for three seconds.')

# --- level 5: one jewel for the weapon, one for the armor, one for the tools. Maxed out before the final boss ---
item('weapon_up_5', 'Royal Weapon Level 5', 'Use it at a forge with your Royal Weapon.', new=True)
big('weapon_up_5', '  E  / PVP / PVP /BVXVB/  J  ', E='buried_sun:embersteel', P='royal_paint', V='palace_silver', B='false_heaven:bell_metal', X='road_jewel', J='crown_ruby', note='Five wide, five high, in the shape of a sword')
upgrade('weapon', 5, 'weapon_up_5', 'Sneak and hit: the last 3 mobs you killed fight for you.')
item('armor_up_5', 'Royal Armor Level 5', 'Use it at a forge, one for each piece of Royal Armor.', new=True)
big('armor_up_5', 'H   H/HKNKH/ HAH / SKS ', H='ghost_cloth', K='royal_candle', N='night_jewel', A='museum:sea_amber', S='firstmark:signal_crystal', note='Five wide, four high, in the shape of a coat')
upgrade('armor', 5, 'armor_up_5', 'Once every five minutes you stand up again instead of dying.')
item('tools_kit_3', 'Jewel Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_3', 'PXP/HQH', P='ruby_plate', X='sky_jewel', H='hard_glass', Q='workshop:graphite')
upgrade('tools', 3, 'tools_kit_3', 'Your tool switches automatically to the one you need.')

# --- the Royal Crown, parts 1 to 3: one point from each court ---
item('sky_point', 'Sky Crown Point', 'Royal Crown part 1 of 5. The Court of Sky, a feather and Frost Quartz.', new=True)
craft('sky_point', ' J /HFH/Q Q', J='sky_jewel', H='hard_glass', F='mc:feather', Q='buried_sun:frost_quartz')
item('palace_clockwork', 'Palace Clockwork', 'Tiny royal coach wheels. For the Road Crown Point.', new=True)
assembly('palace_clockwork', 'gold_sheet', 'deploy museum:afterbrass', 'deploy last_migration:wheel_iron', 'deploy coach_spring', 'press')
item('road_point', 'Road Crown Point', 'Royal Crown part 2 of 5. The Court of Roads, Palace Clockwork and two old metals.', new=True)
craft('road_point', ' J /SCS/F W', J='road_jewel', S='palace_silver', C='palace_clockwork', F='firstmark:firstmark_steel', W='seventh_expedition:proofsteel')
item('night_point', 'Night Crown Point', 'Royal Crown part 3 of 5. The Court of Night, two candles and three old treasures.', new=True)
craft('night_point', ' J /LML/D A', J='night_jewel', L='royal_candle', M='borrowed_moon:moonstone', A='bone_orchard:bone_amber', D='sleeping_kingdom:dream_silver')

# --- parts 4 and 5: the ring and the cushion. Mining, fishing, hunting and farming ---
item('crown_ring', 'Crown Ring', 'Royal Crown part 4 of 5. Mining, fishing and Tack Steel.', new=True)
big('crown_ring', ' GPTPG /G     G/ GTRTG ', G='gold_sheet', P='ruby_plate', T='workshop:tacksteel', R='red_ribbon', note='Seven wide, three high, in the shape of a ring')
item('royal_cushion', 'Royal Cushion', 'Royal Crown part 5 of 5. Hunting and farming. Your own throne needs three more.', new=True)
make('compact', 'royal_cushion', 'livery_cloth*2', 'mc:feather*2', 'dock_leaf*2')

# --- all five together ---
item('royal_crown', 'Royal Crown', 'Place on the empty throne to summon the Chalk King.', type='summon', new=True)
big('royal_crown', '   R   /S JCJ N/ PCOCP /   K   ', C='ghost_cloth', S='sky_point', R='road_point', N='night_point', J='crown_ruby', P='royal_paint', O='crown_ring', K='royal_cushion', note='Seven wide, four high: three points, Ghost Cloth inside, the ring, and the cushion below')

# --- the last thing of all: your own throne, with the core of every world in its back ---
item('world_throne', 'Throne of All Worlds', 'Place at home. Sit on it to travel to any world.', type='gear', new=True)
big('world_throne', '  XGXGX  /  HaRbH  /  GcCdG  /  SeRfS  /  GgChG  /L TiRjT L/TCTKKKTCT/ CGC CGC / T     T ',
    X='seal_of_office', a='firstmark:waystone_chip', b='museum:stopped_minute', c='workshop:master_rivet', d='buried_sun:solar_core', e='last_migration:milestone',
    f='sleeping_kingdom:wink', g='bone_orchard:wishbone', h='borrowed_moon:lunar_fragment', i='seventh_expedition:hard_lesson', j='false_heaven:held_breath',
    G='gold_sheet', R='crown_ruby', H='hard_glass', S='palace_silver', L='royal_candle', K='royal_cushion', C='kings_chalk', T='state_timber',
    note='Nine wide, nine high, in the shape of a throne: a high back with all cores, three Crown Cores on top like a crown, a candle on each arm, three cushions')

# --- the people. Marta and Tolly came along from the first world ---
person('bess', 'Bess', 'the cook', 'The kitchen at the Palace Gate', was='Bess Wick')
person('marta', 'Marta', 'the smith', 'The forge at the Palace Gate', was='Marta Hask, from Firstmark')
person('tolly', 'Tolly', 'the mapmaker', 'Right beside the portal, with a pile of paper', was='Tolly Rule, from Firstmark')
person('nora', 'Nora', 'the old fighter', 'The big stairs behind the Palace Gate', was='Nora Stagg')
person('phyllis', 'Phyllis', 'the lamp keeper', 'Under the ten big lamps, on her ladder', was='Phyllis Gray')
person('basil', 'Basil', 'the gardener', 'The Palace Garden, with a bucket of green paint', was='Basil Munt')

quest('map', 'The Biggest House of All', 'tolly', "There you are! Get me a feather from those geese and we'll draw a map of this palace.",
      [('Get a feather from the Queue Geese in the Palace Garden.', 'mc:feather'), ('Craft the Palace Map and right-click it.', 'world_map')], 100, 'The map shows the three courts and the throne')
quest('gold', 'Royal Gold', 'marta', "Yes, it's me! Let's melt some Royal Gold. The old coaches have golden handles for your weapon.",
      [('Crush, wash and melt your first Royal Gold.', 'gilt_lead'), ('Take golden handles off the old coaches in the Coach House.', 'coach_handle'), ('Craft the Royal Weapon for your class at a crafting table.', 'weapon1')], 180, '5 Bell Metal and 2 Blaze Cakes before you start')
quest('ruby', 'Red Stones, White Hills', 'basil', 'The Paper Land eats more of my garden every night! Collect its red stones, please. But make some armor first.',
      [('Find Old Royal Costumes in the Puppet Theatre and craft the Royal Armor.', 'old_costume armor1'), ('Put the Royal Gold Tool Upgrade on your tools at the forge.', 'tools1'), ('Mine a Rough Ruby in the Paper Land and polish it.', 'crown_ruby')], 180)
quest('puppet', 'Never Fight Alone', 'nora', "I fought the palace's rulers alone and lost. You need a helper! Beat the Great Puppet to get one.",
      [('Beat the Great Puppet in the Puppet Theatre.', 'beat:puppet_theatre'), ('Craft the Helper Bell and ring it in a fight.', 'helper_bell')], 220, 'A miniboss that fights on your side')
quest('coach', 'The Coach Without a Driver', 'phyllis', 'A coach with no driver hit my ladder, with me on it! Get stronger, then please stop it.',
      [('Upgrade your weapon and armor to level 2 at the forge.', 'weapon2 armor2'), ('Beat the Empty Coach behind the Coach House. Take 4 Coach Springs.', 'beat:coach_house coach_spring')], 220, 'Three springs for the court keys, one for the crown')
quest('sky', 'The Court of Sky', 'bess', 'The Frost Queen freezes my soup! The Stone King breaks my plates! Eat something warm, then stop them.',
      [('Craft the Sky Court Key.', 'sky_key'), ('Beat the Frost Queen and the Stone King.', 'beat:court_sky')], 300, '1 skill point and two Sky Jewels', points=1)
quest('roads', 'The Court of Roads', 'nora', 'I got lost in the Court of Roads for three days. Follow the lit lamps. Hit the king when he sits.',
      [('Upgrade your weapon and armor to level 3 at the forge.', 'weapon3 armor3'), ('Craft the Road Court Key.', 'road_key'), ('Beat the Tired King and the Loud Queen.', 'beat:court_roads')], 300, '1 skill point and two Road Jewels', points=1)
quest('night', 'The Court of Night', 'phyllis', 'The Sleep Queen keeps putting out my lamps. Stay in the light, and run when it gets dark.',
      [('Upgrade your weapon to level 4 and use the Ruby Tool Upgrade.', 'weapon4 tools2'), ('Craft the Night Court Key.', 'night_key'), ('Beat the Sleep Queen and the Book King.', 'beat:court_night')], 300, '1 skill point and two Night Jewels', points=1)
quest('maxed', 'The Best There Is', 'marta', 'One jewel each for your weapon, armor and tools. Then only the Chalk King is left.',
      [('Upgrade your weapon and armor to level 5 at the forge.', 'weapon5 armor4 armor5'), ('Put the Jewel Tool Upgrade on your tools at the forge.', 'tools3')], 250, 'Weapon, armor and tools are maxed out, for good')
quest('crown', 'A Crown for the Chalk King', 'tolly', "The Chalk King wants a crown. Make one and he'll come to us. I drew all five parts.",
      [('Craft the Royal Crown. Its picture shows every part.', 'royal_crown')], 300)
quest('king', 'The Empty Throne', 'nora', "Put the crown on the throne and the Chalk King will come. We're all behind you!",
      [('Put the Royal Crown on the empty throne. Beat the Chalk King.', 'beat:chair_hall')], 450, "1 skill point, 3 Crown Cores and 8 pieces of King's Chalk", points=1)
quest('throne', 'Your Own Throne', 'marta', 'One last project, our biggest yet: your own throne. It takes a core from every world.',
      [('Get a core from every world. Call bosses again for missing ones.', 'firstmark:waystone_chip museum:stopped_minute workshop:master_rivet buried_sun:solar_core last_migration:milestone sleeping_kingdom:wink bone_orchard:wishbone borrowed_moon:lunar_fragment seventh_expedition:hard_lesson false_heaven:held_breath seal_of_office'),
       ('Craft the Throne of All Worlds.', 'world_throne')], 300, 'Sit on it at home and travel to any world')

quest('trial', 'The Last Class Trial', 'nora', 'You know all your skills by now. But do you use them all?',
      [('Kill 12 mobs without using the same skill twice in a row.', '')], 120, '1 skill point', kind='class', points=1)
quest('soup', 'The Fish That Laughs', 'bess', "A perch in the pond laughs at every rod. Catch it and I'll teach you my best soup.",
      [('Craft the Royal Fishing Rod and catch a Royal Perch in the Palace Garden.', 'tide:netherite_fishing_rod sealing_perch'), ('Smoke the fish and make Palace Soup.', 'dock_soup')], 100, 'Free food in the kitchen. Palace Soup keeps frost and sleep away.', kind='side')
quest('geese', 'Five Geese in a Row', 'basil', "My geese are everywhere! Get close and they'll follow you. Bring them back to the pond, would you?",
      [('Lead 5 Queue Geese to the pond in the Palace Garden.', '')], 100, "16 Feathers for armor, the crown and your throne's cushions", kind='side')
quest('chandeliers', 'Lamps With Legs', 'phyllis', 'My chandeliers grew legs! Now they jump on people in the Dark Valley. Look up!',
      [('Beat five Walking Chandeliers in the Dark Valley.', 'candle_wax')], 100, 'Twelve Hall Lights: lamps for your home that never go out', kind='side')

tip("A big lamp hangs over the Throne Hall for each world you've saved.")
tip('Court doors show the key they need. The empty throne shows the crown.')
tip("Beat a court's rulers and its windows light up.")
tip('Things you can still search glow faintly, like coach doors, hat stands and chests.')
