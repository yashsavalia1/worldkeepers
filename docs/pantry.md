# The pantry

Things that are used up, thrown, poured, signed, put down or eaten. 61 of them. Code in `pantry/`, content in `content/pantry.py`.

**Why they work once.** Making has failed, so every new idea is only half done, and a half-done thing works once. Pell Quickly buys the halves and carries them along the open roads. When the Workshop is settled, Quickly takes three of a kind and twelve marks and brings a finished one: it is not used up, and needs three times as long until the next go. Tickets, maps, back pay and his own bell are never finished.

**Where they are.** Each is from one world and somebody there. It lies in the chests of that world (15 of 100 chests hold something extra, 5 of 100 beaten enemies carry something, both only after that player's first boss, one find in four comes from another open road). Chests of the Overworld hold things of Firstmark, the Museum and the Workshop. Quickly sells everything from every world you have been to; ring his bell. Everything can also be made, with a material of its world. Six parcels with samples come, one kind in each, with one line on what it is good for: three after the first boss, three after three wins (`Finds.SAMPLES`). They wait their turn in `EventsSystem.turn`. The first find of each kind says in the chat what it does.

**Which click.** `Finds.how` puts it under the text of everything of any world that has a `use` and does not name a click itself. A thing that is not simply used gets its own words in `PantrySystem.HOW`.

**Key I.** Tap: use the chosen thing. Hold: a wheel of four. Right click on a part: put something else there. With "Press, do not hold" one press opens the wheel and the next one takes.

**Bosses** do not become hens, do not dance and do not float. They say so, and stumble for a moment.

## Firstmark

| Thing | What it does | Again after |
| --- | --- | ---: |
| Bellamy's Grand Finale | Mr Bellamy has the finale and not yet the show. Everybody dances for five seconds. Bosses say they do not. | 8 s |
| One Place Too Many | Bram Odel lays one cup more than he has guests, every evening. Heals you a bit, and a lot when friends or pets stand near. | 15 s |
| Hettie's Scarecrow | Hettie Cobb taught it what she says to crows. They go for it. It is full of straw and something that is not straw. | 12 s |
| Mr Bellamy's Folding Cage | Built for a lion that is always on holiday. Throw it at something small or tired. Throw it again and it fights for you for a minute. | 3 s |
| Tolly's Spare Map | Tolly Rule drew it without looking up. She has never been there. There is an X, and a chest under it, to the step. | 2 s |
| Contract for One Show (rare) | Mr Bellamy signs anybody who loses nicely. Hires a miniboss you have beaten, for 45 seconds. Sneak and use for the next application. | 45 s |
| Wilf's Weather Vane (stays) (rare) | Wilf Tarn has carried the post through all of it and has had enough. Rain, then thunder, then sun. Where there is no weather it makes a wind, with you in it. | 20 s |
| Pell Quickly's Bell | Ring it and he is suddenly behind you, with everything from every road you have opened. He stays two minutes. | 60 s |
| Long Table Lunch | Bram Odel says sit, so you sit. For four minutes you have three more hearts, and you heal whenever you sneak. | dish |

## The Museum of Tomorrow

| Thing | What it does | Again after |
| --- | --- | ---: |
| Jar of Bees with Opinions | Five of Cyril Moss's bees. They saw it coming and nobody asked them. Now they tell everybody except you. | 8 s |
| Dora's Brass Soap | Dora Finch polishes nine miles of railing with it. Mind the floor, it is wet tomorrow. They slip, you skate. Goes well with storms. | 7 s |
| Mouse Tonic | The Conservator takes a spoonful to dust the small models from inside. Half a minute at mouse size. Nobody looks down. | 10 s |
| Clock Treacle (rare) | Septimus Twelvetrees oils the clocks with it, all but the right one. For seven seconds everybody near you is late. Also the arrows. | 20 s |
| Tea from Ten Seconds Ago (rare) | You had it at Winnie Tupper's and you liked it. Puts you back where you were, as healthy as you were. | 25 s |
| The Cataloguer's Eye (stays) (rare) | If it is not in the record, it did not not happen. Takes a real picture of what you see, one sheet of paper each. Hang it in a frame. | 2 s |
| Sandwich of a Later Hour | Mrs Pound made it before you were hungry. For four minutes, one hit in every 25 seconds did not happen. Neither did the crusts. | dish |

## The Worldsmith's Apprentice

| Thing | What it does | Again after |
| --- | --- | ---: |
| Undecided Glue | From the Maker's bench. Nobody told it what to hold, so it holds everybody, and hitting one hurts them all. | 7 s |
| Wall, First Draft | Margin never drew the other side. Just add enemies. Look down and it is a floor, also in the middle of falling. Lasts fifteen seconds. | 3 s |
| Paint by Jot | Mixed from the colours Jot has so far. Paints up to 32 blocks of wool, glass, concrete or terracotta that touch. Sneak and use for the next colour. | - |
| House on Paper (stays) (rare) | It never got past the plan, so it still folds. Bed, stove, chest, and whatever you leave inside. You have one, however many sheets. | 2 s |
| Stamp out of Drawer 114 (stays) (rare) | There was one in the drawer. Then there were two. Sneak and use it on two corners, then print the same thing out of the blocks in your pack. | - |
| Halyard's Lunch Tin | Eaten up on the crane, where everything is far away. For four minutes your arms are four steps longer and your hands almost twice as fast. | dish |

## The Buried Sun

| Thing | What it does | Again after |
| --- | --- | ---: |
| Bottled Winter Storm | Egon Fitch corked it on the outside gang, where the warm pipe meets the winter. Six bolts, worse in a teacup, twice as bad over water. | 8 s |
| Heatglass Dust | Ruth Anvers dropped a pane and swept it up. For eight seconds, whatever is thrown at you goes home to whoever threw it. | 12 s |
| Listeners' Squash | Dell Rusk drinks one before putting an ear to the pipe. Half a minute of hearing where everybody is, through walls. Chests too. | 10 s |
| The Little Kettle | Marn Pike lends it out when the Kettle is full. A minute of fire without wood. You heal beside it, and what you eat there lasts twice as long. | 10 s |
| Seam Whistle (stays) (rare) | Ola Pym blows it and the seam answers, through the rock, each kind with its own note. | 8 s |
| Stoker's Curry | After this the pipes feel cold. For four minutes you breathe fire at whoever stands close, whether you mean to or not. Say sorry to the curtains. | dish |

## The Last Migration

| Thing | What it does | Again after |
| --- | --- | ---: |
| Shadow Cordial | The caravan never looks back, so shadows get left behind. Wick of Lower Lamps collects them. You go where you look, yours stays, gets the blame, and bursts. | 8 s |
| Bottled Argument | Sib of Crooked Mile corked it at the Short Bridge. It is about a goat. Your enemies will finish it, with each other. | 9 s |
| One-way Door | Nan Underbeam has six floors and one door too many. It opens beside the nearest friend. Without a friend it opens beside your bed. | 10 s |
| Line Flag | Gerda of Drum Hill raises it when the line gets too long. Whoever stands near it hits harder. Friends far away can come to it, pets have to. | 30 s |
| Iddo's Chalk | Iddo of Cutter's Row teaches geography with it. It is a circle. Used again, from anywhere in the same world, it puts you back into it. | 1 s |
| Even Odds Ticket | Bettany of Even Odds prints them and has never lost. There are more prizes than losses, but one of the prizes is hens. | 2 s |
| Three-to-One Rope | Ottoline of Far Paddock ties it wet and never trusts the knot. Use it on two places up to eighty steps apart, use a post to ride, break one to get it back. | - |
| Bag with Five Rooms (stays) (rare) | Marl of the Bread Stair keeps a house in hers. Sorts your pack, and puts away whatever a chest within eight steps already keeps. | 1 s |
| Walking Dumplings | Dob of the Bread Stair makes them to be eaten walking. For four minutes you get faster with every step, until you stop. So do not. | dish |

## The Sleeping Kingdom

| Thing | What it does | Again after |
| --- | --- | ---: |
| A Dream About Hens | Somebody in Tibby Crumb's ward dreams this every night. Up to four enemies join in for eight seconds and remember only the corn. | 10 s |
| Mattress Without a Bed | Barnaby Moss put in all the springs and then ran out of evening. Unrolls under you, also when under you is a long way down. | 5 s |
| Bed Twelve's Music Box (stays) (rare) | Mabel Lamb winds it when bed twelve is on the turn. For ten seconds nobody near you wants to fight. Whoever is hit stops listening. | 40 s |
| Pillow Pancakes | The watch keeps a stack warm, in case somebody wakes up. For four minutes no fall hurts, and the ground gives most of it back. | dish |

## The Bone Orchard

| Thing | What it does | Again after |
| --- | --- | ---: |
| Knucklebone Broth | Dock Harrow boils it on a giant's knuckle that remembers how tall it was. Fifteen seconds, and every step hits what stands there. | 15 s |
| Ghost Milk | Candlemas Roe puts it out for visitors who never learned to use the door. Walks you through one wall. Or floor. Or ceiling. | 2 s |
| Twin Cordial | Medlar Boyce always pours two and never knew why. The second you stands beside you and copies every hit for 25 seconds. | 20 s |
| Bounce Cap | Barley Tunn ploughs around them. They grew where giants used to jump, and they miss it. | - |
| Marrow Roast | Dock Harrow serves it with a story about whoever it was. For four minutes every enemy you beat gives you a heart and a layer of bone. | dish |

## The Borrowed Moon

| Thing | What it does | Again after |
| --- | --- | ---: |
| Moonshine | Dot Four says it is only lemonade, and that everybody at home jumps over houses. 45 seconds. Landing hard is their problem. | 10 s |
| Upside-Down Harbour Lamp | Ster Five lost a tide once and wired this to call it back. Down becomes up for two seconds. You float back, they do not. | 8 s |
| Hole in a Teacup | Bell One put an empty cup on her scale and it weighed more than the scale. Everything nearby goes in, then changes its mind loudly. | 12 s |
| Notice of Removal | From the desk of Hale One, who has had bigger things fetched. One enemy leaves at once, upwards. Their belongings stay. So do bosses. | 15 s |
| A Spoonful of Sea | Eleven seas hang over the Moon, and Hob Five spilled some. A pond for two minutes. The fish jump out by themselves, at home they do it all day. | 10 s |
| Tied-Down Mousse | Nan Two serves it on a string. For four minutes you weigh half, and some of the people you hit weigh nothing. | dish |

## The Seventh Expedition

| Thing | What it does | Again after |
| --- | --- | ---: |
| Order for One Siege Shot | The Third has waited two hundred years for somebody to sign one. Point up to a hundred steps away. Wait. They are good at this. | 20 s |
| Chain Letter | Drummer Pike sent it to the Fourth, and the Fourth sent it on. It jumps to three friends, then it explodes. It explodes either way. | 10 s |
| Back Pay, Bottled | Two hundred years of wages for the Third, never counted out. Colour-Sergeant Rudge wants it gone. For a minute and a half, the next six enemies you beat pay it to you. | 20 s |
| Iron Ration | Olga from Canteen says it was voted. For four minutes you are armour. Hitting you hurts the hand. You clank. | dish |

## The False Heaven

| Thing | What it does | Again after |
| --- | --- | ---: |
| Everwell Syrup | Wait Barlow had some on a ladder and is still there. Four seconds of marble: nothing hurts, you heal, and if you were falling, the ground is sorry. | 15 s |
| Excuse Note (rare) | "Please excuse the bearer from dying today." Stamped by Silence Dray, House of Audit. Carry it. It works by itself, once. The next one waits five minutes. | - |
| Held-Breath Sponge | Temperance Gow holds her breath while it rises. For four minutes long falls turn into flying, more or less where you look. Sneak to drop. | dish |

## The Empty Throne

| Thing | What it does | Again after |
| --- | --- | ---: |
| Pepper Mill for a Long Table | Laid out in the throne hall for a supper nobody came down to. For 30 seconds it seasons everybody you do not like. | 15 s |
| Supper for One | Kept warm in the throne kitchen for somebody who is always about to come down. Three dishes of the other worlds at once. The kitchen chooses. | dish |

## Small gifts

Every other dish of the worlds has the gift of its family. The tooltip says which. Beside the Little Kettle everything eaten lasts twice as long.

| Family | Gift |
| --- | --- |
| Bread | The next two hits hurt half |
| Soup | A heart every three seconds, for a minute |
| Tea and cups | Everything from the pantry is ready again |
| Meat and eggs | The next three hits are half as hard again |
| Jars and sweets | Things on the ground come to you for a minute |
| Bottles | The next long fall does not hurt |
| Fruit, roots, leaves | Takes one bad effect away |

## Together

- Bottled Winter Storm over a Hole in a Teacup: both hit harder, and there is a feat for it.
- The storm on Dora's soap: whoever stands on it passes it on.
- Undecided Glue first: every hit on one is felt by all who stick in it.
- Moonshine, then Everwell Syrup in the air: a crater.
- Mouse Tonic: through any hole of one block, and nobody finds you there.

## What cannot go wrong

Size, weight and speed are never saved, so nothing is left of them after a crash. Blocks that go away again are listed in the save with their time. Creatures that are held carry a tag and are freed when they load. The house takes along chests, furnaces and what lies, hangs or stands in it, and is written to the disk before the ground is cleared: a crash can leave it twice, never lose it. Whoever lives in it stays outside when it folds. `PantryTests` tries this, with a restart played by writing and reading the saved data; a real crash is played by `tools/friends.py things`.
