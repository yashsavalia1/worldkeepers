#!/usr/bin/env python3
"""reach.py [world ...]   can everything of the plan really be got in the game, world by world, without a later world? No name: all. Exit 1 with findings.
reach.py why <id>       how one thing is got, step by step
design/check.py proves the plan. This proves the data the game loads: recipes (ours, Minecraft's and the mods'), drops, ores, chests, heaps, bosses, fish, quests and shops, and that the places of the plan have the marks they need.
It does not know: how hard something is, whether one can walk there (tools/rooms.py), enchanted books, the prizes of the capsule machines."""
import collections, gzip, json, re, struct, sys, zipfile
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent; GEN = ROOT / 'src/main/generated'; JAVA = ROOT / 'src/main/java/dev/worldkeepers'
load = lambda p: json.loads(Path(p).read_text())
PLAN = load(GEN / 'wk/plan.json'); D = {ns: load(GEN / f'wk/{ns}.json') for ns in load(GEN / 'wk/index.json') if (GEN / f'wk/{ns}.json').exists()}
WORLDS, LAYER = PLAN['worlds'], PLAN['layer']; ORDER = PLAN['order']
ALIAS = dict(mc='minecraft', fd='farmersdelight', farm='tonifarming', toms='toms_storage')
full = lambda i, ns='minecraft': (ALIAS.get(i.split(':')[0], i.split(':')[0]) + ':' + i.split(':', 1)[1]) if ':' in i else f'{ns}:{i}'
bare = lambda s: re.split(r'[*\[{]', s)[0].strip()
# Only the Nether, the End or a creative game have these. A recipe may still make them (Quartz does).
BAN = set(re.search(r"BAN = '([^']*)'", (ROOT / 'design/check.py').read_text())[1].split())
AWAY = re.compile(r'spawn_egg|command_block|bedrock|barrier|structure_|jigsaw|^light$|debug_stick|nether|crimson|warped|blackstone|basalt|purpur|^end_|shulker|chorus|piglin|knowledge_book|ancient_debris|shroomlight|weeping_vines|twisting_vines|crying_obsidian|dragon|ominous|trial_|heavy_core|reinforced_deepslate')
# What has to stand there before a recipe of this kind can be made.
NEEDS = {'create:milling': ['create:millstone'], 'create:pressing': ['create:mechanical_press', 'create:depot'], 'create:splashing': ['create:encased_fan'], 'create:haunting': ['create:encased_fan', 'sleeping_kingdom:dream_fire|minecraft:soul_campfire'], 'create:mixing': ['create:mechanical_mixer', 'create:basin'],
         'create:compacting': ['create:mechanical_press', 'create:basin'], 'create:cutting': ['create:mechanical_saw'], 'create:filling': ['create:spout'], 'create:emptying': ['create:item_drain'], 'create:deploying': ['create:deployer'], 'create:crushing': ['create:crushing_wheel'],
         'create:mechanical_crafting': ['create:mechanical_crafter'], 'create:sandpaper_polishing': ['create:sand_paper|create:red_sand_paper'], 'farmersdelight:cutting': ['farmersdelight:cutting_board'], 'farmersdelight:cooking': ['farmersdelight:cooking_pot']}
OWNER = {w: w for w in ORDER}; FOUND = []


# --- the data ---------------------------------------------------------------------------------------------------------
MODS = {'minecraft', 'java', *D}; FILES = {}                       # path below data/ -> json, ours last because ours wins
jars = [Path(x) for x in re.split(r'[:\n]', (ROOT / 'dev/runtime.cp').read_text()) if x.endswith('.jar')] + sorted((ROOT / 'dev/lib').glob('*.jar'))
WANT = re.compile(r'data/([^/]+/(?:recipe|loot_table|tags/item)/.*\.json|minecraft/worldgen/configured_feature/.*\.json)$')
for jar in dict.fromkeys(jars):
    if not jar.exists(): continue
    with zipfile.ZipFile(jar) as z:
        if 'fabric.mod.json' in z.namelist(): m = json.loads(z.read('fabric.mod.json'), strict=False); MODS |= {m['id'], *m.get('provides', [])}
        for n in z.namelist():
            m = WANT.match(n)
            if not m: continue
            x = json.loads(z.read(n))
            if '/tags/' in n and m[1] in FILES: FILES[m[1]]['values'] = FILES[m[1]]['values'] + x['values']
            else: FILES[m[1]] = x
for base in (GEN / 'data', ROOT / 'src/main/resources/data'):
    for p in base.rglob('*.json'):
        k = str(p.relative_to(base))
        if WANT.match('data/' + k): x = load(p); FILES[k] = dict(values=FILES[k]['values'] + x['values']) if '/tags/' in k and k in FILES else x
tag_cache = {}


def tag(t):
    if t not in tag_cache:
        tag_cache[t] = set(); ns, p = t.split(':')
        for v in FILES.get(f'{ns}/tags/item/{p}.json', {}).get('values', []):
            v = v if isinstance(v, str) else v['id']; tag_cache[t] |= tag(v[1:]) if v[0] == '#' else {full(v)}
    return tag_cache[t]


def one(i):
    """An ingredient as the set of things that do. Liquids are called ~id."""
    if isinstance(i, list): return set().union(*map(one, i))
    if isinstance(i, str): return tag(i[1:]) if i[0] == '#' else {full(i)}
    if 'fluid' in i: return {'~' + i['fluid']}
    if 'amount' in i: return {'~' + (i.get('id') or {'c:milk': 'minecraft:milk', 'c:honey': 'create:honey'}.get(i.get('tag') or i.get('fluid_tag'), 'tag'))}
    if 'tag' in i: return tag(i['tag'])
    if 'base' in i: return one(i['base'])
    return {full(i['item'])} if 'item' in i else {full(i['id'])} if 'id' in i else set()


def given(r):
    r = r.get('results', r.get('result', r.get('output', [])))
    return [('~' if 'amount' in x else '') + full(x.get('id') or x.get('item')) if isinstance(x, dict) and isinstance(x.get('id') or x.get('item'), str) else full(x['item']['id']) if isinstance(x, dict) and isinstance(x.get('item'), dict) else full(x) for x in (r if isinstance(r, list) else [r]) if x]


GONE = load(GEN / 'wk/gone.json'); RECIPES = []                  # (id, outs, [set of what does], [what stands there])
for k, r in FILES.items():
    ns, kind, name = k[:-5].split('/', 2)
    if kind != 'recipe' or not isinstance(r, dict) or 'type' not in r: continue
    if any(m not in MODS and not m.startswith('fabric') for c in r.get('fabric:load_conditions', []) for m in c.get('values', []) if isinstance(m, str) and 'mods_loaded' in c['condition']): continue
    outs, type_ = given(r), full(r['type'])
    if ns not in D and (any(re.fullmatch(s, f'{ns}:{name}') for s in GONE['ids']) or outs and outs[0] in GONE['out'] and not name.endswith('_clean')): continue
    ins = [one(x) for x in ([r['key'][c] for c in {*''.join(r['pattern'])} - {' '}] if 'pattern' in r else [r[x] for x in ('ingredient', 'input', 'template', 'base', 'addition', 'container') if x in r and not (x == 'container' and not r[x])] + r.get('ingredients', []))]
    needs = list(NEEDS.get(type_, []))
    if type_ == 'create:sequenced_assembly':
        for s in r['sequence']: needs += NEEDS.get(s['type'], []); ins += [one(x) for x in s.get('ingredients', []) if not one(x) & one(r.get('transitional_item', {}))]
    needs += {'heated': ['create:blaze_burner'], 'superheated': ['create:blaze_burner', 'create:blaze_cake']}.get(r.get('heat_requirement') or r.get('heatRequirement'), [])
    if outs: RECIPES.append((f'{ns}:{name}', outs, ins, needs))
RECIPES.append(('farmersdelight:wheat_dough_from_water', ['farmersdelight:wheat_dough'], [{'minecraft:wheat'}, {'minecraft:water_bucket'}], []))   # made by code
ITEMS = {i for ns, d in D.items() for s in ('items', 'accessories', 'blocks') for i in (x['id'] for x in d[s])} | {w['item'] for d in D.values() for f in d['families'] for w in f['weapons']}
for ns, d in D.items():                                          # recipe() in content/*.py, block/Recipes.java makes them when the game starts
    for r in d['recipes']: RECIPES.append((r['id'], [full(bare(r['out']), ns)], [one(bare(i)) for i in r['in']], []))
used = {i for _, _, ins, _ in RECIPES for x in ins for i in x}

dropped = {}
def drops(table):
    """Every thing a loot table can give."""
    if table not in dropped:
        dropped[table] = set(); ns, p = table.split(':'); found = set()
        def walk(x):
            if isinstance(x, list): [walk(y) for y in x]
            elif isinstance(x, dict):
                t = str(x.get('type', '')).split(':')[-1]
                if t == 'item' and 'name' in x: found.add(full(x['name']))
                elif t == 'tag': found.update(tag(x['name']))
                elif t == 'loot_table' and isinstance(x.get('value'), str): found.update(drops(full(x['value'])))
                [walk(y) for y in x.values()]
        walk(FILES.get(f'{ns}/loot_table/{p}.json', {})); dropped[table] = found
    return dropped[table]
of_block = lambda b: drops(f'{full(b).split(":")[0]}:blocks/{full(b).split(":")[1]}')
of_mob = lambda m: drops(f'{m.split(":")[0]}:entities/{m.split(":")[1]}')

# Minecraft's own things one finds in the Overworld: nothing makes them, or something else drops them.
names = {f'minecraft:{k}' for k in load(ROOT / 'design/mods/minecraft.json')}; made = {o for i, outs, _, _ in RECIPES if i.startswith('minecraft:') for o in outs}
other = {o for k in FILES if re.match(r'minecraft/loot_table/(blocks|entities)/', k) for o in drops('minecraft:' + k[21:-5]) if o != 'minecraft:' + k.split('/')[-1][:-5] and not AWAY.search(k.split('/')[-1])}
NATURE = {i for i in names if (i not in made or i in other) and i[10:] not in BAN and not AWAY.search(i[10:])} | {'~minecraft:water', '~minecraft:lava', '~minecraft:milk', '~tag', 'create:raw_zinc'}
NATURE |= {o for k, x in FILES.items() if '/configured_feature/' in k for b in re.findall(r'"Name": "(minecraft:[a-z_]+)"', json.dumps(x)) if not AWAY.search(b[10:]) for o in of_block(b) if o[10:] not in BAN}   # what Minecraft's land is made of
NATURE |= {o for k in FILES if k.startswith('farmersdelight/loot_table/blocks/wild_') for o in drops('farmersdelight:' + k[26:-5])}
# No animal and no monster of Minecraft lives in our worlds: what only they give needs a drop, chest, shop or recipe of ours.
BEASTS = {o for k in FILES if k.startswith('minecraft/loot_table/entities/') for o in drops('minecraft:' + k[21:-5])} - {o for i in names & NATURE for o in of_block(i) if o != i} - {f'minecraft:{i}' for i in 'carrot potato kelp cod salmon tropical_fish pufferfish'.split()}
BEASTS |= {i for i in names if re.search(r':(milk_bucket|honey\w*|bee_nest|(turtle_|sniffer_)?egg|(\w+_)?wool|cobweb|\w*scute|string|bone|leather)$', i)} | {'~minecraft:milk', '~create:honey'}
NATURE -= BEASTS

HEADS = {}
def head(build):
    if build not in HEADS:
        ns, b = build.split(':'); p = GEN / f'wk/builds/{ns}/{b}.wkb'
        if p.exists(): raw = gzip.decompress(p.read_bytes()); HEADS[build] = json.loads(raw[4:4 + struct.unpack('>I', raw[:4])[0]])
        else: HEADS[build] = dict(palette=[], marks=[])
    return HEADS[build]
WHO = {a[0]: a[1:] for a in (l.split() for l in re.search(r'WHO = """(.*?)"""', (JAVA / 'boss/Bosses.java').read_text(), re.S)[1].splitlines()) if a}
FISH = collections.defaultdict(list)                             # world -> [(item, rods it wants)]
for p in (ROOT / 'src/main/resources/data').rglob('fishing/fish/**/*.json'):
    x = load(p)
    for c in x.get('conditions', []):
        if c.get('type') == 'worldkeepers:bites': FISH[c['world']].append(full(x['fish']))


JAVAS = ''.join(p.read_text() for p in (ROOT / 'src/main/java').rglob('*.java'))
named = lambda i: f'"{i}"' in JAVAS or re.search(rf'"{re.escape(i.split(":")[1])}[*"]', JAVAS)    # what code hands out or calls: only that it is named there


class World:
    """What the data of one world gives, by place."""
    def __init__(self, w):
        self.w, self.d, self.p = w, D[w], WORLDS[w]; d = self.d; self.builds = collections.defaultdict(list); self.zones = d['world']['zones']
        every = {b['id'] for b in d['builds']}
        for s in d['sites']: self.builds[s['id'].split(':')[-1]].append(s['build'])
        for s in d.get('spread', []): self.builds[s['id']] += s['builds']
        for x in d.get('dungeons', []): self.builds[x['id']] += [b for b in every if b.startswith(f'{w}:{x["id"]}_')] + [x[k] for k in ('outside', 'roof', 'under') if x.get(k)]
        for bs in self.builds.values(): bs += [f'{full(b, w)}_dream' for b in bs if f'{full(b, w)}_dream' in every]   # the same place on the other side
        self.points = {m['k'].split(':', 1)[1]: p for p, bs in list(self.builds.items()) for b in bs for m in head(full(b, w))['marks'] if m['k'].startswith('point:')}
        for p in self.p['places']:                               # a place of the plan that is only a spot in a bigger building
            at = self.points.get(f'{w}:{p["id"]}')
            if p['id'] not in self.builds and at: self.builds[p['id']] = self.builds[at]
        self.named = {p['id']: [z for z in self.zones if z['id'] == f'{w}:{p["id"]}' or z['name'] in (p['name'], p.get('was'))] for p in self.p['places']}
        self.marks = {p: collections.Counter(m['k'].split(':')[0] if m['k'].split(':')[0] in ('waystation', 'point') else m['k'] for b in bs for m in head(full(b, w))['marks']) for p, bs in self.builds.items()}
        self.loose = {full(s['prefab'], w) for z in self.zones for s in z['scatter'] if s.get('prefab')}
        self.stands = {m['k'].split(':', 1)[1] for bs in [*self.builds.values(), self.loose] for b in bs for m in head(full(b, w))['marks'] if m['k'].startswith(('npc:', 'mob:', 'foe:', 'boss:'))} | {s['mob'] for z in self.zones for s in z['spawns']}
        self.person = {n.get('plan') or n['id'].split(':')[1]: n['id'] for n in d['npcs'] if n['id'] in self.stands}
        self.ground = {full(bare(x), w) for z in self.zones for x in (z['top'], z['under'], z['stone'], *(s.get('block') for s in z['scatter'])) if x} | {full(bare(x)) for b in self.loose for x in head(b)['palette']}
        self.walls = {p: {full(bare(x)) for b in bs for x in head(full(b, w))['palette']} for p, bs in self.builds.items()}
        self.ores = {b['id'] for b in d['blocks'] if b['ore']}; self.crops = {b['id']: b.get('seed') for b in d['blocks'] if b['shape'] == 'crop'}
        self.whose = {r['id']: r for r in self.p['raws']}

    def goods(self, place):
        """dungeon/Finds.java: what the chests and heaps of a place hold for everybody."""
        out = collections.defaultdict(set); m = self.marks.get(place, {}); chest, heap = m.get('chest', 0) + sum(n for k, n in m.items() if k.startswith('chest')) , m.get('search', 0)
        for r in self.p['raws']:
            if r['where'] != place: continue
            if r['kind'] in ('loot', 'ore', 'plant', 'drop', 'crop'): out['chest'].add(r['id'])
            if r['kind'] == 'scavenge': out['search'].add(r['id'])
        out['chest'] |= set((PLAN['spoils'].get(self.w, {}).get(place) or [{}])[0])
        for g in self.d.get('goods', []):
            if g['id'] == place: out['chest'] |= {full(x, self.w) for x in g['chests']}; out['search'] |= {full(x, self.w) for x in g['heaps']}
        if not chest: out['search'] |= out.pop('chest', set()) if heap else set(); out['chest'] = set()
        if not heap: out['chest'] |= out['search'] if chest else set(); out['search'] = set()
        return out['chest'] | out['search']

    def boss(self, place):
        """boss/Bosses.java: what a miniboss or a final boss drops."""
        p = next(x for x in self.p['places'] if x['id'] == place); m = self.marks.get(place, {})
        if not all(any(x['id'] == f'{self.w}:{k}' for x in self.d['mobs']) for k in WHO.get(f'{self.w}/{place}', ['?'])) or not (m.get('altar') if p['kind'] == 'boss' else m.get('miniboss')): return set()
        return {r['id'] for r in self.p['raws'] if r['where'] == place and r['kind'] in ('miniboss', 'boss', 'loot')} | set((PLAN['spoils'].get(self.w, {}).get(place) or [{}, {}])[1])


class Run:
    def __init__(self):
        self.why, self.all = {i: 'nature' for i in NATURE}, set(NATURE); self.worlds = {}; self.up = {}; done = []
        for layer in sorted({LAYER[w] for w in ORDER}):
            base = set(self.all); new = set()
            for w in (w for w in ORDER if LAYER[w] == layer): self.worlds[w] = self.play(w, set(base)); new |= self.worlds[w]; done.append(w)
            self.all |= new; self.grow(self.all, 'between the worlds')
        for ns in (n for n in D if n not in WORLDS):              # pantry, night shift, fair: no order, only whether at all
            for m in D[ns]['mobs']:
                if any(m['id'] in W.stands for W in self.W.values()) or named(m['id']): [self.add(self.all, i, f'dropped by {m["id"]}') for i in of_mob(m['id']) | {full(x[0], ns) for x in m.get('first') or []}]
            for t in D[ns]['loot']:
                if named(t) or any(m['k'] == f'chest:{t}' for b in HEADS.values() for m in b['marks']): [self.add(self.all, i, f'chest list {t}') for i in drops(f'{ns}:chests/{t.split(":")[-1]}')]
            for x in D[ns]['npcs']: [self.add(self.all, full(bare(row[1]), ns), f'sold by {x["id"]}') for row in x.get('shop', []) if isinstance(row, list)]
        self.grow(self.all, 'at the end')

    def add(self, have, i, why):
        if i in have: return False
        have.add(i); self.why.setdefault(i, why); return True

    def grow(self, have, where):
        """Everything one can make out of what is there."""
        more = any_ = True
        while more:
            more = False
            for id, outs, ins, needs in RECIPES:
                if all(o in have for o in outs) or not all(any(x in have for x in n.split('|')) for n in needs) or not all(x & have for x in ins): continue
                for o in outs: more |= self.add(have, o, f'{id}: {", ".join(sorted(min(x & have) for x in ins))} ({where})')
            for i in [i for i in have if i.endswith('_bucket')]: more |= self.add(have, '~' + i[:-7], i)

    def play(self, w, have):
        W = World(w); P = W.p; self.up[w] = up = set(); open_ = set(); setparts = [f'{w}:set_{x}' for x in ('helmet', 'chest', 'legs', 'boots')]; self.W = getattr(self, 'W', {}); self.W[w] = W
        ok = lambda t: t in up if re.fullmatch(r'(weapon|armor|tools)\d', t) else t[5:] in open_ if t.startswith('beat:') else full(t, w) in have
        while True:
            size = len(have), len(up), len(open_); put = lambda items, why: [self.add(have, i, f'{why} ({w})') for i in items]
            self.grow(have, w)
            for p in P['places']:
                if all(map(ok, p['need'])): open_.add(p['id'])
            for u in P['upgrades']:
                if u['id'] in have and (u['step'] == 1 or f'{u["track"]}{u["step"] - 1}' in up or u['step'] == 2 and u['track'] != 'tools'): up.add(f'{u["track"]}{u["step"]}')
            if f'{w}:set_weapon' in have: up.add('weapon1')
            if all(i in have for i in setparts): up.add('armor1')
            for b in W.ground | {o for o in W.ores}:
                if b in W.ores and not all(ok(t) for i in of_block(b) if i in W.whose for t in W.whose[i]['need']): continue
                put(of_block(b), f'broken: {b}')
            for c, seed in W.crops.items():
                gets = of_block(c)
                if (not seed or full(seed, w) in have or any(i in have for i in gets)) and all(ok(t) for i in gets if i in W.whose for t in W.whose[i]['need']): put(gets, f'grown: {c}')
            for m in W.stands: put(of_mob(m), f'dropped by {m}')
            for f in FISH[w]:
                if all(ok(t) for t in W.whose.get(f, {}).get('need', [])): put([f], 'fished')
            for p in W.builds:
                known = next((x for x in P['places'] if x['id'] == p), None)
                if known and p not in open_: continue
                put(W.goods(p) if known else [], f'chests and heaps of {p}'); put({m[6:] for m in W.marks[p] if m.startswith('extra:')}, f'chest of its own at {p}'); p == 'winter_garden' and put(['buried_sun:icicle_knives'], 'first chest of the Winter Garden, Extras.init'); put({m[5:] for m in W.marks[p] if m.startswith('item:')}, f'lies at {p}')
                put({i for b in W.walls[p] if b.split(':')[0] in D for i in of_block(b)}, f'broken out of {p}')
                if known and known.get('boss'):
                    put(W.boss(p), f'won at {p}'); W.boss(p) and put({x['id'] for x in PLAN['rare'][w] if x['way'] == 'boss' and x['where'] == p}, f'won at {p}')
            for g in D['toolbox']['gear']:
                if g.get('kind') == 'artifact' and g['place'].split('/')[0] == w and g['place'].split('/')[1] in open_ and (g['place'].split('/')[1] in {x['id'] for x in W.d['dungeons']} or W.marks.get(g['place'].split('/')[1], {}).get('miniboss')) and any(k.startswith('chest') for k in W.marks.get(g['place'].split('/')[1], {})): put([full(g['id'], 'toolbox')], f'last chest of {g["place"]}')
            for q in W.d['quests']:
                goals = [s['goal'] for s in q['steps'] if s['goal'].startswith('have:')]
                if q['giver'] in W.stands: put([full(bare(i), w) for i in q.get('before', []) if not re.match(r'signal:|flag:|bees', i)], f'given before {q["id"]}')
                for s in q['steps'] if q['giver'] in W.stands else []:      # what a talk hands over
                    put([full(bare(a[5:]), w) for o in s.get('ask', []) for a in o['do'] if a.startswith('give:')], f'talk {q["id"]}')
                    if s['goal'].startswith('have:') and full(bare(s['goal'][5:]), w) not in have: break
                if q['giver'] in W.stands and all(full(bare(x[5:]), w) in have for x in goals): put([full(bare(r), w) for r in q['reward'] if not r.startswith('signal:')] + [x['id'] for x in PLAN['rare'][w] if x['way'] == 'quest' and f'{w}:{x["where"]}' == q['id']], f'quest {q["id"]}')
            for x in PLAN['rare'][w]:
                if x['way'] == 'trade' and any(x['where'] in v.person for v in self.W.values()) and all(i in have for i, _ in x['wants']): put([x['id']], f'trade with {x["where"]}')
            if size == (len(have), len(up), len(open_)): break
        W.open = open_; W.up = up; return have


# --- what is asked for ------------------------------------------------------------------------------------------------
def say(owner, text): FOUND.append((owner, text))


def real(W, r):
    """Is there a source of the very kind the plan names?"""
    i, k, at = r['id'], r['kind'], r['where']; ns = i.split(':')[0]; low = lambda bs: any(i in of_block(b) for b in bs)
    if k == 'ore': return i in NATURE or low(W.ores) or low(W.ground)
    if k in ('crop', 'plant'): return i in NATURE or low(W.crops) or low(W.ground) or any(low(x) for x in W.walls.values())
    if k == 'drop': return i in NATURE or any(i in of_mob(m) for m in W.stands)
    if k == 'fish': return i in FISH[W.w] or i in NATURE
    if k in ('loot', 'scavenge'): return i in W.goods(at) or k == 'loot' and i in W.boss(at)
    if k in ('miniboss', 'boss'): return i in W.boss(at)
    return i in NATURE or low(W.ground)


def judge(run, only):
    for w in ORDER:
        if only and w not in only: continue
        W, have, P = run.W[w], run.worlds[w], WORLDS[w]; got = lambda i: full(i, w) in have
        for p in P['places']:
            i, m = p['id'], W.marks.get(p['id'], {}); chest = any(k.startswith('chest') for k in m); raws = {r['kind'] for r in P['raws'] if r['where'] == i}
            if i not in W.builds and not W.named[i]: say(w, f'place {i} ({p["name"]}) stands nowhere: no site, dungeon, spread, zone or point has this name'); continue
            if i not in W.open: say(w, f'place {i} never opens, it needs {p["need"]}')
            if 'loot' in raws and not chest and not m.get('search'): say(w, f'place {i} has no chest')
            if 'scavenge' in raws and not m.get('search') and not chest: say(w, f'place {i} has nothing to search')
            if p['kind'] == 'boss' and not m.get('altar'): say(w, f'place {i} has no altar')
            if p['boss'] and p['kind'] != 'boss' and not m.get('miniboss'): say(w, f'place {i} has no mark miniboss for {p["boss"]}')
            if p['boss'] and any(not any(x['id'] == f'{w}:{k}' for x in W.d['mobs']) for k in WHO.get(f'{w}/{i}', ['?'])): say('bosses', f'{w}/{i}: nobody plays {p["boss"]}')
        for r in P['raws']:
            if not real(W, r): say(w, f'{r["id"]} ({r["name"]}): no {r["kind"]} gives it' + (f' at {r["where"]}' if r['where'] else ''))
            elif r['id'] not in have: say(w, f'{r["id"]} ({r["name"]}) is there, but never to be got: {r["need"]}')
        want = {x['id']: 'made' for x in P['items']} | {r['out']: 'made' for r in P['recipes']} | {m['id']: 'machine' for m in P['machines']} | {u['id']: f'{u["track"]} {u["step"]}' for u in P['upgrades']}
        want |= {x[2]['out']: f'set weapon {x[0]}' for x in PLAN['weapons'][w]} | {x['id']: f'extra weapon, {x["way"]} {x["where"]}' for x in PLAN['rare'][w]} | {b: 'portal' for p in P['portals'] for b in [x[0] for x in p['blocks']] + p['light']}
        want |= {full(i, w): 'farming' for s in PLAN['farming']['steps'] for v, i, *_ in s[2] if v == w} | {full(i): 'farming' for v, i in PLAN['farming']['also'] if v == w}
        want |= {full(s[1], w): 'storage' for s in PLAN['storage']['steps'] + PLAN['storage']['chests'] if s[0] == w} | {f'toms_storage:{i}': 'storage' for s in PLAN['storage']['toms'] if s[0] == w for l in s[2:] for i in l}
        for i, what in want.items():
            if i in have or '~' + i in have: continue
            mine = [r for r in RECIPES if i in r[1]]; miss = min(([sorted(x)[0] for x in r[2] if not x & have] + [n for n in r[3] if not any(x in have for x in n.split('|'))] for r in mine), key=len, default=None)
            later = next((v for v in ORDER if i in run.worlds[v]), None)
            say(w, f'{i} ({PLAN["names"][i] + ", " if i in PLAN["names"] else ""}{what}) cannot be got here' + (': no recipe' if miss is None else f': missing {", ".join(miss[:4])}') + (f', first in {later}' if later else ''))
        for u in ('weapon5', 'armor5', 'tools3'):
            if u not in W.up: say(w, f'{u} is never reached')
        for x in P['people']:
            if x['id'] not in W.person: say(w, f'{x["name"]} ({x["id"]}) stands nowhere')
        for who, rows in PLAN['shops'][w]:
            for i, *_ in rows:
                if full(i, w) not in ITEMS | names and full(i, w).split(':')[0] in D: say(w, f'the shop of {who} names {i}, that is no item')
        for q in W.d['quests']:
            if q['id'].split(':')[0] != w: continue              # the shared portals, judged below
            for s in q['steps']:
                if s['goal'].startswith('have:') and not got(bare(s['goal'][5:])): say(w, f'quest {q["id"]}, "{s["text"]}": {bare(s["goal"][5:])} cannot be got here')
    for g in PLAN['gates'].values():
        for i in {x[0] for p in g['portals'] for x in p['blocks']} | {l for p in g['portals'] for l in p['light']}:
            before = set().union(*(run.worlds[v] for v in ORDER if LAYER[v] < g['layer'])); run.grow(before, g['id'])
            if i not in before and not only: say('portals', f'{g["id"]}: {i} cannot be got with the worlds before it')
    if only: return
    for ns, d in D.items():
        for r in d['recipes']:
            for i in [r['out'], *r['in']]:
                f = full(bare(i), ns)
                if f.split(':')[0] in D and f not in ITEMS and not re.search(r'_(stairs|slab|wall)$', f): say(ns, f'recipe {r["id"]} names {f}, that is gone')
        for s in ('items', 'accessories'):
            for x in d[s]:
                if x['id'] in run.all or x['id'] in PLAN['names'] or ':unfinished_' in x['id']: continue
                home = next((g['place'] for g in D['toolbox']['gear'] if g.get('kind') == 'artifact' and g['id'] == x['id']), '')
                if home: say(home.split('/')[0], f'{x["id"]} ({x["name"]}) lies in the last treasure chest of {home}. It has no chest, or neither rooms nor a miniboss')
                elif not named(x['id']): say(ns, f'{x["id"]} ({x["name"]}) is to be had nowhere')


if __name__ == '__main__':
    run = Run()
    if sys.argv[1:2] == ['why']:
        def tell(i, deep=0, seen=set()):
            print('  ' * deep + i, '<-', run.why.get(i, 'NOWHERE'))
            if i in seen or deep > 7 or run.why.get(i, 'nature') == 'nature': return
            seen.add(i); [tell(j, deep + 1, seen) for j in re.findall(r'[a-z_]+:[a-z0-9_/]+', run.why[i].split(': ', 1)[-1]) if j in run.why and j != i and run.why[j] != 'nature']
        for i in sys.argv[2:]: tell(full(i))
        sys.exit()
    only = [a for a in sys.argv[1:]]; judge(run, only)
    for who in dict.fromkeys(o for o, _ in FOUND):
        print(f'{who}:'); [print('   ', t) for o, t in FOUND if o == who]
    print(f'{len(FOUND)} findings' if FOUND else 'OK', f'({len(RECIPES)} recipes, {len(run.all)} things to be had)'); sys.exit(bool(FOUND))
