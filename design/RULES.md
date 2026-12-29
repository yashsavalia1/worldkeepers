# How the new worlds are designed

You design ONE world of a Minecraft modpack (Fabric 1.21.1) as a data file: `worlds/wNN_<id>.py`. Read this page, then `worlds/w01_firstmark.py` (the finished example, copy its style and its level of detail), `plan.py` (the words you may use), `mods/have_<id>.json` (what your world has today) and grep in `mods/{minecraft,create,farmersdelight,tide}.json` for item ids. Then write your file and run `python3 check.py <id>` until it says OK.

The owner wants: a layered Twilight Forest. You arrive, gather, craft the weapon and armor of this world, level them up with what you gather and find in dungeons, max them out, call and beat the final boss, and craft everything for the portal to the next world. Worlds 1, 2, 3, then 4, 5, 6 in any order, then 7, 8, 9 in any order, then 10 and 11. Many materials and craft chains, worked out to the single recipe.

## Rule 1: somebody who was not paying attention understands it

The owner said about today's pack: "completely nonsensical", "I do not understand this modpack". So:

- **Plain names.** A name says what the thing is: "The Bandit Fort", "Steel Edge", "Cellar Key". Today's odd names (Nearly, Quarter To, Any Other Business) are replaced. Put the old name into `was=` so the builders find it. No jokes, riddles, sayings, lore or poetry.
- **Short, like Minecraft.** `docs/text-style.md` is binding for every text: what a person says has at most 18 words (24 in need), a task 12.
- **Plain sentences.** Every text says who drops it, where it is or what it does, in at most 24 words, better 12. Start with the verb where you can. Words a ten-year-old knows.
- **Nobody has to be asked.** No step is "talk to somebody". One guide per world, who only says the next goal.
- **No popups.** The world shows it: big buildings one sees from afar, locked doors with a picture of their key, an altar with a see-through picture of the item it wants, a glow on what can be used. Write two to four of these as `tip()`.
- One thing at a time. The goals are 6 to 10 short lines (at most 14 words) in the order a player does them.

## Rule 2: the shape of a world

1. **Arrive.** Craft the map of the world (first quest). First ore, plants, fish, animals.
2. **The new set, level 1**, and tools step 1, from things one gathers. The new pickaxe can mine the second ore.
3. **Dungeon 1**, open from the start. Chests and a miniboss. Its chests are needed for level 2.
4. **Levels 2 to 4**, before, between and after the other dungeons, as it fits your world.
5. **Dungeon 2** (and 3 if you want), closed by a key or a danger. What opens it is CRAFTED from dungeon 1, the second ore and more.
6. **Level 5** with a miniboss drop. Weapon, armor and tools are now maxed out, **before** the final boss. The quest right before the summon says so.
7. **The summon item**, a tree of three or more parts. Each part is made from things of different kinds of work: mine, farm, fish, hunt, dungeon chest, miniboss, machine. The two halves of a part never come from the same work.
8. **The boss**, at an altar in the biggest building or place of the world. It can be summoned again. Its parts are for the portal.
9. **The way on**: worlds 1, 2, 3 and 10 end with a portal, worlds 4 to 9 with a piece of a shared one, see rule 5.

Numbers: 12 to 18 raw things, 30 to 45 made things, 38 to 60 recipes. **No grinding:** depth comes from different things, never from "bring 64". Up to 9 of one thing in a recipe, better 1 to 4. The whole summon takes about 20 raw things in the first worlds, 30 to 50 later, never more than 70. A miniboss drops at least twice of what one player needs in all (say the number), keys and plans excepted, plus a big pile of what lies in the chests of its dungeon. A boss drops 4 cores (up to 3 for the portal, 1 to keep for the throne in world 11) and enough other parts for one portal frame.

**Dungeons spawn like in the Twilight Forest.** They are not placed by hand: the land is cut into cells of 224 blocks, and every two by two cells hold each kind of dungeon and one place to search, so the next one of a kind is usually about 190 blocks away and never more than about 460. Every dungeon is put together from rooms and looks different each time. So describe a KIND of dungeon: what its rooms are like, what one finds, where the miniboss waits. A crafted key opens every dungeon of its kind. By hand and only once stand the town and the building of the final boss.

Use what exists before you invent: the ores, plants, creatures, bosses, sites, foods and fish of `have_<id>.json`. New things get `new=True`. Creature ids in `foes` are ids of that file. If a today's food, weapon or accessory is good, keep it and give it a real recipe. What you do not mention is cut.

## Rule 3: gear

**Every world has its own weapon and armor set.** You make it new, you do not carry a weapon through the whole pack. `gearset(name, weapon=, armor=, home=, was=)` says what it can do, and five items with recipes are the set: `set_weapon`, `set_helmet`, `set_chest`, `set_legs`, `set_boots` (type gear). `set_weapon` stands for the six weapon kinds: write the pattern of the sword and the note "This is the sword. Every other weapon of the set has its own recipe." The other weapons get their recipes in `weapons.py`, from three materials of your world

**Five levels, the rule of the owner, checked by check.py:**

| Level | takes |
| --- | --- |
| 1, the set itself | things one gathers in this world (ore, plant, crop, fish, animal), metal of older worlds may be added. From world 2 on weapon or armor or both also take something **scavenged**, see below |
| 2, 3, 4 | more of what the level before took, plus something one gathers, plus something from the chests of a dungeon |
| 5 | more of what level 4 took, plus a miniboss drop. Nothing from the final boss, ever |

- Each level takes more things in all than the one before. `upgrade('weapon', 2..5, 'weapon_up_2'..., 'what is new')` and the same for armor.
- **Weapon and armor go different ways**, and the ways fit your world: one by mining and machines, the other by hunting, fishing or farming. Not the same as in world 1: think about what one does in YOUR world. Different dungeons and different minibosses for weapon and armor are good.
- A new set at level 1 is a little better or a little worse than the old one maxed out, at level 5 much stronger. The numbers stand in check.py, you do not write them.
- Worlds 4, 5, 6 have weapons, armor and tools of the same strength, worlds 7, 8, 9 too, but stronger than the first three. So their **powers** have to differ, and `explore` says in one sentence how armor and tools help to get around in your world (climb, see hidden things, cross a danger). At least three powers of armor and tools are for that, not for fighting. A power that saves you from a hit works at most once a minute. `home` says what the set is made for: `home` says in one plain sentence against which creatures and dangers of your world the set is made ("Cold and heat do not hurt you in the Rime and at the furnaces"). Each `gives` is one short sentence with something new one feels, not just "+10%".
- Take today's effects in `have_<id>.json` under `weapons` and say them plainly. `style()` is gone, its good ideas move into the set and its levels.
- **Scavenging.** The owner: "the material scavenging should also be a point of interest, where sometimes we scavenge for the materials in dungeons and things like that to craft an armor set or weapon". So every world but the first has a place worth searching: wrecks, ruins, heaps, crates, old houses, or the first rooms of a dungeon that is open from the start. `raw(id, name, 'scavenge', how, where=<place id>)`. `how` says what one searches and how much each holds ("In every old clock in the crates. Each one has 1."), so nobody needs luck. The place needs a reason to look around: things to climb, small enemies, a hidden corner. What one finds is good for the set right away or is taken apart, cleaned or mended first.
- **Tools** stay three steps: `upgrade('tools', 1..3, 'tools_kit_1'..., ...)`, step 3 without boss parts too.
- **Tools open materials.** Step 1 of this world lets you mine its second ore (`need='tools1'`).
- **One gadget** per world that changes how you move or fight, needed to get into a dungeon or to survive (see table). Type gear.
- **A fishing rod** where the table says so, with a recipe that needs something of your world.
- **One meal** from Farmer's Delight cooking (`make('cook', ...)`) that helps against the danger of the world or in the boss fight.

## Rule 4: machines (Create)

Each world teaches new ways to make things. You may use the ways of all EARLIER worlds and your own. You have to teach yours: `machine('press', 'create:mechanical_press', 'What it does.')` and give that block a recipe that needs something of your world, so nobody has it earlier. Use every way you teach at least three times.

Ways: free from the start `craft` (3x3), `loose` (shapeless), `smelt`, `blast`, `smoke`. World 1 `mill`, `cut`, `cook`. World 2 `press`, `wash`. World 3 `mix`, `compact`, `heat` (mixing over a Blaze Burner), `saw`, `bigcraft` (`big()`, up to 5 by 5, later 9 by 9). World 4 `fill`, `drain`. World 5 `deploy`. World 6 `haunt`, `polish`. World 7 `crush`. World 8 `superheat`. World 9 `assembly`.

Parts of Create you may simply use, by layer, stand in `check.py` under `STD`. Farmer's Delight and Tide things are free to use (not the rods). Vanilla things of the Nether and the End are not used, nobody has to go there. Quartz comes from milling Signal Crystal.

## Rule 5: what comes out of a world

`EXPORT` in `check.py`: metal, second ore's product, core. Exactly these ids and names, later worlds count on them. From all EARLIER worlds you may use exactly these exports, and should, two to five times: old materials stay useful.

**The way on.** World 1, 2 and 10: one portal, one key, `portal(name, to, rows, light, how, ...)`. World 3: one frame with three keys, to worlds 4, 5 and 6. Worlds 4 to 9 have no portal of their own: they make four `gate_stone` and one `gate_seal` (with the core in it) for the shared portal in `worlds/x_gates.py`. Worlds of the same group (4 to 6, 7 to 9) must not use materials or machines of each other, check.py looks for that.

## Rule 6: people and quests

The owner missed them: "we still want npcs to some extent and the beginning of the game with the first guy and the weapon class and the forge was pretty good". So every goal is a quest, somebody in the world wants it, says why in plain words and pays for it. Look at `worlds/w01_firstmark.py`, the part with person() and quest(): that is the tone and the length.

- 3 to 6 people with plain first names and a job ("Marta, the smith"), each in a place one finds at once. Use today's people of your world if their names are plain. The `guide` of your world() is one of them.
- 8 to 12 main quests, in the order of the world. They replace your goal() lines: delete those. Together they lead through everything: map, first machine, the set and all its levels (weapon1 to weapon5, armor1 to armor5), tools1 to tools3, every dungeon, the summon item, the boss, the portal. Do not make one quest per level: two or three levels fit into one quest. Weapon, armor and tools are maxed out in a quest before the boss.
- One class quest (`kind='class'`, `points=1`): a small task that trains the skills of any class ("Beat ten enemies with your second skill without being hit"). It pays 1 skill point.
- 2 to 4 side quests (`kind='side'`): farming, fishing, cooking, hunting, exploring a small place. Each gives something one can really use, never only money.
- Each dungeon quest and the boss quest has `points=1` and says so in `gives`.
- `says`: one to three short sentences, at most 32 words, warm, a little funny if it stays clear. The person says what is wrong or what they want, never riddles, never lore. Different people sound different.
- `tasks`: ('what to do', 'done tokens'), at most 16 words each. Never "talk to somebody" as a task. The very first quest of a world may be "look at this place" with something given.
- `xp`: `XP` in check.py says what the world gives in all. Main and side quests together pay 75 to 95% of it, more for the later and harder ones.
- No quest for the sake of a quest. If it does not lead to gear, food, a dungeon or the boss, leave it out.

## The worlds

| N | id | Plain name | Boss, was | Dungeons to use (miniboss, was) | Second ore | Gadget | Rod |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 2 | museum | The Clock Museum | The Museum Guard, The Attendant in The Closed Wing | Drowned Lighthouse (The Light Man), The Stores (Quarter To), The Shuttered Gallery (Exhibit 88) | Sea Amber, in The Dry Sea | Stop Watch: enemies freeze for 3 seconds | golden_fishing_rod |
| 3 | workshop | The Workshop | The Iron Giant, NEARLY in his yard | The Overdone Kiln (OVERDONE), The Model Shelf (DO NOT WIND), Wet Paint | Graphite | Grappling Hook (exists as worldkeepers:hook_line, make a new id `grappling_hook`) | |
| 4 | buried_sun | The Buried Sun | The Sunkeeper, in the Temple | The Royal Mines (Old Grist, or The Molten Behemoth), The Forbidden Archives (The Index), The King's Stair (The King Upstairs) | Frost Quartz, in The Rime (cold) | something against cold and heat | blazing_fishing_rod, fishes in molten slag |
| 5 | last_migration | The Walking Town | The Giant Walker, The Follower | Wheel Quarry (Cartbreaker), The Sheepfold (The Drover), Heel Lake (Number Six) or Lost Property (Left Luggage) | Wheel Iron, near Wheel Quarry | a whistle that calls a beast to ride | |
| 6 | sleeping_kingdom | The Dream Kingdom | The Sleepless King, King Osbert | The Weir Mill (The Commodore's Pike), The Old Belfry (The Knocker-Up), The Shut Gate (The Long Queue) | Dream Silver | Dream Lantern (exists): click to step into the dream and back | crystal_fishing_rod |
| 7 | bone_orchard | The Giant's Bones | choose a plain name, The Anniversary | The Heap Pit (The Sexton), The Split (The Toothache), The Furrow (Bellwether) or The Planted Field (Old Sow) | Bone Amber | something that grows a bone bridge or wall | |
| 8 | borrowed_moon | The Moon | choose a plain name, The Registrar | The Farm (Reverend, a rooster), The Understaple (The Seamwright), The Upright Harbour (Old Fathom) | Moonstone | Moon Springs, worn under the boots: high jumps, soft landings | diamond_fishing_rod |
| 9 | seventh_expedition | The Battlefield | The War Machine, The Regulator | Fort Reply (The Dummy), The Halves (The Argument), Homefire (Captain Ilse Hask) | Battle Sulfur | something from war: a shield, banner or drum that protects a group | |
| 10 | false_heaven | The Sky City | choose a plain name, Prudence Arkwright / The Iron Frame | The Stopped Banquet (The Host), The House of Audit (Strake), The bell tower (Thankful Rudd) | Sky Gold | Sky Wings: a better glider that also climbs | midas_fishing_rod |
| 11 | empty_throne | The Royal Palace | choose a plain name, The First Draft, on the throne | The Court of Sky, of Roads, of Night: two rulers each | Crown Ruby | something that calls a beaten miniboss to help you | netherite_fishing_rod |

World 11 has no portal. Its boss is the end of the pack: its last goal is something great to craft that shows you have finished everything, from things of all layers.

What was complicated about today's worlds and has to go: standing on two mats with a copy of oneself, votes, riddles, papers to read, counting games. A danger or special rule of a world is fine if one sentence explains it.

## Work rules

- Write only your own file in `worlds/`. Do not touch other files, do not build or start the game, no servers.
- `python3 check.py <id>` has to say OK. Read its hints too. `python3 check.py cost <id>:<item>` shows what an item takes in raw things: look at your summon, your levels and your portal key.
- All texts of your world have to fit the new shape: no kit names that mean nothing, nothing about leveling up after the boss.
- Check yourself as the player who has never seen the pack: is it clear for every single thing where it comes from and what it is for? Is there a reason to go to every place?
- Report in at most 15 lines: the world in three plain sentences, what is new that has to be built (ores, bosses' new names, machines' recipes), anything you were unsure about.
