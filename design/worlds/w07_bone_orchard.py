from plan import *
world('bone_orchard', 7, 5, "The Giant's Bones", was='The Bone Orchard',
      look='Autumn gardens and orchards on the skeletons of giants.',
      problem='A giant made of bones wakes up every autumn and eats the whole harvest.',
      boss='The Bone Giant', guide='Vetch, the gardener')

# --- places, from outside to inside ---
place('village', 'Rib Village', 'town', 0, [], 'Safe. Houses between giant ribs. You can use the forge, kitchen and garden beds.', was='Overwinter')
place('gardens', 'The Village Gardens', 'small', 1, ['marrow_grub'], 'Rosemary, onions and a few peas grow here. Tomatoes climb up ropes.', was='The Nursery')
place('orchard', 'The Autumn Orchard', 'small', 1, ['root_boar', 'bindweed', 'skull_bees'], 'Fruit trees between giant ribs. Bees live in the old skulls.', was='The Standing Rows')
place('footprint_pond', 'The Footprint Pond', 'small', 1, ['echo_heron'], 'A pond in the footprint of a giant. Ribfish live here.', was='The ponds on The Furrow')
place('giants_coat', "The Giant's Coat", 'small', 1, ['mite', 'pickbone'], "A giant's coat covers a hill like a tent. Climb its buttons and search six pockets full of huge coins, combs and fishhooks.")
place('rib_hills', 'The Rib Hills', 'small', 2, ['wrong_bone', 'ribwalker'], 'The biggest ribs of all. Bone Amber glows yellow inside them.', was='The Shoulder')
place('boar_farm', 'The Boar Farm', 'dungeon', 1, ['root_boar', 'pickbone'], 'An old pumpkin farm with high bone walls. Boars live in the barns. Giant Pumpkin Seeds and Old Spades are in the chests.', boss='The Boar Queen', trick='She runs straight at you. Stand in front of a wall, step aside, and hit her while she is stuck.', was='Old Sow in The Planted Field')
place('skull', "The Giant's Skull", 'dungeon', 3, ['marrow_grub', 'skullet', 'snapjaw'], 'Tunnels in a giant\'s head. Use a bone bridge to cross the deep gap out front.', need='bone_grower', boss='The Grub Queen', trick='Green circles show where you are safe. Run into one before the jaw closes.', was='The Toothache in The Split')
place('compost_pit', 'The Compost Pit', 'dungeon', 3, ['puffcap', 'mite', 'marrow_grub'], 'A deep, warm pit full of bad air. The chests hold Warm Moss, Giant Iron and Bone Amber.', need='herb_mask', boss='The Giant Beetle', trick='Get out of the dark circles before the ground sinks. When it drums, run to the middle.', was='The Sexton in The Heap Pit')
place('giants_hand', "The Giant's Hand", 'boss', 5, ['skull_choir'], 'A bone arm as high as a mountain. A giant stone table stands at its foot. That is the altar.', need='giants_dinner', boss='The Bone Giant', trick='He runs down the dusty lanes. Stand to the side. When he makes copies, look for the dark ring to spot the real one.', was='The Anniversary')

# --- what you gather ---
raw('raw_giantiron', 'Raw Giant Iron', 'ore', 'Mine it in any hill. The stones are rust red.')
raw('long_bone', 'Giant Bone', 'ore', 'Break the huge bones around you with a pickaxe.')
raw('giant_hook', 'Giant Fishhook', 'scavenge', "Search the Giant's Coat. Each of the six pockets holds 1. You need 5.", where='giants_coat', new=True)
raw('bone_amber', 'Bone Amber', 'ore', 'Yellow stones inside the ribs of the Rib Hills. They glow.', where='rib_hills', need='tools1', new=True)
raw('rosemary', 'Rosemary', 'plant', 'A purple herb. Pick it in the Village Gardens.', where='gardens')
raw('medlars', 'Medlars', 'plant', 'Brown autumn fruit. Pick them from the trees in the Autumn Orchard.', where='orchard')
raw('marrowfat_peas', 'Giant Peas', 'crop', 'Find a few in the Village Gardens. Plant them in Bone Soil. They won\'t grow in regular soil.', need='bone_soil')
raw('giants_seed', 'Giant Pumpkin Seeds', 'loot', 'In the chests of the Boar Farm. Every Giant Pumpkin gives new ones.', where='boar_farm')
raw('worn_spade', 'Old Spade', 'loot', 'In the chests of the Boar Farm. Very old and very hard iron.', where='boar_farm')
raw('giant_pumpkin', 'Giant Pumpkin', 'crop', 'Plant Giant Pumpkin Seeds in Bone Soil. Pumpkins grow three blocks wide and give more seeds.', need='giants_seed bone_soil', new=True)
raw('cord_fibre', 'Vine String', 'drop', 'From Bindweeds, the walking vines in the Autumn Orchard.', where='orchard')
raw('skull_honey', 'Skull Honey', 'drop', 'From Skull Bees in the Autumn Orchard. They sting only when you hit them.', where='orchard')
raw('rib_fish', 'Ribfish', 'fish', 'Fish in the Footprint Pond. Any rod will do.', where='footprint_pond')
raw('queen_tusk', "Boar Queen's Tusk", 'miniboss', 'The Boar Queen drops 8, twice what you need.', where='boar_farm', new=True)
raw('milk_tooth', 'Giant Tooth', 'loot', "In the chests of the Giant's Skull.", where='skull')
raw('queen_silk', 'Grub Silk', 'miniboss', 'The Grub Queen drops 4, twice what you need.', where='skull', new=True)
raw('grave_moss', 'Warm Moss', 'loot', 'In the chests of the Compost Pit. It keeps growing, even on armor.', where='compost_pit')
raw('beetle_shell', 'Beetle Shell', 'miniboss', 'The Giant Beetle drops 6 pieces, twice what you need.', where='compost_pit', new=True)
raw('wishbone', 'Bone Core', 'boss', 'The Bone Giant drops 4. Keep one. You\'ll need it at the very end. Cook for him again if you need more.', where='giants_hand')

# --- first steps ---
item('world_map', "Map of the Giant's Bones", 'Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every dungeon, the boss and the portal.', type='gear', new=True)
craft('world_map', 'PPP/PBP/PPP', P='mc:paper', B='long_bone')
item('giantiron_ingot', 'Giant Iron', 'The metal of this world. For gear, machines and Bone Steel.')
make('blast', 'giantiron_ingot', 'raw_giantiron')

# --- the Crushing Wheels ---
machine('crush', 'create:crushing_wheel', 'Throw things in from above, they fall out below. Two wheels crush harder materials and yield more than the Millstone.')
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
item('bone_soil', 'Bone Soil', 'Giant Peas and Giant Pumpkins grow only here. All other crops grow twice as fast.', type='block', new=True)
make('mix', 'bone_soil*4', 'fd:rich_soil*4', 'giant_meal*2')

# --- the set of this world, level 1 ---
gearset('Bone', weapon='Every fourth hit cracks armor, shells and bones. A cracked enemy takes more damage for five seconds.',
        armor='Stand still for two seconds and you grow roots: you take less damage, and your next hit is stronger.',
        home='Made for shells, bones and vines: your hits crack boars, beetles and bone monsters, and no vine or jaw can hold you.', was="Ossuary and Gravedigger's Set",
        explore='You climb bones and vines like ladders, bad air hurts you only half as much, and your tools show buried chests.')
item('hook_blade', 'Hook Blade', 'A Giant Fishhook straightened in the Mechanical Press. For the Bone Weapon, levels 1 and 2.', new=True)
make('press', 'hook_blade', 'giant_hook')
item('set_weapon', 'Bone Weapon', 'Your class weapon made from giant fishhooks and bone: sword, bow, staff, daggers, hammer or catalyst.', type='gear', new=True)
craft('set_weapon', ' H /VHI/ B ', H='hook_blade', V='cord_fibre', I='giantiron_ingot', B='long_bone', note='This is the sword. Every other weapon of the set has its own recipe.')
item('set_helmet', 'Bone Helmet', 'Part of the Bone Set.', type='gear', new=True)
craft('set_helmet', 'BIB/ V ', B='long_bone', I='giantiron_ingot', V='cord_fibre')
item('set_chest', 'Bone Chestplate', 'Part of the Bone Set.', type='gear', new=True)
craft('set_chest', 'B B/VIV/BIB', B='long_bone', I='giantiron_ingot', V='cord_fibre')
item('set_legs', 'Bone Leggings', 'Part of the Bone Set.', type='gear', new=True)
craft('set_legs', 'IBI/V V', B='long_bone', I='giantiron_ingot', V='cord_fibre')
item('set_boots', 'Bone Boots', 'Part of the Bone Set.', type='gear', new=True)
craft('set_boots', 'B B/I I', B='long_bone', I='giantiron_ingot')
item('tools_kit_1', 'Giant Iron Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool. Any will do, stone is enough.', new=True)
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
upgrade('weapon', 3, 'weapon_up_3', 'Your special attack copies the last monster you beat: run, jump, bite, spit or grab.')
# The armor goes the way of the gardener: it grows from vines, seeds, pumpkins, herbs and moss.
item('armor_up_2', 'Bone Armor Level 2', 'Use it at a forge, one for each piece of Bone Armor.', new=True)
craft('armor_up_2', ' V /GBG/V V', V='cord_fibre', G='giants_seed', B='long_bone')
upgrade('armor', 2, 'armor_up_2', 'You climb bones and vines as if they were ladders.')
item('pumpkin_peel', 'Giant Pumpkin Peel', 'As hard as wood. For the Bone Armor.', new=True)
make('saw', 'pumpkin_peel*4', 'giant_pumpkin', note='Too big for a knife')
item('dried_rosemary', 'Dried Rosemary', 'Dry Rosemary in a Smoker. It keeps bad air away. For the Bone Armor and the Herb Mask.', new=True)
make('smoke', 'dried_rosemary', 'rosemary')
item('armor_up_3', 'Bone Armor Level 3', 'Use it at a forge, one for each piece of Bone Armor.', new=True)
craft('armor_up_3', 'PGP/GRG/ P ', P='pumpkin_peel', G='giants_seed', R='dried_rosemary')
upgrade('armor', 3, 'armor_up_3', 'Spores and poison hurt you only half as much.')
item('tools_kit_2', 'Tusk Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_2', 'STS/ A ', S='bone_steel', T='queen_tusk', A='bone_amber')
upgrade('tools', 2, 'tools_kit_2', 'Your shovel digs three by three blocks at once.')

# --- over the gap into the skull ---
item('bone_grower', 'Bone Grower', 'Click a gap to grow a bone bridge. Crouch and click for a bone wall. Both last one minute.', type='gear', new=True)
craft('bone_grower', 'MAM/VTV/ S ', M='giant_meal', A='bone_amber', V='cord_fibre', T='queen_tusk', S='bone_steel', note='Does what rib_seed does today, but is never used up')

# --- through the bad air into the pit ---
item('herb_mask', 'Herb Mask', 'Wear it to breathe in the Compost Pit. A picture of it hangs at the entrance.', type='key', new=True)
craft('herb_mask', 'DDD/GSG/ C ', D='dried_rosemary', G='amber_glass', S='queen_silk', C='sleeping_kingdom:dreamweave')

# --- levels 4 and 5: the skull is for the weapon, the pit for the armor. All maxed out before the final boss ---
item('weapon_up_4', 'Bone Weapon Level 4', 'Use it at a forge with your Bone Weapon.', new=True)
craft('weapon_up_4', 'ATA/S S/ATA', A='bone_amber', T='milk_tooth', S='bone_steel')
upgrade('weapon', 4, 'weapon_up_4', 'Every fourth hit also bites, dealing damage for three more seconds.')
item('weapon_up_5', 'Bone Weapon Level 5', 'Use it at a forge with your Bone Weapon. This is the last level.', new=True)
craft('weapon_up_5', 'ATA/TQT/ASA', A='bone_amber', T='milk_tooth', Q='queen_tusk', S='bone_steel')
upgrade('weapon', 5, 'weapon_up_5', 'A strong hit makes bone spikes shoot out of the ground. They crack every enemy around you.')
item('armor_up_4', 'Bone Armor Level 4', 'Use it at a forge, one for each piece of Bone Armor.', new=True)
craft('armor_up_4', 'PMP/MRM/P P', P='pumpkin_peel', M='grave_moss', R='dried_rosemary')
upgrade('armor', 4, 'armor_up_4', 'Moss grows on your back. Attacks from behind hurt you only half as much.')
item('armor_up_5', 'Bone Armor Level 5', 'Use it at a forge, one for each piece of Bone Armor. This is the last level.', new=True)
craft('armor_up_5', 'PHP/MHM/MPM', P='pumpkin_peel', H='beetle_shell', M='grave_moss')
upgrade('armor', 5, 'armor_up_5', 'Once a minute your beetle shell stops one hit for you.')
item('tools_kit_3', 'Giant Tooth Tool Upgrade', 'Use it at a forge with a pickaxe, axe, shovel or hoe. One for each tool.', new=True)
craft('tools_kit_3', 'TKT/ S ', T='milk_tooth', K='queen_silk', S='bone_steel')
upgrade('tools', 3, 'tools_kit_3', 'Buried chests near you glow through the ground.')

# --- the dinner that calls the boss: plate, fork, stew, pie ---
item('giant_plate', 'Giant Plate', 'For dinner. From the Giant Beetle and from mining.', new=True)
craft('giant_plate', 'GSG/EHE', G='amber_glass', S='bone_steel', E='buried_sun:embersteel', H='beetle_shell')
item('giant_fork', 'Giant Fork', 'For dinner. From the skull, the Boar Queen and hunting.', new=True)
craft('giant_fork', 'T T/ Q / V ', T='milk_tooth', Q='queen_tusk', V='cord_fibre')
item('marrow_fat', 'Marrow', 'The soft inside of a Giant Bone. It makes soup thick. Marrow Grubs drop it too.')
make('cook', 'marrow_fat*2', 'long_bone')
item('pea_soup', 'Pea Soup', 'Eat it before the boss fight: you heal slowly for five minutes and nothing knocks you back.', type='food')
make('cook', 'pea_soup', 'marrowfat_peas*2', 'marrow_fat*1', 'rosemary*1', 'fd:onion*1')
item('giant_stew', "Giant's Stew", 'For dinner. From the field and the pond.', new=True)
make('cook', 'giant_stew', 'pea_soup*2', 'rib_fish*2', 'fd:tomato*2')
item('pea_flour', 'Pea Flour', 'For the crust of the Giant Pie.', new=True)
make('crush', 'pea_flour*2', 'marrowfat_peas')
item('pumpkin_mash', 'Pumpkin Mash', 'For the Giant Pie filling.', new=True)
make('crush', 'pumpkin_mash*3', 'giant_pumpkin')
item('medlar_jam', 'Medlar Jam', 'Sweet. Eat it for some extra hearts, or put it into the Giant Pie.', type='food')
make('cook', 'medlar_jam', 'medlars*3', 'skull_honey*1')
item('raw_giant_pie', 'Unbaked Giant Pie', 'Bake it in a furnace.', new=True)
make('mix', 'raw_giant_pie', 'pumpkin_mash*3', 'pea_flour*2', 'medlar_jam*1')
item('giant_pie', 'Giant Pie', 'For dinner. From the field, the orchard and the bees.', new=True)
make('smelt', 'giant_pie', 'raw_giant_pie')
item('giants_dinner', "Giant's Dinner", "Put it on the stone table at the Giant's Hand. The Bone Giant comes to eat it.", type='summon', new=True)
craft('giants_dinner', 'FSP/ L ', F='giant_fork', S='giant_stew', P='giant_pie', L='giant_plate')

# --- our piece of the Sky Portal ---
item('gate_stone', 'Rib Stone', 'Four of them go into the Sky Portal.', type='block', new=True)
craft('gate_stone*4', ' B /BSB/ B ', B='long_bone', S='bone_steel')
item('gate_seal', 'Bone Seal', 'Goes into the Sky Portal. It shows that you finished this world.', type='key', new=True)
craft('gate_seal', 'CSS/  T', C='wishbone', S='bone_steel', T='milk_tooth')

# --- a better glider, the same one in all three worlds of this group, see travel.py ---
item('worldkeepers:storm_glider', 'Storm Glider', 'Flies even farther and faster. You can flap three times, and warm air throws you twice as high.', type='gear', new=True)
craft('worldkeepers:storm_glider', 'CCC/MGM/ X ', G='worldkeepers:silk_glider', C='cord_fibre', M='giantiron_ingot', X='skull_honey', note='You can also make it on the Moon or on the Battlefield')

# --- the people ---
person('vetch', 'Vetch', 'the gardener', 'The Village Gardens, right where you arrive', was='Vetch Amery')
person('quin', 'Quin', 'the builder and smith', 'The forge in the middle of Rib Village', was='Quince Tarrow')
person('barney', 'Barney', 'the farmer', 'The barn beside the Village Gardens', was='Barley Tunn')
person('teasel', 'Teasel', 'the young cook', 'The kitchen of Rib Village', was='Teasel Orrin')
person('tansy', 'Tansy', 'the glassmaker', 'The shop with the yellow windows in Rib Village', was='Tansy Moll')

quest('welcome', 'The Village in the Ribs', 'vetch', 'Welcome! Yes, we live in bones. They\'re dry, warm and free. Draw yourself a map first or you\'ll get lost among all these ribs.',
      [('Break a Giant Bone with your pickaxe.', 'long_bone'), ("Craft the Map of the Giant's Bones and right-click it.", 'world_map')], 45, 'Paper for the map, and a bed in Rib Village')
quest('iron', "The Giant's Pockets", 'quin', 'Bone alone makes a poor blade. But the giant loved fishing and his coat is full of hooks! You can get good metal from the red stones in the hills.',
      [("Search the Giant's Coat for Giant Fishhooks and press them straight.", 'giant_hook hook_blade'), ('Get Giant Iron from the red stones, and Vine String from the Bindweeds in the orchard.', 'giantiron_ingot cord_fibre'), ('Craft the Bone Weapon, the full Bone Armor set and the Giant Iron Tool Upgrade.', 'weapon1 armor1 tools1')], 75)
quest('wheels', 'Two Big Wheels', 'quin', 'Giant bones break the teeth on my Millstone. Two big wheels might work. I\'ve got the drawing. You\'ve got the muscles.',
      [('Craft two Crushing Wheels in Mechanical Crafters.', 'create:crushing_wheel'), ('Grind Giant Bones to Giant Bone Meal and make Bone Steel with it.', 'giant_meal bone_steel')], 80, 'One Wheel Iron for the wheels, before you start')
quest('boars', 'The Boar Farm', 'barney', 'That was my pumpkin farm! Then the boars came, and their queen is as big as my barn. Get my seeds back and you can keep some.',
      [('Beat the Boar Queen in the Boar Farm.', 'beat:boar_farm'), ('Take Giant Pumpkin Seeds and Old Spades from the chests there.', 'giants_seed worn_spade')], 115, '1 skill point for your first time in this dungeon', points=1)
quest('soil', 'The Best Soil There Is', 'vetch', 'Good seeds, but our soil is worn out. Compost makes it rich. Add Giant Bone Meal and you can grow a pumpkin bigger than a cow.',
      [('Make Bone Soil from Rich Soil and Giant Bone Meal.', 'bone_soil'), ('Grow Giant Peas and a Giant Pumpkin on it.', 'marrowfat_peas giant_pumpkin')], 75, 'Four Rich Soil, before you start')
quest('better', 'Armor from the Garden', 'quin', 'Spades for the weapon, seeds and pumpkin peel for the armor. Yes, peel! Good armor grows here like a cabbage. We also need amber from the Rib Hills.',
      [('Mine Bone Amber in the Rib Hills.', 'bone_amber'), ('Upgrade your weapon and armor to level 3 at the forge.', 'weapon2 weapon3 armor2 armor3'), ('Put the Tusk Tool Upgrade on your tools at the forge.', 'tools2')], 85)
quest('skull', 'Plant a Bridge', 'vetch', "Nobody's ever crossed the gap to the Giant's Skull. So plant a bridge! Yes, plant it. With a tusk and some bone meal, it grows by itself.",
      [('Craft the Bone Grower.', 'bone_grower'), ("Beat the Grub Queen in the Giant's Skull.", 'beat:skull'), ('Take Giant Teeth from the chests there.', 'milk_tooth')], 125, '1 skill point for your first time in this dungeon', points=1)
quest('pit', 'Don\'t Breathe', 'tansy', 'The air in the Compost Pit is so bad that even flies turn around. My glass keeps it out of your eyes, and rosemary keeps it out of your nose.',
      [('Make Amber Glass and craft the Herb Mask.', 'amber_glass herb_mask'), ('Beat the Giant Beetle in the Compost Pit.', 'beat:compost_pit'), ('Take Warm Moss from the chests there.', 'grave_moss')], 130, '1 skill point for your first time in this dungeon', points=1)
quest('maxed', 'Tooth, Tusk and Shell', 'quin', 'Teeth and a tusk for the weapon, moss and beetle shell for the armor. This\'ll be my best work yet! Then there\'s just the giant.',
      [('Upgrade your weapon and armor to level 5 at the forge. That\'s the last one.', 'weapon4 weapon5 armor4 armor5'), ('Put the Giant Tooth Tool Upgrade on your tools at the forge.', 'tools3')], 100)
quest('dinner', 'Dinner for a Giant', 'teasel', 'Every autumn the Bone Giant eats our harvest. Let\'s cook him dinner. You wait by the table. I\'m only eleven, but my pies are great.',
      [('Make the Giant Plate and the Giant Fork.', 'giant_plate giant_fork'), ("Cook the Giant's Stew and bake the Giant Pie.", 'giant_stew giant_pie'), ("Craft the Giant's Dinner from all four.", 'giants_dinner')], 110)
quest('giant', 'Dinner Is Ready', 'vetch', 'He can smell it already. Eat some Pea Soup before you go. And when he makes copies, hit the one with the dark ring. Save our harvest!',
      [("Put the Giant's Dinner on the table at the Giant's Hand.", 'beat:giants_hand')], 200, '1 skill point and 4 Bone Cores', points=1)
quest('portal', 'A Piece of the Sky Portal', 'quin', 'You did it! The harvest is ours! Four Rib Stones and a seal. That\'s our part of the Sky Portal. I polished them twice.',
      [('Make four Rib Stones and the Bone Seal.', 'gate_stone gate_seal'), ('Go back to the Workshop. Take the next key, or build the Sky Portal.', '')], 85, 'One of the three pieces of the Sky Portal')

quest('trial', 'Skills Only', 'barney', 'Everybody can wave a weapon around. Boars only laugh at that. Show them what you have really learned.',
      [('Beat eight enemies in the Autumn Orchard with your skills only.', '')], 55, '1 skill point', kind='class', points=1)
quest('soup', 'Soup and Fish for Nine', 'teasel', 'I cook for nine hungry kids, and I\'m one of them. Today we want soup and a fish to fry. Can you help?',
      [('Catch a Ribfish in the Footprint Pond.', 'rib_fish'), ('Make Pea Soup.', 'pea_soup')], 50, 'Three more bowls of Pea Soup, for the fight with the Bone Giant', kind='side')
quest('jam', 'Bees in a Skull', 'barney', 'I love Medlar Jam. The bees love their honey. One of us has to lose, and I can\'t run fast. You look like a runner.',
      [('Get Skull Honey from the Skull Bees in the Autumn Orchard.', 'skull_honey'), ('Cook Medlar Jam.', 'medlar_jam')], 50, 'A beehive with bees for your own garden', kind='side')
quest('water', 'No Rain', 'vetch', 'It hasn\'t rained in weeks. My back hurts from carrying buckets. Is that a Watering Can? Help me and I\'ll give you a garden bed.',
      [('Water all beds in the Village Gardens.', '')], 50, 'Your own garden bed with Bone Soil, and tomato, onion and cabbage seeds', kind='side')
quest('robin', 'The Nosy Robin', 'tansy', 'My robin chirps at every hidden chest, but I can\'t follow him while I run the shop. Take him for a walk, please.',
      [('Craft the Robin Pin and wear it.', 'robin_pin'), ('Find three hidden chests in the Rib Hills.', '')], 50, 'Bone Amber and Giant Iron in the chests', kind='side')

tip("The arm at the Giant's Hand is so tall you can see it from anywhere.")
tip("Two bone posts glow at the gap before the Giant's Skull. A picture of the Bone Grower hangs between them.")
tip('Yellow smoke hangs over the Compost Pit. A picture of the Herb Mask hangs at the entrance.')
tip("Until you bring the Giant's Dinner, a faint outline of it appears on the stone table.")
