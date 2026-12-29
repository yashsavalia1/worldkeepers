#!/usr/bin/env python3
"""page.py [OUT]   the whole plan as plan.json for the quest map. Only what passed check.py is drawn."""
import base64, collections, json, re, sys, hashlib
from pathlib import Path
import balance, check as C, coins, enchants, farming, loot, plan, rare, storage, travel, weapons
from check import name
C.load(); run = C.Run(); GEN = C.HERE.parent / 'src/main/generated/wk'
COLOR = {}
for w in C.ORDER:
    f = GEN / f'{w}.json'
    if f.exists():
        d = json.loads(f.read_text())
        for s in ('items', 'accessories'):
            for x in d[s]:
                if x.get('colors'): COLOR[x['id']] = x['colors'][0]
COLOR |= {f'minecraft:{k}': v for k, v in dict(raw_iron='#c9a58c', iron_ingot='#d8d8d8', raw_copper='#c0704a', copper_ingot='#d9835d', coal='#2d2d2d', wheat='#d9b44a', sugar_cane='#8fbf63', paper='#f0f0e8', stick='#8a6236', oak_planks='#b58d57', stone_bricks='#8b8b8b', smooth_stone='#a5a5a5', brick='#a5533c', bone='#e8e4d0', string='#e6e6e6', leather='#a4623a', iron_sword='#cfd3d6', feather='#f4f4f4', quartz='#ece6df', gold_ingot='#f3c73c', diamond='#5fd6d3', redstone='#c4201a', clay_ball='#9aa4b1', glass='#cfe7ee', water_bucket='#3c6fd1', wooden_shovel='#8a6236', bone_meal='#eceada', slime_ball='#78c25e').items()}
COLOR |= {f'{w}:gate_{k}': c for w, c in dict(buried_sun='#e59a2e', last_migration='#e9e4d8', sleeping_kingdom='#8c7bd0', bone_orchard='#d8c08c', borrowed_moon='#ecd640', seventh_expedition='#8b9097').items() for k in ('stone', 'seal')}  # the pieces of a shared portal in one color for each world
def color(i):
    if i in COLOR: return COLOR[i]
    h = int(hashlib.md5(i.encode()).hexdigest()[:6], 16); return f'hsl({h % 360} {38 + h // 360 % 30}% {46 + h // 9999 % 20}%)'
SKY = {}
for w in C.ORDER:
    f = GEN / f'{w}.json'
    if f.exists(): s = json.loads(f.read_text())['world']['sky']; SKY[w] = s['sky']


def stages(W):
    """Which dungeon or boss has to be beaten before something can be had: 0 on arrival, then one more for each."""
    w = W['id']; P = {p['id']: p for p in W['places']}; raws = {x['id']: x for x in W['raws']}; memo = {}
    ups = {f'{u["track"]}{u["step"]}': [u['id']] for u in W['upgrades']} | {'weapon1': [f'{w}:{p}' for p in C.SETPARTS[:1]], 'armor1': [f'{w}:{p}' for p in C.SETPARTS[1:]]}
    def need(t, seen): return set().union(*(places_of(i, seen) for i in ups[t])) if t in ups else ({t[5:]} | place_of(t[5:], seen) if t.startswith('beat:') else places_of(t, seen))
    def place_of(p, seen): return set().union(*(need(t, seen) for t in P[p]['need'])) if p in P and P[p]['need'] else set()
    def places_of(i, seen=frozenset()):
        if i in memo: return memo[i]
        if i in seen: return set()
        s = seen | {i}; r = run.by.get(i); out = set()
        if i in raws:
            x = raws[i]; p = P.get(x['where'])
            if p: out |= place_of(p['id'], s) | ({p['id']} if p['kind'] in ('dungeon', 'boss') else set())
            for t in x['need']: out |= need(t, s)
        elif r and any(q is r for q in W['recipes']):
            for j, _ in r['ins']: out |= places_of(j, s)
        memo[i] = out; return out
    deep = [p for p in W['places'] if p['kind'] in ('dungeon', 'boss')]
    order = sorted(deep, key=lambda p: (p['kind'] == 'boss', len(place_of(p['id'], frozenset())), W['places'].index(p))); idx = {p['id']: n + 1 for n, p in enumerate(order)}
    return order, (lambda i: max([idx[p] for p in places_of(i) if p in idx] or [0])), (lambda p: idx.get(p, max([idx[q] for q in place_of(p, frozenset()) if q in idx] or [0])))


# --- the weapon sets, the unique weapons and the classes the game has today ---
SET = dict(firstmark='Steel', museum='Clock', workshop='Spring', buried_sun='Solheart', last_migration='Runner', sleeping_kingdom='Dream', bone_orchard='Bone', borrowed_moon='Moon', seventh_expedition='War', false_heaven='Angel', empty_throne='Royal')
TYPE = dict(sword='Sword', bow='Bow', staff='Staff', daggers='Daggers', hammer='Hammer', catalyst='Catalyst', scythe='Scythe', gauntlets='Gauntlets', flail='Flail', cannon='Cannon', shield='Shield', spear='Spear', greatsword='Greatsword', crossbow='Crossbow', spellbook='Spellbook', throwing='Throwing Weapon', totem='Totem')
OLD = C.HERE.parent.parent / 'wk-work/_before_new_system'  # the game before the new system, for the names of today
sys.path.insert(0, str(OLD / 'tools'))
import reach
FAM = {ns: f for ns, f in reach.every('families') if not f.get('relic') and ns in SET}
def family(w):
    f = FAM.get(w) or dict(name=SET[w], weapons=[dict(type=t, name='') for t in ('sword', 'bow', 'staff', 'daggers', 'hammer', 'catalyst')])
    return f and dict(name=SET[w], was=f['name'], weapons=[dict(name=f'{SET[w]} {TYPE[x["type"]]}', type=x['type'], was=x['name']) for x in f['weapons']])
SETNAME = TYPE | {'throwing': 'Throwing Knives'}
DOES = dict((k.lower(), v) for k, v in re.findall(r'case ([A-Z]+) -> "([^"]+)";', (OLD / 'src/main/java/dev/worldkeepers/combat/Type.java').read_text().split('String text()')[1]))
def arms(w):
    """Every weapon of the set with its recipe. new: today's set does not have this kind."""
    has = {x['type'] for x in (FAM.get(w) or {'weapons': []})['weapons']}; out = []
    for k, cls, r in weapons.weapons(w):
        i = f'{w}:set_{k}'; NAMED[i] = f'{SET[w]} {SETNAME[k]}'
        out.append({a: b for a, b in dict(id=i, name=NAMED[i], cls=cls, second=k in weapons.SECOND, does=DOES[k], best=balance.FOR[k], new=k not in has, r=dict(how=r['how'], ins=r['ins'], grid=r['grid'], key=r['key'])).items() if b})
    return out
NAMED = {}
def uniques(w):
    """The special weapons of a world, each with the one way to get it."""
    out = []
    for x in rare.of(w):
        NAMED[x['id']] = x['name']; used.update(i for i, _ in x.get('wants', []) + x.get('r', {}).get('ins', []))
        out.append({k: v for k, v in dict(id=x['id'], name=x['name'], was=x['was'], kind=x['kind'], type=SETNAME.get(x['kind'], x['kind']), text=x['does'], way=x['way'], where=x['where'], r=x.get('r'), wants=x.get('wants'), says=x.get('says'), rarity=x['rarity'], clazz=x['class'].capitalize()).items() if v})
    return out
def power(w):
    """Damage of the sword and protection of the armor at level 1 to 5, outside of the home world."""
    return {t: [round(v[C.LAYER[w]] * C.TOP ** (s / 4), 1) for s in range(5)] for t, v in (('weapon', C.WEAPON), ('armor', C.ARMOR))}
SK = json.loads((C.HERE.parent / 'src/main/resources/wk_skills.json').read_text())
CLASSES = [dict(name=c['name'], role=balance.ROLE[c['name']], ids=[c['weapons'][0], c['heavy']], line=c['line'], text=c.get('text', ''), color=c.get('color', '#888'), weapons=[TYPE[w] for w in c['weapons']], heavy=SETNAME[c['heavy']], paths=[dict(name=b['name'], habit=b['habit'], skills=[dict(name=t['name'], text=t['text'], cost=t.get('cost', 1)) for t in b['techs']]) for b in c['branches']]) for c in SK['classes']]
TRUNK = [dict(name=t['name'], text=t.get('text', ''), cost=t.get('cost', 1)) for t in SK['trunk']]


out, used = [], set()
for w in C.ORDER:
    if w not in plan.WORLDS: continue
    W = plan.WORLDS[w]; order, at, pat = stages(W); made = {}
    for r in W['recipes']: made.setdefault(r['out'], []).append({k: v for k, v in dict(n=r['n'], how=r['how'], ins=r['ins'], grid=r.get('grid'), key=r.get('key'), steps=r.get('steps'), loops=r.get('loops'), note=r.get('note')).items() if v and not (k == 'n' and v == 1)})
    nodes = []; info = {x['id']: x for x in W['items']}; raw = {x['id']: x for x in W['raws']}
    for i in dict.fromkeys([*raw, *info, *made]):
        x = raw.get(i) or info.get(i) or {}; n = dict(id=i, name=name(i), stage=at(i), color=color(i), kind=x.get('kind') or x.get('type') or 'part', text=x.get('how') or x.get('use') or '', recipes=made.get(i, []), new=x.get('new') or False)
        if i in raw:
            p = next((p for p in W['places'] if p['id'] == x['where']), None); n['where'] = p['name'] if p else x['where']; n['place'] = p['id'] if p else ''; n['need'] = [f'{t[:-1]} {t[-1]}' if t[:-1] in ('tools', 'weapon', 'armor') else name(t) for t in x['need']]
        elif i in run.by:
            k, h, t = run.tree(i); n['cost'] = [[a, int(b)] for a, b in t.most_common()]; used |= set(t)
        nodes.append({k: v for k, v in n.items() if v or k == 'stage' or k == 'where'}); used |= {j for r in made.get(i, []) for j, _ in r['ins']}
    used |= {i for _, _, r in weapons.weapons(w) for i, _ in r['ins']}
    used |= {b for p in W['portals'] for b, _ in p['blocks']} | {l for p in W['portals'] for l in p['light']}
    out.append(dict(id=w, n=W['n'], layer=W['layer'], name=W['name'], was=W['was'], look=W['look'], problem=W['problem'], boss=W['boss'], guide=W['guide'], sky=SKY.get(w, '#7d8b99'), stages=[p['id'] for p in order],
        places=[{k: v for k, v in dict(id=p['id'], name=p['name'], was=p['was'], kind=p['kind'], level=p['level'], inside=p['inside'], boss=p['boss'], trick=p['trick'], need=[t if ':' in t and not t.startswith('beat:') else t for t in p['need']], stage=pat(p['id']), foes=[(C.json.loads((C.HERE / f'mods/have_{w}.json').read_text())['creatures'].get(f, f).split(' | ')[0]) for f in p['foes']]).items() if v or k in ('level', 'stage')} for p in W['places']],
        goals=W['goals'], people=W['people'], quests=W['quests'], family=family(w), weapons=arms(w), uniques=uniques(w), xp=C.XP.get(w, 0), tips=W['tips'], machines=W['machines'], upgrades=W['upgrades'], gearset=W['gearset'], power=power(w), dig=C.DIG[W['layer']], portals=[dict(p, light=p['light']) for p in W['portals']], nodes=nodes))
bad = {e.split(':')[0] for e in run.errors}
gates = []
for g, G in plan.GATES.items():
    made = {r['out']: {k: r[k] for k in ('how', 'ins', 'grid', 'key')} for r in G['recipes']}; used |= {i for r in G['recipes'] for i, _ in r['ins']} | {b for p in G['portals'] for b, _ in p['blocks']}
    gates.append(dict(id=g, layer=G['layer'], name=G['name'], look=G['look'], problem=G['problem'], sky='#7d8b99', portals=G['portals'], quests=G['quests'], upgrades=[], places=[], nodes=[dict(id=x['id'], name=x['name'], text=x['use'], kind=x['type'], stage=0, color=color(x['id']), new=True, recipes=[made[x['id']]]) for x in G['items']]))


# --- docs/new-system.md: the table of the worlds comes from the plan, and the page shows the whole text as a tab ---
def worlds_table():
    rows = ['| World | Final boss | Set | What you scavenge |', '| --- | --- | --- | --- |']
    for w, W in plan.WORLDS.items():
        found = '. '.join(f'{x["name"]} ({next(p["name"] for p in W["places"] if p["id"] == x["where"])})' for x in W['raws'] if x['kind'] == 'scavenge')
        rows.append(f'| {W["n"]}. {W["name"]} | {W["boss"]} | {W["gearset"]["name"]} | {found or "nothing, only gathering"} |')
    n = lambda k: sum(len(W[k]) for W in [*plan.WORLDS.values(), *plan.GATES.values()])
    return '\n'.join(rows + ['', f'All together: {n("raws")} things to get, {n("recipes") + sum(len(weapons.weapons(w)) - 1 + sum('r' in x for x in rare.of(w)) for w in plan.WORLDS)} recipes, {n("quests")} quests, {n("people")} people.'])
def stop_table():
    return '\n'.join(['| World | Its Waystations | What they do there besides |', '| --- | --- | --- |'] + [f'| {W["n"]}. {W["name"]} | **{travel.STOPS[w][0]}.** {travel.STOPS[w][1]} | {travel.STOPS[w][2]} |' for w, W in plan.WORLDS.items()])
def coin_table():
    rows = ['| World | You earn about | One pull costs | Who sells materials | Who has the gacha |', '| --- | --- | --- | --- | --- |']
    for w, W in plan.WORLDS.items():
        who = {p['id']: p['name'] for p in W['people']}; rows.append(f'| {W["n"]}. {W["name"]} | {coins.text(sum(b for _, b in coins.income(w)))} | {coins.text(coins.copper(coins.BANNERS[0][1], w))} | {", ".join(who[p] for p in coins.SHOPS[w])} | {coins.LUCKY[w][0]} |')
    return '\n'.join(rows)
def rare_table():
    rows = ['| World | Special weapons, and how you get them |', '| --- | --- |']
    for w, W in plan.WORLDS.items():
        at = {p['id']: p['name'] for p in W['places']}; boss = {p['id']: p['boss'] for p in W['places']}; who = {p['id']: p['name'] for p in W['people']}; by = {q['id']: who[q['by']] for q in W['quests']}
        how = dict(boss=lambda x: boss[x['where']], chest=lambda x: 'chest, ' + at[x['where']], craft=lambda x: 'crafted', quest=lambda x: f'quest from {by[x["where"]]}', trade=lambda x: f'trade with {who[x["where"]]}')
        rows.append(f'| {W["n"]}. {W["name"]} | ' + '. '.join(f'**{x["name"]}** ({how[x["way"]](x)})' for x in rare.of(w)) + ' |')
    return '\n'.join(rows)
def enchant_table():
    rows = ['| World | Special enchantments of this world, and where a free book lies |', '| --- | --- |']
    for w, W in plan.WORLDS.items(): rows.append(f'| {W["n"]}. {W["name"]} | ' + '. '.join(f'**{e["name"]}** ({next(p["name"] for p in W["places"] if p["id"] == e["place"])})' for e in enchants.of(w)) + ' |')
    return '\n'.join(rows)
def html(md):
    """The little Markdown the document uses: headings, lists, tables, bold, code and links."""
    esc = lambda s: s.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')
    line = lambda s: re.sub(r'(https://\S+)', r'<a href="\1">\1</a>', re.sub(r'`([^`]+)`', r'<code>\1</code>', re.sub(r'\*\*(.+?)\*\*', r'<b>\1</b>', esc(s))))
    got, open_ = [], ''
    def shut(to=''):
        nonlocal open_
        if open_ != to: got.append({'ul': '</ul>', 'ol': '</ol>', 'table': '</tbody></table>', '': ''}[open_] + {'ul': '<ul>', 'ol': '<ol>', 'table': '<table>', '': ''}[to]); open_ = to; return True
    for s in md.split('\n'):
        if s.startswith('<!--') or not s.strip(): shut() if not s.strip() else None; continue
        if m := re.match(r'(#+) (.*)', s): shut(); h = min(len(m[1]) + 1, 4); got.append(f'<h{h}>{line(m[2])}</h{h}>')
        elif s.startswith('- '): shut('ul'); got.append(f'<li>{line(s[2:])}</li>')
        elif m := re.match(r'\d+\. (.*)', s): shut('ol'); got.append(f'<li>{line(m[1])}</li>')
        elif s.startswith('|'):
            cells = [line(c.strip()) for c in s.strip('|').split('|')]; new = shut('table')
            if new: got.append('<thead><tr>' + ''.join(f'<th>{c}</th>' for c in cells) + '</tr></thead><tbody>')
            elif not set(s) <= set('|- '): got.append('<tr>' + ''.join(f'<td>{c}</td>' for c in cells) + '</tr>')
        else: shut(); got.append(f'<p>{line(s)}</p>')
    shut(); return ''.join(got)
DOC = C.HERE.parent / 'docs/new-system.md'
text = re.sub(r'(<!-- worlds -->\n).*?(<!-- /worlds -->)', lambda m: m[1] + worlds_table() + '\n' + m[2], DOC.read_text(), flags=re.S)
text = re.sub(r'(<!-- stops -->\n).*?(<!-- /stops -->)', lambda m: m[1] + stop_table() + '\n' + m[2], text, flags=re.S)
text = re.sub(r'(<!-- coins -->\n).*?(<!-- /coins -->)', lambda m: m[1] + coin_table() + '\n' + m[2], text, flags=re.S)
text = re.sub(r'(<!-- rare -->\n).*?(<!-- /rare -->)', lambda m: m[1] + rare_table() + '\n' + m[2], text, flags=re.S)
text = re.sub(r'(<!-- enchants -->\n).*?(<!-- /enchants -->)', lambda m: m[1] + enchant_table() + '\n' + m[2], text, flags=re.S); 
text = re.sub(r'(<!-- explore -->\n).*?(<!-- /explore -->)', lambda m: m[1] + ''.join(f'- World {W["n"]}, {W["gearset"]["name"]} Set: {W["gearset"]["explore"]}\n' for W in plan.WORLDS.values() if W['gearset'].get('explore')) + m[2], text, flags=re.S); DOC.write_text(text)
NAME_OF = {k: SETNAME[k] for k in enchants.WEAPONS}
ART = OLD / 'src/main/generated/assets'
def picture(k):
    """The game's own picture of a kind of item, for the menu one can try on the page. mods/icons: weapons and tools drawn from their 3D models."""
    for p in (C.HERE / f'mods/icons/{k}.png', ART / f'firstmark/textures/item/gate_road_medium_{k}.png'):
        if p.exists(): return 'data:image/png;base64,' + base64.b64encode(p.read_bytes()).decode()
    sys.exit(f'no picture for {k}')
ICONS = {k: picture(k) for k in (*enchants.WEAPONS, *(g for g in enchants.GEAR if g != 'shield'), 'shield', 'bookshelf')}
def farm_more(tool, more): return '' if not more else f'{more[0]} times before you refill, {more[1]}% chance to grow each time' if tool == 'Watering Can' else f'{more[0]} crops every two seconds'
FARM = dict(steps=[dict(name=n, does=d, steps=[dict(world=w, id=farming.full(w, i), area=farming.AREA(r), more=farm_more(n, more)) for w, i, r, more in s]) for n, d, s in farming.STEPS], also=[farming.full(w, i) for w, i in farming.ALSO])
coins.check(run, C.EXPORT, rare)  # counts what the gathering of each world would cost
def coin_world(w):
    W = plan.WORLDS[w]; who = coins.LUCKY[w]
    return dict(earn=coins.income(w), share=W['coins']['share'], purse=coins.copper(coins.PURSE, w), quest={q['id']: coins.quest(w, q) for q in W['quests']}, chest=coins.copper(coins.CHEST, w), found=coins.copper(coins.FOUND, w), mini=[coins.copper(x, w) for x in (coins.MINI, coins.MINI_AGAIN)], boss=[coins.copper(x, w) for x in (coins.BOSS, coins.BOSS_AGAIN)],
        shops=[[p, rows] for p, rows in coins.shop(w)], lucky=dict(name=who[0], where=who[1], says=who[2]), banners=[dict(name=b['name'], price=b['price'], ten=b['price'] * coins.TEN, rows=[r[:3] for r in b['rows']], average=b['average']) for b in coins.banners(run, C.EXPORT, w, name)])
COINS = dict(sell=round(coins.SELL * 100), lost=coins.LOST, sure=coins.SURE, picked=coins.PICKED, light=coins.LIGHT, gate={g: coins.copper(5, next(v for v in C.ORDER if C.LAYER[v] == G['layer'] - .5)) for g, G in plan.GATES.items()}, worlds={w: coin_world(w) for w in plan.WORLDS})
used |= {i for w in COINS['worlds'].values() for _, rows in w['shops'] for i, *_ in rows}
def pieces(metal):
    a = {w: loot.shares(run, w, metal) for w in plan.WORLDS}; a['all'] = sum(a.values(), collections.Counter())
    return {w: [round(100 * v / sum(s.values())) for v in (s['mine'], s['dungeon'] + s['search'])] for w, s in a.items()}
LOOT = dict(worlds={w: {d: [[[i, n] for i, n in p.items()] for p in ps] for d, ps in loot.spoils(run, w).items()} for w in plan.WORLDS}, share=pieces(True))
data = dict(loot=LOOT, travel=dict(stops={w: dict(zip(('name', 'look', 'extra'), s)) for w, s in travel.STOPS.items()}, stones=travel.STONES, gliders=[[i, where] for i, where, _ in travel.GLIDERS], safe=travel.SAFE, hold=travel.HOLD, rest=travel.REST), coins=COINS, farm=FARM, storage=dict(first=storage.FIRST, wood=storage.WOOD, chests=[[f'{w}:{i}', n] for w, i, _, n in storage.CHESTS], steps=[[f'{w}:{i}', *size] for w, i, _, *size in storage.STEPS], toms=[dict(world=w, does=d, main=[f'toms_storage:{i}' for i in a], more=[f'toms_storage:{i}' for i in b]) for w, d, a, b in storage.TOMS]), enchant=dict(basic=[dict(name=b[0], on=enchants.on_text(b[1]), kinds=b[1], levels=b[2], gives=b[3], ours=len(b) > 4) for b in enchants.BASIC], worlds={w: enchants.of(w) for w in plan.WORLDS}, price=enchants.PRICE, apart=enchants.APART, shelves=enchants.SHELVES, town=enchants.TOWN, icons=ICONS, cut=[[enchants.NEO[i][0], why] for i, why in enchants.CUT.items()], kinds=NAME_OF), balance={n: balance.numbers(n) for n in ('today', 'after')}, home=C.HOME, near=C.NEAR, far=C.FAR, decided=html(text), classes=CLASSES, trunk=TRUNK, gates=gates, worlds=out, names={i: name(i) for i in used} | NAMED, colors={i: color(i) for i in used} | {i: color(i.split(':')[0] + ':set_weapon') for i in NAMED}, open=sorted(bad), exports=C.EXPORT)
for i, n in data['names'].items():  # what only the content files know, like the meats
    f = GEN.parent / f'assets/{i.split(":")[0]}/lang/en_us.json'
    if i == n and f.exists(): data['names'][i] = json.loads(f.read_text()).get('item.' + i.replace(':', '.'), n)
    if data['names'][i] == i: data['names'][i] = i.split(':')[-1].replace('_', ' ').title()
to = Path(sys.argv[1]) if len(sys.argv) > 1 else C.HERE.parent / 'build/questmap/plan.json'
dump = lambda v: json.dumps(v, ensure_ascii=False, separators=(',', ':'))
to.write_text('{' + ',\n'.join(f'"{k}":' + ('[\n' + ',\n'.join(map(dump, v)) + '\n]' if k == 'worlds' else dump(v)) for k, v in data.items()) + '}\n')
print(to, to.stat().st_size // 1024, 'KB', [(x['name'], len(x['nodes']), [p for p in x['stages']]) for x in out], 'with errors:', sorted(bad))
