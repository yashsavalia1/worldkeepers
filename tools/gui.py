#!/usr/bin/env python3
"""Draws every picture of the interface. python3 tools/gui.py [ui] [title] [look]"""
import json
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parent.parent / "src/client/resources/assets/worldkeepers/textures/gui"
PAPER, INK, BLUE, RED, BRASS = "#EFE9DC", "#22252B", "#2F5D8C", "#B8432F", "#C8973F"


def rgb(c): return tuple(int(c[i:i + 2], 16) for i in (1, 3, 5))


def noise(w, h, size, seed):
    """Tiling noise in -1..1, features about size pixels wide."""
    f = np.fft.fft2(np.random.default_rng(seed).standard_normal((h, w)))
    d = np.hypot(np.fft.fftfreq(h)[:, None], np.fft.fftfreq(w)[None]) * size
    n = np.real(np.fft.ifft2(f * np.exp(-d * d * 2)))
    return n / (np.abs(n).max() + 1e-9)


def save(img, name, meta=None):
    p = OUT / f"{name}.png"; p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p, optimize=True)
    m = p.with_name(p.name + ".mcmeta")
    if meta: m.write_text(json.dumps(meta))
    elif m.exists(): m.unlink()


BLUR = {"texture": {"blur": True, "clamp": True}}


def nine(w, h, b): return {"gui": {"scaling": {"type": "nine_slice", "width": w, "height": h, "border": b}}}


def paper(w, h, color=PAPER, seed=1, grain=1.0):
    n = noise(w, h, 34, seed) * 4 + noise(w, h, 9, seed + 1) * 3 + noise(w, h, 1.6, seed + 2) * 4
    return np.clip(np.array(rgb(color))[None, None] + n[..., None] * grain * np.array([1, 1, 1.15]), 0, 255)


# ---------------------------------------------------------------- panels. All sprites are twice their size on screen.

def sheet(tw, th, b, margin, color=PAPER, line=BLUE, grid=.055, lines=((9, .9), (11, .22)), deckle=2.2, holes=True, shadow=70, over=5, seed=3):
    """A nine-slice sheet: tw x th texels, border b texels, margin outside the paper for edge and shadow."""
    cw, ch = tw - 2 * b, th - 2 * b
    yy, xx = np.mgrid[0:th, 0:tw]
    base = paper(cw, ch, color, seed)[(yy - b) % ch, (xx - b) % cw]
    ex, ey = noise(cw, 4, 7, seed + 5)[0], noise(ch, 4, 7, seed + 6)[0]
    dx, dy = np.abs(ex[(xx - b) % cw]) * deckle * 1.6, np.abs(ey[(yy - b) % ch]) * deckle * 1.6
    edge = np.minimum(np.minimum(xx - margin - dy, tw - 1 - margin - xx - dy[:, ::-1]), np.minimum(yy - margin - dx, th - 1 - margin - yy - dx[::-1]))
    mask = np.clip(edge + 1, 0, 1)
    base = base * (1 - .16 * np.clip(1 - edge / 3, 0, 1) * (deckle > 0))[..., None]

    def mix(a, c):
        nonlocal base
        base = base * (1 - a[..., None]) + np.array(rgb(c))[None, None] * a[..., None]

    inside = edge > 2
    g = (((xx - b) % 16 < 2) | ((yy - b) % 16 < 2)) & inside
    mix(g * grid, line)
    wob = .78 + .22 * noise(cw, ch, 12, seed + 9)[(yy - b) % ch, (xx - b) % cw]
    for inset, alpha in lines:
        i = inset * 2
        lo = i - over * 2 if inset == lines[0][0] else i
        a = np.zeros((th, tw))
        for v, size, across in ((xx, tw, yy), (yy, th, xx)):
            o = th if v is xx else tw
            on = ((v == i) | (v == i + 1) | (v == size - i - 1) | (v == size - i - 2)) & (across >= lo) & (across < o - lo)
            a = np.maximum(a, on * alpha)
        mix(a * wob * inside, line)
    out = np.dstack([base, mask * 255])
    if holes:
        for hx in (margin + 5, tw - margin - 6):
            d = np.hypot(xx - hx - .0, yy - margin - 5)
            out[..., :3] = np.where((d < 2.6)[..., None], np.array(rgb("#6d675b")), out[..., :3])
            out[..., :3] = np.where(((d >= 2.6) & (d < 3.6))[..., None], out[..., :3] * .82, out[..., :3])
    top = Image.fromarray(out.astype(np.uint8), "RGBA")
    if not shadow: return top
    sh = Image.new("L", (tw, th)); sh.paste(Image.fromarray((mask * shadow).astype(np.uint8)), (2, 3))
    under = Image.new("RGBA", (tw, th), (30, 24, 14, 0)); under.putalpha(sh.filter(ImageFilter.GaussianBlur(2)))
    return Image.alpha_composite(under, top)


def button(fill, line, lw=2, hatch=0, under=None, w=96, h=48, seed=11):
    """Drawn with a ruler that slipped a little at the corners."""
    s = 4
    im = Image.new("RGBA", (w * s, h * s)); d = ImageDraw.Draw(im)
    if fill: d.rectangle([3 * s, 3 * s, (w - 3) * s - 1, (h - 3) * s - 1], fill=(*rgb(fill[0]), fill[1]))
    if hatch:
        for x in range(-h, w, 8): d.line([(x * s, h * s), ((x + h) * s, 0)], fill=(*rgb(line), hatch), width=s)
        m = Image.new("L", im.size); ImageDraw.Draw(m).rectangle([4 * s, 4 * s, (w - 4) * s - 1, (h - 4) * s - 1], fill=255)
        im.putalpha(ImageChops.multiply(im.getchannel("A"), m))
    c = (*rgb(line), 255)
    for a, b in (((0, 2), (w, 2)), ((0, h - 4), (w, h - 4)), ((2, 0), (2, h)), ((w - 4, 0), (w - 4, h))):
        d.rectangle([a[0] * s, a[1] * s, (b[0] if b[0] != a[0] else a[0] + lw) * s - 1, (b[1] if b[1] != a[1] else a[1] + lw) * s - 1], fill=c)
    if under: d.rectangle([6 * s, (h - 8) * s, (w - 6) * s - 1, (h - 6) * s - 1], fill=(*rgb(under), 255))
    return im.resize((w, h), Image.LANCZOS)


# ---------------------------------------------------------------- lettering, one line thick, as on a plan

GLYPHS = {
    "A": "7:0,10 3.5,0 7,10|1.2,6.6 5.8,6.6", "B": "6:0,0 0,10|~0,0 4,.1 5.3,2.4 4,4.7 0,4.8|~0,4.8 4.6,4.9 6,7.4 4.6,9.9 0,10",
    "C": "6.4:~6.4,1.6 3.8,0 .9,1.8 0,5 .9,8.2 3.8,10 6.4,8.4", "D": "6.6:0,0 0,10|~0,0 3.4,.2 6.2,2.4 6.6,5 6.2,7.6 3.4,9.8 0,10",
    "E": "5.4:5.2,0 0,0 0,10 5.4,10|0,4.8 4.2,4.8", "F": "5.2:5.2,0 0,0 0,10|0,4.8 4.2,4.8",
    "G": "6.8:~6.4,1.6 3.8,0 .9,1.8 0,5 .9,8.2 3.8,10 6.7,8.5|6.7,8.5 6.7,5.6 4,5.6", "H": "6.2:0,0 0,10|6.2,0 6.2,10|0,4.9 6.2,4.9",
    "I": "1:.5,0 .5,10", "J": "4.4:4.4,0 4.4,7|~4.4,7 3.8,9.3 2,10 0,8.6", "K": "6:0,0 0,10|5.6,0 0,6|2,4.2 6,10", "L": "5:0,0 0,10 5,10",
    "M": "8:0,10 .6,0 4,7 7.4,0 8,10", "N": "6.2:0,10 0,0 6.2,10 6.2,0", "O": "7.6:~3.8,0 1,1.4 0,5 1,8.6 3.8,10 6.6,8.6 7.6,5 6.6,1.4 3.8,0",
    "P": "5.8:0,10 0,0|~0,0 4.2,.1 5.7,2.7 4.2,5.3 0,5.4", "Q": "7.6:~3.8,0 1,1.4 0,5 1,8.6 3.8,10 6.6,8.6 7.6,5 6.6,1.4 3.8,0|4.8,7.4 7.6,10.8",
    "R": "6:0,10 0,0|~0,0 4.2,.1 5.7,2.7 4.2,5.3 0,5.4|2.8,5.4 6,10", "S": "5.6:~5.4,1.4 3,0 .7,1 .5,3.2 2.8,4.7 5.2,6.2 5.4,8.6 3,10 0,8.7",
    "T": "6.6:0,0 6.6,0|3.3,0 3.3,10", "U": "6.2:0,0 0,6.5|~0,6.5 .7,9.2 3.1,10 5.5,9.2 6.2,6.5|6.2,6.5 6.2,0", "V": "6.8:0,0 3.4,10 6.8,0",
    "W": "9.6:0,0 2.3,10 4.8,2.5 7.3,10 9.6,0", "X": "6:0,0 6,10|6,0 0,10", "Y": "6.4:0,0 3.2,5 6.4,0|3.2,5 3.2,10", "Z": "6:0,0 5.8,0 0,10 6,10",
    "0": "6:~3,0 .8,1.4 0,5 .8,8.6 3,10 5.2,8.6 6,5 5.2,1.4 3,0", "1": "2.6:0,2 2.4,0 2.4,10", "2": "5.6:~.2,2 1.4,.3 3.4,0 5.2,1.4 5,3.6 2.6,6.6 0,10|0,10 5.6,10",
    "3": "5.4:~.3,1.2 2.6,0 4.8,1.2 4.6,3.8 2.2,4.8|~2.2,4.8 4.9,5.6 5.4,8 3.4,10 0,8.9", "4": "6.2:4.6,10 4.6,0 0,7 6.2,7",
    "5": "5.4:5,0 .8,0 .5,4.4|~.5,4.4 2.8,3.8 5,5 5.3,7.6 3.4,9.9 0,9.2", "6": "5.6:~4.8,.4 2.4,1.6 .4,5 .4,8 2.6,10 5,9 5.4,6.6 3.6,4.8 .6,6",
    "7": "5.4:0,0 5.4,0 1.8,10", "8": "5.6:~2.8,4.7 .7,3.6 .8,1 2.8,0 4.8,1 4.9,3.6 2.8,4.7 .3,6.2 .2,8.8 2.8,10 5.4,8.8 5.3,6.2 2.8,4.7",
    "9": "5.6:~.8,9.6 3.2,8.4 5.2,5 5.2,2 3,0 .6,1 .2,3.4 2,5.2 5,4", ".": "1:.5,9.5 .5,10", ",": "1.4:.9,9.4 .3,11.4", ":": "1:.5,3.6 .5,4.1|.5,8.9 .5,9.4",
    ";": "1.4:.9,3.6 .9,4.1|.9,9.2 .3,11.2", "!": "1:.5,0 .5,6.8|.5,9.5 .5,10", "?": "4.8:~0,1.8 1.6,0 4,.4 4.7,2.4 3,4.6 2.3,6.8|2.3,9.5 2.3,10",
    "'": "1:.6,0 .4,2.4", '"': "2.6:.5,0 .4,2.4|2.2,0 2.1,2.4", "-": "3.6:0,5.4 3.6,5.4", "–": "5.4:0,5.4 5.4,5.4", "/": "4:4,0 0,10", "&": "7:~6.8,10 2.2,4 1.6,1.6 3,0 4.6,1.4 3.6,3.8 .6,6.2 .4,8.8 2.4,10 5,8.8 6.6,5.8",
    "(": "2.4:~2.4,-.4 .5,2.6 .5,7.4 2.4,10.4", ")": "2.4:~0,-.4 1.9,2.6 1.9,7.4 0,10.4", "+": "5:0,5.4 5,5.4|2.5,2.9 2.5,7.9", "%": "7:6.6,0 .4,10|~1.6,.4 .2,1.8 1.6,3.2 3,1.8 1.6,.4|~5.4,6.8 4,8.2 5.4,9.6 6.8,8.2 5.4,6.8",
    "·": "1.4:.7,5 .7,5.5", "×": "5:.4,3 4.6,7.4|4.6,3 .4,7.4", "#": "6:1.8,.4 .8,9.6|5.2,.4 4.2,9.6|0,3.2 6,3.2|0,6.8 6,6.8",
}


def smooth(p, n=10):
    q = [p[0], *p, p[-1]]; out = []
    if p[0] == p[-1]: q[0], q[-1] = p[-2], p[1]
    for i in range(1, len(q) - 2):
        a, b, c, d = q[i - 1:i + 3]
        for k in range(n):
            t = k / n
            out.append(tuple(.5 * (2 * b[j] + (c[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * t * t + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * t ** 3) for j in (0, 1)))
    return out + [p[-1]]


def strokes(ch):
    w, body = GLYPHS[ch].split(":", 1)
    out = []
    for s in body.split("|"):
        p = [tuple(map(float, q.split(","))) for q in s.lstrip("~").split()]
        out.append(smooth(p) if s[0] == "~" else p)
    return float(w), out


def draw_stroke(d, pts, width, fill):
    d.line(pts, fill=fill, width=round(width), joint="curve")
    r = width / 2
    for x, y in (pts[0], pts[-1]): d.ellipse([x - r, y - r, x + r, y + r], fill=fill)


def lettering():
    CAP, PAD, S, W = 32, 6, 4, 1024
    cells, x, y, rnd = {}, 0, 0, random.Random(4)
    H = CAP + PAD * 2 + 4
    atlas = Image.new("L", (W, H * 4))
    for small in (False, True):
        k = CAP / 10 * (.78 if small else 1); drop = CAP * .22 if small else 0
        for ch in GLYPHS:
            if small and not ch.isalpha(): continue
            w, st = strokes(ch)
            gw = round(w * k + PAD * 2)
            if x + gw > W: x, y = 0, y + H
            im = Image.new("L", (gw * S, H * S)); d = ImageDraw.Draw(im)
            for p in st:
                j = [(rnd.uniform(-.12, .12), rnd.uniform(-.12, .12)) for _ in range(2)]
                q = [((a + (j[0][0] if i < len(p) / 2 else j[1][0])) * k + PAD, (b + (j[0][1] if i < len(p) / 2 else j[1][1])) * k + PAD + drop) for i, (a, b) in enumerate(p)]
                draw_stroke(d, [(a * S, b * S) for a, b in q], 4.3 * S, 255)
            atlas.paste(im.resize((gw, H), Image.LANCZOS), (x, y))
            cells[ch.lower() if small else ch] = [x, y, gw]
            x += gw
    white = Image.new("RGBA", atlas.size, (255, 255, 255, 0)); white.putalpha(atlas)
    save(white, "letters", BLUR)
    (OUT / "letters.json").write_text(json.dumps({"cap": CAP, "pad": PAD, "h": H, "tw": W, "th": atlas.height, "g": cells}, ensure_ascii=False))


# ---------------------------------------------------------------- icons on a 16 grid

F = {"P": "#FBF7EC", "B": BRASS, "R": RED, "U": BLUE, "G": "#7C9A4E", "K": INK, "W": "#7FB0D0", "S": "#BDB6A7", "D": "#8A6B4A", "Y": "#F2C65A", "V": "#8D7BB0"}
ICONS = {
    "tower": "pS 5,14 5,5 11,5 11,14|pB 4,5 4,2 6,2 6,3.5 7,3.5 7,2 9,2 9,3.5 10,3.5 10,2 12,2 12,5|pK 7.2,14 7.2,10.5 8.8,10.5 8.8,14",
    "house": "pP 3.5,14 3.5,8 12.5,8 12.5,14|pR 2,8 8,2.5 14,8|pD 7,14 7,10.5 9.2,10.5 9.2,14", "city": "pS 1.5,14 1.5,8 5,8 5,14|pP 5,14 5,4 10,4 10,14|pS 10,14 10,7 14.5,7 14.5,14|pR 4.4,4 7.5,1.2 10.6,4|l 6.5,6.5 6.5,8|l 8.5,6.5 8.5,8",
    "temple": "pP 3,13 3,6 13,6 13,13|pB 1.8,6 8,2 14.2,6|l 5.4,7 5.4,12.5|l 8,7 8,12.5|l 10.6,7 10.6,12.5|pS 1.8,14.4 1.8,12.8 14.2,12.8 14.2,14.4", "mine": "pS 1.5,14 4,5 8,2 12.5,5 14.5,14|pK 5,14 5,9.5 8,7.5 11,9.5 11,14|l 4.2,8.8 11.8,8.8",
    "camp": "pG 1.5,13.5 8,3 14.5,13.5|pK 6,13.5 8,9 10,13.5|l 7,1.8 8,3 9,1.8", "gate": "pS 2.5,14 2.5,3 13.5,3 13.5,14 11,14 11,7.5 8,5.5 5,7.5 5,14|c 8,3 1.3 B", "skull": "pP 3,8 3.4,4 6,2 10,2 12.6,4 13,8 11,10.6 11,13.4 5,13.4 5,10.6|c 6,7.4 1.4 K|c 10,7.4 1.4 K|l 7,11.5 7,13.2|l 9,11.5 9,13.2",
    "ruin": "pS 2.5,14 2.5,4 4,5.4 5.5,3.4 5.5,14|pS 10,14 10,8 11.4,9.2 13.5,7 13.5,14|l 5.5,11 7,12.4|l 1.5,14 14.5,14", "tree": "pD 7,14 7,9 9,9 9,14|pG 8,1.6 12,4 13.4,7.4 11,10 5,10 2.6,7.4 4,4", "boat": "pD 2,9.5 14,9.5 11.5,13.5 4.5,13.5|l 8,9.5 8,2|pP 8.6,2.4 12.6,8 8.6,8", "bridge": "pS 1.5,6 14.5,6 14.5,12 12,12 11,9.6 8,8.6 5,9.6 4,12 1.5,12|l 1.5,4 14.5,4",
    "well": "pS 3.5,14 3.5,9 12.5,9 12.5,14|pR 2.5,5.5 8,2 13.5,5.5|l 4.5,5.5 4.5,9|l 11.5,5.5 11.5,9|l 8,5.5 8,9", "stone": "pS 4,14 4.6,4.6 7.4,2 10.6,3.4 12,14|l 6.6,7 9.6,6.6|l 6.4,9.6 10,9.4", "star": "pB 8,1.4 9.9,6 14.6,6.3 11,9.4 12.2,14.2 8,11.6 3.8,14.2 5,9.4 1.4,6.3 6.1,6",
    "quest": "pB 8,1.2 14.6,8 8,14.8 1.4,8|l 8,4.6 8,9|l 8,11 8,11.4", "pin": "l 8,9 8,15|c 8,5.4 3.9 R|c 6.8,4.2 .8 P", "player": "pU 8,1.6 13,14 8,10.8 3,14", "arrow": "pR 8,1.4 13.4,8 10,8 10,14.4 6,14.4 6,8 2.6,8",
    "chest": "pD 2,13.5 2,6.5 14,6.5 14,13.5|pD 2,6.5 3.4,3 12.6,3 14,6.5|pB 6.8,8.6 6.8,5.6 9.2,5.6 9.2,8.6", "person": "pU 3,14.4 4,9.4 6.4,8 9.6,8 12,9.4 13,14.4|c 8,5 3.1 P", "lamp": "pY 5,12 4.4,6 11.6,6 11,12|pK 5.4,6 8,3.4 10.6,6|c 8,2.4 1 N|pK 4.4,13.8 4.4,12 11.6,12 11.6,13.8|l 8,7.6 8,10.4",
    "key": "c 5,5.4 3.1 B|c 5,5.4 1 P|l 7.4,7.6 13.6,13.6|l 11.4,11.6 13.2,9.8", "door": "pD 4,14.4 4,2 12,2 12,14.4|l 6,4.4 10,4.4 10,7.4 6,7.4 6,4.4|c 10.2,9.8 .8 B", "gear": "pS 6.8,1.4 9.2,1.4 9.6,3.4 11.4,4.4 13.4,3.8 14.6,6 13,7.4 13,8.8 14.6,10.2 13.4,12.2 11.4,11.8 9.6,12.8 9.2,14.6 6.8,14.6 6.4,12.8 4.6,11.8 2.6,12.2 1.4,10.2 3,8.8 3,7.4 1.4,6 2.6,3.8 4.6,4.4 6.4,3.4|c 8,8 2.2 P",
    "sword": "pP 13.8,1.6 14.2,3.4 6.6,11 5,9.4 12.4,1.8|l 3.6,8.4 7.6,12.4|l 5,11 2,14", "heart": "pR 8,14 2,7.8 2,4.4 4.4,2.4 7,3 8,4.8 9,3 11.6,2.4 14,4.4 14,7.8", "question": "~ 4.6,5.4 5.6,2.6 8.4,1.8 11,3.4 10.8,6 8.4,8 8,10.4|l 8,13 8,13.6", "check": "g 2.4,8.6 6.4,12.6 13.8,3.4", "cross": "r 3.2,3.2 12.8,12.8|r 12.8,3.2 3.2,12.8",
    "moon": "pV 9.8,1.8 6,3 3.4,6 3.4,10 6,13 9.8,14.2 12.8,13.2 9.8,11.4 8.4,8 9.8,4.6 12.8,2.8", "sun": "c 8,8 3.4 Y|l 8,1.2 8,2.8|l 8,13.2 8,14.8|l 1.2,8 2.8,8|l 13.2,8 14.8,8|l 3.2,3.2 4.3,4.3|l 11.7,11.7 12.8,12.8|l 3.2,12.8 4.3,11.7|l 11.7,4.3 12.8,3.2", "crown": "pB 2,12.6 1.8,4.4 5,8 8,2.4 11,8 14.2,4.4 14,12.6|l 2.4,10.4 13.6,10.4",
    "map": "pP 1.6,4 5.8,2.2 10.2,4 14.4,2.2 14.4,12 10.2,13.8 5.8,12 1.6,13.8|l 5.8,2.4 5.8,12|l 10.2,4 10.2,13.6|r 7,9.4 9,7.2", "bell": "pB 3,11.6 4.4,9.8 4.8,5.4 8,2.6 11.2,5.4 11.6,9.8 13,11.6|c 8,13 1.3 K|l 8,1.4 8,2.6", "book": "pU 2,12.6 2,3 7,3 8,4 9,3 14,3 14,12.6 9,12.6 8,13.8 7,12.6|l 8,4 8,13.4", "flag": "l 4,1.6 4,14.6|pR 4,2.4 13,2.8 10.4,5.4 13,8.2 4,8",
    "shop": "pP 2.8,14 2.8,7 13.2,7 13.2,14|pR 1.6,7 3.2,2.6 12.8,2.6 14.4,7|l 5.6,2.8 5,7|l 8,2.8 8,7|l 10.4,2.8 11,7|pK 6.4,14 6.4,9.6 9.6,9.6 9.6,14", "farm": "pY 2,14 14,14 12.6,9.4 3.4,9.4|l 5.4,14 6,9.6|l 8,14 8,9.6|l 10.6,14 10,9.6|c 8,5 2.6 Y", "bone": "pP 3.4,10.4 9.4,4.4 9,2.4 11,1.6 12.2,3 13.8,3.4 14,5.4 11.8,6.8 5.8,12.8 6.2,14 4.4,14.6 3.2,13 1.8,12.6 1.6,10.8",
    "cloud": "pP 3,12.4 1.6,10 3.4,7.6 5,7.8 6,4.8 9.4,4.2 11.4,6.8 13.8,7.6 14.6,10.4 13,12.4", "eye": "pP 1.4,8 4.6,4.6 8,3.6 11.4,4.6 14.6,8 11.4,11.4 8,12.4 4.6,11.4|c 8,8 2.3 U|c 8,8 .8 K", "paw": "c 8,10.4 3.1 D|c 3.4,7.4 1.4 D|c 6.2,4.2 1.5 D|c 9.8,4.2 1.5 D|c 12.6,7.4 1.4 D", "wheel": "c 8,8 6 D|c 8,8 4.2 P|l 8,2.4 8,13.6|l 2.4,8 13.6,8|l 4.2,4.2 11.8,11.8|l 4.2,11.8 11.8,4.2|c 8,8 1.2 B",
    "scale": "l 8,2 8,13.6|l 2.4,4.6 13.6,4.6|l 5,14 11,14|pB .8,9 5.2,9 4,11.4 2,11.4|pB 10.8,9 15.2,9 14,11.4 12,11.4|l 3,4.6 1.2,9|l 3,4.6 4.8,9|l 13,4.6 11.2,9|l 13,4.6 14.8,9", "letter": "pP 1.8,12.6 1.8,3.8 14.2,3.8 14.2,12.6|l 2,4 8,9 14,4|c 8,9.4 1.4 R", "circle": "c 8,8 5.4 N", "ring2": "c 5.6,8 3.8 N|c 10.4,8 3.8 N", "broken": "~ 11.4,3.6 8,2.6 4,4.6 2.6,8 4,11.4 8,13.4 11.4,12.4|~ 13,10 13.4,8 13,6",
    "note": "c 5,12 2.2 K|l 7,12 7,2.6 12.6,4.4 12.6,7", "bench": "pD 1.4,9.4 1.4,7.4 14.6,7.4 14.6,9.4|l 3,9.6 3,13.6|l 13,9.6 13,13.6|l 2,4.6 14,4.6|l 3,4.6 3,7.4|l 13,4.6 13,7.4", "lock": "c 8,6 3 N|pB 3.6,14 3.6,7 12.4,7 12.4,14|c 8,10 1 K", "eraser": "pP 2,10.6 9,3 14,7.4 7,14.6 5,14.6|l 5.4,7 10.6,11.4",
}


def icon_op(d, op, s):
    kind, rest = op[0], op[1:].strip()
    ink, lw = rgb(INK) + (255,), 1.15 * s
    if kind == "p":
        f, *q = rest.split(" "); p = [tuple(float(v) * s for v in a.split(",")) for a in q]
        d.polygon(p, fill=(*rgb(F[f]), 255)); d.line([*p, p[0], p[1]], fill=ink, width=round(lw), joint="curve")
    elif kind == "c":
        c, r, f = rest.split(" "); x, y = (float(v) * s for v in c.split(",")); r = float(r) * s
        d.ellipse([x - r, y - r, x + r, y + r], fill=(*rgb(F[f]), 255) if f != "N" else None, outline=ink, width=round(lw * (.9 if r > s else .5)))
    else:
        p = [tuple(float(v) * s for v in a.split(",")) for a in rest.split(" ")]
        col, w = {"g": ("#4E7D3A", 2.4 * s), "r": (RED, 1.8 * s)}.get(kind, (INK, lw))
        draw_stroke(d, smooth(p) if kind == "~" else p, w * (1.5 if kind == "~" else 1), (*rgb(col), 255))


def icons():
    S, cols = 8, 8
    rows = -(-len(ICONS) // cols)
    out = Image.new("RGBA", (cols * 32, rows * 32))
    for i, spec in enumerate(ICONS.values()):
        im = Image.new("RGBA", (32 * S, 32 * S), (*rgb(INK), 0)); d = ImageDraw.Draw(im)
        for op in spec.split("|"): icon_op(d, op, 2 * S)
        out.paste(im.resize((32, 32), Image.LANCZOS), (i % cols * 32, i // cols * 32))
    save(out, "icons", BLUR)
    (OUT / "icons.json").write_text(json.dumps(list(ICONS)))


def ui():
    save(sheet(256, 256, 32, 8), "sprites/panel", nine(128, 128, 16))
    save(sheet(128, 128, 32, 8, color="#F5F0E4", grid=0, lines=((7, .55),), holes=False, over=3, seed=21), "sprites/slip", nine(64, 64, 16))
    save(sheet(128, 128, 32, 8, color="#FBF6E8", line=INK, grid=0, lines=((6, .9),), deckle=1, holes=False, over=0, shadow=110, seed=31), "sprites/tip", nine(64, 64, 16))
    save(sheet(128, 128, 32, 8, color=RED, line="#F3D9C8", grid=0, lines=((7, .8),), holes=False, over=3, seed=41), "sprites/alert", nine(64, 64, 16))
    save(button(("#F7F3E8", 235), BLUE), "sprites/button", nine(48, 24, 6))
    save(button(("#DCE7EE", 255), BLUE, hatch=60, under=BRASS), "sprites/button_on", nine(48, 24, 6))
    save(button(("#E4DECF", 150), "#A39C8E"), "sprites/button_off", nine(48, 24, 6))
    save(button(("#1F4468", 190), "#C9DCEB"), "sprites/blue", nine(48, 24, 6))
    save(button(("#3A6E9E", 230), "#FFFFFF", under="#F2C65A"), "sprites/blue_on", nine(48, 24, 6))
    save(button(("#1F3348", 130), "#6E8BA5"), "sprites/blue_off", nine(48, 24, 6))
    save(button(None, BLUE), "sprites/frame", nine(48, 24, 6))
    save(button(("#FFFDF6", 255), "#7D8FA3"), "sprites/field", nine(48, 24, 6))
    save(button(("#FFFDF6", 255), BLUE, under=RED), "sprites/field_on", nine(48, 24, 6))
    for name, color, line, a, b in (("paper", PAPER, BLUE, .07, .17), ("blueprint", "#24496E", "#DCEBF7", .06, .16)):
        n = 640
        base = paper(n, n, color, 51, .9 if name == "paper" else .55)
        yy, xx = np.mgrid[0:n, 0:n]
        al = np.maximum(((xx % 16 < 2) | (yy % 16 < 2)) * a, ((xx % 80 < 2) | (yy % 80 < 2)) * b)[..., None]
        save(Image.fromarray((base * (1 - al) + np.array(rgb(line)) * al).astype(np.uint8), "RGB").quantize(128, dither=0), name, {"texture": {"blur": True}})
    y, x = np.mgrid[0:64, 0:64]
    glow = np.clip(1 - np.hypot(x - 31.5, y - 31.5) / 32, 0, 1) ** 2.2
    save(Image.fromarray(np.dstack([np.full((64, 64, 3), 255), glow * 255]).astype(np.uint8), "RGBA"), "glow", BLUR)
    lettering(); icons()


# ---------------------------------------------------------------- the square of Firstmark, once as construction lines and once in colour
# Units: a 704 x 396 canvas, of which the screen shows the middle 640 x 360. Pictures have 3 pixels per unit.

CW, CH, OUTPX, SS = 704, 396, 3, 2
LIME, SLATE, BRICK, MEADOW, DUST, LIGHT, WOOD, STONE = "#E9E2D0", "#5A6672", "#A65A3E", "#86A25A", "#C9B48C", "#F2B950", "#7A5A3C", "#B4AC9C"


class Art:
    def __init__(self, x, y, w, h, colour, seed=1):
        self.x, self.y, self.w, self.h, self.colour = x, y, w, h, colour
        self.k = OUTPX * SS
        self.im = Image.new("RGBA", (round(w * self.k), round(h * self.k)), (*rgb(INK if colour else BLUE), 0))
        self.d = ImageDraw.Draw(self.im, "RGBA")
        self.r = random.Random(seed)
        self.lights = []

    def px(self, pts): return [((a - self.x) * self.k, (b - self.y) * self.k) for a, b in pts]

    def wob(self, pts, amp=.35, over=0.0, close=False):
        p = [*pts, pts[0]] if close else list(pts)
        out = []
        for (ax, ay), (bx, by) in zip(p, p[1:]):
            n = max(1, int(math.hypot(bx - ax, by - ay) / 7))
            for i in range(n):
                t = i / n
                out.append((ax + (bx - ax) * t + self.r.uniform(-amp, amp) * (i > 0), ay + (by - ay) * t + self.r.uniform(-amp, amp) * (i > 0)))
        return out + [p[-1]]

    def line(self, pts, lw=.8, col=None, amp=.3, alpha=235):
        c = (*rgb(col or INK), alpha) if self.colour else (*rgb(BLUE), min(255, round(alpha * (.95 if lw >= .7 else .6))))
        q = self.px(self.wob(pts, amp))
        self.d.line(q, fill=c, width=max(1, round(lw * self.k)), joint="curve")

    def poly(self, pts, fill, lw=.8, over=None, amp=.3, line=None):
        """Filled shape with an outline. On the plan it hides what is behind it and its lines run past the corners."""
        if fill: self.d.polygon(self.px(pts), fill=(*rgb(fill if self.colour else PAPER), 255))
        if not lw: return
        over = (0 if self.colour else 2.6) if over is None else over
        for (ax, ay), (bx, by) in zip(pts, [*pts[1:], pts[0]]):
            n = math.hypot(bx - ax, by - ay) or 1
            o = over * min(1, n / 20)
            ux, uy = (bx - ax) / n * o, (by - ay) / n * o
            self.line([(ax - ux, ay - uy), (bx + ux, by + uy)], lw, line, amp)

    def rect(self, x, y, w, h, fill, lw=.8, **k): self.poly([(x, y), (x + w, y), (x + w, y + h), (x, y + h)], fill, lw, **k)

    def paint(self, pts, col, alpha):
        """Colour only: shadow, light, moss."""
        if not self.colour: return
        lay = Image.new("RGBA", self.im.size, (*rgb(col), 0)); ImageDraw.Draw(lay).polygon(self.px(pts), fill=(*rgb(col), alpha))
        a = ImageChops.multiply(lay.getchannel("A"), self.im.getchannel("A")); lay.putalpha(a)
        self.im.alpha_composite(lay)

    def oval(self, x, y, rx, ry, fill, lw=.8):
        n = max(14, int((rx + ry) * 1.2))
        pts = [(x + rx * math.cos(i / n * math.tau), y + ry * math.sin(i / n * math.tau)) for i in range(n)]
        if fill: self.d.polygon(self.px(pts), fill=(*rgb(fill if self.colour else PAPER), 255))
        if lw: self.line([*pts, pts[0]], lw, amp=.08)

    def text(self, s, x, y, h, col=INK, lw=.8):
        k = h / 10
        for ch in s.upper():
            if ch == " ": x += 5 * k; continue
            w, st = strokes(ch)
            for p in st: self.line([(x + a * k, y + b * k) for a, b in p], lw, col, amp=0)
            x += (w + 2.6) * k

    def done(self):
        im = self.im
        if self.colour:
            a = np.array(im).astype(float)
            n = noise(a.shape[1], a.shape[0], 60 * SS, 7) * 9 + noise(a.shape[1], a.shape[0], 3 * SS, 8) * 6
            a[..., :3] = np.clip(a[..., :3] + n[..., None], 0, 255)
            im = Image.fromarray(a.astype(np.uint8), "RGBA")
        return im.resize((round(self.w * OUTPX), round(self.h * OUTPX)), Image.LANCZOS)


def window(a, x, y, w, h, shutter=None, lit=True):
    if shutter:
        a.rect(x - w * .55, y, w * .5, h, shutter, .5); a.rect(x + w * 1.05, y, w * .5, h, shutter, .5)
    a.rect(x, y, w, h, "#6E8496", .8)
    a.line([(x + w / 2, y), (x + w / 2, y + h)], .5); a.line([(x, y + h * .45), (x + w, y + h * .45)], .5)
    a.rect(x - 1.4, y + h, w + 2.8, 1.8, STONE, .5)
    if lit: a.lights.append([round(v, 1) for v in (x, y, w, h)])


def tiles(a, pts_at, rows, col):
    """Rows of scallops between two slanted edges. pts_at(t) gives left and right end at height t."""
    for r in range(1, rows):
        (lx, ly), (rx, ry) = pts_at(r / rows)
        n = max(2, int((rx - lx) / 5.2)); off = (r % 2) * .5
        for i in range(n):
            x0 = lx + (rx - lx) * (i + off) / n; x1 = min(rx, x0 + (rx - lx) / n)
            if a.r.random() < .8: a.line([(x0, ly), ((x0 + x1) / 2, ly + 1.5), (x1, ly)], .35, col, 0, 150)


def bricks(a, x, y, w, h, n, col=None):
    for _ in range(n):
        bx, by = x + a.r.random() * (w - 7), y + int(a.r.random() * h / 3.4) * 3.4
        a.line([(bx, by), (bx + 6, by), (bx + 6, by + 3), (bx, by + 3), (bx, by)], .3, col, .1, 130)


def beams(a, x, y, w, h, n, cross=True):
    for yy in (y, y + h): a.poly([(x, yy - 1.4), (x + w, yy - 1.4), (x + w, yy + 1.4), (x, yy + 1.4)], WOOD, .5, over=0)
    for i in range(n + 1):
        cx = x + w * i / n
        a.poly([(cx - 1.4, y), (cx + 1.4, y), (cx + 1.4, y + h), (cx - 1.4, y + h)], WOOD, .5, over=0)
        if cross and i < n and i % 2 == 0: a.line([(cx + 1.4, y + h), (cx + w / n - 1.4, y)], 1.6, WOOD)


def hills(a):
    for seed, y0, amp, col in ((3, 214, 26, "#A9B9A6"), (9, 236, 20, "#93AB78"), (15, 256, 13, MEADOW)):
        r = random.Random(seed); f = [(r.uniform(.6, 2.2), r.uniform(0, 6), r.uniform(.3, 1)) for _ in range(4)]
        top = [(x, y0 - amp * sum(w * math.sin(x / CW * math.tau * q + ph) for q, ph, w in f) / 2) for x in range(-6, CW + 12, 6)]
        a.poly([*top, (CW + 6, CH), (-6, CH)], col, 0); a.line(top, .8)
        for i in range(7):
            x = r.uniform(0, CW); j = min(len(top) - 1, int((x + 6) / 6)); y = top[j][1] + r.uniform(8, 20)
            a.line([(x, y), (x + r.uniform(30, 70), y + r.uniform(-4, 8))], .45, "#5F7A44", .5, 150)
        for i in range(12 if seed == 15 else 5):
            x = r.uniform(0, CW); j = min(len(top) - 1, int((x + 6) / 6)); y = top[j][1]
            a.oval(x, y - 2, 4, 5, "#6F8E4C", .5)


def city(a):
    r = random.Random(5)
    base = 292
    def tower(x, w, top, col, cap):
        a.rect(x, top, w, base - top, col); a.poly([(x - 3, top), (x + w / 2, top - cap), (x + w + 3, top)], SLATE)
        a.paint([(x + w * .6, top), (x + w, top), (x + w, base), (x + w * .6, base)], INK, 40)
    a.rect(150, 236, 560, base - 236, "#CFC7B4")
    for x in range(150, 706, 12): a.rect(x, 230, 7, 6, "#CFC7B4", .5)
    bricks(a, 152, 240, 550, 50, 120)
    x = 168
    while x < 700:
        w, h = r.uniform(24, 44), r.uniform(34, 74)
        t = base - 40 - h
        col = r.choice(["#DCD3BF", LIME, "#D8C6A6", "#C9BFAE"]); roof = r.choice([BRICK, "#8E5A48", SLATE, "#96705A"])
        a.rect(x, t, w, base - t, col, .6)
        if r.random() < .5: a.poly([(x - 2, t), (x + w / 2, t - w * .55), (x + w + 2, t)], roof, .6)
        else: a.poly([(x - 2, t), (x + 5, t - 15), (x + w - 5, t - 15), (x + w + 2, t)], roof, .6)
        for i in range(2):
            if w > 28: window(a, x + 5 + i * (w - 18), t + 7, 6, 8)
        x += w * r.uniform(.85, 1.2)
    tower(468, 34, 86, "#D9D0BC", 0)
    a.rect(464, 104, 42, 4, STONE); a.rect(464, 82, 42, 4, STONE)
    a.poly([(474, 82), (474, 62), (478, 56), (492, 56), (496, 62), (496, 82)], "#4A5058", .8)
    a.poly([(479, 78), (481, 68), (485, 64), (489, 68), (491, 78)], BRASS, .6)
    a.poly([(462, 58), (485, 22), (508, 58)], SLATE); a.line([(485, 22), (485, 8)], .9); a.poly([(485, 9), (497, 12), (485, 15)], RED, .5, over=0)
    a.oval(485, 120, 9.5, 9.5, "#F6F1E2"); a.line([(485, 120), (485, 113)], .8); a.line([(485, 120), (490, 122)], .8)
    for y in (140, 170, 200): window(a, 482, y, 6, 11)
    tower(196, 26, 178, "#CDC4B1", 30); tower(610, 28, 160, "#CDC4B1", 34)


def tree(a):
    a.poly([(226, 292), (229, 250), (222, 232), (228, 230), (233, 244), (240, 226), (245, 229), (238, 252), (242, 292)], WOOD)
    r = random.Random(8)
    for i in range(26):
        t = i / 26 * math.tau; q = r.uniform(.2, 1)
        x, y = 233 + math.cos(t) * 34 * q, 204 + math.sin(t) * 34 * q
        a.oval(x, y, r.uniform(11, 17), r.uniform(9, 14), r.choice([MEADOW, "#7B9A4F", "#94AE62"]), .55)


def shop(a):
    x, w, b = 258, 94, 288
    a.rect(x + 62, 120, 11, 46, BRICK); a.rect(x + 60, 116, 15, 5, STONE); bricks(a, x + 62, 122, 11, 40, 12)
    a.poly([(x, b), (x, 196), (x + w / 2, 128), (x + w, 196), (x + w, b)], LIME)
    a.rect(x, b - 9, w, 9, STONE); bricks(a, x, b - 9, w, 9, 10)
    a.paint([(x + w * .8, 178), (x + w, 196), (x + w, b), (x + w * .8, b)], INK, 26)
    beams(a, x + 1.5, 196, w - 3, 40, 4)
    a.poly([(x + w / 2 - 1.4, 150), (x + w / 2 + 1.4, 150), (x + w / 2 + 1.4, 196), (x + w / 2 - 1.4, 196)], WOOD, .5, over=0)
    a.poly([(x + 22, 176), (x + w - 22, 176), (x + w - 22, 178.6), (x + 22, 178.6)], WOOD, .5, over=0)
    window(a, x + 34, 158, 10, 13); window(a, x + 50, 158, 10, 13)
    for i in (0, 1): window(a, x + 14 + i * 48, 204, 17, 22, "#5E7F86")
    for s in (-1, 1):
        cx = x + w / 2; e = cx + s * (w / 2 + 9)
        a.poly([(cx, 118), (e, 199), (e - s * 2, 206), (cx, 131)], BRICK)
    bx, by, bw, bh = x + 8, 244, 42, 32
    a.rect(bx - 2, by - 4, bw + 4, 4, WOOD); a.rect(bx, by, bw, bh, "#6E8496"); a.rect(bx - 2, by + bh, bw + 4, 4, WOOD)
    for i in range(1, 5): a.line([(bx + bw * i / 5, by), (bx + bw * i / 5, by + bh)], .5)
    a.line([(bx, by + 11), (bx + bw, by + 11)], .5)
    a.poly([(bx + 6, by + 15), (bx + 19, by + 13), (bx + 20, by + 27), (bx + 7, by + 28)], "#F4EBD2", .5, over=0); a.oval(bx + 31, by + 22, 5.5, 5.5, "#86A9B8", .6)
    a.lights.append([bx, by, bw, bh])
    dx = x + 62
    a.rect(dx - 2, 242, 23, b - 242, WOOD); a.rect(dx, 244, 19, b - 244, "#5C6F57"); a.rect(dx + 4, 248, 11, 12, "#6E8496", .5); a.oval(dx + 15.5, 268, 1.1, 1.1, BRASS, .4)
    a.lights.append([dx + 4, 248, 11, 12])
    a.rect(dx - 6, b - 3, 31, 5, "#CFC8B8"); a.rect(dx - 9, b + 2, 37, 4, "#C2BAA8")
    a.line([(x + w, 214), (x + w + 16, 214)], 1.4, INK); a.line([(x + w, 224), (x + w + 10, 214)], .7, INK)
    a.rect(x + w + 3, 218, 15, 13, "#F4EBD2", .7); a.line([(x + w + 5, 228), (x + w + 9, 222), (x + w + 12, 226), (x + w + 16, 220)], .6, RED)


def inn(a):
    x, w, b = 376, 166, 288
    for cx in (398, 512): a.rect(cx, 112, 13, 38, BRICK); a.rect(cx - 2, 108, 17, 5, STONE); bricks(a, cx, 114, 13, 34, 10)
    a.rect(x, 194, w, b - 194, "#EDE3CB"); a.rect(x, 246, w, b - 246, "#C6B79C", .6); bricks(a, x, 248, w, 38, 46)
    beams(a, x + 1.5, 194, w - 3, 50, 8)
    a.poly([(x - 9, 196), (x + 12, 138), (x + w - 12, 138), (x + w + 9, 196)], BRICK)
    tiles(a, lambda t: ((x + 12 - 21 * t, 138 + 58 * t), (x + w - 12 + 21 * t, 138 + 58 * t)), 11, "#6E3626")
    a.paint([(x - 9, 196), (x + w + 9, 196), (x + w, 202), (x, 202)], INK, 70)
    gx = x + w / 2
    a.poly([(gx - 22, 196), (gx - 22, 164), (gx, 136), (gx + 22, 164), (gx + 22, 196)], "#EDE3CB")
    for s in (-1, 1): a.poly([(gx, 126), (gx + s * 29, 166), (gx + s * 27, 171), (gx, 136)], "#93492F")
    window(a, gx - 9, 166, 18, 20)
    for i in (0, 1, 3, 4): window(a, x + 13 + i * 33, 208, 14, 20, "#7D4A3A")
    window(a, gx - 7, 208, 14, 20)
    for wx in (x + 12, x + 40, x + w - 58, x + w - 30): window(a, wx, 254, 19, 18)
    a.poly([(gx - 14, b), (gx - 14, 260), (gx - 9, 252), (gx, 249), (gx + 9, 252), (gx + 14, 260), (gx + 14, b)], WOOD); a.line([(gx, 249), (gx, b)], .6)
    a.rect(gx - 19, b - 2, 38, 4, "#CFC8B8")
    a.rect(gx - 46, 233, 92, 11, "#4A3A2C", .7); a.text("The Long Table", gx - 40, 235.6, 5.8, "#F0DDB0", .75)
    a.line([(x + w + 1, 208), (x + w + 15, 208)], 1.4, INK); a.oval(x + w + 10, 219, 7.5, 7.5, BRASS, .8); a.line([(x + w + 6, 220), (x + w + 14, 220)], .7); a.line([(x + w + 7, 220), (x + w + 7, 224)], .6); a.line([(x + w + 13, 220), (x + w + 13, 224)], .6)


def smithy(a):
    x, w, b = 564, 132, 288
    a.rect(x + 88, 128, 24, 92, "#8C8478"); a.rect(x + 85, 123, 30, 6, STONE); bricks(a, x + 88, 130, 24, 84, 26)
    a.rect(x, 222, w, b - 222, "#B9AF9D"); bricks(a, x, 224, w, 62, 60)
    a.poly([(x - 9, 224), (x + 14, 176), (x + w - 14, 176), (x + w + 9, 224)], SLATE)
    tiles(a, lambda t: ((x + 14 - 23 * t, 176 + 48 * t), (x + w - 14 + 23 * t, 176 + 48 * t)), 9, "#2E3740")
    a.paint([(x - 9, 224), (x + w + 9, 224), (x + w, 230), (x, 230)], INK, 70)
    a.poly([(x + 48, b), (x + 48, 254), (x + 56, 243), (x + 72, 238), (x + 88, 243), (x + 96, 254), (x + 96, b)], "#3B332E")
    a.poly([(x + 63, b - 3), (x + 63, 266), (x + 81, 266), (x + 81, b - 3)], "#7E4A36", .6); a.lights.append([x + 65, 268, 14, 12])
    window(a, x + 14, 246, 18, 18); window(a, x + 106, 246, 16, 18)
    a.poly([(x + 40, b), (x + 40, b - 8), (x + 46, b - 8), (x + 46, b)], WOOD, .6); a.poly([(x + 34, b - 8), (x + 32, b - 12), (x + 37, b - 14), (x + 54, b - 14), (x + 54, b - 11), (x + 49, b - 8)], "#5A6068", .7)
    a.line([(x - 1, 238), (x - 13, 238)], 1.4, INK); a.rect(x - 14, 242, 12, 10, "#E8DDC4", .6); a.line([(x - 11, 249), (x - 5, 245)], 1.2, INK)


def ground(a):
    a.poly([(-6, 288), (CW + 6, 288), (CW + 6, CH + 6), (-6, CH + 6)], "#C8BBA0", .7)
    y, dy, r = 291, 3.2, random.Random(2)
    while y < CH + 4:
        half = dy * 1.7; x = -r.random() * half * 2
        while x < CW:
            w = half * r.uniform(1.5, 2.4)
            if a.colour and r.random() < .55: a.d.ellipse([c for p in a.px([(x + .5, y), (x + w - .5, y + dy * .92)]) for c in p], fill=(*rgb(r.choice(["#BBAE94", "#D3C7AE", "#C2B296", "#B5AA97"])), 255))
            if r.random() < (.8 if a.colour else .33): a.line([(x + w * .08, y + dy * .7), (x + w * .2, y + dy * .12), (x + w * .75, y + dy * .08), (x + w * .95, y + dy * .6)], .4, "#7D725E", .1, 170)
            x += w
        y += dy; dy *= 1.13
    a.paint([(-6, 288), (CW + 6, 288), (CW + 6, 297), (-6, 297)], INK, 46)


def lamp(a):
    x = 366
    a.poly([(x - 7, 346), (x - 5, 338), (x + 5, 338), (x + 7, 346)], "#3A4046"); a.poly([(x - 1.8, 338), (x - 1.3, 204), (x + 1.3, 204), (x + 1.8, 338)], "#3A4046", .7)
    for y in (322, 262, 214): a.rect(x - 3.4, y, 6.8, 2.6, "#4C535A", .6)
    a.line([(x - 9, 218), (x, 212), (x + 9, 218)], 1.1, INK)
    a.poly([(x - 6, 204), (x - 9, 182), (x + 9, 182), (x + 6, 204)], "#D9E2DF", .9); a.line([(x, 182), (x, 204)], .5)
    a.poly([(x - 11, 182), (x, 170), (x + 11, 182)], "#3A4046"); a.oval(x, 168, 2, 2, BRASS, .6)


def stone(a):
    a.paint([(470, 345), (522, 339), (530, 345), (510, 350), (474, 350)], INK, 80)
    a.poly([(474, 346), (476, 306), (481, 292), (492, 286), (503, 291), (508, 307), (511, 346)], "#ABA597", 1)
    a.paint([(497, 288), (503, 291), (508, 307), (511, 346), (498, 346)], INK, 44)
    a.oval(492, 309, 8, 8, None, .8); a.oval(492, 309, 3.4, 3.4, None, .6)
    for i in range(9): t = i / 9 * math.tau; a.line([(492 + math.cos(t) * 8.6, 309 + math.sin(t) * 8.6), (492 + math.cos(t) * 11.4, 309 + math.sin(t) * 11.4)], .7)
    a.line([(481, 328), (502, 327)], .6); a.line([(482, 333), (499, 332.4)], .6)
    a.paint([(474, 346), (475, 334), (482, 338), (490, 341), (511, 343), (511, 346)], "#6F8E4C", 130)


def sign(a):
    a.paint([(434, 347), (476, 342), (480, 347), (450, 351)], INK, 70)
    a.poly([(448, 348), (449, 208), (453, 208), (454, 348)], "#8A6B4A", .9)
    r = random.Random(12)
    for i in range(9):
        y, s, w = 212 + i * 9.4, (1 if i % 2 else -1), r.uniform(25, 36); t = r.uniform(-2, 2.4)
        p = [(451 - s * 4, y), (451 + s * w, y + t), (451 + s * (w + 5), y + t + 3.6), (451 + s * w, y + t + 7), (451 - s * 4, y + 7)]
        a.poly(p, r.choice(["#D9C49A", "#CDB487", "#E2D2AE"]), .7, over=0)
        a.line([(451 + s * 6, y + 3.6), (451 + s * (w - 5), y + t + 3.4)], .7, "#5B4B36", .6, 200)


def bench(a):
    a.paint([(530, 352), (596, 347), (602, 352), (590, 356), (534, 356)], INK, 70)
    for x in (538, 588): a.poly([(x, 354), (x, 322), (x + 4, 322), (x + 4, 354)], WOOD, .7)
    for y in (322, 329): a.rect(533, y, 64, 4.4, "#A17B52", .7)
    a.poly([(531, 340), (599, 340), (602, 345), (528, 345)], "#B48C60", .8)


def stall(a):
    b = 330
    a.paint([(604, b), (700, b - 6), (704, b + 2), (690, b + 6), (606, b + 6)], INK, 60)
    for x in (610, 690): a.poly([(x, b), (x, 250), (x + 3, 250), (x + 3, b)], WOOD, .7)
    a.rect(606, 296, 92, 7, "#A17B52"); a.rect(610, 303, 84, b - 303, "#8F6E4B", .7)
    for i in range(1, 7): a.line([(610 + i * 12, 303), (610 + i * 12, b)], .5)
    r = random.Random(3)
    for cx, col in ((612, "#C5543D"), (640, "#D99A3B"), (668, "#7F9E4E")):
        a.poly([(cx, 296), (cx + 2, 287), (cx + 24, 287), (cx + 26, 296)], "#C9A676", .7)
        for i in range(6): a.oval(cx + 5 + i * 3.4, 286 - (i % 2) * 2.6, 2.7, 2.7, col, .5)
    n = 8
    for i in range(n):
        x0, x1, t0, t1 = 598 + i * 13.4, 598 + (i + 1) * 13.4, 608 + i * 11.2, 608 + (i + 1) * 11.2
        a.poly([(t0, 238), (t1, 238), (x1, 258), ((x0 + x1) / 2, 264), (x0, 258)], RED if i % 2 else "#F2E9D4", .7, over=0)


def meadow(a):
    r = random.Random(6)
    top = [(x, 292 + 7 * math.sin(x / 90) + 4 * math.sin(x / 37 + 1)) for x in range(-6, CW + 12, 6)]
    a.poly([*top, (CW + 6, CH + 6), (-6, CH + 6)], "#8DB05A", 0); a.line(top, .7)
    for i in range(900):
        y = 298 + (r.random() ** .7) * 98; x = r.uniform(0, CW); h = (y - 280) * r.uniform(.05, .12) + 2
        a.line([(x, y), (x + r.uniform(-1.5, 1.5), y - h)], .5, r.choice(["#5F8A3C", "#74A04A", "#A8C872"]), .1, 220)
    for i in range(170):
        y = 300 + r.random() * 92; x = r.uniform(0, CW); s = .7 + (y - 296) / 60
        c = r.choice(["#F6EFD8", "#E8B84A", "#D9674E", "#B58BC2", "#F6EFD8"])
        a.line([(x, y), (x, y + 5 * s)], .5, "#5F8A3C", .1)
        for k in range(5): t = k / 5 * math.tau; a.oval(x + math.cos(t) * 1.5 * s, y + math.sin(t) * 1.2 * s, 1.1 * s, .9 * s, c, 0)
        a.oval(x, y, .8 * s, .7 * s, BRASS, 0)


def person(a, x, b, s, coat, hair, skin, item, hat=None):
    k = s
    a.paint([(x - 9 * k, b), (x + 11 * k, b - 2), (x + 12 * k, b + 1.5), (x - 7 * k, b + 2.5)], INK, 70)
    for sx in (-2.6, 2.6): a.poly([(x + sx * k - 1.7 * k, b), (x + sx * k - 1.5 * k, b - 11 * k), (x + sx * k + 1.5 * k, b - 11 * k), (x + sx * k + 1.7 * k, b)], "#4B4540", .5, over=0)
    a.poly([(x - 6.6 * k, b - 7 * k), (x - 4.6 * k, b - 26 * k), (x + 4.6 * k, b - 26 * k), (x + 6.6 * k, b - 7 * k)], coat, .7, over=0)
    a.oval(x, b - 31.5 * k, 4.6 * k, 5.2 * k, skin, .7)
    a.poly([(x - 4.8 * k, b - 31 * k), (x - 4.4 * k, b - 36 * k), (x, b - 37.6 * k), (x + 4.4 * k, b - 36 * k), (x + 4.8 * k, b - 31 * k), (x + 2.6 * k, b - 34.4 * k), (x - 2.6 * k, b - 34.4 * k)], hair, .5, over=0)
    if hat: a.poly([(x - 7 * k, b - 35.4 * k), (x - 3.6 * k, b - 36 * k), (x - 3 * k, b - 41 * k), (x + 3 * k, b - 41 * k), (x + 3.6 * k, b - 36 * k), (x + 7 * k, b - 35.4 * k)], hat, .6, over=0)
    a.oval(x - 1.6 * k, b - 31.4 * k, .5 * k, .6 * k, INK, 0); a.oval(x + 1.6 * k, b - 31.4 * k, .5 * k, .6 * k, INK, 0); a.line([(x - 1.4 * k, b - 28.9 * k), (x, b - 28.3 * k), (x + 1.4 * k, b - 28.9 * k)], .5, amp=0)
    hx, hy = x + 8 * k, b - 17 * k
    a.poly([(x + 4 * k, b - 24 * k), (hx, hy - 1 * k), (hx - 1.4 * k, hy + 2 * k), (x + 4 * k, b - 19 * k)], coat, .6, over=0)
    if item == "chair":
        a.poly([(hx - 1 * k, hy + 6 * k), (hx - 1 * k, hy - 12 * k), (hx + 1 * k, hy - 12 * k), (hx + 1 * k, hy + 6 * k)], WOOD, .5, over=0); a.rect(hx, hy - 4 * k, 9 * k, 2 * k, "#A17B52", .5); a.line([(hx + 8 * k, hy - 2 * k), (hx + 8 * k, hy + 6 * k)], 1.2 * k, WOOD)
    elif item == "bread": a.oval(hx + 3 * k, hy, 6 * k, 3 * k, "#C98F4E", .7); a.line([(hx, hy - 1 * k), (hx + 1.4 * k, hy + 1 * k)], .5); a.line([(hx + 3 * k, hy - 1.4 * k), (hx + 4.4 * k, hy + 1 * k)], .5)
    elif item == "lamp": a.line([(hx, hy), (hx + 2 * k, hy + 3 * k)], .7); a.poly([(hx - 1 * k, hy + 3 * k), (hx + 5 * k, hy + 3 * k), (hx + 4.4 * k, hy + 11 * k), (hx - .4 * k, hy + 11 * k)], LIGHT, .7, over=0); a.lights.append([round(hx - 1 * k, 1), round(hy + 3 * k, 1), round(6 * k, 1), round(8 * k, 1)])
    elif item == "pot": a.poly([(hx - 1 * k, hy - 3 * k), (hx + 11 * k, hy - 3 * k), (hx + 9.6 * k, hy + 4 * k), (hx + .4 * k, hy + 4 * k)], "#6A7078", .7, over=0); a.oval(hx + 5 * k, hy - 3 * k, 6 * k, 1.5 * k, "#C97A3E", .6)
    elif item == "cup": a.rect(hx, hy - 4 * k, 5 * k, 5 * k, "#F6F1E2", .6); a.oval(hx + 6 * k, hy - 1.6 * k, 1.5 * k, 1.5 * k, None, .5)
    elif item == "flag": a.line([(hx, hy + 9 * k), (hx, hy - 22 * k)], .9, WOOD); a.poly([(hx, hy - 22 * k), (hx + 14 * k, hy - 19 * k), (hx, hy - 13 * k)], BRASS, .6, over=0)
    elif item == "book": a.poly([(hx - 1 * k, hy - 4 * k), (hx + 8 * k, hy - 5 * k), (hx + 8.6 * k, hy + 3 * k), (hx - .4 * k, hy + 4 * k)], BLUE, .6, over=0)


def people(a):
    r = random.Random(17)
    coats = ["#A65A3E", "#3F6C8C", "#7C9A4E", "#B98A3A", "#75588C", "#4A5560", "#C46F5A", "#5F8F86", "#8A6B4A", "#D9C49A"]
    items = ["chair", "bread", "lamp", "chair", "pot", "cup", "flag", "chair", "book", "lamp", "bread", "chair", "cup", "chair", "pot"]
    spots = [(286, 318), (330, 326), (398, 316), (420, 332), (560, 318), (584, 326), (640, 344), (672, 352), (306, 352), (346, 362), (404, 362), (440, 372), (520, 372), (612, 372), (570, 382)]
    for i, (x, b) in enumerate(spots):
        child = i in (4, 9, 12)
        person(a, x, b, (.82 + (b - 316) / 130) * (.72 if child else 1), coats[i % len(coats)], r.choice(["#3E3028", "#7A5230", "#B9B3A8", "#C99A4E", "#8E4A2E"]), r.choice(["#E8C3A0", "#C98F66", "#8D5B3E", "#F0D2B4"]), items[i], r.choice([None, None, "#5A4632", "#B8432F"]))


def dog(a, pose):
    """Inch. Drawn at the origin, 44 x 26, feet at y=24."""
    c, c2, m = "#A98B66", "#8C7050", "#EDE6D8"
    a.paint([(3, 23), (41, 23), (39, 25.6), (6, 25.6)], INK, 70)
    up = pose == 2; puff = .9 if pose == 1 else 0
    a.poly(smooth([(3, 22), (.6, 19), (2, 16.6), (5, 18)], 4), c2, .6, over=0)
    a.poly(smooth([(4, 24), (5, 15 - puff), (12, 10.4 - puff), (21, 11 - puff), (28, 14), (31, 24)], 5), c, .8, over=0)
    a.poly(smooth([(6, 24), (8, 18), (14, 17), (17, 24)], 4), c2, .6, over=0)
    a.poly([(26, 24), (28, 21), (38, 21.6), (39, 24)], c, .6, over=0)
    hx, hy = (33, 8.6) if up else (34, 17.4)
    if up: a.poly([(26, 15), (30, 9), (36, 13), (33, 23), (27, 22)], c, .6, over=0)
    a.poly(smooth([(hx - 6, hy + 2), (hx - 4, hy - 4), (hx + 1, hy - 4.6), (hx + 4, hy - 1), (hx + 9, hy + .6), (hx + 9, hy + 3.8), (hx + 1, hy + 5)], 5), c, .8, over=0)
    a.poly(smooth([(hx + 3.4, hy + .6), (hx + 9, hy + .8), (hx + 9, hy + 3.8), (hx + 3, hy + 4.6)], 4), m, .4, over=0)
    a.poly(smooth([(hx - 4, hy - 3.6), (hx - 1, hy - 3), (hx - 1.6, hy + 4), (hx - 5, hy + 4.6), (hx - 6, hy + 1)], 4), c2, .7, over=0)
    a.oval(hx + 9, hy + 1.2, 1.2, 1, INK, 0)
    if up: a.oval(hx + 2, hy - 1, .8, .9, INK, 0); a.line([(hx + .6, hy - 2.6), (hx + 2.8, hy - 2.8)], .4)
    else: a.line([(hx + .8, hy - .4), (hx + 2, hy + .2), (hx + 3.2, hy - .3)], .6, amp=0)


SCENE = [  # name, box, how much it moves, drawn by
    ("hills", (0, 150, CW, 175), .12, hills), ("city", (146, 0, 558, 294), .28, city), ("tree", (180, 150, 104, 146), .5, tree), ("shop", (244, 108, 132, 188), .55, shop), ("inn", (362, 100, 200, 194), .55, inn), ("smithy", (546, 116, 158, 176), .55, smithy),
    ("ground", (0, 284, CW, 112), .7, ground), ("meadow", (0, 276, CW, 120), .7, meadow), ("sign", (406, 200, 90, 154), .9, sign), ("stone", (462, 280, 74, 74), .9, stone), ("bench", (524, 314, 82, 46), .92, bench), ("stall", (592, 230, 112, 108), .85, stall), ("people", (268, 262, 436, 126), .95, people), ("lamp", (350, 162, 32, 188), 1, lamp)]

SHIFT = {"sign": 104, "stone": 22, "bench": -112}


def title():
    items, total = [], 0
    for name, box, depth, draw in SCENE:
        lights = []
        dx = SHIFT.get(name, 0)
        for colour in (False, True):
            a = Art(*box, colour); draw(a); lights = a.lights
            save(a.done().quantize(200, method=Image.Quantize.FASTOCTREE, dither=0), f"title/{name}_{'colour' if colour else 'line'}", BLUR)
        items.append({"name": name, "box": (box[0] + dx, *box[1:]), "depth": depth, "lights": lights})
    for colour in (False, True):
        strip = Image.new("RGBA", (44 * 3 * 3, 27 * 3))
        for p in range(3):
            a = Art(0, 0, 44, 27, colour, 5); dog(a, p); strip.paste(a.done(), (p * 132, 0))
        save(strip, f"title/inch_{'colour' if colour else 'line'}", BLUR)
    (OUT / "title").mkdir(exist_ok=True); (OUT / "title/scene.json").write_text(json.dumps(items))
    h, w = 396, 300
    y, x = np.mgrid[0:h, 0:w]
    edge = 70 + noise(w, h, 60, 3) * 46 + noise(w, h, 14, 4) * 24 + noise(w, h, 4, 5) * 10
    al = np.clip((x - edge) / 5, 0, 1)
    body = paper(w, h, "#F4F0E6", 77)
    g = (np.maximum((x % 12 < 1) | (y % 12 < 1), 0) * .28)[..., None]; body = body * (1 - g) + np.array(rgb(BLUE)) * g
    rim = (np.clip(1 - np.abs(x - edge - 4) / 3, 0, 1) * .5)[..., None]; body = body * (1 - rim) + np.array(rgb(BLUE)) * rim
    save(Image.fromarray(np.dstack([body, al * 255]).astype(np.uint8), "RGBA"), "title/unfinishing", BLUR)
    logo()


def logo():
    """WORLDKEEPERS on two lines, still with its construction lines. 156 x 66 units, 4 pixels each."""
    k = 4 * 3
    im = Image.new("RGBA", (156 * k, 66 * k), (*rgb(BLUE), 0)); d = ImageDraw.Draw(im)
    def rule(x0, y0, x1, y1, a, w=.4): d.line([(x0 * k, y0 * k), (x1 * k, y1 * k)], fill=(*rgb(BLUE), a), width=round(w * k))
    rows = [("WORLD", 6, 25, 1.0), ("KEEPERS", 37, 22, 1.0)]
    for text, top, cap, _ in rows:
        for y in (top, top + cap / 2, top + cap): rule(0, y, 156, y, 150 if y != top + cap / 2 else 70)
        ws = [strokes(c)[0] for c in text]; sc = cap / 10
        gap = (146 - sum(ws) * sc) / (len(text) - 1) if len(text) > 5 else 6.4; x = 5
        for c, w in zip(text, ws):
            for v in (x, x + w * sc): rule(v, top - 5, v, top + cap + 5, 90, .3)
            for width, col in ((6.4, INK), (3.9, "#F7F1E1")):
                for p in strokes(c)[1]: draw_stroke(d, [((x + a * sc) * k, (top + b * sc) * k) for a, b in p], width * k, (*rgb(col), 255))
            for p in strokes(c)[1]: draw_stroke(d, [((x + a * sc + .1) * k, (top + b * sc + .55) * k) for a, b in p], 2.3 * k, (*rgb(BRASS), 255))
            x += w * sc + gap
        if len(text) == 5:
            rule(x + 2, top + 3, x + 2, top + cap - 3, 200, .5); rule(x, top + 3, x + 4, top + 3, 200, .5); rule(x, top + cap - 3, x + 4, top + cap - 3, 200, .5)
    save(im.resize((156 * 4, 66 * 4), Image.LANCZOS), "title/logo", BLUR)


def look():
    """Both states side by side in build/look/title.png"""
    P = OUT / "title"; pic = Image.new("RGB", (CW * 2, CH * 4), PAPER)
    for row, (sky, mode, skip) in enumerate(((PAPER, "line", {"meadow", "people"}), ("#BFD6E0", "colour", {"meadow", "people"}), ("#CFE3E6", "colour", {"ground", "city", "tree", "shop", "inn", "smithy", "sign", "bench", "stall", "people", "lamp"}), ("#C9DCE0", "colour", {"meadow"}))):
        im = Image.new("RGBA", (CW * 2, CH * 2), (*rgb(sky), 255))
        for name, (x, y, w, h), _, _ in SCENE:
            x += SHIFT.get(name, 0)
            if name not in skip:
                e = Image.open(P / f"{name}_{mode}.png").convert("RGBA").resize((w * 2, h * 2), Image.LANCZOS); im.alpha_composite(e, (x * 2, y * 2))
        dg = Image.open(P / f"inch_{mode}.png").convert("RGBA").resize((44 * 6, 54)); im.alpha_composite(dg, (300 * 2, 700 - 60)); im.alpha_composite(Image.open(P / "logo.png").resize((312, 132)), (20, 20))
        pic.paste(im.convert("RGB").resize((CW, CH), Image.LANCZOS), (row % 2 * CW, row // 2 * CH))
    out = OUT.parents[6] / "build/look"; out.mkdir(parents=True, exist_ok=True); pic.crop((0, 0, CW * 2, CH * 2)).save(out / "title.png")


if __name__ == "__main__":
    what = sys.argv[1:] or ["ui", "title"]
    for w in what: globals()[w]()
