"""coins.py   coins, shops and the gacha. The coin is the one the game has today (worldkeepers:coin, the Copper Mark), now with a Silver Mark, a Gold Mark and a purse: 100 copper are 1 silver, 100 silver are 1 gold, no recipe makes coins.
check.py reads it, page.py shows it. All amounts are counted in "units": one unit is UNIT[layer] copper, so everything grows with the worlds and old savings never skip a world."""
import enchants, plan
UNIT = {1: 5, 2: 10, 3: 20, 4: 40, 5: 80, 6: 160, 7: 320}

# --- what one earns, in units ---
MAIN = (3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5)  # main quest number 1 to 12, more later in the world
SIDE, CHEST, CHESTS, FOUND, FINDS = 3, 1, 6, 1, 4  # side and class quest. A dungeon chest, how many of them. A searched wreck or heap, how many of them hold coins
ENEMY, CARRY, ON_THE_WAY = .6, 50, 60  # an enemy that carries coins (not rounded), how many percent of them do, how many enemies one meets on the way. Minecraft's own monsters count too
MINI, MINI_AGAIN, BOSS, BOSS_AGAIN = 8, 4, 20, 10
OWNED = 10  # instead of a special weapon one has already

# --- shops: what a piece is worth in units, and how many one buys at once. Anybody can buy as much as they can pay for, also what they have never found ---
WORTH = dict(ore=1, common=.4, crop=.8, plant=1, drop=1.25, fish=2.5, scavenge=2.5, loot=4)
PORTION = dict(ore=2, common=4, crop=2, plant=1, drop=1, fish=1, scavenge=1, loot=1)
PRIZE = dict(ore=8, common=16, crop=8, plant=4, drop=4, fish=2, scavenge=2, loot=2)  # one portion out of the gacha
LOST = 50  # percent of all marks one loses by dying, unless one wears the Money Amulet (firstmark:money_amulet)
SELL = .2  # a shop buys back what it sells, for this share of its price
PURSE = 10  # units one shop person spends on each player in one Minecraft day
NOT_SOLD = ('miniboss', 'boss')
SHOPS = dict(
    firstmark=dict(marta='mc:raw_iron mc:raw_copper mc:coal signal_crystal', joan='rut_hide tallow black_feather old_gears glow_root', hettie='mc:wheat mc:sugar_cane rope_eel'),
    museum=dict(otto='brass_scrap cloudy_amber', winnie='late_thyme winter_pear early_herring', rob='paper_dust red_cord red_quill stopped_clock clock_spring velvet_drape dirty_lens gold_frame'),
    workshop=dict(spare='', huff='tack_scrap create:raw_zinc graphite kiln_coal', bert='pine_heartwood ladder_beans', hal='tack_pike glue clay_lump broken_toy toy_motor old_paint'),
    buried_sun=dict(ruth='raw_embersteel frost_quartz', marn='sunwort wick_eel boiler_carp', hob='slag_shard moth_dust rime_shard guard_armor brass_ring reading_lamp frozen_blade'),
    last_migration=dict(lina='dirty_wool raw_wheel_iron', dob='barley kneeroot_root road_eel', perrin='mc:leather old_coat burr_hook brass_corner hobnail shepherd_shears sheep_bell old_wheel bed_spring'),
    sleeping_kingdom=dict(barnaby='dream_thread dream_silver old_linen', augusta='lavender moth_dust eider_down', percy='pillow_puffer', mabel='black_horsehair cloth_knife loom_needle bed_spring red_velvet'),
    bone_orchard=dict(quin='raw_giantiron long_bone bone_amber', barney='rosemary medlars marrowfat_peas giant_pumpkin', teasel='skull_honey rib_fish', tansy='cord_fibre giant_hook giants_seed worn_spade milk_tooth grave_moss'),
    borrowed_moon=dict(corr='staple_scrap moonstone', ster='ballast_cod kite_herring loose_star', joss='moon_dust dust_potato', ines='bent_ship_plate bag_silk fish_oil sewn_soil chain_link big_spring block_of_sea'),
    seventh_expedition=dict(greta='line_scale battle_sulfur', olga='waitwheat trench_eel', sandy='swatch_wool drumskin line_rivet slate_ear broken_weapon dented_armor cannon_parts army_coat crane_chain signal_flare'),
    false_heaven=dict(clement='bell_metal_scrap hanging_stone raw_sky_gold', tuck='waitfruit harp_ray', comfort='stillwool stone_feather gold_thread unfinished_coat damask_napkin silver_spoon halo_wire street_bell'),
    empty_throne=dict(marta='gilt_seam rough_ruby', bess='dock_leaf evening_poppy tape_eel sealing_perch', nora='mc:feather livery_cloth candle_wax chalk_cord coach_handle old_costume loose_string rose_window silver_tray lamp_wick'),
)
SMITH = dict(museum='otto', workshop='huff', buried_sun='ruth', last_migration='lina', sleeping_kingdom='barnaby', bone_orchard='quin', borrowed_moon='corr', seventh_expedition='greta', false_heaven='clement', empty_throne='marta')
R = 'regions_unexplored:'
MORE = dict(  # ordinary things beside the rest: what one needs early and only finds with luck, and plants for the garden
    firstmark=dict(joan='mc:string*2 mc:leather*2', hettie=f'{R}maple_sapling*1 {R}silver_birch_sapling*1 {R}purple_lupine*4'),
    museum=dict(winnie=f'{R}blue_magnolia_sapling*1 {R}white_snowbelle*4'), workshop=dict(bert=f'{R}pine_sapling*1 {R}larch_sapling*1 {R}day_lily*2'),
    buried_sun=dict(marn=f'{R}golden_larch_sapling*1 {R}yellow_snowbelle*4'), last_migration=dict(dob=f'{R}joshua_sapling*1 {R}orange_coneflower*4'),
    sleeping_kingdom=dict(augusta=f'{R}lavender_wisteria_sapling*1 {R}hyssop*2'), bone_orchard=dict(barney=f'{R}orange_maple_sapling*1 {R}red_maple_sapling*1 {R}tsubaki*4'),
    borrowed_moon=dict(joss=f'{R}white_magnolia_sapling*1 {R}light_blue_snowbelle*4'), seventh_expedition=dict(olga=f'{R}willow_sapling*1 {R}fireweed*4'),
    false_heaven=dict(tuck=f'{R}pink_magnolia_sapling*1 {R}pink_lupine*4'), empty_throne=dict(bess=f'{R}blackwood_sapling*1 {R}blue_lupine*4'))
BASICS = ('mc:raw_iron', 'mc:raw_copper', 'mc:coal')  # every smith after world 1 has these too, still at the price of world 1
AWAY = dict(  # things from another world that somebody in town sells as well, at the price of the world they come from
    firstmark=dict(joan='mc:sugar_cane'), buried_sun=dict(ruth='workshop:tack_scrap'), last_migration=dict(dob='mc:sugar_cane', lina='workshop:tack_scrap'), sleeping_kingdom=dict(barnaby='mc:sugar_cane workshop:tack_scrap'),
    bone_orchard=dict(teasel='mc:sugar_cane'), borrowed_moon=dict(corr='mc:sugar_cane last_migration:dirty_wool'), seventh_expedition=dict(olga='mc:sugar_cane'), false_heaven=dict(tuck='mc:sugar_cane', clement='bone_orchard:raw_giantiron'),
    empty_throne=dict(bess='mc:sugar_cane', marta='workshop:tack_scrap last_migration:dirty_wool bone_orchard:raw_giantiron'))

# --- food: the cook of every town after the first sells hot meals, in every world others, and the seeds of what grows wild there. One chest in four has some of it on top. ---
# What grows wild is the block in the scatter of content/<world>.py. It comes back by farming/Forage.java, also on land from before 0.4.5.
MEAL = .75  # worth of a meal in units: what two or three ordinary enemies bring, as only CARRY percent of them have coins
SEEDS = 4  # seeds at once, in every world at the price of world 1, so nobody carries them around to sell
CROP = dict(  # wild block, seed, what one eats or cooks with
    onion=('fd:wild_onions', 'fd:onion', 'fd:onion'), carrot=('fd:wild_carrots', 'mc:carrot', 'mc:carrot'), potato=('fd:wild_potatoes', 'mc:potato', 'mc:potato'), beetroot=('fd:wild_beetroots', 'mc:beetroot_seeds', 'mc:beetroot'),
    cabbage=('fd:wild_cabbages', 'fd:cabbage_seeds', 'fd:cabbage'), tomato=('fd:wild_tomatoes', 'fd:tomato_seeds', 'fd:tomato'), berries=('mc:sweet_berry_bush', 'mc:sweet_berries', 'mc:sweet_berries'),
    mushroom=('mc:brown_mushroom', 'mc:brown_mushroom', 'mc:brown_mushroom'), pumpkin=('mc:pumpkin', 'mc:pumpkin_seeds', 'fd:pumpkin_slice'), melon=('mc:melon', 'mc:melon_seeds', 'mc:melon_slice'))
def food(cook, meals, own, grows, more=''):
    """own: the cooked meat and the dish of this world, content/meats.py. more: sold as a seed as well, but does not grow wild there."""
    c = [CROP[g] for g in grows.split()]; f = lambda l: [plan.full(i) for i in l]
    meat, dish = own.split()
    return dict(cook=cook, meals=f([dish, *(i if ':' in i else f'fd:{i}' for i in meals.split())]), wild=f(x[0] for x in c), seeds=f([*(x[1] for x in c), *more.split()]), goods=f([meat, *(x[2] for x in c), *more.split()]))
FOOD = dict(
    museum=food('winnie', 'onion_soup vegetable_soup mc:rabbit_stew egg_sandwich', 'museum:roast_dodo museum:pear_glazed_dodo', 'onion carrot beetroot'),
    workshop=food('spare', 'bacon_and_eggs stuffed_potato bacon_sandwich', 'workshop:warm_bun workshop:stuffed_bun', 'potato tomato berries'),
    buried_sun=food('marn', 'mushroom_rice chicken_soup fried_rice', 'buried_sun:smoked_soot_hen buried_sun:ember_skewer', 'mushroom beetroot onion', 'fd:rice'),
    last_migration=food('dob', 'mutton_wrap roasted_mutton_chops beef_stew pasta_with_mutton_chop', 'last_migration:hurrybeast_steak last_migration:road_wrap', 'carrot cabbage onion', 'fd:rice'),
    sleeping_kingdom=food('mabel', 'noodle_soup baked_cod_stew mc:beetroot_soup glow_berry_custard', 'sleeping_kingdom:roast_eider sleeping_kingdom:lavender_eider', 'carrot beetroot berries'),
    bone_orchard=food('teasel', 'bone_broth pumpkin_soup stuffed_pumpkin honey_glazed_ham', 'bone_orchard:baked_snail bone_orchard:snail_stew', 'pumpkin cabbage onion'),
    borrowed_moon=food('joss', 'steak_and_potatoes hamburger shepherds_pie', 'borrowed_moon:grilled_ray borrowed_moon:ray_and_potatoes', 'potato carrot melon'),
    seventh_expedition=food('olga', 'barbecue_stick cabbage_rolls dumplings fish_stew', 'seventh_expedition:grilled_patchwork_chop seventh_expedition:camp_skillet', 'potato cabbage beetroot'),
    false_heaven=food('tuck', 'pasta_with_meatballs ratatouille vegetable_noodles fruit_salad', 'false_heaven:roast_still_lamb false_heaven:sky_berry_lamb', 'tomato cabbage melon', 'fd:rice'),
    empty_throne=food('bess', 'roast_chicken grilled_salmon squid_ink_pasta salmon_roll', 'empty_throne:roast_goose empty_throne:royal_roast', 'onion potato pumpkin'))

# --- the gacha: one person in every world, the same red and white tent with the same big machine full of capsules ---
LUCKY = dict(
    firstmark=('Lucky Lou', 'The town square, beside the inn', 'Marks in, lever down, capsule out! Gold light means a really big prize.'),
    museum=('Lucky Lena', 'The Museum Hall, across from the tea cart', 'My brother Lou sent you? Then you know how it works. Marks in, lever down!'),
    workshop=('Lucky Leo', 'The kitchen of the Workshop House', "I filled the capsules myself, and then I forgot what's in them!"),
    buried_sun=('Lucky Lara', 'The market in the city', 'Warm hands bring luck! Hold them over the furnace first.'),
    last_migration=('Lucky Len', 'The town square, at the top of the big stairs', "Careful, the town's moving. If your capsule rolls away, run!"),
    sleeping_kingdom=('Lucky Lily', 'Lull\'s village square', 'I dreamed about you! You pulled the lever and danced.'),
    bone_orchard=('Lucky Lars', 'The middle of Rib Village, beside the forge', 'Nothing bony in these capsules. Well. Almost nothing.'),
    borrowed_moon=('Lucky Luna', 'The square in Yellow Town', 'Capsules fly away up here, so catch yours quick!'),
    seventh_expedition=('Lucky Lex', 'The White Flag Camp, next to the kitchen', 'No shooting here! All six armies want a turn at my machine.'),
    false_heaven=('Lucky Lola', 'The town square', 'No gold light yet? Pull again, dear. It always comes.'),
    empty_throne=('Lucky Louis', 'The Palace Gate, beside the kitchen', "I'm the oldest of eleven siblings. We each have a machine!"),
)
RARITY = [('Common', 60), ('Uncommon', 27), ('Rare', 10), ('Legendary', 3)]
LIGHT = dict(Common='white', Uncommon='green', Rare='blue', Epic='purple', Legendary='gold')  # the light of the capsule, before it opens
SURE = dict(Rare=10, Legendary=40)  # at the latest in this many pulls on one banner. The count goes on in the next world
PICKED = 50  # percent of all legendary prizes that are the one a player has picked. If not, the next one is
WEAPON = [('Common', 92), ('Rare', 5), ('Epic', 2), ('Legendary', 1)]  # the Weapon Banner has its own chances, found with tools/gacha_sim.py
WEAPON_SURE = dict(Rare=15, Epic=40)
SPECIAL = dict(Rare=30, Epic=50, Legendary=80)  # worth of a special weapon in units
BOOKS = dict(small=5, basic=10, special=18, top=60)  # worth in units: twelve bottles of experience, a basic book, a special book of this world at its first level, the same at its highest level
# the four banners and what one pull costs in units. One price for all, so nobody has to think about it. What they hold: prizes()
BANNERS = [('Material Banner', 2), ('Book Banner', 2), ('Gear Banner', 2), ('Weapon Banner', 2)]
TEN = 10  # one can pull once or ten times


def layer(w): return plan.WORLDS[w]['layer']
def copper(units, w):
    """Round amounts, so that prices are easy to read."""
    b = units * UNIT[layer(w)]; step = 1 if b < 20 else 5 if b < 100 else 10 if b < 250 else 20 if b < 1000 else 50 if b < 5000 else 100
    return max(1, round(b / step) * step)
def text(b):
    """1240 -> '12 silver 40 copper'"""
    return ' '.join(f'{n} {k}' for n, k in ((b // 10000, 'gold'), (b // 100 % 100, 'silver'), (b % 100, 'copper')) if n)
def quest(w, q):
    """Coins for a quest."""
    main = [x for x in plan.WORLDS[w]['quests'] if x['kind'] == 'main']
    return copper(MAIN[min(main.index(q), 11)] if q['kind'] == 'main' else SIDE, w)
def income(w):
    """[(what, copper)] a player gets who does everything in a world once."""
    W = plan.WORLDS[w]; dung = sum(p['kind'] == 'dungeon' for p in W['places']); mini = sum(bool(p['boss']) and p['kind'] != 'boss' for p in W['places'])
    return [('quests', sum(quest(w, q) for q in W['quests'])), ('chests', copper(CHEST * CHESTS * dung, w)), ('minibosses', copper(MINI, w) * mini), ('boss', copper(BOSS, w)), ('searching and enemies', copper(ENEMY * CARRY / 100 * ON_THE_WAY + (FOUND * FINDS if any(x['kind'] == 'scavenge' for x in W['raws']) else 0), w))]


def home(i):
    """(world, kind) of a raw thing."""
    return next((w, x['kind']) for w, W in plan.WORLDS.items() for x in W['raws'] if x['id'] == i)


def shop(w):
    """[(person, [(thing, how many, price in copper, what the shop pays for the same in copper)])]"""
    W = plan.WORLDS[w]; plan.cur = W; raws = {x['id']: x for x in W['raws']}; out = []
    cheap = {i: copper(WORTH['common'] * int(n), v) / int(n) for v, m in MORE.items() for l in m.values() for i, n in (x.split('*') for x in l.split())}  # nobody pays more than one can buy it for somewhere else
    for who, things in SHOPS[w].items():
        rows = []
        for i in map(plan.full, things.split()): k = raws[i]['kind']; p = copper(WORTH[k] * PORTION[k], w); rows.append((i, PORTION[k], p, max(1, int(min(p, cheap.get(i.replace('minecraft:', 'mc:'), p) * PORTION[k]) * SELL))))
        for i, n in (x.split('*') for x in MORE.get(w, {}).get(who, '').split()): p = copper(WORTH['plant' if i.endswith('sapling') else 'common'] * int(n), w); rows.append((plan.full(i), int(n), p, max(1, int(p * SELL))))
        for i in map(plan.full, AWAY.get(w, {}).get(who, '').split()): v, k = home(i); p = copper(WORTH[k] * PORTION[k], v); rows.append((i, PORTION[k], p, max(1, int(p * SELL))))
        if FOOD.get(w, {}).get('cook') == who:
            p = copper(MEAL, w); q = copper(WORTH['common'] * SEEDS, 'firstmark'); rows += [(i, 1, p, max(1, int(p * SELL))) for i in FOOD[w]['meals']] + [(i, SEEDS, q, max(1, int(q * SELL))) for i in FOOD[w]['seeds']]
        if SMITH.get(w) == who: p = copper(WORTH['ore'] * PORTION['ore'], 'firstmark'); rows += [(plan.full(i), PORTION['ore'], p, int(p * SELL)) for i in BASICS]
        out.append((who, rows))
    return out


def value(run, i, w):
    """What a thing is worth in copper, counted from all raw things in it at shop prices."""
    total = 0
    for j, n in run.tree(i)[2].items():
        k = run.kind.get(j, 'common'); total += n * {**WORTH, 'miniboss': 8, 'boss': 12}.get(k, .4) * UNIT[layer(run.home[j]) if run.home.get(j) in plan.WORLDS else 1]
    return total


def stack(run, export, w):
    """How many bars of the world's metal are a stack in a capsule. Metal that is harder to make comes in smaller stacks."""
    return min(16, max(4, round(14 * UNIT[layer(w)] / value(run, f'{w}:{list(export[w])[0]}', w))))


def prizes(run, export, w, name):
    """What the four banners of a world hold, from common to legendary."""
    W = plan.WORLDS[w]; metal = name(f'{w}:{list(export[w])[0]}'); n = stack(run, export, w); loot = [x['name'] for x in W['raws'] if x['kind'] == 'loot']; s = W['gearset']['name']; first = next(x for x in W['raws'] if x['kind'] == 'ore')
    special = [x['name'] for x in enchants.of(w)]; both = lambda l, word: ', '.join(l[:-1]) + f' {word} ' + l[-1] if len(l) > 1 else l[0]
    return [[f'A local resource, like {PRIZE["ore"]} {first["name"]}', f'Three items from dungeon chests: {both(loot, "or")}', f'{n} {metal}', f'A big crate: {3 * n} {metal} and two each of {both(loot, "and")}'],
            ['12 Bottles of Experience', 'A book with a basic enchantment like Sharpness or Protection', f'A special book from this world at its first level: {both(special, "or")}', 'One of these special books at max level'],
            ['Materials for your next level', 'A finished tool upgrade' + (' or farming tool' if W['n'] < 4 else '') + ', plus some materials', f'A level 2, 3 or 4 {s} upgrade for your weapon or armor', f'The {s} weapon for your class or a full set of {s} armor'],
            ['Materials for your next weapon level, or a book', *(f'{a} special weapon for your class, from this world or an earlier one' for a in ('A rare', 'An epic', 'A legendary'))]]


def banners(run, export, w, name=str):
    """[(name, price, [(rarity, percent, what, worth in copper)])] of one world, with the average worth of a pull."""
    W = plan.WORLDS[w]; U = UNIT[layer(w)]; mean = lambda l: sum(l) / len(l); raw = lambda *ks: [x for x in W['raws'] if x['kind'] in ks]; metal = f'{w}:{list(export[w])[0]}'
    loot = raw('loot'); gather = [WORTH[x['kind']] * PRIZE[x['kind']] * U for x in raw('ore', 'crop', 'plant', 'drop', 'fish', 'common')]; bar = value(run, metal, w); bars = stack(run, export, w)
    kits = [value(run, u['id'], w) for u in W['upgrades'] if u['track'] == 'tools' and u['step'] < 3]; ups = [value(run, u['id'], w) for u in W['upgrades'] if u['track'] != 'tools' and u['step'] < 5]
    weapon, armor = value(run, f'{w}:set_weapon', w), sum(value(run, f'{w}:{p}', w) for p in ('set_helmet', 'set_chest', 'set_legs', 'set_boots'))
    worth = [[mean(gather), 3 * WORTH['loot'] * U, bars * bar, 3 * bars * bar + 2 * len(loot) * WORTH['loot'] * U], [BOOKS[k] * U for k in ('small', 'basic', 'special', 'top')], [mean(gather), mean(kits) + mean(gather), mean(ups), mean([weapon, armor, 3 * bars * bar + 2 * len(loot) * WORTH['loot'] * U])], [mean([mean(gather), mean([BOOKS['small'], BOOKS['basic']]) * U]), *(SPECIAL[r] * U for r, _ in WEAPON[1:])]]
    out = []
    for (box, price), what, v in zip(BANNERS, prizes(run, export, w, name), worth):
        rows, sure = (WEAPON, WEAPON_SURE) if box == 'Weapon Banner' else (RARITY, SURE)
        out.append(dict(name=box, price=copper(price, w), rows=[(r, p, t, round(x)) for (r, p), t, x in zip(rows, what, v)], sure=[sure.get(r, 0) for r, _ in rows], average=round(sum(p / 100 * x for (_, p), x in zip(rows, v)) / (price * U), 2)))
    return out


def chances():
    """How often each rarity really comes, with SURE. A legendary sets both counts back, so one round from legendary to legendary is enough."""
    n = [0.] * 4; at = {0: 1.}; p = [x / 100 for _, x in RARITY]
    for pull in range(1, SURE['Legendary'] + 1):
        new = {}
        for since, q in at.items():
            if pull == SURE['Legendary']: got = [0, 0, 0, 1]
            elif since + 1 >= SURE['Rare']: got = [0, 0, 1 - p[3], p[3]]
            else: got = p
            for r, x in enumerate(got):
                n[r] += q * x
                if r < 3: k = 0 if r == 2 else since + 1; new[k] = new.get(k, 0) + q * x
        at = new
    return [x / sum(n) for x in n]


def resale():
    """{thing: the most any shop pays for one of it, in copper}"""
    out = {}
    for w in plan.WORLDS:
        for _, rows in shop(w):
            for i, n, _, back in rows: out[i] = max(out.get(i, 0), back / n)
    return out


def sale(run, export, w):
    """What selling everything out of one capsule brings on average, in copper, on each banner. For gear and weapons the best that can still be missing. The Weapon Banner counts with nothing left to win, half of it are books no shop buys."""
    W = plan.WORLDS[w]; pays = resale(); c = chances(); mean = lambda l: sum(l) / len(l); kinds = {x['id']: x['kind'] for x in W['raws']}
    portion = lambda ids: mean([PRIZE[kinds[i]] * pays.get(i, 0) for i in ids]); loot = [i for i, k in kinds.items() if k == 'loot']; metal = f'{w}:{list(export[w])[0]}'; bars = stack(run, export, w) * pays.get(metal, 0)
    gather = portion([i for i, k in kinds.items() if k in PRIZE and k not in ('loot', 'scavenge')]); chest = 3 * mean([pays.get(i, 0) for i in loot]); crate = 3 * bars + 2 * sum(pays.get(i, 0) for i in loot)
    need = [portion(l) for u in W['upgrades'] for l in [[i for i in run.tree(u['id'], w)[2] if kinds.get(i) in PRIZE]] if l]
    material = c[0] * gather + c[1] * chest + c[2] * bars + c[3] * crate
    return [material, 0, max(material, (c[0] + c[1]) * max(need)), max(need) / 2]


def check(run, export, rare):
    """Nothing one needs may cost coins, everything on sale can also be found, and prices and prizes stay in proportion."""
    bad = []; names = [n for n, *_ in LUCKY.values()]
    if any(sum(p for _, p in rows) != 100 for rows in (RARITY, WEAPON)): bad.append('coins: the chances are not 100% together')
    for w, W in plan.WORLDS.items():
        e = lambda s: bad.append(f'{w}: {s}'); plan.cur = W; sold = [plan.full(i) for t in SHOPS[w].values() for i in t.split()]; want = {x['id'] for x in W['raws'] if x['kind'] not in NOT_SOLD}
        for i in set(sold) ^ want: e(f'shop: {i} has to be sold by one person' if i in want else f'shop: {i} must not be sold or does not come from here')
        for i in set(sold): sold.count(i) > 1 and e(f'shop: {i} is sold twice')
        for who in [*SHOPS[w], SMITH.get(w)]:
            if who and who not in {p['id'] for p in W['people']}: e(f'shop: nobody is called {who}')
        if len({x['class'] for x in rare.of(w)}) < 6: e('the Weapon Banner has no special weapon of this world for some class')
        if len(LUCKY[w][2].split()) > 24: e(f'{LUCKY[w][0]} talks too long')
        # what all gathering of this world would cost, against what one earns
        need = {}
        for t in [u['id'] for u in W['upgrades']] + [f'{w}:{p}' for p in ('set_weapon', 'set_helmet', 'set_chest', 'set_legs', 'set_boots')] + [x['id'] for x in W['items'] if x['type'] in ('summon', 'key', 'gear')]:
            for i, n in run.tree(t)[2].items(): need[i] = need.get(i, 0) + n if t in run.by else need.get(i, 0)
        kinds = {x['id']: x['kind'] for x in W['raws']}; cost = sum(n * WORTH[kinds[i]] * UNIT[layer(w)] for i, n in need.items() if kinds.get(i) in WORTH); have = sum(b for _, b in income(w)); share = have / cost
        W['coins'] = dict(cost=round(cost), have=have, share=round(share, 2))
        if not .35 <= share <= .65: e(f'coins pay for {share:.0%} of all gathering, 35 to 65% are asked for')
        # nobody skips a dungeon by buying
        top = set().union(*(run.tree(t)[2] for t in [u['id'] for u in W['upgrades']] + [x['id'] for x in W['items'] if x['type'] in ('summon', 'key')] + [l for p in W['portals'] for l in p['light']]))
        for p in W['places']:
            if p['kind'] == 'dungeon' and not any(x['kind'] == 'miniboss' and x['where'] == p['id'] and x['id'] in top for x in W['raws']): e(f'{p["name"]} could be skipped by buying, nothing one needs comes from its miniboss')
            if p['kind'] == 'dungeon' and not any(f'beat:{p["id"]}' in t['done'] for q in W['quests'] if q['kind'] == 'main' for t in q['tasks']): e(f'no main quest asks to beat {p["name"]}')
        for _, rows in shop(w):
            for i, n, price, back in rows:
                if back > .25 * price: e(f'shop: {i} sells for {back} and costs {price}, that is too much')
        for b, back in zip(banners(run, export, w), sale(run, export, w)):
            if back > b['price']: e(f'{b["name"]}: one pull costs {b["price"]}, and its capsule sells for {back:.1f}')
            if not 4 <= b['average'] <= 6.25: e(f'{b["name"]} gives back {b["average"]:.0%} of its price on average: {b["rows"]}')
            v = [r[3] for r in b['rows']]
            if any(b < a * .9 for a, b in zip(v, v[1:])): e(f'{b["name"]}: a rarer prize is worth less: {v}')
        for u in W['upgrades']:
            if (u['step'] < 3 if u['track'] == 'tools' else u['step'] < 5) and 'boss' in run.tree(u['id'], w)[0]: e(f'{u["id"]} is on the Gear Banner, but takes something of the final boss')
        for x in rare.of(w):  # nobody trades away something that cannot be found again
            for i, _ in x.get('wants', []):
                if run.kind.get(i) in (*NOT_SOLD, 'scavenge', 'loot'): e(f'{x["name"]}: nobody should give {i} away')
    meals = [i for f in FOOD.values() for i in f['meals']]
    if len(meals) != len(set(meals)): bad.append('food: two cooks sell the same meal, so it could be carried to where it is dear')
    if len({frozenset(f['wild']) for f in FOOD.values()}) < len(FOOD): bad.append('food: the same three crops grow in two worlds')
    for w in list(plan.WORLDS)[1:]:
        f = FOOD.get(w)
        if not f or f['cook'] not in SHOPS[w] or len(f['meals']) < 3 or len(f['seeds']) < 3: bad.append(f'{w}: food: a cook with a shop, three meals and three seeds are asked for')
    asks, pays = {}, resale()
    for w in plan.WORLDS:
        for who, rows in shop(w):
            if who not in {p['id'] for p in plan.WORLDS[w]['people']}: bad.append(f'{w}: shop: nobody is called {who}')
            for i, n, price, _ in rows: asks[i] = min(asks.get(i, price), price / n)
        if (w == 'firstmark' or plan.WORLDS[w]['n'] > 4) and not any(i == 'minecraft:sugar_cane' for _, rows in shop(w) for i, *_ in rows): bad.append(f'{w}: shop: nobody sells Sugar Cane')
        for who in AWAY.get(w, {}):
            if who not in SHOPS[w]: bad.append(f'{w}: shop: {who} has no shop')
    bad += [f'shop: {i} can be bought for {asks[i]} and sold for {pays[i]}' for i in asks if pays[i] > asks[i]]
    if len(set(names)) < 11 or set(names) & {p['name'] for W in plan.WORLDS.values() for p in W['people']}: bad.append('coins: a lucky name is taken')
    return bad
