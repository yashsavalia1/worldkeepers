// Draws map.json (from tools/questmap.py): a card per quest, a field per world, a line per "this opens that".
const $ = (s, e = document) => e.querySelector(s), $$ = (s, e = document) => [...e.querySelectorAll(s)];
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const view = $('#view'), stage = $('#stage'), side = $('#side');
const CW = 320, GAP = 44, COL = CW + 70, TOP = 170, PAD = 40;
const night = new Set(); let M, Q, P, B, W, pos = {}, area = {}, size = [1, 1], T = { x: 0, y: 0, k: .1 }, sel = null, lit = null, filter = 'all';

const plural = (n, w) => `${n} ${w}${n === 1 ? '' : 's'}`;
const lnk = (kind, id, text) => `<button class="lnk" data-${kind}="${esc(id)}">${esc(text)}</button>`;
const quest = id => Q[id] ? lnk('q', id, Q[id].name) : esc(id);
const person = id => P[id] ? lnk('p', id, P[id].name) : esc(id);
const boss = id => B[id] ? lnk('b', id, B[id].name) : esc(id);
const TYPE = { main: 'Main story', world: 'Side quest', class: 'Class quest', discovery: 'Discovery', mastery: 'Challenge' };

/** What a step is, in two to six words. f draws a name. */
function what(s, f = (k, id, n) => esc(n)) {
  const who = (s.who || []).map(i => f('p', i, P[i].name)), foes = (s.boss || []).map(i => f('b', i, B[i].name));
  const item = (s.items || []).map(i => esc(i.name)).join(' and '), n = s.n ? s.n + ' × ' : '', at = esc(s.place || '');
  switch (s.do) {
    case 'fight': return 'Fight ' + (foes.join(' and ') || (s.n ? n + 'enemies' : at || 'enemies'));
    case 'talk': return 'Talk to ' + (who.slice(0, 2).join(' or ') || at);
    case 'bring': return `Bring ${n}${item} to ${who[0] || at}`;
    case 'get': return `Get ${n}${item}`;
    case 'make': return `Make ${n}${item}`;
    case 'go': return at || who[0] ? 'Go to ' + (at || who[0]) : '';
    case 'vote': return 'Vote';
    default: return at || who[0] ? `At ${at || who[0]}` : '';
  }
}
function begins(q, f = (k, id, n) => esc(n)) {
  const s = q.starts.find(s => s.how === 'person') || q.starts.find(s => s.how === 'quest') || q.starts[0] || {};
  if (s.how === 'person') return `From ${f('p', s.who, P[s.who]?.name || s.who)}`;
  if (s.how === 'quest') return `Follows ${f('q', s.quest, Q[s.quest].name)}`;
  if (s.how === 'vote') return 'Starts with a vote';
  return 'Starts by itself';
}

// --- layout -----------------------------------------------------------------------------------------------------------
function build() {
  const land = w => ({ links: ['#7d8b99', '#7d8b99'], night_shift: ['#23264a', '#23264a'], trades: ['#9a8a6c', '#9a8a6c'] })[w.id] || [w.sky || '#8aa', w.fog || w.sky || '#8aa'];
  const dark = c => { const [r, g, b] = [1, 3, 5].map(i => parseInt(c.slice(i, i + 2), 16)); return r * .3 + g * .59 + b * .11 < 120; };
  const html = M.worlds.filter(w => w.show).map(w => {
    const [a, b] = land(w), qs = M.quests.filter(q => q.w === w.id), bs = M.bosses.filter(b => b.w === w.id), d = dark(a); if (d) night.add(w.id);
    const loose = bs.filter(b => !b.quests.length);
    return `<section class="w" id="w-${w.id}" style="--land:${a};--on:${d ? '#fff' : '#11161b'}">
<div class="wh"><b>${esc(w.name)}</b><span>${[qs.length && plural(qs.length, 'quest'), bs.length && (bs.length === 1 ? '1 boss' : bs.length + ' bosses')].filter(Boolean).join(', ')}</span></div>
${qs.map(q => `<article class="c ${q.cat === 'main' ? 'main' : ''}" data-q="${q.id}"><div class="nm"><div>${esc(q.name)}</div><small>${plural(q.steps.length, 'step')}</small>${[...new Set(q.steps.flatMap(s => [...s.boss || [], ...s.guard || []]))].slice(0, 3).map(b => `<i>${esc(B[b].name)}</i>`).join('')}</div><div class="h"><b>${esc(q.name)}</b><small>${TYPE[q.cat]} · ${begins(q)}</small></div><ol>${q.steps.map(s => `<li class="${s.do}" data-s="${s.id}">${what(s) ? `<b>${what(s)}</b><span>${esc(s.text)}</span>` : `<span class="t">${esc(s.text)}</span>`}${s.items && s.do !== 'get' && s.do !== 'make' && s.do !== 'bring' ? `<em>Needs ${s.items.map(i => esc(i.name)).join(', ')}</em>` : ''}${s.guard ? `<em class="red">Guarded by ${s.guard.map(b => esc(B[b].name)).join(', ')}</em>` : ''}${s.opens ? `<em class="open">Opens ${s.opens.map(esc).join(', ')}</em>` : ''}</li>`).join('')}</ol></article>`).join('')}
${loose.length ? '<div class="lab">Bosses without a quest</div>' : ''}
${loose.map(b => `<article class="c b" data-b="${b.id}"><div class="nm">${esc(b.name)}</div><div class="h"><b>${esc(b.name)}</b><small>${b.kind === 'boss' ? 'Boss' : 'Miniboss'}, ${b.hits} health</small></div><p>${esc((b.where || []).join(', '))}</p></article>`).join('')}</section>`;
  }).join('');
  stage.innerHTML = '<svg id="gates"></svg>' + html + '<svg id="lines"></svg>';
  for (const w of M.worlds.filter(w => w.show)) place(w.id);
  // The row of acts lies across or stands upright, whichever shows more.
  const rows = [['firstmark', 'museum', 'workshop'], ['buried_sun', 'last_migration', 'sleeping_kingdom'], ['bone_orchard', 'borrowed_moon', 'seventh_expedition'], ['false_heaven', 'empty_throne', 'links', 'night_shift', 'trades']].map(r => r.filter(i => area[i]));
  const pack = tall => {
    const at = {}, gap = 260, main = i => tall ? area[i][1] : area[i][0], cross = i => tall ? area[i][0] : area[i][1]; let m = 0; const need = Math.max(...rows.map(r => r.reduce((a, i) => a + cross(i) + gap, -gap)));
    for (const r of rows) {
      let c = (need - r.reduce((a, i) => a + cross(i) + gap, -gap)) / 2; const deep = Math.max(...r.map(main));
      for (const i of r) { at[i] = tall ? [c, m] : [m, c]; c += cross(i) + gap; }
      m += deep + gap;
    }
    return { at, size: tall ? [need, m - gap] : [m - gap, need], tall };
  };
  const box = view.getBoundingClientRect(), fits = p => Math.min(box.width / p.size[0], box.height / p.size[1]);
  const best = [pack(false), pack(true)].sort((a, b) => fits(b) - fits(a))[0]; size = best.size;
  for (const [i, [x, y]] of Object.entries(best.at)) Object.assign($('#w-' + i).style, { left: x + 'px', top: y + 'px' });
  for (const [id, p] of Object.entries(pos)) { const [x, y] = best.at[p.w]; p.x += x; p.y += y; }
  draw(best);
}

/** One world: the main story from left to right, below it every side quest under what it waits for. */
function place(w) {
  const el = $('#w-' + w), cards = $$('.c[data-q]', el), H = Object.fromEntries(cards.map(c => [c.dataset.q, c.offsetHeight]));
  const qs = M.quests.filter(q => q.w === w), order = [], left = new Set(qs.filter(q => q.cat === 'main').map(q => q.id));
  while (left.size) { const next = [...left].find(i => !M.links.some(l => l.b === i && left.has(l.a) && l.a !== i)) || [...left][0]; order.push(next); left.delete(next); }
  const sides = qs.filter(q => q.cat !== 'main'), n = Math.max(order.length, Math.min(6, Math.ceil(Math.sqrt(qs.length) * 1.2)), 3), col = {}, h = Array(n).fill(TOP);
  order.forEach((id, i) => { col[id] = i; set(id, i, TOP); h[i] = TOP + H[id] + GAP; });
  const deep = id => { if (id in col) return col[id]; col[id] = 0; const before = M.links.filter(l => l.b === id && Q[l.a].w === w).map(l => l.a); return col[id] = Math.min(n - 1, Math.max(0, ...before.map(a => deep(a) + (Q[a].cat === 'main' ? 0 : 1)))); };
  sides.map(q => [deep(q.id), q.id]).sort((a, b) => a[0] - b[0] || H[b[1]] - H[a[1]]).forEach(([c, id]) => {
    const cost = i => h[i] + (i < c ? (c - i) * 260 : (i - c) * 60); let to = c; for (let i = 0; i < n; i++) if (cost(i) < cost(to)) to = i;
    col[id] = to; set(id, to, h[to]); h[to] += H[id] + GAP;
  });
  let y = Math.max(...h); const loose = $$('.c.b', el);
  if (loose.length) {
    const lab = $('.lab', el); lab.style.cssText = `left:${PAD}px;top:${y}px`; y += 50; let row = 0;
    loose.forEach((c, i) => { const x = i % n; if (i && !x) { y += row + 24; row = 0; } c.style.cssText = `left:${PAD + x * COL}px;top:${y}px`; row = Math.max(row, c.offsetHeight); pos[c.dataset.b] = { x: PAD + x * COL, y, h: c.offsetHeight, w }; });
    y += row + GAP;
  }
  area[w] = [PAD * 2 + n * COL - 70, y]; Object.assign(el.style, { width: area[w][0] + 'px', height: area[w][1] + 'px' });
  function set(id, c, y) { const e = $(`.c[data-q="${id}"]`, el); e.style.cssText = `left:${PAD + c * COL}px;top:${y}px`; pos[id] = { x: PAD + c * COL, y, h: H[id], w }; }
}

function curve(a, b, step) {
  const A = pos[a], Z = pos[b]; let y1 = A.y + 26;
  if (step) { const li = $(`.c[data-q="${a}"] li[data-s="${step}"]`); if (li) y1 = A.y + li.offsetTop + li.offsetHeight / 2; }
  if (Math.abs(A.x - Z.x) < CW) { const x = Z.y > A.y ? A.x : A.x, up = Z.y + 26; return `M${x} ${y1}C${x - 60} ${y1} ${Z.x - 60} ${up} ${Z.x} ${up}`; }
  const right = Z.x > A.x, x1 = right ? A.x + CW : A.x, x2 = right ? Z.x : Z.x + CW, d = Math.max(50, Math.abs(x2 - x1) / 2) * (right ? 1 : -1);
  return `M${x1} ${y1}C${x1 + d} ${y1} ${x2 - d} ${Z.y + 26} ${x2} ${Z.y + 26}`;
}
function draw(best) {
  for (const s of $$('#stage>svg')) { s.setAttribute('width', size[0]); s.setAttribute('height', size[1]); }
  $('#lines').innerHTML = M.links.map(l => { const both = Q[l.a].cat === 'main' && Q[l.b].cat === 'main' && l.kind !== 'talk' && l.kind !== 'step'; return `<path class="${l.kind}${both ? ' gold' : ''}${Q[l.a].w === Q[l.b].w ? '' : ' away'}" data-a="${l.a}" data-b="${l.b}"${Q[l.a].w === Q[l.b].w ? ` style="--ln:${night.has(Q[l.a].w) ? '#fff' : '#11161b'};--lit:${night.has(Q[l.a].w) ? '#7fd0e6' : '#0d4a60'}"` : ''} d="${curve(l.a, l.b, l.step)}"/>`; }).join('');
  $('#gates').innerHTML = M.worlds.filter(w => w.gate?.quest?.length && area[w.id]).map(w => {
    const a = w.gate.quest[0][0], A = pos[a], [zx, zy] = best.at[w.id], [zw, zh] = area[w.id], [ax, ay] = best.at[A.w], [aw, ah] = area[A.w], down = zy >= ay + ah, up = zy + zh <= ay;
    if (down || up) { const x1 = A.x + CW / 2, y1 = down ? A.y + A.h : A.y, x2 = zx + zw / 2, y2 = down ? zy : zy + zh, d = down ? 260 : -260; return `<path class="gold gate" data-a="${a}" data-gate="${w.id}" d="M${x1} ${y1}C${x1} ${y1 + d} ${x2} ${y2 - d} ${x2} ${y2}"/>`; }
    const x1 = A.x + CW, y1 = A.y + 60, x2 = zx, y2 = zy + 90, d = 400; return `<path class="gold gate" data-a="${a}" data-gate="${w.id}" d="M${x1} ${y1}C${x1 + d} ${y1} ${x2 - d} ${y2} ${x2} ${y2}"/>`;
  }).join('');
  
}

// --- moving about -----------------------------------------------------------------------------------------------------
function show() {
  stage.style.transform = `translate(${T.x}px,${T.y}px) scale(${T.k})`; stage.style.setProperty('--k', T.k);
  view.classList.toggle('far', T.k < .13); view.classList.toggle('tiny', T.k < .055); view.classList.toggle('mid', T.k >= .13 && T.k < .42);
}
function zoom(f, x = view.clientWidth / 2, y = view.clientHeight / 2) {
  const k = Math.min(1.6, Math.max(.02, T.k * f)); T.x = x - (x - T.x) * k / T.k; T.y = y - (y - T.y) * k / T.k; T.k = k; show();
}
function frame(x, y, w, h, most = 1, pad = 24) {
  const k = Math.min(most, (view.clientWidth - pad * 2) / w, (view.clientHeight - pad * 2) / h);
  T = { k, x: (view.clientWidth - w * k) / 2 - x * k, y: (view.clientHeight - h * k) / 2 - y * k }; show();
}
const fit = () => frame(0, 0, size[0], size[1], 1, 14);
function fly(id) { const p = pos[id]; if (!p) return; const h = Math.min(p.h, view.clientHeight / .75 - 60); frame(p.x - 40, p.y - 30, CW + 80, h + 60, .9); }
const touch = new Map(); let moved = 0, pinch = 0;
view.addEventListener('pointerdown', e => { touch.set(e.pointerId, [e.clientX, e.clientY]); if (touch.size === 1) moved = 0; pinch = 0; });
addEventListener('pointermove', e => {
  if (!touch.has(e.pointerId)) return;
  const [x, y] = touch.get(e.pointerId); touch.set(e.pointerId, [e.clientX, e.clientY]); const r = view.getBoundingClientRect();
  if (touch.size === 1) { T.x += e.clientX - x; T.y += e.clientY - y; moved += Math.abs(e.clientX - x) + Math.abs(e.clientY - y); if (moved > 5) view.classList.add('drag'); show(); }
  else { const [a, b] = [...touch.values()], d = Math.hypot(a[0] - b[0], a[1] - b[1]); if (pinch) zoom(d / pinch, (a[0] + b[0]) / 2 - r.left, (a[1] + b[1]) / 2 - r.top); pinch = d; moved = 99; }
});
for (const n of ['pointerup', 'pointercancel']) addEventListener(n, e => { touch.delete(e.pointerId); pinch = 0; if (!touch.size) view.classList.remove('drag'); });
view.addEventListener('wheel', e => {
  e.preventDefault(); const r = view.getBoundingClientRect();
  if (e.ctrlKey || e.metaKey || Math.abs(e.deltaY) >= 100 && !e.deltaX) zoom(Math.exp(-e.deltaY * (e.ctrlKey ? .012 : .0022)), e.clientX - r.left, e.clientY - r.top);
  else { T.x -= e.deltaX; T.y -= e.deltaY; show(); }
}, { passive: false });
view.addEventListener('keydown', e => {
  const d = { ArrowLeft: [80, 0], ArrowRight: [-80, 0], ArrowUp: [0, 80], ArrowDown: [0, -80] }[e.key];
  if (d) { T.x += d[0]; T.y += d[1]; show(); e.preventDefault(); } else if (e.key === '+' || e.key === '=') zoom(1.3); else if (e.key === '-') zoom(1 / 1.3); else if (e.key === '0') fit();
});
$('#in').onclick = () => zoom(1.5); $('#out').onclick = () => zoom(1 / 1.5); $('#fit').onclick = () => { clear(); fit(); };

// --- what is lit ------------------------------------------------------------------------------------------------------
/** Everything that has to happen before a quest can start, the way into its world included. */
function before(id) {
  const all = new Set(), todo = [id];
  while (todo.length) {
    const b = todo.pop(), into = M.links.filter(l => l.b === b && l.kind !== 'step').map(l => l.a), gate = W[Q[b].w]?.gate?.quest?.map(g => g[0]) || [];
    for (const a of [...into, ...gate]) if (a !== id && !all.has(a)) { all.add(a); todo.push(a); }
  }
  return all;
}
function light(ids) {
  lit = ids && new Set(ids); view.classList.toggle('pick', !!lit);
  for (const c of $$('.c', stage)) c.classList.toggle('on', !!lit && lit.has(c.dataset.q || c.dataset.b));
  for (const p of $$('path', stage)) p.classList.toggle('on', !!lit && lit.has(p.dataset.a) && (p.dataset.gate ? [...lit].some(i => Q[i]?.w === p.dataset.gate) : lit.has(p.dataset.b)));
}
function mark(id) { for (const c of $$('.c.sel', stage)) c.classList.remove('sel'); if (id) $$('.c', stage).find(c => (c.dataset.q || c.dataset.b) === id)?.classList.add('sel'); }
function setFilter(f) {
  filter = f; for (const b of $$('.seg button')) b.setAttribute('aria-pressed', b.id === 'f-' + f);
  light(f === 'all' ? null : f === 'main' ? M.quests.filter(q => q.cat === 'main').map(q => q.id) : f === 'side' ? M.quests.filter(q => q.cat !== 'main').map(q => q.id) : [...M.quests.filter(q => q.steps.some(s => s.boss || s.guard)).map(q => q.id), ...M.bosses.filter(b => !b.quests.length).map(b => b.id)]);
}
function clear() { sel = null; mark(); setFilter('all'); start(); }

// --- the panel --------------------------------------------------------------------------------------------------------
const put = html => { side.innerHTML = html; side.classList.remove('shut'); side.scrollTop = 0; };
const close = '<button class="close" data-close>Close</button>';
const conds = list => list?.length ? `<ul>${list.map(c => `<li>${c.from?.length ? `${esc(c.text)}: ${[...new Set(c.from.map(f => f[0]))].map(quest).join(', ')}` : esc(c.text)}</li>`).join('')}</ul>` : '';
const F = (k, id, n) => lnk(k, id, n);

let facts;
function start() {
  const main = M.quests.filter(q => q.cat === 'main'), sides = M.quests.filter(q => q.cat !== 'main'), gates = M.worlds.filter(w => w.act === 1).map(w => w.gate.quest[0][0]);
  const first = new Set([gates[0], ...before(gates[0])]), firstSteps = [...first].reduce((a, i) => a + Q[i].steps.length, 0), firstBoss = [...first].reduce((a, i) => a + Q[i].steps.filter(s => s.boss).length, 0);
  const dead = sides.filter(q => !M.links.some(l => l.a === q.id)), alone = M.bosses.filter(b => !b.quests.length), idle = M.people.filter(p => !p.gives && !p.steps), long = M.quests.filter(q => q.steps.length >= 10), one = M.quests.filter(q => q.steps.length === 1);
  facts = [
    [`${firstSteps} steps`, `and ${plural(firstBoss, 'boss fight')} before you may choose a world for the first time. It is one straight line of ${first.size} quests.`, [...first]],
    [`${dead.length} of ${sides.length}`, 'side quests open no other quest. They give their reward and end there.', dead.map(q => q.id)],
    [`${alone.length} of ${M.bosses.length}`, 'bosses and minibosses are in no quest. You have to run into them.', alone.map(b => b.id)],
    [`${long.length} quests`, `have ten steps or more, the longest ${Math.max(...long.map(q => q.steps.length))}. ${one.length} have only one.`, long.map(q => q.id)],
    [`${idle.length} of ${M.people.length}`, 'people have no part in any quest. The People list shows who.', null]];
  put(`<h2>What stands out</h2><p class="soft">${M.quests.length} quests, ${M.quests.reduce((a, q) => a + q.steps.length, 0)} steps, version ${esc(M.version)}. The gold line is the main story, ${plural(main.length, 'quest')}. Click a card for everything about it, or a line below to see it on the map.</p>
${facts.map(([n, t, ids], i) => ids ? `<button class="fact" data-fact="${i}"><b>${n}</b>${t}</button>` : `<button class="fact" data-idle><b>${n}</b>${t}</button>`).join('')}
<h3>How to read the lines</h3><p>Solid: that quest has to be done first, or starts this one. Dashed: a person only offers it then, or one of its steps waits for it.</p>`);
}
function openQuest(id, go) {
  const q = Q[id]; sel = id; const pre = before(id), next = M.links.filter(l => l.a === id), main = M.quests.filter(x => x.cat === 'main');
  const gate = W[q.w].gate?.quest?.[0]?.[0];
  if (go !== false) switchTo('map');
  light([id, ...pre, ...next.map(l => l.b)]); mark(id); if (go) fly(id);
  put(`${close}<p class="soft">${TYPE[q.cat]}, ${esc(W[q.w].name)}</p><h2>${esc(q.name)}</h2>${q.why ? `<p>${esc(q.why)}</p>` : ''}
<h3>How it starts</h3>${q.starts.map(s => s.how === 'person' ? `<p>${person(s.who)} offers it. You answer: “${esc(s.say)}”</p>${s.when?.length ? `<p class="soft">They offer it only when:</p>${conds(s.when)}` : ''}` : s.how === 'quest' ? `<p>Right after ${quest(s.quest)}.</p>` : s.how === 'vote' ? '<p>By the result of a vote.</p>' : s.how === 'code' ? '<p>By itself, when the game decides it is time.</p>' : '<p>By itself, as soon as you are in this world.</p>').join('')}
<h3>What has to be done before</h3>${conds(q.needs)}<p>${pre.size ? `${plural(pre.size, 'quest')} with ${plural([...pre].reduce((a, i) => a + Q[i].steps.length, 0), 'step')} in all${gate ? `, the way into this world included (${quest(gate)} opens it)` : ''}. They are lit on the map.${M.links.some(l => /of the 3/.test(l.text || '') && (l.b === id || pre.has(l.b))) ? ' Two of the three worlds of an act are enough, this counts all three.' : ''}` : 'Nothing.'}</p>
<h3>${plural(q.steps.length, 'step')}</h3><ol>${q.steps.map(s => `<li>${what(s) ? `<b class="${s.boss ? 'red' : ''}">${what(s, F)}</b><br>` : ''}${esc(s.text)}${s.guard ? `<br><b class="red">Guarded by ${s.guard.map(boss).join(', ')}</b>` : ''}${s.any ? '<br><span class="soft">Any order</span>' : ''}${s.when ? `<br><span class="soft">Only if: ${s.when.map(c => esc(c.text)).join('; ')}</span>` : ''}${(s.items || []).map(i => i.how?.length ? `<br><span class="soft">${esc(i.name)}: ${i.how.map(esc).join('; ')}</span>` : '').join('')}${s.gives ? `<br>You get ${s.gives.map(esc).join(', ')}` : ''}${s.opens ? `<br><b>Opens ${s.opens.map(esc).join(', ')}</b>` : ''}</li>`).join('')}</ol>
<h3>Reward</h3><p>${(q.reward || []).map(esc).join(', ') || 'None'}</p>
<h3>What it opens</h3>${next.length ? `<ul>${next.map(l => `<li>${quest(l.b)} <span class="soft">${{ then: 'starts right after', needs: 'needs it', talk: 'is offered then', step: 'has a step that waits for it' }[l.kind]}</span></li>`).join('')}</ul>` : q.steps.some(s => s.opens) ? '' : '<p>No other quest.</p>'}
${q.cat === 'main' ? '<h3>Main story</h3><p>' + (n => [n > 0 ? `Before: ${quest(story[n - 1])}` : '', n < story.length - 1 ? `Next: ${quest(story[n + 1])}` : ''].filter(Boolean).join('<br>'))(story.indexOf(id)) + '</p>' : ''}`);
}
let story = [];
function openBoss(id, go) {
  const b = B[id], ids = b.quests.length ? [...new Set(b.quests.map(x => x[0]))] : [id]; if (go !== false) switchTo('map'); light(ids); mark(ids[0]); if (go) fly(ids[0]);
  put(`${close}<p class="soft">${b.kind === 'boss' ? 'Boss' : 'Miniboss'}, ${esc(W[b.w]?.name || '')}</p><h2 class="red">${esc(b.name)}</h2>${b.title ? `<p>${esc(b.title)}</p>` : ''}
<p>${b.hits} health${b.phases ? ', ' + plural(b.phases, 'phase') : ''}</p><h3>Where</h3><p>${(b.where || []).map(esc).join(', ') || 'Comes up in its quest'}</p>
<h3>Quests</h3>${b.quests.length ? `<ul>${ids.map(i => `<li>${quest(i)}</li>`).join('')}</ul>` : '<p>None. You have to run into it.</p>'}${b.tip ? `<h3>How to beat it</h3><p>${esc(b.tip)}</p>` : ''}
<h3>First win gives</h3><p>${(b.first || []).map(esc).join(', ') || 'Nothing of its own'}</p>${b.makes ? `<p>Its parts make ${b.makes.map(esc).join(', ')}.</p>` : ''}`);
}
function openPerson(id) {
  const p = P[id], ids = [...new Set([...(p.gives || []), ...(p.steps || [])])]; switchTo('map'); light(ids.length ? ids : null); mark();
  if (ids.length === 1) fly(ids[0]); else fit();
  put(`${close}<p class="soft">${esc(W[p.w]?.name || '')}</p><h2>${esc(p.name)}</h2><p>${esc(p.job || '')}</p>
<h3>Offers</h3>${p.gives ? `<ul>${p.gives.map(i => `<li>${quest(i)}</li>`).join('')}</ul>` : '<p>No quest.</p>'}<h3>Has a part in</h3>${p.steps ? `<ul>${p.steps.map(i => `<li>${quest(i)}</li>`).join('')}</ul>` : '<p>No quest.</p>'}${p.shop ? `<p>Sells ${plural(p.shop, 'thing')}.</p>` : ''}`);
}

// --- lists and search -------------------------------------------------------------------------------------------------
const worldPick = id => `<select id="${id}" aria-label="World"><option value="">All worlds</option>${M.worlds.filter(w => M.bosses.some(b => b.w === w.id) || M.people.some(p => p.w === w.id)).map(w => `<option value="${w.id}">${esc(w.name)}</option>`).join('')}</select>`;
function lists() {
  $('#l-bosses').innerHTML = worldPick('bw') + '<select id="bq" aria-label="Quest"><option value="">With and without a quest</option><option value="n">Without a quest</option><option value="y">In a quest</option></select><table class="stack"><thead><tr><th>Boss</th><th>World</th><th>Health</th><th>Quest</th><th>Where</th><th>First win gives</th></tr></thead><tbody></tbody></table>';
  $('#l-people').innerHTML = worldPick('pw') + '<select id="pq" aria-label="Part in quests"><option value="">Everybody</option><option value="n">Without a quest</option><option value="y">In a quest</option></select><table class="stack"><thead><tr><th>Person</th><th>World</th><th>Who they are</th><th>Offers</th><th>Has a part in</th></tr></thead><tbody></tbody></table>';
  const bosses = () => { const w = $('#bw').value, q = $('#bq').value; $('#l-bosses tbody').innerHTML = M.bosses.filter(b => (!w || b.w === w) && (!q || (q === 'y') === !!b.quests.length)).map(b => `<tr><td>${boss(b.id)}<br><span class="soft">${b.kind === 'boss' ? 'Boss' : 'Miniboss'}</span></td><td>${esc(W[b.w]?.name)}</td><td data-l="Health">${b.hits}</td><td>${b.quests.length ? [...new Set(b.quests.map(x => x[0]))].map(quest).join(', ') : '<span class="red">No quest</span>'}</td><td data-l="Where">${esc((b.where || []).join(', '))}</td><td data-l="Gives">${esc((b.first || []).join(', '))}</td></tr>`).join(''); };
  const people = () => { const w = $('#pw').value, q = $('#pq').value; $('#l-people tbody').innerHTML = M.people.filter(p => (!w || p.w === w) && (!q || (q === 'y') === !!(p.gives || p.steps))).map(p => `<tr><td>${person(p.id)}</td><td>${esc(W[p.w]?.name)}</td><td>${esc(p.job)}</td><td data-l="Offers">${(p.gives || []).map(quest).join(', ')}</td><td data-l="Part in">${(p.steps || []).map(quest).join(', ')}</td></tr>`).join(''); };
  for (const [s, f] of [['#bw', bosses], ['#bq', bosses], ['#pw', people], ['#pq', people]]) $(s).onchange = f;
  bosses(); people(); lists.people = people;
}
function switchTo(v) {
  for (const n of ['map', 'bosses', 'people']) { const b = $('#v-' + n); n === v ? b.setAttribute('aria-current', 'true') : b.removeAttribute('aria-current'); if (n !== 'map') $('#l-' + n).hidden = n !== v; }
  $('.seg').hidden = v !== 'map'; if (location.hash.slice(1) !== v && (v !== 'map' || location.hash)) history.replaceState(null, '', '#' + v);
}
for (const n of ['map', 'bosses', 'people']) $('#v-' + n).onclick = () => switchTo(n);
for (const n of ['all', 'main', 'side', 'boss']) $('#f-' + n).onclick = () => { sel = null; mark(); setFilter(n); start(); };
$('#q').addEventListener('input', () => {
  const t = $('#q').value.trim().toLowerCase(), box = $('#hits'); if (t.length < 2) { box.hidden = true; return; }
  const near = (n, more = '') => n.toLowerCase().includes(t) ? 0 : more.toLowerCase().includes(t) ? 1 : 9;
  const all = [...M.quests.map(q => [near(q.name, q.steps.map(s => s.text + ' ' + (s.items || []).map(i => i.name)).join(' ') + ' ' + (q.reward || []).join(' ')), 'q', q.id, q.name, `Quest, ${W[q.w].name}`]), ...M.bosses.map(b => [near(b.name, (b.first || []).join(' ')), 'b', b.id, b.name, `Boss, ${W[b.w]?.name}`]), ...M.people.map(p => [near(p.name, p.job), 'p', p.id, p.name, `${p.job || 'Person'}, ${W[p.w]?.name}`])].filter(h => h[0] < 9).sort((a, b) => a[0] - b[0]).slice(0, 40);
  box.innerHTML = all.map(([, k, id, n, s]) => `<button data-${k}="${esc(id)}">${esc(n)}<small>${esc(s)}</small></button>`).join('') || '<p style="padding:0 12px">Nothing found</p>'; box.hidden = false;
});
$('#q').addEventListener('keydown', e => { if (e.key === 'Enter') $('#hits button')?.click(); if (e.key === 'Escape') $('#hits').hidden = true; });
document.addEventListener('click', e => {
  if (!e.target.closest('.find')) $('#hits').hidden = true;
  const inMap = e.target.closest('#stage'); if (inMap && moved > 5) return;
  const t = e.target.closest('[data-q],[data-b],[data-p],[data-fact],[data-idle],[data-close]'); if (!t) { if (e.target === view && sel) clear(); return; }
  const d = t.dataset; if (t.closest('#hits')) $('#hits').hidden = true;
  if ('close' in d) { if (matchMedia('(max-width:1000px)').matches) side.classList.add('shut'); clearSel(); return; }
  if (d.fact) { switchTo('map'); mark(); light(facts[d.fact][2]); for (const f of $$('.fact')) f.setAttribute('aria-pressed', f === t); if (matchMedia('(max-width:1000px)').matches) $('#view').focus(); fit(); return; }
  if ('idle' in d) { switchTo('people'); $('#pq').value = 'n'; lists.people(); return; }
  if (d.q) openQuest(d.q, !inMap); else if (d.b) openBoss(d.b, !inMap); else if (d.p) openPerson(d.p);
});
function clearSel() { sel = null; mark(); setFilter('all'); if (!matchMedia('(max-width:1000px)').matches) start(); }

(async () => {
  try { M = await (await fetch('map.json')).json(); } catch (e) { $('#wait').textContent = 'The quest data did not load. Reload the page.'; return; }
  const by = l => Object.fromEntries(l.map(x => [x.id, x]));
  Q = by(M.quests); P = by(M.people); B = by(M.bosses); W = by(M.worlds);
  for (const w of M.worlds) w.show = M.quests.some(q => q.w === w.id) || M.bosses.some(b => b.w === w.id);
  story = []; const left = new Set(M.quests.filter(q => q.cat === 'main').map(q => q.id));
  while (left.size) { const n = [...left].find(i => ![...before(i)].some(a => left.has(a))) || [...left][0]; story.push(n); left.delete(n); }
  await document.fonts?.ready; build(); lists(); $('#wait').remove(); start(); fit();
  const h = location.hash.slice(1); if (h === 'bosses' || h === 'people') switchTo(h);
  addEventListener('hashchange', () => { const n = location.hash.slice(1); if (['map', 'bosses', 'people'].includes(n)) switchTo(n); });
  let last = view.clientWidth; new ResizeObserver(() => { if (Math.abs(view.clientWidth - last) > 40) { last = view.clientWidth; if (!sel) fit(); } }).observe(view);
})();
