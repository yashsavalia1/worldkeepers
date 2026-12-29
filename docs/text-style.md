# How our texts sound

Every text a player reads sounds like Minecraft: short, plain, a little dry. This is mostly about quests, people who talk and tutorials. A text that has only a few words is fine as it is (the owner, 28 December 2026). Minecraft's own advancements have 7 words on average (18 at most), its tooltips 2 to 5. Rules for new texts and for every text in `content/`, `design/`, `src/` and `wk_skills.json`. `design/check.py` checks the quests.

## First of all: it makes sense where it stands

A player sees one text at one moment, on one item, from one person, and has not read anything else. They have to know what is meant and what to do. If a short text leaves that open, it gets more words. "It" and "them" need something they stand for, an answer fits its question, a quest line fits its tasks.

## Rules

1. **Say it once, in as few words as it takes.** What to do, what it does, or where it is. Then stop.
2. **Start with the verb.** "Craft", "Use", "Catch", "Find", "Right-click". Leave out "you can", "it is", "there is", "this is".
3. **No reason, no story, no joke after the fact.** Cut everything behind the point: why it is so, who made it, what somebody once said about it.
4. **Never what the player sees anyway.** Not the color of the item, not the next step the quest already shows.
5. **Numbers as digits**: "8 seconds", "+10% damage", "3 hearts". "A third less" is "-33%" only where it is exactly that, otherwise "less".
6. **Minecraft's words**: mobs (not enemies, creatures, foes), sneak (not crouch), hearts, health, drops, loot, smelt, craft, use, mine, chest, durability, block, hunger. "Kill" for mobs, "Beat" for bosses and minibosses. "Right-click" only where a player would not know it.
7. **Item, block, mob, boss, place names in Title Case, exactly as they are.** Never rename anything.
8. **Sentences end with a period,** like the texts around them.
9. **American English**: armor, color, gray, everyone, someone. Contractions are fine.

## The code reads some texts

- `raw(..., 'miniboss' or 'boss', how)`: the first number in the text is how many drop (`Bosses.number`, `tools/boss_drops.py`). "The Bone Giant drops 4." has to stay.
- A quest task: the place it names sets the map marker (`tools/bridge_quests.py`). Keep the name letter by letter.
- `raw`: the quest box shows the first sentence with a verb like "mine", "catch", "from" (`story/Ways.java`).
- An item one uses: without the word "click" in its text the game adds "Right click uses it." (`pantry/Finds.how`).

## What sounds generated, and goes

- Wise or cute closers: "Nobody ever has.", "It lands you.", "That is the job."
- Things with feelings: "It would like to be between you and something."
- Opposites for effect: "Good for swords, bad for pockets", "not X, but Y", "It is not a door. It is a mouth."
- Three in a row for rhythm, a sentence cut in two for drama: "Yes. It walks."
- A little biography of who made the thing.
- "so that", "in place of", "as often as you like", "at the very last moment", "for the very end".

A joke may stay when the joke is the whole text, it is short, and nothing has to be learned from it. Minecraft does that too: "Bring summer clothes", "Good luck".

## Lengths, in words

| Text | Usual | Most |
| --- | --- | --- |
| Item: what it is for or does | 3 to 7 | 10 |
| Where something comes from (`raw`, keep a verb or "from", and the place) | 5 to 9 | 14 |
| Quest: what the person says | 6 to 14 | 18 |
| Quest: task | 3 to 8 | 12 |
| Quest: reward | 2 to 6 | 12 |
| Place: what is there | 6 to 10 | 14 |
| How to beat a boss (keep every move one needs) | 8 to 14 | 20 |
| Upgrade, set, enchantment, skill, trinket | 3 to 8 | 14 |
| Special weapon | 6 to 14 | 20 |
| Flavor line (lore, fish, small talk) | 2 to 6 | 8 |
| Message on screen, hint | 3 to 8 | 14 |

## Before and after

| Before | After |
| --- | --- |
| Right-click once. The paper disappears. Press M to reopen. It draws the land and shows every dungeon, the boss and the portal. | Right-click to use. Press M to open. |
| The metal of this world. For gear, machines and the Noon Bell. | For gear, machines and the Noon Bell. |
| Strong yellow thread that does not burn. | Fireproof thread. |
| Use it at a forge with your Solheart Weapon. This is the last level. | Use at a Forge with your Solheart Weapon. |
| Carry it to block heat and cold. Click to push enemies back and melt ice doors with hot air. | Blocks heat and cold. Use to push mobs back and melt ice doors. |
| Orange stones that glow in the rock. The first ones are next to the city. | Mine it in the caves around the city. |
| From Slagbacks, the big turtles with a black shell. Each drops 3. | Dropped by Slagbacks in the Slag Fields. |
| The Sunkeeper drops 4. Keep one. You'll need it at the very end. Call her again for more. | Dropped by the Sunkeeper. Keep one for the Royal Palace. |
| You look frozen! Warm up by my furnace. It's free. Then make a map. It's too cold in the snow and too hot near the slag. | You look frozen! Here, have some soup. Then make a map. |
| We all went home long ago. The Drill Machine didn't. Now it tries to drill through anyone who comes in. Please stop it. I want my mine back. | The Drill Machine attacks anyone who enters my mine. Please stop it! |
| Mine Raw Embersteel next to the city. Craft the Buried Sun Map and right-click it. | Craft and use a Buried Sun Map. |
| Fill Slag Glass with the same oil. Bring your weapon to level 4 at the forge. | Upgrade your weapon to level 4. |
| Beat eight Cinderlings in the Slag Fields with your skills. Let none of them touch you. | Kill 8 Cinderlings with skills without being touched. |
| 1 skill point for your first time in this dungeon | 1 skill point |
| Search tipped-over carts and guard rooms in the first tunnels for old armor. The Drill Machine still works at the end of the rails. | Search the carts and guard rooms for old armor. The Drill Machine waits at the end. |
| Stand in front of a wall and step aside when it drives at you. The drill gets stuck. Hit it from behind. | Dodge its charge in front of a wall. The drill gets stuck. Hit it from behind. |
| Each hit builds up heat. After eight hits, fire bursts out around you. | Every 8th hit sets off a burst of fire. |
| Snow won't slow you down, and Sunwort Soup lasts ten minutes. | Snow doesn't slow you. Sunwort Soup lasts 10 minutes. |
| 4% more damage for each level. | +4% damage per level. |
| Its light slowly burns enemies in front of you, and many of them lose sight of you. The skill is a strong beam that hurts and stops them. | Burns and blinds mobs in front of you. Skill: a strong beam that stops them. |
| Puts you back where you were ten seconds ago, as healthy as you were. You had this tea at Winnie Tupper's, and you liked it. | Takes you back to where you were 10 seconds ago, with the health you had. |
| It has lain under the ferry jetty for longer than Lew has. Three people have tied a boat to it. | Older than the jetty. |
| An icicle with legs. It hangs from the roof and jumps down. Fire hurts it more. | Drops from the ceiling. Weak to fire. |
| Coloured ground means: be somewhere else when it turns white. | Leave colored ground before it turns white. |
| [%use] Guard at the very last moment. That is a parry, and it hurts them. | [%use] Block just before a hit to parry. |
