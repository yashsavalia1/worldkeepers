"""The Night Shift: an endless run through halls that never happened. Halls live in night_shift_builds.py, people in night_shift_people.py, the rules in worlds/NightShift.java."""
from wk import *

W = world('night_shift', 'The Night Shift', act=5, subtitle='Somebody has to stay up', gen=gen('void'), sky=sky(day=False, time=18000, fog='#141628', sky='#0a0b16', stars=True, light=.3, fog_near=60, fog_far=200),
          zones=[zone('dark', 'After Hours', None, 'stone', 'stone', particles=['end_rod', .0004])], music='night_shift', arrival='punch_clock', tint='#e8c36a')
BRASS, BRASS2, INK, SHEET, BLUE, WARM = '#c9a04c', '#8d6a2c', '#1d1b26', '#f6f2e6', '#3a4a86', '#ffd98a'

# --- blocks -----------------------------------------------------------------------------------------------------------
block('shut_door', 'Shut Door', 'planks', ['#4a3a52', '#372a40', '#5d4a66'], hard=-1, drops=None, sound='wood')
block('open_door', 'Open Door', 'glass', ['#ffe7a8', '#fff6d8'], hard=-1, drops=None, solid=False, light=13, glow=True)
block('tag_brass', 'Tag Brass', 'gold', [BRASS, BRASS2, '#f0d088'], shape='set', hard=3)
block('after_lamp', 'After Hours Lamp', 'lamp', [WARM, BRASS, '#fff3cf'], light=15, glow=True)
block('spring_quilt', 'Sprung Quilt', 'quilt', ['#6a5ac0', '#e8b84a', '#8a7ade'], bounce=1.0, hard=.8, sound='wool')
for d in ('east', 'west'): block(f'belt_{d}', 'Belt', 'stripes', ['#2f2f38', '#e8b84a'], hard=2, sound='metal', use=None)
block('note_stand', 'Note Stand', 'planks', ['#5b4030', BRASS], shape='prop', hard=-1, drops=None, light=9, use='night_shift:stand',
      model=[B((4, 0, 4), (8, 2, 8), BRASS2, 'metal'), B((7, 2, 7), (2, 9, 2), BRASS, 'metal'), B((2, 11, 3), (12, 2, 10), '#5b4030', 'wood'), B((3, 13, 4), (10, 1, 8), SHEET, 'paper', glow=True)])
block('time_clock', 'Time Clock', 'metal', [BRASS, INK], shape='prop', hard=-1, drops=None, light=12, use='night_shift:clock_in',
      model=[B((1, 0, 3), (14, 16, 10), '#4a3626', 'wood'), B((3, 6, 13), (10, 8, 1), SHEET, 'paper', glow=True), B((7, 9, 14), (2, 4, 1), INK), B((8, 9, 14), (4, 1, 1), INK), B((4, 2, 13), (8, 2, 2), BRASS, 'metal')])
block('empty_frame', 'Empty Frame', 'paper', [SHEET, '#e6e0cf'], hard=-1, drops=None, light=6, use='night_shift:frame')
block('erased', 'Erased Ground', 'paper', ['#fbfaf5', '#efece2'], shape='set', hard=.6)
block('pencil_line', 'Pencil Line', 'smooth', ['#4a4a52', '#5a5a64'], shape='set', hard=.6)
block('pencil_house', 'Drawing of a House', 'blueprint', ['#fdfcf8', '#4a4a52'], hard=.6)
block('ink_step', 'Fresh Ink', 'wax', ['#16141d', '#2c2a3a'], hard=.4, light=5, glow=True, sound='wool')

# --- items ------------------------------------------------------------------------------------------------------------
item('overtime', 'Overtime Slip', 'ticket', [SHEET, BRASS, '#7a1f2b'], 'Money of the Night Shift. The Lost Property Clerk in the staff room takes it for relics, armour and help that lasts.')
item('punch_card', 'Punch Card', 'ticket', ['#d8c48a', '#3a4a86', INK], 'Right click to go to the Night Shift, once the Attendant in the museum is beaten. During a shift it lists your notes. Crouch and right click twice to go home.', kind='tool', use='night_shift:card', stack=1)
item('night_locker_key', 'Locker Key', 'key', [BRASS, BRASS2], 'Right click a locker in the staff room, past the counter, to open it. Nobody came back for what is inside.', kind='curio', use='night_shift:locker', stack=16)
item('blank_corner', 'Corner of a Blank Page', 'letter', [SHEET, '#d8d2c0'], 'It is still warm, and there is nothing on it. Yet.', kind='curio', stack=16)
food('staff_biscuit', 'Staff Biscuit', 'bread', ['#d9a85a', '#a8763a'], hunger=7, sat=.9, effects=[('regeneration', 6, 0)], lore='From the tin marked NOT YOURS.')
recipe('punch_card', 1, 'minecraft:paper*2', 'ink_sac*1', 'gold_nugget*1')
recipe('staff_biscuit', 4, 'wheat*3', 'sugar*1', 'egg*1')
accessory('watchmans_whistle', "Watchman's Whistle", 'whistle', [BRASS, BRASS2], effect='night_shift:whistle', text='When you fall below a third of your health, everything within eight blocks is blown back. Once a minute. Worn by the night guard before last. The label says: "Whistle. Still warm. Dont know wich guard."')
accessory('spare_minute', 'A Spare Minute', 'bottle', ['#bfe0ff', BRASS], effect='night_shift:minute', text='Every tenth hit freezes the target for two seconds. Somebody saved it for later, all their life.')
accessory('night_owl_pin', 'Night Owl Pin', 'pin', ['#5a4a86', WARM], effect='vanilla:night_vision', text='You see in the dark. Thirty years on the same collar. The label says: "Pin. Misses its collar."')
armour('after_hours', 'After Hours', ['#2c3050', '#c9a04c', '#7a86b8'], heavy="Watchman's", medium='After Hours', light='Moonlight Smock', effect='night_shift:uniform', text='Museum cloth, with brass from the old rope stands. Every enemy you bring down leaves you a little faster for six seconds, up to five times.')
loot('locker', [('worldkeepers:paper', 2, 6, .5), ('overtime', 1, 3, .6), ('experience_bottle', 2, 6, .7), ('golden_apple', 1, 1, .25), ('staff_biscuit', 2, 4, .8), ('gold_ingot', 2, 6, .6), ('emerald', 1, 4, .5), ('diamond', 1, 2, .2), ('blank_corner', 1, 1, .05)])

# --- relics -----------------------------------------------------------------------------------------------------------
relic('last_torch', 'The Watchman\'s Torch', 'staff', ['#2c3050', BRASS, WARM], skill='Who Goes There', cooldown=200,
      text='Whatever stands in its light burns slowly, and only a boss still sees you. The skill freezes everything in the beam for three seconds.', lore='The first caretaker finished it alone, with a light the furnace people sent as a present. Whoever walks the round signs for it.',
      model=[B((-2, -4, -2), (4, 14, 4), '#2c3050', 'metal'), B((-3, 10, -3), (6, 4, 6), BRASS, 'metal'), B((-4, 14, -4), (8, 6, 8), '#2c3050', 'metal'), B((-5, 20, -5), (10, 3, 10), BRASS, 'metal'), B((-4, 23, -4), (8, 2, 8), WARM, glow=True), B((2, 4, -1), (1, 3, 2), '#c8443c', glow=True)])
relic('time_puncher', 'Clocking Off', 'hammer', ['#4a3626', BRASS, SHEET], skill='Time Is Up', cooldown=240,
      text='Every hit stamps the hour on an enemy. At twelve it is struck twelve times. The skill rings the hour for everything stamped at once.', lore='Finished by the museum\'s first clockmaker, on a day everybody else was late. Nobody has forgiven it.',
      model=[B((-1, -8, -1), (2, 26, 2), '#6a4a30', 'wood'), B((-7, 17, -5), (14, 14, 10), '#4a3626', 'wood'), B((-8, 16, -6), (16, 2, 12), BRASS, 'metal'), B((-8, 30, -6), (16, 2, 12), BRASS, 'metal'), B((-5, 32, -1), (10, 1, 2), INK), B((-4, 30, -1), (8, 9, 1), SHEET, 'paper', glow=True), B((-3, 36, -2), (2, 1, 1), '#7a1f2b'), B((0, 34, -2), (3, 1, 1), '#7a1f2b'),
             B((-4, 21, -6), (8, 5, 1), '#7a5a3c', 'wood'), B((7, 22, -1), (4, 2, 2), '#c0c0c8', 'metal'), B((10, 22, -1), (2, 9, 2), '#c0c0c8', 'metal'), B((9, 30, -2), (4, 4, 4), '#c8443c')])
relic('night_mop', 'The Night Mop', 'spear', ['#8a6238', '#dfe6ea', '#6fb7d8'], skill='Wet Floor', cooldown=140,
      text='Leaves the floor wet: you slide over it, they fall over on it. The skill: you ride the mop, and everything in the way is swept along.', lore='The first caretaker finished it on a wet evening. Three hundred years of other people\'s floors, and it was handed in as lost.',
      model=[B((-1, -14, -1), (2, 40, 2), '#8a6238', 'wood'), B((-6, 24, -2), (12, 3, 4), '#c8443c', 'metal'), B((-7, 27, -3), (14, 7, 6), '#dfe6ea', 'fur'), B((-8, 31, -2), (3, 6, 4), '#c9d6dc', 'fur'), B((5, 31, -2), (3, 6, 4), '#c9d6dc', 'fur'), B((-2, 32, -4), (4, 6, 8), '#6fb7d8', 'fur')])
relic('ring_of_doors', 'The Ring of Every Door', 'throwing', [BRASS, '#5a4a86', WARM], skill='Revolving Door', cooldown=180,
      text='Every key you throw leaves a door where it lands, for eight seconds. The skill takes you to the last door and slams it on everybody near.', lore='A locksmith of the caravans cut a key for every door they left behind. One hundred and twelve keys. One hundred and thirteen doors.',
      model=[B((-7, 8, -1), (14, 2, 2), BRASS, 'metal'), B((-7, 20, -1), (14, 2, 2), BRASS, 'metal'), B((-7, 10, -1), (2, 10, 2), BRASS, 'metal'), B((5, 10, -1), (2, 10, 2), BRASS, 'metal'), B((-1, 22, -1), (2, 12, 2), '#e8d090', 'metal'), B((1, 30, -1), (4, 2, 2), '#e8d090', 'metal'), B((1, 26, -1), (3, 2, 2), '#e8d090', 'metal'), B((-9, -4, -1), (2, 13, 2), '#5a4a86', 'metal'), B((7, -2, -1), (2, 12, 2), '#9a9aa8', 'metal'), B((-2, -2, -1), (3, 10, 2), BRASS2, 'metal')])
relic('first_pencil', 'The Pencil That Started It', 'greatsword', ['#f0b830', SHEET, INK], skill='Ink It', cooldown=220,
      text='Every swing leaves a line in the air. The skill inks them all in, and every line cuts at once, as often as you drew.', lore='It drew the first line there ever was. The Worldsmith sharpened it once, and then thought better of it.',
      model=[B((-2, -10, -2), (4, 4, 4), '#e88a9a', 'cloth'), B((-3, -6, -3), (6, 3, 6), '#c0c0c8', 'metal'), B((-3, -3, -3), (6, 30, 6), '#f0b830', 'wood'), B((-1, -3, -4), (2, 30, 8), '#d89a20', 'wood'), B((-2, 27, -2), (4, 5, 4), '#e8cfa0', 'wood'), B((-1, 32, -1), (2, 4, 2), INK)])

# --- creatures --------------------------------------------------------------------------------------------------------
mob('tidy_up', 'Tidy-Up', body=[P('body', (0, 4, 0), [B((-5, 0, -5), (10, 9, 10), '#8a8f9e', 'metal'), B((-6, 9, -6), (12, 2, 12), '#5a6070', 'metal'), B((-4, 3, -6), (3, 3, 1), '#ffd060', glow=True), B((1, 3, -6), (3, 3, 1), '#ffd060', glow=True)], role='body'), P('brush', (0, 2, -5), [B((-7, -2, -3), (14, 4, 4), '#c8443c', 'fur')], parent=None, role='spin'), P('leg1', (-3, 4, 2), [B((-1, -4, -1), (2, 4, 2), INK)], role='leg'), P('leg2', (3, 4, 2), [B((-1, -4, -1), (2, 4, 2), INK)], role='leg')],
    hits=4, speed=1.15, traits=['pack'], attacks=[atk('charge', windup=18, speed=1.1, length=9, tell='SWEEP!', color='#ffd060'), atk('melee', windup=14, cooldown=30)], drops=[('overtime', 0, 1, .15)], voice='metal', text='Puts the futures away after closing. It cannot tell a visitor from a future.')
mob('dust_cover', 'Dust Cover', body=[P('body', (0, 0, 0), [B((-5, 0, -4), (10, 22, 8), '#e9e6dd', 'cloth'), B((-6, 0, -5), (12, 6, 10), '#d9d5c8', 'cloth')], role='sway'), P('head', (0, 22, 0), [B((-4, 0, -4), (8, 8, 8), '#efece4', 'cloth'), B((-3, 3, -5), (2, 2, 1), INK), B((1, 3, -5), (2, 2, 1), INK)], role='head')],
    hits=4, speed=.9, move='float', traits=['ambush'], attacks=[atk('grab', windup=22, range=2.6, ticks=30, tell='BOO', color='#e9e6dd'), atk('melee', windup=16, cooldown=36)], drops=[('worldkeepers:paper', 0, 2, .4)], voice='', text='An exhibit that was never opened. Nobody knows what is under it. It does not know either.')

supervisor = person('#d8c0a8', '#5a5a62', '#22305a', '#1c2238', style='uniform', hair_style='short', age='old', extra=[P('dial', (0, 34, 0), [B((-7, 0, -5), (14, 14, 3), SHEET, 'paper', glow=True), B((-8, -1, -4), (16, 16, 2), BRASS, 'metal'), B((-1, 6, -6), (2, 6, 1), INK), B((0, 6, -6), (5, 2, 1), INK)], role='head')])
boss('supervisor', 'The Supervisor', tip='At QUARTER PAST, four lines light up one after the other, like the hands of a clock. Stand between two of them. At ON THE HOUR, run to a marked safe spot.', title='Every tenth round', body=supervisor, hits=150, hurts='heavy', size=1.9, arena=24, music='boss', voice='old', start='You are four minutes behind the round.', end='Very well. Carry on.', point=False,
     phases=[phase(1.0, [atk('custom', hook='night_shift:quarter', windup=26, cooldown=130, range=30, power=1.2, tell='QUARTER PAST', color='#ffd060'), atk('slam', windup=26, radius=6, rings=1, tell='STAMP!', color='#ffd060'), atk('melee', windup=16, arc=110), atk('shoot', windup=20, look='night_shift:punch_card', count=5, spread=40, speed=.9, tell='FORMS')]),
             phase(.6, [atk('lines', windup=26, count=4, length=22, width=2, tell='HALF PAST', color='#ffd060'), atk('summon', windup=20, cooldown=300, mob='tidy_up', count=3, tell='STAFF!')], say='Half past. And look at the state of it.'),
             phase(.3, [atk('custom', hook='night_shift:quarter', windup=22, cooldown=70, range=30, power=1.3, tell='QUARTER TO', color='#ff8a40'), atk('safe', windup=44, cooldown=260, gaps=3, radius=22, power=1.6, tell='ON THE HOUR', color='#ff8a40')], say='Quarter to! Nobody goes home at quarter to!')],
     drops=[('overtime', 6, 10, 1)], first=[('last_torch', 1)],
     encore=[atk('rain', windup=26, count=14, radius=12, look='museum:stopped_clock', power=1.1, tell='OVERTIME!', color='#ffd060')])

heap = [P('body', (0, 0, 0), [B((-16, 0, -14), (32, 14, 28), '#7a5a3c', 'wood'), B((-12, 14, -10), (24, 10, 20), '#b8683c', 'cloth'), B((-8, 24, -7), (16, 8, 14), '#5a6a8a', 'cloth'), B((-18, 2, -8), (4, 8, 10), '#c8a050', 'metal'), B((13, 6, -10), (6, 6, 12), '#8a3a4a', 'cloth')], role='body'),
        P('head', (0, 30, -4), [B((-8, 0, -8), (16, 12, 14), '#3a3038', 'cloth'), B((-6, 5, -9), (4, 4, 1), '#ffd060', glow=True), B((3, 4, -9), (3, 6, 1), '#ffd060', glow=True), B((-10, 12, -10), (20, 2, 18), '#2a2228', 'cloth'), B((-6, 14, -6), (12, 8, 10), '#2a2228', 'cloth')], role='head'),
        P('arm_l', (-16, 20, 0), [B((-6, -20, -4), (7, 22, 8), '#8a6a4a', 'wood'), B((-8, -26, -5), (10, 7, 10), '#c8443c', 'cloth')], role='arm'), P('arm_r', (16, 20, 0), [B((-1, -20, -4), (7, 22, 8), '#4a6a5a', 'cloth'), B((-2, -27, -5), (10, 8, 10), '#c9a04c', 'metal')], role='arm'),
        P('umbrella', (10, 30, 6), [B((-1, 0, -1), (2, 18, 2), INK), B((-8, 16, -8), (16, 3, 16), '#3a4a86', 'cloth'), B((-5, 19, -5), (10, 3, 10), '#3a4a86', 'cloth')], role='sway')]
boss('lost_property', 'Lost Property', tip='When umbrellas open, one always lands where you stand: keep moving and leave the marked circles. When it pulls you in, run away from it.', title='Nobody came back for it', body=heap, hits=165, hurts='heavy', size=2.0, arena=24, music='boss', voice='wood', start='(One hundred and twelve umbrellas open at once.)', end='(It has been claimed.)', point=False,
     phases=[phase(1.0, [atk('charge', windup=26, speed=1.1, length=18, tell='MIND OUT', color='#c9a04c'), atk('slam', windup=26, radius=7, rings=1, tell='WHUMP', color='#c9a04c'), atk('rain', windup=26, count=9, radius=11, look='last_migration:packing_crate', tell='FRAGILE', color='#c9a04c')]),
             phase(.65, [atk('pull', windup=26, radius=13, power=.6, tell='IS THIS YOURS?', color='#5a6a8a'), atk('shoot', windup=20, look='museum:brass', count=9, spread=90, speed=.8, tell='SMALL CHANGE')], say='(Something in the heap is ringing.)'),
             phase(.3, [atk('custom', hook='night_shift:umbrellas', windup=30, cooldown=110, range=30, power=1.1, tell='UMBRELLAS!', color='#3a4a86'), atk('summon', windup=20, cooldown=300, mob='dust_cover', count=3)], say='(The heap stands up.)')],
     drops=[('overtime', 8, 12, 1), ('night_locker_key', 1, 2, 1)], first=[('night_mop', 1)],
     encore=[atk('custom', hook='night_shift:umbrellas', windup=24, cooldown=80, range=30, power=1.3, tell='MORE UMBRELLAS!', color='#c8443c')])

page = [P('body', (0, 6, 0), [B((-14, 0, -1), (28, 40, 2), '#fdfcf8', 'plain', glow=True), B((-13, 1, -1.5), (26, 38, 3), '#f6f4ec', 'plain', glow=True)], role='sway'),
        P('corner', (14, 46, 0), [B((-7, -7, -3), (7, 7, 3), '#e2dece', 'paper')], role='ear'),
        P('eyes', (0, 32, -2), [B((-7, 0, -1), (4, 5, 1), INK), B((3, 0, -1), (4, 5, 1), INK)], role='extra:eyes'),
        P('mouth', (0, 24, -2), [B((-6, 0, -1), (12, 1, 1), INK), B((-6, 1, -1), (1, 2, 1), INK), B((5, 1, -1), (1, 2, 1), INK)], role='extra:mouth'),
        P('arm_l', (-14, 30, 0), [B((-3, -24, -1), (3, 26, 2), INK)], role='extra:arms'), P('arm_r', (14, 30, 0), [B((0, -24, -1), (3, 26, 2), INK)], role='extra:arms'),
        P('leg_l', (-6, 6, 0), [B((-1, -6, -1), (2, 6, 2), INK)], role='extra:arms'), P('leg_r', (6, 6, 0), [B((-1, -6, -1), (2, 6, 2), INK)], role='extra:arms'),
        P('crown', (0, 47, 0), [B((-8, 0, -2), (16, 2, 4), '#c8443c'), B((-8, 2, -2), (3, 5, 4), '#c8443c'), B((-2, 2, -2), (4, 7, 4), '#c8443c'), B((5, 2, -2), (3, 5, 4), '#c8443c')], role='extra:crown')]
boss('blank_page', 'The Blank Page', tip='FOLD HERE: stand between the lines. CRUMPLE: get away from it, then jump over the ring. NO: leave the pale circles, the floor there disappears.', title='The oldest Draft', body=page, hits=260, hurts='heavy', size=3.1, box=(4.4, 8.6), move='float', arena=26, music='boss_blank', voice='paper', start='(It turns over. There is nothing on the back either.)', end='(In the corner, very small, somebody has drawn a house.)', point=True,
     phases=[phase(1.0, [atk('custom', hook='night_shift:papercut', windup=24, cooldown=60, range=40, power=1.0, tell='FOLD HERE', color='#1d1b26'), atk('custom', hook='night_shift:crumple', windup=26, cooldown=110, range=40, power=1.1, tell='CRUMPLE', color='#8a8a92'), atk('slam', windup=26, radius=7, rings=2, tell='TURN OVER', color='#1d1b26'), atk('custom', hook='night_shift:erase', windup=30, cooldown=160, range=40, power=.9, tell='NO.', color='#c8c4b8')]),
             phase(.75, [atk('custom', hook='night_shift:quote', windup=10, cooldown=10, range=60, power=1.0, tell='"', color='#7a1f2b')], say='(Words appear, in handwriting you know. They are about you.)'),
             phase(.5, [atk('custom', hook='night_shift:erase', windup=26, cooldown=70, range=60, power=1.0, tell='NO. NO.', color='#c8c4b8'), atk('custom', hook='night_shift:sketch', windup=26, cooldown=120, range=60, power=1.1, tell='LIKE THIS', color='#4a4a52'), atk('custom', hook='night_shift:quote', windup=10, cooldown=40, range=60, power=1.0, tell='"', color='#7a1f2b')], say='(It crosses out the floor. Then the walls.)'),
             phase(.25, [atk('custom', hook='night_shift:sketch', windup=22, cooldown=60, range=60, power=1.1, tell='LIKE THIS', color='#4a4a52'), atk('custom', hook='night_shift:papercut', windup=22, cooldown=40, range=60, power=1.1, tell='FOLD FOLD FOLD', color='#1d1b26')], say='(Everything is rubbed out but you. There is ink on your boots, as long as you keep walking.)')],
     drops=[('overtime', 25, 40, 1), ('blank_corner', 1, 2, 1)], first=[('first_pencil', 1), ('blank_corner', 3)],
     encore=[atk('custom', hook='night_shift:crumple', windup=22, cooldown=50, range=60, power=1.3, tell='CRUMPLE CRUMPLE', color='#8a8a92')])

# --- feats and records ------------------------------------------------------------------------------------------------
record('deepest', 'Night Shift, deepest round', unit='rounds')
record('first_ten', 'Night Shift, first ten rounds', unit='seconds', low=True)
record('biggest_hit', 'Night Shift, hardest single hit', unit='damage')
feat('first_night', 'Somebody Has To', 'Finish five rounds in one shift', title='the Night Hand')
feat('round_ten', 'Double Figures', 'Finish ten rounds in one shift')
feat('round_twenty', 'Past Midnight', 'Finish twenty rounds in one shift', title='Who Stayed Up')
feat('round_thirty', 'Good Morning', 'Finish thirty rounds in one shift', title='the Dawn')
feat('no_scratch', 'Spotless', 'Finish a boss round without being hit')
feat('hoarder', 'Notes on the Fridge', 'Carry twenty notes in one shift')
feat('one_theme', 'Of One Mind', 'Carry ten levels of a single theme')
feat('stapled', 'Stapled Together', 'Find a note that is made of two others', secret=True)
feat('broke', 'Not a Coin', 'Lose everything to the machine', secret=True)
feat('giant', 'Mind Your Head', 'Grow to more than twice your size')
feat('mouse', 'The Size of a Mouse', 'Finish a round at less than half your size', secret=True)
feat('hundred_rounds', 'Regular Hours', 'Finish a hundred rounds altogether', title='of the Night Shift', count=100)
feat('blank_page', 'First Words', 'Beat the Blank Page, the oldest Draft', title='Who Drew First', secret=True)

from night_shift_builds import *  # noqa: E402
from night_shift_people import *  # noqa: E402
