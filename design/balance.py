"""balance.py   what every class is for, and the numbers measured in notes/balance. page.py shows both."""
import re, statistics
from pathlib import Path
HERE = Path(__file__).resolve().parent / 'notes/balance'
FAR = {'bow', 'crossbow', 'staff', 'spellbook', 'throwing', 'catalyst', 'totem'}
ROLE = {  # best at, worse at, what the first and the second weapon are for
    'Swordsman': ('Fighting up close. Good against one enemy and against several.', 'Has to stand right in front of the enemy and gets hit often.', 'One strong enemy', 'Groups'),
    'Archer': ('Fighting from the farthest away. Holds enemies in place with traps.', 'Slow against groups. Weak when enemies stand close.', 'One enemy, far away', 'Groups, the bolt bursts'),
    'Mage': ('Hitting many enemies at once from a distance.', 'Needs a moment for the big spells and is easy to interrupt.', 'One strong enemy', 'Groups'),
    'Assassin': ('The most damage to one enemy, above all from behind. Hard to hit.', 'Not made for groups. Has to pick the right moment.', 'One strong enemy, up close', 'One enemy, from a safe distance'),
    'Summoner': ('Safe and steady. Helpers fight and take hits, totems heal friends.', 'Slowest against groups. Helpers have to be called first.', 'One strong enemy', 'Groups, and holding a place'),
    'Guardian': ('Lasts the longest and protects friends. Breaks attacks before they land.', 'Does the least damage.', 'Groups', 'One strong enemy, with a long reach')}
FOR = dict(sword='one strong enemy', greatsword='groups', bow='one enemy, far away', crossbow='groups, from far away', staff='one strong enemy', spellbook='groups', daggers='one enemy, from behind', throwing='one enemy, from a safe distance',
           catalyst='one strong enemy', totem='groups, and holding a place', hammer='groups', shield='blocking everything from the front', spear='one enemy, with a long reach', scythe='groups', gauntlets='one enemy, very fast', flail='groups', cannon='groups, from far away')


def numbers(name):
    """{weapon: (damage to a boss, seconds for a wave of six, share of all blows that hurt)}, the average of the three paths."""
    got = {}
    for l in (HERE / f'{name}.txt').read_text().splitlines():
        c, path, w, kind, dps, clear, taken = re.match(r'CLASS (\w+) (\S+) (\w+) (\w+) dps=([\d.]+) clear=([\d.]+) taken=([\d.]+)', l).groups()
        if path == 'plain': continue
        g = got.setdefault(w, ([], [], [])); g[kind == 'crowd'].append(float(clear if kind == 'crowd' else dps)); g[2].append(float(taken) * (.5 if w in FAR else 1))
    return {w: [round(statistics.mean(x), 2) for x in g] for w, g in got.items()}


if __name__ == '__main__':
    for n in ('today', 'after'): print(n, numbers(n))
