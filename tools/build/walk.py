"""walk.py <dir> x,y,z name=x,y,z...: can a player walk and jump from the start to each place?"""
import json, sys
import numpy as np
from collections import deque
from pathlib import Path
d = Path(sys.argv[1]); j = json.loads((d / 'build.json').read_text()); (ox, oy, oz), (nx, ny, nz) = j['origin'], j['size']
SOFT = ('air', 'light[', 'candle', 'vine', 'short_grass', 'tulip', 'cornflower', 'bluet', 'daisy', 'allium', '_door[', 'lightning', 'rose', 'water')
soft = np.array([any(k in p for k in SOFT) and '_trapdoor' not in p for p in j['palette']]); wet = np.array(['water' in p for p in j['palette']])
a = np.fromfile(d / 'build.bin', '<u2').reshape(ny, nz, nx); free, water = soft[a], wet[a]
T = lambda s: tuple(int(v) for v in s.split(','))
def ok(x, y, z):
    X, Y, Z = x - ox, y - oy, z - oz
    return 0 <= X < nx and 0 < Y < ny - 2 and 0 <= Z < nz and free[Y, Z, X] and free[Y + 1, Z, X] and (not free[Y - 1, Z, X] or water[Y - 1, Z, X] or water[Y, Z, X])
start = T(sys.argv[2]); start = next((start[0], y, start[2]) for y in range(start[1] + 3, start[1] - 4, -1) if ok(start[0], y, start[2])); seen = {start}; q = deque([start])
while q:
    x, y, z = q.popleft()
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for dy in (1, 0, -1, -2, -3):
            p = (x + dx, y + dy, z + dz)
            if p in seen or not ok(*p): continue
            if dy == 1 and not free[y + 2 - oy, z - oz, x - ox]: continue
            if dy < 0 and not all(free[y + k - oy, p[2] - oz, p[0] - ox] for k in range(dy, 2)): continue
            seen.add(p); q.append(p)
bad = 0
for s in sys.argv[3:]:
    n, p = s.split('='); x, y, z = T(p); hit = any((x + i, y + k, z + m) in seen for i in range(-1, 2) for k in range(-1, 2) for m in range(-1, 2)); bad += not hit; print('yes' if hit else 'NO ', n)
print(len(seen), 'places to stand'); sys.exit(bad > 0)
