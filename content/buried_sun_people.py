"""Who lives in the Buried Sun. Names, jobs, talk, quests and shops come from the plan (design/worlds/w04_buried_sun.py), here are only their figures. Where they stand: the npc: marks in the buildings."""
from wk import *

npc('oda', 'Oda', 'The furnace keeper', look=person('#c98f6a', '#5a3524', '#a8472e', '#4a3a36', style='apron', hair_style='bun', hat=('bandana', '#d8b45a')), voice=.95)
npc('ruth', 'Ruth', 'The smith', look=person('#6a4430', '#1e1a1d', '#8a4a30', '#2e2a30', style='apron', hair_style='short', hat=('goggles', '#f2a03a')), voice=.72, idle=['Old Hob at the entrance of the Royal Mines needs help.'])
npc('marn', 'Marn', 'The cook', look=person('#b87a58', '#3a2a20', '#6a7a4a', '#4a3a30', style='apron', hair_style='beard'), voice=.7)
npc('tam', 'Tam', 'The librarian', look=person('#e0b898', '#8a8078', '#6a5a40', '#3a3430', style='coat', hair_style='bald', hat=('goggles', '#c9ced6')), voice=.9)
npc('wim', 'Wim', 'The oldest man in the city', look=person('#e8c0a0', '#e8e4dc', '#8a9a5a', '#5a5040', style='coat', hat=('straw', '#e8cf8a'), hair_style='beard', age='old'), voice=.75)
npc('lodd', 'Hob', 'The old miner', look=person('#a87050', '#5a4030', '#8a7a50', '#4a4a40', style='uniform', hat=('helmet', '#c89a4a'), hair_style='beard'), voice=.65)
