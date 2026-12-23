"""Small repairs laid over finished plans: patch(cur, {build: {block: 'x,y,z x,y,z:x,y,z ...'}}), relative to the base cell. 'lamps': 'x,y,z,how ...' hangs or places a light:
h<n> under n chains, n e s w on an arm at that wall, p on a post of its own, f on the floor."""
from grid import solid


def lamps(g, base, cells, lamp='lantern', arm='dark_oak_fence'):
    for q in cells.split():
        x, y, z, how = q.split(','); x, y, z = (int(v) + b for v, b in zip((x, y, z), base))
        if how[0] == 'h':
            n = int(how[1:]); up = next((k for k in range(2, 14) if not g.free(x, y + k, z)), 0)
            if up > n + 2: g.set(x, y + up - 1 - n, z, lamp + '[hanging=true]'); [g.set(x, y + up - k, z, 'chain[axis=y]') for k in range(1, n + 1)]
        elif how == 'f': g.soft(x, y, z, lamp)
        elif how == 'p': g.free(x, y + 3, z) and (g.box(x, y, z, x, y + 2, z, arm), g.set(x, y + 3, z, lamp))
        elif g.free(x, y + 3, z) and g.free(x, y + 4, z): g.set(x, y + 4, z, arm); g.set(x, y + 3, z, lamp + '[hanging=true]')


def patch(cur, table):
    for name, parts in table.items():
        key = f'{cur.ns}:{name}'; draw, size, base, *rest = cur.draw[key]
        def both(g, draw=draw, parts=parts):
            draw(g); b = g.base
            for block, cells in parts.items():
                if block.startswith('lamps'): lamps(g, b, cells, *block.split()[1:]); continue
                for q in cells.split():
                    p = [[int(v) + w for v, w in zip(c.split(','), b)] for c in q.split(':')]; g.box(*p[0], *p[-1], block)
        cur.draw[key] = (both, size, base, *rest)
