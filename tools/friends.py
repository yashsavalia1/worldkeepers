#!/usr/bin/env python3
"""tools/friends.py scan            does common code touch client classes?
tools/friends.py [scene ...]       play with friends: a dedicated server with scripted players, and real hidden games where a scene needs them
tools/friends.py list              all scenes
tools/friends.py pack FILE.mrpack [scene ...]   the same on the finished pack: its own jars, the names of the released game. Without names: PACKED
                                   "now" before the scenes: the pack's mods with our code of this moment
Without names: every scene that needs no real game. Logs, saves and pictures: build/friends, or build/$WK_OUT for a second run beside it.

The server is Minecraft's own game-test server in a dedicated environment. It needs no eula.txt, so nobody agrees to anything here.
It listens on 127.0.0.1 only."""
from contextlib import ExitStack
import hashlib, json, os, queue, re, shutil, signal, socket, subprocess, sys, threading, time, traceback, zipfile
from importlib.machinery import SourceFileLoader
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.dont_write_bytecode = True
check = SourceFileLoader("check", str(ROOT / "check")).load_module()
OUT = ROOT / "build" / os.environ.get("WK_OUT", "friends")   # another folder: a second run beside the first
check.OUT = OUT / "dev"
SRC = ROOT / "tools/friends"
MAIN, TESTS, MINE = OUT / "dev/main", OUT / "dev/gametest", OUT / "dev/friends"
SCENES, BAD = {}, []
PACK = []   # the jars of the finished pack, when that is played
FRONT = []  # the same for a player's game, with the pack file first
NAMES, FIELDS = {}, []   # readable names of classes, and of the few private fields the harness reads
PACKED = ["leave", "evening", "story", "question", "stops", "chest", "house", "fresh"]
GRADLE = Path.home() / ".gradle/caches"


def scene(real=0, server=True):
    """real: how many real games with a window it needs. server: whether it starts a server."""
    def add(f):
        SCENES[f.__name__] = (f, real, server)
        return f
    return add


def ok(what, true, detail=""):
    print(("  ok    " if true else "  WRONG ") + what + (f"   {detail}" if detail != "" and not true else ""), flush=True)
    if not true: BAD.append(f"{NOW}: {what} {detail}")
    return true


NOW = ""


class Game:
    """One Java process that takes orders."""
    count = 0
    all = []   # also those that never got ready

    def __init__(self, name, cmd, cwd):
        cwd.mkdir(parents=True, exist_ok=True)
        self.name, self.log = name, OUT / f"{NOW}_{name}.log"
        self.answers, self.events = {}, queue.Queue()
        self.out = open(self.log, "a")
        self.p = subprocess.Popen(list(map(str, cmd)), cwd=cwd, env={**os.environ, "ALSOFT_DRIVERS": "null"}, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors="replace")
        Game.all.append(self)
        threading.Thread(target=self.read, daemon=True).start()

    def read(self):
        for l in self.p.stdout:
            if l.endswith(("[_]\n", "[+]\n")): continue
            self.out.write(l); self.out.flush()
            if not l.startswith("FRIENDS "): continue
            _, i, text = l.rstrip("\n").split(" ", 2)
            if i.isdigit(): self.answers[int(i)] = json.loads(text)
            else: self.events.put((i, text))

    def wait(self, event, seconds=120):
        end = time.time() + seconds
        while time.time() < end:
            try:
                e, text = self.events.get(timeout=.5)
                if e == event: return text
            except queue.Empty:
                if self.p.poll() is not None: raise RuntimeError(f"{self.name} stopped with {self.p.returncode}, see {self.log}")
        raise RuntimeError(f"{self.name}: no {event} after {seconds} s, see {self.log}")

    def ask(self, verb, *args, seconds=120):
        Game.count += 1
        n = Game.count
        try:
            self.p.stdin.write("\t".join([str(n), verb, *map(str, args)]) + "\n"); self.p.stdin.flush()
        except OSError: raise RuntimeError(f"{self.name} is gone, see {self.log}")
        end = time.time() + seconds
        while n not in self.answers:
            if self.p.poll() is not None and n not in self.answers: raise RuntimeError(f"{self.name} stopped with {self.p.returncode} at {verb} {args}, see {self.log}")
            if time.time() > end:
                self.p.send_signal(signal.SIGQUIT); time.sleep(3)   # what every thread is doing, into the log
                raise RuntimeError(f"{self.name}: no answer to {verb} {args} after {seconds} s, see {self.log}")
            time.sleep(.004)
        a = self.answers.pop(n)
        if isinstance(a, dict) and "error" in a: raise RuntimeError(f"{self.name}: {verb} {args} {a['error']}")
        return a

    def __getattr__(self, verb):
        side = "c:" if isinstance(self, Client) and not verb.startswith("s_") else "s:"
        return lambda *a, **k: self.ask(side + verb.removeprefix("s_"), *a, **k)

    def cut(self):
        """Pulls the plug on exactly this process."""
        if self.p.poll() is None: self.p.kill()
        self.p.wait()

    def errors(self):
        """Without the note about beds, bells and the like that Minecraft writes while it repairs its own index after a crash, and without what Controlify says about itself in the pack."""
        seen = []
        for l in self.log.read_text(errors="replace").splitlines():
            k = re.sub(r"^\[[^]]*\]", "", l)[:240]
            if re.search(r"/ERROR|/FATAL|Exception|Caused by|at dev\.worldkeepers", l) and not check.NOISE.search(l) and "POI data mismatch" not in l and "Error loading class" not in l and "advancement toms_storage:unlock_redstone" not in l and not (FRONT and re.search(r"controlify|SteamDeckUtil|SodiumVideoOptionsScreen|remappable @Shadow", l)) and k not in seen: seen.append(k)
        return seen


def java(*extra):
    return [check.JAVA / "java", "-XX:+UseSerialGC", *(check.SHARED / "jvm.args").read_text().splitlines(), *extra]


def unpack(file, now):
    """Every jar the pack puts on a server, and ours out of it. Then the harness, translated to the names of the released game."""
    z = zipfile.ZipFile(file); have = check.MAIN / "build/companions"; own = OUT / "pack"; own.mkdir(parents=True, exist_ok=True)
    FRONT.append(Path(file))
    want, inside = {"BossHealthOverlay": "events", "KeyMapping": "key", "ChatComponent": "allMessages", "DisconnectedScreen": "details"}, ""
    for l in next(GRADLE.glob("fabric-loom/1.21.1/loom.mappings*/mappings.tiny")).read_text().splitlines():
        p = l.split("\t")
        if p[0] == "c": inside = re.split(r"[/$]", p[3])[-1]; NAMES[re.split(r"[/$]", p[2])[-1]] = inside
        elif p[1:2] == ["f"] and p[-1] == want.get(inside): FIELDS.append(f"{p[-1]}={p[-2]}")
    for f in json.loads(z.read("modrinth.index.json"))["files"]:
        if "automodpack" in f["path"]: continue  # it stops every join with its own windows, tools/packtest.py update tests it
        if f.get("env", {}).get("client") != "unsupported" and f["path"].endswith((".jar", ".zip")): FRONT.append(have / f["path"].split("/")[-1])
        if f.get("env", {}).get("server") != "required" or not f["path"].endswith(".jar"): continue
        jar = have / f["path"].split("/")[-1]
        if "xaero" in jar.name: print(f"left out: {jar.name}, it only gets ready in Minecraft's own server start, which asks for the EULA"); continue
        if hashlib.sha1(jar.read_bytes()).hexdigest() != f["hashes"]["sha1"]: sys.exit(f"{jar} is not the file of the pack")
        PACK.append(jar)
    for n in z.namelist():
        if n.startswith("overrides/mods/") and n.endswith(".jar"): jar = own / n.split("/")[-1]; jar.write_bytes(z.read(n)); PACK.append(jar)
    # The released Fabric API comes without its part for game tests, and without that the server asks for a EULA.
    PACK.append(next(f for f in GRADLE.glob("modules-2/files-2.1/net.fabricmc.fabric-api/fabric-gametest-api-v1/*/*/*.jar") if "sources" not in f.name))
    cp = check.cp("runtime")
    lib = [next(GRADLE.glob(f"modules-2/files-2.1/net.fabricmc/{n}/*/*/{n}-*[0-9].jar")) for n in ("tiny-remapper", "mapping-io")] + [c for c in cp if "/org.ow2.asm/" in str(c)]
    for d in (MINE, TESTS, *[MAIN][:now]):
        jar = own / f"{d.name}.jar"; jar.unlink(missing_ok=True)
        subprocess.run([check.JAVA / "java", "-cp", ":".join(map(str, lib)), "net.fabricmc.tinyremapper.Main", d, jar, next(GRADLE.glob("fabric-loom/1.21.1/loom.mappings*/mappings.tiny")), "named", "intermediary", *cp, *check.cp("clientRuntime"), MAIN, "--mixin"], check=True, stdout=subprocess.DEVNULL)
    if now:
        ours = next(i for i, j in enumerate(PACK) if j.parent == own)
        old, new = zipfile.ZipFile(PACK[ours]), zipfile.ZipFile(own / "main.jar"); jar = own / "worldkeepers-now.jar"
        with zipfile.ZipFile(jar, "w") as out:
            for z, mine in ((old, False), (new, True)):
                for i in z.infolist():
                    if i.filename == "fabric.mod.json" and not mine:
                        m = json.loads(z.read(i)); m["mixins"] = json.loads(new.read(i.filename))["mixins"]; out.writestr(i, json.dumps(m)); continue
                    if bool(re.match(r"dev/|wk[/_]|assets/[^/]+/lang/|.*\.mixins\.json$", i.filename)) == mine and not i.is_dir(): out.writestr(i, z.read(i))
        PACK[ours] = jar
    FRONT.append(PACK[next(i for i, j in enumerate(PACK) if j.parent == own)])
    print(f"{file}: {len(FRONT) - 1} files in the game, {len(PACK)} jars on the server{', our code of this moment' if now else ''}")


def server(mod, memory="1100m"):
    """The command for a dedicated game-test server with this mod of ours beside the pack or the compiled state."""
    if not PACK: return java(f"-Xmx{memory}", "-Dfabric-api.gametest", "-cp", ":".join(map(str, [MAIN, mod, *check.cp("runtime")])), "net.fabricmc.loader.impl.launch.knot.KnotServer", "nogui")
    libs = [c for c in map(str, check.cp("runtime")) if not re.search(r"/loom-cache/|/dev/lib/|loom.mappings|dev-launch-injector|/net.fabricmc.fabric-api/|minecraftMaven", c)]
    game = [GRADLE / "fabric-loom/1.21.1/minecraft-extracted_server.jar", next(GRADLE.glob("modules-2/files-2.1/net.fabricmc/intermediary/1.21.1/*/intermediary-1.21.1-v2.jar"))]
    return [check.JAVA / "java", "-XX:+UseSerialGC", "-Xmx2g", "-Dfabric-api.gametest", "-Dfabric.addMods=" + ":".join(map(str, [*PACK, OUT / f"pack/{mod.name}.jar"])), "-cp", ":".join(map(str, [*libs, *game])), "net.fabricmc.loader.impl.launch.knot.KnotServer", "nogui"]


class Server(Game):
    """Keeps its world between starts as long as fresh is False."""

    def __init__(self, fresh=True, name="server", seed=0):
        run = OUT / "server"
        if fresh: shutil.rmtree(run, ignore_errors=True)
        time_was = 0 if fresh or not (run / "clock").exists() else int((run / "clock").read_text())
        # Voice chat opens a port of its own.
        (run / "config/voicechat").mkdir(parents=True, exist_ok=True); (run / "config/voicechat/voicechat-server.properties").write_text(f"port={free_port()}\nbind_address=127.0.0.1\n")
        if PACK:   # what our server package lays there and a .mrpack keeps for the game alone
            z = zipfile.ZipFile(FRONT[0]); n = "config/yosbr/config/yigd.json"; (run / n).parent.mkdir(parents=True, exist_ok=True); (run / n).write_bytes(z.read("client-overrides/" + n if "client-overrides/" + n in z.namelist() else "overrides/" + n))
        run_it = server(MINE); super().__init__(name, [run_it[0], f"-Dfriends.seed={seed}", *run_it[1:]], run)
        self.dir, self.paced = run, False
        self.kind = json.loads(self.wait("server", 600))
        if time_was: self.clock(time_was)

    def ticks(self, n): return self.ask("s:ticks", n, seconds=30 + n)

    def pace(self, *how):
        self.paced = how[0] == "on"
        return self.ask("s:pace", *how)

    def until(self, what, test, ticks=600, step=5):
        for _ in range(ticks // step):
            v = test()
            if v: return v
            self.ticks(step)
        ok(what, False, "never happened")
        return None

    def go(self, ns, *who):
        """Sends these players to a world and waits, at real speed, until they stand there."""
        was = self.paced; self.pace("on", "fly")
        for p in who: self.warp(p, ns)
        self.until(f"arrives in {ns}", lambda: all(self.who(p)["ns"] == ns for p in who), 2600, 10); self.ticks(20)
        if not was: self.pace("off")

    def keep_time(self): (self.dir / "clock").write_text(str(self.clock()))

    def stop(self):
        self.keep_time()
        try: self.quit()
        except RuntimeError: pass
        t = time.time()
        try: self.p.wait(60)
        except subprocess.TimeoutExpired:
            self.p.send_signal(signal.SIGQUIT)   # writes what every thread is doing into the log
            try: self.p.wait(240)
            except subprocess.TimeoutExpired: self.cut(); ok("the server stops", False, f"see {self.log}")
            # Minecraft writes all new land before it goes, which takes a while after a journey through every world.
            ours = re.findall(r"dev\.worldkeepers\.[\w.$]+", re.split(r'\n"Server thread"', self.log.read_text(errors="replace"))[-1].split("\n\n")[0])
            print(f"     the server took {time.time() - t:.0f} s to stop"); ok("and none of it is ours", not ours, ours[:4])

    def crash(self):
        self.keep_time()
        self.cut()


class Client(Game):
    def __init__(self, user, fresh=True, memory=0, uuid=""):
        self.memory = memory or 2500; memory = memory or 1400
        run = OUT / user
        if fresh: shutil.rmtree(run, ignore_errors=True); (OUT / f"{NOW}_{user}.log").unlink(missing_ok=True)
        run.mkdir(parents=True, exist_ok=True)
        (run / "options.txt").write_text("onboardAccessibility:false\npauseOnLostFocus:false\ntutorialStep:none\nsoundCategory_master:0.0\nenableVsync:false\nmaxFps:60\nrenderDistance:7\nsimulationDistance:6\nguiScale:2\nskipMultiplayerWarning:true\njoinedFirstServer:true\n")
        game = ["net.fabricmc.loader.impl.launch.knot.KnotClient", "--username", user, "--version", "1.21.1", "--accessToken", "0", "--assetIndex", "1.21.1-17", "--assetsDir", Path.home() / ".gradle/caches/fabric-loom/assets", "--gameDir", run, "--width", "1280", "--height", "720"] + (["--uuid", uuid] if uuid else [])
        if FRONT: start = self.packed(run)
        else:
            jar = re.search(r"fabric\.gameJarPath\.client=(.+)", (check.MAIN / ".gradle/loom-cache/launch.cfg").read_text()).group(1)
            start = [*java(f"-Xmx{memory}m", f"-Dfabric.gameJarPath.client={jar}")[1:], "-cp", ":".join(map(str, [MAIN, MINE, *check.cp("clientRuntime")]))]
        super().__init__(user, [check.JAVA / "java", *["-XstartOnFirstThread"][:sys.platform == "darwin"], f"-Dharness.out={OUT}", *start, *game], run)
        self.wait("ready", 180)

    def state(self):
        """With readable names of the screens, also in the released game."""
        s = self.ask("c:state"); s["screen"] = NAMES.get(s["screen"], s["screen"])
        return s

    def packed(self, run):
        """All mods and settings of the pack, but without sound and never idle."""
        z = zipfile.ZipFile(FRONT[0]); quiet = dict(l.split(":", 1) for l in (run / "options.txt").read_text().splitlines()); (run / "options.txt").unlink()
        for n in z.namelist():
            if n.startswith(("client-overrides/", "overrides/config/")) and not n.endswith("/"): f = run / n.split("/", 1)[1]; f.parent.mkdir(parents=True, exist_ok=True); f.write_bytes(z.read(n))
        f = run / "config/yosbr/options.txt"; f.write_text("\n".join([l for l in f.read_text().splitlines() if l.split(":")[0] not in quiet] + [f"{k}:{v}" for k, v in quiet.items()]) + "\n")
        (run / "config/dynamic_fps.json").write_text('{"enabled": false}')
        (run / "shaderpacks").mkdir(exist_ok=True)
        for f in FRONT[1:]:
            if f.suffix == ".zip": shutil.copy(f, run / "shaderpacks")
        libs = [c for c in map(str, check.cp("clientRuntime")) if not re.search(r"/loom-cache/|/dev/lib/|loom.mappings|dev-launch-injector|/net.fabricmc.fabric-api/|minecraftMaven", c)]
        libs += [GRADLE / "fabric-loom/1.21.1/minecraft-client.jar", next(GRADLE.glob("modules-2/files-2.1/net.fabricmc/intermediary/1.21.1/*/intermediary-1.21.1-v2.jar"))]
        return [f"-Xmx{self.memory}m", "-XX:+UseSerialGC", "-Dfriends.names=" + ",".join(FIELDS), "-Dfabric.addMods=" + ":".join(map(str, [*(f for f in FRONT[1:] if f.suffix == ".jar"), OUT / "pack/friends.jar"])), "-cp", ":".join(map(str, libs))]

    def until(self, what, test, seconds=60):
        end = time.time() + seconds
        while time.time() < end:
            v = test(self.state())
            if v: return v
            time.sleep(.25)
        ok(f"{self.name}: {what}", False, self.state())
        return None

    def join(self, port):
        self.connect(port)
        return self.until("is in the world", lambda s: s.get("pos") and s["screen"] == "", 90)

    def photo(self, name):
        self.until("has drawn everything", lambda s: s.get("drawn"), 20)
        self.shot(name)
        time.sleep(.3)

    def stop(self):
        try: self.quit()
        except RuntimeError: pass
        try: self.p.wait(40)
        except subprocess.TimeoutExpired: self.cut()


class Late:
    """A wire to the server that is so many milliseconds long, there and back."""

    def __init__(self, port, trip):
        self.half = trip / 2000
        self.s = socket.create_server(("127.0.0.1", 0)); self.port = self.s.getsockname()[1]
        self.to = port
        threading.Thread(target=self.accept, daemon=True).start()

    def accept(self):
        while True:
            try: a, _ = self.s.accept()
            except OSError: return
            b = socket.create_connection(("127.0.0.1", self.to))
            for x in (a, b): x.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
            for x, y in ((a, b), (b, a)):
                q = queue.Queue()
                threading.Thread(target=self.take, args=(x, q), daemon=True).start()
                threading.Thread(target=self.give, args=(y, q), daemon=True).start()

    def take(self, x, q):
        while True:
            try: d = x.recv(65536)
            except OSError: d = b""
            q.put((time.time() + self.half, d))
            if not d: return

    def give(self, y, q):
        while True:
            t, d = q.get()
            time.sleep(max(0, t - time.time()))
            if not d:
                try: y.shutdown(socket.SHUT_WR)
                except OSError: pass
                return
            try: y.sendall(d)
            except OSError: return


def free_port():
    with socket.create_server(("127.0.0.1", 0)) as s: return s.getsockname()[1]


def scan():
    """Constant pools of all common classes, without starting anything."""
    bad = []
    for f in sorted(MAIN.rglob("dev/worldkeepers/**/*.class")):
        rel = str(f.relative_to(MAIN))
        if rel.startswith("dev/worldkeepers/client/"): continue
        d = f.read_bytes()
        for w in set(re.findall(rb"net/minecraft/client/[\w/$]+|com/mojang/blaze3d/[\w/$]+|dev/worldkeepers/client/[\w/$]+|net/fabricmc/[\w/]+/client/[\w/$]+", d)): bad.append(f"{rel} names {w.decode()}")
    print("\n".join(bad) or "no common class names a client class")
    return bad


def compile_all():
    if "WK_ALONE" not in os.environ: check.pull()   # set: this copy as it is, to try something before it is handed in
    check.build()
    MINE.mkdir(parents=True, exist_ok=True)
    shutil.copytree(SRC / "res", MINE, dirs_exist_ok=True)
    shutil.copy(ROOT / "tools/shots/res/harness.mixins.json", MINE)
    r = subprocess.run([check.JAVA / "javac", "-proc:none", "-nowarn", "--release", "21", "-g", "-d", MINE, "-cp", ":".join(map(str, [*check.cp("clientRuntime"), *check.cp("runtime"), MAIN])),
                    *map(str, [*(SRC / "src").rglob("*.java"), ROOT / "tools/shots/src/harness/mixin/WindowMixin.java"])], capture_output=True, text=True)
    if r.returncode: sys.exit(r.stderr[-4000:])


class Shared(check.Slot):
    """A place everybody queues for. The lane of this copy belongs to the first run."""
    @property
    def paths(self):
        self.own = False
        return [check.LOCKS / f"{self.name}.{i}" for i in range(min(self.count, json.loads((check.SHARED / "limits.json").read_text())[self.name]))]


def play(n):
    global NOW
    NOW, f, games, began = n, SCENES[n][0], [], time.time()
    print(f"{n}: {(f.__doc__ or '').strip()}", flush=True)
    for old in OUT.glob(f"{n}_*.log"): old.unlink()
    try: f(games)
    except Exception as e:
        ok("plays to the end", False, f"{type(e).__name__}: {e}")
        if not isinstance(e, RuntimeError): traceback.print_exc()
    finally:
        while Game.all: Game.all.pop().cut()
    for g in {g.log: g for g in games}.values():
        bad = g.errors()
        for l in bad[:25]: print(f"  {g.name}: {l}")
        ok(f"no error in the log of {g.name}", not bad, f"{len(bad)} lines, see {g.log}")
    print(f"{n}: {time.time() - began:.0f} s", flush=True)


def main(names):
    sys.path.insert(0, str(SRC))
    if names == ["list"]:
        import scenes
        for n, (f, real, _) in SCENES.items(): print(f"{n:16} {f"{real} real game{'s'[:real > 1]} " if real else '':13}{(f.__doc__ or '').strip()}")
        return
    pack = Path(names[1]).resolve() if names[:1] == ["pack"] else None
    now = names[2:3] == ["now"]
    if pack: names = names[2 + now:] or PACKED
    with check.Slot(f"checkout-{OUT.name}-tool", 1):
        OUT.mkdir(parents=True, exist_ok=True)
        compile_all()
        if pack: unpack(pack, now)
        bad = scan()
        if names == ["scan"]: sys.exit(1 if bad else 0)
        import scenes   # after compiling, so that both sides are of the same moment
        todo = names or [n for n in SCENES if not SCENES[n][1]]
        if set(todo) - set(SCENES): sys.exit(f"no scene {set(todo) - set(SCENES)}")
        for kind in sorted({SCENES[n][1:] for n in todo}):
            mine, (real, server) = [n for n in todo if SCENES[n][1:] == kind], kind
            allowed = len(check.Slot("client", 3).paths)
            if real > allowed:   # holding one while waiting for the other would stop everybody
                print(f"{', '.join(mine)}: needs {real} windows at once, dev/limits.json allows {allowed}"); BAD.append(f"{mine} not played")
                continue
            while mine:
                print("waiting for a place", flush=True)
                with ExitStack() as slots:
                    # The game before the client, as everybody does. After eight minutes it is somebody else's turn.
                    if server: slots.enter_context(check.Slot("game", 2) if OUT.name == "friends" else Shared("game", 3))
                    for _ in range(real): slots.enter_context(check.Slot("client", 3))
                    end = time.time() + 480
                    while mine and time.time() < end: play(mine.pop(0))
    print("\n".join(["", "WRONG:", *BAD]) if BAD else "\nFRIENDS OK")
    sys.exit(1 if BAD else 0)


if __name__ == "__main__":
    sys.modules["friends"] = sys.modules["__main__"]
    main(sys.argv[1:])
