"""The music of the fights."""
from music import *
from scores import D4, H, HD, HM, M4, ROLL, T4, WALTZ

D3 = "E4:1 | C5:2 B4:1 | F4:2 G#4:1 | B4:3 | r:2 E4:1 | C5:2 B4:1 | F4:2 A4:1 | G#4:3 | r:3"
M3 = "C4:1 | A4:2 G4:1 | D4:2 E4:1 | G4:3 | r:2 C4:1 | A4:2 G4:1 | D4:2 F4:1 | E4:3 | r:3"


def mark(s, *bars):
    """A cymbal where a section starts and a swell into it."""
    s.hits(bars, "cymbal", "X" + "." * 15, .09, -.2, .25)
    s.hits([b - 1 for b in bars if b], "swell", "." * 6 + "x" + "." * 9, .07, 0, .2)


@piece("fights with bosses: running strings, drums, brass", -19)
def boss():
    s = Song(136, 40, 4, key=-2, room="stage", force=0.75)
    A, B = "Am | Am | F | G | Am | Am | F | E", "C | G | Dm | Am | F | C | Dm | E"
    p = {0: s.prog(0, "Am | Am | F | E"), 4: s.prog(4, A), 12: s.prog(12, B), 20: s.prog(20, A), 28: s.prog(28, "Am | Dm | E | E"), 32: s.prog(32, B)}
    run = "R:.5 R:.5 5:.5 R:.5 8:.5 R:.5 5:.5 3:.5"
    for b, g in p.items():
        if b == 28:
            s.pad(g, aah, 57, .13, .5, .5, 3)
            s.fig(g, bass, 28, "R:4", .34)
            continue
        s.fig(g, spicc, 45, run, .3, -.25, .15)
        s.fig(g, bass, 33, "R:1.5 R:1.5 R:1", .32, .1, .1, .8)
        if b >= 12:
            s.pad(g, strings, 57, .085, .45, .3, 3)
    theme = "E4:1 C5:1.5 B4:.5 A4:1 | E4:3 r:1 | F4:1 A4:1 C5:1.5 D5:.5 | B4:3 r:1 | E4:1 C5:1.5 B4:.5 A4:1 | E5:3 r:1 | C5:1 A4:1 F4:1 A4:1 | G#4:2 B4:1 r:1"
    s.line(4, theme, brass, .42, .1, .3)
    s.line(12, "E5:1.5 D5:.5 C5:1 G4:1 | D5:3 B4:1 | F5:1.5 E5:.5 D5:1 A4:1 | C5:3 E5:1 | A5:1.5 G5:.5 F5:1 C5:1 | G5:2 E5:2 | F5:1 D5:1 A4:1 F5:1 | E5:2 B4:1 r:1", violin, .4, .2, .3)
    s.line(20, theme, brass, .44, .1, .3)
    s.line(20, "r:3 E6:.5 C6:.5 | B5:1 r:3 | r:3 F6:.5 C6:.5 | D6:1 r:3 | r:3 E6:.5 C6:.5 | B5:1 r:3 | r:4 | B5:.5 G#5:.5 E5:1 r:2", glock, .12, .45, .3)
    s.line(20, "C4:4 | A3:4 | A3:2 F4:2 | D4:3 r:1 | C4:4 | A3:4 | F4:2 C4:2 | B3:3 r:1", cello, .26, -.3, .25)
    s.line(28, "E3:1 | C4:3 B3:1 | F3:3 G#3:1 | B3:4 | r:4", lowbrass, .5, 0, .4)
    s.line(32, "E5:1.5 D5:.5 C5:1 G4:1 | D5:3 B4:1 | F5:1.5 E5:.5 D5:1 A4:1 | C5:3 E5:1 | A5:1.5 G5:.5 F5:1 C5:1 | G5:2 E5:2 | F5:1 D5:1 A4:1 F5:1 | E5:2 B4:1 r:1", violin, .38, .2, .3)
    s.line(32, "G4:2 E4:2 | B4:3 G4:1 | A4:2 F4:2 | E4:3 A4:1 | C5:2 A4:2 | E4:2 G4:2 | A4:1 F4:1 D4:1 A4:1 | G#4:3 r:1", brass, .32, -.1, .3)
    s.hits([0, 1, 2, 3], "taiko", "X..x..x.X..x..x.", .3, 0, .25)
    s.hits(range(4, 28), "taiko", "X.....x.X..x....", .3, 0, .2)
    s.hits(range(4, 28), "rim", "..o.x.o...o.x.oo", .1, .35, .2)
    s.hits(range(12, 28), "snare", "....x.......x...", .15, .1, .25)
    s.hits([28, 29], "taiko", "X...............", .4, 0, .5)
    s.hits([30, 31], "taiko", "X...x...X.x.xxxx", .3, 0, .3)
    s.hits([31], "swell", "..x.....", .1, 0, .2)
    s.hits(range(32, 40), "taiko", "X..x..x.X..x..xx", .3, 0, .2)
    s.hits(range(32, 40), "snare", "....X.......X..o", .17, .1, .25)
    s.hits(range(32, 40), "shaker", "x.xox.xox.xox.xo", .05, -.4, .1)
    s.hits([4, 12, 20, 32], "cymbal", "x...............", .11, -.2, .3)
    return s


@piece("the big bosses at the end of a world: organ, choir, drums in three and three and two", -18.5)
def boss_big():
    s = Song(148, 48, 4, key=-4, room="arena", force=0.8)
    A, B, C = "Am | Bb | Am | E | Am | Bb | Dm | E", "F | G | Am | Am | F | G | E | E", "Dm | Am | Bb | F | Dm | Am | Bb | E"
    p = {0: s.prog(0, "Am | - | Bb | E"), 4: s.prog(4, A), 12: s.prog(12, B), 20: s.prog(20, C), 28: s.prog(28, A), 36: s.prog(36, "Am | Dm | E | E"), 40: s.prog(40, B)}
    for b, g in p.items():
        s.fig(g, organ, 33, "R:4", .2, 0, .3)
        if b in (0, 36):
            s.pad(g, ohh, 52, .15, .5, .5, 3)
            continue
        s.fig(g, spicc, 45, "R:.5 R:.5 R:.5 5:.5 5:.5 5:.5 8:.5 5:.5" if b != 20 else "8:.5 5:.5 3:.5 5:.5", .28, -.25, .15)
        s.fig(g, lowbrass, 33, "R:1.5 R:1.5 R:1", .26, .1, .15, .75)
        s.pad(g, organ, 55, .07, .4, .3, 3)
    theme = "A3:1.5 E4:1.5 C4:1 | D4:3 r:1 | E4:1.5 C4:1.5 A3:1 | G#3:3 r:1 | A3:1.5 E4:1.5 A4:1 | Bb4:2 F4:2 | D4:1 F4:1 A4:1 F4:1 | E4:3 r:1"
    lift = "C5:1.5 A4:1.5 F5:1 | D5:1.5 B4:1.5 G5:1 | E5:4 | C5:1 B4:1 A4:1 E5:1 | F5:1.5 C5:1.5 A5:1 | G5:1.5 D5:1.5 B4:1 | B4:1 E5:1 G#5:2 | E5:3 r:1"
    s.line(4, theme, brass, .42, .1, .3)
    s.line(4, theme, lowbrass, .3, -.1, .3, up=-12)
    s.line(12, lift, violin, .38, .2, .35)
    s.line(12, lift, aah, .2, -.2, .5)
    s.line(20, "D5:2 F5:2 | E5:3 C5:1 | D5:2 Bb4:2 | C5:4 | F5:2 A5:2 | E5:3 C5:1 | D5:1 Bb4:1 F5:2 | E5:3 r:1", aah, .34, 0, .5)
    s.line(20, "r:2 A3:1 D4:1 | C4:3 E4:1 | F4:2 D4:2 | A3:4 | r:2 D4:1 F4:1 | E4:3 C4:1 | Bb3:2 D4:2 | B3:3 r:1", brass, .3, .2, .3)
    s.line(28, theme, brass, .44, .1, .3)
    s.line(28, "E5:4 | F5:3 D5:1 | C5:4 | B4:3 r:1 | E5:4 | D5:2 F5:2 | A5:2 F5:2 | E5:3 r:1", violin, .28, .3, .35)
    s.line(36, "E4:1 | C5:3 B4:1 | F4:3 G#4:1 | B4:4 | r:4", streetbell, .34, .1, .6)
    s.line(40, lift, violin, .36, .2, .35)
    s.line(40, lift, aah, .22, -.2, .5)
    s.line(40, "A3:3 C4:1 | B3:3 D4:1 | C4:2 A3:2 | E4:4 | A3:3 C4:1 | D4:3 B3:1 | G#3:2 B3:2 | B3:3 r:1", brass, .34, 0, .3)
    beat = "X.o...X...x.X.o."
    s.hits(range(0, 4), "taiko", "X...........x...", .36, 0, .4)
    s.hits([*range(4, 20), *range(28, 36)], "taiko", beat.replace("...", "..o", 1), .31, 0, .2)
    s.hits(range(20, 28), "taiko", "X.....X.....x...", .31, 0, .25)
    s.hits(range(40, 48), "taiko", "X.oo.xX.oo.xX.xx", .31, 0, .2)
    s.hits([*range(4, 36), *range(40, 48)], "bassdrum", "X.....x.....x...", .26, 0, .1)
    s.hits([*range(12, 20), *range(28, 36), *range(40, 48)], "snare", "......x.....X..o", .15, .1, .25)
    s.hits([0, 36], "gong", "x...............", .3, 0, .4)
    s.hits([4, 12, 20, 28, 40], "cymbal", "x...............", .12, -.2, .3)
    s.hits([3, 39], "swell", "..x.....", .11, .1, .2)
    return s


@piece("the last fight: a waltz between minor and major that falls silent when somebody hums on the stairs", -20)
def final():
    s = Song(112, 48, 3, key=3, slow=((0, 1), (30.5, 1), (32, 1.3), (39, 1.25), (40, 1), (46.5, 1), (47.8, 1.25), (48, 1)), room="arena", force=0.75)
    a = s.prog(0, "Am | Am | Dm | E | Am | F | Dm | E | Am | C/G | F | C/E | Dm | Am/C | Bm7b5 | E7,G")
    b = s.prog(16, "C | Dm/F | G | Em | Am | F | Gsus4 | G | C | Dm/F | G | C/E | F | Fm | C/G | G")
    c = s.prog(32, "Am | Dm/F | G | - | Am | F | Dm | E")
    d = s.prog(40, "Am | Am/C | Dm | E | F | Dm | E7sus4 | E7")
    s.fig(a, spinet, 45, "R:.5 5:.5 8:.5 3^:.5 8:.5 5:.5", .24, -.25, .25)
    s.fig(a, bass, 28, "R:2 5:1", .3, 0, .15)
    s.pad(a[8:], strings, 55, .08, .4, .3, 3)
    s.pad(b, strings, 57, .1, .45, .35, 3)
    s.pad(b, ohh, 52, .08, .4, .45, 3)
    s.fig(b, harp, 40, WALTZ, .22, -.3, .35)
    s.fig(b + d, bass, 28, "R:3", .32, 0, .15)
    s.pad(d, strings, 55, .11, .45, .35, 3, dyn=(.7, 1.2))
    s.fig(d, spicc, 45, "R:.5 5:.5 8:.5 5:.5 3:.5 5:.5", .22, -.25, .2)
    s.fig(c, piano, 36, "R:3", .22, 0, .4)
    s.line(0, "E4:1 | C5:2 B4:1 | A4:2 C5:1 | F4:2 A4:1 | G#4:2 E4:1 | C5:2 B4:1 | A4:1 C5:1 F5:1 | E5:1 D5:1 A4:1 | B4:2 B4:1 | C5:2 D5:1 | E5:2 G5:1 | F5:2 C5:1 | E5:2 C5:1 | D5:2 F5:1 | E5:2 C5:1 | D5:1 B4:1 A4:1 | G#4:2 r:1", violin, .4, .2, .35)
    s.line(8, "A3:2 B3:1 | C4:3 | A3:2 F3:1 | G3:3 | F3:2 A3:1 | A3:3 | B3:2 F3:1 | E3:2 r:1", cello, .3, -.3, .3)
    s.line(16, "G4:1 | E5:2 D5:1 | A4:2 B4:1 | D5:2 E5:1 | G5:2 B4:1 | C5:2 E5:1 | A5:2 F5:1 | D5:2 G5:1 | D5:2 G4:1 | E5:2 D5:1 | A4:2 B4:1 | D5:2 E5:1 | G5:3 | A5:2 C6:1 | Ab5:2 F5:1 | G5:2 E5:1 | D5:2 r:1", violin, .4, .2, .35, dyn=(.8, 1.1))
    s.line(16, "r:3 | C4:2 D4:1 | G4:3 | r:3 | E4:2 C4:1 | F4:3 | r:3 | B3:2 D4:1 | G4:3 | F4:2 A4:1 | G4:3 | r:3 | C5:2 A4:1 | C5:2 Ab4:1 | G4:3 | B4:2 r:1", brass, .3, -.1, .35)
    s.line(32, "G3:1 | E4:2 D4:1 | A3:2 B3:1 | D4:3 | r:3 | r:3 | r:3 | r:3 | r:3", hummer, .38, .15, .5)
    s.line(36, "G4:1 | E5:2 D5:1 | A4:3 | r:3 | r:3", celesta, .26, .3, .6)
    s.line(40, "C5:2 B4:1 | E5:2 C5:1 | F5:2 D5:1 | E5:2 B4:1 | A4:1 C5:1 F5:1 | D5:2 A4:1 | A4:2 D5:1 | G#4:2 r:1", violin, .4, .2, .35, dyn=(.8, 1.2))
    s.line(40, "A3:3 | C4:3 | D4:2 A3:1 | B3:3 | C4:3 | F4:3 | E4:3 | D4:2 r:1", brass, .32, -.1, .35, dyn=(.8, 1.2))
    s.hits(range(0, 16), "taiko", "X...x.", .22, 0, .25)
    s.hits(range(8, 16), "snare", "..o.oo", .1, .1, .25)
    s.hits(range(16, 32), "taiko", "X...x.", .28, 0, .25)
    s.hits(range(16, 32), "snare", "..x.x.", .1, .1, .25)
    s.hits(range(40, 47), "taiko", "X.x.x.X.xxxx", .28, 0, .25, 2)
    s.hits([16, 24, 40], "cymbal", "x.....", .12, -.2, .3)
    s.hits([15, 39], "swell", "x.....", .1, 0, .2)
    s.hits(range(32, 40), "heart", "x..", .2, 0, .2)
    return s


@piece("the secret superboss: seven beats to the bar, pencils, the theme backwards, and a page with nothing on it but a music box", -20)
def boss_blank():
    s = Song(196, 48, 7, key=-3, room="arena", force=.8)
    A, B = "Am | Am | Bb | Am | Am | Am | Dm | E", "F | G | Am | Bb | F | Dm | E | E"
    p = {0: s.prog(0, "Am | - | Bb | -"), 4: s.prog(4, A), 12: s.prog(12, A), 20: s.prog(20, B), 28: s.prog(28, "Am | - | G | -"), 32: s.prog(32, A), 40: s.prog(40, B)}
    riff = "R!:1 R:.5 R:.5 8:1 R!:1 5:.5 5:.5 3:1 5:1"
    for b in (4, 12, 20, 32, 40):
        s.fig(p[b], spicc, 45, riff, .26, -.3, .15)
        s.fig(p[b], lowbrass, 33, "R!:2 R:2 R:1.5 R:1.5", .24, .1, .15, .7)
        s.fig(p[b], bass, 28, "R:2 R:2 R:3", .26, 0, .1, .9)
        if b > 4:
            s.fig(p[b], spicc, 57, "8:.5 5:.5 8:.5 5:.5", .13, .35, .2)
    s.pad(p[0], trem, 57, .09, .7, .4, 3, dyn=(.4, 1.2))
    s.pad(p[20] + p[40], aah, 57, .1, .7, .4, 3, dyn=(.8, 1.1))
    s.pad(p[32] + p[40], organ, 52, .06, .6, .35, 3)
    back = "D4:2 B3:2 A3:3 | D4:4 E4:3 | F4:2 D4:2 Bb3:3 | A3:7 | D4:2 B3:2 A3:3 | E4:4 G4:3 | F4:2 A4:2 F4:3 | E4:4 r:3"
    s.line(12, back, brass, .38, .1, .3)
    s.line(12, back, lowbrass, .26, -.1, .3, up=-12)
    s.line(20, "C5:2 A4:2 F5:3 | D5:2 B4:2 G5:3 | E5:4 C5:3 | D5:4 F5:3 | A5:2 F5:2 C6:3 | A5:4 F5:3 | G#5:4 B5:3 | E5:4 r:3", violins, .36, .1, .35)
    s.line(28, "G4:2 E5:3 D5:2 | A4:2 B4:2 D5:3 | r:7 | r:7", musicbox, .3, 0, .6, up=12, force=.4)
    s.line(32, back, brass, .38, .15, .3)
    s.line(32, back, violins, .26, -.15, .35, up=12)
    s.line(40, "E4:2 C5:3 B4:2 | G4:2 B4:2 D5:3 | C5:4 E5:3 | D5:4 Bb4:3 | C5:2 A4:2 F5:3 | F5:4 D5:3 | E5:2 B4:2 G#4:3 | B4:4 r:3", horns, .4, .1, .35)
    s.line(40, "A5:4 C6:3 | B5:4 G5:3 | E5:4 A5:3 | F5:4 D5:3 | A5:4 C6:3 | A5:4 F5:3 | G#5:4 E5:3 | E5:4 r:3", violins, .3, -.2, .4)
    for a, z in ((4, 12), (12, 20), (20, 28), (32, 48)):
        s.hits(range(a, z), "taiko", "X...x...X.x.x." if a > 4 else "X...x...X.....", .27, 0, .2)
        s.hits(range(a, z), "kick", "X...X...X.....", .16, 0, .05)
        s.hits(range(a, z), "pencil", "x.xxx.xxx.xxxx", .06, .5, .15)
        if a > 4:
            s.hits(range(a, z), "field", "....x.......X.", .16, .1, .2)
            s.hits(range(a, z), "anvil", "........x.....", .07, -.4, .3)
    s.hits(range(0, 4), "pencil", "x...x...x.x...", .1, .4, .3)
    s.hits([0, 2, 28], "boom", "X.............", .32, 0, .4)
    s.hits([4, 12, 20, 32, 40], "cymbal", "X.............", .1, -.2, .25)
    s.hits([3, 11, 19, 31], "swell", "X.............", .08, 0, .2)
    return s


@piece("the endless mode: the museum after closing. A boiler, a clock and a toy piano that do not stop, and the theme with its sleeves rolled up", -20)
def night_shift():
    s = Song(134, 72, 4, key=2, room="stage", force=.7)
    G, A, B = "Am | Am | F | G", "Am | G | C | G | F | Dm | Esus4 | E", "Am | G | C | F | Dm | F | E | E"
    p = {0: s.prog(0, G + " | " + G), 8: s.prog(8, G + " | " + G), 16: s.prog(16, A), 24: s.prog(24, B), 32: s.prog(32, "C | Dm/F | G | Em7 | Am | F | G | E"), 40: s.prog(40, G + " | Am | F | Dm | E"), 48: s.prog(48, A), 56: s.prog(56, B), 64: s.prog(64, G + " | " + G)}
    m1 = "C4:1 | A4:3 G4:1 | D4:2 E4:2 | G4:4 | r:3 C4:1 | A4:3 G4:1 | D4:2 F4:2 | E4:4 | r:4"
    m2 = "C4:1 | A4:3 G4:1 | D4:2 E4:2 | G4:2 A4:2 | C5,:4 | D5:3 C5:1 | A4:2 F4:2 | G#4:2 B4:2 | E5:4"
    for b, g in p.items():
        if b == 32:
            continue
        s.fig(g, engine, 33, "R!:.5 R:.5 8:.5 R:.5 R!:.5 R:.5 5:.5 8:.5", .24, 0, .08, .8, dyn=(.7, 1) if b in (0, 40) else (1, 1))
        if b not in (0, 40):
            s.fig(g, spicc, 57, "8:.5 5:.5 3:.5 5:.5", .13, -.35, .2)
            s.fig(g, bass, 28, "R:1.5 R:1.5 R:1", .2, 0, .1, .85)
    riff = "A4:.5 A4:.5 C5:.5 A4:.5 E5:.5 D5:.5 C5:.5 D5:.5 | A4:.5 A4:.5 C5:.5 A4:.5 G4:1 E4:1 | F4:.5 A4:.5 C5:.5 A4:.5 F5:.5 E5:.5 C5:.5 A4:.5 | G4:.5 B4:.5 D5:.5 B4:.5 G5:1 D5:1"
    for b in (8, 12, 64, 68):
        s.line(b, riff, toypiano, .3, .2, .25)
        s.line(b, riff, pizz, .16, -.2, .2)
    s.line(16, m1, violins, .36, -.1, .3, up=12)
    s.line(16, "r:4 | r:2 G5:.5 E5:.5 D5:1 | r:4 | r:2 G5:.5 B5:.5 D6:1 | r:4 | r:2 A5:.5 F5:.5 D5:1 | r:4 | r:2 G#5:.5 B5:.5 E5:1", toypiano, .2, .35, .25)
    s.line(24, m2, brass, .36, .1, .3)
    s.line(24, m2, horns, .22, .3, .35)
    s.pad(p[24] + p[56], strings, 57, .065, .6, .35, 3)
    # Four in the morning. Somebody hums, the clock goes on.
    s.fig(p[32], piano, 40, "R:1 5:1 8:1 3^:1", .22, -.15, .35, 1.6, force=.45)
    s.pad(p[32], muted, 55, .07, .6, .5, 3)
    s.line(32, "G4:1 | E5:3 D5:1 | A4:2 B4:2 | D5:4 | r:3 G4:1 | E5:3 D5:1 | A4:2 C5:2 | B4:4 | r:4", piano, .36, .1, .4, legato=1.4, force=.5)
    s.pad(p[40], trem, 57, .075, .7, .35, 3, dyn=(.4, 1.3))
    s.line(48, m1, brass, .36, .1, .3)
    s.line(48, m1, violins, .28, -.15, .35, up=12)
    s.line(48, "E4:4 | B3:4 | C4:4 | D4:4 | C4:4 | F4:4 | B3:4 | G#3:4", horns, .2, .3, .35)
    s.line(56, m2, violins, .36, -.1, .35, up=12)
    s.line(56, m2, brass, .32, .15, .3)
    s.pad(p[56], aah, 57, .06, .7, .4, 3)
    full = [*range(8, 32), *range(48, 72)]
    s.hits([*range(4, 32), *range(44, 72)], "kick", "X...X...X...X...", .24, 0, .05)
    s.hits(full, "clap", "....x.......x...", .13, 0, .2)
    s.hits(full, "snare", "....x.......x..o", .13, .05, .15)
    s.hits([*range(16, 32), *range(48, 72)], "hat", "x.o.x.o.x.o.x.oo", .045, .35, .08)
    s.hits([*range(24, 32), *range(48, 64)], "taiko", "X.....x...x.....", .2, 0, .2)
    s.hits(range(0, 72), "tock", "x.......o.......", .1, -.45, .2)
    s.hits(range(0, 72), "tick", "....o.......o...", .08, -.45, .2)
    s.hits(range(32, 40), "heart", "x.......", .2, 0, .1)
    s.hits(range(44, 48), "tom", "X.x.X.x.X.xxXxxx", .18, 0, .2, dyn=(.6, 1.1))
    s.hits([8, 16, 24, 48, 56, 64], "cymbal", "X...............", .09, -.2, .25)
    s.hits([15, 23, 47], "swell", "......x.........", .07, 0, .2)
    return s


@piece("bosses of Firstmark: a fight that still wants to be a dance. Fiddle, lute, drums and a road that will not hold still", -20)
def boss_firstmark():
    s = Song(282, 72, 6, key=-3, room="stage", force=.75)
    A, B = "Am | G | Am | Em | F | C | Dm | E", "F | G | Am | Am | F | G | E | E"
    p = {0: s.prog(0, "Am | Am | F | E | Am | Am | F | E"), 8: s.prog(8, A), 16: s.prog(16, A), 24: s.prog(24, B), 32: s.prog(32, HM["A"]), 40: s.prog(40, "Am | F | Dm | E | Am | F | Dm | E"), 48: s.prog(48, A), 56: s.prog(56, HM["B"]), 64: s.prog(64, B)}
    for b, g in p.items():
        s.fig(g, bass, 28, "R!:2 R:1 R:2 5:1" if b != 40 else "R:6", .28, 0, .1, .85)
        if b != 40:
            s.fig(g, spicc, 45, "R!:1 5:1 8:1 R:1 8:1 5:1", .22, -.3, .15)
            s.fig(g, lute, 55, "8:1 5:1 8:1 3^:1 8:1 5:1", .13, .4, .2, .9)
    a = "A4:2 C5:1 E5:2 C5:1 | D5:2 B4:1 G4,:3 | A4:2 C5:1 E5:2 A5:1 | G5:2 F#5:1 E5,:3 | F5:2 E5:1 C5:2 A4:1 | G4:2 C5:1 E5:2 C5:1 | D5:1 E5:1 F5:1 A5:2 F5:1 | E5:3 r:3"
    b_ = "A5:3 F5:2 C5:1 | B4:3 D5:2 G5:1 | E5:2 D5:1 C5:2 B4:1 | A4,:6 | C5:2 F5:1 A5:2 C6:1 | B5:2 G5:1 D5:2 G5:1 | G#5:3 B5:3 | E5:3 r:3"
    th = "C4:1 | A4:4 G4:2 | D4:3 E4:3 | G4:6 | r:5 C4:1 | A4:4 G4:2 | D4:3 F4:3 | E4:6 | r:6"
    s.line(8, a, fiddle, .38, .1, .2)
    s.line(16, a, fiddle, .36, .1, .2)
    s.line(16, a, violins, .22, -.2, .3, up=0)
    s.line(24, b_, violins, .36, -.1, .3)
    s.line(24, "F4:6 | G4:6 | C5:3 A4:3 | E4:6 | F4:6 | D4:6 | E4:3 G#4:3 | B4:3 r:3", horns, .24, .2, .3)
    s.line(32, th, brass, .4, .1, .3)
    s.line(32, "r:6 | r:3 D5:1 G5:1 B5:1 | r:6 | r:3 B5:1 G5:1 D5:1 | r:6 | r:3 A5:1 F5:1 D5:1 | r:6 | r:3 G#5:1 B5:1 E6:1", fiddle, .24, -.2, .25)
    s.pad(p[40], trem, 57, .09, .7, .3, 3, dyn=(.6, 1.3))
    s.line(40, "r:3 C5:3 | A4:6 | r:3 F4:3 | G#4:6 | r:3 E5:3 | C5:6 | r:3 A4:3 | B4:6", flute, .3, .1, .45, up=12)
    s.line(48, a, fiddle, .38, .1, .2)
    s.line(48, "E4:6 | D4:6 | C4:6 | B3:6 | A3:3 C4:3 | E4:3 G4:3 | F4:6 | G#4:3 r:3", horns, .26, .25, .3)
    s.line(56, "C5:1 | A5:4 G5:2 | D5:3 E5:3 | G5:3 A5:3 | C6,:6 | D6:4 C6:2 | A5:3 F5:3 | G#5:3 B5:3 | E5:6", violins, .36, -.1, .3)
    s.line(56, "C4:1 | A4:4 G4:2 | D4:3 E4:3 | G4:3 A4:3 | C5,:6 | D5:4 C5:2 | A4:3 F4:3 | G#4:3 B4:3 | E5:6", brass, .32, .15, .3)
    s.line(64, b_, violins, .34, -.1, .3)
    s.line(64, b_, fiddle, .24, .2, .2)
    s.hits([*range(4, 40), *range(48, 72)], "dum", "X.xX.x", .26, 0, .15)
    s.hits([*range(8, 40), *range(48, 72)], "tek", ".xo.xo", .12, .3, .15)
    s.hits([*range(16, 40), *range(48, 72)], "taiko", "X..x..", .22, 0, .2)
    s.hits([*range(24, 40), *range(56, 72)], "jingle", "x.xx.x", .035, -.4, .15)
    s.hits(range(44, 48), "taiko", "X.xXxx", .24, 0, .2, dyn=(.6, 1.1))
    mark(s, 8, 16, 32, 48, 56, 64)
    return s


@piece("bosses of the Museum: five beats to the bar and three clocks. Toy piano, low strings, the alarm that was always going to ring", -20)
def boss_museum():
    s = Song(158, 50, 5, key=0, room="stage", force=.72)
    A, B = "Am | Am | F | E | Am | Am | Dm | E", "Dm | Am | Bb | F | Dm | Am | E | E"
    p = {0: s.prog(0, "Am | -"), 2: s.prog(2, A), 10: s.prog(10, A), 18: s.prog(18, B), 26: s.prog(26, "Am | Dm,E | E | -"), 30: s.prog(30, A), 38: s.prog(38, B), 46: s.prog(46, "Am | Am | F | E")}
    for b, g in p.items():
        if b in (0, 26):
            continue
        s.fig(g, spicc, 45, "R!:.5 8:.5 5:.5 8:.5 3^:.5 8:.5 R!:.5 8:.5 5:.5 8:.5", .23, -.3, .15)
        s.fig(g, bass, 28, "R!:3 R:2", .28, 0, .1, .8)
        if b >= 10:
            s.fig(g, lowbrass, 33, "R!:3 R:2", .2, .1, .2, .5)
    a = "E5:1 C5:.5 B4:.5 A4:1 E4:2 | A4:1 B4:.5 C5:.5 E5:1 A5:2 | F5:1 E5:.5 C5:.5 A4:1 C5:2 | B4:3 G#4:2 | E5:1 C5:.5 B4:.5 A4:1 E4:2 | A4:1 C5:.5 E5:.5 A5:1 C6:2 | A5:1 F5:.5 D5:.5 F5:1 A5:2 | G#5:3 E5:2"
    s.line(2, a, toypiano, .36, .2, .2)
    s.line(10, a, violins, .34, -.1, .3)
    s.line(10, a, toypiano, .24, .3, .2)
    s.line(18, "A4:3 F5:2 | E5:3 C5:2 | D5:3 F5:2 | C5:5 | A5:3 F5:2 | E5:3 A5:2 | G#5:3 B5:2 | E5:5", horns, .36, .1, .3)
    s.line(18, "D5:.5 F5:.5 A5:1 r:3 | C5:.5 E5:.5 A5:1 r:3 | D5:.5 F5:.5 Bb5:1 r:3 | C5:.5 F5:.5 A5:1 r:3 | D5:.5 F5:.5 A5:1 r:3 | C5:.5 E5:.5 A5:1 r:3 | B4:.5 E5:.5 G#5:1 r:3 | r:5", toypiano, .22, .4, .25, up=12)
    s.line(26, "E4:1 | C5:3 B4:2 | F4:3 G#4:2 | B4:5 | r:5", clockbell, .34, 0, .35)
    s.pad(p[26], trem, 57, .08, .7, .3, 3, dyn=(.5, 1.3))
    s.line(30, a, violins, .34, -.1, .3)
    s.line(30, "A3:3 C4:2 | E4:5 | F4:3 C4:2 | B3:5 | C4:3 A3:2 | E4:3 A4:2 | F4:5 | E4:3 r:2", brass, .32, .2, .3)
    s.line(38, "A5:3 F5:2 | E5:3 C5:2 | D5:3 F5:2 | C5:3 F5:2 | A5:3 D6:2 | C6:3 A5:2 | B5:3 G#5:2 | E5:5", violins, .36, -.1, .3)
    s.line(38, "D4:3 F4:2 | E4:3 A4:2 | F4:3 D4:2 | F4:3 A4:2 | F4:3 A4:2 | E4:3 C4:2 | E4:3 B3:2 | G#4:5", brass, .3, .2, .3)
    s.line(46, "E5:1 C5:.5 B4:.5 A4:1 E4:2 | r:5 | F5:1 E5:.5 C5:.5 A4:1 r:2 | r:5", toypiano, .3, .2, .3)
    s.hits(range(50), "tock", "x.o.o.x.o.", .14, -.5, .15)
    s.hits(range(50), "tick", ".x.x.x.x.x", .07, .5, .15)
    s.hits([*range(2, 26), *range(30, 50)], "taiko", "X.....X...", .26, 0, .2)
    s.hits([*range(10, 26), *range(30, 46)], "rim", "..x.x...xx", .1, .3, .15)
    s.hits([*range(18, 26), *range(30, 46)], "snare", "....x...X.", .13, .1, .2)
    s.hits([28, 29], "taiko", "X.x.x.X.xx", .24, 0, .2)
    mark(s, 2, 10, 18, 30, 38)
    return s


@piece("bosses of the Workshop: a machine in sevens that counts to five and starts again. Marimba, dulcimer, anvils, low brass", -20)
def boss_workshop():
    s = Song(322, 72, 7, key=-1, room="shop", force=.75)
    A, B = "Am | Am | C | G | Am | Am | F | E", "F | C | G | Am | F | C | E | E"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | - | - | -"), (4, A), (12, A), (20, B), (28, HM["A"]), (36, "Am | - | F | -"), (40, A), (48, A), (56, B), (64, HM["B"]))}
    for b, g in p.items():
        s.fig(g, marimba, 48, "R!:1 8:1 R:1 8:1 5!:1 8:1 5:1", .24, -.3, .15)
        if b not in (0, 36):
            s.fig(g, bass, 28, "R!:2 R:2 R:3", .28, 0, .1, .8)
            s.fig(g, lowbrass, 33, "R!:4 R:3", .2, .1, .15, .4)
        if b >= 12 and b != 36:
            s.fig(g, dulcimer, 57, "8:1 5:1 3:1 5:1 8:1 3^:1 8:1", .14, .35, .2)
    a = "A4:2 C5:2 E5:3 | D5:2 C5:2 A4:3 | G4:2 C5:2 E5:3 | D5,:7 | A4:2 C5:2 E5:3 | A5:2 E5:2 C5:3 | A4:2 F5:2 C5:3 | B4:4 r:3"
    c = "A5:2 F5:2 C5:3 | E5:4 G5:3 | D5:2 B4:2 G5:3 | E5,:7 | F5:2 A5:2 C6:3 | G5:4 E5:3 | G#5:2 B5:2 E5:3 | E5:4 r:3"
    s.line(4, a, dulcimer, .38, .15, .2)
    s.line(12, a, violins, .34, -.1, .3)
    s.line(20, c, violins, .34, -.1, .3)
    s.line(20, "C4:7 | G4:4 E4:3 | D4:7 | C4:4 E4:3 | F4:7 | E4:4 C4:3 | B3:4 G#3:3 | B3:4 r:3", horns, .26, .2, .3)
    s.line(28, "C4:1 | A4:4 G4:3 | D4:4 E4:3 | G4:7 | r:6 C4:1 | A4:4 G4:3 | D4:4 F4:3 | E4:7 | r:7", brass, .38, .1, .25)
    s.line(36, "E5:2 E5:2 E5:3 | E5:4 r:3 | F5:2 F5:2 F5:3 | F5:4 r:3", kalimba, .3, .3, .3)
    s.line(40, a, dulcimer, .36, .15, .2)
    s.line(40, "E4:7 | C4:7 | E4:7 | B3:7 | C4:7 | E4:7 | F4:4 A4:3 | G#4:4 r:3", celli, .26, -.3, .25)
    s.line(48, a, violins, .32, -.1, .3, up=0)
    s.line(48, a, brass, .26, .15, .25)
    s.line(56, c, violins, .34, -.1, .3)
    s.line(56, c, dulcimer, .22, .3, .2)
    s.line(64, "C4:1 | A4:4 G4:3 | D4:4 E4:3 | G4:4 A4:3 | C5,:7 | D5:4 C5:3 | A4:4 F4:3 | G#4:4 B4:3 | E5:7", brass, .36, .1, .25)
    s.line(64, "C5:1 | A5:4 G5:3 | D5:4 E5:3 | G5:4 A5:3 | C6,:7 | D6:4 C6:3 | A5:4 F5:3 | G#5:4 B5:3 | E5:7", violins, .26, -.2, .3)
    s.hits(range(72), "tap", "x.x.x.x", .13, .4, .15)
    s.hits([*range(4, 36), *range(40, 72)], "taiko", "X...X..", .25, 0, .15)
    s.hits([*range(4, 36), *range(40, 72)], "anvil", "..x...x", .07, -.4, .25)
    s.hits([*range(12, 36), *range(48, 72)], "snare", "....x.o", .12, .1, .15)
    s.hits(range(3, 72, 4), "saw", "x......", .06, .5, .2)
    s.hits([38, 39], "taiko", "X.X.XXX", .22, 0, .2)
    mark(s, 4, 12, 28, 40, 56, 64)
    return s


@piece("bosses of the Buried Sun: slow, hot and very heavy. Low brass over a heart, anvils, a furnace that breathes in fours", -20)
def boss_buried_sun():
    s = Song(88, 38, 4, key=-2, room="arena", force=.82)
    A, B = "Am | Am | F | E | Am | Am | Dm | E", "F | G | Am | Am | F | Dm | E | E"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | -"), (2, A), (10, B), (18, HD), (26, "Am | F"), (28, A), (36, "Am | E"))}
    for b in (2, 10, 28):
        s.fig(p[b], celli, 40, "R!:.5 R:.25 R:.25 5:.5 R:.5 8!:.5 R:.5 5:.5 3:.5", .26, -.3, .15, .85)
        s.fig(p[b], bass, 28, "R!:1.5 R:.5 R:2", .3, 0, .1, .85)
        s.pad(p[b], horns, 52, .075, .6, .3, 3)
    s.fig(p[18] + p[26] + p[36], bass, 28, "R:4", .3, 0, .2)
    s.fig(p[18], spicc, 57, "8:.25 5:.25 3:.25 5:.25", .13, .35, .2)
    a = "A2:1.5 A2:.5 C3:1 E3:1 | D3:1.5 C3:.5 A2:2 | F3:1.5 E3:.5 C3:1 A2:1 | B2:2 G#2:2 | A2:1.5 A2:.5 C3:1 E3:1 | A3:2 E3:2 | F3:1.5 E3:.5 D3:1 F3:1 | E3:3 r:1"
    s.line(2, a, lowbrass, .42, .05, .25)
    s.line(10, "C5:2 A4:1 F5:1 | D5:2 B4:1 G5:1 | E5:3 C5:1 | A4,:4 | A5:2 F5:1 C5:1 | F5:2 A5:1 D5:1 | E5:2 G#5:2 | B5:4", violins, .36, -.1, .3)
    s.line(10, "F3:2 A3:2 | G3:2 B3:2 | C4:3 A3:1 | E4:4 | F4:2 C4:2 | D4:2 A3:2 | B3:2 E4:2 | G#3:4", lowbrass, .28, .15, .3)
    s.line(18, D4, brass, .4, .1, .35)
    s.line(18, D4, horns, .28, -.1, .35, up=-12)
    s.pad(p[18], ohh, 52, .09, .7, .4, 3)
    s.line(26, "E4:4 | C4:3 r:1", hummer, .26, 0, .4)
    s.line(28, a, lowbrass, .4, .05, .25)
    s.line(28, "E5:2 C5:2 | A4:3 C5:1 | F5:2 A5:2 | G#5:3 E5:1 | A5:2 C6:1 A5:1 | E5:4 | F5:2 D5:1 A5:1 | G#5:3 r:1", violins, .34, -.1, .35)
    s.line(28, "r:4 | r:4 | r:4 | r:4 | C5:4 | C5:4 | D5:4 | B4:3 r:1", aah, .2, .2, .4)
    for b in range(38):
        s.add(b * 4, drum("heart", .75, b % 4), .24 if b < 2 or b in (26, 27, 36, 37) else .12, 0, .1, who="heart")
        s.add(b * 4 + 2, drum("heart", .75, b % 4), .2 if b < 2 or b in (26, 27, 36, 37) else .1, 0, .1, who="heart")
    loud = [*range(2, 26), *range(28, 36)]
    s.hits(loud, "taiko", "X..xx...X.x.x.xx", .27, 0, .2)
    s.hits(loud, "anvil", "....X.......X...", .12, .35, .3)
    s.hits(loud, "piston", "x...x...x...x...", .12, -.2, .1)
    s.hits(loud, "steam", "..............x.", .05, -.5, .2)
    s.hits([*range(10, 26), *range(28, 36)], "field", "....x.......x.ox", .12, .1, .2)
    s.hits([27], "taiko", "X.x.x.x.X.x.xxxx", .26, 0, .2)
    s.hits([0, 36], "gong", "x...............", .2, 0, .3)
    mark(s, 2, 10, 18, 28)
    return s


@piece("bosses of the Last Migration: a gallop. Steppe lute, fiddle, whistling, big frame drums, never looking back", -20)
def boss_last_migration():
    s = Song(152, 62, 4, key=-3, room="stage", force=.75)
    A, B = "Am | G | F | Em | Am | G | F | Am", "F | C | G | Am | F | C | Em | Am"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | - | - | -"), (4, A), (12, A), (20, B), (28, HM["A"]), (36, "Am | - | G | - | F | -"), (42, A), (50, HM["B"]), (58, "Am | G | F | Am"))}
    for b, g in p.items():
        if b == 36:
            s.pad(g, trem, 57, .08, .7, .3, 3, dyn=(.5, 1.3))
            continue
        s.fig(g, celli, 40, "R!:.5 R:.25 R:.25 8:.5 R:.25 R:.25", .25, -.3, .12, .8)
        s.fig(g, bass, 28, "R!:2 R:1 5:1", .28, 0, .1, .85)
        if b >= 12:
            s.fig(g, lute, 57, "8!:.5 8:.25 8:.25 3^:.5 8:.5", .15, .35, .15, .8)
    a = "A4:1 E5:1.5 D5:.5 C5:1 | D5:1.5 B4:.5 G4:2 | A4:1 C5:1 F5:1 E5:.5 C5:.5 | B4:3 E4:1 | A4:1 E5:1.5 D5:.5 C5:1 | D5:1 G5:1 B5:1 G5:1 | A5:1.5 G5:.5 F5:1 C5:1 | E5:3 r:1"
    s.line(4, a, lute, .38, .1, .2, legato=.9)
    s.line(12, a, fiddle, .36, .1, .25)
    s.line(12, a, whistler, .16, -.3, .4, up=12)
    s.line(20, "A5:2 F5:1 A5:1 | G5:3 E5:1 | D5:2 G5:1 B5:1 | A5:3 E5:1 | F5:2 A5:1 C6:1 | G5:2 E5:1 G5:1 | B5:2 G5:1 E5:1 | A5:3 r:1", violins, .36, -.1, .3)
    s.line(20, "C4:4 | E4:4 | D4:2 B3:2 | C4:3 E4:1 | F4:4 | E4:2 C4:2 | B3:2 G4:2 | E4:3 r:1", horns, .28, .2, .3)
    s.line(28, M4["A"], brass, .38, .1, .3)
    s.line(28, M4["A"], whistler, .18, -.25, .45, up=24)
    s.line(36, "r:3 C5:1 | A5:3 G5:1 | D5:2 E5:2 | G5:4 | A5:2 E5:2 | C5:4", whistler, .32, .1, .5, up=12)
    s.line(42, a, fiddle, .34, .1, .25)
    s.line(42, a, violins, .26, -.2, .3)
    s.line(42, "E4:4 | D4:4 | C4:4 | B3:4 | C4:2 E4:2 | D4:2 B3:2 | F4:4 | E4:3 r:1", horns, .26, .25, .3)
    s.line(50, M4["B"], violins, .36, -.1, .3, up=12)
    s.line(50, M4["B"], brass, .32, .15, .3)
    s.line(58, "A4:1 E5:1.5 D5:.5 C5:1 | D5:1.5 B4:.5 G4:2 | A4:1 C5:1 F5:1 E5:.5 C5:.5 | A4:3 r:1", lute, .34, .1, .2)
    s.hits([*range(0, 36), *range(42, 62)], "frame", "X.xxX.xxX.xxX.xx", .24, 0, .12)
    s.hits([*range(4, 36), *range(42, 62)], "tek", "..x...x...x..xxo", .12, .3, .15)
    s.hits([*range(12, 36), *range(42, 58)], "taiko", "X.......X...x...", .27, 0, .2)
    s.hits([*range(4, 36), *range(42, 62)], "jingle", "x...x...x...x...", .035, -.45, .15)
    s.hits(range(36, 42), "frame", "X..xX...X..xX...", .2, 0, .2, dyn=(.6, 1.1))
    s.hits([41], "taiko", "X.x.x.x.X.xxXxxx", .25, 0, .2)
    mark(s, 4, 12, 28, 42, 50)
    return s


@piece("bosses of the Sleeping Kingdom: the lullaby at three times its speed. A music box that nobody can stop, tremolo, a waltz with teeth", -20)
def boss_sleeping_kingdom():
    s = Song(176, 92, 3, key=2, room="stage", force=.7)
    A, B = "Am | Am | Dm | E | Am | F | Dm | E", "F | C | G | Am | Dm | Am | E | E"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | - | - | -"), (4, A), (12, A), (20, B), (28, HD), (36, A), (44, "Am | - | F | - | Dm | - | E | -"), (52, A), (60, B), (68, HD), (76, HM["B"]), (84, B))}
    for b, g in p.items():
        if b in (0, 44):
            s.fig(g, musicbox, 69, "R:.5 5:.5 8:.5 3^:.5 8:.5 5:.5", .18, .25, .35, force=.8)
            continue
        s.fig(g, bass, 28, "R!:3", .28, 0, .1, .7)
        s.pad(g, spicc, 57, .13, .4, .15, 3, "r:1 x:1 x:1", .5)
        if b not in (20, 60, 84):
            s.fig(g, musicbox, 69, "R:.5 5:.5 8:.5 3^:.5 8:.5 5:.5", .11, .4, .3, force=.8)
        else:
            s.fig(g, celli, 45, "R:.5 5:.5 8:.5 5:.5 3:.5 5:.5", .2, -.35, .15, .8)
    a = "E5:2 C5:1 | A4:2 B4:1 | F4:1 A4:1 D5:1 | B4:2 G#4:1 | C5:2 E5:1 | A5:2 F5:1 | D5:1 F5:1 A5:1 | G#5:2 E5:1"
    c = "A5:2 C6:1 | G5:2 E5:1 | D5:2 B5:1 | A5:3 | F5:2 A5:1 | E5:2 C5:1 | B4:1 E5:1 G#5:1 | B5:3"
    s.line(4, a, violin, .34, -.1, .3)
    s.line(12, a, violins, .34, -.1, .3)
    s.line(12, "A3:3 | C4:3 | D4:3 | E4:2 B3:1 | A3:3 | C4:2 A3:1 | F4:3 | E4:2 r:1", horns, .26, .2, .3)
    s.line(20, c, violins, .36, -.1, .3)
    s.line(28, D3, brass, .38, .1, .3)
    s.line(28, D3, musicbox, .22, .3, .35, up=12, force=.8)
    s.line(36, a, violins, .32, -.1, .3, up=0)
    s.line(36, "r:1 E6:1 C6:1 | r:3 | r:1 A6:1 F6:1 | r:3 | r:1 E6:1 C6:1 | r:3 | r:1 A6:1 D6:1 | r:3", celesta, .2, .4, .35)
    s.line(44, "E5:3 | r:3 | C5:3 | r:3 | A4:3 | r:3 | G#4:3 | r:3", children, .22, 0, .5)
    s.pad(p[44], trem, 57, .08, .7, .35, 3, dyn=(.5, 1.4))
    s.line(52, a, violins, .32, -.1, .3)
    s.line(52, "E4:3 | E4:2 C4:1 | A4:3 | G#4:3 | A4:3 | C5:2 A4:1 | F4:2 A4:1 | B4:2 r:1", brass, .28, .2, .3)
    s.line(60, c, violins, .34, -.1, .3)
    s.line(60, "C4:3 | E4:3 | B3:2 D4:1 | C4:3 | A3:2 D4:1 | C4:3 | E4:3 | G#4:3", horns, .3, .2, .3)
    s.line(68, D3, lowbrass, .42, .05, .3, up=-12)
    s.line(68, "A4:3 | F4:2 A4:1 | G#4:3 | B4:3 | C5:3 | D5:2 A4:1 | B4:3 | E5:3", aah, .22, -.2, .4)
    s.line(76, "C4:1 | A4:2 G4:1 | D4:2 E4:1 | G4:2 A4:1 | C5,:3 | D5:2 C5:1 | A4:2 F4:1 | G#4:2 B4:1 | E5:3", violins, .34, -.1, .3, up=12)
    s.line(76, "C4:1 | A4:2 G4:1 | D4:2 E4:1 | G4:2 A4:1 | C5,:3 | D5:2 C5:1 | A4:2 F4:1 | G#4:2 B4:1 | E5:3", brass, .32, .15, .3)
    s.line(84, c, violins, .32, -.1, .3)
    s.line(84, c, glock, .1, .4, .35)
    loud = [*range(4, 44), *range(52, 92)]
    s.hits(loud, "taiko", "X.....", .26, 0, .2)
    s.hits([*range(12, 44), *range(52, 92)], "field", "..x.xo", .12, .1, .2)
    s.hits([*range(20, 44), *range(60, 92)], "bassdrum", "X.....", .18, 0, .1)
    s.hits(range(44, 52), "taiko", "X...x.", .22, 0, .25, dyn=(.5, 1.1))
    mark(s, 4, 12, 28, 52, 68, 76)
    return s


@piece("bosses of the Bone Orchard: hide drums in six, eight giant voices, contrabass, a bone flute that has had enough", -20)
def boss_bone_orchard():
    s = Song(116, 34, 6, key=-5, room="cave", force=.8)
    p = {b: s.prog(b, x) for b, x in ((0, "Am | -"), (2, "Am | Am | F | G | Am | Am | F | E"), (10, "F | G | Am | Em | F | G | E | E"), (18, HM["A"]), (26, "Am | Am | F | G | Am | F | E | E"))}
    for b in (2, 10, 26):
        s.fig(p[b], celli, 40, "R!:1 R:.5 R:.5 5:1 R!:1 8:1 5:1", .27, -.3, .1, .85)
    s.fig(p[18], celli, 40, "R!:.5 5:.5 8:.5 5:.5 3^:.5 8:.5", .22, -.3, .1, .85)
    for b in (2, 10, 18, 26):
        s.fig(p[b], bass, 28, "R!:3 R:3", .3, 0, .1, .9)
    a = "A4:2 C5:1 E5:3 | D5:1 C5:1 A4:1 E4:3 | F4:2 A4:1 C5:3 | B4:3 D5:3 | A4:2 C5:1 E5:3 | A5:2 G5:1 E5:3 | F5:2 E5:1 C5:3 | B4:3 G#4:3"
    s.line(0, "A2:6 | E2:6", giants, .34, 0, .3)
    s.line(2, a, psaltery, .3, .1, .3)
    s.line(2, a, flute, .32, .2, .3, up=12)
    s.line(2, "A2:6 | C3:6 | F2:6 | G2:6 | A2:6 | C3:6 | F2:6 | E2:6", giants, .28, 0, .3)
    s.line(10, "C5:3 A4:3 | D5:3 B4:3 | E5:4 C5:2 | B4:6 | A5:3 F5:3 | G5:3 D5:3 | E5:3 G#5:3 | B5:6", violins, .34, -.1, .3)
    s.line(10, "F3:3 C4:3 | G3:3 D4:3 | C4:3 A3:3 | B3:6 | C4:3 F4:3 | D4:3 B3:3 | B3:3 E4:3 | G#4:6", horns, .32, .2, .3)
    s.line(18, "C4:1 | A4:4 G4:2 | D4:3 E4:3 | G4:6 | r:5 C4:1 | A4:4 G4:2 | D4:3 F4:3 | E4:6 | r:6", horns, .4, .1, .3)
    s.line(18, "C3:1 | A3:4 G3:2 | D3:3 E3:3 | G3:6 | r:5 C3:1 | A3:4 G3:2 | D3:3 F3:3 | E3:6 | r:6", giants, .36, -.05, .3)
    s.line(18, "C4:1 | A4:4 G4:2 | D4:3 E4:3 | G4:6 | r:5 C4:1 | A4:4 G4:2 | D4:3 F4:3 | E4:6 | r:6", ohh, .18, -.2, .35)
    s.line(26, a, violins, .32, -.1, .3)
    s.line(26, "A3:6 | E3:6 | F3:6 | D3:6 | A3:6 | F3:6 | E3:3 G#3:3 | B3:6", lowbrass, .32, .1, .3)
    s.pad(p[26], aah, 57, .07, .7, .35, 3)
    s.hits(range(0, 34), "taiko", "X..xx.X.x.x.", .28, 0, .15)
    s.hits(range(2, 34), "hide", "X.....x.x.xx", .22, -.2, .12)
    s.hits(range(2, 34), "tap", "x.xx.xx.xx.x", .09, .4, .15)
    s.hits([*range(10, 34)], "tom", "..x...x..xx.", .15, .3, .2)
    mark(s, 2, 10, 18, 26)
    return s


@piece("bosses of the Borrowed Moon: a dance that stalks you, and a typewriter. Accordion, sharp strings, a ship's horn that means it", -20)
def boss_borrowed_moon():
    s = Song(128, 54, 4, key=-4, room="stage", force=.75)
    A, B = "Am | Am | Dm | E | Am | F | Bm7b5 | E", "Dm | G | C | F | Bm7b5 | E | Am | E"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | -"), (2, A), (10, A), (18, B), (26, HD), (34, "Am | F | Dm | E"), (38, A), (46, B))}
    for b, g in p.items():
        if b == 34:
            s.pad(g, glass, 57, .1, .7, .4, 3)
            continue
        s.fig(g, bass, 28, "R!:1.5 R:.5 5:1 R:1", .3, 0, .1, .8)
        s.pad(g, spicc, 57, .12, .4, .15, 3, "x!:.5 r:.5 r:.5 x:.5 x!:.5 r:.5 x:.5 r:.5", .5)
        if b >= 10:
            s.fig(g, celli, 45, "R!:.5 5:.5 8:.5 5:.5 3^:.5 8:.5 5:.5 3:.5", .2, -.35, .12, .75)
    a = "E5:1.5 D#5:.25 E5:.25 A5:1 E5:1 | C5:1.5 B4:.25 C5:.25 E5:1 C5:1 | F5:1.5 E5:.25 F5:.25 A5:1 F5:1 | E5:1 D5:.5 B4:.5 G#4:2 | E5:1.5 D#5:.25 E5:.25 A5:1 C6:1 | A5:1.5 G5:.25 F5:.25 C5:1 F5:1 | D5:1 F5:.5 A5:.5 B5:1 A5:1 | G#5:1 B5:1 E5:2"
    c = "A5:2 F5:1 D5:1 | B4:1 D5:1 G5:2 | G5:2 E5:1 C5:1 | A4:1 C5:1 F5:2 | F5:2 D5:1 B4:1 | G#4:1 B4:1 E5:2 | C5:1 E5:1 A5:1 C6:1 | B5:2 G#5:1 r:1"
    s.line(2, a, accordion, .38, .1, .2)
    s.line(10, a, violins, .32, -.1, .25)
    s.line(10, a, accordion, .22, .3, .2)
    s.line(18, c, violins, .36, -.1, .3)
    s.line(18, "D4:4 | B3:4 | E4:4 | C4:4 | D4:4 | B3:4 | A3:2 C4:2 | E4:2 r:2", horns, .28, .25, .3)
    s.line(26, D4, brass, .38, .1, .3)
    s.line(26, "r:4 | A5:.5 F5:.5 D5:1 r:2 | r:4 | B5:.5 G#5:.5 E5:1 r:2 | r:4 | A5:.5 F5:.5 D5:1 r:2 | r:4 | E6:.5 B5:.5 G#5:1 r:2", glock, .16, .4, .3)
    s.line(34, "E5:4 | C6:3 A5:1 | F5:4 | G#5:4", glass, .3, .1, .45, up=0)
    s.line(38, a, violins, .34, -.1, .25)
    s.line(38, "A3:2 E4:2 | A4:3 E4:1 | D4:2 A4:2 | G#4:4 | C4:2 E4:2 | F4:2 C4:2 | D4:2 F4:2 | E4:4", brass, .28, .2, .3)
    s.line(46, c, violins, .34, -.1, .3)
    s.line(46, c, accordion, .26, .3, .2)
    loud = [*range(2, 34), *range(38, 54)]
    s.hits([*range(0, 34), *range(36, 54)], "key", "x.xxx.x.x.xxx.xx", .1, .45, .1)
    s.hits(range(5, 54, 4), "margin", "............x...", .06, .5, .25)
    s.hits(range(5, 54, 4), "carriage", "..............x.", .07, .45, .1)
    s.hits(loud, "taiko", "X.....x.X...x...", .26, 0, .15)
    s.hits([*range(10, 34), *range(38, 54)], "snare", "....x..ox...x.oo", .13, .1, .15)
    s.hits([*range(18, 34), *range(46, 54)], "clap", "....x.......x...", .09, 0, .2)
    if s.wet.size > 2:
        from sfx import horn as ship_horn
        x = level(ship_horn(0, np.random.default_rng(2)))
        for b in (0, 25.5, 34, 37):
            s.add(b * 4, x, .2, -.4 if b % 2 else .4, .4)
    mark(s, 2, 10, 26, 38, 46)
    return s


@piece("bosses of the Seventh Expedition: six bands charge at once, each in its own key, and one drum line holds them together", -20)
def boss_seventh_expedition():
    s = Song(140, 58, 4, key=0, room="arena", force=.8)
    A, B = "Am | F | C | G | Am | F | Dm | E", "F | G | C | Am | F | G | E | E"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | -"), (2, A), (10, A), (18, "Am | - | Am | - | Am | - | E | -"), (26, B), (34, HM["A"]), (42, HM["B"]), (50, B))}
    for b, g in p.items():
        if b in (0, 18):
            continue
        s.fig(g, spicc, 45, "R!:.5 R:.25 R:.25 8:.5 R:.5", .24, -.3, .15)
        s.fig(g, lowbrass, 33, "R!:1 5:1 R:1 5:1", .22, .05, .15, .6)
        s.fig(g, bass, 28, "R:1 5:1", .24, 0, .1, .7)
    a = "A4:1.5 A4:.5 C5:1 E5:1 | F5:1.5 E5:.5 C5:2 | G5:1.5 E5:.5 C5:1 E5:1 | D5:3 B4:1 | A4:1.5 A4:.5 C5:1 E5:1 | A5:1.5 G5:.5 F5:2 | D5:1 F5:1 A5:1 F5:1 | E5:3 r:1"
    c = "C5:1 F5:1 A5:1.5 G5:.5 | G5:1 D5:1 B4:2 | E5:1 G5:1 C6:1.5 B5:.5 | A5:3 E5:1 | F5:1 A5:1 C6:2 | B5:1 G5:1 D5:2 | E5:1 G#5:1 B5:1 G#5:1 | E5:3 r:1"
    s.line(2, a, brass, .38, .1, .25)
    s.line(10, a, brass, .32, .1, .25)
    s.line(10, a, violins, .26, -.15, .3)
    s.line(10, "r:4 | A5:.5 C6:.5 F6:1 r:2 | r:4 | B5:.5 D6:.5 G6:1 r:2 | r:4 | A5:.5 C6:.5 F6:1 r:2 | r:4 | B5:.5 G#5:.5 E5:1 r:2", flute, .2, .35, .3)
    # They argue: two bars each, a semitone or a third apart, over a pedal.
    s.fig(p[18], bass, 28, "R!:.5 R:.5", .24, 0, .1, .7)
    for i, (fn, up, k) in enumerate(((handbell, 12, 0), (tube, 0, 1), (flute, 12, -2), (bassoon, -12, 3), (fiddle, 0, -4), (brass, 0, 0))):
        s.key = k
        s.line(18 + i, "G4:.5 E5:1 D5:.5 A4:.5 B4:.5 D5:1", fn, .36, -.6 + .24 * i, .25, up=up)
    s.key = 0
    s.line(24, "E4:1 G#4:1 B4:1 E5:1 | G#5:3 r:1", brass, .36, .1, .25)
    s.line(26, c, violins, .36, -.1, .3)
    s.line(26, "A3:2 C4:2 | D4:2 B3:2 | E4:2 G4:2 | C4:3 E4:1 | F4:4 | D4:4 | E4:2 B3:2 | G#3:3 r:1", horns, .3, .2, .3)
    s.line(34, M4["A"], brass, .38, .1, .3)
    s.line(34, M4["A"], handbell, .16, -.35, .35, up=12)
    s.pad(p[34], strings, 57, .07, .6, .3, 3)
    s.line(42, M4["B"], brass, .36, .1, .3)
    s.line(42, M4["B"], violins, .3, -.1, .3, up=12)
    s.line(42, M4["B"], horns, .2, .3, .3)
    s.line(50, c, violins, .34, -.1, .3)
    s.line(50, c, flute, .18, .35, .3, up=12)
    s.line(50, "F4:4 | D4:4 | E4:2 C4:2 | E4:4 | C4:2 A3:2 | B3:4 | B3:2 E4:2 | G#4:3 r:1", brass, .26, .2, .3)
    s.hits(range(0, 58), "field", "X.xxx.xxX.xxX.xx", .15, .1, .15)
    s.hits([*range(2, 58)], "snare", "x.oox.oox.ooxxxx", .1, -.1, .12)
    s.hits([*range(2, 18), *range(26, 58)], "bassdrum", "X.......X.......", .24, 0, .1)
    s.hits([*range(2, 18), *range(26, 58)], "taiko", "X...x...X...x.x.", .22, 0, .2)
    s.hits([25], "taiko", "X.X.X.X.XxXxXxXx", .26, 0, .2)
    mark(s, 2, 10, 26, 34, 42, 50)
    return s


@piece("bosses of the False Heaven: an organ that runs, a choir that has stopped smiling, street bells", -20)
def boss_false_heaven():
    s = Song(104, 44, 4, key=-3, room="church", force=.78)
    A, B = "Am | F | Dm | E | Am | C/G | F | E", "Dm | Am | Bb | F | Dm | Am | E | E"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | F | Dm | E"), (4, A), (12, A), (20, HD), (28, B), (36, A))}
    for b, g in p.items():
        s.fig(g, bass, 28, "R:2 R:2" if b else "R:4", .28, 0, .05, .9)
        if b not in (0, 20):
            s.fig(g, organ, 57, "8!:.25 5:.25 3:.25 5:.25 8:.25 5:.25 3:.25 5:.25 3^:.25 8:.25 5:.25 8:.25 3^:.25 8:.25 5:.25 3:.25", .17, .2, .08, .8)
        if b in (12, 28, 36):
            s.fig(g, spicc, 45, "R!:.5 5:.25 5:.25 8:.5 5:.5", .22, -.3, .08)
    s.pad(p[0], organ, 45, .11, .6, .15, 3)
    s.pad(p[0], aah, 57, .1, .7, .2, 3, dyn=(.7, 1.2))
    a = "A4:2 E5:1 C5:1 | F5:2 C5:1 A4:1 | D5:2 A5:1 F5:1 | E5:4 | A5:2 E5:1 C6:1 | G5:2 E5:1 C5:1 | F5:1 A5:1 C6:1 A5:1 | G#5:3 r:1"
    s.line(4, a, aah, .36, 0, .22)
    s.line(12, a, violins, .34, -.15, .2)
    s.line(12, a, aah, .24, .15, .22)
    s.line(12, "A2:2 C3:2 | F2:2 A2:2 | D3:2 F3:2 | E3:2 G#2:2 | A2:2 C3:2 | G2:2 C3:2 | F3:2 A2:2 | E3:3 r:1", lowbrass, .3, .1, .15)
    s.line(20, D4, streetbell, .32, .1, .2)
    s.line(20, D4, ohh, .26, 0, .25)
    s.pad(p[20], trem, 57, .08, .7, .2, 3, dyn=(.5, 1.3))
    s.line(28, "A4:2 F5:2 | E5:3 C5:1 | D5:2 Bb4:2 | C5:3 A4:1 | F5:2 A5:2 | E5:2 A5:2 | B5:2 G#5:2 | E5:3 r:1", violins, .34, -.15, .2)
    s.line(28, "F4:2 D4:2 | C4:3 E4:1 | F4:2 D4:2 | A3:4 | D4:2 F4:2 | C4:2 E4:2 | E4:2 B3:2 | G#4:3 r:1", brass, .34, .15, .2)
    s.line(36, a, aah, .3, .1, .22)
    s.line(36, a, brass, .3, .15, .2)
    s.line(36, a, violins, .24, -.2, .2, up=12)
    s.hits([*range(4, 20), *range(28, 44)], "taiko", "X.....x.X..x....", .26, 0, .1)
    s.hits([*range(12, 20), *range(28, 44)], "field", "....x.......x..x", .13, .1, .1)
    s.hits(range(20, 28), "taiko", "X...............", .28, 0, .15)
    s.hits([0, 20], "gong", "x...............", .18, 0, .15)
    s.hits([27], "taiko", "X.x.x.x.X.x.xxxx", .25, 0, .12)
    mark(s, 4, 12, 28, 36)
    return s


@piece("fights in the Empty Throne: a spinet at a run, a string quartet that has stopped listening, horns in the corridor", -20)
def boss_empty_throne():
    s = Song(134, 54, 4, key=-2, room="chamber", force=.75)
    A, B = "Am | E/G# | C/G | D/F# | F | C/E | Dm | E", "Am | Dm | G | C | F | Bm7b5 | E | Am"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | -"), (2, A), (10, A), (18, B), (26, HD), (34, A), (42, B), (50, "Am | Dm | E | E"))}
    for b, g in p.items():
        s.fig(g, spinet, 57, "8:.25 5:.25 3:.25 5:.25 8:.25 5:.25 3:.25 5:.25" if b != 26 else "8:.5 5:.5 3:.5 5:.5", .16, .3, .15)
        s.fig(g, pizz if b in (0, 26) else celli, 33 if b in (0, 26) else 40, "R!:1 8:.5 5:.5 R:1 5:1", .25, -.3, .15, .8)
        if b >= 10:
            s.fig(g, bass, 28, "R!:2 R:2", .25, 0, .1, .8)
    a = "A4:.5 B4:.5 C5:.5 D5:.5 E5:1 A5:1 | G#5:1 E5:1 B4:2 | G4:.5 A4:.5 B4:.5 C5:.5 E5:1 G5:1 | F#5:1 D5:1 A4:2 | F5:.5 E5:.5 D5:.5 C5:.5 A4:1 F5:1 | E5:1 C5:1 G4:1 E5:1 | D5:.5 E5:.5 F5:.5 A5:.5 F5:1 D5:1 | E5:1 G#5:1 B5:1 r:1"
    c = "E5:1.5 D5:.5 C5:1 A5:1 | F5:1.5 E5:.5 D5:1 A5:1 | D5:1.5 C5:.5 B4:1 G5:1 | E5:1.5 D5:.5 C5:1 G5:1 | C5:1 F5:1 A5:1 C6:1 | B5:1 A5:.5 F5:.5 D5:2 | G#5:1 B5:1 E5:1 G#5:1 | A5:3 r:1"
    s.line(2, a, violin, .36, .1, .25)
    s.line(10, a, violins, .32, -.1, .3)
    s.line(10, "r:2 C4:1 E4:1 | B3:2 G#3:2 | C4:2 E4:2 | D4:2 F#4:2 | A3:2 C4:2 | G3:2 C4:2 | F4:2 A3:2 | B3:3 r:1", cello, .3, -.35, .2)
    s.line(18, c, violins, .34, -.1, .3)
    s.line(18, "A3:2 C4:2 | D4:2 F4:2 | B3:2 D4:2 | C4:2 E4:2 | F4:2 A4:2 | D4:2 F4:2 | E4:2 B3:2 | C4:3 r:1", horns, .28, .2, .3)
    s.line(26, D4, horns, .4, .1, .35)
    s.line(26, "r:4 | F5:1 A5:1 D5:2 | r:4 | G#5:1 B5:1 E5:2 | r:4 | A5:1 F5:1 D5:2 | r:4 | E5:1 G#5:1 B4:2", violin, .26, -.2, .3)
    s.line(34, a, violins, .32, -.1, .3)
    s.line(34, "E4:4 | G#4:4 | G4:4 | F#4:4 | A4:4 | G4:4 | F4:2 A4:2 | G#4:3 r:1", brass, .26, .2, .3)
    s.line(42, c, violins, .34, -.1, .3)
    s.line(42, c, glock, .09, .4, .3)
    s.line(42, "C5:2 A4:2 | A4:2 D4:2 | G4:2 B4:2 | G4:2 E4:2 | A4:2 F4:2 | F4:2 A4:2 | B4:2 G#4:2 | A4:3 r:1", horns, .28, .2, .3)
    for beat, nt, pan in ((26 * 4 + 2, "E6", -.6), (28 * 4 + 1, "B5", .5), (31 * 4, "D6", .4), (33 * 4 + 2, "A5", -.4), (52 * 4, "G5", .5)):
        s.note(beat, 2, pitch(nt), callbell, .16, pan, .4)
    s.hits([*range(10, 26), *range(34, 54)], "taiko", "X.....x.X...x...", .24, 0, .2)
    s.hits([*range(2, 26), *range(34, 54)], "rim", "..x...x...x..xxo", .08, .35, .2)
    s.hits([*range(18, 26), *range(42, 50)], "snare", "....x.......x..o", .12, .1, .2)
    s.hits(range(26, 34), "tom", "X...........x.x.", .2, 0, .25)
    mark(s, 10, 18, 34, 42)
    return s


@piece("minibosses: short, quick and a little cheeky. Pizzicato, bassoon, rims, then everybody", -20)
def miniboss():
    s = Song(156, 52, 4, key=1, room="stage", force=.7)
    A, B = "Am | Am | Dm | E | Am | F | Dm | E", "F | G | C | Am | F | G | E | E"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | - | - | -"), (4, A), (12, A), (20, B), (28, HM["A"]), (36, A), (44, B))}
    for b, g in p.items():
        s.fig(g, pizz, 45, "R!:1 8:.5 5:.5 R:.5 5:.5 8:1", .26, -.25, .12)
        if b >= 12:
            s.fig(g, bass, 28, "R!:1.5 R:1.5 R:1", .26, 0, .1, .75)
            s.fig(g, spicc, 57, "8:.5 5:.5 3:.5 5:.5", .13, .35, .15)
    a = "A3:.5 C4:.5 E4:1 r:.5 D4:.5 C4:.5 B3:.5 | A3:1 E3:1 A3:2 | F3:.5 A3:.5 D4:1 r:.5 E4:.5 D4:.5 A3:.5 | B3:1 G#3:1 E3:2 | A3:.5 C4:.5 E4:1 r:.5 F4:.5 E4:.5 C4:.5 | A3:1 C4:1 F4:2 | D4:.5 F4:.5 A4:1 F4:1 D4:1 | E4:2 r:2"
    c = "A5:1.5 G5:.5 F5:1 C5:1 | B4:1 D5:1 G5:2 | E5:1.5 G5:.5 C6:1 G5:1 | A5:3 E5:1 | F5:1.5 G5:.5 A5:1 C6:1 | B5:1 G5:1 D5:2 | E5:1 G#5:1 B5:1 D6:1 | B5:2 E5:1 r:1"
    s.line(4, a, bassoon, .4, .1, .15)
    s.line(12, a, bassoon, .32, .1, .15)
    s.line(12, a, violins, .3, -.1, .25, up=12)
    s.line(20, c, violins, .36, -.1, .25)
    s.line(20, "F4:4 | D4:4 | E4:4 | C4:3 E4:1 | F4:4 | G4:2 B3:2 | B3:4 | G#4:3 r:1", horns, .26, .2, .3)
    s.line(28, M4["A"], brass, .36, .1, .25)
    s.line(28, "r:4 | D5:.5 G5:.5 B5:1 r:2 | r:4 | D5:.5 G5:.5 B5:1 r:2 | r:4 | D5:.5 F5:.5 A5:1 r:2 | r:4 | G#5:.5 B5:.5 E6:1 r:2", flute, .22, .35, .25)
    s.line(36, a, violins, .32, -.1, .25, up=12)
    s.line(36, a, brass, .24, .15, .25)
    s.line(44, c, violins, .34, -.1, .25)
    s.line(44, c, flute, .16, .3, .25)
    s.hits(range(0, 52), "rim", "x.x.x.xxx.x.x.xo", .09, .35, .12)
    s.hits(range(4, 52), "tom", "X.....x...x.....", .2, -.1, .12)
    s.hits([*range(12, 52)], "taiko", "X.......X...x...", .23, 0, .15)
    s.hits([*range(20, 36), *range(44, 52)], "snare", "....x.......x..o", .13, .1, .15)
    mark(s, 12, 20, 28, 36, 44)
    return s


@piece("the six rulers: a stately ground bass that two people carry between them. Each melody works alone, both together work better", -20)
def court():
    s = Song(126, 72, 3, key=-1, room="hall", force=.7)
    G = "Am | E/G# | G | D/F# | F | C/E | Dm | E"
    p = {b: s.prog(b, G) for b in range(0, 72, 8)}
    p[48] = s.prog(48, HD)
    for b, g in p.items():
        s.fig(g, bass, 28, "R!:3", .3, 0, .15, .9)
        if b not in (0, 48):
            s.fig(g, celli, 40, "R!:1 8:.5 5:.5 8:1" if b < 32 else "R!:.5 5:.5 8:.5 3^:.5 8:.5 5:.5", .2, -.3, .15, .85)
        if b in (0, 8, 32, 40):
            s.fig(g, spinet, 48, WALTZ, .16, .3, .2)
    one = "E5:2 A5:1 | G#5:2 E5:1 | D5:2 G5:1 | F#5:2 D5:1 | C5:2 F5:1 | E5:2 C5:1 | A4:1 D5:1 F5:1 | E5:3"
    two = "A3:3 | B3:2 E4:1 | D4:3 | A3:2 D4:1 | F4:3 | G4:2 E4:1 | F4:2 D4:1 | B3:3"
    three = "C6:1 B5:1 A5:1 | B5:3 | B5:1 A5:1 G5:1 | A5:3 | A5:1 G5:1 F5:1 | G5:3 | F5:1 E5:1 D5:1 | G#5:3"
    s.line(8, one, violin, .38, .2, .3)
    s.line(16, two, horns, .4, -.1, .3)
    s.line(24, one, violins, .34, .15, .3)
    s.line(24, two, horns, .32, -.15, .3)
    s.line(32, three, violins, .36, .1, .3)
    s.line(32, two, lowbrass, .28, -.1, .3)
    s.line(40, one, brass, .34, .15, .3)
    s.line(40, three, violins, .26, -.2, .35)
    s.line(48, D3, cello, .4, -.1, .4)
    s.line(48, D3, streetbell, .16, .2, .4)
    s.pad(p[48], trem, 57, .07, .7, .35, 3, dyn=(.5, 1.3))
    s.line(56, three, violins, .36, .1, .3)
    s.line(56, two, horns, .34, -.1, .3)
    s.pad(p[56] + p[64], aah, 57, .06, .7, .4, 3)
    s.line(64, one, violins, .34, .1, .3)
    s.line(64, one, brass, .26, .2, .3)
    s.line(64, two, lowbrass, .3, -.1, .3)
    s.hits([*range(8, 48), *range(56, 72)], "taiko", "X...x.", .24, 0, .2)
    s.hits([*range(24, 48), *range(56, 72)], "field", "..x.xo", .12, .1, .2)
    s.hits(range(48, 56), "taiko", "X.....", .24, 0, .3)
    s.hits([55], "taiko", "X.xxxx", .24, 0, .2)
    mark(s, 8, 24, 32, 40, 56, 64)
    return s


@piece("the First Draft: the last fight of the game. The theme with the light out, then at full size, and for eight bars in the light", -19.5)
def first_draft():
    s = Song(132, 86, 4, key=0, room="arena", force=.85, slow=((0, 1), (43, 1), (45.5, 1.1), (46, 1.06), (53, 1.06), (54, 1), (86, 1)))
    X, Y = "Am | F | Dm | E | Am | F | Bm7b5 | E", "F | G | Am | C | F | G | E | E"
    p = {b: s.prog(b, x) for b, x in ((0, "Am | - | F | E | Am | -"), (6, X), (14, HD), (22, Y), (30, HM["A"]), (38, HM["B"]), (46, H["A"]), (54, X), (62, HM["B"]), (70, H["B"]), (78, HD))}
    for b, g in p.items():
        if b in (0, 46):
            s.fig(g, bass, 28, "R:4", .26, 0, .2)
            continue
        s.fig(g, spicc, 45, "R!:.5 R:.25 R:.25 5:.5 R:.5 8!:.5 R:.5 5:.5 3:.5", .22, -.35, .12)
        s.fig(g, bass, 28, "R!:1.5 R:1.5 R:1", .28, 0, .1, .85)
        s.fig(g, lowbrass, 33, "R!:1.5 R:1.5 R:1", .2, .1, .15, .6)
        if b >= 14:
            s.fig(g, violins, 57, "8:.25 5:.25 3:.25 5:.25", .1, .4, .2, .9)
    s.pad(p[0], trem, 52, .1, .7, .3, 3, dyn=(.5, 1.3))
    s.line(0, "r:4 | r:3 E3:1 | C4:3 B3:1 | F3:2 G#3:2 | B3:4 | r:4", lowbrass, .42, 0, .3)
    a = "E5:1.5 D5:.5 C5:1 A4:1 | C5:1.5 A4:.5 F5:2 | D5:1.5 F5:.5 A5:1 F5:1 | E5:3 B4:1 | E5:1.5 D5:.5 C5:1 A5:1 | A5:1.5 C6:.5 F5:2 | D5:1 F5:1 A5:1 B5:1 | G#5:3 r:1"
    s.line(6, a, violins, .36, -.1, .3)
    s.line(14, D4, brass, .4, .1, .3)
    s.line(14, D4, lowbrass, .28, -.1, .3, up=-12)
    s.pad(p[14], aah, 57, .08, .7, .4, 3)
    s.line(22, "A5:2 F5:1 C6:1 | B5:2 G5:1 D5:1 | E5:2 A5:1 C6:1 | G5:3 E5:1 | F5:2 A5:1 C6:1 | D6:2 B5:1 G5:1 | E5:1 G#5:1 B5:1 E6:1 | B5:3 r:1", violins, .36, -.1, .3)
    s.line(22, "C4:2 F4:2 | D4:2 G4:2 | C4:2 E4:2 | E4:2 G4:2 | A4:2 F4:2 | B4:2 G4:2 | G#4:2 B4:2 | E4:3 r:1", horns, .32, .2, .3)
    s.line(30, M4["A"], brass, .4, .1, .3)
    s.line(30, M4["A"], aah, .24, -.1, .4, up=0)
    s.line(38, M4["B"], brass, .38, .1, .3)
    s.line(38, M4["B"], violins, .3, -.1, .3, up=12)
    s.line(38, "E4:4 | D4:4 | E4:4 | F4:4 | F4:4 | C4:4 | B3:4 | G#4:4", horns, .24, .3, .35)
    # She got up once. For eight bars somebody hums on the stairs, and the drawing remembers it.
    s.fig(p[46], piano, 40, "R:1 5:1 8:1 3^:1", .22, -.15, .35, 1.8, force=.45)
    s.pad(p[46], muted, 55, .08, .6, .5, 4)
    s.line(46, T4["A"], hummer, .36, .05, .4, up=-12, force=.5)
    s.line(46, "r:4 | r:4 | r:2 G5:1 B5:1 | r:4 | r:4 | r:4 | r:2 D6:1 B5:1 | r:4", celesta, .2, .35, .5)
    s.line(54, a, brass, .32, .1, .3)
    s.line(54, a, violins, .3, -.1, .3)
    s.line(62, M4["B"], brass, .38, .1, .3)
    s.line(62, M4["B"], violins, .32, -.1, .3, up=12)
    s.line(62, M4["B"], horns, .24, .3, .3)
    s.pad(p[62], aah, 57, .08, .7, .4, 4)
    # Full size, in the major, every window open.
    s.line(70, T4["B"], brass, .4, .1, .35)
    s.line(70, T4["B"], violins, .36, -.1, .35, up=12 - 12)
    s.line(70, T4["B"], horns, .28, .3, .35, up=-12)
    s.line(70, T4["B"], glock, .1, .45, .4, up=12)
    s.pad(p[70], aah, 57, .09, .7, .4, 4)
    s.pad(p[70], organ, 48, .07, .6, .35, 3)
    s.line(78, D4, lowbrass, .4, 0, .3, up=-12)
    s.line(78, D4, horns, .3, .1, .3)
    s.line(78, "A5:4 | A5:2 D6:2 | B5:4 | G#5:4 | C6:4 | A5:4 | B5:4 | E5:3 r:1", violins, .28, -.1, .35)
    loud = [*range(6, 46), *range(54, 86)]
    s.hits(loud, "taiko", "X..x..x.X..x.xxx", .26, 0, .2)
    s.hits(loud, "bassdrum", "X.......X.......", .2, 0, .1)
    s.hits([*range(14, 46), *range(54, 86)], "field", "....x..o....x.xo", .15, .1, .2)
    s.hits([*range(30, 46), *range(62, 78)], "snare", "x.oox.oox.ooxxxx", .08, -.1, .12)
    s.hits([*range(22, 46), *range(62, 86)], "ride", "x...x...x...x...", .03, .4, .15)
    s.hits(range(4, 6), "taiko", "X.x.X.x.X.xxXxxx", .24, 0, .2, dyn=(.7, 1.1))
    s.hits([53], "taiko", "X.x.X.x.XxxxXxxx", .26, 0, .2)
    s.hits([0, 46], "gong", "x...............", .18, 0, .3)
    s.hits(range(46, 54), "heart", "x.......", .18, 0, .15)
    mark(s, 6, 14, 22, 30, 38, 54, 62, 70, 78)
    return s
