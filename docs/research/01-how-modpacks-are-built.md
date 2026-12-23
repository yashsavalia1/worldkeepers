# How successful modpacks are built

Researched 2026-12-22. "Judgment" marks my inference or advice. "Snippet" means I saw only a search result.

## Ten lines for Worldkeepers

1. Read this first: Modrinth bans projects that are entirely or primarily AI output ([rules §6](https://modrinth.com/legal/rules)). "Fully AI-generated" as written in the README would not qualify.
2. Write your own mods for systems: classes, skill trees, weapon mechanics, bosses, dimensions' special rules, NPC dialogue.
3. Keep content as data those mods load: quests, dialogue lines, numbers, loot, recipes, rewards.
4. Use the pack layer for other people's mods: configs, scripts that retune recipes, datapacks, menus.
5. A script that needs its own state, UI or new mechanics belongs in a mod.
6. Story comes through NPCs. A journal tracks it. A quest book alone tends to read as a checklist.
7. Give every quest, item and boss a permanent ID from day one. Updates break saves through these.
8. Ship defaults so updates do not overwrite player settings, and test updates on an old world.
9. Mods may not be sold ([EULA](https://www.minecraft.net/en-us/eula)). "Minecraft" may not lead the title ([guidelines](https://www.minecraft.net/en-us/usage-guidelines)).
10. Pick one loader and one version early. Every pack below is pinned to one per release line (judgment).

## The packs

| Pack | Version / loader | Size | Custom or forked code | Quests / story | Gating |
| --- | --- | --- | --- | --- | --- |
| SevTech: Ages | 1.12.2 Forge ([CF](https://www.curseforge.com/minecraft/modpacks/sevtech-ages)) | not stated | yes, several | vanilla advancements | "ages" |
| Enigmatica 2 Expert | 1.12.2 (E2E-Extended [manifest](https://github.com/Krutoy242/Enigmatica2Expert-Extended/blob/master/manifest.json): Forge) | 270 listed ([MODLIST](https://github.com/EnigmaticaModpacks/Enigmatica2Expert/blob/master/MODLIST.md)) | mostly scripts | not checked | recipes |
| Enigmatica 9 | 1.19.2 Forge | 232 ([MODLIST](https://github.com/EnigmaticaModpacks/Enigmatica9/blob/master/MODLIST.md)) | companion mods by others | FTB Quests | recipes, normal/expert |
| GT New Horizons | 1.7.10 ([README](https://github.com/GTNewHorizons/GT-New-Horizons-Modpack)) | 212 GitHub + 31 external ([2.9.0 manifest](https://github.com/GTNewHorizons/DreamAssemblerXXL/blob/master/releases/manifests/2.9.0.json)) | very heavy | 3500+ quest book | tech tiers |
| Create: Above and Beyond | 1.16.5 Forge ([CF](https://www.curseforge.com/minecraft/modpacks/create-above-and-beyond)) | about 131 | pack author also wrote Create | FTB Quests | automation chain |
| Prominence II | 1.20.1 Fabric ([Modrinth](https://modrinth.com/modpack/prominence-2-fabric)) | 641 embedded entries, including resource and data packs (v4.2.0, Modrinth API) | yes, plus a Create fork | campaign; quest mod not confirmed | levels, talents, gear ([CF](https://www.curseforge.com/minecraft/modpacks/prominence-2-hasturian-era), not opened) |
| DawnCraft | 1.18.2 Forge ([CF](https://www.curseforge.com/minecraft/modpacks/dawn-craft)) | "over 200" | custom quest and dungeon mod | custom NPC quests + FTB Quests | quest line, bosses |
| Vault Hunters 3 | 1.18.2 Forge ([CF](https://www.curseforge.com/minecraft/modpacks/vault-hunters-1-18-2)) | not stated | one large mod is the game | goals, artifacts | vault level, research |
| Craft to Exile 2 | 1.20.x Forge ([README](https://github.com/mahjerion/Craft-to-Exile-2)) | not checked | built around the Mine and Slash RPG mod | not checked | RPG levels |
| Better MC (Forge) | 1.20.1 Forge ([Modrinth](https://modrinth.com/modpack/better-mc-forge-bmc4)) | 368 embedded entries (v59, API); page says 270+ mods | few small ones | "100+ quests" | light |

Skipped: FTB's own packs, Integrated Dungeons and Loot, RLCraft, MedievalMC.

### What is in the repos

**SevTech: Ages** ([repo](https://github.com/DarkPacks/SevTech-Ages))
- `src/` holds `config`, `scripts`, `resources`, `structures`, `oresources`, `journeymap`, `fontfiles` ([tree](https://github.com/DarkPacks/SevTech-Ages/tree/master/original/src)).
- Scripts are CraftTweaker, with a `stages.zs`, a `staging` folder and documented load priorities ([scripts](https://github.com/DarkPacks/SevTech-Ages/tree/master/original/src/scripts)).
- Main menu uses Custom Main Menu ([config](https://github.com/DarkPacks/SevTech-Ages/tree/master/original/src/config)).
- Pack team wrote helper mods: [SevTweaks](https://github.com/DarkPacks/SevTweaks) ("where CrT does not support it"), [SevPatches](https://github.com/DarkPacks/SevPatches) (bytecode patches for unsupported mods), [ZenStages](https://github.com/DarkPacks/ZenStages) (staging API for scripts).
- Ore, items and recipes stay hidden until unlocked ([README](https://github.com/DarkPacks/SevTech-Ages#introduction)).

**Enigmatica 2 Expert** ([repo](https://github.com/EnigmaticaModpacks/Enigmatica2Expert))
- About one `.zs` script per mod, plus `contenttweaker/` for new items ([scripts](https://github.com/EnigmaticaModpacks/Enigmatica2Expert/tree/master/scripts)).
- Repo also carries `patchouli_data.json`, `resources/`, `schematics/`, `server_files/`, `automation/`.
- The community continuation adds `asm/`, `mods/` and a TypeScript toolchain ([E2E-Extended](https://github.com/Krutoy242/Enigmatica2Expert-Extended)). Judgment: a large script pack grows its own build tooling.

**Enigmatica 9** ([repo](https://github.com/EnigmaticaModpacks/Enigmatica9))
- KubeJS with `startup_scripts`, `server_scripts`, `client_scripts`, `assets`, `data` ([kubejs](https://github.com/EnigmaticaModpacks/Enigmatica9/tree/master/kubejs)).
- `server_scripts` splits into `base`, `normal`, `expert` ([tree](https://github.com/EnigmaticaModpacks/Enigmatica9/tree/master/kubejs/server_scripts)). The mode choice completes or resets marker quests ([packmode.js](https://github.com/EnigmaticaModpacks/Enigmatica9/blob/master/kubejs/server_scripts/packmode.js)).
- Quests are text files in [config/ftbquests/quests](https://github.com/EnigmaticaModpacks/Enigmatica9/tree/master/config/ftbquests/quests). Also `defaultconfigs/`, `packmenu/`, `patchouli_books/`.
- Release and server scripts are PowerShell and shell, including `remove-client-mods.ps1` ([automation](https://github.com/EnigmaticaModpacks/Enigmatica9/tree/master/automation)).

**GT New Horizons** ([repo](https://github.com/GTNewHorizons/GT-New-Horizons-Modpack), 332 public repos in the [org](https://github.com/GTNewHorizons))
- Pack repo is mostly `config/`, including the BetterQuesting quest book and Custom Main Menu layouts.
- [NewHorizonsCoreMod](https://github.com/GTNewHorizons/NewHorizonsCoreMod) is Java: quest reward tokens, custom research pages, new recipes and items.
- Its [scripts package](https://github.com/GTNewHorizons/NewHorizonsCoreMod/tree/master/src/main/java/com/dreammaster/scripts) has 115 Java recipe files (`ScriptAE2FC.java` and so on). The pack was once described as built with MineTweaker (snippet, [forum](https://forum.industrial-craft.net/thread/11403-newhorizons-ultra-hard-gregified-modpack-via-minetweaker-and-modtweaker-gt-thaum/?pageNo=15)). Judgment: they moved recipes from scripts into a mod. I found no statement of why.
- CI validates quest book pull requests against an item registry ([workflow](https://github.com/GTNewHorizons/GT-New-Horizons-Modpack/blob/master/.github/workflows/build-and-quest.yml)). Nightly builds are tagged in [releases](https://github.com/GTNewHorizons/GT-New-Horizons-Modpack/releases).
- Own assembler builds client and server zips from a manifest ([DreamAssemblerXXL](https://github.com/GTNewHorizons/DreamAssemblerXXL)).

**Create: Above and Beyond** ([CF](https://www.curseforge.com/minecraft/modpacks/create-above-and-beyond))
- Led by simibubi, author of Create. KubeJS adds blocks, items, fluids and machine interactions. FTB Quests also serves as a coin shop.
- I found no official public repo. A [community remake](https://github.com/Keyxel/Create-Above-and-Beyond-Community-Refresh) (1.18.2) is only `config/`, `kubejs/`, `resourcepacks/`, `modlist.html`. It is not the original.

**Prominence II** ([Modrinth](https://modrinth.com/modpack/prominence-2-fabric))
- The public [repo](https://github.com/nvb-uy/ProminenceII-HasturianEra) holds only `meta.json` and `versions/`. The pack source is not there.
- Author mods include [Eternal-Attributes](https://github.com/nvb-uy/Eternal-Attributes) (lore attributes for Prominence content mods) and [Prominent-Create](https://github.com/nvb-uy/Prominent-Create) ("a temporary fork of Create").
- The v4.2.0 dependency list includes FancyMenu, Drippy Loading Screen, Paxi (datapacks), YOSBR (default options) and many balance datapacks ([API](https://api.modrinth.com/v2/project/prominence-2-fabric/version)).

**DawnCraft**
- [DawnCraft-Tweaks](https://github.com/SmileycorpMC/DawnCraft-Tweaks) (MIT) holds dungeon blocks, keys and doors, invasions, and a [quest system](https://github.com/SmileycorpMC/DawnCraft-Tweaks/tree/HEAD/src/main/java/com/afunproject/dawncraft/integration/quests) with NPCs and its own screens.
- Each quest is a Java class. [KingQuest](https://github.com/SmileycorpMC/DawnCraft-Tweaks/blob/HEAD/src/main/java/com/afunproject/dawncraft/integration/quests/custom/quests/dc/KingQuest.java) hard-codes the wanted item and the rewards. Judgment: this is the "should have been data" case. Changing a reward needs a new jar.
- The pack page warns not to remove the `Dawncraft_Resources` and `Dawncraft_Datapack` folders ([CF](https://www.curseforge.com/minecraft/modpacks/dawn-craft)).

**Vault Hunters**
- The old public mod ([Vault-public-S1](https://github.com/Iskallia/Vault-public-S1), 2022, not the current code) has a `SkillTreeScreen` and dozens of [config classes](https://github.com/Iskallia/Vault-public-S1/tree/master/src/main/java/iskallia/vault/config): abilities, talents, research, gear, loot.
- So the systems are code and the numbers are editable config. Third parties retune it that way ([VH API](https://www.curseforge.com/minecraft/mc-mods/vault-hunters-api), snippet).

**Craft to Exile**
- The CTE2 repo now holds little besides README and changelog ([repo](https://github.com/mahjerion/Craft-to-Exile-2)).
- The predecessor [Dissonance](https://github.com/mahjerion/Craft-to-Exile-Dissonance) repo shows `config/` (with FancyMenu and FTB Quests), `defaultconfigs/`, `scripts/`, `openloader/` (datapacks and resources), `patchouli_data.json` and 169 entries in `mods/`.

## 1. The custom mod / pack layer split

### Repeating patterns

| Goes in a mod | Goes in the pack layer | Seen in |
| --- | --- | --- |
| New mechanics, entities, blocks with behaviour | Recipe changes, removals | E2E, E9, GTNH, DawnCraft |
| Player progression systems and their screens | Which tier unlocks what | Vault Hunters, SevTech |
| NPC and quest engine | Quest text, order, rewards | E9, GTNH (DawnCraft breaks this) |
| Patches to other people's mods (mixin, fork) | Balance numbers via config or datapack | SevTech, Prominence |
| | Main menu, loading screen, default keys | SevTech, GTNH, Prominence |

Judgment on size: few packs write many mods. SevTech, DawnCraft and Prominence write small targeted ones. GTNH and Vault Hunters write big ones, and they are the two with the most distinct identity. Worldkeepers's spec is closer to Vault Hunters than to a kitchen-sink pack.

### Regrets and warning signs

I found **no developer post saying "we regret this"**. Below is structural evidence only.

- Scripts hit limits and teams wrote Java around them: [SevTweaks](https://github.com/DarkPacks/SevTweaks), [SevPatches](https://github.com/DarkPacks/SevPatches).
- GTNH recipes now live in Java (see above, reason unverified).
- DawnCraft quest content is in Java classes, so content edits are code edits.
- Forking a big mod creates upkeep. Prominence calls its Create fork "temporary" ([repo](https://github.com/nvb-uy/Prominent-Create)).

### Suggested split for Worldkeepers (judgment)

| README item | Where |
| --- | --- |
| Levels, classes, skill trees, tiers, upgrades | core mod; tree nodes and numbers as JSON |
| Weapon families | mod code for the signature mechanic; stats and recipes as data |
| Quests, dialogue, journal, campaign flags | core mod engine; every quest as data files |
| Bosses | mod code; health, drops and tier as data |
| 10 dimensions, biomes, structures | datapack JSON and structure files first; code only for special rules (gravity, heat) |
| Once-only structures within 1,000 blocks, hub city | mod code for placement |
| Third-party performance, map and QoL mods | pack: config and `defaultconfigs` |
| Recipe unification with other mods | pack: KubeJS or datapacks |
| Title screen, loading screen | pack: FancyMenu, unless it needs game logic |

Rule of thumb: if removing all third-party mods would break it, it may stay in the pack. If the story would break, it belongs in your mod. Start with one core mod plus one content mod, not ten.

## 2. Quests and story

| Approach | Works for | Fails at | Evidence |
| --- | --- | --- | --- |
| Quest book (FTB Quests, BetterQuesting) | guiding changed recipes, tech chains, large task lists | feels like a checklist; story is easy to skip | [GTNH](https://github.com/GTNewHorizons/GT-New-Horizons-Modpack), [E9](https://github.com/EnigmaticaModpacks/Enigmatica9/tree/master/config/ftbquests/quests), [FTB thread](https://forum.feed-the-beast.com/threads/discussion-player-conveyance-guide-or-quest.301589/) |
| Vanilla advancements | open sandbox guidance, no extra mod | little room for dialogue (judgment) | [SevTech](https://github.com/DarkPacks/SevTech-Ages) |
| Custom NPC quests | RPG feel, choices, place in the world | expensive; can end up hard-coded | [DawnCraft](https://github.com/SmileycorpMC/DawnCraft-Tweaks) |
| Lore found in the world | exploration packs | players can miss it | [FTB thread](https://forum.feed-the-beast.com/threads/discussion-player-conveyance-guide-or-quest.301589/) |

- In that old thread, posters complain that quest packs become "checklist tutorials" and want stronger storylines. Others praise books for explaining heavily changed packs. It is a small sample of forum opinion, not data.
- DawnCraft uses both: custom NPC quests and FTB Quests ([CF](https://www.curseforge.com/minecraft/modpacks/dawn-craft)).
- I found no player-feedback study comparing the two.

For Worldkeepers (judgment): NPCs start quests and react to outcomes. Your own journal shows the pinned step and map marker, as the README describes. Use a quest book only as optional reference, or not at all. Branching "any two of three" and endings need campaign flags in your mod, and you must decide per player, party or world.

## 3. Keeping a large pack updatable

### Saves

- GTNH tells players to update one major version at a time and load a world between steps. Once missing blocks are confirmed, the world cannot go back ([wiki](https://wiki.gtnewhorizons.com/wiki/Installing_and_Migrating)).
- The same page says to back up first. A new instance plus copied saves and some local files is the preferred route.
- Quest progress is tied to quest IDs. Tools exist to find duplicate and dangling FTB Quests IDs (snippet, [Quest Doctor](https://www.curseforge.com/minecraft/mc-mods/quest-doctor)).

Rules (judgment): never rename a registry ID without a remap. Never reuse a quest ID. Store a data version in your saved data. Keep a test world from each release and open it in CI or by hand before shipping.

### Versioning, forks, configs

- GTNH pins every mod version in a per-release [manifest](https://github.com/GTNewHorizons/DreamAssemblerXXL/tree/master/releases/manifests).
- Enigmatica keeps `changelogs/` and `MODLIST.md` in the repo.
- `defaultconfigs/` is used by [E9](https://github.com/EnigmaticaModpacks/Enigmatica9/tree/master/defaultconfigs) and [CTE Dissonance](https://github.com/mahjerion/Craft-to-Exile-Dissonance). On Forge it seeds per-world server config for new worlds (from memory, unverified).
- Player settings: [Default Options](https://www.curseforge.com/projects/232131) and [YOSBR](https://modrinth.com/mod/yosbr) set defaults without overwriting existing files (snippet). Do not ship `options.txt` directly.
- Forks: avoid them. Prefer config, datapack, then mixin, then fork (judgment).

### Server and client

- `.mrpack` has `overrides`, `server-overrides` and a client folder, applied in layers ([format](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack)).
- CurseForge server packs are uploaded as an additional file on the main pack file ([policy](https://support.curseforge.com/support/solutions/articles/9000197279-moderation-policies)).
- E9 strips client mods for servers by script ([automation](https://github.com/EnigmaticaModpacks/Enigmatica9/tree/master/automation)). GTNH assembles both zips ([assembler](https://github.com/GTNewHorizons/DreamAssemblerXXL)).

### Build tooling

- [packwiz](https://github.com/packwiz/packwiz) stores one TOML file per mod, so git diffs are clean. [Pakku](https://github.com/juraj-hrivnak/Pakku) is similar and handles overrides (snippet).
- None of the repo top levels I listed showed packwiz or Pakku. They use launcher instance files, manifests or custom scripts.
- Judgment: use packwiz or Pakku anyway. You start fresh. Export `.mrpack` and CurseForge zips from one source, and build your mods' jars in CI.

## 4. Distribution and rules (late 2026)

### Modrinth

- **Outside files.** Allowed only if the file is on Modrinth, or openly licensed, or its page permits it, or the author gave permission you can screenshot. Otherwise "you cannot use the mod" ([permissions](https://support.modrinth.com/en/articles/8797527)).
- **Since 2026-06-23** permission proof is submitted before review for files inside the `.mrpack` ([news](https://modrinth.com/news/article/modpack-permissions)).
- `.mrpack` downloads are limited to approved domains ([format](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack)).
- **AI** ([content rules](https://modrinth.com/legal/rules), modified 2026-08-13):
  - Projects cannot be entirely or primarily AI output.
  - A "Contains AI-generated content" label is required if much of the code is AI, if any assets are primarily AI, or if the design relies on generative AI. It also covers AI-written page text.
  - No AI-made or AI-derived images anywhere on the project page, icon included.
  - AI-assisted work is allowed where the human contributed "in a primary and significant way" ([news](https://modrinth.com/news/article/ai-policy-and-disclosures/)). The 45-day grace period ended 2026-09-27.
  - "Primarily" has no threshold. Voices and modpacks are not mentioned. Judgment: AI voices are assets, so disclose them.

### CurseForge

- Packs must be exported by the CurseForge App. Manual manifest edits are not allowed. Every CurseForge-hosted mod must exist and be approved there ([policy](https://support.curseforge.com/support/solutions/articles/9000197279-moderation-policies), modified 2026-10-22).
- Mods from elsewhere must be on the [approved list](https://support.curseforge.com/support/solutions/articles/9000197908-non-curseforge-mods-that-are-approved-for-modpacks), and go in `overrides/mods`. Personal permissions are not accepted.
- Third-party content needs a licence or explicit permission.
- AI: the only rule I found is that AI-modified showcase images that may mislead need a visible disclaimer. No general rule on AI code, assets or voices was found. That is absence of evidence, not permission forever.

### Mojang / Microsoft

- Mods must be original and must not contain a substantial part of Mojang code. You may not distribute a modded game ([EULA](https://www.minecraft.net/en-us/eula)).
- **Money.** The EULA says you may not sell mods or "try to make money from them" ([EULA](https://www.minecraft.net/en-us/eula)). Servers may charge for access or sell entitlements under conditions ([guidelines](https://www.minecraft.net/en-us/usage-guidelines)). Donation and ad-reward specifics for packs: get advice before relying on them.
- **Name.** "Minecraft" may be in a secondary title, never the primary or dominant name ([guidelines](https://www.minecraft.net/en-us/usage-guidelines)).
- Public sharing counts as commercial use even when free. Include "NOT AN OFFICIAL MINECRAFT [PRODUCT]. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT" ([guidelines](https://www.minecraft.net/en-us/usage-guidelines)).
- The first working title contained "Claude", Anthropic's product name. Their [trademark guidelines](https://www.anthropic.com/legal/trademark-guidelines) only allow approved use, so the pack is now called Worldkeepers.

## What to do next (judgment)

1. Decide the AI question now. Plan for real human authorship in design, writing and selected art, plus honest disclosure. Make the icon and page images by hand.
2. Define the data formats for quests, dialogue, skills and weapons before writing content.
3. Build one dimension end to end, then update that world twice to prove saves survive.
4. Record the licence and source of every third-party mod on the day you add it.

## Not verified

- Why any team moved logic between scripts and mods. No first-hand regret posts found.
- Original Create: Above and Beyond source, and whether it used a pack-specific mod.
- Prominence II's quest and dialogue system, and its private pack source.
- Current Vault Hunters code. Only the 2022 public snapshot was read.
- Craft to Exile 2's current configs and quests.
- Mod counts marked "not stated" or "not checked".
- How Modrinth judges "primarily AI" for a modpack, and either platform's stance on AI voices.
- Licence terms of any specific AI voice service. Not researched.
- Forge `defaultconfigs` behaviour (from memory, unverified).
