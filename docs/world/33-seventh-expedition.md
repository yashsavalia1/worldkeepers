# World 9: The Battlefield

What there is comes from `design/worlds/w09_seventh_expedition.py`, this page says how it is built. Task and namespace `seventh_expedition`.

| Part | Where |
|---|---|
| Land, blocks, creatures, bosses | `content/seventh_expedition.py` |
| Town, Machine Hall, army camps, No Man's Land, farm, trench, small things | `content/seventh_expedition_builds.py` |
| Rooms and entrances of the Training Fort, the Crane Yard, the Rope Fort | `content/seventh_expedition_rooms.py` |
| Figures of the people | `content/seventh_expedition_people.py` |
| Bosses, frogs, hedges, Training Dummy, hot Mixer | `worlds/SeventhExpedition.java` |
| Cannons, Shield Banner, War Dog Horn, Powder Keg, hanging loads | `worlds/SeventhExpeditionExtra.java` |

## The land

In the middle stands the Machine Hall. The six army camps are ONE building with a hole in the middle (`army_camps`, 377 wide), laid over the same spot. The White Flag Camp is 262 blocks south, a road leads from it to the hall. Up to 235 blocks from the hall lies the Machine Field. Further out every dungeon and place stands in its own kind of land: `no_mans_land` (Battle Sulfur), `farm_land`, `wet_land`, `parade` (Training Fort), `scrap_land` (Crane Yard), `rope_hills` (Rope Fort). Everything else is `white_hills`, the default. No big ring before the `around()` zones, or the dungeons lose their land.

By hand near the middle: the first No Man's Land, Army Farm and Flooded Trench. All of them repeat on the grid too, the army camps as `army_camps_far` around a small wreck, No Man's Land as `no_mans_land_far` with four wrecks (nothing on the grid may be wider than 145). `army_camps_far` is 111 wide and comes last in the `spread()` line on purpose: larger or earlier it pushes the other places into the wrong land.

## What moves

- **Cannons:** the marks `own:path_from`, `own:path_to` and `own:gun_0` to `3` in `rope_fort_path`. A ball flies 46 ticks, the red ring shows for the last 16, with War Armor 4 from the start. Safe: any hole two deep (`GearSystem.sheltered`), the banner, a lit lamp. They stop when Captain Hask is beaten.
- **Shield Banner:** 20 seconds for everybody within 5 blocks, then 20 of rest. Works in every world against arrows and explosions.
- **Powder Keg:** a key, never used up. Three seconds, then the gate of the Crane Yard is gone. A click on the gate itself opens it as well.
- **Loads:** room `high_wall`, marks `own:load_a_0`, `own:load_b_0` and the same with 1. Whoever steps on is taken along and set down on the other side.
- **War Dog Horn:** two dogs for a minute, three with the flag `seventh_expedition:three_dogs`.

## The War Machine

DUCK and JUMP, and a pipe that hisses: its wheel (`own:wheel_0` to `8`) glows, whoever clicks it within 70 ticks shuts the pipe and the machine stands still.
