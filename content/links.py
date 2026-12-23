"""Everything that names two worlds: twelve quests, seven travellers, and visitors who turn up because of what was decided elsewhere."""
from wk import *

block('hung_evening', 'A Hung Evening', 'cloth', ['#2a3560', '#4a5a9a', '#f4d58a'], hard=-1, light=5, drops=None, text='It is nine o’clock in here, and nowhere else.')
block('kept_flame', 'Kept Flame', 'lamp', ['#ffb347', '#ff5a1a', '#fff1c4'], hard=-1, light=13, glow=True, drops=None, text='It leans toward whoever is asleep.')
block('white_leaves', 'White Leaves', 'leaves', ['#ffffff', '#e8ecf0', '#d0d8e2'], drops=None)

item('name_roll', 'Two Hundred and Thirty-Six Names', 'letter', ['#f4ecd8', '#5a5a68', '#d9b25a'], 'Copied by hand. The writing gets smaller toward the end, to fit everybody in.', kind='letter', stack=1)
item('marls_sight', 'What Marl Saw Last', 'ticket', ['#f1e8d0', '#7a5a3a', '#6f8f5a'], 'A town from very high up. A gate, a tree, a great many stairs. Drawn by a worm.', kind='letter', stack=1)
item('left_mitten', 'The Left Mitten', 'cloth', ['#e8843a', '#b9541a'], 'The label says: not mine.', kind='curio', stack=1)
item('stamp_book', 'Tansy’s Second Book', 'book', ['#c94f5a', '#f4ecd8', '#4a6a98'], 'Every stamp twice. This is the book with the smudged ones. She says you can have it.', kind='curio', stack=1)

accessory('dawnecho', 'Dawnecho', 'charm', ['#ffb347', '#3a4a7c', '#fff1c4'], effect='vanilla:speed', text='A bowstring of Dreamweave on a ring of Embersteel. Wear it, and you walk a little faster.', slot='ring')
recipe('dawnecho', 1, 'buried_sun:embersteel*4', 'sleeping_kingdom:dreamweave*2', at='forge')

import links_builds, links_people
