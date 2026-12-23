"""Compiled kernels: struck, plucked and bowed strings, bus compressor. Self-check: python3 physics.py"""
import numpy as np
from numba import njit

SR = 44100


@njit(cache=True, fastmath=True)
def ring(n, f, a, tau, ph):
    """Sum of decaying sines a * exp(-t / tau) * sin(2 pi f t + ph), by recurrence."""
    out = np.zeros(n)
    for j in range(len(f)):
        if f[j] > 17000 or a[j] == 0:
            continue
        w = 2 * np.pi * f[j] / SR
        r = np.exp(-1 / (tau[j] * SR))
        c, q = 2 * r * np.cos(w), r * r
        y1, y2 = a[j] / r * np.sin(ph[j] - w), a[j] / q * np.sin(ph[j] - 2 * w)
        for i in range(min(n, int(tau[j] * SR * 7))):
            y = c * y1 - q * y2
            out[i] += y
            y2, y1 = y1, y
    return out


@njit(cache=True, fastmath=True)
def string(n, f, exc, t60, dark):
    """Karplus-Strong with an exactly tuned loop: whole delay, all-pass for the fraction, one-pole loss."""
    w = 2 * np.pi * f / SR
    d = SR / f - np.arctan2(dark * np.sin(w), 1 - dark * np.cos(w)) / w
    size = int(d - .5)
    x = d - size
    c = (1 - x) / (1 + x)
    g = 10 ** (-3 / (f * t60)) / ((1 - dark) / np.sqrt(1 - 2 * dark * np.cos(w) + dark * dark))
    g = min(g, .99999)
    buf, out = np.zeros(size), np.zeros(n)
    lp = x1 = y1 = 0.0
    p = 0
    exc = exc - exc.mean()  # the loop hardly damps a constant
    for i in range(n):
        v = buf[p]
        out[i] = v
        lp = (1 - dark) * v + dark * lp
        y1 = c * lp + x1 - c * y1
        x1 = lp
        buf[p] = g * y1 + (exc[i] if i < len(exc) else 0.0)
        p = p + 1 if p + 1 < size else 0
    return out


@njit(cache=True, fastmath=True)
def bow(f0, speed, force, beta, grit):
    """Two travelling waves either side of a bow that sticks and slips. Stops the string at `beta` of its length."""
    n = len(f0)
    size = 4096
    neck, bridge, out = np.zeros(size), np.zeros(size), np.zeros(n)
    lp = 0.0
    for i in range(n):
        d = SR / f0[i] - 3.08
        db, dn = d * beta, d * (1 - beta)
        k = int(db)
        q = db - k
        b = bridge[(i - k) % size] * (1 - q) + bridge[(i - k - 1) % size] * q
        k = int(dn)
        q = dn - k
        s = neck[(i - k) % size] * (1 - q) + neck[(i - k - 1) % size] * q
        lp = .45 * b + .55 * lp
        br, nr = -.955 * lp, -.995 * s
        dv = speed[i] * (1 + grit[i]) - br - nr
        t = (abs(dv * (5 - 4 * force[i])) + .75) ** -4
        nv = dv * min(.98, max(.01, t))
        neck[(i + 1) % size] = br + nv
        bridge[(i + 1) % size] = nr + nv
        out[i] = b
    return out


@njit(cache=True)
def squeeze(level, thresh, ratio, att, rel):
    """Gain in dB for a level curve in dB. Runs round twice so that a loop closes."""
    n = len(level)
    out = np.zeros(n)
    g = 0.0
    for i in range(2 * n):
        want = min(0.0, (thresh - level[i % n]) * (1 - 1 / ratio))
        g += (want - g) * (att if want < g else rel)
        out[i % n] = g
    return out


def tune(x, f):
    """Cents between the strongest period of x and f."""
    x = x[len(x) // 3:len(x) // 3 + 16384] * np.hanning(16384)
    s = np.fft.irfft(np.abs(np.fft.rfft(x, 65536)) ** 2)
    p = SR / f
    m = max(1, int(600 / p))  # a later period, so that short ones measure finely too
    p *= m
    lo, hi = int(p - .06 * p / m), int(p + .06 * p / m) + 3
    k = lo + int(np.argmax(s[lo:hi]))
    a, b, c = s[k - 1:k + 2]
    return 1200 * np.log2(p / (k + .5 * (a - c) / (a - 2 * b + c)))


if __name__ == "__main__":
    r = np.random.default_rng(1)
    for f in (41.2, 82.4, 110, 196, 293.7, 440, 659, 880, 1318, 1760):
        n = SR * 2
        x = string(n, f, r.standard_normal(int(SR / f)), 3, min(.3, 250 / f))
        e = np.minimum(np.arange(n) / 2500, 1)
        y = [bow(np.full(n, f), (.03 + .2 * v) * e, np.full(n, v), .127, np.zeros(n)) for v in (.25, .5, .75)]
        c = [tune(q, f) for q in y]
        print(f"{f:7.1f} pluck {tune(x, f):6.1f} ct   bow {' '.join(f'{q:6.1f}' for q in c)} ct  level {' '.join(f'{np.sqrt((q[n // 2:] ** 2).mean()):.3f}' for q in y)}")
        assert abs(tune(x, f)) < 4 and max(map(abs, c)) < 6
