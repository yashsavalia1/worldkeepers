# Sounds

`Sounds.get("sfx.bonk")` gives the event `worldkeepers:sfx.bonk`. In content: `sound:sfx.bonk`. This page and `sounds.json` are written by `tools/audio/audio.py`; events are registered from the JSON, so a new sound needs no Java.

- **Hit = weight + material.** Play `sfx.hit_light`, `sfx.hit` or `sfx.hit_heavy` together with one material. By creature voice: growl squeak bird → `hit_soft`, bug → `hit_bone`, metal bell → `hit_metal`, stone → `hit_stone`, wood → `hit_wood`, paper → `hit_paper`, ghost → `hit_ghost`. `sfx.hit_crit` goes on top.
- **Warnings** have one shape at three pitches: `warn_low` slow and heavy, `warn` normal, `warn_high` fast. `warn_no_block` can only be dodged. Play one at the start of every wind-up.
- **Creatures:** `voice.<kind>.idle|hurt|death`. Kinds: growl squeak metal paper bell stone wood ghost bird bug. Pitch 0.6 to 1.6 for size.
- **Talk:** `voice.talk_1` (deep) to `voice.talk_4` (small). One call every 2 to 3 letters or 90 ms, pitch = the person's `voice` ± 0.08.
- **Music** is `music.<world>` and loops cleanly. For fights write `music='boss_<ns>'`, `'miniboss'`, `'court'`, `'first_draft'`, `'boss_blank'` (the secret superboss); `music.night_shift` is the endless mode. **Ambience** is `ambient.<world>`, 16 s, loops, meant for volume 0.3 to 1.
- **The main theme** opens with the hum, G E D A B D, on the title screen. Every piece quotes it in its own colours and none plays the last note, C, except `music.ending_complete`. `sfx.hum_1` to `_7` and `sfx.hum_bell_1` to `_7` are the single notes for puzzles.
- Variants are picked at random by the game. Add pitch 0.95 to 1.05 for repeated hits. Loudness is already balanced: start with volume 1.
- Sounds marked with a distance are heard that far; all others 16 blocks.


## Music

| Event | What |
| --- | --- |
| `music.title` | title screen: the main theme. Felt piano alone, then cello, strings and horns, and a hum that stops one note short |
| `music.firstmark` | Firstmark: fiddle, wooden flute, lute, hand drum. The children's skipping tune, they jump out before the last note |
| `music.museum` | Museum of Tomorrow: felt piano, toy piano, clocks that do not agree and strike the hum in the wrong order |
| `music.workshop` | Worldsmith's workshop: dulcimer, thumb piano, tools in time. Every section knows one or two more notes of the hum |
| `music.buried_sun` | The Buried Sun: contrabassoon, harmonium, low brass, anvil, furnace percussion over a slow heartbeat |
| `music.last_migration` | The Last Migration: hand drum with the rhythm of the hum, steppe lute, squeezebox, harness bells, whistling |
| `music.sleeping_kingdom` | The Sleeping Kingdom: music box and muted strings. A lullaby of six notes, once with half of them missing |
| `music.bone_orchard` | The Bone Orchard: bowed psaltery, contrabass, wooden flute, rain on hide drums, wind through six of seven ribs, old people humming |
| `music.borrowed_moon` | The Borrowed Moon: accordion waltz, glockenspiel, glass harmonica, a typewriter for a drum, a ship's horn |
| `music.seventh_expedition` | The Seventh Expedition: six anthems over one snare. All six are one tune, each with another wrong note, until all six bands play at once |
| `music.false_heaven` | The False Heaven: glass harmonica and a choir that never breathes, until the street bells have rung |
| `music.empty_throne` | The Empty Throne: spinet and string quartet that keep stopping to listen, call bells in the wrong order |
| `music.ending_inherit` | ending 1, you take the chair: one person hums alone and the cord keeps ringing |
| `music.ending_release` | ending 2, everything goes to seed: eight very deep voices, harp, flute, and a bird that nobody knows |
| `music.ending_destroy` | ending 3, ten lamps drift apart: ten voices hum at ten speeds and none gets home |
| `music.ending_complete` | ending 4, everyone keeps it together: each world gives one note, then the whole theme at full size, with its last note |
| `music.boss` | fights with bosses: running strings, drums, brass |
| `music.boss_big` | the big bosses at the end of a world: organ, choir, drums in three and three and two |
| `music.final` | the last fight: a waltz between minor and major that falls silent when somebody hums on the stairs |
| `music.boss_blank` | the secret superboss: seven beats to the bar, pencils, the theme backwards, and a page with nothing on it but a music box |
| `music.night_shift` | the endless mode: the museum after closing. A boiler, a clock and a toy piano that do not stop, and the theme with its sleeves rolled up |
| `music.boss_firstmark` | bosses of Firstmark: a fight that still wants to be a dance. Fiddle, lute, drums and a road that will not hold still |
| `music.boss_museum` | bosses of the Museum: five beats to the bar and three clocks. Toy piano, low strings, the alarm that was always going to ring |
| `music.boss_workshop` | bosses of the Workshop: a machine in sevens that counts to five and starts again. Marimba, dulcimer, anvils, low brass |
| `music.boss_buried_sun` | bosses of the Buried Sun: slow, hot and very heavy. Low brass over a heart, anvils, a furnace that breathes in fours |
| `music.boss_last_migration` | bosses of the Last Migration: a gallop. Steppe lute, fiddle, whistling, big frame drums, never looking back |
| `music.boss_sleeping_kingdom` | bosses of the Sleeping Kingdom: the lullaby at three times its speed. A music box that nobody can stop, tremolo, a waltz with teeth |
| `music.boss_bone_orchard` | bosses of the Bone Orchard: hide drums in six, eight giant voices, contrabass, a bone flute that has had enough |
| `music.boss_borrowed_moon` | bosses of the Borrowed Moon: a dance that stalks you, and a typewriter. Accordion, sharp strings, a ship's horn that means it |
| `music.boss_seventh_expedition` | bosses of the Seventh Expedition: six bands charge at once, each in its own key, and one drum line holds them together |
| `music.boss_false_heaven` | bosses of the False Heaven: an organ that runs, a choir that has stopped smiling, street bells |
| `music.boss_empty_throne` | fights in the Empty Throne: a spinet at a run, a string quartet that has stopped listening, horns in the corridor |
| `music.miniboss` | minibosses: short, quick and a little cheeky. Pizzicato, bassoon, rims, then everybody |
| `music.court` | the six rulers: a stately ground bass that two people carry between them. Each melody works alone, both together work better |
| `music.first_draft` | the First Draft: the last fight of the game. The theme with the light out, then at full size, and for eight bars in the light |

## When they play

Silent client: the real client with the master volume at 0 and a listener that logs every sound it would start, with its file. It went through all worlds and every boss and miniboss on 2026-12-22. No fight had a second piece underneath (mixin `OneMusic`).

| Track | When | Where in the code | Tested |
| --- | --- | --- | --- |
| `music.title` | title screen, credits | `WkTitle`, `CreditsScreen` | title: silent client; credits: read in the code |
| `music.<world>` | in that world, one to four minutes of quiet between two rounds; Firstmark within 500 blocks of the first Mark | `Score.here` | silent client |
| `ambient.<world>` | always in that world, silent during fights | `Score.tick` | silent client |
| `music.boss_<world>` | every boss of that world, also the encore; `boss_last_migration` also on the drive | `Fight.watch`, `LastMigrationExtra` | silent client |
| `music.miniboss` | every miniboss; the game picks one of four pieces: miniboss, boss, boss_big, final | `Fight.watch` | silent client |
| `music.court` | the six rulers of the Empty Throne; picks court or boss_empty_throne | `Fight.watch` | silent client |
| `music.first_draft` | the finale | `Fight.watch` | silent client |
| `music.ending_*` | the four endings | `EmptyThrone`, `music(tick, name)` | each piece: silent client; the scenes: read in the code |
| `music.night_shift` | a shift, from clocking on | `NightShift`, after a fight `Score` | read in the code |
| `music.boss`, `music.boss_blank` | the Supervisor and Lost Property; the Blank Page | `Fight.watch` | silent client |
| `music.boss_firstmark` | the raid on Firstmark, from the horn to the last sack; the leader brings `music.miniboss` | `Raid`, `TuneBar` | read in the code |
| `music.miniboss` | a hunted beast, while its bar is on | `Hunt`, `TuneBar` | read in the code |
| `ambient.<world>` | rare weather: the same air a fourth higher, on top of the normal one | `Weather` | read in the code |
| `sfx.nightfall` | dusk, as soon as no piece is on | `Score.tick` | silent client |
| `sfx.place` | a place is seen for the first time; `sfx.map_ping` if a piece is on | `Score.discovered` | silent client |
| `sfx.boss_wake`, `sfx.encore`, `sfx.boss_phase`, `sfx.boss_down`, `sfx.victory` | the course of a fight | `Fight` | boss_wake, victory: silent client; the others: read in the code |
| `sfx.relic`, `sfx.elite`, `sfx.feat`, `sfx.level_up`, `sfx.near_death` | first time a relic is held, an elite stands near, a feat, a record, below a quarter of health | `Relic`, `Elite`, `Hud` | read in the code |

## Hits and fighting

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.hit_light` | weight layer: small weapon, daggers, thrown things |  |
| `sfx.hit` | weight layer: a normal good hit |  |
| `sfx.hit_heavy` | weight layer: hammer, finisher, combo end |  |
| `sfx.hit_crit` | layer on top for a critical or a weak spot |  |
| `sfx.hit_soft` | material: flesh, felt, wool |  |
| `sfx.hit_metal` | material: metal, plate, pipes |  |
| `sfx.hit_stone` | material: stone, brick, chalk |  |
| `sfx.hit_wood` | material: wood, furniture, crates |  |
| `sfx.hit_paper` | material: paper, books, card |  |
| `sfx.hit_bone` | material: bone, shell, crystal |  |
| `sfx.hit_ghost` | material: ghosts, light, dreams |  |
| `sfx.swing_light` | swing of a light weapon |  |
| `sfx.swing` | swing of a sword |  |
| `sfx.swing_heavy` | swing of a hammer or greatsword |  |
| `sfx.block` | a hit caught on the guard |  |
| `sfx.block_break` | the guard gives way | Guard breaks |
| `sfx.parry` | perfect block. Bright clean ring: the first two notes of the hum | Parry |
| `sfx.dodge` | sidestep, roll |  |
| `sfx.dash` | dash technique, long leap |  |
| `sfx.slam` | ground slam, 32 blocks |  |
| `sfx.shockwave` | the ring that runs out from a slam |  |
| `sfx.bolt` | magic bolt leaves the hand |  |
| `sfx.bolt_hit` | magic bolt lands |  |
| `sfx.charge` | winding up a big attack, 1.5 s, ends at its peak |  |
| `sfx.charge_full` | fully charged, let go now |  |
| `sfx.burst` | big burst, ultimate, 32 blocks |  |
| `sfx.explode` | bomb, barrel, exploding creature, 32 blocks |  |
| `sfx.heal` | healing, potion, rest |  |
| `sfx.shield_up` | ward, absorb, armour effect starts |  |
| `sfx.freeze` | frozen, time stopped, turned to paper |  |
| `sfx.shatter` | ice, glass or crystal breaks |  |
| `sfx.zap` | lightning, sparks, short circuit |  |
| `sfx.fire` | flame spray, ignition |  |
| `sfx.steam` | steam, valve lets go |  |
| `sfx.beam` | a beam that burns, loops |  |
| `sfx.push` | gust, shove, everything flies away |  |
| `sfx.pull` | everything is dragged inwards |  |
| `sfx.grab` | caught, held, pinned |  |
| `sfx.blink` | teleport, a creature is suddenly elsewhere |  |
| `sfx.summon` | helpers rise out of the ground |  |
| `sfx.dark` | the light goes out | The light goes out |
| `sfx.hurt` | the player is hit |  |
| `sfx.low_health` | own heartbeat when nearly down, loops | Your heart pounds |
| `sfx.ready` | a technique is ready again |  |
| `sfx.deny` | not now, not enough, locked |  |
| `sfx.bow_draw` | string pulled back |  |
| `sfx.bow` | arrow leaves |  |
| `sfx.arrow_hit` | arrow lands |  |

## Warnings

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.warn_low` | slow heavy attack or a whole area: get out, 32 blocks | Something heavy is coming |
| `sfx.warn` | a normal attack begins, 24 blocks | Attack is coming |
| `sfx.warn_high` | fast attack, right now, 24 blocks | Quick attack is coming |
| `sfx.warn_no_block` | cannot be blocked, only dodged, 32 blocks | This cannot be blocked |

## Bosses

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.boss_wake` | a boss wakes up, 64 blocks | Something very large wakes up |
| `sfx.boss_phase` | a boss changes, 64 blocks | The fight changes |
| `sfx.boss_stagger` | a boss loses its footing: hit it now, 48 blocks | It staggers |
| `sfx.boss_down` | a boss is beaten or gives up, 64 blocks | It is over |

## Quests and screens

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.quest_new` | a quest begins: notes 1 to 3 of the hum |  |
| `sfx.quest_step` | one step is done: notes 4 and 5 of the hum |  |
| `sfx.quest_done` | a quest is finished: home on the chord |  |
| `sfx.point` | a skill point is gained |  |
| `sfx.skill_learn` | a technique is learned |  |
| `sfx.click` | button |  |
| `sfx.hover` | pointer over a button |  |
| `sfx.open` | a paper screen opens |  |
| `sfx.close` | a paper screen closes |  |
| `sfx.toast` | a note slides in |  |
| `sfx.map_ping` | a place is marked on the map |  |
| `sfx.vote_open` | a vote is called | A vote is called |
| `sfx.vote_stamp` | a vote is cast: rubber stamp |  |

## Things and places

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.stamp` | rubber stamp on a form |  |

## Quests and screens

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.choice` | a choice that will be remembered |  |

## Things and places

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.paper` | paper rustles |  |
| `sfx.paper_tear` | paper is torn |  |
| `sfx.blank` | something loses its colour and turns to paper | Colour drains away |
| `sfx.color` | colour comes back, a place comes alive |  |
| `sfx.chalk` | chalk on a board |  |
| `sfx.pencil` | pencil writes, the Draft draws |  |
| `sfx.eraser` | something is rubbed out | Something is being erased |
| `sfx.page` | page turn |  |
| `sfx.typewriter` | one typed letter, for text that appears |  |
| `sfx.bell` | large bell, 48 blocks | A bell rings |
| `sfx.bell_small` | hand bell, shop bell, call bell |  |
| `sfx.clock_tick` | clock ticks |  |
| `sfx.clock_strike` | a clock strikes | A clock strikes |
| `sfx.string` | the Worldsmith's cord is plucked | A cord hums |
| `sfx.knock` | somebody knocks | Knocking |
| `sfx.creak` | old door, old wood, rope under load |  |
| `sfx.gate_hum` | gateway hums, loops | A gateway hums |
| `sfx.gate_pass` | through the gateway |  |
| `sfx.gate_open` | a new gateway opens, 48 blocks | A gateway opens |
| `sfx.forge_hammer` | hammer on the anvil |  |
| `sfx.forge_done` | a piece of gear is finished |  |
| `sfx.gear` | machine turns one notch |  |
| `sfx.lever` | lever, switch, valve wheel |  |
| `sfx.build` | a house unfolds, blocks fly into place |  |
| `sfx.collapse` | a wall or bridge comes down, 48 blocks | Something collapses |
| `sfx.rumble` | the ground shakes, something moves below, 48 blocks | The ground rumbles |
| `sfx.horn` | ship's horn, signal horn, 64 blocks | A horn sounds |
| `sfx.whistle` | two-finger whistle, calls companions |  |
| `sfx.lamp` | a lamp is lit |  |
| `sfx.coin` | coins change hands |  |
| `sfx.shop` | a purchase |  |
| `sfx.collect` | a collectible is found |  |
| `sfx.secret` | a hidden place or fact is found |  |
| `sfx.pickup` | a quest item is picked up |  |
| `sfx.step_paper` | footsteps on paper |  |
| `sfx.step_beast` | footstep of a big creature, 32 blocks |  |
| `sfx.step_stone` | footstep of a stone giant, 32 blocks |  |
| `sfx.step_metal` | footstep of a machine, 32 blocks |  |
| `sfx.step_wood` | footstep of something wooden, 32 blocks |  |
| `sfx.chest` | a chest opens |  |
| `sfx.clank` | metal falls or locks |  |
| `sfx.crack` | stone or ice cracks |  |
| `sfx.roar` | a big creature roars, pitch 0.6 to 1.3, 48 blocks | Something roars |
| `sfx.door` | a heavy door opens or falls shut |  |
| `sfx.crank` | a crank or spring is wound one turn |  |
| `sfx.cork` | a cork leaves a bottle |  |
| `sfx.gulp` | somebody drinks: glug, glug |  |
| `sfx.sizzle` | something meets a hot pan, a forge or lava |  |
| `sfx.splash` | something falls into water |  |
| `sfx.dig` | a big tool takes a whole piece out of the wall |  |
| `sfx.hook` | a hook or a line is thrown and bites |  |
| `sfx.reel` | a line is wound in |  |
| `sfx.equip` | armour, a ring or a belt is put on |  |
| `sfx.buzz` | a swarm of small insects with opinions |  |
| `sfx.cluck` | a hen, or somebody who is one for now |  |

## Comic words

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.bonk` | BONK! |  |
| `sfx.boing` | BOING! |  |
| `sfx.honk` | HONK! |  |
| `sfx.splat` | SPLAT! |  |
| `sfx.whoosh` | WHOOSH! |  |
| `sfx.pop` | POP! |  |
| `sfx.poof` | POOF! Gone in a cloud |  |
| `sfx.squeak` | SQUEAK! |  |
| `sfx.clang` | CLANG! |  |
| `sfx.crash` | CRASH! Pans, crates, dignity |  |
| `sfx.thud` | THUD! |  |
| `sfx.crunch` | CRUNCH! |  |
| `sfx.slide_up` | slide whistle up |  |
| `sfx.slide_down` | slide whistle down |  |
| `sfx.ding` | DING! An idea, a finished pie |  |

## The hum, one note at a time

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.hum_1` | hummed |  |
| `sfx.hum_bell_1` | the same note as a street bell |  |
| `sfx.hum_2` | hummed |  |
| `sfx.hum_bell_2` | the same note as a street bell |  |
| `sfx.hum_3` | hummed |  |
| `sfx.hum_bell_3` | the same note as a street bell |  |
| `sfx.hum_4` | hummed |  |
| `sfx.hum_bell_4` | the same note as a street bell |  |
| `sfx.hum_5` | hummed |  |
| `sfx.hum_bell_5` | the same note as a street bell |  |
| `sfx.hum_6` | hummed |  |
| `sfx.hum_bell_6` | the same note as a street bell |  |
| `sfx.hum_7` | hummed, the note that brings it home |  |
| `sfx.hum_bell_7` | the same note as a street bell |  |

## Creature voices

| Event | What | Subtitle |
| --- | --- | --- |
| `voice.growl.idle` | something growls | Something growls |
| `voice.growl.hurt` | something snarls | Something snarls |
| `voice.growl.death` | something howls and falls | Something howls and falls |
| `voice.squeak.idle` | something squeaks | Something squeaks |
| `voice.squeak.hurt` | something squeals | Something squeals |
| `voice.squeak.death` | something squeaks its last | Something squeaks its last |
| `voice.metal.idle` | metal grinds | Metal grinds |
| `voice.metal.hurt` | metal clangs | Metal clangs |
| `voice.metal.death` | something falls to pieces | Something falls to pieces |
| `voice.paper.idle` | paper rustles behind you | Paper rustles behind you |
| `voice.paper.hurt` | paper rips | Paper rips |
| `voice.paper.death` | something crumples up | Something crumples up |
| `voice.bell.idle` | something chimes | Something chimes |
| `voice.bell.hurt` | a cracked chime | A cracked chime |
| `voice.bell.death` | the last chime fades | The last chime fades |
| `voice.stone.idle` | stone grinds on stone | Stone grinds on stone |
| `voice.stone.hurt` | stone cracks | Stone cracks |
| `voice.stone.death` | something crumbles | Something crumbles |
| `voice.wood.idle` | wood creaks | Wood creaks |
| `voice.wood.hurt` | wood cracks | Wood cracks |
| `voice.wood.death` | something falls like a tree | Something falls like a tree |
| `voice.ghost.idle` | something sighs | Something sighs |
| `voice.ghost.hurt` | something wails | Something wails |
| `voice.ghost.death` | something lets go | Something lets go |
| `voice.bird.idle` | something chirps | Something chirps |
| `voice.bird.hurt` | something squawks | Something squawks |
| `voice.bird.death` | something squawks and drops | Something squawks and drops |
| `voice.bug.idle` | something clicks | Something clicks |
| `voice.bug.hurt` | something hisses | Something hisses |
| `voice.bug.death` | something curls up | Something curls up |

## People

| Event | What | Subtitle |
| --- | --- | --- |
| `voice.talk_1` | one or two gibberish syllables, round and low; pitch 0.7 to 1.5 |  |
| `voice.talk_2` | one or two gibberish syllables, warm; pitch 0.7 to 1.5 |  |
| `voice.talk_3` | one or two gibberish syllables, quick and light; pitch 0.7 to 1.5 |  |
| `voice.talk_4` | one or two gibberish syllables, small; pitch 0.7 to 1.5 |  |
| `voice.laugh` | somebody laughs | Laughter |
| `voice.hm` | hm, thinking it over |  |
| `voice.gasp` | a gasp |  |

## Ambience, one per world, loops

| Event | What | Subtitle |
| --- | --- | --- |
| `ambient.firstmark` | soft wind, a few birds |  |
| `ambient.museum` | clocks that do not agree, a room that listens |  |
| `ambient.workshop` | quiet air between islets, a far tool |  |
| `ambient.buried_sun` | furnaces, pipes, a slow heart far below |  |
| `ambient.last_migration` | open road, wind in grass, harness bells |  |
| `ambient.sleeping_kingdom` | a whole country breathes in its sleep |  |
| `ambient.bone_orchard` | wind through very large ribs |  |
| `ambient.borrowed_moon` | harbour water under no wind, a rope, a buoy |  |
| `ambient.seventh_expedition` | a line of tents, flags, far thumps |  |
| `ambient.false_heaven` | a chord that never breathes, very far away |  |
| `ambient.empty_throne` | height, thin wind, cords that hum |  |

## Capsule machine

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.gacha_lever` | capsule machine: a mark drops in, the lever goes down | A capsule machine |
| `sfx.gacha_whirl` | capsule machine: the capsules whirl behind the glass |  |
| `sfx.gacha_whirl_long` | capsule machine: the same for ten at once |  |
| `sfx.gacha_drop` | capsule machine: one falls down the pipe and out |  |
| `sfx.gacha_roll` | capsule machine: a capsule bounces, rolls and lies still |  |
| `sfx.gacha_shake` | capsule machine: the capsule shakes, something wants out |  |
| `sfx.gacha_swell_white` | capsule machine: white light grows in the seam |  |
| `sfx.gacha_swell_green` | capsule machine: green light grows in the seam |  |
| `sfx.gacha_swell_blue` | capsule machine: blue light grows in the seam |  |
| `sfx.gacha_swell_purple` | capsule machine: purple light grows in the seam |  |
| `sfx.gacha_swell_gold` | capsule machine: gold light grows in the seam |  |
| `sfx.gacha_burst_white` | capsule machine: a white one opens |  |
| `sfx.gacha_burst_green` | capsule machine: a green one opens |  |
| `sfx.gacha_burst_blue` | capsule machine: a blue one bursts |  |
| `sfx.gacha_burst_purple` | capsule machine: a purple one bursts, 32 blocks | A capsule bursts |
| `sfx.gacha_burst_gold` | capsule machine: a gold one blows open, 48 blocks | A capsule blows open |
| `sfx.gacha_drums` | capsule machine: the drum roll before a gold one | A drum roll |
| `sfx.gacha_fanfare` | capsule machine: the fanfare for a gold one, 48 blocks | A fanfare |
| `sfx.gacha_swing` | capsule machine: the new weapon swings once |  |

## Stingers

| Event | What | Subtitle |
| --- | --- | --- |
| `sfx.victory` | a fight is won: the theme, six notes, on brass, 64 blocks | Victory |
| `sfx.relic` | a relic is found: a weapon there is only one of | A relic |
| `sfx.elite` | an elite appears, 48 blocks | Something stronger is here |
| `sfx.encore` | the arena stone rings for an encore, 48 blocks | Encore |
| `sfx.feat` | a feat is earned | A feat |
| `sfx.level_up` | level up |  |
| `sfx.place` | a new place is discovered: the first notes of the theme, far off |  |
| `sfx.nightfall` | night falls | Night falls |
| `sfx.near_death` | own heartbeat when nearly down, loops | Your heart pounds |
| `sfx.chest_rare` | a chest with something good opens |  |

## Making them

`~/.pyenv/versions/3.12.11/bin/python3 tools/audio/audio.py [name ...]` renders, writes this page and measures every file. `physics.py` holds the string models (needs numba), `synth.py` the building blocks, `sfx.py` the effects, `stingers.py` the stingers, `music.py` instruments, rooms and the score engine, `scores.py` and `battles.py` the pieces. Everything is synthesised by this code.

## Measured

The game turns pieces down (`volume` in sounds.json and `ClientFx.music`): 3 dB for worlds and endings, 5 dB for fights, nothing for the title. A hit is one weight and one material, about -16 dB.

| Piece | Seconds | LUFS | Peak | 2 to 6 kHz | above 6 kHz | Step at the loop |
| --- | --- | --- | --- | --- | --- | --- |
| `music.title` | 155 | -22.0 | 0.33 | 3.8% | 0.10% | 0.0013 |
| `music.firstmark` | 143 | -22.0 | 0.41 | 6.7% | 0.26% | 0.0023 |
| `music.museum` | 155 | -23.0 | 0.34 | 4.0% | 0.07% | 0.0022 |
| `music.workshop` | 150 | -22.1 | 0.51 | 6.9% | 1.33% | 0.0072 |
| `music.buried_sun` | 153 | -22.0 | 0.33 | 2.8% | 0.04% | 0.0052 |
| `music.last_migration` | 155 | -22.0 | 0.39 | 6.0% | 0.33% | 0.0067 |
| `music.sleeping_kingdom` | 159 | -23.0 | 0.25 | 5.8% | 0.05% | 0.0052 |
| `music.bone_orchard` | 150 | -23.0 | 0.28 | 2.9% | 0.02% | 0.0032 |
| `music.borrowed_moon` | 149 | -22.0 | 0.35 | 5.3% | 0.12% | 0.0050 |
| `music.seventh_expedition` | 145 | -22.0 | 0.37 | 6.3% | 0.53% | 0.0236 |
| `music.false_heaven` | 155 | -23.1 | 0.26 | 4.7% | 0.08% | 0.0230 |
| `music.empty_throne` | 159 | -22.1 | 0.34 | 8.9% | 1.25% | 0.0002 |
| `music.ending_inherit` | 92 | -23.0 | 0.28 | 2.1% | 0.00% | 0.0054 |
| `music.ending_release` | 113 | -22.1 | 0.32 | 4.1% | 0.18% | 0.0079 |
| `music.ending_destroy` | 89 | -23.0 | 0.30 | 3.5% | 0.04% | 0.0023 |
| `music.ending_complete` | 170 | -21.0 | 0.40 | 4.5% | 0.23% | 0.0057 |
| `music.boss` | 71 | -19.1 | 0.42 | 3.9% | 0.18% | 0.0071 |
| `music.boss_big` | 78 | -18.6 | 0.48 | 3.7% | 0.16% | 0.0079 |
| `music.final` | 82 | -20.1 | 0.41 | 5.4% | 0.89% | 0.0017 |
| `music.boss_blank` | 103 | -20.1 | 0.38 | 3.9% | 0.28% | 0.0023 |
| `music.night_shift` | 131 | -20.1 | 0.46 | 4.0% | 0.36% | 0.0037 |
| `music.boss_firstmark` | 93 | -20.1 | 0.39 | 4.6% | 0.22% | 0.0036 |
| `music.boss_museum` | 95 | -20.1 | 0.37 | 3.8% | 0.20% | 0.0053 |
| `music.boss_workshop` | 94 | -20.1 | 0.47 | 4.1% | 0.62% | 0.0047 |
| `music.boss_buried_sun` | 104 | -20.1 | 0.41 | 2.7% | 0.09% | 0.0001 |
| `music.boss_last_migration` | 98 | -20.1 | 0.41 | 4.4% | 0.30% | 0.0095 |
| `music.boss_sleeping_kingdom` | 95 | -20.1 | 0.39 | 3.8% | 0.24% | 0.0052 |
| `music.boss_bone_orchard` | 106 | -20.1 | 0.40 | 2.7% | 0.10% | 0.0084 |
| `music.boss_borrowed_moon` | 102 | -20.1 | 0.38 | 4.2% | 0.17% | 0.0049 |
| `music.boss_seventh_expedition` | 100 | -20.1 | 0.37 | 5.2% | 0.40% | 0.0076 |
| `music.boss_false_heaven` | 102 | -20.1 | 0.41 | 3.9% | 0.15% | 0.0015 |
| `music.boss_empty_throne` | 98 | -20.1 | 0.40 | 5.9% | 1.11% | 0.0086 |
| `music.miniboss` | 80 | -20.1 | 0.52 | 5.0% | 0.24% | 0.0033 |
| `music.court` | 103 | -20.1 | 0.36 | 3.5% | 0.53% | 0.0043 |
| `music.first_draft` | 159 | -19.6 | 0.41 | 3.9% | 0.17% | 0.0045 |

171 files of hits and fighting: -20.0 dB in the middle, -27.3 to -11.0. Loudest peak of all effects 0.84.
