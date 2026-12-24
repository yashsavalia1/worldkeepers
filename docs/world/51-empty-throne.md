# The Royal Palace

World 11, the last one. What counts is the plan: `design/worlds/w11_empty_throne.py`. This page says how it is built.

A huge palace under the stars. In the middle stand the town at the gate, the garden and the giant throne, by hand and once. Everything else comes again and again.

| Land | Lies around | What it does |
| --- | --- | --- |
| The Palace Garden | town and throne, 185 blocks | geese, Dock Leaves, the pond with both fish |
| The Cold Hills | the Court of Sky | snow, rocks with Royal Gold Ore |
| The Dark Valley | the Court of Night and hollows full of Night Poppies | Empty Cloaks, Walking Chandeliers |
| The Paper Land | white hills with Rough Rubies | Drawing Hands, Swappers |
| The Old Roads | the Court of Roads and the Coach House | signposts, doors that stand alone |
| The Palace Hills | everything between, the Puppet Theatre | rocks with Royal Gold Ore |

- **The three courts** are halls with a roof (`empty_throne_rooms.py`), 13 to 14 kinds of rooms each. When the rulers are beaten, all windows of that court light up, slice by slice.
- **Court of Sky:** after 20 seconds in the cold it hurts. A click lights a fireplace for a minute and a half, 5 blocks around it are warm. The Frost Queen puts fires out.
- **Court of Roads:** over every place for a door hangs a lamp. It burns when there is a way through. Behind a red curtain is nothing.
- **Court of Night:** six seconds with a block light below 6 and one falls asleep for three seconds. In the hall of the rulers only the eight lamps on the stands count, 10 blocks each.
- **Palace Soup** stops cold and sleep in the courts for ten minutes, and slowness too. A court whose rulers one has beaten does nothing any more.
- **Helper Bell:** the last miniboss this player has beaten (kept in `Keeper`, sub `empty_throne`, `helper`), 20 seconds of help, a minute of rest.
- **The Puppet Theatre:** the costumes hang in the dressing room and on the balconies, both can be reached from the foyer without waking the Great Puppet. His room is hall and stage, two marks `own:arena`. The Coach House has the same: stable with six coaches, the Empty Coach stays in the yard.
- **The Chalk King** draws three pairs of old final bosses. He can be hurt while he draws (7 seconds) and after the third pair, not while a copy stands. Not copied, because they need their own world: osbert, hale, regulator, attendant. `worlds/EmptyThroneExtra.java`.
- **The Throne of All Worlds** can stand on the red floor beside the fountain, or at home.

Gone: the cord with its knots, the queue of 211 people, petitions, votes and four endings, Lisle, the Dead Letter Office, the Relief Yard, the race up the stairs, the galleries inside the great throne.
