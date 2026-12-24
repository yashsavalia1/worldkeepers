# What Comes Along

Four kinds of visit to a save: a raid on Firstmark, the Nearly Fair, hunts, and one rare weather per settled world. Code: `events/`, content: `content/events.py`, `events_fair.py`, `events_weather.py`.

## The rules, kept in one place (`EventsSystem`)

- One at a time. `events:now` says which: none, raid_soon, raid, fair, hunt, weather.
- Nothing comes, no hunt starts and the hour does not even run before the first boss is beaten (`museum:gate=open`, `early`). Whoever died in the last five minutes is left alone too (`fell`).
- `fresh(player)`: before a player's own first boss no crier, slip, parcel, letter or journal page reaches them, and the travellers stay away. `turn(player)`: parcels and letters share one queue, ten minutes of play apart, never in a fight, a talk or a visit.
- Nothing comes while everybody online is in their first hour of play, while somebody is in a talk, near a fighting boss, in the Empty Throne or the Night Shift, or during the Blank Night (`busy`).
- The clock only runs while somebody is online. Everything lives in the save as `worldkeepers_events`.
- Every visit can be sent away without loss: by Effie Loud, the slip, or Mam Tarbuck. The switch is J, wheel, Visitors (`worldkeepers:events` = off).
- After one has ended, nothing else begins for ten minutes. Pauses in play time: raid 3 hours, fair 2, weather 2. A hunt only begins when somebody takes it from the board.
- The journal page comes from `Happening.page` through `Quests.ALSO`.

## Nothing is left behind

- `Stage` marks everything put into the world with the tag `wk_event`. What no running event knows is discarded as soon as it loads. A thing that is saved away with its chunk is forgotten, and its event puts up a new one.
- `Paint` shows trodden ground and lamp light. The world never changes: only the players' games are told, and told the truth again afterwards. Whole blocks may only be painted as whole blocks, or walkers are pulled back.
- Players' buildings, pets and people are never touched. The fair waves away grazers that belong to nobody, on their own feet.

## Raid

Nine sacks before three doors, 3 to 5 waves by act, one to six raiders in each, by act, wave, players and difficulty, a miniboss of the raiding world last. Raiders come from Firstmark's bandits or from any settled world. Thieves run for a gate and drop the sack when hit hard, or at the bell. Barricades, night lamps and cake hold them up and are not used up. Leaders who kneel instead of dying count as beaten. Raiders beyond the reach of every player are moved along at a walk, or a wave would never end. Some neighbours fight, others sit under a crate. Result in `events:raid`: all, held, mostly, lost.

## The Nearly Fair

Half an hour outside Firstmark, every third time at Nethercote first, if somebody is near enough. The place is the flattest dry one of about a hundred. Only loaded ground counts, so the search never stops a server; without any it tries again a minute later. Six stallkeepers, eight guests, four games (`FairGames`, judged on the server from seed and input). It stands only while somebody is near.

## Hunts

Eight names, one per settled world. Witness, three marks, den, about 200 paces along a road and away from it at the end. The den needs dry and level ground (`Hunt.dry`). If sixty tries find none, the hunt does not begin and Effie says so. Prints are drawn by each client (`Prints`). Signature moves: attacks of the mob `events:signatures`, in the order of `Hunt.BEASTS`.

## Rare weather

A sign, then three to five minutes. Look: `WeatherClient` and the two light mixins. Each has one thing to catch and one oddity. "No camera shake" also stops pushing and lifting.

## Tests and pictures

`python3 check test Events Weather Fair`. A test removes players that earlier tests forgot, because `busy` rightly waits for them. Pictures: scenes fair_*, weather_*, raid_wave, hunt_den, hunt_trail (`QaEvents`).
