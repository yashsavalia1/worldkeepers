# Levels, points, classes

How a character grows. The plan is `docs/new-system.md` (not in the repository), its numbers stand in `design/`, and the game reads them from there. The strength of the sets is in the plan too, not here.

## Level

- From 1 to 40. Every level gives one skill point, every second one half a heart: 10 hearts at the start, 20 at level 40.
- A level takes 60 + 20 times its number. All eleven worlds together give exactly what level 40 takes (`XP` in `design/check.py`).
- **Quests pay about 85%.** The rest of a world is shared out in `SkillSystem`: a quarter for its places, a good third for things made for the first time, the rest for fights and bosses.
- The first enemy of a kind pays three times as much, each further one a tenth less, back to normal after a day. So nobody gets far by killing the same thing for an hour.
- A friend who is more than five levels behind the highest player gets double.
- No rule in the game asks for a level.

## Skill points: 100

| Source | Points | How |
| --- | ---: | --- |
| To begin with | 3 | |
| Levels | 40 | one each |
| Dungeons | 32 | the first win over the miniboss of each kind |
| Final bosses | 11 | the first win in each world |
| Class trials | 14 | one in each world, and 3 more with the last of the eleven |

Dungeons and worlds are counted in the plan (`Tree.SOURCES`), and the three to begin with make it 100.

| After world | Level | Points |
| --- | ---: | ---: |
| 1 | 5 | 12 |
| 2 | 9 | 21 |
| 3 | 13 | 30 |
| 4 | 16 | 38 |
| 5 | 19 | 46 |
| 6 | 22 | 54 |
| 7 | 25 | 62 |
| 8 | 28 | 70 |
| 9 | 31 | 78 |
| 10 | 35 | 87 |
| 11 | 40 | 100 |

This is for somebody who does all quests of a world. `SkillTests.wayThroughTheWorlds` proves it.

## Class trials

One side quest per world, for any class. Each gives a point and teaches the ability of its world for the ability key, except in worlds 2 and 4. The quest gives the text, `skills/Trials.java` counts, and says "Class trial: 7 of 10" above the hotbar. It only counts while the quest is open and the player is in that world.

| World | What counts |
| --- | --- |
| 1 | ten enemies hit with the first skill of a path |
| 2 | ten Walking Crates beaten with a second skill |
| 3 | five times three different skills on one enemy within ten seconds |
| 4 | eight Cinderlings beaten with skills. One of them hits you: start again |
| 5 | ten enemies beaten with skills. After two seconds of standing still, the ones already hit do not count |
| 6 | ten enemies in the dream, the last hit by a skill |
| 7 | eight enemies in the Autumn Orchard, without a plain blow |
| 8 | eight enemies hit by skills while in the air |
| 9 | ten straw dummies from inside the white circle. Out for two seconds: start again |
| 10 | ten statues with skills. Being hit: start again |
| 11 | twelve enemies, never the same skill twice in a row |

- "With a skill" means a skill hit within the last three seconds. Skills that work by themselves count with the blow they are in, for example Bloodlust, Reach, Fade or a hit on the mark.
- "Second skill" is the second of a path, or the first of a second path.
- World 9: the circle lies at the mark `point:trial_circle` in the camp, 5 blocks wide on every side and drawn by the game. Without the mark it lies where Tib stands.

## Balance of the classes

Measured on 2026-12-24, table and numbers in `design/notes/balance/README.md`. Three of them were worked out on paper only: Executioner once per swing, Weak Spot +160%, Step Over 0.3.

## The tree: 160 points, three branches and a trunk

| Part | Cost | Contents |
| --- | ---: | --- |
| **Trunk** | 10 | Basic training (1), weapon mastery I to III (2, 3, 4) |
| **Each branch** | 50 | Four techniques (3, 7, 12, 18) and ten small nodes of 1 point |

- Mastery III opens the second weapon of the class: greatsword, crossbow, spellbook, throwing knives, spear or totem. Until then it hits at 70%, like the weapon of another class.
- The first technique needs only the trunk's first node. The next three each need the one before, and two, three and five small nodes of their branch. In total they cost 4, 13, 28 and 51 points.
- The last skill of a path needs its points and nothing else.
- **Nobody gets two final techniques.** That would take 101 points, and there are 100.
- Points can be handed back and spent anew for free, at Marta's order book or at a practice target.

**Small nodes** change how something feels, not a percentage nobody can see. "The first step after a parry is twice as long." If a node cannot be noticed in a fight, it is cut.

## Six classes, eighteen branches

Each branch asks for one habit. The final technique rewards players who have it.

### Swordsman · stay close, read the other

| Branch | Habit | First | Next | Advanced | Final |
| --- | --- | --- | --- | --- | --- |
| **Duelist** | Wait | **Perfect Parry.** Block at the last moment, take nothing | **Riposte.** The next hit after a parry goes through armour | **Counterattack.** Parry a heavy blow and trade places with the enemy | **Phantom Dance.** For six seconds every parry strikes everybody around you |
| **Berserker** | Go on | **Bloodlust.** Each hit in a row is faster | **Frenzy.** At full speed you cannot be stopped mid-swing | **Executioner.** Weak enemies fall at once and refill the chain | **Undying Rage.** For five seconds you cannot fall. Then the bill comes |
| **Spellblade** | Prepare | **Elemental Edge.** Coat the blade with fire, frost or spark | **Mana Infusion.** Every fourth hit lets the coating burst | **Arcane Slash.** Send the coating ahead as a wave | **Reality Sever.** One cut through the room, and everything on the line is hit a second later |

### Archer · choose where the fight happens

| Branch | Habit | First | Next | Advanced | Final |
| --- | --- | --- | --- | --- | --- |
| **Deadeye** | Aim | **Weak Spot.** A small mark appears on the target. Hit it | **Long Breath.** Drawn fully, nothing sways | **Straight Through.** A weak-spot hit flies on into the next enemy | **One Arrow.** Stand still for four seconds. The next one counts for ten |
| **Skirmisher** | Move | **Hang Time.** Drawing in mid-air slows the fall | **Kick Off.** Jump back off an enemy and shoot | **Three Steps.** Every third arrow while moving splits | **Never Landed.** As long as you hit, you do not come down |
| **Trapper** | Plan | **Snare.** An arrow in the ground holds the first who steps there | **Lure.** An arrow that enemies walk to | **Tripline.** Two arrows and a line between them | **My Ground.** All your traps go off, one after another, in the order you laid them |

### Mage · make the room dangerous

| Branch | Habit | First | Next | Advanced | Final |
| --- | --- | --- | --- | --- | --- |
| **Kindler** | Combine | **Spark, Frost, Flame.** Three small spells on one key | **Steam.** Freeze a burning enemy and it explodes | **Conduct.** Wet enemies pass sparks on | **All at Once.** Everything that burns, freezes or crackles nearby does all three |
| **Geometer** | Place | **Circle.** Draw one. Inside it, enemies are slow | **Overlap.** Where two circles meet, everything is stronger | **Move It.** Drag a circle with whoever stands in it | **Closed Figure.** Three circles that touch become a cage |
| **Reader** | Hold | **Long Word.** Keep casting and the spell grows | **Unbroken.** Small hits no longer interrupt you | **Footnote.** The last spell happens again, small, for free | **The Whole Page.** Read for eight seconds. Friends should keep the others away |

### Assassin · never be where they look

| Branch | Habit | First | Next | Advanced | Final |
| --- | --- | --- | --- | --- | --- |
| **Shade** | Wait unseen | **Fade.** Stand still and drop out of sight | **From Behind.** The first hit from hiding counts triple | **Loose End.** A kill from hiding hides you again | **Nobody There.** The whole group fades for six seconds |
| **Stepper** | Be elsewhere | **Step Over.** Appear where your dagger kill fell | **Swap.** Trade places with a marked enemy | **Afterwards.** A copy takes the hit you stepped out of | **Everywhere.** Five steps in two seconds, one stab each |
| **Thrower** | Keep the air full | **Pin.** A thrown knife nails cloth and feet | **Fan.** Three at once, close range | **Off the Wall.** Knives bounce once and seek | **Come Back.** Every knife you threw returns, through whoever is in the way |

### Guardian · the reason the others live

| Branch | Habit | First | Next | Advanced | Final |
| --- | --- | --- | --- | --- | --- |
| **Bulwark** | Stand | **Brace.** Block everything from the front, slowly | **Dome.** Blocked damage becomes a shield over friends | **Behind Me.** Pull a friend out of danger to your back | **Nobody Falls.** For six seconds, hits on friends land on you |
| **Breaker** | Hit once | **Stagger.** A slam breaks what the enemy was about to do | **Crack.** The ground stays broken and slows | **Follow Through.** A slam on a staggered enemy throws it into others | **Landslide.** Three slams, each wider |
| **Lancer** | Keep distance | **Reach.** Longer than their arm | **Pin Down.** The tip holds one enemy in place | **Charge.** Take the first in line with you | **Hold the Line.** Nothing crosses it. Works with friends side by side |

### Summoner · never alone

| Branch | Habit | First | Next | Advanced | Final |
| --- | --- | --- | --- | --- | --- |
| **Shepherd** | Care | **Call.** One creature follows you and grows with you | **Good Dog.** Praise it at the right moment and it does the trick again | **Pack.** Two small ones join | **Old Friend.** It grows huge for ten seconds. It never dies, it goes home to rest |
| **Tinker** | Build | **Totem.** Plant one that shoots, heals or draws attacks | **Spare Parts.** Fallen enemies are building material | **Relay.** Totems in sight of each other share effects | **The Works.** All totems stand up and walk |
| **Conductor** | Point | **That One.** Everything on your side attacks what you point at | **Places.** Trade two of your helpers, or a helper and a friend | **In Time.** Helpers that strike together strike twice | **Tutti.** Everything you ever called in this fight comes back for one beat |

### Mixing two branches

A technique can listen to another one. Each pair in a class has exactly one bonus, and it needs the second technique of both.

| Class | | | |
| --- | --- | --- | --- |
| **Swordsman** | Duelist + Spellblade: a perfect parry throws the coating | Berserker + Spellblade: pay with hearts to coat again at once | Duelist + Berserker: a parry keeps the chain alive |
| **Archer** | Deadeye + Skirmisher: weak spots grow while you are in the air | Deadeye + Trapper: a snared enemy shows two marks | Skirmisher + Trapper: Kick Off leaves a snare |
| **Mage** | Kindler + Geometer: a circle takes the element of the first spell cast in it | Kindler + Reader: a long word cycles through all three | Geometer + Reader: nobody can push you inside your own circle |
| **Assassin** | Shade + Stepper: stepping hides you for a second | Shade + Thrower: knives from hiding make no sound | Stepper + Thrower: step to any knife |
| **Guardian** | Bulwark + Breaker: a full Dome bursts in a slam | Bulwark + Lancer: the Dome moves with you | Breaker + Lancer: a pinned enemy always staggers |
| **Summoner** | Shepherd + Tinker: your creature can carry a totem | Shepherd + Conductor: your creature obeys at any distance | Tinker + Conductor: totems turn toward what you point at |
