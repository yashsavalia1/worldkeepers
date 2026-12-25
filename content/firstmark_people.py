"""The people of the Overworld. Their jobs, their words and their quests come from the plan (tools/bridge_quests.py)."""
from wk import *

npc('bram', 'Bram', 'the innkeeper', look=person('#d8a888', '#6a4a38', '#efe6d0', '#4a4038', style='apron', hair_style='beard'), voice=.85)
npc('marta', 'Marta', 'the smith', look=person('#c89070', '#8a8078', '#6a3a2c', '#3a3430', style='apron', hair_style='short', hat='bandana'), voice=.8)
npc('tolly', 'Tolly', 'the mapmaker', look=person('#e0b090', '#c8c4bc', '#5a6a58', '#4a4038', style='apron', hair_style='bun', age='old'), voice=1.0)
npc('joan', 'Joan', 'the town guard', look=person('#b87a58', '#3a2a22', '#4a5a6a', '#38404a', style='armour', hat='helmet'), voice=.9, idle=['Hettie at The Old Farm has trouble with loud black birds. Go and see her.'])
npc('hettie', 'Hettie', 'the farmer', look=person('#d09a78', '#a8a098', '#7c6a3e', '#4a4030', style='dress', hat='straw', age='old'), voice=.95)
