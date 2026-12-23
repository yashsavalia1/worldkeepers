"""Building blocks for every Worldkeepers sound: oscillators, noise, struck bodies, voices, room, loudness."""
import re
import zlib

import numpy as np

SR = 44100
TAU = 2 * np.pi


def N(d):
    return int(round(d * SR))


def T(n):
    return np.arange(n) / SR


def seed(s):
    return np.random.default_rng(zlib.crc32(s.encode()))


def curve(n, *pts, log=False):
    """Breakpoints as (fraction of length, value)."""
    x, y = zip(*pts)
    y = np.log(y) if log else np.asarray(y, float)
    c = np.interp(np.linspace(0, 1, n), x, y)
    return np.exp(c) if log else c


def env(n, a=.005, r=.03):
    t = np.arange(n)
    e = np.clip(np.minimum(t / max(1, a * SR), (n - 1 - t) / max(1, r * SR)), 0, 1)
    return np.sin(e * np.pi / 2) ** 2


def dec(n, tau):
    return np.exp(-T(n) / tau)


def wobble(n, rate, rng):
    """Smooth random curve, roughly unit variance."""
    p = rng.standard_normal(int(n / SR * rate) + 4)
    x = np.arange(n) / SR * rate
    i = x.astype(int)
    f = (1 - np.cos((x - i) * np.pi)) / 2
    return p[i] * (1 - f) + p[i + 1] * f


def vib(n, rate, depth, delay=0.0, phase=0.0):
    t = T(n)
    return 2 ** (depth / 12 * np.sin(TAU * rate * t + phase) * np.clip((t - delay) / .25, 0, 1))


def bell(f, c, bw):
    return 1 / (1 + ((f - c) / (bw / 2)) ** 2)


def formants(fs):
    return lambda f: sum(g * bell(f, c, bw) for c, bw, g in fs) + .015


def tone(f0, amp, fmax=14000, kmax=90):
    """Additive tone, exact but slow: for spectra that move. amp(k, freq) gives the level of a harmonic."""
    ph = TAU * np.cumsum(f0) / SR
    out = np.zeros(len(f0))
    lo = f0.min()
    for k in range(1, kmax + 1):
        if k * lo > fmax:
            break
        fk = k * f0
        out += amp(k, fk) * np.clip((fmax * 1.1 - fk) / (fmax * .1), 0, 1) * np.sin(k * ph)
    return out


def voice(f0, fs, tilt=1.0, fmax=11000, kmax=90):
    h = formants(fs)
    return tone(f0, lambda k, f: k ** -tilt * h(f), fmax, kmax)


def wave(f0, amp, soft=None, b=None, fmax=11000, p0=0.0):
    """Same as tone, from a table: fast, for spectra that stand still. With `soft` and `b` it fades between two of them."""
    f = float(np.median(f0))
    k = np.arange(1, max(2, min(200, int(fmax / f) + 1)))
    ph = np.random.default_rng(3).uniform(0, TAU, 200)[:len(k)]
    pos = (np.cumsum(f0) / SR + p0) % 1 * 4096
    i = pos.astype(int)
    q = pos - i

    def read(a):
        s = np.zeros(2049, complex)
        s[k] = a(k, k * f) * np.clip((fmax - k * f) / (fmax * .15), 0, 1) * np.exp(1j * ph)
        if not s.any():
            s[1] = 1
        t = np.fft.irfft(s, 4096) * 2048
        t = np.append(t, t[0])
        return t[i] * (1 - q) + t[np.minimum(i + 1, 4096)] * q
    x = read(amp)
    return x if soft is None else x * b + read(soft) * (1 - b)


def noise(n, shape, rng):
    """White noise through a time-varying magnitude response shape(f, t)."""
    w, h = 1024, 256
    win = np.hanning(w + 1)[:-1]
    frames = n // h + 5
    x = rng.standard_normal(frames * h + w)
    f = np.fft.rfftfreq(w, 1 / SR)[None, :]
    t = np.clip((np.arange(frames)[:, None] * h - w / 2) / SR, 0, n / SR)
    seg = np.lib.stride_tricks.sliding_window_view(x, w)[::h][:frames] * win
    seg = np.fft.irfft(np.fft.rfft(seg) * shape(f, t), w) * win
    out = np.zeros(frames * h + w)
    for i in range(frames):
        out[i * h:i * h + w] += seg[i]
    return out[w:w + n] / 1.5


def band(n, c, bw, rng):
    return noise(n, lambda f, t: bell(f, c, bw), rng)


def hiss(n, lo, hi, rng):
    return noise(n, lambda f, t: 1 / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4), rng)


def loop_noise(n, shape, rng):
    """Steady noise whose end runs into its start. shape(f)."""
    f = np.fft.rfftfreq(n, 1 / SR)
    return norm(np.fft.irfft(np.fft.rfft(rng.standard_normal(n)) * shape(f), n))


def loop_wob(n, cycles, rng, depth=1.0):
    """Slow random curve around 0 that is periodic over n samples."""
    p = rng.standard_normal(cycles)
    x = np.arange(n) / n * cycles
    i = x.astype(int) % cycles
    f = (1 - np.cos((x % 1) * np.pi)) / 2
    return depth * (p[i] * (1 - f) + p[(i + 1) % cycles] * f)


def modes(n, ms, bend=0.0, bt=.02):
    """Struck body: (freq, level, decay seconds), optionally starting bent up by `bend`."""
    t = T(n)
    sweep = t + bend * bt * (1 - np.exp(-t / bt))
    return sum(a * np.exp(-t / d) * np.sin(TAU * f * sweep) for f, a, d in ms if f < 16000)


def sat(x, drive=2.0):
    return np.tanh(x / (np.abs(x).max() + 1e-9) * drive)


def norm(x, p=1.0):
    return x * p / (np.abs(x).max() + 1e-9)


def mix(d, *parts):
    """parts: (seconds, signal[, gain])."""
    out = np.zeros(N(d))
    for at, x, *g in parts:
        i = N(at)
        m = min(len(x), len(out) - i)
        if m > 0:
            out[i:i + m] += x[:m] * (g[0] if g else 1)
    return out


def r_time(k):
    return .006 + .011 * k ** 1.15


def impulse(size, rng, dark=5000):
    n = N(size * 1.6)
    ir = noise(n, lambda f, t: 1 / (1 + (f / (dark * np.exp(-t / size) + 400)) ** 2) * (f > 120), rng) * dec(n, size / 3.5)
    ir *= curve(n, (0, 0), (.01, 1), (1, 1))
    ir /= np.sqrt((ir ** 2).sum())
    for k in range(9):  # the first walls, before the cloud
        i, w = N(size * r_time(k) * rng.uniform(.9, 1.1)), 5 + 3 * k
        if i + w < n:
            ir[i:i + w] += .34 * .8 ** k * rng.choice([-1, 1]) * np.hanning(w + 2)[1:-1] * 2.5 / np.sqrt(w)
    return ir / np.sqrt((ir ** 2).sum())


def reverb(x, size, wet, rng, tail=None):
    ir = impulse(size, rng)
    n = len(x) + N(size if tail is None else tail)
    m = n + len(ir)
    w = np.fft.irfft(np.fft.rfft(x, m) * np.fft.rfft(ir, m), m)[:n]
    return np.pad(x, (0, n - len(x))) + wet * w


def highpass(x, fc=28, circular=False):
    pad = 0 if circular else SR // 2
    y = np.pad(x, (pad, pad)) if pad else x
    f = np.fft.rfftfreq(len(y), 1 / SR)
    y = np.fft.irfft(np.fft.rfft(y) * (f ** 4 / (f ** 4 + fc ** 4)), len(y))
    return y[pad:pad + len(x)]


# ---------------------------------------------------------------- loudness

def ear(x):
    """Approximate K weighting, with less credit for bass that small speakers do not play."""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(np.fft.rfft(x) * (f ** 2 / (f ** 2 + 70 ** 2)) * (1 + .585 * f ** 2 / (f ** 2 + 1700 ** 2)), len(x))


def rms_max(x, win=.08):
    """Loudest stretch of `win` seconds, as RMS."""
    w = min(N(win), len(x))
    c = np.concatenate([[0], np.cumsum(np.asarray(x, float) ** 2)])
    return np.sqrt(max((c[w:] - c[:-w]).max(), 1e-18) / w)


def loud(x, win=.1):
    """dB of the loudest 100 ms as the ear hears it."""
    return 20 * np.log10(rms_max(ear(np.pad(x, 2000)), win))


def lufs(x):
    """Integrated loudness of (channels, samples) with the usual gates."""
    p = sum(ear(c) ** 2 for c in x)
    c = np.concatenate([[0], np.cumsum(p)])
    w, h = N(.4), N(.1)
    s = np.arange(0, len(p) - w, h)
    e = (c[s + w] - c[s]) / w + 1e-12
    e = e[e > 1e-7]
    e = e[e > .1 * e.mean()]
    return -.691 + 10 * np.log10(e.mean())


# ---------------------------------------------------------------- notes

NOTE = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}


def midi(m):
    return 440 * 2 ** ((m - 69) / 12)


def pitch(s):
    m = re.fullmatch(r"([A-G])([#b]?)(-?\d)", s)
    return 12 * (int(m[3]) + 1) + NOTE[m[1]] + {"#": 1, "b": -1, "": 0}[m[2]]


# The hum: seven notes, at rest only on the last.
HUM = [pitch(s) for s in "G4 E5 D5 A4 B4 D5 C5".split()]


# ---------------------------------------------------------------- voices

VOW = dict(a=(800, 1250, 2600), e=(520, 1850, 2600), i=(300, 2300, 3000), o=(500, 880, 2500),
           u=(340, 760, 2300), y=(300, 1750, 2300), w=(290, 620, 2200), j=(270, 2300, 3000), m=(260, 1000, 2200))
BURST = dict(b=(700, 900), d=(3200, 2500), g=(1900, 1200), p=(900, 1200), t=(4200, 3500), k=(2100, 1300))


def speak(syl, base, rng, size=1.0, tilt=.8, breath=.05, bw=1.0):
    """Gibberish. syl: (consonant, vowel, seconds, pitch multiplier, level)."""
    ft, fv, at, av, pt, pv, noises = [0], [VOW["m"]], [0], [0], [0], [syl[0][3]], []
    t = .01
    for c, v, d, p, lvl in syl:
        tgt = VOW[v]
        if c in BURST:
            at += [t, t + .012, t + .035]; av += [av[-1], 0, 0]
            bc, bb = BURST[c]
            noises.append((t + .03, .022, (bc, bb), lvl * .9))
            ft.append(t + .035); fv.append((300, bc if bc < 2500 else 1800, 2500))
            on = t + .035
        elif c in "sf":
            at += [t, t + .015, t + .075]; av += [av[-1], 0, 0]
            noises.append((t + .01, .075, (5600 if c == "s" else 3500, 3500), lvl * .45))
            ft.append(t + .075); fv.append((350, 1700, 2600))
            on = t + .075
        elif c == "h":
            at += [t, t + .02, t + .07]; av += [av[-1], .03, .05]
            noises.append((t + .005, .085, None, lvl * .5))
            ft += [t, t + .06]; fv += [tgt, tgt]
            on = t + .06
        elif c in "mwj":
            at += [t, t + .03]; av += [av[-1], lvl * (.35 if c == "m" else .5)]
            ft += [t, t + .045]; fv += [VOW[c], VOW[c]]
            on = t + .045
        else:
            on = t
        ft += [on + .045, t + d]; fv += [tgt, tgt]
        at += [on + .02, t + d - .03, t + d]; av += [lvl, lvl * .75, lvl * .12]
        pt += [on, t + d * .9]; pv += [p, p * .94]
        t += d
    n = N(t + .06)
    x = T(n)
    at.append(t + .05); av.append(0)
    F = [np.interp(x, ft, [f[i] for f in fv]) * size for i in range(3)]
    a = np.interp(x, at, av)
    f0 = base * np.exp(np.interp(x, pt, np.log(pv))) * 2 ** (wobble(n, 14, rng) * .025)
    out = norm(voice(f0, [(F[0], 110 * bw, 1), (F[1], 150 * bw, .75), (F[2], 260 * bw, .4), (3900 * size, 500, .2)], tilt) * a)
    if breath:
        h = noise(n, lambda f, tt: sum(bell(f, np.interp(tt, x[::256], c[::256]), 300) for c in F), rng)
        out += breath * h * a
    for s, d, shape, g in noises:
        m = N(d)
        i = N(s)
        nz = band(m, *shape, rng) if shape else noise(m, lambda f, tt: sum(bell(f, c[min(i + m, n - 1)], 350) for c in F), rng)
        out[i:i + m] += (norm(nz) * curve(m, (0, 0), (.15, 1), (.5, .7), (1, 0)) * g * .6)[:max(0, n - i)]
    return out
