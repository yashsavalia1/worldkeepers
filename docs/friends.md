# Playing with friends

One world, up to eight people, one story. How to start, how the story is shared, and what was really tested.

## Start

Everybody needs the same pack, see [how to play](how-to-play.md).

- **At home, in the same network:** one of you opens the world, presses Esc and then *Open to LAN*. The others press **Friends** on the title screen and find it there. When the host leaves, everybody leaves, and the world is saved.
- **A server that stays on:** everything is in `Worldkeepers-server-….zip` on the release page, the five steps are in its `README.txt`. The first start asks the owner to accept Minecraft's EULA. That is your decision, so no script here does it for you.

Keep `allow-flight=true` in `server.properties`. Mounts, hooks and springs keep people in the air for longer than a normal server allows, and it would throw them out.

## What belongs to all, what is yours

| Shared by everybody | Your own |
| --- | --- |
| The story: which world is open, what was decided, who was saved | Class, level, skills, title, feats |
| Quests: one starts or finishes a step, all have it | The reward of every quest, also if you were dead or not there |
| Votes: everybody online is asked | What you wear, your mount, your talks with people |
| Bosses: stronger with every fighter near them | What a boss gives you, if you were in the fight |

- **Votes** last a minute at most. A tie goes to whoever rang for it. Nobody waits for somebody who has left.
- **Bosses:** if one of you dies, the fight goes on for the others. Run back and join in. Only when nobody is left does it start over.
- **Travel:** everybody goes through doors alone. You can be in different worlds at the same time.
- **Somebody new** joins the story where it is now and has all open quests.

## Leaving, crashes, bad moments

You can leave at any time, also in a fight, on a mount, in a dream or in the last scene. After coming back you stand on firm ground with your own body and your own camera. Fights start over, scenes go on or offer themselves again.

The world saves itself every minute, and soon after anything that moves the story. If the computer dies, you lose a minute at most.

## Tested so far (23 December)

`python3 tools/friends.py` plays with two scripted players on a dedicated server, in a new save each time. "Killed" means that the process is ended hard, without a word, and started again.

| Proven | How |
| --- | --- |
| Every world for the first time | Alone and as two, all eleven and the Night Shift, ten seconds each: no crash, nobody thrown out, no error in the log |
| Votes | Two opinions, a tie, no answer, somebody leaves or comes back |
| Quests | Both at the same person, rewards also for the dead and the absent, paid once |
| Bosses | Stronger for two, both see the bar, one dies, one leaves, both are paid. Killed right after the win: win and pay stay |
| The finale | Everybody leaves, killed in four places: it goes on where it was |
| Ending, credits, the morning after | One leaves, killed in each: both wake up at home, with everything |
| Raid, fair, shift | One evening for two, one dies, one leaves, killed in each: nothing lost, both paid, nothing left standing |
| Asleep, on the way, in a memory | Leaving and killed: awake on firm ground |
| Seven accessories, nine animals, post, price board | Kept after leaving, dying and being killed. When the owner of an animal goes, the friend behind stands safely |
| A chest filled seconds before the computer dies | The nine diamonds are in it |
| The pocket house | Folded from inside, from 4,000 steps away and with a friend looking into the chest, killed while and after folding: chest, furnace and what lies on the floor stay. After a crash the old house may still stand there too |
| Everything from the pantry, paper round, derby | Used by both, one leaves |
| Long play | Four rounds through all worlds: 1 to 11 ms per step (50 is the limit), an automatic save takes about 15 ms, memory does not grow, the save is 85 MB |
| Somebody new takes over | Ada fetches the clapper of the Great Bell and never comes back. Bo joins, hangs it, and the story goes on |

The finished pack 0.2.0 was played the same way, with its own mods on the server: the whole story from the first quest to the last answer on 24 different routes, in every second one the player leaves for good again and again and somebody new goes on alone. Then the last fight, the ending and the credits for two, an evening, and every world for the first time. Again on another pack: `python3 tools/friends.py pack FILE.mrpack`. Xaero's Minimap is left out there, it only starts in Minecraft's own server.

In the pack your things lie in a grave when you die.

Not proven yet: two real game windows side by side, and a slow line of 120 ms.

You can stop a server, or save and quit, also while new land is being made. Six stops and three times alone: each over within three seconds, with chest, bag, place and the last blocks as before.

## With real games

These need a real window, on the Linux box: `python3 tools/friends/box.py HOST PACK.mrpack [now] SCENE...`. `now` takes today's code with the mods of the pack.

- `owner`: a copy of somebody's own world (`~/owner-copy/NAME/` there) opens, keeps everything and mends its buildings.
- `duel`: NEARLY beaten with mouse and keys alone, with the first hour's sword, coat and meals.
- `both`, `bench`: two games do the first quest and One Short at the same moment.
- `grave`, `graves`: everything comes back out of the own grave, also after a death over the void.
- `arrive_a`, `arrive_b`, `arrive_c`: a new player in every world, What now? and the big map, the light leads to the giver.
- `lan`: a guest in a world that was opened to the network.
- `light`: What now? leads to a part on the floor first. `sun`: a hanging house's ladder and a geyser of the temple.
