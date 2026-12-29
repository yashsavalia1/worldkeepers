"""bridge.py   the plan (design/) as items, blocks, ores, crops, liquids and recipes. wk.load() calls extend() after every content file, gen.py calls files() and missing().
What content/ or an owner's own file defines stays, only its name and text come from the plan. Every id of the plan is the id in the game."""
import functools, json, math, re, sys, zlib
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent

# Liquids: colour, and millibuckets of "1" in a recipe of the plan. The item with the same id is the bucket.
FLUIDS = {'buried_sun:quenching_oil': ('#3a3226', 250), 'buried_sun:ice_water': ('#a8dcf4', 250), 'buried_sun:carp_oil': ('#f08a2c', 250), 'buried_sun:liquid_sun': ('#ffd84a', 250), 'last_migration:eel_oil': ('#8a7a3a', 250),
          'false_heaven:molten_bell_metal': ('#e8a040', 1000), 'empty_throne:poppy_juice': ('#4a5ac8', 250), 'empty_throne:red_wax': ('#c8281e', 250)}
FOREIGN = {'minecraft:water_bucket': ('minecraft:water', 1000), 'minecraft:lava_bucket': ('minecraft:lava', 250), 'create:honey': ('create:honey', 250)}
# New ores: lowest and highest place, veins in a chunk, and the area of today's world they lie in. The area the plan names (where=) counts as well. A block with ore= in content/ wins.
ORES = {'firstmark:signal_crystal': (-60, 0, 6), 'museum:cloudy_amber': (30, 78, 9, 'dry_sea'), 'workshop:graphite': (40, 130, 9, 'paper_edge'), 'buried_sun:frost_quartz': (20, 150, 9, 'rime'), 'last_migration:raw_wheel_iron': (-10, 92, 9, 'dry_shelf'),
        'sleeping_kingdom:dream_silver': (-30, 60, 7), 'bone_orchard:bone_amber': (30, 95, 6), 'borrowed_moon:moonstone': (30, 96, 9, 'crack'), 'seventh_expedition:battle_sulfur': (10, 90, 6), 'false_heaven:raw_sky_gold': (60, 172, 7, 'loose_acre'), 'empty_throne:rough_ruby': (30, 90, 9, 'margin')}
MORE_ORES = {'workshop': [('zinc_ore', 'Zinc Ore', 'create:raw_zinc', ['#f2efe8', '#8fb0a4'], (40, 130, 7)), ('copper_ore', 'Copper Ore', 'minecraft:raw_copper', ['#f2efe8', '#d0744a'], (40, 130, 7))]}
# Ore blocks of today that give something else now. None: not an ore any more.
GIVES = {'museum:buried_crate': 'museum:brass_scrap', 'last_migration:trodden_seam': 'last_migration:dirty_wool', 'sleeping_kingdom:dream_vein': 'sleeping_kingdom:dream_thread', 'sleeping_kingdom:feather_seam': None, 'borrowed_moon:staple_scrap': 'borrowed_moon:staple_scrap', 'empty_throne:gilt_seam': 'empty_throne:gilt_seam'}
# Rocks on the open land with ore in them, so that the first set needs no tunnels: name, stone, the ore blocks in it, how often in a chunk, and the areas (none: all, a leading ! leaves one out). What has none here has rocks of its own in content/.
ROCKS = {'firstmark': [('iron_rock', 'stone', {'iron_ore': 6, 'coal_ore': 3}, .07, '!fields')],
         'workshop': [('tack_rock', 'chalk_rock', {'tack_ore': 8}, .3, ''), ('zinc_rock', 'chalk_rock', {'zinc_ore': 4, 'copper_ore': 4}, .06, ''), ('graphite_rock', 'chalk_rock', {'graphite_ore': 7}, .12, 'paper_islands')],
         'last_migration': [('wheel_iron_rock', 'shelf_rock', {'raw_wheel_iron_ore': 8}, .1, 'dry_shelf')],
         'sleeping_kingdom': [('vein_rock', 'chalkstone', {'dream_vein': 7}, .1, ''), ('silver_rock', 'chalkstone', {'dream_silver_ore': 8}, .1, '_dream')],
         'bone_orchard': [('giantiron_rock', 'marl', {'giantiron_ore': 8}, .1, ''), ('amber_rib', 'weathered_bone', {'bone_amber_ore': 7}, .12, 'rib_hills')],
         'seventh_expedition': [('gun_ore_rock', 'yard_rock', {'scale_ore': 7}, .15, '')]}
NO_VEIN = {'bone_orchard:long_bone', 'false_heaven:hanging_stone', 'borrowed_moon:staple_scrap', 'museum:buried_crate'}
# Crops of the plan: the ground they grow on besides a field, the ripe plant (None: another block grows out of it).
CROPS = {'museum:late_thyme': (), 'workshop:ladder_beans': (), 'buried_sun:sunwort': (), 'last_migration:barley': (), 'sleeping_kingdom:lavender': (), 'bone_orchard:marrowfat_peas': ('!bone_orchard:bone_soil',), 'bone_orchard:giants_seed': ('!bone_orchard:bone_soil',),
         'borrowed_moon:dust_potato': ('borrowed_moon:moon_dust',), 'seventh_expedition:waitwheat': (), 'false_heaven:waitfruit': ('minecraft:grass_block', 'minecraft:dirt'), 'empty_throne:dock_leaf': ()}
# Food: hunger, filling, what it does (seconds, strength). What no effect of the game can do belongs to its world.
FOODS = {'firstmark:eel_pie': (8, .9, [('regeneration', 300, 0)]), 'workshop:beans_on_a_rung': (8, .9, [('jump_boost', 180, 1)]), 'last_migration:walking_stew': (9, .9, [('speed', 300, 1)]), 'sleeping_kingdom:lavender_milk': (4, .8, [('regeneration', 300, 0)]),
         'bone_orchard:pea_soup': (9, .9, [('regeneration', 300, 0)]), 'bone_orchard:medlar_jam': (3, .4, [('absorption', 300, 1)]), 'seventh_expedition:fort_biscuit': (4, .6, [('strength', 20, 0)]), 'seventh_expedition:canteen_soup': (9, .9, [('resistance', 300, 0)]),
         'false_heaven:standing_rain': (2, .4, [('slow_falling', 45, 0)]), 'false_heaven:founders_pie': (8, .9, [('health_boost', 300, 2)]), 'buried_sun:pipe_soup': (8, .9, [('fire_resistance', 300, 0)])}
MORE_BLOCKS = {'sleeping_kingdom:dream_fire'}
# Registered by storage/ and farming/ out of the classes of that mod, with their pictures: mod -> its blocks, its items.
ELSEWHERE = {'reinfchest': (['firstmark:steel_chest', 'museum:brass_chest', 'workshop:tack_chest'], []),
             'tonifarming': (['firstmark:steel_sprinkler', 'museum:brass_sprinkler', 'museum:brass_harvester', 'workshop:tack_sprinkler', 'workshop:tack_harvester'],
                             ['firstmark:steel_watering_can', 'museum:brass_watering_can', 'museum:brass_tiller', 'museum:brass_sickle', 'workshop:tack_watering_can', 'workshop:tack_tiller', 'workshop:tack_sickle'])}
OWNER = {i: mod for mod, lists in ELSEWHERE.items() for l in lists for i in l}
# What stands for a whole family in a recipe.
TAGS = {'minecraft:oak_planks': 'minecraft:planks', 'minecraft:spruce_planks': 'minecraft:planks', 'minecraft:oak_trapdoor': 'minecraft:wooden_trapdoors', 'minecraft:white_wool': 'minecraft:wool', 'minecraft:chest': 'c:chests/wooden'}
# Already there with the very same recipe.
USUAL = {('minecraft:iron_ingot', 'minecraft:raw_iron'), ('minecraft:copper_ingot', 'minecraft:raw_copper'), ('minecraft:book', 'minecraft:paper'), ('minecraft:bookshelf', 'minecraft:oak_planks'), ('create:zinc_ingot', 'create:raw_zinc')}
# Recipes of other mods that go away, by id. Their things carry the same ids and are hidden in the recipe book.
GONE = [r'tonifarming:(golden|diamond|netherite)_.*', r'tonifarming:guide_book', r'reinfchest:.*', r'travelersbackpack:.*(tier_upgrade.*|_smithing)']
# These take the same thing as one of ours, and a machine only asks for the first.
CLASH = [r'create:milling/coal', r'create:haunting/infested_stone_bricks', r'create:cutting/.*dark_oak_log.*']
# Recipes of others that stay beside ours, although ours gives the same thing.
BESIDE = {'farmersdelight:straw', 'farmersdelight:organic_compost', 'farmersdelight:rich_soil', 'create:zinc_ingot', 'create:brass_ingot'}

SHAPES = dict(ingot='steel|iron|brass|gold|silver|metal|copper', dust='dust|powder|mix|blend|flour|meal|mash|sawdust', gem='crystal|quartz|ruby|amber|core|heart|moonstone', shard='shard|raw|scrap|piece|splinter|sulfur|graphite', gear='gear|gears|motor|engine|mechanism|clockwork|wheel|spring',
              cloth='cloth|hide|skin|wool|sheet|plate|leather|silk|curtain|fur|linen|coat|costume|patch|peel|board|paper|blueprint', cord='twine|rope|string|cord|chain|strap|ribbon|wire|thread', key='key|keys|winch|puller', bell='bell|clock', horn='horn|drum', bottle='oil|juice|remover|glue|paint', map='map',
              tooth='tooth|teeth|tusk|claw|nail|hook|rivets?', feather='feather|down', leaf='leaf|herb|rosemary|thyme|moss|root', seed='seeds?', fruit='berry|pear|medlars|pumpkin', stone='stone|rock|marble|brick|soil', lamp='lamp|lantern|candle|flare', seal='seal', bread='pie|biscuit|dough|cake', bowl='soup|stew', seal_='crest',
              tool='upgrade|weapon|spade|rod|grower|blade|knife', boots='springs', glider='glider|wings', mask='mask', ring='ring', bone='bone')
HUES = dict(steel='#8a94a0', iron='#9aa0a6', brass='#c8a04a', gold='#e8b83c', silver='#d4dae2', copper='#d0744a', crystal='#5ab8f0', amber='#f0a030', ruby='#d02838', wax='#efe6c0', black='#2a2a32', red='#b8342c', white='#eceae4', moon='#dfe3ee', sun='#ffb63a', fire='#ff7a2a', frost='#a8dcf4', ice='#a8dcf4',
            dream='#9a8ad8', lavender='#a890d8', bone='#e6dcc3', wood='#b08450', board='#b08450', root='#7a9a4a', eel='#7a6a4a', glass='#c8e4ea', sulfur='#e6d23c', graphite='#4a4c54', sky='#bfe0f4', royal='#e0b040', marble='#efeae0', paper='#f2ecdc', oil='#b8862c', leather='#8a5a3a', hide='#8a5a3a', stone='#a09a90')


# --- the plan ---------------------------------------------------------------------------------------------------------
@functools.cache
def plan():
    """The same as wk/plan.json."""
    import plan_export
    return json.loads(plan_export.text())


@functools.cache
def places(): return {**plan()['worlds'], **plan()['gates']}
@functools.cache
def things():
    """id -> raw or item of the plan. The first world that names one counts."""
    out = {}
    for w in places().values():
        for x in w['raws'] + w['items']: out.setdefault(x['id'], x)
    return out
@functools.cache
def frame():
    """Everything a portal is built of."""
    return {b for w in places().values() for p in w['portals'] for b, _ in p['blocks']}
@functools.cache
def look():
    try: from bridge_look import LOOK
    except ImportError: return {}
    return LOOK

def text(x): return x.get('use') or x.get('how') or ''
def guess(id, name):
    """A picture out of the words of the name."""
    words = [w.lower().strip("'s") for w in re.findall(r"[A-Za-z']+", name)] or ['thing']; hit = lambda d: [k for w in reversed(words) for k, v in d.items() if re.fullmatch(v if d is SHAPES else k, w)]
    shape = next(iter(hit(SHAPES)), 'gem').rstrip('_'); h = zlib.crc32(id.encode()); own = f'#{90 + h % 130:02x}{80 + (h >> 8) % 130:02x}{70 + (h >> 16) % 130:02x}'; hues = list(dict.fromkeys(HUES[k] for k in reversed(hit(HUES)))) + [own]
    return shape, hues[:3]


def picture(id, name, block=False):
    """(shape, colours) of an item, or (look, colours, shape) of a block. Never fails."""
    v = look().get(id)
    if v and len(v) == (3 if block else 2): return tuple(v)
    shape, colours = guess(id, name); colours = list(v[1]) if v else colours
    if not block: return shape, colours
    words = name.lower(); k = next((l for l, r in dict(lamp='lamp|lantern|socket', glass='glass', dirt='soil', planks='beam|timber|board', gold='gold|clamp|gear|clock|seal', bricks='brick', marble='marble', stone='').items() if re.search(r, words)), 'stone'); return k, colours, None


# --- items and blocks -------------------------------------------------------------------------------------------------
def extend(w):
    """Adds to a world what the plan names and nobody has defined, and gives the rest its new name and text."""
    import wk
    ns = w.ns; known = {i for k in ('item', 'block') for i in w.ids.get(k, {})}; data = w.data; mine = {i.split(':')[1]: x for i, x in things().items() if i.split(':')[0] == ns}
    # An old recipe for a thing of the plan goes, the plan has its own or none.
    old = lambda o: {o} if ':' in o else {f'{ns}:{o}', *([] if o in known else [f'worldkeepers:{o}', f'minecraft:{o}'])}
    made = {i for i in things() if i.split(':')[0] != 'minecraft'} | {r['out'] for p in places().values() for r in p['recipes'] if r['out'].split(':')[0] != 'minecraft'}
    data['recipes'] = [r for r in data['recipes'] if not old(str(r['key'])) & made]
    for b in data['blocks']:
        if b['id'] in GIVES and b['ore']:
            to = GIVES[b['id']]; b['ore'] = to and [to, *b['ore'][1:]]; b['drops'] = 'self' if to in (None, b['id']) else to
    have = {x['id'].split(':')[1]: (s, x) for s in ('items', 'blocks', 'accessories') for x in data[s]}
    for id, x in mine.items():
        if id in have:
            s, h = have[id]; h['name'] = x['name']; h['lore' if s in ('items', 'blocks') else 'text'] = text(x)
            if s == 'items' and h['kind'] != 'food' and x.get('type', 'part') == 'part': h.update(kind='material', stack=64, use=None)
            if s == 'items' and h['kind'] == 'letter': h['kind'] = 'tool'
            v = look().get(f'{ns}:{id}')
            if v and len(v) == 2 and s in ('items', 'accessories'): h.update(shape=v[0], colors=list(v[1]))
        elif id not in known and f'{ns}:{id}' not in OWNER: create(w, wk, id, x)
    for id, name, gives, colours, at in MORE_ORES.get(ns, []): wk.block(id, name, 'ore', colours, hard=3, ore=(gives, *at)) if id not in known else None
    if ns == 'bone_orchard': next(b for b in data['blocks'] if b['id'] == 'bone_orchard:bone_soil')['shape'] = 'soil'
    here = {x['id']: x for s in ('items', 'blocks') for x in data[s]}
    for id, ground in CROPS.items():
        if id in here and f'{id}_crop' not in here: crop(w, wk, here[id], ground)
    for r in recipes(ns):  # what lies on the Depot between two steps of an assembly
        if r['how'] == 'assembly' and r['out'].split(':')[0] == ns: s, c = picture(r['out'], plan()['names'][r['out']]); wk.item_('unfinished_' + r['out'].split(':')[1], f'Unfinished {plan()["names"][r["out"]]}', s, c, 'Your machines are not done with it yet.', stack=1)
    for b in data['blocks']:
        gives = str(b['ore'][0]) if b.get('ore') else b['id']; k = things().get(gives if ':' in gives else f'{ns}:{gives}')
        if k and k.get('kind') == 'ore' and 'tools1' in k['need']: b['need'] = f'{ns}:1'

    for id, stone, ores, often, area in ROCKS.get(ns, []):
        wk.prefab(id, (7, 6, 7), base=(3, 1, 3))(functools.partial(rock, stone, [o for o, n in ores.items() for _ in range(n)]))
        for z in data['world']['zones']:
            if area.lstrip('!') in z['id'] and area[:1] != '!' or area[:1] == '!' and area[1:] not in z['id']: z['scatter'].append(wk.sc(id, often))


def rock(stone, ores, g):
    """A round rock, half a block of it in the ground, with a slanting vein of exactly these blocks on its outside."""
    body = {(x, y, z) for x in range(7) for y in range(6) for z in range(7) if (x - 3) ** 2 + ((y - 2) * 1.1) ** 2 + (z - 3) ** 2 < 9.6}
    skin = [c for c in body if c[1] > 1 and any((c[0] + a, c[1], c[2] + d) not in body for a, d in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    turn = lambda c: math.atan2(c[2] - 3, c[0] - 3) % math.tau; slant = lambda c: abs(c[1] - 3 - .8 * math.sin(turn(c)))
    skin = sorted(skin, key=lambda c: (slant(c) > .9, turn(c), slant(c))); vein = [c for c in skin if slant(c) <= .9]  # a band around it, evenly shared by all four sides
    skin = [vein[k * len(vein) // len(ores)] for k in range(len(ores))]
    for c in body: g.set(*c, stone)
    for c, o in zip(skin, ores): g.set(*c, o)


def create(w, wk, id, x):
    """A thing nobody has defined."""
    full = f'{w.ns}:{id}'; name = x['name']; kind = x.get('kind'); type = x.get('type')
    if full in FLUIDS: wk.item_(id, f'{name} Bucket', 'bucket', picture(full, name)[1], text(x), stack=1); w.data['items'][-1]['fluid'] = FLUIDS[full][0]; return
    if full == 'bone_orchard:giant_pumpkin':
        k, colours, _ = look()[f'{full}_block']; wk.block(id, name, k, colours, shape='cube', sound='wood', tool='axe', hard=1); w.data['blocks'][-1].update(lore=text(x), shape='giant'); return
    if full == 'empty_throne:world_throne':
        g, r, s = look().get(full, (0, ['#e0b84a', '#a8243c', '#8fd0ff']))[1]; core = [wk.B((x, y, 13.4), (1.4, 1.4, .8), s, glow=True) for x, y in ((2, 25), (5, 27.4), (7.3, 28.2), (9.6, 27.4), (12.6, 25))]
        wk.block(id, name, 'gold', [g, r, s], shape='prop', light=9, hard=2, model=[wk.B((1, 0, 1), (14, 7, 13), g, 'metal'), wk.B((2, 7, 1.5), (12, 2, 11.5), r, 'cloth'), wk.B((0, 7, 1), (2, 6, 12), g, 'metal'), wk.B((14, 7, 1), (2, 6, 12), g, 'metal'), wk.B((1, 7, 13), (14, 20, 2), g, 'metal'), wk.B((3, 10, 12.4), (10, 14, .8), r, 'cloth'), *core])
        w.data['blocks'][-1].update(lore=text(x), icon=list(look().get(full) or picture(full, name))); return
    if type == 'block' or full in frame() or full in MORE_BLOCKS:
        k, colours, shape = picture(full, name, True); lamp = re.search(r'lamp|clock|socket|key stone|fire', name.lower())
        wk.block(id, name, k, colours, shape=shape, hard=2, light=14 if lamp else 0, tool=None if full in frame() else ''); w.data['blocks'][-1]['lore'] = text(x)
        flat = look().get(f'{full}_icon') or look().get(full); b = w.data['blocks'][-1]
        if flat and len(flat) == 2: b['icon'] = list(flat)
        stone = look().get(f'{w.ns}:gate_stone')
        if id == 'gate_seal' and stone: b.update(look=stone[0], colors=stone[1], stamp=True)
        return
    if full not in look(): raise SystemExit(f'{full} ({name}) has no picture: give it a line in tools/bridge_look.py')
    s, c = picture(full, name)
    if type == 'food' or full in FOODS: h, f, e = FOODS.get(full, (6, .8, [])); wk.food(id, name, s, c, h, f, e, text(x))
    else: wk.item_(id, name, s, c, text(x), kind='key' if type in ('key', 'summon') else 'tool' if type in ('gear', 'machine', 'farm', 'storage') else 'material', stack=1 if type in ('gear', 'key', 'summon') else 64)
    if full in ORES and f'{id}_ore' not in w.ids.get('block', {}):
        lo, hi, veins, *zones = ORES[full]; k, colours, shape = picture(f'{full}_ore', name, True); wk.block(f'{id}_ore', f'{name} Ore', 'ore' if f'{full}_ore' not in look() else k, colours if f'{full}_ore' in look() else ['#8f8a80', *c][:3], shape=shape, hard=3, light=6 if 'glow' in text(x) else 0, ore=(id, lo, hi, veins))
        b = w.data['blocks'][-1]; zones += [x['where']] if re.fullmatch(r'[a-z_]+', x['where']) else []; at = [z for z in zones if z in w.ids.get('zone', {})]
        if zones and not at: w.warnings.append(f'bridge: {full} lies everywhere, this world has no area called {" or ".join(zones)}. Name one so, or write the ore block by hand')
        if full == 'sleeping_kingdom:dream_silver': b['ore_dream'] = True
        if at: b['ore_in'] = [f'{w.ns}:{z}' for z in at]


def crop(w, wk, seed, ground):
    """The plant that grows on a field out of a thing of the plan. Four pictures, eight ages like wheat."""
    id = seed['id'].split(':')[1]; v = look().get(f'{seed["id"]}_plant') or look().get(f'{seed["id"]}_crop'); wild = next((b for b in w.data['blocks'] if b['shape'] in ('plant', 'tall_plant') and (b['id'] == seed['id'] or b['drops'] == id or b['drops'] == seed['id'])), None)
    k, colours = (v[0], v[1]) if v else (wild['look'], wild['colors']) if wild else ('crop', ['#6a9a3a', *picture(seed['id'], seed['name'])[1]][:3])
    wk.block(f'{id}_crop', seed['name'], k, colours, shape='plant', hard=0, sound='grass', drops=id)
    b = w.data['blocks'][-1]; b.update(shape='crop', ground=[g.lstrip('!') for g in ground], only=any(g[0] == '!' for g in ground), seed=seed['id'], **({'grows': 'bone_orchard:giant_pumpkin'} if id == 'giants_seed' else {})); seed['crop'] = b['id']


# --- recipes ----------------------------------------------------------------------------------------------------------
def recipes(ns):
    """All recipes the plan has in one world, the weapons of its set and the extra weapons included."""
    return places()[ns]['recipes'] + [r for _, _, r in plan()['weapons'].get(ns, [])[1:]] + [x['r'] for x in plan()['rare'].get(ns, []) if x.get('r')] if ns in places() else []


def files(w, d, out):
    """Recipes, names of what others register, liquids and tags as files of the data and resource pack."""
    ns = w.ns; A = lambda p, o: out.__setitem__(f'{p}.json', json.dumps(o, separators=(',', ':'))); lang = json.loads(out[f'assets/{ns}/lang/en_us.json']); names = plan()['names']
    lang['item.tide.netherite_fishing_rod'] = names['tide:netherite_fishing_rod']  # the only thing of another mod with a new name. In every world, so that one of them is read after tide
    for b in d['blocks']:
        if b.get('crop'): lang[f'item.{b["id"].replace(":", ".")}'] = b['name']  # in the bag it is the seed
    for kind, i in ((k, i) for lists in ELSEWHERE.values() for k, l in zip(('block', 'item'), lists) for i in l):
        if i.split(':')[0] == ns: lang[f'{kind}.' + i.replace(':', '.')] = things()[i]['name']
    for i, (colour, _) in FLUIDS.items():
        if i.split(':')[0] != ns: continue
        id = i.split(':')[1]; lang[f'block.{ns}.{id}'] = things()[i]['name']; A(f'assets/{ns}/blockstates/{id}', {'variants': {'': {'model': 'minecraft:block/water'}}})
    A(f'assets/{ns}/lang/en_us', lang)
    for id, r in written(ns): A(f'data/{ns}/recipe/{id.split(":")[1]}', recipe(ns, r))
    need = [b['id'] for b in d['blocks'] if b.get('need')]; vein = [b['id'] for b in d['blocks'] if b.get('ore') and b['id'] not in NO_VEIN]
    if need: A(f'data/{ns}/tags/block/needs_tools', {'values': need})
    if vein: A(f'data/{ns}/tags/block/ores', {'values': vein})


def shared():
    """Tags over all worlds, and what goes away of other mods: by the thing it makes, or by its id."""
    ids = lambda t: [{'id': f'#{ns}:{t}', 'required': False} for ns in places()]; tag = lambda v: json.dumps({'replace': False, 'values': v})
    out = {f'data/minecraft/tags/block/incorrect_for_{m}_tool.json': tag(ids('needs_tools')) for m in ('wooden', 'stone', 'iron', 'gold', 'diamond', 'netherite')} | {f'data/worldkeepers/tags/block/needs_tools/{ns}.json': tag([{'id': f'#{ns}:needs_tools', 'required': False}]) for ns in places()}
    made = sorted({r['out'] for ns in places() for r in recipes(ns) if r['out'].split(':')[0] not in ('minecraft', *places(), 'worldkeepers')} - BESIDE)
    listed = [dict(id=i, out=r['out'], n=r['n'], how=r['how'], ins=[k for k, _ in r['ins']], **({'grid': r['grid'], 'key': r['key']} if r['how'] == 'craft' else {}), mods=mods(r)) for ns in places() for i, r in written(ns)]
    lies = {}  # the metal of a world lies in its dungeons and small places as well, see design/loot.py
    for ns, at in plan()['spoils'].items():
        called = {p['id']: p['name'] for p in places()[ns]['places']}
        for d, (chests, mini) in at.items():
            for i in chests: lies.setdefault(i, []).append(called[d])
    for i in sorted({*lies, *(i for i, x in things().items() if 'how' in x)}):  # a page in the recipe book that says where it comes from
        x = things().get(i, {}); text_ = ' '.join([*([x['how']] if 'how' in x else []), *(['Also in the chests here: ' + ', '.join(lies[i]) + '.'] if i in lies else [])])
        out[f'assets/emi/recipe/additions/wk_{i.replace(":", "_")}.json'] = json.dumps({'type': 'emi:info', 'stacks': [f'item:{i}'], 'text': [text_.replace('%', '%%')]}, ensure_ascii=False)
    out['data/create/tags/block/fan_processing_catalysts/haunting.json'] = tag([{'id': 'sleeping_kingdom:dream_fire', 'required': False}])
    return out | {'data/c/tags/block/ores.json': tag(ids('ores')), 'data/worldkeepers/tags/block/vein_ores.json': tag([{'id': '#c:ores', 'required': False}, *ids('ores')]), 'wk/gone.json': json.dumps(dict(recipes=listed, out=[*made, 'minecraft:paper'], ids=[*GONE, *CLASH])),
                  'assets/emi/index/stacks/worldkeepers.json': json.dumps({'filters': [f'/^{i}$/' for i in [*GONE, '.*:unfinished_.*']]})}


def written(ns):
    """[(id of the file, recipe)] of one world, without those the game has already."""
    out = []; seen = {}
    for r in recipes(ns):
        if any((r['out'], i) in USUAL for i, _ in r['ins']): continue
        o, id = r['out'].split(':'); k = id if o == ns else f'{o}_{id}'; seen[k] = seen.get(k, 0) + 1; out.append((f'{ns}:{k}' + (f'_{seen[k]}' if seen[k] > 1 else ''), r))
    return out


SIMPLE = dict(mill='milling', wash='splashing', haunt='haunting', polish='sandpaper_polishing', crush='crushing', press='pressing', saw='cutting', mix='mixing', heat='mixing', superheat='mixing', compact='compacting', deploy='deploying', fill='filling', drain='emptying')
TIME = dict(mill=100, crush=150, saw=50)
OVEN = dict(smelt=('smelting', 200), blast=('blasting', 100), smoke=('smoking', 100))


def item(i): return {'tag': TAGS[i]} if i in TAGS else {'item': i}
def wet(i): return FLUIDS.get(i) and (i, FLUIDS[i][1]) or FOREIGN.get(i)
def pour(i, n=1): f, mb = wet(i); return {'type': 'neoforge:single', 'fluid': f, 'amount': mb * n}
def result(i, n):
    if i in FLUIDS: return {'id': i, 'amount': FLUIDS[i][1] * n}
    return {'id': i, **({'count': n} if n > 1 else {})}


def mods(r):
    """The mods a recipe needs: for its machine and for its things."""
    ids = [r['out'], *(i for i, _ in r['ins'])]; how = r['how']
    return sorted({i.split(':')[0] for i in ids} & {'create', 'farmersdelight', 'tide', 'tonifarming', 'toms_storage'} | {OWNER[i] for i in ids if i in OWNER} | ({'farmersdelight'} if how in ('cut', 'cook') else {'create'} if how in SIMPLE or how in ('bigcraft', 'assembly') else set()))


def recipe(ns, r):
    """One recipe of the plan in the form its machine reads."""
    how, o, n = r['how'], r['out'], r['n']; need = mods(r); many = dict(map(tuple, r['ins']))
    part = lambda i: pour(i, many[i]) if wet(i) else item(i)
    if how == 'loose': j = {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [item(i) for i, k in r['ins'] for _ in range(k)], 'result': {'id': o, 'count': n}}
    elif how in ('craft', 'bigcraft'):
        wide = max(map(len, r['grid'])); j = {'type': 'minecraft:crafting_shaped' if how == 'craft' else 'create:mechanical_crafting', 'category': 'misc', 'key': {c: item(i) for c, i in r['key'].items()}, 'pattern': [row.ljust(wide) for row in r['grid']], 'result': {'id': o, 'count': n}}
        if how == 'bigcraft': j['accept_mirrored'] = True
    elif how in OVEN:
        k, t = OVEN[how]; j = {'type': f'minecraft:{k}', 'category': 'food' if things().get(o, {}).get('type') == 'food' or how == 'smoke' else 'misc', 'ingredient': item(r['ins'][0][0]), 'result': {'id': o, 'count': n}, 'experience': .35, 'cookingtime': t}
    elif how == 'cut': j = {'type': 'farmersdelight:cutting', 'ingredients': [item(r['ins'][0][0])], 'result': [{'item': {'id': o, 'count': n}}], 'tool': {'tag': 'c:tools/knife'}}
    elif how == 'cook': j = {'type': 'farmersdelight:cooking', 'ingredients': [item(i) for i, k in r['ins'] for _ in range(k)], 'recipe_book_tab': 'meals' if things().get(o, {}).get('type') == 'food' else 'misc', 'result': {'id': o, 'count': n}, 'experience': .35, 'cookingtime': 200}
    elif how == 'assembly':
        base = r['ins'][0][0]; half = 'create:incomplete_precision_mechanism' if o == 'create:precision_mechanism' else o.replace(':', ':unfinished_'); steps = []
        for s, *more in r['steps']: steps.append({'type': f'create:{SIMPLE[s]}', 'ingredients': [item(half), *(pour(i) if s == 'fill' else item(i) for i in more)], 'results': [{'id': half}]})
        j = {'type': 'create:sequenced_assembly', 'ingredient': item(base), 'transitional_item': {'id': half}, 'sequence': steps, 'loops': r['loops'], 'results': [{'id': o, 'count': n}]}
    else:
        j = {'type': f'create:{SIMPLE[how]}', 'ingredients': [part(i) for i, k in r['ins'] for _ in range(1 if wet(i) else k)], 'results': [result(o, n)]}
        if how in TIME: j['processing_time'] = TIME[how]
        if how in ('heat', 'superheat'): j['heat_requirement'] = how + 'ed'
    return {**({'fabric:load_conditions': [{'condition': 'fabric:all_mods_loaded', 'values': need}]} if need else {}), **j}


def missing(gen):
    """One line per world: ids in recipes of the plan that are nothing in the game."""
    have = set()
    for f in gen.glob('assets/*/lang/en_us.json'): have |= {f'{ns}:{i}' for k, ns, i in (m.groups() for m in (re.fullmatch(r'(item|block)\.(\w+)\.(\w+)', k) for k in json.loads(f.read_text())) if m)}
    for f in (ROOT / 'design/mods').glob('*.json'):
        if f.stem in ('minecraft', 'create', 'farmersdelight', 'tide', 'tonifarming', 'toms_storage'): have |= {f'{f.stem}:{i}' for i in json.loads(f.read_text())}
    have |= {'minecraft:quartz', 'create:honey'}
    for ns in places():
        gone = sorted(({i for r in recipes(ns) for i in [r['out'], *(i for i, _ in r['ins'])]} | {x['id'] for x in places()[ns]['raws'] + places()[ns]['items']}) - have)
        if gone: print(f'plan: {ns}: {len(gone)} ids are nothing in the game: {" ".join(gone[:20])}')
        f = gen / f'wk/{ns}.json'; d = json.loads(f.read_text()) if f.exists() else {'blocks': []}; given = {b['drops'] for b in d['blocks']} | {b['id'] for b in d['blocks'] if b['drops'] == 'self'}
        dry = [x['id'] for x in places()[ns]['raws'] if x['kind'] in ('ore', 'crop', 'plant') and x['id'].split(':')[0] == ns and x['id'] not in given]
        if dry: print(f'plan: {ns}: no block gives {" ".join(dry)}')
