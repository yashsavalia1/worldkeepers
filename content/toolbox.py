from wk import *

W = world('toolbox', 'The Toolbox', act=0)

PAPER = '#ede6d3'

# --- how an upgraded tool looks: like the world its newest upgrade is from. The tools themselves are the ordinary ones of the game, see gear/ToolSteps.java ---
def look(world, style, colors, look3=None):
    W.data['gear'].append(dict(kind='look', id=f'toolbox:{world}', world=world, style=style, look3=look3 or style, colors=list(colors), tools=[dict(type=k, item=f'toolbox:{world}_{k}', name=k) for k in ('pickaxe', 'axe', 'shovel', 'hoe')]))


look('firstmark', 'tack', ['#8d99a6', '#7a5a3a', '#c9a13c', '#dfe6ec'], 'steel')
look('museum', 'clock', ['#b08d4c', '#f4f1e8', '#3e5a4c', '#f6dfa0'])
look('workshop', 'tack', ['#c5d0d9', '#d9b77e', '#4f9be0', '#c99a3c'])
look('buried_sun', 'ember', ['#f26a1b', '#ffc24a', '#4b3a3a'])
look('last_migration', 'felt', ['#a8442f', '#b98b4e', '#ede6d3'])
look('sleeping_kingdom', 'dream', ['#7c8fd0', '#b7a3cf', '#f3d98b'])
look('bone_orchard', 'bone', ['#e6dcc3', '#b98a4b', '#9c4a2f'])
look('borrowed_moon', 'moon', ['#dfe3ee', '#5c6672', '#8fb7ff'])
look('seventh_expedition', 'plate', ['#c3c8cc', '#e8762c', '#2b2a2d'])
look('false_heaven', 'seraph', ['#f3ecdd', '#e7b84a', '#bfd7e6'])
look('empty_throne', 'state', ['#b79a5b', '#2f5a46', '#6b2a3a'])

block('ember_spark', 'Ember Spark', 'metal', ['#f26a1b', '#ffc24a'], shape='prop', hard=.1, light=13, tool=None, solid=False, drops=None, text='Left behind by a match. It lights the tunnel and burns nothing down.', model=[
    B((7, 0, 7), (2, 1, 2), '#4b3a3a'), B((7.2, 1, 7.2), (1.6, 1.8, 1.6), '#f26a1b', glow=True), B((7.6, 2.8, 7.6), (.8, 1.4, .8), '#ffc24a', glow=True)])

# --- things to wear. place: the kind of dungeon where every player finds it, in the last treasure chest of the first one they empty ---
def worn(id, name, slot, rarity, place, shape, colors, text):
    accessory(id, name, shape, colors, effect=id, text=text, slot=slot)
    W.data['gear'].append(dict(kind='artifact', id=f'toolbox:{id}', slot=slot, does=text, rarity=rarity, place=place))


worn('miners_ring', "Miner's Ring", 'ring', 'common', 'firstmark/fort', 'ring', ['#c99a3c', '#ff7a5a'],
     'You dig a fifth faster with any tool.')
worn('good_stone', 'Lucky Stone', 'charm', 'common', 'firstmark/cellar', 'stone', ['#9a9a92', '#f4f1e8'],
     'After ten seconds without a hit you get two extra hearts.')
worn('tool_belt', 'Tool Belt', 'belt', 'common', 'museum/stores', 'cord', ['#8a5a3a', '#c5d0d9'],
     'Hit a block and the right tool jumps from your bag into your hand.')
worn('lantern_belt', 'Lantern Belt', 'belt', 'fine', 'museum/lighthouse', 'lamp', ['#6a4028', '#ffc24a'],
     'You see in the dark, and enemies near you light up.')
worn('echo_locket', 'Echo Locket', 'amulet', 'fine', 'museum/gallery_88', 'charm', ['#b08d4c', '#f6dfa0'],
     'Every third hit strikes again a moment later, half as hard.')
worn('tack_ring', 'Tack Ring', 'ring', 'common', 'workshop/kiln', 'ring', ['#c5d0d9', '#4f9be0'],
     'You take a little less damage, and twice as much less while you stand still.')
worn('loose_spring', 'Jump Spring', 'charm', 'common', 'workshop/shelf', 'thread', ['#c5d0d9', '#8a8e98'],
     'You jump higher.')
worn('harness', 'Safety Harness', 'belt', 'fine', 'workshop/painting', 'cord', ['#a8442f', '#c5d0d9'],
     'You land softer, and the Grappling Rod reaches almost twice as far.')
worn('cinder_ring', 'Fire Ring', 'ring', 'fine', 'buried_sun/mines', 'ring', ['#4b3a3a', '#f26a1b'],
     'Your hits set enemies on fire, and burning enemies take more damage.')
worn('second_sunrise', 'Sunrise Amulet', 'amulet', 'legendary', 'buried_sun/library', 'charm', ['#ffc24a', '#f26a1b'],
     'A hit that would kill you heals you instead, once every seven minutes.')
worn('rime_ring', 'Ice Ring', 'ring', 'fine', 'buried_sun/kings_stair', 'ring', ['#bfe3f5', '#ffffff'],
     'Your hits slow enemies down, and slow enemies take more damage.')
worn('runners_ring', "Runner's Ring", 'ring', 'fine', 'last_migration/sheepfold', 'ring', ['#a8442f', '#ede6d3'],
     'You run faster and hit harder while you run.')
worn('lonely_ring', 'Lonely Ring', 'ring', 'fine', 'last_migration/sheepfold', 'ring', ['#8a8e98', '#bfd7e6'],
     'With no other player near you, you hit harder and take less damage.')
worn('climbers_belt', "Climber's Belt", 'belt', 'fine', 'last_migration/quarry', 'cord', ['#c8a868', '#a8442f'],
     'You walk up whole blocks, jump higher and land softer.')
worn('rubber_duck', 'Rubber Duck', 'charm', 'fine', 'last_migration/heel_lake', 'egg', ['#ffe03c', '#f28a1b'],
     'It squeaks when you are hit, and one enemy in five is confused for a moment.')
worn('company_ring', 'Friend Ring', 'ring', 'fine', 'sleeping_kingdom/mill', 'ring', ['#e7b84a', '#e86a7a'],
     'With another player near you, you hit harder and take less damage.')
worn('kings_yawn', 'Sleepy Amulet', 'amulet', 'fine', 'sleeping_kingdom/belfry', 'charm', ['#7c8fd0', '#f3d98b'],
     'When you beat an enemy, the ones next to it fall asleep for a moment.')
worn('thorn_ring', 'Thorn Ring', 'ring', 'fine', 'sleeping_kingdom/shut_gate', 'ring', ['#5a7a3a', '#c94f3d'],
     'Enemies that hit you from close up get hurt too.')
worn('nameless_locket', 'Heart Locket', 'amulet', 'fine', 'bone_orchard/boar_farm', 'charm', ['#c4342b', '#ffb0b0'],
     'You have two more hearts.')
worn('giants_tooth', "Giant's Tooth", 'amulet', 'rare', 'bone_orchard/skull', 'tooth', ['#e6dcc3', '#9c4a2f'],
     'Every fifth hit is much harder and hurts everything around.')
worn('chattering_teeth', 'Chattering Teeth', 'charm', 'fine', 'bone_orchard/skull', 'tooth', ['#fbf5e4', '#c4342b'],
     'They chatter when an enemy is behind you, and hits from behind hurt you a third less.')
worn('snail_house', 'Snail Shell', 'charm', 'fine', 'bone_orchard/compost_pit', 'horn', ['#d9b77e', '#8a5a3a'],
     'While you sneak you take a third less damage and move faster.')
worn('moonfall', 'Moon Amulet', 'amulet', 'rare', 'borrowed_moon/farm', 'charm', ['#dfe3ee', '#8fb7ff'],
     'Falling never hurts you, it hurts the enemies where you land.')
worn('magnet_belt', 'Magnet Belt', 'belt', 'fine', 'borrowed_moon/tunnels', 'cord', ['#5c6672', '#c4342b'],
     'Things on the ground fly to you, but not while you sneak.')
worn('storm_ring', 'Lightning Ring', 'ring', 'rare', 'borrowed_moon/harbour', 'ring', ['#5c6672', '#9fd0ff'],
     'Every sixth hit jumps over to three more enemies.')
worn('glass_ring', 'Glass Ring', 'ring', 'rare', 'seventh_expedition/training_fort', 'ring', ['#cfeefa', '#8fd0ee'],
     'You deal a quarter more damage and take a quarter more.')
worn('gamblers_ring', "Gambler's Ring", 'ring', 'rare', 'seventh_expedition/training_fort', 'ring', ['#efe9d8', '#c4342b'],
     'One hit in five does double damage, one in twenty only half.')
worn('powder_belt', 'Powder Belt', 'belt', 'rare', 'seventh_expedition/crane_yard', 'cord', ['#2b2a2d', '#e8762c'],
     'When three enemies crowd you, it goes off and throws them back.')
worn('bandolier', 'Throwing Belt', 'belt', 'fine', 'seventh_expedition/rope_fort', 'cord', ['#8a5a3a', '#e7b84a'],
     'What you throw and drink is ready again a third sooner, and you hit a little harder.')
worn('bartenders_belt', 'Potion Belt', 'belt', 'rare', 'false_heaven/banquet', 'cord', ['#6b2a3a', '#e7b84a'],
     'When you are badly hurt, it gives you a healing potion or a golden apple from your bag.')
worn('tiny_trumpet', 'Tiny Trumpet', 'charm', 'fine', 'false_heaven/banquet', 'horn', ['#e7b84a', '#f3ecdd'],
     'Every enemy you beat makes you faster for three seconds.')
worn('root_ring', 'Healing Ring', 'ring', 'fine', 'false_heaven/vault', 'ring', ['#7a5a34', '#7ed59a'],
     'Once a second a hit gives you back a little health.')
worn('last_note', 'Bell Amulet', 'amulet', 'legendary', 'false_heaven/bell_tower', 'bell', ['#e7b84a', '#f3ecdd'],
     'When you are nearly dead, it rings once and shields you and your friends.')
worn('slipped_second', 'Dodge Amulet', 'amulet', 'legendary', 'empty_throne/court_sky', 'charm', ['#e7b84a', '#bfd7e6'],
     'Once every fourteen seconds a hit misses you.')
worn('paper_crown', 'Paper Crown', 'charm', 'rare', 'empty_throne/court_roads', 'charm', ['#e7b84a', '#6b2a3a'],
     'Every enemy you beat without being hit makes you a little stronger, up to ten times.')
worn('lucky_receipt', 'Lucky Receipt', 'charm', 'rare', 'empty_throne/court_roads', 'ticket', [PAPER, '#2f5a46'],
     'In every dungeon chest you find one more of each material.')
worn('last_signature', 'Finishing Ring', 'ring', 'legendary', 'empty_throne/court_night', 'ring', ['#2f5a46', '#e7b84a'],
     'Enemies that are almost dead die at once, but not bosses.')

# --- two that work better together. They hang on ids of this file only ---
def together(id, name, a, b, text):
    W.data['gear'].append(dict(kind='pair', id=f'toolbox:{id}', name=name, a=f'toolbox:{a}', b=f'toolbox:{b}', text=text))


together('weather', 'Fire and Ice', 'cinder_ring', 'rime_ring', 'an enemy that is hot and cold bursts into steam.')
together('double_glazing', 'Safe Glass', 'glass_ring', 'tack_ring', 'you no longer take more damage.')
together('boing', 'Big Jump', 'moonfall', 'loose_spring', 'you land more than half again as hard.')
together('coronation', 'Safe Crown', 'paper_crown', 'tiny_trumpet', 'a hit costs you only half of your wins.')
together('finders_keepers', 'Strong Magnet', 'magnet_belt', 'lucky_receipt', 'things come from much farther away.')
together('complicated', 'Both Rings', 'lonely_ring', 'company_ring', 'both work all the time, alone or with friends.')
together('home_by_ten', 'Sunrise Run', 'second_sunrise', 'runners_ring', 'after it saved you, you run very fast for ten seconds.')
together('dentist', 'Big Bite', 'giants_tooth', 'chattering_teeth', 'every fourth hit is the hard one.')

# --- useful things with one button, made by hand ---
odd('grapple_rod', 'Grappling Rod', ['#8a5a3a', '#c5d0d9'], 'Pulls small things to you, and you to walls and big things.', ['workshop:grappling_hook', 'minecraft:fishing_rod', 'workshop:tacksteel*2'], find='You craft it by hand.')
odd('tailors_shears', 'Big Shears', ['#dfe6ec', '#4f9be0'], 'Right-click shears all sheep around you, or a whole hedge.', ['workshop:tacksteel*2', 'minecraft:shears'], find='You craft it by hand.')
odd('long_eye', 'Strong Spyglass', ['#b08d4c', '#bfe3f5'], 'Right-click and creatures far away glow through walls.', ['museum:afterbrass*2', 'minecraft:spyglass'], find='You craft it by hand.')
odd('regret_compass', 'Grave Compass', ['#8f5a5a', '#f4f1e8'], 'Right-click and a red thread points to where you last died.', ['museum:afterbrass*1', 'minecraft:compass', 'minecraft:bone*2'], find='You craft it by hand.')
odd('egg_timer', 'Egg Timer', ['#f4f1e8', '#c4342b'], 'Right-click and ovens, brews and crops around you jump half a minute ahead.', ['museum:afterbrass*3', 'minecraft:clock', 'minecraft:egg'], find='You craft it by hand.')
odd('everlasting_match', 'Everlasting Match', ['#d9b77e', '#ff8a2b'], 'Right-click lights a small spark on the ground, as often as you like.', ['buried_sun:embersteel*2', 'minecraft:stick*2', 'minecraft:flint'], find='You craft it by hand.')
odd('whetstone', 'Whetstone', ['#8f959b', '#8a5a3a'], 'Right-click and you hit a fifth harder for 45 seconds.', ['buried_sun:embersteel*1', 'minecraft:smooth_stone*3'], find='You craft it by hand.')
odd('sewing_kit', 'Sewing Kit', ['#c94f3d', '#c5d0d9'], 'Right-click and you heal almost half of your health in six seconds.', ['sleeping_kingdom:dreamweave*2', 'minecraft:string*3', 'minecraft:iron_nugget*2'], find='You craft it by hand.')
odd('concertina', 'Concertina', ['#a8442f', '#ede6d3'], 'Right-click and friends get faster and heal, while enemies have to dance.', ['last_migration:treadwool*3', 'minecraft:note_block', 'minecraft:leather*2'], find='You craft it by hand.')
odd('bottomless_bucket', 'Bottomless Bucket', ['#c3c8cc', '#4f8fe0'], 'Right-click empties a whole pond, and sneaking pours water out again.', ['borrowed_moon:staple_iron*3', 'minecraft:bucket'], find='You craft it by hand.')
