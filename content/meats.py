"""Raw meat, cooked meat and dishes of the worlds 2 to 11. What there is stands in every <ns>_extra.py, here is how it gets its picture.
The cutting board: src/main/resources/data/worldkeepers/recipe/meat. The groups of meat: data/{minecraft,c,farmersdelight}/tags/item."""
import paint, wk
from wk import food, recipe


def picture(colors, rows):
    """Like Minecraft's own food: few tones, and an outline in a darker tone of what it surrounds. Digits are tones of the first color, dark to light, a-f of the second, A-F, u-z, U-Z of the next."""
    rows = rows.split('|')

    def draw(a, *_):
        ramps = [paint.ramp(c) for c in colors]; x0, y0 = (16 - max(map(len, rows))) // 2, (16 - len(rows)) // 2
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                for ramp, tones in zip(ramps, ('012345', 'abcdef', 'ABCDEF', 'uvwxyz', 'UVWXYZ')):
                    if ch in tones: a.rgb[y0 + y, x0 + x], a.a[y0 + y, x0 + x] = ramp[tones.index(ch)], 255
        full, was = a.a > 0, a.rgb.copy()
        for y in range(16):
            for x in range(16):
                near = [(was[y + d, x + e], d + e) for d, e in ((1, 0), (0, 1), (-1, 0), (0, -1)) if 0 <= y + d < 16 and 0 <= x + e < 16 and full[y + d, x + e]]
                if near and not full[y, x]: a.rgb[y, x], a.a[y, x] = sum(c for c, _ in near) / len(near) * (.5 if all(d > 0 for _, d in near) else .3) * (1, .86, .86), 255
        a.bare[:] = True  # no second outline
    return draw


def meat(id, name, hunger, sat, colors, rows, effects=(), text='', of=None):
    """of: the raw one it is cooked from, in furnace, smoker and campfire."""
    paint.DRAW[id] = picture(colors, rows); wk.ITEMS.add(id)
    food(id, name, id, colors, hunger, sat, list(effects), text)
    if of: recipe(id, 1, of, at='cook')


def dish(id, name, hunger, sat, colors, rows, effect, text, parts):
    meat(id, name, hunger, sat, colors, rows, [effect], text); recipe(id, 1, *parts, at='cook')
