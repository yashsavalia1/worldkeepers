#!/usr/bin/env python3
"""check.py [world ...]   can everything in the plan be made, in order, without grinding? No name: all worlds that exist. Exit 1 with errors.
check.py cost <id>       all raw things that go into one item"""
import collections, importlib.util, json, sys
from pathlib import Path
HERE = Path(__file__).resolve().parent; sys.path.insert(0, str(HERE))
import coins, enchants, farming, loot, plan, rare, storage, travel, weapons
ORDER = ['firstmark', 'museum', 'workshop', 'buried_sun', 'last_migration', 'sleeping_kingdom', 'bone_orchard', 'borrowed_moon', 'seventh_expedition', 'false_heaven', 'empty_throne']
LAYER = dict(firstmark=1, museum=2, workshop=3, buried_sun=4, last_migration=4, sleeping_kingdom=4, bone_orchard=5, borrowed_moon=5, seventh_expedition=5, false_heaven=6, empty_throne=7, gate4=4.5, gate5=5.5)
def same(w): return [v for v in ORDER if LAYER[v] == LAYER[w] and v != w]
def leads(w):
    """Worlds the portal of w leads to. Out of a group of three nobody goes alone, the shared portal is in worlds/x_gates.py."""
    return [] if same(w) else [v for v in ORDER if LAYER[v] == LAYER[w] + 1]
def way_out(w, W):
    """What one makes in w to get on: [(block, how many)] and the keys or the seal."""
    return ([(f'{w}:gate_stone', 4)], [f'{w}:gate_seal']) if same(w) else (W['portals'][0]['blocks'], [p['light'][0] for p in W['portals']]) if W['portals'] else ([], [])
# Strength of a set at level 1, by layer. Every level is an eighth more, level 5 is 1.6 times level 1. HOME is its strength in its own world, half of that in later worlds and the others of its group.
HOME, TOP = 1.3, 1.6
# Dungeons are generated on a grid with cells of this many blocks. Usual and longest way to the next one of a kind, from notes/grid.py.
CELL, NEAR, FAR = 224, 190, 460
WEAPON = {1: 6, 2: 9, 3: 14, 4: 21, 5: 32, 6: 49, 7: 74}
ARMOR = {1: 10, 2: 15, 3: 23, 4: 35, 5: 53, 6: 82, 7: 124}
# How fast the tools of a world dig, by layer. Iron is 6, diamond 8. These are the seven steps the game has today (ToolItem.SPEED).
DIG = {1: 6, 2: 8, 3: 10.5, 4: 13.5, 5: 17, 6: 22, 7: 28}
SETPARTS = ('set_weapon', 'set_helmet', 'set_chest', 'set_legs', 'set_boots')
# Which world teaches which way of making things, and with which block.
MACH = dict(mill='firstmark', cut='firstmark', cook='firstmark', press='museum', wash='museum', mix='workshop', compact='workshop', heat='workshop', saw='workshop', bigcraft='workshop', fill='buried_sun', drain='buried_sun', deploy='last_migration', haunt='sleeping_kingdom', polish='sleeping_kingdom', crush='bone_orchard', superheat='borrowed_moon', assembly='seventh_expedition')
FREE = ('craft', 'loose', 'smelt', 'blast', 'smoke')
# Parts of Create with their own usual recipes: from which layer they can be had.
STD = {1: 'andesite_alloy shaft cogwheel large_cogwheel water_wheel large_water_wheel hand_crank gearbox belt_connector chute wheat_flour dough raw_zinc zinc_ingot zinc_nugget copper_nugget andesite_casing wooden_bracket wrench goggles super_glue white_sail windmill_bearing sand_paper',
       2: 'iron_sheet copper_sheet golden_sheet depot andesite_funnel copper_casing fluid_pipe crushed_raw_iron crushed_raw_copper crushed_raw_zinc clutch gearshift nozzle encased_chain_drive',
       3: 'brass_ingot brass_nugget brass_sheet brass_casing basin electron_tube rose_quartz polished_rose_quartz brass_hand brass_funnel whisk propeller mechanical_bearing mechanical_piston linear_chassis fluid_tank mechanical_pump cardboard',
       4.4: 'mechanical_drill mechanical_harvester mechanical_plough cart_assembler builders_tea chocolate honey steam_whistle cinder_flour', 5.4: 'precision_mechanism sturdy_sheet powdered_obsidian blaze_cake_base track mechanical_arm rotation_speed_controller flywheel'}
# What every later layer may count on. id: plain name
EXPORT = {'firstmark': {'firstmark_steel': 'Firstmark Steel', 'signal_crystal': 'Signal Crystal', 'waystone_chip': 'Road Core'}, 'museum': {'afterbrass': 'Clock Brass', 'sea_amber': 'Sea Amber', 'stopped_minute': 'Clock Core'},
          'workshop': {'tacksteel': 'Tack Steel', 'graphite': 'Graphite', 'master_rivet': 'Workshop Core'}, 'buried_sun': {'embersteel': 'Embersteel', 'frost_quartz': 'Frost Quartz', 'solar_core': 'Solar Core'},
          'last_migration': {'treadwool': 'Walker Wool', 'wheel_iron': 'Wheel Iron', 'milestone': 'Walker Core'}, 'sleeping_kingdom': {'dreamweave': 'Dream Cloth', 'dream_silver': 'Dream Silver', 'wink': 'Dream Core'},
          'bone_orchard': {'giantiron_ingot': 'Giant Iron', 'bone_amber': 'Bone Amber', 'wishbone': 'Bone Core'}, 'borrowed_moon': {'staple_iron': 'Moon Iron', 'moonstone': 'Moonstone', 'lunar_fragment': 'Moon Core'},
          'seventh_expedition': {'proofsteel': 'War Steel', 'battle_sulfur': 'Battle Sulfur', 'hard_lesson': 'War Core'}, 'false_heaven': {'bell_metal': 'Bell Metal', 'sky_gold': 'Sky Gold', 'held_breath': 'Sky Core'}, 'empty_throne': {'gilt_lead': 'Royal Gold', 'crown_ruby': 'Crown Ruby', 'seal_of_office': 'Crown Core'}}
BAN = 'blaze_rod blaze_powder netherite_ingot netherite_scrap ghast_tear shulker_shell nether_star dragon_breath ender_pearl ender_eye elytra nether_wart glowstone_dust glowstone magma_cream end_stone chorus_fruit soul_sand soul_soil quartz wither_skeleton_skull'.split()
# Player experience a world gives in all, so that the end of the pack is level 40. Quests pay about 85% of it, fights the rest.
XP = dict(firstmark=440, museum=760, workshop=1080, buried_sun=1200, last_migration=1200, sleeping_kingdom=1200, bone_orchard=1740, borrowed_moon=1740, seventh_expedition=1740, false_heaven=2840, empty_throne=4000)
NAMES = {}
for m in ('minecraft', 'create', 'farmersdelight', 'tide', 'tonifarming', 'toms_storage'): NAMES |= {f'{m}:{k}': v for k, v in json.loads((HERE / f'mods/{m}.json').read_text()).items()}
NAMES['minecraft:quartz'] = 'Quartz'
HAVE_IDS = [w for w in ORDER if not w.startswith('gate')]
HAVE = {}
for w in ORDER:
    p = HERE / f'mods/have_{w}.json'
    if p.exists(): h = json.loads(p.read_text()); HAVE |= {f'{w}:{k}': v for s in ('items', 'blocks', 'fish', 'accessories') for k, v in ((k, v['name'] if isinstance(v, dict) else v) for k, v in h[s].items())}


def load(only=()):
    """A file somebody else is just working on does not stop the check of your own world."""
    for p in sorted((HERE / 'worlds').glob('*.py')):
        s = importlib.util.spec_from_file_location(p.stem, p); m = importlib.util.module_from_spec(s)
        try: s.loader.exec_module(m)
        except Exception as x:
            if not only or any(o in p.stem for o in only): raise
            print(f'  ({p.stem} cannot be read at the moment, left out)'); plan.WORLDS.pop(p.stem.split('_', 1)[1], None)
    return plan.WORLDS


def name(i, W=None):
    ns = i.split(':')[0]; w = plan.WORLDS.get(ns)
    for x in [x for v in [*plan.WORLDS.values(), *plan.GATES.values()] for x in v['raws'] + v['items']]:
        if x['id'] == i: return x['name']
    return EXPORT.get(ns, {}).get(i.split(':')[1]) or NAMES.get(i) or HAVE.get(i) or i


class Run:
    """Plays through the plan: what can be had, by what, and in which round."""
    def __init__(self, upto=None):
        self.got, self.open, self.up, self.by, self.errors, self.warns, self.kind = {}, {}, set(), {}, [], [], {}
        self.round = 0; self.home = {}
        for w in ORDER:
            if w not in plan.WORLDS:
                for k in EXPORT.get(w, {}): self.got[f'{w}:{k}'] = 0
                continue
            self.world(plan.WORLDS[w], w)
            if w == upto: break
            for g in plan.GATES.values():
                if same(w) and w == [v for v in ORDER if LAYER[v] == g['layer'] - .5][-1]: self.gate(g)

    def mach(self, how, w):
        if how in FREE: return True
        home = MACH[how]
        if home not in LAYER: return False
        if LAYER[home] < LAYER[w]: return True
        return home == w and any(m['how'] == how and m['id'] in self.got for m in plan.WORLDS[w]['machines'])

    def outside(self, i, w):
        """Things of other mods and of Minecraft that nobody here makes."""
        ns, x = i.split(':'); W = plan.WORLDS.get(w) or plan.GATES[w]; made = {r['out'] for r in W['recipes']} | {r['id'] for r in W['raws']}
        if i in made: return False
        if ns == 'minecraft': return i in NAMES and x not in BAN
        if ns == 'farmersdelight': return i in NAMES
        if ns == 'create': return any(x in v.split() for k, v in STD.items() if k <= LAYER[w])
        return ns == 'tide' and i in NAMES and not x.endswith('fishing_rod') and LAYER[w] >= 1

    def other(self, i, w):
        """Only to be had in another world of the same group. One may not have been there yet."""
        return self.home.get(i) in same(w) if w in ORDER else False
    def has(self, i, w): return i in self.got and not self.other(i, w) or self.outside(i, w)
    def ok(self, need, w): return all((t in self.up) if t[:-1] in ('weapon', 'armor', 'tools') else (self.open.get(t[5:]) is not None) if t.startswith('beat:') else self.has(t, w) for t in need)

    def world(self, W, w):
        e = lambda s: self.errors.append(f'{w}: {s}'); self.up = set(); self.open = {}; places = {p['id']: p for p in W['places']}; todo = True
        gates = {p['id'] for p in W['places']}
        while todo:
            todo = False; self.round += 1
            for p in W['places']:
                if p['id'] not in self.open and self.ok(p['need'], w): self.open[p['id']] = self.round; todo = True
            for x in W['raws']:
                if x['id'] in self.got and x['id'] in self.kind and not self.other(x['id'], w): continue
                if x['where'] in gates and x['where'] not in self.open or not self.ok(x['need'], w): continue
                self.got.setdefault(x['id'], self.round); self.home[x['id']] = w; self.kind[x['id']] = x['kind']; todo = True
            for r in W['recipes']:
                if r['out'] in self.by and not self.other(r['out'], w) or not self.mach(r['how'], w) or not all(self.has(i, w) for i, _ in r['ins']): continue
                if r['how'] == 'assembly' and not all(s[0] == 'press' or self.mach(s[0], w) for s in r['steps']): continue
                self.got.setdefault(r['out'], self.round); self.home[r['out']] = w; self.by[r['out']] = r; todo = True
            for u in W['upgrades']:
                t = f'{u["track"]}{u["step"]}'
                for k, ps in (('weapon1', SETPARTS[:1]), ('armor1', SETPARTS[1:])):
                    if k not in self.up and all(f'{w}:{p}' in self.got for p in ps): self.up.add(k); todo = True
                if t not in self.up and u['id'] in self.got and (u['step'] == 1 or f'{u["track"]}{u["step"] - 1}' in self.up): self.up.add(t); todo = True
        # --- what is wrong
        for p in W['places']:
            if p['id'] not in self.open: e(f'place {p["id"]} never opens, it needs {[t for t in p["need"] if not self.ok([t], w)]}')
        for x in W['raws']:
            if x['id'] not in self.got: e(f'raw {x["id"]} is never reached')
            if x['kind'] in ('scavenge', 'loot', 'miniboss', 'boss') and x['where'] not in places: e(f'raw {x["id"]}: {x["kind"]} needs a place id in where, not {x["where"]!r}')
        done = set()
        for r in W['recipes']:
            miss = [i for i, _ in r['ins'] if not self.has(i, w)]
            if miss: e(f'recipe for {r["out"]} ({r["how"]}): cannot get {miss}')
            elif not self.mach(r['how'], w): e(f'recipe for {r["out"]}: "{r["how"]}" belongs to {MACH.get(r["how"])}, not known yet here')
            if r['how'] not in FREE and r['how'] not in MACH: e(f'recipe for {r["out"]}: no such way to make things: {r["how"]}')
            for i, n in r['ins']:
                if n > 9 and r['how'] != 'bigcraft': self.warns.append(f'{w}: {r["out"]} asks for {n} {name(i)}, that is grinding')
            if (r['out'], r['how'], json.dumps(r['ins'])) in done: e(f'recipe for {r["out"]} stands twice')
            done.add((r['out'], r['how'], json.dumps(r['ins'])))
        defs = collections.Counter(x['id'] for x in W['raws'] + W['items'])
        for i, n in defs.items():
            if n > 1: e(f'{i} is defined {n} times')
        for x in W['raws'] + W['items']:
            i = x['id']; ns = i.split(':')[0]; real = i in HAVE or i in NAMES
            if x['new'] and real: e(f'{i} exists already ({HAVE.get(i) or NAMES.get(i)}), leave new=True away or take another id')
            if not x['new'] and not real: e(f'{i} does not exist: a typo, or it needs new=True')
        for x in W['items']:
            if x['id'] not in {r['out'] for r in W['recipes']}: e(f'item {x["id"]} has no recipe')
        for r in W['recipes']:
            if r['out'].split(':')[0] == w and r['out'] not in defs: e(f'{r["out"]} is made but has no item() with a plain name')
        used = {i for r in W['recipes'] for i, _ in r['ins']} | {t for p in W['places'] for t in p['need']} | {t for x in W['raws'] for t in x['need']} | {b for p in W['portals'] for b, _ in p['blocks']} | {l for p in W['portals'] for l in p['light']} | {u['id'] for u in W['upgrades']} | {f'{w}:{p}' for p in SETPARTS} | {m['id'] for m in W['machines']}
        out = {f'{w}:{k}' for k in [*EXPORT.get(w, {}), *(('gate_stone', 'gate_seal') if same(w) else ())]}
        for x in W['raws'] + W['items']:
            if x['id'] not in used and x['id'] not in out and x.get('type') not in ('gear', 'food', 'summon', 'machine', 'farm', 'storage'): e(f'{x["id"]} ({x["name"]}) is good for nothing, use it or drop it')
        for i in EXPORT.get(w, {}):
            if f'{w}:{i}' not in self.got or f'{w}:{i}' not in defs: e(f'{w}:{i} ({EXPORT[w][i]}) has to come out of this world')
            elif next(x['name'] for x in W['raws'] + W['items'] if x['id'] == f'{w}:{i}') != EXPORT[w][i]: e(f'{w}:{i} is called {EXPORT[w][i]!r} everywhere')
        if same(w):
            for i in ('gate_stone', 'gate_seal'):
                if f'{w}:{i}' not in self.got: e(f'{i} has to come out of this world, for the shared portal')
            if not (W['gearset'] or {}).get('explore'): e('gearset(explore=...) is missing: how armor and tools help to get around in this world')
        if [p['to'] for p in W['portals']] != leads(w): e(f'the portals lead to {[p["to"] for p in W["portals"]]} and not to {leads(w)}')
        if len({json.dumps(p['grid']) + p['name'] for p in W['portals']}) > 1: e('several portals. It has to be one frame with several keys')
        if W['styles']: e('style() is gone, the powers belong to gearset() now')
        if not W['gearset']: e('no gearset()')
        for p in SETPARTS:
            if f'{w}:{p}' not in self.got: e(f'{p} is missing: an item of type gear with a recipe')
        for h, home in MACH.items():
            if home == w and not any(m['how'] == h for m in W['machines']): e(f'this world has to teach "{h}": machine({h!r}, ...)')
        for m in W['machines']:
            if MACH.get(m['how']) != w: e(f'"{m["how"]}" is taught by {MACH.get(m["how"])}')
            elif not any(i.split(':')[0] == w for i, _ in (self.by.get(m['id']) or {'ins': []})['ins']) and w != 'firstmark': e(f'{m["id"]} needs a recipe with something of this world in it')
        self.levels(W, w, e)
        self.weapons(W, w, e)
        bosses = [p for p in W['places'] if p['kind'] == 'boss']; dung = [p for p in W['places'] if p['kind'] == 'dungeon']
        if len(bosses) != 1: e(f'{len(bosses)} boss places instead of 1')
        for p in dung + bosses:
            if p['level'] not in ((5,) if p['kind'] == 'boss' else (1, 2, 3, 4)): e(f'place {p["id"]}: level {p["level"]}. It says which level of the set of THIS world one should have: dungeons 1 to 4, the final boss 5')
        if not 2 <= len(dung) <= 3: e(f'{len(dung)} dungeons, two or three are asked for')
        if W['quests']: self.quests(W, w, e)
        elif not 6 <= len(W['goals']) <= 10: e(f'{len(W["goals"])} goals, 6 to 10 are asked for')
        for g in W['goals']:
            if not self.ok(g['done'], w): e(f'goal cannot be done: {g["text"]}')
            if len(g['text'].split()) > 14: e(f'goal too long, at most 14 words: {g["text"]}')
        summon = [x['id'] for x in W['items'] if x['type'] == 'summon']
        if len(summon) != 1: return e(f'{len(summon)} items of type summon instead of 1')
        if bosses and summon[0] not in bosses[0]['need']: e(f'the boss place has to need {summon[0]}')
        kinds, how, total = self.tree(summon[0]); want = {'ore', 'fish', 'drop', 'miniboss'} | ({'crop'} if 'crop' in {x['kind'] for x in W['raws']} else {'plant'})
        if want - kinds: e(f'the summon {name(summon[0])} leaves out: {", ".join(sorted(want - kinds))}')
        if not {'loot'} & kinds and not any('loot' in self.tree(t)[0] for p in bosses + dung for t in p['need'] if ':' in t and not t.startswith('beat')): e('nothing from the chests of a dungeon goes into the summon or a key')
        if not how - {'craft', 'loose', 'smelt', 'cut', 'cook', 'blast', 'smoke'}: e('no machine in the tree of the summon')
        if sum(total.values()) > (45 if LAYER[w] < 4 else 70): self.warns.append(f'{w}: the summon takes {sum(total.values())} raw things, that is a lot')
        core = f'{w}:{list(EXPORT[w])[2]}'
        for goal_, what in [(l, name(l)) for l in way_out(w, W)[1]]:
            if core not in self.flat(goal_): e(f'{what} has to need {name(core)}, the boss part')
        for x in W['raws'] + W['items'] + W['places']:
            for k in ('how', 'use', 'inside', 'trick'):
                if len(str(x.get(k, '')).split()) > 24: self.warns.append(f'{w}: {x["id"]} {k} is long ({len(x[k].split())} words), say it in 24')

    def gate(self, G):
        """A portal between two groups: only from things of the worlds before it, with four stones and the seal of each of the three."""
        g = G['id']; e = lambda s: self.errors.append(f'{g}: {s}'); todo = True; three = [v for v in ORDER if LAYER[v] == G['layer'] - .5]
        while todo:
            todo = False
            for r in G['recipes']:
                if r['out'] not in self.by and self.mach(r['how'], g) and all(self.has(i, g) for i, _ in r['ins']): self.got[r['out']] = self.round; self.by[r['out']] = r; todo = True
        for r in G['recipes']:
            if r['out'] not in self.by: e(f'{r["out"]} cannot be made, missing {[i for i, _ in r["ins"] if not self.has(i, g)]}')
        for x in G['items']:
            if not any(x['id'] in [l for l in p['light']] + [b for b, _ in p['blocks']] for h in plan.GATES.values() for p in h['portals']): e(f'{x["id"]} goes into no portal')
        if [p['to'] for p in G['portals']] != [v for v in ORDER if LAYER[v] == G['layer'] + .5]: e(f'leads to {[p["to"] for p in G["portals"]]}')
        for p in G['portals']:
            got = dict(map(tuple, p['blocks']))
            for v in three:
                if (got.get(f'{v}:gate_stone'), got.get(f'{v}:gate_seal')) != (4, 1): e(f'needs four stones and one seal of {v}')
            for i in [*got, *p['light']]:
                if not self.has(i, g): e(f'cannot get {i}')

    def weapons(self, W, w, e):
        """Every weapon of the set can be made as early as the sword, from the same kinds of work, and no two recipes look the same."""
        if f'{w}:set_weapon' not in self.by: return
        shape = lambda r: json.dumps([[r['key'].get(c) for c in row] for row in r['grid']]); kinds = lambda r: set().union(*(self.tree(i, w)[0] for i, _ in r['ins']))
        seen = {shape(r): r['out'] for r in W['recipes'] if r.get('grid') and r['out'] != f'{w}:set_weapon'}; sword = None
        for k, _, r in weapons.weapons(w):
            miss = [i for i, _ in r['ins'] if not self.has(i, w)]; n = sum(n for _, n in r['ins']); sword = sword or kinds(r)
            if miss: e(f'{k}: cannot get {miss}'); continue
            if kinds(r) & {'loot', 'miniboss', 'boss'} - sword: e(f'{k} needs more than the sword: {kinds(r)}')
            if 'scavenge' in sword and 'scavenge' not in kinds(r): e(f'{k} leaves out what one scavenges for the sword')
            if not 3 <= n <= 7: e(f'{k} takes {n} things')
            if shape(r) in seen: e(f'{k} has the same recipe as {seen[shape(r)]}')
            seen[shape(r)] = k

    def levels(self, W, w, e):
        """The owner's rule: five levels for every set, maxed out before the final boss, each takes more than the one before.
        1 from gathered things, from world 2 on for weapon or armor or both also from scavenged ones, 2 to 4 more of the last things plus gathered ones and dungeon chests, 5 more of the last things plus a miniboss."""
        work = {'ore', 'crop', 'plant', 'fish', 'drop', 'common'}; ways = {}; found = set()
        for tr, first in (('weapon', SETPARTS[:1]), ('armor', SETPARTS[1:])):
            ups = {u['step']: u['id'] for u in W['upgrades'] if u['track'] == tr}
            if sorted(ups) != [2, 3, 4, 5]: e(f'{tr}: upgrade() for the levels 2, 3, 4 and 5, not {sorted(ups)}'); continue
            last = {}; size = 0; start = set()
            for p in first:
                r = self.by.get(f'{w}:{p}')
                if not r: continue
                start |= self.tree(r['out'], w)[0]
                for i, n in r['ins']: last[i] = max(last.get(i, 0), n)
                if tr == 'weapon': size = sum(n for _, n in r['ins'])
            if start & {'miniboss', 'boss'} or not start & work: e(f'{tr} level 1 takes gathered things, scavenged or dungeon things may be added, but nothing a boss or miniboss drops: {", ".join(sorted(start))}')
            found |= start & {'scavenge', 'loot'}
            for s in (2, 3, 4, 5):
                r = self.by.get(ups[s])
                if not r: continue
                now = dict(map(tuple, r['ins'])); kinds = self.tree(ups[s], w)[0]; total = sum(now.values()); what = f'{tr} level {s} ({name(ups[s])})'
                if 'boss' in kinds: e(f'{what} needs the final boss, the set has to be maxed out before him')
                if s < 5 and 'miniboss' in kinds: e(f'{what}: a miniboss drop belongs to level 5')
                if s < 5 and 'loot' not in kinds: e(f'{what} has to take something from the chests of a dungeon')
                if s == 5 and 'miniboss' not in kinds: e(f'{what} has to take a miniboss drop')
                if not kinds & work: e(f'{what} has to take something one gathers')
                if not any(i in last and n >= last[i] for i, n in now.items()): e(f'{what} has to take more of a thing the level before took: {[name(i) for i in last]}')
                if total <= size: e(f'{what} takes {total} things and the level before {size}, every level takes more')
                last, size = now, total
            ways[tr] = {i for s in ups.values() if s in self.by for i, _ in self.by[s]['ins']}
        if w != 'firstmark' and not found: e('nothing scavenged goes into level 1 of the weapon or the armor: raw(..., "scavenge", ...) from a place one can search')
        if len(ways) == 2 and ways['weapon'] == ways['armor']: e('weapon and armor take the very same things, let them go different ways')
        for s in (1, 2, 3):
            u = [u for u in W['upgrades'] if u['track'] == 'tools' and u['step'] == s]
            if len(u) != 1: e(f'tools step {s}: {len(u)} upgrades instead of 1')
            elif u[0]['id'] in self.by and 'boss' in self.tree(u[0]['id'], w)[0]: e(f'tools step {s} needs the final boss, tools are maxed out before him as well')

    def quests(self, W, w, e):
        folk = {p['id'] for p in W['people']}; main = [q for q in W['quests'] if q['kind'] == 'main']; done = {t for q in W['quests'] for k in q['tasks'] for t in k['done']}
        if not 8 <= len(main) <= 12: e(f'{len(main)} main quests, 8 to 12 are asked for')
        if len([q for q in W['quests'] if q['kind'] == 'class']) != 1: e('one class quest is asked for')
        if not 2 <= len([q for q in W['quests'] if q['kind'] == 'side']) <= 5: e('two to five side quests are asked for')
        if not 3 <= len(folk) <= 6: e(f'{len(folk)} people, three to six are asked for')
        for q in W['quests']:
            if q['by'] not in folk: e(f'quest {q["id"]}: nobody is called {q["by"]}')
            if len(q['says'].split()) > 24: e(f'quest {q["id"]}: {len(q["says"].split())} words, say it in 24, better 18 (docs/text-style.md)')
            for k in q['tasks']:
                if len(k['text'].split()) > 16: e(f'quest {q["id"]}: a task with more than 16 words: {k["text"]}')
                if not self.ok(k['done'], w): e(f'quest {q["id"]}: cannot be done: {k["text"]}')
            if q['kind'] != 'main' and not q['gives']: e(f'quest {q["id"]} gives nothing one can use')
        for p in W['places']:
            if p['kind'] in ('dungeon', 'boss') and f'beat:{p["id"]}' not in done: e(f'no quest leads to {p["name"]}')
        for t in [f'{a}{s}' for a in ('weapon', 'armor') for s in '12345'] + ['tools1', 'tools2', 'tools3']:
            if t not in done: e(f'no quest asks for {t}')
        order = {k: n for n, q in enumerate(main) for task in q['tasks'] for k in task['done']}; boss = next((p['id'] for p in W['places'] if p['kind'] == 'boss'), '')
        for k in ('weapon5', 'armor5', 'tools3'):
            if order.get(k, 0) >= order.get(f'beat:{boss}', 99): e(f'{k} comes in a quest after the final boss, it has to be before him')
        n = sum(q['xp'] for q in W['quests'])
        if not .75 <= n / XP[w] <= .95: e(f'the quests pay {n} experience, about {int(XP[w] * .85)} is asked for')
        if folk - {q['by'] for q in W['quests']}: e(f'{folk - {q["by"] for q in W["quests"]}} gives no quest')

    def flat(self, i, seen=()):
        """All things below an item, itself included."""
        if i in seen: return set()
        r = self.by.get(i); return {i} | (set().union(*(self.flat(j, seen + (i,)) for j, _ in r['ins'])) if r else set())
    def tree(self, i, w=None):
        """Kinds of work, ways of making and raw counts for one of i. With w, things of other worlds count as 'old', whatever they were made of."""
        kinds, how, total = set(), set(), collections.Counter()
        def go(i, n, seen, layer=99):
            r = self.by.get(i); h = LAYER.get(self.home.get(i), 0)
            if r and h > layer and i.split(':')[0] not in LAYER: r = None  # string is an ordinary thing in world 1, even if the Moon has a recipe for it
            if w and i.split(':')[0] in LAYER and i.split(':')[0] != w: total[i] += n; kinds.add('old'); return
            if not r or i in seen or i in self.kind and self.kind[i] != 'boss' and i not in self.by: total[i] += n; kinds.add(self.kind.get(i, 'common')); return
            how.add(r['how'])
            for j, k in r['ins']: go(j, n * k / r['n'], seen | {i}, h or layer)
        go(i, 1, frozenset()); return kinds, how, collections.Counter({k: -(-v // 1) for k, v in total.items()})


if __name__ == '__main__':
    a = sys.argv[1:]; load(a if a[:1] != ['cost'] else [a[1].split(':')[0]]); r = Run()
    if a[:1] == ['cost']:
        k, h, t = r.tree(plan.ALIAS.get(a[1].split(':')[0], a[1].split(':')[0]) + ':' + a[1].split(':')[1]); print(name(a[1]), '|', ', '.join(sorted(k)), '|', ', '.join(sorted(h))); [print(f'  {int(n):3} {name(i)}') for i, n in t.most_common()]; sys.exit()
    show = lambda s: not a or s.split(':')[0] in a
    for s in filter(show, r.warns): print('  hint ', s)
    if len(plan.WORLDS) == len(ORDER): r.errors += [s if s.split(':')[0] in ORDER else f'enchants: {s}' for s in enchants.check({w: {p['id']: p['kind'] for p in W['places']} for w, W in plan.WORLDS.items()})]
    if len(plan.WORLDS) == len(ORDER): r.errors += farming.check(plan.WORLDS, r.by) + storage.check(plan.WORLDS, r.by) + loot.check(r, plan.WORLDS) + rare.check(r, lambda w: plan.WORLDS[w]['recipes'] + [x for _, _, x in weapons.weapons(w)]) + coins.check(r, EXPORT, rare) + travel.check(plan.WORLDS, r.by)
    bad = [s for s in r.errors if show(s)]
    for s in bad: print('  ERROR', s)
    for w, W in plan.WORLDS.items():
        if (not a or w in a): s = next((x['id'] for x in W['items'] if x['type'] == 'summon'), None); print(f'{W["n"]:2} {W["name"]}: {len(W["places"])} places, {len(W["raws"])} raw, {len(W["items"])} made, {len(W["recipes"])} recipes, {len(W["goals"])} goals; {name(s) if s else "?"} takes {int(sum(r.tree(s)[2].values())) if s else 0} raw things')
    print('OK' if not bad else f'{len(bad)} errors'); sys.exit(bool(bad))
