"""rare.py   the 84 special weapons of the game (mods/rare.json), beside the sets, and the one way to get each of them. No levels: based on the level 1 set of their world. What counts is the gimmick. check.py reads it, page.py shows it.

Ways: boss (first win over the boss or miniboss of that place), chest (the good chest of that place), craft (a recipe), quest (reward of that quest), trade (a person wants things for it).
Never by luck: what is written here happens the first time, for every player once. Every boss and miniboss has exactly one."""
import json
from pathlib import Path
import plan
OLD = json.loads((Path(__file__).resolve().parent / 'mods/rare.json').read_text())  # id: [name, kind, text] as they are in the game today

# world: [(id in the game, plain name, what it does, way, where, more)]. more for craft: (rows, letters), for trade: (things, what the person says)
RARE = dict(
    firstmark=[
        ('right_of_way', 'The Road Hammer', 'Each swing briefly speeds you up. Skill: roll out a road and race along it, knocking mobs aside.', 'boss', 'giants_rest'),
        ('exact_change', 'The Throwing Marks', 'Throws Copper Marks. Kills sometimes give you a mark. Skill: throw 12 marks that seek out mobs.', 'boss', 'fort'),
        ('landlords_keys', 'The Giant Key Ring', 'Skill: pull mobs to where you aim, then damage, launch and stun them.', 'boss', 'cellar'),
        ('wrong_turn', 'The Signpost Sword', 'Every 3rd swing hits all around you. Skill: damage and stun mobs in front of you, and throw them far.', 'chest', 'watchtower'),
        ('events:tenth_sack', 'The Turnip Sack', 'Every 3rd hit makes turnips pop out of the mob. Skill: make it rain turnips where you look.', 'chest', 'barley_farm'),
        ('last_call', 'The Coach Flail', 'Skill: call a coach that runs over every mob in its path.', 'craft', '', (' SG/ TS/HT ', dict(S='firstmark_steel', G='old_gears', T='twine', H='waxed_hide'))),
        ('good_ladle', 'The Soup Ladle', 'Every 3rd shot stuns mobs. Skill: pour stew around you that burns mobs but heals and feeds you and friends.', 'quest', 'pie'),
        ('the_goose', 'The Goose Crossbow', 'Every 4th bolt explodes. Skill: a loud honk that damages, stuns and knocks back mobs in front of you.', 'quest', 'birds'),
        ('red_pencil', 'The Red Pencil', 'Heavy hits mark mobs. Marked mobs take more damage. Skill: a red cross damages, stuns and marks mobs on it.', 'trade', 'tolly', ([('black_feather', 3), ('tallow', 2)], 'Feathers and wax! Now I can draw again. Take my big red pencil.')),
    ],
    museum=[
        ('do_not_touch', 'The Museum Rope', "Skill: rope off an area for 5 seconds. Mobs inside can't leave and take damage if they try.", 'boss', 'closed_wing'),
        ('later_than_it_was', 'The Clock Hammer', 'Skill: after 4 seconds, you return to where you used it, with the health you had then. Damages mobs there.', 'boss', 'stores'),
        ('night_shift:last_torch', "The Watchman's Torch", 'Burns and blinds mobs in front of you. Skill: a strong beam that damages and stops mobs.', 'boss', 'lighthouse'),
        ('one_valley', 'The Snow Globe', 'Skill: shrink small mobs in front of you. After 3 seconds, they fall from the sky where you aim.', 'boss', 'gallery_88'),
        ('left_umbrella', 'The Big Umbrella', 'You take less damage from projectiles. Skill: damage mobs, push them away and fly up, then float down slowly.', 'chest', 'ferry'),
        ('second_helping', 'The Little Black Sun', 'Skill: create a small black sun that pulls in and damages mobs. After 4 seconds, it bursts for heavy damage.', 'craft', '', (' A /RSR/ A ', dict(A='sea_amber', R='red_quill', S='clock_spring'))),
        ('one_more_cup', 'The Flying Teapot', 'Skill: throw a teapot. For 6 seconds, the spilled tea damages and greatly slows mobs, and heals you and friends.', 'quest', 'soup'),
        ('night_shift:night_mop', 'The Wet Mop', 'You run faster. Mobs you hit or run into slip and stop. Skill: ride the mop and sweep mobs along.', 'quest', 'moths'),
    ],
    workshop=[
        ('tagalong', 'The Flying Anvil', 'Every 3rd hit stuns. Skill: jump with the anvil to where you aim. The crash damages and stuns mobs there.', 'boss', 'yard'),
        ('oven_door', 'The Oven Door', 'Block just before a hit to store it. Skill: shoot fire from the oven, stronger with each stored hit.', 'boss', 'kiln'),
        ('winding_keys', 'The Wind-Up Knives', 'Hits speed you up and wind the knives. Skill: spin and cut nearby mobs. Triggers by itself at 20 hits.', 'boss', 'shelf'),
        ('house_brush', 'The Giant Paintbrush', 'Bolts leave paint. Blue slows mobs, red burns them, yellow speeds you up. Skill: all paint explodes at once.', 'boss', 'painting'),
        ('other_down', 'The Upside-Down Spear', '+50% damage when you hit from above. Skill: fall upward for 3 seconds, then land hard.', 'chest', 'toy_dump'),
        ('exactly_one_ruler', 'The Long Ruler', 'Skill: dash up to 16 blocks ahead, cutting mobs in your path.', 'craft', '', ('GP /PLP/ PB', dict(G='graphite', P='pine_board', L='pencil_lead', B='black_steel'))),
        ('night_shift:first_pencil', 'The Giant Pencil', 'Each swing leaves a line in the air. Skill: all lines cut mobs at once.', 'quest', 'pencils'),
        ('glue_stick', 'The Glue Stick', 'Bolts leave glue that slows mobs. Skill: a big glue puddle where you aim holds mobs for 3 seconds.', 'trade', 'hal', ([('glue', 3), ('pine_heartwood', 2)], 'I made this to patch my crane. Try it on a Gluepot!')),
    ],
    buried_sun=[
        ('night_lantern', 'The Night Lantern', 'Skill: a circle of light for 8 seconds. It heals friends, and damages and slows mobs.', 'boss', 'temple'),
        ('last_door', 'The Ice Door', 'Block just before a hit to freeze the attacker. Skill: an icy blast ahead that leaves a wall of cold.', 'boss', 'kings_stair'),
        ('shift_nine_drill', 'The Drill Spear', 'Repeated hits on a big mob that stands still deal more damage. Skill: drill 18 blocks forward through mobs.', 'boss', 'mines'),
        ('night_shift:ring_of_doors', 'The Throwing Keys', "Each key you throw leaves a door. Skill: teleport to the newest door if it's close, and damage mobs there.", 'boss', 'library'),
        ('first_match', 'The Giant Match', 'Skill: light a small sun where you look. It burns nearby mobs for 4 seconds, then explodes.', 'craft', '', (' F /ERE/ E ', dict(F='fire_glass', E='embersteel', R='reading_lamp'))),
        ('kettle', 'The Tea Kettle', 'Every 3rd shell burns mobs where it lands. Skill: 5 hot fountains ahead launch mobs into the air.', 'quest', 'supper'),
        ('forty_throat', 'The Eel Cannon', 'Every 4th shot is an eel. Skill: launch yourself up to 30 blocks where you aim and damage mobs there.', 'trade', 'wim', ([('wick_eel', 2), ('boiler_carp', 2)], "My cannon needs fish to fire. Bring me four good ones and it's yours.")),
        ('icicle_knives', 'The Icicle Knives', '5 hits freeze a mob. Skill: shatter the ice on nearby frozen mobs to damage them.', 'chest', 'winter_garden'),
    ],
    last_migration=[
        ('strike_out', 'The Red Line', 'Skill: draw a red line on the ground. A moment later, it damages mobs standing on it.', 'boss', 'bide'),
        ('follow_me', 'The Goat Bell', 'Each wisp pulls mobs closer. Skill: send out a herd of goats that throws mobs into the air.', 'boss', 'sheepfold'),
        ('fourth_wheel', 'The Cart Wheel', 'Rolls through mobs and comes back. Skill: ride the wheel for 2 seconds and damage mobs in your path.', 'boss', 'quarry'),
        ('back_door', 'The House Door', 'Charged spells push mobs away. Skill: enter one door and come out another farther away. Wind damages mobs in between.', 'boss', 'heel_lake'),
        ('toll_bar', 'The Toll Gate Hammer', 'Every 3rd swing costs 1 Copper Mark and hits twice. Kills refund it. Skill: a toll gate in front of you pushes mobs back for 5 seconds.', 'chest', 'toll_house'),
        ('loose_ends', 'The Thread Knives', 'Hits tie a thread to up to 5 mobs. Skill: jump to each of them for another hit, then return.', 'craft', '', ('S S/HPH', dict(S='shepherd_shears', H='hook_strap', P='coat_patch'))),
        ('one_lamp_too_many', 'The Fishing Lamp', 'Skill: hang up a lamp that pulls mobs in. Then a giant mouth bites them from below.', 'quest', 'stew'),
        ('events:the_last_peg', 'The Tent Hammer', 'Skill: strike where you aim, up to 10 blocks away. Mobs there fly up and land stunned.', 'quest', 'luggage'),
    ],
    sleeping_kingdom=[
        ('lights_out', 'The Dark Bell', 'Skill: put mobs to sleep for 5 seconds. Your first hit on each mob does triple damage while it sleeps.', 'boss', 'kings_house'),
        ('three_four', 'The Dancing Knives', 'Every 3rd stab does double damage. Skill: dance around a mob and stab 3 times. The last stab hits hardest.', 'boss', 'mill'),
        ('four_oclock', 'The Wake-Up Stick', 'Every 3rd stab reaches 11 blocks. Skill: leap over mobs and land on them.', 'boss', 'belfry'),
        ('now_serving', 'The Waiting Numbers', 'Each mob you hit gets a number, up to 9. Skill: hit all numbered mobs, one after another.', 'boss', 'shut_gate'),
        ('champions_pillow', 'The Giant Pillow', 'Hits send mobs flying. Skill: land on mobs and bounce 3 times.', 'chest', 'pine'),
        ('good_silver', 'The Silver Tray', 'Block just before a hit to throw plates back. Skill: ride the tray through mobs.', 'craft', '', (' V /SMS/ S ', dict(V='red_velvet', S='silver_sheet', M='silver_mirror'))),
        ('ruths_umbrella', 'The Rain Umbrella', 'Half damage from arrows and falling objects. Skill: rain heals friends, damages and slows mobs and puts them to sleep.', 'quest', 'milk'),
    ],
    bone_orchard=[
        ('ninety_first', 'The Harvest Scythe', 'Every 6th hit triggers a spin attack. Skill: a big spin attack, stronger with each hit you just landed.', 'boss', 'giants_hand'),
        ('sows_hat', 'The Boar Spear', 'Skill: ride a bone boar through mobs for 2 seconds, then it runs on alone. Sneak to get off early.', 'boss', 'boar_farm'),
        ('bad_teeth', 'The Biting Fists', 'Kills feed you. Skill: snap giant jaws shut where you aim, trapping mobs for 2 seconds.', 'boss', 'skull'),
        ('last_shovel', 'The Big Shovel', "Skill: go underground for 2 seconds. You move fast and can't be hurt. Then burst out and launch mobs.", 'boss', 'compost_pit'),
        ('pointing_finger', 'The Finger Cannon', 'Skill: flick a mob far away. Mobs it lands on take damage too. Hitting a wall hurts most.', 'chest', 'giants_coat'),
        ('passing_bell', "The Giant's Footsteps", 'Every 3rd hit pulls mobs closer. Skill: a giant takes 5 heavy steps in the direction you point.', 'craft', '', (' TG/ CT/C  ', dict(T='milk_tooth', G='giantiron_ingot', C='cord_fibre'))),
        ('growing_pain', 'The Growing Sword', 'Skill: grow twice as tall for 10 seconds, with longer reach and bigger steps. Your landings shake the ground.', 'quest', 'soup'),
        ('rib_bow', 'The Rib Bow', 'Up to 8 arrows stick in mobs. Skill: pull the arrows back, damaging the mobs again.', 'trade', 'barney', ([('long_bone', 3), ('cord_fibre', 2)], 'My rib bow keeps boars out of my pumpkins. Even the arrows come back!')),
    ],
    borrowed_moon=[
        ('good_rod', 'The Weighing Staff', 'Skill: damage nearby mobs and restore some of your health. The less health you have, the harder it hits.', 'boss', 'tall_office'),
        ('weathercock', 'The Rooster Spear', 'Double damage in midair. Skill: crow to launch yourself and nearby mobs, damaging and stunning the mobs.', 'boss', 'farm'),
        ('stapler', 'The Stapler', 'Skill: link up to 5 mobs for 10 seconds. Shooting one hurts the others within 5 blocks. Strongest with 5.', 'boss', 'tunnels'),
        ('anchor_four', 'The Ship Anchor', 'Skill: throw the anchor. It pulls small mobs to you, and you to big ones. Then a wave hits mobs.', 'boss', 'harbour'),
        ('pocket_moon', 'The Pocket Moon', 'Skill: a small moon circles you, dragging mobs along and damaging them. After 4 seconds, it bursts.', 'chest', 'crack'),
        ('last_cut', 'The Square Cutter', 'Skill: cut a square out of the ground ahead. Mobs on it fly up, then crash down for heavy damage.', 'craft', '', ('MMC/MSM/ H ', dict(M='staple_iron', C='chain_link', S='polished_moonstone', H='hawser'))),
        ('night_shift:time_puncher', 'The Time Stamp', 'Hits stamp a mob. At 12 stamps, 12 extra hits strike it by themselves. Skill: hit nearby mobs, harder with each stamp.', 'trade', 'ines', ([('polished_moonstone', 2), ('kite_herring', 2)], "Bring me two shiny stones for my desk and two fish for lunch, and the stamp's yours.")),
    ],
    seventh_expedition=[
        ('governor', 'The Iron Ball Flail', "Skill: iron balls circle you for 5 seconds, damaging mobs. You can't be pushed. Then you strike hard ahead.", 'boss', 'machine_hall'),
        ('crossbar', 'The Post Hammer', 'Skill: block most damage for 6 seconds, then deal it back. Strongest after 5 small hits from one boss.', 'boss', 'training_fort'),
        ('both_sides', 'The Crane Fists', "Skill: slam 2 mobs together. If there's only one, throw it up and hit it hard.", 'boss', 'crane_yard'),
        ('line_six', 'The Signal Crossbow', 'Skill: fire a flare while a rope pulls you back. Shots rain down on mobs near the flare.', 'boss', 'rope_fort'),
        ('seventh_chair', 'The Folding Chair', 'Every 3rd hit makes a mob sit down. Skill: nearby mobs sit down for 3 seconds and you heal.', 'chest', 'no_mans_land'),
        ('ibid', 'The Book of Answers', 'Skill: return the hardest hit you took to mobs ahead. Strongest on a boss whose hit took half your health.', 'craft', '', ('SAS/ B / S ', dict(S='battle_sulfur', A='army_coat', B='mc:book'))),
        ('twelfth_coat', 'The Coat Sword', 'Skill: call 6 coats that shoot 3 times where you look. Stay within 2 blocks of them for stronger shots.', 'quest', 'camps'),
    ],
    false_heaven=[
        ('ninth_turn', 'The Lock Sword', 'Every 9th heavy hit links nearby mobs. Skill: link 5 mobs ahead. Hitting one also hurts linked mobs within 4 blocks, most with 3 or more strong ones.', 'boss', 'white_dome'),
        ('absent_friends', 'The Party Glasses', 'After a kill, your next throw is 3 glasses. Skill: make mobs drink. Damages them and heals you and friends.', 'boss', 'banquet'),
        ('not_yet', 'The Waiting Bow', 'Arrows hang midair as traps. Skill: fire them all at your target, or make 5 if there are none.', 'boss', 'vault'),
        ('knell', 'The Echo Hammer', 'Every swing hits twice. Skill: a bell makes you invulnerable for 3 seconds, then rings and damages nearby mobs.', 'boss', 'bell_tower'),
        ('running_stitch', 'The Needle Spear', 'Mobs you stab share damage. Works best on 3 to 5. Skill: pull them all together and damage them.', 'chest', 'sewing_house'),
        ('four_all', 'The Bouncing Ball', 'Shots bounce between up to 5 nearby mobs. The 5th hit is strongest. Skill: fire 5 balls at once.', 'craft', '', ('MMW/ RS', dict(M='bell_metal', W='halo_wire', R='sky_cloth', S='stone_feather'))),
        ('high_five', 'The High Five', 'Every 3rd hit bats a mob away. Skill: drop a giant hand where you look to damage and stun mobs.', 'quest', 'trial'),
    ],
    empty_throne=[
        ('first_line', 'The Chalk Sword', 'Hits leave chalk lines that hit again. Skill: a road in the air carries you up to 24 blocks.', 'boss', 'chair_hall'),
        ('paper_dart', 'The Paper Plane', 'Double damage when thrown from 8 blocks above. Skill: glide far and land softly.', 'boss', 'puppet_theatre'),
        ('best_umbrella', 'The Storm Umbrella', 'Take 33% less damage while sneaking. Skill: a storm cloud over a mob slows and damages it for 8 seconds.', 'boss', 'coach_house'),
        ('plumb_hammer', 'The Flat Hammer', 'Stand still for a moment and your next hit also damages nearby mobs. Skill: slam nearby mobs to the ground.', 'boss', 'court_sky'),
        ('which_door', 'The Door Knives', 'Every 4th stab hits again from behind. Skill: teleport behind the mob you aim at, or 8 blocks forward.', 'boss', 'court_roads'),
        ('long_snuffer', 'The Lamp Scythe', 'Kills leave lights that slow mobs. Skill: hang lights over 3 mobs, then put out all lights to damage mobs.', 'boss', 'court_night'),
        ('worldkeepers:makers_mark', "The Smith's Hammer", 'Hits in a row get stronger, up to 10. Skill: drop a hammer that marks mobs. Hit them to heal.', 'trade', 'marta', ([('gilt_lead', 3), ('crown_ruby', 1), ('firstmark:firstmark_steel', 1)], 'You made your first steel in my smithy. Now take my own hammer, with royal gold on it.')),
    ],
)
KINDS = ('boss', 'chest', 'craft', 'quest', 'trade')
RARITY = ('Rare', 'Epic', 'Legendary')
# id as above: class, rarity
FOR = dict(
    firstmark={'right_of_way': ('guardian', 'Rare'), 'exact_change': ('assassin', 'Rare'), 'landlords_keys': ('mage', 'Epic'), 'wrong_turn': ('swordsman', 'Rare'), 'events:tenth_sack': ('archer', 'Rare'), 'last_call': ('summoner', 'Rare'), 'good_ladle': ('summoner', 'Rare'), 'the_goose': ('archer', 'Epic'), 'red_pencil': ('swordsman', 'Rare')},
    museum={'do_not_touch': ('archer', 'Epic'), 'later_than_it_was': ('guardian', 'Epic'), 'night_shift:last_torch': ('mage', 'Rare'), 'one_valley': ('mage', 'Rare'), 'left_umbrella': ('guardian', 'Rare'), 'second_helping': ('summoner', 'Epic'), 'one_more_cup': ('assassin', 'Rare'), 'night_shift:night_mop': ('swordsman', 'Rare')},
    workshop={'tagalong': ('summoner', 'Rare'), 'oven_door': ('guardian', 'Epic'), 'winding_keys': ('assassin', 'Rare'), 'house_brush': ('mage', 'Epic'), 'other_down': ('archer', 'Rare'), 'exactly_one_ruler': ('swordsman', 'Rare'), 'night_shift:first_pencil': ('swordsman', 'Epic'), 'glue_stick': ('mage', 'Rare')},
    buried_sun={'night_lantern': ('summoner', 'Epic'), 'last_door': ('guardian', 'Epic'), 'shift_nine_drill': ('swordsman', 'Legendary'), 'night_shift:ring_of_doors': ('assassin', 'Epic'), 'first_match': ('mage', 'Rare'), 'kettle': ('archer', 'Rare'), 'forty_throat': ('archer', 'Rare'), 'icicle_knives': ('assassin', 'Epic')},
    last_migration={'strike_out': ('swordsman', 'Rare'), 'follow_me': ('summoner', 'Rare'), 'fourth_wheel': ('archer', 'Rare'), 'back_door': ('mage', 'Epic'), 'toll_bar': ('guardian', 'Rare'), 'loose_ends': ('assassin', 'Epic'), 'one_lamp_too_many': ('mage', 'Rare'), 'events:the_last_peg': ('summoner', 'Rare')},
    sleeping_kingdom={'lights_out': ('summoner', 'Legendary'), 'three_four': ('assassin', 'Epic'), 'four_oclock': ('guardian', 'Rare'), 'now_serving': ('archer', 'Epic'), 'champions_pillow': ('swordsman', 'Rare'), 'good_silver': ('guardian', 'Rare'), 'ruths_umbrella': ('mage', 'Rare')},
    bone_orchard={'ninety_first': ('summoner', 'Epic'), 'sows_hat': ('summoner', 'Rare'), 'bad_teeth': ('assassin', 'Rare'), 'last_shovel': ('guardian', 'Rare'), 'pointing_finger': ('archer', 'Rare'), 'passing_bell': ('mage', 'Rare'), 'growing_pain': ('swordsman', 'Epic'), 'rib_bow': ('archer', 'Epic')},
    borrowed_moon={'good_rod': ('mage', 'Epic'), 'weathercock': ('swordsman', 'Rare'), 'stapler': ('archer', 'Legendary'), 'anchor_four': ('guardian', 'Epic'), 'pocket_moon': ('summoner', 'Epic'), 'last_cut': ('swordsman', 'Epic'), 'night_shift:time_puncher': ('assassin', 'Legendary')},
    seventh_expedition={'governor': ('swordsman', 'Epic'), 'crossbar': ('guardian', 'Legendary'), 'both_sides': ('assassin', 'Rare'), 'line_six': ('archer', 'Rare'), 'seventh_chair': ('assassin', 'Rare'), 'ibid': ('mage', 'Legendary'), 'twelfth_coat': ('summoner', 'Legendary')},
    false_heaven={'ninth_turn': ('swordsman', 'Legendary'), 'absent_friends': ('assassin', 'Rare'), 'not_yet': ('archer', 'Epic'), 'knell': ('guardian', 'Epic'), 'running_stitch': ('assassin', 'Legendary'), 'four_all': ('mage', 'Legendary'), 'high_five': ('summoner', 'Epic')},
    empty_throne={'first_line': ('swordsman', 'Epic'), 'paper_dart': ('archer', 'Legendary'), 'best_umbrella': ('mage', 'Epic'), 'plumb_hammer': ('guardian', 'Rare'), 'which_door': ('assassin', 'Epic'), 'long_snuffer': ('summoner', 'Rare'), 'worldkeepers:makers_mark': ('guardian', 'Legendary')},
)


BEST = {
    'right_of_way': 'breaking through a crowd',
    'exact_change': 'hitting scattered enemies',
    'landlords_keys': 'pulling a group together',
    'wrong_turn': 'clearing space around you',
    'events:tenth_sack': 'hitting a crowded spot',
    'last_call': 'clearing a straight path',
    'good_ladle': 'feeding and healing friends',
    'the_goose': 'pushing back a crowd',
    'red_pencil': 'marking tough enemies',
    'do_not_touch': 'trapping a group',
    'later_than_it_was': 'taking a risky hit',
    'night_shift:last_torch': 'stopping a charge',
    'one_valley': 'moving small enemies',
    'left_umbrella': 'escaping arrow fire',
    'second_helping': 'pulling enemies into a blast',
    'one_more_cup': 'slowing enemies near friends',
    'night_shift:night_mop': 'slipping through a crowd',
    'tagalong': 'jumping into a fight',
    'oven_door': 'burning a group after a block',
    'winding_keys': 'cutting through a crowd',
    'house_brush': 'setting a trap with paint',
    'other_down': 'throwing from above',
    'exactly_one_ruler': 'dashing through enemies',
    'night_shift:first_pencil': 'cutting across a path',
    'glue_stick': 'holding enemies in place',
    'night_lantern': 'defending injured friends',
    'last_door': 'blocking a narrow path',
    'shift_nine_drill': 'one big, still enemy',
    'night_shift:ring_of_doors': 'jumping back to a door',
    'first_match': 'burning a crowded spot',
    'kettle': 'launching a line of enemies',
    'forty_throat': 'crossing a gap',
    'icicle_knives': 'freezing a group',
    'strike_out': 'stopping a charge',
    'follow_me': 'pulling enemies closer',
    'fourth_wheel': 'riding through a crowd',
    'back_door': 'getting past enemies',
    'toll_bar': 'holding back a crowd',
    'loose_ends': 'cutting several enemies',
    'one_lamp_too_many': 'drawing enemies to one spot',
    'events:the_last_peg': 'knocking a group into the air',
    'lights_out': 'fresh waves of enemies',
    'three_four': 'stabbing one enemy fast',
    'four_oclock': 'reaching distant enemies',
    'now_serving': 'hitting scattered enemies',
    'champions_pillow': 'bouncing out of trouble',
    'good_silver': 'clearing a path after a block',
    'ruths_umbrella': 'healing friends under fire',
    'ninety_first': 'spinning through a crowd',
    'sows_hat': 'charging through a group',
    'bad_teeth': 'trapping a moving target',
    'last_shovel': 'escaping underground',
    'pointing_finger': 'knocking enemies into walls',
    'passing_bell': 'pulling enemies closer',
    'growing_pain': 'reaching over a crowd',
    'rib_bow': 'hitting one enemy again',
    'good_rod': 'fighting at low health',
    'weathercock': 'attacking from midair',
    'stapler': 'five enemies close together',
    'anchor_four': 'closing a gap',
    'pocket_moon': 'clearing space around you',
    'last_cut': 'lifting a group off the ground',
    'night_shift:time_puncher': 'twelve hits on one enemy',
    'governor': 'keeping a crowd away',
    'crossbar': 'bosses that hit often',
    'both_sides': 'slamming two enemies together',
    'line_six': 'covering a retreat',
    'seventh_chair': 'stopping a group to heal',
    'ibid': 'one huge hit from a boss',
    'twelfth_coat': 'holding one spot',
    'ninth_turn': 'tough enemies close together',
    'absent_friends': 'healing friends in a fight',
    'not_yet': 'setting an arrow trap',
    'knell': 'surviving a big hit',
    'running_stitch': 'linking three to five enemies',
    'four_all': 'five bounces in a crowd',
    'high_five': 'stunning a crowded spot',
    'first_line': 'crossing a gap',
    'paper_dart': 'throwing from high above',
    'best_umbrella': 'slowing a moving target',
    'plumb_hammer': 'flattening a crowd',
    'which_door': 'getting behind an enemy',
    'long_snuffer': 'slowing the next wave',
    'worldkeepers:makers_mark': 'ten slams without a miss',
}


def full(w, i): return i if ':' in i else f'{w}:{i}'


def of(w):
    """[dict] of one world. r is a recipe like in plan.py, wants is [[thing, how many]]."""
    plan.cur = plan.WORLDS[w]; out = []
    for i, name, does, way, where, *more in RARE[w]:
        x = dict(id=full(w, i), name=name, does=does, best=BEST[i], way=way, where=where, was=OLD[full(w, i)][0], kind=OLD[full(w, i)][1])
        x['class'], x['rarity'] = FOR[w][i]
        if way == 'craft': rows, key = more[0]; grid = rows.split('/'); x['r'] = dict(out=x['id'], n=1, how='craft', ins=[[plan.full(k), rows.count(c)] for c, k in key.items()], grid=grid, key={c: plan.full(k) for c, k in key.items()})
        if way == 'trade': x['wants'] = [[plan.full(k), n] for k, n in more[0][0]]; x['says'] = more[0][1]
        out.append(x)
    return out


def check(run, others):
    """run: check.Run after all worlds. others(w): the recipes of world w, set weapons too. Returns what is wrong."""
    bad = []; every = [(w, x) for w in RARE for x in of(w)]; ids = [x['id'] for _, x in every]; names = [x['name'] for _, x in every]
    bad += [f'rare: {i} ({OLD[i][0]}) has no way to get it' for i in OLD if i not in ids] + [f'rare: {i} stands twice' for i in set(ids) if ids.count(i) > 1]
    taken = {x['name'] for W in plan.WORLDS.values() for x in W['raws'] + W['items']}
    bad += [f'rare: the name {n} is taken' for n in names if names.count(n) > 1 or n in taken]
    shape = lambda r: json.dumps([[r['key'].get(c) for c in row.ljust(3)] for row in r['grid']])
    for w, W in plan.WORLDS.items():
        mine = [x for v, x in every if v == w]; places = {p['id']: p for p in W['places']}; seen = {shape(r) for r in others(w) if r.get('grid')}
        for p in W['places']:
            n = sum(x['way'] == 'boss' and x['where'] == p['id'] for x in mine)
            if n != bool(p['boss']): bad.append(f'{w}: {p["boss"] or p["id"]} drops {n} special weapons, every boss has exactly one')
        for x in mine:
            e = lambda s: bad.append(f'{w}: {x["name"]}: {s}')
            if x['way'] not in KINDS: e(f'no such way: {x["way"]}')
            if x['way'] == 'chest' and places.get(x['where'], {}).get('kind') not in ('small', 'dungeon'): e(f'no chest in {x["where"]}')
            if x['way'] == 'quest' and x['where'] not in {q['id'] for q in W['quests'] if q['kind'] != 'main'}: e(f'{x["where"]} is no side or class quest')
            if x['way'] == 'trade' and x['where'] not in {p['id'] for p in W['people']}: e(f'nobody is called {x["where"]}')
            for i, n in x.get('wants', []) + x.get('r', {}).get('ins', []):
                if not run.has(i, w): e(f'cannot get {i}')
                if n > 5: e(f'{n} of {i} is grinding')
            if 'r' in x:
                if shape(x['r']) in seen: e('looks like another recipe of this world')
                if not 5 <= sum(n for _, n in x['r']['ins']) <= 9: e('takes 5 to 9 things')
                if 'loot' not in set().union(*(run.tree(i, w)[0] for i, _ in x['r']['ins'])): e('has to take something from a dungeon chest')
            if len(x['does'].split()) > 30: e(f'{len(x["does"].split())} words, say it in 30')
    return bad
