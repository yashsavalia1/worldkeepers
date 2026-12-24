# How the game is put together

One Fabric mod, `worldkeepers`, for Minecraft 1.21.1. Java holds the rules, Python holds the content. How to write content is in [CONTENT.md](CONTENT.md), the shared Java core is in [ENGINE.md](ENGINE.md). Some of their parts still name votes and gear ranks: those are gone.

## From the plan to the game

1. **The plan** says what exists: every place, item, recipe, level, quest, price and person. It is written in Python (`design/`, not in the public repository). `tools/plan_export.py` makes it into `src/main/generated/wk/plan.json`. Java reads it through `core/Design`. No number, price, recipe or name of the plan is typed a second time.
2. **The bridge** (`tools/bridge.py`, `tools/bridge_quests.py`) makes items, blocks, ores, recipes, quests and people out of the plan. An id in the plan is the id in the game.
3. **The content** in `content/<world>*.py` adds what the plan cannot say: land, buildings, rooms of dungeons, creatures, talks. What a world defines by hand wins over the bridge.
4. `python3 tools/gen.py` checks everything and writes `src/main/generated/`. Nobody edits those files.
5. `core.Content.load()` reads them at the start, then `Worldkeepers.onInitialize()` starts one system after the other.

The order of the worlds is `ORDER` in `tools/wk.py`. The Overworld is `firstmark`, every other world is the dimension `<ns>:world`.

## Packages under `dev.worldkeepers`

| Package | Job |
| --- | --- |
| `core` | Content, plan, facts, data of a player, hooks and signals, network, balance |
| `block` | Blocks, items, recipes, chests |
| `combat` | Sets and their powers, extra weapons, the forge, hits and parries |
| `gear` | Tool upgrades, digging many blocks, rings and belts, useful things |
| `enchanting` | The menu, our own enchantments, moving them to a new set |
| `economy` | Marks, Purse, shops, capsule machines (`gacha`) |
| `storage` | Bigger chests, backpack, terminals of Tom's Simple Storage |
| `farming` | Tools and machines for fields, fishing with Tide |
| `travel` | Waystations, stones, Home Lamp, pins |
| `portal` | Frames, keys, the way back, the throne |
| `dungeon` | Dungeons and places to search, and what one finds there |
| `boss` | Altars, calling the final boss, drops |
| `mob` | Creatures, people, fights, difficulty |
| `skills` | Level, classes, skill tree, class trials |
| `story` | Quests, talks, help for whoever is stuck |
| `trades` | Cooking and finding |
| `pantry`, `events`, `ride` | Things that are used up. Raids, hunts, fair and weather. Glider, hook, ride animals |
| `ui` | Server side of map and journal |
| `world`, `worlds` | Land, buildings, roads, spawning. One class per world for its own rule |

`dev.worldkeepers.client` has the same names for what one sees.

## Where things are saved

| What | Where |
| --- | --- |
| Named facts and difficulty | `worldkeepers_facts` |
| Quests | `worldkeepers_story`. They belong to the save, the reward to each player |
| Places and changes to buildings | `worldkeepers_plan`, one per dimension |
| Bosses, creatures, altars | `worldkeepers_mobs` |
| Waystations | `worldkeepers_waystations` |
| Storage one opens from far away | `worldkeepers_storage` |
| Raids, fair, weather | `worldkeepers_events` |
| Class, level, marks, levels of the sets and all else of a player | `core.Keeper`, kept through death. Every system has its own part: `Keeper.of(p).sub("name")` |
| Upgrades of a tool | On the item, see [tools](tools.md) |

## Rules

- **An id that players have stays.** Items, blocks, places and quests keep their ids, only the shown name may change.
- **Places are saved the first time a world loads.** Changes to buildings are a log, so a crash can go on with them.
- **Systems talk through signals and facts.** `Hooks.signal(player, id)` tells everybody that something happened: `won:<ns>/<place>`, `made:<item>`, `portal:<ns>` and so on. A world never calls another world.
- **Worlds of a group need nothing from each other** (4 to 6, 7 to 9), so any order works.
- **Everything survives** leaving, dying, a crash and a chunk that unloads. Never destroy what a player built, never hurt pets or people: ask `Hooks.mayHurt` before damage to an area.
- **Another mod may be missing.** Guard with `isModLoaded`. No code and no pictures of other mods in ours, except where their license allows it and the [credits](../CREDITS.md) say so.
- **Settings of other mods are defaults.** YOSBR copies them once, what a player changes stays. Which mods there are and why: [companion mods](research/06-companion-mods.md).

## Checks

| Check | Finds |
| --- | --- |
| `python3 tools/gen.py` | Wrong content, unknown ids |
| `python3 tools/gen.py <ns> walk` | Marks in a building nobody can walk to |
| `./gradlew runGametest` | Broken rules in a running game, one class per system in `src/gametest` |
| `python3 tools/release.py` | What must not be published: private things, dead links, files of others |
