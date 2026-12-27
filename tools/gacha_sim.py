"""gacha_sim.py [players]   the Weapon Banner of design/coins.py, played through all eleven worlds by many players of every class. Prints what docs/special-weapons.md says under "Gacha".
Marks: coins.income of each world, of which a share goes into this banner. On top the free pulls. Weapons from the sure ways are left out, so this is what the gacha gives alone."""
import random, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / 'design'))
import coins, plan, rare
FREE = 5
RANK = {'Rare': 1, 'Epic': 2, 'Legendary': 3}
CLASSES = ('swordsman', 'archer', 'mage', 'assassin', 'summoner', 'guardian')
P = [p for _, p in coins.WEAPON]; SURE = [coins.WEAPON_SURE.get(r, 0) for r, _ in coins.WEAPON]


def pulls(w, share): return FREE + int(share * sum(b for _, b in coins.income(w)) / coins.copper(2, w))


def play(clazz, weapons, n):
    """[(weapons in the bag after each world, new or stronger ones won in it)] and the number by rarity"""
    since = [0] * 4; at = {}; out = []; best = None
    for w, count in n:
        lay = coins.layer(w); left = [[] for _ in P]; won = 0
        for i, r, l in weapons:
            if l <= lay and at.get(i, 0) < lay: left[r].append(i)
        for _ in range(count):
            roll = random.random() * 100; r = 0; s = P[0]
            while roll >= s and r < 3: r += 1; s += P[r]
            for i in (3, 2, 1):
                if i > r and SURE[i] and since[i] + 1 >= SURE[i] and left[i]: r = i; break
            while r and not left[r]: r -= 1
            for i in range(4): since[i] = 0 if i <= r else since[i] + 1
            if r: k = left[r].pop(random.randrange(len(left[r]))); at[k] = lay; won += 1
        out.append((len(at), won))
    return out, [sum(r == k and i in at for i, r, _ in weapons) for k in (1, 2, 3)]


def run(players, share):
    n = [(w, pulls(w, share)) for w in plan.WORLDS]; rows = {}
    for c in CLASSES:
        weapons = [(x['id'], RANK[x['rarity']], coins.layer(w)) for w in plan.WORLDS for x in rare.of(w) if x['class'].lower() == c]
        got = [play(c, weapons, n) for _ in range(players)]
        rows[c] = ([sum(g[0][i][0] for g in got) / players for i in range(len(n))], [sum(g[0][i][1] for g in got) / players for i in range(len(n))], [sum(g[1][k] for g in got) / players for k in range(3)], len(weapons))
    return n, rows


if __name__ == '__main__':
    import check
    check.load()
    players = int(sys.argv[1]) if len(sys.argv) > 1 else 10000
    print('chances', coins.WEAPON, 'sure', coins.WEAPON_SURE)
    for share, many in ((.125, players), (0, players // 10), (.5, players // 10)):
        n, rows = run(many, share)
        print(f'\n{share:.1%} of all marks, {many} players of each class, pulls in each world: {[x for _, x in n]}')
        for c, (have, won, kinds, all_) in rows.items():
            print(f'| {c.title()} | ' + ' | '.join(f'{x:.1f}' for x in have) + f' | {have[-1] / all_:.0%} |   won in each world: ' + ' '.join(f'{x:.1f}' for x in won) + '   Rare, Epic, Legendary: ' + ' '.join(f'{x:.1f}' for x in kinds))
        print(f'together {sum(r[0][-1] for r in rows.values()) / sum(r[3] for r in rows.values()):.0%}, new in each world {sum(r[0][-1] for r in rows.values()) / 66:.2f}, new or stronger in each world {sum(sum(r[1]) for r in rows.values()) / 66:.2f}')
