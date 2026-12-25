#!/usr/bin/env python3
"""Draws the pictures of the Enchanting Table's menu, one pixel of the picture is one pixel of the menu. python3 tools/gui_enchant.py"""
import json
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/client/resources/assets/worldkeepers/textures/gui/sprites/enchanting"


def save(a, name, border=0):
    p = OUT / f"{name}.png"; p.parent.mkdir(parents=True, exist_ok=True)
    img = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA"); img.save(p, optimize=True)
    if border: p.with_name(p.name + ".mcmeta").write_text(json.dumps({"gui": {"scaling": {"type": "nine_slice", "width": img.width, "height": img.height, "border": border}}}) + "\n")


def bevel(a, light, dark, at=0):
    h, w = a.shape[:2]; e = at
    a[e, e:w - e - 1, :3] = light; a[e:h - e - 1, e, :3] = light
    a[h - e - 1, e + 1:w - e, :3] = dark; a[e + 1:h - e, w - e - 1, :3] = dark
    return a


def rows():
    """The option of the game's own table in two more states: under the mouse and chosen. The game's own one for the mouse is purple."""
    for name, base, light, dark in (("row_over", (186, 170, 136), (255, 241, 206), (104, 94, 72)), ("row_on", (222, 170, 66), (255, 232, 140), (122, 83, 18))):
        a = np.empty((19, 32, 4)); a[..., :3] = base; a[..., 3] = 255; bevel(a, light, dark)
        a[0, -1, :3] = a[-1, 0, :3] = base
        save(a, name, 1)


def orb():
    for name, ring, mid, core, rim in (("orb", (214, 255, 74), (132, 222, 40), (240, 255, 190), (30, 58, 8)), ("orb_off", (122, 66, 58), (84, 40, 42), (150, 92, 80), (32, 12, 16))):
        a = np.zeros((13, 13, 4))
        for y in range(13):
            for x in range(13):
                d = np.hypot(x - 6, y - 6)
                if d < 6.4: a[y, x] = (*(rim if d > 5.3 else ring if d > 3.9 else mid if d > 1.5 else core), 255)
        a[3, 4:6, :3] = a[4, 3:5, :3] = [min(255, c + 40) for c in ring]
        save(a, name)


INKS = dict(k="#1E1A16", w="#FFFFFF", l="#C9D3DE", g="#8A93A6", b="#8A5A30", o="#C98A4B", r="#E5423C", d="#9C1F2B", p="#FF9C94", y="#FFE45C", a="#F59A23", G="#6FE04A", D="#2F8F3A", c="#7FE8FF", B="#3C8FE0", v="#9BE08A", V="#3F9A4A", m="#F6C9A0")
ICONS = dict(
    sword=".......kkk ......klwk .....klwlk ....klwlk. kk.klwlk.. kokwlk.... .koklk.... ..kok..... .kbkok.... kbk.kk....",
    hammer="...kkkkk.. ..kllllgk. ..klggggk. ..klggggk. ..kkkokkk. ...kok.... ..kok..... .kok...... kok....... kk........",
    shot="......kkkk .....krwwk ......kwwk ....kokrk. ...kok.k.. .kkok..... klkk...... kllk...... .kllk..... ..kk......",
    magic="....kk.... ....yk.... ...kyyk... kkkyyykkk. kyyywyyyyk .kyywwyyk. ..kyyyyk.. .kyykkyyk. .kyk..kyk. .kk....kk.",
    helper="...kkkk... ..kccwck.. ..kckckck. ..kccccck. ..kcccck.. .kccccccck kckccccckk kk.kcck.k. ...kk.kk.. ..........",
    shield="kkkkkkkkk. klllkgggk. klBBkBBgk. klBBkBBgk. kkkkkkkkk. klBBkBBgk. klBBkBBgk. .kllkggk.. ..klkgk... ...kkk....",
    boot=".kkkkk.... .koook.... .koobk.... .koobk.... .koobkkk.. .koooooook .kooooobbk .kbbbbbbbk .kkkkkkkkk ..........",
    fire="....k..... ...kak.... ...kaak.k. .k.kaakkak kakaaaaaak kaaayyaaak kaayyyyaak kaayywyaak .kaywwyak. ..kkkkkk..",
    frost="....kk.... .kk.ck.kk. .kckckckk. ..kccccck. kkkcwwckkk kcccwwccck ..kccccck. .kckckckk. .kk.ck.kk. ....kk....",
    bolt=".....kkkk. ....kyyk.. ...kyyk... ..kyyk.... .kyyykkk.. .kkyywyk.. ...kywk... ..kyyk.... ..kyk..... ..kk......",
    poison="....kk.... ....kk.... ...kGGk... ...kGGk... ..kGGGGk.. .kGwGGGDk. .kGwGGGDk. .kGGGGDDk. ..kGDDDk.. ...kkkk...",
    heart=".kkk..kkk. krrrkkrrrk krpprrrrrk krprrrrrdk krrrrrrrdk .krrrrrdk. ..krrrdk.. ...krdk... ....kk.... ..........",
    loot="...kkkk... ..kcwcck.. .kcwccBBk. kcwcccBBBk kkkkkkkkkk kccccBBBBk .kccccBBk. ..kcccBk.. ...kcBk... ....kk....",
    experience="...kkkk... ..kGGGGk.. .kGyyyyGk. kGyywwyyGk kGywwwwyGk kGywwwwyGk kGyywwyyGk .kGyyyyGk. ..kGGGGk.. ...kkkk...",
    tool="..kkkkk... .kccccckk. ..kkkkcock .....kocck ....kokkck ...kok.kck ..kok..kck .kok....k. kok....... kk........",
    fish="......kkk. .....kl.lk .......klk .......klk ..k....klk .klk...klk kllk...klk .klkk.klk. ..klllgk.. ...kkkk...",
    eye=".......... ...kkkk... ..kwwwwk.. .kwwBBwwk. kwwBkkBwwk kwwBkwBwwk .kwwBBwwk. ..kwwwwk.. ...kkkk... ..........",
    food=".....kkkk. ....koook. ...kooobk. ...kooobk. ..koooobk. ..kbbbbk.. .kwkkkk... kwwk...... kwwk...... .kk.......",
    books="kkkkkkkk krBGyrBk krBGyrBk kkkkkkkk kyGrBGyk kyGrBGyk kkkkkkkk kookkook",
    size="....kk.... ...kvvk... ..kvvvvk.. .kvvvvvvk. .kkkvvkkk. .kkkVVkkk. .kVVVVVVk. ..kVVVVk.. ...kVVk... ....kk....",
)


def icons():
    for name, rows in ICONS.items():
        rows = rows.split(); a = np.zeros((len(rows), len(rows), 4))
        assert {len(r) for r in rows} == {len(rows)}, (name, [len(r) for r in rows])
        for y, r in enumerate(rows):
            for x, c in enumerate(r):
                if c != ".": a[y, x] = (*(int(INKS[c][i:i + 2], 16) for i in (1, 3, 5)), 255)
        save(a, f"icon/{name}")


rows(); orb(); icons()
