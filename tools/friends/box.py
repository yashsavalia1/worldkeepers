#!/usr/bin/env python3
"""tools/friends/box.py HOST PACK.mrpack [scene ...]    friends.py pack, with server and real game on a Linux computer. WK_SERVER=OTHER.mrpack: the server plays that pack instead. WK_OUT=NAME: a second run beside the first, from the same copy; results in build/box/result/NAME. WK_BUILT=NAME: no compiling, takes what that run compiled
WK_QA=1 with "now": the pack exactly as it is, only the scripts of client/ui/Qa* are those of this moment

For when this Mac has no memory to spare. Everything there lives in ~/wkproof, in the same folders as here, and runs in a closed session: a virtual desktop,
its own network with nothing in it, no sound devices, no microphone, none of the sockets of the real desktop. When the session ends, everything in it ends."""
import hashlib, json, os, re, shlex, subprocess, sys, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve(); ROOT = HERE.parents[2]; HOME = Path.home(); GRADLE = HOME / ".gradle/caches"

SEALED = r'''#!/bin/bash
# sealed.sh COMMAND...   Two at a time, a third waits, and only while there is memory. The owner plays on the live server of this computer: everything here goes last.
R=$HOME/wkproof; mkdir -p $R; T=0
while :; do for L in "" 2; do exec 9> $R/lock$L; flock -n 9 && break 2; done; T=$((T+1)); [ $T -eq 1 ] && echo "all places are taken, waiting"; [ $T -gt 540 ] && exit 9; kill -0 $PPID 2> /dev/null || exit 9; sleep 5; done
NEED=13 LOW=7; exec 7> $R/lock3; until flock -w 5 7; do kill -0 $PPID 2> /dev/null || exit 9; done; exec 7>&-   # a third place existed for an hour
mkdir -p $R/run$L $R/home$L; chmod 700 $R/run$L
# The desktop of the run before may need a moment longer to go than its place.
exec 6> $R/run$L/wayland-wktest.lock; until flock -w 5 6; do kill -0 $PPID 2> /dev/null || exit 9; done; exec 6>&-
# One start at a time. Then every free place of the test servers is taken until the game has its memory, or they start into the gap.
exec 8> $R/start; until flock -w 5 8; do kill -0 $PPID 2> /dev/null || exit 9; [ $SECONDS -lt 4500 ] || { echo "another start holds its turn"; exit 9; }; done
END=$((SECONDS + 3600))
W=0; until [ "$(awk '/MemAvailable/{print int($2/1048576)}' /proc/meminfo)" -ge $NEED ]; do W=$((W+1)); [ $W -gt 270 ] && { echo "not enough memory for 45 minutes"; exit 9; }; kill -0 $PPID 2> /dev/null || exit 9; sleep 10; done
printf '#!/bin/bash\nexport DISPLAY=:0 HOME=%q\ncd %q\nexec %s\n' "$R/$MAC" "$R" "$*" > $R/session$L.sh; chmod +x $R/session$L.sh
( exec 9>&-; for s in $HOME/wkfar*/slots $HOME/wkhot*/slots; do for i in {1..12}; do exec {f}> $s/$i && { flock -n $f || exec {f}>&-; }; done; done; exec sleep 110 ) 2> /dev/null &
H=$!; exec 8>&-
nice -n 19 ionice -c 3 unshare --user --map-current-user --keep-caps --mount --net --pid --fork --kill-child --mount-proc bash -c "
for d in /dev/snd /run/user /run/dbus /tmp/.X11-unix; do mount -t tmpfs none \$d; done; chmod 1777 /tmp/.X11-unix; ip link set lo up; echo 1000 > /proc/self/oom_score_adj
exec env -i PATH=/usr/bin HOME=$R/home$L USER=$USER LANG=C.UTF-8 ALSOFT_DRIVERS=null WK_SERVER=$WK_SERVER WK_OUT=${WK_OUT:-friends} WK_QA=$WK_QA XDG_RUNTIME_DIR=$R/run$L dbus-run-session -- kwin_wayland --virtual --xwayland --no-lockscreen --no-global-shortcuts --width 1280 --height 720 --socket wayland-wktest --exit-with-session $R/session$L.sh" 9>&- &
P=$!; trap '' PIPE; trap 'kill -9 $P $H 2> /dev/null; exit 9' TERM INT HUP   # whoever listened may be gone: end the game first, then talk
while kill -0 $P 2>/dev/null; do sleep 2; kill -0 $PPID 2> /dev/null || { kill -9 $P $H; exit 9; }; [ $SECONDS -lt $END ] || { kill -9 $P; echo "STOPPED: longer than an hour"; }; [ "$(awk '/MemAvailable/{print int($2/1048576)}' /proc/meminfo)" -ge $LOW ] || { kill -9 $P; echo "STOPPED: less than $LOW GB available"; }; done; kill $H 2> /dev/null; wait $P
'''


def whole(jar, new):
    """friends.py takes only our code out of the build. Here also its data, pictures and models: everything the build has goes before what the pack had."""
    import zipfile
    if os.environ.get("WK_QA"):
        old = next(j for j in jar.parent.glob("worldkeepers-*.jar") if j.name != jar.name)
        with zipfile.ZipFile(old) as a, zipfile.ZipFile(new) as b, zipfile.ZipFile(jar.with_suffix(".tmp"), "w") as out:
            qa = lambda n: n.startswith("dev/worldkeepers/client/ui/Qa")
            for z, names in ((a, [n for n in dict.fromkeys(a.namelist()) if not qa(n)]), (b, [n for n in b.namelist() if qa(n)])):
                for n in names:
                    if not n.endswith("/"): out.writestr(n, z.read(n))
        jar.with_suffix(".tmp").replace(jar); print(f"the pack's own {old.name}, with the scripts of this moment"); return
    with zipfile.ZipFile(jar) as a, zipfile.ZipFile(new) as b, zipfile.ZipFile(jar.with_suffix(".tmp"), "w") as out:
        mine = set(b.namelist()) - {"fabric.mod.json"}
        # The pack's old number would be refused by the code of this moment, see Net.SINCE.
        meta = json.dumps(json.loads(a.read("fabric.mod.json")) | {"version": "99.0.0"})
        for z, names in ((a, [n for n in dict.fromkeys(a.namelist()) if n not in mine]), (b, sorted(mine))):
            for n in names:
                if not n.endswith("/"): out.writestr(n, meta if n == "fabric.mod.json" else z.read(n))
    jar.with_suffix(".tmp").replace(jar)


def there():
    """Runs on the other computer: friends.py, but what was compiled comes from the Mac."""
    sys.path.insert(0, str(ROOT / "tools")); import friends
    sys.modules["friends"] = friends; friends.compile_all = lambda: None
    # Every closed run counts its processes from 1, so a ticket of a run that was ended would look alive in the next one for good.
    import tempfile; friends.check.LOCKS = Path(tempfile.mkdtemp(prefix="locks"))
    friends.check.NOISE = re.compile(friends.check.NOISE.pattern + "|UnknownHost|Microphone|TargetDataLine|Temporary failure in name", re.I)   # what a closed session cannot have
    unpack = friends.unpack

    def both(file, now):
        other = os.environ.get("WK_SERVER")
        if other: unpack(Path(other), False); theirs = friends.PACK[:]; ours = friends.OUT / "pack/server.jar"; i = next(i for i, j in enumerate(theirs) if j.parent == friends.OUT / "pack"); ours.write_bytes(theirs[i].read_bytes()); theirs[i] = ours; friends.PACK.clear(); friends.FRONT.clear(); friends.FIELDS.clear()
        unpack(file, now)
        if now: whole(next(j for j in friends.PACK if j.name == "worldkeepers-now.jar"), friends.OUT / "pack/main.jar")
        friends.OWN = friends.PACK[:]   # for a server that changes over
        if other: friends.PACK[:] = theirs
        friends.FRONT[1:] = [f for f in friends.FRONT[1:] if "macos-input-fixes" not in f.name]
    friends.unpack = both
    friends.main(sys.argv[2:])


def here(host, pack, scenes):
    sys.dont_write_bytecode = True; sys.path.insert(0, str(ROOT / "tools"))
    # Compiling comes before `check` is loaded here: each of the two lowers the priority, and twice is more than macOS allows.
    built, owner = os.environ.get("WK_BUILT"), ROOT / ".owner"
    if not built: subprocess.run([sys.executable, str((Path(owner.read_text().splitlines()[0]) if owner.exists() else ROOT) / "dev/turn.py"), sys.executable, str(HERE), "compile"], check=True)
    import friends
    check = friends.check
    # WK_BUILT=NAME: what an earlier run of this copy compiled, when the turns are taken.
    if built and built != friends.OUT.name: subprocess.run(["rsync", "-a", "--delete", f"{ROOT / 'build' / built / 'dev'}/", f"{friends.OUT / 'dev'}/"], check=True)
    box = lambda cmd, **k: subprocess.run(["ssh", "-o", "BatchMode=yes", "-o", "ServerAliveInterval=20", host, cmd], text=True, **k)
    top = box("echo $HOME", capture_output=True).stdout.strip() + "/wkproof"
    far = lambda p: str(p).replace("/Users/", f"{top}/Users/")
    find = lambda g: [f for f in GRADLE.glob(g) if "sources" not in f.name]
    cps = {n: check.cp(n) for n in ("runtime", "clientRuntime")}
    companions = check.MAIN / "build/companions"
    files = {Path(f) for c in cps.values() for f in c} | {Path(pack), companions, GRADLE / "fabric-loom/assets", GRADLE / "fabric-loom/1.21.1/minecraft-client.jar", GRADLE / "fabric-loom/1.21.1/minecraft-extracted_server.jar"}
    files |= {Path(os.environ["WK_SERVER"])} if os.environ.get("WK_SERVER") else set()
    for g in ("fabric-loom/1.21.1/loom.mappings*/mappings.tiny", "modules-2/files-2.1/net.fabricmc/intermediary/1.21.1/*/*.jar", "modules-2/files-2.1/net.fabricmc.fabric-api/fabric-gametest-api-v1/*/*/*.jar", "modules-2/files-2.1/net.fabricmc/tiny-remapper/*/*/*.jar", "modules-2/files-2.1/net.fabricmc/mapping-io/*/*/*.jar"): files |= set(find(g))
    files |= {friends.MAIN, friends.TESTS, friends.MINE, ROOT / "tools/friends.py", ROOT / "tools/friends"}
    out = ROOT / "build/box"; out.mkdir(parents=True, exist_ok=True); lst = out / f"files_{friends.OUT.name}.txt"; lst.write_text("\n".join(sorted(str(f).lstrip("/") for f in files if f.exists())) + "\n")
    subprocess.run(["rsync", "-aLr", "--bwlimit=20000", "--exclude=__pycache__", f"--files-from={lst}", "/", f"{host}:{top}/"], check=True)

    # The same names of files over there, with Java and the graphics libraries of Linux.
    mine = out / "own"; at = lambda p: (mine / str(p).lstrip("/")); natives = []
    info = json.loads((GRADLE / "fabric-loom/1.21.1/mojang_minecraft_info.json").read_text())
    for a in (l["downloads"]["artifact"] for l in info["libraries"] if l["name"].endswith(":natives-linux") and "lwjgl" in l["name"]):
        f = mine / "natives" / a["path"].split("/")[-1]; f.parent.mkdir(parents=True, exist_ok=True)
        if not f.exists(): f.write_bytes(urllib.request.urlopen(a["url"], timeout=60).read())
        if hashlib.sha1(f.read_bytes()).hexdigest() != a["sha1"]: f.unlink(); sys.exit(f"{f.name} is not Mojang's file")
        natives.append(f"{top}/natives/{f.name}")
    put = lambda p, text: (at(p).parent.mkdir(parents=True, exist_ok=True), at(p).write_text(text))
    for n, c in cps.items(): put(check.SHARED / f"{n}.cp", "\n".join([far(f) for f in c if "natives-macos" not in f] + (natives if n == "clientRuntime" else [])) + "\n")
    put(check.SHARED / "limits.json", "{}"); put(ROOT / ".owner", far(check.MAIN) + "\n")
    put(ROOT / "check", re.sub(r"(?m)^JAVA = .*$", f'JAVA = Path("{top}").parent / "wkfar/jdk/bin"', (ROOT / "check").read_text()))
    (mine / "sealed.sh").write_text(SEALED); (mine / "sealed.sh").chmod(0o755)
    subprocess.run(["rsync", "-a", f"{mine}/", f"{host}:{top}/"], check=True)
    # Links would lead back to the Mac's folders.
    play = shlex.join(["python3", far(HERE), "there", "pack", far(Path(pack)), *scenes])
    r = box(f"WK_OUT={friends.OUT.name} WK_QA={os.environ.get('WK_QA', '')} MAC={shlex.quote(str(HOME).lstrip('/'))} WK_SERVER={shlex.quote(far(os.environ.get('WK_SERVER', '')))} {top}/sealed.sh {play}")
    subprocess.run(["rsync", "-a", "--include=*.log", "--include=walk_*.txt", "--include=*.png", "--include=tour.json", "--include=again.json", "--include=texts*", "--include=*/", "--exclude=*", "--prune-empty-dirs", f"{host}:{far(friends.OUT)}/", f"{out}/result/{friends.OUT.name}/"])
    sys.exit(r.returncode)


if __name__ == "__main__":
    if sys.argv[1:2] == ["there"]: there()
    elif sys.argv[1:2] == ["compile"]: sys.path.insert(0, str(ROOT / "tools")); import friends; friends.compile_all()
    elif len(sys.argv) < 3: sys.exit(__doc__)
    else: here(sys.argv[1], str(Path(sys.argv[2]).resolve()), sys.argv[3:])
