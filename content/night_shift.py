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
item('overtime', 'Overtime Slip', 'ticket', [SHEET, BRASS, '#7a1f2b'], 'Money of the Night Shift. The clerk at the counter in the staff room sells help and trinkets for it.')
item('punch_card', 'Punch Card', 'ticket', ['#d8c48a', '#3a4a86', INK], 'Right click to go to the Night Shift, once the Museum Guard is beaten. During a shift it lists your notes. Crouch and right click twice to go home.', kind='tool', use='night_shift:card', stack=1)
item('night_locker_key', 'Locker Key', 'key', [BRASS, BRASS2], 'Right click a locker in the staff room, past the counter, to open it and take what is inside.', kind='curio', use='night_shift:locker', stack=16)
item('blank_corner', 'Corner of a Blank Page', 'letter', [SHEET, '#d8d2c0'], 'From the Blank Page, the hardest boss of the Night Shift.', kind='curio', stack=16)
food('staff_biscuit', 'Staff Biscuit', 'bread', ['#d9a85a', '#a8763a'], hunger=7, sat=.9, effects=[('regeneration', 6, 0)], lore='Filling, and heals you a little.')
recipe('punch_card', 1, 'minecraft:paper*2', 'ink_sac*1', 'gold_nugget*1')
recipe('staff_biscuit', 4, 'wheat*3', 'sugar*1', 'egg*1')
accessory('watchmans_whistle', "Watchman's Whistle", 'whistle', [BRASS, BRASS2], effect='night_shift:whistle', text='When you fall below a third of your health, everything within eight blocks is blown back. Once a minute.')
accessory('spare_minute', 'A Spare Minute', 'bottle', ['#bfe0ff', BRASS], effect='night_shift:minute', text='Every tenth hit freezes the target for two seconds.')
accessory('night_owl_pin', 'Night Owl Pin', 'pin', ['#5a4a86', WARM], effect='vanilla:night_vision', text='You see in the dark.')
loot('locker', [('worldkeepers:paper', 2, 6, .5), ('overtime', 1, 3, .6), ('experience_bottle', 2, 6, .7), ('golden_apple', 1, 1, .25), ('staff_biscuit', 2, 4, .8), ('gold_ingot', 2, 6, .6), ('emerald', 1, 4, .5), ('diamond', 1, 2, .2), ('blank_corner', 1, 1, .05)])

import night_shift_extra  # noqa

# --- creatures --------------------------------------------------------------------------------------------------------
mob('tidy_up', 'Tidy-Up', body=[P('body', (0, 4, 0), [B((-5, 0, -5), (10, 9, 10), '#8a8f9e', 'metal'), B((-6, 9, -6), (12, 2, 12), '#5a6070', 'metal'), B((-4, 3, -6), (3, 3, 1), '#ffd060', glow=True), B((1, 3, -6), (3, 3, 1), '#ffd060', glow=True)], role='body'), P('brush', (0, 2, -5), [B((-7, -2, -3), (14, 4, 4), '#c8443c', 'fur')], parent=None, role='spin'), P('leg1', (-3, 4, 2), [B((-1, -4, -1), (2, 4, 2), INK)], role='leg'), P('leg2', (3, 4, 2), [B((-1, -4, -1), (2, 4, 2), INK)], role='leg')],
    hits=4, speed=1.15, traits=['pack'], attacks=[atk('charge', windup=18, speed=1.1, length=9, tell='SWEEP!', color='#ffd060'), atk('melee', windup=14, cooldown=30)], drops=[('overtime', 0, 1, .15)], voice='metal', text='A cleaning machine of the Night Shift. It sweeps you away.')
mob('dust_cover', 'Dust Cover', body=[P('body', (0, 0, 0), [B((-5, 0, -4), (10, 22, 8), '#e9e6dd', 'cloth'), B((-6, 0, -5), (12, 6, 10), '#d9d5c8', 'cloth')], role='sway'), P('head', (0, 22, 0), [B((-4, 0, -4), (8, 8, 8), '#efece4', 'cloth'), B((-3, 3, -5), (2, 2, 1), INK), B((1, 3, -5), (2, 2, 1), INK)], role='head')],
    hits=4, speed=.9, move='float', traits=['ambush'], attacks=[atk('grab', windup=22, range=2.6, ticks=30, tell='BOO', color='#e9e6dd'), atk('melee', windup=16, cooldown=36)], drops=[('worldkeepers:paper', 0, 2, .4)], voice='', text='A ghost under a sheet. It waits until you are close.')

supervisor = person('#d8c0a8', '#5a5a62', '#22305a', '#1c2238', style='uniform', hair_style='short', age='old', extra=[P('dial', (0, 34, 0), [B((-7, 0, -5), (14, 14, 3), SHEET, 'paper', glow=True), B((-8, -1, -4), (16, 16, 2), BRASS, 'metal'), B((-1, 6, -6), (2, 6, 1), INK), B((0, 6, -6), (5, 2, 1), INK)], role='head')])
boss('supervisor', 'The Supervisor', tip='At QUARTER PAST, four lines light up one after the other, like the hands of a clock. Stand between two of them. At ON THE HOUR, run to a marked safe spot.', title='Every tenth round', body=supervisor, hits=150, hurts='heavy', size=1.9, arena=24, music='boss', voice='old', start='You are four minutes behind the round.', end='Very well. Carry on.', point=False,
     phases=[phase(1.0, [atk('custom', hook='night_shift:quarter', windup=26, cooldown=130, range=30, power=1.2, tell='QUARTER PAST', color='#ffd060'), atk('slam', windup=26, radius=6, rings=1, tell='STAMP!', color='#ffd060'), atk('melee', windup=16, arc=110), atk('shoot', windup=20, look='night_shift:punch_card', count=5, spread=40, speed=.9, tell='FORMS')]),
             phase(.6, [atk('lines', windup=26, count=4, length=22, width=2, tell='HALF PAST', color='#ffd060'), atk('summon', windup=20, cooldown=300, mob='tidy_up', count=3, tell='STAFF!')], say='Half past. And look at the state of it.'),
             phase(.3, [atk('custom', hook='night_shift:quarter', windup=22, cooldown=70, range=30, power=1.3, tell='QUARTER TO', color='#ff8a40'), atk('safe', windup=44, cooldown=260, gaps=3, radius=22, power=1.6, tell='ON THE HOUR', color='#ff8a40')], say='Quarter to! Nobody goes home at quarter to!')],
     drops=[('overtime', 6, 10, 1)], first=[],
     encore=[atk('rain', windup=26, count=14, radius=12, look='museum:stopped_clock', power=1.1, tell='OVERTIME!', color='#ffd060')])

heap = [P('body', (0, 0, 0), [B((-16, 0, -14), (32, 14, 28), '#7a5a3c', 'wood'), B((-12, 14, -10), (24, 10, 20), '#b8683c', 'cloth'), B((-8, 24, -7), (16, 8, 14), '#5a6a8a', 'cloth'), B((-18, 2, -8), (4, 8, 10), '#c8a050', 'metal'), B((13, 6, -10), (6, 6, 12), '#8a3a4a', 'cloth')], role='body'),
        P('head', (0, 30, -4), [B((-8, 0, -8), (16, 12, 14), '#3a3038', 'cloth'), B((-6, 5, -9), (4, 4, 1), '#ffd060', glow=True), B((3, 4, -9), (3, 6, 1), '#ffd060', glow=True), B((-10, 12, -10), (20, 2, 18), '#2a2228', 'cloth'), B((-6, 14, -6), (12, 8, 10), '#2a2228', 'cloth')], role='head'),
        P('arm_l', (-16, 20, 0), [B((-6, -20, -4), (7, 22, 8), '#8a6a4a', 'wood'), B((-8, -26, -5), (10, 7, 10), '#c8443c', 'cloth')], role='arm'), P('arm_r', (16, 20, 0), [B((-1, -20, -4), (7, 22, 8), '#4a6a5a', 'cloth'), B((-2, -27, -5), (10, 8, 10), '#c9a04c', 'metal')], role='arm'),
        P('umbrella', (10, 30, 6), [B((-1, 0, -1), (2, 18, 2), INK), B((-8, 16, -8), (16, 3, 16), '#3a4a86', 'cloth'), B((-5, 19, -5), (10, 3, 10), '#3a4a86', 'cloth')], role='sway')]
boss('lost_property', 'Lost Property', tip='When umbrellas open, one always lands where you stand: keep moving and leave the marked circles. When it pulls you in, run away from it.', title='Nobody came back for it', body=heap, hits=165, hurts='heavy', size=2.0, arena=24, music='boss', voice='wood', start='(One hundred and twelve umbrellas open at once.)', end='(It has been claimed.)', point=False,
     phases=[phase(1.0, [atk('charge', windup=26, speed=1.1, length=18, tell='MIND OUT', color='#c9a04c'), atk('slam', windup=26, radius=7, rings=1, tell='WHUMP', color='#c9a04c'), atk('rain', windup=26, count=9, radius=11, look='last_migration:packing_crate', tell='FRAGILE', color='#c9a04c')]),
             phase(.65, [atk('pull', windup=26, radius=13, power=.6, tell='IS THIS YOURS?', color='#5a6a8a'), atk('shoot', windup=20, look='museum:brass', count=9, spread=90, speed=.8, tell='SMALL CHANGE')], say='(Something in the heap is ringing.)'),
             phase(.3, [atk('custom', hook='night_shift:umbrellas', windup=30, cooldown=110, range=30, power=1.1, tell='UMBRELLAS!', color='#3a4a86'), atk('summon', windup=20, cooldown=300, mob='dust_cover', count=3)], say='(The heap stands up.)')],
     drops=[('overtime', 8, 12, 1), ('night_locker_key', 1, 2, 1)], first=[],
     encore=[atk('custom', hook='night_shift:umbrellas', windup=24, cooldown=80, range=30, power=1.3, tell='MORE UMBRELLAS!', color='#c8443c')])

page = [P('body', (0, 6, 0), [B((-14, 0, -1), (28, 40, 2), '#fdfcf8', 'plain', glow=True), B((-13, 1, -1.5), (26, 38, 3), '#f6f4ec', 'plain', glow=True)], role='sway'),
        P('corner', (14, 46, 0), [B((-7, -7, -3), (7, 7, 3), '#e2dece', 'paper')], role='ear'),
        P('eyes', (0, 32, -2), [B((-7, 0, -1), (4, 5, 1), INK), B((3, 0, -1), (4, 5, 1), INK)], role='extra:eyes'),
        P('mouth', (0, 24, -2), [B((-6, 0, -1), (12, 1, 1), INK), B((-6, 1, -1), (1, 2, 1), INK), B((5, 1, -1), (1, 2, 1), INK)], role='extra:mouth'),
        P('arm_l', (-14, 30, 0), [B((-3, -24, -1), (3, 26, 2), INK)], role='extra:arms'), P('arm_r', (14, 30, 0), [B((0, -24, -1), (3, 26, 2), INK)], role='extra:arms'),
        P('leg_l', (-6, 6, 0), [B((-1, -6, -1), (2, 6, 2), INK)], role='extra:arms'), P('leg_r', (6, 6, 0), [B((-1, -6, -1), (2, 6, 2), INK)], role='extra:arms'),
        P('crown', (0, 47, 0), [B((-8, 0, -2), (16, 2, 4), '#c8443c'), B((-8, 2, -2), (3, 5, 4), '#c8443c'), B((-2, 2, -2), (4, 7, 4), '#c8443c'), B((5, 2, -2), (3, 5, 4), '#c8443c')], role='extra:crown')]
boss('blank_page', 'The Blank Page', tip='FOLD HERE: stand between the lines. CRUMPLE: get away from it, then jump over the ring. NO: leave the pale circles, the floor there disappears.', title='The last boss of the Night Shift', body=page, hits=260, hurts='heavy', size=3.1, box=(4.4, 8.6), move='float', arena=26, music='boss_blank', voice='paper', start='(It turns over. There is nothing on the back either.)', end='(In the corner, very small, somebody has drawn a house.)', point=True,
     phases=[phase(1.0, [atk('custom', hook='night_shift:papercut', windup=24, cooldown=60, range=40, power=1.0, tell='FOLD HERE', color='#1d1b26'), atk('custom', hook='night_shift:crumple', windup=26, cooldown=110, range=40, power=1.1, tell='CRUMPLE', color='#8a8a92'), atk('slam', windup=26, radius=7, rings=2, tell='TURN OVER', color='#1d1b26'), atk('custom', hook='night_shift:erase', windup=30, cooldown=160, range=40, power=.9, tell='NO.', color='#c8c4b8')]),
             phase(.75, [atk('custom', hook='night_shift:quote', windup=10, cooldown=10, range=60, power=1.0, tell='"', color='#7a1f2b')], say='(Words appear, in handwriting you know. They are about you.)'),
             phase(.5, [atk('custom', hook='night_shift:erase', windup=26, cooldown=70, range=60, power=1.0, tell='NO. NO.', color='#c8c4b8'), atk('custom', hook='night_shift:sketch', windup=26, cooldown=120, range=60, power=1.1, tell='LIKE THIS', color='#4a4a52'), atk('custom', hook='night_shift:quote', windup=10, cooldown=40, range=60, power=1.0, tell='"', color='#7a1f2b')], say='(It crosses out the floor. Then the walls.)'),
             phase(.25, [atk('custom', hook='night_shift:sketch', windup=22, cooldown=60, range=60, power=1.1, tell='LIKE THIS', color='#4a4a52'), atk('custom', hook='night_shift:papercut', windup=22, cooldown=40, range=60, power=1.1, tell='FOLD FOLD FOLD', color='#1d1b26')], say='(Everything is rubbed out but you. There is ink on your boots, as long as you keep walking.)')],
     drops=[('overtime', 25, 40, 1), ('blank_corner', 1, 2, 1)], first=[('blank_corner', 3)],
     encore=[atk('custom', hook='night_shift:crumple', windup=22, cooldown=50, range=60, power=1.3, tell='CRUMPLE CRUMPLE', color='#8a8a92')])


from night_shift_builds import *  # noqa: E402
from night_shift_people import *  # noqa: E402
