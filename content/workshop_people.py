"""Who lives in the workshop, what they say, and what there is to do."""
from wk import *
from workshop_builds import nearly, wire, EYES, PINE, CHALK, BLUE, IRON, BRASS, COPPER, DARK, LINE, INK, PAPER

RES = 'resolution'
WORLDS = dict(cold='buried_sun', road='last_migration', night='sleeping_kingdom', bone='bone_orchard', tide='borrowed_moon', proof='seventh_expedition')


# --- Jot --------------------------------------------------------------------------------------------------------------
def jot(n):
    """Paper first. Every finished isle fills in one more part: ears, scarf, boots, belly, tail, bell, hat."""
    c = lambda k, col: col if n >= k else '#f6f2e6'; pat = lambda k: 'fur' if n >= k else 'chalk'; P0 = '#fbf8ee'
    ear, scarf, boot, belly, tip, bell, hat = c(1, '#4f9be0'), c(2, '#e87a2c'), c(3, '#8a5a34'), c(4, '#f3d36a'), c(5, '#ffffff'), c(6, '#c9d3dc'), c(7, '#b8502c')
    body = [B((-4, 0, -3), (8, 8, 7), P0, 'chalk'), B((-3, .6, -3.6), (6, 6, 1), belly, pat(4)), B((-4.6, 6.4, -3.8), (9.2, 2, 8.4), scarf, 'cloth' if n >= 2 else 'chalk'), B((2, 2, -4.4), (2, 5, 1), scarf, 'cloth' if n >= 2 else 'chalk')] + ([B((-1, 5.2, -4.8), (2, 2, 2), bell, 'metal')] if n >= 6 else [])
    head = [B((-5.5, 0, -5), (11, 9, 9), P0, 'chalk'), *[B((s * 3 - 1.2, 3, -5.7), (2.4, 3.6, 1), INK, 'plain') for s in (-1, 1)], *[B((s * 3 - .2, 5, -6), (1, 1, 1), '#ffffff', 'glow', True) for s in (-1, 1)], B((-.8, 2, -5.8), (1.6, 1, 1), INK, 'plain'), B((5.2, 4, -4), (1, 1, 7), '#e9b94a', 'wood'), B((5.2, 4, -5), (1, 1, 1), INK, 'plain')]
    if n >= 7: head += [B((-5, 8.6, -5), (10, 1, 9), hat, 'cloth'), B((-3, 9.4, -3), (6, 4, 6), hat, 'cloth'), B((1.6, 11, -3.6), (1, 4, 1), '#4f9be0', 'feathers')]
    ears = [P('ear_r', (-3.6, 21, -1), [B((-2, 0, -.8), (4, 9, 1.6), ear, pat(1)), B((-1, 1, -1.2), (2, 6, .8), '#f3c9c0', 'plain')], rot=(0, 0, 14), role='ear'),
            P('ear_l', (3.6, 21, -1), wire(-2, 0, -.8, 4, 9, 1.6, ear if n else LINE, .8) if n < 5 else [B((-2, 0, -.8), (4, 9, 1.6), ear, 'fur'), B((-1, 1, -1.2), (2, 6, .8), '#f3c9c0', 'plain')], rot=(0, 0, -14), role='ear')]
    return [P('body', (0, 4, 0), body, role='body'), P('head', (0, 12, -1), head, role='head'), *ears, P('tail', (0, 7, 4), [B((-1.5, -1, 0), (3, 3, 6), P0, 'chalk'), B((-2, -1.5, 5), (4, 4, 4), tip, pat(5))], rot=(30, 0, 0), role='tail'),
            *[P(f'arm_{a}', (s * 4, 11, 0), [B((-1 if s > 0 else -1, -5, -1), (2, 5, 2), P0, 'chalk')], rot=(0, 0, s * 12), role='arm') for s, a in ((-1, 'r'), (1, 'l'))], *[P(f'leg_{a}', (s * 2.2, 4, 0), [B((-1.6, -4, -2.6), (3.2, 4, 5), boot, pat(3))], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]]


for i in range(1, 8): mob(f'jot_{i}', 'Jot', jot(i), hits=50, mood='calm', voice='small', text='Drawn, not made. Stays anyway.')
npc('jot', 'Jot', 'Half drawn', jot(0), voice=2.0, idle=['(draws you, a bit too tall)', '(draws a cup, then a second cup)', '(rubs something out, very fast)', '(sits on your foot)'], talk=[
    node(when={RES: 'keep', 'isles_n': ['1', '2', '3']}, text=['(Jot has drawn a small door on the ground. Jot sits down in front of it.)'], ask=[opt('Sit down as well.', do=['signal:jot_sat', 'popup:...']), opt('Come on, Jot.')]),
    node(when={'quest:empty_throne:sign_making': 'step:sign'}, text=['(Jot looks at the sheet for a long time. Then it draws itself, very small, at the bottom.)', '(It draws you next to it. The right height, this time.)']),
    node(when={'isles_n': '7'}, text=['(Jot draws somebody from behind: a door, a bag, and four short strokes beside it.)', '(Jot will not say what the strokes are.)'], ask=[opt('Who is that?', goto='who'), opt('It is a good drawing.', do=['popup:!'])]),
    node('who', text=['(Jot points at the drawing. Then at the lamp you left on. Then hides behind its own ear.)']),
    node(when={'quest:one_short': 'step:bridge'}, text=['(Jot draws three planks and an arrow.)', '(Jot is not standing very close to you.)']),
    node(when={'quest:one_short': 'step:wet'}, text=['(Jot draws a very small island with a very small tree.)', '(The tree has a question mark.)']),
    node(when={'quest:one_short': 'step:nearly'}, text=['(Jot draws a big round shape with one arm, and counts on its fingers. It stops at five.)']),
    node(when={'quest:one_short': 'step:later'}, text=['(Jot draws a hundred small eyes, and then, after some thought, a hundred small smiles.)']),
    node(when={'quest:side_by_side': 'active'}, text=['(Jot draws two sheets of paper holding hands.)']),
    node(when={'isles_n': ['1', '2', '3', '4', '5', '6']}, text=['(Jot shows you its newest colour. Then shows you again, in case you missed it.)'], ask=[opt('Very smart.', do=['popup:<3']), opt('What should I do next?', goto='next')]),
    node('next', text=['(Jot draws an island with something missing in the middle, and holds it up to you.)']),
    node(text=['(Jot draws you. You have three arms. Jot looks at you and rubs one out.)'], ask=[opt('Hello, Jot.', do=['popup:!']), opt('That is a good likeness.', do=['popup:<3'])])])

# --- the things of the house ------------------------------------------------------------------------------------------
spare = [P('body', (0, 9, 0), [B((-5, 0, -4), (10, 13, 8), BRASS, 'metal'), B((-6, 3, -5), (12, 7, 10), BRASS, 'metal'), B((-2, 12, -5.4), (4, 2, 1), INK, 'cloth'), B((-3, 0, -5.2), (6, 9, 1), CHALK, 'cloth'), B((-1, 4, 4.8), (2, 2, 3), IRON, 'metal')], role='body'), P('head', (0, 22, 0), [B((-4, 0, -4), (8, 7, 8), BRASS, 'metal'), B((-3, 7, -3), (6, 2, 6), BRASS, 'metal'), B((-1, 9, -1), (2, 2, 2), IRON, 'metal'), B((-3, 3, -4.6), (2, 2, 1), '#fff3cf', 'glow', True), B((1, 3, -4.6), (2, 2, 1), '#fff3cf', 'glow', True), B((-3, 1, -4.8), (6, 1, 1), DARK, 'fur')], role='head'),
         P('arm_l', (6.5, 19, 0), [B((-1, -8, -1), (2, 9, 2), IRON, 'metal'), B((-1, -8, -8), (2, 2, 8), IRON, 'metal')], role=None), P('tray', (4, 11, -9), [B((-7, 0, -5), (14, 1, 9), BRASS, 'metal'), B((-5, 1, -3), (3, 3, 3), CHALK, 'plain'), B((2, 1, -3), (3, 3, 3), CHALK, 'plain')]), P('arm_r', (-6.5, 19, 0), [B((-1, -11, -1), (2, 12, 2), IRON, 'metal'), B((-1.5, -13, -1.5), (3, 3, 3), CHALK, 'cloth')], role='arm'), *[P(f'leg_{a}', (s * 2.6, 9, 0), [B((-1.2, -9, -1.2), (2.4, 10, 2.4), IRON, 'metal'), B((-2, -9, -4), (4, 2, 6), BRASS, 'metal')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]]
huff = [P('body', (0, 3, 0), [B((-8, 0, -9), (16, 3, 20), PINE, 'wood'), B((-1, -3, -8), (2, 3, 18), DARK, 'wood'), B((-7, 3, -7), (14, 6, 16), '#8a4a32', 'stripes')]), P('lid', (0, 12, 10), [B((-8, 0, -19), (16, 3, 20), PINE, 'wood'), B((-6, -3, -17), (12, 3, 15), '#7a3f2a', 'stripes'), B((-4, 3, -14), (3, 4, 2), CHALK, 'plain'), B((1, 3, -14), (3, 4, 2), CHALK, 'plain'), B((-3, 4, -14.6), (1.4, 2, 1), INK, 'plain'), B((2, 4, -14.6), (1.4, 2, 1), INK, 'plain'), B((-5, 7, -14.4), (4, 1, 2), DARK, 'fur'), B((1, 7, -14.4), (4, 1, 2), DARK, 'fur'), B((-1.5, 1, 1), (3, 2, 7), DARK, 'wood')], rot=(7, 0, 0), role='jaw'), P('nose', (0, 7, -8), [B((-3, -2, -4), (6, 5, 4), IRON, 'metal'), B((-1.5, -.5, -9), (3, 3, 6), IRON, 'metal')])]
tall = [P('body', (0, 14, 0), [B((-9, 0, -6), (18, 34, 12), DARK, 'wood'), *[B((-8, y, -6.7), (16, 5, 1), PINE, 'wood') for y in (1, 7, 13, 25)], *[B((-1, y + 2, -7.4), (2, 1, 1), BRASS, 'metal') for y in (1, 7, 13)], B((-8, 19, -10), (16, 5, 5), PINE, 'wood'), B((-7, 22, -9.4), (14, 3, 3), CHALK, 'letters'), *[B((s * 4 - 1.5, 26, -7.2), (3, 3, 1), BRASS, 'metal') for s in (-1, 1)], *[B((s * 4 - .5, 26.6, -7.8), (1, 2, 1), INK, 'plain') for s in (-1, 1)], B((-10, 34, -7), (20, 2, 14), DARK, 'wood'), B((-4, 36, -3), (8, 5, 6), '#5a86b0', 'plain')], role='sway'), *[P(f'leg_{a}{b}', (s * 7, 14, z), [B((-1.5, -14, -1.5), (3, 14, 3), DARK, 'wood'), B((-2, -14, -2.6), (4, 2, 5), BRASS, 'metal')], role='leg') for s, a in ((-1, 'r'), (1, 'l')) for z, b in ((-4, 'f'), (4, 'b'))]]
scare = [p for p in person('#d8bd82', '#c9a35c', '#8a5a34', '#5a6b4a', 'rags', 'straw', 'long', face='sleepy') if p['name'] != 'arm_l'] + [P('stub', (7, 22, 0), [B((-1, -3, -1.5), (3, 4, 3), '#d9b77e', 'fur')], role='arm'), P('sprout', (3, 34, 0), [B((0, 0, 0), (1, 4, 1), '#5e8f3e', 'plain'), B((-2, 3, -1), (5, 1, 3), '#a7cf62', 'plain')], parent='head', role='sway')]
kettle = [P('body', (0, 1, 0), [B((-5, 0, -5), (10, 8, 10), '#5a86b0', 'plain'), B((-4, 8, -4), (8, 2, 8), '#5a86b0', 'plain'), B((-1, 10, -1), (2, 2, 2), BRASS, 'metal'), B((-8, 3, -1), (3, 5, 2), '#5a86b0', 'plain'), B((5, 2, -1), (2, 5, 2), DARK, 'wood'), *EYES(3, -5.6, 2.4, INK), B((-3.4, 0, -5.8), (1, 3, 1), '#bfe3f5', 'glass')], role='bob')]
lamp = [P('body', (0, 0, 0), [B((-3, 0, -3), (6, 2, 6), IRON, 'metal'), B((-1, 2, -1), (2, 26, 2), IRON, 'metal')], role='sway'), P('head', (0, 28, 0), [B((-5, 0, -5), (10, 2, 10), IRON, 'metal'), B((-4, 2, -4), (8, 8, 8), '#ffd98a', 'glow', True), B((-5, 10, -5), (10, 3, 10), IRON, 'metal'), B((-3, 5, -4.6), (2, 2, 1), INK, 'plain'), B((1, 5, -4.6), (2, 2, 1), INK, 'plain')], role='head')]
clock = [P('body', (0, 5, 0), [B((-7, 0, -4), (14, 14, 8), DARK, 'wood'), B((-5, 2, -4.8), (10, 10, 1), CHALK, 'plain'), B((-6, 14, -4), (12, 3, 8), DARK, 'wood'), *EYES(7, -5.4, 2.4, INK), B((-2, 4, -5.4), (4, 1, 1), INK, 'plain')], role='bob'), *[P(f'leg_{a}', (s * 4, 5, 0), [B((-1.5, -5, -2), (3, 5, 4), BRASS, 'metal')], role='leg') for s, a in ((-1, 'r'), (1, 'l'))]]
stair = [P('body', (0, 0, 0), [B((-8, 0, -4), (16, 5, 8), '#fbfaf6', 'chalk'), B((-8, 5, 0), (16, 5, 4), '#fbfaf6', 'chalk'), *EYES(1.4, -4.8, 4, '#5a86b0')], role='bob')]
d114 = [P('drawer', (0, 0, 0), [B((-7, 0, -6), (14, 1, 12), DARK, 'wood'), B((-7, 1, -6), (14, 6, 1), PINE, 'wood'), B((-7, 1, 5), (14, 6, 1), PINE, 'wood'), B((-7, 1, -5), (1, 6, 10), PINE, 'wood'), B((6, 1, -5), (1, 6, 10), PINE, 'wood'), B((-1, 3, -7), (2, 1, 1), BRASS, 'metal')]), P('head', (0, 4, 0), [B((-4, 0, -3), (8, 8, 6), '#fbf7ea', 'chalk'), *EYES(4, -3.8, 2.4, INK), B((-1, 8, 0), (1, 4, 1), INK, 'plain'), B((2, 8, 0), (1, 2, 1), INK, 'plain')], role='bob')]
crane = person('#e2cdb8', '#b9b2a6', '#e9e7e0', '#8c8a86', 'coat', age='adult', extra=[P('ledger', (7, 14, -5), [B((-3, 0, -1), (6, 8, 2), '#5d4630', 'cloth'), B((-2.4, .5, -.6), (5, 7, 1.8), CHALK, 'letters')]), P('dust', (6, 24.4, 0), [B((-2, 0, -2), (5, .6, 4), '#ffffff', 'spots')])])


def three(keep, free, share): return [node(when={RES: r}, text=t if isinstance(t, list) else [t]) for r, t in (('keep', keep), ('free', free), ('share', share))]


npc('spare', 'SPARE', 'Steward', spare, voice=.95, size=1.05, idle=['Tea?', 'Two cups. One never knows.', 'The Maker is late, or I am early.', 'Mind the third stair. It is shy.', 'The shelf is Mr Quickly\'s. He sells halves of ideas. Once we are settled he will bring the finished ones.'], shop=[('last_part*1', 'salted_scone*4'), ('last_part*2', 'gate_key*1'), ('last_part*1', 'loupe*1'), ('iron_ingot*2', 'chalk_stick*8'), ('chalk_stick*2', 'pump_handle*1'), ('chalk_stick*2', 'stove_door*1'), ('chalk_stick*2', 'cart_wheel*1')], talk=[
    node(when={'quest:one_short': 'step:spare'}, text=["You're early. Or the Maker is late.", 'Tea?'], ask=[opt('Who is the Maker?', goto='maker'), opt('Thank you. Two sugars.', goto='sugar')]),
    node('sugar', text=['There is one lump. It has been in the family for some time.', 'You finished our bridge. Are you the apprentice?'], ask=[opt('I suppose I am.', goto='job'), opt('Who is the Maker?', goto='maker')]),
    node('maker', text=['Made worlds, in the main. Tried them out small, here, first.', 'Then somebody called, and the Maker went to see what it was.', 'I have kept the second cup warm since.'], ask=[opt('How long ago was that?', goto='long'), opt('What needs doing?', goto='job')]),
    node('long', text=['Oh, not long. Forty years since the last visit.', 'It was a short one. A few things off a shelf. The lamp was left on.'], ask=[opt('What needs doing?', goto='job')]),
    node('job', text=['Everything here is one part short. Take the loupe, it shows you which.', 'The pump wants a handle, the stove wants a door. They are in the forge hall, on the floor. I have asked them not to.'], ask=[opt('I will have a look.', do=['signal:met_spare'])]),
    node(when={'quest:one_short': 'step:cold'}, text=['The forge has gone cold. HUFF is taking it personally.', 'He is by the chimney. You will hear him.']),
    node(when={'quest:one_short': 'step:heat'}, text=['That is the heart plate. I had it down as lost.', 'Into the forge with it, before somebody uses it as a tray.']),
    node(when={'quest:side_by_side': 'step:table'}, text=['Two books, from two places that never met. How nice.', 'The drafting table is through there. Lay them side by side. The Maker always did.']),
    # Any two Accounts, one conversation each.
    node(when={'quest:side_by_side': 'step:read', 'accounts': 'sun_road'}, text=['Stoke sent "daylight, nine mains". The toll book has "daylight, by the main". Received.', 'And the toll book sent "true miles". Stoke wrote down "good roads".'], ask=[opt('They were sending each other things.', goto='each')]),
    node(when={'quest:side_by_side': 'step:read', 'accounts': 'sun_sleep'}, text=['Stoke sent daylight. Eider has "warmth, by the lower road". Received.', 'And Eider sent "one evening, dark blue". Stoke wrote only "sleep". They must have needed it.'], ask=[opt('They were sending each other things.', goto='each')]),
    node(when={'quest:side_by_side': 'step:read', 'accounts': 'road_sleep'}, text=['The toll book sent "true miles". Eider has "true miles, from the carriers". Received.', 'And Eider sent "one evening, dark blue". The toll book has "evenings, dark blue, weekly".'], ask=[opt('They were sending each other things.', goto='each')]),
    node('each', text=['So none of them ever managed alone. They only thought so.', 'And both books have nine addresses. I do not know nine places.'], ask=[opt('One of them is scraped out.', when={'buried_sun:resolution': 'known'}, goto='scraped'), opt('Then somebody has to connect them again.', goto='next_gates')]),
    node('scraped', text=['With great care, too. Somebody sat down to do that.', 'I would not ask who. I would ask why they were sorry.'], ask=[opt('What do we do now?', goto='next_gates')]),
    node('next_gates', text=['A gate wants a keystone from both ends. You have brought back stone from two worlds.', 'That is enough for three more frames. I have put them on a tray.'], ask=[opt('I will take the tray.', do=['signal:read_accounts'])]),
    node(when={'false_heaven:resolution': 'known', 'empty_throne:gate': 'open'}, text=['I have been dusting that coat rack for as long as I have had arms.', 'It is not a coat rack, is it?'], ask=[opt('No.', goto='rack'), opt('It is a very good coat rack.', goto='rack')]),
    node('rack', text=['I did wonder why nobody hung anything on it.', 'Take a scarf. Bring back both ends.']),
    node(when={'false_heaven:gate': 'open'}, text=['The frame with NOT THIS ONE on it has started to hum.', 'I wrote that tag to dictation. The Maker did not say why. The hand was not steady.'], ask=[opt('Then I should go and see.'), opt('What do you sell?', do=['shop'])]),
    node(when={RES: 'keep'}, text=['It is very quiet downstairs. Everything is labelled.', 'Jot will not come in for tea.'], ask=[opt('What do you sell?', do=['shop']), opt('How is everybody?', goto='all')]),
    node(when={RES: 'free'}, text=['Four hundred drawers, all empty. I have been airing them.', 'There is a postcard. The handwriting slopes.'], ask=[opt('What do you sell?', do=['shop']), opt('How is everybody?', goto='all')]),
    node(when={RES: 'share'}, text=['The table is too short. We put a door on the end of it.', 'Somebody new sat down today. They have wheels where one has knees.'], ask=[opt('What do you sell?', do=['shop']), opt('How is everybody?', goto='all')]),
    node('all', text=['Fed. Mostly finished.', 'If you want to be useful, the slate by the door has a wish on it. There is always a wish on it.']),
    node(text=['You are very welcome here.', 'I always lay for two.'], ask=[opt('What do you sell?', do=['shop']), opt('Tell me about the Maker.', goto='elbows')]),
    node('elbows', text=['Tall. Or that was the ladder. We only ever saw the back.', 'But I would know those elbows anywhere.'])])

npc('huff', 'HUFF', 'Bellows', huff, voice=.6, idle=['Hhhff.', 'Another sword. Lovely.', 'Do not get up. I never do.', 'I had a holiday planned. In the year of the big wind.', 'My ring is gone. I have not moved since. I did not move before, either.'], talk=[
    node(when={'quest:one_short': 'step:cold'}, text=['Hhhff. No heart plate, no heat. No heat, no me.', 'It was taken in the night. One deep footprint, one shallow, all the way to the edge.'], ask=[opt('Who has one deep foot?', goto='who'), opt('I will follow them.', do=['signal:met_huff'])]),
    node('who', text=['Hhhff. NEARLY. Good lad. Big lad. One arm.', 'The Maker was called away before the left one. He has been trying arms on ever since.'], ask=[opt('I will talk to him.', do=['signal:met_huff']), opt('That is why everything here lacks a part?', goto='parts')]),
    node('parts', text=['Hhhff. He tried the pump handle on. He tried the stove door on.', 'It was not a good winter for the stove.'], ask=[opt('I will follow the prints.', do=['signal:met_huff'])]),
    node(when={'quest:huff_holiday': ['step:coal', 'step:feed']}, text=['Hhhff. Keep her fed and do not talk about cooling.', 'I shall be on the other side of the island. It is as far as I have ever been.']),
    node(when={'forge': 'lit', 'quest:huff_holiday': 'new'}, text=['Hhhff. Warm again. I had almost got used to resting.', 'I would like a holiday. One night. The other side of the island.'], ask=[opt('I will keep the forge hot for you.', do=['start:huff_holiday']), opt('What does the forge need next?', goto='need')]),
    node('need', text=['Hhhff. Two of something a great one left behind, eight of the local metal, one clever bit.', 'Every world you put in order makes me hotter. I did not ask for that.']),
    node(when={RES: 'share'}, text=['Hhhff. He gave the new hand away. To a thing with wheels.', 'So now somebody has to work me by foot. You have feet.']),
    *three('Hhhff. Quiet below. I can hear myself, which nobody should have to.', 'Hhhff. There is a draught from the drawers. I rather like it. It does half my job.', 'Hhhff.')[:2],
    node(text=['Hhhff. I am a bellows. I have one thought at a time and it goes out again.'], ask=[opt('What does the forge need?', goto='need')])])

npc('tall_order', 'TALL ORDER', 'Cabinet', tall, voice=.8, idle=["It's in the third drawer. It has always been in the third drawer.", 'Hands.', 'Finished things stop changing. Think about that.', '(shuts a drawer you were looking into)'], shop=[('last_part*1', 'blank_tag*2'), ('last_part*2', 'kite*1'), ('last_part*3', 'tacksteel*4'), ('tacksteel*4', 'last_part*1')], talk=[
    node(when={'quest:one_short': ['step:pump', 'step:stove']}, text=['A handle and a door. Third drawer. No.', 'Then the floor of the forge hall. I do not make the rules, I am the place where they are kept.']),
    node(when={'quest:underneath': 'new', 'forge': 'lit'}, text=['There is a shelf that is not in my inventory.', 'It is under the house. Somebody packed there in a hurry, and I was not told.'], ask=[opt('I will look at it for you.', do=['start:underneath']), opt('What do you keep?', do=['shop'])]),
    node(when={'quest:underneath': 'step:tell'}, text=['Well?'], ask=[opt('A clean patch in the dust, the shape of a satchel. And a bowl.', do=['signal:told_tall'], goto='satchel')]),
    node('satchel', text=['One satchel. Out. Forty years ago. I shall write it down.', 'The bowl says HIS. We never had a him.']),
    node(when={RES: 'free'}, text=['Four hundred drawers. I counted them shut. I now count them open.', 'It is not the same number.'], ask=[opt('What do you keep?', do=['shop']), opt('Which side are you on?', goto='side')]),
    node(when={RES: 'share'}, text=['One creature a week, they said. It is sitting in my second drawer. It hums.', 'I have not asked it to stop.'], ask=[opt('What do you keep?', do=['shop']), opt('Which side are you on?', goto='side')]),
    node(text=['Blueprints, tags, spare hinges, regrets. All in order.', 'Kindly do not finish me.'], ask=[opt('What do you keep?', do=['shop']), opt('Which side are you on?', goto='side'), opt('What was the Maker like?', goto='maker')]),
    node('side', text=['The Shelf. We hold that a thing half done can still be anything.', 'The Bench wants to be finished, whatever it costs. They have never been a wardrobe.']),
    node('maker', text=['Short. Reached the third drawer and no higher. That is why it is always the third drawer.', 'Sharp elbows.'])])

npc('last_but_one', 'LAST BUT ONE', 'Gardener', scare, voice=.85, idle=["Don't thank me. Thank the bean.", 'Up you come. That is it.', 'Shh. They are listening.', '(to a seedling) No, you look fine.'], shop=[('raincress*4', 'last_part*1'), ('last_part*1', 'garden_bed*2'), ('last_part*1', 'wheat_seeds*8'), ('cupmoss*4', 'bone_meal*8')], talk=[
    node(when={'quest:one_short': 'step:wet', 'item:cutting': 0, 'flag:had_cutting': False}, text=['WET CORNER. NEEDS A START. I have read that tag every morning.', 'Did somebody give you a cutting? Anything you grew will do, after a think. This bean will do at once.'], ask=[opt('Thank you.', do=['give:cutting', 'flag:had_cutting']), opt('I have my own.', do=['flag:had_cutting'])]),
    node(when={'quest:one_short': 'step:wet'}, text=['At the edge of the grass there is a stub of a bridge. Three planks, then it does the rest itself.', 'Put the cutting in the middle. Then stand back. It is shy, but not slow.']),
    node(when={'quest:place_at_table': 'new', 'forge': 'lit', 'isles_n': ['2', '3', '4', '5', '6', '7']}, text=['They eat at different times, the new ones. One eats standing up.', 'Somebody should cook something and make them sit.'], ask=[opt('I will cook.', do=['start:place_at_table']), opt('Anything for sale?', do=['shop'])]),
    node(when={'quest:place_at_table': 'step:tell'}, text=['Did they sit?'], ask=[opt('Everybody sat. Two of them even talked.', do=['signal:told_scare']), opt('Nearly.')]),
    node(when={RES: 'keep'}, text=['They are warm down there. That is something.', 'I had one at the back that was going to be a tree, I think.'], ask=[opt('Anything for sale?', do=['shop'])]),
    node(when={RES: 'share'}, text=['The new one waters. It has no arms, so it leans.', 'I had to thank it. I did not know what to do with my face.'], ask=[opt('Anything for sale?', do=['shop'])]),
    node(text=['Beds are for any plant from anywhere. Put it in, come back tomorrow, take two.', "I'd like to see one thing grow to the end. Just the one."], ask=[opt('Anything for sale?', do=['shop']), opt('What was the Maker like?', goto='maker')]),
    node('maker', text=['Kind hands. Never finished a row.', 'Went off with the hoe still standing in the bed. Elbows like that.'])])

HANDS = dict(oven_glove=('The oven glove.', '#d9b77e'), ladle=('The ladle.', '#8f9daa'), garden_fork=('The garden fork.', '#6e8b4a'), clock_hand=('The hand off a clock.', '#c99a3c'), copper_hand=('The copper one. It is nearly a hand.', '#b8683c'))
npc('nearly_hand', 'NEARLY', 'Forge hand', nearly(False, COPPER, True), at='point:nearly_bench', size=.55, voice=.5, idle=['Six. Seven. Eight.', "That's a good arm you have.", 'I can clap now. Listen.', '(claps, once, carefully)'], talk=[
    node(when={'nearly_arm': 'unknown'}, text=['I took your heat. I am sorry. It was warm, and I was not.', 'There are five hands on the rack. You pick. I would only try them all again.'], ask=[opt(t, do=[f'set:nearly_arm={k}', 'signal:picked_hand', 'popup:CLICK!']) for k, (t, _) in list(HANDS.items())[:3]] + [opt('What else is on the rack?', goto='more_hands')]),
    node('more_hands', text=['A hand off a clock. And a copper one that is nearly a hand, like I am nearly a person.'], ask=[opt(t, do=[f'set:nearly_arm={k}', 'signal:picked_hand', 'popup:CLICK!']) for k, (t, _) in list(HANDS.items())[3:]]),
    node(when={'quest:one_short': 'step:hand'}, text=['It fits. It fits!', 'Six. Seven. Eight. Nine. Ten. There is a ten!'], ask=[opt('What is behind the door that says LATER?', do=['signal:picked_hand'])]),
    node(when={'quest:one_short': 'step:later'}, text=['LATER needs two hands. One for the bolt, one for the other bolt.', 'I have done it. It is down the stairs behind the kitchen. They are awake. They are very small.']),
    node(when={'quest:one_short': 'step:vote'}, text=['The Maker put them aside for later. Then it was not later. It was never later.', 'I know what that is like.'], ask=[opt('Shut the door, or open it?', goto='think')]),
    node('think', text=['If you shut it, they are safe, and they wait. I waited.', 'If you open it, they go as they are. Or we finish them. One at a time. I have a hand I could lend.']),
    node(when={'quest:first_blank': 'new', 'forge': 'lit'}, text=['You have a trade? Everybody with a trade makes a blank first. Two seats, nothing in them.', 'Make one and show me. I will test it on myself. It is all right, I am mostly wood.'], ask=[opt('I will make one.', do=['start:first_blank']), opt('Not yet.')]),
    node(when={'quest:first_blank': 'step:show'}, text=['Is that it? Hold still. No, I hold still. You hit.'], ask=[opt('(hit him, carefully)', do=['signal:tested_blank', 'popup:BONK!', 'sound:sfx.bonk'], goto='tested')]),
    node('tested', text=['Ow. That is a good one.', 'Do it again on somebody who is not me.']),
    node(when={RES: 'share'}, text=['I gave it to the first one. It had wheels and nothing to steer with.', 'It is all right. I got to ten. Not everybody gets to ten.'], ask=[opt('Do you miss it?', goto='miss')]),
    node('miss', text=['When I clap.']),
    *three('I bolted it again. Both bolts. It was easier with two hands, and I wish it had not been.', 'I held the door for them. All four hundred. Some of them waved.', '...')[:2],
    node(text=['Ten. I keep checking.', 'If you want to do it again, there is a stone in the Yard. I have thought of a new arm.'])])

npc('leaks', 'LEAKS WHEN SAD', 'Teapot', kettle, voice=1.6, idle=['I am fine. It is condensation.', 'Is it raining? It is only me.', '(drips)', 'Somebody fishes off the jetty. I try not to look sad near it. It puts the water up.'], talk=[
    node(when={'quest:one_short': 'step:stove'}, text=['The stove has had no door since the winter before the last winter.', 'I have been cold. I have not mentioned it.']),
    node(when={RES: 'free'}, text=['One of the small ones said goodbye to me. By name.', 'It is condensation.']),
    node(when={RES: 'keep'}, text=['I can hear them turning over at night. They are quite warm.', 'So am I. So that is all right. Is it?']),
    node(when={RES: 'share'}, text=['There are eleven for tea. I hold eight.', 'I have never been so happy. It is condensation.']),
    node(text=['The Maker read my tag out loud and said: "Well. Who does not."', 'Nobody has made tea in me since. They use SPARE.'], ask=[opt('I would like some tea.', do=['effect:regeneration:8:0', 'popup:DRIP'], goto='tea')]),
    node('tea', text=['It is a bit salty. That is not my fault.'])])

npc('mind_your_head', 'MIND YOUR HEAD', 'Lamp', lamp, voice=1.2, idle=['Mind your head.', 'And you.', 'Low beam. Not that one. The other one.'], talk=[
    node(when={'quest:one_short': 'step:nearly'}, text=['He went past me. He minded his head. He is a polite boy.', 'Over the edge, where the stub is. Three planks and it goes by itself.']),
    node(when={'crane_seen': 'yes'}, text=['A man in a white coat came. He minded his head without being told.', 'He looked at the door for a long time and did not knock.']),
    node(text=['There were going to be two of me. One each side of the door.', 'So people walk in a bit to the left.'], ask=[opt('What was the Maker like?', goto='maker'), opt('Which way is it to the gates?', goto='gates')]),
    node('maker', text=['Never minded.', 'Bump. Every evening. Then a hum, and on with it.']),
    node('gates', text=['Out of the front door and along the path to your right. Eight frames and no doors.', 'If one is dark, it is not being rude. It has nobody at the other end yet.'])])

npc('half_past', 'HALF PAST', 'Clock', clock, voice=1.4, idle=['It is about now.', 'Half past. Roughly half past.', 'I had hands. He tried them on.', 'I had a belt, too. Everything on it was ready half a minute early. Somebody is wearing it and does not know why.'], talk=[
    node(when={'quest:do_not_wind': 'new', 'forge': 'lit'}, text=['Far out there is a shelf with a toy on it. The back says DO NOT WIND.', 'I am a clock. You cannot say that to a clock and not have it think about it.'], ask=[opt('You want me to wind it.', do=['start:do_not_wind']), opt('Best leave it.')]),
    node(when={'quest:do_not_wind': 'step:tell'}, text=['And? What happens at the very end?'], ask=[opt('It stops. Then it says "tock".', do=['signal:told_clock'], goto='tock')]),
    node(when={'nearly_arm': 'clock_hand'}, text=['He is wearing my hand. The big one. It suits him.', 'So it is always something past. I shall not ask what.']),
    node('tock', text=['Tock.', 'Oh, that is lovely. I shall do that one.']),
    node(text=['No hands. I go by feel.', 'It is a good time to come home, whenever it is.'], ask=[opt('What was the Maker like?', goto='maker')]),
    node('maker', text=['Late.'])])

npc('upstairs', 'UPSTAIRS', 'Stair, drawn', stair, voice=1.8, idle=['You can step on us. We hold.', 'Third one is shy.', 'A goose came up us. With a saddle on. We held.', 'We are chalk. Do not mop.'], talk=[
    node(when={'quest:two_cups': 'new', 'forge': 'lit'}, text=['SPARE lays for two because there were to be two of him.', 'The other one is about. In pieces. His tag says SPARE as well.'], ask=[opt('I will find the pieces.', do=['start:two_cups']), opt('That is sad.', goto='sad')]),
    node('sad', text=['It is only sad halfway up.']),
    node(when={'quest:two_cups': 'active'}, text=['A cup on the isle that hangs, a tray on the big shelf, and a key on somebody who should not be wound.', 'Bring them to the kitchen.']),
    node(text=['The Maker drew us on a Tuesday, to fetch something from the attic, and meant to do proper ones after.', 'We have held for four hundred years on the strength of that.'])])

npc('drawer_114', 'DRAWER 114', 'Put aside', d114, voice=2.2, idle=['Is it later?', '(peeps)', 'There are four hundred of us. I counted the knocks.'], talk=[
    node(when={'quest:one_short': ['step:vote', 'step:later']}, text=['Is it later?'], ask=[opt('What are you?', goto='what'), opt('What do you want?', goto='want'), opt('It is later now. (decide)', do=['vote:drawers'])]),
    node('what', text=['A bit of a bird. Or a bit of a boat. The pencil went up and did not come down.', 'I like not knowing. Some of us do not like it at all.'], ask=[opt('What do you want?', goto='want')]),
    node('want', text=['Ask forty of us, get forty answers. Out. Warm. Finished. Left alone.', 'You could ask everybody and still have to choose. I would not like to be you.']),
    node(when={RES: 'keep'}, text=['It is labelled now. I am between a hat stand and a good idea.', 'It is warm. Is it still later?']),
    node(when={RES: 'share'}, text=['My week is in the spring. I am going to be a boat.', 'Or a bird. They said I can say on the day.']),
    node(when={RES: 'free'}, text=['I stayed. Somebody has to tell the others where we lived.', 'Listen. You can hear the wind in the drawers. That is new.']),
    node(text=['(a drawer opens the width of an eye, and shuts)'])])

npc('spare_two', 'SPARE', 'The other steward', [dict(p, boxes=[dict(b, color='#b8683c' if b['color'] == BRASS else b['color']) for b in p['boxes']]) for p in spare], at='point:twin', voice=1.1, size=1.05, idle=['He is the spare.', 'I pour better.', 'Three cups now. One never knows.'], talk=[
    node(text=['He says that I am the spare. The tag says SPARE. So does his.', 'We have agreed to dispute it daily, at four.'], ask=[opt('Which of you is older?', goto='old'), opt('Tea?', do=['effect:absorption:60:1', 'popup:CLINK'], goto='tea')]),
    node('old', text=['He is. He was finished first.', 'I was finished better.']), node('tea', text=['He would have given you the lump. There is no lump. I ate it.'])])

npc('crane', 'Auditor Crane', 'With a ledger', crane, at='point:crane_spot', voice=.8, idle=['Do go on. I am only noting the time.', 'It opens for anyone who has finished something. I looked for something.', '(brushes white dust from his left shoulder)'], talk=[
    node(when={'flag:met_crane': False}, text=['Good afternoon. Crane, auditor. I shall not keep you.', 'I am told that a door was opened here. My employers would prefer it shut.'], ask=[opt('Why?', goto='why'), opt('How did you get in?', goto='how'), opt('No.', goto='no')]),
    node('why', text=['A road that is open can be walked in both directions.', 'I have closed a great many. I have never been thanked, but nothing has ever come down them, either.'], ask=[opt('How did you get in?', goto='how'), opt('It stays open.', goto='no')]),
    node('how', text=['I finished a bowl of soup, on the lawn, in front of it.', 'It seems that counts. I was as surprised as anybody.'], ask=[opt('It stays open.', goto='no')]),
    node('no', text=['No. I thought not. I have written "asked politely".', 'It is a good house. Do see to the roof.'], ask=[opt('Goodbye, Auditor.', do=['flag:met_crane', 'set:crane_seen=yes'])]),
    node(when={'worldkeepers:act': ['2', '3', '4']}, text=['More frames alight. I had them down as four, and then I had to rule a new line.', 'I am from Heaven, since you will ask. It is only a place. It has a filing room.'], ask=[opt('Sit down. SPARE has tea.', goto='soup'), opt('I have work to do.')]),
    node('soup', text=['He offered me soup. I finished it. I always do.', 'He laid a second place without asking who it was for.']),
    node(text=['I am told that the forge is warm again. I could feel it from the gate.', 'I have not been warm in some time. Good afternoon.'])])

npc('halyard', 'Halyard', 'Crane keeper', person('#c98f64', '#3a2a22', '#d6962c', '#3a4a5c', 'apron', 'cap' if False else 'straw', 'short'), voice=.95, idle=['Up is easy. It is stopping.', 'She swings a little. That is her thinking.', 'The cottage weighs exactly as much as the arm. Do not put on weight up there.', 'One slice a world. She is in no hurry.', 'Somebody asked if the arm could throw them. It could. I said no. Twice.'], shop=[('last_part*1', 'lattice*16'), ('last_part*1', 'painted_steel*16'), ('last_part*2', 'kite*1')], talk=[
    node(when={'isles_n': '7'}, text=['Seven slices. That is a whole one.', 'Forty years I have oiled a crane that was holding nothing. Look at it. It has weather.'], ask=[opt('What happens to it now?', goto='now'), opt('Anything for sale?', do=['shop'])]),
    node('now', text=['Now it hangs there and is finished. I find I keep going to look.', 'I expect one gets used to it. I would rather not.']),
    node(when={'forge': 'unknown'}, text=['You walked up? Everybody walks up once.', 'She has not moved in forty years. No fire, no steam. Light the forge and ask me again.'], ask=[opt('What is she building?', goto='what')]),
    node(when={'isles_n': ['1', '2', '3', '4', '5', '6']}, text=['Every isle you finish, she sets another slice in the ball. You will have felt the bump.', 'Ring the bell for the basket. It goes both ways.'], ask=[opt('What is she building?', goto='what'), opt('Who lives in the cottage at the back?', goto='cottage'), opt('Anything for sale?', do=['shop'])]),
    node('what', text=['A world. Small one. You could walk around it before lunch.', 'There was only ever the wire. It wants a piece out of each of the others.'], ask=[opt('Who lives in the cottage at the back?', goto='cottage')]),
    node('cottage', text=['Nobody, now. It is the counterweight. Somebody has nailed the furniture down.', 'There is a ruler holding one corner. It is a better ruler than it looks.']),
    node(text=['Hold the rail, look at the horizon, and do not think about the third floor.', 'Ring the bell for the basket.'], ask=[opt('What is she building?', goto='what'), opt('Anything for sale?', do=['shop'])])])

npc('margin', 'Margin', 'Keeps the edge of the sheet', person('#e8c9a4', '#7a7f88', '#f4f1ea', '#5a86b0', 'coat', None, 'bun', age='old'), voice=1.15, idle=['Stay inside the lines. Or do not. They are your lines.', 'Somebody put a cup down here once. We built around it.', 'A blank sheet is not empty. It is polite.'], talk=[
    node(text=['Seven plots, ruled and level. Put a ribbon on a stake and it is yours, and nobody else can move so much as a flowerpot.', 'There are three more at the house, for people who like to be near the kettle.'], ask=[opt('What does a plot cost?', goto='cost'), opt('Can my friends build on mine?', goto='friends'), opt('Whose pencil is that?', goto='pencil')]),
    node('cost', text=['Two Last Parts, and that you mean it.', 'If you change your mind, sneak and use the stake again, with nothing in your hand. It gives the pins back.']),
    node('friends', text=['Stand next to them and touch your own stake. It will ask you once, and then it knows them.', 'It forgets them again the same way.']),
    node('pencil', text=['We never asked. It was here before the sheet.', 'One night it had moved. Only a little. There was a comma.'])])

# --- the main quest ---------------------------------------------------------------------------------------------------
quest('one_short', 'One Short', why='You came through a door that lacked one panel. Everything behind it lacks one part too.', steps=[
    step('bridge', 'Finish the bridge: use a plank on each of the three gaps. Pine Boards are in the chest on the landing', 'signal:bridge_home*3', pin='first_gap', done=['say:There is a loupe in the same chest. Hold it to see what is missing.']),
    step('spare', 'Go up to the house and talk to whoever is pouring tea', 'signal:met_spare', pin='spare'),
    step('pump', 'Finish the pump before the house. Its handle lies on the floor of the forge hall, near HUFF', 'signal:pump', pin='pump', part='pump_handle', any=True),
    step('stove', 'Finish the stove in the kitchen. Its door lies on the floor of the forge hall, near HUFF', 'signal:stove', pin='stove', part='stove_door', any=True, done=['popup:DONE!']),
    step('wet', 'Plant a cutting in the Wet Corner. LAST BUT ONE, in the garden, has one. The bridge wants three planks', 'fact:isle_wet=done', pin='heart_wet'),
    step('cold', 'The forge is cold. Ask HUFF about it', 'signal:met_huff', pin='huff'),
    step('nearly', 'NEARLY has the heart plate. Meet him in his yard. The bridge there wants three planks', 'boss:nearly', pin='yard', done=['set:nearly=beaten']),
    step('hand', 'Pick a left hand for NEARLY, at his bench by the house', 'signal:picked_hand', pin='nearly_bench', done=['set:later=open']),
    step('later', 'Look behind the door that says LATER, below the kitchen', 'visit:later', pin='later', done=['vote:drawers']),
    step('vote', 'Decide what happens to the drawers. DRAWER 114 asks you again if you put the paper away', 'vote:drawers', pin='later'),
    step('heat', 'Put the heart plate back into the forge', 'signal:forge_lit', pin='forge_mouth', done=['set:forge=lit', 'set:worldkeepers:act=1', 'set:buried_sun:gate=open', 'set:last_migration:gate=open', 'set:sleeping_kingdom:gate=open', 'say:Three frames in the Gateway Ring light up.'])],
    reward=['gate_key*1', 'tacksteel*8', 'last_part*2', 'xp:250', 'flag:ability_finish'], then=['first_heat'])
quest('first_heat', 'First Heat', giver='huff', why='A warm forge, three lit frames, and nobody to tell you which one is right.', steps=[
    step('ring', 'Go to the Gateway Ring, west of the house', 'visit:gate_ring', pin='gate_ring'), step('settle', 'Settle two of the three worlds behind the lit frames: do their main quest to the end', 'signal:two_accounts', pin='gate_ring')], reward=['xp:100', 'bench_stew*2'], then=['side_by_side'])
quest('side_by_side', 'Side by Side', giver='spare', act=1, why='Two books from two places that never met. The Maker always laid things side by side.', needs={'worldkeepers:resolved_act1': ['2', '3']}, steps=[
    step('table', 'Lay both Accounts on the drafting table', 'signal:laid_accounts', pin='drafting'),
    step('read', 'Read them together with SPARE', 'signal:read_accounts', pin='spare', done=['set:worldkeepers:act=2', 'set:bone_orchard:gate=open', 'set:borrowed_moon:gate=open', 'set:seventh_expedition:gate=open', 'say:Three more frames light up in the Gateway Ring. Settle two of those worlds, then look in at the museum.'])],
    reward=['last_part*3', 'xp:400'])

vote('drawers', 'What happens to the four hundred in the drawers?', do={'keep': ['set:later=shut', 'give:drawer_label'], 'free': ['set:later=empty', 'give:postcard'], 'share': ['set:later=shared', 'give:first_seam']},
     keep=choice('Shut the door', 'They are sorted, labelled and kept warm. Nobody gets loose, and nobody gets hurt out there.', 'Jot, who will sit at that door every evening.'),
     free=choice('Open the drawers', 'They leave through the gateways, half done, to live as well as they can.', 'The garden. LAST BUT ONE goes with them, to look after the small ones.'),
     share=choice('Finish them, one by one', 'Everybody gives a part. One creature a week, for as long as it takes.', 'NEARLY, who gives his new hand to the first one.'))

# --- the isles --------------------------------------------------------------------------------------------------------
for k, name, part, why, reward in (
        ('cold', 'Too Cold, See Stove', 'something that burns, from the warm city', 'Lodd has moved in and wears two coats indoors.', 'kiln_coal*8'), ('road', 'Nobody Stays', 'a stone from the long road', 'Ottoline parked here. She says it does not count as staying.', 'waywool*8'),
        ('night', 'Never Gets Dark', 'a length of what dreams are made of', 'Barnaby has not slept since he arrived. He is too polite to say so.', 'moth_silk*8'), ('bone', 'Soil Has Nothing to Say', 'a seed from the orchard of giants', 'Vetch put an ear to the ground and heard nothing at all.', 'rib_apple*8'),
        ('tide', "Won't Stay Down", 'a piece of the moon', 'Ines has tied the isle to a rope, and does not trust the rope.', 'tide_salt*8'), ('proof', 'Try Again', 'steel that has failed properly', 'Tib has made six dents and would like a seventh.', 'tack_scrap*12')):
    quest(f'isle_{k}', name, cat='world', act=1 if k in ('cold', 'road', 'night') else 2, why=why, needs={f'{WORLDS[k]}:resolution': 'known'}, steps=[step('part', f'Finish the isle: it needs {part}', f'fact:isle_{k}=done', pin=f'heart_{k}')], reward=[reward, 'last_part*2', 'xp:150'])

# --- side quests ------------------------------------------------------------------------------------------------------
quest('two_cups', 'A Tray for Two', cat='world', giver='upstairs', why='SPARE lays for two because there were to be two of him.', steps=[
    step('cup', 'Find the second cup on the Underside. Its bridge starts on Soil Has Nothing to Say', 'have:twin_cup', pin='scaffold', any=True), step('tray', 'Find the second tray on the Model Shelf. Its bridge starts on Try Again', 'have:twin_tray', pin='shelf', any=True), step('key', 'Beat DO NOT WIND on the Model Shelf. He has the winding key', 'have:twin_key', pin='shelf', any=True),
    step('bring', 'Bring the tray to the kitchen', 'bring:twin_tray*1>spare', pin='spare', done=['take:twin_cup*1', 'take:twin_key*1', 'set:twin=here', 'popup:CLINK!'])], reward=['two_cup_flask', 'xp:200'])
quest('huff_holiday', 'A Holiday for HUFF', cat='world', giver='huff', why='He would go as far as the other side of the island.', steps=[step('coal', 'Get 16 pieces of coal ready', 'have:coal*16'), step('feed', 'Feed the forge six times: use coal on its mouth', 'signal:fed_forge*6', pin='forge_mouth'), step('back', 'Tell HUFF how it went', 'talk:huff', pin='huff')], reward=['tacksteel*6', 'xp:150'])
quest('place_at_table', 'A Place at the Table', cat='world', giver='last_but_one', act=1, why='They eat at different times, and one of them eats standing up.', steps=[step('cook', 'Cook two helpings of bench stew', 'have:bench_stew*2'), step('serve', 'Use the bench stew on the long table in the kitchen', 'signal:served', pin='stove'), step('tell', 'Tell LAST BUT ONE, or whoever minds the garden', 'signal:told_scare', pin='garden')], reward=['last_part*3', 'cress_roll*6', 'xp:200'])
quest('underneath', 'Underneath', cat='discovery', giver='tall_order', why='There is a shelf that is in nobody\'s inventory.', steps=[step('find', 'Go through LATER and out at the back, under the house', 'visit:underneath', pin='underneath'), step('look', 'Look at the dusty shelf', 'signal:dusty', pin='underneath'), step('tell', 'Tell TALL ORDER what is missing from it', 'signal:told_tall', pin='tall_order')], reward=['pocket_loupe', 'xp:150'])
quest('six_finished', 'The Right Part', cat='discovery', why='Every creature here lacks something. It is quicker to ask what.', needs={'quest:one_short': ['step:wet', 'step:cold', 'step:nearly', 'done']}, steps=[step('one', 'Finish a creature: use the part it lacks on it. The loupe shows which', 'signal:finished_creature'), step('six', 'Finish six creatures', 'signal:finished_creature*6')], reward=['spirit_level', 'last_part*2', 'xp:150'])
quest('first_wish', 'The Slate by the Door', cat='world', why='There is always a wish on it.', needs={'forge': 'lit'}, steps=[step('one', 'Grant the wish on the slate by the front door', 'signal:wish_granted', pin='door'), step('three', 'Grant three more. A new wish comes every three days', 'signal:wish_granted*4', pin='door')], reward=['master_rivet*1', 'last_part*3', 'xp:200'])
quest('own_door', 'A Door With Your Name On It', cat='world', why='Everybody gets one. Yours has been waiting.', needs={'forge': 'lit'}, steps=[step('open', 'Open the blue door in the hearth room', 'signal:own_door', pin='name_door'), step('grow', 'Make your room bigger at the table inside', 'signal:room_grown')], reward=['last_part*6', 'potted_bean*1', 'xp:120'])
quest('own_ground', 'From Here to Here', cat='world', why='There are ten plots. One of them could be yours.', needs={'forge': 'lit'}, steps=[step('claim', 'Use a stake to claim its plot, for two Last Parts. Three stand at the house, seven on the Blank Sheet', 'signal:claimed', pin='plot_0'), step('research', 'Lay three finds on the research desk. It gives a blueprint back', 'signal:researched*3', pin='research')], reward=['last_part*4', 'pine_board*32', 'xp:120'])
quest('paper_round', 'The Paper Round', cat='world', why='HALF PAST has money on you. It has no pockets either.', needs={'forge': 'lit'}, steps=[step('climb', 'Ring for the basket and ride up the Great Crane', 'signal:rode_up', pin='crane_foot'), step('fly', 'Take a paper plane from the rack at the end of the arm, twice around the house', 'signal:paper_round', pin='jib_end')], reward=['kite*1', 'last_part*4', 'xp:200'])
quest('do_not_wind', 'DO NOT WIND', cat='mastery', giver='half_past', why='You cannot say that to a clock.', steps=[step('wind', 'Hit it until it has run down, on the Model Shelf. The bridge starts on Try Again', 'boss:do_not_wind', pin='shelf'), step('tell', 'Tell HALF PAST how it ends', 'signal:told_clock', pin='half_past')], reward=['master_rivet*2', 'xp:250'])
quest('all_done', 'Overdone', cat='mastery', act=1, why='Three things on the far isles were finished too often, upside down, or with too much paint.', needs={'forge': 'lit'}, steps=[step('kiln', 'Take OVERDONE apart at the Overdone Kiln. The bridge starts on Nobody Stays', 'boss:overdone', pin='kiln', any=True), step('stool', 'Turn WRONG WAY UP over on the Underside. The bridge starts on Soil Has Nothing to Say', 'boss:wrong_way_up', pin='scaffold', any=True), step('paint', 'Beat WET PAINT. The bridge starts on Won\'t Stay Down', 'boss:wet_paint', pin='easel', any=True)], reward=['master_rivet*3', 'tacksteel*8', 'xp:300'])
quest('first_blank', 'First Blank', cat='class', giver='nearly_hand', why='Everybody with a trade makes a blank first.', steps=[step('make', 'Make a Genesis weapon at the anvil end of the forge', 'signal:made_genesis', pin='forge_mouth'), step('show', 'Show it to NEARLY', 'signal:tested_blank', pin='nearly_bench')], reward=['last_part*2', 'xp:200'])

collect('makers_tag', "Maker's Tags", [
    'LEAKS WHEN SAD', 'DO NOT LET IT SEE THE SEA', 'FOR THE TALL ONE BY THE WEST ROAD', 'ONE LEG TOO MANY. ASK WHICH', 'GOOD. DO NOT TOUCH', 'TOO GOOD. TOUCH IT A LITTLE', 'SINGS. FIND OUT WHY', 'WAS A DOOR. MAY BE A DOOR AGAIN', 'ONLY WORKS ON MONDAYS. MAKE MORE MONDAYS', 'NOT A TOY. ALL RIGHT, A TOY', 'SHY. KNOCK FIRST',
    'THIS SIDE DOWN, OR UP, IT DOES NOT MIND', 'WANTED TO BE A HAT', 'KEEP AWAY FROM SOUP', 'FOR SOMEBODY WHO IS NOT BORN YET', 'I WILL COME BACK TO THIS ONE', 'I DID NOT COME BACK TO THIS ONE', 'HOLDS WATER. HOLDS GRUDGES', 'SMELLS OF RAIN. LEAVE IT', 'THE HINGE IS HAPPY. DO NOT OIL', 'FINISHED?'],
    'tag', [CHALK, BRASS], n=21, reward=['blank_tag*3', 'last_part*5'], text='Loose tags in a neat hand. Each names a thing exactly, and never a person.')

# --- what changes -----------------------------------------------------------------------------------------------------
for k in ('wet', *WORLDS): change({f'isle_{k}': 'done'}, [put(f'isle_{k}', f'isle_{k}_alive')])
change({'nearly': 'beaten'}, [spawn('nearly_hand', 'point:nearly_bench')])
change({'twin': 'here'}, [spawn('spare_two', 'point:twin')])
change({'worldkeepers:act': 'known'}, [spawn('crane', 'point:crane_spot')])
change({'false_heaven:crane': 'gone'}, [gone('crane')])
change({'forge': 'lit'}, [swap('home', {'forge_cold': 'forge_warm'})])
change({'later': ['open', 'shut', 'empty', 'shared']}, [swap('home', {'later_door': 'air'})])
change({RES: 'keep'}, [add_spawn('home', sp('lampfly', 4))])
change({RES: 'free'}, [gone('last_but_one'), swap('home', {'drawers': 'empty_drawers'}), add_spawn('mossback', sp('thumbnail', 5, (2, 4))), add_spawn('home', sp('inkling', 5, (1, 3)))])
change({RES: 'share'}, [add_spawn('home', sp('good_jar', 3, (1, 1))), add_spawn('home', sp('table', 3, (1, 1))), add_spawn('home', sp('washing_line', 2, (1, 1)))])
for n, f, s in ((['1', '2'], '#eeead8', '#9cc3dc'), (['3', '4'], '#e4ebe0', '#8abde2'), (['5', '6'], '#d8eaee', '#7ab4e6'), ('7', '#cbe6f6', '#69aaea')): change({'isles_n': n}, [skylook(sky(day=True, fog=f, sky=s, light=.28, sun=True, fog_near=260, fog_far=900))])

# --- home grows: every line is something one can see from the bridge -------------------------------------------------
ACTS = ['2', '3', '4', '5']
for when, step_ in (({'home_roof': 'on'}, 'step_roof'), ({'nearly': 'beaten'}, 'step_cannon'), ({'isle_wet': 'done'}, 'step_post'), ({'isle_cold': 'done'}, 'step_bath'), ({'isle_road': 'done'}, 'step_market'), ({'isle_night': 'done'}, 'step_lights'), ({'isle_bone': 'done'}, 'step_orchard'), ({'isle_tide': 'done'}, 'step_beacon'), ({'isle_proof': 'done'}, 'step_yard'),
                    ({'worldkeepers:act': ACTS}, 'step_library'), ({'worldkeepers:act': ACTS[1:]}, 'step_clock'), ({'false_heaven:resolution': 'known'}, 'step_avenue'), ({'empty_throne:resolution': 'known'}, 'step_table'), ({'home_wins': 'ten'}, 'step_hand')): change(when, [put('home', step_)])
change({'worldkeepers:act': ACTS}, [put('home', 'crane_1')])
change({'worldkeepers:act': ACTS[1:]}, [put('home', 'crane_2')])
for k in ('wet', *WORLDS): change({f'isle_{k}': 'done'}, [put('home', f'globe_{k}_slice')])
