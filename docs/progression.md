# Classes, levels, points and gear

How a character grows from the inn to the throne. Fills in what the [design](design.md) leaves open: the other fifteen class branches, the point budget over time, and the numbers behind the gear. **Every number is a starting value for playtesting.** All of it lives in data files.

## The four kinds of progress

| | What moves it | Belongs to | Lost when you change class |
| --- | --- | --- | --- |
| **Level** | Fights, discoveries, quests | Character | No |
| **Skill points** | Five sources, 100 in all | Character | No, they are handed back to spend again |
| **Gear** | Blueprints, bosses, mining, the forge | Character | No |
| **Campaign** | Settled worlds | The whole save | No |

One class at a time, any mix of its three branches. Change class in the workshop's practice yard. Every class can hold every weapon, at 70% damage and without techniques.

**In a group:** quests and boss wins count for everybody who took part. Choices, gates, the forge stage and who lives on the island belong to the save. Levels, points, gear and first-win rewards belong to each character. A friend who joins late catches up fast: experience is doubled until they are within five levels of the highest player.

## Levels

| | |
| --- | --- |
| Highest level | 40 |
| Each level | 1 skill point. Every second level, half a heart |
| Hearts | 10 at the start, 20 at level 40 |
| Experience | First kills, first visits, quests. Repeating the same enemy gives less each time, back to normal after a day |

Level matters less than gear and skill. It must never be the reason a player has to go and kill things for an hour.

## Where the 100 points come from

| Source | Points | How |
| --- | ---: | --- |
| Levels | 40 | One each |
| First boss wins | 20 | [The table](world/01-region-template.md#bosses-and-skill-points) says which |
| Collectibles | 15 | 10 finished sets, and the first 5 links between worlds |
| Class challenges | 15 | One class quest in each of the 11 regions, one trial for each of the 3 branches, one trial for a mix of two |
| Story | 10 | One for each settled world, the throne included |

### What a player has, and when

Somebody who follows the shortest story and does about one class quest per world:

| After | Level | Points | Enough for |
| --- | ---: | ---: | --- |
| Prologue | 4 | 9 | The first technique of two branches |
| Act I | 14 | 27 | The second technique of the main branch, close to the third |
| Act II | 24 | 47 | The third, and a start in a second branch |
| False Heaven | 29 | 56 | Nearly everything in one branch |
| Three courts | 33 | 64 | The final technique, just before the end |
| Everything in the game | 40 | 100 | One full branch, and a second one up to its third technique |

## The tree: 160 points, three branches and a trunk

| Part | Cost | Contents |
| --- | ---: | --- |
| **Trunk** | 10 | Basic training (1), weapon mastery I to III (2, 3, 4) |
| **Each branch** | 50 | Four techniques (3, 7, 12, 18) and ten small nodes of 1 point |

- Mastery III of a class opens its heavier weapon: greatsword, crossbow, spellbook, throwing weapons, spear or totem. This is the README's *Heavy Weapon Mastery III*. Some families offer that weapon instead of the usual one: Somnium and Ossuary have greatswords, Lunaris a totem. The whole trunk is affordable before the first boss of Act I. Lunaris also has a shield in place of a hammer, which needs nothing extra.
- The first technique needs only the trunk's first node. The next three each need the one before, and two, three and five small nodes of their branch. In total they cost 4, 13, 28 and 51 points.
- The final technique is taught in the Empty Throne, by the class quest *Hold This*. The points alone do not open it.
- **Nobody gets two final techniques.** That would take 101 points, and there are 100.
- Redistributing costs a few Last Parts. In Barnaby's bed it is free.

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

## Weapons: type, family, tier

**Type** is how it handles and belongs to a class. **Family** is what it does and belongs to a world. **Tier** is how strong it is and belongs to the act.

| Family | World | In one sentence | Metal or fabric | From bosses | From a puzzle |
| --- | --- | --- | --- | --- | --- |
| **Paradox** | Museum | Do it again, or undo it | Afterbrass | Stopped Minute | Punched Ticket |
| **Genesis** | Workshop | Two seats for the nature of two other worlds | Tacksteel | Master Rivet | Last Part |
| **Solheart** | Buried Sun | Gather heat, let it out | Embersteel | Solar Core | Living Flame |
| **Wayfarer** | Last Migration | Do not stop moving | Treadwool | Milestone | Cutting |
| **Somnium** | Sleeping Kingdom | Every attack leaves a dream of itself | Dreamweave | Wink | Nod |
| **Ossuary** | Bone Orchard | Use what the dead creature could do | Giantiron | Wishbone | Milk Tooth |
| **Lunaris** | Borrowed Moon | Give weight, take weight | Staple iron | Lunar Fragment | True Weight |
| **Vanguard** | Seventh Expedition | Learn from the last hit you took | Proofsteel | Hard Lesson | Common Measure |
| **Seraphic** | False Heaven | Turn harm into light, if you are quick | Bell Metal | Held Breath | Last Note |
| **Sovereign** | Empty Throne | Call on those you have beaten | Gilt Lead | Seal of Office | Thank-you Note |

Ten families in six types are 60 weapons. With the Solheart Greatsword, Dawnecho and a handful of other Genesis recipes the count stays inside the README's 60 to 100. All six weapons of each family are described in section 10 of each world.

### Tiers

| Tier | Opens when | Example damage | What it adds |
| --- | --- | ---: | --- |
| Basic | Start | 6 | |
| Enhanced | The forge is lit | 10 | Paradox and Genesis begin here |
| Rare | Act I | 15 | The family's mechanic |
| Epic | Two Act I worlds settled | 28 | The mechanic can be held or stored |
| Legendary | Two Act II worlds settled | 45 | It also helps a friend |
| Mythic | False Heaven settled | 70 | It changes shape once per fight |
| Ascended | Any ending, alternate futures | 95 | A second look, and one rule broken |

**One recipe for everything:** 2 boss materials, 8 metal or fabric, 1 puzzle material. It makes a new weapon or lifts an old one by one tier. The first win over any boss that drops the material gives enough for one. Upgrading keeps the name, the look and the mechanic.

### How long a fight takes

Health is set from the time a fight should last, so nobody has to guess.

| Enemy | Good hits with gear of the same tier | Alone, about |
| --- | ---: | --- |
| Small | 2 | 3 seconds |
| Normal | 5 | 10 seconds |
| Miniboss | 45 | 1 to 2 minutes |
| Boss | 150 | 4 to 6 minutes |

- Boss health = 150 × the damage of the tier: 2,250 in Act I, 4,200 in Act II, 6,750 in Act III, 10,500 in Act IV. **The game's own limit is 1,024,** so bosses need our own health pool from the first world on, and minibosses from Act II on.
- Each further player adds 60% health, not 100%, and never more damage per hit.
- A normal enemy of the same act takes a fully armoured player down in about eight hits, a boss's heavy blow in three. No single hit kills from full health.
- Gear one tier too low makes a fight about twice as long. Possible, not advised. The forge says so.

### Armour

One set per world in three weights. Any class can wear any weight.

| Weight | Damage taken | Price |
| --- | --- | --- |
| Heavy | 50% | Dodge is short |
| Medium | 62% | None |
| Light | 75% | Techniques come back a quarter faster |

These are for armour of the same tier as the enemy. The game caps armour at 30, so five tiers need our own calculation on top. Set effects come from the world and need three of four pieces.

## Who decides what a number is

| Number | Where it lives | Who changes it |
| --- | --- | --- |
| Damage, health, recipe amounts | Data files of the world | Balancer, without a new build |
| Points, level curve, tree | Data files of the core | Balancer |
| What a technique does | Code in the core, one class per effect | Programmer |
| What a family does | Code in its world | Programmer |

**Checks that run by themselves:** the tree costs 160 and the sources add up to 100. Every technique can be reached. Each tier can be crafted on every allowed route. No fight above is longer than ten minutes for a simple test player with matching gear.

## Test first

1. **One branch, Duelist, from start to finish** in a grey room. If parrying is not fun with Better Combat installed, the class system changes before anything else is built.
2. **One mix.** Duelist and Spellblade.
3. **One fight at the wrong tier.** Is it hard, or only long?
