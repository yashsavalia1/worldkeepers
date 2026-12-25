"""Who lives on the Moon. Names, jobs, talk, quests and shops come from the plan (design/worlds/w08_borrowed_moon.py), here are only their figures. Where they stand: the npc: marks in the buildings."""
from wk import *

npc('pim', 'Pim', 'the moon child', look=person('#d8ac88', '#c65a2a', '#5e8c4a', '#5c6672', style='rags', hat='goggles', age='child'), voice=1.35, idle=['Old Ster at the beach of the Standing Sea is asking for you!'])
npc('corr', 'Corr', 'the smith', look=person('#b9805a', '#3a2418', '#a85c3a', '#33404f', style='apron', hair_style='beard', hat='goggles'), voice=.8, idle=['Ines at the front door of the Tall Office has work for you.'])
npc('ster', 'Ster', 'the old fisherman', look=person('#c08a66', '#d8d4cc', '#2f6c7d', '#26323f', style='coat', hair_style='beard', hat='cap', age='old'), voice=.7)
npc('joss', 'Joss', 'the farmer', look=person('#d9a07a', '#8a5a30', '#6b7a44', '#4a3a28', style='apron', hat='straw'), voice=.95)
npc('ines', 'Ines', 'the office worker', look=person('#e8c9a8', '#5a3524', '#3a4a66', '#1d2230', style='uniform', hair_style='bun'), voice=1.15)
