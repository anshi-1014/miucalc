{
const { Node, ch, chars, rowOf, toText, evaluate, forms, Editor, lay, ERR } = Calc;
const $ = id => document.getElementById(id), root = document.documentElement, calm = matchMedia('(prefers-reduced-motion:reduce)').matches, cl = (v, a, b) => Math.max(a, Math.min(b, v)), mix = (a, b, p) => a + (b - a) * p;
const FONT = 'Roboto,"MiSans","PingFang SC","Noto Sans SC","Microsoft YaHei",system-ui,sans-serif';
const cfg = { lang: 'en', skin: 0, mode: 0, wall: 'ocean' }; try { Object.assign(cfg, JSON.parse(localStorage.getItem('miucalc') || '{}')); } catch {}
const keep = () => { try { localStorage.setItem('miucalc', JSON.stringify(cfg)); } catch {} }, zh = () => cfg.lang !== 'en', tr = (z, e) => zh() ? z : e;
let tt; const toast = s => { $('toast').textContent = s; $('toast').classList.add('on'); clearTimeout(tt); tt = setTimeout(() => $('toast').classList.remove('on'), 1800); };

/* ---------- 弹簧，和 App 一样 ---------- */
class Sp { constructor(v = 0, k = 420, z = .78) { this.v = this.t = v; this.d = 0; this.k = k; this.z = z; } to(t) { this.t = t; return this; } set(v) { this.v = this.t = v; this.d = 0; return this; }
 step(dt) { if (this.v === this.t && !this.d) return false; if (calm) { this.set(this.t); return true; } const c = 2 * this.z * Math.sqrt(this.k), n = Math.ceil(dt / .004) || 1, h = dt / n; for (let i = 0; i < n; i++) { this.d += (this.k * (this.t - this.v) - c * this.d) * h; this.v += this.d * h; } if (Math.abs(this.t - this.v) < 1e-3 && Math.abs(this.d) < .02) this.set(this.t); return true; } }
let going = false, last = 0; const kick = () => { if (!going) { going = true; last = 0; requestAnimationFrame(frame); } };
function frame(t) { const dt = last ? Math.min(.034, (t - last) / 1000) : .016; last = t; let on = open.step(dt); if (on) place(); on = scene(dt) || on; draw(); for (const s of segs) on = s.step(dt) || on; if (on) requestAnimationFrame(frame); else going = false; }

/* ---------- 计算状态 ---------- */
const ed = new Editor(), S = { done: false, deg: true, ans: null, err: null, res: null, forms: [], form: null }; let undo = [], redo = [];
const hasDot = r => r.c.some(n => n.is('.') || n.s.some(hasDot));
function shownForm(v) { S.res = v; S.forms = forms(v); S.form = hasDot(ed.root) ? S.forms[S.forms.length - 1] : S.forms[0]; }
function live() { S.forms = []; S.form = null; if (!ed.empty && !ed.root.c.every(n => n.is('0123456789.'))) try { shownForm(evaluate(ed.root, { deg: S.deg, ans: S.ans })); } catch (e) { if (!e.k) throw e; } }
const sig = () => { const f = r => r.c.map(n => n.t + n.v + '(' + n.s.map(f).join('|') + ')').join(''); return f(ed.root); };
function press(id) {
  if (id === 'undo' || id === 'redo') { const a = id === 'undo' ? undo : redo, b = id === 'undo' ? redo : undo; if (!a.length) return; b.push(ed.save()); ed.load(a.pop()); S.done = false; S.err = null; live(); return layShow(); }
  const was = ed.save(), old = sig(), wasDone = S.done; act(id); if (sig() !== old && !(ed.empty && !was.root.c.length)) { undo.push(was); if (undo.length > 80) undo.shift(); redo = []; } if (S.done && !wasDone) $('spoken').textContent = toText(ed.root.c) + ' = ' + toText(S.form.c); layShow();
}
function act(id) {
  const begin = keepAns => { if (!S.done) return; S.done = false; ed.reset(); if (keepAns) ed.ins(new Node('VAR', 'Ans')); }, put = (s, k) => { begin(k); ed.type(s); }; S.err = null;
  if (/^\d$/.test(id)) put(id);
  else switch (id) {
    case 'dot': put('.'); break; case 'pi': put('π'); break; case 'e': put('e'); break; case 'lp': put('('); break; case 'rp': put(')'); break;
    case 'add': put('+', 1); break; case 'sub': put('−', 1); break; case 'mul': put('×', 1); break; case 'div': put('÷', 1); break; case 'pct': put('%', 1); break; case 'fact': put('!', 1); break;
    case 'sin': case 'cos': case 'tan': case 'asin': case 'acos': case 'atan': case 'ln': case 'log': begin(); ed.ins(new Node('FN', id)); break;
    case 'frac': begin(); ed.struct('FRAC'); break; case 'sqrt': begin(); ed.struct('SQRT'); break; case 'root': begin(); ed.struct('ROOT'); break; case 'abs': begin(); ed.struct('ABS'); break;
    case 'pow': begin(1); ed.power(); break; case 'sq': begin(1); ed.power('2'); break; case 'inv': begin(1); ed.power('−1'); break; case 'exp': begin(1); ed.into(ed.ins(new Node('SCI')), 0); break;
    case 'ans': begin(); ed.ins(new Node('VAR', 'Ans')); break;
    case 'left': if (S.done) { S.done = false; ed.row = ed.root; ed.i = ed.root.c.length; } else ed.left(); break; case 'right': if (S.done) { S.done = false; ed.row = ed.root; ed.i = 0; } else ed.right(); break;
    case 'del': if (S.done) S.done = false; else ed.back(); break; case 'ac': S.done = false; ed.reset(); break;
    case 'sd': if (S.forms.length > 1) S.form = S.forms[(S.forms.indexOf(S.form) + 1) % S.forms.length]; else if (S.forms.length) toast(tr('这个结果只有一种写法', 'This result has only one form')); return;
    case 'eq': if (S.done || ed.empty) return; try { shownForm(evaluate(ed.root, { deg: S.deg, ans: S.ans })); S.done = true; S.ans = S.res; } catch (e) { if (!e.k) throw e; S.err = e.k; S.forms = []; S.form = null; } return;
  }
  live();
}

/* ---------- 按键 ---------- */
const F = (t, ...s) => new Node(t, '', s.map(x => typeof x === 'string' ? chars(x) : x)), w1 = s => [new Node('VAR', s)];
const svgText = s => [new Node('VAR', s)], KEY = {
  frac: [[F('FRAC', 'x', 'y')], '分数', 'Fraction', 1.12], sq: [[ch('x'), F('POW', '2')], '平方', 'Square'], sqrt: [[F('SQRT', 'x')], '平方根', 'Square root'], left: ['M15 6L9 12L15 18', '光标左移', 'Move left'], right: ['M9 6L15 12L9 18', '光标右移', 'Move right'],
  sin: [svgText('sin'), 'sin', 'sin'], cos: [svgText('cos'), 'cos', 'cos'], tan: [svgText('tan'), 'tan', 'tan'], ln: [svgText('ln'), 'ln', 'ln'], log: [svgText('log'), 'log', 'log'], asin: [[...svgText('sin'), F('POW', '−1')], '反 sin', 'Inverse sin'], acos: [[...svgText('cos'), F('POW', '−1')], '反 cos', 'Inverse cos'], atan: [[...svgText('tan'), F('POW', '−1')], '反 tan', 'Inverse tan'],
  pow: [[ch('x'), F('POW', 'y')], '任意次方', 'Power'], root: [[F('ROOT', 'n', 'x')], 'n 次方根', 'nth root'], inv: [[ch('x'), F('POW', '−1')], '倒数', 'Reciprocal'], fact: [chars('x!'), '阶乘', 'Factorial'], abs: [[F('ABS', 'x')], '绝对值', 'Absolute value'], lp: [[ch('(')], '左括号', 'Open bracket'], rp: [[ch(')')], '右括号', 'Close bracket'], pi: [[ch('π')], 'π', 'pi'], e: [[ch('e')], 'e', 'e'], exp: [[...svgText('×10'), F('POW', 'x')], '科学记数', 'Times ten to the power'], ans: [svgText('Ans'), '上次结果', 'Last answer'],
  ac: [svgText('AC'), '全部清除', 'Clear all'], del: ['M9 5.500H20.500V18.500H9L3.500 12ZM12 9.600L17 14.400M17 9.600L12 14.400', '删除', 'Delete'], pct: [[ch('%')], '百分号', 'Percent'], div: [svgText('÷'), '除', 'Divide'], mul: [svgText('×'), '乘', 'Multiply'], sub: [svgText('−'), '减', 'Minus'], add: [svgText('+'), '加', 'Plus'], eq: [svgText('='), '等于', 'Equals'], dot: [[ch('.')], '小数点', 'Decimal point'], sd: [[F('FRAC', 'x', 'y'), ...svgText('⇄'), ...chars('0.5')], '分数和小数互换', 'Switch fraction and decimal', .7]
};
for (let i = 0; i < 10; i++) KEY[i] = [[ch('' + i)], '' + i, '' + i];
// 前四排是科学键，最后一排常用
const ROWS = ['ans lp rp pi e', 'sin cos tan ln log', 'asin acos atan pow root', 'exp inv fact abs copy', 'frac sq sqrt left right'].map(r => r.split(' ')), NUM = ['ac del pct div', '7 8 9 mul', '4 5 6 sub', '1 2 3 add', 'sd 0 dot eq'].map(r => r.split(' '));
KEY.copy = ['M9 8.500a2 2 0 0 1 2-2h7a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2zM15 6.500V5.500a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2H9', '复制结果', 'Copy result'];
const mc = document.createElement('canvas').getContext('2d'), widths = {}, meas = s => { if (widths[s] === undefined) { mc.font = '100px ' + FONT; widths[s] = mc.measureText(s).width / 100; } return widths[s]; };
function shape(t) { const { x, y, w, h, z } = t; if (t.k === 'S') { const q = z * .5, m = y + h; return [[x + q * .06, m - Math.min(h * .42, z * .42)], [x + q * .24, m - Math.min(h * .5, z * .5)], [x + q * .5, m - z * .02], [x + q * .92, y], [x + w, y]]; } const l = t.k === 'L', a = l ? x + w * .85 : x + w * .15, b = l ? x + w * .1 : x + w * .9; return [a, y, b, y + h * .28, b, y + h * .72, a, y + h]; }
function face(id) {
  const [f, , , sc = 1] = KEY[id]; if (typeof f === 'string') return { w: .86, svg: `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${f}" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>`, box: 1.15 };
  const b = lay(rowOf(f), 100, meas, true), r = n => n.toFixed(1); let o = '';
  for (const t of b.items) if (t.k === 'T') o += `<text x="${r(t.x)}" y="${r(t.y)}" font-size="${r(t.z)}">${t.s}</text>`; else if (t.k === 'H') o += `<rect x="${r(t.x)}" y="${r(t.y)}" width="${r(t.w)}" height="${r(t.h)}" rx="${r(Math.min(t.w, t.h) / 2)}"/>`; else { const p = shape(t); o += `<path fill="none" stroke="currentColor" stroke-width="${r(t.z * .06)}" stroke-linecap="round" stroke-linejoin="round" d="${t.k === 'S' ? 'M' + p.map(q => q.map(r).join(' ')).join('L') : `M${r(p[0])} ${r(p[1])}C${p.slice(2).map(r).join(' ')}`}"/>`; }
  return { w: b.w / 100 * sc, svg: `<svg viewBox="0 -100 ${r(b.w)} 134" fill="currentColor" font-family='${FONT}' aria-hidden="true">${o}</svg>`, math: sc };
}
const cells = [], pad = $('calc');
function build() {
  const mk = (id, r, c, part) => { const el = document.createElement('button'), f = face(id); el.className = 'k ' + (id === 'eq' ? 'eq' : part === 's' ? 'fn' : /^(ac|del|pct|div|mul|sub|add)$/.test(id) ? 'op' : ''); el.innerHTML = f.svg; pad.append(el); const o = { id, r, c, part, el, f, svg: el.firstChild }; cells.push(o); let rep = 0, held = false;
    const off = () => { el.classList.remove('d'); el.style.scale = ''; clearTimeout(rep); };
    el.addEventListener('pointerdown', e => { if (e.button) return; el.classList.add('d'); el.style.scale = `${1 - 3.15 / o.g[2]} .928`; try { navigator.vibrate && navigator.vibrate(8); } catch {} held = false; if (id === 'del') { const again = () => { held = true; press('del'); rep = setTimeout(again, 70); }; rep = setTimeout(again, 420); } });
    for (const n of ['pointerup', 'pointercancel', 'pointerleave']) el.addEventListener(n, off); el.addEventListener('click', () => { if (held) { held = false; return; } id === 'copy' ? copy() : press(id); }); el.addEventListener('contextmenu', e => e.preventDefault()); };
  ROWS.forEach((r, i) => r.forEach((id, c) => mk(id, i, c, 's'))); NUM.forEach((r, i) => r.forEach((id, c) => mk(id, i, c, 'n')));
}
const copy = () => { if (!S.form) return toast(tr('还没有结果', 'No result yet')); const s = toText(S.form.c).replace(/−/g, '-'); navigator.clipboard?.writeText(s).then(() => toast(tr('已复制 ', 'Copied ') + s), () => toast(tr('这里不能复制', "Can't copy here"))); };

/* ---------- 位置。竖的上下叠，横的科学键放左边 ---------- */
const open = new Sp(0, 340, .8); let G = { W: 0, H: 0, wide: false, top: 0, ox: 0, oy: 0 }, WB = { w: 1, h: 1 };
function geo(p) {
  const { W, H, wide } = G, n = cl(Math.min(W, H) * .018, 6, 14), out = {};
  if (wide) { const gx = n * 2.2, c = (W - 7 * n - gx) / 9, tot = H < 400 ? H * .555 : cl(H * .62, 190, 5 * 104 + 4 * n), h = (tot - 4 * n) / 5, top = H - tot - 4; for (let r = 0; r < 5; r++) { for (let i = 0; i < 5; i++) out['s' + r + i] = [i * (c + n), top + r * (h + n), c, h, 1]; for (let i = 0; i < 4; i++) out['n' + r + i] = [5 * c + 4 * n + gx + i * (c + n), top + r * (h + n), c, h, 1]; } return { top, out, n }; }
  const lim = (v, a, b) => Math.max(a, Math.min(b, v)), c = lim(H * .6, Math.min(280, H * .64), H - 170), e = lim(H * .74, Math.min(330, H * .75), H - 140), q = lim(H * .058, 34, 56), bc = (c - q - 5 * n) / 5, be = (e - 9 * n) / 8.5; let y = H - 4; const hs = [0, 1, 2, 3, 4, 5, 6, 7, 8, 9].map(i => Math.max(0, mix(i < 4 ? 0 : i === 4 ? q : bc, i < 5 ? be * .7 : be, p))), gs = hs.map((_, i) => i < 1 ? 0 : i < 5 ? n * Math.max(0, p) : n);
  y -= hs.reduce((a, b) => a + b) + gs.reduce((a, b) => a + b); const top = y; hs.forEach((h, r) => { y += gs[r]; const s = r < 5, k = s ? 5 : 4, w = (W - (k - 1) * n) / k, a = r < 4 ? cl(p * 1.7 - (3 - r) * .16, 0, 1) : 1; for (let i = 0; i < k; i++) out[(s ? 's' + r : 'n' + (r - 5)) + i] = [i * (w + n), y, w, h, a]; y += h; }); return { top, out, n };
}
function place() {
  const g = geo(open.v); G.top = g.top; const big = Math.min(G.W, 1000) > 560;
  for (const o of cells) { const q = g.out[o.part + o.r + o.c], [x, y, w, h, a] = q, s = o.el.style; o.g = q; if (a < .01 || h < 4) { s.display = 'none'; continue; } s.display = ''; s.opacity = a < 1 ? a : ''; s.width = w + 'px'; s.height = h + 'px'; s.borderRadius = Math.min(w, h) / 2 * .62 + 'px'; s.setProperty('--bx', -(G.ox + x) + 'px'); s.setProperty('--by', -(G.oy + y) + 'px'); s.translate = `${x}px ${y}px`;
    const fz = o.part === 's' ? cl(Math.min(h * .43, w * .3), 9, big ? 25 : 20) : cl(Math.min(h * .46, w * .4), 14, big ? 42 : 34), f = o.f; if (f.box) o.svg.style.width = fz * f.box + 'px'; else { const k = Math.min(1, w * .84 / (f.w * fz)); o.svg.style.width = f.w * fz * k + 'px'; } }
  $('bar').style.transform = `translateY(${g.top - 42}px)`; layShow();
}
function size() {
  // 滚动时首屏会缩小，所以用排版尺寸，不用画面上的尺寸
  const hero = $('hero'), r = { width: pad.offsetWidth, height: pad.offsetHeight, left: 0, top: 0 }, hr = { width: hero.offsetWidth, height: hero.offsetHeight }; if (!r.width) return; for (let e = pad; e && e !== hero; e = e.offsetParent) { r.left += e.offsetLeft; r.top += e.offsetTop; } root.style.setProperty('--hero', hr.height + 'px'); const wide = r.width >= 600 && r.width / r.height >= .95, first = !G.W, flip = wide !== G.wide; G = { ...G, W: r.width, H: r.height, wide, ox: r.left, oy: r.top };
  $('hand').style.visibility = wide ? 'hidden' : ''; if (first || flip) { const big = !wide && r.width >= 560; open.set(big ? 1 : 0); $('hand').setAttribute('aria-expanded', big); }
  const wh = hr.height; if (hr.width !== WB.w || wh !== WB.h) { WB = { w: hr.width, h: wh }; paper(); } const c = $('show'), d = Math.min(3, devicePixelRatio || 1); c.width = r.width * d; c.height = r.height * d; c.style.height = r.height + 'px'; place(); jump = true; layShow(); draw();
}
const setOpen = o => { open.to(o ? 1 : 0); $('hand').setAttribute('aria-expanded', !!o); kick(); };
{ let d = null; const h = $('hand'); h.addEventListener('pointerdown', e => { d = { y: e.clientY, p: open.v, m: false, s: Math.max(60, geo(0).top - geo(1).top) }; h.setPointerCapture(e.pointerId); }); h.addEventListener('pointermove', e => { if (!d) return; const y = d.y - e.clientY; if (Math.abs(y) > 5) d.m = true; if (d.m) { let p = d.p + y / d.s; p = p > 1 ? 1 + (p - 1) * .2 : p < 0 ? p * .2 : p; open.set(p); place(); kick(); } }); const up = () => { if (!d) return; setOpen(d.m ? open.v > .5 : open.t < .5); d = null; }; h.addEventListener('pointerup', up); h.addEventListener('pointercancel', up); h.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); e.stopPropagation(); setOpen(open.t < .5); } }); }

/* ---------- 显示区：每个字都是一个会动的小图 ---------- */
const spr = new Map(), exA = new Sp(1), reA = new Sp(.55), cx = new Sp(0, 900), cy = new Sp(0, 900), ch2 = new Sp(40, 900); let carets = [], shift = 0, jump = true, blink = true, blinkT;
function layShow() {
  if (!G.W) return; const W = G.W, top = 4, av = Math.max(56, G.top - 46 - top), px = 8, w = W - 2 * px, fs = cl(Math.min(W / 370, av / 170), .8, 2.1), bot = -46, list = []; let rh = S.err ? 34 : 0, res = null;
  if (S.form) { const row = rowOf([new Node('VAR', '='), ...S.form.c]), tag = (r, p) => r.c.forEach((n, i) => { n.id = p + i; n.s.forEach((q, k) => tag(q, p + i + '.' + k + '/')); }); tag(row, 'r'); let z = (S.done ? 54 : 27) * fs, r = lay(row, z, meas); const q = Math.min(1, w / r.w, av * (S.done ? (av < 130 ? .48 : .58) : .36) / (r.a + r.d)); if (q < 1) { z = Math.max(12, z * q); r = lay(row, z, meas); } res = r; rh = r.a + r.d + (S.done ? 14 : 10) * fs; }
  let ez = (S.done ? 25 : 46) * fs, e = lay(ed.root, ez, meas); const eh = Math.max(24, av - rh); for (let i = 0; i < 4; i++) { const q = Math.min(1, Math.max(w / Math.max(1, e.w), S.done ? .5 : .62 * 46 * fs / ez), eh / (e.a + e.d)); if (q <= .985 && ez > 13) { ez = Math.max(13, ez * q); e = lay(ed.root, ez, meas); } }
  const cur = e.carets.find(c => c.row === ed.row && c.i === ed.i), over = Math.max(0, e.w - w); let x0 = W - px - e.w; if (over && cur && !S.done) { const at = x0 + shift + cur.x; if (at < px + 16) shift += px + 16 - at; if (at > W - px) shift -= at - (W - px); shift = cl(shift, 0, over); x0 += shift; } else shift = 0;
  if (res) for (const t of res.items) { t.x += W - px - res.w; t.y += bot - res.d; t.g = 1; list.push(t); } const y0 = bot - rh - e.d; for (const t of e.items) { t.x += x0; t.y += y0; list.push(t); } for (const c of e.carets) { c.x += x0; c.y += y0; } carets = e.carets;
  const seen = new Set(); for (const t of list) { const key = String(t.key); seen.add(key); let o = spr.get(key); if (!o) { o = { k: t.k, x: new Sp(t.x), y: new Sp(t.y), w: new Sp(t.w || 0), h: new Sp(t.h || 0), z: new Sp(t.z), a: new Sp(0) }; if (t.k === 'T' && !calm) { o.z.v = t.z * .6; o.x.v += meas(t.s) * t.z * .2; } spr.set(key, o); } o.dead = false; o.s = t.s; o.op = t.op; o.g = t.g || 0; for (const n of ['x', 'y', 'w', 'h', 'z']) jump ? o[n].set(t[n] || 0) : o[n].to(t[n] || 0); o.a.to(1); if (jump) o.a.set(1); }
  for (const [k, o] of spr) if (!seen.has(k) && !o.dead) { if (jump) spr.delete(k); else { o.dead = true; o.a.to(0); } }
  exA.to(S.done ? .55 : 1); reA.to(S.done ? 1 : .55); if (cur) { const f = jump ? 'set' : 'to'; cx[f](cur.x); cy[f](cur.y - cur.z * .72); ch2[f](cur.z * .84); } jump = false; blink = true; clearInterval(blinkT); blinkT = setInterval(() => { blink = !blink; draw(); }, 540);
  $('undo').disabled = !undo.length; $('redo').disabled = !redo.length; kick();
}
function scene(dt) { let on = false; for (const [k, o] of spr) { for (const n of ['x', 'y', 'w', 'h', 'z', 'a']) on = o[n].step(dt) || on; if (o.dead && o.a.v < .02) spr.delete(k); } for (const s of [exA, reA, cx, cy, ch2]) on = s.step(dt) || on; return on; }
let ink = '#000', acc = '#2a86d8';
function draw() {
  const c = $('show'), g = c.getContext('2d'), d = c.width / (G.W || 1); g.setTransform(d, 0, 0, d, 0, 0); g.clearRect(0, 0, G.W, G.H); g.lineCap = g.lineJoin = 'round'; g.save(); g.beginPath(); g.rect(0, 0, G.W, Math.max(0, G.top - 40)); g.clip(); g.translate(0, G.top);
  for (const o of spr.values()) { const a = cl(o.a.v, 0, 1) * (o.g ? reA.v : exA.v), t = { k: o.k, x: o.x.v, y: o.y.v, w: o.w.v, h: o.h.v, z: o.z.v }; if (a < .01) continue; g.globalAlpha = a; g.fillStyle = g.strokeStyle = o.op || o.k === 'B' ? acc : ink;
    if (o.k === 'T') { g.font = t.z.toFixed(2) + 'px ' + FONT; g.fillText(o.s, t.x, t.y); } else if (o.k === 'H') { g.beginPath(); g.roundRect(t.x, t.y, Math.max(0, t.w), Math.max(0, t.h), Math.min(t.w, t.h) / 2); g.fill(); } else if (o.k === 'B') { g.globalAlpha = a * .7; g.lineWidth = 1.5; g.setLineDash([3, 3]); g.beginPath(); g.roundRect(t.x, t.y, Math.max(0, t.w), Math.max(0, t.h), 4); g.stroke(); g.setLineDash([]); }
    else { const p = shape(t); g.lineWidth = Math.max(1.5, t.z * .06); g.beginPath(); if (o.k === 'S') p.forEach((q, i) => i ? g.lineTo(...q) : g.moveTo(...q)); else { g.moveTo(p[0], p[1]); g.bezierCurveTo(...p.slice(2)); } g.stroke(); } }
  g.globalAlpha = 1; if (S.err) { g.fillStyle = root.classList.contains('dk') ? '#ff7a66' : '#c02413'; g.font = '16px ' + FONT; g.textAlign = 'right'; g.fillText(ERR[S.err][zh() ? 0 : 1], G.W - 8, -54); g.textAlign = 'left'; }
  if (!S.done && blink) { g.fillStyle = acc; g.beginPath(); g.roundRect(cx.v - 1.1, cy.v, 2.2, ch2.v, 1.1); g.fill(); } g.restore();
}
$('show').addEventListener('click', e => { const r = $('show').getBoundingClientRect(), x = (e.clientX - r.left) * G.W / r.width, y = (e.clientY - r.top) * G.H / r.height - G.top; if (y > -40) return; if (S.done) { S.done = false; layShow(); } const c = carets.reduce((a, c) => { const d = Math.hypot(c.x - x, (c.y - c.z * .3 - y) * 1.3); return d < a[0] ? [d, c] : a; }, [1e9])[1]; if (c) { ed.row = c.row; ed.i = c.i; S.err = null; live(); layShow(); } });

/* ---------- 壁纸 ---------- */
const PAPER = [['none', '无', 'None', '#ff6900'], ['spots', '光斑', 'Spots', '#ff6900'], ['ocean', '海蓝', 'Ocean', '#2a86d8'], ['mint', '薄荷', 'Mint', '#12996f'], ['violet', '紫霞', 'Violet', '#8457f0'], ['sunset', '日落', 'Sunset', '#e0607a']];
const SKY = { none: ['#f7f7f7', '#000000'], spots: ['#ffe3cf', '#35204a'], ocean: ['#f1f9ff', '#0c1a2c'], mint: ['#f1fcf7', '#0d241f'], violet: ['#f8f1ff', '#1d1233'], sunset: ['#fff7ea', '#1f1430'] };
function wall(g, w, h, id, dk) {
  const u = Math.min(w, h * .72), grad = (cs, x1 = 0, y1 = h) => { const q = g.createLinearGradient(0, 0, x1, y1); cs.forEach((c, i) => q.addColorStop(i / (cs.length - 1), c)); g.fillStyle = q; g.fillRect(0, 0, w, h); };
  const blob = (x, y, r, c, a = .75) => { const q = g.createLinearGradient(0, h * y - u * r, 0, h * y + u * r); q.addColorStop(0, c); q.addColorStop(1, c + Math.round(a * 255).toString(16).padStart(2, '0')); g.fillStyle = q; g.beginPath(); g.arc(w * x, h * y, u * r, 0, 7); g.fill(); };
  const wave = (y, amp, turns, sh, c) => { const n = Math.max(1, w / u * .62) * turns; g.fillStyle = c; g.beginPath(); g.moveTo(0, h); for (let i = 0; i <= 96; i++) { const t = i / 96; g.lineTo(w * t, h * y + u * amp * Math.sin((t * n + sh) * 6.2832)); } g.lineTo(w, h); g.fill(); };
  if (id === 'ocean') { dk ? grad(['#0c1a2c', '#0d2b4b']) : grad(['#f1f9ff', '#cbe7ff']); blob(.8, .47, .17, dk ? '#2f6c9e' : '#ffe9b8', dk ? .5 : .7); wave(.56, .045, 1, .1, dk ? '#114b78' : '#9fd6f8'); wave(.7, .05, 1.1, .55, dk ? '#0e5c93' : '#68b9f0'); wave(.85, .04, 1.3, .2, dk ? '#0a3f6c' : '#4699e0'); }
  else if (id === 'mint') { grad(dk ? ['#0d241f', '#0b3a31'] : ['#f1fcf7', '#cff3e3'], w); blob(.05, .56, .4, dk ? '#14695a' : '#9ce6cb'); blob(.98, .7, .42, dk ? '#1c8a66' : '#63cfa8'); blob(.32, .97, .38, dk ? '#2f6b34' : '#bfe99b'); }
  else if (id === 'violet') { grad(dk ? ['#1d1233', '#2b1950'] : ['#f8f1ff', '#e4d7ff'], w); (dk ? ['#57339f', '#8a3180', '#3d3199'] : ['#cdb2ff', '#f3b1e2', '#a998ff']).forEach((c, i) => { const y = [.46, .64, .84][i], t = .13; g.fillStyle = c; g.beginPath(); g.moveTo(0, h * (y + .13)); g.lineTo(w, h * (y - .07)); g.lineTo(w, h * (y - .07 + t)); g.lineTo(0, h * (y + .13 + t)); g.fill(); }); }
  else if (id === 'sunset') { grad(dk ? ['#1f1430', '#54243f', '#7a3a33'] : ['#fff7ea', '#ffdcc4', '#f9b7b4']); blob(.52, .54, .22, dk ? '#a8487a' : '#ffa08c', .8); wave(.68, .07, .8, .1, dk ? '#5a2a55' : '#e79aaf'); wave(.82, .06, 1.1, .6, dk ? '#351d48' : '#a98ad0'); }
  else if (id === 'spots') { grad(dk ? ['#35204a', '#10304f'] : ['#ffe3cf', '#c9deff'], w); blob(.86, .52, .33, dk ? '#ad4700' : '#ffaa6b'); blob(.14, .66, .3, dk ? '#1a756e' : '#9be3d4'); blob(.8, .9, .27, dk ? '#5b3a9c' : '#c2b2ff'); }
  else { g.fillStyle = dk ? '#000' : '#f7f7f7'; g.fillRect(0, 0, w, h); }
}
/** 和 App 一样：整张先缩小模糊一次，按键只切自己那一块 */
function blur(c, r) { const g = c.getContext('2d'), { width: w, height: h } = c, im = g.getImageData(0, 0, w, h), a = im.data, b = new Float32Array(a.length), box = (s, d, n, m, st, sm) => { for (let j = 0; j < m; j++) for (let q = 0; q < 3; q++) { let t = 0; const at = i => s[(j * sm + cl(i, 0, n - 1) * st) * 4 + q]; for (let i = -r; i <= r; i++) t += at(i); for (let i = 0; i < n; i++) { d[(j * sm + i * st) * 4 + q] = t / (2 * r + 1); t += at(i + r + 1) - at(i - r); } } }; for (let k = 0; k < 3; k++) { box(a, b, w, h, 1, w); box(b, a, h, w, w, 1); } g.putImageData(im, 0, 0); }
const dark = () => cfg.mode ? cfg.mode === 2 : root.dataset.theme ? root.dataset.theme === 'dark' : matchMedia('(prefers-color-scheme:dark)').matches;
function bake() {
  const dk = dark(), { w, h } = WB;
  const s = document.createElement('canvas'), k = Math.max(w, h) / 260; s.width = Math.max(8, w / k); s.height = Math.max(8, h / k); const q = s.getContext('2d', { willReadFrequently: true }); q.scale(s.width / w, s.height / h); wall(q, w, h, cfg.wall, dk); blur(s, Math.max(1, Math.round((cfg.skin ? 12 : 20) / k))); return cfg.wall === 'none' ? '' : s.toDataURL();
}
function hang(url) { const { w, h } = WB, d = Math.min(1.5, devicePixelRatio || 1), c = $('wall'), c2 = $('wall2'), st = root.style; for (const e of [c, c2]) { e.width = w * d; e.height = h * d; e.style.height = h + 'px'; } const g = c.getContext('2d'); g.scale(d, d); wall(g, w, h, cfg.wall, dark()); c2.getContext('2d').drawImage(c, 0, 0); const q = SKY[cfg.wall][dark() ? 1 : 0]; document.querySelector('meta[name=theme-color]').content = q; st.setProperty('--bl', url ? `url(${url})` : 'none'); st.setProperty('--bw', w + 'px'); st.setProperty('--bh', h + 'px'); }
const paper = () => hang(bake());
/** 等滑块滑到位才换颜色，不然新旧画面会叠出两个滑块 */
const rest = () => new Promise(r => { const t = performance.now(), q = () => segs.every(s => s.idle()) || performance.now() - t > 300 ? r() : setTimeout(q, 12); q(); });
let turn = 0; function look(first) {
  if (first === true) return dress(bake()); const n = ++turn, url = bake(), im = new Image(); im.src = url || 'data:image/gif;base64,R0lGODlhAQABAAAAACwAAAAAAQABAAA='; const go = () => { if (n === turn) fade(() => dress(url)); }; Promise.all([im.decode().catch(() => {}), rest()]).then(go);
}
/** 换颜色：旧画面和新画面叠着过渡，过程中照样能按 */
let vt; function fade(f) {
  if (calm || document.hidden || !document.startViewTransition) return f(); const was = root.classList.contains('dk'), now = dark(); root.dataset.go = was === now ? 'swap' : now ? 'night' : 'day'; const t = vt = document.startViewTransition(f), done = () => { if (vt === t) delete root.dataset.go; }; t.ready.catch(() => {}); t.finished.then(done, done);
}
/** 过渡时画面是快照，浏览器只会点到最外层；这里按位置找到真正的按键，把手势转给它 */
let hand = null; {
  const at = e => { const y = e.clientY, a = document.querySelector('#more').getBoundingClientRect().top, b = document.querySelector('.end').getBoundingClientRect().bottom, zone = y < a ? '#hero' : y < b ? '.sheet' : '#get'; return [...document.querySelectorAll('button,a,.seg')].find(q => { if (!q.closest(zone) || q.disabled) return false; const r = q.getBoundingClientRect(); return r.width && e.clientX >= r.left && e.clientX <= r.right && y >= r.top && y <= r.bottom; }); };
  const pass = (e, n) => { if (e.target !== hand.el && !hand.el.contains(e.target)) hand.el.dispatchEvent(new PointerEvent(n, { clientX: e.clientX, clientY: e.clientY, pointerId: e.pointerId, pointerType: e.pointerType, button: 0 })); };
  addEventListener('pointerdown', e => { if (!e.isTrusted || e.button || e.target !== root || !root.dataset.go) return; const el = at(e); if (el) { hand = { el, x: e.clientX, y: e.clientY, id: e.pointerId }; pass(e, 'pointerdown'); } }, true);
  addEventListener('pointermove', e => { if (e.isTrusted && hand && e.pointerId === hand.id) pass(e, 'pointermove'); }, true);
  addEventListener('pointerup', e => { if (!e.isTrusted || !hand || e.pointerId !== hand.id) return; pass(e, 'pointerup'); const h = hand; hand = null; if (!h.el.classList.contains('seg') && Math.hypot(e.clientX - h.x, e.clientY - h.y) < 24) h.el.click(); }, true);
  addEventListener('pointercancel', e => { if (e.isTrusted && hand && e.pointerId === hand.id) { pass(e, 'pointercancel'); hand = null; } }, true);
}
function dress(url) {
  const dk = dark(), p = PAPER.find(x => x[0] === cfg.wall) || PAPER[2]; root.classList.toggle('dk', dk); root.classList.toggle('gl', cfg.skin === 1); root.lang = cfg.lang; acc = p[3]; const st = root.style; st.setProperty('--ac', acc); st.setProperty('--act', dk ? acc : { '#ff6900': '#c24e00', '#2a86d8': '#1d6db6', '#12996f': '#0c7655', '#8457f0': '#6c3fdc', '#e0607a': '#bb3b56' }[acc]); st.setProperty('--on', acc === '#ff6900' ? '#1c0c00' : '#fff'); ink = dk ? '#f2f2f2' : '#000';
  for (const o of cells) o.el.setAttribute('aria-label', KEY[o.id][zh() ? 1 : 2]); hang(url); thumbs(); segs.forEach(s => s.names()); $('deg').textContent = S.deg ? 'DEG' : 'RAD'; words(); keep(); draw();
}
function thumbs() { [...$('walls').children].forEach((b, i) => { const [id, z, e] = PAPER[i]; b.setAttribute('aria-label', tr(z, e)); b.title = tr(z, e); b.setAttribute('aria-pressed', cfg.wall === id); const c = b.firstChild; c.width = 120; c.height = 146; wall(c.getContext('2d'), 120, 146, id, dark()); }); }
for (const [id] of PAPER) { const b = document.createElement('button'); b.append(document.createElement('canvas')); b.addEventListener('click', () => { cfg.wall = id; look(); }); $('walls').append(b); }

/* ---------- 分段按钮：可以点，也可以按住拖 ---------- */
const segs = []; function seg(el, opts, get, set) {
  const n = opts().length; el.innerHTML = '<i></i>' + '<span></span>'.repeat(n); el.tabIndex = 0; el.setAttribute('role', 'slider'); el.setAttribute('aria-valuemin', 1); el.setAttribute('aria-valuemax', n); const b = el.firstChild, sp = [...el.querySelectorAll('span')], hd = new Sp(get(), 700, .82), tl = new Sp(get(), 420, 1), pr = new Sp(0, 1754, .99); let d = null, hov = get();
  const lit = i => { hov = i; sp.forEach((s, j) => s.classList.toggle('on', i === j)); el.setAttribute('aria-valuenow', i + 1); el.setAttribute('aria-valuetext', opts()[i]); }, cell = e => { const r = el.getBoundingClientRect(); return (e.clientX - r.left - 5) / ((r.width - 10) / n); }, down = o => { pr.k = o ? 1754 : 438; pr.to(o ? 1 : 0); kick(); }, go = i => { lit(i); hd.to(i); tl.to(i); kick(); if (i !== get()) set(i); };
  const o = { idle: () => Math.abs(hd.v - hd.t) < .015 && Math.abs(tl.v - tl.t) < .03, step(dt) { const a = hd.step(dt), c = tl.step(dt), e = pr.step(dt); o.draw(); return a || c || e; }, draw() { const c = (el.clientWidth - 10) / n, a = Math.min(hd.v, tl.v), z = Math.min(Math.max(hd.v, tl.v), a + .3), h = 36 * (1 - .09 * pr.v), s = 3.15 * pr.v; b.style.cssText = `width:${(z - a + 1) * c - s}px;height:${h}px;transform:translate(${5 + a * c + s / 2}px,${5 + (36 - h) / 2}px)`; }, names() { sp.forEach((s, i) => s.textContent = opts()[i]); el.setAttribute('aria-label', opts().join(' | ')); lit(get()); hd.to(get()); tl.to(get()); o.draw(); } }; segs.push(o);
  el.addEventListener('pointerdown', e => { if (e.button) return; const f = cell(e); d = { f, gap: hd.v - f + .5, x: e.clientX, m: false }; down(1); }); el.addEventListener('pointermove', e => { if (!d) return; if (!d.m) { if (Math.abs(e.clientX - d.x) < 7) return; d.m = true; try { el.setPointerCapture(e.pointerId); } catch {} } const f = cell(e), k = Math.abs(d.gap) <= .5 ? 1 : Math.max(0, 1 - Math.abs(f - d.f) / .35), x = cl(f - .5 + d.gap * k, 0, n - 1); hd.set(x); tl.to(x); const i = Math.round(x); if (i !== hov) lit(i); kick(); });
  const end = (e, ok) => { if (!d) return; down(0); if (d.m) go(Math.round(hd.v)); else if (ok) go(cl(Math.floor(cell(e)), 0, n - 1)); d = null; }; el.addEventListener('pointerup', e => end(e, true)); el.addEventListener('pointercancel', e => end(e, false)); el.addEventListener('pointerleave', e => { if (d && !d.m) end(e, false); }); el.addEventListener('keydown', e => { const k = { ArrowLeft: -1, ArrowRight: 1 }[e.key]; if (k) { e.preventDefault(); e.stopPropagation(); go(cl(hov + k, 0, n - 1)); } });
}

/* ---------- 介绍 ---------- */
const PICS = [['money', '汇率', 'Currency', '150 多种货币，几种同时看，没网也能用上次的汇率', 'Over 150 currencies, several at once. Offline, it uses the last rates'], ['convert', '15 种换算', '15 converters', '长度、温度、税、理财等，图标可以自己排', 'Length, temperature, tax, finance and more. Arrange the icons yourself'], ['walls', '壁纸', 'Wallpapers', '七款预设，也能用自己的照片，主题色跟着变', 'Seven built in, or use your own photos. The theme colour follows'], ['liquid', '液态玻璃', 'Liquid glass', '边缘会折射背后的壁纸，模糊和折射都可以调。需要安卓 13 以上', 'Edges bend the wallpaper behind them. Adjust the blur and refraction. Needs Android 13 or later']];
const LIST = [['历史记录', 'History', '左滑删除，右滑置顶，删错可以撤销', 'Swipe left to delete, right to pin, and undo a delete'], ['按键随你排', 'Your own keypad', '拖动换位，也可以换成别的功能', 'Drag keys around, or swap in other functions'], ['经典布局', 'Classic layout', '喜欢传统科学计算器，可以一键切换', 'Prefer a traditional scientific calculator? Switch in one tap'], ['流畅的过渡', 'Smooth transitions', '换样式、深浅色和壁纸时慢慢变过去，动画的速度和弹性可以调', 'Styles, dark mode and wallpapers fade from one to the next. Adjust the speed and bounce'], ['换个图标', 'App icons', '8 款图标随你选，还有一款隐藏的', 'Eight to choose from, and a hidden one to find'], ['横屏和平板', 'Landscape and tablets', '手机横放时，函数键在数字左边展开', 'Turn your phone sideways and the scientific keys open out on the left'], ['保护隐私', 'Private', '只在拿汇率和检查更新时联网，算式和照片不会离开手机', 'It only goes online for rates and update checks. Calculations and photos stay on your phone']];
const words = () => { const i = zh() ? 0 : 1, l = zh() ? 'zh' : 'en'; if ($('pics').dataset.l === l) return; $('pics').dataset.l = l; $('pics').innerHTML = PICS.map(p => `<li><img src="img/${l}-${p[0]}.webp" width="540" height="1200" loading="lazy" alt="${p[1 + i]}"><h3>${p[1 + i]}</h3><p>${p[3 + i]}</p></li>`).join(''); $('list').innerHTML = LIST.map(p => `<li><b>${p[i]}</b><span>${p[2 + i]}</span></li>`).join(''); };

/* ---------- 开始 ---------- */
// 宽屏时介绍在计算器左边，窄屏时放进面板
const wideQ = matchMedia('(min-width:1000px) and (min-aspect-ratio:21/20)'), seat = () => wideQ.matches ? $('calc').after($('say')) : document.querySelector('.more').after($('say')); seat(); wideQ.addEventListener('change', seat);
build(); seg($('s0'), () => [tr('扁平', 'Flat'), tr('玻璃', 'Glass')], () => cfg.skin, i => { cfg.skin = i; look(); }); seg($('s1'), () => [tr('自动', 'Auto'), tr('浅色', 'Light'), tr('深色', 'Dark')], () => cfg.mode, i => { cfg.mode = i; look(); });
$('undo').addEventListener('click', () => press('undo')); $('redo').addEventListener('click', () => press('redo')); $('deg').addEventListener('click', () => { S.deg = !S.deg; S.done = false; $('deg').textContent = S.deg ? 'DEG' : 'RAD'; live(); layShow(); }); $('lang').addEventListener('click', () => { cfg.lang = zh() ? 'en' : 'zh-Hans'; look(); });
const TYPE = { '+': 'add', '-': 'sub', '*': 'mul', x: 'mul', '/': 'div', '^': 'pow', '(': 'lp', ')': 'rp', '.': 'dot', ',': 'dot', '%': 'pct', '!': 'fact', Enter: 'eq', '=': 'eq', Backspace: 'del', Delete: 'ac', Escape: 'ac', ArrowLeft: 'left', ArrowRight: 'right', p: 'pi', r: 'sqrt', f: 'frac', s: 'sin', c: 'cos', t: 'tan', l: 'ln', g: 'log', e: 'e', d: 'sd', a: 'ans' };
addEventListener('keydown', e => {
  const k = e.key.length === 1 ? e.key.toLowerCase() : e.key; if (e.ctrlKey || e.metaKey) { if (k === 'z' || k === 'y') { e.preventDefault(); press(k === 'y' || e.shiftKey ? 'redo' : 'undo'); } else if (k === 'c' && !String(getSelection())) copy(); return; }
  if (e.altKey) return; const el = document.activeElement, own = el && el !== document.body && !pad.contains(el); if (own && (k === 'Enter' || k.startsWith('Arrow'))) return; const id = /^\d$/.test(k) ? k : TYPE[k]; if (!id) return; e.preventDefault(); const o = cells.find(c => c.id === id); if (o && !e.repeat) { o.el.classList.add('d'); setTimeout(() => o.el.classList.remove('d'), 110); } press(id);
});
for (const id of ['1', 'frac', '2', 'right', 'add', 'sqrt', '8', 'right', 'mul', '3', 'sq', 'eq']) act(id);
look(true); const ro = new ResizeObserver(size); ro.observe(pad); ro.observe($('hero')); size(); document.fonts?.ready.then(() => { for (const k in widths) delete widths[k]; size(); });
matchMedia('(prefers-color-scheme:dark)').addEventListener('change', look); new MutationObserver(() => { if (root.classList.contains('dk') !== dark()) look(); }).observe(root, { attributes: true, attributeFilter: ['data-theme'] });
}
