# Platform and libraries

Which Minecraft version, which loader, and which existing mods are available there. All numbers come from the public Modrinth API on 2026-12-22.

## Verdict

**Minecraft 1.21.1 on Fabric, Java 21, Mojang mappings.**

- 1.21.1 is where most mods and packs still are, although the game itself is at 26.4.1.
- Our earlier mod already runs on exactly this setup, so its code, tests and tools carry over.
- Every RPG library we might want is there for Fabric.
- The price is KubeJS, the usual pack scripting tool. For 1.21.1 it exists only on NeoForge. We do not need it: our own mod reads data files, and that covers the same ground (see `docs/architecture.md`).

## Mods and packs per version

Projects on Modrinth that support each version.

| Version | Mods: Fabric | Mods: NeoForge | Mods: Forge | Packs: Fabric | Packs: NeoForge | Packs: Forge |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1.20.1 | 18,666 | 5,458 | 26,473 | 4,317 | 267 | 3,084 |
| **1.21.1** | **21,272** | **23,728** | 5,985 | **3,161** | **2,377** | 26 |
| 1.21.11 | 19,327 | 9,172 | 5,005 | 2,988 | 87 | 19 |
| 26.1.2 | 15,066 | 9,766 | 3,986 | 1,402 | 80 | 8 |
| 26.2 | 15,425 | 8,177 | 4,022 | 1,737 | 67 | 5 |
| 26.3 | 12,463 | 7,282 | 3,544 | 1,241 | 36 | 8 |
| 26.4.1 | 3,850 | 2,410 | 1,317 | 92 | 5 | 0 |

How to read it:

- 1.20.1 has the most packs, but it is older and has no data components. Our weapon system depends on those.
- Newer versions keep moving. A pack needs a version that stands still, and 1.21.1 does.
- The most downloaded adventure packs are on 1.21.1 or 1.20.1: Cobblemon Official (11.7M, up to 1.21.1), COBBLEVERSE (7.7M, 1.21.1), Better MC 2 (3.8M, 1.20.1), Prominence II (2.3M, 1.20.1). All four are Fabric.

### Fabric or NeoForge

| Question | Fabric | NeoForge |
| --- | --- | --- |
| Our existing code runs as it is | Yes | No, needs a port |
| RPG Series, Spell Engine, Better Combat, GeckoLib, Pufferfish's Skills | Yes | Yes |
| KubeJS for 1.21.1 | No | Yes |
| Big content mods such as L_Ender's Cataclysm for 1.21.1 | No | Yes |
| Create-style tech mods | Few | Many |

NeoForge would win if Worldkeepers were made from other people's content mods. It is not. The worlds, bosses and weapons are ours, so what matters is our code and the libraries, and Fabric has both.

**What would change this:** deciding to ship several large NeoForge-only content mods. Decide that before the first world is built. Moving later gets more expensive with every world.

## Libraries checked for Fabric 1.21.1

| Need | Library | Licence | Fabric 1.21.1 |
| --- | --- | --- | --- |
| Base API | Fabric API | Apache-2.0 | Yes |
| Animated models | GeckoLib | MIT | Yes |
| Player animations | Player Animation Library | MIT | Yes |
| Weapon swing combat | Better Combat | All rights reserved | Yes |
| Spells as data | Spell Engine | GPL-3.0 | Yes |
| Spell damage attributes | Spell Power Attributes | LGPL-3.0 | Yes |
| Dodge roll | Combat Roll | GPL-3.0 | Yes |
| Skill trees as data | Pufferfish's Skills | Custom | Yes |
| Accessory slots | Accessories | MIT | Yes |
| Accessory slots, older | Trinkets | MIT | Yes, last updated 2024 |
| Worldgen helpers | Lithostitched | MIT | Yes |
| Biome injection | TerraBlender, Biolith | LGPL-3.0 | Yes |
| Overworld terrain | Terralith | Stardust Labs licence | Yes |
| Overworld terrain | Tectonic | MIT | Yes |
| Title screen editor | FancyMenu | Custom (DSMSL) | Yes |
| Quest book from data | Questlog | Apache-2.0 | Yes, small user base (61k) |
| NPCs | Easy NPC | MIT | Yes |
| Guide book | Patchouli | CC-BY-NC-SA | Yes |
| Drawn world map | Antique Atlas 4 | LGPL-3.0 | Yes |
| Drawn world map | Map Atlases | LGPL-3.0 | Yes |
| Recipe viewer | EMI, JEI, REI | MIT | Yes |
| Shaders, speed | Iris, Sodium, Lithium, FerriteCore, ModernFix | Mixed | Yes |
| Far view distance | Distant Horizons | LGPL-3.0 | Yes |
| Parties and claims | Open Parties and Claims | LGPL-3.0 | Yes |
| Shared default settings | Default Options | All rights reserved | Yes |
| Settings screen | Cloth Config, YACL | LGPL-3.0 | Yes |

Not on Modrinth, so check CurseForge before relying on them: FTB Quests, The Twilight Forest.

### Licence rule

- **Depending on a mod** (listing it in the pack) is normal, whatever its licence, as long as the pack downloads it from its own page.
- **Copying code or assets** needs a licence that allows it. MIT and Apache are easy. LGPL and GPL put conditions on our code. "All rights reserved" means no.
- GPL libraries such as Spell Engine need care: linking our core mod tightly to one can oblige us to publish our code under the GPL too. Not legal advice, so check before choosing.
