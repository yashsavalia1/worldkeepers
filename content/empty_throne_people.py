"""The people at the Palace Gate. Their jobs, their words and their quests come from the plan (tools/bridge_quests.py)."""
from wk import *

npc('bess', 'Bess', 'the cook', look=person('#c99a78', '#5a3a28', '#c9944f', '#4a3a2a', style='apron', hair_style='bun'), voice=1.0, idle=['Nora on the big stairs behind the Palace Gate is asking for you.'])
npc('nora', 'Nora', 'the old fighter', look=person('#d2ab8e', '#6a4a30', '#e8e4d8', '#54709a', style='apron', hair_style='long'), voice=.95)
npc('basil', 'Basil', 'the gardener', look=person('#d8b095', '#5a4a3a', '#3f8a5f', '#6a5a4a', style='apron', hat='#7a6a4a'), voice=.95)
npc('phyllis', 'Phyllis', 'the lamp keeper', look=person('#c9a78a', '#c9b48a', '#2a3a5f', '#1f2a44', style='coat', hair_style='bun', hat=('goggles', '#c79a4a')), voice=1.05)
npc('guest_tolly', 'Tolly', 'the mapmaker', look=person('#e0b090', '#c8c4bc', '#5a6a58', '#4a4038', style='apron', hair_style='bun', age='old'), voice=1.0, idle=['Phyllis is under the ten big lamps in The Throne Hall. She could use your help.'])
npc('marta', 'Marta', 'the smith', look=person('#c89070', '#8a8078', '#6a3a2c', '#3a3430', style='apron', hair_style='short', hat='bandana'), voice=.8, idle=['Basil in the Palace Garden needs help. Look for the green paint.'])
