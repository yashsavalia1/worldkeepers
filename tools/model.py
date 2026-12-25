"""Bodies of creatures: boxes, presets, texture layout and painting. Pixels, y up, front is -z, feet at y=0, +x is the creature's left."""
import colorsys, functools, math
__all__ = 'P B person quad bird bug blob fish floater golem shade'.split()


# Block looks that people also try on bodies.
LIKE = dict(wax='plain', smooth='plain', plaster='plain', quilt='cloth', baize='cloth', carpet='cloth', gold='metal', plate='metal', crystal='glass', ice='glass', planks='wood', log='wood', bricks='stone', marble='stone', leaves='fur', moss='fur', leather='skin')


def B(o, s, color='#c0c0c0', pattern='plain', glow=False, turn=None):
    """A box: lowest corner relative to the joint, size, colour, pattern. turn=('z', 45), only in relics: turned around its own middle, in steps of 22.5 up to 45."""
    pattern = LIKE.get(pattern, pattern)
    return dict(o=list(o), s=list(s), color=color, pattern=pattern, glow=bool(glow), **({'turn': tuple(turn)} if turn and turn[1] else {}))


def P(name, at=(0, 0, 0), boxes=(), parent=None, rot=(0, 0, 0), role=None):
    """A part that turns around the joint `at` (model space)."""
    return dict(name=name, at=list(at), boxes=[b for b in boxes if b], parent=parent, rot=list(rot), role=role)


def shade(c, f):
    """Lighter (f > 1) or darker colour."""
    r, g, b = (int(c[i:i + 2], 16) / 255 for i in (1, 3, 5)); h, l, s = colorsys.rgb_to_hls(r, g, b)
    l = min(.97, l * f) if f <= 1 else min(.97, l + (1 - l) * (f - 1)); return '#%02x%02x%02x' % tuple(round(v * 255) for v in colorsys.hls_to_rgb(h, l, s))


def preset(f):
    """A wrong option is reported with its line and does not stop the file."""
    @functools.wraps(f)
    def call(*a, **k):
        try: return f(*a, **k)
        except (ValueError, TypeError) as e: import wk; wk.err(f'{f.__name__}(): {e}'); return [P('body', boxes=[B((-4, 0, -4), (8, 8, 8))])]
    return call


# --- presets ----------------------------------------------------------------------------------------------------------
HATS = 'cap brim straw tall hood helmet crown bandana goggles'.split()


@preset
def person(skin='#d9a07a', hair='#4a3020', top='#7a5a3a', legs='#3a3a48', style='coat', hat=None, hair_style='short', age='adult', extra=(), face=None):
    """A human. hat: a colour (brimmed hat), 'cap|brim|straw|tall|hood|helmet|crown|bandana|goggles' or (kind, colour)."""
    if style not in 'coat apron dress uniform robe armour rags'.split(): raise ValueError(f'person style {style!r}: coat apron dress uniform robe armour rags')
    if hair_style not in 'short long bun bald beard'.split(): raise ValueError(f'hair_style {hair_style!r}: short long bun bald beard')
    if age not in ('adult', 'child', 'old'): raise ValueError(f'age {age!r}: adult child old')
    L, T, W = (7, 8, 6) if age == 'child' else (12, 12, 8); h = W / 2; cloth = 'metal' if style == 'armour' else 'cloth'; dark, light = shade(top, .7), shade(top, 1.25)
    shoe = shade(legs, .55); face = face or ('old' if age == 'old' else 'calm'); trim = {'uniform': '#e0b84a', 'armour': shade(top, .6)}.get(style, shade(top, .55)); lw = 4 if W == 8 else 3
    body = [B((-h, 0, -2), (W, T, 4), top, cloth)]
    if style == 'coat': body += [B((-h - .5, -L * .45, -2.5), (W + 1, round(T + L * .45), 5), top, 'cloth'), B((-1, 1, -3), (2, T - 1, 1), light, 'cloth'), B((-h - 1, 0, -3), (W + 2, 2, 6), trim, 'plain'), B((-h, T - 2, -3.2), (W, 2, 6), dark, 'cloth')]
    if style == 'apron': body += [B((-h + .5, -L * .5, -3), (W - 1, round(T * .75 + L * .5), 1), '#e6dcc4' if top != '#e6dcc4' else shade(top, .8), 'cloth'), B((-h - .5, 1, -2.5), (W + 1, 1, 5), trim, 'plain'), B((-2, 1, -3.6), (4, 3, 1), '#cfc3a6', 'cloth')]
    if style == 'dress': body += [B((-h - 1, -round(L * .4), -3), (W + 2, round(L * .4) + 1, 6), top, 'cloth'), B((-h - 2, -round(L * .85), -4), (W + 4, round(L * .45), 8), top, 'cloth'), B((-h - 2.4, -round(L * .85) - .4, -4.4), (W + 5, 1, 9), light, 'plain'), B((-h - .5, 1, -2.5), (W + 1, 2, 5), trim, 'plain')]
    if style == 'uniform': body += [B((-h - .4, -2, -2.4), (W + 1, T + 1, 5), top, 'cloth'), *[B((-2 + 3 * i, y, -3), (1, 1, 1), trim, 'plain') for i in (0, 1) for y in range(3, T, 3)], B((-h - .7, 0, -2.8), (W + 1, 2, 6), shade(legs, .6), 'plain'), B((-1, .3, -3.3), (2, 2, 1), trim, 'plain')]
    if style == 'robe': body += [B((-h - .6, -round(L * .5), -2.7), (W + 1, round(L * .5) + T, 5), top, 'cloth'), B((-h - 1.2, -L + .2, -3.5), (W + 2, round(L * .5), 7), top, 'cloth'), B((-1, -L + .4, -3.8), (2, L + T - 1, 1), light, 'cloth'), B((-h - .9, 1, -3.1), (W + 2, 1, 6), trim, 'plain'), B((-h - .5, T - 2, -3.3), (W + 1, 3, 6), dark, 'cloth')]
    if style == 'armour': body += [B((-h - .5, T // 2 - 1, -3), (W + 1, T - T // 2 + 1, 6), light, 'metal'), B((-h - .3, 0, -2.5), (W + 1, 2, 5), trim, 'metal'), B((-h - .5, -4, -2.6), (W // 2, 4, 5), top, 'metal'), B((.5, -4, -2.6), (W // 2, 4, 5), top, 'metal')]
    if style == 'rags': body += [B((-h - .4, 2, -2.4), (W + 1, T - 2, 5), top, 'cloth'), B((-h - .2, -3, -2.6), (3, 6, 5), dark, 'cloth'), B((.6, -5, -2.7), (3, 7, 5), light, 'cloth'), B((-2, 5, -3), (3, 3, 1), shade(top, 1.45), 'cloth')]
    aw = 3 if W == 6 or style in ('dress', 'rags') else 4; arms = []
    for s, n in ((-1, 'arm_r'), (1, 'arm_l')):
        x = -aw / 2; sleeve = [B((x, -T + 3, -2), (aw, T - 1, 4), top, cloth), B((x, -T, -2), (aw, 3, 4), skin, 'skin')]
        if style in ('coat', 'robe', 'uniform'): sleeve.append(B((x - .5, -T + (1 if style == 'robe' else 3), -2.5), (aw + 1, 5 if style == 'robe' else 2, 5), dark if style != 'uniform' else trim, 'cloth'))
        if style == 'armour': sleeve += [B((x - 1, -2, -3), (aw + 2, 5, 6), light, 'metal'), B((x - .5, -T + 2, -2.5), (aw + 1, 3, 5), trim, 'metal')]
        if style == 'uniform': sleeve.append(B((x - .5, 1.3, -2.5), (aw + 1, 1, 5), trim, 'plain'))
        if style in ('apron', 'rags'): sleeve[0] = B((x, -T // 2 + 1, -2), (aw, T // 2 + 1, 4), top, cloth); sleeve[1] = B((x + .25, -T, -1.75), (aw, T // 2 + 1, 4), skin, 'skin')
        arms.append(P(n, (s * (h + aw / 2), L + T - 2, 0), sleeve, rot=(0, 0, s * 3), role='arm'))
    legs_ = [P(n, (s * lw / 2, L, 0), [B((-lw / 2, -L, -2), (lw, L, 4), legs if style != 'armour' else shade(top, .8), 'cloth' if style != 'armour' else 'metal'), B((-lw / 2 - .4, -L - .02, -3), (lw + 1, max(2, L // 4), 6), shoe, 'plain')], role='leg') for s, n in ((-1, 'leg_r'), (1, 'leg_l'))]
    head = [B((-4, 0, -4), (8, 8, 8), skin, f'face:{face}'), B((-1, 2, -5), (2, 2 if age == 'child' else 3, 1), shade(skin, .88), 'skin')]
    if age == 'old' and hair_style != 'bald': hair = '#d5d0c8' if hair in ('#4a3020', '') else hair
    if hair_style != 'bald':
        head += [B((-4.5, 6, -4.5), (9, 3, 9), hair, 'fur'), B((-4.5, 1, .5), (9, 5, 4), hair, 'fur')]
        if hair_style == 'long': head.append(B((-4.5, -6, 1.6), (9, 7, 3), hair, 'fur')); head += [B((s, 0, -3.5), (1, 6, 4), hair, 'fur') for s in (-4.6, 3.6)]
        if hair_style == 'bun': head.append(B((-2.5, 6, 4), (5, 5, 4), hair, 'fur'))
        if hair_style == 'beard': head += [B((-4.4, -3, -5), (9, 4, 3), hair, 'fur'), B((-2, -5, -4.6), (4, 2, 2), hair, 'fur'), B((-2, 1.2, -5.4), (4, 1, 1), hair, 'fur')]
    elif age != 'child': head += [B((-4.4, 1, 0), (9, 3, 4), hair, 'fur')] if age == 'old' else []
    if hat:
        kind, c = ('brim', hat) if isinstance(hat, str) and hat.startswith('#') else (hat, {'helmet': '#9aa0ac', 'crown': '#e0b84a', 'hood': top, 'straw': '#d8b868', 'bandana': '#b04038', 'goggles': '#8fd0e0', 'tall': '#2c2c38'}.get(hat, '#5a4632')) if isinstance(hat, str) else hat
        kind = {'top': 'tall', 'hat': 'brim', 'scarf': 'bandana'}.get(kind, kind)
        if kind not in HATS: raise ValueError(f'hat {kind!r}: a colour, one of {" ".join(HATS)}, or (kind, colour)')
        band = shade(c, .6)
        head += {'cap': [B((-4.7, 6.5, -4.7), (9, 4, 9), c, 'cloth'), B((-3.5, 6.4, -8), (7, 1, 4), band, 'cloth')], 'brim': [B((-7, 7, -7), (14, 1, 14), c, 'cloth'), B((-4.6, 8, -4.6), (9, 5, 9), c, 'cloth'), B((-4.8, 8, -4.8), (10, 1, 10), band, 'plain')],
                 'straw': [B((-8, 7, -8), (16, 1, 16), c, 'cloth'), B((-5, 8, -5), (10, 2, 10), c, 'cloth'), B((-3, 10, -3), (6, 2, 6), c, 'cloth')], 'tall': [B((-6, 7, -6), (12, 1, 12), c, 'cloth'), B((-4.5, 8, -4.5), (9, 9, 9), c, 'cloth'), B((-4.7, 8, -4.7), (10, 2, 10), band, 'plain')],
                 'hood': [B((-5, -1, -3.5), (10, 10, 9), c, 'cloth'), B((-5, 6.5, -5.2), (10, 3, 3), c, 'cloth'), B((-3, 7, 5), (6, 3, 3), c, 'cloth')], 'helmet': [B((-5, 4, -5), (10, 6, 10), c, 'metal'), B((-1, 2, -5.6), (2, 6, 1), band, 'metal'), B((-1, 10, -4), (2, 2, 9), band, 'cloth')],
                 'crown': [B((-5, 7, -5), (10, 2, 10), c, 'metal'), *[B((x, 9, z), (2, 2, 2), c, 'metal') for x in (-5, -1, 3) for z in (-5, 3)]], 'bandana': [B((-4.7, 5.5, -4.7), (9, 4, 9), c, 'cloth'), B((-1.5, 4, 4.5), (3, 4, 1), c, 'cloth')],
                 'goggles': [B((-4.8, 5, -4.8), (10, 2, 10), band, 'plain'), B((-3.8, 4.5, -5.8), (3, 3, 2), c, 'glass'), B((.8, 4.5, -5.8), (3, 3, 2), c, 'glass')]}[kind]
    bend = age == 'old'
    out = [P('body', (0, L, 0), body, rot=(-8 if bend else 0, 0, 0), role='body'), P('head', (0, L + T, -2 if bend else 0), head, role='head'), *arms, *legs_]
    if bend: arms[1]['rot'] = [28, 0, 3]; arms[1]['boxes'].append(B((-.5, -T - 9, -4), (1, 14, 1), '#6b4a2c', 'wood'))
    return out + list(extra)


@preset
def quad(color='#a08060', color2='#e0d0b0', length=14, height=10, leg=8, head='cow', horns=None, tail=None, pattern='fur', eyes='#202020'):
    """Four legs. height is the body's thickness. horns: colour, tail: 'long|short|bushy' or a colour."""
    if head not in 'cow dog cat goat horse bird none'.split(): raise ValueError(f'quad head {head!r}: cow dog cat goat horse bird none')
    w = max(4, round(height * .85)); lt = max(2, round(w * .32)); top = leg + height; f = -length / 2; hs = max(4, round(height * .62)); dark = shade(color, .7)
    out = [P('body', (0, leg, 0), [B((-w / 2, 0, f), (w, height, length), color, pattern), B((-w / 2 + .5, -.6, f + 1), (w - 1, 2, length - 2), color2, pattern), B((-w / 2 - .4, height * .35, f - .6), (w + 1, round(height * .65), max(3, length // 3)), color, pattern)], role='body')]
    for s, a in ((-1, 'r'), (1, 'l')):
        for z, b in ((f + lt / 2 + .5, 'f'), (-f - lt / 2 - .5, 'b')): out.append(P(f'leg_{b}{a}', (s * (w - lt) / 2, leg, z), [B((-lt / 2, -leg, -lt / 2), (lt, leg + 1, lt), color, pattern), B((-lt / 2 - .4, -leg - .02, -lt / 2 - .6), (lt + 1, max(1, leg // 5), lt + 1), dark, 'plain')], role='leg'))
    if head != 'none':
        hy, hz = {'cow': (top - hs * .2, f), 'dog': (top - hs * .1, f), 'cat': (top - hs * .1, f), 'goat': (top + hs * .5, f), 'horse': (top + hs * .9, f - 1), 'bird': (top + hs * .6, f)}[head]; neck = head in ('goat', 'horse', 'bird'); e = max(1, hs // 5)
        hb = [B((-hs / 2, -hs * .4, -hs), (hs, hs, hs), color, pattern)] + [B((s * hs / 2 - (.7 if s > 0 else .3), hs * .15, -hs * .75), (1, e, e), eyes, 'plain') for s in (-1, 1)]
        if neck: out.append(P('neck', (0, top - height * .35, f + 1), [B((-hs * .35, 0, -hs * .4), (round(hs * .7), round(hy - top + height * .45 + 2), round(hs * .7)), color, pattern)], rot=(-14, 0, 0)))
        if neck and head == 'horse': hb.append(B((-1, -hs, 0), (2, round(hs * 1.6), 2), color2, 'fur'))
        sn = {'cow': (.8, .5, .3), 'dog': (.5, .4, .7), 'cat': (.5, .35, .2), 'goat': (.6, .5, .4), 'horse': (.7, .6, .8)}.get(head)
        if sn: a, b, c = max(2, round(hs * sn[0])), max(2, round(hs * sn[1])), max(1, round(hs * sn[2])); hb += [B((-a / 2, -hs * .4 - .2, -hs - c), (a, b, c), color2, pattern), B((-a / 2 + .5, -hs * .4 + b - 1.2, -hs - c - .4), (max(1, a - 1), 1, 1), shade(color2, .35), 'plain')]
        else: hb += [B((-1, -hs * .2, -hs - hs * .7), (2, 2, round(hs * .7)), '#e0a030', 'bone'), B((-1, hs * .6, -hs * .6), (2, 3, 3), color2, 'feathers')]
        out.append(P('head', (0, hy, hz), hb, role='head'))
        if head != 'bird':
            ew, eh = (max(2, hs // 3), max(2, hs // 2)) if head in ('dog', 'cat', 'horse') else (max(2, hs // 2), max(1, hs // 4))
            for s, n in ((-1, 'ear_r'), (1, 'ear_l')): out.append(P(n, (s * hs * .42, hy + hs * .5, hz - hs * .3), [B((-ew / 2 if head in ('dog', 'cat', 'horse') else (0 if s > 0 else -ew), 0, -.5), (ew, eh, 1), dark, pattern)], parent='head', rot=(0, 0, s * (-8 if head in ('dog', 'cat', 'horse') else -20)), role='ear'))
        if horns:
            hc = horns if isinstance(horns, str) and horns.startswith('#') else '#e8dcc0'
            for s in (-1, 1): out.append(P('horn_r' if s < 0 else 'horn_l', (s * hs * .35, hy + hs * .55, hz - hs * .45), [B((-1, 0, -1), (2, round(hs * .5), 2), hc, 'bone'), B((-.5 + s * .5, round(hs * .5), -.5), (1, max(2, round(hs * .4)), 1), hc, 'bone')], parent='head', rot=(20 if head == 'goat' else 0, 0, -s * 28)))
    kind = tail if isinstance(tail, str) and not tail.startswith('#') else 'long'; tc = tail if isinstance(tail, str) and tail.startswith('#') else color
    if tail is not False: out.append(P('tail', (0, top - 2, -f - .5), {'long': [B((-.5, -leg, 0), (1, leg + 1, 1), tc, pattern), B((-1, -leg - 2, -.5), (2, 3, 2), color2, 'fur')], 'short': [B((-1.5, -1, 0), (3, 3, 3), color2, 'fur')], 'bushy': [B((-2, -2, 0), (4, 4, round(leg * .9) + 2), tc, 'fur'), B((-1.5, -1.5, round(leg * .9) + 2), (3, 3, 3), color2, 'fur')]}.get(kind, [B((-1, -4, 0), (2, 5, 2), tc, pattern)]), rot=(-15 if kind != 'bushy' else -20, 0, 0), role='tail'))
    return out


@preset
def bird(color='#8090a0', color2='#e8e4d8', size=8, beak='#e0a030', neck=0, leg=None, crest=None, wings=True, tail=True, eyes='#181818', pattern='feathers'):
    """size is the body's thickness in pixels; neck and leg are lengths."""
    w, l = size, round(size * 1.4); leg = round(size * .6) if leg is None else leg; hs = max(3, round(size * .62)); top = leg + size; e = max(1, hs // 4); hy = top + neck - 1; hz = -l / 2 + 1
    out = [P('body', (0, leg, 0), [B((-w / 2, 0, -l / 2), (w, size, l), color, pattern), B((-w / 2 + 1, -.5, -l / 2 - .5), (w - 2, round(size * .7), round(l * .6)), color2, pattern)], role='body')]
    if neck: out.append(P('neck', (0, top - 2, hz), [B((-hs / 4, 0, -hs / 4), (max(1, hs // 2), neck + 2, max(1, hs // 2)), color, pattern)]))
    out.append(P('head', (0, hy, hz), [B((-hs / 2, 0, -hs * .7), (hs, hs, hs), color, pattern), B((-max(1, hs // 3) / 2, hs * .2, -hs * .7 - max(2, hs // 2)), (max(1, hs // 3), max(1, hs // 3), max(2, hs // 2)), beak, 'bone'),
        *[B((s * hs / 2 - (.6 if s > 0 else .4), hs * .5, -hs * .5), (1, e, e), eyes, 'plain') for s in (-1, 1)], crest and B((-.5, hs - .5, -hs * .4), (1, max(2, hs // 2), max(2, hs - 1)), crest, 'feathers')], role='head'))
    for s, a in ((-1, 'r'), (1, 'l')):
        if wings: out.append(P(f'wing_{a}', (s * w / 2, leg + size * .85, -l * .2), [B((0 if s > 0 else -1, -size * .65, -1), (1, round(size * .75), l), shade(color, .82), pattern), B((0 if s > 0 else -1, -size * .5, l - 1), (1, max(1, round(size * .4)), max(2, l // 3)), shade(color, .6), pattern)], rot=(0, 0, s * 4), role='wing'))
        out.append(P(f'leg_{a}', (s * w / 4, leg + .5, 0), [B((-.5, -leg - .5, -.5), (1, leg + 1, 1), beak, 'plain'), B((-1, -leg - .5, -2), (2, 1, 3), beak, 'plain')], role='leg'))
    if tail: out.append(P('tail', (0, leg + size * .7, l / 2 - .5), [B((-w * .3, -1, 0), (max(2, round(w * .6)), 1, round(l * .5)), shade(color, .65), pattern)], rot=(14, 0, 0), role='tail'))
    return out


@preset
def bug(color='#5a3a2a', color2='#c08040', legs=6, shell=True, size=10, eyes='#ff5030', antennae=True, wings=False, pincers=False):
    """Low body, many legs. size is the length in pixels."""
    w, h, y = round(size * .7), max(3, round(size * .4)), max(2, round(size * .3)); hs = max(3, round(size * .4)); f = -size / 2
    out = [P('body', (0, y, 0), [B((-w / 2, 0, f), (w, h, size), color, 'plain')] + ([B((-w / 2 - .7, 1, f + 1), (w + 1, h, size - 1), color2, 'scales'), B((-w / 2 + .7, h + .5, f + 2), (w - 1, 2, size - 4), color2, 'scales'), B((-.5, h + .8, f + 1.4), (1, 2, size - 2), shade(color2, .6), 'plain')] if shell else [B((-w / 2 + 1, .5, 1), (w - 2, h, round(size * .8)), color2, 'stripes')]), role='body')]
    out.append(P('head', (0, y + h * .4, f), [B((-hs / 2, -hs * .4, -hs + 1), (hs, hs, hs), shade(color, .8), 'plain'), *[B((s * hs * .35 - .5 * max(1, hs // 3), 0, -hs + .4), (max(1, hs // 3), max(1, hs // 3), 1), eyes, 'glow', True) for s in (-1, 1)],
        *([B((s * hs * .5 - .5, -hs * .3, -hs * 1.6), (1, 1, max(2, hs // 2 + 1)), color2, 'bone') for s in (-1, 1)] if pincers else [])], role='head'))
    if antennae:
        for s, a in ((-1, 'r'), (1, 'l')): out.append(P(f'antenna_{a}', (s * hs * .3, y + h * .4 + hs * .6, f - hs * .5), [B((-.5, 0, -.5), (1, max(3, hs), 1), color, 'plain'), B((-1, max(3, hs), -1), (2, 2, 2), color2, 'plain')], parent='head', rot=(-30, 0, s * -18), role='ear'))
    n = legs // 2; ll = round(size * .55)
    for i in range(n):
        z = 0 if n == 1 else f + 2 + (size - 4) * i / (n - 1)
        for s, a in ((-1, 'r'), (1, 'l')): out.append(P(f'leg_{i + 1}{a}', (s * w / 2, y + 1.5, z), [B((0 if s > 0 else -ll, -.5, -.5), (ll, 1, 1), color, 'plain'), B((ll - 1 if s > 0 else -ll, -y - 1.5, -.5), (1, y + 1, 1), shade(color, .7), 'plain')], rot=(0, s * (12 * (i - (n - 1) / 2)), 0), role='leg'))
    if wings:
        for s, a in ((-1, 'r'), (1, 'l')): out.append(P(f'wing_{a}', (s * w * .2, y + h + 2, f + 2), [B((0 if s > 0 else -size, 0, 0), (size, 1, round(size * .6)), '#dfe8f0', 'glass')], rot=(0, s * -20, s * 14), role='wing'))
    return out


@preset
def blob(color='#70c080', size=12, eyes=True, core=None):
    """A soft lump. core: colour of something that glows inside its top."""
    s = size; out = [P('body', (0, 0, 0), [B((-s / 2, 0, -s / 2), (s, round(s * .7), s), color, 'spots'), B((-s / 2 + 1, round(s * .7), -s / 2 + 1), (s - 2, max(1, round(s * .18)), s - 2), shade(color, 1.18), 'plain'), B((-s / 2 - 1, 0, -s / 2 - 1), (s + 2, max(1, s // 6), s + 2), shade(color, .75), 'plain'),
        core and B((-s / 5, round(s * .85), -s / 5), (max(2, round(s * .4)),) * 3, core, 'glow', True)], role='bob')]
    if eyes: e = max(1, round(s * .16)); out.append(P('head', (0, s * .4, -s / 2), [*[B((q * s * .24 - e / 2, 0, -.6), (e, round(e * 1.5), 1), '#141418', 'plain') for q in (-1, 1)], B((-s * .1, -s * .18, -.5), (max(2, round(s * .2)), 1, 1), shade(color, .4), 'plain')], role='head'))
    return out


@preset
def fish(color='#5080b0', color2='#e0e8f0', length=14, eyes='#101010', pattern='scales', fin=None, glow=None):
    """Swims at y 0. glow: colour of a lure in front."""
    h, w = round(length * .5), max(2, round(length * .3)); f = -length / 2; fin = fin or shade(color, .7); y = h / 2 + 2
    out = [P('body', (0, y, 0), [B((-w / 2, -h / 2, f + 2), (w, h, length - 4), color, pattern), B((-w / 2 + .5, -h / 2 - .5, f + 3), (max(1, w - 1), 2, length - 7), color2, pattern), B((-.5, h / 2 - .2, f + 4), (1, max(2, h // 3), max(3, length // 2)), fin, 'plain')], role='body'),
        P('head', (0, y, f + 2), [B((-w / 2 + .3, -h * .38, -3), (max(1, w - 1), round(h * .75), 3), shade(color, 1.1), pattern), *[B((s * w / 2 - (.7 if s > 0 else .3), h * .05, -2), (1, max(1, h // 4), max(1, h // 4)), eyes, 'plain') for s in (-1, 1)], glow and B((-1, h * .6, -7), (2, 2, 2), glow, 'glow', True), glow and B((-.5, h * .3, -6), (1, 3, 5), color, 'plain')], role='head'),
        P('tail', (0, y, -f - 2.5), [B((-w * .3, -h * .25, 0), (max(1, round(w * .6)), max(2, h // 2), 3), color, pattern), B((-.5, -h * .55, 2.5), (1, round(h * 1.1), 4), fin, 'plain')], role='tail')]
    for s, a in ((-1, 'r'), (1, 'l')): out.append(P(f'wing_{a}', (s * w / 2, y - h * .2, f + 4), [B((0 if s > 0 else -max(2, h // 2), -.5, 0), (max(2, h // 2), 1, 3), fin, 'plain')], rot=(0, s * -25, s * -25), role='wing'))
    return out


@preset
def floater(color='#c0b0e0', color2='#8070b0', size=12, tentacles=4, eyes='#ffffff', pattern='cloth', glow=False, hood=True):
    """Hangs in the air: a hood or lamp with trailing strips."""
    s = size; base = round(s * .9); out = [P('body', (0, base, 0), [B((-s / 2, 0, -s / 2), (s, s, s), color, 'glow' if glow else pattern, glow), hood and B((-s / 2 - 1, round(s * .75), -s / 2 - 1), (s + 2, round(s * .35), s + 2), color2, pattern), hood and B((-s / 4, s * 1.1, -s / 4), (s // 2, max(2, s // 5), s // 2), color2, pattern)], role='bob')]
    e = max(1, round(s * .18)); out.append(P('head', (0, base + s * .42, -s / 2), [B((q * s * .22 - e / 2, 0, -.5), (e, round(e * 1.4), 1), eyes, 'glow', True) for q in (-1, 1)], parent='body', role='head'))
    n = max(0, tentacles)
    for i in range(n):
        a = 2 * math.pi * (i + .5) / n; l = round(s * (.7 if i % 2 else .9)); t = max(1, round(s * .22)); out.append(P(f'strip_{i + 1}', (math.cos(a) * s * .32, base + .5, math.sin(a) * s * .32), [B((-t / 2, -l, -t / 2), (t, l, t), color2 if i % 2 else color, pattern), B((-t / 4, -l - 2, -t / 4), (max(1, t // 2), 2, max(1, t // 2)), color2, pattern)], parent='body', role='sway'))
    return out


@preset
def golem(color='#808078', color2='#585850', height=40, pattern='stone', eyes='#ffb030', moss=None):
    """Broad and heavy, small head, long arms."""
    u = height / 40; r = lambda v: max(1, round(v * u)); L, T = r(13), r(17); w = r(20); d = r(11)
    out = [P('body', (0, L, 0), [B((-r(6), 0, -d * .35), (r(12), r(6), r(8)), color2, pattern), B((-w / 2, r(5), -d / 2), (w, T - r(5), d), color, pattern), B((-w * .3, r(8), -d / 2 - r(1)), (round(w * .6), r(6), r(1)), color2, pattern), moss and B((-w / 2 - .4, T - r(1), -d / 2 - .4), (w + 1, r(2), d + 1), moss, 'fur')], role='body'),
        P('head', (0, L + T, -d * .25), [B((-r(4), -r(1), -r(5)), (r(8), r(8), r(8)), color, pattern), B((-r(5), r(4), -r(6)), (r(10), r(2), r(4)), color2, pattern), *[B((s * r(2) - r(2) / 2, r(2), -r(5) - .5), (r(2), max(1, r(1)), 1), eyes, 'glow', True) for s in (-1, 1)]], role='head')]
    for s, a in ((-1, 'r'), (1, 'l')):
        out.append(P(f'arm_{a}', (s * (w / 2 + r(3)), L + T - r(3), 0), [B((-r(4), -r(3), -r(4.5)), (r(8), r(7), r(9)), color2, pattern), B((-r(2.5), -r(13), -r(2.5)), (r(5), r(11), r(5)), color, pattern), B((-r(4), -r(22), -r(4)), (r(8), r(10), r(8)), color, pattern), B((-r(4) - .4, -r(15), -r(4) - .4), (r(8) + 1, r(2), r(8) + 1), color2, pattern)], rot=(0, 0, s * 4), role='arm'))
        out.append(P(f'leg_{a}', (s * r(5), L + 1, 0), [B((-r(3), -L * .6, -r(3)), (r(6), round(L * .6) + 1, r(6)), color2, pattern), B((-r(4), -L - 1, -r(4.5)), (r(8), round(L * .55), r(9)), color, pattern)], role='leg'))
    return out


# --- texture ----------------------------------------------------------------------------------------------------------
def faces(b):
    """Minecraft's box layout: face -> (u, v, w, h) relative to the box's corner."""
    w, h, d = (math.ceil(v - 1e-6) for v in b['s'])
    return {'top': (d, 0, w, d), 'bottom': (d + w, 0, w, d), 'right': (0, d, d, h), 'front': (d, d, w, h), 'left': (d + w, d, d, h), 'back': (2 * d + w, d, w, h)}


def pack(body, err=lambda m: None, limit=1024):
    """Gives every box its place on the texture. Returns parts, [width, height], size of the body."""
    names, lo, hi = {}, [1e9] * 3, [-1e9] * 3; flat = []
    for p in body:
        if not isinstance(p, dict) or 'boxes' not in p: err(f'body entries must be P(...), not {p!r}'[:120]); continue
        if p['name'] in names: err(f'two parts are called {p["name"]!r}')
        names[p['name']] = p; flat.append(p)
    import wk
    places, items = {}, []
    for p in flat:
        if p['role'] is not None and not p['role'].startswith('extra:'): wk.one(p['role'], wk.ROLES, f'role of {p["name"]}')
        if p['parent'] and p['parent'] not in names: err(f'part {p["name"]}: no parent {p["parent"]!r}')
        for b in p['boxes']:
            wk.col(b['color'], f'colour of a box in {p["name"]}'); pat = b['pattern']
            if pat.startswith('face:'): wk.one(pat[5:], ('calm', 'angry', 'sleepy', 'old', 'none'), 'face:')
            else: wk.one(pat, wk.PATTERNS, 'pattern')
            if pat == 'glow': b['glow'] = True
            for i in range(3): lo[i] = min(lo[i], p['at'][i] + b['o'][i]); hi[i] = max(hi[i], p['at'][i] + b['o'][i] + b['s'][i])
            w, h, d = (math.ceil(v - 1e-6) for v in b['s']); key = (w, h, d, b['color'], pat, b['glow'])
            if key not in places: places[key] = None; items.append((d + h, 2 * (w + d), key))
            b['key'] = key
    items.sort(key=lambda i: (-i[0], -i[1])); area = sum(a * b for a, b, _ in items); widest = max([i[1] for i in items], default=16); W = 32
    while W < widest or W * W < area * 1.1: W *= 2
    while True:
        x = y = row = 0
        for h, w, key in items:
            if x + w > W: x, y, row = 0, y + row, 0
            places[key] = (x, y); x += w; row = max(row, h)
        if y + row <= W or W >= 2 * limit: break
        W *= 2
    H = 16
    while H < y + row: H *= 2
    if W > limit or H > limit: err(f'the body is too big for one texture ({W}x{H}), use smaller boxes and size=')
    for p in flat:
        for b in p['boxes']: b['uv'] = list(places[b.pop('key')])
    return flat, [W, H], [max(0, h - l) if h > l else 8 for l, h in zip(lo, hi)]


def plain(p): return {**{k: v for k, v in p.items() if k != 'boxes'}, 'boxes': [{'o': b['o'], 's': b['s'], 'uv': b['uv'], **({'glow': True} if b['glow'] else {})} for b in p['boxes']]}


def paint(parts, tex, name):
    """The texture and its glowing part (or None)."""
    from PIL import Image
    import wk; from look import painter
    img = Image.new('RGBA', tuple(tex)); glow = Image.new('RGBA', tuple(tex)); any_glow = False; done = set(); mob_face = painter('mob_face')
    for p in parts:
        for b in p['boxes']:
            if tuple(b['uv']) in done: continue
            done.add(tuple(b['uv']))
            for f, (u, v, w, h) in faces(b).items():
                if w < 1 or h < 1: continue
                t = mob_face(b['pattern'], w, h, b['color'], wk.seed(f'{name}{b["uv"]}{f}') % 100000, f).convert('RGBA'); at = (b['uv'][0] + u, b['uv'][1] + v); img.paste(t, at)
                if b['glow']: glow.paste(t, at); any_glow = True
    return img, glow if any_glow else None


def prop(boxes, name, err):
    """Block model elements for B(...) boxes in 0..16 with one shared texture."""
    parts, (W, H), _ = pack([P('prop', (0, 0, 0), [dict(b) for b in boxes])], err); W = H = max(W, H); el = []
    img, _ = paint(parts, (W, H), name)
    for b in parts[0]['boxes']:
        o, s = b['o'], b['s']; fs = {}
        for f, (u, v, w, h) in faces(b).items():
            if w < 1 or h < 1: continue
            u += b['uv'][0]; v += b['uv'][1]; r = [u * 16 / W, v * 16 / H, (u + w) * 16 / W, (v + h) * 16 / H]
            fs[{'top': 'up', 'bottom': 'down', 'front': 'north', 'back': 'south', 'right': 'west', 'left': 'east'}[f]] = {'uv': r, 'texture': '#t'}
        el.append({'from': o, 'to': [a + c for a, c in zip(o, s)], 'faces': fs, **({'shade': False} if b['glow'] else {})})
    return el, img


# --- weapons in the hand ----------------------------------------------------------------------------------------------
def _turn(axis, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg)); a, b = {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}[axis]; m = [[float(i == j) for j in range(3)] for i in range(3)]
    m[a][a] = m[b][b] = c; m[a][b] = -s; m[b][a] = s; return m
def _mul(a, b): return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def _at(m, v): return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]
def _xyz(x, y, z): return _mul(_mul(_turn('x', x), _turn('y', y)), _turn('z', z))
def _angles(m):
    """The rotation of a display entry that does the same as this matrix."""
    b = math.asin(max(-1, min(1, m[0][2]))); d = math.degrees
    if abs(m[0][2]) > .9999: return [0, round(d(b), 2), round(d(math.atan2(m[1][0], m[1][1])), 2)]
    return [round(d(v), 2) for v in (math.atan2(-m[1][2], m[2][2]), b, math.atan2(-m[0][1], m[0][0]))]


# From the model (shaft up, front -z, edge to +x) to the way the game draws flat weapons: tip to the upper right, edge to the upper left.
_FLAT = _mul(_turn('z', -45), _turn('y', 180))
# How a hand holds it: rotation, where the grip is, size. Third person: y ahead, z up, x outward. First person: Minecraft's own angle for a sword or an axe, grip low, tip up and a little back to
# the eye, and instead of the grip where the tip is and how far below it the grip may be.
_SEEN = _mul(_xyz(0, -90, 25), _FLAT)
def _blade(up=-10, size=.85, seen=.5, tip=(1.13, 8.7, 2.6), long=11.4): return (_mul(_xyz(0, -90, 45 - up), _FLAT), (0, -1.3, 1.4), size), (_SEEN, tip, seen, long)
def _long(up, size=.85, long=12): return _blade(up, size, .42, (1.13, 9, 1.2), long)
_STAND = ((_xyz(65, 0, 0), (0, .5, 1.5), .7), (_xyz(8, 205, 0), (1, .2, -1), .42)); _GUN = ((_xyz(-90, 0, 0), (0, -1.2, -1), .85), (_xyz(-80, 0, 7), (1, .4, -1), .6))
HOLD = dict(greatsword=_long(35, .9, 13), hammer=_long(35), scythe=_long(40, .9), flail=_long(20), spear=_long(12, .85, 13), staff=_long(75), daggers=_blade(-10, .85, .66, (1.13, 7.4, 2), 9.4), throwing=_blade(-10, .85, .66, (1.13, 6.8, 2), 9), crossbow=_GUN, cannon=_GUN,
    gauntlets=((_xyz(-90, 0, 0), (0, 0, -.5), .8), (_xyz(-62, 0, 14), (.4, 1.6, -1.5), .62)),
    bow=((_mul(_xyz(-80, 260, -40), _FLAT), (-.9, -1.6, -1.9), .8), (_SEEN, (1.13, 2.6, -1.6), .5)),
    shield=((_xyz(62, 0, 0), (1, 1.5, 1), .8), (_xyz(6, -14, 4), (1.2, .2, -2), .42)), spellbook=((_xyz(50, 180, 0), (0, 2, 2.5), .65), (_xyz(-14, 200, 0), (.6, -.6, -1), .5)), catalyst=_STAND, totem=_STAND)
# Nothing in the hand covers more of the screen than Minecraft's iron axe does.
MOST = .071


def _covers(ends, rot, at, size):
    """The part of a 16:9 screen that a resting thing in the right hand covers. ends: eight corners a box."""
    from PIL import Image, ImageDraw
    img = Image.new('L', (320, 180)); draw = ImageDraw.Draw(img); p = []
    for e in ends:
        x, y, z = (v * size + a for v, a in zip(_at(rot, e), at)); f = 90 / math.tan(math.radians(35)) / max(.8, 11.52 - z); p.append((160 + (x + 8.96) * f, 90 - (y - 8.32) * f))
    for i in range(0, len(p), 8):
        for q in ((0, 1, 3, 2), (4, 5, 7, 6), (0, 1, 5, 4), (2, 3, 7, 6), (0, 2, 6, 4), (1, 3, 7, 5)): draw.polygon([p[i + k] for k in q], 1)
    return sum(img.histogram()[1:]) / 57600


def _first(ends, rot, at, size, long=0):
    """Where the grip is and how large, so that the tip is in its place, the lower end stays out of the picture and all of it covers no more than MOST."""
    low, top = min(e[1] for e in ends), max(e[1] for e in ends); size = min(size, long / top) if long else size
    while True:
        grip = [a - v * size for a, v in zip(at, _at(rot, (0, top, 0)))] if long else at
        if long: grip[1] = min(grip[1], -1 - _at(rot, (0, low, 0))[1] * size)
        if size < .15 or _covers(ends, rot, grip, size) <= MOST: return rot, grip, size
        size *= .96

def hand_item(texture, boxes, type, err):
    """Picture and item model of a thing held in the hand. texture: 'ns:item/<id>'. type: a weapon type, it decides the grip."""
    el, img, show = held(boxes, type, texture.split('/')[-1], err); return img, {'gui_light': 'front', 'textures': {'t': texture, 'particle': texture}, 'elements': el, 'display': show}


def held(boxes, type, name, err):
    """A relic's item model: elements, texture and how it is held."""
    boxes = [b for b in boxes if b]; el, img = prop(boxes, name, err); ends = []
    for e, b in zip(el, boxes):
        mid = [(p + q) / 2 for p, q in zip(e['from'], e['to'])]; t = _turn(*b['turn']) if b.get('turn') else _turn('x', 0)
        if b.get('turn') and (b['turn'][0] not in 'xyz' or abs(b['turn'][1]) not in (22.5, 45)): err(f"{name}: turn must be ('x'|'y'|'z', 22.5 or 45, or minus that), not {b['turn']}")
        ends += [[m + v for m, v in zip(mid, _at(t, [(e['to' if c >> i & 1 else 'from'][i] - mid[i]) for i in range(3)]))] for c in range(8)]
    lo, hi = ([f(p[i] for p in ends) for i in range(3)] for f in (min, max)); k = min(1, 47 / max(h - l for l, h in zip(lo, hi)))
    # The game allows -16 to 32. The grip sits at 8 unless the weapon needs the room.
    grip = [min(max(8, -16 + .4 - l * k), 32 - .4 - h * k) for l, h in zip(lo, hi)]; place = lambda p: [round(v * k + g, 3) for v, g in zip(p, grip)]
    for e, b in zip(el, boxes):
        e['from'], e['to'] = place(e['from']), place(e['to'])
        if b.get('turn'): e['rotation'] = {'origin': [round((p + q) / 2, 3) for p, q in zip(e['from'], e['to'])], 'axis': b['turn'][0], 'angle': b['turn'][1]}
        # Client, GlowMixin: faces with this tint are drawn at full light.
        if b['glow']: [f.update(tintindex=77) for f in e['faces'].values()]
    def show(rot, at, size, origin=(0, 0, 0)):
        s = size / k; g = _at(rot, [(o * k + p - 8) * s for o, p in zip(origin, grip)]); return {'rotation': _angles(rot), 'translation': [round(max(-79, min(79, a - v)), 2) for a, v in zip(at, g)], 'scale': [round(min(4, s), 3)] * 3}
    def left(rot, at, size):
        # The game mirrors this again. Without it the edge would point back at the player in the left hand.
        d = show(rot, (-at[0], *at[1:]), size); (x, y, z), t = d['rotation'], d['translation']; return {**d, 'rotation': [x, -y, -z], 'translation': [-t[0], *t[1:]]}
    def fit(rot, room, at=(0, 0, 0), wall=False):
        p = [_at(rot, e) for e in ends]; l, h = ([f(q[i] for q in p) for i in range(3)] for f in (min, max)); mid = _at([list(c) for c in zip(*rot)], [(a + b) / 2 for a, b in zip(l, h)]); size = min(1.6, room / max(h[0] - l[0], h[1] - l[1]))
        # What lies more than a pixel behind the middle would be inside the wall that a frame hangs on.
        return show(rot, (*at[:2], at[2] - max(0, (h[2] - l[2]) / 2 * size - 1)) if wall else at, size, mid)
    third, first = HOLD.get(type) or _blade(); first = _first(ends, *first); up = type in ('shield', 'spellbook', 'catalyst', 'totem'); flat = _turn('y', 180) if up else _FLAT
    turned = {} if up or type in ('crossbow', 'cannon', 'gauntlets') else {'thirdperson_lefthand': left(_mul(_xyz(-80, 280, -40), _FLAT) if type == 'bow' else third[0], *third[1:]), 'firstperson_lefthand': left(*first)}
    return el, img, {'thirdperson_righthand': show(*third), 'firstperson_righthand': show(*first), **turned, 'gui': fit(_mul(_xyz(14, 24, 0), flat), 16.5), 'ground': fit(flat, 18, (0, 4, 0)), 'fixed': fit(_mul(_turn('y', 180), flat), 20, wall=type != 'throwing'), 'head': fit(flat, 26, (0, 12, 0))}


def plain_weapon(type, colors, style='tack'):
    """A plain, solid weapon of any type out of its colours: metal, wood, trim. For the first weapons and for a relic without a model."""
    c = [*colors, '#6a4a30', '#c8a45a', '#fff0c0'][:4] if len(colors) < 4 else colors
    m, w, t = {'ember': (c[2], '#3a2826', c[0]), 'felt': (c[0], '#8a6a42', c[1]), 'dream': (c[0], '#5b4a7a', c[2]), 'bone': (c[0], '#6b5846', c[2]), 'moon': (c[0], '#56607c', c[2]), 'seraph': (c[0], '#a8823e', c[1]), 'state': (c[0], '#4a2a26', c[1]), 'plate': (c[0], '#4a4038', c[1]), 'clock': (c[0], '#5a3a24', c[2])}.get(style, c[:3]) if style != 'tack' or len(colors) < 4 else (c[0], c[1], c[3])
    dark, light = shade(m, .7), shade(m, 1.3); wd = shade(w, .75); glow = style in ('ember', 'dream', 'moon', 'seraph')
    lit = lambda o, s, **k: B(o, s, t, 'glow' if glow else 'metal', glow, **k)
    grip = [B((-1, -5, -1), (2, 7, 2), w, 'cloth'), B((-1.5, -7, -1.5), (3, 2, 3), t, 'metal')]; shaft = lambda lo, hi: [B((-1, lo, -1), (2, hi - lo, 2), w, 'wood')]
    if type == 'sword': return [*grip, B((-4.5, 2, -1.5), (9, 2, 3), dark, 'metal'), B((-2, 4, -.5), (4, 17, 1), m, 'metal'), B((-.5, 4, -.8), (1, 15, 1.6), light, 'metal'), B((-1, 21, -.5), (2, 3, 1), m, 'metal'), lit((-1, 2.4, -1.8), (2, 1.4, 3.6))]
    if type == 'greatsword': return [B((-1, -9, -1), (2, 12, 2), w, 'cloth'), B((-2, -11, -1.5), (4, 2, 3), t, 'metal'), B((-7, 3, -1.5), (14, 3, 3), dark, 'metal'), B((-3.5, 6, -1), (7, 24, 2), m, 'metal'), B((-1, 6, -1.3), (2, 21, 2.6), dark, 'metal'), B((-2.5, 30, -1), (5, 3, 2), m, 'metal'), B((-1, 33, -1), (2, 2, 2), light, 'metal'), lit((-1.5, 3.5, -1.8), (3, 2, 3.6))]
    if type == 'daggers':
        one = lambda x, z: [B((x - 1, -4, z - 1), (2, 5, 2), w, 'cloth'), B((x - 2.5, 1, z - 1), (5, 1, 2), t, 'metal'), B((x - 1.5, 2, z - .5), (3, 9, 1), m, 'metal'), B((x - .5, 11, z - .5), (1, 3, 1), light, 'metal')]
        return one(0, 0)
    if type == 'throwing': return [B((-.8, -5, -.8), (1.6, 5, 1.6), w, 'cloth'), B((-1.5, 0, -.5), (3, 8, 1), m, 'metal'), B((-.5, 8, -.5), (1, 4, 1), light, 'metal'), lit((-1, -6.5, -1), (2, 1.5, 2))]
    if type == 'hammer': return [*shaft(-10, 18), B((-1.5, -11, -1.5), (3, 2, 3), t, 'metal'), B((-1.4, -6, -1.4), (2.8, 6, 2.8), wd, 'cloth'), B((-7, 16, -4), (14, 8, 8), m, 'metal'), B((-8.5, 15.5, -4.5), (3, 9, 9), dark, 'metal'), B((5.5, 15.5, -4.5), (3, 9, 9), dark, 'metal'), lit((-1.5, 23.5, -1.5), (3, 2, 3)), B((-1.5, 15.4, -4.6), (3, 9, 9.2), t, 'metal')]
    if type == 'spear': return [*shaft(-16, 22), B((-1.5, -18, -1.5), (3, 2, 3), t, 'metal'), B((-1.6, 20, -1.6), (3.2, 3, 3.2), dark, 'metal'), B((-2.5, 23, -.5), (5, 6, 1), m, 'metal'), B((-1.5, 29, -.5), (3, 3, 1), m, 'metal'), B((-.5, 32, -.5), (1, 2, 1), light, 'metal'), lit((2, 22, -.5), (3, 1.5, 1)), lit((4, 23, -.5), (1.2, 3, 1))]
    if type == 'staff': return [*shaft(-13, 20), B((-1.5, -14, -1.5), (3, 2, 3), t, 'metal'), B((-1.4, -3, -1.4), (2.8, 5, 2.8), wd, 'cloth'), B((-3.5, 19, -1), (2, 7, 2), w, 'wood'), B((1.5, 19, -1), (2, 7, 2), w, 'wood'), B((-3, 18, -1.5), (6, 2, 3), wd, 'wood'), B((-1.5, 21.5, -1.5), (3, 3, 3), t, 'glow', True, turn=('z', 45))]
    if type == 'scythe': return [*shaft(-15, 22), B((1, -4, -.8), (4, 1.6, 1.6), wd, 'wood'), B((-1.5, 20, -1.5), (3, 4, 3), dark, 'metal'), B((0, 21, -.5), (9, 4, 1), m, 'metal'), B((8, 19.5, -.5), (5, 4, 1), m, 'metal'), B((12, 17, -.5), (3, 4.5, 1), m, 'metal'), B((14, 14, -.5), (1.5, 4, 1), light, 'metal'), B((1, 20.4, -.3), (8, 1, .6), light, 'metal'), lit((-1.2, 24, -1.2), (2.4, 1.6, 2.4))]
    if type == 'gauntlets': return [B((-4, -5, -3.5), (8, 3, 7), t, 'metal'), B((-3.5, -2.5, -3), (7, 7, 6), w, 'cloth'), B((-4, 1, -4), (8, 5, 8), m, 'metal'), B((-4.3, 6, -3.6), (8.6, 2, 7.2), dark, 'metal'), *[lit((-3.8 + i * 2.6, 7.5, -2), (2, 2, 4)) for i in range(3)], B((3.6, 0, -2.4), (2, 4, 3), m, 'metal')]
    if type == 'flail':
        links = [B((-.6 if i % 2 else -1, 10 + i * 2.2, -1 if i % 2 else -.6), (1.2 if i % 2 else 2, 2.6, 2 if i % 2 else 1.2), dark, 'metal') for i in range(5)]
        return [B((-1, -8, -1), (2, 18, 2), w, 'wood'), B((-1.5, -9, -1.5), (3, 2, 3), t, 'metal'), B((-1.4, 8, -1.4), (2.8, 2, 2.8), t, 'metal'), *links, B((-3.5, 21, -3.5), (7, 7, 7), m, 'metal'), *[B(o, s, light, 'metal') for o, s in (((-5.5, 23.5, -1), (2, 2, 2)), ((3.5, 23.5, -1), (2, 2, 2)), ((-1, 23.5, -5.5), (2, 2, 2)), ((-1, 23.5, 3.5), (2, 2, 2)), ((-1, 28, -1), (2, 2, 2)))]]
    if type == 'cannon': return [B((-1.5, -2, 1), (3, 5, 7), w, 'wood'), B((-2.5, -3, -2.5), (5, 8, 5), wd, 'wood'), B((-3.5, 3, -3.5), (7, 5, 7), dark, 'metal'), B((-3, 8, -3), (6, 10, 6), m, 'metal'), B((-4, 17, -4), (8, 3, 8), t, 'metal'), B((-2, 19.6, -2), (4, .6, 4), '#141418', 'plain'), B((-3.4, 11, -3.4), (6.8, 2, 6.8), t, 'metal'), lit((-1, 4, -4.5), (2, 2, 1.4))]
    if type == 'bow': return [B((1, -4, -1.2), (2.4, 8, 2.4), wd, 'cloth'), B((.6, 4, -1), (2, 7, 2), w, 'wood'), B((.6, -11, -1), (2, 7, 2), w, 'wood'), B((-1.6, 10, -.9), (2.4, 5, 1.8), w, 'wood'), B((-1.6, -15, -.9), (2.4, 5, 1.8), w, 'wood'), B((-4, 14, -.8), (2.6, 3, 1.6), m, 'metal'), B((-4, -17, -.8), (2.6, 3, 1.6), m, 'metal'), B((-3.8, -14, -.2), (.4, 28, .4), '#e8e4da', 'plain'), lit((2.6, -1, -.8), (1.4, 2, 1.6))]
    if type == 'crossbow': return [B((-1.5, -7, -1.5), (3, 20, 3), w, 'wood'), B((-1, -5, 1.4), (2, 3, 4), wd, 'wood'), B((-2, 11, -2), (4, 3, 4), dark, 'metal'), B((2, 11.5, -1), (5, 2, 2), m, 'metal'), B((-7, 11.5, -1), (5, 2, 2), m, 'metal'), B((6.5, 9.5, -1), (4, 2, 2), m, 'metal'), B((-10.5, 9.5, -1), (4, 2, 2), m, 'metal'), B((-9.5, 8.6, -.8), (19, .5, .5), '#e8e4da', 'plain'), B((-.5, 0, -2.2), (1, 15, 1), light, 'wood'), lit((-1, 14.6, -2.6), (2, 2, 1.6))]
    if type == 'shield': return [B((-8, -9, -1), (16, 18, 2), w, 'wood'), B((-6, -11, -1), (12, 2, 2), w, 'wood'), B((-6, 9, -1), (12, 2, 2), w, 'wood'), B((-8.4, -5, -1.4), (16.8, 2, 2.8), m, 'metal'), B((-8.4, 4, -1.4), (16.8, 2, 2.8), m, 'metal'), B((-3, -3, -3), (6, 6, 2), dark, 'metal'), lit((-1.5, -1.5, -4), (3, 3, 1.4)), B((-1, -4, 1), (2, 8, 2.4), wd, 'cloth')]
    if type == 'spellbook': return [B((-6, 0, -1.6), (12, 15, .8), w, 'cloth'), B((-6, 0, 1.2), (12, 15, .8), w, 'cloth'), B((-6.6, 0, -1.6), (1.2, 15, 3.6), wd, 'cloth'), B((-5.4, .6, -.8), (11, 13.8, 2), '#efe9da', 'paper'), B((-2.5, 5, -2), (5, 5, 1), m, 'metal'), lit((-1, 6.5, -2.5), (2, 2, 1), turn=('z', 45)), B((4.6, 6, -2), (2, 3, 4), t, 'metal')]
    if type == 'catalyst': return [B((-2, 0, -2), (4, 2, 4), w, 'wood'), B((-1, 2, -1), (2, 3, 2), m, 'metal'), B((-3, 5, -1), (1.4, 7, 2), m, 'metal'), B((1.6, 5, -1), (1.4, 7, 2), m, 'metal'), B((-2.4, 4.4, -1), (4.8, 1.4, 2), m, 'metal'), B((-2, 7, -2), (4, 4, 4), t, 'glow', True, turn=('z', 45)), B((-1, 13, -1), (2, 2, 2), t, 'glow', True)]
    return [B((-4, 0, -4), (8, 2, 8), dark, 'stone'), B((-3, 2, -3), (6, 6, 6), m, 'face:calm'), B((-3.5, 8, -3.5), (7, 1.5, 7), t, 'metal'), B((-2.5, 9.5, -2.5), (5, 5, 5), w, 'face:angry'), B((-6, 11, -1), (12, 2, 2), wd, 'wood'), B((-1, 14.5, -1), (2, 2, 2), t, 'glow', True)]


# type -> guard height, half width there, where the blade or head begins and ends, half its width and depth
PLACES = dict(sword=(3, 4.5, 5, 22, 2, .8), greatsword=(4.5, 7, 7, 31, 3.5, 1.3), daggers=(1.8, 2.5, 3, 11, 1.5, .5), throwing=(0, 1.5, 1, 9, 1.5, .5), hammer=(20, 8.5, 16, 24, 7, 4.6), spear=(22, 2.5, 23, 31, 2.5, .6), staff=(19, 3.4, 19, 26, 3.4, 1.5), scythe=(22, 2, 21, 24, 1.5, 1.5),
    gauntlets=(-1.5, 3.6, 1, 8, 4, 4.2), flail=(9, 1.5, 21, 28, 3.5, 3.6), cannon=(12, 3.4, 4, 18, 3, 3.5), bow=(0, 3.4, -10, 10, 1.2, 1.2), crossbow=(12, 6, 2, 13, 1.5, 2), shield=(0, 8, -8, 8, 7, 1.4), spellbook=(8, 6, 1, 14, 5, 2), catalyst=(4, 3, 5, 12, 3, 2), totem=(9, 4, 3, 13, 3, 3.6))
STUFF = dict(felt='cloth', dream='cloth', bone='bone', moon='stone', seraph='stone')


def stock(type, colors, style='tack'):
    """A weapon of any type in the style of its family. For the families and for a relic without a model."""
    out = plain_weapon(type, colors, style); c = [*colors, '#6a4a30', '#c8a45a', '#fff0c0'][:4] if len(colors) < 4 else colors; stuff = STUFF.get(style)
    if stuff:
        for b in out:
            if b['pattern'] == 'metal': b['pattern'] = stuff
    if type == 'bow': gx, side = 2.2, (0,)
    else: gx, side = 0, (-1, 1)
    y, w, lo, hi, bw, bd = PLACES[type]; z = bd + .25; add = out.append; tall = hi - lo; mid = (lo + hi) / 2
    if style == 'ember':
        add(B((gx - .7, lo + .5, -z), (1.4, tall * .72, z * 2), c[1], 'glow', True)); add(B((gx - 1.3, lo + tall * .3, -z + .1), (2.6, 1.2, z * 2 - .2), c[0], 'glow', True))
        for s in side: add(B((gx + s * (w - .4) - .9, y + .4, -.9), (1.8, 2.6, 1.8), c[0], 'glow', True, turn=('z', 45)))
        for i, s in enumerate((-1, 1, -1)): add(B((gx + s * bw - .5, lo + tall * (.35 + .22 * i), -.4), (1, 2.4, .8), c[i % 2], 'glow', True))
    if style == 'felt':
        for i in range(max(2, int(tall // 3))):
            for s in (-1, 1): add(B((gx + s * bw - .4, lo + 1 + i * 3, -z), (.8, 1.4, z * 2), c[1], 'cloth'))
        add(B((gx - bw * .8, mid - 1, -z - .05), (max(1.6, bw), 2.6, z * 2 + .1), c[2], 'cloth')); add(B((gx + w - .6, y - 4.4, -.6), (1.2, 4.6, 1.2), c[1], 'cloth')); add(B((gx + w - 1, y - 6, -1), (2, 2, 2), c[0], 'fur'))
    if style == 'dream':
        for s in side: add(B((gx + s * w - 1.6, y - 1.2, -1.6), (3.2, 3.2, 3.2), shade(c[0], 1.35), 'cloth'))
        for t in (0, 45): add(B((gx - 1.3, y - .4, -z - .8), (2.6, 2.6, 1), c[2], 'glow', True, turn=('z', t) if t else None))
        add(B((gx - bw * .6, hi - 1.5, -z), (bw * 1.2, 2.6, z * 2), c[1], 'cloth')); add(B((gx - bw - .3, lo + tall * .45, -z), (bw * 2 + .6, 1.2, z * 2), c[1], 'stripes')); add(B((gx + bw + .8, hi + .6, -.6), (1.2, 1.2, 1.2), c[2], 'glow', True))
    if style == 'bone':
        for s in side:
            for e in (0, 1.6): add(B((gx + s * w - 1.1, y - 1 + e, -1.1), (2.2, 1.8, 2.2), c[0], 'bone'))
        for i in range(3): add(B((gx + bw - .7, lo + tall * (.12 + .28 * i), -.6), (2.6, 1.3, 1.2), shade(c[0], .9), 'bone', turn=('z', 22.5)))
        for i in range(max(2, int(tall // 4))): add(B((gx - .9, lo + 1 + i * 4, -z), (1.8, 1.6, z * 2), c[2] if i % 2 else c[1], 'bone'))
    if style == 'moon':
        for s in side: add(B((gx + s * w - .8, y, -.8), (1.6, 3.4, 1.6), c[2], 'glow', True)); add(B((gx + s * (w - 1.2) - .7, y + 3, -.7), (1.4, 1.8, 1.4), c[2], 'glow', True))
        add(B((gx - 1.2, hi + 2.4, -1.2), (2.4, 2.4, 2.4), c[1], 'stone', turn=('z', 45))); add(B((gx + bw + 1, hi - 2, -.7), (1.4, 1.4, 1.4), c[1], 'stone')); add(B((gx - bw - 2.2, mid, -.6), (1.2, 1.2, 1.2), c[1], 'stone')); add(B((gx - .5, lo + 1, -z), (1, tall * .6, z * 2), c[2], 'glow', True))
    if style == 'seraph':
        for s in (-1, 1):
            for i, l in enumerate((6, 4.6, 3.2)): add(B((gx + s * (w * .6 + 1.4 + i * 1.5) - .7, y - .4 - i * .5, .2 + i * .15), (1.4, l, .7), shade(c[0], 1.1 - i * .06), 'feathers', turn=('z', -22.5 * s)))
        for o, q in (((-3, -3), (6, .8)), ((-3, 2.2), (6, .8)), ((-3, -2.2), (.8, 4.4)), ((2.2, -2.2), (.8, 4.4))): add(B((gx + o[0], hi + 2.2, o[1]), (q[0], .8, q[1]), c[1], 'glow', True))
        add(B((gx - .4, lo + 1, -z), (.8, tall * .7, z * 2), c[1], 'metal'))
    if style in ('state', 'plate'):
        for s in side: add(B((gx + s * w - 1, y - .8, -1.2), (2, 2.8, 2.4), c[1], 'metal')); add(B((gx + s * w - .5, y + 2, -.5), (1, 1.2, 1), c[0], 'metal'))
        add(B((gx - 1.3, y - .8, -z - .9), (2.6, 2.6, 1), c[2], 'wax' if style == 'state' else 'metal', turn=('z', 45)))
        for i in range(3): add(B((gx - bw + i * (bw - .5), hi - .2 if type in ('hammer', 'staff', 'shield', 'catalyst', 'totem') else lo - .4, -z), (1, 2.2 if i == 1 else 1.5, z * 2), c[1], 'metal'))
        add(B((gx - .4, lo + 1, -z + .05), (.8, tall * .55, z * 2 - .1), c[1], 'metal'))
    if style == 'clock':
        r = min(3.4, max(2, w * .6))
        for t in (0, 45): add(B((gx - r, y - r + .6, -z - .7), (r * 2, r * 2, .9), c[0], 'metal', turn=('z', t) if t else None))
        add(B((gx - r + .8, y - r + 1.4, -z - 1), (r * 2 - 1.6, r * 2 - 1.6, .5), c[1], 'paper')); add(B((gx - .3, y + .4, -z - 1.3), (.6, r - .8, .4), '#2a2420', 'plain')); add(B((gx - .3, y + .3, -z - 1.3), (r - 1, .6, .4), '#2a2420', 'plain'))
        for i in range(2): add(B((gx - bw - .4, lo + tall * (.35 + .35 * i), -z), (bw * 2 + .8, 1, z * 2), c[2], 'metal'))
        add(B((gx - .6, hi - .5, -z), (1.2, 1.6, z * 2), c[3], 'glow', True))
    if style == 'tack' and len(colors) > 3:
        for s in side: add(B((gx + s * (w - 1) - 1, y - .6, -z - .5), (2, 2, z * 2 + 1), c[1], 'wood')); add(B((gx + s * (w - 1) - .5, y - .1, -z - .8), (1, 1, z * 2 + 1.6), c[3], 'glow', True))
        for i in range(3): add(B((gx - .5, lo + 1 + i * tall * .3, -z), (1, 1, z * 2), c[2], 'metal'))
    return out
