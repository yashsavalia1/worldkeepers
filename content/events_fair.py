"""The fair: its people, what they sell and what one wins there. The camp and the games: src/main/java/dev/worldkeepers/events/Fair*.java."""
from wk import *

RED, CREAM, GOLD, TEAL, WOOD, IRON, PINK = '#c8403a', '#f2e6c8', '#e8b84a', '#3f9a92', '#8a6238', '#7d8894', '#f0a0b8'

# --- what is paid with and what is eaten ------------------------------------------------------------------------------
item('fair_ticket', 'Fair Ticket', 'fair_ticket', ['#e8b84a', RED, CREAM], 'Win them in the games of the fair. Mam Tarbuck there swaps them for prizes.', kind='curio', stack=16)
food('candy_floss', 'Candy Floss', 'candy_floss', [PINK, WOOD], hunger=2, sat=.2, effects=[('speed', 30, 0)], lore='Sweet. You run faster for 30 seconds.')
food('toffee_turnip', 'Toffee Turnip', 'toffee_turnip', ['#c87a30', '#6d9048', '#c890c0'], hunger=6, sat=.6, effects=[('absorption', 60, 0)], lore='Filling, and gives you extra hearts for a minute.')
food('hot_nuts', 'Hot Nuts in Paper', 'hot_nuts', ['#8a5a3a', CREAM], hunger=4, sat=.7, effects=[('fire_resistance', 60, 0)], lore='Fire does not hurt you for a minute.')

# --- things nobody else sells -----------------------------------------------------------------------------------------
item('balloon', 'Fair Balloon', 'balloon', [RED, CREAM, '#5a5048'], 'Right click: it lifts you up, and you float down slowly.', use='balloon', stack=16)
item('throw_ball', 'Rag Ball', 'throw_ball', [TEAL, CREAM, RED], 'Right click to throw it.', use='throw_ball', stack=16)
item('sparkler', 'Half a Sparkler', 'flower', ['#ffd27a', WOOD, CREAM], 'Right click for a small firework.', use='sparkler', stack=16)
item('stall_bell', "Barker's Bell", 'stall_bell', [GOLD, WOOD, IRON], 'Right click: enemies near you glow for a while, also behind walls.', kind='tool', use='stall_bell', stack=1)
accessory('third_cup', "The Third Cup", 'third_cup', ['#d8d0c0', TEAL, GOLD], effect='vanilla:luck', text='Wear it: you have a little more luck.')
accessory('dorrit_ribbon', "Dorrit's Spare Ribbon", 'cloth', [RED, GOLD], effect='vanilla:haste', text='Wear it: you dig a little faster.')
accessory('straw_band', "A Band off Abe's Hat", 'ring', ['#d8c07a', RED], effect='vanilla:jump_boost', text='Wear it: you jump a little higher.')

block('paper_lantern', 'Fair Lantern', 'lantern', ['#e87a4a', CREAM, WOOD], shape='prop', hard=.4, light=14, sound='wool', text='A bright paper lamp.',
      model=[B((5, 3, 5), (6, 8, 6), '#e87a4a', 'glow', True), B((4, 4, 4), (8, 6, 8), '#f0a060', 'glow', True), B((6, 2, 6), (4, 1, 4), WOOD, 'wood'), B((6, 11, 6), (4, 1, 4), WOOD, 'wood'), B((7.5, 12, 7.5), (1, 4, 1), '#5a3f28', 'wood')])
block('music_box', "Wendel's Small Organ", 'planks', [WOOD, GOLD], shape='prop', hard=.8, sound='wood', use='music_box', text='Right click: it plays a tune.',
      model=[B((2, 0, 4), (12, 8, 8), '#7a4a2a', 'wood'), B((1.5, 8, 3.5), (13, 1, 9), RED, 'cloth'), B((4, 9, 7), (1.5, 4, 2), GOLD, 'metal'), B((6.5, 9, 7), (1.5, 6, 2), GOLD, 'metal'), B((9, 9, 7), (1.5, 5, 2), GOLD, 'metal'), B((11.5, 9, 7), (1.5, 3, 2), GOLD, 'metal'), B((14, 3, 7), (2, 1, 1), IRON, 'metal'), B((15, 1, 6.5), (1, 3, 2), WOOD, 'wood')])
block('tin_duck', 'Tin Duck', 'plate', ['#f4f0e6', '#e8803a'], shape='prop', hard=.5, sound='metal', use='quack', text='Right click: it quacks.',
      model=[B((5, 0, 5), (6, 1, 6), IRON, 'metal'), B((7.5, 1, 7.5), (1, 3, 1), IRON, 'metal'), B((4, 4, 6), (8, 5, 4), '#f4f0e6', 'metal'), B((9, 8, 6), (4, 5, 4), '#f4f0e6', 'metal'), B((13, 9, 7), (2, 1.5, 2), '#e8803a', 'metal'), B((11, 11, 5.7), (1, 1, .4), '#17171c'), B((3, 7, 7), (2, 3, 2), '#e8e4da', 'metal')])
block('carousel_horse', 'Carousel Horse', 'planks', [CREAM, RED], shape='prop', hard=.8, sound='wood', text='A wooden horse, only to look at.',
      model=[B((2, 0, 4), (12, 1, 8), '#5a3f28', 'wood'), B((7.5, 1, 7.5), (1, 15, 1), GOLD, 'metal'), B((3, 6, 6), (10, 5, 4), CREAM, 'wood'), B((11, 9, 6.5), (3, 6, 3), CREAM, 'wood'), B((12, 13, 6.5), (4, 3, 3), CREAM, 'wood'), B((5, 11, 5.8), (5, 1, 4.4), RED, 'cloth'), B((10, 11, 7), (1.5, 4, 2), RED, 'cloth'), B((2, 8, 7), (1, 3, 2), RED, 'cloth'), B((4, 2, 6), (1.5, 4, 1.5), CREAM, 'wood'), B((10.5, 2, 8.5), (1.5, 4, 1.5), CREAM, 'wood')])


# --- six people -------------------------------------------------------------------------------------------------------
def keeper(id, name, job, look, voice, idle, hello, menu, extra=(), **k):
    npc(id, name, job, look=look, voice=voice, idle=idle, **k, talk=[node(text=hello, ask=[opt(t, do=d, goto=g) for t, d, g in menu]), *extra])


def play(game): return ('I want to play. (2 marks)', [f'signal:events:fair_{game}'], None)
BYE = ('Not today.', [], None)
HOW = ('How does it work?', [], 'how')
def how(game, *text): return node('how', text=list(text), ask=[opt('I want to play. (2 marks)', do=[f'signal:events:fair_{game}']), opt('I see.')])


keeper('tarbuck', 'Mam Tarbuck', 'who runs the fair', person('#c98a62', '#c8c4b8', '#8a2f4a', '#3a3048', style='dress', hat='tall', hair_style='bun', age='old'), .85,
    ['Four games, two marks each!', 'Bring me your tickets, I have prizes.', 'Mind the ropes.'],
    ['Welcome to the fair! There are four games, and each costs two marks.', 'If you win, you get three tickets. Bring them to me and I give you prizes for them.'],
    [('Show me the prizes.', ['shop'], None), ('Which games are there?', [], 'fair'), ('Could the fair move on?', [], 'away'), BYE],
    extra=[node('fair', text=['Shoot the ducks, ring the bell, find the bean, throw at the hats.', 'Right click the person at the stall to play.'], ask=[opt('Good to know.')]),
           node('away', text=['Then the whole fair leaves, for everybody.', 'It comes back another day. Are you sure?'], ask=[opt('Yes. Please move on.', do=['signal:events:fair_no']), opt('No. Stay.')])],
    shop=[('fair_ticket*6', 'paper_lantern*4'), ('fair_ticket*6', 'sparkler*8'), ('fair_ticket*9', 'tin_duck*1'), ('fair_ticket*12', 'balloon*6'), ('fair_ticket*18', 'carousel_horse*1'), ('fair_ticket*6', 'coin*3'), ('fair_ticket*4', 'firstmark:firstmark_steel*2')])

keeper('wendel', 'Wendel', 'with the tin ducks', person('#e6b898', '#c4573a', '#3f9a92', '#4a3a30', style='apron', hat='cap'), 1.1,
    ['Shoot the ducks, not the hen!', 'Ten corks, two marks.'],
    ['Shoot the tin ducks. You have ten corks and need seven points.', 'The little gold duck counts for three.'],
    [play('gallery'), HOW, BYE], extra=[how('gallery', 'The cork takes a moment to fly, so aim a little ahead of the duck.', 'Don\'t hit the hen, she costs you two points.')])

keeper('dorrit', 'Dorrit', 'with the strength bell', person('#a8704a', '#2a2018', '#c8403a', '#4a4a5a', style='coat', hair_style='bun'), .75,
    ['Who is strong enough to ring the bell?', 'Wait for the gold, then swing!'],
    ['You have three swings. Ring the bell twice and you win.'],
    [play('bell'), HOW, BYE], extra=[how('bell', 'A mark runs up and down. Swing when it\'s in the gold part.', 'It gets faster with each swing.')])

keeper('fenn', 'Fenn', 'with the three teapots', person('#8a5a3e', '#17171c', '#6a4a8a', '#3a3a48', style='robe', hat='hood'), 1.0,
    ['Where is the bean?', 'Watch the pots closely.'],
    ['There\'s a bean under one of three teapots. Find it three times and you win.'],
    [play('pots'), HOW, BYE], extra=[how('pots', 'Watch the pots move, then point at the one with the bean.', 'Sometimes two pots only pretend to change places.')])

keeper('abe', 'Little Abe', 'with the hats', person('#e0a884', '#d8c07a', '#e8b84a', '#56719f', hat='straw', age='child'), 1.5,
    ['Knock my hats off!', 'Look at the flag, it shows the wind.'],
    ['Knock off three hats with five balls and you win.', 'Look at the flag, it shows you the wind.'],
    [play('hats'), HOW, BYE], extra=[how('hats', 'Point where you want to throw, hold, and let go.', 'The wind pushes the ball. It\'s different every time.')])

def guest(id, name, job, look, voice, *says):
    npc(f'visit_{id}', name, job, look=look, voice=voice, idle=list(says), talk=[node(text=list(says), ask=[opt('Have fun.')])])


guest('olive', 'Olive', 'a visitor', person('#d9a07a', '#7a3a24', '#e8b84a', '#5a4636', style='dress', hair_style='bun'), 1.15, 'The toffee turnips are very good.', 'Mrs Nutt sells them, over there.')
guest('barnaby', 'Barney Stubbs', 'a visitor', person('#c98a62', '#4a3020', '#3f7a5a', '#3a3a48', style='coat', hat='cap', hair_style='beard'), .8, 'I tried the bell nine times.', 'Dorrit says I have to wait for the gold.')
guest('tuppy', 'Tuppy', 'a visitor', person('#e6b898', '#c4573a', '#c8403a', '#56719f', age='child'), 1.7, 'I want a balloon!', 'Or the duck. You get the duck when you win at the ducks.')
guest('moss', 'Linnie', 'a visitor', person('#e6b898', '#c4573a', '#6a4a8a', '#4a4a5a', style='dress', age='child', hair_style='long'), 1.5, 'I never find the bean.', 'Some of the pots only pretend to move.')
guest('alder', 'Grandad Hob', 'a visitor', person('#d8a888', '#d8d4c8', '#7a5a3a', '#4a4038', style='coat', hat='straw', age='old', hair_style='beard'), .75, 'I\'ve been to this fair forty times.', 'It never stays longer than half an hour.')
guest('hesper', 'Hesper', 'a visitor', person('#8a5a3e', '#17171c', '#f0a0b8', '#6a3a5a', style='dress', hair_style='long'), 1.2, 'I love the music here.', 'You can buy a small organ from Mrs Nutt.')
guest('quill', 'Mr Peverell', 'a visitor', person('#e0b89a', '#6a6a6a', '#2f3f5a', '#2a2a32', style='uniform', hat='tall'), .95, 'I counted a hundred and six lamps.', 'Mam Tarbuck gives you such lamps for tickets.')
guest('odd', 'Nan Threadgold', 'who mends the tents', person('#b87a52', '#e0dcd0', '#5a7a8a', '#4a3a4a', style='apron', age='old', hair_style='bun'), 1.05, 'I sewed all these flags.', 'If you win all four games in one visit, everybody will hear about it.')

npc('nutt', 'Mrs Nutt', 'who sells sweets and toys', look=person('#d8a888', '#6a5a4a', '#6d9048', '#7a4a2a', style='apron', hat='brim', hair_style='bun', age='old'), voice=1.2,
    idle=['Toffee turnips! Hot nuts!', 'Nobody else sells these things.', 'A balloon for the way home?'],
    shop=[('coin*2', 'candy_floss*2'), ('coin*3', 'toffee_turnip*2'), ('coin*3', 'hot_nuts*3'), ('coin*4', 'balloon*3'), ('coin*3', 'throw_ball*4'), ('coin*3', 'sparkler*3'), ('coin*24', 'stall_bell*1'), ('coin*16', 'music_box*1'), ('coin*5', 'paper_lantern*2')],
    talk=[node(text=['I sell sweets, balloons, bells and small fireworks.', 'You find these things only here at the fair.'], ask=[opt('Show me your things.', do=['shop']), opt('Another time.')])])
