"""The weapon and armor set of this world. Names and recipes stand in the plan. Owner: sets."""
from wk_sets import *  # noqa: F403

BRASS, ROPE, GREEN, LABEL = '#b08d4c', '#7a1f2b', '#3e5a4c', '#f4f1e8'

gearset('clock', [BRASS, LABEL, GREEN, '#f6dfa0'], armor=[GREEN, BRASS, ROPE], cut='medium')
