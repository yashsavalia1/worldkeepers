"""Tools and gadgets, the part of the content language for everything you wear and carry."""
import math, sys
import numpy as np
import paint

wk = sys.modules.get("wk")
KINDS = ('pickaxe', 'axe', 'shovel', 'hoe', 'multi')
COST = {'pickaxe': (4, 2), 'axe': (3, 2), 'shovel': (2, 2), 'hoe': (2, 3), 'multi': (3, 2)}  # metal, sticks
RARITY = ('common', 'fine', 'rare', 'legendary')
__all__ = ['toolset', 'artifact', 'pair', 'odd']  # `import *` in wk.py must not replace the painter's short names


@wk.dsl
def toolset(id, name, style, colors, metal, effect, text, act, pickaxe=None, axe=None, shovel=None, hoe=None, multi=None, tips=None, find='', more=()):
    """A family of tools with one mechanic. effect: a class in gear/Mechanic.java. tips: what it does per tool kind, else text."""
    wk.one(style, wk.STYLES, 'style'); items = []
    for kind, n in (('pickaxe', pickaxe), ('axe', axe), ('shovel', shovel), ('hoe', hoe), ('multi', multi)):
        if not n: continue
        items.append(dict(type=kind, item=wk.cur.add('item', f'{id}_{kind}'), name=n, text=(tips or {}).get(kind, text)))
        m, s = COST[kind]; wk.recipe(f'{id}_{kind}', 1, f'{metal}*{m}', f'minecraft:stick*{s}', *more)
    wk.cur.data['gear'].append(dict(kind='tools', id=f'{wk.cur.ns}:{id}', name=name, style=style, colors=wk.cols(colors), glow=LOOK3[style][3], metal=wk.iref(metal), effect=effect, text=text, act=act, tools=items, find=find))


@wk.dsl
def artifact(id, name, shape, colors, text, up='', rarity='fine', sources={}, find='', act=1, effect=None, slot='charm'):
    """An accessory with levels. sources: signal -> chance ('kill:buried_sun:old_grist': 1 means certain the first time, an eighth of that later). up: what a level adds. find: where from, for people. text: whose it was | what it does."""
    wk.one(rarity, RARITY, 'rarity')
    if len(sources) < 2: wk.err(f'{id}: name at least two sources')
    if not find or not up: wk.err(f'{id} needs find= and up=')
    story, does = text.split(' | '); wk.accessory(id, name, shape, colors, effect=effect or id, text=f'{story} {does}', slot=slot)
    wk.cur.data['gear'].append(dict(kind='artifact', id=f'{wk.cur.ns}:{id}', slot=slot, story=story, does=does, rarity=rarity, sources=sources, find=find, up=up, act=act))


@wk.dsl
def odd(id, name, colors, text, recipe=(), sources={}, find='', act=1):
    """A useful thing with one button. Java: gear/Odds.java. Made by hand from recipe, and falls from sources like an artifact."""
    if not find: wk.err(f'{id} needs find=')
    wk.item_(id, name, 'tool', colors, f'{text} {find}', kind='tool', use=f'{wk.cur.ns}:{id}', stack=1)
    if recipe: wk.recipe(id, 1, *recipe)
    wk.cur.data['gear'].append(dict(kind='odd', id=f'{wk.cur.ns}:{id}', name=name, text=text, sources=sources, find=find, act=act))


@wk.dsl
def pair(id, name, a, b, text, hint):
    """Two accessories worn together. hint is shown on both while only one is worn, text once it works."""
    wk.cur.data['gear'].append(dict(kind='pair', id=f'{wk.cur.ns}:{id}', name=name, a=wk.Ref(a, 'item'), b=wk.Ref(b, 'item'), text=text, hint=hint))


# --- pictures ---------------------------------------------------------------------------------------------------------
P = paint


def curve(a, S, pts, w, k=50, chip=False, T0=0):
    m, t, c = a.stroke(pts, w); P.surf(a, S, m, T0 + t * k, c * 1.41, chip=chip); return m, t, c


def handle(a, S, u0, u1):
    if S.name in ('ember', 'plate', 'state', 'clock', 'tack', 'dream'):  # wood reads better than metal on metal
        m = (a.U >= u0) & (a.U <= u1) & (abs(a.V) <= 1.5); R = S.r[1] if S.name in ('ember', 'plate', 'clock') else P.ramp('#8a6238') if S.name != 'dream' else S.r[1]
        a.fill(m, R, 3); a.put(m & (np.floor(a.U + a.V) % 9 < 1.6), R, 1.8)
    else: P.shaft(a, S, u0, u1, 1.5 if S.name in ('felt', 'bone') else 1)
    P.pommel(a, S, u0 + 1, 1.9)


def tips(a, S, pts):
    """The points of a head in the light of the family."""
    for x, y, dx, dy in pts:
        if S.name in ('ember', 'moon', 'seraph', 'bone'): a.dot(x, y, S.glow, 5), a.dot(x + dx, y + dy, S.glow, 4)
        elif S.name == 'dream': P.star(a, x, y, S.glow, False)
        elif S.name in ('plate', 'state'): a.dot(x, y, S.r[2], 4), a.dot(x + dx, y + dy, S.r[2], 3)


def t_pickaxe(a, S):
    n = S.name; handle(a, S, 3, 46); q = np.linspace(0, 1, 97)
    U = {'plate': 60, 'bone': 66, 'moon': 64, 'dream': 63}.get(n, 62); V = {'bone': 20, 'moon': 22, 'plate': 20, 'seraph': 20}.get(n, 21); E = {'bone': 31, 'moon': 30, 'plate': 38, 'seraph': 30, 'tack': 36}.get(n, 34)
    pts = P.bez(a.P(E, -V), a.P(U, 0), a.P(E, V), 97); k = 1 - abs(2 * q - 1); w = .7 + k ** .6 * {'ember': 3.3, 'dream': 3.2, 'felt': 2.7, 'moon': 1.6, 'plate': 3, 'state': 2.7, 'clock': 2.4, 'bone': 2.9}.get(n, 2.7)
    if n == 'dream': w = w + .5 * abs(np.sin(q * 22))
    if n == 'plate': w = 1.1 + np.floor(k * 4) * .75
    if n == 'moon':
        for off, r in ((0, 5), (-6, 3)):
            p = P.bez(a.P(E + off * .3, -V * (1 + off * .04)), a.P(U + off * 1.7, 0), a.P(E + off * .3, V * (1 + off * .04)), 97); m, *_ = a.stroke(p, .5 + k * (.9 if off else 1.5)); a.fill(m, S.r[0], r - .6)
    else: curve(a, S, pts, w, 90)
    c = a.P(48, 0); e = [(*pts[1], 1, -1 if False else 0), (*pts[-2], 0, -1)]
    if n == 'ember': m, *_ = a.stroke(pts[:9], 1); a.put(m, S.glow, 4); m, *_ = a.stroke(pts[-9:], 1); a.put(m, S.glow, 3.4); a.fill((abs(a.V) <= 3) & (abs(a.U - 47) <= 4.5), S.r[3], 3); a.put((abs(a.V) <= 1) & (abs(a.U - 47) <= 2), S.glow, 4)
    elif n == 'felt':
        for v, f in ((-9, .29), (9, .71)):
            x, y = pts[int(f * 96)]; a.fill(a.disc(x, y, 3.2), S.r[0], 3); a.put(a.disc(x, y, 3.2) & (np.floor(a.X + a.Y) % 3 == 0), S.r[2], 4)
        a.fill((abs(a.V) <= 3) & (abs(a.U - 47) <= 4), S.r[3], 3); a.put((abs(a.V) <= 3) & (abs(a.U - 47) <= 4) & (np.floor(a.U + a.V) % 4 < 2), S.r[0], 3); P.ribbon(a, S, a.P(42, 1), a.P(39, 8), a.P(30, 8), 2, 1.1)
    elif n == 'dream': P.star(a, *c, S.glow); a.fill(a.disc(*a.P(41, 0), 1.6), S.r[2], 3.6)
    elif n == 'bone':
        P.emblem(a, S, c[0], c[1], 4.2)
        for f in (.14, .26, .74, .86):
            i = int(f * 96); x, y = pts[i]; d = np.array(a.P(30, 0)) - (x, y); m, *_ = a.stroke([(x, y), (x + d[0] / np.hypot(*d) * 4.4, y + d[1] / np.hypot(*d) * 4.4)], 1.1, .4); a.fill(m, S.r[0], 4)
    elif n == 'moon': a.fill(a.disc(*a.P(41, 0), 2.6), S.glow, 4); a.dot(*pts[2], S.glow, 5), a.dot(*pts[-3], S.glow, 5)
    elif n == 'plate': a.fill((abs(a.V) <= 3.4) & (abs(a.U - 47) <= 4.4), S.r[3], 3); a.fill((abs(a.V) <= 1.4) & (abs(a.U - 47) <= 2.4), S.r[2], 3.4); [a.dot(*pts[i], S.r[0], 5) for i in (22, 34, 62, 74)]
    elif n == 'seraph': P.feathers(a, S, a.P(45, -3), [(a.P(44, -13), a.P(37, -17))], w=1.5); P.feathers(a, S, a.P(45, 3), [(a.P(44, 13), a.P(37, 17))], w=1.5); a.fill(a.disc(*c, 3.3), S.r[1], 3.4); a.dot(c[0], c[1], S.glow, 5), a.dot(c[0] + 1, c[1] + 1, S.r[1], 1)
    elif n == 'state': P.emblem(a, S, *c, 4.4); [a.dot(*pts[i], S.r[2], 4) for i in (20, 76)]
    elif n == 'clock': P.dial(a, S, *a.P(46, 0), 5.2)
    elif n == 'tack': P.tack(a, S, *a.P(47, 0), 2.1)
    if n in ('dream', 'bone', 'seraph'): tips(a, S, e)


AXE = {  # outline of the blade in (u, v), v < 0 is the lit side
    'ember': ((40, -2), (36, -8), (31, -14), (36, -20), (44, -19), (50, -14), (54, -7), (52, -2)), 'felt': ((40, -2), (36, -10), (33, -16), (40, -19), (47, -17), (52, -10), (52, -2)),
    'plate': ((38, -2), (38, -8), (32, -13), (32, -19), (43, -19), (50, -12), (53, -6), (53, -2)), 'state': ((40, -2), (38, -8), (30, -13), (34, -19), (43, -20), (52, -12), (57, -4), (50, -2)),
    'tack': ((40, -2), (38, -8), (32, -14), (36, -20), (44, -18), (51, -11), (53, -5), (52, -2)), 'clock': ((41, -2), (39, -8), (31, -13), (35, -20), (44, -19), (52, -11), (55, -5), (51, -2))}


def t_axe(a, S):
    n = S.name; handle(a, S, 3, 47 if n != 'seraph' else 45); U, at = a.U, a.P
    a.U = U + 5; a.P = lambda u, v: at(u - 5, v); c = a.P(45, 0)  # the blade sits lower, or its corner leaves the canvas
    if n in ('dream', 'moon', 'bone', 'seraph'):
        x, y = a.P(44, -12)
        if n == 'dream': m = (a.dist(x, y) <= 8.4) & (a.dist(*a.P(50, -1)) > 6.6) | (abs(a.U - 46) <= 3) & (a.V < 0) & (a.V > -7)
        elif n == 'moon': m = (a.dist(x + .5, y - .5) <= 8) & (a.dist(*a.P(47, -5)) > 5.8) & (abs(a.V) < 21)
        elif n == 'bone': m = (abs(a.U - 45) <= 3 + (abs(a.V) - 2) * .52) & (a.V <= 0) & (a.V >= -15 - 2 * (np.floor(a.U / 3) % 2))
        else: m = np.zeros(a.a.shape, bool)
        if n == 'moon': a.fill(m, S.r[0], 3.6); a.put(m & (P.rim(m) > 0), S.glow, 5); a.fill((abs(a.V + 3) < 3.4) & (abs(a.U - 46) < 1.2), S.r[1], 3); a.fill(a.disc(*a.P(46, -8), 1.7), S.glow, 4)
        elif n == 'seraph':
            P.feathers(a, S, a.P(42, 0), [(a.P(31, -9), a.P(28, -17))], S.r[1], 2); P.feathers(a, S, a.P(44, 0), [(a.P(39, -13), a.P(34, -21))], S.r[0], 2.6); P.feathers(a, S, a.P(46, 0), [(a.P(47, -12), a.P(42, -20))], S.r[0], 2.8); P.feathers(a, S, a.P(48, 0), [(a.P(54, -7), a.P(50, -12))], S.r[1], 2)
            a.fill(a.disc(*c, 2.9), S.r[1], 3.4); a.dot(*c, S.glow, 5)
        else: P.surf(a, S, m, a.U, a.V + 9)
        if n == 'dream': P.star(a, *a.P(47, -4), S.glow); a.fill(a.disc(*a.P(46, 3), 1.8), S.r[2], 3.4)
        if n == 'bone': a.put(m & (a.V < -13), S.r[0], 5); a.fill((abs(a.V) <= 3) & (abs(a.U - 45) <= 3.4), S.r[1], 3); a.put((abs(a.V) <= 3) & (abs(a.U - 45) <= 3.4) & (np.floor(a.U) % 2 == 0), S.r[1], 1.6); P.emblem(a, S, *a.P(45, -9), 2.6)
        return
    m = a.poly([a.P(*p) for p in AXE.get(n, AXE['tack'])]); P.surf(a, S, m, a.U + 20, a.V + 10, cut=62 if n == 'tack' else None, chip=False)
    edge = m & ~P.erode(m) & (a.V < -11 + (a.U - 40) * .2)
    a.put(edge, S.glow if n == 'ember' else S.r[0] if n != 'felt' else S.r[3], 4.6)
    if n == 'ember': a.fill((abs(a.V) <= 3) & (abs(a.U - 47) <= 4.6), S.r[3], 3); a.put((abs(a.V) <= 1) & (abs(a.U - 47) <= 2), S.glow, 4); a.fill((a.V > 2) & (a.V < 7) & (abs(a.U - 47) <= 3), S.r[0], 3)
    elif n == 'felt': a.fill((abs(a.V) <= 3) & (abs(a.U - 46) <= 5), S.r[3], 3); a.put((abs(a.V) <= 3) & (abs(a.U - 46) <= 5) & (np.floor(a.U + a.V) % 4 < 2), S.r[0], 3); P.ribbon(a, S, a.P(42, 1), a.P(40, 9), a.P(31, 9), 2, 1.2)
    elif n == 'plate': a.fill((abs(a.V) <= 3) & (abs(a.U - 46) <= 5), S.r[3], 3); P.flag(a, S, *a.P(44, 4), 7, 4)
    elif n == 'state': a.fill(a.disc(*a.P(47, -1), 3), S.r[0], 3.4); a.fill(a.disc(*a.P(47, -1), 1.4), S.r[2], 3.6); a.fill((a.V > 2) & (a.V < 8) & (abs(a.U - 47) <= 4 - (a.V - 2) * .6), S.r[0], 3.4)
    elif n == 'clock': P.dial(a, S, *a.P(47, -1), 4.4)
    elif n == 'tack': P.tack(a, S, *a.P(46, 0), 2)


def t_shovel(a, S):
    n = S.name; handle(a, S, 3, 40); t = (a.U - 37) / 24
    half = {'plate': np.where(t < .7, 7, 7 - (t - .7) * 20), 'dream': 7.4 * np.sqrt(np.clip(1 - ((t - .5) / .52) ** 2, 0, 1)), 'bone': np.interp(t, [0, .1, .55, .9, 1], [4, 7.4, 6.4, 6.4, 3]), 'moon': 8 * np.sqrt(np.clip(1 - ((t - .5) / .5) ** 2, 0, 1)),
            'seraph': np.interp(t, [0, .3, .8, 1], [2, 4, 8, 6.4]), 'state': np.interp(t, [0, .06, .7, .86, 1], [4, 6.6, 6.6, 4.6, .4]), 'felt': np.interp(t, [0, .2, .7, 1], [4, 7, 6.6, 3])}.get(n, np.interp(t, [0, .08, .55, 1], [3.4, 6.8, 6.4, .6]))
    m = (t >= 0) & (t <= 1) & (abs(a.V) <= half) & (abs(a.V) <= 61 - a.U)
    if n == 'moon':
        a.fill(m, S.r[0], 3.4); inner = P.erode(m, 1) & (a.dist(*a.P(52, 2)) < 4.8); a.fill(m & (a.dist(*a.P(50, 0)) < 2.6), S.glow, 4); a.put(m & (P.rim(m) > 0), S.glow, 5)
    else: P.surf(a, S, m, a.U, a.V, chip=False)
    if n == 'ember': a.put(m & ~P.erode(m) & (a.U > 48), S.glow, 4); a.fill((abs(a.V) <= 2.6) & (abs(a.U - 38) <= 2.6), S.r[3], 3)
    elif n == 'felt': P.ribbon(a, S, a.P(37, 1), a.P(34, 9), a.P(26, 8), 2, 1.1); a.put(m & ~P.erode(m), S.r[3], np.where(a.V < 0, 4, 2.4))
    elif n == 'dream': P.star(a, *a.P(49, 0), S.glow); a.fill(a.disc(*a.P(37, 0), 1.8), S.r[2], 3.6)
    elif n == 'bone': [a.fill((abs(a.V - v) <= .9) & (a.U > 40) & (a.U < 53), S.r[0], 4.4) for v in (0,)]; a.fill((abs(a.V) <= 2.4) & (abs(a.U - 37) <= 2.4), S.r[1], 3)
    elif n == 'plate': a.fill((abs(a.V) <= 2.4) & (a.U > 38) & (a.U < 48), S.r[3], 3); P.flag(a, S, *a.P(34, 2), 6, 4)
    elif n == 'seraph': a.fill(a.disc(*a.P(38, 0), 2.6), S.r[1], 3.4); a.put(m & (abs(a.V) < .8) & (a.U > 42) & (a.U < 56), S.r[1], 4)
    elif n == 'state': P.emblem(a, S, *a.P(47, 0), 3.8)
    elif n == 'clock': P.dial(a, S, *a.P(45, 0), 4.2)
    elif n == 'tack': P.tack(a, S, *a.P(41, 0), 1.8)


def t_multi(a, S):
    """Pick on one side, axe on the other, a spade on top."""
    handle(a, S, 3, 50); pts = P.bez(a.P(30, 19), a.P(50, 14), a.P(48, 0), 60); curve(a, S, pts, np.interp(np.linspace(0, 1, 60), [0, 1], [.8, 3]), 40)
    m = a.poly([a.P(*p) for p in ((42, -1), (37, -8), (33, -14), (39, -18), (47, -14), (51, -7), (50, -1))]); P.surf(a, S, m, a.U + 20, a.V + 10, chip=False); a.put(m & ~P.erode(m) & (a.V < -11), S.r[0], 5)
    m = (a.U > 48) & (a.U < 60) & (abs(a.V) <= np.interp(a.U, [48, 52, 60], [2, 4.6, .8])); P.surf(a, S, m, a.U, a.V, chip=False); P.emblem(a, S, *a.P(45, 0), 3.6)


def t_hoe(a, S):
    n = S.name; handle(a, S, 3, 50); pts = P.bez(a.P(48, 3), a.P(54, -8), a.P(34, -20), 60)
    curve(a, S, pts, np.interp(np.linspace(0, 1, 60), [0, .4, 1], [1.6, 2.6, .8]), 40)
    if n == 'felt': P.ribbon(a, S, a.P(46, 1), a.P(42, 9), a.P(33, 8), 2, 1.1)
    elif n == 'bone': P.emblem(a, S, *a.P(49, 0), 3)
    elif n == 'seraph': a.fill(a.disc(*a.P(49, 0), 2.6), S.r[1], 3.4)
    else: a.fill(a.disc(*a.P(49, 0), 2), S.r[2], 3.4)


def tool(kind, style, colors, seed=0):
    a, S = P.Art(32), P.Style(style, colors, seed); globals()['t_' + kind](a, S); return a.outline().img()


# Pictures of 16x16 in letters: a to e is the first colour from dark to light, A to E the second, # is the outline.
GEMS = {
    'tack_ring': ('.EDC.', 'EEDCB', '.DCB.', '..C..', '.....'), 'miners_ring': ('.C.C.', 'CDBDC', '.BEB.', 'CDBDC', '.....'), 'runners_ring': ('E....', 'EE.D.', 'EEEDD', '.EEDC', '.....'),
    'cinder_ring': ('..D..', '.DE..', '.DED.', '.CEDC', '..CC.'), 'rime_ring': ('E.E.E', '.EDE.', 'EDEDE', '.EDE.', '.....'), 'root_ring': ('.DD..', 'DED.D', '.CDED', '..CD.', '..C..'),
    'glass_ring': ('..E..', '.EED.', 'EEDDC', '.DDC.', '..C..'), 'gamblers_ring': ('EEEEE', 'EAEAE', 'EEAEE', 'EAEAE', '.EEE.'), 'last_signature': ('CDDDC', 'DAADD', 'DDAAD', 'DADDC', 'CDDC.'),
    'echo_locket': ('.dedc..', 'deeEdc.', 'eEBEEdc', 'dEBBEdb', 'dEEEEcb', '.dcccb.', '..cbb..'), 'second_sunrise': ('d..e..d', '.dede..', '..eEe.d', 'eeEEEee', 'DDDDDDD', 'CCCCCCC', '.BBBBB.'), 'kings_yawn': ('.EDEDE.', '.DDDDD.', 'dddddd.', 'dadadc.', 'ddddcc.', 'daaacc.', '.dccc..'),
    'giants_tooth': ('.deedc.', 'deeeedc', 'deeeddc', 'ddeddcc', 'dd.d.cb', 'dc...cb', '.c...b.'), 'moonfall': ('..edd..', '.ee..E.', 'ee..E..', 'ed.....', 'edd...c', '.eddcc.', '..dcc..'), 'last_note': ('...d...', '..ded..', '..edc..', '.deddc.', '.deddc.', 'eeddccb', '...E...'),
    'tool_belt': ('.EEE.', 'E.C.E', '..C..', '..B..', '..B..'), 'lantern_belt': ('.BBB.', 'BDEDB', 'BEEEB', 'BDEDB', '.BBB.'), 'climbers_belt': ('.EEE.', 'E...D', 'E..D.', 'D...D', '.DDD.'), 'magnet_belt': ('DD.DD', 'DD.DD', 'CC.CC', 'CCCCC', '.CCC.'), 'powder_belt': ('...E.', '..D..', '.CDD.', 'CDDDC', '.CCC.'), 'bartenders_belt': ('..E..', '.DED.', 'DEEDC', 'DDDCC', '.CCC.'),
    'grapple_rod': ('..........cc..', '........ccDb..', '.......cc..D..', '......cc...D..', '.....cb....D..', '....cc.....D..', '...cc....E.E..', '..eD.....EEE..', '..DDe.....D...', '.cc.E.........', 'cc............', 'c.............'),
    'tailors_shears': ('...........ee.', '..........eed.', '.........eed..', '........eed...', 'eeeeeeeEed....', 'ddddddddEd....', '......cdd.....', '.....CC.DD....', '....C..CD.D...', '....C..CD.D...', '.....CC..D....'),
    'long_eye': ('.........BB...', '........BEEB..', '.......cBEEB..', '......ccdBB...', '.....ccdd.....', '....BBdd......', '...cBBd.......', '..ccdB........', '.BBdd.........', 'BEBd..........', 'BBB...........'),
    'regret_compass': ('....ccccc.....', '..ccDDDDDcc...', '.cDDDEDDDDDc..', '.cDDDEDDDDDc..', 'cDDDaaaDDDDDc.', 'cDEEaEaDDDDDc.', 'cDDDaaaDDDDDc.', '.cDDDDaDDDDc..', '.cDDDDDaDDDc..', '..ccDDDDacc...', '....ccccc.....'),
    'whetstone': ('..............', '......eeedd...', '...eeeeddddc..', 'eeeeedddddccb.', 'dEEEddddccccb.', 'ddddEEdccccb..', '.dddddcccbb...', '..cccccbb.....', '..DDDDDDDDD...', '..CCCCCCCCC...'),
    'sewing_kit': ('...........E..', '....ccc...E...', '..DDDDDDDE....', '..DeeeeeE.....', '..DdddEd......', '..DeeEee......', '..DdEddd......', '..DEeeee......', '..EdddddD.....', '.EDDDDDDD.....', 'E...ccc.......'),
    'everlasting_match': ('.........E....', '........EE....', '........EDE...', '.......EDDE...', '.......DEDC...', '........DD....', '.......aa.....', '......ee......', '.....ed.......', '....ed........', '...ed.........', '..ed..........'),
    'bottomless_bucket': ('...ddddddd....', '..d.......d...', '..d.......d...', '.eeeeeeeeeee..', '.eAAAAAAAAAd..', '.eEAAAAAAAEd..', '..eeEEEEEdd...', '..eddddddcc...', '..eedddddcc...', '...edddddc....', '...eedddcc....', '....ccccc.....'),
    'concertina': ('.cc.......cc..', '.cEc.e.e.cEc..', '.cDcedededcDc.', '.cEcedededcEc.', '.cDcedededcDc.', '.cEcedededcEc.', '.cDcedededcDc.', '.cEcedededcEc.', '.cDc.d.d.cDc..', '.cc.......cc..'),
    'egg_timer': ('.....eee......', '....eeeed.....', '...eeeeedd....', '...eeeeedd....', '..EEEEEEEEE...', '..EaEEaEEaE...', '..DDDDaDDDD...', '..eeedadddc...', '..eeddddddc...', '...dddddcc....', '....ccccc.....'),
    'thorn_ring': ('E.E.E', '.DED.', 'EDEDE', '.DED.', '..D..'), 'storm_ring': ('..EE.', '.EE..', 'EEEE.', '..EE.', '..E..'), 'lonely_ring': ('.....', '..E..', '.EDE.', '..E..', '.....'), 'company_ring': ('EE.EE', 'EDEDE', 'EDDDE', '.EDE.', '..E..'),
    'nameless_locket': ('.ee.ed.', 'eeeeedd', 'eeEEddd', 'eEEEEdc', '.edddc.', '..edc..', '...c...'), 'slipped_second': ('CCCCCCC', '.eEEEc.', '..eEc..', '...E...', '..eEc..', '.eEEEc.', 'CCCCCCC'),
    'bandolier': ('E.E.E', 'D.D.D', 'C.C.C', 'C.C.C', '.....'), 'harness': ('.EEE.', 'E..CE', 'E..D.', 'E..CE', '.EEE.'),
    'good_stone': ('....eeeee...', '..eeeedddd..', '.eeeeddddddc', '.EEEddEEEddc', 'eEaEddEaEddc', 'eEEEddEEEdcc', 'eeddddddddcc', 'eddaaaaddccc', '.dddddddcccb', '..cccccccbb.'),
    'chattering_teeth': ('.CCCCCCCCC..', 'CeeeeeeeeeC.', 'CeEeEeEeEeC.', 'C.........CD', '...........D', 'C.........CD', 'CeEeEeEeEeC.', 'CeeeeeeeeeC.', '.CCCCCCCCC..', '..D.....D...', '.DD....DD...'),
    'loose_spring': ('....eedd....', '...ed..cc...', '....ddcc....', '...cc..dd...', '...ed..cc...', '....ddcc....', '...cc..dd...', '...ed..cc...', '....ddcc....', '...cc..dd...', '...edddcc...', '.....bb.....'),
    'rubber_duck': ('....eeed....', '...eeeedd...', '...e#eedd...', '.DDDeeedd...', '.CCDeeddd...', '....eedd..d.', '..eeeeeddddd', '.eeeeeeddddc', '.eeedddeeddc', '.deeeeedddcc', '..ddddddccc.', '...cccccc...'),
    'snail_house': ('...eeeee....', '..eedddde...', '.eed#####d..', '.ed#eeedd#d.', '.ed#ed#dd#d.', '.dd#e#dd#dd.', '.dd#ddd#ddc.', '..dd###dddcC', '...dddddccDD', '....ccccCDDD', '..DDDDDDDDD.', '.CCCCCCCCC..'),
    'tiny_trumpet': ('.........ee.', '........eedd', '.e.e.e.eeddd', '.d.d.d.eeddd', 'EEeeeeeeeddd', 'EEdddddddddc', '...e...d.ddc', '...d...c..cc', '...dddcc...c', '............'),
    'paper_crown': ('.e....e....e', '.D....D....D', '.ed..eed..ed', '.eed.eed.edd', '.eedeeeddddd', '.eeeeeeddddd', '.eDeeeDdddDc', '.eeeeedddddc', '.CDCDCDCDCDC', '.ddddddccccc'),
    'lucky_receipt': ('..eeeeeee...', '..eCCCCCe...', '..eeeeeee...', '..eBBBeBe...', '..eeeeeee...', '..eBBeeBe...', '..eeDeDee...', '..eDDDDDe...', '..eeDDDee...', '..eeeCeee...', '..deeeeed...', '..d.d.d.d...'),
}
RING = ('................',) * 5 + ('......dc........', '....eddccb......', '....e....b......', '...ed....cb.....', '...e......b.....', '...ed....cb.....', '....d....c......', '....ddccbb......', '......cb........', '................', '................')
RING = tuple('.' + r[:15] for r in RING)
CHAIN = ('...d......d.....', '..c........c....', '..d........d....', '..c........c....', '...d......d.....', '....c....c......', '.....d..d.......')
BELT = ('................', '...cccccccc.....', '.cb........cc...', 'cb..........bc..', 'c............c..', 'dc..........cd..', 'eddc......ccddd.', '.eedddddddddde..', '...eeeeeeeee....')

def put(im, rows, colors, x0, y0):
    from PIL import ImageColor
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == '.' or not (0 <= x + x0 < 16 and 0 <= y + y0 < 16): continue
            if c == '#': im.putpixel((x + x0, y + y0), (32, 26, 34, 255)); continue
            k = (.38, .58, .78, 1, 1.32)['abcde'.index(c.lower())]; rgb = ImageColor.getrgb(colors[1 if c.isupper() else 0])
            im.putpixel((x + x0, y + y0), tuple(int(min(255, v * k + (28 if k > 1 else 0))) for v in rgb) + (255,))


def rim(im):
    """A dark line around everything, so that it reads on every background."""
    out = im.copy()
    for y in range(16):
        for x in range(16):
            if im.getpixel((x, y))[3] == 0 and any(0 <= x + i < 16 and 0 <= y + j < 16 and im.getpixel((x + i, y + j))[3] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))): out.putpixel((x, y), (32, 26, 34, 255))
    return out


def icon(name, slot, colors):
    from PIL import Image
    im = Image.new('RGBA', (16, 16)); g = GEMS[name]; base = colors
    if slot == 'ring': put(im, RING, base, 0, 0); put(im, [r for r in g], colors, 5, 1)
    elif slot == 'amulet': put(im, CHAIN, ['#d8b04a'], 1, 0); put(im, g, colors, 4, 7)
    elif slot == 'belt': put(im, BELT, base, 1, 2); put(im, g, colors, 5, 8)
    else: put(im, g, colors, 2, 2)
    return rim(im)


def place(slot):
    """The empty place in the inventory, a quiet shadow of what goes there."""
    from PIL import Image
    shape = {'ring': 'glass_ring', 'amulet': 'moonfall', 'belt': 'climbers_belt'}.get(slot); im = icon(shape, slot, ['#808080', '#808080']) if shape else paint.item(slot, ['#808080']).convert('RGBA') if slot in ('glider', 'hook') else None
    if not im: im = Image.new('RGBA', (16, 16)); put(im, ('....ee....', '...e..e...', '....ee....', '..eeddcc..', '.eeddddcc.', '.eddddddc.', '.eddddccc.', '..ddddcc..', '...cccc...'), ['#808080'], 3, 3); im = rim(im)
    out = Image.new('RGBA', (16, 16), (139, 139, 139, 255))  # Trinkets draws empty places without blending
    for y in range(16):
        for x in range(16):
            r, _, _, a = im.getpixel((x, y))
            if a: out.putpixel((x, y), (85, 85, 85, 255) if r < 60 else (108, 108, 108, 255) if r < 125 else (122, 122, 122, 255))
    return out


BUD = (('................',) * 11 + ('.....e..........', '....eed....e....', '....edc...eed...', '...eeddc..edc...', '...edddcc.ddcc..'),
       ('................',) * 7 + ('......ee........', '.....eedd..e....', '......edc..ed...', '..e...edc.eedd..', '.eed..edc..dc...', '..ed.eedc..dc...', '..eddeddcceddc..', '...eddddccddc...', '....dddccccc....'),
       ('................',) * 3 + ('......EE........', '.....EEDD.......', '.....EDDC..E....', '..E...DC..EDD...', '.EDD.eedc.DDC...', '.DDC..edc..dc...', '..ed..edc.edc...', '..eed.edceedc...', '...eddeddcdc....', '....eddddcdc....', '...eeddddccdc...', '...edddddcccc...', '....dddccccc....'))


# --- in the hand ------------------------------------------------------------------------------------------------------
LOOK3 = {  # head, its pattern, edge, trim, shaft, its pattern
    'clock': ('#b08d4c', 'metal', '#e6c87a', '#f4f1e8', '#6a4630', 'wood'), 'tack': ('#c5d0d9', 'metal', '#eef4f8', '#f2b632', '#d9b77e', 'wood'), 'ember': ('#4b3a3a', 'metal', '#ff8a2b', '#ffc24a', '#3a2a26', 'wood'), 'felt': ('#a8442f', 'cloth', '#ede6d3', '#ede6d3', '#b98b4e', 'wood'),
    'dream': ('#7c8fd0', 'cloth', '#a9b8ec', '#f3d98b', '#b7a3cf', 'cloth'), 'bone': ('#e6dcc3', 'plain', '#fbf5e4', '#9c4a2f', '#d2c4a2', 'plain'), 'moon': ('#dfe3ee', 'metal', '#ffffff', '#8fb7ff', '#5c6672', 'metal'), 'plate': ('#c3c8cc', 'metal', '#e6e9eb', '#e8762c', '#2b2a2d', 'metal'),
    'seraph': ('#f3ecdd', 'plain', '#ffffff', '#e7b84a', '#e7b84a', 'metal'), 'state': ('#2f5a46', 'cloth', '#d8bd7a', '#d8bd7a', '#6b2a3a', 'wood')}


def shaft3(n, B):
    _, _, _, trim, w, wp = LOOK3[n]; out = [B((-1, -10, -1), (2, 33, 2), w, wp)]
    if n == 'bone': out += [B((-1.6, y, -1.6), (3.2, 2, 3.2), '#e6dcc3') for y in (-11, 1, 11)] + [B((-1.3, y, -1.3), (2.6, 1, 2.6), trim, 'cloth') for y in (-6, -4, -2)]
    elif n == 'moon': out = [B((-.6 if i % 2 else -1.2, -10 + i * 3.6, -1.2 if i % 2 else -.6), (1.2 if i % 2 else 2.4, 4.4, 2.4 if i % 2 else 1.2), w, wp) for i in range(8)] + [B((-1.4, -12, -1.4), (2.8, 2.4, 2.8), trim, glow=True)]
    elif n == 'seraph': out = [B((-.8, -10, -.8), (1.6, 33, 1.6), w, wp), B((-1.6, -12, -1.6), (3.2, 2.4, 3.2), '#bfd7e6', glow=True), *[B((-1.3, y, -1.3), (2.6, .8, 2.6), '#f3ecdd') for y in (-7, 0, 14)]]
    else: out += [B((-1.5, -11.5, -1.5), (3, 2, 3), trim if n != 'felt' else '#a8442f', glow=n == 'ember'), B((-1.35, -6, -1.35), (2.7, 6, 2.7), {'ember': '#5a3a30', 'plate': '#e8762c', 'state': '#d8bd7a', 'dream': '#7c8fd0'}.get(n, '#4a3226'), 'cloth')]
    return out


def heart3(n, B, y):
    """What sits where the head meets the shaft."""
    m, mp, edge, trim, w, wp = LOOK3[n]
    if n == 'clock': return [B((-3, y - 3, -2), (6, 6, 4), m, mp), B((-2.2, y - 2.2, -2.5), (4.4, 4.4, 5), trim), B((-.3, y - .3, -2.8), (.6, 2.2, 5.6), '#2a2a2a'), B((-.3, y - .3, -2.8), (1.8, .6, 5.6), '#c4342b')]
    if n == 'tack': return [B((-2, y - 2, -2), (4, 4, 4), m, mp), B((-2.4, y + 2, -2.4), (4.8, 1.2, 4.8), trim), B((-1.3, y + 3.2, -1.3), (2.6, 1.6, 2.6), trim)]
    if n == 'ember': return [B((-2.4, y - 2.6, -2), (4.8, 5.2, 4), m, mp), B((-1.2, y - 1.4, -2.4), (2.4, 2.8, 4.8), trim, glow=True), B((-.6, y + 2.6, -.6), (1.2, 2, 1.2), edge, glow=True)]
    if n == 'felt': return [B((-2.4, y - 2.4, -2.2), (4.8, 4.8, 4.4), '#8a3424', 'cloth'), B((-2.7, y - .5, -2.5), (5.4, 1, 5), edge), B((1.6, y - 9, 1.4), (1.6, 7, .6), edge, 'cloth'), B((1.8, y - 10.6, 1.4), (1.2, 1.6, .6), m, 'cloth')]
    if n == 'dream': return [B((-2.6, y - 2.6, -2.4), (5.2, 5.2, 4.8), m, mp), B((-1.4, y - 1.4, -2.9), (2.8, 2.8, 5.8), trim, glow=True, turn=('z', 45))]
    if n == 'bone': return [B((-2.6, y - 2.6, -2.2), (5.2, 5.2, 4.4), m), B((-1.8, y - .6, -2.5), (1.2, 1.4, .5), '#2a2420'), B((.6, y - .6, -2.5), (1.2, 1.4, .5), '#2a2420'), *[B((-1.4 + i * 1.1, y - 2.4, -2.5), (.6, 1, .5), edge) for i in range(3)]]
    if n == 'moon': return [B((-1.6, y - 1.6, -1.6), (3.2, 3.2, 3.2), trim, glow=True), B((-2.2, y - .4, -2.2), (4.4, .8, 4.4), w, wp)]
    if n == 'plate': return [B((-2.6, y - 2.6, -2.2), (5.2, 5.2, 4.4), '#2b2a2d', 'metal'), B((-1.6, y - 1.6, -2.6), (3.2, 3.2, 5.2), trim), B((1, y - 8, 1), (.6, 6, .6), '#c3c8cc', 'metal'), B((1.6, y - 6.4, 1.1), (4, 3, .3), trim, 'cloth')]
    if n == 'seraph': return [B((-2, y - 2, -1.6), (4, 4, 3.2), trim, 'metal'), B((-1.2, y - .8, -2), (2.4, 1.6, 4), '#bfd7e6', glow=True), B((-3.4, y + 3.4, -.4), (6.8, .7, .8), trim, glow=True)]
    return [B((-2.4, y - 2.4, -2), (4.8, 4.8, 4), trim, 'metal'), B((-1.5, y - 1.5, -2.5), (3, 3, 5), '#6b2a3a'), B((-.6, y - .6, -2.8), (1.2, 1.2, 5.6), trim, 'metal')]


def pickaxe3(n, B):
    m, mp, edge, trim, *_ = LOOK3[n]; out = []; y = 22; th = {'dream': 3, 'felt': 2.6, 'moon': 1, 'plate': 2.6, 'seraph': 1.2}.get(n, 2)
    drop = {'bone': (0, .8, 2.6, 5.2, 8.4), 'plate': (0, 0, 2.6, 2.6, 5.2), 'seraph': (0, -.6, .2, 2, 5), 'moon': (0, .6, 2, 4.4, 7.6)}.get(n, (0, .4, 1.6, 3.6, 6.2)); high = {'moon': (1.4,) * 5, 'plate': (4.4, 4.4, 3.4, 3.4, 2.2), 'bone': (4, 3.8, 3.2, 2.6, 1.8), 'dream': (4.4, 4.4, 3.8, 3, 2)}.get(n, (3.8, 3.4, 3, 2.4, 1.6))
    for s in (-1, 1):
        for i in range(5):
            x, w = 2 + i * 2.6, 3; tip = i == 4; bx = x if s > 0 else -x - w; g = tip and n in ('ember', 'moon')
            out.append(B((bx, y + 1.9 - high[i] - drop[i] + (1 if n == 'moon' else 0), -th / 2 + i * .08), (w, high[i], th - i * .16), edge if tip else m, 'plain' if tip else mp, glow=g))
            if n == 'moon' and i < 4: out.append(B((bx, y - 2.4 - drop[i] * .7, -.4), (w, 1, .8), trim, glow=True))
            if n == 'ember' and i in (1, 3): out.append(B((bx + 1, y - 1.2 - drop[i], -th / 2 - .2), (.7, 2.2, th + .4), trim, glow=True))
            if n == 'bone' and i in (1, 2, 3): out.append(B((bx + .8, y + .3 - high[i] - drop[i], -.5), (1.2, 1.8, 1), edge))
            if n == 'felt' and i in (1, 3): out.append(B((bx + .9, y + 1.6 - high[i] - drop[i], -th / 2 - .25), (.6, high[i] + .6, th + .5), edge))
            if n == 'seraph' and i in (1, 2, 3): out.append(B((bx - s * .4, y - 2.8 - drop[i] - i * .8, -.35), (2.2, 3.4, .7), m)); out.append(B((bx + 1, y + 1.6 - drop[i], -.7), (1.6, .7, 1.4), trim, 'metal'))
            if n == 'state' and i in (0, 1, 2): out.append(B((bx, y + 1.7 - drop[i], -th / 2 - .2), (w, .8, th + .4), trim, 'metal'))
            if n in ('clock', 'plate', 'tack') and i in (1, 3): out.append(B((bx + 1, y + .6 - high[i] / 2 - drop[i] + .6, -th / 2 - .3), (.9, .9, th + .6), trim if n != 'plate' else '#2b2a2d', 'metal'))
    return out + heart3(n, B, y)


def axe3(n, B):
    m, mp, edge, trim, *_ = LOOK3[n]; y = 21; hot = n in ('ember', 'moon')
    if n == 'seraph': out = [B((2 + i * .4, y - 5 + i * 2.6, -.5 + i * .12), (7.5 - abs(i - 1.6) * 1.1, 2.4, 1 - i * .1), edge if i % 2 else m) for i in range(5)] + [B((1.4, y - 4, -.9), (1.6, 11, 1.8), trim, 'metal')]
    elif n in ('dream', 'moon'):
        rows = [(-7, 6, 3), (-5, 7.4, 2.6), (-2.4, 8.6, 2.2), (.2, 8.6, 2.2), (2.8, 7.4, 2.6), (5, 6, 3)]; t = 3 if n == 'dream' else 1
        out = [B((x - (2 if n == 'dream' else 0), y + v, -t / 2), (w + (1.4 if n == 'dream' else 0), 2.7, t), m, mp) for v, x, w in rows] + [B((1, y - 1.4, -t / 2 + .2), (6, 2.8, t - .4), trim if n == 'moon' else m, glow=n == 'moon')]
        out += [B((x + w, y + v + .3, -.3), (.6, 2.1, .6), edge, glow=hot) for v, x, w in rows] if n == 'moon' else [B((7.4, y - .6, -1.9), (1.8, 1.8, 3.8), trim, glow=True, turn=('z', 45))]
    else:
        top = {'state': 7.5, 'bone': 7}.get(n, 6); low = {'plate': -6, 'bone': -4}.get(n, -7); t = {'felt': 2.4, 'plate': 2.2}.get(n, 1.8)
        out = [B((1.6, y - 2.4, -t / 2), (2.6, 5, t), m, mp), B((4, y - 4.6 if n != 'plate' else y - 5.6, -t / 2 + .1), (2.6, 9.4, t - .2), m, mp), B((6.4, y + low + .6, -t / 2 + .25), (2.2, top - low - 1.2, t - .5), m, mp), B((8.4, y + low, -.35), (1.2, top - low, .7), edge, glow=hot)]
        if n == 'bone': out += [B((9.4, y + low + .6 + i * 2.4, -.3), (1.2, 1.3, .6), edge) for i in range(5)]
        if n == 'ember': out += [B((5, y - 3 + i * 3, -t / 2 - .2), (2.8, .7, t + .4), trim, glow=True) for i in range(3)]
        if n == 'felt': out += [B((5, y - 4, -t / 2 - .2), (.7, 8.4, t + .4), edge)]
        if n in ('clock', 'plate', 'state', 'tack'): out += [B((5, y - 3 + i * 5, -t / 2 - .2), (1.1, 1.1, t + .4), trim if n != 'plate' else '#2b2a2d', 'metal') for i in range(2)]
        out += [B((-4.4, y - 1.6, -1.2), (2.6, 3.4, 2.4), m if n != 'state' else trim, mp)]
    return out + heart3(n, B, y)


def shovel3(n, B):
    m, mp, edge, trim, *_ = LOOK3[n]; y = 20; t = {'dream': 2.6, 'felt': 2, 'moon': .8, 'seraph': 1}.get(n, 1.4); hot = n in ('ember', 'moon')
    w = {'dream': (6, 8, 8, 6, 3), 'moon': (5, 8, 8, 6, 3), 'seraph': (3, 5, 7, 9, 7), 'plate': (8, 8, 8, 8, 8), 'bone': (7, 8, 7, 7, 6), 'state': (8, 8, 8, 6, 3)}.get(n, (6, 8, 8, 7, 4))
    out = [B((-k / 2, y + 3 + i * 2.6, -t / 2 - i * .12), (k, 2.7, t), m, mp) for i, k in enumerate(w)] + [B((-w[4] / 2 + .3, y + 16, -t / 2 - .5), (w[4] - .6, 1.2, t * .7), edge, glow=hot)]
    if n == 'seraph': out += [B((-.6, y + 3, -.9), (1.2, 12, 1.8), trim, 'metal'), *[B((s * 3 - .3, y + 8, -.75), (.6, 7, 1.5), edge) for s in (-1, 1)]]
    elif n == 'moon': out += [B((-1.6, y + 8, -.9), (3.2, 3.2, 1.4), trim, glow=True)]
    elif n == 'bone': out += [B((x, y + 5, -t / 2 - .7), (.9, 9, .8), edge) for x in (-2.6, -.45, 1.7)]
    else: out += [B((s * (w[1] / 2) - .5, y + 4.5, -t / 2 - .7), (1, 8, t + .9), edge if n != 'ember' else trim, glow=n == 'ember') for s in (-1, 1)] + [B((-.6, y + 4, -t / 2 - .5), (1.2, 6, t + .6), trim if n != 'ember' else m, mp)]
    return out + heart3(n, B, y)


def hoe3(n, B):
    m, mp, edge, trim, *_ = LOOK3[n]; y = 22; hot = n in ('ember', 'moon')
    return [B((1.4, y - 1.4, -1), (5, 2.4, 2), m, mp), B((6, y - 3.4, -1.6), (2, 4.2, 3.2), m, mp), B((7, y - 7, -2.6), (1.4, 5, 5.2), m, mp), B((7.6, y - 8.4, -2.8), (.8, 2, 5.6), edge, glow=hot)] + heart3(n, B, y)


def multi3(n, B):
    pick = [b for b in pickaxe3(n, B) if b['o'][0] < -4]
    return pick + axe3(n, B) + [B((-2.4 + i * .5, 26 + i * 2.4, -.6), (4.8 - i, 2.5, 1.2), LOOK3[n][0] if i < 3 else LOOK3[n][2]) for i in range(4)]


def boxes(kind, n):
    import model
    return shaft3(n, model.B) + globals()[kind + '3'](n, model.B)


def emit(d, thing, tex, js, lang):
    """Called once per world with its finished data. thing(id, name, image, parent) makes an item with a flat picture."""
    import zlib, model
    from PIL import Image
    worn = {a['id']: a for a in d['accessories']}
    for g in d.get('gear', []):
        q = g['id'].split(':')[1]
        if g['kind'] == 'tools':
            for t in g['tools']:
                n = t['item'].split(':')[1]; ns = t['item'].split(':')[0]; look = wk.cur.look[t['item']] = boxes(t['type'], g['style'])
                img, m = model.hand_item(f'{ns}:item/{n}', look, 'scythe' if t['type'] == 'axe' else 'hammer', print); tex(f'item/{n}', img); js(f'models/item/{n}', m); lang[f'item.{ns}.{n}'] = t['name']
                # The client shows this one wherever it lies flat: in the inventory, on the ground, in a frame.
                tex(f'item/flat/{n}', tool(t['type'], g['style'], g['colors'], zlib.crc32(t['item'].encode()) % 100000)); js(f'models/item/flat/{n}', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{ns}:item/flat/{n}'}})
        elif g['kind'] == 'odd': o = next(i for i in d['items'] if i['id'] == g['id']); im = Image.new('RGBA', (16, 16)); put(im, GEMS[q], o['colors'], 1, 1); thing(g['id'], o['name'], rim(im))
        elif g['kind'] == 'artifact' and q in GEMS: thing(g['id'], worn[g['id']]['name'], icon(q, g['slot'], worn[g['id']]['colors']))
    if not any(g['id'] == 'toolbox:giantiron' for g in d.get('gear', [])): return
    for s in ('ring', 'amulet', 'belt', 'charm', 'glider', 'hook'): tex(f'gui/slots/{s}', place(s))
    for g, s in (('amulet', 'amulet'), ('ring', 'ring'), ('ring2', 'ring'), ('belt', 'belt'), ('charm', 'charm'), ('charm2', 'charm'), ('charm3', 'charm'), ('glider', 'glider'), ('hook', 'hook')): lang[f'trinkets.slot.{g}.{s}'] = s.capitalize()
    for i, rows in enumerate(BUD):
        im = Image.new('RGBA', (16, 16)); put(im, rows, ['#dccfb0', '#f0a03c'], 0, 0); tex(f'block/marrow_bud_{i}', im)
        js(f'models/block/marrow_bud_{i}', {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout', 'textures': {'cross': f'toolbox:block/marrow_bud_{i}'}})
    js('blockstates/marrow_bud', {'variants': {f'age={i}': {'model': f'toolbox:block/marrow_bud_{i}'} for i in range(3)}}); lang['block.toolbox.marrow_bud'] = 'Marrow Bud'


if __name__ == '__main__':
    from PIL import Image
    F = {'clock': ['#b08d4c', '#6a4630', '#3e5a4c', '#f4f1e8'], 'tack': [], 'ember': ['#f26a1b', '#4b3a3a'], 'felt': [], 'dream': [], 'bone': [], 'moon': [], 'plate': [], 'seraph': [], 'state': []}
    out = Image.new('RGBA', (len(F) * 200, 4 * 200), '#6d8a5a')
    for i, (s, c) in enumerate(F.items()):
        for j, k in enumerate(KINDS): im = tool(k, s, c); out.alpha_composite(im.resize((160, 160), 0), (i * 200 + 10, j * 200 + 10)); out.alpha_composite(im, (i * 200 + 168, j * 200 + 160))
    out.convert('RGB').save(sys.argv[1])
