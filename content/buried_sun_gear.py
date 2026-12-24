"""The weapon and armor set of this world. Names and recipes stand in the plan. Owner: sets."""
from wk_sets import *  # noqa: F403

EMBER, DAY, BRASS = '#f26a1b', '#ffc24a', '#c89a4a'

gearset('ember', [EMBER, DAY, '#4b3a3a'], armor=['#8a5a40', BRASS, '#3a3033'], cut='heavy')
