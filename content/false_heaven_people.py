"""The people of the Sky City. Their jobs, their words and their quests come from the plan (tools/bridge_quests.py). Where they stand: the npc: marks in false_heaven_builds.py."""
from wk import *

WHITE, LILAC, DARK, GOLD = '#fbf7f0', '#a79bb5', '#4a4658', '#e7b84a'

npc('patience', 'Patience', 'the gardener', look=person('#c98f6a', '#8a8494', '#7fae78', '#5a4a3a', 'apron', hat='straw', hair_style='bun', age='old'), voice=1.05)
npc('clement', 'Clement', 'the smith', look=person('#d8b094', '#c8c2ba', '#9a8a74', '#5a5048', 'apron', hat='cap', hair_style='beard', age='old'), voice=.75)
npc('remember', 'Tuck', 'the baker', look=person('#8a5a40', '#e9e6e2', '#f3e6d0', DARK, 'apron', hat=('cap', '#ffffff')), voice=.9, idle=['Loft at The Wishing Fountain needs help with his fishing rod.'])
npc('comfort', 'Comfort', "the Bell Keeper's wife", look=person('#d9ab8c', '#8a6a4e', '#e8c25a', '#c9d6e6', 'dress', hair_style='long'), voice=1.0)
npc('verity', 'Verity', 'the trainer', look=person('#b97d58', '#e9e6e2', WHITE, DARK, 'uniform', hair_style='bun', extra=[P('whistle', (0, 21, -4), [B((-1, 0, -2), (2, 2, 3), GOLD, 'metal')], parent='head')]), voice=1.1)
npc('increase', 'Loft', 'the boy with the broken rod', look=person('#e0b090', '#a9703a', '#8fb8d2', '#6d5a48', 'coat', age='child', extra=[P('rod', (8, 12, -4), [B((-.6, -4, -.6), (1.2, 16, 1.2), '#8a6544', 'wood'), B((-.4, 11, -5), (.8, .8, 6), '#8a6544', 'wood')], role='arm')]), voice=1.6)
