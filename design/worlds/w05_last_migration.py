from plan import *
world('last_migration', 5, 4, 'The Walking Town', was='The Last Migration',
      look='Endless grass plains, one long road, and a town that rides on giant six-legged beasts.',
      problem='A giant white beast hunts the walking town. Beat it and the town is safe.',
      boss='The Giant Walker', guide='Gerda, who leads the town')

# --- places, from outside to inside. Beat a dungeon and the town walks to its next stop by itself ---
place('yonder', 'The Walking Town', 'town', 0, [], 'Safe. Houses, a forge and a kitchen ride on giant beasts. Stairs lead up the biggest one\'s leg.', was='Yonder')
place('yonder_shelf', 'The Quarry Stop', 'small', 2, [], 'The town walks here when you beat the Giant Sheepdog. The Wheel Quarry is close.', need='beat:sheepfold', was='The Dry Rest')
place('yonder_lake', 'The Lake Stop', 'small', 3, [], 'The town walks here when you beat the Giant Worm. Heel Lake is close.', need='beat:quarry', was='The Long Rest')
place('kettle_ford', 'The River Crossing', 'small', 1, ['burr'], 'Good fishing beside a giant stone kettle. Road Eels live here, and Burrs roll along the river.', was='Kettle Ford')
place('lost_property', 'The Lost Luggage Yard', 'small', 1, ['trunk_crab'], 'Hills of old suitcases with tunnels between them. Look for the red ones: they hold coats. Some have legs and run off: Trunk Crabs.', was='Lost Property')
place('toll_house', 'The Toll House', 'small', 1, ['empty_boots', 'strap_cutter'], 'A big house across the road. Empty Boots walk around in it and drop Boot Nails.', was='The Toll House')
place('sheepfold', 'The Sheepfold', 'dungeon', 1, ['heeler'], 'Three round walls, one inside the other. Find the gap in each wall. The Giant Sheepdog waits in the middle.', boss='The Giant Sheepdog', trick='It runs at you. Step aside, then hit it right after its whip cracks.', was='The Sheepfold, with The Drover')
place('quarry', 'The Wheel Quarry', 'dungeon', 3, ['treadworm', 'strap_cutter'], 'A deep pit full of broken carts. Only the lift goes down, and it needs a winch.', need='lift_winch', boss='The Giant Worm', trick='It charges at you. Step aside and hit it while its teeth are stuck in the ground.', was='Wheel Quarry, with Cartbreaker')
place('heel_lake', 'Heel Lake', 'dungeon', 4, ['empty_boots', 'burr'], 'A beast with a house on its back drops boxes as it runs around the lake. Ride a Walker to keep up.', need='caravan_whistle', boss='The Runaway House', trick='Ride beside it, never in front of it, and hit its legs.', was='Heel Lake, with Number Six')
place('bide', 'The Sunken Town', 'boss', 5, ['gleaner'], 'A round town in a huge hole in the middle of the plains. The altar stands on the square at the bottom.', need='bait_house', boss='The Giant Walker', trick='Red lines show where it will stomp. Step off them, then hit its legs.', was='Bide, with The Follower')

# --- what you gather ---
raw('dirty_wool', 'Dirty Walker Wool', 'ore', 'Dig it out of the gray stripes in hills and caves.', new=True)
raw('raw_wheel_iron', 'Raw Wheel Iron', 'ore', 'Round lumps in the orange rock around the Wheel Quarry.', where='the orange plains', need='tools1', new=True)
raw('barley', 'Barley', 'crop', 'Grows wild on the orange plains. Plant it anywhere.')
raw('kneeroot_root', 'Kneeroot', 'plant', 'The root of a pale flower. Grows in the high grass.')
raw('road_eel', 'Road Eel', 'fish', 'Fish at the River Crossing. Any rod will do.', where='kettle_ford')
raw('mc:leather', 'Leather', 'drop', 'From Hurrybeasts, which run over the plains in herds.')
raw('old_coat', 'Old Travel Coat', 'scavenge', 'In the red suitcases at the Lost Luggage Yard. All eight hold 1 each, even the ones that run away.', where='lost_property', new=True)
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
raw('milestone', 'Walker Core', 'boss', 'The Giant Walker drops 4. Keep one. You\'ll need it at the very end. Call it again for more.', where='bide')
raw('white_hide', 'White Hide', 'boss', 'The Giant Walker drops 8.', where='bide', new=True)

# --- first steps: the wool that does the job of a metal ---
item('world_map', 'Road Map', 'Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every dungeon, the boss and where the town is.', type='gear', new=True)
craft('world_map', 'PPP/PLP/PPP', P='mc:paper', L='mc:leather')
item('treadwool', 'Walker Wool', 'The metal of this world: wool so tough that nothing cuts it.')
make('wash', 'treadwool', 'dirty_wool', note='A fan that blows through water washes it')
item('felt_sheet', 'Felt Sheet', 'Walker Wool pressed flat. For straps, coats and roofs.', new=True)
make('press', 'felt_sheet', 'treadwool')

# --- the Deployer ---
machine('deploy', 'create:deployer', 'Puts one thing onto another. Lay the first on a Depot below it, right-click its hand with the second.')
craft('create:deployer', 'WEW/ C / H ', W='treadwool', E='create:electron_tube', C='create:brass_casing', H='create:brass_hand', note='Create, nearly the usual recipe')
item('hook_strap', 'Hook Strap', 'A strap that sticks to itself. Holds carts and gear together.', new=True)
make('deploy', 'hook_strap*2', 'felt_sheet', 'burr_hook')

# --- farm and fish ---
item('barley_glue', 'Barley Glue', 'Glue for felt. For your armor and the roof of the Little House.', new=True)
make('mix', 'barley_glue*2', 'barley*2', 'mc:water_bucket', note='Water in the basin, by pipe or bucket')
item('eel_oil', 'Road Eel Oil', 'A liquid. It burns in lamps and makes wheels turn easily.', new=True)
make('compact', 'eel_oil*2', 'road_eel', note='The Press squeezes it out over a Basin. One eel gives half a bucket. 1 of a liquid is a quarter bucket (250 mB)')
item('axle_grease', 'Wheel Grease', 'For everything that has to turn or roll.', new=True)
make('mix', 'axle_grease*2', 'eel_oil*1', 'workshop:graphite')
item('walking_stew', 'Walking Stew', 'Eat it before the fight: you run faster for five minutes.', type='food')
make('cook', 'walking_stew', 'road_eel*1', 'barley*1', 'kneeroot_root*1', 'fd:onion*1')

# --- the set of this world, level 1: its power is to keep moving ---
gearset('Runner', weapon='Keep moving to hit harder. Stop and you lose the bonus.', armor='While you run, every hit hurts you a quarter less.',
        home='Made for wide plains and big stamping creatures: as long as you run, you hit harder and they hurt you less.', was='Wayfarer and Roadworn',
        explore='Herds go around you, you step up blocks automatically, you can dig while riding a Walker and a road appears under your feet.')
item('set_weapon', 'Runner Weapon', 'Your class weapon for this world: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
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
item('tools_kit_1', 'Wrapped Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
craft('tools_kit_1', 'SSS/ W ', S='firstmark:firstmark_steel', W='treadwool')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Raw Wheel Iron.')

# --- wheel iron ---
item('wheel_iron', 'Wheel Iron', 'Hard iron for your weapon, for wheels, the lift and farm machines.', new=True)
make('blast', 'wheel_iron', 'raw_wheel_iron')
item('wheel_iron_sheet', 'Wheel Iron Sheet', 'Flat iron. It wraps around wheels and fits on farm machines.', new=True)
make('press', 'wheel_iron_sheet', 'wheel_iron')
item('create:mechanical_harvester', 'Mechanical Harvester', 'Push it over a field with a Mechanical Piston to harvest and replant crops.', type='machine')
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
item('tools_kit_2', 'Shear Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'ISI/ H ', I='wheel_iron', S='shepherd_shears', H='hook_strap')
upgrade('tools', 2, 'tools_kit_2', 'You dig and chop at full speed while you ride.')

# --- into the quarry, then to the lake ---
item('lift_winch', 'Lift Winch', 'Starts the lift down into the Wheel Quarry.', type='key', new=True)
craft('lift_winch', ' L /WCW/ G ', L='giant_leash', W='wheel_iron', C='create:cogwheel', G='axle_grease')
item('walker_saddle', 'Walker Saddle', 'For the Walker that comes when you whistle.', new=True)
craft('walker_saddle', 'FFF/LGL/S S', F='felt_sheet', L='mc:leather', G='giant_leash', S='hook_strap')
item('caravan_whistle', 'Walker Whistle', 'Blow it to call and ride a Walker, a fast beast with six legs.', type='gear')
craft('caravan_whistle', ' B/T /S ', B='museum:afterbrass', T='worm_tooth', S='walker_saddle')

# --- level 4: the weapon with wheels before the ride, the armor with springs from the lake ---
item('weapon_up_4', 'Runner Weapon Level 4', 'Use it at a forge with your Runner Weapon.', new=True)
craft('weapon_up_4', 'I I/GOG/IOI', I='wheel_iron', G='axle_grease', O='old_wheel')
upgrade('weapon', 4, 'weapon_up_4', 'Riding counts as running: you hit just as hard from the back of a Walker.')
item('armor_up_4', 'Runner Armor Level 4', 'Use it at a forge, one for each piece of Runner Armor.', new=True)
craft('armor_up_4', 'GHG/S S/KHK', G='barley_glue', H='hook_strap', S='bed_spring', K='kneeroot_root')
upgrade('armor', 4, 'armor_up_4', 'Step up full blocks without jumping. Take half as much fall damage.')

# --- level 5: with the Giant Worm and the Runaway House the set is maxed out, before the final boss ---
item('weapon_up_5', 'Runner Weapon Level 5', 'Use it at a forge with your Runner Weapon. This is the last level.', new=True)
craft('weapon_up_5', 'OIO/GTG/IOI', O='old_wheel', I='wheel_iron', G='axle_grease', T='worm_tooth')
upgrade('weapon', 5, 'weapon_up_5', 'At full speed a strong hit shakes the ground, and even giants stumble.')
item('armor_up_5', 'Runner Armor Level 5', 'Use it at a forge, one for each piece of Runner Armor. This is the last level.', new=True)
craft('armor_up_5', 'GHG/SLS/KSK', G='barley_glue', H='hook_strap', S='bed_spring', L='house_lamp', K='kneeroot_root')
upgrade('armor', 5, 'armor_up_5', 'You heal slowly while you keep moving.')
item('runner_stone', 'Fast Road Stone', 'You run much faster on it. Build your own roads.', type='block')
craft('runner_stone*8', 'SSS/SGS/SSS', S='mc:smooth_stone', G='axle_grease')
item('tools_kit_3', 'Road Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'ITI/RHR', I='wheel_iron', T='worm_tooth', R='runner_stone', H='hook_strap')
upgrade('tools', 3, 'tools_kit_3', 'Walk with your shovel in hand and a road grows under your feet.')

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
item('bait_house', 'Bait House', 'Put it on the altar in the Sunken Town. The Giant Walker mistakes it for the town and comes.', type='summon', new=True)
make('deploy', 'bait_house', 'little_cart', 'little_house', note='The Deployer sets the house onto the cart')

# --- handy on the road, nobody has to make them ---
item('camp_pegs', 'Pocket Tent', 'Click flat ground to set up a tent with a bed. Pull the pole to pack it up.', type='gear')
craft('camp_pegs', ' F /FSF/N N', F='felt_sheet', S='hook_strap', N='hobnail')
item('rolled_bridge', 'Rolled Bridge', 'Click a gap to roll out twelve planks. They roll back up behind you.', type='gear')
craft('rolled_bridge', 'PPP/S S', P='mc:spruce_planks', S='hook_strap')
item('dobs_spoon', 'Sharing Spoon', 'Wear it. When you eat, friends beside you are fed too.', type='gear')
craft('dobs_spoon', 'B/S/S', B='brass_corner', S='mc:stick')

# --- our piece of the second portal ---
item('gate_stone', 'Walker Stone', 'Four of them go into the Second Three Worlds Portal.', type='block', new=True)
craft('gate_stone*4', 'HRH/RCR/HRH', H='white_hide', R='runner_stone', C='firstmark:signal_crystal')
item('gate_seal', 'Walker Seal', 'Goes into the Second Three Worlds Portal. It shows that you finished this world.', type='key', new=True)
craft('gate_seal', 'L/C/S', L='house_lamp', C='milestone', S='bed_spring')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:silk_glider', 'Silk Glider', 'Flies farther and faster than the Paper Glider, and you can flap twice in the air.', type='gear', new=True)
craft('worldkeepers:silk_glider', 'CCC/MGM/ X ', G='firstmark:glider', C='felt_sheet', M='hook_strap', X='mc:leather', note='You can also make it in the Buried Sun or in the Dream Kingdom')

# --- the people. All but Perrin live in the town and walk with it ---
person('rolf', 'Rolf', 'the scout', 'He meets you when you arrive. Later he\'s on the big stairs in town.', was='Rolf of Two Wells')
person('gerda', 'Gerda', 'who leads the town', 'The town square, at the top of the big stairs', was='Gerda of Drum Hill')
person('lina', 'Lina', 'the smith and cart builder', 'The forge on the town square', was='Ottoline of Far Paddock')
person('dob', 'Dob', 'the cook', 'The kitchen on the town square', was='Dob of the Bread Stair')
person('wen', 'Wen', 'an old driver without a house', 'The stable at the foot of the big stairs', was='Wen of the High Shelf')
person('perrin', 'Perrin', 'who keeps the lost luggage', 'The Lost Luggage Yard', was='Old Perrin of the Low Wall')

quest('map', 'The Town With Legs', 'rolf', 'See those lamps? That\'s our town. Yes, it has legs. Come on up and make a map on the way. I\'m the scout and even I lose track of it.',
      [('Walk up the big stairs into the Walking Town.', ''), ('Craft the Road Map and right-click it. Hurrybeasts on the plains drop the leather.', 'world_map')], 30, 'A Spyglass, before you start. The map always shows where the town is')
quest('deployer', 'Wool Like Iron', 'lina', 'No scissors can cut our wool. No sword either. Dig some out and wash it. Then build a machine with a hand. Mine are always full.',
      [('Dig Dirty Walker Wool out of the gray stripes and wash it.', 'treadwool'), ('Build a Deployer.', 'create:deployer'), ('Make a Hook Strap. Burrs at the River Crossing drop the hooks.', 'hook_strap')], 50, 'A Brass Hand and an Electron Tube, before you start')
quest('level1', 'Dressed for the Road', 'lina', 'You\'re coming with us dressed like that? Perrin gives away old coats. Check the red suitcases. The nails are in boots. The boots walk around.',
      [('Find Old Travel Coats at the Lost Luggage Yard and Boot Nails at the Toll House.', 'old_coat hobnail'), ('Craft the Runner Weapon and all four pieces of the Runner Armor.', 'weapon1 armor1'), ('Put the Wrapped Tool Upgrade on your tools at the forge. Mine Raw Wheel Iron.', 'tools1 raw_wheel_iron')], 55, 'Two bars of Embersteel, before you start')
quest('sheepfold', 'Bad Dog', 'gerda', 'A sheepdog as big as a house is lying by the road. It thinks we\'re sheep. We can\'t move on until it\'s gone.',
      [('Beat the Giant Sheepdog in the Sheepfold.', 'beat:sheepfold')], 90, '1 skill point for your first time in this dungeon. The town walks on', points=1)
quest('level3', 'Blades and Bells', 'lina', 'Old shears make good blades. And with a sheep bell on your armor, every herd walks around you. I didn\'t believe it either.',
      [('Melt Raw Wheel Iron, and make Wheel Grease and Barley Glue.', 'wheel_iron axle_grease barley_glue'), ('Upgrade your weapon and armor to level 3 at the forge.', 'weapon2 weapon3 armor2 armor3'), ('Put the Shear Tool Upgrade on your tools at the forge.', 'tools2')], 65)
quest('quarry', 'It Eats Carts', 'rolf', 'I looked down into the quarry and something looked back. It\'s eaten four carts! We need the wheels down there, but the lift has no winch.',
      [('Craft the Lift Winch. The lift shows a picture of it.', 'lift_winch'), ('Beat the Giant Worm in the Wheel Quarry.', 'beat:quarry')], 95, '1 skill point for your first time in this dungeon. The town walks on', points=1)
quest('whistle', 'My House Ran Away', 'wen', 'My house ran away with my bed and my good hat in it. You\'ll never catch it on foot. You need a Walker, and Walkers come when you whistle.',
      [('Craft the Walker Whistle from a Giant Worm Tooth and a saddle.', 'caravan_whistle'), ('Blow it and ride your Walker.', ''), ('Bring your weapon to level 4 at the forge to hit harder while riding.', 'weapon4')], 65, 'A Walker of your own, wherever you whistle in this world')
quest('lake', 'Catch That House', 'wen', 'There it goes, running around the lake and dropping my things! Keep the springs from my bed. But please leave the roof on. I want to move back in.',
      [('Ride around Heel Lake and collect Bed Springs from the lost boxes.', 'bed_spring'), ('Bring your armor to level 4 at the forge.', 'armor4'), ('Ride beside the Runaway House and beat it.', 'beat:heel_lake')], 105, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'Better Than Flowers', 'lina', 'A giant tooth and a lamp that never goes out! Other people bring me flowers. This is better. After this I have nothing left to teach you.',
      [('Upgrade your weapon and armor to level 5 at the forge.', 'weapon5 armor5'), ('Put the Road Tool Upgrade on your tools at the forge.', 'tools3')], 65)
quest('bait', 'A Very Small Town', 'gerda', 'The white beast is close. I hear it at night. It wants a town, so let\'s build it one. A very small one, with a lamp in the window.',
      [('Make the Little Cart. It needs four Iron Wheels.', 'little_cart'), ('Make the Little House with its roof, walls and lamp.', 'little_house'), ('Let a Deployer set the house onto the cart.', 'bait_house')], 75)
quest('giant', 'The Giant Walker', 'gerda', 'Put the Bait House on the altar in the Sunken Town. Then step back. Farther. It\'s been chasing us all my life. Today it stops.',
      [('Put the Bait House on the altar in the Sunken Town.', 'beat:bide')], 150, '1 skill point, 4 Walker Cores and 8 White Hides', points=1)
quest('portal', 'White as Snow', 'rolf', 'White Hide makes the best stones! Four stones and a seal. That\'s our part of the second portal. Don\'t drop them on your foot.',
      [('Make four Walker Stones and the Walker Seal.', 'gate_stone gate_seal'), ('Go back to the Workshop. Take the next key, or build the second portal.', '')], 60, 'One of the three pieces of the second portal')

quest('trial', 'Keep Your Feet Moving', 'rolf', 'If you stand still out here, you\'ll get bitten. I learned that the hard way with my left foot. Keep moving when you fight.',
      [('Beat ten enemies with your skills and never stand still while you fight.', '')], 35, '1 skill point', kind='class', points=1)
quest('stew', 'Stew for Runners', 'dob', 'My stew has a lid with a hole in it, so you can eat while you run. I have the hole. I need the eel, the barley and the root.',
      [('Catch a Road Eel at the River Crossing.', 'road_eel'), ('Make Walking Stew.', 'walking_stew')], 35, 'Four more bowls of Walking Stew. It makes you fast in the boss fight', kind='side')
quest('field', 'Bread for Everybody', 'dob', 'The whole town wants bread, every day, at the same time. I have two hands. Your machines have more. Teach one to cut barley.',
      [('Plant a field of Barley.', 'barley'), ('Build a Mechanical Harvester and harvest the field with it.', 'create:mechanical_harvester')], 35, 'A Mechanical Piston before you start, then 16 Rich Soil: plants grow faster on it', kind='side')
quest('luggage', 'Suitcases on the Run', 'perrin', 'People lose their suitcases, and I keep them safe. That was easy before they grew legs. Stop five of them, and pick something nice.',
      [('Beat five Trunk Crabs at the Lost Luggage Yard.', '')], 35, 'A Rolled Bridge and six Brass Corners', kind='side')

tip('The town is as tall as a hill and full of lamps. You can see it from far away, day or night.')
tip('Beat a dungeon and the town gets up and walks to its next stop. A new pin on the Road Map shows where.')
tip('The quarry lift won\'t move. Its empty hook shows a picture of the Lift Winch.')
tip('Until you bring the Bait House, a faint outline of it appears on the altar in the Sunken Town.')
