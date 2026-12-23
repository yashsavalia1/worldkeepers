# Writing content

One Python file per world: `content/<ns>.py`. `python3 tools/gen.py <ns>` checks it and turns it into textures, models, buildings and data. Nobody edits generated files. The Java engine reads the result ([ENGINE.md](ENGINE.md)).

Namespaces: `worldkeepers` (shared: Drafts, common materials, class items), `firstmark` (Overworld), `museum`, `workshop`, `buried_sun`, `last_migration`, `sleeping_kingdom`, `bone_orchard`, `borrowed_moon`, `seventh_expedition`, `false_heaven`, `empty_throne`, `links` (everything that names two worlds).

```python
from wk import *
W = world('buried_sun', 'The Buried Sun', act=1, ...)
```

**Ids.** A bare id means: this file, else `worldkeepers`, else vanilla. Where an item is meant (recipes, loot, drops, shops, goals, gifts), a bare name that we and Minecraft both have, like `paper`, is an error: write `'minecraft:paper'` or `'worldkeepers:paper'`. Blocks in buildings, zones and traits and the `look` of an attack keep ours. Other worlds: `'buried_sun:embersteel'`. A world never names another world. Only `links`, `firstmark`, `museum`, `workshop` and `empty_throne` may.
**Text** is plain English inside the file. **Colours** are `'#rrggbb'`. **Everything not listed here is an error,** so typos fail the check.

## World and terrain

```python
world(ns, name, act, subtitle='', gen=..., sky=..., zones=[...], gauge=None, music='ns', arrival='build id', tint='#hex')
```

| `gen(kind, **)` | |
| --- | --- |
| kind | `hills` · `cavern` (floor and roof of rock) · `islands` (floating) · `quilt` (square plots at different heights) · `plateau` (cliffs, void outside) · `void` · `sea` |
| `base=64, amp=12, rough=.5, scale=90` | height of the ground |
| `roof=140, roof_amp=20` | cavern only |
| `fluid='water', level=50` | optional |
| `stone='block', deep='block', edge=1200` | rock; `edge`: beyond this radius the ground breaks up into paper and void, omit for endless |

`sky(day=True, time=6000, fog='#', sky='#', stars=False, light=0.1, sun=True, fog_near=.., fog_far=.., clouds=False)`; `time` set means time stands still.

`zone(id, name, where, top, under, stone=None, amp=None, base=None, grass='#', water='#', scatter=[...], spawns=[...], particles=None, sound=None)`
`where`: `ring(r0,r1)` · `sector(deg0,deg1)` · `patch(weight)` (noise) · `below(y)` · `above(y)`. First match wins, the last zone is the default.
`scatter`: `sc(block_or_prefab, chance, count=1, on=None, y='surface'|'roof'|'any')`, chance per chunk.
`spawns`: `sp(mob, weight, group=(1,3), night=False)`.

`gauge(id, name, low=0, high=100, start=0, colors=('#','#','#'), text=('Cold','','Hot'))` draws the bar of the world's rule. Java moves it.

## Blocks

`block(id, name, look, colors, **)`

- **look:** stone bricks tiles planks log metal plate grate cloth quilt carpet glass ice dirt sand gravel grass moss paper chalk blueprint letters bone crystal ore rust baize parquet marble plaster roof_tiles leaves lamp lantern plant flower crop vine web smooth stripes checker circuit scales wax gold
- **shape:** `cube` `pillar` `set` (also makes `_stairs _slab _wall`) `plant` `tall_plant` `pane` `carpet` `leaves` `ladder` `fence` `door` `prop` (give `model=[B(...)]`, 0..16) `falling`
- hard=1.5 blast light=0 glow=False sound='stone' tool='pickaxe' slip bounce climb solid=True drops='self'|item|None
- `ore=(item, height0, height1, veins)` also places it in this world
- `use='ns:name'`: right click runs a Java hook, or just sends that signal to quests. `text='...'`: right click shows it
- `step='gauge:+5'`, `step='hurt:1'`, `step='effect:slowness:2'`

## Items

- `item(id, name, shape, colors, lore='', kind='material', use=None, stack=64)`; kind: material key curio tool letter
- **shape:** ingot gem shard dust coin button cloth thread feather bone tooth letter book key tag bottle jar bell gear seed fruit root bread bowl meat egg lamp mask cord map ticket stone ring charm horn compass hook whistle flask boots pin seal cup heart leaf flower tool
- `food(id, name, shape, colors, hunger=6, sat=.8, effects=[('speed',30,0)], lore='')`
- `family(id, name, style, colors, metal=, boss=, puzzle=, text='what the family does', sword='name', bow=, staff=, daggers=, hammer=, catalyst=, alt={'sword':'greatsword'})`. `style`: ember felt dream bone moon plate seraph state clock tack. Mechanics live in Java.
- `relic(...)`: a weapon there is only one of, see [Relics](#relics)
- `armour(id, name, colors, heavy='name', medium='name', light='name', effect='java id', text='')`
- `accessory(id, name, shape, colors, effect='java id or vanilla:effect', text='')`
- `recipe(out, n, 'item*4', 'item*1', ..., at='hand'|'forge'|'cook')` shapeless, renewable
- `loot(id, [('item', min, max, chance), ...])`

## Sky, land and light

- **sky**: `fog_far` how far one sees before most of it is haze (300 thick, 1000 clear), the land and buildings over 18 high go on to the horizon by themselves. `fog_near` pushes the haze a little away. `haze` colour of a band above the horizon. `rays` 0 to 1 beams around the sun (.5 by day). `moon` its size (26, 0 none). `aurora` two colours, at night there is one anyway. `clouds=True` blocky clouds above the tallest towers. `time` and `sun=False` make a dark world: golden lamps, blue shade, twice as many lamps on the roads.
- **gen**: `drama` 0 to 3 is mountains, canyons, spires, arches and floating rocks together, 1 is usual. `spires`, `arches`, `canyons`, `floats` set one of them, `zone(drama=)` one zone. `roads=False` none, `road=[blocks]` from the worn middle to the edge, also per zone.
- **site**: `at=[dx, dz]` and `rise` a fixed place measured from the arrival building. `road=False` no road goes there.
- Every eight minutes comes a moment of a minute and a half: a gust with mist by day, shooting stars at night.

## Relics

```python
relic(id, name, type, colors, skill='Heads Up', text='what it does, one or two sentences', lore='a dry line', cooldown=240, model=[B(...), ...])
```

Working example: `relic('makers_mark', ...)` in `content/worldkeepers_helpers.py` and `combat/MakersMark.java`.

A relic is a finished thing. `lore` says who made it or why the boss keeps it. Before you invent one, look at the others: no two may look, sound or work alike.

- **type** decides how it handles: sword greatsword scythe (summoner) bow crossbow cannon (archer) staff spellbook daggers throwing gauntlets (assassin) hammer spear shield flail (guardian) catalyst totem. `daggers` and `gauntlets` are drawn in both hands, model one. `text`: only what is special, the type explains itself.
- **colors**: metal, wood or grip, trim. The brightest one colours trails, the key and the name.
- **model**: boxes, 16 = one block. **The grip is the origin, the shaft goes up along +y, everything is wide along x and thin along z. Front is -z: that side is seen in the inventory and in your own hand. An edge, beak or arrow points to +x.** Crossbow and cannon: the barrel goes up along +y, x is across, -z is the top. Shield: middle at the origin. Book, catalyst, totem: stand on y=0.
- Good tips at y: dagger 14, sword 24, greatsword, hammer 28 to 35, spear, staff, scythe 30 to 34, down to -10 (-16 for long shafts). Larger is allowed and drawn smaller.
- `B(..., glow=True)` shines in the dark. `B(..., turn=('z', 45))` turns a box around its own middle: x, y or z, 22.5 or 45 or minus that. Diamonds, crossed blades and curves come from this.
- `gen.py <ns> look`, part "In the hand": the picture in the inventory and what you see while you hold it. Look at it. Without a model you get a plain one of that type.
- The first time somebody carries it: fanfare, name, a line to everybody. It can be lifted at the forge like any weapon. Lost ones can be made again there, at the tier they had, for the price of a family weapon. Never put a relic into `recipe()`.

```java
Relic.add("buried_sun:kettle", new Power() { ... });   // in init() of your world. All moments: combat/Power.java
```

`skill` returns true when it did something, only then the cooldown starts. Tools: `Blows` (who is hit, damage, push, stun, shots, `later`, `repeat`, `count(p, "slam", 3)` for every third, `keep(p, "key", ArrayList::new)` to remember things until death) and `Vis` (light). `Relic.refresh(p, s)` makes the skill ready at once. A thrown thing: `Shot.ITEM` with `shot.item(stack)`, size .5 is a knife, 1.8 an anvil. Press X, in the test `CombatTests` every skill runs once on dummies.

Every family also has a scythe, gauntlets, a flail and a cannon. Their names are in `MORE` in `tools/wk.py`, a name given to `family()` wins. `WK_BENCH=1 python3 check test Forge` plays every weapon, relic and quirk on dummies and prints good hits per second on one, on three together, and the hardest blow (`BENCH` in build/gametest.log). It fails when a weapon is worth less than half or more than twice the usual.

**Quirks** (`combat/Quirks.java`) are what the former owner left in a found weapon or piece of armour: a habit, a repair, never a magic word. Each belongs to the duty of one world, and things from there have it more often. `Quirks.find(player, "buried_sun", act, quality)` gives a finished find, quality 0 to 2. `Quirks.roll(stack, random, luck)` puts one to three on an item, `Quirks.of(stack)` reads them. At the forge coins buy new ones. Chests, elites, minibosses and encores already give them, and a dropped one gets its light and sound by itself.

## Creatures

```python
mob('emberling', 'Emberling', body=[...], hits=5, hurts='normal', speed=1.0, mood='hostile', move='walk',
    size=1.0, box=(.8,1.2), traits=[...], attacks=[...], drops=[('embersteel_nugget',0,2,.6)], voice='metal', gesture='bite', text='')
```

`hits` = good hits needed with gear of this act. `hurts`: light normal heavy brutal. The engine turns both into numbers.
`mood`: hostile neutral shy calm. `move`: walk hop fly swim still roll climb float. `gesture`: bite charge throw grab spit shell.

**Bodies.** Pixels, 16 = one block. y up, front is -z, feet at y=0. `P(name, at=(x,y,z), boxes=[B((x,y,z),(w,h,d),'#colour','pattern', glow=False)], parent=None, rot=(0,0,0), role=None)`: `at` is the joint in model space, box corners are relative to it.
Patterns: plain fur feathers scales metal rust cloth bone wood stone paper chalk skin face:<calm|angry|sleepy|old|none> eyes stripes spots glow glass letters.
Roles animate by themselves: body head jaw leg arm wing tail spin bob sway ear.
Presets (all take colours and return a list you can add to): `person(skin,hair,top,legs,style='coat|apron|dress|uniform|robe|armour|rags',hat=None,hair_style='short|long|bun|bald|beard',age='adult|child|old',extra=[])`, `quad(color,color2,length=14,height=10,leg=8,head='cow|dog|goat|horse|bird|none',horns=,tail=,pattern=)`, `bird(...)`, `bug(color,color2,legs=6,shell=True)`, `blob(color,size=12,eyes=True)`, `fish(...)`, `floater(...)`, `golem(color,color2,height=40,pattern='stone')`.

**Traits:** front_armour back_weak only_moves_unseen only_moves_seen ambush climbs steals flees_light flees splits:<mob>:<n> explodes grows invisible_far leaves:<block> blanks (turns blocks to paper for a while) stuck_after_charge heals_in:<block> pack follows_player weak:<gesture or 'fire'> immune:<'fire'|'arrows'|'magic'> guards knock (front opens when used) shoves carries drains:<gauge> reforms

**Attacks:** `atk(kind, windup=20, cooldown=60, range=3, power=1.0, tell=None, pose='raise', color='#', effect=None, gauge=0, say=None, **)`. During the wind-up the danger is drawn on the ground. `tell` is a comic word in the air ("DUCK!").

| kind | extra |
| --- | --- |
| `melee` | arc=90 |
| `charge` | speed=1.2, length=14 |
| `leap` | radius=3 |
| `shoot` | look='item id', count=1, spread=10, speed=1.2, homing=False, arc=False |
| `slam` | radius=5, rings=1 (shock ring to jump over) |
| `lines` | count=3, length=16, width=2 |
| `cone` | angle=60 |
| `beam` | length=20, sweep=60, ticks=40 |
| `rain` | count=8, radius=10, look='block id' |
| `pull` `push` | radius=8 |
| `grab` | ticks=40 |
| `summon` | mob, count=3 |
| `blink` | behind=True |
| `zone` | radius=4, ticks=100, every=10, look='particle' |
| `heal` | amount=.05 |
| `guard` | ticks=40 |
| `safe` | gaps=3, radius=24: everything hurts except marked spots |
| `dark` | ticks=80 |
| `custom` | hook='ns:name' |

**Bosses:** `boss(id, name, title='', body, hits=150, phases=[phase(at=1.0, attacks=[...], traits=[], say='')...], start='line', end='line', drops=[...], music='boss', arena=16, first=[('solar_core',2)], point=True, pair=None, mercy=False, **mob fields)`. `at` = share of health where the phase begins. Minibosses: `miniboss(...)`, same fields, `hits=45`.
A boss waits at its mark `boss:<id>`, wakes when a player comes near or a quest says so, and can be fought again by using the arena stone the engine puts at `mark('rematch:<id>')`.

## Buildings

A building is a function that draws on a `Grid`.

```python
@build('temple', size=(80,60,80), front='south')        # y=0 is the ground level, use base=(cx,ground,cz) to move the anchor
def temple(g):
    g.cyl(40,0,40, r=30, h=1, m='basalt_tiles')
    g.mark('boss:sunkeeper', 40,1,30)
```

Untouched cells keep the landscape. `air` carves. A material is an id with states (`'oak_stairs[facing=north]'`), or `mix(('a',6),('b',2))`, `ramp(y0,y1,'a','b')`, `weather('a','a_cracked','moss')`.

| Tool | |
| --- | --- |
| Shapes | box hollow walls floor cyl tube ring sphere dome cone pyramid line path disc fill(cells,m) |
| Parts | arch window door gable hip spire battlement column buttress stairs spiral ladder bridge balcony railing chimney terrace |
| Life | table chair bed shelf stove lamp_post hanging_lamp crates barrels rug banner fountain market_stall garden tree(kind,h) bush rocks |
| Meta | mark(name,x,y,z) light(x,y,z) rotate mirror paste(other_grid,x,y,z) noise erode |

**Marks:** `npc:<id>` `boss:<id>` `rematch:<id>` `mob:<id>[:n]` `chest:<loot>` `point:<name>` `item:<id>` (lies there, for quests) `gate:<ns>` `sign:<text>` `spawn` (players arrive here).

- `site(build, name, dist, bearing=None, y='surface'|number|'roof'|'floor', pad=10, icon='tower', hint='', safe=False, known=False)`: exactly once within 1,000 blocks of arrival. Bearing 0 is north in every save, and a site stands within about 4 degrees of its bearing, up to 24 where the land forces it, so texts may name directions. Leave 120 degrees or 250 blocks between big ones.
- `repeat(build, every=14, zones=None, chance=.6, y='surface')`: anywhere, about one per `every`×`every` chunks, never on a site.
- `prefab(id, size)` like `build`, small, for `scatter`.

`python3 tools/gen.py <ns> look` writes `build/look/<ns>.png`: every building from an angle, every creature, item and block. **Look at it once and fix what is ugly.** `gen.py <ns> walk` says which marks cannot be reached on foot.

## People and talk

```python
npc('oda', 'Oda Brenn', 'Furnace keeper', look=person(...), at='mark', voice=.9, idle=['short line', ...], shop=[('coal*4','embersteel*1'), ...],
    talk=[
      node(when={'quest:cold_line':'new'}, text=["My daughter sleeps in her coat now.", "Can you get the west furnace running before dark?"],
           ask=[opt('I will look at it.', do=['start:cold_line']), opt('Who are you?', goto='who')]),
      node('who', text=['...'], ask=[...]),
      node(text=['fallback line'])
    ])
```

- The first node whose `when` is true opens. Named nodes open only by `goto`. At most three short sentences per node.
- `when` keys: a fact `'buried_sun:resolution': 'free'` (or a list, or `'unknown'`), `'quest:<id>': 'new'|'active'|'done'|'step:<step>'`, `'item:<id>': 3`, `'level': 10`, `'class': 'mage'`, `'flag:<x>': True` (per player).
- `do`: `start:<quest>` `signal:<id>` `set:<fact>=<value>` `flag:<x>` `give:<item>*2` `take:<item>*2` `xp:50` `shop` `vote:<id>` `wake:<boss>` `warp:<ns or site>` `sound:<id>` `popup:<text>` `say:<text>` `spawn:<mob>*3` `effect:<name>:<sec>:<amp>` `resident:<npc>` (moves to the workshop)

## Quests

```python
quest('cold_line', 'The Cold Line', cat='main', giver='oda', why='One sentence why it matters.', act=1,
  steps=[step('valve','Craft a relief valve', goal='craft:relief_valve', pin='mines'),
         step('fit','Fit it to the west line', goal='use:west_line', pin='stoke', done=['say:...'])],   # words=['...']: what somebody of another world says when a talk:... or bring:... step leads to them
  reward=['embersteel*8','xp:200'], then='two_leads', needs={...})
```

- cat: main world class discovery mastery. Goals: `talk:<npc>` `kill:<mob>*5` `boss:<id>` `have:<item>*4` `bring:<item>*4>npc` `craft:<item>` `visit:<site or point>` `use:<block>` `signal:<id>*n` `fact:<k>=<v>` `vote:<id>`.
- `any=True` on two neighbouring steps: both open at once.
- `part='pump_handle'`: a thing that lies at an `item:` mark and is used up in this step. The light leads there for as long as a player has none, then to the pin.
- The main quest of a world ends in `vote:<id>`. `vote('egg', 'What happens to the egg?', keep=choice('Contain it','what happens','who pays'), free=..., share=..., fact='resolution', do={'free':[...]})`.
- `collect(id, name, [item texts or npc names...], shape, colors, n=24, reward=[...], text='')` makes a collectible set with one skill point, hidden at `point:` marks and in chests.

## What changes afterwards

`change(when={'resolution':'free'}, ops=[...])`; ops: `swap(site,{'lamp_on':'lamp_off'})` `put(site, build)` `gone(npc)` `move(npc,'point:x')` `spawn(npc,'point:x')` `skylook(sky(...))` `stop_spawn(mob)` `add_spawn(zone, sp(...))`.
