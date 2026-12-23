# RPG building blocks: how others do it, and what we should do

Researched 2026-12-22. Target: Fabric 1.21.1 first, NeoForge noted. "Our code" means the existing Fabric mod.

How to read this:
- **(memory, unverified)** = not checked in this pass.
- **(my call)** = a design judgement or arithmetic, not a sourced fact.
- Vanilla internals were read from a [23w51 (1.20.4) decompile](https://github.com/MCFireworkDev/MinecraftDeobfuscated-Mojang), not 1.21.1. Check them against our own mapped jar before coding.
- "1.21.1 F / N" means a Fabric / NeoForge build is listed on Modrinth for 1.21.1. Licence notes are not legal advice.

| # | Topic | Verdict | Main reason |
| --- | --- | --- | --- |
| 1 | Unique landmarks | BUILD a custom StructurePlacement (Twilight Forest approach) | Vanilla placement types cannot say "exactly one of each, spread on a circle" |
| 2 | Hub city | BUILD: fixed site at 0,0, authored NBT pieces | Only way to get the same city on any seed |
| 3 | Dimensions | BUILD: noise settings JSON plus our own density functions and biome source | Twilight Forest does this on the vanilla noise generator |
| 4 | Classes and skills | BUILD skills, levels, stats. DEPEND on Better Combat for melee feel (optional) | Spec's mixed skills are custom code anyway |
| 5 | Weapon families | BUILD on vanilla data components | Vanilla already does the storage |
| 6 | Quests and dialogue | BUILD | FTB Quests and Heracles are quest trees, not a Genshin-like flow |
| 7 | Maps | BUILD our own map screen | We know every landmark position; the spec wants illustration and rumours |
| 8a | Accessories | DEPEND on Accessories | One API on both loaders, MIT |
| 8b | Animation | DEPEND on GeckoLib and playerAnimator | Standard, MIT, both loaders |
| 8c | Arenas and rematches | BUILD (boss spawner block) | Small, and we have a boss base class |
| 8d | Parties | BUILD small; optional Open Parties and Claims hook later | We only need shared quest credit |
| 9 | Title, loading, intro, credits | BUILD in our mod | Own screens are cheap for us |
| 10 | Voice lines | BUILD: streamed mono ogg plus subtitles | Vanilla sounds.json is enough |

## 1. Guaranteed unique landmarks

### What vanilla gives
- A structure set places with `random_spread` (a repeating grid, spacing and separation 0 to 4096 chunks) or `concentric_rings` (count 1 to 4095, rings in units of 6 chunks) ([Structure set](https://minecraft.wiki/w/Structure_set)).
- `random_spread` repeats across the whole world, so it never means "exactly one" ([Structure set](https://minecraft.wiki/w/Structure_set)).
- `concentric_rings` is stronghold logic. It has no per-structure angle, and biome preference moves a start by up to 112 blocks ([Structure set](https://minecraft.wiki/w/Structure_set)).
- `exclusion_zone` names only one other set, with a range of at most 16 chunks ([Structure set](https://minecraft.wiki/w/Structure_set)).
- A set with `weight` entries picks one of its structures per attempt, so it does not promise each one appears ([Structure set](https://minecraft.wiki/w/Structure_set)).

### Twilight Forest
Code is [LGPL 2.1](https://github.com/TeamTwilight/twilightforest/blob/latest/LICENSE). Files below are from the `latest` branch (26.4); a [`1.21.1` branch](https://github.com/TeamTwilight/twilightforest/tree/1.21.1) exists but I did not diff these classes against it.
- Landmarks sit on a 256-block grid. Each cell centre is jittered by a few chunks from a hash of the cell coordinates ([LegacyLandmarkPlacements](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/util/landmarks/LegacyLandmarkPlacements.java)).
- The biome at the cell picks the boss landmark. Otherwise a seeded weighted pick chooses a common one, with forced slots for Lich towers and Naga courtyards (same file).
- [LandmarkGridPlacement](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/world/components/structures/placements/LandmarkGridPlacement.java) is a custom `StructurePlacement` that answers "is this chunk a landmark centre".
- [AvoidLandmarkGridPlacement](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/world/components/structures/placements/AvoidLandmarkGridPlacement.java) keeps ordinary structures 80 blocks off landmark centres and can avoid several structure sets, which vanilla cannot.
- Terrain is shaped for landmarks with custom [density functions and a beardifier](https://github.com/TeamTwilight/twilightforest/tree/latest/src/main/java/twilightforest/world/components/chunkgenerators).
- **Magic map**: it extends vanilla `MapItem` with its own saved data. It covers a 2048-block square at 16 blocks per pixel, paints biome colours in a 512-block radius as you walk, and adds an icon when you pass a landmark centre ([MagicMapItem](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/item/MagicMapItem.java)). Conquered landmarks are saved on the map ([TFMagicMapData](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/item/mapdata/TFMagicMapData.java)).
- It does **not** guarantee one of each near spawn. It guarantees a dense repeating field.

### Other precedents
- [StructureTutorialMod](https://github.com/TelepathicGrunt/StructureTutorialMod) (MIT) is the reference template for custom jigsaw structures; search results say it includes a distance-based custom placement (class not opened, unverified).
- [Finite Structures](https://modrinth.com/mod/finite-structures) (MIT, 1.21.1 F/N) caps structure counts around spawn or 0,0. A cap is not a guarantee.
- [Structurify](https://modrinth.com/mod/structurify) (CC BY-NC-ND) and [Explorer's Compass](https://modrinth.com/mod/explorers-compass) (CC BY-NC-SA) tune or find structures. Neither solves this.
- [Lithostitched](https://modrinth.com/mod/lithostitched) (MIT, 1.21.1 F/N) adds an [alternate jigsaw structure type](https://github.com/Apollounknowndev/lithostitched). Not needed for placement (my call).
- I found no library that does "one of each, spread around spawn". Not an exhaustive search.

### Recommended algorithm (my call)
1. **Centre.** Use 0,0 in every dimension. Move world spawn and portal arrival to it. Then placement never depends on spawn search.
2. **Plan.** `plan(worldSeed, dimensionId)` is a pure function returning `{structure -> chunk, rotation}`. No world access, so any worker thread gets the same answer in any generation order.
3. **Angles.** With N landmarks, shuffle them by seed. Angle = seedOffset + i × 360/N, jittered by at most ±0.25 × 360/N.
4. **Radius.** Give each landmark an authored band, such as 350 to 500 for early ones and 700 to 850 for late ones. Cap centre distance at 1000 minus half the footprint.
5. **Overlap.** Check every pair's footprint plus 48 blocks of margin. On failure, advance the seeded random and retry. Ten sites at radius 600 have about 375 blocks of arc each.
6. **Placement type.** `UniqueRingPlacement.isPlacementChunk(state, x, z)` returns `plan(state.getLevelSeed(), dim).get(id) == (x, z)`. Pass the dimension id in the structure set JSON.
7. **Never fail.** The structure's biome tag allows everything and `findGenerationPoint` always returns a stub. The land adapts to the landmark, not the reverse.
8. **Terrain.** Our density function reads the same plan and flattens or carves a pad with a soft falloff (the Twilight Forest approach). Our biome source can force a themed biome around each site.
9. **Height.** Pick Y in `findGenerationPoint` from the generator's base height, or use a fixed Y where step 8 sets the ground.
10. **Stability.** Write the plan to per-world saved data on first load and prefer the saved copy, so a mod update cannot move a site. Version the algorithm.
11. **Clearance.** Block other structures inside each footprint, including vanilla villages, with a check on the plan (mixin where structures are attempted).
12. **Maps and locate.** Read positions from the plan. Vanilla `/locate` handles only the two built-in placement types, so add our own command (memory, unverified).
13. **Test.** A headless gametest or unit test running `plan` over 10,000 seeds: every site inside 1000, no overlaps.

Already generated chunks will not gain structures, so ship the plan before worlds are kept (my call).

### Very large structures
- Jigsaw `size` is 0 to 20. `max_distance_from_center` is 1 to 128, or 116 with terrain adaptation ([Jigsaw structure](https://minecraft.wiki/w/Jigsaw_structure); same limits in the [decompiled codec](https://github.com/MCFireworkDev/MinecraftDeobfuscated-Mojang/blob/HEAD/minecraft/src/net/minecraft/world/level/levelgen/structure/structures/JigsawStructure.java)).
- Code-built pieces are limited too: a chunk only looks 8 chunks around itself for structure starts ([ChunkGenerator.createReferences](https://github.com/MCFireworkDev/MinecraftDeobfuscated-Mojang/blob/HEAD/minecraft/src/net/minecraft/world/level/chunk/ChunkGenerator.java)). Pieces further than about 128 blocks from the start chunk will not be placed.
- So one structure start covers about 256×256. For bigger sites, use several starts, each with its own entry in the plan (my call).
- A structure block saves at most 48×48×48 ([Structure Block](https://minecraft.wiki/w/Structure_Block)). Author large buildings as tiles.
- **NBT versus code** (my call): NBT for anything players look at (city, temples, arenas). Code for repetition and terrain fit (shafts, stairs, pillars, bridges). Mix both inside one structure.

## 2. Hub city at spawn

- Make the city the first entry in the plan above, fixed at 0,0, and set world spawn to the square.
- Flatten terrain and force a city biome in radius about 200, blending outward. Then the seed only shapes the countryside (my call).
- Build it as authored NBT districts placed at fixed offsets, not a random jigsaw. The spec wants a recognisable layout (my call).
- Anything wider than about 256 needs several starts (see topic 1).
- NPCs, shops and starter kits attach to marker blocks in the NBT and are spawned by code (my call).
- Protect the city from griefing with our own event handlers (my call).
- Precedent: [Starter Structure](https://modrinth.com/mod/starter-structure) (all rights reserved, 1.21.1 F/N) places a structure at spawn. I did not read its source.
- **Verdict: BUILD.** It is a few hundred lines on top of topic 1 (my call).

## 3. Dimensions and terrain

- Twilight Forest's dimension uses `minecraft:noise` with its own biome source and noise settings ([dimension JSON](https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/generated/resources/data/twilightforest/dimension/twilight_forest.json)).
- Its dimension type sets `min_y` -32, height 288, `ambient_light`, `fixed_time` and a custom sky renderer via `effects` ([dimension type](https://github.com/TeamTwilight/twilightforest/blob/1.21.1/src/generated/resources/data/twilightforest/dimension_type/twilight_forest_type.json)).
- Dimension height can be up to 4064, with build height no higher than 2031 ([Dimension type](https://minecraft.wiki/w/Dimension_type)).

| Option | Use when (my call) |
| --- | --- |
| Noise settings JSON + our density functions | Default. Keeps aquifers, surface rules, carvers and pregeneration working |
| Custom `ChunkGenerator` | The world is not heightmap or noise shaped: a flat island workshop, a layered city built from a plan |

**Libraries**
- [TerraBlender](https://modrinth.com/mod/terrablender) (LGPL-3.0, 1.21.1 F/N): for adding biomes into existing dimensions (memory, unverified). Not needed for our own dimensions.
- [Lithostitched](https://modrinth.com/mod/lithostitched) (MIT, 1.21.1 F/N): extra data-driven worldgen. Skip until we hit a wall.
- [Tectonic](https://modrinth.com/mod/tectonic) (MIT) and [Terralith](https://modrinth.com/mod/terralith) (Stardust Labs licence) both list 1.21.1 F/N: Overworld looks only, and they would need testing against our pads.

**Underground city with a sun** (my call)
- A ceiling dimension with stone as the default block and one huge cavern carved by a density function.
- `has_skylight` false also turns off weather ([Dimension type](https://minecraft.wiki/w/Dimension_type)).
- Light it with `ambient_light` for the base level, placed light blocks near surfaces, and a rendered sun. Block light alone only reaches about 15 blocks (memory, unverified), so a real light source in the middle of a huge cave will not work.
- The sun itself is a large entity or block entity renderer. The "hatching" ending can swap it.
- Vanilla maps behave poorly under a ceiling ([Dimension type](https://minecraft.wiki/w/Dimension_type)), another reason for our own map.
- Do the client sky and sun rendering through Fabric's dimension rendering hooks (memory, unverified).

**Verdict: BUILD**, no worldgen library at the start.

## 4. Classes, skill trees, levels, stats

### Pufferfish's Skills
- [Modrinth](https://modrinth.com/mod/skills): custom licence, 1.21.1 F/N. The repo's [LICENSE](https://github.com/pufmat/skillsmod/blob/HEAD/LICENSE.txt) says All Rights Reserved.
- Trees are data: each category has definitions, skills, connections, and either experience or point exchange ([CategoryConfig](https://github.com/pufmat/skillsmod/blob/26.3/Common/src/main/java/net/puffish/skillsmod/config/CategoryConfig.java)).
- Connections can be normal or exclusive ([SkillConnectionsConfig](https://github.com/pufmat/skillsmod/blob/26.3/Common/src/main/java/net/puffish/skillsmod/config/skill/SkillConnectionsConfig.java)).
- Java API: points tracked per named source, `addPoints`, `getPointsLeft`, `resetSkills`, `openScreen` ([Category API](https://github.com/pufmat/skillsmod/blob/26.3/Common/src/main/java/net/puffish/skillsmod/api/Category.java); read on the 26.3 branch, not 1.21).
- XP sources include killing, dealing and taking damage, crafting and mining, with anti-farming rules ([source tree](https://github.com/pufmat/skillsmod/tree/26.3/Common/src/main/java/net/puffish/skillsmod/experience)).
- **Fits**: named point sources map well to the spec's five sources.
- **Fights**: points belong to a category, so one 100-point pool means one category per class. The screen is theirs and only config-styled. Every real class effect is still our code. `resetSkills` is per category (fine for respec).

### Spell Engine and the RPG Series
- [Spell Engine](https://modrinth.com/mod/spell-engine): GPL-3.0, 1.21.1 F/N. Requires Spell Power, Trinkets, playerAnimator, Cloth Config and Fabric API on Fabric ([1.21.1 versions](https://modrinth.com/mod/spell-engine/versions?g=1.21.1&l=fabric)).
- Spells are JSON, attach to any weapon, and can be active, passive (triggered) or modifiers of other spells ([README](https://github.com/ZsoltMolnarrr/SpellEngine/blob/1.21.1/README.md)). Passives and modifiers are close to the spec's branch mixing.
- [Spell Power](https://modrinth.com/mod/spell-power): LGPL-3.0, 1.21.1 F/N.
- [Skill Tree](https://modrinth.com/mod/skill-tree): all rights reserved, 1.21.1 F/N. It sits on Pufferfish's Skills, Spell Engine and two attribute libraries ([versions](https://modrinth.com/mod/skill-tree/versions?g=1.21.1&l=fabric)).
- [Paladins & Priests](https://modrinth.com/mod/paladins-and-priests) and siblings are content mods: all rights reserved.
- **Fights**: their classes are not ours, so we would use the engine only. GPL-3.0 code linked from our mod likely puts GPL duties on us if we distribute it. Spell containers would compete with our data components for "what can this weapon do".

### Better Combat
- [Modrinth](https://modrinth.com/mod/better-combat): all rights reserved, 1.21.1 F/N. Needs playerAnimator and Cloth Config ([versions](https://modrinth.com/mod/better-combat/versions?g=1.21.1&l=fabric)).
- Data-file API for combos, swing hitboxes, two-handed and dual wield, for any item ([README](https://github.com/ZsoltMolnarrr/BetterCombat/blob/HEAD/README.md), [LICENSE](https://github.com/ZsoltMolnarrr/BetterCombat/blob/HEAD/LICENSE)).
- Players of RPG packs expect this melee feel (my call).
- **Fights**: it replaces melee attack timing, so Perfect Parry, Frenzy and hit-counting heat must be tested against it. Its feature list shows no parry.
- Referencing it from a pack's mod list is normally fine; bundling its jar is not (memory, unverified).

### Attribute libraries
- [Pufferfish's Attributes](https://modrinth.com/mod/attributes): LGPL-3.0, F/N, lists 1.21.1.
- Vanilla attributes can be registered by any mod, and that covers what we need (memory, unverified). Check vanilla caps early: the spec reaches 70 damage.

### Verdict: BUILD the progression, DEPEND lightly on combat (my call)
- **BUILD** levels, the 100-point ledger, 6 classes × 3 branches, respec, the tree screen, mastery gates and attribute modifiers.
  - Store per player: `level, xp, classId, pointsBySource, unlockedNodes`.
  - Copy from Pufferfish: named point sources, data-driven nodes, exclusive links, anti-farming XP.
  - Copy from Spell Engine: a skill is *active*, *triggered passive* or *modifier of another skill*, with triggers such as melee hit, parry, arrow hit, evade. Then "Spellblade + Duelist" is one modifier listening on parry.
- **DEPEND** on Better Combat, soft: ship `weapon_attributes` JSON and keep our weapons working without it.
- **Skip** Spell Engine and Skill Tree. Revisit only if we want their spell content.
- Open spec question: does a player take one class and mix its three branches, or mix across classes? The spec shows branch mixing. Cross-class mixing changes the point maths.

## 5. Weapon families: type, mechanic, tier

- 1.21 items carry typed, saved data components, and mods can register their own ([Fabric docs](https://docs.fabricmc.net/develop/items/custom-data-components); NeoForge has the equivalent, seen in [Silent Gear's registrations](https://github.com/SilentChaos512/Silent-Gear/blob/HEAD/src/main/java/net/silentchaos512/gear/setup/SgDataComponents.java)).

**Precedents**
- [Silent Gear](https://modrinth.com/mod/silent-gear) (MIT, 1.21.1 NeoForge/Forge): tools assembled from parts and materials defined in data packs ([README](https://github.com/SilentChaos512/Silent-Gear/blob/HEAD/README.md)).
- [Apotheosis](https://modrinth.com/mod/apotheosis) (listed all rights reserved, 1.21.1 NeoForge/Forge): rarity and affix layering on ordinary gear (memory, unverified).
- [Tinkers' Construct](https://github.com/SlimeKnights/TinkersConstruct) (MIT): parts plus modifiers; its default branch is 1.20.1.

**Design (my call)**
- **Type** = the item (`solheart_bow` or one `bow` item). It owns handling and animation.
- **Family** = component `family` (registry id). It owns the signature mechanic as hooks: `onHit`, `onDraw`, `onBlock`, `onKill`.
- **Tier** = component `tier` (0 to 5). Damage and speed come from a table keyed by type × tier.
- **Runtime state** (heat, memories) = separate small components, or memory only if it should reset.
- One item per family × type keeps models and recipes simple. Ten families × six types is 60 items, which matches the spec's 60 to 100.
- Upgrading must keep components. A smithing transform carries the base item's data onto the result (memory, unverified for 1.21.1). A custom forge screen that edits `tier` on the same stack avoids the question and supports "1 of 2 worlds helped" gates.
- Recompute attribute modifiers whenever `tier` changes.
- **Verdict: BUILD.** No library helps with our mechanics.

## 6. Dialogue, quest log, choices, state

### FTB Quests
- Listed as [All Rights Reserved on CurseForge](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-fabric), with 1.21.1 among its versions (that page is the Fabric build). The repo has `fabric` and `neoforge` modules on [`1.21.1/main`](https://github.com/FTBTeam/FTB-Quests/tree/1.21.1/main). Not on Modrinth. I found no licence file at the repo root.
- Progress is **per team**: `TeamData` holds task progress, completion and claimed rewards under a team id. Pins are per player ([TeamData](https://github.com/FTBTeam/FTB-Quests/blob/1.21.1/main/common/src/main/java/dev/ftb/mods/ftbquests/quest/TeamData.java)).
- Has chapters, chapter groups and choice rewards (same source tree).
- **Fit**: a graph-shaped quest book. No NPC conversations, and future nodes are a layout concern rather than a story log (my call).

### Heracles (Modrinth name: Odyssey Quests)
- [Modrinth](https://modrinth.com/mod/odyssey-quests): MIT, 1.21.1 F/N. [Source](https://github.com/terrarium-earth/Heracles/tree/1.21.1).
- Progress is saved **per player UUID** ([QuestProgressHandler](https://github.com/terrarium-earth/Heracles/blob/1.21.1/common/src/main/java/earth/terrarium/heracles/common/handlers/progress/QuestProgressHandler.java)), with a [team provider API](https://github.com/terrarium-earth/Heracles/blob/1.21.1/common/src/main/java/earth/terrarium/heracles/api/teams/TeamProvider.java) and pinned quests.
- **Fit**: the best library option, but still a quest-tree UI.

### Dialogue and NPC mods
- [Blabber](https://github.com/Ladysnake/Blabber): LGPL-3.0, a dialogue library; [1.21.1 is Fabric/Quilt only](https://modrinth.com/mod/blabber).
- [Easy NPC](https://modrinth.com/mod/easy-npc): MIT, 1.21.1 F/N, configurable NPCs.
- Custom NPCs: not checked.

### Verdict: BUILD (my call)
The spec's flow is offer, accept or later, log by category, track one, map marker, world triggers, NPC reaction. That is a state machine plus three screens, and we already write screens.

- **Data**: quests and dialogue as JSON in data packs. A quest is stages; a stage has objectives, a map target and next-stage rules. A dialogue is nodes with lines, voice id, conditions, choices and effects.
- **Categories**: a field (`main, world, class, discovery, mastery`). Hidden until accepted.
- **Tracking**: per player. One tracked id drives HUD, compass and map.
- **Copy**: Blabber's node-graph-with-choices shape, FTB's per-player pins, Heracles's team provider seam.

### Who owns what state

| Scope | Holds |
| --- | --- |
| Player | level, class, skills, inventory, tracked quest, starter kit claimed, dialogue lines seen, boss skill points claimed |
| Party | active quest stages and objective progress |
| World | story resolutions (sun hatched or not), opened gateways, city changes, boss arena state, landmark plan |

- Solo play is a party of one.
- World choices need one decider: the quest owner or a party vote. Decide this before writing data formats; it cannot be bolted on.
- A late joiner inherits world facts and gets a catch-up conversation plus the rematch path.

## 7. Dimension maps

| Mod | Licence, 1.21.1 | Notes |
| --- | --- | --- |
| [Antique Atlas 4](https://modrinth.com/mod/antique-atlas-4) | LGPL-3.0+, F/N/Quilt | Hand-drawn tiles, structure markers on discovery, [data-driven by resource pack](https://github.com/sisby-folk/antique-atlas). Needs [Surveyor](https://modrinth.com/mod/surveyor) (LGPL); NeoForge needs Connector |
| [Antique Atlas (original)](https://modrinth.com/mod/antique-atlas) | GPL-3.0, no 1.21.1 | Superseded |
| [Map Atlases](https://modrinth.com/mod/map-atlases) | LGPL-3.0, Fabric listed | [Source](https://github.com/Pepperoni-Jabroni/MapAtlases). Bundles vanilla maps (memory, unverified) |
| [Xaero's Minimap](https://modrinth.com/mod/xaeros-minimap) / [World Map](https://modrinth.com/mod/xaeros-world-map) | ARR, F/N | What many players expect |
| [JourneyMap](https://modrinth.com/mod/journeymap) | ARR, F/N | Has a plugin API (memory, unverified) |
| [Twilight magic map](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/item/MagicMapItem.java) | LGPL-2.1 | See topic 1 |

- **Verdict: BUILD** a full-screen map (my call): a per-player explored grid, biome colours, our hand-drawn icons read from the plan, rumour circles, depth arrows, named pins and shared copies.
- Copy Twilight Forest's "sample biomes around the player, coarse pixels" method and Antique Atlas's tile-per-biome art.
- Alternative if we want to save the screen work: Antique Atlas 4. It is the closest to the illustrated look, but its NeoForge path goes through Connector.
- Let Xaero's and JourneyMap coexist. Consider whether their structure-revealing features spoil hidden sites.

## 8. Accessories, animation, arenas, parties

### Accessories
| Library | Licence | 1.21.1 |
| --- | --- | --- |
| [Accessories](https://modrinth.com/mod/accessories) | MIT | F and N (listed version is a beta) |
| [Trinkets](https://modrinth.com/mod/trinkets) | MIT | Fabric only |
| [Curios](https://modrinth.com/mod/curios) | LGPL-3.0+ | NeoForge only |

- Accessories is data-driven with one common API and credits both others as its basis ([README](https://github.com/wisp-forest/accessories)).
- **DEPEND on Accessories** (my call). If we ever adopt Spell Engine, note it requires Trinkets on Fabric.

### Animation
- [GeckoLib](https://modrinth.com/mod/geckolib): MIT, 1.21.1 F/N/Forge. For bosses, creatures and animated items.
- [playerAnimator](https://modrinth.com/mod/playeranimator): MIT, F/N. Required by Better Combat, so we get it anyway.
- [Player Animation Library](https://modrinth.com/mod/player-animation-library): MIT, F/N, loads Blockbench/GeckoLib-format player animations ([README](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary)). Pick this only if playerAnimator proves too limited.
- **DEPEND.** Writing an animation system is not worth it (my call).

### Boss arenas and rematches
- Twilight Forest uses a [boss spawner block](https://github.com/TeamTwilight/twilightforest/blob/latest/src/main/java/twilightforest/block/BossSpawnerBlock.java) and saves "conquered" state for its map (topic 1).
- **BUILD** (my call): an arena controller block in the NBT with bounds, state (dormant, fighting, cleared), a reset snapshot, and re-summon by altar item or quest.
- Grant first-kill skill points per player and materials every time. Leash the boss to the bounds and reset on party wipe.

### Parties
- [Open Parties and Claims](https://modrinth.com/mod/open-parties-and-claims): LGPL-3.0, 1.21.1 F/N.
- [FTB Teams](https://github.com/FTBTeam/FTB-Teams/tree/1.21.1/main): used by FTB Quests; no licence file seen at the root.
- **BUILD** (my call): invite, leave, shared quest credit. Put it behind one `PartyProvider` call so another mod can supply membership later.

## 9. Title screen, loading, music, intro, credits

### What a pack can do without any mod
- Replace textures, sounds and music through resource packs and `sounds.json` ([Sounds.json](https://minecraft.wiki/w/Sounds.json)).
- Replace the splash text file ([Splash](https://minecraft.wiki/w/Splash)) and the end poem text ([End Poem](https://minecraft.wiki/w/End_Poem)).
- Change the title panorama and logo textures (memory, unverified).
- It cannot add buttons, move widgets, run an intro sequence or show new screens (memory, unverified).

### FancyMenu and Drippy
- [FancyMenu](https://modrinth.com/mod/fancymenu): 1.21.1 F/N. [Licence DSMSL v3.1](https://github.com/Keksuccino/FancyMenu/blob/master/LICENSE.md) allows modpacks only as a referenced download, not bundled files, and no embedding.
- [Drippy Loading Screen](https://modrinth.com/mod/drippy-loading-screen): same licence family, 1.21.1 F/N.

### Verdict: BUILD (my call)
- Title screen and credits are ordinary screens in our mod. Intro is a scripted first-join sequence (camera, comic popups we already have).
- World loading screens can be themed from our mod. The very early startup window happens before or during mod loading and is harder to change (memory, unverified).
- Music: register our own sound events and pick by dimension, biome or boss state.
- Use FancyMenu only if a non-coder needs to lay out menus.

## 10. Voice lines

**Engine facts** ([Sounds.json](https://minecraft.wiki/w/Sounds.json))
- Sounds are `.ogg` files. `subtitle` shows a caption from a translation key.
- `stream: true` is advised for anything over a few seconds, and only 4 streamed instances can play at once.
- Mono sounds fade with distance; stereo does not.

**Precedent**
- [Voices of Wynn](https://modrinth.com/mod/vow) ([source](https://github.com/Team-VoW/WynncraftVoiceProject)): GPL-3.0 Fabric mod voicing most of 130+ Wynncraft quests. Its newest file targets 26.4; I did not check for a 1.21.1 build. Its jar is only about 2.5 MB, so audio is probably delivered separately; **I did not verify how**.
- [Vocation](https://www.curseforge.com/minecraft/mc-mods/vocation) shows pack-authored text plus ogg messages (from a search summary, source not read).

**Plan: BUILD** (my call)
- Generate audio offline. Ship ogg Vorbis, **mono**, in our assets or a separate voice resource pack. One sound event per line, id derived from the dialogue node.
- Play it from the dialogue screen as a non-positional UI sound; stop it on skip. Barks in the world use positional sound.
- Show text in our dialogue box always; add `subtitle` keys for barks. Voice volume gets its own slider or the vanilla voice category.
- **Size** (arithmetic): at about 64 kbit/s, one minute is about 0.5 MB. 10,000 spoken words at 150 words per minute is about 67 minutes, about 32 MB. 100,000 words would be about 320 MB, too big for the main jar.
- **Localisation**: keep text in lang files. I believe vanilla does not switch sound files by language (memory, unverified), so pick `voice/<lang>/<line>` from the client language in code and fall back to English. Ship other languages as separate packs.
- Regenerate only changed lines: store a text hash beside each file.

## Not verified
- Vanilla internals on 1.21.1 itself (read from 1.20.4): jigsaw limits, 8-chunk reference radius.
- `/locate` with custom placements; smithing transform component carry-over in 1.21.1; block light range; client sky hooks.
- Twilight Forest classes on its 1.21.1 branch (read on `latest`); Pufferfish API on its 1.21 branch (read on 26.3).
- How Voices of Wynn delivers audio; Custom NPCs; JourneyMap's API; Map Atlases internals; Apotheosis internals.
- Whether each all-rights-reserved mod's terms permit our planned distribution. Check each project page before release.
- No mod was installed or run. Compatibility claims are from listings and source only.

## Build order this suggests (my call)
1. Landmark plan and placement, with the seed-sweep test.
2. Hub city and terrain pads.
3. State scopes (player, party, world), then quests and dialogue.
4. Progression ledger and skill hooks, tested with Better Combat.
5. Map screen, then voice and presentation.
