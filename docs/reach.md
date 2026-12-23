# Can everything be reached?

State of 22 December, 22:20, with fairs, raids, hunts, weather, the three trades and fishing.

| What | How | How many | Left |
|---|---|---|---|
| Worlds, places, buildings | `reach.py` | 12 worlds, 154 sites, 877 buildings | nothing |
| Quests and their steps | `reach.py`, Campaign | 219 quests, 661 steps | nothing |
| Quests after every answer of every vote | `reach.py oneway` | 12 votes, 37 answers | no quest is lost by an answer |
| People, what they say, what they sell | `reach.py` | 371 people, 2377 pages, 3203 answers, 493 trades | nothing |
| Things: blocks, weapons, armour, accessories, food, tools, fish | `reach.py` | 1889 items, 142 chest lists, 500 recipes | nothing |
| Creatures and bosses | `reach.py` | 416 creatures, 97 of them bosses | nothing; 34 are only bodies of mounts, helpers and a scarecrow |
| Feats and records | `reach.py`: is there code that gives it | 186 feats, 36 records | how hard they are is not checked here |
| What a choice changes in the world | `reach.py` | 354 changes | nothing |
| Story routes in the running game | Campaign, every vote with every answer | 24 routes, random order, some worlds skipped | nothing stuck |
| Friends who come later, or stay when the others have left for good | Campaign, 12 of the 24 routes | the main story of every world they open, alone, with an empty bag | nothing stuck |
| Talks that a step waits for | `reach.py`: has an end, and no answer that declines loses what comes later | 111 steps | nothing |
| Ways on foot inside buildings | `reach.py walk` | 314 buildings, 1390 people, chests, bosses, finds and goals | 6 chests in the Buried Sun need a pickaxe; 16 marks have a way in of their own |
| Things one choice closes | `reach.py oneway` | 18 things | Mr. Ollerton sells them after the end |
| Lost, dead, left, stuck | Rescue | 18 tests | nothing |

`python3 tools/reach.py [world ...]` starts with what a new survival player has and grows it until nothing changes. About two seconds.
It reads the generated JSON and scans the Java for signals, facts, gifts, spawns, feats, `use=`, `effect=` and `hook=` names.
Exit code 1: something is UNREACHABLE, a name has no Java, or a fact is asked for that nothing sets.

- `reach.py why <id>`: how one thing is reached, or why not.
- `reach.py oneway [world]`: what can be missed for good after a choice, after the end of the story, or because it comes only once.
- The allow list is `ALLOW` at the top, with a reason for each line. Keep it short.
- Every full run also writes `src/main/resources/wk_where.json`, the hints the journal shows for a step ("Sloe Pettit sells it").
- `reach.py walk [world]`: on foot, then with a pickaxe and blocks, to every person, boss, chest, find and quest goal in every building. Layers are walked on top of what stands below them. `ENTRY` lists the places with a way in of their own (a rope, a warp, dirt to dig). Use this instead of `gen.py <world> walk`, which cannot step onto a ladder from above.

## The safety net (`story/Rescue.java`)

- Keys, letters, curios and tools of the story stay with their owner on death.
- What somebody once held and lost comes back for the verb `lost` (Mr. Ollerton, Cloakroom of the museum). Accessories cost 10 coins each. What was handed over does not come back.
- After the end the same man sells what only the other answers would have brought (`src/main/resources/wk_shelf.json`, written by `reach.py oneway`).
- A talk counts for a step only when it came to its end: the last page is answered, or no answer is left that does something or leads to a page this talk has not shown. Escape, walking off, dying and leaving keep the step open and the "?" above the head.
- Nobody needs the player who left (`story/Shares.java`, once a second):
  - What a step, a talk during a step or a vote hands out (story things, abilities, flags) reaches every player once, later ones too.
  - While an open step needs a thing the story gave before, a player in that world who has none is lent one. It goes back when the step is done.
  - Steps that end in Java stand in the table `JAVA` there. A new step of that kind needs a line.
- When somebody leaves, the story is written to disk with their bag, so a crash cannot pay a step twice.
- `StoryClient.stuck()` / `Rescue.stuck(player)`: gives back what the followed step needs, puts a missing person or boss back, counts a place one stands at, says where to go. Asked again within a minute it takes the player there.
- A world can add its own repair: `Rescue.add("<ns>", (player, quest, step) -> "what was done" or null)`.
- A quest whose givers have all left begins by itself ("They left you a note").
- Rewards wait for whoever is dead when a quest ends. A vote goes on when a voter leaves.
- Blocks with `use=` (hard >= 1) that belong to a place cannot be broken, blown up or pushed.
- Loot chests fill up again three days after somebody emptied them, for that player.

## Proof

- `check test Campaign`: 24 routes in four batches, random order, every answer of every vote, every quest finished at least once. The result is in `build/campaign.txt`. `WK_ROUTES=12` for a busy machine. Run it alone: votes wait for everybody online.
- In every second group of routes the player leaves for good again and again and a new one goes on alone with an empty bag. Before each step the route checks that they have what it needs.
- Campaign writes a fact itself only if a walk, a fight or a block does it in the game. These stand in the table `CODE` with the line that writes each, and the test fails when that line is gone. Everything else has to come from talks, steps and votes. Without all nine signatures the fourth ending has to be refused.
- `check test Rescue`: Escape in the middle of a talk, friends who come later, two kills in one tick, leaving before a crash, lost, dead, full bag, other player's key, stale ballot, voter gone, giver gone, and the button on every quest.
