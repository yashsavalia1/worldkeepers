from plan import *
world('last_migration', 5, 4, 'The Walking Town', was='The Last Migration',
      look='Endless plains, a long road and a town on giant beasts.',
      problem='A giant white beast hunts the walking town.',
      boss='The Giant Walker', guide='Gerda, who leads the town')

# --- places, from outside to inside. Beat a dungeon and the town walks to its next stop by itself ---
place('yonder', 'The Walking Town', 'town', 0, [], 'Safe. Forge and kitchen ride on giant beasts. Stairs lead up the biggest one.', was='Yonder')
place('yonder_shelf', 'The Quarry Stop', 'small', 2, [], 'Near the Wheel Quarry. Beat the Giant Sheepdog to move the town here.', need='beat:sheepfold', was='The Dry Rest')
place('yonder_lake', 'The Lake Stop', 'small', 3, [], 'Near Heel Lake. Beat the Giant Worm to move the town here.', need='beat:quarry', was='The Long Rest')
place('kettle_ford', 'The River Crossing', 'small', 1, ['burr'], 'Fish for Road Eels beside a giant stone kettle. Burrs roll along the river.', was='Kettle Ford')
place('lost_property', 'The Lost Luggage Yard', 'small', 1, ['trunk_crab'], 'Hills of old suitcases. Red ones hold coats. Ones with legs are Trunk Crabs.', was='Lost Property')
place('toll_house', 'The Toll House', 'small', 1, ['empty_boots', 'strap_cutter'], 'A big house across the road. Empty Boots inside drop Boot Nails.', was='The Toll House')
place('sheepfold', 'The Sheepfold', 'dungeon', 1, ['heeler'], 'Find the gaps in 3 round walls. The Giant Sheepdog waits in the middle.', boss='The Giant Sheepdog', trick='Dodge its charge. Hit it right after its whip cracks.', was='The Sheepfold, with The Drover')
place('quarry', 'The Wheel Quarry', 'dungeon', 3, ['treadworm', 'strap_cutter'], 'A deep pit full of broken carts. The lift down needs a Lift Winch.', need='lift_winch', boss='The Giant Worm', trick='Dodge its charge. Hit it while its teeth are stuck in the ground.', was='Wheel Quarry, with Cartbreaker')
place('heel_lake', 'Heel Lake', 'dungeon', 4, ['empty_boots', 'burr'], 'The Runaway House circles the lake and drops boxes. Chase it on a Walker.', need='caravan_whistle', boss='The Runaway House', trick='Ride beside it, never in front of it, and hit its legs.', was='Heel Lake, with Number Six')
place('bide', 'The Sunken Town', 'boss', 5, ['gleaner'], 'A town in a hole in the plains. The altar is at the bottom.', need='bait_house', boss='The Giant Walker', trick='Red lines show where it will stomp. Step off them, then hit its legs.', was='Bide, with The Follower')

# --- what you gather ---
raw('dirty_wool', 'Dirty Walker Wool', 'ore', 'Dig it out of the gray stripes in hills and caves.', new=True)
raw('raw_wheel_iron', 'Raw Wheel Iron', 'ore', 'Round lumps in the orange rock around the Wheel Quarry.', where='the orange plains', need='tools1', new=True)
raw('barley', 'Barley', 'crop', 'Grows wild on the orange plains. Plant it anywhere.')
raw('kneeroot_root', 'Kneeroot', 'plant', 'The root of a pale flower. Grows in the high grass.')
raw('road_eel', 'Road Eel', 'fish', 'Fish at the River Crossing. Any rod will do.', where='kettle_ford')
raw('mc:leather', 'Leather', 'drop', 'From Hurrybeasts, which run over the plains in herds.')
raw('old_coat', 'Old Travel Coat', 'scavenge', 'Hold right-click on the red suitcases at the Lost Luggage Yard. There are 8, and one runs away.', where='lost_property', new=True)
raw('burr_hook', 'Burr Hook', 'drop', 'From Burrs, the spiky balls that roll at you.')
raw('brass_corner', 'Brass Corner', 'drop', 'From Trunk Crabs, the suitcases with legs.')
raw('hobnail', 'Boot Nail', 'drop', 'From Empty Boots, the boots that walk on their own.')
raw('shepherd_shears', "Shepherd's Shears", 'loot', 'In the chests of the Sheepfold.', where='sheepfold', new=True)
raw('sheep_bell', 'Sheep Bell', 'loot', 'In the chests of the Sheepfold.', where='sheepfold', new=True)
raw('giant_leash', 'Giant Leash', 'miniboss', 'The Giant Sheepdog drops 4, twice what you need.', where='sheepfold', new=True)
raw('old_wheel', 'Old Cart Wheel', 'loot', 'In the chests and the broken carts of the Wheel Quarry.', where='quarry', new=True)
raw('worm_tooth', 'Giant Worm Tooth', 'miniboss', 'The Giant Worm drops 6, twice what you need.', where='quarry', new=True)
raw('bed_spring', 'Bed Spring', 'loot', 'In the boxes the Runaway House loses around Heel Lake.', where='heel_lake', new=True)
raw('house_lamp', 'House Lamp', 'miniboss', 'The Runaway House drops 6, twice what you need.', where='heel_lake', new=True)
raw('milestone', 'Walker Core', 'boss', 'The Giant Walker drops 4. Keep one for the Royal Palace.', where='bide')
raw('white_hide', 'White Hide', 'boss', 'The Giant Walker drops 8.', where='bide', new=True)

# --- first steps: the wool that does the job of a metal ---
item('world_map', 'Road Map', 'Right-click it once, then press M to open the map.', type='gear', new=True)
craft('world_map', 'PPP/PLP/PPP', P='mc:paper', L='mc:leather')
item('treadwool', 'Walker Wool', 'The metal of this world: wool so tough that nothing cuts it.')
make('wash', 'treadwool', 'dirty_wool', note='A fan that blows through water washes it')
item('felt_sheet', 'Felt Sheet', 'Walker Wool pressed flat. For straps, coats and roofs.', new=True)
make('press', 'felt_sheet', 'treadwool')

# --- the Deployer ---
machine('deploy', 'create:deployer', "Place one item on a Depot below. Right-click the Deployer's hand with the other.")
craft('create:deployer', 'WEW/ C / H ', W='treadwool', E='create:electron_tube', C='create:brass_casing', H='create:brass_hand', note='Create, nearly the usual recipe')
item('hook_strap', 'Hook Strap', 'A strap that sticks to itself. Holds carts and gear together.', new=True)
make('deploy', 'hook_strap*2', 'felt_sheet', 'burr_hook')

# --- farm and fish ---
item('barley_glue', 'Barley Glue', 'For Runner Armor and the Felt Roof.', new=True)
make('mix', 'barley_glue*2', 'barley*2', 'mc:water_bucket', note='Water in the basin, by pipe or bucket')
item('eel_oil', 'Road Eel Oil', 'A liquid. It burns in lamps and makes wheels turn easily.', new=True)
make('compact', 'eel_oil*2', 'road_eel', note='The Press squeezes it out over a Basin. One eel gives half a bucket. 1 of a liquid is a quarter bucket (250 mB)')
item('axle_grease', 'Wheel Grease', 'For everything that has to turn or roll.', new=True)
make('mix', 'axle_grease*2', 'eel_oil*1', 'workshop:graphite')
item('walking_stew', 'Walking Stew', 'Eat it before the fight: you run faster for five minutes.', type='food')
make('cook', 'walking_stew', 'road_eel*1', 'barley*1', 'kneeroot_root*1', 'fd:onion*1')

# --- the set of this world, level 1: its power is to keep moving ---
gearset('Runner', weapon='Keep moving to hit harder. Stop and you lose the bonus.', armor='While you run, every hit hurts you a quarter less.',
        home='Hit harder and take less damage while you run.', was='Wayfarer and Roadworn',
        explore='Herds avoid you. Step up blocks, dig while riding and build roads as you walk.')
item('set_weapon', 'Runner Weapon', 'Your class weapon for this world.', type='gear', new=True)
craft('set_weapon', ' E /NEN/ W ', E='workshop:tacksteel', N='hobnail', W='treadwool', note='This is the sword. Every other weapon of the set has its own recipe.')
item('coat_patch', 'Coat Patch', 'Thick, soft cloth from an old coat. For the Runner Armor.', new=True)
make('cut', 'coat_patch*2', 'old_coat', note='With a knife on the cutting board')
item('set_helmet', 'Runner Helmet', 'Part of the Runner Set.', type='gear', new=True)
craft('set_helmet', 'FCF', F='felt_sheet', C='coat_patch')
item('set_chest', 'Runner Coat', 'Part of the Runner Set.', type='gear', new=True)
craft('set_chest', 'F F/CFC', F='felt_sheet', C='coat_patch')
item('set_legs', 'Runner Leggings', 'Part of the Runner Set.', type='gear', new=True)
craft('set_legs', 'FCF/C C', F='felt_sheet', C='coat_patch')
item('set_boots', 'Runner Boots', 'Part of the Runner Set.', type='gear', new=True)
craft('set_boots', 'F F/N N', F='felt_sheet', N='hobnail')
item('tools_kit_1', 'Wrapped Tool Upgrade', 'Use it at a forge, one for each tool. Stone tools work too.', new=True)
craft('tools_kit_1', 'SSS/ W ', S='firstmark:firstmark_steel', W='treadwool')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Raw Wheel Iron.')

# --- wheel iron ---
item('wheel_iron', 'Wheel Iron', 'Hard iron for your weapon, for wheels, the lift and farm machines.', new=True)
make('blast', 'wheel_iron', 'raw_wheel_iron')
item('wheel_iron_sheet', 'Wheel Iron Sheet', 'Flat iron. It wraps around wheels and fits on farm machines.', new=True)
make('press', 'wheel_iron_sheet', 'wheel_iron')
item('create:mechanical_harvester', 'Mechanical Harvester', 'Harvests and replants crops when pushed by a Mechanical Piston.', type='machine')
make('deploy', 'create:mechanical_harvester', 'create:andesite_casing', 'wheel_iron_sheet', note='Create, made in this world with our iron')
item('create:mechanical_plough', 'Mechanical Plough', 'Push it over grass with a Mechanical Piston. It makes a field.', type='machine')
make('deploy', 'create:mechanical_plough', 'create:andesite_casing', 'wheel_iron', note='Create, made in this world with our iron')

# --- levels 2 and 3: with the chests of the Sheepfold ---
# The weapon goes the way of the cart builder: nails, wheel iron, grease, then wheels and a tooth from the Wheel Quarry.
item('weapon_up_2', 'Runner Weapon Level 2', 'Use it at a forge with your Runner Weapon.', new=True)
craft('weapon_up_2', 'N N/ISI/ N ', N='hobnail', I='wheel_iron', S='shepherd_shears')
upgrade('weapon', 2, 'weapon_up_2', 'Every third hit cuts twice.')
item('weapon_up_3', 'Runner Weapon Level 3', 'Use it at a forge with your Runner Weapon.', new=True)
craft('weapon_up_3', 'SIS/IGI/ N ', S='shepherd_shears', I='wheel_iron', G='axle_grease', N='hobnail')
upgrade('weapon', 3, 'weapon_up_3', 'Hitting no longer slows you down while you run.')
# The armor goes the way of the herder: felt, old coats, straps, glue and roots, then springs and a lamp from Heel Lake.
item('armor_up_2', 'Runner Armor Level 2', 'Use it at a forge, one for each piece of Runner Armor.', new=True)
craft('armor_up_2', 'CHC/ B /C C', C='coat_patch', H='hook_strap', B='sheep_bell')
upgrade('armor', 2, 'armor_up_2', 'Herds run around you, not over you.')
item('armor_up_3', 'Runner Armor Level 3', 'Use it at a forge, one for each piece of Runner Armor.', new=True)
craft('armor_up_3', 'FHF/BGB/ H ', F='felt_sheet', H='hook_strap', B='sheep_bell', G='barley_glue')
upgrade('armor', 3, 'armor_up_3', 'Big creatures can\'t knock you down by stomping anymore.')
item('tools_kit_2', 'Shear Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_2', 'ISI/ H ', I='wheel_iron', S='shepherd_shears', H='hook_strap')
upgrade('tools', 2, 'tools_kit_2', 'You dig and chop at full speed while you ride.')

# --- into the quarry, then to the lake ---
item('lift_winch', 'Lift Winch', 'Starts the lift down into the Wheel Quarry.', type='key', new=True)
craft('lift_winch', ' L /WCW/ G ', L='giant_leash', W='wheel_iron', C='create:cogwheel', G='axle_grease')
item('walker_saddle', 'Walker Saddle', 'For the Walker that comes when you whistle.', new=True)
craft('walker_saddle', 'FFF/LGL/S S', F='felt_sheet', L='mc:leather', G='giant_leash', S='hook_strap')
item('caravan_whistle', 'Walker Whistle', 'Calls a Walker for you to ride.', type='gear')
craft('caravan_whistle', ' B/T /S ', B='museum:afterbrass', T='worm_tooth', S='walker_saddle')

# --- level 4: the weapon with wheels before the ride, the armor with springs from the lake ---
item('weapon_up_4', 'Runner Weapon Level 4', 'Use it at a forge with your Runner Weapon.', new=True)
craft('weapon_up_4', 'I I/GOG/IOI', I='wheel_iron', G='axle_grease', O='old_wheel')
upgrade('weapon', 4, 'weapon_up_4', 'Riding a Walker counts as running, so you hit harder.')
item('armor_up_4', 'Runner Armor Level 4', 'Use it at a forge, one for each piece of Runner Armor.', new=True)
craft('armor_up_4', 'GHG/S S/KHK', G='barley_glue', H='hook_strap', S='bed_spring', K='kneeroot_root')
upgrade('armor', 4, 'armor_up_4', 'Step up full blocks without jumping. Take half as much fall damage.')

# --- level 5: with the Giant Worm and the Runaway House the set is maxed out, before the final boss ---
item('weapon_up_5', 'Runner Weapon Level 5', 'Use it at a forge with your Runner Weapon.', new=True)
craft('weapon_up_5', 'OIO/GTG/IOI', O='old_wheel', I='wheel_iron', G='axle_grease', T='worm_tooth')
upgrade('weapon', 5, 'weapon_up_5', 'At full speed, strong hits shake the ground and stagger even giants.')
item('armor_up_5', 'Runner Armor Level 5', 'Use it at a forge, one for each piece of Runner Armor.', new=True)
craft('armor_up_5', 'GHG/SLS/KSK', G='barley_glue', H='hook_strap', S='bed_spring', L='house_lamp', K='kneeroot_root')
upgrade('armor', 5, 'armor_up_5', 'You heal slowly while you keep moving.')
item('runner_stone', 'Fast Road Stone', 'You run much faster on it. Build your own roads.', type='block')
craft('runner_stone*8', 'SSS/SGS/SSS', S='mc:smooth_stone', G='axle_grease')
item('tools_kit_3', 'Road Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_3', 'ITI/RHR', I='wheel_iron', T='worm_tooth', R='runner_stone', H='hook_strap')
upgrade('tools', 3, 'tools_kit_3', 'Walk with your shovel in hand to build a road.')

# --- the bait that calls the boss: a cart, a house and a lamp ---
item('iron_wheel', 'Iron Wheel', 'The Little Cart needs four.', new=True)
make('deploy', 'iron_wheel', 'old_wheel', 'wheel_iron_sheet')
item('little_cart', 'Little Cart', 'The lower half of the Bait House. It rolls.', new=True)
craft('little_cart', 'WAW/SGS/WAW', W='iron_wheel', A='workshop:tacksteel', S='hook_strap', G='axle_grease')
item('strong_board', 'Strong Board', 'A plank with a Brass Corner. The walls of the Little House.', new=True)
make('deploy', 'strong_board', 'mc:spruce_planks', 'brass_corner')
item('felt_roof', 'Felt Roof', 'The roof of the Little House.', new=True)
craft('felt_roof', 'FFF/G G/PPP', F='felt_sheet', G='barley_glue', P='mc:spruce_planks')
item('lit_lamp', 'Burning House Lamp', 'Shines out of the window of the Little House.', new=True)
make('mix', 'lit_lamp', 'house_lamp*1', 'eel_oil*1')
item('little_house', 'Little House', 'The upper half of the Bait House.', new=True)
craft('little_house', ' R /BLB/B B', R='felt_roof', B='strong_board', L='lit_lamp')
item('bait_house', 'Bait House', 'Place on the altar in the Sunken Town to summon the Giant Walker.', type='summon', new=True)
make('deploy', 'bait_house', 'little_cart', 'little_house', note='The Deployer sets the house onto the cart')

# --- handy on the road, nobody has to make them ---
item('camp_pegs', 'Pocket Tent', 'Sets up a tent with a bed on flat ground. Pull the pole to pack it up.', type='gear')
craft('camp_pegs', ' F /FSF/N N', F='felt_sheet', S='hook_strap', N='hobnail')
item('rolled_bridge', 'Rolled Bridge', 'Use it at a gap to roll out 12 planks. They roll up behind you.', type='gear')
craft('rolled_bridge', 'PPP/S S', P='mc:spruce_planks', S='hook_strap')
item('dobs_spoon', 'Sharing Spoon', 'Wear it. When you eat, friends beside you are fed too.', type='gear')
craft('dobs_spoon', 'B/S/S', B='brass_corner', S='mc:stick')

# --- our piece of the second portal ---
item('gate_stone', 'Walker Stone', 'Four of them go into the Second Three Worlds Portal.', type='block', new=True)
craft('gate_stone*4', 'HRH/RCR/HRH', H='white_hide', R='runner_stone', C='firstmark:signal_crystal')
item('gate_seal', 'Walker Seal', 'Goes into the Second Three Worlds Portal.', type='key', new=True)
craft('gate_seal', 'L/C/S', L='house_lamp', C='milestone', S='bed_spring')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:silk_glider', 'Silk Glider', 'Farther and faster than the Paper Glider. Can flap twice.', type='gear', new=True)
craft('worldkeepers:silk_glider', 'CCC/MGM/ X ', G='firstmark:glider', C='felt_sheet', M='hook_strap', X='mc:leather', note='You can also make it in the Buried Sun or in the Dream Kingdom')

# --- the people. All but Perrin live in the town and walk with it ---
person('rolf', 'Rolf', 'the scout', 'Where you arrive, later on the big stairs in town.', was='Rolf of Two Wells')
person('gerda', 'Gerda', 'who leads the town', 'The town square, at the top of the big stairs', was='Gerda of Drum Hill')
person('lina', 'Lina', 'the smith and cart builder', 'The forge on the town square', was='Ottoline of Far Paddock')
person('dob', 'Dob', 'the cook', 'The kitchen on the town square', was='Dob of the Bread Stair')
person('wen', 'Wen', 'an old driver without a house', 'The stable at the foot of the big stairs', was='Wen of the High Shelf')
person('perrin', 'Perrin', 'who keeps the lost luggage', 'The Lost Luggage Yard', was='Old Perrin of the Low Wall')

quest('map', 'The Town With Legs', 'rolf', "See those lamps? That's our town, on the backs of giant Walkers! Make a map or you'll lose it.",
      [('Climb the big stairs into the Walking Town.', ''), ('Craft and use a Road Map. Hurrybeasts drop the leather for it.', 'world_map')], 30, 'A Spyglass, before you start.')
quest('deployer', 'Wool Like Iron', 'lina', 'Not even swords cut our wool. Dig some up, wash it and build a Deployer for it.',
      [('Dig Dirty Walker Wool out of the gray stripes in hills and caves. Wash it.', 'treadwool'), ('Build a Deployer.', 'create:deployer'), ('Make a Hook Strap. Burrs at the River Crossing drop the hooks.', 'hook_strap')], 50, 'A Brass Hand and an Electron Tube, before you start')
quest('level1', 'Dressed for the Road', 'lina', 'Dressed like that? Take coats from the Lost Luggage Yard and nails from the Toll House.',
      [('Find Old Travel Coats at the Lost Luggage Yard and Boot Nails at the Toll House.', 'old_coat hobnail'), ('Craft the Runner Weapon and the full Runner Armor.', 'weapon1 armor1'), ('Use the Wrapped Tool Upgrade on your pickaxe. Mine Raw Wheel Iron.', 'tools1 raw_wheel_iron')], 55, 'Two bars of Embersteel, before you start')
quest('sheepfold', 'Bad Dog', 'gerda', "A giant sheepdog by the road thinks we're sheep. We can't move on until it's gone.",
      [('Beat the Giant Sheepdog in the Sheepfold.', 'beat:sheepfold')], 90, '1 skill point. The town walks to its next stop.', points=1)
quest('level3', 'Blades and Bells', 'lina', 'Old shears make good blades. With a sheep bell on your armor, herds walk around you!',
      [('Make Wheel Iron, Wheel Grease and Barley Glue.', 'wheel_iron axle_grease barley_glue'), ('Upgrade your weapon and armor to level 3.', 'weapon2 weapon3 armor2 armor3'), ('Use the Shear Tool Upgrade on your tools.', 'tools2')], 65)
quest('quarry', 'It Eats Carts', 'rolf', 'Something in the quarry ate four carts! We need their wheels, but the lift has no winch.',
      [('Craft the Lift Winch for the quarry lift.', 'lift_winch'), ('Beat the Giant Worm in the Wheel Quarry.', 'beat:quarry')], 95, '1 skill point. The town walks to its next stop.', points=1)
quest('whistle', 'My House Ran Away', 'wen', "My house ran away! You'll never catch it on foot. Make a whistle and call a Walker.",
      [('Craft the Walker Whistle.', 'caravan_whistle'), ('Blow it and ride your Walker.', ''), ('Upgrade your weapon to level 4.', 'weapon4')], 65, 'Your own Walker, wherever you whistle in this world.')
quest('lake', 'Catch That House', 'wen', 'There goes my house, dropping my things! Keep the bed springs, but leave the roof on.',
      [('Collect Bed Springs from the boxes around Heel Lake.', 'bed_spring'), ('Upgrade your armor to level 4.', 'armor4'), ('Ride beside the Runaway House and beat it.', 'beat:heel_lake')], 105, '1 skill point.', points=1)
quest('maxed', 'Better Than Flowers', 'lina', "A giant tooth and a lamp that never goes out! Better than flowers. Let's finish your gear.",
      [('Upgrade your weapon and armor to level 5.', 'weapon5 armor5'), ('Use the Road Tool Upgrade on your tools.', 'tools3')], 65)
quest('bait', 'A Very Small Town', 'gerda', "The white beast is close. It wants a town, so let's build it a very small one.",
      [('Craft the Little Cart with 4 Iron Wheels.', 'little_cart'), ('Craft the Little House.', 'little_house'), ('Let a Deployer set the house onto the cart to make the Bait House.', 'bait_house')], 75)
quest('giant', 'The Giant Walker', 'gerda', 'That beast has chased us all my life. Put the Bait House on the altar and step back.',
      [('Put the Bait House on the altar in the Sunken Town. Beat the Giant Walker.', 'beat:bide')], 150, '1 skill point, 4 Walker Cores and 8 White Hides', points=1)
quest('portal', 'White as Snow', 'rolf', "Walker Stones need White Hide. Make four and a seal. That's our piece of the second portal.",
      [('Make four Walker Stones and the Walker Seal.', 'gate_stone gate_seal'), ('At the Workshop, open the next world. With all 3 pieces, build the second portal.', '')], 60, '1 of 3 pieces of the second portal.')

quest('trial', 'Keep Your Feet Moving', 'rolf', "Stand still out here and you'll get bitten. Keep moving when you fight.",
      [('Kill 10 mobs with skills without standing still.', '')], 35, '1 skill point', kind='class', points=1)
quest('stew', 'Stew for Runners', 'dob', 'You can eat my stew while running. I need an eel, barley and a root.',
      [('Catch a Road Eel at the River Crossing.', 'road_eel'), ('Make Walking Stew.', 'walking_stew')], 35, '4 more bowls of Walking Stew.', kind='side')
quest('field', 'Bread for Everybody', 'dob', 'The whole town wants bread, and I only have two hands. Build a machine to cut barley.',
      [('Plant a field of Barley.', 'barley'), ('Harvest the field with a Mechanical Harvester.', 'create:mechanical_harvester')], 35, 'A Mechanical Piston, before you start, then 16 Rich Soil.', kind='side')
quest('luggage', 'Suitcases on the Run', 'perrin', 'I look after lost suitcases. That was easy before they grew legs. Stop five of them!',
      [('Kill 5 Trunk Crabs at the Lost Luggage Yard.', '')], 35, 'A Rolled Bridge and six Brass Corners', kind='side')

tip('You can see the town from far away, day or night.')
tip('Beat a dungeon and the town walks on. The Road Map shows where.')
tip('The quarry lift needs the Lift Winch shown on its hook.')
tip('The outline on the Sunken Town altar shows what it needs: the Bait House.')
