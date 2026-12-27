from plan import *
world('sleeping_kingdom', 6, 4, 'The Dream Kingdom', was='The Sleeping Kingdom',
      look='Violet lavender fields, beds under the trees and a castle shaped like a giant bed.',
      problem='The king can\'t sleep and attacks everyone. Every place exists twice, once awake and once in the dream.',
      boss='The Sleepless King', guide='Mabel, the night guard')

# --- places, from outside to inside ---
place('lull', 'Lull Village', 'town', 0, [], 'Safe, awake and in the dream. Forge, kitchen, a fan and many free beds.', was='Lull')
place('lavender_fields', 'The Lavender Fields', 'small', 1, ['drape', 'linen_moth'], 'Purple rows stretch to the hills, full of walking bed sheets. Big moths fly here when you\'re awake.', was='The Lavender Rows')
place('pine', 'The Tall Pine', 'small', 1, ['eider'], 'Fat ducks nest around it. Its ladder is only there in the dream. A good chest stands at the top.', was='The Lighthouse Pine')
place('maze', 'The Hedge Maze', 'small', 1, ['mare'], 'When you\'re awake, the hedges block your way. In the dream, there are gaps, but black horses hunt you.', need='dream_lantern', was='The Clipped Mile')
place('mill', 'The Weaving Mill', 'dungeon', 1, ['crumb', 'dust_bunny'], 'Climb over the old looms downstairs and search them. Pull a lever on each of three floors to open the wheel pool.', boss='The Giant Pike', trick='It charges in a straight line. Step aside and hit it while it is stuck.', was='The Weir Mill')
place('belfry', 'The Clock Tower', 'dungeon', 3, ['alarm_clock', 'night_light'], 'Half the stairs appear only in the dream. The other half appear only when you\'re awake. Switch as you climb.', need='tower_key dream_lantern', boss='The Clock Keeper', trick='Rings of light spread out when he strikes his bell. Jump over them, then hit him.', was='The Old Belfry')
place('shut_gate', 'The Haunted Gatehouse', 'dungeon', 4, ['host', 'folding_bed'], 'Its iron doors are only open while you are awake. Its walls only have holes in the dream.', need='gate_bell', boss='The Ghost Crowd', trick='You can\'t hurt them while their arms are linked. Enter the dream to hit them while they\'re apart.', was='The Shut Gate')
place('kings_house', "The King's Castle", 'boss', 5, ['big_teddy', 'yawn'], "The biggest building, shaped like a bed. Yawns in the halls put you to sleep. The altar is the King's Bed.", need='kings_pillow', boss='The Sleepless King', trick='When he yawns, step into the dream. He sleeps there for five seconds, so hit him.', was="The King's House")

# --- what you gather ---
raw('dream_thread', 'Dream Thread', 'ore', 'Mine it from Dream Veins, the violet stripes in rocks and caves.', where='rocks and caves everywhere')
raw('dream_silver', 'Dream Silver', 'ore', 'Only appears in the dream. Switch with the Dream Lantern, then mine the shining silver.', where='rocks and caves, only in the dream', need='tools1 dream_lantern', new=True)
raw('lavender', 'Lavender', 'crop', 'Pick it in the Lavender Fields. You can plant it anywhere.', where='lavender_fields')
raw('old_linen', 'Old Bed Sheet', 'drop', 'From Drapes, the walking bed sheets in the Lavender Fields. Find them both awake and in the dream.', where='lavender_fields')
raw('moth_dust', 'Moth Powder', 'drop', 'From Linen Moths, the big moths in the Lavender Fields. They only appear when you\'re awake.', where='lavender_fields')
raw('eider_down', 'Soft Feather', 'drop', 'From Eiders, the fat ducks at the Tall Pine.', where='pine')
raw('black_horsehair', 'Black Horse Hair', 'drop', 'From Mares, the black horses in the Hedge Maze. They only appear in the dream.', where='maze')
raw('pillow_puffer', 'Pillow Puffer', 'fish', 'Fish in the pond beside the Weaving Mill. Any rod will do.', where='mill')
raw('cloth_knife', 'Rusty Cloth Knife', 'scavenge', 'Search the 8 old looms on the ground floor of the Weaving Mill. A knife glints in each one.', where='mill', new=True)
raw('loom_needle', 'Loom Needle', 'loot', 'In the chests of the Weaving Mill.', where='mill', new=True)
raw('pike_tooth', 'Pike Tooth', 'miniboss', 'The Giant Pike drops 4, twice what you need.', where='mill', new=True)
raw('bed_spring', 'Strong Spring', 'loot', 'In the chests of the Clock Tower.', where='belfry')
raw('bell_clapper', 'Bell Hammer', 'miniboss', 'The Clock Keeper drops 4, twice what you need.', where='belfry')
raw('red_velvet', 'Red Velvet', 'loot', 'In the chests of the Haunted Gatehouse.', where='shut_gate', new=True)
raw('royal_crest', 'Dull Royal Badge', 'miniboss', 'The Ghost Crowd drops 4, twice what you need.', where='shut_gate', new=True)
raw('wink', 'Dream Core', 'boss', 'The Sleepless King drops 4. Keep one. You\'ll need it at the very end. Summon him again for more.', where='kings_house')
raw('sleep_sand', 'Sleep Sand', 'boss', 'The Sleepless King drops 12 when you beat him.', where='kings_house', new=True)

# --- first steps: dream fire and dream cloth ---
item('world_map', 'Dream Kingdom Map', 'Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every dungeon, the boss and the portal.', type='gear', new=True)
craft('world_map', 'PPP/PLP/PPP', P='mc:paper', L='lavender')
item('dream_fire', 'Dream Fire', 'Put it in front of a fan to turn items in the airflow into dream items.', type='machine', new=True)
machine('haunt', 'dream_fire', 'A fan blows through the fire. Throw things into the wind, wait, then pick them up.')
craft('dream_fire', ' L /LCL/TTT', L='lavender', C='mc:campfire', T='dream_thread', note="Works like Create's soul fire in front of a fan. Soul fire itself is not needed.")
item('clean_linen', 'Clean Bed Sheet', 'Weave it together with Dream Thread.', new=True)
make('wash', 'clean_linen', 'old_linen', note='Fan and water')
item('woven_cloth', 'Woven Cloth', 'Blow air through Dream Fire onto it to make Dream Cloth.', new=True)
craft('woven_cloth*3', 'TLT/LTL', T='dream_thread', L='clean_linen')
item('dreamweave', 'Dream Cloth', 'The cloth of this world. For the Dream Set, the lantern and the pillow.')
make('haunt', 'dreamweave', 'woven_cloth')
item('dream_lantern', 'Dream Lantern', 'One click takes you to the same spot in the dream. Click again to wake up.', type='gear')
craft('dream_lantern', ' D /DAD/ L ', D='dreamweave', A='museum:sea_amber', L='mc:lantern')

# --- polishing ---
item('create:red_sand_paper', 'Red Sand Paper', 'Hold it with the rough item in your other hand. Hold right-click.', type='machine')
machine('polish', 'create:red_sand_paper', 'Makes dull things shine and rough things sharp.')
loose('create:red_sand_paper', 'mc:paper*1', 'moth_dust*1', note="Instead of Create's own recipe")
item('sharp_knife', 'Sharp Cloth Knife', 'The blade of your Dream Weapon, for levels 1 and 2.', new=True)
make('polish', 'sharp_knife', 'cloth_knife')

# --- the set of this world, level 1 ---
gearset('Dream', weapon='A dream copy of you repeats each hit for much less damage.', armor='Your steps make no sound, so enemies notice you later.',
        home='Made for nightmares: Mares and ghosts hurt you less, and no Yawn can put you to sleep.', was='Somnium and Eiderdown',
        explore='Half of every place is hidden: you fall softly when the floor disappears, nobody hears your steps, and your tools ring near things on the other side.')
item('set_weapon', 'Dream Weapon', 'Your class weapon for this world: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' K / K / D ', K='sharp_knife', D='dreamweave', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Dream Helmet', 'Part of the Dream Set.', type='gear', new=True)
craft('set_helmet', 'DFD', D='dreamweave', F='eider_down')
item('set_chest', 'Dream Chestplate', 'Part of the Dream Set.', type='gear', new=True)
craft('set_chest', 'D D/F F', D='dreamweave', F='eider_down')
item('set_legs', 'Dream Leggings', 'Part of the Dream Set.', type='gear', new=True)
craft('set_legs', 'DFD/F F', D='dreamweave', F='eider_down')
item('set_boots', 'Dream Boots', 'Part of the Dream Set.', type='gear', new=True)
craft('set_boots', 'D D', D='dreamweave')
item('tools_kit_1', 'Dream Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
craft('tools_kit_1', 'TGT/ D ', T='workshop:tacksteel', G='workshop:graphite', D='dreamweave')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Dream Silver.')

# --- silver ---
item('silver_sheet', 'Silver Sheet', 'For your weapon and tools, and for thread and mirrors.', new=True)
make('press', 'silver_sheet', 'dream_silver')
item('silver_thread', 'Silver Thread', 'Shiny thread for the pillow, the rod and the charm.')
make('cut', 'silver_thread*3', 'silver_sheet', note='With a knife on the cutting board')
item('silver_mirror', 'Silver Mirror', 'For the last two weapon levels and the Dream Seal.', new=True)
make('polish', 'silver_mirror', 'silver_sheet')
item('sharp_tooth', 'Sharp Tooth', 'For your last tool heads.', new=True)
make('polish', 'sharp_tooth', 'pike_tooth')
item('dream_down', 'Dream Feather', 'So light that it floats. For armor, the charm and the pillow.', new=True)
make('haunt', 'dream_down', 'eider_down')

item('tide:crystal_fishing_rod', 'Crystal Fishing Rod', 'Faster than the golden fishing rod.', type='gear')
craft('tide:crystal_fishing_rod', '  C/ CT/S T', C='firstmark:signal_crystal', T='silver_thread', S='mc:stick', note='Tide, with our silver')
item('eider_feather', 'Feather Charm', 'Wear it. You land softly from any height.', type='gear')
craft('eider_feather', 'T T/ F ', T='silver_thread', F='dream_down')

# --- the two keys ---
item('tower_key', 'Clock Tower Key', 'Opens the Clock Tower. The door shows a picture of it.', type='key', new=True)
craft('tower_key', 'TS/ N', T='pike_tooth', S='dream_silver', N='loom_needle')
item('gate_bell', 'Gate Bell', 'Ring it at the Haunted Gatehouse. The front door opens.', type='key', new=True)
craft('gate_bell', ' P /SBS/ H ', P='bed_spring', S='silver_sheet', B='museum:afterbrass', H='bell_clapper')

# --- levels 2 to 5 ---
# The weapon goes the way of the dreamer: after the old knives come silver, mirrors and the hair of the Mares, all from the dream. Dungeons: mill, then tower.
item('weapon_up_2', 'Dream Weapon Level 2', 'Use it at a forge with your Dream Weapon.', new=True)
craft('weapon_up_2', 'KNK/SKS', K='sharp_knife', N='loom_needle', S='silver_sheet')
upgrade('weapon', 2, 'weapon_up_2', 'Your first hit after using the Dream Lantern is twice as strong.')
item('weapon_up_3', 'Dream Weapon Level 3', 'Use it at a forge with your Dream Weapon.', new=True)
craft('weapon_up_3', 'SNS/HSH/ N ', S='silver_sheet', N='loom_needle', H='black_horsehair')
upgrade('weapon', 3, 'weapon_up_3', 'Beat an enemy to give nearby enemies nightmares. They deal less damage for five seconds.')
item('weapon_up_4', 'Dream Weapon Level 4', 'Use it at a forge with your Dream Weapon.', new=True)
craft('weapon_up_4', 'MHM/PMP/H H', M='silver_mirror', H='black_horsehair', P='bed_spring')
upgrade('weapon', 4, 'weapon_up_4', 'Now two dream copies of you repeat every hit.')
item('weapon_up_5', 'Dream Weapon Level 5', 'Use it at a forge with your Dream Weapon. This is the last level.', new=True)
craft('weapon_up_5', 'MPM/PCP/MHM', M='silver_mirror', P='bed_spring', C='bell_clapper', H='black_horsehair')
upgrade('weapon', 5, 'weapon_up_5', 'A strong hit rings like a bell. Small enemies around you fall asleep for three seconds.')
# The armor goes the way of the farmer: feathers, round fish and lavender, all there while you are awake. Dungeons: mill, tower, then gatehouse.
item('puffer_bag', 'Puffer Bag', 'A small bag full of air. For soft armor and for the pillow.', new=True)
make('cut', 'puffer_bag', 'pillow_puffer', note='With a knife on the cutting board')
item('lavender_powder', 'Lavender Powder', 'Smells good. For your armor, the pillow and Lavender Milk.', new=True)
make('mill', 'lavender_powder', 'lavender')
item('shiny_crest', 'Shiny Royal Badge', "For the last armor level and the King's Pillow.", new=True)
make('polish', 'shiny_crest', 'royal_crest')
item('armor_up_2', 'Dream Armor Level 2', 'Use it at a forge, one for each piece of Dream Armor.', new=True)
craft('armor_up_2', 'DND/FDF', D='dreamweave', N='loom_needle', F='dream_down')
upgrade('armor', 2, 'armor_up_2', 'Sleep in a bed and you wake up with two extra hearts.')
item('armor_up_3', 'Dream Armor Level 3', 'Use it at a forge, one for each piece of Dream Armor.', new=True)
craft('armor_up_3', 'FBF/PFP/ B ', F='dream_down', B='puffer_bag', P='bed_spring')
upgrade('armor', 3, 'armor_up_3', 'When the floor disappears as you switch, you float down softly.')
item('armor_up_4', 'Dream Armor Level 4', 'Use it at a forge, one for each piece of Dream Armor.', new=True)
craft('armor_up_4', 'BLB/VBV/L L', B='puffer_bag', L='lavender_powder', V='red_velvet')
upgrade('armor', 4, 'armor_up_4', 'Once every half minute, click the Dream Lantern to block all damage for two seconds.')
item('armor_up_5', 'Dream Armor Level 5', 'Use it at a forge, one for each piece of Dream Armor. This is the last level.', new=True)
craft('armor_up_5', 'VLV/LCL/VLV', V='red_velvet', L='lavender_powder', C='shiny_crest')
upgrade('armor', 5, 'armor_up_5', 'Once every ten minutes, a fatal hit is just a dream. You wake up with half your health.')

# --- better tools ---
item('tools_kit_2', 'Silver Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'SSS/ N ', S='silver_sheet', N='loom_needle')
upgrade('tools', 2, 'tools_kit_2', 'Ore blocks in the dream drop one extra ore.')
item('tools_kit_3', 'Tooth Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'STS/ P ', S='silver_sheet', T='sharp_tooth', P='bed_spring')
upgrade('tools', 3, 'tools_kit_3', 'Your tools ring softly near ores and chests that are only on the other side.')

# --- the pillow that calls the king ---
item('pillow_filling', 'Pillow Filling', "Inside of the King's Pillow. Hunting, farming and fishing.", new=True)
make('compact', 'pillow_filling', 'dream_down*4', 'lavender_powder*2', 'puffer_bag*1')
item('pillow_case', 'Pillow Case', "Outside of the King's Pillow. Dream Cloth, and velvet from the Haunted Gatehouse.", new=True)
big('pillow_case', 'VDDV/D  D/VDDV', V='red_velvet', D='dreamweave')
item('pillow_border', 'Silver Border', "Edge of the King's Pillow. Mining, and hunting in the dream.", new=True)
craft('pillow_border', 'THT/THT', T='silver_thread', H='black_horsehair')
item('kings_pillow', "The King's Pillow", "Lay it on the King's Bed in the King's Castle. The Sleepless King comes.", type='summon', new=True)
craft('kings_pillow', ' C /BFB/ P ', C='shiny_crest', B='pillow_border', F='pillow_filling', P='pillow_case')
item('lavender_milk', 'Lavender Milk', 'Drink it before the fight: you heal slowly for five minutes, twice as fast in the dream.', type='food')
make('cook', 'lavender_milk', 'lavender_powder*1', 'fd:milk_bottle*1', 'mc:honey_bottle*1')

# --- our piece of the second portal ---
item('lavender_brick', 'Lavender Brick', 'Violet stone for the Sleep Stones and for building.', type='block')
make('haunt', 'lavender_brick', 'mc:stone_bricks')
item('gate_stone', 'Sleep Stone', 'Four of them go into the Second Three Worlds Portal.', type='block', new=True)
craft('gate_stone*3', 'AAA/LDL/AAA', A='sleep_sand', L='lavender_brick', D='dreamweave')
item('gate_seal', 'Dream Seal', 'Goes into the Second Three Worlds Portal. It shows that you finished this world.', type='key', new=True)
craft('gate_seal', 'W /NM', W='wink', N='loom_needle', M='silver_mirror')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:silk_glider', 'Silk Glider', 'Flies farther and faster than the Paper Glider, and you can flap twice in the air.', type='gear', new=True)
craft('worldkeepers:silk_glider', 'CCC/MGM/ X ', G='firstmark:glider', C='dreamweave', M='eider_down', X='silver_thread', note='You can also make it in the Buried Sun or in the Walking Town')

# --- the people ---
person('mabel', 'Mabel', 'the night guard', 'The village gate of Lull', was='Mabel Lamb')
person('barnaby', 'Barnaby', 'the weaver', 'The workshop beside the forge in Lull', was='Barnaby Moss')
person('tibby', 'Tibby', 'the youngest guard', 'The watchtower in Lull\'s village square', was='Tibby Crumb')
person('augusta', 'Augusta', 'the lavender farmer', 'The farmhouse in the Lavender Fields', was='Augusta Pym')
person('percy', 'Percy', 'the boy with the fishing rod', 'The pond beside the Weaving Mill', was='Percy Dace')

# --- the main quests, in order ---
quest('map', 'Two of Everything', 'mabel', 'Welcome! Everything here exists twice. Blue sky means you\'re awake. Pink sky means you\'re dreaming. Start with a map or you\'ll get lost twice.',
      [('Pick Lavender in the Lavender Fields.', 'lavender'), ('Craft the Dream Kingdom Map and right-click it. It shows every dungeon.', 'world_map')], 30, 'A free bed in Lull')
quest('cloth', 'Cloth from a Fire', 'barnaby', 'You need a lantern to enter the dream. Use a fan and a strange fire to make the cloth. No, the fire won\'t burn it. I checked. Twice.',
      [('Put your Fan on the gearbox. Craft a Dream Fire and put it in front.', 'dream_fire'), ('Wash Old Bed Sheets and weave them with Dream Thread.', 'woven_cloth'), ('Drop the cloth into the wind. It turns into Dream Cloth.', 'dreamweave'),
       ('Craft the Dream Lantern. Click to dream. Click again to wake up.', 'dream_lantern')], 70, 'An Encased Fan, a Lantern and a Sea Amber, before you start')
quest('set', 'Soft but Strong', 'barnaby', 'Everyone laughs at feathers in armor until they hit you. For a blade, search the old looms in my mill. I left good knives in there. Rusty, but good.',
      [('Search the old looms on the ground floor of the Weaving Mill for Rusty Cloth Knives.', 'cloth_knife'), ('Polish them with Red Sand Paper and craft the Dream Weapon of your class.', 'create:red_sand_paper weapon1'),
       ('Get Soft Feathers at the Tall Pine and craft all four pieces of the Dream Armor.', 'armor1'), ('Put on the Dream Tool Upgrade at the forge. Mine Dream Silver in the dream.', 'tools1 dream_silver')], 60, '3 Embersteel, before you start')
quest('mill', 'The Fish in the Mill', 'percy', 'A giant pike lives in the Weaving Mill! It ate my lunch, my hook and half my fishing rod. Can you get it out? I\'ll hold your bag.',
      [('Beat the Giant Pike in the Weaving Mill.', 'beat:mill')], 80, '1 skill point for your first time in this dungeon', points=1)
quest('needles', 'My Good Needles', 'barnaby', 'You found my needles! Keep them. We\'ll sew silver into your gear. We need one more thing: hair from the black horses in the Hedge Maze. Better you than me.',
      [('Press Dream Silver and put the Silver Tool Upgrade on your tools at the forge.', 'silver_sheet tools2'), ('Get Black Horse Hair in the Hedge Maze while dreaming.', 'black_horsehair'), ('Bring your weapon to level 3 and your armor to level 2 at the forge.', 'weapon2 weapon3 armor2')], 60)
quest('tower', 'Stop That Bell', 'tibby', 'The bell in the Clock Tower never stops. Nobody can sleep! The door needs a key with a big tooth. You just met a fish with big teeth.',
      [('Craft the Clock Tower Key. The door shows a picture of it.', 'tower_key'), ('Climb the Clock Tower, switch where stairs are missing, and beat the Clock Keeper.', 'beat:belfry')], 90, '1 skill point for your first time in this dungeon', points=1)
quest('shine', 'Make It Shine', 'barnaby', 'Rub the silver until you see your face in it. Then your dream sees it too, and helps you hit. And that bell hammer? It goes right into your weapon!',
      [('Polish Silver Sheets with Red Sand Paper. They turn into Silver Mirrors.', 'silver_mirror'), ('Bring your weapon to level 5 at the forge. That\'s the last level.', 'weapon4 weapon5'), ('Catch two Pillow Puffers beside the mill. Bring your armor to level 3 at the forge.', 'pillow_puffer armor3')], 60)
quest('gatehouse', 'Ghosts at the Door', 'mabel', 'Ghosts in the old Gatehouse won\'t let anyone in. They\'ll only open the door for the right bell. The second hammer from the Clock Tower should fit.',
      [('Craft the Gate Bell and ring it at the Haunted Gatehouse.', 'gate_bell'), ('Beat the Ghost Crowd. Hit them in the dream, where they stand apart.', 'beat:shut_gate')], 100, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'Dressed Like a King', 'barnaby', 'Red Velvet for armor! My mother would cry. Two more levels and you\'re done, tools too. You\'ll have the best gear in the kingdom.',
      [('Bring your armor to level 5 at the forge. That\'s the last level.', 'armor4 armor5'), ('Polish a Pike Tooth and put the Tooth Tool Upgrade on your tools at the forge.', 'sharp_tooth tools3')], 70)
quest('pillow', 'A Pillow for the King', 'barnaby', 'The king can\'t sleep, so he yells at everyone. I\'ve seen his pillow. It\'s flat as a pancake. Let\'s make him a new one.',
      [('Make the Pillow Filling: feathers, lavender and a round fish.', 'pillow_filling'), ('Make the Pillow Case and two Silver Borders.', 'pillow_case pillow_border'), ("Craft the King's Pillow. Its picture shows every part.", 'kings_pillow')], 70)
quest('king', 'Good Night, King', 'mabel', 'Lay the pillow on his bed and be careful. He\'s tired and angry. When he yawns, step into the dream. That\'s where he sleeps.',
      [("Lay the King's Pillow on the King's Bed.", 'beat:kings_house')], 150, '1 skill point, 4 Dream Cores and 12 Sleep Sand', points=1)
quest('portal', 'Sand from a King', 'tibby', 'He\'s asleep! He snores like a bear! Take the sand he left behind. Four stones and a seal. That\'s our part of the second portal.',
      [('Make four Sleep Stones and the Dream Seal.', 'gate_stone gate_seal'), ('Go back to the Workshop. Take the next key, or build the second portal.', '')], 60, 'One of the three pieces of the second portal')

# --- class quest and side quests ---
quest('trial', 'Loud in the Dream', 'tibby', 'In the dream you can be as loud as you like. Nobody complains. So show me your skills, all of them!',
      [('In the dream, finish off ten enemies with a skill.', '')], 40, '1 skill point', kind='class', points=1)
quest('fish', 'The Fish That Looks Like a Pillow', 'percy', 'There\'s a round fish in my pond! It looks like a pillow! I want to see it up close, but my rod\'s too short.',
      [('Catch a Pillow Puffer beside the Weaving Mill.', 'pillow_puffer'), ('Craft the Crystal Fishing Rod.', 'tide:crystal_fishing_rod')], 40, '2 Signal Crystals for the rod, before you start', kind='side')
quest('milk', 'Moths in the Lavender', 'augusta', 'Those big moths are eating my lavender! Chase them off and I\'ll show you what my grandmother drank before every fight.',
      [('Beat five Linen Moths in the Lavender Fields while you\'re awake.', ''), ('Cook Lavender Milk.', 'lavender_milk')], 40, '3 Honey Bottles and 3 Milk Bottles, before you start, and your own lavender field. The milk heals you in the boss fight', kind='side')
quest('pine', 'The Missing Ladder', 'tibby', 'The Tall Pine has a ladder, but only in the dream. There\'s a chest at the top. I\'d go myself, but I just ate.',
      [('Step into the dream, climb the Tall Pine and open the chest.', ''), ('Craft the Feather Charm, wear it and jump down.', 'eider_feather')], 40, 'Silver Thread and a Dream Feather in the chest, enough for the charm', kind='side')

tip('Pink sky means you\'re dreaming. Dark blue means you\'re awake.')
tip('Hold the Dream Lantern: things that are only on the other side shine like gold dust.')
tip('Locked doors show a small picture of the key you need.')
tip("Until you bring the pillow, a faint outline of it appears on the King's Bed.")
