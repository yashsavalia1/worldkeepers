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
        ('right_of_way', 'The Road Hammer', 'Each swing briefly speeds you up. The skill rolls out a road and sends you racing along it, knocking everyone aside.', 'boss', 'giants_rest'),
        ('exact_change', 'The Throwing Marks', 'You throw Copper Marks. Now and then a kill pays you back. The skill throws twelve, and each one finds an enemy.', 'boss', 'fort'),
        ('landlords_keys', 'The Giant Key Ring', 'The skill pulls enemies to the spot you\'re aiming at, damages them, launches them into the air and stuns them.', 'boss', 'cellar'),
        ('wrong_turn', 'The Signpost Sword', 'Every third swing goes all the way around you. The skill hits everybody in front of you, throws them far away and stuns them.', 'chest', 'watchtower'),
        ('events:tenth_sack', 'The Turnip Sack', 'Every third hit makes turnips pop out of the enemy. The skill makes it rain turnips on the spot you look at.', 'chest', 'barley_farm'),
        ('last_call', 'The Coach Flail', 'The skill calls a coach that runs over everyone in its path without stopping.', 'craft', '', (' SG/ TS/HT ', dict(S='firstmark_steel', G='old_gears', T='twine', H='waxed_hide'))),
        ('good_ladle', 'The Soup Ladle', 'Every third shot stuns enemies where it lands. The skill pours hot stew around you. It burns enemies while healing and feeding you and your friends.', 'quest', 'pie'),
        ('the_goose', 'The Goose Crossbow', 'Every fourth bolt is golden and explodes. The skill is a very loud honk: it hurts everybody in front of you, blows them back and stuns them.', 'quest', 'birds'),
        ('red_pencil', 'The Red Pencil', 'Heavy hits mark an enemy: it takes more damage. The skill draws a big red cross that hurts, stuns and marks everybody on it.', 'trade', 'tolly', ([('black_feather', 3), ('tallow', 2)], 'Feathers and wax! Now I can draw again. Take my big red pencil. It\'s too heavy for me.')),
    ],
    museum=[
        ('do_not_touch', 'The Museum Rope', 'The skill ropes off an area for five seconds. Enemies inside can\'t escape and take damage if they try.', 'boss', 'closed_wing'),
        ('later_than_it_was', 'The Clock Hammer', 'Four seconds after using the skill, you return to the same spot with the same health you had. Anyone there takes damage.', 'boss', 'stores'),
        ('night_shift:last_torch', "The Watchman's Torch", 'Its light slowly burns enemies in front of you, and many of them lose sight of you. The skill is a strong beam that hurts and stops them.', 'boss', 'lighthouse'),
        ('one_valley', 'The Snow Globe', 'The skill shrinks small enemies in front of you. Three seconds later, they fall from the sky where you\'re aiming.', 'boss', 'gallery_88'),
        ('left_umbrella', 'The Big Umbrella', 'Shots hurt you less. The skill opens it with a bang: it hurts enemies, pushes them away and lifts you up. You float down slowly.', 'chest', 'ferry'),
        ('second_helping', 'The Little Black Sun', 'The skill creates a small black sun that pulls enemies together and hurts them. After four seconds, it bursts for heavy damage.', 'craft', '', (' A /RSR/ A ', dict(A='sea_amber', R='red_quill', S='clock_spring'))),
        ('one_more_cup', 'The Flying Teapot', 'The skill throws a teapot. For six seconds, spilled tea slows enemies way down and hurts them. It heals you and your friends.', 'quest', 'soup'),
        ('night_shift:night_mop', 'The Wet Mop', 'You run faster. Enemies you hit or run into slip and stop. Use the skill to ride the mop and sweep everyone along.', 'quest', 'moths'),
    ],
    workshop=[
        ('tagalong', 'The Flying Anvil', 'Every third hit stuns. Use the skill to jump with the anvil to the spot you\'re aiming at. The crash hurts and stuns everyone there.', 'boss', 'yard'),
        ('oven_door', 'The Oven Door', 'Block just before a hit to store it in the oven. The skill opens the door and lets out fire. A full oven releases more.', 'boss', 'kiln'),
        ('winding_keys', 'The Wind-Up Knives', 'Hits speed you up and wind up the knives. The skill spins you around, cutting everyone nearby. It triggers automatically at 20 hits.', 'boss', 'shelf'),
        ('house_brush', 'The Giant Paintbrush', 'Bolts leave paint where they land. Blue slows, red burns, yellow makes you fast. The skill sets all the paint off at once.', 'boss', 'painting'),
        ('other_down', 'The Upside-Down Spear', 'The skill lets you fall up for three seconds. Throw down from above and land hard. Hits from above deal half again as much damage.', 'chest', 'toy_dump'),
        ('exactly_one_ruler', 'The Long Ruler', 'Use the skill to dash up to 16 steps straight ahead, cutting everyone in your path.', 'craft', '', ('GP /PLP/ PB', dict(G='graphite', P='pine_board', L='pencil_lead', B='black_steel'))),
        ('night_shift:first_pencil', 'The Giant Pencil', 'Every swing leaves a line in the air. The skill makes all lines cut at the same time.', 'quest', 'pencils'),
        ('glue_stick', 'The Glue Stick', 'Your bolts leave glue that slows enemies. The skill spills a big puddle where you aim. It holds enemies still for three seconds.', 'trade', 'hal', ([('glue', 3), ('pine_heartwood', 2)], 'I made this to patch my crane. It keeps gluing my boots to the floor. Try it on a Gluepot.')),
    ],
    buried_sun=[
        ('night_lantern', 'The Night Lantern', 'The skill creates a circle of light for eight seconds. It heals friends and hurts and slows enemies.', 'boss', 'temple'),
        ('last_door', 'The Ice Door', 'The skill slams the door. An icy blast hits everyone in front of you and leaves a wall of cold. Block just in time to freeze the enemy.', 'boss', 'kings_stair'),
        ('shift_nine_drill', 'The Drill Spear', 'The skill drills 18 blocks forward through everyone. Keep hitting one big enemy while it stands still to deal more damage.', 'boss', 'mines'),
        ('night_shift:ring_of_doors', 'The Throwing Keys', 'Every key you throw leaves a door. The skill takes you to the newest door, if it is close enough, and hurts everybody there.', 'boss', 'library'),
        ('first_match', 'The Giant Match', 'The skill lights a little sun where you look. It burns everybody near it for four seconds, then it goes out with a bang.', 'craft', '', (' F /ERE/ E ', dict(F='fire_glass', E='embersteel', R='reading_lamp'))),
        ('kettle', 'The Tea Kettle', 'Every third shell sets enemies on fire where it lands. The skill sends five hot fountains ahead to launch enemies into the air.', 'quest', 'supper'),
        ('forty_throat', 'The Eel Cannon', 'Every fourth shot is an eel. Use the skill to launch yourself up to 30 blocks where you\'re aiming and hurt enemies there.', 'trade', 'wim', ([('wick_eel', 2), ('boiler_carp', 2)], 'My cannon needs fish to fire. Bring me four good ones and it\'s yours. I\'m too old to get shot out of a cannon.')),
        ('icicle_knives', 'The Icicle Knives', 'Each hit makes an enemy colder. Five hits freeze it. The skill shatters the ice on all frozen enemies near you and hurts them.', 'chest', 'winter_garden'),
    ],
    last_migration=[
        ('strike_out', 'The Red Line', 'The skill draws a red line on the ground. A moment later, it hits anyone standing on it.', 'boss', 'bide'),
        ('follow_me', 'The Goat Bell', 'Each wisp rings the bell and pulls enemies closer. The skill sends a herd of goats running ahead that throws enemies into the air.', 'boss', 'sheepfold'),
        ('fourth_wheel', 'The Cart Wheel', 'It rolls through everyone and comes back. Use the skill to ride it for two seconds and hurt enemies in your path.', 'boss', 'quarry'),
        ('back_door', 'The House Door', 'A charged spell pushes enemies away. The skill opens two doors. you go in here and come out over there. Wind hits everybody between them.', 'boss', 'heel_lake'),
        ('toll_bar', 'The Toll Gate Hammer', 'Every third swing costs one Copper Mark and hits twice. A kill gives your marks back. The skill puts up a bar that pushes enemies back for five seconds.', 'chest', 'toll_house'),
        ('loose_ends', 'The Thread Knives', 'Cut up to five enemies to tag them with threads. The skill takes you to each for one more hit, then brings you back.', 'craft', '', ('S S/HPH', dict(S='shepherd_shears', H='hook_strap', P='coat_patch'))),
        ('one_lamp_too_many', 'The Fishing Lamp', 'The skill hangs up a lamp that pulls enemies close. Then a giant mouth comes out of the ground and bites them.', 'quest', 'stew'),
        ('events:the_last_peg', 'The Tent Hammer', 'The skill strikes where you aim, up to ten blocks away. Enemies fly up and land dizzy.', 'quest', 'luggage'),
    ],
    sleeping_kingdom=[
        ('lights_out', 'The Dark Bell', 'The skill puts enemies to sleep for five seconds. Hit a new enemy while it sleeps for triple damage. This works once per enemy.', 'boss', 'kings_house'),
        ('three_four', 'The Dancing Knives', 'Every third stab does double damage. Use the skill to dance around an enemy and stab three times. The last stab hits hardest.', 'boss', 'mill'),
        ('four_oclock', 'The Wake-Up Stick', 'The third stab reaches eleven blocks. Use the skill to leap over everyone and land on them.', 'boss', 'belfry'),
        ('now_serving', 'The Waiting Numbers', 'Every enemy you hit gets a number, up to nine. The skill hits all of them, one after the other.', 'boss', 'shut_gate'),
        ('champions_pillow', 'The Giant Pillow', 'Your hits send people flying. Use the skill to land on them and bounce three times.', 'chest', 'pine'),
        ('good_silver', 'The Silver Tray', 'Block just in time to send plates back. Use the skill to ride the tray through everyone.', 'craft', '', (' V /SMS/ S ', dict(V='red_velvet', S='silver_sheet', M='silver_mirror'))),
        ('ruths_umbrella', 'The Rain Umbrella', 'Take half damage from arrows and falling objects. The skill makes it rain, healing friends and hurting, slowing and putting enemies to sleep.', 'quest', 'milk'),
    ],
    bone_orchard=[
        ('ninety_first', 'The Harvest Scythe', 'Every sixth hit triggers a spin. The skill unleashes a big spin that gets stronger with each hit you just landed.', 'boss', 'giants_hand'),
        ('sows_hat', 'The Boar Spear', 'Use the skill to ride a bone boar through enemies for two seconds. Then it runs on alone. Sneak to get off early.', 'boss', 'boar_farm'),
        ('bad_teeth', 'The Biting Fists', 'Use the skill to snap giant jaws shut where you aim, trapping enemies for two seconds. Kills feed you.', 'boss', 'skull'),
        ('last_shovel', 'The Big Shovel', 'The skill sends you underground for two seconds. You move fast and can\'t be hurt. Then you burst out and launch enemies into the air.', 'boss', 'compost_pit'),
        ('pointing_finger', 'The Finger Cannon', 'The skill flicks one enemy far away. Anyone it lands on takes damage too. Hitting a wall hurts most.', 'chest', 'giants_coat'),
        ('passing_bell', "The Giant's Footsteps", 'Every third hit rings and pulls enemies closer. The skill sends a giant five heavy steps in the direction you point.', 'craft', '', (' TG/ CT/C  ', dict(T='milk_tooth', G='giantiron_ingot', C='cord_fibre'))),
        ('growing_pain', 'The Growing Sword', 'The skill makes you twice as tall for ten seconds: long arms, big steps, and every landing shakes the ground.', 'quest', 'soup'),
        ('rib_bow', 'The Rib Bow', 'Up to eight arrows stick in enemies. The skill pulls them back to you. Each arrow hurts enemies again on the way back.', 'trade', 'barney', ([('long_bone', 3), ('cord_fibre', 2)], 'I strung a giant rib to keep boars out of my pumpkins. Even the arrows come back.')),
    ],
    borrowed_moon=[
        ('good_rod', 'The Weighing Staff', 'The skill hits everyone nearby and restores some of your health. The less health you have, the harder it hits.', 'boss', 'tall_office'),
        ('weathercock', 'The Rooster Spear', 'You hit twice as hard in midair. The skill lets out a crow that launches you and everyone nearby, hurting and stunning enemies.', 'boss', 'farm'),
        ('stapler', 'The Stapler', 'The skill links up to five enemies for ten seconds. Shoot one to hurt the others within five blocks. Linking five hits hardest.', 'boss', 'tunnels'),
        ('anchor_four', 'The Ship Anchor', 'The skill throws the anchor. It pulls small enemies to you and you to big ones. Then a wave hits.', 'boss', 'harbour'),
        ('pocket_moon', 'The Pocket Moon', 'The skill releases a small moon. It circles you, dragging enemies along and hurting them. After four seconds it bursts.', 'chest', 'crack'),
        ('last_cut', 'The Square Cutter', 'The skill cuts a square out of the ground in front of you. Enemies on it fly up, then they crash down and get badly hurt.', 'craft', '', ('MMC/MSM/ H ', dict(M='staple_iron', C='chain_link', S='polished_moonstone', H='hawser'))),
        ('night_shift:time_puncher', 'The Time Stamp', 'Each hit stamps an enemy once. After twelve stamps, it takes twelve more hits. The skill hits everyone nearby, harder with each stamp.', 'trade', 'ines', ([('polished_moonstone', 2), ('kite_herring', 2)], 'Bring me two shiny stones for my desk and two fish for lunch. The stamp\'s yours. I quit anyway.')),
    ],
    seventh_expedition=[
        ('governor', 'The Iron Ball Flail', 'Use the skill to surround yourself with iron balls for five seconds. They hurt enemies and you can\'t be pushed. Then you hit hard straight ahead.', 'boss', 'machine_hall'),
        ('crossbar', 'The Post Hammer', 'The skill blocks most damage for six seconds. The post pays it back. It hits a boss hardest after five small hits.', 'boss', 'training_fort'),
        ('both_sides', 'The Crane Fists', 'The skill grabs two enemies and slams them together. If there\'s only one, it tosses that enemy up and hits hard.', 'boss', 'crane_yard'),
        ('line_six', 'The Signal Crossbow', 'The skill fires a flare and a rope pulls you back. Shots rain down on everyone near the flare.', 'boss', 'rope_fort'),
        ('seventh_chair', 'The Folding Chair', 'Every third hit makes an enemy sit down. The skill makes everybody near you sit down for three seconds, and you heal.', 'chest', 'no_mans_land'),
        ('ibid', 'The Book of Answers', 'The skill sends your hardest hit back at everyone ahead. Face the boss after a hit worth half your health for the strongest reply.', 'craft', '', ('SAS/ B / S ', dict(S='battle_sulfur', A='army_coat', B='mc:book'))),
        ('twelfth_coat', 'The Coat Sword', 'The skill calls six coats. They stay put and shoot three times where you look. Stay within two blocks for stronger shots.', 'quest', 'camps'),
    ],
    false_heaven=[
        ('ninth_turn', 'The Lock Sword', 'Every ninth heavy swing that hits links nearby enemies. The skill links five ahead. They share damage within four blocks. Three tough enemies share more.', 'boss', 'white_dome'),
        ('absent_friends', 'The Party Glasses', 'After a kill, you throw three glasses at once on your next throw. The skill forces enemies to drink, hurting them and healing you and your friends.', 'boss', 'banquet'),
        ('not_yet', 'The Waiting Bow', 'Arrows stop in the air and hurt whoever walks into them. The skill makes them all fly at your enemy. With none waiting, it makes five.', 'boss', 'vault'),
        ('knell', 'The Echo Hammer', 'Every swing hits twice. The skill puts a bell over you: for three seconds nothing hurts you. Then it rings and hits everybody near you.', 'boss', 'bell_tower'),
        ('running_stitch', 'The Needle Spear', 'Stab enemies to make them share damage. It works best on three to five. The skill pulls all of them to one spot and hurts them.', 'chest', 'sewing_house'),
        ('four_all', 'The Bouncing Ball', 'Each page bounces between up to five nearby enemies. The fifth hit is strongest. The skill fires five balls at once.', 'craft', '', ('MMW/ RS', dict(M='bell_metal', W='halo_wire', R='sky_cloth', S='stone_feather'))),
        ('high_five', 'The High Five', 'The third hit bats an enemy away like a ball. The skill drops a giant hand where you look: it hurts and stuns everybody there.', 'quest', 'trial'),
    ],
    empty_throne=[
        ('first_line', 'The Chalk Sword', 'Every hit leaves a chalk line that hits once more. The skill draws a road through the air and carries you up to 24 blocks.', 'boss', 'chair_hall'),
        ('paper_dart', 'The Paper Plane', 'Throw from eight blocks above for double damage. Use the skill to glide far and land softly.', 'boss', 'puppet_theatre'),
        ('best_umbrella', 'The Storm Umbrella', 'Crouch to take a third less damage. The skill puts a storm cloud over an enemy for eight seconds. Rain slows them down and lightning hurts them.', 'boss', 'coach_house'),
        ('plumb_hammer', 'The Flat Hammer', 'Stand still for a moment, and your next hit also hurts enemies close by. The skill slams everybody near you flat to the ground.', 'boss', 'court_sky'),
        ('which_door', 'The Door Knives', 'Every fourth stab hits again from behind. The skill moves you behind the enemy you\'re aiming at or eight blocks forward.', 'boss', 'court_roads'),
        ('long_snuffer', 'The Lamp Scythe', 'Kills leave lights that slow enemies. The skill hangs a light over three enemies, then puts out all the lights to deal damage.', 'boss', 'court_night'),
        ('worldkeepers:makers_mark', "The Smith's Hammer", 'Each hit in a row gets stronger, up to ten. A miss resets the count. The skill drops a hammer and marks enemies. Hit them to heal.', 'trade', 'marta', ([('gilt_lead', 3), ('crown_ruby', 1), ('firstmark:firstmark_steel', 1)], 'You made your first steel in my smithy. Now I\'ll make you something: my own hammer with royal gold on it.')),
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
