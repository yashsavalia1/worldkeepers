from wk import *

DUTIES = dict(warmth='buried_sun', passage='last_migration', rest='sleeping_kingdom', memory='bone_orchard', weight='borrowed_moon', daring='seventh_expedition', renewal='false_heaven', foresight='museum', making='workshop')
settled = lambda ns: {f'{ns}:resolution': 'known'}
ended = lambda v: {'ending': v}
bye = opt('Goodbye.')

# --- the Forecourt ----------------------------------------------------------------------------------------------------
npc('maud', 'Maud Pinder', 'Usher at the gate', person('#e2c0a4', '#b9b4c0', '#6b2a3a', '#2b2a28', style='uniform', hair_style='bun', hat='cap', age='old'), voice=1.05,
    idle=['Next. ... Not you, dear. You are always next.', 'I tear along the line. Exactly along the line.', 'Somebody sneezed in row six. A hundred and eighty years ago. We still talk about it.', 'No pushing. There has never been any pushing.', 'You see rings about from people I still have in the queue. They will be glad something of theirs got in.'],
    talk=[node(when=ended('inherit'), text=['Somebody went in and did not come out again.', 'The queue is getting shorter. I have had to sit down.']),
          node(when=ended('release'), text=['There is no gate now. I stand here from habit.', 'I called the last number. It was Arthur. He said "Here."']),
          node(when=ended('destroy'), text=['I have torn up the tickets. Along the line.', 'They are all going home to do it themselves. Whatever it was.']),
          node(when=ended('complete'), text=['The queue has been turned round.', 'They do not ask any more. They sign up. I tear a ticket for each of them.']),
          node(when={'quest:take_a_number': ['new', 'step:maud']}, text=['Take a number, please.', 'Oh. You\'re next. Don\'t look at me like that. Somebody moved you up.', 'She came down the path forty years ago with a bag, and said: there will be one more.'],
               ask=[opt('Who said that?', goto='who'), opt('Next for what?', goto='what'), opt('Thank you.', do=['start:take_a_number'])]),
          node('who', text=['A tired person with ink on her fingers. She hummed.', 'I did not ask for her ticket. One does not, going out.'], ask=[opt('Next for what?', goto='what'), bye]),
          node('what', text=['Upstairs, dear. Three courts, two to a court. They will see you in any order.', 'See Nora about a cord first. Green tent, tea on.'], ask=[bye]),
          node(when={'first_court': 'unknown'}, text=['Three courts. Sky, Night and Roads. The doors are open, they have always been open.', 'Nobody in this queue has ever tried the handle.'], ask=[opt('Why not?', goto='why'), bye]),
          node('why', text=['They were asked to wait.'], ask=[bye]),
          node(when={'third_court': 'yes'}, text=['Six gone, and the lamps still burn. Then it must be you holding them.', 'I am the keeper of the gate, dear. I would not know what you are.']),
          node(text=['Number 211 has gone for a sit down. We are holding his place.', 'You go on up. It is only stairs.'])])

npc('arthur', 'Arthur Cutts', 'Eleven, born in the queue', person('#d8b095', '#a8683a', '#54709a', '#3b4a5a', age='child', hat='cap'), voice=1.5,
    idle=['We are 212. We were 214 when I was little.', 'I save places. It is a real job.', 'Gran\'s ticket is number nine. Nine!', 'If you stand on one leg it goes faster.', 'They raid Firstmark for TURNIPS. Nobody has ever raided a queue.'],
    talk=[node(when=ended(['release', 'complete']), text=['I got to the front. There was not a desk or anything.', 'There was a jar of pencils. So I took one.']),
          node(when={'quest:what_question': 'done'}, text=['She wanted to know if there was something SHE could do.', 'I am going to ask it too. But louder.']),
          node(when={'quest:what_question': 'new'}, text=['This is Gran\'s ticket. The top half. The question was on the bottom half.', 'She stood here sixty years and then she died, and nobody knows what she wanted to ask.'],
               ask=[opt('I will look for the other half.', do=['start:what_question']), opt('Where would it be?', goto='where'), bye]),
          node('where', text=['Everything that falls down turns into ground here.', 'The old ones get swept into the Dead Letter Office. It is mostly peat now.'], ask=[opt('I will look.', do=['start:what_question']), bye]),
          node(text=['It will be in the Dead Letter Office. Mind the slug.'])])

npc('threlfall', 'Mrs Threlfall', 'Third in the queue', person('#e2c0a4', '#e8e4d8', '#7a6a9a', '#4a4058', style='dress', hair_style='bun', age='old', hat='#4a4058'), voice=1.1, idle=['I was fourth until Tuesday.', 'They do write back. One hears of it.', 'I knitted that lamp post.'],
    shop=[('coin*6', 'gate_loaf*2'), ('dock_leaf*4', 'waiting_tea*2'), ('letter_peat*8', 'coin*6'), ('silver_tray*1', 'coin*5')],
    talk=[node(when={'quest:arrears': 'step:tell'}, text=['They did write back? All those years?', '... To the wrong address. Well. One hears of it. Give it here, dear, I will read it sitting down.'], ask=[bye]),
          node(when={'quest:arrears': 'new'}, text=['We wrote, you know. All of us. It went into the Office and it has not come out.', 'I believe it has got quite large.'], ask=[opt('I will see to the post.', do=['start:arrears']), opt('What do you have?', do=['shop']), bye]),
          node(when={'quest:arrears': 'done'}, text=['I had a reply. "Thank you for your patience." It is in your handwriting.', 'I shall frame it.'], ask=[opt('What do you have?', do=['shop']), bye]),
          node(text=['Third! At my age.'], ask=[opt('What do you have?', do=['shop']), bye])])

npc('bess', 'Bess Wick', 'Cook, on holiday', person('#c99a78', '#5a3a28', '#c9944f', '#4a3a2a', style='apron', hair_style='bun'), voice=1.0, idle=['They sent us all on holiday. All at once. Who does that?', 'Somebody has to put the bread on the landings.', 'She said: leave the doors open, Bess. For whoever comes.'],
    shop=[('coin*4', 'gate_loaf*1'), ('coin*6', 'pickled_pear*1'), ('coin*5', 'dock_soup*1'), ('gilt_lead*2', 'coronation_cake*1'), ('candle_wax*3', 'waiting_tea*2'), ('coin*6', 'sweet_berries*6')],
    talk=[node(when={'first_court': 'unknown'}, text=['The guards are on holiday, the maids are on holiday. I am on holiday. Have a loaf.', 'If I did not know better I would say they want somebody to get in.'], ask=[opt('What do you have?', do=['shop']), bye]),
          node(text=['You look thin. You are carrying too much, that is what that is.'], ask=[opt('What do you have?', do=['shop']), bye])])

npc('nora', 'Nora Stagg', 'Leads the Reliefs', person('#d2ab8e', '#6a4a30', '#e8e4d8', '#54709a', style='apron', hair_style='long'), voice=.95,
    idle=['Corner to corner. Then across.', 'They hit as hard as they can. It\'s the kindest thing they do.', 'If they go easy on you, they\'ve given up on you.', 'Crouch, stand still, listen. Then it stops ringing.'],
    talk=[node(when=ended('inherit'), text=['I can hear yours from here. It rings at night.', 'Any day you want, I will carry one. You only have to say.']),
          node(when=ended('complete'), text=['I have the Thursday sheets. Every Thursday.', 'You would not believe how light one is.']),
          node(when={'quest:take_a_number': 'step:nora'}, text=['So you are the next one. Hold still.', '(She ties a cord around your belt. There is one knot on it already. It is your own, from the workshop.)', 'I am adding a small one. For practice. It looks after a teapot.'],
               ask=[opt('What do I do when it rings?', goto='pot'), opt('What does the cord do?', goto='cord')]),
          node('pot', text=['When the tea goes cold, it rings. Then you crouch, stand still, and hold on until it stops.', 'It will ring at a bad moment. That is the lesson.'], ask=[opt('And if I do not answer?', goto='ignore'), opt('All right.')]),
          node('ignore', text=['Then somebody has cold tea.', 'It is only a teapot. The others will not be teapots.']),
          node('cord', text=['Each knot is somebody\'s job. It gives you a power, it costs you something, and it rings.', 'Use the cord for the power. Crouch and use it to choose another knot.'], ask=[opt('And the teapot?', goto='pot'), bye]),
          node(when={'quest:take_a_number': 'step:thanks'}, text=['Three times, and you still have both eyebrows. Good.', 'Six people upstairs have done that for two hundred years. Not with teapots.', 'I tried to help them, thirty years ago. I was not strong enough, and they told me the truth about it.'],
               ask=[opt('How do I help them?', goto='help'), bye]),
          node('help', text=['A job like that cannot be put down. It can only be taken off you, by somebody who can hold it.', 'So win. Please.']),
          node(when={'quest:hour_off': 'step:nora', 'draft': 'known'}, text=['You sat down. I was watching. Nothing fell over.', 'That is all I ever wanted to show them.'], ask=[bye]),
          node(when={'quest:hour_off': 'step:nora'}, text=['Five. That is a whole evening shift.', 'Harold slept through all of it. Bess cried a bit and then ate a whole loaf. That was you.'], ask=[bye]),
          node(when={'quest:things_from_home': 'new', 'first_court': 'yes'}, text=['They never stop for us. But each of them had a home once.', 'Bring something from it into the court. Just have it with you. They will see it.'], ask=[opt('I will ask around.', do=['start:things_from_home']), bye]),
          node(when={'quest:hold_this': 'new', 'level': 28, 'draft': 'known'}, text=['You have the look of somebody who could learn one last thing.', 'There is a man in our ring who never got over losing. He has heard about you. Fight him.'], ask=[opt('Hold this, then.', do=['start:hold_this']), bye]),
          node(when={'quest:hold_this': 'new', 'level': 28}, text=['You have the look of somebody who could learn one last thing.', 'There is a man in our ring who never got over losing. Fight him, and answer your calls while you do it.'], ask=[opt('Hold this, then.', do=['start:hold_this']), bye]),
          node(when={'quest:hour_off': 'new', 'draft': 'known'}, text=['The six have had their hour off. You have not.', 'Sit down for once. Any Visitor\'s Chair will do. Then come and tell me.'], ask=[opt('I will sit down.', do=['start:hour_off']), bye]),
          node(when={'quest:hour_off': 'new', 'first_court': 'known'}, text=['Want to do them a real kindness? Answer their calls for them, before you go up.', 'They will be rested, mind. It will hurt more.'], ask=[opt('I will do five.', do=['start:hour_off']), bye]),
          node(when={'third_court': 'yes'}, text=['Seven. On one belt.', 'You are stronger than any of us, and you have not sat down since. You see what it does.', 'She held nine.']),
          node(text=['Watch their breath. Watch each other\'s notes. They leave notes, about each other.', 'Whoever is left standing carries both. So think about who goes first.'])])

npc('lisle_steward', 'Gilbert Lisle', 'Lord Steward', person('#e2c0a4', '#c9c9c9', '#2f5a46', '#2b2a28', style='uniform', age='old'), voice=.9,
    idle=['Tomorrow will be like today. I have arranged it.', '(He winds a watch. It has stopped.)', 'Eleven people have tried to help. I carried out all eleven.', 'We do not say "tired". We say "in audience".'],
    talk=[node(when=ended(['inherit', 'release', 'destroy', 'complete']), text=['There is something in the diary for next week. I did not put it there.', 'I am looking forward to it. Is that the expression?']),
          node(when={'quest:doors_shut': ['step:lisle', 'step:move']}, text=['The doors are shut. One court is quite enough for one season.', 'If you fail in there, everything stops. Everything. I have done the sum many times.', 'I am not wrong. I would like to be.'],
               ask=[opt('They cannot go on.', goto='on'), opt('Open the doors, Mr Lisle.', do=['wake:lisle'])]),
          node('on', text=['They have gone on. That is my whole argument.', 'I have an opening at eleven. You may try to move me.'], ask=[opt('Now, please.', do=['wake:lisle']), opt('Later.')]),
          node(when={'second_court': 'yes'}, text=['I carried out eleven people. I never once asked them how it had gone.', 'How is it going?']),
          node(text=['Petitions are being considered. They have been considered since before my time.', 'Do mind the carpet.'])])

npc('harold', 'Harold Penny', 'Relief, retired hurt', person('#b98a6a', '#8a8478', '#6a7a8a', '#3a444c', style='rags', hair_style='beard'), voice=.85, idle=['I lasted four minutes with Mr Pask. Four and a half.', 'You never leave. You think: I will just see the next one try.', 'We take it in turns to be hopeful.'],
    talk=[node(when={'quest:understudy': 'new'}, text=['They built a puppet once that could do all six. So that the real ones might rest.', 'It is in the Theatre. It got ambitious.'], ask=[opt('I will go and see the show.', do=['start:understudy']), bye]),
          node(when={'quest:coach': 'new', 'quest:understudy': 'done'}, text=['And there is a sedan chair that wants people to be comfortable. For ever.', 'We lost Derek to it. He writes. He is very comfortable.'], ask=[opt('Where is it?', do=['start:coach']), bye]),
          node(text=['Read the boards on the dummies. That is thirty years of bruises, that is.'])])

npc('basil', 'Basil Munt', 'Paints the grass', person('#d8b095', '#5a4a3a', '#3f8a5f', '#6a5a4a', style='apron', hat='#7a6a4a'), voice=.95, idle=['Good morning, brush.', 'It\'s only paint. But you\'d be surprised what holds, if somebody comes back.', 'It was four paces further back when I started.', 'White again. Well. So it is.', 'Somebody rolled right across my wet edge. It came up rather well.'],
    talk=[node(when={'quest:green_paint': 'step:basil'}, text=['Look at that. Twelve squares.', 'It will be white again by Thursday. Then we do it again. That is not sad, that is gardening.'], ask=[bye]),
          node(when={'quest:green_paint': 'new', 'ending': 'complete'}, text=['They have put a floor down. Parquet. There is nothing left to paint.', 'All those mornings. I would not say no to a cup of tea.'], ask=[opt('I will get you one.', do=['start:green_paint']), bye]),
          node(when={'quest:green_paint': 'done', 'ending': 'complete'}, text=['They laid the parquet round the green bit. On purpose.', 'I come and look at it. With tea.']),
          node(when=ended('release'), text=['It is coming up green by itself. I have put the brush in water.', 'I do not know what to do with my mornings. It is wonderful.']),
          node(when={'quest:green_paint': 'done'}, text=['Look at that. Your strip. Still green.', 'Nobody ever did a second morning before.']),
          node(when={'quest:green_paint': 'new'}, text=['Mind, it is wet. I do the edge every morning, and every night it goes white.', 'I do not suppose you have a morning to spare.'], ask=[opt('Give me a brush.', do=['start:green_paint', 'give:green_brush']), opt('What is past here?', goto='past'), bye]),
          node('past', text=['A hall. It starts out as a hall. Then it forgets.', 'There is a chair in it. A kitchen chair. I sat a brush on it once and it was very heavy to pick up.'], ask=[bye]),
          node(text=['Go on in, if you are going in. I will keep the edge where it is.'])])

npc('phyllis', 'Phyllis Gray', 'Trims the ten lamps', person('#c9a78a', '#c9b48a', '#2a3a5f', '#1f2a44', style='coat', hair_style='bun', hat=('goggles', '#c79a4a')), voice=1.05, idle=['(She whispers something to a piece of glass.)', 'That one\'s been covered since you came. Somebody\'s moving about in there.', 'A lamp I need not worry about. That is all I want for my birthday.', 'Do not breathe on it. ... All right, breathe on it, then wipe.', 'On a clear night you can see roofs from the crown. Count them for me. I get to ten and start again.'],
    shop=[('candle_wax*4', 'hall_light*2'), ('coin*8', 'lamp_wick*1'), ('gilt_lead*3', 'thank_you_note*1'), ('gilt_lead*2', 'bell*1')],
    talk=[node(when={'quest:last_court': 'step:phyllis'}, text=['You want to know what hangs up there? Ten worlds, dear. Going about their evening.', 'One person used to keep all of them lit. From one chair. Two hundred years.', 'She gave the jobs away one at a time. Every job took a piece of her with it. Then she walked out, and did not know why she had come in.'],
               ask=[opt('Who was she?', goto='who'), opt('What happens to the chair now?', goto='chair')]),
          node('who', text=['Everybody upstairs knew a different one. I only saw her go.', 'She hummed. There was something small trotting next to her.'], ask=[opt('And the chair?', goto='chair'), bye]),
          node('chair', text=['It is empty. That is the trouble with it.', 'She made two, you know. She must have meant to have company.', 'Go home before you go in there. Everybody should go home first.']),
          node(when={'last_migration:resolution': 'unknown'}, text=['Those covered ones? People with lamps, walking. I never see their faces.', 'It is not a reproach. It is only a dust sheet. Go when you like.'], ask=[opt('What do you have?', do=['shop']), bye]),
          node(text=['Yours is the small one, bottom left. You can see your own front door.', 'You left a light on. I like that in a person.'], ask=[opt('What do you have?', do=['shop']), bye])])

# --- the six rulers, before and after ----------------------------------------------------------------------------------
def ruler(id, name, job, look, court, hour, before, start, home_ns, after, home, idle, voice):
    """Before: they show you an hour of their work. After: they sit in the Forecourt."""
    npc(id, name, job, look, voice=voice, idle=idle, talk=[
        node(when={f'court_{court}': 'known', f'{home_ns}:resolution': 'unknown'}, text=[after, home[0]]),
        *[node(when={f'court_{court}': 'known', f'{home_ns}:resolution': v}, text=[after, t]) for v, t in zip(('keep', 'free', 'share'), home[1:])],
        node(when={f'worked_{court}': 'known'}, text=start, ask=[opt('I am ready. (Starts the fight)', do=[f'signal:enter_{court}']), opt('Show me that work again.', do=[f'signal:work_{court}']), opt('Not yet.')]),
        node(text=before, ask=[opt(f'{hour} (One minute of work)', do=[f'signal:work_{court}']), opt('Why do you fight people who come to help?', goto='why'), opt('Later.')]),
        node('why', text=['It cannot be put down. It can only be taken, by somebody strong enough.', 'If I gave it to a person who could not hold it, that person would break, and a lamp would go out.', 'So I shall do my very best to win. I am sorry about that.'], ask=[opt(f'{hour} (One minute of work)', do=[f'signal:work_{court}']), bye])])


from empty_throne_builds import HANNE, EDMUND, RUTH, WALTER, ABEL, DINAH  # noqa: E402
ruler('hanne', 'Hanne Brenn', 'the Hearth', HANNE, 'sky', 'Let me help with the village.', ['Mind the roofs. He does the roofs, I do the fires.', 'Twelve houses. It is only a model, but if one goes out here, one goes out there.', 'Do an hour with us. Then we will talk.'],
      ['Ten paces apart, that is the rule. He would pull me down, and I would draw the warmth out of him.', 'It is through that door. Mind the draught. I am the draught.'], 'buried_sun', 'I have been warm for a whole day. I keep checking.',
      ['There was a furnace, on the west line. I expect somebody has it.', 'Who is keeping the west furnace? ... Is it still an egg?', 'You let it go. Oh, good. Oh, that poor street.', 'It hums to an empty cradle? I will go and sit with it.'], ['(Her breath smokes.)', 'She hummed. She asked if I would mind one more fire.', 'Do not shake hands with me. It is not you.'], .9)
ruler('edmund', 'Edmund Pask', 'the Plumb', EDMUND, 'sky', 'I will hold some roofs down.', ['Do not lean on anything. It might be relying on you.', 'Everything you have ever put down has stayed there. That was me.', 'You will always lose two. So do we.'],
      ['I can go down a step. I cannot go up one. You will want to know that.', 'Do not be gentle. She worries when people are gentle.'], 'borrowed_moon', 'I am lying on the grass. It is holding me up, and not the other way round.',
      ['I drew the first lines for a moon. I would like to see if they are straight.', 'They kept my lines? Even the crooked one?', 'It went back? All of it? I measured that for nothing. Splendid.', 'Taking turns with a moon. Nobody thought of that in my day.'], ['(He leans forward, as if into wind.)', 'West half is down another finger this year.', 'Two of us used to be able to stand on this floor.'], .8)
ruler('ruth', 'Ruth Hallam', 'the Evening', RUTH, 'night', 'I will tuck a few of them in.', ['Shh. Forty beds and thirty-nine blankets.', 'One of them will lie awake tonight. It is usually the innkeeper. He never complains.', 'Take the left side.'],
      ['Through there, and quietly. If they wake, I have to go to them. I will always go to them.', 'I tell you that so that you know.'], 'sleeping_kingdom', '(She is asleep on the bench. She opens one eye.)',
      ['Is there still a light in that window?', 'Who is holding the lamp?', 'Is he up?', 'Whose turn is it tonight?'], ['Has somebody got the lamps?', 'I had a husband who could not whisper.', '(She counts beds with one finger.)'], 1.0)
ruler('walter', 'Walter Boyce', 'the Witness', WALTER, 'night', 'I will read for a while. Have a drink.', ['Penny, Rose. Penny, Rufus. Could you hold this list a moment?', 'If nobody says them, they have not been. So one says them.', 'Pinder, Maud. ... No, she is still about. Good.'],
      ['I stop for breath after every ninth name. I am telling you because she will not.', 'When I read yours, say "here". Nobody ever has.'], 'bone_orchard', 'I have stopped. Listen. Nothing happened.',
      ['I had a wheelbarrow, in an orchard. I left it in the rain.', 'Medlar still sets two cups? I shall have to tell her about the other one.', 'They let them sleep? Then I can stop at Z.', 'Somebody corrects the stories now. That is how you know they are listening.'], ['Hob, Annie. Hob, Thomas.', 'There is one name I do not have. She asked me to forget it. I kept the gap. Two short words.', '(He holds two fingers a little apart.)'], .85)
ruler('abel', 'Abel Latch', 'the Porter', ABEL, 'roads', 'I will take the post round.', ['Do come in. I would get up, but I have not managed to sit down yet.', 'Five letters, twelve doors. Every door goes somewhere useful. Never where you want.', 'The horn goes in a minute.'],
      ['It is over the bridge. It is always over the bridge.', 'Has anybody offered you a seat?'], 'last_migration', 'I walked here. And then I had arrived. I have been telling everybody.',
      ['There is a town. I could tell you every door. I took it off the map myself.', 'They are still walking? Then somebody still needs a door held.', 'They have gone home. To the third door past the well. I had the key.', 'Half and half. Yes. One of them should always know the way back.'], ['Everybody arrives except me. It is quite all right.', '(He looks at a chair. The chair moves a little.)', 'Six hundred steps. Six hundred and one.'], .9)
ruler('dinah', 'Dinah Cope', 'the Foremost', DINAH, 'roads', 'I will do the doors. You duck.', ['Hello! Mind the ... yes. That.', 'I am never allowed to do anything the same way twice. You get used to it. No, you do not!', 'Those are my letters. I only ever know the first line.'],
      ['I will shout what I am about to hit you with. It is only fair.', 'Believe me when I shout it. Abel, tell them to believe me.'], 'seventh_expedition', 'I made two cups of tea. The SAME. TWICE.',
      ['We were sure that we were right, you know. All of us. We had flags.', 'They are still in there, being careful? Oh, somebody go and be rude to them.', 'They took the note? Then Agnes knows. I must finish my letter.', 'Six hats and one table. I would have paid to see that.'], ['Ow. New one.', 'My repair broke his town. I have not found the way to say it yet.', '"Dear all, I have arrived safely." And then what?'], 1.1)
for court, pair in (('sky', ('hanne', 'edmund')), ('night', ('ruth', 'walter')), ('roads', ('abel', 'dinah'))):
    change({f'court_{court}': 'known'}, [move(n, f'point:bench_{n}') for n in pair])

# --- those who come along: guests with the faces of people you know ----------------------------------------------------
def guest(id, name, job, look, kept, freed, shared, ns, voice=1.0, idle=()):
    npc(id, name, job, look, voice=voice, idle=list(idle) or [shared], talk=[node(when={'draft': 'seen', 'ending': 'unknown', f'{ns}:resolution': v}, text=[t]) for v, t in (('keep', kept), ('free', freed), ('share', shared))] + [node(text=['I thought I would walk with you.', list(idle)[0] if idle else 'It is a long way to go alone.'])])


guest('guest_warmth', 'Oda Brenn', 'has brought soup', person('#d9a07a', '#6a4030', '#b5563a', '#4a3a38', style='apron', hair_style='bun'), 'The stove is lit. Somebody pays for it, and it works. Sit down, I would say.', 'We lost the big fire and lit a hundred small ones. Pull those pegs out.', 'Children on six streets, taking turns. Put my name on that paper.', 'buried_sun', .95, ['It is only soup. You have not eaten.'])
guest('guest_passage', 'Gerda of Drum Hill', 'leads the line', person('#b98a6a', '#c9c9c9', '#7f6a4a', '#5a4a34', style='coat', hair_style='long', age='old'), 'A line needs one at the front. It is a good chair.', 'We put our packs down. You could too. Pull the pegs.', 'Half of us walk, half of us keep the windows lit. Sign the page.', 'last_migration', .85, ['Do not look back. ... Oh, look back. It is a nice view.'])
guest('guest_rest', 'Mabel Lamb', 'matron, off duty', person('#e2c4b0', '#8a6a4a', '#8a5a9a', '#54406a', style='dress', hair_style='bun', hat='cap'), 'Somebody has to sit up. I did. It can be done.', 'He woke, and the roof fell in, and it was a lovely morning. Open the door.', 'We pass the lamp at ten. Nobody drops it. The page.', 'sleeping_kingdom', 1.05, ['I have my slippers on. I did not have time.'])
guest('guest_memory', 'Medlar Boyce', 'sets two cups', person('#c99a78', '#8a8478', '#6f8a5a', '#4a4438', style='coat', hair_style='beard', age='old'), 'They remember because somebody listens. The chair, then.', 'We let them sleep, and the wheat came up. Open the door.', 'A fire, and somebody to say "no, it was a Tuesday". The page.', 'bone_orchard', .8, ['I brought both cups. I do not know why.'])
guest('guest_weight', 'Hale One', 'came in a chair on wheels', person('#e2c9b0', '#e6e3dc', '#2b3040', '#1f2330', style='uniform', age='old', hair_style='bun'), 'Somebody signs for the weight. I always have. Chair.', 'We gave it back to the ounce. Pegs out, I say.', 'There is a pen on a string. Anybody may use it. The page.', 'borrowed_moon', .9, ['I have weighed this floor. There is nothing to it.'])
guest('guest_daring', 'Tib', 'speaks for six peoples, today', person('#8a6248', '#1e1a18', '#c9702a', '#3b4a5a', style='coat', hat='cap'), 'Six at six wheels, and it holds. One at one, I do not know. Maybe.', 'We put the note in the box and walked out. Same here. Pegs.', 'I asked all six. They argued until eleven. Then they said: the page.', 'seventh_expedition', 1.2, ['I am wearing all the hats. It is easier than choosing.'])
guest('guest_renewal', 'Hopestill Wray', 'speaks for the Ringers', person('#efd8c8', '#c9a27a', '#f4f1e8', '#c9c4b0', style='dress', hair_style='long'), 'Nothing ends, and they are kind about it. Sit, if you must.', 'Things can end. So things can begin. Open the door.', 'One street an evening. We say goodbye properly. The page.', 'false_heaven', 1.0, ['I have not walked this far in six hundred years.'])
npc('guest_jot', 'Jot', '(draws you, a bit too tall)', [P('body', (0, 5, 0), [B((-4, 0, -3), (8, 9, 6), '#f4f1e8', 'chalk'), B((-2, 5, -3.5), (1, 2, 1), '#2f5d8c', 'plain'), B((1, 5, -3.5), (1, 2, 1), '#2f5d8c', 'plain')], role='body'), P('leg_l', (-2, 5, 0), [B((-1, -5, -1), (2, 5, 2), '#2f5d8c', 'chalk')], role='leg'), P('leg_r', (2, 5, 0), [B((-1, -5, -1), (2, 5, 2), '#2f5d8c', 'chalk')], role='leg'), P('arm_r', (4, 11, 0), [B((0, -6, -1), (2, 6, 2), '#f4f1e8', 'chalk')], role='arm')], voice=1.8, idle=['(draws a chair with nobody on it)', '(draws you, and a lot of people behind you)', '(rubs out the last knot and looks up)'])
npc('guest_crane', 'Auditor Crane', 'no instructions', person('#d9cfc4', '#6a645c', '#f4f1e8', '#3a3a44', style='coat', hair_style='short'), voice=.85, idle=['I have no instructions.', 'I am told there is soup.', '(He brushes white dust from his left shoulder.)'])
TOLLY = person('#d8b095', '#c9c4b8', '#4a6a8a', '#5a4a3a', style='coat', hair_style='bun', extra=[P('flowers', (3, 21, -3), [B((-1, 0, -1), (3, 2, 1), '#e8a0b0', 'plain'), B((0, -3, -.6), (1, 3, .6), '#4f7f5f', 'plain')], parent='body', role='body'), P('satchel', (-7, 13, 0), [B((-2, -4, -3), (3, 7, 7), '#7a5233', 'cloth')], parent='body', role='sway')])
npc('guest_tolly', 'Tolly Rule', 'cartographer', TOLLY, voice=.95, idle=['(She hums. Seven notes.)', 'That\'s my bench. You\'ve moved the vice.', 'Take your time. I took forty years.'],
    talk=[node(when=ended(['inherit', 'destroy']), text=['The page is still good, you know. It does not go off.', 'Nine names, and you can put that down.']),
          node(when={'draft': 'seen', 'ending': 'unknown'}, text=['It is a nice plain chair. I was pleased with it.', 'Do not pick the one you think I would like. I have been wrong for six hundred years.'], ask=[opt('Can I change my mind later?', goto='later'), opt('What would you do?', goto='you'), opt('What about the worlds I never reached?', goto='roads'), opt('I need a moment.')]),
          node('later', text=['The chair and the pegs, yes. Bring nine names on the Page, and I will undo either.', 'Not the white door. What goes through there does not come back, and the Page is only paper then.', 'You may also go away first and collect the names. I will be here.']),
          node('you', text=['Ask somebody. That is what I would do. I never did.']),
          node('roads', text=['Then they will still be there when you go. That is what is nice about places.', 'The roads are drawn. You only have to walk them.']),
          node(text=['Hello, dear. I know exactly who you are.'])])
npc('guest_inch', 'Inch', 'a very old dog', quad('#a08a6a', '#e8dcc8', length=12, height=8, leg=7, head='dog'), voice=.7, idle=['(thumps his tail, once)', '(leans on your leg)'])
npc('guest_curator', 'The Curator', 'in her outdoor shoes', person('#d8b095', '#c9c9c9', '#3a4a5a', '#2b2a28', style='coat', hair_style='bun', age='old'), voice=1.0, idle=['There is an h in it.', 'I used to know how this one ends. It is a great relief.'])
npc('guest_nettie', 'Nettie Odel', 'nine, labels things', person('#e2c0a4', '#a8683a', '#c79a4a', '#54709a', style='dress', age='child', hair_style='long'), voice=1.6, idle=['"String. Was importent."', 'Button. Dont know wich coat.', 'Do not touch that one. I haven\'t labelled it.'])

# --- the main quest ---------------------------------------------------------------------------------------------------
COURT = dict(sky=('Court of Sky, east of the great throne', 'hanne', 'Hanne or Edmund', 'Hanne and Edmund'), night=('Court of Night, behind the great throne', 'ruth', 'Ruth or Walter', 'Ruth and Walter'), roads=('Court of Roads, west of the great throne', 'abel', 'Abel or Dinah', 'Abel and Dinah'))
def hour(nth, court, text, **k):
    place, who, either, _ = COURT[court]
    return step(f'hour_{court}', f'{text} Go to the {place}. Right click {either} and help them with their work. It takes one minute', f'fact:{nth}_hour=yes', pin=who, **k)
def win(nth, court, *when):
    """when: which of these has to be so: 'worked' an hour there, 'open' not won yet. The last one of a quest has none, so that no quest ends without its court."""
    _, who, either, both = COURT[court]
    return step(f'win_{court}', f'Eat and repair your gear first. Then right click {either} again and say that you are ready. You fight {both}, two bosses at once', f'fact:{nth}_court=yes', pin=who, when={k: v for w, k, v in (('worked', f'worked_{court}', 'known'), ('open', f'court_{court}', 'unknown')) if w in when})


quest('take_a_number', 'Take a Number', giver='maud', why='Someone here is expecting you.', steps=[
    step('maud', 'Right click Maud Pinder, the usher at the gate. She gives you a number. You do not have to queue', 'talk:maud', pin='maud', done=['give:ticket_212']),
    step('nora', 'Go to the green tent and right click Nora Stagg. She ties a cord to your belt', 'talk:nora', pin='nora', done=['give:knotted_cord', 'flag:cord']),
    step('teapot', 'Wait until the teapot rings. Then crouch (hold Shift) and stand still for two seconds. Do this three times. It works everywhere in this realm', 'signal:teapot*3', pin='teapot'),
    step('thanks', 'Go back to Nora Stagg in the green tent. She has material for a better weapon', 'talk:nora', pin='nora')], reward=['gate_loaf*2', 'waiting_tea*2', 'seal_of_office*2', 'thank_you_note', 'gilt_lead*8', 'xp:200',
      'say:Nora has packed two Seals of Office, a Thank-you Note and eight Gilt Lead. That is one good weapon at the forge in the Workshop. Your Gate Key takes you there.'], then='first_court')
quest('first_court', 'They Will See You Now', why='Six people are holding up everything. Nobody has ever relieved them.', steps=[
    hour('first', 'sky', 'There are three courts, and you may take them in any order. Start here:'),
    win('first', 'night', 'worked'), win('first', 'roads', 'worked'), win('first', 'sky')], reward=['gilt_lead*6', 'xp:500', 'say:The museum plate under the dome now says "Tonight".'], then='doors_shut')
quest('doors_shut', 'The Doors Are Shut', giver='lisle_steward', why='If you fail, everything ends. He is not wrong.', steps=[
    step('lisle', 'The palace doors are shut. Right click Gilbert Lisle in the front hall, beside the arrival', 'talk:lisle_steward', pin='lisle_steward'),
    step('move', 'Right click Lisle again and tell him to open the doors. That starts a fight. Beat him', 'boss:lisle', pin='front_hall'),
    hour('second', 'night', 'The second court.', when={'court_night': 'unknown'}),
    hour('second', 'sky', 'The second court.', when={'court_night': 'known', 'court_sky': 'unknown'}),
    win('second', 'sky', 'worked', 'open'), win('second', 'roads', 'worked', 'open'), win('second', 'night')], reward=['thank_you_note', 'gilt_lead*6', 'xp:600'], then='last_court')
quest('last_court', 'They Cannot Let You Win', why='Every one of them wants the other to be allowed to stop first.', steps=[
    *[hour('third', c, 'The last court.', when={f'court_{c}': 'unknown'}) for c in ('roads', 'night', 'sky')],
    win('third', 'sky', 'open'), win('third', 'night', 'open'), win('third', 'roads'),
    step('phyllis', 'Go to the Lamp House and right click Phyllis Gray. Ask her what the chair does to a person', 'talk:phyllis', pin='lamp_house')], reward=['seal_of_office', 'gilt_lead*4', 'xp:700'], then='two_chairs')
quest('two_chairs', 'Two Chairs', why='Everybody should go home first.', steps=[
    step('home', 'Go home once before the last climb: use your Gate Key, or the gate behind the arrival. In the Workshop, walk to the chair by the stove', 'signal:been_home', pin='workshop:stove', done=['say:One arm is worn smooth. She made two.']),
    step('gate', 'Come back to the Empty Throne with food and your best gear. Walk to the foot of the great stair, straight ahead of the arrival', 'visit:margin_gate', pin='margin_gate')], reward=['seal_of_office', 'gilt_lead*8', 'coronation_cake', 'waiting_tea*3', 'xp:300'], then='the_chair')
quest('the_chair', 'The Empty Throne', why='Somebody has to keep a world going. Who?', steps=[
    step('walk', 'Climb the great stair to the chair. When a red line shows on the stair, step out of it: rolled paper comes down there', 'visit:the_chair', pin='the_chair'),
    step('draft', 'Beat the First Draft, the chalk figure behind the chair. If you fall, your friends put you back on your feet. At the very end, stop hitting and right click your friends', 'boss:first_draft', pin='the_chair'),
    step('listen', 'Stay by the chair and listen. Somebody comes up the stair. It takes about three minutes', 'fact:draft=seen', pin='the_chair'),
    step('decide', 'Choose an ending: right click the chair, the white door, the three pegs or the Page. Only the white door is final. You may leave first and come back', 'vote:ending', pin='the_chair')], reward=['seal_of_office*2', 'xp:1500', 'flag:ability_go_halves', 'resident:phyllis'], then='the_page')
EVERY = {f'empty_throne:signed_{d}': 'yes' for d in DUTIES}
vote('ending', 'The chair is empty. What now?', fact='resolution',
     keep=choice('Inherit the throne', 'You carry all nine. Everyone is safe tonight. Nine signatures can still change it later.', 'You. You will wear out, as she did.'),
     free=choice('Release the gods', 'The Hands begin again. This world ends gently. Everyone you have ever done something for comes with you.', 'Everything that stays behind. This is final: no other ending is possible after it.'),
     share=choice('Destroy the throne', 'Nobody carries anything for anybody. Nine signatures can still change it later.', 'The worlds you Kept, and those you never reached. They cannot stand alone.'),
     fourth=dict(choice('Complete the work', 'Nine worlds, nine signatures. Each takes up its own duty again, by choice.', 'Everybody, a little, for ever, starting tomorrow.'), when=EVERY),
     do=dict(keep=['set:ending=inherit'], free=['set:ending=release'], share=['set:ending=destroy'], fourth=['set:ending=complete']))

# --- the Page ---------------------------------------------------------------------------------------------------------
WORLDS = dict(buried_sun='the Buried Sun', last_migration='the Last Migration', sleeping_kingdom='the Sleeping Kingdom', bone_orchard='the Bone Orchard', borrowed_moon='the Borrowed Moon', seventh_expedition='the Seventh Expedition', false_heaven='the False Heaven', museum='the Museum of Tomorrow', workshop='the Workshop')
SIGN = dict(
    warmth=('buried_sun:oda', 'Oda Brenn', ('Bring Pell a bell, so that something can knock back. Phyllis in the Lamp House sells one', 'bring:bell*1>buried_sun:pell'), ('Bring Pell six lanterns for Sixth Street', 'bring:lantern*6>buried_sun:pell')),
    passage=('last_migration:gerda', 'Gerda of Drum Hill', ('Bring Marl three loaves of bread, for one evening off the line', 'bring:bread*3>last_migration:marl'), ('Bring Rolf three lanterns, so that three families can see the house from the road', 'bring:lantern*3>last_migration:rolf')),
    rest=('sleeping_kingdom:mabel', 'Mabel Lamb', ('Right click Barnaby and ask him to sit in the king\'s chair for one night', 'talk:sleeping_kingdom:barnaby'), ('Have breakfast with Cuthbert: bring him a cake', 'bring:cake*1>sleeping_kingdom:cuthbert_up')),
    memory=('bone_orchard:medlar', 'Medlar Boyce', ('Bring Teasel a Visitor\'s Chair, so that she can get off her crate. Craft it from five oak planks and two sticks', 'bring:visitor_chair*1>bone_orchard:teasel'), ('Bring Candlemas an oak sapling for Snowdrop', 'bring:oak_sapling*1>bone_orchard:candlemas')),
    weight=('borrowed_moon:registrar', 'Hale One', ('Right click Joss and ask for a real signature for the last square', 'talk:borrowed_moon:joss'), ('Bring Corr six sweet berries, so that the children come down from the filing tower. Bess in the green tent sells them', 'bring:sweet_berries*6>borrowed_moon:corr')),
    daring=('seventh_expedition:tib', 'Tib', ('Bring Birdie a pickled pear. Bess in the green tent of the Empty Throne sells one', 'bring:pickled_pear*1>seventh_expedition:birdie'), ('Right click Marta at the forge in Firstmark. Ask whether anybody still knows Agnes\'s people', 'talk:firstmark:marta')),
    renewal=('false_heaven:hopestill', 'Hopestill Wray', ('Bring Comfort a handbell. Patience Orme in the False Heaven sells one', 'bring:false_heaven:handbell*1>false_heaven:comfort'), ('Bring Hopestill eight candles for the names in Bell Street', 'bring:candle*8>false_heaven:hopestill')),
    foresight=('museum:curator', 'the Curator', ('Right click the Night Porter in the museum and ask him to mind her desk for one evening', 'talk:museum:night_porter'), ('Do a day of Marta\'s work: bring twelve iron ingots to her forge in Firstmark', 'bring:iron_ingot*12>firstmark:marta')),
    making=('workshop:jot', 'Jot', ('Bring Jot three sticks of chalk, to finish one of the cellar\'s creatures together. Tolly in Firstmark sells chalk', 'bring:chalk_stick*3>workshop:jot'), ('Bring Jot a pumpkin pie for the one who left', 'bring:pumpkin_pie*1>workshop:jot')))
quest('the_page', 'Nine Lines', cat='mastery', why='One of the four endings needs nine signatures, one from each world. Finish the story of a world first, then its signer tells you what they want. There is no hurry: only the white door at the end closes this way for good.', steps=[
    *[step(d, f'{d.capitalize()}: get the signature of {SIGN[d][1]} in {WORLDS[DUTIES[d]]}', f'fact:signed_{d}=yes', pin=SIGN[d][0], any=True) for d in DUTIES],
    step('wait', 'You have all nine signatures, so the fourth ending is open. Climb the great stair to the chair and choose', 'fact:ending=known', pin='the_chair', when={'ending': 'unknown'}),
    step('chair', 'You have all nine signatures. Climb the great stair and right click the chair. Then nobody has to carry it alone, and the fourth ending begins', 'fact:ending=complete', pin='the_chair', when={'ending': 'inherit'}),
    step('stand', 'You have all nine signatures. Climb the great stair and right click the stand with the Page, beside the place where the chair was. The fourth ending begins', 'fact:ending=complete', pin='choice_page', when={'ending': 'destroy'}),
    step('lay', 'You have all nine signatures, but the white door was final. Climb the great stair and right click the empty chair to lay the Page on it', 'signal:laid', pin='the_chair', when={'ending': 'release'})], reward=['thank_you_note*3', 'gilt_lead*8', 'xp:1500'])
SIGNED = dict(warmth='Fifth Street does Tuesdays already. Put us down for Tuesdays.', passage='I walk in front on odd days. Write that. Odd days.', rest='Is that all it is? A list? ... I could sleep, with a list.', memory='Write it large, please. I shall want to read it again and not know why.',
              weight='In triplicate. No. Once will do. Look at that, once will do.', daring='What if my hand shakes? ... It shook. It still counts.', renewal='I have only ever knitted for people. This is quicker. I like it.',
              foresight='She hesitates for a long time. Then she writes: Nettie Odel.', making='Jot draws a very small chair, and a second one beside it.')
# Before they sign, and on the way there. The Curator, the Night Porter and Jot have theirs in their own talk.
WORDS = dict(
    warmth=['Another sheet with lines on it. We had one for the night watch.', 'Hold it flat. My hands are warm, the ink will run.'],
    passage=['Nobody walks at the front of this line? Then it is not a line, it is a list.', 'Give it here. I count, you hold.'],
    rest=['Is it long? I have only just sat down.', 'Oh. It is one line.'],
    memory=['My name? I know it on most days.', 'Show me where. And tell me again what for.'],
    weight=['One sheet. No copies, no seal, no number.', 'I do not know how to sign a thing that weighs nothing. Show me.'],
    daring=['The back is mine? Only mine?', 'The front took six peoples and a very large pen. Hold it still, please.'],
    renewal=['I have picked names for six hundred years. I have not written down my own for as long.', 'Hold the needles a moment.'])
ASKED = {'talk:sleeping_kingdom:barnaby': ['His chair? For a whole night?', 'I am a colonel in there. I suppose a colonel can sit in a chair.'],
         'talk:borrowed_moon:joss': ['A real one? With my own name in it?', 'I have signed for sixty years with a stamp. Give me the pen, I will shut the gate after.'],
         'talk:firstmark:marta': ['Agnes? There is an Agnes in the old shoeing book. One mare, paid in bread. *CLANG*', 'I will ask in the market. Somebody always knows somebody.'],
         'bring:bell*1>buried_sun:pell': ['If I ring it here, it knocks back. Listen.', 'Once for yes. Twice for good night.'],
         'bring:lantern*6>buried_sun:pell': ['Six! I will hang mine the lowest, so that I can reach it.', 'The snow is going to look orange.'],
         'bring:bread*3>last_migration:marl': ['Still warm? Then tonight I am off the line, dear, and so are you.', 'The end piece is mine.'],
         'bring:lantern*3>last_migration:rolf': ['Three! One in the cellar, one on the stair, one on the roof.', 'Now nobody can walk past. I would have. I have walked past everything.'],
         'bring:cake*1>sleeping_kingdom:cuthbert_up': ["Cake. For breakfast. I've laid two places, so that is right for once.", 'Sit. You are the other place.'],
         'bring:visitor_chair*1>bone_orchard:teasel': ["It's got a back. A step hasn't got a back.", "I can see right into the big pot from here. ... It's done."],
         'bring:oak_sapling*1>bone_orchard:candlemas': ['An oak. She climbed everything, you know. It will have to hurry.', "I'll put it where the wheat stops. Now go, please. Thank you."],
         'bring:sweet_berries*6>borrowed_moon:corr': ['Berries? Real ones, from down there?', 'Listen. Feet on the stairs. They have not come down for anything since we moved in.'],
         'bring:pickled_pear*1>seventh_expedition:birdie': ['A pear. In vinegar. Who does that to a pear?', "Give me the fork. I said it was the first thing I'd do."],
         'bring:false_heaven:handbell*1>false_heaven:comfort': ['(She rings it once, very softly, and pats the bed.)', 'There. Now he can find me, however slowly he walks.'],
         'bring:iron_ingot*12>firstmark:marta': ['Twelve, and square. *CLANG* That was my whole day.', 'I do not know what people do with a free one. I will sweep.']}
for d, (who, name, keep, free) in SIGN.items():
    ns = DUTIES[d]
    quest(f'sign_{d}', f'{d.capitalize()}, signed', cat='world', why=f'{name} would like one thing put right first. The signature counts for the fourth ending.', needs=settled(ns), steps=[
        step('keep', keep[0], keep[1], when={f'{ns}:resolution': 'keep'}, words=ASKED.get(keep[1], [])), step('free', free[0], free[1], when={f'{ns}:resolution': 'free'}, words=ASKED.get(free[1], [])),
        step('sign', f'Go to {WORLDS[ns]} and right click {name}, who signs the Page', f'talk:{who}', done=[f'set:signed_{d}=yes', 'popup:SIGNED!', f'say:{SIGNED[d]}'], words=WORDS.get(d, []))], reward=['thank_you_note', 'xp:300'])

# --- side quests ------------------------------------------------------------------------------------------------------
quest('what_question', 'What Was the Question?', cat='world', giver='arthur', why='She stood in line for sixty years.', steps=[
    step('find', 'Go into the pit of the Dead Letter Office and walk to the other half of the ticket. The Arrears, a boss made of letters, sleeps right beside it', 'visit:grandmothers_ticket', pin='grandmothers_ticket', done=['give:ticket_half', 'say:"Is there something I can do?" There are hundreds like it.']),
    step('tell', 'Bring the half ticket to Arthur Cutts in the queue at the arrival', 'bring:ticket_half*1>arthur', pin='arthur')], reward=['number_212', 'thank_you_note', 'xp:400'])
PAINT = ['unknown', 'inherit', 'release', 'destroy']   # Complete turns the Margin into parquet
quest('green_paint', 'Green Paint', cat='world', giver='basil', why='It is only paint.', steps=[step('paint', 'Take Basil\'s Other Brush in your hand and right click the white paper ground beside him. Paint 12 blocks', 'signal:painted*12', pin='basil', when={'ending': PAINT}), step('basil', 'Right click Basil and show him', 'talk:basil', pin='basil', when={'ending': PAINT}),
    step('tea', 'There is a floor over the Margin now. Bring Basil a cup of Waiting-room Tea. Bess and Mrs Threlfall sell it', 'bring:waiting_tea*1>basil', pin='basil', when={'ending': 'complete'})], reward=['gilt_lead*5', 'dock_soup*2', 'xp:350'])
# The knots are given away in the last fight. Only an heir gets them back, so no quest counts calls after it.
quest('hour_off', 'An Hour Off', cat='world', giver='nora', why='They sleep, or stare, or eat something.', steps=[step('answer', 'Answer five calls in this realm: when a knot on your cord rings, crouch (hold Shift) and stand still for two seconds. They ring by themselves, more often in a fight', 'signal:answered*5', when={'draft': 'unknown'}),
    step('sit', 'Take an hour off yourself. Right click any Visitor\'s Chair in this realm', 'signal:sat', when={'draft': 'known'}), step('nora', 'Go back to Nora in the green tent and right click her', 'talk:nora', pin='nora')], reward=['noras_corner', 'gilt_lead*4', 'xp:400'])
quest('hold_this', 'Hold This', cat='class', giver='nora', why='The last thing there is to learn.', steps=[
    step('hold', 'Answer three calls while you fight: when a knot rings, crouch (hold Shift) and stand still for a moment. Any enemy in this realm counts', 'signal:answered_fighting*3', pin='relief_ring', any=True, when={'draft': 'unknown'}), step('eleventh', 'Beat the Eleventh Challenger in the Relief Yard', 'boss:eleventh', pin='relief_ring', any=True)], reward=['flag:final_technique', 'gilt_lead*8', 'xp:600'])
quest('nine_chairs', 'Nine Chairs', cat='discovery', why='One for each duty. She must have hoped.', steps=[step('sit', 'Right click nine different Visitor\'s Chairs in this realm. They stand at the arrival, in the front hall, in the courts and in the Theatre. Your own count too: five oak planks and two sticks make two', 'signal:sat*9')], reward=['edmunds_plumb', 'xp:350'])
quest('things_from_home', 'Things From Home', cat='discovery', giver='nora', why='Each ruler stops for one thing from home. Have it with you when you fight them, and the fight starts easier.', steps=[
    step('coat', 'For Hanne: ask Oda in the Buried Sun about a coat with 24 buttons', 'talk:buried_sun:oda', done=['give:hannes_coat', 'say:Twenty-four buttons. My mother sewed on the last one.'], any=True, when=settled('buried_sun'), words=['With twenty-four buttons? That hangs behind the furnace door.', 'Hanne left it when she went up to help for a week. She will be cold by now.']),
    step('slip', 'For Edmund: ask the Registrar on the Borrowed Moon for an old loan slip', 'talk:borrowed_moon:registrar', done=['give:returned_slip', 'say:Returned, it says. In her own hand. He never believed it.'], any=True, when=settled('borrowed_moon'), words=['An old slip? Which one? He had only one loan in his life, and he never slept over it.', 'It came back this morning. Nobody had told him.']),
    step('note', 'For Ruth: ask Mabel in the Sleeping Kingdom whether Osbert ever wrote anything down', 'talk:sleeping_kingdom:mabel', done=['give:osberts_note', 'say:One line. He says: leave the first row lit.'], any=True, when=settled('sleeping_kingdom'), words=['Osbert? He was no writer. ... One line, once. It is still pinned to the lamp.', 'It must be for his wife. I never knew where to send it.']),
    step('cup', 'For Walter: ask Medlar in the Bone Orchard for the second cup', 'talk:bone_orchard:medlar', done=['give:second_cup', 'say:I always set two. I thought that was my age.'], any=True, when=settled('bone_orchard'), words=['The second cup? It is always here. I wash it every evening, and nobody has used it.', 'Take it to somebody who is thirsty.']),
    step('key', 'For Abel: ask Gerda of the Last Migration for any house key', 'talk:last_migration:gerda', done=['give:bide_key', 'say:Any key? Take this. The house moves, the key does not mind.'], any=True, when=settled('last_migration'), words=['Any key? You are the first who ever asked for any.', 'This one opens the third door past the well. Nobody has lived there since we walked.']),
    step('letter', 'For Dinah: ask Tib of the Seventh Expedition what is in the letterbox', 'talk:seventh_expedition:tib', done=['give:agnes_letter', 'say:It was in the box. It has been in the box the whole time.'], any=True, when=settled('seventh_expedition'), words=['Everybody asks what might come into that box. Nobody asks what is waiting to go out.', "There is one, in Agnes's hand. No street, only a name. You go further than the post does."])], reward=['thank_you_note*2', 'xp:400'])
quest('both_at_once', 'Both at Once', cat='mastery', why='So that nobody has to carry both.', steps=[step('both', 'Beat both rulers of a court within ten seconds of each other. Bring both down to little health first. To fight them again, right click the Visitors\' Bell at the door of a court you have won', 'signal:both_at_once', pin='bell_sky')], reward=['seal_of_office', 'xp:600'])
quest('understudy', 'Tonight: All Six', cat='world', giver='harold', why='It got ambitious.', steps=[step('show', 'Go into the Theatre and beat the Understudy, a puppet that plays all six rulers', 'boss:understudy', pin='puppet_theatre')], reward=['gilt_lead*6', 'thank_you_note', 'xp:400'])
quest('arrears', 'Second Post', cat='world', giver='threlfall', why='They wrote. All of them.', steps=[step('post', 'Go into the pit of the Dead Letter Office and beat the Arrears, a boss made of letters', 'boss:arrears', pin='dead_letters'), step('tell', 'Go back to Mrs Threlfall in the queue and right click her', 'talk:threlfall', pin='threlfall')], reward=['gilt_lead*6', 'coin*20', 'xp:400'])
quest('coach', 'Do Get In', cat='world', giver='harold', why='Derek is very comfortable.', steps=[step('sedan', 'Go to the Coach House and beat the Empty Sedan', 'boss:sedan', pin='coach_house')], reward=['livery_cloth*8', 'gilt_lead*4', 'xp:400'])

# --- what changes afterwards ------------------------------------------------------------------------------------------
for ns in ('buried_sun', 'last_migration', 'sleeping_kingdom', 'bone_orchard', 'borrowed_moon', 'seventh_expedition', 'false_heaven', 'museum', 'workshop'):
    for v in ('keep', 'free', 'share'): change({f'{ns}:resolution': v}, [put(f'lamp_{ns}', f'lamp_{ns}_{v}')])
for v in ('keep', 'free', 'share'): change({'overworld:road': v}, [put('lamp_firstmark', f'lamp_firstmark_{v}')])
change(ended('inherit'), [skylook(sky(day=False, time=18000, fog='#2c2a55', sky='#0f1430', haze='#c9a050', aurora=('#ffd98a', '#c9a050'), stars=True, light=.5, sun=False, fog_near=260, fog_far=900)), stop_spawn('backlog'), swap('gatehouse', {'petition_heap': 'queue_daisy'})])
change(ended('release'), [skylook(sky(day=True, time=1000, fog='#dfe9d8', sky='#a9cfe0', light=.5, fog_near=280, fog_far=1000)), stop_spawn('backlog'), stop_spawn('kneeler'), stop_spawn('errand'), swap('gatehouse', {'petition_heap': 'evening_poppy', 'rope_post': 'patience_dock', 'wine_carpet': 'moss_carpet'}), swap('chair_hall', {'chalk_line': 'azalea_leaves[persistent=true]'})])
change(ended('destroy'), [skylook(sky(day=False, time=13200, fog='#3a3038', sky='#1c1830', haze='#8a4a3a', stars=True, light=.42, sun=False, fog_near=240, fog_far=800)), stop_spawn('errand'), swap('gatehouse', {'petition_heap': 'air', 'rope_post': 'queue_daisy'}), swap('chair_hall', {'plain_chair': 'petition_heap'})])
change(ended('complete'), [skylook(sky(day=True, time=23300, fog='#f6cf9a', sky='#8fb0d8', light=.5, haze='#ffb487', fog_near=280, fog_far=1000)), stop_spawn('backlog'), stop_spawn('kneeler'), swap('gatehouse', {'petition_heap': 'potted_dandelion', 'rope_post': 'visitor_chair'}), swap('chair_hall', {'chalk_line': 'gilt_moulding', 'margin_paper': 'waxed_parquet'})])
# seen from the first stone: what became of ten thousand windows
change(ended('inherit'), [swap('chair_hall', {'dark_window': 'lit_window', 'dust_sheet': 'air'})])
change(ended('release'), [swap('chair_hall', {'lit_window': 'flowering_azalea_leaves[persistent=true]', 'dark_window': 'azalea_leaves[persistent=true]', 'wine_cloth': 'moss_block', 'dust_sheet': 'air'}), swap('gatehouse', {'lit_window': 'flowering_azalea_leaves[persistent=true]'})])
change(ended('destroy'), [swap('chair_hall', {'lit_window': 'dark_window', 'rose_window': 'dark_window', 'dust_sheet': 'air'})])
change(ended('complete'), [swap('chair_hall', {'dark_window': 'lit_window', 'dust_sheet': 'air'}), swap('gatehouse', {'dark_window': 'lit_window'}), *[swap(f'court_{c}', {'dark_window': 'lit_window'}) for c in ('sky', 'night', 'roads')]])
