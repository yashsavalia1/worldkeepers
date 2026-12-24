"""The Nearly Fair: its people, what they sell and what one wins there. The camp and the games: src/main/java/dev/worldkeepers/events/Fair*.java."""
from wk import *

RED, CREAM, GOLD, TEAL, WOOD, IRON, PINK = '#c8403a', '#f2e6c8', '#e8b84a', '#3f9a92', '#8a6238', '#7d8894', '#f0a0b8'

# --- what is paid with and what is eaten ------------------------------------------------------------------------------
item('fair_ticket', 'Fair Ticket', 'fair_ticket', ['#e8b84a', RED, CREAM], 'Mam Tarbuck at the fair swaps them for prizes. Printed on one side, they ran out of time before the other.', kind='curio', stack=16)
food('candy_floss', 'Candy Floss', 'candy_floss', [PINK, WOOD], hunger=2, sat=.2, effects=[('speed', 30, 0)], lore='Spun, and never quite finished. It is gone in one go, as such things are.')
food('toffee_turnip', 'Toffee Turnip', 'toffee_turnip', ['#c87a30', '#6d9048', '#c890c0'], hunger=6, sat=.6, effects=[('absorption', 60, 0)], lore='Mrs Nutt says the turnip likes it.')
food('hot_nuts', 'Hot Nuts in Paper', 'hot_nuts', ['#8a5a3a', CREAM], hunger=4, sat=.7, effects=[('fire_resistance', 60, 0)], lore='Stay too hot to hold until the last one. Nobody knows why, or wants to stop it.')

# --- things nobody else sells -----------------------------------------------------------------------------------------
item('balloon', 'Fair Balloon', 'balloon', [RED, CREAM, '#5a5048'], 'Right click, and it takes you up, because nobody ever told it not to. Comes down kindly.', use='balloon', stack=16)
item('throw_ball', 'Rag Ball', 'throw_ball', [TEAL, CREAM, RED], 'For throwing at things that have it coming. Half a ball, really: it does not come back.', use='throw_ball', stack=16)
item('sparkler', 'Half a Sparkler', 'flower', ['#ffd27a', WOOD, CREAM], 'Somebody on the Moon had the idea of a whole firework and got this far.', use='sparkler', stack=16)
item('stall_bell', "Barker's Bell", 'stall_bell', [GOLD, WOOD, IRON], 'Ring it, and whatever lurks nearby looks up, and shows. Then it needs a rest.', kind='tool', use='stall_bell', stack=1)
item('fortune', 'Fortune Slip', 'letter', [CREAM, RED, '#5a5048'], 'Written by a goose with a pen tied to its foot. Mrs Nutt corrects the spelling.', kind='letter', use='fortune', stack=16)
accessory('third_cup', "The Third Cup", 'third_cup', ['#d8d0c0', TEAL, GOLD], effect='vanilla:luck', text='Somebody drank from it for years, and always guessed it was the other one. A little luck.')
accessory('dorrit_ribbon', "Dorrit's Spare Ribbon", 'cloth', [RED, GOLD], effect='vanilla:haste', text='She was given it at nine for lifting a calf. The calf is still cross. You work a little faster.')
accessory('straw_band', "A Band off Abe's Hat", 'ring', ['#d8c07a', RED], effect='vanilla:jump_boost', text='It has been knocked off so often that it jumps by itself. So do you, a little.')

block('paper_lantern', 'Fair Lantern', 'lantern', ['#e87a4a', CREAM, WOOD], shape='prop', hard=.4, light=14, sound='wool', text='Oiled paper and a candle that somebody promised to finish.',
      model=[B((5, 3, 5), (6, 8, 6), '#e87a4a', 'glow', True), B((4, 4, 4), (8, 6, 8), '#f0a060', 'glow', True), B((6, 2, 6), (4, 1, 4), WOOD, 'wood'), B((6, 11, 6), (4, 1, 4), WOOD, 'wood'), B((7.5, 12, 7.5), (1, 4, 1), '#5a3f28', 'wood')])
block('music_box', "Wendel's Small Organ", 'planks', [WOOD, GOLD], shape='prop', hard=.8, sound='wood', use='music_box', text='Turn the handle and it plays the one tune it knows, most of the way.',
      model=[B((2, 0, 4), (12, 8, 8), '#7a4a2a', 'wood'), B((1.5, 8, 3.5), (13, 1, 9), RED, 'cloth'), B((4, 9, 7), (1.5, 4, 2), GOLD, 'metal'), B((6.5, 9, 7), (1.5, 6, 2), GOLD, 'metal'), B((9, 9, 7), (1.5, 5, 2), GOLD, 'metal'), B((11.5, 9, 7), (1.5, 3, 2), GOLD, 'metal'), B((14, 3, 7), (2, 1, 1), IRON, 'metal'), B((15, 1, 6.5), (1, 3, 2), WOOD, 'wood')])
block('tin_duck', 'Tin Duck', 'plate', ['#f4f0e6', '#e8803a'], shape='prop', hard=.5, sound='metal', use='quack', text='Knocked over two thousand times. Got up every time.',
      model=[B((5, 0, 5), (6, 1, 6), IRON, 'metal'), B((7.5, 1, 7.5), (1, 3, 1), IRON, 'metal'), B((4, 4, 6), (8, 5, 4), '#f4f0e6', 'metal'), B((9, 8, 6), (4, 5, 4), '#f4f0e6', 'metal'), B((13, 9, 7), (2, 1.5, 2), '#e8803a', 'metal'), B((11, 11, 5.7), (1, 1, .4), '#17171c'), B((3, 7, 7), (2, 3, 2), '#e8e4da', 'metal')])
block('carousel_horse', 'Carousel Horse', 'planks', [CREAM, RED], shape='prop', hard=.8, sound='wood', text='It was never attached to a carousel. There was never a carousel.',
      model=[B((2, 0, 4), (12, 1, 8), '#5a3f28', 'wood'), B((7.5, 1, 7.5), (1, 15, 1), GOLD, 'metal'), B((3, 6, 6), (10, 5, 4), CREAM, 'wood'), B((11, 9, 6.5), (3, 6, 3), CREAM, 'wood'), B((12, 13, 6.5), (4, 3, 3), CREAM, 'wood'), B((5, 11, 5.8), (5, 1, 4.4), RED, 'cloth'), B((10, 11, 7), (1.5, 4, 2), RED, 'cloth'), B((2, 8, 7), (1, 3, 2), RED, 'cloth'), B((4, 2, 6), (1.5, 4, 1.5), CREAM, 'wood'), B((10.5, 2, 8.5), (1.5, 4, 1.5), CREAM, 'wood')])

relic('the_last_peg', 'The Last Peg', 'hammer', [GOLD, WOOD, RED], skill='Ring It Up', cooldown=200, text='The skill strikes a spot like the fair bell: everything there goes up, and stays dizzy when it lands.',
      lore='The only thing the fair ever finished. Mam Tarbuck made it, and has never dared to use it on a tent.',
      model=[B((-1, -10, -1), (2, 30, 2), WOOD, 'wood'), B((-1.5, -10, -1.5), (3, 3, 3), GOLD, 'metal'), B((-1.4, -4, -1.4), (2.8, 6, 2.8), RED, 'cloth'), B((-4, 18, -4), (8, 10, 8), '#a87a48', 'wood'), B((-4.5, 19, -4.5), (9, 2, 9), IRON, 'metal'), B((-4.5, 25, -4.5), (9, 2, 9), IRON, 'metal'), B((-2.5, 28, -2.5), (5, 3, 5), GOLD, 'metal'), B((4, 14, -.5), (1, 8, 1), RED, 'cloth'), B((-5, 12, -.5), (1, 9, 1), CREAM, 'cloth')])

feat('fairground', 'Something From Every Stall', 'Win each game of the Nearly Fair once', count=4)
feat('all_four', 'Nearly Finished', 'Win all four games of the Nearly Fair in one visit', title='the Steady Handed')

# --- six people -------------------------------------------------------------------------------------------------------
SETTLED = ['keep', 'free', 'share', 'other']
def done(ns): return {f'{ns}:resolution': SETTLED}
CHAMP, RAIDED, SEASONED = {'flag:events:fair_champion': True}, {'events:raid': 'known'}, {'level': 12}


def keeper(id, name, job, look, voice, idle, deeds, hello, menu, extra=(), **k):
    ask = lambda: [opt(t, do=d, goto=g) for t, d, g in menu]
    npc(id, name, job, look=look, voice=voice, idle=idle, **k,
        talk=[*[node(when=w, text=t, ask=ask()) for w, t in deeds], node(text=hello, ask=ask()), *extra])


def play(game): return ('A go, please. Two marks.', [f'signal:events:fair_{game}'], None)
BYE = ('Not today.', [], None)
HOW = ('How does it work?', [], 'how')
def how(game, *text): return node('how', text=list(text), ask=[opt('A go, please. Two marks.', do=[f'signal:events:fair_{game}']), opt('I see.')])


keeper('tarbuck', 'Mam Tarbuck', 'Runs the fair, nearly', person('#c98a62', '#c8c4b8', '#8a2f4a', '#3a3048', style='dress', hat='tall', hair_style='bun', age='old'), .85,
    ['We open the moment the last tent is up. So, any year now.', 'Has anybody seen my other mallet?', 'Mind the rope. Mind the other rope.'],
    [(CHAMP, ['There is the one who won the lot.', 'I have hidden the good chairs.']),
     (done('buried_sun'), ['My knees say the winters have turned.', 'Somebody did something below. You have the look.']),
     (done('sleeping_kingdom'), ['We all slept last night. All of us, goose included.', 'Was that you? Do not answer, take a toffee.']),
     (done('last_migration'), ['We found you on the first go. We never find anything on the first go.', 'The roads hold now, and I hear you held them.']),
     (RAIDED, ['They say you stood in front of the sacks in town.', 'We could use somebody to stand in front of the toffee.'])],
    ['Welcome to the Nearly Fair. Watch your feet, we are still setting up.', 'Four games, two marks a go. Win one and you get three tickets. I swap tickets for prizes: steel, balloons, lanterns.'],
    [('Show me the prizes.', ['shop'], None), ('What is this fair?', [], 'fair'), ('Could the whole fair move on?', [], 'away'), BYE],
    extra=[node('fair', text=['My mother started it. She got as far as the flags.', 'Four games, one stall, two marks a go. Win all four and I shall be put out.'], ask=[opt('Good to know.')]),
           node('away', text=['All of us? Tents, goose and all, for everybody?', 'We would not be back for a good while.'], ask=[opt('Yes. Please move on.', do=['signal:events:fair_no']), opt('No. Stay.')])],
    shop=[('fair_ticket*6', 'paper_lantern*4'), ('fair_ticket*6', 'sparkler*8'), ('fair_ticket*9', 'tin_duck*1'), ('fair_ticket*12', 'balloon*6'), ('fair_ticket*18', 'carousel_horse*1'), ('fair_ticket*6', 'coin*3'), ('fair_ticket*4', 'firstmark:firstmark_steel*2')])

keeper('wendel', 'Wendel Crisp', 'Ducks, and the organ', person('#e6b898', '#c4573a', '#3f9a92', '#4a3a30', style='apron', hat='cap'), 1.1,
    ['The organ plays itself. I have asked it to stop.', 'That hen is my own. Do not shoot my hen.', 'A duck got up on its own this morning. We are not talking about it.'],
    [(CHAMP, ['You. My ducks have heard about you.', 'Please be gentle, some of them are new.']),
     (done('borrowed_moon'), ['Corks fall where they are aimed again. Since the Moon.', 'Bad for business, that. Good for the rest of us.']),
     (SEASONED, ['That is a steady arm. I can see it from here.', 'I will have to make the ducks faster. I will not, but I should.'])],
    ['Ten corks. Seven ducks\' worth, and no hens.', 'The little gold one counts for three.'],
    [play('gallery'), HOW, BYE], extra=[how('gallery', 'The cork takes a moment, so aim ahead of the duck.', 'Hit the hen and she takes two ducks back. And a little off me.')])

keeper('dorrit', 'Big Dorrit', 'The strength bell', person('#a8704a', '#2a2018', '#c8403a', '#4a4a5a', style='coat', hair_style='bun'), .75,
    ['It is all in the timing. And the arms. Mostly the timing.', 'I rang it in my sleep once. Woke the goose.'],
    [(CHAMP, ['Here comes the whole fair in one person.', 'Ring it again. I like hearing it done properly.']),
     (RAIDED, ['I heard about the raid on the town.', 'Whoever held on to those sacks had good arms.']),
     (done('bone_orchard'), ['My gran came to me in a dream and remembered my name.', 'She said she had met you. Said you were polite.'])],
    ['Three swings. Ring her twice and you have won.', 'Small people do it all the time. They wait.'],
    [play('bell'), HOW, BYE], extra=[how('bell', 'A mark runs up and down. Swing when it is in the gold.', 'It runs faster each swing. So breathe.')])

keeper('fenn', 'Fenn Oddly', 'Three teapots, one bean', person('#8a5a3e', '#17171c', '#6a4a8a', '#3a3a48', style='robe', hat='hood'), 1.0,
    ['The bean is perfectly happy. I ask it every morning.', 'I do not cheat. I feint. It is different, it has a shorter word.'],
    [(CHAMP, ['Oh no. It is the one who looks.', 'Most people only watch.']),
     ({'false_heaven:resolution': ['free', 'share']}, ['Since the autumn my pots can break. Actually break.', 'I have never loved them so much.']),
     (done('sleeping_kingdom'), ['People have slept, and now they watch properly.', 'It is terrible for trade.'])],
    ['A bean, three pots, three goes.', 'Keep your eye on it. Both, if you have them.'],
    [play('pots'), HOW, BYE], extra=[how('pots', 'Watch them move, then point at one. Right three times wins.', 'Sometimes two pots only pretend to change places.')])

keeper('abe', 'Little Abe', 'Hat throw, and the hats', person('#e0a884', '#d8c07a', '#e8b84a', '#56719f', hat='straw', age='child'), 1.5,
    ['Those are my hats. I want them back after.', 'The wind is on my side. I pay it.', 'I am not little. The stall is big.'],
    [(CHAMP, ['You knocked all my hats off AND the rest.', 'I am telling.']),
     (done('seventh_expedition'), ['A man with a long coat tried your throw and missed all five.', 'He said you would not. Show me.']),
     (RAIDED, ['I saw them come for the sacks! I was under a crate.', 'Throw like somebody is after your turnips.'])],
    ['Three hats, five balls! The flag tells you the wind.', 'Nobody reads the flag. Read the flag.'],
    [play('hats'), HOW, BYE], extra=[how('hats', 'Point where you want it to go. Hold on, the arm swings, let go.', 'The wind is different every throw. The flag knows.')])

def guest(id, name, job, look, voice, *says):
    npc(f'visit_{id}', name, job, look=look, voice=voice, idle=list(says[0]), talk=[node(text=t, ask=[opt('Enjoy the fair.')]) if i == len(says) - 2 else node(when=RAIDED, text=t, ask=[opt('Enjoy the fair.')]) for i, t in enumerate(says[1:])])


guest('olive', 'Olive Stubbs', 'Here for the toffee', person('#d9a07a', '#7a3a24', '#e8b84a', '#5a4636', style='dress', hair_style='bun'), 1.15,
    ['I came for the toffee. I am staying for the second toffee.', 'My husband is at the bell. He has been at the bell since noon.'],
    ['You are the one from the sacks! Take the front of the queue.', 'There is no queue. But you may have the front of it.'],
    ['Do not let her talk you into the turnip.', 'I say that as somebody on her third turnip.'])
guest('barnaby', 'Barney Stubbs', 'On his ninth swing', person('#c98a62', '#4a3020', '#3f7a5a', '#3a3a48', style='coat', hat='cap', hair_style='beard'), .8,
    ['Nearly had it. I think that is what the fair is named after.', 'It is all in the wrist. My wrist is elsewhere today.'],
    ['Dorrit says wait. I have been waiting for nine swings.', 'Please do not tell Olive how many marks that is.'])
guest('tuppy', 'Tuppy', 'May have one thing', person('#e6b898', '#c4573a', '#c8403a', '#56719f', age='child'), 1.7,
    ['Every balloon is looking at me.', 'I am allowed ONE thing. I am thinking.'],
    ['If I take the balloon I cannot take the duck.', 'If I take the duck, the balloon will know.'])
guest('moss', 'Linnie', 'Is minding Tuppy', person('#e6b898', '#c4573a', '#6a4a8a', '#4a4a5a', style='dress', age='child', hair_style='long'), 1.5,
    ['Tuppy has been thinking for an hour.', 'It is never the pot I say. I say it anyway.'],
    ['I watched the teapots until I saw two beans.', 'There is only one. I asked.'])
guest('alder', 'Grandad Hob', 'Is only sitting down for a moment', person('#d8a888', '#d8d4c8', '#7a5a3a', '#4a4038', style='coat', hat='straw', age='old', hair_style='beard'), .75,
    ['I danced to this tune when the organ was new. It was slower. So was I.', 'They put the tent up crooked every time. Straight, it would be some other tent.'],
    ['We stood on the wall, when I was young, and threw soup.', 'You did it better. Less soup.'],
    ['Her mother asked me to hold a rope for a moment.', 'That was forty fairs ago. I still have the rope.'])
guest('hesper', 'Hesper Lune', 'Would dance, if somebody asked', person('#8a5a3e', '#17171c', '#f0a0b8', '#6a3a5a', style='dress', hair_style='long'), 1.2,
    ['One, two, and a bit. One, two, and a bit.', 'The organ only knows the one. It knows it very well.'],
    ['The lamps are all put up by hand, one after the other.', 'By the time the last one is lit, it is time to take the first one down.'])
guest('quill', 'Mr Peverell', 'Is counting the lamps', person('#e0b89a', '#6a6a6a', '#2f3f5a', '#2a2a32', style='uniform', hat='tall'), .95,
    ['A hundred and six. Or seven. One of them moved.', 'I lose my place and start again. Gladly.'],
    ['Nobody has asked me for a report.', 'There will be one.'])
guest('odd', 'Nan Threadgold', 'Mends what the fair forgets', person('#b87a52', '#e0dcd0', '#5a7a8a', '#4a3a4a', style='apron', age='old', hair_style='bun'), 1.05,
    ['I sewed that flag on straight. They have put it up crooked, out of respect.', 'Red, cream, red, cream. Then I ran out of red. Then I ran out of cream.'],
    ['There are eleven patches in that tent, and one tent in those patches.', 'Look up. You will not find where it starts.'])

npc('nutt', 'Mrs Nutt', 'Sells what nobody else would', look=person('#d8a888', '#6a5a4a', '#6d9048', '#7a4a2a', style='apron', hat='brim', hair_style='bun', age='old'), voice=1.2,
    idle=['Toffee on a turnip. Do not look at me like that.', 'Everything here is nearly as good as it sounds.', 'I had the nuts before he had the organ.'],
    shop=[('coin*2', 'candy_floss*2'), ('coin*3', 'toffee_turnip*2'), ('coin*3', 'hot_nuts*3'), ('coin*4', 'balloon*3'), ('coin*3', 'throw_ball*4'), ('coin*3', 'sparkler*3'), ('coin*2', 'fortune*3'), ('coin*24', 'stall_bell*1'), ('coin*16', 'music_box*1'), ('coin*5', 'paper_lantern*2')],
    talk=[
        node(when=CHAMP, text=['Champion. Champions pay the same.', 'They do get a bigger smile. There.'], ask=[opt('Show me your things.', do=['shop']), opt('Another time.')]),
        node(when=done('buried_sun'), text=['My nut pan heats up without me blowing on it.', 'Twenty years of blowing. Thank whoever. You? Hm.'], ask=[opt('Show me your things.', do=['shop']), opt('Another time.')]),
        node(text=['Sweets, strings, bells and nonsense.', 'You will not find these anywhere else. People have been spared.'], ask=[opt('Show me your things.', do=['shop']), opt('Another time.')])])
