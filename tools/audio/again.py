"""Stores the title, the worlds and the endings again in better quality: one after the other, one core, nice 15, about 1.5 GB at a time.

  again.py            goes on with whatever is not through yet, then writes the page, checks everything and hands in
  again.py status     which pieces are through, here and in the main project
  again.py <name>     only this one

A piece is rendered to build/again/ first. It replaces the old file only if it passes the tests of audio.py check, has less audible
coding noise than the old file, and everything together stays under 45 MB. The old ones are stored at 44.1 kHz and the new ones are
not, so the files themselves say what is through and a stopped run simply starts again."""
import os

for _k in ("OMP_NUM_THREADS", "VECLIB_MAXIMUM_THREADS", "NUMBA_NUM_THREADS"):
    os.environ[_k] = "1"

import fcntl
import hashlib
import json
import re
import subprocess
import sys
import time
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import resample

from audio import OUT, ROOT, faults, master, measure, store, write_loop
from synth import SR

NEW = ROOT / "build/again"
MAIN = open(ROOT / ".owner").readline().strip() if (ROOT / ".owner").exists() else str(ROOT)
# Shortest first, then those with the quietest passages.
PIECES = "ending_destroy ending_inherit sleeping_kingdom false_heaven museum title borrowed_moon ending_release ending_complete firstmark buried_sun bone_orchard empty_throne last_migration workshop seventh_expedition".split()


def noise(raw, path):
    """Share of moments in which coding noise stands above what the music hides, in more than two of 25 Bark bands.
    Simplified after Johnston 1988: spread the energy over the bands, 5.5 dB below for noise, 14.5 + z for tones, never under the threshold of hearing (0 dBFS = 85 dB)."""
    y, sr = sf.read(path, dtype="float32")
    x = raw if sr == SR else resample(raw, round(len(raw) * sr / SR), axis=0).astype(np.float32)
    assert len(x) == len(y), "the file has another length than the piece"
    lag = np.argmax(np.fft.irfft(np.fft.rfft(y.mean(axis=1)) * np.conj(np.fft.rfft(x.mean(axis=1))), len(y)))  # write_loop picks its own starting point
    x = np.roll(x, lag, axis=0)
    w = round(2048 * sr / SR / 2) * 2
    f, win = np.fft.rfftfreq(w, 1 / sr), np.hanning(w)
    z = np.minimum(13 * np.arctan(.00076 * f) + 3.5 * np.arctan((f / 7500) ** 2), 24).astype(int)
    bands = np.eye(25)[z]
    c = np.arange(25) + .5
    d = c[:, None] - c[None] + .474
    spread = 10 ** ((15.81 + 7.5 * d - 17.5 * np.sqrt(1 + d ** 2)) / 10)
    khz = np.array([max(30, f[z == k].mean()) if (z == k).any() else 20000 for k in range(25)]) / 1000
    quiet = 3.64 * khz ** -.8 - 6.5 * np.exp(-.6 * (khz - 3.3) ** 2) + .001 * khz ** 4
    power = lambda s: np.abs(np.fft.rfft(s[:len(s) // w * w].reshape(-1, w) * win)) ** 2
    loud = []
    for ch in (0, 1):
        p, q = power(x[:, ch]), power(x[:, ch] - y[:, ch])
        e, n, size = p @ bands, q @ bands, np.maximum(bands.sum(axis=0), 1)
        tone = np.clip(10 * np.log10(np.exp(np.log(p + 1e-12) @ bands / size) / (e / size + 1e-12) + 1e-12) / -60, 0, 1)
        mask = e @ spread.T * 10 ** (-(tone * (14.5 + c) + (1 - tone) * 5.5) / 10)
        loud.append((n > np.maximum(mask, (w * win.mean()) ** 2 / 4 * 10 ** ((quiet - 85) / 10))).sum(axis=1) > 2)
    return np.mean(loud)


def through(name, root=ROOT):
    p = f"{root}/{OUT.relative_to(ROOT)}/music/{name}.ogg"
    return os.path.exists(p) and sf.info(p).samplerate != SR


def megabytes(but, plus):
    return (sum(p.stat().st_size for p in OUT.rglob("*.ogg") if p != but) + plus.stat().st_size) / 2 ** 20


def one(name):
    t = time.time()
    event, old, new = f"music.{name}", OUT / f"music/{name}.ogg", NEW / f"{name}.ogg"
    raw = master(event).astype(np.float32)
    before = noise(raw, old)
    rate, quality = store(event)
    for q in dict.fromkeys((quality, .199)):
        write_loop(new, raw, q, rate)
        if megabytes(old, new) < 45:
            break
    else:
        sys.exit(f"{name}: over 45 MB, the old file stays")
    bad, after = faults(event, measure(None, new)), noise(raw, new)
    if after >= before:
        bad.append("not less noise")
    said = f"noisy moments {before:.1%} -> {after:.1%}, {old.stat().st_size // 1024} -> {new.stat().st_size // 1024} KB, all sounds {megabytes(old, new):.2f} MB, {time.time() - t:.0f} s"
    if bad:
        sys.exit(f"{name}: the old file stays: {', '.join(bad)}. {said}")
    os.replace(new, old)
    print(f"{name}: replaced. {said}", flush=True)


def room():
    """Waits while the Mac has hardly any memory left."""
    while True:
        m = re.search(r"free percentage: (\d+)", subprocess.run(["memory_pressure"], capture_output=True, text=True).stdout)
        if not m or int(m[1]) >= 12:
            return
        time.sleep(60)


def progress(text):
    done = sum(map(through, PIECES))
    subprocess.run([sys.executable, f"{MAIN}/tools/progress.py", "music", str(96 + done // 6), text.format(done=done)])


def fingerprint():
    """Every file of mine as it lies in the main project."""
    owned = [Path(MAIN) / o for o in (ROOT / ".owner").read_text().split("\n")[1:] if o.strip()]
    fs = [f for o in owned for f in (o.rglob("*") if o.is_dir() else [o]) if f.is_file() and "__pycache__" not in f.parts and f.name != ".DS_Store"]
    return {str(f): hashlib.sha1(f.read_bytes()).hexdigest() for f in fs}


def hand_in():
    """Only if nobody else has changed my files in the main project since the start: check would overwrite that."""
    then, now = json.loads((NEW / "main.json").read_text()), fingerprint()
    mine = lambda f: (ROOT / Path(f).relative_to(MAIN))
    other = [f for f in now if now[f] != then.get(f) and not (mine(f).exists() and hashlib.sha1(mine(f).read_bytes()).hexdigest() == now[f])]
    if other:
        return print(f"NOT handed in, somebody changed {other[:5]} in the main project. Look at it, then run python3 check in {ROOT}", flush=True)
    for _ in range(6):
        out = subprocess.run(["python3", "check"], cwd=ROOT, capture_output=True, text=True).stdout
        if "handed in:" in out:
            return print("handed in", flush=True)
        time.sleep(600)
    print(f"NOT handed in, check does not compile: {out[-600:]}")


def main(args):
    if args == ["status"]:
        for n in PIECES:
            print(f"{n:20} {'through' if through(n) else 'old':8} main project: {'through' if through(n, MAIN) else 'old'}")
        return print(f"{sum(map(through, PIECES))} of {len(PIECES)} through, {sum(through(n, MAIN) for n in PIECES)} of them in the main project")
    os.nice(max(0, 15 - os.nice(0)))
    NEW.mkdir(parents=True, exist_ok=True)
    if args[:1] == ["one"]:
        return one(args[1])
    lock = open(ROOT / "build/audio.lock", "w")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except OSError:
        sys.exit("another render is running")
    if not (NEW / "main.json").exists():
        (NEW / "main.json").write_text(json.dumps(fingerprint()))
    for n in args or PIECES:
        if not through(n):
            room()
            subprocess.run([sys.executable, __file__, "one", n], pass_fds=(lock.fileno(),))  # its own process gives all memory back, and keeps the lock if this one is stopped
            progress("Quiet pieces in better quality: {done} of 16 are through, one after the other, runs by itself")
    if args:
        return
    left = [n for n in PIECES if not through(n)]
    ok = subprocess.run([sys.executable, str(ROOT / "tools/audio/audio.py"), "check"], capture_output=True, text=True).stdout.strip().endswith("AUDIO OK")
    print("AUDIO OK" if ok else "AUDIO CHECK FAILED, run audio.py check", "| not through:", " ".join(left) or "none", flush=True)
    if ok:
        hand_in()
    main(["status"])
    progress("{done} of 16 quiet pieces are stored in better quality and handed in" if not left and all(through(n, MAIN) for n in PIECES) else "{done} of 16 quiet pieces are through, not all are in the main project: see the log of the render")


if __name__ == "__main__":
    main(sys.argv[1:])
