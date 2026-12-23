"""Instruments and the score engine. The pieces are in scores.py."""
from functools import lru_cache

from scipy.fft import irfft, next_fast_len, rfft

import physics
from sfx import church, clang, clock_tick, crackle, hit_wood, lever, thump, typewriter
from synth import *

DRY = False


def fir(x, *hs):
    """Convolves x with each impulse response, same length out."""
    n = next_fast_len(len(x) + max(len(h) for h in hs))
    X = rfft(x, n)
    return [irfft(X * rfft(h, n), n)[:len(x)] for h in hs]


@lru_cache(None)
def body_ir(fn, size=2048):
    """Minimum-phase filter with the magnitude fn(f): a wooden or human body around a source."""
    m = np.log(np.maximum(fn(np.fft.rfftfreq(size * 2, 1 / SR)), 1e-4))
    c = np.fft.irfft(m)
    c[1:size] *= 2
    c[size + 1:] = 0
    return np.fft.irfft(np.exp(np.fft.rfft(c)))[:size] * np.hanning(size * 2)[size:]


def shaped(x, fn):
    return fir(x, body_ir(fn))[0]


def pulse(f0, bright, p0=0.0):
    """Every harmonic k at exp(-k f0 / bright), as one closed formula. `bright` in Hz may move: louder is brighter."""
    a = np.exp(-f0 / np.minimum(bright, 3200))
    th = TAU * (np.cumsum(f0) / SR + p0)
    return (1 - a) * np.sin(th) / (1 - 2 * a * np.cos(th) + a * a)


# ---------------------------------------------------------------- phrases: notes that belong to one breath or bow

class Curves:
    """Pitch, loudness and bow of one player through a phrase of (start, seconds, midi, force 0..1). Worked out on every 16th sample."""

    def __init__(self, notes, r, att=.05, rel=.15, port=.03, dip=.35, vib=.14, rate=5.4, delay=.18, drift=4, det=0, swell=.25, late=0.0):
        end = notes[-1][0] + notes[-1][1]
        self.n = N(end + rel + late)
        self.k = k = self.n // 16 + 2
        C = SR / 16
        self.t = t = np.arange(k) / C - late
        ms = [m for _, _, m, _ in notes]
        p, vd, a = np.full(k, float(ms[0])), np.zeros(k), np.zeros(k)
        for i, (at, d, m, v) in enumerate(notes):
            i0, i1 = int(max(0, at + late) * C), min(k, int((at + d + late) * C) + 1) if i + 1 < len(notes) else k
            if i1 <= i0:
                continue
            u = t[i0:i1] - at
            if i:
                w = port * (1 + .07 * abs(m - ms[i - 1]))
                j0 = max(0, i0 - int(w * .35 * C))
                q = np.clip((t[j0:i1] - at + w * .35) / w, 0, 1)
                p[j0:i1] = ms[i - 1] + (m - ms[i - 1]) * (q * q * (3 - 2 * q))
                p[i1:] = m
            vd[i0:i1] = np.clip((u - delay) / .35, 0, 1) * min(1, d / .45)
            e = v * (1 - swell * .5 + swell * np.sin(np.pi * np.clip(u / max(d, .01), 0, 1)) ** .8 * min(1, d / .6))
            e = e * (1 + .22 * np.exp(-u / .05) * v)
            if i:
                e = e * (1 - dip * np.exp(-(u / .028) ** 2))
            a[i0:i1] = e
        w = np.hanning(35)
        a = np.convolve(np.pad(a, 17, "edge"), w / w.sum(), "valid")
        e = np.clip((t + late * .5) / max(.004, min(att, notes[0][1] * .6)), 0, 1)
        a *= np.sin(e * np.pi / 2) ** 2 * np.clip((end + rel - t) / rel, 0, 1) ** 1.6
        self.r = r
        self.a = self.up(a)
        ph = np.cumsum(rate * r.uniform(.94, 1.06) * (1 + .06 * self.slow(2))) / C + r.random()
        vb = np.sin(TAU * ph) * vd
        self.vib = self.up(vb)
        self.f0 = self.up(midi(p + vib * r.uniform(.8, 1.2) * vb + (det + drift * self.slow(2.5) + 6 * np.exp(-np.maximum(t, 0) / .03) * r.uniform(-1, 1)) / 100))
        self.onsets = [at + late for at, *_ in notes]

    def up(self, x):
        return np.interp(np.arange(self.n), np.arange(self.k) * 16, x)

    def slow(self, rate):
        """Random wander on the coarse grid."""
        q = self.r.standard_normal(int(self.n / SR * rate) + 4)
        x = np.arange(self.k) * 16 / SR * rate
        i = x.astype(int)
        f = (1 - np.cos((x - i) * np.pi)) / 2
        return q[i] * (1 - f) + q[i + 1] * f

    def wob(self, rate, depth):
        return self.up(1 + depth * self.slow(rate))

    def hit(self, tau, only=None):
        """1 at every new note, gone after tau."""
        t = np.arange(self.k) * 16 / SR
        return self.up(sum(np.exp(-np.maximum(t - o, 0) / tau) * (t >= o - .003) for o in self.onsets[:only]))


def tie(play):
    """Marks an instrument that plays whole phrases."""
    @lru_cache(60)
    def made(notes, k):
        r = np.random.default_rng([k, len(notes), *(int(m * 10) % 997 + 1000 for _, _, m, _ in notes[:6])])
        return level(play(notes, r), max(v for *_, v in notes))

    def g(m, d, v=.6, k=0):
        return np.zeros(1) if DRY else made(((0.0, round(d, 3), m, round(v * 6) / 6 or .1),), k)
    g.phrase = lambda notes, k: np.zeros(1) if DRY else made(notes, k)
    g.__name__ = play.__name__
    return g


def level(x, v=1.0):
    """Same loudness for the ear for every instrument, so that `vol` means the same everywhere."""
    x = np.asarray(x, float)
    y = x if x.ndim == 1 else x.mean(axis=0) + 1e-3 * x[0]
    n = next_fast_len(len(y) + 2000)
    f = np.fft.rfftfreq(n, 1 / SR)
    y = irfft(rfft(y, n) * (f ** 2 / (f ** 2 + 70 ** 2)) * (1 + .585 * f ** 2 / (f ** 2 + 1700 ** 2)), n)
    return (x * (.1 / (rms_max(y, .12) + 1e-9)) * (.55 + .45 * v)).astype(np.float32)


def inst(fn):
    """A struck or plucked note: fn(midi, seconds, force, rng). Four takes of every note, picked in turn."""
    @lru_cache(160)
    def made(m, d, v, k):
        return level(fn(m, d, v, np.random.default_rng([k, int(m * 10) + 500])), v)

    def g(m, d, v=.6, k=0):
        return np.zeros(1) if DRY else made(m, d, round(v * 6) / 6 or .1, k)
    g.phrase, g.__name__ = None, fn.__name__
    return g


def spread(parts, width=.8, r=None):
    """Players side by side as a stereo pair."""
    k = len(parts)
    n = max(len(p) for p in parts)
    out = np.zeros((2, n))
    for i, p in enumerate(parts):
        a = (1 + width * (2 * i / max(1, k - 1) - 1 if k > 1 else 0)) * np.pi / 4
        out[0, :len(p)] += p * np.cos(a)
        out[1, :len(p)] += p * np.sin(a)
    return out


# ---------------------------------------------------------------- bowed strings: a bow that sticks and slips, then a wooden body

def rosin(f):
    """The model bow is duller than a real one: lifts what lies above the hill of the bridge."""
    return 1 + 1.1 * (f / 1200) ** 1.3 / (1 + (f / 6500) ** 4)


def violin_body(f):
    return bell(f, 275, 45) * .9 + bell(f, 460, 70) + .9 * bell(f, 550, 90) + .5 * bell(f, 850, 300) + .75 * bell(f, 1200, 700) + .75 * bell(f, 2500, 1500) * (f < 9000) + .14 / (1 + (f / 4500) ** 4) * (f > 150)


def cello_body(f):
    return bell(f, 105, 25) * .8 + bell(f, 185, 45) + .8 * bell(f, 230, 60) + .8 * bell(f, 420, 200) + .55 * bell(f, 900, 500) + .4 * bell(f, 1900, 1200) + .1 / (1 + (f / 3000) ** 4) * (f > 50)


def bass_body(f):
    return .9 * bell(f, 62, 26) + bell(f, 110, 50) + .9 * bell(f, 210, 110) + .6 * bell(f, 480, 300) + .3 * bell(f, 1100, 800) + .08 / (1 + (f / 2000) ** 4)


def fiddle_body(f):
    return .6 * bell(f, 290, 60) + bell(f, 520, 160) + bell(f, 1150, 600) + .9 * bell(f, 2800, 1500) * (f < 9000) + .12 / (1 + (f / 5000) ** 4) * (f > 150)


@lru_cache(None)
def lit(body):
    return lambda f: body(f) * rosin(f)


def soft_body(f):
    return violin_body(f) / (1 + (f / 1100) ** 2.6)


def bowing(notes, r, body, players=1, width=0.0, press=.5, beta=.127, grit=.05, **kw):
    """grit: rosin noise. Every player has an own bow arm, vibrato and sense of time."""
    parts = []
    for i in range(players):
        c = Curves(notes, r, det=r.uniform(-1, 1) * (0 if players == 1 else 7), late=abs(r.normal(0, .009)) if players > 1 else 0, **kw)
        # the kernel is linear in bow speed only above a floor; the envelope shapes the rest
        sp = .035 + .17 * np.clip(c.a, 0, 1.2)
        fo = np.clip((press + .22 * (c.a - .5)) * c.wob(4, .1), .12, .85)
        noise_ = r.standard_normal(c.n) * grit * (1 + 1.5 * c.hit(.035))
        x = physics.bow(np.clip(c.f0, 25, 3000), sp, fo, beta * r.uniform(.9, 1.1), noise_)
        parts.append(x * np.clip(c.a, 0, 2) ** .8 * c.wob(3, .1))
    x = parts[0] if players == 1 else spread(parts, width)
    h = body_ir(lit(body))
    return fir(x, h)[0] if x.ndim == 1 else np.array([fir(c, h)[0] for c in x])


@tie
def strings(notes, r):
    return bowing(notes, r, violin_body, 6, .8, .45, att=.16, rel=.35, dip=.15, vib=.13, swell=.3)


@tie
def muted(notes, r):
    return bowing(notes, r, soft_body, 6, .85, .35, att=.25, rel=.5, dip=.1, vib=.1, swell=.35, grit=.03)


@tie
def spicc(notes, r):
    notes = [(t, min(d, .11), m, v) for t, d, m, v in notes]
    return bowing(notes, r, violin_body if notes[0][2] > 54 else cello_body, 4, .7, .62, att=.008, rel=.1, vib=0, swell=0, grit=.1)


@tie
def trem(notes, r):
    """Tremolo: the whole section scrubs."""
    x = bowing(notes, r, violin_body, 5, .85, .42, att=.12, rel=.25, vib=.05, grit=.08)
    n = x.shape[1]
    return x * np.array([.35 + .65 * np.abs(np.sin(np.pi * np.cumsum(11.5 * (1 + .1 * wobble(n, 3, r))) / SR + p)) for p in (0, .7)])


@tie
def violin(notes, r):
    return bowing(notes, r, violin_body, 1, 0, .5, att=.05, rel=.18, vib=.2, rate=5.6, port=.045)


@tie
def violins(notes, r):
    return bowing(notes, r, violin_body, 7, .7, .5, att=.06, rel=.25, vib=.17, port=.04, dip=.3)


@tie
def cello(notes, r):
    return bowing(notes, r, cello_body, 1, 0, .5, att=.07, rel=.22, vib=.17, rate=5.1, port=.05)


@tie
def celli(notes, r):
    return bowing(notes, r, cello_body, 5, .6, .52, att=.07, rel=.25, vib=.14, rate=5.1, port=.04, dip=.3)


@tie
def fiddle(notes, r):
    return bowing(notes, r, fiddle_body, 1, 0, .56, att=.018, rel=.08, vib=.1, rate=5.8, port=.02, dip=.5, delay=.22, grit=.08, swell=.1)


@tie
def psaltery(notes, r):
    return bowing(notes, r, lambda f: bell(f, 900, 900) + .5 * bell(f, 2300, 1400) + .05, 2, .4, .4, .09, att=.06, rel=1.3, vib=0, dip=.2, grit=.05)


@tie
def bass(notes, r):
    return bowing(notes, r, bass_body, 3, .25, .5, att=.05, rel=.2, vib=.05, dip=.25)


# ---------------------------------------------------------------- blown

def air(c, r, lo, hi, amt):
    return amt * norm(hiss(c.n, lo, hi, r)) * c.a


@tie
def flute(notes, r):
    c = Curves(notes, r, att=.045, rel=.12, port=.02, dip=.3, vib=.1, rate=4.9, delay=.25)
    b = np.clip(c.a, 0, 1.3)
    x = sum(g * b ** e * np.sin(k * TAU * np.cumsum(c.f0) / SR + k) for k, g, e in ((1, 1, 1), (2, .5, 1.7), (3, .22, 2.2), (4, .07, 2.6), (5, .025, 3))) * (1 + .12 * c.vib)
    f = float(np.median(c.f0))
    chiff = c.hit(.03)
    return x + (.05 + .12 * np.clip(chiff, 0, 1.5)) * norm(band(c.n, f * 2, f * 1.5, r)) * b + air(c, r, 1500, 5500, .035)


@tie
def whistler(notes, r):
    c = Curves(notes, r, att=.05, rel=.09, port=.05, dip=.45, vib=.22, rate=5.4, delay=.2, drift=9)
    ph = TAU * np.cumsum(c.f0) / SR
    return (np.sin(ph) + .02 * np.sin(2 * ph)) * c.a + .07 * norm(band(c.n, float(np.median(c.f0)), 500, r)) * c.a


def horned(notes, r, body, players, bright, width=.5, soft=.35, **kw):
    """Lip-reed brass: the harder it is blown the more harmonics open."""
    parts = []
    for i in range(players):
        c = Curves(notes, r, det=r.uniform(-6, 6) if players > 1 else 0, late=abs(r.normal(0, .008)), **kw)
        a = np.clip(c.a, 0, 1.3)
        scoop = c.hit(.03, 1)
        parts.append(pulse(c.f0 * 2 ** (-.25 / 12 * scoop), bright * (soft + (1 - soft) * a ** 1.5) + 60, r.random()) * a * c.wob(9, .05) + air(c, r, 800, 3500, .008))
    x = parts[0] if players == 1 else spread(parts, width)
    h = body_ir(body)
    return fir(x, h)[0] if x.ndim == 1 else np.array([fir(q, h)[0] for q in x])


def horn_bell(f):
    return .25 + bell(f, 420, 420) + .55 * bell(f, 950, 700) + .1 * bell(f, 2200, 1200)


def trumpet_bell(f):
    return .15 + .5 * bell(f, 600, 500) + bell(f, 1300, 1000) + .55 * bell(f, 2500, 1600)


def trombone_bell(f):
    return .2 + bell(f, 260, 260) + .8 * bell(f, 620, 500) + .3 * bell(f, 1700, 1100)


@tie
def horns(notes, r):
    return horned(notes, r, horn_bell, 4, 1100, .6, att=.06, rel=.18, port=.025, dip=.4, vib=.05, delay=.3, swell=.3)


@tie
def brass(notes, r):
    return horned(notes, r, trumpet_bell, 3, 2100, .5, att=.025, rel=.12, port=.015, dip=.5, vib=.08, delay=.3, swell=.2)


@tie
def lowbrass(notes, r):
    return horned(notes, r, trombone_bell, 3, 1000, .5, att=.035, rel=.14, port=.03, dip=.45, vib=.03, delay=.3, swell=.25)


@tie
def bassoon(notes, r):
    x = horned(notes, r, lambda f: .12 + .4 * bell(f, 150, 150) + 1.6 * bell(f, 440, 240) + .5 * bell(f, 1120, 450), 1, 1500, soft=.6, att=.04, rel=.1, port=.012, dip=.5, vib=.06, rate=4.8, delay=.4)
    return x


@tie
def tube(notes, r):
    """Somebody singing the anthem through a long brass speaking tube."""
    x = horned(notes, r, lambda f: bell(f, 620, 200) + .8 * bell(f, 1250, 240) + .25 * bell(f, 1900, 300), 2, 2400, .3, soft=.8, att=.04, rel=.08, vib=.24, rate=5.8)
    return np.tanh(x / np.abs(x).max() * 1.5)


# ---------------------------------------------------------------- voices without words

def choir(vowel, players, size=1.0, width=.9, bright=2600, closed=False, br=.02, **kw):
    F = VOW[vowel]
    kw = {**dict(att=.22, rel=.45, port=.07, dip=.12, vib=.2, rate=5.0, delay=.25, drift=8, swell=.25), **kw}

    def play(notes, r):
        out = np.zeros((2, 1))
        parts = []
        for i in range(players):
            s = size * r.uniform(.95, 1.06)
            c = Curves(notes, r, det=r.uniform(-1, 1) * (9 if players > 1 else 0), late=abs(r.normal(0, .02)) if players > 1 else 0, **kw)
            x = pulse(c.f0, bright * (.5 + .5 * np.clip(c.a, 0, 1.2)), r.random()) + br * r.standard_normal(c.n) * .2
            if closed:
                fn = lambda f, s=s: bell(f, 250 * s, 160) + .12 * bell(f, 1000 * s, 260) + .05 * bell(f, 2300, 500) + .002
            else:
                fn = lambda f, s=s: bell(f, F[0] * s, 110) + .55 * bell(f, F[1] * s, 150) + .2 * bell(f, F[2] * s, 260) + .1 * bell(f, 3300 * s, 500) + .004
            parts.append(fir(x * c.a, body_ir.__wrapped__(fn, 1024))[0] * c.wob(4, .12))
        return parts[0] if players == 1 else spread(parts, width)
    return play


def named(name, play):
    play.__name__ = name
    return tie(play)


ooh = named("ooh", choir("u", 7, 1.08))
aah = named("aah", choir("a", 8, 1.05, bright=3000))
ohh = named("ohh", choir("o", 7, .92))
hummer = named("hummer", choir("m", 1, 1.0, closed=True, br=.01, att=.08, rel=.18, port=.08, drift=11, dip=.25, delay=.3))
children = named("children", choir("a", 6, 1.25, bright=2600, att=.05, rel=.15, port=.05, vib=.08, dip=.3))
giants = named("giants", choir("m", 8, .72, bright=1500, closed=True, att=.35, rel=.7, vib=.12, rate=4.2, drift=11))


# ---------------------------------------------------------------- reeds, pipes, glass: the spectrum stands still

def reeds(m, d, r, cents, amp, att, rel, sway):
    n = N(d + rel)
    x = [wave(np.full(n, midi(m) * 2 ** ((c + r.uniform(-1.5, 1.5)) / 1200)), amp, fmax=7000, p0=r.random()) * env(n, min(att, d * .5) * r.uniform(.8, 1.3), rel) for c in cents]
    return spread(x, .5) * (1 + sway * wobble(n, 4, r))


@inst
def harmonium(m, d, v, r):
    return reeds(m, d, r, (-3, 2, 1203), lambda k, f: k ** -.8 * (bell(f, 420, 500) + .5 * bell(f, 1200, 900) + .1 * bell(f, 2600, 1500)), .1, .16, .06)


@inst
def accordion(m, d, v, r):
    return reeds(m, d, r, (-13, 0, 14), lambda k, f: k ** (-.85 + .3 * v) * (bell(f, 650, 900) + .5 * bell(f, 1700, 1500) + .12 * bell(f, 3200, 1500)), .03, .07, .06)


@inst
def squeezebox(m, d, v, r):
    return reeds(m, d, r, (-5, 5), lambda k, f: k ** (-.9 + .3 * v) * (bell(f, 750, 800) + .5 * bell(f, 1900, 1300) + .06), .025, .06, .07)


STOPS = {1: 1, 2: .75, 3: .28, 4: .45, 6: .16, 8: .2, 12: .06}


@inst
def organ(m, d, v, r):
    """Principal chorus. A little wind noise when the pipes speak."""
    n = N(d + .16)
    x = [wave(np.full(n, midi(m) * 2 ** (c / 1200)), lambda k, f: np.array([STOPS.get(int(j), 0) for j in k]) / (1 + (f / (1500 + 2500 * v)) ** 2), p0=r.random()) * env(n, .035, .16) for c in (-3, 0, 4)]
    x.append(.05 * norm(band(n, midi(m) * 2, midi(m) * 2, r)) * (dec(n, .05) + .15) * env(n, .01, .16))
    return spread(x, .6)


@inst
def glass(m, d, v, r):
    """Glass harmonica: a wet finger on the rim."""
    n = N(d + .8)
    x = [wave(np.full(n, midi(m) * 2 ** (c / 1200)), lambda k, f: np.array([1, .05, .1, .02] + [0] * 200)[:len(k)], p0=r.random()) * (1 + .12 * np.sin(TAU * r.uniform(3.6, 4.8) * T(n) + r.uniform(0, 6))) for c in (-2.5, 2.5)]
    x.append(.03 * norm(band(n, midi(m) * 2, 600, r)))
    return spread(x, .5) * env(n, min(.24, d * .5), .8)


# ---------------------------------------------------------------- plucked: a tuned loop of string, two planes of motion, a box

def lute_body(f):
    return .7 * bell(f, 105, 40) + bell(f, 205, 60) + .7 * bell(f, 390, 140) + .5 * bell(f, 800, 400) + .35 * bell(f, 1900, 1400) + .25


def harp_body(f):
    return .6 * bell(f, 160, 90) + .5 * bell(f, 340, 200) + .3 * bell(f, 1200, 900) + .4


def tin_body(f):
    return bell(f, 480, 160) + .8 * bell(f, 1100, 500) + .7 * bell(f, 2300, 1100) + .2


def plucked(m, r, t60, dark, pos, v, body, width=.35, finger=.5, courses=1, det=0.0, stop=None, click=0.0):
    """finger: 0 a nail, 1 a soft thumb. courses: strings per note."""
    f = midi(m)
    n = N(min(t60 * 1.1 + .2, 5.0) if stop is None else stop + .16)
    parts = []
    for c in range(courses * 2):  # each string moves in two planes that die at different speeds
        ff = f * 2 ** (((c // 2 - (courses - 1) / 2) * det + r.uniform(-.7, .7)) / 1200)
        p = int(SR / ff) + 1
        q = r.standard_normal(p)
        a = min(.93, np.exp(-TAU * (1200 + 6500 * v * (1.2 - finger)) / SR))
        for _ in range(2):
            e = 0.0
            for i in range(p):
                e = a * e + (1 - a) * q[i]
                q[i] = e
        q = q - .92 * np.roll(q, max(1, int(p * pos * r.uniform(.93, 1.07))))
        parts.append(physics.string(n, ff, q, t60 * (1 if c % 2 else .45), min(dark, 300 / ff)) * (.55 if c % 2 else 1))
    x = spread(parts, width)
    if click:
        x += click * np.abs(x).max() * norm(hiss(n, 1200, 5000, r)) * dec(n, .004)
    h = body_ir(body)
    x = np.array([fir(y, h)[0] for y in x])
    return x * env(n, .0008, .14 if stop else t60 * .4)


@inst
def harp(m, d, v, r):
    return plucked(m, r, 3.4 * 2 ** ((55 - m) / 24), .2, .4, v, harp_body, .5, .75)


@inst
def nylon(m, d, v, r):
    return plucked(m, r, 2.4 * 2 ** ((55 - m) / 30), .28, .24, v, lute_body, .3, .6, stop=max(d, .14))


@inst
def dulcimer(m, d, v, r):
    return plucked(m, r, 2.6 * 2 ** ((62 - m) / 30), .14, .12, v, harp_body, .6, .2, 2, 6, click=.12)


@inst
def spinet(m, d, v, r):
    x = plucked(m, r, 2.6 * 2 ** ((60 - m) / 36), .08, .12, .8, harp_body, .5, .1, stop=max(d, .1), click=.2)
    y = plucked(m + 12, r, 1.8, .06, .16, .8, harp_body, .5, .1, stop=max(d, .1))
    return x + .5 * y[:, :x.shape[1]]


@inst
def pizz(m, d, v, r):
    x = [plucked(m, r, .75 * 2 ** ((55 - m) / 24), .5, .3, v, cello_body if m < 55 else violin_body, .3, .7) for _ in range(3)]
    return sum(np.pad(y, ((0, 0), (N(abs(r.normal(0, .006))), 0)))[:, :x[0].shape[1]] for y in x)


@inst
def upright(m, d, v, r):
    return plucked(m, r, 2.0, .6, .22, v, bass_body, .15, .8, stop=max(d, .16), click=.05)


@inst
def lute(m, d, v, r):
    """Bright steppe lute: two courses of gut, played hard near the bridge."""
    return plucked(m, r, 1.3, .16, .1, v, tin_body, .3, .15, 2, 5, stop=max(d, .12), click=.18)


# ---------------------------------------------------------------- struck

def struck(m, parts, r, v, knock=(), ring=1.0):
    """parts: (ratio, level, decay). A softer mallet wakes fewer of the upper ones; no two blows land on the same spot."""
    n = N(min(4.0, 3.4 * ring))
    f = midi(m)
    h = 2 ** ((72 - m) / 30) * ring
    out = []
    for side in (0, 1):
        fs, a, tau = np.array([(f * q * (1 + r.uniform(-4e-4, 4e-4)), b * (v + .25) ** (.5 * (q > 1.2)) * r.uniform(.8, 1.2) / (1 + (f * q / 5500) ** 2), c * h) for q, b, c in parts]).T
        out.append(physics.ring(n, fs, a, tau, r.uniform(-.2, .2, len(fs))))
    x = np.array(out)
    if knock:
        x += modes(n, [(a, b * (.4 + v), c) for a, b, c in knock])
    return x * env(n, .001, ring)


@inst
def piano(m, d, v, r):
    """Felt piano: stiff strings in threes that beat against each other, a soft hammer, a wooden knock, a damper."""
    f, n = midi(m), N(d + .35)
    ks = np.arange(1, 40)
    B = 2.2e-4 * 2 ** ((m - 60) / 14)
    fk = f * ks * np.sqrt(1 + B * ks ** 2)
    ks, fk = ks[fk < 7500], fk[fk < 7500]
    hard = 500 + 2300 * v ** 1.6
    amp = np.abs(np.sin(np.pi * ks * .12)) * ks ** -.55 * np.exp(-fk / hard) * r.uniform(.85, 1.15, len(ks))
    ring_ = 3.2 * 2 ** ((55 - m) / 20) / (1 + fk / 1400)
    x = np.zeros((2, n))
    for c, g, slow in ((-.55, .5, .28), (.0, .5, .28), (.75, .33, 1.0)):
        for ch in (0, 1):
            x[ch] += physics.ring(n, fk * 2 ** ((c + r.uniform(-.2, .2)) / 1200), amp * g * (1 + (.25 if ch else -.25) * np.sin(ks * 1.7 + m)), ring_ * slow, r.uniform(-.3, .3, len(ks)))
    felt = norm(hiss(n, 150, 700 + 900 * v, r)) * dec(n, .012) + .6 * modes(n, [(96, 1, .05), (171, .7, .035), (285, .4, .02)])
    x += .1 * (.5 + v) * np.abs(x).max() * felt
    t = T(n)
    return x * np.where(t < d, 1, np.exp(-(t - d) / .07)) * env(n, .0015, .05)


@inst
def musicbox(m, d, v, r):
    return struck(m, ((1, 1, .75), (2.003, .1, .35), (3.02, .2, .2), (6.27, .16, .06)), r, v, ((2600, .05, .006), (900, .06, .008), (180, .05, .02)))


@inst
def kalimba(m, d, v, r):
    return struck(m, ((1, 1, .42), (2.0, .1, .2), (5.42, .16, .05), (.5, .08, .05)), r, v, ((420, .14, .018), (1100, .06, .008)), .8)


@inst
def toypiano(m, d, v, r):
    return struck(m, ((1, 1, .3), (2.01, .3, .16), (3.9, .2, .08), (6.1, .22, .04)), r, v, ((300, .25, .02), (1250, .12, .01)), .7)


@inst
def marimba(m, d, v, r):
    return struck(m, ((1, 1, .26), (3.93, .22, .07), (9.2, .1, .02)), r, v, ((230, .15, .015), (700, .06, .008)), .7)


@inst
def glock(m, d, v, r):
    return struck(m, ((1, 1, .7), (2.76, .25, .16), (5.4, .1, .06)), r, v)


@inst
def celesta(m, d, v, r):
    return struck(m, ((1, 1, .6), (2, .16, .35), (3, .06, .2), (4.1, .08, .09)), r, v, ((500, .06, .012),))


@inst
def handbell(m, d, v, r):
    return struck(m, ((1, 1, .8), (2.0, .2, .45), (3.0, .42, .25), (4.2, .12, .1), (5.4, .08, .06)), r, v)


@inst
def streetbell(m, d, v, r):
    return struck(m - 12, ((1, .55, 1.1), (2.004, .6, .8), (2.38, .5, .6), (3, .3, .42), (4, .8, .5), (4.02, .4, .45), (5.04, .25, .25), (6.02, .3, .2), (8.34, .2, .12), (10.86, .1, .07)), r, v, (), 1.2)


@inst
def callbell(m, d, v, r):
    """Servants' bell on a spring."""
    return struck(m, ((1, 1, .45), (2.4, .4, .22), (3.1, .2, .12), (4.6, .15, .06)), r, v)


@inst
def clockbell(m, d, v, r):
    return struck(m, ((.5, .2, .9), (1, 1, .7), (1.5, .12, .3), (2.02, .4, .35), (2.9, .2, .15)), r, v, ((700, .15, .01),), 1.1)


@inst
def engine(m, d, v, r):
    """The boiler under the museum: a low pulse that opens and shuts."""
    n = N(d + .06)
    f0 = np.full(n, midi(m))
    b = 180 + (300 + 1500 * v) * np.exp(-T(n) / .09)
    return spread([pulse(f0 * 2 ** (c / 1200), b, r.random()) for c in (-7, 0, 7)], .4) * env(n, .004, .05) * (.55 + .45 * np.exp(-T(n) / .15))


# ---------------------------------------------------------------- drums: skin, shell, stick and room are separate layers

SKIN = ((1, 1, 1), (1.594, .5, .55), (2.136, .32, .4), (2.296, .22, .35), (2.653, .2, .3), (3.156, .12, .2), (3.5, .1, .16))


def skin(r, v, f, tau, n=.9, bend=.35, stick=.4, lo=300, hi=3500, shell=0.0):
    n = N(n)
    b = modes(n, [(f * a * r.uniform(.995, 1.005), g * r.uniform(.6, 1.3) * (1 if a == 1 else .4 + v), tau * c) for a, g, c in SKIN], bend * (.4 + .8 * v), .022)
    x = norm(b) + stick * (.3 + v) * norm(hiss(n, lo, hi * (.5 + .7 * v), r)) * dec(n, .007)
    return x + shell * modes(n, [(f * 3.7, 1, .04), (f * 5.3, .6, .025)]) if shell else x


def ensemble(r, k, one):
    """k players who nearly agree, across the stage."""
    return spread([np.pad(norm(one()) * r.uniform(.7, 1), (N(abs(r.normal(0, .006))), 0)) for _ in range(k)], .8)


def metal(r, d, tau, lo, hi, v, count=46):
    """Cymbal: a crowd of clashing partials plus a wash that darkens."""
    n = N(d)
    out = []
    for _ in range(2):
        f = np.exp(r.uniform(np.log(lo), np.log(hi), count))
        out.append(.7 * norm(physics.ring(n, f, (f / lo) ** -.35 * r.uniform(.3, 1, count), tau * (lo / f) ** .45 * r.uniform(.6, 1.4, count), r.uniform(0, 6, count)))
                   + norm(noise(n, lambda g, t: 1 / (1 + (lo * 1.2 / np.maximum(g, 1)) ** 3) / (1 + (g / (1500 + hi * np.exp(-t / tau))) ** 3), r)) * dec(n, tau * .55))
    return np.array(out) * env(n, .003, .3)


DRUMS = {
    "dum": lambda r, v: skin(r, v, 86, .13, .6, .3, .25, 200, 1800, .1), "tek": lambda r, v: skin(r, v, 330, .035, .25, .1, .7, 900, 5000),
    "frame": lambda r, v: skin(r, v, 68, .2, .8, .25, .2, 200, 1500), "hide": lambda r, v: skin(r, v, 55, .26, 1.0, .3, .3, 150, 1600, .1),
    "taiko": lambda r, v: ensemble(r, 3, lambda: sat(skin(r, v, 58 * r.uniform(.96, 1.05), .3, 1.3, .45, .55, 250, 2600, .15), 1.4 + v)),
    "tom": lambda r, v: ensemble(r, 2, lambda: skin(r, v, 98 * r.uniform(.97, 1.04), .2, .9, .4, .5, 300, 3000, .15)),
    "bassdrum": lambda r, v: skin(r, v, 44, .42, 1.6, .5, .12, 100, 900), "kick": lambda r, v: sat(skin(r, v, 52, .16, .5, 1.6, .5, 700, 3500), 1.8),
    "heart": lambda r, v: mix(.7, (0, thump(48, .32, r, 0, .8)), (.25, thump(43, .32, r, 0, .8), .65)),
    "snare": lambda r, v: spread([norm(modes(N(.4), [(188 * r.uniform(.99, 1.01), 1, .05), (331, .6, .03), (447, .3, .02)], .4, .01)) + (.5 + .5 * v) * norm(noise(N(.4), lambda f, t: 1 / (1 + (900 / np.maximum(f, 1)) ** 3) / (1 + (f / 5200) ** 4), r)) * dec(N(.4), .05 + .04 * v) for _ in range(2)], .5),
    "field": lambda r, v: ensemble(r, 3, lambda: norm(modes(N(.4), [(150, 1, .06), (262, .6, .035)], .4, .01)) + .8 * norm(hiss(N(.4), 700, 4600, r)) * dec(N(.4), .07)),
    "shaker": lambda r, v: norm(hiss(N(.1), 2800, 7000, r)) * np.hanning(N(.1)) ** 1.5, "rim": lambda r, v: modes(N(.12), [(1450 * r.uniform(.97, 1.03), 1, .012), (760, .8, .015), (2600, .3, .006)]),
    "clap": lambda r, v: spread([mix(.3, *[(abs(r.normal(0, .012)), norm(band(N(.2), r.uniform(900, 1500), 900, r)) * dec(N(.2), .022), r.uniform(.4, 1)) for _ in range(4)]) for _ in range(3)], .8),
    "jingle": lambda r, v: spread([mix(.5, *[(r.uniform(0, .05), modes(N(.35), [(r.uniform(2300, 4800), 1, .08)]), r.uniform(.3, 1)) for _ in range(5)]) for _ in range(2)], .7),
    "tap": lambda r, v: hit_wood(int(r.integers(3)), r), "tink": lambda r, v: modes(N(.5), [(1180 * r.uniform(.99, 1.01), 1, .07), (2360, .4, .035), (3300, .2, .015)]),
    "saw": lambda r, v: norm(noise(N(.3), lambda f, t: bell(f, 1500 + 1600 * t, 1300), r) * (1 + .8 * np.sin(TAU * 62 * T(N(.3))))) * curve(N(.3), (0, 0), (.3, 1), (1, 0)),
    "plane": lambda r, v: norm(noise(N(.4), lambda f, t: bell(f, 2200 - 1500 * t, 1500), r)) * curve(N(.4), (0, 0), (.2, 1), (1, 0)),
    "anvil": lambda r, v: spread([modes(N(1.4), [(q * r.uniform(.997, 1.003), a, t * (.6 + .6 * v)) for q, a, t in ((742, 1, .28), (746, .5, .25), (1470, .45, .16), (2040, .3, .1), (3120, .15, .05))]) + .3 * thump(150, 1.4, r, .8) for _ in range(2)], .5),
    "clank": lambda r, v: clang(r.choice([260, 310, 235]), .5, r, .3 + .4 * v), "steam": lambda r, v: norm(noise(N(.5), lambda f, t: bell(f, 2600, 2600) * (f > 600), r)) * curve(N(.5), (0, 0), (.08, 1), (.4, .4), (1, 0)),
    "piston": lambda r, v: mix(.6, (0, thump(62, .5, r, .4)), (.03, norm(hiss(N(.25), 500, 2500, r)) * dec(N(.25), .05), .3), (.0, clang(180, .4, r, .2), .15)),
    "key": lambda r, v: typewriter(int(r.integers(4)), r), "margin": lambda r, v: modes(N(.9), [(2093, 1, .25), (4200, .2, .08)]), "carriage": lambda r, v: mix(.5, *[(.022 * j, typewriter(j % 4, r), .6) for j in range(14)], (.33, lever(0, r)[:N(.17)], .6)),
    "tick": lambda r, v: clock_tick(int(r.integers(2)), r), "tock": lambda r, v: clock_tick(1 + 2 * int(r.integers(2)), r) + .5 * hit_wood(2, r)[:N(.07)],
    "cymbal": lambda r, v: metal(r, 3.2, .8, 420, 8500, v), "ride": lambda r, v: metal(r, 1.0, .3, 900, 7500, v) + .4 * modes(N(1.0), [(2350, 1, .1)]), "hat": lambda r, v: metal(r, .12, .03, 2500, 8500, v, 30),
    "swell": lambda r, v: metal(r, 2.4, 9, 500, 7000, v) * curve(N(2.4), (0, 0), (.93, 1), (1, 0)) ** 2.2,
    "gong": lambda r, v: spread([church(36, 4.5) * .6 + modes(N(4.5), [(r.uniform(60, 600), r.uniform(.1, .5), r.uniform(.4, 1.4)) for _ in range(24)]) for _ in range(2)], .7) * env(N(4.5), .02, 1.5),
    "rustle": lambda r, v: crackle(.3, r, 1500, 24), "chain": lambda r, v: mix(.6, *[(r.uniform(0, .35), clang(r.uniform(700, 1500), .18, r, .3), r.uniform(.2, .8)) for _ in range(9)]),
    "boom": lambda r, v: sat(skin(r, v, 36, .7, 2.6, 1.2, .3, 80, 700), 1.6), "pencil": lambda r, v: norm(noise(N(.16), lambda f, t: bell(f, 2300, 1700), r)) * np.hanning(N(.16)),
}


@lru_cache(None)
def _drum(name, v, k):
    x = np.asarray(DRUMS[name](np.random.default_rng([k, *name.encode()]), v), float)
    return level(x, v)


def drum(name, v=.7, k=0):
    return np.zeros(1) if DRY else _drum(name, round(v * 4) / 4 or .25, k)


# ---------------------------------------------------------------- rooms

ROOMS = dict(parlour=(.55, 5, 4500, .006), shop=(.9, 9, 4200, .01), chamber=(1.4, 14, 4500, .015), hall=(2.3, 28, 4200, .025), stage=(1.7, 24, 4800, .02), church=(4.2, 40, 3600, .03), cave=(3.4, 34, 2200, .035), sky=(5.0, 55, 5000, .045), arena=(2.0, 36, 3600, .03))


@lru_cache(None)
def room(name):
    """Stereo impulse response: thirty-odd wall reflections by mirror images, then noise that loses its treble first."""
    rt, size, dark, pre = ROOMS[name]
    r = np.random.default_rng(zlib.crc32(name.encode()))
    n = N(rt * 1.15)
    t = np.arange(n) / SR
    out = np.zeros((2, n))
    L = np.array([size, size * .7, size * .38])
    src, ear_ = L * (.5, .28, .3), L * (.46, .72, .32)
    for ix in range(-2, 3):
        for iy in range(-2, 3):
            for iz in range(-1, 2):
                o = abs(ix) + abs(iy) + abs(iz)
                if not 0 < o < 5:
                    continue
                p = np.array([2 * ((i + 1) // 2) * l + (-s if i % 2 else s) for i, l, s in zip((ix, iy, iz), L, src)]) - ear_
                far = np.sqrt((p ** 2).sum())
                g, a = .75 ** o / far * L[0] * .5, np.arctan2(p[0], abs(p[1]) + .1)
                for ch, sgn in enumerate((-1, 1)):
                    i = N(far / 343 + sgn * -.0003 * np.sin(a))
                    w = N(.0002 * (1 + o))
                    if i + w < n:
                        out[ch, i:i + w] += g * (1 + sgn * .7 * np.sin(a)) / 2 * np.hanning(w + 2)[1:-1] * 3 / w
    e_ = np.sqrt((out ** 2).sum())
    out /= e_
    late = np.array([noise(n, lambda f, tt: 10 ** (-3 * tt / (rt * (.35 + .65 / (1 + (f / dark) ** 1.5)) * (1.12 if size > 12 else 1))) / np.sqrt(1 + (f / (dark * 1.6)) ** 2) * (f > 70), r) for _ in range(2)])
    late *= np.clip((t - pre) / (pre * 2), 0, 1)
    late /= np.sqrt((late ** 2).sum())
    out = .55 * out + late
    out *= env(n, .0001, rt * .2)
    return out / np.sqrt((out ** 2).sum() / 2)


# ---------------------------------------------------------------- score

QUAL = {"": (0, 4, 7), "m": (0, 3, 7), "5": (0, 7, 12), "7": (0, 4, 7, 10), "m7": (0, 3, 7, 10), "maj7": (0, 4, 7, 11), "6": (0, 4, 7, 9), "m6": (0, 3, 7, 9), "sus4": (0, 5, 7), "sus2": (0, 2, 7), "7sus4": (0, 5, 7, 10),
        "add9": (0, 4, 7, 14), "madd9": (0, 3, 7, 14), "m9": (0, 3, 7, 10, 14), "dim": (0, 3, 6), "m7b5": (0, 3, 6, 10), "dim7": (0, 3, 6, 9), "aug": (0, 4, 8)}


class Song:
    """All writing wraps around the end, so the loop point is seamless by construction."""

    def __init__(self, bpm, bars, beats=4, key=0, swing=.5, slow=(), human=.007, room="hall", force=.6):
        """slow: (bar, factor) points between which the tempo bends. force: how hard everybody plays, 0 to 1."""
        self.bars, self.beats, self.key, self.swing, self.human, self.room, self.force = bars, beats, key, swing, human, room, force
        B = int(round(bars * beats))
        f = np.interp(np.arange(B), [b * beats for b, _ in slow], [v for _, v in slow]) if slow else np.ones(B)
        self.at = np.concatenate([[0], np.cumsum(f * 60 / bpm)])
        self.n = next_fast_len(N(self.at[-1]), real=True)  # the transforms in render() like round numbers
        self.at *= self.n / SR / self.at[-1]
        self.sec = self.at[-1]
        self.dry = np.zeros((2, 1 if DRY else self.n), np.float32)
        self.wet = np.zeros_like(self.dry)
        self.rng = np.random.default_rng(int(bars * bpm))
        self.notes, self.take, self.sag = [], {}, {}

    def t(self, beat):
        b = np.floor(beat)
        f = beat - b
        f = f * 2 * self.swing if f < .5 else self.swing + (f - .5) * 2 * (1 - self.swing)
        B = len(self.at) - 1
        turn, b = divmod(b + f, B)
        return turn * self.sec + float(np.interp(b, np.arange(B + 1), self.at))

    def feel(self, who, beat):
        """Every player hurries and drags on an own slow curve; nobody jumps from note to note."""
        if who not in self.sag:
            r = np.random.default_rng(zlib.crc32(who.encode()))
            self.sag[who] = r.standard_normal(int(len(self.at) / 4) + 8)
        return self.human * (float(np.interp(beat / 4 % len(self.sag[who]), np.arange(len(self.sag[who])), self.sag[who])) + .35 * self.rng.standard_normal())

    def k(self, who, m=0):
        """Round robin over four takes."""
        self.take[who, m] = self.take.get((who, m), -1) + 1
        return self.take[who, m] % 4

    def add(self, beat, x, vol=.5, pan=0.0, rev=.2, exact=False, who="x"):
        if DRY:
            return
        i = N(self.t(beat) + (0 if exact else self.feel(who, beat)))
        a = (pan + 1) * np.pi / 4
        gains = (np.cos(a) * 1.414, np.sin(a) * 1.414) if x.ndim > 1 else (np.cos(a), np.sin(a))
        i %= self.n
        m = min(x.shape[-1], self.n)
        for ch, g in enumerate(gains):
            y = (x[ch] if x.ndim > 1 else x)[:m] * np.float32(vol * g)
            k = min(m, self.n - i)
            for part, at in ((y[:k], i), (y[k:], 0)):
                self.dry[ch, at:at + len(part)] += part
                self.wet[ch, at:at + len(part)] += part * np.float32(rev)

    def bed(self, x, vol, rev=.2):
        """A signal as long as the piece."""
        if not DRY:
            for ch, sh in enumerate((0, N(.37))):
                y = np.roll(x, sh) * vol * .1 / np.sqrt((x ** 2).mean())
                self.dry[ch] += y.astype(np.float32)
                self.wet[ch] += (y * rev).astype(np.float32)

    def note(self, beat, d, m, fn, vol, pan, rev, v=None, tag="line", legato=.97):
        m += self.key
        self.notes.append((beat, d, m, fn.__name__, tag))
        sec = round((self.t(beat + d) - self.t(beat)) * legato, 2)
        self.add(beat, fn(m, max(sec, .05), self.force if v is None else v, self.k(fn.__name__, m)), vol, pan, rev, who=fn.__name__ + tag)

    def line(self, bar, text, fn, vol=.5, pan=0.0, rev=.25, up=0, legato=.97, dyn=(1, 1), force=None, tag="line"):
        """'G4:1 | E5:2 D5:1 | r:3'. A length holds until the next one is given. '|' must fall on a bar line. '*' adds a grace note, '!' an accent, ',' a breath. Before the first '|' stands a pickup if it is short."""
        toks = text.split()
        first = toks[:toks.index("|")] if "|" in toks else []
        d, lead = 1.0, 0.0
        for k in first:
            d = float(k.split(":")[1]) if ":" in k else d
            lead += d
        beat = bar * self.beats - (lead if lead < self.beats - 1e-6 else 0)
        notes, d = [], 1.0
        for k in toks:
            if k == "|":
                assert abs((beat + 1e-6) % self.beats) < 1e-4, f"bar line at beat {beat % self.beats} of bar {beat // self.beats}: {text}"
                continue
            nm, _, dd = k.partition(":")
            d = float(dd) if dd else d
            if nm != "r":
                notes.append((beat, d, pitch(nm.strip("*!,")) + up, nm))
            beat += d
        assert abs((beat + 1e-6) % self.beats) < 1e-4 or lead < self.beats, f"ends off the bar: {text}"
        base = self.force if force is None else force
        vol *= 1.12
        out = []
        for i, (b, d, m, nm) in enumerate(notes):
            u = i / max(1, len(notes) - 1)
            hi = (m - min(q[2] for q in notes)) / max(1, max(q[2] for q in notes) - min(q[2] for q in notes))
            on = 1.07 if b % self.beats < 1e-6 else .97 if b % 1 < 1e-6 else .9
            g = (dyn[0] + (dyn[1] - dyn[0]) * u) * on * (.94 + .12 * hi) * (1.25 if "!" in nm else 1) * self.rng.uniform(.95, 1.05)
            out.append((b, d, m, nm, g))
        group = []
        for i, (b, d, m, nm, g) in enumerate(out):
            v = float(np.clip(base * g ** 1.5, .12, 1))
            if "*" in nm:
                self.add(b - .11, fn(m + self.key + 2, .06, v * .8, self.k(fn.__name__, m)), vol * g * .5, pan, rev, who=fn.__name__ + tag)
            if not fn.phrase:
                self.note(b, d, m, fn, vol * g, pan, rev, v, tag, legato)
                continue
            self.notes.append((b, d, m + self.key, fn.__name__, tag))
            if group and abs(group[-1][0] + group[-1][1] - b) > 1e-6:
                self.breath(group, fn, vol, pan, rev, legato, tag)
                group = []
            group.append((b, d, m + self.key, g, v))
            if "," in nm:
                self.breath(group, fn, vol, pan, rev, legato, tag)
                group = []
        if group:
            self.breath(group, fn, vol, pan, rev, legato, tag)

    def breath(self, group, fn, vol, pan, rev, legato, tag):
        """One phrase in one breath: pitch glides, the bow never leaves the string."""
        if DRY:
            return
        t0 = self.t(group[0][0])
        top = max(g for *_, g, _ in group)
        notes = []
        for i, (b, d, m, g, v) in enumerate(group):
            a, z = self.t(b) - t0, self.t(b + d) - t0
            a += self.rng.normal(0, self.human * .5) if i else 0
            notes.append([round(a, 3), z, m, round(float(np.clip(v * (.35 + .65 * g / top), .08, 1)), 2)])
        for p, q in zip(notes, notes[1:]):
            p[1] = q[0]
        notes = tuple((a, round((z - a) * (legato if i == len(notes) - 1 else 1), 3), m, v) for i, (a, z, m, v) in enumerate(notes))
        self.add(group[0][0], fn.phrase(notes, self.k(fn.__name__, "phrase")), vol * top, pan, rev, who=fn.__name__ + tag)

    def prog(self, bar, text):
        """'Am | F,G | C/E | -' to (beat, length, root, intervals, bass)."""
        out = []
        for i, b in enumerate(text.split("|")):
            cs = b.strip().split(",")
            for j, c in enumerate(cs):
                at, d = (bar + i + j / len(cs)) * self.beats, self.beats / len(cs)
                if c == "-":
                    a = out.pop()
                    out.append((a[0], a[1] + d, *a[2:]))
                    continue
                m = re.fullmatch(r"([A-G][#b]?)([^/]*)(?:/([A-G][#b]?))?", c)
                root = pitch(m[1] + "0") % 12
                out.append((at, d, root, QUAL[m[2]], pitch((m[3] or m[1]) + "0") % 12))
        return out

    def fig(self, prog, fn, lo, pat, vol=.35, pan=0.0, rev=.2, legato=.97, tag="fig", dyn=(1, 1), force=None):
        """Repeats a figure over each chord. R bass, 3 5 7 9 chord notes above it, 8 octave, ^ an octave up, _ an octave down, r rest, ! accent."""
        steps = [(s, float(d)) for s, d in (k.split(":") for k in pat.split())]
        base_f = self.force if force is None else force
        for j, (at, d, root, q, bs) in enumerate(prog):
            low = (bs - lo) % 12 + lo
            base = low + (root - low) % 12
            g = dyn[0] + (dyn[1] - dyn[0]) * j / max(1, len(prog) - 1)
            b, i = 0.0, 0
            while b < d - 1e-6:
                s, ln = steps[i % len(steps)]
                ln = min(ln, d - b)
                if s != "r":
                    c = s.rstrip("^_!")
                    m = {"R": low, "3": base + q[1], "5": base + q[2], "7": base + (q[3] if len(q) > 3 and q[3] < 12 else 12), "8": base + 12, "9": base + (q[-1] if q[-1] > 12 else 12)}[c]
                    h = (1.1 if b == 0 else .92) * (1.25 if "!" in s else 1) * self.rng.uniform(.92, 1.07)
                    self.note(at + b, ln, m + 12 * s.count("^") - 12 * s.count("_"), fn, vol * g * h, pan, rev, float(np.clip(base_f * h * g, .1, 1)), tag, legato)
                b, i = b + ln, i + 1

    def pad(self, prog, fn, lo, vol=.15, pan=.45, rev=.4, voices=4, pat=None, legato=1.0, tag="pad", dyn=(1, 1), force=None):
        """Chords in close position, each as near as possible to the one before. Voices that stay where they are play on."""
        prev, vs, gs = None, [], []
        for j, (at, d, root, q, _) in enumerate(prog):
            pcs = sorted({(root + i) % 12 for i in q})
            if len(pcs) > voices and (root + 7) % 12 in pcs:
                pcs.remove((root + 7) % 12)
            pcs = pcs[:voices]
            opts = [sorted((p - s) % 12 + s for p in pcs) for s in range(lo - 4, lo + 6)]
            v = prev = min(opts, key=lambda v: abs(v[0] - lo) * .4 + (sum(abs(a - b) for a, b in zip(v, prev)) if prev else 0))
            vs.append(v)
            gs.append(dyn[0] + (dyn[1] - dyn[0]) * j / max(1, len(prog) - 1))
        base_f = self.force * .85 if force is None else force
        if pat:
            steps = [(k.split(":")[0], float(k.split(":")[1])) for k in pat.split()]
            for (at, d, *_), v, g in zip(prog, vs, gs):
                b, i = 0.0, 0
                while b < d - 1e-6:
                    s, ln = steps[i % len(steps)]
                    if s != "r":
                        h = self.rng.uniform(.9, 1.08) * (1.25 if "!" in s else 1)
                        for k, m in enumerate(v):
                            self.note(at + b + (.02 * k if s[0] == "s" else 0), min(ln, d - b), m, fn, vol * g * h, pan * (2 * k / max(1, len(v) - 1) - 1), rev, float(np.clip(base_f * h * g, .1, 1)), tag, legato)
                    b, i = b + ln, i + 1
            return
        for k in range(max(map(len, vs))):
            run = None
            for (at, d, *_), v, g in [*zip(prog, vs, gs), ((None, 0), None, 0)]:
                m = v[k] if v and k < len(v) else None
                if run and m == run[2] and abs(run[0] + run[1] - at) < 1e-6:
                    run[1] += d
                    run[3] = max(run[3], g)
                    continue
                if run:
                    self.note(run[0], run[1], run[2], fn, vol * run[3], pan * (2 * k / max(1, len(vs[0]) - 1) - 1), rev, float(np.clip(base_f * run[3], .1, 1)), tag, legato)
                run = [at, d, m, g] if m is not None else None

    def hits(self, bars, name, steps, vol=.4, pan=0.0, rev=.15, span=1, dyn=(1, 1)):
        """One character per step, spread over `span` bars. X accent, x normal, o ghost."""
        steps = steps.replace(" ", "")
        bars = list(bars)[::span]
        for j, b in enumerate(bars):
            g = dyn[0] + (dyn[1] - dyn[0]) * j / max(1, len(bars) - 1)
            for i, c in enumerate(steps):
                if c != ".":
                    v = {"x": .7, "X": 1, "o": .34}[c] * self.rng.uniform(.88, 1.08) * g
                    self.add((b + i * span / len(steps)) * self.beats, drum(name, min(1, v), self.k(name)), vol * v, pan, rev, who="drums")

    def match(self, x, f):
        """Mastering: half-way towards one curve that all pieces share, level to 180 Hz, then falling 5 dB per octave."""
        w = 8192
        s = np.zeros(w // 2 + 1)
        for i in range(0, self.n - w, w * 2):
            s += (np.abs(np.fft.rfft(x[:, i:i + w] * np.hanning(w))) ** 2).sum(axis=0)
        g = np.fft.rfftfreq(w, 1 / SR)
        c = np.geomspace(35, 15000, 40)
        db = np.array([10 * np.log10((s * np.exp(-(np.log2(np.maximum(g, 1) / q) / .35) ** 2)).sum() / np.exp(-(np.log2(np.maximum(g, 1) / q) / .35) ** 2).sum() + 1e-20) for q in c])
        want = np.where(c < 60, -5 * np.log2(60 / c), 0) - 5 * np.log2(np.maximum(c / 180, 1)) - 4 * np.log2(np.maximum(c / 6000, 1))
        mid = (c > 200) & (c < 2500)
        fix = np.clip(.7 * (want - db - (want - db)[mid].mean()), -6, 9)
        return (10 ** (np.interp(np.log(np.maximum(f, 1)), np.log(c), fix) / 20)).astype(np.float32)

    def render(self, wet=1.0):
        """Room, tone, glue, width."""
        n = self.n
        f = np.fft.rfftfreq(n, 1 / SR).astype(np.float32)  # single precision all the way: a piece is seven million samples
        eq = (f ** 4 / (f ** 4 + 30 ** 4)) * (1 - .28 * bell(f, 280, 260)) * (1 - .2 * bell(f, 3600, 2200)) * (1 + .12 * bell(f, 9500, 6000)) / (1 + (f / 13500) ** 6)
        out = np.empty((2, n), np.float32)
        for c in (0, 1):
            z = rfft(self.wet[c]) * rfft(room(self.room)[c].astype(np.float32), n) * (wet * f ** 2 / (f ** 2 + 110 ** 2)) + rfft(self.dry[c])
            out[c] = irfft(z * eq, n)
        del z
        self.dry = self.wet = None
        for c in (0, 1):
            out[c] = irfft(rfft(out[c]) * self.match(out, f), n)
        # Bus compressor on a 128-sample grid, blind to deep bass so that drums do not pump the strings.
        x = irfft(rfft(out.mean(axis=0)) * (f ** 2 / (f ** 2 + 90 ** 2)), n)
        h = 128
        k = n // h
        lv = 10 * np.log10((x[:k * h].reshape(k, h) ** 2).mean(axis=1) + 1e-9)
        mid = 10 * np.log10((x ** 2).mean() + 1e-9)
        g = physics.squeeze(lv, mid + 1.5, 2.2, 1 - np.exp(-h / (.012 * SR)), 1 - np.exp(-h / (.22 * SR)))
        out *= 10 ** (np.interp(np.arange(n), (np.arange(k) + .5) * h, g, period=n).astype(np.float32) / 20)
        # Slow hand on the fader: quiet sections stay quiet, but not lost under the game.
        p = irfft(rfft((out ** 2).mean(axis=0)) * np.exp(-(f / .25) ** 2), n).clip(1e-10)
        out *= (np.sqrt((out ** 2).mean()) / (np.sqrt(p) + .25 * np.sqrt(p.mean()))) ** .22
        m, s = (out[0] + out[1]) / 2, (out[0] - out[1]) / 2
        s = irfft(rfft(s) * (f ** 2 / (f ** 2 + 160 ** 2)) * 1.1, n)
        x = np.array([m + s, m - s])
        a = np.quantile(np.abs(x), .999)
        x = np.tanh(x / a * .55) * a / .55
        return x - x.mean(axis=1, keepdims=True)


MUSIC = {}


def piece(what, db=-22):
    def deco(fn):
        MUSIC["music." + fn.__name__] = dict(fn=fn, what=what, db=db)
        return fn
    return deco


def score(name):
    global DRY
    DRY = True
    try:
        return MUSIC[name]["fn"]()
    finally:
        DRY = False


SIX = ([9, -2, -5, 2, 3], [8, -1, -6, 3, 3])


def hum_rule():
    """Every piece quotes six notes of the hum in one voice, and only the last ending plays the seventh."""
    bad = []
    for name in MUSIC:
        by = {}
        for b, d, m, who, tag in sorted(score(name).notes):
            if tag == "line":
                by.setdefault(who, []).append(m)
        steps = [[b - a for a, b in zip(w, w[1:])] for ms in by.values() for w in (ms[i:i + 7] for i in range(len(ms) - 5))]
        if not any(w[:5] in SIX for w in steps):
            bad.append(f"{name}: does not quote the main theme")
        full = any(w == six + [last] for w in steps for six, last in zip(SIX, (-2, -1)))
        if full != (name == "music.ending_complete"):
            bad.append(f"{name}: the hum is {'complete' if full else 'missing its last note'}")
    return bad


def clashes(s, least=.45):
    """Semitones held against each other for longer than `least` seconds, melody against anything."""
    out = []
    spb = s.sec / (s.bars * s.beats)
    for i, (b, d, m, fn, tag) in enumerate(s.notes):
        if tag != "line":
            continue
        for b2, d2, m2, fn2, tag2 in s.notes:
            over = (min(b + d, b2 + d2) - max(b, b2)) * spb
            if over > least and abs(m - m2) % 12 in (1, 11) and (tag2 != "line" or fn < fn2):
                out.append(f"bar {b / s.beats:6.2f} {fn} {m - s.key} against {fn2} {m2 - s.key} for {over:.1f} s")
    return out
