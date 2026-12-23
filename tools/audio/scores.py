"""The music of the worlds. One theme runs through everything: it opens with the hum (G E D A B D) and always stops before the last note, C.
Only `ending_complete` plays that note. Fights are in battles.py.

scores.py [name ...]   prints length and held semitone clashes, without making sound
"""
import sys

from music import *
from sfx import gusts, horn as ship_horn, loop_noise, strew, v_bird

# The theme in four phrases, in three and in four. Chords underneath.
T3 = dict(A="G4:1 | E5:2 D5:1 | A4:2 B4:1 | D5:3 | r:2 G4:1 | E5:2 D5:1 | A4:2 C5:1 | B4:3 | r:3",
          B="G4:1 | E5:2 D5:1 | A4:2 B4:1 | D5:2 E5:1 | G5,:3 | A5:2 G5:1 | E5:2 C5:1 | D5:3 | r:3",
          C="C5:1 | F5:2 E5:1 | C5:2 A4:1 | G5:2 F5:1 | D5,:3 | A5:2 G5:1 | E5:2 G5:1 | C6:2 B5:1 | G5:3",
          D="G4:1 | E5:2 D5:1 | A4:2 B4:1 | D5:2 E5:1 | G5:2 A5:1 | C6:2 B5:1 | G5:2 E5:1 | D5:3 | r:3")
T4 = dict(A="G4:1 | E5:3 D5:1 | A4:2 B4:2 | D5:4 | r:3 G4:1 | E5:3 D5:1 | A4:2 C5:2 | B4:4 | r:4",
          B="G4:1 | E5:3 D5:1 | A4:2 B4:2 | D5:2 E5:2 | G5,:4 | A5:3 G5:1 | E5:2 C5:2 | D5:4 | r:4",
          C="C5:1 | F5:3 E5:1 | C5:2 A4:2 | G5:3 F5:1 | D5,:4 | A5:3 G5:1 | E5:2 G5:2 | C6:3 B5:1 | G5:4",
          D="G4:1 | E5:3 D5:1 | A4:2 B4:2 | D5:2 E5:2 | G5:2 A5:2 | C6:3 B5:1 | G5:2 E5:2 | D5:4 | r:4")
H = dict(A="C | Dm/F | G | Em7 | Am | F | G | Gsus4", B="C | Dm/F | G/B | C | F | Am | Dm7 | G", C="F | Am | G/B | G | F | C/E | Am | Em", D="C | Dm/F | G | Em | F | C/G | Gsus4 | G")
# The same six steps over A minor: the theme with its sleeves rolled up. And in harmonic minor: the theme with the light out.
M4 = dict(A="C4:1 | A4:3 G4:1 | D4:2 E4:2 | G4:4 | r:3 C4:1 | A4:3 G4:1 | D4:2 F4:2 | E4:4 | r:4",
          B="C4:1 | A4:3 G4:1 | D4:2 E4:2 | G4:2 A4:2 | C5,:4 | D5:3 C5:1 | A4:2 F4:2 | G#4:2 B4:2 | E5:4")
HM = dict(A="Am | G | C | G | F | Dm | Esus4 | E", B="Am | G | C | F | Dm | F | E | E")
D4 = "E4:1 | C5:3 B4:1 | F4:2 G#4:2 | B4:4 | r:3 E4:1 | C5:3 B4:1 | F4:2 A4:2 | G#4:4 | r:4"
HD = "Am | Dm,E | E | E | Am | Dm | E | E"

WALTZ = "R:.5 5:.5 8:.5 3^:.5 8:.5 5:.5"
ROLL = "R:.5 5:.5 8:.5 3^:.5 5^:.5 3^:.5 8:.5 5:.5"


def every(s, start, form, chords=H):
    """Chord progressions of consecutive eight-bar phrases, by letter."""
    return {start + 8 * i: s.prog(start + 8 * i, chords[c]) for i, c in enumerate(form)}


@piece("title screen: the main theme. Felt piano alone, then cello, strings and horns, and a hum that stops one note short", -22)
def title():
    s = Song(82, 68, 3, key=2, slow=((0, 1.05), (3, 1), (18, 1), (19.6, 1.12), (20, 1), (34, 1), (35.6, 1.2), (36, 1.04), (50, 1), (59, 1.02), (66, 1.2), (67.9, 1.35), (68, 1.05)), room="hall", force=.5)
    i = s.prog(0, "C | Gsus4/C | C | Gsus4")
    a, b, c, d = (s.prog(4 + 8 * k, H[x]) for k, x in enumerate("ABCD"))
    e = s.prog(36, "Am | Em | F | C/E | Dm7 | Am | F | Gsus4")
    c2, d2, o = s.prog(44, H["C"]), s.prog(52, H["D"]), s.prog(60, "C | Gsus4/C | F/C | Gsus4/C | C | Gsus4/C | F/C | Gsus4")
    s.fig(i + a, piano, 40, "R:1 5:1 3^:1", .2, -.1, .3, 2.2)
    s.fig(b + c, piano, 40, WALTZ, .19, -.1, .3, 1.8)
    s.fig(d, piano, 36, WALTZ, .2, -.1, .3, 1.8, dyn=(1, 1.15))
    s.fig(e, harp, 43, "R:1 5:1 3^:1", .22, -.3, .4)
    s.fig(c2 + d2, harp, 40, WALTZ, .2, -.3, .4)
    s.fig(o, piano, 40, "R:1 5:1 3^:1", .18, -.1, .35, 2.2, dyn=(1, .75))
    s.line(4, T3["A"], piano, .42, .08, .35, legato=1.5, force=.55)
    s.line(12, T3["B"], piano, .38, .08, .35, legato=1.5, force=.6)
    s.line(12, "E4:3 | C4:2 D4:1 | D4:2 G3:1 | E4:3 | F4:2 C4:1 | E4:3 | D4:2 F4:1 | D4:2 r:1", cello, .3, -.3, .4, dyn=(.8, 1))
    s.pad(b, muted, 55, .075, .6, .5, 3, dyn=(.5, 1))
    s.pad(c + d, strings, 55, .085, .6, .45, 4, dyn=(.75, 1.2))
    s.line(20, T3["C"], flute, .34, .25, .45)
    s.line(20, T3["C"], violins, .2, -.15, .45)
    s.line(28, T3["D"], violins, .42, -.1, .45, dyn=(.9, 1.1), force=.7)
    s.line(28, T3["D"], horns, .26, .2, .45, up=-12, force=.6)
    s.line(28, "G3:3 | C4:2 A3:1 | B3:2 G3:1 | G3:2 E3:1 | A3:3 | G3:2 C4:1 | C4:3 | B3:2 r:1", celli, .24, -.4, .4)
    s.fig(b + c + d, bass, 28, "R:3", .24, 0, .25, dyn=(.7, 1.1))
    s.hits([28], "cymbal", "x.....", .1, 0, .5)
    s.hits([27], "swell", "x.....", .07, 0, .4)
    s.line(36, "r:1 E5:1 C5:1 | B4:3 | r:1 A4:1 C5:1 | G4:3 | r:1 F4:1 A4:1 | C5:2 E5:1 | D5:1 C5:1 A4:1 | D5:3", celesta, .28, .3, .55, up=12)
    s.pad(e, muted, 52, .075, .6, .55, 3, dyn=(1, .6))
    s.line(44, T3["C"], cello, .4, -.15, .4, up=-12, force=.6)
    s.pad(c2, ooh, 57, .06, .7, .6, 3, dyn=(.6, 1.1))
    s.line(44, "r:3 | r:1 E6:1 C6:1 | r:3 | r:1 B5:1 G5:1 | r:3 | r:1 G6:1 E6:1 | r:3 | r:1 G6:1 B5:1", celesta, .15, .4, .6)
    s.line(52, T3["D"], violin, .36, .2, .5, force=.55)
    s.line(52, "G3:1 | E4:2 D4:1 | A3:2 B3:1 | D4:3 | r:2 G3:1 | A3:2 G3:1 | E4:2 C4:1 | D4:3 | r:3", hummer, .3, -.05, .45)
    s.pad(d2, muted, 55, .075, .6, .5, 3)
    s.fig(e + c2 + d2, bass, 28, "R:3", .2, 0, .25)
    s.line(60, "r:2 G5:1 | E6:2 D6:1 | A5:2 B5:1 | D6:3 | r:3 | r:3 | r:2 G5:1 | D6:3 | r:3 | r:3", celesta, .22, .3, .6)
    s.pad(o, muted, 52, .06, .6, .6, 3, dyn=(1, .5))
    return s


@piece("Firstmark: fiddle, wooden flute, lute, hand drum. The children's skipping tune, they jump out before the last note", -22)
def firstmark():
    s = Song(222, 88, 6, key=-5, room="shop", force=.6)
    A, B = "C,F | G | C,F | G | Am,F | C,G | F,Dm | G", "Am | Em | F | C | Dm | Am | F,Dm | G"
    tune = "G4:1 | E5*:2 D5:1 A4:2 B4:1 | D5,:3 r:2 G4:1 | E5:2 D5:1 A4:2 B4:1 | D5:2 E5:1 D5:2 B4:1 | C5:2 E5:1 A4:2 C5:1 | G4:2 C5:1 B4:2 G4:1 | A4:1 B4:1 C5:1 D5*:2 A4:1 | B4:3 r:3"
    lift = "E5:2 C5:1 A4:2 C5:1 | B4:2 G4:1 E4,:3 | A4:2 C5:1 F5:2 E5:1 | E5*:2 D5:1 C5,:3 | D5:2 F5:1 A5:2 F5:1 | E5:2 C5:1 A4,:3 | A4:1 C5:1 F5:1 D5:2 F5:1 | D5:3 r:3"
    under = "E4:1 | C5:2 B4:1 F4:2 G4:1 | B4,:3 r:2 E4:1 | C5:2 B4:1 F4:2 G4:1 | B4:2 C5:1 B4:2 G4:1 | A4:2 C5:1 F4:2 A4:1 | E4:2 G4:1 G4:2 D4:1 | F4:1 G4:1 A4:1 F4:2 F4:1 | G4:3 r:3"
    g = {b: s.prog(b, p) for b, p in ((0, A), (8, A), (16, B), (24, A), (32, H["A"]), (40, H["B"]), (48, A), (56, B), (64, A), (72, A), (80, "Am | F | C | G | Am | F | Gsus4 | G"))}
    for b, p in g.items():
        if b in (32, 40, 80):
            s.fig(p, nylon, 43, "R:2 5:1 8:2 3^:1", .24, -.25, .3)
            s.fig(p, upright, 31, "R:6", .24, 0, .2)
            continue
        s.fig(p, upright, 31, "R:3 5:3", .3, -.05, .15)
        s.pad(p, nylon, 57, .11, .4, .2, 3, "r:2 s:1", .8)
        if b >= 16:
            s.fig(p, lute, 55, "8:1 5:1 8:1 3^:1 8:1 5:1", .1, .45, .2, .9)
    s.line(0, tune, fiddle, .4, .15, .25)
    s.line(8, tune, fiddle, .34, .15, .25)
    s.line(8, tune.replace("*", ""), flute, .22, -.3, .35, up=12)
    s.line(16, lift, flute, .38, -.2, .35, up=12)
    s.line(16, "C5:3 E5:3 | G4:3 B4:3 | A4:3 C5:3 | G4,:6 | F4:3 A4:3 | C5:6 | A4:3 F4:3 | G4:6", fiddle, .2, .3, .3)
    s.line(24, tune, fiddle, .38, .15, .25)
    s.line(24, "r:6 | r:3 B5:1 D6:1 G6:1 | r:6 | r:3 B5:1 D6:1 G6:1 | r:6 | r:6 | r:6 | r:3 G6:1 D6:1 B5:1", flute, .18, -.35, .4)
    # The middle: the city gate at dusk. The theme in long notes, nobody skips.
    s.pad(g[32] + g[40], muted, 55, .085, .6, .5, 3, dyn=(.6, 1.1))
    s.line(32, "G4:3 | E5:6 | A4:3 B4:3 | D5:6 | r:3 G4:3 | E5:6 | A4:3 C5:3 | B4:6 | r:6", flute, .36, -.1, .5, up=12)
    s.line(40, "G4:3 | E5:6 | A4:3 B4:3 | D5:3 E5:3 | G5,:6 | A5:6 | E5:3 C5:3 | D5:6 | r:6", violin, .36, .15, .5)
    s.line(40, "C4:6 | F4:3 C4:3 | D4:6 | E4:6 | C4:3 F4:3 | A4:3 E4:3 | F4:6 | D4:3 r:3", cello, .24, -.35, .4)
    s.line(48, "G4:1 | E5:2 D5:1 A4:2 B4:1 | r:6 | r:5 G4:1 | D5:2 E5:1 D5:2 B4:1 | r:6 | r:6 | A4:1 B4:1 C5:1 D5:2 A4:1 | B4:3 r:3", nylon, .36, .3, .3, up=12)
    s.line(48, "r:6 | D5:2 E5:1 D5:2 B4:1 | E5:2 D5:1 A4:2 B4:1 | r:6 | C5:2 E5:1 A4:2 C5:1 | G4:2 C5:1 B4:2 G4:1 | r:6 | r:6", fiddle, .36, -.1, .3)
    s.line(56, lift, fiddle, .38, .1, .25)
    s.line(56, "r:6 | r:3 G5:1 B5:1 E6:1 | r:6 | r:3 E6:1 C6:1 G5:1 | r:6 | r:3 A5:1 C6:1 E6:1 | r:6 | r:3 D6:1 B5:1 G5:1", flute, .2, -.35, .4)
    s.pad(g[56] + g[64] + g[72], squeezebox, 57, .05, .5, .3, 3)
    s.line(64, tune, fiddle, .38, .15, .25)
    s.line(64, under, flute, .24, -.3, .35, up=12)
    s.line(72, tune, fiddle, .4, .15, .25, up=0)
    s.line(72, tune.replace("*", ""), flute, .26, -.3, .35, up=12)
    s.line(72, under, violins, .16, .3, .35)
    s.line(80, "r:6 | C5:3 F5:3 | E5:6 | D5:6 | r:6 | A4:3 C5:3 | D5:6 | r:6", flute, .28, -.1, .5, up=12)
    s.line(80, "G4:1 | E5:2 D5:1 r:3 | r:6 | r:6 | r:5 G4:1 | E5:2 D5:1 A4:2 B4:1 | r:6 | r:6 | r:6", nylon, .34, .3, .4, up=12)
    s.hits([*range(8, 32), *range(48, 64)], "dum", "X..x..", .24, 0, .15)
    s.hits([*range(16, 32), *range(48, 80)], "tek", "..o.xo", .12, .25, .15)
    s.hits(range(64, 80), "dum", "X.xx.x", .26, 0, .15)
    s.hits(range(72, 80), "jingle", "..x..x", .05, -.4, .2)
    s.hits(range(32, 48), "tek", "o.....", .1, .25, .3)
    return s


@piece("Museum of Tomorrow: felt piano, toy piano, clocks that do not agree and strike the hum in the wrong order", -23)
def museum():
    s = Song(72, 46, 4, key=3, room="church", force=.45, slow=((0, 1), (24, 1), (25.5, 1.15), (26, 1), (44, 1), (45.9, 1.2), (46, 1)))
    A, B = "Amadd9 | Fmaj7 | Dm7 | E7 | Amadd9 | C/G | Fmaj7 | E7sus4,E7", "Fmaj7 | G6 | Em7 | Am | Dm7 | G7 | Fmaj7 | E7"
    a = "r:1 E5:1 C5:.5 B4:.5 A4:1 | C5:2 r:1 A4:1 | F4:1 A4:1 D5:1 C5:1 | B4:2 G#4:2 | r:1 E5:1 C5:.5 B4:.5 E5:1 | G5:2 r:1 E5:1 | A4:1 C5:1 E5:1 C5:1 | A4:2 G#4:1 r:1"
    p = {0: s.prog(0, "Am | -"), 2: s.prog(2, A), 10: s.prog(10, B), 18: s.prog(18, A), 26: s.prog(26, H["A"]), 34: s.prog(34, A), 42: s.prog(42, "Fmaj7 | E7sus4 | Am | -")}
    s.fig(p[2] + p[18] + p[34], piano, 36, "R:1 5:1 3^:1 5:1", .24, -.15, .2, 1.8)
    s.fig(p[10], piano, 36, "R:2 5:2", .22, -.15, .25, 1.8)
    s.fig(p[42], piano, 36, "R:2 5:2", .2, -.15, .3, 1.8)
    s.pad(p[10], muted, 53, .07, .6, .3, 3, dyn=(.5, 1))
    s.pad(p[18], muted, 53, .08, .6, .3, 3)
    s.line(2, a, piano, .38, .1, .22, legato=1.5)
    s.line(10, "A5:.5 C6:.5 A5:1 r:1 E5:1 | D5:.5 E5:.5 B4:1 r:2 | G5:.5 B5:.5 G5:1 r:1 D5:1 | C5:.5 D5:.5 E5:1 r:2 | F5:1 A5:.5 F5:.5 D5:1 r:1 | B4:1 D5:.5 F5:.5 D5:1 r:1 | E5:1 A5:.5 E5:.5 C5:1 r:1 | G#4:1 B4:1 E5:1 r:1", toypiano, .3, .3, .22)
    s.line(18, a, piano, .36, .1, .22, legato=1.5)
    s.line(18, "A3:3 C4:1 | A3:4 | D4:2 F4:2 | E4:3 r:1 | C4:3 A3:1 | E4:2 G4:2 | F4:2 E4:2 | D4:2 B3:1 r:1", cello, .26, -.35, .25)
    s.line(18, "r:2.5 E6:.5 C6:.5 B5:.5 | r:4 | r:1.5 F5:.5 A5:.5 D6:.5 r:1 | r:2.5 B5:.5 E6:.5 r:.5 | r:2.5 E6:.5 C6:.5 B5:.5 | r:4 | r:1.5 A5:.5 C6:.5 E6:.5 r:1 | r:4", toypiano, .16, .4, .25)
    # The room at a quarter to closing: the theme, as if remembered by somebody who will be forgotten.
    s.fig(p[26], harp, 43, "R:1 5:1 8:1 3^:1", .18, -.35, .3)
    s.line(26, T4["A"], glass, .32, .1, .3, up=12)
    s.pad(p[26], muted, 52, .075, .7, .35, 3, dyn=(.7, 1))
    s.line(26, "r:4 | r:2 C6:1 A5:1 | r:4 | r:1 B5:1 G5:1 E5:1 | r:4 | r:2 A5:1 F5:1 | r:4 | r:1 D6:1 C6:1 G5:1", toypiano, .15, .45, .3)
    s.line(34, a, piano, .34, .1, .22, legato=1.5, up=12)
    s.line(34, a, violin, .2, -.2, .3)
    s.pad(p[34], muted, 53, .07, .6, .3, 3)
    s.line(42, "r:2 E5:1 C5:1 | A4:4 | r:4 | r:4", piano, .28, .1, .3, legato=1.8)
    for beat, nt in ((3, "D5"), (32, "A4"), (57, "E5"), (71, "B4"), (98, "G4"), (134, "D5"), (171, "A4"), (177, "E5"), (182, "G4")):
        s.note(beat, 3, pitch(nt), clockbell, .16, .55 if beat % 2 else -.55, .35)
    for count, pan, v in ((184, -.6, .045), (246, .6, .03), (211, .1, .025)):
        for i in range(count):
            s.add(i * 184 / count + (.13 if count != 184 else 0), drum("tick", .6, i % 4), v, pan, .25, True)
    return s


@piece("Worldsmith's workshop: dulcimer, thumb piano, tools in time. Every section knows one or two more notes of the hum", -22)
def workshop():
    s = Song(96, 60, 4, key=-3, room="shop", force=.6)
    P, Q = "C | G/B | Am7 | F | C/E | F | Dm7 | G", "Am | Em | F | C | Dm | Am | F | G"
    g = {b: s.prog(b, p) for b, p in ((0, "C | - | F | G"), (4, P), (12, P), (20, Q), (28, P), (36, H["A"]), (44, H["B"]), (52, P))}
    s.fig(g[0] + g[4], dulcimer, 48, "R:1 5:.5 8:.5 3^:1 5:1", .24, -.2, .25)
    for b in (12, 28, 44, 52):
        s.fig(g[b], dulcimer, 48, "R:.5 5:.5 8:.5 3^:.5 5:.5 8:.5 3^:.5 5:.5", .19, -.3, .25)
    s.fig(g[20] + g[36], harp, 43, ROLL, .18, -.3, .35)
    for b in (12, 28, 44, 52):
        s.fig(g[b], upright, 33, "R:1.5 R:.5 5:1 R:1", .28, 0, .12)
    s.fig(g[20] + g[36], upright, 33, "R:3 5:1", .24, 0, .15)
    s.pad(g[20] + g[28], muted, 55, .065, .6, .45, 3, dyn=(.6, 1))
    s.pad(g[36] + g[44], strings, 55, .07, .6, .4, 3, dyn=(.6, 1.1))
    t = "E5:1 G5:.5 E5:.5 D5:1 C5:1 | D5:1.5 B4:.5 G4:2 | C5:1 E5:.5 C5:.5 A4:1 E5:1 | F5:1 E5:.5 C5:.5 A4:2 | G4:1 C5:1 E5:1.5 D5:.5 | C5:1 A4:1 F5:1.5 E5:.5 | D5:1 F5:1 A5:1 F5:1 | D5:2 r:2"
    s.line(4, "G5:.5 r:1 G5:.5 r:2 | r:4 | G5:.5 r:1 G5:.5 r:2 | r:4 | G5:.5 r:1 E6:1 r:1.5 | r:4 | r:2 G5:1 E6:1 | r:4", kalimba, .32, .3, .35)
    s.line(12, t, dulcimer, .4, .1, .25)
    s.line(12, "r:4 | r:2 G5:.5 E6:.5 D6:1 | r:4 | r:2 G5:.5 E6:.5 D6:1 | r:4 | r:4 | r:4 | r:2 D6:.5 B5:.5 G5:1", kalimba, .24, .4, .4)
    s.line(20, "r:1 C5:1 E5:1 A5:1 | G5:3 E5:1 | r:1 A4:1 C5:1 F5:1 | E5:4 | r:1 F5:1 A5:1 G5:.5 F5:.5 | E5:3 C5:1 | A4:1 C5:1 F5:1.5 E5:.5 | D5:4", flute, .32, .2, .4)
    s.line(20, "r:4 | r:2 G5:.5 E6:.5 D6:.5 A5:.5 | r:4 | r:2 G5:.5 E6:.5 D6:.5 A5:.5 | r:4 | r:4 | r:4 | r:4", kalimba, .2, .4, .4)
    s.line(28, "E5:1 G5:.5 E5:.5 D5:1 C5:1 | D5:1.5 E5:.5 G5:2 | C6:1 B5:.5 A5:.5 G5:1 E5:1 | F5:1 A5:.5 G5:.5 F5:2 | E5:.5 G5:.5 C6:1 E5:1.5 D5:.5 | C5:1 A4:1 F5:1.5 E5:.5 | D5:1 F5:1 A5:1 C6:1 | B5:2 r:2", kalimba, .36, .2, .3)
    s.line(28, "C4:3 E4:1 | D4:2 G4:2 | E4:3 C4:1 | A3:4 | G3:2 C4:2 | A3:4 | F4:3 A4:1 | G4:3 r:1", cello, .24, -.35, .35)
    s.line(36, T4["A"], dulcimer, .4, .1, .35)
    s.line(36, T4["A"], kalimba, .2, .35, .4, up=12)
    s.line(44, T4["B"], violin, .34, .15, .35)
    s.line(44, T4["B"], dulcimer, .28, -.1, .35)
    s.line(44, "E4:4 | C4:2 F4:2 | D4:4 | E4:4 | F4:2 A4:2 | G4:2 E4:2 | F4:4 | D4:3 r:1", cello, .22, -.4, .35)
    s.line(52, "r:4 | r:4 | " + t.split("|", 2)[2], dulcimer, .32, .1, .3, dyn=(1, .8))
    s.line(52, "G5:.5 E6:.5 D6:.5 A5:.5 B5:1 r:1 | r:4 | r:4 | G5:.5 E6:.5 D6:.5 A5:.5 B5:1 r:1 | r:4 | r:4 | r:4 | r:4", kalimba, .24, .4, .4)
    s.hits([*range(4, 20), *range(28, 60)], "tap", "x...o.x...x.o...", .15, .35, .2)
    s.hits([*range(12, 20), *range(28, 60)], "tink", "....x.......x..o", .05, -.45, .35)
    s.hits(range(1, 60), "saw", "x...............x.x.............", .045, .55, .2, 2)
    s.hits(range(16, 58), "plane", "........x.......", .035, -.55, .2, 2)
    s.hits([*range(28, 36), *range(44, 58)], "dum", "X.....x.X.......", .2, 0, .1)
    s.hits(range(20, 28), "tap", "x...............", .1, .3, .3)
    return s


@piece("The Buried Sun: contrabassoon, harmonium, low brass, anvil, furnace percussion over a slow heartbeat", -22)
def buried_sun():
    s = Song(66, 42, 4, key=3, room="cave", force=.55)
    A, B = "Am | F | Dm | E | Am | G | F | E", "F | C | G | Am | Dm | Am | Bm7b5 | E7"
    p = {0: s.prog(0, "Am | F | Am | E"), 4: s.prog(4, A), 12: s.prog(12, B), 20: s.prog(20, "Am | F | Dm | E"), 24: s.prog(24, H["B"]), 32: s.prog(32, A), 40: s.prog(40, "Am | E")}
    s.fig(p[0], harmonium, 45, "R:4", .16, -.3, .3)
    s.pad(p[4] + p[20] + p[40], harmonium, 52, .085, .4, .3, 3)
    s.pad(p[12], lowbrass, 45, .11, .5, .3, 3, dyn=(.7, 1.1))
    s.pad(p[12], harmonium, 57, .06, .5, .35, 3)
    s.fig(p[12] + p[32], bassoon, 31, "R:1.5 R:.5 5:1 R:1", .24, .1, .15)
    s.fig(p[4] + p[20] + p[24] + p[40], bass, 28, "R:4", .24)
    low = "E2:1 | C3:3 B2:1 | F2:3 A2:1 | D3:2 C3:1 A2:1 | B2:2 r:1 E2:1 | C3:3 B2:1 | D3:2 B2:1 G2:1 | A2:2 C3:1 A2:1 | G#2:2 E2:2"
    s.line(4, low, bassoon, .42, .1, .25)
    s.line(12, "A3:2 C4:2 | E4:3 C4:1 | D4:2 B3:2 | C4,:3 A3:1 | F4:2 D4:2 | E4:3 C4:1 | D4:2 B3:1 A3:1 | G#3:2 B3:2", horns, .4, -.15, .35, dyn=(.8, 1.1))
    s.line(20, "E4:1 | C5:3 B4:1 | F4:3 G#4:1 | B4:4 | r:4", streetbell, .26, .25, .35)
    s.line(20, "r:4 | r:4 | r:4 | r:1 E2:1 G#2:1 B2:1", bassoon, .32, .1, .25)
    # The little sun comes down the shaft: the theme in major, and every window opens.
    s.line(24, T4["B"], strings, .34, -.1, .35)
    s.line(24, T4["B"], horns, .3, .2, .35, up=-12)
    s.pad(p[24], strings, 57, .075, .6, .4, 4, dyn=(.6, 1.2))
    s.fig(p[24], harp, 43, ROLL, .15, -.35, .4)
    s.line(24, "G6:.5 E6:.5 r:3 | r:4 | D6:.5 B5:.5 r:3 | r:4 | A6:.5 F6:.5 r:3 | r:4 | F6:.5 D6:.5 r:3 | r:4", glock, .1, .5, .5)
    s.line(32, low, bassoon, .36, .1, .25)
    s.line(32, "A4:4 | A4:2 C5:2 | F4:4 | G#4,:4 | E5:3 C5:1 | D5:2 B4:2 | C5:2 A4:2 | B4:4", harmonium, .24, -.2, .35)
    s.pad(p[32], lowbrass, 45, .085, .5, .35, 3)
    for bar in range(42):
        v = .24 if bar < 4 or bar >= 40 or 20 <= bar < 24 else .13
        for h in (0, 2):
            s.add(bar * 4 + h, drum("heart", .75, bar % 4), v, 0, .1, who="heart")
    busy = [*range(2, 20), *range(32, 40)]
    s.hits(busy, "piston", "x...x...x...x...", .17, 0, .15)
    s.hits(range(24, 32), "piston", "x.......x.......", .15, 0, .15)
    s.hits(busy, "steam", "..x.....", .05, .5, .2, 2)
    s.hits(busy, "steam", "......x.", .045, -.5, .2)
    s.hits(busy, "clank", "......x.........", .07, -.35, .3)
    s.hits(busy, "anvil", "............X...........x..o....", .1, .35, .35, 2)
    s.hits([24], "cymbal", "x...............", .09, 0, .4)
    s.hits([23], "swell", "........x.......", .06, 0, .3)
    s.bed(loop_noise(s.n, lambda f: bell(f, 85, 80) + .1 * bell(f, 400, 300), np.random.default_rng(1)) if s.wet.size > 2 else np.ones(1), .06, .1)
    return s


@piece("The Last Migration: hand drum with the rhythm of the hum, steppe lute, squeezebox, harness bells, whistling", -22)
def last_migration():
    s = Song(100, 64, 4, key=-2, swing=.54, room="stage", force=.6)
    A, B = "Am | G | D/F# | Am | C | G | D | Am", "F | C | G | Am | F | C | Em | D"
    p = {0: s.prog(0, "Am | G | D/F# | Am"), 4: s.prog(4, A), 12: s.prog(12, B), 20: s.prog(20, A), 28: s.prog(28, "Am | - | G | -"), 32: s.prog(32, H["A"]), 40: s.prog(40, B), 48: s.prog(48, A), 56: s.prog(56, A)}
    for b, g in p.items():
        if b in (28, 32):
            s.fig(g, nylon, 40, "R:1 5:1 8:1 3^:1", .22, -.2, .3, 1.1)
            continue
        s.fig(g, nylon, 40, "R:1 5:.5 8:.5 3^:1 8:1", .26, -.2, .2, 1.1)
        if b:
            s.fig(g, upright, 28, "R:2 5:1.5 R:.5", .28, 0, .1)
        if b >= 40:
            s.fig(g, lute, 52, "8:.5 8:.5 5:.5 8:.5 3^:.5 8:.5 5:.5 8:.5", .12, .4, .2, .8)
    s.pad(p[12] + p[20] + p[40], squeezebox, 57, .05, .5, .3, 3)
    s.pad(p[48] + p[56], strings, 57, .06, .6, .4, 3, dyn=(.7, 1.1))
    tune = "A4:1.5 B4:.5 C5:1 E5:1 | D5:3 B4:1 | A4:1.5 B4:.5 A4:1 F#4:1 | E4,:4 | G4:1.5 A4:.5 C5:1 E5:1 | D5:2 B4:1 G4:1 | A4:1 F#4:1 A4:1.5 B4:.5 | A4:3 r:1"
    s.line(4, tune, whistler, .32, .15, .45, up=12)
    box = "C5:1 A4:1 F5:1.5 E5:.5 | E5:2 C5:1 G4:1 | B4:1 D5:1 G5:1.5 D5:.5 | E5:3 r:1 | C5:1 A4:1 F5:1.5 E5:.5 | G5:2 E5:1 C5:1 | B4:1 G4:1 E5:1.5 D5:.5 | D5:2 A4:2"
    s.line(12, box, squeezebox, .34, .1, .3)
    s.line(12, "r:4 | r:2 G4:1 E5:1 | D5:4 | r:3 G4:1 | E5:2 D5:2 | r:4 | r:4 | r:2 F#4:1 A4:1", nylon, .26, .35, .3, up=12)
    s.line(20, tune, whistler, .3, .15, .45, up=12)
    s.line(20, "E4:1.5 G4:.5 A4:1 C5:1 | B4:3 G4:1 | F#4:1.5 G4:.5 F#4:1 D4:1 | C4,:4 | E4:1.5 F#4:.5 G4:1 C5:1 | B4:2 G4:1 D4:1 | F#4:1 D4:1 F#4:1.5 G4:.5 | E4:3 r:1", fiddle, .24, -.25, .3)
    # Camp for the night. The theme over one string and the wind.
    s.pad(p[28] + p[32], muted, 52, .075, .6, .5, 3, dyn=(.5, 1))
    s.line(32, T4["A"], cello, .4, -.1, .4, force=.55)
    s.line(32, "r:4 | r:4 | r:2 G5:1 B5:1 | r:4 | r:4 | r:4 | r:2 D5:1 G5:1 | r:4", whistler, .2, .3, .6, up=12)
    s.line(40, box, fiddle, .36, .1, .3)
    s.line(40, "A3:3 C4:1 | G3:3 E4:1 | D4:3 B3:1 | C4:3 A3:1 | A3:3 C4:1 | E4:3 G3:1 | B3:3 G3:1 | A3:3 r:1", celli, .2, -.35, .3)
    s.line(48, tune, violins, .32, -.1, .35)
    s.line(48, tune, whistler, .22, .2, .45, up=12)
    s.line(48, "A3:4 | B3:4 | F#3:2 A3:2 | C4,:4 | E4:4 | D4:2 B3:2 | F#3:2 D3:2 | E3:3 r:1", horns, .24, .3, .35)
    s.line(56, "r:4 | r:4 | r:4 | r:4 | " + tune.split("|", 4)[4].strip(), whistler, .24, .3, .6, up=12, dyn=(1, .8))
    s.line(56, "A3:4 | G3:4 | F#3:4 | E3:4 | r:4 | r:4 | r:4 | r:4", cello, .24, -.2, .4)
    s.hits([*range(0, 28), *range(40, 60)], "dum", "X.xx.xx..o.....x", .27, 0, .2, 2)
    s.hits(range(60, 64), "dum", "X.......o.......", .22, 0, .3, 2)
    s.hits([*range(4, 28), *range(40, 56)], "tek", "..o...o...o.o.o.", .1, .3, .2)
    s.hits([*range(4, 28), *range(40, 60)], "jingle", "x...x...x...x...", .04, -.5, .2)
    s.hits(range(28, 40), "jingle", "x.......x.......", .025, -.5, .4)
    s.hits([*range(20, 28), *range(48, 56)], "frame", "X.......x.......", .24, 0, .15)
    return s


@piece("The Sleeping Kingdom: music box and muted strings. A lullaby of six notes, once with half of them missing", -23)
def sleeping_kingdom():
    s = Song(80, 68, 3, key=5, room="hall", force=.42, slow=((0, 1), (14, 1), (15.6, 1.15), (16, 1), (30, 1), (31.7, 1.2), (32, 1.06), (47, 1.06), (48, 1), (64, 1), (67.6, 1.45), (68, 1)))
    A, B = "C | Dm/F | G | G | C | Am | Dm7 | G", "Am | Em | F | C | Dm | G | Em7 | G"
    p = {b: s.prog(b, x) for b, x in ((0, A), (8, B), (16, A), (24, H["C"]), (32, A), (40, B), (48, H["A"]), (56, H["B"]), (64, "C | G/C | C | G"))}
    s.pad(p[0], muted, 52, .08, .6, .5, 3, dyn=(.4, 1))
    s.pad(p[8] + p[16] + p[24], muted, 52, .09, .6, .5, 3, dyn=(.8, 1.1))
    s.pad(p[48] + p[56] + p[64], muted, 52, .09, .6, .5, 4, dyn=(.8, 1))
    s.fig(p[8] + p[16] + p[24] + p[48] + p[56], cello, 36, "R:3", .15, -.2, .4)
    for b in (0, 8, 24, 48, 56):
        s.fig(p[b], musicbox, 60, "R:1 5:1 3^:1", .16, -.25, .4)
    tune = "G4:1 | E5:2 D5:1 | A4:2 B4:1 | D5:3 | r:2 G4:1 | E5:2 D5:1 | C5:2 E5:1 | D5:2 A4:1 | B4:2 r:1"
    s.line(0, tune, musicbox, .4, .1, .4, up=12)
    s.line(8, "C5:2 D5:1 | E5:2 B4:1 | A4:2 C5:1 | G4:3 | F4:2 A4:1 | D5:2 B4:1 | G4:2 B4:1 | D5:2 r:1", musicbox, .36, .1, .4, up=12)
    s.line(8, "A3:3 | G3:2 B3:1 | C4:2 A3:1 | E4,:3 | D4:2 F4:1 | B3:2 D4:1 | B3:3 | G3:2 r:1", violin, .2, -.3, .45)
    s.line(16, tune, ooh, .26, -.05, .5)
    s.line(16, "r:3 | r:1 C6:1 A5:1 | r:3 | r:1 B5:1 D6:1 | r:3 | r:1 E6:1 C6:1 | r:3 | r:1 D6:1 G5:1", musicbox, .2, .3, .5)
    s.line(24, T3["C"], violins, .3, .1, .45, force=.45)
    s.line(24, "A3:3 | C4:3 | B3:3 | D4:2 B3:1 | C4:3 | G3:2 C4:1 | E4:3 | B3:2 r:1", celli, .18, -.35, .4)
    # Awake: ten past four in the morning. Half the notes are missing and nobody is conducting.
    s.pad(p[32], glass, 55, .06, .7, .7, 2, dyn=(1, .7))
    s.line(32, "G4:1 | r:2 D5:1 | A4:2 r:1 | r:3 | r:2 G4:1 | E5:2 r:1 | r:2 E5:1 | r:3 | B4:2 r:1", musicbox, .34, .1, .6, up=12)
    s.line(40, "C5:2 r:1 | r:2 B4:1 | r:3 | G4:3 | r:3 | D5:2 r:1 | r:2 B4:1 | r:3", musicbox, .3, .1, .6, up=12)
    s.line(40, "r:3 | r:3 | A3:3 | G3:3 | r:3 | r:3 | B3:3 | D4:2 r:1", cello, .24, -.3, .5)
    s.line(48, T3["A"], musicbox, .38, .1, .4, up=12)
    s.line(48, "E4:3 | C4:2 F4:1 | D4:3 | B3:3 | C4:3 | F4:2 A3:1 | D4:3 | C4:2 r:1", violins, .2, -.3, .45)
    s.line(56, T3["B"], musicbox, .36, .1, .4, up=12)
    s.line(56, T3["B"], violins, .28, -.15, .45, force=.45)
    s.line(56, "r:3 | r:1 F6:1 A6:1 | r:3 | r:1 C6:1 E6:1 | r:3 | r:1 A6:1 E6:1 | r:3 | r:1 B5:1 D6:1", celesta, .13, .45, .6)
    s.line(64, "G4:1 | E5:2 D5:1 | A4:3 | r:3 | r:3", musicbox, .3, .1, .6, up=12)
    return s


@piece("The Bone Orchard: bowed psaltery, contrabass, wooden flute, rain on hide drums, wind through six of seven ribs, old people humming", -23)
def bone_orchard():
    s = Song(58, 36, 4, key=-5, room="cave", force=.5)
    p = {b: s.prog(b, x) for b, x in ((0, "Am | - | - | -"), (4, "Am | Am | C | G | F | C/E | Dm | Em"), (12, "F | G | Am | Em | F | G | C | Dm"), (20, "Am | F | G | G"), (24, H["A"]), (32, "F | C/E | Dm | Em"))}
    s.fig([x for b, g in p.items() for x in g], bass, 28, "R:4", .28, 0, .25)
    s.pad(p[12], muted, 50, .08, .6, .4, 3, dyn=(.6, 1))
    s.pad(p[20], giants, 45, .07, .5, .4, 2)
    s.pad(p[24], muted, 52, .08, .6, .4, 4, dyn=(.7, 1.2))
    s.pad(p[24] + p[32], ohh, 48, .06, .6, .5, 3, dyn=(1, .6))
    s.line(4, "A4:2 C5:1 B4:1 | A4:3 E4:1 | G4:2 C5:1 D5:1 | B4:3 r:1 | A4:2 F5:1 E5:1 | C5:3 G4:1 | F4:1 A4:1 D5:1 C5:1 | B4:3 r:1", psaltery, .38, .1, .35)
    s.line(4, "r:4 | r:2 A3:1 E4:1 | r:4 | r:2 G3:1 D4:1 | r:4 | r:2 G3:1 E4:1 | r:4 | r:2 E3:1 G3:1", nylon, .24, -.3, .4)
    s.line(12, "C5:2 A4:2 | D5:2 B4:1 G4:1 | E5:3 C5:1 | B4,:4 | A4:2 C5:2 | D5:2 E5:1 D5:1 | E5:4 | D5:3 r:1", flute, .36, -.15, .45)
    s.line(12, "F4:4 | G4:4 | C5:2 A4:2 | G4:4 | F4:2 A4:2 | G4:4 | G4:4 | F4:3 r:1", psaltery, .18, .35, .45)
    s.line(20, "G3:1 | E4:3 D4:1 | A3:3 B3:1 | D4:4 | r:4", hummer, .32, .05, .4)
    s.line(20, "G2:1 | E3:3 D3:1 | A2:3 B2:1 | D3:4 | r:4", giants, .3, -.1, .4)
    s.line(20, "r:4 | r:4 | r:4 | r:1 B4:1 D5:1 r:1", psaltery, .2, .2, .5)
    # A giant turns its head.
    s.line(24, T4["A"], celli, .38, -.15, .4, force=.6)
    s.line(24, "G2:1 | E3:3 D3:1 | A2:2 B2:2 | D3:4 | r:3 G2:1 | E3:3 D3:1 | A2:2 C3:2 | B2:4 | r:4", giants, .32, 0, .4)
    s.line(24, "r:4 | F5:2 A5:2 | G5:4 | B5:2 G5:2 | C6:4 | A5:2 F5:2 | G5:4 | D5:4", flute, .22, .3, .5)
    s.line(32, "A4:2 F5:1 E5:1 | C5:3 G4:1 | F4:1 A4:1 D5:1 C5:1 | B4:3 r:1", psaltery, .3, .1, .45, dyn=(1, .75))
    s.hits([*range(4, 24), *range(32, 36)], "hide", "X.........x.....", .2, 0, .3)
    s.hits(range(24, 32), "taiko", "X.......x.x.....", .22, 0, .35)
    if s.wet.size > 2:
        r = np.random.default_rng(5)
        s.bed(strew(s.n, r, 460, lambda r: drum("tek", .5, int(r.integers(4))) * r.uniform(.03, .3)) + strew(s.n, r, 120, lambda r: drum("dum", .5, int(r.integers(4))) * r.uniform(.03, .25)), .035, .3)
        t = np.arange(s.n) / s.n
        ribs = sum(loop_noise(s.n, lambda f, m=m: bell(f, midi(m - 5), 8) + .25 * bell(f, 2 * midi(m - 5), 12), r) * np.clip(np.sin(TAU * (5 * t - j / 6)), 0, 1) ** 3 for j, m in enumerate((55, 64, 62, 57, 59, 62)))
        s.bed(ribs, .07, .5)
        s.bed(gusts(s.n, r, 300, 260, 15), .04, .2)
    return s


@piece("The Borrowed Moon: accordion waltz, glockenspiel, glass harmonica, a typewriter for a drum, a ship's horn", -22)
def borrowed_moon():
    s = Song(138, 112, 3, key=-2, room="stage", force=.55, slow=((0, 1), (54, 1), (56, 1.12), (58, 1.06), (70, 1.06), (72, 1), (112, 1)))
    A = "Am | Am | Dm | Dm | E7 | E7 | Am | Am | Am | A7 | Dm | Dm | Am | E7 | Am | E7"
    B = "F | C | G7 | C | F | C | E7 | Am | F | C | G7 | C | Dm | Am | F | E7"
    p = {0: s.prog(0, A), 16: s.prog(16, B), 32: s.prog(32, A), 48: s.prog(48, "Am | F | Dm | E7 | Am | F | Bm7b5 | E7"), 56: s.prog(56, H["A"]), 64: s.prog(64, H["B"]), 72: s.prog(72, B), 88: s.prog(88, A), 104: s.prog(104, "Am | - | Dm | - | E7 | - | Am | E7")}
    for b, g in p.items():
        if b in (56, 64):
            s.pad(g, glass, 55, .08, .6, .5, 3)
            s.fig(g, harp, 43, "R:1 5:1 3^:1", .2, -.3, .4)
            s.fig(g, bass, 28, "R:3", .2, 0, .25)
            continue
        s.fig(g, upright, 33, "R:3", .3, 0, .1)
        s.pad(g, nylon if b in (0, 48, 104) else squeezebox, 57, .1 if b in (0, 48, 104) else .055, .4, .2, 3, "r:1 x:1 x:1", .55)
    tune = ("E5:2 C5:1 | A4:2 C5:1 | D5:2 F5:1 | A5,:3 | G#5:2 F5:1 | E5:2 D5:1 | C5:1 B4:1 C5:1 | A4,:3 | "
            "E5:2 C5:1 | A4:1 C#5:1 E5:1 | F5:2 E5:1 | D5:3 | C5:2 E5:1 | D5:1 B4:1 G#4:1 | A4:3 | r:3")
    high = "A5:2 F5:1 | G5:2 E5:1 | F5:2 D5:1 | E5:3 | A5:2 F5:1 | G5:2 E5:1 | D5:1 E5:1 G#5:1 | A5:3 | A5:2 F5:1 | G5:2 E5:1 | F5:2 D5:1 | C5:1 D5:1 E5:1 | F5:2 D5:1 | E5:2 C5:1 | A4:2 C5:1 | B4:3"
    s.line(0, tune, accordion, .36, .1, .25)
    s.line(16, high, glass, .32, .2, .4)
    s.line(16, high, glock, .13, .35, .4, up=12)
    s.line(32, tune, violin, .34, .15, .35)
    s.line(32, "C5:3 | A4:3 | F4:3 | D5:3 | E5:3 | B4:3 | A4:3 | E4:3 | C5:3 | G4:3 | A4:3 | F4:3 | E4:3 | G#4:3 | A4:3 | r:3", accordion, .18, -.3, .3)
    s.line(48, "r:1 C6:1 A5:1 | F5:3 | r:1 F5:1 A5:1 | G#5:3 | r:1 E6:1 C6:1 | A5:3 | r:1 D6:1 B5:1 | G#5:3", celesta, .26, .3, .45)
    # Home hangs in the black sky, blue and close, with a square cut out of it.
    s.line(56, T3["A"], celesta, .32, .15, .5, up=12)
    s.line(56, T3["A"], violins, .22, -.15, .5)
    s.line(64, T3["B"], violins, .32, -.1, .5)
    s.line(64, T3["B"], glass, .22, .2, .5, up=12)
    s.line(64, "C4:3 | A3:2 C4:1 | D4:3 | E4:2 G3:1 | A3:3 | C4:2 A3:1 | F3:2 A3:1 | B3:3", cello, .24, -.35, .4)
    s.line(72, high, violins, .3, -.1, .35, up=0)
    s.line(72, high, glock, .1, .4, .4, up=12)
    s.line(72, "C4:3 | E4:3 | D4:2 B3:1 | C4:3 | F4:3 | E4:2 G4:1 | G#4:2 E4:1 | C4:3 | C4:3 | E4:3 | D4:2 G4:1 | G4:3 | A4:2 F4:1 | E4:3 | F4:2 A4:1 | G#4:3", horns, .2, .25, .35)
    s.line(88, tune, accordion, .36, .1, .25)
    s.line(88, tune, glock, .1, .4, .4, up=12)
    s.line(88, "C5:3 | A4:3 | F4:3 | D5:3 | E5:3 | B4:3 | A4:3 | E4:3 | C5:3 | G4:3 | A4:3 | F4:3 | E4:3 | G#4:3 | A4:3 | r:3", fiddle, .16, -.35, .35)
    s.line(104, "E5:2 C5:1 | A4:3 | r:3 | F5:2 D5:1 | r:3 | E5:2 B4:1 | A4:3 | r:3", accordion, .26, .1, .4, dyn=(1, .8))
    for a, b in ((0, 16), (16, 32), (32, 48), (72, 88), (88, 104)):
        s.hits(range(a, b), "key", "..x.xx", .08, .4, .1)
        s.hits(range(a + 7, b, 8), "margin", "x.....", .06, .5, .3)
        s.hits(range(a + 7, b, 8), "carriage", "..x...", .08, .4, .1)
    s.hits([*range(48, 56), *range(104, 112)], "key", "x.....", .06, .4, .2)
    s.hits([*range(32, 48), *range(72, 104)], "shaker", "..x.x.", .03, -.4, .1)
    s.hits([72], "cymbal", "x.....", .07, 0, .3)
    if s.wet.size > 2:
        for beat, pan in ((16 * 3 - 4, -.5), (55 * 3, .5), (111 * 3, -.3)):
            s.add(beat, level(ship_horn(0, np.random.default_rng(2))), .12, pan, .8)
    return s


@piece("The Seventh Expedition: six anthems over one snare. All six are one tune, each with another wrong note, until all six bands play at once", -22)
def seventh_expedition():
    s = Song(120, 72, 4, room="stage", force=.65)
    wrong = ["A4 E5 D5 A4 B4 D5", "G4 F5 D5 A4 B4 D5", "G4 E5 C5 A4 B4 D5", "G4 E5 D5 Bb4 B4 D5", "G4 E5 D5 A4 Bb4 D5", "G4 E5 D5 A4 B4 E5"]
    prog = "C,F | G | C,F | G | C | G | F,G | G"

    def bells(b, t):
        s.line(b, t, handbell, .34, -.3, .4, up=12)
        s.pad(s.prog(b, prog), handbell, 60, .07, .5, .35, 3, "r:1 x:1")

    def horns_(b, t):
        s.line(b, t, brass, .36, .1, .3)
        s.pad(s.prog(b, prog), horns, 52, .07, .5, .3, 3, "x:1.5 x:.5 x:1 x:1", .8)
        s.fig(s.prog(b, prog), lowbrass, 33, "R:1 5:1", .2, -.1, .15, .7)

    def fife(b, t):
        s.line(b, t, flute, .32, .3, .3, up=12)
        s.line(b, t, fiddle, .22, -.2, .25)
        s.pad(s.prog(b, prog), nylon, 57, .1, .4, .2, 3, "r:.5 x:.5", .6)

    def forge(b, t):
        s.line(b, t, bassoon, .4, 0, .2, up=-12)
        s.pad(s.prog(b, prog), harmonium, 57, .075, .5, .25, 3)
        s.hits(range(b, b + 8), "anvil", "....x.......x...", .09, .4, .3)

    def salon(b, t):
        s.line(b, t, violin, .34, .15, .35)
        s.pad(s.prog(b, prog), pizz, 55, .12, .4, .25, 3, "r:.5 x:.5", .5)
        s.fig(s.prog(b, prog), pizz, 36, "R:1 5:1", .24, -.2, .2)

    def pipes(b, t):
        s.line(b, t, tube, .32, 0, .3)
        s.pad(s.prog(b, prog), squeezebox, 55, .055, .4, .2, 3, "x:1 r:1", .6)
        s.hits(range(b, b + 8), "tink", "x...x...x...x.x.", .04, .4, .2)

    rest = " | E5:1 F5:1 E5:1 C5:1 | D5:1 B4:1 G4:2 | A4:1 C5:1 B4:1 A4:1 | G4:3 r:1"
    for i, (key, band_) in enumerate(((0, bells), (5, horns_), (-2, fife), (3, forge), (-4, salon), (1, pipes))):
        a, e, d, l, h, f = wrong[i].split()
        s.key = key
        head = f"{e}:1.5 {d}:.5 {l}:1 {h}:1 | {f},:3 "
        band_(i * 8, f"{a}:1 | {head}{a}:1 | {head}r:1" + rest)
        if band_ is not horns_:
            s.fig(s.prog(i * 8, prog), upright, 33, "R:2", .22, 0, .1)
    s.key = 0
    # Bar 48: the table with six flags. Somebody fetches the seventh cup, and for once they agree.
    q = s.prog(48, "Am | F | C | G | Am | F | Gsus4 | G")
    s.pad(q, muted, 55, .08, .6, .4, 3, dyn=(.5, 1.1))
    s.line(48, "r:2 E5:1 C5:1 | A4:4 | r:2 G4:1 C5:1 | B4:4 | r:2 E5:1 A5:1 | F5:2 E5:1 C5:1 | D5:4 | r:4", violin, .28, .1, .4)
    s.fig(q, harp, 43, "R:1 5:1 8:1 3^:1", .18, -.3, .35)
    ok = "G4:1 | E5:1.5 D5:.5 A4:1 B4:1 | D5,:3 G4:1 | E5:1.5 D5:.5 A4:1 B4:1 | D5:2 E5:1 G5:1 | A5:1 G5:1 E5:1 C5:1 | D5:1 B4:1 G4:2 | A4:1 C5:1 B4:1 A4:1 | G4:2 r:2"
    for b in (56, 64):
        g = s.prog(b, "C,F | G | C,F | G,Em | F,C | G,Em | F,G | G")
        s.line(b, ok, brass, .32, .15, .3)
        s.line(b, ok, violins, .24, -.2, .35)
        s.line(b, ok, flute, .2, .35, .35, up=12)
        s.pad(g, horns, 52, .07, .5, .3, 3, "x:1.5 x:.5 x:1 x:1", .8)
        s.fig(g, lowbrass, 33, "R:1 5:1", .22, -.1, .15, .7)
        s.fig(g, spicc, 48, "8:.5 5:.5 8:.5 3^:.5", .14, -.35, .2)
        if b == 64:
            s.line(b, ok, handbell, .16, -.4, .4, up=12)
            s.line(b, "C4:4 | B3:4 | C4:2 A3:2 | B3:2 B3:2 | C4:2 E4:2 | D4:2 B3:2 | A3:2 D4:2 | D4:3 r:1", celli, .2, -.3, .3)
    s.hits([*range(0, 48), *range(52, 72)], "snare", "X.oox.x.X.oox.xxX.oox.x.X.oxxoxx", .13, .1, .2, 2)
    s.hits(range(56, 72), "field", "X...x...X...x.x.", .12, 0, .25)
    s.hits([*range(0, 48), *range(56, 72)], "bassdrum", "x...x...", .2, 0, .1)
    s.hits([*range(7, 48, 8), 63, 71], "cymbal", "............x...", .05, -.3, .3)
    s.hits([56, 64], "cymbal", "X...............", .08, .2, .3)
    return s


@piece("The False Heaven: glass harmonica and a choir that never breathes, until the street bells have rung", -23)
def false_heaven():
    s = Song(56, 36, 4, key=2, room="sky", force=.45)
    X, Y = "Cmaj7 | D/C | Cmaj7 | D/C | Am | Em7/G | Fmaj7 | G/F", "Cmaj7 | D/C | Cmaj7 | D/C | Fmaj7 | Em7 | Dm7 | Gsus4,G"
    a, b, c, d, e = s.prog(0, X), s.prog(8, Y), s.prog(16, "C | F | G | -"), s.prog(20, H["B"]), s.prog(28, X)
    s.pad(a, ooh, 57, .11, .7, .3, 4, legato=1.12)
    s.pad(b, aah, 57, .085, .7, .3, 4, legato=1.12, dyn=(.8, 1.15))
    s.pad(b, ohh, 45, .08, .5, .3, 3, legato=1.12)
    s.pad(d, ohh, 52, .08, .6, .35, 4, legato=.9, dyn=(.7, 1.1))
    s.pad(e, ooh, 57, .1, .7, .3, 4, legato=1.12, dyn=(1, .8))
    s.fig(a + b + e, strings, 36, "R:4", .12, 0, .3, 1.1)
    s.fig(b, harp, 48, ROLL, .12, -.35, .35)
    s.line(0, "r:2 E5:1 G5:1 | F#5:3 D5:1 | B4:2 E5:2 | F#5:4 | E5:2 C5:1 B4:1 | D5:2 B4:2 | A4:2 C5:1 E5:1 | D5:4", glass, .32, .1, .35, up=12)
    s.line(8, "r:2 E5:1 G5:1 | A5:3 F#5:1 | G5:2 E5:1 B4:1 | D5:4 | C5:2 A4:2 | B4:2 G4:2 | F4:1 A4:1 C5:1 E5:1 | D5:3 r:1", glass, .3, .1, .35, up=12)
    s.line(8, "r:2 E4:1 G4:1 | A4:3 F#4:1 | G4:2 E4:1 B3:1 | D4,:4 | C4:2 A3:2 | B3:2 G3:2 | F3:1 A3:1 C4:1 E4:1 | D4:3 r:1", violins, .2, -.2, .4, up=12)
    s.line(8, "r:4 | r:2 D6:1 A6:1 | r:4 | r:2 D6:1 F#6:1 | r:4 | r:4 | r:4 | r:4", celesta, .12, .5, .5)
    s.line(16, "G4:1 | E5:3 D5:1 | A4:3 B4:1 | r:4 | r:4", streetbell, .3, 0, .35)
    # The choir has taken its first breath in 600 years. Now it sings in phrases.
    s.line(20, T4["B"], aah, .3, .05, .4, dyn=(.9, 1.1))
    s.line(20, T4["B"], violins, .26, -.15, .4)
    s.line(20, "E4:4 | F4:2 A3:2 | D4:4 | G4:2 E4:2 | F4:4 | E4:2 C4:2 | A3:2 F4:2 | D4:4", horns, .2, .3, .4)
    s.fig(d, harp, 43, ROLL, .14, -.35, .35)
    s.fig(d, bass, 28, "R:4", .2, 0, .25)
    s.line(28, "r:4 | F#5:3 D5:1 | r:4 | F#5:4 | r:4 | D5:2 B4:2 | r:4 | D5:4", glass, .24, .1, .4, up=12)
    if s.wet.size > 2:
        s.add(18 * 4, drum("tink") * .5 + np.pad(drum("clank"), (0, max(0, len(drum("tink")) - len(drum("clank")))))[:len(drum("tink"))], .1, .1, .5)  # the cracked one
        r = np.random.default_rng(8)
        n = N(2.4)
        s.add(19 * 4 + 1.2, level(norm(noise(n, lambda f, t: bell(f, 1100 + 500 * t, 700) + .4 * bell(f, 2600, 900), r)) * curve(n, (0, 0), (.75, 1), (.9, .3), (1, 0))), .14, 0, .3)
    return s


@piece("The Empty Throne: spinet and string quartet that keep stopping to listen, call bells in the wrong order", -22)
def empty_throne():
    s = Song(72, 46, 4, key=3, room="chamber", force=.5, slow=((0, 1), (6.5, 1), (7.8, 1.25), (8, 1), (16.5, 1), (17.8, 1.2), (18, 1), (26.5, 1), (27.9, 1.2), (28, 1.02), (43, 1.02), (44.9, 1.25), (45.5, 1.1), (46, 1)))
    a, b = s.prog(0, "Am | E/G# | C/G | D/F# | Fmaj7 | C/E | Dm | E"), s.prog(10, "F | G | Em | Am | Dm | G | C | E7")
    c, d, e = s.prog(19, "Am | E/G# | C/G | D/F# | Fmaj7 | C/E | Dm | E"), s.prog(28, H["A"]), s.prog(36, "F | G | Em | Am | Dm | F | E7sus4 | E")
    arp = "R:.5 5:.5 8:.5 3^:.5 8:.5 5:.5 3^:.5 8:.5"
    s.fig(a + c, spinet, 45, arp, .2, -.25, .25)
    s.fig(b + e, spinet, 45, "R:1 8:.5 5:.5 3^:1 5:1", .18, -.25, .25)
    s.fig(a, pizz, 33, "R:2 5:1 R:1", .26, -.1, .25)
    s.fig(b + c + e, cello, 33, "R:2 5:2", .2, -.35, .3)
    s.fig(d, bass, 28, "R:4", .2, 0, .3)
    s.pad(b + c, muted, 53, .06, .5, .35, 3)
    s.pad(d + e, strings, 53, .07, .6, .4, 4, dyn=(.6, 1.1))
    one = "E5:2 C5:1 A4:1 | B4:3 E5:1 | E5:2 D5:1 C5:1 | D5:2 A4:2 | A4:1 C5:1 F5:1.5 E5:.5 | E5:2 G4:1 C5:1 | D5:1 F5:1 A4:1 D5:1 | B4:2 r:2"
    s.line(0, one, violin, .36, .25, .35)
    s.line(0, "r:4 | r:4 | G4:2 F4:1 E4:1 | F#4,:4 | r:1 A4:1 A4:2 | G4:2 E4:2 | F4:2 F4:2 | G#4:2 r:2", violin, .2, -.1, .35)
    s.line(10, "A4:1 C5:1 F5:2 | B4:1 D5:1 G5:2 | G5:1 F#5:.5 E5:.5 B4:2 | C5:1 D5:.5 C5:.5 A4:2 | F5:2 D5:1 A4:1 | D5:1 B4:1 G4:2 | E5:1 C5:1 G4:1 C5:1 | B4:2 G#4:1 r:1", violin, .36, .25, .35)
    s.line(10, "r:2 A3:1 C4:1 | r:2 B3:1 D4:1 | E4:2 G4:2 | r:2 E4:1 C4:1 | A3:2 F4:2 | r:2 D4:1 B3:1 | G3:2 E4:2 | D4:2 B3:1 r:1", cello, .28, -.35, .3)
    s.line(19, one, violins, .32, .2, .35)
    s.line(19, "r:2 A3:1 C4:1 | B3:2 G#3:2 | G3:2 E4:2 | D4:4 | C4:2 A3:2 | G3:2 C4:2 | F4:2 D4:2 | E4:2 r:2", cello, .24, -.35, .3)
    # Whoever sat here hummed at work. The palace still knows it.
    s.fig(d, spinet, 48, "8:1 5:1 3^:1 5:1", .14, -.3, .35)
    s.line(28, T4["A"], cello, .4, -.1, .4, force=.6)
    s.line(28, "r:4 | F5:2 A5:2 | G5:3 B4:1 | B4:2 G5:2 | C5:4 | C5:2 F5:2 | D5:4 | r:4", violin, .22, .3, .4)
    s.line(36, "A4:1 C5:1 F5:2 | B4:1 D5:1 G5:2 | G5:1 F#5:.5 E5:.5 B4:2 | C5:1 D5:.5 C5:.5 A4:2 | F5:2 D5:1 A4:1 | C5:2 A4:2 | A4:4 | G#4:2 r:2", violins, .3, .15, .4, dyn=(1, .8))
    for beat, nt, pan in ((32, "E6", -.6), (34, "B5", .5), (37, "G5", -.2), (72.5, "D6", .6), (74, "A5", -.5), (109, "D6", .3), (110.5, "G5", -.5), (177, "D6", .4), (179, "A5", -.4), (182, "E6", 0)):
        s.note(beat, 2, pitch(nt), callbell, .16, pan, .5)
    s.line(9, "r:3 E4:1", spinet, .2, -.2, .4)
    s.line(18, "r:3 E4:1", cello, .2, -.2, .4)
    return s


# ---------------------------------------------------------------- endings

DRIFT = "G5 | - | Em7 | - | Dsus2 | - | Em | - | Asus2 | - | Em7 | - | Dsus2 | - | G5 | - | Em7 | - | Dsus2 | -"  # only the first six notes: nothing leans home


@piece("ending 1, you take the chair: one person hums alone and the cord keeps ringing", -23)
def ending_inherit():
    s = Song(66, 32, 3, room="church", force=.45, slow=((0, 1), (6, 1), (7.8, 1.25), (8, 1), (14, 1), (15.8, 1.25), (16, 1), (23, 1), (24, 1.05), (29, 1.1), (31.8, 1.45), (32, 1)))
    s.fig(s.prog(0, "Am | F | G | Em | Am | F | Dm | Gsus4 | F | C/E | Dm | Am | F | C/E | Dm | Gsus4 | " + H["A"] + " | Am | Dm/F | G | Em | F | Dm | Gsus4 | -"), piano, 38, "R:1 5:1 3^:1", .22, -.15, .25, 2)
    s.pad(s.prog(8, "F | C/E | Dm | Am | F | C/E | Dm | Gsus4 | " + H["A"]), muted, 52, .075, .6, .4, 3, dyn=(.5, 1.2))
    s.line(0, "G3:1 | E4:2 D4:1 | A3:2 B3:1 | D4:3 | r:2 G3:1 | E4:2 D4:1 | A3:2 C4:1 | D4:3 | r:3", hummer, .38, .05, .3)
    s.line(8, "A4:2 C5:1 | G4:2 E4:1 | F4:2 A4:1 | E4:3 | A4:2 C5:1 | E5:2 C5:1 | D5:2 A4:1 | D5:2 r:1", piano, .34, .1, .3, legato=1.6)
    s.line(16, T3["A"], cello, .34, -.1, .35)
    s.line(16, T3["A"], violins, .16, .2, .4)
    s.line(24, "G3:1 | E4:2 D4:1 | A3:2 B3:1 | D4:3 | r:2 G3:1 | A3:2 C4:1 | D4:2 A3:1 | D4:3 | r:3", hummer, .38, .05, .35)
    for beat, nt, pan in ((9.5, "D6", .6), (22, "A5", -.6), (23, "A5", -.6), (37.5, "E6", .4), (46, "B5", -.4), (70.5, "G5", .6), (93, "D6", 0), (94, "D6", 0), (95, "D6", 0)):
        s.note(beat, 1, pitch(nt), callbell, .13, pan, .5)
    return s


@piece("ending 2, everything goes to seed: eight very deep voices, harp, flute, and a bird that nobody knows", -22)
def ending_release():
    s = Song(60, 28, 4, key=-3, room="sky", force=.55)
    p = [s.prog(0, "C | Dm/F | G | -"), s.prog(4, H["A"]), s.prog(12, "F | G | Em7 | Am | Dm7 | F | Gsus4 | G"), s.prog(20, H["D"])]
    s.pad(p[0], muted, 50, .08, .6, .3, 3)
    s.pad(p[1] + p[2] + p[3], strings, 55, .085, .6, .3, 4, dyn=(.6, 1.2))
    s.fig(p[1] + p[2] + p[3], harp, 43, ROLL, .18, -.35, .3)
    s.fig(p[0] + p[1] + p[2] + p[3], bass, 28, "R:4", .22, 0, .2)
    s.line(0, "G2:1 | E3:3 D3:1 | A2:3 B2:1 | D3:4 | r:4", giants, .44, 0, .3)
    s.line(4, T4["A"], flute, .34, .2, .4, up=0)
    s.line(4, "G2:4 | A2:4 | B2:4 | G2:4 | A2:4 | A2:4 | D3:4 | C3:3 r:1", giants, .24, -.1, .35)
    s.line(12, "A4:1 C5:1 F5:2 | B4:1 D5:1 G5:2 | B4:2 G5:1 D5:1 | E5:3 C5:1 | F5:2 A5:1 F5:1 | A5:2 G5:1 F5:1 | D5:2 G5:2 | D5:3 r:1", violins, .34, .1, .4, dyn=(.8, 1.1))
    s.line(12, "F3:2 A3:2 | G3:4 | E3:2 G3:2 | A3:4 | F3:2 D3:2 | A3:4 | G3:4 | r:4", giants, .26, -.1, .35)
    s.line(20, T4["D"], violins, .36, .1, .4)
    s.line(20, T4["D"], horns, .26, .25, .4, up=-12)
    s.pad(p[3], aah, 57, .06, .7, .4, 4, dyn=(.7, 1.1))
    s.line(27, "G2:1 | E3:2 D3:2", giants, .3, 0, .4)
    if s.wet.size > 2:
        r = np.random.default_rng(12)
        for beat, v in ((13.3, .04), (45.6, .05), (109.4, .09), (110.6, .07)):
            s.add(beat, level(v_bird("idle", int(r.integers(3)), r)), v, .5, .5)
    s.hits(range(12, 19), "cymbal", "x...............", .025, 0, .3)
    s.hits([20], "cymbal", "X...............", .09, 0, .3)
    s.hits([19], "swell", "......x.........", .07, 0, .2)
    return s


@piece("ending 3, ten lamps drift apart: ten voices hum at ten speeds and none gets home", -23)
def ending_destroy():
    s = Song(54, 20, 4, room="sky", force=.45)
    s.pad(s.prog(0, DRIFT), muted, 48, .08, .6, .4, 3, legato=1.1)
    s.fig(s.prog(0, DRIFT), glass, 43, "R:8", .13, 0, .4)
    who = ((musicbox, 12), (hummer, -12), (celesta, 12), (glass, 12), (kalimba, 0), (psaltery, 0), (harp, 0), (flute, 0), (squeezebox, 0), (piano, 0))
    for i, (fn, up) in enumerate(who):
        beat, speed = i * 6.5 + 1, (1, 1.25, 1.5, 1.1, 1.75, 2, 1.35, 1.6, 2.2, 2.5)[i]
        for k, (nt, d) in enumerate(zip("G4 E5 D5 A4 B4 D5".split(), (1, 2, 1, 2, 1, 3))):
            s.note(beat, d * speed, pitch(nt) + up, fn, .3 * (1 - .13 * k), (i % 5 - 2) * .33, .25 + .08 * k, tag="line")
            beat += d * speed
    return s


@piece("ending 4, everyone keeps it together: each world gives one note, then the whole theme at full size, with its last note", -21)
def ending_complete():
    s = Song(84, 76, 3, key=2, room="hall", force=.6, slow=((0, 1.1), (7, 1.1), (8, 1), (32, 1), (46, 1), (47.7, 1.15), (48, 1.03), (62, 1.03), (66, 1.1), (69, 1.05), (72, 1.12), (75.8, 1.4), (76, 1.1)))
    who = (("G4", "C/G", musicbox, 12), ("E5", "Am", dulcimer, 0), ("D5", "G/B", whistler, 12), ("A4", "F", psaltery, 0), ("B4", "Em", glass, 12), ("D5", "Gsus4", spinet, 0), ("C5", "C", accordion, 0))
    for i, (nt, ch, fn, up) in enumerate(who):
        s.note(i * 3, 3 if i < 6 else 4, pitch(nt) + up, fn, .36, (-.5, .5, -.3, .3, -.4, .4, 0)[i], .45, tag=f"gift{i}")
    s.pad(s.prog(0, " | ".join(c for _, c, _, _ in who) + " | -"), muted, 52, .08, .6, .5, 3, dyn=(.4, 1.1))
    p = {b: s.prog(b, H[x]) for b, x in ((8, "A"), (16, "B"), (24, "C"), (32, "D"), (40, "C"), (48, "B"), (56, "D"))}
    end = s.prog(64, "C | Dm/F | G | C | F | Fm | C | F | Fm | C | - | -")
    s.fig(p[8] + p[16], piano, 40, WALTZ, .19, -.15, .3, 1.8)
    s.fig(p[24] + p[32] + p[40] + p[48] + p[56], harp, 40, WALTZ, .19, -.35, .35)
    s.fig(end[:9], piano, 40, "R:.5 5:.5 8:.5 3^:.5 8:1", .2, -.15, .3, 1.8)
    s.fig(p[8] + p[16] + p[24] + p[32] + p[40] + p[48] + p[56] + end, bass, 28, "R:3", .24, 0, .2)
    s.pad(p[8] + p[16], muted, 55, .075, .6, .45, 3)
    s.pad(p[24] + p[32], strings, 55, .085, .6, .4, 4, dyn=(.8, 1.1))
    s.pad(p[40] + p[48], muted, 55, .075, .6, .5, 3)
    s.pad(p[56], strings, 57, .09, .6, .4, 4, dyn=(1, 1.3))
    s.pad(p[32] + p[56], aah, 57, .065, .7, .45, 4)
    s.pad(end, muted, 55, .08, .6, .5, 3, dyn=(1, .5))
    s.line(8, T3["A"], fiddle, .32, .1, .35)
    s.line(8, T3["A"], piano, .22, .1, .3, legato=1.5)
    s.line(16, T3["B"], squeezebox, .28, .2, .3)
    s.line(16, T3["B"], whistler, .18, -.2, .45, up=12)
    s.line(16, "E4:3 | C4:2 F4:1 | D4:3 | E4:2 G4:1 | F4:3 | E4:2 A4:1 | F4:3 | D4:2 r:1", cello, .24, -.35, .35)
    s.line(24, T3["C"], violins, .34, -.1, .4)
    s.line(24, T3["C"], dulcimer, .2, .3, .35)
    s.line(32, T3["D"], violins, .36, -.1, .4)
    s.line(32, T3["D"], horns, .28, .2, .4, up=-12)
    s.line(32, T3["D"], flute, .2, .35, .4, up=12)
    s.line(40, T3["C"], musicbox, .28, .15, .5, up=12)
    s.line(40, T3["C"], glass, .16, -.2, .5)
    s.line(48, T3["B"], cello, .38, -.1, .4, up=-12 + 12)
    s.line(48, "r:3 | r:1 F5:1 A5:1 | r:3 | r:1 E5:1 G5:1 | r:3 | r:1 A5:1 E5:1 | r:3 | r:1 F5:1 G5:1", celesta, .16, .4, .5, up=12)
    s.line(56, T3["D"], violins, .4, -.1, .4, force=.8)
    s.line(56, T3["D"], brass, .3, .15, .4, up=0, force=.7)
    s.line(56, T3["D"], horns, .28, .3, .4, up=-12, force=.75)
    s.line(56, "G3:3 | C4:2 A3:1 | B3:2 G3:1 | G3:2 E3:1 | A3:3 | G3:2 C4:1 | C4:3 | B3:2 r:1", celli, .24, -.4, .35)
    s.line(56, T3["D"], glock, .09, .45, .5, up=12)
    s.line(64, "G4:1 | E5:2 D5:1 | A4:2 B4:1 | D5:3 | C5:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3", violins, .32, .1, .45, dyn=(1, .9))
    s.line(64, "G3:1 | E4:2 D4:1 | A3:2 B3:1 | D4:3 | C4:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3", hummer, .34, 0, .4)
    s.line(64, "G2:1 | E3:2 D3:1 | A2:2 B2:1 | D3:3 | C3:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3 | r:3", giants, .2, 0, .45)
    s.line(68, "A5:1 C6:1 F6:1 | Ab5:1 C6:1 F6:1 | E6:3 | A5:1 C6:1 F6:1 | Ab5:1 C6:1 F6:1 | G6:3 | r:3 | r:3", celesta, .18, .3, .55)
    s.hits(range(16, 32), "tap", "..x.x.", .07, .4, .2)
    s.hits([*range(24, 40), *range(56, 63)], "dum", "X..x..", .2, 0, .15)
    s.hits(range(56, 63), "taiko", "X...x.", .22, 0, .25)
    s.hits([*range(24, 40), *range(56, 63)], "jingle", "..x.x.", .035, -.4, .2)
    s.hits([32, 56], "cymbal", "X.....", .1, 0, .35)
    s.hits([31, 55], "swell", "x.....", .07, 0, .25)
    s.hits([74], "margin", "x.....", .05, .3, .6)
    return s


import battles  # noqa: E402, F401, registers the fights

if __name__ == "__main__":
    for name in MUSIC:
        if not sys.argv[1:] or any(a in name for a in sys.argv[1:]):
            s = score(name)
            c = clashes(s)
            print(f"{name}: {s.sec:.0f} s, {len(s.notes)} notes, {len(c)} clashes", *c, sep="\n  ")
    print(*hum_rule() or ["hum rule holds"], sep="\n")
