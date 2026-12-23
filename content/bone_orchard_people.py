"""People of the Bone Orchard, what they ask of you, and the three autumns."""
from wk import *

SKIN = ('#d9a07a', '#b97a55', '#8a5a3c', '#e8bd98')
KEEP, FREE, SHARE = ({'resolution': r} for r in ('keep', 'free', 'share'))


def after(keep, free, share):
    """What somebody says once the village has decided."""
    return [node(when=w, text=t) for w, t in ((KEEP, keep), (FREE, free), (SHARE, share))]


# --- Medlar -----------------------------------------------------------------------------------------------------------
npc('medlar', 'Medlar Boyce', 'Gardener', look=person(SKIN[0], '#c9c4b8', '#6e7f3a', '#5a4a38', 'apron', 'straw', 'bun', 'old'), voice=.95,
    idle=["Half a heel is no use to anybody.", "Don't stand on the peas.", "Two cups. I don't know why. I always have.", "Rain's coming. Good."],
    talk=after(["Marl's still up. I can see him from the beans.", "Candlemas waves from the Long Room. She doesn't come out."],
               ["Best soil I ever had.", "I said thank you to it. I felt silly, and then I didn't."],
               ["I told Marl's last hour on Thursday. I said it was raining.", "Four people told me it wasn't. That is how it is meant to work."]) + [
        node(when={'marl_known': 'unknown', 'quest:ledger': 'done'}, text=["His bed is in the skull. Water him. I'll be along when he opens his eyes."],
             ask=[opt('I will water Marl.', do=['set:marl_known=yes'])]),
        node(when={'flag:met_medlar': False}, text=["There's a heel in my beans.", "Either it comes up or it goes down. Half is no use to anybody."],
             ask=[opt('A heel?', goto='heel'), opt('How do I help?', do=['start:heel'], goto='kit')]),
        node('heel', text=["Size of a cart. It wasn't there in spring.", "Things grow here if you water them. Bones, mostly. Then they remember, and people go in and look."], ask=[opt('How do I help?', goto='kit')]),
        node('kit', text=["Practise on something small first. That's Pippin's jaw, he was my dog.", "Little bed by the wall. Water him, feed him bone meal, sit with him. He likes that.", "Mind the spade. It's worn on the left. I'm not left-handed."],
             ask=[opt('I will plant Pippin.', do=['give:jawbone', 'give:watering_can', 'give:worn_spade', 'give:bone_meal*8', 'give:shin_seed*4', 'give:rib_seed*4', 'flag:met_medlar'])]),
        node(when={'quest:heel': 'step:tell'}, text=["You were in my kitchen? Forty-one years ago?", "Must have been a visitor, then, with the boots.", "I've never had a visitor."], ask=[opt('There were two cups.', goto='cups'), opt('What about the heel?', goto='village')]),
        node('cups', text=["There are always two cups."], ask=[opt('What about the heel?', goto='village')]),
        node('village', text=["That's a village matter. Overwinter, under the big arm. You can't miss it, people have tried.", "Ask for a grown-up. If you find one, tell me."]),
        node(when={'quest:ledger': 'step:ask'}, text=["Shelves fall down somewhere else because we go and look at him?", "Then somebody ought to look properly, once, to the end. Not ninety times to the middle."], ask=[opt('Will you come?', goto='come')]),
        node('come', text=["I've never gone in. I was afraid somebody would be there.", "His bed is in the skull. Water him. I'll be along when he opens his eyes."], ask=[opt('I will water Marl.', do=['set:marl_known=yes', 'give:rosemary_loaf*2'])]),
        node(when={'quest:two_cups': 'step:tell'}, text=["Left-handed. Tall. Kind to the dog.", "No. No name comes. But he took his boots off at the door for me, didn't he? Somebody did."], ask=[opt('He did.', goto='cup')]),
        node('cup', text=["You take the second one. If you ever meet a left-handed man who has lost a word, give it to him.", "I'll put out another. I can't seem to help it."]),
        node(when={'quest:two_cups': 'new', 'quest:heel': 'done'}, text=["Every evening there's two cups laid in the Long Room as well. Hobb swears it's me.", "Go and see, would you? I'd rather know."], ask=[opt('I will look.', do=['start:two_cups']), opt('Later.')]),
        node(when={'quest:bones': 'step:supper'}, text=["That was a good supper. Nobody went anywhere.", "I'll do the washing up. There's one cup too many again."]),
        node(when={'quest:mulch': 'step:plant'}, text=["There was a pip in with Pippin. I never planted it. Nothing here comes from a pip.", "Vetch and the children dug a bed for something like that. It's a big bed. They were hopeful."], ask=[opt('I will plant it.'), opt('I have lost the pip.', do=['give:small_pip', 'popup:They come in twos'])]),
        node(when={'quest:mulch': 'step:wake', 'resolution': 'known'}, text=["He's got his eyes open. He's been looking at the beans all morning.", "Ring the bell by his foot. I'd get on him first, if I were you. No, I'm not coming. I'll wave."]),
        node(when={'quest:heel': 'active'}, text=["Bed by the wall. Use the can on it, then bone meal, then crouch down and sit with him.", "When he's up, right-click the bone. He'll let you in. He let everybody in."]),
        node(text=["Growing takes as long as it takes. Go and see something else for a while.", "They grow while you're away. Better, some of them."])])

npc('long_tom', 'Long Tom', 'Worm', look=[P('body', (0, 0, 0), [B((-7, 0, -7), (14, 12, 14), '#b5806a', 'stripes'), B((-6, 12, -8), (12, 9, 13), '#c08d76', 'stripes')], role='body'), P('head', (0, 21, -2), [B((-5.5, 0, -9), (11, 10, 13), '#cfa08a', 'skin'), B((-4, 5, -10), (3, 3, 1), '#2a1d18'), B((1, 5, -10), (3, 3, 1), '#2a1d18'), B((-2, 2, -10), (4, 1, 1), '#7a4a3a'), B((-6.5, 9, -7), (13, 3, 9), '#6e7f3a', 'cloth')], role='sway')], voice=.5, size=1.3,
    idle=["Mm.", "I have been through Tuesday. It was mostly clay.", "Leaves?"],
    talk=[node(text=["I go under. You may come along inside. It is roomier than you expect.", "Where to? The other end of me is already there."],
               ask=[opt('The biggest bed.', do=['warp:mulch'], when={'quest:heel': 'done'}), opt('Overwinter.', do=['warp:marl'], when={'quest:heel': 'done'}), opt('Lantern Head.', do=['warp:lantern_head'], when={'quest:heel': 'done'}), opt('Further than that.', goto='further', when={'quest:since_sunday': 'done'})]),
          node('further', text=["Further is mostly down.", "Breathe in. I will."],
               ask=[opt('The Long Room.', do=['warp:long_room']), opt('The Heap Pit.', do=['warp:heap_pit']), opt('The Furrow.', do=['warp:furrow'], when={'quest:digs_at_night': 'done'}), opt('Not today.')])])

# --- Overwinter -------------------------------------------------------------------------------------------------------
npc('teasel', 'Teasel Orrin', 'Cook, eleven', look=person(SKIN[1], '#5a3320', '#b98a4b', '#4a3a2e', 'apron', 'bandana', 'long', 'child'), voice=1.35,
    idle=["I'm not on a crate. It's a step.", "Nine bowls. Eight spoons.", "It's not burnt, it's done.", "Somebody has to say bedtime. It's always me."],
    talk=after(["They've written me a list of what to do while they're in. It's a good list.", "I got the storeroom key. I'm still on the step."],
               ["Mum burnt the porridge today. She did it all by herself.", "I sat down. On a chair. My feet don't reach."],
               ["Mum's telling somebody else's story on Fridays. She does the voices.", "I went to bed at eight. Somebody told me to."]) + [
        node(when={'quest:since_sunday': 'step:teasel'}, text=["They've been at the market since Sunday. I can't reach the good pan.", "It's in Winnow, the hill with the ribs. You have to tend him or he won't have you."], ask=[opt("I'll fetch them.", goto='things')]),
        node('things', text=["They won't believe you. They think it's still Sunday.", "Show Mum the drawing and Dad the pan. That's from now. You can't argue with a pan."], ask=[opt('I will hold them up.', do=['give:childs_drawing', 'give:burnt_pan', 'flag:has_things'])]),
        node(when={'quest:market_day': 'step:teasel'}, text=["You found them.", "Dad says I've grown. I've been this tall since March.", "Candlemas didn't come, did she."], ask=[opt('No.', goto='no')]),
        node('no', text=["She buys two of everything.", "I used to think the other one was for me."]),
        node(when={'quest:bones': 'step:teasel'}, text=["I've done peas. Everybody's to sit down, even the ones who are cross.", "Then you decide about the bones, because we've all got too many reasons."]),
        node(when={'quest:bones': 'step:vote'}, text=["Everybody's sat down. Even Barley. Even Candlemas.", "Say it plainly, please. Some of us are nine."], ask=[opt('About the bones, then.', do=['vote:bones']), opt('Let me eat first.')]),
        node(when={'quest:bedtime': 'step:asleep'}, text=["Zzz.", "...did you count them? There's nine..."], ask=[opt('Nine. Goodnight, Teasel.', do=['signal:goodnight', 'popup:Bedtime'])]),
        node(when={'quest:bedtime': 'new', 'quest:since_sunday': 'done'}, text=["Could you do one evening? Only one.", "Soup for Moth, Wick has a splinter, and somebody has to say the word. I'll sit here and supervise."], ask=[opt('Sit down, I will do it.', do=['start:bedtime', 'give:pea_soup*1']), opt('Another night.')]),
        node(text=["Mind the pan, it's hot. Mind the floor, it's Wick."])])
npc('moth', 'Moth', 'Third youngest', look=person(SKIN[0], '#d9b36a', '#8a98a0', '#4b5358', 'dress', None, 'long', 'child'), voice=1.55, idle=["Is it soup?", "I can hold my breath for a giant.", "There are eight spoons. I use the ladle."],
    talk=[node(when={'quest:bedtime': 'step:soup'}, text=["It's got marrow in. I counted the peas. There are enough.", "You're allowed to say it now. The word."]), node(when={'quest:bones': 'done'}, text=["I got a spoon."]), node(text=["Teasel says grown-ups are like cats. You leave food out and don't look."])])
npc('wick', 'Wick', 'Has a splinter', look=person(SKIN[2], '#2a1d18', '#9c4a2f', '#3a3228', 'rags', 'cap', 'short', 'child'), voice=1.45, idle=["Ow.", "It's not a splinter, it's a bone. From a giant. Probably Marl.", "I'm not tired."],
    talk=[node(when={'quest:bedtime': 'step:splinter'}, text=["Don't look at it. Look at it. Is it out?"], ask=[opt('It is out.', do=['signal:splinter', 'popup:Plink'])]), node(text=["I'm going to live in the hand when I'm big.", "You can see everything from up there. You can even see Mum's hill."])])
npc('lammas', 'Lammas Orrin', 'Used to dance', look=person(SKIN[1], '#e6e2d8', '#9c4a2f', '#3a3228', 'coat', None, 'short', 'old'), voice=.8, idle=["I was magnificent.", "Is that a spoon? Hold it up a moment.", "One two three, one two, ow."],
    talk=after(["Left of the pump, every evening. My knees are wonderful in there."], ["I'm only old now. It's quieter than I expected.", "Moth asked me to show her the steps. I showed her the first one."], ["I tell a stranger's hour. He sold ladders. He was dreadful at dancing.", "I do him very well."]) + [
        node(when={'quest:anniversary': 'step:lammas'}, text=["The evening? All of it? Nobody's ever stayed for all of it.", "I left at the ropes. Forty years running, I left at the ropes. Go on, then. I'll hold somebody's hand."]),
        node(when={'quest:whole_hour': 'new', 'quest:market_day': 'done'}, text=["You keep wandering off when he's looking at something. I've watched you come out.", "Stay in the warm bit, first bell to last. That's all dancing is."], ask=[opt('I will walk the whole hour.', do=['start:whole_hour']), opt('My feet hurt.')]),
        node(text=["I was magnificent. Go and look. Left of the pump.", "Winnow remembers me. Good feet, that giant. He notices feet."])])
npc('quince', 'Quince Tarrow', 'Bonewright', look=person(SKIN[3], '#8b6e4a', '#4b5358', '#3a3228', 'apron', 'goggles', 'beard'), voice=.75, idle=["Measure twice, apologise once.", "Rib's strong. Shin's honest. Never build on a hip.", "Somebody had a whole house in a pocket. On paper. I asked what it stood on. They said, a crease."],
    shop=[('coin*4', 'weathered_bone*16'), ('coin*4', 'marl_brick*16'), ('coin*5', 'bone_shingle*16'), ('coin*5', 'leaf_thatch*16'), ('coin*6', 'tooth_tile*16'), ('coin*6', 'rib_lamp*4'), ('giantiron_ingot*2', 'shin_seed*12')],
    talk=after(["Leaves everywhere. Try mortaring in October."], ["We built the new wall out of the old arm. He'd have liked holding something."], ["I mark every stone now. Which giant, which bit. Somebody will ask."]) + [node(text=["The whole village hangs on nine pairs of ribs. I check them on Mondays.", "People say thank you to me. I say thank him."], ask=[opt('What do you sell?', do=['shop']), opt('Who digs?', goto='dig')]),
        node('dig', text=["Medlar's lot, once. A sexton. There was a boy with a wheelbarrow, my gran said, wouldn't let you dig until he'd measured with a knotted cord.", "Hummed while he did it. Drove her mad."])])
npc('sloe', 'Sloe Pettit', 'Market, all of it', look=person(SKIN[2], '#1f1a18', '#6b3f5a', '#3a3228', 'coat', ('brim', '#9c4a2f'), 'bun'), voice=1.05, idle=["Five stalls, one of me.", "They buy at the old market now. With what, I ask you.", "Shoes! Left ones.", "People come by with other people's rings on. I ask no questions. I ask for buttons."],
    shop=[('coin*3', 'pea_soup*1'), ('coin*3', 'rosemary_loaf*1'), ('coin*6', 'skull_honey*1'), ('bright_button*3', 'hand_seed*6'), ('bright_button*3', 'rib_seed*8'), ('bright_button*8', 'childs_shoe*1'), ('bright_button*8', 'little_bell*1'), ('coin*20', 'robin_pin*1'), ('coin*24', 'knucklebones*1')],
    talk=[node(text=["Welcome to the market on the breastbone. I run all the stalls. I run between them.", "Buttons are money up here. Pickbones started it."], ask=[opt('Show me.', do=['shop']), opt('Why left shoes?', goto='shoes')]), node('shoes', text=["Keepsakes. You bury one in a giant's bed and he watches the place it came from.", "A doorknob, a shoe, a little bell. Three to a bed. You can dig them up again."])])
npc('vetch', 'Vetch Amery', 'Grafter', look=person(SKIN[0], '#9c4a2f', '#6e7f3a', '#4a3a2e', 'apron', None, 'long'), voice=1.1, idle=["Everybody here grows backwards.", "Hold this twig. No, kindly.", "I'd like to grow something that was never dead."],
    talk=after(["I've got one seed that isn't a bone. I'm keeping it at your place."], ["Apples. From a pip, from nobody. I cried on it, that's all the water it got."], ["Every graft in the village is somebody else's hour. They take beautifully."]) + [
        node(when={'quest:own_bone': 'new', 'quest:since_sunday': 'done'}, text=["Medlar says you've good hands. Raise one of your own, then.", "Any bone, any bed. Put it where you live, if you like. They don't mind which world."], ask=[opt('Give me a bed.', do=['start:own_bone', 'give:bone_bed', 'give:bone*2', 'give:bone_meal*6']), opt('Not now.')]),
        node(when={'quest:own_bone': 'step:show'}, text=["Look at it. It stood on your foot, didn't it?", "That's its first memory, that foot. Take this. It fell out of its pocket."]),
        node(when={'quest:anniversary': 'active'}, text=["There's a branch on Marl that should be a hand's worth of remembering. It's been cut.", "Good cut. Whoever did that was sorry about it."]),
        node(when={'quest:mulch': 'active', 'stage_mulch': 'known'}, text=["Nobody died for that one. I went and sat with it all night, in case I'd dreamt it.", "The children voted on a name. It was going to be Magnificus. Then Wick fell in the flowerbed. He's called Mulch."]),
        node(when={'quest:mulch': 'active'}, text=["A pip. From nobody. Give it here. No, don't, I'll cry on it.", "The biggest bed, east of Medlar's. We dug it for something like that. We were very sure and we had no reason."]),
        node(text=["Five things a bed wants: water, food, a prune, a stake, and company. Shears do for the prune, a stick for the stake.", "Company's just sitting. Crouch and hum. You'll know the tune, everybody does."])])
npc('frost', 'Frost Adeney', 'Writes it down', look=person(SKIN[3], '#3a2a20', '#8fa3ad', '#4b5358', 'coat', None, 'short', 'child'), voice=1.2, size=1.15, idle=["Ninety people. Nobody stayed until it was over.", "How many steps? How many steps?", "I ask twice because people answer twice.", "What was the biggest one you ever put down? And what was the biggest one?"],
    talk=after(["I've stopped at ninety-one. The rest is in there, if anybody wants it."], ["The cast is all that's left of what he saw. I sleep next to it."], ["Every teller gets one thing wrong. I write down which. It's the best part."]) + [
        node(when={'quest:still_walking': 'step:plaster'}, text=["You've been to the crossroads. Don't tell me yet, I want to be ready to take a cast.", "Four lots of grave plaster. It's only marl and bone meal."]),
        node(when={'quest:still_walking': 'step:frost'}, text=["Eight. You're sure, eight? Going in, and none of them coming out?", "And the shoes were ordinary sizes. That's what the plaster is for.", "One in front saw the door. Marl was right behind him. Marl will know the end."]),
        node(when={'quest:anniversary': 'step:cast'}, text=["You stayed. You stayed until it was over.", "Three thousand, one hundred and twelve. Did he say it out loud?", "Then I can finish the cast. Here. Turn it over, I've put his number on the back."], ask=[opt('He said: that is everyone.', do=['flag:told_frost'])]),
        node(when={'quest:ninety': 'step:tell'}, text=["W. I don't know a W.", "Two thousand and something. That's the furthest anybody got. I'll put it in, and I'll put: thank you."]),
        node(when={'quest:ninety': 'new', 'quest:since_sunday': 'done'}, text=["My notes blew about. Some are here, one's in the Long Room, and one I never got at all.", "Somebody nearly stayed. I've heard three people say so, and none of them say who."], ask=[opt('I will look for it.', do=['start:ninety']), opt('Good luck.')]),
        node(when={'quest:still_walking': 'active'}, text=["The Sitters lit fires round Bellwether's bed. They couldn't wait.", "He got up without his ears. He isn't coming for us. He's just going."]),
        node(text=["What did you see? And what did you see?", "Feet first. Then ears. Then eyes. People always tell it in the wrong order."])])

npc('linnet', 'Linnet Orrin', "Teasel's mother", look=person(SKIN[1], '#5a3320', '#c94f3d', '#3f5f7a', 'dress', None, 'long'), voice=1.05, idle=["Just one more turn round the square.", "It's such a lovely Sunday."],
    talk=[node(when={'linnet': 'home', 'quest:bones': 'done'}, text=["I burnt it. I burnt the porridge and nobody sent for a child."]), node(when={'linnet': 'home'}, text=["It's Thursday. Did you know it was Thursday?", "She's drawn the dust on my chair. She's got it exactly."]),
          node(when={'item:childs_drawing': 1}, text=["Hello! You're very bright, for somebody here. Is it still Sunday?"], ask=[opt('Look at this drawing.', goto='look')]),
          node('look', text=["Nine at the table. That's not... who's cooking?", "Oh. Oh, she's on the crate.", "Which way is the bed? I've got to go home."], ask=[opt('Touch the light by the well.', do=['take:childs_drawing', 'set:linnet=home', 'signal:linnet_home', 'popup:Home'])]),
          node(text=["Isn't it lovely? My mother's by the pump. She doesn't see me. She looks well."])])
npc('ash', 'Ash Orrin', "Teasel's father", look=person(SKIN[0], '#3a2a20', '#7a8f4a', '#4a3a2e', 'coat', 'cap', 'beard'), voice=.8, idle=["Dad could really dance.", "We'll go back tonight. We said tonight."],
    talk=[node(when={'ash': 'home'}, text=["I fixed the shelf so she can reach the pan. Then I sat on the floor for a bit.", "She patted my head."]),
          node(when={'item:burnt_pan': 1}, text=["Shh, watch him. That's my father, left of the pump. Twenty years old."], ask=[opt('Is this your pan?', goto='pan')]),
          node('pan', text=["That's the good pan. That was my mother's pan.", "She can't reach that shelf. She'd have to stand on... how long have we been in?"], ask=[opt('Since Sunday. Last Sunday.', do=['take:burnt_pan', 'set:ash=home', 'signal:ash_home', 'popup:Home'])]),
          node(text=["We come for an hour. It's always about an hour."])])
npc('candlemas', 'Candlemas Roe', 'Leads the Sitters', look=person(SKIN[3], '#d8d2c4', '#4b5358', '#3a3f46', 'robe', None, 'bun'), voice=.9, idle=["Two, please. Two of everything.", "She's not gone. She's Tuesday.", "Quietly. People are in."],
    talk=after(["Thank you. I'll be at the ribbon stall.", "You'll say I ought to come out. I know what I ought."], ["I went to where the hill was. It's wheat.", "Don't be kind to me yet. Ask me in a year."], ["Someone else tells her now. He says her hair was brown.", "It was red. I said so. The whole room heard me say it."]) + [
        node(when={'quest:since_sunday': 'step:candlemas'}, text=["You've come to fetch them out. People do come.", "He only opens to those who tend him. Water him. Prune him. He's old wood, he won't take long.", "And when you're in there, look at them before you say it."]),
        node(when={'quest:tuesday': 'step:ribbon_back'}, text=["Where did you get that?", "She gave it away. She went back, after I'd stopped looking, and left it for the girl with no ribbon.", "Twelve years I've watched that stall. I never once watched the door."]),
        node(when={'quest:tuesday': 'new', 'quest:market_day': 'done'}, text=["My daughter's at the market every day. White ribbon, six years old. Snowdrop.", "I can't buy her the ribbon. My hand goes through. Would you see whether yours does?"], ask=[opt('I will try.', do=['start:tuesday']), opt('I am sorry.')]),
        node(when={'quest:anniversary': 'step:candlemas'}, text=["Stay to the end? Nobody can bear it.", "No. That isn't why. If it ends, then it's ended.", "I'll come. I'll stand at the back."]),
        node(text=["A remembered person is a kept person.", "Sit down, if you like. There are always chairs."])])
npc('hobb', 'Hobb Lacey', 'A Sitter, mostly in', look=person(SKIN[0], '#8a8478', '#6b5846', '#3a3228', 'rags', None, 'beard', 'old'), voice=.7, idle=["...two pounds of the good ones...", "...is it still Sunday...", "...mind the step, love..."],
    talk=after(["...still the same Sunday. Best one."], ["I'm up. I'm up. It's very bright, isn't it.", "One of the chairs is still warm. I don't like to move it."], ["I nod off on purpose now. I wake up again on purpose as well."]) + [node(text=["Mm? I'm out. I came out for a sandwich.", "Somebody laid two cups at the end there. Every evening. I thought it was Medlar.", "He says goodnight to me. Whoever it is. Nice voice."])])
npc('barley', 'Barley Tunn', 'Ploughman', look=person(SKIN[2], '#2a1d18', '#b98a4b', '#4a3a2e', 'coat', 'straw', 'beard'), voice=.72, idle=["You can't eat a memory. I've watched people try.", "Feel that. That's good, that is. That's nobody's grandmother.", "Best soil in the world and it's all spoken for.", "There is one under the beans as long as my cart. It ploughs. It does not stop at the hedge."],
    shop=[('coin*2', 'bone_meal*12'), ('coin*4', 'black_loam*16'), ('coin*3', 'marrowfat_peas*6'), ('coin*3', 'medlars*4'), ('coin*5', 'bone*16')],
    talk=after(["No plough, then. I'll do the verges."], ["Wheat. Look at it. I keep going out to look at it.", "I walk round where Bellwether was. Seems rude to plough straight over."], ["They were buried properly. With words. Then I ploughed.", "I got the words a bit wrong. Frost wrote it down."]) + [
        node(when={'quest:digs_at_night': 'step:barley'}, text=["Something buries the seedbeds every night. Every morning they dig them up again.", "It's a Sexton. Beetle. Its lot put the giants away, back when that was done.", "It's not angry. It's behind. Drop sixteen bones in front of it and it might let you off."]),
        node(when={'quest:digs_at_night': 'step:after'}, text=["It had that put by. That's an ear, that is. A big one.", "That'll be Bellwether's. He's up and walking and he can't hear a word anyone shouts."]),
        node(when={'quest:bad_neighbours': 'new', 'quest:digs_at_night': 'done'}, text=["There's four things out there got up and won't be told. A sow, a tooth, a finger, and one nobody can describe.", "I'd do it myself but I've a cart."], ask=[opt('I will tell them.', do=['start:bad_neighbours']), opt('Not today.')]),
        node(text=["I'd plough the lot in. Not to be cruel. There's children eating peas and peas.", "Everything's meant to rot a bit."], ask=[opt('What do you sell?', do=['shop']), opt('I see.')])])

npc('crane', 'Auditor Crane', 'Has brought his own chair', look=person(SKIN[3], '#6b6a66', '#f2efe6', '#5a5f66', 'coat', None, 'short'), voice=.85, idle=["Do go on. I'm only counting.", "It is rather warm in here.", "This chair is not from here. I didn't like to presume."],
    talk=after(["You have left it as it was. I shall write: no change. It is the kindest thing I ever write."], ["It is finished, then. I had salt with me. I find I am glad not to have used it."], ["You are all going to remember it, on purpose, for ever.", "I have no column for that."]) + [
        node(when={'quest:ledger': 'step:crane'}, text=["I have been asked to salt this ground. I would rather you simply stopped.", "Each time somebody watches that evening, something falls down a long way from here. I have the list."],
             ask=[opt('Who asked you?', goto='who'), opt('What is behind the door?', goto='door'), opt('What falls down?', goto='letter')]),
        node('who', text=["It is called Heaven. I didn't name it."], ask=[opt('What is behind the door?', goto='door'), opt('What falls down?', goto='letter')]),
        node('door', text=["I have never seen it. I only keep it shut.", "You say the shoes were ordinary sizes? How odd. I'll just write that... no. No, I'll cross that out."], ask=[opt('What falls down?', goto='letter')]),
        node('letter', text=["Shelves, chiefly. This came for whoever is gardening.", "I do not tell lies, you know. I merely wish I had better news."], ask=[opt('I will ask Medlar.', do=['give:salt_letter', 'signal:read_ledger'])]),
        node(when={'quest:anniversary': 'active'}, text=["You are going to do it anyway. People do.", "I shall sit here. Somebody should note the time."]),
        node(text=["Forgive the dust. It comes off the coat.", "I find gardens difficult. Nothing in them is ever filed."])])

# --- main quest -------------------------------------------------------------------------------------------------------
quest('heel', 'A Heel in the Beans', giver='medlar', why='Medlar wants it up or down. First she wants to see whether you can be trusted with a dog.',
      steps=[step('meet', 'Talk to the woman in the bean rows', goal='talk:medlar', pin='medlar'),
             step('plant', "Plant Pippin's Jawbone: right-click the small bone bed by the garden wall", goal='signal:planted_pippin', pin='bed_pippin'),
             step('tend', 'Care for him twice: right-click the bed with bone meal or the watering can, or crouch beside it for a while', goal='signal:tended*2', pin='bed_pippin'),
             step('go_in', "When he has grown, right-click the bone and step into a small dog's memory", goal='signal:saw_kitchen', pin='bed_pippin'),
             step('tell', 'Tell Medlar about the second pair of boots', goal='talk:medlar', pin='medlar')],
      reward=['xp:250', 'bone_meal*12', 'hand_seed*4', 'pea_soup*2', 'small_pip'], then=['since_sunday', 'mulch'])
quest('since_sunday', 'Since Sunday', giver='teasel', why='Nine children are cooking for themselves under a dead giant.', needs={'quest:heel': 'done'},
      steps=[step('teasel', 'Find somebody in charge in Overwinter, under the great arm', goal='talk:teasel', pin='teasel'),
             step('candlemas', 'Ask the Sitters at Winnow how one gets in', goal='talk:candlemas', pin='candlemas'),
             step('tend', 'Care for Winnow three times: right-click his bed with bone meal, the watering can, shears or a stick, or crouch beside it for a while', goal='signal:tended_winnow*3', pin='bed_winnow')],
      reward=['xp:300', 'rosemary_loaf*2', 'wishbone*2', 'milk_tooth', 'giantiron_ingot*8',
              'say:Candlemas has packed two Wishbones, a Milk Tooth and eight Giantiron. That is one good weapon at the forge in the Workshop. Your Gate Key takes you there.'], then=['market_day', 'digs_at_night'])
quest('market_day', 'Market Day', giver='teasel', why='They went for an hour. It has been a week.', needs={'quest:since_sunday': 'done'},
      steps=[step('feet', "When Winnow has feet, right-click his bed. Stay in the ring of light until the memory ends", goal='signal:saw_winnow_feet', pin='bed_winnow'),
             step('ears', 'When he has ears, right-click his bed and go in again', goal='signal:saw_winnow_ears', pin='bed_winnow'),
             step('linnet', "Go in again and give Linnet the drawing. She is Teasel's mother and stands under a column of light", goal='signal:linnet_home', pin='bed_winnow', any=True),
             step('ash', "Go in again and give Ash the pan. He is Teasel's father and stands under a column of light", goal='signal:ash_home', pin='bed_winnow', any=True),
             step('teasel', 'Tell Teasel', goal='talk:teasel', pin='teasel')],
      reward=['xp:450', 'giantiron_ingot*6', 'doorknob'], then='still_walking')
quest('digs_at_night', 'What Digs at Night', giver='barley', why='Every night something buries the seedbeds. Every morning somebody digs them up again.', needs={'quest:since_sunday': 'done'},
      steps=[step('barley', 'Meet Barley at the rim of the Heap Pit', goal='talk:barley', pin='barley'), step('sexton', 'Beat the Sexton at the bottom of the pit, or drop sixteen bones in front of it', goal='boss:sexton', pin='heap_pit'), step('after', 'Show Barley what it had put by', goal='talk:barley', pin='barley')],
      reward=['xp:450', 'giantiron_ingot*6'], then='still_walking')
quest('still_walking', 'Still Walking', giver='frost', why='The Sitters could not wait. They lit fires round his bed, and he got up without his ears.', needs={'quest:market_day': 'done', 'quest:digs_at_night': 'done'},
      steps=[step('stop', 'Stop Bellwether on the Furrow', goal='boss:bellwether', pin='furrow'), step('ear', 'Plant his Ear Bone: right-click his own bed at the end of the Furrow', goal='signal:planted_bellwether', pin='bed_bellwether'),
             step('feet', 'Care for him. When he has feet, right-click his bed and see the crossroads', goal='signal:saw_bellwether_feet', pin='bed_bellwether'), step('ears', 'When he has ears, right-click his bed and go in again', goal='signal:saw_bellwether_ears', pin='bed_bellwether'), step('eyes', 'When he has eyes, right-click his bed once more', goal='signal:saw_bellwether_eyes', pin='bed_bellwether', any=True),
             step('plaster', 'Bring Frost grave plaster for a cast. Marl and bone meal make it', goal='bring:grave_plaster*4>frost', pin='frost', any=True), step('frost', 'Tell Frost what you counted', goal='talk:frost', pin='frost')],
      reward=['xp:700', 'milk_tooth', 'giantiron_ingot*8'], then='ledger')
quest('ledger', 'A Man with a Ledger', giver='crane', why='Somebody has brought a folding chair and is sitting beside Marl.', needs={'quest:still_walking': 'done'},
      steps=[step('crane', 'Hear out the man in the white coat, in the skull at the end of the street', goal='signal:read_ledger', pin='crane'), step('ask', 'Ask Medlar what she thinks', goal='fact:marl_known=yes', pin='medlar')],
      reward=['xp:250', 'hand_seed*8', 'medlar_jam*2'], then='anniversary')
quest('anniversary', 'The Anniversary', giver='medlar', why='The evening has been started ninety times. Nobody has ever let it finish.', needs={'quest:ledger': 'done'},
      steps=[step('tend', 'Care for Marl three times at his bed in the skull', goal='signal:tended_marl*3', pin='bed_marl'), step('candlemas', 'Ask Candlemas to come', goal='talk:candlemas', pin='candlemas', any=True), step('lammas', 'Ask Lammas to come', goal='talk:lammas', pin='lammas', any=True),
             step('evening', 'When Marl has eyes, right-click his bed and face the last evening', goal='boss:anniversary', pin='bed_marl'), step('stay', 'Do not leave. If you did, right-click his bed again, and stay until it is over', goal='signal:stayed', pin='bed_marl'), step('cast', 'Tell Frost how it ends', goal='talk:frost', pin='frost')],
      reward=['xp:900', 'tread_cast', 'heel_lake', 'milk_tooth'], then='bones')
quest('bones', 'What to Do with the Bones', giver='teasel', why='The village meets at the Short Table. May the dead be finished?', needs={'quest:anniversary': 'done'},
      steps=[step('teasel', 'Come to supper at the Short Table', goal='talk:teasel', pin='teasel'), step('vote', 'Talk to Teasel again and vote on what happens to the giants', goal='vote:bones', pin='teasel'), step('supper', 'Eat, and say goodnight to Medlar', goal='talk:medlar', pin='medlar')],
      reward=['xp:900', 'giants_seed', 'flag:ability_ear_to_the_ground', 'resident:vetch'])
vote('bones', 'May the dead be finished?',
     keep=choice('Leave them in leaf', 'The giants stay half alive. Anybody may go in and see who they lost.', 'Teasel. She is still on the crate, and other worlds go on shaking.'),
     free=choice('Let them rot', 'The Sexton gets its work back. In one autumn the giants go into the soil, and there is wheat.', 'Candlemas, who loses Snowdrop a second time. Lammas, who is only old now.'),
     share=choice('Tell it instead', "Vetch cuts the memories into grafts. Each person takes one that is not theirs and tells it aloud once a year. Then the giants are buried.", "Candlemas, slowly: in ten years Snowdrop will have the wrong colour hair. And you, who may never walk in Marl's memory again."),
     do={'share': ['give:orchard_graft']})

# --- side quests ------------------------------------------------------------------------------------------------------
quest('two_cups', 'Two Cups', cat='world', giver='medlar', why='She lays two places and has never had a visitor.', needs={'quest:heel': 'done'},
      steps=[step('cups', 'Look at the far end of the Long Room', goal='visit:two_cups', pin='two_cups'), step('barrow', 'Somebody parked a wheelbarrow outside', goal='visit:wheelbarrow', pin='wheelbarrow'), step('boots', "Look closely at the boots in Pippin's kitchen", goal='signal:noticed_kitchen_feet1', pin='bed_pippin'), step('tell', 'Tell Medlar what you know about him', goal='talk:medlar', pin='medlar')], reward=['xp:300', 'second_cup'])
quest('tuesday', "She's Tuesday", cat='world', giver='candlemas', why='Twelve years at the same stall, watching the same ribbon not being bought.', needs={'quest:market_day': 'done'},
      steps=[step('ribbon', 'In the market with open eyes: find where Snowdrop went when her mother stopped looking', goal='have:snowdrop_ribbon', pin='bed_winnow'), step('ribbon_back', 'Tell Candlemas', goal='talk:candlemas', pin='candlemas')], reward=['xp:350', 'half_wishbone'])
quest('bedtime', 'Bedtime', cat='world', giver='teasel', why='No fighting. Soup, a splinter, nine beds.', needs={'quest:since_sunday': 'done'},
      steps=[step('soup', 'Bring Moth her soup', goal='bring:pea_soup*1>moth', pin='moth'), step('splinter', "See to Wick's splinter", goal='signal:splinter', pin='wick'), step('asleep', 'Say it to Teasel', goal='signal:goodnight', pin='teasel')], reward=['xp:250', 'burnt_porridge*3', 'childs_shoe'])
quest('own_bone', "A Bone of One's Own", cat='class', giver='vetch', why='Raise something your own way, wherever you live.', needs={'quest:since_sunday': 'done'},
      steps=[step('plant', 'Make a bone bed, put it anywhere, and right-click it with a bone in your bag', goal='signal:planted_small'), step('grow', 'Care for it as you do for the giants. When it has grown, right-click it', goal='signal:grew_small'), step('hunt', 'It is hungry. Hunt Root Boars for it', goal='kill:root_boar*4', pin='the_furrow'), step('show', 'Tell Vetch how it went', goal='talk:vetch', pin='vetch')], reward=['xp:400', 'milk_tooth', 'giantiron_ingot*6', 'leaf_whistle'])
quest('ninety', 'Ninety Endings', cat='discovery', giver='frost', why='Somebody nearly stayed.', needs={'quest:since_sunday': 'done'},
      steps=[step('book', "Find Frost's notebook, in his own record room", goal='have:frost_notes', pin='frost'), step('card', "Find a Sitter's card in the Long Room", goal='have:sitters_card', pin='long_room'), step('last', 'Find the ending nobody handed in', goal='have:nearly_note', pin='wheelbarrow'), step('tell', 'Read it to Frost', goal='talk:frost', pin='frost')], reward=['xp:350', 'milk_tooth'])
quest('whole_hour', 'The Whole Hour', cat='mastery', giver='lammas', why="Walk one memory from beginning to end without once losing the giant's attention.", needs={'quest:market_day': 'done'},
      steps=[step('hour', 'Stay inside the warm light for a whole memory', goal='signal:whole_hour', pin='bed_winnow')], reward=['xp:400', 'milk_tooth', 'knucklebones'])
quest('bad_neighbours', 'Things That Should Lie Down', cat='mastery', giver='barley', why='Four things in this orchard have got up and will not be told.', needs={'quest:digs_at_night': 'done'},
      steps=[step('sow', 'Old Sow, in the planted field', goal='boss:old_sow', pin='sow_field', any=True), step('tooth', 'The Toothache, in the Split', goal='boss:toothache', pin='split', any=True), step('finger', "Marl's Little Finger, by his other hand", goal='boss:little_finger', pin='marl', any=True), step('nobody', "The Unnamed, in Winnow's market", goal='boss:unnamed', pin='bed_winnow', any=True)], reward=['xp:600', 'wishbone', 'shoulder_frame'])

collect('small_row', 'The Small Row', [
    'A sneeze that lost a hat shop.', 'His favourite hill. It is not a special hill.', 'Somebody hung washing on his ear and he stood still until it dried.', 'A town voted to turn left. He had already turned left.', 'The first time it snowed on him.', 'A small boy who shouted good morning up at him for nine years.',
    'Two giants passing on a narrow road. After you. No, after you. It took a week.', 'The taste of a lake.', 'A wedding, on his shoulder. He tried not to breathe.', 'An itch, exactly between two streets.', 'Being told a joke by a whole town at once.', 'He did not understand the joke. He laughed. Windows broke. They forgave him.',
    'Walking at night with every lamp lit.', 'A bird that nested in his thumb and would not be moved.', 'The bell in front. Always the bell in front.', 'A road he only ever saw once.', 'A child asleep in the crook of his elbow, unaware of it.', 'Rain, from above, before anyone else.',
    'Carrying a town that had quarrelled. It was heavier.', 'Carrying a town that had made up.', 'The day somebody painted his toenail. Blue.', 'Being thanked.', 'Putting everybody down, gently, at the end of a day.', 'His own mother, from below.'],
        'seed', ['#e6dcc3', '#6e7f3a'], n=24, reward=['xp:500', 'giants_seed', 'skull_honey*4'], text='Pips. Each one keeps ten seconds of somebody very large.')

# --- Lantern Head, the Long Back, the Alley -----------------------------------------------------------------------------
npc('bryony', 'Bryony Wick', 'Lamplighter', look=person(SKIN[2], '#3a2418', '#d9702c', '#4a3a2e', 'coat', 'cap', 'long'), voice=1.05, idle=["Three heads and not one of them can see where it's going.", "Up, round, up, round, up.", "I had a ladder. Uncle ate it."],
    talk=after(["They're lit every evening now. People come out and look at the town, instead of the other way round."], ["We're three heads with nobody in them. Except us. That turns out to be enough."], ["Upper tells one about a goat. I hold the lamp and correct him."]) + [
        node(when={'eyes': 'lit', 'quest:evening_round': 'active'}, text=["Would you look at them looking.", "Uncle's never seen the square before. He thinks it's small."]),
        node(when={'quest:evening_round': 'new'}, text=["Six eyes, and all of them dark. The wicks sit right behind, one each.", "Two in Upper, two in Middle, two in Uncle at the very top. My knees have resigned. Would you?"], ask=[opt('I will light them.', do=['start:evening_round']), opt('Which one is Uncle?', goto='uncle')]),
        node('uncle', text=["The little one on top. He was somebody's uncle. He's very proud of the view and he's never had it."], ask=[opt('I will light them.', do=['start:evening_round']), opt('Later.')]),
        node(text=["Follow the stair in the middle. It goes through everybody's thoughts, one after the other.", "Mind Middle. He's thinking about soup."])])
npc('tansy', 'Tansy Moll', 'Amber and lanterns', look=person(SKIN[0], '#c98a3c', '#6b3f5a', '#3a3228', 'apron', 'goggles', 'bun'), voice=1.1, idle=["Every pane was a bee's idea first.", "Hold it up to the light. Now hold yourself up to the light.", "Buttons or coins. No teeth."],
    shop=[('coin*3', 'jaw_lantern*2'), ('coin*4', 'amber_glass*8'), ('coin*4', 'honey_glass*8'), ('coin*4', 'ember_glass*8'), ('coin*5', 'heartwood*2'), ('coin*4', 'giant_hide*16'), ('bright_button*4', 'gold_leaves*16'), ('bright_button*4', 'ember_leaves*16')],
    talk=[node(text=["I did the windows in the Long Back. Twelve ribs, twenty-two bays, one of me.", "When the sun's low the whole gorge goes the colour of toast."], ask=[opt('What do you sell?', do=['shop']), opt('Why amber?', goto='amber')]), node('amber', text=["Glass forgets the light the moment it's gone. Amber keeps a bit back.", "Seemed only polite, in a giant."])])
npc('dock', 'Dock Harrow', 'Keeps the inn in Upper', look=person(SKIN[1], '#8a8478', '#b98a4b', '#4a3a2e', 'apron', None, 'beard'), voice=.72, idle=["Sit anywhere. Not on the tongue.", "Soup's on. Soup is always on. I've lost the lid.", "If you hear breathing it's the chimney."],
    shop=[('coin*3', 'pea_soup*1'), ('coin*3', 'rosemary_loaf*1'), ('coin*5', 'medlar_jam*1'), ('coin*6', 'skull_honey*1')],
    talk=[node(when={'mulch': 'walked'}, text=["He went past at breakfast. The whole town said good morning and he said it back, to each of us.", "It took until lunch. Best morning I've had."], ask=[opt('What is there to eat?', do=['shop'])]), node(text=["You're standing where he kept his tunes. Go on, hum. It's the best room in the orchard for it.", "Beds are up the stairs. There's a draught when he remembers something."], ask=[opt('What is there to eat?', do=['shop']), opt('Goodnight.')])])
npc('advent', 'Advent Loam', 'Reads the names', look=person(SKIN[3], '#e6e2d8', '#d99a3c', '#5a4030', 'robe', None, 'long', 'old'), voice=.85, idle=["...Aldous Penny, who sold string. Aldous Penny's dog...", "...and nobody of that name, but I leave a pause...", "I read slowly. They have time."],
    talk=after(["I still read them. They're still in there, listening."], ["I read them to the wheat now. It nods."], ["There's a queue to read, these days. I've been told to sit down. I'm enjoying it."]) + [
        node(text=["Every evening I read the names of everybody he carried. It takes eleven years. I'm on my third time round.", "People ask if it's sad. It's a list of people who arrived."], ask=[opt('What was his name?', goto='name'), opt('What is up there?', goto='up')]),
        node('name', text=["We don't know. He fell across the gap so the last ones could run over his back, and nobody stopped to ask.", "So I leave a pause. Listen. ...There. That's him."]),
        node('up', text=["The walk on the breastbone. Two stairs behind the organ.", "You can see Mulch from there, if he's up to his knees yet."])])
npc('michaelmas', 'Michaelmas Pike', 'Keeper of the Alley', look=person(SKIN[1], '#9c4a2f', '#c4482a', '#3a2f28', 'uniform', 'cap', 'beard'), voice=.95, idle=["Ten pins, ten shins.", "Don't thank me, thank the legs.", "The ball has asked me to say he's ready."],
    talk=after(["The living come at weekends now. Under sixty points, mostly."], ["I asked the pins if they'd rather be wheat. They want one more game."], ["Everybody tells their best throw. None of them are true. It's a very good custom."]) + [
        node(when={'quest:shins': 'step:tell'}, text=["Sixty! With that arm! The pins want to shake your hand. They haven't got any. It's a problem.", "Here. And come back, the record isn't shy."]),
        node(when={'quest:shins': 'new'}, text=["Giant skittles! Ring the bell and the ball comes to you. Then walk with your eyes: he rolls where you look.", "Five balls. All ten at once is ten extra. Things cross the lane. We don't aim at those, we just don't miss them."], ask=[opt('Give me a ball.', do=['start:shins']), opt('What was he, the ball?', goto='ball')]),
        node('ball', text=["A magistrate. He says this is better. You meet people.", "Watch the red pin in the middle. She's his ex-wife."], ask=[opt('Give me a ball.', do=['start:shins'])]),
        node(text=["Ring the bell when you like. Look left, he goes left. Look at a robin, well.", "Thirty is polite. Sixty is a bowler. Ninety, and I name a pin after you."])])

quest('mulch', 'Something That Was Never Dead', cat='world', giver='vetch', why='There was a seed in the bed with Pippin. Nothing died to make it. Everybody here grows backwards, and this one would like to try forwards.', needs={'quest:heel': 'done'},
      steps=[step('plant', 'Plant the Small Pip: right-click the biggest bed there is, east of the garden', goal='signal:planted_mulch', pin='bed_mulch'),
             step('tend', 'Care for him three times: bone meal, the watering can, shears, a stick, or crouch beside his bed for a while', goal='signal:tended_mulch*3', pin='bed_mulch'),
             step('knee', 'He grows while you are away. When he has knees, go and sit on one', goal='visit:mulch_knee', pin='mulch_knee'),
             step('ribs', 'When he has ribs, go in. The children have already moved some furniture', goal='visit:mulch_ribs', pin='mulch_ribs'),
             step('crown', 'When he has a head, climb up through his throat and stand on it', goal='visit:mulch_crown', pin='mulch_crown'),
             step('wake', 'When the village has decided about the bones, his eyes open. Then right-click the Walking Bell at his foot', goal='signal:mulch_up', pin='mulch_bell'),
             step('ride', 'Hold on. Press A or D when he sways', goal='signal:mulch_walked', pin='mulch_bell', done=['set:mulch=walked'])],
      reward=['xp:900', 'giant_ticket', 'wishbone*2', 'milk_tooth'])
quest('evening_round', 'Good Evening, Heads', cat='world', giver='bryony', why='Three skulls, six eyes, and nobody has lit them since her knees went.',
      steps=[step('light', 'Light all six eyes of Lantern Head: right-click the wick behind each one', goal='fact:eyes=lit', pin='lantern_top'), step('look', 'Go down to the square and look up with Bryony', goal='talk:bryony', pin='bryony')], reward=['xp:350', 'jaw_lantern*8', 'milk_tooth', 'heartwood*4'])
quest('shins', 'Ten Pins, Ten Shins', cat='mastery', giver='michaelmas', why='The ball has asked for you by name. He asks for everybody by name, he was a magistrate.',
      steps=[step('sixty', 'Score sixty at the Alley: right-click the bell, then look where the ball should go', goal='signal:alley_sixty', pin='alley_throw'), step('tell', 'Tell Michaelmas. He was standing next to you, but tell him', goal='talk:michaelmas', pin='michaelmas')], reward=['xp:400', 'bright_button*12', 'giantiron_ingot*6'])
for i in range(1, 6): change(when={'stage_mulch': str(i)}, ops=[put('mulch', f'mulch_{i}')])
change(when={'eyes': 'lit'}, ops=[swap('lantern_head', {'dark_eye': 'lit_eye'})])
change(when={'mulch': 'walked'}, ops=[move('wick', 'point:mulch_crown'), move('moth', 'point:mulch_ribs')])

# --- giants growing, people coming home, three autumns ----------------------------------------------------------------
for s in ('ears', 'eyes'): change(when={'stage_winnow': s}, ops=[put('winnow', f'winnow_{s}')]); change(when={'stage_marl': s}, ops=[put('marl', f'marl_{s}')])
for s in ('feet', 'ears', 'eyes'): change(when={'stage_bellwether': s}, ops=[put('furrow', f'bell_{s}')])
change(when={'linnet': 'home'}, ops=[move('linnet', 'point:orrin_home')])
change(when={'ash': 'home'}, ops=[move('ash', 'point:orrin_table')])
SITES = ['nursery', 'marl', 'winnow', 'long_room', 'split', 'sow_field', 'furrow', 'mulch', 'lantern_head', 'long_back', 'alley']
dyed = lambda **m: [swap(x, m) for x in SITES]
change(when=KEEP, ops=[*dyed(moss_leaves='rust_leaves'), put('nursery', 'nursery_keep'), put('marl', 'marl_keep'), move('candlemas', 'point:two_cups'), skylook(sky(day=True, time=12100, fog='#ff9a55', sky='#b8543f', light=.24, clouds=True, sun=True))])
change(when={'false_heaven:crane': 'gone', 'resolution': 'keep'}, ops=[gone('crane')])
change(when=FREE, ops=[*dyed(rust_leaves='moss_leaves', black_loam='grass_block'), put('nursery', 'nursery_free'), put('marl', 'marl_free'), gone('crane'), move('barley', 'point:heel'), stop_spawn('hollow'), stop_spawn('wrong_bone'), skylook(sky(day=True, time=3000, fog='#d8f0ff', sky='#4f9df0', light=.3, clouds=True, sun=True))])
change(when=SHARE, ops=[*dyed(rust_leaves='cherry_leaves'), put('nursery', 'nursery_share'), put('marl', 'marl_share'), gone('crane'), move('candlemas', 'point:candlemas_home'), move('lammas', 'point:heel'), stop_spawn('hollow'), skylook(sky(day=True, time=11000, fog='#ffd9a0', sky='#8f7fd0', light=.28, clouds=True, sun=True))])
