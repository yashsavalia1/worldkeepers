"""The Borrowed Moon: people, talk, quests, the vote and what it leaves behind."""
from wk import *

INK, YELLOW, PAPER, IRON, RED = '#1d2230', '#e8c33b', '#efe8d6', '#5c6672', '#b0463c'
new = lambda q: {f'quest:{q}': 'new'}
on = lambda q, s: {f'quest:{q}': f'step:{s}'}
done = lambda q: {f'quest:{q}': 'done'}


def after(keep, free, share, ask=()):
    """What somebody says once the loans are settled."""
    return [node(when={'resolution': r}, text=t, ask=list(ask)) for r, t in (('keep', keep), ('free', free), ('share', share))]


# --- people -----------------------------------------------------------------------------------------------------------
plumb = opt('I seem to have lost the plumb.', do=['give:plumb'], when={'quest:whose_gate': ['active', 'done']})
npc('ines', 'Ines One', 'Clerk of Returns', person('#e8c9a8', '#5a3524', '#3a4a66', INK, style='uniform', hair_style='bun'), voice=1.15,
  idle=['Stamp. Stamp. That was my lunch.', 'Returns is upstairs. There are no stairs.', 'Office hours are always.', 'I have a very sharp pencil and nothing to cross out.', 'People hand in rings from places I have no drawer for. I have made a drawer.'],
  talk=[
    node(when=on('returns', 'hello'), text=['Up here! Do not look for the stairs. Somebody borrowed them in the year twelve.', 'This is the Office of Returns. You would be my first.'], ask=[
      opt('What do you return?', goto='nothing'), opt('How do I get up there?', goto='plumb')]),
    node('nothing', text=["So far, nothing. The form for giving things back is very clean.", 'Nobody has ever used one.'], ask=[opt('How do I get up there?', goto='plumb')]),
    node('plumb', text=['Catch. It is a plumb. It takes a stone from one thing and gives it to another.', 'You weigh three. Put two of them into the iron post by the bench. Then hop.', 'Properly hop. You will see.'], ask=[opt('[Catch it]', do=['give:plumb', 'popup:CLONK'])]),
    node(when=on('returns', 'plumb'), text=['Plumb in your hand, sneak, and right-click the post. Twice.', 'The post does not mind. It is what posts are for.'], ask=[opt('I dropped it over the edge.', do=['give:plumb'])]),
    node(when=on('returns', 'hop'), text=['Now hop. Not politely.', 'There is a ladder round the back, but it is a filing ladder. It needs a form.'], ask=[opt('I dropped it over the edge.', do=['give:plumb'])]),
    node(when=on('returns', 'gate'), text=['There. The green one, with the tag. One garden gate, small.', 'It is too heavy to carry, so take the weight out of it first. Then it is you who is too heavy.', 'That is how everything works here, I am afraid.'], ask=[opt('I dropped it over the edge.', do=['give:plumb'])]),
    node(when=on('returns', 'desk'), text=['Now you carry what the gate weighed. You see the difficulty.', 'Give the iron post by the desk some of it. Everybody does. It is on the third floor joist by now.'], ask=[opt('I dropped the plumb over the edge.', do=['give:plumb'])]),
    node(when=on('returns', 'window'), text=['There. Three stones again, like everybody.', 'The slip says District Two. Follow the lane and ask for Joss.'], ask=[opt('One gate. Going home.', do=['xp:40']), opt('What if nobody wants it back?', goto='wants')]),
    node('wants', text=['Then I will have been wrong for eleven years, and I can go home early.', 'I have never gone home early.']),
    node(when=on('two_more', 'report'), text=['A farm with a family on it. A pipe with somebody at the other end. Half a sea.', 'Every slip has the same box ticked. I always thought it was a stamp that got stuck.'], ask=[opt('Who ticks it?', goto='ticks')]),
    node('ticks', text=['The machine does. "Lender not at home." It does not knock first.', 'And it has just started printing. Downstairs, in the Registry. You can hear it through the floor.']),
    node(when=on('weighing', 'ines'), text=['She has locked the hall. She took her tea in, and the good rod, and she has locked it from inside.', 'I have the other key. I have had it for years. Nobody ever asked Returns for anything.'], ask=[opt('May I borrow it?', goto='key')]),
    node('key', text=['No.', 'You may have it.'], ask=[opt('[Take the key]', do=['set:hall=open', 'popup:CLICK', 'xp:40'])]),
    node(when=on('weighing', 'ask_ines'), text=['I want it all to go back. I have wanted that since I was nineteen.', 'I was born up here. Down there I cannot stand up. I would like you to know that I did think about it.'], ask=[opt('And if we asked them?', goto='asked')]),
    node('asked', text=['Then somebody would have to write to everybody. And read the answers.', 'I have a very sharp pencil.']),
    *after(['You signed it. I saw. It is a neat signature.', 'I have put the clean form back in the drawer. It will keep.'],
           ['The office is empty and the ledger is full. I ran out of ink on Thursday.', 'I was sick on the floor when the farm went. Then I stamped it.'],
           ['Forty letters today. One of them says no. In capitals.', 'I have pinned it up. It is the best one.'], ask=[opt('Come and work with me.', goto='come'), plumb]),
    node('come', text=['A room with low weight, and things people have lost. And they would want them back?', 'I will bring my own stamp.']),
    node(when=done('returns'), text=['Any news from the gate?', 'I have ruled a line for it. It is the first line in the book.'], ask=[opt('Who runs all this?', goto='runs'), plumb, opt('Is there really a club?', goto='overdue')]),
    node('runs', text=['Hale One, the Registrar. Forty-eight years. She weighs her tea before she drinks it.', 'She is not a bad person. She is a person who has done the sums.']),
    node('overdue', text=['The Overdue. We think it should all go back. We meet on Tuesdays.', 'There are four of us. One comes for the biscuits.']),
    node(text=['Returns is upstairs.', 'You will want to be lighter than that.'])])

npc('registrar', 'Hale One', 'The Registrar', person('#e2c9b0', '#e6e3dc', '#2b3040', '#1f2330', style='uniform', hair_style='bun', age='old') + [
    P('chair', (0, 0, 3), [B((-7, 9, -5), (14, 2, 9), '#7a5a3c', 'wood'), B((-7, 11, 3), (14, 14, 2), '#7a5a3c', 'wood')]), P('wheel0', (-8, 6, 3), [B((-1, -6, -6), (2, 12, 12), IRON, 'metal')], role='spin'), P('wheel1', (8, 6, 3), [B((-1, -6, -6), (2, 12, 12), IRON, 'metal')], role='spin')], voice=.8,
  idle=['Eleven seas hang from this desk. Sit down carefully.', 'The tide is on time. It is always on time.', 'Fourteen ounces. The cup is heavier than yesterday.'],
  talk=[
    node(when=on('next_slip', 'hale'), text=['She looks at the slip for the valley. She reads all of it.', 'She stamps it CANCELLED, straightens it, and hands it back.', 'Then she weighs her tea.'], ask=[opt('There were people living there.', goto='people'), opt('[Leave the book of cuts on her desk]', do=['xp:60'])]),
    node('people', text=['There generally are.', 'Read the book of cuts. Read the second year. Then come and tell me I should not sleep.'], ask=[opt('[Take the book]', do=['xp:60'])]),
    node(when=on('weighing', 'ask_hale'), text=['You hold it, then. Do you feel it pull? That is the coast of somewhere.', 'I will do you the sums for all three. I do not cheat on sums.'], ask=[opt('If we extend the loans?', goto='s_keep'), opt('If everything goes back?', goto='s_free'), opt('If we ask first?', goto='s_share')]),
    node('s_keep', text=['Every sea stays where it is. The land wears out, so you cut a new square every ten years.', 'You sign for it. You, by hand. I recommend not looking at the sketch.'], ask=[opt('And if it all goes back?', goto='s_free'), opt('And if we ask?', goto='s_share'), opt('Thank you. I will think about it.')]),
    node('s_free', text=['The staples open and the land sinks home. Gently, if I do it.', 'The tides become small. Two thousand people live on an iron ring and cannot stand anywhere else.'], ask=[opt('And the loans as they are?', goto='s_keep'), opt('And if we ask?', goto='s_share'), opt('Thank you. I will think about it.')]),
    node('s_share', text=['A third of this moon would do. It is in the oldest note. A third, and hard work, in shifts.', 'Somebody has to say no to a street. I have never been good at that part.'], ask=[opt('And the loans as they are?', goto='s_keep'), opt('And if it all goes back?', goto='s_free'), opt('Thank you. I will think about it.')]),
    node(when=on('weighing', 'vote'), text=['The pans are level. They have not been level since I was twenty-six.', 'Heavy on my pan to keep it. Pull the five cords to send it home. Stand on the middle plate, exactly true, and we ask.'], ask=[opt('I know what I want to do.', do=['vote:loans']), opt('Tell me the sums again.', goto='s_keep')]),
    *after(['Steady as anything. Thank you. I slept, a little.', 'The new square has a cow on it. Nobody wrote down the cow.'],
           ['I held my own farm up for forty-eight years. It weighed nothing at all when it went.', 'They have given me a window. I am told people look out of them.'],
           ['My shift is Wednesdays. I carry a street from the bakery to the pump.', 'It is good to be checked. Come and audit me whenever you like.'], ask=[opt('"Nine lines," the page says.', goto='nine')]),
    node('nine', text=['We thought it was a mistake.', "We don't make mistakes."]),
    node(when={'hale': 'beaten'}, text=['The book is under the glass. Go on. You have earned the reading of it.']),
    node(when={'quest:whose_gate': ['active', 'done']}, text=['A gate has been returned. I have been told. It is noted.', 'Nine ounces lighter. I had to move an inkwell.'], ask=[opt('How much of this is borrowed?', goto='much')]),
    node('much', text=['All of it. That is what the word on the door means.', 'It is in good condition, it is weighed every night, and it is not lost. Not one other world can say that of its land.']),
    node(text=['Name, district, weight.', 'You are new. That is not a crime. It is a form.'])])

npc('joss', 'Joss Two', 'Farmer', person('#d9a07a', '#8a5a30', '#6b7a44', '#4a3a28', style='apron', hat='straw'), voice=.95,
  idle=['Shut the gate, would you.', 'There is nothing behind it. Shut it anyway.', 'Barley does well up here. It thinks it is floating.', 'Reverend! Off the roof!'],
  talk=[
    node(when=on('whose_gate', 'joss'), text=['That is ours. That is the hen gate.', 'Bring it here. I want to see something.']),
    node(when=on('whose_gate', 'hang'), text=['It fits. A hundred and forty years, and it fits.', 'Come and see the lane. Bring nothing you would mind dropping.'], ask=[opt('What happened here?', goto='gran')]),
    node('gran', text=['My great-great-gran went out to shut the hens in.', 'When she turned round, there was no lane.'], ask=[opt('Show me the lane.', do=['xp:20'])]),
    node(when=on('whose_gate', 'slip'), text=['This came with the farm. We keep it behind the clock.', '"Vacant land. Lender not at home." She was at home. She was in the hen-yard.'], ask=[opt('[Take the slip]', do=['give:slip_farm']), opt('Would you go back?', goto='back')]),
    node('back', text=['I went down once, on a rope. I could not lift my own head.', 'They fed me soup lying down. They were very nice about it.'], ask=[opt('[Take the slip]', do=['give:slip_farm'])]),
    node(when=on('weighing', 'ask_joss'), text=['Somebody asks me every year if I would like a new form. Nobody ever asked if I would like the lane.', 'If it goes, I go with it. On wheels, if I have to.'], ask=[opt('And if people lent it, knowing?', goto='knowing')]),
    node('knowing', text=['Then I would want to be the one who signs. For our half.', 'And I would want to know who has the other half.']),
    node(when=on('other_half', 'home'), text=['You can see it from the kitchen. A light at the end of the lane.', 'I know there is nothing past it. But if somebody down there looks up.'], ask=[opt('They might.', do=['xp:20'])]),
    node(when=on('hens_first', 'home'), text=['He sat down? Reverend sat down?', 'He has not sat down since my wedding.'], ask=[opt('He seemed glad to.', do=['xp:20'])]),
    *after(['I have a new form. It is a nicer paper.', 'I shut the gate this morning. I stood there a bit.'],
           ['I am going down with it. I have a frame with wheels, and two hens.', 'There is a light at the other end of the lane. I saw it from the edge. It was on.'],
           ['I signed. My own name, on our own slip. One year.', 'The other half signed too. They put: "About time."'], ask=[opt('Do you need anything done?', goto='jobs')]),
    node('jobs', text=['There is always something. There is the lane, and there is Reverend.'], ask=[opt('What about the lane?', goto='lane', when=new('other_half')), opt('Who is Reverend?', goto='rev', when=new('hens_first'))]),
    node('lane', text=['I would like a light at the end of it. Two office lamps, proper ones.', 'In case the rest of the lane is still there and somebody is walking down it.'], ask=[opt('I will bring two lamps.', do=['start:other_half'])]),
    node('rev', text=['Our rooster. The family got larger up here. He is taller than the barn and has eaten its door.', 'He is not wicked. He has a very small yard for so much rooster.'], ask=[opt('I will have a word with him.', do=['start:hens_first'])]),
    node(when={'quest:whose_gate': ['active', 'done']}, text=['Mind the edge. Hens first, then children, then you.'], ask=[opt('Do you need anything done?', goto='jobs'), opt('Who runs the Registry?', goto='aunt')]),
    node('aunt', text=['Hale One. She was not always One.', 'She sends a card at new year. I do not think I should say more than that.']),
    node(text=['If it is about the rooster, I know.'], ask=[opt('It is about the rooster.', goto='rev', when=new('hens_first')), opt('Lovely farm.', goto='lovely')]),
    node('lovely', text=['It is cut very straight, people say.'])])

npc('rafe', 'Rafe Three', 'Shepherd', person('#c98f68', '#2c1c14', '#7a6a58', '#3f382f', style='rags', hat='hood'), voice=1.05,
  idle=['The ponies all face that way to sleep.', "I've turned them round. They turn back.", 'I put out one cup too many again.', 'Nobody lives here. I sweep, though.'],
  talk=[
    node(when=on('largest', 'rafe'), text=['You came up the front steps. Nobody uses the front steps.', 'There is a whole town here and it is only me. Every door is locked. The street signs are washed blank.'], ask=[opt('Whose town is it?', goto='whose'), opt('Where do the ponies go?', goto='ponies')]),
    node('whose', text=['Nobody can tell me. The book says no claim is possible. I asked what that means and they stamped my hand.', 'Go up to the third terrace. Look in at a kitchen.'], ask=[opt('I will look.', do=['xp:20'])]),
    node('ponies', text=['Up. Always up, to the third terrace, and then they stand at the edge and look out.', 'Go and see. You can look in at a kitchen on the way.'], ask=[opt('I will look.', do=['xp:20'])]),
    node(when=on('largest', 'tell'), text=['A small stair, over every door. I thought that was just how doors were.', 'They took their coats. So they knew they were going. That is better, is it not? That is a bit better.'], ask=[opt('Somebody left a cup out for you.', goto='cup'), opt('Somebody must know this place.', goto='know')]),
    node('cup', text=['No. That one is mine. I put it out for them.'], ask=[opt('...', do=['xp:20'])]),
    node('know', text=['If you ever meet them, tell them the gutters are clear. I do them in spring.'], ask=[opt('I will tell them.', do=['xp:20', 'flag:gutters'])]),
    node(when=on('they_turn_back', 'rafe'), text=['Three hills, and all three point the same way. Off the edge. Off the moon.', 'I will keep the bearing. Somebody might come by who can use one.'], ask=[opt('Keep it dry.', do=['xp:20'])]),
    *after(['Still nobody to tell. I have swept the second terrace.', 'I put out two cups now. It looks less like a mistake.'],
           ['It went down in the night. All of it, quite slowly. I sat on the top step until my ears hurt.', 'A light came on where it landed. Somebody came out with a lamp. The ponies were pleased.'],
           ['They want it back most of all, whoever they are, so it goes first. I sweep it for them until then.', 'I wrote "whoever you are" on the envelope. Ines says that is allowed now.'], ask=[opt('What do the ponies look at?', goto='look', when=new('they_turn_back'))]),
    node('look', text=['I have tried to work it out. One pony is no use, it could be looking at anything.', 'Three ponies on three hills would be a line.'], ask=[opt('I will find three ponies.', do=['start:they_turn_back'])]),
    node(when={'quest:largest': ['active', 'done']}, text=['Would you like tea? I have made one too many.'], ask=[opt('What do the ponies look at?', goto='look', when=new('they_turn_back')), opt('Please.', do=['give:level_tea', 'xp:5'], when={'quest:largest': 'done'})]),
    node(text=['You are the first person up here since the man with the ledger.', 'He looked at the doors for a long time and wrote nothing down.'], ask=[opt('What do the ponies look at?', goto='look', when=new('they_turn_back'))])])

npc('corr', 'Corr Four', 'Warden of the Heat Main', person('#b9805a', '#3a2418', '#a85c3a', '#33404f', style='apron', hair_style='beard', hat='goggles'), voice=.8, shop=[('stone_chit*6', 'moon_lamp*2'), ('stone_chit*1', 'minecraft:paper*2'), ('stone_chit*8', 'copper_ingot*6'), ('staple_iron*2', 'coal*8'), ('stone_chit*20', 'true_weight*1')],
  idle=['Feel that? Steady as anything.', 'My youngest will not sleep without it.', 'Mind the pavement, it is warm.', 'There, there. Good pipe.'],
  talk=[
    node(when=on('two_more', 'corr'), text=['Warmest streets on the moon. Nobody in Four owns a coat.', 'It has always been there, the main. Put your hand on it. Go on.'], ask=[opt('It beats.', goto='beats'), opt('Where does it come from?', goto='from')]),
    node('beats', text=['That is the pump. I think it is the pump.', 'I have never found a pump.'], ask=[opt('Have you looked in the filter?', goto='filter')]),
    node('from', text=['From always. It says so on the plate.', 'The slip is somewhere. It says "warmth, assorted".'], ask=[opt('Have you looked in the filter?', goto='filter')]),
    node('filter', text=['Not since my father. It is under the boiler hall. Take the slip with you, and mind Boiler Six.'], ask=[opt('[Take the slip]', do=['give:slip_lamps'])]),
    node(when=on('weighing', 'ask_corr'), text=['Three children. The oldest wants to be a tree. She has never seen a tall one.', 'If the pipe goes, they sleep in their coats. They would have to get coats.'], ask=[opt('Somebody else is cold because of it.', goto='cold')]),
    node('cold', text=['I know. I read the cloth. I have read it about forty times.', 'I still pat the pipe. I do not know who I am patting.']),
    node(when=on('this_line', 'tell'), text=['You wrote back? What did you write?', 'No. Do not tell me. Tell me if they answer.'], ask=[opt('I will.', do=['xp:20'])]),
    node(when=on('boiler_six', 'home'), text=['It is asleep on the ceiling. I have never seen it asleep.', 'I shall put a cushion under it, in case.'], ask=[opt('A large one.', do=['xp:20'])]),
    node(when={'heat_line': 'leave'}, text=['Olive told me. You left the pipe as it was.', 'The street is warm. I walk on the cold side of it now. I made one.'], ask=[opt('Do you need a hand?', goto='jobs'), opt('What do you sell?', do=['shop'])]),
    node(when={'heat_line': 'return'}, text=['The pipe is only a pipe now. It ticks a bit when the sun goes round.', 'Forty pairs of socks came up it, first. Somebody down there knits.'], ask=[opt('Do you need a hand?', goto='jobs'), opt('What do you sell?', do=['shop'])]),
    node(when={'heat_line': 'compromise'}, text=['Two handles. I turn mine at seven, she turns hers at eight.', 'We have never met. She whistles down the pipe.'], ask=[opt('Do you need a hand?', goto='jobs'), opt('What do you sell?', do=['shop'])]),
    *after(['Streets are warm. I ought to be pleased. I am pleased.', 'I pat the pipe a bit less.'],
           ['We live in a filing tower now. I am under F. The children have coats. They keep the hoods up indoors.', 'The oldest saw a real tree go past, on its way down.'],
           ['Tuesdays and Fridays I carry the bakery. It is not as heavy as you would think. The ovens are.', 'We gave up half the streets. We kept the half with the swings.'], ask=[opt('Do you need a hand?', goto='jobs'), opt('What do you sell?', do=['shop'])]),
    node('jobs', text=['Two things, since you ask. There is the cloth, and there is Boiler Six.'], ask=[opt('The cloth from the filter?', goto='line', when=new('this_line')), opt('What about Boiler Six?', goto='six', when=new('boiler_six'))]),
    node('line', text=['Somebody wrote that and put it down a pipe. A person does that when they have tried everything else.', 'There is a hatch on the main. Things go down it. I have lost two spanners that way.'], ask=[opt('I will write back.', do=['start:this_line'])]),
    node('six', text=['It tore off its bolts in the spring and now it floats about being angry.', 'If you took the weight out of it, it would go up where it is cool. I have always found that helps.'], ask=[opt('I will try.', do=['start:boiler_six'])]),
    node(text=['Warm enough for you?'], ask=[opt('Do you need a hand?', goto='jobs'), opt('What do you sell?', do=['shop'])])])

npc('dot', 'Dot Four', "Corr's youngest", person('#b9805a', '#3a2418', '#e8c33b', '#5e8c4a', style='dress', hair_style='long', age='child'), voice=1.6,
  idle=['The pipe says good night. Thump.', 'I can jump over a grown-up.', 'My carp has a letter on it.', 'I am not allowed on the roof. I am up there a lot.'],
  talk=[*after(['The pipe says good night slower now.', 'I say it slower back.'], ['I have a coat. It has a pocket. I keep a bit of pipe in it.', 'It does not say anything.'], ['I wrote to a girl. She has a sun. Ours is a pipe.', 'We are going to swap a drawing.']),
        node(text=['Do you want to know a secret about the crates?', 'If you are light they go up. If you are heavy they go down. If you scream they go the same.'], ask=[opt('Thank you. That is useful.', do=['xp:5']), opt('What is the letter on your carp?', goto='letter')]),
        node('letter', text=['It says "hello do you have a dog". I send one every week.', 'The carp only goes round in a circle. But it is a big circle.'])])

npc('ster', 'Ster Five', 'Harbourmaster', person('#c08a66', '#d8d4cc', '#2f6c7d', '#26323f', style='coat', hair_style='beard', hat='cap', age='old'), voice=.7, shop=[('stone_chit*6', 'carp_pie*2'), ('stone_chit*10', 'fish_oil*3'), ('stone_chit*4', 'cod*4'), ('stone_chit*30', 'tether*1')],
  idle=["Mind the step. From where you're standing it's a cliff.", 'She is out there. She goes round about now.', 'I lean. It is the floor that is wrong.', 'A sea ought to have two sides.'],
  talk=[
    node(when=on('two_more', 'ster'), text=['The tide went out one night and did not come back in. My grandfather was mending a net.', 'He looked up and the far shore was gone. So they painted one.'], ask=[opt('They painted a shore?', goto='paint'), opt('What holds the sea up?', goto='hold')]),
    node('paint', text=['On the wall at the end. With little lights in the windows. It is quite good.', 'Go and look. Take the slip. It says "far shore not included".'], ask=[opt('[Take the slip]', do=['give:slip_harbour'])]),
    node('hold', text=['She does. They wanted something heavy, and she had come along with the water.', 'Four anchors, in her back. I heard them do it. Take the slip, and go and see the wall.'], ask=[opt('[Take the slip]', do=['give:slip_harbour'])]),
    node(when=on('old_fathom', 'home'), text=['There she goes. Look at that.', 'The sea is a hand lower and I do not care.'], ask=[opt('She sang something.', goto='sang')]),
    node('sang', text=['Two notes. The loudspeaker has the other five. I always thought it stopped too soon.'], ask=[opt('...', do=['xp:20'])]),
    node(when=on('weighing', 'ask_ster'), text=['I want the sea to have its far side again. I would not see it. I am eighty.', 'I cannot go down with it. Somebody would have to tell me what it looks like.'], ask=[opt('I would tell you.', do=['flag:ster_promise'])]),
    *after(['Tide is on time. She is not there. It is just water now, holding on.' , 'They sent a man to repaint the shore.'],
           ['It went home. I heard gulls for about a minute.', 'They tell me it has two sides. I have it written down, both of them.'],
           ['The harbour is on the list that goes. I voted for it. I am a fool.', 'I have a chair on the quay at One. It leans just right.'], ask=[opt('Could somebody free her?', goto='free', when=new('old_fathom')), opt('Is there anything to do here but look?', goto='race', when=new('regatta')), opt('What do you sell?', do=['shop'])]),
    node('free', text=['Not by hitting her. Everybody who came near brought another anchor, so she hits first.', 'When she jumps, she hangs. Use the plumb on her then. An anchor that weighs nothing falls out.'], ask=[opt('I will try to be gentle.', do=['start:old_fathom'])]),
    node('race', text=['There is the Regatta. A crate, eight brass rings, ninety seconds.', 'Light goes up, heavy goes down. Nobody has finished since the Beckers, and they were one person by the end.'], ask=[opt('Put my name down.', do=['start:regatta'])]),
    node(text=['At low tide the sea drops by a whole house and shows her teeth. There is a door under this quay. You will feel it in your knees.'], ask=[opt('Could somebody free her?', goto='free', when=new('old_fathom')), opt('Is there anything to do here but look?', goto='race', when=new('regatta')), opt('What do you sell?', do=['shop'])])])

npc('pim', 'Pim None', 'Guide, of no district', person('#d8ac88', '#c65a2a', '#5e8c4a', '#5c6672', style='rags', hat='goggles', age='child'), voice=1.35, shop=[('stone_chit*12', 'tide_kite*1'), ('stone_chit*6', 'drift_crate*1'), ('stone_chit*18', 'weighted_boots*1'), ('stone_chit*8', 'anchor_post*1'), ('stone_chit*3', 'bag_silk*2')],
  idle=['No number, no tax.', 'No school, either. I can count to None.', 'Chalk a zero on it. Then it is mine.', 'Jump off that. Honestly. Jump off it.', 'The hare is mine. He weighs nothing, so nobody can say how many I have.'],
  talk=[
    node(when=on('number_please', 'pim'), text=['"Born between the bridge and the bell." That is a place. She wrote it down as a place.', 'What number is it?'], ask=[opt('It is Six.', goto='six'), opt('It is still None. But it is written.', goto='none')]),
    node('six', text=['There is no district Six.', 'There is one person in it. That is loads.'], ask=[opt('Mayor Pim.', do=['xp:30', 'set:pim=six'])]),
    node('none', text=['Pim None. With a stamp.', 'I am going to be so smug.'], ask=[opt('You were already.', do=['xp:30', 'set:pim=none'])]),
    *after(['They cut a new one. I stood in it before anybody. It smelled of cow.', 'I chalked a zero on the cow.'],
           ['Nobody has a district now. Everybody is None. I am giving lessons.', 'Lesson one is: hold on to something.'],
           ['I carry the forms about. People down there open the door and I say, hello, it is about the moon.', 'One of them gave me a pie. It just stayed on the plate.'], ask=[opt('What are you selling?', do=['shop']), opt('Do you want a number?', goto='number', when=new('number_please'))]),
    node('number', text=['I asked once. The form wants a birthplace. I was born on the Seam, on a cart, between two places.', 'If somebody else asked, somebody tall, they might write something down.'], ask=[opt('I will ask.', do=['start:number_please'])]),
    node(when={'pim': 'six'}, text=['Mayor Pim. You may bow. It costs a chit.', 'Population of Six: one. We are having an election and I am worried.'], ask=[opt('What are you selling?', do=['shop']), opt('How do the tides work?', goto='tides')]),
    node(when={'pim': 'none'}, text=['Pim None, with a stamp. I show it to everybody. I showed it to a carp.', 'Best thing here? Get light, run, jump, open a kite.'], ask=[opt('What are you selling?', do=['shop']), opt('How do the tides work?', goto='tides')]),
    node(text=['Best thing about here? Get light, run, jump, open a kite.', 'Worst thing? Coming down in soup.'], ask=[opt('What are you selling?', do=['shop']), opt('Do you want a number?', goto='number', when=new('number_please')), opt('How do the tides work?', goto='tides')]),
    node('tides', text=['High tide, everybody is two lighter. Low tide, one heavier. The speaker tells you.', 'Best jumping is high tide off the Hall roof. I did not say that.'])])

npc('bell', 'Bell One', 'Weighbridge clerk', person('#8a5a3c', '#1f1714', '#e8c33b', INK, style='uniform', hat='cap'), voice=1.0, shop=[('stone_chit*2', 'level_tea*1'), ('stone_chit*5', 'dust_potato*4'), ('emerald*1', 'stone_chit*8')],
  idle=['Next. Three stones. Next.', 'Everybody weighs three. It is a very calm job.', 'Step off, please. Step on. There, you see.', 'No running on the scale.', 'Rings off, belts off, please. Still three stones. How.'],
  talk=[
    node(when=on('number_please', 'bell'), text=['Pim? The Seam baby? I was on duty.', 'The cart stopped on my scale. It said seven stones, and then it said eight.', 'I have it in the book. I did not know what column.'], ask=[opt('Was that here, on the bridge?', goto='bridge')]),
    node('bridge', text=['Between the bridge and the bell. Wick had the kettle on. Ask Wick, he will want to be asked.'], ask=[opt('Thank you.', do=['xp:20'])]),
    node(when=on('dead_weight', 'home'), text=['The Bailiff has filed you under Settled. There is one other name in that drawer, and it is his.'], ask=[opt('I will take that.', do=['xp:20'])]),
    *after(['Three stones. Next. The queue is back to normal.', 'I weighed the new square. It moos.'], ['Nobody comes to be weighed. I weigh the wind.', 'It was two stones on Sunday. That was a good Sunday.'], ['Everybody comes to be weighed now, to see who carries what.', 'I have a queue. I have had to buy a rope.'],
           ask=[opt('What do you sell?', do=['shop']), opt('What is the Bailiff?', goto='bailiff', when=new('dead_weight')), opt('Who is the lightest you have had?', goto='zero', when=new('zero'))]),
    node('bailiff', text=['He walks the Seam and weighs what you owe. He tests every new arrival, sooner or later.', 'He likes to see a thing finished off in the air. Three of them, while they hang. Then he likes to see you.'], ask=[opt('Then he shall see me.', do=['start:dead_weight'])]),
    node('zero', text=['Lodge Five. He went from this bridge to the harbour and never weighed more than one, not once.', 'There is a pale plate here and a pale plate there. He is in the visitor book as "a breeze".'], ask=[opt('I could be a breeze.', do=['start:zero'])]),
    node(text=['Welcome to the Moon. Stand on the plate. Do not hold on to anything you love.', 'Three stones. Lovely. Next.'], ask=[opt('What do you sell?', do=['shop']), opt('What is the Bailiff?', goto='bailiff', when=new('dead_weight')), opt('Who is the lightest you have had?', goto='zero', when=new('zero'))])])

npc('wick', 'Wick One', 'Keeps the Level Cup', person('#e0b48c', '#9a8f80', '#7a4a5a', '#3f382f', style='apron', hair_style='bald', age='old'), voice=.85, shop=[('stone_chit*3', 'level_tea*2'), ('stone_chit*6', 'stilt_cheese*2'), ('heather*4', 'stone_chit*2'), ('stone_chit*7', 'carp_pie*2')],
  idle=['Lids on the table, please.', 'If your tea leaves the cup, it is free.', 'Fourteen ounces. She will send it back.', 'That is not a draught. That is the tide.'],
  talk=[
    node(when=on('number_please', 'wick'), text=['I had the kettle on. It went over the counter, up past the lamp and out at the window.', 'And there was Pim. Loudest thing I ever heard. Put that down as a birthplace.'], ask=[opt('Between the bridge and the bell.', do=['xp:20'])]),
    node(when=on('level_cup', 'home'), text=['Now. We weigh it. We drink it. We weigh the cup.', 'What is missing is what you had. That is the whole of my philosophy.'], ask=[opt('It is good tea.', do=['xp:20'])]),
    node(when=on('founder_sinking', 'home'), text=['"Lender not at home. E. P." On his own foot. Under his own statue.', 'He drew the lines for the first cuts, and then he wrote that where nobody would see it. And then he started to sink.'], ask=[opt('What became of him?', goto='pask')]),
    node('pask', text=['A man who smelled of rain asked if he would carry something heavy. He thought he deserved it.', 'That is all my grandmother would say. She gave him tea. He left a dent in the chair.'], ask=[opt('...', do=['xp:20'])]),
    *after(['Business as usual. I do a square cake now. Commemorative.', 'Nobody has finished one.'], ['I kept the counter and one table. The rest went home. It was a nice table, it had a view coming.', 'Tea is on me. Everything is on me, now.'], ['We are half the size and twice as loud. There is a rota for the sugar.', 'I have not been this tired since I was happy.'],
           ask=[opt('What is on the menu?', do=['shop']), opt('Can I help with anything?', goto='help', when=new('level_cup')), opt('Is the statue sinking?', goto='statue', when=new('founder_sinking'))]),
    node('help', text=['She has not finished a cup in forty-eight years. The Registrar. She weighs it and sends it back.', 'I think it is the heather. Bring me fresh, off the Heath, and milk from something tall.'], ask=[opt('Heather and tall milk.', do=['start:level_cup'])]),
    node('statue', text=['A finger a year. Surveyor Pask. When I was a boy you could read his belt.', 'There is something written lower down. There is a hatch behind the plinth, if you do not mind the dark.'], ask=[opt('I do not mind the dark.', do=['start:founder_sinking'])]),
    node(text=['Sit. Hold the cup by the lid.', 'You are not from here. You put your feet down.'], ask=[opt('What is on the menu?', do=['shop']), opt('Can I help with anything?', goto='help', when=new('level_cup')), opt('Is the statue sinking?', goto='statue', when=new('founder_sinking'))])])

npc('fen', 'Fen One', 'Second member of the Overdue', person('#c79a78', '#4a3020', '#4a5a4a', '#2c3440', style='coat', hair_style='long', hat='bandana'), voice=1.1,
  idle=['Give it back. Pass the biscuits.', 'We are four. We were five. He got a promotion.', 'Tuesday. Bring a chair.'],
  talk=[*after(['We still meet. It is mostly biscuits.', 'I have written a very strong letter to you. It is in the post.'], ['We won. I did not expect it to be so quiet.', 'I came for the biscuits, you know. I never told Ines.'], ['Every meeting is a meeting now. Everybody has a motion.', 'I moved that we stop at nine. It was sent to a committee.']),
        node(text=['We are the Overdue. We say: give it back and see what is left.', 'What is left is us, on a rock. We have not finished that part of the leaflet.'], ask=[opt('Does the Registrar know?', goto='know'), opt('Do you have a leaflet?', goto='leaf')]),
        node('know', text=['She sends the biscuits.']), node('leaf', text=['It says OVERDUE on the front. Inside it says "see front".'])])

npc('hob', 'Hob Five', 'Net mender', person('#a8744e', '#e0d8c8', '#c9a05a', '#2f4a55', style='apron', hat='straw', age='old'), voice=.9, shop=[('string*6', 'stone_chit*2'), ('stone_chit*14', 'tide_kite*1'), ('stone_chit*4', 'string*6')],
  idle=['A net is mostly holes. You charge for the string.', 'The carp go over at dusk. If there were a dusk.', 'Pull. Now let go. That is fishing up here.', 'Somebody jumps off things with my net sewn in. It holds. I charge for the string.'],
  talk=[*after(['Same nets, same holes.'], ['No sea, so I mend curtains. Curtains are nets for looking.'], ['They gave me a street to hold on Mondays. I have put it in a net.']),
        node(text=['You want to ride a crate, look where you want to go. Not where you are.', 'And let go before the wall. People forget to let go.'], ask=[opt('What do you sell?', do=['shop']), opt('What lives in the sea?', goto='sea')]),
        node('sea', text=['She does. The rest is fish being polite.'])])

npc('tam', 'Tam Nought', 'Greases the chain', person('#a8714c', '#8a8f98', '#c89b3c', '#3b4450', style='coat', hair_style='long', hat='goggles', age='old'), voice=.9, shop=[('stone_chit*8', 'tide_kite*1'), ('stone_chit*4', 'level_tea*2'), ('stone_chit*10', 'staple_iron*3')],
  idle=['The planet pulls. The chain pulls back. I grease.', 'This is Staple Nought. The others were copies.', 'Rains here twice a year. Upwards, once.', 'On a clear night you can see your own roof. It is always a clear night.', 'I could always see your roof. Now you can see my chain. Wave.'],
  talk=[node(text=['You came up. Most people send a form.', 'This is the first staple. It holds the moon to itself. The chain holds it to the rest of you.'], ask=[opt('Who climbs the chain?', goto='chain'), opt('What is that plank for?', goto='plank'), opt('What do you sell?', do=['shop'])]),
    node('chain', text=['Nobody. There is a flat bit two links up, where I put my lunch once.', 'It was gone in the morning. Something better was there. I left it alone.'], ask=[opt('What is that plank for?', goto='plank'), opt('I will bring my own lunch.')]),
    node('plank', text=['The Long Drop. Twelve rings, all the way down. Sneak and you fall faster. Ten seconds is the record, and I was younger.', 'Step off when you feel light. Or when you feel lucky.'], ask=[opt('Who climbs the chain?', goto='chain'), opt('I will watch my step.')])])

npc('crane', 'Auditor Crane', 'Auditor', person('#dcc3ad', '#77706a', '#f1efe9', '#8b8f98', style='coat', hair_style='short', face='sleepy'), voice=.8,
  idle=['He brushes his left shoulder.', 'He has tied his ledger to his wrist.', 'Please do not jump near the ledger.'],
  talk=[
    *after(['Nothing was sent back. Thank you. That is one road fewer.', 'I thought I should feel better about it.'], ['A thousand returns in one night. Each of them a road.', 'I have closed two. I sat down after two.'], ['Letters, now. Up and down. A letter needs a road as well, but a narrow one.', 'I have written: Pending. I have never written that before.']),
    node(when={'quest:two_more': ['active', 'done']}, text=['Please do not send anything back.', 'Every return needs a road. I close roads.'], ask=[opt('Who do you work for?', goto='heaven'), opt('These people were robbed.', goto='robbed')]),
    node('heaven', text=['Heaven. It is a place.', 'The pay is poor.']),
    node('robbed', text=['Yes. And it is all written down, every spoon. I have never seen loan slips so well kept.', 'It upset me. I had to sit.']),
    node(text=['I dislike low weight. One reaches for a pen and it is elsewhere.', 'Are you returning that gate? I would rather you did not.'], ask=[opt('It is one gate.', goto='one'), opt('Who do you work for?', goto='heaven')]),
    node('one', text=['It is always one gate.'])])

npc('nan', 'Nan Two', "Joss's aunt, keeps the hens", person('#d9a07a', '#cfc8ba', '#8c6a7a', '#4a3a28', style='dress', hair_style='bun', age='old'), voice=1.05, shop=[('stone_chit*3', 'stilt_milk*2'), ('stone_chit*4', 'egg*3'), ('wheat*8', 'stone_chit*2'), ('stone_chit*6', 'stilt_cheese*2')],
  idle=['Eleven, twelve. Where is thirteen? Look up.', 'I had a sister who could count.', 'Milk is up the ladder.'],
  talk=[
    node(when=on('weighing', 'ask_joss'), text=['My sister signs it every year, our farm. She thinks we do not know her hand.', 'Tell her the hens are well.'], ask=[opt('I will tell her.', do=['xp:10', 'flag:hens_well'])]),
    *after(['Another year on the form. She pressed very hard this time, it went through the paper.'], ['I am staying up here. Somebody has to sit with her.', 'We do not talk. She weighs the biscuits.'], ['She came to the farm on Wednesday, with a street on her back. She put it down and had an egg.']),
    node(text=['Milk, eggs, tall cheese. Do not look at Reverend directly.'], ask=[opt('What do you sell?', do=['shop'])])])

# --- the main quest ---------------------------------------------------------------------------------------------------
quest('returns', 'The Office of Returns', why='A clerk in District One has never processed a return. You could be her first.', steps=[
  step('hello', 'Right-click the loudspeaker by the bench at the Office of Returns. The clerk sits upstairs. Ask her how to get up there: she gives you a plumb', 'have:plumb', pin='returns_bench'),
  step('plumb', 'Make yourself light: take the plumb in your hand, sneak (Shift) and right-click the iron post beside the bench, twice. Each click gives it one of your three stones', 'signal:lent*2', pin='returns_post'),
  step('hop', 'With one stone you jump six blocks high. Jump in at the open window above the bench. Too heavy? Look at the bar on the right and give the iron post more stones', 'visit:returns_office', pin='returns_office'),
  step('gate', 'The green garden gate is too heavy to carry. Right-click it with the plumb, without sneaking, three times: its stones go over to you', 'signal:gate_lifted', pin='returns_gate', done=['give:gate_item', 'popup:HUP']),
  step('desk', 'Now you are the heavy one. Sneak (Shift) and right-click the iron post by the desk with the plumb until you carry three stones again', 'signal:desk_lent', pin='returns_desk'),
  step('window', 'Talk to Ines at the window', 'talk:ines', pin='ines')], reward=['stone_chit*10', 'bag_silk*4', 'dust_potato*3', 'xp:120', 'say:Four Bag Silk, two sticks and two string make a Tide Kite. While you weigh one stone or less, it carries you.'], then='whose_gate')
quest('whose_gate', 'Whose Gate', giver='ines', why='It would be the first return in 140 years.', steps=[
  step('farm', 'Take the garden gate to the farm, District Two. Follow the marker, the gate weighs nothing now', 'visit:farm', pin='farm'),
  step('joss', 'Give the gate to Joss: right-click him in front of the farmhouse', 'bring:gate_item>joss', pin='joss', done=['popup:CLACK']),
  step('hang', 'Talk to Joss: does the gate fit?', 'talk:joss', pin='joss'),
  step('lane', 'Walk down the lane until it stops', 'visit:lane_end', pin='lane_end', done=['say:The lane goes on for one more step. Then it is cut, straight as bread.']),
  step('slip', 'Go back to Joss and take the loan slip of the farm', 'have:slip_farm', pin='joss')], reward=['stilt_milk*3', 'staple_iron*4', 'xp:180'], then='two_more')
quest('two_more', 'Lender Not at Home', giver='ines', why='Each district keeps a slip, and each slip has a hole in its story.', steps=[
  step('corr', 'The Lamps, District Four: ask Corr about his pipe and take his loan slip', 'have:slip_lamps', pin='corr', any=True),
  step('filter', 'The Lamps: take the stairs down inside the boiler hall and pick up the scrap of cloth at the filter. Keep to the wall, the loose boiler attacks whoever comes near', 'have:cloth_scrap', pin='filter', any=True),
  step('ster', 'The Upright Harbour, District Five: ask Ster about his sea and take his loan slip', 'have:slip_harbour', pin='ster', any=True),
  step('shore', 'The Upright Harbour: walk along the planks to the far shore', 'visit:painted_shore', pin='painted_shore', any=True, done=['say:It is painted on a wall. Somebody has given one of the windows a cat.']),
  step('report', 'Tell Ines: right-click the loudspeaker by the bench at the Office of Returns', 'talk:ines', pin='returns_bench')], reward=['lunar_fragment*2', 'true_weight*1', 'staple_iron*4', 'stone_chit*20', 'xp:260', 'say:Ines has packed two Lunar Fragments, a True Weight and four Staple Iron, to go with the four from the farm. That is one good weapon at the forge in the Workshop. Your Gate Key takes you there.'], then='next_slip')
quest('next_slip', 'The Next Slip', giver='ines', why='A machine in the Registry has begun to print.', steps=[
  step('read', 'Go into the Registry, across the street from Ines, and pick up what the machine has printed', 'have:next_slip', pin='printer', done=['say:One valley, with river. The sketch shows eleven roofs and a washing line.']),
  step('yard', 'The next piece they cut out is your own valley. Go to the Cutting Yard. First forge a Lunaris weapon in the Workshop: what Ines gave you is enough for one', 'visit:cutting_yard', pin='cutting_yard'),
  step('stop', 'Beat the Borrower, the machine in the middle of the yard. Have the plumb with you', 'boss:borrower', pin='cutting_yard', done=['give:book_of_cuts', 'set:borrower=stopped']),
  step('tear', 'South end of the yard: right-click the loose staple and stay on the piece, it flies up. Up there, sneak (Shift) and right-click the posts with the plumb: three stones bring it down', 'signal:pulled_back', pin='loose', done=['say:It is back where it was. One corner is higher. You decide not to mention it.']),
  step('hale', 'Take the slip to Hale, the Registrar. She sits in the Registry, across the street from Ines', 'talk:registrar', pin='registrar')], reward=['staple_iron*8', 'stone_chit*25', 'xp:400'], then='largest')
quest('largest', 'The Largest Piece', giver='registrar', why='District Three. Origin: none recorded. Claim: none possible.', steps=[
  step('go', 'Go to the Unclaimed, District Three', 'visit:unclaimed', pin='unclaimed'),
  step('rafe', 'Talk to Rafe, the only person there', 'talk:rafe', pin='rafe'),
  step('ponies', 'Climb to the third terrace, where the ponies go', 'visit:third_terrace', pin='third_terrace'),
  step('kitchen', 'Look in at the kitchen of the open house up there', 'visit:empty_kitchen', pin='empty_kitchen', done=['say:The table is laid. The oven is cold. The coats are gone from the hooks.']),
  step('stair', 'A small brass stair is the knocker of this house. It has come loose: pick it up beside the door', 'have:stair_knocker', pin='empty_kitchen', part='stair_knocker'),
  step('tell', 'Go back down and tell Rafe', 'talk:rafe', pin='rafe')], reward=['rafe_cup', 'true_weight*1', 'staple_iron*6', 'stone_chit*20', 'xp:320'], then='weighing')
quest('weighing', 'The Weighing Hall', giver='ines', why='Somebody has to decide what happens to the loans. She has locked herself in with the scales.', steps=[
  step('ines', 'Ask Ines for the key to the Weighing Hall: right-click the loudspeaker by the bench', 'fact:hall=open', pin='returns_bench'),
  step('hale', 'Go into the Weighing Hall and beat Hale, the Registrar', 'boss:hale', pin='hall_floor', done=['set:hale=beaten']),
  step('book', 'Read the Weigh Book: walk up to the glass case at the far end of the hall', 'visit:weigh_book', pin='weigh_book', done=['say:Between second and third bell, eight weights, each greater than a world, went through one door.', 'say:Nine lines. Eight are struck through. Beside the ninth, small: still moving.']),
  step('ask_hale', 'Talk to Hale beside the case. She tells you what each decision costs', 'talk:registrar', pin='hale_chair'),
  step('vote', 'Decide what happens to the loans: talk to Hale and choose', 'vote:loans', pin='hale_chair', any=True),
  *[step(f'ask_{who}', f'If you like, ask {name} first', f'talk:{who}', pin=pin, any=True, when={'resolution': 'unknown'}) for who, name, pin in (('ines', 'Ines', 'returns_bench'), ('joss', 'Joss', 'joss'), ('corr', 'Corr', 'corr'), ('ster', 'Ster', 'ster'))]],
  reward=['testimony', 'lunar_fragment*1', 'ines_stamp', 'flag:ability_shift', 'resident:ines', 'xp:900'])

vote('loans', 'What happens to the loans?', fact='resolution',
  keep=choice('Extend the loans', 'The moon stays whole and every sea stays where it is. You sign the next slip yourself.', 'Whoever lives near the next hole. Joss, who gets a new form.'),
  free=choice('Return everything', 'The staples open and the land sinks home over one night. The tides become small.', 'Everybody born up here. They cannot stand down there, and there is little room left.'),
  share=choice('Ask the lenders', 'The moon shrinks to a third. Every loan gets a real signature, for one year. The weight is carried by hand, in shifts.', 'Ster, whose harbour goes home without him. Every district gives up half its streets.'),
  do={'keep': ['popup:EXTENDED', 'sound:sfx.stamp'], 'free': ['popup:RETURNED', 'sound:sfx.stamp'], 'share': ['popup:SIGN HERE', 'sound:sfx.stamp']})

# --- side quests ------------------------------------------------------------------------------------------------------
quest('other_half', 'The Other Half of the Lane', 'world', 'joss', 'Joss would like a light at the end of the lane, in case somebody is walking down it.', steps=[
  step('buy', 'Get two office lamps. Corr at the Lamps sells two for six chits, or craft them from staple iron, glass and glowstone dust', 'have:moon_lamp*2', pin='corr'),
  step('lamps', 'Bring Joss the two lamps', 'bring:moon_lamp*2>joss', pin='joss'), step('edge', 'Walk to the end of the lane, where the two lamp posts stand', 'visit:lane_end', pin='lane_end', done=['set:lane_light=lit', 'popup:CLICK']), step('home', 'Tell Joss that they are lit', 'talk:joss', pin='joss')], reward=['staple_iron*4', 'stilt_cheese*4', 'stone_chit*15', 'xp:160'])
quest('hens_first', 'Hens First', 'world', 'joss', 'Reverend is taller than the barn and has eaten its door.', steps=[
  step('word', 'Beat Reverend, the giant rooster in the hen-yard. Have the plumb with you', 'boss:reverend', pin='hen_yard'), step('hen', 'Something small is hiding behind the hen-house. Pick it up', 'have:hen_crate', pin='hen_house', part='hen_crate'), step('home', 'Tell Joss', 'talk:joss', pin='joss')], reward=['staple_iron*4', 'feather*12', 'stone_chit*20', 'loan_slips*1', 'xp:220'])
quest('this_line', 'Whoever Is on This Line', 'world', 'corr', 'Somebody put a note into a pipe. It is only polite to answer.', steps=[
  step('paper', 'Get a sheet of paper. Corr sells it', 'have:minecraft:paper*1', pin='corr'), step('send', 'Right-click the brass hatch on the big pipe. Your answer goes down it', 'signal:line_answered', pin='tap'), step('tell', 'Tell Corr', 'talk:corr', pin='corr')], reward=['copper_ingot*8', 'staple_iron*2', 'stone_chit*15', 'xp:160'])
quest('boiler_six', 'Boiler Six', 'world', 'corr', 'It tore off its bolts in the spring and floats about being angry.', steps=[
  step('six', 'Beat Boiler Six, the boiler that floats in the boiler hall. Have the plumb with you', 'boss:kettle', pin='boiler_hall'), step('home', 'Tell Corr', 'talk:corr', pin='corr')], reward=['staple_iron*6', 'stone_chit*20', 'xp:220'])
quest('number_please', 'Number, Please', 'world', 'pim', 'The form needs a birthplace, and Pim was born between two places.', steps=[
  step('bell', 'Ask Bell at the weighbridge where Pim was born', 'talk:bell', pin='bell'), step('wick', 'Ask Wick at the Level Cup, the tea house', 'talk:wick', pin='wick', done=['give:pim_form']), step('form', 'Give the form to Ines: right-click the loudspeaker by the bench at the Office of Returns', 'bring:pim_form>ines', pin='returns_bench', done=['popup:STAMP']), step('pim', 'Tell Pim, by the stall on the arrival deck', 'talk:pim', pin='pim')], reward=['tide_kite', 'bag_silk*3', 'stone_chit*15', 'xp:200'])
quest('level_cup', 'Fourteen Ounces', 'world', 'wick', 'The Registrar has not finished a cup of tea in 48 years.', steps=[
  step('pick', 'Pick six heather, the purple flower that grows all around the Unclaimed', 'have:heather*6', pin='unclaimed', any=True), step('buy', 'Get two bottles of stilt milk. Nan at the farm sells it, and stilt cows drop it', 'have:stilt_milk*2', pin='nan', any=True),
  step('heather', 'Bring Wick the six heather', 'bring:heather*6>wick', pin='wick', any=True), step('milk', 'Bring Wick the two bottles of stilt milk', 'bring:stilt_milk*2>wick', pin='wick', any=True), step('home', 'Ask Wick how it went', 'talk:wick', pin='wick')], reward=['level_tea*6', 'staple_iron*3', 'stone_chit*12', 'xp:150'])
quest('they_turn_back', 'They Turn Back', 'discovery', 'rafe', 'Three ponies on three hills would be a line.', steps=[
  step('one', 'Find the pony at the wall, on the lowest terrace', 'visit:pony_one', pin='pony_one', any=True), step('two', 'Find the pony on the stone platform, one terrace up', 'visit:pony_two', pin='pony_two', any=True), step('three', 'Find the pony at the edge of the third terrace', 'visit:pony_three', pin='pony_three', any=True),
  step('stone', 'A milestone stands beside the last pony. It was not there before. Beat it', 'boss:waymark', pin='pony_three'), step('rafe', 'Tell Rafe where the line goes', 'talk:rafe', pin='rafe', done=['set:bearing=known'])], reward=['true_weight*1', 'stone_chit*20', 'xp:260'])
quest('founder_sinking', 'The Founder Is Sinking', 'discovery', 'wick', 'The statue of Surveyor Pask goes down a finger a year. There is something written lower down.', steps=[
  step('hatch', 'Climb down the ladder in the hole behind the big statue and look at his feet', 'visit:pask_foot', pin='pask_foot', done=['say:Cut into the stone, on the left boot: Lender not at home. E. P.']), step('home', 'Tell Wick', 'talk:wick', pin='wick')], reward=['true_weight*1', 'stone_chit*12', 'xp:180'])
quest('the_flag', 'A Flag in the Understaple', 'discovery', None, 'Something red is caught in the girders under the Seam.', steps=[
  step('find', 'Climb down the ladders in the Understaple, a deep shaft, to the red flag at the bottom', 'visit:flag', pin='flag', done=['say:Fourth Expedition. The date is the same as on the very first loan slip.']), step('gap', 'The machine that mends staples thinks you are a gap. Beat it', 'boss:seamwright', pin='flag')], reward=['staple_iron*8', 'true_weight*1', 'xp:260'])
quest('dead_weight', 'Dead Weight', 'class', 'bell', 'The Bailiff tests every new arrival, each in their own way.', steps=[
  step('hang', 'Right-click a creature three times with the plumb: it hangs in the air for three seconds. Kill it before it comes down. Do this with three creatures, hares count as well', 'signal:hung*3', pin='bailiff_ring'), step('bailiff', "Beat the Bailiff in his ring. Have the plumb with you", 'boss:bailiff', pin='bailiff_ring'), step('home', 'Tell Bell', 'talk:bell', pin='bell')], reward=['lunar_fragment*1', 'stone_chit*25', 'xp:320'])
quest('zero', 'A Breeze', 'mastery', 'bell', 'From the weighbridge to the harbour, and never more than one stone.', steps=[
  step('start', '1. Give all three stones to a post with the plumb. Then stand on the pale plate at the weighbridge until it says LEVEL', 'signal:zero_done', pin='pale_start', any=True),
  step('walk', '2. Go to the pale plate on the harbour quay. If you weigh more than one stone on the way, start again at the weighbridge', 'signal:zero_done', pin='pale_end', any=True)], reward=['clerks_cuff', 'staple_iron*4', 'stone_chit*20', 'xp:350'])
quest('regatta', 'The Crate Regatta', 'mastery', 'ster', 'A crate, eight brass rings, ninety seconds.', steps=[
  step('race', 'Right-click a crate at the end of the jetty. It flies where you look: through all eight brass rings in ninety seconds. The sparks in front of you point at the next one', 'signal:regatta', pin='regatta')], reward=['tether', 'bag_silk*3', 'carp_pie*4', 'xp:300'])
quest('old_fathom', 'Four Anchors', 'world', 'ster', 'They hammered four anchors into her back so that the sea would stay.', steps=[
  step('free', 'Go to the end of the quay, where Old Fathom swims. When she hangs still in the air, right-click her with the plumb: one anchor falls out. Do it four times', 'boss:fathom', pin='sea_end', done=['set:fathom=swimming', 'popup:LOOK UP']), step('home', 'Stand with Ster for a moment', 'talk:ster', pin='ster')], reward=['lunar_fragment*1', 'fish_oil*4', 'xp:400'])

collect('loan_slips', 'Loan Slips', [
  'One bench, facing a river.', 'One weathercock. Points at whoever is lying.', 'One village bell. The village still stops at noon.', 'Half a bridge. The better half.', 'One hill, small.', 'One pond, with argument.',
  'Four steps and a landing.', 'One signpost, correct.', 'One smell of bread, corner of a street.', 'One echo.', 'One scarecrow, much loved.', 'One stile. There is now a very confused field.',
  'One shortcut.', 'A row of beans.', 'One wishing well, with wishes.', 'One front step, worn in the middle.', 'One puddle, regular.', 'One goat path, without goat.',
  'One view of the sea, from a kitchen.', 'One tree with a swing. The child was let down first.', 'One millstone.', 'One gap in a hedge.', 'One warm wall for sitting against.', 'One small stair. Origin: none recorded.'],
  'ticket', [PAPER, YELLOW, RED], n=24, reward=['ines_stamp', 'true_weight*3', 'xp:600'], text='Small things that were borrowed and never missed. Ines has a clean form for each.')

# --- afterwards -------------------------------------------------------------------------------------------------------
def look(fog, light, **orb): return skylook(sky(day=False, time=5000, fog=fog, sky=orb.pop('sky', '#0b0d14'), stars=True, light=light, sun=False, fog_near=100, fog_far=460, orb=dict(dict(colors=['#2f74c0', '#4f9a55', '#eef4fa'], size=60, height=29), **orb)))


change({'hall': 'open'}, [swap('district_one', {'hall_shutter': 'air'}), move('registrar', 'point:hale_private')])
change({'hale': 'beaten'}, [move('registrar', 'point:hale_chair')])
change({'false_heaven:crane': 'gone'}, [gone('crane')])
change({'lane_light': 'lit'}, [swap('farm', {'dead_lamp': 'moon_lamp'})])
change({'resolution': 'keep'}, [look('#2a2f45', .62, colors=['#2f74c0', '#8a8f86', '#eef4fa']), swap('district_one', {'gray_wool': 'yellow_wool', 'white_concrete': 'grass_block', 'light_gray_wool': 'hay_block', 'light_gray_carpet': 'poppy'})])
change({'resolution': 'free'}, [look('#0f1420', .4, size=86, height=40, colors=['#2f74c0', '#5fb865', '#ffffff']),
  swap('district_one', {'gray_wool': 'air', 'cut_edge': 'girder', 'grass_block': 'air', 'dirt': 'air', 'birch_leaves': 'air', 'birch_log': 'air', 'birch_planks': 'air', 'birch_stairs': 'air', 'white_concrete': 'girder', 'light_gray_wool': 'moon_lamp', 'light_gray_carpet': 'air', 'hay_block': 'air', 'dirt_path': 'air', 'poppy': 'air', 'short_grass': 'air', 'yellow_stained_glass': 'moon_lamp'}),
  swap('farm', {'grass_block': 'moon_dust', 'wheat': 'air', 'farmland': 'moon_dust', 'short_grass': 'air', 'poppy': 'air', 'hay_block': 'air', 'lit_window': 'light_gray_stained_glass'}), swap('lamps', {'moon_lamp': 'dead_lamp', 'lit_window': 'light_gray_stained_glass'}),
  move('corr', 'point:tower_flat'), move('dot', 'point:tower_flat_bed'), move('joss', 'point:quay_cart'), move('nan', 'point:hale_window'), move('ster', 'point:quay_chair'), stop_spawn('stilt_cow'), stop_spawn('tare')])
change({'resolution': 'share'}, [look('#1c2a38', .56, size=52, height=27, colors=['#3f86d0', '#5fae62', '#fff3d0']), swap('district_one', {'gray_wool': 'lime_wool', 'white_concrete': 'dirt', 'light_gray_wool': 'composter', 'light_gray_carpet': 'dust_potato_plant', 'iron_bars': 'oak_fence'}),
  swap('harbour', {'harbour_glass': 'hall_glass'}), move('ster', 'point:quay_chair'), stop_spawn('cutout')])
