"""The weapon and armor set of this world. Names and recipes stand in the plan. Owner: sets."""
from workshop_builds import BRASS, DARK, IRON, LINE, PINE
from wk_sets import *  # noqa: F403

gearset('tack', ['#c5d0d9', PINE, LINE, BRASS], armor=[DARK, PINE, IRON], cut='medium')
