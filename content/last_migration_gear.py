"""The weapon and armor set of this world. Names and recipes stand in the plan. Owner: sets."""
from wk_sets import *  # noqa: F403

OCHRE, RED, LAMP, BONE = '#b98b4e', '#a8442f', '#f2c14e', '#ede6d3'

gearset('felt', [RED, OCHRE, BONE], armor=[RED, '#8f8c84', LAMP], cut='light')
