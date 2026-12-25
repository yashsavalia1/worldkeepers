from plan import *
# The two portals between the groups of three. Both stand in the Workshop next to the first one and have its size: four stones and a seal from each of the three worlds, and a key stone on top.
gate('gate4', 4, 'The Second Three Worlds Portal', look='A stone frame in three colors, right next to the first portal in the Workshop.',
     problem='Get a piece from all three worlds: the Buried Sun, the Walking Town and the Dream Kingdom.')
item('gate_socket', 'Key Stone', 'The middle stone on top of the portal. The key goes in here.', type='block', new=True)
craft('gate_socket', 'BCB/CGC/BCB', B='create:brass_casing', C='firstmark:signal_crystal', G='workshop:graphite')
item('bones_key', "Giant's Bones Key", "Opens the portal to the Giant's Bones, autumn gardens on giant skeletons.", type='key', new=True)
craft('bones_key', 'BBB/BWB/ E ', B='mc:bone', W='last_migration:treadwool', E='buried_sun:embersteel')
item('moon_key', 'Moon Key', 'Opens the portal to the Moon, where you can jump high.', type='key', new=True)
craft('moon_key', ' SS/FS / SS', S='sleeping_kingdom:dream_silver', F='buried_sun:frost_quartz')
item('war_key', 'Battlefield Key', 'Opens the portal to the Battlefield, where six armies fight.', type='key', new=True)
craft('war_key', 'I I/ W / E ', I='mc:iron_sword', W='last_migration:wheel_iron', E='buried_sun:embersteel')
for to, key, name in (('bone_orchard', 'bones_key', "Giant's Bones Key"), ('borrowed_moon', 'moon_key', 'Moon Key'), ('seventh_expedition', 'war_key', 'Battlefield Key')):
    portal('The Second Three Worlds Portal', to, 'SWKWD/S...D/S...D/S...D/1W2W3', light=key, S='buried_sun:gate_stone', W='last_migration:gate_stone', D='sleeping_kingdom:gate_stone', K='gate_socket',
           how=f'Build it once in the Workshop, next to the first one, five wide and five high. Click it with the {name}. You keep the key.', **{'1': 'buried_sun:gate_seal', '2': 'last_migration:gate_seal', '3': 'sleeping_kingdom:gate_seal'})
quest('door', 'Three Pieces, One Door', 'spare', 'You brought a piece from each of the three worlds! Put them together next to the first door. I already moved the carpet.',
      [('Build the Second Three Worlds Portal in the Workshop, next to the first one.', 'gate_socket'), ('Craft one of its three keys and click the portal with it.', '')], 0, 'The way to three new worlds')

gate('gate5', 5, 'The Sky Portal', look='A frame of bones, yellow tiles and cannon steel, next to the other two portals in the Workshop.',
     problem="Get a piece from all three worlds: the Giant's Bones, the Moon and the Battlefield.")
item('sky_key', 'Sky Key', 'Opens the portal to the Sky City.', type='key', new=True)
craft('sky_key', 'A S/ F /B B', A='bone_orchard:bone_amber', S='seventh_expedition:proofsteel', F='mc:feather', B='borrowed_moon:staple_iron')
portal('The Sky Portal', 'false_heaven', 'BMKMW/B...W/B...W/B...W/1M2M3', light='sky_key', B='bone_orchard:gate_stone', M='borrowed_moon:gate_stone', W='seventh_expedition:gate_stone', K='gate4:gate_socket',
       how='Build it once in the Workshop, next to the other two, five wide and five high. Then click it with the Sky Key.', **{'1': 'bone_orchard:gate_seal', '2': 'borrowed_moon:gate_seal', '3': 'seventh_expedition:gate_seal'})
quest('door', 'The Door Goes Up', 'spare', 'The last three pieces! This door goes up, very far up. I looked through it. I saw clouds, and I dropped a spoon.',
      [('Build the Sky Portal in the Workshop, next to the other two.', 'gate4:gate_socket'), ('Craft the Sky Key and click the portal with it.', 'sky_key')], 0, 'The way to the Sky City')
