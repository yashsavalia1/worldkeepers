"""plan.py   the words a world is written in. One file per world in worlds/, see RULES.md and worlds/w01_firstmark.py."""
import json, re
from pathlib import Path
HERE = Path(__file__).resolve().parent
WORLDS, GATES, cur = {}, {}, None
ALIAS = {'mc': 'minecraft', 'fd': 'farmersdelight', 'farm': 'tonifarming', 'toms': 'toms_storage'}


def full(i):
    """'mc:coal*2' -> 'minecraft:coal', 'steel' -> '<this world>:steel'"""
    i = i.split('*')[0].strip()
    if ':' in i: ns, x = i.split(':'); return f'{ALIAS.get(ns, ns)}:{x}'
    return f'{cur["id"]}:{i}'
def num(i): m = re.search(r'\*\s*(\d+)', i); return int(m[1]) if m else 1
def needs(s): return [t if re.fullmatch(r'(weapon|armor)[1-5]|tools[123]|beat:\w+', t) else full(t) for t in re.split(r'[,\s]+', s.strip()) if t]


def world(id, n, layer, name, look, problem, boss, guide, was=''):
    global cur
    cur = WORLDS[id] = dict(id=id, n=n, layer=layer, name=name, was=was, look=look, problem=problem, boss=boss, guide=guide, places=[], raws=[], items=[], recipes=[], upgrades=[], styles=[], machines=[], portals=[], goals=[], tips=[], people=[], quests=[], gearset=None)


def gate(id, after, name, look, problem):
    """A portal between two groups of worlds, built from pieces of all three worlds of the layer `after`. Then item(), craft(), portal() and one quest()."""
    global cur
    cur = GATES[id] = dict(id=id, n=0, layer=after + .5, name=name, was='', look=look, problem=problem, boss='', guide='', places=[], raws=[], items=[], recipes=[], upgrades=[], styles=[], machines=[], portals=[], goals=[], tips=[], people=[], quests=[], gearset=None)


def place(id, name, kind, level, foes, inside, need='', boss='', trick='', was=''):
    """kind: town, small, dungeon, boss. level: which level of this world's set one should have, 1 to 5. need: what opens it. boss: name of the (mini)boss, trick: how to beat it in one sentence."""
    cur['places'].append(dict(id=id, name=name, kind=kind, level=level, foes=foes, inside=inside, need=needs(need), boss=boss, trick=trick, was=was))


def raw(id, name, kind, how, where='', need='', new=False):
    """What one gets without crafting. kind: ore, crop, plant, fish, drop, scavenge, loot, miniboss, boss, common. where: a place id, or words. scavenge, loot, miniboss and boss need a place id.
    scavenge: searched for in wrecks, heaps, crates and ruins, in a small place or in a dungeon. loot: in the chests of a dungeon."""
    cur['raws'].append(dict(id=full(id), name=name, kind=kind, how=how, where=where, need=needs(need), new=new))


def item(id, name, use, type='part', new=False):
    """What one makes. type: part, block, gear, food, key, machine, summon, farm, storage."""
    cur['items'].append(dict(id=full(id), name=name, use=use, type=type, new=new))


def batch(id):
    """How many of it one crafts at once in the game. The plan counts such a batch as one: an upgrade for each of the four tools or pieces of armor."""
    return 4 if re.search(r':(tools_kit|armor_up)_\d$', id) else 1
def _add(out, how, ins, **more): cur['recipes'].append(dict(out=full(out), n=num(out), how=how, ins=ins, **more))
def craft(out, rows, note='', **key):
    """Shaped, in the grid: craft('horn*2', 'AB /CDA', A='steel', B='mc:string', ...). Rows by '/', a space is empty."""
    grid = rows.split('/'); assert len(grid) <= 3 and all(len(r) <= 3 for r in grid), f'{out}: the grid is 3 by 3 at most, for more use big()'
    _shaped(out, 'craft', grid, key, note)
def big(out, rows, note='', **key):
    """Shaped, in Mechanical Crafters, up to 9 by 9."""
    _shaped(out, 'bigcraft', rows.split('/'), key, note)
def _shaped(out, how, grid, key, note):
    seen = {}
    for r in grid:
        for c in r:
            if c != ' ': assert c in key, f'{out}: no meaning for {c!r}'; seen[c] = seen.get(c, 0) + 1
    assert set(key) == set(seen), f'{out}: {set(key) - set(seen)} is not in the grid'
    _add(out, how, [[full(key[c]), n] for c, n in seen.items()], grid=grid, key={c: full(v) for c, v in key.items()}, **({'note': note} if note else {}))
def loose(out, *ins, note=''):
    """Shapeless, by hand or in the grid."""
    _add(out, 'loose', [[full(i), num(i)] for i in ins], **({'note': note} if note else {}))
def make(how, out, *ins, note=''):
    """By a machine or fire: smelt, blast, smoke, cut, cook, mill, press, wash, mix, compact, heat, saw, fill, drain, deploy, haunt, polish, crush, superheat."""
    _add(out, how, [[full(i), num(i)] for i in ins], **({'note': note} if note else {}))
def assembly(out, base, *steps, loops=1, note=''):
    """Sequenced assembly: assembly('gear', 'steel_sheet', 'deploy mc:clock', 'press', 'fill create:honey', loops=3)."""
    ins = {full(base): num(base)}
    for s in steps:
        for w in s.split(' ')[1:]: ins[full(w)] = ins.get(full(w), 0) + num(w) * loops
    _add(out, 'assembly', [[k, v] for k, v in ins.items()], steps=[[s.split(' ')[0], *(full(w) for w in s.split(' ')[1:])] for s in steps], loops=loops, **({'note': note} if note else {}))


def upgrade(track, step, id, gives):
    """tools: step 1, 2, 3. weapon and armor: step 2, 3, 4, 5, as level 1 is the set itself. id: an item() with a recipe. gives: what is better now, besides the strength."""
    cur['upgrades'].append(dict(track=track, step=step, id=full(id), gives=gives))
def style(track, id, name, gives):
    """Old. check.py says so: the powers belong to gearset()."""
    cur['styles'].append(dict(track=track, id=full(id), name=name, gives=gives))
def gearset(name, weapon, armor, home, was='', explore=''):
    """The weapon and armor set of this world. name: one plain word ('Solheart'). weapon: what its weapons do. armor: what wearing all four pieces does. home: which creatures and dangers of this world it is made for. explore: how armor and tools help to get around in this world.
    Its pieces are the items set_weapon, set_helmet, set_chest, set_legs and set_boots, type gear, each with a recipe."""
    cur['gearset'] = dict(name=name, weapon=weapon, armor=armor, home=home, was=was, explore=explore)
def machine(how, block, text):
    """A way of making things that is new in this world, with the block that does it. The block needs a recipe with something of this world in it."""
    cur['machines'].append(dict(how=how, id=full(block), text=text))
def portal(name, to, rows, light, how, **key):
    """The front view of the frame, rows by '/'. '.' is air. light: the item it is opened with."""
    grid = rows.split('/'); n = {}
    for r in grid:
        for c in r:
            if c not in '. ': assert c in key, f'portal {name}: no meaning for {c!r}'; n[c] = n.get(c, 0) + 1
    cur['portals'].append(dict(name=name, to=to, grid=grid, key={c: full(v) for c, v in key.items()}, blocks=[[full(key[c]), k] for c, k in n.items()], light=[full(l) for l in ([light] if isinstance(light, str) else light)], how=how))
def goal(text, done):
    """One line of the journal, in order. done: the item made or found, 'beat:<place>', or 'weapon1' and so on."""
    cur['goals'].append(dict(text=text, done=needs(done)))
def person(id, name, job, where, was=''):
    """Somebody who gives quests. where: a place a player finds at once."""
    cur['people'].append(dict(id=id, name=name, job=job, where=where, was=was))
def quest(id, name, by, says, tasks, xp, gives='', kind='main', points=0):
    """kind: main, side or class. says: one to three short sentences of the person. tasks: [('what to do', 'done tokens or nothing'), ...], never only "talk to". points: skill points."""
    cur['quests'].append(dict(id=id, name=name, by=by, says=says, tasks=[dict(text=t, done=needs(d)) for t, d in tasks], xp=xp, gives=gives, kind=kind, points=points))
def tip(text):
    """How the world itself shows something, without a popup."""
    cur['tips'].append(text)
