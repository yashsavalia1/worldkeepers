# Three trades and the fishing

Namespace `trades`. Content: `content/trades.py`. Server: `src/main/java/dev/worldkeepers/trades`. Client: `client/trades`. Tests: `TradesTests`. Pictures: `client/ui/QaTrades` (`trades_*`).

## How a step works

A step is one entry of kind `step` in the content (`deed`, `need`, `text`, `gift`). `TradesSystem.deed(player, trade, at, key)` counts towards it, and the same key counts once. A deed counts even if nobody asked for it. When it is done, the flag `trades:<trade>_ready` opens an answer at the teacher, and `trades:learn_<trade>` brings the step. Whoever does not get to Firstmark receives the lesson as a letter, after five minutes and when `EventsSystem.turn` lets it through, so no step depends on the route. Before a player's first boss (`trades:open`) the teachers offer nothing and no letter comes, deeds count silently, and nobody is told about a trade they have not asked for.

The teachers are Marta Hask (smith), Bram Odel (cook) and Nettie Odel (finder). Their lines stand in `trades:lines_marta`, `lines_bram` and `lines_nettie`, three people who are never placed. `TradesSystem.lines()` puts them into the three from Firstmark when the server starts, but not into a page that waits for a flag to be set: there they hand over food, tools or the tag first.

| | Smith | Cook | Finder |
|---|---|---|---|
| 1 | take a weapon or armour apart, and together again | one more portion | crouch and listen, buried things knock |
| 2 | turn a weapon into another of its family | eat in two bites | labels: what wears one comes back once |
| 3 | the folding forge | feed friends, animals, enemies | the twig points to more of what one shows it |
| 4 | move a habit from one find to another | two long dishes at once | every new chest has a second bottom |
| 5 | two weapons on one handle | the Long Pot | the big thing that thumps, once per world |

- Smith: crouch and click a forge, anvil, smithing table or grindstone. The click is answered in the phase `TradesSystem.FIRST`, before `BlockSystem`, or a forge would open its own page. The rod uses the same phase for the Sunstream, which has a text. Client and server make the same list (`Smith.list`), the server checks again in `Smith.make`. Relics cannot be worked. Boss and puzzle materials never come back from scrap.
- An enemy that sits and eats cannot be hurt. That is the price of the pause.
- `Kept` (saved data `worldkeepers_trades`) holds what is inside of trophies and pots, and what waits for somebody whose pockets are full or who died. When a block of ours is gone, however it went, its things drop. Of a cooked pot, two bowls are one dish; a single bowl left over is lost.
- Work at the smith counts and takes metal from both hands and the pockets (`Forge.carried`, `Forge.pay`).
- Knocks: under the open sky the ground comes from the heightmap, under a roof (Buried Sun) from the nearest soft ground at the player's height. One trunk per world at a time; it stays after a restart.

## Fishing

A vanilla rod or the grapple rod, thrown into any water or into what a world has instead: sand in the Museum, the drop at the Workshop, the Sunstream, the lawns of the dream, loam, the sky of the Moon, slag, the Rim, letter peat. If the cork would not land in any of these, the rod works as it always did.

Wait, strike when it bites, then hold (right click, or crouch anew: whoever crouched before the bite is not pulling) while the fish rests and let go while it runs. The line on the strip hangs when slack, is straight when tight and turns red before a strand goes. Pull right after a run for a HEAVE. A lost fish costs nothing.

- `kind='fish'`: size in spans, bait (`likes`, in the other hand), weight, `moves` for the big one (`leap`, `tow`, `spit`).
- The big one of a world comes after three other kinds: sometimes, often with its bait, surely after ten fish. At the end it lies on the shore, and three hits settle it. Anybody may hit it.
- Notches in the rod at 5, 14, 26 and 40 kinds and for the whole book.
- Trophy: click a wall with the big fish. Size and angler stay on the item.

## Known limits

- The twig looks at every block within 28 paces, once per click, at most every two seconds.
- The state of a line is not saved. After a restart one throws again.
- Never give a fish a `sources` entry: the gear code reads that as a drop list, and one catch would hand out every fish.
- In a test a mock player is not ticked. Whoever eats or waits needs `p.doTick()`.
