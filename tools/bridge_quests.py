#!/usr/bin/env python3
"""bridge_quests.py          the quests and people of the plan as data of the game. gen.py calls patch() after every run: it changes the finished wk/<ns>.json in place, the same way every time.
bridge_quests.py check    look for items, creatures and people that do not exist
bridge_quests.py todo <ns>   for the author of a world: who stands where, which marks quests need, what of the old quests and votes has to go

What a task waits for ("want", all of them), counted for each player. won, portal and lamp count for everybody:
  got:<item>*n      had in the bag or crafted, ever. Bought ones do not count
  weapon:<ns>*n     level of the set, also armor:<ns>*n and tools:<ns>*n
  won:<ns>/<place>  its miniboss or boss is beaten
  kill:<mob>*n, did:<counter>*n, in:<ns>    only what happens while the quest is open, a kill for everybody near
  chest:<ns>/<place>*n   chests opened there      find:<ns>/<name>*n   marks "find:<name>" somebody came close to
  anything else is a signal. a|b: one of them is enough"""
import array, gzip, json, re, sys
from pathlib import Path
ALIAS = {'mc': 'minecraft', 'fd': 'farmersdelight', 'farm': 'tonifarming', 'toms': 'toms_storage'}
SAME = {}  # items of the plan that have another id in the game
FOOD = 'I am hungry.'

# --- tasks the plan has no token for, by quest and number of the task. '+' keeps the tokens and adds something -----------
TASKS = {
    'firstmark': {'storage 2': 'storage:terminal', 'food 1': 'firstmark:fed', 'class 1': 'worldkeepers:class_chosen', 'class 2': 'firstmark:first_spell', 'class 3': 'firstmark:first_win', 'map 3': 'lamp:firstmark', 'portal 1': '+ portal:museum',
                  'trial 1': 'trial:firstmark', 'enchant 1': 'enchanted', 'enchant 2': 'bookshelf*2', 'birds 1': 'kill:firstmark:tattler*5', 'towers 1': 'chest:firstmark/watchtower*5'},
    'museum': {'storage 2': 'storage:cable', 'storage 3': 'storage:hopper', 'portal 2': '+ portal:workshop', 'trial 1': 'trial:museum', 'moths 1': 'kill:museum:label_moth*5'},
    'workshop': {'storage 2': 'storage:remote', 'house 1': 'find:workshop/house_room*3', 'portal 3': 'portal:buried_sun|portal:last_migration|portal:sleeping_kingdom', 'trial 1': 'trial:workshop', 'pencils 1': 'find:workshop/giant_pencil*3'},
    'buried_sun': {'arrive 1': 'buried_sun:warm', 'portal 2': 'in:workshop', 'trial 1': 'trial:buried_sun', 'moths 1': 'kill:buried_sun:snuffer*5', 'roses 1': 'chest:buried_sun/winter_garden*4'},
    'last_migration': {'map 1': 'last_migration:town', 'whistle 2': 'did:ride', 'portal 2': 'in:workshop', 'trial 1': 'trial:last_migration', 'luggage 1': 'kill:last_migration:trunk_crab*5'},
    'sleeping_kingdom': {'portal 2': 'in:workshop', 'trial 1': 'trial:sleeping_kingdom', 'milk 1': 'did:awake_moths*5', 'pine 1': 'chest:sleeping_kingdom/pine'},
    'bone_orchard': {'portal 2': 'in:workshop', 'trial 1': 'trial:bone_orchard', 'water 1': 'did:watered_beds*4', 'robin 2': 'chest:bone_orchard/rib_hills*3'},
    'borrowed_moon': {'springs 2': 'find:borrowed_moon/pims_roof', 'portal 2': 'in:workshop', 'trial 1': 'trial:borrowed_moon', 'lamps 1': 'kill:borrowed_moon:lamplighter*5'},
    'seventh_expedition': {'portal 2': 'in:workshop', 'drill 1': 'trial:seventh_expedition', 'dogs 2': '+ use:seventh_expedition:muster_horn', 'camps 1': 'chest:seventh_expedition/army_camps*6', 'potatoes 2': 'did:potato_cannon*5'},
    'false_heaven': {'wings 2': 'place:false_heaven/bell_tower', 'portal 2': '+ portal:empty_throne', 'trial 1': 'trial:false_heaven', 'box 1': 'find:false_heaven/attic_chest', 'lions 1': 'kill:false_heaven:topiary_lion*5'},
    'empty_throne': {'trial 1': 'trial:empty_throne', 'geese 1': 'did:geese', 'chandeliers 1': 'kill:empty_throne:candlecrab*5'},
    'gate4': {'door 2': 'portal:bone_orchard|portal:borrowed_moon|portal:seventh_expedition'},
    'gate5': {'door 2': '+ portal:false_heaven'},
}
# --- how many, where the words of a task say more than one ---------------------------------------------------------------
MANY = {
    'museum': {'fish': 'early_herring*3', 'portal': 'portal_lamp*4'}, 'workshop': {'beans': 'ladder_beans*8', 'cloud_fish': 'tack_pike*3', 'maxed': 'create:mechanical_crafter*16'},
    'buried_sun': {'supper': 'pipe_soup*3', 'portal': 'gate_stone*4'}, 'last_migration': {'portal': 'gate_stone*4'}, 'sleeping_kingdom': {'shine': 'pillow_puffer*2', 'pillow': 'pillow_border*2', 'portal': 'gate_stone*4'},
    'bone_orchard': {'wheels': 'create:crushing_wheel*2', 'portal': 'gate_stone*4'}, 'borrowed_moon': {'field': 'dust_potato*5', 'portal': 'gate_stone*4'}, 'seventh_expedition': {'dogs': 'slate_ear*2', 'portal': 'gate_stone*4'},
    'false_heaven': {'metal': 'unfinished_coat*5'}, 'empty_throne': {'coach': 'coach_spring*4'},
}
# --- where the light leads, when neither the words of a task nor what it waits for name a place ----------------------------
PINS = {'firstmark': {'map 3': 'firstmark/town'}, 'museum': {'trial 1': 'museum/yards', 'map 1': 'museum/lawns', 'press 1': 'museum/lawns'}, 'workshop': {'house 1': 'workshop/house', 'beans 1': 'workshop/house', 'beans 2': 'workshop/house'}, 'buried_sun': {'supper 1': 'buried_sun/city', 'trial 1': 'buried_sun/slag_fields'}, 'borrowed_moon': {'springs 2': 'borrowed_moon/town'},
        'seventh_expedition': {'drill 1': 'seventh_expedition/camp', 'map 1': 'seventh_expedition/camp'}, 'false_heaven': {'map 1': 'false_heaven/town', 'trial 1': 'false_heaven/broken_stairs'}, 'empty_throne': {'geese 1': 'empty_throne/garden'}, 'bone_orchard': {'welcome 1': 'bone_orchard/village'}}
# --- what one gets: before the quest starts / when it is done. What a boss drops, skill points, experience and marks come from their owners --------
BEFORE = {
    'firstmark': {'forge': 'create:cogwheel create:andesite_casing'},
    'museum': {'map': 'wednesday_soup mc:charcoal', 'press': 'create:shaft create:andesite_casing create:depot', 'wash': 'create:shaft create:andesite_casing mc:water_bucket'},
    'workshop': {'house': 'mc:red_bed mc:paper*8', 'mixer': 'create:whisk create:cogwheel'},
    'buried_sun': {'pipes': 'create:copper_casing*2 create:mechanical_pump'},
    'last_migration': {'map': 'mc:spyglass', 'deployer': 'create:brass_hand create:electron_tube', 'level1': 'buried_sun:embersteel*2', 'field': 'create:mechanical_piston'},
    'sleeping_kingdom': {'cloth': 'create:encased_fan mc:lantern museum:sea_amber', 'set': 'buried_sun:embersteel*3', 'fish': 'firstmark:signal_crystal*2', 'milk': 'mc:honey_bottle*3 fd:milk_bottle*3'},
    'bone_orchard': {'welcome': 'mc:paper*8 mc:red_bed', 'wheels': 'last_migration:wheel_iron', 'soil': 'fd:rich_soil*4'},
    'borrowed_moon': {'map': 'mc:paper*8 tide:bait*8', 'blue_fire': 'mc:lava_bucket', 'pie': 'fd:pie_crust*2'},
    'seventh_expedition': {'map': 'mc:paper*8 fort_biscuit*4', 'padding': 'workshop:graphite*16 create:encased_fan', 'gearbox': 'create:depot create:deployer'},
    'false_heaven': {'map': 'standing_rain*3', 'metal': 'mc:copper_ingot*8', 'ready': 'mc:shears', 'wings': 'stone_feather*4', 'pie': 'fd:pie_crust*2 mc:honey_bottle*2'},
    'empty_throne': {'gold': 'false_heaven:bell_metal*5 create:blaze_cake*2'},
}
AFTER = {
    'firstmark': {'storage': 'steel_chest*2 toms:filing_cabinet', 'class': 'signal:firstmark:pack', 'enchant': 'mc:bookshelf*4', 'birds': 'farm:copper_watering_can fd:onion*4 fd:cabbage_seeds*4 fd:tomato_seeds*4', 'towers': 'signal:firstmark:pony'},
    'museum': {'storage': 'toms:wireless_terminal brass_chest*2', 'soup': 'wednesday_soup*3 late_thyme*4', 'fish': 'fish_glue*4 tide:bait*10', 'moths': 'mc:white_wool*2 mc:leather*2'},
    'workshop': {'storage': 'tack_chest*2', 'brass': 'create:goggles', 'beans': 'fd:tomato_seeds*4 fd:onion*4 mc:dirt*16', 'cloud_fish': 'bean_rope*8 tide:lucky_bait*8',
                 'pencils': 'graphite*8 ' + ' '.join(f'mc:{c}_dye*4' for c in 'white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split())},
    'buried_sun': {'arrive': 'pipe_soup*2', 'supper': 'fd:onion*4 mc:brown_mushroom*4 sunwort*4', 'moths': 'sunwort_wick*2', 'roses': 'night_bell'},
    'last_migration': {'stew': 'walking_stew*4', 'field': 'fd:rich_soil*16', 'luggage': 'rolled_bridge brass_corner*6'},
    'sleeping_kingdom': {'map': 'mc:red_bed', 'fish': '', 'milk': 'lavender*8', 'pine': ''},
    'bone_orchard': {'soup': 'pea_soup*3', 'jam': 'bees', 'water': 'bone_soil*8 fd:tomato_seeds*4 fd:onion*4 fd:cabbage_seeds*4'},
    'borrowed_moon': {'pie': 'carp_pie*3', 'field': 'fd:onion*4 dust_potato*4 moon_dust*8', 'lamps': 'create:blaze_cake*4'},
    'seventh_expedition': {'dogs': 'flag:seventh_expedition:three_dogs', 'camps': 'armor_plate*2', 'potatoes': 'mc:potato*64'},
    'false_heaven': {'pie': 'waitfruit*2', 'ray': 'harp_ray*2', 'box': 'gold_thread*12', 'lions': 'stillwool*8'},
    'empty_throne': {'geese': 'mc:feather*16', 'chandeliers': 'hall_light*12'},
}
# --- what somebody has for you from then on: words of the player, what, what it takes. Without a price once a day ---------
EVER = {
    'firstmark': {'pie': (FOOD, 'worldkeepers:long_table_stew*2', '')}, 'buried_sun': {'supper': (FOOD, 'pipe_soup*2', '')}, 'seventh_expedition': {'soup': (FOOD, 'canteen_soup', '')},
    'empty_throne': {'soup': (FOOD, 'dock_soup', '')}, 'borrowed_moon': {'blue_fire': ('Can you fill my bucket with lava?', 'mc:lava_bucket', 'mc:bucket')},
}
# --- the beginning is the one the game has had: the same gifts, the class book, the plan of the skills ----------------------
COAT = ['give:minecraft:stone_pickaxe*1', 'give:minecraft:stone_axe*1', 'give:minecraft:stone_shovel*1', 'give:minecraft:stone_hoe*1', 'give:minecraft:shears*1', 'signal:firstmark:coat', 'flag:firstmark:tools']
TALK = {
    'firstmark': {
        'food 1': ('', [('Thank you!', ['give:firstmark:barley_loaf*4', 'give:minecraft:torch*16', 'give:minecraft:red_bed*1', 'give:worldkeepers:long_table_stew*1', 'flag:firstmark:fed', 'signal:firstmark:fed'])]),
        'class 1': ('', [('Show me the weapons.', [*COAT, 'class'], {'flag:firstmark:tools': False}), ('Show me the weapons.', ['class'], {'flag:firstmark:tools': True})]),
        'class 2': ('Good choice! Now learn your first skill. You have points for it. Press K, or look at my plan.', [('Show me the plan.', ['signal:firstmark:plan'])]),
        'class 3': ('Now try it out. Three practice enemies are waiting at the well. When the ground changes color, step off it.', [('I\'m going.', [])]),
    },
    'buried_sun': {'arrive 1': ('', [('Thank you!', ['signal:buried_sun:warm'])])},
}
ALONE = {'firstmark': ('food', 'class'), 'buried_sun': ('arrive',)}  # these start without being asked
OPEN = {'firstmark': dict(trial='forge', pie='map', enchant='forge', birds='map', towers='ready', storage='ready'), 'museum': dict(storage='press'), 'workshop': dict(storage='giant')}  # side and class quests: after which main quest. Else after the second one

# --- what they say when it is done, and when there is nothing to do ---------------------------------------------------------
THANKS = {
    'firstmark': dict(storage='There it is! The salt was under the flour.', food='', **{'class': 'You did well at the well. This backpack is for you.'}, forge='Now that\'s a weapon!', map='Now you\'ll never get lost.', ready='You look like a real fighter.', fort='The Bandit Chief is gone? Well done!', gears='Listen to it hum. Good work.',
                      cellar='So that was the noise down there. Thank you.', maxed='I can\'t make it any better than that.', horn='What a horn! Don\'t blow it in here.', giant='We saw it from the wall. The whole town cheered!', portal='You came back! And there are other worlds? I have to draw that.',
                      trial='You know your class. That was your trial.', pie='It tastes like it did when I was little. From today you eat for free.', enchant='See? Easy. Here are more books for the table.', birds='It\'s quiet! Take these. They will grow well here.', towers='All five? Then the horse is yours.'),
    'museum': dict(storage='All four thousand crates, and I can sit down!', map='Now you can find your way. Take some soup along.', press='Flat as a coin. Very good.', wash='So shiny! Now it\'s ready for the forge.', set='Do you hear it tick? It works.', stores='It stands still. I can go back inside!', watch='Try the button. Everything stops. Lovely.',
                   lighthouse='It\'s dark. I can sleep again.', gallery='The shutters are open. Finally some light.', maxed='The Guard should be afraid of you.', alarm='That\'s the loudest clock I ever made.', guard='He is beaten! Tea for everybody!', portal='A door between worlds. And I bought a ship.',
                   trial='Ten crates! You know that skill now.', soup='That\'s just how it should taste. Take three more.', fish='You fish without a sea. I like you.', moths='No more holes in the curtains. Thank you!'),
    'workshop': dict(storage='That reaches farther than my crane!', house='NOW YOU KNOW THE HOUSE. GOOD.', mixer='IT TURNS. IT MIXES. I AM HAPPY.', level1='Boing! That\'s the right sound.', kiln='Puff! It\'s out. Keep the heart warm.', brass='REAL BRASS. IT SHINES LIKE ME.', shelf='You came back in one piece! And the soldier didn\'t.',
                     motors='Whirr! I could listen to it all day.', painting='It doesn\'t move any more. I can paint again.', maxed='Puff! That\'s the best this house can make.', arm='A VERY BIG ARM. HE WILL WANT IT.', giant='I saw him fall from my crane. What a noise!', portal='THREE DOORS IN ONE. COME BACK SOON.',
                     trial='One, two, three! That\'s how it\'s done.', beans='They reach the clouds! Here, plant some more.', cloud_fish='Three! My record is two.', pencils='All three? Then take these. I have too many.'),
    'buried_sun': dict(arrive='Warm again? Good.', first_set='It holds the heat. Well made.', pipes='Drip, drip. That\'s how it should sound.', mines='It\'s quiet in the mines. First time in years.', brass='Old brass is still good brass.', library='My books stand still again. Thank you!',
                       lantern='You carry a little sun now. Take care of it.', king='The door is open and he is gone. I waited so long.', maxed='Nothing down here can stop you now.', bell='It\'s ready. Don\'t ring it in here!', sunkeeper='The sun is free. Can you feel it?', portal='One piece of three. Good luck with the others.',
                       trial='Not a single hug. Very good.', supper='Forty bowls, all empty. You eat for free from now on.', moths='My lamp stays lit! Take these wicks.', roses='She would have liked you. This was hers.'),
    'last_migration': dict(map='Now you always know where the town is.', deployer='Strong as iron and soft as wool.', level1='You\'re dressed for the road.', sheepfold='The sheep are safe. The town can walk on.', level3='Sharp and fast. I like it.', quarry='No more eaten carts! We walk on.', whistle='He likes you. He will come when you call.',
                           lake='My house! It\'s a bit wet, but it\'s mine.', maxed='Better than flowers. I said so.', bait='It looks just like our town. So small!', giant='He is down. The road is ours again!', portal='White as snow. That\'s one piece.', trial='You never stopped once. Good.',
                           stew='You can run all day with that. Take four more.', field='Bread for everybody! Take this soil.', luggage='They stand still now. Take this, nobody will ask for it.'),
    'sleeping_kingdom': dict(map='Now you know both sides. There\'s a bed for you.', cloth='Dream Cloth! I haven\'t seen any in years.', set='Soft and strong. Just right.', mill='You caught it! It was even bigger than I said.', needles='My needles were worth it.', tower='It\'s quiet. I can hear the birds.', shine='I can see myself in it.',
                             gatehouse='The gate is free. They sleep now.', maxed='Now you look like a king.', pillow='So soft. I almost fell asleep on it.', king='He sleeps. Good night, everybody!', portal='Sand from a king. That\'s one piece.', trial='I heard you from up here!',
                             fish='It really looks like a pillow! The rod is yours.', milk='No more holes. Take some lavender home.', pine='You climbed it! I only looked at it.'),
    'bone_orchard': dict(welcome='Don\'t worry. He doesn\'t need it any more.', iron='You look like one of us now.', wheels='They crush everything. Mind your fingers.', boars='Quiet at last. My peas say thank you.', soil='Look how it grows!', better='Armor out of a garden. Who would have thought?', skull='A bridge that grows! And no more grubs.',
                         pit='You held your breath long enough. Well done.', maxed='Tooth, tusk and shell. It can\'t get any better.', dinner='It smells wonderful. I hope he likes it.', giant='He fell over like a tree. We\'re safe.', portal='That\'s one piece of the Sky Portal.', trial='You didn\'t need your weapon once.',
                         soup='Nine bowls for us, three for you.', jam='Sweet! Here, take some bees home.', water='They needed that. This soil is for you.', robin='He always looks in the right place, that bird.'),
    'borrowed_moon': dict(map='Now you won\'t float away.', blue_fire='Blue and hot. Come back when your bucket is empty.', gear1='Light as a feather, hard as iron.', farm='No more crowing at midnight. Thank you!', gear2='Heavy enough. Now it hits.', tunnels='It\'s quiet under my bed.', springs='Three, two, one! You\'re higher than I ever was.',
                          harbour='The old whale swims again. Look at it!', maxed='I have nothing better on this moon.', little_earth='It looks just like home. He will want it.', thief='The moon belongs to everybody again!', portal='One piece of the Sky Portal. It glows!', trial='You never touched the ground!',
                          pie='Heavy and good. Take three more.', field='Potatoes in dust. I told you it works.', lamps='They don\'t bite any more. Take these cakes.'),
    'seventh_expedition': dict(map='Now you know where the camps are.', wrecks='New out of old. That\'s how we do it here.', padding='Dents are gone. Straw is in.', fort='It hit back? Then it was a good lesson.', gearbox='One part, many machines. Well done.', crane='Both cranes? In one day?', chains='Strong chains. Good.',
                               rope_fort='You crossed the fire! I saw all of it.', maxed='I would wear that myself.', drum='BOOM! What a drum!', machine='It\'s over. Nobody has to fight any more.', portal='That\'s one piece of the Sky Portal.', drill='You stayed in the circle. Good.',
                               soup='You get a bowl from me every day.', dogs='They like you. Now three will come.', camps='All six? Then these are yours.', potatoes='Hard enough! Take the rest, nobody can eat them.'),
    'false_heaven': dict(map='Good. Now stay away from the edge.', metal='Harder than stone. Hear how it rings?', ready='You\'re ready for the stairs.', banquet='The music has stopped. We can sleep.', vault='The vault is open again. My spoons!', wire='Pull on it. It doesn\'t break.', wings='You fly better than the birds here.',
                         tower='He is back with me. Thank you.', maxed='That\'s my best work.', bell='A bigger bell than the one up there.', queen='The sky is free. Thank you, friend.', portal='The way to the palace. Be careful there.', trial='Ten in a row. Perfect.',
                         pie='Sour, but good! Plant these bushes at home.', ray='It didn\'t break! Keep it. You\'re the better fisher.', box='My box! Take the thread, I have enough.', lions='The hedge is only a hedge again.'),
    'empty_throne': dict(map='The biggest map I ever drew.', gold='Royal Gold. My hands are shaking a little.', ruby='Red as it should be. Now I can paint again.', puppet='You never fight alone now.', coach='It stands still. Take the springs.', sky='Both of them? Then sit down and eat.', roads='Two fewer. I\'m getting too old for this.',
                         night='The lamps burn again. Thank you.', maxed='There\'s nothing better in any world.', crown='It fits a king. Now go and find him.', king='He is gone. The throne is empty, and so it should be.', throne='You have finished everything. I\'m proud of you.', trial='Never the same twice. That\'s a master.',
                         soup='It still laughs at me! You eat for free here.', geese='Five in a row! Take these feathers.', chandeliers='They hang where they belong. These are for your home.'),
    'gate4': dict(door='THREE NEW DOORS. TAKE A COAT.'), 'gate5': dict(door='THE DOOR GOES UP. HOLD ON TIGHT.'),
}
IDLE = {
    'firstmark': dict(bram='Eat first, then fight.', marta='If it\'s too dull, bring it to the forge.', tolly='Every lit lamp is a place you can travel to.', joan='All quiet at the gate.', hettie='Water them every day and they grow.'),
    'museum': dict(winnie='Hot soup, dear? I sell seeds too.', dora='Mind the wet floor.', otto='Tick, tock. All as it should be.', rob='I keep an eye on the yards.', lew='A ferry without a sea. At least it\'s dry.'),
    'workshop': dict(spare='I COOK. I SELL FOOD AND SEEDS.', huff='Puff. The fire is hot.', bert='No birds today. I do my job.', hal='The crane is ready when you are.', margie='Don\'t touch it, it\'s still wet.'),
    'buried_sun': dict(oda='Come closer, it\'s warm here.', ruth='Hot metal first, then talk.', marn='The pot is never empty. I sell seeds too.', tam='Quiet, please. People are reading.', wim='I\'m the oldest one here. I have time.', hob='Take a light if you go down.'),
    'last_migration': dict(rolf='The town never stays long. Look at your map.', gerda='Hold on, we may walk any minute.', lina='If it has wheels, I can fix it.', dob='Hot food for the road. I sell seeds too.', wen='A good Walker finds the way alone.', perrin='Is this your suitcase? No? Pity.'),
    'sleeping_kingdom': dict(mabel='Long night? I sell hot food and seeds.', barnaby='Good cloth needs time.', tibby='I can see everything from up here.', augusta='Smell that? Lavender.', percy='Psst. They are biting.'),
    'bone_orchard': dict(vetch='Good soil makes good armor.', quin='Bone, iron and a big hammer. That\'s all I need.', barney='My pumpkins are bigger than my barn.', teasel='Try my pumpkin soup! I sell seeds too.', tansy='Careful, it\'s glass.'),
    'borrowed_moon': dict(pim='I can jump over my own house!', corr='Mind the hammer. It flies far up here.', ster='The sea stands still, but the fish don\'t.', joss='Potatoes grow in anything. I sell food and seeds.', ines='Office hours are from nine to nine.'),
    'seventh_expedition': dict(tib='Nobody fights under the white flag.', greta='Broken? Good. I can use it.', olga='Food is ready. I sell seeds too.', pike='Boom, boom, boom!', sandy='I see all six camps from up there.', nibbs='Stand up straight!'),
    'false_heaven': dict(patience='Don\'t stand so close to the edge.', clement='Listen to how it rings.', tuck='Fresh from the oven! I sell seeds too.', comfort='It\'s good to have him back.', verity='Again! And faster.', loft='One day I\'ll catch the big one.'),
    'empty_throne': dict(bess='Roast chicken? I sell seeds too.', marta='A forge is a forge. Even in a palace.', tolly='I got lost only twice today.', nora='In my day we had only one king.', phyllis='Ten lamps, and one of me.', basil='I paint the hedge green. Nobody notices.'),
}
FIGURE = {('empty_throne', 'marta'): ('firstmark', 'marta')}  # nobody in the world has this figure yet, so it is copied


def full(i, ns): ns, _, i = (i if ':' in i else f'{ns}:{i}').partition(':'); i = f'{ALIAS.get(ns, ns)}:{i}'; return SAME.get(i.split('*')[0], i.split('*')[0]) + ('*' + i.split('*')[1] if '*' in i else '')
def give(text, ns): return [x if x == 'bees' or x.startswith(('signal:', 'flag:')) else full(x, ns) for x in text.split()]
def world_of(ns): return 'workshop' if ns.startswith('gate') else ns


def who(ns, plan, npcs):
    """Person of the plan -> id in the game: somebody with this id in the world's file, else whoever has the figure."""
    out = {}; W = plan['worlds'][ns]
    for p in W['people']:
        was = p['was'].split(', from')[0]; old = [n['id'] for n in npcs if n.get('was', n['name']) in (p['was'], was, p['name'])]
        out[p['id']] = f'{ns}:{p["id"]}' if any(n['id'] == f'{ns}:{p["id"]}' for n in npcs) or not old else old[0]
    return out


def quests(ns, plan, ids):
    """All quests of a world, ready for the game."""
    W = plan['worlds'].get(ns) or plan['gates'][ns]; G = lambda t: t.get(ns, {}); L = plan['layer']; out = []; mains = [q['id'] for q in W['quests'] if q['kind'] == 'main']
    raws = {r['id']: r['where'] for r in W['raws']}; places = {p['id'] for p in W['places']}; foes = {}
    for p in W['places']: [foes.setdefault(f'{ns}:{f}', p['id']) for f in p['foes']]
    def pin(w):
        k, _, i = w.split('*')[0].split('|')[0].partition(':')
        if k == 'won' or k in ('chest', 'place'): return i
        if k == 'kill': return f'{ns}/{foes[i]}' if i in foes else ''
        if k == 'in': return 'workshop/house'
        if w == 'last_migration:town': return 'last_migration/yonder'
        if k == 'got': return f'{ns}/{raws[i]}' if raws.get(i) in places else ''
        return ''
    def said(text):
        """The place a task names. Never a person: whoever has nothing to say gets no light. story/Ways.java finds the table, the machine, the forge or what is missing."""
        for p in sorted(W['places'], key=lambda p: -len(p['name'])):
            if p['name'].removeprefix('The ') in text: return f'{ns}/{p["id"]}'
        return ''
    for q in W['quests']:
        many = dict(x.split('*') for x in [full(G(MANY)[q['id']], ns)]) if q['id'] in G(MANY) else {}; steps = []
        for n, t in enumerate(q['tasks'], 1):
            at = f'{q["id"]} {n}'; more = G(TASKS).get(at, ''); want = {}
            for d in [] if more and not more.startswith('+') else t['done']:
                if d.startswith('beat:'): want[f'won:{ns}/{d[5:]}'] = 1
                elif q['id'] == 'storage': want[f'craft:{d}|made:{d}'] = 1
                elif d == ns + ':world_map': want['mapped:' + ns] = 1
                elif d == 'armor1': want.update({f'got:{ns}:set_{x}': 1 for x in ('helmet', 'chest', 'legs', 'boots')})  # the level begins with the first piece
                elif ':' not in d: k = d.rstrip('12345'); want[f'{k}:{ns}'] = max(want.get(f'{k}:{ns}', 0), int(d[len(k):]))
                else: d = full(d, ns); want[f'got:{d}'] = int(many.get(d, 1))
            for m in more.lstrip('+ ').split(): i, _, k = m.partition('*'); want[i] = int(k or 1)
            assert want, f'{ns}:{at} has nothing to wait for'
            want = [f'{k}*{v}' if v > 1 else k for k, v in want.items()]; first = want[0]
            s = dict(id=str(n), text=t['text'], goal='have:' + first[4:] if first.startswith('got:') else 'signal:' + first.split('*')[0].split('|')[0], want=want, pin=G(PINS).get(at) or said(t['text']) or next(filter(None, map(pin, want)), ''))
            if q['id'] == 'storage': s['items'] = t['done']
            if at in G(TALK): say, ask = G(TALK)[at]; s.update(say=say or q['says'], ask=[dict(text=a, do=do, when=w[0] if w else {}) for a, do, *w in ask], pin=ids[q['by']])
            if at == 'class 3' and ns == 'firstmark': s['pin'] = 'firstmark:well'
            steps.append(s)
        k = mains.index(q['id']) if q['kind'] == 'main' else -1
        after = [f'{ns}:{mains[k - 1]}'] if k > 0 else [] if k == 0 else [f'{ns}:{G(OPEN).get(q["id"], mains[min(1, len(mains) - 1)])}']
        if ns.startswith('gate'): after = [f'{w}:portal' for w in plan['order'] if L[w] == int(W['layer'])]
        e = dict(id=f'{ns}:{q["id"]}', name=q['name'], cat={'side': 'world'}.get(q['kind'], q['kind']), giver=ids[q['by']], why=q['says'], steps=steps, before=give(G(BEFORE).get(q['id'], ''), ns), reward=give(G(AFTER).get(q['id'], ''), ns), gives=q['gives'], after=after, thanks=G(THANKS)[q['id']], points=q['points'], xp=q['xp'])
        if q['id'] == 'storage': e['pulls'] = 1
        if q['id'] in G(EVER): a, x, cost = G(EVER)[q['id']]; e['ever'] = dict(text=a, item=full(x, ns), cost=full(cost, ns) if cost else '')
        if q['id'] in G(ALONE): e['alone'] = True
        out.append(e)
    return out


# --- what story/Ways.java can lead to in a town ---------------------------------------------------------------------------
STANDS = {'worldkeepers:forge'} | {f'minecraft:{x}' for x in ('crafting_table', 'furnace', 'blast_furnace', 'smoker')} | {f'farmersdelight:{x}' for x in ('cutting_board', 'cooking_pot')} | {'sleeping_kingdom:dream_fire'} | {
    f'create:{x}' for x in ('millstone', 'mechanical_press', 'encased_fan', 'basin', 'mechanical_mixer', 'mechanical_saw', 'blaze_burner', 'mechanical_crafter', 'item_drain', 'spout', 'deployer', 'crushing_wheel')}


def town(GEN, d):
    """Where tables, machines and some marks stand in the town of a world, measured from the middle of its building."""
    build = d['world'].get('arrival') or ''; site = next((s['id'] for s in d['sites'] if build in (s['id'], s.get('build'))), None); f = GEN / f'wk/builds/{build.replace(":", "/")}.wkb'
    if not site or not f.exists(): return None
    raw = gzip.decompress(f.read_bytes()); n = int.from_bytes(raw[:4], 'big'); h = json.loads(raw[4:4 + n]); sx, sy, sz = h['size']; bx, by, bz = h['base']; cells = array.array('H'); cells.frombytes(raw[4 + n:4 + n + 2 * sx * sy * sz]); out = {}
    if sys.byteorder == 'big': cells.byteswap()
    air = {0} | {i for i, p in enumerate(h['palette'], 1) if p.split('[')[0] in ('minecraft:air', 'minecraft:cave_air')}
    for v, p in enumerate(h['palette'], 1):
        name = re.split(r'[\[\t]', p)[0]; i = -1
        while name in STANDS:
            try: i = cells.index(v, i + 1)
            except ValueError: break
            x, z, y = i % sx, i // sx % sz, i // (sx * sz); near = [(x + a, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= x + a < sx and 0 <= z + b < sz]
            # Somebody has to be able to stand in front of a table.
            if name.startswith('minecraft:') and not any(cells[(y * sz + c) * sx + a] in air for a, c in near): continue
            out.setdefault(name, []).append([x - bx, y - by, z - bz])
    for m in h['marks']:
        if m['k'].split(':')[0] in ('enchanting', 'waystation', 'find'): out.setdefault(m['k'], []).append([m['p'][0] - bx, m['p'][1] - by, m['p'][2] - bz])
    return dict(site=site, stands=out)


def tied(when): return any(k.endswith((':resolution', ':ending')) or k.startswith(('quest:', 'links:')) or k == 'overworld:road' for k in when)


def patch(GEN, write):
    """Puts the quests and people of the plan into the finished files of all worlds. What hung on votes and old quests goes out."""
    f = GEN / 'wk/plan.json'
    if not f.exists(): return
    plan = json.loads(f.read_text()); done = {}
    for ns in [*plan['order'], 'links']:
        f = GEN / f'wk/{ns}.json'
        if f.exists(): done[ns] = json.loads(f.read_text())
    every = {ns: who(ns, plan, d['npcs']) for ns, d in done.items() if ns != 'links'}
    for ns, d in done.items():
        d['votes'] = []; d['changes'] = [c for c in d['changes'] if not tied(c['when'])]; lang = GEN / f'assets/{ns}/lang/en_us.json'; L = json.loads(lang.read_text())
        for n in d['npcs']: n['talk'] = []
        if ns != 'links': d['town'] = town(GEN, d)
        if ns == 'links': d['quests'] = []
        else:
            ids = every[ns]; have = {n['id']: n for n in d['npcs']}; d['quests'] = quests(ns, plan, ids)
            if ns == 'workshop': d['quests'] += [q for g in plan['gates'] for q in quests(g, plan, ids)]
            for (w, p), (w2, p2) in FIGURE.items():
                if w == ns and ids[p] not in have and w2 in done:
                    n = dict(next(x for x in done[w2]['npcs'] if x['id'] == f'{w2}:{p2}'), id=ids[p], shop=[], talk=[]); d['npcs'].append(n); have[ids[p]] = n
                    a, b = (GEN / f'assets/{x}/textures/entity/{y}.png' for x, y in ((w2, p2), (ns, p))); write(b, a.read_bytes())
            for p in plan['worlds'][ns]['people']:
                n = have.get(ids[p['id']])
                if not n: continue
                n.setdefault('was', n['name']); n.setdefault('tips', n['idle']); n.update(name=p['name'], job=p['job'][:1].upper() + p['job'][1:], idle=[IDLE[ns][p['id']]], plan=p['id'], where=p['where']); L[f'entity.{ns}.{ids[p["id"]].split(":")[1]}'] = p['name']
        write(GEN / f'wk/{ns}.json', json.dumps(d, ensure_ascii=False, separators=(',', ':'))); write(lang, json.dumps(L, separators=(',', ':')))


def check(GEN):
    """Every id that is asked for or given has to exist: in the plan, in our content, or in a mod the designers listed."""
    plan = json.loads((GEN / 'wk/plan.json').read_text()); D = {ns: json.loads((GEN / f'wk/{ns}.json').read_text()) for ns in json.loads((GEN / 'wk/index.json').read_text())}; bad = []
    items = set(plan['names']) | {i['id'] for d in D.values() for k in ('items', 'blocks', 'accessories') for i in d.get(k, [])} | set(SAME.values()); mobs = {m['id'] for d in D.values() for m in d['mobs'] + d['npcs']}
    for m in (GEN.parents[2] / 'design/mods').glob('*.json'):
        if not m.name.startswith('have_') and isinstance(j := json.loads(m.read_text()), dict): items |= {f'{m.stem}:{k}' for k in j}
    n = 0
    for ns in [*plan['order'], *plan['gates']]:
        ids = who(world_of(ns), plan, D[world_of(ns)]['npcs']); W = plan['worlds'].get(ns) or plan['gates'][ns]; Q = quests(ns, plan, ids); n += len(Q); keys = {q['id'] for q in W['quests']}
        for t in (TASKS, PINS, MANY, BEFORE, AFTER, EVER, TALK, ALONE, OPEN): bad += [f'{ns}: no quest {k!r}' for k in t.get(ns, {}) if k.split()[0] not in keys]
        if ns in plan['worlds']: bad += [f'{ns}: nobody is {i}' for i in ids.values() if i not in mobs and (ns, i.split(':')[1]) not in FIGURE] + [f'{ns}: {p["id"]} has no idle line' for p in W['people'] if p['id'] not in IDLE[ns]]
        for q in Q:
            for x in q['before'] + q['reward'] + [w[4:] for s in q['steps'] for w in s['want'] if w.startswith('got:')] + [a[5:] for s in q['steps'] for o in s.get('ask', []) for a in o['do'] if a.startswith('give:')] + [v for v in (q.get('ever') or {'item': ''}).values() if ':' in v]:
                if ':' in x and not x.startswith(('signal:', 'flag:')) and x.split('*')[0] not in items: bad.append(f'{q["id"]}: no item {x}')
            for s in q['steps']: bad += [f'{q["id"]}: no creature {w}' for w in s['want'] if w.startswith('kill:') and w[5:].split('*')[0] not in mobs]
            if q['reward'] == [] and 'ever' not in q and q['cat'] == 'world': print(f'note: {q["id"]} gives nothing by itself: {q["gives"]}')
    print('\n'.join(bad) or f'{n} quests, everything exists'); return not bad


NEEDS = {
    'workshop': ['find:house_room three times: at the forge, in the kitchen, in the machine room', 'find:giant_pencil at each of three Giant Pencils on the Paper Islands'],
    'buried_sun': ['four chests in the Winter Garden (place winter_garden)'], 'sleeping_kingdom': ['a chest on top of the Tall Pine (place pine), only there in the dream'],
    'bone_orchard': ['find:garden_bed at four beds in the Village Gardens, they count when somebody waters them', 'three hidden chests in the Rib Hills (place rib_hills)'],
    'borrowed_moon': ['find:pims_roof on the roof of the house of Pim'], 'seventh_expedition': ['a chest in each of the six army camps (place army_camps)', 'the War Dog Horn calls three dogs instead of two for a player with Keeper flag seventh_expedition:three_dogs'],
    'false_heaven': ['find:attic_chest at the chest in the attic of the Sewing House'], 'empty_throne': ['find:pond at the pond in the Palace Garden. Queue Geese follow by themselves while the quest is open'], 'firstmark': ['a chest on top of every Broken Watchtower (place watchtower)'],
}
OLD = r'Votes\.|story\.Papers|Papers\.stacks|questState|Quests\.(start|state|MOVES|DETOUR|wanted)|Hooks\.STEPS|Rescue\.add|:resolution|"resolution"|overworld:road|:ending'


def todo(GEN, ns):
    """Everything the author of a world has to do for the quests."""
    plan = json.loads((GEN / 'wk/plan.json').read_text()); ids = who(ns, plan, json.loads((GEN / f'wk/{ns}.json').read_text())['npcs']); root = GEN.parents[2]
    print(f'{ns}: put these people where the plan says. Name, job, talk and quests come from the plan by themselves, a new figure only needs npc(id, name, look=...)')
    for p in plan['worlds'][ns]['people']: print(f'  npc:{ids[p["id"]].split(":")[1]:14} {p["name"]}, {p["job"]}: {p["where"]}')
    print('marks:', *NEEDS.get(ns, ['none']), sep='\n  ')
    print(f'delete in content/{ns}_people.py: every quest(, vote(, change( that hangs on a vote or a quest, talk= and shop= of everybody, people who are not in the list above, collect(, items that only an old quest used')
    java = ''.join(w.capitalize() for w in ns.split('_'))
    for f in sorted((root / 'src/main/java/dev/worldkeepers/worlds').glob(f'{java}*.java')):
        hits = [str(n) for n, l in enumerate(f.read_text().split('\n'), 1) if re.search(OLD, l)]
        if hits: print(f'delete in {f.name}, lines about old quests, votes and papers: {", ".join(hits)}')


if __name__ == '__main__':
    G = Path(__file__).resolve().parents[1] / 'src/main/generated'
    def write(p, c): p.parent.mkdir(parents=True, exist_ok=True); b = c if isinstance(c, bytes) else c.encode(); p.exists() and p.read_bytes() == b or p.write_bytes(b)
    a = sys.argv[1:2]
    if a == ['check']: sys.exit(0 if check(G) else 1)
    if a == ['patch']: patch(G, write)
    elif a == ['todo']: todo(G, sys.argv[2])
    else: print(__doc__)
