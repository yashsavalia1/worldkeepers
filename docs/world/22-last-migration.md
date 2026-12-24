# World 5: The Walking Town

What there is comes from `design/worlds/w05_last_migration.py`, this page says how it is built. Task and namespace `last_migration`.

| Part | Where |
|---|---|
| Land, blocks, creatures, bosses | `content/last_migration.py` |
| Town, Sunken Town, Heel Lake, small places | `content/last_migration_builds.py` |
| Rooms of the Sheepfold and the Wheel Quarry | `content/last_migration_rooms.py` |
| Figures of the people | `content/last_migration_people.py` |
| The town that walks | `worlds/LastMigration.java` |
| Whistle, lift, tent, bridge, herds, the round of the Runaway House | `worlds/LastMigrationExtra.java` |

## The land

Wide plains. Around every Wheel Quarry it is orange (`dry_shelf`, barley and Raw Wheel Iron), around every Sheepfold the grass is high (`long_grass`, Kneeroot), around every Heel Lake it is hilly (`lake_land`). Everything else is `plains`, and 150 blocks around the first stop are `town_fields` without enemies.

By hand and once: the three stops of the town, the Sunken Town (560 north of the start) and the first Lost Luggage Yard with Perrin (250 to the south-west). Everything else repeats on the grid of the dungeons.

## The town

One building, `yonder`: the big beast with the square on her deck, 68 blocks up, and two smaller beasts with a house each. It stands at one of three sites, `yonder`, `yonder_shelf`, `yonder_lake`. The other two carry `yonder_rest`, six footprints.

- Fact `last_migration:goes`: where it wants to be (0, 1, 2). Beating the Giant Sheepdog sets 1, the Giant Worm 2.
- Fact `last_migration:town`: where it is. `LastMigration.here(server)` gives the site.
- First the town is built at the next stop, then players and chests on the deck, the people and the big lamp go over at once, then the old place becomes `yonder_rest`. Three creatures walk off towards the new stop, that is only for the eye.
- One arrives about 80 blocks south of the stair, with a path of lamps to it (`arrival()` in the builds; part of the building, so it walks along).
- Rolf waits at the arrival and stands on the big stair after the first move.
- Signal `last_migration:town` when somebody comes up to the deck.

## The dungeons

- **The Sheepfold:** a hall under the open sky. 13 rooms and the miniboss room with the three round walls.
- **The Wheel Quarry:** a pit with a shaft and no stair (`stairs=None`). The crank (`lift_crank`) asks for the Lift Winch as long as the door below is locked, then the lift runs for everybody. Broken carts are `chest` marks with a look of their own, so they hold the Old Cart Wheels.
- **Heel Lake:** one open building, `spread()` with a `miniboss` mark. The marks `own:lap_0` to `own:lap_19` are the road the Runaway House runs. Eight lost boxes: `chest` marks with a look of their own, they hold the Bed Springs. No `search` marks there, or the springs would lie in the chests only.

## The Giant Walker

Red lines, a stomp with rings, a run, and in the last third falling rocks. No attacks of its own code.
