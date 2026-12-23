# The plan

**Done on 2026-12-22**, all worlds at once instead of in steps. See [status.md](status.md). This file stays as the reasoning behind it.

From this folder to a finished game, in steps that can each be played. Read [the architecture](architecture.md) first. Nothing of the mods or the pack is built yet. One [test castle](research/05-building-by-code.md) is, to find out whether code can make buildings.

## The most useful thing in the spec

The campaign asks for **any two of three** worlds in Act I and in Act II. So a complete story, from the first map to the throne, needs:

- the home places: Overworld, museum, workshop
- two worlds of Act I
- two worlds of Act II
- the False Heaven and the Empty Throne

That is **six big worlds instead of eight**. The other two arrive as updates, without holding up an ending. The fourth ending needs every world, so it opens with the last update and gives players a reason to come back. Until then the game says "not yet", not "no". [How it all connects](world/02-how-it-all-connects.md#what-version-10-looks-like) shows what 1.0 contains.

| First release of the story | Later updates | Why |
| --- | --- | --- |
| The Buried Sun | | Best described in the spec. Shows the whole pattern |
| The Sleeping Kingdom | The Last Migration | The spec wants it second, to prove the rules stretch. A settlement that moves is the harder thing to build |
| The Borrowed Moon, The Bone Orchard | The Seventh Expedition | The moon pays off the Buried Sun. The orchard shows the catastrophe itself. Six peoples with a war are the largest single world |

## Steps

Sizes compare the steps with each other: S, M, L, XL. They are not dates.

### Step 0: Settle the ground · S
Answer the decisions at the end of this file. Set up the repository, the ten-mod project, the checks and the screenshot tool. Copy the parts worth keeping from the earlier mod **into this project**.

**Done when** an empty core mod starts in the real game and a check can fail the build.

### Step 1: Everything once, tiny · L
One flat test world. One person, one quest with a choice, one landmark, one boss, one weapon with two tiers, one class branch, one map, one fact that changes something. The branch is Duelist, from [the progression file](progression.md). All content in data files.

**Done when** a change to a quest text shows up in the running game without a new build, the landmark plan passes 10,000 seeds, and two players can share the quest.

This is the step that decides whether the rest is easy. Do not start a world before it holds.

### Step 2: The first hour · L
Firstmark, the inn, the smithy, Tolly's shop, the road, the survey marker, the museum hall, the first room of the workshop. Title screen as a still picture. Paper style on every screen.

**Done when** somebody who has never heard of the project plays for an hour without help, and knows what they want to do next.

### Step 3: The Buried Sun, complete · XL
From arrival to homecoming: city, heat, people, three bosses, Solheart in all six types, the choice, the return, the exhibit. All six classes with their first branch.

**Done when** the three outcomes each look different on return, and a first-time player can say why the furnace keeper matters.

**First public or friends version: "Prologue and the Buried Sun".**

### Step 4: Stop and play · M
You and a few others play it. No new content. Fix what is boring, unclear or unfair. Measure how long things take and set the numbers for levels and damage. Then update the mods under an existing save, twice.

This step did not exist for the earlier mod. A third of what its reviewers found was simply not fun, and nobody had played it.

### Step 5: The Sleeping Kingdom · XL
The same pattern with a very different feel. Whatever does not fit the core gets changed in the core now, while only two worlds depend on it. Second branch for every class. Act I can be finished.

**Release: "Act I".**

### Step 6: Act II · XL, twice
The Borrowed Moon and the Bone Orchard, built side by side. Third branch for every class. First connections between worlds. First recorded voices.

**Release: "Act II".**

### Step 7: Heaven, throne, endings · XL
False Heaven, Empty Throne, First Draft, three endings, credits. The title screen reacts to everything.

**Release: 1.0, "The story".**

### Step 8: The rest of the spec · XL, in updates
The Last Migration. The Seventh Expedition. The fourth ending. The alternate futures and Ascended gear. The remaining connections, more voices, the live title screen.

## How each world gets built

1. **Walk it on paper.** The file in `docs/world/`, from arrival to homecoming. You read it and change it.
2. **Grey box.** Landmarks as plain blocks at real distances. Walk it. Fix the distances.
3. **The rule.** The world's one mechanic, alone in a test room, until it is fun.
4. **One slice.** The first 30 minutes in final quality: look, sound, one creature, one person.
5. **Fill.** Everything else, in parallel: creatures, bosses, buildings, quests, weapons.
6. **Tie in.** Facts, exhibit, Overworld change, lines in other worlds.
7. **Play, then review** with the checklist from [the lessons](research/04-lessons-from-an-earlier-mod.md).

Steps 1 to 4 have one owner. Step 5 is where several builders help. The earlier mod went straight to step 5, and that is why it felt random.

## What could go wrong

| Risk | What we do |
| --- | --- |
| **It is simply too big.** The spec aims at 60 to 100 hours of story | Every step ends in something playable. Two worlds are optional for the story. Cut content inside a world before cutting quality |
| **It is technically fine and not fun** | Step 4, and a person playing every world before it is filled |
| **Worlds feel the same** | One rule per world, tested alone first |
| **Buildings look machine-made** | Mostly answered. The [test castle](research/05-building-by-code.md) holds up from outside. Rooms are still too empty, and some cannot be reached. Every building gets one strong idea, a walking check and a round per important room |
| **Big bosses look stiff** | Animation library for bosses. Test with the first one in step 1 |
| **Three rules nobody has built before:** each player seeing other blocks in the Sleeping Kingdom, a town that walks, nine duties ringing in one fight | Build each one ugly and alone before its world is filled. Each world file has a simpler fallback |
| **Two players, one story** | Who owns which choice is settled in step 1, in the data format |
| **Updates break saves** | Fixed ids, version numbers, old saves tested before each release |
| **Memory** | The computer it is made on has 16 GB. Heavy worlds are tested one at a time |
| **Cost of building** | One world at a time. Reviews in full for the core and the first world, by checklist after that |

## Publishing

What the rules say today. Links are in [the research](research/01-how-modpacks-are-built.md).

| Topic | Rule | What it means here |
| --- | --- | --- |
| **AI on Modrinth** | Projects made primarily or entirely of AI output may not be published. AI images may not appear on the project page at all | "Fully AI-generated", as the spec says, cannot go there |
| **AI on CurseForge** | No general rule against AI content was found, only one on misleading pictures | Possible as far as we could see. Ask them before relying on it |
| **Money** | Minecraft mods may not be sold | It has to be free |
| **The word Minecraft** | Not as the main name. A "not official" line is required | Easy |
| **The name** | Anthropic's trademarks, "Claude" included, may only be used with approval | Solved: the pack was renamed to Worldkeepers. A 2016 PC game is called "World Keepers: Last Resort". No Minecraft mod or pack with our name turned up |
| **Other people's mods** | Listed as downloads, not copied into our files, unless the licence allows it | Fine with the short list we have |

Playing it alone or giving it to friends raises none of the store questions.

## Decisions for you

I continue with the default unless you say otherwise. The first three change what gets built.

| # | Question | Default | Why it matters now |
| ---: | --- | --- | --- |
| 1 | **Who is it for?** You and friends, or a public release? | Build it so that both stay possible, publish nothing yet | Decides name, store, voices, and how much is made by hand |
| 2 | **Is the story right?** The [world bible](world/00-world-bible.md) answers who the Worldsmith is, why she vanished and what killed the giants | As written | Every world depends on it. Cheap to change today, expensive later |
| 3 | **One class or several?** | One class per character, all three of its branches can be mixed. Changing class in the workshop | Decides the point budget. The spec mixes branches and never mentions mixing classes |
| 4 | **Who makes the big choices in a group?** | The group votes, a tie goes to whoever started the quest. One result for the whole save. For the ending a tie decides nothing, and nobody can be voted onto the throne | Built into the data format |
| 5 | **Do people build anything by hand?** | Programs build, a person judges. The test castle suggests that this works | Quality, and the Modrinth rule |
| 6 | **Voices** | Text first, voices from step 6 | Needs a service with suitable terms |
