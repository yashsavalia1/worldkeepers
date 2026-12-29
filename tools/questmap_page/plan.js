// Draws plan.json (from design/page.py): one band per world, its dungeons from left to right, every item under the dungeon it comes from.
const $ = (s, e = document) => e.querySelector(s), $$ = (s, e = document) => [...e.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const view = $('#view'), stage = $('#stage'), side = $('#side');
const CW = 240, CH = 68, GX = 54, GY = 12, LEFT = 520, TOP = 190;
let M, W, N = {}, P = {}, box = {}, area = {}, size = [1, 1], T = { x: 0, y: 0, k: .1 }, sel = null;

const HOW = { craft: 'Crafting table', loose: 'Crafting, any pattern', smelt: 'Furnace', blast: 'Blast Furnace', smoke: 'Smoker', cut: 'Cutting Board and knife', cook: 'Cooking Pot', mill: 'Millstone', press: 'Mechanical Press', wash: 'Fan blowing through water', mix: 'Mixer over a Basin', compact: 'Press over a Basin', heat: 'Mixer over a Blaze Burner', saw: 'Mechanical Saw', bigcraft: 'Mechanical Crafters', fill: 'Spout', drain: 'Item Drain', deploy: 'Deployer', haunt: 'Fan blowing through dream fire', polish: 'Polishing', crush: 'Crushing Wheels', superheat: 'Mixer over a superhot Blaze Burner', assembly: 'Assembly line' };
const STEP = { press: 'Press it', deploy: 'Put on', fill: 'Pour in', saw: 'Saw it', polish: 'Polish it' };
const KIND = { ore: 'Mine', crop: 'Farm', plant: 'Pick', fish: 'Fish', drop: 'Hunt', scavenge: 'Scavenge', loot: 'Dungeon chest', miniboss: 'Miniboss', boss: 'Boss', common: 'Gather', trade: 'Trade' };
const TRACK = { weapon: 'Weapon', armor: 'Armor', tools: 'Tools' };
const nm = i => N[i]?.name || M.names[i] || i.split(':')[1].replace(/_/g, ' ');
const lnk = i => `<button class="lnk" data-i="${esc(i)}">${esc(nm(i))}</button>`;
const col = i => N[i]?.color || M.colors[i] || '#999';
const shade = c => { if (c[0] !== '#') return +c.match(/(\d+)%\)/)[1] < 48; const [r, g, b] = [1, 3, 5].map(i => parseInt(c.slice(i, i + 2), 16)); return r * .3 + g * .59 + b * .11 < 120; };
/** Pieces of a shared portal show the number of their world, the seal with a star. */
const piece = i => { const m = /^(\w+):gate_(stone|seal)$/.exec(i); return m ? W[m[1]].n + (m[2] === 'seal' ? '★' : '') : ''; };
const abbr = i => piece(i) || nm(i).split(/[\s-]+/).filter(w => !/^(the|of|a)$/i.test(w)).map(w => w[0]).join('').slice(0, 2).toUpperCase();
const tile = (i, t) => `<i class="t${shade(col(i)) ? ' d' : ''}" style="background:${col(i)}" title="${esc(nm(i))}">${esc(t ?? abbr(i))}</i>`;
const levelText = w => `${w.gearset.name} Set, 5 levels`;
const PIECES = { weapon: ['set_weapon'], armor: ['set_helmet', 'set_chest', 'set_legs', 'set_boots'] };
/** The items that are one level of the set. Level 1 is the set itself. */
const levelItems = (w, t, s) => s === 1 && PIECES[t] ? PIECES[t].map(p => `${w.id}:${p}`) : w.upgrades.filter(u => u.track === t && u.step === s).map(u => u.id);
/** Worlds 4 to 6 and 7 to 9 are groups: any order, equally strong. */
const group = w => real().filter(v => v.layer === w.layer), free = w => group(w).length > 1, ns = l => l.map(v => v.n), and = l => l.length > 1 ? `${l.slice(0, -1).join(', ')} and ${l[l.length - 1]}` : `${l[0]}`;
const prev = w => real().filter(v => v.layer === w.layer - 1).pop(), lastSet = w => free(prev(w)) ? `best set from worlds ${and(ns(group(prev(w))))}` : `maxed out ${prev(w).gearset.name} Set`;
/** The portal behind a group, built from pieces of all of its worlds. */
const gateOf = w => M.gates.find(g => g.layer === w.layer + .5);
/** The same between two worlds of one group. */
const sibling = s => { const w = real().find(free); return Math.round((w.power.weapon[s - 1] * M.home / (w.power.weapon[4] * M.home / 2) - 1) * 100); };
/** Percent better or worse than the last set at level 5, both in this world. */
const against = (w, s) => { const p = prev(w); return p ? Math.round((w.power.weapon[s - 1] * M.home / (p.power.weapon[4] * M.home / 2) - 1) * 100) : null; };
const bw = p => Math.abs(p) < 3 ? 'about as strong' : p < 0 ? `${-p}% weaker` : `${p}% stronger`;
/** Where a thing comes from in the end: miniboss, dungeon chest, an older world, or the work it takes. */
const from = (w, i) => { const [ns] = i.split(':'); if (ns !== w.id && W[ns]) return ['old', `World ${W[ns].n}`]; const n = N[i], kinds = [...new Set(!n ? ['common'] : n.where !== undefined ? [n.kind] : (n.cost || []).map(c => N[c[0]]?.kind || 'common'))]; for (const [k, word] of [['boss', 'Boss'], ['miniboss', 'Miniboss'], ['loot', 'Dungeon'], ['scavenge', 'Scavenge']]) if (kinds.includes(k)) return [k, word]; const work = kinds.filter(k => k !== 'common'); return ['work', (work.length ? work : ['common']).slice(0, 2).map(k => KIND[k]).join(', ')]; };
const need = l => 60 + 20 * l, levelAt = xp => { let l = 1; while (l < 40 && xp >= need(l)) xp -= need(l++); return l; };
const before = w => real().filter(v => v.layer < w.layer).reduce((a, v) => a + v.xp, 0);
/** Skill points besides the levels: one for each dungeon, each final boss and each class trial, three to begin with, three for the trials at the end. */
const extra = w => real().filter(v => v.layer < w.layer || v === w).reduce((a, v) => a + v.stages.length + 1, 3) + (w.n === 11 ? 3 : 0);
const SKILLS = [[4, 'your first skill'], [13, 'your second skill'], [28, 'your third skill'], [51, 'the strongest skill of one path'], [64, 'one full path and two skills of a second one'], [79, 'one full path and three skills of a second one'], [100, 'everything one character can have']];
const canDo = p => SKILLS.filter(s => s[0] <= p).pop()[1];
const real = () => M.worlds.filter(w => Number.isInteger(w.layer));
const token = t => /^(weapon|armor|tools)[1-5]$/.test(t) ? `${TRACK[t.slice(0, -1)]} level ${t.slice(-1)}` : t.startsWith('beat:') ? 'beat ' + esc(Object.values(P).find(p => p.id === t.slice(5))?.name || t.slice(5)) : lnk(t);

// --- recipes ----------------------------------------------------------------------------------------------------------
function recipe(r, out) {
  const res = `<span style="font-size:24px">→</span>${tile(out)}<b>${r.n ? r.n + ' × ' : ''}${esc(nm(out))}</b>`; let pic, list = r.ins;
  if (r.grid) {
    const w = Math.max(...r.grid.map(x => x.length)), rows = r.how === 'craft' ? [...r.grid, ...Array(3 - r.grid.length).fill('')] : r.grid, cols = r.how === 'craft' ? 3 : w;
    pic = `<div class="g${cols > 5 ? ' big' : ''}" style="grid-template-columns:repeat(${cols},max-content)">${rows.map(x => x.padEnd(cols).split('').map(c => c === ' ' ? '<u></u>' : tile(r.key[c], c)).join('')).join('')}</div>`;
    const letter = Object.fromEntries(Object.entries(r.key).map(([c, i]) => [i, c]));
    return `<div class="r"><b>${HOW[r.how]}</b><div class="row">${pic}${res}</div><ul class="leg">${list.map(([i, n]) => `<li>${tile(i, letter[i])}<span>${n} × ${lnk(i)}</span></li>`).join('')}</ul>${r.note ? `<p class="soft">${esc(r.note)}</p>` : ''}</div>`;
  }
  const steps = r.steps ? `<ol>${r.steps.map(s => `<li>${STEP[s[0]] || esc(HOW[s[0]] || s[0])}${s.length > 1 ? ': ' + s.slice(1).map(lnk).join(', ') : ''}</li>`).join('')}</ol>${r.loops > 1 ? `<p>Do this ${r.loops} times in a row.</p>` : ''}` : '';
  return `<div class="r"><b>${HOW[r.how] || esc(r.how)}</b><div class="row">${list.map(([i]) => tile(i)).join('')}${res}</div><ul class="leg">${list.map(([i, n]) => `<li>${tile(i)}<span>${n} × ${lnk(i)}</span></li>`).join('')}</ul>${steps}${r.note ? `<p class="soft">${esc(r.note)}</p>` : ''}</div>`;
}
const frame = p => `<div class="pt" style="grid-template-columns:repeat(${Math.max(...p.grid.map(r => r.length))},max-content)">${p.grid.map(r => r.split('').map(c => c === '.' || c === ' ' ? `<u class="${c === '.' ? 'in' : ''}"></u>` : tile(p.key[c])).join('')).join('')}</div>`;

const leads = p => `world ${W[p.to].n}, ${esc(W[p.to].name)}`;
/** One frame, one or several keys. */
const doorText = d => `<div class="row" style="display:flex;flex-wrap:wrap;gap:18px;margin:10px 0">${frame(d.portals[0])}<ul class="leg">${d.portals[0].blocks.map(([i, n]) => `<li>${tile(i)}<span>${n} × ${lnk(i)}${piece(i) ? ` <span class="soft">from world ${W[i.split(':')[0]].n}</span>` : ''}</span></li>`).join('')}</ul></div>${d.portals.length > 1 ? `<p><b>It takes you to one world at a time. The key you click it with decides which one:</b></p><ul class="leg">${d.portals.map(p => `<li>${tile(p.light[0])}<span>${lnk(p.light[0])}: ${leads(p)}</span></li>`).join('')}</ul><p>You keep the keys, so you can go to any of the three at any time. Do all three, in the order you like.</p><p>${esc(d.portals[0].how.split('. ')[0])}.</p>` : `<p>${esc(d.portals[0].how)} It leads to ${leads(d.portals[0])}.</p>`}`;
const gateText = g => `<p>${esc(g.problem)}</p>${g.quests.map(q => { const by = W.workshop.people.find(p => p.id === q.by); return `<p class="says"><b>${esc(by.name)}, ${esc(by.job)}:</b> “${esc(q.says)}”</p><p class="pays"><b>You get:</b> ${esc(q.gives)}, ${money(M.coins.gate[g.id])}</p>`; }).join('')}${doorText(g)}<div class="cards">${g.nodes.map(n => `<div>${recipe(n.recipes[0], n.id)}<p>${esc(n.text)}</p></div>`).join('')}</div>`;

/** A recipe for every weapon of the set: first those of the classes, the second one beside the first, then the ones everybody can use. */
const weaponCard = x => `<div><h4>${esc(x.name)}${x.cls ? ` <span class="soft">for the ${esc(x.cls)}${x.second ? ', second weapon' : ''}</span>` : ''}</h4><p><b>Best for:</b> ${esc(x.best)}.</p><p>${esc(x.does)}</p>${recipe(x.r, x.id)}</div>`;
const ORDER = ['Swordsman', 'Archer', 'Mage', 'Assassin', 'Summoner', 'Guardian'], own = w => ORDER.flatMap(c => w.weapons.filter(x => x.cls === c));
function weaponCards(w) {
  const all = w.weapons.filter(x => !x.cls);
  return `<div class="cards">${own(w).map(weaponCard).join('')}</div>${all.length ? `<h3>For everybody</h3><p>Every class can use these, but your skills only work with your own weapon.</p><div class="cards">${all.map(weaponCard).join('')}</div>` : ''}`;
}
/** The set of a world: what it can do, and what every level takes. */
function setTable(w) {
  const g = w.gearset, start = against(w, 1), end = against(w, 5);
  const cell = (t, s) => { const ids = levelItems(w, t, s), sum = new Map(); for (const i of ids) for (const [j, n] of N[i]?.recipes?.[0]?.ins || []) sum.set(j, (sum.get(j) || 0) + n);
    const u = w.upgrades.find(u => u.track === t && u.step === s); return `<td data-l="${TRACK[t]}"><ul class="ing">${[...sum].map(([i, n]) => { const [k, word] = from(w, i); return `<li>${tile(i)}<span>${n} ${lnk(i)} <small class="${k}">${word}</small></span></li>`; }).join('')}</ul>${s === 1 ? (t === 'weapon' ? 'This is the sword. Every other weapon has its own recipe, see below.' : 'Helmet, chestplate, leggings and boots together.') : esc(u.gives)}</td>`; };
  return `<div class="set"><h3>${esc(g.name)} Set: the weapon and armor of this world</h3><p><b>Weapon:</b> ${esc(g.weapon)}<br><b>Armor:</b> ${esc(g.armor)}<br>${esc(g.home)}${g.explore ? `<br><b>For exploring this world:</b> ${esc(g.explore)}` : ''}</p>${start === null ? '' : `<p>At level 1 it is ${bw(start)} ${Math.abs(start) < 3 ? 'as' : 'than'} your ${esc(lastSet(w))}. At level 5 it is ${bw(end)}.</p>`}${free(w) ? `<p><b>Weapons, armor and tools of worlds ${and(ns(group(w)))} are equally strong.</b> What differs is what they can do. Each set is ${Math.round((M.home - 1) * 100)}% stronger in its own world.</p>` : ''}
<table class="stack"><thead><tr><th>Level</th><th>Weapon</th><th>Armor</th></tr></thead><tbody>${[1, 2, 3, 4, 5].map(s => `<tr><td><b class="num">${s}</b></td>${cell('weapon', s)}${cell('armor', s)}</tr>`).join('')}</tbody></table><p><b>Level 5 is the last one. You get there before the final boss.</b></p><details><summary>Recipes for all ${w.weapons.length} weapons: ${w.weapons.map(x => esc(x.name.slice(g.name.length + 1))).join(', ')}</summary><p>These make level 1. After that you level up the set, not the single weapon: one level counts for every weapon of this set you own.</p>${weaponCards(w)}</details></div>`;
}

/** The bands of the map: the worlds, and behind every group its portal. */
const rows = () => real().flatMap(w => free(w) && group(w).pop() === w ? [w, gateOf(w)] : [w]);
const gateBand = (g, x, y, h) => `<section class="w" id="w-${g.id}" style="left:${x}px;top:${y}px;width:1500px;height:${h}px;--land:${g.sky};--on:#11161b"><div class="wl" data-w="${g.id}"><b>${esc(g.name)}</b><span>${esc(g.look)}</span><span>${esc(g.problem)}</span></div><div data-g="${g.id}" style="position:absolute;left:640px;top:50px;cursor:pointer;transform:scale(1.35);transform-origin:0 0">${frame(g.portals[0])}</div>${g.nodes.map((n, i) => { box[n.id] = { x: 1130, y: 40 + i * 84, w: g.id }; return `<article class="c ${n.kind}" data-i="${n.id}" style="left:1130px;top:${40 + i * 84}px;width:330px">${tile(n.id)}<b>${esc(n.name)}</b><span>${esc(n.text)}</span></article>`; }).join('')}</section>`;
/** Dungeons and places to search are not placed by hand, they spawn all over a world. */
const many = (w, p) => p.kind === 'dungeon' ? `<p>These spawn all over this world, and every one is built differently. The next one is usually about ${M.near} blocks away, never more than about ${M.far}.</p>` : w.nodes.some(n => n.place === p.id && n.kind === 'scavenge') ? `<p>There are more of these all over this world, so there is always another one to search.</p>` : '';
const pile = (w, p) => { const l = w.nodes.filter(n => n.place === p.id && n.kind === 'loot'); return p.kind === 'dungeon' && l.length ? `<p>The miniboss also drops a big pile of ${l.map(n => lnk(n.id)).join(' and ')}.</p>` : ''; };

// --- layout -----------------------------------------------------------------------------------------------------------
function build() {
  let y = 0, html = ''; const X = 130;
  for (const w of rows()) {
    if (!w.stages) { const h = 470; html += gateBand(w, X, y, h); area[w.id] = [X, y, 1500, h]; y += h + 90; continue; }
    const on = shade(w.sky) ? '#ffffff' : '#11161b', cols = [], ns = w.nodes.map(n => N[n.id]), at = {};
    const made = Object.fromEntries(ns.map(n => [n.id, n])), depth = {};
    const deep = (n, seen = []) => { if (n.id in depth) return depth[n.id]; if (seen.includes(n.id)) return 0; const into = n.where !== undefined ? [] : (n.recipes?.[0]?.ins || []).map(i => made[i[0]]).filter(m => m && m.stage === n.stage && m.id !== n.id); return depth[n.id] = into.length ? 1 + Math.max(...into.map(m => deep(m, [...seen, n.id]))) : n.where !== undefined || !n.recipes ? 0 : 0; };
    let x = LEFT, most = 0; const heads = [];
    for (let s = 0; s <= w.stages.length; s++) {
      const mine = ns.filter(n => n.stage === s), groups = []; mine.forEach(n => (groups[deep(n)] ||= []).push(n)); const x0 = x;
      groups.forEach((g, d) => {
        const mid = n => { const v = (n.recipes?.[0]?.ins || []).map(i => at[i[0]]).filter(v => v !== undefined); return v.length ? v.reduce((a, b) => a + b) / v.length : 1e6; };
        g.sort((a, b) => d || s ? mid(a) - mid(b) : (a.where === undefined) - (b.where === undefined) || Object.keys(KIND).indexOf(a.kind) - Object.keys(KIND).indexOf(b.kind));
        const per = Math.ceil(g.length / Math.ceil(g.length / 11)); g.forEach((n, i) => { const c = Math.floor(i / per), r = i % per; box[n.id] = { x: x + c * (CW + 14), y: TOP + r * (CH + GY), w: w.id }; at[n.id] = r; most = Math.max(most, r + 1); });
        x += Math.ceil(g.length / per) * (CW + 14) - 14 + GX;
      });
      if (!mine.length) x += 520;
      const wide = Math.max(x - GX - x0, 430); x = x0 + wide + GX; heads.push([s, x0, wide]);
    }
    const port = w.portals[0], H = Math.max(TOP + most * (CH + GY) + 34, 520), pw = port ? 470 : 60; area[w.id] = [X, y, x + pw, H];
    html += `<section class="w" id="w-${w.id}" style="left:${X}px;top:${y}px;width:${x + pw}px;height:${H}px;--land:${w.sky};--on:${on}">
<div class="wl" data-w="${w.id}"><b>${w.n}. ${esc(w.name)}</b><span>${esc(w.look)}</span><span><b style="font-size:26px">Boss: ${esc(w.boss)}</b></span><span>${levelText(w)}</span></div>
${heads.map(([s, hx, hw]) => { const p = s && w.places.find(p => p.id === w.stages[s - 1]); return `<div class="st" ${p ? `data-p="${w.id}/${p.id}"` : `data-w="${w.id}"`} style="left:${hx}px;top:36px;width:${hw}px"><b>${p ? esc(p.name) : 'You arrive'}</b><span>${p ? `${p.kind === 'boss' ? 'Final boss' : 'Dungeon'}, for set level ${p.level}: ${esc(p.boss)}${p.need?.length ? `. Opens with: ${p.need.map(t => /^(weapon|armor|tools)\d$/.test(t) ? TRACK[t.slice(0, -1)] + ' level ' + t.slice(-1) : t.startsWith('beat:') ? 'the one before' : esc(nm(t))).join(', ')}` : '. Open from the start'}` : esc(w.places.filter(p => !['dungeon', 'boss'].includes(p.kind)).map(p => p.name).join(', '))}</span></div>`; }).join('')}
${ns.map(n => { const b = box[n.id], kit = w.upgrades.some(u => u.id === n.id) || /:set_/.test(n.id), r = n.recipes?.[0]; return `<article class="c ${n.where !== undefined ? 'raw' : ''} ${kit ? 'kit' : ''} ${n.kind}" data-i="${n.id}" style="left:${b.x}px;top:${b.y}px">${tile(n.id)}<b>${esc(n.name)}</b><span>${n.where !== undefined ? `${KIND[n.kind]}: ${esc(n.where || n.text)}` : r ? r.ins.map(([i, k]) => (k > 1 ? k + ' ' : '') + esc(nm(i))).join(' + ') : esc(n.text)}</span></article>`; }).join('')}
${port ? `<div style="position:absolute;left:${x}px;top:36px;width:430px;cursor:pointer" data-g="${w.id}"><b style="font-size:30px;font-weight:800">${esc(port.name)}</b><div style="margin:16px 0">${frame(port).replace('class="pt"', 'class="pt" data-g="' + w.id + '"')}</div></div>` : ''}</section>`;
    y += H + 90;
  }
  size = [Math.max(...Object.values(area).map(a => a[0] + a[2])), y - 90];
  const any = real().filter(w => free(w) && group(w)[0] === w).map(w => { const a = group(w).map(v => area[v.id]), z = a[a.length - 1]; return `<div class="any" style="left:0;top:${a[0][1]}px;width:96px;height:${z[1] + z[3] - a[0][1]}px">Any order, all three</div>`; }).join('');
  stage.innerHTML = html + any + `<svg id="lines" width="${size[0]}" height="${size[1]}">${lines()}</svg>`;
}
function under(i, all = new Set()) { if (all.has(i)) return all; all.add(i); const n = N[i]; if (n && n.where === undefined) for (const r of (n.recipes || []).slice(0, 1)) for (const [j] of r.ins) under(j, all); return all; }
function lines() {
  let out = ''; const ws = rows();
  for (const w of real()) {
    const s = w.nodes.find(n => n.kind === 'summon'), gold = s ? under(s.id) : new Set(), [ax, ay] = area[w.id], on = shade(w.sky) ? '#fff' : '#11161b';
    for (const n of w.nodes) for (const [i] of n.where === undefined && n.recipes?.[0]?.ins || []) {
      const a = box[i], b = box[n.id]; if (!a || a.w !== w.id) continue;
      const x1 = ax + a.x + CW, y1 = ay + a.y + CH / 2, x2 = ax + b.x, y2 = ay + b.y + CH / 2, d = Math.max(40, Math.abs(x2 - x1) / 2.2);
      out += `<path style="--on:${on}" class="${gold.has(n.id) && gold.has(i) ? 'sum' : ''}" data-a="${i}" data-b="${n.id}" d="M${x1} ${y1}C${x1 + d} ${y1} ${x2 - d} ${y2} ${x2} ${y2}"/>`;
    }
  }
  for (let i = 1; i < ws.length; i++) { const a = area[ws[i - 1].id], b = area[ws[i].id]; if (ws[i - 1].layer === ws[i].layer) continue; out += `<path class="way" d="M${a[0] + 250} ${a[1] + a[3]}L${b[0] + 250} ${b[1]}"/>`; }
  return out;
}

// --- moving about -----------------------------------------------------------------------------------------------------
function show() { stage.style.transform = `translate(${T.x}px,${T.y}px) scale(${T.k})`; stage.style.setProperty('--k', T.k); view.classList.toggle('far', T.k < .19); view.classList.toggle('mid', T.k >= .19 && T.k < .5); view.classList.toggle('one', T.k < .33); }
function zoom(f, x = view.clientWidth / 2, y = view.clientHeight / 2) { const k = Math.min(1.8, Math.max(.02, T.k * f)); T.x = x - (x - T.x) * k / T.k; T.y = y - (y - T.y) * k / T.k; T.k = k; show(); }
function fitTo(x, y, w, h, most = 1, pad = 16) { const k = Math.min(most, (view.clientWidth - pad * 2) / w, (view.clientHeight - pad * 2) / h); T = { k, x: (view.clientWidth - w * k) / 2 - x * k, y: (view.clientHeight - h * k) / 2 - y * k }; show(); }
let again; // what the map shows, drawn again when its width changes
const fit = () => { again = fit; fitTo(0, 0, size[0], size[1]); };
const flyWorld = id => { again = () => flyWorld(id); const a = area[id]; fitTo(a[0], a[1], a[2], a[3]); };
function flyItem(i) { const b = box[i]; if (!b) return; const a = area[b.w]; fitTo(a[0] + b.x - 420, a[1] + b.y - 260, 1080, 620, 1); }
const touch = new Map(); let moved = 0, pinch = 0;
view.addEventListener('pointerdown', e => { touch.set(e.pointerId, [e.clientX, e.clientY]); if (touch.size === 1) moved = 0; pinch = 0; });
addEventListener('pointermove', e => {
  if (!touch.has(e.pointerId)) return; const [x, y] = touch.get(e.pointerId), r = view.getBoundingClientRect(); touch.set(e.pointerId, [e.clientX, e.clientY]);
  if (touch.size === 1) { T.x += e.clientX - x; T.y += e.clientY - y; moved += Math.abs(e.clientX - x) + Math.abs(e.clientY - y); if (moved > 5) view.classList.add('drag'); show(); }
  else { const [a, b] = [...touch.values()], d = Math.hypot(a[0] - b[0], a[1] - b[1]); if (pinch) zoom(d / pinch, (a[0] + b[0]) / 2 - r.left, (a[1] + b[1]) / 2 - r.top); pinch = d; moved = 99; }
});
for (const n of ['pointerup', 'pointercancel']) addEventListener(n, e => { touch.delete(e.pointerId); pinch = 0; if (!touch.size) view.classList.remove('drag'); });
view.addEventListener('wheel', e => { e.preventDefault(); const r = view.getBoundingClientRect(); if (e.ctrlKey || e.metaKey || Math.abs(e.deltaY) >= 100 && !e.deltaX) zoom(Math.exp(-e.deltaY * (e.ctrlKey ? .012 : .0022)), e.clientX - r.left, e.clientY - r.top); else { T.x -= e.deltaX; T.y -= e.deltaY; show(); } }, { passive: false });
view.addEventListener('keydown', e => { const d = { ArrowLeft: [80, 0], ArrowRight: [-80, 0], ArrowUp: [0, 80], ArrowDown: [0, -80] }[e.key]; if (d) { T.x += d[0]; T.y += d[1]; show(); e.preventDefault(); } else if (e.key === '+' || e.key === '=') zoom(1.3); else if (e.key === '-') zoom(1 / 1.3); else if (e.key === '0') fit(); });
$('#in').onclick = () => zoom(1.5); $('#out').onclick = () => zoom(1 / 1.5); $('#fit').onclick = () => { clear(); fit(); };

function light(ids) {
  view.classList.toggle('pick', !!ids); for (const c of $$('.c', stage)) { c.classList.toggle('on', !!ids && ids.has(c.dataset.i)); c.classList.toggle('sel', c.dataset.i === sel); }
  for (const p of $$('#lines path', stage)) p.classList.toggle('on', !!ids && ids.has(p.dataset.a) && ids.has(p.dataset.b));
}
function clear() { sel = null; light(); start(); }

// --- the panel --------------------------------------------------------------------------------------------------------
const put = html => { side.innerHTML = html; side.classList.remove('shut'); side.scrollTop = 0; };
const close = '<button class="close" data-close>Close</button>';
function start() {
  const all = real(), rec = all.reduce((a, w) => a + w.nodes.reduce((b, n) => b + (n.recipes?.length || 0), 0), 0), raws = all.reduce((a, w) => a + w.nodes.filter(n => n.where !== undefined).length, 0);
  put(`<h2>How every world works</h2><ol><li>You arrive and craft a map. It shows every dungeon.</li><li>You mine, farm, fish and hunt. From world 2 on you also search old places for parts.</li><li>You craft the weapon and armor of this world. That is level 1.</li><li>You go into the dungeons. With what you find there you reach levels 2, 3 and 4.</li><li>A miniboss drops what level 5 needs, and more. Not enough? The next dungeon of the same kind is never far.</li><li>You craft the item that calls the final boss.</li><li>You beat him. His parts are for the next portal.</li></ol>
<p><b>The way through the worlds:</b> 1, 2 and 3 in a row. Then one portal leads to 4, 5 and 6, and you choose the order. A second one leads to 7, 8 and 9, again in any order. Then 10 and 11.</p>
<p>Go down on the map: every band is a world, and it runs from left to right. The gold lines lead to the item that calls the boss.</p>
<p class="soft">${all.length} worlds, ${raws} things to gather, ${rec} recipes, ${all.reduce((a, w) => a + w.stages.length - 1, 0)} dungeons, ${all.length} final bosses, ${all.length} sets of weapons and armor with 5 levels each.</p>
<h3>The worlds</h3><ul class="leg">${M.worlds.map(w => `<li>${tile2(w)}<button class="lnk" data-w="${w.id}">${esc(w.name)}</button></li>`).join('')}</ul>`);
}
const tile2 = w => `<i class="t${shade(w.sky) ? ' d' : ''}" style="background:${w.sky}">${Number.isInteger(w.layer) ? w.n : ''}</i>`;
function openWorld(id, go) {
  const w = W[id]; sel = null; light(); switchTo('map'); if (go) flyWorld(id);
  if (!w.stages) return put(`${close}<h2>${esc(w.name)}</h2><p>${esc(w.look)}</p>${gateText(w)}`);
  put(`${close}<p class="soft">World ${w.n} of 11${w.was && w.was !== w.name ? `, today called ${esc(w.was)}` : ''}</p><h2>${esc(w.name)}</h2><p>${esc(w.look)}</p><p>${esc(w.problem)}</p><p><b>Final boss: ${esc(w.boss)}.</b> ${levelText(w)}.</p>
<h3>What you do, in order</h3><ol>${w.quests.length ? w.quests.filter(q => q.kind === 'main').map(q => `<li><b>${esc(q.name)}</b> <span class="soft">from ${esc(w.people.find(p => p.id === q.by).name)}</span><br>${q.tasks.map(t => esc(t.text)).join(' ')}</li>`).join('') : w.goals.map(g => `<li>${esc(g.text)}</li>`).join('')}</ol>
<h3>Places</h3>${w.places.map(p => `<p><button class="lnk" data-p="${w.id}/${p.id}">${esc(p.name)}</button> <span class="soft">${{ town: 'Town', small: 'Small place', dungeon: 'Dungeon', boss: 'Final boss' }[p.kind]}</span><br>${esc(p.inside)}</p>`).join('')}
${w.machines.length ? `<h3>New machines</h3>${w.machines.map(m => `<p>${lnk(m.id)}: ${esc(m.text)}</p>`).join('')}` : ''}
<h3>${esc(w.gearset.name)} Set</h3><p><b>Weapon:</b> ${esc(w.gearset.weapon)}</p><p><b>Armor:</b> ${esc(w.gearset.armor)}</p>${['weapon', 'armor', 'tools'].map(t => `<p><b>${TRACK[t]}</b><br>${[1, 2, 3, 4, 5].map(s => { const ids = levelItems(w, t, s), u = w.upgrades.find(u => u.id === ids[0]); return ids.length ? `Level ${s}: ${ids.map(lnk).join(', ')}${u ? `. ${esc(u.gives)}` : ''}` : ''; }).filter(Boolean).join('<br>')}</p>`).join('')}
${w.portals.length ? `<h3>${esc(w.portals[0].name)}</h3>${doorText(w)}` : free(w) ? `<h3>${esc(gateOf(w).name)}</h3><p>${lnk(w.id + ':gate_stone')} and ${lnk(w.id + ':gate_seal')} go into it. You build it when you have the pieces of worlds ${and(ns(group(w)))}. <button class="lnk" data-w="${gateOf(w).id}">See the portal</button></p>` : ''}
${w.tips.length ? `<h3>How the world shows it, without popups</h3><ul>${w.tips.map(t => `<li>${esc(t)}</li>`).join('')}</ul>` : ''}`);
}
function openPlace(key) {
  const p = P[key], w = W[key.split('/')[0]], here = w.nodes.filter(n => n.place === p.id); switchTo('map'); sel = null; light(here.length ? new Set(here.map(n => n.id)) : null);
  put(`${close}<p class="soft">${{ town: 'Town', small: 'Small place', dungeon: 'Dungeon', boss: 'Final boss' }[p.kind]} in <button class="lnk" data-w="${w.id}">${esc(w.name)}</button></p><h2>${esc(p.name)}</h2>${p.was ? `<p class="soft">Today: ${esc(p.was)}</p>` : ''}<p>${esc(p.inside)}</p>${p.kind === 'dungeon' || p.kind === 'boss' ? `<p>Good with the ${esc(w.gearset.name)} Set at level ${p.level}${p.level < 5 ? ' or higher' : ''}. Nobody stops you from trying earlier.</p>` : ''}${many(w, p)}
${p.need?.length ? `<h3>Opens with</h3><p>${p.need.map(token).join(', ')}</p>` : p.kind === 'dungeon' ? '<p>Open from the start.</p>' : ''}${p.boss ? `<h3 class="red">${esc(p.boss)}</h3><p>${esc(p.trick)}</p>${pile(w, p)}${pay(w, p)}` : ''}${metalIn(w, p)}${rareIn(w, p)}${bookIn(w, p)}<p>${p.kind === 'town' ? `An Enchanting Table and an Anvil stand here, and the big ${esc(M.travel.stops[w.id].name)}.` : `A ${esc(M.travel.stops[w.id].name)} stands in front of it. Light its lamp and you can always come back.`}</p>${p.foes?.length ? `<h3>Enemies and animals</h3><p>${p.foes.map(esc).join(', ')}</p>` : ''}
${here.length ? `<h3>What you get here</h3>${here.map(n => `<p>${lnk(n.id)}<br>${esc(n.text)}</p>`).join('')}` : ''}`);
}
function openItem(i, go) {
  const n = N[i]; sel = i; switchTo('map');
  const uses = [...M.worlds, ...M.gates].flatMap(w => [...w.nodes.filter(x => x.recipes?.some(r => r.ins.some(q => q[0] === i))).map(x => lnk(x.id)), ...w.portals.slice(0, 1).filter(p => p.blocks.some(b => b[0] === i) || w.portals.some(q => q.light.includes(i))).map(p => esc(p.name)), ...w.places.filter(p => p.need?.includes(i)).map(p => `<button class="lnk" data-p="${w.id}/${p.id}">${esc(p.name)}</button>`)]);
  for (const w of real()) for (const u of w.uniques) if ((u.r?.ins || u.wants || []).some(q => q[0] === i)) uses.push(`${esc(u.name)} (special weapon)`);
  if (!n) { light(new Set([i])); return put(`${close}<h2>${tile(i)} ${esc(nm(i))}</h2><p>${i.startsWith('minecraft') ? 'An ordinary Minecraft thing.' : i.startsWith('create') ? 'From Create, with its usual recipe.' : i.startsWith('farmersdelight') ? "From Farmer's Delight." : 'From Tide, the fishing mod.'}</p><h3>Good for</h3><p>${[...new Set(uses)].join(', ')}</p>`); }
  const w = W[box[i]?.w]; light(under(i)); if (go) flyItem(i); const up = w.upgrades.find(u => u.id === i), st = /:set_/.test(i);
  put(`${close}<p class="soft">${n.where !== undefined ? KIND[n.kind] : { summon: 'Calls the boss', key: 'Key', gear: 'Gear', food: 'Food', block: 'Block', machine: 'Machine', farm: 'For the farm', storage: 'For your storage' }[n.kind] || (up ? 'Upgrade' : 'Part')} in <button class="lnk" data-w="${w.id}">${esc(w.name)}</button></p><h2>${tile(i)} ${esc(n.name)}</h2><p>${esc(n.text)}</p>
${n.where !== undefined ? `${n.place ? `<p>Where: <button class="lnk" data-p="${w.id}/${n.place}">${esc(n.where)}</button></p>` : n.where ? `<p>Where: ${esc(n.where)}</p>` : ''}${n.need?.length ? `<p>You need: ${n.need.map(esc).join(', ')} first</p>` : ''}` : ''}
${up ? `<p><b>${TRACK[up.track]} level ${up.step}.</b> ${esc(up.gives)}</p>` : ''}${st ? `<p><b>Level 1 of the ${esc(w.gearset.name)} Set.</b> ${esc(/weapon/.test(i) ? w.gearset.weapon : `All four pieces: ${w.gearset.armor}`)}</p>` : ''}
${metalFrom(i)}${n.where !== undefined ? seller(i) : ''}${n.recipes ? `<h3>How to make it</h3>${/:set_weapon$/.test(i) ? weaponCards(w) : n.recipes.map(r => recipe(r, i)).join('')}` : ''}
${n.cost && n.cost.length > 1 ? `<h3>Everything that goes in</h3><p>${n.cost.map(([j, k]) => `${k} ${lnk(j)}`).join(', ')}</p>` : ''}${uses.length ? `<h3>Good for</h3><p>${[...new Set(uses)].join(', ')}</p>` : ''}${n.new ? '<p class="soft">New, has to be built.</p>' : ''}`);
}

// --- the lists --------------------------------------------------------------------------------------------------------
function lists() {
  $('#l-recipes').innerHTML = `<select id="rw" aria-label="World">${real().map(w => `<option value="${w.id}">${w.n}. ${esc(w.name)}</option>`).join('')}</select><div id="rl"></div>`;
  const draw = () => { const w = W[$('#rw').value]; $('#rl').innerHTML = `<h2>${esc(w.name)}</h2><details><summary>All ${w.weapons.length} weapons of the ${esc(w.gearset.name)} Set</summary>${weaponCards(w)}</details>` + w.uniques.filter(u => u.r).map(u => `<h3>Special weapon you can craft</h3><div class="cards">${rareCard(w, u)}</div>`).join('') + [0, ...w.stages].map((s, i) => { const p = w.places.find(p => p.id === s), ns = w.nodes.filter(n => n.stage === i && n.recipes); return ns.length ? `<h3>${p ? `With things from: ${esc(p.name)}` : 'From the start'}</h3><div class="cards">${ns.map(n => n.recipes.map(r => recipe(r, n.id)).join('')).join('')}</div>` : ''; }).join(''); };
  $('#rw').onchange = draw; draw();
  const hit = (w, s, t = 'weapon') => (w.power[t][s - 1] * M.home).toFixed(0), rowsOf = f => real().map(w => `<tr><td><button class="lnk" data-guide="${w.id}">${w.n}. ${esc(w.name)}</button></td>${f(w)}</tr>`).join('');
  $('#l-gear').innerHTML = `<h2>You have two kinds of levels</h2><div class="two"><div><h3>Your own level, 1 to 40</h3><p>You get experience for quests, fights, first visits and the first time you make something. Every level gives one skill point, every second level half a heart. Skill points go into the skill tree of your class: six classes with three paths each, as today.</p></div><div><h3>The level of your weapon and armor, 1 to 5</h3><p>Every world has a new weapon and a new armor. You craft them, then you level them up with things from that world. In the next world you start again with a new set.</p></div></div>
<h2 style="margin-top:40px">How a set gets to level 5</h2><table class="stack"><thead><tr><th>Level</th><th>What it takes</th></tr></thead><tbody><tr><td><b class="num">1</b></td><td>Things you gather: ore, plants, fish, hides. From world 2 on often also things you scavenge in wrecks, ruins and dungeons.</td></tr><tr><td><b class="num">2 to 4</b></td><td>More of the last things, something new you gather, and something from the chests of a dungeon. Most of the metal for it lies there too.</td></tr><tr><td><b class="num">5</b></td><td>More of the last things and what a miniboss drops. Then you are ready for the final boss.</td></tr></tbody></table>
<h2 style="margin-top:40px">Dungeons first, mining second</h2><p class="lead">You mine for your first set, because you need gear before the first dungeon. After that the dungeons give you most of the metal. ${M.loot.share.all[1]}% of all materials come from dungeons and searching, ${M.loot.share.all[0]}% from mining. The rest you hunt, grow, fish and so on.</p>
<ul style="max-width:70ch"><li><b>Chests and minibosses give metal,</b> beside the special things that lie only there.</li><li><b>Everybody gets their own.</b> These amounts are for one player and one visit.</li><li><b>Not enough?</b> Go into the next dungeon of the same kind, or mine a little. Mining always works too.</li></ul>
<table class="stack"><thead><tr><th>World</th><th>Metal in its dungeons, all together</th><th>From dungeons and searching</th><th>From mining</th></tr></thead><tbody>${rowsOf(w => { const sum = new Map(); for (const s of Object.values(M.loot.worlds[w.id])) for (const x of s) for (const [i, n] of x) sum.set(i, (sum.get(i) || 0) + n); return `<td data-l="Metal in its dungeons">${metalList([...sum])}</td><td data-l="From dungeons and searching">${M.loot.share[w.id][1]}%</td><td data-l="From mining">${M.loot.share[w.id][0]}%</td>`; })}</tbody></table>
<h2 style="margin-top:40px">How strong the sets are</h2><p class="lead">Damage of the sword in its own world. In later worlds and in the others of its group a set only does half of that. The numbers are a first plan and get adjusted when we play it.</p>
<table class="stack"><thead><tr><th>World</th><th>Set</th><th>Level 1</th><th>Level 5</th><th>Compared with your best set from before</th></tr></thead><tbody>${rowsOf(w => `<td data-l="Set">${esc(w.gearset.name)}</td><td data-l="Level 1">${hit(w, 1)}</td><td data-l="Level 5">${hit(w, 5)}</td><td data-l="Compared">${prev(w) ? `Starts ${bw(against(w, 1))}, ends ${bw(against(w, 5))}` : 'Your first set'}</td>`)}</tbody></table>
<p style="max-width:70ch"><b>The three sets of a group are equally strong.</b> When you come from another world of the same group, your new set starts ${bw(sibling(1))} and ends ${bw(sibling(5))}, because you are in its own world.</p>
<h2 style="margin-top:40px">Your own level and skill points</h2><table class="stack"><thead><tr><th>After</th><th>Your level</th><th>Skill points</th><th>That is enough for</th></tr></thead><tbody>${real().filter(w => group(w).pop() === w).map(w => { const done = real().filter(v => v.layer <= w.layer), l = levelAt(done.reduce((a, v) => a + v.xp, 0)), p = l + done.reduce((a, v) => a + v.stages.length + 1, 3) + (w.n === 11 ? 3 : 0); return `<tr><td>${free(w) ? `Worlds ${and(ns(group(w)))}, all three` : `World ${w.n}, ${esc(w.name)}`}</td><td data-l="Your level">${l}</td><td data-l="Skill points">${p}</td><td data-l="Enough for">${canDo(p)}</td></tr>`; }).join('')}</tbody></table>
<p style="max-width:70ch">The 100 skill points: 40 from levels, ${real().reduce((a, w) => a + w.stages.length - 1, 0)} from dungeons, 11 from final bosses, 14 from class trials (one in every world, three at the end) and 3 to begin with. Collecting things and votes give none any more.</p>
<h2 style="margin-top:40px">Tools</h2><p class="lead">You keep your tools through all worlds and upgrade them at the forge, three times in every world. All powers stay. The tools of worlds 4, 5 and 6 dig equally fast, and so do those of worlds 7, 8 and 9. What each one adds helps you in its own world. Two of them make mining quick early on: in world 2 you mine a whole vein of ore at once, in world 3 your pickaxe digs three by three. For comparison: iron digs at 6, diamond at 8.</p><table class="stack"><thead><tr><th>World</th><th>Digs at</th><th>First</th><th>Second</th><th>Third</th></tr></thead><tbody>${rowsOf(w => `<td data-l="Digs at">${w.dig}</td>` + [1, 2, 3].map(s => { const u = w.upgrades.find(u => u.track === 'tools' && u.step === s); return `<td data-l="${['First', 'Second', 'Third'][s - 1]}">${u ? `${lnk(u.id)}<br>${esc(u.gives)}` : ''}</td>`; }).join(''))}</tbody></table>
<h2 style="margin-top:40px">Things to carry, rods and meals</h2><table class="stack"><thead><tr><th>World</th><th>Gear</th><th>Food</th></tr></thead><tbody>${rowsOf(w => ['gear', 'food'].map(k => `<td data-l="${k === 'gear' ? 'Gear' : 'Food'}">${w.nodes.filter(n => n.kind === k && !/:set_/.test(n.id)).map(n => `${lnk(n.id)}: ${esc(n.text)}`).join('<br>')}</td>`).join(''))}</tbody></table>
<h2 style="margin-top:40px">Machines</h2><table class="stack"><thead><tr><th>World</th><th>New machines</th></tr></thead><tbody>${rowsOf(w => `<td>${w.machines.map(m => `${lnk(m.id)}: ${esc(m.text)}`).join('<br>') || 'None. Everything you know gets bigger.'}</td>`)}</tbody></table>`;
  $('#l-portals').innerHTML = `${travelPart()}<h2 style="margin-top:56px">Portals: the way to the next world</h2><ol style="max-width:70ch"><li>Worlds 1, 2 and 3 come one after the other.</li><li>At the end of world 3 you build <b>one portal with three keys</b>. It leads to worlds 4, 5 and 6. You choose the order.</li><li>Each of these worlds gives you four stones and a seal. With the pieces of all three you build <b>the second portal with three keys</b>, to worlds 7, 8 and 9.</li><li>These give you the pieces for the last portal, to world 10. Then comes world 11.</li></ol><p>All three big portals stand next to each other in the Workshop, world 3. Seen from the front, purple is the portal itself.</p>${rows().filter(w => w.portals.length).map(w => `<h3 style="margin-top:36px">${esc(w.portals[0].name)}</h3>${w.stages ? `<p>You build it in world ${w.n}, ${esc(w.name)}.</p>${doorText(w)}` : gateText(w)}`).join('')}`;
}
// --- coins, shops and gacha ---
const money = b => [[Math.floor(b / 10000), 'gold'], [Math.floor(b / 100) % 100, 'silver'], [b % 100, 'copper']].filter(x => x[0]).map(([n, k]) => `<span class="coin ${k}">${n} ${k}</span>`).join(' ');
const personOf = (w, id) => { const p = w.people.find(p => p.id === id); return `${esc(p.name)}, ${esc(p.job)}`; };
const pay = (w, p) => { const c = M.coins.worlds[w.id], [a, b] = p.kind === 'boss' ? c.boss : c.mini; return `<p><b>Marks:</b> ${p.kind === 'boss' ? '' : `${money(c.chest)} in every chest here, `}${money(a)} for your first win, ${money(b)} for every win after that.</p>`; };
const shops = w => `<div class="cards">${M.coins.worlds[w.id].shops.map(([who, rows]) => `<div class="r"><b>${personOf(w, who)}</b><ul class="leg">${rows.map(([i, n, b, s]) => `<li>${tile(i)}<span>${n} ${lnk(i)}<br>Buy ${money(b)} <span class="soft">sell</span> ${money(s)}</span></li>`).join('')}</ul></div>`).join('')}</div>`;
const bannerCards = w => { const c = M.coins.worlds[w.id]; return `<p class="says"><b>${esc(c.lucky.name)}</b> (${esc(c.lucky.where)}): “${esc(c.lucky.says)}”</p><p>One pull costs ${money(c.banners[0].price)}, ten pulls ${money(c.banners[0].ten)}.</p><div class="cards wide">${c.banners.map(b => `<div class="r"><h4 style="margin-top:4px">${esc(b.name)}</h4><ul class="prize">${b.rows.map(([r, p, t]) => `<li class="${r.toLowerCase()}"><b>${r}, ${p}%</b><br>${esc(t)}</li>`).join('')}</ul></div>`).join('')}</div>`; };
const coinBox = w => { const c = M.coins.worlds[w.id]; return `<h3>Marks, shops and gacha</h3><p>If you do everything in this world once, you earn about ${money(c.earn.reduce((a, x) => a + x[1], 0))}. You never need marks to get on. They save you work.</p><details><summary>What you can buy and sell, and with whom</summary><p>${M.coins.stock} portions of each thing in one Minecraft day. Each person buys things from you for up to ${money(c.purse)} a day.</p>${shops(w)}</details><details><summary>The gacha of ${esc(c.lucky.name)}: what you can pull</summary>${bannerCards(w)}</details>`; };
const seller = i => { for (const w of real()) for (const [who, rows] of M.coins.worlds[w.id].shops) { const r = rows.find(r => r[0] === i); if (r) return `<p><b>You can also buy it:</b> ${r[1]} for ${money(r[2])} from ${personOf(w, who)}. For the same amount you get ${money(r[3])} when you sell it.</p>`; } return ''; };
function coinPage() {
  const all = real(), c = w => M.coins.worlds[w.id], sum = w => c(w).earn.reduce((a, x) => a + x[1], 0), ten = Math.round((1 - .97 ** 10) * 100);
  return `<h2>Copper, Silver and Gold Marks</h2><p class="lead">That is the money in every world. 100 Copper Marks are 1 Silver Mark, 100 Silver Marks are 1 Gold Mark. Nobody can craft them.</p>
<h3>The Purse</h3><div class="two"><div><ul><li><b>You craft it right at the start,</b> in your third quest.</li><li><b>It has its own slot</b> beside your armor. It also works anywhere in your bag.</li><li><b>All marks go in by themselves,</b> from quests, chests and enemies.</li><li><b>It is never full.</b> 100 copper turn into 1 silver by themselves, 100 silver into 1 gold.</li><li><b>Open it any time:</b> right-click it, or click it in its slot. You see your Copper, Silver and Gold Marks, and you can take some out for a friend.</li><li><b>The marks belong to you, not to the Purse.</b> If it gets lost, craft a new one, and everything is still there.</li></ul></div><div>${recipe(N['firstmark:purse'].recipes[0], 'firstmark:purse')}</div></div>
<h3>When you die: the Money Amulet</h3><div class="two"><div><ul><li><b>If you die, you lose ${M.coins.lost}% of your marks.</b> They are gone. It counts all you have, in the Purse and in your bag.</li><li><b>With the Money Amulet you keep everything.</b> Wear it in your amulet slot.</li><li><b>It never breaks,</b> and it stays on you when you die.</li><li><b>You can craft it in world 1,</b> as soon as you have been in the Root Cellar.</li></ul></div><div>${recipe(N['firstmark:money_amulet'].recipes[0], 'firstmark:money_amulet')}</div></div>
<p style="max-width:70ch"><b>Two things to spend them on:</b> buy the materials you need in a shop, or try your luck at the gacha.</p>
<p style="max-width:70ch"><b>You never need marks to get on.</b> No quest, no door, no portal and no recipe asks for them. They help you save work, and with luck you skip some of it.</p>
<h3>Where they come from</h3><table class="stack"><thead><tr><th>World</th><th>A quest</th><th>A dungeon chest</th><th>A miniboss</th><th>The final boss</th><th>All in all</th></tr></thead><tbody>${all.map(w => { const q = Object.values(c(w).quest); return `<tr><td>${w.n}. ${esc(w.name)}</td><td data-l="A quest">${money(Math.min(...q))} to ${money(Math.max(...q))}</td><td data-l="A dungeon chest">${money(c(w).chest)}</td><td data-l="A miniboss">${money(c(w).mini[0])}</td><td data-l="The final boss">${money(c(w).boss[0])}</td><td data-l="All in all"><b>${money(sum(w))}</b></td></tr>`; }).join('')}</tbody></table>
<p style="max-width:70ch">You also find some in wrecks and heaps, and enemies drop a few now and then. A miniboss or boss you have beaten before pays half. Prices grow just like your income, so old savings help a bit, but they never skip a whole world.</p>
<h2 style="margin-top:40px">Shops: marks for materials</h2><p class="lead">In every world two to four people sell you materials you would otherwise have to mine, farm, fish or hunt. ${all.reduce((a, w) => a + c(w).shops.reduce((x, s) => x + s[1].length, 0), 0)} offers in all.</p><ul style="max-width:70ch"><li><b>You can buy everything right away,</b> also what you have never mined yourself.</li><li><b>As much as you can pay for.</b> Shops have no daily limit. Shift-click buys a whole stack.</li><li><b>You can sell what you have too much of.</b> You get ${M.coins.sell}% of the price. Each person buys from you up to a fixed sum a day: ${money(c(all[0]).purse)} in world 1, ${money(c(all[10]).purse)} in world 11.</li><li><b>Nobody skips a quest.</b> Every dungeon has a miniboss with something you need, and that is never for sale.</li><li><b>You cannot get stuck.</b> Shops only take things you can always gather again. They never take keys, boss parts or gear.</li><li><b>Never for sale:</b> what a miniboss or boss drops, keys, the item that calls the boss, and pieces of a portal.</li><li>If you spend all your marks on materials, they pay for a third to a half of the gathering in that world.</li></ul>
<h2 style="margin-top:40px">Gacha</h2><p class="lead">In every world one of the eleven Lucky brothers and sisters has a big machine full of capsules, always in the same red and white tent.</p>
<ol style="max-width:70ch"><li><b>Pick a banner:</b> Material, Book or Gear.</li><li><b>Pull</b> once or ten times. You put in marks and pull the lever.</li><li><b>Watch the light.</b> The capsule glows before it opens: white, green, blue or gold. Gold is legendary.</li></ol>
<table class="stack" style="max-width:700px"><thead><tr><th>Prize</th><th>Light</th><th>Chance</th><th>For sure</th></tr></thead><tbody>${c(all[0]).banners[0].rows.map(([r, p]) => `<tr><td><b>${r}</b></td><td data-l="Light"><span class="light ${r.toLowerCase()}">${M.coins.light[r]}</span></td><td data-l="Chance">${p}%</td><td data-l="For sure">${r === 'Rare' ? `at least one, or something better, in every ${M.coins.sure[r]} pulls` : r === 'Legendary' ? `at the latest your ${M.coins.sure[r]}th pull` : 'no'}</td></tr>`).join('')}</tbody></table>
<ul style="max-width:70ch"><li><b>You pick your big prize.</b> On the Book, the Gear and the Weapon Banner you choose what you want most, for example the set weapon of your class or one special weapon. ${M.coins.picked}% of all legendary pulls are exactly that. If not, your next legendary is.</li><li><b>In ten pulls</b> you have a chance of ${ten}% for something legendary.</li><li><b>The machine counts for you.</b> It shows how many pulls are left until the sure prize. Every banner has its own count, and it goes on in the next world.</li><li><b>No blanks.</b> Every pull gives something useful. On average it is worth about what it costs.</li><li><b>Nothing twice.</b> Gear you already have does not come again, you get something else.</li><li><b>Pulled counts as crafted.</b> If a quest wants you to craft a weapon and you pulled it, that part is done.</li><li><b>Bosses stay bosses.</b> You never pull a key, a boss part, level 5 or a piece of a portal.</li></ul>
${all.map(w => `<h2 style="margin-top:40px">${w.n}. ${esc(w.name)}</h2><h3>Shops</h3>${shops(w)}<h3>Gacha</h3>${bannerCards(w)}`).join('')}
<p class="soft">No extra mod. The Copper Mark and the shops are already in the game today. New are the Silver Mark, the Gold Mark, the purse, the prices and the gacha.</p>`;
}
// --- getting around ---
const stopBox = w => { const s = M.travel.stops[w.id]; return `<h3>Getting around: the ${esc(s.name)}</h3><p>${esc(s.look)} ${esc(s.extra)} One stands in the town and in front of every dungeon. Light its lamp with a torch, and you can always come back.</p>`; };
function travelPart() {
  const T = M.travel;
  return `<h2>Getting around</h2><p class="lead">Long ago lamps burned along every road, in all eleven worlds. They went out. You light them again, and every lit lamp takes you to every other one.</p>
<ol style="max-width:70ch"><li><b>Find a Waystation.</b> One stands in every town, in front of every dungeon and at every place worth a search. On your map they are grey as long as they are dark.</li><li><b>Light its lamp</b> with a torch. It turns golden, and it stays lit for everybody.</li><li><b>Click a lit lamp</b> and choose another one on the map. You are there, for free, as often as you like.</li></ol>
<h3>How far you can go</h3><table class="stack"><thead><tr><th>With</th><th>From</th><th>To</th></tr></thead><tbody>
<tr><td><b>A lit Waystation</b></td><td data-l="From">right there</td><td data-l="To">every lit Waystation of this world</td></tr>
<tr><td><b>The big one in a town</b></td><td data-l="From">right there</td><td data-l="To">also to the towns of all worlds you have been to</td></tr>
<tr><td><b>${lnk('firstmark:return_stone')}</b>, from world 1 on</td><td data-l="From">anywhere</td><td data-l="To">back to your last Waystation, or to the town</td></tr>
<tr><td><b>${lnk('workshop:travel_stone')}</b>, from world 3 on</td><td data-l="From">anywhere</td><td data-l="To">every lit Waystation of the world you are in</td></tr>
<tr><td><b>${lnk('firstmark:home_lamp')}</b>, from world 1 on</td><td data-l="From">your home</td><td data-l="To">like every other Waystation. You can put up as many as you like and name them</td></tr></tbody></table>
<h3>Good to know</h3><ul style="max-width:70ch"><li><b>Your friends come along</b> if they stand in the ring of light around you. So do your animals and what you ride.</li><li><b>It is safe there.</b> Within ${T.safe} blocks of a lit lamp no enemies appear.</li><li><b>You stand still for ${T.hold} seconds.</b> If something hits you, it stops. So nobody jumps out of a fight. A stone needs a minute until it works again.</li><li><b>Nobody skips anything.</b> The lamp stands in front of the locked door, not behind it. And you only get to worlds you have reached through their portal yourself.</li></ul>
<h2 style="margin-top:40px">Gliders</h2><p class="lead">You glide from world 1 on, and your glider gets better on the way.</p><table class="stack"><thead><tr><th>Glider</th><th>Where you can make it</th><th>What it does</th></tr></thead><tbody>${T.gliders.map(([i, ws]) => `<tr><td><b>${lnk(i)}</b></td><td data-l="Where you can make it">World ${ws.map(w => W[w].n).join(', ').replace(/, (\d+)$/, ' or $1')}</td><td data-l="What it does">${esc(N[i].text)}</td></tr>`).join('')}</tbody></table>
<p style="max-width:70ch"><b>In a group of three worlds you make it in the first one you visit.</b> It is the same glider everywhere, only the materials are different. You make the Silk Glider out of your Paper Glider, and the Storm Glider out of your Silk Glider. The Sky Wings need no older one.</p><details><summary>All recipes for gliders</summary><div class="cards">${T.gliders.flatMap(([i, ws]) => ws.map(w => `<div><p><b>World ${W[w].n}, ${esc(W[w].name)}</b></p>${recipe(W[w].nodes.find(n => n.id === i).recipes[0], i)}</div>`)).join('')}</div></details>
<h2 style="margin-top:40px">Pins on the map</h2><p class="lead">Open the map with M. Right-click a spot and you have a pin there. That already works today.</p><ul style="max-width:70ch"><li><b>New: you see your pins in the world,</b> as a thin beam of light with a name and how far it is.</li><li><b>Give them a color and a name,</b> and switch them on and off.</li><li><b>Share a pin</b> with your friends with one click.</li><li><b>Some come by themselves:</b> the town, portals, Waystations, dungeons you have found, your quest, and the place where you died.</li><li>A pin shows you the way. Only a lit lamp takes you there.</li></ul>
<h2 style="margin-top:40px">What Waystations look like</h2><p class="lead">The golden light is the same everywhere, so you always know it. The rest belongs to the world.</p><table class="stack"><thead><tr><th>World</th><th>Waystation</th><th>What it does there besides</th></tr></thead><tbody>${real().map(w => { const s = T.stops[w.id]; return `<tr><td>${w.n}. ${esc(w.name)}</td><td data-l="Waystation"><b>${esc(s.name)}</b><br>${esc(s.look)}</td><td data-l="Besides">${esc(s.extra)}</td></tr>`; }).join('')}</tbody></table>
<h3>How to make the stones and the lamp</h3><div class="cards">${T.stones.map(([i]) => `<div>${recipe(N[i].recipes[0], i)}<p>${esc(N[i].text)}</p></div>`).join('')}</div>`;
}
// --- special weapons ---
const WAYS = { boss: 'Beat a boss', chest: 'Find a chest', craft: 'Craft it', quest: 'Do a side quest', trade: 'Trade with somebody' };
const forWhom = k => M.classes.find(c => c.ids.includes(k) || k === 'shield' && c.name === 'Guardian')?.name;
/** The one way to get a special weapon. */
function wayTo(w, u) {
  const spot = () => `<button class="lnk" data-p="${w.id}/${u.where}">${esc(P[w.id + '/' + u.where].name)}</button>`, who = id => { const p = w.people.find(p => p.id === id); return `${esc(p.name)}, ${esc(p.job)}`; };
  if (u.way === 'boss') return `<p><b>How you get it:</b> beat ${esc(P[w.id + '/' + u.where].boss)} in ${spot()}. You always get it the first time.</p>`;
  if (u.way === 'chest') return `<p><b>How you get it:</b> it lies in a chest in ${spot()}.</p>`;
  if (u.way === 'quest') { const q = w.quests.find(q => q.id === u.where); return `<p><b>How you get it:</b> from ${who(q.by)}, for the quest “${esc(q.name)}”: ${esc(q.tasks.map(t => t.text).join(' '))}</p>`; }
  if (u.way === 'trade') return `<p><b>How you get it:</b> only from ${who(u.where)}. Bring ${u.wants.map(([i, n]) => `${n} ${lnk(i)}`).join(' and ')}.</p><p class="says">“${esc(u.says)}”</p>`;
  return `<p><b>How you get it:</b> you craft it.</p>${recipe(u.r, u.id)}`;
}
const rareCard = (w, u) => `<div class="r" id="rare-${u.id.replace(':', '-')}"><b>${esc(u.name)}</b> <span class="soft">${esc(u.type)}, for ${forWhom(u.kind) ? 'the ' + esc(forWhom(u.kind)) : 'everybody'}</span><p>${esc(u.text)}</p>${wayTo(w, u)}${u.was !== u.name ? `<p class="soft">Today: ${esc(u.was)}</p>` : ''}</div>`;
const rareIn = (w, p) => w.uniques.filter(u => (u.way === 'boss' || u.way === 'chest') && u.where === p.id).map(u => `<p><b>Special weapon: ${esc(u.name)}</b> (${esc(u.type)}, ${esc(u.rarity || '')} ${esc(u.clazz || '')})<br>${esc(u.text)} ${u.way === 'boss' ? 'The first time you win: yours if it is for your class, else a free pull on the Weapon Banner.' : 'It lies in a chest here.'}</p>`).join('');
const rareBox = w => `<h3>Special weapons in this world</h3><p>Each is for one class. You do not need them, but each has its own skill. They have no levels.</p><details><summary>${w.uniques.length} special weapons and how you get them</summary><div class="cards">${w.uniques.map(u => rareCard(w, u)).join('')}</div></details>`;
function rarePart() {
  const all = real().flatMap(w => w.uniques.map(u => ({ w, u }))), count = k => all.filter(x => x.u.way === k).length;
  return `<h2 style="margin-top:40px">${all.length} special weapons</h2><p class="lead">These come on top of the ${real().reduce((a, w) => a + w.weapons.length, 0)} weapons of the sets. You do not need them to get on. Each has its own gimmick, and there is one sure way to get it. With a lot of luck, you also pull one from the gacha.</p>
<table class="stack" style="max-width:640px"><thead><tr><th>How</th><th>How many</th><th>What it means</th></tr></thead><tbody>${[['boss', 'Every boss and miniboss has exactly one. You get it the first time you win.'], ['chest', 'It always lies in the chest of that place.'], ['craft', 'The recipe takes something from a dungeon chest.'], ['quest', 'A person gives it to you for a side quest.'], ['trade', 'Only one person has it, and they want something for it.']].map(([k, t]) => `<tr><td><b>${WAYS[k]}</b></td><td data-l="How many">${count(k)}</td><td data-l="Means">${t}</td></tr>`).join('')}</tbody></table>
<p style="max-width:70ch"><b>They have no levels.</b> You do not upgrade them. Each has one fixed strength, that of its world's set at level 1. Your main weapon is always the one from the set: at level 5 it hits ${Math.round((real()[0].power.weapon[4] / real()[0].power.weapon[0] - 1) * 100)}% harder. You use a special weapon for what it can do. <b>You can enchant them</b> like any other weapon of their kind.</p>
${real().map(w => `<h3>${w.n}. ${esc(w.name)}</h3><div class="cards">${w.uniques.map(u => rareCard(w, u)).join('')}</div>`).join('')}`;
}
// --- storage ---
const metalList = l => l.map(([i, n]) => `${n} ${lnk(i)}`).join(', ').replace(/, (?=[^,]*$)/, ' and ');
/** The metal in a dungeon, beside what lies only there. */
const metalIn = (w, p) => { const s = M.loot.worlds[w.id]?.[p.id]; return s ? `<p><b>Metal here:</b> ${metalList(s[0])} in the chests. The miniboss drops ${metalList(s[1])}.</p>` : ''; };
const metalFrom = i => { const l = real().flatMap(w => Object.entries(M.loot.worlds[w.id]).filter(([, s]) => s.some(x => x.some(([j]) => j === i))).map(([d]) => `<button class="lnk" data-p="${w.id}/${d}">${esc(P[w.id + '/' + d].name)}</button>`)); return l.length ? `<p><b>Also in dungeons:</b> ${l.join(', ')}</p>` : ''; };
const storeCard = i => `<div>${recipe(N[i].recipes[0], i)}<p>${esc(N[i].text)}</p></div>`;
const storeBox = w => { const s = M.storage.toms.find(s => s.world === w.id), c = M.storage.chests.find(([i]) => i.startsWith(w.id + ':')); return s ? `<h3>Better storage in this world</h3><p>${esc(s.does)}</p><p>Also a bigger chest: ${lnk(c[0])}, ${c[1]} slots, ${2 * c[1]} as a double one.</p><details><summary>${plural(s.main.length + s.more.length + 1, 'recipe')} for your storage</summary><div class="cards">${[c[0], ...s.main, ...s.more].map(storeCard).join('')}</div></details>` : ''; };
function storePage() {
  const S = M.storage;
  return `<h2>Storage</h2><p class="lead">You carry a backpack. At home you have chests, and one screen that shows what is in all of them. Everything gets better in worlds 1, 2 and 3.</p>
<h2 style="margin-top:40px">Backpack</h2><p class="lead">You get your first backpack when you choose your class, and you keep it. Worlds 1, 2 and 3 each have one upgrade for it, made of the metal of that world. You put them on at the forge, one after the other. Everything inside stays where it is. After world 3 it is as big as it gets.</p><table class="stack" style="max-width:760px"><thead><tr><th>Backpack</th><th>Slots for items</th><th>Extras</th></tr></thead><tbody><tr><td>The first one, leather</td><td data-l="Slots for items">${M.storage.first[0]}</td><td data-l="Extras">${M.storage.first[1]}</td></tr>${M.storage.steps.map(([i, n, x]) => `<tr><td>${lnk(i)}</td><td data-l="Slots for items">${n}</td><td data-l="Extras">${x}</td></tr>`).join('')}</tbody></table><p class="soft">Extras are things you build into it, like a crafting table, a furnace or a magnet.</p><div class="cards">${M.storage.steps.map(([i]) => `<div>${recipe(N[i].recipes[0], i)}</div>`).join('')}</div>
<h2 style="margin-top:56px">Bigger chests</h2><p class="lead">Worlds 1, 2 and 3 each have a bigger chest, made out of the last one. Two of the same kind side by side become a double chest.</p><table class="stack" style="max-width:760px"><thead><tr><th>Chest</th><th>Slots</th><th>Slots as a double chest</th></tr></thead><tbody>${[['minecraft:chest', S.wood], ...S.chests].map(([i, n]) => `<tr><td>${i === 'minecraft:chest' ? 'Wooden Chest' : lnk(i)}</td><td data-l="Slots">${n}</td><td data-l="Double">${2 * n}</td></tr>`).join('')}</tbody></table><div class="cards">${S.chests.map(([i]) => storeCard(i)).join('')}</div>
<h2 style="margin-top:56px">All chests on one screen</h2><p class="lead">The screen has no room of its own. It shows the room in your chests, so you get more by adding more or bigger chests.</p><ol style="max-width:70ch"><li><b>Put your chests side by side.</b></li><li><b>Put an Inventory Connector on them.</b> Now they are one big storage.</li><li><b>Put a Storage Terminal on the connector.</b> It shows everything in one list with a search field.</li></ol><p>It needs no power. Chests up to 16 blocks away from the connector join in, as long as they touch each other. From world 2 on, cables reach further.</p>
<table class="stack"><thead><tr><th>World</th><th>What you can do from then on</th><th>What you build</th></tr></thead><tbody>${S.toms.map(s => `<tr><td><b>${W[s.world].n}. ${esc(W[s.world].name)}</b></td><td data-l="What you can do">${esc(s.does)}</td><td data-l="What you build">${s.main.map(lnk).join('<br>')}</td></tr>`).join('')}</tbody></table>
${S.toms.map(s => `<h2 style="margin-top:40px">Recipes of world ${W[s.world].n}: ${esc(W[s.world].name)}</h2><div class="cards">${s.main.map(storeCard).join('')}</div>${s.more.length ? `<details><summary>${s.more.length} small things you can add</summary><div class="cards">${s.more.map(storeCard).join('')}</div></details>` : ''}`).join('')}
<p class="soft">These come from the mod Tom's Simple Storage. Its own recipes ask for ender pearls, quartz, glowstone, diamonds and netherite. None of that is in here any more.</p>`;
}
// --- farming ---
const FARMS = ['firstmark', 'museum', 'workshop'];
const farmBox = w => FARMS.includes(w.id) ? `<h3>Better farming tools in this world</h3><p>${w.n === 3 ? 'These are the best ones in the whole game. You make them out of your brass ones.' : w.n === 2 ? 'You make them out of the ones from world 1.' : 'First copper and iron, then steel.'}</p><details><summary>${M.farm.steps.flatMap(t => t.steps).filter(s => s.world === w.id).length} tools with their recipes</summary><div class="cards">${M.farm.steps.flatMap(t => t.steps.filter(s => s.world === w.id)).map(farmCard).join('')}</div></details>` : '';
const farmCard = s => `<div>${recipe(N[s.id].recipes[0], s.id)}<p>${esc(N[s.id].text)}</p></div>`;
function farmPage() {
  const cell = (t, w) => t.steps.filter(s => s.world === w).map(s => `${lnk(s.id)}<br>${s.area}${s.more ? `<br><span class="soft">${s.more}</span>` : ''}`).join('<br>');
  return `<h2>Farming</h2><p class="lead">Your farm gets better in worlds 1, 2 and 3. After world 3 you have the best one there is, and you keep it.</p>
<table class="stack"><thead><tr><th>Tool</th>${FARMS.map(w => `<th>World ${W[w].n}${w === 'workshop' ? ', the best' : ''}</th>`).join('')}</tr></thead><tbody>${M.farm.steps.map(t => `<tr><td><b>${esc(t.name)}</b><br><span class="soft">${esc(t.does)}</span></td>${FARMS.map(w => `<td data-l="World ${W[w].n}">${cell(t, w)}</td>`).join('')}</tr>`).join('')}</tbody></table>
<h2 style="margin-top:40px">Also for the farm</h2><div class="cards">${M.farm.also.map(i => farmCard({ id: i })).join('')}</div>
${FARMS.map(w => `<h2 style="margin-top:40px">Recipes of world ${W[w].n}: ${esc(W[w].name)}</h2><div class="cards">${M.farm.steps.flatMap(t => t.steps.filter(s => s.world === w)).map(farmCard).join('')}</div>`).join('')}
<p class="soft">Copper and iron come from the mod TONI's Farming Expansion as they are. Steel, Clock Brass and Tack Steel are ours, added to the mod. They take the place of its gold, diamond and netherite versions, or a few diamonds in world 1 would skip everything.</p>`;
}
// --- enchanting ---
const ROMAN = ['', 'I', 'II', 'III', 'IV', 'V'], upTo = n => n === 1 ? 'One level' : `Up to level ${ROMAN[n]}`;
const enchantLine = (w, e) => `<div class="r"><b>${esc(e.name)}</b> <span class="soft">${upTo(e.levels)}</span><p>${esc(e.gives)}</p><p class="soft">For: ${esc(e.on)}</p><p>Free book in: <button class="lnk" data-p="${w.id}/${e.place}">${esc(P[w.id + '/' + e.place].name)}</button></p></div>`;
const enchantBox = w => `<h3>Enchanted books in this world</h3><p>You can pick every enchantment at the table from the start. These books are a gift on top: they hold the highest level, and at an Anvil you put them on without paying any experience.</p><div class="cards">${M.enchant.worlds[w.id].map(e => enchantLine(w, e)).join('')}</div>`;
const bookIn = (w, p) => M.enchant.worlds[w.id].filter(e => e.place === p.id).map(e => `<p><b>Enchanted book: ${esc(e.name)}${e.levels > 1 ? ' ' + ROMAN[e.levels] : ''}</b><br>${esc(e.gives)} Put it on at an Anvil, it costs no experience.</p>`).join('');
/** What a level of an enchantment asks for: [level you need, levels you pay]. */
const enchantPrice = (l, most) => M.enchant.price[l === most ? 2 : l === 1 ? 0 : 1];
/** A working picture of the new menu: a window like those of Minecraft, with a slot for the item and the bag below. */
function enchantMenu() {
  const E = M.enchant, all = [...E.basic, ...real().flatMap(w => E.worlds[w.id])], box = $('#em'), S = { item: '', q: '', have: 30, shelves: 15, on: {}, want: {}, info: '' };
  const names = { ...E.kinds, shield: 'Shield', helmet: 'Helmet', chestplate: 'Chestplate', leggings: 'Leggings', boots: 'Boots', pickaxe: 'Pickaxe', axe: 'Axe', shovel: 'Shovel', hoe: 'Hoe', rod: 'Fishing Rod' }, bag = Object.keys(names).filter(k => all.some(e => e.kinds.includes(k)));
  const on = () => S.on[S.item] || {}, step = (l, most) => l === most ? 2 : l === 1 ? 0 : 1, open = (l, most) => S.shelves >= E.shelves[step(l, most)], fits = () => all.filter(e => e.kinds.includes(S.item)), other = n => E.apart.map(p => p.includes(n) ? p.find(x => x !== n) : '').find(Boolean);
  const bill = () => fits().filter(e => (S.want[e.name] || 0) > (on()[e.name] || 0)).map(e => enchantPrice(S.want[e.name], e.levels)), pick = (n, l) => { if (l) { S.want[n] = l; delete S.want[other(n)]; } else delete S.want[n]; };
  const slot = (k, tag = 'button', more = '') => `<${tag} class="slot${k && Object.keys(S.on[k] || {}).length ? ' glow' : ''}" ${more} ${k ? `title="${esc(names[k])}" aria-label="${esc(names[k])}"` : ''}>${k ? `<img src="${E.icons[k]}" alt="">` : ''}</${tag}>`;
  box.innerHTML = `<div class="mc"><div class="mct"><b>Enchant</b><span class="shelf"><img src="${E.icons.bookshelf}" alt="Bookshelves"><b></b></span></div><div class="mcm"><div class="in"></div><div class="mcr"><input type="search" placeholder="Search..." aria-label="Search enchantments"><div class="mcs"></div></div></div><div class="info"></div><div class="mcb"><button class="max">All</button><button class="go"></button></div><b>Inventory</b><div class="bag"></div></div>
<div class="knobs"><b>Only for trying it out</b><label>Your level <input type="number" min="0" max="99" value="30"></label><label>Bookshelves <input type="range" min="0" max="15" value="15"></label></div>`;
  const list = $('.mcs', box), draw = () => {
    const q = S.q.toLowerCase(), b = bill(), pay = b.reduce((a, x) => a + x[1], 0), need = Math.max(pay, ...b.map(x => x[0])), ok = b.length && S.have >= need, less = Object.keys(on()).some(n => (S.want[n] || 0) < on()[n]);
    $('.in', box).innerHTML = slot(S.item, 'button', 'data-out'); $('.bag', box).innerHTML = [...Array(36)].map((_, i) => { const k = bag[i]; return k && k !== S.item ? slot(k, 'button', `data-k="${k}"`) : '<span class="slot"></span>'; }).join('');
    list.innerHTML = !S.item ? '<p>Click an item in your inventory.</p>' : fits().filter(e => (e.name + ' ' + e.gives).toLowerCase().includes(q)).map(e => { const l = S.want[e.name] || 0, next = l < e.levels, may = next && open(l + 1, e.levels); return `<div class="${l ? 'on' : may ? '' : 'off'}" data-t="${esc(e.name)}: ${esc(e.gives)}${next && !may ? ` The next level needs ${E.shelves[step(l + 1, e.levels)]} bookshelves.` : ''}"><button data-e="${esc(e.name)}" data-l="${l - 1}" ${l ? '' : 'disabled'} aria-label="${esc(e.name)} one level less">−</button><span>${esc(e.name)} ${l ? ROMAN[l] : ''}</span><button data-e="${esc(e.name)}" data-l="${l + 1}" ${may ? '' : 'disabled'} aria-label="${esc(e.name)} one level more">+</button></div>`; }).join('') || '<p>Nothing found.</p>';
    $('.shelf b', box).textContent = S.shelves; $('.info', box).textContent = S.info || 'Point at an enchantment to see what it does.';
    const go = $('.go', box); go.disabled = !(ok || !b.length && less); go.innerHTML = b.length ? `Enchant: <i class="${S.have >= pay ? '' : 'no'}">${pay}</i> ${pay === 1 ? 'level' : 'levels'}, needs <i class="${S.have >= need ? '' : 'no'}">${need}</i>` : less ? 'Take off, free' : 'Enchant'; $('.max', box).disabled = !S.item;
  };
  $('input[type=number]', box).oninput = e => { S.have = +e.target.value || 0; draw(); }; $('input[type=search]', box).oninput = e => { S.q = e.target.value; draw(); };
  $('input[type=range]', box).oninput = e => { S.shelves = +e.target.value; for (const x of fits()) while (S.want[x.name] > (on()[x.name] || 0) && !open(S.want[x.name], x.levels)) pick(x.name, S.want[x.name] - 1); draw(); };
  const tell = e => { const r = e.target.closest('[data-t]'); if (r) { S.info = r.dataset.t; $('.info', box).textContent = S.info; } }; list.onmouseover = tell;
  list.onclick = e => { tell(e); const b = e.target.closest('button'); if (!b) return; pick(b.dataset.e, +b.dataset.l); const top = list.scrollTop; draw(); list.scrollTop = top; };
  $('.mc', box).addEventListener('click', e => { const s = e.target.closest('.slot'); if (!s) return; if (s.dataset.k) S.item = s.dataset.k; else if ('out' in s.dataset) S.item = ''; else return; S.want = { ...on() }; S.info = ''; list.scrollTop = 0; draw(); });
  $('.max', box).onclick = () => { for (const e of fits()) if (!S.want[other(e.name)]) { let l = e.levels; while (l && !open(l, e.levels)) l--; if (l > (S.want[e.name] || 0)) pick(e.name, l); } draw(); };
  $('.go', box).onclick = () => { S.have -= bill().reduce((a, x) => a + x[1], 0); S.on[S.item] = { ...S.want }; $('input[type=number]', box).value = S.have; draw(); }; draw();
}
function enchantPage() {
  const all = real().flatMap(w => M.enchant.worlds[w.id].map(e => ({ ...e, w }))), own = kind => all.filter(e => e.kinds.includes(kind) && e.name !== 'More Experience'), [a, b, c] = M.enchant.price;
  return `<h2>Enchanting</h2><p class="lead">You pick exactly what you want. Nothing is random any more, and you need no lapis, only experience levels.</p>
<ol style="max-width:70ch"><li><b>Go to the Enchanting Table</b> in the first town. An Anvil stands beside it.</li><li><b>Put your item into the slot.</b> The list shows every enchantment that fits it, right from the start of the game.</li><li><b>Pick as many as you like,</b> each at the level you want. You see at once what it costs.</li><li><b>Press Enchant.</b> Later you can come back, add more or go higher.</li></ol>
<h3>Try the menu</h3><p>Click an item in the inventory, and it goes into the slot. Next to the window you can change your level and the bookshelves.</p><div id="em"></div>
<h3>Bookshelves decide how high you can go</h3><table class="stack" style="max-width:640px"><thead><tr><th>Around the table</th><th>You can pick</th></tr></thead><tbody><tr><td><b>${M.enchant.shelves[0]} to ${M.enchant.shelves[1] - 1} bookshelves</b></td><td data-l="You can pick">the first level of every enchantment</td></tr><tr><td><b>${M.enchant.shelves[1]} to ${M.enchant.shelves[2] - 1} bookshelves</b></td><td data-l="You can pick">also the levels in between</td></tr><tr><td><b>${M.enchant.shelves[2]} bookshelves, the full set</b></td><td data-l="You can pick">everything, up to the highest level</td></tr></tbody></table>
<ul style="max-width:70ch"><li><b>The table in the first town has ${M.enchant.town} of ${M.enchant.shelves[2]}.</b> You put up the missing ones yourself. The free spots show a see-through bookshelf.</li><li><b>They count for everybody,</b> so friends can fill it up together. The tables in all other towns count the same bookshelves.</li><li><b>You can also build your own</b> table with bookshelves at home, as in Minecraft.</li></ul>
<h3>What it costs</h3><p style="max-width:70ch">The three options you know from Minecraft: 1, 2 or 3 levels. There the first two ask for a different level every time, on average ${a[0]} and ${b[0]}. Here these numbers are fixed.</p><table class="stack" style="max-width:640px"><thead><tr><th>You pick</th><th>You need</th><th>It takes</th></tr></thead><tbody><tr><td>The highest level, like Sharpness V</td><td data-l="You need">level ${c[0]}</td><td data-l="It takes"><b>${c[1]} levels</b></td></tr><tr><td>A level in between, like Sharpness III</td><td data-l="You need">level ${b[0]}</td><td data-l="It takes"><b>${b[1]} levels</b></td></tr><tr><td>The first level, like Sharpness I</td><td data-l="You need">level ${a[0]}</td><td data-l="It takes"><b>${a[1]} level</b></td></tr></tbody></table>
<ul style="max-width:70ch"><li><b>Several at once:</b> the costs add up. You need the level of the most expensive one, and at least as many as you pay. Three highest ones need level ${c[0]} and take ${3 * c[1]}.</li><li><b>Already enchanted?</b> You only pay for what is new or higher. Taking something off is free, but gives nothing back.</li><li><b>The world does not matter.</b> With a full set of bookshelves every item takes every enchantment that fits it, up to the highest level, in world 1 too. The Anvil never says “Too Expensive”.</li><li><b>Only two pairs do not go together,</b> because they do the opposite: ${M.enchant.apart.map(p => p.join(' and ')).join(', ')}.</li><li><b>Levels here are Minecraft's experience levels,</b> the green bar. They have nothing to do with the levels of your set.</li><li><b>You never lose them.</b> When you make a new set, the forge moves all enchantments from your old one, for free.</li></ul>
<h3>What is in the list</h3><p style="max-width:70ch"><b>All ${M.enchant.basic.length + all.length} enchantments, from the start.</b> In every world you also find a few enchanted books. You do not need them, but they hold the highest level, and at an Anvil you put them on without paying any experience.</p>
<h2 style="margin-top:40px">What fits your weapon</h2><p class="lead">Besides the one for more damage, which every weapon has.</p><table class="stack"><thead><tr><th>Class</th><th>Weapon</th><th>Special enchantments</th></tr></thead><tbody>${M.classes.map(c => c.ids.map((k, i) => `<tr><td>${i ? '' : `<b>${esc(c.name)}</b>`}</td><td data-l="Weapon">${esc(M.enchant.kinds[k])}</td><td data-l="Special">${own(k).map(e => esc(e.name)).join(', ')}</td></tr>`).join('')).join('')}</tbody></table><p>This also goes for the special weapons: an extra hammer takes the same enchantments as the hammer of a set.</p>
<h2 style="margin-top:40px">Special enchantments, and where a free book lies</h2>${real().map(w => `<h3>${w.n}. ${esc(w.name)}</h3><div class="cards">${M.enchant.worlds[w.id].map(e => enchantLine(w, e)).join('')}</div>`).join('')}
<h2 style="margin-top:40px">Basic enchantments</h2><table class="stack"><thead><tr><th>Enchantment</th><th>For</th><th>What it does</th></tr></thead><tbody>${M.enchant.basic.map(e => `<tr><td><b>${esc(e.name)}</b><br><span class="soft">${upTo(e.levels)}</span></td><td data-l="For">${esc(e.on)}</td><td data-l="Does">${esc(e.gives)}</td></tr>`).join('')}</tbody></table>
<details><summary>${M.enchant.cut.length} enchantments of NeoEnchant+ we leave out</summary><ul>${M.enchant.cut.map(([n, why]) => `<li><b>${esc(n)}:</b> ${esc(why)}</li>`).join('')}</ul></details>
<p class="soft">${all.filter(e => !e.ours).length} special enchantments come from the mod NeoEnchant+, some with a plainer name. ${all.filter(e => e.ours).length + M.enchant.basic.filter(e => e.ours).length} are our own, because the mod has nothing for staffs, spellbooks, helpers and throwing knives. The menu comes from the mod Enchanting Infuser, only the costs are ours.</p>`;
}
/** What every class is for, with the measured numbers. All bars: longer is better. */
function balanceTable() {
  const now = M.balance.after, was = M.balance.today, all = Object.values(now).concat(Object.values(was)), most = Math.max(...all.map(x => x[0])), fast = Math.min(...all.map(x => x[1])), safe = Math.min(...all.map(x => x[2]));
  const bar = (v, o) => `<span class="bar"><i style="width:${Math.round(v * 100)}%"></i><u style="left:${Math.round(o * 100)}%"></u></span>`;
  const cells = id => { const n = now[id], o = was[id]; return `<td data-l="One boss">${bar(n[0] / most, o[0] / most)}</td><td data-l="Groups">${bar(fast / n[1], fast / o[1])}</td><td data-l="Staying alive">${bar(safe / n[2], safe / o[2])}</td>`; };
  return `<h2>What each class is good at</h2><p class="lead">No class is the best at everything. Your second weapon is for what your first one is not so good at.</p>
<table class="stack"><thead><tr><th>Class</th><th>Good at</th><th>Not so good at</th><th>First weapon</th><th>Second weapon</th></tr></thead><tbody>${M.classes.map(c => `<tr><td><b>${esc(c.name)}</b></td><td data-l="Good at">${esc(c.role[0])}</td><td data-l="Not so good at">${esc(c.role[1])}</td><td data-l="First weapon"><b>${c.weapons.map(esc).join(' and ')}</b><br>${esc(c.role[2])}</td><td data-l="Second weapon"><b>${esc(c.heavy)}</b><br>${esc(c.role[3])}</td></tr>`).join('')}</tbody></table>
<h3>Measured</h3><p class="lead">Longer is better. The bar is with the planned changes, the thin line is how it is in the game today. Each one is the average of the three skill paths.</p>
<table class="stack bars"><thead><tr><th>Weapon</th><th>Against one boss</th><th>Against groups</th><th>Staying alive</th></tr></thead><tbody>${M.classes.map(c => c.ids.map((id, i) => `<tr><td>${esc(i ? c.heavy : c.weapons[0])}<br><span class="soft">${esc(c.name)}</span></td>${cells(id)}</tr>`).join('')).join('')}</tbody></table>
<p class="soft">Measured once with a scripted player. The Swordsman is still too fast against groups, and the Assassin a bit. Fixes for both are written down but not measured.</p>`;
}
/** One world as a walk: every step shows what to get, what to make and whom to beat, each thing once and where it is first needed. */
function guide(id) {
  const w = W[id], mine = new Map(w.nodes.map(n => [n.id, n])), seen = new Set(), ups = Object.fromEntries(['weapon', 'armor', 'tools'].flatMap(t => [1, 2, 3, 4, 5].map(s => [t + s, levelItems(w, t, s)])));
  const collect = (ids, get, make) => {
    for (const i of ids) {
      const n = mine.get(i); if (!n || seen.has(i)) continue; seen.add(i);
      if (n.where !== undefined) { get.push(n); continue; }
      if (!n.recipes) continue;
      const r = n.recipes[0], tool = w.machines.find(m => m.how === r.how); if (tool) collect([tool.id], get, make); collect((i === w.id + ':set_weapon' ? own(w).flatMap(x => x.r.ins) : r.ins).map(x => x[0]), get, make); make.push(n);
    }
  };
  const item = n => `<li>${tile(n.id)}<span><b>${esc(n.name)}</b> <span class="soft">${KIND[n.kind] || ''}</span><br>${esc(n.text)}</span></li>`;
  const made = n => { if (n.id === w.id + ':set_weapon') return own(w).map(weaponCard).join(''); const u = w.upgrades.find(u => u.id === n.id); return `<div>${recipe(n.recipes[0], n.id)}<p>${u ? `<b>${TRACK[u.track]} level ${u.step}.</b> ${esc(u.gives)}` : esc(n.text)}</p></div>`; };
  const part = (get, make) => (get.length ? `<h4>Get</h4><ul class="get">${get.map(item).join('')}</ul>` : '') + (make.length ? `<h4>Make</h4><div class="cards">${make.map(made).join('')}</div>` : '');
  const fight = d => {
    const p = w.places.find(p => p.id === d.slice(5)), get = [], make = [];
    collect((p.need || []).filter(t => t.includes(':') && !t.startsWith('beat:')), get, make);
    const loot = w.nodes.filter(n => n.place === p.id && ['loot', 'miniboss', 'boss'].includes(n.kind)); loot.forEach(n => seen.add(n.id));
    return part(get, make) + `<div class="fight"><h4>${esc(p.name)}</h4><p>${esc(p.inside)}</p>${many(w, p)}<p><b class="red">${esc(p.boss)}:</b> ${esc(p.trick)}</p>${loot.length ? `<p><b>You get:</b></p><ul class="get">${loot.map(item).join('')}</ul>` : ''}${pile(w, p)}${metalIn(w, p)}${bookIn(w, p)}${rareIn(w, p)}${pay(w, p)}</div>`;
  };
  const main = w.quests.filter(q => q.kind === 'main'), sum = main.reduce((a, q) => a + q.xp, 0) || 1, start = before(w); let xp = 0;
  const told = (q, k) => {
    const get = [], make = [], done = q.tasks.flatMap(t => t.done), by = w.people.find(p => p.id === q.by); collect(done.filter(d => !d.startsWith('beat:')).flatMap(d => ups[d]?.length ? ups[d] : [d]), get, make);
    let up = ''; if (k !== undefined) { const a = levelAt(start + xp * w.xp / sum); xp += q.xp; const b = levelAt(start + xp * w.xp / sum); if (b > a) up = `<p class="lvl">You reach level ${b}: ${b - a} skill point${b - a > 1 ? 's' : ''} for your skill tree${b % 2 === 0 || b - a > 1 ? ' and half a heart more' : ''}.</p>`; }
    return `<section class="step ${q.kind}"><h3><i>${k === undefined ? (q.kind === 'class' ? '★' : '+') : k + 1}</i>${esc(q.name)}</h3><p class="says"><b>${esc(by.name)}, ${esc(by.job)}:</b> “${esc(q.says)}”</p><ul class="todo">${q.tasks.map(t => `<li>${esc(t.text)}</li>`).join('')}</ul><p class="pays"><b>You get:</b> ${w.uniques.filter(u => u.way === 'quest' && u.where === q.id).map(u => `the special weapon <b>${esc(u.name)}</b> (${esc(u.type)}, ${esc(u.rarity || '')} ${esc(u.clazz || '')}), `).join('')}${q.gives ? esc(q.gives) + ', ' : ''}${money(M.coins.worlds[w.id].quest[q.id])}, ${q.xp} XP</p>${up}${part(get, make)}${done.filter(d => d.startsWith('beat:')).map(fight).join('')}</section>`;
  };
  const steps = main.length ? main.map(told).join('') + `<h2 style="margin-top:40px">Side quests</h2><p class="lead">You can do these at any time.</p>` + w.quests.filter(q => q.kind !== 'main').map(q => told(q)).join('') : w.goals.map((g, k) => {
    const get = [], make = [], beat = g.done.filter(d => d.startsWith('beat:')); collect(g.done.filter(d => !d.startsWith('beat:')).flatMap(d => ups[d]?.length ? ups[d] : [d]), get, make); const body = part(get, make) + beat.map(fight).join('');
    return `<section class="step"><h3><i>${k + 1}</i>${esc(g.text)}</h3>${body}</section>`;
  }).join('');
  const keys = w.portals.length > 1 ? w.portals.map(p => p.light[0]) : []; keys.forEach(k => seen.add(k));
  const get = [], make = []; collect(w.nodes.filter(n => n.recipes && ['gear', 'food', 'part', 'block', 'key', 'machine'].includes(n.kind)).map(n => n.id), get, make);
  return `<h2>World ${w.n}: ${esc(w.name)}</h2><p class="lead">${esc(w.look)} ${esc(w.problem)}</p><p class="lead"><b class="red">Final boss: ${esc(w.boss)}</b></p>${free(w) ? `<p class="any3"><b>Worlds ${and(ns(group(w)))}: any order.</b> You need all three. They are equally hard, and their weapons, armor and tools are equally strong.</p>` : ''}<div class="you"><p><b>Your level${free(w) ? ' if you start here' : ''}</b>${levelAt(before(w))} → ${levelAt(before(w) + w.xp)}</p><p><b>${esc(w.gearset.name)} Set</b>Level 1 → 5</p><p><b>Skill points at the end</b>${levelAt(before(w) + w.xp) + extra(w)}</p></div>${w.people.length ? `<h4>Who gives you quests</h4><ul class="get">${w.people.map(p => `<li><span><b>${esc(p.name)}</b>, ${esc(p.job)}<br><span class="soft">${esc(p.where)}</span></span></li>`).join('')}</ul>` : '<p class="lead soft">The quests and people of this world are not written yet. Here are its steps.</p>'}${stopBox(w)}${setTable(w)}${enchantBox(w)}${rareBox(w)}${coinBox(w)}${farmBox(w)}${storeBox(w)}<h2 style="margin-top:40px">What you do, step by step</h2>${steps}`
    + (w.portals.length ? `<section class="step"><h3><i>→</i>${esc(w.portals[0].name)}</h3>${doorText(w)}${keys.length ? `<div class="cards">${keys.map(k => `<div>${recipe(N[k].recipes[0], k)}<p>${esc(N[k].text)}</p></div>`).join('')}</div>` : ''}</section>` : free(w) ? `<section class="step"><h3><i>→</i>When you have done worlds ${and(ns(group(w)))}: ${esc(gateOf(w).name)}</h3>${gateText(gateOf(w))}</section>` : '')
    + (make.length ? `<section class="step"><h3><i>+</i>Also good to make</h3>${part(get, make)}</section>` : '');
}
function guides() {
  $('#l-guide').innerHTML = `<div class="pick11" role="group" aria-label="World">${real().filter(w => group(w)[0] === w).map(w => { const b = group(w).map(v => `<button data-guide="${v.id}" style="--land:${v.sky};--on:${shade(v.sky) ? '#fff' : '#11161b'}"><b>${v.n}</b> ${esc(v.name)}</button>`).join(''); return free(w) ? `<span class="trio"><small>Any order</small>${b}</span>` : b; }).join('')}</div><div id="gl"></div>`;
  const open = id => { $('#gl').innerHTML = guide(id); for (const b of $$('.pick11 [data-guide]')) b.setAttribute('aria-pressed', b.dataset.guide === id); $('#l-guide').scrollTop = 0; };
  for (const b of $$('[data-guide]')) b.onclick = () => { switchTo('guide'); open(b.dataset.guide); };
  open('firstmark');
}
function arms() {
  const cls = Object.fromEntries(M.classes.flatMap(c => [...c.weapons.map(t => [t, c.name]), [c.heavy, c.name + ', later']])), sets = real();
  $('#l-weapons').innerHTML = `<h2>Weapons</h2><p class="lead">You start with the plain weapon of your class. Every world has a new one to craft, with matching armor. You level it up to 5 there, then you make the next one.</p>
<h3>Which class uses what</h3><table class="stack"><thead><tr><th>Class</th><th>Weapon</th><th>Second weapon, from world 4 on</th></tr></thead><tbody>${M.classes.map(c => `<tr><td><b>${esc(c.name)}</b><br><span class="soft">${esc(c.line)}</span></td><td data-l="Weapon">${c.weapons.map(esc).join(' and ')}</td><td data-l="From world 4 on">${esc(c.heavy)}</td></tr>`).join('')}</tbody></table><p>Every class can hold every weapon, but only your own one works with your skills.</p>
<h2 style="margin-top:40px">${sets.length} sets, one in every world</h2><p class="lead">These are your main weapons, ${sets.reduce((a, w) => a + w.weapons.length, 0)} in all. The sets of worlds 4, 5 and 6 are equally strong, and so are those of worlds 7, 8 and 9. Each one is best in its own world, because its powers fit what lives there and help you get around.</p>
<div class="cards wide">${sets.map(w => { const g = w.gearset; return `<div class="r"><h3 style="margin-top:4px">${tile2(w)} ${esc(g.name)} Set</h3><p class="soft">World ${w.n}, ${esc(w.name)}${w.family.was !== w.family.name ? `. Today: ${esc(w.family.was)}` : ''}</p><p><b>Weapon:</b> ${esc(g.weapon)}</p><p><b>Armor:</b> ${esc(g.armor)}</p><p>${esc(g.home)}</p>${g.explore ? `<p><b>For exploring:</b> ${esc(g.explore)}</p>` : ''}<p><button class="lnk" data-guide="${w.id}">See its five levels</button></p><details><summary>Recipes: ${w.weapons.map(x => esc(TYPE_NAME(x.name, g.name))).join(', ')}</summary>${weaponCards(w)}</details></div>`; }).join('')}</div>
${rarePart()}`;
  $('#l-skills').innerHTML = `<h2>Classes and skills</h2><p class="lead">You choose a class in the first ten minutes, at Marta's smithy. Press K for the skill tree. Every class has three paths with four skills. You can mix paths and spend your points again.</p>
${balanceTable()}<h2 style="margin-top:40px">The skill tree</h2>
<h3>First, for everybody</h3><p>${M.trunk.map(t => `<b>${esc(t.name)}</b> (${plural(t.cost, 'point')})`).join(', ')}</p>
${M.classes.map(c => `<h2 style="margin-top:36px;color:${esc(c.color)};filter:brightness(.8)">${esc(c.name)}</h2><p class="lead">${esc(c.line)} Weapon: ${c.weapons.map(esc).join(' and ')}, from world 4 on also ${esc(c.heavy)}.</p><div class="cards">${c.paths.map(b => `<div class="r"><h3 style="margin-top:2px">${esc(b.name)}</h3><ol>${b.skills.map(s => `<li><b>${esc(s.name)}</b> <span class="soft">${plural(s.cost, 'point')}</span><br>${esc(s.text)}</li>`).join('')}</ol></div>`).join('')}</div>`).join('')}`;
}
const plural = (n, w) => `${n} ${w}${n === 1 ? '' : 's'}`, TYPE_NAME = (name, set) => name.slice(set.length + 1);
const VIEWS = ['guide', 'decided', 'map', 'weapons', 'enchant', 'coins', 'farm', 'storage', 'skills', 'recipes', 'gear', 'portals', 'today'];
function switchTo(v) {
  for (const n of VIEWS) { const b = $('#v-' + n); n === v ? b.setAttribute('aria-current', 'true') : b.removeAttribute('aria-current'); if (n !== 'map') $('#l-' + n).hidden = n !== v; }
  $('.zoom').hidden = side.hidden = v !== 'map'; if (v === 'today' && !$('#l-today').src) $('#l-today').src = 'today.html';
  if (location.hash.slice(1) !== v) history.replaceState(null, '', '#' + v);
}
for (const n of VIEWS) $('#v-' + n).onclick = () => switchTo(n);
$('#q').addEventListener('input', () => {
  const t = $('#q').value.trim().toLowerCase(), hits = $('#hits'); if (t.length < 2) { hits.hidden = true; return; }
  const near = (n, more = '') => n.toLowerCase().includes(t) ? 0 : more.toLowerCase().includes(t) ? 1 : 9;
  const all = [...real().flatMap(w => w.uniques.map(u => [near(u.name, u.was + ' ' + u.text), 'r', u.id, u.name, 'Special weapon, ' + w.name])), ...real().flatMap(w => w.weapons.map(x => [near(x.name), 'i', w.id + ':set_weapon', x.name, w.name])), ...Object.values(N).map(n => [near(n.name, n.text), 'i', n.id, n.name, W[box[n.id]?.w]?.name || '']), ...Object.entries(P).map(([k, p]) => [Math.min(near(p.name, p.was || ''), near(p.boss || '-')), 'p', k, p.name, `${p.boss ? p.boss + ', ' : ''}${W[k.split('/')[0]].name}`])].filter(h => h[0] < 9).sort((a, b) => a[0] - b[0]).slice(0, 40);
  hits.innerHTML = all.map(([, k, id, n, s]) => `<button data-${k}="${esc(id)}">${esc(n)}<small>${esc(s)}</small></button>`).join('') || '<p style="padding:0 12px">Nothing found</p>'; hits.hidden = false;
});
$('#q').addEventListener('keydown', e => { if (e.key === 'Enter') $('#hits button')?.click(); if (e.key === 'Escape') $('#hits').hidden = true; });
document.addEventListener('click', e => {
  if (!e.target.closest('.find')) $('#hits').hidden = true;
  const inMap = e.target.closest('#stage'); if (inMap && moved > 5) return;
  const t = e.target.closest('[data-i],[data-w],[data-p],[data-g],[data-r],[data-close]'); if (!t) { if (e.target === view && sel) clear(); return; }
  const d = t.dataset; if (t.closest('#hits')) $('#hits').hidden = true;
  if ('close' in d) { if (matchMedia('(max-width:1000px)').matches) { side.classList.add('shut'); sel = null; light(); } else clear(); return; }
  if (d.r) { switchTo('weapons'); return $(`#l-weapons #rare-${d.r.replace(':', '-')}`)?.scrollIntoView({ block: 'center' }); }
  if (d.i) openItem(d.i, !inMap); else if (d.p) openPlace(d.p); else openWorld(d.w || d.g, !inMap || T.k < .19);
});

(async () => {
  try { M = await (await fetch('plan.json')).json(); } catch (e) { $('#wait').textContent = 'The plan did not load. Reload the page.'; return; }
  W = Object.fromEntries([...M.worlds, ...M.gates].map(w => [w.id, w])); for (const w of [...M.worlds, ...M.gates]) { for (const n of w.nodes) if (!N[n.id] || n.id.startsWith(w.id)) N[n.id] = n; for (const p of w.places) P[w.id + '/' + p.id] = p; }
  await document.fonts?.ready; build(); lists(); arms(); guides(); $('#l-decided').innerHTML = M.decided; $('#l-enchant').innerHTML = enchantPage(); enchantMenu(); $('#l-farm').innerHTML = farmPage(); $('#l-storage').innerHTML = storePage(); $('#l-coins').innerHTML = coinPage(); $('#wait').remove(); start(); fit(); if (!VIEWS.includes(location.hash.slice(1))) switchTo('guide');
  const go = () => { const h = location.hash.slice(1); if (VIEWS.includes(h)) switchTo(h); }; go(); addEventListener('hashchange', go);
  let last = view.clientWidth; new ResizeObserver(() => { if (view.clientWidth && Math.abs(view.clientWidth - last) > 40) { last = view.clientWidth; if (!sel) again(); } }).observe(view);
})();
