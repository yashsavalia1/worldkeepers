# World 3, The Workshop

Islands in the sky around a big house full of tools. What the player does here stands in `design/worlds/w03_workshop.py`; this page says how it is built.

## Where everything is

| Place | Built in | Notes |
| --- | --- | --- |
| The Workshop House | `home` in `content/workshop_builds.py` | Safe, about 200 blocks around it no enemies and no natural islands (the Toy Dump reaches 166 blocks out). Forge hall (Huff), big room with kitchen and seven beds (Spare), painting room (Margie), room for machines with a wheel and a small waterfall, bean garden (Bert), jetty with crane (Hal) |
| The three portals | same, `portals()` | Side by side in the west of the lawn: `portal_place`, `portal_place:gate4`, `portal_place:gate5`, each 5 wide and 5 high |
| The Toy Dump | `toy_dump_home` beside the house, `toy_dump` in the land | Twelve heaps (`search`), a toy train to climb, a doll house with the Upside-Down Spear. The one beside the house stands at a fixed place, its bridge ends at x 169 of `home` |
| The Giant's Yard | `yard` | `altar`, `boss:nearly`, three broken machines with their parts, a crane 66 blocks high that one sees from the house |
| The Burning Kiln, the Toy Shelf, the Giant Painting | `content/workshop_rooms.py` | 14, 13 and 14 rooms. The game puts them together, see `tools/rooms.py` |

## The land

Three zones that repeat as patches from about 200 blocks on: `pine_islands` (wood, the Toy Shelf), `rope_islands` (beans, Glue, Good Clay, the Burning Kiln), `paper_islands` (Graphite, the Giant Pencils, the Giant Painting). Tacks, zinc and copper lie in the white rock of every island.

## Good to know

- Who falls into the clouds is put back where they last stood (`Workshop.Rule`), nothing is lost.
- The Toy Shelf stands behind a gap of 14 blocks with nothing below. Its stairs have no ladder: red rings (`workshop:red_ring`) for the Grappling Hook lead from floor to floor. They hang over the floor beside the hole, never over the hole itself, or one drops back down.
- Blue paint (`blue_paint`) makes slow, red paint (`red_paint`) burns, on the floor of the painting as in the fight.
- The machines in the yard work only while the giant is up, once in each fight, and break again after it (`Workshop.repair`, `breakAgain`).
- Night Shift uses blocks of this world: `drawers`, `drafting_table`, `last_parts_jar`, `stew_pot`, `two_cups`, `blueprint_tile`, `chalk_step`, `evening_bell`, `paper_lamp`. They stay although the Workshop no longer needs all of them.
- Gone on 2026-12-24: the seven isles, the Gateway Ring, claimed ground, plots and own rooms with their nine mixins, the Great Crane, the cellar, the Underside, votes, all desks and boards. A server world starts fresh with the new version, nothing is carried over from old rooms.
