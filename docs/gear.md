# Gear and how strong it is

Eleven sets, one for each world. The words and numbers stand in the plan (`design/`, in the game as `wk/plan.json`), this page explains how the game uses them. Made by `sets`, 2026-12-24.

## How it works for the player

- You craft every weapon and every armor piece of a set at the crafting table. There are 165 weapons and 44 armor pieces. Set pieces are never found, only made.
- The first piece begins the set at level 1. Weapons and armor of a set have a level each, 1 to 5. The level belongs to you and the set: every weapon of the set you own has it, also one you craft later. The name shows it: "Steel Sword, Level 3".
- At a forge one item makes the weapons or the armor of its world one level better. Only in order, and it costs that item and nothing else.
- A set has its full strength in its own world, and half of it in later worlds and in the others of its group (0.4.5). In earlier worlds nothing gets weaker. The tooltip says so. The rule stands in `combat/Sets.java`, the numbers in [balance-045.md](balance-045.md).
- The power of the armor works with two pieces or more, that of the weapon while it is in your hand.
- The forge also puts the upgrades on tools and the backpack and moves enchantments to a new set.

## How strong

One plain hit is worth `weapon`, each kind of weapon does its share of that (`combat/Type.java`). Every level is an eighth more, level 5 is 1.6 times level 1. All of it is in `core/Balance.java`: `weapon(step)`, `armor(step)`, `grown(base, level, home)`. A step is the layer of the world less one, `Balance.step(ns)`.

| Layer | Worlds | Weapon, level 1 to 5 | At home, level 5 | Armor, level 1 to 5 | At home, level 5 |
| --- | --- | --- | ---: | --- | ---: |
| 1 | Steel | 6 to 10 | 12 | 10 to 16 | 21 |
| 2 | Clock | 9 to 14 | 19 | 15 to 24 | 31 |
| 3 | Spring | 14 to 22 | 29 | 23 to 37 | 48 |
| 4 | Solheart, Runner, Dream | 21 to 34 | 44 | 35 to 56 | 73 |
| 5 | Bone, Moon, War | 32 to 51 | 67 | 53 to 85 | 110 |
| 6 | Angel | 49 to 78 | 102 | 82 to 131 | 171 |
| 7 | Royal | 74 to 118 | 154 | 124 to 198 | 258 |

**Armor:** the four pieces add up, helmet and boots 15% each, chest 40%, legs 30%. A creature of ours gets `7.44 / armor` of its hit through, at most all of it (`Armour.taken`). Its hits grow with the same numbers, so the fitting set always lets the same through. Against creatures of the game the points in the bar count as usual. Iron, diamond and netherite count a little against our creatures too.

**Healing against very big enemies** comes out of a reserve: one full bar when the fight begins, 60% of a bar comes back each minute (`combat/Reserve.java`).

**The weapons one begins with** (Keeper, from Marta) do 5 and have no level, the armor that comes with them has 9 in all. Extra weapons have no level either, they are as strong as the set of their world at level 1 (`Relic.strength`).

## What every set can do

### 1. The Overworld: Steel Set

Made for bandits and roots: strong hits break their shields, and nothing in the Root Cellar can hold you.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | Every fifth hit is a strong one. | Roots, nets and ropes hold you only half as long. |
| 2 | You swing a little faster. | You run a little faster. |
| 3 | Your weapon glows and lights up dark places. | Rain and water do not slow you down. |
| 4 | The strong hit now comes every fourth time. | You heal slowly when nobody has hit you for ten seconds. |
| 5 | A strong hit throws enemies back. | Nothing knocks you over while you stand still. |

### 2. The Clock Museum: Clock Set

Made for clocks that come alive: it ticks together with the Clock Men, so you hear when you can hit them.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | It ticks once a second. A hit right on the tick makes the enemy slow for two seconds. | Half of every hit hurts you three seconds later. You have time to heal. |
| 2 | Three hits on the tick in a row make you swing faster. | Falls hurt you only half as much. |
| 3 | A hit on the tick lands again one second later, at half strength. | Roll away right before a hit, and the enemy is slow for three seconds. |
| 4 | Enemies you froze with the Stop Watch take double damage. | Every time you hit back, the damage that is still to come gets smaller. |
| 5 | Every twelfth hit stops the enemy for two seconds. Bosses only get slower. | Once a minute, when you are nearly beaten, all enemies around you freeze for three seconds. |

### 3. The Workshop: Spring Set

Made for tin toys and machines: you jump over their attacks and hit them from above, where they are weak.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | Hits while you are in the air are stronger. | Press jump again in the air and you jump a second time. |
| 2 | Your first hit on every enemy counts twice. | Hits push you only half as far, so you stay on your island. |
| 3 | Your hit jumps on to a second enemy close by, at half strength. | Glue and paint no longer slow you down. |
| 4 | After a hit from the air you attack faster for three seconds. | Land on the head of an enemy: it gets hurt, and you bounce up again. |
| 5 | Big enemies and bosses take more damage from you. | One hit in eight springs back at the enemy and does nothing to you. |

### 4. The Buried Sun: Solheart Set

Made for fire and ice: its heat hurts even burning creatures, melts ice creatures twice as fast, and fills by itself in the mines and near slag.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | Hits gather heat. After eight hits it bursts out as fire around you. | Fire and burning slag hurt you only half as much. |
| 2 | Enemies you hit burn for three seconds. | You stop burning as soon as you leave the fire. |
| 3 | Fire that hits you fills your weapon with heat. | Snow does not slow you, and Sunwort Soup lasts ten minutes. |
| 4 | The burst is so bright that enemies near you see nothing for two seconds. | Enemies that hit you get cold and are slow for two seconds. |
| 5 | The burst also flies forward as a wave of fire and goes through armor. | Once a minute, fire or ice that would hurt you bursts out at your enemies instead. |

### 5. The Walking Town: Runner Set

Made for wide plains and big stamping creatures: as long as you run, you hit harder and they hurt you less.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | Keep moving and your hits get stronger. Stand still and it is gone. | While you run, every hit hurts you a quarter less. |
| 2 | Every third hit cuts twice. | Herds run around you, not over you. |
| 3 | Hitting no longer slows you down while you run. | The stamping of big creatures no longer throws you over. |
| 4 | Riding counts as running: you hit just as hard from the back of a Walker. | You walk up whole blocks without jumping, and falls hurt you only half. |
| 5 | At full speed a strong hit shakes the ground, and even giants stumble. | You heal slowly while you keep moving. |

### 6. The Dream Kingdom: Dream Set

Made for nightmares: Mares and ghosts hurt you less, and no Yawn can put you to sleep.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | A dream copy of you repeats every hit, but much weaker. | Your steps make no sound, so enemies notice you later. |
| 2 | Your first hit after a click with the Dream Lantern is twice as strong. | Sleep in a bed and you wake up with two extra hearts. |
| 3 | When you beat an enemy, the others near it get a nightmare and hit weaker for five seconds. | When the floor disappears as you switch, you float down softly. |
| 4 | Now two dream copies of you repeat every hit. | After a click with the Dream Lantern nothing hurts you for two seconds, once every half minute. |
| 5 | A strong hit rings like a bell. Small enemies around you fall asleep for three seconds. | Once every ten minutes you do not die. It was only a dream: you wake up with half your health. |

### 7. The Giant's Bones: Bone Set

Made for shells, bones and vines: your hits crack boars, beetles and bone monsters, and no vine or jaw can hold you.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | Every fourth hit cracks armor, shells and bones. A cracked enemy takes more damage for five seconds. | Stand still for two seconds and you grow roots: you take less damage, and your next hit is stronger. |
| 2 | A strong hit digs the enemy into the ground. It is stuck there for one second. | You climb bones and vines as if they were ladders. |
| 3 | Your special attack does what the last monster you beat did: run, jump, bite, spit or grab. | Spores and poison hurt you only half as much. |
| 4 | Every fourth hit also bites: it hurts for three more seconds. | Moss grows on your back. Attacks from behind hurt you only half as much. |
| 5 | A strong hit makes bone spikes shoot out of the ground. They crack every enemy around you. | Once a minute your beetle shell stops one hit for you. |

### 8. The Moon: Moon Set

Made for high jumps: you are strongest in the air, where Drifters float and Cornermen drop things on you.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | Every third hit lifts the enemy into the air. | Falling, and things that fall on you, hurt you only half as much. |
| 2 | Enemies in the air take more damage from you. | You take less damage while you are in the air. |
| 3 | Hits while you fall do double damage. | You can change direction in the middle of a jump. |
| 4 | Hit a lifted enemy again: it slams down and hurts all enemies around it. | You can jump one more time in the air. |
| 5 | After a slam you jump up high, ready to strike from above again. | Sneak in the air: you drop like a stone and throw back all enemies around you. |

### 9. The Battlefield: War Set

Made for armies and war machines: no shield stops you, and the more enemies stand around you, the better it works.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | Your hits go through shields and iron armor. | Arrows, bullets and cannonballs hurt you less. |
| 2 | Every fifth hit explodes. It hurts only enemies. | Explosions hurt you only half as much. |
| 3 | Enemies hit by the explosion cannot shoot for three seconds. | Every enemy close to you makes your armor harder, up to six of them. |
| 4 | Two seconds after the explosion a cannonball falls on the same spot. | You see early where every cannonball will land: a red ring shows it. |
| 5 | Every fifth hit first pulls all enemies near you together. Then it explodes. | Once a minute a hit does nothing to you and goes back to the enemy. |

### 10. The Sky City: Angel Set

Made for statues and the wind: stone enemies take more damage from you, and no wind can push you.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | The higher you are above your enemy, the harder you hit. | If nothing hit you for ten seconds, the next hit does only half the damage. |
| 2 | A third of each hit you take hurts only eight seconds later. A strong hit before that wipes it away. | You are so light that loose stones no longer fall under your feet. |
| 3 | A strong hit makes a gust of wind that can blow small enemies off the edge. | Falls do not hurt you any more. |
| 4 | A strong hit in the air throws you up again, so you can stay in the sky. | You climb twice as fast with the Sky Wings. |
| 5 | After every strong hit a beam of light falls from the sky on the enemy. | You heal as long as your feet are off the ground. |

### 11. The Royal Palace: Royal Set

Made for rulers who fight as two, and for their guards: you hit both at once, and no Walking Door can block you.

| Level | Weapon | Armor |
| --- | --- | --- |
| 1 | Every hit also hits a second enemy close by, just as hard. | While two or more enemies fight you, their hits hurt you only half as much. |
| 2 | Every enemy you beat makes you hit harder for ten seconds. | Crouch and no enemy sees you for five seconds. Works once a minute. |
| 3 | A painted copy of your weapon flies beside you. Every third hit, it hits too. | Roll away from a hit at the last moment and you heal a little. |
| 4 | The less health a boss has left, the harder you hit it. | Ring the Helper Bell, and nothing can hurt you for three seconds. |
| 5 | Crouch and hit: the last three enemies you beat come and fight for you. | Once every five minutes you stand up again instead of dying. |

## Where it is in the code

- `combat/Sets.java`: levels, which world an item belongs to, `wears`, `holds`, and what the gadgets of the worlds call: `freeze` (Stop Watch), `held` (how long something may hold a player), `silent` (may this creature shoot).
- `combat/SetPower.java` and one class for each set (`SteelSet` ... `RoyalSet`): the powers.
- `combat/Forge.java`: the forge. `Forge.add(Source)` puts more lines into its list.
- `client/combat/ForgeScreen.java`, `client/combat/Jumps.java` (the jumps in the air and the steering).
- Tests: `ForgeTests` and `CombatTests` on a server. What only the player's own game does (second jump, steering, climbing, light): `python3 check shots sets_proof`, it writes lines with SETS into the log.
- `tools/wk_sets.py` and `content/<ns>_gear.py`: how a set looks. Which weapons it has and what they are called comes from the plan.
- Signals: `set:<ns>:<weapon or armor>:<level>` from us, `used:sleeping_kingdom:dream_lantern` and `used:empty_throne:helper_bell` to us.

## Built a little simpler than the words

- "A strong hit" is the third one of a combo, a full draw or a big spell. Hammer, catalyst, totem, spellbook and throwing knives have one on every third hit.
- Bone weapon 3: the strong hit does what the last beaten monster did, at most every three seconds, not the right click.
- Dream weapon 5 puts enemies to sleep at most every eight seconds, or small ones would never wake up.
- Royal weapon 3: the painted copy only shows itself when it strikes.
- Runner weapon 3: a hit while running makes you a little faster for a second.
