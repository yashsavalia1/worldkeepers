"""The people of Rib Village. Their jobs, their words and their quests come from the plan (tools/bridge_quests.py)."""
from wk import *

npc('vetch', 'Vetch', 'the gardener', look=person('#d9a07a', '#9c4a2f', '#6e7f3a', '#4a3a2e', 'apron', 'straw', 'long'), voice=1.1, idle=['Barney at the barn beside the Village Gardens needs a strong hand.'])
npc('quince', 'Quin', 'the builder and smith', look=person('#e8bd98', '#8b6e4a', '#4b5358', '#3a3228', 'apron', 'goggles', 'beard'), voice=.75)
npc('barley', 'Barney', 'the farmer', look=person('#8a5a3c', '#2a1d18', '#b98a4b', '#4a3a2e', 'coat', 'straw', 'beard'), voice=.72)
npc('teasel', 'Teasel', 'the young cook', look=person('#b97a55', '#5a3320', '#b98a4b', '#4a3a2e', 'apron', 'bandana', 'long', 'child'), voice=1.35)
npc('tansy', 'Tansy', 'the glassmaker', look=person('#d9a07a', '#c98a3c', '#6b3f5a', '#3a3228', 'apron', 'goggles', 'bun'), voice=1.1)
