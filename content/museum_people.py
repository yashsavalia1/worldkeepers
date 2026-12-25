"""Who works in the Clock Museum. Names, jobs, talk, quests and shops come from the plan (design/worlds/w02_museum.py), here are only their figures. Where they stand: the npc: marks in museum_builds.py."""
from wk import *

npc('winnie', 'Winnie', 'The tea lady', look=person('#c78a64', '#b5653a', '#b79ac8', '#5f7d55', style='apron', hair_style='bun', hat=('straw', '#d9b963')), voice=1.25, idle=['Lew at The Stranded Ferry is asking for you, dear.'])
npc('dora', 'Dora', 'The cleaner', look=person('#8f5a3a', '#1f1612', '#5a7a6a', '#3a3a40', style='apron', hair_style='bun', hat=('bandana', '#d9b25a')), voice=1.2, idle=['Rob at the gate of the Storage Yards could use your help.'])
npc('otto', 'Otto', 'The clockmaker', look=person('#e2bd9a', '#d8d4cc', '#4a3f5a', '#2b2a2e', style='coat', hair_style='beard', hat=('tall', '#2b2a2e'), age='old', face='old'), voice=.8)
npc('rob', 'Rob', 'The storeman', look=person('#8a5a3c', '#e4ded2', '#4a5a6a', '#2c3440', style='uniform', hair_style='beard', hat=('cap', '#2c3440')), voice=.7)
npc('lew', 'Lew', 'The ferryman', look=person('#b97a52', '#4a3020', '#5d7a86', '#3a3a30', style='rags', hair_style='beard', hat=('cap', '#3d4d57')), voice=.85)
