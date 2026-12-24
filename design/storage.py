"""storage.py   where one keeps things: the backpack (Traveler's Backpack) and all chests on one screen (Tom's Simple Storage, mods/toms_storage.json), with our own metals. check.py reads it, page.py shows it.

The backpack stays the same one. Each world up to the third has one upgrade for it, put on at the forge, one after the other. The mod's iron, gold, diamond and netherite upgrades are gone.
Chests: Tom's has no room of its own, it only shows what is in the chests. So there are bigger ones, each made out of the last, two side by side make a double one (Reinforced Chests, with our metals in place of its own).
Tom's: the recipes stand in worlds 1 to 3. Whatever took ender pearls, comparators, glowstone, diamonds or netherite has a new recipe, the wooden ones stay."""
FIRST = (27, 2)  # slots for items, places for extras like a crafting table
# world, item, its metal, slots, places for extras
STEPS = [('firstmark', 'backpack_up_1', 'firstmark_steel', 45, 3), ('museum', 'backpack_up_2', 'brass_sheet', 72, 4), ('workshop', 'backpack_up_3', 'tack_sheet', 99, 6)]
WOOD = 27  # slots of the ordinary chest
# world, item, its metal, slots. A double one has twice as many
CHESTS = [('firstmark', 'steel_chest', 'firstmark_steel', 54), ('museum', 'brass_chest', 'brass_sheet', 81), ('workshop', 'tack_chest', 'tack_sheet', 108)]
# world, what one can do from then on, its parts, small things beside it
TOMS = [
    ('firstmark', 'Search all your chests in one list. Take items out or put them away.', ['inventory_connector', 'storage_terminal'], ['trim', 'inventory_proxy', 'inventory_configurator', 'filing_cabinet', 'open_crate']),
    ('museum', 'Craft on the screen using items from your chests. Connect chests in other rooms and let farms and machines store items automatically.', ['crafting_terminal', 'wireless_terminal', 'inventory_cable', 'inventory_cable_connector', 'inventory_interface', 'basic_inventory_hopper'], ['item_filter', 'polymorphic_item_filter', 'tag_item_filter', 'level_emitter']),
    ('workshop', 'Access your storage from anywhere in any world. Beat the Iron Giant and use his Workshop Core. No beacon needed.', ['adv_wireless_terminal'], []),
]
METAL = dict(firstmark='firstmark_steel', museum='brass_sheet', workshop='tack_sheet')
CHAIN = dict(crafting_terminal='storage_terminal', wireless_terminal='storage_terminal', adv_wireless_terminal='wireless_terminal')
CORE = ('adv_wireless_terminal', 'workshop:master_rivet')  # the drop of the final boss of world 3 takes the place of the beacon
NOT = ('beacon', 'pearl', 'ender', 'quartz', 'comparator', 'glowstone', 'diamond', 'netherite', 'gold_ingot', 'blaze', 'nether_')


def ids(): return {f'toms_storage:{i}': w for w, _, *lists in TOMS for l in lists for i in l} | {f'{w}:{i}': w for w, i, *_ in CHESTS}


def check(worlds, by):
    bad = []; last = FIRST; order = list(METAL)
    for w, i, metal, *size in STEPS:
        r = by.get(f'{w}:{i}')
        if not r: bad.append(f'{w}: {i} has no recipe'); continue
        ins = [x for x, _ in r['ins']]
        if f'{w}:{metal}' not in ins: bad.append(f'{w}: {i} has to be made of {metal}')
        if any(x.split(':')[0] in worlds and x.split(':')[0] != w for x in ins): bad.append(f'{w}: {i} needs something from another world')
        if any(k in x for x in ins for k in (*NOT, 'iron_ingot')): bad.append(f'{w}: {i} takes an ordinary metal')
        if not all(a > b for a, b in zip(size, last)) or size[0] % 9 or size[0] > 154: bad.append(f'{w}: {i} has a wrong size')
        last = size
    before, size = 'minecraft:chest', WOOD
    for w, i, metal, slots in CHESTS:
        ins = [x for x, _ in by.get(f'{w}:{i}', dict(ins=[]))['ins']]
        if before not in ins or f'{w}:{metal}' not in ins: bad.append(f'{w}: {i} has to be made of {before} and {metal}')
        if any(n in x for x in ins for n in NOT) or slots <= size or slots % 9: bad.append(f'{w}: {i} has a wrong size or metal')
        before, size = f'{w}:{i}', slots
    mine = ids()
    for w, W in worlds.items():
        bad += [f'{w}: {x["id"]} is of type storage but not in storage.py' for x in W['items'] if x['type'] == 'storage' and mine.get(x['id']) != w]
    if CORE[1] not in {x for x, _ in by.get(f'toms_storage:{CORE[0]}', dict(ins=[]))['ins']}: bad.append(f'workshop: {CORE[0]} needs {CORE[1]}')
    for w, _, main, more in TOMS:
        have = {x['id'] for x in worlds[w]['items'] if x['type'] == 'storage'}
        for i in main + more:
            k = f'toms_storage:{i}'; ins = [x for x, _ in by.get(k, dict(ins=[]))['ins']]
            if k not in have or not ins: bad.append(f'{w}: {k} needs an item() of type storage and a recipe'); continue
            bad += [f'{w}: {k} takes {x}, that does not fit' for x in ins if any(n in x for n in NOT)]
            bad += [f'{w}: {k} takes {x} from a later world' for x in ins if (x.split(':')[0] in worlds and x.split(':')[0] not in order[:order.index(w) + 1]) or order.index(mine.get(x, w)) > order.index(w)]
            if i in CHAIN and f'toms_storage:{CHAIN[i]}' not in ins: bad.append(f'{w}: {k} has to be made from {CHAIN[i]}')
        for i in main:
            if i != 'basic_inventory_hopper' and not any(x in (f'{w}:{METAL[w]}', 'museum:clock_gear') for x, _ in by[f'toms_storage:{i}']['ins'] if f'toms_storage:{i}' in by): bad.append(f'{w}: {i} has nothing of the metal of its world')
    return bad
