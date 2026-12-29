"""enchants.py   enchanting through the eleven worlds, with NeoEnchant+ (mods/neoenchant.json), a few of our own, and the menu of the mod Enchanting Infuser. check.py reads it, page.py shows it.

Nothing is random. One puts an item into the slot, picks enchantments and levels from a list with a search field and pays with experience levels, no lapis.
All of them are in the list from the start, the BASIC ones and the SPECIAL ones of every world. Bookshelves around the table decide how high one can go, SHELVES, as in Minecraft.
Books lie in the places named below: an enchantment at its highest level that one puts on at an Anvil without paying levels. Nobody needs them."""
import json
from pathlib import Path
NEO = json.loads((Path(__file__).resolve().parent / 'mods/neoenchant.json').read_text())
# what an enchantment asks for: (level one needs, levels one pays). First level, the ones between, the highest one. An enchantment with a single level counts as highest.
# These are the three options of the table in Minecraft with 15 bookshelves: there the first asks for level 2 to 10, the second for 6 to 21, the third always for 30. Without luck we take the average
PRICE = ((6, 1), (13, 2), (30, 3))
def price(level, highest): return PRICE[2 if level == highest else 0 if level == 1 else 1]
# bookshelves one needs around the table for the first level, the ones between and the highest one. In Minecraft the third option asks for twice as many levels as there are bookshelves: 7 give level 14, 15 give level 30
SHELVES = (0, 7, 15)
TOWN = 5  # bookshelves around the table in the first town, the rest is up to the players. The tables of the other towns count the same
APART = [('Fortune', 'Silk Touch'), ('Small', 'Big')]  # the only pairs that do not go together, they do the opposite of each other

BLADE = ('sword', 'greatsword', 'daggers', 'spear', 'scythe', 'gauntlets')
HEAVY = ('hammer', 'flail')
SHOT = ('bow', 'crossbow', 'throwing', 'cannon')
MAGIC = ('staff', 'spellbook')
HELPER = ('catalyst', 'totem')
WEAPONS = (*BLADE, *HEAVY, *SHOT, *MAGIC, *HELPER)
GEAR = ('helmet', 'chestplate', 'leggings', 'boots', 'pickaxe', 'axe', 'shovel', 'hoe', 'rod', 'shield')

# name, on, levels, what it does. From the enchanting table, in every world.
BASIC = [
    ('Sharpness', BLADE, 5, '4% more damage for each level.'),
    ('Density', HEAVY, 5, '4% more damage for each level.'),
    ('Power', SHOT, 5, '4% more damage for each level.'),
    ('Spell Power', MAGIC, 5, '4% more damage for each level.', 'ours'),
    ('Strong Helpers', HELPER, 5, 'Your helpers do 4% more damage for each level.', 'ours'),
    ('Protection', ('helmet', 'chestplate', 'leggings', 'boots', 'shield'), 4, 'You take a little less damage.'),
    ('Feather Falling', ('boots',), 4, 'Falls hurt you less.'),
    ('Fire Aspect', (*BLADE, *HEAVY), 2, 'Enemies you hit burn.'),
    ('Flame', SHOT, 1, 'Your shots set enemies on fire.'),
    ('Looting', (*BLADE, *HEAVY, *SHOT, *MAGIC, *HELPER), 3, 'Enemies drop more. Works with every weapon.'),
    ('Efficiency', ('pickaxe', 'axe', 'shovel', 'hoe'), 5, 'You dig faster.'),
    ('Fortune', ('pickaxe', 'axe', 'shovel', 'hoe'), 3, 'Ores and crops give more.'),
    ('Silk Touch', ('pickaxe', 'axe', 'shovel', 'hoe'), 1, 'Get the block itself. Can\'t be used with Fortune.'),
    ('Lure', ('rod',), 3, 'Fish bite sooner.'),
    ('Luck of the Sea', ('rod',), 3, 'Catch better loot.'),
]

# world, id in NeoEnchant+ or '' for our own, our plain name, on, levels, what it does, place of the book
SPECIAL = [
    ('firstmark', 'armor/lifeplus', 'Extra Hearts', ('chestplate',), 5, 'One more heart for each level.', 'fort'),
    ('firstmark', 'sword/xp_boost', 'More Experience', (*WEAPONS, 'pickaxe'), 3, 'Enemies and ores give more experience for enchanting.', 'watchtower'),
    ('firstmark', 'axe/timber', 'Timber', ('axe',), 1, 'One cut brings down the whole tree.', 'cellar'),
    ('museum', 'sword/attack_speed', 'Fast Hits', (*BLADE, *HEAVY), 2, 'You swing 8% faster for each level.', 'stores'),
    ('museum', 'helmet/bright_vision', 'Night Eyes', ('helmet',), 1, 'You see in the dark.', 'lighthouse'),
    ('museum', 'chestplate/magnet', 'Magnet', ('chestplate',), 1, 'Things on the ground fly to you.', 'ferry'),
    ('museum', '', 'Quick Cast', MAGIC, 3, 'Your big spell is ready 10% sooner for each level.', 'gallery_88'),
    ('workshop', 'helmet/voidless', 'Void Catcher', ('helmet',), 1, 'When you fall off an island, you float back up once.', 'toy_dump'),
    ('workshop', 'leggings/leaping', 'High Jump', ('leggings',), 3, 'You jump higher.', 'shelf'),
    ('workshop', 'bow/rebound', 'Bouncing Shot', SHOT, 3, 'Your shots bounce off walls.', 'painting'),
    ('workshop', 'tools/auto_smelt', 'Auto Smelt', ('pickaxe',), 1, 'Ores are smelted as you mine them.', 'kiln'),
    ('buried_sun', 'boots/lava_walker', 'Lava Walker', ('boots',), 3, 'You can walk on burning slag for a moment.', 'mines'),
    ('buried_sun', 'bow/eternal_frost', 'Freezing Shot', (*SHOT, *MAGIC), 1, 'Your shots freeze the ground and slow enemies.', 'kings_stair'),
    ('buried_sun', '', 'Tough Helpers', HELPER, 3, 'Your helpers have a third more health for each level.', 'library'),
    ('last_migration', 'boots/agility', 'Fast Feet', ('boots',), 5, 'You run 4% faster for each level.', 'sheepfold'),
    ('last_migration', 'boots/step_assist', 'Big Steps', ('boots',), 3, 'You walk up blocks without jumping.', 'quarry'),
    ('last_migration', 'helmet/auto_feed', 'Never Hungry', ('helmet',), 1, 'Restores a bit of food every three minutes.', 'lost_property'),
    ('last_migration', 'bow/accuracy_shot', 'Straight Shot', SHOT, 1, 'Your shots fly straight and do not drop.', 'toll_house'),
    ('last_migration', '', 'Returning Knives', ('throwing',), 3, 'Thrown knives fly back and hit again for less damage.', 'heel_lake'),
    ('sleeping_kingdom', 'sword/life_steal', 'Life Steal', (*BLADE, *HEAVY, *HELPER), 3, 'Some hits heal you. Hits on bosses heal you only a little.', 'mill'),
    ('sleeping_kingdom', '', 'Bigger Burst', MAGIC, 3, 'Your big spell reaches half a block farther for each level.', 'belfry'),
    ('sleeping_kingdom', 'leggings/dwarfed', 'Small', ('leggings',), 4, 'You get smaller. Harder to hit, but your arms are shorter.', 'shut_gate'),
    ('sleeping_kingdom', 'armor/venom_protection', 'Clean Blood', ('chestplate', 'shield'), 1, 'Poison and other harmful effects wear off quickly.', 'maze'),
    ('bone_orchard', 'sword/poison_aspect', 'Poison', (*BLADE, *HEAVY, *HELPER), 3, 'Enemies you hit are poisoned for a few seconds.', 'boar_farm'),
    ('bone_orchard', 'sword/critical', 'Sharp Eye', BLADE, 4, 'Now and then a hit goes through armor.', 'skull'),
    ('bone_orchard', 'mace/teluric_wave', 'Shock Wave', HEAVY, 1, 'Crouch and slam to send a wave through the ground.', 'compost_pit'),
    ('bone_orchard', 'armor/fury', 'Fury', ('helmet',), 3, 'You hit harder, but you also take more damage.', 'giants_coat'),
    ('borrowed_moon', 'mace/wind_propulsion', 'Rocket Slam', HEAVY, 3, 'Slam the ground and it throws you into the air.', 'farm'),
    ('borrowed_moon', 'bow/breezing_arrow', 'Wind Shot', (*SHOT, *MAGIC), 2, 'Your shots blow enemies away.', 'harbour'),
    ('borrowed_moon', 'leggings/fast_swim', 'Fast Swim', ('leggings',), 1, 'You swim like a dolphin.', 'standing_sea'),
    ('borrowed_moon', 'chestplate/builder_arm', 'Long Arms', ('chestplate',), 3, 'You build and dig from farther away.', 'tunnels'),
    ('seventh_expedition', 'bow/explosive_arrow', 'Exploding Shot', (*SHOT, *MAGIC), 4, 'Shots explode without breaking blocks.', 'training_fort'),
    ('seventh_expedition', 'sword/reach', 'Long Reach', BLADE, 3, 'Your weapon reaches half a block farther for each level.', 'crane_yard'),
    ('seventh_expedition', 'bow/echo_shot', 'Boom Shot', SHOT, 2, 'Your shot lands with a loud boom that hurts everyone nearby.', 'rope_fort'),
    ('seventh_expedition', 'sword/death_touch', 'Blinding Hit', (*BLADE, *HEAVY), 1, 'Every second hit blinds the enemy for a moment.', 'no_mans_land'),
    ('false_heaven', 'bow/storm_arrow', 'Lightning Shot', (*SHOT, *MAGIC), 1, 'Outdoors, your hits sometimes call down lightning where you strike.', 'bell_tower'),
    ('false_heaven', 'mace/striker', 'Lightning Slam', HEAVY, 2, 'Your slam calls lightning. It cannot hurt you.', 'vault'),
    ('false_heaven', 'trident/gungnir_breath', 'Frost Spear', ('spear',), 3, 'Your spear freezes water and slows enemies.', 'banquet'),
    ('false_heaven', '', 'One More Helper', HELPER, 1, 'You can have one more helper at the same time.', 'sewing_house'),
    ('empty_throne', 'sword/tears_of_asflors', 'Experience Strike', (*BLADE, *HEAVY), 3, 'Your hits use up experience and do more damage.', 'court_roads'),
    ('empty_throne', 'leggings/oversize', 'Big', ('leggings',), 4, 'You get bigger, reach farther and are easier to hit.', 'court_sky'),
    ('empty_throne', '', 'Second Spell', MAGIC, 2, 'Sometimes you cast your big spell twice.', 'court_night'),
]

# What is left out of NeoEnchant+, and why.
CUT = {
    'sword/last_hope': 'infinite damage, would end every boss fight', 'sword/dimensional_hit': 'more damage "in other dimensions", that would be always', 'sword/runic_despair': 'only for a world we do not have',
    'sword/fear': 'only against creepers', 'sword/pull': 'gives eggs of enemies', 'pickaxe/bedrock_breaker': 'breaks bedrock', 'pickaxe/spawner_touch': 'takes monster spawners along',
    'pickaxe/vein_miner': 'is a tool upgrade in world 2', 'tools/miningplus': 'our tool upgrades already do that', 'midas_touch': 'turns blocks into gold', 'hoe/harvest': 'the farming mod does that', 'hoe/scyther': 'the farming mod does that', 'hoe/seiors_oblivion': 'changes the ground under you',
    'elytra/armored': 'we have the glider', 'elytra/kinetic_protection': 'we have the glider', 'mounted/cavalier_egis': 'for horse armor', 'mounted/ethereal_leap': 'for horse armor', 'mounted/steel_fang': 'for wolf armor', 'mounted/velocity': 'for horse armor',
    'durability/curse_of_breaking': 'a curse, our gear does not break', 'durability/curse_of_enchant': 'a curse'}


# Minecraft's own enchantments that are not in BASIC. Only from books at an Anvil, our Enchanting Table does not offer them.
# which of the game's item groups our weapons and armor join. Not head_armor and its like: with those the Smithing Table would put trims on armor that cannot show them.
ARMOR = ('helmet', 'chestplate', 'leggings', 'boots')
GROUPS = {
    'swords': ('sword', 'greatsword', 'daggers'), 'enchantable/sword': BLADE, 'enchantable/sharp_weapon': BLADE, 'enchantable/weapon': (*HEAVY, *MAGIC), 'enchantable/mace': HEAVY, 'enchantable/trident': ('spear',),
    'enchantable/bow': SHOT, 'enchantable/crossbow': ('crossbow',), 'enchantable/head_armor': ('helmet',), 'enchantable/chest_armor': ('chestplate',), 'enchantable/leg_armor': ('leggings',), 'enchantable/foot_armor': ('boots',),
    'enchantable/equippable': ARMOR, 'enchantable/vanishing': (*WEAPONS, *ARMOR, 'shield')}
# on, where the effect comes from. "game": the game's own code reaches our gear. "Hits": enchanting/Hits.java does it with our numbers, because the game's code only runs in its own attacks and shots.
# Not in here, so refused: Unbreaking and Mending (nothing of ours wears out), Infinity (our bows need no arrows), Loyalty and Riptide (our spear is not thrown).
MINECRAFT = {
    'smite': ((*BLADE, *HEAVY, *MAGIC), 'Hits: 10% more damage per level to UNDEAD'), 'bane_of_arthropods': ((*BLADE, *HEAVY, *MAGIC), 'Hits: 10% more damage per level to BUGS, slows them'), 'impaling': (('spear',), 'Hits: 10% more damage per level to SEA'),
    'knockback': (BLADE, 'Hits: a push per level'), 'sweeping_edge': (BLADE, 'Hits: 10% more damage per level to everyone but the first one hit'), 'channeling': (('spear',), 'Hits: lightning for half a hit in a thunderstorm'),
    'breach': (HEAVY, 'game: the armor of its own mobs. Hits: the hard front of ours'), 'wind_burst': (HEAVY, 'Hits: a hit while falling throws you up'), 'punch': (SHOT, 'Hits: a push per level'),
    'piercing': (('crossbow',), 'Hits: goes through one more per level'), 'multishot': (('crossbow',), 'Hits: two more bolts, each target takes one of the three'), 'quick_charge': (('crossbow',), 'Hits: drawn 20% sooner per level'),
    'blast_protection': (ARMOR, 'game, Hits: 2% per level and piece'), 'fire_protection': (ARMOR, 'game, Hits: 2% per level and piece'), 'projectile_protection': (ARMOR, 'game, Hits: 2% per level and piece, twice our Protection as in Minecraft'),
    'thorns': (ARMOR, 'game: its own mobs. Hits: half a hit of your weapon back at ours'), 'respiration': (('helmet',), 'game'), 'aqua_affinity': (('helmet',), 'game'), 'swift_sneak': (('leggings',), 'game'),
    'depth_strider': (('boots',), 'game'), 'frost_walker': (('boots',), 'game'), 'soul_speed': (('boots',), 'game'), 'binding_curse': (ARMOR, 'game'), 'vanishing_curse': ((*WEAPONS, *ARMOR, 'shield'), 'game')}
# our mobs that Smite, Bane of Arthropods and Impaling mean: skeletons and ghosts, insects, what lives in the sea
UNDEAD = ('bone_orchard:wrong_bone', 'bone_orchard:snapjaw', 'bone_orchard:skullet', 'bone_orchard:skull_choir', 'bone_orchard:ribwalker', 'bone_orchard:anniversary', 'bone_orchard:bone_copy', 'buried_sun:king_upstairs', 'night_shift:dust_cover', 'sleeping_kingdom:host', 'sleeping_kingdom:long_queue', 'sleeping_kingdom:crowd_apart')
BUGS = ('bone_orchard:marrow_grub', 'bone_orchard:mite', 'bone_orchard:skull_bees', 'bone_orchard:toothache', 'bone_orchard:sexton', 'borrowed_moon:staple_beetle', 'buried_sun:snuffer', 'museum:label_moth', 'sleeping_kingdom:linen_moth', 'workshop:kiln_mite')
SEA = ('borrowed_moon:slosh', 'borrowed_moon:lamplighter', 'borrowed_moon:fathom', 'false_heaven:fountain_carp', 'sleeping_kingdom:commodores_pike')


def on_text(on):
    """'sword, greatsword, ...' in few words."""
    if set(WEAPONS) <= set(on): return 'Every weapon' + (' and the pickaxe' if 'pickaxe' in on else '')
    parts, left = [], list(on)
    for group, text in ((BLADE, 'sword, daggers, spear and other blades'), (HEAVY, 'hammer and flail'), (SHOT, 'bow, crossbow, throwing knives and cannon'), (MAGIC, 'staff and spellbook'), (HELPER, 'catalyst and totem')):
        if set(group) <= set(left): parts.append(text); left = [x for x in left if x not in group]
    if len(left) == 4 and set(left) == {'pickaxe', 'axe', 'shovel', 'hoe'}: parts.append('all tools'); left = []
    if {'helmet', 'chestplate', 'leggings', 'boots'} <= set(left): parts.append('all armor'); left = [x for x in left if x == 'shield']
    text = ', '.join(parts + [{'rod': 'fishing rod', 'throwing': 'throwing knives'}.get(x, x) for x in left]); return text[0].upper() + text[1:]


def of(world): return [dict(id=i, name=n, on=on_text(on), kinds=on, levels=l, gives=g, place=p, ours=not i, was=NEO[i][0] if i else '') for w, i, n, on, l, g, p in SPECIAL if w == world]


def check(places):
    """places: {world: {place id: kind}}. Returns what is wrong."""
    bad = []; used = [i for _, i, *_ in SPECIAL if i]; names = [s[2] for s in SPECIAL] + [b[0] for b in BASIC]
    for i in set(used) | set(CUT):
        if i not in NEO: bad.append(f'{i} is not in NeoEnchant+')
    for i in NEO:
        if (i in used) + (i in CUT) != 1: bad.append(f'{i} ({NEO[i][0]}) has to be used once or be left out with a reason')
    bad += [f'two enchantments are called {n}' for n in set(names) if names.count(n) > 1]
    for w, i, n, on, levels, gives, place in SPECIAL:
        if places[w].get(place) in (None, 'town', 'boss'): bad.append(f'{w}: {n} lies in {place}, that is no place to find books')
        if i and levels > NEO[i][1]: bad.append(f'{n} goes to level {levels}, in the mod only to {NEO[i][1]}')
        if set(on) - set(WEAPONS) - set(GEAR): bad.append(f'{n}: what is {set(on) - set(WEAPONS) - set(GEAR)}')
        if len(gives.split()) > 16: bad.append(f'{n}: say it in 16 words')
    bad += [f'{a} and {b} are kept apart, but one of them is gone' for a, b in APART if a not in names or b not in names]
    for w in places:
        n = len(of(w)); spots = [e['place'] for e in of(w)]
        if not 3 <= n <= 5: bad.append(f'{w}: {n} enchantments, 3 to 5 are asked for')
        if len(set(spots)) < n: bad.append(f'{w}: two books in one place')
    if not any('shield' in x[1] for x in BASIC): bad.append('a shield takes no enchantment at all')
    for k in WEAPONS:
        n = [s[2] for s in SPECIAL if k in s[3] and s[1] != 'sword/xp_boost']
        if len(n) < 4: bad.append(f'{k} has only {len(n)} special enchantments: {n}')
        if not any(k in b[1] and 'damage' in b[3] for b in BASIC): bad.append(f'{k} has no enchantment for damage')
    return bad
