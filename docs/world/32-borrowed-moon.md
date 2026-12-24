# World 8: The Moon

What there is comes from `design/worlds/w08_borrowed_moon.py`, this page says how it is built. Task and namespace `borrowed_moon`.

| Part | Where |
|---|---|
| Land, blocks, creatures, bosses | `content/borrowed_moon.py` |
| Yellow Town, Tall Office, Standing Sea, Ship Graveyard, Lamp Street, Crack, Grey Fields | `content/borrowed_moon_builds.py` |
| Rooms of the Floating Farm, the Staple Tunnels, the High Harbour and what one sees of them from outside | `content/borrowed_moon_rooms.py` |
| Figures of the people | `content/borrowed_moon_people.py` |
| Light and heavy, Boot Weights, Moon Springs, Lift Stones, the boss attacks | `worlds/BorrowedMoon.java` |
| The place for the Moon Springs next to the inventory | `data/trinkets/slots/springs`, `data/trinkets/entities/moon_springs.json` |

## Light and heavy

`BorrowedMoon.Gait` has all numbers. Light (everybody): jumps 4 blocks, no fall damage. Heavy (Boot Weights on, or sneaking with the Moon Springs): jumps like at home, nothing lifts or pushes. Moon Springs: 9.5 blocks on the Moon, about 3.5 elsewhere. A Heavy Fish Pie (effect `heavy_dinner`, five minutes): nothing lifts, one still jumps high.

- `lift_stone` carries light people 12 blocks up, `wind_stone` 72. White dust shows both.
- The climb to the High Harbour: decks 8 and 16 blocks over the beach, the pier 25. Every step is more than two jumps without springs.

## The land

Grey hills. Around every dungeon and small place the land changes with it (`around`). `standing_water` is the skin of the sea: nobody can break it, behind it lies water. One fishes in the strip of open water at its foot.

By hand and once: Yellow Town, the Tall Office 112 north of it (a site of its own, not safe), the first Standing Sea with Ster and the first Ship Graveyard. Everything else repeats.

## The dungeons

- **Floating Farm:** `depth=30`, carried by `farm_lump`. Two of the four chains can be walked.
- **Staple Tunnels:** underground, the Staple Puller opens the first door.
- **High Harbour:** `depth=25`, carried by `sea_block`.

## The bosses

- Giant Rooster: whoever is heavy while he crows leaves him out of breath for four seconds.
- Big Stapler: a jump frees stapled feet.
- Old Whale: while she hangs still, a touch or a click in the air pulls one anchor. The fourth ends it.
- Moon Thief: `red_cord` blocks stun her, each works once, all are fresh again 15 seconds after the fifth.
