"""loot.py   the metal that lies in the dungeons, so that one mines for the first set and dungeons pay for most of the rest. check.py reads it, page.py shows it.

One finds it in the chests and gets it from the miniboss, beside the things that only lie there. Mining always works too. The amounts follow from the recipes: COVER of all metal that the levels 2 to 5, the later tool upgrades, the gear, the boss item, the keys and the portal take."""
import collections, math
COVER = .85
IN_CHESTS = 2 / 3  # the rest is with the miniboss
# what lies there: the metal of the world and its other ores
METAL = dict(firstmark=['firstmark_steel', 'signal_crystal'], museum=['afterbrass', 'sea_amber'], workshop=['tacksteel', 'graphite'], buried_sun=['embersteel', 'frost_quartz'], last_migration=['treadwool', 'wheel_iron'],
             sleeping_kingdom=['dream_thread', 'dream_silver'], bone_orchard=['giantiron_ingot', 'bone_amber', 'long_bone'], borrowed_moon=['staple_iron', 'moonstone'], seventh_expedition=['proofsteel', 'battle_sulfur'],
             false_heaven=['bell_metal', 'raw_sky_gold', 'hanging_stone'], empty_throne=['gilt_lead', 'rough_ruby'])
METAL['firstmark'] += ['minecraft:raw_copper']; METAL['workshop'] += ['create:raw_zinc']
SEARCH = .2  # and so much of it lies in the small places with chests or heaps, all of them together: nobody has to mine for a later level
SMALL = dict(firstmark='watchtower pond barley_farm', museum='ferry yards', workshop='toy_dump', buried_sun='winter_garden', last_migration='lost_property toll_house', sleeping_kingdom='pine maze',
             bone_orchard='giants_coat gardens orchard footprint_pond rib_hills', borrowed_moon='ship_graveyard lamp_street grey_fields', seventh_expedition='army_camps no_mans_land flooded_trench', false_heaven='sewing_house gardens fountain broken_stairs', empty_throne='coach_house puppet_theatre')
EARLY = dict(firstmark=dict(barley_farm={'mc:string': 4, 'mc:leather': 4}, fort={'mc:string': 4, 'mc:leather': 4}))  # what the first recipes need lies in the first chests
FROM = dict(ore='mine', loot='dungeon', miniboss='dungeon', boss='dungeon', scavenge='search', drop='hunt', fish='fish', crop='grow', plant='grow')  # everything else: ordinary things like wood
MINE, DUNGEON = (.08, .16), .40  # what all worlds together shall take from mining, and at least from dungeons and searching
MOST = .27  # and no world more than this from mining


def wanted(run, w):
    """What one makes in a world: first the set, its tools and the map, then everything else. [(id, how many)] each."""
    import check, plan
    W = plan.WORLDS[w]; first = [f'{w}:{p}' for p in check.SETPARTS] + [f'{w}:tools_kit_1', f'{w}:world_map']; blocks, keys = check.way_out(w, W)
    later = [(u['id'], 1) for u in W['upgrades']] + [(x['id'], 1) for x in W['items'] if x['type'] in ('summon', 'key', 'gear')] + list(map(tuple, blocks)); have = {i for i, _ in later}
    return [(i, 1) for i in first], [(i, n) for i, n in later + [(k, 1) for k in keys if k not in have] if i not in first]


def raws(run, things, stop=()):
    """Everything that goes in, down to the raw things or to the ones in stop."""
    import check
    out = collections.Counter()
    def go(i, n, seen, layer=99):
        r = run.by.get(i); h = check.LAYER.get(run.home.get(i), 0)
        if r and h > layer and i.split(':')[0] not in check.LAYER: r = None
        if i in stop or not r or i in seen: out[i] += n; return
        for j, k in r['ins']: go(j, n * k / r['n'], seen | {i}, h or layer)
    for i, n in things: go(i, n, frozenset())
    return out


def full(w, i): return i if ':' in i else f'{w}:{i}'


def spoils(run, w):
    """{dungeon: (chests, miniboss)}, each {id: how many}, for one player and one visit. After the dungeons the small places: (chests or heaps, nothing)."""
    import plan
    metal = [full(w, i) for i in METAL[w]]; use = raws(run, wanted(run, w)[1], metal); dung = [p['id'] for p in plan.WORLDS[w]['places'] if p['kind'] == 'dungeon']; out = {d: ({}, {}) for d in dung}
    for i in metal:
        all_ = math.ceil(use[i] * COVER)
        for k, d in enumerate(dung):
            n = (all_ + k) // len(dung); c = round(n * IN_CHESTS)
            if c: out[d][0][i] = c
            if n - c: out[d][1][i] = n - c
    for d in SMALL[w].split(): out[d] = ({i: math.ceil(use[i] * SEARCH / len(SMALL[w].split())) for i in metal}, {})
    for d, things in EARLY.get(w, {}).items(): out.setdefault(d, ({}, {}))[0].update({plan.full(i): n for i, n in things.items()})
    return out


def shares(run, w, metal=True):
    """Pieces of raw things by where one gets them, with or without the metal in the dungeons."""
    first, later = wanted(run, w); out = collections.Counter()
    for i, n in raws(run, first + later).items(): out[FROM.get(run.kind.get(i), 'plain')] += n
    if metal:
        for part in spoils(run, w).values():
            for i, n in [x for p in part for x in p.items()]:
                ore = sum(k for j, k in raws(run, [(i, n)]).items() if run.kind.get(j) == 'ore'); out['mine'] -= ore; out['dungeon'] += ore
    return out


def check(run, worlds):
    bad = []; total = collections.Counter()
    for w in worlds:
        s = shares(run, w); total += s; n = sum(s.values())
        for i in METAL[w]:
            if full(w, i) not in run.got: bad.append(f'{w}: {i} for the dungeons does not exist')
        if s['mine'] < 0: bad.append(f'{w}: more metal in the dungeons than one needs')
        if s['mine'] / n > MOST: bad.append(f'{w}: {s["mine"] / n:.0%} of all things are mined, {MOST:.0%} at most')
        if s['mine'] >= s['dungeon'] + s['search']: bad.append(f'{w}: more from mining than from dungeons')
    n = sum(total.values()); mine, dung = total['mine'] / n, (total['dungeon'] + total['search']) / n
    if not MINE[0] <= mine <= MINE[1]: bad.append(f'loot: {mine:.0%} of everything is mined, {MINE[0]:.0%} to {MINE[1]:.0%} are asked for')
    if dung < DUNGEON: bad.append(f'loot: only {dung:.0%} of everything comes from dungeons and searching')
    return bad
