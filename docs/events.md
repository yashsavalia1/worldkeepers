# Raids, hunts, the fair and rare weather

Four things that come along by themselves. Code: `events/`, content: `content/events.py`, `events_fair.py`, `events_weather.py`.

## The rules, kept in one place (`EventsSystem`)

- One at a time. `events:now` says which: none, raid_soon, raid, fair, hunt, weather.
- Nothing comes before somebody has reached the museum (`early`), and not to a player before their first boss (`fresh`). Whoever died in the last five minutes is left alone (`fell`).
- Nothing comes while everybody online is in their first hour of play, while somebody is in a talk, near a fighting boss, in the Royal Palace or in the Night Shift (`busy`).
- The clock only runs while somebody is online. Everything lives in the save as `worldkeepers_events`.
- No questions and no papers. One line in the chat says what, where and what one gets, the journal page (`Happening.page`, through `Quests.ALSO`) shows the way. Who does not want to go does nothing and loses nothing. Mam Tarbuck sends the fair away. The switch for all of it is J, wheel, Visitors (`worldkeepers:events` = off).
- After one has ended, nothing else begins for ten minutes. Pauses in play time: raid 3 hours, hunt, fair and weather 2.
- `turn(player)`: parcels and letters share one queue, ten minutes of play apart, never in a fight, a talk or an event.

## Pay

`Goods.pay`: what the plan gives for beating a miniboss of that world once more, marks (`Income`, `mini_again`) and materials (`spoils`). A raid pays by the sacks that are left. Nothing else, no gear.

## Nothing is left behind

- `Stage` marks everything put into the world with the tag `wk_event`. What no running event knows is discarded as soon as it loads. A thing that is saved away with its chunk is forgotten, and its event puts up a new one.
- `Paint` shows trodden ground and lamp light. The world never changes: only the players' games are told, and told the truth again afterwards. Whole blocks may only be painted as whole blocks, or walkers are pulled back.

## Raid

In the eight worlds of `Raid.PARTIES`, a short walk from somebody who is out in the country: open, dry ground with three ways of 36 blocks to it, never near a town, a dungeon or a boss. Nine sacks lie there. It begins when somebody is within 24 blocks. Three waves, more thieves with more players, a miniboss of that world with the last one. Thieves run away with a sack and drop it when hit hard. A cake holds each of them up once. All of them are as strong as in their own world, drop nothing and count for no dungeon (`guest`). Raiders beyond the reach of every player are moved along at a walk, or a wave would never end.

## Hunt

One giant beast for each of the same worlds (`Hunt.BEASTS`): an ordinary creature, bigger, as an elite and with a move of its own (`events:signatures`, in the same order). Footprints begin near a player, along a road if one is near, otherwise straight through the country. Three places with a "?", then the den, about 200 paces in all. None of them lies in a town or a dungeon, and the den needs dry and level ground (`Hunt.dry`). Prints are drawn by each client (`Prints`). The first win gives a trophy, a block that helps once a day.

## The fair

Half an hour outside Firstmark Town, on the flattest dry place around it that is loaded. Without one it tries again a minute later. Six stallkeepers, eight guests, four games (`FairGames`, judged on the server from seed and input). It stands only while somebody is near.

## Rare weather

In eight worlds, only where somebody is. A sign, then three to five minutes. Look: `WeatherClient` and the two light mixins. Each has one thing to catch and one oddity. "No camera shake" also stops pushing and lifting.

## Tests and pictures

`EventsTests`, `WeatherTests`, `FairTests`. `everyNameIsInTheGame` reads the compiled classes of the events and the Night Shift and their generated content, and fails for every creature, thing or place that is not in the game. `everyCreatureCanBeBeaten` calls each creature of the raids and hunts once. Pictures: scenes fair_*, weather_*, raid_wave, hunt_den, hunt_trail (`QaEvents`).
