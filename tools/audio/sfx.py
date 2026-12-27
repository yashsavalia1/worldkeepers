"""Every sound effect. A function gets (variant, rng) and returns mono samples; level and file handling live in audio.py."""
from synth import *

SFX = {}


def sfx(name, what, n=1, db=-20, sub=None, far=0, loop=False, group="Game"):
    """db: loudness of the loudest 100 ms. far: hearing distance in blocks when it is not 16."""
    def deco(fn):
        SFX[name] = dict(fn=fn, what=what, n=n, db=db, sub=sub, far=far, loop=loop, group=group)
        return fn
    return deco


# ---------------------------------------------------------------- parts

def thump(f, d, r, click=.3, drop=2.2):
    n = N(d)
    x = np.sin(TAU * np.cumsum(f * (1 + drop * dec(n, .018))) / SR) * dec(n, d * .28)
    return x * env(n, .0008, d * .35) + click * norm(hiss(n, 500, 4500, r)) * dec(n, .006)


def chime(m, d=1.2, hard=.3):
    """Round little bell on a midi note."""
    n = N(d)
    f = midi(m)
    return (modes(n, [(f, 1, d * .3), (f * 1.003, .4, d * .28), (f * 2, .32, d * .16), (f * 3.01, .16 + hard * .2, d * .08), (f * 5.4, hard * .2, d * .035)])
            * env(n, .0015, d * .3))


def church(m, d):
    """Bell with hum, prime, tierce, quint and nominal."""
    n = N(d)
    f = midi(m)
    return modes(n, [(f * .5, .55, d * .4), (f * 1.002, .6, d * .26), (f * 1.19, .5, d * .2), (f * 1.5, .3, d * .14), (f * 2, .8, d * .16),
                     (f * 2.01, .4, d * .15), (f * 2.52, .25, d * .08), (f * 3.01, .3, d * .07), (f * 4.17, .2, d * .04), (f * 5.43, .1, d * .025)]) * env(n, .002, d * .3)


def sweep(d, c, r, pk=.45, w=.2, bw=.9):
    n = N(d)
    sw = lambda t: c * (.35 + np.exp(-((t / d - pk) / (w * 1.15)) ** 2))
    x = noise(n, lambda f, t: bell(f, sw(t), sw(t) * bw) + .2 * bell(f, sw(t) * 2.2, sw(t)), r)
    return norm(x) * np.exp(-((T(n) / d - pk) / w) ** 2) * env(n, .02, .05)


def grains(d, r, count, lo, hi, f0, f1, tau=.004, shape=None):
    """Scatter of tiny ticks: paper, gravel, sparks."""
    out = np.zeros(N(d))
    for _ in range(count):
        u = r.random()
        if shape and r.random() > np.interp(u, *zip(*shape)):
            continue
        m = N(r.uniform(.006, .03))
        g = norm(hiss(m, r.uniform(lo, f0), r.uniform(f1, hi), r)) * dec(m, tau * r.uniform(.5, 2.5)) * r.uniform(.1, 1) ** 2
        i = int(u * (len(out) - m))
        out[i:i + m] += g
    return out


def crackle(d, r, body=1800, count=60, shape=((0, .3), (.3, 1), (1, .2))):
    """Paper moving."""
    n = N(d)
    bed = norm(noise(n, lambda f, t: bell(f, body, body * 1.6) + .35 * bell(f, body * 2.4, body * 2), r)) * np.clip(.35 + .5 * wobble(n, 28, r), 0, 1.6)
    return norm(bed * curve(n, *shape) * .6 + norm(grains(d, r, count, 700, 7000, 1500, 4500, .005, shape)) * .8) * env(n, .004, .04)


def ping(f, d, r):
    n = N(d)
    return modes(n, [(f, 1, d * .3), (f * 1.013, .5, d * .25), (f * 1.52, .6, d * .16), (f * 2.61, .35, d * .08)]) + .2 * hiss(n, 3000, 9000, r) * dec(n, .003)


def clang(f, d, r, hard=1.0):
    n = N(d)
    return modes(n, [(f, 1, d * .25), (f * 1.47, .7, d * .2), (f * 2.09, .6, d * .16), (f * 2.56, .4 * hard, d * .12), (f * 3.39, .3 * hard, d * .08), (f * 4.6, .18 * hard, d * .05)], .02) \
        + .35 * hard * norm(hiss(n, 1200, 6500, r)) * dec(n, .006)


def tines(d, notes, gap, r, size=1.0, wet=.25, each=.9, hard=.3, glint=None):
    """glint: a quiet extra note on the last one. Little bells struck by hand: never quite even, never quite as hard."""
    at = [max(0, i * gap + r.normal(0, .006)) for i in range(len(notes))]
    hits = [(a, chime(m, each, hard * r.uniform(.7, 1.3)), (.8 + .2 * (i == len(notes) - 1)) * r.uniform(.9, 1.1)) for i, (a, m) in enumerate(zip(at, notes))]
    return reverb(mix(d, *hits, *([(at[-1] + .05, chime(glint, each * .8, .1), .25)] if glint else [])), size, wet, r, size * .5)


V = (1, 1.11, .9, 1.055, .95)  # five sizes of the same thing


def rung(n, f, parts, r, bend=0.0, bt=.01):
    """Struck body whose partials come out differently every time: no two blows land on the same spot."""
    return modes(n, [(f * q * r.uniform(.992, 1.008), a * r.uniform(.55, 1.4), d * r.uniform(.8, 1.25)) for q, a, d in parts], bend, bt)


def smack(i, r, d, low, mid, w, snap=.7, drive=2.0, dust=0.0, flam=.3):
    """A blow in layers: snap, slap, weight, a second small contact, and what falls off."""
    n, k = N(d), V[i]
    slap = lambda: norm(noise(n, lambda f, t: bell(f, mid * k * (.5 + .6 * np.exp(-t / .018)), mid * 1.5), r)) * dec(n, w)
    x = thump(low * k, d, r, 0, 2.6) + .9 * slap() + snap * norm(hiss(n, 1700, 6500, r)) * dec(n, .0022)
    at = N(r.uniform(.009, .017))
    x[at:] += flam * slap()[:n - at]
    x = sat(x, drive)
    return x + dust * norm(grains(d, r, 40, 300, 5000, 700, 3000, .006, ((0, .5), (.25, 1), (1, .05)))) if dust else x


def whip(d, c, r, body=.35, edge=.25):
    """Air cut by a blade: a wide rush, a narrow whistle on its edge, the arm behind it."""
    n = N(d)
    x = sweep(d, c, r)
    pk = .45
    f0 = c * (.55 + .75 * np.exp(-((T(n) / d - pk) / .22) ** 2)) * (1 + .02 * wobble(n, 30, r))
    whistle = norm(np.sin(TAU * np.cumsum(f0) / SR) * (1 + .8 * wobble(n, 180, r))) * np.exp(-((T(n) / d - pk) / .15) ** 2)
    return x + edge * whistle * env(n, .02, .05) + body * sweep(d, c * .28, r, .5, .22)


def fade(x, r=.1):
    return x * env(len(x), .001, r)


# ---------------------------------------------------------------- hits

G = "Hits and fighting"


@sfx("sfx.hit_light", "weight layer: small weapon, daggers, thrown things", 5, -20, group=G)
def hit_light(i, r):
    return fade(smack(i, r, .2, 195, 1700, .013, .9, 1.9, .12), .06)


@sfx("sfx.hit", "weight layer: a normal good hit", 5, -17, group=G)
def hit(i, r):
    return fade(reverb(smack(i, r, .32, 112, 1100, .021, .9, 2.6, .16), .25, .1, r, .05))


@sfx("sfx.hit_heavy", "weight layer: hammer, finisher, combo end", 4, -13.5, group=G)
def hit_heavy(i, r):
    d = .75
    n = N(d)
    boom = np.sin(TAU * np.cumsum(41 * V[i] + 90 * dec(n, .03)) / SR) * dec(n, .15)
    x = sat(1.1 * boom + smack(i, r, d, 74, 700, .05, 1.1, 2.4), 2.4) + .28 * norm(grains(d, r, 55, 250, 4000, 500, 2500, .009, ((0, .3), (.2, 1), (1, .02))))
    return fade(reverb(x, .55, .2, r, .25), .25)


@sfx("sfx.hit_crit", "layer on top for a critical or a weak spot", 4, -17, group=G)
def hit_crit(i, r):
    m = [79, 81, 76, 84][i]
    x = mix(.6, (0, chime(m, .5, 1), .7), (.028, chime(m + 7, .5, .8), .6), (.028, chime(m + 12, .4, .6), .3), (0, smack(i, r, .22, 150, 2100, .012, 1.2, 2.4), .9), (.01, crackle(.12, r, 2800, 18, ((0, 1), (1, .05))), .35))
    return fade(reverb(x, .5, .18, r, .15), .25)


@sfx("sfx.hit_soft", "material: flesh, felt, wool", 5, -20, group=G)
def hit_soft(i, r):
    n = N(.24)
    thud_ = norm(noise(n, lambda f, t: bell(f, 430 * V[i] * (.6 + .5 * np.exp(-t / .03)), 460), r)) * dec(n, .034)
    squash = norm(band(n, 950 * V[i], 420, r)) * np.exp(-((T(n) - .035) / .02) ** 2)
    return fade(sat(thud_ + .28 * squash + .7 * thump(135 * V[i], .24, r, 0) + .2 * norm(hiss(n, 900, 3500, r)) * dec(n, .004), 1.9), .07)


@sfx("sfx.hit_metal", "material: metal, plate, pipes", 5, -20, group=G)
def hit_metal(i, r):
    n = N(.7)
    f = 415 * V[i] * (1, 1.2, .85, 1.05, .74)[i]
    plate = rung(n, f, ((1, .8, .12), (1.47, .75, .11), (2.09, .8, .1), (2.56, .7, .085), (3.39, .7, .07), (4.6, .6, .05), (6.1, .5, .035), (8.3, .35, .02)), r)
    scrape = norm(noise(n, lambda g, t: bell(g, 2600 + 2500 * t, 1500), r)) * np.exp(-((T(n) - .03) / .025) ** 2)
    return fade(reverb(plate + .5 * rung(n, f * 1.007, ((1, 1, .13), (2.09, .5, .09)), r) + .45 * norm(hiss(n, 1500, 6500, r)) * dec(n, .0035) + .14 * scrape + .5 * thump(150 * V[i], .7, r, .2), .35, .14, r, .1), .3)


@sfx("sfx.hit_stone", "material: stone, brick, chalk", 5, -19, group=G)
def hit_stone(i, r):
    n = N(.42)
    x = rung(n, V[i], ((305, 1, .024), (715, .75, .018), (1180, .5, .012), (1530, .5, .01), (2400, .3, .007)), r)
    chips = mix(.42, *[(r.uniform(.03, .28) ** 1.3 + .02, rung(N(.05), r.uniform(1100, 2700), ((1, 1, .006), (2.3, .5, .004)), r), r.uniform(.05, .3)) for _ in range(9)])
    return fade(x + .85 * norm(hiss(n, 350, 3800, r)) * dec(n, .015) + .35 * thump(120 * V[i], .42, r, 0) + chips + .3 * grains(.42, r, 30, 400, 5000, 800, 3200, .004, ((0, 1), (1, .05))))


@sfx("sfx.hit_wood", "material: wood, furniture, crates", 5, -19, group=G)
def hit_wood(i, r):
    n = N(.3)
    f = 238 * V[i % 5]
    x = rung(n, f, ((1, 1, .05), (1.83, .45, .035), (2.31, .7, .03), (4.2, .4, .016), (6.1, .22, .008)), r, .25)
    split = grains(.3, r, 14, 600, 5000, 1000, 3500, .003, ((0, 0), (.1, 1), (.5, .1), (1, 0)))
    return fade(sat(x + .45 * norm(hiss(n, 450, 4200, r)) * dec(n, .006) + .35 * thump(105 * V[i % 5], .3, r, 0) + .22 * split, 1.7))


@sfx("sfx.hit_paper", "material: paper, books, card", 4, -21, group=G)
def hit_paper(i, r):
    n = N(.28)
    return fade(mix(.3, (0, norm(band(n, 1450 * V[i], 1800, r)) * dec(n, .016)), (0, thump(205 * V[i], .14, r, .15), .55), (.012, crackle(.24, r, 1700, 34, ((0, 1), (1, .05))), .6),
                    (.05, norm(noise(N(.16), lambda f, t: bell(f, 1100 + 3500 * t, 700), r)) * np.hanning(N(.16)), .16)))


@sfx("sfx.hit_bone", "material: bone, shell, crystal", 4, -20, group=G)
def hit_bone(i, r):
    n = N(.26)
    f = 630 * V[i]
    ps = ((1, 1, .032), (1.62, .65, .024), (2.71, .45, .015), (3.9, .25, .009))
    x = rung(n, f, ps, r, .15, .008) + .35 * norm(hiss(n, 900, 5000, r)) * dec(n, .005)
    return fade(mix(.32, (0, x), (r.uniform(.022, .034), rung(n, f * 1.09, ps, r), .35), (r.uniform(.055, .08), rung(n, f * 1.2, ps, r), .14), (0, thump(160 * V[i], .2, r, 0), .35)))


@sfx("sfx.hit_ghost", "material: ghosts, light, dreams", 4, -22, group=G)
def hit_ghost(i, r):
    n = N(.7)
    m = [64, 67, 62, 69][i]
    x = sum(g * tone(midi(m + q) * curve(n, (0, 1.35), (.15, 1), (1, .9)) * vib(n, 7, .3, .05, q), lambda k, f: [1, .3, .2, .08][k - 1], kmax=4) for q, g in ((0, 1), (7.1, .45), (.12, .6))) * dec(n, .13)
    breath_ = norm(noise(n, lambda f, t: bell(f, 1500 - 1200 * t, 650) + .4 * bell(f, 600, 300), r)) * curve(n, (0, .3), (.12, 1), (1, 0)) ** 1.5
    return fade(reverb(x + .4 * breath_, 1.0, .38, r, .35), .3)


@sfx("sfx.swing_light", "swing of a light weapon", 5, -26, group=G)
def swing_light(i, r):
    return whip(.18 * V[-i], 2300 * V[i], r, .2, .22)


@sfx("sfx.swing", "swing of a sword", 5, -24, group=G)
def swing(i, r):
    return whip(.27 * V[-i], 1500 * V[i], r, .35, .22)


@sfx("sfx.swing_heavy", "swing of a hammer or greatsword", 4, -21, group=G)
def swing_heavy(i, r):
    d = .5 * V[-i]
    return whip(d, 720 * V[i], r, .7, .12) + .35 * mix(d, (0, sweep(d, 130, r, .55, .22)))


@sfx("sfx.block", "a hit caught on the guard", 4, -18, group=G)
def block(i, r):
    n = N(.45)
    x = mix(.45, (0, rung(n, 255 * V[i], ((1, 1, .09), (1.51, .7, .07), (2.2, .5, .05), (3.1, .35, .035), (4.4, .2, .02)), r), .7), (0, smack(i, r, .3, 105, 900, .018, .8, 2), 1),
            (.03, norm(noise(N(.12), lambda f, t: bell(f, 1900, 1300), r)) * np.hanning(N(.12)), .14))
    return fade(reverb(sat(x, 1.8), .3, .1, r, .05), .15)


@sfx("sfx.block_break", "the guard gives way", 1, -14, "Guard breaks", group=G)
def block_break(i, r):
    n = N(.8)
    f0 = curve(n, (0, 420), (.25, 250), (1, 120), log=True)
    x = mix(.8, (0, clang(300, .6, r, 1), .7), (0, thump(75, .5, r, .8), 1), (.03, grains(.6, r, 60, 500, 6000, 900, 4000, .008, ((0, 1), (1, .05))), .9),
            (0, norm(tone(f0, lambda k, f: 1 / k ** 1.3, 5000, 10)) * dec(n, .15), .35))
    return fade(reverb(sat(x, 2), .5, .15, r, .1), .2)


@sfx("sfx.parry", "perfect block. Bright clean ring: the first two notes of the hum", 3, -14, "Parry", group=G)
def parry(i, r):
    d = 1.7
    ring_ = lambda m, d: modes(N(d), [(midi(m) * q * r.uniform(.9995, 1.0005), a * r.uniform(.8, 1.2), t * d) for q, a, t in ((1, 1, .26), (1.0025, .55, .25), (2.001, .3, .13), (2.76, .14, .07), (5.4, .05, .025))]) * env(N(d), .0008, .3)
    n = N(d)
    steel = norm(noise(n, lambda f, t: bell(f, 2500 + 1500 * t, 800), r)) * dec(n, .16)
    x = mix(d, (0, norm(hiss(N(.12), 2300, 7500, r)) * dec(N(.12), .012), .35), (0, smack(0, r, .25, 165, 1500, .012, .8, 2.2), .7), (0, clang(610 * V[i], .35, r, .4), .22), (0, ring_(79, 1.2), .6), (.035, ring_(88, 1.6), .62),
            (.036, ring_(100, .8), .14), (.036, ring_(76, 1.4), .16), (.02, steel, .09))
    return fade(reverb(x, 1.2, .24, r, .35), .4)


@sfx("sfx.dodge", "sidestep, roll", 4, -23, group=G)
def dodge(i, r):
    return mix(.42, (0, whip(.3, 1150 * V[i], r, .3, .06), 1), (.03, crackle(.26, r, 850, 22), .28), (.2, thump(120 * V[i], .14, r, .1), .3))


@sfx("sfx.dash", "dash technique, long leap", 4, -18, group=G)
def dash(i, r):
    d = .55
    n = N(d)
    f0 = curve(n, (0, 170), (.33, 530 * V[i]), (1, 220), log=True)
    g = np.exp(-((T(n) / d - .25) / .2) ** 2)
    x = whip(d, 1500 * V[i], r, .6, .12) + .22 * (tone(f0, lambda k, f: 1 / k ** 1.6, 5000, 6) + .6 * tone(f0 * 1.503, lambda k, f: 1 / k ** 1.8, 5000, 5)) * g
    return reverb(mix(d, (0, x), (0, smack(i, r, .22, 90, 600, .02, .4, 1.8), .7)), .4, .14, r, .1)


@sfx("sfx.slam", "ground slam", 4, -11.5, far=32, group=G)
def slam(i, r):
    d = 1.6
    n = N(d)
    sub = np.sin(TAU * np.cumsum(36 * V[i] + 100 * dec(n, .05)) / SR) * dec(n, .24)
    dirt = norm(noise(n, lambda f, t: 1 / (1 + (f / (220 + 4500 * np.exp(-t / .05))) ** 2), r)) * (dec(n, .1) + .15 * dec(n, .4))
    crack_ = rung(n, V[i], ((150, 1, .07), (263, .8, .05), (521, .6, .03), (940, .4, .018)), r, .3)
    stones = mix(d, *[(r.uniform(.12, 1.0), hit_stone(int(r.integers(5)), r), r.uniform(.04, .2)) for _ in range(9)])
    x = sat(1.2 * sub + 1.8 * dirt + .5 * crack_, 3) + .4 * grains(d, r, 80, 300, 4000, 600, 2500, .009, ((0, .8), (.25, 1), (1, .03))) + stones
    return fade(reverb(x, 1.0, .22, r, .4), .45)


@sfx("sfx.shockwave", "the ring that runs out from a slam", 1, -18, group=G)
def shockwave(i, r):
    n = N(.9)
    x = noise(n, lambda f, t: bell(f, 180 + 700 * np.exp(-t / .25), 400), r)
    return norm(x) * curve(n, (0, 0), (.08, 1), (.4, .5), (1, 0)) + .5 * thump(50, .9, r, 0)


@sfx("sfx.bolt", "magic bolt leaves the hand", 4, -20, group=G)
def bolt(i, r):
    n = N(.45)
    f0 = midi([74, 76, 72, 79][i]) * (1 + 1.6 * dec(n, .035))
    x = (tone(f0, lambda k, f: [1, .4, .22, .1, .05][k - 1], 9000, 5) + .5 * tone(f0 * 1.498, lambda k, f: [1, .3, .1][k - 1], 9000, 3)) * dec(n, .09)
    return fade(reverb(x + .5 * mix(.45, (0, whip(.4, 1900, r, .2, .1))) + .35 * thump(140, .45, r, .3) + .1 * norm(grains(.45, r, 30, 2000, 7000, 3000, 6000, .004)), .5, .18, r, .15), .1)


@sfx("sfx.bolt_hit", "magic bolt lands", 4, -18, group=G)
def bolt_hit(i, r):
    n = N(.55)
    x = mix(.55, (0, smack(i, r, .35, 155, 1300, .03, .7, 2.2), 1), (0, norm(noise(n, lambda f, t: bell(f, 2600 * np.exp(-t / .12) + 300, 1400), r)) * dec(n, .07), .6), (.01, chime([86, 88, 83, 91][i], .5, .5), .28), (.03, chime([79, 81, 76, 84][i], .5, .3), .2), (.04, grains(.4, r, 26, 1800, 7000, 2500, 5500, .005, ((0, 1), (1, 0))), .3))
    return fade(reverb(x, .5, .18, r, .15))


@sfx("sfx.charge", "winding up a big attack, 1.5 s, ends at its peak", 1, -21, group=G)
def charge(i, r):
    n = N(1.5)
    f0 = curve(n, (0, midi(43)), (1, midi(67)), log=True)
    trem = np.sin(TAU * np.cumsum(curve(n, (0, 5), (1, 26))) / SR)
    x = norm(tone(f0, lambda k, f: 1 / k ** 1.25 * bell(f, 900, 1800), 6000, 20)) + .4 * tone(f0 * 1.5, lambda k, f: 1 / k ** 2, 6000, 5)
    x = x * (.75 + .25 * trem) + .35 * norm(noise(n, lambda f, t: bell(f, 400 * 6 ** (t / 1.5), 700), r))
    return x * curve(n, (0, .05), (.5, .4), (1, 1)) * env(n, .03, .04)


@sfx("sfx.charge_full", "fully charged, let go now", 3, -20, group=G)
def charge_full(i, r):
    return tines(.7, [84, 91], .06, r, .7, .25, .6, .5, glint=(None, 98, 96)[i])


@sfx("sfx.burst", "big burst, ultimate", 3, -11, far=32, group=G)
def burst(i, r):
    d = 2.0
    n = N(d)
    sub = np.sin(TAU * np.cumsum(38 + 120 * dec(n, .08)) / SR) * dec(n, .34)
    roar = norm(noise(n, lambda f, t: 1 / (1 + (f / (260 + 6500 * np.exp(-t / .1) + 700 * np.exp(-t / .5))) ** 2) * (f > 30), r)) * (dec(n, .2) + .2 * dec(n, .7))
    x = sat(1.3 * sub + 1.9 * roar + .5 * smack(i, r, d, 80, 900, .05), 3)
    root = [60, 57, 62][i]
    glow = mix(d, *[(.02 * j, chime(root + s, 1.6, .3), .15) for j, s in enumerate((0, 7, 12, 14, 19, 24))])
    air_ = norm(noise(n, lambda f, t: bell(f, 500 + 1500 * t, 700), r)) * curve(n, (0, 0), (.25, .5), (.4, .3), (1, 0))
    return fade(reverb(x + glow + .12 * air_, 1.8, .3, r, .6), .6)


@sfx("sfx.explode", "bomb, barrel, exploding creature", 4, -11.5, far=32, group=G)
def explode(i, r):
    d = 1.9
    n = N(d)
    sub = np.sin(TAU * np.cumsum(36 * V[i] + 90 * dec(n, .09)) / SR) * dec(n, .32)
    roar = norm(noise(n, lambda f, t: 1 / (1 + (f / (150 + 5000 * np.exp(-t / .1) + 600 * np.exp(-t / .5))) ** 2) * (f > 30), r)) * (dec(n, .25) + .2 * dec(n, .8)) * np.clip(1 + .35 * wobble(n, 18, r), .2, 2)
    bits = mix(d, *[(r.uniform(.25, 1.3), [hit_wood, hit_stone, hit_metal][int(r.integers(3))](int(r.integers(5)), r), r.uniform(.03, .13)) for _ in range(8)])
    return fade(reverb(sat(1.4 * sub + 2 * roar + .6 * smack(i, r, d, 70, 1400, .03, 1.3), 3.2) + .4 * grains(d, r, 70, 300, 4000, 600, 2500, .01, ((0, 0), (.2, 1), (1, .05))) + bits, 1.5, .27, r, .5), .5)


@sfx("sfx.heal", "healing, potion, rest", 3, -22, group=G)
def heal(i, r):
    n = N(1.5)
    up = [0, 2, -3][i]
    pad = sum(wave(midi(m + up) * vib(n, 4.6, .12, .1, m), lambda k, f: k ** -2.2) for m in (60, 64, 67, 71)) * np.sin(np.pi * T(n) / 1.5) ** 2
    water = norm(grains(1.5, r, 40, 700, 4000, 1000, 2500, .012, ((0, .2), (.4, 1), (1, .05))))
    return reverb(mix(1.5, (0, norm(pad), .5), (0, water, .1), *[(.09 * j + r.uniform(0, .015), chime([72, 76, 79, 83, 88][j] + up, .9, .1), .42) for j in range(5)]), 1.4, .32, r, .6)


@sfx("sfx.shield_up", "ward, absorb, armour effect starts", 1, -21, group=G)
def shield_up(i, r):
    n = N(.9)
    x = tone(midi(55) * curve(n, (0, .75), (.3, 1), (1, 1)), lambda k, f: 1 / k ** 1.4 * bell(f, 700, 900), 5000, 12) * curve(n, (0, 0), (.25, 1), (1, 0))
    return reverb(norm(x) + .35 * mix(.9, (.18, chime(79, .7, .3))), .8, .25, r, .3)


@sfx("sfx.freeze", "frozen, time stopped, turned to paper", 2, -19, group=G)
def freeze(i, r):
    x = grains(.7, r, 90, 1800, 9000, 2800, 7000, .004, ((0, 1), (.4, .7), (1, .05)))
    m = [88, 85][i]
    parts = [(.03 * j, chime(m + s, .7, .6), .3) for j, s in enumerate((0, 3, 7, 10, 14))]
    return fade(reverb(mix(.9, (0, norm(x), .7), *parts), 1, .25, r, .3), .3)


@sfx("sfx.shatter", "ice, glass or crystal breaks", 2, -17, group=G)
def shatter(i, r):
    parts = [(r.uniform(0, .5) ** 1.6, ping(r.uniform(1500, 4200), .3, r), r.uniform(.05, .35)) for _ in range(34)]
    return fade(reverb(mix(.95, (0, norm(hiss(N(.2), 1500, 7000, r)) * dec(N(.2), .03), .9), (0, thump(190, .15, r, .5), .5), *parts), .6, .15, r, .1), .3)


@sfx("sfx.zap", "lightning, sparks, short circuit", 3, -19, group=G)
def zap(i, r):
    d = [.3, .42, .24][i]
    n = N(d)
    hold = np.repeat(r.uniform(.5, 1.6, n // 180 + 1), 180)[:n]
    x = norm(voice(curve(n, (0, 700), (.3, 350), (1, 120), log=True) * hold, [(1600, 1800, 1), (3600, 2500, .5), (600, 600, .5)], .5, 9000))
    gate = np.convolve(np.repeat(r.random(n // 420 + 1) > .28, 420)[:n].astype(float), np.ones(40) / 40, "same")
    x = x * (.25 + .75 * gate) + .5 * norm(hiss(n, 1500, 8000, r)) * gate * dec(n, d * .4)
    return sat(x, 1.8) * env(n, .001, .05) * dec(n, d * .8)


@sfx("sfx.fire", "flame spray, ignition", 2, -20, group=G)
def fire(i, r):
    n = N(.9)
    x = noise(n, lambda f, t: bell(f, 350 + 700 * np.exp(-((t - .25) / .2) ** 2), 900) + .1 * bell(f, 3000, 3000), r) * np.clip(1 + .4 * wobble(n, 22, r), .2, 2)
    return norm(x) * curve(n, (0, 0), (.12, 1), (.5, .6), (1, 0)) + .3 * grains(.9, r, 40, 700, 6000, 1000, 4000, .004)


@sfx("sfx.steam", "steam, valve lets go", 2, -22, group=G)
def steam(i, r):
    n = N([1.1, .6][i])
    return norm(noise(n, lambda f, t: bell(f, 3200, 3600) * (f > 700) + .15 * bell(f, 1100, 500), r)) * curve(n, (0, 0), (.05, 1), (.35, .6), (1, 0)) ** 1.3


@sfx("sfx.beam", "a beam that burns, loops", 1, -22, loop=True, group=G)
def beam(i, r):
    n = N(2)
    t = T(n)
    x = sum(k ** -1.1 * np.sin(TAU * k * 110 * t + 1.5 * np.sin(TAU * 3 * t)) + .6 * k ** -1.1 * np.sin(TAU * k * 111 * t) for k in range(1, 22))
    return norm(x) * (1 + .15 * np.sin(TAU * 12 * t)) + .4 * loop_noise(n, lambda f: bell(f, 1800, 1500), r)


@sfx("sfx.push", "gust, shove, everything flies away", 1, -17, group=G)
def push(i, r):
    n = N(.8)
    x = noise(n, lambda f, t: bell(f, 250 + 900 * np.exp(-((t - .15) / .12) ** 2), 700), r)
    return norm(x) * curve(n, (0, 0), (.12, 1), (.35, .5), (1, 0)) + .5 * thump(70, .8, r, 0)


@sfx("sfx.pull", "everything is dragged inwards", 1, -18, group=G)
def pull(i, r):
    n = N(.9)
    x = noise(n, lambda f, t: bell(f, 200 * 6 ** (t / .9), 500), r)
    f0 = curve(n, (0, 60), (1, 210), log=True)
    return (norm(x) + .5 * tone(f0, lambda k, f: 1 / k ** 1.5, 4000, 8)) * curve(n, (0, 0), (.85, 1), (.93, .7), (1, 0)) ** 1.5


@sfx("sfx.grab", "caught, held, pinned", 2, -19, group=G)
def grab(i, r):
    return mix(.45, (0, sweep(.15, 900, r), .5), (.1, sat(thump([130, 115][i], .25, r, .6), 2), 1), (.12, crackle(.2, r, 700, 14), .4))


@sfx("sfx.blink", "teleport, a creature is suddenly elsewhere", 2, -21, group=G)
def blink(i, r):
    n = N(.45)
    f0 = curve(n, (0, [300, 1300][i]), (.4, [1500, 280][i]), (1, [900, 200][i]), log=True)
    x = tone(f0, lambda k, f: [1, .2, .1][k - 1], kmax=3) * curve(n, (0, 0), (.3, 1), (.45, .3), (1, 0))
    return fade(reverb(x + .5 * sweep(.45, 1800, r, .35), .6, .3, r, .2))


@sfx("sfx.summon", "helpers rise out of the ground", 1, -19, group=G)
def summon(i, r):
    n = N(1.3)
    x = sum(voice(midi(m) * curve(n, (0, .8), (.6, 1), (1, 1)) * vib(n, 5, .3, 0, m), [(420, 250, 1), (900, 400, .5)], .9, 5000) for m in (45, 46, 52))
    return reverb(norm(x) * curve(n, (0, 0), (.6, 1), (1, 0)) + .5 * grains(1.3, r, 60, 200, 2500, 400, 1500, .012, ((0, .1), (.6, 1), (1, .1))), 1, .3, r, .4)


@sfx("sfx.dark", "the light goes out", 1, -18, "The light goes out", group=G)
def dark(i, r):
    n = N(1.8)
    f0 = curve(n, (0, 1), (1, .55), log=True)
    x = sum(wave(midi(m) * f0, lambda k, f: k ** -1.4) for m in (45, 51, 57))
    return reverb(mix(1.8, (0, norm(x) * curve(n, (0, 0), (.06, 1), (1, 0))), (0, thump(48, 1.2, r, 0), .7)), 1.5, .35, r, .6)


@sfx("sfx.hurt", "the player is hit", 5, -18, group=G)
def hurt(i, r):
    n = N(.34)
    return fade(sat(smack(i, r, .34, 148, 850, .028, .7, 2.2) + .28 * modes(n, [(330 * V[i], 1, .05), (349 * V[i], 1, .05)]) + .2 * norm(noise(n, lambda f, t: bell(f, 700 - 700 * t, 350), r)) * dec(n, .07), 2.0))


@sfx("sfx.low_health", "own heartbeat when nearly down, loops", 1, -22, "Your heart pounds", loop=True, group=G)
def low_health(i, r):
    n = N(1.0)
    b = lambda f: np.pad(thump(f, .25, r, 0, 1), (0, n - N(.25)))
    return np.roll(b(58), N(.05)) + .7 * np.roll(b(50), N(.28))


@sfx("sfx.ready", "a technique is ready again", 3, -27, group=G)
def ready(i, r):
    return tines(.4, [79, 84], .05, r, .4, .15, .35, .2, glint=(None, 88, 91)[i])


@sfx("sfx.deny", "not now, not enough, locked", 1, -24, group=G)
def deny(i, r):
    a = lambda f: sat(modes(N(.13), [(f, 1, .035), (f * 2.02, .4, .02), (f * 3.1, .2, .012)]), 1.5) * env(N(.13), .002, .04)
    return mix(.3, (0, a(233), 1), (.11, a(185), 1))


@sfx("sfx.bow_draw", "string pulled back", 1, -27, group=G)
def bow_draw(i, r):
    n = N(.6)
    creak = grains(.6, r, 46, 300, 3000, 500, 1800, .006, ((0, .3), (1, 1)))
    return norm(creak) * curve(n, (0, .3), (1, 1)) * env(n, .02, .05) + .15 * tone(curve(n, (0, 90), (1, 160)), lambda k, f: 1 / k, 2500, 12) * curve(n, (0, 0), (1, 1)) * env(n, .02, .05)


@sfx("sfx.bow", "arrow leaves", 4, -20, group=G)
def bow(i, r):
    n = N(.42)
    x = rung(n, 163 * V[i], ((1, 1, .065), (2.01, .7, .055), (3.03, .5, .035), (5.1, .25, .02)), r, .2, .02)
    return fade(sat(x, 1.6) + .55 * mix(.42, (0, whip(.35, 2200 * V[i], r, .1, .3))) + .3 * mix(.42, (0, hit_wood(i, r))))


@sfx("sfx.arrow_hit", "arrow lands", 4, -21, group=G)
def arrow_hit(i, r):
    n = N(.36)
    shaft = modes(n, [(128 * V[i], 1, .07), (256 * V[i], .4, .04)]) * (1 + np.sin(TAU * 34 * V[i] * T(n)))
    return fade(smack(i, r, .36, 245, 1600, .008, .8, 1.6) + .3 * shaft + .25 * mix(.36, (0, hit_wood(i, r))))


# ---------------------------------------------------------------- warnings

G = "Warnings"


def warn(m, r, dur, pulses, body):
    """Two or three reedy knocks that climb. The same shape at three pitches, so the ear learns it once."""
    out = []
    for j in range(pulses):
        n = N(dur)
        a = curve(n, (0, 0), (.05, 1), (.5, .6), (1, 0))
        f0 = np.full(n, midi(m + (5 if j == pulses - 1 else 0)))
        amp = lambda k, f: k ** -.9 * (bell(f, body, body * 1.2) + .12 * bell(f, body * 2.5, body))
        x = norm(wave(f0, amp, fmax=6000) + .7 * wave(f0 * 1.006, amp, fmax=6000) + .35 * wave(f0 * .5, amp, fmax=3000)) * a
        x += .4 * modes(n, [(midi(m) * 2, 1, .025), (midi(m) * 5.1, .3, .01)]) + .18 * norm(band(n, body * 1.8, body, r)) * dec(n, .012) + .4 * thump(midi(m) * .5, dur, r, 0, .4)
        out.append((j * dur * 1.05, x * (1 + .12 * j)))
    return reverb(mix(dur * 1.05 * pulses + .05, *out), .45, .14, r, .12)


@sfx("sfx.warn_low", "slow heavy attack or a whole area: get out", 3, -16, "Something heavy is coming", far=32, group=G)
def warn_low(i, r):
    return warn(45, r, .26, 2, 420)


@sfx("sfx.warn", "a normal attack begins", 3, -18, "Attack is coming", far=24, group=G)
def warn_mid(i, r):
    return warn(57, r, .15, 2, 800)


@sfx("sfx.warn_high", "fast attack, right now", 3, -19, "Quick attack is coming", far=24, group=G)
def warn_high(i, r):
    return warn(69, r, .085, 3, 1400)


@sfx("sfx.warn_no_block", "cannot be blocked, only dodged", 3, -16, "This cannot be blocked", far=32, group=G)
def warn_no_block(i, r):
    n = N(.55)
    x = sum(wave(midi(m) * curve(n, (0, .97), (.1, 1), (1, 1)), lambda k, f: k ** -.8 * bell(f, 700, 1100), fmax=5000) for m in (50, 51, 57))
    return reverb(sat(norm(x) * curve(n, (0, 0), (.04, 1), (.6, .7), (1, 0)), 1.6), .6, .18, r, .2)


# ---------------------------------------------------------------- bosses

G = "Bosses"


@sfx("sfx.boss_wake", "a boss wakes up", 1, -12, "Something very large wakes up", far=64, group=G)
def boss_wake(i, r):
    d = 3.2
    n = N(d)
    x = sum(voice(midi(m) * curve(n, (0, .9), (.25, 1), (.8, 1.01), (1, .9)) * (1 + .004 * wobble(n, 12, r)), [(260, 300, 1), (620, 500, .8), (1300, 800, .3)], .5, 5000) for m in (33, 40, 45, 46))
    x = sat(norm(x), 2.2) * curve(n, (0, 0), (.3, .8), (.7, 1), (1, 0))
    return reverb(mix(d, (0, x, .8), (0, thump(42, 1.2, r, .3), 1), (1.05, thump(42, 1.2, r, .3), 1), (0, church(41, 3.0), .3)), 2, .3, r, .8)


@sfx("sfx.boss_phase", "a boss changes", 1, -12, "The fight changes", far=64, group=G)
def boss_phase(i, r):
    d = 1.7
    n = N(d)
    rise = tone(curve(n, (0, 70), (.55, 290), (1, 290), log=True), lambda k, f: 1 / k * bell(f, 700, 1200), 5000, 24) * curve(n, (0, 0), (.55, 1), (.58, 0), (1, 0))
    return fade(reverb(mix(d + .4, (0, norm(rise), .7), (.95, sat(thump(46, 1.0, r, .8), 2.5), 1.1), (.95, church(46, 1.1), .5), (.95, clang(190, .9, r, .6), .35)), 1.6, .3, r, .5), .5)


@sfx("sfx.boss_stagger", "a boss loses its footing: hit it now", 1, -14, "It staggers", far=48, group=G)
def boss_stagger(i, r):
    n = N(.9)
    f0 = curve(n, (0, 260), (.5, 120), (1, 80), log=True)
    return fade(reverb(mix(1.1, (0, clang(240, .8, r, .8), .6), (0, norm(tone(f0, lambda k, f: 1 / k ** 1.2, 4000, 16)) * curve(n, (0, 0), (.05, 1), (1, 0)), .5), (.02, sat(thump(60, .6, r, .5), 2), 1),
                           (.12, tines(.7, [88, 91, 95], .07, r, .4, .1, .5), .25)), .9, .2, r, .3))


@sfx("sfx.boss_down", "a boss is beaten or gives up", 1, -12, "It is over", far=64, group=G)
def boss_down(i, r):
    d = 3.6
    n = N(d)
    fall = sum(voice(midi(m) * curve(n, (0, 1), (.4, .8), (1, .5), log=True), [(300, 300, 1), (700, 500, .6)], .7, 4500) for m in (45, 52, 57)) * curve(n, (0, 0), (.02, 1), (.4, .6), (.7, 0), (1, 0))
    warm = [(1.5 + .1 * j, chime(m, 2.0, .15), .3) for j, m in enumerate((60, 64, 67, 71, 74))]
    return reverb(mix(d, (0, norm(fall), .6), (0, sat(thump(44, 1.4, r, .7), 2.2), 1), (.5, thump(50, .8, r, .3), .7), (.85, thump(46, 1, r, .3), .6),
                      (.2, grains(1.6, r, 90, 200, 3000, 400, 2000, .012, ((0, 1), (1, .05))), .5), *warm), 2.2, .3, r, .9)


# ---------------------------------------------------------------- quests, screens

G = "Quests and screens"


@sfx("sfx.quest_new", "a quest begins: notes 1 to 3 of the hum", 3, -21, group=G)
def quest_new(i, r):
    return tines(1.3, [67, 76, 74], .17, r, 1.1, .28, 1.0, .25, glint=(None, 79, 86)[i])


@sfx("sfx.quest_step", "one step is done: notes 4 and 5 of the hum", 3, -22, group=G)
def quest_step(i, r):
    return tines(.9, [69, 71], .14, r, .9, .22, .8, .2, glint=(None, 79, 76)[i])


@sfx("sfx.quest_done", "a quest is finished: home on the chord", 3, -18, group=G)
def quest_done(i, r):
    n = N(1.6)
    pad = sum(wave(midi(m) * vib(n, 5, .1, .1, m), lambda k, f: k ** -1.2 * bell(f, 700, 1400)) for m in (48, 55, 64, 67)) * curve(n, (0, 0), (.06, 1), (.4, .7), (1, 0))
    return reverb(mix(2.2, (0, chime(71, .8, .3), .6), (.15, chime(74, .8, .3), .65), (.32, norm(pad), .5), *[(.32 + .025 * j, chime(m, 1.6, .3), .42) for j, m in enumerate(((72, 76, 79, 84), (72, 79, 84, 88), (76, 79, 84, 91))[i])]), 1.4, .28, r, .5)


@sfx("sfx.point", "a skill point is gained", 3, -20, group=G)
def point(i, r):
    return tines(1.0, [76, 83, 88], .07, r, 1, .28, .9, .4, glint=(None, 95, 91)[i])


@sfx("sfx.skill_learn", "a technique is learned", 1, -19, group=G)
def skill_learn(i, r):
    return reverb(mix(1.4, (0, page(0, r), .35), (.12, tines(1.1, [64, 71, 76, 80, 83], .06, r, .6, .15, .9, .3), 1), (.1, thump(110, .3, r, .1), .4)), 1, .2, r, .3)


@sfx("sfx.click", "button", 4, -28, group=G)
def click(i, r):
    n = N(.09)
    f = 940 * V[i]
    down = rung(n, f, ((1, 1, .009), (2.4, .4, .005), (.45, .8, .013), (.22, .4, .012)), r) + .15 * norm(hiss(n, 1500, 5000, r)) * dec(n, .002)
    return mix(.09, (0, down), (.038, rung(N(.05), f * 1.25, ((1, 1, .005), (.5, .5, .007)), r), .22)) * env(n, .0006, .02)


@sfx("sfx.hover", "pointer over a button", 3, -36, group=G)
def hover(i, r):
    n = N(.05)
    return rung(n, 1450 * V[i], ((1, 1, .006), (.47, .7, .007)), r) * env(n, .001, .02) + .1 * norm(hiss(n, 1200, 4000, r)) * dec(n, .004)


@sfx("sfx.open", "a paper screen opens", 3, -25, group=G)
def ui_open(i, r):
    return mix(.42, (0, crackle(.34, r, 1500 * V[i], 42, ((0, .3), (.25, 1), (.7, .4), (1, .05)))), (0, sweep(.3, 1200 * V[i], r, .4, .25), .4), (.05, chime(67, .35, .05), .12), (.09, chime(76, .33, .05), .1))


@sfx("sfx.close", "a paper screen closes", 3, -26, group=G)
def ui_close(i, r):
    return mix(.36, (0, crackle(.2, r, 1200 * V[i], 24, ((0, 1), (1, .1))), .7), (.13, thump(180 * V[i], .14, r, .4), .5), (.13, crackle(.12, r, 900, 10, ((0, 1), (1, 0))), .3), (.02, chime(71, .3, .05), .1))


@sfx("sfx.toast", "a note slides in", 3, -26, group=G)
def toast(i, r):
    return mix(.7, (0, crackle(.2, r, 1700 * V[i], 20), .45), (0, sweep(.22, 1500, r, .5), .25), (.1, chime(79, .55, .2), .55), (.17, chime([83, 86, 88][i], .5, .1), .3))


@sfx("sfx.map_ping", "a place is marked on the map", 1, -23, group=G)
def map_ping(i, r):
    return tines(.8, [81, 81], .16, r, .9, .3, .6, .1)


@sfx("sfx.vote_open", "a vote is called", 1, -19, "A vote is called", group=G)
def vote_open(i, r):
    return reverb(mix(1.6, (0, church(67, 1.4), .8), (.28, church(67, 1.3), .6), (0, crackle(.3, r), .2)), 1.2, .25, r, .4)


@sfx("sfx.stamp", "rubber stamp on a form", 2, -20, group="Things and places")
@sfx("sfx.vote_stamp", "a vote is cast: rubber stamp", 2, -17, group=G)
def vote_stamp(i, r):
    n = N(.32)
    x = modes(n, [(120 - 15 * i, 1, .045), (260, .6, .03), (610, .3, .015)], .6, .01)
    up = norm(hiss(N(.04), 1500, 6000, r)) * dec(N(.04), .008)
    return sat(mix(.36, (.03, x), (.03, norm(hiss(n, 1000, 5500, r)) * dec(n, .025), .45), (0, modes(n, [(1500, .5, .008), (2300, .3, .006)]), .5), (.24, up, .2)), 1.8)


@sfx("sfx.choice", "a choice that will be remembered", 1, -19, group=G)
def choice(i, r):
    return reverb(mix(1.8, (0, church(55, 1.7), .6), (0, chime(67, 1.4, .2), .5), (.03, chime(74, 1.4, .2), .4), (0, thump(70, .5, r, 0), .5)), 1.6, .3, r, .5)


# ---------------------------------------------------------------- things

G = "Things and places"


@sfx("sfx.paper", "paper rustles", 4, -26, group=G)
def paper(i, r):
    return crackle([.4, .28, .55, .35][i], r, [1500, 1800, 1300, 1650][i], [50, 34, 70, 40][i])


@sfx("sfx.paper_tear", "paper is torn", 2, -21, group=G)
def paper_tear(i, r):
    d = [.55, .4][i]
    n = N(d)
    x = noise(n, lambda f, t: bell(f, 1300 + 2200 * t / d, 2400), r) * np.clip(np.repeat(r.uniform(.2, 1.4, n // 260 + 1), 260)[:n], 0, 2)
    return norm(x) * curve(n, (0, .2), (.1, 1), (.85, .9), (1, 0)) * env(n, .004, .03)


@sfx("sfx.blank", "something loses its colour and turns to paper", 1, -21, "Colour drains away", group=G)
def blank(i, r):
    n = N(1.3)
    f0 = curve(n, (0, 520), (1, 200), log=True)
    x = tone(f0, lambda k, f: [1, .2, .1][k - 1], kmax=3) * curve(n, (0, 0), (.1, 1), (1, 0)) * .4
    return reverb(x + .8 * crackle(1.3, r, 1900, 120, ((0, .1), (.5, 1), (1, .05))), 1, .25, r, .3)


@sfx("sfx.color", "colour comes back, a place comes alive", 1, -18, group=G)
def color(i, r):
    n = N(2)
    pad = sum(wave(midi(m) * vib(n, 4.8, .1, .1, m), lambda k, f: k ** -1.5) for m in (48, 55, 62, 64, 71)) * curve(n, (0, 0), (.45, 1), (1, 0))
    return reverb(mix(2.2, (0, norm(pad), .6), *[(.09 * j + .1, chime(m, 1.2, .15), .3) for j, m in enumerate((60, 62, 64, 67, 69, 72, 74, 76, 79, 81))]), 1.8, .35, r, .7)


@sfx("sfx.chalk", "chalk on a board", 3, -25, group=G)
def chalk(i, r):
    d = [.32, .22, .45][i]
    n = N(d)
    x = noise(n, lambda f, t: bell(f, 2300, 1500) + .4 * bell(f, 3900, 1200), r) * np.clip(.6 + .5 * wobble(n, 60, r), .05, 2)
    return mix(d + .03, (0, modes(N(.05), [(1300, 1, .008), (2500, .5, .005)]), .8), (.012, norm(x) * curve(n, (0, .3), (.2, 1), (.8, .7), (1, 0)), .6))


@sfx("sfx.pencil", "pencil writes, the Draft draws", 3, -27, group=G)
def pencil(i, r):
    d = [.3, .4, .24][i]
    n = N(d)
    st = np.abs(np.sin(np.pi * [3, 5, 2][i] * T(n) / d)) ** .7
    return norm(noise(n, lambda f, t: bell(f, 1900, 1700) + .25 * bell(f, 4000, 2500), r) * st * np.clip(.7 + .4 * wobble(n, 90, r), .1, 2)) * env(n, .01, .04)


@sfx("sfx.eraser", "something is rubbed out", 1, -23, "Something is being erased", group=G)
def eraser(i, r):
    n = N(.9)
    st = np.abs(np.sin(np.pi * 5 * T(n) / .9)) ** .6
    return norm(noise(n, lambda f, t: bell(f, 650, 700) + .12 * bell(f, 2600, 2000), r)) * st * env(n, .02, .08) + .1 * tone(300 + 120 * st, lambda k, f: 1 / k, 3000, 5) * st * env(n, .02, .08)


@sfx("sfx.page", "page turn", 3, -24, group=G)
def page(i, r):
    d = [.42, .36, .5][i]
    return mix(d + .1, (0, sweep(d, [1500, 1700, 1300][i], r, .5, .25), .8), (0, crackle(d, r, 1700, 26, ((0, .5), (.4, .7), (.8, 1), (1, .1))), .5), (d * .85, thump(170, .1, r, .5), .3))


@sfx("sfx.typewriter", "one typed letter, for text that appears", 4, -29, group=G)
def typewriter(i, r):
    n = N(.08)
    f = [1150, 1300, 1020, 1230][i]
    return fade(modes(n, [(f, 1, .008), (f * 2.2, .5, .005), (f * .3, .9, .012)]) + .4 * norm(hiss(n, 900, 5000, r)) * dec(n, .004), .02)


@sfx("sfx.bell", "large bell", 2, -16, "A bell rings", far=48, group=G)
def bell_big(i, r):
    return reverb(church([48, 52][i], 4.0), 1.8, .2, r, .4)


@sfx("sfx.bell_small", "hand bell, shop bell, call bell", 3, -22, group=G)
def bell_small(i, r):
    return reverb(church([79, 81, 76][i], 1.3), .6, .15, r, .1)


@sfx("sfx.clock_tick", "clock ticks", 4, -29, group=G)
def clock_tick(i, r):
    n = N(.07)
    f = [1650, 1250, 1720, 1300][i]
    return fade(modes(n, [(f, 1, .007), (f * 2.13, .4, .004), (f * .52, .6, .01)]) + .25 * norm(hiss(n, 1500, 6000, r)) * dec(n, .002), .02)


@sfx("sfx.clock_strike", "a clock strikes", 1, -19, "A clock strikes", group=G)
def clock_strike(i, r):
    return reverb(mix(2.4, (0, clock_tick(1, r), .4), (.03, church(57, 2.2), 1)), 1.2, .2, r, .3)


@sfx("sfx.string", "the Worldsmith's cord is plucked", 2, -20, "A cord hums", group=G)
def string(i, r):
    n = N(1.8)
    f = midi([43, 50][i])
    x = sum(np.sin(np.pi * k * .27) / k ** 1.2 * np.exp(-T(n) / 1.1 * (1 + k * .3)) * np.sin(TAU * f * k * np.sqrt(1 + 2e-4 * k * k) * T(n) + k) for k in range(1, 24))
    return reverb(x * env(n, .002, .4), 1.6, .3, r, .5)


@sfx("sfx.knock", "somebody knocks", 2, -18, "Knocking", group=G)
def knock(i, r):
    k = lambda f: sat(modes(N(.2), [(f, 1, .035), (f * 2.2, .5, .02), (f * 4, .25, .01)], .3, .01), 1.6)
    return reverb(mix(.9, (0, k(180), .9), (.19, k(176), 1), (.38 if i else .57, k(170), .9)), .5, .18, r, .1)


@sfx("sfx.creak", "old door, old wood, rope under load", 3, -23, group=G)
def creak(i, r):
    d = [.9, .6, 1.2][i]
    n = N(d)
    rate = [30, 46, 24][i] * np.clip(curve(n, (0, .6), (.4, 1.4), (1, .5)) * (1 + .12 * wobble(n, 7, r)), .2, 3)
    pulse = np.exp(-(np.cumsum(rate) / SR % 1) * 7)
    f = [520, 700, 430][i]
    ph = np.sin(TAU * np.cumsum(f * (1 + .15 * wobble(n, 5, r))) / SR) + .5 * np.sin(TAU * np.cumsum(f * 2.3 * (1 + .1 * wobble(n, 5, r))) / SR)
    return norm(ph * pulse + .5 * norm(band(n, f * 1.6, 700, r)) * pulse) * curve(n, (0, 0), (.15, 1), (.8, .7), (1, 0))


@sfx("sfx.gate_hum", "gateway hums, loops", 1, -24, "A gateway hums", loop=True, group=G)
def gate_hum(i, r):
    n = N(6)
    t = T(n)
    x = sum(a * np.sin(TAU * round(midi(m) * 6) / 6 * t + 1.2 * np.sin(TAU * c / 6 * t)) * (1 + .4 * np.sin(TAU * c / 6 * t + m)) for m, a, c in ((36, .8, 1), (43, 1, 2), (48, .8, 1), (55, .5, 3), (62, .3, 2), (67, .16, 5), (74, .1, 4)))
    air = loop_noise(n, lambda f: bell(f, 700, 500) + .3 * bell(f, 1900, 700), r) * (1 + loop_wob(n, 9, r, .35))
    return norm(x) + .22 * air


@sfx("sfx.gate_pass", "through the gateway", 1, -15, group=G)
def gate_pass(i, r):
    d = 2.4
    n = N(d)
    rush = norm(noise(n, lambda f, t: bell(f, 250 * 9 ** np.minimum(t / 1.1, 1) * np.exp(-np.maximum(t - 1.1, 0) * 1.6), 700), r)) * curve(n, (0, 0), (.45, 1), (.55, .7), (1, 0))
    up = sum(tone(midi(m) * curve(n, (0, .5), (.46, 1), (1, 1), log=True), lambda k, f: 1 / k ** 1.8, 6000, 6) for m in (48, 55, 62)) * curve(n, (0, 0), (.45, 1), (1, 0))
    return reverb(mix(d, (0, rush, .8), (0, norm(up), .5), (1.08, thump(55, .8, r, .2), .9), *[(1.1 + .05 * j, chime(m, 1.2, .3), .25) for j, m in enumerate((67, 76, 74, 79))]), 1.8, .3, r, .6)


@sfx("sfx.gate_open", "a new gateway opens", 1, -14, "A gateway opens", far=48, group=G)
def gate_open(i, r):
    d = 3.2
    n = N(d)
    pad = sum(wave(midi(m) * vib(n, 4.5, .08, .2, m), lambda k, f: k ** -1.1 * bell(f, 600, 1200)) for m in (36, 43, 48, 55, 59, 62)) * curve(n, (0, 0), (.5, 1), (1, 0))
    return reverb(mix(d, (0, norm(pad), .8), (0, grains(1.6, r, 90, 200, 2500, 400, 1500, .014, ((0, .3), (.7, 1), (1, 0))), .5), (1.55, sat(thump(48, 1.2, r, .4), 2), 1), (1.55, church(55, 1.6), .4),
                      *[(1.6 + .07 * j, chime(m, 1.4, .3), .3) for j, m in enumerate((67, 71, 74, 79))]), 2, .3, r, .8)


@sfx("sfx.forge_hammer", "hammer on the anvil", 4, -17, group=G)
def forge_hammer(i, r):
    f = [760, 820, 710, 790][i]
    n = N(.8)
    x = modes(n, [(f, 1, .16), (f * 1.004, .5, .15), (f * 1.98, .5, .1), (f * 2.74, .4, .07), (f * 4.1, .15, .035)])
    return fade(reverb(mix(.8, (0, x, .8), (0, thump(140, .2, r, 1), .9), (.09, x, .1)), .6, .15, r, .1), .3)


@sfx("sfx.forge_done", "a piece of gear is finished", 1, -17, group=G)
def forge_done(i, r):
    return reverb(mix(1.9, (0, forge_hammer(0, r), .7), (.16, forge_hammer(1, r), .8), (.36, norm(steam(1, r)), .25), *[(.38 + .07 * j, chime(m, 1.3, .4), .4) for j, m in enumerate((67, 72, 79, 84))]), 1, .2, r, .3)


@sfx("sfx.gear", "machine turns one notch", 3, -23, group=G)
def gear(i, r):
    n = N(.16)
    f = [330, 390, 290][i]
    return fade(mix(.3, (0, modes(n, [(f, 1, .02), (f * 2.7, .7, .014), (f * 5.2, .3, .008)])), (.055, modes(n, [(f * 1.3, 1, .02), (f * 3.1, .5, .012)]), .7), (0, norm(hiss(n, 600, 3500, r)) * dec(n, .01), .4)))


@sfx("sfx.lever", "lever, switch, valve wheel", 2, -21, group=G)
def lever(i, r):
    return mix(.4, (0, creak(1, r)[:N(.16)] * env(N(.16), .01, .02), .4), (.13, clang([210, 250][i], .25, r, .5), .7), (.13, thump(120, .2, r, .5), .8))


@sfx("sfx.build", "a house unfolds, blocks fly into place", 2, -18, group=G)
def build(i, r):
    parts = [(1.1 * (j / 14) ** .8, hit_wood(int(r.integers(3)), r), r.uniform(.3, .8)) for j in range(14)]
    return reverb(mix(1.6, *parts, (0, sweep(1.1, 700, r, .6, .3), .5), (1.15, thump(80, .4, r, .4), 1), (1.17, chime(72, .4, .1), .1)), .6, .15, r, .1)


@sfx("sfx.collapse", "a wall or bridge comes down", 1, -13, "Something collapses", far=48, group=G)
def collapse(i, r):
    parts = [(r.uniform(0, 1.4) ** 1.2, hit_stone(int(r.integers(3)), r), r.uniform(.2, .8)) for _ in range(26)]
    return fade(reverb(mix(2.4, *parts, *[(t, sat(thump(f, .8, r, .5), 2), .8) for t, f in ((.05, 55), (.5, 48), (1.05, 42))], (0, norm(shockwave(0, r)), .4)), 1, .2, r, .3), .5)


@sfx("sfx.rumble", "the ground shakes, something moves below", 1, -16, "The ground rumbles", far=48, group=G)
def rumble(i, r):
    n = N(2.6)
    x = noise(n, lambda f, t: bell(f, 70, 90) + .25 * bell(f, 190, 160), r) * np.clip(1 + .5 * wobble(n, 9, r), .1, 2.5)
    return norm(x) * curve(n, (0, 0), (.25, 1), (.6, .9), (1, 0)) + .25 * grains(2.6, r, 70, 200, 2500, 300, 1400, .012, ((0, 0), (.4, 1), (1, 0)))


@sfx("sfx.horn", "ship's horn, signal horn", 1, -15, "A horn sounds", far=64, group=G)
def horn(i, r):
    n = N(2.2)
    x = sum(wave(midi(m) * curve(n, (0, .94), (.08, 1), (.92, 1), (1, .95)) * (1 + .002 * wobble(n, 9, r)), lambda k, f: k ** -.5 * (bell(f, 240, 300) + .4 * bell(f, 700, 600)), fmax=4000) for m in (38, 45, 46))
    return reverb(norm(x) * curve(n, (0, 0), (.08, 1), (.85, .9), (1, 0)), 2.2, .3, r, .9)


@sfx("sfx.whistle", "two-finger whistle, calls companions", 1, -21, group=G)
def whistle(i, r):
    n = N(.75)
    f0 = curve(n, (0, 1250), (.18, 1750), (.4, 1700), (.45, 1250), (.75, 2050), (1, 1900), log=True)
    a = curve(n, (0, 0), (.06, 1), (.36, .9), (.43, .15), (.5, 1), (.85, .8), (1, 0))
    return reverb((tone(f0, lambda k, f: [1, .06][k - 1], kmax=2) + .07 * norm(band(n, 1800, 900, r))) * a, .9, .2, r, .3)


@sfx("sfx.lamp", "a lamp is lit", 1, -23, group=G)
def lamp(i, r):
    return mix(.9, (0, norm(fire(0, r)[:N(.5)]) * env(N(.5), .01, .3), .5), (.05, chime(74, .8, .1), .45), (0, click(0, r), .3))


@sfx("sfx.coin", "coins change hands", 5, -23, group=G)
def coin(i, r):
    one = lambda f, d: rung(N(d), f, ((1, 1, d * .3), (1.013, .5, d * .25), (1.52, .6, d * .17), (2.61, .35, d * .08)), r) + .2 * hiss(N(d), 3000, 8000, r) * dec(N(d), .002)
    f = 1950 * V[i]
    return fade(mix(.6, (0, one(f, .45), .7), (r.uniform(.055, .08), one(f * 1.26, .45)), (r.uniform(.17, .24), one(f * 1.1, .3), .25), (r.uniform(.27, .33), one(f * 1.33, .2), .12), (0, thump(300, .06, r, .3), .15)), .12)


@sfx("sfx.shop", "a purchase", 1, -21, group=G)
def shop(i, r):
    return mix(1.0, (0, gear(0, r), .5), (.12, chime(84, .8, .5), .7), (.13, coin(0, r), .4), (.2, coin(2, r), .3))


@sfx("sfx.collect", "a collectible is found", 3, -19, group=G)
def collect(i, r):
    up = [0, 2, -3][i]
    n = N(1.7)
    halo = sum(wave(midi(m + up) * vib(n, 5, .1, .1, m), lambda k, f: k ** -2.0) for m in (60, 67, 74)) * curve(n, (0, 0), (.3, 1), (1, 0))
    return mix(2.4, (0, tines(1.7, [m + up for m in (72, 79, 81, 88)], .09, r, 1.4, .32, 1.2, .3)), (0, reverb(norm(halo), 1.2, .3, r, .4), .14))


@sfx("sfx.secret", "a hidden place or fact is found", 1, -20, group=G)
def secret(i, r):
    return tines(1.8, [63, 69, 72, 78, 84], .13, r, 1.8, .4, 1.1, .1)


@sfx("sfx.pickup", "a quest item is picked up", 4, -24, group=G)
def pickup(i, r):
    return reverb(mix(.45, (0, chime([79, 81, 76, 83][i], .4, .3), .6), (.045, chime([86, 88, 83, 90][i], .35, .2), .3), (0, smack(i, r, .1, 260, 1400, .006, .4, 1.4), .35)), .4, .15, r, .1)


@sfx("sfx.step_paper", "footsteps on paper", 4, -29, group=G)
def step_paper(i, r):
    return mix(.2, (0, crackle(.17, r, [1300, 1500, 1200, 1400][i], 16, ((0, 1), (.4, .4), (1, .1))), .8), (0, thump(130, .1, r, .1), .5))


def tread(i, r, low, d=.75):
    """Heel, then ball of a very heavy foot, and the ground that answers."""
    n = N(d)
    k = V[i]
    sub = np.sin(TAU * np.cumsum(low * k + 45 * dec(n, .025)) / SR) * dec(n, .11)
    x = sub + .5 * norm(noise(n, lambda f, t: 1 / (1 + (f / (180 + 1300 * np.exp(-t / .025))) ** 2) * (f > 40), r)) * dec(n, .05)
    at = N(r.uniform(.055, .08))
    x[at:] += .45 * x[:n - at]
    return sat(x, 2) + .16 * norm(grains(d, r, 36, 250, 3500, 500, 2200, .007, ((0, .2), (.2, 1), (1, .02))))


@sfx("sfx.step_beast", "footstep of a big creature", 5, -17, far=32, group=G)
def step_beast(i, r):
    n = N(.75)
    pad = norm(noise(n, lambda f, t: bell(f, 380 * V[i], 420), r)) * np.exp(-((T(n) - .05) / .04) ** 2)
    return fade(reverb(tread(i, r, 46) + .3 * pad, .4, .12, r, .1), .2)


@sfx("sfx.step_stone", "footstep of a stone giant", 5, -16, far=32, group=G)
def step_stone(i, r):
    grind = norm(noise(N(.5), lambda f, t: bell(f, 420, 420) + .3 * bell(f, 1300, 700), r)) * np.clip(1 + .8 * wobble(N(.5), 40, r), 0, 3) * np.hanning(N(.5))
    return fade(reverb(mix(.95, (0, tread(i, r, 38)), (.02, hit_stone(i, r), .5), (.12, grind, .18), (.2, hit_stone((i + 2) % 5, r), .12)), .5, .15, r, .15), .25)


@sfx("sfx.step_metal", "footstep of a machine", 5, -17, far=32, group=G)
def step_metal(i, r):
    n = N(.8)
    plate = rung(n, 172 * V[i], ((1, 1, .13), (1.53, .7, .1), (2.31, .6, .08), (3.4, .35, .05), (5.2, .2, .025)), r)
    hiss_ = norm(noise(N(.3), lambda f, t: bell(f, 2300, 1900), r)) * curve(N(.3), (0, 0), (.1, 1), (1, 0)) ** 1.5
    return fade(reverb(mix(.9, (0, tread(i, r, 44), .9), (0, plate, .45), (r.uniform(.1, .14), hit_metal(i, r), .16), (.22, hiss_, .07)), .5, .15, r, .15), .25)


@sfx("sfx.step_wood", "footstep of something wooden", 5, -18, far=32, group=G)
def step_wood(i, r):
    return fade(reverb(mix(.9, (0, tread(i, r, 52), .8), (0, hit_wood(i, r), .75), (.07, hit_wood((i + 1) % 5, r), .35), (.12, creak(i % 3, r)[:N(.45)] * np.hanning(N(.45)), .16)), .4, .12, r, .1), .2)


@sfx("sfx.chest", "a chest opens", 3, -20, group=G)
def chest(i, r):
    lid = creak([1, 0, 1][i], r)[:N(.6)] * env(N(.6), .05, .2)
    return reverb(mix(1.3, (0, gear(i, r), .55), (.03, thump(150, .15, r, .4), .4), (.12, lid, .42), (.62, hit_wood(i, r), .5), (.62, thump(85 * V[i], .3, r, .2), .7), (.68, chime(72, .55, .1), .14), (.76, chime(79, .5, .1), .12)), .6, .16, r, .2)


@sfx("sfx.clank", "metal falls or locks", 4, -18, group=G)
def clank(i, r):
    return fade(reverb(mix(.8, (0, hit_metal(i, r), 1), (r.uniform(.09, .13), hit_metal((i + 1) % 5, r), .5), (r.uniform(.2, .25), hit_metal((i + 2) % 5, r), .22), (0, thump(120, .25, r, .3), .6)), .5, .14, r, .1), .3)


@sfx("sfx.crack", "stone or ice cracks", 4, -18, group=G)
def crack(i, r):
    n = N(.6)
    run = mix(.6, *[(t, rung(N(.06), r.uniform(700, 2400), ((1, 1, .006), (1.7, .6, .005), (2.9, .3, .003)), r), a) for t, a in zip(np.sort(r.uniform(0, .3, 14)), np.linspace(.8, .12, 14))])
    return fade(reverb(sat(mix(.6, (0, hit_stone(i, r)), (0, run, .8), (0, thump(95 * V[i], .4, r, .6), .9)), 1.8), .5, .15, r, .15), .2)


@sfx("sfx.roar", "a big creature roars, pitch 0.6 to 1.3", 3, -13, "Something roars", far=48, group=G)
def roar(i, r):
    d = [1.6, 1.9, 1.4][i]
    F = [(((0, 380), (.25, 780), (.7, 620), (1, 300)), 220, 1), (((0, 900), (.25, 1350), (1, 800)), 320, .75), (((0, 2100), (1, 1900)), 500, .25)]
    pts = ((0, .75), (.15, 1.25), (.6, 1.05), (1, .55))
    x = throat(96 * V[i], d, r, pts, F, .55, 31, .55, .22) + .7 * throat(62 * V[i], d, r, pts, F, .6, 23, .5, .15)
    n = len(x)
    return reverb(sat(x, 2.2) * curve(n, (0, 0), (.08, .9), (.3, 1), (.7, .7), (1, 0)) + .35 * mix(n / SR, (0, thump(48, .8, r, .1))), 1.4, .26, r, .5)


# ---------------------------------------------------------------- tools, drinks, doors, new places
@sfx("sfx.door", "a heavy door opens or falls shut", 3, -18, group=G)
def door(i, r):
    k = V[i]
    return reverb(mix(1.2, (0, gear(i, r), .3), (.05, creak([1, 0, 1][i], r)[:N(.5)] * env(N(.5), .04, .15), .3), (.5, thump(72 * k, .5, r, .3), 1), (.5, hit_wood(i, r), .8), (.56, hit_metal(i, r), .22)), .8, .18, r, .3)


@sfx("sfx.crank", "a crank or spring is wound one turn", 4, -22, group=G)
def crank(i, r):
    n = N(.05)
    tooth = lambda q: rung(n, 760 * V[i] * q, ((1, 1, .008), (2.3, .6, .005), (4.1, .3, .003)), r) + .3 * norm(hiss(n, 1200, 5000, r)) * dec(n, .003)
    return fade(mix(.36, *[(j * .042 + r.uniform(0, .006), tooth(1 + .03 * j), .6 + .08 * j) for j in range(5)], (.21, thump(170 * V[i], .12, r, .4), .5), (0, creak(1, r)[:N(.26)] * np.hanning(N(.26)), .18)))


@sfx("sfx.cork", "a cork leaves a bottle", 3, -20, group=G)
def cork(i, r):
    n = N(.2)
    f0 = 420 * V[i] * (1 + 1.4 * np.exp(-T(n) / .012))
    pop_ = np.sin(TAU * np.cumsum(f0) / SR) * dec(n, .022) + .5 * norm(hiss(n, 900, 5000, r)) * dec(n, .004)
    rub = norm(noise(N(.09), lambda f, t: bell(f, 900 + 5000 * t, 500), r)) * curve(N(.09), (0, 0), (.9, 1), (1, 0))
    fizz = grains(.35, r, 40, 1800, 7000, 2500, 5500, .002, ((0, 1), (1, 0)))
    return fade(mix(.5, (0, rub, .25), (.085, pop_, 1), (.12, norm(fizz), .13)))


@sfx("sfx.gulp", "somebody drinks: glug, glug", 4, -21, group=G)
def gulp(i, r):
    out = []
    at = 0
    for j in range([2, 3, 2, 3][i]):
        n = N(r.uniform(.12, .16))
        f0 = curve(n, (0, 230 * V[i]), (.55, 520 * V[i] * (1 + .08 * j)), (1, 380 * V[i]), log=True)
        blob = np.sin(TAU * np.cumsum(f0) / SR) * np.hanning(n) ** .7 + .3 * norm(band(n, 700, 500, r)) * np.hanning(n) + .35 * np.sin(TAU * np.cumsum(f0 * .5) / SR) * np.hanning(n)
        out.append((at, blob, 1 - .1 * j))
        at += r.uniform(.19, .24)
    return fade(mix(at + .15, *out))


@sfx("sfx.sizzle", "something meets a hot pan, a forge or lava", 3, -23, group=G)
def sizzle(i, r):
    d = 1.3
    n = N(d)
    x = norm(noise(n, lambda f, t: bell(f, 2600 * V[i], 2400) * (f > 500) + .3 * bell(f, 900, 500), r)) * np.clip(1 + .5 * wobble(n, 60, r), .1, 2) * curve(n, (0, 0), (.02, 1), (.2, .5), (1, 0))
    return .6 * x + .5 * norm(grains(d, r, 130, 900, 6000, 1400, 4200, .002, ((0, 1), (1, .1))))


@sfx("sfx.splash", "something falls into water", 3, -19, group=G)
def splash(i, r):
    d = 1.0
    n = N(d)
    k = V[i]
    body = norm(noise(n, lambda f, t: bell(f, 500 * k + 1500 * np.exp(-t / .07), 900), r)) * curve(n, (0, 0), (.015, 1), (.12, .45), (1, 0)) ** 1.4
    drops = mix(d, *[(at, np.sin(TAU * np.cumsum(f * (1 + 2.2 * T(N(.05)) / .05 * .3)) / SR) * dec(N(.05), .012), a) for at, f, a in zip(r.uniform(.08, .85, 16), r.uniform(600, 2100, 16), r.uniform(.05, .3, 16))])
    return fade(body + .7 * thump(110 * k, d, r, .1) + drops)


@sfx("sfx.dig", "a big tool takes a whole piece out of the wall", 4, -18, group=G)
def dig(i, r):
    return fade(mix(.7, (0, smack(i, r, .3, 95, 1200, .02, 1, 2.4), 1), (0, hit_metal(i, r), .22), (.03, hit_stone(i, r), .7), (.09, hit_stone((i + 2) % 4, r), .3), (.05, norm(grains(.6, r, 70, 300, 4500, 600, 2600, .007, ((0, 1), (1, .02)))), .35)))


@sfx("sfx.hook", "a hook or a line is thrown and bites", 3, -20, group=G)
def hook(i, r):
    n = N(.2)
    line = norm(noise(n, lambda f, t: bell(f, 1500 + 6000 * t, 700), r)) * np.hanning(n)
    links = mix(.3, *[(j * .024, rung(N(.05), 1500 * V[i] * r.uniform(.9, 1.1), ((1, 1, .008), (2.7, .4, .004)), r), .3) for j in range(8)])
    return fade(mix(.65, (0, whip(.2, 1700 * V[i], r), .5), (0, line, .25), (.02, links, .4), (.22, hit_metal(i, r), .7), (.22, thump(140 * V[i], .2, r, .3), .6)))


@sfx("sfx.reel", "a line is wound in", 3, -24, group=G)
def reel(i, r):
    d = .7
    rate = curve(N(d), (0, 24), (.5, 38), (1, 30)) * V[i]
    at = np.flatnonzero(np.diff(np.floor(np.cumsum(rate) / SR))) / SR
    clicks = mix(d, *[(a, rung(N(.03), 1250 * V[i], ((1, 1, .005), (2.4, .5, .003)), r), r.uniform(.6, 1)) for a in at if a < d - .04])
    return clicks + .16 * norm(band(N(d), 420, 260, r)) * np.hanning(N(d))


@sfx("sfx.equip", "armour, a ring or a belt is put on", 4, -23, group=G)
def equip(i, r):
    cloth = norm(noise(N(.22), lambda f, t: bell(f, 1100 * V[i], 1000), r)) * np.hanning(N(.22))
    return fade(mix(.55, (0, cloth, .5), (.12, hit_metal(i, r), .28), (.16, hit_soft(i, r), .4), (.2, rung(N(.12), 1050 * V[i], ((1, 1, .014), (2.6, .5, .008)), r), .4), (.24, chime(79, .28, .1), .06)))


@sfx("sfx.buzz", "a swarm of small insects with opinions", 3, -23, group=G)
def buzz(i, r):
    d = 1.1
    n = N(d)
    x = 0
    for j in range(7):
        f0 = r.uniform(170, 260) * V[i] * (1 + .05 * wobble(n, 7, r))
        x = x + tone(f0, lambda k, f: k ** -1.0 * (.3 + bell(f, 900, 900)), 5000, 18) * np.clip(1 + .8 * wobble(n, 3, r), 0, 2) * r.uniform(.4, 1)
    return norm(x) * curve(n, (0, 0), (.15, 1), (.7, .8), (1, 0))


@sfx("sfx.cluck", "a hen, or somebody who is one for now", 4, -21, group=G)
def cluck(i, r):
    out = []
    at = 0
    for j in range([2, 3, 1, 3][i]):
        last = j == [2, 3, 1, 3][i] - 1
        n = N(.24 if last else .09)
        f0 = curve(n, (0, 420), (.3, 760 if last else 560), (1, 430), log=True) * V[i]
        x = tone(f0, lambda k, f: k ** -.8 * (bell(f, 1100, 500) + .6 * bell(f, 2500, 700)), 6000, 14) * curve(n, (0, 0), (.08, 1), (.5, .6), (1, 0))
        out.append((at, x + .1 * norm(band(n, 1800, 900, r)) * np.hanning(n), 1 if last else .7))
        at += r.uniform(.12, .17)
    return fade(mix(at + .2, *out))


# ---------------------------------------------------------------- comic words

G = "Comic words"


@sfx("sfx.bonk", "BONK!", 4, -16, group=G)
def bonk(i, r):
    f = [410, 350, 480, 300][i]
    n = N(.42)
    x = modes(n, [(f, 1, .055), (f * 1.48, .5, .04), (f * 2.76, .45, .025), (f * 4.3, .2, .014), (f * .5, .5, .05)], .35, .012)
    return reverb(sat(x + modes(n, [(f * 6.13, .05, .1)]) + .4 * hiss(n, 600, 4500, r) * dec(n, .005), 1.8), .3, .12, r, 0) * env(n, .0008, .1)


@sfx("sfx.boing", "BOING!", 3, -18, group=G)
def boing(i, r):
    f, rate, d, up = [(130, 9, .85, 1.5), (175, 12, .65, 1.8), (98, 7, 1.1, 1.35)][i]
    n = N(d)
    t = T(n)
    osc = np.sin(TAU * rate * (t + .25 * t * t))
    f0 = f * curve(n, (0, 1), (1, up), log=True) * 2 ** (.42 * osc * np.exp(-t * 2.6 / d))
    F = 1000 * 2 ** (1.1 * osc * np.exp(-t * 1.5 / d)) + 200
    x = voice(f0, [(F, 260, 1.3), (F * 2.4, 500, .4), (350, 300, .5)], .6, 8000)
    return (norm(x) * dec(n, d * .33) + .25 * modes(n, [(f * 5.1, 1, .03), (f * 8.7, .6, .02)])) * env(n, .002, .08)


@sfx("sfx.honk", "HONK!", 3, -17, group=G)
def honk(i, r):
    n = N([.34, .42, .26][i])
    f0 = [262, 220, 311][i] * curve(n, (0, .7), (.07, 1.04), (.2, 1), (.8, .97), (1, .72)) * (1 + .006 * wobble(n, 45, r))
    x = voice(f0, [(620, 260, 1), (1150, 260, 1.1), (2300, 500, .5), (3600, 800, .15)], .5, 9000)
    return sat(norm(x) + .05 * band(n, 1500, 2000, r), 1.6) * env(n, .012, .05)


@sfx("sfx.splat", "SPLAT!", 3, -17, group=G)
def splat(i, r):
    d = .45
    n = N(d)
    c = [500, 620, 420][i]
    x = norm(noise(n, lambda f, t: bell(f, c + 1500 * np.exp(-t / .03), 900), r)) * dec(n, .06)
    drops = [(r.uniform(.05, .32), np.sin(TAU * np.cumsum(curve(N(.05), (0, 300), (1, 900), log=True) * r.uniform(.7, 1.5)) / SR) * np.hanning(N(.05)), r.uniform(.05, .22)) for _ in range(9)]
    return fade(sat(mix(d, (0, x), (0, thump(120, .2, r, .2), .7), *drops), 1.6))


@sfx("sfx.whoosh", "WHOOSH!", 3, -19, group=G)
def whoosh(i, r):
    return sweep([.42, .34, .6][i], [1500, 1900, 1000][i], r)


@sfx("sfx.pop", "POP!", 3, -19, group=G)
def pop(i, r):
    n = N([.11, .09, .14][i])
    lo, hi = [(320, 1150), (450, 1500), (220, 850)][i]
    x = np.sin(TAU * np.cumsum(curve(n, (0, lo), (.4, hi), (1, hi * 1.1), log=True)) / SR) * dec(n, n / SR * .22)
    return (x + .4 * hiss(n, 900, 5000, r) * dec(n, .0025)) * env(n, .001, .02)


@sfx("sfx.poof", "POOF! Gone in a cloud", 2, -20, group=G)
def poof(i, r):
    n = N(.5)
    return norm(noise(n, lambda f, t: bell(f, 500 + 900 * np.exp(-t / .05), 1100), r)) * curve(n, (0, 0), (.05, 1), (.3, .4), (1, 0)) + .4 * np.pad(pop(2, r), (0, n - N(.14)))


@sfx("sfx.squeak", "SQUEAK!", 3, -21, group=G)
def squeak(i, r):
    f = [900, 1050, 780][i]

    def sq(f, d):
        n = N(d)
        f0 = f * curve(n, (0, .62), (.12, 1.02), (.5, 1), (.85, .97), (1, .7)) * (1 + .01 * wobble(n, 60, r))
        return norm(tone(f0, lambda k, g: [1, .5, .35, .12, .06][k - 1], 9000, 5)) * env(n, .012, .05)
    return mix(.34, (0, sq(f, .16)), (.185, sq(f * 1.28, .12), .55))


@sfx("sfx.clang", "CLANG!", 2, -17, group=G)
def clang_word(i, r):
    return fade(reverb(sat(clang([290, 340][i], .9, r, .9), 1.4), .6, .15, r, .1), .4)


@sfx("sfx.crash", "CRASH! Pans, crates, dignity", 2, -15, group=G)
def crash(i, r):
    parts = [(r.uniform(0, .6), [hit_wood, hit_metal, forge_hammer][int(r.integers(3))](int(r.integers(3)), r), r.uniform(.2, .7)) for _ in range(12)]
    return fade(reverb(mix(1.5, (0, thump(80, .4, r, .8), 1), *parts, (.9, ping(1500, .4, r), .15), (1.05, ping(1500, .4, r), .1)), .5, .12, r, .05), .3)


@sfx("sfx.thud", "THUD!", 3, -16, group=G)
def thud(i, r):
    return fade(sat(thump([78, 88, 70][i], .4, r, .35, 1.6), 2.2), .15)


@sfx("sfx.crunch", "CRUNCH!", 3, -20, group=G)
def crunch(i, r):
    return norm(grains(.28, r, 60, 500, 5000, 800, 3200, .007, ((0, 1), (.4, .5), (.5, .9), (1, .1)))) + .4 * np.pad(thump(150, .15, r, .2), (0, N(.28) - N(.15)))


@sfx("sfx.slide_up", "slide whistle up", 1, -23, group=G)
def slide_up(i, r):
    n = N(.65)
    f0 = curve(n, (0, 380), (.78, 1350), (1, 1350), log=True) * vib(n, 7, .4, .4)
    return (tone(f0, lambda k, f: [1, .12, .14, .03][k - 1], 9000, 4) + .06 * norm(hiss(n, 800, 4000, r))) * env(n, .025, .07)


@sfx("sfx.slide_down", "slide whistle down", 1, -23, group=G)
def slide_down(i, r):
    n = N(.8)
    f0 = curve(n, (0, 1450), (.85, 330), (1, 300), log=True) * vib(n, 7, .3, .4)
    return (tone(f0, lambda k, f: [1, .12, .14, .03][k - 1], 9000, 4) + .06 * norm(hiss(n, 800, 4000, r))) * env(n, .025, .1)


@sfx("sfx.ding", "DING! An idea, a finished pie", 1, -20, group=G)
def ding(i, r):
    return fade(reverb(chime(86, 1.1, .6), .6, .15, r, .1), .3)


# ---------------------------------------------------------------- the hum, note by note

G = "The hum, one note at a time"


def hum_voice(m, d, r, size=1.0):
    n = N(d)
    f0 = midi(m) * curve(n, (0, .97), (.12, 1), (1, .995)) * vib(n, 5, .22, .25) * 2 ** (wobble(n, 6, r) * .008)
    x = wave(f0, lambda k, f: k ** -1.1 * (bell(f, 270 * size, 160) + .1 * bell(f, 1000 * size, 300) + .04 * bell(f, 2300, 500)), fmax=5000)
    return norm(x) * env(n, .07, .16) + .012 * norm(band(n, 900, 900, r)) * env(n, .05, .1)


for _k, _m in enumerate(HUM, 1):
    sfx(f"sfx.hum_{_k}", "hummed" + (", the note that brings it home" if _k == 7 else ""), 1, -21, group=G)(lambda i, r, m=_m: reverb(hum_voice(m - 12, .75, r), 1, .2, r, .3))
    sfx(f"sfx.hum_bell_{_k}", "the same note as a street bell", 1, -19, group=G)(lambda i, r, m=_m: reverb(church(m, 2.2), 1.2, .18, r, .3))


# ---------------------------------------------------------------- creatures

G = "Creature voices"
KINDS = {}


def kind(name, words, idle=-26, hurt=-20, death=-18):
    """Registers voice.<name>.idle (3), .hurt (3), .death (1). The function gets (what, variant, rng)."""
    def deco(fn):
        for what, n, db, w in zip(("idle", "hurt", "death"), (3, 3, 1), (idle, hurt, death), words):
            sfx(f"voice.{name}.{what}", w.lower(), n, db, w, group=G)(lambda i, r, what=what: fn(what, i, r))
        KINDS[name] = fn
        return fn
    return deco


def throat(f, d, r, pts, F, rough=.4, rate=38, tilt=.7, br=.1):
    """Animal throat: pitch curve, moving formants [(points, width, gain)], roughness at half pitch."""
    n = N(d)
    f0 = f * curve(n, *pts) * (1 + .012 * wobble(n, 40, r))
    fs = [(curve(n, *p), bw, g) for p, bw, g in F]
    x = norm(voice(f0, fs, tilt, 6000))
    x = x * (1 + rough * np.sin(TAU * rate * T(n) + 1.5 * wobble(n, 12, r)))
    return sat(x + br * norm(noise(n, lambda g, t: bell(g, 900, 1300), r)), 1.6)


@kind("growl", ("Something growls", "Something snarls", "Something howls and falls"))
def v_growl(what, i, r):
    if what == "idle":
        d = [1.0, .8, 1.3][i]
        x = throat([72, 84, 64][i], d, r, ((0, .85), (.4, 1.1), (1, .8)), [(((0, 330), (.4, 520), (1, 300)), 200, 1), (((0, 900), (.5, 1150), (1, 800)), 300, .6)], .6, 27)
        return x * curve(len(x), (0, 0), (.25, 1), (.7, .8), (1, 0))
    if what == "hurt":
        x = throat([150, 170, 135][i], .35, r, ((0, .9), (.15, 1.3), (1, .8)), [(((0, 500), (.2, 850), (1, 500)), 220, 1), (((0, 1200), (1, 1000)), 300, .8)], .45, 55)
        return x * env(len(x), .012, .15)
    x = throat(150, 1.5, r, ((0, 1), (.12, 1.35), (.5, .9), (1, .45)), [(((0, 500), (.15, 850), (1, 300)), 220, 1), (((0, 1250), (1, 700)), 300, .7)], .5, 40)
    return reverb(x * curve(len(x), (0, 0), (.05, 1), (.6, .5), (1, 0)), .8, .2, r, .3)


@kind("squeak", ("Something squeaks", "Something squeals", "Something squeaks its last"), -28, -22, -20)
def v_squeak(what, i, r):
    def sq(f, d, *pts):
        n = N(d)
        f0 = f * curve(n, *pts) * (1 + .012 * wobble(n, 50, r))
        return norm(tone(f0, lambda k, g: [1, .45, .3, .1, .05][k - 1], 9000, 5)) * env(n, .012, .05)
    if what == "idle":
        f = [850, 980, 720][i]
        return mix(.4, (0, sq(f, .11, (0, .8), (.4, 1.15), (1, .95)), .8), (.15, sq(f * 1.15, .09, (0, .8), (1, 1.1)), .6), *([(.27, sq(f * .95, .1, (0, 1), (1, .8)), .5)] if i else []))
    if what == "hurt":
        return sq([1150, 1300, 1000][i], .22, (0, .7), (.15, 1.2), (1, .75))
    return mix(1.0, (0, sq(1200, .3, (0, .8), (.2, 1.2), (1, .8)), 1), (.33, sq(900, .22, (0, 1), (1, .75)), .7), (.62, sq(620, .32, (0, 1), (1, .55)), .5))


@kind("metal", ("Metal grinds", "Metal clangs", "Something falls to pieces"))
def v_metal(what, i, r):
    if what == "idle":
        d = [.8, .6, 1.0][i]
        x = creak([0, 1, 2][i], r)
        n = len(x)
        ring = modes(n, [(f * [1, 1.15, .88][i], .4, .3) for f in (310, 477, 812, 1160)])
        return norm(x) * .7 + .35 * ring * curve(n, (0, 0), (.1, 1), (1, 0)) + .5 * mix(n / SR, (n / SR * .55, gear(i, r), .7))
    if what == "hurt":
        return fade(sat(mix(.45, (0, clang([330, 390, 290][i], .4, r, .8), 1), (.05, creak(1, r)[:N(.25)] * env(N(.25), .02, .1), .4)), 1.5), .15)
    parts = [(t, clang(f, .7, r, .7), g) for t, f, g in ((0, 300, 1), (.22, 410, .7), (.4, 260, .8), (.62, 530, .5), (.8, 350, .5), (.95, 690, .3), (1.05, 690, .2))]
    return fade(reverb(mix(1.8, *parts, (0, norm(steam(0, r)), .25), (.4, thump(80, .4, r, .4), .8)), .7, .15, r, .2), .4)


@kind("paper", ("Paper rustles behind you", "Paper rips", "Something crumples up"), -26, -21, -19)
def v_paper(what, i, r):
    if what == "idle":
        n = N(.7)
        w = norm(noise(n, lambda f, t: bell(f, 1100 + 500 * np.sin(9 * t + i), 350) + .5 * bell(f, 2300, 500), r)) * curve(n, (0, 0), (.3, 1), (.6, .5), (.75, .9), (1, 0))
        return mix(.75, (0, crackle(.7, r, [1400, 1600, 1250][i], 60), .7), (0, w, .4))
    if what == "hurt":
        return mix(.32, (0, paper_tear(1, r)[:N(.26)] * env(N(.26), .002, .05), 1), (0, thump(230, .1, r, .1), .4))
    return mix(1.2, (0, paper_tear(0, r), .9), (.3, crackle(.8, r, 1500, 130, ((0, 1), (.5, .8), (1, .05))), 1))


@kind("bell", ("Something chimes", "A cracked chime", "The last chime fades"), -25, -20, -18)
def v_bell(what, i, r):
    if what == "idle":
        m = [64, 67, 62][i]
        return reverb(mix(1.2, (0, church(m + 12, 1.0), .6), (.16, church(m + 9, 1.0), .5)), .9, .2, r, .2)
    if what == "hurt":
        x = church([62, 65, 60][i] + 12, .5)
        return fade(sat(x * (1 + .5 * np.sin(TAU * 47 * T(len(x)))), 1.6), .2)
    n = N(2.2)
    x = church(60, 2.2) + .7 * church(66.4, 2.2)
    pos = np.cumsum(curve(n, (0, 1), (.3, .97), (1, .72)))
    return reverb(np.interp(pos, np.arange(n), x) * env(n, .002, .8), 1.4, .25, r, .4)


@kind("stone", ("Stone grinds on stone", "Stone cracks", "Something crumbles"))
def v_stone(what, i, r):
    if what == "idle":
        d = [.9, 1.1, .7][i]
        n = N(d)
        x = noise(n, lambda f, t: bell(f, 170, 180) + .4 * bell(f, 520, 400) + .1 * bell(f, 1500, 900), r) * np.clip(.8 + .6 * wobble(n, 30, r), .05, 2.5)
        return norm(x) * curve(n, (0, 0), (.2, 1), (.7, .7), (1, 0)) + .4 * grains(d, r, 30, 200, 2500, 400, 1600, .01)
    if what == "hurt":
        return mix(.4, (0, hit_stone(i, r), 1), (.03, norm(voice(np.full(N(.25), 95.0), [(260, 200, 1), (600, 300, .4)], .8, 3000)) * dec(N(.25), .08), .6))
    return fade(mix(1.6, *[(t, hit_stone(int(r.integers(3)), r), g) for t, g in ((0, 1), (.18, .8), (.31, .7), (.5, .9), (.62, .4), (.8, .5), (.95, .3), (1.15, .25))], (0, thump(60, .5, r, .3), .8), (.5, thump(52, .6, r, .3), .9)), .3)


@kind("wood", ("Wood creaks", "Wood cracks", "Something falls like a tree"))
def v_wood(what, i, r):
    if what == "idle":
        return mix(1.2, (0, creak([2, 0, 1][i], r), .8), (.3, hit_wood(i, r), .25), (.45, hit_wood((i + 1) % 3, r), .18))
    if what == "hurt":
        return mix(.35, (0, hit_wood(i, r), 1), (.02, grains(.2, r, 24, 500, 4500, 800, 3000, .005, ((0, 1), (1, 0))), .7))
    return fade(reverb(mix(1.9, (0, creak(0, r), .9), (.55, grains(.5, r, 60, 400, 4500, 700, 3000, .006, ((0, .2), (1, 1))), .8), (1.05, sat(thump(70, .6, r, .5), 2), 1), (1.06, hit_wood(2, r), .7), (1.2, hit_wood(0, r), .3)), .6, .12, r, .1), .3)


@kind("ghost", ("Something sighs", "Something wails", "Something lets go"), -26, -21, -19)
def v_ghost(what, i, r):
    d, f, pts = {"idle": ([1.5, 1.2, 1.8][i], [233, 262, 208][i], ((0, .9), (.4, 1.1), (1, .84))), "hurt": (.6, [392, 440, 349][i], ((0, .85), (.2, 1.25), (1, .8))),
                 "death": (2.2, 330, ((0, .9), (.2, 1.2), (1, .5)))}[what]
    n = N(d)
    f0 = f * curve(n, *pts, log=True) * vib(n, 5.5, .5, .1)
    F1, F2 = curve(n, (0, 350), (.4, 600), (1, 330)), curve(n, (0, 800), (.4, 1050), (1, 700))
    x = norm(voice(f0, [(F1, 140, 1), (F2, 160, .6)], 1.0, 4000)) + .5 * norm(noise(n, lambda g, t: bell(g, 700 + 400 * np.sin(np.pi * t / d), 350), r))
    return reverb(x * curve(n, (0, 0), (.3, 1), (.6, .7), (1, 0)), 1.6, .5, r, .5)


@kind("bird", ("Something chirps", "Something squawks", "Something squawks and drops"), -26, -21, -19)
def v_bird(what, i, r):
    def chirp(f, d, a, b, c):
        n = N(d)
        return tone(f * curve(n, (0, a), (.4, b), (1, c), log=True), lambda k, g: [1, .15, .05][k - 1], 9000, 3) * np.hanning(n)

    def squawk(f, d):
        x = throat(f, d, r, ((0, .8), (.15, 1.15), (1, .7)), [(((0, 900), (.3, 1500), (1, 1000)), 350, 1), (((0, 2200), (1, 2000)), 500, .5)], .5, 70, .4, .15)
        return x * env(len(x), .01, .08)
    if what == "idle":
        f = [1500, 1750, 1300][i]
        return reverb(mix(.6, *[(t, chirp(f * m, .08, .8, 1.25, 1), g) for t, m, g in ((0, 1, .8), (.11, 1.12, 1), (.22, 1, .7), (.38, 1.3, .6))[:4 - i % 2]]), .6, .15, r, .1)
    if what == "hurt":
        return squawk([520, 600, 450][i], .24)
    return mix(1.1, (0, squawk(600, .3), 1), (.33, squawk(480, .25), .7), (.65, squawk(360, .35), .5), (.2, sweep(.8, 900, r, .5, .3), .3))


@kind("bug", ("Something clicks", "Something hisses", "Something curls up"), -27, -21, -19)
def v_bug(what, i, r):
    def clicks(d, rate, f, a, b):
        n = N(d)
        ph = np.cumsum(curve(n, (0, a * rate), (1, b * rate))) / SR % 1
        return np.exp(-ph * 9) * (np.sin(TAU * f * T(n)) + .5 * np.sin(TAU * f * 1.61 * T(n))) * env(n, .01, .05)
    if what == "idle":
        f = [1200, 1400, 1050][i]
        return mix(.62, (0, clicks(.24, 34, f, 1, 1.5), .8), (.32, clicks([.14, .26, .2][i], 38, f * 1.1, 1.4, .8), .7))
    if what == "hurt":
        n = N(.3)
        return mix(.32, (0, norm(noise(n, lambda g, t: bell(g, 2600, 1800), r)) * dec(n, .09), .6), (0, clicks(.25, 70, [1000, 1150, 900][i], 1.4, .7), .8), (0, crunch(i, r), .4))
    n = N(1.1)
    return mix(1.2, (0, norm(noise(n, lambda g, t: bell(g, 2600 - 1300 * t, 1600), r)) * dec(n, .3), .5), (0, clicks(1.1, 55, 950, 1.5, .2), .8), (.05, crunch(1, r), .7), (.75, crunch(2, r), .4))


# ---------------------------------------------------------------- people

G = "People"
TALK = [("round and low", 150, 1.0, "bmdgw", "ouoau"), ("warm", 190, 1.08, "mbdnlw", "aouea"), ("quick and light", 235, 1.16, "dbtmjp", "eiaey"), ("small", 280, 1.24, "pmdbtw", "iyeui")]


def talk(v, i, r):
    _, base, size, cons, vows = TALK[v]
    c = cons[i % len(cons)].replace("n", "m").replace("l", "w")
    w = vows[(i * 2 + v) % 5]
    p = 2 ** ([0, 2, -2, 3, -1, 1][i] / 12)
    syl = [(c, w, .13, p, 1)] if i % 3 else [(c, w, .1, p, 1), (cons[(i + 2) % 4], vows[(i + 3) % 5], .1, p * 1.06, .8)]
    x = speak(syl, base, r, size, 1.0, .03, 1.25)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(np.fft.rfft(x) / (1 + (f / 3200) ** 2), len(x)) * env(len(x), .004, .03)


for _v in range(4):
    sfx(f"voice.talk_{_v + 1}", f"one or two gibberish syllables, {TALK[_v][0]}; pitch 0.7 to 1.5", 6, -24, group=G)(lambda i, r, v=_v: talk(v, i, r))


@sfx("voice.laugh", "somebody laughs", 2, -23, "Laughter", group=G)
def laugh(i, r):
    return speak([("h", "ae"[i], .15, 1.25 * .95 ** j, 1 - .1 * j) for j in range(4 + i)], [190, 240][i], r, 1.08, .95, .08, 1.2)


@sfx("voice.hm", "hm, thinking it over", 2, -25, group=G)
def hm(i, r):
    n = N(.42)
    f0 = [170, 215][i] * (curve(n, (0, .95), (.4, .9), (1, 1.25)) if i == 0 else curve(n, (0, 1.15), (1, .85)))
    return norm(wave(f0, lambda k, f: k ** -1.1 * (bell(f, 270, 170) + .1 * bell(f, 1000, 300)), fmax=4000)) * env(n, .05, .14)


@sfx("voice.gasp", "a gasp", 2, -24, group=G)
def gasp(i, r):
    n = N(.35)
    return norm(noise(n, lambda f, t: bell(f, [900, 1150][i] + 900 * t, 500) + .5 * bell(f, 2300, 700), r)) * curve(n, (0, 0), (.6, 1), (.8, .6), (1, 0))


# ---------------------------------------------------------------- places

G = "Ambience, one per world, loops"


def gusts(n, r, c, bw, cyc, depth=.5, wander=.25):
    """Wind whose note wanders: a few fixed noise bands crossfaded by periodic curves."""
    out = 0
    for k in (.7, .85, 1, 1.18, 1.4):
        a = np.exp(-((np.log(k) - loop_wob(n, cyc, np.random.default_rng(7), wander)) / .16) ** 2)
        out = out + loop_noise(n, lambda f: bell(f, c * k, bw * k), r) * a
    return norm(out * np.clip(1 + loop_wob(n, cyc, r, depth), .15, 3))


def strew(n, r, count, make):
    """Drops `count` small events on a circular buffer."""
    out = np.zeros(n)
    for _ in range(count):
        x = make(r)
        out[(int(r.integers(n)) + np.arange(len(x))) % n] += x
    return out


def ambient(ns, what):
    def deco(fn):
        return sfx(f"ambient.{ns}", what, 1, -31, loop=True, group=G)(lambda i, r: fn(N(16), r))
    return deco


@ambient("firstmark", "soft wind, a few birds")
def a_first(n, r):
    return gusts(n, r, 380, 420, 7) + .35 * strew(n, r, 9, lambda r: v_bird("idle", int(r.integers(3)), r) * r.uniform(.1, .5))


@ambient("museum", "clocks that do not agree, a room that listens")
def a_museum(n, r):
    out = .25 * gusts(n, r, 140, 120, 5)
    for per, f, g in ((16, 1500, .3), (13, 1100, .25), (21, 1900, .16)):
        for b in range(per):
            t = modes(N(.06), [(f * (1 if b % 2 else .82), 1, .007), (f * 2.1, .4, .004), (f * .5, .6, .01)]) * g
            out[(b * n // per + np.arange(len(t))) % n] += t
    return out


@ambient("workshop", "quiet air between islets, a far tool")
def a_workshop(n, r):
    return .6 * gusts(n, r, 520, 380, 6) + .25 * strew(n, r, 7, lambda r: reverb(hit_wood(int(r.integers(3)), r), 1, .5, r, .6) * r.uniform(.1, .4)) + .15 * strew(n, r, 5, lambda r: chime(60 + int(r.choice([0, 4, 7, 9, 14])), 2, .1) * r.uniform(.2, .6))


@ambient("buried_sun", "furnaces, pipes, a slow heart far below")
def a_buried(n, r):
    out = loop_noise(n, lambda f: bell(f, 90, 90) + .1 * bell(f, 420, 300), r) * (1 + loop_wob(n, 12, r, .3))
    for b in range(8):
        for o, g in ((0, .6), (.32, .4)):
            t = thump(44, .5, r, 0, .6) * g
            out[(b * n // 8 + N(o) + np.arange(len(t))) % n] += t
    return out + .2 * strew(n, r, 5, lambda r: norm(steam(int(r.integers(2)), r)) * r.uniform(.1, .5)) + .2 * strew(n, r, 6, lambda r: reverb(clang(r.uniform(200, 420), .6, r, .3), 1.2, .6, r, .8) * r.uniform(.1, .5))


@ambient("last_migration", "open road, wind in grass, harness bells")
def a_migration(n, r):
    return gusts(n, r, 620, 620, 9, .6) + .16 * strew(n, r, 10, lambda r: mix(.6, *[(r.uniform(0, .3), ping(r.uniform(2100, 2700), .25, r), r.uniform(.1, .5)) for _ in range(4)]))


@ambient("sleeping_kingdom", "a whole country breathes in its sleep")
def a_sleep(n, r):
    t = T(n)
    breath = np.clip(np.sin(TAU * 4 * t * SR / n), 0, 1) ** 1.3 + .6 * np.clip(-np.sin(TAU * 4 * t * SR / n), 0, 1) ** 2
    crick = np.sin(TAU * 2300 * t) * np.clip(np.sin(TAU * 26 * t), 0, 1) * (np.sin(TAU * 12 * t * SR / n) > .55)
    return norm(loop_noise(n, lambda f: bell(f, 420, 380), r) * breath) + .02 * np.convolve(crick, np.hanning(200) / 100, "same")


@ambient("bone_orchard", "wind through very large ribs")
def a_bones(n, r):
    out = .7 * gusts(n, r, 260, 260, 8, .6)
    for j, m in enumerate((43, 52, 50, 45, 47, 50)):
        f = midi(m)
        out += .5 * loop_noise(n, lambda g: bell(g, f, 9) + .3 * bell(g, 2 * f, 14), r) * np.clip(np.sin(TAU * (np.arange(n) / n * 2 - j / 6)), 0, 1) ** 3
    return out


@ambient("borrowed_moon", "harbour water under no wind, a rope, a buoy")
def a_moon(n, r):
    t = np.arange(n) / n
    sea = loop_noise(n, lambda f: bell(f, 330, 420) + .15 * bell(f, 1300, 900), r) * (.35 + .65 * np.clip(np.sin(TAU * 3 * t), 0, 1) ** 2 + .3 * np.clip(np.sin(TAU * 5 * t + 1), 0, 1) ** 2)
    return sea + .16 * strew(n, r, 4, lambda r: creak(int(r.integers(3)), r) * r.uniform(.2, .5)) + .15 * strew(n, r, 3, lambda r: reverb(church(69, 1.6), 1.4, .5, r, .8) * r.uniform(.2, .5))


@ambient("seventh_expedition", "a line of tents, flags, far thumps")
def a_seventh(n, r):
    flap = loop_noise(n, lambda f: bell(f, 480, 600), r) * np.clip(np.sin(TAU * 40 * np.arange(n) / n + 3 * loop_wob(n, 20, r)), 0, 1) ** 2 * np.clip(.4 + loop_wob(n, 7, r, .5), 0, 2)
    return .6 * gusts(n, r, 300, 300, 6) + .4 * flap + .4 * strew(n, r, 6, lambda r: reverb(thump(48, .7, r, 0), 1.6, .8, r, 1) * r.uniform(.2, .6))


@ambient("false_heaven", "a chord that never breathes, very far away")
def a_heaven(n, r):
    t = T(n)
    out = .22 * gusts(n, r, 900, 700, 5)
    for j, m in enumerate((55, 62, 66, 71, 74)):
        f = round(midi(m) * n / SR) * SR / n
        out += .22 * sum(np.sin(TAU * k * f * t + j) / k ** 2 for k in (1, 2, 3)) * (1 + .4 * np.sin(TAU * (j + 2) * np.arange(n) / n))
    return out


@ambient("empty_throne", "height, thin wind, cords that hum")
def a_throne(n, r):
    out = gusts(n, r, 480, 260, 6, .6) + .3 * loop_noise(n, lambda f: bell(f, 90, 80), r)
    return out + .3 * strew(n, r, 6, lambda r: reverb(string(int(r.integers(2)), r), 1.5, .5, r, .8) * r.uniform(.1, .35))


# ---------------------------------------------------------------- the capsule machine
# Times follow economy/gacha/Reveal.java: 20 ticks are a second.

G = "Capsule machine"
LIT = ("white", "green", "blue", "purple", "gold")


def shell(r, f=1.0):
    """Two thin halves of a capsule that knock against something: hollow, dry, small."""
    n = N(.09)
    f *= r.uniform(.92, 1.08)
    return fade(modes(n, [(1180 * f, 1, .013), (1930 * f, .6, .009), (640 * f, .8, .016), (3300 * f, .25, .004)], .15, .006) + .3 * norm(hiss(n, 1200, 6000, r)) * dec(n, .0025), .02)


@sfx("sfx.gacha_lever", "capsule machine: a mark drops in, the lever goes down", 1, -20, "A capsule machine", group=G)
def gacha_lever(i, r):
    teeth = [(.2 + .19 * (j / 6) ** .8, clang(r.uniform(880, 1050), .08, r, .5), .22 + .05 * j) for j in range(7)]
    return reverb(mix(.75, (0, ping(2350, .22, r), .35), (.07, ping(1900, .2, r), .2), (.13, creak(1, r)[:N(.2)] * env(N(.2), .01, .04), .35), *teeth, (.42, clang(240, .3, r, .6), .8), (.42, thump(105, .25, r, .6), 1)), .5, .12, r, .1)


def whirl(d, r):
    n = N(d)
    fan = norm(noise(n, lambda f, t: bell(f, 420 + 260 * np.sin(np.pi * np.clip(t / d, 0, 1)), 420), r)) * curve(n, (0, 0), (.2, 1), (.7, .9), (1, 0))
    motor = tone(74 * curve(n, (0, .5), (.25, 1.25), (.75, 1.15), (1, .5)), lambda k, f: k ** -1.3, 1800, 14) * curve(n, (0, 0), (.2, 1), (.8, .8), (1, 0))
    knocks = [(d * u, shell(r, r.uniform(.75, 1.35)), r.uniform(.15, .8)) for u in r.beta(1.6, 1.9, int(46 * d))]
    return mix(d + .1, (0, fan, .3), (0, norm(motor), .25), *knocks)


@sfx("sfx.gacha_whirl", "capsule machine: the capsules whirl behind the glass", 1, -22, group=G)
def gacha_whirl(i, r):
    return whirl(1.15, r)


@sfx("sfx.gacha_whirl_long", "capsule machine: the same for ten at once", 1, -22, group=G)
def gacha_whirl_long(i, r):
    return whirl(1.9, r)


@sfx("sfx.gacha_drop", "capsule machine: one falls down the pipe and out", 3, -20, group=G)
def gacha_drop(i, r):
    v = [1, .9, 1.12][i]
    pipe = [(u, clang(430 * v * (1 + .5 * u), .16, r, .25), g) for u, g in ((0, .5), (.09, .35), (.16, .28))]
    return reverb(mix(.5, *pipe, (.2, shell(r, v), .9), (.2, thump(150 * v, .16, r, .4), .7), (.23, shell(r, v * 1.1), .4)), .35, .12, r, .08)


@sfx("sfx.gacha_roll", "capsule machine: a capsule bounces, rolls and lies still", 3, -23, group=G)
def gacha_roll(i, r):
    v = [1, 1.12, .9][i]
    hops = [(t, shell(r, v), g) for t, g in ((0, 1), (.17, .6), (.27, .35), (.33, .2))]
    n = N(.55)
    rate = curve(n, (0, 19), (1, 5))
    turn = np.clip(np.sin(TAU * np.cumsum(rate) / SR), 0, 1) ** 2
    roll = norm(noise(n, lambda f, t: bell(f, 760 * v, 700) + .3 * bell(f, 2100 * v, 900), r)) * turn * curve(n, (0, .2), (.25, 1), (1, 0))
    return mix(.75, *hops, (.1, roll, .4))


@sfx("sfx.gacha_shake", "capsule machine: the capsule shakes, something wants out", 3, -21, group=G)
def gacha_shake(i, r):
    v = [1, 1.08, 1.18][i]
    return mix(.34, *[(.045 * j, shell(r, v * (1 + .06 * (j % 2))), .5 + .5 * np.sin(np.pi * (j + 1) / 7)) for j in range(6)], (0, thump(130 * v, .25, r, .2), .5))


def swell(d, notes, r, air, top):
    """Light that grows inside a closed capsule: glass tones that come up out of nothing, and air."""
    n = N(d)
    t = T(n)
    up = curve(n, (0, 0), (.5, .25), (.92, 1), (1, .5))
    x = sum(np.sin(TAU * midi(m) * t + j) * (1 + .3 * np.sin(TAU * (5 + j) * t)) + .3 * np.sin(TAU * midi(m) * 2.003 * t) for j, m in enumerate(notes))
    breath = norm(noise(n, lambda f, q: bell(f, 500 + top * (q / d) ** 2, 300 + top * .5 * q / d), r))
    return (norm(x) + air * breath) * up * env(n, .01, .04)


def _swells():
    for name, d, notes, air, top, db in zip(LIT, (.3, .45, .85, 1.25, 1.4), ((76,), (74, 79), (69, 76, 81), (57, 64, 69, 76), (50, 57, 62, 69, 74, 78)), (.2, .25, .35, .5, .6), (1200, 1600, 2200, 2600, 3200), (-27, -26, -23, -21, -21)):
        sfx(f"sfx.gacha_swell_{name}", f"capsule machine: {name} light grows in the seam", 1, db, group=G)(lambda i, r, a=(d, notes), b=(air, top): swell(*a, r, *b))


_swells()


def crack(r, big):
    """The capsule comes apart: a dry crack and two hollow halves that fly off."""
    d = .5 + .3 * big
    land = [(.24 + .07 * j + .12 * big, shell(r, .9 + .1 * j), .3 / (1 + .6 * j)) for j in range(3)]
    return mix(d, (0, pop(0 if big < .5 else 2, r), 1), (0, norm(hiss(N(.06), 900, 7000, r)) * dec(N(.06), .008), .5), (0, thump(130 - 60 * big, .2 + .3 * big, r, .5), .5 + .6 * big), *land)


@sfx("sfx.gacha_burst_white", "capsule machine: a white one opens", 1, -21, group=G)
def gacha_white(i, r):
    return crack(r, 0)


@sfx("sfx.gacha_burst_green", "capsule machine: a green one opens", 1, -20, group=G)
def gacha_green(i, r):
    return reverb(mix(.9, (0, crack(r, .1), 1), (.05, chime(79, .7, .2), .3), (.12, chime(83, .7, .2), .25)), .5, .12, r, .1)


@sfx("sfx.gacha_burst_blue", "capsule machine: a blue one bursts", 1, -18, group=G)
def gacha_blue(i, r):
    return reverb(mix(1.5, (0, crack(r, .4), 1), *[(.05 + .07 * j, chime(m, 1, .3), .32) for j, m in enumerate((74, 78, 81, 86))]), .9, .18, r, .2)


@sfx("sfx.gacha_burst_purple", "capsule machine: a purple one bursts", 1, -16, "A capsule bursts", 32, group=G)
def gacha_purple(i, r):
    deep = sum(np.sin(TAU * midi(m) * T(N(1.6)) + m) for m in (45, 52, 57, 61, 64)) * curve(N(1.6), (0, .2), (.06, 1), (.4, .5), (1, 0))
    return fade(reverb(mix(2, (0, crack(r, .8), 1.1), (0, sweep(.5, 1300, r, .15, .2), .5), (.02, norm(deep), .4), *[(.08 + .065 * j, chime(m, 1.3, .4), .3) for j, m in enumerate((69, 73, 76, 81, 85, 88))]), 1.4, .22, r, .4), .4)


@sfx("sfx.gacha_burst_gold", "capsule machine: a gold one blows open", 1, -14, "A capsule blows open", 48, group=G)
def gacha_gold(i, r):
    paper = norm(grains(1.6, r, 130, 700, 7000, 1500, 4500, .005, ((0, 1), (.3, .7), (1, .05))))
    return fade(reverb(mix(2.2, (0, crack(r, 1), 1), (0, sat(thump(46, 1.1, r, .5), 1.8), 1), (0, sweep(.7, 1500, r, .12, .2), .7), (.05, clang(520, 1.2, r, .3), .25), (.1, paper, .4)), 1.6, .22, r, .4), .5)


@sfx("sfx.gacha_drums", "capsule machine: the drum roll before a gold one", 1, -17, "A drum roll", group=G)
def gacha_drums(i, r):
    d = 1.4
    hits, t = [], 0.
    while t < d - .03:
        u = t / d
        n = N(.11)
        snare = .55 * thump(195 * r.uniform(.98, 1.02), .11, r, .1) + norm(hiss(n, 1300, 6500, r)) * dec(n, .02)
        hits.append((t, snare, (.22 + .78 * u ** 1.6) * r.uniform(.8, 1)))
        t += .052 - .014 * u + r.normal(0, .0015)
    return reverb(mix(d + .06, *hits), .5, .12, r, .08)


def _brass_note(f, d, r, bright):
    n = N(d)
    swell_ = curve(n, (0, 0), (min(.4, .03 / d), 1), (.5, .8), (1, 0))
    return tone(f * vib(n, 5.2, .1, .15) * curve(n, (0, .985), (min(.3, .05 / d), 1), (1, 1)), lambda k, g: k ** -.75 / (1 + (g / (900 + bright * swell_)) ** 3), 9000, 24) * swell_


@sfx("sfx.gacha_fanfare", "capsule machine: the fanfare for a gold one", 1, -15, "A fanfare", 48, group=G)
def gacha_fanfare(i, r):
    tune = ((0, .13, (62, 66, 69)), (.15, .13, (62, 66, 69)), (.3, .13, (62, 66, 69)), (.45, .3, (67, 71, 74)), (.79, .15, (66, 69, 74)), (.96, 1.25, (69, 74, 78)))
    parts = [(at + r.uniform(0, .006), norm(_brass_note(midi(m), d + .06, r, 2600 if j == 2 else 1700)), (.5, .42, .7)[j]) for at, d, chord in tune for j, m in enumerate(chord)]
    low = [(at, norm(_brass_note(midi(m), d + .05, r, 900)), .5) for at, d, m in ((0, .13, 50), (.15, .13, 50), (.3, .13, 50), (.45, .3, 43), (.79, .15, 45), (.96, 1.2, 50))]
    snare = [(at, .5 * thump(190, .12, r, .1) + norm(hiss(N(.12), 1300, 6500, r)) * dec(N(.12), .03), .3) for at in (0, .15, .3, .45, .79, .96)]
    bells = [(.96 + .06 * j, chime(m, 1.2, .5), .16) for j, m in enumerate((86, 90, 93, 98))]
    return fade(reverb(mix(2.4, *parts, *low, *snare, (.96, thump(62, .6, r, .3), 1.1), *bells), 1.3, .2, r, .4), .4)


@sfx("sfx.gacha_swing", "capsule machine: the new weapon swings once", 1, -18, group=G)
def gacha_swing(i, r):
    return reverb(mix(.9, (0, sweep(.36, 1700, r, .5, .18), 1), (.16, ping(2100, .6, r), .25)), .7, .15, r, .15)


def takes(name, n):
    """More takes of an event whose code knows only one or two: new noise from the seed, a slightly different size."""
    s = SFX[name]
    old, had = s["fn"], s["n"]

    def fn(i, r):
        x = old(i % had, r)
        q = V[(i // had) * 2 % 5] if i >= had else 1
        return x if q == 1 else np.interp(np.arange(0, len(x) - 1, q), np.arange(len(x)), x)
    s.update(fn=fn, n=n)


for _name in "shockwave block_break freeze shatter fire steam push pull grab blink deny bow_draw shop shield_up clang bell knock poof crash paper_tear vote_stamp stamp lever build whistle summon skill_learn map_ping lamp ding dark forge_done".split():
    takes("sfx." + _name, 3)
