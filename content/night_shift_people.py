"""The three people in the staff room."""
from wk import *

bye = opt('Good night.')
UNLOCKS = [('flask', 'Start every shift with 2 extra hearts.', 12, 'The Flask'), ('float', 'Start every shift with 40 tips.', 15, 'The Float'), ('pocket_note', 'Start every shift with one note already picked.', 25, 'The Pocket Note'),
           ('eraser', 'An eraser. Two free rewrites per shift.', 20, 'The Eraser'), ('second_wind', 'Once per shift, you get back up when you fall.', 45, 'The Letter'), ('fourth_note', 'Choose from 4 notes instead of 3.', 60, 'Longer Arms'), ('late_start', 'Sneak and right-click the clock with an empty hand to start at round 6 with 5 notes.', 40, 'The Late Start'), ('red_pen', 'A red pen. Notes come underlined more often.', 50, 'The Red Pen')]
SPARKS = [('trail_ink', 'Ink on your boots', 10), ('trail_stars', 'Stars that follow you', 18), ('trail_pages', 'Loose pages', 18), ('trail_gold', 'Gold dust', 30)]

npc('hobb', 'The Watchman', 'who sends you off', look=person('#8a5a40', '#d8d4cc', '#2c3050', '#1c2238', style='uniform', hat='cap', hair_style='beard', age='old'), voice=.8, idle=['The small clock behind me starts the shift.', 'Every fifth hall is a boss.', 'You lose nothing down here if you fall.'],
    talk=[
        node(text=['This is the Night Shift: endless halls of mobs.', 'Everyone stands near the small clock behind me, then one of you right-clicks it.'], ask=[opt('How does it work?', goto='how'), opt('What is on tonight?', do=['signal:night_shift:ask_tonight'], goto='tonight'), opt('What is that empty frame?', goto='frame'), bye]),
        node('how', text=["Beat everything in the hall, then pick a door. Signs say what's behind them.", 'After each hall, right-click a stand for a note. It boosts you this shift.'], ask=[opt('And if I fall?', goto='fall'), opt('When does it end?', goto='end')]),
        node('fall', text=['Then the shift is over. You wake up here with all your things.', "You keep your overtime slips too. Spend them at the clerk's counter."], ask=[opt('When does it end?', goto='end'), bye]),
        node('end', text=['When you fall, or when you stop. Every 5th hall is a boss.', 'To stop, sneak and use your punch card twice. You keep what you earned.'], ask=[bye]),
        node('tonight', text=["It's on the board on the left. It changes every night."], ask=[bye]),
        node('frame', text=['The Blank Page is in there, the hardest boss of the Night Shift.', 'Beat the final boss of every world to open the frame.'], ask=[bye])])

npc('tidy', 'The Lost Property Clerk', 'who takes your overtime slips', look=person('#e2bd9a', '#7a5a8a', '#7a1f2b', '#3a3040', style='apron', hair_style='bun', age='adult'), voice=1.1, idle=['Overtime slips, please.', 'You get slips in the Night Shift, more for every hall.', 'The lockers are past my counter.'],
    shop=[('overtime*6', 'night_locker_key*1'), ('overtime*4', 'staff_biscuit*6'), ('overtime*25', 'watchmans_whistle*1'), ('overtime*25', 'spare_minute*1'), ('overtime*15', 'night_owl_pin*1')],
    talk=[
        node(text=['I sell things for overtime slips.', 'Some you carry with you. Others help in every shift.'], ask=[opt('Show me your things.', do=['shop']), opt('What helps me in every shift?', goto='perks'), opt('Something for my boots?', goto='sparks'), bye]),
        node('perks', text=['Buy these once and they help in every shift.'], ask=[*[opt(f'{name} ({n} slips)', goto=f'perk_{id}', when={f'flag:night_{id}': False}) for id, _, n, name in UNLOCKS[:3]], opt('What else?', goto='perks2')]),
        node('perks2', text=['There\'s more.'], ask=[*[opt(f'{name} ({n} slips)', goto=f'perk_{id}', when={f'flag:night_{id}': False}) for id, _, n, name in UNLOCKS[3:6]], opt('What else?', goto='perks3')]),
        node('perks3', text=['And these are the best.'], ask=[*[opt(f'{name} ({n} slips)', goto=f'perk_{id}', when={f'flag:night_{id}': False}) for id, _, n, name in UNLOCKS[6:]], opt('Back to the start.', goto='perks')]),
        *[node(f'perk_{id}', text=[what, f'It costs {n} slips.'], ask=[opt('Here you are.', do=[f'take:overtime*{n}', f'flag:night_{id}', 'sound:sfx.coin', 'popup:' + name.upper()], goto='sold', when={'item:overtime': n}), opt('Not today.', goto='perks')]) for id, what, n, name in UNLOCKS],
        node('sold', text=['Thank you. It\'s yours.'], ask=[opt('What else is there?', goto='perks'), bye]),
        node('sparks', text=['These leave a trail when you walk. Just for looks.', 'You can change it whenever you like.'], ask=[*[opt(f'{name} ({n} slips)', do=[f'take:overtime*{n}', f'flag:night_{id}', 'signal:night_shift:' + id], goto='sold', when={'item:overtime': n, f'flag:night_{id}': False}) for id, name, n in SPARKS], *[opt(f'Wear: {name}', do=['signal:night_shift:' + id], goto='sold', when={f'flag:night_{id}': True}) for id, name, n in SPARKS]])])

npc('winsome', 'The Relief', 'who takes a break', look=person('#b8805a', '#3a2a20', '#c8a03c', '#4a5a6a', style='coat', hair_style='long'), voice=1.25, idle=['Five more minutes.', 'I got to round nineteen once.', 'Sit down for a moment.'],
    talk=[
        node(text=["I'm on a break. Want some advice?"], ask=[opt('Yes, please.', goto='advice'), opt('What is the worst hall?', goto='worst'), bye]),
        node('advice', text=['Take notes of the same kind. All storm, all gold or all giant.', "If two kinds fit, you may find a note that's both."], ask=[bye]),
        node('worst', text=['The Giant\'s Table. Forks and knives fall from above.', 'And Platform Nought. Leave the tracks when you hear the whistle.'], ask=[bye])])
