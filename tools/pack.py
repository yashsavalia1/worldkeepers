#!/usr/bin/env python3
"""tools/pack.py                      build the jar, then write pack/ (packwiz folder, server folder) and the .mrpack. No network.
tools/pack.py --jar <file>         the same with a jar that already exists
tools/pack.py install <folder>     add the pack to the official launcher in that Minecraft folder. Downloads Fabric's profile and the companion mods.
Third-party mods come from pack/companions.json and pack/companions/overrides, which this script only reads."""
import hashlib, json, os, re, shlex, shutil, subprocess, sys, time, urllib.request, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PACK = ROOT / "pack"
PROPS = dict(l.split("=", 1) for l in (ROOT / "gradle.properties").read_text().splitlines() if "=" in l) if (ROOT / "gradle.properties").exists() else {}
MC, LOADER, VERSION = (PROPS.get(k, d).strip() for k, d in (("minecraft_version", "1.21.1"), ("loader_version", "0.20.1"), ("mod_version", "0.1.0")))
NAME = "Worldkeepers"
SUMMARY = "An adventure for one player or a group of friends: gather, craft and fight your way through eleven worlds, beat each one's boss, and build the portal to the next."
JAR = f"worldkeepers-{VERSION}.jar"
MRPACK = PACK / f"{NAME}-{VERSION}.mrpack"
ICON = ROOT / "src/main/resources/assets/worldkeepers/icon.png"
# The mod yosbr copies this into place once. A root options.txt would reset the player's keys on every update.
OPTIONS_AT = "config/yosbr/options.txt"
# yosbr runs on the server as well, but only these are for mods that do.
SERVER_TOO = tuple(f"config/yosbr/config/{n}" for n in ("yigd.json", "travelersbackpack.json5", "AdvancedBackups.properties", "xaero/lib/common.cfg", "toms_storage.json", "reinfcore.json", "Veinminer/settings.json", "Veinminer/groups.json", "rightclickharvest.json5", "tide/tide_server.json"))
OPTIONS = """version:3955
renderDistance:16
simulationDistance:8
guiScale:0
maxFps:120
tutorialStep:none
onboardAccessibility:false
skipMultiplayerWarning:true
autoJump:false
soundCategory_music:0.7
"""
# The launcher's own flags with more memory. A profile with flags of its own loses all of them, and then a memory clean-up stops the picture for a quarter of a second.
JAVA = "-Xmx4G -XX:+UnlockExperimentalVMOptions -XX:+UseG1GC -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20 -XX:MaxGCPauseMillis=50 -XX:G1HeapRegionSize=32M"
START = f"""#!/bin/sh
# Needs Java 21 and fabric-server-launch.jar next to this file, see README.txt.
cd "$(dirname "$0")" && exec java -Xms2G -Xmx4G -jar fabric-server-launch.jar nogui
"""
# What AutoModpack on the server hands out: the server's own mods, and everything in GIVES beside them. No "editable": our settings are only the first ones, yosbr puts them where the player has none.
GIVES = "automodpack/host-modpack/main"
UPDATES = f"""require-automodpack = true
self-updater = false
[modpack]
name = "{NAME}"
exclude = ["**/.*", "**/.*/**", "**/*.{{tmp,disabled,bak}}"]
editable = []
[groups.main]
selection = "REQUIRED"
from-server = ["mods/*.jar"]
[network]
connection-mode = "HOLEPUNCH"
fallback-downloads = false
[secrets]
lifetime-hours = 8760
"""
PROPERTIES = """motd=Worldkeepers
difficulty=normal
gamemode=survival
view-distance=10
simulation-distance=8
spawn-protection=0
max-players=8
allow-flight=true
"""


CDN = "https://cdn.modrinth.com/data/"
# Mods that are not on Modrinth, by hand: only these places are linked to.
OTHERS = ("https://github.com/HERTRUCKKSKSKSK/TONIs-Mods/releases/download/", "https://maven.createmod.net/")
# "local" in the list: the file itself goes into the pack, it lies in pack/local. tools/release.py refuses one without "shared", that is one we may not pass on.
LOCAL = PACK / "local"


def sha(data, kind="sha256"): return hashlib.new(kind, data).hexdigest()


def q(s): return json.dumps(str(s), ensure_ascii=False)


def companions():
    f = PACK / "companions.json"
    mods = json.loads(f.read_text()) if f.exists() else []
    for m in mods:
        missing = [k for k in ("slug", "name", "file", "url", "sha512", "sha1", "size", "side", "required") if m.get(k) in (None, "") and not (k == "url" and m.get("local"))]
        if missing: sys.exit(f"pack/companions.json: {m.get('slug', m)} has no {', '.join(missing)}")
        if m["side"] not in ("client", "server", "both"): sys.exit(f"pack/companions.json: {m['slug']} has side {m['side']}")
        if m.get("local"):
            if not (LOCAL / m["file"]).exists(): sys.exit(f"pack/local/{m['file']} is missing, docs/research/06-companion-mods.md says how to build it")
            if sha((LOCAL / m["file"]).read_bytes(), "sha512") != m["sha512"]: sys.exit(f"pack/local/{m['file']} is another file than the list says")
        elif not m["url"].startswith((CDN, *OTHERS)) or "/" in m["file"] or not m["file"].endswith((".jar", ".zip")): sys.exit(f"pack/companions.json: {m['slug']} has a bad url or file name")
    return mods


def folder_of(name): return "shaderpacks" if name.endswith(".zip") else "mods"


def overrides():
    """Path in the game folder to bytes: the companions' settings and our options."""
    base = PACK / "companions/overrides"
    files = {str(p.relative_to(base)): p.read_bytes() for p in sorted(base.rglob("*")) if p.is_file() and p.name != ".DS_Store"} if base.exists() else {}
    if "options.txt" in files: sys.exit(f"pack/companions/overrides: options.txt belongs at {OPTIONS_AT}")
    theirs = files.get(OPTIONS_AT, b"").decode()
    keys = {l.split(":", 1)[0] for l in theirs.splitlines()}
    files[OPTIONS_AT] = ("".join(l + "\n" for l in OPTIONS.splitlines() if l.split(":", 1)[0] not in keys) + theirs).encode()
    return files


def build():
    # The jar takes src/main/generated as it is. After an edit in content/ or tools/ that is the state of before.
    sys.path.insert(0, str(ROOT / "tools")); import gen
    old = gen.stale()
    if old: sys.exit(f"{', '.join(old)}: generated before the last change, run ./check first")
    subprocess.run([ROOT / "gradlew", "--offline", "--no-daemon", "--console=plain", "build"], cwd=ROOT, check=True, env={**os.environ, "JAVA_HOME": subprocess.check_output(["/usr/libexec/java_home", "-v", "21"], text=True).strip()} if sys.platform == "darwin" else None)
    return ROOT / "build/libs" / JAR


def check_jar(jar):
    with zipfile.ZipFile(jar) as z:
        names = set(z.namelist())
        meta = json.loads(z.read("fabric.mod.json"))
        missing = [n for n in ("dev/worldkeepers/Worldkeepers.class", "dev/worldkeepers/client/WorldkeepersClient.class", "wk/index.json") if n not in names]
        missing += [f"wk/{ns}.json" for ns in json.loads(z.read("wk/index.json")) if f"wk/{ns}.json" not in names] if "wk/index.json" in names else []
    if missing or meta["version"] != VERSION: sys.exit(f"{jar.name} is not complete: {missing or meta['version']}")


def write(rel, data):
    p = PACK / rel
    if p.resolve().is_relative_to((PACK / "companions").resolve()) or p.name == "companions.json" and p.parent == PACK: sys.exit(f"refusing to write {rel}")
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_bytes(data if isinstance(data, bytes) else data.encode())


def clean():
    """Only what the last run wrote."""
    shutil.rmtree(PACK / "server/automodpack", ignore_errors=True)
    index = PACK / "index.toml"
    if index.exists():
        for rel in re.findall(r'^file = "(.+)"$', index.read_text(), re.M):
            p = (PACK / rel).resolve()
            if p.is_relative_to(PACK.resolve()) and p.is_file(): p.unlink()
    for p in PACK.glob(f"{NAME}-*.mrpack"): p.unlink()
    for d in ("mods", "server/mods", f"server/{GIVES}/mods"):
        for p in [*(PACK / d).glob("worldkeepers-*.jar"), *(PACK / d / f.name for f in LOCAL.glob("*.jar"))]: p.unlink(missing_ok=True)


def packwiz(jar, mods, files):
    out = {f"mods/{JAR}": jar, **files, **{f"mods/{m['file']}": (LOCAL / m["file"]).read_bytes() for m in mods if m.get("local")}}
    for m in mods:
        if m.get("local"): continue
        out[f"{folder_of(m['file'])}/{m['slug']}.pw.toml"] = "\n".join([f"name = {q(m['name'])}", f"filename = {q(m['file'])}", f"side = {q(m['side'])}", "", "[download]", f"url = {q(m['url'])}", 'hash-format = "sha512"', f"hash = {q(m['sha512'])}", ""] + ([] if m["required"] else ["[option]", "optional = true", "default = false", f"description = {q(m.get('why', ''))}", ""])).encode()
    for rel, data in out.items(): write(rel, data)
    index = 'hash-format = "sha256"\n' + "".join(f"\n[[files]]\nfile = {q(rel)}\nhash = {q(sha(data))}\n" + ("metafile = true\n" if rel.endswith(".pw.toml") else "") for rel, data in sorted(out.items()))
    write("index.toml", index)
    write("pack.toml", f'name = {q(NAME)}\nauthor = "Worldkeepers"\nversion = {q(VERSION)}\npack-format = "packwiz:1.1.0"\n\n[index]\nfile = "index.toml"\nhash-format = "sha256"\nhash = {q(sha(index.encode()))}\n\n[versions]\nfabric = {q(LOADER)}\nminecraft = {q(MC)}\n')
    write(".packwizignore", "companions.json\ncompanions/\nserver/\n*.mrpack\n")


def mrpack(jar, mods, files):
    # "required" for the switched-off ones too: launchers rename declined optional files to .disabled themselves, which would add it twice.
    env = lambda m: {"client": "unsupported" if m["side"] == "server" else "required", "server": "unsupported" if m["side"] == "client" or not m["required"] else "required"}
    index = {"formatVersion": 1, "game": "minecraft", "versionId": VERSION, "name": NAME, "summary": SUMMARY,
             "files": [{"path": f"{folder_of(m['file'])}/{m['file']}" + ("" if m["required"] else ".disabled"), "hashes": {"sha1": m["sha1"], "sha512": m["sha512"]}, "env": env(m), "downloads": [m["url"]], "fileSize": m["size"]} for m in mods if not m.get("local")],
             "dependencies": {"minecraft": MC, "fabric-loader": LOADER}}
    with zipfile.ZipFile(MRPACK, "w", zipfile.ZIP_DEFLATED) as z:
        put = lambda name, data: z.writestr(zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0)), data, zipfile.ZIP_DEFLATED)
        put("modrinth.index.json", json.dumps(index, indent=2))
        # The Modrinth App takes the picture of the instance from here.
        put("client-overrides/icon.png", ICON.read_bytes())
        put(f"overrides/mods/{JAR}", jar)
        for m in mods:
            if m.get("local"): put(f"overrides/mods/{m['file']}", (LOCAL / m["file"]).read_bytes())
        for rel, data in files.items(): put(("client-overrides/" if rel.startswith("config/yosbr/") and rel not in SERVER_TOO else "overrides/") + rel, data)


def server(jar, mods, files):
    need = [m for m in mods if m["side"] != "server" and m["required"]]
    at = lambda m: f"{folder_of(m['file'])}/{m['file']}" if m["side"] != "client" else f"{GIVES}/{folder_of(m['file'])}/{m['file']}"
    write(f"server/mods/{JAR}", jar)
    for m in need:
        if m.get("local"): write(f"server/{at(m)}", (LOCAL / m["file"]).read_bytes())
    for rel, data in files.items():
        write(f"server/{GIVES}/{rel}", data)
        if not rel.startswith("config/yosbr/") or rel in SERVER_TOO: write(f"server/{rel}", data)
    write("server/automodpack/server.toml", UPDATES)
    write("server/server.properties", PROPERTIES)
    write("server/start.sh", START)
    write("server/server-icon.png", (ROOT / "tools/server-icon.png").read_bytes())
    have = [f"mods/{JAR}", *(at(m) for m in need), *(f"{GIVES}/{rel}" for rel in files)]
    write("server/files.txt", "".join(f"{n}\n" for n in sorted(have)))
    write("server/get-mods.sh", f"""#!/bin/sh
# Downloads the companion mods, for the server and for the players it hands them to, checks them, and takes away what an older version left. Run it again after every update.
set -e
command -v shasum >/dev/null || shasum() {{ shift 2; sha512sum "$@"; }}
cd "$(dirname "$0")"
get() {{ echo "$1  $2" | shasum -a 512 -c - >/dev/null 2>&1 && return; mkdir -p "$(dirname "$2")"; curl -fsSL --retry 3 -o "$2" "$3"; echo "$1  $2" | shasum -a 512 -c -; }}
""" + "".join(f"get {m['sha512']} {shlex.quote(at(m))} {shlex.quote(m['url'])}\n" for m in need if not m.get("local")) + f"""# Only files a version of ours has put there. The first server with this script has no list yet.
{{ [ ! -f .files-before ] || cat .files-before; ls mods/worldkeepers-*.jar; find {GIVES} -type f; }} | sort -u | while IFS= read -r f; do grep -qxF "$f" files.txt || {{ rm -f "$f"; echo "gone: $f"; }}; done
cp files.txt .files-before
""")
    write("server/README.txt", f"""{NAME} {VERSION}, server

1. Install Java 21.
2. Get the Fabric server launcher for Minecraft {MC}, loader {LOADER}: https://fabricmc.net/use/server/
   Save it here as fabric-server-launch.jar.
3. Run ./get-mods.sh once. It fetches the companion mods, for the server and for your players.
4. Run ./start.sh. The first start stops and asks you to accept Minecraft's EULA in eula.txt.
5. Run ./start.sh again. Players install the same pack once: {MRPACK.name}.

New version: stop the server, copy the new files over these, run ./get-mods.sh, start.
The players' games update themselves the next time they start (AutoModpack).
For that, type "automodpack invite <address of your server>" into the console once and send the
address it prints to your players. They join with it and tick "Trust this modpack from now on".
""")
    for f in ("start.sh", "get-mods.sh"): (PACK / "server" / f).chmod(0o755)


def make(jar_path):
    check_jar(jar_path)
    jar, mods, files = jar_path.read_bytes(), companions(), overrides()
    if not any(m["slug"] == "fabric-api" for m in mods): print("NOTE: pack/companions.json has no fabric-api, the pack will not start without it")
    if not any(m["slug"] == "yosbr" for m in mods): print("NOTE: pack/companions.json has no yosbr, the default options will not be applied")
    clean()
    packwiz(jar, mods, files); mrpack(jar, mods, files); server(jar, mods, files)
    print(f"pack/ and {MRPACK.name}: {len(mods)} companion mods, {len(files)} settings files, our jar {len(jar) / 1e6:.1f} MB")


def fetch(m): return (LOCAL / m["file"]).read_bytes() if m.get("local") else get(m["url"], m["sha512"])


def get(url, sha512=None):
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "modpack-research/1.0"}), timeout=60) as r: data = r.read()
    if sha512 and sha(data, "sha512") != sha512: sys.exit(f"wrong checksum: {url}")
    return data


def switched_off(m, folder, before):
    """A mod the player switched on or off in this folder stays that way, also when its file name changes."""
    for name in (m["file"], before.get(m["slug"])):
        if name and (folder / name).exists(): return False
        if name and (folder / f"{name}.disabled").exists(): return True
    return not m["required"]


def install(folder):
    mc = Path(folder).expanduser().resolve()
    if not (mc / "launcher_profiles.json").exists(): sys.exit(f"{mc} has no launcher_profiles.json. Start the official launcher once, then close it.")
    if launcher_open(): sys.exit("Close the Minecraft launcher first, it overwrites its profiles when it quits.")
    put_files(mc); put_profile(mc)
    print(f"Done. Open the launcher and pick {NAME} {VERSION}. Worlds are saved in {mc / 'worldkeepers/saves'}.")


def launcher_open():
    return sys.platform == "darwin" and subprocess.run(["pgrep", "-ix", "launcher|minecraft launcher"], capture_output=True).returncode == 0


def put_files(mc):
    jar = PACK / "mods" / JAR
    if not jar.exists(): sys.exit("Run tools/pack.py first.")
    game = mc / "worldkeepers"; (game / "mods").mkdir(parents=True, exist_ok=True)
    if list((game / "automodpack/client/active/mods").glob("worldkeepers-*.jar")): return print("this game fetches its files from the server (AutoModpack), they stay as they are")
    folder = game / "mods"; record = game / ".worldkeepers-mods.json"
    before = json.loads(record.read_text()) if record.exists() else {}
    shaders = {}; new = {JAR: jar.read_bytes()}; now_has = {"worldkeepers": JAR}
    for m in companions():
        if m["side"] == "server": continue
        if m["file"].endswith(".zip"):
            shaders[m["file"]] = (game / "shaderpacks" / m["file"], m); continue
        have = next((p for p in (folder / m["file"], folder / f"{m['file']}.disabled") if p.exists() and sha(p.read_bytes(), "sha512") == m["sha512"]), None)
        new[m["file"] + (".disabled" if switched_off(m, folder, before) else "")] = have.read_bytes() if have else fetch(m)
        now_has[m["slug"]] = m["file"]
    ident = f"fabric-loader-{LOADER}-{MC}"
    version = mc / "versions" / ident / f"{ident}.json"
    fabric = version.read_bytes() if version.exists() else get(f"https://meta.fabricmc.net/v2/versions/loader/{MC}/{LOADER}/profile/json")
    shaders = {p: get(m["url"], m["sha512"]) for p, m in shaders.values() if not p.exists() or sha(p.read_bytes(), "sha512") != m["sha512"]}
    # Everything is downloaded and checked before the first file changes.
    for p, data in shaders.items(): p.parent.mkdir(parents=True, exist_ok=True); p.write_bytes(data)
    for old in {*before.values(), *now_has.values()}:
        for name in (old, f"{old}.disabled"):
            if "/" not in name and name not in new: (folder / name).unlink(missing_ok=True)
    for name, data in new.items(): (folder / name).write_bytes(data)
    record.write_text(json.dumps(now_has, indent=1))
    for rel, data in overrides().items():
        p = game / rel
        if not p.exists():
            p.parent.mkdir(parents=True, exist_ok=True); p.write_bytes(data)
    version.parent.mkdir(parents=True, exist_ok=True); version.write_bytes(fabric)


def put_profile(mc):
    profiles = mc / "launcher_profiles.json"
    backup = profiles.with_name("launcher_profiles.before-worldkeepers.json")
    if not backup.exists(): shutil.copy2(profiles, backup)
    data = json.loads(profiles.read_text()); now = time.strftime("%Y-%m-%dT%H:%M:%S.000Z", time.gmtime())
    old = data.setdefault("profiles", {}).get("worldkeepers", {})
    data["profiles"]["worldkeepers"] = {"created": now, "icon": "Bookshelf", "javaArgs": JAVA, **old, "name": f"{NAME} {VERSION}", "type": "custom", "gameDir": str(mc / "worldkeepers"), "lastVersionId": f"fabric-loader-{LOADER}-{MC}", "lastUsed": now}
    tmp = profiles.with_suffix(".tmp"); tmp.write_text(json.dumps(data, indent=2)); tmp.replace(profiles)


if __name__ == "__main__":
    a = sys.argv[1:]
    if a[:1] == ["install"] and len(a) == 2: install(a[1])
    elif a[:1] == ["--jar"] and len(a) == 2: make(Path(a[1]).resolve())
    elif not a: make(build())
    else: sys.exit(__doc__)
