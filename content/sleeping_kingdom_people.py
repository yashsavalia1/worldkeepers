"""The people of the Dream Kingdom. Their jobs, their words and their quests come from the plan (tools/bridge_quests.py)."""
from wk import *

npc('mabel', 'Mabel', 'the night guard', look=person('#d9a988', '#8b7a6a', '#e4dfd2', '#56719f', style='apron', hat=('cap', '#f4f0e6'), hair_style='bun'), voice=.95, idle=['Augusta in the Lavender Fields could use your help.'])
npc('barnaby', 'Barnaby', 'the weaver', look=person('#c98a66', '#cfc8bd', '#7a6a8a', '#4a4550', style='coat', age='old', hair_style='beard'), voice=.8)
npc('tibby', 'Tibby', 'the youngest guard', look=person('#e6bd9f', '#b5653a', '#8db56a', '#4a4550', style='uniform', hair_style='short'), voice=1.25, idle=['Percy is at the pond beside the Weaving Mill. He was asking for you!'])
npc('augusta', 'Augusta', 'the lavender farmer', look=person('#e0b394', '#cfc8bd', '#b7a3cf', '#6b5a7c', style='apron', hat='straw', hair_style='bun', age='adult'), voice=1.05)
npc('percy', 'Percy', 'the boy with the fishing rod', look=person('#e6bd9f', '#c99a4e', '#56719f', '#efe9da', style='coat', hat='cap', age='child'), voice=1.6)
