"""What the friends do. Each scene gets a list to put its processes into, so that none is ever left running."""
import json, os, re, shutil, signal, subprocess, time
from pathlib import Path
import friends
from friends import Client, Late, Server, free_port, ok, scene


def two(games, fresh=True, names=("Ada", "Bo")):
    s = Server(fresh); games.append(s)
    for n in names: s.join(n)
    s.ticks(25)
    s.cmd("", "gamemode survival @a")
    s.cmd("", "gamerule doDaylightCycle false")
    return s


def words(s, who):
    """Everything somebody was told since the last time, as one text."""
    x = s.seen(who)
    return "\n".join(x["chat"]) + "\n" + json.dumps(x["last"])


def sane(s, who, where=""):
    """Nothing on this player is left from a scene that is over."""
    w = s.who(who)
    ok(f"{who} is safe {where}", not w["dead"] and w["hp"] > 0 and not w["wall"] and w["camera"] == "" and w["odd"] == [] and w["mode"] == "survival" and w["ground"], w)
    return w


@scene()
def hello(games):
    """Two scripted players meet on a dedicated server and one comes back."""
    s = two(games)
    ok("the environment is a dedicated server", s.kind == "dedicated", s.kind)
    s.leave("Bo"); s.ticks(5)
    ok("nothing is remembered about somebody who left", "Bo" not in str(s.cmd("", "list")))
    s.join("Bo"); s.ticks(20)
    sane(s, "Ada"); sane(s, "Bo")
    s.stop()


@scene()
def fights(games):
    """A boss for two: one dies, one leaves, one comes back, both are paid."""
    s = two(games)
    for n in BOSSES:
        ns = n.split(":")[0]
        print("   ", n)
        s.cmd("", "effect clear @a"); s.cmd("", "effect give @a resistance infinite 4 true")
        s.at("Ada", n); s.ticks(20); s.at("Bo", n, 2); s.ticks(20)
        w = s.wake("Ada", n)
        if ok("it wakes", w != "none" and w.get("awake"), w) is False: continue
        s.ticks(60); w = s.boss("Ada", n)
        ok("it is stronger for two", w["group"] > 1.5, w)
        ok("both see its bar", len(w["bar"]) == 2, w["bar"])
        s.hit("Ada", n, .2); s.hit("Bo", n, .2); s.ticks(5)
        s.cmd("", "effect clear Bo"); s.kill_player("Bo"); s.ticks(20)
        w = s.boss("Ada", n); ok("one dies, it goes on for the other", w != "none" and w["awake"] and w["bar"] == ["Ada"], w)
        s.respawn("Bo"); s.ticks(60); print("     Bo woke up in", s.who("Bo")["ns"], s.who("Bo")["pos"])
        s.leave("Bo"); s.ticks(10)
        bag = s.bag("Ada")
        for _ in range(60):
            r = s.hit("Ada", n, .4); s.ticks(12)
            if r == "none" or r["state"] == "KNEEL" or s.facts(n.replace(":", ":boss_")): break
        s.ticks(60)
        ok("Ada wins", s.facts(n.replace(":", ":boss_")) != {}, (r, s.boss("Ada", n)))
        got = {k: v - bag.get(k, 0) for k, v in s.bag("Ada").items() if v != bag.get(k, 0)}
        ok("Ada is paid", got, got)
        s.join("Bo"); s.ticks(30)
        b = s.bag("Bo")
        ok("Bo helped and is paid on coming back", any(k in b for k in got), b)
        sane(s, "Ada"); sane(s, "Bo")
        s.cmd("", "clear @a")
    s.stop()


def back(s, *who):
    for n in who: s.join(n)
    s.ticks(100)


@scene()
def long(games):
    """Laps through all worlds for two. What is bigger after each lap?"""
    s = two(games)
    s.cmd("", "gamerule doMobSpawning true")
    for w in WORLDS: s.fact(f"{w}:gate", "open")
    s.cmd("", "effect give @a resistance infinite 4 true"); s.cmd("", "effect give @a saturation infinite 0 true")
    seen = []
    for lap in range(4):
        for n in ["firstmark", *WORLDS]:
            s.go(n, "Ada", "Bo")
            t = s.stats(); ok(f"{n} arrives without a stop", t["over200"] == 0 or lap == 0 or t["max"] < t["frozen"] + 250, {k: t[k] for k in ("avg", "p99", "max", "over200", "frozen", "gc", "stalls")})
            s.ticks(500); t = s.stats()
            if lap == 1: print(f"     {n:20} avg {t['avg']:6} p99 {t['p99']:6} max {t['max']:6} (nothing at all ran for {t['frozen']}, clearing memory {t['gc']})  {t['entities']} entities  {t['most'][:3]}", *t["stalls"][:2], sep="\n            ")
            ok(f"{n} runs at under 25 ms", t["avg"] < 25, t["avg"])
        s.go("firstmark", "Ada", "Bo")
        s.ticks(400); t = s.stats(); s.save("x"); d = s.disk()
        seen.append((t, d)); print("     an automatic save, in ms:", s.parts(), "again:", s.parts())
        print(f"     lap {lap}: {t['mb']} MB, {t['entities']} entities, {t['chunks']} chunks, save {d['total']} KB")
    a, b = seen[1][0], seen[3][0]
    for k, v in b["statics"].items():
        was = a["statics"].get(k, 0)
        if v > was + 5: print(f"     grows: {k} {seen[0][0]['statics'].get(k, 0)} {was} {seen[2][0]['statics'].get(k, 0)} {v}")
    print("     biggest:", dict(sorted(seen[3][1].items(), key=lambda x: -x[1])[:14]))
    ok("memory does not grow lap after lap", b["mb"] < a["mb"] * 1.25 + 40, [x[0]["mb"] for x in seen])
    s.stop()


def meet(games, late=0):
    """A dedicated server with a real game on it, and a scripted friend."""
    s = Server(); games.append(s); s.view(8, 8)
    s.pace("on"); port = free_port(); s.port(port)
    if late: port = Late(port, late).port
    a = Client("Ada"); games.append(a); a.gate = port
    ok("Ada gets in", a.join(port)); s.join("Bo")
    s.cmd("", "gamemode survival @a"); s.cmd("", "gamerule doDaylightCycle false"); s.cmd("", "time set 3000")
    s.cmd("", "effect give @a resistance infinite 4 true"); s.cmd("", "gamerule sendCommandFeedback false")
    s.ticks(40)
    return s, a


@scene(real=1)
def together(games):
    """A real game and a friend: weapons, armour, the same person, a boss, a death, a lost connection, a mount for two, titles."""
    s, a = meet(games)
    n = "workshop:nearly"; s.fact("workshop:gate", "open")
    s.at("Ada", "firstmark:marta"); s.at("Bo", "firstmark:marta", 2); time.sleep(3)
    hammer = next(w for w in s.weapons() if w.endswith("_hammer")); sets = s.armours()
    s.cmd("", f"item replace entity Bo weapon.mainhand with {hammer}"); s.cmd("", f"item replace entity Ada weapon.mainhand with {next(w for w in s.weapons() if w.endswith('_sword'))}")
    for slot in ("head", "chest", "legs", "feet"):
        piece = next((x for x in sets if x.split("|")[1] == slot and x.split("|")[2] == "1"), None)
        if piece: s.cmd("", f"item replace entity Bo armor.{slot} with {piece.split('|')[0]}")
    s.wear("Bo"); s.ticks(40); a.screen(); a.face("Bo")
    st = a.state(); o = st["others"][0] if st["others"] else {}
    ok("Ada sees Bo's weapon", hammer in o.get("mainhand", ""), o); ok("and Bo's armour", all(k in o for k in ("head", "chest", "legs", "feet")), o)
    a.photo("together_1_meet"); a.hold("attack", 30); time.sleep(.45); a.shot("together_2_swing"); time.sleep(1.5)

    s.talk("Bo", "firstmark:marta"); s.talk("Ada", "firstmark:marta"); time.sleep(1)
    ok("Ada talks to Marta while Bo does", a.state()["screen"] == "TalkScreen", a.state()["screen"]); a.shot("together_3_talk")
    s.bye("Bo"); time.sleep(.5); ok("Bo leaves, Ada talks on", a.state()["screen"] == "TalkScreen", a.state()["screen"])
    s.bye("Ada"); time.sleep(.5); ok("Ada is free again", a.state()["screen"] == "", a.state()["screen"])

    s.at("Ada", n); s.at("Bo", n, 2); time.sleep(4); s.wake("Ada", n); time.sleep(3)
    ok("Ada sees the bar", a.state()["bars"] != [], a.state()["bars"]); a.photo("together_6_boss")
    s.cmd("", "effect clear Ada"); s.kill_player("Ada"); time.sleep(1.5); ok("Ada sees the end", a.state()["screen"] == "DeathScreen", a.state()["screen"]); a.shot("together_7_dead")
    ok("Bo fights on", s.boss("Bo", n)["bar"] == ["Bo"], s.boss("Bo", n))
    a.respawn(); a.until("wakes up", lambda x: x["hp"] > 0 and x["screen"] == "", 20); time.sleep(3)
    x = a.state(); ok("no bar and no music are left", x["bars"] == [] and x["music"] == "null", x)
    s.at("Ada", n, 2); time.sleep(3); a.disconnect(); time.sleep(3)
    x = a.state(); ok("nothing is left on the title screen", "pos" not in x, x)
    a.join(a.gate); time.sleep(4); x = a.state()
    ok("Ada is back in the fight", x["bars"] != [] and x["camera"] == "" and x["tint"] == 0, x); a.photo("together_8_back")
    s.cmd("", "effect give Ada resistance infinite 4 true")
    for _ in range(40):
        r = s.hit("Bo", n, .4); s.ticks(12)
        if r == "none": break
    time.sleep(2); ok("they win", r == "none", r); a.shot("together_9_won"); time.sleep(4)
    x = a.state(); ok("and it is quiet again", x["bars"] == [] and x["music"] == "null", x)

    s.at("Bo", "firstmark:marta", 4); s.at("Ada", "firstmark:marta", 8); time.sleep(3)
    ok("Bo rides", s.mount("Bo", "centipede")); s.behind("Ada", "Bo"); time.sleep(1.5); a.photo("together_10_mount")
    ok("Ada sits behind Bo", a.state()["vehicle"] != "", a.state()); s.leave("Bo"); time.sleep(1.5)
    ok("Ada stands when Bo has gone", a.state()["vehicle"] == "", a.state())
    s.stats(); s.ticks(200); t = s.stats(); ok("the server keeps its pace", t["avg"] < 25 and t["over200"] == 0, {k: t[k] for k in ("avg", "p99", "max", "over200")})
    print("     server", {k: t[k] for k in ("avg", "p99", "max", "mb")}, " Ada's fps", a.state()["fps"])
    a.stop(); s.stop()


@scene(real=1)
def latency(games):
    """120 ms away: does a guard that is right on your own screen still count?"""
    for trip in (0, 120):
        s, a = meet(games, trip); s.leave("Bo")
        sword = next(w for w in s.weapons() if w.endswith("_sword"))
        s.cmd("", f"item replace entity Ada weapon.mainhand with {sword}")
        s.tp("Ada", "", 0, 200, 0); s.cmd("", "execute in minecraft:overworld run fill -12 199 -12 12 199 12 stone"); s.tp("Ada", "", .5, 200, .5); time.sleep(3)
        foe = "buried_sun:cinderling"
        s.cmd("Ada", "tp @s 0.5 200 0.5 0 0"); a.look(0, 0); s.foe("Ada", foe, 2); time.sleep(1)
        print("     ping", trip, "->", s.ping("Ada"))
        good = {}
        for off in (-6, -5, -4, -3, -2, -1, 0, 1):
            won = 0
            for _ in range(3):
                s.cmd("", "effect give Ada instant_health 1 5 true"); a.popups()
                a.react(foe, "use", off); s.perform("Ada", foe, 0)
                words = []
                for _ in range(16): time.sleep(.12); words += a.popups()
                won += any("CLANG!" == w for w in words)
                a.react("", "use", 0); s.ticks(10)
            good[off] = won
        print(f"     {trip} ms: parries of 3 when pressed so many ticks from the blow on screen: {good}")
        a.stop(); s.stop()


@scene(real=1, server=False)
def alone(games):
    """The usual way to play: a world of one's own. To the title and back, the plug pulled in a fight, load times."""
    c = Client("Ada"); games.append(c)
    empty = c.statics()
    t = time.time(); c.create("one", "real"); c.wait("server", 120)
    c.until("is in the world", lambda s: s.get("pos") and s["screen"] == "", 120); print(f"     a new world takes {time.time() - t:.0f} s")
    time.sleep(6); c.photo("alone_1_first")
    for w in WORLDS: c.s_fact(f"{w}:gate", "open")
    c.s_cmd("", "effect give @a resistance infinite 4 true"); c.s_cmd("", "give @a diamond 9")
    for w in ("buried_sun", "last_migration", "sleeping_kingdom", "borrowed_moon", "bone_orchard", "false_heaven", "empty_throne"):
        c.s_warp("Ada", w); c.until(f"arrives in {w}", lambda s: s.get("ns") == w and s["screen"] == "", 40); time.sleep(4)
    t = time.time(); c.disconnect(); c.wait("stopped", 60); time.sleep(2); print(f"     leaving takes {time.time() - t:.0f} s")
    left = {k: v for k, v in c.statics().items() if v != empty.get(k, 0)}
    print("     still in memory on the title screen:", left)
    ok("no old world is still in memory", not [k for k in left if any(x in k for x in ("Plan.LIVE", "Sched", "WHERE", "READY", "CORDS"))], left)
    t = time.time(); c.load("one"); c.wait("server", 120); c.until("is back", lambda s: s.get("pos") and s["screen"] == "", 120); print(f"     loading takes {time.time() - t:.0f} s")
    w = c.s_who("Ada"); ok("safe where Ada left", w["ns"] == "empty_throne" and w["odd"] == [] and w["ground"], w)
    n = "workshop:nearly"; c.s_at("Ada", n); time.sleep(3); c.s_wake("Ada", n); time.sleep(3)
    c.s_hit("Ada", n, .3); print("     save takes", c.s_save("x"), "ms"); c.cut()
    c = Client("Ada", fresh=False); games.append(c)
    c.load("one"); c.wait("server", 120); c.until("is back", lambda s: s.get("pos") and s["screen"] == "", 120); time.sleep(5)
    w = c.s_who("Ada"); ok("safe after the plug was pulled", not w["dead"] and w["ground"] and c.s_bag("Ada").get("minecraft:diamond") == 9, w)
    b = c.s_boss("Ada", n); ok("the boss waits, whole", b != "none" and b["hp"] == b["max"], b); c.photo("alone_2_back")
    c.stop()


@scene()
def fresh(games):
    """New saves: everybody enters every world for the first time, stands there for ten seconds and leaves. Alone, then for two."""
    for who in (("Ada",), ("Ada", "Bo")):
        s = two(games, names=who); s.view(8, 8); s.pace("on")   # what is loading has only so many ticks, so they must be real ones
        for n in ["firstmark", *WORLDS, "night_shift"]:
            s.go(n, *who)
            s.ticks(200)
            for p in who: sane(s, p, f"in {n}, {len(who)} on the way")
            t = s.stats(); print(f"       {n:20} avg {t['avg']:6} max {t['max']:6} ms (nothing at all ran for {t['frozen']} ms, clearing memory took {t['gc']} ms), {t['entities']} entities, {t['mb']} MB", *t["stalls"], sep="\n           ")
        if len(who) > 1: print("     200 scratch writes, in ms:", s.scratch(200))
        s.stop()


@scene()
def evening(games):
    """An evening for two in a new save: a raid, the fair, a shift. In each of them one dies or leaves, and then the process dies."""
    s = two(games); both = ("Ada", "Bo")
    s.cmd("", "give @a diamond 9"); s.cmd("", "give @a worldkeepers:coin 20"); s.cmd("", "effect give @a resistance infinite 4 true")

    def crash(what):
        nonlocal s
        s.save(); time.sleep(1.5); s.crash()
        s = Server(False, "server2"); games.append(s)
        for p in both: s.join(p)
        s.ticks(120)
        for p in both: rich(p, f"after a crash {what}")

    def rich(p, where):
        sane(s, p, where); ok(f"{p} has lost nothing {where}", s.bag(p).get("minecraft:diamond") == 9, s.bag(p))

    # --- the raid
    for i, p in enumerate(both): s.at(p, "firstmark:first_stone", 2 + i)
    s.ticks(100); before = {p: s.bag(p) for p in both}
    ok("the raid comes", s.happen("raid", "Ada") is True); s.ticks(80); e = s.event()
    ok("it begins when both are ready", e["on"] == "on", e)
    s.until("the first wave is here", lambda: s.event()["wave"] == 1, 400, 20); s.ticks(60)
    # Ada stands elsewhere, or she would pick up what Bo drops.
    s.at("Ada", "firstmark:kitchen"); s.ticks(10); s.kill_player("Bo"); s.ticks(5); s.respawn("Bo"); s.ticks(20)
    ok("the raid goes on when Bo has died", s.event()["on"] == "on", s.event())
    s.at("Bo", "firstmark:first_stone", 3); s.ticks(60); print("     a grave:", s.grave("Bo")); s.ticks(5)
    for _ in range(4): s.cmd("", "execute at Bo run tp Bo @e[type=item,distance=..30,limit=1,sort=nearest]"); s.ticks(20)
    print("     Bo fetches what lay there:", s.bag("Bo"), {k: v for k, v in s.near("Bo", 20).items() if k == "minecraft:item"})
    rich("Bo", "after dying in the raid")
    s.leave("Ada"); s.ticks(60); s.join("Ada"); s.ticks(60); rich("Ada", "after leaving in the raid"); s.at("Ada", "firstmark:first_stone", 2)
    s.until("the second wave is here", lambda: s.event()["wave"] == 2 or not s.fell("Ada") and False, 1200, 20); s.ticks(40)
    crash("in the raid"); e = s.event()
    ok("the raid is still on, in the same wave or the next", e["now"] == "raid" and e["wave"] >= 2, e)
    for i, p in enumerate(both): s.at(p, "firstmark:first_stone", 2 + i)
    s.until("the raid is over", lambda: s.event()["now"] == "" or s.fell("Ada") is None, 6000, 20); s.ticks(60); e = s.event()
    ok("nothing of the raid is left", e["staged"] == 0 and e["crated"] == 0, e)
    for p in both:
        b = s.bag(p); ok(f"{p} is paid for the raid", b.get("worldkeepers:coin", 0) > before[p]["worldkeepers:coin"] and b.get("events:tenth_sack") == 1, b); rich(p, "after the raid")
    print("     the raid:", s.facts("events:raid"), {p: s.bag(p) for p in both})

    # --- the fair
    ok("the fair comes", s.happen("fair", "Ada") is True); s.ticks(60)
    for p in both: s.camp(p)
    # They step out as the ground under their stalls gets loaded.
    s.until("the people of the fair come", lambda: len(s.event()["people"]) >= 7, 600, 20); e = s.event(); ok("everybody of the fair is there once", len(e["people"]) >= 7 and set(e["people"].values()) == {1}, e)
    coins = s.bag("Bo")["worldkeepers:coin"]
    ok("both pay for a game", s.pay("Ada", "bell") and s.pay("Bo", "pots")); s.ticks(10)
    ok("Ada rings the bell", s.win("Ada", "bell") is True); s.ticks(5); ok("and gets three tickets", s.bag("Ada").get("events:fair_ticket") == 3, s.bag("Ada"))
    s.leave("Bo"); s.ticks(20); s.join("Bo"); s.ticks(60); rich("Bo", "after leaving in a game"); ok("Bo has the money back", s.bag("Bo")["worldkeepers:coin"] == coins, (coins, s.bag("Bo")))
    ok("Bo pays again", s.pay("Bo", "pots")); s.ticks(5)
    crash("at the fair"); e = s.event()
    ok("the fair is still there, everybody once", e["now"] == "fair" and len(e["people"]) >= 7 and set(e["people"].values()) == {1}, e)
    ok("Bo has the money back after the crash", s.bag("Bo")["worldkeepers:coin"] == coins, (coins, s.bag("Bo"))); ok("Ada keeps the tickets", s.bag("Ada").get("events:fair_ticket") == 3, s.bag("Ada"))
    s.camp("Bo"); s.ticks(20); ok("Bo finds the bean", s.pay("Bo", "pots") and s.win("Bo", "pots")); s.ticks(5)
    s.signal("Ada", "events:fair_no"); s.ticks(40); e = s.event()
    ok("the fair leaves nothing behind", e["now"] == "" and e["staged"] == 0 and set(e["people"]) <= {"events:effie"}, e)

    # --- the shift
    s.fact("night_shift:gate", "open"); s.go("night_shift", "Ada", "Bo")
    for p in both: rich(p, "in the museum after closing")
    home = {p: s.who(p)["pos"] for p in both}
    away = lambda p: max(abs(a - b) for a, b in zip(s.who(p)["pos"], home[p]))

    def work(what, test, who=both):
        for _ in range(4000):
            w = s.work(*who)
            if test(w): return w
            s.ticks(4)
        ok(what, False, w)

    s.clock_in("Ada"); s.ticks(20); ok("both are on shift", all(s.work(p)[p] for p in both), s.work("Ada"))
    work("round two", lambda w: w["round"] >= 2 and "creatures=" in w["Ada"] and "creatures=0" not in w["Ada"])
    s.kill_player("Bo"); s.ticks(5); ok("Bo sits it out, Ada works on", s.work("Ada")["Ada"] and not s.who("Bo")["dead"], s.who("Bo"))
    work("round three", lambda w: w["round"] >= 3 and "creatures=" in w["Ada"])
    s.leave("Bo"); s.ticks(40); s.join("Bo"); s.ticks(60); rich("Bo", "after leaving in a shift")
    ok("Bo stands where the clock is, with pay", away("Bo") < 4 and s.bag("Bo").get("night_shift:overtime", 0) > 0, (home, s.who("Bo"), s.bag("Bo")))
    work("a fight in round four", lambda w: w["round"] >= 4 and "creatures=" in w["Ada"] and "creatures=0" not in w["Ada"], ("Ada",))
    s.cmd("", "effect clear Ada"); s.ticks(40); gold = s.bag("Ada")
    for _ in range(30):
        held = s.robbed("Ada")
        if s.bag("Ada") != gold: break
        s.ticks(10)
    print("     a thief holds", held, "now Ada has", s.bag("Ada"))
    s.save(); time.sleep(1.5); s.crash()
    s = Server(False, "server2"); games.append(s)
    for p in both: s.join(p)
    s.ticks(120); w = sane(s, "Ada", "after a crash in a shift"); ok("Ada stands where the clock is", w["ns"] == "night_shift" and away("Ada") < 4, (home, w))
    b = s.bag("Ada"); ok("Ada has lost nothing to the thief", all(b.get(k, 0) >= n for k, n in gold.items()), (gold, b))
    s.clock_in("Ada"); s.ticks(20); work("round three again", lambda w: w["round"] >= 3 and "creatures=" in w["Ada"])
    for p in ("Bo", "Ada") * 4:   # some notes let one of them survive a blow
        if away(p) >= 4: s.kill_player(p); s.ticks(5)
    s.ticks(60)
    for p in both: rich(p, "after the last shift") if p == "Bo" else sane(s, p, "after the last shift")
    ok("both are home and paid", all(away(p) < 4 and s.bag(p).get("night_shift:overtime", 0) > 0 for p in both), [(s.who(p)["pos"], s.bag(p)) for p in both])
    t = s.stats(); print("    ", {k: t[k] for k in ("avg", "p99", "max", "mb", "entities")}, *t["stalls"], sep="\n       ")
    s.stop()


@scene()
def story(games):
    """The whole story, first quest to last answer, twelve times: with other choices, and in every second one the player leaves for good again and again and somebody new goes on alone."""
    run, out = friends.ROOT / "build/story", friends.OUT / "story.txt"; shutil.rmtree(run, ignore_errors=True); out.unlink(missing_ok=True)
    os.environ.setdefault("WK_ROUTES", "12")
    cmd = friends.server(friends.TESTS); g = friends.Game("server", [*cmd[:1], f"-Dwk.out={out}", *cmd[1:]], run)
    try: g.p.wait(1500)
    except subprocess.TimeoutExpired: pass
    lines = out.read_text().splitlines() if out.exists() else []
    print("\n".join("     " + l[:170] for l in lines if l.startswith(("OK", "STUCK", "CRASH", "never"))))
    bad = [l for l in g.errors() if not re.search(r"Cannot (put|swap) |cannot go to |has no place|No place called", l)]   # it is played on flat ground, without houses
    ok("no error in the log", not bad, bad[:5])
    ok("every route reaches its ending", g.p.poll() == 0 and sum(l.startswith("OK") for l in lines) >= 12, f"ended with {g.p.poll()}")


@scene()
def stops(games):
    """The server stops six times while new land is being made around Ada. Each time it is over soon, and chest, bag and place are as before."""
    s = two(games, names=("Ada",)); s.cmd("", "effect give Ada resistance infinite 4 true")
    for i in range(1, 7):
        x = 6000 * i; s.cmd("", "clear Ada"); s.cmd("", f"give Ada emerald {i}"); s.tp("Ada", "", x + .5, 201, .5)
        put = lambda: "Changed" in str(s.cmd("", f"setblock {x} 200 0 stone")) and "Changed" in str(s.cmd("", f"setblock {x + 1} 200 0 chest"))
        if not s.until("the ground is there", put, 4000, 2): break
        s.cmd("", f"item replace block {x + 1} 200 0 container.0 with diamond {i}"); s.tp("Ada", "", x + .5, 201, .5); s.ticks(2); was = s.who("Ada")["pos"]
        s.keep_time(); t = time.time()
        try: s.quit()
        except RuntimeError: pass
        try: s.p.wait(60)
        except subprocess.TimeoutExpired: s.p.send_signal(signal.SIGQUIT); time.sleep(3); s.cut(); ok(f"stop {i} is over within a minute", False, f"see {s.log}"); return
        print(f"     stop {i} took {time.time() - t:.1f} s"); s = Server(False, f"server{i + 1}"); games.append(s); s.join("Ada"); s.ticks(5)
        w, inside = s.who("Ada"), str(s.cmd("", f"data get block {x + 1} 200 0 Items"))
        ok(f"stop {i}: chest, bag and place are as before", f"count: {i}," in inside and s.bag("Ada").get("minecraft:emerald") == i and max(abs(a - b) for a, b in zip(w["pos"], was)) < 2, (inside, s.bag("Ada"), was, w["pos"]))
    s.stop()


def asked(c, when):
    """The game must open a world without a warning first."""
    time.sleep(3); q = c.state()["screen"]
    ok(f"{when} a world asks nothing first", q not in ("BackupConfirmScreen", "ConfirmScreen"), q)
    if q in ("BackupConfirmScreen", "ConfirmScreen"): print("     it asks:", c.press("I know what I'm doing!|Proceed|Yes"))


@scene(real=1, server=False)
def question(games):
    """As a player does it: a new world on Minecraft's own screen, back to the title, and in again."""
    c = Client("Ada"); games.append(c); c.make(); c.until("the screen for a new world", lambda s: s["screen"] == "CreateWorldScreen", 60); time.sleep(1)
    print("     pressed on:", c.press("Create New World")); asked(c, "making"); c.wait("server", 120); inside = lambda s: s.get("pos") and s["screen"] == ""
    c.until("is in the new world", inside, 120); time.sleep(3); was = c.s_who("Ada")["pos"]; c.s_cmd("", "give Ada emerald 3")
    c.pause(); time.sleep(1); print("     pressed on:", c.press("Save and Quit to Title")); c.wait("stopped", 60); time.sleep(4); c.shot("question_title"); time.sleep(1); c.load("New World"); asked(c, "loading"); c.wait("server", 60); c.until("is back", inside, 60); time.sleep(2)
    ok("everything is there", c.s_bag("Ada").get("minecraft:emerald") == 3 and max(abs(a - b) for a, b in zip(c.s_who("Ada")["pos"], was)) < 3, (c.s_who("Ada"), was)); c.stop()


@scene(real=1, server=False)
def home(games):
    """Alone in one's own world: flies into new land, fills a chest, sets blocks, and saves and quits to the title while the land is being made. Three times."""
    c = Client("Ada"); games.append(c); c.create("land", "real"); c.wait("server", 120); inside = lambda s: s.get("pos") and s["screen"] == ""
    c.until("is in the world", inside, 120); time.sleep(4); c.s_cmd("", "effect give Ada resistance infinite 4 true")
    for i in range(1, 4):
        c.s_cmd("", "clear Ada"); c.s_cmd("", f"give Ada emerald {i}")
        for k in range(8): c.s_tp("Ada", "", 5000 * i + 30 * k + .5, 220, .5); time.sleep(.2)
        x = 5000 * i + 210; end = time.time() + 40; c.s_cmd("", f"tp Ada {x}.5 240 0.5")
        while "Changed" not in str(c.s_cmd("", f"setblock {x} 200 0 stone")) and time.time() < end: c.s_tp("Ada", "", x + .5, 220, .5); time.sleep(.1)
        c.s_cmd("", f"setblock {x + 1} 200 0 chest"); c.s_cmd("", f"item replace block {x + 1} 200 0 container.0 with diamond {i}"); c.s_tp("Ada", "", x + .5, 201, .5); time.sleep(.3)
        c.s_cmd("", f"setblock {x} 200 1 gold_block"); c.s_cmd("", f"setblock {x} 200 -1 gold_block"); was = c.s_who("Ada")["pos"]; t = time.time()
        try: c.ask("c:disconnect", seconds=45); c.wait("stopped", 45)
        except RuntimeError as e: ok(f"quit {i} is over in under thirty seconds", False, e); return
        t = time.time() - t; ok(f"quit {i} is over in under thirty seconds: {t:.1f} s", t < 30); time.sleep(1)
        c.load("land"); asked(c, "loading"); c.wait("server", 60); c.until("is back", inside, 60); time.sleep(1.5)
        w, there = c.s_who("Ada"), str(c.s_cmd("", f"data get block {x + 1} 200 0 Items")); gold = [str(c.s_cmd("", f"execute if block {x} 200 {z} gold_block")) for z in (-1, 1)]
        ok(f"quit {i}: chest, bag, place and the last blocks are there", f"count: {i}," in there and c.s_bag("Ada").get("minecraft:emerald") == i and max(abs(a - b) for a, b in zip(w["pos"], was)) < 2 and all("passed" in g for g in gold), (there, c.s_bag("Ada"), was, w["pos"], gold))
    odd = [l[:200] for l in c.log.read_text(errors="replace").splitlines() if re.search(r"wrong location|failed to load|missing", l, re.I) and "Missing sound for event: minecraft:" not in l]
    ok("nothing in the log about wrong, unreadable or missing land", not odd, odd[:6]); c.stop()


@scene()
def chest(games):
    """Ada puts something into a chest, the world saves itself, and the process dies. It has to be in the bag or in the chest."""
    s = two(games, names=("Ada",)); s.at("Ada", "firstmark:first_stone", 2); s.ticks(60)
    x, y, z = (int(v // 1) for v in s.who("Ada")["pos"]); y += 3
    s.cmd("", "give Ada diamond 9"); s.cmd("", f"setblock {x} {y} {z} chest"); s.save("x"); time.sleep(11)
    s.cmd("", f"setblock {x + 1} {y} {z} stone"); s.save(); t = time.time()   # the game wrote this piece of land and does not want to again for ten seconds
    s.cmd("", "clear Ada diamond"); s.cmd("", f"item replace block {x} {y} {z} container.0 with diamond 9")
    s.save(); t = time.time() - t; time.sleep(3); s.crash(); ok("the second save came within ten seconds", t < 9, t)
    s = Server(False, "server2"); games.append(s); s.join("Ada"); s.ticks(60)
    inside = str(s.cmd("", f"data get block {x} {y} {z} Items")); ok("nine diamonds are left", (s.bag("Ada").get("minecraft:diamond", 0) == 9) != ("count: 9" in inside), (s.bag("Ada"), inside))
    s.stop()


SPARKLE = "minecraft:diamond"


@scene()
def things(games):
    """What came last, for two: seven accessories, the pocket house, the nine animals, the post and the price board."""
    s = two(games)
    for w in WORLDS: s.fact(f"{w}:gate", "open")
    a, b = s.wear("Ada"), s.wear("Bo")
    ok("both wear seven things", all(a) and all(b) and len(a) == len(b) == 7, (a, b))
    s.ticks(20); s.leave("Bo"); s.ticks(5); s.join("Bo"); s.ticks(20)
    ok("Bo still wears them after coming back", s.worn("Bo") == b, s.worn("Bo"))
    s.kill_player("Bo"); s.ticks(5); s.respawn("Bo"); s.ticks(60)
    ok("and after dying", s.worn("Bo") == b, s.worn("Bo"))

    # A meadow of stone, high up, for a house each.
    s.cmd("", "execute in minecraft:overworld run forceload add 990 990 1060 1010"); s.ticks(40)
    s.cmd("", "execute in minecraft:overworld run fill 985 199 985 1015 199 1015 stone"); s.cmd("", "execute in minecraft:overworld run fill 1020 199 985 1050 199 1015 stone")
    s.tp("Ada", "firstmark", 1000.5, 200, 1008.5); s.tp("Bo", "firstmark", 1035.5, 200, 1008.5); s.ticks(20)
    s.cmd("", "execute as @a at @s run tp @s ~ ~ ~ 180 0"); s.ticks(5)
    s.cmd("", "effect give @a resistance infinite 4 true")

    def house(p):
        s.cmd("", f"item replace entity {p} weapon.mainhand with pantry:pocket_house"); s.ticks(45); r = s.item(p); s.ticks(5); return r
    print("     houses:", house("Ada"), house("Bo"))
    ok("each has a house with a chest", s.chest("Ada") == {} and s.chest("Bo") == {}, (s.chest("Ada"), s.chest("Bo")))
    s.chest("Ada", SPARKLE, 7); s.chest("Bo", "minecraft:emerald", 3)
    s.tp("Bo", "firstmark", 1002.5, 200, 1008.5); s.ticks(5); s.chest("Bo", "open"); s.ticks(5)
    house("Ada"); w = s.who("Bo")
    ok("folding it shuts the chest a friend looks into", "Chest" not in w["menu"], w["menu"])
    ok("nothing falls out", s.near("Ada", 20).get("minecraft:item", 0) == 0 and s.chest("Ada") == "none", s.near("Ada", 20))
    sane(s, "Bo", "after the house went"); time.sleep(12); s.ticks(60); s.crash()
    s = Server(False); games.append(s); back(s, "Ada", "Bo")
    ok("a crash after folding: seven things are still worn", s.worn("Ada") == a and s.worn("Bo") == b, (s.worn("Ada"), s.worn("Bo")))
    if s.chest("Ada") == "none": house("Ada")
    ok("and what was in the house is still there", s.chest("Ada") == {SPARKLE: 7}, s.chest("Ada"))
    s.tp("Bo", "firstmark", 1035.5, 200, 1008.5); s.ticks(10)
    ok("the friend's house stands", s.chest("Bo") == {"minecraft:emerald": 3}, s.chest("Bo"))

    s.tp("Bo", "firstmark", 1035.5, 200, 1012.5); s.tp("Ada", "firstmark", 1033.5, 200, 1012.5); s.ticks(10)
    for k in "goose stove snail bed centipede hare seven moth seat".split():
        up = s.mount("Ada", k); s.ticks(10); two_up = s.behind("Bo", "Ada"); s.ticks(10)
        v = (s.who("Ada")["vehicle"], s.who("Bo")["vehicle"])
        ok(f"{k}: Ada rides" + (", Bo behind her" if v[1] else ", no place for two"), up and v[0] != "", (up, two_up, v))
        s.leave("Ada"); s.ticks(20); w = sane(s, "Bo", f"when the {k} and its owner go"); ok("Bo stands", w["vehicle"] == "" and "worldkeepers:mount" not in s.near("Bo", 30), (w, s.near("Bo", 30)))
        s.join("Ada"); s.ticks(20); w = sane(s, "Ada", f"after leaving on the {k}"); ok("Ada stands", w["vehicle"] == "", w)

    s.go("workshop", "Ada", "Bo")
    s.ticks(200); s.cmd("", "clear @a"); s.leave("Bo"); s.ticks(5)
    s.cmd("", "item replace entity Ada weapon.mainhand with diamond 5"); s.use("Ada", "workshop:post"); s.menu("Ada", 27); s.ticks(5)
    ok("a parcel leaves for a friend who is away", SPARKLE not in s.bag("Ada"), s.bag("Ada"))
    s.join("Bo"); s.ticks(20); s.use("Bo", "workshop:post"); s.menu("Bo", 0); s.menu("Bo", 0); s.ticks(5)
    ok("and arrives once", s.bag("Bo").get(SPARKLE) == 5, s.bag("Bo"))
    for p in ("Ada", "Bo"): s.cmd("", f"give {p} workshop:raincress 16"); s.use(p, "workshop:trade")
    for p in ("Ada", "Bo", "Ada", "Bo"): s.menu(p, 0)
    c = [s.bag(p).get("worldkeepers:coin", 0) for p in ("Ada", "Bo")]
    ok("both sell at the same board, nothing is sold twice", min(c) > 0 and all("workshop:raincress" not in s.bag(p) for p in ("Ada", "Bo")), c)
    s.stop()


def text(x): return " ".join(map(str, x)) if isinstance(x, list) else str(x)


@scene()
def house(games):
    """Out, in, away, restart, crash: chest, furnace and what lies on the floor stay."""
    def start(fresh=False):
        s = Server(fresh); games.append(s); s.pace("on", "fly"); s.join("Ada"); s.ticks(90)
        s.cmd("", "gamemode survival @a"); s.cmd("", "gamerule doMobSpawning false")
        return s
    s = start(True)
    x, y, z = 400, 150, 400
    def ground(s, x, z):
        s.cmd("", f"tp Ada {x} {y + 1} {z}"); s.ticks(20)
        s.cmd("", f"fill {x - 14} {y - 1} {z - 14} {x + 14} {y - 1} {z + 14} stone"); s.cmd("", f"fill {x - 14} {y} {z - 14} {x + 14} {y + 9} {z + 14} air")
        s.cmd("", f"tp Ada {x}.5 {y} {z}.5 0 0"); s.ticks(5)
    def stand(s): s.cmd("", f"tp Ada {x}.5 {y} {z}.5 0 0"); s.ticks(5)
    def press(s):
        s.cmd("", "item replace entity Ada weapon.mainhand with pantry:pocket_house"); s.ticks(45); s.ask("s:seen", "Ada")
        r = s.use("Ada", "pantry:pocket_house"); s.ticks(1)
        if r is not True: print("     it answers", s.ask("s:seen", "Ada"))
        return r
    def back(s, when):
        """After a crash there may be a house too many or half of one, but what was in it is on the ground or in the paper."""
        stand(s); s.ticks(60); there = lambda: "diamond" in text(s.cmd("", f"data get block {chest} Items"))
        if there() and press(s) is not True or not there(): ground(s, x, z); s.cmd("", "kill @e[type=item]"); stand(s)
        if press(s) is True and not there(): press(s)
        full(s, when)
    chest, oven, floor = f"{x + 2} {y + 1} {z + 7}", f"{x + 1} {y + 1} {z + 7}", f"{x}.5 {y + 1}.2 {z + 5}.5"
    def full(s, when, there=True):
        s.ticks(20)
        c, o, e = text(s.cmd("", f"data get block {chest} Items")), text(s.cmd("", f"data get block {oven} Items")), text(s.cmd("", f"execute positioned {floor} run data get entity @e[type=item,distance=..6,limit=1,sort=nearest] Item"))
        n = text(s.cmd("", f"execute positioned {floor} if entity @e[type=item,distance=..12]"))
        if there:
            ok(f"{when}: the chest is as it was", "diamond" in c and "11" in c, c)
            ok(f"{when}: the furnace is as it was", "iron" in o and "coal" in o, o)
            ok(f"{when}: the floor is as it was", "emerald" in e and "7" in e, (e, n))
        else: ok(f"{when}: nothing is left behind", "diamond" not in c and "iron" not in o and "emerald" not in e, (c, o, e))
    ground(s, x, z)
    ok("a house unfolds", press(s) is True)
    s.cmd("", f"item replace block {chest} container.4 with diamond 11")
    s.cmd("", f"item replace block {oven} container.0 with raw_iron 9"); s.cmd("", f"item replace block {oven} container.1 with coal 3")
    s.cmd("", f'summon item {floor} {{Item:{{id:"minecraft:emerald",count:7}},PickupDelay:32767,Age:-32768}}')
    full(s, "new")
    # asleep inside, everything goes off
    s.cmd("", f"tp Ada {x - 1}.5 {y + 1} {z + 5}.5"); s.ticks(5); s.leave("Ada"); s.ticks(40); s.stop()
    s = start()
    w = s.who("Ada"); ok("Ada wakes up inside", abs(w["pos"][0] - x) < 3 and abs(w["pos"][2] - z - 5.5) < 3 and abs(w["pos"][1] - y - 1) < .6 and not w["wall"], w)
    full(s, "after a restart")
    ok("folds from inside", press(s) is True); full(s, "folded", False)
    w = s.who("Ada"); ok("Ada stands on the ground", not w["wall"] and w["hp"] > 0, w)
    s.stop(); s = start(); stand(s)
    ok("unfolds after a restart", press(s) is True); full(s, "folded over a restart")
    # from very far away, where nothing of it is loaded
    ground(s, 4000, 4000); s.ticks(400)
    press(s); s.ticks(200)
    stand(s); s.ticks(60); full(s, "folded from far away", False)
    stand(s); ok("unfolds after the long way", press(s) is True); full(s, "folded from far away and out again")
    # the plug is pulled while it folds far away
    ground(s, 4000, 4000); s.ticks(400); s.save(); time.sleep(1.5); ok("begins to fold far away", press(s) is True); s.save(); time.sleep(1.5); s.crash(); s = start()
    back(s, "a crash while folding far away")
    # the plug is pulled just after folding
    s.save("x"); s.ticks(5)
    ok("folds", press(s) is True); s.crash(); s = start()
    back(s, "a crash after folding")
    s.crash(); s = start()
    back(s, "a crash after unfolding")
    s.stop()


@scene(real=2)
def windows(games):
    """Two real games next to each other. What each sees of the other: gear, effects, talk, ballot, chat, title, boss, death, a lost connection."""
    s, a = meet(games); s.leave("Bo")
    b = Client("Bo"); games.append(b); ok("Bo gets in", b.join(a.gate))
    s.cmd("", "gamemode survival @a"); s.cmd("", "effect give @a resistance infinite 4 true")
    s.at("Ada", "firstmark:marta"); s.at("Bo", "firstmark:marta", 2); time.sleep(4)
    arms = {"Ada": next(w for w in s.weapons() if w.endswith("_sword")), "Bo": next(w for w in s.weapons() if w.endswith("_hammer"))}
    sets = s.armours()
    for i, p in enumerate(arms):
        s.cmd("", f"item replace entity {p} weapon.mainhand with {arms[p]}"); s.wear(p)
        for slot in ("head", "chest", "legs", "feet"):
            piece = next((x for x in sets if x.split("|")[1:] == [slot, str(i)]), None)
            if piece: s.cmd("", f"item replace entity {p} armor.{slot} with {piece.split('|')[0]}")
    s.ticks(40); a.screen(); b.screen(); a.face("Bo"); b.face("Ada")
    for g, other in ((a, "Bo"), (b, "Ada")):
        o = (g.state()["others"] or [{}])[0]
        ok(f"{g.name} sees {other}'s weapon and armour", arms[other] in o.get("mainhand", "") and all(k in o for k in ("head", "chest", "legs", "feet")), o)
    a.photo("windows_1_ada"); b.photo("windows_2_bo")
    b.hold("attack", 30); time.sleep(.45); a.shot("windows_3_swing"); time.sleep(1.5); b.hold("use", 25); time.sleep(.9); a.shot("windows_4_heavy"); time.sleep(1.5)
    see = lambda want: ok(f"both see {want or 'the world'}", a.state()["screen"] == b.state()["screen"] == want, (a.state()["screen"], b.state()["screen"]))
    s.talk("Ada", "firstmark:marta"); s.talk("Bo", "firstmark:marta"); time.sleep(1); see("TalkScreen")
    s.bye("Ada"); s.bye("Bo"); time.sleep(.5); see("")
    b.chat("Hello there"); time.sleep(.7); ok("Ada reads what Bo writes", any("Hello there" in l for l in a.lines()), a.lines()[:3])
    n = "workshop:nearly"; s.at("Ada", n); s.at("Bo", n, 2); time.sleep(4); s.wake("Ada", n); time.sleep(3)
    ok("both see the bar", a.state()["bars"] and b.state()["bars"], (a.state()["bars"], b.state()["bars"])); a.photo("windows_6_boss")
    s.cmd("", "effect clear Bo"); s.kill_player("Bo"); time.sleep(1.5); ok("Bo sees the end", b.state()["screen"] == "DeathScreen", b.state()["screen"]); a.shot("windows_7_friend_dead")
    b.respawn(); b.until("wakes up", lambda x: x["hp"] > 0 and x["screen"] == "", 20); s.at("Bo", n, 2); time.sleep(3)
    b.disconnect(); time.sleep(3); ok("Ada fights on", s.boss("Ada", n)["bar"] == ["Ada"], s.boss("Ada", n))
    ok("Bo gets in again", b.join(b.gate if "gate" in b.__dict__ else a.gate)); time.sleep(4); x = b.state()
    ok("Bo is back in the fight", x["bars"] != [] and x["camera"] == "" and x["tint"] == 0, x); b.photo("windows_8_back")
    for g in (a, b): print("    ", g.name, "fps", g.state()["fps"])
    a.stop(); b.stop(); s.stop()


def alike(s, a, when):
    """Every number of the server has to mean the same thing in the game."""
    mine, there, bad = a.numbers(), s.numbers(), []
    for r, names in there.items():
        here = mine.get(r, []); bad += [f"{r} {i}: {n or 'a hole'} is {(here[i:i + 1] or ['nothing'])[0] or 'a hole'}" for i, n in enumerate(names) if here[i:i + 1] != [n]]
    ok(f"the numbers of {len(there)} registries are the server's {when}", not bad, (len(bad), bad[:6]))


def button(c, label="Disconnect"):
    """Leaves as a player does it: Esc, then the button."""
    c.pause(); time.sleep(.5); c.press(label)


def every(s, a):
    """One of every kind of entity next to the player."""
    a.came(); total, made, cannot = len(s.numbers()["minecraft:entity_type"]), {}, {}
    for i in range(0, total + 9, 9):
        x = s.every("Ada", i, 9); made |= x["made"]; cannot |= x["not"]; s.ticks(4)
    time.sleep(2); came = a.came(); bad = {n: came.get(i, "never came") for i, n in made.items() if came.get(i) != n and n != "minecraft:marker"}   # Minecraft keeps markers to itself
    print(f"     {len(set(made.values()))} of {total} kinds of entity shown, not possible: {cannot}")
    ok("each of them is the same in the game", not bad and len(made) > 100, bad)


@scene(real=1)
def leave(games):
    """A real game joins a server and leaves by the button, three times, then is thrown out, plays alone, and loses the server and the line. The numbers of all registries are the server's while it is there and its own again afterwards."""
    def host(fresh, name):
        s = Server(fresh, name); games.append(s); s.view(6, 6); s.pace("on"); s.gate = free_port(); s.port(s.gate); return s

    def inside(when):
        ok(f"gets in {when}", a.join(s.gate)); s.cmd("", "gamemode creative Ada"); time.sleep(2); alike(s, a, when)

    def outside(when):
        a.until(f"is out {when}", lambda x: "pos" not in x, 60); now = a.numbers()
        ok(f"has its own numbers again {when}", now == own, [(r, i, x, y) for r in own for i, (x, y) in enumerate(zip(own[r], now[r])) if x != y][:6])

    s = host(True, "server"); a = Client("Ada"); games.append(a); own = a.numbers()
    for who, n in (("on the server", s.numbers()), ("in the game", own)):
        bad = [f"{r} {i} {x}" for r in n for i, x in enumerate(n[r]) if not x or x.endswith("TWICE")]; ok(f"one name for each number {who}", not bad, bad[:9])
    for i in (1, 2, 3):
        inside(f"for the {i}. time")
        if i == 1: every(s, a)
        button(a); outside(f"after the {i}. time")
    inside("before being thrown out"); s.kick("Ada", "Enough for today"); outside("after being thrown out"); ok("is told why", "Enough" in a.state().get("why", ""), a.state())
    a.create("one", "real"); a.wait("server", 120); a.until("is in a world of its own", lambda x: x.get("pos") and x["screen"] == "", 120); time.sleep(3)
    ok("has its own numbers there", a.numbers() == own); button(a, "Save and Quit to Title"); a.wait("stopped", 60); outside("after playing alone")
    inside("after playing alone"); s.stop(); outside("after the server stopped")
    s = host(False, "server2"); inside("on the server that is back")
    s.p.send_signal(signal.SIGSTOP); outside("after the line was silent"); s.p.send_signal(signal.SIGCONT)
    inside("after that"); button(a); outside("in the end"); a.stop(); s.stop()


@scene(real=1)
def older(games):
    """Only with WK_SERVER=NEW.mrpack: a game with the pack of before knocks on the new server. It is turned away, says why, and still works."""
    s = Server(); games.append(s); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada"); games.append(a); own = a.numbers(); a.connect(port)
    x = a.until("is turned away", lambda x: x["screen"] == "DisconnectedScreen" and x, 60) or {}; print("     it reads:", x.get("why")); time.sleep(1); a.shot("older_1_away"); time.sleep(.5)
    ok("the words name our mod", "worldkeepers" in x.get("why", "").lower(), x.get("why")); ok("has its own numbers still", a.numbers() == own)
    a.create("one", "real"); a.wait("server", 120); a.until("plays alone", lambda x: x.get("pos") and x["screen"] == "", 120); a.stop(); s.stop()


@scene(real=1)
def update(games):
    """Only with WK_SERVER=OLD.mrpack: a world made with the pack of before, stopped in the middle of a fight with helpers and shots about, is opened by the new server. Nothing is missing."""
    s = two(games); s.pace("on"); s.at("Ada", "firstmark:marta"); s.at("Bo", "firstmark:marta", 2); s.ticks(60); s.cmd("", "gamerule doMobSpawning false"); s.cmd("", "effect give @a resistance infinite 4 true")
    x, y, z = [int(v // 1) for v in s.who("Ada")["pos"]]; y += 6; chest = f"{x + 2} {y} {z}"
    s.cmd("", f"setblock {chest} chest"); s.cmd("", f"item replace block {chest} container.0 with {s.weapons()[0]}"); s.cmd("", f"item replace block {chest} container.1 with pantry:{s.pantry()[0]} 3")
    s.cmd("", f"summon armor_stand {x} {y + 1} {z} {{NoGravity:1b,Tags:[\"kept\"]}}"); s.cmd("", f"summon workshop:gluepot {x + 1} {y + 1} {z} {{NoAI:1b,PersistenceRequired:1b,Tags:[\"kept\"]}}")
    s.fact("buried_sun:gate", "open"); s.cmd("", "give Ada diamond 7"); s.cmd("", f"give Ada {s.weapons()[1]}"); s.cmd("", "give Bo emerald 3"); known = s.learn("Ada", s.classes()[0])
    look = lambda s: {"bag": s.bag("Ada"), "chest": str(s.cmd("", f"data get block {chest} Items")), "kept": str(s.cmd("", "execute as @e[tag=kept] run data get entity @s Tags")), "facts": s.facts("buried_sun:gate"), "Bo": s.bag("Bo")}
    was = look(s); n = s.numbers()["minecraft:entity_type"]
    for k in ("worldkeepers:shot", "worldkeepers:helper", "worldkeepers:shot TWICE", "worldkeepers:helper TWICE", "worldkeepers:mount"):
        if k in n: s.every("Bo", n.index(k), 1)   # each call clears the one before
    s.every("Bo", min(i for i, k in enumerate(n) if k.startswith("worldkeepers:")), 9); s.stop(); friends.PACK[:] = friends.OWN
    s = Server(False, "server2"); games.append(s); ok("the new server has the new names", "worldkeepers:combat_shot" in s.numbers()["minecraft:entity_type"]); s.pace("on"); port = free_port(); s.port(port)
    s.join("Bo"); a = Client("Ada"); games.append(a); ok("Ada gets in", a.join(port)); s.ticks(60); now = look(s)
    # A new version may give something, it must not take anything.
    for k in was: ok(f"{k} as before", was[k] and (all(now[k].get(i, 0) >= c for i, c in was[k].items()) if isinstance(was[k], dict) else now[k] == was[k]), (was[k], now[k]))
    ok("Ada can still do what Ada learnt", s.cast("Ada", known[0], "down") is not None)
    lost = [l[:220] for g in games for l in g.log.read_text(errors="replace").splitlines() if re.search(r"Skipping Entity|Unknown registry|unknown registry|Missing (data|registry)|missing entries", l)]
    ok("nothing in the logs about unknown things", not lost, lost[:5]); alike(s, a, "after the update"); button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


KEYS = ("Worldkeepers: What now?", "Worldkeepers: Journal", "Worldkeepers: Map", "Character and construction plan")


@scene(real=1)
def beginning(games):
    """The first ten minutes by the keys a player has: Marta, the book of classes, the weapon in the hand, what to do now, a hit on a target, a ride. build/friends/beginning_*.png"""
    s = Server(); games.append(s); s.view(8, 8); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada"); games.append(a); n = [0]
    def shot(label): time.sleep(.3); a.shot(f"beginning_{n[0]:02}_{label}"); n[0] += 1; time.sleep(.2); return a.state()
    def look(what, away):
        for _ in range(4):
            if s.gaze("Ada", what, away) != "again": break
            time.sleep(2.5)
        time.sleep(1)
    a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90); time.sleep(8); shot("arrived"); a.screen()
    s.cmd("", "gamemode survival Ada"); s.cmd("", "effect give Ada resistance infinite 4 true"); s.cmd("", "gamerule doDaylightCycle false"); s.cmd("", "time set 3000"); time.sleep(2)
    a.click("Worldkeepers: What now?"); time.sleep(1); shot("what_now_new"); a.screen()
    
    for i in range(6):   # she walks about
        look("firstmark:marta", 2.6); a.hold("use", 2); time.sleep(1.2)
        if a.state()["screen"] == "TalkScreen": break
    print("     clicks until she talks:", i + 1); ok("the use key opens a talk with Marta", a.state()["screen"] == "TalkScreen", a.state()["screen"]); shot("marta_talks")
    for _ in range(4):
        if a.state()["screen"] != "TalkScreen": break
        s.answer("Ada", 0); time.sleep(1.2)
    ok("her first answer opens the book of classes", a.state()["screen"] == "ClassScreen", a.state()["screen"]); shot("classes")
    a.point(-133, -60); time.sleep(.5); shot("class_picked"); print("     buttons:", a.press("Become .*")); time.sleep(1.5); x = shot("weapon"); bag = s.bag("Ada"); print("     bag:", bag)
    ok("no screen is in the way after the choice", x["screen"] == "", x["screen"]); ok("the weapon is there at once", sum(c for i, c in bag.items() if i in ("worldkeepers:keeper_" + w for w in ("sword", "bow", "staff", "daggers", "hammer", "catalyst"))) == 1, bag)
    ok("the coat as well", sum("keeper_medium" in i for i in bag) == 4, bag); [(time.sleep(1.2), shot(f"after_{i}")) for i in range(14)]
    for key, name in (("Worldkeepers: What now?", "what_now"), ("Character and construction plan", "plan"), ("Worldkeepers: Journal", "journal"), ("Worldkeepers: Map", "map")): a.click(key); time.sleep(1.3); shot(name); a.screen(); time.sleep(.3)
    s.cmd("", "time set 18000"); time.sleep(1.5); shot("night")
    s.cmd("", "time set 3000"); s.cmd("Ada", "summon minecraft:horse ~2 ~ ~ {Tame:1b,NoAI:1b,Tags:[\"r\"],SaddleItem:{id:\"minecraft:saddle\",count:1}}"); s.cmd("", "ride Ada mount @e[tag=r,limit=1]"); time.sleep(1); a.click("key.togglePerspective"); time.sleep(1); shot("ride_behind"); a.click("key.togglePerspective"); time.sleep(1); shot("ride_front"); a.click("key.togglePerspective")
    button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


@scene(real=1)
def tunnel(games):
    """The tunnel of the first road in another world, by night. build/friends/tunnel_*.png"""
    s = Server(seed=20261223); games.append(s); s.view(8, 8); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada"); games.append(a)
    a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90); time.sleep(3); a.screen()
    for c in ("gamemode spectator Ada", "gamerule doDaylightCycle false", "time set 15000"): s.cmd("", c)
    for i, (x, y, z, yaw, pitch) in enumerate(((326, 87, -666, 110, 5), (319, 87, -669, 110, 5), (319, 87, -669, 290, 5), (310, 87, -674, 110, 5), (330, 104, -655, 140, 35))):
        s.cmd("", f"tp Ada {x} {y} {z} {yaw} {pitch}"); time.sleep(9 if i == 0 else 3); a.photo(f"tunnel_{i}")
    a.stop(); s.stop()


@scene(real=1, server=False)
def owner(games):
    """A player's own world, a copy of it in ~/owner-copy/NAME/, in the player's own game: opens, keeps everything, saves, opens again and mends its buildings. build/friends/owner_*.png"""
    src = next(p for p in (Path.home() / "owner-copy").iterdir() if (p / "level.dat").exists()); user, uuid = "TehMasterYoshi", "a9f737f96bef401ab2fb271a49f1ce28"; grave = (120, 116, 195)
    c = Client(user, uuid=uuid); games.append(c); shutil.copytree(src, friends.OUT / user / "saves" / src.name); inside = lambda s: s.get("pos") and s["screen"] == ""; n = [0]
    def shot(label): time.sleep(.3); c.shot(f"owner_{n[0]:02}_{label}"); n[0] += 1; time.sleep(.3)
    def enter(when): t = time.time(); c.load(src.name); asked(c, when); c.wait("server", 120); ok(f"{when}: is in the world", c.until("is in the world", inside, 120)); print(f"     {when}: {time.time() - t:.0f} s")
    def leave(when): button(c, "Save and Quit to Title"); c.wait("stopped", 60); time.sleep(2); shutil.copytree(friends.OUT / user / "saves" / src.name, friends.OUT / f"world_{when}")
    def buried(): return str(c.s_cmd("", "execute if block {} {} {} yigd:grave".format(*grave)))
    enter("first"); time.sleep(5); w = c.s_who(user); print("     stands:", w); print("     bag:", c.s_bag(user)); shot("first"); c.screen(); time.sleep(.5)
    c.click("Worldkeepers: Journal"); time.sleep(1.5); shot("journal"); c.screen(); time.sleep(.5); leave("first")
    enter("second"); time.sleep(5); c.s_cmd("", f"gamemode spectator {user}"); c.s_cmd("", "gamerule doDaylightCycle false"); c.s_cmd("", "time set 6000"); c.s_cmd("", "weather clear"); d = json.loads((Path.home() / "owner-copy/sites.json").read_text())
    for name, (x, y, z) in {"grave": grave, **d}.items():
        c.s_cmd("", f"tp {user} {x - 24} {y + 34} {z - 24} -45 40"); time.sleep(3 if name == "grave" else 9); shot(name.split(":")[-1])
        if name == "grave": ok("the grave is there", "passed" in buried(), buried())
    time.sleep(15); c.s_cmd("", f"tp {user} 40 110 560 0 25"); time.sleep(12); shot("end"); c.s_cmd("", f"tp {user} {grave[0]} {grave[1] + 20} {grave[2]}"); time.sleep(5); ok("the grave is still there", "passed" in buried(), buried()); leave("second")
    odd = [l[:220] for l in c.log.read_text(errors="replace").splitlines() if re.search(r"wrong location|failed to load|Skipping Entity|unknown registry|missing entries|cannot be read", l, re.I)]
    ok("nothing in the log about unreadable things", not odd, odd[:6]); print("     mended:"); [print("     ", l[:260]) for l in c.log.read_text(errors="replace").splitlines() if " renewed; " in l]; c.stop()


def near(s, who, what, away=2.6):
    """Puts a player before a person or place, looking at it."""
    for _ in range(5):
        if s.gaze(who, what, away) != "again": return
        time.sleep(2.5)


def chat(s, players, who, shot, picks=()):
    """All of them use the same person at the same moment and answer at the same moment. picks: the first answers, else always the first one."""
    for _ in range(5):   # people walk about
        quiet = [(g, away) for g, away in zip(players, (2.4, 3)) if g.state()["screen"] != "TalkScreen"]
        if not quiet: break
        for g, away in quiet: near(s, g.name, who, away)
        time.sleep(.3); [near(s, g.name, who, away) for g, away in quiet]; time.sleep(.15); [g.hold("use", 2) for g, _ in quiet]; time.sleep(1.2)
    now = {g.name: g.state()["screen"] for g in players}; ok(f"{who} talks to {len(players)} at the same moment", set(now.values()) == {"TalkScreen"}, now); shot(who.split(":")[1])
    for i in range(9):
        talking = [g for g in players if g.state()["screen"] == "TalkScreen"]
        if not talking: break
        for g in talking: s.answer(g.name, picks[i] if i < len(picks) else 0)
        time.sleep(.9)
    for g in players: s.bye(g.name)
    time.sleep(.3)


def armed(s, players, shot):
    """The way to a weapon and a coat: Bram, Marta, the book of classes."""
    chat(s, players, "firstmark:bram", shot); chat(s, players, "firstmark:marta", shot)
    if any(g.state()["screen"] == "" for g in players): chat(s, [g for g in players if g.state()["screen"] == ""], "firstmark:marta", shot)
    now = {g.name: g.state()["screen"] for g in players}; ok("the book of classes is open for everybody", set(now.values()) == {"ClassScreen"}, now); shot("classes")
    for g, x in zip(players, (-133, -133)): g.point(x, -60)
    time.sleep(.5); print("     buttons:", [g.press("Become .*") for g in players]); time.sleep(2)
    for g in players: bag = s.bag(g.name); ok(f"{g.name} has a weapon and the coat", any("keeper_" in i and "medium" not in i for i in bag) and sum("keeper_medium" in i for i in bag) == 4, bag); g.slot(next((i for i in range(9) if "keeper_" in str(s.cmd("", f"data get entity {g.name} Inventory[{{Slot:{i}b}}].id"))), 0))


def fetch(s, g, ns, spot):
    """Back to the place of the fall and the things out of the grave by the use key."""
    s.tp(g.name, ns, *spot); time.sleep(1.5); r = s.front(g.name, "yigd:grave", 14); time.sleep(.8); g.hold("use", 2); time.sleep(1); g.slot(0); bag = s.bag(g.name); print("     out of the grave:", len(bag), "kinds of things", r); return bag


def beat(s, players, foe, home, shot, minutes=11, helpers="workshop:trestle"):
    """The fight, only with mouse and keys. Whoever falls gets up by the button and walks in again."""
    fallen = {g.name: 0 for g in players}; t = time.time(); seen = set(); low = {g.name: 99 for g in players}
    for g in players: g.duel(foe, helpers)
    while time.time() - t < minutes * 60:
        time.sleep(1); b = s.boss(players[0].name, foe)
        if b == "none" or s.facts(f"{foe.split(':')[0]}:boss_{foe.split(':')[1]}"): break
        if b.get("phase") not in seen: seen.add(b.get("phase")); print(f"     {time.time() - t:.0f} s: phase {b.get('phase')}, {b['hp'] / b['max']:.2f}, group {b.get('group')}"); shot(f"phase {b.get('phase')}")
        for g in players:
            x = g.state(); low[g.name] = min(low[g.name], x.get("hp", 99))
            if x["screen"] == "DeathScreen": fallen[g.name] += 1; shot(f"{g.name} fell"); g.duel(""); spot = s.who(g.name)["pos"]; g.respawn(); time.sleep(2.5); fetch(s, g, foe.split(":")[0], spot); g.duel(foe, helpers)
            elif x["screen"]: g.screen()
    took = time.time() - t; done = [g.duel("") for g in players]; b = s.boss(players[0].name, foe)
    print(f"     {took:.0f} s, fallen {fallen}, lowest hearts {low}, {done}"); shot("after the fight"); ok(f"{foe} is beaten by hand", s.facts(f"{foe.split(':')[0]}:boss_{foe.split(':')[1]}") != {}, b); return took


def upto(s, quest, step, facts=()):
    """Plays the story up to this step by command."""
    for _ in range(20):
        now = s.quest("Ada", quest)
        if f"step:{step}" in now or now == "done": break
        for f, v in facts: s.fact(f, v)
        s.step("Ada", quest); time.sleep(.6)
    return s.quest("Ada", quest)


@scene(real=2, server=False)
def lan(games):
    """A guest over the local network: Ada makes a world and opens it by the button, Bo comes in. They talk and take things at the same moment. Bo goes and comes again, Ada closes the world under Bo, opens it again, and Bo has everything. build/friends/lan_*.png"""
    a, b = Client("Ada", memory=2000), Client("Bo", memory=2000); games += [a, b]; n = [0]; two = [a, b]; inside = lambda x: x.get("pos") and x["screen"] == ""
    class S:   # the server is Ada's game
        def __getattr__(self, k): return lambda *x: getattr(a, f"s_{k}")(*x)
    s = S()
    def shot(label):
        for g in two: g.shot(f"lan_{n[0]:02}_{g.name}_{label.replace(' ', '_').replace(':', '')}")
        n[0] += 1; time.sleep(.2)
    def share():
        a.pause(); time.sleep(1); print("     buttons:", a.press("Open to LAN")); time.sleep(1); print("     buttons:", a.press("Start LAN World")); time.sleep(1.5); a.screen(); p = s.lan(); ok("the world is open to the network", p, p); return p
    own = b.numbers(); a.create("home", "real"); a.wait("server", 120); a.until("is in the world", inside, 120); time.sleep(5); a.screen(); s.cmd("", "gamerule doDaylightCycle false"); s.cmd("", "time set 3000"); port = share()
    ok("Bo gets in as a guest", b.join(port)); time.sleep(4); alike(s, b, "as a guest"); pair(games, s, a, b, shot); s.cmd("", "give Bo diamond 3");
    s.at("Bo", "firstmark:marta", 4); s.at("Ada", "firstmark:marta", 2); time.sleep(2); a.face("Bo"); b.face("Ada"); time.sleep(.5); shot("together"); was = s.bag("Bo"); button(b); b.until("is out", lambda x: "pos" not in x, 30); ok("Bo has the own numbers again", b.numbers() == own)
    ok("Bo comes back", b.join(port)); time.sleep(3); ok("with everything", s.bag("Bo") == was, (was, s.bag("Bo"))); button(a, "Save and Quit to Title"); a.wait("stopped", 90); b.until("is out when Ada closes the world", lambda x: "pos" not in x, 60); print("     Bo reads:", b.state().get("why")); time.sleep(2)
    a.load("home"); asked(a, "loading"); a.wait("server", 60); a.until("is back", inside, 60); time.sleep(3); port = share(); ok("Bo gets in the next day", b.join(port)); time.sleep(3); ok("Bo still has everything", s.bag("Bo") == was, (was, s.bag("Bo"))); q = {g.name: s.quest(g.name, "firstmark:second_map") for g in two}; ok("and the step", set(q.values()) == {"step:marker"}, q)
    s.warp("Bo", "workshop"); time.sleep(12); x = b.state(); ok("the guest can go to another world alone", x.get("ns") == "workshop" and a.state().get("ns") == "firstmark", (x.get("ns"), a.state().get("ns"))); shot("two worlds"); button(b); b.until("is out", lambda x: "pos" not in x, 30); b.stop(); a.stop()


@scene(real=2, server=False)
def minimap(games):
    """Two real games in one world: each is on the other's minimap, close by, 500 blocks apart, and again after one was in another world. The player list names that world meanwhile. Ada's game was installed before, with the old setting. build/friends/minimap_*.png"""
    run = friends.OUT / "Ada"; shutil.rmtree(run, ignore_errors=True); old = run / "config/xaero/lib/common.cfg"; old.parent.mkdir(parents=True)
    old.write_text("allow_internet_access = false\neveryone_tracks_everyone = false\n"); (run / "config/worldkeepers-settings-030").write_text("")
    a, b = Client("Ada", fresh=False, memory=2000), Client("Bo", memory=2000); games += [a, b]; two = [a, b]; n = [0]; inside = lambda x: x.get("pos") and x["screen"] == ""
    for g in two: ok(f"{g.name}'s game has the setting", "everyone_tracks_everyone = true" in (friends.OUT / g.name / "config/xaero/lib/common.cfg").read_text())
    def look(label, tab):
        time.sleep(4)
        for g in two: g.screen(); g.photo(f"minimap_{n[0]}_{label}_{g.name}"); ok(f"{g.name}'s player list, {label}", g.tab() == tab[g.name], g.tab())
        n[0] += 1
    a.create("home", "real"); a.wait("server", 120); a.until("is in the world", inside, 120); time.sleep(5); a.screen(); a.s_cmd("", "gamerule doDaylightCycle false"); a.s_cmd("", "time set 3000")
    a.pause(); time.sleep(1); a.press("Open to LAN"); time.sleep(1); a.press("Start LAN World"); time.sleep(1.5); a.screen(); ok("Bo gets in", b.join(a.s_lan())); time.sleep(4)
    time.sleep(8); a.s_cmd("", "gamemode creative @a"); a.s_cmd("", "effect give @a resistance infinite 4 true"); plain = {"Ada": ["Ada", "Bo"], "Bo": ["Ada", "Bo"]}
    def stand(who, x):
        a.s_tp(who, "", x + .5, 200, .5); time.sleep(3); a.s_cmd("", f"execute in minecraft:overworld run fill {x - 2} 199 -2 {x + 2} 199 2 stone"); a.s_tp(who, "", x + .5, 200, .5); time.sleep(1)
    stand("Ada", 0); stand("Bo", 20); look("near", plain); stand("Bo", 500); look("far", plain)
    a.s_warp("Bo", "workshop"); b.until("arrives", lambda x: x.get("ns") == "workshop" and x["screen"] == "", 60); look("away", {"Ada": ["Ada", "Bo  The Workshop"], "Bo": ["Ada  The Overworld", "Bo"]})
    for g in two: g.hold("playerlist", 40); time.sleep(.6); g.shot(f"minimap_list_{g.name}"); time.sleep(2)
    a.s_warp("Bo", "firstmark"); b.until("is back", lambda x: x.get("ns") == "firstmark" and x["screen"] == "", 60); stand("Bo", 20); look("back", plain); b.stop(); a.stop()


@scene(real=1)
def grave(games):
    """Ada falls in Nearly's Yard with her things and gets them all back out of the grave by the use key. build/friends/grave_*.png"""
    s = Server(); games.append(s); s.view(6, 6); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada"); games.append(a)
    a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90); time.sleep(5); a.screen()
    for c in ("gamemode survival Ada", "gamerule doDaylightCycle false", "time set 3000", "gamerule doMobSpawning false", "give Ada diamond 3", "give Ada bread 5", "give Ada iron_sword"): s.cmd("", c)
    s.warp("Ada", "workshop"); time.sleep(8); a.screen(); s.at("Ada", "workshop:nearly", 9); time.sleep(3); was = s.bag("Ada"); spot = s.who("Ada")["pos"]; s.cmd("", "kill Ada"); a.until("fell", lambda x: x["screen"] == "DeathScreen", 20); a.respawn(); time.sleep(3)
    ok("the things are not lost on the way", s.bag("Ada") != was, s.bag("Ada")); bag = fetch(s, a, "workshop", spot); a.shot("grave_after"); ok("everything is back out of the grave", bag == was, (was, bag)); button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


@scene(real=2)
def graves(games):
    """Two at the edge of the Workshop: a step into nothing brings them back with everything. Then both die in the air beside the isle, each at another edge, and Bo once more by a fall in Firstmark. Everybody finds the own grave and has every thing again. build/friends/graves_*.png"""
    import math
    s = Server(); games.append(s); s.view(8, 8); s.pace("on"); port = free_port(); s.port(port); two = [Client("Ada", memory=2000), Client("Bo", memory=2000)]; games += two; n = [0]
    def shot(label, who=two):
        for g in who: g.shot(f"graves_{n[0]:02}_{g.name}_{label.replace(' ', '_')}")
        n[0] += 1; time.sleep(.3)
    for g in two: ok(f"{g.name} gets in", g.join(port))
    time.sleep(4); [g.screen() for g in two]
    for c in ("gamemode survival @a", "gamerule doDaylightCycle false", "time set 3000", "gamerule doMobSpawning false", "give Ada diamond 3", "give Ada bread 5", "give Ada iron_sword", "give Ada workshop:tacksteel 8", "give Bo emerald 7", "give Bo cooked_beef 64", "give Bo cooked_beef 20", "give Bo iron_pickaxe", "give Bo workshop:last_part 2", "experience add @a 5 levels"): s.cmd("", c)
    for g in two:
        for slot, thing in (("armor.head", "helmet"), ("armor.chest", "chestplate"), ("armor.legs", "leggings"), ("armor.feet", "boots")): s.cmd("", f"item replace entity {g.name} {slot} with worldkeepers:keeper_medium_{thing}")
        s.cmd("", f"item replace entity {g.name} weapon.offhand with shield"); s.warp(g.name, "workshop")
    time.sleep(9); [g.screen() for g in two]; edges = {}
    for g, spot in zip(two, ("", "workshop:margie")):   # not in the yard: NEARLY throws people off
        spot and s.at(g.name, spot, 6); time.sleep(4); e = edges[g.name] = s.edge(g.name, 90); ok(f"there is an edge for {g.name}", e, e)
    was = {g.name: s.bag(g.name) for g in two}; print("     before:", was)
    stand = {}
    for g in two: x, y, z, dx, dz = edges[g.name]; stand[g.name] = (x + .5 - dx, y + .1, z + .5 - dz); s.tp(g.name, "workshop", x + .5, y + .1, z + .5)
    time.sleep(2); low = {g.name: 999 for g in two}
    for g in two: g.look(math.degrees(math.atan2(-edges[g.name][3], edges[g.name][4])), 20); g.hold("forward", 30)
    for _ in range(40):
        time.sleep(.2)
        for g in two: x = g.state(); low[g.name] = min(low[g.name], x["pos"][1] if x.get("pos") else 999)
    x = {g.name: g.state() for g in two}; shot("after the step"); ok("both really fell", all(low[g.name] < edges[g.name][1] - 20 for g in two), (low, edges)); ok("nobody dies of it", all(v["screen"] == "" and v["pos"][1] > edges[k][1] - 12 for k, v in x.items()), {k: (v["screen"], v.get("pos")) for k, v in x.items()}); now = {g.name: s.bag(g.name) for g in two}; ok("and nothing is lost", now == was, now)
    def die(who, where):
        for g in who: where(g)
        for g in who: g.until("fell", lambda x: x["screen"] == "DeathScreen", 20)
        shot("fell", who)
        for g in who: g.respawn()
        time.sleep(4); [g.screen() for g in who]; shot("awake", who); ok("the things are in the grave", all(s.bag(g.name) != was[g.name] for g in who), {g.name: s.bag(g.name) for g in who})
    def back(g, ns, at):
        s.warp(g.name, ns); time.sleep(8); g.screen(); s.tp(g.name, ns, *at); time.sleep(4); shot(f"the way {ns}", [g]); near = s.seek(g.name, "yigd:grave", 30, 40, 30); ok(f"{g.name}: a grave is near the edge", near, at)
        if near: print("     grave:", near, "last ground:", [round(v, 1) for v in at], "distance", round(math.dist(near, at), 1)); g.look(math.degrees(math.atan2(-(near[0] + .5 - at[0]), near[2] + .5 - at[2])), 15); time.sleep(.6); shot("seen", [g])
        r = s.front(g.name, "yigd:grave", 30); time.sleep(1); shot(f"in front {r}"[:30], [g]); g.hold("use", 2); time.sleep(1.5); bag = s.bag(g.name); shot("after", [g]); ok(f"{g.name} has every thing again", bag == was[g.name], {"before": was[g.name], "after": bag})
    def off(g):
        """A real step: right after a teleport the server still takes the old ground for the last one."""
        x, y, z, dx, dz = edges[g.name]; s.tp(g.name, "workshop", x + .5, y + .1, z + .5); time.sleep(2); g.look(math.degrees(math.atan2(-dx, dz)), 20); g.hold("forward", 30); end = time.time() + 8
        while time.time() < end and s.who(g.name)["pos"][1] > y - 8: time.sleep(.05)
        s.cmd("", f"kill {g.name}")
    die(two, off); [back(g, "workshop", stand[g.name]) for g in two]
    b = two[1]; was["Bo"] = s.bag("Bo"); s.warp("Bo", "firstmark"); time.sleep(8); b.screen(); at = s.who("Bo")["pos"]; ground = list(at)
    def drop(g): s.cmd("", "damage Bo 1000 minecraft:fall")
    die([b], drop); back(b, "firstmark", ground)
    for g in two: button(g); g.until("is out", lambda x: "pos" not in x, 20); g.stop()
    s.stop()


def arrive(games, worlds, tag):
    """A new player without a quest comes into each world, stands there for 10 seconds, presses What now? and opens the big map. The light has to stand on the one who begins the story there."""
    import json, math, re
    s = Server(); games.append(s); s.view(8, 8); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada", memory=2200); games.append(a)
    a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90); time.sleep(5); a.screen()
    for c in ("gamemode survival Ada", "effect give Ada resistance infinite 4 true", "effect give Ada fire_resistance infinite 0 true", "gamerule doDaylightCycle false", "time set 3000"): s.cmd("", c)
    for w in worlds:
        here = {"nether": "the_nether", "end": "the_end"}.get(w)
        if here: s.cmd("", f"execute in minecraft:{here} run setblock 8 99 8 stone"); s.cmd("", f"execute in minecraft:{here} run fill 7 100 7 9 102 9 air"); s.cmd("", f"execute in minecraft:{here} run fill 7 99 7 9 99 9 stone"); s.cmd("", f"execute in minecraft:{here} run tp Ada 8.5 100 8.5")
        else: s.warp("Ada", w)
        lead = {}; end = time.time() + 12
        while time.time() < end: time.sleep(.4); l = json.loads(a.light()["lead"]); lead = lead or (l if l.get("ns") == w else {})
        x = a.state(); a.shot(f"arrive_{tag}_{w}_0"); a.screen(); time.sleep(.8); a.click("Worldkeepers: What now?"); time.sleep(1.2); a.shot(f"arrive_{tag}_{w}_1_now"); a.screen(); time.sleep(.3); goals = a.light()["goals"]
        a.click("Worldkeepers: Map"); time.sleep(1.5); m = a.state()["screen"]; a.shot(f"arrive_{tag}_{w}_2_map"); a.screen(); time.sleep(.3)
        step = (lead.get("steps") or [{}])[0]; at = step.get("at"); g = re.search(r"ns=(\w+), x=(-?\d+), y=(-?\d+), z=(-?\d+)", (goals or [""])[0]); far = math.dist([int(v) for v in g.groups()[1:]], at) if g and at else None
        print(f"     {w}: signpost {step.get('pin')} at {at}, the light: {goals[:1]}", flush=True); ok(f"{w}: the game goes on and the big map opens", m not in ("", None), (x["ns"], m))
        if not here: ok(f"{w}: the light stands on somebody in this world" + (f", on {step['pin']}" if at else ", the story has begun by itself"), g and g[1] == w and (far is None or far < 24), (x["ns"], lead, goals, far))
    button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


@scene(real=1)
def arrive_sun(games):
    """A new player without a quest comes into Buried Sun and the Bone Orchard, the short form for a finished pack. build/friends/arrive_sun_*.png"""
    arrive(games, ["buried_sun", "bone_orchard"], "sun")


@scene(real=1)
def arrive_a(games):
    """A new player without a quest in the first half of the worlds. build/friends/arrive_a_*.png"""
    arrive(games, ["buried_sun", "museum", "workshop", "last_migration", "sleeping_kingdom"], "a")


@scene(real=1)
def arrive_b(games):
    """The second half. build/friends/arrive_b_*.png"""
    arrive(games, ["bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "empty_throne", "firstmark"], "b")


@scene(real=1)
def arrive_c(games):
    """The Night Shift, the Nether and the End. build/friends/arrive_c_*.png"""
    arrive(games, ["night_shift", "nether", "end"], "c")


@scene(real=1)
def worn(games):
    """Ada wears seven accessories, put on by the use key, and a backpack with things in it, has levels, and dies in Firstmark. After the grave everything is there again. build/friends/worn_*.png"""
    s = Server(); games.append(s); s.view(6, 6); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada"); games.append(a)
    a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90); time.sleep(5); a.screen()
    for c in ("gamemode survival Ada", "gamerule doDaylightCycle false", "time set 3000", "gamerule doMobSpawning false", "experience add Ada 12 levels", "experience add Ada 9 points"): s.cmd("", c)
    a.slot(0)
    for thing in ("workshop:pocket_loupe", "links:dawnecho", "firstmark:pressed_button", "workshop:two_cup_flask", "workshop:spirit_level", "sleeping_kingdom:sleep_mask", "events:third_cup"):
        s.cmd("", f"item replace entity Ada hotbar.0 with {thing}"); time.sleep(.6); a.hold("use", 2); time.sleep(.7)
    s.cmd("", "item replace entity Ada hotbar.0 with travelersbackpack:iron"); time.sleep(.6); ok("the backpack goes into its place", s.shoulder("Ada")); time.sleep(1); s.fill("Ada", "minecraft:diamond", 11, "worldkeepers:coin", 37, "minecraft:golden_apple", 5); s.cmd("", "clear Ada worldkeepers:coin"); s.cmd("", "item replace entity Ada hotbar.3 with minecraft:emerald 7"); s.cmd("", "item replace entity Ada armor.chest with worldkeepers:keeper_medium_chestplate"); time.sleep(4); a.screen()
    was, bag, spot = s.kit("Ada"), s.bag("Ada"), s.who("Ada")["pos"]; print("     before:", was, bag, flush=True); ok("seven accessories and a full backpack are on", all(was["places"]) and "diamond" in was["backpack"] and "golden_apple" in was["backpack"], was); a.shot("worn_0_before")
    s.cmd("", "damage Ada 1000 minecraft:fall"); a.until("fell", lambda x: x["screen"] == "DeathScreen", 20); a.respawn(); time.sleep(4); a.screen(); mid, half = s.kit("Ada"), s.bag("Ada"); print("     without the grave:", mid, half, flush=True)
    now = fetch(s, a, "firstmark", spot); time.sleep(3); got = s.kit("Ada"); now = s.bag("Ada"); a.shot("worn_1_after"); print("     after the grave:", got, now, flush=True)
    ok("all accessories are there, each in its place", got["places"] == was["places"], (was["places"], got["places"])); ok("the backpack is back with everything in it", got["backpack"] == was["backpack"], (was["backpack"], got["backpack"]))
    ok("everything carried is there again", now == bag, (bag, now)); ok("the experience is back", got["experience"] == was["experience"], (was["experience"], got["experience"])); ok("our level and points are as before", (got["level"], got["tree"]) == (was["level"], was["tree"]), (was["level"], got["level"]))
    button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


@scene(real=1, server=False)
def inn(games):
    """A copy of an existing world in ~/owner-copy/NAME/: the inn of Firstmark is mended, and one walks from the street up the steps and through its door without a jump. build/friends/inn_*.png"""
    src = next(p for p in (Path.home() / "owner-copy").iterdir() if (p / "level.dat").exists()); user, uuid = "TehMasterYoshi", "a9f737f96bef401ab2fb271a49f1ce28"
    c = Client(user, uuid=uuid); games.append(c); shutil.copytree(src, friends.OUT / user / "saves" / src.name); at = lambda: c.state()["pos"]
    c.load(src.name); asked(c, "inn"); c.wait("server", 120); ok("is in the world", c.until("is in the world", lambda s: s.get("pos") and s["screen"] == "", 120))
    for q in ("gamerule doDaylightCycle false", "time set 6000", "weather clear", f"effect give {user} resistance infinite 4 true", f"tp {user} 230 84 -219 180 0"): c.s_cmd("", q)
    time.sleep(16)
    for name, spot in (("yours_1", "234.5 83 -225.5 75 10"), ("yours_2", "237.5 82 -218.5 145 -5"), ("west", "208 84.5 -219.5 -125 12"), ("porch", "236 85 -212 135 2"), ("square", "243 84 -207 130 -3")):
        c.s_cmd("", f"gamemode {'spectator' if name in ('west', 'porch', 'square') else 'survival'} {user}"); c.s_cmd("", f"tp {user} {spot}"); time.sleep(2.5); c.shot(f"inn_{name}"); time.sleep(.4)
    solid = lambda x, y, z: "passed" in str(c.s_cmd("", f"execute unless block {x} {y} {z} #minecraft:replaceable"))
    ok("ground under every table, chair and post", all(solid(x, 82, -224) for x in (*range(219, 222), *range(225, 228), 230, 237)))
    ok("no table over the steps", not solid(214, 83, -224))
    c.s_cmd("", f"gamemode survival {user}"); c.s_cmd("", f"tp {user} 212.5 81 -224.5 -90 5"); time.sleep(1.5); low = at(); c.hold("forward", 42); time.sleep(3); top = at(); print("     steps:", low, top); ok("up the steps without a jump", top[1] >= 82.9 and top[0] > 217, (low, top))
    for x in (233.5, 234.5): c.s_cmd("", f"tp {user} {x} 83 -224.6 180 10"); time.sleep(1); c.hold("use", 2); time.sleep(.8)
    c.s_cmd("", f"tp {user} 234 82.6 -219.6 180 0"); time.sleep(1.5); low = at(); c.shot("inn_door"); time.sleep(.4); c.hold("forward", 46); time.sleep(3); print("     from the square:", low, at()); ok("through the middle of the open door", at()[2] < -228, at()); c.shot("inn_inside"); time.sleep(.5)
    print("     mended:"); [print("     ", l[:200]) for l in c.log.read_text(errors="replace").splitlines() if " renewed; " in l]; button(c, "Save and Quit to Title"); c.wait("stopped", 60); c.stop()


# The stories that QaStart plays by fixed steps (qa_start, qa_halls, qa_work, qa_gates) are older than the quests of 0.3.0: qa_story_WORLD reads the steps from the content instead.
QA = dict(qa_start2=14, road_walk=12, qa_sk=16, qa_bo=16, qm_play=16, qm_play_ride=14, qm_play_yard=14, qm_fights=14, qa_heaven=14, qa_courts=12, qa_finale=20, qa_ropes=9, qa_stuck=8, qa_heat=8, qa_guests=8)
QA |= {f"qa_story_{w}": 20 for w in "firstmark museum workshop buried_sun last_migration sleeping_kingdom bone_orchard borrowed_moon seventh_expedition false_heaven empty_throne".split()}


def played(games, name, minutes):
    """One script of client/ui/Qa*.java in a new world of one's own. It ends by itself, or is ended after its minutes or after four without a new line. build/friends/walk_NAME.txt says how."""
    began = time.time(); c = Client("Dev"); games.append(c); log = lambda: c.log.read_text(errors="replace"); crashed = lambda: "Game crashed!" in log() or "---- Minecraft Crash Report" in log()
    lines = lambda: [l.rstrip() for l in log().splitlines() if re.search(r"(STDOUT\]: |^)(HARNESS )?QA ", l)]
    c.create("walk", "real"); asked(c, "walk"); c.until("is in the world", lambda s: s.get("pos") and s["screen"] in ("", "WelcomeScreen", "DifficultyScreen"), 150); time.sleep(3)
    new = name == "qa_story_firstmark"   # plays the first pages itself, as a new player
    for label in () if new else ("Begin like this", "Begin"): c.press(label); time.sleep(1.5)
    if not new: c.screen()
    for q in (*["gamemode creative Dev"][new:], "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "time set 5000"): c.chat("/" + q); time.sleep(.2)
    print(f"     in the world after {time.time() - began:.0f} s", flush=True); start = last = time.time(); ticks = c.qa(name); count = 0; how = ""
    while not how:
        time.sleep(2); now = lines()
        for l in now[count:]: print("     " + re.sub(r"^.*?QA ", f"{time.time() - start:4.0f} s  ", l)[:400], flush=True)
        if len(now) > count: count, last = len(now), time.time()
        if crashed(): how = "CRASH"
        elif c.p.poll() is not None: how = "played to its end" if re.search(r"QA (DONE|END)", "\n".join(now[-3:])) else f"the game went away with {c.p.returncode}"
        elif ticks < 19000 and time.time() - start > ticks / 20 + 60: how = "its time is over"
        elif time.time() - start > minutes * 60: how = f"STOPPED after {minutes} minutes"
        elif time.time() - last > 240: how = "HANGS, four minutes without a new line"
    if c.p.poll() is None:
        try: c.shot(f"{name}_last"); time.sleep(.5)
        except RuntimeError: pass
        if "over" not in how: c.p.send_signal(signal.SIGQUIT); time.sleep(3)
    bad = [l for l in lines() if re.search(r"GAVE UP|FAIL|ERROR|NOT PLACED|NOT WON|STILL in|HANGS|FORCED|light NONE|NOT THERE|NO QUEST|NO PLACE|not in the journal", l)]
    pics = sorted(p.name for d in (friends.OUT, friends.OUT / "screenshots") if d.exists() for p in d.glob("*.png") if p.stat().st_mtime > began)
    (friends.OUT / f"walk_{name}.txt").write_text("\n".join([f"{name}: {how}, {time.time() - start:.0f} s, {len(lines())} lines, {len(bad)} bad", "", "BAD", *bad, "", "ALL", *lines(), "", "ERRORS IN THE LOG", *c.errors()[:40], "", "PICTURES", *pics]) + "\n")
    ok(f"{name} {how}", how.startswith(("played", "its")) and not bad, bad[:8])


for _n, _m in QA.items():
    def _f(games, n=_n, m=_m): played(games, n, m)
    _f.__name__, _f.__doc__ = _n, f"The script {_n} of client/ui/Qa*.java, at most {_m} minutes. build/friends/walk_{_n}.txt"
    scene(real=1, server=False)(_f)
