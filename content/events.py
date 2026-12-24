"""Raids, hunts, the fair and rare weather. What they do: src/main/java/dev/worldkeepers/events, how: docs/events.md."""
import paint, wk
from wk import *
W = world('events', 'Events', act=0)

ART = dict(  # 0-5 tones of the first colour, a-f of the second, A-F of the third
    sack="....ED......|....DED.....|...5DE4.....|...54443....|..5544433...|.555444433..|.55eed4443..|5554eed44433|55544ede4433|5554444d4433|.5444444333.|..33333322..",
    fair_ticket="............|.4544544544.|5555555555 4|5eeeeeeeee44|5e55F55F5e43|54e5FFFF5e44|5e55F55F5e43|5eeeeeeeee44|.5555555554.|.4344344344.|............",
    throw_ball="............|....5555....|..55f55544..|.55f5555444.|.5eeeeeeee4.|5eEeEeEeEed4|5eeeeeeeedd4|.5554444443.|.5544444433.|..44444333..|....3333....|............",
    candy_floss="...55f55....|..5f555554..|.5555f55444.|.55f5555544.|55555554f443|.55f55544443|.5555544433.|..44444433..|.....ee.....|.....ed.....|.....ed.....|.....d......",
    toffee_turnip="......ee....|......e.....|....55f5....|...5ff5544..|..5f555444..|..55554443..|..FFFFFFEE..|..FF44F433..|...443F33...|....4433....|.....43.....|......3.....",
    hot_nuts="............|...54.54....|..5434f443..|.54f45445f3.|.eeeeeeeeee.|.edededededd|..eEEEEEEd..|..edEddEdd..|...eEEEEd...|...eddddd...|....eddd....|............",
    warm_flake="......F.....|..F...f...F.|...F.fF.F...|....5ff4....|.FF5f55f4FF.|...ff55ff...|Ff5555554ffF|...ff54ff...|.FF4f44f3FF.|....4ff3....|...F.fF.F...|..F...f...F.",
    lost_ribbon=".55.........|.554....55..|..554..5544.|...554554.43|....5544...4|....444.....|...e444f....|..ee..44f...|.ee....44f..|.e......44f.|........444.|.........44.",
    up_feather=".....5......|....555.....|...55f54....|...5f554....|..55f5544...|..5f55444...|..55f5444...|...5f544....|...55544....|....5e4.....|.....e......|.....e......",
    heel_flower="...55..55...|..5f5455f4..|..5555FE554.|...54FFE54..|..555EF5554.|..5f45544f4.|...44..44...|.....e......|..dd.e.dd..|..edde.dde..|....deed....|.....d......",
    dry_raindrop="......5.....|......5.....|.....554....|.....554....|....55444...|....5f444...|...55f4443..|...5f44443..|...5f44443..|...5444433..|....44333...|.....333....",
    quiet_glass="......F5....|.....F54....|.....5f4....|....F544....|....5f443F..|..F5f44435F.|..54F44354..|...5f4434...|...544443...|....4443....|....443.....|.....3......",
    evening_bloom=".....55.....|...5.55.5...|..555ff555..|..45fEEf54..|.55fEFFEf55.|.44fEFFEf44.|..45fEEf54..|..444ff444..|...4.44.4...|.....e......|...ddee.....|.....ed.....",
    balloon="....5555....|..55f55544..|.55ff555444.|.5ff5555444.|.5f55555443.|.5555554443.|..55544443..|...444433...|.....43.....|.....e......|......e.....|.....e......",
    third_cup="............|..eeeeeeee..|..5555f554..|..555f5544..|...55f544...|...5f5444...|...555443...|....5443....|....5443....|.....FE.....|....FFEE....|.....EE.....",
    stall_bell="..ee.ee.....|...eee......|.....54.....|....5544....|...5f5443...|...5f5443...|..5f554443..|..5f554443..|.eeeeeeeeed.|....DDC.....|.....C......|............",
)
for k, v in ART.items(): paint.ITEMS[k] = [r.ljust(12, '.')[:12].replace(' ', '.') for r in v.split('|')]; wk.ITEMS.add(k)

RED, CREAM, GOLD, TEAL, WOOD, SACK, IRON = '#c8403a', '#f2e6c8', '#e8b84a', '#3f9a92', '#8a6238', '#c9a878', '#7d8894'

# --- raids and hunts --------------------------------------------------------------------------------------------------
item('sack', 'Sack of Food', 'sack', [SACK, '#8a5a3a', '#6d9048'], 'Thieves want nine of these in a raid.', kind='curio')

T = lambda id, name, colors, text, model, **k: block('trophy_' + id, name, 'planks', colors, shape='prop', hard=.8, sound=k.pop('sound', 'wood'), use='trophy', text=text, model=[B((2, 0, 2), (12, 2, 12), '#5a3f28', 'wood'), B((3, 2, 3), (10, 1, 10), GOLD, 'metal'), *model], **k)
T('rutback', 'Rutback Trophy', [WOOD, GOLD], 'You beat the Giant Rutback. Right click it once a day for ten minutes: you have more luck.', [B((3, 3, 4), (10, 6, 8), '#7a4a2a', 'wood'), B((2.6, 9, 3.6), (10.8, 3, 8.8), '#8a5a34', 'wood'), B((7, 6, 3.4), (2, 4, 1), GOLD, 'metal'), B((5, 9.4, 3), (1, 3, 1), '#f4f0e6', 'bone'), B((10, 9.4, 3), (1, 3, 1), '#f4f0e6', 'bone')], light=4)
T('stoker', 'Stoker Trophy', [IRON, '#9ad0ff'], 'You beat the Giant Stoker. Right click it once a day for ten minutes: fire does not hurt you.', [B((3, 3, 5), (10, 6, 6), '#5d6975', 'metal'), B((2.6, 9, 4.6), (10.8, 1.4, 6.8), IRON, 'metal'), B((5, 10.4, 7), (6, 2, 1), '#3a3a44', 'metal'), B((4, 5, 4.6), (8, 3, 1), '#ff9a3c', 'glow', True)], light=9, sound='metal')
T('trunk_crab', 'Trunk Crab Trophy', [WOOD, '#c8553a'], 'You beat the Giant Trunk Crab. Right click it once a day for ten minutes: you run faster.', [B((3, 3, 4), (10, 5, 8), '#8a5a34', 'wood'), B((2.6, 8, 3.6), (10.8, 3, 8.8), '#a87a48', 'wood'), B((5, 3, 3.4), (1, 8, 10), '#4a3a2a', 'cloth'), B((10, 3, 3.4), (1, 8, 10), '#4a3a2a', 'cloth'), B((0, 4, 3), (3, 3, 3), '#c8553a', 'bone'), B((13, 4, 3), (3, 3, 3), '#c8553a', 'bone'), B((5.4, 11, 5), (1.4, 2, 1.4), '#17171c', 'plain'), B((9.4, 11, 5), (1.4, 2, 1.4), '#17171c', 'plain')])
T('big_teddy', 'Teddy Trophy', ['#8a5a3a', RED], 'You beat the Giant Teddy. Right click it once a day for ten minutes: four extra hearts.', [B((3, 4, 7), (10, 10, 2), '#c8653a', 'plain'), B((4, 3, 7), (8, 12, 2), '#c8653a', 'plain'), B((5.4, 6, 6.6), (2, 2, 2.8), '#3a2418', 'plain'), B((8.6, 6, 6.6), (2, 2, 2.8), '#3a2418', 'plain'), B((5.4, 10, 6.6), (2, 2, 2.8), '#3a2418', 'plain'), B((8.6, 10, 6.6), (2, 2, 2.8), '#3a2418', 'plain'), B((6, 7, 6.4), (4, 4, 1), CREAM, 'cloth')], sound='wool')
T('pickbone', 'Pickbone Trophy', ['#6a5236', GOLD], 'You beat the Giant Pickbone. Right click it once a day for ten minutes: you see in the dark.', [B((3, 3, 3), (10, 3, 10), '#6a5236', 'wood'), B((4, 5, 4), (8, 1, 8), '#4a3826', 'wood'), B((5, 6, 6), (3, 3, 1), GOLD, 'metal'), B((9, 6, 5), (2, 5, 1), '#c8ccd4', 'metal'), B((6, 6, 9), (2, 2, 2), '#7ad0ff', 'glow', True), B((9, 6, 9), (2, 1, 2), RED, 'glow', True)], light=6)
T('slosh', 'Slosh Trophy', ['#4a88b8', '#ff9a4a'], 'You beat the Giant Slosh. Right click it once a day for ten minutes: you jump higher.', [B((3, 3, 3), (10, 10, 10), '#8ac8e8', 'ice'), B((2.6, 13, 2.6), (10.8, 1, 10.8), IRON, 'metal'), B((6, 7, 2.6), (4, 3, .6), '#ff9a4a', 'glow', True), B((10, 7.6, 2.6), (2, 2, .6), '#ffb870', 'glow', True)], light=8, sound='glass')
T('tryhound', 'Tryhound Trophy', [GOLD, '#4a7898'], 'You beat the Giant Tryhound. Right click it once a day for ten minutes: hits hurt you less.', [B((3.4, 5, 7), (4.4, 8, 1.6), GOLD, 'metal'), B((8.2, 4, 7), (4.4, 8, 1.6), '#c8ccd4', 'metal'), B((4, 12, 7.2), (3, 4, 1), '#4a7898', 'cloth'), B((9, 11, 7.2), (3, 4, 1), RED, 'cloth')], sound='metal')
T('topiary_lion', 'Lion Trophy', ['#4a8a3a', '#e8a0b0'], 'You beat the Giant Topiary Lion. Right click it once a day for ten minutes: you heal by yourself.', [B((5, 3, 5), (6, 5, 6), '#c8653a', 'plain'), B((7, 8, 7), (2, 5, 2), '#4a7a32', 'plain'), B((3, 9, 6), (5, 2, 4), '#5a9a44', 'fur'), B((8, 10, 6), (5, 2, 4), '#5a9a44', 'fur'), B((5.5, 13, 5.5), (5, 3, 5), '#e8a0b0', 'cloth'), B((7, 16, 7), (2, 1, 2), GOLD, 'glow', True)], light=4, sound='grass')

import events_extra  # noqa
# One signature move for each giant beast, in the order of Hunt.BEASTS. Hunt.java plays them with the elite's own body.
mob('signatures', 'Signature Moves', mood='calm', move='still', voice='paper', hits=1, body=[P('body', (0, 0, 0), [B((-2, 0, -2), (4, 4, 4), CREAM, 'letters')], role='bob')], text='A folder with eight sheets in it.', attacks=[
    atk('rain', 32, 60, 24, .9, 'COPPER!', 'roar', '#d08a4a', count=11, radius=10, look='raw_copper_block'),
    atk('rain', 34, 60, 24, .9, 'ICE!', 'raise', '#9ad0ff', effect='slowness:3:1', count=10, radius=9, look='blue_ice'),
    atk('pull', 36, 60, 24, 1.0, 'COME HERE!', 'spin', '#e8b84a', radius=13),
    atk('slam', 44, 60, 24, 1.1, 'JUMP!', 'raise', '#c8a0e8', effect='slowness:4:2', radius=9, rings=3),
    atk('cone', 28, 60, 14, 1.0, 'SWIPE!', 'spin', '#f0c84a', angle=110),
    atk('push', 34, 60, 24, 1.1, 'SPLASH!', 'crouch', '#4a9ad8', radius=11),
    atk('lines', 30, 60, 24, 1.0, 'LINES!', 'lean', '#d8c040', count=6, length=18, width=2),
    atk('shoot', 26, 60, 26, .7, 'LEAVES!', 'spin', '#5ab84a', count=14, spread=360, speed=.7, look='oak_leaves')])

import events_fair  # noqa: E402,F401  the fair, after the item art above
import events_weather  # noqa: E402,F401
