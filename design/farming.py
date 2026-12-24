"""farming.py   the farming tools of TONI's Farming Expansion (mods/tonifarming.json) with our own metals on top. check.py reads it, page.py shows it.

The recipes stand in worlds/w01 to w03. The mod's gold, diamond and netherite versions are gone, ours take their place: one step better in every world, the best in world 3."""
AREA = lambda r: f'{2 * r + 1} by {2 * r + 1} blocks'
# name, what it does, [(world, item, radius, more)]. more: can (uses of water, chance to grow), harvester (crops every two seconds)
STEPS = [
    ('Watering Can', 'Hold right-click to help crops grow faster. Refill it in any water.', [
        ('firstmark', 'farm:copper_watering_can', 1, (40, 15)), ('firstmark', 'farm:iron_watering_can', 1, (80, 20)), ('firstmark', 'steel_watering_can', 2, (120, 30)), ('museum', 'brass_watering_can', 2, (200, 35)), ('workshop', 'tack_watering_can', 3, (400, 45))]),
    ('Sprinkler', 'Put it next to water. It waters the field by itself and the crops grow faster.', [
        ('firstmark', 'farm:copper_sprinkler', 2, ()), ('firstmark', 'farm:iron_sprinkler', 3, ()), ('firstmark', 'steel_sprinkler', 4, ()), ('museum', 'brass_sprinkler', 5, ()), ('workshop', 'tack_sprinkler', 6, ())]),
    ('Tiller', 'Turns a whole patch of grass or dirt into a field with one click.', [('firstmark', 'farm:iron_tiller', 1, ()), ('museum', 'brass_tiller', 2, ()), ('workshop', 'tack_tiller', 3, ())]),
    ('Sickle', 'Harvests and replants a whole patch with one click.', [('firstmark', 'farm:iron_sickle', 1, ()), ('museum', 'brass_sickle', 2, ()), ('workshop', 'tack_sickle', 3, ())]),
    ('Crop Harvester', 'Harvests and plants all by itself. Put a chest next to it.', [('firstmark', 'farm:iron_harvester', 4, (8,)), ('museum', 'brass_harvester', 6, (12,)), ('workshop', 'tack_harvester', 8, (16,))]),
]
ALSO = [('firstmark', 'farm:seed_bag'), ('firstmark', 'farm:fertilizer'), ('firstmark', 'farm:scarecrow'), ('museum', 'farm:rich_fertilizer'), ('museum', 'farm:grow_lamp'), ('museum', 'farm:farmers_loupe')]
LAST = 'workshop'


def full(w, i): return i.replace('farm:', 'tonifarming:') if ':' in i else f'{w}:{i}'
def ids(): return {full(w, i): w for _, _, steps in STEPS for w, i, *_ in steps} | {full(w, i): w for w, i in ALSO}


def check(worlds, by):
    """worlds: plan.WORLDS. by: item -> its recipe. Returns what is wrong."""
    bad = []; mine = ids()
    for i, w in mine.items():
        if i not in {x['id'] for x in worlds[w]['items'] if x['type'] == 'farm'}: bad.append(f'{w}: {i} needs an item() of type farm')
    for w, W in worlds.items():
        bad += [f'{w}: {x["id"]} is of type farm but not in farming.py' for x in W['items'] if x['type'] == 'farm' and x['id'] not in mine]
    for name, _, steps in STEPS:
        size = [(r, *more) for _, _, r, more in steps]
        if size != sorted(size) or len(set(size)) < len(size): bad.append(f'farming: {name} does not get better with every step')
        if steps[-1][0] != LAST: bad.append(f'farming: the best {name} has to come from {LAST}')
        for (_, a, *_), (w, b, *_) in zip(steps, steps[1:]):
            if ':' not in b and full('firstmark' if a in ('steel_watering_can', 'steel_sprinkler') else 'museum', a) not in {i for i, _ in by.get(full(w, b), {'ins': []})['ins']}: bad.append(f'{w}: {b} has to be made from {a}')
    return bad
