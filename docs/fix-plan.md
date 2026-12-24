# Plan: make Worldkeepers playable

Written 2026-12-23. All of it is being built together as version 0.3.0.

**Total: about 1 hour 50 minutes of agent work, in three updates.**

| Update | What it does | Agent time |
| --- | --- | --- |
| **1. Stop the pain** | Bosses, enemies, hook, bells, inventory screen | **10 minutes** |
| **2. A real start and clear goals** | Introduction, skill points, abilities, backpack, rewards, goal tree | **40 minutes** |
| **3. The rest of the pack** | The same fixes in the 10 other worlds | **1 hour** |

You don't wait in between: while you play one update, I build the next. I only install it when you say so.

## Where the time goes

I looked up every fix in the code. Most of it already exists and only has to be connected or shown, so the changes are small.

**Fixed costs, measured today:** building the pack takes 21 seconds, one walk through a change in the real game 1 to 1.5 minutes, and a new server world about 20 seconds. Moving the inn door, lamp and steps took about 8 minutes in total, with two redesigns.

**Update 1, one agent, one after the other**

| Fix | What has to change | Time |
| --- | --- | --- |
| Boss health | 1 line, counts for all 97 bosses | under 1 min |
| Enemies | about 7 lines, count for every world | 1 min |
| Hook and zoom | 2 lines | 1 min |
| Bells | The game can already show two markers at once. New quest text, a new look for the rope, one number | 3 min |
| Status effects and orange frames | 2 settings | 1 min |
| Build, one walk through it, install on server and Mac | | 4 min |

**Update 2, four agents at the same time**

| Agent | What it builds | Size | Time |
| --- | --- | --- | --- |
| A | The beginning, skill points, first upgrade, backpack as a gift | about 150 lines | 15 min |
| B | Glider and hook as items with slots, ability card, Abilities page | about 250 lines | 20 min |
| C | Letters and quest items into the journal, labels on items, backpack counts for quests | about 250 lines | 20 min |
| D | Rewards on quests, goal tree, "what's new" page after a boss, pinned item | about 350 lines | 25 min |
| Me | Put it together, play the first 20 minutes once, fix what's off, install | | 15 min |

The four agents work side by side, so this takes 25 + 15 minutes, not the sum.

**Update 3, one agent per world, five at a time**

| Step | Time |
| --- | --- |
| 10 worlds with 239 story steps, plus the side quests with missing markers. About 15 minutes per world, in two rounds | 30 min |
| Walk each world's main story once in the real game, two at a time | 20 min |
| Put it together and install | 10 min |

**How sure I am:** update 1 is safe. Update 2 could take 15 minutes longer, because the goal tree is the only really new screen. Update 3 is the least certain, because I only know what a world needs once an agent has walked through it.

## How I will work

- No test groups and no balancing by percentages. I make the change, start the game once, walk through what I changed, and it's done.
- If something is broken and I know how to fix it, I fix it. I don't hand you a list.
- Nobody waits: work that doesn't depend on each other runs at the same time.
- No extra versions in between. Three updates, unless you hit something that stops you from playing.

---

## Update 1: Stop the pain

### 1.1 Bosses: 50% less health

- **Now:** fights drag on. My own balancing had even added about 55% health to each of the first two bosses.
- **Fix:** every boss gets half the health it has now: all 38 bosses and all 59 mini-bosses, in every world.
- Their damage stays the same. No fine-tuning afterwards.

### 1.2 Enemies: 5 times fewer

- **Now:** up to 9 enemies can be around you at once. The game tries to add more every 1.5 seconds, in groups of up to 4.
- **Fix, in every world:**
  - At most 2 around you instead of 9. In the first valley, at most 1.
  - New ones come 5 times slower.
  - They come alone, not in groups.
- **Latecomers:** the Fire Drill no longer calls two extra ones.
- **Word butterflies (Label Moths):** one at a time, and they no longer slow you down. One of them just killed you.
- Quests that ask you to kill something still put those enemies where you need them.

### 1.3 Grappling hook and zoom

- **Now:** the hook is on Y and the zoom is on Z, so the keys themselves don't clash. But the hook also stretches your view while it pulls you, then snaps it back. That's the most likely reason it looks like a zoom.
- **Fix:**
  - Y only ever does the hook. It no longer changes your view.
  - If there's nothing to grab, it already tells you so. That stays.
  - The zoom key is switched off. If you want it, you can set it yourself in Controls.

### 1.4 The two bells

- **Now:** you need two ropes, but only the first one has a waymarker. Each rope also looks like four bells.
- **Fix:**
  - Both ropes get a waymarker, numbered 1 and 2.
  - Each rope looks like one rope with one handle.
  - The quest shows one step at a time:
    1. "You need two bells at once. Your copy rings one, you ring the other."
    2. "Pull rope 1."
    3. "Run to rope 2."
    4. "Use the Day Ticket. Your copy appears."
    5. "Your copy is about to ring. Pull rope 2 now."
  - You get 6 seconds instead of 3 to pull the second one.
- The boss fight with the two ropes gets the same markers and the same steps.

### 1.5 Status effects cover your accessories

- **Now:** status effects are drawn on the left side of the inventory, right on top of the accessory slots.
- **Fix:** they move above the inventory, where nothing else is. No slot is ever covered.
- In your screenshot, almost every slot also has an orange frame. It's most likely the "locked slots" feature of the sorting mod. I'll switch that off.

---

## Update 2: A real start and clear goals

### 2.1 A proper beginning

- **Now:** you talk to a few people and then stand in front of a boss.
- **Fix:** the first 20 minutes teach you the game, one thing at a time:

| Step | What you do | What you learn |
| --- | --- | --- |
| 1 | Read one short welcome page | What this pack is, what your goal is, and which key helps when you're lost |
| 2 | Bram at the inn gives you food | How quests and waymarkers work |
| 3 | Marta lets you choose a class | You get one weapon that fits your class, not three |
| 4 | Buy your first spell | Skill points |
| 5 | Beat three easy enemies with it | Fighting, dodging, spells |
| 6 | Upgrade your weapon at Marta's forge | Crafting, and why materials matter |
| 7 | Get your backpack and your glider | Inventory, and where your abilities are |
| 8 | Get the map from Tolly and take the road | The story starts |
| 9 | First boss | A note before it tells you what you should have with you |

### 2.2 Skill points

- **Now:** a small note appears for about 8 seconds, once. If you miss it, nobody ever mentions it again. You had 11 unspent points and didn't know. You also start with 1 point, while the cheapest spell costs 3.
- **Fix:**
  - You start with 3 points, enough for your first spell.
  - Buying it is a quest step that opens the skill page for you.
  - While you have points to spend, a small sign with the key stays on screen.

### 2.3 Better weapons before the first boss

- **Now:** the first weapon upgrade needs 2 Stopped Minutes. Only the second boss is sure to drop them. A few side mini-bosses in the Museum, like the Light Man and Quarter To, can drop one too, but only with luck, and nothing tells you. So most players fight two bosses with starter weapons.
- **Fix:** the first upgrade can be made at Marta's forge before the first boss, with materials from the city and the road. It raises weapon damage from 6 to 10.

### 2.4 Inventory and backpack

- **Now:** after one boss, 34 of your 36 slots were full. Nothing in the game tells you that backpacks exist.
- **Fix:**
  - You get a free backpack as a quest reward in the city, before the first boss.
  - Letters, quest items and collectibles go into your journal instead of your bag. That's 180 of the pack's 594 items.
  - Every item says what it's for, in one line with a color:
    - **Quest:** needed for a quest
    - **Crafting:** used to make something, and it says what
    - **Gear:** wear it or fight with it
    - **Sell:** safe to sell or throw away
  - Quests count what's in your backpack too.

### 2.5 Abilities you can see

- **Now:** the glider and the grappling hook are hidden abilities. You get them automatically at level 3 and level 10. They never appear in your inventory. The only place that lists them is the mount screen, where nobody would look.
- **Fix:**
  - The glider and the hook become real items with their own slots in the inventory, next to your accessories. You see them, and hovering over them shows what they do and which key to press.
  - An empty slot says how to get what belongs there.
  - When you get a new ability, a card shows its name, its picture, its key and what it does. It stays until you close it.
  - A new **Abilities** page in the journal lists everything you can do, with its key: glider, hook, dodge roll, your spells, your weapon's special attack, your mount and the abilities you learn from each world.
  - Things you haven't unlocked yet are there too, in gray, with how to get them.

### 2.6 Rewards you can see

- **Now:** all 219 quests give a reward, and 182 of them already give something you can craft with. But you only see it once the quest is done.
- **Fix:**
  - Every quest shows its reward before you start it.
  - Rewards follow one simple rule:
    - **Story quests** give upgrade materials, skill points and new abilities. 9 of the 55 story quests give no crafting material yet, so they get one.
    - **World quests** give crafting materials and coins.
    - **Discoveries** give accessories and collectibles.
  - When a quest is done, you see what you got and what you can make with it.

### 2.7 The goal tree

This is the overview you're missing: what to craft, what to collect and why.

- A new **Goals** page in the journal shows the whole pack as a tree, chapter by chapter.
- Each chapter shows the same chain: **boss → what it drops → what you make with it → what that opens.**
- The next thing you should get is always highlighted.
- Click any item to see what it needs, where to find it and how many you already have.
- After every boss, a page shows what's new: new recipes, new materials, and the best next upgrade for your class.
- You can pin one item. It then shows on screen next to your quest, for example "Better staff: 5 of 8 Afterbrass".

The quest types you like (story, world, discovery and so on) stay as they are.

---

## Update 3: The rest of the pack

You've only seen the beginning, and I expect the same mistakes further on. I already searched all quests in all worlds:

| Problem | How often |
| --- | --- |
| Steps with no waymarker at all | 105 of 676 steps, 5 of them in the main story |
| Steps that seem to need several places or actions, but show one marker, like the bells | 62, of which 31 are in the main story. Some may be fine; I check each one |

A search can't find everything, so I go through every world as if I were a new player, following the main story from start to finish.

**Order:** Museum, Workshop, then the other worlds in story order.

**Every quest has to pass these questions. If the answer is no, I fix it right there:**

1. Does it say in plain words what to do?
2. Is there a waymarker for every place I need?
3. If there's a trick or a new item, does the game explain it before I need it?
4. Do I know what I get for it?
5. Is the reward useful for my next upgrade?
6. Can I walk there without being swarmed?
7. Is each boss's special trick explained on screen during the fight?

---

## What I decided for you

Tell me if you want any of these to be different:

- "All bosses" includes the mini-bosses.
- Boss damage stays the same. Only their health is cut.
- Your server gets a fresh world with each update, as you asked. Your own world on your Mac is never reset.

## Your list, and where it's fixed

| What you said | Where |
| --- | --- |
| Bells not clear, second one had no waymarker | 1.4 |
| Same kind of confusion in other quests | Update 3 |
| No introduction to skill points | 2.2 |
| No introduction to the game, straight into a boss | 2.1 |
| First boss harder than the Wither | 1.1 and 2.3 |
| Don't test 50 things for one small change | How I will work |
| Latecomers, word butterflies, too many enemies: 5 times fewer | 1.2 |
| Y zooms or hooks | 1.3 |
| Inventory full right away, no idea what's important | 2.4 |
| No introduction to the backpack | 2.4 |
| No idea how to get upgrades | 2.3 and 2.7 |
| No overview of items, recipes and materials worth getting | 2.7 |
| No idea what quests give you | 2.6 |
| No sign of which abilities you have; hook and glider are invisible | 2.5 |
| Status effects cover the accessory slots | 1.5 |
| All bosses 50% less health | 1.1 |
| Probably hundreds of problems further on | Update 3 |
