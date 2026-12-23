# The first hour, step by step

What a player who knows nothing is told, sees and does, from the first look at Firstmark to the first choice in the workshop. 26 prompts, each of them checked in a real world.

**How this was made.** A script did what each prompt asks, in a real, freshly made world, and wrote down what the key **U** ("What now?") said at that moment. So the words, the distances and the lights are measured. Walking times are calculated: distance divided by 5.6 blocks a second, which is sprinting. Fights, talks and getting lost are not in them. The column "Feels" is a judgement from texts and pictures. The script goes from goal to goal, so it misses what happens between them; where an author has corrected me, the text says so. No person has played this hour yet, and no script can say whether it is fun.

## Firstmark: The Second Map

| # | U says | The player sees and does | Walk | Feels |
| --- | --- | --- | --- | --- |
| 0 | nothing yet | The difficulty paper. Then the square, the name "Firstmark", seven notes, and a goose that lands on the player and leaves an egg | 0 | A joke in the first ten seconds. Good |
| 1 | Go into the big inn on the square and right-click Bram. Also: Marta, Tolly | Three people at once, one light, on the nearest. Bram gives food and the Good Ladle | 44 m | Clear. Outside, three scribbles draw themselves at the well: the first fight, after about two minutes |
| 1b | Right-click Marta and choose your class. Its weapon goes straight into your hand | Since 0.2.2. The book of classes, then weapon, armour, a card that says how it is used, and the first technique | not measured | Not yet played by a person |
| 2 | Out by the Marker Gate, to the old survey marker. Take the loose peg | The first long road. Travellers, a waystation at half way | 420 m | The valley opens. See "Where it drags", 1 |
| 3 | Talk to the tired man in the white coat | Auditor Crane, at the same stone | 0 | First person who does not belong here |
| 4 | Follow the road to the Turnaround. The road will object. Beat it | The road goes round in circles, then stands up: The Lost Mile, first boss | 425 m | The best idea of the hour |
| 5 | Put the peg into the hole where the road ends | One click, the road opens | about 10 m | Short and right |
| 6 | Hold on: the Mile carries you to the porch in the hillside | One second after the peg, the beaten boss picks the player up and runs, with nine lamps to hit on the way. Then a stone porch with nothing behind it | 618 m, ridden, about 35 s | The reward for the fight. From the code, not yet seen in a picture |
| 7 | Go inside | Black, then the Museum of Tomorrow | 0 | |

Still open from here: telling Tolly, and the vote on the road. U comes back to it when the player is in Firstmark again, not before.

## The Museum of Tomorrow: Mind the Rope

| # | U says | The player sees and does | Walk | Feels |
| --- | --- | --- | --- | --- |
| 8 | Hand in your coat at the Cloakroom | "Brown, two pockets, one sad. That's you." | 9 m | Warm |
| 9 | Ring both bells at once: pull one, go to the other, use the ticket | The rule of this world: *Again* repeats what you did | 20 m | The first real puzzle. The text says how, the ticket shows it |
| 10 | Talk to the Curator, in the hall below | "Mind the rope. It happens in the winter." | 45 m | |
| 11 | Go into the Ferry on the south lawn and use one of the three brass numbers | A disaster that can be changed once per visit | 165 m | The heart of this world |
| 12 | Talk to Visitor Nine, by the boat | | 0 | A quiet minute, well placed |
| 13 | Look at the last exhibit, at twelve o'clock | White to the horizon. One door in colour: your own | 165 m | The picture people will remember |
| 14 | Tell the Curator what you saw | | 50 m | |
| 15 | The Attendant wants item three back. Face him in the Closed Wing | A copy of the hall that is not shown. Second boss | 640 m | See 2 |
| 16 | Look into bay ten. Everything there lacks one part | Back in the Rotunda, by day ticket | short | |
| 17 | Find the Unfinished Door, north-west, where the fog begins | A door frame on the lawn | 780 m | See 2 |

## The workshop: One Short

| # | U says | The player sees and does | Walk | Feels |
| --- | --- | --- | --- | --- |
| 18 | Finish the bridge: put a plank in each gap | Three clicks, three knocks, a whole bridge | 8 m | The rule of this world in half a minute. Very good |
| 19 | Go up to the house and talk to whoever is pouring tea | SPARE | 125 m | |
| 20 | Finish the pump. Finish the stove | Two parts from the forge hall, in any order | short | |
| 21 | Finish the first isle: plant a cutting in the Wet Corner | An island turns green | 204 m | The first time the player changes the land |
| 22 | The forge is cold. Ask HUFF about it | | 204 m | |
| 23 | Follow the footprints over the edge and meet NEARLY | Third boss, who lacks a hand | 200 m | |
| 24 | Pick a left hand for NEARLY, at his bench by the house | The boss becomes a neighbour | 200 m | The kindest turn of the hour |
| 25 | Look behind the door that says LATER, below the kitchen | Four hundred half-made creatures in drawers | short | |
| 26 | Decide what happens to the drawers | Keep, free or share, and who pays for it | 0 | The first choice that costs something |

Then the forge burns, three gateways light up, and the first act begins.

## Where it drags

1. **The road to the first boss:** 420 + 425 blocks, about two and a half minutes of sprinting, with a waystation, travellers and Auditor Crane on it. Acceptable. The third stretch is ridden.
2. **The end of the museum:** 640 out to the Closed Wing and 780 to the Unfinished Door. The 640 back are gone: the day ticket (sneak and use) brings the player to the Cloakroom from anywhere on the grounds, and the quest says so after the Attendant.
3. **Three people at once** in the first prompt. The light leads to Bram, and Bram now sends the player on to Tolly.

The way home is never on foot: the first win over the Lost Mile pays a Return Stone.

## Moments without a clear next step

Found by reading and playing, with what became of them:

| Moment | State |
| --- | --- |
| Entering the museum, U and compass still pointed back to Firstmark | Fixed. The story of the world you are in comes first |
| In the worlds of act one and two, "First Heat" pointed back to the workshop | Fixed, the same way |
| Bone Orchard, Seventh Expedition and Empty Throne begin only when one certain person is spoken to, and nobody said who | Fixed. U names them, and the light leads there |
| With nothing open, U said only that nothing is asked of you | Fixed. It asks the world who has something new |
| "Find the Unfinished Door, north-west", and the compass pointed south. The seed turned every world, the texts did not turn with it | Fixed. Worlds are no longer turned. `UiTests.directions` compares every direction word with the real place |
| The next step in the corner broke off before the name of the person | Fixed, three lines instead of two |
| Notes about the next step came several steps late | Fixed, a newer note replaces the older one |
| The bar at the right edge said only "Stuck" or "Again" | Fixed, its name stands above it |
| `sleeping_kingdom:bed_forty_one`, "Wake up. Use the lantern again" has no light | Stays. It works everywhere, and the text says how |
