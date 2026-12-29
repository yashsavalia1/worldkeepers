from plan import *
world('sleeping_kingdom', 6, 4, 'The Dream Kingdom', was='The Sleeping Kingdom',
      look='Lavender fields, beds under trees and a castle shaped like a bed.',
      problem="The king can't sleep and attacks everyone. Every place also exists in a dream.",
      boss='The Sleepless King', guide='Mabel, the night guard')

# --- places, from outside to inside ---
place('lull', 'Lull Village', 'town', 0, [], 'Safe, even in the dream. Has a forge, kitchen, fan and free beds.', was='Lull')
place('lavender_fields', 'The Lavender Fields', 'small', 1, ['drape', 'linen_moth'], "Full of walking bed sheets. Big moths fly here while you're awake.", was='The Lavender Rows')
place('pine', 'The Tall Pine', 'small', 1, ['eider'], 'Ducks nest here. The ladder up to the chest only exists in the dream.', was='The Lighthouse Pine')
place('maze', 'The Hedge Maze', 'small', 1, ['mare'], 'The hedges only have gaps in the dream, where black horses hunt you.', need='dream_lantern', was='The Clipped Mile')
place('mill', 'The Weaving Mill', 'dungeon', 1, ['crumb', 'dust_bunny'], 'Search the looms. Pull 3 levers, one per floor, to open the wheel pool.', boss='The Giant Pike', trick="Dodge its charge. Hit it while it's stuck.", was='The Weir Mill')
place('belfry', 'The Clock Tower', 'dungeon', 3, ['alarm_clock', 'night_light'], 'Some stairs only exist in the dream, others only awake. Switch as you climb.', need='tower_key dream_lantern', boss='The Clock Keeper', trick='Jump over the rings of light from his bell, then hit him.', was='The Old Belfry')
place('shut_gate', 'The Haunted Gatehouse', 'dungeon', 4, ['host', 'folding_bed'], 'Awake, the iron doors are open. In the dream, the walls have holes.', need='gate_bell', boss='The Ghost Crowd', trick='Linked arms protect them. Hit them in the dream, where they stand apart.', was='The Shut Gate')
place('kings_house', "The King's Castle", 'boss', 5, ['big_teddy', 'yawn'], "Yawns in the halls put you to sleep. The King's Bed is the altar.", need='kings_pillow', boss='The Sleepless King', trick='When he yawns, enter the dream. He sleeps there for 5 seconds. Hit him.', was="The King's House")

# --- what you gather ---
raw('dream_thread', 'Dream Thread', 'ore', 'Mine it from Dream Veins, the violet stripes in rocks and caves.', where='rocks and caves everywhere')
raw('dream_silver', 'Dream Silver', 'ore', 'Only appears in the dream. Use the Dream Lantern, then mine it.', where='rocks and caves, only in the dream', need='tools1 dream_lantern', new=True)
raw('lavender', 'Lavender', 'crop', 'Pick it in the Lavender Fields. You can plant it anywhere.', where='lavender_fields')
raw('old_linen', 'Old Bed Sheet', 'drop', 'Dropped by Drapes in the Lavender Fields, awake or in the dream.', where='lavender_fields')
raw('moth_dust', 'Moth Powder', 'drop', "Dropped by Linen Moths in the Lavender Fields, only while you're awake.", where='lavender_fields')
raw('eider_down', 'Soft Feather', 'drop', 'From Eiders, the fat ducks at the Tall Pine.', where='pine')
raw('black_horsehair', 'Black Horse Hair', 'drop', 'Dropped by Mares in the Hedge Maze, only in the dream.', where='maze')
raw('pillow_puffer', 'Pillow Puffer', 'fish', 'Fish in the pond beside the Weaving Mill. Any rod will do.', where='mill')
raw('cloth_knife', 'Rusty Cloth Knife', 'scavenge', 'Hold right-click on the 8 old looms on the ground floor of the Weaving Mill.', where='mill', new=True)
raw('loom_needle', 'Loom Needle', 'loot', 'In the chests of the Weaving Mill.', where='mill', new=True)
raw('pike_tooth', 'Pike Tooth', 'miniboss', 'The Giant Pike drops 4, twice what you need.', where='mill', new=True)
raw('bed_spring', 'Strong Spring', 'loot', 'In the chests of the Clock Tower.', where='belfry')
raw('bell_clapper', 'Bell Hammer', 'miniboss', 'The Clock Keeper drops 4, twice what you need.', where='belfry')
raw('red_velvet', 'Red Velvet', 'loot', 'In the chests of the Haunted Gatehouse.', where='shut_gate', new=True)
raw('royal_crest', 'Dull Royal Badge', 'miniboss', 'The Ghost Crowd drops 4, twice what you need.', where='shut_gate', new=True)
raw('wink', 'Dream Core', 'boss', 'The Sleepless King drops 4. Keep one for the Royal Palace.', where='kings_house')
raw('sleep_sand', 'Sleep Sand', 'boss', 'The Sleepless King drops 12 when you beat him.', where='kings_house', new=True)

# --- first steps: dream fire and dream cloth ---
item('world_map', 'Dream Kingdom Map', 'Right-click it once, then press M to open the map.', type='gear', new=True)
craft('world_map', 'PPP/PLP/PPP', P='mc:paper', L='lavender')
item('dream_fire', 'Dream Fire', 'Place in front of a fan to make dream items.', type='machine', new=True)
machine('haunt', 'dream_fire', 'Put it in front of a fan. Throw items into the wind and wait.')
craft('dream_fire', ' L /LCL/TTT', L='lavender', C='mc:campfire', T='dream_thread', note="Works like Create's soul fire in front of a fan. Soul fire itself is not needed.")
item('clean_linen', 'Clean Bed Sheet', 'Weave it together with Dream Thread.', new=True)
make('wash', 'clean_linen', 'old_linen', note='Fan and water')
item('woven_cloth', 'Woven Cloth', 'Blow air through Dream Fire onto it to make Dream Cloth.', new=True)
craft('woven_cloth*3', 'TLT/LTL', T='dream_thread', L='clean_linen')
item('dreamweave', 'Dream Cloth', "For the Dream Set, Dream Lantern and King's Pillow.")
make('haunt', 'dreamweave', 'woven_cloth')
item('dream_lantern', 'Dream Lantern', 'Use to enter the dream. Use again to wake up.', type='gear')
craft('dream_lantern', ' D /DAD/ L ', D='dreamweave', A='museum:sea_amber', L='mc:lantern')

# --- polishing ---
item('create:red_sand_paper', 'Red Sand Paper', 'Hold it with the rough item in your other hand. Hold right-click.', type='machine')
machine('polish', 'create:red_sand_paper', 'Makes dull things shine and rough things sharp.')
loose('create:red_sand_paper', 'mc:paper*1', 'moth_dust*1', note="Instead of Create's own recipe")
item('sharp_knife', 'Sharp Cloth Knife', 'The blade of your Dream Weapon, for levels 1 and 2.', new=True)
make('polish', 'sharp_knife', 'cloth_knife')

# --- the set of this world, level 1 ---
gearset('Dream', weapon='A dream copy of you repeats each hit for much less damage.', armor='Your steps make no sound, so enemies notice you later.',
        home="Mares and ghosts deal less damage. Yawns can't put you to sleep.", was='Somnium and Eiderdown',
        explore='Fall softly when the floor disappears. Silent steps. Tools ring near ores and chests hidden in the dream.')
item('set_weapon', 'Dream Weapon', 'Your class weapon for this world.', type='gear', new=True)
craft('set_weapon', ' K / K / D ', K='sharp_knife', D='dreamweave', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Dream Helmet', 'Part of the Dream Set.', type='gear', new=True)
craft('set_helmet', 'DFD', D='dreamweave', F='eider_down')
item('set_chest', 'Dream Chestplate', 'Part of the Dream Set.', type='gear', new=True)
craft('set_chest', 'D D/F F', D='dreamweave', F='eider_down')
item('set_legs', 'Dream Leggings', 'Part of the Dream Set.', type='gear', new=True)
craft('set_legs', 'DFD/F F', D='dreamweave', F='eider_down')
item('set_boots', 'Dream Boots', 'Part of the Dream Set.', type='gear', new=True)
craft('set_boots', 'D D', D='dreamweave')
item('tools_kit_1', 'Dream Tool Upgrade', 'Use it at a forge, one for each tool. Stone tools work too.', new=True)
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
upgrade('weapon', 3, 'weapon_up_3', 'Kills give nearby mobs nightmares. They deal less damage for 5 seconds.')
item('weapon_up_4', 'Dream Weapon Level 4', 'Use it at a forge with your Dream Weapon.', new=True)
craft('weapon_up_4', 'MHM/PMP/H H', M='silver_mirror', H='black_horsehair', P='bed_spring')
upgrade('weapon', 4, 'weapon_up_4', 'Now two dream copies of you repeat every hit.')
item('weapon_up_5', 'Dream Weapon Level 5', 'Use it at a forge with your Dream Weapon.', new=True)
craft('weapon_up_5', 'MPM/PCP/MHM', M='silver_mirror', P='bed_spring', C='bell_clapper', H='black_horsehair')
upgrade('weapon', 5, 'weapon_up_5', 'Strong hits put small mobs around you to sleep for 3 seconds.')
# The armor goes the way of the farmer: feathers, round fish and lavender, all there while you are awake. Dungeons: mill, tower, then gatehouse.
item('puffer_bag', 'Puffer Bag', "For armor and the King's Pillow.", new=True)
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
upgrade('armor', 4, 'armor_up_4', 'Every 30 seconds, using the Dream Lantern blocks all damage for 2 seconds.')
item('armor_up_5', 'Dream Armor Level 5', 'Use it at a forge, one for each piece of Dream Armor.', new=True)
craft('armor_up_5', 'VLV/LCL/VLV', V='red_velvet', L='lavender_powder', C='shiny_crest')
upgrade('armor', 5, 'armor_up_5', 'Survive a fatal hit with half your health, once every 10 minutes.')

# --- better tools ---
item('tools_kit_2', 'Silver Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_2', 'SSS/ N ', S='silver_sheet', N='loom_needle')
upgrade('tools', 2, 'tools_kit_2', 'Ore blocks in the dream drop one extra ore.')
item('tools_kit_3', 'Tooth Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_3', 'STS/ P ', S='silver_sheet', T='sharp_tooth', P='bed_spring')
upgrade('tools', 3, 'tools_kit_3', 'Tools ring near ores and chests hidden on the other side of the dream.')

# --- the pillow that calls the king ---
item('pillow_filling', 'Pillow Filling', "Inside of the King's Pillow. Hunting, farming and fishing.", new=True)
make('compact', 'pillow_filling', 'dream_down*4', 'lavender_powder*2', 'puffer_bag*1')
item('pillow_case', 'Pillow Case', "The outside of the King's Pillow.", new=True)
big('pillow_case', 'VDDV/D  D/VDDV', V='red_velvet', D='dreamweave')
item('pillow_border', 'Silver Border', "Edge of the King's Pillow. Mining, and hunting in the dream.", new=True)
craft('pillow_border', 'THT/THT', T='silver_thread', H='black_horsehair')
item('kings_pillow', "The King's Pillow", "Place on the King's Bed to summon the Sleepless King.", type='summon', new=True)
craft('kings_pillow', ' C /BFB/ P ', C='shiny_crest', B='pillow_border', F='pillow_filling', P='pillow_case')
item('lavender_milk', 'Lavender Milk', 'Slow healing for 5 minutes, twice as fast in the dream.', type='food')
make('cook', 'lavender_milk', 'lavender_powder*1', 'fd:milk_bottle*1', 'mc:honey_bottle*1')

# --- our piece of the second portal ---
item('lavender_brick', 'Lavender Brick', 'Violet stone for the Sleep Stones and for building.', type='block')
make('haunt', 'lavender_brick', 'mc:stone_bricks')
item('gate_stone', 'Sleep Stone', 'Four of them go into the Second Three Worlds Portal.', type='block', new=True)
craft('gate_stone*3', 'AAA/LDL/AAA', A='sleep_sand', L='lavender_brick', D='dreamweave')
item('gate_seal', 'Dream Seal', 'Goes into the Second Three Worlds Portal.', type='key', new=True)
craft('gate_seal', 'W /NM', W='wink', N='loom_needle', M='silver_mirror')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:silk_glider', 'Silk Glider', 'Farther and faster than the Paper Glider. Can flap twice.', type='gear', new=True)
craft('worldkeepers:silk_glider', 'CCC/MGM/ X ', G='firstmark:glider', C='dreamweave', M='eider_down', X='silver_thread', note='You can also make it in the Buried Sun or in the Walking Town')

# --- the people ---
person('mabel', 'Mabel', 'the night guard', 'The village gate of Lull', was='Mabel Lamb')
person('barnaby', 'Barnaby', 'the weaver', 'The workshop beside the forge in Lull', was='Barnaby Moss')
person('tibby', 'Tibby', 'the youngest guard', 'The watchtower in Lull\'s village square', was='Tibby Crumb')
person('augusta', 'Augusta', 'the lavender farmer', 'The farmhouse in the Lavender Fields', was='Augusta Pym')
person('percy', 'Percy', 'the boy with the fishing rod', 'The pond beside the Weaving Mill', was='Percy Dace')

# --- the main quests, in order ---
quest('map', 'Two of Everything', 'mabel', "Everything here exists twice, awake and in the dream. Make a map or you'll get lost twice.",
      [('Pick Lavender in the Lavender Fields.', 'lavender'), ('Craft and use a Dream Kingdom Map.', 'world_map')], 30, 'A free bed in Lull')
quest('cloth', 'Cloth from a Fire', 'barnaby', 'You need a Dream Lantern to enter the dream. A fan and a strange fire make the cloth for it.',
      [('Put your Fan on the gearbox and a Dream Fire in front.', 'dream_fire'), ('Wash Old Bed Sheets and weave them with Dream Thread.', 'woven_cloth'), ("Drop the Woven Cloth into the Fan's wind to make Dream Cloth.", 'dreamweave'),
       ('Craft the Dream Lantern to enter the dream.', 'dream_lantern')], 70, 'An Encased Fan, a Lantern and a Sea Amber, before you start')
quest('set', 'Soft but Strong', 'barnaby', 'For a weapon, search the old looms in my mill. I left good knives there. Rusty, but good.',
      [('Search the old looms in the Weaving Mill for Rusty Cloth Knives.', 'cloth_knife'), ('Polish the knives with Red Sand Paper and craft the Dream Weapon.', 'create:red_sand_paper weapon1'),
       ('Get Soft Feathers at the Tall Pine. Craft the full Dream Armor.', 'armor1'), ('Use the Dream Tool Upgrade. Mine Dream Silver in the dream.', 'tools1 dream_silver')], 60, '3 Embersteel, before you start')
quest('mill', 'The Fish in the Mill', 'percy', "There's a giant pike in the Weaving Mill! It ate half my fishing rod. Can you get rid of it?",
      [('Beat the Giant Pike in the Weaving Mill.', 'beat:mill')], 80, '1 skill point.', points=1)
quest('needles', 'My Good Needles', 'barnaby', 'You found my needles in the mill! Keep them. Now we need hair from the black horses in the Hedge Maze.',
      [('Press Dream Silver. Use the Silver Tool Upgrade on your tools.', 'silver_sheet tools2'), ('Get Black Horse Hair in the Hedge Maze while dreaming.', 'black_horsehair'), ('Upgrade your weapon to level 3 and armor to level 2.', 'weapon2 weapon3 armor2')], 60)
quest('tower', 'Stop That Bell', 'tibby', "The Clock Tower's bell keeps everyone awake! The door key needs a big tooth, like that pike's.",
      [('Craft the Clock Tower Key.', 'tower_key'), ('Climb the Clock Tower with your Dream Lantern. Beat the Clock Keeper.', 'beat:belfry')], 90, '1 skill point.', points=1)
quest('shine', 'Make It Shine', 'barnaby', "Rub the silver until you see your face in it. The Clock Keeper's hammer goes into your weapon!",
      [('Polish Silver Sheets into Silver Mirrors with Red Sand Paper.', 'silver_mirror'), ('Upgrade your weapon to level 5.', 'weapon4 weapon5'), ('Catch 2 Pillow Puffers at the mill. Upgrade armor to level 3.', 'pillow_puffer armor3')], 60)
quest('gatehouse', 'Ghosts at the Door', 'mabel', 'The ghosts only open the Gatehouse for the right bell. Use the second hammer from the Clock Tower.',
      [('Craft and ring the Gate Bell at the Haunted Gatehouse.', 'gate_bell'), ('Beat the Ghost Crowd. Hit them in the dream.', 'beat:shut_gate')], 100, '1 skill point.', points=1)
quest('maxed', 'Dressed Like a King', 'barnaby', "Red Velvet for armor! Two more levels and you'll have the best gear in the kingdom.",
      [('Upgrade your armor to level 5.', 'armor4 armor5'), ('Polish a Pike Tooth. Use the Tooth Tool Upgrade on your tools.', 'sharp_tooth tools3')], 70)
quest('pillow', 'A Pillow for the King', 'barnaby', "The king can't sleep. His pillow is flat as a pancake! Let's make him a new one.",
      [('Make the Pillow Filling.', 'pillow_filling'), ('Make the Pillow Case and two Silver Borders.', 'pillow_case pillow_border'), ("Craft the King's Pillow.", 'kings_pillow')], 70)
quest('king', 'Good Night, King', 'mabel', "Lay the pillow on the king's bed. He'll be angry! When he yawns, hit him in the dream. He sleeps there.",
      [("Lay the King's Pillow on the King's Bed. Beat the Sleepless King.", 'beat:kings_house')], 150, '1 skill point, 4 Dream Cores and 12 Sleep Sand', points=1)
quest('portal', 'Sand from a King', 'tibby', "The king's asleep! Make four stones and a seal from his sand. That's our piece of the second portal.",
      [('Make four Sleep Stones and the Dream Seal.', 'gate_stone gate_seal'), ('At the Workshop, open the next world. With all 3 pieces, build the second portal.', '')], 60, '1 of 3 pieces of the second portal.')

# --- class quest and side quests ---
quest('trial', 'Loud in the Dream', 'tibby', 'You can be as loud as you like in the dream. Show me your skills!',
      [('Kill 10 mobs with skills in the dream.', '')], 40, '1 skill point', kind='class', points=1)
quest('fish', 'The Fish That Looks Like a Pillow', 'percy', "There's a fish in my pond that looks like a pillow! But my rod's too short.",
      [('Catch a Pillow Puffer beside the Weaving Mill.', 'pillow_puffer'), ('Craft the Crystal Fishing Rod.', 'tide:crystal_fishing_rod')], 40, '2 Signal Crystals, before you start.', kind='side')
quest('milk', 'Moths in the Lavender', 'augusta', "Those moths are eating my lavender! Chase them off and I'll show you my grandmother's drink.",
      [('Kill 5 Linen Moths in the Lavender Fields while awake.', ''), ('Cook Lavender Milk.', 'lavender_milk')], 40, '3 Honey Bottles and 3 Milk Bottles, before you start, and your own lavender field.', kind='side')
quest('pine', 'The Missing Ladder', 'tibby', "There's a chest on top of the Tall Pine, but the ladder only exists in the dream.",
      [('Climb the Tall Pine in the dream and open the chest.', ''), ('Craft the Feather Charm, wear it and jump down.', 'eider_feather')], 40, 'Silver Thread and a Dream Feather, in the chest.', kind='side')

tip('Pink sky means you\'re dreaming. Dark blue means you\'re awake.')
tip("Hold the Dream Lantern: things shine that only exist in the dream, or only while you're awake.")
tip('Locked doors show a picture of their key.')
tip("The outline on the King's Bed shows what it needs: the King's Pillow.")
