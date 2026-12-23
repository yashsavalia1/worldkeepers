# Lessons from an earlier mod

Before Worldkeepers we built another Fabric 1.21.1 mod: 26 modules, about 82,000 lines of Java, 695 textures, 4 bosses, a campaign and one custom dimension. This note records what to carry over, what to change and what to leave behind.

**Short version:** the craft was good and the world was not. Each module was fun alone, but nothing pointed the same way. Worldkeepers should keep the craft and put one story and one set of rules above everything.

## Why it felt random

1. **Modules were designed alone.** Each builder got a theme and "make it funny". No shared history, places or people.
2. **The campaign came last.** It was added on top of finished content, so it could only point at things that already existed.
3. **Everything was equally loud.** Popups, shakes and confetti on every action. When everything shouts, nothing matters.
4. **No geography.** Structures were scattered at random, so no place had a meaning or a neighbour.
5. **No economy of power.** Weapons were strong or silly, not steps on a path. Boss drops had no use until the last hour, when 11 recipes were changed to need them.

Worldkeepers fixes these in this order: story and rules first, then the core mod, then one complete world, then the others.

## What to reuse

"Port" means copy it and adapt it. "Pattern" means keep the idea and write it again.

| Piece | Where it is in the old code | Verdict | What changes |
| --- | --- | --- | --- |
| Comic popups in the world | `core/Fx`, `client/core/ClientFx` | Port | Own style per weapon family. Only for moments the player earned: perfect parry, family burst, weak point |
| Screen shake, flash, titles, rings, launches | `core/Fx` | Port | Strength levels, so bosses feel bigger than mobs. Respect the accessibility setting |
| Boss base: phases, telegraph, active, cooldown, boss bar, music | the boss class (217 lines) | Port | Add arenas, rematches, party scaling, a story line per phase |
| Registration, networking, scheduling helpers | `core/Reg`, `Net`, `Sched` | Port | One id space per world |
| Demo scenes and automatic screenshots | `core/Showcase`, `tools/shots` | Port | Also use it for landmarks and cutscenes |
| Skill tree screen | `client/perks/SkillTreeScreen` (601 lines) | Port the screen | The tree was a Java enum. It must come from data files |
| Ability bar | `client/perks/AbilityHud` | Port | Six classes, mana or stamina |
| Quest book, encyclopedia, boss pages | `client/journey/BookScreen`, `Pedia`, `Mugshot` | Port the drawing code | Becomes the quest log. Quests must come from data files |
| Quest progress and goals | `journey/Journey`, `Goal`, `JourneyData` | Pattern | Goals were hard-coded in Java. Needs branches, choices, and party and world state |
| Credit for everyone who fought a boss | `journey/BossKills` | Port | Solves "a friend got the last hit" |
| Credits with the player's own numbers | `client/journey/CreditsScreen` | Port | One version per ending |
| Speech bubbles and gestures on NPCs | `client/weirdos/WeirdoRenderer`, `weirdos/Voice` | Port | For city chatter. Quest talks need a real dialogue screen |
| Code-built structures and a landmark list | `structures/Builder`, `Landmarks` | Pattern | Landmarks need guaranteed placement. Big buildings need templates |
| Portal, sky, gravity and biomes of one dimension | `candy/*`, `client/candy/CandySky` | Pattern | A working example of a full dimension on 1.21.1 |
| Saving the terrain before an arena changes it | `arena/ArenaJournal` | Port | Good base for resettable boss arenas, but see the arena bug below |
| Texture generator, 32-pixel art helpers | `tools/art/lib.py` | Port | One palette per world |
| Synthesised sound and music | `tools/audio.py`, 126 sounds | Pattern | Nobody has listened to them critically. Good for placeholders |
| Fast compile and headless tests | `check` | Port | See the queue problem below |

**Leave behind:** the chaos events, lucky blocks, casino, dares, melee jokes and disasters. They are what made it random. A few single mechanics could return in a serious form: gravity items for Lunaris, the grappling and vehicle physics for travel gear, the horde arena for The Seventh Expedition.

## What made the mobs good

- **Silhouette first.** Each creature reads as itself from 20 blocks away in plain grey. Texture comes second.
- **One idea per creature.** One thing it does that nothing else does, and the body shows it.
- **Movement tells the story.** Windup, action, recovery. Players learn the windup.
- **Reactions.** They notice the player, each other and the weather. A creature that only attacks feels dead.
- **Built in code with Java models and Python-made textures**, so programs could make and check them without a 3D program. For large, detailed bosses this reaches its limit, and an animation library is worth it.

## Technical lessons

### Tests were not enough on their own

- Headless game tests checked rules well. They never saw the screen.
- The slot machine passed every test and crashed the real game the moment a player looked at it. The hidden-client screenshot run found it.
- Rule: every visible thing gets a demo scene, and every demo scene is rendered before a merge.
- 4 of about 330 tests failed only when all modules ran together. Test the whole pack often, not only at the end.

### Bugs that came back again and again

Reviewers read 15 modules and reported 336 problems, among them 30 cases of lost items or damaged worlds and 46 exploits. Not all were double-checked, but the same few causes repeat. Turn them into rules:

| Cause | Rule for Worldkeepers |
| --- | --- |
| Something held or stored in a mob vanished when the chunk unloaded or the game closed | Items never live only in memory. Save them on the entity, and test unload and restart |
| A crash left temporary blocks or an arena in the world for good | Write down the original state in the save before changing anything, and undo it on the next start |
| Teleports put players in lava, walls or the sky | One shared "safe teleport" helper. Nobody writes their own |
| Area effects killed pets, villagers and farm animals | One shared "who may I hurt" helper, with owner, party and NPC checks |
| Effects stayed after logout, death or a dimension change | One shared temporary-effect system that always cleans up |
| Work ran on the network thread | Core helpers move work to the server thread |
| Fun on paper, tiring in play: 116 findings | Play every world early, by hand |

### Data before code

Quests, skill trees and recipes were partly Java. Changing one word meant a rebuild. In Worldkeepers, anything a writer or balancer wants to change is a data file, and the code only supplies the kinds of things that can happen.

### Building side by side

- **One owner per folder worked.** 26 modules merged with almost no conflicts, because shared files were split into fragments and joined at build time.
- **A shared core first.** All modules built on the same core classes and could not import each other.
- **What failed:** no shared story bible, the campaign too late, and no playtest.
- **Machine limits:** a Mac with 16 GB runs about four headless games at once. A warm compile server cut compiling from 28 to 4 seconds. The queue for test slots must be fair: two builders waited 15 and 25 minutes because it was random.
- **Reviews paid off** but cost as much as building. Review core and the first world fully, and later worlds with a checklist made from the table above.

## Known holes in the old code

Do not port these without fixing them first.

- The arena can stay in the world after a crash, although the journal was meant to prevent it.
- Skill point items can wipe progress to the next level.
- Some tests fail in the full build: hot potato event, manager boss, capybara.
- Never tested: dedicated server, several players, other mods next to it.
