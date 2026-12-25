"""plan_export.py   the design (design/*.py) as src/main/generated/wk/plan.json. Java reads it through core/Design.java. Nothing is typed twice: who needs a number of the plan reads it from here."""
import collections, json, math, sys
from pathlib import Path
D = Path(__file__).resolve().parent.parent / 'design'


def plain(v):
    if isinstance(v, dict): return {str(k): plain(x) for k, x in v.items()}
    if isinstance(v, (list, tuple)): return [plain(x) for x in v]
    if isinstance(v, (set, frozenset)): return sorted(map(str, v))
    return v if isinstance(v, (str, int, float, bool)) or v is None else str(v)


def gacha(run, w):
    import check, coins, plan
    kinds = {x['id']: x['kind'] for x in plan.WORLDS[w]['raws']}
    return dict(banners=coins.banners(run, check.EXPORT, w, check.name), metal=f'{w}:{list(check.EXPORT[w])[0]}', stack=coins.stack(run, check.EXPORT, w),
                kits=[u['id'] for u in plan.WORLDS[w]['upgrades'] if u['track'] == 'tools' and u['step'] < 3], ups=[u['id'] for u in plan.WORLDS[w]['upgrades'] if u['track'] != 'tools' and u['step'] < 5],
                need={u['id']: [i for i in run.tree(u['id'], w)[2] if kinds.get(i) in coins.PRIZE] for u in plan.WORLDS[w]['upgrades']})


def text():
    old = list(sys.path); sys.path.insert(0, str(D))
    try:
        import check, coins, enchants, farming, loot, plan, rare, storage, travel, weapons
        check.load(); run = check.Run()
        if run.errors: sys.exit('design/check.py has errors: ' + '; '.join(run.errors[:3]))
        lists = lambda m: {k.lower(): v for k, v in vars(m).items() if k.isupper() and not isinstance(v, collections.abc.Callable)}
        out = dict(order=check.ORDER, layer=check.LAYER, numbers=dict(weapon=check.WEAPON, armor=check.ARMOR, dig=check.DIG, home=check.HOME, top=check.TOP, cell=check.CELL, xp=check.XP), worlds=plan.WORLDS, gates=plan.GATES,
                   names={i: check.name(i) for i in sorted({j for r in run.by.values() for j in [r['out'], *(x for x, _ in r['ins'])]})},
                   weapons={w: [list(x) for x in weapons.weapons(w)] for w in check.ORDER}, rare={w: rare.of(w) for w in check.ORDER}, spoils={w: loot.spoils(run, w) for w in check.ORDER},
                   shops={w: coins.shop(w) for w in check.ORDER}, enchants={**lists(enchants), 'worlds': {w: enchants.of(w) for w in check.ORDER}}, coins=lists(coins), farming=lists(farming), gacha={w: gacha(run, w) for w in check.ORDER}, storage=lists(storage), travel=lists(travel),
                   needs={w: {i: math.ceil(n - 1e-6) for i, n in loot.raws(run, sum(map(list, loot.wanted(run, w)), [])).items() if run.kind.get(i) in ('loot', 'scavenge', 'miniboss')} for w in check.ORDER})
        out = plain(out)
        for W in out['worlds'].values():
            for r in W['recipes']: r['n'] *= plan.batch(r['out'])
        return json.dumps(out, ensure_ascii=False, separators=(',', ':'), sort_keys=False)
    finally: sys.path[:] = old


if __name__ == '__main__': t = text(); print(len(t), list(json.loads(t)))
