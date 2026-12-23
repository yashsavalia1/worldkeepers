"""Rare weather: what only falls, flies or grows while it lasts. What it does: src/main/java/dev/worldkeepers/events/Weather.java."""
import paint, wk
from wk import *

# the other seven icons are in events.py
paint.ITEMS['ninth_colour'] = [r for r in '............|......55....|.....5ff5...|.....5ff5...|......55....|......e.....|.....ee.....|....ee......|...ee.......|..ee........|..e.........|............'.split('|')]
wk.ITEMS.add('ninth_colour')

item('ninth_colour', 'Spoon of the Ninth Colour', 'ninth_colour', ['#c8a0f0', '#a8b0c0', '#ffffff'], 'Jot has been looking for this one. Shake it, and everything alive nearby gets an outline.', kind='curio', use='ninth_colour', stack=16)
item('warm_flake', 'Warm Flake', 'warm_flake', ['#ffe0b0', '#ffb04a', '#ffffff'], 'The furnace keepers collect them in jars. Crush one: the cold lets go, and fire keeps its hands to itself.', kind='curio', use='warm_flake', stack=16)
item('lost_ribbon', "Somebody's Ribbon", 'lost_ribbon', ['#c8403a', '#8a6238', '#f2e6c8'], 'Dropped on the road before your time. Tie it on and hurry, as somebody once did.', kind='curio', use='lost_ribbon', stack=16)
item('up_feather', 'Upward Feather', 'up_feather', ['#f4ecff', '#c8a0e8', '#ffffff'], 'Out of a royal pillow. Blow it off your hand and whatever means you harm gets drowsy.', kind='curio', use='up_feather', stack=16)
item('heel_flower', 'Heel Flower', 'heel_flower', ['#f0a0b8', '#6d9048', '#f4e8a0'], 'Grows where a giant stepped. It remembers where you fell last, and leans that way.', kind='curio', use='heel_flower', stack=16)
item('dry_raindrop', 'Dry Raindrop', 'dry_raindrop', ['#60b8f0', '#3a6a9a', '#e8f8ff'], 'The harbour folk of the Moon keep them in pockets. Break one to fall slowly and jump high.', kind='curio', use='dry_raindrop', stack=16)
item('quiet_glass', 'Quiet Glass', 'quiet_glass', ['#d8f0a0', '#7d8894', '#f4ffe0'], 'What polite lightning leaves. The testers snap one for luck before they try anything.', kind='curio', use='quiet_glass', stack=16)
item('evening_bloom', 'Evening Bloom', 'evening_bloom', ['#ff9a70', '#6d9048', '#ffe0a0'], 'The first thing in the False Heaven that ever closed for the night. It gives you a fresh start.', kind='curio', use='evening_bloom', stack=16)

feat('all_skies', 'Every Kind of Weather', 'Bring something home from all eight rare skies', title='the Weather-wise', count=8)
