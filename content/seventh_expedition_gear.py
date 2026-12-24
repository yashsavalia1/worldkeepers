"""The weapon and armor set of this world. Names and recipes stand in the plan. Owner: sets."""
from wk_sets import *  # noqa: F403

BRICK, POWDER, SOOT, ORANGE = '#a33b2e', '#8fb1c9', '#2b2a2d', '#e8762c'

gearset('plate', ['#c3c8cc', ORANGE, SOOT], armor=[BRICK, ORANGE, POWDER, SOOT], cut='heavy')
