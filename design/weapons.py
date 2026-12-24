"""weapons.py   the recipe of every weapon of every set at level 1. The sword stands in the world files as set_weapon, the others get their shape from here.
Levels 2 to 5 take the same item (weapon_up_2 ...) for all of them, and one level counts for every weapon of the set."""
import plan

# M the blade or metal, B what holds it together, X what makes it special
ROLE = dict(firstmark=('firstmark_steel', 'twine', 'mc:copper_ingot'), museum=('brass_sheet', 'red_cord', 'clock_gear'), workshop=('tacksteel', 'pine_board', 'toy_spring'),
            buried_sun=('embersteel', 'sunwort_thread', 'slag_glass'), last_migration=('workshop:tacksteel', 'treadwool', 'hobnail'), sleeping_kingdom=('sharp_knife', 'dreamweave', 'eider_down'),
            bone_orchard=('hook_blade', 'cord_fibre', 'long_bone'), borrowed_moon=('staple_iron', 'hawser', 'last_migration:wheel_iron'), seventh_expedition=('welded_blade', 'camp_rope', 'line_rivet'),
            false_heaven=('bell_metal', 'gold_thread', 'stone_feather'), empty_throne=('gilt_lead', 'red_ribbon', 'coach_handle'))
SHAPE = dict(bow=' MB/X B/ MB', staff='  X/ MB/M  ', daggers='M M/BXB', hammer='MXM/ B / B ', shield='MBM/BXB', catalyst=' B /XMX/ B ',
             scythe='MMX/  B/  B', gauntlets='X X/M M/B B', flail='XB /  B/ MM', cannon='MMM/BX ',
             greatsword=' M / M /XMB', crossbow='MXM/B B/ M ', spellbook='MX /MB /MB ', throwing=' M /MXM/ B ', spear=' MM/ XM/B  ', totem='MXM/ M /B B')
CLASS = dict(sword='Swordsman', bow='Archer', staff='Mage', daggers='Assassin', catalyst='Summoner', hammer='Guardian', shield='Guardian')
SECOND = dict(greatsword='Swordsman', crossbow='Archer', spellbook='Mage', throwing='Assassin', totem='Summoner', spear='Guardian')  # from world 4 on
EVERYBODY = ('scythe', 'gauntlets', 'flail', 'cannon')


def weapons(w):
    """[(kind, class or '', recipe)] of one world, the sword first. A recipe looks like those of plan.py."""
    W = plan.WORLDS[w]; plan.cur = W; out = [('sword', CLASS['sword'], next(r for r in W['recipes'] if r['out'] == f'{w}:set_weapon'))]
    sword = {i: c for c, i in out[0][2]['key'].items()}; mine = [plan.full(i) for i in ROLE[w]]; free = iter(c for c in 'XYZ' if c not in sword.values())
    letter = {c: sword.get(i) or next(free) for c, i in zip('MBX', mine)}  # the same thing has the same letter as in the sword
    for k in [*list(CLASS)[1:], *(SECOND if W['n'] >= 4 else ()), *(EVERYBODY if W['n'] >= 2 else ())]:
        rows = [''.join(letter.get(c, c) for c in r) for r in SHAPE[k].split('/')]; key = {letter[c]: i for c, i in zip('MBX', mine)}
        out.append((k, CLASS.get(k) or SECOND.get(k, ''), dict(out=f'{w}:set_{k}', n=1, how='craft', ins=[[i, SHAPE[k].count(c)] for c, i in zip('MBX', mine)], grid=rows, key=key)))
    return out
