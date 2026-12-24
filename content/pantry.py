"""Things that are used up, thrown, poured, unfolded or eaten. What they do: src/main/java/dev/worldkeepers/pantry."""
import paint, wk
from wk import *
W = world('pantry', 'The Pantry', act=0)

# Pictures. 0-5 tones of the first colour, a-f of the second, A-F of the third, ~ glass.
ART = dict(
    storm_jar="....dddd....|....cccc....|...FEEEED...|..F~~~~~~D..|.F~~4554~~D.|.F~455443~D.|.F4544333~D.|.F~22f221~D.|.F~~fe~~~~D.|.F~~eff~~~D.|.F~~~fe~~~D.|.E~~~e~~~~C.|..DCCCCCCC..",
    bee_jar="....bbbb....|....bbbb....|...FEEEED...|..F~~~~~~D..|.F~FF~~~~~D.|.F5b4b~FF~D.|.F~~~~4b5bD.|.F~FF~~~~~D.|.F5b4b~~~~D.|.F~~~~FF~~D.|.E~~~4b5b~C.|..DCCCCCCC..",
    pocket_cage=".....55.....|....4..3....|.....44.....|..55555544..|.5a4aa4aa43.|.4a4aa4aa33.|.4a4Fa4Fa33.|.4a4Fa4Fa32.|.4a4aa4aa32.|.4a4aa4aa32.|.5444444332.|..32222221..",
    glue_bomb="....55544...|..55F4444433|.5F444444333|.54444444332|.ed4dd44dcb.|.ed4dd4cdcb.|.edd4dccdcb.|.edddddccbb.|..edd4dccb..|...dcccbb...",
    teacup_hole="...ffeed....|..feBBBde...|.feBAAABdd..|.eBAAAAABd..|55dBAAAB455.|5445dcd44433|.4444444332.|.44444443333|..44444332..|...443322...|.5555554433.|..33333222..",
    wall_card="eeeeeeeeeee|e544C5444Cd|e433C4333Cd|eCCCCCCCCCd|e4C5444C54d|e3C4333C43d|eCCCCCCCCCd|e544C5444Cd|e433C4333Cd|eCCCCCCCCCd|eeFFeeFFeed|ddddddddddc",
    mirror_dust="...dddd....F|..d5554d..FF|.d5F5544d..F|.d5F54443d..|.d5544433d..|.d4444332d..|..d43332d...|...dccc.....|.F..dc......|....dc..F...|....dc......|....cb......",
    upside_bulb="....5554....|..55544433..|.555fe44433.|.55feed4433.|55feeedd4332|544.fe444332|5444fe444332|4444fe443332|.444ed43332.|.3444433322.|..33333222..|....222.....",
    confetti="..E...f..E..|f...E...f...|..f...F...E.|.E..f...E...|...55F.f..F.|..5f554..E..|.55f5544....|.54f54443...|55f544433...|54f4443.....|5f443.......|443.........",
    hen_dream="....ee.e....|...edeed....|....5554....|...5544443..|..55044403..|..55444443..|..554EE4433.|.5544DD4433.|.5544ee4433.|.5544444433.|.4444444332.|..33333322..|...E..E.....",
    mouse_tonic="....dd......|....cc......|.ee.DD.ee...|e55eFDe44e..|e545554443..|.54444443...|.5044404333.|.54444443333|..44ee43333.|...443333..3|....2222.33.",
    giant_broth="..FF....FF..|.FEEF..FEEF.|..FED..EEF..|....ED.DE...|.e55ED5D54d.|e5454444543c|eddddddddddc|eeddddddddcc|.eddFddFdcc.|.eddddddccc.|..ddFFFdcb..|...ccccbb...|..cc....bb..",
    ghost_milk="....dd....|....dd....|...5554...|....54....|...5554...|..555444..|.55555444.|.55C55C443|.55C55C443|.555555443|.555CC5443|.555CC4443|.5.55.44.3",
    twin_cordial="..FF....FF..|..EE....EE..|..54....ed..|..54....ed..|.5543..eedc.|55443DDeeddc|554433ceeddc|554433ceeddc|544432deddcc|544432ddddcb|.4332..dccb.",
    time_treacle="...55..54...|.5.......4..|.555555544..|.4444444433.|.44eeeed433.|.4eeeCeed33.|.4eeeCeed33.|.4eeeCCCd32.|.4eeeeeed32.|.44eeeed332.|.4444443332.|.3333333222.|..5..4......",
    moonshine=".....FE.....|.....ED.....|.....ED.....|....ECCD....|..EEbbbbDD..|.EbbbbbbbbD.|.Ebb555bbbD.|Ebb55bbbfbbD|Ebb54bbbbbbD|Ebb544bbbbbD|.Ebb4443bbC.|.Dbbb33bbbC.|..DDCCCCCC..",
    shadow_cordial="....FE......|....ED......|...5544.....|..555443....|..5e44e3....|...4443.....|..544443....|.54444433...|54.444.33.1.|4..443..3211|...4.3..211.|..54.43211..|..222221....",
    ten_ago=".....554....|.....5.3....|......4.....|...555544...|..5eeeeed3..|.5eeeEeeed3.|.5EeeEeeed3.|.4EEeEeeed3.|.4EEEEeeed2.|.4EeeeeeDd2.|.4eeeeeDdd2.|..4eeDDdd2..|...332222...",
    siege_order=".554444443..|5433333333..|.54444443...|.544ee443...|.54e44e43...|.5e4CC4e3...|.54e44e43...|.544ee443...|.54444443dd.|54444444dedd|4333333.dddc|.........cc.",
    hiring_contract="55555555....|54ddd444...F|54444444..FE|5dddd4d4.FE.|54444444FE..|5ddd4ddFE...|544444FE4...|54d4dED44...|544d4C444...|54d4d4444...|544444443...|43333333....",
    lottery_ticket=".55555555555|5dddddddddd4|5dFdddFFFFd4|5FFFddFdFFd4|4dFdddFFFFd3|5dddddddddd4|54c4c4c4c4c3|.44444444443",
    excuse_note="555555555...|5ccccccc44..|544444444.4.|5cccccc4444.|54444444444.|5cccc4E4E44.|54444EEEEE4.|5ccc4EEEEE4.|544444EEE44.|5ccccc4E444.|54444444444.|43333333333.",
    pocket_house=".....fe.....|....feed....|...feeedd...|..feeeeddd..|.feeeeedddc.|feeeeedddddc|.5544444433.|.5EE4aa4EE3.|.5ED4ab4ED3.|.5444ab4443.|.4444aa4433.|dddddddddddc|cccccccccccb",
    pepper_mill="....55......|....54......|...5543.....|..554433....|...dddc.....|...543......|..55443.....|..54443..B..|.5544433....|.5444433.B.B|.ddddddc....|.5444433B.B.|.4433332....",
    scarecrow="....eed.....|...eeddc....|.eeeddddcc..|...5544.....|...5040.....|...5444.....|5.EEEDDD..4.|55EEEDDDD44.|5..EEDDD..4.|...EEDDC....|...5.5.4....|.....c......|.....c......",
    ore_whistle="..........F.|.f......F..E|......F..E..|555555544.E.|5444444443..|54400444333.|54333e33333.|543eed3.....|543edd3.....|4443d33.....|.43333......|..222.......",
    tidy_bag="...44..33...|..4.5555.3..|.FFFFEEEDDD.|.FEEEEEDDDC.|55FEEEEDDC43|5544EEDD4433|55ff4444ff33|54f0f44f0f33|544f4444f433|544440044332|.44444443332|..33333322..",
    camera="...dd.......|..5dd55..ff.|.555555544f.|5eeeeeeeeed3|544dddd44443|54dDDDDd4443|54dDFEDd4443|54dDEDCd4443|54dDDCCd4433|544dddd44332|.3333333332.",
    volcano_curry=".....F......|...F.FE..F..|...FE55.FE..|..5FE554E5..|.55FEF55E54.|.5E5FE5E544.|eeeeeeeeeeed|eddddddddddc|.eddddddddc.|..dddddddc..|...cccccb...",
    bottled_argument="....bb......|....bb......|...EDDC.....|..E5555D.33.|.E555554D333|.E5f5f54D3a3|.E55f554D333|.E5f5f54D333|.E5555443aaa|.E555444D333|.E544443D.3.|..DCCCCC....",
    soap_bar="......EE....|..E..ED.....|.EDE...E....|..E.........|..55555554..|.5fffffff43.|.5f55f55f433|.5ff5f5ff433|.44444444433|.44444444332|..333333322.|.....E..E...",
    statue_syrup=".....ee.....|.....dd.....|...444433...|..54444433..|..54044033..|..54444433..|..54443333..|...440033...|...443333...|.5544443332.|554444433332|dddddddddddc|cccccccccccb",
    back_pay="..E...F.....|....E..E....|..dddddddd..|..dFEFEFEd..|..d555554d..|..d5f5f44d..|..d55f544d..|...d5444d...|...d4443d...|....d43d....|.....dd.....|.....dc.....|...ddddcc...",
    listeners_squash="...dddd.....|...d..d.....|..555555....|..5FFFF4....|..FFFFFE44..|..FFFFEE4e4.|.5FFFFEE4.e4|.5FEEEEE4e.4|.4EEEEEE4.e4|.4EEEEED3e4.|.4EEEEDD33..|..3DDDD3....|...3333.....",
    tea_for_two="....E..E....|...E..E.....|....E..E....|.5555.ffff..|.5443.fddc..|54443fdddcf.|5.443f.ddcf.|.5443.fddc..|..433..dcc..|.55555ffffc.|..EEEEDDDD..",
    treasure_map="55554...5555|544454444443|54e4443334C4|544e444C4C43|54444e4DC443|5D44444C4C43|5DD4e44C44C3|54D4e4433443|544eD4444443|54444DD44443|33333..33333",
    one_way_door="..55555554..|.5eeeeeee43.|.5eccccce43.|.5ecdddce43.|.5ecdddce43.|.5eccccce43.|.5eeeeeFe43.|.5eccccce43.|.5ecdddce43.|.5ecdddce43.|.5eccccce43.|.5eeeeeee43.|.4444444443.|BBBBBBBBBBBB",
    eviction_notice="...FF.......|55555555554.|5ffffffff43.|5feeeeeef43.|5ffffffff43.|54444444443.|5444bb44443.|54bbbbbb443.|54b4bb4b443.|544bbbb4443.|544b44b4443.|5bb4444bb43.|43333333333.",
    chain_letter="55555554....|5eddddd4....|54e4d443....|5444d4555554|544444eddddd|43333354e4d3|..F..5444d43|.F.F.5444443|F...F4333333|E.FF.E.F....|.E..E.E.F...|..EE...F....",
    merchant_bell=".....F......|....F.E.....|....55......|...5543.....|..555443..E.|..554433.E..|.55544433...|.55444433..E|.55444433.E.|5554444433..|eeeeeeeeed..|....DC......",
    zipline_kit="ee........ee|dc55....44dc|dc..5544..dc|dc...FE...dc|dc...ED...dc|dc.FFFFFE.dc|dc.....E..dc|dc....FE..dc|dc.FFEE...dc|dc........dc|dc........dc|cb........cb",
    camp_kettle="....dddd....|...d....d...|..5555555...|.555444443..|.5544444433.|.4444444333.|..44444333..|....F.E.....|...FFEFE....|..FEFFEEDD..|.ccEFFEDcc..|bbccccccccbb",
    rally_banner="..dd........|..dcffffff..|..dc55555544|..dc55F55444|..dc5FFF5443|..dcFFFFF443|..dc5FFF544.|..dc55F55443|..dc55555444|..dc.4...4..|..dc........|..dc........|..cb........",
    trampoline="....5555....|..55444433..|.5544444433.|554444444433|eeeeeeeeeeee|dFdFdFdFdFdF|cccccccccccc|d..d....d..d|d..d....d..d|c..c....c..c",
    pond_bottle="....dd......|....cc......|...FEED.....|..F~~~~D....|.F~~~~~~D...|F5e5555455D.|F55555544dD.|F5544fe44dD.|F554feee44D.|F5544fe444D.|.E444444DC..|..DCCCCCC...",
    long_lunch="..555555....|.55ee5ee44..|.5e55e5544..|.5544444433.|ffffffffffff|EDDEDDEDDEDD|FFFFFFFFFFFE|.4444444433.|.3333333322.|aaaaaaaaaaaa",
    hour_sandwich=".....55.....|....5544....|...554443...|..55c44c33..|.55444c4433.|554444cc4433|FEFEFEFEFEFE|ffeffeffeffe|DDDDDDDDDDDD|.4444444433.|..33333333..",
    builders_lunch=".....dd.....|....d..d....|.555555555..|55f5555f543.|54444444443.|5EEEFFEEE43.|5EFFFFFFE43.|54F5FF5F443.|54FFFFFF443.|44444444433.|43333333332.|.222222222..",
    road_dumplings="..E..E..E...|.E..E..E....|...5555.....|..554544....|.55455444...|.544444555..|5544445545..|.5554455544.|555455444443|ffffffffffff|.eddddddddc.|..cccccccb..",
    pillow_pancakes="....FFF.....|...FFFE.....|..EdddddE...|.555dd5dd44.|55555d55d443|4444444dd443|.5555554d43.|5555555444d3|44444444443d|.5555555544.|555555544443|.4444444433.",
    marrow_roast=".FF...FF....|FEEF.FEEF...|.FEEFEEF....|..5EE554....|.5555544443.|55e5554e4433|5554e4444433|554444e44332|.4e4444433e.|..444443332.|ddddddddddddd|.cccccccccc.",
    moon_mousse="......F.....|.....5554...|....5544....|...554..F...|...554......|..e5544..d..|.eee55554dd.|.eFeee44ddd.|..eeeeeddd..|...FEFEFE...|....EED.....|.....D......|...FEEDD....",
    iron_ration=".5555555554.|5ffffffff543|5f5dd5dd5f43|5f5555555f43|5fFFFFFFFf43|5fFEEEEEFf43|5fFFFFFFFf43|5f5555555f43|5ffffffff443|444444444433|.3333333332.",
    breath_sponge="...ffffff...|..f......e..|...eeeeee...|....5555....|F..555544..F|FF55555444FF|FFF5E5E54FFF|.FF555444FF.|..55555444..|..54444443..|.EEEEEEEEEE.|...DDDDDD...",
    banquet="...F....F...|...E.55.E...|...E5544E...|..dE5444Ed..|.5deeddedd4.|55e5ddcdde44|54eeddcccc43|FFFFFFFFFFFF|EFEEEFEEEFEE|EEEEEEEEEEEE|.D.D....D.D.|.C..C..C..C.",
    recall_chalk=".......555..|......55543.|.....55543..|....55543...|...55543....|..55543.....|..5543......|...43.......|.eeeeeeee...|e........e..|e...ee...e..|.eeeeeeee...",
    block_paint=".....ddd....|....d...d...|..5d5555d4..|.5AABBCCDD4.|.55555555 43.|.5FFeeAA443.|.5FFe.Aa443.|.5F5e44a443.|.545e44a443.|.544444a433.|.4444444433.|..33333332..",
    copy_stamp="....555.....|...55443....|...54443....|....443.....|....443.....|...55443....|..eeeeeed...|.eddddddddc.|.cccccccccb.|............|.FF.FF.FF.F.|.F..F..F..F.",
    weather_vane="......ff....|....55fe....|..5555fee...|.55ff55f44..|5..5555444..|...554443...|....443.....|EEEEEEEEEED.|.....D....ED|E....D......|DE...D......|....DDD.....",
    music_box=".......F..F.|.F....FE.FE.|FE....FE.F..|5555555555..|5eeeeeee443.|5444444433dd|555555554d.d|5fdfdfdf43..|5dfdfdfd43..|544444444332|533333333332|22222222222.",
)
for k, v in ART.items(): paint.ITEMS[k] = v.split('|'); wk.ITEMS.add(k)


def toy(id, name, colors, lore, stack=16): item(id, name, id, colors, lore, kind='tool', use=id, stack=stack)


# --- thrown -----------------------------------------------------------------------------------------------------------
toy('storm_jar', 'Bottled Winter Storm', ['#5b6b94', '#e8762c', '#cfe6f0'], 'Throw it: six bolts of lightning hit the enemies there, twice as hard over water. Egon Fitch corked it where the warm pipe meets the winter.')
toy('bee_jar', 'Jar of Bees with Opinions', ['#f2b62e', '#3a2a1e', '#cfe6f0'], 'Throw it at enemies: five bees sting them and leave you alone. From Cyril Moss, whose bees have opinions.')
toy('pocket_cage', "Mr Bellamy's Folding Cage", ['#c9a24e', '#2b2440', '#ffffff'], 'Throw it at a small or weak enemy to catch it. Throw it again, and it fights for you for a minute. Mr Bellamy built it for a lion that is always on holiday.')
toy('glue_bomb', 'Undecided Glue', ['#e3cf8e', '#8a5f35', '#fbf4d8'], "Throw it: enemies there stick together, and hitting one hurts them all. From the Maker's bench. Nobody told it what to hold.")
toy('teacup_hole', 'Hole in a Teacup', ['#f3f1ea', '#5c7fd0', '#14101f'], 'Throw it: everything near is pulled in, and then it bursts. Bell One put an empty cup on her scale, and it weighed more than the scale.')
toy('wall_card', 'Wall, First Draft', ['#c4553a', '#f3ead2', '#7a2c22'], 'Puts up a wall in front of you for fifteen seconds. Look down and it is a floor, also while you fall. Margin never drew the other side.')
toy('mirror_dust', 'Heatglass Dust', ['#ffd9a0', '#d7a83e', '#ffffff'], 'For eight seconds, whatever is shot at you flies back to whoever shot it. Ruth Anvers dropped a pane and swept it up.')
toy('upside_bulb', 'Upside-Down Harbour Lamp', ['#6f86b8', '#f3e6a8', '#9fd0e8'], 'Throw it: enemies there fall upwards for two seconds, and then down again. You only float. Ster Five lost a tide once and wired this to call it back.')
toy('confetti', "Bellamy's Grand Finale", ['#e8476a', '#ffd23f', '#3fb6e8'], 'Throw it: everybody there dances for five seconds and cannot hit you. Bosses do not dance. Mr Bellamy has the finale and not yet the show.')
toy('hen_dream', 'A Dream About Hens', ['#fbf6ea', '#e23b3b', '#f2a52e'], "Throw it: up to four enemies are hens for eight seconds. Somebody in Tibby Crumb's ward dreams this every night.")

toy('bottled_argument', 'Bottled Argument', ['#a8442f', '#4a2a24', '#ede6d3'], 'Throw it: the enemies there fight each other. Sib of Crooked Mile corked it at the Short Bridge. It is about a goat.')
toy('soap_bar', "Dora's Brass Soap", ['#f3dfae', '#a8703a', '#e8f0ef'], 'Throw it: the floor gets wet. Enemies slip on it, and you slide fast. Goes well with lightning. Dora Finch polishes nine miles of railing with it.')

# --- poured -----------------------------------------------------------------------------------------------------------
toy('mouse_tonic', 'Mouse Tonic', ['#b9b3ad', '#f0a0b0', '#cfe6f0'], 'You are as small as a mouse for half a minute, and enemies hardly notice you. The Conservator dusts the small models with it, from inside.')
toy('giant_broth', 'Knucklebone Broth', ['#9c4a2f', '#6e7f3a', '#f5efdf'], "You are a giant for fifteen seconds, and every step hits whoever stands there. Dock Harrow boils it on a giant's knuckle.")
toy('ghost_milk', 'Ghost Milk', ['#f5efdf', '#8fa3b5', '#2c3050'], 'Takes you through one wall, floor or ceiling, the one you look at. Candlemas Roe puts it out for visitors who never learned to use the door.')
toy('twin_cordial', 'Twin Cordial', ['#c94f3d', '#4c78a8', '#f5efdf'], 'A second you stands beside you for 25 seconds and copies every hit. Medlar Boyce always pours two and never knew why.')
toy('time_treacle', 'Clock Treacle', ['#b9791f', '#f7efdc', '#2e2118'], 'For seven seconds every enemy near you is slow, and so are their arrows. Septimus Twelvetrees oils the clocks with it.')
toy('moonshine', 'Moonshine', ['#f6ecb4', '#26305e', '#9fc0e8'], 'For 45 seconds you jump as high as a house, and landing hard hurts others and not you. Dot Four says it is only lemonade.')
toy('shadow_cordial', 'Shadow Cordial', ['#2a2540', '#6d9048', '#efd28a'], 'You jump to where you look. Your shadow stays, enemies hit it, and it bursts. Wick of Lower Lamps collects the ones the caravan leaves behind.')
toy('ten_ago', 'Tea from Ten Seconds Ago', ['#d7b25a', '#fbf5e4', '#7a1f2b'], "Puts you back where you were ten seconds ago, as healthy as you were. You had this tea at Winnie Tupper's, and you liked it.")

toy('statue_syrup', 'Everwell Syrup', ['#e2d7c3', '#a79bb5', '#e7b84a'], 'You are marble for four seconds: nothing hurts you, and you heal. Wait Barlow had some on a ladder and is still there.')
toy('back_pay', 'Back Pay, Bottled', ['#d0a045', '#c3c8cc', '#fff3b8'], 'For a minute and a half, the next six enemies you beat give you marks. Two hundred years of wages for the Third, never counted out.')
toy('listeners_squash', "Listeners' Squash", ['#8a5a3a', '#e8c9a8', '#ff9a3a'], 'For half a minute you see enemies and chests through walls. Dell Rusk drinks one before putting an ear to the pipe.')
toy('tea_for_two', 'One Place Too Many', ['#e8788a', '#6aa8d8', '#ffffff'], 'Heals you a bit, and a lot when friends or pets stand near. Bram Odel lays one cup more than he has guests, every evening.')

# --- signed -----------------------------------------------------------------------------------------------------------
toy('siege_order', 'Order for One Siege Shot', ['#d8cba6', '#e8762c', '#3a383d'], 'Look at a place up to a hundred steps away: a huge stone lands there a moment later. The Third has waited two hundred years for somebody to sign one.')
toy('hiring_contract', 'Contract for One Show', ['#f7f1e0', '#2e3a66', '#c9a24a'], 'A miniboss you have beaten fights for you for 45 seconds. Crouch and use it to choose another. Mr Bellamy signs anybody who loses nicely.')
toy('lottery_ticket', 'Even Odds Ticket', ['#efd28a', '#a8442f', '#ffffff'], 'Gives you something at random, mostly good. One of the prizes is hens. Bettany of Even Odds prints them and has never lost.', 64)
toy('excuse_note', 'Excuse Note', ['#fbf7f0', '#8f7fb0', '#e7b84a'], 'Carry it, and it saves you once when you would die. The next one waits five minutes. "Please excuse the bearer from dying today." Silence Dray, House of Audit.')

toy('treasure_map', "Tolly's Spare Map", ['#e8cf94', '#4a6a98', '#d0382c'], 'Shows you an X. Walk there and dig: a chest is buried under it. Tolly Rule drew it without looking up.')
toy('one_way_door', 'One-way Door', ['#8f7a55', '#a8442f', '#efd28a'], 'Takes you to the nearest friend, or to your bed if you are alone. Nan Underbeam has six floors and one door too many.')
toy('eviction_notice', 'Notice of Removal', ['#f3f1ea', '#5c6672', '#c89b3c'], 'One enemy leaves at once, upwards, and what it carries stays here. Not for bosses. From the desk of Hale One, who has had bigger things fetched.')
toy('chain_letter', 'Chain Letter', ['#e9e4d4', '#e8762c', '#74787a'], 'Look at an enemy and use it: the enemy explodes, and then up to three others near it, and so on. Drummer Pike sent it to the Fourth, and the Fourth sent it on.')

# --- put down ---------------------------------------------------------------------------------------------------------
toy('pocket_house', 'House on Paper', ['#f4f1ea', '#4a78c8', '#c99a3c'], 'Puts up a small house with a bed, a stove and a chest. Use it again to fold it up, and what you left inside is kept. It never got past the plan, so it still folds.', 1)
toy('pepper_mill', 'Pepper Mill for a Long Table', ['#6b2a3a', '#b79a5b', '#3a3230'], 'Put it down: for 30 seconds it shoots pepper at the enemies near it. Laid out in the throne hall for a supper nobody came down to.')
toy('scarecrow', "Hettie's Scarecrow", ['#e0b64a', '#7a4a2a', '#c2403a'], 'Put it down in a fight: enemies hit it and not you, and then it blows up. Hettie Cobb taught it what she says to crows.')
toy('merchant_bell', "Pell Quickly's Bell", ['#f2c14e', '#8a5a2a', '#fff3c0'], 'Ring it, and Pell Quickly stands behind you for two minutes and sells you things like this one, from every world you have been to.')
toy('zipline_kit', 'Three-to-One Rope', ['#d8c08a', '#7a5232', '#6d9048'], 'A rope to ride on. Use it on two places up to eighty steps apart, then use a post to ride. Break a post to get it back. Ottoline of Far Paddock ties it wet.')
toy('camp_kettle', 'The Little Kettle', ['#8a7a6a', '#8a5a34', '#ffb03a'], 'A fire for a minute, anywhere. You heal beside it, and what you eat there lasts twice as long. Marn Pike lends it out when the Kettle is full.')
toy('rally_banner', 'Line Flag', ['#a8442f', '#8f7a55', '#efd28a'], 'Put it down in a fight: whoever stands near it hits harder. Friends far away can come to it. Gerda of Drum Hill raises it when the line gets too long.')
toy('trampoline', 'Mattress Without a Bed', ['#56719f', '#d8d2c4', '#c99a3e'], 'Unrolls under you and throws you up. It also saves you from a long fall. Barnaby Moss put in all the springs and then ran out of evening.')
toy('pond_bottle', 'A Spoonful of Sea', ['#4a88b8', '#d3b45a', '#dfe6ea'], 'Makes a pond for two minutes, and fish jump out of it onto the grass. Eleven seas hang over the Moon, and Hob Five spilled some.')
block('bounce_shroom', 'Bounce Cap', 'moss', ['#e0483c'], shape='prop', hard=.3, light=6, sound='wool', tool=None, text='Barley Tunn ploughs around them. They grew where giants used to jump, and they miss it.', model=[
    B((6, 0, 6), (4, 5, 4), '#f1e6cf', 'plain'), B((1, 4, 1), (14, 4, 14), '#e0483c', 'plain'), B((3, 8, 3), (10, 2, 10), '#ec6a55', 'plain'), B((2, 7.2, 3), (3, 1, 3), '#fff6e0', 'plain'), B((10, 7.2, 9), (4, 1, 3), '#fff6e0', 'plain'), B((6, 9.3, 5), (3, 1, 3), '#fff6e0', 'plain'), B((2, 3, 2), (12, 1, 12), '#f7d9a8', 'glow', True)])
block('card_wall', 'Card Wall', 'bricks', ['#c4553a', '#f3ead2'], hard=1, sound='paper', drops=None)
block('mill_prop', 'Pepper Mill at Work', 'planks', ['#6b2a3a'], shape='prop', hard=.5, sound='wood', drops=None, model=[
    B((3, 0, 3), (10, 3, 10), '#6b2a3a', 'wood'), B((4.5, 3, 4.5), (7, 6, 7), '#7d3546', 'wood'), B((3.5, 8, 3.5), (9, 2, 9), '#b79a5b', 'metal'), B((4, 10, 4), (8, 4, 8), '#6b2a3a', 'wood'), B((6, 14, 6), (4, 2, 4), '#b79a5b', 'metal'), B((6, 5, 2), (4, 3, 3), '#3a3230', 'metal'), B((4.6, 11, 3.6), (2, 2, 1), '#ffffff', 'glow', True), B((9.4, 11, 3.6), (2, 2, 1), '#ffffff', 'glow', True)])
block('party_hat', 'A Hat for the Finale', 'cloth', ['#e8476a'], shape='prop', hard=.2, sound='wool', drops=None, model=[B((3.5, 0, 3.5), (9, 3, 9), '#e8476a', 'cloth'), B((4.6, 3, 4.6), (6.8, 3, 6.8), '#ffd23f', 'cloth'), B((5.8, 6, 5.8), (4.4, 3, 4.4), '#3fb6e8', 'cloth'), B((6.8, 9, 6.8), (2.4, 2.4, 2.4), '#ffffff', 'glow', True)])
block('soap_film', 'Soap Film', 'ice', ['#dff1f6', '#ffffff'], shape='carpet', hard=.1, slip=.989, solid=True, sound='slime', drops=None, tool=None)
block('trampoline_cloth', 'Mattress', 'cloth', ['#56719f', '#e8eef4'], hard=.2, bounce=1.02, sound='wool', drops=None, tool=None)
block('pond_rim', 'Pond Rim', 'moss', ['#7a9a5a', '#a8a294'], hard=.5, sound='moss', drops=None)
block('x_mark', 'The X', 'cloth', ['#d0382c'], shape='prop', hard=-1, sound='wool', drops=None, light=9, use='dig', model=[B((1, 0, 6), (14, .8, 4), '#d0382c', 'plain', turn=('y', 45)), B((1, .1, 6), (14, .8, 4), '#e04a3a', 'plain', turn=('y', -45))])
block('rope_post', 'Rope Post', 'log', ['#7a5232'], shape='prop', hard=.8, sound='wood', drops=None, use='ride_rope', model=[B((6, 0, 6), (4, 30, 4), '#7a5232', 'wood'), B((5, 28, 5), (6, 3, 6), '#d8c08a', 'cloth'), B((4, 0, 4), (8, 2, 8), '#5a3a22', 'wood')])
block('banner_prop', 'Banner', 'cloth', ['#a8442f'], shape='prop', hard=.5, sound='wool', drops=None, model=[B((7.2, 0, 7.2), (1.6, 32, 1.6), '#8f7a55', 'wood'), B((1, 14, 7.4), (14, 16, 1), '#a8442f', 'cloth'), B((1, 10, 7.4), (4, 4, 1), '#a8442f', 'cloth'), B((11, 10, 7.4), (4, 4, 1), '#a8442f', 'cloth'), B((5.5, 19, 7), (5, 6, 1.8), '#efd28a', 'glow', True), B((0, 28.6, 7), (16, 1.4, 2), '#8f7a55', 'wood'), B((7, 30, 7), (2, 2, 2), '#efd28a', 'glow', True)])
block('statue', 'You, in Stone', 'stone', ['#ece2d0'], shape='prop', hard=.5, sound='stone', drops=None, model=[B((2, 0, 2), (12, 3, 12), '#cbbda6', 'stone'), B((5, 3, 6), (6, 10, 4), '#ece2d0', 'stone'), B((4, 13, 6), (8, 10, 4), '#f3ecdd', 'stone'), B((1.5, 15, 5), (3, 9, 3), '#ece2d0', 'stone'), B((11.5, 19, 5), (3, 9, 3), '#ece2d0', 'stone'), B((4.5, 23, 4.5), (7, 7, 7), '#f7f1e4', 'stone'), B((6, 26, 4), (1.4, 1.4, 1), '#a79bb5', 'stone'), B((8.8, 26, 4), (1.4, 1.4, 1), '#a79bb5', 'stone')])
mob('straw_man', "Hettie's Scarecrow", mood='calm', move='still', voice='wood', hits=3, hurts='light', body=[
    P('body', (0, 12, 0), [B((-4, 0, -2), (8, 12, 4), '#c2403a', 'cloth'), B((-1, -12, -1), (2, 12, 2), '#7a4a2a', 'wood'), B((-4.5, -2, -2.5), (9, 3, 5), '#e0b64a', 'fur')], role='body'),
    P('head', (0, 24, 0), [B((-4, 0, -4), (8, 8, 8), '#e8cf8a', 'face:angry'), B((-7, 7, -7), (14, 1, 14), '#7a4a2a', 'cloth'), B((-3.5, 8, -3.5), (7, 5, 7), '#7a4a2a', 'cloth')], role='head'),
    *[P(f'arm_{n}', (s * 4, 22, 0), [B((0 if s > 0 else -10, -1.5, -1.5), (10, 3, 3), '#c2403a', 'cloth'), B((10 if s > 0 else -13, -2, -2), (3, 4, 4), '#e0b64a', 'fur')], role='sway') for n, s in (('l', 1), ('r', -1))]], text='It started it.')

# --- useful -----------------------------------------------------------------------------------------------------------
toy('ore_whistle', 'Seam Whistle', ['#c89a4a', '#ff8a2a', '#5a3a30'], 'Shows you the ore near you through the rock, each kind with its own note. Ola Pym blows it and the seam answers.', 1)
toy('tidy_bag', 'Bag with Five Rooms', ['#8f7a55', '#ede6d3', '#6d9048'], 'Sorts your bag, and puts things into chests within eight steps that already hold the same. Marl of the Bread Stair keeps a house in hers.', 1)
toy('recall_chalk', "Iddo's Chalk", ['#f6f3e6', '#6d9048', '#a8442f'], "Draws a circle. Use it again anywhere in the same world, and you are back in the circle. Iddo of Cutter's Row teaches geography with it.")
toy('block_paint', 'Paint by Jot', ['#c9ced6', '#4a78c8', '#d8483c'], 'Paints up to 32 blocks of wool, glass, concrete or terracotta that touch. Crouch and use it for the next colour. Mixed from the colours Jot has so far.', 64)
toy('copy_stamp', 'Stamp out of Drawer 114', ['#8a5f35', '#5d6975', '#4a78c8'], 'Copies a building. Crouch and use it on two corners, then use it to build the same thing out of the blocks in your bag. There was one in Drawer 114.', 1)
toy('weather_vane', "Wilf's Weather Vane", ['#8a94a0', '#4a6a98', '#c9a24e'], 'Changes the weather: rain, then thunder, then sun. In a world without weather it makes a wind that carries you. Wilf Tarn has had enough of all of it.', 1)
toy('music_box', "Bed Twelve's Music Box", ['#3a4a7c', '#f3d98b', '#e8c8ff'], 'For ten seconds nobody near you wants to fight. Whoever is hit stops listening. Mabel Lamb winds it when bed twelve is on the turn.', 1)
toy('camera', "The Cataloguer's Eye", ['#7a4a34', '#cfa55a', '#9db9bd'], 'Takes a picture of what you see and uses up one sheet of paper. Hang it in an item frame. If it is not in the record, it did not not happen.', 1)
food('long_lunch', 'Long Table Lunch', 'long_lunch', ['#d8a45a', '#f3dfae', '#7ab04a'], 10, 1.2, [], 'For four minutes you have three more hearts, and you heal while you crouch. Bram Odel says sit, so you sit.')
food('hour_sandwich', 'Sandwich of a Later Hour', 'hour_sandwich', ['#e8c88a', '#e0786a', '#8ab85a'], 9, 1.0, [], 'For four minutes, one hit in every 25 seconds does nothing to you. Mrs Pound made it before you were hungry.')
food('builders_lunch', "Halyard's Lunch Tin", 'builders_lunch', ['#c43a34', '#e8e4da', '#f2c86a'], 9, 1.0, [], 'For four minutes you reach four blocks further and dig almost twice as fast. Eaten up on the crane, where everything is far away.')
food('road_dumplings', 'Walking Dumplings', 'road_dumplings', ['#f0dcae', '#8a5a34', '#e8f0f4'], 9, 1.0, [], 'For four minutes you get faster with every step, until you stop. Dob of the Bread Stair makes them to be eaten walking.')
food('pillow_pancakes', 'Pillow Pancakes', 'pillow_pancakes', ['#eab868', '#c4742a', '#fff6d8'], 9, 1.0, [], 'For four minutes no fall hurts, and you bounce. The watch keeps a stack warm, in case somebody wakes up.')
food('marrow_roast', 'Marrow Roast', 'marrow_roast', ['#a8482e', '#6a7a4a', '#f4ecd8'], 11, 1.1, [], 'For four minutes every enemy you beat gives you a heart and some armour. Dock Harrow serves it with a story about whoever it was.')
food('moon_mousse', 'Tied-Down Mousse', 'moon_mousse', ['#f6efc8', '#8a94d8', '#dfe8f4'], 8, 1.0, [], 'For four minutes you weigh half and jump further, and some of the enemies you hit float away. Nan Two serves it on a string.')
food('iron_ration', 'Iron Ration', 'iron_ration', ['#8b929a', '#5a6066', '#e8762c'], 9, 1.4, [], 'For four minutes you take less damage, and whoever hits you gets hurt. You clank. Olga from Canteen says it was voted.')
food('breath_sponge', 'Held-Breath Sponge', 'breath_sponge', ['#fbf7f0', '#e7b84a', '#bfd7e6'], 9, 1.0, [], 'For four minutes long falls turn into flying where you look. Crouch to drop. Temperance Gow holds her breath while it rises.')
food('banquet', 'Supper for One', 'banquet', ['#6b2a3a', '#5a9a4a', '#e8c050'], 16, 1.4, [], 'Gives you the effects of three dishes from the other worlds at once. The kitchen chooses which. Kept warm for somebody who is always about to come down.')
food('volcano_curry', "Stoker's Curry", 'volcano_curry', ['#f0622a', '#4a3a5a', '#ffd24a'], 10, 1.0, [('fire_resistance', 240, 0)], 'For four minutes you breathe fire at whoever stands close, and fire does not hurt you. After this the pipes feel cold.')

# --- made of ----------------------------------------------------------------------------------------------------------
SHEET = 'minecraft:paper'
for out, n, *parts in (
        ('storm_jar', 2, 'glass_bottle*2', 'copper_ingot', 'buried_sun:slag_shard'), ('bee_jar', 2, 'glass_bottle*2', 'sugar', 'dandelion', 'museum:paper_dust'), ('pocket_cage', 2, 'iron_nugget*6', 'string', 'wheat_seeds'),
        ('glue_bomb', 3, 'workshop:glue', 'clay_ball*2', 'gunpowder'), ('teacup_hole', 2, 'flower_pot*2', 'borrowed_moon:staple_iron', 'amethyst_shard'), ('wall_card', 4, 'minecraft:paper*2', 'workshop:ink_drop', 'brick*2'),
        ('mirror_dust', 3, 'glass*2', 'buried_sun:slag_shard', 'gold_nugget'), ('upside_bulb', 3, 'glass*2', 'borrowed_moon:bag_silk', 'glowstone_dust'), ('confetti', 4, SHEET + '*2', 'gunpowder', 'red_dye', 'yellow_dye'), ('hen_dream', 2, 'egg*2', 'sleeping_kingdom:dream_thread', 'wheat_seeds'),
        ('mouse_tonic', 2, 'glass_bottle*2', 'wheat', 'museum:paper_dust'), ('giant_broth', 2, 'bowl*2', 'bone_orchard:marrow_fat', 'beef', 'potato'), ('ghost_milk', 2, 'glass_bottle*2', 'milk_bucket', 'bone_orchard:grave_plaster'), ('twin_cordial', 2, 'glass_bottle*2', 'bone_orchard:milk_tooth', 'poppy', 'cornflower'),
        ('time_treacle', 2, 'glass_bottle*2', 'sugar*2', 'museum:clock_spring'), ('moonshine', 2, 'glass_bottle*2', 'potato*2', 'borrowed_moon:lunar_fragment'), ('shadow_cordial', 2, 'glass_bottle*2', 'last_migration:sorrel_leaf', 'coal'), ('ten_ago', 2, 'glass_bottle*2', 'redstone*2', 'museum:clock_spring'),
        ('siege_order', 2, 'minecraft:paper*2', 'seventh_expedition:line_rivet', 'cobblestone*4', 'gunpowder'), ('hiring_contract', 2, SHEET + '*2', 'feather', 'coin*4'), ('lottery_ticket', 1, 'minecraft:paper', 'last_migration:sorrel_leaf', 'coin*4'), ('excuse_note', 1, 'minecraft:paper', 'false_heaven:ledger_quill', 'spilled_ink', 'gold_ingot'),
        ('pocket_house', 1, 'minecraft:paper*3', 'workshop:ink_drop', 'oak_planks*4', 'chest'), ('bounce_shroom', 1, 'red_mushroom*2', 'bone_orchard:cord_fibre'), ('pepper_mill', 2, 'oak_planks*3', 'empty_throne:candle_wax', 'gunpowder', 'coal'), ('scarecrow', 2, 'hay_block', 'stick*2', 'carved_pumpkin'),
        ('bottled_argument', 2, 'glass_bottle*2', 'last_migration:kneeroot_root', 'red_dye'), ('soap_bar', 3, 'charcoal', 'bone_meal*2', 'museum:paper_dust'),
        ('statue_syrup', 2, 'glass_bottle*2', 'false_heaven:marble_dust', 'sugar'), ('back_pay', 2, 'glass_bottle*2', 'seventh_expedition:line_rivet', 'gold_nugget*3'), ('listeners_squash', 2, 'glass_bottle*2', 'pumpkin', 'buried_sun:moth_dust'), ('tea_for_two', 2, 'glass_bottle*2', 'oxeye_daisy', 'sugar'),
        ('treasure_map', 1, SHEET + '*2', 'red_dye', 'coin*3'), ('one_way_door', 1, 'oak_door', 'last_migration:treadwool', 'red_dye'), ('eviction_notice', 2, 'minecraft:paper*2', 'borrowed_moon:staple_iron', 'red_dye'), ('chain_letter', 2, 'minecraft:paper*2', 'seventh_expedition:line_rivet', 'gunpowder'),
        ('merchant_bell', 1, 'gold_ingot', 'stick', 'coin*2'), ('zipline_kit', 1, 'last_migration:treadwool', 'string*4', 'stick*4'), ('camp_kettle', 2, 'campfire', 'buried_sun:slag_shard', 'iron_nugget*4'), ('rally_banner', 1, 'last_migration:treadwool*2', 'red_dye', 'stick*2'), ('trampoline', 2, 'white_wool*2', 'sleeping_kingdom:eider_down', 'iron_nugget*3'), ('pond_bottle', 2, 'glass_bottle*2', 'water_bucket', 'borrowed_moon:fish_oil'),
        ('recall_chalk', 2, 'chalk_stick*2', 'last_migration:sorrel_leaf'), ('block_paint', 8, 'red_dye', 'yellow_dye', 'blue_dye', 'workshop:ink_drop', 'bucket'), ('copy_stamp', 1, 'oak_planks*2', 'workshop:ink_drop*2', 'workshop:tacksteel'), ('weather_vane', 1, 'copper_ingot*3', 'feather', 'stick'), ('music_box', 1, 'oak_planks*3', 'sleeping_kingdom:silver_thread', 'gold_ingot'),
        ('ore_whistle', 1, 'copper_ingot*2', 'buried_sun:cog', 'stick'), ('tidy_bag', 1, 'leather*3', 'last_migration:treadwool', 'string'), ('camera', 1, 'oak_planks*4', 'glass', 'museum:clock_spring', 'iron_ingot')): recipe(out, n, *parts)
for out, *parts in (
        ('long_lunch', 'bread', 'apple', 'carrot', 'baked_potato'), ('hour_sandwich', 'bread', 'egg', 'cooked_beef', 'museum:paper_dust'), ('builders_lunch', 'bread', 'cooked_porkchop', 'apple', 'workshop:tack_scrap'), ('road_dumplings', 'bowl', 'wheat*2', 'last_migration:barley', 'cooked_mutton'),
        ('pillow_pancakes', 'wheat*2', 'egg', 'honey_bottle', 'sleeping_kingdom:eider_down'), ('marrow_roast', 'cooked_beef', 'bone*2', 'potato', 'bone_orchard:marrow_fat'), ('moon_mousse', 'bowl', 'milk_bucket', 'sugar', 'borrowed_moon:lunar_fragment'),
        ('iron_ration', 'bread', 'cooked_beef', 'iron_ingot', 'seventh_expedition:waitwheat'), ('breath_sponge', 'egg*2', 'sugar', 'wheat', 'false_heaven:marble_dust'), ('banquet', 'bread', 'cooked_beef', 'golden_carrot', 'empty_throne:dock_leaf')): recipe(out, 1, *parts, at='cook')
recipe('volcano_curry', 1, 'bowl', 'beef', 'potato', 'buried_sun:sootcap_cap', at='cook')

feat('storm_in_teacup', 'A Storm in a Teacup', 'Break a bottled winter storm over a hole in a teacup', title='the Overreacting')
feat('full_pantry', 'One of Everything', 'Use 25 different things out of the pantry', title='the Well-Stocked', count=25)
feat('second_breakfast', 'Second Breakfast', 'Eat 20 different dishes of these worlds', title='of the Second Helping', count=20)
feat('digger', 'X Marks the Spot', 'Dig up five treasures with genuine maps', title='the Genuine', count=5)
feat('say_cheese', 'Say Cheese', 'Photograph a boss who would rather hit you')
feat('no_vacancy', 'No Hard Feelings', 'Win a fight with a hired miniboss at your side')

# --- who sells it -----------------------------------------------------------------------------------------------------
C = lambda id, n, marks: (f'coin*{marks}', f'{id}*{n}')
SETTLED = ['keep', 'free', 'share']
npc('pell', 'Pell Quickly', 'Buys halves of ideas', voice=1.25, look=person('#c98a62', '#6a3a22', '#3f7a56', '#5a4636', style='coat', hat='brim'),
    idle=['Everything must go. I must go.', 'No refunds. No returns. No loitering, me first.', 'Cyril Moss wants the jars back. The bees do not.', 'That one bites. Three marks.', 'Septimus says I am late. I sold him that clock.'],
    shop=[  # Finds.java shows only what lies along the open roads
          C('merchant_bell', 1, 3), C('confetti', 3, 3), C('tea_for_two', 2, 4), C('scarecrow', 1, 4), C('pocket_cage', 1, 4), C('treasure_map', 1, 6), C('hiring_contract', 1, 8), C('weather_vane', 1, 10),
          C('bee_jar', 2, 3), C('soap_bar', 2, 3), C('mouse_tonic', 2, 4), C('time_treacle', 1, 7), C('ten_ago', 1, 6), C('camera', 1, 14),
          C('glue_bomb', 2, 3), C('wall_card', 4, 3), C('block_paint', 4, 3), C('pocket_house', 1, 24), C('copy_stamp', 1, 14),
          C('storm_jar', 2, 5), C('mirror_dust', 2, 4), C('listeners_squash', 2, 4), C('camp_kettle', 2, 4), C('ore_whistle', 1, 12),
          C('shadow_cordial', 2, 5), C('bottled_argument', 2, 4), C('one_way_door', 1, 5), C('rally_banner', 1, 5), C('recall_chalk', 1, 3), C('lottery_ticket', 1, 4), C('zipline_kit', 1, 5), C('tidy_bag', 1, 12),
          C('hen_dream', 2, 4), C('trampoline', 2, 4), C('music_box', 1, 14),
          C('giant_broth', 1, 5), C('ghost_milk', 1, 4), C('twin_cordial', 1, 5), C('bounce_shroom', 1, 4),
          C('moonshine', 1, 4), C('upside_bulb', 2, 5), C('teacup_hole', 1, 5), C('eviction_notice', 1, 5), C('pond_bottle', 1, 4),
          C('siege_order', 1, 5), C('chain_letter', 1, 5), C('back_pay', 1, 9),
          C('statue_syrup', 2, 5), C('excuse_note', 1, 12), C('pepper_mill', 1, 5)],
    talk=[node(when={'workshop:resolution': SETTLED}, text=['You rang! Have you heard? Somebody finished something.', 'A few of them come out of the Workshop whole now. Three halves of a kind and twelve marks, and I bring you one that does not run out.'],
               ask=[opt('Show me everything.', do=['shop']), opt('Have this one finished.', do=['signal:pantry:finish']), opt('Who thinks of these things?', goto='who')]),
          node(text=['You rang! They always ring.', 'Quickly now, by name and by nature. What do you need, and how loud may it be?'], ask=[opt('Show me everything.', do=['shop']), opt('Why does it all work only once?', goto='once'), opt('Who thinks of these things?', goto='who')]),
          node('once', text=['Because nobody can finish anything any more. You must have noticed. Half a bridge, half a song.', 'A half-done thing works once. So I buy the halves.'], ask=[opt('Show me everything.', do=['shop']), opt('And if somebody could finish them?', goto='whole')]),
          node('whole', text=['Then I would need a bigger coat.', 'There is a Workshop where it used to be done. Put that right, and ring me again.'], ask=[opt('Show me everything.', do=['shop']), opt('I will.')]),
          node('who', text=['People. Everybody has half an idea and nobody to tell. Dora Finch has the soap, Cyril Moss has the bees.', 'Open me a road and I ask at the other end. By Tuesday it is on my coat.'], ask=[opt('Show me everything.', do=['shop']), opt('Did you send me a parcel?', goto='parcel')]),
          node('parcel', text=['Free samples. You would not believe how many people keep them in a chest for a better day.', 'There is no better day. Throw the bees.'], ask=[opt('Show me everything.', do=['shop']), opt('I will throw the bees.')])])
