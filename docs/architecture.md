# Architecture: one mod, content as data

Worldkeepers is one Fabric mod for Minecraft 1.21.1. The mod id is `worldkeepers`. Server code lives under `src/main/java/dev/worldkeepers`. Client code lives under `src/client/java/dev/worldkeepers/client`. Content is written in `content/*.py`. The generator turns that into files the mod loads.

This page describes the tree as it is. Older notes that split the game into ten mods are no longer true.

## How content becomes game data

1. A writer edits `content/<ns>.py`. Namespaces and load order are `ORDER` in `tools/wk.py`: `worldkeepers`, `firstmark`, `museum`, `workshop`, the story worlds through `empty_throne`, then `night_shift`, `toolbox`, `pantry`, `events`, `trades`, `links`.
2. `python3 tools/gen.py` (or `tools/gen.py <ns>`) checks the Python and writes `src/main/generated/`. That includes `wk/index.json`, `wk/<ns>.json`, `wk/builds/<ns>/*.wkb`, assets and data.
3. `core.Content.load()` runs at mod start. It reads `/wk/index.json` and each `/wk/<ns>.json` from the classpath and indexes every entry that has an `id`.
4. Each system in `Worldkeepers.onInitialize()` registers blocks, items, mobs, worlds and hooks from that index. Skills also read `src/main/resources/wk_skills.json`.
5. Nobody edits generated files. A content change needs `gen.py` again.

`toolbox`, `pantry`, `events` and `trades` declare a `world(` so the generator accepts them. Those four have no terrain of their own, so the generator writes no dimension file for them. `Worlds.init()` starts the twelve places and `Links`. `Worldkeepers.dimension` sends `firstmark`, `links` and `worldkeepers` to the Overworld. Any other namespace maps to `<ns>:world`.

## Where things are saved

| What | Where |
| --- | --- |
| Named facts of the save, including difficulty | `worldkeepers_facts` on the Overworld (`core.Facts`) |
| Quests, votes, collectible spots, relics already held | `worldkeepers_story` on the Overworld (`story.Save`) |
| Site positions and building changes | `worldkeepers_plan` on each dimension (`world.Plan`) |
| Boss and creature places | `worldkeepers_mobs` on the Overworld (`mob.MobData`) |
| Visitors: raid, hunt, fair, weather | `worldkeepers_events` on the Overworld (`events.EventsSystem`) |
| Trades catch and owed items | `worldkeepers_trades` on the Overworld (`trades.Kept`) |
| Pantry state that belongs to the save | `worldkeepers_pantry` on the Overworld (`pantry.Temp`) |
| Record boards for the save | `worldkeepers_records` on the Overworld (`ui.Feats`) |
| Workshop home, Bone Orchard garden | `worldkeepers_workshop`, `worldkeepers_bone_orchard` on the Overworld |
| Falling blocks in the False Heaven | `false_heaven_falls` on that level |
| Chalk in the Empty Throne | `empty_throne_chalk` on that level |
| Blocks put to sleep by a dream tool | `worldkeepers_asleep` on that level |
| Class, level, flags, mounts, feats, titles, other character data | Fabric attachment on the player (`core.Keeper`), copied on death |
| Worn accessories | Trinkets slots on the player (`combat.Accessories`). They stay through death |
| Drawn map and pins | Client files under `worldkeepers/map/<save>` (`client.ui.MapStore`) |

## Packages under `dev.worldkeepers`

| Package | Job |
| --- | --- |
| `dev.worldkeepers` | Starts the mod. Loads content, then every system, then the worlds. |
| `block` | Registers blocks, items, recipes, loot chests and item notes from content. |
| `combat` | Weapon families, relics, tiers, armour, the forge, parry, shots and family rules. |
| `core` | Shared load of content, facts, the player tag, hooks, network, effects, sounds, balance and delayed work. |
| `events` | Raids, hunts, the Nearly Fair and rare weather. Only one of them runs at a time. |
| `gear` | Tool sets, artifacts, lasting gadgets, digging rules, and blocks a dream tool puts to sleep. |
| `mob` | Creature types, people, bosses, elites, fight flow, spawn, difficulty and saved mob places. |
| `pantry` | Used-up drinks, dishes, gadgets, toys, maps and the finished versions of pantry things. |
| `ride` | Glider, hook, dodge movement and the nine mounts. |
| `skills` | Classes, the skill tree, techniques, travel abilities and fight state for those skills. |
| `story` | Quests, talks, votes, shops, rescue when a player is stuck, and the story save. |
| `trades` | Smith, cook, finder, fishing, and trades data that belongs to the save. |
| `ui` | Server side of the map, journal, logbook, feats, record boards and difficulty. Feats and worn titles sit on the character. |
| `world` | Terrain, layout, roads, buildings, portals, travel, ceiling gravity and saved site plans. |
| `worlds` | One class per world, plus links. Each world keeps its own rule, attacks and uses. Worlds start from `Worlds.init()` and do not call each other. |
| `mixin.block` | Mixins for bounce, climb and JSON block scanning. |
| `mixin.combat` | Mixins so combat can hook player and living-entity hits. |
| `mixin.gear` | Mixins for tool drops. |
| `mixin.skills` | Mixins for skill movement, projectiles, and ride lock or jump. |
| `mixin.story` | Mixins for inventory and item stacks used by the story. |
| `mixin.ui` | Mixins for player hooks the interface needs. |
| `mixin.workshop` | Mixins that keep hoppers, pistons, fire, lava, explosions and dispensers from breaking protected workshop rules. |
| `mixin.world` | Mixins for world generation, spawning, ceiling movement and server start. |

## Packages under `dev.worldkeepers.client`

| Package | Job |
| --- | --- |
| `dev.worldkeepers.client` | Starts every client system. Also holds paper drawing, client effects and screenshot scenes. |
| `client.block` | Client registration and look of blocks. |
| `client.combat` | Forge screen, weapon hands, shots, helpers and combat drawing. |
| `client.events` | Fair screen, weather look, and event packets on the client. |
| `client.gear` | Tool and trinket look, and gear screenshot scenes. |
| `client.mob` | Creature models, renderers, fight drawing and spoken lines. |
| `client.pantry` | Pantry use on the client, and pantry screenshot scenes. |
| `client.ride` | Mount and glider drawing, motion, stable screen, and the ride camera. |
| `client.skills` | Class screen, skill tree, technique wheel, and skill drawing. |
| `client.story` | Talk, vote, shop and zoom screens, plus story toasts. |
| `client.title` | Title screen, last place, gallery and credits. |
| `client.trades` | Trades page, smith screen, and trades lines on the client. |
| `client.ui` | HUD, map, journal, difficulty screen, hints, and screenshot helpers for worlds. |
| `client.world` | Sky, haze, far land, far buildings, air and the Buried Sun glow. |
| `client.mixin` | Mixin for the camera. |
| `client.mixin.combat` | Mixins for hands, slots, glow, the local player and timers. |
| `client.mixin.gear` | Mixin so tools draw flat in the hand. |
| `client.mixin.mob` | Mixin for creature film or pose drawing. |
| `client.mixin.skills` | Mixins for ride pose, camera, field of view and slow motion. |
| `client.mixin.title` | Mixins that replace title, pause and button screens. |
| `client.mixin.ui` | Mixins for toasts, chat, boss bars, music and effect icons. |
| `client.mixin.world` | Mixins for fog, light, weather, ceiling camera and input, and the client level. |

## Rules that still hold

Worlds talk through facts, not through each other. `links` holds content that names two worlds. Quests and votes belong to the save. Character data belongs to the player. An id, once used, stays.

The pack of other mods is a separate layer. The current list is in [companion mods](research/06-companion-mods.md).

## Why this split

Most large packs combine many mods by other people. Worldkeepers keeps its own worlds, story, classes, weapons, bosses, quests, map and title screen. The pack is the box: which other mods ship, their versions, their settings, and default options.

Inside the mod, Java holds the rules. Python and the JSON it writes hold the content. A quest, a line of talk, a price or a damage number can change without a new kind of Java class.

The game is one mod, so a player gets one download and one set of versions. Worlds still keep apart. A world class never calls another world. Shared facts sit in the core. Firstmark, the Museum, the Workshop, the Empty Throne, the Night Shift and the helper namespaces may name another world. Links live in `links`.

Ask these questions in order for every new thing. The first yes decides.

1. Is it somebody else's mod, or a setting of one? It belongs in the pack.
2. Is it a matter of the player's taste, such as keys, volume or view distance? It belongs in the pack, as a default the player can change.
3. Would a writer or a balancer want to change it? It belongs in content.
4. Is it new behaviour that two or more worlds need? It belongs in a shared package.
5. Otherwise it belongs in the code of that world.

The research notes on [how other packs are built](research/01-how-modpacks-are-built.md), [RPG building blocks](research/02-rpg-building-blocks.md), [platform and libraries](research/03-platform-and-libraries.md) and [lessons from the earlier Fabric mod](research/04-lessons-from-an-earlier-mod.md) still explain why content is data and why worlds stay apart.

## How the parts work together

The core loads content, facts, the player tag and hooks. Each system registers from that load. Each world then starts its own rule. A fact change can swap a building, start a talk line, or open a later quest. The world that set the fact does not need to know who listens.

A vote asks everybody who is online. One result is stored for the save. In a world vote, a tie goes to whoever began the quest. In the last world's vote, a tie decides nothing.

Building swaps run as a log of layers. A chunk that was unloaded catches up when it returns. Sites stay where they were first placed.

Area damage asks `Hooks.mayHurt` before it lands. Players cannot hurt people, pets or each other.

## Facts

A fact is a named value the game remembers. It is the only thing worlds share. A missing fact reads as `unknown`. Setting a fact to `unknown` removes it.

| Belongs to | Examples |
| --- | --- |
| The player | level, class, flags, talks already heard, feats, titles, mounts |
| The save | quests, votes, open gates, world resolutions, difficulty, visitors |
| One dimension | site positions, building changes |

Facts of the save live on the Overworld. Character data lives on the player and is copied on death.

## One example, all the way through

The player settles the Buried Sun and chooses free.

1. The vote writes `buried_sun:resolution` as `free`. The Buried Sun code does not name the Museum or any other world.
2. Buried Sun content reacts. Stoke changes, windows go dark, some residents move, one resident leaves, and the sky is set again.
3. A bay in the Museum Rotunda shows the free exhibit for that world. The exhibit is content of the Museum, with the Buried Sun fact as its condition.
4. After two worlds of Act I are settled, Museum and Workshop quests that need two Accounts can start.
5. The forge opens the Epic tier once two worlds of Act I are settled. The line on the forge counts those worlds.
6. Firstmark content can put a second furnace in the city once the Buried Sun is settled. Talk in `links` and in Firstmark can change with the same fact.
7. Later scenes that care about a settled world read the same fact.

If a player never visited the Buried Sun, the fact stays `unknown`. Content that cares about the choice can also name `unknown`.

The last world writes `empty_throne:ending` when the story is finished.

## What the data looks like

The generator writes one JSON file per namespace. Field names match the Python calls. Ids are complete. Defaults are filled in.

A quest in that file has an id, a name, a category, a giver, a reason, an act, steps, a reward, a following quest and needs. A step has a goal such as `craft:buried_sun:relief_valve` and may pin a site.

A person has an id, a name, a job, talk nodes and optional shop lines. The first node whose `when` is true opens. A later node can be reached by `goto`. A line may ask for a fact, a quest state, an item, a level, a class or a flag.

Talk text sits in the content file as English. Names of blocks, items, creatures and worlds are also written to `lang/en_us.json`.

Content loads once, at start. A writer who changes a line runs the generator again, then starts the game again.

## Decisions on the building blocks

| Topic | Decision | Why |
| --- | --- | --- |
| Landmarks | Own placement. Seed and world give the first guess. Positions are saved on first load | The same sites stay put after an update |
| Quests and talk | Own engine, every quest and line in content | People talk. A checklist mod does not give that |
| Skills | Own engine, trees in `wk_skills.json` | Mixed branches and travel abilities are our rules |
| Weapons | One item per family and type. Tier sits on the item | The forge raises the same weapon and keeps what is stored on it |
| Maps | Own drawn screen | We know every site, and the map can show rumours and pins |
| Melee | Own swings and parries | One click has one owner |
| Creature models | Own body data and own renderer | Content describes every creature as boxes and joints |
| Accessory slots | Trinkets | The seven worn places use those slots |
| Title screen | Own screens | The title can show the last place and the campaign |
| Terrain | Own generator for our worlds | Each world has its own land, zones and rules |

Health above 1,000 is capped on the bar. Larger pools divide the damage. Armour points of the game fill the bar on the screen. How much of a hit gets through is our own number.

Gravity below zero lets a player walk on a ceiling. The Borrowed Moon uses that.

The game command for finding structures does not know our sites. Operators use `/wk sites`.

Buildings are stored in our own `.wkb` files and placed chunk by chunk. A building may be far wider than one vanilla structure piece.

## The pack layer

Other mods, their settings and default options sit beside our jar. How to install is in [install.md](install.md). Which other mods ship is in [companion mods](research/06-companion-mods.md).

Default keys and options go through YOSBR, which copies them once and then leaves the player's files alone. A plain `options.txt` at the pack root is refused, because launchers would put it back on every update.

The player download is one pack file. A server download is a zip with our jar and the scripts that fetch the other mods. Better Combat is left out, because our weapons already handle swings and parries.

## Rules that keep saves alive

- An id, once used, stays. Items, blocks, quests, facts and sites keep the same names.
- Landmark positions are saved the first time a world loads.
- Building changes are a log, so a crash can continue them.
- Player settings are defaults. An update does not overwrite what the player changed.

## Automatic checks

| Check | Catches |
| --- | --- |
| `python3 tools/gen.py` | Bad content, unknown ids, a world that names another world without leave |
| `python3 tools/gen.py <ns> walk` and `python3 tools/reach.py walk` | Marks in a building that cannot be reached on foot |
| `python3 tools/reach.py` | Things a new survival player can never get, meet or do |
| World tests over 10,000 seeds | Missing, overlapping or wandering sites |
| Story tests | Quests that nobody starts, goals with no place, a world whose main chain never reaches its vote |
| Skill tests | A class tree that does not cost 160, sources that do not add up to 100 |
| Game tests per system | Broken rules in a running game |
| Named screenshot scenes | Crashes and pictures that tests cannot see |
| Story and trades tests that write a save and read it back | Data that does not survive a round trip |
