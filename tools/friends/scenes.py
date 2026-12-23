"""What the friends do. Each scene gets a list to put its processes into, so that none is ever left running."""
import json, os, re, shutil, signal, subprocess, time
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
def votes(games):
    """Two opinions, no answer, somebody leaves, somebody comes back, nobody answers."""
    s = two(games)
    b = s.vote("Ada", "buried_sun:egg")
    ok("both are asked", "Ada" in b["voters"] and "Bo" in b["voters"], b)
    s.pick("Ada", "keep"); b = s.pick("Bo", "free")
    ok("two opinions start the last call", b != "none" and b["left"] <= 3, b)
    b = s.pick("Bo", "share"); ok("a pick can change", b != "none" and "share" in b["picks"], b)
    s.ticks(100)
    f = s.facts("buried_sun:resolution")
    ok("a tie goes to whoever began it", f.get("buried_sun:resolution") == "keep", f)

    s.vote("Bo", "last_migration:bide"); s.pick("Bo", "share"); s.ticks(20 * 58)
    ok("a silent friend holds it up no longer than a minute", s.ballot() == "none" or s.ticks(100) and s.facts("last_migration:resolution") != {}, s.ballot())
    ok("one answer is enough", s.facts("last_migration:resolution").get("last_migration:resolution") == "share", s.facts("last_migration:resolution"))

    s.vote("Ada", "sleeping_kingdom:afternoon"); s.pick("Ada", "free"); s.leave("Bo"); s.ticks(230)
    b = s.ballot()
    ok("whoever is left alone with a pick is not stuck", b == "none" and s.facts("sleeping_kingdom:resolution") != {}, b)
    if b != "none": s.pick("Ada", "free")
    s.join("Bo"); s.ticks(30)

    s.vote("Ada", "bone_orchard:bones"); s.leave("Ada"); s.ticks(60)
    b = s.ballot()
    ok("the vote stays with the one who is still there", b != "none" and "Bo" in b["voters"], b)
    s.join("Ada"); s.ticks(5)
    b = s.ballot(); ok("whoever comes back may vote again", "Ada" in b["voters"], b)
    s.leave("Ada"); s.leave("Bo"); s.ticks(60)
    ok("everybody left: the ballot is gone", s.ballot() == "none", s.ballot())
    s.join("Ada"); s.join("Bo"); s.ticks(30)
    ok("and nothing was decided", s.facts("bone_orchard:resolution") == {})
    ok("it can be asked again", s.vote("Ada", "bone_orchard:bones") != "none")
    s.ticks(20 * 62)
    ok("nobody answers: nothing is decided", s.facts("bone_orchard:resolution") == {} and s.ballot() == "none", s.ballot())

    s.vote("Ada", "empty_throne:ending"); s.pick("Ada", "keep"); s.pick("Bo", "free"); s.ticks(100)
    ok("the last vote knows no tie-breaker", s.facts("empty_throne:resolution") == {}, s.facts("empty_throne"))
    s.stop()


@scene()
def errands(games):
    """The same person at once, one quest for two, rewards for the living, the dead and the absent."""
    s = two(games)
    for n in ("Ada", "Bo"): s.at(n, "firstmark:bram") if "error" not in str(s.who(n)) else None
    a, b = s.talk("Ada", "firstmark:bram"), s.talk("Bo", "firstmark:bram")
    ok("both can talk to him at once", a and b and a.get("text") and b.get("text"), (a, b))
    s.answer("Ada", 0); s.answer("Bo", 0); s.bye("Ada"); s.bye("Bo")
    q = "workshop:first_heat"
    s.run("Ada", f"start:{q}"); s.ticks(3)
    ok("one starts it, both have it", s.quest("Bo", q) == s.quest("Ada", q) != "new", s.quest("Bo", q))
    before = {n: s.bag(n).get("workshop:bench_stew", 0) for n in ("Ada", "Bo")}
    ok("Bo is dead", s.kill_player("Bo")["dead"]); s.ticks(3)
    s.signal("Ada", "visit:workshop:gate_ring"); s.signal("Ada", "workshop:two_accounts"); s.ticks(3)
    ok("one finishes it", s.quest("Ada", q) == "done", s.quest("Ada", q))
    ok("Ada is paid", s.bag("Ada").get("workshop:bench_stew", 0) == before["Ada"] + 2, s.bag("Ada"))
    s.respawn("Bo"); s.ticks(40)
    ok("Bo, who was dead, is paid on waking up", s.bag("Bo").get("workshop:bench_stew", 0) == 2, s.bag("Bo"))
    q = "buried_sun:cold_line"
    s.run("Ada", f"start:{q}"); s.leave("Bo")
    for x in ("buried_sun:heatglass_given", "buried_sun:lift_started", "visit:buried_sun:west_furnace", "buried_sun:pilot_lit", "craft:buried_sun:relief_valve", "buried_sun:valve_fitted", "buried_sun:heard_knock"): s.signal("Ada", x)
    s.ticks(3)
    ok("Ada finishes another alone", s.quest("Ada", q) == "done", s.quest("Ada", q))
    s.join("Bo"); s.ticks(10)
    ok("Bo, who was away, is paid on coming back", s.bag("Bo").get("buried_sun:embersteel", 0) == 6, s.bag("Bo"))
    ok("and only once", (s.leave("Bo"), s.join("Bo"), s.ticks(5)) and s.bag("Bo").get("buried_sun:embersteel", 0) == 6)
    s.stop()


BOSSES = ("buried_sun:molten_behemoth", "workshop:nearly", "borrowed_moon:hale")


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
def crash(games):
    """The process dies in the middle of a boss fight, right after an automatic save."""
    s = two(games)
    n = "buried_sun:molten_behemoth"
    s.cmd("", "effect give @a resistance infinite 4 true")
    s.cmd("", "give @a diamond 7")
    s.at("Ada", n); s.ticks(20); s.at("Bo", n, 2); s.ticks(20); s.wake("Ada", n); s.ticks(60)
    s.hit("Ada", n, .5); s.ticks(5)
    s.run("Ada", "start:buried_sun:cold_line"); s.ticks(2)
    print("     an automatic save takes", s.save(), "ms, the next one", s.save(), "ms;", s.boss("Ada", n))
    time.sleep(1.5); s.crash()
    s = Server(False); games.append(s)
    back(s, "Ada", "Bo")
    w = s.boss("Ada", n)
    ok("the boss is there, whole", w != "none" and w["hp"] > .98 * w["max"], w)
    ok("there is only one", s.near("Ada", 64).get(n) == 1, s.near("Ada", 64))
    ok("no bag is lost", s.bag("Ada").get("minecraft:diamond") == 7 and s.bag("Bo").get("minecraft:diamond") == 7, s.bag("Ada"))
    ok("the quest is still open", s.quest("Ada", "buried_sun:cold_line").startswith("step:"), s.quest("Ada", "buried_sun:cold_line"))
    sane(s, "Ada"); sane(s, "Bo")
    s.wake("Ada", n); s.ticks(60)
    for _ in range(40):
        r = s.hit("Ada", n, .4); s.ticks(12)
        if r == "none" or s.facts("buried_sun:boss_molten"): break
    s.ticks(60)
    ok("it can be beaten now", s.facts("buried_sun:boss_molten") != {}, r)
    ok("both are paid", all("buried_sun:solar_core" in s.bag(p) for p in ("Ada", "Bo")), s.bag("Bo"))
    s.ticks(450); time.sleep(1); s.crash()
    s = Server(False); games.append(s)
    back(s, "Ada", "Bo")
    ok("the win and its pay survive the next one, which comes 20 seconds later", s.facts("buried_sun:boss_molten") != {} and "buried_sun:solar_core" in s.bag("Bo"), s.bag("Bo"))
    s.stop()


HALL, DRAFT = "empty_throne:the_chair", "empty_throne:first_draft"


def throne(s):
    for w in ("buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "museum", "workshop"): s.fact(f"{w}:resolution", "share")
    s.fact("worldkeepers:act", "4")
    for f in "court_sky=hanne court_night=ruth court_roads=abel first_court=yes second_court=yes third_court=yes gate=open".split(): s.fact("empty_throne:" + f.split("=")[0], f.split("=")[1])
    for n in ("Ada", "Bo"): s.run(n, "flag:empty_throne:cord")


def bad_moments(games, s):
    """(out, die): one leaves and returns. The process dies and starts again. After both everybody must be well."""
    now = [s]

    def die(what):
        now[0].save(); time.sleep(1.5); now[0].crash()
        now[0] = Server(False, "server2"); games.append(now[0])
        back(now[0], "Ada", "Bo")
        for p in ("Ada", "Bo"): sane(now[0], p, f"after a crash {what}")
        return now[0]

    def out(what, who="Bo"):
        s = now[0]
        s.leave(who); s.ticks(40); s.join(who); s.ticks(100)
        return sane(s, who, f"after leaving {what}")
    return out, die


@scene()
def finale(games):
    """The last fight and Tolly for two. In both of them one leaves, and then the process dies."""
    s = two(games)
    throne(s); out, die = bad_moments(games, s)
    s.at("Ada", HALL, 4); s.ticks(20); s.at("Bo", HALL, 5); s.ticks(100)
    s.wake("Ada", DRAFT); s.ticks(60)
    ok("the Draft is awake", s.boss("Ada", DRAFT) != "none" and s.boss("Ada", DRAFT)["awake"], s.boss("Ada", DRAFT))
    w = out("in the last fight"); ok("Bo is back in the hall", w["ns"] == "empty_throne", w)
    s.at("Bo", HALL, 5)
    been = set()
    for _ in range(400):
        w = s.boss("Ada", DRAFT)
        if w == "none": s.ticks(20); continue
        if w["last"]: break
        if w["phase"] >= 3 and w["phase"] not in been:   # it comes apart, and later the last lamps
            been.add(w["phase"]); s = die(f"in phase {w['phase']}")
            s.at("Ada", HALL, 4); s.at("Bo", HALL, 5); s.ticks(60); x = s.boss("Ada", DRAFT)
            ok("it goes on where it was", x != "none" and x["phase"] == w["phase"], x)
        s.hit("Ada", DRAFT, .15)
        for d in ("smith", "rain", "nurse", "boy", "walker", "youth"): s.cmd("", f"kill @e[type=empty_throne:draft_{d}]")
        s.ticks(15)
    s.ticks(40)
    ok("she lets go", s.facts("empty_throne:loose") != {}, s.boss("Ada", DRAFT))
    s.leave("Ada"); s.leave("Bo"); s.ticks(100); back(s, "Ada", "Bo")
    ok("everybody left: it is still time to let go", s.boss("Ada", DRAFT) != "none" and s.boss("Ada", DRAFT)["last"], s.boss("Ada", DRAFT))
    s = die("when it is time to let go"); s.ticks(60)
    w = s.boss("Ada", DRAFT); ok("it still is after the crash", w != "none" and w["last"], w)
    for _ in range(3):
        for p in ("Ada", "Bo"):
            for g in "warmth passage rest memory weight daring renewal jot".split(): s.click(p, f"empty_throne:guest_{g}"); s.ticks(1)
    s.ticks(40)
    ok("the knots are given", s.facts("empty_throne:draft") != {}, s.facts("empty_throne:held"))
    s.ticks(500); w = out("while Tolly speaks"); ok("Bo is back in the hall", w["ns"] == "empty_throne", w)
    s = die("while Tolly speaks")
    s.until("Tolly speaks to the end", lambda: s.facts("empty_throne:draft").get("empty_throne:draft") == "seen", 4200, 50)
    s.stop()


@scene()
def ending(games):
    """The last vote, the ending, the credits and the morning after for two. In each of them one leaves, and then the process dies."""
    s = two(games)
    throne(s); out, die = bad_moments(games, s)
    s.fact("empty_throne:loose", "yes"); s.fact("empty_throne:draft", "seen")
    s.at("Ada", HALL, 4); s.ticks(20); s.at("Bo", HALL, 5); s.ticks(100)
    s.vote("Ada", "empty_throne:ending"); s.pick("Ada", "free"); s.pick("Bo", "free"); s.ticks(200)
    ok("the ending plays", s.facts("empty_throne:scene") != {}, s.facts("empty_throne:e"))
    out("in the ending"); s.ticks(250)
    s = die("in the ending")
    s.leave("Bo")
    s.until("the ending ends", lambda: s.facts("empty_throne:scene") == {}, 3000, 50)
    ok("act five has begun", s.facts("worldkeepers:act").get("worldkeepers:act") == "5", s.facts("worldkeepers:act"))
    s.ticks(100); print("     Ada in the credits:", s.who("Ada")["ns"], s.keeper("Ada", "after"))
    s.join("Bo"); s.ticks(100)
    out("in the credits", "Ada"); s = die("in the credits"); s.ticks(1300)
    for p in ("Ada", "Bo"): s.cmd("", f"execute as {p} at @s run tp @s ~ ~ ~ 90 10")   # the first look around is the morning
    s.ticks(200)
    for p in ("Ada", "Bo"):
        w = sane(s, p, "the next morning"); ok(f"{p} is home", w["ns"] == "firstmark", w)
        k = s.keeper(p, "after"); ok(f"{p} has nothing left over", "wake" not in k and "hall" not in k, k)
        ok(f"{p} has the last present", s.bag(p).get("empty_throne:odd_seeds", 0) == 9, s.bag(p))
        s.cmd("", f"damage {p} 2 minecraft:mob_attack"); s.ticks(2); ok(f"{p} can be hurt again", s.who(p)["hp"] < w["hp"], (w["hp"], s.who(p)["hp"]))
    s.stop()


WORLDS = "museum workshop buried_sun last_migration sleeping_kingdom bone_orchard borrowed_moon seventh_expedition false_heaven empty_throne".split()


@scene()
def leaving(games):
    """Leaving, dying and crashing at bad moments in every world: asleep, on a crate, in a memory, in the void, on the way, on a mount."""
    s = two(games)

    def again(what, who="Bo", wait=120):
        s.leave(who); s.ticks(20); s.join(who); s.ticks(wait)
        return sane(s, who, f"after leaving {what}")

    def die(what):
        nonlocal s
        s.save(); time.sleep(1.5); s.crash()
        s = Server(False, "server2"); games.append(s)
        s.join("Ada"); s.join("Bo"); s.ticks(120)
        return sane(s, "Bo", f"after a crash {what}")

    for w in WORLDS: s.fact(f"{w}:gate", "open")
    s.run("Bo", "start:sleeping_kingdom:bed_forty_one")
    s.go("sleeping_kingdom", "Bo"); s.ticks(40)
    s.cmd("", "effect give @a resistance infinite 4 true"); s.cmd("", "give Bo sleeping_kingdom:dream_lantern"); s.cmd("", "give Bo diamond 5")
    home = s.who("Bo")["pos"]
    s.use("Bo", "sleeping_kingdom:lantern"); s.ticks(60)
    ok("Bo dreams", s.who("Bo")["pos"][0] > home[0] + 200, s.who("Bo"))
    w = again("while dreaming"); ok("Bo is awake where the body lay", abs(w["pos"][0] - home[0]) < 40, (home, w))
    s.use("Bo", "sleeping_kingdom:lantern"); s.ticks(60)
    w = die("while dreaming"); ok("Bo is awake again", abs(w["pos"][0] - home[0]) < 40, (home, w))
    ok("no body is left lying", "sleeping_kingdom:own_body" not in s.near("Bo", 40), s.near("Bo", 40))

    s.warp("Bo", "bone_orchard"); s.leave("Bo"); s.ticks(10); s.join("Bo"); s.ticks(200)
    print("     left on the way:", sane(s, "Bo", "after leaving on the way")["ns"])
    s.at("Bo", "bone_orchard:mem_market"); s.ticks(100)
    w = sane(s, "Bo", "in a memory nobody plays"); ok("sent home from it", s.near("Bo", 8) is not None, w)

    s.go("borrowed_moon", "Bo"); s.at("Bo", "borrowed_moon:regatta", 2); s.pace("on", "fly"); s.ticks(100); s.pace("off")
    print("     crate", s.use("Bo", "borrowed_moon:crate", "borrowed_moon:regatta")); s.ticks(60)
    w = s.who("Bo"); ok("Bo rides a crate", w["vehicle"] != "", w)
    w = again("on a crate"); print("     after the crate:", w["vehicle"], w["pos"], w["ground"], w["effects"])
    ok("no weight is left over", [m for m in w["mods"] if "borrowed_moon" in m and w["ns"] != "borrowed_moon"] == [], w["mods"])

    s.pace("on", "fly")   # what is loading has only so many ticks
    for n in ["firstmark", *WORLDS]:
        s.go(n, "Bo")
        x, y, z = s.who("Bo")["pos"]
        ok(f"Bo is in {n}", s.who("Bo")["ns"] == n, s.who("Bo"))
        s.cmd("", "effect clear Bo")
        s.tp("Bo", "", x, -140, z); s.leave("Bo"); s.ticks(5); s.join("Bo"); s.ticks(160)
        w = s.who("Bo")
        if w["dead"]: s.respawn("Bo"); s.ticks(160)
        w = sane(s, "Bo", f"after leaving in the void under {n}"); print("       ", w["ns"], w["pos"], w["hp"], "of", w["max"], w["mods"])
        s.kill_player("Bo"); s.ticks(3); s.leave("Bo"); s.ticks(5); s.join("Bo"); s.ticks(5)
        if s.who("Bo")["dead"]: s.respawn("Bo")
        s.ticks(160); w = sane(s, "Bo", f"after leaving dead in {n}")
        ok(f"wakes up in {n}", w["ns"] == n, w)
    s.stop()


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
    """A real game and a friend: weapons, armour, the same person, a vote, a boss, a death, a lost connection, a mount for two, titles."""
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

    s.vote("Bo", "buried_sun:egg"); time.sleep(1)
    ok("Ada sees Bo's ballot", a.state()["screen"] == "VoteScreen", a.state()["screen"])
    a.story("pick", "keep"); s.pick("Bo", "free"); time.sleep(.6); a.shot("together_4_vote"); time.sleep(5)
    ok("the vote is over", s.facts("buried_sun:resolution") != {}); a.shot("together_5_voted"); a.screen()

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
        if s.facts("workshop:boss_nearly"): break
    time.sleep(2); ok("they win", s.facts("workshop:boss_nearly") != {}, r); a.shot("together_9_won"); time.sleep(4)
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
        foe = "buried_sun:emberling"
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
def heir(games):
    """Ada fetches the clapper of the Great Bell and never comes back. Can Bo, who joins later, hang it and go on?"""
    s = two(games, names=("Ada",)); fh = "false_heaven:"
    for w in WORLDS: s.fact(f"{w}:gate", "open")
    s.at("Ada", fh + "great_bell"); s.ticks(60); s.run("Ada", f"start:{fh}ever_well"); s.ticks(5)
    for _ in range(12):
        if s.step("Ada", fh + "ever_well") == "done": break
        s.ticks(5)
    s.ticks(20); ok("Ada has the clapper", s.bag("Ada").get(fh + "great_clapper") == 1 and s.facts(fh + "bell")[fh + "bell"] == "fetched", (s.bag("Ada"), s.facts(fh + "bell")))
    s.leave("Ada"); s.ticks(20); s.join("Bo"); s.cmd("", "gamemode survival Bo"); s.at("Bo", fh + "great_bell"); s.ticks(60)
    for q in ("the_curtain", "two_columns", "whose_account"):
        s.run("Bo", f"start:{fh}{q}"); s.ticks(5)
        for _ in range(12):
            at = s.quest("Bo", fh + q)
            if at == "done" or "step:hang" in at: break
            if "step:whom" in at: s.fact(fh + "stopped", "prudence")
            s.step("Bo", fh + q); s.ticks(5)
        print("    ", q, s.quest("Bo", fh + q))
    ok("Bo is asked to hang the clapper", "step:hang" in s.quest("Bo", fh + "whose_account"), s.quest("Bo", fh + "whose_account"))
    s.use("Bo", fh + "great_bell", fh + "great_bell"); s.ticks(500)
    if s.facts(fh + "bell")[fh + "bell"] != "hung":
        print("     at once: no. Bo asks the lost property office"); s.run("Bo", "lost"); s.ticks(5); s.use("Bo", fh + "great_bell", fh + "great_bell"); s.ticks(500)
    ok("Bo hangs the bell", s.facts(fh + "bell")[fh + "bell"] == "hung", (s.facts(fh + "bell"), s.bag("Bo")))
    ok("and is asked how it may end", "step:vote" in s.quest("Bo", fh + "whose_account"), s.quest("Bo", fh + "whose_account"))
    s.pick("Bo", "keep"); s.ticks(40); ok("the story goes on", s.quest("Bo", fh + "whose_account") == "done", (s.quest("Bo", fh + "whose_account"), s.facts(fh + "resolution")))
    s.join("Ada"); s.ticks(60); s.cmd("", "gamemode survival Ada"); sane(s, "Ada", "back later")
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


@scene()
def snacks(games):
    """Everything from the pantry, used once by two people who stand next to each other. Then the races, for two, and one leaves."""
    s = two(games)
    for w in WORLDS: s.fact(f"{w}:gate", "open")
    s.cmd("", "effect give @a resistance infinite 4 true")
    s.at("Ada", "firstmark:marta"); s.at("Bo", "firstmark:marta", 2); s.ticks(40)
    did = {}
    for i in s.pantry():
        for p in ("Ada", "Bo"): s.cmd("", f"item replace entity {p} weapon.mainhand with pantry:{i} 2"); did.setdefault(i, []).append(s.item(p))
        s.ticks(25)
        for p in ("Ada", "Bo"):
            w = s.who(p)
            if w["dead"]: ok(f"{i} does not kill", False, w); s.respawn(p); s.ticks(100)
    print("     no use here:", [i for i, r in did.items() if not any("SUCCESS" in x or "CONSUME" in x for x in r)])
    s.ticks(200); s.leave("Bo"); s.ticks(20); s.join("Bo"); s.ticks(1500)
    s.go("workshop", "Ada", "Bo")
    s.ticks(1500)
    for p in ("Ada", "Bo"): print("     mods left:", sane(s, p, "a minute after the feast")["mods"])

    for p in ("Ada", "Bo"): s.use(p, "workshop:plane")
    s.ticks(60); ok("both fly the paper round", all(s.who(p)["vehicle"] for p in ("Ada", "Bo")), s.who("Bo"))
    s.leave("Bo"); s.ticks(20); s.join("Bo"); s.ticks(200); sane(s, "Bo", "after leaving the paper round")
    s.ticks(600); s.go("workshop", "Ada"); s.ticks(100); sane(s, "Ada", "after the paper round")

    for p in ("Ada", "Bo"): s.at(p, "last_migration:race_0", 2)
    s.ticks(100)
    for p in ("Ada", "Bo"): s.signal(p, "last_migration:race_ride")
    s.use("Ada", "last_migration:derby", "last_migration:race_0"); s.ticks(150)
    ok("both sit in the derby", all(s.who(p)["vehicle"] for p in ("Ada", "Bo")), (s.who("Ada")["vehicle"], s.who("Bo")["vehicle"], s.facts("last_migration:race")))
    s.leave("Bo"); s.ticks(20); s.join("Bo"); s.ticks(100); sane(s, "Bo", "after leaving the derby")
    s.until("the derby ends", lambda: s.facts("last_migration:race").get("last_migration:race") == "off", 3000, 50)
    s.ticks(60); w = sane(s, "Ada", "after the derby"); ok("Ada got off", w["vehicle"] == "", w)

    s.pace("on", "fly")   # a crate must not outrun the land that is loading
    for p in ("Ada", "Bo"): s.at(p, "borrowed_moon:regatta", 2)
    s.ticks(100)
    for p in ("Ada", "Bo"): s.use(p, "borrowed_moon:crate", "borrowed_moon:regatta")
    s.ticks(40); ok("both ride a crate", all(s.who(p)["vehicle"] for p in ("Ada", "Bo")))
    s.leave("Ada"); s.ticks(20); s.join("Ada"); s.ticks(150); sane(s, "Ada", "after leaving the regatta")
    ok("Bo still rides", s.who("Bo")["vehicle"] != "", s.who("Bo"))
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
    s.vote("Ada", "buried_sun:egg"); time.sleep(1); see("VoteScreen")
    a.story("pick", "keep"); time.sleep(.4); b.story("pick", "free"); time.sleep(.6); a.shot("windows_5_vote"); time.sleep(5)
    ok("the vote is over", s.facts("buried_sun:resolution") != {}); a.screen(); b.screen()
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
def sights(games):
    """A real game on a server sees everything that is shot, thrown and called: each weapon, every technique, monsters that shoot. It never loses the connection."""
    s, a = meet(games); s.leave("Bo"); s.at("Ada", "firstmark:marta"); time.sleep(3); seen = {}; a.came()
    s.cmd("", "gamerule doMobSpawning false"); start = s.who("Ada")["pos"]

    def after(what):
        x = a.state()
        if not x.get("pos"): ok(f"is still there after {what}", False, x); return False
        if x["hp"] <= 0: a.respawn(); time.sleep(1.5)
        if x["screen"]: a.screen()
        for n in a.came().values(): seen.setdefault(n, what)
        if x["ns"] != "firstmark" or max(abs(p - q) for p, q in zip(x["pos"], start)) > 30: s.at("Ada", "firstmark:marta"); time.sleep(1)
        return True

    def hand(i): s.cmd("", f"item replace entity Ada weapon.mainhand with {i}"); time.sleep(.15)

    def play():
        for n, w in enumerate(s.weapons()):
            if n % 6 == 0: s.cmd("", "execute at Ada rotated 0 0 run summon husk ^ ^ ^4 {Health:6f}")
            hand(w); a.look(0, 5); a.hold("attack", 3); time.sleep(.5); a.hold("use", 25); time.sleep(1.9)
            if not after(w): return
        for c in s.classes():
            for t in s.learn("Ada", c):
                s.cast("Ada", t, "down"); s.ticks(12); s.cast("Ada", t, "up"); s.ticks(8)
                if not after(f"{c} {t}"): return
        for m in ("workshop:gluepot", "empty_throne:backlog", "empty_throne:draft_youth"):
            s.cmd("", f"execute at Ada run summon {m} ~5 ~ ~"); time.sleep(8)
            if not after(m): return
        ok("saw every kind of shot and helper of ours", {f"worldkeepers:{x}" for x in ("combat_shot", "combat_helper", "shot", "helper", "knife")} <= set(seen), seen)

    play(); print("     first seen with:", {k: v for k, v in seen.items() if k.startswith("worldkeepers:")})
    if a.state().get("pos"): alike(s, a, "after all that"); button(a); a.until("is out", lambda x: "pos" not in x, 20)
    a.stop(); s.stop()


@scene(real=1)
def feast(games):
    """A real game on a server eats and uses every food, cake and gadget by the key, high up on open ground: into the air, then on the floor. Each has to do something, its helpers have to come, and the connection has to hold."""
    s, a = meet(games); s.leave("Bo"); x, y, z = [int(v // 1) for v in s.who("Ada")["pos"]]; y = 170
    s.cmd("", "gamerule doMobSpawning false"); s.cmd("", "effect give Ada resistance infinite 4 true"); s.cmd("", f"fill {x - 14} {y} {z - 14} {x + 14} {y} {z + 14} stone"); s.tp("Ada", "", x + .5, y + 1, z + .5); time.sleep(2); a.came()
    idle, came = [], {}
    for i in ["false_heaven:birthday_cake", "false_heaven:raw_cake", "empty_throne:coronation_cake", "sleeping_kingdom:seed_cake", *(f"pantry:{i}" for i in s.pantry())]:
        s.cmd("", "clear Ada"); s.cmd("", f"item replace entity Ada weapon.mainhand with {i} 2"); s.cmd("", "effect give Ada hunger 1 255 true"); time.sleep(.3); was = s.bag("Ada")
        for down in (0, 60):
            a.look(0, down); a.hold("use", 40 if down == 0 else 4); time.sleep(2.2 if down == 0 else .8)
            st = a.state()
            if not st.get("pos"): ok(f"is still there after {i}", False, st); a.stop(); s.stop(); return
            if st["screen"]: came.setdefault(i, set()).add("screen " + st["screen"]); a.screen()
        came.setdefault(i, set()).update(n for n in a.came().values() if n not in ("minecraft:item", "minecraft:experience_orb"))
        if s.bag("Ada") == was and not came[i]: idle.append(i)
        w = s.who("Ada")
        if w["dead"]: a.respawn(); time.sleep(1.5)
        if w["ns"] != "firstmark" or abs(w["pos"][1] - y - 1) > 3 or max(abs(w["pos"][0] - x), abs(w["pos"][2] - z)) > 9: s.tp("Ada", "", x + .5, y + 1, z + .5); time.sleep(.6)
        s.cmd("", f"fill {x - 14} {y} {z - 14} {x + 14} {y} {z + 14} stone")
    print("     nothing seen from:", idle); print("     helpers from:", [i for i, c in came.items() if "worldkeepers:combat_helper" in c], " shots from:", [i for i, c in came.items() if "worldkeepers:combat_shot" in c])
    ok("the pantry called helpers", any("worldkeepers:combat_helper" in c for i, c in came.items() if i.startswith("pantry:"))); alike(s, a, "after the feast"); button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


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
def tour(games, part="firstmark museum workshop"):
    """The first hour as a new player gets it from a server, in pictures: every step, person, creature, screen and builder's place up to the first choice. Faults are noted, nothing stops it. build/friends/tour.json names the pictures."""
    s = Server(); games.append(s); s.view(8, 8); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada"); games.append(a)
    shots, notes, met = [], [], set(); world = lambda n: json.loads((friends.MAIN / f"wk/{n}.json").read_text())

    def note(x): notes.append(x); print("     note:", str(x)[:300], flush=True)

    def shot(label):
        for _ in range(16):
            x = a.state()
            if x.get("drawn", True): break
            time.sleep(.25)
        n = f"tour_{len(shots):03}"; a.shot(n); time.sleep(.12); shots.append([n, label, x.get("screen", "")]); (friends.OUT / "tour.json").write_text(json.dumps({"shots": shots, "notes": notes})); return x

    def look(what, away=5, label=""):
        for _ in range(3):
            r = s.gaze("Ada", what, away)
            if r != "again": break
            time.sleep(2.5)
        if r != "seen": note(f"{what}: {r}")
        time.sleep(.9); return shot(label or what)

    def around(where):
        for who, at, bad in s.figures("Ada"):
            if bad: note(f"{where}: {who} at {at}: {bad}")
            if who not in met and ":" in who and not who.startswith("minecraft:"): met.add(who); look(who, 4)

    def talk(who):
        look(who, 2.6); a.hold("use", 2); time.sleep(1.1)
        if a.state()["screen"] != "TalkScreen": note(f"{who}: the use key opened {a.state()['screen'] or 'nothing'}"); s.talk("Ada", who); time.sleep(.8)
        for i in range(5):
            if a.state()["screen"] != "TalkScreen": break
            shot(f"{who} says, page {i + 1}")
            try: s.answer("Ada", 0)
            except RuntimeError as e: note(f"{who}: {e}"); break
            time.sleep(.8)
        x = a.state()["screen"]
        if x and x != "TalkScreen": shot(f"{who}: {x}")
        s.bye("Ada"); a.screen(); time.sleep(.3)

    def fight(boss):
        s.at("Ada", boss, 6); time.sleep(3); s.wake("Ada", boss)
        for i in range(9): time.sleep(1.3); shot(f"{boss}, second {round(i * 1.6)}")
        for _ in range(30):
            if s.hit("Ada", boss, .2) == "none": break
            time.sleep(.35)
        else: note(f"{boss} does not fall")
        time.sleep(1.5); shot(f"{boss} is beaten"); time.sleep(3); shot(f"after {boss}")

    def quest(ns, name, until=""):
        q = next(q for q in world(ns)["quests"] if q["id"] == name)
        for st in q["steps"]:
            if st["id"] == until: return
            pin, goal, tag = st.get("pin"), st["goal"], f"{name} {st['id']}"
            try:
                if f"step:{st['id']}" not in s.quest("Ada", name): note(f"{tag}: not open, the state is {s.quest('Ada', name)}")
                if goal.startswith("boss:"): look(pin, 9, tag); fight(goal[5:])
                elif pin and any(n["id"] == pin for n in world(ns)["npcs"]): talk(pin)
                elif goal.startswith("talk:"): talk(goal[5:])
                elif pin: look(pin, 5, tag); a.hold("use", 2); time.sleep(.8); shot(f"{tag}, used")
                around(tag)
                if goal.startswith("have:"): s.cmd("", f"give Ada {goal[5:]}")
                if goal.startswith("fact:"): s.fact(*goal[5:].split("="))
                if f"step:{st['id']}" in s.quest("Ada", name): s.step("Ada", name)
                time.sleep(1.2); shot(f"{tag}, done")
                if st["id"] == "peg":
                    for i in range(12): time.sleep(2.6); shot(f"the ride, second {i * 3}")
            except RuntimeError as e:
                note(f"{tag}: {e}")
                if a.p.poll() is not None or s.p.poll() is not None: raise

    def places(ns, most=30):
        for x in world(ns)["sites"][:most]:
            try: look(x["id"], 12, f"place {x['id']}"); around(x["id"])
            except RuntimeError as e: note(f"{x['id']}: {e}")

    try:
        a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90)
        for i in range(12 if "firstmark" in part else 1): time.sleep(2); x = shot(f"first look, second {i * 2}")
        for i in range(4):
            if not a.state()["screen"]: break
            print("     screen:", a.press("nothing at all")); a.press("Normal|Fair|Continue|Start|Begin|Sign|Done|OK|Take.*"); time.sleep(1.5); shot(f"after the first screen, {i}")
        a.screen(); s.cmd("", "effect give Ada resistance infinite 4 true"); s.cmd("", "gamerule doDaylightCycle false"); s.cmd("", "time set 3000"); time.sleep(5); shot("the square")
        if "firstmark" in part:
            around("the square"); quest("firstmark", "firstmark:second_map", "marker"); quest("firstmark", "firstmark:six_targets"); quest("firstmark", "firstmark:second_map", "report"); places("firstmark")
        if "museum" in part:
            s.warp("Ada", "museum"); time.sleep(6)
            for i in range(3): shot(f"arriving in the museum {i}"); time.sleep(2)
            quest("museum", "museum:mind_the_rope"); places("museum")
        if "workshop" in part:
            s.warp("Ada", "workshop"); time.sleep(6)
            for i in range(3): shot(f"arriving in the workshop {i}"); time.sleep(2)
            quest("workshop", "workshop:one_short", "vote"); s.vote("Ada", "workshop:drawers"); time.sleep(1.5); shot("the first choice"); a.story("pick", "free"); time.sleep(3); shot("the first choice, picked"); a.screen(); places("workshop")
        for k in KEYS:
            try: a.click(k); time.sleep(1.2); shot(f"key {k}"); a.screen()
            except RuntimeError as e: note(f"key {k}: {e}")
        ok("the connection held", a.state().get("pos"))
    finally: (friends.OUT / "tour.json").write_text(json.dumps({"shots": shots, "notes": notes}))
    button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


@scene(real=1)
def tour_firstmark(games):
    """The first third of `tour`, for when the memory does not last."""
    tour(games, "firstmark")


@scene(real=1)
def tour_museum(games):
    """The second third of `tour`."""
    tour(games, "museum")


@scene(real=1)
def tour_workshop(games):
    """The last third of `tour`."""
    tour(games, "workshop")


@scene(real=1, server=False)
def texts(games):
    """Is everything we write readable? Every screen and every note of ours with the longest words of all worlds, in four windows at every size of the interface."""
    a = Client("Ada"); games.append(a); a.create("one"); a.wait("server", 120); a.until("is in a world of its own", lambda x: x.get("pos") and x["screen"] == "", 120); time.sleep(3)
    a.texts("start"); seen = set()
    for w, h in ((854, 480), (1280, 720), (1920, 1080), (2000, 1130)):
        for scale in (2, 3, 4, 0):
            # As the game does it: never less than 320 by 240 of its own dots.
            real = next(s for s in range(scale or 99, 0, -1) if w // s >= 320 and h // s >= 240 or s == 1)
            if (w, h, real) in seen: continue
            seen.add((w, h, real)); r = a.texts(w, h, scale, seconds=1500); print("     ", r["size"], r["gui"], f"{r['pages']} pages, {r['words']} words so far, {r['seconds']} s, {r['faults']} kinds of fault so far", flush=True)
            if r["size"] != f"{w}x{h}@{real}": ok(f"{w}x{h} at {scale} is what the game makes of it", False, r)
    print("     pictures:", *(f"{a.texts('pictures', 1280, 720, 3, k, seconds=1500)['pictures']} {k}" for k in ("full", "faults")), flush=True); r = a.texts("report", seconds=300); faults = r["faults"]
    lines = [f"{len(faults)} findings on {r['pages']} pages with {r['words']} words, {r['driven']} screens driven", ""]
    for s in sorted({f["screen"] for f in faults}):
        lines.append(f"== {s}")
        for f in sorted((f for f in faults if f["screen"] == s), key=lambda f: (f["kind"], -f["by"])):
            lines += [f"  {f['kind']}, by {f['by']} px   {f['at']}   {f['times']} times on {f['pages']} pages, at {' '.join(f['sizes'])}", f"      worst: {f['worst']}", f"      {f['text'][:300]!r}"]
    (friends.OUT / "texts.log").write_text("\n".join(lines) + "\n"); (friends.OUT / "texts_raw.log").write_text(json.dumps(r, indent=1)); print("\n".join(lines[:400]))
    ok("every screen of ours is looked at", not r["missing"], r["missing"]); ok("everything is readable", not faults, f"{len(faults)} findings, see texts.log"); a.stop()


@scene(real=1)
def again(games):
    """What the tour left open. Has a person who was only a sign a body after five seconds? Does Jot keep out of the way when somebody walks, stands and presses use? build/friends/again.json names the pictures."""
    s = Server(); games.append(s); s.view(8, 8); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada"); games.append(a); shots = []

    def shot(label):
        n = f"again_{len(shots):03}"; a.shot(n); time.sleep(.15); shots.append([n, label, a.state().get("screen", "")]); (friends.OUT / "again.json").write_text(json.dumps({"shots": shots, "notes": []}))

    a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90); time.sleep(6); a.screen()
    s.cmd("", "effect give Ada resistance infinite 4 true"); s.cmd("", "gamerule doDaylightCycle false"); s.cmd("", "time set 3000")
    for who in ("firstmark:dot", "firstmark:lew", "firstmark:marta"):
        for away in (3, 6):
            for _ in range(4):
                if s.gaze("Ada", who, away) != "again": break
                time.sleep(2.5)
            for wait in (1, 4, 5): time.sleep(wait); shot(f"{who} from {away}, {wait} s more")
        print("     about", who, [x for x in s.figures("Ada") if x[0] == who])
    # An old visit must not skip the end of the story.
    s.warp("Ada", "museum"); time.sleep(6); rope = "museum:mind_the_rope"; now = lambda: s.quest("Ada", rope)
    for spot in ("bay_10", "last_exhibit", "unfinished_door"): s.at("Ada", f"museum:{spot}", 3); time.sleep(3)
    s.warp("Ada", "museum"); time.sleep(4)
    def on(to):
        for _ in range(14):
            if f"step:{to}" in now() or now() == "done": break
            s.step("Ada", rope); time.sleep(1.2)
    for step, spot in (("last", "last_exhibit"), ("bay_ten", "bay_10")):
        on(step); s.at("Ada", "museum:cloakroom", 3); time.sleep(3); ok(f"{step} waits although it was seen before", f"step:{step}" in now(), now())
        s.at("Ada", f"museum:{spot}", 3); time.sleep(3); ok(f"{step} counts when it is asked for", f"step:{step}" not in now(), now()); shot(f"after {step}: {now()}")
    ok("the door is asked for", "step:door" in now(), now()); s.warp("Ada", "workshop"); time.sleep(5); ok("the quest ends behind the door", now() == "done", now()); shot("through the door")
    s.warp("Ada", "workshop"); time.sleep(8); caught = []
    for spot in ("first_gap", "spare", "pump", "stove", "huff", "forge_mouth", "nearly_bench", "tall_order"):
        s.at("Ada", f"workshop:{spot}", 2); time.sleep(3); shot(f"at {spot}")
        a.hold("use", 2); time.sleep(1); name = a.state().get("screen", ""); shot(f"use at {spot}: {name or 'no screen'}")
        if name == "TalkScreen" and spot not in ("spare", "huff", "tall_order"): caught.append(spot)
        s.bye("Ada"); a.screen(); time.sleep(.5)
    ok("Jot catches no use that is meant for something else", not caught, caught)
    button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


@scene(real=1)
def smithy(games, acts=(1, 2, 3, 4)):
    """In survival, once in every act: the material comes out of the story step, the Gate Key leads home, the forge makes one weapon of it, it is in the hand, and the frame leads back. Keys and buttons a player has. build/friends/again.json names the pictures."""
    s = Server(); games.append(s); s.view(8, 8); port = free_port(); s.port(port); a = Client("Ada"); games.append(a); shots = []

    def shot(label):
        n = f"again_{len(shots):03}"; a.shot(n); time.sleep(.15); shots.append([n, label, a.state().get("screen", "")]); (friends.OUT / "again.json").write_text(json.dumps({"shots": shots, "notes": []}))

    def through(quest):
        s.run("Ada", f"start:{quest}"); s.ticks(5); last = ""
        for _ in range(16):
            last = s.quest("Ada", quest)
            if last in ("done", "new", "locked"): break
            s.step("Ada", quest); time.sleep(1.1)
        return last

    a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90); time.sleep(6); a.screen()
    for c in ("gamemode survival Ada", "effect give Ada resistance infinite 4 true", "effect give Ada saturation infinite 1 true", "gamerule doDaylightCycle false", "time set 3000"): s.cmd("", c)
    s.fact("workshop:gate", "open"); s.fact("workshop:forge", "lit")
    for act, world, needs, quests in ((1, "buried_sun", (), ("cold_line",)), (2, "bone_orchard", ("buried_sun", "last_migration"), ("heel", "since_sunday")), (3, "false_heaven", ("bone_orchard", "borrowed_moon"), ("ever_well",)), (4, "empty_throne", ("false_heaven",), ("take_a_number",))):
        if act not in acts: continue
        for w in needs: s.fact(f"{w}:gate", "open"); s.fact(f"{w}:resolution", "share")
        s.fact(f"{world}:gate", "open"); s.warp("Ada", world); time.sleep(7); a.screen(); s.cmd("", "clear Ada"); s.cmd("", "give Ada workshop:gate_key"); a.slot(0); time.sleep(1)
        fam = next(f for f in json.loads((friends.MAIN / f"wk/{world}.json").read_text())["families"] if f.get("boss"))
        for q in quests: end = through(f"{world}:{q}"); print(f"     {q}: {end}")
        time.sleep(1.5); a.screen(); bag = s.bag("Ada"); has = [bag.get(fam[k], 0) for k in ("boss", "puzzle", "metal")]
        ok(f"act {act}: the story step gives 2, 1 and 8", has[0] >= 2 and has[1] >= 1 and has[2] >= 8, (has, bag)); shot(f"act {act}, the material")
        a.slot(0); time.sleep(.5); a.hold("use", 2); time.sleep(7); x = a.state(); ok(f"act {act}: the Gate Key leads home", x["ns"] == "workshop", x["ns"]); a.screen(); shot(f"act {act}, home with the key")
        s.at("Ada", "workshop:forge_mouth", 1); time.sleep(3); where = s.front("Ada", "worldkeepers:forge"); time.sleep(1.5); shot(f"act {act}, before the forge ({where})"); a.hold("use", 2); time.sleep(1.5)
        ok(f"act {act}: the forge opens", a.state()["screen"] == "ForgeScreen", a.state()["screen"]); shot(f"act {act}, the forge"); was = s.bag("Ada")
        print("     buttons:", a.press("Forge it")); time.sleep(2); shot(f"act {act}, after Forge it"); bag = s.bag("Ada"); made = [i for i in bag if bag[i] > was.get(i, 0)]
        ok(f"act {act}: the first page makes one weapon of this world, and the material is spent", len(made) == 1 and made[0].startswith(world) and [was[fam[k]] - bag.get(fam[k], 0) for k in ("boss", "puzzle", "metal")] == [2, 1, 8], (made, was, bag)); a.screen(); time.sleep(.5)
        held = ""
        for i in range(9):
            a.slot(i); time.sleep(.4); held = str(s.cmd("", "data get entity Ada SelectedItem.id"))
            if made and made[0] in held: break
        ok(f"act {act}: the weapon is in the hand", made and made[0] in held, held); a.look(0, 5); time.sleep(.5); a.hold("attack", 4); time.sleep(.3); shot(f"act {act}, {made} in the hand"); time.sleep(1)
        s.at("Ada", "workshop:gate_ring", 1); time.sleep(3); where = s.front("Ada", "worldkeepers:gate", 48, world)
        if where == "nowhere": s.at("Ada", "workshop:spare", 1); time.sleep(3); where = s.front("Ada", "worldkeepers:gate", 40, world)   # the last one is in the house
        time.sleep(1.5); shot(f"act {act}, before the frame ({where})"); a.hold("forward", 25); time.sleep(8)
        ok(f"act {act}: back through the frame", a.state()["ns"] == world, a.state()["ns"]); a.screen(); shot(f"act {act}, back")
    button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()


@scene(real=1)
def fourth(games):
    """Only the last act of `smithy`."""
    smithy(games, (4,))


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
def yard(games):
    """Who stands in the first view and how close people come, the six targets before and after a hit, the difficulty paper. build/friends/yard_*.png"""
    s = Server(); games.append(s); s.view(8, 8); s.pace("on"); port = free_port(); s.port(port); a = Client("Ada"); games.append(a); n = [0]
    def shot(label): time.sleep(.3); a.shot(f"yard_{n[0]:02}_{label}"); n[0] += 1; time.sleep(.2); return a.state()
    a.connect(port); a.until("is in the world", lambda x: x.get("pos"), 90); time.sleep(4); shot("arrived"); a.screen()
    s.cmd("", "op Ada"); s.cmd("", "gamemode survival Ada"); s.cmd("", "effect give Ada resistance infinite 4 true"); s.cmd("", "gamerule doDaylightCycle false"); s.cmd("", "time set 3000")
    close = 0
    for i in range(45):
        time.sleep(1); close += "passed" in str(s.cmd("Ada", "execute if entity @e[type=worldkeepers:npc,distance=..1.5]")).lower()
        if i % 15 == 14: shot(f"start_{i}")
    ok("nobody comes closer than 1.5 blocks to a player who stands still", close == 0, f"{close} of 45 seconds")
    a.click("Worldkeepers: Journal"); time.sleep(1.5); a.point(208, -126); time.sleep(1); shot("settings"); print("     settings:", a.press("Difficulty.*")); time.sleep(1); ok("the paper is open", a.state()["screen"] == "DifficultyScreen", a.state()["screen"]); shot("paper")
    for x, name in ((-198, "gentle"), (66, "cruel"), (198, "merciless")): a.point(x, 0); time.sleep(.8); shot(f"paper_{name}")
    a.screen(); time.sleep(.5); a.screen()
    for _ in range(4):
        if s.gaze("Ada", "firstmark:targets", 6) != "again": break
        time.sleep(2.5)
    time.sleep(1.5); shot("targets"); s.cmd("Ada", "tp @s ~ ~ ~ ~50 0"); time.sleep(1); shot("targets_side")
    for _ in range(3): s.gaze("Ada", "firstmark:targets", 3); time.sleep(.6)
    s.cmd("Ada", "tp @s ~ ~ ~ -90 8"); time.sleep(.6); a.hold("forward", 6); time.sleep(.8); s.cmd("Ada", "tp @s ~ ~ ~ -70 20"); time.sleep(.6); shot("close"); a.hold("attack", 2); time.sleep(.2); shot("jump"); shot("jump_2"); time.sleep(1.5); shot("yours"); print("     bag:", s.bag("Ada"))
    button(a); a.until("is out", lambda x: "pos" not in x, 20); a.stop(); s.stop()
