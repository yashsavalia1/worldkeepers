"""Stingers: a few seconds of the same orchestra. Written like pieces, saved like effects."""
from music import *
from sfx import SFX, boss_down, boss_phase, boss_stagger, boss_wake, chest, mix, sfx, thump

G = "Stingers"


def ring_out(s):
    """Mono, and silent soon after the last note: the bus would otherwise hold up the empty room."""
    end = max(s.t(b + min(d, s.beats)) for b, d, *_ in s.notes)
    x = s.render().mean(axis=0)
    return x * np.exp(-np.maximum(T(len(x)) - end, 0) / .8)


def sting(name, what, db=-15, sub=None, far=0):
    def deco(fn):
        @sfx(name, what, 1, db, sub, far, group=G)
        def made(i, r):
            return ring_out(fn())
        return made
    return deco


def stage(bpm, bars, room="hall", **kw):
    """The last bars stay empty so that the room can ring out before the end."""
    return Song(bpm, bars, 4, room=room, human=.004, force=.8, **kw)


@sting("sfx.victory", "a fight is won: the theme, six notes, on brass", -14, "Victory", 64)
def victory():
    s = stage(132, 5)
    s.line(0, "r:.5 G4:.5 E5:1 D5:.5 A4:.5 B4:1 | D5:4 | r:4 | r:4 | r:4", brass, .4)
    s.line(0, "r:.5 G3:.5 E4:1 D4:.5 A3:.5 B3:1 | D4:4 | r:4 | r:4 | r:4", horns, .32)
    s.pad(s.prog(0, "C,F | G"), strings, 57, .11, rev=.4)
    s.pad(s.prog(1, "G"), aah, 59, .09, rev=.4)
    s.fig(s.prog(0, "C,F | G"), lowbrass, 33, "R:2", .28)
    s.hits([0], "taiko", "X.......X.x.xxxx", .26)
    s.hits([1], "cymbal", "X...............", .16)
    s.hits([1], "taiko", "X...............", .36)
    s.line(1, "r:.5 D6:.5 G6:.5 B6:.5 r:2 | r:4 | r:4 | r:4", glock, .16)
    return s


@sting("sfx.relic", "a relic is found: a weapon there is only one of", -15, "A relic")
def relic():
    s = stage(100, 5)
    s.line(0, "C4:.25 E4:.25 G4:.25 A4:.25 C5:.25 E5:.25 G5:.25 A5:.25 E6:2 | r:4 | r:4 | r:4 | r:4", harp, .34)
    s.pad(s.prog(0, "Fmaj7,C/E"), trem, 57, .08, dyn=(.5, 1.2))
    s.pad(s.prog(1, "Cadd9"), aah, 60, .12, rev=.5)
    s.pad(s.prog(1, "Cadd9"), strings, 55, .1, rev=.5)
    s.line(1, "G5:.5 E6:.5 D6:3 | r:4 | r:4 | r:4", celesta, .34, up=0)
    s.line(1, "G4:.5 E5:.5 D5:3 | r:4 | r:4 | r:4", horns, .28)
    s.hits([1], "cymbal", "x...............", .12)
    return s


@sting("sfx.elite", "an elite appears", -15, "Something stronger is here", 48)
def elite():
    s = stage(120, 4, "arena")
    s.line(0, "A2:.5 A2:.5 Bb2:3 | r:4 | r:4 | r:4", lowbrass, .44)
    s.line(0, "A1:1 Bb1:3 | r:4 | r:4 | r:4", bass, .3)
    s.pad(s.prog(0, "Bbdim"), trem, 60, .12, dyn=(1, 1))
    s.hits([0], "taiko", "X.X.X...........", .4)
    s.hits([0], "gong", "....x...........", .16)
    return s


@sting("sfx.encore", "the arena stone rings for an encore", -14, "Encore", 48)
def encore():
    s = stage(144, 5, "arena")
    s.pad(s.prog(0, "Am,F | E"), brass, 57, .16, pat="x!:.5 r:.5 x!:1", rev=.3)
    s.fig(s.prog(0, "Am,F | E"), lowbrass, 33, "R!:1 R:1", .3)
    s.line(1, "E4:1 C5:.5 B4:.5 G#4:2 | r:4 | r:4 | r:4", brass, .3)
    s.hits([0], "taiko", "X.x.X.x.X.x.XxXx", .32)
    s.hits([1], "gong", "X...............", .22)
    s.hits([1], "taiko", "X...............", .36)
    return s


@sting("sfx.feat", "a feat is earned", -17, "A feat")
def feat():
    s = stage(126, 4)
    s.line(0, "G5:.5 E6:.5 D6:1 A5:.5 B5:.5 D6:1 | r:4 | r:4 | r:4", glock, .3)
    s.line(0, "G4:.5 E5:.5 D5:1 A4:.5 B4:.5 D5:1 | r:4 | r:4 | r:4", horns, .32)
    s.pad(s.prog(0, "C,G"), strings, 55, .09)
    s.hits([0], "tom", "x.......x.x.X...", .16)
    return s


@sting("sfx.level_up", "level up", -16)
def level_up():
    s = stage(120, 4)
    s.line(0, "C4:.25 E4:.25 G4:.25 C5:.25 E5:.25 G5:.25 E6:2.5 | r:4 | r:4 | r:4", harp, .34)
    s.pad(s.prog(0, "F,C"), horns, 55, .15, dyn=(.6, 1.2), rev=.35)
    s.line(0, "r:1.5 G5:.5 E6:2 | r:4 | r:4 | r:4", glock, .26)
    s.hits([0], "tom", "......xxX.......", .2)
    return s


@sting("sfx.place", "a new place is discovered: the first notes of the theme, far off", -18)
def place():
    s = stage(84, 5, "church")
    s.line(0, "G4:.5 E5:1.5 D5:.5 A4:1.5 | r:4 | r:4 | r:4 | r:4", flute, .36, rev=.4)
    s.fig(s.prog(0, "C,F"), harp, 48, "R:.5 5:.5 8:.5 3^:.5", .22, rev=.35)
    s.pad(s.prog(0, "C,F"), muted, 55, .1, rev=.4)
    return s


@sting("sfx.nightfall", "night falls", -18, "Night falls")
def nightfall():
    s = stage(77, 5, "church")
    s.pad(s.prog(0, "Am | Fmaj7"), muted, 48, .12, dyn=(.7, 1), rev=.4)
    s.fig(s.prog(0, "Am | F"), bass, 28, "R:4", .26)
    s.line(0, "r:2 E5:.5 C5:1.5 | r:4 | r:4 | r:4 | r:4", flute, .22, rev=.6)
    s.line(0, "A3:4 | r:4 | r:4 | r:4 | r:4", streetbell, .26, rev=.4)
    return s


@sfx("sfx.near_death", "own heartbeat when nearly down, loops", 1, -20, "Your heart pounds", loop=True, group=G)
def near_death(i, r):
    n = N(.95)
    b = lambda f, d: mix(n / SR, (0, thump(f, d, r, .05, 1)), (0, thump(f * 2.1, d * .5, r, 0, .6), .35))
    return np.roll(b(56, .28), N(.06)) + .72 * np.roll(b(47, .3), N(.29))


@sting("sfx.chest_rare", "a chest with something good opens", -17)
def chest_rare():
    s = stage(108, 4)
    s.line(0, "r:1 G4:.25 C5:.25 E5:.25 G5:.25 B5:.25 D6:.25 G6:1.5 | r:4 | r:4 | r:4", harp, .3)
    s.line(0, "r:2 E6:.5 D6:1.5 | r:4 | r:4 | r:4", glock, .24)
    s.pad(s.prog(0, "Cmaj7"), trem, 60, .08, dyn=(1, 1))
    s.add(0, level(chest(0, np.random.default_rng(4))), .4, 0, .15)
    return s


def with_orchestra(old, n, gain, write):
    """The creature sound that was there, and a section of the orchestra that has seen it too."""
    def made(i, r):
        s = stage(100, 3, "arena", key=(0, 2, -2)[i])
        write(s)
        y = ring_out(s)
        x = np.asarray(old(0, r), float)
        x, y = x / rms_max(x), y / rms_max(y) * gain
        return mix(max(len(x), len(y)) / SR, (0, x), (0, y))
    return made


def wake(s):
    s.line(0, "A1:1 Bb1:3 | r:4 | r:4", lowbrass, .4, up=12)
    s.pad(s.prog(0, "Bbdim"), trem, 55, .1)
    s.hits([0], "boom", "X.......X.......", .4)
    s.hits([0], "gong", "x...............", .2)


def phase(s):
    s.hits([0], "taiko", "X.xXxxXX........", .34)
    s.line(0, "E3:1 F3:1 A3:.5 r:1.5 | r:4 | r:4", brass, .34, up=12)
    s.hits([0], "cymbal", "........X.......", .16)


def stagger(s):
    s.line(0, "E4:.25 C4:.25 A3:.25 F3:.25 E3:1 r:2 | r:4 | r:4", brass, .3)
    s.hits([0], "taiko", "X...X...........", .34)


def down(s):
    s.pad(s.prog(0, "Dm,Am"), lowbrass, 45, .16)
    s.pad(s.prog(1, "C"), horns, 55, .14, rev=.4)
    s.pad(s.prog(1, "C"), aah, 60, .1, rev=.4)
    s.hits([0], "taiko", "X.....X.....X...", .34)
    s.hits([1], "gong", "x...............", .18)


for _name, _old, _n, _g, _w in (("boss_wake", boss_wake, 3, .7, wake), ("boss_phase", boss_phase, 3, .7, phase), ("boss_stagger", boss_stagger, 3, .5, stagger), ("boss_down", boss_down, 2, .7, down)):
    SFX[f"sfx.{_name}"].update(fn=with_orchestra(_old, _n, _g, _w), n=_n)
