from wk import *


@build('wayside_post', size=(9, 8, 9), front='south')
def wayside_post(g):
    """Where the roads of all worlds would meet, if somebody had drawn it. Eleven arms."""
    for x, z in ((4, 4), (3, 4), (5, 4), (4, 3), (4, 5), (3, 5), (5, 3), (6, 4), (4, 6)): g.set(x, 0, z, 'dirt_path')
    for y in range(1, 6): g.set(4, y, 4, 'oak_fence')
    g.set(4, 6, 4, 'lantern')
    for i in range(11):
        x, z, face = ((4, 5, 'south'), (5, 4, 'east'), (4, 3, 'north'), (3, 4, 'west'))[i % 4]
        g.set(x, 5 - i // 4, z, f'oak_wall_sign[facing={face}]')
    g.set(1, 1, 3, 'oak_log[axis=z]'); g.set(1, 1, 4, 'oak_log[axis=z]'); g.set(3, 1, 1, 'oak_log[axis=x]')
    g.set(2, 1, 2, 'campfire'); g.set(7, 1, 2, 'barrel')
    g.mark('chest:traveller', 7, 1, 3); g.mark('sign:Eleven arms, eleven names. Ten are worlds. The last one says LUNCH.', 4, 1, 7)


repeat('wayside_post', every=22, chance=.55)
