# Companion mods

Which mods by other people ship with Worldkeepers, why, and what was left out. Checked on 2026-12-22 and, for the mods of the new system, on 2026-12-24, for Minecraft 1.21.1 on Fabric.

- **List:** `pack/companions.json`, 74 files, 96 MB. 52 mods for the player, 21 libraries and one shader. Exact versions, checksums and licences are in there.
- **Settings:** `pack/companions/overrides/config/yosbr/`. The mod YOSBR copies them into place once and never overwrites what the player changed.
- **Test:** `tools/packtest.py` boots the released game with everything, hidden and muted. `tools/packtest.py lock <slug>` fetches a newer version of a mod. `tools/packtest.py tour <scenes> both` photographs our worlds with and without the shader and measures frames. `tools/packtest.py box <user@host>` starts a dedicated server with the whole pack on the Linux computer, the hidden game joins it, looks up our recipes in EMI, opens menus and photographs machines.

How they were chosen: the owner's own list first, then the mod lists of 33 popular Fabric packs for 1.21.1: the 40 most downloaded on Modrinth in the adventure, quest, kitchen-sink and lightweight groups, minus those that name fewer than 25 mods. Sodium is in 31 of them, FerriteCore in 30, Mod Menu and Entity Culling in 29, Lithium and ImmediatelyFast in 27, ModernFix in 26.

## What ships

| Group | Mods | Why |
| --- | --- | --- |
| Speed | [Sodium](https://modrinth.com/mod/sodium), [Lithium](https://modrinth.com/mod/lithium), [FerriteCore](https://modrinth.com/mod/ferrite-core), [ModernFix](https://modrinth.com/mod/modernfix), [Entity Culling](https://modrinth.com/mod/entityculling), [ImmediatelyFast](https://modrinth.com/mod/immediatelyfast), [Clumps](https://modrinth.com/mod/clumps), [Dynamic FPS](https://modrinth.com/mod/dynamic-fps) | More frames, less memory, no change to the rules |
| Looks | [Iris](https://modrinth.com/mod/iris), [Sodium Dynamic Lights](https://modrinth.com/mod/sodium-dynamic-lights), [Continuity](https://modrinth.com/mod/continuity), [Reese's Sodium Options](https://modrinth.com/mod/reeses-sodium-options) | Shaders, see below. A torch in the hand gives light. Glass joins up |
| Slots | [Trinkets](https://modrinth.com/mod/trinkets) | Our rings, belts and charms need it. The backpack uses its back slot, so there is only one kind of slot |
| Recipes | [EMI](https://modrinth.com/mod/emi) | Reads our crafting and cooking recipes by itself |
| Map | [Xaero's Minimap](https://modrinth.com/mod/xaeros-minimap) | The next few houses. See below |
| Compasses | [Nature's Compass](https://modrinth.com/mod/natures-compass), [Explorer's Compass](https://modrinth.com/mod/explorers-compass) | For the ordinary Overworld only |
| Inventory | [Inventory Profiles Next](https://modrinth.com/mod/inventory-profiles-next), [Mouse Tweaks](https://modrinth.com/mod/mouse-tweaks), [Traveler's Backpack](https://modrinth.com/mod/travelersbackpack), [Equipment Compare](https://modrinth.com/mod/equipment-compare) | Sort with the middle mouse button, more room for loot, worn piece next to the new one with Shift |
| World | [You're in Grave Danger](https://modrinth.com/mod/yigd), [Leaves Be Gone](https://modrinth.com/mod/leaves-be-gone) | Nothing is lost on death. Felled trees clear up quickly |
| Information | [Jade](https://modrinth.com/mod/jade), [AppleSkin](https://modrinth.com/mod/appleskin), [Neat](https://modrinth.com/mod/neat), [Status Effect Bars](https://modrinth.com/mod/status-effect-bars), [Pick Up Notifier](https://modrinth.com/mod/pick-up-notifier) | What is this, how healthy is it, what did I just get |
| Controls | [Controlify](https://modrinth.com/mod/controlify), [Controlling](https://modrinth.com/mod/controlling), [Zoomify](https://modrinth.com/mod/zoomify), [macOS Input Fixes](https://modrinth.com/mod/macos-input-fixes), [Shoulder Surfing](https://modrinth.com/mod/shoulder-surfing-reloaded) **(off)** | Controller, key search, zoom, camera over the shoulder |
| Friends | [Simple Voice Chat](https://modrinth.com/mod/simple-voice-chat), [Chat Heads](https://modrinth.com/mod/chat-heads), [e4mc](https://modrinth.com/mod/e4mc) **(off)** | Push to talk. e4mc opens a single player world to friends through a public relay, so the player decides |
| Safety | [Advanced Backups](https://modrinth.com/mod/advanced-backups), [Debugify](https://modrinth.com/mod/debugify), [Mod Menu](https://modrinth.com/mod/modmenu), [YOSBR](https://modrinth.com/mod/yosbr) | A copy of the world every hour of play, at most 5 GB. Old bugs fixed |
| Machines | [Create](https://github.com/ledokua/Create-1.21.1-fabric-unofficial), Fabric port by LeDok | What one needs to get on. See below |
| Farm and kitchen | [Farmer's Delight](https://modrinth.com/mod/farmers-delight-refabricated), [TONI's Farming Expansion](https://github.com/HERTRUCKKSKSKSK/TONIs-Mods/tree/main/farming-expansion), [Tide 2](https://modrinth.com/mod/tide), [RightClickHarvest](https://modrinth.com/mod/rightclickharvest) | Cooking, watering cans and sickles, fishing, harvest with one click |
| Storage | [Tom's Simple Storage](https://modrinth.com/mod/toms-storage), [Reinforced Chests](https://modrinth.com/mod/reinforced-chests), [Lootr](https://modrinth.com/mod/lootr) | All chests on one screen, the base for our bigger chests, own loot for every player |
| Drops | [EMI Loot](https://modrinth.com/mod/emi-loot) | EMI also shows where a thing drops |
| Caves | [YUNG's Better Dungeons](https://modrinth.com/mod/yungs-better-dungeons), [YUNG's Better Mineshafts](https://modrinth.com/mod/yungs-better-mineshafts) | Better dungeons and mines in world 1 |
| Enchantments | [NeoEnchant+](https://modrinth.com/mod/neoenchant) | Many more enchantments. The menu to pick them is our own, so Enchanting Infuser stays out |
| Tools | [VeinMiner](https://modrinth.com/mod/veinminer) | A whole vein at once, only with the tool upgrade of world 2 |

The two mods marked off arrive as `.jar.disabled`. The launcher's mod list turns them on.

## Settings that matter

| What | Setting |
| --- | --- |
| **Minimap** | Top right, thin brass frame, north up. Radar and cave mode off, for the player and again as server rule. Marks the place of death. No update messages, no internet access |
| **Keys** | Wireless storage terminal Z, Create's toolbox and tool menus Right Alt (Left Alt is our dodge roll), zoom has no key, backpack H, voice settings O, push to talk Caps Lock. U belongs to our "What now?", I to the belt, Left Alt to the dodge roll. F7 switches the shader on and off. Everything else that sat on B, C, G, K, M, R or V has no key. Inventory Profiles Next had two-key combinations with R, one of which throws everything out. They are empty now |
| **EMI** | Shows what can be made right now. The full list appears on the second page and when searching |
| **Jade** | Name only. It does not show what is inside a closed chest |
| **Neat** | A thin bar over hurt creatures, no numbers, not over bosses |
| **Grave** | Appears at the last solid ground, so lava and the void do not swallow it. Nobody else can open it, it never expires, keeps all experience |
| **Backpack** | Special powers off, because they give strength and healing. Not sold by villagers. 45, 72 and 99 slots for our three steps, none of its old upgrades in chests. Games that exist already get the new sizes once at the start (`core/OldSettings`) |
| **Tom's Storage** | Beacons have no role (all beacon levels -1). The plain Wireless Terminal reaches 16 blocks |
| **Reinforced Chests** | A window of 6 rows that scrolls, or the big ones are higher than a laptop's screen |
| **VeinMiner** | Only with our permission, which our code gives for the upgraded pickaxe. One group: our ores (`#worldkeepers:vein_ores`). At most 64 blocks, no wait, no wear. **Sends no statistics, does not update itself, shows no update notes** |
| **RightClickHarvest** | A hoe harvests one plant, not many. The sickle does more, and goes first |
| **Tide** | No journal as a gift, no pop-ups. Any rod works, its fishing game is on |
| **Compasses** | All biomes and structures from our twelve namespaces are blocked. Direction only, no coordinates |
| **First start** | No welcome screens, donation prompts or update pop-ups seen in the test |

**Do not ship a plain `options.txt`.** Launchers put it back on every update and the player's keys are gone. The one in the YOSBR folder needs the line `version:3955`, otherwise the game takes it for a very old file and drops every setting in it.

## Do our recipes show in EMI?

Yes, all of them. Tried on 2026-12-24 in the real game, joined to a dedicated server with the whole pack: 738 recipe files of ours, 738 with a page. The 31 recipes we took out are gone. For every kind one recipe **of ours** was opened: from the item to the recipe, and from an ingredient to its uses.

![Our recipes on the pages of Create](emi_create.jpg)

| Kind | Page in EMI | Ours | Shown machine | Tried with |
| --- | --- | --- | --- | --- |
| Create: milling | yes | 6 | Millstone | Ember Dust |
| Create: pressing | yes | 18 | Mechanical Press | Sky Gold Sheet |
| Create: washing | yes, *Bulk Washing* | 9 | Encased Fan with water | Clean Staple |
| Create: mixing | yes | 32 | Mechanical Mixer, Basin | Raw Giant Pie |
| Create: compacting | yes | 7 | Mechanical Press, Basin | Pencil Lead |
| Create: sawing | yes | 6 | Mechanical Saw | State Timber |
| Create: filling | yes, *Filling by Spout* | 9 | Spout | Bell Body |
| Create: emptying | yes, *Item Draining* | 4 | Item Drain | Ice Water |
| Create: deploying | yes | 14 | Deployer, Depot, Belt | Hook Strap |
| Create: haunting | yes, *Bulk Haunting* | 5 | Encased Fan with soul fire | Dream Down |
| Create: sandpaper | yes | 6 | Sand Paper | Crown Ruby |
| Create: crushing | yes | 14 | Crushing Wheels | Giantiron Dust |
| Create: mechanical crafting | yes | 19 | Mechanical Crafter | Sky Bell |
| Create: sequenced assembly | yes, *Recipe Sequence* | 7 | the machine of each step | Armor Plate |
| Farmer's Delight: cutting board | yes | 13 | Cutting Board | Silver Thread |
| Farmer's Delight: cooking pot | yes | 17 | Cooking Pot | Carp Pie |
| TONI's farming tools | yes, ordinary crafting | | Crafting Table | Iron Sprinkler. None of the mod's own recipes is left, gold, diamond and netherite cannot be made |
| Tom's Storage | yes, ordinary crafting | | Crafting Table | Storage Terminal, Wireless and Advanced Wireless Terminal. Of the mod's own only looks are left: framed cables, paint kit |
| Bigger chests | yes, ordinary crafting | | Crafting Table | Steel and Tack Steel Chest. The mod's copper to netherite chests are gone |
| Backpack | yes, ordinary crafting | | Crafting Table | Our first upgrade. The mod's iron to netherite upgrades are gone |
| Tide | yes, ordinary crafting | | Crafting Table | Midas Fishing Rod |
| Lootr | has nothing to make | | | |
| EMI Loot: blocks | yes | 1000 | | Test Sheet |
| EMI Loot: our creatures and chests | yes, through tables of our own, see below | 222 and 90 | | Scribble, Nightstand Chest |

![The other mods](emi_others.jpg)

- **EMI Loot reads loot tables only**, and our creatures and chests give their things by code. So `tools/gen.py` writes tables that are only looked at (`loot_table/entities`, `loot_table/chests`), nothing drops out of them. Whatever dungeons and bosses give by other code needs the same.
- A new kind of recipe later: `tools/packtest.py box` prints a line `KIND` for each page with the number of ours, and `not in EMI` for whatever is missing.

## Create

There are two unofficial versions for Fabric 1.21.1. Both went through the same test on 2026-12-24: dedicated server, whole pack, real game.

| | LeDok, 6.0.11-fabric.27 | Reforged, 6.0.10.4 |
| --- | --- | --- |
| Starts with the whole pack, client and server | yes | yes |
| Crash in menus or with machines | none | none |
| Create's own pages in EMI | **23 of 23** | **0 of 23**, only its ordinary crafting. It has a plugin for JEI, not for EMI |
| Download | none, has to be built | GitHub, plus the official Create file in `resourcepacks` |

**LeDok's version is in the pack.** The whole system is about crafting, so recipes in EMI are a must. Not tried: trains and long play.

### Building Create

1. Get the source of [LeDok's port](https://github.com/ledokua/Create-1.21.1-fabric-unofficial) at commit `f291c3aed6` (6.0.11-fabric.27).
2. With Java 21: `./gradlew remapJar`. It takes about four minutes.
3. Put `build/libs/Create-6.0.11-fabric.27.jar` into `pack/local`. A build of your own has another checksum: write its sha512, sha1 and size into `pack/companions.json`.

`"local": true` in the list means: a file we may use but not pass on. Create's code is MIT, its pictures, models and sounds are "All Rights Reserved" by the Create Team. `tools/release.py` therefore says NOT READY as long as it is in the pack.

## TONI's mods

The author's account on CurseForge was banned, nobody knows why, and the files are only on GitHub. So the finished files were taken apart on 2026-12-24 and compared with their source, before anything started them.

| File | sha512 |
| --- | --- |
| `tonifarming-1.2.2+fabric-1.21.1.jar` | `d7b69264b4b4b57124d43aecc6e1b9a3e15f26c4c1e0a4957bbf0a375d21c7f01ab97f175e751ea6246f01e3cba5d5155c82747d145945b7165dec876cfad845` |
| `tonicore-fabric-1.21.1-1.1.4.jar` | `9c17f6e923e554411498bc6afd4c9bf844d65ffb76a78390224e48014a2de402f9169303b29439d841aa5bab0083284643c87ac332e52939d2f63ef66f79d737` |

- **Found:** no network, no foreign files (only its own settings in `config`), no strange strings, nothing that starts by itself.
- **One difference:** the farming file has a guide book that is not in the source folder. All of it was read. It opens the author's wiki or donation page in the browser, only when one clicks a button in the book. The book has no recipe with us.
- **A new version has to be compared again** before it comes in. `tools/packtest.py lock` leaves these two alone for that reason, and the checksum keeps out a file that is swapped behind the same link.

## The shader

[Miniature Shader](https://modrinth.com/shader/miniature-shader) 2.19, MIT, 44 KB. **Installed but off.** F7 switches it on and off.

| Measured on one Mac, 14 places, 16 chunks view distance, 22 December 2026 | Frames per second |
| --- | --- |
| As it ships | 232 to 593 |
| Without the far land | 239 to 662 |
| With the shader | 75 to 211, single pauses up to 1.3 seconds after switching |

It is fast enough, but it paints its own fog over the far land: the towers on the horizon are pale or gone, and that view is worth more than the soft light. Our skies, lamps, screens and glowing creatures look right with it. Ground warnings and the arcs of weapons have not been seen with it yet. To ship it on after all: `enableShaders=true` in `config/yosbr/config/iris.properties`.

| Not taken | Reason |
| --- | --- |
| Complementary Reimagined | Its licence allows modpacks with visible credit, but by its source it paints its own sky over ours |
| Photon, MakeUp Ultra Fast | Licences would allow it. Not tried |
| BSL, Solas | All rights reserved |

## Left out, and why

| Mod | Reason |
| --- | --- |
| Xaero's World Map, JourneyMap | A second full map next to ours on M, without rumours and with everything walked past filled in |
| Enchantment Descriptions (until 0.3.1) | Our own tooltip explains every enchantment. The mod would show NeoEnchant's old texts beside our changed ones. Bookshelf and Prickle went with it |
| Waystones | Can be crafted and stands in villages. A second travel network would replace roads, waystations, gateways and the return stone |
| Better Combat | Our weapons handle their own swings and parries. Two systems for one click |
| Polymorph | Picks between recipes with the same ingredients. Ours use their own ingredients, so there is nothing to pick. Look again if two recipes ever clash |
| Inventory Essentials | Moves stacks but does not sort. Inventory Profiles Next was the other choice |
| Sophisticated Backpacks | The Fabric version is an unofficial port, last updated for 1.21.1 in August 2025. Traveler's Backpack is official and from December 2026 |
| Fast Leaf Decay | Leaves Be Gone does the same, has far more users and needs only libraries we already have |
| LambDynamicLights | Its licence asks for written approval. Sodium Dynamic Lights is MIT |
| BadOptimizations | Caches sky and light. Our worlds change both |
| C2ME | Only an alpha for 1.21.1, and it changes world generation |
| Distant Horizons | Writes a second, coarse copy of every world to the disk, and only of land it has seen. Our own far land shows the same hills and towers from the first second and costs one switch |
| Falling Leaves, Particular, better clouds | Our worlds have their own particles per zone, gusts and clouds. A second set would fall in the wrong places |
| AmbientSounds, Presence Footsteps, Sound Physics | We have our own sound and music. The first alone is 81 MB |
| Not Enough Animations, player animation libraries | They move the arms, and so do our weapons |
| FastQuit | Leaves a world before it is saved. Our title screen reads that save |

## Test results

`tools/packtest.py` boots the released game with everything, hidden and muted. `tools/packtest.py tour <scenes> both` measures frames.

- The game starts, makes a world, ends cleanly.
- **Give it 4 GB.** With 1.9 GB and the simple memory collector a clean-up stops the picture for about a second once nine worlds have been visited. With 4 GB and the launcher's own collector the longest pause was a quarter of a second, on a Mac that did fifty other things. `tools/pack.py install` sets both. In other launchers the player has to set 4 GB.
- No key is used twice except Shift, which compares equipment only inside the inventory.
- Two deaths, on land and in the void of the End. The graves gave back everything both times, 23 and 24 stacks, our weapons and their data included. Ring and belt stay on the body.
- Controlify reports two errors at start: its helpers for the recipe book and for Reese's video settings do not load. Not tested with a real controller.
- Simple Voice Chat also connects to itself in a single player world, so macOS may ask for the microphone there. `run_local_server=false` in its server settings stops that, but then friends in a shared world have no voice either.
- **2026-12-24, with the mods of the new system:** a dedicated server with the whole pack starts, the real game joins it, 74 mods together. All menus and settings open, a row of Create's machines is drawn and turns. A press over a Depot makes its sheets, drawn right with the shader off and on. No crash.
- Order of the mods: the game sorts them by id and the later one wins, so our data files beat those of the other mods (`worldkeepers` comes after Create, Farmer's Delight, Tide, TONI, Tom's and VeinMiner). In a development game the order is random without `-Dfabric.debug.disableModShuffle=true`.
- Not tested: voice between two players, restoring a backup, Windows.

## For the others

- **Quests:** things inside a backpack do not count for `have:` and `bring:`.
- **Secret items:** the item tag `c:hidden_from_recipe_viewers` should hide them from EMI. Not tried yet.
- **HUD:** top right belongs to the minimap, about 60 pixels wide at GUI scale 3. Pick-up notes sit bottom right, above the skill bar. Check both once the HUD exists.

## Licences

Every file but Create is downloaded from its author's place (Modrinth, GitHub for TONI's, the maven of the Create Team for Ponder and Flywheel) and never copied into our download. That matters: Entity Culling allows modpacks hosted on Modrinth and CurseForge but no other copies of its file. Xaero's Minimap allows modpacks and wants a visible link to its page if the pack is offered anywhere else. The pages of Sodium and Simple Voice Chat say nothing about modpacks. Read both licences once more before a public release.
