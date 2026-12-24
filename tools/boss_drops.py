"""boss_drops.py   what the bosses of the plan drop, for the loot tables that EMI shows. The game works it out itself in boss/Bosses.java, BossTests compares the two."""
import json, re
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent


def drops(plan):
    """plan: what stands in plan.json. {creature: [[item, how many], ...]}, the extra weapon of the first win at the end."""
    src = (ROOT / 'src/main/java/dev/worldkeepers/boss/Bosses.java').read_text(); pile = int(re.search(r'PILE = (\d+)', src)[1]); out = {}
    for line in re.search(r'WHO = """\n(.*?)"""', src, re.S)[1].splitlines():
        if not line.strip(): continue
        place, *mobs = line.split(); ns, here = place.split('/'); all_ = {}
        for r in plan['worlds'][ns]['raws']:
            if r['where'] != here: continue
            n = pile if r['kind'] == 'loot' else int((re.search(r'\d+', r['how']) or [1])[0]) if r['kind'] in ('miniboss', 'boss') else 0
            if n: all_[r['id']] = all_.get(r['id'], 0) + n
        for i, n in (plan['spoils'][ns].get(here) or [{}, {}])[1].items(): all_[i] = all_.get(i, 0) + n
        extra = [[x['id'], 1] for x in plan['rare'][ns] if x['way'] == 'boss' and x['where'] == here]
        for m in mobs: out[f'{ns}:{m}'] = [[i, n] for i, n in all_.items()] + extra
    return out


if __name__ == '__main__':
    d = drops(json.loads((ROOT / 'src/main/generated/wk/plan.json').read_text())); assert d['firstmark:lost_mile'][:2] == [['firstmark:waystone_chip', 4], ['firstmark:giant_stone', 12]] and len(d) == 48, d
    print(len(d), 'bosses'); [print(k, v) for k, v in d.items()]
