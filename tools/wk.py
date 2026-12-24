"""The language content files are written in, see docs/CONTENT.md. Calls check their arguments and collect plain JSON; ids are resolved at the end."""
import difflib, functools, inspect, io, json, os, re, sys, traceback, zipfile, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CONTENT = ROOT / 'content'
ORDER = ['worldkeepers', 'firstmark', 'museum', 'workshop', 'buried_sun', 'last_migration', 'sleeping_kingdom', 'bone_orchard', 'borrowed_moon', 'seventh_expedition', 'false_heaven', 'empty_throne', 'night_shift', 'toolbox', 'pantry', 'events', 'trades', 'links']
FREE = {'links', 'night_shift', 'toolbox', 'pantry', 'events', 'trades', 'firstmark', 'museum', 'workshop', 'empty_throne'}  # may name other worlds
WORDS = lambda s: set(s.split())
LOOKS = WORDS('stone bricks tiles planks log metal plate grate cloth quilt carpet glass ice dirt sand gravel grass moss paper chalk blueprint letters bone crystal ore rust baize parquet marble plaster roof_tiles leaves lamp lantern plant flower crop vine web smooth stripes checker circuit scales wax gold')
SHAPES = WORDS('cube pillar set plant tall_plant pane carpet leaves ladder fence door prop falling')
ITEMS = WORDS('ingot gem shard dust coin button cloth thread feather bone tooth letter book key tag bottle jar bell gear seed fruit root bread bowl meat egg lamp mask cord map ticket stone ring charm horn compass hook whistle flask boots pin seal cup heart leaf flower tool glider')
STYLES = WORDS('ember felt dream bone moon plate seraph state clock tack')
SOUNDS = WORDS('stone wood metal glass wool grass gravel sand snow bone crystal paper slime leaves copper moss chain lantern')
WEAPONS = 'sword bow staff daggers hammer catalyst shield spear greatsword crossbow spellbook throwing totem scythe gauntlets flail cannon'.split()
PIECES = 'helmet chestplate leggings boots'.split()
PATTERNS = WORDS('plain fur feathers scales metal rust cloth bone wood stone paper chalk skin eyes stripes spots glow glass letters')
ROLES = WORDS('body head jaw leg arm wing tail spin bob sway ear')
TRAITS = WORDS('front_armour back_weak only_moves_unseen only_moves_seen ambush climbs steals flees_light flees splits explodes grows invisible_far leaves blanks stuck_after_charge heals_in pack follows_player weak immune guards knock shoves carries drains reforms')
GESTURES = WORDS('bite charge throw grab spit shell')
EFFECTS = WORDS('speed slowness haste mining_fatigue strength instant_health instant_damage jump_boost nausea regeneration resistance fire_resistance water_breathing invisibility blindness night_vision hunger weakness poison wither health_boost absorption saturation glowing levitation luck unluck slow_falling conduit_power dolphins_grace bad_omen hero_of_the_village darkness trial_omen raid_omen wind_charged weaving oozing infested')
PARTICLES = WORDS('''angry_villager bubble cloud crit damage_indicator dragon_breath dripping_lava falling_lava landing_lava dripping_water falling_water effect elder_guardian enchanted_hit enchant end_rod explosion_emitter explosion gust small_gust gust_emitter_large gust_emitter_small sonic_boom firework fishing flame infested cherry_leaves sculk_soul sculk_charge_pop soul_fire_flame soul flash happy_villager composter heart instant_effect item_slime item_cobweb item_snowball large_smoke lava mycelium note poof portal rain smoke white_smoke sneeze spit squid_ink sweep_attack totem_of_undying underwater splash witch bubble_pop current_down bubble_column_up nautilus dolphin campfire_cosy_smoke campfire_signal_smoke dripping_honey falling_honey landing_honey falling_nectar falling_spore_blossom ash crimson_spore warped_spore spore_blossom_air dripping_obsidian_tear falling_obsidian_tear landing_obsidian_tear reverse_portal white_ash small_flame snowflake dripping_dripstone_lava falling_dripstone_lava dripping_dripstone_water falling_dripstone_water glow_squid_ink glow wax_on wax_off electric_spark scrape egg_crack dust_plume trial_spawner_detection trial_spawner_detection_ominous vault_connection ominous_spawning raid_omen trial_omen''')  # those that need no further settings
LIKE_PARTICLE = dict(snow='snowflake', mist='white_ash', fog='white_ash', dust='white_ash', pollen='falling_spore_blossom', petals='cherry_leaves', ink='squid_ink', ink_drop='squid_ink', sparks='electric_spark', embers='flame', fireflies='glow')
# attack kind -> extra fields with their defaults. Ids: mob:, item:, block:, hook:
ATTACKS = {
    'melee': dict(arc=90), 'charge': dict(speed=1.2, length=14), 'leap': dict(radius=3),
    'shoot': dict(look=None, count=1, spread=10, speed=1.2, homing=False, arc=False), 'slam': dict(radius=5, rings=1),
    'lines': dict(count=3, length=16, width=2), 'cone': dict(angle=60), 'beam': dict(length=20, sweep=60, ticks=40),
    'rain': dict(count=8, radius=10, look=None), 'pull': dict(radius=8), 'push': dict(radius=8), 'grab': dict(ticks=40),
    'summon': dict(mob=None, count=3), 'blink': dict(behind=True), 'zone': dict(radius=4, ticks=100, every=10, look='smoke'),
    'heal': dict(amount=.05), 'guard': dict(ticks=40), 'safe': dict(gaps=3, radius=24), 'dark': dict(ticks=80), 'custom': dict(hook=None)}
SECTIONS = 'blocks items families armours accessories recipes loot mobs builds sites repeats npcs quests votes collects changes feats records gear'.split()


class World:
    def __init__(w, ns):
        w.ns, w.data, w.ids, w.errors, w.warnings, w.draw, w.points = ns, {s: {} if s == 'loot' else [] for s in SECTIONS}, {}, [], [], {}, set()
        w.data['world'] = None; w.look = {}; w.used = set()

    def add(w, kind, id, line=None):
        if not isinstance(id, str) or not re.fullmatch(r'[a-z0-9_]+', id): err(f'id {id!r}: only a-z, 0-9 and _'); return f'{w.ns}:bad'
        old = w.ids.setdefault(kind, {})
        if id in old: err(f'{kind} {id!r} exists already ({old[id]})')
        old[id] = line or where()
        return f'{w.ns}:{id}'


cur: World = None
loaded = {}


def where():
    f = sys._getframe(1); base = str(CONTENT)
    while f:
        if f.f_code.co_filename.startswith(base): return f'content/{os.path.relpath(f.f_code.co_filename, base)}:{f.f_lineno}'
        f = f.f_back
    return 'content'


def err(msg, line=None): cur.errors.append(f'{line or where()}: {msg}')
def warn(msg, line=None): cur.warnings.append(f'{line or where()}: note: {msg}')
def near(word, words):
    m = difflib.get_close_matches(str(word), [str(w) for w in words], 1, .6)
    return f', did you mean {m[0]!r}?' if m else ''


class Ref(str):
    """An id that is completed at the end. kinds: which registers may hold it. look: only a picture, nobody ever holds it."""
    look = False
    def __new__(c, id, *kinds):
        r = str.__new__(c, id); r.kinds, r.line = kinds, where(); return r


class Join(list):
    """Pieces that become one string once their ids are known."""


def dsl(f):
    sig = inspect.signature(f)

    @functools.wraps(f)
    def call(*a, **k):
        try: sig.bind(*a, **k)
        except TypeError as e:
            bad = next((x for x in k if x not in sig.parameters), None)
            err(f'{f.__name__.strip("_")}(): {e}' + (near(bad, sig.parameters) if bad else '') + f'  [{f.__name__.strip("_")}{sig}]'[:300]); return None
        try: return f(*a, **k)
        except (TypeError, ValueError, AttributeError, KeyError, IndexError) as e:
            err(f'{f.__name__}(): {type(e).__name__}: {e}'); return None
    call.dsl = True
    return call


# --- argument checks --------------------------------------------------------------------------------------------------
def one(v, allowed, what):
    if v not in allowed: err(f'{what} {v!r} is unknown{near(v, allowed)}  [{" ".join(sorted(map(str, allowed)))}]'[:420])
    return v
def col(v, what='colour'):
    if not isinstance(v, str) or not re.fullmatch(r'#[0-9a-fA-F]{6}', v): err(f"{what} must look like '#rrggbb', not {v!r}"); return '#ff00ff'
    return v.lower()
def cols(v, what='colors'):
    v = [v] if isinstance(v, str) else v
    if not isinstance(v, (list, tuple)) or not v: err(f"{what} must be a list of '#rrggbb'"); return ['#ff00ff']
    return [col(c, what) for c in v]
def num(v, what, lo=-1e9, hi=1e9):
    if isinstance(v, bool) or not isinstance(v, (int, float)) or not lo <= v <= hi: err(f'{what} must be a number from {lo:g} to {hi:g}, not {v!r}'); return lo if lo > -1e9 else 0
    return v
STRAIGHT = {0x2018: "'", 0x2019: "'", 0x201c: '"', 0x201d: '"', 0x2026: '...'}
def txt(v, what):
    if not isinstance(v, str): err(f'{what} must be text, not {v!r}'); return ''
    return v.translate(STRAIGHT)
def seq(v, what):
    if v is None: return []
    if isinstance(v, (str, dict)) or not hasattr(v, '__iter__'): err(f'{what} must be a list'); return []
    return [x for x in v if x is not None]
def txts(v, what): return [txt(x, what) for x in ([v] if isinstance(v, str) else seq(v, what))]
def full(v):
    """Completes a free name (signal, hook, flag, fact) that nobody has to declare."""
    v = txt(v, 'name'); return v if ':' in v else f'{cur.ns}:{v}'
def flag(v): return v if v.startswith('ability_') else full(v)  # skills/Abilities.java reads these without a world
def particle(v):
    n = str(v).removeprefix('minecraft:'); return one(LIKE_PARTICLE.get(n, n), PARTICLES, 'particle')
def hook(v): return None if v is None else full(v)
def iref(v): return Ref(txt(v, 'item'), 'item', 'block')
def look_ref(v): r = Ref(txt(v, 'look'), 'block', 'item'); r.look = True; return r
def count(v, make):
    """'item*4' -> Join"""
    m = re.fullmatch(r'\s*([^*\s]+)\s*(?:\*\s*(\d+))?\s*', txt(v, 'entry'))
    if not m: err(f"{v!r} must look like 'id' or 'id*4'"); return ''
    return Join([make(m[1]), f'*{m[2] or 1}'])
def stacks(v, what): return [count(x, iref) for x in seq([v] if isinstance(v, str) else v, what)]
def drops(v, what='drops'):
    out = []
    for d in seq(v, what):
        if isinstance(d, str): d = (d, 1, 1, 1)
        if len(d) != 4: err(f"{what}: {d!r} must be ('item', min, max, chance)"); continue
        out.append([iref(d[0]), num(d[1], 'min', 0, 999), num(d[2], 'max', 0, 999), num(d[3], 'chance', 0, 1)])
    return out


def opt_(**k): return {a: b for a, b in k.items() if b}
def given(**k): return {a: b for a, b in k.items() if b is not None}
def refs(v, what, most=4):
    if v is None: return None
    v = [v] if isinstance(v, str) else seq(v, what)
    if not 1 <= len(v) <= most: err(f'{what} takes 1 to {most} blocks')
    return [Ref(txt(b, what), 'block') for b in v]
def fact_value(v): return 'other' if v == 'fourth' else v if isinstance(v, (str, bool)) else str(v)


def cond(v):
    """Conditions with completed keys."""
    if v is None: return {}
    if not isinstance(v, dict): err("when must be a dict like {'quest:x': 'new'}"); return {}
    out = []
    for k, x in v.items():
        kind, _, rest = k.partition(':')
        if kind == 'quest':
            if not (isinstance(x, list) and all(isinstance(i, str) for i in x)) and not (isinstance(x, str) and (x in ('new', 'active', 'done') or x.startswith('step:'))): err(f"{k}: state {x!r} must be 'new', 'active', 'done' or 'step:<step>'")
            out.append((Join(['quest:', Ref(rest, 'quest')]), x))
            for i in (x if isinstance(x, list) else [x]):
                if str(i).startswith('step:'): cur.used.add((where(), rest, i[5:]))
        elif kind == 'item': out.append((Join(['item:', iref(rest)]), num(x, k, 0)))
        elif kind == 'level': out.append((k, num(x, k, 0, 40)))
        elif kind == 'class': out.append((k, x))
        elif kind == 'flag': out.append(('flag:' + flag(rest), bool(x)))
        else: out.append((full(k), [fact_value(i) for i in x] if isinstance(x, (list, tuple)) else fact_value(x)))
    return Pairs(out)


class Pairs(list):
    """A dict whose keys still hold ids."""


VERBS = {'start': lambda a: Ref(a, 'quest'), 'signal': full, 'flag': flag, 'give': lambda a: count(a, iref), 'take': lambda a: count(a, iref), 'xp': lambda a: str(num(int(a), 'xp', 0, 1e6)),
         'vote': lambda a: Ref(a, 'vote'), 'wake': lambda a: Ref(a, 'boss'), 'warp': lambda a: a if a in ORDER else Ref(a, 'site'), 'sound': lambda a: a, 'popup': lambda a: a, 'say': lambda a: a,
         'spawn': lambda a: count(a, lambda i: Ref(i, 'mob')), 'effect': lambda a: a, 'resident': lambda a: Ref(a, 'npc'), 'set': None, 'shop': None, 'lost': None, 'class': None}


def acts(v, what='do'):
    out = []
    for x in seq([v] if isinstance(v, str) else v, what):
        verb, _, arg = txt(x, what).partition(':')
        if verb not in VERBS: err(f'{what}: unknown verb {verb!r} in {x!r}{near(verb, VERBS)}  [{" ".join(VERBS)}]'); continue
        if verb in ('shop', 'lost', 'class'): out.append(verb); continue
        if not arg: err(f'{what}: {x!r} needs something after the colon'); continue
        if verb == 'set':
            k, eq, val = arg.partition('=')
            if not eq: err(f"{what}: {x!r} must be 'set:<fact>=<value>'")
            out.append(f'set:{full(k)}={fact_value(val)}'); continue
        if verb == 'effect' and arg.split(':')[0] not in EFFECTS: err(f'{what}: effect {arg.split(":")[0]!r} is unknown{near(arg.split(":")[0], EFFECTS)}')
        a = VERBS[verb](arg); out.append(Join([verb + ':', *(a if isinstance(a, Join) else [a])]))
    return out


GOALS = {'talk': ('npc',), 'kill': ('mob',), 'boss': ('boss',), 'have': ('item', 'block'), 'craft': ('item', 'block'), 'visit': ('site', 'point'), 'use': ('block', 'item'), 'vote': ('vote',)}


def goal_(v):
    verb, _, arg = txt(v, 'goal').partition(':')
    if verb == 'signal': n, star, k = arg.partition('*'); return f'signal:{full(n)}{star}{k}'
    if verb == 'fact':
        k, eq, val = arg.partition('=')
        if not eq: err(f"goal {v!r} must be 'fact:<k>=<v>'")
        return f'fact:{full(k)}={fact_value(val)}'
    if verb == 'bring':
        a, gt, b = arg.partition('>')
        if not gt: err(f"goal {v!r} must be 'bring:<item>*4>npc'"); return ''
        return Join(['bring:', *count(a, iref), '>', Ref(b.strip(), 'npc')])
    if verb not in GOALS: err(f'goal {v!r}: unknown kind{near(verb, [*GOALS, "signal", "fact", "bring"])}  [{" ".join(GOALS)} signal fact bring]'); return ''
    c = count(arg, lambda i: Ref(i, *GOALS[verb])); return Join([verb + ':', *(c if verb in ('kill', 'have', 'craft', 'use') and '*' in arg else c[:1])])


# --- world ------------------------------------------------------------------------------------------------------------
@dsl
def world(ns, name, act, subtitle='', gen=None, sky=None, zones=[], gauge=None, music='ns', arrival=None, tint='#ffffff', mirror_sky=None):
    if ns != cur.ns: err(f'this file is {cur.ns!r}, not {ns!r}')
    if cur.data['world']: err('world() may be called once')
    cur.act = num(act, 'act', 0, 5)
    cur.data['world'] = dict(name=txt(name, 'name'), act=act, subtitle=txt(subtitle, 'subtitle'), gen=gen, sky=sky or SKY(), zones=seq(zones, 'zones'), gauge=gauge, music=cur.ns if music == 'ns' else music, arrival=arrival and Ref(arrival, 'build'), tint=col(tint, 'tint'))
    if mirror_sky: cur.data['world']['mirror_sky'] = mirror_sky
    return cur


@dsl
def gen(kind, base=64, amp=12, rough=.5, scale=90, roof=140, roof_amp=20, fluid=None, level=50, stone='stone', deep='deepslate', edge=None, mirror=None, drama=None, spires=None, arches=None, canyons=None, floats=None, roads=None, road=None):
    one(kind, WORDS('hills cavern islands quilt plateau void sea'), 'gen kind')
    if kind == 'sea' and not fluid: fluid = 'water'
    return dict(kind=kind, base=num(base, 'base', -40, 250), amp=num(amp, 'amp', 0, 120), rough=num(rough, 'rough', 0, 4), scale=num(scale, 'scale', 4, 2000), roof=num(roof, 'roof', 0, 380), roof_amp=num(roof_amp, 'roof_amp', 0, 120),
                fluid=fluid and Ref(fluid, 'block'), level=num(level, 'level', -60, 300), stone=Ref(stone, 'block'), deep=Ref(deep, 'block'), edge=edge and num(edge, 'edge', 100, 1e6), min_y=None, height=None, **opt_(mirror=mirror and num(mirror, 'mirror', 1000, 1e6)),
                **given(**{k: None if v is None else num(v, k, 0, 3) for k, v in dict(drama=drama, spires=spires, arches=arches, canyons=canyons, floats=floats).items()}, roads=None if roads is None else bool(roads), road=refs(road, 'road')))


def SKY(day=True, time=None, fog='#c0d8ff', sky='#78a7ff', stars=False, light=0.1, sun=True, fog_near=None, fog_far=None, clouds=False, orb=None, aurora=None, moon=None, rays=None, haze=None):
    return dict(day=bool(day), time=None if time is None else num(time, 'time', 0, 24000), fog=col(fog, 'fog'), sky=col(sky, 'sky'), stars=bool(stars), light=num(light, 'light', 0, 1), sun=bool(sun),
                fog_near=fog_near and num(fog_near, 'fog_near', 0, 2000), fog_far=fog_far and num(fog_far, 'fog_far', 1, 2000), clouds=bool(clouds), **opt_(orb=orb),
                **given(aurora=None if aurora is None else cols(aurora, 'aurora'), moon=None if moon is None else num(moon, 'moon', 0, 80), rays=None if rays is None else num(rays, 'rays', 0, 1), haze=None if haze is None else col(haze, 'haze')))
SKY.__name__ = 'sky'
sky = dsl(SKY)


@dsl
def ring(r0, r1): return dict(type='ring', r0=num(r0, 'r0', 0), r1=num(r1, 'r1', 1))
@dsl
def sector(deg0, deg1): return dict(type='sector', deg0=num(deg0, 'deg0', -720, 720), deg1=num(deg1, 'deg1', -720, 720))
@dsl
def patch(weight): return dict(type='patch', weight=num(weight, 'weight', 0, 100))
@dsl
def below(y): return dict(type='below', y=num(y, 'y', -64, 400))
@dsl
def above(y): return dict(type='above', y=num(y, 'y', -64, 400))
@dsl
def sc(block_or_prefab, chance, count=1, on=None, y='surface'):
    one(y, ('surface', 'roof', 'any'), 'y')
    return dict(what=Ref(block_or_prefab, 'prefab', 'block'), chance=num(chance, 'chance', 0, 1), count=num(count, 'count', 1, 200), on=[Ref(o, 'block') for o in ([on] if isinstance(on, str) else on)] if on else None, y=y)
@dsl
def sp(mob, weight, group=(1, 3), night=False):
    return dict(mob=Ref(mob, 'mob'), weight=num(weight, 'weight', 0, 1000), group=[num(g, 'group', 1, 30) for g in (group if isinstance(group, (tuple, list)) else (group, group))], night=bool(night))
@dsl
def zone(id, name, where, top, under, stone=None, amp=None, base=None, grass=None, water=None, scatter=[], spawns=[], particles=None, sound=None, mirror=False, drama=None, road=None):
    if where is not None and not isinstance(where, dict): err('where must be ring() sector() patch() below() above() or None')
    return dict(id=cur.add('zone', id), name=txt(name, 'name'), where=where, top=Ref(top, 'block'), under=Ref(under, 'block'), stone=stone and Ref(stone, 'block'), amp=amp, base=base, grass=grass and col(grass, 'grass'), water=water and col(water, 'water'), scatter=seq(scatter, 'scatter'), spawns=seq(spawns, 'spawns'), particles=None if particles is None else [particle(particles[0]), num(particles[1], 'particle density', 0, 1)] if isinstance(particles, (list, tuple)) else particle(particles), sound=sound, **opt_(mirror=mirror), **given(drama=None if drama is None else num(drama, 'drama', 0, 3), road=refs(road, 'road')))
@dsl
def gauge(id, name, low=0, high=100, start=0, colors=('#5aa0ff', '#e0e0e0', '#ff7040'), text=('Low', '', 'High')):
    if len(colors) != 3 or len(text) != 3: err('gauge: colors and text need three entries')
    return dict(id=cur.add('gauge', id), name=name, low=num(low, 'low'), high=num(high, 'high'), start=num(start, 'start', low, high), colors=cols(colors), text=list(text))


# --- blocks and items -------------------------------------------------------------------------------------------------
# look -> (sound, tool, shape)
NATURE = {**{k: ('wood', 'axe', None) for k in ('planks', 'parquet')}, 'log': ('wood', 'axe', 'pillar'), **{k: ('metal', 'pickaxe', None) for k in ('metal', 'plate', 'grate', 'rust', 'circuit', 'gold')},
          **{k: ('wool', None, None) for k in ('cloth', 'quilt', 'baize')}, 'carpet': ('wool', None, 'carpet'), 'glass': ('glass', None, None), 'ice': ('glass', 'pickaxe', None), 'dirt': ('gravel', 'shovel', None), 'sand': ('sand', 'shovel', None),
          'gravel': ('gravel', 'shovel', None), 'grass': ('grass', 'shovel', None), 'moss': ('moss', 'hoe', None), **{k: ('paper', 'axe', None) for k in ('paper', 'blueprint', 'letters')}, 'bone': ('bone', 'pickaxe', None), 'crystal': ('crystal', 'pickaxe', None),
          'leaves': ('leaves', 'hoe', 'leaves'), **{k: ('grass', None, 'plant') for k in ('plant', 'flower', 'crop', 'web')}, 'vine': ('grass', None, 'ladder'), 'lamp': ('lantern', 'pickaxe', None), 'lantern': ('lantern', 'pickaxe', None), 'wax': ('slime', None, None)}


@dsl
def block(id, name, look, colors, shape=None, hard=1.5, blast=None, light=0, glow=False, sound=None, tool='', slip=None, bounce=0, climb=False, solid=None, drops='self', ore=None, use=None, text='', step=None, model=None):
    one(look, LOOKS, 'look'); nature = NATURE.get(look, ('stone', 'pickaxe', None)); shape = one(shape or nature[2] or 'cube', SHAPES, 'shape')
    sound = one(sound or nature[0], SOUNDS, 'sound'); tool = nature[1] if tool == '' else tool and one(tool, ('pickaxe', 'axe', 'shovel', 'hoe'), 'tool')
    if (shape == 'prop') != (model is not None): err("shape='prop' needs model=[B(...)], other shapes must not have one")
    plant = shape in ('plant', 'tall_plant'); fid = cur.add('block', id)
    if shape == 'set':
        for s in ('_stairs', '_slab', '_wall'): cur.add('block', id + s)
    if ore is not None:
        if len(ore) != 4: err("ore must be ('item', height0, height1, veins)"); ore = None
        else: ore = [iref(ore[0]), num(ore[1], 'height0', -64, 400), num(ore[2], 'height1', -64, 400), num(ore[3], 'veins', 0, 200)]
    for s in ([step] if isinstance(step, str) else step or []):
        k = s.split(':')
        if k[0] not in ('gauge', 'hurt', 'effect') or len(k) < 2: err(f"step {s!r} must be 'gauge:+5', 'hurt:1' or 'effect:slowness:2'")
        elif k[0] == 'effect': one(k[1], EFFECTS, 'effect')
    cur.look[fid] = model
    cur.data['blocks'].append(dict(id=fid, name=text_(name), look=look, colors=cols(colors), shape=shape, hard=num(hard, 'hard', -1, 1000), blast=num(hard * 2 if blast is None and hard > 0 else 3.6e6 if blast is None and hard < 0 else blast or 0, 'blast', 0, 1e9), light=num(light, 'light', 0, 15), glow=bool(glow), sound=sound, tool=tool or None,
        slip=slip and num(slip, 'slip', 0, 1.2), bounce=num(float(bounce), 'bounce', 0, 2), climb=bool(climb) or shape == 'ladder', solid=bool(not plant if solid is None else solid), drops=(ore[0] if ore and drops == 'self' else drops if drops in ('self', None) else iref(drops)), ore=ore, use=hook(use), text=text, step=[step] if isinstance(step, str) else step,
        layer='translucent' if look == 'glass' else 'cutout' if plant or shape in ('leaves', 'ladder', 'door', 'pane') or look in ('leaves', 'grate', 'vine', 'web', 'plant', 'flower', 'crop') else 'solid'))
    return id


def text_(v): return txt(v, 'name')
def add_item(id, name, shape, colors, lore, kind, stack=64, **more):
    one(shape, ITEMS, 'item shape'); cur.data['items'].append(dict(id=cur.add('item', id), name=text_(name), shape=shape, colors=cols(colors), lore=txt(lore, 'lore'), kind=kind, stack=num(stack, 'stack', 1, 99), **more)); return id


@dsl
def item_(id, name, shape, colors, lore='', kind='material', use=None, stack=64):
    return add_item(id, name, shape, colors, lore, one(kind, ('material', 'key', 'curio', 'tool', 'letter'), 'kind'), stack, use=hook(use))
item_.__name__ = 'item'


@dsl
def food(id, name, shape, colors, hunger=6, sat=.8, effects=[], lore=''):
    ef = []
    for e in seq(effects, 'effects'): one(e[0], EFFECTS, 'effect'); ef.append([f'minecraft:{e[0]}', num(e[1], 'seconds', 0, 99999), num(e[2] if len(e) > 2 else 0, 'strength', 0, 255)])
    return add_item(id, name, shape, colors, lore, 'food', use=None, hunger=num(hunger, 'hunger', 0, 20), sat=num(sat, 'sat', 0, 20), effects=ef)


MORE = dict(  # the four younger types, in every family that does not name its own
    paradox=('Closing Time', 'Handle with Care', 'The Long Pendulum', 'Opening Hour'), genesis=('Offcut', 'Both Hands Full', 'Loose Fitting', 'Nail Driver'),
    wayfarer=('Grass on Both Sides', 'Left and Further Left', 'Round Again', 'Quicker by Air'), vanguard=('Clean Sweep', 'Hands Up', 'Come Back Here', 'Firm Reply'),
    **{f.lower(): tuple(f'{f} {t}' for t in ('Scythe', 'Gauntlets', 'Flail', 'Cannon')) for f in ('Solheart', 'Somnium', 'Ossuary', 'Lunaris', 'Seraphic')}, sovereign=('Sovereign scythe', 'Sovereign gauntlets', 'Sovereign flail', 'Sovereign cannon'))


@dsl
def family(id, name, style, colors, metal=None, boss=None, puzzle=None, text='', sword=None, bow=None, staff=None, daggers=None, hammer=None, catalyst=None, shield=None, spear=None, greatsword=None, crossbow=None, spellbook=None, throwing=None, totem=None, scythe=None, gauntlets=None, flail=None, cannon=None, alt={}):
    given = {k: v for k, v in dict(sword=sword, bow=bow, staff=staff, daggers=daggers, hammer=hammer, catalyst=catalyst, shield=shield, spear=spear, greatsword=greatsword, crossbow=crossbow, spellbook=spellbook, throwing=throwing, totem=totem, scythe=scythe, gauntlets=gauntlets, flail=flail, cannon=cannon).items() if v}
    given = {**dict(zip(('scythe', 'gauntlets', 'flail', 'cannon'), MORE.get(id, ()))), **given}
    one(style, STYLES, 'style'); cur.add('family', id); weapons = []
    for slot, t in (alt or {}).items():
        one(slot, WEAPONS, 'alt slot'); one(t, WEAPONS, 'alt type')
        if slot not in given: err(f'alt names {slot!r}, but the family has no {slot}')
    for slot, n in given.items():
        t = (alt or {}).get(slot, slot); weapons.append(dict(type=t, slot=slot, item=cur.add('item', f'{id}_{t}'), name=text_(n)))
    if not weapons: err('a family needs at least one weapon name, like sword="Ember Edge"')
    cur.data['families'].append(dict(id=f'{cur.ns}:{id}', name=text_(name), style=style, colors=cols(colors), metal=metal and iref(metal), boss=boss and iref(boss), puzzle=puzzle and iref(puzzle), text=text, act=getattr(cur, 'act', 0), **given, alt=alt or {}, weapons=weapons))
    return id


@dsl
def more_weapons(family, **names):
    """More types for a family of this file: more_weapons('keeper', scythe='Hay Scythe')."""
    f = next((f for f in cur.data['families'] if f['id'] == f'{cur.ns}:{family}'), None)
    if not f: err(f'no family {family!r} in this file'); return
    for t, n in names.items(): one(t, WEAPONS, 'type'); f[t] = text_(n); f['weapons'].append(dict(type=t, slot=t, item=cur.add('item', f'{family}_{t}'), name=n))


@dsl
def relic(id, name, type, colors, skill='', text='', effect=None, lore='', style=None, cooldown=160, model=None):
    """One of a kind: a family with a single weapon and its own skill. model=[B(...)]: 16 = one block, grip at the origin, y up along the shaft (or barrel), wide along x, front -z, an edge or beak points to +x."""
    one(type, WEAPONS, 'type'); style = one(style or {'buried_sun': 'ember', 'last_migration': 'felt', 'sleeping_kingdom': 'dream', 'bone_orchard': 'bone', 'borrowed_moon': 'moon', 'seventh_expedition': 'plate', 'false_heaven': 'seraph', 'empty_throne': 'state', 'museum': 'clock'}.get(cur.ns, 'tack'), STYLES, 'style')
    item = cur.add('item', id); cur.look[item] = model
    if not skill or not text: err('a relic needs skill= and text=')
    cur.data['families'].append(dict(id=f'{cur.ns}:relic_{id}', name=text_(name), style=style, colors=cols(colors), metal=None, boss=None, puzzle=None, text=txt(text, 'text'), act=getattr(cur, 'act', 0), alt={}, weapons=[dict(type=type, slot=type, item=item, name=text_(name))],
        relic=dict(effect=hook(effect or id), skill=txt(skill, 'skill'), lore=txt(lore, 'lore'), cooldown=num(cooldown, 'cooldown', 20, 2400), model=bool(model))))
    return id


@dsl
def feat(id, name, how, title='', secret=False, count=1):
    """Something to be proud of. Java: Feats.earn(player, 'ns:id') or Feats.count(player, 'ns:id', 1). title is worn behind the name."""
    cur.data['feats'].append(dict(id=cur.add('feat', id), name=text_(name), how=txt(how, 'how'), title=txt(title, 'title'), secret=bool(secret), count=num(count, 'count', 1, 100000))); return id


@dsl
def record(id, name, unit='points', low=False):
    """A best list of an attraction. Java: Feats.record(player, 'ns:id', value). low: less is better, for times."""
    cur.data['records'].append(dict(id=cur.add('record', id), name=text_(name), unit=txt(unit, 'unit'), low=bool(low))); return id


@dsl
def armour(id, name, colors, heavy=None, medium=None, light=None, effect=None, text=''):
    names = dict(heavy=heavy or f'Heavy {name}', medium=medium or f'{name}', light=light or f'Light {name}'); fid = cur.add('armour', id)
    items = {w: {p: cur.add('item', f'{id}_{w}_{p}') for p in PIECES} for w in names}
    cur.data['armours'].append(dict(id=fid, name=text_(name), colors=cols(colors), **names, effect=hook(effect), text=text, act=getattr(cur, 'act', 0), items=items)); return id


@dsl
def accessory(id, name, shape, colors, effect=None, text='', slot='charm'):
    one(slot, ('charm', 'ring', 'amulet', 'belt'), 'slot')
    one(shape, ITEMS, 'item shape')
    if effect and effect.startswith('vanilla:'): one(effect.split(':')[1], EFFECTS, 'effect')
    cur.data['accessories'].append(dict(id=cur.add('item', id), name=text_(name), shape=shape, colors=cols(colors), effect=hook(effect), text=text, slot=slot, act=getattr(cur, 'act', 0))); return id


@dsl
def recipe(out, n, *ingredients, at='hand'):
    if not ingredients: err('a recipe needs ingredients')
    ins = stacks(ingredients, 'ingredients')
    if at != 'forge' and sum(int(i[1][1:]) for i in ins if i) > 9: err('hand and cook recipes take at most 9 items in total')
    same = sorted((str(i[0]), i[1]) for i in ins if i)
    if any(sorted((str(i[0]), i[1]) for i in r['in'] if i) == same and r['at'] == at for r in cur.data['recipes']): err('another recipe has the same ingredients')
    k = sum(1 for r in cur.data['recipes'] if r['key'] == out); key = str(out).replace(':', '_')
    cur.data['recipes'].append(dict(id=f'{cur.ns}:{key}' + (f'_{k + 1}' if k else ''), key=out, out=iref(out), n=num(n, 'n', 1, 64), at=one(at, ('hand', 'forge', 'cook'), 'at')) | {'in': ins})


@dsl
def loot(id, entries): cur.data['loot'][cur.add('loot', id)] = drops(entries, 'loot')


# --- creatures --------------------------------------------------------------------------------------------------------
def trait(t):
    k, _, rest = txt(t, 'trait').partition(':'); one(k, TRAITS, 'trait')
    if k == 'splits':
        m, _, n = rest.partition(':'); return Join(['splits:', Ref(m, 'mob'), f':{n or 2}'])
    if k in ('leaves', 'heals_in') and rest: return Join([k + ':', Ref(rest, 'block')])
    if k == 'weak': one(rest, GESTURES | {'fire'}, 'weak:')
    if k == 'immune': one(rest, ('fire', 'arrows', 'magic'), 'immune:')
    if k in ('splits', 'leaves', 'heals_in', 'drains') and not rest: err(f'trait {k} needs a value, like {k}:<id>')
    return t


@dsl
def atk(kind, windup=20, cooldown=60, range=3, power=1.0, tell=None, pose='raise', color='#ff4030', effect=None, gauge=0, say=None, **more):
    one(kind, ATTACKS, 'attack'); extra = dict(ATTACKS.get(kind, {}))
    for k, v in more.items():
        if k not in extra: err(f'atk({kind!r}) has no {k!r}{near(k, extra)}  [{" ".join(extra)}]')
        else: extra[k] = v
    if kind in ('shoot', 'rain') and extra['look']: extra['look'] = look_ref(extra['look'])
    if kind == 'zone' and extra['look']: extra['look'] = particle(extra['look'])
    if kind == 'summon': extra['mob'] = Ref(extra['mob'] or '?', 'mob')
    if kind == 'custom':
        if not extra['hook']: err("atk('custom') needs hook='ns:name'")
        extra['hook'] = hook(extra['hook'])
    if effect:
        e = effect if isinstance(effect, str) else ':'.join(map(str, effect)); one(e.split(':')[0], EFFECTS, 'effect'); effect = e
    return dict(kind=kind, windup=num(windup, 'windup', 0, 400), cooldown=num(cooldown, 'cooldown', 0, 4000), range=num(range, 'range', 0, 100), power=num(power, 'power', 0, 20), tell=tell, pose=pose, color=col(color), effect=effect, gauge=num(gauge, 'gauge'), say=say, **extra)


@dsl
def phase(at=1.0, attacks=[], traits=[], say=''): return dict(at=num(at, 'at', 0, 1), attacks=seq(attacks, 'attacks'), traits=[trait(t) for t in seq(traits, 'traits')], say=txt(say, 'say'))


def creature(kind, id, name, body, hits, hurts, speed, mood, move, size, box, traits, attacks, drops_, voice, gesture, text_t, **more):
    import model
    fid = cur.add(kind if kind == 'npc' else 'mob', id)
    if kind in ('boss', 'miniboss'): cur.add('boss', id)
    if not body: err(f'{id} needs body=[...]')
    parts, tex, bounds = model.pack(body or [], err); size = num(size, 'size', .05, 30); cur.look[fid] = parts
    if box is None: box = [round(max(.3, min(bounds[0], bounds[2]) * size / 16 * .9), 2), round(max(.3, bounds[1] * size / 16), 2)]
    out = dict(id=fid, name=text_(name), kind=kind, act=getattr(cur, 'act', 0), body=[model.plain(p) for p in parts], tex=tex, hits=num(hits, 'hits', 1, 5000), hurts=one(hurts, ('light', 'normal', 'heavy', 'brutal'), 'hurts'), speed=num(speed, 'speed', 0, 5), mood=one(mood, ('hostile', 'neutral', 'shy', 'calm'), 'mood'),
               move=one(move, WORDS('walk hop fly swim still roll climb float'), 'move'), size=size, box=[num(b, 'box', .1, 60) for b in box], traits=[trait(t) for t in seq(traits, 'traits')], attacks=seq(attacks, 'attacks'), drops=drops(drops_), voice=voice, gesture=one(gesture, GESTURES, 'gesture'), text=txt(text_t, 'text'), **more)
    return out


@dsl
def mob(id, name, body=[], hits=5, hurts='normal', speed=1.0, mood='hostile', move='walk', size=1.0, box=None, traits=[], attacks=[], drops=[], voice='', gesture='bite', text='', hold=None):
    """hold: where the feet of somebody it carries are, in blocks: left, up, forward. Needed where the snout is far in front of the box."""
    cur.data['mobs'].append(creature('mob', id, name, body, hits, hurts, speed, mood, move, size, box, traits, attacks, drops, voice, gesture, text) | ({'hold': list(hold)} if hold else {})); return id


def boss_(kind):
    def f(id, name, title='', body=[], hits=150 if kind == 'boss' else 45, phases=[], start='', end='', drops=[], music=None, arena=16, first=[], point=kind == 'boss', pair=None, mercy=False, hurts='heavy', speed=1.0, mood='hostile', move='walk', size=1.0, box=None, traits=[], attacks=[], voice='', gesture='charge', text='', encore=[], tip=''):
        ph = seq(phases, 'phases') or [dict(at=1.0, attacks=seq(attacks, 'attacks'), traits=[], say='')]
        if not any(p['attacks'] for p in ph): err(f'{id} has no attacks')
        ph.sort(key=lambda p: -p['at'])
        for f_ in seq(first, 'first'):
            if len(f_) != 2: err("first must be [('item', 2)]")
        cur.data['mobs'].append(creature(kind, id, name, body, hits, hurts, speed, mood, move, size, box, traits, attacks, drops, voice, gesture, text, title=title, **({'tip': txt(tip, 'tip')} if tip else {}), phases=ph, start=start, end=end, music=music or ('boss' if cur.ns in ('worldkeepers', 'links', 'night_shift', 'toolbox') else 'miniboss' if kind == 'miniboss' else f'boss_{cur.ns}'), arena=num(arena, 'arena', 3, 100), first=[[iref(a), num(n, 'n', 1, 64)] for a, n in seq(first, 'first')], point=bool(point), pair=pair and Ref(pair, 'boss'), mercy=bool(mercy), encore=seq(encore, 'encore')))
        return id
    f.__name__ = kind
    return dsl(f)
boss, miniboss = boss_('boss'), boss_('miniboss')


# --- buildings --------------------------------------------------------------------------------------------------------
def builder(kind, id, size, front, base):
    size = [int(num(s, 'size', 1, 400)) for s in size]; base = list(base) if base else [size[0] // 2, 0, size[2] // 2]
    if len(size) != 3 or len(base) != 3: err('size and base need three numbers')
    def deco(f):
        fid = cur.add('build', id)
        if kind == 'prefab': cur.add('prefab', id)
        cur.data['builds'].append(dict(id=fid, size=size, base=base, front=one(front, ('north', 'south', 'east', 'west'), 'front'), prefab=kind == 'prefab', marks=[]))
        cur.draw[fid] = (f, size, base, front, where()); return f
    return deco
def build(id, size, front='south', base=None): return builder('build', id, size, front, base)
def prefab(id, size, front='south', base=None): return builder('prefab', id, size, front, base)


@dsl
def site(build, name, dist, bearing=None, y='surface', pad=10, icon='tower', hint='', safe=False, known=False, id=None, mirror=None, at=None, rise=None, road=True):
    """at=(dx, dz): fixed blocks from the arrival. rise: height above the arrival's ground."""
    if not isinstance(y, (int, float)): one(y, ('surface', 'roof', 'floor'), 'y')
    cur.data['sites'].append(dict(id=cur.add('site', id or build), build=Ref(build, 'build'), name=text_(name), dist=num(dist, 'dist', 0, 1000), bearing=None if bearing is None else num(bearing, 'bearing', -720, 720), y=y, pad=num(pad, 'pad', 0, 100), icon=icon, hint=txt(hint, 'hint'), safe=bool(safe), known=bool(known), **({} if road else dict(road=False)), **opt_(mirror=mirror and Ref(mirror, 'build')),
        **given(at=None if at is None else [num(v, 'at', -4000, 4000) for v in at], rise=None if rise is None else num(rise, 'rise', -300, 500))))


@dsl
def repeat(build, every=14, zones=None, chance=.6, y='surface', mirror=None):
    if not isinstance(y, (int, float)): one(y, ('surface', 'roof', 'floor', 'any'), 'y')
    cur.data['repeats'].append(dict(build=Ref(build, 'build'), every=num(every, 'every', 2, 200), zones=[Ref(z, 'zone') for z in ([zones] if isinstance(zones, str) else zones)] if zones else None, chance=num(chance, 'chance', 0, 1), y=y, **opt_(mirror=mirror and Ref(mirror, 'build'))))


MARKS = {'npc': 'npc', 'boss': 'boss', 'rematch': 'boss', 'mob': 'mob', 'chest': 'loot', 'item': 'item'}


def mark_id(name, line):
    """'npc:oda' -> Join with its id, called while a building is drawn."""
    kind, _, rest = name.partition(':')
    if kind == 'spawn' and not rest or kind == 'sign' and rest: return name
    if kind == 'point' and rest:
        f = full(rest); cur.points.add(f); return f'point:{f}'
    if kind == 'gate':
        if rest not in ORDER: err(f'mark {name!r}: no world {rest!r}{near(rest, ORDER)}', line)
        return name
    if kind not in MARKS or not rest: err(f'mark {name!r} is unknown{near(kind, [*MARKS, "point", "gate", "sign", "spawn"])}', line); return name
    n = ''
    if kind == 'mob' and re.search(r':\d+$', rest): rest, _, n = rest.rpartition(':')
    r = Ref(rest, MARKS[kind], *(['block'] if kind == 'item' else [])); r.line = line; return Join([kind + ':', r, f':{n}' if n else ''])


# --- people, quests, changes ------------------------------------------------------------------------------------------
@dsl
def opt(text, do=[], goto=None, when=None): return dict(text=txt(text, 'text'), do=acts(do), goto=goto, when=cond(when))


@dsl
def node(name='', when=None, text=[], ask=[]):
    t = txts(text, 'text')
    if not t: err('node needs text=[...]')
    if len(t) > 3: err(f'at most three sentences per node, this has {len(t)}')
    return dict(name=name, when=cond(when), text=t, ask=seq(ask, 'ask'))


@dsl
def npc(id, name, job='', look=[], at='mark', voice=1.0, idle=[], shop=[], talk=[], size=1.0):
    d = creature('npc', id, name, look, 20, 'light', 1.0, 'calm', 'walk', size, None, [], [], [], 'person', 'bite', '')
    talk = seq(talk, 'talk'); names = {n['name'] for n in talk}
    for n in talk:
        for o in n['ask']:
            if o['goto'] and o['goto'] not in names: err(f'npc {id}: goto {o["goto"]!r} has no node{near(o["goto"], names)}')
    if talk and all(n['name'] or n['when'] for n in talk): warn(f'npc {id} has no fallback node without when')
    for s in seq(shop, 'shop'):
        if not isinstance(s, (tuple, list)) or len(s) != 2: err("shop entries are ('pay*4', 'get*1')")
    if at != 'mark' and not str(at).startswith('point:'): err("at must be 'mark' or 'point:<name>'")
    d.update(job=txt(job, 'job'), at=at if at == 'mark' else Join(['point:', Ref(at[6:], 'point')]), voice=num(voice, 'voice', .3, 2.5), idle=txts(idle, 'idle'), shop=[[count(a, iref), count(b, iref)] for a, b in seq(shop, 'shop')], talk=talk)
    cur.data['npcs'].append(d); return id


@dsl
def step(id, text, goal, pin=None, done=[], any=False, when=None, each=None, until='', part='', words=[]):
    """part: a thing that lies about and is used up here. The way leads to it for as long as somebody has none. each: conditions everybody has to meet for themselves. The quest goes on with the first, the others keep the step until the step `until` is done.
    words: what somebody of another world says when a talk:... or bring:... step leads to them, as their own talk may not name this quest."""
    if len(words) > 3: err(f'at most three sentences, words has {len(words)}')
    if not re.fullmatch(r'[a-z0-9_]+', id): err(f'step id {id!r}: only a-z, 0-9 and _')
    return dict(id=id, text=txt(text, 'text'), goal=goal_(goal), pin=pin and Ref(pin.removeprefix('point:'), 'site', 'point', 'npc', 'zone'), done=acts(done, 'done'), any=bool(any), when=cond(when), **(dict(part=Ref(part, 'item')) if part else {}), **(dict(each=cond(each), until=until) if each else {}), **(dict(words=txts(words, 'words')) if words else {}))


def rewards(v):
    out = []
    for r in seq([v] if isinstance(v, str) else v, 'reward'):
        # A reward is paid again, long after, to whoever was not there. It may not touch the world.
        if r.partition(':')[0] in ('set', 'signal', 'start', 'vote', 'wake', 'spawn'): err(f'reward {r!r} changes the world: put it in the done list of the last step')
        out += acts([r], 'reward') if r.partition(':')[0] in VERBS else [count(r, iref)]
    return out


@dsl
def quest(id, name, cat='main', giver=None, why='', act=None, steps=[], reward=[], then=None, needs=None, after=None, quiet=False):
    """quiet: its steps stand only in the box on the left, without a note on the right."""
    one(cat, ('main', 'world', 'class', 'discovery', 'mastery'), 'cat'); steps = seq(steps, 'steps')
    if not steps: err(f'quest {id} has no steps')
    ids = [s['id'] for s in steps]
    if len(set(ids)) != len(ids): err(f'quest {id}: two steps have the same id')
    then = [Ref(t, 'quest') for t in ([then] if isinstance(then, str) else seq(then, 'then'))]
    cur.data['quests'].append(dict(**({'quiet': True} if quiet else {}), id=cur.add('quest', id), name=txt(name, 'name'), cat=cat, giver=giver and Ref(giver, 'npc'), why=txt(why, 'why'), act=getattr(cur, 'act', 0) if act is None else act, steps=steps, reward=rewards(reward), then=then, needs=cond(needs), after=after)); return id


@dsl
def choice(label, what, pays): return dict(label=txt(label, 'label'), what=txt(what, 'what'), pays=txt(pays, 'pays'))


@dsl
def vote(id, question, keep=None, free=None, share=None, fourth=None, fact='resolution', do={}):
    for k, v in dict(keep=keep, free=free, share=share).items():
        if not v: err(f'vote needs {k}=choice(...)')
    names = {'keep': 'keep', 'free': 'free', 'share': 'share', 'fourth': 'other', 'other': 'other'}
    for k in do: one(k, names, 'do for')
    d = dict(id=cur.add('vote', id), question=txt(question, 'question'), keep=keep, free=free, share=share, fact=full(fact), do={names.get(k, k): acts(v) for k, v in do.items()})
    if fourth: d['other'] = fourth
    cur.data['votes'].append(d); return id


@dsl
def collect(id, name, texts, shape, colors, n=24, reward=[], text=''):
    one(shape, ITEMS, 'item shape'); t = txts(texts, 'items')
    cur.data['collects'].append(dict(id=cur.add('item', id), name=text_(name), texts=t, shape=shape, colors=cols(colors), n=num(n, 'n', 1, 200), reward=rewards(reward), text=text)); cur.add('collect', id); return id


@dsl
def swap(site, blocks): return dict(op='swap', site=Ref(site, 'site'), map=Pairs([(Ref(a, 'block'), Ref(b, 'block')) for a, b in blocks.items()]))
@dsl
def put(site, build): return dict(op='put', site=Ref(site, 'site'), build=Ref(build, 'build'))
@dsl
def gone(npc): return dict(op='gone', npc=Ref(npc, 'npc'))
def to_point(v):
    if not str(v).startswith('point:'): err(f"{v!r} must be 'point:<name>'")
    return Join(['point:', Ref(str(v).removeprefix('point:'), 'point')])
@dsl
def move(npc, to): return dict(op='move', npc=Ref(npc, 'npc'), to=to_point(to))
@dsl
def spawn(npc, to): return dict(op='spawn', npc=Ref(npc, 'npc'), to=to_point(to))
@dsl
def skylook(sky): return dict(op='skylook', sky=sky)
@dsl
def stop_spawn(mob): return dict(op='stop_spawn', mob=Ref(mob, 'mob'))
@dsl
def add_spawn(zone, sp): return dict(op='add_spawn', zone=Ref(zone, 'zone'), spawn=sp)
@dsl
def change(when, ops=[]):
    if not when: err('change needs when={...}')
    cur.data['changes'].append(dict(when=cond(when), ops=seq(ops, 'ops')))


# --- vanilla ----------------------------------------------------------------------------------------------------------
_vanilla = None


def vanilla():
    """Names, state properties and average colours of the game's own blocks and items, read once from its jar."""
    global _vanilla
    if _vanilla: return _vanilla
    main = (ROOT / 'dev').resolve().parent; cache = main / 'build/vanilla.json'
    if cache.exists(): _vanilla = json.loads(cache.read_text()); return _vanilla
    import numpy as np; from PIL import Image
    jar = next(p for p in (ROOT / 'dev/clientRuntime.cp').read_text().replace(':', '\n').split() if 'minecraft-clientOnly' in p)
    z = zipfile.ZipFile(jar); read = lambda p: json.loads(z.read(f'assets/minecraft/{p}.json')); names = [n for n in z.namelist() if n.startswith('assets/minecraft/') and n.endswith('.json')]
    tint = {'grass_block_top': (.57, .74, .35), 'short_grass': (.57, .74, .35), 'fern': (.57, .74, .35), 'tall_grass_top': (.57, .74, .35), 'vine': (.4, .6, .2), 'lily_pad': (.2, .5, .2), 'water_still': (.25, .46, .9)}

    @functools.cache
    def colour(tex):
        tex = tex.split(':')[-1].removeprefix('block/')
        try: a = np.asarray(Image.open(io.BytesIO(z.read(f'assets/minecraft/textures/block/{tex}.png'))).convert('RGBA'), float)[:16]
        except KeyError: return [150, 150, 150, 255]
        w = a[..., 3:] / 255; c = (a[..., :3] * w).sum((0, 1)) / max(w.sum(), 1e-6)
        t = tint.get(tex) or ((.45, .65, .3) if tex.endswith('_leaves') and not tex.startswith(('cherry', 'azalea', 'flowering')) else (1, 1, 1))
        return [*(int(v) for v in c * np.array(t) * (1.15 if t != (1, 1, 1) else 1)), int(a[..., 3].mean())]

    @functools.cache
    def textures(model):
        m = read('models/' + model.split(':')[-1]); t = dict(textures(m['parent'])) if 'parent' in m and '/' in m['parent'] and not m['parent'].split(':')[-1].startswith('builtin') else {}
        t.update(m.get('textures', {})); return t
    blocks = {}
    for n in names:
        if '/blockstates/' not in n: continue
        id = Path(n).stem; j = json.loads(z.read(n)); props = {}; model = None
        if 'variants' in j:
            for k, v in j['variants'].items():
                for kv in filter(None, k.split(',')): a, b = kv.split('='); props.setdefault(a, set()).add(b)
                model = model or (v[0] if isinstance(v, list) else v)['model']
        else:
            for part in j['multipart']:
                v = part['apply']; model = model or (v[0] if isinstance(v, list) else v)['model']; w = part.get('when', {})
                for c in w.get('OR', w.get('AND', [w])):
                    for a, b in c.items(): props.setdefault(a, set()).update(b.split('|')); props[a].add('*')
        try: t = textures(model)
        except KeyError: t = {}
        def pick(*keys):
            for k in keys:
                v = t.get(k)
                while isinstance(v, str) and v.startswith('#'): v = t.get(v[1:])
                if v: return colour(v)
            return None
        side = pick('side', 'all', 'wall', 'front', 'cross', 'texture', 'pattern', 'plant', 'pane', 'particle') or [150, 150, 150, 255]
        blocks[id] = dict(props={k: sorted(v) for k, v in props.items()}, side=side, top=pick('top', 'end', 'up', 'all', 'texture', 'particle') or side)
    blocks['water']['side'] = blocks['water']['top'] = [63, 118, 228, 160]; blocks['lava']['side'] = blocks['lava']['top'] = [230, 110, 20, 255]
    blocks['grass_block']['side'] = [120, 100, 66, 255]
    items = sorted({Path(n).stem for n in names if '/models/item/' in n} & {k.split('.', 2)[2] for k in json.loads(z.read('assets/minecraft/lang/en_us.json')) if re.fullmatch(r'(item|block)\.minecraft\.\w+', k)})
    _vanilla = dict(blocks=blocks, items=items, templates={k: z.read(f'assets/minecraft/blockstates/{k}.json').decode() for k in ('oak_stairs', 'oak_slab', 'cobblestone_wall', 'oak_fence', 'glass_pane', 'oak_door', 'ladder')}); cache.parent.mkdir(exist_ok=True); tmp = cache.with_suffix(f'.{os.getpid()}'); tmp.write_text(json.dumps(_vanilla)); tmp.replace(cache)
    return _vanilla


# States that change nothing visible and so are missing from blockstate files.
HIDDEN = WORDS('waterlogged persistent distance powered level open lit in_wall occupied unstable triggered age stage enabled extended note instrument has_book has_record eye bottom rotation axis facing half type up north south east west shape hinge moisture candles pickles part signal_fire drag hanging attached attachment honey_level charges layers snowy thickness vertical_direction tilt mode power short natural ominous flower_amount cracked bites falling berries has_bottle_0 has_bottle_1 has_bottle_2 orientation crafting inverted locked delay slot_0_occupied slot_1_occupied slot_2_occupied slot_3_occupied slot_4_occupied slot_5_occupied')


def split_state(s):
    m = re.fullmatch(r'([a-z0-9_:]+)(?:\[(.*)\])?', s)
    return (m[1], dict(kv.partition('=')[::2] for kv in m[2].replace(' ', '').split(',') if kv) if m[2] else {}) if m else (s, {})


# --- loading and resolving --------------------------------------------------------------------------------------------
def load(ns):
    """Runs a content file (its helpers are imported by it) and returns its World, without drawing."""
    global cur
    if ns in loaded: return loaded[ns]
    w = loaded[ns] = World(ns); old, cur = cur, w; path = CONTENT / f'{ns}.py'
    if str(CONTENT) not in sys.path: sys.path.insert(0, str(CONTENT))
    try:
        code = compile(path.read_text(), str(path), 'exec'); exec(code, {'__name__': ns, '__file__': str(path)})
    except SyntaxError as e: w.errors.append(f'content/{Path(e.filename).name}:{e.lineno}: {e.msg}: {(e.text or "").strip()}')
    except Exception as e:
        f = [x for x in traceback.extract_tb(e.__traceback__) if x.filename.startswith(str(CONTENT))]
        w.errors.append(f'content/{Path(f[-1].filename).name if f else ns}:{f[-1].lineno if f else 0}: {type(e).__name__}: {e}  (the file stopped here, more errors may follow)')
    finally: cur = old
    return w


KIND_OK = {'item': lambda id: id in vanilla()['items'] or id in vanilla()['blocks'], 'block': lambda id: id in vanilla()['blocks'] or id == 'light'}


def twin(w, id):
    """Our item or block that has the same name as one of the game, or None."""
    if not KIND_OK['item'](id): return None
    return next((f'{n}:{id}' for n in dict.fromkeys((w.ns, 'worldkeepers')) if n == w.ns or (CONTENT / f'{n}.py').exists() for k in ('item', 'block') if id in (w if n == w.ns else load(n)).ids.get(k, {})), None)


def resolve(w, r):
    """Full id of a Ref, or an error. Where an item is meant, a bare name that the game has too is the game's, and has to be written out."""
    name, state = split_state(str(r)); ns, colon, id = name.partition(':')
    if not colon:
        tries, id = [w.ns, 'worldkeepers', 'minecraft'], ns
        if 'item' in r.kinds and not r.look and (ours := twin(w, id)):
            err_at(w, r, f"item {id!r} can be two things, write 'minecraft:{id}' or '{ours}'"); return f'minecraft:{id}{str(r)[len(name):]}'
    elif ns not in ORDER and ns != 'minecraft': err_at(w, r, f'{r!s}: no world {ns!r}{near(ns, ORDER)}'); return str(r)
    else:
        tries = [ns]
        if ns not in (w.ns, 'worldkeepers', 'minecraft') and w.ns not in FREE: err_at(w, r, f'{r!s}: only {", ".join(sorted(FREE))} may name another world')
    suffix = str(r)[len(name):]
    for n in tries:
        if n == 'minecraft':
            if any(k in KIND_OK and KIND_OK[k](id) for k in r.kinds):
                if state: check_state(w, r, id, state)
                return f'minecraft:{id}{suffix}'
            continue
        if n != w.ns and not (CONTENT / f'{n}.py').exists(): w.warnings.append(f'{r.line}: note: {r!s} cannot be checked, content/{n}.py is not here yet'); return str(r) if colon else f'{n}:{id}{suffix}'
        o = w if n == w.ns else load(n)
        for k in r.kinds:
            if k == 'point':
                if f'{n}:{id}' in o.points or o is not w and re.search(rf'point:{id}\b', sources(n)): return f'{n}:{id}'
            elif id in o.ids.get(k, {}): return f'{n}:{id}{suffix}'
        if o is not w and o.errors and colon: w.warnings.append(f'{r.line}: note: {r!s} cannot be checked, {n} has errors'); return f'{n}:{id}{suffix}'
    known = [i for n in tries if n != 'minecraft' and (CONTENT / f'{n}.py').exists() for k in r.kinds for i in (([p.split(':')[1] for p in w.points] if k == 'point' and n == w.ns else (w if n == w.ns else load(n)).ids.get(k, {})))]
    if 'item' in r.kinds and 'minecraft' in tries: known += vanilla()['items']
    if 'block' in r.kinds and 'minecraft' in tries: known += vanilla()['blocks']
    err_at(w, r, f'no {" or ".join(r.kinds)} called {name!r}{near(id, known)}'); return f'{tries[0]}:{id}'


@functools.cache
def sources(ns): return '\n'.join(p.read_text() for p in sorted(CONTENT.glob(f'{ns}*.py')))
def err_at(w, r, msg):
    m = f'{r.line}: {msg}'
    if m not in w.errors: w.errors.append(m)


def check_state(w, r, id, state):
    props = vanilla()['blocks'].get(id, {}).get('props', {})
    for k, v in state.items():
        if k not in props and k not in HIDDEN: err_at(w, r, f'{id} has no state {k!r}{near(k, props)}  [{" ".join(props)}]')
        elif k in props and '*' not in props[k] and v not in props[k]: err_at(w, r, f'{id}[{k}={v}]: must be one of {" ".join(props[k])}')


def finish(w, x):
    """Turns collected data into plain JSON."""
    if isinstance(x, Join): return ''.join(finish(w, p) for p in x)
    if isinstance(x, Pairs): return {finish(w, k): finish(w, v) for k, v in x}
    if isinstance(x, Ref): return resolve(w, x)
    if isinstance(x, dict): return {k: finish(w, v) for k, v in x.items()}
    if isinstance(x, (list, tuple)): return [finish(w, v) for v in x]
    return x


def supply(d, ns):
    """The promise behind the forge: every win over a boss pays each player for one weapon of its world's family, and a miniboss brings a good part of it."""
    f = next((f for f in d['families'] if not f.get('relic') and f['boss']), None)
    if ns == 'firstmark': f = dict(id='', boss='minecraft:iron_ingot', metal='minecraft:stick', puzzle=None)  # its family is the plain one
    if not f: return
    hard = 3 if f['id'] == 'workshop:genesis' else 1; iron = 4 if ns == 'firstmark' else 2  # as Forge.materials() and Forge.basic() ask for
    for m in d['mobs']:
        if m['kind'] not in ('boss', 'miniboss'): continue
        big = m['kind'] == 'boss'
        for item, n, hi, small in ((f['boss'], iron, iron + 1, (1, 1, .35)), (f['metal'], 8, 12, (2, 4, 1)), (f['puzzle'], hard, hard, (1, 1, .5))):
            if not item: continue
            lo, hi, chance = (n, hi, 1) if big else small
            had = next((x for x in m['first'] if x[0] == item), None)
            if had: had[1] = max(had[1], n if big else 0)
            elif big: m['first'].append([item, n])
            again = next((x for x in m['drops'] if x[0] == item), None)
            if again: again[1:] = [max(again[1], lo), max(again[2], hi), max(again[3], chance)]
            else: m['drops'].append([item, lo, hi, chance])


def fit_height(d):
    """Room for the highest and the deepest building."""
    g = (d['world'] or {}).get('gen')
    if not g: return
    of = lambda z, k: g[k] if z.get(k) is None else z[k]; zones = d['world']['zones'] or [{}]; hi = max(of(z, 'base') + of(z, 'amp') for z in zones); low = min(of(z, 'base') - of(z, 'amp') for z in zones)
    top = max(256, hi + 24, g['base'] + g['amp'] + 110, g['roof'] + g['roof_amp'] + 40 if g['kind'] == 'cavern' else 0); lo = 0 if g['kind'] in ('islands', 'void') else -64; size = {b['id']: (b['size'][1], b['base'][1]) for b in d['builds']}
    for s in d['sites'] + d['repeats']:
        for b in filter(None, (s['build'], s.get('mirror'))):
            if b not in size or s['y'] == 'roof': continue
            y = s['y'] if isinstance(s['y'], (int, float)) else None; top = max(top, (hi if y is None else y) + s.get('rise', 0) + size[b][0] - size[b][1] + 16); lo = min(lo, y - size[b][1] - 4 if y is not None else low - size[b][1] - 8)
    g['min_y'] = int(lo // 16 * 16); g['height'] = int(-(-(top - g['min_y']) // 16) * 16)
    if g['height'] > 1024: cur.errors.append(f"content: this world would be {g['height']} high, 1024 is the most. Lower base, amp or the highest building")


def check(w):
    """What only shows once everything is known."""
    supply(w.data, w.ns); fit_height(w.data); d = w.data; marks = {m['k'] for b in d['builds'] for m in b['marks']}; W = d['world']
    put_ = {o['npc'] for c in d['changes'] for o in c['ops'] if o['op'] in ('spawn', 'move')}
    for n in d['npcs']:
        if n['at'] == 'mark' and f'npc:{n["id"]}' not in marks and n['id'] not in put_: w.warnings.append(f'note: npc {n["id"]} stands nowhere, no building has mark npc:{n["id"].split(":")[1]}')
    for m in d['mobs']:
        if m['kind'] == 'boss' and f'boss:{m["id"]}' not in marks: w.warnings.append(f'note: no building has mark boss:{m["id"].split(":")[1]}')
    placed = {s['build'] for s in d['sites']} | {r['build'] for r in d['repeats']} | {r['mirror'] for r in d['repeats'] + d['sites'] if 'mirror' in r} | {o['build'] for c in d['changes'] for o in c['ops'] if o['op'] == 'put'} | ({W['arrival']} if W else set())
    for b in d['builds']:
        if not b['prefab'] and b['id'] not in placed: w.warnings.append(f'note: building {b["id"]} is never placed, use site() or repeat()')
    steps = {q['id'].split(':')[1]: {s['id'] for s in q['steps']} for q in d['quests']}
    for line, q, s in w.used:
        if q in steps and s not in steps[q]: w.errors.append(f'{line}: quest {q} has no step {s!r}{near(s, steps[q])}')
    if W:
        if W['zones'] and any(z['where'] is None for z in W['zones'][:-1]): w.errors.append('content: only the last zone may have where=None')
        if W['arrival'] and 'spawn' not in {m['k'] for b in d['builds'] if b['id'] == W['arrival'] for m in b['marks']}: w.warnings.append(f"note: the arrival building {W['arrival']} has no mark('spawn')")


def seed(id): return zlib.crc32(id.encode())


from model import *  # noqa: E402  bodies: P B person quad ...
from wk_gear import *  # noqa: E402  tools and gadgets
from grid import *  # noqa: E402  Grid mix ramp weather
item = item_
__all__ = [n for n, v in list(globals().items()) if getattr(v, 'dsl', False) and not n.endswith('_')] + ['toward', 'DIRS', 'OPP', 'shade', 'build', 'prefab', 'item', 'mix', 'ramp', 'weather', 'Grid', 'P', 'B', 'person', 'quad', 'bird', 'bug', 'blob', 'fish', 'floater', 'golem']
