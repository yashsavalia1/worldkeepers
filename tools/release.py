#!/usr/bin/env python3
"""tools/release.py [project]    copy what goes to GitHub into build/release, the downloads into build/release-files, and check both. No network, changes nothing else.
tools/release.py numbers      count the content and write the numbers into README.md, CHANGELOG.md and docs/release.md
WK_PRIVATE=word,word          more words that must not appear anywhere. Account, git and gh names are looked up."""
import getpass, hashlib, json, os, re, shutil, subprocess, sys, tempfile, zipfile, zlib
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent)); from pack import CDN, GIVES, OTHERS, SERVER_TOO, overrides

ROOT = Path(__file__).resolve().parent.parent
OUT, FILES = ROOT / "build/release", ROOT / "build/release-files"
BINARY = {".png", ".jpg", ".ogg", ".wkb", ".jar", ".class"}
SECRET = re.compile(rb"gh[pousr]_[A-Za-z0-9]{30}|github_pat_\w{30}|sk-[A-Za-z0-9_-]{24}|AKIA[A-Z0-9]{16}|AIza[\w-]{35}|xox[abprs]-[\w-]{10}|-----BEGIN [A-Z ]*PRIVATE KEY|eyJ[\w-]{20,}\.eyJ|(?i:api_?key|secret|password|token)[\"']?\s*[:=]\s*[\"'][\w+/=-]{16,}[\"']")
LOCAL = re.compile(rb"/[U]sers/[A-Za-z0-9]|/[h]ome/[a-z]\w*/|[A-Z]:\\{1,2}[U]sers\\|/[p]rivate/(?:tmp|var)/")
MAIL = re.compile(rb"(?<=[\w.+-])@[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}")
LINK = re.compile(re.escape(CDN) + r"\w{8}/versions/\w{8}/[\w.%+-]+|(?:" + "|".join(map(re.escape, OTHERS)) + r")[\w.-]+/[\w.%+-]+")
found = []


def say(where, what): found.append(f"{where}  {what}")


def run(*cmd): return subprocess.run(cmd, capture_output=True, text=True).stdout


def private_words():
    words = {getpass.getuser(), Path.home().name, *os.environ.get("WK_PRIVATE", "").split(",")}
    words |= set(run("git", "config", "--global", "user.name").split()) | {run("git", "config", "--global", "user.email").split("@")[0].strip()}
    if shutil.which("gh"): words |= {p for a in re.findall(r"account (\S+)", run("gh", "auth", "status")) for p in (a, *a.split("-"))}
    return sorted({w.strip().lower() for w in words if len(w.strip()) >= 4})


# The slow patterns only look at files that contain one of these.
HINTS = {LOCAL: (b"/users/", b"\\users\\", b"/home/", b"/private/"), MAIL: (b"@",), SECRET: (b"gh", b"sk-", b"akia", b"aiza", b"xox", b"private key", b"eyj", b"api", b"secret", b"password", b"token")}


def scan(where, data, words, binary):
    low = data.lower()
    tests = [(rx, what) for rx, what in ((LOCAL, "local path"), *(() if binary else ((MAIL, "mail address"), (SECRET, "looks like a key")))) if any(h in low for h in HINTS[rx])]
    # Four letters turn up by chance in compressed data.
    use = [w for w in words if (not binary or len(w) >= 6) and w.encode() in low]
    if use: tests.append((re.compile("|".join(map(re.escape, use)).encode(), re.I), "private name"))
    for rx, what in tests:
        for m in list(rx.finditer(data))[:20]:
            near = "a binary file" if binary else m[0][:6].decode(errors="replace") + "..." if rx is SECRET else data[max(0, data.rfind(b"\n", 0, m.start()) + 1, m.start() - 50):m.end() + 40].split(b"\n")[0].decode(errors="replace").strip()
            say(f"{where}:{data.count(10, 0, m.start()) + 1}", f"{what}: {near}")


# --- numbers ----------------------------------------------------------------------------------------------------------

def numbers(root):
    wk = root / "src/main/generated/wk"
    worlds = [json.loads((wk / f"{n}.json").read_text()) for n in json.loads((wk / "index.json").read_text())]
    every = lambda key: [x for w in worlds for x in w.get(key, [])]
    mobs, families, gear = every("mobs"), every("families"), every("gear")
    relics = sum("relic" in f for f in families)
    music = [k for k in json.loads((root / "src/main/resources/assets/worldkeepers/sounds.json").read_text()) if k.startswith("music.")]
    skills = json.loads((root / "src/main/resources/wk_skills.json").read_text())["classes"]
    return dict(quests=len(every("quests")), people=len({p["name"] for p in every("npcs") if p.get("talk")}), creatures=len(mobs), places=len(every("sites")), builds=len(every("builds")),
                bosses=sum(m["kind"] == "boss" for m in mobs), minibosses=sum(m["kind"] == "miniboss" for m in mobs), relics=relics, weapons=sum(len(f["weapons"]) for f in families) - relics,
                families=len(families) - relics, armours=len(every("armours")), accessories=len(every("accessories")), blocks=len(every("blocks")), recipes=len(every("recipes")), tools=sum(len(g.get("tools", [])) for g in gear), music=len(music), classes=len(skills), sounds=len(list((root / "src/main/resources/assets/worldkeepers/sounds").rglob("*.ogg"))),
                companions=len(json.loads(p.read_text())) if (p := root / "pack/companions.json").exists() else None)


MARK = re.compile(r"<!--n:(\w+)-->(.*?)<!--/-->")


def write_numbers():
    n = numbers(ROOT)
    for f in ("README.md", "CHANGELOG.md", "docs/release.md"):
        p = ROOT / f; old = p.read_text()
        new = MARK.sub(lambda m: f"<!--n:{m[1]}-->{m[2] if n[m[1]] is None else n[m[1]]}<!--/-->", old)
        if new != old: p.write_text(new); print("updated", f)
    print(n)


# --- the tree ---------------------------------------------------------------------------------------------------------

def tree(src, words):
    """Copies every file .gitignore lets through, reading each only once. Returns (crc, size) by path."""
    if (OUT / ".git").exists(): sys.exit(f"{OUT} has a .git: it was used for a push. Move it away first.")
    if not (src / ".gitignore").exists(): sys.exit(f"{src} has no .gitignore, everything would be copied")
    shutil.rmtree(OUT, ignore_errors=True); OUT.mkdir(parents=True)
    with tempfile.TemporaryDirectory() as t:
        subprocess.run(["git", "init", "-q", t], check=True)
        names = subprocess.run(["git", f"--git-dir={t}/.git", f"--work-tree={src}", "ls-files", "-o", "-z", "--exclude-per-directory=.gitignore"], cwd=src, check=True, capture_output=True, text=True).stdout.split("\0")[:-1]
    for n in ("README.md", "CHANGELOG.md", "CREDITS.md", "LICENSE", ".gitignore", "gradlew", "gradle/wrapper/gradle-wrapper.jar", "pack/companions.json"):
        if n not in names: say(n, "is missing in the tree")
    def copy(n):
        p, to = src / n, OUT / n
        if p.is_symlink(): return None
        data = p.read_bytes(); to.parent.mkdir(parents=True, exist_ok=True); to.write_bytes(data); shutil.copymode(p, to)
        return data

    marks = {}
    with ThreadPoolExecutor(16) as pool: files = list(zip(names, pool.map(copy, names)))
    for n, data in files:
        p = src / n
        if data is None: say(n, "is a link to somewhere else"); continue
        marks[n] = zlib.crc32(data), len(data)
        if len(data) > 50e6: say(n, f"has {len(data) / 1e6:.0f} MB, the limit is 50")
        if p.name == "eula.txt" or p.suffix != ".md" and re.search(rb"eula\s*=\s*tr[u]e", data): say(n, "accepts the EULA for somebody else")
        if p.suffix in (".jar", ".class") and n != "gradle/wrapper/gradle-wrapper.jar": say(n, "is a built or foreign file")
        scan(n, data, words, p.suffix in BINARY)
    return marks


def anchors(text): return {re.sub(r"[^\w\- ]", "", h.strip().lower()).replace(" ", "-") for h in re.findall(r"^#+ (.+)$", text, re.M)}


def links(name):
    f = OUT / name; text = f.read_text(); plain = re.sub(r"```.*?```|`[^`\n]*`", lambda m: re.sub(r"[^\n]", " ", m[0]), text, flags=re.S)
    for m in re.finditer(r"\]\(<?([^)\s>]+)>?[^)]*\)|(?:src|href)=\"([^\"]+)\"", plain):
        link = m[1] or m[2]; where = f"{name}:{plain.count(chr(10), 0, m.start()) + 1}"
        if re.match(r"https://", link) or name == "README.md" and re.match(r"\.\./\.\./(releases|issues)\b", link): continue  # GitHub turns these into the page of the repository
        if re.match(r"[a-z]+:|/", link): say(where, f"link is neither https nor relative: {link}"); continue
        path, _, anchor = link.partition("#"); to = (f.parent / path).resolve() if path else f
        if not to.is_relative_to(OUT) or not to.exists(): say(where, f"link leads nowhere: {link}")
        elif anchor and to.suffix == ".md" and anchor not in anchors(to.read_text()): say(where, f"no such heading: {link}")


def papers(src, version, mods):
    for p in sorted(OUT.rglob("*.md")): links(str(p.relative_to(OUT)))
    pictures = sorted((OUT / "docs/pictures").glob("*")); readme, credits = (OUT / "README.md").read_text(), (OUT / "CREDITS.md").read_text()
    if len(pictures) > 14: say("docs/pictures", f"{len(pictures)} pictures, the limit is 14")
    for p in pictures:
        if p.stat().st_size >= 400_000: say(f"docs/pictures/{p.name}", f"has {p.stat().st_size // 1000} KB, the limit is 400")
        if p.name not in readme: say(f"docs/pictures/{p.name}", "is not used in README.md")
    count = numbers(OUT)
    for f, text in (("README.md", readme), ("CHANGELOG.md", (OUT / "CHANGELOG.md").read_text())):
        for m in MARK.finditer(text):
            if str(count.get(m[1])) != m[2]: say(f"{f}:{text.count(chr(10), 0, m.start()) + 1}", f"{m[1]} is {count.get(m[1])}, not {m[2]}: run tools/release.py numbers")
    newest = re.search(r"^## (\S+)", (OUT / "CHANGELOG.md").read_text(), re.M)
    if not newest or newest[1] != version: say("CHANGELOG.md:1", f"newest version is {newest and newest[1]}, gradle.properties says {version}")
    for m in mods:
        line = next((l for l in credits.splitlines() if f"({m['page']})" in l), "")
        if not line: say("CREDITS.md", f"{m['name']} is missing")
        elif m["licence"].removeprefix("LicenseRef-") not in line: say("CREDITS.md", f"{m['name']} has the licence {m['licence']}")
    # Its author asks for a visible link when a pack is not on CurseForge or Modrinth.
    if any(m["slug"] == "xaeros-minimap" for m in mods) and "https://modrinth.com/mod/xaeros-minimap" not in readme: say("README.md", "needs a link to Xaero's Minimap")


# --- the downloads ----------------------------------------------------------------------------------------------------

def foreign(src):
    """(crc, size) of everything in Minecraft and in the companion mods, and the folder of Mojang's sounds."""
    marks, cp = {}, src / "dev/clientRuntime.cp"
    games = [Path(p) for p in re.split(r"[:\n]", cp.read_text()) if "minecraft" in Path(p).name] if cp.exists() else []
    for jar in [*games, *(src / "build/companions").glob("*.jar"), *(src / "dev/lib").glob("*.jar")]:
        with zipfile.ZipFile(jar) as z:
            for i in z.infolist():
                if i.file_size >= 100: marks.setdefault((i.CRC, i.file_size), f"{jar.name}: {i.filename}")
    if not games: say("dev/clientRuntime.cp", "Minecraft's files were not found, nothing was compared with them")
    return marks, Path.home() / ".gradle/caches/fabric-loom/assets/objects"


def jar_check(jar, name, marks, theirs, sounds, words):
    inside = {}
    with zipfile.ZipFile(jar) as z:
        for i in z.infolist():
            n = i.filename; inside[n] = i.CRC, i.file_size
            if n.endswith("/"): continue
            if n.endswith(".class") and not n.startswith("dev/worldkeepers/") or not re.match(r"dev/worldkeepers/|assets/|data/|wk/|wk_\w+\.json$|worldkeepers\.[\w.]+\.json$|fabric\.mod\.json$|META-INF/MANIFEST\.MF$|LICENSE", n) or n.endswith((".jar", ".zip")): say(f"{name}!{n}", "does not belong in our jar")
            if (i.CRC, i.file_size) in theirs and "/loot_table/blocks/" not in n: say(f"{name}!{n}", f"is the same file as {theirs[i.CRC, i.file_size]}")
            data = z.read(i)
            if n.endswith(".ogg") and (h := hashlib.sha1(data).hexdigest()) and (sounds / h[:2] / h).exists(): say(f"{name}!{n}", "is a sound of Minecraft")
            scan(f"{name}!{n}", data, words, Path(n).suffix in BINARY)
    old = [n for n, mark in marks.items() if (m := re.match(r"src/(?:main/resources|main/generated|client/resources)/(.+)", n)) and m[1] != "fabric.mod.json" and inside.get(m[1]) != mark]
    if old: say(name, f"is older than the source, {len(old)} files differ, such as {old[0]}: run tools/pack.py")


def pack_check(src, version, mods, marks, words):
    for m in mods:
        if m.get("local") and not m.get("shared"): say("pack/companions.json", f"{m['name']} may not be passed on, only used: {m['licence']}")
    jar_name = f"worldkeepers-{version}.jar"; jar, pack, server = src / "pack/mods" / jar_name, src / f"pack/Worldkeepers-{version}.mrpack", src / "pack/server"
    missing = [str(p.relative_to(src)) for p in (jar, pack, server / "mods" / jar_name) if not p.exists()]
    if missing: say(missing[0], "does not exist: run tools/pack.py"); return
    theirs, sounds = foreign(src)
    for n, mark in marks.items():
        if mark in theirs and not n.startswith("gradle") and "/loot_table/blocks/" not in n: say(n, f"is the same file as {theirs[mark]}")
    jar_check(jar, f"pack/mods/{jar_name}", marks, theirs, sounds, words)
    ours = jar.read_bytes(); known = {m["url"]: m for m in mods if not m.get("local")}; local = {m["file"] for m in mods if m.get("local")}; where = f"pack/{pack.name}"
    with zipfile.ZipFile(pack) as z:
        if z.testzip(): say(where, f"is damaged: {z.testzip()}")
        index = json.loads(z.read("modrinth.index.json"))
        props = dict(l.split("=", 1) for l in (src / "gradle.properties").read_text().splitlines() if "=" in l)
        if (index["formatVersion"], index["game"], index["versionId"]) != (1, "minecraft", version) or index["dependencies"] != {"minecraft": props["minecraft_version"], "fabric-loader": props["loader_version"]}: say(where, "has the wrong format, game or version")
        for f in index["files"]:
            at = f"{where}!{f['path']}"; m = known.pop(f["downloads"][0], None) if f["downloads"] else None
            if not re.fullmatch(r"(mods|shaderpacks)/[^/\\]+\.(jar|zip)(\.disabled)?", f["path"]): say(at, "is a bad path")
            if not (re.fullmatch(r"[0-9a-f]{40}", f["hashes"]["sha1"]) and re.fullmatch(r"[0-9a-f]{128}", f["hashes"]["sha512"])) or f["fileSize"] <= 0: say(at, "has a bad hash or size")
            if not all(LINK.fullmatch(u) for u in f["downloads"]) or not f["downloads"]: say(at, f"is not a plain link to Modrinth or to a place in tools/pack.py: {f['downloads']}")
            if not m or (m["sha1"], m["sha512"], m["size"]) != (f["hashes"]["sha1"], f["hashes"]["sha512"], f["fileSize"]): say(at, "differs from pack/companions.json")
        for m in known.values(): say(where, f"{m['name']} is missing")
        for n in z.namelist():
            if n == f"overrides/mods/{jar_name}":
                if z.read(n) != ours: say(f"{where}!{n}", "is another jar than pack/mods")
            elif n.rsplit("/", 1)[-1] in local: continue
            elif n.endswith((".jar", ".class", ".zip")) or n.endswith("overrides/options.txt"): say(f"{where}!{n}", "does not belong in the pack")
            else: scan(f"{where}!{n}", z.read(n), words, False)
    shutil.rmtree(FILES, ignore_errors=True); FILES.mkdir(parents=True)
    shutil.copy2(pack, FILES); shutil.copy2(src / "docs/how-to-play.md", FILES)
    # Named one by one, so that nothing a started server leaves behind gets in.
    names = ("README.txt", "start.sh", "get-mods.sh", "files.txt", "server.properties", "server-icon.png", "automodpack/server.toml", f"mods/{jar_name}", *(f"{'' if m['side'] != 'client' else GIVES + '/'}mods/{m['file']}" for m in mods if m.get("local")), *SERVER_TOO, *(f"{GIVES}/{n}" for n in overrides()))
    with zipfile.ZipFile(FILES / f"Worldkeepers-server-{version}.zip", "w", zipfile.ZIP_DEFLATED) as z:
        for n in names:
            z.write(server / n, f"Worldkeepers-server/{n}")
            if n.endswith(".jar"):
                if n.endswith(jar_name) and (server / n).read_bytes() != ours: say(f"pack/server/{n}", "is another jar than pack/mods")
            else: scan(f"pack/server/{n}", (server / n).read_bytes(), words, n.endswith(".png"))
    if f"Worldkeepers {version}, server" not in (server / "README.txt").read_text() or pack.name not in (server / "README.txt").read_text(): say("pack/server/README.txt", f"is not from version {version}: run tools/pack.py")
    for p in server.rglob("*"):
        if p.is_file() and p.name != ".DS_Store" and str(p.relative_to(server)) not in names: say(f"pack/server/{p.relative_to(server)}", "is foreign, it is not in the download")
    notes = re.search(r"<!-- release text -->\n(.+?)<!-- end -->", (src / "docs/release.md").read_text() if (src / "docs/release.md").exists() else "", re.S)
    if notes: (FILES / "notes.md").write_text(re.sub(r"<!--.*?-->", "", notes[1]).replace("{version}", version))
    else: say("docs/release.md", "has no release text")


def main(src):
    words = private_words()
    if not os.environ.get("WK_PRIVATE"): print("NOTE: WK_PRIVATE is not set, only account, git and gh names are looked for")
    version = re.search(r"^mod_version=(\S+)", (src / "gradle.properties").read_text(), re.M)[1]
    mods = json.loads((src / "pack/companions.json").read_text())
    marks = tree(src, words)
    for f in (src / "src").rglob("*.java"):
        if "gametest" not in f.parts and "SHOTS" in f.read_text(): say(f.relative_to(src), "still has the picture scenes marked SHOTS")
    if not any("is missing in the tree" in f for f in found): papers(src, version, mods)
    pack_check(src, version, mods, marks, words)
    print(*found, sep="\n")
    print(f"build/release: {len(marks)} files, {sum(s for _, s in marks.values()) / 1e6:.0f} MB, version {version}, {len(words)} private words looked for")
    if FILES.exists(): print("build/release-files:", *(f"{p.name} {p.stat().st_size / 1e6:.1f} MB" for p in sorted(FILES.iterdir())), sep="\n  ")
    if found: sys.exit(f"NOT READY: {len(found)} findings")
    print("READY")


if __name__ == "__main__":
    a = sys.argv[1:]
    if a == ["numbers"]: write_numbers()
    elif len(a) < 2 and not any(x.startswith("-") for x in a): main(Path(a[0]).resolve() if a else ROOT)
    else: sys.exit(__doc__)
