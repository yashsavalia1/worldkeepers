"""What Comes Along: raids, a fair, hunts and rare weather. What they do: src/main/java/dev/worldkeepers/events, how: docs/events.md."""
import paint, wk
from wk import *
W = world('events', 'What Comes Along', act=0)

ART = dict(  # 0-5 tones of the first colour, a-f of the second, A-F of the third
    sack="....ED......|....DED.....|...5DE4.....|...54443....|..5544433...|.555444433..|.55eed4443..|5554eed44433|55544ede4433|5554444d4433|.5444444333.|..33333322..",
    slip="..FF........|.555FF5555..|.5444444445.|.54aa4aa445.|.5444444445.|.54aaaa4445.|.5444444445.|.54a4aaa445.|.5444444445.|.5444444E45.|.544444E4E3.|.4333333333.",
    fair_ticket="............|.4544544544.|5555555555 4|5eeeeeeeee44|5e55F55F5e43|54e5FFFF5e44|5e55F55F5e43|5eeeeeeeee44|.5555555554.|.4344344344.|............",
    throw_ball="............|....5555....|..55f55544..|.55f5555444.|.5eeeeeeee4.|5eEeEeEeEed4|5eeeeeeeedd4|.5554444443.|.5544444433.|..44444333..|....3333....|............",
    candy_floss="...55f55....|..5f555554..|.5555f55444.|.55f5555544.|55555554f443|.55f55544443|.5555544433.|..44444433..|.....ee.....|.....ed.....|.....ed.....|.....d......",
    toffee_turnip="......ee....|......e.....|....55f5....|...5ff5544..|..5f555444..|..55554443..|..FFFFFFEE..|..FF44F433..|...443F33...|....4433....|.....43.....|......3.....",
    hot_nuts="............|...54.54....|..5434f443..|.54f45445f3.|.eeeeeeeeee.|.edededededd|..eEEEEEEd..|..edEddEdd..|...eEEEEd...|...eddddd...|....eddd....|............",
    warm_flake="......F.....|..F...f...F.|...F.fF.F...|....5ff4....|.FF5f55f4FF.|...ff55ff...|Ff5555554ffF|...ff54ff...|.FF4f44f3FF.|....4ff3....|...F.fF.F...|..F...f...F.",
    lost_ribbon=".55.........|.554....55..|..554..5544.|...554554.43|....5544...4|....444.....|...e444f....|..ee..44f...|.ee....44f..|.e......44f.|........444.|.........44.",
    up_feather=".....5......|....555.....|...55f54....|...5f554....|..55f5544...|..5f55444...|..55f5444...|...5f544....|...55544....|....5e4.....|.....e......|.....e......",
    heel_flower="...55..55...|..5f5455f4..|..5555FE554.|...54FFE54..|..555EF5554.|..5f45544f4.|...44..44...|.....e......|..dd.e.dd..|..edde.dde..|....deed....|.....d......",
    dry_raindrop="......5.....|......5.....|.....554....|.....554....|....55444...|....5f444...|...55f4443..|...5f44443..|...5f44443..|...5444433..|....44333...|.....333....",
    quiet_glass="......F5....|.....F54....|.....5f4....|....F544....|....5f443F..|..F5f44435F.|..54F44354..|...5f4434...|...544443...|....4443....|....443.....|.....3......",
    evening_bloom=".....55.....|...5.55.5...|..555ff555..|..45fEEf54..|.55fEFFEf55.|.44fEFFEf44.|..45fEEf54..|..444ff444..|...4.44.4...|.....e......|...ddee.....|.....ed.....",
    balloon="....5555....|..55f55544..|.55ff555444.|.5ff5555444.|.5f55555443.|.5555554443.|..55544443..|...444433...|.....43.....|.....e......|......e.....|.....e......",
    third_cup="............|..eeeeeeee..|..5555f554..|..555f5544..|...55f544...|...5f5444...|...555443...|....5443....|....5443....|.....FE.....|....FFEE....|.....EE.....",
    stall_bell="..ee.ee.....|...eee......|.....54.....|....5544....|...5f5443...|...5f5443...|..5f554443..|..5f554443..|.eeeeeeeeed.|....DDC.....|.....C......|............",
)
for k, v in ART.items(): paint.ITEMS[k] = [r.ljust(12, '.')[:12].replace(' ', '.') for r in v.split('|')]; wk.ITEMS.add(k)

RED, CREAM, GOLD, TEAL, WOOD, SACK, IRON = '#c8403a', '#f2e6c8', '#e8b84a', '#3f9a92', '#8a6238', '#c9a878', '#7d8894'
WORLDS = 'buried_sun last_migration sleeping_kingdom bone_orchard borrowed_moon seventh_expedition false_heaven'.split()
SETTLED = ['keep', 'free', 'share', 'other']

# --- the town crier ---------------------------------------------------------------------------------------------------
item('slip', 'Slip from Effie Loud', 'slip', ['#f4ecd8', '#5a5048', '#c8403a'], 'Right click it to say yes, no or tomorrow to a raid on Firstmark. Capital letters, underlined twice.', kind='letter', use='slip', stack=1)
item('sack', 'Sack of Provisions', 'sack', [SACK, '#8a5a3a', '#6d9048'], 'Turnips, mostly. Firstmark has fought for less.', kind='curio')

NOW = 'events:now'
YES, LATER, NO, READY = 'signal:events:raid_yes', 'signal:events:raid_later', 'signal:events:raid_no', 'signal:events:raid_ready'
WHO = dict(  # who comes for the stores, and why
    firstmark='Big Hal and his lot. The cheese shop never opened, so they would like ours.',
    buried_sun='Folk from under the ice, with shovels. They are cold, and somebody told them we have a kitchen.',
    last_migration='Dogs off the road, and the big one behind them. They want everybody in one place, and all the food too.',
    sleeping_kingdom='Furniture, walking. It has heard there is a breakfast.',
    bone_orchard='Boars, and a very large sow in a hat of ribs. She can smell turnips from another world.',
    borrowed_moon='The Bailiff. He says our stores are three stones in arrears.',
    seventh_expedition='Twelve coats with nobody in them, marching in step. They call it a requisition.',
    false_heaven='Auditors. They would like to count our sacks somewhere else.')
def raid_talk(way):
    return [node(when={NOW: 'raid_soon', 'events:answer': 'yes'}, text=['Stay in the town. Hit whoever carries a sack until it falls, then walk over it.', 'If you like: barricades slow them down, night lamps make them shy, and nobody walks past a cake.'],
                 ask=[opt('Ring the bell. We are ready.', do=[READY]), opt('We have changed our minds.', do=[NO]), opt('Soon.')]),
            *[node(when={NOW: 'raid_soon', 'events:party': w}, text=[f'RAID! They want the nine sacks at the kitchen, the smithy and the market. {t}', 'Will you help? You get marks, Firstmark Steel and a found weapon or armour. If you say no, nothing happens.'],
                   ask=[opt('We will hold the stores.', do=[YES]), opt('Not today. Ask them to come tomorrow.', do=[LATER]), opt('No. Wave them off.', do=[NO])]) for w, t in WHO.items()],
            node(when={NOW: 'raid'}, text=['WHY ARE YOU READING?', 'They run for the gates with the sacks. Hit the one that glows, then walk over the sack!'], ask=[opt('Going!')])]

npc('effie', 'Effie Loud', 'Town crier, has lost her voice', voice=1.7, look=person('#e0a884', '#b8562e', '#2f5d8a', '#4a3a30', style='uniform', hat='tall', hair_style='bun'),
    idle=['(A slip: GOOD MORNING.)', '(A slip: LOUD IS MY NAME. IT WAS ALSO MY JOB.)', '(A slip: I SHOUTED FOR FORTY YEARS. IT RAN OUT ON A TUESDAY.)', '(A slip: PLEASE TAKE ONE.)', '(She rings a very small bell.)'],
    talk=[*raid_talk('crier'),
          node(when={NOW: 'fair'}, text=['The Nearly Fair is here! Look for the flags outside the wall.', 'They have never once finished setting up. It has not stopped them.'], ask=[opt('Where exactly?', do=['signal:events:where']), opt('I will go and look.'), opt('Ask them to move along.', goto='fair_away')]),
          node('fair_away', text=['Then the whole fair packs up, for everybody, and stays away for a good while.', 'Shall I really write that?'], ask=[opt('Yes. Send them on.', do=['signal:events:fair_no']), opt('No. Let them stay.')]),
          node(when={NOW: 'hunt'}, text=['Somebody is following those tracks, I hope. Is it you?', 'They grow cold, you know. So does your supper.'], ask=[opt('It is me.', do=['signal:events:where']), opt('Take the notice down again.', do=['signal:events:hunt_drop']), opt('On my way.')]),
          *[node(when={NOW: 'weather', 'events:weather': w}, text=t, ask=[opt('I will go and see.'), opt('Not today. Send it away.', do=['signal:events:weather_no'])]) for w, t in dict(
              firstmark=['Look up from the wall. There is a bow with nine colours in it.', 'I counted twice.'],
              buried_sun=['Go through to Stoke, quickly. It is snowing down there.', 'The flakes are warm. My cousin writes that you can put one in a jar.'],
              last_migration=['The Long Tailwind is blowing on the caravan road.', 'Everything anybody ever dropped there comes past again. Take a hat you do not like.'],
              sleeping_kingdom=['In the sleeping house the feathers are falling up.', 'Do not stand still too long. My cousin stood still.'],
              bone_orchard=['It is the Walking Hour in the orchard. They go home once in a while, the big ones.', 'Look for their shadows, and mind where a foot comes down.'],
              borrowed_moon=['It rains on the Borrowed Moon. Upwards.', 'Bring a bucket and hold it the other way round.'],
              seventh_expedition=['There is lightning over the Yard, and not a sound with it.', 'They say it is being polite. It is still lightning.'],
              false_heaven=['It is evening in Everwell. A long one, with colours.', 'Everybody is out on the steps in a coat. Go before somebody files a complaint.']).items()],
          node(text=['I am the town crier. I have no voice left, so I hand it out in writing.', 'Raids, fairs, beasts and weather. What would you like to know?'],
               ask=[opt('Which beasts can I hunt?', do=['signal:events:wanted'], goto=None), opt('Who raids us, and why?', goto='raids'), opt('Is anything coming?', do=['signal:events:coming']), opt('Nothing. Rest your voice.')]),
          node('raids', text=['Everybody who is hungry. We have nine sacks in the open and the best kitchen on any road.', 'You may always say no. Then Joan stands on the wall and looks at them until they go.'],
               ask=[opt('Leave a store open tonight. Let them come.', do=['signal:events:bait'], when={'events:raid': 'known'}), opt('What helps against them?', goto='helps'), opt('I see.')]),
          node('helps', text=['Barricades in the streets, night lamps by the doors. Joan sells both.', 'A cake. I am serious, put down a cake. And ring a bell: they drop things.'], ask=[opt('A cake.')])])

HUNTS = {  # id: (name, world, witness, what is known, three marks, trophy, its text)
    'old_jingle': ('Old Jingle', 'firstmark', ['ike', 'Ike Barge', 'Bridge keeper, no toll box', person('#c98a62', '#8a8a86', '#6a7a4a', '#4a3a30', hat='brim', hair_style='beard')],
        ['A rutback ate my toll box. Whole, with the lid on. You can hear it think.', 'It went up the road, jingling. Follow the prints, and please bring back the box.'],
        [['A fence, with a hole in it the shape of a boar.', 'Two Copper Marks lie in the mud. Both have been chewed.'], ['A milestone, lying on its back. Something scratched an itch here.', 'The mud is still wet. Somewhere ahead: a small, rich sound.'], ['Every turnip in this patch has been turned over and put back.', 'The prints are deeper now. It has eaten again, and it is close.']]),
    'cold_albert': ('Cold Albert', 'buried_sun', ['elsie', 'Elsie Damper', 'Night baker, oven out', person('#e6b898', '#e8d8b8', '#e8e4da', '#6a4a3a', style='apron', hair_style='bun')],
        ['He was a stoker. His own fire went out, and now he cannot stand to see one burning.', 'Three ovens this week. He shovels ice in and says good evening. Follow the wet coal.'],
        [['A stove, dead cold, with a neat heap of snow in its mouth.', 'Beside it somebody has written GOOD EVENING in the soot.'], ['A lamp, blown out. A second lamp, blown out. A third, folded in half.', 'The coal on the ground has frost on it.'], ['A lunch tin, open. Frozen soup, one spoon, the name ALBERT.', 'He has not eaten it. He is waiting for it to be warm.']]),
    'shortest_way': ('The Shortest Way', 'last_migration', ['jem', 'Jem Rook', 'Carrier, no cart', person('#a8704a', '#2a2018', '#a8442f', '#6a5a46', hat='cap')],
        ['It said SHORTER THIS WAY, so I went that way. It had teeth.', 'It has my cart, nine parcels and a cheese. It walks a little further on every night, and it drags its post.'],
        [['A signpost has been pulled out here. It left on its own.', 'Half a parcel is still tied to the grass. TO MOTHER, it says.'], ['A wheel, licked clean.', 'Next to it a new sign: ALSO SHORTER. The paint is wet.'], ['Nine crusts of cheese in a row, pointing the same way.', 'Behind the next rise something creaks, like a gate that is pleased with itself.']]),
    'uncle_button': ('Uncle Button', 'sleeping_kingdom', ['agatha', 'Agatha Tuck', 'Night nurse, counts beds', person('#d8a888', '#6a6a72', '#e8eef4', '#56719f', style='dress', hat='hood', hair_style='bun')],
        ['Eleven beds were full when I went round. When I came back, somebody large had hugged nine of them empty.', 'He means it kindly. He always means it kindly. Follow the stuffing.'],
        [['A bed, hugged flat. The pillow has been tucked in.', 'There is stuffing on the floor, and it is still warm.'], ['A row of small shoes, put side by side by somebody with no fingers.', 'A thread as thick as a rope leads away from them.'], ['A button lies here, as big as a dinner plate.', 'He will be cross about the button. Or he will want somebody to hold his hand.']]),
    'lady_mine': ('Lady Mine', 'bone_orchard', ['osgood', 'Osgood Tull', 'Was nearly married', person('#c98a62', '#4a3020', '#f0ece0', '#3a3a48', hat='tall')],
        ['She took the ring. Out of the air, while I was putting it on the finger. Then she said MINE.', 'We are waiting with the cake. Follow the feathers, she cannot carry it all without dropping some.'],
        [['A spoon, a buckle, one glass eye. Dropped, or sorted out as too dull.', 'Black feathers lie in a line, as if somebody had counted them.'], ['A scarecrow with everything shiny taken off it, down to the nails.', 'It has fallen apart, and somebody has laughed about it.'], ['A mirror stands here, with scratches all over the glass.', 'She has met herself. Both of them said MINE.']]),
    'twelfth_sea': ('The Twelfth Sea', 'borrowed_moon', ['bertram', 'Bertram Quay', 'Boatman, no boat', person('#e0a884', '#c8c4b8', '#2f4a6a', '#e0d8c0', hat='cap', hair_style='beard')],
        ['Eleven seas hang over the Moon. This is the twelfth, and it walks.', 'It began as a bath. Then it had the boat. Follow the puddles, and do not let it see you with a cup.'],
        [['A bathtub, dry to the last drop. The plug has been bitten.', 'Puddles lead away from it. They have corners.'], ['An oar, standing upright in the dust, and one wet boot.', 'The fish in the puddle looks at you as if you could do something about it.'], ['A sign: NO SWIMMING. It has been swallowed and given back.', 'You hear waves, where there is no water for miles.']]),
    'corporal_both': ('Corporal Both', 'seventh_expedition', ['linus', 'Linus Ferry', 'Quartermaster, half of everything', person('#d9a07a', '#8a5a2a', '#5a6a4a', '#4a4a3a', style='uniform', hat='cap')],
        ['It took half. Half the boots, half the bread, the left half of the map.', 'It has a dotted line down its back, and it argues with itself about which way to go. So there are two trails, and both are right.'],
        [['Left boots, forty of them, in a neat square.', 'In the dust somebody has written LEFT, and somebody else NO, RIGHT.'], ['A loaf, cut exactly in the middle. Neither half has been touched.', 'They could not agree on who begins.'], ['A flag, torn along the seam. Both halves have been planted, back to back.', 'Two voices, not far away, are shouting at the same mouth.']]),
    'the_evergreen': ('The Evergreen', 'false_heaven', ['lindy', 'Lindy Gale', 'Under-gardener, short one lion', person('#8a5a3e', '#2a2018', '#6d9048', '#e8e0cc', style='apron', hat='straw')],
        ['I clipped a lion. It is good work, I will say that for it. Then I clipped the last leaf, and it looked at me.', 'It cannot be cut down for long. Follow the leaves, and bring something sharper than I did.'],
        [['A hedge, clipped into the shape of a hedge with a lion missing.', 'The leaves on the ground are fresh, and all of them point one way.'], ['Shears, bent into a bow. Somebody has used them as a toothpick.', 'Moss grows here in the shape of a paw.'], ['Three marble birds, and a pile of marble that was the fourth.', 'Something ahead rustles, and there is no wind here. There never is.']])}
BOARD = 'signal:events:hunt_yes'
npc('wanted', 'Wanted', 'A notice, still damp', look=person(), talk=[
    *[node(when={'events:wanted': h}, text=[f'WANTED: {n.upper()}. Large, has a name, will not come quietly.', f'{w[1]} saw it last and is waiting beside the road. Talk to them, then follow the prints. For beating it: marks, metal and a found weapon or armour.'],
           ask=[opt('I will follow it.', do=[BOARD]), opt('Who else is wanted?', do=['signal:events:hunt_next']), opt('Not me.')]) for h, (n, ns, w, *_) in HUNTS.items()],
    node(text=['WANTED: nobody, at the moment.', 'Please check again when more of the gates are open.'], ask=[opt('Good.')])])
npc('board', 'Notice from the Crier', 'In capital letters', look=person(), talk=[*raid_talk('board'), node(text=['NOTHING IS COMING. This is unusual, says the notice, and underlines it.', 'Ask Effie Loud beside the board. In writing, if you can.'], ask=[opt('Read the rest of the board.', do=['signal:events:board']), opt('Good.')])])

for h, (n, ns, (who, name, job, look), known, marks) in HUNTS.items():
    npc(who, name, job, look=look, idle=[known[0].split('. ')[0] + '.', 'You did not see it. You heard it, and then you saw it.'], talk=[
        node(when={'events:hunt': h, 'events:trail': 0}, text=known, ask=[opt('Show me the prints.', do=['signal:events:trail'])]),
        node(when={'events:hunt': h}, text=['The prints go that way. I will stay here, where the prints do not go.'], ask=[opt('Wise.')]),
        node(text=['It is quiet now. I do not trust it.'], ask=[opt('Take care.')])])
    npc(f'trail_{h}', 'What It Left Behind', f'On the trail of {n}', look=person(), talk=[
        *[node(when={'events:trail': i + 1}, text=t, ask=[opt('Follow the prints.')]) for i, t in enumerate(marks)], node(text=['The trail is cold here.'], ask=[opt('A pity.')])])

T = lambda id, name, colors, text, model, **k: block('trophy_' + id, name, 'planks', colors, shape='prop', hard=.8, sound=k.pop('sound', 'wood'), use='trophy', text=text, model=[B((2, 0, 2), (12, 2, 12), '#5a3f28', 'wood'), B((3, 2, 3), (10, 1, 10), GOLD, 'metal'), *model], **k)
T('old_jingle', 'The Toll Box', [WOOD, GOLD], 'Chewed, but it still closes. Knock on it once a day, and for a while things fall your way.', [B((3, 3, 4), (10, 6, 8), '#7a4a2a', 'wood'), B((2.6, 9, 3.6), (10.8, 3, 8.8), '#8a5a34', 'wood'), B((7, 6, 3.4), (2, 4, 1), GOLD, 'metal'), B((5, 9.4, 3), (1, 3, 1), '#f4f0e6', 'bone'), B((10, 9.4, 3), (1, 3, 1), '#f4f0e6', 'bone')], light=4)
T('cold_albert', "Albert's Lunch Tin", [IRON, '#9ad0ff'], 'Finally warm. Lift the lid once a day, and for a while fire minds its manners.', [B((3, 3, 5), (10, 6, 6), '#5d6975', 'metal'), B((2.6, 9, 4.6), (10.8, 1.4, 6.8), IRON, 'metal'), B((5, 10.4, 7), (6, 2, 1), '#3a3a44', 'metal'), B((4, 5, 4.6), (8, 3, 1), '#ff9a3c', 'glow', True)], light=9, sound='metal')
T('shortest_way', 'Shorter This Way', [WOOD, CREAM], 'It points where you are looking. Touch it once a day, and for a while every way is shorter.', [B((7, 3, 7), (2, 13, 2), WOOD, 'wood'), B((2, 11, 6.4), (11, 4, 1.4), CREAM, 'letters'), B((13, 12, 6.4), (2, 2, 1.4), CREAM, 'plain'), B((4, 10.4, 6.2), (1, 1, 1.8), '#f4f0e6', 'bone'), B((7, 10.4, 6.2), (1, 1, 1.8), '#f4f0e6', 'bone'), B((10, 10.4, 6.2), (1, 1, 1.8), '#f4f0e6', 'bone')])
T('uncle_button', "Uncle Button's Button", ['#8a5a3a', RED], 'As big as a plate, and somebody will miss it. Hold it once a day, and for a while you feel hugged.', [B((3, 4, 7), (10, 10, 2), '#c8653a', 'plain'), B((4, 3, 7), (8, 12, 2), '#c8653a', 'plain'), B((5.4, 6, 6.6), (2, 2, 2.8), '#3a2418', 'plain'), B((8.6, 6, 6.6), (2, 2, 2.8), '#3a2418', 'plain'), B((5.4, 10, 6.6), (2, 2, 2.8), '#3a2418', 'plain'), B((8.6, 10, 6.6), (2, 2, 2.8), '#3a2418', 'plain'), B((6, 7, 6.4), (4, 4, 1), CREAM, 'cloth')], sound='wool')
T('lady_mine', 'A Nest of Other People\'s Things', ['#6a5236', GOLD], 'The ring went back. The rest is unclaimed. Look into it once a day, and for a while you see what glitters in the dark.', [B((3, 3, 3), (10, 3, 10), '#6a5236', 'wood'), B((4, 5, 4), (8, 1, 8), '#4a3826', 'wood'), B((5, 6, 6), (3, 3, 1), GOLD, 'metal'), B((9, 6, 5), (2, 5, 1), '#c8ccd4', 'metal'), B((6, 6, 9), (2, 2, 2), '#7ad0ff', 'glow', True), B((9, 6, 9), (2, 1, 2), RED, 'glow', True)], light=6)
T('twelfth_sea', 'The Fish of the Twelfth Sea', ['#4a88b8', '#ff9a4a'], 'It has stopped worrying. Tap the glass once a day, and for a while you are as light as it is.', [B((3, 3, 3), (10, 10, 10), '#8ac8e8', 'ice'), B((2.6, 13, 2.6), (10.8, 1, 10.8), IRON, 'metal'), B((6, 7, 2.6), (4, 3, .6), '#ff9a4a', 'glow', True), B((10, 7.6, 2.6), (2, 2, .6), '#ffb870', 'glow', True)], light=8, sound='glass')
T('corporal_both', 'Two Halves of a Medal', [GOLD, '#4a7898'], 'Put together, it says WELL. Salute it once a day, and for a while hits arrive lighter.', [B((3.4, 5, 7), (4.4, 8, 1.6), GOLD, 'metal'), B((8.2, 4, 7), (4.4, 8, 1.6), '#c8ccd4', 'metal'), B((4, 12, 7.2), (3, 4, 1), '#4a7898', 'cloth'), B((9, 11, 7.2), (3, 4, 1), RED, 'cloth')], sound='metal')
T('the_evergreen', "The Evergreen's Last Leaf", ['#4a8a3a', '#e8a0b0'], 'Lindy Gale put it in water. It has a flower now, and a temper. Smell it once a day, and for a while you grow back too.', [B((5, 3, 5), (6, 5, 6), '#c8653a', 'plain'), B((7, 8, 7), (2, 5, 2), '#4a7a32', 'plain'), B((3, 9, 6), (5, 2, 4), '#5a9a44', 'fur'), B((8, 10, 6), (5, 2, 4), '#5a9a44', 'fur'), B((5.5, 13, 5.5), (5, 3, 5), '#e8a0b0', 'cloth'), B((7, 16, 7), (2, 1, 2), GOLD, 'glow', True)], light=4, sound='grass')

# --- what a raid leaves -----------------------------------------------------------------------------------------------
relic('tenth_sack', 'The Tenth Sack', 'flail', [SACK, WOOD, '#8a4a8a'], skill='Help Yourselves', cooldown=200, text='Every third hit spills turnips, and they bounce. The skill bursts the sack: turnips for everybody, very fast, from above.',
    lore='There were nine. Hettie Cobb had kept one back, in case it came to that.', model=[B((-1, -9, -1), (2, 19, 2), WOOD, 'wood'), B((-1.6, -4, -1.6), (3.2, 6, 3.2), RED, 'cloth'), B((-.5, 10, -.5), (1, 6, 1), '#d8c08a', 'cloth'), B((-2, 15, -2), (4, 3, 4), SACK, 'cloth'), B((-5, 17, -5), (10, 11, 10), SACK, 'cloth'), B((-6, 19, -4), (12, 7, 8), '#bd9a68', 'cloth'), B((-2, 20, -5.6), (5, 5, 1), RED, 'cloth'), B((-3, 27, -3), (4, 3, 4), '#e8e0e8', 'plain'), B((1, 27, 0), (3, 3, 3), '#c890c0', 'plain'), B((-2, 30, -2), (2, 3, 2), '#6d9048', 'fur')])
loot('reward_raid', [('tenth_sack', 1, 1, 1), ('sack', 1, 1, 1), ('coin', 8, 20, 1), ('honey_drop', 2, 4, 1), ('museum:paper_dust', 1, 2, .5)])
feat('not_one_turnip', 'Not One Turnip', 'Hold all nine sacks through a raid on Firstmark', title='of the Nine Sacks')
feat('let_them_eat', 'Nobody Walks Past a Cake', 'Stop five raiders with a cake', count=5)
mob('crate', 'Somebody Under a Crate', mood='calm', move='still', voice='person', hits=3, hurts='light', text='Firstmark, during a raid.', body=[
    P('body', (0, 0, 0), [B((-7, 0, -7), (14, 12, 14), '#8a6238', 'wood'), B((-7.5, 0, -7.5), (15, 2, 15), '#6a4a2a', 'wood'), B((-7.5, 10, -7.5), (15, 2, 15), '#6a4a2a', 'wood'), B((-5, 5, -7.6), (10, 3, 1), '#1a1210', 'plain')], role='bob'),
    P('head', (0, 5.5, -7.7), [B((-3.5, 0, -.4), (2, 2, .6), '#ffffff', 'glow', True), B((1.5, 0, -.4), (2, 2, .6), '#ffffff', 'glow', True), B((-2.7, .4, -.7), (1, 1, .5), '#17171c'), B((2.3, .4, -.7), (1, 1, .5), '#17171c')], parent='body', role='head')])
# One signature move for each hunt, in the order of HUNTS. Hunt.java plays them with the elite's own body.
mob('signatures', 'Signature Moves', mood='calm', move='still', voice='paper', hits=1, body=[P('body', (0, 0, 0), [B((-2, 0, -2), (4, 4, 4), CREAM, 'letters')], role='bob')], text='A folder with eight sheets in it.', attacks=[
    atk('rain', 32, 60, 24, .9, 'LOOSE CHANGE!', 'roar', '#d08a4a', count=11, radius=10, look='raw_copper_block'),
    atk('rain', 34, 60, 24, .9, 'GOOD EVENING!', 'raise', '#9ad0ff', effect='slowness:3:1', count=10, radius=9, look='blue_ice'),
    atk('pull', 36, 60, 24, 1.0, 'THIS WAY, PLEASE!', 'spin', '#e8b84a', radius=13),
    atk('slam', 44, 60, 24, 1.1, 'NAP TIME!', 'raise', '#c8a0e8', effect='slowness:4:2', radius=9, rings=3),
    atk('cone', 28, 60, 14, 1.0, 'MINE! ALL OF IT!', 'spin', '#f0c84a', angle=110),
    atk('push', 34, 60, 24, 1.1, 'HIGH TIDE!', 'crouch', '#4a9ad8', radius=11),
    atk('lines', 30, 60, 24, 1.0, 'LEFT! NO, RIGHT!', 'lean', '#d8c040', count=6, length=18, width=2),
    atk('shoot', 26, 60, 26, .7, 'PRUNE THIS!', 'spin', '#5ab84a', count=14, spread=360, speed=.7, look='oak_leaves')])
loot('reward_hunt', [('trophy_' + h, 1, 1, .125) for h in HUNTS] + [('coin', 10, 24, 1)])
feat('named', 'On First-Name Terms', 'Follow a trail to its end and beat what made it')
feat('all_named', 'The Whole Notice Board', 'Beat all eight beasts from the board of Effie Loud', title='the Trailwise', count=8)

import events_fair  # noqa: E402,F401  the Nearly Fair, after the item art above
import events_weather  # noqa: E402,F401
