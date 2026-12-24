"""The weapon and armor set of this world. Names and recipes stand in the plan. Owner: sets."""
from wk_sets import *  # noqa: F403

GREEN, GILT, WINE = '#2f5a46', '#b79a5b', '#6b2a3a'

gearset('state', [GILT, GREEN, WINE], armor=[WINE, GILT, GREEN], cut='heavy')
