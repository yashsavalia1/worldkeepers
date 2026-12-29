from plan import *
world('bone_orchard', 7, 5, "The Giant's Bones", was='The Bone Orchard',
      look='Autumn gardens and orchards on the skeletons of giants.',
      problem='A giant made of bones eats the whole harvest every autumn.',
      boss='The Bone Giant', guide='Vetch, the gardener')

# --- places, from outside to inside ---
place('village', 'Rib Village', 'town', 0, [], 'Safe. Houses between giant ribs with a forge, kitchen and garden beds.', was='Overwinter')
place('gardens', 'The Village Gardens', 'small', 1, ['marrow_grub'], 'Rosemary, onions and a few peas grow here. Tomatoes climb up ropes.', was='The Nursery')
place('orchard', 'The Autumn Orchard', 'small', 1, ['root_boar', 'bindweed', 'skull_bees'], 'Fruit trees between giant ribs. Bees live in the old skulls.', was='The Standing Rows')
place('footprint_pond', 'The Footprint Pond', 'small', 1, ['echo_heron'], 'A pond in the footprint of a giant. Ribfish live here.', was='The ponds on The Furrow')
place('giants_coat', "The Giant's Coat", 'small', 1, ['mite', 'pickbone'], "A giant's coat covers a hill. Climb its buttons and search 6 pockets for fishhooks.")
place('rib_hills', 'The Rib Hills', 'small', 2, ['wrong_bone', 'ribwalker'], 'The biggest ribs of all. Bone Amber glows yellow inside them.', was='The Shoulder')
place('boar_farm', 'The Boar Farm', 'dungeon', 1, ['root_boar', 'pickbone'], 'An old farm full of boars. Chests hold Giant Pumpkin Seeds and Old Spades.', boss='The Boar Queen', trick='Dodge her charge in front of a wall. Hit her while she is stuck.', was='Old Sow in The Planted Field')
place('skull', "The Giant's Skull", 'dungeon', 3, ['marrow_grub', 'skullet', 'snapjaw'], "Tunnels in a giant's head. Cross the gap with a bone bridge.", need='bone_grower', boss='The Grub Queen', trick='Green circles are safe. Stand in one before the jaw closes.', was='The Toothache in The Split')
place('compost_pit', 'The Compost Pit', 'dungeon', 3, ['puffcap', 'mite', 'marrow_grub'], 'Full of bad air. Chests hold Warm Moss, Giant Iron and Bone Amber.', need='herb_mask', boss='The Giant Beetle', trick='Leave dark circles before the ground sinks. Run to the middle when the beetle drums.', was='The Sexton in The Heap Pit')
place('giants_hand', "The Giant's Hand", 'boss', 5, ['skull_choir'], 'A huge bone arm. The stone table at its foot is the altar.', need='giants_dinner', boss='The Bone Giant', trick='Step out of the dusty lanes when he runs. Among his copies, the one with a dark ring is real.', was='The Anniversary')

# --- what you gather ---
raw('raw_giantiron', 'Raw Giant Iron', 'ore', 'Mine it in any hill. The stones are rust red.')
raw('long_bone', 'Giant Bone', 'ore', 'Break the huge bones around you with a pickaxe.')
raw('giant_hook', 'Giant Fishhook', 'scavenge', "Hold right-click on the things in the 6 pockets of the Giant's Coat. You need 5.", where='giants_coat', new=True)
raw('bone_amber', 'Bone Amber', 'ore', 'Yellow stones inside the ribs of the Rib Hills. They glow.', where='rib_hills', need='tools1', new=True)
raw('rosemary', 'Rosemary', 'plant', 'A purple herb. Pick it in the Village Gardens.', where='gardens')
raw('medlars', 'Medlars', 'plant', 'Brown autumn fruit. Pick them from the trees in the Autumn Orchard.', where='orchard')
raw('marrowfat_peas', 'Giant Peas', 'crop', 'Find a few in the Village Gardens. They only grow in Bone Soil.', need='bone_soil')
raw('giants_seed', 'Giant Pumpkin Seeds', 'loot', 'Found in chests in the Boar Farm. Giant Pumpkins drop more.', where='boar_farm')
raw('worn_spade', 'Old Spade', 'loot', 'Found in chests in the Boar Farm.', where='boar_farm')
raw('giant_pumpkin', 'Giant Pumpkin', 'crop', 'Plant Giant Pumpkin Seeds in Bone Soil. Each one grows 3 blocks wide.', need='giants_seed bone_soil', new=True)
raw('cord_fibre', 'Vine String', 'drop', 'From Bindweeds, the walking vines in the Autumn Orchard.', where='orchard')
raw('skull_honey', 'Skull Honey', 'drop', 'Dropped by Skull Bees in the Autumn Orchard.', where='orchard')
raw('rib_fish', 'Ribfish', 'fish', 'Fish in the Footprint Pond. Any rod will do.', where='footprint_pond')
raw('queen_tusk', "Boar Queen's Tusk", 'miniboss', 'The Boar Queen drops 8, twice what you need.', where='boar_farm', new=True)
raw('milk_tooth', 'Giant Tooth', 'loot', "In the chests of the Giant's Skull.", where='skull')
raw('queen_silk', 'Grub Silk', 'miniboss', 'The Grub Queen drops 4, twice what you need.', where='skull', new=True)
raw('grave_moss', 'Warm Moss', 'loot', 'Found in chests in the Compost Pit.', where='compost_pit')
raw('beetle_shell', 'Beetle Shell', 'miniboss', 'The Giant Beetle drops 6 pieces, twice what you need.', where='compost_pit', new=True)
raw('wishbone', 'Bone Core', 'boss', 'The Bone Giant drops 4. Keep one for the Royal Palace.', where='giants_hand')

# --- first steps ---
item('world_map', "Map of the Giant's Bones", 'Right-click it once, then press M to open the map.', type='gear', new=True)
craft('world_map', 'PPP/PBP/PPP', P='mc:paper', B='long_bone')
item('giantiron_ingot', 'Giant Iron', 'The metal of this world. For gear, machines and Bone Steel.')
make('blast', 'giantiron_ingot', 'raw_giantiron')

# --- the Crushing Wheels ---
machine('crush', 'create:crushing_wheel', 'Drop items between two wheels. Crushes harder materials and yields more than the Millstone.')
big('create:crushing_wheel*2', ' BBB /BIAIB/BAWAB/BIAIB/ BBB ', B='long_bone', I='giantiron_ingot', A='create:andesite_alloy', W='last_migration:wheel_iron', note='In Mechanical Crafters, five wide and five high. Gives both wheels.')
item('giantiron_dust', 'Giant Iron Dust', 'Melt it. You get two Giant Iron from one stone.', new=True)
make('crush', 'giantiron_dust*2', 'raw_giantiron')
make('blast', 'giantiron_ingot', 'giantiron_dust')
make('crush', 'mc:quartz*3', 'firstmark:signal_crystal', note='The Millstone gives only 2.')
item('giant_meal', 'Giant Bone Meal', 'Ripens any crop instantly. Also for Bone Soil and Bone Steel.', new=True)
make('crush', 'giant_meal*3', 'long_bone')
item('bone_steel', 'Bone Steel', 'Harder than Giant Iron. For better gear and the Bone Seal.', new=True)
make('heat', 'bone_steel*2', 'giantiron_ingot*2', 'giant_meal*1')
item('amber_dust', 'Amber Dust', 'Melt it with sand to get Amber Glass.', new=True)
make('crush', 'amber_dust*2', 'bone_amber')
item('amber_glass', 'Amber Glass', 'Strong yellow glass. For the mask and the plate.', type='block')
make('heat', 'amber_glass*2', 'amber_dust*1', 'mc:sand*2')

# --- better and better soil ---
loose('fd:organic_compost*2', 'mc:dirt*2', 'medlars*2', 'fd:straw*2', 'mc:bone_meal*1', note="Farmer's Delight, one more recipe, with old fruit")
make('mix', 'fd:rich_soil*4', 'fd:organic_compost*2', 'mc:dirt*2', note="Farmer's Delight. Compost also turns into Rich Soil by itself, but slowly.")
item('bone_soil', 'Bone Soil', "Grows Giant Peas and Giant Pumpkins. Doubles other crops' growth speed.", type='block', new=True)
make('mix', 'bone_soil*4', 'fd:rich_soil*4', 'giant_meal*2')

# --- the set of this world, level 1 ---
gearset('Bone', weapon='Every 4th hit cracks armor, shells and bones. Cracked mobs take more damage for 5 seconds.',
        armor='Stand still for 2 seconds to take less damage and make your next hit stronger.',
        home="Your hits crack boars, beetles and bone monsters. Vines and jaws can't hold you.", was="Ossuary and Gravedigger's Set",
        explore='Climb bones and vines. Half damage from bad air. Tools show buried chests.')
item('hook_blade', 'Hook Blade', 'A pressed Giant Fishhook. For Bone Weapon levels 1 and 2.', new=True)
make('press', 'hook_blade', 'giant_hook')
item('set_weapon', 'Bone Weapon', 'Your class weapon: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' H /VHI/ B ', H='hook_blade', V='cord_fibre', I='giantiron_ingot', B='long_bone', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Bone Helmet', 'Part of the Bone Set.', type='gear', new=True)
craft('set_helmet', 'BIB/ V ', B='long_bone', I='giantiron_ingot', V='cord_fibre')
item('set_chest', 'Bone Chestplate', 'Part of the Bone Set.', type='gear', new=True)
craft('set_chest', 'B B/VIV/BIB', B='long_bone', I='giantiron_ingot', V='cord_fibre')
item('set_legs', 'Bone Leggings', 'Part of the Bone Set.', type='gear', new=True)
craft('set_legs', 'IBI/V V', B='long_bone', I='giantiron_ingot', V='cord_fibre')
item('set_boots', 'Bone Boots', 'Part of the Bone Set.', type='gear', new=True)
craft('set_boots', 'B B/I I', B='long_bone', I='giantiron_ingot')
item('tools_kit_1', 'Giant Iron Tool Upgrade', 'Use it at a forge, one for each tool. Stone tools work too.', new=True)
craft('tools_kit_1', 'III/VB ', I='giantiron_ingot', V='cord_fibre', B='long_bone')
upgrade('tools', 1, 'tools_kit_1', 'Your pickaxe can mine Bone Amber.')
item('robin_pin', 'Robin Pin', 'Wear it. The robin chirps when a hidden chest is near.', type='gear')
craft('robin_pin', ' F /IAI', F='mc:feather', I='giantiron_ingot', A='bone_amber')

# --- levels 2 and 3, with the chests of the Boar Farm ---
# The weapon goes the way of the digger: giant hooks, spades, steel and amber, giant teeth.
item('weapon_up_2', 'Bone Weapon Level 2', 'Use it at a forge with your Bone Weapon.', new=True)
craft('weapon_up_2', 'HSH/PHP', H='hook_blade', S='bone_steel', P='worn_spade')
upgrade('weapon', 2, 'weapon_up_2', 'A strong hit pins the enemy to the ground for one second.')
item('weapon_up_3', 'Bone Weapon Level 3', 'Use it at a forge with your Bone Weapon.', new=True)
craft('weapon_up_3', 'SAS/PAP/ S ', S='bone_steel', A='bone_amber', P='worn_spade')
upgrade('weapon', 3, 'weapon_up_3', 'Special attack copies the last mob you beat: run, jump, bite, spit or grab.')
# The armor goes the way of the gardener: it grows from vines, seeds, pumpkins, herbs and moss.
item('armor_up_2', 'Bone Armor Level 2', 'Use it at a forge, one for each piece of Bone Armor.', new=True)
craft('armor_up_2', ' V /GBG/V V', V='cord_fibre', G='giants_seed', B='long_bone')
upgrade('armor', 2, 'armor_up_2', 'You climb bones and vines as if they were ladders.')
item('pumpkin_peel', 'Giant Pumpkin Peel', 'As hard as wood. For the Bone Armor.', new=True)
make('saw', 'pumpkin_peel*4', 'giant_pumpkin', note='Too big for a knife')
item('dried_rosemary', 'Dried Rosemary', 'Smoked Rosemary. For Bone Armor and the Herb Mask.', new=True)
make('smoke', 'dried_rosemary', 'rosemary')
item('armor_up_3', 'Bone Armor Level 3', 'Use it at a forge, one for each piece of Bone Armor.', new=True)
craft('armor_up_3', 'PGP/GRG/ P ', P='pumpkin_peel', G='giants_seed', R='dried_rosemary')
upgrade('armor', 3, 'armor_up_3', 'Spores and poison hurt you only half as much.')
item('tools_kit_2', 'Tusk Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_2', 'STS/ A ', S='bone_steel', T='queen_tusk', A='bone_amber')
upgrade('tools', 2, 'tools_kit_2', 'Your shovel digs three by three blocks at once.')

# --- over the gap into the skull ---
item('bone_grower', 'Bone Grower', 'Grows a bone bridge over a gap. Sneak for a bone wall. Both last 1 minute.', type='gear', new=True)
craft('bone_grower', 'MAM/VTV/ S ', M='giant_meal', A='bone_amber', V='cord_fibre', T='queen_tusk', S='bone_steel', note='Does what rib_seed does today, but is never used up')

# --- through the bad air into the pit ---
item('herb_mask', 'Herb Mask', 'Lets you breathe in the Compost Pit.', type='key', new=True)
craft('herb_mask', 'DDD/GSG/ C ', D='dried_rosemary', G='amber_glass', S='queen_silk', C='sleeping_kingdom:dreamweave')

# --- levels 4 and 5: the skull is for the weapon, the pit for the armor. All maxed out before the final boss ---
item('weapon_up_4', 'Bone Weapon Level 4', 'Use it at a forge with your Bone Weapon.', new=True)
craft('weapon_up_4', 'ATA/S S/ATA', A='bone_amber', T='milk_tooth', S='bone_steel')
upgrade('weapon', 4, 'weapon_up_4', 'Every fourth hit also bites, dealing damage for three more seconds.')
item('weapon_up_5', 'Bone Weapon Level 5', 'Use it at a forge with your Bone Weapon.', new=True)
craft('weapon_up_5', 'ATA/TQT/ASA', A='bone_amber', T='milk_tooth', Q='queen_tusk', S='bone_steel')
upgrade('weapon', 5, 'weapon_up_5', 'Strong hits raise bone spikes that crack all mobs around you.')
item('armor_up_4', 'Bone Armor Level 4', 'Use it at a forge, one for each piece of Bone Armor.', new=True)
craft('armor_up_4', 'PMP/MRM/P P', P='pumpkin_peel', M='grave_moss', R='dried_rosemary')
upgrade('armor', 4, 'armor_up_4', 'Attacks from behind deal half damage.')
item('armor_up_5', 'Bone Armor Level 5', 'Use it at a forge, one for each piece of Bone Armor.', new=True)
craft('armor_up_5', 'PHP/MHM/MPM', P='pumpkin_peel', H='beetle_shell', M='grave_moss')
upgrade('armor', 5, 'armor_up_5', 'Once a minute your beetle shell stops one hit for you.')
item('tools_kit_3', 'Giant Tooth Tool Upgrade', 'Use it at a forge, one for each tool.', new=True)
craft('tools_kit_3', 'TKT/ S ', T='milk_tooth', K='queen_silk', S='bone_steel')
upgrade('tools', 3, 'tools_kit_3', 'Buried chests near you glow through the ground.')

# --- the dinner that calls the boss: plate, fork, stew, pie ---
item('giant_plate', 'Giant Plate', 'For dinner. From the Giant Beetle and from mining.', new=True)
craft('giant_plate', 'GSG/EHE', G='amber_glass', S='bone_steel', E='buried_sun:embersteel', H='beetle_shell')
item('giant_fork', 'Giant Fork', 'For dinner. From the skull, the Boar Queen and hunting.', new=True)
craft('giant_fork', 'T T/ Q / V ', T='milk_tooth', Q='queen_tusk', V='cord_fibre')
item('marrow_fat', 'Marrow', 'Cook Giant Bones or kill Marrow Grubs. For soup.')
make('cook', 'marrow_fat*2', 'long_bone')
item('pea_soup', 'Pea Soup', 'Heals slowly and stops knockback for 5 minutes.', type='food')
make('cook', 'pea_soup', 'marrowfat_peas*2', 'marrow_fat*1', 'rosemary*1', 'fd:onion*1')
item('giant_stew', "Giant's Stew", 'For dinner. From the field and the pond.', new=True)
make('cook', 'giant_stew', 'pea_soup*2', 'rib_fish*2', 'fd:tomato*2')
item('pea_flour', 'Pea Flour', 'For the crust of the Giant Pie.', new=True)
make('crush', 'pea_flour*2', 'marrowfat_peas')
item('pumpkin_mash', 'Pumpkin Mash', 'For the Giant Pie filling.', new=True)
make('crush', 'pumpkin_mash*3', 'giant_pumpkin')
item('medlar_jam', 'Medlar Jam', 'Gives a few extra hearts. Also for the Giant Pie.', type='food')
make('cook', 'medlar_jam', 'medlars*3', 'skull_honey*1')
item('raw_giant_pie', 'Unbaked Giant Pie', 'Bake it in a furnace.', new=True)
make('mix', 'raw_giant_pie', 'pumpkin_mash*3', 'pea_flour*2', 'medlar_jam*1')
item('giant_pie', 'Giant Pie', 'For dinner. From the field, the orchard and the bees.', new=True)
make('smelt', 'giant_pie', 'raw_giant_pie')
item('giants_dinner', "Giant's Dinner", "Summons the Bone Giant when placed at the Giant's Hand.", type='summon', new=True)
craft('giants_dinner', 'FSP/ L ', F='giant_fork', S='giant_stew', P='giant_pie', L='giant_plate')

# --- our piece of the Sky Portal ---
item('gate_stone', 'Rib Stone', 'Four of them go into the Sky Portal.', type='block', new=True)
craft('gate_stone*4', ' B /BSB/ B ', B='long_bone', S='bone_steel')
item('gate_seal', 'Bone Seal', 'Goes into the Sky Portal. It shows that you finished this world.', type='key', new=True)
craft('gate_seal', 'CSS/  T', C='wishbone', S='bone_steel', T='milk_tooth')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:storm_glider', 'Storm Glider', 'Flies farther and faster. Flaps 3 times. Warm air lifts twice as high.', type='gear', new=True)
craft('worldkeepers:storm_glider', 'CCC/MGM/ X ', G='worldkeepers:silk_glider', C='cord_fibre', M='giantiron_ingot', X='skull_honey', note='You can also make it on the Moon or on the Battlefield')

# --- the people ---
person('vetch', 'Vetch', 'the gardener', 'The Village Gardens, right where you arrive', was='Vetch Amery')
person('quin', 'Quin', 'the builder and smith', 'The forge in the middle of Rib Village', was='Quince Tarrow')
person('barney', 'Barney', 'the farmer', 'The barn beside the Village Gardens', was='Barley Tunn')
person('teasel', 'Teasel', 'the young cook', 'The kitchen of Rib Village', was='Teasel Orrin')
person('tansy', 'Tansy', 'the glassmaker', 'The shop with the yellow windows in Rib Village', was='Tansy Moll')

quest('welcome', 'The Village in the Ribs', 'vetch', "Welcome! Yes, we live in bones. Draw a map first or you'll get lost.",
      [('Break a Giant Bone with your pickaxe.', 'long_bone'), ("Craft and use the Map of the Giant's Bones.", 'world_map')], 45, 'Paper and a bed in Rib Village')
quest('iron', "The Giant's Pockets", 'quin', "Bone alone makes a poor blade. But the giant's coat is full of hooks, and the hills have good metal!",
      [("Find Giant Fishhooks in the Giant's Coat and press them straight.", 'giant_hook hook_blade'), ('Get Giant Iron from the hills and Vine String from Bindweeds.', 'giantiron_ingot cord_fibre'), ('Craft a Bone Weapon, full Bone Armor and Giant Iron Tool Upgrade.', 'weapon1 armor1 tools1')], 75)
quest('wheels', 'Two Big Wheels', 'quin', 'Giant bones break the teeth on my Millstone. We need two big wheels.',
      [('Craft two Crushing Wheels in Mechanical Crafters.', 'create:crushing_wheel'), ('Crush Giant Bones into Giant Bone Meal. Make Bone Steel with it.', 'giant_meal bone_steel')], 80, '1 Wheel Iron to start with')
quest('boars', 'The Boar Farm', 'barney', 'Boars took my pumpkin farm, and their queen is huge! Get my seeds back and keep some.',
      [('Beat the Boar Queen in the Boar Farm.', 'beat:boar_farm'), ('Loot Giant Pumpkin Seeds and Old Spades in the Boar Farm.', 'giants_seed worn_spade')], 115, '1 skill point', points=1)
quest('soil', 'The Best Soil There Is', 'vetch', 'Good seeds! But our soil is worn out. Mix my Rich Soil with Giant Bone Meal to grow them.',
      [('Make Bone Soil from Rich Soil and Giant Bone Meal.', 'bone_soil'), ('Grow Giant Peas and a Giant Pumpkin on Bone Soil.', 'marrowfat_peas giant_pumpkin')], 75, 'Four Rich Soil, before you start')
quest('better', 'Armor from the Garden', 'quin', 'Spades for the weapon, seeds and pumpkin peel for the armor. Yes, peel! We also need amber.',
      [('Mine Bone Amber in the Rib Hills.', 'bone_amber'), ('Upgrade your weapon and armor to level 3.', 'weapon2 weapon3 armor2 armor3'), ('Add the Tusk Tool Upgrade to your tools.', 'tools2')], 85)
quest('skull', 'Plant a Bridge', 'vetch', "No one's ever crossed the gap to the Giant's Skull. With a tusk and bone meal you can grow a bridge!",
      [('Craft the Bone Grower.', 'bone_grower'), ("Beat the Grub Queen in the Giant's Skull.", 'beat:skull'), ('Take Giant Teeth from the chests there.', 'milk_tooth')], 125, '1 skill point', points=1)
quest('pit', 'Don\'t Breathe', 'tansy', 'The Compost Pit is full of bad air. Make a mask from amber glass and rosemary.',
      [('Make Amber Glass and craft the Herb Mask.', 'amber_glass herb_mask'), ('Beat the Giant Beetle in the Compost Pit.', 'beat:compost_pit'), ('Take Warm Moss from the chests there.', 'grave_moss')], 130, '1 skill point', points=1)
quest('maxed', 'Tooth, Tusk and Shell', 'quin', 'Teeth and a tusk for the weapon, moss and beetle shell for the armor. My best work yet!',
      [('Upgrade your weapon and armor to level 5.', 'weapon4 weapon5 armor4 armor5'), ('Add the Giant Tooth Tool Upgrade to your tools.', 'tools3')], 100)
quest('dinner', 'Dinner for a Giant', 'teasel', "Every autumn the Bone Giant eats our harvest. Let's cook him dinner! My pies are great.",
      [('Make the Giant Plate and the Giant Fork.', 'giant_plate giant_fork'), ("Cook the Giant's Stew and bake the Giant Pie.", 'giant_stew giant_pie'), ("Craft the Giant's Dinner from all four.", 'giants_dinner')], 110)
quest('giant', 'Dinner Is Ready', 'vetch', 'Serve the dinner and the Bone Giant will come. When he makes copies, hit the one with the dark ring!',
      [("Put the Giant's Dinner on the table at the Giant's Hand. Beat the Bone Giant.", 'beat:giants_hand')], 200, '1 skill point and 4 Bone Cores', points=1)
quest('portal', 'A Piece of the Sky Portal', 'quin', 'You did it! The harvest is ours! Now make our part of the Sky Portal.',
      [('Make four Rib Stones and the Bone Seal.', 'gate_stone gate_seal'), ('At the Workshop, open the next world. With all 3 pieces, build the Sky Portal.', '')], 85, '1 of 3 pieces of the Sky Portal')

quest('trial', 'Skills Only', 'barney', "Anyone can wave a weapon around. Show those boars what you've really learned.",
      [('Kill 8 mobs in the Autumn Orchard using only skills.', '')], 55, '1 skill point', kind='class', points=1)
quest('soup', 'Soup and Fish for Nine', 'teasel', 'Nine hungry kids want soup and fried fish. Can you help?',
      [('Catch a Ribfish in the Footprint Pond.', 'rib_fish'), ('Make Pea Soup.', 'pea_soup')], 50, '3 Pea Soup', kind='side')
quest('jam', 'Bees in a Skull', 'barney', "I need honey for my Medlar Jam, but the bees love it too. And I can't run fast.",
      [('Get Skull Honey from Skull Bees in the Autumn Orchard.', 'skull_honey'), ('Cook Medlar Jam.', 'medlar_jam')], 50, 'A beehive with bees for your own garden', kind='side')
quest('water', 'No Rain', 'vetch', "It hasn't rained in weeks. Grab a Watering Can and help! I'll give you a garden bed.",
      [('Water all beds in the Village Gardens.', '')], 50, 'A garden bed with Bone Soil, and tomato, onion and cabbage seeds', kind='side')
quest('robin', 'The Nosy Robin', 'tansy', "My robin chirps at hidden chests, but I'm stuck in the shop. Make a Robin Pin and take him along!",
      [('Craft the Robin Pin and wear it.', 'robin_pin'), ('Find three hidden chests in the Rib Hills.', '')], 50, 'Bone Amber and Giant Iron in the chests', kind='side')

tip("The arm at the Giant's Hand is visible from anywhere.")
tip("A picture of the Bone Grower hangs at the gap before the Giant's Skull.")
tip('Yellow smoke marks the Compost Pit. A picture of the Herb Mask hangs there.')
tip("The table at the Giant's Hand shows a faint outline of the Giant's Dinner.")
