'use strict';

const ICONS = {
  A1: '<svg viewBox="0 0 24 24"><rect x="6" y="2.5" width="12" height="19" rx="2.5"/><path d="m9.5 12 2 2 3.5-4"/><path d="M11 18.5h2"/></svg>',
  A2: '<svg viewBox="0 0 24 24"><circle cx="10.5" cy="10.5" r="6.5"/><path d="m15.5 15.5 5 5"/><path d="M8 10.5h5"/></svg>',
  A3: '<svg viewBox="0 0 24 24"><path d="M5 3h8l4 4v6"/><path d="M5 3v18h7"/><rect x="14" y="15" width="7" height="6" rx="1.2"/><path d="M15.5 15v-1.5a2 2 0 0 1 4 0V15"/><rect x="8" y="9" width="5" height="6" rx="1"/></svg>',
  A4: '<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.5 2"/></svg>',
  B1: '<svg viewBox="0 0 24 24"><path d="M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z"/><path d="M15 3a6 6 0 0 1 6 6"/><path d="M15 7a2 2 0 0 1 2 2"/></svg>',
  B2: '<svg viewBox="0 0 24 24"><rect x="2.5" y="4" width="19" height="16" rx="2"/><path d="M2.5 8.5h19"/><rect x="6" y="12" width="8" height="4" rx="1"/><path d="M17 12.5v3"/></svg>',
  B3: '<svg viewBox="0 0 24 24"><path d="M4 3h7l3 3v5"/><path d="M4 3v12h4"/><path d="M14 21h6V13h-6z"/><path d="M9 18h3m-1.5-1.5L12 18l-1.5 1.5"/></svg>',
  B4: '<svg viewBox="0 0 24 24"><path d="M4 5h16v11H9l-5 4z"/><path d="M12 8.5v3"/><path d="M12 13.6v.1"/></svg>',
  DICE: '<svg viewBox="0 0 24 24"><rect x="4" y="4" width="16" height="16" rx="3"/><path d="M9 9h.01M15 9h.01M12 12h.01M9 15h.01M15 15h.01"/></svg>'
};

const $ = (id) => document.getElementById(id);
const MINUS = '\u2212';
const fmt = (v) => (v > 0 ? '+' + v : v < 0 ? MINUS + Math.abs(v) : '0');
const cls = (v) => (v > 0 ? 'pos' : v < 0 ? 'neg' : '');
const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));

let game = null;
let state = null;
let busy = false;
let optimalRows = [];

async function api(method, path, body) {
  const res = await fetch(path, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || 'Помилка сервера');
  return data;
}

function toast(text) {
  const t = $('toast');
  t.textContent = text;
  t.classList.add('show');
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => t.classList.remove('show'), 2600);
}

function showTab(name) {
  document.querySelectorAll('.tab').forEach((b) => b.classList.toggle('active', b.dataset.tab === name));
  document.querySelectorAll('.page').forEach((p) => (p.hidden = p.id !== 'page-' + name));
  history.replaceState(null, '', '#' + name);
}

function renderAbout() {
  $('gameTitle').textContent = game.title;
  $('aboutDescription').textContent = game.description;
  $('aboutPlayerA').textContent = '«' + game.playerA + '»';
  $('aboutPlayerB').textContent = '«' + game.playerB + '»';
  $('aboutPlayerA2').textContent = game.playerA;
  $('aboutPlayerB2').textContent = game.playerB;
  const list = (items, side) => items.map((s) => `
    <div class="strategy-row">
      <div class="code ${side}">${s.code}</div>
      <div><div class="name">${esc(s.name)}</div><div class="desc">${esc(s.description)}</div></div>
    </div>`).join('');
  $('aboutStrategiesA').innerHTML = list(game.strategiesA, 'a');
  $('aboutStrategiesB').innerHTML = list(game.strategiesB, 'b');
}

function renderMatrixTab() {
  $('minPayoff').textContent = fmt(game.minPayoff).replace('+', '');
  $('maxPayoff').textContent = game.maxPayoff;
  const head = '<tr><th></th>' + game.strategiesB.map((s) =>
    `<th class="b">${s.code}<span class="full">${esc(s.shortName)}</span></th>`).join('') + '</tr>';
  const rows = game.strategiesA.map((s, i) => `<tr><th class="row a">${s.code}<span class="full">${esc(s.shortName)}</span></th>` +
    game.payoff[i].map((v, j) => `<td><input type="text" inputmode="numeric" data-i="${i}" data-j="${j}" value="${v}" aria-label="a${i + 1}${j + 1}"></td>`).join('') + '</tr>');
  $('editTable').innerHTML = head + rows.join('');
  $('editTable').querySelectorAll('input').forEach((inp) => inp.addEventListener('input', onEdit));
  renderViewTables();
  setStatus(game.isDefault ? 'Стандартна матриця гри.' : 'Користувацька матриця гри.', '');
}

function renderViewTables() {
  const a = game.payoff;
  const rowMin = a.map((r) => Math.min(...r));
  const colMax = a[0].map((_, j) => Math.max(...a.map((r) => r[j])));
  const head = (extra) => '<tr><th></th>' + game.strategiesB.map((s) => `<th class="b">${s.code}</th>`).join('') +
    (extra ? `<th class="extra-head">${extra}</th>` : '') + '</tr>';
  let html = head('min');
  a.forEach((r, i) => {
    html += `<tr><th class="row a">${game.strategiesA[i].code}</th>` + r.map((v) => `<td class="${cls(v)}">${fmt(v)}</td>`).join('') +
      `<td class="extra">${fmt(rowMin[i])}</td></tr>`;
  });
  html += '<tr><th class="row extra-head">max</th>' + colMax.map((v) => `<td class="extra">${fmt(v)}</td>`).join('') + '<td class="blank"></td></tr>';
  $('viewTableA').innerHTML = html;

  let htmlB = head();
  a.forEach((r, i) => {
    htmlB += `<tr><th class="row a">${game.strategiesA[i].code}</th>` + r.map((v) => `<td class="${cls(-v)}">${fmt(-v)}</td>`).join('') + '</tr>';
  });
  $('viewTableB').innerHTML = htmlB;
}

function setStatus(text, kind) {
  const s = $('matrixStatus');
  s.textContent = text;
  s.className = 'status ' + (kind || '');
}

function readEditedMatrix() {
  const m = game.payoff.map((r) => r.slice());
  let valid = true;
  let changed = false;
  $('editTable').querySelectorAll('input').forEach((inp) => {
    const i = +inp.dataset.i, j = +inp.dataset.j;
    const text = inp.value.trim().replace(MINUS, '-');
    const ok = /^[-+]?\d+$/.test(text) && +text >= game.minPayoff && +text <= game.maxPayoff;
    inp.classList.toggle('invalid', !ok);
    inp.classList.toggle('changed', ok && +text !== game.payoff[i][j]);
    if (ok) {
      m[i][j] = +text;
      changed = changed || +text !== game.payoff[i][j];
    } else {
      valid = false;
    }
  });
  return { m, valid, changed };
}

function onEdit() {
  const { valid, changed } = readEditedMatrix();
  if (!valid) setStatus(`Значення має бути цілим числом від ${game.minPayoff} до ${game.maxPayoff}.`, 'err');
  else if (changed) setStatus('Є незастосовані зміни.', 'warn');
  else setStatus('Матриця не змінилася.', '');
}

async function applyMatrix() {
  const { m, valid, changed } = readEditedMatrix();
  if (!valid) return setStatus(`Значення має бути цілим числом від ${game.minPayoff} до ${game.maxPayoff}.`, 'err');
  if (!changed) return setStatus('Матриця не змінилася.', '');
  if (state.rounds.length > 0 && !confirm('Нова матриця почне нову гру, і поточний рахунок буде скинуто. Продовжити?')) return;
  try {
    game = await api('PUT', '/api/matrix', { payoff: m });
    state = await api('GET', '/api/state');
    renderAll();
    setStatus('Нову матрицю застосовано. Розпочато нову гру.', 'ok');
  } catch (e) {
    setStatus(e.message, 'err');
  }
}

async function defaultMatrix() {
  if (game.isDefault) {
    renderMatrixTab();
    return setStatus('Уже застосовано стандартну матрицю.', '');
  }
  if (state.rounds.length > 0 && !confirm('Нова матриця почне нову гру, і поточний рахунок буде скинуто. Продовжити?')) return;
  game = await api('POST', '/api/matrix/default');
  state = await api('GET', '/api/state');
  renderAll();
  setStatus('Застосовано стандартну матрицю. Розпочато нову гру.', 'ok');
}

function renderChoices() {
  $('choices').innerHTML = game.strategiesA.map((s, i) => `
    <button class="choice" data-i="${i}">
      <span class="icon">${ICONS[s.code] || ICONS.A1}</span>
      <span class="text"><span class="name">${esc(s.name)}</span><span class="desc" style="display:block">${esc(s.description)}</span></span>
      <span class="side"><span class="code">${s.code}</span><span class="badge">максимін</span></span>
    </button>`).join('');
  $('choices').querySelectorAll('.choice').forEach((b) => b.addEventListener('click', () => play(+b.dataset.i)));
}

function renderMini(round) {
  const a = game.payoff;
  let html = '<tr><th></th>' + game.strategiesB.map((s) => `<th class="col">${s.code}</th>`).join('') + '</tr>';
  a.forEach((r, i) => {
    const opt = optimalRows.includes(i);
    html += `<tr><th class="row${opt ? ' opt' : ''}">${game.strategiesA[i].code}</th>` + r.map((v, j) => {
      const c = [cls(v)];
      if (opt) c.push('opt');
      if (round) {
        if (round.strategyA === i && round.strategyB === j) c.push('current', v > 0 ? 'good' : v === 0 ? 'zero' : '');
        else if (round.strategyA === i) c.push('row-on');
        else if (round.strategyB === j) c.push('col-on');
      }
      return `<td class="${c.join(' ')}">${fmt(v).replace('+', '')}</td>`;
    }).join('') + '</tr>';
  });
  $('miniMatrix').innerHTML = html;
}

function renderStats(animate) {
  const n = state.rounds.length;
  $('statRound').textContent = n;
  $('statTotalA').textContent = fmt(state.totalA);
  $('statTotalA').className = 'stat-value ' + (state.totalA ? cls(state.totalA) : '');
  $('statTotalB').textContent = fmt(state.totalB);
  $('statTotalB').className = 'stat-value ' + (state.totalB ? cls(state.totalB) : '');
  $('statTrust').textContent = state.trust + ' %';
  $('statTrust').style.color = state.trust > 50 ? 'var(--pos)' : state.trust < 50 ? 'var(--warn)' : '';
  const fill = $('trustFill');
  fill.style.width = state.trust + '%';
  fill.style.background = state.trust >= 50 ? 'linear-gradient(90deg,#22c55e,#15803d)' : 'linear-gradient(90deg,#f59e0b,#d97706)';
  if (animate) ['statTotalA', 'statTotalB', 'statTrust'].forEach((id) => {
    $(id).classList.remove('bump'); void $(id).offsetWidth; $(id).classList.add('bump');
  });
}

function renderHistory() {
  const rows = state.rounds.slice().reverse();
  $('historyBody').innerHTML = rows.length === 0
    ? '<tr><td colspan="7" class="empty">Ще не зіграно жодного раунду</td></tr>'
    : rows.map((r) => {
      const a = game.strategiesA[r.strategyA], b = game.strategiesB[r.strategyB];
      return `<tr><td class="num">${r.number}</td><td>${a.code} — ${esc(a.name)}</td><td>${b.code} — ${esc(b.name)}</td>
        <td class="num ${cls(r.payoffA)}">${fmt(r.payoffA)}</td><td class="num ${cls(r.payoffB)}">${fmt(r.payoffB)}</td>
        <td class="num ${cls(r.totalA)}">${fmt(r.totalA)}</td><td class="num">${r.trust} %</td></tr>`;
    }).join('');
}

function setDuel(side, strategy) {
  $('duel' + side + 'Icon').innerHTML = strategy ? ICONS[strategy.code] || '' : '';
  $('duel' + side + 'Name').innerHTML = strategy ? `<span class="code">${strategy.code}</span>${esc(strategy.name)}` : '—';
}

function word(v) { return v > 0 ? 'виграш' : v < 0 ? 'програш' : 'нічия'; }
function kind(v) { return v > 0 ? 'win' : v < 0 ? 'lose' : 'draw'; }

function renderOutcome(round) {
  const box = $('outcome');
  if (!round) {
    box.innerHTML = '<div class="placeholder">Зробіть перший хід — оберіть захід захисту ліворуч</div>';
    return;
  }
  const a = game.strategiesA[round.strategyA], b = game.strategiesB[round.strategyB];
  box.innerHTML = `
    <div class="outcome-title">Ігрова ситуація (${a.code}, ${b.code})</div>
    <div class="pill ${kind(round.payoffA)}"><span>${esc(game.playerA)}: <b>${fmt(round.payoffA)} ${game.unit}</b></span><span>${word(round.payoffA)}</span></div>
    <div class="pill ${kind(round.payoffB)}"><span>${esc(game.playerB)}: <b>${fmt(round.payoffB)} ${game.unit}</b></span><span>${word(round.payoffB)}</span></div>
    ${round.situation ? `<div class="situation ${kind(round.payoffA)}">${esc(round.situation)}</div>` : ''}`;
}

function renderGame() {
  const last = state.rounds[state.rounds.length - 1];
  renderStats(false);
  renderMini(last);
  renderHistory();
  renderOutcome(last);
  setDuel('A', last ? game.strategiesA[last.strategyA] : null);
  setDuel('B', last ? game.strategiesB[last.strategyB] : null);
  document.querySelectorAll('.choice').forEach((c) => {
    c.classList.toggle('selected', !!last && +c.dataset.i === last.strategyA);
    c.classList.toggle('optimal', optimalRows.includes(+c.dataset.i));
    c.disabled = state.finished;
  });
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function play(i) {
  if (busy || state.finished) return;
  busy = true;
  document.querySelectorAll('.choice').forEach((c) => { c.disabled = true; c.classList.toggle('selected', +c.dataset.i === i); });
  setDuel('A', game.strategiesA[i]);
  const tileB = $('duelB');
  tileB.classList.add('thinking');
  $('duelBIcon').innerHTML = ICONS.DICE;
  $('duelBName').textContent = 'Супротивник обирає схему…';
  try {
    const [res] = await Promise.all([api('POST', '/api/play', { strategy: i }), sleep(window.FAST ? 0 : 650)]);
    state = res.state;
    tileB.classList.remove('thinking');
    tileB.classList.remove('reveal'); void tileB.offsetWidth; tileB.classList.add('reveal');
    renderGame();
    renderStats(true);
    floatNumber(res.round.payoffA);
    if (state.finished) setTimeout(showEnd, window.FAST ? 0 : 900);
  } catch (e) {
    tileB.classList.remove('thinking');
    toast(e.message);
    renderGame();
  } finally {
    busy = false;
  }
}

function floatNumber(v) {
  if (window.FAST) return;
  const f = document.createElement('div');
  f.className = 'float ' + cls(v);
  f.textContent = fmt(v);
  document.querySelector('.duel').appendChild(f);
  setTimeout(() => f.remove(), 1400);
}

async function newGame() {
  state = await api('POST', '/api/reset');
  $('endOverlay').hidden = true;
  renderGame();
  toast('Розпочато нову гру');
}

function showEnd() {
  const won = state.trust >= 100;
  $('endIcon').textContent = won ? '🛡️' : '⚠️';
  $('endTitle').textContent = won ? 'Шахраї відмовилися від атак на клієнтів банку!' : 'Довіра впала до нуля: клієнти йдуть з банку.';
  $('endText').textContent = `Зіграно раундів: ${state.rounds.length}. Рахунок банку: ${fmt(state.totalA)} ${game.unit}.`;
  $('endOverlay').hidden = false;
}

async function showMaximin() {
  const r = await api('GET', '/api/maximin');
  const A = game.strategiesA, B = game.strategiesB, a = game.payoff;
  const best = new Set(r.maximinRows);
  const bestCols = new Set(r.minimaxCols);

  let table = '<tr><th></th>' + B.map((s, j) => `<th class="b">${s.code}</th>`).join('') + '<th class="extra-head">α<sub>i</sub> = min</th></tr>';
  a.forEach((row, i) => {
    table += `<tr><th class="row a">${A[i].code}</th>` +
      row.map((v, j) => `<td class="${cls(v)}${best.has(i) ? ' pick' : ''}">${fmt(v)}</td>`).join('') +
      `<td class="extra${best.has(i) ? ' pick' : ''}">${fmt(r.rowMin[i])}</td></tr>`;
  });
  table += '<tr><th class="row extra-head">β<sub>j</sub> = max</th>' +
    r.colMax.map((v, j) => `<td class="extra${bestCols.has(j) ? ' pick' : ''}">${fmt(v)}</td>`).join('') + '<td class="blank"></td></tr>';

  const names = r.maximinRows.map((i) => `${A[i].code} «${esc(A[i].name)}»`).join(', ');
  const saddle = r.hasSaddlePoint
    ? `Сідлова точка: ${r.saddlePoints.map((p) => `(${A[p[0]].code}, ${B[p[1]].code})`).join(', ')}, ціна гри v = ${fmt(r.alpha)} ${game.unit}.`
    : `α = ${fmt(r.alpha)} ≠ β = ${fmt(r.beta)}, тому сідлової точки немає. Ціна гри лежить у межах ${fmt(r.alpha)} ≤ v ≤ ${fmt(r.beta)}.`;

  $('maximinBody').innerHTML = `
    <div class="mm-grid">
      <table class="matrix-table">${table}</table>
      <div class="mm-steps">
        <div class="mm-step"><b>1. Мінімуми рядків.</b> Для кожного заходу A<sub>i</sub> шукаємо найгірший результат:
          ${r.rowMin.map((v, i) => `α<sub>${i + 1}</sub> = ${fmt(v)}`).join('; ')}.</div>
        <div class="mm-step"><b>2. Нижня ціна гри (максимін).</b> α = max α<sub>i</sub> = <b>${fmt(r.alpha)} ${game.unit}</b>.</div>
        <div class="mm-step"><b>3. Верхня ціна гри (мінімакс).</b> β = min β<sub>j</sub> = <b>${fmt(r.beta)} ${game.unit}</b>
          (${r.minimaxCols.map((j) => B[j].code).join(', ')}).</div>
      </div>
    </div>
    <div class="mm-result">
      <div class="big">Оптимальна (максимінна) стратегія гравця A: ${names}</div>
      <div>Гарантований результат банку за будь-якої схеми шахраїв — не гірше ніж ${fmt(r.alpha)} ${game.unit} за раунд.</div>
    </div>
    <p class="mm-note">${saddle} Результат обчислено сервером за поточною матрицею гри.</p>`;
  $('maximinOverlay').hidden = false;
  optimalRows = r.maximinRows;
  renderGame();
}

function renderAll() {
  optimalRows = [];
  renderAbout();
  renderMatrixTab();
  renderChoices();
  renderGame();
}

async function init() {
  document.querySelectorAll('.tab').forEach((b) => b.addEventListener('click', () => showTab(b.dataset.tab)));
  $('btnApply').addEventListener('click', applyMatrix);
  $('btnRevert').addEventListener('click', () => { renderMatrixTab(); setStatus('Зміни скасовано.', ''); });
  $('btnDefault').addEventListener('click', defaultMatrix);
  $('btnNewGame').addEventListener('click', newGame);
  $('btnEndNewGame').addEventListener('click', newGame);
  $('btnMaximin').addEventListener('click', showMaximin);
  $('btnCloseMaximin').addEventListener('click', () => ($('maximinOverlay').hidden = true));
  $('maximinOverlay').addEventListener('click', (e) => { if (e.target.id === 'maximinOverlay') e.target.hidden = true; });
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') $('maximinOverlay').hidden = true;
    if (!$('page-play').hidden && /^[1-9]$/.test(e.key) && document.activeElement.tagName !== 'INPUT') {
      const i = +e.key - 1;
      if (game && i < game.strategiesA.length) play(i);
    }
  });
  try {
    [game, state] = await Promise.all([api('GET', '/api/game'), api('GET', '/api/state')]);
    renderAll();
    const tab = location.hash.slice(1);
    showTab(['about', 'matrix', 'play'].includes(tab) ? tab : 'play');
  } catch (e) {
    document.querySelector('main').innerHTML = `<div class="card">Не вдалося з'єднатися із сервером гри: ${esc(e.message)}</div>`;
  }
}

init();
