"""Every Worldkeepers sound, synthesised. Needs numpy, scipy, numba and soundfile (~/.pyenv/versions/3.12.11/bin/python3 has both).

audio.py [name ...]   render everything, or the named events (sfx.* works), then write sounds.json and docs, then check
audio.py defs         only write sounds.json and docs/SOUNDS.md
audio.py check        only measure the files
audio.py look [name]  spectrogram sheets into build/audio/
"""
import fcntl
import json
import os
import sys
import time
import zlib

for v in ("OMP_NUM_THREADS", "OPENBLAS_NUM_THREADS", "VECLIB_MAXIMUM_THREADS"):
    os.environ.setdefault(v, "1")
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
import soundfile as sf

from music import MUSIC, hum_rule
import scores  # noqa: F401, registers the pieces
import stingers  # noqa: F401, registers the stingers
from sfx import KINDS, SFX
from scipy.signal import resample
from synth import SR, N, env, highpass, loud, lufs, seed

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "src/main/resources/assets/worldkeepers"
OUT = RES / "sounds"
PEAK = .82
RATES = (26000, 32000, SR)  # how music may be stored, see store()
# One event, several pieces: the game picks one for each fight.
ALSO = {"music.miniboss": ("boss", "boss_big", "final"), "music.court": ("boss_empty_throne",)}
ALIAS = {}  # name -> (event whose files it plays, what it is for, subtitle)


def store(event):
    """Sample rate and vorbis quality of a piece. Coding noise over what the music hides, measured in Bark bands (again.py): at the same
    size 26 kHz has a quarter of the noise of 44.1 kHz. Below .2 there is a small step up, so the quietest pieces get the full .2."""
    name = event[6:]
    if MUSIC[event]["fn"].__module__ == "battles" or name in ("workshop", "empty_throne"):  # these two shine above 12 kHz
        return 32000, .2
    return 26000, .2 if name in ("sleeping_kingdom", "false_heaven", "museum", "ending_inherit", "ending_destroy") else .199


def files():
    """event -> [(path without extension, variant)]"""
    out = {k: [(k.replace(".", "/") + (f"_{i + 1}" if v["n"] > 1 else ""), i) for i in range(v["n"])] for k, v in SFX.items()}
    out.update({k: [(k.replace(".", "/"), 0)] for k in MUSIC})
    return out


def write(path, x, quality, rate=SR):
    path.parent.mkdir(parents=True, exist_ok=True)
    tmp = ROOT / f"build/audio/{os.getpid()}.tmp"
    tmp.parent.mkdir(parents=True, exist_ok=True)
    with sf.SoundFile(tmp, "w", rate, x.shape[1] if x.ndim > 1 else 1, format="OGG", subtype="VORBIS", compression_level=1 - quality) as f:
        for i in range(0, len(x), 8192):  # libsndfile overflows the stack on long vorbis writes
            f.write(x[i:i + 8192])
    tmp.replace(path)


def limit(x):
    """Leaves everything under 70% alone and bends the rest under PEAK."""
    k = PEAK * .7
    a = np.abs(x)
    return np.where(a <= k, x, np.sign(x) * (k + (PEAK - k) * np.tanh((a - k) / (PEAK - k))))


def seam(x):
    """Curvature across the loop point: what the ear takes for a click."""
    return np.abs(np.diff(np.concatenate([x[-300:], x[:300]]), 2, axis=0))[296:302].max()


def write_loop(path, x, quality, rate=SR):
    """Vorbis is least exact at the ends of a file. Tries a few starting points and keeps the smoothest seam."""
    if rate != SR:
        x = resample(x, round(len(x) * rate / SR), axis=0)  # through the spectrum, so a loop stays a loop
    y = x if x.ndim == 1 else x.mean(axis=1)
    m = int(.03 * rate)
    z = np.flatnonzero((y[:m] < 0) & (y[1:m + 1] >= 0)) + 1
    z = z[np.linspace(0, len(z) - 1, min(6, len(z))).astype(int)] if len(z) else np.array([0])
    best = None
    for k in z:
        write(path, np.roll(x, -k, axis=0), quality, rate)
        got = sf.read(path)[0]
        c = max(seam(got), np.abs(got[0] - got[-1]).max() / 2)
        if best is None or c < best[0]:
            best = c, k
        if c < .0012:
            return
    write(path, np.roll(x, -best[1], axis=0), quality, rate)


def presence(x):
    """Lifts 1.8 to 7 kHz by up to 14 dB until 5 % of the energy lies there: the part of a blow that cuts through music."""
    n = len(x)
    f, X = np.fft.rfftfreq(n, 1 / SR), np.fft.rfft(x)
    p = np.abs(X) ** 2
    share = p[(f > 1800) & (f < 7000)].sum() / p.sum()
    g = min(14, max(0, 10 * np.log10(.05 / (share + 1e-9))))
    up = f ** 4 / (f ** 4 + 1800 ** 4) / (1 + (f / 7500) ** 4)
    return np.fft.irfft(X * 10 ** (g * up / 20), n)


def master(event):
    """A piece as it should sound, samples first, before it is stored."""
    x = np.roll(MUSIC[event]["fn"]().render(), N(.06), axis=1)  # the seam lies just before the first beat, not on it
    for _ in range(3):
        x = limit(x * 10 ** ((MUSIC[event]["db"] - lufs(x)) / 20))
    return x.T


def render(job):
    event, rel, i = job
    t = time.time()
    if event in MUSIC:
        rate, quality = store(event)
        write_loop(OUT / f"{rel}.ogg", master(event), quality, rate)
        return event, time.time() - t
    s = SFX[event]
    x = np.asarray(s["fn"](i, seed(rel)), float)
    x = highpass(x, 28, s["loop"])
    if s["group"] in ("Hits and fighting", "Things and places", "Bosses"):
        x = presence(x)
    if not s["loop"]:
        long = len(x) > 4 * SR  # stingers: the end of the room is under the game anyway
        quiet = np.flatnonzero(np.abs(x) > np.abs(x).max() * (.006 if long else .0015))
        x = x[:quiet[-1] + 200]
        x = x * env(len(x), .0008, .6 if long else .015)
    for _ in range(3):
        x = limit(x * 10 ** ((s["db"] - loud(x)) / 20))
    (write_loop if s["loop"] else write)(OUT / f"{rel}.ogg", x, .1 if event.startswith("ambient") else .2)
    return event, time.time() - t


def volume(event):
    """Leaves the hits 8 dB of room. Fights and scenes are sent at .7 (ClientFx.music), the piece of a world at 1 (Score)."""
    return 1 if event not in MUSIC or event == "music.title" or event.startswith("music.ending") else .84 if MUSIC[event]["fn"].__module__ == "battles" else .7


def defs():
    out = {}
    for event, fs in files().items():
        s = SFX.get(event)
        if not s and not (OUT / f"{fs[0][0]}.ogg").exists():
            fs = [("music/boss", 0)]  # not rendered yet
        e = {}
        if s and s["sub"]:
            e["subtitle"] = s["sub"]
        entry = lambda rel: {"name": f"worldkeepers:{rel}", **({"stream": True} if not s or s["loop"] and event.startswith("ambient") else {}), **({"attenuation_distance": s["far"]} if s and s["far"] else {}),
                             **({"volume": volume(event)} if volume(event) < 1 else {})}
        e["sounds"] = [entry(rel) if len(entry(rel)) > 1 else f"worldkeepers:{rel}" for rel, _ in fs]
        e["sounds"] += [{"name": f"worldkeepers:music/{x}", "stream": True, "volume": volume(event)} for x in ALSO.get(event, ())]
        out[event] = e
    for name, (of, _, sub) in ALIAS.items():
        out[name] = {**({"subtitle": sub} if sub else {}), "sounds": out[of]["sounds"]}
    (RES / "sounds.json").write_text(json.dumps(out, indent=1, ensure_ascii=False) + "\n")
    docs()


HEAD = """# Sounds

`Sounds.get("sfx.bonk")` gives the event `worldkeepers:sfx.bonk`. In content: `sound:sfx.bonk`. This page and `sounds.json` are written by `tools/audio/audio.py`; events are registered from the JSON, so a new sound needs no Java.

- **Hit = weight + material.** Play `sfx.hit_light`, `sfx.hit` or `sfx.hit_heavy` together with one material. By creature voice: growl squeak bird → `hit_soft`, bug → `hit_bone`, metal bell → `hit_metal`, stone → `hit_stone`, wood → `hit_wood`, paper → `hit_paper`, ghost → `hit_ghost`. `sfx.hit_crit` goes on top.
- **Warnings** have one shape at three pitches: `warn_low` slow and heavy, `warn` normal, `warn_high` fast. `warn_no_block` can only be dodged. Play one at the start of every wind-up.
- **Creatures:** `voice.<kind>.idle|hurt|death`. Kinds: {kinds}. Pitch 0.6 to 1.6 for size.
- **Talk:** `voice.talk_1` (deep) to `voice.talk_4` (small). One call every 2 to 3 letters or 90 ms, pitch = the person's `voice` ± 0.08.
- **Music** is `music.<world>` and loops cleanly. For fights write `music='boss_<ns>'`, `'miniboss'`, `'court'`, `'first_draft'`, `'boss_blank'` (the secret superboss); `music.night_shift` is the endless mode. **Ambience** is `ambient.<world>`, 16 s, loops, meant for volume 0.3 to 1.
- **The main theme** opens with the hum, G E D A B D, on the title screen. Every piece quotes it in its own colours and none plays the last note, C, except `music.ending_complete`. `sfx.hum_1` to `_7` and `sfx.hum_bell_1` to `_7` are the single notes for puzzles.
- Variants are picked at random by the game. Add pitch 0.95 to 1.05 for repeated hits. Loudness is already balanced: start with volume 1.
- Sounds marked with a distance are heard that far; all others 16 blocks.

"""


CLIENT = "silent client"
WHERE = [
    ("music.title", "title screen, credits", "`WkTitle`, `CreditsScreen`", "title: silent client; credits: read in the code"),
    ("music.<world>", "in that world, one to four minutes of quiet between two rounds; Firstmark within 500 blocks of the first Mark", "`Score.here`", CLIENT),
    ("ambient.<world>", "always in that world, silent during fights", "`Score.tick`", CLIENT),
    ("music.boss_<world>", "every boss of that world, also the encore; `boss_last_migration` also on the drive", "`Fight.watch`, `LastMigrationExtra`", CLIENT),
    ("music.miniboss", "every miniboss; the game picks one of four pieces: miniboss, boss, boss_big, final", "`Fight.watch`", CLIENT),
    ("music.court", "the six rulers of the Empty Throne; picks court or boss_empty_throne", "`Fight.watch`", CLIENT),
    ("music.first_draft", "the finale", "`Fight.watch`", CLIENT),
    ("music.ending_*", "the four endings", "`EmptyThrone`, `music(tick, name)`", "each piece: silent client; the scenes: read in the code"),
    ("music.night_shift", "a shift, from clocking on", "`NightShift`, after a fight `Score`", "read in the code"),
    ("music.boss, music.boss_blank", "the Supervisor and Lost Property; the Blank Page", "`Fight.watch`", CLIENT),
    ("music.boss_firstmark", "the raid on Firstmark, from the horn to the last sack; the leader brings `music.miniboss`", "`Raid`, `TuneBar`", "read in the code"),
    ("music.miniboss", "a hunted beast, while its bar is on", "`Hunt`, `TuneBar`", "read in the code"),
    ("ambient.<world>", "rare weather: the same air a fourth higher, on top of the normal one", "`Weather`", "read in the code"),
    ("sfx.nightfall", "dusk, as soon as no piece is on", "`Score.tick`", CLIENT),
    ("sfx.place", "a place is seen for the first time; `sfx.map_ping` if a piece is on", "`Score.discovered`", CLIENT),
    ("sfx.boss_wake, sfx.encore, sfx.boss_phase, sfx.boss_down, sfx.victory", "the course of a fight", "`Fight`", "boss_wake, victory: silent client; the others: read in the code"),
    ("sfx.relic, sfx.elite, sfx.feat, sfx.level_up, sfx.near_death", "first time a relic is held, an elite stands near, a feat, a record, below a quarter of health", "`Relic`, `Elite`, `Hud`", "read in the code"),
]


def docs():
    lines = [HEAD.replace("{kinds}", " ".join(KINDS)), "## Music\n", "| Event | What |", "| --- | --- |"]
    lines += [f"| `{k}` | {v['what']} |" for k, v in MUSIC.items()]
    lines += ["", "## When they play\n", "Silent client: the real client with the master volume at 0 and a listener that logs every sound it would start, with its file. It went through all worlds and every boss and miniboss on 2026-12-22. No fight had a second piece underneath (mixin `OneMusic`).", "", "| Track | When | Where in the code | Tested |", "| --- | --- | --- | --- |"] + ["| " + " | ".join(("`" + a.replace(", ", "`, `") + "`", *rest)) + " |" for a, *rest in WHERE]
    lines += ALIAS and ["", "## Other names for the same files\n", "| Event | For | Plays |", "| --- | --- | --- |"] + [f"| `{k}` | {what} | `{of}` |" for k, (of, what, _) in ALIAS.items()]
    group = None
    for k, v in SFX.items():
        if v["group"] != group:
            group = v["group"]
            lines += ["", f"## {group}\n", "| Event | What | Subtitle |", "| --- | --- | --- |"]
        extra = (", loops" if v["loop"] and "loop" not in v["what"] and "loops" not in group else "") + (f", {v['far']} blocks" if v["far"] else "")
        lines.append(f"| `{k}` | {v['what']}{extra} | {v['sub'] or ''} |")
    lines += ["", "## Making them\n", "`~/.pyenv/versions/3.12.11/bin/python3 tools/audio/audio.py [name ...]` renders, writes this page and measures every file. "
              "`physics.py` holds the string models (needs numba), `synth.py` the building blocks, `sfx.py` the effects, `stingers.py` the stingers, `music.py` instruments, rooms and the score engine, `scores.py` and `battles.py` the pieces. Everything is synthesised by this code."]
    (ROOT / "docs/SOUNDS.md").write_text("\n".join(lines) + "\n")


def measure(rel, at=None):
    p = at or OUT / f"{rel}.ogg"
    if not p.exists():
        return None
    x, sr = sf.read(p, always_2d=True)
    same = x if sr == SR else resample(x, round(len(x) * SR / sr), axis=0)
    y = x.mean(axis=1)
    spec = np.abs(np.fft.rfft(y)) ** 2
    f = np.fft.rfftfreq(len(y), 1 / sr)
    d2 = np.abs(np.diff(np.concatenate([x[-600:], x[:600]]), 2, axis=0))
    ends = [np.sqrt((s ** 2).mean()) + 1e-9 for s in (x[:sr // 5], x[-sr // 5:])]
    return dict(sr=sr, codec=sf.info(p).subtype, ch=x.shape[1], sec=len(x) / sr, peak=np.abs(x).max(), dc=np.abs(x.mean(axis=0)).max(), loud=lufs(same.T) if x.shape[1] == 2 else loud(y),
                high=spec[f > 6000].sum() / spec.sum(), mid=spec[(f > 2000) & (f <= 6000)].sum() / spec.sum(), edge=max(np.abs(x[:2]).max(), np.abs(x[-16:]).max()), seam=np.abs(x[0] - x[-1]).max(), step=np.quantile(np.abs(np.diff(x, axis=0)), .999),
                curv=d2[596:602].max(), curv_ok=max(.0025, np.quantile(np.abs(np.diff(x, 2, axis=0)), .9995)), ends=min(ends) / max(ends), kb=p.stat().st_size / 1024)


def faults(event, m):
    """What is wrong with one measured file."""
    music = event in MUSIC
    s = MUSIC[event] if music else SFX[event]
    tests = {
        "wrong format": m["sr"] in (RATES if music else (SR,)) and m["codec"] == "VORBIS",
        "wrong channels": m["ch"] == (2 if music else 1),
        "wrong length": 58 <= m["sec"] <= 175 if music else .03 <= m["sec"] <= 16.1,
        f"clips ({m['peak']:.2f})": m["peak"] < .95,
        f"loudness {m['loud']:.1f}, wanted {s['db']}": abs(m["loud"] - s["db"]) < (1 if music else 2),
        "dc offset": m["dc"] < .004,
        f"harsh, {m['high']:.0%} above 6 kHz": m["high"] < (.03 if music else .25),
    }
    if music or s["loop"]:
        tests["loop jumps"] = m["seam"] <= max(m["step"], .004)
        tests["loop clicks"] = m["curv"] <= m["curv_ok"] * 1.3
    else:
        tests["starts or ends with a click"] = m["edge"] < .05
    return [k for k, ok in tests.items() if not ok]


def check(verbose=True):
    sounds = json.loads((RES / "sounds.json").read_text())
    fs = files()
    bad = [f"{e}: sounds.json is stale" for e in set(sounds) ^ set(fs) ^ set(ALIAS)]
    jobs = [(e, rel) for e, l in fs.items() for rel, _ in l]
    with ProcessPoolExecutor(1) as pool:  # reads one file at a time, so the workers may stay
        got = list(pool.map(measure, [r for _, r in jobs], chunksize=8))
    total = 0
    table = ["", "## Measured\n", "The game turns pieces down (`volume` in sounds.json and `ClientFx.music`): 3 dB for worlds and endings, 5 dB for fights, nothing for the title. A hit is one weight and one material, about -16 dB.", "",
             "| Piece | Seconds | LUFS | Peak | 2 to 6 kHz | above 6 kHz | Step at the loop |", "| --- | --- | --- | --- | --- | --- | --- |"]
    table += [f"| `{e}` | {m['sec']:.0f} | {m['loud']:.1f} | {m['peak']:.2f} | {m['mid']:.1%} | {m['high']:.2%} | {m['seam']:.4f} |" for (e, _), m in zip(jobs, got) if m and e in MUSIC]
    fight = [m["loud"] for (e, _), m in zip(jobs, got) if m and e in SFX and SFX[e]["group"] == "Hits and fighting"]
    table += ["", f"{len(fight)} files of hits and fighting: {np.median(fight):.1f} dB in the middle, {min(fight):.1f} to {max(fight):.1f}. Loudest peak of all effects {max(m['peak'] for (e, _), m in zip(jobs, got) if m and e in SFX):.2f}."]
    page = ROOT / "docs/SOUNDS.md"
    page.write_text(page.read_text().split("\n## Measured")[0].rstrip() + "\n" + "\n".join(table) + "\n")
    for (event, rel), m in zip(jobs, got):
        if m is None:
            bad.append(f"{rel}: missing file")
            continue
        total += m["kb"]
        if verbose:
            print(f"{rel:34} {m['sec']:6.2f}s peak {m['peak']:.2f} {m['loud']:6.1f} dB  high {m['high']:4.0%} dc {m['dc']:.4f} {m['kb']:6.0f} KB")
        bad += [f"{rel}: {k}" for k in faults(event, m)]
    bad += hum_rule()
    used = {OUT / f"{rel}.ogg" for _, rel in jobs}
    bad += [f"{p.relative_to(OUT)}: orphan file" for p in OUT.rglob("*") if p.is_file() and p not in used]
    print(f"{len(fs)} events, {len(jobs)} files, {total / 1024:.1f} MB")
    if total > 45.5 * 1024:
        bad.append("over 45.5 MB")
    if bad:
        sys.exit("AUDIO CHECK FAILED\n" + "\n".join(bad))
    print("AUDIO OK")


def look(want):
    """Spectrogram, 40 Hz to 16 kHz, waveform underneath. Prints which tile is which."""
    out = ROOT / "build/audio"
    out.mkdir(parents=True, exist_ok=True)

    def tile(p, w, h, size):
        x = sf.read(p, always_2d=True)[0].mean(axis=1)
        y = np.pad(x, size)
        s = np.abs(np.fft.rfft(np.stack([y[q + size // 2:q + size * 3 // 2] for q in np.linspace(0, len(x) - 1, w).astype(int)]) * np.hanning(size)))
        bins = np.geomspace(40, 16000, h) / (SR / size)
        i = bins.astype(int)
        s = s[:, i] * (1 - bins + i) + s[:, i + 1] * (bins - i)
        db = np.clip((20 * np.log10(s / s.max() + 1e-6) + 70) / 70, 0, 1).T[::-1]
        rgb = np.stack([np.clip(db * 2 - .3, 0, 1), np.clip(db * 1.7 - .8, 0, 1), np.clip(np.sin(db * 3) * .8, 0, 1)], -1)
        for f in (100, 1000, 10000):
            rgb[-1 - int(np.log(f / 40) / np.log(400) * h), ::4] = .5
        wave = np.zeros((40, w, 3))
        for c, q in enumerate(np.array_split(x, w)):
            if len(q):
                a, b = sorted(int(np.clip(20 - v * 19, 0, 39)) for v in (q.max(), q.min()))
                wave[a:b + 1, c] = (.4, 1, .6)
        return np.pad(np.concatenate([rgb, wave]), ((0, 4), (0, 4), (0, 0)), constant_values=.5)

    def sheet(name, tiles, cols):
        tiles += [np.zeros_like(tiles[0])] * (-len(tiles) % cols)
        img = (np.concatenate([np.concatenate(tiles[i:i + cols], 1) for i in range(0, len(tiles), cols)]) * 255).astype(np.uint8)
        chunk = lambda t, d: len(d).to_bytes(4, "big") + t + d + zlib.crc32(t + d).to_bytes(4, "big")
        head = img.shape[1].to_bytes(4, "big") + img.shape[0].to_bytes(4, "big") + bytes([8, 2, 0, 0, 0])
        body = b"".join(b"\0" + row.tobytes() for row in img)
        (out / name).write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", head) + chunk(b"IDAT", zlib.compress(body)) + chunk(b"IEND", b""))

    names = [e for e in files() if not want or any(e.startswith(w) for w in want)]
    for tag, evs, cols, per, w, h, size in (("sfx", [e for e in names if e not in MUSIC], 8, 48, 170, 130, 1024), ("music", [e for e in names if e in MUSIC], 2, 10, 800, 170, 4096)):
        for s in range(0, len(evs), per):
            sheet(f"{tag}{s // per}.png", [tile(OUT / f"{files()[e][0][0]}.ogg", w, h, size) for e in evs[s:s + per]], cols)
            print(f"{out / tag}{s // per}.png:", *evs[s:s + per])


def main():
    args = sys.argv[1:]
    if args[:1] == ["look"]:
        return look(args[1:])
    if args[:1] == ["check"]:
        return check()
    if args[:1] != ["defs"]:
        t = time.time()
        lock = open(ROOT / "build/audio.lock", "w")
        try:
            fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except OSError:
            sys.exit("another render is running")
        jobs = [(e, rel, i) for e, fs in files().items() for rel, i in fs if not args or any(e == a or a.endswith("*") and e.startswith(a[:-1]) for a in args)]
        slow = []
        for part, size in (([j for j in jobs if j[0] not in MUSIC], 48), ([j for j in jobs if j[0] in MUSIC], 1)):
            if part:
                with ProcessPoolExecutor(1, max_tasks_per_child=1) as pool:  # a piece needs over a gigabyte: a fresh process gives it back
                    slow += pool.map(render, part, chunksize=size)
        slow = sorted(slow, key=lambda x: -x[1])[:4]
        print(f"rendered {len(jobs)} files in {time.time() - t:.0f} s, slowest: " + ", ".join(f"{e} {s:.0f} s" for e, s in slow))
        for p in OUT.rglob("*.ogg"):
            if p not in {OUT / f"{rel}.ogg" for l in files().values() for rel, _ in l}:
                p.unlink()
    defs()
    check(bool(args))


if __name__ == "__main__":
    os.nice(15)
    main()
