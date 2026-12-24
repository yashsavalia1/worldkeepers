# World 1, The Overworld

Green hills, old stone roads and a small town. The numbers, items, recipes, people and quests stand in `design/worlds/w01_firstmark.py`, this page says where things are and how they work.

## Files

- `content/firstmark.py`: land, blocks, creatures, where the three single places stand
- `content/firstmark_builds.py`: Firstmark Town, the Giant's Rest, the Old Farm, the Square Pond, three Broken Watchtowers
- `content/firstmark_rooms.py`: all rooms of the Bandit Fort and the Root Cellar, and what repeats
- `content/firstmark_people.py`: Bram, Marta, Tolly, Joan, Hettie
- `src/main/java/dev/worldkeepers/worlds/Firstmark.java`: the first minutes, levers, lamps, the Road Giant. Tests: `FirstmarkTests`. Pictures: `QaFirst`, scenes `first_*`

## Places

| Place | Where |
| --- | --- |
| Firstmark Town | once, where everybody arrives |
| The Old Farm | once, 200 blocks away, Hettie lives there |
| The Giant's Rest | once, 240 blocks south, in line with the town gate |
| The Bandit Fort, Broken Watchtowers | again and again, in the Bandit Hills |
| The Root Cellar | again and again, in the Old Woods |
| The Square Pond | again and again |

The town is one round square with everything around it: the Enchanting Table with 15 places for Bookshelves in the middle, inn north, smithy and kitchen east, map shop and stable west, the gate south. In the south-west a stream turns a water wheel: a Millstone goes on top of the box beside it. In the south-east anybody may harvest.

## What is special

- **Gates of the fort:** the red Gate Lever (`gate_lever`) takes away every `fort_gate` within 7 blocks, for good. Every gate has a lever on both sides, so it does not matter from where one comes. The two yards with a gate are in every fort.
- **Lamps of the cellar:** right-click on a `cellar_lamp_off` lights it and removes `grasping_root` (slows and hurts) and `root_wall` (closed) within 7 blocks.
- **Rope Snares** in the fort hold for two seconds. They and the roots are slowness, so the Steel Armor makes them shorter.
- **The Road Giant** counts 3, 2, 1 over a place, falls there and lies still for four seconds.
- Everybody has their own three practice enemies at the well.
