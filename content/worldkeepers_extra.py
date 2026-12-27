"""The special weapons with an id of worldkeepers. The world each belongs to stands in design/rare.py. Owner: extras."""
from wk import *  # noqa: F403
from all_extra import extra

IRON, HOT, ASH = '#4a4a55', '#ffb347', '#8a6a42'
extra('makers_mark', [IRON, HOT, ASH], 260, [
    B((-1, -9, -1), (2, 25, 2), ASH, 'wood'), B((-1.5, -10, -1.5), (3, 2, 3), IRON, 'metal'), B((-1.4, -5, -1.4), (3, 6, 3), '#7a3a2c', 'cloth'), B((-1.5, 14, -1.5), (3, 3, 3), IRON, 'metal'),
    B((-4, 16, -3), (8, 2.4, 6), IRON, 'metal'), B((-4, 31.6, -3), (8, 2.4, 6), IRON, 'metal'), B((-9, 21, -3), (2.4, 8, 6), IRON, 'metal'), B((6.6, 21, -3), (2.4, 8, 6), IRON, 'metal'),
    *[B((x - 3.2, y - 1.2, -2.9), (6.4, 2.4, 5.8), IRON, 'metal', turn=('z', t)) for x, y, t in ((-5.9, 19.1, -45), (5.9, 19.1, 45), (-5.9, 30.9, 45), (5.9, 30.9, -45))],
    B((-7, 18, -1), (14, 14, 2), '#33333c', 'metal'),
    B((-4.6, 20, -3.4), (2, 10, 6.8), HOT, 'glow', True), B((2.6, 20, -3.4), (2, 10, 6.8), HOT, 'glow', True), B((-3.4, 25.4, -3.2), (4.4, 2, 6.4), HOT, 'glow', True, turn=('z', -45)), B((-1, 25.4, -3.1), (4.4, 2, 6.2), HOT, 'glow', True, turn=('z', 45))], 'worldkeepers')
