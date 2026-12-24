"""People, talk, quests, the vote and what comes after."""
from wk import *
from last_migration import stilt, barrow, roomer, RED, OCHRE, SLATE, LAMP, BONE, DUSK, WOOD, WOOD2

NAMES = 'From Drum Hill down the Bread Stair, past Far Paddock to Two Wells, along Cutter\'s Row, under the High Shelf, by the Low Wall to Lower Lamps.'
END = lambda k, *t, ask=(): node(when={'resolution': k}, text=list(t), ask=list(ask))
bye = lambda t='I will keep up.': opt(t)

npc('gerda', 'Gerda of Drum Hill', 'Linekeeper', look=stilt(top=RED, hat='#3a3a44', scarf=LAMP), voice=.85,
    idle=['One, two, three, four, five... seven, eight.', 'Eat something. You count better full.', 'A line that waits for one will lose all.', 'Is that strap yours?'],
    talk=[
        END('keep', 'We walk on. The same road, and now I know what it is tied to.', 'I count to eight again. It takes longer than I remembered.', ask=[opt('Do you mind?', goto='mind')]),
        node('mind', text=['My mother told me we would arrive the day after tomorrow.', 'It turns out she was sixty years early. I can live with that.']),
        END('free', 'I woke at five to beat the drum. There was nobody to beat it for.', 'So I swept a street. I have never owned a street.'),
        END('share', 'Small lines. Eight houses here, four there. There will never be one fire with everyone at it again.', 'I have made a list. Your name is on it. You walk in spring.'),
        node(when={'quest:home': 'step:vote'}, text=['Three hundred years, and it is a town with a hole in it.', 'If we walk round it, the crack closes. If we stop, it does not. I will not decide that with a drum.'], ask=[opt('Then let us decide it.', do=['vote:bide']), opt('Give me a moment.')]),
        node(when={'quest:home': 'active'}, text=['I have stood on this street in every camp I ever pitched.', 'Go on down. I am right behind you. I am counting.']),
        node(when={'quest:no_road': 'step:go'}, text=['There is no road over the Heath. There is a rule about it.', 'Tell the board to turn us inward, before I remember which rule.']),
        node(when={'quest:went_ahead': 'step:gerda'}, text=['You have been to Laydown.', 'I turned the lamps down so that they would not have to wave. That is what I told myself. For twenty-two years.'], ask=[opt('They do want to be greeted.', goto='greet'), opt('And the sixth house?', goto='sixth')]),
        node('greet', text=['Then I have been rude for a very long time.', 'On to the lake. Something runs round it at night with my lamps on.']),
        node('sixth', text=['I was twenty-eight. I carried the tail lamp. The sixth house stopped, and I did what the Law says.', 'I walked on. I have counted round it ever since.']),
        node(when={'quest:seven_lamps': 'step:board'}, text=['You run like somebody whose house stands still.', 'We walk to the Toll House next. Three crates, no more, and somebody has to choose them. The board is there. Try not to choose badly.'], ask=[opt('Where are you all going?', goto='where'), opt('What is behind you?', goto='behind'), bye('I will load.')]),
        node('where', text=['Home. It lies ahead.', 'We arrive the day after tomorrow. It is an old joke. It is also the plan.']),
        node('behind', text=['The White. It takes what stops. Names first, then the rest.', 'Do not look at it, do not wait for it, and if you must sit down, sit down in front of it.']),
        node(text=['Keep walking. Keep your place. Never look back.', 'There is soup.'], ask=[opt('What is the Law?', goto='law'), opt('What is behind you?', goto='behind'), opt('Has anybody ever brought everyone?', goto='all', when={'quest:one_lap': 'new', 'resolution': ['unknown', 'keep', 'share']}), bye()]),
        node('all', text=['Five roads, every name at every roll call? No.', 'My mother came close. She lost one, on the last hill. It was my mother.'], ask=[opt('I will bring them all.', do=['start:one_lap']), bye('I would not bet on it.')]),
        node('law', text=['Three lines on a board. The lower edge broke off before my grandmother.', 'Three lines have always been enough.'])])

npc('dob', 'Dob of the Bread Stair', 'Cook', look=roomer(shirt=BONE, roof=RED, rooms=2, smoke=True, apron='#e6dcc4'), voice=1.0,
    idle=['Hold this. No, eat it.', 'You are thin. Everybody who stands still is thin.', 'Have you seen a spoon? Wooden. It had a D.', 'She is not slow. She is my mother.'],
    shop=[('barley*3', 'barley_flat*2'), ('coin*2', 'walking_stew*1'), ('sorrel_leaf*4', 'sorrel_soup*1'), ('coin*3', 'goat_cheese*2'), ('kneeroot_root*2', 'kneeroot_tea*1')],
    talk=[
        node(when={'quest:eat_with_dob': 'active'}, text=['Sit. No, SIT. I have waited all my life to say that to somebody and mean it.', 'It is only barley. It is very good barley.']),
        END('keep', 'We went past the Bread Stair again yesterday. She waved at the ovens.', 'She says it is enough. I put a chair in the window for her.', ask=[opt('What is cooking?', do=['shop'])]),
        END('free', 'Third door on the Bread Stair. It had my name on it. Well. My great-grandmother\'s.', 'The oven took four days to warm up. It had three hundred years to be cross about.', ask=[opt('What is cooking?', do=['shop'])]),
        END('share', 'One season out, three seasons home. I have two kitchens now, and I have lost a spoon in each.', ask=[opt('What is cooking?', do=['shop'])]),
        node(when={'quest:seven_lamps': 'step:dob'}, text=['You came over the Heath? On foot? Here, eat this. Do not talk, chew.', 'Listen. Would you walk next to my mother? Once round the fire. Slowly. As if it was your idea.'], ask=[opt('Which one is your mother?', goto='mother'), opt('Of course.', do=['give:walking_stew*2'])]),
        node('mother', text=['Five rooms on her back, four of them empty. She lends them to children.', 'She is not slow. She is looking at things.'], ask=[opt('I will find her.', do=['give:walking_stew*2'])]),
        node(when={'quest:went_ahead': 'step:marl'}, text=['She sat down. She never sits down.', 'She says it is the view. There is no view here. It is a bend.']),
        node(when={'marl': 'laydown'}, text=['So that is where they are. All of them. With curtains.', 'I packed her a basket for "ahead". She sent it back full.'], ask=[opt('What is cooking?', do=['shop'])]),
        node(text=['Barley, sorrel, and something that used to be a goat with opinions.', 'You can eat it while you walk. That is the recipe.'], ask=[opt('Show me.', do=['shop']), opt('How is your mother?', goto='mother2'), bye('Later.')]),
        node('mother2', text=['Slower than last lap. She has started to praise the view.', 'If she asks you to stop, do not tell me. Tell me. No, do not.'])])

npc('marl', 'Marl of the Bread Stair', 'Has five rooms', look=roomer(skin='#bfa088', shirt='#7b5a8a', wall='#d8c8a4', roof=SLATE, rooms=4), voice=.75, size=1.1,
    idle=["I'm not slow. I'm looking at things.", 'Your blanket is crooked, dear. You do not have one? That is worse.', 'There is a child in my third room. There usually is.', 'My mother was called after a giant. Or a goat.'],
    talk=[
        END('keep', 'I stood on the Bread Stair for a whole evening. I sat on it, too. Now I pass it once a lap.', 'Do not look like that. Most people get no evening at all.'),
        END('free', 'I have a doorstep. I have told it everything.', 'Four of my rooms are empty and so are four of theirs. I have opened all the windows.'),
        END('share', 'I walk every third season. I ride, dear. I wave.', 'Somebody has to tell the young ones what the view was like. I make most of it up.'),
        node(when={'quest:went_ahead': 'step:marl'}, text=['I think I will look at this bend for a while.', 'You go on. That is what one says, is it not? You go on, and I "go ahead".'], ask=[opt('I am walking with you.', do=['set:marl=laydown', 'popup:MARL GETS UP'], goto='with'), opt('What is ahead?', goto='ahead')]),
        node('ahead', text=['Beds, dear. They go ahead to warm the beds.', 'Nobody has ever arrived in a warm bed. I did think about that. One does, at the back.'], ask=[opt('I am walking with you.', do=['set:marl=laydown'], goto='with')]),
        node('with', text=['Slowly, then. As if it was your idea.', 'There are lamps down there, past the bend. Turned low. I have pretended not to see them for forty laps.']),
        node(when={'marl': 'laydown'}, text=['They have CHAIRS here. On porches. All of them point at the road.', 'Nine hundred and four people I used to know. I have straightened eleven blankets since lunch.'], ask=[opt('Will you stay?', goto='stay')]),
        node('stay', text=['Until somebody waves at me from the line. Then we will see.', 'If you find a town with a bread stair, dear, come and fetch me.']),
        node(when={'quest:seven_lamps': 'step:marl'}, text=['My son sent you. You have crumbs on you.', 'Stay beside me, once round the fire. If you run ahead I will only stop and look at something.'], ask=[opt('Any fire will do, will it not?', when={'camp': ['toll', 'bend', 'heel', 'turn', 'home']}, do=['signal:beside_marl'])]),
        node(text=['Eight house signs, dear, and every one is a little stair. I asked my grandmother what stairs are for.', 'She said: for going home. We were on a meadow at the time.'], ask=[opt('Do you know the names?', goto='names'), bye('Good walking, Marl.')]),
        node('names', text=['Drum Hill. Bread Stair. Far Paddock. We all have one.', 'They are places. Nobody knows of what.'])])

npc('iddo', "Iddo of Cutter's Row", 'Teacher, reads the roll call', look=barrow(top='#50738a', extra=[P('book', (0, 15, -9), [B((-4, 0, -1), (8, 1.4, 6), RED, 'cloth'), B((-3.5, 1.2, -.6), (7, 1, 5.4), BONE, 'letters')], rot=(-20, 0, 0))]), voice=.95,
    idle=["I tell them home has stairs. I don't know why I say stairs.", 'Four hundred and twelve. Four hundred and twelve minus. Never mind.', 'My finger is on the right line. I must not move it.', 'Children! Feet on the road, eyes on the horse. We have no horse. On the amble.', 'That hook is from our row. You throw it at a house that does not stop. The house does not mind.'],
    talk=[
        END('keep', 'I teach geography now. It is a circle. The exam is short.', 'They all know the sentence. They sing it going past.'),
        END('free', 'I read the roll call and they answered from windows. WINDOWS.', 'It took all afternoon. Nobody wanted it to end.'),
        END('share', 'Two schools. One stands. The standing one has more bruises.', 'The slate on the square says who walks next. I only hold the chalk.'),
        node(when={'quest:holes': 'step:iddo'}, text=['Three hundred names in the lines. Four hundred and twelve people on the count. And you found the rest in a CELLAR?', 'Somebody cut them out before they could fade. That is not a thief. That is a librarian.'], ask=[opt('Who would erase a whole people?', goto='erase'), opt('It is signed. A. Latch, clerk.', goto='latch')]),
        node('erase', text=['Somebody with a very steady hand, and a reason.', 'I do not like the reason already. Let me copy the book. When we arrive it is yours.']),
        node('latch', text=['A clerk with scissors and a conscience. I hope somebody gave him a chair.', 'Let me copy the book. When we arrive it is yours.']),
        node(when={'quest:one_sentence': 'step:iddo'}, text=['Say them with me. In walking order. With the sixth one back in its place.', NAMES, 'That is not a list. That is... the way to somewhere.'], ask=[opt('A way in. Look at the map.', do=['signal:roll_call'], goto='map')]),
        node('map', text=['We have walked round it. Three hundred years. Round and round the one place nobody talks about.', 'I have been teaching children to read a door sign.']),
        node(when={'quest:news': 'new', 'reached_toll': 'yes'}, text=['Three families are missing from my list. Left behind by a broken wheel, a bad night, a disagreement about a goat.', 'If you walk past an old camp: ask. Tell them where we are. I will leave their lines open.'], ask=[opt('I will ask along the roads.', do=['start:news']), bye('Not now.')]),
        node(when={'quest:news': 'step:back'}, text=['Joss, Perrin and Sib. All three.', 'I will read them tonight, and there will be three noises where there were three holes.']),
        node(text=['I read the roll call at every camp. All eight houses. The sixth is a pause of two seconds.', 'The small ones think Silence is a surname.'], ask=[opt('What happened to the sixth?', goto='sixth'), opt('Why do people "go ahead"?', goto='ahead'), bye('I will listen tonight.')]),
        node('sixth', text=['It stopped. Before I was born. It is in no book, because I asked.', 'Gerda can tell you. Gerda will not.']),
        node('ahead', text=['When they cannot keep up, they go ahead, to warm the beds.', 'I do teach arithmetic as well. I try not to combine the two.'])])

npc('rolf', 'Rolf of Two Wells', 'Scout, 19', look=stilt(skin='#c99a70', top='#6f8350', hat=RED, scarf=BONE), voice=1.15,
    idle=["You had a house that stood still? Didn't it get boring?", 'I never sit. I lean.', 'Two roads. I have fallen off both.', 'If a gap in a hedge looks friendly, look for ruts.', 'Somebody came off the ridge on a folded map. I have only ever come off it on my knees.'],
    talk=[
        END('keep', 'We are still walking! Everyone is being very brave about it. I am just happy.', 'I found a third road. It is worse than both.'),
        END('free', 'My house has a cellar. Under it is more house. I do not know what to do with my legs.', 'I walk round the square at night. Do not tell anyone. Wick does it too.'),
        END('share', 'I take everybody\'s turn. They think I am being kind.', 'Your stop is on my round. Put the kettle on when you see lamps.'),
        node(when={'quest:one_sentence': ['step:mother', 'step:drive']}, text=['Did you feel that? The ground did a step. That is YONDER. She has heard that her calf is here.', 'She wants to come and get her. With the town on. In the dark. I have a stick with a flag on it, I can take you there.'], ask=[opt('Take me to Yonder.', do=['signal:to_yonder']), bye('In a moment.')]),
        node(when={'quest:tied': 'new', 'reached_heel': 'yes'}, text=['There are ladders at the lake. Forty steps up, tied to nothing, worn smooth.', 'I get dizzy after ten, and I am the tall one. Go up and tell me what it is for.'], ask=[opt('I will climb it.', do=['start:tied']), bye('I like the ground.')]),
        node(when={'quest:tied': 'step:rolf'}, text=['A foot? The LAKE is a foot?', 'Then somebody was once so big that people climbed off them by ladder. I am never going to be the tall one again.']),
        node(when={'quest:stride': 'new'}, text=['You lose your Stride every time you stop to think. Do not stop. Think downhill.', 'Ottoline does the proper lessons.'], ask=[opt('What do the crates do?', goto='crates'), opt('And at a fork?', goto='fork'), bye('Thanks, Rolf.')]),
        node(text=['Low Road or High Road, Long Grass or Quarry. The board says what I know. I know what bit me.', 'Beat the drum Hard if you want to outrun the White. Steady is right most days.'], ask=[opt('What do the crates do?', goto='crates'), opt('And at a fork?', goto='fork'), bye('Thanks, Rolf.')]),
        node('crates', text=['Fodder: ambles can go Hard. Timber: straps and bridges mend themselves. Seats: nobody has to sit down on the road.', 'Bells for wind and fog. Water: burrs let go of whatever is wet. Medicine finds one lost person, trade opens gates.']),
        node('fork', text=['Two fires, blue on the left, orange on the right. Walk to the one you want and stand there. The line follows feet, not arguments.', 'If nobody chooses, Gerda does. Gerda is careful. It takes longer.'])])

npc('ottoline', 'Ottoline of Far Paddock', 'Wright', look=barrow(top=OCHRE, extra=[P('tool', (10, 6, -4), [B((-.8, -5, -.8), (1.6, 10, 1.6), WOOD, 'wood'), B((-2.5, 4, -1.5), (5, 3.4, 3), '#6a6f78', 'metal')], parent='arm_l')]), voice=.9,
    idle=["It'll hold. Say it'll hold.", 'Who tied this? No. I know who tied this.', 'Three-to-one, wet rope, never trust a knot you admire.', 'She has six feet and I shoe all of them.'],
    shop=[('coin*4', 'runner_stone*4'), ('brass_corner*2', 'coin*3'), ('coin*6', 'treadwool*3'), ('leather*3', 'coin*2'), ('burr_hook*3', 'spare_laces*1'), ('coin*2', 'rope_beam*8')],
    talk=[
        END('keep', 'I have a stand at your workshop and a line that needs me every sixty days. It will hold.', ask=[opt('What do you sell?', do=['shop'])]),
        END('free', 'Houses that do not move. Do you know how QUIET a strap is when nothing pulls on it?', 'I came to your workshop for the noise.', ask=[opt('What do you sell?', do=['shop'])]),
        END('share', 'Half of them walk, half of them stand, and all of them want new hinges. Best year of my life.', ask=[opt('What do you sell?', do=['shop'])]),
        node(when={'quest:home': 'step:cut'}, text=['Look at the crack. Ragged, wet, honest. Things tear like that.', "Now look over there, where a third of it is missing. Straight. Clean. That's not a tear. Tears aren't straight."], ask=[opt('Somebody cut it out?', goto='cut')]),
        node('cut', text=['With a ruler. And took it somewhere.', 'I do not know what you do with a third of a town. Ask Gerda what we do with the rest.']),
        node(when={'quest:stride': 'new'}, text=['You fight like somebody who has a wall to lean on. We do not have walls. We have the next step.', 'Defeat three creatures with your Stride over eighty. Then come back, and do not stop in front of me, stop beside me.'], ask=[opt('Teach me.', do=['start:stride']), opt('What do you sell?', do=['shop']), bye('Later.')]),
        node(when={'quest:stride': 'step:back'}, text=['There. You did not lean on anything.', 'It holds. I am saying it myself, so you know how rare that is.']),
        node(when={'quest:straps': 'new', 'reached_toll': 'yes'}, text=['Trunk crabs. They took my brass. Without corners a crate is only a suggestion.', 'Three corners. Peel them off whoever is wearing them. Old Perrin sells some too, and does not say where he got them.'], ask=[opt('I will get your brass.', do=['start:straps']), opt('What do you sell?', do=['shop'])]),
        node(text=['Seven ambles, twenty-eight straps, one of me.', 'If you hear a SNAP on the road, run to that house and put your hand on it. I do the rest.'], ask=[opt('What do you sell?', do=['shop']), bye("It'll hold.")])])

npc('wick', 'Wick of Lower Lamps', 'Carries the tail lamp, 13', look=roomer(skin='#d3b08c', shirt=RED, roof=LAMP, rooms=1, extra=[P('pole', (6, 6, -7), [B((-.6, 0, -.6), (1.2, 22, 1.2), WOOD2, 'wood'), B((-2.5, 21, -2.5), (5, 6, 5), LAMP, 'glow', True), B((-3, 27, -3), (6, 1.4, 6), WOOD2, 'metal')])]), voice=1.35, size=.85,
    idle=['It stops when we stop. I waved once.', 'I am the only one who is allowed to look.', 'Seven steps, a pause, seven steps. It walks like a drum.', 'I do not think it is angry. Angry people hurry.', 'Somebody folds our old awnings into wings. I would like to be told when it rains.'],
    talk=[
        END('keep', 'There is nothing behind us any more. I still look. Somebody should.', 'I light the one on the tower when we pass. That is my favourite.'),
        END('free', 'I light the lamps in the street now. They stay where I leave them.', 'I miss walking backwards.'),
        END('share', 'I go with every line. I am not in the plan. Nobody has noticed.', 'You can see your lamp from the Turn. I checked.'),
        node(when={'quest:four_steps': 'new', 'quest:home': ['active', 'done']}, text=['There is a door in the wall down there. Four steps away. I have been walking to it since lunch.', 'It stays away as long as you look at it. I would try it backwards, but nobody asks me.'], ask=[opt('Four steps. How hard can it be?', do=['start:four_steps']), bye('I believe you.')]),
        node(when={'quest:four_steps': 'step:wick'}, text=['BACKWARDS? You looked away and it let you?', 'I do that for a living!']),
        node(when={'quest:two_lamps': 'new', 'reached_bend': 'yes'}, text=['On the Causeway there is one tail lamp. That is mine. Last lap I counted two.', 'The other one had teeth over it.'], ask=[opt('I will count them again.', do=['start:two_lamps']), bye('Walk in the middle, Wick.')]),
        node(when={'quest:two_lamps': 'step:wick'}, text=['Is that its lamp? It is still warm.', 'I will hang it on the fifth house. Nobody will know. I will know.']),
        node(text=['You can ask me. Everybody wants to and nobody does.', 'It is white, and long, and it does not have a face. It folds the grass flat, like a bed.'], ask=[opt('Does it want to catch you?', goto='catch'), opt('And what it touches?', goto='touch'), bye('Keep the lamp high.')]),
        node('catch', text=['I think it wants us to be finished.', 'When somebody says the name of a place, it turns its head. It has no head, but it turns it.']),
        node('touch', text=['They forget what they are called after. They sit down. Then they turn up at the next camp and somebody has to tell them.', 'I keep a list. I am good at names. I have to be.'])])

npc('wen', 'Wen of the High Shelf', 'Drove the sixth house', look=stilt(skin='#b08a68', top=SLATE, hat='#50738a', scarf=RED, old=True), voice=.8,
    idle=['Hands like this. As if there were reins.', 'They turned the lamps down when they passed. That was kind. I hated it.', 'She pulled to the left. You had to let her think so.', 'I sleep sitting up. One gets used to it, or one does not.'],
    talk=[
        END('keep', 'Sixth in line. She walks like a queen and drives like a cow.', 'I count seven, eight, and then I say SIX, very loud, because I can.'),
        END('free', 'She grazes on the terrace. No house, no straps. She lies down when she likes.', 'It took her nine days to try.'),
        END('share', 'We go out in autumn, she and I. The road is short now, and there are people at the end of it.'),
        node(when={'six': 'home'}, text=['Thirty years she ran, because nobody told her she had not lost me.', 'I told her. I told her twice. She stood on my foot.']),
        node(when={'quest:stop_her': 'active'}, text=["That's my house on her back. Don't you hurt her. STOP her.", 'Run beside her and hit her till she tires. Then stop hitting, get in front of her and walk. No running. She only wants somebody to follow.']),
        node(when={'quest:went_ahead': 'step:wen'}, text=['So Marl sat down. Good. She will like the chairs.', 'Nobody here died. Nobody "went ahead". We are three hundred steps from the road, and once a lap they turn the lamps low so that they need not see us wave.'], ask=[opt('Why are you here?', goto='why'), opt('Come back with me.', goto='back')]),
        node('why', text=['I drove the sixth house. I laid all the old maps side by side, ninety maps by ninety hands. All of them have the same hole in the middle.', 'Then the thing behind us stopped following, and came. My amble bolted. I fell. The line walked on.']),
        node('back', text=['I do not want to be fetched. I want to be greeted.', 'And I want my amble. She is at the lake. You can hear her from here, when the wind is right. She has not stopped for thirty years.']),
        node(text=['Sit. All the chairs look at the road. It was not planned. It just happened, one chair at a time.'])])

npc('osk', 'Osk of Nine Posts', 'Lamplighter of Laydown', look=stilt(skin='#c4a080', top='#d5ccb4', hat=OCHRE, scarf='#6f8350', old=True), voice=.7,
    idle=['Low flame. Low flame, or they will feel bad.', 'We did not die. We would like that written down.', 'Mind the third step. It is a real step. We are proud of it.'],
    shop=[('coin*3', 'kneeroot_tea*2'), ('coin*4', 'goat_cheese*2'), ('coin*2', 'amber_lamp*2'), ('barley*6', 'coin*2')],
    talk=[
        END('keep', 'They stop here now. A whole evening. With the lamps UP.', 'I have burnt more oil this month than in thirty years. It is wonderful.', ask=[opt('Anything to trade?', do=['shop'])]),
        END('free', 'Half of us moved down into the town. I went to look. Too many stairs.', 'I like my chair. It has the better view of nothing.', ask=[opt('Anything to trade?', do=['shop'])]),
        END('share', 'We are a proper stop. There is a sign. I painted it myself, both sides.', ask=[opt('Anything to trade?', do=['shop'])]),
        node(text=['Welcome to Laydown. You may sit. That is the whole idea.', 'When the line goes past, we turn the lamps down. They do too. Everybody is very considerate.'], ask=[opt('Do you want them to fetch you?', goto='fetch'), opt('Anything to trade?', do=['shop']), bye('I will sit a while.')]),
        node('fetch', text=['Fetch! We are not luggage.', 'A wave would do. With an arm in it.'])])

npc('tace', "Tace of Cutter's Row", 'Grandmother', look=barrow(fur='#a09a92', top='#7b5a8a', stripe='#f4eddb'), voice=.7,
    idle=['He will be taller. They do that behind your back.', 'I went ahead. I warmed the bed. Nobody came.', 'Eleven laps. I count them by the smell of Dob.'],
    talk=[
        END(['keep', 'free', 'share'], 'He came. He is taller. He did not say anything for an hour and then he did not stop.', 'He has kept every button I ever sewed on him. In a tin.'),
        node(when={'quest:letters': 'step:give'}, text=['These are... he writes like his grandfather. Uphill.', 'Eleven letters. He tells me about a goat in every single one. Take this back. And tell him... no. You decide what you tell him.']),
        node(when={'quest:letters': 'done'}, text=['Letter twelve came. It has a goat in it.', 'I have read it to everybody. Twice to the goat.']),
        node(text=['Do you come from the line? Is there a boy, so high, asks too much?', 'Do not say anything about me. Say I am ahead. ...No. I do not know what you should say.'])])

npc('pim', "Pim of Cutter's Row", 'Nine, asks too much', look=barrow(fur='#7a6f66', top=RED), voice=1.5, size=.62,
    idle=['If home is ahead, why do we see the same tree every time?', 'I write to my gran. She went ahead.', 'I can count to eight without skipping. Listen. Gerda says do not listen.', 'Do you have a floor at home? One that stays?'],
    talk=[
        node(when={'quest:still_floor': 'new', 'resolution': ['free', 'share']}, text=['I cannot sleep. The floor is too still. It just LIES there.', 'Can you build me something that rocks? Not a boat. I do not trust boats.'], ask=[opt('Something that rocks. All right.', do=['start:still_floor']), bye('Try counting stairs.')]),
        node(when={'quest:still_floor': 'done'}, text=['It creaks like the School used to. I was asleep before the second creak.', 'Gran has tried it. Gran is still in it.']),
        END('keep', 'We see the same tree every time because it IS the same tree. I was RIGHT.', 'I am going to be insufferable. Iddo said so.'),
        END('free', 'I have a room, and a stair, and a gran. In that order when you come in.'),
        END('share', 'Gran walks when I walk. We asked the slate and it said yes.'),
        node(when={'quest:letters': 'new'}, text=['My gran went ahead to warm the beds. I have written her eleven letters. Nobody can carry them, because nobody is allowed to run in front.', 'You are allowed. You came from the wrong direction.'], ask=[opt('Give me the letters.', do=['start:letters', 'give:pims_letters']), bye('I do not know where ahead is.')]),
        node(when={'quest:letters': 'step:tell'}, text=['You found her? Is it warm, ahead?', 'What did she say?'], ask=[opt('She is close. In a village, with a chair. She waits for you.', do=['signal:told_truth', 'flag:pim_knows']), opt('She says the bed is warm, and to grow slowly.', do=['signal:told_truth'])]),
        node(when={'flag:pim_knows': True}, text=['She is in Laydown. I am going to walk on the left side and wave with BOTH arms.', 'If Gerda turns down the lamps I will bring my own.']),
        node(text=['Is it true that where you live the front door is always in the same place?', 'How do you find it, if you never have to look?'])])

npc('crane', 'Auditor Crane', 'Adding up', look=person('#e0c4a8', '#8a8078', '#f1efe8', '#5a5a66', style='coat', hair_style='short', extra=[P('ledger', (6, 14, -6), [B((-1, 0, -4), (2, 9, 7), '#2c3040', 'cloth'), B((-.6, .5, -3.6), (1.4, 8, 6.4), '#f4f1ea', 'letters')])]), voice=.9,
    idle=['Four hundred and nine. Four hundred and ten.', 'Roads are easier to close than to open.', 'Is it always this warm here? I keep my coat on. It is a habit.', 'I have paid the toll. I always pay the toll.'],
    talk=[
        node(when={'resolution': ['keep', 'free', 'share']}, text=['I was told there was nothing here. That was not accurate.', 'I have written that down. I am not sure who will want to read it.'], ask=[opt('Will you still ask me to stop?', goto='stop')]),
        node('stop', text=['Yes. I am sorry. It is on the next page.', 'I will ask more quietly.']),
        node(when={'quest:holes': 'step:crane'}, text=['Please do not lean on the book. It counts four hundred and twelve travellers and lists three hundred names.', 'Some lines have faded. One gets used to that. The others were cut out, with scissors. One does not get used to that.'], ask=[opt('Who would cut out names?', goto='cut'), opt('What are you doing here?', goto='here')]),
        node('cut', text=['Somebody who wanted to keep them. You do not cut so carefully if you want to be rid of a thing.', 'There is a cellar. I have not looked in it. I have written down that I have not looked in it.']),
        node('here', text=['Adding up. This road will be closed, once I know what it is worth.', 'Please leave this one as it is. I say that everywhere. Today I almost mean it.']),
        node(when={'book': 'taken'}, text=['Four hundred and twelve. It adds up now.', 'I had hoped it would not. It is much harder to close a road that adds up.']),
        node(text=['Good evening. It has been evening for a while, has it not.', 'Mind the white dust. It is mine. It comes off the coat.'])])

npc('joss', 'Joss of Nine Posts', 'Waits at the quarry', look=barrow(fur='#5a5450', top='#6f8350'), voice=.9, idle=['A wheel. One wheel. Forty nights.', 'I said LEFT at the fork. Let that be written down.'],
    talk=[END(['keep', 'free', 'share'], 'We caught up. They had kept our line open in the book. A whole empty line. With a dot at the end.'), node(when={'quest:news': 'active'}, text=['The line? Which way? Has it been past?', 'Tell Iddo we are four now. It was a long forty nights.'], ask=[opt('I will tell him.', do=['signal:found_joss'])]), node(text=['Our wheel broke. The line does not wait for wheels.', 'We are not lost. We are late. It is different, ask anybody.'])])
npc('perrin', 'Old Perrin of the Low Wall', 'Keeps Lost Property', look=roomer(skin='#b59a84', shirt='#50738a', roof=OCHRE, rooms=3), voice=.65, idle=['Left boot, left boot, trumpet, left boot.', 'If it is yours, describe it. If you cannot describe it, is it yours?', 'The wardrobe bites. I put up a sign. It ate the sign.', 'There is a dawdle at the back with a house on it. Twelve years. Nobody has come for either.'],
    shop=[('coin*3', 'brass_corner*3'), ('coin*5', 'tail_lamp*1'), ('hobnail*6', 'coin*4'), ('coin*8', 'rolled_bridge*1')],
    talk=[END(['keep', 'free', 'share'], 'I hear there is a town. I will come when everything here has been collected.', 'So, no.', ask=[opt('Show me the shelves.', do=['shop'])]), node(when={'quest:news': 'active'}, text=['Back to the line? Me? No, thank you. I like it here. Things stay where I put them, except the wardrobe.', 'Tell Iddo to read my name anyway. And then a short pause, for effect.'], ask=[opt('I will tell him.', do=['signal:found_perrin']), opt('Show me the shelves.', do=['shop'])]), node(text=['Everything anybody ever dropped on the Herd Road. I sort it by how sorry they will be.'], ask=[opt('Show me the shelves.', do=['shop']), bye('I have lost nothing.')])])
npc('sib', 'Sib of Crooked Mile', 'Camps at the Short Bridge', look=stilt(skin='#d0a884', top='#d0a044', hat='#6f8350', scarf=RED), voice=1.1, idle=['It was about a goat. It is always about a goat.', 'They said wait here. That was in spring.'],
    talk=[END(['keep', 'free', 'share'], 'We made up about the goat. The goat has not.'), node(when={'quest:news': 'active'}, text=['Gerda sent you? No. IDDO sent you. Gerda does not send.', 'Tell him we are coming, and tell the goat nothing.'], ask=[opt('I will tell him.', do=['signal:found_sib'])]), node(text=['The bridge is two planks short. My brother went to fetch planks. He took the goat.', 'There is a path down through the water, if you do not mind the water.'])])

# --- Yonder, and the races ----------------------------------------------------------------------------------------------
_line = opt('Set me down at the line.', do=['signal:to_line'])
npc('halla', 'Halla of the Long Step', 'Drives Yonder. Mostly she asks', look=stilt('#a87850', '#50738a', '#3a3a44', LAMP, old=True), voice=.8, size=1.1,
    idle=['Hear that? That was one breath. The next is due after lunch.', 'She has been lifting that foot since spring. We do not hurry her.', 'I do not drive. I sit between her ears and agree.', 'Six legs, one town, no brakes.'],
    talk=[
        node(when={'drive': 'on'}, text=['LASHINGS! Four of them! If one goes, the bakery goes!', 'And when I shout DUCK, you duck!']),
        node(when={'quest:one_sentence': 'step:mother'}, text=['You stopped Number Six? Then she knows. She has not taken her ears off the lake since.', 'Six is her calf. She is going to get up and fetch her, tonight, with all of us on top.', 'Raiders come and cut the four posts that hold the town. Knock them down, and stand by a post to tie it again. When I shout DUCK, crouch.'], ask=[opt('Beat the drum. I will hold the town together.', do=['signal:start_drive']), bye('Let me fetch a coat.')]),
        node(when={'quest:one_sentence': 'step:drive'}, text=['Four posts with red rope, one night. Knock down whoever cuts at them, and stand by a post to tie it again.', 'When I shout DUCK, crouch. If you fall off, a hook on a rope brings you back.'], ask=[opt('Beat the drum.', do=['signal:start_drive']), bye('One moment.')]),
        node(when={'quest:one_sentence': ['done', 'step:drum', 'step:go', 'step:spoon', 'step:dob', 'step:iddo']}, text=['She slept nine hours and ate a wood. She could go again.', 'The Unhitched are out there too. They have bought new shears.'], ask=[opt('One more night. Beat the drum.', do=['signal:start_drive']), _line, bye('Let her sleep.')]),
        node(text=['This is Yonder. She was the first one that let us climb up, and nobody has harnessed her since. One does not harness a hill.', 'She gets up when she hears something worth getting up for.'], ask=[opt('How do I get down again?', goto='down'), _line, bye('I will look around.')]),
        node('down', text=['Stairs along her side, or the basket. The basket is quicker and has fewer witnesses.', 'Do not camp under the foot.'])])
npc('nan', 'Nan Underbeam', 'Runs the Stack, six floors', look=roomer(skin='#c9a080', shirt=RED, roof=SLATE, rooms=2, smoke=True, apron='#e6dcc4'), voice=.9,
    idle=['Shoes off on four. Shoes on on five, there is a loose board.', 'Everything here is nailed down. Sit still long enough and see.', 'Top floor has the view. Ground floor has the soup.', 'Hold your cup when she breathes in.'],
    shop=[('coin*3', 'walking_stew*2'), ('coin*2', 'barley_flat*3'), ('coin*4', 'kneeroot_tea*2'), ('coin*6', 'kite_red*8'), ('coin*6', 'kite_blue*8'), ('coin*5', 'sail_cloth*12'), ('coin*8', 'net_ladder*12'), ('coin*4', 'linger_brick*16'), ('coin*4', 'linger_tile*16')],
    talk=[
        node(when={'drive': 'on'}, text=['Under the table or up on deck, dear. Not in between.']),
        node(text=['Six floors, none of them above the last one. The builder was a cook. So am I, but I stopped at soup.', 'If you hear a voice in the ear, that is only the wind. If it offers you tea, tell me, because I have been looking for that kettle.'], ask=[opt('Is there a room free?', goto='room'), opt('What do you sell?', do=['shop']), bye('Thank you, Nan.')]),
        node('room', text=['Fifth floor, the purple bed. Nobody has asked for it back in years.', 'The chest beside it is yours. It travels with the town, and so does whatever you forget in it.'], ask=[bye('I will take it.')])])
_race = (('thursday', 'Thursday. Fast on Thursdays.'), ('gravy', 'Gravy. Slow, thick, gets everywhere.'), ('second_wind', 'Second Wind. Dreadful until the last bend.'), ('auntie', 'Auntie. Nobody dares overtake her.'), ('landslide', 'Landslide. Steers like one.'))
npc('bettany', 'Bettany of Even Odds', 'Takes bets, gives advice, regrets both', look=roomer(skin='#a87c5c', shirt='#6f8350', wall='#d8c8a4', roof=RED, rooms=1, extra=[P('slate', (-9, 14, -5), [B((-5, 0, -.8), (10, 9, 1.4), SLATE, 'letters')], role='sway')]), voice=1.2,
    idle=['Thirty legs, five beasts. Do the sum. I did, and I still say a hundred.', 'I have never lost a bet. I take the money BEFORE.', 'That one has a limp. Or a plan.', 'Second Wind to win! I say that every time. One day.'],
    shop=[('coin*12', 'derby_bell*1'), ('coin*5', 'kite_red*6'), ('coin*5', 'kite_blue*6')],
    talk=[
        node(when={'race': 'on'}, text=['Not now! They are RUNNING!']),
        *[node(when=w, text=['Welcome to the Hundred-Leg Stakes! Two laps, five beasts, no rules anybody has read.', 'Ride or bet. Doing both is frowned upon, and very popular.'], ask=[opt('Put me in the race.', do=[*go, 'signal:race_ride'], goto='ride'), opt('Five coins on somebody.', do=go, goto='bets'), opt('How does one steer?', goto='how'), opt('Show me your stall.', do=['shop'])]) for w, go in (({'quest:stakes': 'new'}, ['start:stakes']), (None, []))],
        node('ride', text=['You are down for the sixth lane. The bookings are in chalk and so is the insurance.', 'Ring the bell when you are ready.']),
        node('how', text=['Left and right are left and right. Forward asks for more, and she only has so much breath. Backward lets her get it back.', 'Mud makes her think. The bright stones make her remember that she is fast.']),
        node('bets', text=['Five coins, and I pay by how much of a surprise it is. Fourteen for Auntie, thirty-two for Gravy.', 'Second Wind pays eighty. I am not worried.'], ask=[*[opt(t, do=[f'signal:bet_{k}'], goto='done') for k, t in _race[:3]], opt('Who else is there?', goto='bets2')]),
        node('bets2', text=['These two. I do not recommend them. I do not recommend anybody.'], ask=[*[opt(t, do=[f'signal:bet_{k}'], goto='done') for k, t in _race[3:]], opt('The first three again.', goto='bets')]),
        node('done', text=['Written down. In chalk.', 'Ring the bell, stand back and shout.'], ask=[opt('Put me in as well.', do=['signal:race_ride'], goto='ride'), bye('Come ON, then.')])])

# The board at the front of every camp. It talks like a board.
_crates = (('fodder', 'Fodder'), ('timber', 'Timber'), ('seats', 'Seats'), ('bells', 'Bells'), ('water', 'Water'), ('medicine', 'Medicine'), ('trade', 'Trade goods'))
_what = dict(fodder='allows Hard pace', timber='mends straps and bridges', seats='nobody is left on the road', bells='wind and fog do no harm', water='floats the burrs off the road', medicine='brings one lost person back', trade='pays the miniboss on the Low Road')
_roads = {'kettle': (['TO THE TOLL CAMP. LOW ROAD: a miniboss stands halfway. Trade goods pay it off, water and seats help.', 'HIGH ROAD: no miniboss. Timber and seats help.'], 'Low Road', 'High Road'),
          'toll': (['TO THE LONG BEND. LONG GRASS: a miniboss halfway, a dog as big as a horse. Timber helps.', 'QUARRY ROAD: a miniboss halfway, a worm under the road. Timber and seats help.'], 'Long Grass', 'Quarry Road'),
          'bend': (['TO HEEL LAKE. CAUSEWAY: a miniboss halfway, a fish with a lamp. Bells and seats help.', 'OLD HERD ROAD: a miniboss halfway, a wardrobe that walks. Timber and seats help.'], 'Causeway', 'Old Herd Road'),
          'heel': (['TO THE TURN. SHORT PASS: no miniboss. Bells and water help.', 'HIGH PASS: no miniboss, but a broken bridge. Timber and bells help.'], 'Short Pass', 'High Pass'),
          'turn': (['TO KETTLE FORD. SHORE ROAD: no miniboss. Timber, water and seats help.', 'RIDGE ROAD: no miniboss. Bells and seats help.'], 'Shore Road', 'Ridge Road')}
_go = [opt('2. Load crates.', goto='load'), opt('3. Beat the drum. We go.', do=['signal:depart']), opt('Set the pace.', goto='pace')]
_done = opt('Done.', goto='chosen')
_box = lambda here, *k: [opt(f'{dict(_crates)[c]}: {_what[c]}', do=[f'signal:load_{c}'], goto=here) for c in k]
npc('board', 'The Road Board', 'Road, load, pace', look=[P('board', (0, 0, 0), [B((-13, 0, -1), (3, 30, 3), WOOD2, 'wood'), B((10, 0, -1), (3, 30, 3), WOOD2, 'wood'), B((-15, 10, -2), (30, 18, 2), BONE, 'letters'), B((-16, 27, -3), (32, 3, 6), RED, 'cloth'), B((-14, 30, -2), (28, 2, 4), RED, 'cloth'), B((-15, 9, -2.4), (30, 1.4, 3), WOOD, 'wood'), B((-12, 12, -2.6), (10, 9, 1), OCHRE, 'letters'), B((2, 12, -2.6), (10, 9, 1), SLATE, 'letters')])], voice=.6,
    talk=[
        node(when={'line': 'walking'}, text=['GONE. The chalk is still wet.', 'BLOW THE WHISTLE TO CATCH UP.'], ask=[opt('Take me to the line.', do=['signal:whistle']), bye('Later.')]),
        node(when={'quest:no_road': 'step:go', 'camp': 'turn'}, text=['INWARD: THERE IS NO ROAD.', 'Under it, in Iddo\'s hand: make one.'], ask=[opt('Turn the line inward.', do=['signal:inward'])]),
        node(when={'camp': 'home', 'resolution': 'unknown'}, text=['ARRIVED.', 'Somebody has underlined it nine times.']),
        node(when={'resolution': 'free'}, text=['NO DEPARTURES.', 'The board has been painted green and has a plant on it.']),
        *[node(when={'camp': ['unknown', c] if c == 'kettle' else c}, text=t, ask=[opt('1. Choose the road.', goto=f'roads_{c}'), *_go]) for c, (t, a, b) in _roads.items()],
        *[node(f'roads_{c}', text=t, ask=[opt(f'{a}.', do=['signal:road_low'], goto='chosen'), opt(f'{b}.', do=['signal:road_high'], goto='chosen')]) for c, (t, a, b) in _roads.items()],
        node('chosen', text=['THE ROAD IS MARKED.', 'Load three crates. Then beat the drum, and the town starts to walk.'], ask=[*_go, opt('Take me to Yonder instead.', do=['signal:to_yonder'], when={'reached_heel': 'yes'})]),
        node('load', text=['TAKE THREE CRATES. EACH HELPS WITH ONE THING ON THE ROAD.', 'Click it again to put it back.'], ask=[*_box('load', 'fodder', 'timber'), opt('Next shelf.', goto='load2'), _done]),
        node('load2', text=['SECOND SHELF.', 'Click it again to put it back.'], ask=[*_box('load2', 'seats', 'bells'), opt('Next shelf.', goto='load3'), _done]),
        node('load3', text=['THIRD SHELF.', 'Click it again to put it back.'], ask=[*_box('load3', 'water', 'medicine'), opt('Next shelf.', goto='load4'), _done]),
        node('load4', text=['LAST SHELF. MOSTLY STRING.'], ask=[*_box('load4', 'trade'), opt('First shelf again.', goto='load'), _done]),
        node('pace', text=['HARD IS FAST AND NEEDS A CRATE OF FODDER. SLOW IS SLOWER THAN THE WHITE.', 'On the road, right-click the first house to change the pace.'], ask=[opt('Slow.', do=['signal:pace_slow'], goto='chosen'), opt('Steady.', do=['signal:pace_steady'], goto='chosen'), opt('Hard. Needs fodder.', do=['signal:pace_hard'], goto='chosen', when={'crate_fodder': 'yes'})]),
        node(text=['KEEP WALKING. KEEP YOUR PLACE. NEVER LOOK BACK.'], ask=_go)])

# --- the main quest -----------------------------------------------------------------------------------------------------
quest('seven_lamps', 'Seven Lamps', why='Seven lamps move along a ridge, in a row. There is a gap between the fifth and the sixth.', steps=[
    step('follow', 'Walk to the camp at Kettle Ford, northeast. Keep walking: your Stride bar fills, and you get faster', 'visit:kettle_ford', pin='kettle_ford'),
    step('dob', 'Talk to Dob, the cook', 'talk:dob', pin='dob'),
    step('marl', "Stay close to Marl, Dob's mother, while she walks once round the fire. Do not run ahead", 'signal:beside_marl', pin='marl', done=['say:Marl: "There. That was hardly slow at all."']),
    step('board', 'Talk to Gerda. She stands beside the drum', 'talk:gerda', pin='gerda')], reward=['caravan_whistle', 'treadwool*4', 'barley_flat*3', 'xp:80'], then='first_road')
quest('first_road', 'The Day After Tomorrow', why='A line that waits for one will lose all. So they say.', steps=[
    step('load', 'Right-click the Road Board beside the drum. Choose a road, then load three crates', 'fact:loaded=3', pin='board'),
    step('go', 'Right-click the Road Board again and choose "Beat the drum". Then the town starts to walk', 'signal:departed', pin='board'),
    step('arrive', 'Walk beside the houses to the Toll Camp. Right-click a house to ride it. Lost them? Right-click with the Caravan Whistle', 'fact:reached_toll=yes', pin='toll_camp')], reward=['treadwool*4', 'walking_stew*2', 'xp:120'], then='holes')
quest('holes', 'A Book With Holes', why='The book counts four hundred and twelve people and has names for three hundred.', steps=[
    step('house', 'Walk up the road to the Toll House', 'visit:toll_house', pin='toll_house'),
    step('crane', 'Talk to Auditor Crane in the Toll House', 'talk:crane', pin='crane'),
    step('cuttings', 'Take the stairs down to the cellar of the Toll House and pick up three Cuttings. They lie behind the last shelf', 'have:cutting*3', pin='cellar'),
    step('fit', 'Go back up and right-click the Toll Book. The three names go back in', 'signal:names_fitted', pin='toll_book'),
    step('iddo', 'Tell Iddo, the teacher. He is in the camp', 'talk:iddo', pin='iddo')], reward=['treadwool*4', 'xp:150'], then='went_ahead')
quest('went_ahead', 'Gone Ahead', why='Those who cannot keep up go ahead, to warm the beds. Nobody has ever seen a warm bed.', steps=[
    step('drum', 'Right-click the Road Board: choose a road, load three crates, then beat the drum', 'fact:line=walking', pin='board', when={'reached_bend': 'unknown'}),
    step('go', 'Walk beside the houses to the Long Bend. Right-click a house to ride it. Lost them? Right-click with the Caravan Whistle', 'fact:reached_bend=yes', pin='long_bend'),
    step('marl', 'Marl has sat down. Talk to her and say that you walk with her', 'fact:marl=laydown', pin='marl'),
    step('laydown', 'Walk to Laydown, the village near the camp with its lamps turned low', 'visit:laydown', pin='laydown'),
    step('wen', 'Talk to Wen in Laydown', 'talk:wen', pin='wen'),
    step('gerda', 'Go back to the camp and tell Gerda where you have been', 'talk:gerda', pin='gerda')], reward=['treadwool*4', 'kneeroot_tea*2', 'milestone*2', 'cutting', 'xp:180', 'say:Gerda has packed two Milestones and a Cutting. With eight Treadwool that is one good weapon at the forge in the Workshop. Your Gate Key takes you there.'], then='stop_her')
quest('stop_her', 'Number Six', why='She thinks that stopping means losing somebody.', steps=[
    step('drum', 'Right-click the Road Board: choose a road, load three crates, then beat the drum', 'fact:line=walking', pin='board', when={'reached_heel': 'unknown'}),
    step('go', 'Walk beside the houses to Heel Camp. Right-click a house to ride it. Lost them? Right-click with the Caravan Whistle', 'fact:reached_heel=yes', pin='heel_camp'),
    step('lake', 'Walk to Heel Lake. Wen waits on the shore and knows how to stop Number Six', 'visit:heel_lake', pin='lake_wen'),
    step('six', 'Stop Number Six, the house that runs round the lake. Fight beside her. At the end, walk slowly in front of her', 'boss:number_six', pin='six_start', done=['set:six=home']),
    step('maps', 'Go back to the camp. Number Six kneels there now: climb her stairs and right-click the table with the maps', 'signal:read_maps', pin='heel_maps')], reward=['treadwool*6', 'cutting*1', 'xp:220'], then='one_sentence')
quest('one_sentence', 'One Sentence', why='Ninety maps by ninety hands, and all of them have the same hole in the middle.', steps=[
    step('mother', 'Ask Rolf in the camp to take you to Yonder, the giant with a town on her back. Then talk to Halla up there', 'talk:halla', pin='halla'),
    step('drive', 'Ask Halla to beat the drum. Until morning, knock down whoever cuts the four posts, and stand beside a post to tie it again', 'signal:night_drive', pin='halla'),
    step('drum', 'Go back to the camp with the Caravan Whistle, or ask Halla. Right-click the Road Board there: choose a road, load three crates, then beat the drum', 'fact:line=walking', pin='board', when={'reached_turn': 'unknown'}),
    step('go', 'Walk beside the houses to the Turn. Right-click a house to ride it. Lost them? Right-click with the Caravan Whistle', 'fact:reached_turn=yes', pin='the_turn'),
    step('spoon', 'Pick up the wooden spoon beside the old fire ring', 'have:lost_spoon', pin='old_fire'),
    step('dob', 'Give Dob his spoon', 'bring:lost_spoon>dob', pin='dob'),
    step('iddo', 'Talk to Iddo and read the roll call with him', 'signal:roll_call', pin='iddo')], reward=['milestone*1', 'treadwool*4', 'sorrel_soup*2', 'xp:200'], then='no_road')
quest('no_road', 'No Road', why='The names are directions. They lead to the one place everybody walks around.', steps=[
    step('go', 'Right-click the Road Board and choose "Turn the line inward"', 'signal:inward', pin='board'),
    step('follower', 'Walk with the houses to the middle of the Heath. The Follower comes there: defeat it', 'boss:follower', pin='bide'),
    step('down', 'Run down the winding street, away from the white. At the bottom, right-click the stone with the name on the square', 'signal:told_name', pin='bide_square')], reward=['milestone*1', 'xp:300'], then='home')
quest('home', 'Home', why='The camp was always pitched in the pattern of these streets.', steps=[
    step('hat', 'Go to the black hat on the edge of the crack', 'visit:hat', pin='hat'),
    step('cut', 'Ask Ottoline about the part that is missing', 'talk:ottoline', pin='ottoline'),
    step('vote', 'Talk to Gerda and vote on what the town does next', 'vote:bide', pin='gerda')], reward=['account', 'milestone*2', 'treadwool*8', 'xp:500', 'flag:ability_roadmaking', 'resident:ottoline'], then='eat_with_dob')
vote('bide', 'What becomes of Overmorrow?',
     keep=choice('Walk on', 'They keep circling, and know why. In sixty years or so the crack will be closed. Laydown becomes a proper stop. The lamps stay bright.', 'Marl. She stood on the Bread Stair for one evening. Now she passes it once a lap.'),
     free=choice('Stay in Bide', 'The line ends. They move into two thirds of a town, light the ovens and leave the crack open.', 'Rolf and Wick, who love the road. Roads far away go slack. The scattered families will not find their way back.'),
     share=choice('Walk in turns', 'Each household walks one season and lives at home for three. New stops join the ring.', 'Gerda. Her line breaks into small ones. There will never again be one fire with everyone at it.'),
     do={k: ['signal:decided'] for k in ('keep', 'free', 'share')})

# --- side quests --------------------------------------------------------------------------------------------------------
quest('eat_with_dob', 'After', cat='world', giver='dob', why='He has waited all his life to say "sit down".', steps=[step('eat', 'Eat with Dob', 'talk:dob', pin='dob')], reward=['dobs_spoon', 'barley_flat*4', 'xp:60'])
quest('letters', 'Went Ahead', cat='world', giver='pim', why='Eleven letters to a grandmother who went ahead.', steps=[
    step('find', 'Find where the old people go. It is Laydown, a village near the Long Bend', 'visit:laydown', pin='laydown'), step('give', "Give Pim's letters to Tace, his grandmother, in Laydown", 'bring:pims_letters>tace', pin='tace', done=['give:tace_answer']), step('tell', 'Go back to Pim and decide what you tell him', 'signal:told_truth', pin='pim', done=['take:tace_answer'])], reward=['spare_laces', 'coin*8', 'xp:140'])
quest('news', 'News of the Line', cat='world', giver='iddo', why='Three families are missing from the list. Iddo has left their lines open.', steps=[
    step('joss', 'Talk to Joss at the Wheel Quarry and answer "I will tell him"', 'signal:found_joss', pin='joss', any=True), step('perrin', 'Talk to Old Perrin at Lost Property and answer "I will tell him"', 'signal:found_perrin', pin='perrin', any=True), step('sib', 'Talk to Sib at the Short Bridge and answer "I will tell him"', 'signal:found_sib', pin='sib', any=True), step('back', 'Tell Iddo that all three are found', 'talk:iddo', pin='iddo')], reward=['rolled_bridge', 'coin*12', 'xp:200'])
quest('straps', 'A Crate Is Only a Suggestion', cat='world', giver='ottoline', why='Without corners a crate is only a suggestion.', steps=[step('brass', 'Bring Ottoline three Brass Corners. Trunk Crabs drop them, by the rivers near Kettle Ford and around Heel Lake. Old Perrin at Lost Property sells them too', 'bring:brass_corner*3>ottoline', pin='ottoline')], reward=['runner_stone*8', 'treadwool*3', 'coin*8', 'xp:110'])
quest('still_floor', 'The Floor Is Too Still', cat='world', giver='pim', why='He has never slept on anything that did not walk.', steps=[step('wood', 'Bring Pim four Oak Planks', 'bring:oak_planks*4>pim', pin='pim'), step('wool', 'Bring Pim three Treadwool', 'bring:treadwool*3>pim', pin='pim')], reward=['tail_lamp', 'cutting*1', 'xp:120'])
quest('two_lamps', 'Count the Lamps', cat='world', giver='wick', why='There should be one lamp at the tail.', steps=[step('count', 'Go to the Causeway and defeat the Second Lamp, the fish with a lamp on its head', 'boss:second_lamp', pin='lamp_causeway'), step('wick', 'Go back to the line and tell Wick', 'talk:wick', pin='wick')], reward=['treadwool*4', 'amber_lamp*8', 'coin*10', 'xp:160'])
quest('stride', 'Marching Orders', cat='class', giver='ottoline', why='We do not have walls. We have the next step.', steps=[step('minute', 'Run without stopping until your Stride is over 80, and keep it there for 30 seconds', 'signal:long_stride'), step('hits', 'Defeat three creatures outside the camps while your Stride is over 80. Run at them, hit, run on', 'signal:running_win*3'), step('back', 'Go back to Ottoline', 'talk:ottoline', pin='ottoline')], reward=['treadwool*6', 'cutting*1', 'xp:200'])
quest('tied', 'Tied to Nothing', cat='discovery', giver='rolf', why='Ladders, forty steps up, worn smooth by many hands. They are tied to nothing.', steps=[step('climb', 'Climb the rope ladders on the cliff arch at Heel Lake, up to the marker, and look down', 'visit:footprint', pin='footprint'), step('rolf', 'Tell Rolf what the lake is', 'talk:rolf', pin='rolf')], reward=['treadwool*3', 'goat_cheese*3', 'coin*8', 'xp:130'])
quest('four_steps', 'Four Steps Away', cat='discovery', giver='wick', why='There is a door four steps from the square. Nobody has ever reached it.', steps=[step('door', 'Reach the blue door near the square. It moves away while you look at it: turn round and walk to it backwards', 'visit:fourth_door', pin='four_in'), step('wick', 'Tell Wick how you did it', 'talk:wick', pin='wick')], reward=['milestone*1', 'xp:180'])
quest('stakes', 'Even Odds', cat='mastery', giver='bettany', why='Five beasts, two laps, no rules anybody has read.', steps=[
    step('run', 'Tell Bettany "Put me in the race", then ring the bell beside her. Steer left and right, forward is faster and costs breath, back lets her rest', 'signal:derby_run', pin='bettany', done=['give:coin*8', 'say:Bettany: "You came back! That is more than the insurance expected."']),
    step('win', 'Win a race. Ride over the bright stones, keep out of the mud', 'signal:derby_win', pin='bettany', done=['give:kite_red*12', 'give:treadwool*3', 'say:Bettany: "By a nose! I did not know that you had such a nose."']),
    step('fast', 'Finish a race in under 46 seconds. Ask Bettany for the next one, then ring the bell', 'signal:derby_fast', pin='bettany', done=['give:milestone*1'])], reward=['coin*20', 'xp:200'])
quest('one_lap', 'One Lap, No Stops', cat='mastery', giver='gerda', why='Five roads. Everyone at the roll call, every time.', steps=[step('lap', 'Walk the line into five camps without losing anybody. Stay ahead of the White, and load Seats and Medicine', 'signal:clean_road*5', pin='board')], reward=['milestone*2', 'treadwool*8', 'xp:300'], needs={'reached_toll': 'yes'})

collect('house_key', 'House Key', [
    'Drum Hill, first door. The table is set for four.', 'Drum Hill, second door. A drum with no skin. The skin is drying.', 'Drum Hill, under the drum. Somebody slept here so as not to miss it.', 'Bread Stair, first door. A loaf in the oven. It is a stone now, politely.', 'Bread Stair, second door. Forty names on a slate and what they owe. All crossed out.', 'Bread Stair, third door. A letter came here once and was never answered.',
    'Bread Stair, the narrow one. A chair for a cat.', 'Far Paddock, the gate. Not a house. The goat had a key.', 'Far Paddock, first door. Six horseshoes for one foot.', 'Far Paddock, the barn. A saddle as long as a street.', 'Two Wells, the left one. For the lid. Children.', 'Two Wells, the right one. For the other lid. Same children.',
    "Cutter's Row, first door. Eleven left shoes.", "Cutter's Row, second door. A coat with one sleeve, and a pin still in it.", "Cutter's Row, the school. Chalk on the board: TOMORROW WE", "Cutter's Row, last door. Scissors, very sharp, hung up very high.", 'High Shelf, first door. Jam, dated. The date is a bad joke by now.', 'High Shelf, the attic. A map with a town in the middle.', 'High Shelf, the shelf. Somebody locked a shelf.', 'Low Wall, first door. A ladle still hanging. It swings a little.',
    'Low Wall, second door. A bed made in a hurry, by somebody who never hurried.', 'Lower Lamps, first door. Oil for one more night.', 'Lower Lamps, the lamp room. Seven hooks, six lamps.', 'The tower. It was never locked. The key was for show.'],
    'key', ['#d0a044', '#8f6a24', RED], n=24, reward=['cutting*3', 'milestone*2', 'xp:250'], text='Every family has kept one, without knowing what it opens.')

# --- afterwards ---------------------------------------------------------------------------------------------------------
LIT = {'amber_lamp_out': 'amber_lamp', 'tower_lamp': 'amber_lamp'}
SMOKE = {'cold_hearth': 'campfire[lit=true,signal_fire=true]'}
change({'camp': 'heath'}, [put('bide', 'bide_packed')])
change({'lid': 'open'}, [put('bide', 'bide_packed'), swap('bide', {'heath_lid': 'air'}), stop_spawn('detour')])
change({'resolution': 'keep'}, [put('bide', 'bide_keep'), swap('bide', {'tower_lamp': 'amber_lamp', 'crack_lip': 'mended_seam'}), swap('laydown', {'amber_lamp_out': 'amber_lamp'}), skylook(sky(time=12900, fog='#a8566a', sky='#23264f', light=.16, stars=True, clouds=True)), add_spawn('heath', sp('bellwether', 5, (1, 1)))])
change({'resolution': 'free'}, [put('bide', 'bide_free'), swap('bide', {**LIT, **SMOKE, 'road_slab_stone': 'moss_block', 'window_lamp_a': 'amber_lamp', 'window_lamp_b': 'amber_lamp'}), swap('laydown', {'amber_lamp_out': 'amber_lamp'}), skylook(sky(time=1200, fog='#ffdf96', sky='#79bdf2', light=.32, clouds=True)), add_spawn('heath', sp('amble', 9, (1, 2))), add_spawn('heath', sp('amble_calf', 6, (1, 2)))])
change({'resolution': 'share'}, [put('bide', 'bide_share'), swap('bide', {**LIT, 'window_lamp_a': 'amber_lamp', 'crack_lip': 'mended_seam'}), swap('laydown', {'amber_lamp_out': 'amber_lamp'}), skylook(sky(time=23500, fog='#ff9a55', sky='#2c48a4', light=.24, stars=True, clouds=True)), add_spawn('heath', sp('amble', 5, (1, 2))), add_spawn('heath', sp('bellwether', 3, (1, 1)))])

# --- weather that somebody makes ------------------------------------------------------------------------------------------
change({'storm': 'on'}, [skylook(sky(time=12150, fog='#b98048', sky='#a5743f', light=.2, sun=False, fog_near=5, fog_far=52))])
for _n, _f, _s, _a, _b in (('1', '#d9cdbb', '#b7b4b8', 40, 190), ('2', '#ebe5d9', '#dcd8d2', 24, 110), ('3', '#f6f2ea', '#c94a3a', 14, 66)): change({'hunt': _n}, [skylook(sky(time=12150, fog=_f, sky=_s, light=.36, sun=False, clouds=False, fog_near=_a, fog_far=_b))])
change({'drive': 'on'}, [skylook(sky(day=False, time=18000, fog='#4a3626', sky='#17121a', light=.2, stars=False, sun=False, fog_near=16, fog_far=74))])
