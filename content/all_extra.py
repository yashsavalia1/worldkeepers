"""The words of all special weapons come from the plan, design/rare.py. The files <world>_extra.py only say how they look and how long the skill rests. Owner: extras."""
import sys
from pathlib import Path
from wk import relic
_design = str(Path(__file__).resolve().parent.parent / 'design')
sys.path.insert(0, _design)
try: import rare
finally: sys.path.remove(_design)
PLAN = {rare.full(w, x[0]): x for w, all_ in rare.RARE.items() for x in all_}


def extra(id, colors, cooldown, model, ns, **more):
    """ns: whose id it has, not always the world it belongs to."""
    _, name, does, *_ = PLAN[f'{ns}:{id}']
    relic(id, name, rare.OLD[f'{ns}:{id}'][1], colors, skill=name, text=does, cooldown=cooldown, model=model, **more)
