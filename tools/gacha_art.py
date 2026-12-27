"""gacha_art.py   the picture all parts of the capsule show are cut out of (client/economy/gacha/Stage.java): shell, brass, enamel, glass, and the small flat capsule of the menu. Light grey parts get their color in the game."""
from pathlib import Path
import numpy as np
from PIL import Image
R = np.random.default_rng(7)
A = np.zeros((64, 64, 4), np.uint8)


def put(x, y, v, alpha=None):
    """v: height by width, or that by 3, 0 to 1."""
    v = np.asarray(v, float); v = np.repeat(v[..., None], 3, 2) if v.ndim == 2 else v; h, w = v.shape[:2]
    A[y:y + h, x:x + w, :3] = np.clip(v * 255, 0, 255); A[y:y + h, x:x + w, 3] = 255 if alpha is None else np.clip(np.asarray(alpha) * 255, 0, 255)


def grain(h, w, k): return R.normal(0, k, (h, w)).round(2)


# shell, 32 around and 16 from the pole to the seam: a star on two sides, scratches, a darker rim
s = .93 + grain(16, 32, .012); s[:2] += .05; s[13:] -= .07; s[15] -= .12
star = ['...#...', '...#...', '#######', '.#####.', '..###..', '.##.##.', '.#...#.']
for u in (5, 21):
    for j, row in enumerate(star):
        for i, c in enumerate(row):
            if c == '#': s[5 + j, u + i] = 1.12 if j < 3 else 1.04
for _ in range(7):
    x, y, n = R.integers(0, 28), R.integers(2, 13), R.integers(2, 5)
    for k in range(n): s[min(14, y + k // 2), (x + k) % 32] -= .06
put(0, 0, s)
put(32, 0, .62 + grain(16, 32, .015) - np.linspace(.12, 0, 16)[:, None])  # the inside
brass = np.array([.88, .69, .33])
b = np.ones((8, 32)) * np.array([1.18, 1.32, 1.08, .98, .92, .86, .74, .58])[:, None] + grain(8, 32, .03); b[2:6, ::8] *= .7; b[2, ::8] *= 1.5
put(0, 16, np.clip(b[..., None] * brass, 0, 1))
p = .95 + grain(16, 16, .012); p[0] += .05; p[:, 0] += .03; p[15] -= .12; p[:, 15] -= .08
for y, x in ((2, 2), (2, 13), (13, 2), (13, 13)): p[y, x] = 1.0; p[y + 1, x] = .68
put(32, 16, p); put(48, 16, .95 + grain(16, 16, .018))
g = np.zeros((16, 16))
for y in range(16):
    for x in range(16):
        if (x + y) % 16 in (3, 4, 5, 8): g[y, x] = .8 if (x + y) % 16 != 8 else .45
put(0, 32, np.ones((16, 16)), g)
put(16, 32, np.ones((16, 16)))  # plain white
# the capsule of the menu, 16 by 16: outline and lower half, and the upper half that gets the color
cap = np.zeros((16, 16)); low = np.zeros((16, 16, 3)); top = np.zeros((16, 16)); ink = np.array([.17, .165, .157]); ta = np.zeros((16, 16))
for y in range(16):
    for x in range(16):
        d = np.hypot(x - 7.5, (y - 7.5) * .95)
        if d < 7.6:
            cap[y, x] = 1; low[y, x] = ink if d > 6.6 or y in (7, 9) else brass if y == 8 else np.array([.98, .95, .88]) * (1 if x < 10 else .86)
            if d <= 6.6 and y < 7: ta[y, x] = 1; top[y, x] = 1.0 if x < 9 else .84; top[y, x] = 1.35 if (x, y) in ((4, 4), (5, 3), (4, 5)) else top[y, x]
put(0, 48, low, cap); put(16, 48, np.clip(top, 0, 1), ta)
out = Path(__file__).resolve().parent.parent / 'src/client/resources/assets/worldkeepers/textures/gacha/parts.png'; out.parent.mkdir(parents=True, exist_ok=True)
Image.fromarray(A).save(out); print(out, A.shape)
