# 61. The Night Shift

The reason to keep playing: an endless run for one to four players, open from the end of the prologue. Upstairs the Museum of Tomorrow shows what is coming. After closing time, below, it keeps the futures that nobody prevented. Each hall is a world that failed at its one duty. They did not happen, and somebody has to walk the round and see that it stays that way.

**Who knows.** The night staff, who give no names, like everybody in the house. The Curator knows too and stays silent: what goes into the catalogue happens, so these halls have no number and no entry.

**Where things come from.** The notes are in your own handwriting, on the backs of old labels: the museum is a day ahead, so you have been round already, and a label remembers what it was stuck to. Everything at the counter comes off the museum's shelves. The Blank Page is the oldest Draft, the first sheet the Worldsmith ever took. She drew on it once and rubbed it out. Like all Drafts it never speaks. Nothing in here depends on, or mentions, which ending was chosen.

## Getting in and out

- The door in the museum's Rotunda (`gate:night_shift`, warp `night_shift`) opens when the Attendant is beaten. The museum sets the fact `night_shift:gate=open`.
- The Punch Card (made from paper, ink and gold, and handed out on the first shift) goes there from anywhere, and clocks off during a shift: sneak and use it twice.
- The staff room `punch_clock`: a clock face hanging in the dark. Whoever stands on the dial or beside the clock when somebody punches it comes along. Sneaking starts at round six, once that perk is bought.
- Whoever falls, leaves, logs out or crashes stands where they clocked in, with everything they had. Nothing in a shift reads or writes story facts. The only facts written are `night_shift:best_round` and `night_shift:best_name`, for the board in the museum.

## A shift

One hall, then a choice of three doors that say what is behind them.

| Door | What happens |
|---|---|
| A Fight | two or three waves from all worlds, then a choice of notes |
| A Bad One | fewer, stronger, with a miniboss at the end; notes are better |
| A Puzzle | lamps in the floor show an order, walk it |
| Something Shiny | choose one of three: tips, a find to keep, a note |
| Lost and Found | notes, soup, hearts, new quirks for your weapon, a locker key, for tips |
| Tea | soup, a sharper note, or a nap |
| The Machine | a slot machine that is not on your side |
| Somebody Knocks | eight small scenes with three answers each |
| Something Large | every fifth round: one of three bosses from worlds this save has opened |

Every tenth round one of the three doors leads to somebody who works here: the Supervisor (rounds 10, 30, ...) or Lost Property (20, 40, ...).

There are 25 fighting halls. A card beside the way in says which duty failed and how, for example "The furnaces went out on a washing day. Nobody had thought it was their turn. Visitors: none." Each one fights along, warns first, and hits friend and foe alike: vents in the Stokehole, the train at Platform Nought, falling squares on the chess board, the clock's hands, the wind of the Bellows, and so on. A creature that stands in the train's way is gone.

## Strength

`weight(round)` is one good hit at that depth, `threat(round)` what an enemy does. Both start at the level of the prologue, reach act five around round 25 and grow by 4.5% a round after that. Creatures get `tough` and `fierce` from the difference between their own act and the depth, so the story does not matter. Never more than 22 creatures at once.

## Notes to Self

52 notes in nine themes (Storm, Giant, Twin, Bounce, Gold, Echo, Clock, Ink, Tea). A note taken again gets a level, underlined ones bring two, red ones three. Two levels in each of two themes make their stapled note turn up in the next choice: Thundergiant, Golden Storm, Echoing Twins, Trampoline Act, Midnight, Pillow Fight, Black Tea, Compound Interest, Eye of the Storm, Giant's Tea Party, Signed Copy.

What a note sets off never sets off other notes, except lightning, which pays with Golden Storm. That keeps a wild build from running away with the server.

## Tonight

Ten evenings, chosen by the day of the save: small, enormous, light, brisk, pay day, glass, crowded, generous, lucky, quiet.

## Overtime

Slips are paid at the end, also after falling. The Lost Property Clerk sells eight things that stay (soup, float, pocket note, eraser, letter, longer arms, late start, red pen), four trails, the After Hours clothes, three accessories, locker keys and two relics. The other three have one owner each, who has a reason to keep it: the Supervisor signs for the torch, the mop was handed in to Lost Property, the pencil belongs to the page.

| Relic | Kind | What it does |
|---|---|---|
| The Watchman's Torch | staff | its light burns and hides you, the skill freezes everything in the beam |
| Clocking Off | hammer | stamps the hour, at twelve it strikes twelve times |
| The Night Mop | spear | wet floors, and you ride it |
| The Ring of Every Door | throwing | thrown keys leave doors, the skill goes through the last one, or to a key still flying, and slams it |
| The Pencil That Started It | greatsword | swings draw lines, the skill inks them all at once; only from the Blank Page |

## The Blank Page

The secret end. The empty frame in the staff room answers when all seven worlds and the throne are settled, whichever way, and the player has reached round 20 in one shift or beaten every large boss.

1. It folds, crumples and rubs out.
2. It quotes: it takes the shape of bosses the player has beaten and uses their attacks.
3. The hall loses its colours, layer by layer, and it draws houses around people. Inside the house is safe.
4. The floor is gone. There is only the ink under your feet, and it fades when you stand still.

It always has the strength of round 25 and act five.

## Where things are

- `content/night_shift.py` blocks, items, creatures, feats; `night_shift_builds.py` halls; `night_shift_people.py` the Watchman, the Lost Property Clerk, the Relief and the counter
- `worlds/NightShift.java` runs, halls, doors, safety; `worlds/NightShiftRelics.java` relics, notes, stands, puzzle, the Blank Page
- `NightShiftTests` plays twelve rounds alone and for two (one falls and gets up again), leaves in every kind of hall at three moments, beats the Supervisor and the Blank Page. `WK_SHIFT=1 python3 check test NightShift` also sends nine simulated people as deep as they get
- `client/ui/QaNight.java` has a picture of every hall: `python3 check shots night_library,night_notes,...`

A hall keeps its own chunks for 15 seconds at a time (`hold`), and a boss that vanished with its chunk is called again: gone is not beaten.

What a thief takes is noted on its owner every tick (`Room.note`, `held` in the player's data), and so is the pay so far (`owed`). After a crash both come back from there, and only from there: a thief left over in the old hall is emptied before it is removed (`leftover`). Do not add a second way back, that doubles things.

A full bag at clocking in: the Punch Card takes the last slot, what lay there waits in the staff room (`later`).

A new hall: a build of 43 x 24 x 43 with the marks `spawn`, `point:door_1..3`, `point:foe`, `point:trick`, `point:prize`, one line in `HALLS`, and its trick in `Room.trick`.
