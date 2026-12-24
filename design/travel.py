"""travel.py   waystations, stones and pins: how one gets around. Built on what the game has: the Waystation Lamp one relights, the Return Stone, the map on M with pins. check.py reads it, page.py shows it.

One rule for all worlds: every town, every dungeon and every place to search has a waystation in front of it, before any locked door or gap. Its lamp is out until somebody lights it with a torch.
Lit lamps are golden in every world, so one knows them at once. What stands around the lamp belongs to the world."""
SAFE = 24  # blocks around a lit lamp where no enemy appears, as today
HOLD, REST = 2, 60  # seconds one stands still, seconds until a stone works again, both as today

# world: (name, what it looks like, what it does there besides)
STOPS = dict(
    firstmark=('Road House', 'A small roof beside the old road, two benches and a lamp.', 'The big one is at the town gate. That\'s where you\'ll learn how it works.'),
    museum=('Clock Stop', 'A clock as tall as a house, with a lamp in its belly. It stands still until you light it.', 'Follow the ticking from far away to find it in the fog.'),
    workshop=('Crane Stop', 'A wooden crane with a lamp on its hook, on every big island.', 'It swings you from island to island. No more long bridges.'),
    buried_sun=('Stove Stop', 'An iron stove with a long chimney and a bench around it.', 'It\'s warm here. You\'re safe from both heat and cold.'),
    last_migration=('Coach Stop', 'A signpost beside the long road, with a lantern and a bench.', 'Every Coach Stop takes you to the town, even when it moves.'),
    sleeping_kingdom=('Night Light', 'A big bed under a tree, with a lamp on its headboard.', 'Light it once and it shines both when you\'re awake and when you\'re dreaming.'),
    bone_orchard=('Skull Lamp', 'The skull of a giant. When you light it, its eyes glow.', 'You can see its two glowing eyes from other hills, even at dusk.'),
    borrowed_moon=('Street Lamp', 'A street lamp from the Earth, standing alone in the dust, with a bench.', 'You weigh what you do back home. Nothing can lift you here.'),
    seventh_expedition=('White Flag Post', 'A tall post with a white flag, a lamp and sandbags.', 'No army shoots at a white flag. No cannonball falls near it.'),
    false_heaven=('Little Bell Tower', 'A slim white tower with one golden bell and a lamp below.', 'It rings once when you light it. The wind can\'t blow you off here.'),
    empty_throne=('Royal Candle Stand', 'A golden candle stand, as tall as a tree, with ten candles.', 'Queue Geese like to sleep around it. They are no trouble.'),
)
# item, world, what it does. The recipes stand in the worlds
STONES = [('firstmark:return_stone', 'Return to your last waystation or your town from anywhere.'), ('firstmark:home_lamp', 'Your own waystation. Set it up at home and give it a name.'), ('workshop:travel_stone', 'Travel to any lit waystation in your current world.')]


# glider, the worlds where one can make it, what it is made out of. The same glider in every world of a group, as one goes there in any order
GLIDERS = [('firstmark:glider', ['firstmark'], None), ('worldkeepers:silk_glider', ['buried_sun', 'last_migration', 'sleeping_kingdom'], 'firstmark:glider'),
           ('worldkeepers:storm_glider', ['bone_orchard', 'borrowed_moon', 'seventh_expedition'], 'worldkeepers:silk_glider'), ('false_heaven:sky_wings', ['false_heaven'], None)]


def check(worlds, by):
    bad = [f'{w}: no waystation' for w in worlds if w not in STOPS]; names = [s[0] for s in STOPS.values()]; items = {x['name'] for W in worlds.values() for x in W['items'] + W['raws']}
    bad += [f'travel: the name {n} is taken' for n in names if names.count(n) > 1 or n in items]
    bad += [f'travel: {i} cannot be made' for i, _ in STONES if i not in by]
    bad += [f'{w}: the waystation text has {len(t.split())} words, say it in 20' for w, s in STOPS.items() for t in s[1:] if len(t.split()) > 20]
    for i, where, last in GLIDERS:
        mine = {w: [r for r in W['recipes'] if r['out'] == i] for w, W in worlds.items()}; sizes = set()
        if [w for w in mine if mine[w]] != where: bad.append(f'{i} is made in {[w for w in mine if mine[w]]} and not in {where}')
        for w in where:
            for r in mine[w]:
                sizes.add(sum(n for _, n in r['ins']))
                if last and last not in {x for x, _ in r['ins']}: bad.append(f'{w}: {i} has to be made out of {last}')
        if len(sizes) > 1: bad.append(f'{i} takes more in one world than in another: {sorted(sizes)}')
    return bad
