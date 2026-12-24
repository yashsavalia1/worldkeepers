# World 6, The Dream Kingdom

The plan is `design/worlds/w06_sleeping_kingdom.py`. This page only says how it is built.

- **Two sides.** The land lies twice, the dream 8192 blocks to the east (`mirror`). `SleepingKingdom.cross` moves a player to the same spot on the other side. Pink sky: dream. Dark blue sky: awake.
- **The Dream Lantern** switches on the spot with one click. No room for a person there: red sparks and nothing happens. 15 ticks between two clicks. In the hand it shows with gold dust what is only there on the other side.
- **Buildings** are drawn once and built twice: `two()` and `twice()` make `<id>` and `<id>_dream`, `both()` does it for rooms (`half='dream'`). `p.dream` tells the sides apart. Every chest and heap is marked on one side only.
- **Land.** Every dungeon and small place stands in its own kind of land (`around()`): Lavender Fields, Tall Pines, Hedge Gardens, Mill Meadows, Clock Hills, Pale Wood.
- **The Weaving Mill:** three floors, one lever on each (`mill_lever`, marks `own:lever`). With all three down the sluice before the wheel pool goes away on both sides. Eight old looms on the ground floor.
- **The Clock Tower:** four floors. Half of the stairs stand on one side, half on the other.
- **The Haunted Gatehouse:** iron doors stand open awake, holes in the walls are only there in the dream.
- **The Ghost Crowd and the Sleepless King** (`SleepingKingdomExtra`): for some seconds a second creature stands in the dream (`crowd_apart`, `king_asleep`). Every blow it takes goes on to the real boss. Afterwards everybody in the dream is woken up. The King can only be hurt that way.
- **The Giant Pike and the Clock Keeper** follow to the side where all players of the fight are.
- **People:** `npc:` marks stand on both sides. Percy and Augusta belong to the mill and the farm nearest to the town.
