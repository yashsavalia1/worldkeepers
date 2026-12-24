"""Who works here, what they want, and what they ask."""
from wk import *

GREEN, BRASS, ROPE, LABEL = '#3e5a4c', '#b08d4c', '#7a1f2b', '#f4f1e8'
KNOWN, SETTLED = 'known', ['keep', 'free', 'share']
MTR, TWO, CRT, BAY = 'quest:mind_the_rope', 'quest:two_accounts', 'quest:nobody_opened', 'quest:bay_eleven'
at_step = lambda q, s, **more: {q: f'step:{s}', **{k.replace('__', ':'): v for k, v in more.items()}}
bye = opt('Goodbye.')

# --- what the Curator has left ----------------------------------------------------------------------------------------
MEMORY = {
    9: ['Mind the rope. It happens in the winter.', 'If you want to touch something, touch the banister. It likes it.'],
    8: ['Mind the rope. It happens in the winter.', 'There was a street with a pump at the end. Wet something. I had it this morning.'],
    7: ['I have made tea. Do I take milk?', 'The cup seems to think I do.'],
    6: ['You came from the place with the stone in the middle.', 'It has a name. It will be on a label somewhere.'],
    5: ['Somebody used to call me in to supper.', 'He had a ladle. I can see the ladle very well.'],
    4: ['Somebody has been writing on my labels. She can not spell "wich".', 'I have left them. She has taken such trouble.'],
    3: ['That little coat on the last hook is beautifully made.', 'I do hope someone comes back for it.'],
    2: ['It happens in the... One of the cold ones.', 'You will want a scarf.'],
    1: ['There is something one says about the rope.', 'You say it, would you? I will nod.'],
    0: ['Somebody went to a lot of trouble over all this.', 'Do you know, I feel quite well today.'],
}
DOOR = opt('What is behind the clock face, downstairs?', goto='no_door', when={'attendant': 'done'})
def memory():
    for n in range(10):
        yield node(when={'curator_memory': str(n)} if n < 9 else None, text=MEMORY[n],
                   ask=[opt('What are you forgetting?', goto='forgetting'), opt('Who built this place?', goto='founder'), DOOR, bye])


# Bay eleven: one conversation for each pair of Testimonies. A third Testimony changes nothing, the first pair that fits opens.
PAIRS = {
    'oc_bm': (('bone_orchard', 'borrowed_moon'), 'Lay the footprints beside the weighing slip.',
              ['Eight great treads went in, with ordinary shoes all round them.', 'And here are eight weights, each greater than a world. One door. "Signed for by the House of Heaven."'],
              ['The roads went out right after that. One, and one, and one.', 'They walked. They weighed more than worlds. And when they were gone, the roads went out.']),
    'oc_se': (('bone_orchard', 'seventh_expedition'), 'Lay the footprints beside the Log.',
              ['Eight went in. Only the ordinary shoes came back out.', 'Eight lines were shut the same hour, by hand, from one place. And in the margin: "Do not answer if it knocks."'],
              ['Eight walked in. Eight lines stopped.', 'They were not guarding the lines. They were the lines. And they knock.']),
    'bm_se': (('borrowed_moon', 'seventh_expedition'), 'Lay the weighing slip beside the Log.',
              ['Both of them name the hour. Between second and third bell.', 'Eight weights, eight lines, a party in white, a door in Heaven.'],
              ['Same hour, same number. Something that heavy ran each line.', 'One weight is down as "still moving". And Line Nine still runs. One of them was not there.']),
}
def pairs():
    for key, ((a, b), ask, one, _) in PAIRS.items():
        yield node(when={BAY: 'step:testimonies', f'{a}:resolution': KNOWN, f'{b}:resolution': KNOWN}, text=['You have two of them. Two is enough.', 'Put them here, by the crate. Not on the label.'], ask=[opt(ask, goto=key), opt('In a moment.')])
    yield node(when={BAY: 'step:testimonies'}, text=['You have two of them. Two is enough.', 'Put them here, by the crate.'], ask=[opt('Lay them side by side.', goto='any_pair')])
def pair_nodes():
    for key, (_, _, one, two) in PAIRS.items():
        yield node(key, text=one, ask=[opt('And then?', goto=key + '2')])
        yield node(key + '2', text=two, ask=[opt('What weighs more than a world?', goto='gods')])
    yield node('any_pair', text=['Eight of something went through one door.', 'And everything they had been holding up came down.'], ask=[opt('Eight of what?', goto='gods')])


AFTER = {'keep': (['It happens on the fourth of February, at ten past three. The snow has been blue for a week.', 'I remember all of it. I remember it every day, at a quarter to.', 'Was there something?'], 'Does it hurt?', ['No.', 'It is only that nobody else was there.']),
         'free': (['Hm? No, no. I was resting my eyes.', 'Do you know, nobody has fallen off anything all afternoon. Or they have, and I have not been told.', 'It is wonderful. It is awful. Sit down.'], 'You are not worried?', ['Dreadfully.', 'So is everybody. It seems to be how it is done.']),
         'share': (['Mind the... Posy is saying it now. She says it louder than I did.', 'There is mud on the parquet and somebody has labelled the soup.', 'I have not been so annoyed in years. It is lovely.'], 'What about the names?', ['The rule about names is gone. They call each other all sorts of things.', 'I said mine out loud, in the cupboard. It still fits, nearly.'])}

npc('curator', 'The Curator', 'Runs the museum', look=person('#e2bd9a', '#c9c2b6', GREEN, '#4a4038', style='dress', hair_style='bun', age='old', face='old'), voice=.95,
    idle=['Mind the rope.', 'That one is straight. I only like to check.', 'We close in a quarter of an hour.', 'Visitors: one. That is one more than usual.'],
    talk=[
        node(when={'quest:empty_throne:sign_foresight': 'step:sign'}, text=['A page with room for names. I have only ever filled in the other column.', 'Hold it still. My hand is not what it will be.'], ask=[bye]),
        node(when=at_step(MTR, 'coat'), text=['Coats first. She gets anxious.', 'The young woman behind the counter. She will know yours.']),
        node(when=at_step(MTR, 'ropes'), text=['However did you get in here?', 'It wants both bells. It has always wanted both bells.']),
        node(when=at_step(MTR, 'curator'), text=['Mind the rope. It happens in the winter.', 'You have the look of somebody who has brought back a peg.'], ask=[opt('What is this place?', goto='place'), opt('What happens in the winter?', goto='winter')]),
        node(when={MTR: ['step:ferry_in', 'step:ferry']}, text=['The Ferry is on the south lawn. On its side.', 'You may change one thing. One. Go in through the turnstile and look for the brass numbers.'], ask=[opt('And if I pick the wrong one?', goto='wrong'), bye]),
        node(when=at_step(MTR, 'nine'), text=['It worked, then. I can tell. I have just walked into this room and I do not know why.', 'Go and see how Visitor Nine is taking it. She sits by the boat.']),
        node(when=at_step(MTR, 'last'), text=['The north end. Straight across the hall.', 'I will wait here, if it is all the same to you.']),
        node(when=at_step(MTR, 'told'), text=['You have seen it.', 'White to the edge. And one doorway.'], ask=[opt('That was my door.', goto='your_door'), opt('Can I change one thing in there?', goto='too_large')]),
        node(when=at_step(MTR, 'wing'), text=['North-east, across the snow. The Closed Wing.', 'He wants item three put back. He is not a bad man. He has only ever had things to look after.']),
        node(when=at_step(MTR, 'bay_ten'), text=['He has hung up his cap. Good. He was so tired.', 'Now. Bay ten. The workbench. Look at what is missing from it.']),
        node(when=at_step(MTR, 'door'), text=['The door is on the north-west lawn, where the fog begins.', 'It lacks one panel. It likes people who have finished something.']),
        node(when=at_step(TWO, 'curator'), text=['You have been in two of them. Your shoes say so.', 'And you brought their Accounts. Two old books that have never met.'], ask=[opt('What do I do with them?', goto='accounts')]),
        node(when=at_step(TWO, 'table'), text=['Take both Accounts to the workshop. There is a long table there, for drawing on.', 'What one sent, the other got. I should like to be there when you see it.']),
        node(when=at_step(CRT, 'porter'), text=['The porter is upset with me. I signed for something.', 'It is my signature. I do not remember the pen.']),
        node(when=at_step(CRT, 'curator'), text=['You are covered in plaster.', 'She is all right? The child?'], ask=[opt('A broken wrist. She is at the inn.', goto='wrist')]),
        node(when=at_step(CRT, 'vote'), text=['It was my warning to give, and I had put it down somewhere.', 'I can not do the small ones alone any more. Somebody has to say how it goes on.'],
             ask=[opt('Let us decide it.', do=['vote:watch']), opt('What does the Cataloguer say?', goto='opinion_keep'), opt('What does the porter say?', goto='opinion_share'), opt('What do you want?', goto='opinion_free')]),
        *pairs(),
        node(when=at_step(BAY, 'lid'), text=['Take the lid off. There is a light in there that wants out.', 'I will be behind you. A little way behind you.']),
        node(when=at_step(BAY, 'name'), text=['A garden. And an apple with a bite in it.', 'Look. The bite is filling in again.'], ask=[opt('Where is that?', goto='heaven')]),
        node(when={'quest:whose_coat': 'step:ask'}, text=['That one is not for visitors.', 'It is a child\'s. Somebody has put the button back on. In orange thread.', 'I had thread like that.'], ask=[opt('Is it yours?', goto='coat')]),
        node(when={'quest:nothing_happened': 'step:curator'}, text=['Look. It is only a square. There is a man carrying a ladder, very badly.', 'I have no label for this at all.'], ask=[opt('It does not need one.'), bye]),
        node(when={'empty_throne:ending': KNOWN}, text=['Nothing happened here.', 'I keep coming to this window. There is a girl out there writing on a button.', 'I do not know why it should make me so happy.'], ask=[opt('What is behind bay two?', goto='futures'), bye]),
        *[node(when={'resolution': k}, text=t, ask=[opt(q, goto='after_' + k), DOOR, bye]) for k, (t, q, _) in AFTER.items()],
        *memory(),
        # named
        node('no_door', text=['There is no door there. If there were, it would be in the catalogue.', 'And then where would we be. What goes into the catalogue happens.'], ask=[opt('So you leave it out.', goto='no_door2'), bye]),
        node('no_door2', text=['I leave nothing out. There is nothing there.', 'If you should happen to go through it, wear something warm.'], ask=[bye]),
        node('place', text=['A museum. Of things that have not happened yet.', 'We are open one day ahead. That is why nobody at home remembers us. They mean to, tomorrow.'], ask=[opt('Can they be stopped?', goto='stopped'), opt('What happens in the winter?', goto='winter')]),
        node('winter', text=['The last exhibit. It came one evening and it has not left. I came the same day.', 'You may look at it. But do the Ferry first. One should start with something one can lift.'], ask=[opt('The Ferry?', goto='stopped')]),
        node('stopped', text=['The small ones, yes. From inside. You get one change.', 'South lawn. A man called Lew goes into the water at Reed Crossing on Thursday, and I am rather tired of it.'], ask=[opt('I will see to it.', do=['signal:met_curator', 'xp:40'])]),
        node('wrong', text=['Then it goes wrong in a different way, and you come out, and you go in again.', 'It has not happened yet. That is the whole advantage.'], ask=[bye]),
        node('your_door', text=['It moves. For the last one who came it was a yellow door.', 'Whoever has finished something of their own is still there at the end. I have never found out why.'], ask=[opt('How do we stop it?', goto='too_large')]),
        node('too_large', text=['Too large from in here. You would have to go there. To a good many theres.', 'The way out is bay ten, and he keeps that shut until item three is back where it was.'], ask=[opt('Who does?', goto='attendant')]),
        node('attendant', text=['The Attendant. You moved item three, you see. Item three was finished.', 'He is in the Closed Wing, north-east, over the snow. Take your copy. You will want to be in two places.'], ask=[opt('I will talk to him.', do=['signal:last_told', 'xp:40'])]),
        node('accounts', text=['There is a drawing table in the workshop, long enough for both.', 'Lay them side by side. Read across, not down. Then come and tell me, or do not. I may have forgotten that I asked.'], ask=[opt('I will take them there.', do=['signal:accounts_seen'])]),
        node('wrist', text=['Yes. It aches when it is going to rain.', 'Mine, I mean. An old break. The left. I do not recall where I got it.'], ask=[opt('You are rubbing it now.', goto='wrist2')]),
        node('wrist2', text=['Am I?', 'That crate had been in my hall since Tuesday. I signed for it. I ought to have opened it.', 'I used to know them all by the knock.'], ask=[opt('You can not do this alone.', do=['signal:wrist_seen'])]),
        node('opinion_keep', text=['She has a pin for it. A long brass one. One pins a memory like a label and it does not come off.', 'I would do my job very well. I would know every day what I came from.'], ask=[opt('Let us decide it.', do=['vote:watch'])]),
        node('opinion_share', text=['He wants to open the doors. Ten people from your town, in turns, reading labels. In boots.', 'They would read their own, sooner or later. People always find the drawer with their name on it.'], ask=[opt('Let us decide it.', do=['vote:watch'])]),
        node('opinion_free', text=['I want to sleep in a chair.', 'Close the Small Room, and let people fall off their ladders the way people do. But you must not ask me. I am not neutral.'], ask=[opt('Let us decide it.', do=['vote:watch'])]),
        *pair_nodes(),
        node('gods', text=['There used to be a word for that.', '...', 'Gods.'], ask=[opt('Somebody locked up gods?', goto='gods2')]),
        node('gods2', text=['People did. In white coats. It does not say why, and it does not say sorry.', 'Take the lid off that crate. I believe it is the same light.'], ask=[opt('Open it.', do=['signal:testimonies_read', 'xp:120'])]),
        node('heaven', text=['The label is turned to the wall. It says "The False Heaven". It is only a place. It has a gate.', 'There is a white stair in the workshop that nobody drew. It will have somewhere to go now.'], ask=[opt('Then that is where I am going.', do=['signal:heaven_named', 'xp:120'])]),
        node('coat', text=['It would not go past my elbow.', 'Would you hang it up again? On the end hook. She will want it when it turns cold.'], ask=[bye]),
        node('forgetting', text=['Whatever leads up to the last exhibit. You take a brick out down there, and up here a street goes.', 'Do not stop on my account. That is an order from the management.'], ask=[bye]),
        node('founder', text=['We say "the founder". There is a frame for the portrait. It is empty.', 'The card says "Would not sit still."'], ask=[opt('Is it always a quarter to closing?', goto='closing'), bye]),
        node('closing', text=['Always. It keeps people moving.', 'I tried ten past two once. They sat down.'], ask=[bye]),
        node('futures', text=['Three doors. Things that would have come of it, if somebody had chosen a little differently. They change nothing out here.', 'People come out with jars. Hours nobody spent. Your smith will know what they are good for.'], ask=[bye]),
        *[node('after_' + k, text=a, ask=[bye]) for k, (_, _, a) in AFTER.items()],
    ])

LOST = opt('I have lost my Day Ticket.', do=['give:day_ticket'])
# --- the others -------------------------------------------------------------------------------------------------------
npc('cloakroom', 'The Cloakroom', 'Coats, umbrellas, one shield', look=person('#c98f68', '#2e1e16', ROPE, '#3a3a40', style='uniform', hair_style='long'), voice=1.15,
    idle=['Brown, two pockets, one sad. That\'s you.', 'Nobody has ever collected the green one.', 'I do coats. I don\'t do faces.', 'No, the small one isn\'t for visitors.'],
    shop=[('afterbrass*3', 'rope_barrier*6'), ('ticket_stub*4', 'punched_ticket*1'), ('red_cord*4', 'velvet_drape*8'), ('afterbrass*10', 'visitors_pin*1'), ('stopped_minute*1', 'cloakroom_stub*1')],
    talk=[
        node(when=at_step(MTR, 'coat'), text=['Brown, two pockets, one sad. That\'s you.', 'I\'ll take the coat you had on yesterday. You won\'t miss it till tomorrow.'], ask=[opt('What do I get for it?', goto='ticket')]),
        node(when={'flag:ability_again': False}, text=['You haven\'t got a ticket. How have you not got a ticket?', 'Here. Right-click with it, and a copy of you does your last ten seconds again. Sneak and right-click, and it brings you to me.'], ask=[opt('Thank you.', do=['give:day_ticket', 'flag:ability_again', 'signal:ticket'])]),
        node(when=at_step(MTR, 'ropes'), text=['Two bells, both at once. It\'s the fire regulations.', 'Right-click rope one. Run to rope two and right-click it with the ticket.', 'Your copy comes. When it rings rope one, right-click rope two again.'], ask=[LOST, bye]),
        node(when={'quest:whose_coat': 'step:back', 'item:small_button': 1}, text=['Let me see that. Orange, four holes, chewed.', 'It fits. It\'s hers. That coat came in with the Curator, over her arm. It\'d fit a nine-year-old.'], ask=[opt('Whose is it?', goto='whose')]),
        node(when={'quest:whose_coat': 'new'}, text=['Every coat here gets collected. I\'ve worked it out. Even if it takes a while.', 'Except the little one on the end hook. No ticket. One button gone.'], ask=[opt('I\'ll look for the button.', do=['start:whose_coat']), opt('Do you work here alone?', goto='alone'), bye]),
        node(when={'resolution': 'free'}, text=['Thirty-one coats today. People stay longer when nobody tells them what\'s coming.', 'Marta from the smithy left hers. She couldn\'t do the buttons. It\'s her hand.'], ask=[bye]),
        node(when={'resolution': 'share'}, text=['Ten people, ten pairs of boots, and not one of them hangs anything up straight.', 'I know their names. All ten. It\'s dreadful, I keep using them.'], ask=[bye]),
        node(when={'resolution': 'keep'}, text=['She said "good morning" to me. She said the date as well. And the weather for all of February.', 'I liked it better when she lost her pencil.'], ask=[bye]),
        node(text=['Anything to hand in?', 'If it\'s the shield, use the big hook.'], ask=[opt('Show me what was never collected.', do=['shop']), LOST, opt('Do you work here alone?', goto='alone'), bye]),
        node('ticket', text=['A day ticket. Right-click with it, and a grey copy of you does your last ten seconds again. It pulls what you pulled and stands where you stood.', 'Sneak and right-click, and it brings you here to me, from anywhere. Do it again in here and you\'re back where you were.'], ask=[opt('What do I need a copy for?', goto='what_for')]),
        node('what_for', text=['The hall door. It wants two bells at once and there\'s only one of you.', 'Ring rope one. Run to rope two and right-click it with the ticket: that sends your copy off.', 'When your copy rings rope one, right-click rope two again. That\'s both.'], ask=[opt('Right.', do=['give:day_ticket', 'flag:ability_again', 'signal:ticket', 'signal:coat', 'popup:AGAIN!'])]),
        node('alone', text=['There\'s the porter, down in the yards. He listens to boxes.', 'A warning nobody hears is just a story. That\'s what he says. I say it as well, but quieter.'], ask=[bye]),
        node('whose', text=['I asked her. She said, "That one isn\'t for visitors."', 'Then she held the sleeve for a bit. You ask her.'], ask=[opt('I will.', do=['signal:coat_button', 'take:small_button'])]),
    ])

npc('cataloguer', 'The Cataloguer', 'Keeps the record complete', look=person('#d9b08c', '#5a5148', '#6b6258', '#2f2f36', style='coat', hair_style='short', hat=('goggles', '#bfd6d9')), voice=.85,
    idle=['Visitors to date: one.', 'You moved item three. Item three was finished.', 'If it is not written down it did not not happen.', 'Please do not lean on Thursday.', 'I have opened a column for rings. It used to be the column for sighs.'],
    talk=[
        node(when={'quest:visitors_none': 'step:hand_in', 'item:entry_1': 1, 'item:entry_6': 1}, text=['Six entries. Six dates. Six times the word "none".', 'They were on show for years, each of them, before they happened. The lamp was on. The door was open.'], ask=[opt('Look at the dates.', goto='dates')]),
        node(when={'quest:visitors_none': 'new'}, text=['Visitors to date: one. I had to look up the plural.', 'Six pages are gone from the old catalogue. Somebody left them lying where the things ended up.'], ask=[opt('I will find them.', do=['start:visitors_none']), opt('What is wrong with changing things?', goto='changing'), bye]),
        node(when={'resolution': 'keep'}, text=['She does not forget any more. It is all legible.', 'I had not thought she would stop humming.'], ask=[bye]),
        node(when={'resolution': 'free'}, text=['They have bricked up the Small Room. I hear things happen in the town now and I have no number for them.', 'A man fell in a trough. Laughing. Where do I put that?'], ask=[bye]),
        node(when={'resolution': 'share'}, text=['Visitors to date: I have stopped. There is soup on the ledger.', 'Mrs Dunn has corrected my spelling. She was right. I have gone to stand outside.'], ask=[bye]),
        node(text=['You will have been told that they can be prevented.', 'Then the exhibit goes. And the people in it, who has a record of them then?'], ask=[opt('They would be alive.', goto='changing'), bye]),
        node('changing', text=['Yes. So everybody says.', 'I have catalogued a woman for eleven years. She drops a tray, on a Monday. If you catch the tray I shall never see her again.'], ask=[bye]),
        node('dates', text=['Three hundred. Two hundred and fifty. Two hundred. One hundred and forty. Ninety. Forty-five.', 'Each time somebody went out to mend something. And each time something broke, a long way off.', 'I never put them side by side. One does not. They are different drawers.'], ask=[opt('Somebody should have.', do=['signal:six_dates', *[f'take:entry_{i}' for i in range(1, 7)]])]),
    ])

npc('conservator', 'The Conservator', 'Mends what has been survived', look=person('#a8714a', '#1f1a17', '#7d8f86', '#4a4038', style='apron', hair_style='bun'), voice=1.05,
    idle=['It was perfect. Then somebody survived it.', 'Fff. Fff. Dust.', 'Don\'t touch. All right, touch. Gently.', 'Forty plinths. I ordered forty. She laughed.'],
    talk=[
        node(when={'quest:one_change': 'new'}, text=['Every one you put right leaves me an empty stand. I love an empty stand.', 'There are three more small ones out here. An oven, a pond, some bees.'], ask=[opt('One change in each?', do=['start:one_change']), opt('Do you mind the empty stands?', goto='mind'), bye]),
        node(when={'quest:one_change': 'active'}, text=['Oven, pond, bees. Each has one good number, one odd one and one worse.', 'If it goes worse, go in again. It keeps.'], ask=[bye]),
        node(when={'quest:against_yourself': 'step:first'}, text=['Stand on the grass. Breathe. Do whatever you usually do.', 'There. That was you, ten seconds ago. It\'s coming back.'], ask=[opt('Send it.', do=['spawn:yourself']), opt('Not yet.')]),
        node(when={'quest:against_yourself': 'step:second'}, text=['You won. Of course you did, you knew what it was going to do.', 'Now thirty seconds. It\'s had time to think.'], ask=[opt('Send it.', do=['spawn:yourself_older']), opt('Not yet.')]),
        node(when={'quest:against_yourself': 'new'}, text=['I can stand a figure up so it looks right from the front. You I\'d have to do from memory.', 'Want to see what you look like in a fight? From the other side?'], ask=[opt('Show me.', do=['start:against_yourself']), bye]),
        node(text=['Your Thursday is on the third plinth. A ferry rope, whole. It doesn\'t do anything.', 'That\'s what\'s good about it.'], ask=[opt('Do you mind the empty stands?', goto='mind'), bye]),
        node('mind', text=['He does, in there. He thinks a stand wants something on it.', 'I\'d like to mend one thing for good and never see it again.'], ask=[bye]),
    ])

npc('night_porter', 'The Night Porter', 'Deliveries', look=person('#8a5a3c', '#e4ded2', '#4a5a6a', '#2c3440', style='uniform', hair_style='beard', hat=('cap', '#2c3440')), voice=.7,
    idle=['This one was ticking. Now it\'s listening.', 'Knock. Wait. Always wait.', 'Don\'t stand on that. It\'s next March.', 'Fewer deliveries. That\'s all I ask.'],
    talk=[
        node(when={'quest:empty_throne:sign_foresight': 'step:keep'}, text=['Mind her desk? For a whole evening?', 'All right. If anybody asks what happens next, I\'ll say I only do deliveries.'], ask=[bye]),
        node(when=at_step(CRT, 'porter'), text=['She signed for it on Tuesday. She came down this morning and asked me whose it was.', 'It says "Firstmark, schoolroom, roof". And it isn\'t knocking. It\'s coughing.'], ask=[opt('Open it.', goto='coughing')]),
        node(when={CRT: ['step:dig_in', 'step:dig']}, text=['Through the turnstile, by the big doors. Dig. It\'s today\'s, not tomorrow\'s, so there\'s no numbers in there.']),
        node(when={'quest:wind_it': 'step:back'}, text=['What time is it?', 'A quarter to. Oh, that\'s good. That\'s very good. I\'d got used to it.'], ask=[bye]),
        node(when={'quest:crate_ninety': 'step:back'}, text=['And what was in it?', 'A receipt. For itself. I\'ll sign it, then. Somebody has to.'], ask=[bye]),
        node(when={'quest:wind_it': 'new'}, text=['There\'s a clock down in the back of the store. Big. It keeps getting later.', 'It\'s been a quarter to since I started, and now it\'s begun to go past.'], ask=[opt('I will stop it.', do=['start:wind_it']), opt('What is in all these?', goto='crates'), bye]),
        node(when={'quest:crate_ninety': 'new', 'quest:wind_it': 'done'}, text=['Delivery ninety. I put it out in the fog and I went home early.', 'It followed the cart.'], ask=[opt('Where in the fog?', do=['start:crate_ninety']), bye]),
        node(when={'resolution': 'share'}, text=['There\'s a queue at my door. People coming to ask if it\'s theirs.', 'I say, listen first. Then knock. They\'re getting good at it.'], ask=[bye]),
        node(when={'resolution': 'keep'}, text=['She knows every crate before I\'ve got it off the cart.', 'I still knock. For manners.'], ask=[bye]),
        node(when={'resolution': 'free'}, text=['No small ones any more. Only the great big ones, and those I can\'t lift.', 'I heard about Marta\'s hand from a man selling pies. That\'s how you hear things now.'], ask=[bye]),
        node(text=['Evening. Is it evening? It\'s a quarter to.', 'If one of them knocks, knock back. If it asks who\'s there, come and get me.'], ask=[opt('What is in all these?', goto='crates'), bye]),
        node('crates', text=['Things nobody\'s decided yet. They\'re light until somebody makes up their mind.', 'A warning nobody hears is only a story. I\'ve got nine hundred stories in here.'], ask=[bye]),
        node('coughing', text=['I had my hand on the lid and I thought, that\'s not a thing that\'s going to happen. That\'s a thing that has.', 'There\'s a child in there. In you go. I\'ll hold the lamp.'], ask=[opt('Hold it high.', do=['signal:porter_told'])]),
    ])

npc('visitor_nine', 'Visitor Nine', 'Buys a return ticket every day', look=person('#dcb592', '#d8d4cc', '#5d7a86', '#3d4d57', style='dress', hair_style='long', age='old', hat=('brim', '#5d7a86')), voice=.9,
    idle=['I like to be here when it goes down. He was always so punctual.', 'Penny over, penny back.', 'You can sit. He won\'t mind.'],
    talk=[
        node(when=at_step(MTR, 'nine'), text=['Excuse me, dear. What is the fare to Firstmark?', 'I seem to have been sitting here. I can\'t think why. It is only a boat.'], ask=[opt('You were waiting for somebody.', goto='waiting'), opt('A penny over.', goto='penny')]),
        node(text=['I like to be here when it goes down. He was always so punctual.', 'Ten to four. The rope goes first, then Lew. Then it is quiet, and I eat my sandwich.'], ask=[opt('Who was Lew?', goto='lew'), bye]),
        node('lew', text=['He worked the rope and I took the pennies. Forty-one years I\'ve been coming.', 'You\'ll go in and try, I expect. They do let you try. Mind the pedlar, he talks.'], ask=[bye]),
        node('waiting', text=['Was I? No. I had better be getting home, he will want his tea.', 'He\'s never once been late, you know.'], ask=[opt('Go home, then.', do=['signal:nine_left', 'say:The Curator, from the porch: "It takes them like that."'])]),
        node('penny', text=['And penny back. I never sold a single one-way in my life.', 'He will be wondering where I have got to.'], ask=[opt('Go home, then.', do=['signal:nine_left', 'say:The Curator, from the porch: "It takes them like that."'])]),
    ])

npc('crane', 'Auditor Crane', 'Buys a day ticket. Keeps his coat on', look=person('#d8c4b2', '#8c8880', '#f0eee8', '#cfcbc2', style='coat', hair_style='short'), voice=.8,
    idle=['I am told it is very beautiful.', 'Do not let me keep you.', 'I have looked for my own label. There is none.'],
    talk=[
        node(when={'false_heaven:gate': 'open'}, text=['So the lid is off.', 'I have stood in front of that box a great many times. I never once asked them to open it.'], ask=[opt('Will you stop me?', goto='stop_me'), bye]),
        node(when={'workshop:gate': 'open'}, text=['You found the door on the lawn. I had hoped it would go on lacking a panel.', 'My office would prefer the roads closed. I am obliged to say so. I have now said so.'], ask=[opt('What is in the crate?', goto='crate'), opt('You have dust on your shoulder.', goto='dust'), bye]),
        node(text=['Good afternoon. Crane. I look after closed roads, for my employers.', 'Do not mind me. I only come for the one exhibit.'], ask=[opt('What is in the crate?', goto='crate'), opt('You have dust on your shoulder.', goto='dust'), bye]),
        node('crate', text=['The label is turned to the wall. I did not turn it.', 'I am told it is very beautiful.'], ask=[bye]),
        node('dust', text=['So I have.', 'It does not come off, you know. I brush it for the sake of the people I talk to.'], ask=[bye]),
        node('stop_me', text=['I shall ask you to. Nicely, and at the gate, as I must.', 'Between ourselves, I looked in the Small Room for my own label. There is nothing under C.'], ask=[bye]),
    ])

npc('attendant_off', 'The Night Guard', 'Used to be the Attendant', look=person('#b08d4c', '#b08d4c', GREEN, '#2b2a2e', style='uniform', hair_style='bald', face='none'), voice=.6, size=1.35,
    idle=['Good evening.', 'You may touch that one.', 'I have counted. Nothing is missing. It is only elsewhere.'],
    talk=[
        node(when={'worldkeepers:resolved_act1': ['2', '3']}, text=['The founder knew every door by heart.', 'Never once got my name right.'], ask=[opt('May I stay after closing?', goto='stay'), opt('What is your name?', goto='name'), bye]),
        node(text=['Item three is a rope now. I have put it on a stand. It is a very good rope.', 'If you would like to do that again, ring the stone in the Closed Wing. After hours.'], ask=[opt('May I stay after closing?', goto='stay'), opt('What is your name?', goto='name'), bye]),
        node('stay', text=['You may. Four minutes. Do not feed anything.', 'He swims, below they walk, and under the clock floor there is a door that is only a clock by day. I lock nothing any more.'], ask=[opt('Put out the lamps.', do=['signal:stay']), bye]),
        node('name', text=['Staff give no names. You might meet one of us in the street.', 'It was Percival. I believe it still is.'], ask=[bye]),
    ])

npc('nettie_hurt', 'Nettie Odel', 'Nine. Under a beam', look=person('#e2bd9a', '#8a5a34', '#c98a3a', '#5a4a3a', style='coat', hair_style='long', age='child', face='sleepy'), voice=1.5,
    idle=['I was under the big desk. I\'m clever.', 'It doesn\'t hurt. It does a bit.', 'Is my box all right?'],
    talk=[
        node(when=at_step(CRT, 'nettie'), text=['I went back for my box. It had the good buttons in.', 'My hand\'s gone on the wrong way.'], ask=[opt('Hold on to me with the other one.', do=['signal:nettie_carried', 'popup:UP YOU COME', 'xp:60'])]),
        node(when=at_step(CRT, 'bram'), text=['I can walk. I just want to be carried.', 'Don\'t tell Dad about the ladder in the stable. That\'s another thing.']),
        node(text=['The beam\'s on the desk and I\'m under the desk.', 'There\'s two brass mats. Miss says if you stand on both at once the hoist goes. Miss got out.'], ask=[opt('Stay still.')]),
    ])
npc('bram_here', 'Bram Odel', 'Innkeeper. Came running', look=person('#d9a582', '#6b4226', '#a33f2c', '#4a3a2c', style='apron', hair_style='beard'), voice=.75,
    idle=['Nettie? Nettie!', 'I was doing the soup.', 'I\'ve still got the ladle.'],
    talk=[
        node(when=at_step(CRT, 'bram'), text=['Give her here. Give her here. Mind her arm.', 'I\'ve got a ladle in my hand. Why have I got a ladle in my hand?'], ask=[opt('It is only the wrist.', goto='only')]),
        node(text=['She\'s in there. I can hear her coughing.', 'You\'ve got the ticket, you can be two people. Go on. Please.'], ask=[opt('I am going.')]),
        node('only', text=['The left. She writes with the right. Good. That\'s good.', 'There\'s soup. There\'s always soup. Come by. I\'m going to go and sit down on the floor now.'], ask=[opt('Take her home.', do=['signal:bram_has_her', 'xp:80'])]),
    ])

npc('tea_lady', 'Winnie Tupper', 'Tea kiosk', look=person('#c78a64', '#b5653a', '#b79ac8', '#5f7d55', style='apron', hair_style='bun', hat=('straw', '#d9b963')), voice=1.25,
    idle=['Tea? You had one tomorrow and you liked it.', 'Nobody comes, so I have it all baked by nine.', 'Scones are yesterday\'s. That\'s the point of them.', 'Somebody drank a thing off Quickly\'s cart and stood next to themselves for a while. I gave them both tea.'],
    shop=[('ticket_stub*1', 'thyme_tea*1'), ('emerald*1', 'yesterdays_scone*3'), ('red_quill*2', 'wednesday_soup*1'), ('late_thyme*6', 'winter_pear*4'), ('afterbrass*2', 'yesterdays_scone*4'), ('paper_dust*5', 'afterbrass*1')],
    talk=[
        node(when={'quest:keep_the_lamp': 'step:tea'}, text=['It\'s stopped looking. I had the curtains open all morning.', 'Did he see his ship, in the end? No. Well. Sit down, it\'s on the house.'], ask=[opt('Thank you, Winnie.'), opt('What do you sell?', do=['shop'])]),
        node(when={'quest:keep_the_lamp': 'new'}, text=['Tea? You had one tomorrow and you liked it.', 'My window\'s to the west, and there\'s a lamp over there that never stops looking at me.'], ask=[opt('I will have a word with it.', do=['start:keep_the_lamp']), opt('What do you sell?', do=['shop']), bye]),
        node(when={'resolution': 'share'}, text=['I\'ve run out of cups. I have never in my life run out of cups.', 'A man called Bram came and read a label and then he washed up for an hour. I didn\'t ask.'], ask=[opt('What do you sell?', do=['shop']), bye]),
        node(text=['Sit anywhere. The picnics are booked, but only for next year.', 'I\'m not staff, so I\'ve got a name. It\'s Winnie. Don\'t tell them.'], ask=[opt('What do you sell?', do=['shop']), bye]),
    ])

npc('lew', 'Lew Garrick', 'Works the rope at Reed Crossing', look=person('#b97a52', '#4a3020', '#5d7a86', '#3a3a30', style='rags', hair_style='beard', hat=('cap', '#3d4d57')), voice=.85, idle=['Penny over, penny back.', 'River\'s up. She\'s all right. She\'s had worse.', 'Ten to four. We\'ll be over by four.'],
    talk=[node(text=['Sit in the middle, sir, madam. Pedlar, that trunk wants to be nearer the... never mind.', 'Rope\'s a bit old. Dot says get a new one. I\'ll get a new one Friday.'], ask=[opt('What day is it?', goto='day'), bye]), node('day', text=['Thursday.'], ask=[bye])])
npc('baker', 'Mrs Pound', 'Bakes. Is about to', look=person('#e6c0a0', '#8a4a2a', '#d9cfc0', '#6a4a3a', style='apron', hair_style='bun'), voice=1.1, idle=['It only smokes when it\'s cold.', 'Eleven seconds and I\'ll turn round.', 'Something\'s catching. Not mine.'])
npc('skater', 'Alfie Pound', 'Eight. On ice', look=person('#e6c0a0', '#8a4a2a', '#3f68b0', '#3a3a48', style='coat', hair_style='short', age='child', hat=('bandana', '#c8443c')), voice=1.6, idle=['It went creak. Listen. It does it again if you jump.', 'I\'m not even near the middle.', 'Mum said only the edge. This is an edge.'])
npc('beekeeper', 'Cyril Moss', 'Keeps bees, for now', look=person('#d8a882', '#a8a49a', '#e8e0cc', '#8a7a5a', style='robe', hair_style='bald', hat=('straw', '#e8d9a0')), voice=.9, idle=['Five are missing. If you have a jar with opinions in it, they were mine.', 'They\'re very calm today.', 'That\'s not the calm hum. That\'s the other one.', 'I might just run a little way.'])
npc('small_jot', 'Jot', 'May not come in with chalk', look=[P('body', (0, 3, 0), [B((-4, 0, -4), (8, 9, 8), '#f4f1e8', 'chalk'), B((-2.4, 4.5, -4.3), (1.6, 2.2, .5), '#2b2a2e'), B((.8, 4.5, -4.3), (1.6, 2.2, .5), '#2b2a2e')], role='bob'), P('leg_l', (2, 3, 0), [B((-1, -3, -1), (2, 3, 2), '#6f93c4', 'chalk')], role='leg'), P('leg_r', (-2, 3, 0), [B((-1, -3, -1), (2, 3, 2), '#6f93c4', 'chalk')], role='leg')], voice=1.9,
    idle=['(It has drawn the doormat. The drawing is better.)', '(It holds up a picture of you. You are finished, in the picture.)', '(It points at the sign about chalk. It has crossed out one word.)'])

FACELESS = lambda top, hair, **k: person('#e4d8c8', hair, top, '#5a5048', face='none', **k)
npc('figure_inn', 'Somebody', 'Standing still', look=FACELESS('#a33f2c', '#6b4226', style='apron', hair_style='beard'), voice=.8, idle=['...'])
npc('figure_smith', 'Somebody', 'Standing still', look=FACELESS('#4a4a50', '#8a5a34', style='apron', hair_style='bun'), voice=.9, idle=['...'])
npc('figure_child', 'Somebody', 'Standing still', look=FACELESS('#c98a3a', '#8a5a34', style='coat', hair_style='long', age='child'), voice=1.4, idle=['...'])
npc('moving_inn', 'Bram Odel', 'As he will be', look=person('#d9a582', '#6b4226', '#a33f2c', '#4a3a2c', style='apron', hair_style='beard'), voice=.75, idle=['Lovely evening. Lovely evening. Lovely evening.', 'Soup\'s on. It\'s a quarter to.', 'You\'re the one with the door.'])
npc('moving_child', 'Nettie Odel', 'As she will be', look=person('#e2bd9a', '#8a5a34', '#c98a3a', '#5a4a3a', style='coat', hair_style='long', age='child'), voice=1.5, idle=['Why is it always a quarter to?', 'It goes white in a minute. You get used to it.', 'Button. Dont know wich coat.'])
npc('reader_posy', 'Posy Dunn', 'Reads labels, Mondays', look=person('#8f5a3a', '#1f1612', '#d08a3a', '#4a5a3a', style='dress', hair_style='bun'), voice=1.2, idle=['MIND THE ROPE!', 'Ladder, Tuesday, Colm Reeve. I\'ll tell him. He won\'t thank me.', 'My sister isn\'t speaking to me. I told her about the goat.'])
npc('reader_gil', 'Gil Marsh', 'Reads labels, Tuesdays', look=person('#d9a582', '#c98a4a', '#5a6a4a', '#6a4a30', style='coat', hair_style='beard'), voice=.8, idle=['Boots? I wiped them.', 'I found mine. It\'s a tooth. I can live with a tooth.', 'Who labelled the soup?'])

# --- the vote ---------------------------------------------------------------------------------------------------------
vote('watch', 'Who keeps watch over the small disasters?',
     keep=choice('She stays at the desk', 'The Cataloguer pins her memory in place like a label. The Curator forgets nothing any more, and a card arrives before each accident.', 'The Curator. She remembers, every day, a winter that will not come.'),
     free=choice('Close the Small Room', 'Nobody watches the small things. People take their chances, as people do. She sleeps in a chair.', 'Marta. The first thing nobody saw coming is her hand.'),
     share=choice('Open the doors', 'Ten people from Firstmark take turns reading labels, in their boots. So do you.', 'Bram. On his third Tuesday he finds his own label. He does not say what it says.'),
     do={'keep': ['say:The Cataloguer has very steady hands. It takes no time at all.'], 'free': ['say:Somebody has already brought the bricks.'], 'share': ['say:There is a queue at the porch. Nobody has wiped their feet.']})

# --- quests -----------------------------------------------------------------------------------------------------------
quest('mind_the_rope', 'Mind the Rope', why='One building is on a map and in nobody\'s memory. You are standing in it.', steps=[
    step('coat', 'Talk to the young woman behind the counter of the Cloakroom. She gives you the Day Ticket, which you need here', 'signal:coat', pin='cloakroom', done=['xp:20']),
    step('ropes', 'The hall door needs two bells at once. Your copy rings one, you ring the other. Rope 1: right-click it, then run to rope 2', 'signal:hall', pin='hall_bell_a', done=['xp:40'], any=True),
    step('ropes_2', 'Rope 2: right-click it with the Day Ticket in your hand. Your copy appears. When it rings rope 1, right-click rope 2 again', 'signal:hall', pin='hall_bell_b', any=True),
    step('curator', 'Go down the stairs into the big hall and talk to the Curator', 'signal:met_curator', pin='curator'),
    step('ferry_in', 'Save the people on the Ferry. Leave the museum by the south door and right-click the turnstile beside the boat on the lawn', 'signal:enter_ferry', pin='in_ferry'),
    step('ferry', 'Inside the Ferry exhibit, right-click one of the three brass numbers. The sign on each says what it changes. If it goes wrong, go in through the turnstile again', 'signal:saved_ferry', pin='one_ferry', done=['set:ferry=saved', 'give:punched_ticket', 'xp:80']),
    step('nine', 'Talk to Visitor Nine, the old woman beside the boat', 'signal:nine_left', pin='visitor_nine', done=['set:nine=gone', 'xp:30']),
    step('last', 'Go back into the big hall and walk up to the last exhibit, at its north end', 'signal:saw_last', pin='last_exhibit', done=['xp:40', 'say:White to the horizon. Two things have colour. One of them is a door you know.']),
    step('told', 'Talk to the Curator about what you saw', 'signal:last_told', pin='curator'),
    step('wing', 'Beat the Attendant in the Closed Wing, north-east over the snow. Take the Day Ticket and food with you', 'boss:attendant', pin='closed_wing', done=['set:attendant=done', 'xp:200', 'say:Sneak and right-click with the Day Ticket. It takes you back to the Cloakroom, so you need not walk.']),
    step('bay_ten', 'Look at the workbench in bay ten of the big hall. Sneak and right-click with the Day Ticket to get back inside', 'signal:saw_bay_ten', pin='bay_10', done=['set:workshop:gate=open', 'say:Somebody made a great many worlds, and left in a hurry. The door on the north-west lawn is only missing a panel.']),
    step('door', 'Walk through the Unfinished Door on the lawn, north-west, where the fog begins. It leads to the workshop', 'signal:through_door', pin='unfinished_door'),
], reward=['afterbrass*8', 'xp:150', 'winter_pear*4'], then='two_accounts')
quest('two_accounts', 'Read Across, Not Down', why='Two worlds, two old books, one table long enough for both.', act=1, needs={'worldkeepers:resolved_act1': ['2', '3']}, steps=[
    step('curator', 'Talk to the Curator in the big hall about the two Accounts you have found', 'signal:accounts_seen', pin='curator', done=['xp:60']),
    step('table', 'Go to the workshop and right-click the long drafting table. That lays both Accounts on it', 'fact:act2=open', pin='workshop:drafting', any=True),
    step('spare', 'Then talk to SPARE, the steward in the workshop. He reads the Accounts to you', 'fact:act2=open', pin='workshop:spare', any=True),
], reward=['afterbrass*6', 'punched_ticket*1', 'xp:250'], then='nobody_opened')
quest('nobody_opened', 'The Crate Nobody Opened', why='She signed for it on Tuesday and forgot. It came down this morning.', act=2, needs={'worldkeepers:resolved_act2': ['2', '3']}, steps=[
    step('porter', 'Talk to the Night Porter at the Stores, in the Packing Yards east of the museum', 'signal:porter_told', pin='night_porter'),
    step('dig_in', 'Right-click the turnstile next to the Night Porter. It leads into the fallen schoolroom', 'signal:enter_school', pin='in_school'),
    step('dig', 'Inside, right-click the six loose heaps of roof. A gold ring shows each one', 'signal:dig*6', pin='sc_school', done=['popup:SHE\'S HERE', 'xp:60']),
    step('beam', 'Both brass mats together lift the beam. Mat 1: stand on it for 3 seconds, then run to mat 2', 'signal:beam', pin='beam_a', any=True, done=['xp:80']),
    step('beam_2', 'Mat 2: stand on it, use the Day Ticket and stay there. When your copy stands on mat 1, the beam goes up', 'signal:beam', pin='beam_b', any=True),
    step('nettie', 'Talk to Nettie, where the beam was, and carry her out', 'signal:nettie_carried', pin='nettie_hurt', done=['set:wrist=broken']),
    step('bram', 'Talk to Bram, her father. He waits by the turnstile inside', 'signal:bram_has_her', pin='bram_here'),
    step('curator', 'Leave through the turnstile and talk to the Curator in the big hall', 'signal:wrist_seen', pin='curator', done=['xp:100']),
    step('vote', 'Talk to the Curator and choose who keeps watch over the small disasters. You can ask what each choice means first', 'vote:watch', pin='curator'),
], reward=['stopped_minute*2', 'afterbrass*12', 'xp:600', 'flag:museum_settled'], then='bay_eleven')
quest('bay_eleven', 'Bay Eleven', why='A crate, nailed shut, with light through the slats. Two Testimonies say the same thing about it.', act=2, steps=[
    step('testimonies', 'Talk to the Curator in the big hall and show her the two Testimonies you have found', 'signal:testimonies_read', pin='curator'),
    step('lid', 'Right-click the white crate in bay eleven of the big hall', 'signal:lid', pin='bay_11', done=['set:lid=open', 'xp:100']),
    step('name', 'Talk to the Curator and ask her where that garden is', 'signal:heaven_named', pin='curator', done=['set:worldkeepers:act=3', 'set:false_heaven:gate=open']),
], reward=['punched_ticket*2', 'stopped_minute*1', 'xp:500'])

quest('one_change', 'One Change', cat='world', giver='conservator', why='Each has one good number, one odd one and one worse.', steps=[
    step('oven', 'The Oven: right-click its turnstile. Inside, right-click a brass number that saves Mrs Pound', 'signal:saved_oven', pin='one_oven', any=True, done=['xp:60']),
    step('pond', 'The Pond: right-click its turnstile. Inside, right-click a brass number that saves Alfie', 'signal:saved_pond', pin='one_pond', any=True, done=['xp:60']),
    step('bees', 'The Bees: right-click its turnstile. Inside, right-click a brass number that saves the keeper', 'signal:saved_bees', pin='one_bees', any=True, done=['xp:60']),
    step('tell', 'Talk to the Conservator at the Avenue of Plinths. She has three more empty stands', 'talk:conservator', pin='conservator'),
], reward=['punched_ticket*2', 'afterbrass*6', 'xp:180', 'resident:conservator'])
quest('whose_coat', 'Whose Coat?', cat='discovery', giver='cloakroom', why='It has hung there since the Curator came. One button is missing.', steps=[
    step('find', 'Pick up the small orange button. It lies on the doorstep of your own door, inside the last exhibit', 'have:small_button', pin='last_exhibit', part='small_button'),
    step('back', 'Take the button to the Cloakroom and talk to the young woman there', 'signal:coat_button', pin='cloakroom'),
    step('ask', 'Talk to the Curator in the big hall about the small coat', 'talk:curator', pin='curator', done=['say:"That one isn\'t for visitors," says the Curator. She buttons it up all the same, to the top.']),
], reward=['cloakroom_stub*1', 'velvet_drape*16', 'xp:120'])
quest('visitors_none', 'Visitors: None', cat='discovery', giver='cataloguer', why='Six pages of the old catalogue lie where the things ended up.', steps=[
    *[step(f'entry_{i}', t, f'have:entry_{i}', pin=p, part=f'entry_{i}', any=True) for i, (t, p) in enumerate((('Pick up Entry I on the Avenue of Plinths', 'avenue'), ('Pick up Entry II in the Closed Wing, where the Attendant is', 'closed_wing'), ('Pick up Entry III in the Shuttered Gallery, near Exhibit 88', 'gallery_88'), ('Pick up Entry IV at the top of the Drowned Lighthouse. Two brass mats open its shutter', 'lighthouse'), ('Pick up Entry V in the Stores. Two brass mats open the shutter at the back', 'stores'), ('Pick up Entry VI by the Unfinished Door', 'unfinished_door')), 1)],
    step('hand_in', 'Bring all six pages to the Cataloguer in the big hall', 'signal:six_dates', pin='cataloguer'),
], reward=['opera_glasses*1', 'stopped_minute*1', 'xp:250'])
quest('against_yourself', 'Against Yourself', cat='class', giver='conservator', why='The other side has seen everything you do. It was there.', steps=[
    step('first', 'Talk to the Conservator and say "Send it." Then beat the copy of you that appears. It is weak from behind', 'kill:yourself', pin='conservator', done=['popup:WELL, YOU LOST', 'xp:80']),
    step('second', 'Talk to the Conservator again and say "Send it." This copy is stronger, and it guards', 'kill:yourself_older', pin='conservator', done=['popup:AND AGAIN', 'xp:120']),
], reward=['punched_ticket*1', 'stopped_minute*1', 'xp:150'])
quest('keep_the_lamp', 'A Lamp That Looks', cat='world', giver='tea_lady', why='It turns, and there is no water, and nobody has told him.', steps=[
    step('door', 'Two brass mats together open the lighthouse. Mat 1: stand on it for 3 seconds, then run to mat 2', 'signal:lighthouse', pin='lh_a', any=True),
    step('door_2', 'Mat 2: stand on it, use the Day Ticket and stay there until your copy stands on mat 1', 'signal:lighthouse', pin='lh_b', any=True),
    step('man', 'Climb to the top of the lighthouse and beat the Light Man. He drops a Stopped Minute the first time: two of them go into your first Paradox weapon', 'boss:light_man', pin='lamp_mid'), step('tea', 'Talk to Winnie in her tea garden. She can open her curtains', 'talk:tea_lady', pin='tea_lady'),
], reward=['afterbrass*8', 'thyme_tea*4', 'xp:200'])
quest('wind_it', 'Later Than It Was', cat='world', giver='night_porter', why='It has been a quarter to since he started, and now it has begun to go past.', steps=[
    step('gate', 'Two brass mats together open the shutter at the back of the Stores. Mat 1: stand on it for 3 seconds, then sprint to mat 2', 'signal:stores', pin='st_a', any=True),
    step('gate_2', 'Mat 2: stand on it, use the Day Ticket and stay there until your copy stands on mat 1', 'signal:stores', pin='st_b', any=True),
    step('clock', 'Beat Quarter To, behind the shutter. It drops a Stopped Minute the first time, and the porter gives you another: enough for your first Paradox weapon', 'boss:quarter_to', pin='dial_mid'), step('back', 'Talk to the Night Porter and tell him what time it is', 'talk:night_porter', pin='night_porter'),
], reward=['clock_spring*8', 'stopped_minute*1', 'xp:200'])
quest('exhibit_88', 'Exhibit 88', cat='mastery', why='An empty suit of armour. It fights with whatever beat its last visitor.', steps=[step('beat', 'Beat Exhibit 88, the empty suit of armour in the Shuttered Gallery north of the museum', 'boss:exhibit_88', pin='gallery_88')], needs={'attendant': 'done'}, reward=['white_gloves*1', 'stopped_minute*1', 'afterbrass*8', 'xp:200'])
quest('crate_ninety', 'Delivery Ninety', cat='mastery', giver='night_porter', why='He put it out in the fog. It followed the cart.', steps=[step('beat', 'Beat Crate Ninety, the crate as big as a barn, in the fog to the south', 'boss:crate_ninety', pin='ninety'), step('back', 'Talk to the Night Porter at the Stores. He signs for it and gives you two Stopped Minutes', 'talk:night_porter', pin='night_porter')], reward=['stopped_minute*2', 'packing_crate*32', 'xp:250'])

# --- the staff of the big hall ----------------------------------------------------------------------------------------
npc('lost_property', 'Mr Ollerton', 'Lost Property', look=person('#d8b08a', '#b9b2a4', '#6b5a3a', '#3a3a30', style='uniform', hair_style='bald', hat=('cap', GREEN), age='old'), voice=.85,
    idle=['One glove. One glove. One glove. Two gloves, not related.', 'Nobody ever comes back for the umbrellas.', 'If you lost it, I have it. If I have it, you lost it.', 'Found: Tuesday.', 'I am not staff. Somebody handed me in. There was a name on me.', 'Rings, mostly. People take them off to wash their hands, and then something happens.'],
    shop=[('afterbrass*2', 'stopped_clock*1'), ('afterbrass*4', 'midnight_pane*16'), ('afterbrass*4', 'violet_pane*16'), ('afterbrass*4', 'dusk_pane*16'), ('afterbrass*3', 'mosaic*32'), ('afterbrass*3', 'verde*32')],
    talk=[
        node(when={'quest:nobody_made': 'step:post', 'item:nobodys_key': 1}, text=['It opened? With that key?', 'Then you had better post it. The parcel came yesterday. Somebody has to have sent it.'], ask=[opt('And if I keep it?', goto='keep_key'), bye]),
        node(when={'quest:nobody_made': 'step:parcel'}, text=['The red letterbox, by the bells. It empties yesterday.', 'There ought to be a parcel for you. It is in your handwriting.']),
        node(when={'quest:nobody_made': 'new', 'quest:mind_the_rope': ['active', 'done']}, text=['Good day. Lost something? It will be here.', 'And I have a strongbox nobody has the key to. It has your name on it. I have had it since before you were born.'], ask=[opt('It has my name on it?', goto='box'), opt('I have lost something.', do=['lost']), opt('Show me what nobody wanted.', do=['shop']), bye]),
        node(text=['Good day. Lost something? It will be here.', 'Things that matter turn up. It is mostly a question of shelves.'], ask=[opt('I have lost something.', do=['lost']), opt('What is that umbrella?', goto='umbrella'), opt('Show me what nobody wanted.', do=['shop']), bye]),
        node('box', text=['In your handwriting. I compared it with the visitors\' book.', 'I sent a letter to yesterday, asking whether anybody has the key. You might look if there is an answer. Red box, by the bells.'], ask=[opt('I will look.', do=['start:nobody_made']), bye]),
        node('keep_key', text=['Then nobody sends it, and you never had it, and the box is shut.', 'People have tried. They come out of it with a headache and an empty box.'], ask=[bye]),
        node('umbrella', text=['Handed in twelve years from now. There is a tag.', 'It says: "Left on the roof of the sky. Will be wanted back." I am not good with heights.'], ask=[opt('The roof of the sky?', goto='roof'), bye]),
        node('roof', text=['Up. All the way up, and then the stair that hangs from the inside of the dome.', 'There is a little glass room on top. If I had lost an umbrella, I would have lost it there.'], ask=[bye]),
    ])
npc('polisher', 'Dora Finch', 'Polishes the brass', look=person('#8f5a3a', '#1f1612', '#5a7a6a', '#3a3a40', style='apron', hair_style='bun', hat=('bandana', '#d9b25a')), voice=1.2,
    idle=['Somebody takes my soap. I hear them slip tomorrow.', 'Nine miles of railing. I start again on Mondays.', 'Mind the wet floor. It is wet tomorrow.', 'He bit a chandelier once. Before they hung him.', 'I can see my face in it. It looks tired.', 'Not staff. I came with the soap. That is why I have a name.', 'Somebody rolled the whole length of my floor. It has never been so clean in one line.'],
    talk=[
        node(when={'flag:rode_whale': True}, text=['You rode him! You have got it all over your coat. It is only light.', 'I did it once, on a slow night. I have not been afraid of a ladder since.'], ask=[bye]),
        node(when={'attendant': 'done'}, text=['Then you will be here after hours. Listen, when the lamps go down he swims.', 'Third gallery, north side, there is a bell. He stops if you ring. He likes being asked.'], ask=[opt('He swims?', goto='swims'), opt('Where did he come from?', goto='whale'), bye]),
        node('swims', text=['Bones are only the part you can hang up. The rest of him comes out at night and goes round.', 'He lets you off at the top. I asked him to. The Guard will let you stay, if you do not want to wait.'], ask=[bye]),
        node(text=['That is the Leviathan. Hundred and fifty steps, tooth to tail. I dust him in sections.', 'It says "extinct" on the label. He has not read it.'], ask=[opt('Where did he come from?', goto='whale'), opt('What are all these glass cases?', goto='cases'), bye]),
        node('whale', text=['From a sea that will be drained. They found him sitting at the bottom, looking up.', 'He has a chipped tooth. I put the chip in a drawer, in case he asks.'], ask=[bye]),
        node('cases', text=['Every world that has a road to it. The little suns are real. Do not breathe on them.', 'When you have settled one of them, its star comes on, up there on the rings. I have seen people cry at that.'], ask=[bye]),
    ])
npc('winder', 'Septimus Twelvetrees', 'Winds the clocks', look=person('#e2bd9a', '#d8d4cc', '#4a3f5a', '#2b2a2e', style='coat', hair_style='beard', hat=('tall', '#2b2a2e'), age='old', face='old'), voice=.8,
    idle=['Two hundred and eleven clocks. One of them is right. I am not allowed to say which.', 'Tick. ... Yes. There it is.', 'I have never once been late. I have been early by a week.', 'My knees are on the hour. My back is at half past.', 'I am not staff. I come with the clocks. Hence the name.'],
    talk=[
        node(when={'flag:closing_time': True}, text=['You again! And behind you, you again.', 'The hand starts when you use the Starting Post. Be in the lantern before it is round and I will take off my hat.'], ask=[opt('What is it for?', goto='why'), bye]),
        node(text=['I run it every evening. From the hall floor to the lantern, before the clock has struck twelve.', 'Up the stairs, over the bridges, round the inside of the sky. Use the Starting Post and it starts.'], ask=[opt('I will try.', do=['flag:closing_time']), opt('What is it for?', goto='why'), bye]),
        node('why', text=['Somebody has to be the last one out. It ought to be somebody quick.', 'Under three minutes is a pin. Under two minutes twenty is something better. Under one minute fifty-five, I do not believe.'], ask=[bye]),
    ])
npc('tour_guide', 'Miss Pym', 'Guided tours, daily', look=person('#e6c0a0', '#b5653a', ROPE, '#4a4a50', style='uniform', hair_style='bun', hat=('brim', GREEN), extra=[P('flag', (6, 6, -7), [B((-.5, 0, -.5), (1, 28, 1), '#b08d4c', 'wood'), B((.5, 22, -.3), (7, 5, .6), '#f4f1e8', 'cloth')], role='sway')]), voice=1.3,
    idle=['On your left, the future. On your right, also.', 'We do not lick the exhibits, Rupert.', 'Eleven. There were twelve of you at the ferry.', 'Questions at the end. There is no end.'],
    talk=[
        node(when={'quest:last_of_tour': 'step:back'}, text=['Rupert! There you are. You were not ON the ferry, you were UNDER it.', 'Thank you. I had already filled in the form.'], ask=[bye]),
        node(when={'quest:last_of_tour': 'new'}, text=['Hold on to the string, everybody. Eleven, twelve... eleven.', 'I have lost four children in one afternoon and it is only a quarter to.'], ask=[opt('I will find them.', do=['start:last_of_tour']), opt('A quarter to what?', goto='closing'), bye]),
        node(when={'quest:last_of_tour': 'active'}, text=['Four of them. They go where it says "do not".', 'One likes bones. One likes books. One went to look at the last exhibit, and one followed the cat out.']),
        node(text=['The tour starts here, and ends here, and I would like you to think about that.', 'Keep hold of the string.'], ask=[opt('A quarter to what?', goto='closing'), bye]),
        node('closing', text=['To closing. It has been a quarter to closing since I started. I have done six thousand tours today.', 'They pay me by the day, so I am not staff, so I have a name.'], ask=[bye]),
    ])
TOTS = {'tot_bones': ('Rupert', 'point:tot_bones', '#5d7a86', 'He is hollow. You could LIVE in him.', 'Do I have to? All right. Tell her I was at the front.'),
        'tot_books': ('Wilhelmina', 'point:tot_books', '#8a4a5a', 'This book has me in it. I am eighty-one. I have a boat.', 'I will come when I have read how the boat sinks.'),
        'tot_last': ('Perkin', 'point:tot_last', '#6b7a4a', 'I am not scared. I am just looking at it from behind this.', 'Can you walk on that side? Thanks.'),
        'tot_cat': ('Little Bea', 'point:tot_cat', '#c98a3a', 'The cat went through the picture. I did not go through the picture. I tried.', 'My nose hurts. Is there soup?')}
for i, (tid, (name, at, col, first, then)) in enumerate(TOTS.items()):
    step_of = {'tot_bones': 'bones', 'tot_books': 'books', 'tot_last': 'perkin', 'tot_cat': 'bea'}[tid]
    npc(tid, name, 'Lost, technically', look=person(('#e6c0a0', '#8f5a3a', '#d9a582', '#e2bd9a')[i], ('#8a4a2a', '#1f1612', '#c98a4a', '#2e1e16')[i], col, '#3a3a48', style='coat', hair_style='long' if i % 2 else 'short', age='child'), voice=1.5,
        idle=[first], talk=[node(when={'quest:last_of_tour': 'step:' + step_of}, text=[first], ask=[opt('Miss Pym is counting.', do=[f'flag:{tid}', f'signal:{tid}', 'popup:FOUND'])]), node(when={f'flag:{tid}': True}, text=[then]), node(text=[first])])
npc('older', 'A Visitor You Know', 'Has your nose', look=person('#d8b094', '#d8d4cc', '#7f8588', '#5a5f62', style='coat', hair_style='short', age='old', face='old', hat=('brim', '#6b6258')), voice=.8,
    idle=['Three. Two. One.', 'You will want to sit down for this part. I did.', 'I had forgotten how loud I walk.', 'Do not look so worried. I have seen how it goes.'],
    talk=[
        node(when={'quest:somebody_you': 'step:after'}, text=['That is all of it. The bang, the cat, the picture.', 'Here is a coin. You gave it to me, on this bench, when you were me. Keep it until you are.'], ask=[opt('How long have you been waiting?', goto='waiting')]),
        node(when={'quest:somebody_you': 'new'}, text=['There you are. "Do I know you?" you are going to say.', 'Go on. I like this bit.'], ask=[opt('Do I know you?', goto='know'), opt('... No, I was not.', goto='not')]),
        node(when={'quest:somebody_you': 'step:sit'}, text=['It is not your turn yet.', 'It will be. After the Attendant. Come when the bench is empty.']),
        node(when={'quest:somebody_you': 'active'}, text=['Watch. It is about to happen.', 'It is always about to happen.']),
        node(text=['Three. Two. One.', 'Nothing. That one was a joke. You will think it is funny too, later.'], ask=[bye]),
        node('know', text=['Everybody says I have your nose.', 'I will prove it. In four seconds there is a bang. Then a cat. Then you turn round, and you should not, because of the picture.'], ask=[opt('What bang?', do=['start:somebody_you', 'signal:foretold'])]),
        node('not', text=['You said that as well. I had hoped you would not notice.', 'Four seconds from now there is a bang. Then a cat. Then you turn round.'], ask=[opt('What bang?', do=['start:somebody_you', 'signal:foretold'])]),
        node('waiting', text=['Since this morning. Forty years.', 'When you find the bench empty, sit down on it. Somebody will come, and they will be cross. Be nice.'], ask=[opt('I will.', do=['signal:older_done'])]),
    ])
npc('sky_painter', 'Isolde Vane', 'Paints the sky', look=person('#a8714a', '#c9c2b6', '#2e3a6a', '#4a4038', style='apron', hair_style='long', hat=('bandana', '#c8685a')), voice=1.05,
    idle=['It wanted a second moon.', 'I was told "blue". I was not told which.', 'Do not touch it. It is Tuesday, it is still wet.', 'The first one was too lonely.'],
    talk=[
        node(when={'borrowed_moon:resolution': KNOWN}, text=['You had one of these in your hands. A real one.', 'Is the crack where I put it? No. Do not tell me. I would have to go up again.'], ask=[bye]),
        node(text=['Everybody says the sky in here is wrong. Two moons, and a shooting star that does not move.', 'I painted what I saw. I was only early.'], ask=[opt('How does one get up there?', goto='up'), opt('Who mended the second moon?', goto='mended'), bye]),
        node('up', text=['Up the galleries, over the bridges. Then the stair that hangs inside the dome.', 'Do not look down. If you look down, look for my other brush.'], ask=[bye]),
        node('mended', text=['Somebody with a needle and a lot of patience. I have not met them yet.', 'Gold thread. You see it when the lamps are low.'], ask=[bye]),
    ])

quest('last_of_tour', 'Eleven of Twelve', cat='world', giver='tour_guide', why='Four children went where it says "do not".', steps=[
    step('bones', 'Talk to Rupert, one floor above the terrace, by the big skeleton', 'signal:tot_bones', pin='tot_bones', any=True), step('books', 'Talk to Wilhelmina, one floor above the terrace. She is reading', 'signal:tot_books', pin='tot_books', any=True),
    step('perkin', 'Talk to Perkin, in the passage to the last exhibit', 'signal:tot_last', pin='tot_last', any=True), step('bea', 'Talk to Little Bea, on the terrace, the floor where you arrive', 'signal:tot_cat', pin='tot_cat', any=True), step('back', 'Go back to Miss Pym and talk to her', 'talk:tour_guide', pin='tour_guide')], reward=['visitors_pin*1', 'afterbrass*6', 'xp:180'])
quest('nobody_made', 'The Key Nobody Made', cat='discovery', giver='lost_property', why='A strongbox with your name on it, and a letterbox that empties yesterday.', steps=[
    step('parcel', 'Right-click the red letterbox beside the bell ropes. A key is in it', 'signal:parcel', pin='letterbox', done=['give:nobodys_key']), step('open', 'Right-click the strongbox at Lost Property. Nobody\'s Key opens it', 'signal:strongbox', pin='strongbox', done=['give:stopped_minute*2', 'give:unspent_hour', 'say:Inside: an hour, two minutes, and a note. "You are welcome. Now post the key."']),
    step('post', 'Right-click the red letterbox again to post the key', 'signal:posted', pin='letterbox', done=['take:nobodys_key'])], reward=['stopped_minute*3', 'xp:220'])
quest('somebody_you', 'Somebody You Will Be', cat='discovery', giver='older', why='They knew what you were going to say.', steps=[
    step('watch', 'Wait beside the bench for twelve seconds and see whether they are right', 'signal:foretold_all', pin='older'), step('after', 'Talk to the visitor on the bench again', 'signal:older_done', pin='older'),
    step('sit', 'Right-click the bench to sit down when it is empty. Beat the Attendant and walk away from it, then it is empty', 'signal:sat', pin='older')], reward=['stopped_minute*4', 'cloakroom_stub*1', 'xp:350'])
change({'bench': 'empty'}, [gone('older')])
change({'bench': 'taken'}, [spawn('older', 'point:older')])

ENDED = {'empty_throne:ending': KNOWN}
quest('nothing_happened', 'Nothing Happened Here', cat='world', act=4, needs=ENDED, why='The rope stands around ordinary floor.', steps=[step('look', 'Right-click the label in front of the last exhibit, at the north end of the big hall', 'signal:nothing_happened', pin='last_exhibit'), step('curator', 'Talk to the Curator', 'talk:curator', pin='curator')], reward=['unspent_hour*1', 'xp:400'])
for i, (id, name, pin, why, what) in enumerate((
        ('sunkeeper_devoured', 'The Devoured Sun', 'in_fut_sun', 'It hatched, and it was hungry, and she is still on duty.', 'Beat the Sunkeeper, Devoured'),
        ('long_afternoon', 'The Long Afternoon', 'in_fut_tea', 'Nobody ever let it be evening. Everybody is very happy.', 'Beat King Osbert at the long table'),
        ('full_moon', 'Full Moon', 'in_fut_moon', 'Everybody agreed to a piece each. The square of Firstmark is rising.', 'Beat the Borrower'))):
    quest('future_' + id, name, cat='mastery', act=5, needs={**ENDED, 'resolution': KNOWN}, why=why, steps=[step('win', f'{what}. Right-click the turnstile in bay two of the big hall to go in', f'boss:{id}', pin=pin)], reward=['unspent_hour*2', 'xp:800'])

collect('unsent_warnings', 'Unsent Warnings', [
    'The ladder. Cant say wich day. Just dont.', 'Mrs Pound. Turn round.', 'To Lew at the crossing. New rope. Today, not Friday.', 'Dont lend him the goat.',
    'It isnt a mushroom.', 'Colm. It is loaded.', 'The third stair, wich you know about, but in the dark.', 'She will say yes. Stop practising on the horse.',
    'Take the other hat.', 'Alfie. That is not an edge.', 'Bram. Sit down for a bit. Please.', 'The blue jug. Both hands.',
    'Do not reach for it. It is only a bun.', 'Marta. Gloves.', 'It is the chimney, not the cat.', 'He is not angry. He cant hear you. Say it again on his left.',
    'Dot. Count the pennies twice on the ninth.', 'Dont go back for the box.', 'If it hums, walk. If it stops humming, run.', 'Cyril. The other hum.',
    'Whoever has the room above the bakery. Sleep downstairs on Sunday.', 'Tell her about the letter. She knows. Tell her anyway.', 'It was never lost. It is in your other coat.', 'To whoever finds this. It turned out well. I thought you might like to be told.',
], 'letter', [LABEL, ROPE, '#6f93c4'], n=24, reward=['blank_card*1', 'stopped_minute*2', 'xp:300'], text='A postcard she wrote and never sent.')

# --- what changes -----------------------------------------------------------------------------------------------------
change({'attendant': 'done'}, [spawn('attendant_off', 'point:night_guard')])
change({'nine': 'gone'}, [gone('visitor_nine')])
change({'workshop:gate': 'open'}, [spawn('small_jot', 'point:doormat')])
change({'wrist': 'broken'}, [gone('nettie_hurt')])
change({'false_heaven:crane': 'gone'}, [gone('crane')])
change({'resolution': 'share'}, [spawn('reader_posy', 'point:reader_a'), spawn('reader_gil', 'point:reader_b')])
change({'last': '3'}, [spawn('figure_inn', 'point:last_a'), spawn('figure_smith', 'point:last_b'), spawn('figure_child', 'point:last_c')])
change({'last': '4'}, [gone('figure_inn'), gone('figure_smith'), gone('figure_child'), spawn('moving_inn', 'point:last_a'), spawn('moving_child', 'point:last_c')])
change({'last': '5'}, [gone('figure_inn'), gone('figure_smith'), gone('figure_child'), gone('moving_inn'), gone('moving_child')])
