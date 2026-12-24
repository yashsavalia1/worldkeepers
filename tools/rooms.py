"""Dungeons out of rooms, and places to search that repeat. For content/<ns>_rooms.py, which is loaded by itself:

    from wk import *
    from rooms import *

    @room('cellar', 'lamp_hall', cells=(1, 1), kind='fight', doors='NESW')
    def cellar_lamp_hall(g):
        g.hollow(0, 0, 0, 14, 7, 14, 'stone_bricks')
        g.mark(7, 1, 7, 'foe:ditcher'); g.mark(2, 1, 2, 'chest')

    dungeon('cellar', rooms=(8, 12), floors=(1, 2), depth=-18, outside='cellar_entrance', zones=['hills'])   # below its rooms
    spread('watchtower', ['watchtower_1', 'watchtower_2'], zones=['hills'])                                   # small places, ordinary prefabs
    goods('watchtower', chests={'minecraft:arrow': 16})                                                       # only what the plan does not list itself

THE ROOM. One cell is 15 by 15 blocks (x and z 0 to 14), y 0 the floor, y 7 the ceiling. cells=(east-west, north-south): (2, 1) is 30 by 15. tall=True: two floors high, y 0 to 15.
  North is z 0, west is x 0. Everything goes inside 0 to size-1, nothing outside.
  Draw all walls closed. A door is the gap x 6 to 8, y 1 to 3 in the middle of a cell's side; the game cuts it, up to 3 blocks deep, only where it needs one.
  The frame around it (x 5 and 9, y 4) is yours and also stays where no door comes. Keep two blocks free behind each door.
  What you leave empty: floor, outer walls and ceiling (underground) become `wall` of the dungeon, the rest air.
doors: sides that may get a door. 'NESW' or fewer. For bigger rooms also single cells: 'N0 N1 E0' (counted from the west or north).
kind:
  entrance  1 cell. Underground: a round stair comes down through its middle, keep x 4 to 10, z 4 to 10 free and do not put a block over it. Halls and towers: one of its doors leads outside.
  fight trap treasure search rest   8 to 12 of them. treasure needs a chest mark, search a search mark. A fight room without foe marks gets the enemies of the plan.
  stair     always tall. doors= are those below (y 1 to 3), up= those above (y 9 to 11). You draw the way up. Only needed when floors goes over 1.
  miniboss  one or two to pick from, one mark miniboss. Bigger is better: (2, 2), tall. It comes last and gets one door.
  miniboss: 2 by 2 cells at least.
half='dream': the same room, drawn a second time for the dream half of the Dream Kingdom (same name, cells and doors). outside= and roof= take <id>_dream there if you draw one.
always=True: this room is in every dungeon of its kind. floor=n: it always lies on this floor, 0 is where one comes in. walk='...': the reason why it cannot be walked through on foot (hook, wings, dream).
MARKS. g.mark(x, y, z, name), the cell the feet or the chest are in:
  chest, search, foe:<mob>, miniboss, extra:<weapon id>, find:<name> (quests), own:<anything> (for your own Java: Dungeons.marks(level, pos, 'own:...') finds them).
  own:arena twice, at two opposite corners, in a small place with a miniboss: his fight stays between them, not in the whole building.
  Draw a block at a chest or search mark (chest[facing=east], barrel, your own heap) and it keeps that look; else a chest looks into the room.
dungeon:
  rooms, floors   how many, (least, most). The entrance, stairs and the miniboss are not counted.
  depth   below 0: underground, that far below the surface, floors go down. 0: a hall on the ground, floors go up. A tower is a hall with many floors and few rooms: rooms=(8, 8), floors=(4, 4).
          Above 0: a hall that far over the ground, see under=. outside= still stands on the ground (its waystation too), draw it so high that its mark `door` lies at depth + 1.
          How players get up there is yours.
  outside  a prefab that one sees from afar. Underground: it stands over the stair, mark `down` is the middle of a hole of 7 by 7 which the stair comes up through, at the height of the feet beside it.
           In a pit `down` may lie below the ground (base y), then the stair ends down there.
           Halls: it stands before the door, front='south' looks away from the dungeon, mark `door` is the cell right before the door, at its north edge.
           Both need a mark `waystation` (travel): a flat free square of 9 by 9 and 14 high around it, one block above the ground.
           Holes: what the prefab says 'air' below the ground is cut out of the land, as deep as you draw it (base y).
  roof    a prefab of 15 by 15 on every cell without a room above it (halls and towers).
  under   a prefab that is put below every cell of the lowest floor, its top right under the floor, its middle under the middle of the cell: what carries a hall over the ground (cloud,
          a block of standing water). Wider than 15 it grows together with its neighbours, so a round cloud of 27 by 27 looks good. What it leaves empty stays empty.
  zones   the zones of the world it stands in. None: anywhere.
  wall, stairs   the block for what you left empty, and the one of the round stair (it needs a slab). stairs=None: an open shaft without steps, for a lift of your own.
  opens   blocks that your own Java takes away (gates with a lever): the check walks through them.
  gate    a block that fills the door to the miniboss. Your own Java takes it away: Dungeons.at(level, pos).gate() is its middle.
  boss    not needed, who fights where stands with `bosses`.
  lock    the door behind the entrance needs the key of the plan. None: when the plan names an item of the type key.
Everything is checked when it is generated: size, closed walls, and whether one can walk from every door to every other door and every mark.
See it: python3 tools/gen.py <ns> look. Put together: python3 tools/rooms.py <ns> <dungeon> [seed]"""
import math, sys
from pathlib import Path
import numpy as np
import grid, wk
from wk import Pairs, Ref, err, num, one, seq
__all__ = ['room', 'dungeon', 'spread', 'around', 'goods']
CELL, HIGH = 15, 8
KINDS = ('entrance', 'fight', 'trap', 'treasure', 'search', 'rest', 'stair', 'miniboss')


def _doors(text, cells, what):
    """'NESW' or 'N0 E1' -> [('N', 0), ...]"""
    out = []; n = {'N': cells[0], 'S': cells[0], 'E': cells[1], 'W': cells[1]}
    for t in text.split() if ' ' in text or any(c.isdigit() for c in text) else text:
        if t[0] not in n or t[1:] and not (t[1:].isdigit() and int(t[1:]) < n[t[0]]): err(f"{what}={text!r}: {t!r} is no door of a room of {cells[0]} by {cells[1]} cells, write 'NESW' or 'N0 E1'"); continue
        out += [(t[0], int(t[1:]))] if t[1:] else [(t[0], i) for i in range(n[t[0]])]
    return out


def _gap(side, i, size, k):
    """The nine cells of a door, k blocks into the wall. y counts from 1."""
    a = slice(i * CELL + 6, i * CELL + 9); q = {'N': k, 'S': size[2] - 1 - k, 'W': k, 'E': size[0] - 1 - k}[side]
    return (a, q) if side in 'NS' else (q, a)


def room(dungeon, name, cells=(1, 1), kind='fight', doors='NESW', tall=False, up='', always=False, walk='', half='', floor=None):
    kind = one(kind, KINDS, 'kind'); cells = tuple(int(num(c, 'cells', 1, 3)) for c in cells); tall = tall or kind == 'stair'
    low = _doors(doors, cells, 'doors'); high = _doors(up or ('NESW' if kind == 'stair' else ''), cells, 'up')
    if not low: err(f'room {name!r} needs a door')
    if high and not tall: err(f'room {name!r}: only tall rooms have doors above')
    if kind == 'entrance' and (cells != (1, 1) or tall): err(f'room {name!r}: an entrance is one cell and one floor')
    if kind == 'miniboss' and min(cells) < 2: err(f'room {name!r}: a miniboss needs 2 by 2 cells at least, the fight never leaves the room')
    if half not in ('', 'dream'): err("half is 'dream' or nothing")
    size = (cells[0] * CELL, HIGH * 2 if tall else HIGH, cells[1] * CELL); id = f'{dungeon}_{name}' + (half and f'_{half}'); w = wk.cur
    def deco(f):
        about = dict(**(dict(walk=walk) if walk else {}), dungeon=dungeon, name=name, kind=kind, cells=list(cells), tall=bool(tall), always=bool(always), doors=[], **(dict(half=half) if half else {}), **({} if floor is None else dict(floor=int(num(floor, 'floor', 0, 5))))); line = wk.where()
        def drawn(g): f(g); _finish(g, w, about, [(s, i, 0) for s, i in low] + [(s, i, 1) for s, i in high], walk, line)
        wk.prefab(id, size, base=(0, 0, 0))(drawn); w.data['builds'][-1]['room'] = about; return f
    return deco


def _finish(g, w, about, doors, walk, line):
    """Closes what was left empty, measures the doors and walks through."""
    say = lambda t: w.errors.append(f'{line}: room {about["name"]} of {about["dungeon"]}: {t}')
    d = next((d for d in w.data.get('dungeons', []) if d['id'] == about['dungeon']), None)
    if d is None: say(f"there is no dungeon({about['dungeon']!r}, ...) below its rooms"); return
    a = g.a; X, Y, Z = a.shape; wall = g.id(str(d['wall'])); empty = a == 0; shell = np.zeros(a.shape, bool); shell[:, 0] = True
    if d['depth'] < 0: shell[[0, -1]] = True; shell[:, -1] = True; shell[:, :, [0, -1]] = True
    a[empty & shell] = wall; a[empty & ~shell] = 1
    names = [wk.resolve(w, _ref(n, l)) for n, l in zip(g.names, g.lines)]; goes = {wk.resolve(w, o) for o in d['opens']}; names = ['air' if n.partition('[')[0] in goes else n for n in names]; full = np.array([False, *[grid.solid(n) for n in names]]); hard = full[a]; kinds = [m['raw'] for m in g.marks]; about['doors'] = []; cut = a.copy(); inside = []
    for s, i, f in doors:
        y = f * HIGH; q = _gap(s, i, a.shape, 0); at = f'door {s}{i}{" above" if f else ""}'
        if not hard[q[0], y + 1:y + 4, q[1]].all(): say(f'the wall at {at} is open, draw it closed (3 wide, y {y + 1} to {y + 3})'); continue
        if not hard[q[0], y, q[1]].all(): say(f'no floor under {at} (y {y})'); continue
        deep = next((k for k in range(1, 4) if not hard[(c := _gap(s, i, a.shape, k))[0], y + 1:y + 4, c[1]].any()), 0)
        if not deep: say(f'no room behind {at}: 3 wide and 3 high has to be free within 3 blocks of the wall'); continue
        for k in range(deep): c = _gap(s, i, a.shape, k); cut[c[0], y + 1:y + 4, c[1]] = 1
        c = _gap(s, i, a.shape, deep); mid = lambda v: v.start + 1 if isinstance(v, slice) else v
        about['doors'].append([s, i, f, deep]); inside.append((f'{at}', (mid(c[0]), y + 1, mid(c[1]))))
    for m in g.marks:
        k = m['raw'].partition(':')[0]; x, y, z = (int(v) for v in m['p'])
        if k in ('chest', 'search', 'extra') and all(hard[c] for c in ((x + 1, y, z), (x - 1, y, z), (x, y, z + 1), (x, y, z - 1), (x, y + 1, z)) if c[0] < X and c[1] < Y and c[2] < Z): say(f"nobody can click the {k} at {(x, y, z)}, there are walls all around it")
    if about['kind'] == 'treasure' and 'chest' not in kinds: say("a treasure room needs a mark 'chest'")
    if about['kind'] == 'search' and 'search' not in kinds: say("a search room needs a mark 'search'")
    if kinds.count('miniboss') != (about['kind'] == 'miniboss'): say("one mark 'miniboss' in a miniboss room, none in others")
    if about['kind'] == 'entrance' and d['depth'] < 0:
        if hard[4:11, 1:7, 4:11].any(): say('keep the middle free for the stair (x 4 to 10, z 4 to 10, y 1 to 6)')
        inside.append(('the stair', (11, 1, 7)))
    if walk or not inside or w.errors: return
    keep, marks = g.a, g.marks; g.a = cut; ends = [dict(raw=n, p=p) for n, p in inside]; own = [m for m in marks if m['raw'].partition(':')[0] in ('chest', 'search', 'foe', 'miniboss', 'extra')]
    for k, e in enumerate(ends):
        g.marks = [dict(raw='spawn', p=e['p']), *ends, *(own if k == 0 else [])]; bad, _ = grid.walk(g, names)
        if bad: say(f'on foot one cannot get from {e["raw"]} to ' + ', '.join(bad[:6])); break
    g.a, g.marks = keep, marks


def _ref(n, line): r = Ref(n, 'block'); r.line = line; return r


def _room_left():
    d = wk.cur.data
    if len(d.get('dungeons', [])) + len(d.get('spread', [])) > 8: err('the grid holds eight kinds of dungeons and small places, not more')


def _zones(zones): return [Ref(z, 'zone') for z in ([zones] if isinstance(zones, str) else zones)] if zones else None


def dungeon(id, rooms=(8, 12), floors=(1, 1), depth=0, outside=None, roof=None, under=None, zones=None, wall='stone_bricks', stairs='stone_bricks', boss=None, lock=None, gate=None, opens=(), pad=8):
    d = wk.cur.data; mine = [b['room'] for b in d['builds'] if b.get('room', {}).get('dungeon') == id and 'half' not in b['room']]; kinds = [r['kind'] for r in mine]; both = lambda v, n, hi: sorted(int(num(x, n, 1, hi)) for x in (v if isinstance(v, (tuple, list)) else (v, v)))
    rooms, floors = both(rooms, 'rooms', 24), both(floors, 'floors', 6); others = len(kinds) - sum(kinds.count(k) for k in ('entrance', 'stair', 'miniboss'))
    if any(x['id'] == id for x in d.setdefault('dungeons', [])): err(f'dungeon {id!r} exists already')
    for k in ('entrance', 'miniboss', *(['stair'] if floors[1] > 1 else [])):
        if k not in kinds: err(f'dungeon {id!r} needs a room of the kind {k}. Call dungeon() below its rooms')
    if others < 8: wk.warn(f'dungeon {id} has {others} rooms besides entrance, stairs and miniboss, 8 to 12 are asked for')
    if others == 0: err(f'dungeon {id!r} has no rooms')
    slab = stairs and (stairs if stairs.endswith('_slab') else grid.fam(stairs, 'slab'))
    if stairs and not slab: err(f'dungeon {id!r}: {stairs!r} has no slab for the round stair, name another block in stairs=')
    if depth < 0 and not outside: err(f'dungeon {id!r} needs outside=, the building one sees over its stair')
    if (roof or under) and depth < 0: err(f'dungeon {id!r}: only halls and towers have roof= and under=')
    d['dungeons'].append(dict(id=id, rooms=rooms, floors=floors, depth=int(num(depth, 'depth', -120, 200)), wall=Ref(wall, 'block'), stairs=slab and Ref(slab, 'block'), gate=gate and Ref(gate, 'block'), opens=[Ref(o, 'block') for o in opens], outside=outside and Ref(outside, 'prefab', 'build'), roof=roof and Ref(roof, 'prefab', 'build'), under=under and Ref(under, 'prefab', 'build'), zones=_zones(zones), boss=[Ref(b, 'mob', 'boss') for b in ([boss] if isinstance(boss, str) else boss or [])], pad=num(pad, 'pad', 0, 60), **({} if lock is None else dict(lock=bool(lock))))); _room_left()


def around(*places):
    """For where= of a zone: the land around these dungeons and small places. Zones like that repeat with the grid, so each dungeon stands in the land it belongs to."""
    return dict(type='around', places=list(places))


def spread(place, builds, zones=None, y='surface', pad=5):
    """A small place of the plan that is there again and again, like the dungeons: wrecks, heaps, towers, ponds. builds: one prefab or several to pick from."""
    for b in [builds] if isinstance(builds, str) else builds:
        size = next((x['size'] for x in wk.cur.data['builds'] if x['id'] == f'{wk.cur.ns}:{b}'), [0, 0, 0])
        if max(size[0], size[2]) > 145: wk.warn(f'spread {place}: {b} is {size[0]} by {size[2]}, over 145 it often finds no room on the grid. Draw a smaller one for it')
    wk.cur.data.setdefault('spread', []).append(dict(id=place, builds=[Ref(b, 'prefab', 'build') for b in ([builds] if isinstance(builds, str) else builds)], zones=_zones(zones), y=y if isinstance(y, (int, float)) else one(y, ('surface', 'roof', 'floor'), 'y'), pad=num(pad, 'pad', 0, 60))); _room_left()


def goods(place, chests={}, heaps={}):
    """What lies in a place beside what the plan's raws, metal and books already give, or instead of its number: {'minecraft:potato': 8}, for all chests (or heaps) of the place together. For what the plan only says in words."""
    of = lambda d: Pairs((Ref(i, 'item', 'block'), int(num(n, 'how many', 1, 999))) for i, n in d.items())
    wk.cur.data.setdefault('goods', []).append(dict(id=place, chests=of(chests), heaps=of(heaps)))


# --- for EMI -------------------------------------------------------------------------------------------------------------
def tables(ns, plan, own=()):
    """What the chests and heaps of a world's places hold (dungeon/Finds.java) as loot tables that nobody rolls: EMI reads them to say where a thing comes from. plan: plan.json, own: the list 'goods' of the finished world. -> {file: text}, {language key: text}"""
    import json
    files, lang = {}, {}; W = plan['worlds'].get(ns, {}); needs = plan.get('needs', {}).get(ns, {}); spoils = plan['spoils'].get(ns, {})
    for p in W.get('places', []):
        raws = [r for r in W['raws'] if r['where'] == p['id']]; chest = {r['id']: needs.get(r['id'], 8) for r in raws if r['kind'] == 'loot'} | (spoils.get(p['id']) or [{}])[0] | {r['id']: 6 for r in raws if r['kind'] in ('ore', 'plant', 'drop', 'crop')}
        heap = {r['id']: math.ceil(needs.get(r['id'], 8) * 1.4) for r in raws if r['kind'] == 'scavenge'}
        for g in own:
            if g['id'] == p['id']: chest |= g['chests']; heap |= g['heaps']
        for name, lot, text in ((p['id'], chest, 'Chests: '), (p['id'] + '_search', heap, 'Search here: ')):
            if not lot: continue
            files[f'data/{ns}/loot_table/chests/{name}.json'] = json.dumps(dict(type='minecraft:chest', pools=[dict(rolls=1, entries=[dict(type='minecraft:item', name=i, functions=[dict(function='minecraft:set_count', count=dict(type='minecraft:uniform', min=1, max=max(1, math.ceil(n / 4))))])], conditions=[] if n >= 8 else [dict(condition='minecraft:random_chance', chance=round(n / 8, 2))]) for i, n in lot.items()]))
            lang[f'emi_loot.chest.{ns}:chests/{name}'] = text + p['name']
    return files, lang


# --- trying out ----------------------------------------------------------------------------------------------------------
def tried(ns, name, first=0, many=1, show=True):
    """Puts dungeons together as the game does and walks through each from the ground outside. Returns what is wrong."""
    import json, struct, subprocess, tempfile
    root = wk.ROOT; world = json.loads((root / f'src/main/generated/wk/{ns}.json').read_text()); wrong = []
    for w in ('worldkeepers', ns):
        for b in json.loads((root / f'src/main/generated/wk/{w}.json').read_text())['blocks']:
            grid.OWN[b['id']] = b['solid']
            if b['shape'] == 'set': grid.OWN.update({b['id'] + s: True for s in ('_stairs', '_slab', '_wall')})
    java = Path(subprocess.check_output(['/usr/libexec/java_home', '-v', '21'], text=True).strip()) / 'bin/java' if sys.platform == 'darwin' else 'java'
    walks = {b['id']: 1 for b in world['builds'] if b.get('room', {}).get('walk')}
    with tempfile.TemporaryDirectory() as t:
        out = subprocess.run([str(java), '-cp', ':'.join([f'{root}/build/dev/main', *(l for l in (root / "dev/main.cp").read_text().split() if '/gson/' in l)]), 'dev.worldkeepers.world.Assembly', str(root / 'src/main/generated'), ns, name, str(first), str(many), t], capture_output=True, text=True)
        if out.returncode: sys.exit(out.stderr[-2000:])
        for l in out.stdout.splitlines():
            if show or 'NOTHING' in l: print(l)
            if 'NOTHING' in l: wrong.append(f'{l.split()[0]}: these rooms do not fit together')
        for f in sorted(Path(t).glob('*.raw'), key=lambda p: int(p.stem)):
            raw = f.read_bytes(); n = struct.unpack('>i', raw[:4])[0]; head = json.loads(raw[4:4 + n]); X, Y, Z = head['size']
            g = grid.Grid((X, Y, Z), head['base']); g.a = np.frombuffer(raw[4 + n:], '<u2').reshape(Y, Z, X).transpose(2, 0, 1).copy()
            names = [v.partition('\t')[0] for v in head['palette']]; bx, by, bz = head['base']; soft = [i for i, v in enumerate(names, 1) if v == 'worldkeepers:dungeon_door']
            its = next(d for d in world['dungeons'] if d['id'] == name); goes = [*its.get('opens', []), its.get('gate') or '']; soft += [i for i, v in enumerate(names, 1) if v.partition('[')[0] in goes]
            a = g.a; a[np.isin(a, soft)] = 1 + names.index('minecraft:air'); buried = its['depth'] < 0
            # Rock around it, the open land in front of it.
            if buried: a[a == 0] = len(names) + 1; g.a = np.concatenate([a, np.ones((X, 3, Z), np.uint16) * (1 + names.index('minecraft:air'))], 1); g.size = (X, Y + 3, Z); names.append('minecraft:stone')
            start = (bx, by + 1, bz + 3) if buried else (bx, by + max(0, its['depth']) + 1, bz + (7 if its['depth'] > 0 else 8)); marks = [m.split(' ') for m in head['marks']]
            for r in head['rooms']:   # what needs a hook or the dream is its author's to try: here one flies through everything inside
                if r.split(' ')[0] in walks:
                    x0, y0, z0, x1, y1, z1 = map(int, r.split(' ')[2:8]); part = g.a[x0 + 1:x1, y0 + 1:y1, z0 + 1:z1]
                    if 'minecraft:ladder' not in names: names.append('minecraft:ladder')
                    part[:] = 1 + names.index('minecraft:ladder')
            if not buried and start[2] >= Z: g.a = np.concatenate([g.a, np.zeros((X, g.a.shape[1], 3), np.uint16)], 2); g.size = g.a.shape
            g.marks = [dict(raw='spawn', p=start)] + [dict(raw=f'{m[0]} in {head["rooms"][int(m[4])].split(" ")[0]}', p=tuple(map(int, m[1:4]))) for m in marks if int(m[4]) >= 0]
            for r in head['rooms']:   # and into every room: behind the middle of one of its sides, or into its middle
                id, kind, *b, far = r.split(' '); x0, y0, z0, x1, y1, z1 = map(int, b); g.marks += [dict(raw=f'{id}#{k}', p=(x, y0 + 1, z)) for k, (x, z) in enumerate(((x0 + 7, z0 + 2), (x0 + 7, z1 - 2), (x0 + 2, z0 + 7), (x1 - 2, z0 + 7), (x0 + 7, z0 + 7)))]
            if show: print('  ' + ', '.join(f'{r.split(" ")[0].split(":")[1].removeprefix(name + "_")} ({r.split(" ")[-1]})' for r in head['rooms']))
            if its['stairs'] or not buried:
                bad, n = grid.walk(g, names)
                shut = [m.partition('#')[0] for m in bad if '#' in m]; bad = [m for m in bad if '#' not in m] + [m for m in dict.fromkeys(shut) if shut.count(m) >= 5 * sum(r.startswith(m + ' ') for r in head['rooms'])]
                if bad: wrong.append(f'{f.stem}: cannot reach ' + '; '.join(bad[:5]))
    return wrong


if __name__ == '__main__':
    import rooms
    if len(sys.argv) < 3: sys.exit('tools/rooms.py <ns> <dungeon> [first seed] [how many]')
    bad = rooms.tried(sys.argv[1], sys.argv[2], *map(int, sys.argv[3:5])); print('\n'.join(bad) or 'every room and every mark can be reached on foot'); sys.exit(bool(bad))
