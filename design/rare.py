"""rare.py   the 81 extra weapons of the game (mods/rare.json), beside the sets, and the one way to get each of them. No levels: one fixed strength, that of the set of their world at level 1. What counts is the gimmick. check.py reads it, page.py shows it.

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
        ('good_ladle', 'The Soup Ladle', 'Every third swing stuns. The skill pours hot stew around you. It burns enemies while healing and feeding you and your friends.', 'quest', 'pie'),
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
        ('house_brush', 'The Giant Paintbrush', 'Swings leave paint. Blue slows, red burns, yellow makes you fast. The skill sets all the paint off at once.', 'boss', 'painting'),
        ('other_down', 'The Upside-Down Spear', 'The skill lets you fall up for three seconds. Stab down from above and land hard. Hits from above deal half again as much damage.', 'chest', 'toy_dump'),
        ('exactly_one_ruler', 'The Long Ruler', 'Use the skill to dash up to 16 steps straight ahead, cutting everyone in your path.', 'craft', '', ('GP /PLP/ PB', dict(G='graphite', P='pine_board', L='pencil_lead', B='black_steel'))),
        ('night_shift:first_pencil', 'The Giant Pencil', 'Every swing leaves a line in the air. The skill makes all lines cut at the same time.', 'quest', 'pencils'),
    ],
    buried_sun=[
        ('night_lantern', 'The Night Lantern', 'The skill creates a circle of light for eight seconds. It heals friends and hurts and slows enemies.', 'boss', 'temple'),
        ('last_door', 'The Ice Door', 'The skill slams the door. An icy blast hits everyone in front of you and leaves a wall of cold. Block just in time to freeze the enemy.', 'boss', 'kings_stair'),
        ('shift_nine_drill', 'The Drill Spear', 'The skill drills 18 blocks forward through everyone. Hits on the same enemy get stronger, up to half again as much damage.', 'boss', 'mines'),
        ('night_shift:ring_of_doors', 'The Throwing Keys', 'Every key you throw leaves a door. The skill takes you to the newest door, if it is close enough, and hurts everybody there.', 'boss', 'library'),
        ('first_match', 'The Giant Match', 'The skill lights a little sun where you look. It burns everybody near it for four seconds, then it goes out with a bang.', 'craft', '', (' F /ERE/ E ', dict(F='fire_glass', E='embersteel', R='reading_lamp'))),
        ('kettle', 'The Tea Kettle', 'Every third swing sets nearby enemies on fire. The skill sends five hot fountains ahead to launch enemies into the air.', 'quest', 'supper'),
        ('forty_throat', 'The Eel Cannon', 'Every fourth shot is an eel. Use the skill to launch yourself up to 30 blocks where you\'re aiming and hurt enemies there.', 'trade', 'wim', ([('wick_eel', 2), ('boiler_carp', 2)], 'My cannon needs fish to fire. Bring me four good ones and it\'s yours. I\'m too old to get shot out of a cannon.')),
    ],
    last_migration=[
        ('strike_out', 'The Red Line', 'The skill draws a red line on the ground. A moment later, it hits anyone standing on it.', 'boss', 'bide'),
        ('follow_me', 'The Goat Bell', 'Every swing rings and pulls enemies closer. The skill sends a herd of goats running ahead that throws enemies into the air.', 'boss', 'sheepfold'),
        ('fourth_wheel', 'The Cart Wheel', 'It rolls through everyone and comes back. Use the skill to ride it for two seconds and hurt enemies in your path.', 'boss', 'quarry'),
        ('back_door', 'The House Door', 'The skill opens two doors: you go in here and come out over there. Wind hits everybody between them.', 'boss', 'heel_lake'),
        ('toll_bar', 'The Toll Gate Hammer', 'Every third swing costs one Copper Mark and hits twice. A kill gives your marks back. The skill puts up a bar that pushes enemies back for five seconds.', 'chest', 'toll_house'),
        ('loose_ends', 'The Thread Knives', 'Cut up to five enemies to tag them with threads. The skill takes you to each for one more hit, then brings you back.', 'craft', '', ('S S/HPH', dict(S='shepherd_shears', H='hook_strap', P='coat_patch'))),
        ('one_lamp_too_many', 'The Fishing Lamp', 'The skill hangs up a lamp that pulls enemies close. Then a giant mouth comes out of the ground and bites them.', 'quest', 'stew'),
        ('events:the_last_peg', 'The Tent Hammer', 'The skill strikes where you aim, up to ten blocks away. Enemies fly up and land dizzy.', 'quest', 'luggage'),
    ],
    sleeping_kingdom=[
        ('lights_out', 'The Dark Bell', 'The skill makes it dark around you: enemies get sleepy and blind for five seconds. Your first hit on each of them does triple damage.', 'boss', 'kings_house'),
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
    ],
    borrowed_moon=[
        ('good_rod', 'The Weighing Staff', 'The skill hits everyone nearby and restores some of your health. The less health you have, the harder it hits.', 'boss', 'tall_office'),
        ('weathercock', 'The Rooster Spear', 'You hit twice as hard in midair. The skill lets out a crow that launches you and everyone nearby, hurting and stunning enemies.', 'boss', 'farm'),
        ('stapler', 'The Stapler', 'The skill staples up to five enemies together for ten seconds. Shoot one of them, and the others get hurt too.', 'boss', 'tunnels'),
        ('anchor_four', 'The Ship Anchor', 'The skill throws the anchor. It pulls small enemies to you and you to big ones. Then a wave hits.', 'boss', 'harbour'),
        ('pocket_moon', 'The Pocket Moon', 'The skill releases a small moon. It circles you, dragging enemies along and hurting them. After four seconds it bursts.', 'chest', 'crack'),
        ('last_cut', 'The Square Cutter', 'The skill cuts a square out of the ground in front of you. Enemies on it fly up, then they crash down and get badly hurt.', 'craft', '', ('MMC/MSM/ H ', dict(M='staple_iron', C='chain_link', S='polished_moonstone', H='hawser'))),
        ('night_shift:time_puncher', 'The Time Stamp', 'Each hit stamps an enemy. After twelve stamps, it takes twelve more hits. The skill hits everyone nearby, harder with each stamp.', 'trade', 'ines', ([('polished_moonstone', 2), ('kite_herring', 2)], 'Bring me two shiny stones for my desk and two fish for lunch. The stamp\'s yours. I quit anyway.')),
    ],
    seventh_expedition=[
        ('governor', 'The Iron Ball Flail', 'Use the skill to surround yourself with iron balls for five seconds. They hurt enemies and you can\'t be pushed. Then you hit hard straight ahead.', 'boss', 'machine_hall'),
        ('crossbar', 'The Post Hammer', 'The skill plants a post. You take much less damage for six seconds. Then the post hits nearby enemies harder the more damage you took.', 'boss', 'training_fort'),
        ('both_sides', 'The Crane Fists', 'The skill grabs two enemies and slams them together. If there\'s only one, it tosses that enemy up and hits hard.', 'boss', 'crane_yard'),
        ('line_six', 'The Signal Crossbow', 'The skill fires a flare and a rope pulls you back. Shots rain down on everyone near the flare.', 'boss', 'rope_fort'),
        ('seventh_chair', 'The Folding Chair', 'Every third hit makes an enemy sit down. The skill makes everybody near you sit down for three seconds, and you heal.', 'chest', 'no_mans_land'),
        ('ibid', 'The Book of Answers', 'The skill sends the hardest hit you took back at everyone in front of you. The more it hurt, the harder it hits.', 'craft', '', ('SAS/ B / S ', dict(S='battle_sulfur', A='army_coat', B='mc:book'))),
        ('twelfth_coat', 'The Coat Sword', 'The skill calls six empty army coats. They stand beside you and shoot three times where you look.', 'quest', 'camps'),
    ],
    false_heaven=[
        ('ninth_turn', 'The Lock Sword', 'Heavy hits turn a key. The ninth links nearby enemies so they share damage. The skill links five in front of you.', 'boss', 'white_dome'),
        ('absent_friends', 'The Party Glasses', 'After a kill, you throw three glasses at once on your next throw. The skill forces enemies to drink, hurting them and healing you and your friends.', 'boss', 'banquet'),
        ('not_yet', 'The Waiting Bow', 'Arrows stop in the air and hurt whoever walks into them. The skill makes them all fly at your enemy. With none waiting, it makes five.', 'boss', 'vault'),
        ('knell', 'The Echo Hammer', 'Every swing hits twice. The skill puts a bell over you: for three seconds nothing hurts you. Then it rings and hits everybody near you.', 'boss', 'bell_tower'),
        ('running_stitch', 'The Needle Spear', 'It sews enemies together, and they share the pain. The skill pulls all of them to one spot and hurts them.', 'chest', 'sewing_house'),
        ('four_all', 'The Bouncing Ball', 'The ball bounces between enemies five times, hitting harder with each bounce. The skill fires five balls at once.', 'craft', '', ('MMW/ RS', dict(M='bell_metal', W='halo_wire', R='sky_cloth', S='stone_feather'))),
        ('high_five', 'The High Five', 'The third hit bats an enemy away like a ball. The skill drops a giant hand where you look: it hurts and stuns everybody there.', 'quest', 'trial'),
    ],
    empty_throne=[
        ('first_line', 'The Chalk Sword', 'Every hit leaves a chalk line that hits once more. The skill draws a road through the air and carries you up to 24 blocks.', 'boss', 'chair_hall'),
        ('paper_dart', 'The Paper Plane', 'The higher you are, the harder it hits, up to double damage. Use the skill to glide far and land softly.', 'boss', 'puppet_theatre'),
        ('best_umbrella', 'The Storm Umbrella', 'Crouch to take a third less damage. The skill puts a storm cloud over an enemy for eight seconds. Rain slows them down and lightning hurts them.', 'boss', 'coach_house'),
        ('plumb_hammer', 'The Flat Hammer', 'Stand still for a moment, and your next hit also hurts enemies close by. The skill slams everybody near you flat to the ground.', 'boss', 'court_sky'),
        ('which_door', 'The Door Knives', 'Every fourth stab hits again from behind. The skill moves you behind the enemy you\'re aiming at or eight blocks forward.', 'boss', 'court_roads'),
        ('long_snuffer', 'The Lamp Scythe', 'Kills leave lights that slow enemies. The skill hangs a light over three enemies, then puts out all the lights to deal damage.', 'boss', 'court_night'),
        ('worldkeepers:makers_mark', "The Smith's Hammer", 'Each hit in a row gets stronger, up to ten. A miss resets the count. The skill drops a hammer and marks enemies. Hit them to heal.', 'trade', 'marta', ([('gilt_lead', 3), ('crown_ruby', 1), ('firstmark:firstmark_steel', 1)], 'You made your first steel in my smithy. Now I\'ll make you something: my own hammer with royal gold on it.')),
    ],
)
KINDS = ('boss', 'chest', 'craft', 'quest', 'trade')


def full(w, i): return i if ':' in i else f'{w}:{i}'


def of(w):
    """[dict] of one world. r is a recipe like in plan.py, wants is [[thing, how many]]."""
    plan.cur = plan.WORLDS[w]; out = []
    for i, name, does, way, where, *more in RARE[w]:
        x = dict(id=full(w, i), name=name, does=does, way=way, where=where, was=OLD[full(w, i)][0], kind=OLD[full(w, i)][1])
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
            if n != bool(p['boss']): bad.append(f'{w}: {p["boss"] or p["id"]} drops {n} extra weapons, every boss has exactly one')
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
