#!/usr/bin/env python3
"""reach.py [ns ...]     what a new survival player can never get, meet or do, by world. Exit 1 if there is anything
reach.py why <id> ...  how something is reached, step by step
reach.py walk [ns]     on foot and with a pickaxe: people, chests, bosses and goals in every building
reach.py oneway [ns]   also what can be missed for good: after a choice, after a quest, after a single chest or win
Reads src/main/generated/wk and the Java sources. Grows the set of reachable things until nothing changes."""
import collections, functools, gzip, json, re, struct, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GEN, JAVA = ROOT / 'src/main/generated/wk', ROOT / 'src/main/java/dev/worldkeepers'
STANCES = ('keep', 'free', 'share', 'other')

# Not reachable on purpose, with the reason. Patterns over 'kind id'.
ALLOW = {
    r'item .*_spawn_egg': 'creative only',
    r'mob worldkeepers:helper_.*': 'a summoner calls them, combat/Helper.java',
    r'block pantry:(card_wall|mill_prop|soap_film|trampoline_cloth|pond_rim|x_mark|rope_post|banner_prop|statue)': 'an item lays them for a while, pantry/Temp.java',
    r'mob pantry:straw_man': 'the body of the scarecrow helper, pantry/Gadgets.java',
    r'mob worldkeepers:(mount_.*|glider_.*|hook_head)': 'bodies only, drawn by ride/',
    r'npc links:goods__.*': 'only a list of goods for the pedlar',
    r'npc (links:at__|trades:lines_).*': 'only lines for a person of another world',
    r'loot list events:reward_.*': 'Raid.java and Hunt.java give these one by one',
    r'item events:(ninth_colour|warm_flake|lost_ribbon|up_feather|heel_flower|dry_raindrop|quiet_glass|evening_bloom)': 'caught in the rare weather, events/Weather.java',
}

D = {}
for ns_ in json.loads((GEN / 'index.json').read_text()):
    if (GEN / f'{ns_}.json').exists(): D[ns_] = json.loads((GEN / f'{ns_}.json').read_text())
HOME = {'firstmark', 'worldkeepers', 'links'} | {ns for ns, d in D.items() if not d.get('world') or not d['sites']}


def every(section):
    for ns, d in D.items():
        for x in d.get(section) or []: yield ns, x


def table(section): return {x['id']: x for _, x in every(section)}
NPCS, QUESTS, VOTES, MOBS, BLOCKS, ITEMS, BUILDS, COLLECTS = (table(k) for k in ('npcs', 'quests', 'votes', 'mobs', 'blocks', 'items', 'builds', 'collects'))
LOOT = {k: v for d in D.values() for k, v in d['loot'].items()}
ns_of = lambda id: id.split(':')[0]
bare = lambda s: s.split('*')[0].strip()


# --- Java -------------------------------------------------------------------------------------------------------------
TOKEN = re.compile(r'//[^\n]*|/\*.*?\*/|"""(?:\\.|[^\\])*?"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])\'|[A-Za-z_$][\w$]*|\d[\w.]*|->|[=!<>]=|&&|\|\||\S', re.S)
# Calls that only ask. Around the ones in THROUGH the next call outward decides.
READS = set('get fact is equals known test startsWith endsWith contains containsKey has count countItem take near at point find locate number matches state holds wears error warn info remove BlockParticleOption ItemParticleOption filter clearOrCountMatchingItems getInt getBoolean getString'.split())
THROUGH = set('block item ours id full parse getBlock if while for switch return stateOf'.split())


class Said:
    """One string expression in Java: its text with * for what is only known at run time, and the calls around it."""
    __slots__ = 'file ns text calls first whole more on'.split()

    def __init__(self, *a):
        for k, v in zip(self.__slots__, a): setattr(self, k, v)


def scan(path):
    src = path.read_text(); toks = [t for t in TOKEN.findall(src) if not t.startswith(('//', '/*'))]
    const = {}
    for m in re.finditer(r'static final String ([^;]+);', src):
        for k, v in re.findall(r'(\w+)\s*=\s*((?:"[^"]*"|\w+)(?:\s*\+\s*(?:"[^"]*"|\w+))*)', m[1]):
            parts = [p.strip() for p in v.split('+')]
            if all(p.startswith('"') or p in const for p in parts): const[k] = ''.join(p[1:-1] if p.startswith('"') else const[p] for p in parts)
    own = const.get('NS', '').rstrip(':') or {'gear': 'toolbox'}.get(path.parent.name, path.parent.name)
    if own not in D: own = next((ns for ns in D if ns.replace('_', '') and path.stem.lower().startswith(ns.replace('_', ''))), 'worldkeepers')
    out, stack, i, n, used = [], [], 0, len(toks), set()
    fixed = set(const)
    piece = lambda t: t[1:-1] if t.startswith('"') and not t.startswith('"""') else const.get(t)

    def operand(j):
        """Text of the operand at j ('*' if unknown) and the index after it."""
        t = toks[j]; p = piece(t)
        if p is not None and (j + 1 >= n or toks[j + 1] not in ('.', '(', '[')): return p, j + 1
        # id("x"), ours("x"): a local helper that puts the world in front.
        if t in ('id', 'ours', 'full') and j + 3 < n and toks[j + 1] == '(':
            text, k = chain(j + 2)
            if k < n and toks[k] == ')': return (text if ':' in text else f'{own}:{text}'), k + 1
        depth = 0
        used.discard(j)
        while j < n:
            t = toks[j]
            if t in '([{': depth += 1
            elif t in ')]}':
                if not depth: break
                depth -= 1
            elif not depth and t in ('+', ',', ';', '?', ':', '==', '!=', '&&', '||', '->'): break
            j += 1
        return '*', j

    def chain(j):
        used.add(j); text, j = operand(j)
        while j < n and toks[j] == '+': used.add(j + 1); more, j = operand(j + 1); text += more
        return re.sub(r'\*+', '*', text), j
    while i < n:
        t = toks[i]
        if t == '(': stack.append([toks[i - 1] if i and re.match(r'[A-Za-z_]', toks[i - 1]) else '', 0, toks[i - 3] if i > 2 and toks[i - 2] == '.' else '']); i += 1; continue
        if t == ')':
            if stack: stack.pop()
            i += 1; continue
        # String key = ...; is remembered until the next one of that name.
        k = i + 1
        while t == 'String' and k + 2 < n and toks[k + 1] == '=' and toks[k] not in fixed:
            before = set(used); text, j = chain(k + 2); used.clear(); used |= before
            const.pop(toks[k], None)
            if j < n and toks[j] in (';', ',') and re.search('[a-z]', text): const[toks[k]] = text
            if j >= n or toks[j] != ',': break
            k = j + 1
        if i not in used and (t.startswith('"') or t in const or t in ('id', 'ours', 'full') and i + 1 < n and toks[i + 1] == '(') and (i + 1 >= n or toks[i + 1] != '='):
            lead = '*' if i and toks[i - 1] == '+' else ''
            text, j = chain(i)
            if j > i and text not in ('', '*'):
                out.append(Said(path.stem, own, lead + text, tuple(s[0] for s in stack if s[0]), not stack or stack[-1][1] == 0, i > 0 and toks[i - 1] in '(,' and j < n and toks[j] in '),', j < n and toks[j] == ',', stack[-1][2] if stack else ''))
                if stack: stack[-1][1] += 1
        i += 1
    return out


SAID = [s for p in sorted(JAVA.rglob('*.java')) if 'mixin' not in p.parts for s in scan(p)]


def full(s):
    """Ids this string can mean. A bare one belongs to its own world."""
    t = s.text.lstrip(':')
    return [t] if ':' in t else [f'{s.ns}:{t}'] + ([f'worldkeepers:{t}'] if s.ns != 'worldkeepers' else [])


@functools.cache
def rx(p): return re.compile('.*'.join(map(re.escape, p.split('*'))) + r'\Z')
class Names:
    """Ids and patterns with *, each with where it comes from."""
    def __init__(self): self.exact, self.wild, self.known = collections.defaultdict(set), [], {}
    def add(self, p, ns, why):
        self.known.clear()
        # A pattern without a word of its own says nothing.
        tail = p.split(':', 1)[-1]
        if '*' not in p: self.exact[p].add((ns, why))
        elif re.search(r'[a-z]', tail) and not p.startswith('*'): self.wild.append((p, ns, why))
        elif p.startswith('*:') and re.search(r'[a-z]', tail): self.wild.append((p, ns, why))
    def find(self, id):
        if id not in self.known: self.known[id] = [*self.exact.get(id, ()), *((ns, w) for p, ns, w in self.wild if rx(p).match(id))]
        return self.known[id]


SIGNALS, WRITES, GIVES, MENTION, REGISTERED, FEATS, FLAGS = (Names() for _ in range(7))
JFACTS, JREADS, JACTS = [], Names(), []
VERB = re.compile(r'(start|give|set|flag|vote|wake|spawn|resident|warp|signal|xp|take):')
for i, s in enumerate(SAID):
    where = f'{s.file}.java'; calls = [c for c in s.calls if c not in THROUGH]; inner = calls[-1] if calls else ''
    if VERB.match(s.text) and any(c in ('run', 'of', 'asList', 'add', 'reward') for c in calls): 
        verb, _, arg = re.sub(r'\*\d+$', '', s.text).partition(':') if s.text.startswith('give') else s.text.partition(':')
        if '*' not in arg or verb == 'start': JACTS.append((s.ns, f'{verb}:{arg}', where))
        elif verb == 'set': JFACTS.append((*arg.partition('=')[::2], s.ns, where))
        elif verb in ('flag', 'give', 'signal'): {'flag': FLAGS, 'give': GIVES, 'signal': SIGNALS}[verb].add(arg, s.ns, where)
        continue
    for f in full(s):
        own = f.startswith(s.ns + ':') or ':' in s.text
        if inner == 'signal': SIGNALS.add(f, s.ns, where)
        if inner in ('set', 'raise') and s.first and own and (s.on == 'Facts' or not s.on and s.ns != 'worldkeepers'):
            nxt = SAID[i + 1] if i + 1 < len(SAID) and SAID[i + 1].calls == s.calls and not SAID[i + 1].first else None
            JFACTS.append((f, nxt.text if nxt and nxt.whole else '*', s.ns, where))
        if inner in ('get', 'fact', 'is', 'known', 'number', 'has', 'addProperty', 'getOrDefault') and own: JREADS.add(f, s.ns, where)
        if inner in ('use', 'attack', 'effect', 'flag', 'doer', 'tick', 'hurt', 'hit', 'kill', 'add', 'worn', 'rule', 'attr', 'once', 'tool', 'toss'): REGISTERED.add(f, s.ns, where)
        if inner in ('earn', 'count', 'record', 'feat', 'reach'): FEATS.add(f, s.ns, where)
        if inner not in READS or inner == 'get' and ('parse' in s.calls or s.on in ('BLOCK', 'ITEM')): MENTION.add(f, s.ns, where)
        if inner in ('give', 'stack', 'drop', 'spawnAtLocation', 'ItemStack', 'popResource', 'addItem', 'loot') or 'give' in calls or inner == 'get' and s.on == 'WEAPONS': GIVES.add(f, s.ns, where)
        if inner == 'flag' and s.more: FLAGS.add(f if not s.text.startswith('ability_') else s.text, s.ns, where)
# give(... NAMES.get(i)): the list stands somewhere else in the file.
for p in JAVA.rglob('*.java'):
    text = p.read_text()
    for name in set(re.findall(r'give\([^;]*?\b([A-Z][A-Z_]+)(?:\.get\(|\[)', text)):
        for l in re.findall(rf'\b{name} = (?:List\.of\(|\{{|new String\[\] ?\{{)([^;)}}]*)', text):
            for x in re.findall(r'"([a-z0-9_:/]+)"', l): GIVES.add(x if ':' in x else f'{p.parent.name}:{x}', p.parent.name, p.name)
# Facts the engine itself keeps.
for w in D: JFACTS.append((f'{w}:boss_*', 'beaten', 'worldkeepers', 'Fight.java'))
for k in ('worldkeepers:resolved_act1', 'worldkeepers:resolved_act2', 'worldkeepers:resolved_total'): JFACTS.append((k, '*', 'worldkeepers', 'StorySystem.java'))


# --- buildings --------------------------------------------------------------------------------------------------------
@functools.cache
def palette(build):
    ns, id = build.split(':'); f = GEN / 'builds' / ns / f'{id}.wkb'
    if not f.exists(): return ()
    with gzip.open(f) as z: n = struct.unpack('>I', z.read(4))[0]; return tuple({p.split('[')[0] for p in json.loads(z.read(n))['palette']})


def merge_links():
    """Links.java puts its lines into the talk of people of other worlds: their quest lines first, ours, the rest."""
    busy = lambda n: any(k.startswith('quest:') and 'step:' in json.dumps(v) for k, v in (n['when'] or {}).items())
    for id, n in list(NPCS.items()):
        if not id.startswith('links:at__'): continue
        to = NPCS.get(id[10:].replace('__', ':'))
        if to: to['talk'] = [x for x in to['talk'] if busy(x)] + n['talk'] + [x for x in to['talk'] if not busy(x)]
    # TradesSystem.lines(): the lessons are one more answer on every open page of the three teachers.
    for id, n in list(NPCS.items()):
        to = NPCS.get('firstmark:' + id.removeprefix('trades:lines_')) if id.startswith('trades:lines_') else None
        if not to: continue
        ours = n['talk'][0]['ask']
        to['talk'] = [x if x['name'] or '"step:' in json.dumps(x['when'] or {}) else dict(x, ask=x['ask'][:1] + ours + x['ask'][1:]) for x in to['talk']] + [x for x in n['talk'] if x['name'] and x['name'] != 'more']
merge_links()


# --- the search -------------------------------------------------------------------------------------------------------
class Reach:
    """only: {vote: stance} to try one choice. late: nothing that is over by the end of the story counts."""

    def __init__(self, only=None, late=None):
        self.only, self.late = only or {}, late
        self.got, self.facts, self.nodes, self.opts, self.steps = {}, collections.defaultdict(dict), set(), set(), set()
        self.sources = collections.defaultdict(set)
        if late:
            # The main story is over: its worlds are open, its quests done, everything it can write is written.
            main = {q for q, x in QUESTS.items() if x['cat'] == 'main'} | {q for q in QUESTS if any(s['goal'].startswith('vote:') for s in QUESTS[q]['steps'])}
            for k, w in late.got.items():
                kind, id = k.split(' ', 1)
                if kind in ('world', 'site', 'choice', 'vote') or kind in ('quest', 'started', 'offered') and id in main or kind in ('step', 'open') and id.split(' ')[0] in main: self.got[k] = w
            for k, v in late.facts.items(): self.facts[k] = dict(v)
            self.main = main
        self.fresh = True; self.run()

    # got maps 'kind id' to why. facts maps key to {value: why}.
    def add(self, kind, id, why):
        if not id: return
        self.sources[f'{kind} {id}'].add(why)
        if f'{kind} {id}' not in self.got: self.got[f'{kind} {id}'] = why; self.fresh = True
    def has(self, kind, id): return f'{kind} {id}' in self.got
    def item(self, id, why): self.add('item', bare(id), why)
    def holds(self, id): id = bare(id); return id.startswith('minecraft:') or self.has('item', id)
    def fact(self, k, v, why):
        if v not in self.facts[k]: self.facts[k][v] = why; self.fresh = True
    def world(self, ns): return ns in HOME or self.has('world', ns)

    def value(self, k, want):
        """Can fact k have this value?"""
        if isinstance(want, list): return any(self.value(k, w) for w in want)
        want = str(want).replace('True', 'true'); have = self.facts.get(k, {})
        if want == 'unknown': return not (self.late and k in self.late.facts and (k.endswith(':resolution') or k in LASTING))
        if want == 'known': return bool(have)
        if want[:1] in '<>':
            n = float(want.lstrip('<>= ')); ok = lambda a: a < n if want[0] == '<' else a > n
            test = lambda a: ok(a) or '=' in want and a == n
            return test(0) or any(v == '*' or '*' in v or re.fullmatch(r'-?[\d.]+', v) and test(float(v)) for v in have)
        return any(v == want or '*' in v and rx(v).match(want) for v in have)

    def quest(self, id, want):
        if isinstance(want, list): return any(self.quest(id, w) for w in want)
        over = self.late and id in self.main
        if want == 'done': return self.has('quest', id)
        if over: return False
        if want == 'new': return id in QUESTS and self.available(id)
        if want == 'locked': return True
        if want == 'active': return self.has('started', id)
        return self.has('open', f'{id} {want[5:]}')

    def cond(self, when, skip=()):
        for k, v in (when or {}).items():
            if k in skip: continue
            if k.startswith('quest:'): ok = self.quest(k[6:], v)
            elif k.startswith('item:'): ok = not v or self.holds(k[5:])
            elif k.startswith('flag:'): ok = not v or self.has('flag', k[5:]) or any(self.world(ns) for ns, _ in FLAGS.find(k[5:]))
            elif k in ('level', 'class'): ok = True
            else: ok = self.value(k, v)
            if not ok: return False
        return True

    def available(self, id):
        q = QUESTS[id]; after = q.get('after'); after = [after] if isinstance(after, str) else after or []
        return all(self.has('quest', a if ':' in a else f'{ns_of(id)}:{a}') for a in after) and self.cond(q['needs'])

    def act(self, a, why):
        verb, _, arg = a.partition(':')
        if verb == 'start': self.add('offered', arg, why)
        elif verb == 'signal': self.add('signal', arg, why)
        elif verb == 'set': k, _, v = arg.partition('='); self.fact(k, v, why)
        elif verb == 'flag': self.add('flag', arg, why)
        elif verb == 'give': self.item(arg, why)
        elif verb == 'vote': self.add('ballot', arg, why)
        elif verb == 'wake': self.add('mob', arg, why)
        elif verb == 'spawn': self.add('mob', bare(arg), why)
        elif verb == 'resident': self.add('npc', arg, why); self.fact('workshop:resident_' + arg.split(':')[-1], 'yes', why)
        elif verb == 'warp' and arg in D: self.add('world', arg, why)
        elif verb not in VERBS_QUIET and ':' in a and re.match(r'[a-z_]+:[a-z0-9_]+(\*\d+)?$', a): self.item(a, why)

    def build(self, id, why, world):
        b = BUILDS.get(id)
        if not b: return
        self.add('build', id, why)
        for p in palette(id): self.placed(p, f'in building {id}')
        for m in b['marks']:
            kind, _, rest = m['k'].partition(':'); w = f'mark in {id}'
            if kind in ('npc',): self.add('npc', rest, w)
            elif kind in ('boss', 'rematch'): self.add('mob', rest, w); kind == 'rematch' and self.add('block', 'worldkeepers:arena_stone', w)
            elif kind == 'mob': self.add('mob', ':'.join(rest.split(':')[:2]), w)
            elif kind == 'chest': self.add('loot', rest, w)
            elif kind == 'item': self.item(':'.join(rest.split(':')[:2]), w); self.add('point', rest, w)
            elif kind == 'point': self.add('point', rest, w)
            elif kind == 'gate' and (rest in HOME or self.value(f'{rest}:gate', 'open')): self.add('world', rest, w)

    def placed(self, id, why):
        if id.startswith('minecraft:'): return
        base = next((id[:-len(s)] for s in ('_stairs', '_slab', '_wall') if id not in BLOCKS and id.endswith(s) and id[:-len(s)] in BLOCKS), id)
        b = BLOCKS.get(base)
        if not b: return
        self.add('block', id, why); self.add('block', base, why)
        if float(b['hard']) >= 0 and b['drops']: self.item(id if b['drops'] == 'self' else b['drops'], f'breaking {id}')

    def creature(self, id):
        m = MOBS.get(id)
        if not m: return
        why = f'{m["kind"]} {id}'
        for x in m['drops']: x[3] > 0 and self.item(x[0], why)
        for t in m['traits'] + [t for p in m.get('phases', []) for t in p['traits']]:
            if t.startswith('splits:'): self.add('mob', ':'.join(t.split(':')[1:3]), why)
        for a in m['attacks'] + [a for p in m.get('phases', []) for a in p['attacks']] + m.get('encore', []):
            if a['kind'] == 'summon': self.add('mob', a['mob'], why)
        self.add('signal', f'kill:{id}', why)
        if m['kind'] == 'mob': return
        self.add('boss', id, why); self.add('signal', f'boss:{id}', why)
        for x in m['first']: self.item(x[0], f'first win over {id}')
        self.fact(f'{ns_of(id)}:boss_{id.split(":")[1]}', 'beaten', why)

    def goal(self, g):
        """Null if it can be done, else what is missing."""
        kind, _, rest = g.partition(':')
        if kind == 'bring': rest, _, who = rest.partition('>')
        id = bare(rest)
        if kind == 'talk': return None if self.has('npc', id) else f'nobody meets {id}'
        if kind == 'bring' and not self.has('npc', who): return f'nobody meets {who}'
        if kind in ('have', 'bring'): return None if self.holds(id) else f'no way to get {id}'
        if kind == 'craft': return None if self.has('made', id) else f'cannot make {id}'
        if kind == 'visit': return None if self.has('point', id) or self.has('site', id) else f'no place {id} in a building that stands'
        if kind == 'boss': return None if self.has('boss', id) else f'boss {id} never appears'
        if kind == 'kill': return None if id.startswith('minecraft:') or self.has('mob', id) else f'{id} never appears'
        if kind == 'use': return None if id.startswith('minecraft:') or self.has('block', id) or self.has('item', id) else f'{id} is nowhere'
        if kind == 'vote': return None if self.has('vote', id) else f'vote {id} never opens'
        if kind == 'fact': k, _, v = rest.partition('='); return None if self.value(k, v.split('|')) else f'nothing sets {k}={v}'
        if self.has('signal', id): return None
        f = [w for ns, w in SIGNALS.find(id) if self.world(ns)]
        if f: self.add('signal', id, f[0]); return None
        # A signal that Java builds from a table: the full name stands somewhere, but not in the call itself.
        f = [w for ns, w in MENTION.find(id) if self.world(ns)]
        if f: self.add('signal', id, f'{f[0]} names it'); return None
        return f'nothing sends {id}'

    def happens(self, s):
        return self.has('signal', s) or any(self.world(ns) for ns, _ in SIGNALS.find(s)) or s.startswith('feat:') and any(self.world(ns) for ns, _ in FEATS.find(s[5:])) or s.startswith('craft:') and self.has('made', s[6:])

    def pass_(self):
        for ns, text, where in JACTS:
            if self.world(ns):
                verb, _, arg = text.partition(':')
                if '*' not in arg: self.act(text if ':' in arg or verb in ('xp', 'warp') else f'{verb}:{ns}:{arg}', where)
                elif verb == 'start':
                    for q in QUESTS:
                        if rx(arg if ':' in arg else f'{ns}:{arg}').match(q): self.add('offered', q, where)
        for k, v, ns, where in JFACTS:
            if self.world(ns) and v != 'null':
                if '*' not in k: self.fact(k, v, where)
                else:
                    for key in ASKED:
                        if rx(k).match(key): self.fact(key, v, where)
        for id in [*ITEMS, *EXTRA]:
            if not self.has('item', id):
                f = [w for ns, w in GIVES.find(id) if self.world(ns)]
                if f: self.item(id, f'{f[0]} gives it')
                f = [w for ns, w in MENTION.find(id) if self.world(ns) and id not in BLOCKS]
                if f: self.add('java', id, f[0])
        for id in [*MOBS, *NPCS]:
            if not self.has('mob', id) and not self.has('npc', id):
                f = [w for ns, w in MENTION.find(id) if self.world(ns)]
                if f: self.add('npc' if id in NPCS else 'mob', id, f[0])
        for id in BUILDS:
            if not self.has('build', id):
                f = [w for ns, w in MENTION.find(id) if self.world(ns)]
                if f: self.build(id, f'{f[0]} puts it down', ns_of(id))
        for ns, d in D.items():
            if not self.world(ns): continue
            W = d.get('world')
            if W:
                g = W['gen'] or {}
                for b in (g.get('stone'), g.get('deep'), g.get('fluid')): b and self.placed(b, f'ground of {ns}')
                for z in W['zones']:
                    for b in (z['top'], z['under'], z['stone']): b and self.placed(b, f'ground of {z["id"]}')
                    for s in z['scatter']:
                        if s['chance'] > 0: s['block'] and self.placed(s['block'], f'grows in {z["id"]}'); s['prefab'] and self.build(s['prefab'], f'stands about in {z["id"]}', ns)
                    for s in z['spawns']: s['weight'] > 0 and self.add('mob', s['mob'], f'lives in {z["id"]}')
                    self.add('point', z['id'], 'zone')
            for s in d['sites']:
                self.add('site', s['id'], f'site of {ns}'); self.build(s['build'], f'site {s["id"]}', ns); s.get('mirror') and self.build(s['mirror'], f'mirror of {s["id"]}', ns)
            for r in d['repeats']:
                if r['chance'] > 0: self.build(r['build'], f'all over {ns}', ns); r.get('mirror') and self.build(r['mirror'], f'mirror, all over {ns}', ns)
            if W: self.build(W['arrival'], f'arrival of {ns}', ns)
            for b in d['blocks']:
                if b['ore']: self.placed(b['id'], f'ore of {ns}')
                f = not self.has('block', b['id']) and [w for n, w in MENTION.find(b['id']) if self.world(n)]
                if f: self.placed(b['id'], f'{f[0]} puts it down')
        for ns, c in every('changes'):
            if not self.cond(c['when']): continue
            self.add('change', f'{ns} {json.dumps(c["when"])}', 'facts hold')
            for o in c['ops']:
                why = f'change {json.dumps(c["when"])}'
                if o['op'] == 'put' and self.world(ns_of(o['site'])): self.build(o['build'], why, ns)
                if o['op'] == 'swap':
                    for b in o['map'].values(): self.placed(b.split('[')[0], why)
                if o['op'] in ('move', 'spawn') and self.world(ns_of(o['to'].split(':', 1)[1])): self.add('npc', o['npc'], why)
                if o['op'] == 'add_spawn': self.add('mob', o['spawn']['mob'], why)
        for id, m in MOBS.items():
            if ns_of(id) == 'worldkeepers' and m['kind'] == 'mob' and m['mood'] == 'hostile': self.add('mob', id, 'turns up anywhere')
            if self.has('mob', id): self.creature(id)
        for id, rows in LOOT.items():
            f = not self.has('loot', id) and [w for ns, w in MENTION.find(id) if self.world(ns)]
            if f: self.add('loot', id, f[0])
            if self.has('loot', id):
                self.add('signal', f'chest:{id}', f'chest {id}')
                for r in rows: r[3] > 0 and self.item(r[0], f'chest {id}')
        for ns, b in every('blocks'):
            if b['use'] and (self.has('block', b['id']) or self.has('item', b['id'])): self.add('signal', b['use'], f'using {b["id"]}')
        for ns, i in every('items'):
            if i.get('use') and self.has('item', i['id']): self.add('signal', i['use'], f'using {i["id"]}')
        for ns, r in every('recipes'):
            if all(self.holds(x) for x in r['in']) and (r['at'] != 'forge' or self.has('block', 'worldkeepers:forge')):
                self.item(r['out'], "recipe at " + ("hand" if r["at"] == "cook" and (r["n"] > 1 or len(r["in"]) > 1 or not r["in"][0].endswith("*1")) else r["at"])); self.add('made', bare(r['out']), 'recipe'); self.add('recipe', r['id'], 'recipe'); r['out'] in BLOCKS and self.add('block', r['out'], 'recipe')
        for ns, f in every('families'):
            if f.get('relic') or not self.has('block', 'worldkeepers:forge'): continue
            need = [f[k] for k in ('metal', 'boss', 'puzzle') if f[k]]
            if ns == 'worldkeepers' or all(self.holds(n) for n in need) and self.tier(f['act']):
                for w in f['weapons']: self.item(w['item'], 'forge')
                for a in D[ns]['armours']:
                    for kind in a['items'].values():
                        for x in kind.values(): self.item(x, 'forge')
        for ns, a in every('armours'):
            if ns == 'firstmark' and self.has('block', 'worldkeepers:forge'): [self.item(x, 'forge') for kind in a['items'].values() for x in kind.values()]
        for ns, g in every('gear'):
            for signal in g.get('sources') or {}:
                if self.happens(signal): self.item(g['id'], signal)
            if g['kind'] == 'fish' and self.world(g['ns']): self.item(g['id'], 'fishing')
            # trades/Fishing.java: a big one is a creature on the line, and hangs on a wall afterwards.
            if g['kind'] == 'fish' and g['big'] and self.has('item', g['id']): self.add('mob', g['id'], 'on the line'); self.add('block', g['id'].replace('trades:', 'trades:wall_'), 'hung up')
        for id, n in NPCS.items():
            if id.startswith('links:goods__') and self.value(f'{id[13:]}:resolution', 'known') and self.has('npc', 'links:pedlar'):
                for pay, get in n['shop']: self.holds(pay) and self.item(get, f'sold by links:pedlar for {pay}')
            if not self.has('npc', id): continue
            self.add('signal', f'talk:{id}', id)
            names = {x['name']: x for x in n['talk'] if x['name']}; todo = [x for x in self.openings(n)]; seen = set()
            shop = any('shop' in o['do'] for x in n['talk'] for o in x['ask'])
            if n['shop'] and not shop: self.shop(id, n)
            while todo:
                x = todo.pop()
                if id_(x) in seen: continue
                seen.add(id_(x)); self.nodes.add(id_(x))
                always = 0
                for o in x['ask']:
                    if always >= 4: break
                    if not o['when']: always += 1
                    if not self.cond(o['when']): continue
                    self.opts.add(id_(o))
                    for a in o['do']:
                        if a == 'shop': self.shop(id, n)
                        else: self.act(a, f'{id} says "{o["text"][:60]}"')
                    if o['goto']: todo.append(names[o['goto']])
        for id, v in VOTES.items():
            if not self.has('ballot', id) and any(self.world(ns) for ns, w in MENTION.find(id) if 'Story' not in w): self.add('ballot', id, 'Java')
            if not self.has('ballot', id): continue
            for k in STANCES:
                if not v.get(k) or self.only.get(id, k) != k or not self.cond(v[k].get('when')): continue
                self.add('vote', id, 'talk'); self.add('choice', f'{id} {k}', 'vote'); self.fact(v['fact'], k, f'vote {id}')
                for a in v['do'].get(k, []): self.act(a, f'vote {id} {k}')
        for id, c in COLLECTS.items():
            if self.has('item', id) or any(self.has('point', f'{id}:{i}') for i in range(c['n'])) or self.has('point', id): self.add('collect', id, 'pieces'); [self.act(a, f'full set of {id}') for a in c['reward']]
        for id, q in QUESTS.items():
            ns = ns_of(id)
            if not self.has('started', id):
                if not self.available(id): continue
                why = self.got.get(f'offered {id}') or (not q['giver'] and id not in STARTED and self.world(ns) and 'starts by itself')
                if not why:
                    f = [w for n, w in MENTION.find(id) if self.world(n)]
                    if f: why = f[0]
                if not why: continue
                self.add('started', id, why)
            stuck = False; run = []
            for s in q['steps']:
                if s['any'] and run and not run[-1]['any'] or not s['any']:
                    if stuck: break
                    run = []
                run.append(s); self.add('open', f'{id} {s["id"]}', 'quest')
                if s['when'] and not self.cond(s['when']): continue
                if self.goal(s['goal']): stuck = True; continue
                self.add('step', f'{id} {s["id"]}', 'quest'); [self.act(a, f'quest {id}') for a in s['done']]
            if not stuck:
                self.add('quest', id, 'all steps'); [self.act(a, f'reward of {id}') for a in q['reward']]
                for t in q['then']: self.add('offered', t, f'after {id}')

    def openings(self, npc):
        """Nodes that can be the first page: true, and not always beaten by an earlier one."""
        before = []
        for x in npc['talk']:
            if x['name']: continue
            if self.cond(x['when']) and not any(covers(b['when'] or {}, x['when'] or {}) for b in before): yield x
            before.append(x)

    def tier(self, act):
        need = {1: (0, 0), 2: (0, 0)}
        n = lambda a: sum(self.value(f'{w}:resolution', 'known') for w, d in D.items() if d.get('world') and d['world']['act'] == a)
        return n(1) >= 2 if act == 3 else n(1) >= 0 if act < 3 else n(2) >= 2 if act == 4 else n(3) >= 1 if act == 5 else True

    def shop(self, id, n):
        for pay, get in n['shop']:
            if self.holds(pay): self.item(get, f'sold by {id} for {pay}')

    def run(self):
        while self.fresh: self.fresh = False; self.pass_()


VERBS_QUIET = {'xp', 'take', 'shop', 'sound', 'popup', 'say', 'effect', 'warp', 'lost'}
LASTING = set()
id_ = id
def one(v): return {str(x) for x in (v if isinstance(v, list) else [v])}


def covers(early, late):
    """True if the early node is open whenever the late one is."""
    for k, v in early.items():
        if k not in late: return False
        a, b = one(v), one(late[k])
        if k.startswith('quest:') and 'active' in a: b = {x for x in b if not x.startswith('step:')}
        if 'known' in a: b.discard('known'); b = {x for x in b if x == 'unknown'}
        if any(x[:1] in '<>' for x in a | b) and a != b or not b <= a: return False
    return True


def conditions(x, where=''):
    """Every `when` and `needs` in the content, with a readable place."""
    if isinstance(x, dict):
        here = x.get('id') or x.get('op') or (x.get('text') if isinstance(x.get('text'), str) else ' '.join(x['text'])[:50] if isinstance(x.get('text'), list) else '') or ''
        for k, v in x.items():
            if k in ('when', 'needs') and isinstance(v, dict): yield f'{where} {here}'.strip(), v
            else: yield from conditions(v, f'{where} {here}'.strip() if ':' in str(here) or k in ('ask',) else where)
    elif isinstance(x, list):
        for v in x: yield from conditions(v, where)


def actions(x):
    if isinstance(x, dict):
        for k, v in x.items():
            if k in ('do', 'done', 'reward'): yield from (v if isinstance(v, list) else [a for w in v.values() for a in w])
            else: yield from actions(v)
    elif isinstance(x, list):
        for v in x: yield from actions(v)


CONDS = [(ns, w, c) for ns, d in D.items() for w, c in conditions(d)]
ASKED = collections.defaultdict(list)
for ns, w, c in CONDS:
    for k, v in c.items():
        if not re.match(r'(quest|item|flag):|level$|class$', k): ASKED[k].append((ns, w, v))
for q in QUESTS.values():
    for s in q['steps']:
        if s['goal'].startswith('fact:'): k, _, v = s['goal'][5:].partition('='); ASKED[k].append((ns_of(q['id']), f'{q["id"]} step {s["id"]}', v))
for w in D: ASKED[f'{w}:gate'].append((w, 'the gate', 'open'))
STARTED = {a[6:] for d in D.values() for a in actions(d) if a.startswith('start:')} | {t for q in QUESTS.values() for t in q['then']}
EXTRA = [a['id'] for _, a in every('accessories')] + [w['item'] for _, f in every('families') for w in f['weapons']] + [x['item'] if isinstance(x, dict) else x for _, g in every('gear') for x in [*([g['id']] if g['kind'] in ('artifact', 'odd') else []), *(g.get('tools') or [])]] + [x for _, a in every('armours') for k in a['items'].values() for x in k.values()]


# --- the report -------------------------------------------------------------------------------------------------------
class Report:
    def __init__(self): self.lines = collections.defaultdict(list); self.bad = 0
    def say(self, ns, group, what, why=''):
        if any(re.fullmatch(p, what) for p in ALLOW): return
        self.lines[ns, group].append(f'{what}{": " + why if why else ""}')


def names(rep):
    """Hooks and effects that content names and nobody wrote, and the other way round."""
    used = collections.defaultdict(set); goals = {bare(s['goal'].partition(':')[2]) for q in QUESTS.values() for s in q['steps']}
    for ns, m in every('mobs'):
        for a in m['attacks'] + [a for p in m.get('phases', []) for a in p['attacks']] + m.get('encore', []):
            if a['kind'] == 'custom': used['hook', a['hook']].add(m['id'])
    for k in ('blocks', 'items'):
        for ns, x in every(k):
            if x.get('use'): used['use', x['use']].add(x['id'])
    for k in ('armours', 'accessories'):
        for ns, x in every(k):
            if x.get('effect') and not x['effect'].startswith('vanilla:'): used['effect', x['effect']].add(x['id'])
    for ns, f in every('families'):
        if f.get('relic', {}).get('effect'): used['effect', f['relic']['effect']].add(f['id'])
    for (kind, id), by in sorted(used.items()):
        if REGISTERED.find(id) or kind == 'use' and id in goals: continue
        # Registered in a loop: the name itself stands in the Java of that world.
        if any(MENTION.find(id)): continue
        rep.say(ns_of(id), 'no Java', f'{kind} {id}', 'named by ' + ', '.join(sorted(by)[:3]))
    for s in SAID:
        if len(s.calls) != 1 or s.calls[0] not in ('use', 'attack') or '*' in s.text or not s.first: continue
        for f in full(s)[:1]:
            kind = 'use' if s.calls[0] == 'use' else 'hook'
            if (kind, f) not in used and not f.endswith(':ability') and ns_of(f) in D and s.file not in ('Hooks',) and (s.file != 'Forge'):
                rep.say(ns_of(f), 'no content', f'{kind} {f}', f'only in {s.file}.java')


# Marks no feet get to on purpose, with the way in.
ENTRY = {
    'sleeping_kingdom:noon_dream': 'the gate opens for nine guests, or one falls asleep inside the ring',
    'sleeping_kingdom:kings_bed_dream': 'moon_knocker and dream_door carry people in and out',
    'sleeping_kingdom:upwell_dream': 'updraughts lift',
    'sleeping_kingdom:blanket_chest': 'three blocks down, a ladder leads out',
    'borrowed_moon:district_one': 'plates turn people over, they walk on the ceiling; the chain is a jump and a climb',
    'borrowed_moon:cutting_yard': 'by the rope of a crane',
    'borrowed_moon:hung_house': 'by its rope',
    'seventh_expedition:row_nine': 'two blocks of dirt close it, the quest says dig',
    'borrowed_moon:understaple chest': 'a plate lifts people to the vault above',
    'buried_sun:stoke chest': 'inside the sun: its shell makes a door once the egg has been answered (stoke_open)',
    'buried_sun:sunkeepers_temple chest': 'the geyser under each egg throws people up its shaft, 61 blocks, the floor is at 55',
    'buried_sun:hanging_house': 'a ladder on a pipe, Ladders.java takes it down to the ground',
}


def walk(only):
    """On foot from the arrival mark, from every place somebody is warped to, or from the ground around: which people, chests and goals does nobody get to?"""
    import numpy as np
    from scipy import ndimage
    import grid
    blocks = {b['id']: b for _, b in every('blocks')}
    # Doors of the story: a change takes them away.
    gone = {k for _, c in every('changes') for o in c['ops'] if o['op'] == 'swap' for k, v in o['map'].items() if not v or 'air' in v}
    def solid(n):
        if n.partition('[')[0] in gone and blocks.get(n.partition('[')[0], {}).get('hard', 1) < 0: return False
        b = blocks.get(n.partition('[')[0]) or blocks.get(re.sub(r'_(stairs|slab|wall)$', '', n.partition('[')[0]))
        return b['solid'] if b else grid.solid(n)
    warps = {x.split(':', 1)[1] for x in re.findall(r'warp:[a-z_]+:[a-z0-9_]+', json.dumps(D))} | {x[5:] for _, x, _ in JACTS if x.startswith('warp:')} | {f for s in SAID if 'warp' in s.calls for f in full(s)}
    goals = {s['goal'].split(':', 1)[1] for q in QUESTS.values() for s in q['steps'] if s['goal'].startswith('visit:')} | {s['pin'] for q in QUESTS.values() for s in q['steps'] if s['pin']}
    @functools.cache
    def read(id):
        d = gzip.decompress((GEN / 'builds' / f'{id.replace(":", "/")}.wkb').read_bytes()); n = struct.unpack('>i', d[:4])[0]; h = json.loads(d[4:4 + n]); nx, ny, nz = h['size']
        return h, np.frombuffer(d[4 + n:], '<u2').reshape(ny, nz, nx).transpose(2, 0, 1)
    # A layer is put over the building of its site and over the layers before it.
    first = {x['id']: x['build'] for _, x in every('sites')}; under = {}
    for _, c in every('changes'):
        for o in c['ops']:
            if o['op'] == 'put' and o['site'] in first: under.setdefault(o['build'], [first[o['site']], *[b for b, l in under.items() if l and l[0] == first[o['site']]]])
    def stack(ids):
        """The last one's marks, in everything that stands below it."""
        all_ = [read(i) for i in ids]; lo = [min(-h['base'][k] for h, _ in all_) for k in range(3)]; hi = [max(h['size'][k] - h['base'][k] for h, _ in all_) for k in range(3)]
        out = np.zeros([b - a for a, b in zip(lo, hi)], '<u2'); names_ = ['']; marks = []
        for h, a in all_:
            at = [-h['base'][k] - lo[k] for k in range(3)]; part = out[tuple(slice(at[k], at[k] + a.shape[k]) for k in range(3))]; part[a > 0] = a[a > 0] + len(names_) - 1; names_ += h['palette']
            marks = [m for m in marks if m['k'] == 'spawn'] + [dict(m, p=[m['p'][k] + at[k] for k in range(3)]) for m in h['marks']]
        return out, names_, marks, -lo[1]
    built = seen_ = ways = 0; far, shut = [], []
    known = lambda id: id in warps or any('*' in w and rx(w).match(id) for w in warps)
    for ns in only or D:
        # Where one weighs little one jumps higher.
        jump = 3 if ns == 'borrowed_moon' else 1
        for f in sorted((GEN / 'builds' / ns).glob('*.wkb')):
            if not read(f'{ns}:{f.stem}')[0]['marks']: continue
            a, names_, marks, gy = stack([*under.get(f'{ns}:{f.stem}', ()), f'{ns}:{f.stem}']); nx, ny, nz = a.shape
            want = [m for m in marks if m['k'].split(':')[0] in ('chest', 'npc', 'boss', 'rematch', 'item', 'collect') or m['k'].startswith('point:') and m['k'][6:] in goals]
            if not want: continue
            built += 1; seen_ += len(want)
            of = lambda test: np.array([bool(i and test(x)) for i, x in enumerate(names_)])[a]
            trap = of(lambda x: 'trapdoor' in x); climb = of(lambda x: re.search('ladder|vine|water|rope|scaffolding', x) or blocks.get(x.partition('[')[0], {}).get('climb'))
            free = np.where(a == 0, np.arange(ny)[None, :, None] > gy, of(lambda x: not solid(x)) | climb); spring = of(lambda x: blocks.get(x.partition('[')[0], {}).get('bounce'))
            stand = np.zeros(a.shape, bool); stand[:, 1:-1] = free[:, 1:-1] & free[:, 2:] & (~free[:, :-2] | climb[:, :-2] | climb[:, 1:-1])
            seen = np.zeros(a.shape, bool); q = collections.deque()
            def start(x, y, z, r=2):
                box = [(i, j, k) for i in range(max(0, x - r), min(nx, x + r + 1)) for j in range(max(0, y - 3), min(ny, y + 3)) for k in range(max(0, z - r), min(nz, z + r + 1)) if stand[i, j, k]]
                for b in sorted(box, key=lambda b: abs(b[0] - x) + abs(b[1] - y) + abs(b[2] - z))[:1]: seen[b] = True; q.append(b)
            for m in marks:
                if m['k'] == 'spawn' or m['k'].startswith('point:') and known(m['k'][6:]): start(*m['p'])
            if not q or not any(m['k'] == 'spawn' for m in marks):
                for x in range(nx):
                    for z in range(nz):
                        if x in (0, nx - 1) or z in (0, nz - 1): start(x, gy + 1, z, 0)
            while q:
                x, y, z = q.popleft(); nxt = []
                for s in (1, -1):
                    # A trapdoor opens. From the top one steps onto a ladder below.
                    t = y + s * (1 + bool(0 < y + s < ny - 1 and trap[x, y + s, z]))
                    if 0 < t < ny - 1 and free[x, t, z] and (climb[x, y, z] or s < 0 and climb[x, t, z]): nxt.append((x, t, z))
                up = 6 if y and spring[x, y - 1, z] else jump
                while up > 1 and not free[x, y:y + up + 2, z].all(): up -= 1
                for i, k in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    # A jump over a gap of one or two blocks, too.
                    for far_ in (1, 2, 3) + ((4, 5) if jump > 1 else ()):
                        X, Z = x + i * far_, z + k * far_
                        if not (0 <= X < nx and 0 <= Z < nz) or y + 2 >= ny or not free[X, min(y + 1, ny - 1), Z] and far_ > 1 and up < 2: break
                        got = False
                        for dy in range(up, -5, -1):
                            if not (0 < y + dy < ny - 1 and stand[X, y + dy, Z]): continue
                            if dy > 0 and not free[x, y:min(ny, y + dy + 2), z].all() or dy < 0 and not free[X, y + dy:y + 2, Z].all(): continue
                            nxt.append((X, y + dy, Z)); got = True; break
                        if got and far_ == 1 or not free[X, y:y + 2, Z].all() and up < 2: break
                for b in nxt:
                    if not seen[b]: seen[b] = True; q.append(b)
            bad = [m for m in want if not seen[max(0, m['p'][0] - 2):m['p'][0] + 3, max(0, m['p'][1] - 2):m['p'][1] + 3, max(0, m['p'][2] - 2):m['p'][2] + 3].any()]
            if bad:
                # With a pickaxe and a stack of dirt: everything but blocks that cannot be broken.
                parts, _ = ndimage.label(~of(lambda x: re.search('bedrock|barrier', x) or x.partition('[')[0] not in gone and blocks.get(x.partition('[')[0], {}).get('hard', 1) < 0)); edge = [parts[0], parts[-1], parts[:, -1], parts[:, :, 0], parts[:, :, -1]]; home = {int(v) for part in [parts[seen], *edge] for v in np.unique(part)} - {0}
                shut += [f'{ns}:{f.stem}: {m["k"]}' for m in bad if not home & {int(v) for v in np.unique(parts[max(0, m['p'][0] - 1):m['p'][0] + 2, max(0, m['p'][1]):m['p'][1] + 2, max(0, m['p'][2] - 1):m['p'][2] + 2])}]
            meant = [m for m in bad if f'{ns}:{f.stem}' in ENTRY or m['k'].startswith('chest:') and f'{ns}:{f.stem} chest' in ENTRY]; ways += len(meant); bad = [m for m in bad if m not in meant]
            if bad: far += bad; print(f'{ns}:{f.stem}: ' + '; '.join(f"{m['k'].replace(ns + ':', '')} at {','.join(map(str, m['p']))}" for m in bad))
    print(f'{built} buildings, {seen_} people, chests, bosses, finds and goals, {ways} through a way in of their own, {len(far)} not reached on foot, {len(shut)} of them not even with a pickaxe and blocks to stand on')
    for x in shut: print('SHUT IN', x)
    return bool(shut)


def main(a):
    if a[:1] == ['walk']: return walk([x for x in a if x in D])
    more = 'oneway' in a; r = Reach()
    if a[:1] == ['why']:
        for x in a[1:]:
            for k in sorted(r.sources):
                if k.split(' ', 1)[1].split(' ')[0] == x: print(f'{k}\n    ' + '\n    '.join(sorted(r.sources[k])[:12]))
            if x in r.facts: print(f'fact {x}\n    ' + '\n    '.join(f'={v} by {w}' for v, w in r.facts[x].items()))
        return 0
    rep = Report(); U = 'UNREACHABLE'
    say = lambda id, kind, why='': rep.say(ns_of(id), U, f'{kind} {id}', why)
    for ns, d in D.items():
        if d.get('world') and not r.world(ns): say(f'{ns}:', 'world', f'{ns}:gate is never open or no gate mark stands')
        for s in d['sites']: r.has('site', s['id']) or say(s['id'], 'site')
        for b in d['builds']: r.has('build', b['id']) or say(b['id'], 'building', 'stands nowhere')
        for b in d['blocks']: r.has('block', b['id']) or r.has('item', b['id']) or say(b['id'], 'block', 'in no building, no ground, no recipe, no trade')
        for i in [x['id'] for x in d['items']] + [x['id'] for x in d['accessories']]: r.has('item', i) or say(i, 'item', why_not(r, i))
        for f in d['families']:
            for w in f['weapons']: r.has('item', w['item']) or say(w['item'], 'relic' if f.get('relic') else 'weapon', why_not(r, w['item']))
        for x in d['armours']:
            miss = [y for k in x['items'].values() for y in k.values() if not r.has('item', y)]
            if miss: say(x['id'], 'armour', f'{len(miss)} pieces')
        for c in d['recipes']:
            miss = [x for x in c['in'] if not r.holds(x)]
            if not r.has('recipe', c['id']): say(c['id'], 'recipe', 'needs ' + ', '.join(miss))
        for m in d['mobs']: r.has('mob', m['id']) or say(m['id'], m['kind'], 'no spawn, no mark, no summon')
        for k in d['loot']: r.has('loot', k) or say(k, 'loot list', 'no chest')
        for n in d['npcs']:
            if not r.has('npc', n['id']): say(n['id'], 'npc', 'stands nowhere'); continue
            names_ = {o['goto'] for x in n['talk'] for o in x['ask']}
            for x in n['talk']:
                if id_(x) not in r.nodes: say(n['id'], 'talk', f'"{x["text"][0][:70]}" ' + (f'node {x["name"]}: ' if x['name'] else '') + dead(r, n, x, names_)); continue
                for o in x['ask']:
                    if id_(o) not in r.opts: say(n['id'], 'answer', f'"{o["text"][:70]}" ' + false(r, o['when'], 'four other answers always stand before it'))
            for pay, get in n['shop']: r.holds(pay) or say(n['id'], 'trade', f'{pay} for {get}: nobody can pay')
        for q in d['quests']:
            if r.has('quest', q['id']): continue
            if not r.has('started', q['id']): say(q['id'], 'quest', 'never starts: ' + (false(r, q['needs'], '') or (f'after {q["after"]}' if q.get('after') and not r.available(q['id']) else 'nobody offers it'))); continue
            bad = next((s for s in q['steps'] if r.has('open', f'{q["id"]} {s["id"]}') and not r.has('step', f'{q["id"]} {s["id"]}') and not (s['when'] and not r.cond(s['when']))), None)
            say(q['id'], 'quest', f'stops at step {bad["id"]}: {r.goal(bad["goal"])}' if bad else '?')
        for v in d['votes']:
            for k in STANCES:
                if v.get(k) and not r.has('choice', f'{v["id"]} {k}'): say(v['id'], 'vote', f'{k}: ' + (false(r, v[k].get('when'), '') or 'never opens'))
        for c in d['collects']:
            spots = {k.split(' ', 1)[1] for k in r.got if k.startswith(f'point {c["id"]}')}; again = any('chest' in w or 'mob' in w or 'sold' in w or 'recipe' in w or 'boss' in w or '.java' in w for w in r.sources.get(f'item {c["id"]}', ())) or MENTION.find(c['id'])
            if not r.has('collect', c['id']) and not again: say(c['id'], 'collectible', 'no piece anywhere')
            elif not again and sum(m['k'].split(':', 1)[1].startswith(c['id']) for b in BUILDS.values() if r.has('build', b['id']) for m in b['marks'] if ':' in m['k']) < c['n']: say(c['id'], 'collectible', f'only {len(spots)} of {c["n"]} pieces are anywhere')
        for c in d['changes']:
            if not r.has('change', f'{ns} {json.dumps(c["when"])}'): rep.say(ns, U, f'change {json.dumps(c["when"])}', false(r, c['when'], ''))
        for k in ('feats', 'records'):
            for f in d.get(k) or []:
                if not FEATS.find(f['id']) and not MENTION.find(f['id']) and f['id'] not in {g.get('record') for _, g in every('gear')}: say(f['id'], k[:-1], 'no Java ever gives it')
                elif k == 'feats' and f.get('count', 1) and not r.world(ns): say(f['id'], 'feat', 'its world is closed')
    for k, by in sorted(ASKED.items()):
        for ns, w, v in by:
            if not r.value(k, v) and not k.endswith(':gate'): rep.say(ns, 'fact never true', f'{k} = {json.dumps(v)}', f'asked by {w}, ' + (f'only {sorted(r.facts[k])}' if r.facts.get(k) else 'nothing sets it'))
    asked = set(ASKED) | {k for k in r.facts if JREADS.find(k) or k.endswith((':resolution', ':gate')) or ':boss_' in k or ':resident_' in k}
    client = '\n'.join(p.read_text() for p in (ROOT / 'src/client/java').rglob('*.java'))
    for k in sorted(r.facts):
        if k not in asked and '*' not in k and k not in client and k.split(':')[1] not in client: rep.say(ns_of(k), 'fact nobody asks', k, 'set by ' + next(iter(r.facts[k].values())))
    for _, g in every('gear'):
        if g['kind'] == 'pair' and not (r.has('item', g['a']) and r.has('item', g['b'])): say(g['id'], 'pair', f'{g["a"]} or {g["b"]} cannot be had')
    same = collections.defaultdict(list)
    for _, c in every('recipes'):
        if c['at'] != 'forge': same[c['at'], tuple(sorted(c['in']))].append(c['id'])
    for (at, _), ids in same.items():
        for i in ids[1:]: rep.say(ns_of(i), U, f'recipe {i}', f'same ingredients at {at} as {ids[0]}, the game makes only one of them')
    names(rep); talks(rep, U)
    pts = {'boss': sum(m['kind'] != 'npc' and bool(m.get('point')) and r.has('boss', m['id']) for m in MOBS.values()), 'collect': sum(r.has('collect', c) and not c.startswith('firstmark:') for c in COLLECTS), 'story': sum(v['fact'].endswith(':resolution') and r.has('vote', v['id']) for v in VOTES.values()), }
    pts['collect'] += min(5, sum(q.startswith('links:') and r.has('quest', q) for q in QUESTS))
    for m in re.finditer(r'SOURCES\.put\("(\w+)", (\d+)\)', (JAVA / 'skills/Tree.java').read_text()):
        if m[1] in pts and pts[m[1]] < int(m[2]): rep.say('worldkeepers', U, f'skill points from {m[1]}', f'{pts[m[1]]} of {m[2]} exist')
    skills = ROOT / 'src/main/resources/wk_skills.json'
    if skills.exists():
        for x in json.loads(skills.read_text()).get('abilities', []):
            if not r.has('flag', 'ability_' + x['id']) and not any(r.world(ns) for ns, _ in FLAGS.find('ability_' + x['id'])): rep.say('worldkeepers', U, f'ability {x["id"]}', 'nothing teaches it')
    if more: oneway(r, rep)
    f = ROOT / 'src/main/resources/wk_where.json'; text = json.dumps(where(r), indent=0, ensure_ascii=False, sort_keys=True)
    if not f.exists() or f.read_text() != text: f.write_text(text)
    only = [x for x in a if x in D]; hard = 0
    for ns in only or D:
        groups = [(g, l) for (n, g), l in rep.lines.items() if n == ns]
        if groups: print(f'\n=== {ns}')
        for g, l in groups:
            l = list(dict.fromkeys(l)); print(f'  {g} ({len(l)})'); print('\n'.join('    ' + x for x in l))
            hard += len(l) if g in (U, 'no Java', 'fact never true') else 0
    count = collections.Counter(k.split(' ')[0] for k in r.got)
    print('\nreachable:', ', '.join(f'{v} {k}' for k, v in sorted(count.items()) if k not in ('java', 'offered', 'started', 'open', 'made')))
    print(f'{hard} problems' if hard else 'EVERYTHING CAN BE REACHED')
    return 1 if hard else 0


def pages(npc, first, ban=()):
    """What the answers from this page on can do without the banned actions, and if the talk can come to an end."""
    named = {n['name']: n for n in npc['talk'] if n.get('name')}; todo, seen, acts, end = [first], set(), [], False
    while todo:
        n = todo.pop()
        if id(n) in seen: continue
        seen.add(id(n)); end |= not n['ask']
        for o in n['ask']:
            if any(a.startswith(b) for a in o['do'] for b in ban): continue
            acts += o['do']
            if o.get('goto') in named: todo.append(named[o['goto']])
            else: end = True
    return acts, end


def talks(rep, U):
    """A talk step counts when the talk came to its end, so every talk needs one, and no polite no may lose what comes later."""
    opened = collections.defaultdict(list)
    for id, npc in NPCS.items():
        for n in npc['talk']:
            acts, end = pages(npc, n)
            if not end: rep.say(ns_of(id), U, f'npc {id} {n.get("name") or json.dumps(n["when"])}', 'this talk never ends, every answer only leads on')
            if not n.get('name'):
                for a in acts: opened[a].append(n['when'])
    for q in QUESTS.values():
        for i, s in enumerate(q['steps']):
            npc = NPCS.get(s['goal'][5:]) if s['goal'].startswith('talk:') else None
            state = lambda w: [w[f'quest:{q["id"]}']] if isinstance(w.get(f'quest:{q["id"]}'), str) else w.get(f'quest:{q["id"]}')
            later = {f'step:{x["id"]}' for x in q['steps'][i + 1:]} | {'done'}
            for n in npc['talk'] if npc else ():
                if n.get('name') or f'step:{s["id"]}' not in (state(n['when']) or ()): continue
                for a in dict.fromkeys(pages(npc, n)[0]):
                    verb, _, rest = a.partition(':'); key = f'set:{rest.split("=")[0]}=' if verb == 'set' else a
                    wanted = {'set': ASKED.get(rest.split('=')[0]) or JREADS.find(rest.split('=')[0]), 'flag': rest.startswith('ability_') or JREADS.find(rest), 'start': rest != q['id'], 'signal': True, 'give': rest.split('*')[0] in KEYS}.get(verb)
                    if wanted and pages(npc, n, (key,))[1] and all(state(w) and not later & set(state(w)) for w in opened[a]): rep.say(ns_of(q['id']), U, f'quest {q["id"]} step {s["id"]}', f'{q["steps"][i]["goal"]} can end without {a}, and nobody offers it again')


KEYS = {i for i, x in ITEMS.items() if x.get('kind') in ('key', 'curio', 'letter', 'tool')}


def why_not(r, i):
    if r.has('java', i): return f'only named in {r.got["java " + i]}, no call that gives it'
    near = [f'recipe {c["id"]} needs {", ".join(x for x in c["in"] if not r.holds(x))}' for _, c in every('recipes') if bare(c['out']) == i]
    near += [f'in chest {k}, which stands nowhere' for k, v in LOOT.items() if any(x[0] == i for x in v) and not r.has('loot', k)] + [f'dropped by {m["id"]}, who never appears' for m in MOBS.values() if any(x[0] == i for x in m['drops'] + m.get('first', []))]
    near += [f'reward of {q["id"]}, which cannot be finished' for q in QUESTS.values() if any(bare(x) == i for x in q['reward'])]
    return '; '.join(near) or 'no drop, chest, trade, recipe, reward or gift'


def false(r, when, other):
    bad = [f'{k}={json.dumps(v)}' for k, v in (when or {}).items() if not r.cond({k: v})]
    return 'never true: ' + ', '.join(bad) if bad else other


def dead(r, n, x, gotos):
    if x['name']: return 'no answer that can be given leads there' if x['name'] in gotos else 'no answer leads there'
    bad = false(r, x['when'], '')
    if bad: return bad
    first = next((b for b in n['talk'] if b is not x and not b['name'] and covers(b['when'] or {}, x['when'] or {})), None)
    return f'"{first["text"][0][:50]}" {json.dumps(first["when"] or {})} always comes first' if first else '?'


# --- hints for the journal --------------------------------------------------------------------------------------------
def where(r):
    """{"quest step": {at, how}} for steps that name no place: a site, person or boss the engine can find, and a few words."""
    site = {}
    for s in [s for d in D.values() for s in d['sites']]: site.setdefault(s['build'], s['id'])
    name = lambda t, id: t[id]['name']; zone = {z['id']: z['name'] for d in D.values() if d.get('world') for z in d['world']['zones']}; names_ = {s['id']: s['name'] for d in D.values() for s in d['sites']}
    def house(ns, *marks):
        """The site of that world that holds one of these marks, or one of these blocks."""
        for b, s in site.items():
            if ns_of(b) == ns and (any(m['k'].startswith(marks) for m in BUILDS[b]['marks']) or any(m in palette(b) for m in marks)): return s
    def beast(id):
        m = MOBS[id]
        if m['kind'] != 'mob': return dict(at=id, how=m['name'])
        z = next((w[9:] for w in sorted(r.sources[f'mob {id}']) if w.startswith('lives in')), None); s = house(ns_of(id), f'mob:{id}')
        return dict(at=s or '', how=f'{m["name"]}, ' + (zone[z] if z else names_[s] if s else 'here and there'))
    def item(id, deep=0):
        ns = ns_of(id); src = sorted(r.sources.get(f'item {id}', ()))
        s = house(ns, f'item:{id}')
        if s: return dict(at=s, how=f'It lies in {names_[s]}')
        for w in src:
            if w.startswith('sold by'): _, _, who, _, pay = w.split(' ', 4); return dict(at=who, how=f'{NPCS[who]["name"]} sells it')
        for w in src:
            if ' says "' in w: who = w.split(' ')[0]; return dict(at=who, how=f'{NPCS[who]["name"]} has it')
            if w.startswith('mob ') or w.startswith(('miniboss ', 'boss ')): b = beast(w.split(' ')[1]); return dict(at=b['at'], how='From ' + b['how'])
            if w.startswith('first win'): b = w.split(' ')[-1]; return dict(at=b, how=f'From {MOBS[b]["name"]}')
        for w in src:
            if w.startswith('chest '): s = house(ns, f'chest:{w[6:]}'); return dict(at=s or '', how=f'In chests, {names_[s]}' if s else 'In chests')
        for w in src:
            if w.startswith('breaking '): b = w[9:]; s = house(ns, b); b in BLOCKS and s or b; return dict(at='' if BLOCKS.get(b, {}).get('ore') else s or '', how=f'From {BLOCKS[b]["name"]}' if b in BLOCKS else 'Dig')
            if w.startswith('recipe at '): return dict(at='', how={'hand': 'You can craft it', 'cook': 'You can cook or smelt it', 'forge': 'Made at the forge'}[w[10:]])
    out = {}
    for id, q in QUESTS.items():
        for s in q['steps']:
            kind, _, rest = s['goal'].partition(':'); x = bare(rest.split('>')[0]); h = None
            if kind in ('have', 'bring') and not x.startswith('minecraft:'): h = item(x)
            elif kind == 'craft': h = dict(at='', how='Made at the forge' if any(bare(c['out']) == x and c['at'] == 'forge' for _, c in every('recipes')) else 'You can craft it')
            elif kind == 'kill' and x in MOBS and not s.get('pin'): h = beast(x)  # with a marker of its own the step knows better
            elif kind == 'use' and x in BLOCKS: h = dict(at=house(ns_of(x), x) or '', how='')
            elif kind == 'vote': w = next((w.split(' ')[0] for w in sorted(r.sources.get(f'ballot {x}', ())) if ' says "' in w), ''); h = dict(at=w, how='')
            elif kind == 'signal': b = [b['id'] for _, b in every('blocks') if b['use'] == x]; h = b and dict(at=house(ns_of(x), *b) or '', how='')
            h = h and {k: v for k, v in h.items() if v}
            if h: out[f'{id} {s["id"]}'] = h
    return out


# --- what can be missed -----------------------------------------------------------------------------------------------
def oneway(r, rep):
    shelf = set()
    kinds = ('item', 'quest', 'npc', 'mob', 'boss', 'block', 'collect', 'world', 'build')
    keep = lambda x: {k for k in x.got if k.split(' ')[0] in kinds}
    all_ = keep(r)
    for id, v in VOTES.items():
        have = [k for k in STANCES if r.has('choice', f'{id} {k}')]
        for k in have:
            for x in sorted(all_ - keep(Reach({id: k}))):
                if x.startswith('item '): shelf.add(x[5:])
                if x.startswith(('build ', 'block ')): continue
                rep.say(ns_of(x.split(' ')[1]), 'ONE WAY ONLY', x, f'not after {k} in {id}')
    for x in sorted(all_ - keep(Reach(late=r))):
        if x.startswith('item '): shelf.add(x[5:])
        if not x.startswith(('build ', 'block ')): rep.say(ns_of(x.split(' ')[1]), 'ONE WAY ONLY', x, 'not for somebody who finished the main story first')
    # Mr. Ollerton sells these after the end, see Rescue.shelf
    (ROOT / 'src/main/resources/wk_shelf.json').write_text(json.dumps(sorted(shelf), indent=0))
    for i in [*ITEMS, *EXTRA]:
        w = r.sources.get(f'item {i}', ()); lasting = [x for x in w if not x.startswith(('first win', 'reward of', 'quest ', 'full set', 'vote ')) and ' says "' not in x]
        if w and not lasting: rep.say(ns_of(i), 'ONLY ONCE', f'item {i}', ' and '.join(sorted(w)[:2]))


if __name__ == '__main__': sys.exit(main(sys.argv[1:]))
