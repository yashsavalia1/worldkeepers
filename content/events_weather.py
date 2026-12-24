"""Rare weather: what only falls, flies or grows while it lasts. What it does: src/main/java/dev/worldkeepers/events/Weather.java."""
import paint, wk
from wk import *

# the other seven icons are in events.py
paint.ITEMS['ninth_colour'] = [r for r in '............|......55....|.....5ff5...|.....5ff5...|......55....|......e.....|.....ee.....|....ee......|...ee.......|..ee........|..e.........|............'.split('|')]
wk.ITEMS.add('ninth_colour')

item('ninth_colour', 'Rainbow Paint', 'ninth_colour', ['#c8a0f0', '#a8b0c0', '#ffffff'], 'From the Big Rainbow. Use it: for 30 seconds you see everything alive within 32 blocks.', kind='curio', use='ninth_colour', stack=16)
item('warm_flake', 'Warm Flake', 'warm_flake', ['#ffe0b0', '#ffb04a', '#ffffff'], 'From the Warm Snow. Use it: fire does not hurt you for three minutes.', kind='curio', use='warm_flake', stack=16)
item('lost_ribbon', 'Lost Ribbon', 'lost_ribbon', ['#c8403a', '#8a6238', '#f2e6c8'], 'From the Strong Wind. Use it: you run faster for three minutes.', kind='curio', use='lost_ribbon', stack=16)
item('up_feather', 'Flying Feather', 'up_feather', ['#f4ecff', '#c8a0e8', '#ffffff'], 'From the Flying Feathers. Use it: enemies near you are slow and weak for ten seconds.', kind='curio', use='up_feather', stack=16)
item('heel_flower', 'Footprint Flower', 'heel_flower', ['#f0a0b8', '#6d9048', '#f4e8a0'], 'From the Giant Footsteps. Use it: it tells you where you last died.', kind='curio', use='heel_flower', stack=16)
item('dry_raindrop', 'Dry Raindrop', 'dry_raindrop', ['#60b8f0', '#3a6a9a', '#e8f8ff'], 'From the Upside-Down Rain. Use it: for 90 seconds you jump high and fall slowly.', kind='curio', use='dry_raindrop', stack=16)
item('quiet_glass', 'Lightning Glass', 'quiet_glass', ['#d8f0a0', '#7d8894', '#f4ffe0'], 'From the Silent Lightning. Use it: more luck for ten minutes.', kind='curio', use='quiet_glass', stack=16)
item('evening_bloom', 'Evening Flower', 'evening_bloom', ['#ff9a70', '#6d9048', '#ffe0a0'], 'From the Long Evening. Use it: it heals you.', kind='curio', use='evening_bloom', stack=16)

