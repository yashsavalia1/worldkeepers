from wk import *

W = world('toolbox', 'The Toolbox', act=0)

INK, PAPER, BRASS, GILT = '#2b2a2d', '#ede6d3', '#b08d4c', '#e7b84a'

# --- tools: one family for every world's metal, one trick each ---------------------------------------------------------
HOW = 'Made by hand from {} and sticks. The forge makes it better and keeps its name.'

toolset('afterbrass', 'Second Thoughts', 'clock', ['#b08d4c', '#f4f1e8', '#3e5a4c', '#f6dfa0'], 'museum:afterbrass', 'clock',
        'Takes it back: right click, and the last blocks you dug are where they were. Time wants their drops back.', 0,
        pickaxe='Second Thought', axe='Splitting Headache Undone', shovel='Undertaker', find=HOW.format('Afterbrass'))
toolset('tacksteel', 'Tacksteel Set', 'tack', ['#c5d0d9', '#d9b77e', '#4f9be0', '#c99a3c'], 'workshop:tacksteel', 'swap',
        'Puts the block from your other hand into every hole it makes. Right click a block to take more of it in hand.', 0,
        pickaxe='The Replacement', axe='Tacksteel Hatchet', shovel='Filler Spade', find=HOW.format('Tacksteel'))
toolset('embersteel', 'Embersteel Set', 'ember', ['#f26a1b', '#ffc24a', '#4b3a3a'], 'buried_sun:embersteel', 'ember',
        'Everything it digs comes out smelted, and it leaves sparks in dark tunnels. Right click turns the heat off.', 1,
        pickaxe='Furnace on a Stick', axe='Kindling Axe', shovel='Ash Shovel', hoe='Breakfast Hoe', tips={'hoe': 'Right click harvests the ripe ones around and sows again. Potatoes come out baked.', 'axe': 'Fells whole trees and burns the leaves away. Right click turns the heat off.', 'shovel': 'Sand comes out as glass, clay as brick. Right click turns the heat off.'}, find=HOW.format('Embersteel'))
toolset('treadwool', 'Treadwool Set', 'felt', ['#a8442f', '#b98b4e', '#ede6d3'], 'last_migration:treadwool', 'tread',
        'Run, and it digs the tunnel in front of you. Look up or down for stairs. What it digs sticks to the wool.', 1,
        pickaxe='The Commuter', axe='Shortcut', shovel='Way Forward', hoe='The Long Row', tips={'hoe': 'Run across a meadow, and behind you it is a field.'}, find=HOW.format('Treadwool'))
toolset('dreamweave', 'Dreamweave Set', 'dream', ['#7c8fd0', '#b7a3cf', '#f3d98b'], 'sleeping_kingdom:dreamweave', 'dream',
        'Right click a wall and it dreams of being a corridor. It wakes up a few seconds later. Ore stays awake.', 1,
        pickaxe='Sleepwalker', axe='Nodding Axe', shovel='Sandman', find=HOW.format('Dreamweave'))
toolset('giantiron', 'Giantiron Set', 'bone', ['#e6dcc3', '#b98a4b', '#9c4a2f'], 'bone_orchard:giantiron_ingot', 'bone',
        'Takes whole veins, and the holes grow a knuckle of bone that ripens into one more piece.', 2,
        pickaxe='Marrow Pick', axe='Grandmother Axe', shovel="Gravedigger's Bargain", hoe='Second Harvest', tips={'hoe': 'Right click on what is green and it grows. Right click on what is ripe and it is harvested and sown.', 'axe': 'Fells whole trees. Each stump grows back into a tree while you watch.', 'shovel': 'Every few shovels it finds something somebody buried.'}, find=HOW.format('Giantiron'))
toolset('staple_iron', 'Staple Iron Set', 'moon', ['#dfe3ee', '#5c6672', '#8fb7ff'], 'borrowed_moon:staple_iron', 'moon',
        'What it digs flies to you. Right click lifts a lump of ground over your head, right click again throws it.', 2,
        pickaxe='Weightlifter', axe='Tidal Axe', shovel='Moon Scoop', hoe='Tide Rake', tips={'hoe': 'Harvests the field around you. The harvest comes to you, the seeds stay.'}, find=HOW.format('Staple Iron'))
toolset('proofsteel', 'Proofsteel Set', 'plate', ['#c3c8cc', '#e8762c', '#2b2a2d'], 'seventh_expedition:proofsteel', 'plate',
        'Crouch and dig a shape. From then on every swing digs that shape. Trees and veins still go whole. Right click makes it forget.', 2,
        pickaxe='The Precedent', axe='The Sawyer', shovel='Drill Shovel', tips={'axe': 'Fells whole trees and saws them on the way down: six planks to a log.'}, find=HOW.format('Proofsteel'))
toolset('bell_metal', 'Bell Metal Set', 'seraph', ['#f3ecdd', '#e7b84a', '#bfd7e6'], 'false_heaven:bell_metal', 'seraph',
        'Never breaks. Rings when treasure is near, faster when nearer. Right click shows it through the walls.', 3,
        pickaxe='Small Miracle', axe='Choir Axe', shovel='Rise and Shine', find=HOW.format('Bell Metal'))
toolset('gilt_lead', 'Gilt Lead Set', 'state', ['#b79a5b', '#2f5a46', '#6b2a3a'], 'empty_throne:gilt_lead', 'state',
        'Right click, and small clerks come and do it for you: a room, a tree, a vein. Right click again sends them home.', 4,
        pickaxe='Delegation', axe='Executive Axe', shovel='Ground Breaking', find=HOW.format('Gilt Lead'))

toolset('everything', 'Everything, More or Less', 'state', ['#b79a5b', '#2f5a46', '#e7b84a'], 'empty_throne:gilt_lead', 'every',
        'Pickaxe, axe, shovel and hoe, and it knows six tricks of the others. Crouch and right click for the next one. Never breaks.', 4,
        multi='Everything, More or Less', more=('false_heaven:bell_metal*2', 'seventh_expedition:proofsteel*1', 'borrowed_moon:staple_iron*1'), find='Made by hand from Gilt Lead, Bell Metal, Proofsteel and Staple Iron, at the very end.')

mob('clerk', 'Junior Clerk', person('#e9c9a4', '#2f5a46', INK, '#6b2a3a', style='coat', hair_style='short'), hits=5, mood='calm', speed=1.2, size=.55, text='Digs what it is told to. Has opinions about it.')

block('ember_spark', 'Ember Spark', 'metal', ['#f26a1b', '#ffc24a'], shape='prop', hard=.1, light=13, tool=None, solid=False, drops=None, text='Left behind by something hot, a tool or a match. It lights the tunnel and burns nothing down.', model=[
    B((7, 0, 7), (2, 1, 2), '#4b3a3a'), B((7.2, 1, 7.2), (1.6, 1.8, 1.6), '#f26a1b', glow=True), B((7.6, 2.8, 7.6), (.8, 1.4, .8), '#ffc24a', glow=True)])

loot('dug_up', [('minecraft:bone', 1, 3, .5), ('minecraft:iron_nugget', 2, 6, .5), ('minecraft:gold_nugget', 1, 6, .4), ('minecraft:emerald', 1, 2, .15), ('minecraft:diamond', 1, 1, .04), ('minecraft:clay_ball', 2, 5, .3), ('minecraft:amethyst_shard', 1, 3, .2)])

block('bench', 'Polishing Bench', 'planks', ['#8a5a3a', '#6a4028'], shape='prop', hard=2, use='toolbox:bench', text='Makes rings, amulets, belts and charms better, up to +5. Hold one and right click the bench.', model=[
    B((1, 0, 2), (2, 11, 2), '#6a4028'), B((13, 0, 2), (2, 11, 2), '#6a4028'), B((1, 0, 12), (2, 11, 2), '#6a4028'), B((13, 0, 12), (2, 11, 2), '#6a4028'),
    B((0, 11, 1), (16, 2, 14), '#8a5a3a', 'wood'), B((2, 13, 4), (7, 1, 8), '#2f5a46'), B((4, 14, 6), (3, 1, 3), GILT), B((4.8, 14.9, 6.8), (1.4, 1.2, 1.4), '#8fb7ff', glow=True),
    B((11, 13, 5), (1.5, 6, 1.5), BRASS), B((9.5, 18, 4.2), (4.5, 1, 3), BRASS), B((12.6, 13, 9), (2, 3, 2), '#c96f4a')])
recipe('bench', 1, 'minecraft:oak_planks*4', 'minecraft:gold_ingot*2', 'minecraft:amethyst_shard*1')

# --- rings: choices that add up ---------------------------------------------------------------------------------------
artifact('tack_ring', 'Tack Ring', 'ring', ['#c5d0d9', '#4f9be0'], 'HUFF wore it on a handle and nothing ever moved HUFF. | You take less harm. Twice as much less while you stand your ground.', up='Each level another 1.5% less.', rarity='common', slot='ring', act=0,
         sources={'kill:workshop:overdone': 1, 'chest:workshop:parts': .15, 'boss:workshop:nearly': .5}, find='Overdone in the Workshop keeps it. Parts chests sometimes do.')
artifact('miners_ring', "Miner's Ring", 'ring', ['#c99a3c', '#ff7a5a'], 'Worn thin by a well digger of Firstmark who said the digging was the easy part. | You dig faster, with any tool.', up='Each level another 8% faster.', rarity='common', slot='ring', act=0,
         sources={'chest:firstmark:caravan': .25, 'chest:firstmark:ruin': .25, 'kill:firstmark:mother_rut': 1}, find='Under Mother Rut near Firstmark, or in ruins and caravans.')
artifact('runners_ring', "Runner's Ring", 'ring', ['#a8442f', '#ede6d3'], "The caravan's messenger ran from the first wagon to the last with it, every hour, for nineteen years. | You run faster, and a blow on the run hits harder.", up='Each level: faster still, and 4% more on the run.', slot='ring', act=1,
         sources={'kill:last_migration:drover': 1, 'chest:last_migration:roadside': .12}, find='The Drover of the Last Migration wears it. Roadside chests have others.')
artifact('cinder_ring', 'Cinder Ring', 'ring', ['#4b3a3a', '#f26a1b'], 'A boiler woman of Stoke never took it off, and never once needed gloves. | What you hit burns. What burns takes more from you.', up='Each level: burns longer, 3% more.', slot='ring', act=1,
         sources={'kill:buried_sun:mother_soot': 1, 'chest:buried_sun:furnace': .15}, find='From Mother Soot under the Buried Sun, or out of a furnace chest.')
artifact('rime_ring', 'Rime Ring', 'ring', ['#bfe3f5', '#ffffff'], 'Found on the frozen streets above Stoke. Somebody had been waiting for somebody. | What you hit slows down. What is slow takes more from you.', up='Each level 3% more. From +3 it slows them twice as much.', slot='ring', act=1,
         sources={'kill:buried_sun:shut_off_man': 1, 'chest:buried_sun:cold': .15}, find='The Shut-Off Man of the Buried Sun, or the cold chests there.')
artifact('gamblers_ring', "Gambler's Ring", 'ring', ['#efe9d8', '#c4342b'], 'Somebody on the Second Expedition drew lots with it for who goes first. It never went first. | One blow in five counts double. One in twenty counts half.', up='Each level: doubles come 2% more often.', rarity='rare', slot='ring', act=2,
         sources={'kill:seventh_expedition:old_lesson': 1, 'chest:seventh_expedition:gap': .1}, find='Old Lesson of the Seventh Expedition, or a chest at the gap.')
artifact('glass_ring', 'Glass Ring', 'ring', ['#cfeefa', '#8fd0ee'], 'A recruit bet it would hold for one drill. It has been two hundred years of drills. | You hit a quarter harder. You take a quarter more from everything.', up='Each level you hit 5% harder. The harm stays as it is.', rarity='rare', slot='ring', act=2,
         sources={'kill:seventh_expedition:footnote': 1, 'chest:seventh_expedition:trial': .12}, find='Footnote of the Seventh Expedition, or the trial chests.')
artifact('root_ring', 'Root Ring', 'ring', ['#7a5a34', '#7ed59a'], 'A gardener of Everwell buried it with the bulbs every autumn, and dug it up every spring. | Once a second, a little of your blow comes back to you as health. The very big ones give almost nothing.', up='Each level gives back a little more.', slot='ring', act=3,
         sources={'kill:false_heaven:peacock': 1, 'chest:false_heaven:fallen_trunk': .1}, find='The Peacock of the False Heaven swallowed one. Fallen trunks may hold another.')
artifact('last_signature', 'Ring of the Last Signature', 'ring', ['#2f5a46', '#e7b84a'], 'Eight peoples signed with it. There was room for one more. | What is nearly down is down. Not the very big ones.', up='Each level it signs 2% earlier.', rarity='legendary', slot='ring', act=4,
         sources={'kill:empty_throne:arrears': 1, 'chest:empty_throne:coronation': .1}, find='Arrears of the Empty Throne wears it. The coronation chests have a spare.')

artifact('thorn_ring', 'Thorn Ring', 'ring', ['#5a7a3a', '#c94f3d'], 'Cut from the hedge around the sleeping palace. The gardener lay down with the shears still in hand. | Whoever hits you up close regrets it at once.', up='Each level they regret it more.', slot='ring', act=1,
         sources={'kill:sleeping_kingdom:head_of_table': 1, 'chest:sleeping_kingdom:linen_press': .12}, find='The Head of the Table in the Sleeping Kingdom, or a linen press.')
artifact('storm_ring', 'Storm in a Ring', 'ring', ['#5c6672', '#9fd0ff'], 'The mast keeper of District Five wore it on staple iron in every storm. Struck six times, still punctual. | Every sixth blow jumps on to three more.', up='Each level the jump hits harder. Every second level one more.', rarity='rare', slot='ring', act=2,
         sources={'kill:borrowed_moon:bailiff': 1, 'chest:borrowed_moon:office': .1}, find='The Bailiff of the Borrowed Moon, or the offices.')
artifact('lonely_ring', 'Ring for One', 'ring', ['#8a8e98', '#bfd7e6'], 'The scout walked a day ahead of the caravan and liked it that way. | With nobody near you hit 12% harder and take 8% less.', up='Each level 2.5% harder.', slot='ring', act=1,
         sources={'kill:last_migration:cartbreaker': 1, 'chest:last_migration:last_day': .15}, find='The Cartbreaker of the Last Migration, or the chests of the last day.')
artifact('company_ring', 'Ring for Company', 'ring', ['#e7b84a', '#e86a7a'], 'The Smith Who Waltzes made two. His partner has the other one on. | With a friend near you hit 12% harder and take 8% less.', up='Each level 2.5% harder.', slot='ring', act=1,
         sources={'kill:sleeping_kingdom:waltzing_smith': 1, 'chest:sleeping_kingdom:blanket_box': .12}, find='The Waltzing Smith of the Sleeping Kingdom, or a blanket box.')

# --- amulets: one big thing -------------------------------------------------------------------------------------------
artifact('echo_locket', 'Echo Locket', 'charm', ['#b08d4c', '#f6dfa0'], 'A visitor left it at the Museum. Inside, somebody says the same goodbye twice. | Every third blow echoes, half as hard.', up='Each level the echo is 8% louder.', slot='amulet', act=0,
         sources={'boss:museum:attendant': 1, 'chest:museum:exhibit': .06}, find='The Attendant of the Museum. Now and then in an exhibit.')
artifact('second_sunrise', 'Second Sunrise', 'charm', ['#ffc24a', '#f26a1b'], 'The Sunkeeper wore it for two hundred and fifty years at one bedside, in case the night got worse. | A blow that would kill you wakes the sun instead. Seven minutes later it could do it again.', up='Each level it rests 45 seconds less.', rarity='legendary', slot='amulet', act=1,
         sources={'boss:buried_sun:sunkeeper': 1, 'chest:buried_sun:royal': .05}, find='From the Sunkeeper, or the royal chests of the Buried Sun.')
artifact('kings_yawn', "The King's Yawn", 'charm', ['#7c8fd0', '#f3d98b'], 'King Osbert stayed up so that the others could sleep. This is where he kept it. | When something falls, those next to it nod off for a moment.', up='Each level: further, and longer.', slot='amulet', act=1,
         sources={'boss:sleeping_kingdom:osbert': 1, 'chest:sleeping_kingdom:kings_chest': .1}, find='From King Osbert, or his chests in the Sleeping Kingdom.')
artifact('giants_tooth', "Giant's Tooth", 'tooth', ['#e6dcc3', '#9c4a2f'], "A chip of a giant's tooth. A child in the Orchard wore it for luck and got the bite as well. | Every fifth blow is a giant's.", up='Each level the giant bites 12% harder.', rarity='rare', slot='amulet', act=2,
         sources={'kill:bone_orchard:toothache': 1, 'chest:bone_orchard:skull': .1}, find='Toothache of the Bone Orchard lost it. Skulls have more.')
artifact('moonfall', 'Moonfall', 'charm', ['#dfe3ee', '#8fb7ff'], 'A staple rigger wore it on every fall from the Borrowed Moon except the last. | Falling does not hurt you. It hurts whoever is standing there.', up='Each level you land harder.', rarity='rare', slot='amulet', act=2,
         sources={'kill:borrowed_moon:kettle': 1, 'chest:borrowed_moon:vault': .1}, find='Kettle of the Borrowed Moon, or a vault up there.')
artifact('last_note', 'Last Note on a String', 'bell', ['#e7b84a', '#f3ecdd'], 'The bell ringer of Everwell wore it. The note that was never rung is still inside. | When you are nearly down it rings once: a shield for you and your friends, silence for the rest.', up='Each level it rests 8 seconds less. The shield grows.', rarity='legendary', slot='amulet', act=3,
         sources={'boss:false_heaven:bellkeeper': 1, 'chest:false_heaven:founders_chest': .1}, find="The Bellkeeper of the False Heaven, or the founder's chest.")

artifact('nameless_locket', 'Locket Without a Name', 'charm', ['#c4342b', '#ffb0b0'], "Somebody in the Orchard wore somebody's heart. Both names have gone missing. | You have two hearts more.", up='Each level half a heart and a bit.', slot='amulet', act=2,
         sources={'kill:bone_orchard:unnamed': 1, 'chest:bone_orchard:sexton_store': .12}, find="The Unnamed One of the Bone Orchard, or the Sexton's store.")
artifact('slipped_second', 'The Slipped Second', 'charm', ['#e7b84a', '#bfd7e6'], 'The palace timekeeper put one second aside each year, for a bad day. It was a long three hundred years. | One blow every fourteen seconds hits where you were a second ago.', up='Each level two seconds sooner.', rarity='legendary', slot='amulet', act=4,
         sources={'boss:empty_throne:first_draft': 1, 'kill:empty_throne:eleventh': .5, 'chest:empty_throne:palace': .05}, find='From the end of the Empty Throne, or from the Eleventh.')

# --- belts: something you use -----------------------------------------------------------------------------------------
artifact('tool_belt', 'Tool Belt', 'cord', ['#8a5a3a', '#c5d0d9'], 'HALF PAST has no hands and still had everything ready half a minute early. | Hit a block with a tool, and the right tool jumps from your bag into your hand. Crouch to keep yours.', up='Each level you dig 4% faster.', rarity='common', slot='belt', act=0,
         sources={'kill:workshop:wrong_way_up': 1, 'chest:workshop:drawer': .15, 'chest:firstmark:hamlet': .15}, find='Wrong Way Up in the Workshop, or drawers and hamlets.')
artifact('lantern_belt', 'Belt Lantern', 'lamp', ['#6a4028', '#ffc24a'], 'Whoever walks last in the caravan wears the lamp. This one never came in. | You see in the dark, and what waits in the dark is lit up.', up='Each level it shines 2 blocks further.', slot='belt', act=1,
         sources={'kill:last_migration:second_lamp': 1, 'chest:buried_sun:mines': .15}, find='The Second Lamp of the Last Migration, or chests in the mines of the Buried Sun.')
artifact('climbers_belt', "Climber's Belt", 'cord', ['#c8a868', '#a8442f'], 'A baker on the Bread Stair wore it up and down, every morning, with the bread. | You step up whole blocks, jump higher and land softer.', up='Each level: a little higher, one block softer.', slot='belt', act=1,
         sources={'kill:last_migration:turnpike': 1, 'chest:last_migration:luggage': .12}, find='Two Posts and a Bar of the Last Migration, or lost luggage.')
artifact('magnet_belt', 'Magnet Belt', 'cord', ['#5c6672', '#c4342b'], 'In District Two somebody went round every evening and gathered what had drifted off. | Things on the ground come to you. Crouch and they wait.', up='Each level one block further.', slot='belt', act=2,
         sources={'kill:borrowed_moon:seamwright': 1, 'chest:borrowed_moon:engine': .15}, find='The Seamwright of the Borrowed Moon, or the engine chests.')
artifact('powder_belt', 'Powder Belt', 'cord', ['#2b2a2d', '#e8762c'], 'It belonged to a sapper of the Third who was careful for thirty years and tired for one afternoon. | When three of them crowd you, it goes off. You are fine.', up='Each level: a bigger bang, a second sooner.', rarity='rare', slot='belt', act=2,
         sources={'kill:seventh_expedition:sixth_hill': 1, 'chest:seventh_expedition:fort': .12}, find='The Sixth Hill of the Seventh Expedition, or the fort chests.')
artifact('bartenders_belt', "Bartender's Belt", 'cord', ['#6b2a3a', '#e7b84a'], 'The host of the last table in Everwell wore it and never waited to be asked. | Badly hurt? It pours you a healing potion or a golden apple from your bag, by itself.', up='Each level it pours 3 seconds sooner.', rarity='rare', slot='belt', act=3,
         sources={'kill:false_heaven:host': 1, 'chest:false_heaven:town_cupboard': .1}, find='The Host of the False Heaven, or the town cupboards.')

artifact('bandolier', 'Bandolier', 'cord', ['#8a5a3a', '#e7b84a'], 'A quartermaster of the Third wore it across the heart and counted out loud. | What you throw and drink is ready again a third sooner, and you hit a little harder.', up='Each level sooner still.', slot='belt', act=2,
         sources={'kill:seventh_expedition:standing_order': 1, 'chest:seventh_expedition:works': .12}, find='The Standing Order of the Seventh Expedition, or the works chests.')
artifact('harness', "Steeplejack's Harness", 'cord', ['#a8442f', '#c5d0d9'], 'The painter who hung outside the Workshop wore it. The paint is still wet. | The rod that pulls reaches almost twice as far, and you land softer.', up='Each level one block softer.', slot='belt', act=1,
         sources={'kill:workshop:wet_paint': .5, 'chest:workshop:jetty': .12, 'kill:last_migration:turnpike': .5}, find='From Wet Paint, or Two Posts and a Bar, or the chests at the Workshop jetty.')

# --- charms: small and funny ------------------------------------------------------------------------------------------
artifact('loose_spring', 'Loose Spring', 'thread', ['#c5d0d9', '#8a8e98'], 'It came off DO NOT WIND. Somebody did. | You jump higher now.', up='Each level a little higher.', rarity='common', act=0,
         sources={'kill:workshop:do_not_wind': 1, 'chest:workshop:attic': .15}, find='Do Not Wind, in the Workshop. Somebody did. Also in attics.')
artifact('rubber_duck', 'Bath Duck', 'egg', ['#ffe03c', '#f28a1b'], "The label says: 'Duck. Dont know wich bath. Misses somebody.' | It squeaks when you are hit. Some of them stop to think about that.", up='Each level 5% more of them wonder.', act=1,
         sources={'kill:last_migration:left_luggage': 1, 'chest:sleeping_kingdom:nightstand': .1}, find='In the Left Luggage of the Last Migration, or a nightstand of the Sleeping Kingdom.')
artifact('snail_house', "Snail's House", 'horn', ['#d9b77e', '#8a5a3a'], "One of Teasel Orrin's nine kept their courage in it. | Crouch and you are at home. A third less harm, and you crouch faster.", up='Each level 5% less, and a faster snail.', act=2,
         sources={'kill:bone_orchard:little_finger': 1, 'chest:bone_orchard:pond': .15}, find='Little Finger of the Bone Orchard, or the chests at the pond.')
artifact('tiny_trumpet', 'Tiny Trumpet', 'horn', ['#e7b84a', '#f3ecdd'], 'The smallest one in the Everwell band wore it. Everybody else pretended to follow. | Ta-daa for everything you beat. It puts a spring in your step.', up='Each level the applause lasts longer.', act=3,
         sources={'kill:false_heaven:strake': 1, 'chest:false_heaven:picnic_basket': .1}, find='Strake of the False Heaven, or a picnic basket.')
artifact('paper_crown', 'Paper Crown', 'charm', ['#e7b84a', '#6b2a3a'], 'The Understudy wore it at every rehearsal. One day the chair might be free. | Each win without a scratch makes you 3% stronger, ten times. One hit and the crown slips.', up='Each level every win counts for more.', rarity='rare', act=4,
         sources={'kill:empty_throne:understudy': 1, 'chest:empty_throne:cloakroom': .1}, find='The Understudy of the Empty Throne, or the cloakroom.')
artifact('lucky_receipt', 'Lucky Receipt', 'ticket', [PAPER, '#2f5a46'], 'A petitioner sat eleven years in the waiting room of the palace and kept the receipt. | Chests are kinder to you. Keep it for your records.', up='Each level: kinder.', rarity='rare', act=4,
         sources={'kill:empty_throne:sedan': 1, 'chest:empty_throne:waiting_room': .1}, find='The Sedan of the Empty Throne, or the waiting room.')

artifact('good_stone', 'Good Stone', 'stone', ['#9a9a92', '#f4f1e8'], "The label says: 'Stone. Knows somebody. Dont know wich one.' | After ten quiet seconds it gives you two golden hearts. It does not say how.", up='Each level it thinks 5 seconds less.', act=0, rarity='common',
         sources={'kill:firstmark:lost_mile': 1, 'boss:firstmark:lost_mile': 1, 'chest:firstmark:cairn': .2}, find='The Lost Mile near Firstmark had it. Cairns have relatives.')
artifact('chattering_teeth', 'Chattering Teeth', 'tooth', ['#fbf5e4', '#c4342b'], 'Somebody put them in a glass for one night, two hundred years ago. | They chatter when somebody is behind you, and blows from there hurt a third less.', up='Each level 6% less.', act=2,
         sources={'kill:bone_orchard:toothache': .5, 'kill:sleeping_kingdom:under_bed_nine': 1, 'chest:bone_orchard:nest': .12}, find='Under Bed Nine in the Sleeping Kingdom, or a nest in the Bone Orchard.')

# --- useful things with one button ------------------------------------------------------------------------------------
odd('grapple_rod', 'The One That Got Away', ['#8a5a3a', '#c5d0d9'], 'The fishers at the Workshop jetty stopped telling what they caught with it. A rod for everything. It pulls small things to you and you to walls and big things. In water it catches fish.', ['workshop:tacksteel*2', 'minecraft:fishing_rod', 'minecraft:string*2'],
    {'chest:workshop:jetty': .15, 'chest:bone_orchard:pond': .15}, 'Made from Tacksteel and a fishing rod.', act=0)
odd('tailors_shears', "Tailor's Shears", ['#dfe6ec', '#4f9be0'], 'The pattern was in DRAWER 114. Right click shears every sheep around, or a whole hedge without crumpling it.', ['workshop:tacksteel*2', 'minecraft:shears'],
    {'chest:workshop:drawer': .12, 'chest:sleeping_kingdom:linen_press': .12}, 'Made from Tacksteel and shears.', act=0)
odd('long_eye', 'Long Eye', ['#b08d4c', '#bfe3f5'], 'The Night Guard of the Museum had it made after the third robbery. Shows who is out there: they glow through walls, and the one you look at gives name, health and distance.', ['museum:afterbrass*2', 'minecraft:spyglass'],
    {'chest:museum:stores': .1, 'chest:firstmark:beacon': .15}, 'Made from Afterbrass and a spyglass.', act=0)
odd('regret_compass', 'Compass of Regret', ['#8f5a5a', '#f4f1e8'], 'The Cataloguer ordered it after losing a whole wing. Points a red thread to the place of your last mistake.', ['museum:afterbrass*1', 'minecraft:compass', 'minecraft:bone*2'],
    {'chest:museum:exhibit': .1, 'chest:firstmark:cairn': .15}, 'Made from Afterbrass, a compass and two bones.', act=0)
odd('egg_timer', 'Egg Timer', ['#f4f1e8', '#c4342b'], 'The Conservator uses it for things that must not come late. Ovens, brews, crops and buds around it get half a minute ahead.', ['museum:afterbrass*3', 'minecraft:clock', 'minecraft:egg'],
    {'chest:museum:picnic': .1, 'chest:workshop:kitchen': .12}, 'Made from Afterbrass, a clock and an egg.', act=0)
odd('everlasting_match', 'Everlasting Match', ['#d9b77e', '#ff8a2b'], 'Everybody in Stoke carries one for the way home. Lights a small spark on the ground, as often as you like. It burns nothing down.', ['buried_sun:embersteel*2', 'minecraft:stick*2', 'minecraft:flint'],
    {'chest:buried_sun:mines': .12, 'chest:buried_sun:furnace': .12}, 'Made from Embersteel, sticks and flint.')
odd('whetstone', 'Whetstone', ['#8f959b', '#8a5a3a'], 'From the third grinding bench in Stoke. The hollow is from one thumb. One stroke, and every weapon you hold hits a fifth harder for 45 seconds.', ['buried_sun:embersteel*1', 'minecraft:smooth_stone*3'],
    {'chest:buried_sun:works': .15, 'chest:seventh_expedition:sendword': .15}, 'Made from Embersteel and smooth stone.')
odd('sewing_kit', 'Sewing Kit', ['#c94f3d', '#c5d0d9'], "With this the linen women mended the sleeping court's sheets for two hundred years. Mends a quarter of your armour, and then you. Eight stitches, two seconds of peace would help.", ['sleeping_kingdom:dreamweave*2', 'minecraft:string*3', 'minecraft:iron_nugget*2'],
    {'chest:sleeping_kingdom:nightstand': .12, 'chest:last_migration:luggage': .12}, 'Made from Dreamweave, string and iron nuggets.')
odd('concertina', 'Concertina', ['#a8442f', '#ede6d3'], 'The caravan plays it when the road is long. Friends get faster and mend. Everybody else has to dance.', ['last_migration:treadwool*3', 'minecraft:note_block', 'minecraft:leather*2'],
    {'chest:last_migration:four_steps': .15, 'chest:false_heaven:quiet_room': .1}, 'Made from Treadwool, a note block and leather.')
odd('bottomless_bucket', 'Bottomless Bucket', ['#c3c8cc', '#4f8fe0'], 'The well keeper of District Two got tired of counting. Drinks a whole pond, lava too. Crouch and right click pours water out again.', ['borrowed_moon:staple_iron*3', 'minecraft:bucket'],
    {'chest:borrowed_moon:boat': .15, 'chest:borrowed_moon:farm': .12}, 'Made from Staple Iron and a bucket.', act=2)

# --- pairs ------------------------------------------------------------------------------------------------------------
pair('weather', 'Weather', 'cinder_ring', 'rime_ring', 'Hit something that burns and freezes: steam bursts out of it.', 'One hand hot, one hand cold. There would be steam.')
pair('double_glazing', 'Double Glazing', 'glass_ring', 'tack_ring', 'The glass no longer breaks. You take no extra harm.', 'Glass is fine if something holds the frame.')
pair('boing', 'Boing', 'moonfall', 'loose_spring', 'You land more than half again as hard.', 'What comes down hard should go up first. A spring?')
pair('coronation', 'Coronation', 'paper_crown', 'tiny_trumpet', 'A hit costs you only half of your wins.', 'Every crown wants a fanfare.')
pair('finders_keepers', 'Finders, Keepers', 'magnet_belt', 'lucky_receipt', 'Things come from much further away.', 'It pulls, but it cannot prove it is yours.')
pair('two_tickets', 'Two Tickets', 'museum:cloakroom_stub', 'empty_throne:number_212', '8% more damage and 8% less harm. You are finally next.', 'A number is no use without another number.')
pair('picnic', 'Picnic', 'workshop:two_cup_flask', 'last_migration:dobs_spoon', 'Everyone within eight blocks slowly mends.', 'Somebody has the soup. Somebody has the spoon.')
pair('complicated', 'Two of a Kind', 'lonely_ring', 'company_ring', 'Both rings work at once, with company or without.', 'One wants company, one wants peace. Somebody should introduce them.')
pair('early_bird', 'Early Bird', 'bone_orchard:robin_pin', 'miners_ring', 'You dig a fifth faster still.', 'The robin knows where. The hand should be quicker.')
pair('good_boy', 'A Stone With Laces', 'good_stone', 'last_migration:spare_laces', 'The rock needs only half as long.', 'It would come along, if it had shoes.')
pair('home_by_ten', 'Home by Ten', 'second_sunrise', 'runners_ring', 'After the sunrise you run like the wind for ten seconds.', 'Dead by night, late by morning. Run.')
pair('dentist', 'The Dentist', 'giants_tooth', 'chattering_teeth', 'The giant bites every fourth time.', 'Somewhere there is a set of teeth that misses one.')
