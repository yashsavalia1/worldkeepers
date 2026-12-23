#!/usr/bin/env python3
"""tools/friends/box.py HOST PACK.mrpack [scene ...]    friends.py pack, with server and real game on a Linux computer. WK_SERVER=OTHER.mrpack: the server plays that pack instead

For when this Mac has no memory to spare. Everything there lives in ~/wkproof, in the same folders as here, and runs in a closed session: a virtual desktop,
its own network with nothing in it, no sound devices, no microphone, none of the sockets of the real desktop. When the session ends, everything in it ends."""
import hashlib, json, os, re, shlex, subprocess, sys, urllib.request
from pathlib import Path

HERE = Path(__file__).resolve(); ROOT = HERE.parents[2]; HOME = Path.home(); GRADLE = HOME / ".gradle/caches"

SEALED = r'''#!/bin/bash
# sealed.sh COMMAND...   Two at a time, a third waits, and only while there is memory.
R=$HOME/wkproof; mkdir -p $R; L=; T=0
until exec 9> $R/lock$L; flock -n 9; do [ -z "$L" ] && L=2 || { L=; T=$((T+1)); [ $T -eq 1 ] && echo "both places are taken, waiting"; [ $T -gt 540 ] && exit 9; sleep 5; }; done
mkdir -p $R/run$L $R/home$L; chmod 700 $R/run$L
# One start at a time. Then every free place of the test servers is taken until the game has its memory, or they start into the gap.
exec 8> $R/start; flock -w 1800 8 || { echo "another start holds its turn for 30 minutes"; exit 9; }
END=$((SECONDS + 3600))
W=0; until [ "$(awk '/MemAvailable/{print int($2/1048576)}' /proc/meminfo)" -ge 13 ]; do W=$((W+1)); [ $W -gt 270 ] && { echo "not enough memory for 45 minutes"; exit 9; }; sleep 10; done
printf '#!/bin/bash\nexport DISPLAY=:0 HOME=%q\ncd %q\nexec %s\n' "$R/$MAC" "$R" "$*" > $R/session$L.sh; chmod +x $R/session$L.sh
( exec 9>&-; for s in $HOME/wkfar*/slots $HOME/wkhot*/slots; do for i in {1..12}; do exec {f}> $s/$i && { flock -n $f || exec {f}>&-; }; done; done; exec sleep 150 ) 2> /dev/null &
H=$!; exec 8>&-
nice -n 10 unshare --user --map-current-user --keep-caps --mount --net --pid --fork --kill-child --mount-proc bash -c "
for d in /dev/snd /run/user /run/dbus /tmp/.X11-unix; do mount -t tmpfs none \$d; done; chmod 1777 /tmp/.X11-unix; ip link set lo up; echo 1000 > /proc/self/oom_score_adj
exec env -i PATH=/usr/bin HOME=$R/home$L USER=$USER LANG=C.UTF-8 ALSOFT_DRIVERS=null WK_SERVER=$WK_SERVER XDG_RUNTIME_DIR=$R/run$L dbus-run-session -- kwin_wayland --virtual --xwayland --no-lockscreen --no-global-shortcuts --width 1280 --height 720 --socket wayland-wktest --exit-with-session $R/session$L.sh" 9>&- &
P=$!; trap 'kill -9 $P 2> /dev/null; exit 9' TERM INT HUP
while kill -0 $P 2>/dev/null; do sleep 2; [ $SECONDS -lt $END ] || { echo "STOPPED: longer than an hour"; kill -9 $P; }; [ "$(awk '/MemAvailable/{print int($2/1048576)}' /proc/meminfo)" -ge 6 ] || { echo "STOPPED: less than 6 GB available"; kill -9 $P; }; done; kill $H 2> /dev/null; wait $P
'''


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
        friends.OWN = friends.PACK[:]   # for a server that changes over
        if other: friends.PACK[:] = theirs
        friends.FRONT[1:] = [f for f in friends.FRONT[1:] if "macos-input-fixes" not in f.name]
    friends.unpack = both
    friends.main(sys.argv[2:])


def here(host, pack, scenes):
    sys.dont_write_bytecode = True; sys.path.insert(0, str(ROOT / "tools")); import friends
    check = friends.check
    # The owner uses this Mac, so compiling waits for its turn like every other build.
    subprocess.run([sys.executable, str(check.MAIN / "dev/turn.py"), sys.executable, str(HERE), "compile"], check=True)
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
    out = ROOT / "build/box"; out.mkdir(parents=True, exist_ok=True); (out / "files.txt").write_text("\n".join(sorted(str(f).lstrip("/") for f in files if f.exists())) + "\n")
    subprocess.run(["rsync", "-aLr", "--bwlimit=20000", "--exclude=__pycache__", f"--files-from={out / 'files.txt'}", "/", f"{host}:{top}/"], check=True)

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
    r = box(f"MAC={shlex.quote(str(HOME).lstrip('/'))} WK_SERVER={shlex.quote(far(os.environ.get('WK_SERVER', '')))} {top}/sealed.sh {play}")
    subprocess.run(["rsync", "-a", "--include=*.log", "--include=*.png", "--include=tour.json", "--include=again.json", "--include=texts*", "--include=*/", "--exclude=*", "--prune-empty-dirs", f"{host}:{far(friends.OUT)}/", f"{out}/result/"])
    sys.exit(r.returncode)


if __name__ == "__main__":
    if sys.argv[1:2] == ["there"]: there()
    elif sys.argv[1:2] == ["compile"]: sys.path.insert(0, str(ROOT / "tools")); import friends; friends.compile_all()
    elif len(sys.argv) < 3: sys.exit(__doc__)
    else: here(sys.argv[1], str(Path(sys.argv[2]).resolve()), sys.argv[3:])
