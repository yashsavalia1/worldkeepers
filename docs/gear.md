# Gear and the power curve

What a normal player has in each act, where it is from, and how much it changes. Weapon and enemy numbers are from `core/Balance.java`, hearts from docs/progression.md, everything else is counted from the content files.

One good hit is worth the weapon's tier. A normal enemy has five hits of health for the weapon of its act (four in the Prologue), so with last act's weapon it takes the number in the column *old weapon*. Matching armour takes off 40% (heavy), 26% (medium) or 10% (light) of a blow of our creatures, and the label and the forge say the number of the piece at hand (`Armour.stops`). The game's own armour counts by its points: against our creatures a set of iron takes off 17% like our Basic medium set, diamond 25%, netherite 26%, and the label says so. Against everything else it protects as ever.

| Act | Weapon | One hit | Normal enemy, right weapon | Old weapon | Normal blow, after armour | Hearts | Tools dig | Dig speed |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- | ---: |
| Prologue | Enhanced | 10 | 4 hits | 7 hits | 2.2 | 11 | 1x2 | 8 |
| Act I | Rare | 15 | 5 hits | 8 hits | 3.3 | 13.5 | 3x3 | 10.5 |
| Act II | Epic | 28 | 5 hits | 10 hits | 4.8 | 16 | 3x3, 2 deep | 13.5 |
| Act III | Legendary | 45 | 5 hits | 9 hits | 6.3 | 17 | 5x5 | 17 |
| Act IV | Mythic | 70 | 5 hits | 8 hits | 7.6 | 18 | 5x5, 2 deep | 22 |
| After the end | Ascended | 95 | 5 hits | 7 hits | 9.1 | 20 | 7x7, 2 deep | 28 |

A step is worth 1.4 to 1.9 times the damage. The biggest one is Act I to Act II. No tier is skipped by a later one: metal, boss item and act lock of each step belong to its own world (docs/progression.md).

Near an awake boss, or anybody else as big, two limits hold. All healing of a player comes out of a reserve: one full bar when the fight begins, 60 % of a bar comes back per minute (`combat/Reserve.java`). And everything worn or eaten takes away at most half of such a blow, before armour (`combat/Defence.java`); only what saves from death once in minutes may stop it whole. Against everybody else nothing is limited.

## Prologue: Firstmark, Museum, Workshop

| Kind | New here | From |
| --- | --- | --- |
| Weapons | Keeper, Paradox, Genesis | Forge, metal and boss item of the world |
| Relics | The Maker's Mark, The Good Ladle, Right of Way, The Last Call, Exact Change, The Red Pencil, The Landlord's Keys, The Wrong Turn, Goose, Loaded, Do Not Touch, Later Than It Was, Second Helping, One More Cup, One Valley, With People, The Umbrella That Was Left, The Tag-Along, The Oven Door, The Other Down, Do Not Wind These, The House Brush, Exactly One Ruler | See the tooltip of each |
| Armour | Keeper, Gate Road, House Uniform, The Apron | Forge |
| Tools | Second Thought, Splitting Headache Undone, Undertaker: Takes it back: right click, and the last blocks you dug are where they were. Time wants their drops back. | Made by hand from Afterbrass and sticks. The forge makes it better and keeps its name. |
| Tools | The Replacement, Tacksteel Hatchet, Filler Spade: Puts the block from your other hand into every hole it makes. Right click a block to take more of it in hand. | Made by hand from Tacksteel and sticks. The forge makes it better and keeps its name. |
| Useful thing | The One That Got Away: The fishers at the Workshop jetty stopped telling what they caught with it. A rod for everything. It pulls small things to you and you to walls and big things. In water it catches fish. | Made from Tacksteel and a fishing rod. Also in chests. |
| Useful thing | Tailor's Shears: The pattern was in DRAWER 114. Right click shears every sheep around, or a whole hedge without crumpling it. | Made from Tacksteel and shears. Also in chests. |
| Useful thing | Long Eye: The Night Guard of the Museum had it made after the third robbery. Shows who is out there: they glow through walls, and the one you look at gives name, health and distance. | Made from Afterbrass and a spyglass. Also in chests. |
| Useful thing | Compass of Regret: The Cataloguer ordered it after losing a whole wing. Points a red thread to the place of your last mistake. | Made from Afterbrass, a compass and two bones. Also in chests. |
| Useful thing | Egg Timer: The Conservator uses it for things that must not come late. Ovens, brews, crops and buds around it get half a minute ahead. | Made from Afterbrass, a clock and an egg. Also in chests. |
| Ring, common | Tack Ring: HUFF wore it on a handle and nothing ever moved HUFF. You take less harm. Twice as much less while you stand your ground. | Overdone in the Workshop keeps it. Parts chests sometimes do. |
| Ring, common | Miner's Ring: Worn thin by a well digger of Firstmark who said the digging was the easy part. You dig faster, with any tool. | Under Mother Rut near Firstmark, or in ruins and caravans. |
| Amulet, fine | Echo Locket: A visitor left it at the Museum. Inside, somebody says the same goodbye twice. Every third blow echoes, half as hard. | The Attendant of the Museum. Now and then in an exhibit. |
| Belt, common | Tool Belt: HALF PAST has no hands and still had everything ready half a minute early. Hit a block with a tool, and the right tool jumps from your bag into your hand. Crouch to keep yours. | Wrong Way Up in the Workshop, or drawers and hamlets. |
| Charm, common | Loose Spring: It came off DO NOT WIND. Somebody did. You jump higher now. | Do Not Wind, in the Workshop. Somebody did. Also in attics. |
| Charm, common | Good Stone: The label says: 'Stone. Knows somebody. Dont know wich one.' After ten quiet seconds it gives you two golden hearts. It does not say how. | The Lost Mile near Firstmark had it. Cairns have relatives. |
| The worlds' own | Knotted Cord (belt), Sergeant's Whistle (charm), Pressed Button (ring), White Gloves (ring), Visitor's Pin (charm), Cloakroom Stub (charm), Pocket Loupe (amulet), Two-Cup Flask (belt), Spirit Level (charm) | Quests and chests of the world |

## Act I: Buried Sun, Last Migration, Sleeping Kingdom

| Kind | New here | From |
| --- | --- | --- |
| Weapons | Solheart, Wayfarer, Somnium | Forge, metal and boss item of the world |
| Relics | The Kettle, Bet's Lantern, The Last Door, Shift Nine, The First Match, Old Forty, The Back Door of Number Six, Strike-Out, The Toll Bar, The Fourth Wheel, One Lamp Too Many, Loose Ends, Follow Me, Four O'Clock Sharp, Now Serving, Lights Out, The Good Silver, The Champion's Pillow, Ruth's Umbrella, Three and Four | See the tooltip of each |
| Armour | Stoke, Roadworn, Eiderdown | Forge |
| Tools | Furnace on a Stick, Kindling Axe, Ash Shovel, Breakfast Hoe: What it digs comes out smelted (logs stay logs), and it leaves sparks in dark tunnels. Right click turns the heat off. | Made by hand from Embersteel and sticks. The forge makes it better and keeps its name. |
| Tools | The Commuter, Shortcut, Way Forward, The Long Row: Run, and it digs the tunnel in front of you. Look up or down for stairs. What it digs sticks to the wool. | Made by hand from Treadwool and sticks. The forge makes it better and keeps its name. |
| Tools | Sleepwalker, Nodding Axe, Sandman: Right click a wall and it dreams of being a corridor. It wakes up a few seconds later. Ore stays awake. | Made by hand from Dreamweave and sticks. The forge makes it better and keeps its name. |
| Useful thing | Everlasting Match: Everybody in Stoke carries one for the way home. Lights a small spark on the ground, as often as you like. It burns nothing down. | Made from Embersteel, sticks and flint. Also in chests. |
| Useful thing | Whetstone: From the third grinding bench in Stoke. The hollow is from one thumb. One stroke, and every weapon you hold hits a fifth harder for 45 seconds. | Made from Embersteel and smooth stone. Also in chests. |
| Useful thing | Sewing Kit: With this the linen women mended the sleeping court's sheets for two hundred years. Mends a quarter of your armour, and then you. Eight stitches, two seconds of peace would help. | Made from Dreamweave, string and iron nuggets. Also in chests. |
| Useful thing | Concertina: The caravan plays it when the road is long. Friends get faster and mend. Everybody else has to dance. | Made from Treadwool, a note block and leather. Also in chests. |
| Ring, fine | Runner's Ring: The caravan's messenger ran from the first wagon to the last with it, every hour, for nineteen years. You run faster, and a blow on the run hits harder. | The Drover of the Last Migration wears it. Roadside chests have others. |
| Ring, fine | Cinder Ring: A boiler woman of Stoke never took it off, and never once needed gloves. What you hit burns. What burns takes more from you. | From Mother Soot under the Buried Sun, or out of a furnace chest. |
| Ring, fine | Rime Ring: Found on the frozen streets above Stoke. Somebody had been waiting for somebody. What you hit slows down. What is slow takes more from you. | The Shut-Off Man of the Buried Sun, or the cold chests there. |
| Ring, fine | Thorn Ring: Cut from the hedge around the sleeping palace. The gardener lay down with the shears still in hand. Whoever hits you up close regrets it at once. | The Head of the Table in the Sleeping Kingdom, or a linen press. |
| Ring, fine | Ring for One: The scout walked a day ahead of the caravan and liked it that way. With nobody near you hit 12% harder and take 8% less. | The Cartbreaker of the Last Migration, or the chests of the last day. |
| Ring, fine | Ring for Company: The Smith Who Waltzes made two. His partner has the other one on. With a friend near you hit 12% harder and take 8% less. | The Waltzing Smith of the Sleeping Kingdom, or a blanket box. |
| Amulet, legendary | Second Sunrise: The Sunkeeper wore it for two hundred and fifty years at one bedside, in case the night got worse. A blow that would kill you wakes the sun instead. Seven minutes later it could do it again. | From the Sunkeeper, or the royal chests of the Buried Sun. |
| Amulet, fine | The King's Yawn: King Osbert stayed up so that the others could sleep. This is where he kept it. When something falls, those next to it nod off for a moment. | From King Osbert, or his chests in the Sleeping Kingdom. |
| Belt, fine | Belt Lantern: Whoever walks last in the caravan wears the lamp. This one never came in. You see in the dark, and what waits in the dark is lit up. | The Second Lamp of the Last Migration, or chests in the mines of the Buried Sun. |
| Belt, fine | Climber's Belt: A baker on the Bread Stair wore it up and down, every morning, with the bread. You step up whole blocks, jump higher and land softer. | Two Posts and a Bar of the Last Migration, or lost luggage. |
| Belt, fine | Steeplejack's Harness: The painter who hung outside the Workshop wore it. The paint is still wet. The rod that pulls reaches almost twice as far, and you land softer. | From Wet Paint, or Two Posts and a Bar, or the chests at the Workshop jetty. |
| Charm, fine | Bath Duck: The label says: 'Duck. Dont know wich bath. Misses somebody.' It squeaks when you are hit. Some of them stop to think about that. | In the Left Luggage of the Last Migration, or a nightstand of the Sleeping Kingdom. |
| The worlds' own | Burnt Ear Cuff (charm), King's Seal (ring), Night Bell (amulet), Hanne's Coat (charm), Spare Laces (charm), Tail Lamp (belt), Dob's Spoon (charm), Sleep Mask (charm), Stopped Watch (amulet), Eider Feather (charm) | Quests and chests of the world |

## Act II: Bone Orchard, Borrowed Moon, Seventh Expedition

| Kind | New here | From |
| --- | --- | --- |
| Weapons | Ossuary, Lunaris, Vanguard | Forge, metal and boss item of the world |
| Relics | The Sexton's Spare, The Passing Bell, The Ninety-First Evening, The Bad Teeth, The Sow's Hat, The Pointing Finger, The Growing Pain, One Square, Borrowed, Anchor Four, The Good Rod, The Stapler, The Weathercock, The Pocket Moon, The Crossbar, Both Sides, Line Six, The Governor, Ibid., The Twelfth Coat, The Seventh Chair | See the tooltip of each |
| Armour | Gravedigger's Set, Registry, Volunteer | Forge |
| Tools | Marrow Pick, Grandmother Axe, Gravedigger's Bargain, Second Harvest: Takes whole veins, and the holes grow a knuckle of bone that ripens into one more piece. | Made by hand from Giantiron and sticks. The forge makes it better and keeps its name. |
| Tools | Weightlifter, Tidal Axe, Moon Scoop, Tide Rake: What it digs flies to you. Right click lifts a lump of ground over your head, right click again throws it. | Made by hand from Staple Iron and sticks. The forge makes it better and keeps its name. |
| Tools | The Precedent, The Sawyer, Drill Shovel: Crouch and dig a shape. From then on every swing digs that shape. Trees and veins still go whole. Right click makes it forget. | Made by hand from Proofsteel and sticks. The forge makes it better and keeps its name. |
| Useful thing | Bottomless Bucket: The well keeper of District Two got tired of counting. Drinks a whole pond, lava too. Crouch and right click pours water out again. | Made from Staple Iron and a bucket. Also in chests. |
| Ring, rare | Gambler's Ring: Somebody on the Second Expedition drew lots with it for who goes first. It never went first. One blow in five counts double. One in twenty counts half. | Old Lesson of the Seventh Expedition, or a chest at the gap. |
| Ring, rare | Glass Ring: A recruit bet it would hold for one drill. It has been two hundred years of drills. You hit a quarter harder. You take a quarter more from everything. | Footnote of the Seventh Expedition, or the trial chests. |
| Ring, rare | Storm in a Ring: The mast keeper of District Five wore it on staple iron in every storm. Struck six times, still punctual. Every sixth blow jumps on to three more. | The Bailiff of the Borrowed Moon, or the offices. |
| Amulet, rare | Giant's Tooth: A chip of a giant's tooth. A child in the Orchard wore it for luck and got the bite as well. Every fifth blow is a giant's. | Toothache of the Bone Orchard lost it. Skulls have more. |
| Amulet, rare | Moonfall: A staple rigger wore it on every fall from the Borrowed Moon except the last. Falling does not hurt you. It hurts whoever is standing there. | Kettle of the Borrowed Moon, or a vault up there. |
| Amulet, fine | Locket Without a Name: Somebody in the Orchard wore somebody's heart. Both names have gone missing. You have two hearts more. | The Unnamed One of the Bone Orchard, or the Sexton's store. |
| Belt, fine | Magnet Belt: In District Two somebody went round every evening and gathered what had drifted off. Things on the ground come to you. Crouch and they wait. | The Seamwright of the Borrowed Moon, or the engine chests. |
| Belt, rare | Powder Belt: It belonged to a sapper of the Third who was careful for thirty years and tired for one afternoon. When three of them crowd you, it goes off. You are fine. | The Sixth Hill of the Seventh Expedition, or the fort chests. |
| Belt, fine | Bandolier: A quartermaster of the Third wore it across the heart and counted out loud. What you throw and drink is ready again a third sooner, and you hit a little harder. | The Standing Order of the Seventh Expedition, or the works chests. |
| Charm, fine | Snail's House: One of Teasel Orrin's nine kept their courage in it. Crouch and you are at home. A third less harm, and you crouch faster. | Little Finger of the Bone Orchard, or the chests at the pond. |
| Charm, fine | Chattering Teeth: Somebody put them in a glass for one night, two hundred years ago. They chatter when somebody is behind you, and blows from there hurt a third less. | Under Bed Nine in the Sleeping Kingdom, or a nest in the Bone Orchard. |
| The worlds' own | Robin Pin (charm), Knucklebones (charm), Half a Wishbone (amulet), Ear Bone of an Older Whale (amulet), The Paperweight (charm), Clerk's Cuff (ring), Spare Hat (charm), Rudge's Button (ring), Blount's Errata (belt) | Quests and chests of the world |

## Act III: False Heaven

| Kind | New here | From |
| --- | --- | --- |
| Weapons | Seraphic | Forge, metal and boss item of the world |
| Relics | The Widower's Bell, High Five, The Ninth Turn, To Absent Friends, Running Stitch, Not Yet, Four All | See the tooltip of each |
| Armour | Waiting Coat | Forge |
| Tools | Small Miracle, Choir Axe, Rise and Shine: Never breaks. Rings when treasure is near, faster when nearer. Right click shows it through the walls. | Made by hand from Bell Metal and sticks. The forge makes it better and keeps its name. |
| Ring, fine | Root Ring: A gardener of Everwell buried it with the bulbs every autumn, and dug it up every spring. Once a second, a little of your blow comes back to you as health. The very big ones give almost nothing. | The Peacock of the False Heaven swallowed one. Fallen trunks may hold another. |
| Amulet, legendary | Last Note on a String: The bell ringer of Everwell wore it. The note that was never rung is still inside. When you are nearly down it rings once: a shield for you and your friends, silence for the rest. | The Bellkeeper of the False Heaven, or the founder's chest. |
| Belt, rare | Bartender's Belt: The host of the last table in Everwell wore it and never waited to be asked. Badly hurt? It pours you a healing potion or a golden apple from your bag, by itself. | The Host of the False Heaven, or the town cupboards. |
| Charm, fine | Tiny Trumpet: The smallest one in the Everwell band wore it. Everybody else pretended to follow. Ta-daa for everything you beat. It puts a spring in your step. | Strake of the False Heaven, or a picnic basket. |
| The worlds' own | Felt Clapper (charm), Midwife's Watch (amulet), Road Seal (ring) | Quests and chests of the world |

## Act IV: Empty Throne

| Kind | New here | From |
| --- | --- | --- |
| Weapons | Sovereign | Forge, metal and boss item of the world |
| Relics | Dead Level, The Long Snuffer, Which Door, The Steward's Best Umbrella, The First Line, A Paper Dart | See the tooltip of each |
| Armour | Livery of office | Forge |
| Tools | Delegation, Executive Axe, Ground Breaking: Right click, and small clerks come and do it for you: a room, a tree, a vein. Right click again sends them home. | Made by hand from Gilt Lead and sticks. The forge makes it better and keeps its name. |
| Tools | Everything, More or Less: Pickaxe, axe, shovel and hoe, and it knows six tricks of the others. Crouch and right click for the next one. Never breaks. | Made by hand from Gilt Lead, Bell Metal, Proofsteel and Staple Iron, at the very end. |
| Ring, legendary | Ring of the Last Signature: Eight peoples signed with it. There was room for one more. What is nearly down is down. Not the very big ones. | Arrears of the Empty Throne wears it. The coronation chests have a spare. |
| Amulet, legendary | The Slipped Second: The palace timekeeper put one second aside each year, for a bad day. It was a long three hundred years. One blow every fourteen seconds hits where you were a second ago. | From the end of the Empty Throne, or from the Eleventh. |
| Charm, rare | Paper Crown: The Understudy wore it at every rehearsal. One day the chair might be free. Each win without a scratch makes you 3% stronger, ten times. One hit and the crown slips. | The Understudy of the Empty Throne, or the cloakroom. |
| Charm, rare | Lucky Receipt: A petitioner sat eleven years in the waiting room of the palace and kept the receipt. Chests are kinder to you. Keep it for your records. | The Sedan of the Empty Throne, or the waiting room. |
| The worlds' own | Number 212 (charm), Edmund's plumb line (belt), Nora's sheet corner (charm) | Quests and chests of the world |

## After the end

| Kind | New here | From |
| --- | --- | --- |
| Weapons, armour, tools | Ascended: 95 a hit, tools dig 7x7, 2 deep | Forge, one Unspent Hour from the Museum each |
| Artifacts | Levels 4 and 5, the rare pairs | Polishing Bench |

## Seven places

Amulet 1, ring 2, belt 1, charm 3, in the normal inventory (Trinkets). Right click wears a thing, a full place swaps. They stay on after death. Rings, amulets and belts are visible on the body.

**Levels.** The Polishing Bench (`toolbox:bench`: planks, two gold ingots, an amethyst shard) raises anything worn to +5. Step n costs 3 + 2n metal of the act, starting at n = 0 (35 for all five), or a second one of the same. Each thing says what its own level adds. On top, every level of anything worn is 1% more damage and half a percent less harm: with seven things at +5 that is 35% and 17%, after about 245 metal.

**Where they fall.** `sources` in content/toolbox.py: a signal and a chance. 1 means certain the first time. Whoever has one finds it eight times less often. Every artifact has at least two sources.

## Pairs

| Pair | Two things | Does |
| --- | --- | --- |
| Weather | Cinder Ring, Rime Ring | Hit something that burns and freezes: steam bursts out of it. |
| Double Glazing | Glass Ring, Tack Ring | The glass no longer breaks. You take no extra harm. |
| Boing | Moonfall, Loose Spring | You land more than half again as hard. |
| Coronation | Paper Crown, Tiny Trumpet | A hit costs you only half of your wins. |
| Finders, Keepers | Magnet Belt, Lucky Receipt | Things come from much further away. |
| Two Tickets | Cloakroom Stub, Number 212 | 8% more damage and 8% less harm. You are finally next. |
| Picnic | Two-Cup Flask, Dob's Spoon | Everyone within eight blocks slowly mends. |
| Two of a Kind | Ring for One, Ring for Company | Both rings work at once, with company or without. |
| Early Bird | Robin Pin, Miner's Ring | You dig a fifth faster still. |
| A Stone With Laces | Good Stone, Spare Laces | The rock needs only half as long. |
| Home by Ten | Second Sunrise, Runner's Ring | After the sunrise you run like the wind for ten seconds. |
| The Dentist | Giant's Tooth, Chattering Teeth | The giant bites every fourth time. |

## Steps of the tool families

Size and speed of the hole grow for all of them (table at the top). This grows besides, and the tooltip shows it for now and for the next level.

| Family | Enhanced | Rare | Epic | Legendary | Mythic | Ascended |
| --- | --- | --- | --- | --- | --- | --- |
| Clock, blocks taken back | 10 | 20 | 30 | 40 | 50 | 60 |
| Swap, fills from | other hand | other hand | whole bag | whole bag | bag, and digs into it | bag, and digs into it |
| Ember, second piece of ore | 5% | 10% | 15% | 20% | 25% | 30% |
| Tread, tunnel | 1x2 | 1x2 | 1x2 | 3x3 | 3x3 | 3x3, any block |
| Dream, corridor | 7 | 10 | 13 | 16 | 19 | 22 |
| Bone, vein / holes that grow back | 16 / 37% | 32 / 49% | 48 / 61% | 64 / 73% | 80 / 85% | 96 / 97% |
| Moon, blocks lifted | 7 | 19 | 27 | 33 | 57 | 81 |
| Plate, blocks in a shape | 6 | 9 | 14 | 25 | 36 | 49 |
| Seraph, hears treasure | 11 blocks | 14 blocks | 17 blocks | 20 blocks | 23 blocks | 26 blocks |
| State, clerks / depth | 2 / 5 | 3 / 6 | 3 / 7 | 4 / 8 | 4 / 9 | 5 / 10 |

## Rules for tools

- They never break. At one point of durability they are blunt and dig like a stick until mended with their metal at an anvil. Bell Metal and the last tool do not wear at all.
- Crouch to dig one block. The outline shows what will go, and it asks the same code as the server.
- Things with something inside, the pack's own things that do something, and harder blocks stay. In places of the story (`GearSystem.careful`) a tool takes one block at a time, ore excepted.
- Every single block asks spawn protection and the break events again. Large digs are spread over ticks.
- The forge raises them like weapons: one boss item and six metal of any family of that act. Name and enchantments stay.
