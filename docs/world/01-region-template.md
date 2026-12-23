# Region template

Every world is one region: its own place, people, rules, creatures, weapons, bosses and story, complete in itself and tied to the rest through the [world bible](00-world-bible.md). Fill in every section in this order. Numbers are a budget, not a wish list.

## Budget per world

| Item | Amount |
| --- | --- |
| Biomes or zones | 3 to 5, each with one sentence that makes it different |
| Named landmarks within 1,000 blocks of arrival, exactly once | 4 to 6, with rough direction and distance, spread around the circle |
| Repeatable structures anywhere | 4 to 6 |
| Named people | 6 to 8. One gives the first lead. One can move into the player's workshop |
| Local factions | 2 or 3 |
| Creatures: hostile | 6 to 8, plus one local Draft |
| Creatures: peaceful or neutral | 3 to 5 |
| Minibosses | 4 to 6 |
| Major bosses | See the table below |
| Building blocks | 1 palette of about 8 blocks, plus 2 or 3 blocks that do something |
| Materials | 1 metal or fabric, 1 boss material, 1 puzzle material, 2 or 3 plants or foods |
| Weapon family | 6 weapons, one per class |
| Armour | 1 set in three weights: heavy, medium, light |
| Accessories | 3 |
| Collectible set | 1 set of 20 to 30, with a use |
| Travel or hazard gear | 2 or 3 |
| Ability the player takes home | 1 |
| Main quest | 6 to 9 steps, ending in the Keep, Free or Share choice |
| Side quests | 6 to 8 |
| Connections to other worlds | 2 or 3, always optional |

### Bosses and skill points

| World | Major bosses | Of these, first win gives a skill point |
| --- | ---: | ---: |
| Overworld | 1 | 0 |
| Museum of Tomorrow | 2 | 1 |
| Worldsmith's Apprentice | 1 | 1 |
| Buried Sun | 3 | 2 |
| Last Migration | 2 | 2 |
| Sleeping Kingdom | 3 | 2 |
| Bone Orchard | 3 | 2 |
| Borrowed Moon | 3 | 2 |
| Seventh Expedition | 4 | 2 |
| False Heaven | 3 | 2 |
| Empty Throne | 4 (three pairs of rulers, then the First Draft) | 4 |
| **Total** | **29** | **20** |

Hidden collectibles give 15 points: 1 per finished world set (10), and 1 for each of the first five [links between worlds](02-how-it-all-connects.md#optional-links) a character completes, whichever they are. Story gives 10: one per resolved world. That matches the README's budget of 100.

**Agreed exceptions.** The Overworld's set gives no point, so eleven regions have ten points. The Buried Sun has a seventh weapon, the greatsword from the README. The Seventh Expedition has six peoples and more named people. The workshop has five landmarks and seven isles. The museum is resolved between Act II and Act III.

### The throne pairs

| Court | Duties | Worlds behind it |
| --- | --- | --- |
| Court of Sky | Warmth and Weight | Buried Sun, Borrowed Moon |
| Court of Night | Rest and Memory | Sleeping Kingdom, Bone Orchard |
| Court of Roads | Passage and Daring | Last Migration, Seventh Expedition |

## Sections of a world file

1. **At a glance.** Table: act, duty, how they keep things going, who pays, tone in three words, palette with hex colours, instruments, weapon family, gear tier, the sight the player will remember.
2. **History.** Before the Severance, after it, the expedition shock that hit it, today. What the locals believe, and where they are wrong.
3. **The place.** Arrival, zones, vertical layout, sky and light, weather, day and night. Then the landmark table with direction and distance. Then repeatable structures. Then notes for terrain generation: what the ground is made of, height range, what must be hand-built.
4. **The rule of this world.** One mechanic that changes how the player moves, fights and explores. The gauge or tool, how it is taught in the first ten minutes, how it gets deeper, how the final boss uses it. It must work alone and with friends.
5. **People.** Each: name, what they do, what they want, a habit, one sample line. Then the factions and what they disagree about. Who can move to the workshop, and what they offer there.
6. **Creatures.** Table: name, silhouette, the one thing it does, how the player beats it, drops. Hostile, peaceful, minibosses, local Draft.
7. **Bosses.** For each: who it is and why it fights, arena, phases with two or three attacks each and how each is announced, what the world's rule adds, a spoken line at the start and the end, drops, how a rematch differs.
8. **Main quest.** Numbered steps with place, action, and what is learned. Then the choice: Keep, Free, Share. For each: what happens, who is hurt, what the player sees on return, what the museum exhibit shows, what changes in the Overworld.
9. **Side quests.** One or two sentences each, with at least one per category: world, class, discovery, mastery.
10. **Materials, blocks and gear.** Blocks, materials, the six weapons with how each uses the family mechanic, armour, accessories, travel gear, food. No damage numbers beyond the README's.
11. **Collectibles and the ability that goes home.**
12. **Threads.** How this world touches the others: what Auditor Crane does here, how locals remember the Worldsmith, what Jot gains or reacts to, where the hum is hidden, which clues point ahead, the Account or Testimony, the optional connections, the ruler of the throne who holds this duty.
13. **Build notes.** What must ship first and what can wait. The three hardest things to build and a simpler fallback for each. What core systems it needs.

## Rules

- **Fixed names from the README stay:** families, materials, bosses, sample items.
- **Every fight, quest and block should be about the world's question.** If it would fit in any other world, cut it or change it.
- **One idea per creature.** Shape first, readable from 20 blocks away.
- **Items never disappear, buildings of players are never destroyed, pets and residents are never hurt by area effects.**
- **Playable alone and in a group.** State who shares a choice: by default the whole world shares it, and the group votes.
- **Do not reveal more than the bible's reveal table allows for the act.**
- If something needed from another world is missing in the bible, write "NEEDS:" and one sentence. Do not invent facts about another world.
