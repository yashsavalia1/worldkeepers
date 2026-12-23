# Moving: glider, hook, mounts, dodging

Code: `ride/` (server), `client/ride/` (client), mixins `Ride*` in the skills mixin configs. Bodies and items: `content/worldkeepers.py`.

## What a player can do

| Move | How | Since |
|---|---|---|
| Dodge roll | Left Alt, or left, back or right twice. Untouchable for 8 ticks plus the line's delay. Once more in the air. Takes any fall. | start |
| Slide | Sprint, then sneak. Faster downhill, jump out of it for a long jump. | start |
| Wall jump | Jump at a wall, jump again. Not twice on the same wall. | start |
| Ledge | Fall along a wall and hold forward. Forward or Jump climbs up, sneak lets go. | start |
| Paper glider | Jump in the air. Look down for speed, up to spend it. Jump again flaps, sneak folds. Warm air (fire, lava, embers, the Range) lifts. | level 3, or any world of Act I, or craft |
| Hook on a line | Y. Tap: it pulls. Hold: you swing, let go at the right moment. Light enemies come to you, for heavy ones you go there. | first world of Act I, level 10, or craft |
| Mount | N whistles, hold N to choose animal and colour. Left alone for 45 seconds or 64 blocks behind, it goes home; N brings it back. | when its world is settled, whichever way |

With "Press, do not hold" in the options, hook, mount and ability keys count as held from one press to the next.

Keys are in the controls screen under "Worldkeepers" and also come from controllers, because everything reads the player's input and not the keyboard.

Where they come from: Tolly Rule folds the glider from a map of a road that is gone. It falls shut for everybody who cannot finish things. The silk is caravan awning from Lower Lamps, the storm canvas is Hob Five's old nets. Cutter's Row makes the hook, for boarding a house that does not stop. Marta Hask teaches the roll, with horseshoes, and the first lesson of every class.

Gliders: paper (1 flap), silk (2 flaps, two settled worlds or a Silk Canvas), storm (3 flaps, five settled worlds or a Storm Canvas). The numbers are in `Physics.WING`. A dive never buys back its whole height, only warm air does.

## Mounts

| Id | World | Its move |
|---|---|---|
| goose | Overworld, `overworld:road` | Runs on water, honk scares |
| stove | buried_sun | Charges through enemies, sets them alight, lifts gliders |
| snail | last_migration | Awning: glides down cliffs |
| bed | sleeping_kingdom | Bounces, each one further |
| centipede | bone_orchard | Walks up walls, four seats |
| hare | borrowed_moon | Charged jump up to twenty blocks |
| seven | seventh_expedition | Rolls up into a ball, bowling |
| moth | false_heaven | Flies twelve seconds |
| seat | empty_throne | Carpet over nothing for five seconds |

Each is somebody's, and that person lets it go once the world is settled, with a note round its neck (`Kind.keeper`, `trade`, `note`): Peg Ansel (goose), Oda Brenn (stove), Old Perrin (snail), Mabel Lamb (bed), Barley Tunn (centipede), Pim None (hare), H. Arkell (seven), Hopestill Wray (moth), Harold Penny (seat).

They never die. Six blows and they go home for a minute. They also go home when a boss is near, on logout, death and world change. They cannot hurt bosses, pets or people. Friends sit behind the owner.

## Where each is the best way

Heights are above the foot of the building, distances from the arrival stone, both read from the generated worlds. A paper glider goes about 5 blocks for each it sinks, silk and storm further.

| World | Glider | Mount |
|---|---|---|
| Overworld | From Firstmark's highest roof (162) to the Toll Bridge (520 out) | Goose over the river at the Reed Crossing |
| Workshop | Between the isles, about 200 apart, nothing below | None of its own |
| Buried Sun | Down the shaft of Stoke, up again over the sunstream and the geysers | Range through the mines, and as warm air for others |
| Last Migration | From Yonder's porches (120) | House Guest down the slate of the Shoulder |
| Sleeping Kingdom | Over the Four Chimneys (872 out) up to the Castles in the Air (960), and from the Viaduct | Four-Poster over roofs |
| Bone Orchard | Lantern Head (110) and the Holding | Hundredweight up the ribs of Marl and out of the Split |
| Borrowed Moon | Along the cut edges of the districts, falls slowly | Tide Hare from district to district |
| Seventh Expedition | From the Coupling (168) and Homefire (119) | Number Seven down the Spoil |
| False Heaven | From Everwell over the cloud sea, from warm chimney to warm chimney | Choir Moth to the islands |
| Empty Throne | From the Throne (236) into every court | Vacant Seat across the gaps of the Court of Roads |
| Museum, Night Shift | Lighthouse and Rotunda outdoors, nothing in the rooms | None, too narrow indoors |

## How it works

- The player's own client moves the body at once (`Motion`, called from `Player.travel`) and tells the server with `RideNet.Do`. The server checks what is allowed, gives the safe moment, the sounds and signals for others, and sends `RideNet.Pose` around. So 100 ms are not felt.
- `MountDrive` does the same for the animals, one block per animal.
- Known on both sides: `Keeper.local.getCompound("ride")` with `glider` 0 to 3, `hook` 0 or 1, `mounts`, `mount`, `tint`.

## For other parts

- `Ride.jumps(player)`: does a passenger hold Jump. `Ride.lock(player, true)`: sneaking does not dismount. Call it after the player sits; it ends with the ride.
- `Ride.mode(player)`, on the client `RideClient.mode()` and `mounted()`.
- Signals: `ride:dodge slide walljump ledge glide updraft hook mount move`, `ride:learned:glider glider2 glider3 hook <mount>`.
- Hot blocks for updrafts: lava, fire, magma, lit campfires and furnaces, and own blocks with ember, vent, steam, furnace, brazier, heat or similar in the id (`Ride.hot`).

## Techniques made stronger

bloodlust (whirl), frenzy (heals), executioner (stuns the others), long_breath (pierces), hang_time (bursts), kick_off (walls), snare (pulls in), lure (explodes, stuns), circle (takes fire, water or copper from the ground), conduct (whole puddle), unbroken (hits feed the word, nobody pushes a reader off the page), step_over (strikes around), afterwards (copy bursts), pin (walls), fan (five), brace (gives it back), crack (aftershocks), reach (sweeps), relay (live wire), places (bang), that_one (next target by itself).

Healing that comes by itself (all `heal` and `absorb` nodes, Frenzy, the player's own totems, Places) goes through `Fight.mend`. With a very big enemy (`Blows.huge`: bosses, minibosses, more than 25 blows) awake within 48 blocks all of it together is a heart at first, then three health a minute. Healing others is never cut. Frenzy heals at most once a second.

`SkillTests.alone` lets all 18 branches fight alone at level 20, standing still, against four enemies and a big one, and prints time, lowest health and how far the player was pushed. `WK_ALONE=mage/reader python3 check test Skill` measures one branch eighteen times.
