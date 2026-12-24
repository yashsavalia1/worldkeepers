# World 2: The Clock Museum

What the player does here, with every recipe, stands in `design/worlds/w02_museum.py`. This page says how it is built.

**The problem in two sentences:** The things in the museum have come alive. The Museum Guard keeps the last part for the next portal.

## Where everything is

| Place | How often | Built in | What is there |
| --- | --- | --- | --- |
| The Museum Hall | once, the town | `rotunda` | Winnie's tea cart, Otto's forge, kitchen, Dora with the running Press and Fan, enchanting table and anvil, Lucky Lena's machine, a step for the portal. Eight stages behind glass show what waits outside |
| The Tea Garden | once | `tea_garden` | pond with Herrings, a water wheel whose shaft anybody may use |
| The Stranded Ferry | one near the town with Lew, more on the grid | `ferry`, `ferry_wreck` | 4 Broken Clocks, 3 chests |
| The Storage Yards | one near the town with Rob, more on the grid | `yards`, `yards_1`, `yards_2` | 8 stacks of crates, a Broken Clock on each |
| The Storehouse | on the grid, in the yards | `museum_rooms.py`, `stores` | a hall of brick, one or two floors, The Walking Clock |
| The Drowned Lighthouse | on the grid, in the Dry Sea | `lighthouse` | a tower of four floors, The Lighthouse Keeper on top |
| The Shuttered Gallery | on the grid, in the snow | `gallery_88` | green halls with golden frames, The Old Knight |
| The Closed Wing | once, north-east behind the snow | `closed_wing` | the clock on the floor, the altar, The Museum Guard |

The land is made of patches that repeat for ever: Foggy Lawns, Storage Yards, Dry Sea, Snow Field. Around the hall there are always lawns, and towards the Closed Wing there is always snow.

## What only this world has (`worlds/Museum.java`)

- **Stop Watch:** enemies within 10 blocks stand still for 3 seconds (`Sets.freeze`), the light on the stairs for 8, and the Museum Guard stops healing and is open for a moment. It rests for 15 seconds and works in every world.
- **The light on the stairs** (mark `own:beam` in the stair rooms of the lighthouse): two arms turn around the pole and throw off whoever they touch.
- **Things that fall** (mark `own:drop` in the trap rooms): crates, anchors and swords, one second after somebody steps under them. The floor is marked in color.
- **The big light** (mark `own:lamp`): a beam that turns over the lighthouse all day.
- **The Museum Guard:** `museum:hand`, two clock hands on the floor to jump over, and `museum:heal`, he glows for 6 seconds and heals a sixth of his health unless somebody uses the Stop Watch.

The door to the Night Shift is deep under the middle of the hall. The floor opens when the Museum Guard is beaten.
