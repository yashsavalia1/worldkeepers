# Depth comparison: us and the other RPG packs

Written 2026-12-22. Question: what do the big adventure packs have that we lack?

**How sure this is.** The research was cut short.

- Pack facts come mostly from summaries of search results. I opened only the Fantasia page and the Modrinth entries of Prominence II and Better MC. Review samples are small, often fewer than ten people.
- **\*** means from memory, not looked up.
- **Open** means not found or not checked.
- Our side comes from [status.md](../status.md), [progression.md](../progression.md) and a word search through `content/` and `src/main/java`. A missing word is a hint, not proof. Round two is still being built, so a verdict can be out of date within hours.

## Which pack is "Fantasy Asia"?

No pack with that name turned up. **Most likely it is "Fantasia", misheard:** spoken aloud, the two sound nearly the same. That is my guess. The best fit is [waccyy's Fantasia](https://www.curseforge.com/minecraft/modpacks/waccyys-fantasia), an adventure RPG with 349,000 downloads.

Others with a similar name: [Fantasia Reborn](https://www.curseforge.com/minecraft/modpacks/fantasia-reborn) (soulslike) and [Fantasia on Modrinth](https://modrinth.com/modpack/fantasia-plus) (small). If an Asian setting was really meant: [Flatironix's Asian Fantasy](https://www.curseforge.com/minecraft/modpacks/flatironix-asian-fantasy-modpack) or [Eastern World](https://www.curseforge.com/minecraft/modpacks/eastern-world). **Ask the owner.**

## 1. The packs in one line each

| Pack | What players love | What they complain about | Published numbers |
| --- | --- | --- | --- |
| [MC Eternal 2](https://moddex.gg/modpack/mc-eternal-2) | Tough bosses, freedom to do anything | Bloat, unfinished shop, thin quest book, frame drops | "Hundreds" of quests, dungeons and bosses ([listing](https://shockbyte.com/modpacks/mc-eternal-2)) |
| [Beyond Depth](https://mmcreviews.com/all/modpacks/beyond-depth) | Huge exploration that still runs well | Little found. One review calls it underwhelming | [400+ mods](https://curseforge.com/minecraft/modpacks/beyond-depth). 4.7 of 5 from 9 reviews |
| [waccyy's Fantasia](https://www.curseforge.com/minecraft/modpacks/waccyys-fantasia) | Open: no reviews read. It offers people you can befriend, hire and marry, coins, real smithing | Open. Still a beta, the End is closed | No counts on its page |
| [Prominence II](https://modrinth.com/modpack/prominence-2-fabric) | Story, boss fights, voice acting, atmosphere | [Grind, luck, balance, heavy on old computers](https://mmcreviews.com/all/modpacks/prominence-ii-fabric) | 2 campaigns, 10 fates, 16+ passive talents, 5+ active abilities, 100+ stat talents. 2.3 million Modrinth downloads |
| RLCraft | \*Brutal survival, dragons, pride in staying alive | \*Unfair deaths at the start | Open: the search found nothing |
| [DawnCraft](https://moddex.gg/modpack/dawn-craft) | Story progression, bosses in many biomes | [Quests that break, lag, faulty bosses](https://mmcreviews.com/all/modpacks/dawncraft) | Over 200 mods ([doc 01](01-how-modpacks-are-built.md)) |
| [Better MC](https://modrinth.com/modpack/better-mc-forge-bmc4) | \*Vanilla, only more of it | Open | 270+ mods, 100+ quests (doc 01). 2.4 million Modrinth downloads |
| [Integrated MC](https://mmcreviews.com/all/modpacks/integrated-minecraft) | Structures that use every mod's blocks and loot | Create is hard to avoid, two magic systems that ignore each other | 4.3 of 5 from 8 reviews |
| Cisco's | Open: the search found nothing | Open | Open |
| [Vault Hunters 3](https://moddex.gg/modpack/vault-hunters-1-18-2) | Random vaults: go in, die or win, come back stronger | [Grind, recipes that need many gems](https://mmcreviews.com/all/modpacks/vault-hunters-3rd-edition), middling performance | None found |
| [Craft to Exile 2](https://logicservers.com/blog/craft-to-exile-2-minecraft-modpack-review) | Two classes at once, endless loot, map dungeons, professions | Few reviews, [low scores](https://mmcreviews.com/all/modpacks/craft-to-exile-2) without much reason | 407 mods, 2.7 million CurseForge downloads |
| Medieval MC, FTB packs | Open: not looked at | Open | Open |

**The pattern:** players praise story, bosses and surprise. They complain about grind, bloat, broken quests and lag. We are built against the first two. The last two have to be proven by people.

## 2. Aspect by aspect

"Level" and "ahead" describe what is built. No person has played ours yet.

| Aspect | Best pack and why | What we have | Verdict |
| --- | --- | --- | --- |
| Quests and story | Prominence II: two campaigns, spoken dialogue | 204 quests, 12 votes, 4 endings, no dead ends in 12 scripted runs | **Ahead** on choices |
| Bosses | Prominence II: praised fights, Mythic Challenges at the end | 83 bosses and minibosses, announced attacks, encores | **Ahead** in count, as far as others publish one |
| Dungeons and structures | Integrated MC: every mod's blocks and loot in them | 616 buildings and parts, landmarks and small dungeons in round two | Level |
| Dimensions | \*MC Eternal 2: many modded dimensions | 8 big worlds, each with its own rule, plus Museum, Workshop, Night Shift | **Ahead** on depth, fewer in number |
| Weapons | Craft to Exile 2: endless variants | 11 families, tiers, relics with a skill of their own | Level: better single pieces, less variety |
| Armour and transmog | Prominence II: any item can look like any other | 12 sets. No trace of transmog in the code | **Behind** |
| Artifacts and slots | Prominence II: an artifact weapon you upgrade | 35 accessories, 7 slots, artifacts in round two | Level |
| Enchanting | Prominence II: reworked, with a table worth upgrading | Vanilla. No system of our own seen | Behind, small. Relics and tiers do this job |
| Skill trees and classes | Craft to Exile 2: two classes at once | 6 classes, 18 branches, 100 points | Level |
| Difficulty and scaling | \*RLCraft for hardness, Prominence II for scaling | 4 difficulties, group strength, elites | Level. Not tuned by people |
| Loot and rarity | Craft to Exile 2, Vault Hunters: every drop can surprise | Fixed rewards, relics, a boss always pays | **Behind** on surprise |
| Gems, sockets, reforging | Craft to Exile 2\* | The forge raises tiers. No trace of sockets or reforging | **Behind** |
| Crafting and professions | Craft to Exile 2: cooking, brewing and smithing level you up | Forge, kitchen, 284 recipes. Research room not built | **Behind** |
| Farming and cooking | \*Packs with Farmer's Delight | Cooking recipes, special hoes, a large pantry of odd consumables | Level |
| Fishing | Open | Mentioned in three Java files, no system seen | **Behind** |
| Pets and mounts | \*RLCraft: dragons to ride | Ride system with its own physics, Summoner creatures | Level, once `rides` is in |
| Building blocks | \*Better MC, Medieval MC: thousands through mods | 594 blocks, many with stairs, slabs and walls | Level for a story pack |
| Automation and storage | \*FTB packs, \*Create packs | Traveler's Backpack, sorting | **Missing on purpose** (automation) |
| Villages and NPCs | Prominence II: a capital that changes with the story. Fantasia: hire, befriend, marry | 300 people, places that change by vote | Level. Daily life with them is thinner |
| Economy and shops | Fantasia: coins, purse, reworked trade | Coins and shops. Trading between worlds not built | Behind, small |
| Exploration tools | \*Packs with full maps and waystones | Own map with rumours, minimap, two compasses, 10 travel abilities | Level. Full map and waystones left out on purpose |
| Weather and seasons | Open | Each world has its own sky. No seasons, and the tide does not rise | **Behind** |
| Events and invasions | DawnCraft: invasions built into its own mod (doc 01). Fantasia: caravans, zombie sieges | No trace of world events. The pantry has a Siege Order, effect not read | **Behind** |
| Multiplayer and parties | Vault Hunters\* | Votes, group strength, catch-up, voice chat | **Behind:** no two players have ever met in it |
| Endgame | Vault Hunters: random runs without end | Night Shift (endless run), encores, records, Merciless | Level, if Night Shift lands |
| Quality of life | Beyond Depth: 400+ mods and still praised for running well | 40 comfort mods, graves, backups, controller support | Level. No accessibility options seen |
| Atmosphere | Prominence II: its own look down to the menus | Everything drawn for these worlds | **Ahead** on unity |
| Sound and voices | Prominence II: voice acting | 19 pieces of music, 367 sounds, no voices. Nobody has listened to them | **Behind** on voices |

## 3. The gaps that matter

Ranked by how much a player would miss it. **All of them can be closed with our own systems, so no new mod is proposed.** That also means I did not check any mod on Modrinth. If one is wanted for fishing or seasons, its version, licence and fit are open.

| # | Gap | Why players would miss it | Cheapest good way | Effort | Area |
| ---: | --- | --- | --- | --- | --- |
| 1 | **Playing together is unproven** | These packs live on groups. DawnCraft shows what broken quests do to a good story | Two people, one evening, real server: prologue, a vote, a boss, a death, one leaves and returns. Fix what breaks | Small to test, fixes open | the core |
| 2 | **Loot never surprises** | The second chest feels like the first. Random finds are why people replay Vault Hunters and Craft to Exile | One small twist on found weapons that changes a move, never a percentage. The forge can swap it. Look at `Quirks.java` first, it may be half of this | Medium | gear, relics |
| 3 | **No home of your own** | After 40 hours people want a place for trophies and friends | Build the planned plots and player rooms in the Workshop, with stands for relics and boss trophies | Medium | workshop |
| 4 | **No transmog** | The best-looking set is rarely the best one | A mirror at the forge that stores another item's look on yours. Free, reversible, only looks you have owned | Small to medium | gear, looks |
| 5 | **The world never comes to you** | Between quests nothing happens unless you go there | Three announced events: a raid on Firstmark, a travelling fair, a hunted elite. Never touch player buildings, allow opting out | Medium | foes, firstmark |
| 6 | **No craft to get good at** | Peaceful players have no ladder of their own | Three trades (smith, cook, finder) with five steps each, counted by the existing feats. Each step gives a recipe or a trick | Medium | pantry, workshop, logbook |
| 7 | **No voices** | Prominence II is praised for them | Short wordless murmurs made by code, one tone per main character. Real voices cost money: the owner decides | Small | sound, friends |
| 8 | **Fishing is an afterthought** | It is the classic quiet hour with friends | A catch list for each world's water, one absurd big fish each, a size record, two dishes | Small | pantry, logbook |
| 9 | **Worlds stand still** | Weather and tides make a place feel alive | Build the missing tide on the Borrowed Moon first. One rare weather per world after that. No seasons: several worlds stop time on purpose | Medium | borrowed_moon, then each world |
| 10 | **Trade is thin** | MC Eternal 2 is criticised for exactly this, an unfinished shop | Build the planned post desk: each settled world sends one offer a day and wants something from another | Medium | workshop, links |
| 11 | **No accessibility options seen** | Flashes, shaking and small text shut people out | Switches for flashes and camera shake, larger dialogue text, hold or toggle. Check first what `ui` already has | Small | ui |

**Leave out on purpose:** factory automation, waystones, a second full map, thirst and temperature, two classes at once, hundreds more mods. Bloat and grind are the complaints we can avoid for free.

## Still open

- Which pack the owner means by "Fantasy Asia"
- RLCraft, Cisco's, Medieval MC and FTB: no sources read. Better MC and Fantasia: no reviews read
- Counts of bosses, quests and dungeons for most packs
- What `Quirks.java`, the Siege Order, the wardrobe in `WorkshopExtra.java` and the work on looks, playing together and rides already cover. They could close or shrink gaps 2, 4, 5 and 7
- Any Modrinth check of mods
