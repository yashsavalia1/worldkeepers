"""Who lives in the Walking Town. Names, jobs, talk, quests and shops come from the plan (design/worlds/w05_last_migration.py), here are only their figures. Where they stand: the npc: marks in last_migration_builds.py."""
from wk import *
from last_migration import stilt, barrow, roomer, RED, OCHRE, SLATE, LAMP, BONE, WOOD

npc('rolf', 'Rolf', 'The scout', look=stilt(skin='#c99a70', top='#6f8350', hat=RED, scarf=BONE), voice=1.15)
npc('gerda', 'Gerda', 'Who leads the town', look=stilt(top=RED, hat='#3a3a44', scarf=LAMP), voice=.85)
npc('ottoline', 'Lina', 'The smith and cart builder', look=barrow(top=OCHRE, extra=[P('tool', (10, 6, -4), [B((-.8, -5, -.8), (1.6, 10, 1.6), WOOD, 'wood'), B((-2.5, 4, -1.5), (5, 3.4, 3), '#6a6f78', 'metal')], parent='arm_l')]), voice=.9)
npc('dob', 'Dob', 'The cook', look=roomer(shirt=BONE, roof=RED, rooms=2, smoke=True, apron='#e6dcc4'), voice=1.0, idle=['Perrin at The Lost Luggage Yard has trouble with the suitcases.'])
npc('wen', 'Wen', 'An old driver without a house', look=stilt(skin='#b08a68', top=SLATE, hat='#50738a', scarf=RED, old=True), voice=.8)
npc('perrin', 'Perrin', 'Keeps the lost luggage', look=roomer(skin='#b59a84', shirt='#50738a', roof=OCHRE, rooms=3), voice=.65)
