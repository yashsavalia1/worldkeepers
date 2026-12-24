# Tools, rings and useful things

What the player gets stands in `docs/new-system.md` and in the `upgrade('tools', ...)` lines of `design/worlds`. Here is how it works in the game.

## Tools

- The tools are the ordinary pickaxe, axe, shovel and hoe of Minecraft. They never wear out.
- An upgrade is a data component on the item (`worldkeepers:tool_steps`, a list like `museum:2`). So it stays with the tool, whoever has it.
- One upgrade from the bag goes on all four tools at once, at any forge, in any order. A newer tool learns what the others can already do.
- The newest upgrade gives the tool its name and its look. Dig speed follows the best world (`dig` in the plan).
- The second ore of a world has the block tag `worldkeepers:needs_tools/<ns>`. Without the first upgrade of that world nobody can break it.
- Signal `tools:<ns>:<step>` the first time a player carries a tool with it, `ToolSteps.owns(player, ns, step)` later.
- Inside a place of the story a tool takes one block at a time (`GearSystem.careful`).

| File | What |
| --- | --- |
| `gear/ToolSteps.java` | which upgrades a tool has, speed, the forge, the words in the tooltip |
| `gear/Dig.java`, `gear/Shape.java` | many blocks with one swing: 2, 3x3, 3x3x3, veins |
| `gear/Powers.java` | all other powers the server decides, and the answer to the mod VeinMiner |
| `client/gear/GearClient.java` | outline, glowing ores and chests, moving light (`LIT`, open to others), landing ring, looks |

VeinMiner asks for the permission `veinminer.use`. We say yes for a pickaxe with `museum:2`, not while sneaking, and not for the extra blocks of three by three. Without the mod our own code takes the vein, at most 64 blocks.

## Rings, amulets, belts, charms

37 of them, in `content/toolbox.py`. Each has one kind of dungeon (`place=`). A player finds it in the last treasure chest of the first dungeon of that kind they empty (`Artifacts.lay`, called by `dungeon/Finds`). No levels.

## Useful things

Ten things with one button, made by hand, at the end of `content/toolbox.py`. Java: `gear/Odds.java`.
