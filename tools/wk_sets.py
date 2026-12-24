"""The weapon and armor set of a world, from the plan: which weapons it has, how everything is called. A gear file only says how it looks. Owner: sets."""
import functools, json, sys
import model, wk
from model import B, shade

__all__ = ['gearset', 'steel']

KINDS = dict(sword='Sword', bow='Bow', staff='Staff', daggers='Daggers', hammer='Hammer', catalyst='Catalyst', shield='Shield', greatsword='Greatsword', crossbow='Crossbow', spellbook='Spellbook', throwing='Throwing Knives', totem='Totem', spear='Spear', scythe='Scythe', gauntlets='Gauntlets', flail='Flail', cannon='Cannon')
PIECES = dict(helmet='set_helmet', chestplate='set_chest', leggings='set_legs', boots='set_boots')


@functools.cache
def plan():
    import plan_export
    return json.loads(plan_export.text())


@wk.dsl
def gearset(style, colors, armor, cut='heavy', make=None):
    """The whole set. style and colors as in family(), armor: colours of the armor, cut: heavy medium light, make(type, colors): boxes of a weapon instead of the usual ones of the style."""
    ns, cur = wk.cur.ns, wk.cur; name = plan()['worlds'][ns]['gearset']['name']; act = getattr(cur, 'act', 0); weapons = []
    wk.one(style, wk.STYLES, 'style'); wk.one(cut, ('heavy', 'medium', 'light'), 'cut'); colors = wk.cols(colors)
    for kind, _, r in plan()['weapons'][ns]:
        item = cur.add('item', r['out'].split(':')[1]); weapons.append(dict(type=kind, slot=kind, item=item, name=f'{name} {KINDS[kind]}'))
        if make: cur.look[item] = make(kind, colors)
    cur.data['families'].append(dict(id=cur.add('family', 'set'), name=name, style=style, colors=colors, text='', act=act, alt={}, weapons=weapons, set=True))
    items = {p: cur.add('item', i) for p, i in PIECES.items()}
    cur.data['armours'].append(dict(id=cur.add('armour', 'set'), name=name, colors=wk.cols(armor), effect=f'{ns}:set', text='', act=act, items={cut: items}, set=True, **{cut: name}))


def steel(type, colors):
    """Plain steel with copper bands and twine around the grip."""
    m, wood, copper, twine = colors; out = model.plain_weapon(type, [m, wood, copper], 'tack'); y, w, lo, hi, bw, bd = model.PLACES[type]; gx = 2.2 if type == 'bow' else 0; z = bd + .22; tall = hi - lo
    band = lambda at, h: B((gx - bw - .25, at, -z), (bw * 2 + .5, h, z * 2), copper, 'metal')
    out += [band(lo + tall * .12, 1.3), band(lo + tall * .58, 1)] + [B((gx - .5, lo + tall * .12 + .3, -z - .3), (1, .8, z * 2 + .6), shade(copper, 1.3), 'metal')]
    if type in ('sword', 'greatsword', 'daggers', 'throwing', 'spear', 'staff', 'hammer', 'scythe', 'flail'): out += [B((-1.2, -4 + i * 1.7 - (2 if type in ('greatsword', 'flail') else 0), -1.2), (2.4, .7, 2.4), twine, 'cloth') for i in range(3)]
    return out
