# The Buried Sun

Act I, and the first world to be built. Follows the [region template](01-region-template.md) and the [world bible](00-world-bible.md). The heat stolen here ends up in [the Borrowed Moon](32-borrowed-moon.md).

## 1. At a glance

| | |
| --- | --- |
| Act and duty | Act I. Warmth |
| How they keep things going | They use somebody who cannot object |
| Who pays | An unborn creature |
| Tone | Snug, sooty, guilty |
| Palette | Soot `#1E1A1D`, ember `#F26A1B`, daylight `#FFC24A`, palestone `#E9DFC9`, pipe green `#4E8C7A`, rime `#A9CFE0` |
| Instruments | Harmonium, low brass, anvil, a slow drum that turns out to be a heartbeat |
| Weapon family, tier | Solheart, Rare |
| The sight you remember | A small sun on a chain, lowered through the middle of a city like a bucket into a well. Each street gets its own noon |

## 2. History

**Before the Severance** this world was the hearth of the others. Nine heat mains ran out along the roads. Suns nested here. The Overworld's sun came home every evening to sit on its egg.

**600 years ago** the roads snapped. The sun could not come home. The egg lay alone in the rock and slept.

**250 years ago** the ground rang like a bell and the surface froze in nine days (the Second Expedition). King Harl Oster opened the royal mines, and the whole country walked down. At the bottom they found a small warm light. They put a ring of pipes around it, a **collar**, and drew off its heat. The light steadied. They built a city around it.

**Today** the city is called **Stoke** and 640 people live there. The egg now makes heat of its own. The pipes that warm the city also keep the egg too cold to hatch. Six weeks ago a line got blocked. The west side of Stoke went cold, and the egg, for the first time, got a little warmer.

| What people believe | What is true |
| --- | --- |
| The sun is a machine. They call it **the Lamp** | It is an egg, nearly ready |
| Palestone, the white stone of the good houses, is a marble | It is eggshell. Other suns hatched here |
| King Harl shut the door on the last families and ran | He has held that door shut from the inside for 250 years |
| Heat gets lost through old pipes | A third of it goes to somebody else |

## 3. The place

**Arrival.** The player steps out at 0,0 on **the Landing**, a cold iron platform under the roof of a cavern whose walls are lost in haze. The Mark stands beside a lift cage. Below lies the shaft of Stoke, six ring-shaped streets deep. Far to the south a small sun creeps along a chain toward the city, and the shadows of the pipe bridges turn with it.

**Day and night.** There is no sky. **The Day Chain** runs along the roof from the temple to the city. The sun, 30 blocks wide, hangs from it.

| Of a 20-minute day | Where the sun is |
| --- | --- |
| 2.5 minutes | Travels from the temple to Stoke |
| 5 minutes | Goes down through the six streets, about 50 seconds each. Bells ring, shutters open, washing goes out |
| 1 minute | Is pulled back up |
| 2.5 minutes | Travels home |
| 9 minutes | Rests in the temple. Stoke is dark and gets cold |

People make appointments by street and noon: "Third Street, just before."

**Stoke, top to bottom.** The shaft is 150 blocks across. Each street is a ring 14 blocks deep, cut into the wall. Stairs, ladders and the city lift join them.

| Street | Height | What is there |
| --- | ---: | --- |
| First | y 120 | City lift, market, the Kettle (inn and waystation), the Works |
| Second | y 100 | Reading room, school, the Upstairs Society's one room |
| Third | y 80 | Smiths, valve makers, a proving stand for weapons |
| Fourth | y 60 | Homes, public bath, cats on every pipe |
| Fifth | y 40 | West furnace, the Brenns' home above it |
| Sixth | y 20 | The poorest. Half the lamps are off. The Listeners meet in a laundry |
| The Sump | y 0 | The great collar, where the sun stops and its heat is drawn off |

| Zone | Where | What makes it different |
| --- | --- | --- |
| **The Hollow** | Around the city | Ash plains crossed by pipes on trestles. Mild by day, cold at night |
| **The Glow** | North-west | Lava, slag heaps, mine railways. Too hot, not too cold |
| **The Rime** | North, north-east | The frozen surface leaks through the roof. Icicles as long as houses |
| **Lampwood** | East | Pale trees that lean toward the sun and turn with it all day, creaking |
| **The Shells** | South | Smooth white hills, hollow and curved. Nobody has asked why |

**Weather.** *Ashfall* hides distant lights. *A draught* whistles in from the Rime and cools everything for a minute. *A blow* is a burst pipe: ride the steam or repair it.

### Landmarks, once each

These are the README's example positions plus three. Other seeds turn and shuffle them within the bands.

| Landmark | Position | Band | What it is |
| --- | --- | --- | --- |
| **Royal mines** | 480 north-west | 400–550 | Rail tunnels down to the pump hall. Arena of the Molten Behemoth |
| **First Furnace** | 560 west-south-west | 500–650 | A cold chimney 90 blocks high. The ancient furnace puzzle |
| **Forbidden archives** | 620 east | 550–700 | A round library sunk under Lampwood, its door behind a curtain of roots |
| **The Tap** | 690 south-east | 600–750 | A pipe of pale foreign metal. It rises into the roof and does not come out above it |
| **King's Stair** | 720 north-north-east | 650–800 | 400 frozen steps. The abandoned royal armory halfway, the Shut Hall on top |
| **The Sunkeeper's temple** | 850 south | 780–880 | A white hall hanging from the roof like a lamp. A lift leads up from the ground |

**Repeatable structures.** Pump house (small heat dungeon) · mining camp on an Embersteel seam (trade, escort) · warm room (public shelter, resets your heat) · listening post (a bench, a bare pipe, a clue) · broken lift shaft (climbing, treasure below) · furnace outpost (a hamlet that needs fuel after the Free ending).

**Terrain notes.** Ceiling dimension, y -64 to 320, no skylight, dark basalt mix. One cavern about 1,100 blocks in radius, floor y 105 to 135, roof y 225 to 255. Beyond it, noise carves smaller caverns joined by wide tunnels, each in one of the five zones. Hand-built: city, Landing, landmarks. Code-built so they fit any placement: Day Chain, trestles, lift shafts, King's Stair.

## 4. The rule: heat

**Carry it, lose it, vent it.** Every player has a heat gauge from 0 to 100. Fifty is comfortable. A place pulls you toward its own heat, one point every three seconds. Standing at a source (engine, fire, lava edge) gives five points a second.

| Heat | Name | What happens |
| --- | --- | --- |
| 0 | Frozen | You lose half a heart every 2 seconds |
| 1–24 | Chilled | Breath shows. You walk and swing 20 % slower |
| 25–74 | Steady | Nothing |
| 75–99 | Glowing | Your hits burn. Solheart weapons charge twice as fast. Every creature sees you. A kettle ticks |
| 100 | Boiling | You lose half a heart every 2 seconds |

| Place | Pulls toward | Place | Pulls toward |
| --- | ---: | --- | ---: |
| Your street at noon, warm rooms | 55 | The Shells | 65 |
| City at night, Lampwood | 35 | The Glow | 95 |
| Hollow by day / by night | 45 / 15 | The Rime | 0 |

**The verb is Vent.** One key, needs 50 heat, costs 40. A ring of hot air pushes enemies back and fills one **heat socket** within four blocks: a brass cup on furnaces, valves, lifts, doors and some creatures. Vent at 90 and you are comfortable. Vent at 50 and you are Chilled.

**The first ten minutes.** The player arrives at 40 and falling. Oda Brenn straps a **heatglass**, a gauge in a tube, to their wrist. The lift engine is hot: stand by it, glow, Vent once to start the lift. In the west furnace room the pilot light needs another Vent, 60 cold steps away. Now they know everything.

**Deeper.** Pipes with valves choose which socket a Vent reaches. **Warm stones** are blocks that hold one Vent: fill, carry, place. Glowing players set archive shelves on fire. Some enemies give heat, some take it. The last boss first boils you, then freezes you.

**Alone or together.** A Vent beside a friend gives them 40 heat, so a group can stand in a line across the Rime and pass heat along. Alone, warm stones do the same. A Vent never harms players, pets or residents.

**The point of it.** The egg has a gauge too. It hangs in the Works and looks exactly like the one on the player's wrist.

## 5. People

| Who | Wants | Habit | Line |
| --- | --- | --- | --- |
| **Oda Brenn**, keeper of the west furnace. First lead | Her street warm by night | Touches every pipe she passes with the back of her hand | "My daughter sleeps in her coat now. Can you get the west furnace running before dark?" |
| **Pell Brenn**, 8, her daughter | To know who is knocking. She hears it through her pillow | Collects old coat buttons | "It knocks back. I did three and it did three." |
| **Tam Gall**, archivist | To read the sealed shelves without being responsible for it | Licks a finger before turning any page | "I can't tell you what's in there. I can tell you I've never slept well about it." |
| **Tove Kemp**, Chief Fitter, head of the Works | No deaths this winter | Counts people when she enters a room | "Six hundred and forty. That's who I work for." |
| **Dell Rusk**, speaks for the Listeners | The Lamp set free | Tilts her head. Her left ear is burnt flat from pipes | "Put your ear here. No, properly. It'll hurt a bit." |
| **Wim Stam**, 80, president of the Upstairs Society | To see snow | Wears a sunhat nobody can explain | "When we go up, I'm bringing a chair. People forget chairs." |
| **Lodd**, last of the pump shift. Can move to the workshop | To stop hearing the pump hall | Hums at the end of a shift. All Lodds do | "It never chased us. It came back and sat down. Who runs from a thing that sits?" |

**Lodd in the workshop** lays heat lines: warm beds for crops from other worlds, furnaces that need no fuel beside a warm stone, and the nest, if the egg moves there.

| Faction | Wants |
| --- | --- |
| **The Works** | Every pipe running. "The Listeners have never carried coal." Leans to Keep |
| **The Listeners** | They think the Lamp is alive and in pain. Mark: a circle with a crack. "The Works know. They count better than they hear." Leans to Free |
| **The Upstairs Society** | Eleven members, five of them children. "Has anybody tried the door?" |

## 6. Creatures

| Hostile | Silhouette | The one thing it does | How you beat it | Drops |
| --- | --- | --- | --- | --- |
| **Cinderling** | Knee-high coal lump, thin legs, flame for hair | Runs up and hugs you: +15 heat | Hit it, or stand in the cold and be grateful | Coal |
| **Dripper** | Icicle with folded legs | Drops on anyone above 50 heat | Pass by cool, or spot the icicle that does not drip | Rime shard |
| **Bellows toad** | Wide toad, pleated belly | Breathes in and drags you closer, then blows | Hit the full belly. It flies backward | Bellows leather |
| **Pipe eel** | Long, flat, lamp-eyed | Moves inside pipes, strikes from any opening | Vent into the pipe. It shoots out at the far end | Eel fat (fuel) |
| **Stoker** | A barrel with one huge shovel arm | Throws coal from the bin on its back, more each time | Empty the bin from behind. It keeps shovelling nothing | Gears, Embersteel nuggets |
| **Snuffer** | Moth as wide as a door | Drinks light. Lamps go out around it | Vent as bait. It dives in and burns | Moth dust |
| **Rime crab** | Low crab carrying ice like a tray | Each pinch takes 10 heat and thickens its ice | Let it get greedy. A thick plate tips it over | Clear ice, crab |
| **Gimbal** | Three brass rings turning around a flame | The rings deflect everything | Strike when they line up | Brass ring |
| **The Unlit** (local Draft) | Chalk outline of a furnace keeper, holding up an empty lamp | Near it your heat gauge goes blank | Judge by breath, glow and ticking | Ink |

| Peaceful | |
| --- | --- |
| **Slagback** | Tortoise the size of a pony, shell of black slag. Sits on anything warm that beats, and will not get up. Remember this |
| **Pipe cat** | Bald belly, thick back. Tame it with crab. Warms its owner a little |
| **Soot hen** | Round, black, cross. Lays coal. Now and then somebody finds a white egg and sells it as a joke |
| **Lantern snail** | Leaves a glowing trail for a day. Miners follow them out |

| Miniboss | Where | The fight |
| --- | --- | --- |
| **Old Grist** | Royal mines | A drill engine on rails, still working a shift that ended long ago. Throw the switches so it drills into its own wall |
| **The Index** | Archives | A house-high cabinet that walks on its drawers and files intruders. Stay below 75 heat, or the shelves burn and it feeds on the smoke |
| **The Shut-off Man** | Sixth Street at night | A thin iron machine with a valve wheel for a head. Built to ration heat, now closes everything. Refill sockets behind it and it must turn round |
| **Mother Soot** | First Furnace | The chimney's soot in the shape of a large woman sweeping. Open the right flues and the draught scatters her |
| **The Lodger** | The Tap | It came down the foreign pipe as a flea and got fat on heat. It jumps far too high and lands far too slowly |

## 7. Bosses

### Molten Behemoth

**Who and why.** A slagback that never stopped growing: a snapping tortoise as big as a house, with smoking chimneys for spines and a mouth like a furnace door. Six weeks ago it heard a heartbeat in the pump. It thinks the pump is its egg. It is not guarding treasure. It is brooding.

**Arena.** The pump hall, 60 blocks across, iron grating over lava, the pump in the middle, four wheels on the walls that open cold water pipes.

| Phase | What you see and do |
| --- | --- |
| **1. Sitting** (to 65 %) | It will not leave the pump. **Slag cough:** two dry coughs, its throat lights up, three lumps arc out and leave hot puddles. **Shell drop:** it lifts its front legs, plates click shut, it falls, and a ring of sparks runs along the floor. Jump it. Weapons bounce off the glowing shell. Turn a wheel: water falls, the shell goes black for ten seconds, and now it cracks |
| **2. Standing** (to 30 %) | It unfolds its legs and is twice as tall as you thought. **Charge:** it scrapes the grating three times and its chimneys smoke. Lure it into a water pipe, which breaks and soaks it. **Shake:** it shudders and glowing plates fly off and stick in the floor. They heat you, and they are cover |
| **3. Brooding** (to 0) | It climbs back and curls around the pump. **Each heartbeat** sends out a ring that adds 15 heat. The water is gone. Let the rings heat you, then Vent into the broken pipes. The steam cracks the shell. Its warmth is your ammunition |

**Lines.** Lodd, at the start: "Don't watch its eyes. Watch its feet." At the end: "Look how it's lying. It was keeping the thing warm."
**Drops.** 8 to 12 Embersteel, the pump key, a chimney as a trophy. First win: skill point.
**Rematch.** Ring the shift bell. A younger, quicker one comes and starts in phase 2.

### The King Upstairs (third boss, optional)

**Who and why.** King Harl Oster. The door at the top of the stair would not stay shut, so he sent everyone down and leaned on it. He froze and did not stop. Children in Stoke are told the King Upstairs will hear them. He would like to hear one thing.

**Arena.** The Shut Hall, 50 by 70 blocks, floor of ice, twelve fire baskets, a double door. His court stands frozen in rows. Heat drains twice as fast as in the Rime.

| Phase | What you see and do |
| --- | --- |
| **1. The shield** (to 65 %) | A tower shield is frozen to his arm. **Shove:** ice cracks around his boots, then he slides the length of the hall. **Order:** he points, and three courtiers crack loose and walk for ten seconds. Two Vents melt the shield off |
| **2. The draught** (to 25 %) | The door slips open by a hand. **Wind:** a whistle climbs for three seconds, then it sweeps the hall. Stand behind courtiers. **Breath spears:** he breathes out, takes the frozen breath from the air and throws it. Vent into fire baskets. He will not step into their light |
| **3. The door** | He drops his sword, turns his back on you and holds the door with both hands. Only the wind attacks now. Strike him down, or Vent into his frozen hands three times so that he can let go. Both are a win |

**Lines.** Start: "No further. There are people downstairs." End: "Is everyone down?" The player can answer.
**Drops.** 1 Solar Core from his crown, the King's Seal. No skill point.
**Rematch.** Close the door from inside. The cold fills the empty armour.
**What it changes.** The door opens. Twenty steps, white light, falling snow. Wim brings the chair.

### The Sunkeeper

**Who and why.** Bet Lodd, hired 250 years ago as night nurse to the Lamp. She knew what it was from the first night. Its heat kept her alive and took everything else. What is left is a tall figure of brass collars, stooped as if over a cot, with four thin arms and light where a face was. In all that time only fitters came up the lift, and each time they added a pipe. She lets nobody near it. She is also afraid that if it hatches in here, it will burn 640 people, and that it would have to live with that.

**Arena.** A round white floor in four rings, 72 blocks across, eight pillars with heat sockets, shutters all around, the sun in a cradle overhead. During the fight it stays there. In the city they say later: "The Lamp was late today."

| Phase | What you see and do |
| --- | --- |
| **1. Bedtime** (to 60 %) | A quiet fight. **Lantern:** she winds its chain twice around her wrist, then sweeps half the hall at knee height. Jump, or step in close. **Rocking:** she gives the cradle a push. The chain creaks, every shadow in the hall swings, and the sun passes low along one line. Stand to either side. **Collar:** she spins a ring on a finger and throws it. It snaps shut around you. Vent to break it, or a friend strikes it |
| **2. Fever** (to 25 %) | The egg kicks. Shutters burst open and your heat climbs without stopping. **Beams:** a shutter rattles, a line of dust lights up, then a beam burns along it. **Draw-off:** one hand on the egg, one pointed at you, her arm fills with light, then fire pours out. Vent into the pillars. Each filled socket pulls a collar off her. After four she stands open for twelve seconds |
| **3. Lamp out** (to 0) | She closes every shutter. Your heat falls. The egg's heartbeat lights the hall for a blink every two seconds, and she moves between blinks. She hums a tune of seven notes. **When a note is missing, she is about to strike.** The only warm place is under the egg, beside her |

**Lines.** Start: "Another pipe, is it? Leave it on the stairs. And keep your voice down." End: "Somebody has to sit with it. It doesn't like the dark."
**Drops.** 2 Solar Cores for each player on the first win, guaranteed. Later 1, sometimes 2. Skill point. The Night Bell. (A Solar Core is heat that sat in a collar until it set hard: an orange bead that never cools.)
**Rematch.** Put a Living Flame into her spare collars at the altar. They fight alone, without words, and faster. Works after every ending. The museum's Devoured Sun version heats the floor ring by ring.

## 8. Main quest: The Lamp

The numbers are the README's steps.

1. **Meet the furnace keeper.** At the city lift, Oda asks for help with a failing heat line. Get the heatglass, start the lift, ride down past six streets, light the pilot light. *Learned: heat, and what a cold house looks like. Pell is asleep in her coat at midday.*
2. **Repair the line.** Follow it 150 blocks into the Hollow. Gather Embersteel, craft a valve on Third Street, fit it to the pipe. The pressure gauge starts pulsing like a heartbeat. Oda knows this from her grandmother: *when it knocks, get the children to the lift.* Nobody remembers why.
3. **Two leads, in either order.**
   - **a. The blocked line** leads to the royal mines: Lodd, Old Grist, the Molten Behemoth, the pump. When it starts, the city lights up street by street. In the Works the egg's gauge drops. *A careful player sees that this is one event.*
   - **b. The signal.** Tam will not talk about it and leaves the key on the desk. Cracked circles mark the way to the forbidden archives. Past the Index lie lift diagrams, 250 years of heartbeat charts and the King's order: *"It cannot object. That is the only reason I am able to sign this."* The last page is torn out. The player also takes the **Delivery Book** (section 12).
4. **Reach the temple.** The pump powers the temple lift, and the diagrams show where it stands. At the top the Sunkeeper bars the way. After the fight, something behind the light turns over. The sun is an egg. Bet has the torn page, folded very small: *nearly ready in about 250 years.*
5. **Decide what happens to the egg.** There is time to ride down and ask. Tove counts. Dell cries. Oda is quiet, then: "Who else knew?" Pell asks if it is cold. A group votes, a tie goes to whoever started the quest, and the result holds for the whole save.
6. **Follow up.** Visit the Brenns, craft a Solheart weapon at the workshop, revisit the exhibit.

### The choice

Each one is done by hand, with the rule of the world.

| | **Keep: contain it** | **Free: hatch it** | **Share: move it to the player's island** |
| --- | --- | --- | --- |
| The act | Take heat out of the egg with your own body and Vent it into the pipes, three times. The heartbeat slows each time | Vent your own heat into the egg, three times. The shell cracks | Ride with the cradle along the Day Chain to the gateway on the Landing, over the dark city, and keep your gauge between 40 and 60 all the way. The egg copies you |
| Why a decent player does it | 640 people live tonight | It is a child, and it has waited 600 years | Nobody is sacrificed, if everybody does more |
| What happens | The skyline stays. Bet sits down again | A gangly, long-legged bird of light stands up, too big for its feet. It steps around the pipes with great care, looks at the city once, and leaves through the roof | In a proper nest it hatches some days later, small and calm. It visits Stoke for one street's noon a day. Nobody can make it come |
| Who is hurt | The egg. Dell, who can still hear it. Pell, who knocks and gets no answer | Oda, Pell and the lower streets. Sixth Street is given up. Bet went up with the light. Her lantern is still warm | Bet, who cannot live outside the temple and hums to an empty cradle. Stoke works furnace shifts forever |
| On return | Every lamp lit. A crack in the temple, longer on each visit | A dark city with a hundred small fires. Snow falls through a round hole in the roof. If the King let go, families carry chairs up the stair | Slates on every corner: "Whose turn?" Children on six streets look up at the same moment |
| Museum exhibit | A lit city under glass. Label: "Lamp, wich was not a lamp" | The city in winter, one window with a coat hung up to dry | An empty hook on a chain, and a work rota |
| Overworld | Days stay a little dim. The sun lingers at sunset, as if looking back | Full daylight. At dawn a small second light flies beside the sun | Days grow brighter, a little each time the hatchling is visited |

After every ending, volcanic formations and solar resources appear in the Overworld, as the README asks.

## 9. Side quests

| Category | Quest | |
| --- | --- | --- |
| World | **Just Before Noon** | Sixth Street gets no sun on ashfall days. Aim four old mirrors so that it does. First Street notices what it lost |
| World | **The Egg That Wasn't** | A slagback calf waits outside the pump hall since the Behemoth fell. Find it something warm that beats |
| Class | **Proof** | On the proving stand each class solves one heat task its own way: parry a steam jet, shoot a valve through fog, freeze a boiler, cross a lit floor unseen, hold a burst pipe, keep a fire creature alive in the Rime |
| Class | **Heavy Goods** | The Solheart Greatsword blueprint lies under a frozen rack in the royal armory. Every class finds one of its own there |
| Discovery | **Has Anybody Tried the Door?** | The Upstairs Society pays for an expedition: one player, one flask, eleven sandwiches. Leads to the King Upstairs |
| Discovery | **Not Our Thread** | Tove asks about the Tap. The bolts turn the wrong way. The plate reads "DISTRICT FOUR · INTAKE". Dust floats around it. No wrench in Stoke fits the spindle. Oda has already pushed a note into it, in case. The quest rests until somebody finds the other end |
| Mastery | **One Breath** | Climb King's Stair without flask, warm stone or fire. Reward: a dye that makes Solheart gear burn blue |

## 10. Materials, blocks and gear

**Palette blocks.** Palestone, palestone brick, soot brick, Embersteel plate, Embersteel grate, riveted pipe, slag glass, lampwood planks.

**Blocks that do something.** *Heat pipe* carries a Vent or a furnace's heat up to 32 blocks. *Warm stone* stores one Vent, melts snow, keeps crops alive, runs a furnace. *Daystone* drinks light when the sun is near and gives it back at night.

| Material | Source |
| --- | --- |
| **Embersteel** (metal) | Ore in the Glow and in seams everywhere. Smelts only beside a full warm stone |
| **Solar Core** (boss) | The Sunkeeper. One more in the King's crown. Oda gives the first two after The Cold Line, with the metal and the flame, so that the Behemoth is met with a Rare weapon |
| **Living Flame** (puzzle) | First Furnace. Three chambers must be cool, steady and hot when the flame passes, and each cools at its own speed. Three warm stones lie there, so one player can do it. New temperatures every three days |
| **Sunwort** | Grain that leans. Stokebread slows heat change for five minutes |
| **Sootcap** | Mushroom. Pipe soup: +25 heat |
| **Rime mint** | Grows in ice. In the cooling flask: -25 heat |

**Solheart weapons** store their own heat, shown on blade, string or gem, in every world. The behaviour is the README's.

| Weapon | How it uses heat | What the player learns |
| --- | --- | --- |
| Sword | Consecutive hits heat the blade until it unleashes a sweeping eruption | Stay on the target. Pausing cools it |
| Bow | A full draw heats the arrow: fiery trail, explosion on impact | Draw lines with the trail |
| Staff | Absorbs nearby flames and gathers them into a miniature sun | Fire on the ground is ammunition. Bring your own |
| Daggers | Dash through enemies to ignite them after a short delay | Mark three, be gone when they light |
| Hammer | Stores heat while blocking, releases it in a volcanic slam | Being hit is loading |
| Catalyst | Summons a phoenix that grows stronger as heat accumulates | It looks like the hatchling, for those who have seen it |

**The Greatsword** is a seventh piece and follows the README's recipe exactly: Heavy Weapon Mastery III, blueprint, 2 Solar Cores, 8 Embersteel Ingots, 1 Living Flame, restored Celestial Forge.

**Armour.** *Pressure Plate* (heavy, a diving suit for boilers), *Fitter's Leathers* (medium), *Listener's Wraps* (light, one ear bare). Set effect: the first time a fight would boil or freeze you, you Vent for free.

**Accessories.** *Burnt Ear Cuff:* crouch at a wall to see hot things behind it. *King's Seal:* nobody can push you out of a doorway. *Night Bell:* once per rest, nearby enemies fall quiet for three seconds.

**Travel gear.** *Cooling flask*, three sips. *Chain trolley*, rides any chain or pipe, even the Day Chain. *Rope ladder*, 24 blocks, stays up for the party.

## 11. Collectibles and the ability that goes home

**Coat buttons, 24.** Every coat that came down from the surface had a different button, with a name and a trade scratched on the back. They lie in drains, hens' nests, the pump hall, the frozen court. Pell sews them on. Every six give a small gift. All 24 give the skill point and a very old coat from the hook by the furnace. "It was Hanne's. She went up the stair with a smith and never came back. If you're going far, she'll be cold."

**Hanne's Coat:** your heat never falls below 25, and frost slows you half as long in any world. It has one more use, at the very end.

**Ability: Vent.** Elsewhere the player draws heat from fires, lava and noon sun and releases it. It lights furnaces, melts ice, pushes enemies, hurries crops and wakes heat sockets hidden in other worlds.

## 12. Threads

**The Account.** The Delivery Book lists what the hearth sent out: "Daylight, nine mains, one for each." And what came in: "Sleep. Good roads. Tides, two a day. Earth for graves." One of the nine names is scraped out with great care. Nobody comments on it.

**Auditor Crane** sits on the Landing in one of Oda's blankets and asks the player to leave the temple lift broken. "If it wakes, it will call. Something very large will try to come through something very small." He says only "my employers". The white coat stays on, even next to the boiling lift engine, and he keeps brushing dust from his left shoulder. On the Tap: "A pipe is not a road. I checked the wording. I don't like it either."

**The Worldsmith** was a tall smith with burnt hands who came about 220 years ago, measured the Lamp with a knotted cord, hummed, and said it was "coming along".

**The hum.** Bet learned it from that smith and keeps the egg asleep with it. The Lodds still hum the first four notes. The street bells play six. The seventh is heard only in the temple.

**Jot** will not go near a heat pipe with foreign bolts. After the choice it draws an egg on the workshop wall, later something with long legs. Its colour here is orange.

**Dates.** A frozen survey flag marked "II" stands among the King's courtiers.

**For the ability *Finish*:** a lift cage without a door, a gauge without a needle, a bench with three legs, a street bell without a rope.

### Connections, all optional

**The stolen heat line × the Borrowed Moon.** The Tap is one end, the Moon's District Four the other. Either end can be found first. The tables are the same in both files.

| State of the egg | What reaches District Four |
| --- | --- |
| Not decided | A third of Stoke's heat, with a pulse that gets faster |
| Keep | The same, with a slow, faint pulse |
| Free | Nothing. The pipe is cold and the District burns its furniture |
| Share | One warm hour a day, when the hatchling visits Stoke |

| Decision, made on the Moon | What changes in Stoke |
| --- | --- |
| **Return it** | Sixth Street's lamps come on. After Keep, less is drawn from the egg, so the crack grows faster |
| **Compromise** | A timetable: Stoke by day, the Moon by night. A Moon trader opens a stall on First Street |
| **Leave it** | Nothing changes. Oda now knows who has her heat, and asks what they are like |

After Free the question turns around: District Four's boilers hold a winter's worth of heat, and it is Stoke that could use it. After Share, the same three answers divide the warm hour.

**The Sleeping Kingdom.** Pell dreams of a child who keeps asking what sunlight feels like. A Living Flame is living sunlight, and can be carried into a dream. He is Percy ([see there](23-sleeping-kingdom.md)), and the item is the README's "fragment of living sunlight".

**Dawnecho**, the Genesis bow, needs Embersteel. Outposts sell it.

### For the Overworld

| Outcome | Traveller on the road | Trade good |
| --- | --- | --- |
| Keep | A Works fitter who counts everybody in the inn | Embersteel |
| Free | Wim Stam with his chair, looking at weather | Coal from soot hens. Buys lamp oil |
| Share | Whoever has the day off. Every third time it is Pell, asking about buttons | Warm stones |

### The ruler who holds Warmth (for the Empty Throne)

**Hanne Brenn**, called **the Hearth** by her court. A furnace keeper from Fifth Street and Oda's ancestor. The tall smith asked if she could keep one more fire going, and she said yes, because one does. She feels every fire in every world, and each takes a little from her. She is always cold and allows no flame in her rooms. She has felt the egg shiver for two centuries. She wants to lose because she has begun to choose which fires go out. If the player brings her coat, she puts it on before the fight and asks who is keeping the west furnace. She shares the Court of Sky with Edmund Pask, who holds Weight. They are fond of each other and sit ten paces apart: he would pull her down, she would draw the warmth out of him.

## 13. Build notes

**Ship first, in this order**

1. Cavern, Landing, Stoke with First and Fifth Street furnished, the others as shells.
2. Heat gauge, Vent, sockets, warm stones. Play this until it is fun, before anything else.
3. The sun on the Day Chain.
4. Quest steps 1 and 2 with Oda, Pell and Tove, and four creatures: Cinderling, Rime crab, Pipe eel, Slagback.
5. Mines and Behemoth, archives and Index, temple and Sunkeeper, the choice and its three cities.
6. All six Solheart weapons, then the King, side quests and buttons.

**Can wait:** the Tap's dungeon, the Shut-off Man, outposts beyond 1,000 blocks. The Tap itself must stand from the first version, sealed, because its place is part of the landmark plan.

**Facts it sets:** `buried_sun:resolution` (keep, free, share), `buried_sun:king` (struck, released), and per player `buried_sun:hannes_coat`. **Fact it reads:** `borrowed_moon:heat_line` (return, compromise, leave). Unknown means the pipe is simply still there, so nothing here waits for the Moon.

| Hardest to build | Fallback |
| --- | --- |
| The moving sun. Its place is a function of world time and landmark plan, the client draws it and tints the light by distance | It stands over Stoke by day, over the temple by night, and fades between. Daystones on each street switch on by the clock |
| The city, 150 blocks wide and 120 high, seen in one view | Build one 60-degree slice per street and rotate it. Hand-finish only First, Fifth and the Sump |
| The Sunkeeper's four arms, and a phase in the dark | Two arms and the lantern. A dark screen filter that lifts on each beat, with a brighter setting for players who need it |

**The Free ending** swaps the temple for a second version with the hole already built. Its sky is a painted shaft 40 blocks high.

**Core systems needed:** landmark plan, a gauge a world can define, timed blocks, two parallel quest leads, vote, arena controller with rematch, lines that react to facts, structure swap by fact, the shared "who may I hurt" check, map with depth marks.

**Kept ready elsewhere:** the nest site on the workshop's TOO COLD isle, bay 7 in the museum, the daylight switches in the Overworld.

## Added while building

What stands in the game where it differs from the plan above, and what is new.

**Changed**

- **The Lamp does not travel.** It hangs in the middle of Stoke, always, since round two 124 blocks wide, so that it is the first thing anybody sees. Its chain runs through the roof to the temple. The Sunkeeper holds the other end and rocks it every night at nine. In Stoke people set their clocks by the swing and nobody asks why.
- **The Reach** is a catwalk from the west rim to the shell. Before the vote the player Vents beside the shell three times, and it knocks back three times.
- **Vent** is the ability key, the heatglass in the hand, or crouching twice quickly.
- The Tap has no dungeon, only its arena, the plate and Oda's note.

**New**

1. **Her window.** The big round window in the temple is a drawing of a sleeping bird. She made it line by line from what she saw against the light.
2. **The updraught.** Whoever falls down the shaft of Stoke is handed back by the warm air. Steam grates throw you upwards and give 25 heat.
3. **The market bridge** across the shaft on Third Street, below the Lamp.
4. **Ida Oster**, the schoolteacher with the King's name, who has taught every year that he ran away. What she says depends on how the King ended.
5. **Sockets as weapons.** Filling a heat socket hurts and staggers the Behemoth, the Sunkeeper, the King and the Shut-off Man.
6. **Twelve citizens**, a bath with a wave at nine, a lift boy of sixty-three, and a hatchling one can knock to after Share.

**Hooks for other worlds:** the points `foreign_pipe`, `the_reach` and `nest_rail`, the item `stoke_note` (Oda's note), the people `crane` and `pell`, the facts `buried_sun:resolution`, `king`, `pump`, `lift`, `mirrors`, `sunkeeper`.

## Round two

**The place.** The sun is 124 blocks wide, hangs in a cage of rings and pipes over the city and can be climbed to **the Crown** on top. One arrives across a gorge, on a bridge with a river of light in the middle. Around the old buildings stand big ones: the pithead of the royal mines, the tree that grew out of the archives, the ice palace over the King's Stair, the kilns of the First Furnace, the gantry over the Tap, the rings over the temple. New sites: **the Winter Garden** (ice palace, not on any quest) and **the Long Drift** (three tunnels for the ride, one gets in by engine only). New between the sites: great pillar, hanging house, geyser field, sun spring, stone hand, and three with a cellar of three rooms: dead boiler, ice cellar, moth chapel.

**Heat as a joy.** `sunstream` carries you and lifts gliders, `geyser` throws you, how high depends on the place (`BuriedSunExtra.erupt`). The Kettle Line runs between eight stations (`LINE`, marks `point:station_<site>`). Ring to go on, crouch and ring to go back.

**The moment: Shift Nine, out.** Behind the pump stands an engine. One Vent in the cup and it goes, with the Behemoth behind it: left and right change the track, forward shovels coal, jump hops, Vent throws it back. It ends in the yard of Stoke, where the Behemoth comes through the wall (fact `breach`). Nobody has to: the boss can still be woken in the mine. Whoever loses stands beside the engine again. Given up, quit or dead: the Behemoth goes back to its pump and the engine can be started again. After a crash the next login is at the station (`trip` on the Keeper). Record `shift_nine`, rewards at 82, 72 and 64 seconds. Hob Lodd comments.

**The attraction: the Long Way Down.** The slide around the sun, from the Crown to the plaza. Record `long_way`, rewards at 19, 16 and 14 seconds (13.3 is a clean run). Fenna on the Crown comments. Whoever is on it is drawn from step to step along the curve (`BuriedSunExtra.slide`), sneaking lets go. The curve is `chute_steps` in Python and `CURVE` in Java: change both.

**Old Forty**, the pipe eel, forty blocks long. Swims through the glass main in the shaft now and then. Lives in the gorge (stair at the west end, quest A Long Story from Nils), shoots from pipe to pipe through whoever it is angry at. A Vent at it stuns it.

**Fights.** Floors change with the phase in the yard, the hall, the temple and the gorge (`yard_1`, `hall_1`, `temple_1`, `gorge_1` and so on, laid by `ARENAS`, remembered in the facts `floor_<point>`). A Vent on the back of the Behemoth goes down the chimney. Everybody big has attacks for an encore.

**Relics:** Kettle (Behemoth), Last Door (King), Bet's Lantern (Sunkeeper), Shift Nine (Old Grist), Old Forty (Old Forty), First Match (hidden behind the middle fall in the gorge).

**Secrets:** the match behind the fall, the last shelf at the top of the tree, the table in the Winter Garden.
