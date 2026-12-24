"""The weapon and armor set of this world. Names and recipes stand in the plan. Owner: sets."""
from wk_sets import *  # noqa: F403

MAR, SKYB, LIL, GOLD = '#f3ecdd', '#bfd7e6', '#a79bb5', '#e7b84a'

gearset('seraph', [MAR, GOLD, SKYB], armor=['#fbf7f0', LIL, GOLD], cut='light')
