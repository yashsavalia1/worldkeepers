"""The weapon and armor set of this world. Names and recipes stand in the plan. Owner: sets."""
from wk_sets import *  # noqa: F403

BONE, MOSS, OCHRE, RUST = '#e6dcc3', '#6e7f3a', '#b98a4b', '#9c4a2f'

gearset('bone', [BONE, OCHRE, RUST], armor=[BONE, '#6b5846', MOSS], cut='heavy')
