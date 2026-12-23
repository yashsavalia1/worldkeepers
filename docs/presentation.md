# Presentation: title screen and everything around it

How Worldkeepers looks, sounds and introduces itself, from the first click to the credits. The world files say what a place looks like. This file covers what all places share.

## One idea carries it all

**The world is unfinished.** So the whole interface is a drawing somebody has not finished: pale paper, blue construction lines, chalk, red correction marks. Things gain colour as the player completes them. The title screen, the map, the quest log, the forge and the credits all follow this one rule.

| Colour | Hex | Used for |
| --- | --- | --- |
| Paper | `#EFE9DC` | Backgrounds |
| Blueprint blue | `#2F5D8C` | Lines, frames, unfinished things |
| Ink | `#22252B` | Text |
| Correction red | `#B8432F` | Warnings, missing parts, the tracked quest |
| Brass | `#C8973F` | Finished things, rewards |

Each world then adds its own palette, listed in its file.

## First minutes, in order

| Moment | What the player sees | Built with |
| --- | --- | --- |
| Loading | The game's loading screen as a sheet of paper. A blue line draws the city skyline as loading progresses | Our replacement for the loading overlay |
| Title screen | See below | Own screen |
| New world | One page: name, difficulty, alone or with friends. Advanced settings are one click away. No world type to pick | Own screen over the normal one |
| World loading | The map of the valley being drawn, one tip about travelling | Own screen |
| Arrival | Black. Seven hummed notes. A pencil line becomes the city square, colour floods in, the player stands in it | Scripted camera, about 15 seconds, can be skipped |
| Place name | "Firstmark" written by hand across the top, then gone | Shared by all places |
| First line | The innkeeper's child puts a tag on the player's boot: "new" | Dialogue |

The player can move within 20 seconds. No text wall, no quest book in the inventory. Settings and controls are taught when they are needed.

## Title screen

**The screen is the last exhibit of the museum: the Overworld as it stands in your story.**

- A slow view of Firstmark square. Before the first game it is only blue lines on paper.
- Every resolved world fills a part of the picture with colour and leaves its trace: a caravan at the gate, a darker or brighter sun, a second moon.
- The Unfinishing sits at the edge of the picture and moves closer or further away with the campaign.
- After an ending, the square shows that ending.
- Tolly's shop has a light in the window. Always.
- The hum plays under the music. New notes join as acts are finished. The melody is complete only after an ending.

| Button | Does |
| --- | --- |
| **Continue** | Loads the last world. Shows its name, the act and the tracked quest |
| **Worlds** | List of saves |
| **Friends** | Multiplayer |
| **The Museum** | Gallery: people met, creatures, bosses, collectibles, endings seen, music. Unlocks across saves |
| **Settings** | Game settings, plus our own page |
| **Quit** | |
| Small, in the corner | Mods, language, accessibility, version, credits |

How it works: when a world is saved, the story mod writes a small summary next to it (act, resolved worlds, ending, play time). The title screen reads the newest one. It never loads the world itself. If the summary is missing or broken, it shows the paper version. If our screen fails, the normal title screen appears, so nobody is ever locked out.

**Fixed small print:** a line saying this is not an official Minecraft product and not approved by or associated with Mojang or Microsoft. The guidelines require it.

First version: a still painting in four stages with drifting paper and dust. Later: a live 3D view. The first is enough for a release.

## Moments that need staging

| Moment | Staging |
| --- | --- |
| Entering a world for the first time | A short camera move to the one sight to remember, place name, its version of the hum |
| Meeting a boss | Name and one line, its music starts on the first hit. Never longer than 4 seconds. Skipped on later tries |
| Beating a boss | Sound drops out for half a second, one slow breath of dust or light, then the reward. No confetti |
| A choice | The world goes quiet and loses colour except for the options. Each option says what it does in plain words. No timer |
| Coming back after a choice | The changed thing is the first thing the player sees |
| New act | The map unfolds a new part. The curator speaks |
| Death | The screen turns to paper and the player's outline stays as chalk for a moment. One button: get up again |
| Ending | Its own scene, then the credits |

## Pop-up words

The comic pop-ups from our earlier mod stay. They were good because hits had weight. They got tiring because everything had one.

**Rule: a pop-up is a reward for skill, or news the player needs.** Never for an ordinary hit.

| Kind | Example | When |
| --- | --- | --- |
| Skill | PARRY | Perfect timing |
| Weak point | CRACK | A hit that counts |
| Family burst | Solheart: a heat word, glowing and rising. Lunaris: letters float up and turn over. Somnium: the word appears twice, the second one fades in late | The weapon's special moment |
| Combination | STEAM | Two skills or two players working together |
| Break | A boss loses its guard | Always, for everybody nearby |

- Each weapon family has its own lettering, colour and movement, so players recognise it without reading.
- At most two on screen per player. A new one replaces the oldest.
- Three sizes: small for skills, medium for bursts, large once per boss fight.
- Settings: all, only mine, off. Damage numbers are separate and off by default.

Shake, flash and slow motion follow the same rule and have their own slider.

## Screens in the game

| Screen | Look | Notes |
| --- | --- | --- |
| Talk | Portrait side, name, at most three short sentences, up to four answers | Voice, subtitles, skip, history of the talk |
| Quest log | A notebook. Categories as tabs. Who asked, why, what next, where to return | Future chapters stay hidden |
| Map | One drawn sheet per world with legend, pins, rumour circles, depth marks | Shape shows state, not only colour |
| Class tree | A blueprint of the class. Learned skills are inked in | Test and undo before confirming. Respec in the workshop |
| Forge | The weapon as a drawing with its next tier dotted around it | Shows what is missing. Pin a missing part |
| Workshop plan | The island from above, empty plots dotted | Shared with friends |
| Collections | Labels in a child's handwriting | Nettie's box |
| HUD | Health, class bar, tracked quest in one line, the world's own gauge | Hides when nothing happens |

## Sound and music

- **The hum:** seven notes. Every world has its own arrangement, on its own instruments.
- Music has layers that fade in: exploring, danger, fight. A boss has its own piece with one change per phase.
- Silence is part of it. Not every minute has music.
- Every important warning sound also has something to see, and the other way round.
- Sounds made by our own scripts are good enough to build with. Real music for at least the title, the city, the first world and the ending should be made or chosen by ear, by a person.

## Voices

- Priority as in the README: first quest lines, the main recurring people, act changes, reactions to big choices. Everything else is text with short sounds.
- Sound files are made ahead of time. Nothing is generated while playing.
- Every line has text. Voices can be off without losing anything.
- Size: about 0.5 MB per spoken minute. 10,000 words are about an hour and 32 MB. More than that ships as a separate voice pack.
- A line that changes is marked, so only that file is made again.
- **Open:** which voice service, and whether its terms allow the files in a public download. Never imitate a real person.

## Credits

- Names roll like labels in the museum. Between them, small scenes of the people the player met, showing what became of each.
- The player's own numbers: days, distance, meals eaten at the inn, who lives in the workshop.
- One version per ending. Every library and every person who helped is listed.

## Accessibility, from the start

- Subtitles with speaker names. Text size. High contrast paper.
- Shake, flash, slow motion, pop-ups: each can be lowered or turned off.
- Nothing is told by colour alone.
- Hold or press for every held button. Longer parry window as a setting.
- Low gravity and camera tilts have a calm version.

## The small things

Icon and window title · tips that match the current act · music credit in the pause menu · autosave sign · a photo mode with paper frame · "what was I doing?" summary after a week away · server list picture and text · own cursor for our screens · death messages in the voice of each world · a goodbye line from the innkeeper on quitting.

The icon and all pictures on a public download page must be made by a person if we publish on Modrinth. See [the plan](plan.md).

## Order of building

1. With the first hour: paper style, talk screen, quest log, map, place names, title screen as a still, small print.
2. With the first world: pop-ups per family, boss staging, forge, class tree, choice scene, return scene.
3. With Act I complete: title screen reacts to the campaign, museum gallery, layered music, first voices.
4. With the ending: credits, ending scenes, complete hum.
5. After that: live 3D title, photo mode, voice pack, small things that are left.
