"""The special weapons with an id of the events. The world each belongs to stands in design/rare.py. Owner: extras."""
from wk import *  # noqa: F403
from all_extra import extra

RED, CREAM, GOLD, WOOD, SACK, IRON = '#c8403a', '#f2e6c8', '#e8b84a', '#8a6238', '#c9a878', '#7d8894'
extra('tenth_sack', [SACK, WOOD, '#8a4a8a'], 200, [B((-1, -9, -1), (2, 19, 2), WOOD, 'wood'), B((-1.6, -4, -1.6), (3.2, 6, 3.2), RED, 'cloth'), B((-.5, 10, -.5), (1, 6, 1), '#d8c08a', 'cloth'), B((-2, 15, -2), (4, 3, 4), SACK, 'cloth'), B((-5, 17, -5), (10, 11, 10), SACK, 'cloth'), B((-6, 19, -4), (12, 7, 8), '#bd9a68', 'cloth'), B((-2, 20, -5.6), (5, 5, 1), RED, 'cloth'), B((-3, 27, -3), (4, 3, 4), '#e8e0e8', 'plain'), B((1, 27, 0), (3, 3, 3), '#c890c0', 'plain'), B((-2, 30, -2), (2, 3, 2), '#6d9048', 'fur')], 'events')
extra('the_last_peg', [GOLD, WOOD, RED], 200, [B((-1, -10, -1), (2, 30, 2), WOOD, 'wood'), B((-1.5, -10, -1.5), (3, 3, 3), GOLD, 'metal'), B((-1.4, -4, -1.4), (2.8, 6, 2.8), RED, 'cloth'), B((-4, 18, -4), (8, 10, 8), '#a87a48', 'wood'), B((-4.5, 19, -4.5), (9, 2, 9), IRON, 'metal'), B((-4.5, 25, -4.5), (9, 2, 9), IRON, 'metal'), B((-2.5, 28, -2.5), (5, 3, 5), GOLD, 'metal'), B((4, 14, -.5), (1, 8, 1), RED, 'cloth'), B((-5, 12, -.5), (1, 9, 1), CREAM, 'cloth')], 'events')
