"""Who lives in the White Flag Camp. Names, jobs, talk, quests and shops come from the plan (design/worlds/w09_seventh_expedition.py), here are only their figures. Where they stand: the npc: marks in seventh_expedition_builds.py, Nibbs in seventh_expedition_rooms.py."""
from wk import *
from seventh_expedition import hat, uniform, SOOT, ORANGE, WHITE, BRASS

npc('tib', 'Tib', 'The camp keeper', look=person('#c98e6b', '#7a4a2a', '#8a6a4a', '#5a5a60', style='apron', hair_style='bun', extra=[P('flag', (6, 13, -2), [B((-.5, -12, -.5), (1, 26, 1), '#6e4f33', 'wood'), B((.5, 6, -.5), (9, 7, 1), WHITE, 'cloth')], parent='arm_l'), P('patches', (0, 14, 0), [B((-4, 0, -4), (3, 3, 1), ORANGE, 'cloth'), B((1, 3, -4), (3, 3, 1), '#8fb1c9', 'cloth')], parent='body')]), voice=1.1, idle=['Nibbs at the gate of the Training Fort is asking for you.'])
npc('bess', 'Greta', 'The smith', look=person('#9a6a4c', '#3a2a20', '#7a4a26', SOOT, style='apron', hair_style='long', extra=hat(4)), voice=1.2)
npc('olga', 'Olga', 'The cook', look=person('#d9a07c', '#c9a05a', '#7b7f80', '#63676a', style='apron', hair_style='bun', extra=hat(5)), voice=1.0)
npc('pike', 'Pike', 'The drummer boy', look=person('#c98e6b', '#5a3a20', '#a33b2e', '#f1ece0', style='uniform', age='child', extra=[*hat(3, 22), P('drum', (0, 7, -3), [B((-4, -2, -6), (8, 6, 6), '#a33b2e', 'cloth'), B((-4, 4, -6), (8, 1, 6), WHITE)], parent='body')]), voice=1.45)
npc('sandy', 'Sandy', 'The scout', look=uniform(6, hair='#d98a3a', hair_style='beard', arms=False), voice=.95)
npc('nibbs', 'Nibbs', 'The drill sergeant', look=uniform(3, skin='#7a5038', hair_style='short', arms=False), voice=.9)
