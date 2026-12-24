# The Sky City

World 10. What counts is the plan: `design/worlds/w10_false_heaven.py`. This page says how it is built.

A high plain with cliffs. In the middle a round hole with clouds on its floor, and over them floats a rock with a white and gold town on it.

| Land | Lies around | What it does |
| --- | --- | --- |
| The City Lawns | the town, once | quiet, Still Lambs, boulders with Bell Metal |
| The Garden Land | the White Gardens, the Wishing Fountain, the Sewing House | Topiary Lions, Sky Berries |
| The Party Lawns | the Banquet Hall | hounds and guests |
| The Golden Fields | the Gold Vault | Warders, Halos |
| The Windy Cliffs | the Broken Stairs, the Bell Tower | Cherubs, Fallers, Sky Gold in the rock |
| The Sky Lawns | everything between | |

- **Clouds:** `cloud` is soft, nobody gets hurt on it. `storm_cloud` lies at the bottom of every hole: it throws a player back up to the last firm ground and takes about a seventh of the health.
- **Loose stones:** they crack for half a second, fall, and are back after ten seconds. With the Angel Armor at level 2 they hold.
- **Wind:** a mark `own:wind` on a block `wind_ribbon`. It blows where the ribbon points to, 8 blocks wide, three seconds on and three off. Not for anybody in the Angel Armor or beside a lit lamp.
- **Traps:** marks `own:cake`, `own:stamp`, `own:bell`. A ring, a second later the thing itself.
- **Warders** shut all doors of their room in a dungeon. At half their health the lantern breaks and the doors open. After 30 seconds they open by themselves.
- **The Sewing House:** seven things to search on three floors, the eighth in the attic. The way there: door in the north wall of the top floor, ladder, roof, window.
- **The Bell Tower** floats 52 blocks over the ground (`depth=52`, `under='bell_cloud'` in tools/rooms.py). Its lamp stands below on the ground.
- **The Bell Keeper** stands on the top one of three floors. At two thirds and at one third of his health the floor under him breaks. The marble stair on the north side never does, so everybody finds the fight. While he sleeps or when he is gone the floors are whole again. He goes home after the fight and is back the next day, because the bells are his job.
- **The Party Host:** his guests stand up again until somebody hits him with his glass raised. **The Vault Keeper** is stuck for two seconds after every stamp. **The Sky Queen** drops her arms after four hits and two more for every player.

All of it is in `worlds/FalseHeaven.java`.

Gone: hits that wait for a bell, the handbell, the hands under the city, the Great Bell and its vote, the Falling Quarter, the ball game, the House of Audit's papers, the Peacock, the Hand, the Seamstress, the Loose Clapper and everybody who only stood there for them.
