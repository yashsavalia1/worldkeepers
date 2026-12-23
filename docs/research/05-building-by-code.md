# Building castles by code

Can Claude build large, good-looking structures for this pack? **Yes, from the outside. Interiors and paths still need work.** One test castle was built and photographed in the real game. Work on it is paused.

![The King's House from the front](../images/kings-house-front.jpg)

| | |
| --- | --- |
| What | The King's House of [the Sleeping Kingdom](../world/23-sleeping-kingdom.md), arena of the last boss there |
| Idea | A palace shaped like a four-poster bed: four bedpost towers, a quilted roof, stone curtains, one lit window |
| Around it | Walls, seven towers, gatehouse with bridge, courtyard, chapel, kitchen, cliff, lake with a water gate, forest |
| Size | About 1.25 million blocks, land included |
| Blocks | Only the game's own. Our own blocks will make it better |

More pictures: [from above](../images/kings-house-above.jpg) · [at dusk](../images/kings-house-dusk.jpg) · [the hall](../images/kings-house-hall.jpg)

## How it works

1. A Python script draws the building into a 3D grid.
2. A small helper mod places the grid in a real, hidden, silent game and takes pictures from named camera spots.
3. Claude looks at the pictures, changes the script, and the running game reloads it.

One round takes 20 to 30 seconds. That speed is why it works.

| Tool in `tools/build/` | Does |
| --- | --- |
| `grid.py` | Brushes: walls, arches, windows, roofs, noise, colour mixes |
| `castle.py` | The King's House |
| `lab/lab.py` | Starts and stops the game with the helper mod. For now it borrows the game setup of the earlier mod and needs its folder in `FABRIC_PROJECT`. Step 0 of [the plan](../plan.md) replaces that |
| `sheet.py` | Puts all pictures on one sheet |
| `walk.py` | Checks which rooms can be reached on foot |

## What made the difference

| Lesson | Before |
| --- | --- |
| **Start with one strong idea.** "A bed" gave shape, roof, colours and story at once | A generic castle would have looked like one |
| **Raise what matters.** The palace stands on a terrace, in front of lower gate towers | The gatehouse hid the palace |
| **Mix three or four similar blocks** by height and noise | Large walls were plain grey |
| **Build the land with the building** | A castle on flat grass looks like a model |
| **Light every room on purpose** | Rooms were black |
| **Look at it from where a player stands** | From above everything looks fine |

## What is wrong with it today

- **Not all of it can be reached.** The walking check says yes for gate, courtyard, kitchen, chapel, terrace, hall, wall walk and water gate. It says no for gallery, queen's room, study, gate room and three towers. Either the spiral stairs do not connect or the check is too strict about half steps. Not looked into yet.
- Ivy grows inside the chapel and the kitchen.
- Kitchen and chapel are dark and nearly empty. So is the courtyard.
- No people, no creatures, no story objects.
- It exists as one grid. For the game it has to be cut into pieces of at most 48 × 48 × 48, and placed as several structures, because one structure reaches only about 128 blocks from its centre.

## What this means for the plan

- Main landmarks can be made by code. A person has to judge them, not build them.
- Interiors need their own round, room by room, from eye height.
- **Every building must pass the walking check** before it counts as done.
- Budget per main landmark: one strong idea, three to five rounds outside, one round for each important room.
