# The engine

Minecraft 1.21.1, Fabric, Java 21, Mojang names. One mod, `worldkeepers`, package `dev.worldkeepers`. Content is written in Python ([CONTENT.md](CONTENT.md)) and arrives as JSON. **The JSON has the same field names as the Python calls,** with all ids complete (`ns:id`) and defaults filled in by the generator.

## Files the generator writes (`src/main/generated/`)

| File | Content |
| --- | --- |
| `wk/index.json` | `["worldkeepers","firstmark",...]` in load order |
| `wk/<ns>.json` | `{ns, world:{name,act,subtitle,gen,sky,zones[],gauge,music,arrival,tint}, blocks[], items[], families[], armours[], accessories[], recipes[], loot{}, mobs[], builds[], sites[], repeats[], npcs[], quests[], collects[], changes[]}` |
| `wk/builds/<ns>/<id>.wkb` | gzip: int32 header length (big endian), header JSON `{size:[x,y,z], base:[x,y,z], front:"south", palette:["minecraft:air",...], marks:[{"k":"npc:buried_sun:oda","p":[x,y,z]}]}`, then x·y·z little-endian uint16 in the order y, z, x. **0 = leave untouched,** value v means palette[v-1] |
| `assets/<ns>/…` | blockstates, models, textures, `lang/en_us.json`, armour layers |
| `data/<ns>/…` | dimension, dimension_type, biomes (one per zone, `ns:zone`), loot tables, tags |

Mob JSON: `{id,name,kind:"mob|miniboss|boss|npc", act, body:[{name,parent,at,rot,role,boxes:[{o:[x,y,z], s:[w,h,d], uv:[u,v], glow}]}], tex:[w,h], hits, hurts, speed, mood, move, size, box:[w,h], traits[], attacks[{kind,...}], phases[], drops[], voice, gesture,...}`. UV is Minecraft box layout. Texture: `ns:textures/entity/<id>.png`, glow layer `<id>_glow.png` if any box glows. Item model per weapon: `ns:<family>_<type>`.

`B` boxes are y-up, front -z, relative to the joint; joints are absolute. The renderer flips them.

## Packages and owners

| Package | Class | Does |
| --- | --- | --- |
| `core` | `Content Facts Keeper Hooks Fx Net Sched Balance` | Shared. **Change signatures only by adding** |
| `block` | `BlockSystem` | Registers blocks, block items, plain items, food, recipes, creative tab, loot |
| `world` | `WorldSystem` | Chunk generator, biomes, sites, builds, changes, portals, ores, spawning |
| `mob` | `MobSystem WkMob WkNpc` | Creatures, bosses, people, projectiles |
| `story` | `StorySystem` | Quests, talk, shops, collectibles, signals |
| `combat` | `CombatSystem` | Weapon sets and their levels, armour, extra weapons, accessories, forge |
| `skills` | `SkillSystem` | Levels, points, classes, 72 techniques, take-home abilities |
| `ui` | `UiSystem` | Map, journal, HUD, title screen, credits (`client.title`), `client.Paper` |
| `economy travel dungeon boss portal gear` | `Marks Waystations Dungeons Bosses Portals ToolSteps` | Money, getting around, dungeons, final bosses, portals, tool upgrades |
| `enchanting storage farming events` | | Enchanting table, chests and backpack, farming, raids, hunts and the fair |
| `worlds` | `BuriedSun` … | One class per world: its rule, its custom attacks and uses |
| `client.*` | same names | Client side of each. `client.WorldkeepersClient` calls every `init()` |

The plan of the game (items, recipes, levels, people, quests) is `design/`. `tools/plan_export.py` makes `wk/plan.json` from it, Java reads it through `core/Design`. Never type a number, price or name again that stands there.

## The shared core

```java
Content.each("mobs", (ns, json) -> ...);  JsonObject Content.get("mobs", "buried_sun:emberling");  JsonObject Content.world("buried_sun");
Content.str(o,"k",def) num(o,"k",def) flag(o,"k",def) list(o,"k")  // never null
Facts.get(server,"buried_sun:resolution")  // "unknown" when missing
Facts.set(server,key,value);  Facts.onChange((server,key,old,now) -> ...);  Facts.client  // synced map on the client
Facts.test(when, player)                   // any `when` object from content, server side
Keeper k = Keeper.of(player);              // persistent CompoundTag per player, k.sync() sends it; Keeper.local on the client
Hooks.signal(player, "buried_sun:vented")  // story listens
Hooks.use("ns:name", (player, level, pos, stack) -> true)   // blocks and items with use=
Hooks.attack("ns:name", (mob, target, json, tick) -> done)  // custom attacks, called every tick from the end of the wind-up
Hooks.effect("ns:name", ...)               // armour and accessory effects, see Hooks
Hooks.rule("ns", new Hooks.Rule(){ tick(player), gauge })   // the world's own rule
Hooks.doer("warp", (player, arg) -> ...)   // one verb of the `do` lists
Hooks.run(player, List<String> actions)
Fx.popup(level,pos,"BONK!",0xFFCC00,1.2f) shake flash tint title sound ring sphere line launch  Fx.gauge(player,value)
Balance.weapon(tier) enemyHealth(act,hits) enemyDamage(act,hurts)
```

- **Quests, facts, portals and residents belong to the save.** Level, points, class, sets, items and flags belong to the player.
- **Never destroy player buildings, never delete items, never hurt pets, residents or NPCs.** Use `Hooks.mayHurt(attacker, target)` before any area damage.
- Everything has to survive logout, chunk unload, death, `/kill`, and the owner leaving.
- Dimensions are `ns:world`. The Overworld is `firstmark`. `Worldkeepers.level(server, ns)`.
- Health above 1,000 is scaled inside `WkMob.hurt`, because the game caps it at 1,024.
- `WorldSystem.onMark(kind, handler)` hands out the marks of buildings: `mob` takes npc, boss, rematch, mob; `story` takes item, point, sign, collect.
- `Sounds.get("sfx.bonk")`: names in `core/Sounds.java`. `StoryClient.state` is the journal on the client.
- Mixins: `mixin/<system>` and `client/mixin/<system>`, listed in `src/main/resources/worldkeepers.<system>[.client].mixins.json`.
- Screens are paper: `client.Paper` draws panels, buttons and text. Everything readable at GUI scale 2 and 3, 427×240.

## The land (`world`, `client.world`)

- **The land is a pure function of seed and place** (`Terrain`), so chunks can come in any order and a building of 400 x 250 x 400 arrives chunk by chunk, 12 ms for the worst one. Keep it so: no random that depends on what was built before.
- `Layout` places the sites, `Plan` holds them for one world, `Roads` joins them, `Decor` scatters, `Changes` puts and swaps after decisions. Bearing 0 is north, in every save. Texts may name directions.
- A site melts into the land over its `pad`. Nothing wild (spire, arch, canyon, floating rock) grows on a pad or a road. A site with `at` stands at a fixed place from the arrival building, `rise` is its height above it.
- `gen` of a world: `drama` 0 to 3 for everything wild together, or `spires`, `arches`, `canyons`, `floats` one by one. A zone may set its own `drama` and `road`.
- **Far land.** The server sends the height and zone of every eighth column out to 1200 blocks (`WorldSystem.Far`) and the place of every building of 18 blocks or more (`WorldSystem.Skyline`). `client.world.Skyline` draws both with the sky, in standard shaders, because Iris skips our own. A cell close by is left out as soon as its real chunk is there. After a `put` or `swap` the far building is right too. `Skyline.on` is the switch, on the settings page.
- **Haze.** `fog_far` is how far one sees: 300 is thick, 1000 a clear day. `Sky.haze(distance)` is the one formula. Fog, far land and far buildings all use it, or a seam shows.
- A world with `sun=False` or a night `time` is a dusk world: lamps golden, shade blue, a lamp every 26 blocks of road (`LightTextureMixin`, `Roads`).
- `Ceiling`: who has gravity below zero walks on ceilings. `Ceiling.upright` keeps their picture upright.
- `SunGlow` draws the light around the caged star of the Buried Sun, seen from any distance.

`./check test World` lays out every world with 40 seeds, builds one chunk of every kind with its time, and the giant.

## Checking

| Command | |
| --- | --- |
| `./check` | Generates, compiles, checks JSON. About 15 s |
| `./check test [Name...]` | Boots a headless game and runs `src/gametest/java/dev/worldkeepers/test/<Name>Tests.java` |
| `./check shots <scene,...>` | Hidden, muted client. Scenes are registered with `client.Scenes.add("name", mc -> ..., ticks)`. Pictures in `build/shots` |
| `tools/api net.minecraft.world.entity.Mob [filter]` | Real method signatures of a class |

Never kill processes by name. Never run more than one test game yourself. Comments: only a non-obvious why.
