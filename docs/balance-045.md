# Old gear in a new world, 0.4.5

Point 3 of `fix-list-0.4.5.md`: weapons and armor are only half as strong outside their own world. This page has the rule, where it stands in the code, and what it does in all eleven worlds.

## The rule

| Where | Strength |
| --- | --- |
| In its own world | base x 1.3, as before |
| In every later world, and in the others of its group (4 to 6, 7 to 9) | half of that, base x 0.65 (before: base) |
| In an earlier world | base, as before |
| Night Shift, Nether, End | base, as before |

- **In the code:** `combat/Sets.look` writes on every weapon and piece of armor whether it is at home or old in this world. `Sets.strength` and `Sets.share` turn that into numbers, `CombatSystem.damage` and `Armour.worth` read them, and everything else reads those two. The base numbers and the 1.3 stay in the plan (`design/check.py`).
- **Special weapons** have no bonus at home, so they do half of their one number. The world whose strength they have counts. One won in the gacha of another world of the same group is at full strength in both. One made stronger before 0.4.5 does not know in which world of the group, so it is at full strength in all of them.
- **What one begins with** (Keeper weapons and armor) counts for the Overworld. Otherwise it would beat a new Steel Set in the Museum.
- **Night Shift, Nether, End** have no set of their own, so there is nothing to craft in place of the old gear. The Night Shift gets harder by the round (`NightShift.weight`), not by the world, and was made with today's numbers. Nothing changes there.
- **Minecraft's own armor and weapons** belong to no world and stay as they are. Diamond armor is worth 16.2 against our mobs, netherite 18.6: in the Museum that is more than an old level 5 Steel Armor (10.4) and less than a new Clock Armor (19.5).
- **Armor powers** (what the levels can do) stay, also the damage some of them do.

## The numbers

Old: level 5 of the group before. New: level 1 of this world. One good hit, and all four pieces of armor.

| Worlds | Old weapon before | Old weapon now | New weapon | Old armor before | Old armor now | New armor |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 2 | 9.6 | **6.2** | 11.7 | 16.0 | **10.4** | 19.5 |
| 3 | 14.4 | **9.4** | 18.2 | 24.0 | **15.6** | 29.9 |
| 4, 5, 6 | 22.4 | **14.6** | 27.3 | 36.8 | **23.9** | 45.5 |
| 7, 8, 9 | 33.6 | **21.8** | 41.6 | 56.0 | **36.4** | 68.9 |
| 10 | 51.2 | **33.3** | 63.7 | 84.8 | **55.1** | 106.6 |
| 11 | 78.4 | **51.0** | 96.2 | 131.2 | **85.3** | 161.2 |

Between two worlds of one group it is easier than that: the level 5 weapon of the other world does 21.8 where the new one does 27.3 (worlds 4 to 6), and 33.3 where the new one does 41.6 (worlds 7 to 9).

## The first mobs

The mobs one meets on the way to the new weapon and armor, on Fair, not glowing. "Hits" are swings of a sword, every third one heavy. "Killed by hit" is which hit kills, with full health at the level one should have by then, by the strongest attack of the mob.

| World | Mob | Health | Hits before | Hits now | Hits new | Killed by hit before | Killed by hit now | Killed by hit new |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1. The Overworld | nothing is old here | | | | | | | |
| 2. The Clock Museum | Label Moth | 18 | 2 | **3** | 2 | 16 | **11** | 20 |
|  | Walking Crate | 45 | 5 | **7** | 4 | 10 | **6** | 11 |
|  | Rope Snake | 27 | 3 | **5** | 3 | 10 | **6** | 11 |
|  | Red Bird | 36 | 4 | **6** | 3 | 7 | **5** | 9 |
| 3. The Workshop | Gluepot | 70 | 5 | **7** | 4 | 13 | **8** | 15 |
|  | Kiln Mite | 70 | 5 | **7** | 4 | 10 | **7** | 12 |
|  | Snapline | 42 | 3 | **5** | 3 | 17 | **11** | 21 |
|  | Front Half | 42 | 3 | **5** | 3 | 10 | **7** | 12 |
| 4. The Buried Sun | Cinderling | 63 | 3 | **5** | 3 | 31 | **20** | 38 |
|  | Stoker | 126 | 6 | **9** | 5 | 9 | **6** | 11 |
|  | Gimbal | 105 | 5 | **7** | 4 | 11 | **7** | 13 |
|  | Snuffer | 63 | 3 | **5** | 3 | 14 | **9** | 17 |
| 5. The Walking Town | Burr | 63 | 3 | **5** | 3 | 23 | **15** | 29 |
|  | Empty Boots | 84 | 4 | **6** | 3 | 11 | **7** | 13 |
|  | Strap Cutter | 84 | 4 | **6** | 3 | 11 | **7** | 13 |
|  | Trunk Crab | 84 | 4 | **6** | 3 | 11 | **7** | 13 |
| 6. The Dream Kingdom | Drape | 84 | 4 | **6** | 3 | 11 | **7** | 13 |
|  | Linen Moth | 63 | 3 | **5** | 3 | 19 | **12** | 23 |
|  | Crumb | 21 | 1 | **2** | 1 | 19 | **12** | 23 |
|  | Dust Bunny | 63 | 3 | **5** | 3 | 23 | **15** | 29 |
| 7. The Giant's Bones | Pickbone | 96 | 3 | **5** | 3 | 23 | **15** | 28 |
|  | Bindweed | 160 | 5 | **7** | 4 | 16 | **11** | 20 |
|  | Skull Bees | 96 | 3 | **5** | 3 | 23 | **15** | 28 |
|  | Root Boar | 192 | 6 | **9** | 5 | 7 | **5** | 9 |
| 8. The Moon | Drifter | 128 | 4 | **6** | 3 | 23 | **15** | 28 |
|  | Tare | 96 | 3 | **5** | 3 | 23 | **15** | 28 |
|  | Slosh | 160 | 5 | **7** | 4 | 13 | **9** | 16 |
|  | Lamplighter | 160 | 5 | **7** | 4 | 13 | **9** | 16 |
|  | Squatter | 224 | 7 | **10** | 6 | 8 | **5** | 10 |
| 9. The Battlefield | Redcoat | 160 | 5 | **7** | 4 | 12 | **8** | 15 |
|  | Rolling Hedge | 160 | 5 | **7** | 4 | 12 | **8** | 15 |
|  | Deserter | 160 | 5 | **7** | 4 | 14 | **10** | 18 |
|  | Rivetjack | 160 | 5 | **7** | 4 | 14 | **10** | 18 |
|  | Black Hat Guard | 128 | 4 | **6** | 3 | 28 | **18** | 34 |
|  | Hammer Guard | 160 | 5 | **7** | 4 | 17 | **12** | 21 |
|  | Angry Scarecrow | 160 | 5 | **7** | 4 | 11 | **7** | 13 |
| 10. The Sky City | Gold Mender | 196 | 4 | **6** | 3 | 14 | **10** | 18 |
|  | Gilder | 245 | 5 | **7** | 4 | 14 | **10** | 18 |
|  | Chipped Cherub | 196 | 4 | **6** | 3 | 14 | **10** | 18 |
|  | Faller | 294 | 6 | **9** | 5 | 8 | **5** | 10 |
|  | Topiary Lion | 294 | 6 | **9** | 5 | 9 | **6** | 11 |
| 11. The Royal Palace | Running Servant | 222 | 3 | **5** | 3 | 27 | **18** | 33 |
|  | Walking Door | 370 | 5 | **7** | 4 | 12 | **8** | 15 |
|  | Puppet | 296 | 4 | **6** | 3 | 27 | **18** | 33 |
|  | Empty Cloak | 296 | 4 | **6** | 3 | 16 | **10** | 19 |
|  | Walking Chandelier | 370 | 5 | **7** | 4 | 14 | **9** | 17 |

Other weapons: daggers need about twice as many hits and are twice as fast, a hammer about half as many. The time is about the same.

**No mob on the way needs more than 12 hits or kills in under 4.**

Four that one can meet but does not have to fight are at the limit or past it:

| World | Mob | Where | Hits now | Killed by hit now | Smallest change, if one is wanted |
| --- | --- | --- | ---: | ---: | --- |
| 4 | Slagback (only fights back) | Slag Fields | 12 | 7 | none |
| 6 | Folding Bed | Clock Hills, Pale Wood | 12 | 3 | `hurts='normal'` in place of `'heavy'`: 5 |
| 6 | Mare | only in the dream | 9 | 3 | `power=1.1` in place of `1.4` for its big attack: 4 |
| 7 | Ribwalker | Rib Hills | 14 | 5 | `hits=9` to `7`: 11 |

The Worm (5), Snapjaw (7), Rope Walker (9) and Kneeling Statue (11) kill with the fourth hit, right at the limit. No quest before the new set asks for any of these eight, but one can meet them while mining, the Rope Walker mostly at night. All numbers are from paper, no fight was played.

## The first dungeon

Swings of a sword for the first miniboss. None of them asks for the new weapon, but with the old one it takes 1.9 times as many hits. The quests ask for the new set first, in every world.

| World | Miniboss | Before | Now, old weapon | New weapon |
| --- | --- | ---: | ---: | ---: |
| 2. The Clock Museum | The Walking Clock | 65 | **100** | 54 |
| 3. The Workshop | The Kiln Monster | 66 | **102** | 53 |
| 4. The Buried Sun | The Drill Machine | 198 | **305** | 163 |
| 5. The Walking Town | The Giant Sheepdog | 98 | **150** | 80 |
| 6. The Dream Kingdom | The Giant Pike | 76 | **116** | 62 |
| 7. The Giant's Bones | The Boar Queen | 87 | **132** | 70 |
| 8. The Moon | The Giant Rooster | 136 | **210** | 110 |
| 9. The Battlefield | The Giant Dummy | 150 | **230** | 121 |
| 10. The Sky City | The Party Host | 141 | **217** | 114 |
| 11. The Royal Palace | The Great Puppet | 151 | **232** | 123 |

## Which quest gives the new set, and what one has to fight before it

| World | Quest for the weapon | Quest for the armor | Before it |
| --- | --- | --- | --- |
| 1. The Overworld | 3rd, Your First Upgrade | 5th, Ready for a Fight | practice enemies at the well |
| 2. The Clock Museum | 4th, It Ticks | the same | Label Moths for the map, Rope Snakes, Red Birds for the armor |
| 3. The Workshop | 3rd, Springs in Your Boots | the same | Gluepots and Kiln Mites for the armor. No mob drops anything for the weapon |
| 4. The Buried Sun | 2nd, Hot Metal | the same | no mob drops anything for the weapon. Stokers, Cinderlings and Gimbals in the first tunnels for the armor |
| 5. The Walking Town | 3rd, Dressed for the Road | the same | Burrs, Empty Boots for the nails, Trunk Crabs at the suitcases |
| 6. The Dream Kingdom | 3rd, Soft but Strong | the same | Drapes for the sheets, Crumbs and Dust Bunnies in the mill, Eiders for the feathers |
| 7. The Giant's Bones | 2nd, The Giant's Pockets | the same | Bindweeds for the string, Pickbones in the coat |
| 8. The Moon | 3rd, The Moon Set | the same | Drifters for the silk, Lamplighters on the Lamp Street, Squatters at the ships |
| 9. The Battlefield | 2nd, Broken Weapons | 3rd, Straw Under Your Armor | Rivetjacks for the rivets, Redcoats and Deserters around the wrecks, guards in the camps |
| 10. The Sky City | 2nd, Harder Than Stone | 3rd, Down the Broken Stairs | Gold Menders for the thread, Chipped Cherubs for the feathers |
| 11. The Royal Palace | 2nd, Royal Gold | 3rd, Red Stones, White Hills | Running Servants and Walking Doors at the coaches, Puppets in the theatre, Empty Cloaks for the cloth |

No world asks for a miniboss before both are made. In worlds 4, 6 and 11 some of it lies inside the first dungeons. Their minibosses sleep until somebody walks into their room.
