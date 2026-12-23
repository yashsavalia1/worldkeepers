# Companion mods

Which mods by other people ship with Worldkeepers, why, and what was left out. Checked on 2026-12-22 for Minecraft 1.21.1 on Fabric.

- **List:** `pack/companions.json`, 57 files, 52 MB. 40 mods for the player, 16 libraries and one shader. Exact versions, checksums and licences are in there.
- **Settings:** `pack/companions/overrides/config/yosbr/`. The mod YOSBR copies them into place once and never overwrites what the player changed.
- **Test:** `tools/packtest.py` boots the released game with everything, hidden and muted. `tools/packtest.py lock <slug>` fetches a newer version of a mod. `tools/packtest.py tour <scenes> both` photographs our worlds with and without the shader and measures frames.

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
| Information | [Jade](https://modrinth.com/mod/jade), [AppleSkin](https://modrinth.com/mod/appleskin), [Neat](https://modrinth.com/mod/neat), [Enchantment Descriptions](https://modrinth.com/mod/enchantment-descriptions), [Status Effect Bars](https://modrinth.com/mod/status-effect-bars), [Pick Up Notifier](https://modrinth.com/mod/pick-up-notifier) | What is this, how healthy is it, what did I just get |
| Controls | [Controlify](https://modrinth.com/mod/controlify), [Controlling](https://modrinth.com/mod/controlling), [Zoomify](https://modrinth.com/mod/zoomify), [macOS Input Fixes](https://modrinth.com/mod/macos-input-fixes), [Shoulder Surfing](https://modrinth.com/mod/shoulder-surfing-reloaded) **(off)** | Controller, key search, zoom, camera over the shoulder |
| Friends | [Simple Voice Chat](https://modrinth.com/mod/simple-voice-chat), [Chat Heads](https://modrinth.com/mod/chat-heads), [e4mc](https://modrinth.com/mod/e4mc) **(off)** | Push to talk. e4mc opens a single player world to friends through a public relay, so the player decides |
| Safety | [Advanced Backups](https://modrinth.com/mod/advanced-backups), [Debugify](https://modrinth.com/mod/debugify), [Mod Menu](https://modrinth.com/mod/modmenu), [YOSBR](https://modrinth.com/mod/yosbr) | A copy of the world every hour of play, at most 5 GB. Old bugs fixed |

The two mods marked off arrive as `.jar.disabled`. The launcher's mod list turns them on.

## Settings that matter

| What | Setting |
| --- | --- |
| **Minimap** | Top right, thin brass frame, north up. Radar and cave mode off, for the player and again as server rule. Marks the place of death. No update messages, no internet access |
| **Keys** | Zoom Z, backpack H, voice settings O, push to talk Caps Lock. U belongs to our "What now?", I to the belt, Left Alt to the dodge roll. F7 switches the shader on and off. Everything else that sat on B, C, G, K, M, R or V has no key. Inventory Profiles Next had two-key combinations with R, one of which throws everything out. They are empty now |
| **EMI** | Shows what can be made right now. The full list appears on the second page and when searching |
| **Jade** | Name only. It does not show what is inside a closed chest |
| **Neat** | A thin bar over hurt creatures, no numbers, not over bosses |
| **Grave** | Appears at the last solid ground, so lava and the void do not swallow it. Nobody else can open it, it never expires, keeps all experience |
| **Backpack** | Special powers off, because they give strength and healing. Not sold by villagers |
| **Compasses** | All biomes and structures from our twelve namespaces are blocked. Direction only, no coordinates |
| **First start** | No welcome screens, donation prompts or update pop-ups seen in the test |

**Do not ship a plain `options.txt`.** Launchers put it back on every update and the player's keys are gone. The one in the YOSBR folder needs the line `version:3955`, otherwise the game takes it for a very old file and drops every setting in it.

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
| Waystones | Can be crafted and stands in villages. A second travel network would replace roads, waystations, gateways and the return stone |
| Better Combat | Our weapons handle their own swings and parries. Two systems for one click |
| Polymorph | Picks between recipes with the same ingredients. Ours use their own ingredients, so there is nothing to pick. Look again if two recipes ever clash |
| Inventory Essentials | Moves stacks but does not sort. Inventory Profiles Next was the other choice |
| Sophisticated Backpacks | The Fabric version is an unofficial port, last updated for 1.21.1 in August 2025. Traveler's Backpack is official and from December 2026 |
| Fast Leaf Decay | Leaves Be Gone does the same, has far more users and needs only libraries we already have |
| LambDynamicLights | Its licence asks for written approval. Sodium Dynamic Lights is MIT |
| EMI Loot | Lists what every chest and boss drops |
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
- Not tested: a dedicated server, voice between two players, restoring a backup, Windows.

## For the others

- **Quests:** things inside a backpack do not count for `have:` and `bring:`.
- **Secret items:** the item tag `c:hidden_from_recipe_viewers` should hide them from EMI. Not tried yet.
- **HUD:** top right belongs to the minimap, about 60 pixels wide at GUI scale 3. Pick-up notes sit bottom right, above the skill bar. Check both once the HUD exists.

## Licences

Every file is downloaded from Modrinth and never copied into our download. That matters: Entity Culling allows modpacks hosted on Modrinth and CurseForge but no other copies of its file. Xaero's Minimap allows modpacks and wants a visible link to its page if the pack is offered anywhere else. The pages of Sodium and Simple Voice Chat say nothing about modpacks. Read both licences once more before a public release.
