"""have.py   writes design/mods: what exists today, by world, and the item ids of the other mods. For the designers and check.py."""
import sys,json,zipfile,re
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent; O=ROOT/'design'; sys.path.insert(0,str(ROOT/'tools'))
import reach as R; r=R.Reach(); D=R.D
L={}
for n in ('minecraft-client.jar','minecraft-client-only.jar','minecraft-common.jar'):
    z=zipfile.ZipFile(Path.home()/'.gradle/caches/fabric-loom/1.21.1'/n)
    if 'assets/minecraft/lang/en_us.json' in z.namelist(): L=json.loads(z.read('assets/minecraft/lang/en_us.json')); break
mc={k.split('.')[-1]:v for k,v in L.items() if re.match(r'(item|block)\.minecraft\.[a-z0-9_]+$',k)}; (O/'mods/minecraft.json').write_text(json.dumps(mc)); print('minecraft',len(mc))
for m in ('create','farmersdelight','tide'):
    p=O/f'mods/{m}.json'; d=json.loads(p.read_text()); p.write_text(json.dumps({k.split('.')[-1]:v for k,v in d.items()}))
W=['firstmark','museum','workshop','buried_sun','last_migration','sleeping_kingdom','bone_orchard','borrowed_moon','seventh_expedition','false_heaven','empty_throne']
def src(i):
    o=[]
    for w in sorted(r.sources.get('item '+i,())):
        t=w.split(' ')
        if t[0] in('mob','miniboss','boss'): o.append(t[0]+' '+t[1])
        elif w.startswith(('breaking','chest','sold by')): o.append(w[:60])
        elif w.startswith('recipe'): o.append(w)
    return o[:6]
for ns in W:
    d=D[ns]; site={s['id'].split(':')[1]:s for s in d['sites']}
    h=dict(name=d['world']['name'],zones=[z['name'] for z in d['world']['zones']],places={k:s['name'] for k,s in site.items()},
      items={x['id'].split(':')[1]:dict(name=x['name'],kind=x['kind'],**({'from':src(x['id'])} if src(x['id']) else {})) for x in d['items']},
      accessories={x['id'].split(':')[1]:x['name']+': '+x['text'][:90] for x in d['accessories']},
      blocks={b['id'].split(':')[1]:b['name'] for b in d['blocks']}, ores=[b['id'].split(':')[1] for b in d['blocks'] if b.get('ore')],
      creatures={m['id'].split(':')[1]:m['name']+' | '+m['text'][:110] for m in d['mobs'] if m['kind']=='mob'},
      bosses={m['id'].split(':')[1]:dict(name=m['name'],kind=m['kind'],title=m['title'],tip=m['tip'],health=m['hits'],at=[s['name'] for s in d['sites'] if any(k['k']=='boss:'+m['id'] for k in R.BUILDS.get(s['build'],{'marks':[]})['marks'])]) for m in d['mobs'] if m['kind']!='mob'},
      fish={g['id'].split(':')[1]:g['name'] for x in D.values() for g in x.get('gear',[]) if g.get('kind')=='fish' and g.get('ns')==ns},
      weapons=[dict(name=f['name'],effect=f['text']) for f in d['families'] if not f.get('relic')], armor=[a.get('name') or a.get('id') for a in d['armours']])
    (O/f'mods/have_{ns}.json').write_text(json.dumps(h,ensure_ascii=False,indent=1)); print(ns,len(h['items']),'items',len(h['fish']),'fish',(O/f'mods/have_{ns}.json').stat().st_size//1024,'KB')
