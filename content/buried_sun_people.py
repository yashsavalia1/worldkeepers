from wk import *

KEEP, FREE, SHARE = ({'resolution': r} for r in ('keep', 'free', 'share'))
B_ = lambda *b: [B(*x) for x in b]
CHAIR = P('chair', (0, 14, 5), B_(((-5, 0, 0), (10, 1, 9), '#a07a54', 'wood'), ((-5, 1, 8), (10, 11, 1), '#a07a54', 'wood'), ((-5, -8, 0), (1, 8, 1), '#7a5a40', 'wood'), ((4, -8, 0), (1, 8, 1), '#7a5a40', 'wood')), role='sway')


def after(keep, free, share, do=()):
    """Three opening nodes, one per ending."""
    bye = [opt('Look after yourself.')] if not do else [opt('What do you have?', do=list(do)), opt('Look after yourself.')]
    return [node(when=w, text=t, ask=bye) for w, t in ((KEEP, keep), (FREE, free), (SHARE, share))]


# --- people of the first ten minutes ----------------------------------------------------------------------------------
npc('oda', 'Oda Brenn', 'Keeper of the west furnace', look=person('#c98f6a', '#5a3524', '#a8472e', '#4a3a36', style='apron', hair_style='bun', hat=('bandana', '#d8b45a')), voice=.95,
    idle=['Back of the hand, always. The palm lies to you.', 'Third pipe from the left is sulking again.', 'If you smell mint, that is the Rime coming in. Shut something.', 'One more shovel. There is always one more shovel.', 'The old range walks. It goes and stands next to whoever is cold. I have tried explaining a kitchen to it.'],
    talk=after(["It holds. The whole of Fifth Street is warm.", "Pell still knocks before bed. She counts to three and waits. Then she says goodnight to the wall."],
               ["Mind the ice on the step. We are down to one furnace, and we take turns sitting near it.", "I was angry for nine days. Then Pell showed me the hole in the roof. There was a star in it."],
               ["Whose turn is it? Mine. It is always mine, I wrote the list.", "It came by at our noon and looked in at the window. Pell gave it a button."]) + [
        node(when={'quest:cold_line': 'step:meet'}, text=["You came through the stone? Good. You have hands.", "My daughter sleeps in her coat now. Can you help me get the west furnace running before dark?"],
             ask=[opt('Show me.', goto='heat'), opt('Where am I?', goto='where'), opt('Before dark? It is a cave.', goto='dark')]),
        node('where', text=["Stoke. Six streets down, six hundred and forty people, one Lamp.", "That is the Lamp. You will have noticed it."], ask=[opt('And the furnace?', goto='heat')]),
        node('dark', text=["The Works turn the Lamp down at nine. After that it swings a little, all by itself. We set our clocks by it.", "Six weeks ago the west line went cold. Now it is dark all day on our side."], ask=[opt('Show me.', goto='heat')]),
        node('heat', text=["Here, a heatglass. It shows how much you are carrying. Under twenty-five you go slow, at a hundred you cook.", "Stand by the lift boiler until you glow. Then let it all go into that brass cup. We call that venting."],
             ask=[opt('Stand by the boiler. Glow. Vent.', do=['give:heatglass', 'signal:heatglass_given']), opt('And if I boil?', goto='boil')]),
        node('boil', text=["Then you say a word my daughter is not allowed to know, and you vent anyway."], ask=[opt('Right.', do=['give:heatglass', 'signal:heatglass_given'])]),
        node(when={'quest:cold_line': 'step:lift'}, text=["Boiler. Glow. Brass cup.", "It is easier than it sounds. Everything here is easier than it sounds, except the stairs."], ask=[opt('I lost my heatglass.', do=['give:heatglass']), opt('On my way.')]),
        node(when={'quest:cold_line': 'step:down'}, text=["Fifth Street, west side. The one with no light in it.", "Take the lift, or the stairs if you want to meet people."], ask=[opt('On my way.')]),
        node(when={'quest:cold_line': ['step:stones', 'step:pilot']}, text=["That is the pilot light. That was the pilot light.", "The warm stones by the door still have something in them. Right-click one, carry the heat over, and vent beside the pilot light."], ask=[opt('Take, carry, vent.')]),
        node(when={'quest:cold_line': 'step:valve'}, text=["The pilot is on, and nothing is coming down the line. So the line is blocked further up.", "It wants a relief valve. Three embersteel and one slag shard. There is a seam up on the plain, west of the shaft. Take my pickaxe."],
             ask=[opt('How do I smelt it?', goto='smelt'), opt('I will make one.')]),
        node('smelt', text=["In any furnace. Ruth on Third Street has a good one and will let you know it.", "A slag shard you get from the brown glass by the seam, or in the big heaps. Hit it and mind your eyes. Ruth sells them for coal, too."], ask=[opt('I will make one.')]),
        node(when={'quest:cold_line': 'step:fit'}, text=["That is a proper valve. My grandmother would have complained about it, so it is good.", "The break is up top, west of the shaft. Look for the green pipe that hisses."], ask=[opt('I will fit it.')]),
        node(when={'quest:cold_line': 'step:knock'}, text=["Put your hand here. No, on the gauge. It goes up and down. Up and down. That is not pressure.", "My grandmother had a rhyme. 'When it knocks, get the children to the lift.' Nobody remembers why."],
             ask=[opt('It sounds like a heart.', do=['signal:heard_knock'], goto='heart'), opt('Could be air in the pipes.', do=['signal:heard_knock'], goto='air')]),
        node('heart', text=["I was hoping you would say air.", "The line runs to the royal mines, and the pump there has stopped. And Tam in the reading room went white when I asked about the knocking."], ask=[opt('I will look at both.')]),
        node('air', text=["Forty-one years I have been listening to air in pipes.", "The line runs to the royal mines. The pump there has stopped. And Tam in the reading room went white when I asked about the knocking."], ask=[opt('I will look at both.')]),
        node(when={'quest:two_leads': 'step:back'}, text=["The street is warm. I should be singing. But the moment your pump started, the big gauge in the Works dropped by a third.", "Pump on, Lamp down. Two hundred and fifty years of charts, and every one of them is a heartbeat. Tell me I am being silly."],
             ask=[opt('You are not being silly.', goto='temple'), opt('What is up there, where the chain goes?', goto='temple')]),
        node('temple', text=["There is a seventh lift. South, past the white hills. The chain that holds the Lamp goes all the way there and somebody holds the other end.", "Take bread. If there is anyone up there, they have not had any."], ask=[opt('I will go and see.', do=['give:stokebread*4'])]),
        node(when={'quest:two_leads': 'active'}, text=["The mines are north-west, under the smoke. Lodd is there, he will hum at you.", "Tam is on Second Street and is pretending to read."], ask=[opt('Still on it.')]),
        node(when={'quest:the_lamp': ['step:ask_tove', 'step:ask_dell', 'step:ask_pell']}, text=["An egg.", "Who else knew?"], ask=[opt('One person. She has been sitting with it.', goto='sitting')]),
        node('sitting', text=["All that time.", "Then somebody should go and tell the others before I start shouting. Ask Tove. Ask Dell. Ask my daughter, she will have an opinion."], ask=[opt('And yours?', goto='yours')]),
        node('yours', text=["I have kept a fire for my child for eight years. I never asked whose fire it was."], ask=[opt('...')]),
        node(when={'quest:the_lamp': 'step:decide'}, text=["It knocked back. I heard it from here.", "Well. It is not a thing one person should say alone."], ask=[opt('Let us decide.', do=['vote:egg']), opt('Not yet.')]),
        node(when={'quest:the_lamp': 'step:touch'}, text=["It is out there at the end of the Reach. I have polished that rail for twenty years and never touched the thing.", "Whatever you do, do it with a warm hand."], ask=[opt('I will.')]),
        node(text=["If you are cold, stand there. If you are hot, stand there and complain."], ask=[opt('Do you trade?', do=['shop']), opt('Thank you.')])],
    shop=[('coal*8', 'stokebread*2'), ('raw_embersteel*2', 'embersteel*1'), ('coal*4', 'pipe_soup*1'), ('embersteel*2', 'warm_stone*1')])

npc('pell', 'Pell Brenn', 'Eight, and three quarters', look=person('#c98f6a', '#6a3f28', '#c4573a', '#4a3a36', style='coat', hair_style='long', age='child'), voice=1.55,
    idle=['One, two, three.', 'This button is from a coat that had a dog in it.', "I'm not cold. It's a warm coat. I'm just wearing it.", 'Shh. It is thinking.'],
    talk=after(["I did three. It did not do three.", "Mum says it is only resting. Mum says that about the cat as well, and the cat died."],
               ["It had to duck. Did you see? It had to duck for the pipes and it said sorry with its feet.", "My room is cold but there is snow in it. Actual snow. I named some."],
               ["It is Thursday, so it is our noon. Come and look, it does a thing with its neck.", "I am on the coal list. I am the youngest person on the coal list. I am allowed one lump."]) + [
        node(when={'quest:the_lamp': 'step:ask_pell'}, text=["I KNEW it. I did three and it did three. Pipes don't count.", "Is it cold in there?"], ask=[opt('No. It is warm, and it is nearly ready.', goto='ready'), opt('What do you think we should do?', goto='think')]),
        node('ready', text=["Ready like a loaf or ready like me for school?", "Because I'm never ready for school, and they make me go anyway."], ask=[opt('What should we do?', goto='think')]),
        node('think', text=["Knock first. You always knock first.", "Then ask it. It won't say anything, but you have to ask."], ask=[opt('I will knock.', do=['signal:asked_pell'])]),
        node(when={'quest:cold_line': 'done'}, text=["It knocks back. I did three and it did three.", "Mum thinks it's the pipes. Do you have any buttons? Old ones? I'm sewing a coat back together."],
             ask=[opt('How many are missing?', goto='buttons'), opt('I will keep an eye out.')]),
        node('buttons', text=["Twenty-four. Everybody who came down from upstairs scratched their name in one, so the coats would find their way home.", "Then they all swapped, because children. They are everywhere. One was in a hen."], ask=[opt('In a hen.', goto='hen'), opt('I will look.')]),
        node('hen', text=["She was fine. She laid it."], ask=[opt('Good hen.')]),
        node(text=["Are you the one who fixes it?", "I'm not asleep. I'm resting in my coat."], ask=[opt('I am working on it.'), opt('What is that knocking?', goto='knock')]),
        node('knock', text=["You can hear it too? Put your ear on the pillow. Not that one, that one is Gerald's."], ask=[opt('Who is Gerald?', goto='gerald')]),
        node('gerald', text=["The cat."], ask=[opt('Of course.')])])

npc('joss', 'Joss Hale', 'Lift boy, sixty-three', look=person('#e0b090', '#b0a090', '#7a2f2a', '#2a2a34', style='uniform', hat=('cap', '#7a2f2a'), hair_style='short', age='old'), voice=.85,
    idle=['Going down.', 'Mind the gap. The gap is a hundred paces deep.', 'Third Street: smiths, valves, language.', 'No goats after six.'],
    talk=after(["Going down? All lamps lit, all doors shut, all as it was.", "It used to swing at nine, you know. It doesn't now. I still look."], ["Lift works on Tuesdays. We carry the coal up by hand on the others.", "I have been a lift boy for forty-eight years and yesterday I saw weather. On my hat!"],
               ["Going down? You pull that lever. No, really, it is your shift.", "They let me ring the bell when it comes. One ring. I do two."]) + [
        node(text=["Lift boy. Since I was fifteen. Nobody has thought of another word.", "Top button goes up, bottom button goes down. It stops at every street, and so do I."],
             ask=[opt('What is on the streets?', goto='streets'), opt('How far down does it go?', goto='deep'), opt('Thank you.')]),
        node('streets', text=["First: the market, the Kettle, the Works. Second: school, books, and people who want to leave. Third: smiths.", "Fourth: baths and beds. Fifth: furnaces. Sixth: washing. After that it is just the Sump."], ask=[opt('What is in the Sump?', goto='deep')]),
        node('deep', text=["The great collar, where they draw the heat off. Hot as a stove and it hums.", "I had a cousin who worked there. He is still my cousin. He just doesn't blink much."], ask=[opt('Going down, then.')])])

npc('tove', 'Tove Kemp', 'Chief Fitter, head of the Works', look=person('#8a5a40', '#2a2024', '#4e6a62', '#33333c', style='uniform', hair_style='bun', hat=('goggles', '#d8b45a')), voice=.8,
    idle=['Six hundred and thirty-nine, six hundred and forty. Good.', 'Who left this valve at a quarter? Quarters are for people who cannot decide.', 'Write it down. If it is not written down it did not leak.'],
    talk=after(["Six hundred and forty, all warm. I count them every night.", "Then I go and look at the crack. It is one hand longer. I have written it down and I have not told anybody. Now I have told you."],
               ["Six hundred and forty. Do you know how I know? I went and knocked on every door. With a candle.", "We lost Sixth Street. We did not lose anybody in it. I would like that carved somewhere."],
               ["Four shifts, six hundred and forty names, no exceptions. I am on Sundays.", "I used to keep a machine running. Now I keep a rota. The machine complained less."]) + [
        node(when={'quest:the_lamp': 'step:ask_tove'}, text=["Say it again. Slowly.", "Six hundred and forty people. That is who I work for. Is it six hundred and forty-one?"],
             ask=[opt('What happens if it hatches?', goto='hatch'), opt('What happens if we keep it asleep?', goto='asleep')]),
        node('hatch', text=["We would have what is in the stoves and what is in the bunkers. I would have to close a street.", "Nobody would die. I would see to that. They would only hate me."], ask=[opt('And if we moved it?', goto='moved')]),
        node('asleep', text=["Then I give you every pipe I have, and nothing changes. That is the good thing about it. Nothing changes.", "You are looking at me. I know what I said."], ask=[opt('And if we moved it?', goto='moved')]),
        node('moved', text=["Moved. With what, a pram?", "...It would need a nest. And we would need shifts. Everybody, every week, for good. People will say yes on the first day. Ask me about the ninth."], ask=[opt('Thank you, Tove.', do=['signal:asked_tove'])]),
        node(when={'pump': 'running', 'quest:not_our_thread': 'new'}, text=["The pump is running and I am still a third short. So it goes somewhere.", "There is a pipe out south-east. We did not build it. Would you look at the bolts for me?"], ask=[opt('What about the bolts?', goto='bolts'), opt('I will look.', do=['start:not_our_thread'])]),
        node('bolts', text=["They turn the wrong way."], ask=[opt('I will look.', do=['start:not_our_thread'])]),
        node(when={'quest:not_our_thread': 'step:report'}, text=["District Four. We do not have districts. We have streets.", "Leave it. I will not cut a pipe when I do not know who is standing at the other end in their socks."], ask=[opt('Somebody left a note in it.', goto='note')]),
        node('note', text=["Oda. She did that a week ago and thinks I have not noticed.", "I had it checked for spelling."], ask=[opt('Good.', do=['signal:tap_reported'])]),
        node(text=["You are number six hundred and forty-one. I had to open a new page.", "That gauge on the wall is the Lamp's. Yes, it looks like the one on your wrist. We had a lot of the same glass."],
             ask=[opt('What is the Lamp?', goto='lamp'), opt('Do you trade?', do=['shop']), opt('I will not touch anything.')]),
        node('lamp', text=["A machine. Very old, very good, no manual.", "The Listeners will tell you something else. The Listeners have never carried coal."], ask=[opt('I see.')])],
    shop=[('embersteel*1', 'riveted_pipe*8'), ('embersteel*1', 'embersteel_plate*6'), ('embersteel*2', 'heat_socket*1'), ('embersteel*1', 'stoke_lantern*3'), ('cog*2', 'embersteel*1')])

npc('dell', 'Dell Rusk', 'Speaks for the Listeners', look=person('#d8a888', '#a85a3a', '#5a4a6a', '#3a3040', style='robe', hair_style='long'), voice=1.05,
    idle=['Shh.', 'There. No. That was a kettle.', 'Put your ear here. No, properly. It will hurt a bit.', 'The Works know. They count better than they hear.'],
    talk=after(["I can still hear it. It is slower.", "They say I will get used to that. I am so afraid I will get used to that."], ["It is quiet. I sat down on the stairs and there was nothing to listen to, and I laughed until Nan brought me soup.", "I carry coal now. Two buckets, every morning. The Works were right, it is heavy."],
               ["Every noon I stand under it and do not listen to anything.", "They gave me the Wednesday night furnace. I have never been so tired. I sleep like a stone."]) + [
        node(when={'quest:the_lamp': 'step:ask_dell'}, text=["You saw it. You saw it move.", "I have been telling people for eleven years, and I never once thought about what I would do if I was right."], ask=[opt('What do you want to do?', goto='want'), opt('Are you all right?', goto='right')]),
        node('right', text=["No. Yes. Give me a minute. It has been calling for somebody, all this time, and we put a tap on it."], ask=[opt('What do you want to do?', goto='want')]),
        node('want', text=["Let it out. It is a child in a cellar.", "And then I look at Nan, with her washing, and the three Kemp babies on Sixth. I am not stupid. I know what I am asking for."], ask=[opt('Thank you, Dell.', do=['signal:asked_dell'])]),
        node(when={'quest:shut_off': 'new', 'quest:cold_line': 'done'}, text=["Something walks on Sixth Street at night and closes valves. It is thin and it squeaks.", "The Works say it was taken apart before I was born. Would you tell it that?"], ask=[opt('I will tell it.', do=['start:shut_off']), opt('Not tonight.')]),
        node(when={'quest:shut_off': 'step:tell'}, text=["It has stopped squeaking.", "It was built to be fair, you know. Everybody the same. It just kept rounding down."], ask=[opt('It is done.', do=['signal:shut_off_told'])]),
        node(text=["You have a good ear. Left one. Do you see mine? It is flat. Eleven years on hot pipes.", "It is alive, and it is not happy. The Works call that a rattle."], ask=[opt('How do you know?', goto='know'), opt('What is the circle with the crack?', goto='mark'), opt('Hm.')]),
        node('know', text=["Machines do not stop when you sing to them."], ask=[opt('Do you sing to it?', goto='sing')]),
        node('sing', text=["Badly. Four notes, from the pump families. Nobody knows how it goes on."], ask=[opt('Good night, Dell.')]),
        node('mark', text=["Ours. You will find it scratched into things on the way east, through the pale wood.", "Somebody drew it long before us. We just thought it looked right."], ask=[opt('Thanks.')])])

npc('tam', 'Tam Gall', 'Archivist, Second Street', look=person('#e0b898', '#8a8078', '#6a5a40', '#3a3430', style='coat', hair_style='bald', hat=('goggles', '#c9ced6')), voice=.9,
    idle=['Lick, turn. Lick, turn.', 'We have eleven books about pipes and one about sheep. Everybody wants the sheep.', 'Please do not read that one aloud.'],
    talk=after(["I put the charts back on the shelf. In order. Then I put the shelf back.", "I do sleep, thank you. In the afternoons. With the light on."], ["We burned the furniture first and the duplicates second. I chose them myself.", "The book about sheep is safe. I have it on me."],
               ["I have had to start a new shelf. 'Things that visit.' It has one entry and nine drawings of its feet.", "Pell did the drawings. The feet are very good."]) + [
        node(when={'quest:two_leads': 'active', 'item:heartbeat_charts': 1}, text=["You went. You have them under your arm. I can see the corner.", "My grandfather locked that library, and I have had the key for thirty years. I told people it was for the biscuit tin."], ask=[opt('Why did you say nothing?', goto='nothing'), opt('Take these to Oda with me.', goto='nothing')]),
        node('nothing', text=["Because then it would have been my turn to do something about it."], ask=[opt('It is everybody\'s turn now.')]),
        node(when={'quest:two_leads': 'active'}, text=["I can't tell you what is in there. I can tell you I have never slept well about it.", "I am going to look at this wall for a moment. I unlocked the library this morning. The wood is in the east. I am looking at the wall."],
             ask=[opt('Thank you for the wall.', goto='wall'), opt('Is it guarded?', goto='guard')]),
        node('wall', text=["It is a good wall."], ask=[opt('Goodbye, Tam.')]),
        node('guard', text=["By the filing system.", "I mean that. Do not go near the shelves when you glow. It hates that, and it has drawers."], ask=[opt('Noted.')]),
        node(text=["Welcome to the reading room. Quiet, please. And dry hands. And, if you could, less breathing.", "We close at nine, when the Lamp swings."], ask=[opt('Why does it swing?', goto='swing'), opt('Anything about a smith?', goto='smith'), opt('I am only looking.')]),
        node('swing', text=["The official answer is the draught.", "There is no draught at nine."], ask=[opt('Hm.')]),
        node('smith', text=["A tall one, burnt hands, about two hundred and twenty years ago. Measured the Lamp with a knotted cord and hummed the whole time.", "Wrote one line in our visitors' book: 'Coming along.' Then took a furnace keeper from Fifth Street along, and her good coat stayed on the hook."], ask=[opt('Who was she?', goto='hanne')]),
        node('hanne', text=["Hanne Brenn. She said she would only be gone for the one fire."], ask=[opt('Thank you.')])])

npc('wim', 'Wim Stam', 'President of the Upstairs Society, 80', look=person('#e8c0a0', '#e8e4dc', '#8a9a5a', '#5a5040', style='coat', hat=('straw', '#e8cf8a'), hair_style='beard', age='old', extra=[CHAIR]), voice=.75,
    idle=['When we go up, I am bringing a chair. People forget chairs.', 'Has anybody tried the door?', 'Snow is quiet. That is what my grandmother said. How can weather be quiet?', 'Eleven members. Twelve if the cat pays.'],
    talk=[node(when={'king': ['struck', 'released'], 'quest:tried_the_door': 'step:tell'}, text=["Open? Open how? Open like a door?", "...What does it do, the snow? Does it do anything?"], ask=[opt('It falls. It is quiet.', goto='quiet')]),
          node('quiet', text=["Quiet.", "Right. Right! Somebody take the other end of this chair."], ask=[opt('I will bring the sandwiches.', do=['signal:wim_told'])])]
    + after(["I went up again yesterday and sat for an hour. White, everywhere. My feet are still up there, I think.", "I would not live there. But I would not like to not know."], ["There is a hole in the roof! They are all very upset about it.", "I have been president for forty years and it came to us."],
            ["It gave me a sunburn. Me! I have had this hat for sixty years and yesterday I needed it.", "The society has forty-four members now. I have ordered chairs."]) + [
        node(when={'quest:tried_the_door': 'new'}, text=["Are you a member? No? You have the knees of a member.", "There is a stair in the north. Four hundred steps, and a door. In two hundred and fifty years nobody has asked if it is locked."],
             ask=[opt('Why not?', goto='whynot'), opt('I will try the door.', do=['give:sandwiches', 'give:hot_flask', 'start:tried_the_door']), opt('My knees say no.')]),
        node('whynot', text=["Because of the King Upstairs. He eats children who do not shut doors.", "I have shut every door in my life, and I am eighty, and I should like to see him about it."], ask=[opt('I will try the door.', do=['give:sandwiches', 'give:hot_flask', 'start:tried_the_door'])]),
        node(when={'quest:tried_the_door': 'done', 'quest:one_breath': 'new'}, text=["Now that we know it can be done, the children want to know if it can be done properly.", "No flask, no fire, no warm stone. One breath, bottom to top. Little Anni says you would not dare."], ask=[opt('Tell Anni to watch.', do=['start:one_breath']), opt('Anni is right.')]),
        node(text=["Sit down, sit down. Not on that one, that one is for upstairs."], ask=[opt('What do you miss about it?', goto='miss'), opt('Goodbye, Wim.')]),
        node('miss', text=["Nothing. I was born on Fourth Street. I have never seen a thing further away than that wall."], ask=[opt('...')])])

npc('crane', 'Auditor Crane', 'He has a ledger', look=person('#d8c0a8', '#5a5650', '#f0eee8', '#8a8a90', style='coat', hair_style='short', hat=('brim', '#e0dcd0')), voice=.88,
    idle=['The coat stays on, thank you.', 'Dust. It gets everywhere. Not you. Me.', 'I am only here to look at a lift.'],
    talk=after(["The account is closed. It balances.", "I came to say well done. I have been standing here for some time, trying to say it."], ["Something very large came through something very small. Nobody was hurt. I have written 'nobody', and underlined it, and my pen has stopped working.", "It looked at me. I should like that struck from the record."],
               ["There is no box on the form for this.", "I have drawn a box."]) + [
        node(when={'quest:two_leads': 'done'}, text=["You are going to the temple. I would rather you did not.", "If it wakes, it will call. Something very large will try to come through something very small."], ask=[opt('Who sent you?', goto='who'), opt('You know what it is.', goto='know')]),
        node('who', text=["My employers.", "That is the whole sentence. I have tried making it longer."], ask=[opt('Take the blanket at least.', goto='blanket')]),
        node('know', text=["I know what it says on the form. The form says 'fixture'.", "It has a pulse, for a fixture."], ask=[opt('I am still going.')]),
        node('blanket', text=["Mrs Brenn insisted. It smells of coal. It is the nicest thing anybody has given me this year."], ask=[opt('I am still going.')]),
        node(text=["Good evening. Is it evening? They turn it down at nine, I am told.", "I would be obliged if you left the lift in the south alone. It is broken, and broken things are so peaceful."], ask=[opt('Are you cold?', goto='blanket'), opt('Who are you?', goto='who'), opt('No promises.')])])

# --- the streets ------------------------------------------------------------------------------------------------------
npc('marn', 'Marn Pike', 'Landlord of the Kettle', look=person('#b87a58', '#3a2a20', '#6a7a4a', '#4a3a30', style='apron', hair_style='beard'), voice=.7,
    idle=['Kettle is on. Kettle is always on, that is the name.', 'Soup or soup?', 'Beds upstairs, warm side a nugget more.', 'That table wobbles. It is the most popular one.', "I had a guest who jingled. Somebody else's rings, somebody else's belt. Own spoon, though."],
    shop=[('coal*4', 'pipe_soup*1'), ('embersteel_nugget*3', 'stokebread*3'), ('embersteel_nugget*4', 'crab_bun*1'), ('embersteel_nugget*3', 'mint_ice*2'), ('embersteel*2', 'hot_flask*1'), ('embersteel*2', 'cooling_flask*1')],
    talk=after(["Full house. Warm house. Nobody talks about the crack. It is the loudest thing in the room.", "Soup?"], ["Everybody sleeps here now, all of Sixth Street, on the tables, under the tables. It is horrible. I have never had such evenings.", "Soup? It is mostly hot water and singing."],
               ["Night shift eats first, that is the new rule. I invented it, because I am on night shift.", "It put its head in through the door once. I gave it a bun. It gave me a sunburn."], do=['shop']) + [
        node(when={'quest:supper': 'new'}, text=["Forty for supper, and nothing in the pot but hope.", "Sootcaps and sunwort, if you are going outside anyway. I pay in soup and gratitude, and also in metal."], ask=[opt('I will bring some.', do=['start:supper']), opt('What do you sell?', do=['shop']), opt('Another time.')]),
        node(when={'quest:supper': 'active'}, text=["Eight sootcaps, six sunwort. The caps grow where it is dirty. The wort grows where it is bright.", "The cat is not an ingredient. People ask."], ask=[opt('What do you sell?', do=['shop']), opt('Soon.')]),
        node(text=["Come in, shut the door, tell me who you are, in that order.", "You are the one with the valve. Oda's girl told everybody. She has a list."], ask=[opt('What do you sell?', do=['shop']), opt('What do people say about the Lamp?', goto='lamp'), opt('Good night.')]),
        node('lamp', text=["That it was better before. They have said that since before.", "My gran used to leave a saucer of milk on the Reach for it. We told her it was a machine. The milk was always gone."], ask=[opt('The cat?', goto='cat')]),
        node('cat', text=["That is what we said."], ask=[opt('Good night, Marn.')])])

npc('ruth', 'Ruth Anvers', 'Valve smith, Third Street', look=person('#6a4430', '#1e1a1d', '#8a4a30', '#2e2a30', style='apron', hair_style='short', hat=('goggles', '#f2a03a')), voice=.72,
    idle=['Hot side is that one. You will only ask once.', 'Lefty loosey. Unless it is that pipe in the south-east.', 'It is not crooked. The room is crooked.', 'A pickaxe that smelts while it digs. Thirty years I have stood at this furnace.'],
    shop=[('embersteel*3', 'heat_socket*1'), ('raw_embersteel*3', 'embersteel*2'), ('coal*6', 'slag_shard*2'), ('embersteel*1', 'steam_grate*1'), ('cog*3', 'embersteel*2')],
    talk=after(["Work never stops. Forty paces of new collar this month. I make them light, so that they do not weigh on it.", "I know that makes no difference. I make them light."], ["I make stoves now. Small ones. Everybody wants one with a face.", "This is number eighty-eight. It is called Gustav."],
               ["I have eleven apprentices, all of them over fifty, all of them on Tuesdays.", "They are terrible. We are going to need so many more valves."], do=['shop']) + [
        node(when={'quest:proof': 'new', 'quest:cold_line': 'done'}, text=["That is my proving stand. A thing goes on it, I make it hot, and I see if it holds.", "Your turn."], ask=[opt('What do I do?', goto='how'), opt('Another day.')]),
        node('how', text=["Glow, then vent into the stand. Three times, inside one minute. The steam grates in the yard will get you hot again.", "Everybody finds their own way to do it. The ones with shields just stand there and swear."], ask=[opt('Start the clock.', do=['start:proof']), opt('Another day.')]),
        node(when={'quest:proof': 'step:tell'}, text=["You held. Most things crack at two.", "Come and see me when you have a Solheart in your hands. I would like to stand near it."], ask=[opt('I will.', do=['signal:proof_told'])]),
        node(text=["If it leaks, I made it when I was young. If it doesn't, I made it.", "Need something?"], ask=[opt('Let me see.', do=['shop']), opt('How do I use a warm stone?', goto='stone'), opt('No, thank you.')]),
        node('stone', text=["Vent next to an empty one, or just put your hand on it while you glow. It keeps that for you.", "Touch it again to take it back. It is the only honest bank in Stoke."], ask=[opt('Thanks.')])])

npc('nan', 'Nan Tully', 'Laundry, Sixth Street', look=person('#e0a888', '#c8b8a8', '#5a86a0', '#4a4a5a', style='dress', hair_style='bun', age='old'), voice=1.0,
    idle=['Whites on the left. That was a white.', 'Nothing dries down here. We hang it up for the look of it.', 'One sock. There is always one sock.', 'If it knocks, I knock back. It is only manners.'],
    talk=after(["Sixth Street has light! I can see the stains now. I preferred not to.", "It is a kind thing they did, putting the lamps on. I wish somebody would tell me what it cost."], ["They moved us up to the Kettle. I took the lines with me.", "I hung the coats up to dry in the window, so that people can see we are in."],
               ["Our noon is Friday. Everybody brings washing. It dries in four minutes!", "Four minutes. I cried on a pillowcase, and then that dried too."]) + [
        node(when={'quest:just_before_noon': 'new'}, text=["Do you know what noon is? It is when the light comes to your street. We get the back of it.", "There were four mirrors once, up on First. They were turned away for a wedding. My mother was at that wedding."],
             ask=[opt('I will turn them back.', do=['start:just_before_noon']), opt('Whose wedding?', goto='wedding'), opt('Sorry.')]),
        node('wedding', text=["A Kemp and an Oster. Very bright, everybody said. We could hear it."], ask=[opt('I will turn the mirrors back.', do=['start:just_before_noon'])]),
        node(when={'quest:just_before_noon': 'step:nan'}, text=["Oh! Oh, look at that. It has got dust in it.", "First Street sent a letter. They ask what happened to their glare. I am going to frame it."], ask=[opt('Good noon, Nan.', do=['signal:nan_told'])]),
        node(text=["Mind the sheet. And the other sheet.", "The Listeners meet behind the mangle on Thursdays. I do not listen, I only hear."], ask=[opt('What do you hear?', goto='hear'), opt('Goodbye.')]),
        node('hear', text=["That somebody down here is not getting enough sleep."], ask=[opt('...')])])

npc('ansel', 'Ansel Voss', 'Bath attendant, Fourth Street', look=person('#d8a080', '#e8c070', '#e8e2d4', '#8ab0c4', style='robe', hair_style='bun'), voice=1.1,
    idle=['No running. No diving. No proposing, we had an incident.', 'Forty degrees. Exactly forty. I have a gift.', 'Towels are a nugget. Shame is free.'],
    talk=after(["Forty degrees, always. It never changes now. I check it out of habit."], ["The big pool is a rink. I am a rink attendant. No diving, still."], ["It is thirty-eight on Mondays, when the Osters stoke. I say nothing. I put a sign up."]) + [
        node(text=["Shoes there, worries there, you there.", "Get in. If you are cold it makes you warm, if you are hot it makes you less so. Water is very even-handed."], ask=[opt('Who comes here?', goto='who'), opt('Later, perhaps.')]),
        node('who', text=["Everybody. The Works sit on that side, the Listeners on this side. The cats sit on the pipe.", "At nine it makes a wave. Only a small one. Both sides go quiet for it."], ask=[opt('Because the Lamp swings.', goto='swing')]),
        node('swing', text=["Like somebody rocking something, I always think."], ask=[opt('...')])])

npc('ida', 'Ida Oster', 'Schoolteacher, Second Street', look=person('#c89070', '#4a2a30', '#7a4a5a', '#3a3040', style='dress', hair_style='bun'), voice=1.05,
    idle=['What do we do when it knocks? Nobody? Nobody knows. Me neither.', 'Chalk is for the board, Anni.', 'My name is spelled like the King. We do not talk about it.'],
    talk=[node(when={'king': 'released'}, text=["They told us he ran away. Every year I taught that he ran away.", "I have rubbed it off the board. It took a while. It had been up there so long it had gone into the wood."], ask=[opt('He asked if everyone was down.', goto='down')]),
          node('down', text=["Yes. Please, if you see him again. Tell him yes."], ask=[opt('I did.')]),
          node(when={'king': 'struck'}, text=["So he was up there. All that time, holding a door.", "I shall have to change the lesson. I do not know to what."], ask=[opt('He held it for you.')])]
    + after(["The children draw the Lamp every week. This week one of them drew a crack. I pinned it up behind the map."], ["We have lessons on the stairs, in coats. Today: what is a star, and why did nobody mention it."], ["Homework: one bucket. Everybody passes."]) + [
        node(text=["We are doing the nine-day winter. King Oster shut the door on the last families and ran.", "He was my family. I teach it very quickly."], ask=[opt('Is that what happened?', goto='happened'), opt('I will not disturb you.')]),
        node('happened', text=["That is what is written. The person who wrote it was already downstairs."], ask=[opt('Hm.')])])

# --- outside ----------------------------------------------------------------------------------------------------------
npc('lodd', 'Hob Lodd', 'Last of the pump shift', look=person('#a87050', '#5a4030', '#8a7a50', '#4a4a40', style='uniform', hat=('helmet', '#c89a4a'), hair_style='beard'), voice=.65,
    idle=['Hm hm hmmm hm.', 'It never chased us. It came back and sat down.', 'Shift ends when the bell goes. Bell has not gone.', 'I was hungry on Tuesday. I will be hungry on Tuesday again.'],
    talk=after(["Pump runs like a dream. Somebody's. Not mine.", "I hear it all night, that slow thump. I would like to be somewhere without a thump."], ["No pump, no shift, no bell. I walked up and down for a week.", "Then I went home and slept. Nobody ever tells you how good that is."],
               ["They want me to run the new boilers. I said I would show them once.", "I sat with the big fellow last night. I think it is asleep. It snores like a drain."]) + [
        node(when={'quest:two_leads': 'step:pump'}, text=["You are not on the list. That is all right, there is no list. There is no shift either, there is only me.", "It is in the pump hall. It never chased us, you know. It came back and sat down. Who runs from a thing that sits?"],
             ask=[opt('What is it?', goto='what'), opt('How do I move it?', goto='how'), opt('Is there a way out of here?', goto='engine')]),
        node('engine', text=["Engine of Shift Nine. Behind the pump, cold since Monday. One good Vent in the cup and she goes, all the way to Stoke.", "Only it is asleep right beside her. And it does not like things that leave."], ask=[opt('Noted.')]),
        node('what', text=["A slagback. Somebody forgot to tell it to stop growing.", "They sit on eggs, slagbacks. It heard the pump going, thump, thump. What would you think?"], ask=[opt('How do I move it?', goto='how')]),
        node('how', text=["Do not watch its eyes. Watch its feet. Three scrapes and it comes.", "The shell is too hot to crack. Fill the four cold valves on the wall and wait for the hiss. At the end it curls up and every beat is hot. Use that."], ask=[opt('Watch its feet.')]),
        node(when={'pump': 'running', 'quest:egg_that_wasnt': 'new'}, text=["Look how it was lying. It was keeping the thing warm.", "There is a little one outside the gate. It has been waiting there since the noise stopped. It will not eat."], ask=[opt('What does it need?', goto='need'), opt('Poor thing.')]),
        node('need', text=["Something warm that beats.", "You are warm. Sit with it and vent. Slow. Three times, like a heart that has all day."], ask=[opt('I will sit with it.', do=['start:egg_that_wasnt'])]),
        node(when={'quest:egg_that_wasnt': 'step:lodd'}, text=["It ate? It ate a whole slag heap? Oh, that is good. That was the office, but that is good.", "It follows me about now. I hum, it sits."], ask=[opt('Look after it.', do=['signal:lodd_told'])]),
        node(when={'breach': 'open'}, text=["You took the engine out. I heard it go. Hm hm, chuff, chuff. I had to sit down.", "The big fellow ran the whole drift behind it. I have not seen it run since it was as long as my arm."],
             ask=[opt('Could I do that again?', goto='again'), opt('It broke the wall of the city.', goto='wall'), opt('What is that tune?', goto='tune')]),
        node('again', text=["There is always another engine. One Vent in the cup, and hold on to your hat.", "My gran did it in seventy-two. Under eighty-two you get something from the box, under seventy-two something better. Under sixty-four I will have to open the other box."], ask=[opt('The other box.')]),
        node('wall', text=["It does that when it is happy.", "Or the other thing. It has one face for both."], ask=[opt('I see.')]),
        node('tune', text=["End of shift. All Lodds hum it. There is more of it, I think. Nobody has the rest."], ask=[opt('Take care, Hob.')]),
        node(text=["Hm hm hmmm hm. That? All Lodds hum that at the end of a shift. My gran, her gran, and a Bet Lodd before them who took a night job and never came home.", "There is more of it, I think. Nobody has the rest."], ask=[opt('A night job?', goto='night'), opt('Take care, Hob.')]),
        node('night', text=["Nursing. Good pay, it said. One patient."], ask=[opt('...')])])

npc('calf', 'The Small One', 'It is waiting', look=[P('body', (0, 5, 0), B_(((-5, -1, -6), (10, 3, 12), '#6a564c', 'skin'), ((-6, 2, -7), (12, 4, 14), '#3a3134', 'stone'), ((-4, 6, -4), (8, 3, 8), '#4a3f42', 'stone'), ((-6.3, 3, -4), (12.6, 1, 8), '#f26a1b', 'glow', True)), role='body'),
        P('head', (0, 6, -6), B_(((-3, -2, -6), (6, 6, 7), '#7a6458', 'skin'), ((-3.4, 1, -4), (1, 2, 2), '#1e1a1d', 'eyes'), ((2.4, 1, -4), (1, 2, 2), '#1e1a1d', 'eyes')), role='head')]
        + [P(f'leg{i}', (x, 4, z), B_(((-2, -4, -2), (4, 4, 4), '#5a4a42', 'skin')), role='leg') for i, (x, z) in enumerate(((-4, -5), (4, -5), (-4, 5), (4, 5)))], voice=1.4, size=1.1,
    idle=['...', 'It looks at the gate.', 'Hmph.'],
    talk=[node(when={'quest:egg_that_wasnt': 'step:sit'}, text=["It looks at you. It looks at the gate.", "It is shivering, which makes its shell click."], ask=[opt('Sit down beside it. (Get hot at the fire, then Vent here. Three times.)')]),
          node(when={'quest:egg_that_wasnt': 'done'}, text=["It leans on you. You are going to have a bruise there."], ask=[opt('Good calf.')]),
          node(text=["It is waiting for something."], ask=[opt('Leave it be.')])])

npc('egon', 'Egon Fitch', 'Fitter, outside gang', look=person('#d0a080', '#7a4a2a', '#4e8c7a', '#4a4248', style='coat', hat=('cap', '#4e8c7a')), voice=.92,
    idle=['There are thirty miles of pipe out here, and I have met all of it.', 'Do not lean on that.', 'I have a wife on Fourth Street. I think. I should go home.', 'I corked a winter storm once and sold it to a man called Quickly. He did not ask which end was up.'],
    shop=[('coal*6', 'embersteel_nugget*5'), ('embersteel*2', 'warm_stone*2'), ('embersteel*2', 'cooling_flask*1'), ('raw_embersteel*2', 'pipe_soup*2')],
    talk=after(["All warm, all quiet. I listen at the pipe on my break. Do not tell the Works."], ["I went home! She was surprised. So was I. Four children!"], ["They have put me on a rota with my own wife. It is lovely. We argue in shifts."], do=['shop']) + [
        node(when={'quest:three_fires': 'new'}, text=["That is the First Furnace. The first thing they ever lit down here. Cold since my great-grandfather.", "Three chambers. Get one cool, one steady and one hot, all at the same moment, and it lights. They say what comes out is still alive."],
             ask=[opt('Has anybody tried?', goto='tried'), opt('I will light it.', do=['start:three_fires'])]),
        node('tried', text=["My brother-in-law. The old woman in the chimney swept him down the steps.", "He says it was wind. He had broom marks."], ask=[opt('I will light it.', do=['start:three_fires'])]),
        node(when={'quest:three_fires': 'step:light'}, text=["Vent fills a chamber, and it cools down by itself. The big one cools slowly. So start with that one.", "Read the dials. Blue, gold, red. I would help you, but I can hear her sweeping."], ask=[opt('Do you have warm stones?', do=['shop']), opt('Blue, gold, red.')]),
        node(text=["If you are going further out: hot in the west, cold in the north, and do not whistle in the pale wood.", "The moths like it."], ask=[opt('What do you sell?', do=['shop']), opt('Thanks, Egon.')])])

npc('ola', 'Ola Pym', 'Seam trader', look=person('#8a5a42', '#2a2024', '#a8804a', '#3a3a30', style='rags', hat=('helmet', '#8a7a6a')), voice=.98,
    idle=['Straight from the seam.', 'I weigh it with my thumb. My thumb is very fair.', 'Heard a moth last night the size of a table.'],
    shop=[('coal*8', 'raw_embersteel*2'), ('embersteel_nugget*6', 'hot_flask*1'), ('iron_ingot*4', 'embersteel*1'), ('embersteel*1', 'crab_bun*3')],
    talk=after(["The city buys everything I dig. Fifty pipes a week. What are they building down there?"], ["Coal! Everybody wants coal! I have never been so popular. It is awful, sit down, have some."], ["I do two days here and one on the boilers. My arms have arms."], do=['shop']) + [
        node(text=["Embersteel, coal, gossip. The gossip is free, it is all about moths."], ask=[opt('Let me see.', do=['shop']), opt('Anything odd out here?', goto='odd'), opt('Bye.')]),
        node('odd', text=["The white hills. I put a pick in one once. It was hollow, and curved, and warm.", "I put the piece back."], ask=[opt('Sensible.')])])

npc('bet', 'Bet Lodd', 'Night nurse', look=person('#fff0b8', '#fff8dc', '#c89a4a', '#a87a3a', style='robe', hat=('hood', '#e8e2d4'), hair_style='long', age='old', face='sleepy') , voice=.6, size=1.35,
    idle=['Hm hm hmmm hm, hm hm...', 'Shh. It has only just dropped off.', 'Mind the step. I have been meaning to fix the step.'],
    talk=[node(when=KEEP, text=["It sleeps. You did that kindly, I will say so.", "I have sat down again. My knees knew the chair."], ask=[opt('Will it ever wake?', goto='wake'), opt('Good night, Bet.')]),
          node('wake', text=["Everything wakes, dear. You only decide who is in the room."], ask=[opt('Good night, Bet.')]),
          node(when=SHARE, text=["The cradle is very tidy now.", "I hum anyway. It is out there, somewhere, having opinions. That is what you want for them, isn't it."], ask=[opt('It is doing well.', goto='well')]),
          node('well', text=["Is it eating?"], ask=[opt('It ate a bun.')]),
          node(when={'quest:the_lamp': 'step:page'}, text=["Sit down. You hit like a fitter. Everybody who ever came up those stairs brought a pipe, so I stopped looking at their faces.", "Look at the window. I drew that, line by line, from what I could see against the light. It has turned over twice since you came in."],
               ask=[opt('It is an egg.', goto='egg'), opt('You have been rocking it.', goto='rock')]),
          node('rock', text=["Every night at nine. It is a long chain, but you feel it, at this end, when it settles."], ask=[opt('It is an egg.', goto='egg')]),
          node('egg', text=["I knew the first night. I told the King. He tore out the page himself and gave it to me, and he said: then somebody had better sit with it.", "Here. Nearly ready, it says. In about two hundred and fifty years."], ask=[opt('That is now.', goto='now', do=['give:torn_page'])]),
          node('now', text=["That is now.", "If it hatches in there it may burn them all, and then it would have to live with that. If it does not hatch... I cannot count that high any more. You go down. You ask them."], ask=[opt('I will ask them.', do=['signal:bet_told'])]),
          node(when={'quest:the_lamp': 'active'}, text=["Have you asked them? Ask the little one. They always know who is knocking."], ask=[opt('I am on my way.')]),
          node(text=["Keep your voice down."], ask=[opt('(quietly) Sorry.')])])

npc('small_noon', 'The Hatchling', 'It visits', voice=1.8, size=1.25,
    look=[P('body', (0, 20, 0), B_(((-5, -4, -6), (10, 9, 13), '#ffd873', 'feathers', True), ((-4, -2, 7), (8, 3, 5), '#fff0b8', 'feathers', True)), role='body'), P('neck', (0, 24, -5), B_(((-2, 0, -2), (4, 9, 4), '#ffe08a', 'feathers', True)), 'body', (15, 0, 0)),
          P('head', (0, 33, -7), B_(((-4, 0, -5), (8, 7, 8), '#fff0b8', 'feathers', True), ((-1.5, 1, -8), (3, 2, 3), '#ff8a2a', 'plain', True), ((-4.3, 3, -3), (1, 2, 2), '#1e1a1d', 'eyes'), ((3.3, 3, -3), (1, 2, 2), '#1e1a1d', 'eyes'), ((-1, 7, -2), (2, 4, 2), '#f26a1b', 'glow', True)), role='head')]
         + [P('wing_' + n, (s * 5, 23, 0), B_(((-1, -4, -5), (2, 6, 13), '#ffb63a', 'feathers', True)), 'body', role='wing') for n, s in (('r', 1), ('l', -1))]
         + [P('leg_' + n, (s * 3, 16, 1), B_(((-1, -16, -1), (2, 16, 2), '#ff8a2a', 'plain', True), ((-3, -16, -4), (6, 2, 7), '#f26a1b', 'plain', True)), role='leg') for n, s in (('r', 1), ('l', -1))],
    idle=['?', 'Prrp.', 'It looks at your feet, then at its own.'],
    talk=[node(text=["It tilts its head until it nearly falls over.", "It has a coat button in its beak. It would like you to see that it has a coat button."], ask=[opt('Very nice.', goto='nice'), opt('(Knock three times on the rail.)', goto='knock')]),
          node('nice', text=["It is so pleased that the whole street gets warmer."], ask=[opt('Goodbye, small noon.')]),
          node('knock', text=["Knock, knock, knock, goes the hatchling."], ask=[opt('...', do=['effect:regeneration:20:1'])])])

# twelve people who are only getting on with their day
for i, (n, job, line, more, look) in enumerate((
    ('Bea Kemp', 'Baker', 'Second batch. The first one was for the pipe.', 'You can tell which street a loaf is from by the bottom of it.', dict(top='#e8e2d4', style='apron', hat=('cap', '#e8e2d4'))),
    ('Ulf Hale', 'Lamp counter', 'Four hundred and eleven. No. Twelve.', 'I count the lamps on First. When I get to the end I turn round.', dict(top='#7a2f2a', style='uniform')),
    ('Anni', 'Youngest member', "I'm not allowed on the rail. I've been on the rail.", 'When I am president the chairs will be optional.', dict(top='#4e8c7a', style='dress', age='child', hair_style='long')),
    ('Lorenz Gall', 'Reads the notices', 'They have moved Tuesday.', 'Somebody has to read them. Otherwise it is only paper.', dict(top='#5a5040', style='coat', age='old')),
    ('Mina Pym', 'Sells cog bread', 'Fresh! Round! Mind the hole!', 'The hole is free. I used to charge.', dict(top='#a8804a', style='apron', hat=('straw', '#d8b45a'))),
    ('Gus Anvers', 'Apprentice, 58', "It's not crooked. She says the room is.", 'Eleven more years and I may touch the blue pipe.', dict(top='#8a4a30', style='apron', hat=('goggles', '#c89a4a'), hair_style='bald')),
    ('The Widow Oster', 'In a towel', 'I am not dressed for a conversation.', 'And yet here we are.', dict(top='#e8e2d4', style='robe', hair_style='bun', age='old')),
    ('Per Voss', 'Cat person', 'That one is Gerald. They are all Gerald.', 'It saves time.', dict(top='#6a7a4a', style='coat', hair_style='beard')),
    ('Hedy Fitch', 'Has four children', 'Is that a coat button? No? Pity.', 'My husband works outside. He sends pipes.', dict(top='#7a4a5a', style='dress', hair_style='long')),
    ('Sten Tully', 'Coal carrier', 'Ninety-one steps. I do not count them. My knees do.', 'Going up is work. Going down is an argument with gravity.', dict(top='#3a3a42', style='rags', hat=('bandana', '#c4573a'))),
    ('Little Kemp', 'One of three', 'There are three of us and one hat.', 'It is my day for the hat.', dict(top='#5a86a0', style='coat', age='child', hat=('tall', '#2a2a34'))),
    ('Rosa Rusk', 'Night shift', 'Good morning. Good night. Whichever.', 'I like it down here. Nobody ever comes to look at you.', dict(top='#4a4a5a', style='coat', hair_style='bun')))):
    npc(f'citizen_{i + 1}', n, job, look=person(('#c98f6a', '#e0b090', '#8a5a40', '#d8a888')[i % 4], ('#5a3524', '#2a2024', '#a85a3a', '#c8b8a8')[i % 4], legs='#3a3640', **look), voice=.8 + i % 5 * .12, idle=[line, more, 'Mind the gap.'],
        talk=[node(when=KEEP, text=['Warm again. Everybody says so. We say it quite often.']), node(when=FREE, text=['Come in, come in, shut the door, there is a fire.', 'Did you see it go? I had my hat on for it.']), node(when=SHARE, text=['Can you swap me a Thursday? I have a Thursday I do not want.']), node(text=[line, more])])

# --- the main quest ---------------------------------------------------------------------------------------------------
quest('cold_line', 'The Cold Line', cat='main', giver='oda', why='The west side of Stoke has been dark for six weeks, and a child there sleeps in her coat.',
    steps=[step('meet', 'Right-click Oda, the woman at the lift', 'signal:heatglass_given', pin='oda'),
           step('lift', 'Stand beside the boiler until your Heat is over 50. Then Vent next to its brass cup: crouch (Shift) twice, quickly', 'signal:lift_started', pin='lift_engine', done=['set:lift=running', 'sound:sfx.rumble', 'say:The lift shudders, coughs, and remembers how.']),
           step('ride', 'Go to the lift. Right-click its lower panel 5 times, until it says FIFTH STREET', 'visit:west_furnace', pin='lift_stop', any=True),
           step('down', 'On Fifth Street, walk to the west furnace', 'visit:west_furnace', pin='west_furnace', any=True),
           step('stones', 'Right-click a glowing warm stone by the door. Each one gives you 40 Heat', 'signal:stone_taken', pin='warm_stones'),
           step('pilot', 'Vent next to the pilot light: crouch (Shift) twice, quickly. You need 50 Heat', 'signal:pilot_lit', pin='pilot', done=['give:iron_pickaxe', 'give:coal*4', 'say:Oda gives you her pickaxe and four coal. "For the ore. Bring the pickaxe back, or do not, it squeaks."']),
           step('valve_ore', 'Up on the plain, west of the shaft: mine 3 Embersteel Ore, and break brown Slag Glass for 1 Slag Shard', 'craft:relief_valve', pin='west_seam', any=True),
           step('valve_smelt', 'Smelt the 3 Raw Embersteel into ingots with your coal. There is a furnace beside Ruth, on Third Street', 'craft:relief_valve', pin='ruth', any=True),
           step('valve', 'Open your inventory and craft a Relief Valve: 3 Embersteel Ingots and 1 Slag Shard', 'craft:relief_valve', any=True),
           step('fit', 'Right-click the broken pipe on the plain, west of the shaft. The valve goes in by itself', 'signal:valve_fitted', pin='west_break', done=['say:The gauge jumps. Then it drops. Then it jumps. Like breathing. No. Like knocking.']),
           step('knock', 'Talk to Oda at the west furnace on Fifth Street', 'signal:heard_knock', pin='oda')],
    reward=['solar_core*2', 'living_flame', 'embersteel*8', 'warm_stone*2', 'xp:250', 'say:Oda has packed two Solar Cores, a Living Flame and eight Embersteel. That is one good weapon at the forge in the Workshop. Your Gate Key takes you there.'], then='two_leads')

quest('two_leads', 'Two Leads', cat='main', giver='oda', why='The line knocks. Either the pump is broken or something is alive, and Oda would like it to be the pump.',
    steps=[step('pump', 'Royal Mines, north-west: take the stairs in the yard down to the pump hall and beat what sits on the pump', 'boss:molten_behemoth', any=True, done=['set:pump=running', 'say:Hob Lodd throws the lever. Far away, street by street, the west side of Stoke lights up.']),
           step('charts', 'Forbidden Archives, east: go down to the lowest floor. The Heartbeat Charts lie in the room at the back. A cabinet guards them', 'have:heartbeat_charts', pin='charts_desk', any=True),
           step('back', 'Talk to Oda at the west furnace on Fifth Street', 'talk:oda', pin='oda')],
    reward=['embersteel*6', 'xp:400'], then='the_lamp')

quest('the_lamp', 'The Lamp', cat='main', giver='oda', why='Somebody has been holding the other end of that chain for two hundred and fifty years.',
    steps=[step('temple', 'Go to the white temple in the south', 'visit:sunkeepers_temple', pin='temple_court'),
           step('keeper', 'Right-click the upper panel of the seventh lift, and beat the Sunkeeper at the top', 'boss:sunkeeper', done=['set:sunkeeper=resting']),
           step('page', 'Talk to Bet. She sits by the big window', 'signal:bet_told', pin='cradle'),
           step('ask_tove', 'Ask Tove about the egg, at the Works on First Street', 'signal:asked_tove', pin='tove', any=True),
           step('ask_dell', 'Ask Dell about the egg, behind the laundry on Sixth Street', 'signal:asked_dell', pin='dell', any=True),
           step('ask_pell', 'Ask Pell about the egg, upstairs beside the west furnace on Fifth Street', 'signal:asked_pell', pin='pell', any=True),
           step('touch', 'Climb the stair tower west of the shaft, out to the Lamp. Its shell makes you hot: over 50 Heat, Vent beside it. Do this 3 times', 'signal:egg_knocked*3', pin='the_reach', done=['set:egg=answered', 'say:Three knocks. A pause. Three knocks back. Then the shell, politely, makes a door.']),
           step('decide', 'Decide what happens to the egg: Vent here once more, or talk to Oda', 'vote:egg', pin='the_reach')],
    reward=['delivery_book', 'embersteel*10', 'solar_core', 'xp:900', 'flag:ability_vent', 'resident:lodd'])

vote('egg', 'What happens to the egg?',
    keep=choice('Let it sleep', 'You take the heat out of it with your own hands until the knocking slows. The Lamp stays on its chain, and every street is warm.', 'The one inside. It has waited six hundred years, and now it waits longer. The shell has a crack that will not close.'),
    free=choice('Let it hatch', 'You give it your own heat until the shell opens. It leaves through the roof.', 'Stoke. No Lamp, one street closed, a hundred small fires, and snow coming in. Everybody lives. Nobody is comfortable.'),
    share=choice('Carry it home', 'It gets a proper nest on your island and hatches there. It visits Stoke, one street a day.', 'Everybody, a little, for good. Furnace shifts for all six streets. And Bet, who will sit beside an empty cradle.'),
    do={'keep': ['popup:SHH', 'sound:sfx.bell'], 'free': ['popup:CRACK', 'sound:sfx.shatter'], 'share': ['popup:UP WE GO', 'sound:sfx.rumble']})

# --- side quests ------------------------------------------------------------------------------------------------------
quest('just_before_noon', 'Just Before Noon', cat='world', giver='nan', why='Sixth Street gets the back of the light. It used to get the front.',
    steps=[*[step(f'mirror_{i}', f'First Street: right-click the {n} old mirror', f'signal:mirror_{i}', pin=f'mirror_{i}', any=True) for i, n in enumerate(('first', 'second', 'third', 'fourth'), 1)],
           step('mirrors', 'Turn the four old mirrors on First Street', 'signal:mirror_turned*4', pin='mirror_1', done=['set:mirrors=turned']), step('nan', 'Talk to Nan in the laundry on Sixth Street', 'signal:nan_told', pin='nan')],
    reward=['embersteel*4', 'cooling_flask', 'xp:150'])
quest('supper', 'Supper for Forty', cat='world', giver='marn', why='Forty people, one pot, and nothing in it.',
    steps=[step('caps', 'Pick 8 Sootcaps, the black mushrooms in the ash around the city, and bring them to Marn', 'bring:sootcap_cap*8>marn', pin='stoke', any=True), step('wort', 'Pick 6 Sunwort, the golden grain in the Lampwood, east, and bring it to Marn', 'bring:sunwort*6>marn', pin='forbidden_archives', any=True)],
    reward=['pipe_soup*6', 'crab_bun*4', 'embersteel*2', 'xp:120'])
quest('shut_off', 'Rounding Down', cat='world', giver='dell', why='Something closes the valves on Sixth Street at night.',
    steps=[step('find', 'Take the lift all the way down to the Sump and beat the Shut-off Man', 'boss:shut_off_man'), step('tell', 'Talk to Dell, behind the laundry on Sixth Street', 'signal:shut_off_told', pin='dell')],
    reward=['burnt_ear_cuff', 'embersteel*3', 'xp:220'])
quest('egg_that_wasnt', "The Egg That Wasn't", cat='world', giver='lodd', why='A calf waits outside the pump hall and will not eat.', needs={'pump': 'running'},
    steps=[step('sit', 'Get over 50 Heat at the campfire. Then Vent next to the small one. Do this 3 times', 'signal:calf_warmed*3', pin='calf'), step('lodd', 'Talk to Hob Lodd, a few steps away', 'signal:lodd_told', pin='lodd')],
    reward=['slag_shard*6', 'raw_embersteel*6', 'xp:160'])
quest('proof', 'Proof', cat='class', giver='ruth', why='Ruth tests everything that leaves her yard, and now you.', needs={'quest:cold_line': 'done'},
    steps=[step('stand', 'Get over 50 Heat, then right-click the red and white proving stand. Do this 3 times within one minute', 'signal:proof_held', pin='proving_stand', any=True), step('grate', 'Step on a steam grate to get hot again: 25 Heat each time it throws you', 'signal:proof_held', pin='proving_grate', any=True), step('tell', 'Talk to Ruth, next door', 'signal:proof_told', pin='ruth')],
    reward=['embersteel*5', 'steam_grate*2', 'xp:300'])
quest('three_fires', 'Three Fires', cat='discovery', giver='egon', why='The First Furnace went out before anybody now living was born.',
    steps=[step('sweep', 'Beat Mother Soot, inside the First Furnace', 'boss:mother_soot'), step('hot', '1. The big chamber, red band, must be HOT: right-click its dial twice. A click needs 50 Heat, the warm stones here refill you', 'signal:chambers_right', pin='chamber_3', any=True),
           step('steady', '2. The middle one, gold band, must be STEADY: right-click its dial once', 'signal:chambers_right', pin='chamber_2', any=True),
           step('light', '3. The small one, blue band, must be COOL: right-click its dial once, then wait until all three say OK', 'signal:chambers_right', pin='chamber_1', any=True)],
    reward=['living_flame', 'embersteel*3', 'xp:260'])
quest('tried_the_door', 'Has Anybody Tried the Door?', cat='discovery', giver='wim', why='In two hundred and fifty years nobody asked if it was locked.',
    steps=[step('stair', "Go to the King's Stair in the north. It is freezing there: right-click with the Coal Flask when your Heat runs low", 'visit:kings_stair', pin='stair_foot'), step('king', 'Climb to the top and beat the King. Halfway up, a frozen tower holds the royal armoury: look into its chest', 'boss:king_upstairs'), step('tell', 'Talk to Wim. He has gone up to the open door', 'signal:wim_told', pin='wim')],
    reward=['crab_bun*5', 'embersteel*6', 'xp:400'])
quest('not_our_thread', 'Not Our Thread', cat='discovery', giver='tove', why="A third of Stoke's heat goes down a pipe that Stoke did not build.",
    steps=[step('look', 'Go to the Tap, the pale pipe in the south-east', 'visit:the_tap', pin='the_tap'), step('lodger', 'Beat the Lodger, at the foot of the pipe', 'boss:the_lodger'), step('report', 'Talk to Tove at the Works on First Street', 'signal:tap_reported', pin='tove')],
    reward=['embersteel*4', 'heat_socket*2', 'xp:240'])
quest('one_breath', 'One Breath', cat='mastery', giver='wim', why='Little Anni says you would not dare.', needs={'quest:tried_the_door': 'done'},
    steps=[step('climb', 'Start at the foot of the stair with as much Heat as you can. When it says GO, run', 'signal:one_breath', pin='stair_foot', any=True),
           step('top', 'Reach the top without getting any Heat on the way: no flask, no fire, no warm stone', 'signal:one_breath', pin='stair_top', any=True)],
    reward=['buried_sun:blue_dye', 'embersteel*6', 'xp:350'])

# --- people of the bridge, the Crown and the garden -------------------------------------------------------------------
npc('nils', 'Nils Arend', 'Toll on the bridge, waived', look=person('#d8a888', '#c89a4a', '#c4573a', '#3a3040', style='uniform', hat=('cap', '#c89a4a'), hair_style='beard'), voice=.85,
    idle=['Step on, lean, step off. The stepping off is the part people forget.', 'That is not a sunset. It does not go anywhere.', 'Mind the arch, it is older than the rule about it.', 'If you mean to jump off with a folded map over your head, go from the left. The air is warmer on the left.'],
    talk=after(["Toll is waived. It was never collected either. I just like the hat.", "She sleeps. The whole river sleeps with her, only slower."], ["The river is still warm. I do not ask why. I bring my chair and put my feet in.", "People come to look at the hole. I say: that is not a hole, that is a door. Then they go quiet."], ["It flew under the bridge on Tuesday. Under! I have it in the book: one, large, no toll."]) + [
        node(when={'quest:a_long_story': 'step:tell'}, text=["Well? How long?"], ask=[opt('Forty.', goto='forty'), opt('Forty-one.', goto='more')]),
        node('forty', text=["Still. Good for it.", "Everything else down here gets shorter."], ask=[opt('It gave back a sock.', do=['signal:forty_told'])]),
        node('more', text=["It has GROWN? I must tell Nan. No. I must not tell Nan. That was her tablecloth."], ask=[opt('Our secret.', do=['signal:forty_told'])]),
        node(when={'breach': 'open'}, text=["Forty years I guard a gate, and it comes through the wall beside it.", "I have written it a letter."], ask=[opt('What does it say?', goto='letter'), opt('What is down in the gorge?', goto='gorge'), opt('Sorry about that.')]),
        node('letter', text=["'Dear Sir. There is a gate.'"], ask=[opt('Firm but fair.')]),
        node(text=["Welcome to Stoke. That is the Lamp. Everybody says 'oh', you do not have to do it again.", "The river in the middle of the bridge is light. Step on, it takes you in. The falls under us are the same thing in a hurry."],
             ask=[opt('It carries people?', goto='river'), opt('What is down in the gorge?', goto='gorge'), opt('Oh.')]),
        node('river', text=["All over the cavern. Whatever the Lamp spills runs somewhere. If it runs your way, that is a road.", "There are geysers too. They are not roads. They are more of an opinion."], ask=[opt('Thank you.')]),
        node('gorge', text=["Something long. It lives in the mains and comes out there to stretch.", "We call it Old Forty. That is its length in paces, or it was. Nobody has offered to measure it again."], ask=[opt('I might.', do=['start:a_long_story']), opt('I will not.')])])
npc('fenna', 'Fenna Kemp', 'Sits on the Lamp', look=person('#8a5a40', '#c4573a', '#d8b45a', '#4b3a3a', style='coat', hair_style='short', hat=('goggles', '#c89a4a')), voice=1.15,
    idle=['Do not look down. No, do. It is very good.', 'Everybody comes up by the stairs. Nobody goes down by the stairs.', 'It gets warm where you sit. After a year you stop noticing. After two you stop owning trousers.'],
    talk=after(["Still here. Still warm. She turned over last week and I spilled my tea.", "The slide works as well as ever. What is your time?"], ["I was sitting on it. When it left. I was SITTING on it.", "I got as far as the chain. I have never held on to anything like that in my life. The slide still runs, it is all momentum, like me."],
               ["It is a very good cage for hanging lamps in. We have forty-eight now. One of them is a teapot.", "The slide still runs. I asked it not to stop."]) + [
        node(text=["You are standing on the Lamp. I say that to everybody. It does not wear off.", "See the groove? One river, from here to the plaza, once and a half around. I have done it in fifteen seconds. My sister says thirteen, and my sister lies."],
             ask=[opt('How do I do that?', goto='how'), opt('What do I get?', goto='prize'), opt('What is it like, up here?', goto='like')]),
        node('how', text=["Step on by the gap in the rail. The clock starts by itself. It pulls you, you hold on to nothing.", "Run while you are on it. It likes that. It stops being a clock when you fall off."], ask=[opt('Right.')]),
        node('prize', text=["Under nineteen seconds: my respect, and some metal. Under sixteen: more metal. Under fourteen: a piece of the Lamp. I have a drawer."], ask=[opt('A drawer.')]),
        node('like', text=["When it breathes in, the whole city goes up by a hand. Then it lets us down again. Very carefully.", "Nobody told it to be careful."], ask=[opt('...')])])
npc('roos', 'Roos Oster', 'Looks after the roses', look=person('#e8c8b0', '#e8f2f8', '#4a6f9c', '#dfe8f0', style='dress', hair_style='bun', age='old'), voice=.95,
    idle=['They like to be talked to. They do not like to be asked things.', 'Mind the fountain. It has been about to come down for two hundred and fifty years.', 'Red ones on the left. They were all red ones, once.'],
    talk=[node(when={'king': ['struck', 'released']}, text=["He let go of it, then. The door.", "I laid the table again. I know. But I laid it."], ask=[opt('It is a nice table.', goto='table')]),
          node('table', text=["Sit, if you like. Somebody should. The window seat is the good one."], ask=[opt('Thank you.')]),
          node(text=["Careful, you are letting the cold in. No, that is a joke. It is all cold. That is why they are still fresh.", "My great-great-grandfather built it for his wife. A glass house for roses, one year before the snow. His timing was never good."],
               ask=[opt('Who was he?', goto='who'), opt('What is under the floor?', goto='cellar'), opt('They are beautiful.')]),
          node('who', text=["Harl. He went up the stair one evening to see that a door was shut.", "He did say he might be late."], ask=[opt('...')]),
          node('cellar', text=["The old boiler, and some crabs who think it is theirs. There is a good chest behind it. I cannot do the steps any more, so it may as well be yours."], ask=[opt('I will have a look.')])])

quest('a_long_story', 'A Long Story', cat='discovery', giver='nils', why='It lives in the mains, it eats the washing, and nobody has ever measured it properly.',
    steps=[step('down', 'Jump from the bridge into the gorge, warm air catches you. Beat Old Forty. A geyser throws you up again', 'boss:old_forty'), step('tell', 'Talk to Nils on the bridge', 'signal:forty_told', pin='nils')],
    reward=['embersteel*5', 'cooling_flask', 'xp:260'])

collect('coat_button', 'Coat Button', [
    'H. BRENN, FURNACES. The thread is still in it.', 'A. OSTER, PRINCESS. Under it, smaller: AND CARPENTER.', 'PIET KEMP, SHEEP. There is a very small sheep.', 'M. GALL, CLERK. Every letter is perfect.', 'JOB LODD, PUMPS. Somebody has whistled on this.',
    'NO NAME, BAKER. SORRY.', 'R. ANVERS, NAILS. It is made of a nail.', 'WIDOW TULLY, WASHING. Very clean.', 'O. STAM, CHAIRS. Of course.', 'EGG FITCH, DITCHES. Egg was short for something.', 'I. VOSS, SWIMMING. There was a lake.', 'THE KETTLE. Two holes and a dent the shape of a tooth.',
    'BET LODD, NURSE. Nights.', 'L. HALE, GATES. LAST ONE THROUGH.', 'CORA PIKE, SOUP.', 'S. RUSK, BELLS. It rings if you drop it.', 'FATHER VOSS, WEATHER. DISMISSED.', 'GERALD. This one is from the first Gerald.', 'T. PYM, STONES. It is a stone.', 'E. KEMP, COUNTING. 1 OF 640.',
    'NIL OSTER, AGED 5, HORSE.', 'J. GALL, LETTERS NOT SENT.', 'U. FITCH, LAMPS, WHEN THEY WERE SMALL.', 'HARL. That is all it says.'],
    'button', ['#c89a4a', '#e9dfc9'], n=24, reward=['hannes_coat', 'xp:300'], text='Everybody who walked down from the surface scratched a name and a trade into a button. Pell is sewing them back on.')

# --- what changes afterwards ------------------------------------------------------------------------------------------
change({'egg': 'answered'}, [put('stoke', 'stoke_open')])
change({'breach': 'open'}, [put('stoke', 'stoke_breach')])
change({'lift': 'running'}, [move('oda', 'point:oda_home')])
change({'pump': 'running'}, [swap('stoke', {'cold_window': 'warm_window', 'dead_lantern': 'stoke_lantern'}), stop_spawn('unlit')])
change({'mirrors': 'turned'}, [swap('stoke', {'dark_window': 'warm_window'})])
change({'sunkeeper': 'resting'}, [spawn('bet', 'point:cradle')])
change({'king': ['struck', 'released']}, [swap('kings_stair', {'shut_door': 'air'}), move('wim', 'point:upstairs')])
change(KEEP, [put('stoke', 'stoke_keep'), swap('stoke', {'cold_window': 'warm_window', 'dark_window': 'warm_window'}), skylook(sky(time=6000, fog='#6a3f24', sky='#1e1a1d', light=.28, sun=False, fog_near=140, fog_far=460))])
change(FREE, [swap('stoke', {'warm_window': 'dark_window', 'cold_window': 'dark_window'}), put('stoke', 'stoke_free'), gone('bet'), move('nan', 'point:kettle_corner'), move('dell', 'point:coal_stairs'),
              skylook(sky(time=6000, fog='#3a4654', sky='#6a8296', light=.22, sun=False, fog_near=100, fog_far=380)), add_spawn('hollow', sp('rime_crab', 8, (1, 3))), add_spawn('hollow', sp('hatchling', 3, 1)), add_spawn('lampwood', sp('hatchling', 3, 1)), add_spawn('shells', sp('hatchling', 3, 1))])
change(SHARE, [add_spawn('hollow', sp('hatchling', 3, 1)), add_spawn('lampwood', sp('hatchling', 2, 1)), put('stoke', 'stoke_share'), spawn('small_noon', 'point:nest_rail'), swap('stoke', {'cold_window': 'warm_window', 'dark_window': 'warm_window'}), skylook(sky(time=6000, fog='#4a3a34', sky='#2a2a34', light=.22, sun=False, fog_near=130, fog_far=440))])
# Until 0.2.2 this ending put out every lamp in Stoke. Worlds count their changes, so a new one goes to the end.
change(FREE, [swap('stoke', {'dead_lantern': 'stoke_lantern'})])
