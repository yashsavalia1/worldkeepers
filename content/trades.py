"""Three Trades and the fishing. What it does: src/main/java/dev/worldkeepers/trades."""
import math
import bridge, model, paint, wk
from wk import *
W = world('trades', 'Three Trades', act=0)


# --- pictures: 0-5 tones of the first colour, a-f of the second, A-F of the third --------------------------------------
def art(kind, mark=''):
    """A fish from the side, looking left. kind: how it is built. mark: what is drawn on it with the third colour."""
    w, h = 15, 13; g = [['.'] * w for _ in range(h)]
    long, tall = dict(slim=(11, 4), fish=(10, 6), round=(9, 9), flat=(11, 7), stout=(10, 8), ray=(11, 11), eel=(14, 3), crab=(9, 6), two=(10, 6))[kind]
    mid = 6
    def put(x, y, c):
        if 0 <= x < w and 0 <= y < h: g[y][x] = c
    if kind == 'eel':
        for x in range(w):
            y = 6 + 3.2 * math.sin(x / 2.1); t = 1.6 if x < 11 else 1.1 if x < 13 else .6
            for d in (-1, 0, 1):
                if abs(d) <= t: put(x, round(y + d), '542'[d + 1] if d < 1 else 'c')
            if mark == 'stripes' and x % 3 == 1: put(x, round(y), 'E')
            if mark == 'dots' and x % 4 == 2: put(x, round(y), 'F')
        y = round(6 + 3.2 * math.sin(0)); put(0, y, '5'); put(1, y - 1, 'F' if mark == 'lamp' else '0')
        if mark == 'lamp': put(14, round(6 + 3.2 * math.sin(14 / 2.1)), 'F'); put(13, round(6 + 3.2 * math.sin(13 / 2.1)) - 1, 'F')
        return [''.join(r) for r in g]
    if kind == 'ray':
        for y in range(h):
            for x in range(w):
                d = abs(x - 6) / 6.2 + abs(y - 5) / 5.4
                if d <= 1: put(x, y, '5' if d > .86 and y < 5 else '4' if y < 4 else '3' if y < 7 else '2')
        for i in range(5): put(8 + i, 8 + i, 'd' if i < 4 else 'e')
        put(4, 3, 'F'); put(7, 2, 'F')
    else:
        cx = long / 2
        for y in range(h):
            for x in range(w):
                nx, ny = (x + .5 - cx) / (long / 2), (y + .5 - mid - .5) / (tall / 2)
                if nx * nx + abs(ny) ** 1.8 <= 1: put(x, y, 'e' if ny > .45 else '5' if ny < -.6 else '4' if ny < -.1 else '3')
        x0 = long - 1
        for i in range(4):
            for y in range(-i, i + 1): put(x0 + i, mid + y, 'd' if abs(y) == i else 'c')
        for i in range(max(2, long // 3)): put(long // 3 + i, mid - tall // 2 - (i % 2 == 0), 'd'); put(long // 3 + i, mid - tall // 2, 'c')
        put(long // 2, mid + tall // 2 + 1, 'c'); put(long // 2 + 1, mid + tall // 2 + 1, 'd')
        put(2, mid - 1, 'F'); put(2, mid, '0'); put(3, mid + 1, '2'); put(4, mid, '2'); put(4, mid - 1, '2')
        if kind == 'two':
            for y in range(h):
                for x in range(w):
                    if (x - 2.5) ** 2 / 7 + (y - 10) ** 2 / 4.6 <= 1 and g[y][x] == '.': put(x, y, '4' if y < 10 else 'e')
            put(1, 10, 'F'); put(1, 11, '0')
        if kind == 'crab':
            g = [['.'] * w for _ in range(h)]
            for y in range(h):
                for x in range(w):
                    if ((x - 7) / 5.4) ** 2 + ((y - 6.5) / 3.6) ** 2 <= 1: put(x, y, '5' if y < 5 else '4' if y < 7 else '2')
            for s in (-1, 1):
                for i in range(3): put(7 + s * (4 + i), 10 + i % 2, 'd')
                for a, b in ((6, 3), (7, 2), (6, 1), (7, 4)): put(7 + s * a, b, 'e')
                put(7 + s * 2, 2, 'F'); put(7 + s * 2, 3, 'c')
    body = [(x, y) for y in range(h) for x in range(w) if g[y][x] in '345']
    for x, y in body:
        if mark == 'stripes' and x % 3 == 2 and x > 3: g[y][x] = 'D'
        if mark == 'dots' and (x * 2 + y * 3) % 7 == 0 and x > 3: g[y][x] = 'E'
        if mark == 'scales' and (x + y) % 2 == 0 and x > 3: g[y][x] = '2'
        if mark == 'band' and x in (6, 7): g[y][x] = 'E'
        if mark == 'letters' and y % 2 == 0 and x > 4 and (x * y) % 5: g[y][x] = 'B'
        if mark == 'clock' and (x - 5.5) ** 2 + (y - 6) ** 2 < 7: g[y][x] = 'F'
        if mark == 'seal' and (x - 7) ** 2 + (y - 6) ** 2 < 4: g[y][x] = 'E' if (x + y) % 3 else 'C'
    if mark == 'clock':
        for q in ((5, 6), (5, 5), (6, 6), (7, 6)): put(*q, 'A')
    if mark == 'halo':
        for x in range(1, 6): put(x, 1, 'F')
        put(0, 2, 'E'); put(6, 2, 'E')
    if mark == 'crown':
        for x in range(1, 6): put(x, 3, 'E')
        for x in (1, 3, 5): put(x, 2, 'F')
    if mark == 'lamp':
        for q in ((1, 2), (2, 1), (0, 3)): put(*q, 'E')
        put(0, 4, 'F'); put(1, 4, 'F')
    return [''.join(r) for r in g]


def shape(key, rows): paint.ITEMS[key] = rows.split('|') if isinstance(rows, str) else rows; wk.ITEMS.add(key); return key


shape('platter', '...............|....ff.........|...4eef..d....|..4d4eee.dd....|..44d4eeedc....|..e4d4eedd.....|...eeedc..c....|FFFFFFFFFFFFFFF|EFFEEEEEEEEEFFE|.DEEEEEEEEEEED.|...CDDDDDDDC...')
shape('skewer', '............F|...........E.|........dd.E.|.......5ee.D.|......5444d..|.....e5443d..|....5ee43....|...5444ed....|..e5443d.....|..ee43d......|..Eedd.......|.E...........|F............')
shape('label', '....5555554....|...544444443...|..54F4444444...|..5F.F444DDD4..|..54F4444444...|..3.544DDDD43..|..F.5444444433.|.F..544DDDD433.|.F..5444444433.|F...544DDD4433.|.F..5444444333.|..FF3333333332.')
shape('twig', '..5........4..|..54......43..|...54....43...|...53....42...|....53..42....|....54..43....|.....5443.....|......543.....|......F43.....|......FE2.....|......542.....|......43......|......42......|......32......')

# --- the catch ---------------------------------------------------------------------------------------------------------
WATERS = {}


def water(ns, *on, drop=False, sky=False):
    """What one fishes in here. on: blocks one casts onto, besides water, which works everywhere. drop: over an edge. sky: upwards."""
    WATERS[ns] = []; wk.cur.data['gear'].append(dict(kind='water', id=f'trades:{ns}', ns=ns, on=[wk.Ref(b, 'block') for b in on], drop=drop, sky=sky))


def fish_(ns, id, name='', look='', colors=(), lore='', big=False):
    """look: art() words, or the shape of a thing. Without a name it is an item of the game or of the plan. Where, how often and how hard it bites: src/main/resources/data/tide/fishing/fish."""
    if name:
        parts = look.split(); picture = shape(f'fish_{id}', art(*parts)) if parts[0] in ('slim', 'fish', 'round', 'flat', 'stout', 'ray', 'eel', 'crab', 'two') else look
        if big: item(id, name, picture, colors, lore + ' Hang it on a wall.', kind='tool', use='hang', stack=1)
        else: item(id, name, picture, colors, lore)
        id = f'trades:{id}'
    WATERS[ns].append(id)
    wk.cur.data['gear'].append(dict(kind='fish', id=id, ns=ns, name=name, big=big))


water('firstmark')
fish_('firstmark', 'minecraft:cod')
fish_('firstmark', 'minecraft:salmon')
fish_('firstmark', 'penny_bream', 'Penny Bream', 'round scales', ['#d9c27a', '#f3e6b0', '#fff6d0'], 'Penny over, penny back. This one stayed in the middle.')
fish_('firstmark', 'firstmark:rope_eel')
fish_('firstmark', 'moat_tench', 'Moat Tench', 'stout dots', ['#5a7a4a', '#c9cf8a', '#e0b84a'], 'Fat, green and well informed. It has watched every cart go in.')
fish_('firstmark', 'let_boot', 'Left Boot, Let', 'boots', ['#6a4a34', '#8a6a48'], 'Somebody lives in it. There is a very small door.')
fish_('firstmark', 'landing_stage', 'The Landing Stage', 'stout band', ['#4a5a46', '#c8bc92', '#a8743c'], 'It has lain under the ferry jetty for longer than Lew has. Three people have tied a boat to it.', big=True)

water('museum', 'museum:dry_sand')
fish_('museum', 'museum:early_herring')
fish_('museum', 'tomorrow_sole', 'Tomorrow Sole', 'flat dots', ['#c9b083', '#f0e6cc', '#8a6a48'], 'Always fresh tomorrow.')
fish_('museum', 'quarter_fish', 'Quarter-to Fish', 'round clock', ['#b08d4c', '#e6cf96', '#fbf5e4'], 'It has been a quarter to closing on this one since it was an egg.')
fish_('museum', 'exhibit_shrimp', 'Exhibit Shrimp', 'crab', ['#e2a48c', '#f6d8c6', '#2e2118'], 'The label says Please do not touch. The shrimp has not read it.')
fish_('museum', 'kelp_eel', 'Standing Eel', 'eel dots', ['#5f7d55', '#b8c98a', '#e9dfa8'], 'It stands upright and hopes to be taken for seaweed until there is some.')
fish_('museum', 'dry_ticket', 'Ticket for a Boat Trip', 'ticket', ['#efe3c4', '#a8483a'], 'Valid on the day the water comes. Bring a coat.')
fish_('museum', 'will_get_away', 'The One That Will Get Away', 'fish seal', ['#3d7397', '#e4ecee', '#cf9b41'], 'The label was hung up before the fish was caught. It has one mistake in it now.', big=True)

water('workshop', drop=True)
fish_('workshop', 'pencil_minnow', 'Pencil Minnow', 'slim', ['#6b6f78', '#f4f1ea', '#d8483c'], 'Two strokes and a dot. The dot looks at you.')
fish_('workshop', 'workshop:tack_pike')
fish_('workshop', 'curl_eel', 'Curl Eel', 'eel', ['#d9b77e', '#f6e6c2', '#8a5f35'], 'A shaving that went on for so long that it began to have opinions.')
fish_('workshop', 'plan_bream', 'Bream, Side View', 'stout scales', ['#4f7fc0', '#dfe9f6', '#ffffff'], 'All measurements are given. The other side was never drawn.')
fish_('workshop', 'glue_fish', 'Gluefish', 'round', ['#e3cf8e', '#fbf4d8', '#8a5f35'], 'You do not land it. It lands you.')
fish_('workshop', 'spare_fin', 'Spare Fin', 'feather', ['#7fa6d8', '#dfe9f6'], 'For a fish that has not been drawn yet. Keep it flat.')
fish_('workshop', 'front_half', 'The Front Half', 'stout', ['#46658f', '#e8eef4', '#4f9be0'], 'The Maker drew the front half first, and it swam off. Nobody has told it.', big=True)

water('buried_sun', 'buried_sun:sunstream')
fish_('buried_sun', 'spark_smelt', 'Spark Smelt', 'slim', ['#ffb03a', '#fff0b0', '#ff7a2a'], 'Do not eat it with a paper napkin.')
fish_('buried_sun', 'jar_roach', 'Jar Roach', 'fish dots', ['#f2c94c', '#fff6d0', '#e8762c'], 'Children in Stoke keep one in a jar by the bed, and let it go in spring.')
fish_('buried_sun', 'ash_flounder', 'Ash Flounder', 'flat dots', ['#5a4a48', '#8f7a72', '#ff8a3a'], 'Grey on top. Underneath it has kept a little fire for itself.')
fish_('buried_sun', 'buried_sun:boiler_carp')
fish_('buried_sun', 'buried_sun:wick_eel')
fish_('buried_sun', 'dry_shadow', "Somebody's Shadow", 'cloth', ['#2a2427', '#4b3f44'], 'It fell in. It would like to be hung up somewhere warm.')
fish_('buried_sun', 'noon', 'Noon', 'ray', ['#ffd24a', '#fff6d0', '#ffffff'], 'When it turns over, the whole of Fourth Street draws the curtains.', big=True)

water('last_migration')
fish_('last_migration', 'hobnail_loach', 'Hobnail Loach', 'slim dots', ['#8f7a55', '#dcc9a0', '#c3c8cc'], 'Lives under wheels. Has learned to be flat on Tuesdays.')
fish_('last_migration', 'walking_trout', 'Walking Trout', 'fish dots', ['#6d9048', '#e8dcc0', '#a8442f'], 'It left with the caravan and has not once asked how far it is.')
fish_('last_migration', 'bell_barbel', 'Bell Barbel', 'fish band', ['#b8683a', '#efd28a', '#ffe08a'], 'They hung a bell on it so that it is counted with the goats.')
fish_('last_migration', 'wheel_ray', 'Wheel Ray', 'ray', ['#8a5a34', '#c9a06a', '#efd28a'], 'Rolls downhill, swims uphill, and is never on time for either.')
fish_('last_migration', 'last_migration:road_eel')
fish_('last_migration', 'wet_map', 'Wet Map', 'map', ['#d8c79a', '#6a86a8'], 'All the ink went to the fish. They know the way now.')
fish_('last_migration', 'fourteenth_wagon', 'The Fourteenth Wagon', 'crab', ['#a8442f', '#efd28a', '#5a4636'], 'It went into the ford one spring and somebody moved in. The somebody has claws.', big=True)

water('sleeping_kingdom', 'sleeping_kingdom:sewn_lawn')
fish_('sleeping_kingdom', 'yawn_fish', 'Yawnfish', 'round', ['#8d8fdc', '#f4e8c9', '#5c5aa0'], 'It opens its mouth, and then you do.')
fish_('sleeping_kingdom', 'sleeping_kingdom:pillow_puffer')
fish_('sleeping_kingdom', 'stitch_eel', 'Stitch Eel', 'eel stripes', ['#c98aa0', '#f6e0e8', '#ffffff'], 'In and out of the river, very neat. It is holding the banks together.')
fish_('sleeping_kingdom', 'lavender_char', 'Lavender Char', 'slim stripes', ['#9a86c8', '#e6dcf4', '#5f7a55'], 'Put one in the drawer with the linen. Then take it out again, quickly.')
fish_('sleeping_kingdom', 'lullaby_cod', 'Lullaby Cod', 'stout', ['#4c5c8c', '#c8d0ea', '#f3d98b'], 'It hums when it thinks nobody is awake. It is mostly right.')
fish_('sleeping_kingdom', 'other_slipper', 'The Other Slipper', 'boots', ['#c8505a', '#f4e8c9'], "It was asleep under Percy's gangplank. The one for the other foot is still looking for it.")
fish_('sleeping_kingdom', 'bedspread', 'The Bedspread', 'ray', ['#8d8fdc', '#f2a3b8', '#f4e8c9'], 'Everybody took it for a quilt. Somebody has made the bed on it, twice.', big=True)

water('bone_orchard', 'bone_orchard:black_loam')
fish_('bone_orchard', 'knuckle_loach', 'Knuckle Loach', 'slim dots', ['#e9dfc2', '#fbf6e6', '#8a4a34'], 'Cracks when it turns round. So do you.')
fish_('bone_orchard', 'long_cousin', 'Long Cousin', 'eel dots', ['#b8685a', '#e8b0a0', '#7a3a34'], 'A worm, strictly speaking. Say good morning to both ends.')
fish_('bone_orchard', 'root_bream', 'Root Bream', 'stout stripes', ['#8a5a34', '#c9a06a', '#6e7f3a'], 'Comes up in autumn, by the leaves.')
fish_('bone_orchard', 'bone_orchard:rib_fish')
fish_('bone_orchard', 'moving_crab', 'House Crab', 'crab', ['#dcccaa', '#8a4a34', '#2f2a26'], 'Moves when a skull falls vacant. It leaves the old one swept.')
fish_('bone_orchard', 'big_thimble', 'Thimble, Large', 'cup', ['#b9c0c7', '#7d8590'], 'A giant sewed with it. It makes a good bath for one.')
fish_('bone_orchard', 'plot_nine', 'Plot Nine', 'stout dots', ['#5a4030', '#8a6a48', '#7fae4e'], 'There is a row of beans on its back, and somebody still waters them.', big=True)

water('borrowed_moon', sky=True)
fish_('borrowed_moon', 'borrowed_moon:kite_herring')
fish_('borrowed_moon', 'borrowed_moon:ballast_cod')
fish_('borrowed_moon', 'moon_sole', 'Moon Sole', 'flat dots', ['#dfe3ee', '#ffffff', '#a8b0c8'], 'Shows everybody the same side and will not discuss the other.')
fish_('borrowed_moon', 'sender_eel', 'Return-to-Sender', 'eel stripes', ['#e6d8a8', '#fff6e0', '#b0463c'], 'Has been sent back from eleven districts and is getting rather well travelled.')
fish_('borrowed_moon', 'tide_sprat', 'Upside Sprat', 'slim', ['#3f8ea3', '#d8eef2', '#f0a03c'], 'Swims on its back. From up there it is you.')
fish_('borrowed_moon', 'borrowed_moon:loose_star')
fish_('borrowed_moon', 'low_cloud', 'Cloud, Low, One', 'round', ['#eef2f8', '#c4cede', '#f3e06a'], 'Page forty of the lending book. It has eaten pages one to thirty-nine.', big=True)

water('seventh_expedition', 'seventh_expedition:slag', drop=True)
fish_('seventh_expedition', 'rivet_sprat', 'Rivet Sprat', 'slim dots', ['#8b929a', '#c9ced3', '#e8762c'], 'Holds the others together.')
fish_('seventh_expedition', 'proof_perch', 'Proof Perch', 'fish stripes', ['#83919e', '#dfe4e8', '#e2632c'], 'Tested, passed, tested again. It is getting tired of you.')
fish_('seventh_expedition', 'two_minds', 'Fish of Two Minds', 'two', ['#6f86a8', '#dfe4e8', '#ffffff'], 'One head took the bait. The other one voted against it.')
fish_('seventh_expedition', 'seventh_expedition:trench_eel')
fish_('seventh_expedition', 'signal_ray', 'Signal Ray', 'ray', ['#e8e0cc', '#d0483e', '#2e3a66'], 'It means Go back. Nobody ever has.')
fish_('seventh_expedition', 'wet_order', 'Order to Catch a Fish', 'letter', ['#d8cba6', '#a8483a'], 'Two hundred years old and not signed. You did it anyway.')
fish_('seventh_expedition', 'vessel_six', 'Trial Vessel Six', 'stout band', ['#5d6975', '#c9ced3', '#e8762c'], 'An iron fish, built to cross the Edge and report. Its report is overdue.', big=True)

water('false_heaven', drop=True)
fish_('false_heaven', 'polished_gudgeon', 'Polished Gudgeon', 'slim', ['#e7b84a', '#fff3d0', '#ffffff'], 'Somebody comes and does them on Thursdays.')
fish_('false_heaven', 'halo_herring', 'Halo Herring', 'slim halo', ['#e8e0d4', '#ffffff', '#ffe08a'], 'Straightens it when it sees you looking.')
fish_('false_heaven', 'patience_trout', 'Patient Trout', 'fish dots', ['#a9cf9a', '#f3f6e4', '#e2a45a'], 'It was on the hook before you threw it. It did not want to say.')
fish_('false_heaven', 'false_heaven:harp_ray')
fish_('false_heaven', 'blush_carp', 'Blushing Carp', 'stout', ['#f2b0a0', '#fff0e8', '#e2705a'], "The old carp in the fountain says they are not related. She says 'Grandfather'.")
fish_('false_heaven', 'wet_halo', 'Halo, Mislaid', 'ring', ['#ffe08a', '#ffffff'], 'Nobody has asked for it. Everybody is feeling above their head.')
fish_('false_heaven', 'four_voices', 'All Four Voices', 'eel lamp', ['#efe9df', '#e3b045', '#c4507a'], 'It sings bass. And tenor. And both of the others, and they do not get on.', big=True)

water('empty_throne', 'empty_throne:letter_peat', 'empty_throne:hollow_moss')
fish_('empty_throne', 'inkling', 'Passing Thought', 'slim', ['#2e3a66', '#8fa0d0', '#ffffff'], 'A very small idea that somebody had during a meeting.')
fish_('empty_throne', 'empty_throne:sealing_perch')
fish_('empty_throne', 'empty_throne:tape_eel')
fish_('empty_throne', 'footnote_flounder', 'Footnote Flounder', 'flat letters', ['#f3ead2', '#fffaf0', '#2b2a28'], 'See below.')
fish_('empty_throne', 'dry_minister', 'Minister without Water', 'stout crown', ['#2f5a46', '#e6dcc0', '#e7b84a'], 'He has been told. He has asked for that in writing.')
fish_('empty_throne', 'good_spoon', 'The Good Teaspoon', 'tool', ['#dfe6ea', '#a8b0b8'], 'They count the silver every evening. Every evening it is one short.')
fish_('empty_throne', 'dead_letter', 'The Undelivered', 'slim seal', ['#f3ead2', '#fffaf0', '#b5302f'], 'So many letters stuck together that they started to swim. The address on it is wrong.', big=True)

# --- the big ones, alive and on the wall -------------------------------------------------------------------------------
WOOD, IRON, INK = '#8a5a34', '#8b929a', '#2b2a28'


def flat(color, color2, span=20, long=30, pattern='cloth', glow=False):
    """A ray: a sheet with wings."""
    return [P('body', (0, 6, 0), [B((-span / 2, -2, -long / 2), (span, 5, long), color, pattern, glow), B((-span / 2 + 3, 3, -long / 2 + 3), (span - 6, 1, long - 8), color2, pattern, glow)], role='body'),
            P('head', (0, 6, -long / 2), [B((-span * .3, -1.5, -5), (span * .6, 4, 5), color, pattern, glow), *[B((s * span * .2 - 1, 2, -4.5), (2, 2, 2), INK, 'plain') for s in (-1, 1)]], role='head'),
            *[P(f'wing_{a}', (s * span / 2, 6, 0), [B((0 if s > 0 else -13, -1, -long * .36), (13, 3, long * .72), color, pattern, glow), B((13 if s > 0 else -19, -.5, -long * .2), (6, 2, long * .4), color2, pattern, glow)], role='wing') for s, a in ((-1, 'r'), (1, 'l'))],
            P('tail', (0, 6, long / 2), [B((-1.5, -1, 0), (3, 2, 14), color, pattern, glow), B((-3, -1.5, 13), (6, 3, 4), color2, pattern, glow)], role='tail')]


L = 44; TOP = 24
BIG = dict(
    landing_stage=fish('#4a5a46', '#6a7a5a', L, pattern='scales', fin='#3a4636') + [P('stage', (0, TOP, 2), [B((-10, 0, -15), (20, 2, 27), '#a8743c', 'wood'), *[B((x, -3, z), (2, 9, 2), WOOD, 'wood') for x in (-10, 8) for z in (-15, 10)], B((-9.5, 6, -14.5), (1, 1, 26), '#d8c08a', 'cloth'), B((7, 6, 10), (4, 5, 4), '#3a383d', 'metal'), B((7.6, 6.6, 9.6), (2.8, 3.4, 4.8), '#ffd27a', 'glow', True), B((-4, 2, -9), (6, 3, 12), '#c4553a', 'wood'), B((-3, 4.2, -8), (4, 1, 10), '#5a3a22', 'wood')], role='bob')],
    will_get_away=fish('#3d7397', '#9ec0d0', L, pattern='scales', fin='#cf9b41') + [P('label', (0, 14, 0), [B((-7.6, -4, -6), (1, 8, 13), '#cf9b41', 'metal'), B((-8, -3, -5), (1, 6, 11), '#fbf5e4', 'letters'), B((6.6, -4, -6), (1, 8, 13), '#cf9b41', 'metal'), B((7, -3, -5), (1, 6, 11), '#fbf5e4', 'letters'), B((-7, -9, 9), (14, 18, 1.5), '#a8303a', 'cloth')])],
    front_half=[P('body', (0, 13, 0), [B((-8, -11, -14), (16, 22, 16), '#46658f', 'skin'), B((-7, -12, -13), (14, 4, 15), '#e8eef4', 'stripes'), *[B((x, y, 2), (1, 1, 22), '#4f9be0', 'chalk') for x in (-8, 7) for y in (-11, -1, 10)], *[B((x, -11, z), (1, 22, 1), '#4f9be0', 'chalk') for x in (-8, 7) for z in (9, 16, 23)], *[B((-8, y, z), (16, 1, 1), '#4f9be0', 'chalk') for y in (-11, 10) for z in (9, 16, 23)], B((-6, 4, -14.4), (3, 3, 1), '#ffffff', 'plain')], role='body'),
                P('head', (0, 13, -14), [B((-7, -9, -9), (14, 17, 9), '#4d6e9a', 'skin'), B((-6.5, -10, -8.5), (13, 4, 9), '#e8eef4', 'stripes'), *[B((s * 7 - .6, 0, -5), (1.2, 3, 3), '#ffffff', 'plain') for s in (-1, 1)], *[B((s * 7.3 - .5, .5, -4.5), (1, 2, 2), INK, 'plain') for s in (-1, 1)]], role='head'),
                P('tail', (0, 13, 24), [B((-.5, -8, 0), (1, 1, 8), '#4f9be0', 'chalk'), B((-.5, 7, 0), (1, 1, 8), '#4f9be0', 'chalk'), B((-.5, -8, 7), (1, 16, 1), '#4f9be0', 'chalk'), B((-.5, -1, 0), (1, 1, 7), '#d8483c', 'chalk')], role='tail'), *[P(f'wing_{a}', (s * 8, 8, -6), [B((0 if s > 0 else -10, -1, 0), (10, 2, 7), '#3d5a80', 'skin')], rot=(0, s * -20, s * -20), role='wing') for s, a in ((-1, 'r'), (1, 'l'))]],
    noon=flat('#ffd24a', '#fff6d0', 20, 30, 'glow', True) + [P(f'beam_{i}', (0, 8, -8 + i * 8), [B((-1, 0, -1), (2, 7 + i % 2 * 3, 2), '#ffffff', 'glow', True)], role='sway') for i in range(3)],
    fourteenth_wagon=[P('body', (0, 9, 0), [B((-9, 0, -8), (18, 9, 28), WOOD, 'wood'), B((-10, 8, -9), (20, 2, 30), '#a8442f', 'wood'), B((-9, 10, -8), (18, 8, 28), '#efe0bc', 'cloth'), B((-7, 18, -8), (14, 3, 28), '#e6d2a4', 'cloth'), *[B((-9.5, 10, z), (19, 9, 1), '#c9a06a', 'wood') for z in (-7, 2, 11, 18)], B((-3, 10, 20), (6, 6, .6), '#3a2a22', 'cloth'), B((6, 5, 20), (3, 4, 3), '#ffd27a', 'glow', True)], role='body'),
                      *[P(f'wheel_{i}', (s * 10, 7, z), [B((-1, -6, -1.2), (2, 12, 2.4), '#5a3a22', 'wood'), B((-1, -1.2, -6), (2, 2.4, 12), '#5a3a22', 'wood'), B((-.8, -4.4, -4.4), (1.6, 8.8, 8.8), '#7a5232', 'wood')], role='spin') for i, (s, z) in enumerate(((-1, -3), (1, -3), (-1, 14), (1, 14)))],
                      P('head', (0, 9, -8), [B((-6, -4, -10), (12, 8, 10), '#c8583a', 'scales'), *[B((s * 3 - .5, 4, -8), (1, 5, 1), '#c8583a', 'plain') for s in (-1, 1)], *[B((s * 3 - 1.2, 8.5, -8.8), (2.4, 2.4, 2.4), INK, 'plain') for s in (-1, 1)]], role='head'),
                      *[P(f'arm_{a}', (s * 8, 8, -12), [B((-2, -2, -8), (4, 4, 9), '#c8583a', 'scales'), B((-4, -3, -17), (3.4, 6, 10), '#d86a44', 'scales'), B((1, -2, -15), (3, 4, 8), '#d86a44', 'scales')], rot=(0, s * -18, 0), role='sway') for s, a in ((-1, 'r'), (1, 'l'))],
                      *[P(f'leg_{i}', (s * 7, 6, -5 + i * 6), [B((-1, -6, -1), (2, 7, 2), '#a8442f', 'scales')], rot=(0, 0, s * 24), role='leg') for i in range(3) for s in (-1, 1)][:0]],
    bedspread=flat('#8d8fdc', '#b8bae8', 22, 30, 'cloth') + [P('squares', (0, 9.6, 0), [B((x, 0, z), (5, .7, 5), c, 'cloth') for x, z, c in ((-8, -11, '#f2a3b8'), (-2.5, -11, '#f4e8c9'), (3, -11, '#7fb0a0'), (-8, -5, '#f4e8c9'), (-2.5, -5, '#7fb0a0'), (3, -5, '#f2a3b8'), (-8, 1, '#7fb0a0'), (-2.5, 1, '#f2a3b8'), (3, 1, '#f4e8c9'))] + [B((-8, 0, 8), (16, 3, 6), '#ffffff', 'cloth'), B((-9, 0, 5.8), (18, 1, 2), '#ffffff', 'cloth')], role='bob')],
    plot_nine=fish('#5a4030', '#7a5a40', L, pattern='bone', fin='#7fae4e') + [P('plot', (0, TOP, 0), [B((-7, -1, -15), (14, 3, 28), '#3a2a20', 'fur'), *[B((x, 2, z), (1, 9 - abs(z) % 3, 1), '#c9a06a', 'wood') for x in (-5, 0, 5) for z in (-12, -7, -2, 3)], *[B((x - 1.4, 5 + (z + x) % 3, z - 1), (3.6, 3, 3), '#7fae4e', 'fur') for x in (-5, 0, 5) for z in (-12, -7, -2, 3)], B((-.6, 2, 8), (1.4, 10, 1.4), WOOD, 'wood'), B((-5, 8, 8.2), (10, 1.2, 1.2), WOOD, 'wood'), B((-2.4, 4.5, 7.4), (5, 5, 2.6), '#c2403a', 'cloth'), B((-2, 10, 7), (4, 4, 4), '#e8cf8a', 'cloth'), B((-3.4, 13.4, 5.6), (7, 1, 7), '#7a4a2a', 'cloth')], role='bob'), P('roots', (0, 6, -21), [B((x, -6, 0), (1, 7, 1), '#c9a06a', 'wood') for x in (-4, -1, 2, 4)], role='sway')],
    low_cloud=[P('body', (0, 14, 0), [B((-10, -9, -16), (20, 18, 32), '#eef2f8', 'fur'), B((-13, -5, -11), (26, 11, 20), '#f8fafd', 'fur'), B((-7, 8, -11), (14, 5, 13), '#ffffff', 'fur'), B((-6, 7, 4), (13, 5, 9), '#f8fafd', 'fur'), B((-8, -12, -12), (16, 4, 22), '#c4cede', 'fur')], role='body'),
               P('head', (0, 14, -16), [B((-8, -7, -7), (16, 13, 8), '#f8fafd', 'fur'), B((-7, -8, -6), (14, 3, 8), '#c4cede', 'stripes'), *[B((s * 8 - .7, 0, -4), (1.4, 3, 3), INK, 'plain') for s in (-1, 1)]], role='head'),
               P('tail', (0, 15, 16), [B((-4, -4, 0), (8, 8, 7), '#e4eaf2', 'fur'), B((-10, -1, 6), (20, 3, 6), '#f8fafd', 'fur')], role='tail'), P('tag', (13, 12, 2), [B((0, -5, -5), (1, 9, 9), '#f3e06a', 'letters'), B((-.5, 3, -1), (2, 4, 1.4), '#8b929a', 'metal')]), *[P(f'wing_{a}', (s * 11, 8, -4), [B((0 if s > 0 else -9, -1, 0), (9, 2, 7), '#dfe6f0', 'fur')], rot=(0, s * -20, s * -20), role='wing') for s, a in ((-1, 'r'), (1, 'l'))]],
    vessel_six=[P('body', (0, 13, 0), [B((-7, -9, -18), (14, 18, 36), '#5d6975', 'metal'), B((-8, -6, -14), (16, 12, 28), '#6d7985', 'metal'), *[B((-8.6, -2, z), (17.2, 5, 5), '#ffd27a', 'glow', True) for z in (-10, -2, 6)], B((-3, 9, -4), (6, 5, 7), '#4a545e', 'metal'), B((-2, 14, -2), (4, 5, 4), '#e8762c', 'metal'), B((-8.4, -5.6, -13), (16.8, 2, 26), '#e8762c', 'metal')], role='body'),
                P('head', (0, 13, -18), [B((-6, -8, -7), (12, 15, 7), '#6d7985', 'metal'), B((-5, -6, -8), (10, 3, 2), '#c9ced3', 'stripes'), *[B((s * 6 - 1, 1, -6), (2, 4, 4), '#ffd27a', 'glow', True) for s in (-1, 1)]], role='head'),
                P('screw', (0, 13, 18), [B((-1, -1, 0), (2, 2, 4), '#c9ced3', 'metal'), B((-7, -1.5, 3), (14, 3, 1), '#c89b3c', 'metal'), B((-1.5, -7, 3), (3, 14, 1), '#c89b3c', 'metal')], role='spin'), *[P(f'wing_{a}', (s * 8, 8, -8), [B((0 if s > 0 else -9, -1, 0), (9, 1.4, 8), '#4a545e', 'metal')], rot=(0, 0, s * -20), role='wing') for s, a in ((-1, 'r'), (1, 'l'))]],
    four_voices=[P('body', (0, 11, 0), [B((-6, -6, -8), (12, 12, 20), '#efe9df', 'scales'), B((-5, 5, -7), (10, 2, 18), '#e3b045', 'metal'), B((-6.5, -6.5, -9), (13, 13, 3), '#ffffff', 'cloth')], role='body'), P('tail', (0, 11, 12), [B((-4, -4, 0), (8, 8, 9), '#e2dac8', 'scales'), B((-2.5, -2.5, 8), (5, 5, 8), '#efe9df', 'scales'), B((-.5, -5, 14), (1, 10, 6), '#e3b045', 'plain')], role='tail'),
                 *[p for i, (x, y, k, c) in enumerate(((-7, 15, 1.15, '#c4507a'), (-2.6, 20, 1, '#5a78b0'), (3, 19, .9, '#6d9a62'), (7.6, 14, .8, '#d98a3a'))) for p in (P(f'neck_{i}', (x * .6, 14, -8), [B((-2 * k, -2 * k, -9), (4 * k, 4 * k, 11), '#efe9df', 'scales')], rot=(-(y - 11) * 4, -x * 3, 0), role='sway'),
                    P(f'head_{i}', (0, 0, -9), [B((-3.4 * k, -3 * k, -7 * k), (6.8 * k, 6 * k, 8 * k), '#fbf7f0', 'scales'), B((-4.4 * k, -4 * k, .6), (8.8 * k, 8 * k, 2), c, 'cloth'), B((-2 * k, -2.6 * k, -7.6 * k), (4 * k, 3 * k, 1), '#7a1f2b', 'plain'), *[B((s * 3.4 * k - .5, .8, -5 * k), (1, 1.6, 1.6), INK, 'plain') for s in (-1, 1)]], parent=f'neck_{i}', role='jaw' if i > 9 else 'bob'))]],
    dead_letter=fish('#f3ead2', '#fffaf0', L, pattern='letters', fin='#e0cfa4') + [P('flap', (0, 13, 0), [B((-7.4, -7, -11), (14.8, 14, 1), '#d8c79a', 'paper'), B((-7.6, -4, -2), (15.2, 8, 8), '#b5302f', 'plain'), B((-7.9, -2, 0), (15.8, 4, 4), '#d8483c', 'plain'), B((-7.4, 3, 11), (14.8, 6, 5), '#4a78a8', 'letters')]), P('string', (0, TOP, 3), [B((-1, -.4, -16), (2, 1, 26), '#c9a06a', 'cloth'), B((-4, .6, -3), (3, 2, 5), '#c9a06a', 'cloth'), B((1, .6, -3), (3, 2, 5), '#c9a06a', 'cloth')])],
)


def wall(body):
    """The same body, side on, against a board: nose to the left, 48 wide at most. North is the room."""
    joints = {p['name']: p for p in body}; out = []
    def at(p):
        o = list(p['at'])
        while p['parent']: p = joints[p['parent']]; o = [a + b for a, b in zip(o, p['at'])]
        return o
    for p in body:
        a = at(p); out += [([a[i] + b['o'][i] for i in range(3)], b['s'], b) for b in p['boxes']]
    lo = [min(o[i] for o, s, _ in out) for i in range(3)]; hi = [max(o[i] + s[i] for o, s, _ in out) for i in range(3)]
    k = min(46 / (hi[2] - lo[2]), 30 / (hi[1] - lo[1])); dz = min(k, 13 / (hi[0] - lo[0])); boxes = []
    for o, s, b in out:
        x = 8 + (o[2] + s[2] / 2 - (lo[2] + hi[2]) / 2) * k - s[2] * k / 2; y = 8 + (o[1] + s[1] / 2 - (lo[1] + hi[1]) / 2) * k - s[1] * k / 2
        z = 14 - (hi[0] - lo[0]) * dz + (o[0] - lo[0]) * dz
        boxes.append(B([round(v, 2) for v in (x, y, z)], [round(max(.6, v), 2) for v in (s[2] * k, s[1] * k, s[0] * dz)], b['color'], b['pattern'], b['glow']))
    return [B((-13, -2, 14), (42, 20, 2), WOOD, 'wood'), B((-11, 0, 13.6), (38, 16, 1), '#6a4028', 'wood'), B((2, -5, 14.4), (12, 3, 1.6), '#cf9b41', 'metal'), B((3, -4.6, 14.2), (10, 2.2, 1), '#fbf5e4', 'letters')] + boxes


BIG_NAMES = {g['id'][7:]: g for g in wk.cur.data['gear'] if g.get('big')}
for id, body in BIG.items():
    g = BIG_NAMES[id]
    block(f'wall_{id}', g['name'], 'planks', [WOOD], shape='prop', hard=1, sound='wood', drops=None, use='trophy', model=wall(body))

# --- two dishes from every world ---------------------------------------------------------------------------------------
P_, S_, B_ = 'platter', 'skewer', 'bowl'; FISH_DISHES = []
for id, name, look, colors, hunger, effects, lore, *parts in (
        ('ferry_chowder', 'Ferry Chowder', B_, ['#e8d8b0', '#8a5a34'], 9, [('water_breathing', 120, 0), ('dolphins_grace', 60, 0)], 'For people who missed the ferry. They swim.', 'moat_tench', 'potato', 'bowl'),
        ('penny_fry', 'Penny Fry', P_, ['#d9c27a', '#f3e6b0', '#dfe6ea'], 6, [('luck', 180, 1)], 'A plate of small change.', 'penny_bream*2', 'wheat'),
        ('later_sole', 'Sole of a Later Date', P_, ['#c9b083', '#f0e6cc', '#d7b25a'], 8, [('night_vision', 180, 0), ('resistance', 60, 0)], 'Mrs Pound serves it today, so that it is over tomorrow.', 'tomorrow_sole', 'museum:late_thyme'),
        ('early_toast', 'Early Herring on Toast', 'bread', ['#d9a55c', '#9db9bd'], 6, [('speed', 90, 0), ('haste', 90, 0)], 'For people who like to be there before the breakfast.', 'museum:early_herring', 'bread'),
        ('pike_on_a_nail', 'Pike on Its Own Nail', S_, ['#aab6c1', '#eef5fb', '#8a5f35'], 7, [('haste', 240, 1)], 'Bring a hammer and some lemon.', 'workshop:tack_pike', 'stick'),
        ('side_view_stew', 'Side View Stew', B_, ['#4f7fc0', '#8a5f35'], 8, [('haste', 120, 0), ('regeneration', 12, 0)], 'Eat it from the left. There is no right.', 'plan_bream', 'carrot', 'bowl'),
        ('carp_boil', 'Boiler Carp, Under Pressure', B_, ['#a8623a', '#4b3a3a'], 10, [('fire_resistance', 240, 0), ('strength', 60, 0)], 'Marn Pike lets off the steam first. Usually.', 'buried_sun:boiler_carp', 'potato', 'bowl'),
        ('smelt_crisps', 'Smelt Crisps', 'jar', ['#ffb03a', '#fff0b0', '#cfe6f0'], 5, [('fire_resistance', 120, 0), ('speed', 60, 0)], 'They light up the bag. You need not open it to see how many are left.', 'spark_smelt*3', 'glass_bottle'),
        ('trout_to_go', 'Trout to Go', S_, ['#6d9048', '#e8dcc0', '#7a5232'], 7, [('speed', 180, 1)], 'It is still going. Keep up.', 'walking_trout', 'stick', 'last_migration:barley'),
        ('ford_pot', 'Everything out of the Ford', B_, ['#b8683a', '#8f7a55'], 9, [('speed', 60, 0), ('jump_boost', 120, 1)], 'Dob takes out the bell. Then he counts the spoons.', 'bell_barbel', 'hobnail_loach', 'bowl'),
        ('lullaby_pie', 'Lullaby Pie', 'bread', ['#e0b96a', '#4c5c8c'], 9, [('regeneration', 20, 1), ('slow_falling', 60, 0)], 'It hums in the oven. When it stops, so do you.', 'lullaby_cod', 'wheat*2'),
        ('yawn_dumplings', 'Yawnfish Dumplings', P_, ['#8d8fdc', '#f4e8c9', '#dfe6ea'], 7, [('absorption', 120, 1)], 'Eat them quickly, before you have to yawn.', 'yawn_fish*2', 'wheat'),
        ('cousin_noodles', 'Noodles, Distantly Related', B_, ['#b8685a', '#e9dfc2'], 9, [('strength', 90, 0), ('regeneration', 8, 0)], 'One noodle. It goes all the way round.', 'long_cousin', 'bone_orchard:rosemary', 'bowl'),
        ('rib_broth', 'Ribfish Broth', B_, ['#f1e6cf', '#8a4a34'], 7, [('resistance', 120, 0)], 'Dock Harrow says the bones are the good part. He has a point, and two spoons.', 'bone_orchard:rib_fish', 'bone', 'bowl'),
        ('sole_both_sides', 'Moon Sole, Both Sides', P_, ['#dfe3ee', '#ffffff', '#8a94d8'], 8, [('jump_boost', 180, 2), ('slow_falling', 180, 0)], 'Nan Two turned it over. She has not said what she saw.', 'moon_sole', 'borrowed_moon:dust_potato'),
        ('cod_ballast', 'Cod with Ballast', 'bread', ['#d59a4e', '#5c6672'], 10, [('resistance', 90, 1)], 'After this you stay where you are put.', 'borrowed_moon:ballast_cod', 'borrowed_moon:dust_potato'),
        ('majority_perch', 'Perch of the Majority', P_, ['#83919e', '#dfe4e8', '#e2632c'], 8, [('strength', 120, 0)], 'Carried by four votes to three. The perch abstained.', 'proof_perch', 'seventh_expedition:waitwheat'),
        ('two_opinions', 'Dish of Two Opinions', B_, ['#6f86a8', '#d0483e'], 9, [('strength', 45, 1), ('speed', 45, 1)], 'Half sweet, half salty. Do not stir, it starts them off.', 'two_minds', 'sugar', 'bowl'),
        ('patient_trout_dish', 'Trout That Was No Trouble', P_, ['#a9cf9a', '#f3f6e4', '#e7b84a'], 9, [('regeneration', 30, 1)], 'It garnished itself.', 'patience_trout', 'false_heaven:waitfruit'),
        ('halo_rolls', 'Halo Rolls', 'bread', ['#f6d9b0', '#ffe08a'], 7, [('absorption', 180, 2)], 'The ring is edible. Nobody has gone up from it so far.', 'halo_herring*2', 'false_heaven:waitfruit'),
        ('minister_in_aspic', 'Minister in Aspic', P_, ['#2f5a46', '#e6dcc0', '#dfe6ea'], 10, [('resistance', 90, 0), ('strength', 90, 0)], 'He looks better informed than he did.', 'dry_minister', 'slime_ball'),
        ('endless_eel', 'Red-Tape Eel, First Course', S_, ['#b5402f', '#e88a78', '#e7b84a'], 9, [('saturation', 2, 1), ('speed', 60, 0)], 'The second course has been applied for.', 'empty_throne:tape_eel', 'stick', 'empty_throne:dock_leaf')):
    food(id, name, look, colors, hunger, 1.0, effects, lore); recipe(id, 2, *parts, at='cook'); FISH_DISHES.append(id)

# --- what the teachers give --------------------------------------------------------------------------------------------
block('folding_forge', "Captain Hask's Folding Forge", 'metal', ['#4a4a5a'], shape='prop', hard=1, light=11, sound='metal', use='worldkeepers:forge', model=[
    B((2, 0, 2), (2, 7, 2), WOOD, 'wood'), B((12, 0, 2), (2, 7, 2), WOOD, 'wood'), B((2, 0, 12), (2, 7, 2), WOOD, 'wood'), B((12, 0, 12), (2, 7, 2), WOOD, 'wood'), B((1, 6, 1), (14, 2, 14), '#6a4028', 'wood'),
    B((2, 8, 2), (12, 3, 12), IRON, 'metal'), B((3.5, 10, 3.5), (9, 1.4, 9), '#ff8a2a', 'glow', True), B((2, 11, 11), (12, 5, 3), '#4a4a5a', 'metal'), B((6, 16, 11.4), (4, 6, 2.4), '#4a4a5a', 'metal'), B((14.6, 7, 4), (1, 5, 8), '#a8743c', 'cloth'), B((0, 3, 5), (1.6, 8, 1.6), WOOD, 'wood'), B((-1, 10, 3.6), (3.6, 3, 4.4), '#b9c0c7', 'metal')])
block('long_pot', 'The Long Pot', 'metal', ['#8a4a2e'], shape='prop', hard=1, light=6, sound='metal', use='long_pot', text='', model=[
    B((-6, 3, 3), (28, 9, 10), '#a85a34', 'metal'), B((-7, 11, 2), (30, 2, 12), '#c87a48', 'metal'), B((-4.6, 11.6, 4), (25.2, 1.6, 8), '#e0a050', 'plain'), B((-9, 8, 6), (3, 2, 4), '#5a3a28', 'metal'), B((22, 8, 6), (3, 2, 4), '#5a3a28', 'metal'),
    B((-4, 0, 4), (2, 3, 2), '#5a3a28', 'metal'), B((18, 0, 4), (2, 3, 2), '#5a3a28', 'metal'), B((-4, 0, 10), (2, 3, 2), '#5a3a28', 'metal'), B((18, 0, 10), (2, 3, 2), '#5a3a28', 'metal'), B((1, 12.6, 5), (3, 1.4, 3), '#7ab04a', 'plain'), B((8, 12.6, 8), (4, 1.4, 3), '#c4573a', 'plain'), B((14, 12.4, 5), (3, 1.6, 4), '#f3dfae', 'plain'), B((10, 12, 5), (1.4, 10, 1.4), '#d8a45a', 'wood')])
item('label', "Tolly's Label", 'label', ['#f3e6c4', '#c9a06a', '#a8483a'], 'Hold it, and in the other hand what it is for. Whatever wears one comes back when it is lost, once. Then the label is tired.', kind='tool', use='label', stack=16)
item('twig', 'The Nosy Twig', 'twig', ['#9a6b3f', '#7fae4e', '#d8483c'], 'Show it one of something in your other hand. It wants to see the rest.', kind='tool', use='twig', stack=1)
recipe('label', 4, 'minecraft:paper*2', 'string', 'red_dye')
recipe('twig', 1, 'stick*3', 'string', 'sweet_berries')
recipe('folding_forge', 1, 'anvil', 'campfire', 'leather*2')
recipe('long_pot', 1, 'cauldron', 'bowl*3', 'copper_ingot*2')

miniboss('lost_trunk', "Somebody's Trunk", 'Has been waiting to be opened', tip='Stand beside it, not in front of the lid. When it slams the lid, a ring runs over the floor: jump over it.', hits=34, hurts='normal', speed=1.1, move='hop', size=1.25, box=(1.7, 1.5), voice='wood', gesture='bite', arena=20, body=[
    P('body', (0, 2, 0), [B((-10, 0, -6), (20, 10, 12), '#7a4a2e', 'wood'), B((-10.5, 0, -6.5), (3, 10, 13), '#b08d4c', 'metal'), B((7.5, 0, -6.5), (3, 10, 13), '#b08d4c', 'metal'), B((-8, 8, -5), (16, 2, 10), '#f3ead2', 'letters'), B((-6, 9, -3), (4, 3, 4), '#c8505a', 'cloth'), B((2, 9, -1), (5, 3, 4), '#4a78a8', 'cloth')], role='body'),
    P('jaw', (0, 12, 6), [B((-10, 0, -12), (20, 6, 12), '#8a5a3a', 'wood'), B((-10.5, 0, -12.5), (3, 6.5, 13), '#b08d4c', 'metal'), B((7.5, 0, -12.5), (3, 6.5, 13), '#b08d4c', 'metal'), B((-2, -2, -13), (4, 5, 1.5), '#cf9b41', 'metal'), *[B((x, -2, -11.6), (2, 2, 1), '#fbf5e4', 'bone') for x in (-7, -4, 3, 6)], B((-6, 2, -12.4), (3, 3, 1), '#ffd24a', 'glow', True), B((3, 2, -12.4), (3, 3, 1), '#ffd24a', 'glow', True)], role='jaw'),
    P('tag', (10, 6, 0), [B((0, -4, -2), (1, 5, 4), '#f3e6c4', 'letters')], role='sway'), *[P(f'leg_{i}', (x, 3, z), [B((-1.5, -3, -1.5), (3, 3, 3), '#5a3a22', 'wood')], role='leg') for i, (x, z) in enumerate(((-8, -4), (8, -4), (-8, 4), (8, 4)))]],
    phases=[phase(1, [atk('melee', windup=20, cooldown=50, range=3.5, tell='SNAP!'), atk('leap', windup=26, cooldown=110, range=14, radius=3.5, tell='LUGGAGE!'), atk('shoot', windup=22, cooldown=90, range=18, look='minecraft:leather_boots', count=5, spread=34, tell='SOCKS!')]),
            phase(.5, [atk('melee', windup=18, cooldown=44, range=3.5, tell='SNAP!'), atk('slam', windup=28, cooldown=100, range=8, radius=6, rings=1, tell='SLAM THE LID!'), atk('shoot', windup=20, cooldown=80, range=18, look='minecraft:leather_boots', count=9, spread=70, tell='ALL THE SOCKS!'), atk('charge', windup=24, cooldown=120, range=14, length=12, tell='LATE FOR THE COACH!')], say='It remembers whose it is not.')],
    start='It has been knocking for a very long time.', end='The lock gives up. Inside, everything is folded.', text='Somebody packed it carefully and then left without it. It has not got over that.',
    encore=[atk('rain', windup=30, cooldown=160, range=24, count=8, radius=10, look='minecraft:chest', tell='LEFT LUGGAGE!')])

# --- the teachers ------------------------------------------------------------------------------------------------------
# flag:open is set by TradesSystem after a player's first boss.
# These two are never met. TradesSystem gives their lines to the people of the plan with the same id.
ASK = {'cook': 'Teach me something about cooking.', 'finder': 'Teach me something about finding.'}
DONE = {'cook': 'It is cooked.', 'finder': 'I found it.'}


TOWN = {p['id']: p['name'] for p in bridge.plan()['worlds']['firstmark']['people']}


def teacher(who, trade, steps, end):
    asks, nodes = [], []
    for i, (errand, more, lesson) in enumerate(steps):
        at = f'flag:{trade}_at_{i}'
        asks += [opt(DONE[trade], when={at: True, 'flag:open': True, f'flag:{trade}_ready': True}, goto=f'{trade}_lesson_{i + 1}'), opt(ASK[trade], when={at: True, 'flag:open': True, f'flag:{trade}_ready': False}, goto=f'{trade}_errand_{i + 1}')]
        nodes += [node(f'{trade}_errand_{i + 1}', text=errand, ask=[opt('I will.', do=[f'signal:errand_{trade}', *more])]), node(f'{trade}_lesson_{i + 1}', text=lesson, ask=[opt('Thank you.', do=[f'signal:learn_{trade}'])])]
    asks.append(opt(ASK[trade], when={f'flag:{trade}_at_5': True, 'flag:open': True}, goto=f'{trade}_end')); nodes.append(node(f'{trade}_end', text=end))
    npc(f'lines_{who}', TOWN[who], 'Teaches', look=person('#c89070', '#8a8078', '#6a3a2c', '#3a3430'), talk=[node(text=['...'], ask=asks[0::2]), node('more', text=['...'], ask=asks[1::2]), *nodes])
    talk = wk.cur.data['npcs'][-1]['talk']; talk[0]['ask'] = asks  # more answers than fit on a page: only one of them is ever true


teacher('bram', 'cook', [
    (['You look like somebody who eats. So you can cook.', 'Two dishes, any two. Most of it\'s right here.'], [],
     ['Good. Now the secret of this house: always make one too many.', 'Somebody will come. From today you\'ll have one over, whatever you cook.']),
    (['Cook something that swam this morning.', 'Any rod will do. The Square Pond is close.'], [],
     ['My father ate standing up for forty years. The road watch still do.', 'Two bites, and you never stop walking.']),
    (['Four different dishes. Not four pots of the same. I can count pots.'], [],
     ['Now take a dish to somebody. A friend, a dog, or whoever is shouting at you.', 'Nobody fights with a full mouth. I have kept an inn for twenty years, I should know.']),
    (['Feed three. I don\'t care who.', 'One of them will surprise you.'], [],
     ['There\'s always room for a second plate. It only has to be a different one.', 'The first goes on working while you eat it. Look at me. I\'m the proof.']),
    (['Cook from three different worlds.', 'It\'s only a table when not everybody at it is from here.'], [],
     ["This was my mother's pot. It's a long pot, for a long table.", 'Put in three dishes. Everybody gets something else out, and nobody goes without. She never told me how it does that.'])],
    ['I\'ve set your place. Then I sat down next to it.', 'I don\'t do that often. Eat.'])
teacher('tolly', 'finder', [
    (['I draw maps, so I find things. You can learn it.', 'Look in two chests. A proper look, to the bottom.'], [],
     ['Did you hear it? Things that are lost knock. Most people think it\'s the pipes.', 'Stand still and listen. When it goes faster you\'re warm. Then dig.']),
    (['Dig up two things that knock.', 'Don\'t clean them. The dirt is part of it.'], [],
     ['This is how you make the labels. You write who it belongs to, and then it knows.', 'If it gets lost it comes back. Once. After that the label is tired.']),
    (['Water is a box without a lid. I want to know what\'s in it.', 'Catch three kinds. You can have my old rod.'], ['signal:rod'],
     ['I found a twig that points. It isn\'t magic, it\'s just nosy.', 'Show it one of something and it wants to see the rest.']),
    (['Let the twig look for three things. Different ones, or it gets bored.'], [],
     ['Do you know what nobody ever does? Knock on the bottom.', 'Every chest has a second bottom. Mine has a label on it. It says "not the bottom".']),
    (['I want something found from three different worlds.', 'You don\'t have to bring it. Just tell me where. I\'ll write the labels.'], [],
     ['Some things are so lost that they don\'t knock any more. They thump.', 'There\'s one big one in every world. I only draw the maps. Take somebody who is good at hitting.'])],
    ['You find more than I do now.', 'Come by when you need a map.'])


def step(trade, name, deed, need, text, gift=''):
    """One of five. deed: what is asked for. text: what one can do from then on."""
    n = sum(g['kind'] == 'step' and g['trade'] == trade for g in wk.cur.data['gear']) + 1
    wk.cur.data['gear'].append(dict(kind='step', id=f'trades:{trade}_{n}', trade=trade, n=n, name=name, deed=deed, need=need, text=text, gift=wk.stacks(gift, 'gift') if gift else []))


step('cook', 'One Too Many', 'Cook two dishes. The recipes are in the recipe book.', 2, 'Whenever you cook a dish, you get one more for free.')
step('cook', 'Eaten Standing', 'Cook a dish with fish in it.', 1, 'You eat much faster, and hardly slow down while you eat.')
step('cook', 'Feed Them', 'Cook four different dishes.', 4, 'Right click somebody with a dish in your hand. A friend eats it at once, your animal heals and gets strong, and an enemy sits down to eat and stops fighting.')
step('cook', 'Second Helping', 'Feed three different friends, tame animals or enemies: right click them with a dish.', 3, 'Two dishes with a long effect now work at the same time.')
step('cook', 'The Long Pot', 'Cook dishes from three different worlds.', 3, 'You get the Long Pot. Put it down and right click it with three different dishes. You get six bowls, and each gives its eater a strong effect for four minutes.', 'long_pot')
step('finder', 'It Knocks', 'Open two chests that you find in the world. Your own do not count.', 2, 'Buried treasure knocks. Stand outside, crouch and keep still. Faster knocking means you are closer. Then dig there.')
step('finder', 'Labels', 'Dig up two buried things: crouch and keep still outside, follow the knocking, dig.', 2, 'You get four labels. Hold a label, put a weapon, tool or piece of armour in your other hand, and right click. If you ever lose it, it comes back to you once.', 'label*4')
step('finder', 'The Nosy Twig', 'Catch three different kinds of fish: right click water with a fishing rod.', 3, 'You get a twig that finds things. Hold it, put a block or an item in your other hand, and right click. It points to the nearest one.', 'twig')
step('finder', 'False Bottom', 'Let the twig look for three different things: hold it, one thing in your other hand, right click.', 3, 'Every chest you find in the world now gives you something extra, the first time you open it.')
step('finder', 'It Thumps', 'Dig up buried things, or find false bottoms, in three different worlds.', 3, 'In every world one very big thing is buried. It thumps. Dig it up and beat it for a lot of loot. Bring good gear or a friend.')
for d, w in zip(FISH_DISHES, [n for n in WATERS for _ in (0, 1)]): wk.cur.data['gear'].append(dict(kind='dish', id=f'trades:{d}', ns=w))
# What lies buried in a world: what the plan lets one mine, find or hunt there without a special tool.
for ns in bridge.plan()['order']:
    what = [r['id'] for r in bridge.plan()['worlds'][ns]['raws'] if r['kind'] in ('ore', 'drop', 'scavenge') and not r['need']]
    wk.cur.data['gear'].append(dict(kind='buried', id=f'trades:buried_{ns}', ns=ns, items=[wk.iref(i) for i in what]))
