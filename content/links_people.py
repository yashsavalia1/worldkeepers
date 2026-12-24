from wk import *

WORLDS = ['museum', 'workshop', 'buried_sun', 'last_migration', 'sleeping_kingdom', 'bone_orchard', 'borrowed_moon', 'seventh_expedition', 'false_heaven']
BIG = WORLDS[2:]
AT = {}
NOBODY = [P('body', (0, 0, 0), [B((-1, 0, -1), (2, 2, 2), '#ffffff')])]  # carries lines or goods for others, never stands anywhere


def at(who, *nodes):
    """Lines for somebody who lives in another world. Links.java puts them into that person's talk."""
    AT.setdefault(who, []).extend(nodes)


def ends(who, quest_, step_, fact, reply, take=[], **say):
    """The same step told four ways. before = nothing is decided there yet."""
    for k in ('keep', 'free', 'share', 'before'):
        when = {f'quest:{quest_}': f'step:{step_}'}
        if k != 'before': when[fact] = k
        at(who, node(when=when, text=say[k], ask=[opt(reply, do=[*take, f'signal:{quest_}_{step_}'])]))


def hint(who, quest_, known, text, yes):
    """The other end of a link: offered once by somebody who lives there, after that by the travellers."""
    at(who, node(when={f'quest:{quest_}': 'new', f'flag:heard_{quest_}': False, **{f'{w}:resolution': 'known' for w in known}}, text=text,
                 ask=[opt(yes, do=[f'flag:heard_{quest_}', f'start:{quest_}']), opt('Not today.', do=[f'flag:heard_{quest_}'])]))


# --- what to do next --------------------------------------------------------------------------------------------------
def on(w): return {f'{w}:gate': 'open', f'{w}:resolution': 'unknown'}


# A page shows the first four that are true: what moves the story, then the newest worlds.
NEXT = [
    ('two_accounts', 'I have two Accounts. Now what?', {'quest:workshop:side_by_side': 'active'}, ['Lay them side by side on the drafting table in the workshop.', 'That is all. Paper likes company.']),
    ('two_testimonies', 'I have two Testimonies. Now what?', {'quest:museum:bay_eleven': 'active'}, ['Bay eleven, in the museum. Bring both.', 'And bring the Curator a chair.']),
    ('road', 'Where does the old road go?', {'museum:gate': 'unknown'}, ['It has grown a mile nobody paid for.', 'Walk it until it gives up, and then keep walking. There is a porch at the end.']),
    ('door', 'What is there to see in the museum?', {'museum:gate': 'open', 'workshop:gate': 'unknown'}, ['A door that nobody finished. Talk to the Curator, and mind the rope.', 'She will run out of reasons to stop you.']),
    ('forge', 'What does one do in a workshop?', {'workshop:gate': 'open', 'buried_sun:gate': 'unknown'}, ['There is a cold forge in it. Light that first.', 'Three gates are hanging about, waiting for somebody with tools.']),
    ('ninth', 'What is left to do in Everwell?', {'false_heaven:resolution': 'known', 'empty_throne:gate': 'unknown'}, ['There is a room up there that is not on the plan. The ninth.', 'People who leave a room off a plan had a reason. Go and look.']),
    ('stair', 'What is up that last stair?', {'empty_throne:gate': 'open', 'empty_throne:ending': 'unknown'}, ['A queue. Take a number.', 'Whatever they tell you, it is your turn.']),
    ('false_heaven', 'How are things in Everwell?', on('false_heaven'), ['Very white, very tidy, and nobody is in a hurry.', 'There is a woman weeding at the gate. Patience Orme. Begin with her.']),
    ('bone_orchard', 'How are things in the orchard?', on('bone_orchard'), ['There is a heel in a woman’s beans. A big one.', 'Medlar Boyce. Do what she says and stay off the peas.']),
    ('borrowed_moon', 'How are things on the moon?', on('borrowed_moon'), ['Somebody borrows bits of the world up there, and writes receipts.', 'Look for Ines, at Returns. It is upstairs. There are no stairs.']),
    ('seventh_expedition', 'How are things in the Yard?', on('seventh_expedition'), ['Six towns, six wheels, and not one handshake between them.', 'Tib keeps the scales in the middle. Start there.']),
    ('buried_sun', 'How are things in Stoke?', on('buried_sun'), ['One street is cold, and they are being very polite about it.', 'Ask for Oda Brenn, at the west furnace.']),
    ('last_migration', 'How are things on the road?', on('last_migration'), ['There is a whole town walking in a circle, and nobody has told them.', 'Find the woman who is counting. Gerda of Drum Hill.']),
    ('sleeping_kingdom', 'How are things in the sleeping house?', on('sleeping_kingdom'), ['Everybody is in bed, and a woman called Mabel is not.', 'Ask her about bed forty-one.']),
    ('again', 'It is finished, and I am still walking.', {'empty_throne:ending': 'known'}, ['Then you are not lost, you are visiting.', 'Go round once more and see who is in.']),
]


def lost(intro):
    return [node('lost', text=intro, ask=[*[opt(q, goto=f'next_{k}', when=w) for k, q, w, _ in NEXT], opt('Just point somewhere.', goto='next_any')]),
            *[node(f'next_{k}', text=t, ask=[opt('Thank you.')]) for k, _, _, t in NEXT],
            node('next_any', text=['Open your journal and do the thing at the top.', 'That is what I do. Mine says "buy string".'], ask=[opt('Thank you.')])]


LOST = opt('I am a bit lost.', goto='lost')


def offer(quest_, ask, text, gate, yes='I will see to it.'):
    return opt(ask, goto=f'offer_{quest_}', when={f'quest:{quest_}': 'new', f'{gate}:gate': 'open'}), node(f'offer_{quest_}', text=text, ask=[opt(yes, do=[f'start:{quest_}']), opt('Not today.')])


# --- the pedlar -------------------------------------------------------------------------------------------------------
o1, n1 = offer('evening_inn', 'You look tired, for a pedlar.', ['I slept at the Long Table. Nobody sleeps at the Long Table. Bram least of all.', 'There is a cloth they weave where everybody is in bed. Hang a length of that in his inn and see.'], 'sleeping_kingdom')
o2, n2 = offer('dawnecho', 'What is the oddest thing you were ever asked for?', ['A bowstring that says good morning. Embersteel for the ring, Dreamweave for the string.', 'One comes from a cellar and one comes from a bed. Nobody has ever had both. You might.'], 'sleeping_kingdom', 'I might.')
npc('pedlar', 'Nell Tarrant', 'Pedlar, every road', look=person('#c98e6b', '#7a3a22', '#4e7a6a', '#5a4634', style='coat', hat=('brim', '#8a5a34'), hair_style='long'), voice=1.0,
    idle=['Buttons, buns, bits of moon.', 'Everything here is second-hand. Somebody has finished with it.', 'Do not lean on the pack. The pack is leaning on me.', 'I was here before you. I was also there before you.'],
    shop=[('coin*2', 'waybread*2'), ('coin*2', 'honey_drop*3'), ('coin*8', 'return_stone*1')],
    talk=[
        node(when={'flag:met_nell': False}, text=['Nell Tarrant. I sell what the last place had too much of.', 'Settle a place, and I can trade there. The more you do, the more I carry. My back is not sure about you.'], ask=[opt('Show me.', do=['flag:met_nell', 'shop']), opt('Later, then.', do=['flag:met_nell'])]),
        node(text=['Fresh in from somewhere else. What will it be?'], ask=[opt('Show me what you have.', do=['shop']), o1, o2, LOST]), n1, n2,
        *lost(['Lost is only early. What were you after?'])])

GOODS = {
    'museum': [('coin*4', 'museum:yesterdays_scone*2')],
    'workshop': [('coin*6', 'workshop:glue*2')],
    'buried_sun': [('coin*8', 'buried_sun:embersteel*1'), ('coin*20', 'buried_sun:living_flame*1'), ('coin*3', 'buried_sun:stokebread*2')],
    'last_migration': [('coin*5', 'last_migration:treadwool*2')],
    'sleeping_kingdom': [('coin*12', 'sleeping_kingdom:dreamweave*1'), ('coin*3', 'sleeping_kingdom:seed_cake*2')],
    'bone_orchard': [('coin*8', 'bone_orchard:giantiron_ingot*1'), ('coin*3', 'bone_orchard:pea_soup*1')],
    'borrowed_moon': [('coin*6', 'borrowed_moon:staple_iron*2'), ('coin*3', 'borrowed_moon:carp_pie*1')],
    'seventh_expedition': [('coin*10', 'seventh_expedition:proofsteel*1'), ('coin*4', 'seventh_expedition:pear*1')],
    'false_heaven': [('coin*8', 'false_heaven:bell_metal*1'), ('coin*3', 'false_heaven:ever_bread*1')],
}
for w, goods in GOODS.items(): npc(f'goods__{w}', 'Goods', look=NOBODY, shop=goods)

# --- the letter carrier -----------------------------------------------------------------------------------------------
LETTERS = {  # sender, lore, enclosed, keep, free, share
    'workshop': ('Jot', 'A drawing, folded four times.', 'coin*4',
        ['No words. It is a door, and somebody small sitting in front of it.', 'Jot has drawn the light underneath.'], ['No words. It is a hill with a lot of dots walking over it.', 'One dot is waving.'], ['A hand holding a hand. Underneath it says WHOSE.', 'And then it says BOTH.']),
    'buried_sun': ('Pell Brenn', 'There is a thumb on it, in soot.', 'buried_sun:stokebread*2',
        ['"It knocks at bedtime. I knock back."', '"Mum says our street is warm now and I should be glad. I am practising."'], ['"It flew over on Tuesday. It has got fat."', '"We have eleven blankets and I know all their names."'], ['"It came to our street and it remembered me."', '"Bet cried and then she laughed and then there was cake."']),
    'last_migration': ('Dob of the Bread Stair', 'It smells of barley.', 'coin*6',
        ['"Passed the stair again. She waved. We had barley."', '"Come hungry."'], ['"I shout FOOD out of a window now, and people come down stairs."', '"STAIRS."'], ['"I have two kitchens and no spoon."', '"If you find one with a D on it, you know where I live. Twice."']),
    'sleeping_kingdom': ('Mabel Lamb', 'Written very neatly, very late.', 'sleeping_kingdom:nettle_tea*2',
        ['"All quiet. I have the chair now. It is a good chair."', '"If you are ever passing at four in the morning, I will be up."'], ['"Nobody needs tucking in. I slept nine hours."', '"Then I did not know what to do with my hands."'], ['"The Duke did the sheets. Badly. I let him do them again."', '"It was the best night of my life."']),
    'bone_orchard': ('Medlar Boyce', 'There is a pea in the envelope.', 'bone_orchard:marrowfat_peas*4',
        ['"Beans up. Marl still up too."', '"I hang the washing on the quiet side of him."'], ['"Wheat’s in. Best I ever had."', '"I said grace to it. Felt silly. Did it again."'], ['"Told mine on Thursday. Got the hat wrong."', '"Somebody else knew about the hat."']),
    'borrowed_moon': ('Ines One', 'Stamped on both sides.', 'borrowed_moon:level_tea*2',
        ['"Form 1, Thanks. There was no form for it, so I made one."', '"Please do not return it."'], ['"I work in a field. I have weight. My hat stays on."', '"It is all very surprising."'], ['"Four hundred signatures. One man drew a cow."', '"We have decided that a cow is valid."']),
    'seventh_expedition': ('Agnes Wat’s-daughter', 'The first letter out of Sendword in three hundred years.', 'seventh_expedition:waitwheat_bread*2',
        ['"Nothing yet. But I thought somebody should know what it is like to get one."', '"So here is one."'], ['"I went to see the place. There is a bakery on it now."', '"They gave me a bun, because I looked tired."'], ['"We all let go in the same minute. Then everybody looked at their hands."', '"Some of us had not seen them for years."']),
    'false_heaven': ('Hopestill Wray', 'The ink took a week to dry.', 'false_heaven:ever_bread*2',
        ['"I have laid you a place at breakfast. It will be there."', '"Everything will be there."'], ['"It was a long evening, and we sat outside for all of it."', '"My daughter was born after dark. She has not been quiet since."'], ['"It rang in our street yesterday. Two went."', '"We walked them to the corner, and then we did their dishes."']),
}
post = []
for w, (sender, lore, gift, *say) in LETTERS.items():
    item(f'letter_{w}', f'Letter from {sender}', 'letter', ['#f4ecd8', '#5a4634', '#c94f3d'], lore, kind='letter', stack=1)
    for how, text in zip(('keep', 'free', 'share'), say):
        post.append(node(when={f'{w}:resolution': how, f'flag:post_{w}': False}, text=[f'Something for you, from {sender}.', *text], ask=[opt('Thank you.', do=[f'flag:post_{w}', f'give:letter_{w}', f'give:{gift}'])]))
AFTER = [  # what the finished link is called, sender, enclosed, what it says
    ('evening_inn', 'Bram, at the Long Table', 'long_table_stew*2', ['"Slept again. That is nine nights. I have started to remember people’s names."', '"There is a woman asleep in the corner. Nobody knows whose aunt she is. She is no trouble."']),
    ('third_found', 'Ines One', 'borrowed_moon:staple_iron*2', ['"I took the slip out of the drawer. Under Lender it now says: everybody who lived there."', '"It is not a proper entry. I have stamped it twice."']),
    ('heel_told', 'Emil, of the Fifth', 'seventh_expedition:waitwheat_bread*2', ['"The item is closed. Boot heel, one, left. Found."', '"They sent peas. We did not have a form for peas. We ate them."']),
    ('sight_told', 'Long Tom, by somebody with hands', 'bone_orchard:marrowfat_peas*6', ['"Clay. Clay. Then a nice bit. Then clay."', '"He says that is the whole letter, and that it is a happy one."']),
    ('names_told', 'Hopestill Wray', 'false_heaven:ever_bread*2', ['"I dusted the wall this morning, from habit. It is only a wall now."', '"I dusted it anyway. It has been very patient."']),
    ('mittens_told', 'Captain Hask', 'seventh_expedition:pear*2', ['"A box came. Forty mittens. All left. All orange."', '"Tell my daughter that she is ridiculous. Tell her slowly, so that it lasts."']),
    ('letters_told', 'Dob of the Bread Stair', 'last_migration:barley_flat*4', ['"I had three letters, and I answered three letters. Now I have eleven."', '"I do not know what I have started. Bring a bowl."']),
]
for fact, sender, gift, text in AFTER:
    post.append(node(when={fact: 'known', f'flag:after_{fact}': False}, text=[f'One more, from {sender}.', *text], ask=[opt('Thank you.', do=[f'flag:after_{fact}', f'give:{gift}'])]))
o1, n1 = offer('third_door', 'Anything you cannot deliver?', ['Letters for the Bread Stair, third door. I have asked everywhere. There is no such street.', 'I have two in the bag, and the Late Coach has the third. If you ever meet a Bread Stair, well.'], 'last_migration')
o2, n2 = offer('eleven_forty', 'Anything odd on the round?', ['A boot heel, in an orchard, in a hole. Stamped with a V.', 'A V is an address, to me. Somebody is walking about on one heel.'], 'seventh_expedition')
o3, n3 = offer('torn_page', 'You look as if you lost something.', ['Half a page. There is a log book in the Yard with its end torn off. White thread in the tear.', 'Heaven files everything. If the page is anywhere, it is there.'], 'false_heaven')
npc('carrier', 'Fenwick Byrd', 'Letter carrier', look=person('#8a5a42', '#2a2024', '#3d5a80', '#33404f', style='uniform', hat=('cap', '#c94f3d'), hair_style='beard'), voice=.9,
    idle=['No such street. No such street. Ah.', 'I do not read them. I hold them up to the light, for the weight.', 'Rain is fine. Stairs are fine. It is the geese.', 'You move about a lot. I have three addresses for you and all of them are "gone".'],
    talk=[
        node(when={'quest:third_door': 'step:back'}, text=['To the door? You went to the DOOR?', 'I have carried those for eleven years. I am going to sit down for a minute.'], ask=[opt('Sit. I will watch the bag.', do=['signal:third_door_back'])]),
        node(when={'quest:third_door': 'active', 'flag:two_letters': False}, text=['For the Bread Stair? I have two of those. They have been to more places than I have.', 'There was a third. It went with the Late Coach, and the Late Coach does not give things back.'], ask=[opt('I will ask it nicely.', do=['flag:two_letters', 'give:firstmark:small_letter*2'])]),
        *post,
        node(text=['Nothing for you today. That is not my fault, that is everybody else’s.'], ask=[o1, o2, o3, LOST]), n1, n2, n3,
        *lost(['Nobody is lost. Some people are badly addressed. Where to?'])])

# --- two old friends --------------------------------------------------------------------------------------------------
ARGUE = {  # fact, then (Hugh, Stan) before anything is decided, keep, free, share
    'firstmark': ('overworld:road', ('Nice town. Somebody ought to count how many roads it has left.', 'You count. I will have the soup.'), ('The old road is shut. Sensible. There is a gate, and a man.', 'There is a woman in Nethercote with nobody to sell eggs to. That is what there is.'),
        ('They left it open, and Wilf’s horse came home without him.', 'It is still a road, Hugh. ... I know. I know about Wilf.'), ('The innkeeper takes the night stretch. The INNKEEPER.', 'He takes soup with him. Best guarded road in the world.')),
    'museum': ('museum:resolution', ('Touch nothing.', 'I touched one thing. It was a rope. What is a rope for?'), ('Behind glass. It will still be there tomorrow.', 'So will the glass. You cannot feed a pigeon through glass.'),
        ('They let it go. Just like that.', 'It had somewhere to be.'), ('They hand it round now. With a slip.', 'You still have a library book from before we met.')),
    'workshop': ('workshop:resolution', ('Everything here is nearly finished. It makes my teeth itch.', 'You have been nearly retired for eleven years.'), ('The small ones stay in the cellar, where it is safe.', 'Jot sits at that door every evening. Go and look at Jot, and say "safe" again.'),
        ('They let the small ones out. Who is going to finish them?', 'Themselves, I expect. I did.'), ('That fellow gave his new hand away. He had only just got it.', 'He says it is warmer from this end.')),
    'buried_sun': ('buried_sun:resolution', ('A warm street wants somebody who gets up at four.', 'Or it wants a window. Has anybody tried a window?'), ('Warm streets, every one. That is what I call a decision.', 'Something is knocking, Hugh. You have turned your good ear the other way.'),
        ('There is snow in the baker’s.', 'There is something in the SKY. ... Fine. There is also snow in the baker’s.'), ('Thursday is one street, Friday is the next. It is on a list. I like a list.', 'He has copied the list. He does not live here.')),
    'last_migration': ('last_migration:resolution', ('They have been arriving the day after tomorrow for three hundred years.', 'And you moan when I am ten minutes.'), ('They walk on. Somebody has to hold a line.', 'An old woman waved at an oven. That is what it costs, your line.'),
        ('They have sat down. All of them. Who is keeping the roads tight?', 'Nobody. Look at that fellow’s face. He owns a step.'), ('One season out, three at home. With a slate.', 'He asked for a turn. They said, can you carry a house. He said, what size.')),
    'sleeping_kingdom': ('sleeping_kingdom:resolution', ('Quiet. That is respect, that is.', 'That is sleep, Hugh. You do it at concerts.'), ('Let them lie. One sits up and everybody rests. Fair.', 'The same one. Every night. Go and ask Mabel how fair.'),
        ('Woken up, the lot of them. And cross.', 'First sunrise in two hundred years. I would be cross about the others.'), ('A duke, washing up. What is the world coming to?', 'Clean plates.')),
    'bone_orchard': ('bone_orchard:resolution', ('You do not dig up what is buried.', 'He is growing out of the beans. Nobody dug.'), ('They kept them in leaf. You can still go in and visit.', 'That girl has stirred one pot since Sunday. WHICH Sunday, Hugh?'),
        ('They let them go. Just let them rot.', 'There is wheat. I had a loaf. I took my hat off first.'), ('Everybody tells somebody else’s story. On a rota.', 'I got a man who lost at cards. I do him very well.')),
    'borrowed_moon': ('borrowed_moon:resolution', ('Borrowed. It says so on the slip. It is all in order.', 'It is my uncle’s field, Hugh. I know that gate.'), ('Loans extended. Signed and dated.', 'And somewhere there is a cow standing next to a hole.'),
        ('They gave the lot back. Half of them cannot stand up down there.', 'The gate is home, though. I swung on it.'), ('Every lender signs for himself, one year. That is proper paper.', 'They came and ASKED my uncle. He was so surprised that he said yes.')),
    'seventh_expedition': ('seventh_expedition:resolution', ('Six wheels, six crews, and nobody lets go. That is discipline.', 'That is cramp.'), ('They hold it shut. Nobody outside gets hurt.', 'There is a woman up there who wanted one pear.'),
        ('They took it to bits. Anything could come through.', 'Something did. People. Going home.'), ('All in the same minute, once a season. I brought my watch.', 'His watch is slow. They waited for him. All seven crews.')),
    'false_heaven': ('false_heaven:resolution', ('Look at that. Not a thing out of place.', 'That is what worries me. There is not one crumb.'), ('They wedged it. Breakfast tomorrow, the same as ever.', 'Exactly the same as ever. That is the trouble with that breakfast.'),
        ('... It is very quiet.', 'It is. ... Come on. I will carry the bag.'), ('One street an evening. You go when you are ready.', 'We looked at the list. We are not on it. Hugh was quite offended.')),
    'empty_throne': ('empty_throne:ending', ('That is a chair. Somebody ought to sit in it.', 'Then sit in it. ... No. I thought not.'),),
}


def friend(i, idle, start):
    talk = [node(when={f'flag:met_friend_{i}': False}, text=start, ask=[opt('I will leave you to it.', do=[f'flag:met_friend_{i}'])])]
    for w, (fact, before, *decided) in ARGUE.items():
        for how, line in zip(('keep', 'free', 'share'), decided): talk.append(node(when={'friends': w, fact: how}, text=[line[i]], ask=[opt('You may both be right.', goto='both'), opt('Goodbye.')]))
        talk.append(node(when={'friends': w}, text=[before[i]], ask=[opt('You may both be right.', goto='both'), opt('Goodbye.')]))
    return dict(idle=idle, talk=talk + [node(text=[['Wait. Which way did we come?'], ['Give us a minute. Hugh is reading a map at it.']][i], ask=[opt('Goodbye.')]), node('both', text=[['Do not tell him that. He will want it in writing.'], ['Forty years I have waited for him to hear that.']][i])])


npc('hugh', 'Hugh Dray', 'Retired. Disagrees with Stan', look=person('#e8c0a0', '#e8e4dc', '#5a6a4a', '#4a4038', style='coat', hat=('brim', '#5a5040'), hair_style='beard', age='old'), voice=.75,
    **friend(0, ['Somebody ought to be in charge of this.', 'I said so at the time.', 'Stan. Stan. Look at that. That wants doing up.'], ['We are walking round everything once, Stan and I. Before our knees object.', 'He thinks things sort themselves out. He has never sorted anything out.', 'We are behind you, by the way. Usually about a day.']))
npc('stan', 'Stan Moffat', 'Retired. Disagrees with Hugh', look=person('#8a5a42', '#c9c4b8', '#a8604a', '#3a3a48', style='coat', hat='cap', hair_style='bald', age='old'), voice=.85,
    **friend(1, ['Leave it, Hugh.', 'It was fine before we got here.', 'Is there a bench? There is always a bench.'], ['We are not following you. We are going the same way, later.', 'Hugh wants to see what you decide, so that he can say he would have done it properly.']))

# --- the stamps -------------------------------------------------------------------------------------------------------
STAMPS = {
    'museum': 'Theirs says ADMIT ONE. I was one.', 'workshop': 'It is only half a stamp. That is how you know it is real.', 'buried_sun': 'It is a thumb. A soot thumb. They have not got a stamp.',
    'last_migration': 'You have to walk next to them while they stamp it.', 'sleeping_kingdom': 'He stamped it in his sleep. It is upside down. It is my best one.', 'bone_orchard': 'It is a leaf. She said, press it until Sunday. She did not say which.',
    'borrowed_moon': 'You fill in three forms, and then they give you the STAMP. To borrow.', 'seventh_expedition': 'Six stamps, and a row about who goes first. I said, all at once.', 'false_heaven': 'This one took ever so long to dry.'}
PLACE = {'museum': 'the museum', 'workshop': 'the workshop', 'buried_sun': 'Stoke', 'last_migration': 'the walking town', 'sleeping_kingdom': 'the sleeping house', 'bone_orchard': 'the orchard', 'borrowed_moon': 'the moon', 'seventh_expedition': 'the Yard', 'false_heaven': 'Everwell'}
o1, n1 = offer('last_sight', 'What is your worst stamp?', ['The worm’s. In the orchard. He has not got a stamp, so he drew me what he saw on Tuesday. Then he ate it.', 'It was a town with stairs. He said there is another one in him. I know somebody who teaches stairs.'], 'bone_orchard')
o2, n2 = offer('mittens', 'Your hand looks cold.', ['I swapped a mitten for a stamp. An orange one. Nettie has got one too. She has got the LEFT.', 'And there is a right one in the Yard. I saw it. Nobody has two.'], 'seventh_expedition')
npc('tansy', 'Tansy Dray', 'Nine. Collects stamps', look=person('#e8c0a0', '#a85a3a', '#d9b25a', '#4a6a98', style='dress', hat='bandana', hair_style='long', age='child'), voice=1.5,
    idle=['Hugh is my grandad. Stan is my other grandad, but on purpose.', 'Have you got ink on you? Any ink?', 'This page is for places that do not exist. It is nearly full.', 'I am not lost. They are lost. I know where I am.'],
    talk=[
        *[node(when={f'{w}:resolution': 'known', f'flag:stamp_{w}': False}, text=[f'You have been to {PLACE[w]}! It is all over your boots. Stand still.', t], ask=[opt('[Stand still]', do=[f'flag:stamp_{w}', 'give:coin*3', 'xp:40', 'popup:STAMP!'])]) for w, t in STAMPS.items()],
        node(when={**{f'{w}:resolution': 'known' for w in BIG}, 'flag:second_book': False}, text=['That is all of them. ALL of them. Nobody has got all of them.', 'You can have my second book. It is the smudged ones. They are the ones where somebody laughed.'], ask=[opt('I will keep it dry.', do=['flag:second_book', 'give:stamp_book', 'give:coin*30', 'xp:400'])]),
        node(text=['I collect stamps. From every place there is. You look like somebody who goes to places.', 'Finish one, and I will stamp your boots for it.'], ask=[o1, o2, opt('Good luck.')]), n1, n2])

# --- the fitter -------------------------------------------------------------------------------------------------------
o1, n1 = offer('warm_cradle', 'What are you listening to?', ['A cold spot. In the sleeping house, by a cradle, where there is a small table with nothing on it.', 'I would put something warm there. Not hot. Alive. They have a furnace in Stoke that lights that sort of fire.'], 'sleeping_kingdom')
o2, n2 = offer('heat_line', 'Is that a pipe?', ['It is one end of one. Heat goes in under Stoke, and it comes out under a street on the moon.', 'I can turn the valve any way you like. But I will not be the one who picks. Look at both ends, then come and find me.'], 'borrowed_moon')
o3, n3 = offer('missing_third', 'Seen any good masonry?', ['A district on the moon that nobody claims. Stairs, ovens, cut off clean on one side.', 'I have seen the other side of that cut. A walking town told me about it, over soup.'], 'borrowed_moon')
npc('olive', 'Olive Strake', 'Fitter, between worlds', look=person('#b9805a', '#2a2024', '#5a7a8c', '#3a3a48', style='apron', hat='goggles', hair_style='short'), voice=.95,
    idle=['Shh. ... No. That was me.', 'Left-hand thread. Who DOES that?', 'It is all one pipe, if you follow it long enough.', 'I do not fix worlds. I fix what drips between them.'],
    talk=[
        node(when={'quest:heat_line': 'step:decide'}, text=['You have seen both ends. Somebody is cold at whichever one you do not pick.', 'I have the spanner. Say it, and I will turn it.'], ask=[opt('Then let us decide.', do=['vote:heat_line']), opt('Give me a moment.')]),
        node(when={'heat_line': 'share'}, text=['Two handles on one valve. My niece minds the Stoke end. She has a chair and a whistle.', 'It is the only thing I ever fitted that needs two people to shut.'], ask=[o1, o3, opt('Good work.')]),
        node(text=['Put your ear on the ground anywhere, and there is somebody else’s plumbing in it.'], ask=[o1, o2, o3, opt('Mind your fingers.')]), n1, n2, n3])

# --- the collector of songs -------------------------------------------------------------------------------------------
o1, n1 = offer('evening_bed', 'Do you know a lullaby?', ['For whom? ... For HIM? They do grow in their sleep, you know. Everything does.', 'But it is never properly dark over that orchard. Hang an evening over the bed by the beans. Dreamweave would do it.'], 'bone_orchard')
o2, n2 = offer('names', 'What is the longest song you know?', ['It is only names. Two hundred and thirty-six, on a wall in the Quiet Quarter, up in Everwell.', 'A list like that wants reading out loud, once, somewhere with soil. Will you?'], 'false_heaven', 'I will read them.')
npc('lyle', 'Perpetua Lyle', 'Collects songs', look=person('#6a4a38', '#1f1a1e', '#7a4a7a', '#4a3a50', style='robe', hair_style='bun', hat=('straw', '#e8cf8a')), voice=1.1,
    idle=['Hm hm hm, hm hm. No. Hm.', 'Do not stop whistling because of me.', 'They all swear it is their own tune. It is always the same tune.', 'I never write them down. Then you have to go back and ask.'],
    talk=[
        *[node(when={'quest:names': f'step:{x}'}, text=['Slowly. And loud enough for the ones at the back.', 'If you come to one you cannot say, say it anyway. They will know who is meant.'], ask=[opt('I have lost the roll.', do=['give:name_roll']), opt('I will be loud enough.')]) for x in ('read', 'read_down')],
        node(text=['Every place has a bit of one tune, and every place thinks that is the whole of it.', 'I walk about and hum the ends together.'], ask=[o1, o2, LOST, opt('Hm hm hm.')]), n1, n2,
        *lost(['Good. Lost people listen better. What have you heard of?'])])

# Two ways to the same thing: both steps are open at once, each with its own marker.
DREAMWEAVE = [step('cloth', 'Get one Dreamweave: mine a Dream Vein, the glowing ore under the Sleeping Kingdom. Or craft it from three dream thread and one eider down', 'have:sleeping_kingdom:dreamweave*1', pin='sleeping_kingdom:thread_wood', any=True),
              step('cloth_2', 'Or buy it from Nell Tarrant, the pedlar: twelve marks, once the story of the Sleeping Kingdom is finished', 'have:sleeping_kingdom:dreamweave*1', pin='pedlar', any=True)]

# --- the twelve links -------------------------------------------------------------------------------------------------
quest('evening_inn', 'One Evening, Dark Blue', cat='world', giver='pedlar', why='Nobody at the Long Table has slept a whole night in years.', steps=[
    *DREAMWEAVE,
    step('hang', 'Hang it in the Long Table, the inn of Firstmark: stand under the marked beam, hold the Dreamweave and right-click', 'signal:evening_inn_hang', pin='firstmark:inn_beam', done=['set:evening_inn=hung']),
    step('bram', 'Ask Bram in the inn how he slept', 'signal:evening_inn_bram', pin='firstmark:bram')], reward=['sleeping_kingdom:dreamweave*3', 'firstmark:firstmark_steel*3', 'long_table_stew*4', 'coin*12', 'xp:260'])
ends('firstmark:bram', 'evening_inn', 'bram', 'sleeping_kingdom:resolution', 'You were due.',
     before=['I sat down to look at it, and then it was morning.', 'Eight hours. I have missed eight hours. It was lovely.'], keep=['I slept. Me. The whole night.', 'Somebody sits up for all of them, where this comes from? ... Then you take her a stew.'],
     free=['I slept the whole night through.', 'And they are all awake over there now? Then it is only fair that somebody uses it.'], share=['I slept, and Nettie minded the door, and tomorrow we swap.', 'You say they do it with dukes. I will make do with Lew.'])
hint('firstmark:bram', 'evening_inn', ['sleeping_kingdom'], ['You have been where everybody sleeps. I can see it on you. You are not yawning.', 'You did not bring any back, did you? Even a small piece.'], 'I could hang one up for you.')

quest('warm_cradle', 'Something Warm', cat='world', giver='olive', why='There is a cold spot by a cradle, and a fire in Stoke that is alive.', steps=[
    step('flame', 'Get a Living Flame. The Lodger often drops one: a miniboss at the pale pipe under Stoke', 'have:buried_sun:living_flame*1', pin='buried_sun:the_tap', any=True),
    step('flame_2', 'Or buy it from Nell Tarrant, the pedlar: twenty marks, once the story of Stoke is finished', 'have:buried_sun:living_flame*1', pin='pedlar', any=True),
    step('cradle', 'In the Sleeping Kingdom, go to the small table by Percy’s cradle. Hold the Living Flame and right-click', 'fact:sleeping_kingdom:noon=open', pin='sleeping_kingdom:percy_table', done=['popup:NOON!']),
    step('heart', 'The gate to Noon is open now. Go in and stand in the middle', 'visit:sleeping_kingdom:noon_heart', pin='sleeping_kingdom:noon_heart'),
    step('pell', 'Tell Pell Brenn in Stoke. She dreams about the boy with the ship', 'signal:warm_cradle_pell', pin='buried_sun:pell')], reward=['buried_sun:embersteel*4', 'sleeping_kingdom:dreamweave*2', 'xp:360'])
ends('buried_sun:pell', 'warm_cradle', 'pell', 'sleeping_kingdom:resolution', 'It was your fire.',
     before=['I KNEW there was a boy. He has a ship and a hat and he is never cold in it.', 'I dreamed it was warm there. That was YOU.'], keep=['So he stays seven? For always?', 'Then I am going to be older than him. I will have to be nice about it.'],
     free=['He is a baby now? A real one?', 'Then he does not know about the ship. Somebody has to tell him. I will write it down, with drawings.'], share=['So he is only there when it is his turn to sleep.', 'I will go to bed early on his days.'])
hint('buried_sun:pell', 'warm_cradle', ['buried_sun'], ['I dream about a boy. He has a ship made of a bed. His feet are cold.', 'Can you take him some fire? The good sort. The sort that looks at you.'], 'I will find him.')

quest('dawnecho', 'A Bow That Says Good Morning', cat='world', giver='pedlar', why='Embersteel is all morning. Dreamweave is all evening. Nobody has tied them together.', steps=[
    step('make', 'Make the Dawnecho, a ring that makes you faster, at a forge: four Embersteel from Stoke and two Dreamweave from the Sleeping Kingdom', 'craft:dawnecho', pin='workshop:forge_mouth'),
    step('try', 'Go to the empty place on the wall beside the drafting table in the workshop', 'visit:workshop:dawnecho', pin='workshop:dawnecho', done=['set:dawnecho_told=yes', 'popup:GOOD MORNING!'])], reward=['buried_sun:embersteel*4', 'sleeping_kingdom:dreamweave*2', 'coin*20', 'xp:300'])

quest('heat_line', 'Nobody’s Heat', cat='world', giver='olive', why='A pipe goes in under Stoke and comes out on the moon. Both ends are somebody’s street.', steps=[
    step('tap', 'Go to the pale pipe under Stoke. That is one end', 'visit:buried_sun:the_tap', pin='buried_sun:the_tap', any=True),
    step('hall', 'Go to the boiler hall on the Borrowed Moon. That is the other end', 'visit:borrowed_moon:boiler_hall', pin='borrowed_moon:boiler_hall', any=True),
    step('decide', 'Talk to Olive Strake and decide who gets the heat. She turns up wherever you go', 'vote:heat_line', pin='olive'),
    step('tove', 'Tell Tove Kemp in Stoke what you decided', 'signal:heat_line_tove', pin='buried_sun:tove', any=True),
    step('corr', 'Tell Corr Four on the Borrowed Moon what you decided', 'signal:heat_line_corr', pin='borrowed_moon:corr', any=True)], reward=['buried_sun:embersteel*4', 'borrowed_moon:staple_iron*4', 'buried_sun:heat_socket*2', 'borrowed_moon:moon_lamp*2', 'xp:420'])
vote('heat_line', 'Who gets the heat?', fact='heat_line',
     keep=choice('Leave the pipe', 'The moon street stays warm. Stoke stays a third short, and at last knows why.', 'Oda. One street goes to bed in its coats.'),
     free=choice('Give it back', 'The bolts are turned the other way. All of it goes home to Stoke.', 'Corr, and three children who never owned a coat.'),
     share=choice('Split it', 'One valve with two handles, and somebody at each of them.', 'Both. Nobody is quite warm enough, and everybody knows who with.'),
     do={'keep': ['set:borrowed_moon:heat_line=leave'], 'free': ['set:borrowed_moon:heat_line=return'], 'share': ['set:borrowed_moon:heat_line=compromise']})
ends('buried_sun:tove', 'heat_line', 'tove', 'heat_line', 'I thought you should hear it.',
     before=['You found the other end?', 'I will put the kettle on before you say anything.'], keep=['So it is keeping somebody’s children warm. I would rather know that than not.', 'I would also rather have the heat. Write both down.'],
     free=['It came back this morning. The whole main sang.', 'I have sent socks up the pipe. Forty pairs. It seemed the least.'], share=['A valve with two handles, and one of them is on the moon.', 'I have signed for stranger things. Not many.'])
ends('borrowed_moon:corr', 'heat_line', 'corr', 'heat_line', 'They know your name now.',
     before=['There is somebody at the other end?', 'I always patted it as if there was.'], keep=['We may keep it? And they KNOW?', 'Then I will write to them every week. I owe them that. I will describe the weather. We have not got any.'],
     free=['I had my hand on it when it stopped.', 'The oldest has asked for a coat. A red one. So that is something.'], share=['Half warm is still warm.', 'I am teaching the children to say "after you" to a pipe.'])
at('buried_sun:oda', node(when={'quest:heat_line': 'active', 'heat_line': 'unknown', 'flag:oda_note': False}, text=['You are going to look at the other end? Then take this. I have rewritten it nine times.', 'It was a rude letter, to begin with.'], ask=[opt('I will hand it over.', do=['flag:oda_note', 'give:buried_sun:stoke_note'])]))
at('borrowed_moon:corr', node(when={'quest:heat_line': 'active', 'item:buried_sun:stoke_note': 1}, text=['"To whoever has our heat: we have children here. Do you?"', '... Three. We have three. Oh dear. I thought that it was only a warm wall.'], ask=[opt('She rewrote it nine times.', do=['take:buried_sun:stoke_note', 'flag:note_read', 'xp:60'])]))
hint('borrowed_moon:corr', 'heat_line', ['borrowed_moon'], ['I put my ear on the main last night. There is somebody hammering at the other end. Politely.', 'I think somebody should go and look at both ends. I think it should not be me.'], 'I will look.')

quest('evening_bed', 'They Grow in Their Sleep', cat='world', giver='lyle', why='It is never quite dark over the orchard, and the big ones are tired.', steps=[
    *DREAMWEAVE,
    step('hang', 'Hang it over Marl’s bed in the Bone Orchard: stand beside his bed in the skull, hold the Dreamweave and right-click', 'signal:evening_bed_hang', pin='bone_orchard:bed_marl', done=['set:evening_bed=hung', 'popup:ZZZ']),
    step('medlar', 'Ask Medlar Boyce in the Bone Orchard what it did', 'signal:evening_bed_medlar', pin='bone_orchard:medlar')], reward=['bone_orchard:giantiron_ingot*4', 'bone_orchard:marrow_fat*2', 'xp:320'])
ends('bone_orchard:medlar', 'evening_bed', 'medlar', 'bone_orchard:resolution', 'Good night, Marl.',
     before=['An evening. Over a vegetable.', 'He has put on a hand’s width. I measured. With my hand.'], keep=['He breathes slower under it.', 'So do the beans. So do I, if I sit on the wall.'],
     free=['There is nobody in that bed now.', 'But the wheat lay down for it. All of it, at once. At six.'], share=['He is buried and he has a blanket.', 'That is more than most of us get right.'])
hint('bone_orchard:medlar', 'evening_bed', ['bone_orchard', 'sleeping_kingdom'], ['It does not get dark right, here. Have you noticed? It goes grey and gives up.', 'You know a place with evenings, by the look of you.'], 'I can bring you one.')

quest('names', 'Two Hundred and Thirty-Six', cat='world', giver='lyle', why='A list like that wants reading out loud, somewhere with soil.', steps=[
    step('copy', 'Go to the wall of names in the Quiet Quarter of Everwell. You copy them when you get there', 'visit:false_heaven:quiet_quarter', pin='false_heaven:quiet_quarter', done=['give:name_roll']),
    step('read', 'Carry the names to the Palm, the giant hand in the Bone Orchard. You read them out when you get there', 'signal:names_read', pin='bone_orchard:palm', done=['set:names=read'], when={'bone_orchard:resolution': ['unknown', 'keep']}),
    step('read_down', 'Carry the names to the giant hand in the Bone Orchard. It lies on the ground now. You read them out when you get there', 'signal:names_read', pin='bone_orchard:palm_down', done=['set:names=read'], when={'bone_orchard:resolution': ['free', 'share']}),
    step('medlar', 'Ask Medlar Boyce in the Bone Orchard about the row of white trees', 'signal:names_medlar', pin='bone_orchard:medlar', done=['set:names_told=yes'])], reward=['bone_orchard:wishbone*1', 'false_heaven:bell_metal*3', 'xp:420'])
ends('bone_orchard:medlar', 'names', 'medlar', 'false_heaven:resolution', 'Will you water them?',
     before=['You read every one. I counted along. My tea went cold and I did not mind.', 'There is a row coming up by the Palm. White. I did not plant it.'], keep=['They are still at breakfast, up there?', 'Then the trees can wait. Trees are good at that.'],
     free=['So they went. All in one evening.', 'Look at that row. Not one of them is leaning.'], share=['One street an evening, you say.', 'They come up the same way. I count the new ones with my tea.'])
hint('false_heaven:hopestill', 'names', ['false_heaven'], ['There is a wall in the Quiet Quarter with everybody’s name on it. We only ever dusted it.', 'Would you read it to somebody? Somewhere that things grow.'], 'I know an orchard.')

quest('last_sight', 'What Marl Saw Last', cat='world', giver='tansy', why='A worm has been through a giant’s last Tuesday, and there was a town in it.', steps=[
    step('tom', 'Ask Long Tom, the worm in the Bone Orchard, what he saw on Tuesday', 'signal:last_sight_tom', pin='bone_orchard:long_tom'),
    step('iddo', 'Bring the drawing to Iddo, the teacher in the walking town of the Last Migration', 'signal:last_sight_iddo', pin='last_migration:iddo', done=['set:sight_told=yes'])], reward=['last_migration:treadwool*4', 'bone_orchard:giantiron_ingot*2', 'last_migration:milestone*1', 'coin*15', 'xp:340'])
at('bone_orchard:long_tom', node(when={'quest:last_sight': 'step:tom'}, text=['Tuesday. Clay, mostly. Then a bit that was looking.', 'It looked at a town. It was a good way up. I drew it. I have no hands, so it took a while.'], ask=[opt('May I have it?', do=['give:marls_sight', 'signal:last_sight_tom'])]),
   node(when={'quest:last_sight': 'step:iddo', 'flag:tom_again': False}, text=['Mm. There is one more Tuesday, if you ate the first.'], ask=[opt('I lost it.', do=['flag:tom_again', 'give:marls_sight']), opt('I still have it.', do=['flag:tom_again'])]))
ends('last_migration:iddo', 'last_sight', 'iddo', 'last_migration:resolution', 'It is yours.', take=['take:marls_sight'],
     before=['A gate. A tree. Stairs. I have said "stairs" to them for thirty years, and I never knew why.', 'May I keep it? We will need it. The day after tomorrow.'], keep=['We pass it once a lap now. I hold this up beside it, and they find the differences.', 'There is one chimney more in the drawing. We have agreed that it is hers.'],
     free=['That is my window. That is my WINDOW.', 'I am standing behind it.'], share=['This goes to the walking school.', 'The standing school can look out of the window.'])
hint('last_migration:iddo', 'last_sight', ['last_migration'], ['The children ask what it looked like from above. Before.', 'Something very tall must have looked at it, once. Do you know anybody very tall?'], 'I know somebody who might.')

quest('missing_third', 'District Three', cat='world', giver='olive', why='There is a piece of a town on the moon, cut off clean on one side. Somewhere there is the other side.', steps=[
    step('see', 'Go to the Unclaimed, District Three, on the Borrowed Moon', 'visit:borrowed_moon:unclaimed', pin='borrowed_moon:unclaimed'),
    step('ines', 'Ask Ines One, at Returns on the Borrowed Moon, who lent it', 'signal:missing_third_ines', pin='borrowed_moon:ines'),
    step('ottoline', 'Tell Ottoline of Far Paddock in the walking town of the Last Migration', 'signal:missing_third_ottoline', pin='last_migration:ottoline', done=['set:third_found=yes'])], reward=['borrowed_moon:staple_iron*4', 'last_migration:treadwool*4', 'xp:380'])
at('borrowed_moon:ines', node(when={'quest:missing_third': 'step:ines'}, text=['District Three. Lender: blank. I put a question mark, and then I put it in a drawer.', 'Ovens, stairs, a sign with a loaf on it. In a hundred and forty years nobody came to ask.'], ask=[opt('I think they were not told.', do=['signal:missing_third_ines'])]))
ends('last_migration:ottoline', 'missing_third', 'ottoline', 'borrowed_moon:resolution', 'I thought you should be told.',
     before=['A third of a town. On the MOON.', 'That is why the edge is straight. I said it. Tears are not straight.'], keep=['And it stays up there?', 'Then tell her to oil the hinges. Every third Monday. I will know if she does not.'],
     free=['It came DOWN? A hand too high and a step too far left?', 'I can fix that. Hold my hammer. No. Give me my hammer.'], share=['One year, with a signature.', 'I have never lent anybody a street before. Where do I sign?'])
hint('borrowed_moon:ines', 'missing_third', ['borrowed_moon'], ['I am going through the drawer. There is one slip with no lender on it. A whole district.', 'You know people who walk about. Has anybody lost a third of anything?'], 'I may know somebody.')

quest('eleven_forty', 'Eleven Forty', cat='world', giver='carrier', why='There is a boot heel in an orchard with a V on it.', steps=[
    step('heel', 'Find the boot heel in the Split, in the Bone Orchard. It lies on the ground beside a sign', 'have:bone_orchard:boot_heel*1', pin='bone_orchard:split'),
    step('emil', 'Show it to Emil, of the Fifth, in the Yard of the Seventh Expedition', 'signal:eleven_forty_emil', pin='seventh_expedition:emil'),
    step('medlar', 'Tell Medlar Boyce in the Bone Orchard what V stands for', 'signal:eleven_forty_medlar', pin='bone_orchard:medlar', done=['set:heel_told=yes'])], reward=['seventh_expedition:proofsteel*3', 'bone_orchard:giantiron_ingot*2', 'xp:360'])
at('seventh_expedition:emil', node(when={'quest:eleven_forty': 'step:emil'}, text=['Fifth crew, left boot. It is stamped. Everything is stamped.', 'The timetable says 11:40, and after that it says nothing. We thought it was the printer.'], ask=[opt('It came down in an orchard.', do=['take:bone_orchard:boot_heel', 'signal:eleven_forty_emil'])]))
ends('bone_orchard:medlar', 'eleven_forty', 'medlar', 'seventh_expedition:resolution', 'They did not know.',
     before=['Eleven forty. On a spring morning. Yes.', 'So it was somebody’s job. I always thought it was weather.'], keep=['And now they sit on it, so that it does not happen to anybody else?', 'Send them peas. I will not say sorry, but I will send peas.'],
     free=['So now it comes out thin, everywhere, a little at a time.', 'That is why my kettle cracked. ... Well. It is only a kettle.'], share=['Once a season, by the clock?', 'Then tell them to miss the blossom.'])
hint('seventh_expedition:emil', 'eleven_forty', ['seventh_expedition'], ['We are one boot heel short. It has been in the minutes for ninety years.', 'It is stamped V. If you see it, I would like to close the item.'], 'I will keep an eye out.')

quest('torn_page', 'It Fits', cat='world', giver='carrier', why='The log in the Yard lost its last page. Heaven files everything.', steps=[
    step('stub', 'Get the torn page stub: it is in the chest in the Gap, in the Seventh Expedition', 'have:seventh_expedition:page_stub*1', pin='seventh_expedition:the_gap', any=True),
    step('page', 'Find out where the page went: finish the main story of Everwell', 'fact:false_heaven:resolution=known', pin='false_heaven:everwell', any=True),
    step('join', 'Carry the stub to the table at the Coupling in the Yard. It goes onto the table when you get there', 'signal:torn_page_join', pin='seventh_expedition:table', done=['set:torn_page=joined', 'popup:IT FITS!']),
    step('tib', 'Tell Tib, at the scales in the Yard', 'signal:torn_page_tib', pin='seventh_expedition:tib')], reward=['seventh_expedition:hard_lesson*1', 'false_heaven:held_breath*1', 'false_heaven:bell_metal*3', 'xp:460'])
ends('seventh_expedition:tib', 'torn_page', 'tib', 'false_heaven:resolution', 'It was filed.',
     before=['It fits. Look at that. It FITS.', '"We were not asked. We say no." I know those hands. I have weighed their turnips.'], keep=['It fits. And up there they are having breakfast, with this in a drawer?', 'I will hang it by the scales. They can see it from there, if they look down.'],
     free=['It fits. And it is over, up there, you say.', 'Then I will hang it where the six can see it. One nail each.'], share=['It fits. And they let go a little every evening?', 'We could learn that. We would need a committee.'])
hint('seventh_expedition:tib', 'torn_page', ['seventh_expedition', 'false_heaven'], ['You have been all the way up. Did you see a page? About so big, torn on the left.', 'I have the log it is missing from. The scales have been a page light for as long as I have had them.'], 'I will look for the other half.')

quest('mittens', 'Two Mittens', cat='world', giver='tansy', why='There is a left one in Firstmark and a right one in the Yard, and nobody has two.', steps=[
    step('right', 'Get the orange mitten from Captain Ilse Hask in the Yard. Hear her account of the Sixth first, then ask what is in her pocket', 'have:seventh_expedition:orange_mitten*1', pin='seventh_expedition:homefire'),
    step('nettie', 'Ask Nettie Odel in Firstmark about the left one', 'signal:mittens_nettie', pin='firstmark:nettie'),
    step('marta', 'Bring both mittens to Marta Hask at the smithy in Firstmark', 'signal:mittens_marta', pin='firstmark:marta', done=['set:mittens_told=yes'])], reward=['firstmark:firstmark_steel*4', 'coin*15', 'xp:380'])
for who in ('firstmark:nettie', 'museum:nettie_hurt'):
    at(who, node(when={'quest:mittens': 'step:nettie'}, text=['Orange. Left. I have had it since before I could write labels.', 'It says "not mine". That is the first one I ever wrote. Take it, it has been waiting for the other one.'], ask=[opt('Thank you, Nettie.', do=['give:left_mitten', 'signal:mittens_nettie'])]))
ends('firstmark:marta', 'mittens', 'marta', 'seventh_expedition:resolution', 'She kept it.', take=['take:left_mitten', 'take:seventh_expedition:orange_mitten'],
     before=['*She puts one inside the other.*', 'She always said that the left one was in the tent. She always said that.'], keep=['So she is up there, holding a door shut.', 'I bet she says that her hands are warm. ... Liar.'],
     free=['She could walk home, then. If she wants.', 'I will leave the forge lit. It is not for her. It is just lit.'], share=['One month a year.', 'Good. That gives me eleven to think of what to say.'])
hint('firstmark:marta', 'mittens', ['seventh_expedition'], ['You were in the Yard. You have the dust.', 'I had orange mittens. When I was six. ... Never mind. It is a stupid thing to ask.'], 'Ask it anyway.')

quest('third_door', 'Bread Stair, Third Door', cat='world', giver='carrier', why='Three letters for a street that is not in the valley.', steps=[
    step('two', 'Get two Letters for Nowhere from Fenwick Byrd. He turns up wherever you go', 'have:firstmark:small_letter*2', pin='carrier', any=True),
    step('three', 'Get a third one: beat the Late Coach at the Coach Halt on the old road. If you have beaten it before, right-click the stone there to fight it again', 'have:firstmark:small_letter*3', pin='firstmark:coach_halt', any=True),
    step('dob', 'Bring all three to Dob of the Bread Stair, the cook in the walking town of the Last Migration', 'signal:third_door_dob', pin='last_migration:dob'),
    step('back', 'Tell Fenwick Byrd. He turns up wherever you go', 'signal:third_door_back', pin='carrier', done=['set:letters_told=yes'])], reward=['last_migration:treadwool*4', 'firstmark:firstmark_steel*3', 'last_migration:barley_flat*4', 'coin*18', 'xp:320'])
for how, text in dict(keep=['"Bread Stair, third door." We pass it on the ninth day.', 'I will read them to her on the step. Then we walk on. She will want to answer all of them.'], free=['Third door? I am IN the third door.', 'They ask if there is any left. They are three hundred years late for dinner, and there IS.'],
                      share=['One for each kitchen, and one for the road.', 'Then there is always somebody in.'], before=['That is my name! I mean, it is what I am called. There is no stair.', 'They all ask the same thing. "Is there any left?" Somebody out there missed dinner.']).items():
    at('last_migration:dob', node(when={'quest:third_door': 'step:dob', 'item:firstmark:small_letter': 3, **({} if how == 'before' else {'last_migration:resolution': how})}, text=text, ask=[opt('It took a while to find you.', do=['take:firstmark:small_letter*3', 'signal:third_door_dob'])]))
at('last_migration:dob', node(when={'quest:third_door': 'step:dob'}, text=['Three letters, for ME? Where are they?'], ask=[opt('I will bring all three.')]))
hint('last_migration:dob', 'third_door', ['last_migration'], ['Nobody ever writes to us. They would not know where to send it.', 'If you ever see a letter for the Bread Stair, that is me. It is a silly thing to say. But that is me.'], 'I have seen one.')

# --- visitors: somebody turns up in one world because of what was decided in another -----------------------------------
VISITORS = [  # id, name, job, from, stands at, look, shop, keep, free, share
    ('ada', 'Ada Kemp', 'Fitter from Stoke, off shift', 'buried_sun', 'sleeping_kingdom:second_bed', person('#d8a888', '#5a3a2a', '#c4573a', '#4a3a36', style='apron', hat='goggles'), [('coin*4', 'buried_sun:stoke_lantern*2'), ('coin*3', 'buried_sun:crab_bun*2')],
        'They sent me for a lie-down. It is so quiet here that I can hear our knocking.', 'Dark here as well. But here it is MEANT to be dark. It makes all the difference.', 'I swapped my Thursday for a nap. Best trade I ever made.'),
    ('greta', 'Greta Anvers', 'Nailmaker from Stoke', 'buried_sun', 'borrowed_moon:returns_bench', person('#c98f6a', '#8a8078', '#5a4a3a', '#33404f', style='apron', hair_style='bun', age='old'), [('coin*6', 'buried_sun:embersteel*1'), ('borrowed_moon:stone_chit*4', 'iron_nugget*8')],
        'We have a good warm lamp and I wanted to see what is over it. It is this. It is a lot.', 'We have a hole in the roof now. I looked up through it and saw YOU people.', 'It is our street’s day off from the sun, so I came to see the moon.'),
    ('pom', 'Pom Four', 'Came down the pipe', 'borrowed_moon', 'buried_sun:landing', person('#b9805a', '#3a2418', '#8fb1c9', '#33404f', style='coat', age='child'), [('coin*4', 'borrowed_moon:moon_lamp*2'), ('coin*3', 'borrowed_moon:stilt_cheese*2')],
        'My feet stick to the floor here. Is it broken?', 'We live down here now. I fell over eleven times. I am going to do twelve.', 'I carried a bucket of weight home. It was a very light bucket and then it was not.'),
    ('wilma', 'Wilma Tuck', 'Night nurse', 'sleeping_kingdom', 'bone_orchard:rim', person('#e8c9a8', '#6a5a7a', '#7c8fd0', '#4a4a68', style='robe', hair_style='bun'), [('coin*3', 'sleeping_kingdom:nettle_tea*2'), ('coin*12', 'sleeping_kingdom:dreamweave*1')],
        'I know that kind of breathing. He is not asleep, he is pretending. They all do it.', 'Nobody needs a night nurse any more. Then I heard that somebody here snores like a landslide.', 'It is my waking week. I thought I would sit with somebody large.'),
    ('mercy', 'Mercy Halfpenny', 'From Everwell. New to weather', 'false_heaven', 'bone_orchard:winnow_chairs', person('#e8c0a0', '#d8c8a0', '#f1ece0', '#d9b25a', style='robe', hair_style='long'), [('coin*3', 'false_heaven:ever_bread*2'), ('coin*8', 'false_heaven:bell_metal*1')],
        'Things here go brown and fall off, and nobody files it.', 'I had a cough on Monday. On Wednesday it was GONE. Is it always like that?', 'My street’s evening is in the autumn. I thought I had better see one first.'),
    ('rowan', 'Rowan Quill', 'Seeds, from the orchard', 'bone_orchard', 'last_migration:latch_desk', person('#6a4a38', '#2a2024', '#6e7f3a', '#5a4a38', style='coat', hat='straw'), [('coin*3', 'bone_orchard:marrowfat_peas*4'), ('coin*3', 'bone_orchard:rosemary_loaf*1')],
        'We have a neighbour nine hundred feet long who will not lie down. You people would like him. He used to walk.', 'We have so much wheat that I was told to go and find somebody hungry.', 'I tell a stranger’s story once a year. It has a caravan in it. I wanted to get the wheels right.'),
    ('tally', 'Tally Two', 'Clerk, measuring', 'borrowed_moon', 'last_migration:latch_desk', person('#e8c9a8', '#5a3524', '#3a4a66', '#2a2a38', style='uniform', hat='cap'), [('coin*3', 'borrowed_moon:stilt_cheese*2'), ('coin*6', 'borrowed_moon:staple_iron*2')],
        'I am only looking at the road. I am not taking any. ... I have been asked to say that first.', 'I am bringing something back. It is large, and I have lost the slip.', 'May we have the use of this milestone for one year? You can say no. It is on the form now, you can say no.'),
    ('hobday', 'Hobday Stone', 'Mason of the First', 'seventh_expedition', 'last_migration:bridge_end', person('#e3b99a', '#c9c4b8', '#cfc6ae', '#8d8570', style='apron', hair_style='beard', age='old'), [('coin*3', 'seventh_expedition:waitwheat_bread*2'), ('coin*3', 'stone_bricks*16')],
        'We passed here three hundred years ago, and something behind us went crack. We never looked round. I have looked round.', 'I walked out of the Yard and straight to the crack. I have a bucket of mortar. It is a start.', 'I get one month a year outside. I have brought a trowel.'),
    ('pip', 'Pip Loam', 'From the orchard, asking', 'bone_orchard', 'seventh_expedition:practice', person('#8a5a42', '#3a2418', '#b98a4b', '#4a3a2e', style='rags', age='child', hair_style='short'), [('coin*3', 'bone_orchard:pea_soup*1'), ('coin*3', 'bone_orchard:medlar_jam*2')],
        'One of ours still waves. I came to ask which of you waved at him first.', 'Ours are all bread now. I brought you some. Nobody said what to do about that, so I just brought it.', 'I tell the one about the morning it happened. I came to see what it looked like from this side.'),
    ('dunn', 'Corporal Dunn', 'On leave from the Yard', 'seventh_expedition', 'false_heaven:cafe', person('#c98e6b', '#4a3a2a', '#8a6a4a', '#5a5a60', style='uniform', hat='cap'), [('coin*3', 'seventh_expedition:canteen_soup*1'), ('coin*10', 'seventh_expedition:proofsteel*1')],
        'I have the afternoon off from holding something shut. My arms do not believe it.', 'Forty-one years I wanted to go somewhere else. It is very clean, isn’t it.', 'Next opening is in the spring. Until then I am practising sitting down.'),
    ('bay', 'Bay of the Low Wall', 'Walker', 'last_migration', 'false_heaven:bell_street', person('#c98e6b', '#7a4a2a', '#50738a', '#5a4634', style='coat', hat=('hood', '#a8604a')), [('coin*3', 'last_migration:barley_flat*3'), ('coin*5', 'last_migration:treadwool*2')],
        'Nice stairs. We go past some very like them every sixty days.', 'I have a door now. I shut it behind me to come here. I went back twice to look at it.', 'It is my season out. You have no idea how loud your streets are when you stand still on them.'),
]
for id, name, job, src, spot, look, shop, *say in VISITORS:
    npc(id, name, job, look=look, shop=shop, idle=['Is it always like this here?', 'We do that differently, at home.', 'I shall tell them about this. They will not believe it.'],
        talk=[*[node(when={f'{src}:resolution': how}, text=[t], ask=[opt('What did you bring?', do=['shop']), opt('Welcome.')]) for how, t in zip(('keep', 'free', 'share'), say)], node(text=['I only came to look.'], ask=[opt('Welcome.')])])
    change(when={f'{src}:resolution': 'known'}, ops=[spawn(id, f'point:{spot}')])

npc('nib', 'Nib Strake', 'Minds one half of a valve', look=person('#b9805a', '#2a2024', '#d9b25a', '#3a3a48', style='apron', hat='goggles', age='child', hair_style='bun'), voice=1.35, idle=['Quarter turn. Quarter turn back.', 'If I whistle, it is their turn.', 'I have a chair AND a whistle.'],
    talk=[node(text=['Two taps means they are cold up there. One tap means thank you.', 'Yesterday I got nine taps. I think that was a song.'], ask=[opt('Tap them one from me.', do=['popup:TAP']), opt('Carry on.')])])
change(when={'heat_line': 'share'}, ops=[spawn('nib', 'point:buried_sun:foreign_pipe')])
npc('aunt', 'Somebody’s Aunt', 'Asleep', look=person('#e8c0a0', '#c9c4b8', '#7a4a7a', '#4a3a50', style='dress', age='old', hair_style='bun', face='sleepy'), voice=.9, idle=['Zzz.', 'Zzz ... no, after you ...', 'Zzz ... is it still Tuesday ... good ...'])
change(when={'evening_inn': 'hung'}, ops=[spawn('aunt', 'point:firstmark:inn_corner')])

# --- what is left of a finished link: somebody who would not be there without you, and one more letter --------------------
CAME = [  # id, quest, last step, fact, name, job, stands at, look, lines, idle, answer
    ('hinge', 'missing_third', 'ottoline', 'third_found', 'Wick Halloran', 'Sent up with an oil can', 'borrowed_moon:empty_kitchen', person('#c98e6b', '#7a4a2a', '#8a5a34', '#4a4038', style='apron', hat='cap'),
        ['Ottoline says every third Monday. I said the moon has no Mondays. She said it has now.', 'It is our bakery. I am standing in our bakery, and it weighs nothing.'], ['Drip. Drip. ... It falls very slowly.', 'This one squeaks in our dialect.'], 'Mind the third hinge.'),
    ('peas', 'eleven_forty', 'medlar', 'heel_told', 'Clem Boyce', 'Brings peas. Not sorry', 'seventh_expedition:timetable', person('#8a5a42', '#5a3524', '#6e7f3a', '#5a4a38', style='coat', hat='straw'),
        ['My aunt sends peas. She says to say that it is not an apology, it is peas.', 'They have written "11:40, orchard, sorry" on the timetable. In ink. I was not going to cry about a timetable.'], ['Peas. Still peas.', 'Eleven thirty-eight. ... Eleven thirty-nine.'], 'They look like good peas.'),
    ('watering', 'names', 'medlar', 'names_told', 'Tace Orme', 'Waters the white row', 'bone_orchard:palm', person('#e8c0a0', '#d8c8a0', '#f1ece0', '#6e7f3a', style='dress', hat='straw', age='old'),
        ['My name was on that wall for a long time. Then somebody said it out loud, and I thought, that is me. I had better go and see.', 'The third tree is mine. It is doing better than I expected of me.'], ['A little for you. A little for you.', 'Two hundred and thirty-six. I only do the front row before lunch.'], 'It suits you.'),
    ('uncle', 'evening_bed', 'medlar', 'evening_bed', 'Somebody’s Uncle', 'Asleep', 'bone_orchard:marl_ear', person('#c98e6b', '#8a8078', '#4e5a6a', '#4a4038', style='coat', age='old', hair_style='beard', face='sleepy'),
        ['Zzz. ... I only sat down to get out of the wind.', '... Zzz. He snores out there and I snore in here. It goes well together.'], ['Zzz.', 'Zzz ... mind the peas ...', 'Zzz ... nine o’clock ... lovely ...'], '(Walk away quietly.)'),
    ('reader', 'torn_page', 'tib', 'torn_page', 'Osric Pell', 'Reads the page to whoever asks', 'seventh_expedition:table', person('#6a4a38', '#c9c4b8', '#5a5a68', '#33404f', style='robe', age='old'),
        ['"We were not asked. We say no." That is the end of it. For three hundred years the log stopped at "We were".', 'People come and stand here. Then they go and write to somebody.'], ['It fits. I check it every morning.', 'Next, please. There is no next. There is room, is all.'], 'Read it once more.'),
    ('drawing', 'last_sight', 'iddo', 'sight_told', 'Minnow of the Fold', 'Six. Has a question', 'last_migration:footprint', person('#8a5a42', '#2a2024', '#c98a3a', '#4a6a98', style='coat', age='child'),
        ['A WORM drew it. From INSIDE a giant. And I think this is his FOOT.', 'I want to be a worm. Iddo says I have to finish the stairs first.'], ['One gate. One tree. Eleven stairs. I counted.', 'What does up feel like?'], 'It feels like more stairs.'),
    ('spoon', 'third_door', 'back', 'letters_told', 'Ada Stair', 'Writes back. To everybody', 'last_migration:old_fire', person('#c98f6a', '#3a2418', '#a8604a', '#5a4634', style='apron', hair_style='bun'),
        ['Dear Sir or Madam, yes, there is some left. It is barley. Please bring a bowl.', 'I have written that forty times today. The man with the bag says that it is his favourite kind of heavy.'], ['Yes, there is some left. New line.', 'How do you spell "come in"?'], 'Exactly like that.'),
    ('mitten', 'mittens', 'marta', 'mittens_told', 'Posy Arkell', 'Second-best mittens', 'seventh_expedition:homefire_deck', person('#e8c0a0', '#a85a3a', '#e8843a', '#4a4a58', style='coat', age='child', hat=('bandana', '#b9541a')),
        ['Somebody called Marta sent a whole box. All orange. All left.', 'She wrote "you will only lose the others". She has never even MET us.'], ['Left. Left. Left. Left.', 'My hands are warm. That is not a lie, you can check.'], 'They are. I checked.'),
    ('morning', 'dawnecho', 'try', 'dawnecho_told', 'Harriet Boon', 'Up early', 'workshop:dawnecho', person('#b9805a', '#6a5a7a', '#ffb347', '#3a4a7c', style='dress', hair_style='long'),
        ['It said good morning to me. Nobody had said it for a year, and then a wall did.', 'I come every day now. I bring my own chair, so that it does not have to say it to a floor.'], ['Good morning. ... See? It says it back.', 'You have to leave a gap for it to answer.'], 'Good morning.'),
]
for id, q_, last, fact, name, job, spot, look, text, idle, reply in CAME:
    npc(id, name, job, look=look, idle=idle, talk=[node(text=text, ask=[opt(reply)])])
    change(when={fact: 'known'}, ops=[spawn(id, f'point:{spot}')])

for id, how, name, job, look, text, idle in (
        ('red_coat', 'free', 'Junia, the oldest of three', 'Has a red coat', person('#e8c9a8', '#3a2418', '#c4322a', '#2a2a38', style='coat', age='child'), ['It has POCKETS. We never had weather, so we never had pockets.', 'There were forty pairs of socks in the pipe. We thought that it was broken. It was socks.'], ['I am cold! Look! I am wearing a COAT!', 'One pocket is for the other pocket’s things.']),
        ('pipe_post', 'keep', 'Junia, the oldest of three', 'Writes to a pipe', person('#e8c9a8', '#3a2418', '#8fb1c9', '#2a2a38', style='uniform', age='child'), ['Corr writes to Stoke once a week. I do the drawings, because we have no weather to write about.', 'They wrote back. They have a child in a coat, indoors. I drew her a sun. I do not know if it is right.'], ['Is this what a sun looks like?', 'It hums when a letter is in it.'])):
    npc(id, name, job, look=look, idle=idle, voice=1.4, talk=[node(text=text, ask=[opt('It is a good one.')])])
    change(when={'heat_line': how}, ops=[spawn(id, 'point:borrowed_moon:boiler_hall')])

for who, nodes in AT.items(): npc('at__' + who.replace(':', '__'), 'Between the Worlds', look=NOBODY, talk=nodes)

# After "A Bench in Bell Street" only Crane's coat is left, wherever Crane stood before.
for ns, more in dict(buried_sun={}, sleeping_kingdom={}, last_migration={'last_migration:resolution': 'known'}).items():
    change({'false_heaven:crane': 'gone', **more}, [gone(f'{ns}:crane')])
