# Can everything be got?

`python3 tools/reach.py [world ...]` plays through the data of the game in the order of the worlds and says what one cannot get. About two seconds, exit code 1 with findings. `python3 tools/reach.py why <id>` shows how one thing is got, step by step.

`design/check.py` proves the plan. This proves what the game really loads.

**Order.** The Overworld, the museum, the Workshop, then the three worlds 4 to 6 each on its own, then 7 to 9 each on its own, then the Sky City and the Palace. A world may use everything of the layers before it and nothing of its neighbours, because nobody has to have been there.

**Where a thing may come from**

| Source | Read from |
|---|---|
| Recipes | ours in `src/main/generated/data`, `recipe()` in `content/`, Minecraft's and the mods' out of their jars, without those in `wk/gone.json`. The machine has to be there first |
| Ores, plants, ground | what the land and its small buildings are made of, and what these blocks drop |
| Crops | the crop block and its seed |
| Creatures | their drop list, only if they live in the land or stand in a building |
| Chests and heaps | the marks `chest` and `search` in the buildings, and what `dungeon/Finds.java` puts there |
| Bosses | `miniboss` and `altar`, who plays them in `boss/Bosses.java`, and what they drop |
| Fish | the files of Tide, with the rod they want |
| Quests, trades, extra weapons, finds of a dungeon | the plan, and whether the person stands somewhere |

**What it asks for:** every raw thing by the very kind of work the plan names, every item, machine, upgrade, weapon of the set, extra weapon, farming tool, chest and part of Tom's Storage, the portal, every person, what every quest wants, and at the end whether any other thing of ours is to be had at all.

**What it does not know:** how hard something is, whether one can walk there (`tools/rooms.py`), enchanted books, the prizes of the capsule machines. What Java code hands out counts as had when the code names it.
