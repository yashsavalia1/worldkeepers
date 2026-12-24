"""People, quests, the vote and what comes after it."""
from wk import *

WHITE, LILAC, APRI, ROSE, DARK = '#fbf7f0', '#a79bb5', '#f0b985', '#d98f8f', '#4a4658'
KEEP, FREE, SHARE = ({'resolution': r} for r in ('keep', 'free', 'share'))
EW, CUR, COL, ACC, NIN = 'quest:ever_well', 'quest:the_curtain', 'quest:two_columns', 'quest:whose_account', 'quest:the_ninth_room'

LOST = opt('I have lost my bell.', do=['signal:bell'])
PAT = [LOST, opt('Is there more to ringing than ringing?', do=['start:balance_the_account', 'say:"Let one ring see off two of them, and come out of it owing nothing. My mother could do it with a loaf in one hand."'], when={EW: 'done', 'quest:balance_the_account': 'new'}),
       opt('You are humming.', do=['start:gap_in_the_tune', 'say:"Am I? It is the street bells, from the lowest up. There is a gap where the sixth is cracked. You learn to breathe there."'], when={EW: 'done', 'quest:gap_in_the_tune': 'new'})]
ONE = opt('How few rings could have done it?', do=['start:one_ring', 'say:"Three. He gets up twice, so nobody can do it with less. The stone up there will let you try."'], when={'quest:one_ring': 'new', EW: 'done'})

npc('patience', 'Patience Orme', 'Gate gardener', look=person('#c98f6a', '#8a8494', '#7fae78', '#5a4a3a', 'apron', hat='straw', hair_style='bun', age='old'), voice=1.05,
    idle=['Ever well.', 'I water them every morning. I have never missed one.', 'Mind the thorns. They mean it.', 'That barrow has been going since before I came.', 'Somebody came over the wall on a folded map. There are stairs, dear. We were so proud of the stairs.'],
    shop=[('coin*4', 'ever_bread*2'), ('coin*3', 'everwell_rose*2'), ('bell_metal_scrap*6', 'handbell*1')],
    talk=[
        node(when={EW: 'step:gardener'}, text=["Oh! Ever well. Mind the...", "...rose. That scratch will not heal. It will not get worse, either.", "We say that a lot here."],
             ask=[opt('It does not hurt. Should it not hurt?', do=['signal:scratched'], goto='bell')]),
        node('bell', text=["It is waiting. Everything does. Look, the heart has gone pale, but you still have it.", "Eat that bread, and you will feel no different at all.", "Then ring this, and you will feel all of it at once."],
             ask=[opt('And if I am badly hurt when I ring?', goto='warn'), opt('I will ring it.')]),
        node('warn', text=["Then eat first, dear. Or do not ring.", "If every heart is pale, the next knock is one too many. So you cannot put it off for ever either.", "Whatever you hit waits as well. Hit it often. Ring once."], ask=[opt('Hit often, ring once.')]),
        node(when={EW: 'step:ring_first'}, text=["Bread first, then the bell. It reaches twelve steps.", "I will stand by the barrow. I like to be near the barrow."], ask=[opt('I will ring it by the barrow.'), LOST]),
        node(when={EW: 'step:auditor'}, text=["It fell! Did you see? It has been falling over since before my mother, and it FELL!", "I have to sit down.", "There is a gentleman in white by the path. He asked for you very politely."]),
        node(when=KEEP, text=["They have been round with new screws. Very friendly.", "I stood the barrow up again. It seemed kinder.", "Not one petal. I counted."], ask=PAT),
        node(when=FREE, text=["A petal came down this morning. Just the one. I followed it all the way.", "Then I cried, and then I swept it up, and then there was another."], ask=[opt('Are you sorry?', goto='sorry'), *PAT]),
        node('sorry', text=["My sister was in the left-hand column. She sat with me until it got dark.", "I had never seen dark. She held my hand and told me what it was."]),
        node(when=SHARE, text=["My turn to ring is Tuesday. We have Tuesdays now.", "I am going to let one rose go. I have not told the others which."], ask=PAT),
        node(text=["Ever well. Go gently.", "If you are going into town, mind the edge. There used to be more of it."], ask=PAT)])

npc('crane', 'Constant Crane', 'Auditor', look=person('#d9c4b2', '#6f6a72', WHITE, '#5a5560', 'coat', hair_style='short', face='sleepy', extra=[P('dust', (4, 25, -1), [B((-2, 0, -1), (4, 1, 3), '#ffffff', 'chalk')]), P('ledger', (-7, 13, -4), [B((-3, -1, -3), (6, 8, 2), '#3a3340', 'cloth'), B((-2.5, -.5, -2.6), (5, 7, 2), '#efe9dc', 'letters')])]), voice=.85,
    idle=['He brushes white dust from his left shoulder. It is there again.', 'I am required to say something here. I have forgotten what.', 'I had soup once. I think about it.'],
    talk=[
        node(when={EW: 'step:auditor'}, text=["I am required to ask you to leave. I have now asked."], ask=[opt('And?', goto='and'), opt('You again.', goto='again')]),
        node('again', text=["Yes. I have closed a great many roads, and you were on most of them.", "I did not enjoy it. I thought you should have that in writing, but there is no form."], ask=[opt('And now?', goto='and')]),
        node('and', text=["Forty-five years in service, and I have never met a god.", "You are going down there. I can see it in your boots.", "May I come?"], ask=[opt('Bring your ledger.', do=['say:He closes the ledger. "No. I think I will just look."'], goto='way')]),
        node('way', text=["The way under the city opens to the Great Bell, and the Great Bell has no clapper.", "Ask for Hopestill Wray. She hides bells in bread tins.", "I have known for years. I was never asked."]),
        node(when={CUR: 'step:drawer'}, text=["We are looking for who sealed the lower doors. It should be under D.", "There is one drawer at the back without a label. I was told it stuck."]),
        node(when={CUR: 'step:crane_drawer'}, text=["I have told people for years that there is no such town on any record.", "It was true each time I said it."], ask=[opt('You did not know.', goto='knew'), opt('A whole country, Crane.', goto='country')]),
        node('knew', text=["No. I did not lie. I looked it up, and it was not there, and I said so.", "I had always thought that not lying was the hard part."], ask=[opt('Who strikes a town with a cord?', goto='cord')]),
        node('country', text=["Four thousand, one hundred and twelve. And a goat.", "A man asked me about it once. He had a key to a house there. I showed him the register, so that he could see for himself."], ask=[opt('Who strikes a town with a cord?', goto='cord')]),
        node('cord', text=["The Worldsmith measured with a cord like that. Every world has the dents.", "She meant it kindly. It says so in the margin.", "I should like to see what else we keep behind things. There is a curtain in Quorum House."]),
        node(when={CUR: ['step:curtain', 'step:founder']}, text=["It would be rude to look.", "I have been polite for a very long time."]),
        node(when={COL: ['step:gallery', 'step:under']}, text=["Down through the gallery. There is a well. One steps off, I am told.", "I have brought a new pencil."]),
        node(when={COL: 'step:voice'}, text=["That is a wrist.", "They are not pillars. They are... I sat on one, at lunch, for forty-five years.", "I do not know what to write."], ask=[opt('Then do not write.', goto='voice')]),
        node('voice', text=["He opens his mouth, and the voice is not his. It is slow, and it smells of earth.", "THE BED WAS WORN OUT. ONE NIGHT, AND NO PAIN. THEN NEW.", "YOU MADE IT LAST SIX HUNDRED YEARS, AND YOU HAVE FELT EVERY ONE."],
             ask=[opt('Who are you?', goto='eight'), opt('There were people in that bed.', goto='people'), opt('What did you do to him?', goto='him')]),
        node('eight', text=["EIGHT HANDS. WARMTH, PASSAGE, REST, MEMORY, WEIGHT, DARING, FORESIGHT. THIS ONE IS RENEWAL.", "THE NINTH HAND MADE THINGS. IT TURNED THE LOCKS. IT WAS CRYING. WE DO NOT KNOW WHAT THAT IS FOR."], ask=[opt('There were people in that bed.', goto='people'), opt('Enough. Give him back.', goto='back')]),
        node('people', text=["IT KNOWS SEEDS. IT KNOWS SOIL. WHAT IS PEOPLE.", "HOW MANY WILL BE IN THE NEXT BED? THE SAME AMOUNT.", "IT WOULD NEVER STEP ON A SEEDLING ON PURPOSE."], ask=[opt('Who are the rest of you?', goto='eight'), opt('Enough. Give him back.', goto='back')]),
        node('him', text=["IT IS A HOLLOW ONE. THERE WAS ROOM.", "HE DOES NOT LIE. THAT IS RARE. MOST OF YOU ARE SO LOUD."], ask=[opt('Enough. Give him back.', goto='back')]),
        node('back', text=["...did I say something? I have earth in my mouth.", "It is very large. It was sorry about my coat.", "What did it mean, hollow?"]),
        node(when={COL: 'step:ledger'}, text=["Miss Wray has a book of ours. The last volume. She stole it, and I held the door.", "Would you read it first? I find I do not want to."]),
        node(when={COL: 'step:left_shoulder'}, text=["You have read it. You have the face for it.", "Go on. I would like it from you."],
             ask=[opt('"Crane, Constant. Falling cornice, Bell Street. Left shoulder. Waiting."', goto='dead'), opt('It can wait, Crane.', goto='wait')]),
        node('wait', text=["Yes. I gather that is what it has been doing.", "Please."], ask=[opt('"Crane, Constant. Falling cornice, Bell Street. Left shoulder. Waiting."', goto='dead')]),
        node('dead', text=["Ah.", "Well. That explains the dust."], ask=[opt('I am sorry.', goto='sorry'), opt('Forty-five years. You never noticed?', goto='noticed')]),
        node('noticed', text=["I noticed I was never hungry. I put it down to the work.", "They only send out the ones who are waiting. Nobody out there can kill us. It is very practical.", "The coat keeps it so. That is why one is told never to take it off."], ask=[opt('I am sorry.', goto='sorry')]),
        node('sorry', text=["I was on my way home. I had bought a pear.", "He lifts his hand to his left shoulder. Then he puts it down again.", "I believe I will leave it."], ask=[opt('Stay with him a moment.', do=['signal:told_crane'])]),
        node(when={ACC: 'step:whom'}, text=["Both of them have started. I can hear it in the floor.", "There is one of you and two of them. I can do simple sums.", "Whichever you do not go to, I will. I shall stand in the way. I am told I cannot be hurt."]),
        node(when={ACC: ['step:stop', 'step:stop_hand'], 'stopped': 'hand'}, text=["I will go down to her. I shall stand in front of the screw.", "She will have to ask me to move, and I shall say that I have heard the request."]),
        node(when={ACC: ['step:stop', 'step:stop_hand'], 'stopped': 'prudence'}, text=["I will go to the garden. I shall stand on the path.", "It does not see people. But I am mostly coat."]),
        node(when={ACC: ['step:hang', 'step:vote'], 'stopped': 'hand'}, text=["She would have had to move me. She has very good manners.", "We stood there for an hour. She told me the names. All nineteen.", "You will do what you think is right, with the bell. Do not do it for me. I mean that. I checked."]),
        node(when={ACC: ['step:hang', 'step:vote'], 'stopped': 'prudence'}, text=["It cannot see people. I think it saw a coat.", "It went round me. It put a finger down either side, very carefully. As if I had been planted.", "You will do what you think is right, with the bell. Do not do it for me. I mean that. I checked."]),
        node(when={'quest:a_bench': 'step:sit'}, text=["Look. It is getting dark. I had forgotten that it does that.", "I hung up the coat. It weighs nothing at all. I had thought it would.", "Would you mind staying? Only until I have finished sitting."],
             ask=[opt('I will stay.', do=['signal:asked_to_stay', 'say:"Thank you. You need not say anything. I am off duty."']), opt('What was the soup like?', goto='soup')]),
        node('soup', text=["Barley. Too much pepper. A man with tired eyes put it down in front of me, and did not ask what I was.", "I finished it. I could not taste it. I finished it every time.", "It was excellent. I never said so."], ask=[opt('I will stay.', do=['signal:asked_to_stay', 'say:"Thank you. You need not say anything. I am off duty."'])]),
        node(when={'quest:a_bench': 'step:stay'}, text=["Do sit. There is room for two."]),
        node(when=KEEP, text=["I have resigned. There was nobody to hand it to, so I filed it.", "Every morning I stand here and tell them what is behind the curtain. They say how interesting. They say ever well.", "I brush the shoulder again. One has to do something with one's hands."], ask=[opt('Do you wish I had chosen otherwise?', goto='keep2')]),
        node('keep2', text=["I had a pear with a friend at breakfast. I could not taste it. He could.", "Two hundred and thirty-five others did much the same.", "You asked, and I do not lie. Some days. Not before lunch."]),
        node(when=SHARE, text=["I have picked a day. It is written in the ledger.", "I will not say which. You would be kind to me on the day before, and I should notice.", "It is a Thursday."], ask=[opt('Is it soon?', goto='share2')]),
        node('share2', text=["I have a pear tree to see to first. And soup. I am going to ask for the recipe.", "I find I look at things more. Did you know there are birds?"]),
        node(text=["I am off to look something up. It is a habit.", "Do mind the edge."])])

npc('hopestill', 'Hopestill Wray', 'Speaks for the Ringers', look=person('#b97d58', '#3a2a24', ROSE, DARK, 'dress', hair_style='long', extra=[P('belly', (0, 13, -3), [B((-3.5, 0, -3), (7, 7, 4), ROSE, 'cloth')], parent='body'), P('knit', (0, 15, -7), [B((-3, 0, 0), (2, 3, 2), '#f2b8a0', 'cloth'), B((-4, 3, 0), (8, .6, .6), '#c9a26a', 'wood')])]), voice=1.15,
    idle=['Six hundred years. That is a great many socks.', 'Knit, knit, turn.', 'I had a name picked. It has gone out of fashion eleven times.', 'Shh. That was a bell. That was not a bell.', 'The moth lives in the attic with the socks. We have an understanding. It is about the left ones.'],
    talk=[
        node(when={EW: 'step:ringer'}, text=["Shut the door. Did he follow you? Oh, the coat. The coat is all right.", "You rang at the gate. I felt it kick. First time since the founding."], ask=[opt('The Great Bell has no clapper.', goto='clapper')]),
        node('clapper', text=["Thankful Rudd took it out. Prudence asked him to, and he is a man who does what he is asked.", "He sits at the top of the Falling Tower with a bell on his back, so that nobody can clink.", "Go up through the Fall. Hold on to things. If you ring in there, they stop holding on to you."], ask=[opt('Why does he guard it?', goto='rudd'), opt('I will fetch it.')]),
        node('rudd', text=["Because of his wife. You will see.", "Do not be too angry with him. Nobody here is wicked. It would be so much easier."], ask=[opt('I will fetch it.')]),
        node(when={EW: 'step:clapper'}, text=["Up through the Fall, all the way. There is a café half-way, if you need to sit down."]),
        node(when={'quest:four_thousand_socks': 'new', EW: 'done'}, text=["Do you know anyone who could use one sock? Not a pair. They do not come in pairs.", "I have four thousand in the attic. I thought it would be sooner."], ask=[opt('Give me four.', do=['start:four_thousand_socks', 'give:small_sock*4']), opt('Not now.')]),
        node(when={COL: 'step:ledger'}, text=["It is on the table, there. The last volume.", "Two columns. The ones who should have died, and the ones who should have been born. Nobody in the city has been told it exists.", "Read it. I will be over here, not looking at you."]),
        node(when={ACC: 'step:whom', 'stopped': 'unknown'}, text=["It is happening. Prudence has gone down to give the screw its last turn. After that no bell will ever work here.", "And the Hand has let go of the Rim. It is in the garden. It wants to clear the bed, and we are the bed.", "You can reach one of them. Whose account do you trust?"],
             ask=[opt('The Hand told the truth. I will stop Prudence.', goto='sure_p'), opt('Prudence told the truth. I will stop the Hand.', goto='sure_h'), opt('What did each of them leave out?', goto='left')]),
        node('left', text=["Prudence left out the ninth room, and what the pillars are.", "The Hand left out us. It does not know that it did. It really does not.", "Neither of them lied to you. I am sorry. That would have been a help."],
             ask=[opt('I will stop Prudence.', goto='sure_p'), opt('I will stop the Hand.', goto='sure_h')]),
        node('sure_p', text=["In the Screw Gallery, under Quorum House, then. She is in the old iron frame.", "If she climbs out of it, do not ring near her. She has six hundred years waiting, and it would all come at once."], ask=[opt('I am going to Prudence.', do=['set:stopped=prudence', 'signal:chosen']), opt('Let me think again.')]),
        node('sure_h', text=["In the Garden Fives, then. There are three clamps hanging over the bed. They closed on it once.", "Get it under one, and ring."], ask=[opt('I am going to the Hand.', do=['set:stopped=hand', 'signal:chosen']), opt('Let me think again.')]),
        node(when={ACC: 'step:whom'}, text=["Your friends have decided already. Go with them. Quickly."], ask=[opt('I am going too.', do=['signal:chosen'])]),
        node(when={'resolution': 'keep', 'quest:keep_knitting': 'new'}, text=["They have wedged it. With wood. It is very neat.", "I am not angry with you. I have put the name away, that is all.", "Four thousand and one."], ask=[opt('Is there anything I can do?', do=['start:keep_knitting']), opt('Ever well, Hopestill.')]),
        node(when=KEEP, text=["Four thousand and two.", "It still kicks, you know. When somebody drops a spoon."]),
        node(when=FREE, text=["Shh. She has just gone off.", "Three weeks old. She has the loudest voice in the city, and nobody will tell her to stop.", "I named her Soon."], ask=[opt('And the socks?', goto='socks')]),
        node('socks', text=["She has two feet. I have four thousand socks. She pulled one off and ate it.", "I read the names out on her first evening. All of them. I did his last."]),
        node(when=SHARE, text=["Next Sunday, in Prudence's kitchen or near it. We drew lots.", "I shall be terrified for an entire week. I had no idea. It is wonderful."]),
        node(text=["Knit, knit, turn.", "If you hear a small bell in somebody's bread tin, you did not hear it."])])

npc('increase', 'Increase Loft', 'Nine', look=person('#e0b090', '#a9703a', '#8fb8d2', '#6d5a48', 'rags', age='child'), voice=1.6, idle=['Race you!', "I'm very good at being nine.", 'I know every stone. Ask me a stone.', 'This tooth is loose. Look. LOOK.'],
    talk=[
        node(when={'quest:ten': 'step:tooth'}, text=["That's a cake. That's an actual finished cake.", "Ring it! Ring it here! I want to see if anything happens to ME."]),
        node(when={'quest:ten': 'done', 'resolution': 'unknown'}, text=["It came OUT! There's a hole! I can put my tongue in it!", "I'm not ten. But I'm a different nine."]),
        node(when={'quest:four_thousand_socks': 'step:give_increase'}, text=["Is that for me? Just the one? Good. The other foot doesn't get cold.", "I'll wear it on my hand on Sundays."]),
        node(when=KEEP, text=["I don't feel like racing.", "I would win anyway. I'd win tomorrow too."]),
        node(when=FREE, text=["I'm TEN. And a bit! My trousers are wrong!", "I lost a race yesterday. To a girl. It was amazing."]),
        node(when=SHARE, text=["I'm on the list. I'm not going anywhere, I'm just on it for growing.", "It's Wednesday afternoons, after lunch. It itches."]),
        node(when={'quest:ten': 'new'}, text=["I've been nine for six hundred years. I've had the practice.", "Everybody says next year. Do you know anybody who can finish a cake?"], ask=[opt('I can try.', do=['start:ten']), opt('What is wrong with being nine?', goto='nine')]),
        node('nine', text=["Nothing! It's the best one. That's what everyone says who's not it.", "I just want to see the next one. I'd come back."], ask=[opt('I will see about a cake.', do=['start:ten'])]),
        node(text=["I bet you can't touch all eight Fives. I've slid down every one.", "One of them twitched once. Nobody believes me."])])

npc('clement', 'Clement Pugh', 'Founder and mason', look=person('#d8b094', '#c8c2ba', '#9a8a74', '#5a5048', 'apron', hat='cap', hair_style='beard', age='old'), voice=.75, idle=['He taps the wall, and listens.', 'Sound. Sound. Not sound.', 'I build walls.', 'That lintel is a disgrace. It is mine.'],
    shop=[('bell_metal_scrap*4', 'everwell_marble*16'), ('bell_metal_scrap*4', 'pale_slate*16'), ('bell_metal*2', 'hanging_stone*8'), ('gold_thread*2', 'pocket_steps*1'), ('coin*6', 'morning_lamp*4')],
    talk=[
        node(when={NIN: 'step:clement'}, text=["You found the gap, then. A ninth lot would fit here to the inch. I should know, I cut the sockets.", "We built nine rooms. Eight for them. The ninth was for the Worldsmith."], ask=[opt('She helped you. And you built her a cell?', goto='cell')]),
        node('cell', text=["She measured it herself. She held one end of the cord, and I held the other.", "She said the ceiling was a bit low. I raised it.", "She knew. She knew the whole time, and she turned eight locks, crying, and hummed."], ask=[opt('Where did she go?', goto='out')]),
        node('out', text=["There was a door that was not on my plans. I have been a mason for six hundred years, and I walked past it.", "Down the stair. Look at the flower. Then you will want the door behind it."]),
        node(when={'quest:four_thousand_socks': 'step:give_clement'}, text=["A sock. Hm. Good tension.", "I will keep the plumb line in it."]),
        node(when={'resolution': 'known'}, text=["I should like to repair one thing properly before I go.", "Your workshop has a wall that leans. Do not tell me. I heard it from here."], ask=[opt('What of the one I did not stop?', do=['start:the_other_account', 'say:"Still curious, I should think. You know where to look. Nobody will be hurt by it now, bar you."'], when={'quest:the_other_account': 'new'})]),
        node(when={CUR: 'done'}, text=["Prudence told you, then. She would. She does it standing up.", "I build walls. Nobody told me what for until the roof was on."]),
        node(text=["Eight carved pillars, that is what they say, isn't it. Holding us all up.", "Very good stone. Never needed a repair. Warm, too.", "I would not look too closely at the caps."])])

npc('prudence', 'Prudence Arkwright', 'First Founder', look=person('#e4c5a9', '#e9e6e2', '#6f6a86', DARK, 'dress', hair_style='bun', age='old'), voice=.95, idle=['...seventeen, eighteen, nineteen.', 'Stand up straight. You will be glad of it later.', 'One, two, three...'],
    talk=[
        node(when={CUR: 'step:founder'}, text=["No, leave it open. It has been shut long enough, and the guards have bad knees.", "You will want to be told. Sit, if you like. I do it standing."], ask=[opt('There is no farewell letter.', goto='page'), opt('You locked up gods.', goto='gods')]),
        node('page', text=["There is one sentence. I wrote it on a kitchen table, and I carried it to every people there was.", "They all signed. Eight of them. You have been in some of their houses. They do not remember."], ask=[opt('Signed against whom?', goto='gods')]),
        node('gods', text=["Nine gods. They called themselves the Hands. They made the worlds, and when a set was worn out they cleared it, like a slate.", "Three times before us. We were to be the fourth. They had set a night."], ask=[opt('And you were a midwife.', goto='nineteen'), opt('How do you lock up a god?', goto='smith')]),
        node('smith', text=["You ask one of them to help. A broad man with sawdust in his beard. He cried the whole time, measured with a knotted cord, and hummed.", "He turned eight locks himself. That was the Worldsmith. You may call him what you like. Everybody who met him met somebody else.", "When the roads broke, he looked at his hands. I have never forgiven him. I have never thanked him either."], ask=[opt('And you were a midwife.', goto='nineteen'), opt('Where is he now?', goto='where')]),
        node('where', text=["Out. I have never forgiven the door."], ask=[opt('And you were a midwife.', goto='nineteen')]),
        node('nineteen', text=["I had nineteen women on my list that month.", "I was not going to deliver them on a Monday and lose them on a Thursday.", "So I said no. It is a complete sentence."], ask=[opt('And were they born?', goto='born')]),
        node('born', text=["...", "Seventeen. Eighteen. Nineteen.", "Go down and look at them, if you must. Then come and tell me what you would have done. I should honestly like to know."], ask=[opt('I will look.', do=['signal:heard_founder'])]),
        node(when={COL: ['step:gallery', 'step:under', 'step:voice']}, text=["The well is at the side of the gallery. One steps off.", "They will tell you that it would not have hurt. I am sure that is so."]),
        node(when=KEEP, text=["It will hold. It has held.", "One, two, three. I can still say all the names. Do you want to hear them?"]),
        node(when=FREE, text=["I had forgotten how loud they are. It went right through me.", "Hopestill's was the first. I dropped nothing. My hands knew. Eighteen to go.", "I was wrong about some of it. I will tell you which part when I have slept. I sleep now."]),
        node(when=SHARE, text=["One a week, and I have asked for Sundays. I need to boil things.", "Mr Pugh is making me a proper table. He has started it four times, and he says that is the best part."]),
        node(text=["Everyone you have met was born after the night they had set for us.", "I think of that when I cannot sleep. I have not slept since the founding, so I think of it a good deal."])])

npc('comfort', 'Comfort Rudd', 'In the Quiet Quarter', look=person('#d9ab8c', '#8a6a4e', '#c9d6e6', '#c9d6e6', 'robe', hair_style='long', extra=[P('crack', (2, 14, -3), [B((0, -8, -1), (1, 18, 1), '#ffe9a8', 'glow', glow=True), B((-3, 2, -1), (4, 1, 1), '#ffe9a8', 'glow', glow=True)])]), voice=1.0, idle=['She pats the bed where she wants you to sit.', 'Ever well. That is what one says.', 'The tower came down on me. It was a Tuesday.'],
    talk=[
        node(when={'quest:the_walk': 'step:comfort_ready'}, text=["He says he hasn't got his boots on. He says it every evening.", "Would you go first? He will follow if there is somebody to follow."], ask=[opt('We are going to Bell Street.', do=['signal:walk_begins'])]),
        node(when={'quest:four_thousand_socks': 'step:give_comfort'}, text=["Oh, that is Hopestill's. That is a small one.", "Put it on the lamp, where I can see it."]),
        node(when=KEEP, text=["He was so happy. He brought me a cushion.", "Pat, pat. Sit down. You need not say anything clever."]),
        node(when=SHARE, text=["He walks a bit slower every evening. I let him.", "I have not picked my day. I like watching him find his boots."]),
        node(when={'bell': 'fetched'}, text=["So he did hear me.", "He visits every day. He asks how I am. I say ever well.", "One of us should stop."]),
        node(text=["Sit, sit. My husband looks after the bells. He keeps them very quiet.", "I asked him for something last week. He said he hadn't heard.", "He has excellent hearing."])])

npc('thankful', 'Thankful Rudd', 'Was the Bellkeeper', look=person('#cf9f7c', '#a9a2b0', '#7d6a58', DARK, 'coat', hair_style='beard', age='old'), voice=.65, size=1.15, idle=['He stops talking when anything clinks.', 'I still walk bent. It is a habit.', 'She takes two sugars. She can taste one.'],
    talk=[
        node('evening', text=["It was a good evening. She said so. She said look, Thankful, it's going pink.", "I heard her. I want you to know that. I heard every word."]),
        node(when=FREE, text=["I mend crockery now. You hold the two halves together, and then you wait, and then they are one plate.", "I'm all right at waiting."], ask=[opt('How was the evening?', goto='evening'), ONE]),
        node(when={'resolution': 'share', 'quest:the_walk': 'new'}, text=["They ring in Bell Street, at dusk. Whoever is ready goes down there.", "She's ready. She has been ready for forty-five years. I haven't got my boots on."], ask=[opt('I could walk with you both.', do=['start:the_walk']), opt('Take your time.')]),
        node(when=SHARE, text=["We went down and stood there, and it rang, and she said: not today.", "So we came home, and I made tea. That's going to be the way of it. I can do that."], ask=[ONE]),
        node(when=KEEP, text=["You wedged it. She smiled at me when I told her.", "I know that smile. I've been told off with that smile."], ask=[ONE]),
        node(text=["She asked me last week. I told her I hadn't heard.", "You get used to the quiet. I haven't. You might."], ask=[ONE])])

npc('temperance', 'Temperance Gow', 'Keeps the Even Keel', look=person('#a9714e', '#2b2632', APRI, DARK, 'apron', hair_style='bun'), voice=1.1, idle=['Table for one? Mind the gap. That one.', 'We do not ring for service.', 'Best view of the disaster in town.', 'Tea is on. Tea has been on since Bell Street came down.', 'Somebody asked if one may fish in the fountain. The carp has not spoken to me since.'],
    shop=[('coin*3', 'founders_pie*1'), ('coin*2', 'waitfruit*3'), ('coin*4', 'standing_rain*2'), ('coin*3', 'ever_bread*3')],
    talk=[
        node(when={'quest:table_on_the_stone': 'step:temperance'}, text=["Move? I had the only café in the bell quarter that was full on the day.", "Then the street fell off, and I had the only café.", "I am not closing because of a technicality."], ask=[opt('When a big bell rings, this stone falls.', goto='falls')]),
        node('falls', text=["People have been saying that for forty-five years. They say it, and then they have another pie.", "I will tell you what. Bring me four bars of bell metal and I will have her pinned to the street. Then she can fall all she likes."], ask=[opt('Four bars.', do=['signal:asked_temperance'])]),
        node(when={'quest:table_on_the_stone': 'new'}, text=["Sit anywhere. If the cup slides towards you, that is normal. If it slides away, stand up.", "They keep sending people to tell me that I ought to move. Are you one of those?"], ask=[opt('I might be.', do=['start:table_on_the_stone']), opt('Just tea.')]),
        node(when=FREE, text=["She came down like a feather. I was on her. I had a tray in each hand and I did not spill.", "It's a ground floor now. I hate it. There is no view."]),
        node(when=KEEP, text=["They have put a beam through my storeroom. Very polite about it.", "It is not the same, sitting on something that is not going to fall."]),
        node(when=SHARE, text=["They put my wall back last week. A real one. It stays where you lean on it.", "I lean on it a great deal."]),
        node(text=["The gentleman by the ladder is Mr Barlow. He has a tab.", "He says he will come down and settle it."])])

npc('wait', 'Wait Barlow', 'On his way down', look=person('#d9a07a', '#a9703a', '#8a9a6a', '#6d5a48', 'rags', hat='cap'), voice=1.05, idle=['Any moment now.', 'Mind the ladder.', 'I can see my house from here. I could always see my house from here.'],
    talk=[
        node(when={'quest:four_thousand_socks': 'step:give_wait'}, text=["Could you put it on? Left foot. I can't bend.", "That's the first new thing I've had since the ladder. Ta."]),
        node(when=FREE, text=["I landed! It was on a cart of washing. All that worry.", "My ankle hurts. It's going to hurt less tomorrow. Have you ever heard of such a thing?"]),
        node(when=KEEP, text=["They've built a little platform under me. So I don't feel I'm any trouble.", "I can nearly touch it."]),
        node(when=SHARE, text=["I come down an inch every evening. There's a chart.", "Temperance runs a book on it."]),
        node(text=["Afternoon. I'm falling off a ladder. No, no, forty-five years, thank you for asking.", "It was not the ladder's fault. My brother built it. He's a bit sensitive.", "If anybody ever rings that big bell, would you put a mattress there?"])])

npc('silence', 'Silence Dray', 'Clerk, House of Audit', look=person('#cbb09a', '#5b4636', WHITE, LILAC, 'uniform', hair_style='bun'), voice=1.2, idle=['Next.', 'You are number one. You have always been number one.', 'Stamp. Stamp.', 'Somebody carried a lamp through that is not on any list. I have made it one. It is a short list.'],
    talk=[
        node(when={CUR: 'step:drawer'}, text=["Name. Purpose. Road.", "The back room is closed. It is behind the Auditor-General, on the left, and I did not tell you."]),
        node(when={CUR: ['step:crane_drawer', 'step:curtain', 'step:founder', 'done'], 'quest:what_the_order_left_out': 'new'}, text=["That map was cut in four, and I was told to file the pieces far apart.", "I filed them very neatly. I have felt bad about it for three hundred years, and I am only telling you because you did not ask."], ask=[opt('I will find them.', do=['start:what_the_order_left_out']), opt('Not today.')]),
        node(when={'quest:what_the_order_left_out': 'step:map'}, text=["All four. I kept the glue ready. I have kept it ready for three hundred years.", "There. It is called Bide. Please do not tell me where you found it. I would have to write it down."]),
        node(when={'resolution': ['free', 'share']}, text=["We are opening roads. There is no form for it. I had to draw one.", "It has a little sun in the corner. Nobody has complained."]),
        node(when=KEEP, text=["Business as usual. We closed eleven yesterday.", "I put one back. By accident. It was a nice one."]),
        node(text=["The Auditor-General sees people by appointment. Appointments are made by the Auditor-General.", "If you see a thick black line on the wall, it is not a decoration. Step away from it."])])

npc('experience', 'Experience Moll', 'Gate warden, first day', look=person('#e6bd9c', '#c98a4a', WHITE, LILAC, 'uniform', hat='helmet'), voice=1.3, idle=['Halt! Or, you know. Carry on.', 'It is my first day.', 'Ever well! Did I say it right?'],
    talk=[
        node(when={'quest:why_five': 'new'}, text=["Ever well! Welcome to Everwell! The city stands on eight carved pillars, which you can see from... from where can you see them?", "It's my first day. It has been my first day for quite a while.", "You could count the Fives for me. I was told eight fives, and I have only ever done the maths."], ask=[opt('I will count them.', do=['start:why_five']), opt('I will let you know.')]),
        node(when={'quest:why_five': 'step:tell'}, text=["All eight? You drew them all? Oh, they are lovely.", "Go on, then. Why five?"], ask=[opt('Count your own hand.', goto='hand')]),
        node('hand', text=["One, two, three, four...", "...", "And we are standing on the... Oh. Oh, no. I had my lunch on one."]),
        node(when={'quest:why_five': 'done'}, text=["Fingernails.", "I leaned on one. I leaned on one all day. I said good morning to it."]),
        node(when=FREE, text=["It's my second day! I'm so tired! This is brilliant!"]),
        node(when=KEEP, text=["It is my first day.", "I have started to suspect something about that."]),
        node(text=["Five round pillars, in every group, white, very smooth. Children slide down them.", "You will tell me if you find out why there are five?"])])

npc('remember', 'Remember Tuck', 'Baker', look=person('#8a5a40', '#e9e6e2', '#f3e6d0', DARK, 'apron', hat=('cap', '#ffffff'), age='old'), voice=.9, idle=['Fresh this morning. Everything is.', 'It is warm. It is always warm. That is not the same as done.', 'Mind the oven, it is only being hot.'],
    shop=[('coin*3', 'ever_bread*4'), ('coin*2', 'sugar*3'), ('waitfruit*4', 'founders_pie*1'), ('coin*3', 'damask_napkin*2'), ('coin*8', 'stillwool*3')],
    talk=[
        node(when={'quest:ten': 'step:rise'}, text=["That is a very good batter. It will be a very good batter for ever.", "Stand by the oven with it, and ring. I will look the other way."]),
        node(when={'quest:ten': 'step:bring', 'item:birthday_cake': 1}, text=["He is still waiting. The cake is the one that rose."]),
        node(when={'quest:ten': 'step:bring', 'flag:cake_again': False}, text=["He is still waiting. The cake is the one that rose.", "If it did not last, the oven can do another. The ringing is already done."], ask=[opt('The cake did not last.', do=['give:birthday_cake*1', 'flag:cake_again'])]),
        node(when={'quest:ten': 'step:bring'}, text=["That one did not last either? Then I need another batter. Three waitfruit, a loaf and sugar, on a crafting table.", "Bring it here and I will put it in. The ringing is already done."], ask=[opt('Here is another batter.', do=['take:raw_cake*1', 'give:birthday_cake*1'], when={'item:raw_cake': 1})]),
        node(when=FREE, text=["A loaf went stale. I have it in the window. People come and knock on it."]),
        node(when=SHARE, text=["Bread on Mondays, after the bell. It rises! You have to watch it, it does not know when to stop."]),
        node(text=["I do bread, sugar and pie. The pie is not for sale to people who want to know what is in it.", "The carp likes coins. He is not greedy. He likes to read them."])])

npc('carp', 'The Fountain Carp', 'Six hundred years in one fountain', look=fish('#e8a050', '#fbf0dc', length=18), voice=.5, idle=['Blub.', 'That was a mark. I know a mark when it hits me.', 'Round and round. It is a good round.'],
    talk=[
        node(when={'quest:carps_coin': 'step:tell'}, text=["That one. That was the first. I had only been a carp for a week.", "Somebody sat on the rim, tired, with sawdust on their knees, and threw it in without making a wish.", "They had a dog. It drank some of me."], ask=[opt('What was on the coin?', goto='coin')]),
        node('coin', text=["A small city, and a stone in its square. I have had a long time to look at it.", "They said: there. Now I have been here. Then they hummed, and went.", "You keep it. I know it by heart."], ask=[opt('Thank you.', do=['signal:carp_told', 'give:worn_coin'])]),
        node(when={'quest:carps_coin': 'new'}, text=["Blub. You have a pocket that jingles. I heard you from the bridge.", "Throw one in. I will tell you something for it. I remember every coin."], ask=[opt('All right.', do=['start:carps_coin']), opt('You are a fish.', goto='fish')]),
        node('fish', text=["You are a person. We need not make a thing of it."], ask=[opt('Fair enough.', do=['start:carps_coin'])]),
        node(when=FREE, text=["I have had a thought, and then a different one. It is dizzying.", "Blub."]),
        node(text=["Blub.", "The water remembers it is falling. It has been very patient."])])

npc('verity', 'Verity Knapp', 'Umpire, since the founding', look=person('#b97d58', '#e9e6e2', WHITE, DARK, 'coat', hat='tall', hair_style='bun', age='old', extra=[P('whistle', (0, 21, -4), [B((-1, 0, -2), (2, 2, 3), '#e7b84a', 'metal')], parent='head')]), voice=1.1,
    idle=['Four all. It is always four all.', 'That was in. It was in the last eleven thousand times too.', 'Quiet, please. Somebody is about to serve.', 'I had a whistle. It is still going.'],
    talk=[
        node(when={'quest:four_all': 'new'}, text=["Shh. Match point. It has been match point for four hundred years.", "Nobody here can finish anything, you see. Lovely players. No ending.", "But you are not from here. Are you busy?"],
             ask=[opt('What are the rules?', goto='rules'), opt('I will play them.', do=['start:four_all', 'signal:fives_start'])]),
        node('rules', text=["Hit the ball. It goes where you look. In through their arch, five times, before they do it to you.", "Jump and hit it on the way down if you want it to hurt.", "Do not bring a bell. There is nothing in the rules about a bell. Do not tell anybody that I said so."],
             ask=[opt('Play.', do=['start:four_all', 'signal:fives_start']), opt('Later.')]),
        node(when={'quest:four_all': 'done'}, text=["It ended. I went home that evening. There was no evening, but I went home anyway.", "Another? They have been practising. They have been practising since the founding."],
             ask=[opt('Another.', do=['signal:fives_start']), opt('What do I get for it?', goto='prize'), opt('The rules again?', goto='rules')]),
        node('prize', text=["Bell metal for winning. Something shinier if they get two or fewer.", "Let them have one at the most and you may take the practice machine. It has never missed. It has never stopped, either.", "And there is the list of best times. You are welcome to be on it. It is a short list."], ask=[opt('Play.', do=['signal:fives_start']), opt('Later.')]),
        node(text=["First to five. Theirs is the arch in the east. Or the west. It is the one with Uncle Wall in it."], ask=[opt('Play.', do=['signal:fives_start']), opt('The rules again?', goto='rules'), opt('Not now.')])])

# --- the main quest ---------------------------------------------------------------------------------------------------
quest('ever_well', 'Ever Well', cat='main', giver='patience', why='In this city everything waits, and something under it is getting tired of that.', steps=[
    step('gardener', 'Talk to Patience Orme, the gardener by the roses (right click)', 'talk:patience', pin='patience'),
    step('ring_first', "Your pale hearts are harm that waits. Eat Patience's bread, stand by the wheelbarrow, then hold the handbell and right click", 'signal:first_ring', pin='point:barrow', done=['say:"Whatever you hit waits as well. Hit it often. Ring once."']),
    step('auditor', 'Talk to Constant Crane, the man in the white coat on the path (right click)', 'talk:crane', pin='crane'),
    step('ringer', 'Talk to Hopestill Wray. Hers is the first house on the right behind the south gate of Everwell', 'talk:hopestill', pin='hopestill', done=['give:held_breath*2', 'give:last_note', 'give:bell_metal*8', 'say:Hopestill gives you two Held Breaths, a Last Note and eight Bell Metal: enough for one Seraphic weapon at the forge in the Workshop. Make it before you climb the tower. Your Gate Key takes you there.']),
    step('clapper', 'Climb the Falling Tower and beat the Bellkeeper. The way starts at the planks north-west of Quorum House. Do not ring on the loose steps, they fall', 'boss:bellkeeper', pin='point:falling_tower', done=['give:great_clapper', 'set:bell=fetched', 'set:crane_at=audit'])],
    reward=['bell_metal*6', 'xp:300'], then='the_curtain')
quest('the_curtain', 'What the Drawer Said', cat='main', giver='crane', why='Somebody sealed the lower doors. There must be a form for it.', needs={EW: 'done'}, steps=[
    step('drawer', 'Go to the House of Audit. Right click the black drawer in the back wall. Auditor-General Strake stands in front of it: beat her or run past', 'use:struck_drawer', pin='point:struck_drawer', done=['give:crumpled_order']),
    step('crane_drawer', 'Talk to Crane, beside the black drawer (right click)', 'talk:crane', pin='crane', done=['set:crane_at=quorum']),
    step('curtain', 'Go back to Everwell. Right click the red curtain at the back of Quorum House, the great hall in the middle', 'use:founders_curtain', pin='point:curtain', done=['set:curtain=open']),
    step('founder', 'Talk to Prudence Arkwright beside the curtain and hear her out (right click)', 'signal:heard_founder', pin='point:founder_chair', done=['set:crane_at=under'])],
    reward=['bell_metal*6', 'gold_thread*4', 'xp:300'], then='two_columns')
quest('two_columns', 'Two Columns', cat='main', giver='prudence', why='She told you to go and look at them. So go and look.', needs={CUR: 'done'}, steps=[
    step('gallery', 'Take the winding stair in Quorum House down to the round Screw Gallery', 'visit:screw_gallery', pin='point:screw_gallery'),
    step('under', 'Step off the edge into the well beside the gallery. You land softly. Then follow the light to the great wrist', 'visit:the_palm', pin='point:the_palm'),
    step('voice', 'Talk to Crane under the wrist (right click)', 'talk:crane', pin='point:crane_under', done=['set:crane_at=quiet', 'set:book=open']),
    step('up', 'Go back to where you landed and step into the water in the glass shaft. It carries you up', 'signal:back_up', pin='point:water_shaft'),
    step('ledger', 'Go to the Quiet Quarter, south-west of the city. Right click the Closed Book on its table', 'use:closed_book', pin='point:closed_book', done=['give:two_columns']),
    step('left_shoulder', 'Talk to Crane beside the book and tell him what it says (right click)', 'signal:told_crane', pin='crane')],
    reward=['held_breath*1', 'xp:400'], then='whose_account')
quest('whose_account', 'Whose Account', cat='main', giver='hopestill', why='Both sides move in the same hour, and you can only reach one of them.', needs={COL: 'done'}, steps=[
    step('whom', 'Tell Hopestill whom you will stop, Prudence or the Hand. You can fight the other one later', 'signal:chosen', pin='hopestill'),
    step('stop', 'Stop Prudence Arkwright in the Screw Gallery. Take the winding stair in Quorum House down', 'signal:stopped_one', pin='point:screw_gallery', done=['set:crane_at=roof'], when={'stopped': ['prudence', 'unknown']}),
    step('stop_hand', 'Stop the Hand of Renewal in the Garden Fives, west of the city', 'signal:stopped_one', pin='point:garden_bed', done=['set:crane_at=roof'], when={'stopped': 'hand'}),
    step('hang', 'Step into the rising water beside Quorum House and let it carry you up. Then right click the Great Bell to hang the clapper', 'use:great_bell', pin='point:great_bell', done=['vote:everwell_bell']),
    step('vote', 'Right click the Great Bell again and vote on how things may end here', 'vote:everwell_bell', pin='point:great_bell')],
    reward=['nine_page*1', 'held_breath*1', 'bell_metal*8', 'xp:800', 'flag:ability_ring_out'], then='the_ninth_room')
quest('the_ninth_room', 'The Ninth Room', cat='main', giver='clement', why='Nine rooms were built, and eight were used.', needs={ACC: 'done'}, steps=[
    step('clement', 'Go to the View at the north edge of the land and talk to Clement Pugh (right click)', 'talk:clement', pin='clement'),
    step('room', 'Take the stair beside him down into the ninth room', 'visit:ninth_room', pin='point:ninth_room', done=['set:empty_throne:gate=open', 'set:worldkeepers:act=4', 'popup:The door behind it is open']),
    step('door', 'Walk past the flower to the end of the balcony and through the open door. It leads to the Empty Throne', 'signal:through', pin='point:throne_door')],
    reward=['last_note*1', 'xp:500', 'resident:clement'])

vote('everwell_bell', 'The bell can ring again. How may things end in Everwell?',
     keep=choice('Wedge the bell', 'The clamps are tightened and the Fall is propped up. Nothing ends, and 236 people have breakfast tomorrow.', 'Hopestill and her child. Comfort. The Hands under the floor.'),
     free=choice('Ring it once, hard', 'Things can end again, and begin. One long evening, while the note fades.', 'The 236, all at once. Crane is one of them.'),
     share=choice('A small stroke each evening', 'At dusk it rings in one street. Whoever is ready goes there. The others mend what can be mended that day.', 'Everybody, a little. Everyone gets a goodbye, and everyone has to say one.'),
     do={'keep': ['set:crane=waiting', 'set:crane_at=square'], 'free': ['set:crane=waiting', 'set:crane_at=bench', 'start:a_bench'], 'share': ['set:crane=day_chosen', 'set:crane_at=square']})

# --- side quests ------------------------------------------------------------------------------------------------------
quest('a_bench', 'A Bench in Bell Street', cat='world', giver='crane', why='He asked if you would mind.', needs=FREE, steps=[
    step('sit', 'Talk to Crane on the bench at the end of Bell Street (right click)', 'signal:asked_to_stay', pin='point:crane_bench'),
    step('stay', 'Stay beside the bench for one minute', 'signal:sat_with_crane', pin='point:crane_bench', done=['set:crane=gone', 'give:innkeeper_card', 'give:cranes_ledger'])], reward=['held_breath*1', 'bell_metal*4', 'xp:300'])
quest('keep_knitting', 'Four Thousand and One', cat='world', giver='hopestill', why='She has run out of wool, and not out of evenings. There are no evenings.', needs=KEEP, steps=[
    step('wool', 'Bring Hopestill six Stillwool. Still Lambs in the Quiet Quarter and on the Lawns drop it, and Remember Tuck the baker sells it', 'bring:stillwool*6>hopestill', pin='hopestill')], reward=['small_sock*1', 'gold_thread*4', 'morning_lamp*4', 'held_breath*1', 'coin*12', 'xp:300'])
quest('the_walk', 'His Boots', cat='world', giver='thankful', why='She is ready. He is looking for his boots.', needs=SHARE, steps=[
    step('comfort_ready', 'Talk to Comfort in the Quiet Quarter and offer to walk ahead (right click)', 'signal:walk_begins', pin='comfort'),
    step('street', 'Walk to the bench at the end of Bell Street and ring your handbell (hold it, right click)', 'signal:ring_at_crane_bench', pin='point:crane_bench', done=['say:Behind you somebody says: "Not today, I think." Somebody else breathes out.'])], reward=['morning_lamp*4', 'held_breath*1', 'coin*12', 'xp:300'])
quest('ten', 'Ten', cat='world', giver='increase', why='He wants a birthday. It takes a cake that somebody has finished.', steps=[
    step('batter', "Make a Cake That Will Not Rise on a crafting table: 3 Waitfruit, 1 Patience's Bread, 1 Sugar. Remember Tuck sells bread and sugar, Waitfruit grows on bushes in the Orchards", 'have:raw_cake', pin='remember'),
    step('rise', "Stand beside Remember Tuck's oven and ring your handbell (hold it, right click)", 'signal:ring_at_oven', pin='point:oven', done=['take:raw_cake', 'give:birthday_cake*2', 'popup:IT ROSE!']),
    step('bring', 'Bring Increase his cake', 'bring:birthday_cake*1>increase', pin='increase'),
    step('tooth', 'Stand beside Increase and ring your handbell once more', 'signal:ring_at_increase_bench', pin='point:increase_bench', done=['give:milk_tooth_nine', 'popup:PLOP!'])], reward=['bell_metal*4', 'halo_wire*3', 'coin*12', 'xp:250'])
quest('four_thousand_socks', 'Four Thousand Socks', cat='world', giver='hopestill', why='Somebody must need one sock.', steps=[
    step('give_increase', 'Bring Increase a sock (right click him)', 'bring:small_sock*1>increase', pin='increase'),
    step('give_clement', 'Bring Clement Pugh a sock', 'bring:small_sock*1>clement', pin='clement'),
    step('give_wait', 'Bring Wait Barlow a sock. He hangs beside a ladder in the Fall, past the café', 'bring:small_sock*1>wait', pin='wait'),
    step('give_comfort', 'Bring Comfort a sock, in the Quiet Quarter', 'bring:small_sock*1>comfort', pin='comfort')], reward=['stillwool*6', 'bell_metal*4', 'coin*12', 'xp:250'])
quest('table_on_the_stone', 'The Table on the Stone', cat='world', giver='temperance', why='The stone is falling. The tea is on.', steps=[
    step('temperance', 'Talk to Temperance Gow about moving her café (right click)', 'signal:asked_temperance', pin='temperance'),
    step('metal', 'Bring Temperance four Bell Metal. Four scraps make one at a forge. For scraps, mine a Bell Vein and ring beside it', 'bring:bell_metal*4>temperance', pin='temperance')], reward=['founders_pie*4', 'pocket_steps*1', 'gold_thread*4', 'halo_wire*2', 'coin*20', 'xp:250'])
quest('balance_the_account', 'Balance the Account', cat='class', giver='patience', why='Take what comes, make it good again, and ring once.', steps=[
    step('balance', 'Finish two enemies with one ring and lose no heart. Let them hit you, hit both until ENOUGH! shows, eat until the bar says Made good, then ring. The House of Audit always has some', 'signal:balanced', pin='house_of_audit')], reward=['held_breath*1', 'xp:300'])
quest('why_five', 'Why Five', cat='discovery', giver='experience', why='Eight fives are forty. That is not the interesting part.', steps=[
    *[step(f'five_{k}', f'Walk up to the five white pillars, group {k} of 8', f'visit:five_{k}', pin=f'point:five_{k}', any=True) for k in range(1, 9)],
    step('tell', 'Talk to Experience Moll at the south gate about what you drew', 'talk:experience', pin='experience')], reward=['midwifes_watch*1', 'bell_metal*4', 'marble_dust*8', 'xp:300'])
quest('what_the_order_left_out', 'What the Order Left Out', cat='discovery', giver='silence', why='Someone cut the last map in four and filed the pieces apart.', needs={CUR: ['active', 'done']}, steps=[
    step('quarters', 'Search the House of Audit for four pieces of a map. One is on the ground floor, three are in the corners of the gallery upstairs', 'have:map_quarter*4', pin='house_of_audit'),
    step('map', 'Bring the four pieces to Silence Dray at the front desk. She puts them together', 'bring:map_quarter*4>silence', pin='silence', done=['give:struck_map'])], reward=['road_seal*1', 'ledger_quill*3', 'xp:300'])
quest('carps_coin', "The Carp's Coin", cat='discovery', giver='carp', why='He remembers every coin. The first one best.', steps=[
    step('throw', 'Right click the blue and gold stone on the edge of the fountain to throw in a coin', 'use:wishing_rim', pin='point:wishing'),
    step('tell', 'Talk to the carp in the fountain about the first coin (right click)', 'signal:carp_told', pin='carp')], reward=['last_note*1', 'xp:200'])
quest('gap_in_the_tune', 'The Gap in the Tune', cat='discovery', giver='patience', why='Seven street bells, and one of them is cracked.', steps=[
    step('tune', 'Right click the six good street bells from the lowest note to the highest. The light leads to the next one. A wrong bell starts the tune again', 'signal:tuned', pin='point:bell_2')], reward=['last_note*1', 'xp:250'])
quest('one_ring', 'Three Rings', cat='mastery', giver='thankful', why='He counted the rings that day. Three would have done.', needs={EW: 'done'}, steps=[
    step('one', 'Right click the stone below the Falling Tower to fight the Bellkeeper again. Win with three rings at most: ring only when ENOUGH! stands above him', 'signal:one_ring', pin='point:bell_stone')], reward=['held_breath*2', 'xp:500'])
quest('the_other_account', 'The Other Account', cat='mastery', giver='clement', why='You could only reach one of them that day. The other is still curious.', needs={ACC: 'done'}, steps=[
    step('other', 'Fight Prudence, whom you did not stop, in the Screw Gallery under Quorum House', 'signal:stopped_other', pin='point:frame_spot', when={'stopped': ['hand', 'unknown']}),
    step('other_hand', 'Fight the Hand, which you did not stop, in the Garden Fives west of the city', 'signal:stopped_other', pin='point:garden_bed', when={'stopped': 'prudence'})], reward=['held_breath*2', 'xp:600'])

quest('four_all', 'Four All', cat='world', giver='verity', why='It has been match point for four hundred years. Somebody from outside could end it.', steps=[
    step('win', 'Talk to Verity Knapp at the court and choose Play. Hit the ball (left click), it flies where you look. Five goals in the arch ahead of you win', 'signal:won_fives', pin='verity')], reward=['bell_metal*6', 'gold_ingot*5', 'coin*12', 'xp:350'])

collect('last_sentence', 'Last Sentences', [
    'Tell my brother the ladder was not his fault.', 'The spare key is under the wrong pot. I moved it.', 'I did like the blue one. I said I did not mind.', 'Somebody feed the cat. She will say she has been fed.',
    'It was me who broke the jug.', 'I would have said yes, if you had asked a second time.', 'The recipe says two eggs. It is three. It has always been three.', 'I was not asleep. I heard you sing.',
    'Please return the library book. Say I was held up.', 'Do not sell the piano. Nobody plays it. Do not sell it.', 'I counted the steps. There are ninety-one. You owe me a drink.', 'Tell her that I waited at the other gate.',
    'I never understood the joke. I laughed because you did.', 'The dog was the good one. We were lucky to be his.', 'Let the little one win at cards sometimes.', 'I am not afraid. I am a bit cross.',
    'You were right about the roof.', 'I left the lamp on for you. I know you do not like the dark.', 'Thank the woman with the plums. I never got her name.', 'There is a letter in the clock. Read it sitting down.',
    'I forgave you years ago. I forgot to mention it.', 'It was a perfectly good hat.', 'Say my name wrong, the way you do.', 'Please tell the innkeeper that the soup was excellent. I never said so. He would have asked for my coat. C. Crane.'],
    'letter', ['#efe9dc', '#1e1a22', '#f6c99a'], n=24, reward=['held_breath*2', 'xp:500'], text='Twenty-four of the 236 have one thing they would like to have said.')

# --- afterwards -------------------------------------------------------------------------------------------------------
for at, point in dict(audit='crane_audit', quorum='crane_quorum', under='crane_under', quiet='crane_quiet', roof='crane_roof', square='crane_square', bench='crane_bench').items(): change({'crane_at': at}, [move('crane', f'point:{point}')])
# The more is found out, the less gold is left on the roofs, one part of the city at a time.
def coat(old, new): return {old + s: new + s for s in ('', '_stairs', '_slab', '_wall')}
for when, gilt in (({'bell': 'fetched'}, 'gilt_street'), ({'curtain': 'open'}, 'gilt_quorum'), ({'book': 'open'}, 'gilt_rim'), ({'stopped': ['hand', 'prudence']}, 'gilt_terrace')): change(when, [swap('everwell', coat(gilt, 'bare_tile'))])
ENDS = {**coat('gilt_bell', 'bare_tile'), 'cracked_gilt': 'cracked_grey', 'halo_gold': 'cracked_gilt', 'waiting_saint': 'seated_saint', 'still_candle': 'spent_candle', 'hung_bird': 'air', 'old_dog': 'dogs_basket', 'cherry_leaves': 'clipped_hedge'}
change({'bell': 'hung'}, [put('everwell', 'clapper_hung'), swap('everwell', ENDS), skylook(sky(time=3800, fog='#e6ded6', sky='#86b2e2', light=.3, clouds=False, fog_near=170, fog_far=640))])
change({'curtain': 'open'}, [spawn('prudence', 'point:founder_chair')])
change({'bell': 'fetched'}, [spawn('thankful', 'point:rudd_home')])
change({'book': 'open'}, [move('hopestill', 'point:hopestill_quiet')])
change({'stopped': 'prudence'}, [gone('prudence'), move('crane', 'point:crane_wall')])
change({'stopped': 'hand'}, [move('crane', 'point:crane_quorum')])
change({'resolution': 'known'}, [move('clement', 'point:clement_view')])
change({'resolution': 'keep', 'prudence_alive': 'yes'}, [spawn('prudence', 'point:founder_square')])
change({'resolution': ['free', 'share'], 'prudence_alive': 'yes'}, [spawn('prudence', 'point:founder_quiet')])
change({'crane': 'gone'}, [gone('crane'), swap('everwell', {'crane_bench': 'coat_bench'})])
change(KEEP, [swap('everwell', {**coat('bare_tile', 'gilt_bell'), 'cracked_grey': 'cracked_gilt', 'seated_saint': 'waiting_saint', 'spent_candle': 'still_candle'}), put('everwell', 'stair_kept'), put('everwell', 'fall_kept'), skylook(sky(time=1000, fog='#ffffff', sky='#cfe2ee', light=.35, fog_near=70, fog_far=320))])
change(FREE, [put('everwell', 'stair_freed'), put('everwell', 'fall_freed'), skylook(sky(time=12600, fog='#e9a27c', sky='#8f7fb0', light=.3, stars=True, fog_near=100, fog_far=460)), gone('comfort'), move('thankful', 'point:rudd_free'), move('temperance', 'point:temperance_free'), move('wait', 'point:bell_street'), move('increase', 'point:increase_quiet'), stop_spawn('faller'), stop_spawn('gold_mender')])
change(SHARE, [swap('everwell', coat('bare_tile', 'pale_slate')), put('everwell', 'stair_shared'), put('everwell', 'fall_shared'), skylook(sky(time=11400, fog='#f6c99a', sky='#b3bfe0', light=.3, fog_near=95, fog_far=440)), move('temperance', 'point:temperance_shared'), stop_spawn('gold_mender')])
