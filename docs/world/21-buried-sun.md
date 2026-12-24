# The Buried Sun

World 4. What counts is the plan: `design/worlds/w04_buried_sun.py`. This page says how it is built.

A huge cave with one city in it. One small sun hangs from the roof on a chain. A river of light runs through the whole cave.

| Land | Lies around | What it does |
| --- | --- | --- |
| Stoke, the Warm City | the arrival, once | safe |
| The Pale Forest | the Locked Library, white groves | nothing, it is the land between everything |
| The Light River | the bends of the river | Wick Eels |
| The Slag Fields | the Royal Mines, lakes of slag | hot beside open slag |
| The Ice Edge | the King's Stair, the Winter Garden, cliffs with Frost Quartz | cold everywhere but beside a fire |

- **The air:** eight seconds in the cold or four beside slag, then it hurts, one heart every two seconds. The set does not help, only Sunwort Soup (five minutes, ten with the armor at level 3), the Sun Lantern anywhere in the bag, or a lit waystation. `worlds/BuriedSun.java`.
- **The Sun Lantern:** a click pushes enemies back, melts the ice door before the Frozen King and stops him or the Sunkeeper for a second and a half (WkMob.stagger allows bosses no more). Ten seconds between clicks, twenty between two stops of the same boss.
- **The city:** lift with Oda and Wim, market, Ruth's forge in the east, Marn's inn in the west, Tam's reading room, the workshop with the pipes. Marks `spot_drain` and `spot_spout` are the two empty spots, they show what belongs there until it stands there.
- **The Royal Mines:** three tunnels with eight carts and three guard rooms are in every mine, 14 things to search in all.
- **The way to the temple:** the building `long_chain` hangs under the roof from the city to the south.
- **The Sunkeeper's floor** has four rings, 9 blocks wide each. `rings` in the class and `temple` in the builds must agree.

Gone: the heat gauge, Vent, cups and flasks, the train, the slide, the ride out of the mines, the First Furnace, the Tap, the eel in the pipes, the vote about the egg and everybody who only stood there for it.
